package org.pacificlife.sdk;

import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;

/** Probe backed by the real device. */
public final class AndroidProbe implements Probe {
    private final Context ctx;
    private final CompanionState companion;

    public AndroidProbe(Context ctx, CompanionState companion) {
        this.ctx = ctx.getApplicationContext() != null ? ctx.getApplicationContext() : ctx;
        this.companion = companion;
    }

    @Override public String deviceCodename() { return Build.DEVICE; }

    @Override public boolean hasPackage(String packageName) {
        try { ctx.getPackageManager().getPackageInfo(packageName, 0); return true; }
        catch (PackageManager.NameNotFoundException e) { return false; }
    }

    @Override public boolean hasClass(String className) {
        try { Class.forName(className); return true; } catch (Throwable t) { return false; }
    }

    @Override public boolean hasSystemFeature(String name) { return ctx.getPackageManager().hasSystemFeature(name); }

    @Override public boolean hasPermissionGranted(String permission) {
        return ctx.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED;
    }

    @Override public CompanionState companion() { return companion; }
}
