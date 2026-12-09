package com.rigatoni534.pastaloader.core;

/** What PastaLoader knows about one app right now. Read it on the main thread. */
public final class AppState {
    public enum Phase { IDLE, CHECKING, DOWNLOADING, INSTALLING }
    public enum Kind {
        /** The phone's Android is too old for this app. */
        UNSUPPORTED,
        /** Not installed (or not known yet). */
        NOT_INSTALLED,
        UPDATE,
        UP_TO_DATE,
        /** Installed, but the newest version couldn't be found. */
        UNKNOWN
    }

    public final AppDef def;
    public Phase phase = Phase.IDLE;
    public Release latest;
    public String installedVersion;
    public long installedCode = -1;
    /** 0..1 while downloading, -1 when the size isn't known. */
    public float progress = -1f;
    /** The last problem (check or install), or null. */
    public String error;
    /** True after the first check finished, so the UI can tell "checking" from "none". */
    public boolean checked;

    AppState(AppDef def) { this.def = def; }

    public boolean installed() { return installedVersion != null; }
    public boolean busy() { return phase != Phase.IDLE; }

    public Kind kind() {
        if (android.os.Build.VERSION.SDK_INT < def.minSdk) return Kind.UNSUPPORTED;
        if (!installed()) return Kind.NOT_INSTALLED;
        if (latest == null) return Kind.UNKNOWN;
        boolean newer = latest.versionCode > 0 && installedCode > 0
                ? latest.versionCode > installedCode
                : Version.compare(latest.version, installedVersion) > 0;
        return newer ? Kind.UPDATE : Kind.UP_TO_DATE;
    }

    /** "Needs Android 8+" for the Android release that a minSdk belongs to. */
    public String needsText() { return "Needs Android " + androidFor(def.minSdk) + "+"; }

    public static String androidFor(int sdk) {
        switch (sdk) {
            case 21: return "5.0";
            case 22: return "5.1";
            case 23: return "6";
            case 24: return "7";
            case 25: return "7.1";
            case 26: return "8";
            case 27: return "8.1";
            case 28: return "9";
            case 29: return "10";
            case 30: return "11";
            case 31: return "12";
            default: return "API " + sdk;
        }
    }
}
