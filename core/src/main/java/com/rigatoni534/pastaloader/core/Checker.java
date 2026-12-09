package com.rigatoni534.pastaloader.core;

import org.json.JSONArray;
import org.json.JSONObject;

import java.net.URL;
import java.util.Locale;

/** Finds the newest build of an app: download page first, then GitHub Releases. */
final class Checker {
    private Checker() {}

    static Release latest(AppDef app) throws Exception {
        Source s = app.source;
        Exception failure = null;
        if (s.manifestUrl != null) {
            try {
                Release r = fromManifest(s.manifestUrl);
                if (r.apkUrl != null && !r.version.isEmpty()) return r;
            } catch (Exception e) {
                failure = e;
            }
        }
        if (s.repo != null) {
            try {
                Release r = fromGitHub(s);
                if (r != null) return r;
                if (failure == null) failure = new Exception("No release found");
            } catch (Exception e) {
                failure = e;
            }
        }
        throw failure != null ? failure : new Exception("No download source");
    }

    private static Release fromManifest(String url) throws Exception {
        JSONObject o = new JSONObject(Net.text(url));
        Release r = new Release();
        r.version = o.optString("version", "");
        r.versionCode = o.optLong("versionCode", -1);
        r.notes = o.optString("notes", "");
        r.sha256 = lower(o.optString("sha256", null));
        r.size = o.optLong("size", 0);
        String apk = o.optString("apk", null);
        if (apk != null && !apk.isEmpty()) r.apkUrl = new URL(new URL(url), apk).toString();
        r.pageUrl = o.optString("page", null);
        return r;
    }

    private static Release fromGitHub(Source s) throws Exception {
        JSONArray list = new JSONArray(Net.text("https://api.github.com/repos/" + s.repo + "/releases?per_page=100"));
        for (int i = 0; i < list.length(); i++) {
            JSONObject rel = list.getJSONObject(i);
            if (rel.optBoolean("draft")) continue;
            String tag = rel.optString("tag_name", "");
            if (s.tagPrefix != null && !tag.startsWith(s.tagPrefix)) continue;
            // A stable app mustn't pick up another channel's pre-release.
            if (!s.prerelease && rel.optBoolean("prerelease")) continue;
            JSONArray assets = rel.optJSONArray("assets");
            if (assets == null) continue;
            for (int j = 0; j < assets.length(); j++) {
                JSONObject a = assets.getJSONObject(j);
                String name = a.optString("name", "");
                if (!name.toLowerCase(Locale.ROOT).endsWith(".apk")) continue;
                if (s.assetPrefix != null && !name.startsWith(s.assetPrefix)) continue;
                Release r = new Release();
                r.version = tag.startsWith("v") || tag.startsWith("V") ? tag.substring(1) : tag;
                r.notes = rel.optString("body", "");
                r.apkUrl = a.optString("browser_download_url", null);
                r.size = a.optLong("size", 0);
                String digest = a.optString("digest", "");
                if (digest.startsWith("sha256:")) r.sha256 = lower(digest.substring(7));
                r.pageUrl = rel.optString("html_url", null);
                return r;
            }
        }
        return null;
    }

    private static String lower(String s) { return s == null || s.isEmpty() ? null : s.toLowerCase(Locale.ROOT); }
}
