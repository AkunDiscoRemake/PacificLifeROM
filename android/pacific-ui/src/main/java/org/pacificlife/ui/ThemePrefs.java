package org.pacificlife.ui;

import android.content.Context;
import android.content.SharedPreferences;

/** Remembers which look an app uses. Per app: separate apps cannot share a setting without a provider. */
public final class ThemePrefs {
    private ThemePrefs() {}

    private static SharedPreferences sp(Context c) { return c.getSharedPreferences("pacific_ui", Context.MODE_PRIVATE); }

    public static Theme get(Context c) {
        try { return Theme.byName(sp(c).getString("theme", "glass")); } catch (RuntimeException e) { return Theme.GLASS; }
    }

    public static void set(Context c, Theme t) {
        try { sp(c).edit().putString("theme", t.name).apply(); } catch (RuntimeException ignored) { /* a missing preference only loses the choice */ }
    }
}
