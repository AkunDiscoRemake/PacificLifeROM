package org.pacificlife.sideload;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import android.os.Build;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Enumeration;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import org.pacificlife.core.apk.ApkCompatibility;
import org.pacificlife.core.apk.ApkVerifier;
import org.pacificlife.core.apk.Fingerprint;

/** What we can tell about an APK file before installing it, using only public APIs. */
final class ApkInfo {
    String packageName, label, versionName;
    long versionCode;
    int minSdk, targetSdk;
    Drawable icon;
    ApkCompatibility.Result compat;
    /** SHA-256 of the signing certificate of the APK file (null if it cannot be read). */
    String signerSha256;
    /** SHA-256 of the signing certificate of the INSTALLED package with the same name (null if not installed). */
    String installedSignerSha256;
    ApkVerifier.SignerVerdict signerVerdict = ApkVerifier.SignerVerdict.UNKNOWN;

    /** @return null if the file is not a parseable APK. */
    static ApkInfo read(Context ctx, File apk) {
        PackageManager pm = ctx.getPackageManager();
        PackageInfo pi = pm.getPackageArchiveInfo(apk.getAbsolutePath(), PackageManager.GET_SIGNATURES);
        if (pi == null || pi.applicationInfo == null) return null;
        ApplicationInfo ai = pi.applicationInfo;
        // Without these two, loadLabel/loadIcon cannot find the archive's resources.
        ai.sourceDir = apk.getAbsolutePath();
        ai.publicSourceDir = apk.getAbsolutePath();

        ApkInfo r = new ApkInfo();
        r.packageName = pi.packageName;
        r.versionName = pi.versionName;
        r.versionCode = pi.versionCode;
        r.label = String.valueOf(ai.loadLabel(pm));
        r.icon = ai.loadIcon(pm);
        r.minSdk = ai.minSdkVersion;
        r.targetSdk = ai.targetSdkVersion;
        r.compat = ApkCompatibility.evaluate(r.minSdk, r.targetSdk, nativeAbis(apk),
                Build.VERSION.SDK_INT, Arrays.asList(Build.SUPPORTED_ABIS));
        r.signerSha256 = firstSigner(pi);
        r.installedSignerSha256 = installedSigner(pm, pi.packageName);
        r.signerVerdict = ApkVerifier.compareSigners(r.installedSignerSha256, r.signerSha256);
        return r;
    }

    private static String firstSigner(PackageInfo pi) {
        return pi.signatures == null || pi.signatures.length == 0 ? null : Fingerprint.sha256Hex(pi.signatures[0].toByteArray());
    }

    private static String installedSigner(PackageManager pm, String pkg) {
        try { return firstSigner(pm.getPackageInfo(pkg, PackageManager.GET_SIGNATURES)); }
        catch (PackageManager.NameNotFoundException e) { return null; }
    }

    private static List<String> nativeAbis(File apk) {
        List<String> abis = new ArrayList<>();
        try (ZipFile z = new ZipFile(apk)) {
            Enumeration<? extends ZipEntry> e = z.entries();
            while (e.hasMoreElements()) {
                String n = e.nextElement().getName();
                if (n.startsWith("lib/") && n.indexOf('/', 4) > 0) {
                    String abi = n.substring(4, n.indexOf('/', 4));
                    if (!abis.contains(abi)) abis.add(abi);
                }
            }
        } catch (java.io.IOException ignored) { /* unreadable zip: treated as no native code */ }
        return abis;
    }
}
