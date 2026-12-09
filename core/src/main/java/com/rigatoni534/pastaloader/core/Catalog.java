package com.rigatoni534.pastaloader.core;

import java.util.ArrayList;
import java.util.List;

/** The apps PastaLoader manages, per tier. */
public final class Catalog {
    private Catalog() {}

    public static final String SELF_REPO = "rigatoni534/PastaLoader";

    /** The two PastaLoader builds: Modern is for Android 12+, Legacy (Older) for Android 5+. */
    public enum Tier {
        MODERN("Modern", "Android 12+", "PastaLoader-Modern"),
        LEGACY("Older", "Android 5+", "PastaLoader-Legacy");

        public final String label, androidRange, assetPrefix;
        Tier(String label, String androidRange, String assetPrefix) {
            this.label = label;
            this.androidRange = androidRange;
            this.assetPrefix = assetPrefix;
        }
    }

    private static AppDef fiveCord() {
        // 5Cord publishes every build to its download page; GitHub releases are only for major versions.
        return new AppDef("5cord", "5Cord",
                "A small, native Discord client built for old phones.",
                "5Cord", null, "com.fivecord", 21,
                new Source("https://rigatoni534.github.io/5Cord/update.json", "rigatoni534/5Cord", "v", "5Cord", false),
                "https://rigatoni534.github.io/5Cord/", "ms_chat_bubble");
    }

    private static AppDef pastaboard() {
        return new AppDef("pastaboard", "Pastaboard",
                "The Material 3 Expressive keyboard, stable channel.",
                "Pastaboard", "Stable", "com.rigatoni534.pastaboard", 26,
                new Source(null, "rigatoni534/Pastaboard", "v", "Pastaboard-", false),
                "https://rigatoni534.github.io/Pastaboard/", "ms_keyboard");
    }

    private static AppDef pastaboardExperimental() {
        return new AppDef("pastaboard-experimental", "Pastaboard Experimental",
                "New Pastaboard features first. Installs next to stable Pastaboard.",
                "Pastaboard", "Experimental", "com.rigatoni534.pastaboard.experimental", 26,
                new Source("https://rigatoni534.github.io/Pastaboard/stuff/apks/experimental.json",
                        "rigatoni534/Pastaboard", "experimental-v", "Pastaboard-Experimental", true),
                "https://rigatoni534.github.io/Pastaboard/", "ms_science_fill");
    }

    private static AppDef pastaboardLite() {
        return new AppDef("pastaboard-lite", "Pastaboard Lite",
                "The same keyboard, built to run on Android 6 and 7.",
                "Pastaboard", "Lite", "com.rigatoni534.pastaboard.lite", 23,
                new Source(null, "rigatoni534/Pastaboard", "lite-v", "Pastaboard-Lite", true),
                "https://rigatoni534.github.io/Pastaboard/", "ms_keyboard");
    }

    private static AppDef pastaboardS4() {
        return new AppDef("pastaboard-s4", "Pastaboard S4",
                "For the Galaxy S4 on Android 5.0: Lite where the Menu key opens Tools.",
                "Pastaboard", "S4", "com.rigatoni534.pastaboard.s4", 21,
                Source.manifest("https://rigatoni534.github.io/Pastaboard/stuff/apks/s4.json"),
                "https://github.com/rigatoni534/pastaboard/tree/main/stuff/apks", "ms_keyboard");
    }

    private static AppDef self(Tier tier, String pkg) {
        return new AppDef("pastaloader", "PastaLoader",
                "This app. Updates itself like the others.",
                "PastaLoader", tier.label, pkg, tier == Tier.MODERN ? 31 : 21,
                // Every build is published to the download page; releases are the backup.
                new Source("https://rigatoni534.github.io/PastaLoader/update-" + (tier == Tier.MODERN ? "modern" : "legacy") + ".json",
                        SELF_REPO, null, tier.assetPrefix, false),
                "https://rigatoni534.github.io/PastaLoader/", "ms_download");
    }

    public static List<AppDef> forTier(Tier tier, String ownPackage, List<AppDef> extras) {
        List<AppDef> l = new ArrayList<>();
        l.add(self(tier, ownPackage));
        l.add(fiveCord());
        if (tier == Tier.MODERN) {
            l.add(pastaboard());
            l.add(pastaboardExperimental());
        } else {
            // Older phones: the builds that reach furthest back come first.
            l.add(pastaboardS4());
            l.add(pastaboardLite());
            l.add(pastaboard());
            l.add(pastaboardExperimental());
        }
        l.addAll(extras);
        return l;
    }
}
