package com.rigatoni534.pastaloader.core;

/**
 * Where an app's newest build comes from. A download page's update.json is tried first (it's
 * published with every build), then GitHub Releases of {@code repo}. Either can be left out.
 */
public final class Source {
    /** update.json: {"version","versionCode","apk","sha256","size","notes","page"}; null if none. */
    public final String manifestUrl;
    /** "owner/name" on GitHub; null if none. */
    public final String repo;
    /** Only releases whose tag starts with this ("v", "lite-v"…). Null: tags that have no other channel's prefix. */
    public final String tagPrefix;
    /** Only releases whose APK asset name starts with this. Null: any APK. */
    public final String assetPrefix;
    public final boolean prerelease;

    public Source(String manifestUrl, String repo, String tagPrefix, String assetPrefix, boolean prerelease) {
        this.manifestUrl = manifestUrl;
        this.repo = repo;
        this.tagPrefix = tagPrefix;
        this.assetPrefix = assetPrefix;
        this.prerelease = prerelease;
    }

    public static Source manifest(String url) { return new Source(url, null, null, null, false); }
}
