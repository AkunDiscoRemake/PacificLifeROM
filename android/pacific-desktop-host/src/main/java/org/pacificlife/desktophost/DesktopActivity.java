package org.pacificlife.desktophost;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * Pacific Desktop (first window manager). Real Android apps run inside hidden android.app.ActivityView
 * containers (needs priv-app, see HostActivity) and this class manages their frames: move (drag the
 * title bar), resize (drag the corner), minimize, maximize/restore, close, a taskbar, and a layout
 * that persists across runs. All of it is plain View code: the "windows" live inside ONE 2D panel as
 * far as VrShell is concerned (see docs/modules/PANELS_VRSHELL.md for why they are not 3D panels).
 * Events are logged with tag PacificDesk so they can be checked from adb.
 */
public class DesktopActivity extends Activity {
    private static final String TAG = "PacificDesk";
    private static final int TITLE_H = 72, HANDLE = 64, MIN_W = 360, MIN_H = 280, BAR_H = 96;
    private static final String[][] APPS = {
        {"Performance", "org.pacificlife.performance", "org.pacificlife.performance.MainActivity"},
        {"Sideload", "org.pacificlife.sideload", "org.pacificlife.sideload.MainActivity"},
        {"Lab", "org.pacificlife.desktoplab", "org.pacificlife.desktoplab.LabActivity"},
    };

    private final Handler h = new Handler(Looper.getMainLooper());
    private final List<Win> wins = new ArrayList<>();
    private FrameLayout desk;
    private LinearLayout taskbar;
    private SharedPreferences prefs;
    private Class<?> avClass;

    private static final class Win {
        String label, pkg, cls;
        FrameLayout frame;
        View av;
        TextView chip;
        int x, y, w, h, px, py, pw, ph; // p* = bounds to return to after maximize
        boolean minimized, maximized;
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences("desktop", Context.MODE_PRIVATE);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.rgb(24, 26, 32));
        desk = new FrameLayout(this);
        root.addView(desk, new LinearLayout.LayoutParams(-1, 0, 1f));
        taskbar = new LinearLayout(this);
        taskbar.setOrientation(LinearLayout.HORIZONTAL);
        taskbar.setBackgroundColor(Color.rgb(40, 44, 54));
        taskbar.setGravity(Gravity.CENTER_VERTICAL);
        root.addView(taskbar, new LinearLayout.LayoutParams(-1, BAR_H));
        setContentView(root);

        try { avClass = Class.forName("android.app.ActivityView"); }
        catch (Throwable t) { Log.e(TAG, "ActivityView missing: " + t); return; }

