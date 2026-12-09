package com.rigatoni534.pastaloader.core;

import java.util.ArrayList;
import java.util.List;

/** Version names in this project look like "3.7.0", "v7", "s4-v3" or "lite-v2": compare their numbers. */
public final class Version {
    private Version() {}

    public static int compare(String a, String b) {
        List<Long> x = numbers(a), y = numbers(b);
        for (int i = 0; i < Math.max(x.size(), y.size()); i++) {
            long p = i < x.size() ? x.get(i) : 0, q = i < y.size() ? y.get(i) : 0;
            if (p != q) return p < q ? -1 : 1;
        }
        return 0;
    }

    private static List<Long> numbers(String s) {
        List<Long> out = new ArrayList<>();
        if (s == null) return out;
        long cur = -1;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= '0' && c <= '9') cur = (cur < 0 ? 0 : cur * 10) + (c - '0');
            else if (cur >= 0) { out.add(cur); cur = -1; }
        }
        if (cur >= 0) out.add(cur);
        return out;
    }
}
