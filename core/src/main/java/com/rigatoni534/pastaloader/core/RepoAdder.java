package com.rigatoni534.pastaloader.core;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Build;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The Repo Adder: give it a github.com address and it works out how that project publishes its
 * APKs. It tries the "pages method" first (an update.json on the project's GitHub Pages site, like
 * 5Cord), then GitHub Releases. Then it downloads the APK once to read the app's package name and
 * name, so the app can be shown as installed or not and its updates can be checked.
 */
final class RepoAdder {
    private RepoAdder() {}

    interface Status { void say(String text); }

    private static final Pattern REPO = Pattern.compile("(?:github\\.com[/:]|^)([A-Za-z0-9](?:[A-Za-z0-9-]{0,38}))/([A-Za-z0-9._-]+?)(?:\\.git)?(?:[/?#].*)?$");

    /** "https://github.com/owner/name/anything", "github.com/owner/name" or "owner/name" → {owner, name}. */
    static String[] parse(String input) {
        if (input == null) return null;
        String s = input.trim();
        s = s.replaceFirst("^https?://(www\\.)?", "");
        Matcher m = REPO.matcher(s);
        if (!m.find()) return null;
        return new String[] { m.group(1), m.group(2) };
    }

    static AppDef resolve(Context ctx, String input, List<AppDef> existing, Status say) throws Exception {
        String[] r = parse(input);
        if (r == null) throw new Exception("That doesn't look like a GitHub address. Try github.com/owner/name.");
        String owner = r[0], name = r[1], repo = owner + "/" + name;
        for (AppDef d : existing) if (repo.equalsIgnoreCase(d.source.repo)) throw new Exception(d.title + " is already in the list.");

        Net.forgetPages();
        // 1) The pages method: https://owner.github.io/name/update.json
        String pagesJson = "https://" + owner.toLowerCase(Locale.ROOT) + ".github.io/" + name + "/update.json";
        String pageUrl = "https://" + owner.toLowerCase(Locale.ROOT) + ".github.io/" + name + "/";
        Source source = null;
        Release rel = null;
        say.say("Looking for a download page…");
        try {
            Source s = Source.manifest(pagesJson);
            Release x = Checker.latest(new AppDef("", "", "", "", null, "", 21, s, null, ""));
            if (x.apkUrl != null) { source = new Source(pagesJson, repo, null, null, false); rel = x; }
        } catch (Exception ignored) {}

        // 2) GitHub Releases
        if (rel == null) {
            say.say("Looking at GitHub Releases…");
            JSONArray list;
            try {
                list = new JSONArray(Net.text("https://api.github.com/repos/" + repo + "/releases?per_page=100"));
            } catch (Exception e) {
                throw new Exception("Couldn't read " + repo + " on GitHub. Is the address right and the repository public?");
            }
            for (int pass = 0; pass < 2 && rel == null; pass++) {
                Source s = new Source(null, repo, null, null, pass == 1);
                try {
                    Release x = Checker.latest(new AppDef("", "", "", "", null, "", 21, s, null, ""));
                    if (x.apkUrl != null) { source = s; rel = x; }
                } catch (Exception ignored) {}
            }
            if (rel == null) throw new Exception("Found " + repo + " but no APK in its releases, and no update.json on its Pages site.");
        }

        // 3) Download once, to read the package name and app name.
        say.say("Reading the app…");
        File dir = new File(ctx.getCacheDir(), "apks");
        //noinspection ResultOfMethodCallIgnored
        dir.mkdirs();
        File apk = new File(dir, "probe.apk");
        try {
            Net.download(rel.apkUrl, apk, null, rel.size, null);
            PackageManager pm = ctx.getPackageManager();
            PackageInfo pi = pm.getPackageArchiveInfo(apk.getPath(), 0);
            if (pi == null) throw new Exception("The newest download isn't a valid APK.");
            if (pi.packageName.equals(ctx.getPackageName())) throw new Exception("That's PastaLoader itself.");
            for (AppDef d : existing) if (d.pkg.equals(pi.packageName)) throw new Exception(d.title + " is already in the list.");
            String title = name;
            int minSdk = 21;
            ApplicationInfo ai = pi.applicationInfo;
            if (ai != null) {
                ai.sourceDir = apk.getPath();
                ai.publicSourceDir = apk.getPath();
                CharSequence label = ai.loadLabel(pm);
                if (label != null && label.length() > 0) title = label.toString();
                if (Build.VERSION.SDK_INT >= 24) minSdk = Math.max(21, ai.minSdkVersion);
            }
            String key = "custom-" + pi.packageName;
            AppDef d = new AppDef(key, title, owner + "/" + name + " on GitHub.", "Added", null,
                    pi.packageName, minSdk, source, source.manifestUrl != null ? pageUrl : "https://github.com/" + repo, "ms_download");
            d.custom = true;
            return d;
        } finally {
            //noinspection ResultOfMethodCallIgnored
            apk.delete();
        }
    }
}
