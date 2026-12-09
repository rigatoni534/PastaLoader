package com.rigatoni534.pastaloader.core;

/** One app PastaLoader can install and update. */
public final class AppDef {
    public final String key;
    public final String title;
    public final String summary;
    /** Which family it belongs to, for grouping: "PastaLoader", "5Cord", "Pastaboard". */
    public final String group;
    /** Short channel label: "Stable", "Experimental", "Lite"… or null. */
    public final String channel;
    public final String pkg;
    public final int minSdk;
    public final Source source;
    public final String pageUrl;
    /** Material Symbols drawable name, e.g. "ms_keyboard". */
    public final String icon;
    /** Added by the user with the Repo Adder (can be removed from the list). */
    public boolean custom;

    public AppDef(String key, String title, String summary, String group, String channel, String pkg,
                  int minSdk, Source source, String pageUrl, String icon) {
        this.key = key;
        this.title = title;
        this.summary = summary;
        this.group = group;
        this.channel = channel;
        this.pkg = pkg;
        this.minSdk = minSdk;
        this.source = source;
        this.pageUrl = pageUrl;
        this.icon = icon;
    }
}
