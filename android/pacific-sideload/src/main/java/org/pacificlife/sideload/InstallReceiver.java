package org.pacificlife.sideload;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.widget.Toast;

/**
 * Receives PackageInstaller session results. STATUS_PENDING_USER_ACTION means the OS
 * installer wants the user to confirm: we forward its own confirmation screen and never
 * try to confirm on the user's behalf.
 */
public class InstallReceiver extends BroadcastReceiver {
    static final String ACTION = "org.pacificlife.sideload.INSTALL_RESULT";

    @Override public void onReceive(Context ctx, Intent i) {
        int status = i.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE);
        String msg = i.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE);
        String pkg = i.getStringExtra(PackageInstaller.EXTRA_PACKAGE_NAME);
        if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            Intent confirm = i.getParcelableExtra(Intent.EXTRA_INTENT);
            if (confirm != null) {
                confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                ctx.startActivity(confirm);
            }
            return;
        }
        String result = status == PackageInstaller.STATUS_SUCCESS ? "SUCCESS" : "FAILED(" + status + "): " + msg;
        History.add(ctx, pkg, "", result);
        Toast.makeText(ctx, result, Toast.LENGTH_LONG).show();
    }
}
