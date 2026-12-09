package com.rigatoni534.pastaloader.core;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Apps added with the Repo Adder, saved on the phone so no PastaLoader update is needed to get new ones. */
final class CustomApps {
    private CustomApps() {}

    private static SharedPreferences sp(Context c) { return c.getSharedPreferences("custom_apps", Context.MODE_PRIVATE); }

    static List<AppDef> load(Context c) {
        List<AppDef> out = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(sp(c).getString("apps", "[]"));
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                Source src = new Source(o.optString("manifest", null), o.optString("repo", null), null, null, o.optBoolean("pre"));
                AppDef d = new AppDef(o.getString("key"), o.getString("title"), o.optString("summary"), "Added", null,
                        o.getString("pkg"), o.optInt("minSdk", 21), src, o.optString("page", null), "ms_download");
                d.custom = true;
                out.add(d);
            }
        } catch (Exception ignored) {}
        return out;
    }

    static void save(Context c, List<AppDef> apps) {
        JSONArray a = new JSONArray();
        try {
            for (AppDef d : apps) {
                if (!d.custom) continue;
                a.put(new JSONObject().put("key", d.key).put("title", d.title).put("summary", d.summary).put("pkg", d.pkg)
                        .put("minSdk", d.minSdk).put("repo", d.source.repo).put("manifest", d.source.manifestUrl)
                        .put("pre", d.source.prerelease).put("page", d.pageUrl));
            }
        } catch (Exception ignored) {}
        sp(c).edit().putString("apps", a.toString()).apply();
    }
}
