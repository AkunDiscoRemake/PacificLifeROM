package org.pacificlife.sideload;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.List;

/** Tiny install history in SharedPreferences, newest first, capped at 100 lines. */
final class History {
    private static final String PREFS = "history", KEY = "lines";
    private History() {}

    static void add(Context c, String pkg, String version, String result) {
        SharedPreferences sp = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String old = sp.getString(KEY, "");
        String line = clean(new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US)
                .format(new java.util.Date())) + " | " + clean(pkg) + " " + clean(version) + " | " + clean(result);
        String[] prev = old.isEmpty() ? new String[0] : old.split("\n");
        StringBuilder sb = new StringBuilder(line);
        for (int i = 0; i < Math.min(prev.length, 99); i++) sb.append('\n').append(prev[i]);
        sp.edit().putString(KEY, sb.toString()).apply();
    }

    static List<String> all(Context c) {
        String s = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "");
        List<String> out = new ArrayList<>();
        if (!s.isEmpty()) for (String l : s.split("\n")) out.add(l);
        return out;
    }

    private static String clean(String s) { return s == null ? "?" : s.replace('\n', ' '); }
}
