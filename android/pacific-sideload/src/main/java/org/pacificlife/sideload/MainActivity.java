package org.pacificlife.sideload;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Environment;
import android.view.View;
import android.widget.*;

import java.io.File;
import java.util.*;

/** File explorer limited to directories and .apk files. */
public class MainActivity extends Activity {
    private File dir;
    private TextView path;
    private ListView list;
    private final List<File> entries = new ArrayList<>();

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        Button hist = new Button(this);
        hist.setText("History");
        hist.setOnClickListener(v -> startActivity(new Intent(this, HistoryActivity.class)));
        path = new TextView(this);
        list = new ListView(this);
        root.addView(hist);
        root.addView(path);
        root.addView(list);
        setContentView(root);
        list.setOnItemClickListener((a, v, pos, id) -> open(entries.get(pos)));
        dir = Environment.getExternalStorageDirectory();
        refresh();
    }

    private void open(File f) {
        if (f.isDirectory()) { dir = f; refresh(); }
        else startActivity(new Intent(this, DetailActivity.class).putExtra("apk", f.getAbsolutePath()));
    }

    @Override public void onBackPressed() {
        File up = dir.getParentFile();
        if (up != null && !dir.equals(Environment.getExternalStorageDirectory())) { dir = up; refresh(); }
        else super.onBackPressed();
    }

    private void refresh() {
        path.setText(dir.getAbsolutePath());
        entries.clear();
        File[] fs = dir.listFiles();
        if (fs == null) { path.setText(dir + "  (cannot be listed: storage permission?)"); }
        else {
            Arrays.sort(fs, (x, y) -> x.isDirectory() != y.isDirectory()
                    ? (x.isDirectory() ? -1 : 1) : x.getName().compareToIgnoreCase(y.getName()));
            for (File f : fs) if (f.isDirectory() || f.getName().toLowerCase(Locale.ROOT).endsWith(".apk")) entries.add(f);
        }
        List<String> names = new ArrayList<>();
        for (File f : entries) names.add((f.isDirectory() ? "[DIR] " : "") + f.getName());
        list.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, names));
    }
}
