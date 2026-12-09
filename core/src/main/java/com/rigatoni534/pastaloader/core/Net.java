package com.rigatoni534.pastaloader.core;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Plain HttpURLConnection: no dependencies, works from Android 5 up. */
final class Net {
    private Net() {}

    interface Progress { void onProgress(long done, long total); }

    private static final Map<String, String> pageCache = new HashMap<>();

    /** Start of a refresh: forget responses so every app sees fresh data, but share one GitHub call per repo. */
    static synchronized void forgetPages() { pageCache.clear(); }

    /** GET as text; the same URL is fetched once per refresh (see {@link #forgetPages()}). */
    static synchronized String text(String url) throws IOException {
        String hit = pageCache.get(url);
        if (hit != null) return hit;
        HttpURLConnection c = open(url);
        try {
            int code = c.getResponseCode();
            if (code / 100 != 2) throw new IOException("HTTP " + code + " from " + new URL(url).getHost());
            InputStream in = new BufferedInputStream(c.getInputStream());
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            String s = out.toString("UTF-8");
            pageCache.put(url, s);
            return s;
        } finally {
            c.disconnect();
        }
    }

    /** Downloads to {@code out}; returns the file's SHA-256 (lowercase hex). */
    static String download(String url, File out, Progress p, long sizeHint, boolean[] cancelled) throws Exception {
        HttpURLConnection c = open(url);
        try {
            int code = c.getResponseCode();
            if (code / 100 != 2) throw new IOException("HTTP " + code);
            long total = c.getContentLength() > 0 ? c.getContentLength() : sizeHint;
            MessageDigest sha = MessageDigest.getInstance("SHA-256");
            InputStream in = new BufferedInputStream(c.getInputStream(), 32768);
            FileOutputStream fos = new FileOutputStream(out);
            try {
                byte[] buf = new byte[32768];
                long done = 0, last = 0;
                int n;
                while ((n = in.read(buf)) > 0) {
                    if (cancelled != null && cancelled[0]) throw new IOException("cancelled");
                    fos.write(buf, 0, n);
                    sha.update(buf, 0, n);
                    done += n;
                    if (p != null && done - last > 64 * 1024) { last = done; p.onProgress(done, total); }
                }
                if (p != null) p.onProgress(done, total > 0 ? total : done);
            } finally {
                fos.close();
                in.close();
            }
            return hex(sha.digest());
        } finally {
            c.disconnect();
        }
    }

    private static HttpURLConnection open(String url) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(15000);
        c.setReadTimeout(30000);
        c.setInstanceFollowRedirects(true);
        c.setRequestProperty("User-Agent", "PastaLoader");
        c.setRequestProperty("Accept", url.contains("api.github.com") ? "application/vnd.github+json" : "*/*");
        c.setRequestProperty("Cache-Control", "no-cache");
        return c;
    }

    static String hex(byte[] b) {
        StringBuilder sb = new StringBuilder();
        for (byte x : b) sb.append(String.format(Locale.ROOT, "%02x", x));
        return sb.toString();
    }
}
