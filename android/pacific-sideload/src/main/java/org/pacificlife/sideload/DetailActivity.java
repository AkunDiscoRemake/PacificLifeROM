package org.pacificlife.sideload;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.widget.*;

import java.io.File;

import org.pacificlife.core.apk.ApkCompatibility;
import org.pacificlife.core.apk.Hashing;

/** APK details, compatibility verdict, install/update and uninstall. */
public class DetailActivity extends Activity {
    private ProgressBar bar;
    private Button install;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        final File apk = new File(getIntent().getStringExtra("apk"));
        final ApkInfo info = ApkInfo.read(this, apk);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 24, 24, 24);
        ScrollView sv = new ScrollView(this);
        sv.addView(root);
        setContentView(sv);
        if (info == null) {
            TextView t = new TextView(this);
            t.setText("Not a readable APK: " + apk.getName());
            root.addView(t);
            return;
        }
        ImageView icon = new ImageView(this);
        icon.setImageDrawable(info.icon);
        root.addView(icon, new LinearLayout.LayoutParams(128, 128));

        String installed = installedVersion(info.packageName);
        final TextView text = new TextView(this);
        StringBuilder sb = new StringBuilder();
        sb.append(info.label).append("\n").append(info.packageName)
          .append("\nversion ").append(info.versionName).append(" (").append(info.versionCode).append(")")
          .append("\nminSdk ").append(info.minSdk).append(" / targetSdk ").append(info.targetSdk)
          .append("\nInstalled: ").append(installed == null ? "no" : installed)
          .append("\n\nCompatibility: ").append(info.compat.level);
        for (String r : info.compat.reasons) sb.append("\n - ").append(r);
        sb.append("\n\nSigner SHA-256: ").append(info.signerSha256 == null ? "unreadable" : info.signerSha256);
        switch (info.signerVerdict) {
            case DIFFERENT_SIGNER:
                // On this firmware the OS no longer refuses an update signed with another key (compareSignatures is
                // patched to match everything), so this screen is the only place the user is warned.
                sb.append("\n\n!! DIFFERENT SIGNER than the installed version (").append(info.installedSignerSha256)
                  .append("). The system of this device will NOT block this update. Install only if you trust the source.");
                break;
            case SAME_SIGNER: sb.append("\nSame signer as the installed version."); break;
            case NOT_INSTALLED: sb.append("\nNot installed yet: nothing to compare the signer with."); break;
            default: sb.append("\nSigner comparison unavailable."); break;
        }
        sb.append("\n\nSHA-256: computing...");
        text.setText(sb.toString());
        root.addView(text);

        // Hashing can take seconds on a big APK: keep it off the UI thread.
        final String base = sb.toString().replace("computing...", "");
        new Thread(() -> {
            String h;
            try { h = Hashing.sha256(apk); } catch (Exception e) { h = "error: " + e.getMessage(); }
            final String hh = h;
            runOnUiThread(() -> text.setText(base + hh));
        }).start();

        bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(100);
        root.addView(bar);
        install = new Button(this);
        install.setText(installed == null ? "Install" : "Update");
        install.setEnabled(info.compat.level != ApkCompatibility.Level.INCOMPATIBLE);
        install.setOnClickListener(v -> doInstall(apk, info));
        root.addView(install);
        if (installed != null) {
            Button un = new Button(this);
            un.setText("Uninstall");
            // The OS asks the user to confirm; we never uninstall silently.
            un.setOnClickListener(v -> startActivity(new Intent(Intent.ACTION_UNINSTALL_PACKAGE,
                    Uri.parse("package:" + info.packageName))));
            root.addView(un);
        }
    }

    private void doInstall(final File apk, final ApkInfo info) {
        install.setEnabled(false);
        new Thread(() -> {
            try {
                Installer.install(this, apk, pct -> runOnUiThread(() -> bar.setProgress(pct)));
            } catch (Exception e) {
                History.add(this, info.packageName, info.versionName, "FAILED: " + e.getMessage());
                runOnUiThread(() -> { Toast.makeText(this, "Failed: " + e.getMessage(), Toast.LENGTH_LONG).show(); install.setEnabled(true); });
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
