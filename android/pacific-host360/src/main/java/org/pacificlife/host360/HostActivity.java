package org.pacificlife.host360;

import android.app.NativeActivity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.LinearLayout;

import org.pacificlife.ui.Icons;
import org.pacificlife.ui.Theme;
import org.pacificlife.ui.Ui;
import org.pacificlife.ui.Ui.Style;
import org.pacificlife.ui.Ui.Tone;

/**
 * Java half of Pacific 360. The native half (host360.cpp) owns VR mode, the 360 sky and the controller ray; this class
 * draws the launcher panel into a Bitmap with the pacific-ui kit and launches apps. All methods called from native code
 * are tiny and thread-safe: the native render thread never touches a View.
 */
public class HostActivity extends NativeActivity {
    static final int W = 2560, H = 1440;   // = the 2560x1440 panel at density 3 the pacific-ui kit is designed for
    private static final int COLS = 3, ROWS = 2;
    private static final String[][] TILES = {   // label, package
            {"Arquivos", "org.pacificlife.files"}, {"Sideload", "org.pacificlife.sideload"}, {"Performance", "org.pacificlife.performance"},
            {"SDK", "org.pacificlife.sdksample"}, {"Desktop 2D", "org.pacificlife.desktop.host"}, {"Sair", null}};
    private static final int MARGIN = 72, TOP = 260, GAP = 36, PAD_TOP = 48;   // px; must match build() below: native hit-testing calls tileAt()

    private volatile Bitmap ready;
    private volatile boolean busy;

    static { System.loadLibrary("vrapi"); System.loadLibrary("pacific360"); }

    @Override protected void onCreate(Bundle b) { super.onCreate(b); request(-1); }

    // ---- called from the native render thread ----

    /** Ask for a fresh panel bitmap with tile {@code hover} highlighted (-1 = none). Cheap: returns at once. */
    public void request(final int hover) {
        if (busy) return;
        busy = true;
        runOnUiThread(new Runnable() { @Override public void run() {
            try {
                View v = build(hover);
                v.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
                v.layout(0, 0, W, H);
                Bitmap bm = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
                v.draw(new Canvas(bm));
                ready = bm;
            } catch (Throwable t) { Log.e("Pacific360", "panel render failed", t); }
            busy = false;
        } });
    }

    /** The newest rendered panel, once; null if nothing new. */
    public Bitmap take() { Bitmap b = ready; ready = null; return b; }

    /** Tile under panel coordinates (u,v in 0..1, v=0 at the top), or -1. */
    public int tileAt(float u, float v) {
        float x = u * W, y = v * H;
        float tw = (W - 2f * MARGIN - (COLS - 1) * GAP) / COLS, th = (H - TOP - MARGIN - (ROWS - 1) * GAP) / ROWS;
        for (int i = 0; i < TILES.length; i++) {
            float l = MARGIN + (i % COLS) * (tw + GAP), t = TOP + (i / COLS) * (th + GAP);
            if (x >= l && x <= l + tw && y >= t && y <= t + th) return i;
        }
        return -1;
    }

    public void activate(final int tile) {
        if (tile < 0 || tile >= TILES.length) return;
        runOnUiThread(new Runnable() { @Override public void run() {
            String pkg = TILES[tile][1];
            if (pkg == null) { finish(); return; }
            Intent i = getPackageManager().getLaunchIntentForPackage(pkg);
            if (i == null) { Log.w("Pacific360", pkg + " is not installed"); return; }
            Log.i("Pacific360", "launching " + pkg);
            startActivity(i);
        } });
    }

    // ---- the panel ----

    private View build(int hover) {
        Theme t = Theme.GLASS;
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackground(Ui.glass(this, t, 40));
        root.setPadding(MARGIN, PAD_TOP, MARGIN, MARGIN);
        root.addView(Ui.header(this, t, Icons.windows(t.accent), "Pacific 360", "Protótipo: fundo 360 próprio. Aponte o controle e puxe o gatilho.", null));
        View sp = new View(this);
        root.addView(sp, new LinearLayout.LayoutParams(1, TOP - PAD_TOP - Ui.dp(this, 56)));
        LinearLayout grid = new LinearLayout(this);
        grid.setOrientation(LinearLayout.VERTICAL);
        root.addView(grid, new LinearLayout.LayoutParams(-1, -1));
        for (int r = 0; r < ROWS; r++) {
            LinearLayout row = new LinearLayout(this);
            for (int c = 0; c < COLS; c++) {
                int i = r * COLS + c;
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -1, 1f);
                lp.setMargins(c == 0 ? 0 : GAP / 2, 0, c == COLS - 1 ? 0 : GAP / 2, 0);
                row.addView(tile(t, i, i == hover), lp);
            }
            grid.addView(row, new LinearLayout.LayoutParams(-1, 0, 1f));
            if (r < ROWS - 1) grid.addView(new View(this), new LinearLayout.LayoutParams(1, GAP));
        }
        return root;
    }

    private View tile(Theme t, int i, boolean hot) {
        String label = TILES[i][0], pkg = TILES[i][1];
        boolean installed = pkg == null || getPackageManager().getLaunchIntentForPackage(pkg) != null;
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setGravity(android.view.Gravity.CENTER);
        android.graphics.drawable.GradientDrawable bg = Ui.glass(this, t, 28);
        if (hot) { bg.setColor(0x55FFFFFF); bg.setStroke(9, t.accent); }
        l.setBackground(bg);
        l.addView(Ui.icon(this, pkg == null ? Icons.back(t.accent2) : Icons.windows(hot ? t.accent : t.textSecondary), 72));
        l.addView(Ui.text(this, t, label, Style.TITLE), Ui.lp(this, -2, -2, 0, 12, 0, 0));
        if (!installed) l.addView(Ui.colored(this, t, "não instalado", Style.CAPTION, Tone.WARN), Ui.lp(this, -2, -2, 0, 6, 0, 0));
        return l;
    }
}
