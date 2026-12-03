package org.pacificlife.sideload;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Environment;
import android.view.View;
import android.widget.FrameLayout;

import java.io.File;
import java.util.*;

import org.pacificlife.ui.Theme;
import org.pacificlife.ui.ThemePrefs;

/** File explorer limited to directories and .apk files. */
public class MainActivity extends Activity {
    private File dir;
    private Theme theme;
    private FrameLayout holder;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        theme = ThemePrefs.get(this);
        holder = new FrameLayout(this);
        setContentView(holder);
        dir = Environment.getExternalStorageDirectory();
    }

    @Override protected void onResume() { super.onResume(); theme = ThemePrefs.get(this); refresh(); }

    private void open(File f) {
        if (f.isDirectory()) { dir = f; refresh(); }
        else startActivity(new Intent(this, DetailActivity.class).putExtra("apk", f.getAbsolutePath()));
    }

    private boolean atRoot() { return dir.getParentFile() == null || dir.equals(Environment.getExternalStorageDirectory()); }

    private void up() { if (!atRoot()) { dir = dir.getParentFile(); refresh(); } }

    @Override public void onBackPressed() { if (!atRoot()) up(); else super.onBackPressed(); }

    private void refresh() {
        List<BrowserScreen.Entry> entries = new ArrayList<>();
        String note = null;
        File[] fs = dir.listFiles();
        if (fs == null) note = "não foi possível listar (permissão de armazenamento?)";
        else {
            Arrays.sort(fs, (x, y) -> x.isDirectory() != y.isDirectory()
                    ? (x.isDirectory() ? -1 : 1) : x.getName().compareToIgnoreCase(y.getName()));
            for (final File f : fs) {
                if (f.isDirectory() || f.getName().toLowerCase(Locale.ROOT).endsWith(".apk"))
                    entries.add(new BrowserScreen.Entry(f.getName(), f.isDirectory(), new View.OnClickListener() {
                        @Override public void onClick(View v) { open(f); }
                    }));
            }
        }
        holder.removeAllViews();
        holder.addView(BrowserScreen.files(this, theme, dir.getAbsolutePath(), note, entries,
                atRoot() ? null : new View.OnClickListener() { @Override public void onClick(View v) { up(); } },
                new View.OnClickListener() { @Override public void onClick(View v) { startActivity(new Intent(MainActivity.this, HistoryActivity.class)); } },
                new View.OnClickListener() { @Override public void onClick(View v) { theme = theme.other(); ThemePrefs.set(MainActivity.this, theme); refresh(); } }));
    }
}
