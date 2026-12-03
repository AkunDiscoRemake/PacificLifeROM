package org.pacificlife.sideload;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.Toast;

import java.io.File;

import org.pacificlife.core.apk.Hashing;
import org.pacificlife.ui.Theme;
import org.pacificlife.ui.ThemePrefs;

/** APK details, compatibility verdict, signer warning, install/update and uninstall. */
public class DetailActivity extends Activity {
    private FrameLayout holder;
    private Theme theme;
    private File apk;
    private ApkInfo info;
    private String sha = "calculando…";
    private int progress;
    private boolean busy;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        theme = ThemePrefs.get(this);
        holder = new FrameLayout(this);
        setContentView(holder);
        apk = new File(getIntent().getStringExtra("apk"));
        info = ApkInfo.read(this, apk);
        render();
        if (info != null) {
            // Hashing can take seconds on a big APK: keep it off the UI thread.
            new Thread(() -> {
                String h;
                try { h = Hashing.sha256(apk); } catch (Exception e) { h = "erro: " + e.getMessage(); }
                final String hh = h;
                runOnUiThread(() -> { sha = hh; render(); });
            }).start();
        }
    }

    @Override protected void onResume() { super.onResume(); if (info != null && !busy) render(); }

    private void render() {
        DetailScreen.Actions a = new DetailScreen.Actions();
        a.back = new View.OnClickListener() { @Override public void onClick(View v) { finish(); } };
        a.theme = new View.OnClickListener() { @Override public void onClick(View v) { theme = theme.other(); ThemePrefs.set(DetailActivity.this, theme); render(); } };
        a.install = new View.OnClickListener() { @Override public void onClick(View v) { doInstall(); } };
        a.uninstall = new View.OnClickListener() {
            // The OS asks the user to confirm; we never uninstall silently.
            @Override public void onClick(View v) {
                startActivity(new Intent(Intent.ACTION_UNINSTALL_PACKAGE, Uri.parse("package:" + info.packageName)));
            }
        };
        holder.removeAllViews();
        holder.addView(DetailScreen.build(this, theme, info, info == null ? null : installedVersion(info.packageName), sha, progress, busy, a));
    }

    private void doInstall() {
        busy = true;
        progress = 0;
        render();
        new Thread(() -> {
            try {
                Installer.install(this, apk, pct -> runOnUiThread(() -> { progress = pct; render(); }));
            } catch (Exception e) {
                History.add(this, info.packageName, info.versionName, "FAILED: " + e.getMessage());
                runOnUiThread(() -> { Toast.makeText(this, "Falhou: " + e.getMessage(), Toast.LENGTH_LONG).show(); busy = false; render(); });
            }
        }).start();
    }

    private String installedVersion(String pkg) {
        try {
            PackageInfo p = getPackageManager().getPackageInfo(pkg, 0);
            return p.versionName + " (" + p.versionCode + ")";
        } catch (PackageManager.NameNotFoundException e) { return null; }
    }
}