        dumpApi();
        for (final String[] a : APPS) {
            TextView t = button("+ " + a[0], Color.rgb(60, 120, 200));
            t.setOnClickListener(v -> {
                int n = wins.size();
                open(a, 80 + 60 * n, 60 + 50 * n, 900, 640, false, false);
            });
            taskbar.addView(t);
        }
        desk.post(this::restoreLayout);
    }

    /** Diagnostic: what does THIS Android's ActivityView really expose? (names differ across versions) */
    private void dumpApi() {
        try {
            for (java.lang.reflect.Field f : avClass.getDeclaredFields())
                Log.i(TAG, "API field  " + f.getName() + " : " + f.getType().getName());
            for (Method m : avClass.getDeclaredMethods())
                Log.i(TAG, "API method " + m.getName() + java.util.Arrays.toString(m.getParameterTypes()));
            for (Class<?> c : avClass.getDeclaredClasses()) Log.i(TAG, "API inner  " + c.getName());
        } catch (Throwable t) { Log.w(TAG, "dumpApi failed: " + t); }
    }

    /** Diagnostic: shows which touches really reach the desktop (adb input and controller differ). */
    @Override public boolean dispatchTouchEvent(MotionEvent e) {
        int a = e.getActionMasked();
        if (a == MotionEvent.ACTION_DOWN || a == MotionEvent.ACTION_UP)
            Log.i(TAG, "touch " + (a == MotionEvent.ACTION_DOWN ? "DOWN" : "UP") + " " + (int) e.getRawX() + "," + (int) e.getRawY());
        return super.dispatchTouchEvent(e);
    }

    private TextView button(String s, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextColor(Color.WHITE);
        t.setTextSize(15f);
        t.setGravity(Gravity.CENTER);
        t.setBackgroundColor(color);
        t.setPadding(28, 0, 28, 0);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, BAR_H - 24);
        lp.setMargins(10, 0, 10, 0);
        t.setLayoutParams(lp);
        return t;
    }

    // ------------------------------------------------------------------ window lifecycle
    private Win open(String[] app, int x, int y, int w, int hh, boolean min, boolean max) {
        final Win win = new Win();
        win.label = app[0]; win.pkg = app[1]; win.cls = app[2];
        win.x = x; win.y = y; win.w = w; win.h = hh;
        win.px = x; win.py = y; win.pw = w; win.ph = hh;

        try { win.av = (View) avClass.getConstructor(Context.class).newInstance(this); }
        catch (Throwable t) { Log.e(TAG, "open " + win.label + " FAILED: " + rootCause(t)); return null; }

        win.frame = new FrameLayout(this);
        win.frame.setBackgroundColor(Color.rgb(70, 76, 92));

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        LinearLayout title = new LinearLayout(this);
        title.setOrientation(LinearLayout.HORIZONTAL);
        title.setGravity(Gravity.CENTER_VERTICAL);
        title.setBackgroundColor(Color.rgb(50, 56, 70));
        TextView name = new TextView(this);
        name.setText("  " + win.label);
        name.setTextColor(Color.WHITE);
        name.setTextSize(15f);
        title.addView(name, new LinearLayout.LayoutParams(0, -1, 1f));
        title.addView(winButton("_", v -> minimize(win)));
        title.addView(winButton("[]", v -> toggleMax(win)));
        title.addView(winButton("X", v -> close(win)));
        col.addView(title, new LinearLayout.LayoutParams(-1, TITLE_H));
        col.addView(win.av, new LinearLayout.LayoutParams(-1, 0, 1f));
        win.frame.addView(col, new FrameLayout.LayoutParams(-1, -1));

        View handle = new View(this);
        handle.setBackgroundColor(Color.argb(160, 90, 160, 255));
        FrameLayout.LayoutParams hp = new FrameLayout.LayoutParams(HANDLE, HANDLE, Gravity.BOTTOM | Gravity.END);
        win.frame.addView(handle, hp);

        attachDrag(title, win);
        attachResize(handle, win);
        win.frame.setOnTouchListener((v, e) -> { raise(win); return false; });

        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(w, hh);
        lp.leftMargin = x; lp.topMargin = y;
        desk.addView(win.frame, lp);
        wins.add(win);

        win.chip = button(win.label, Color.rgb(90, 96, 112));
        win.chip.setOnClickListener(v -> { if (win.minimized) restore(win); else minimize(win); });
        taskbar.addView(win.chip);

        if (max) toggleMax(win);
        if (min) minimize(win);
        startApp(win, 0);
        Log.i(TAG, "open " + win.label + " @" + x + "," + y + " " + w + "x" + hh);
        save();
        return win;
    }

    private TextView winButton(String s, View.OnClickListener l) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextColor(Color.WHITE);
        t.setTextSize(16f);
        t.setGravity(Gravity.CENTER);
        t.setOnClickListener(l);
        t.setLayoutParams(new LinearLayout.LayoutParams(TITLE_H + 20, -1));
        return t;
    }

    /** startActivity throws until the container's virtual display is ready, so retry for ~10 s. */
    private void startApp(final Win win, final int attempt) {
        h.postDelayed(() -> {
            if (win.frame.getParent() == null) return; // closed meanwhile
            try {
                Intent in = new Intent().setComponent(new ComponentName(win.pkg, win.cls))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                Method m = avClass.getMethod("startActivity", Intent.class);
                m.invoke(win.av, in);
                Log.i(TAG, "started " + win.label + " after " + (attempt + 1) + " tries");
            } catch (Throwable t) {
                if (attempt < 20) startApp(win, attempt + 1);
                else Log.e(TAG, "start " + win.label + " FAILED: " + rootCause(t));
            }
        }, attempt == 0 ? 1200 : 500);
    }

    private void close(Win win) {
        try { avClass.getMethod("release").invoke(win.av); }
        catch (Throwable t) { Log.w(TAG, "release failed: " + rootCause(t)); }
        desk.removeView(win.frame);
        taskbar.removeView(win.chip);
        wins.remove(win);
        Log.i(TAG, "close " + win.label);
        save();
    }

    // INVISIBLE (not GONE) keeps the container's surface alive, so the app keeps its state.
    private void minimize(Win win) {
        win.minimized = true;
        win.frame.setVisibility(View.INVISIBLE);
        win.chip.setBackgroundColor(Color.rgb(50, 54, 66));
        Log.i(TAG, "minimize " + win.label);
        save();
    }

    private void restore(Win win) {
        win.minimized = false;
        win.frame.setVisibility(View.VISIBLE);
        win.chip.setBackgroundColor(Color.rgb(90, 96, 112));
        raise(win);
        Log.i(TAG, "restore " + win.label);
        save();
    }

    private void toggleMax(Win win) {
        if (!win.maximized) { win.px = win.x; win.py = win.y; win.pw = win.w; win.ph = win.h;
            apply(win, 0, 0, desk.getWidth(), desk.getHeight()); win.maximized = true; }
        else { apply(win, win.px, win.py, win.pw, win.ph); win.maximized = false; }
        raise(win);
        Log.i(TAG, (win.maximized ? "maximize " : "unmaximize ") + win.label + " -> " + win.w + "x" + win.h);
        resizeContent(win);
        save();
    }

    /**
     * Makes the embedded app's own virtual display match its window, so the app re-lays itself out
     * instead of having its bitmap stretched (a stretched bitmap is zoom, not a resize).
     * ActivityView keeps its VirtualDisplay in the hidden field mVirtualDisplay (reflection).
     */
    private void resizeContent(Win win) {
        try {
            java.lang.reflect.Field f = avClass.getDeclaredField("mVirtualDisplay");
            f.setAccessible(true);
            android.hardware.display.VirtualDisplay vd = (android.hardware.display.VirtualDisplay) f.get(win.av);
            if (vd == null) { Log.w(TAG, "resizeContent " + win.label + ": no virtual display yet"); return; }
            android.util.DisplayMetrics m = new android.util.DisplayMetrics();
            vd.getDisplay().getMetrics(m);
            int cw = win.w, ch = win.h - TITLE_H;
            vd.resize(cw, ch, m.densityDpi);
            Log.i(TAG, "resizeContent " + win.label + " -> display " + cw + "x" + ch + " @" + m.densityDpi + "dpi");
        } catch (Throwable t) {
            Log.w(TAG, "resizeContent " + win.label + " FAILED: " + rootCause(t));
        }
    }

    private void raise(Win win) { win.frame.bringToFront(); }

    private void apply(Win win, int x, int y, int w, int hh) {
        win.x = x; win.y = y; win.w = w; win.h = hh;
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) win.frame.getLayoutParams();
        lp.leftMargin = x; lp.topMargin = y; lp.width = w; lp.height = hh;
        win.frame.setLayoutParams(lp);
    }

    // ------------------------------------------------------------------ drag / resize
    private void attachDrag(View title, final Win win) {
        title.setOnTouchListener(new View.OnTouchListener() {
            float dx, dy; int sx, sy;
            @Override public boolean onTouch(View v, MotionEvent e) {
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN: raise(win); dx = e.getRawX(); dy = e.getRawY(); sx = win.x; sy = win.y; return true;
                    case MotionEvent.ACTION_MOVE: if (win.maximized) return true;
                        apply(win, clamp(sx + (int) (e.getRawX() - dx), 0, desk.getWidth() - 120),
                                   clamp(sy + (int) (e.getRawY() - dy), 0, desk.getHeight() - TITLE_H), win.w, win.h); return true;
                    case MotionEvent.ACTION_UP: Log.i(TAG, "moved " + win.label + " -> " + win.x + "," + win.y); save(); return true;
                    default: return true;
                }
            }
        });
    }

    private void attachResize(View handle, final Win win) {
        handle.setOnTouchListener(new View.OnTouchListener() {
            float dx, dy; int sw, sh;
            @Override public boolean onTouch(View v, MotionEvent e) {
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN: raise(win); dx = e.getRawX(); dy = e.getRawY(); sw = win.w; sh = win.h; return true;
                    case MotionEvent.ACTION_MOVE: if (win.maximized) return true;
                        apply(win, win.x, win.y, clamp(sw + (int) (e.getRawX() - dx), MIN_W, desk.getWidth() - win.x),
                                                 clamp(sh + (int) (e.getRawY() - dy), MIN_H, desk.getHeight() - win.y)); return true;
                    case MotionEvent.ACTION_UP: Log.i(TAG, "resized " + win.label + " -> " + win.w + "x" + win.h); resizeContent(win); save(); return true;
                    default: return true;
                }
            }
        });
    }

    private static int clamp(int v, int lo, int hi) { return Math.max(lo, Math.min(v, Math.max(lo, hi))); }

    // ------------------------------------------------------------------ persistence
    private void save() {
        StringBuilder sb = new StringBuilder();
        for (Win w : wins) sb.append(w.label).append('\t').append(w.pkg).append('\t').append(w.cls).append('\t')
                .append(w.maximized ? w.px : w.x).append('\t').append(w.maximized ? w.py : w.y).append('\t')
                .append(w.maximized ? w.pw : w.w).append('\t').append(w.maximized ? w.ph : w.h).append('\t')
                .append(w.minimized ? 1 : 0).append('\t').append(w.maximized ? 1 : 0).append('\n');
        prefs.edit().putString("layout", sb.toString()).apply();
    }

    private void restoreLayout() {
        String s = prefs.getString("layout", "");
        int n = 0;
        for (String line : s.split("\n")) {
            String[] p = line.split("\t");
            if (p.length < 9) continue;
            try {
                open(new String[]{p[0], p[1], p[2]}, Integer.parseInt(p[3]), Integer.parseInt(p[4]),
                        Integer.parseInt(p[5]), Integer.parseInt(p[6]), "1".equals(p[7]), "1".equals(p[8]));
                n++;
            } catch (NumberFormatException e) { Log.w(TAG, "bad layout line ignored"); }
        }
        Log.i(TAG, "restored " + n + " window(s) from saved layout");
    }

    private static String rootCause(Throwable t) {
        while (t.getCause() != null) t = t.getCause();
        return t.getClass().getName() + ": " + t.getMessage();
    }
}
