package org.pacificlife.sideload;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInstaller;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/** Streams an APK into an official PackageInstaller session and commits it. */
final class Installer {
    interface Progress { void onProgress(int percent); }

    private Installer() {}

    /** Blocking: call from a worker thread. The OS then shows its own confirmation. */
    static void install(Context c, File apk, Progress p) throws IOException {
        PackageInstaller pi = c.getPackageManager().getPackageInstaller();
        int id = pi.createSession(new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL));
        try (PackageInstaller.Session s = pi.openSession(id)) {
            long total = apk.length(), done = 0;
            try (InputStream in = new FileInputStream(apk);
                 OutputStream out = s.openWrite("base.apk", 0, total)) {
                byte[] buf = new byte[256 * 1024];
                int n;
                while ((n = in.read(buf)) > 0) {
                    out.write(buf, 0, n);
                    done += n;
                    p.onProgress(total == 0 ? 100 : (int) (done * 100 / total));
                }
                s.fsync(out);
            }
            Intent cb = new Intent(c, InstallReceiver.class).setAction(InstallReceiver.ACTION);
            PendingIntent pe = PendingIntent.getBroadcast(c, id, cb, PendingIntent.FLAG_UPDATE_CURRENT);
            s.commit(pe.getIntentSender());
        } catch (IOException | RuntimeException e) {
            pi.abandonSession(id);
            throw e;
        }
    }
}
