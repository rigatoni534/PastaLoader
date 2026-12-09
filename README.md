# PastaLoader

One app to install and update **[5Cord](https://github.com/rigatoni534/5Cord)** and
**[Pastaboard](https://github.com/rigatoni534/Pastaboard)** (and PastaLoader itself). Material 3 Expressive,
with the same look as Pastaboard: Material You colors, springy shapes, wavy progress, and Pastaboard's
jelly shapes bouncing around in the background.

**Download:** https://rigatoni534.github.io/PastaLoader (the `pages` branch) · or the
[latest release](https://github.com/rigatoni534/PastaLoader/releases/latest)

## Two tiers

| | Tier 1: **Modern** | Tier 2: **Older** |
|---|---|---|
| Android | **12+** | **5.0+** |
| APK | `PastaLoader-Modern.apk` | `PastaLoader-Legacy.apk` |
| Package | `com.rigatoni534.pastaloader` | `com.rigatoni534.pastaloader.legacy` |
| UI | Jetpack Compose, `material3` (Expressive) | Views, Material Components 1.13 |
| Colors | Material You, or a seed color (Pastaboard's palette) | Material You on 12+, violet baseline before that |

Both tiers share the `core` module (catalog, update checks, download, verify, install), so they behave the same.
They can be installed together (different package names). On Android 12+ either works; Modern is nicer.

### What each tier offers

| App | Modern (12+) | Older (5+) |
|---|---|---|
| PastaLoader (self-update) | ✔ | ✔ |
| 5Cord | ✔ | ✔ (Android 5+) |
| Pastaboard (stable) | ✔ | Android 8+ |
| Pastaboard Experimental | ✔ | Android 8+ |
| Pastaboard Lite | | Android 6+ |
| Pastaboard S4 | | Android 5+ (the Galaxy S4 build) |

Apps the phone's Android can't run are shown dimmed with "Needs Android X+".

## How updates are found

Each app has a *source* (see `core/.../Catalog.java`). PastaLoader checks the app's download-page
`update.json` first, then GitHub Releases, and compares versions (by `versionCode` when the page gives one).

| App | First | Then |
|---|---|---|
| 5Cord | `https://rigatoni534.github.io/5Cord/update.json` | Releases, tags `v*` |
| Pastaboard | Releases, tags `v*` (not pre-releases) | |
| Pastaboard Experimental | `.../Pastaboard/stuff/apks/experimental.json` | Releases, tags `experimental-v*` |
| Pastaboard Lite | Releases, tags `lite-v*` | |
| Pastaboard S4 | `.../Pastaboard/stuff/apks/s4.json` | |
| PastaLoader | Releases (`PastaLoader-Modern.apk` / `PastaLoader-Legacy.apk`) | |

Before installing, PastaLoader checks the file's SHA-256 (when the source gives one) and that the APK's package name is
the app it expects. Android itself refuses an update signed with a different key than the installed copy.
Installs use Android's `PackageInstaller`. On Android 12+ updating an app PastaLoader installed needs no confirmation screen.

### Note for 5Cord: downloads come from GitHub Pages now

> **5Cord has switched to GitHub Pages downloading.** Every build is published to the download page
> (`https://rigatoni534.github.io/5Cord/`, with `update.json` next to `5Cord.apk`) instead of a GitHub release.
> **GitHub Releases are now only made for major versions**, so "latest release" is usually behind the real latest build.
> PastaLoader therefore reads `update.json` from the Pages site first and only falls back to releases.

## Building

```
./gradlew :modern:assembleRelease   # Android 12+ app
./gradlew :legacy:assembleRelease   # Android 5+ app
```

Release APKs are only signed when `KEYSTORE_FILE`, `KEYSTORE_PASSWORD` and `KEY_ALIAS` are set (the release workflow
does this from repository secrets; the key is never in the repo). Needs JDK 21 and Android SDK platform `37.2`.
The Older tier is lint-checked so nothing above API 21 slips in (`NewApi` is an error). Material 1.14, AppCompat 1.8 and
graphics-shapes 1.1 need Android 6+, so that tier stays on Material 1.13, AppCompat 1.7 and graphics-shapes 1.0.

To release: bump `pastaloaderVersionName` / `pastaloaderVersionCode` in `gradle.properties`, then push a tag `v<version>`.

## Layout

```
core/    shared Java: catalog, update checks, download, install (minSdk 21)
modern/  Tier 1 app: Compose Material 3 Expressive (minSdk 31)
legacy/  Tier 2 app: Views + Material Components (minSdk 21)
```

The `pages` branch holds the download website (plain HTML, CSS and JS; MDUI 2 for Material 3 on the web, like Pastaboard's site).
