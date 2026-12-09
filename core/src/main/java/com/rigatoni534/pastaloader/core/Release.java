package com.rigatoni534.pastaloader.core;

/** The newest build of an app, from a download page's JSON or a GitHub release. */
public final class Release {
    public String version = "";
    /** -1 when unknown (GitHub releases don't carry it). */
    public long versionCode = -1;
    public String apkUrl;
    /** Lowercase hex, or null when the source doesn't give one. */
    public String sha256;
    public long size;
    public String notes = "";
    public String pageUrl;
}
