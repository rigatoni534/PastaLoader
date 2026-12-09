package com.rigatoni534.pastaloader.core;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageInstaller;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Everything both PastaLoader builds do: list the apps for the tier, check for new versions,
 * download, verify and install. The UIs just show {@link #states()} and call the methods here.
 * All methods are for the main thread; listeners are called on it.
 */
public final class LoaderModel {
    public interface Listener {
        void onChanged();
        /** Something to tell the user once (a failed install, "all updated"…). */
        void onMessage(String message);
        /** Android needs the user to allow installing from PastaLoader: open this screen. */
        void onNeedInstallPermission(Intent settings);
    }

    private static LoaderModel instance;

    public static synchronized LoaderModel get(Context ctx, Catalog.Tier tier) {
        if (instance == null) instance = new LoaderModel(ctx.getApplicationContext(), tier);
        return instance;
    }

    private final Context app;
    public final Catalog.Tier tier;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService checks = Executors.newFixedThreadPool(3);
    private final ExecutorService downloads = Executors.newSingleThreadExecutor();
    private final List<AppState> states = new ArrayList<>();
    private final List<Listener> listeners = new ArrayList<>();
    /** Apps waiting for "Update all" to get to them. */
    private final List<AppState> queue = new ArrayList<>();
    private int pendingChecks;
    private boolean refreshing;
    private String waitingForResult;
    private String addingStatus;
    private int listVersion;

    private LoaderModel(Context app, Catalog.Tier tier) {
        this.app = app;
        this.tier = tier;
        for (AppDef d : Catalog.forTier(tier, app.getPackageName(), CustomApps.load(app))) states.add(new AppState(d));
        readInstalled();
    }

    public List<AppState> states() { return states; }
    public boolean refreshing() { return refreshing; }
    /** What the Repo Adder is doing ("Looking at GitHub Releases…"), or null when it's idle. */
    public String adding() { return addingStatus; }
    /** Goes up whenever an app is added or removed, so a UI that built its list once knows to rebuild it. */
    public int listVersion() { return listVersion; }
    public void addListener(Listener l) { if (!listeners.contains(l)) listeners.add(l); }
    public void removeListener(Listener l) { listeners.remove(l); }

    public int updatesAvailable() {
        int n = 0;
        for (AppState s : states) if (s.kind() == AppState.Kind.UPDATE) n++;
        return n;
    }

    // ---------------------------------------------------------------- checking

    /** Re-read what's installed (no network): call when the app comes back to the front. */
    public void rescan() {
        readInstalled();
        changed();
    }

    /** Re-read what's installed and look for new versions of everything. */
    public void refresh() {
        readInstalled();
        if (refreshing) { changed(); return; }
        refreshing = true;
        Net.forgetPages();
        pendingChecks = 0;
        for (final AppState s : states) {
            if (s.kind() == AppState.Kind.UNSUPPORTED || s.busy()) continue;
            pendingChecks++;
            s.phase = AppState.Phase.CHECKING;
            checks.execute(new Runnable() { @Override public void run() { check(s); } });
        }
        if (pendingChecks == 0) refreshing = false;
        changed();
    }

    private void check(final AppState s) {
        Release r = null;
        String err = null;
        try { r = Checker.latest(s.def); } catch (Exception e) { err = friendly(e); }
        final Release fr = r;
        final String fe = err;
        main.post(new Runnable() { @Override public void run() {
            if (fr != null) { s.latest = fr; s.error = null; } else if (s.latest == null) s.error = fe;
            s.checked = true;
            if (s.phase == AppState.Phase.CHECKING) s.phase = AppState.Phase.IDLE;
            if (--pendingChecks <= 0) refreshing = false;
            changed();
        }});
    }

    private void readInstalled() {
        PackageManager pm = app.getPackageManager();
        for (AppState s : states) {
            try {
                PackageInfo pi = pm.getPackageInfo(s.def.pkg, 0);
                s.installedVersion = pi.versionName != null ? pi.versionName : String.valueOf(pi.versionCode);
                s.installedCode = Build.VERSION.SDK_INT >= 28 ? pi.getLongVersionCode() : pi.versionCode;
            } catch (PackageManager.NameNotFoundException e) {
                s.installedVersion = null;
                s.installedCode = -1;
            }
        }
    }

    // ---------------------------------------------------------------- Repo Adder

    /** Add an app from a github.com address: finds its releases or Pages update.json by itself. */
    public void addRepo(final String input) {
        if (addingStatus != null) return;
        addingStatus = "Starting…";
        changed();
        final List<AppDef> existing = new ArrayList<>();
        for (AppState s : states) existing.add(s.def);
        new Thread(new Runnable() { @Override public void run() {
            AppDef found = null;
            String err = null;
            try {
                found = RepoAdder.resolve(app, input, existing, new RepoAdder.Status() {
                    @Override public void say(final String text) {
                        main.post(new Runnable() { @Override public void run() { if (addingStatus != null) { addingStatus = text; changed(); } } });
                    }
                });
            } catch (Exception e) { err = friendly(e); }
            final AppDef fd = found;
            final String fe = err;
            main.post(new Runnable() { @Override public void run() {
                addingStatus = null;
                if (fd == null) { message(fe); changed(); return; }
                AppState s = new AppState(fd);
                states.add(s);
                saveCustom();
                listVersion++;
                readInstalled();
                s.phase = AppState.Phase.CHECKING;
                pendingChecks++;
                checks.execute(new Runnable() { @Override public void run() { check(s); } });
                changed();
                message("Added " + fd.title + ".");
            }});
        }}, "repo-adder").start();
    }

    /** Take an added app off the list (it stays installed on the phone). */
    public void removeCustom(AppState s) {
        if (!s.def.custom || s.busy()) return;
        states.remove(s);
        saveCustom();
        listVersion++;
        changed();
    }

    private void saveCustom() {
        List<AppDef> defs = new ArrayList<>();
        for (AppState s : states) defs.add(s.def);
        CustomApps.save(app, defs);
    }

    // ---------------------------------------------------------------- installing

    /** Download and install (or update) one app. */
    public void install(AppState s) {
        if (s.busy() || s.latest == null || s.latest.apkUrl == null) return;
        if (Build.VERSION.SDK_INT >= 26 && !app.getPackageManager().canRequestPackageInstalls()) {
            queue.clear();
            listenersNeedPermission();
            return;
        }
        s.error = null;
        s.phase = AppState.Phase.DOWNLOADING;
        s.progress = -1f;
        changed();
        final AppState fs = s;
        final Release r = s.latest;
        downloads.execute(new Runnable() { @Override public void run() { downloadAndInstall(fs, r); } });
    }

    /** Update everything that has an update, one after another. */
    public void updateAll() {
        queue.clear();
        for (AppState s : states) if (s.kind() == AppState.Kind.UPDATE && !s.busy()) queue.add(s);
        next();
    }

    private void next() {
        if (queue.isEmpty()) return;
        install(queue.remove(0));
    }

    private void downloadAndInstall(final AppState s, Release r) {
        File dir = new File(app.getCacheDir(), "apks");
        //noinspection ResultOfMethodCallIgnored
        dir.mkdirs();
        final File apk = new File(dir, s.def.key + ".apk");
        String err = null;
        try {
            String sum = Net.download(r.apkUrl, apk, new Net.Progress() {
                @Override public void onProgress(final long done, final long total) {
                    main.post(new Runnable() { @Override public void run() {
                        s.progress = total > 0 ? Math.min(1f, done / (float) total) : -1f;
                        changed();
                    }});
                }
            }, r.size, null);
            if (r.sha256 != null && !r.sha256.equals(sum)) throw new Exception("The download is corrupted (checksum mismatch). Try again.");
            PackageInfo info = app.getPackageManager().getPackageArchiveInfo(apk.getPath(), 0);
            if (info == null) throw new Exception("The download isn't a valid APK.");
            if (!s.def.pkg.equals(info.packageName)) throw new Exception("That APK is for a different app (" + info.packageName + ").");
            main.post(new Runnable() { @Override public void run() { s.phase = AppState.Phase.INSTALLING; s.progress = -1f; changed(); } });
            waitingForResult = s.def.pkg;
            Installer.install(app, apk, s.def.pkg);
        } catch (Exception e) {
            err = friendly(e);
            //noinspection ResultOfMethodCallIgnored
            apk.delete();
        }
        if (err != null) {
            final String fe = err;
            main.post(new Runnable() { @Override public void run() {
                s.phase = AppState.Phase.IDLE;
                s.error = fe;
                queue.clear();
                changed();
                message(s.def.title + ": " + fe);
            }});
        }
    }

    /** From {@link InstallReceiver}: PackageInstaller finished (or failed). */
    static void onInstallResult(Context ctx, final String pkg, final int status, final String msg) {
        final LoaderModel m;
        synchronized (LoaderModel.class) { m = instance; }
        if (m == null) return;
        m.main.post(new Runnable() { @Override public void run() { m.installResult(pkg, status, msg); } });
    }

    private void installResult(String pkg, int status, String msg) {
        AppState s = find(pkg);
        //noinspection ResultOfMethodCallIgnored
        if (s != null) new File(new File(app.getCacheDir(), "apks"), s.def.key + ".apk").delete();
        if (s == null) return;
        s.phase = AppState.Phase.IDLE;
        if (status == PackageInstaller.STATUS_SUCCESS) {
            readInstalled();
            s.error = null;
            changed();
            next();
            return;
        }
        queue.clear();
        if (status == PackageInstaller.STATUS_FAILURE_ABORTED) {
            changed();
            message("Install cancelled.");
            return;
        }
        if (status == PackageInstaller.STATUS_FAILURE_BLOCKED && Build.VERSION.SDK_INT < 26) {
            s.error = "Turn on “Unknown sources” in Settings → Security, then try again.";
            changed();
            message(s.error);
            try {
                app.startActivity(new Intent(Settings.ACTION_SECURITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            } catch (Exception ignored) {}
            return;
        }
        if (status == PackageInstaller.STATUS_FAILURE_CONFLICT || status == PackageInstaller.STATUS_FAILURE_INCOMPATIBLE) {
            s.error = "It's signed with a different key than the installed copy. Uninstall " + s.def.title + " first, then install again.";
        } else if (status == PackageInstaller.STATUS_FAILURE_STORAGE) {
            s.error = "Not enough storage space.";
        } else {
            s.error = msg != null && !msg.isEmpty() ? msg : "The install failed.";
        }
        changed();
        message(s.def.title + ": " + s.error);
    }

    private void listenersNeedPermission() {
        Intent i = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + app.getPackageName()))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        for (Listener l : new ArrayList<>(listeners)) l.onNeedInstallPermission(i);
    }

    // ---------------------------------------------------------------- other actions

    /** Launch intent for an installed app, or null (e.g. a keyboard has no screen of its own). */
    public Intent openIntent(AppState s) {
        return app.getPackageManager().getLaunchIntentForPackage(s.def.pkg);
    }

    public Intent uninstallIntent(AppState s) {
        return new Intent(Intent.ACTION_DELETE, Uri.parse("package:" + s.def.pkg)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    }

    private AppState find(String pkg) {
        for (AppState s : states) if (s.def.pkg.equals(pkg)) return s;
        return null;
    }

    private void changed() { for (Listener l : new ArrayList<>(listeners)) l.onChanged(); }
    private void message(String m) { for (Listener l : new ArrayList<>(listeners)) l.onMessage(m); }

    private static String friendly(Exception e) {
        String m = e.getMessage();
        if (e instanceof java.net.UnknownHostException || e instanceof java.net.ConnectException || e instanceof java.net.SocketTimeoutException) {
            return "Can't reach the server. Check your connection.";
        }
        if (e instanceof javax.net.ssl.SSLException) return "Secure connection failed. Check the date and time on this phone.";
        return m != null && !m.isEmpty() ? m : e.getClass().getSimpleName();
    }
}
