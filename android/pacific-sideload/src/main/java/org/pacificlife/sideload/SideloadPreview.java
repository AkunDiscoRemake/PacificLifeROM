package org.pacificlife.sideload;

import android.content.Context;
import android.view.View;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.pacificlife.core.apk.ApkVerifier;
import org.pacificlife.ui.PreviewInstrumentation;
import org.pacificlife.ui.Theme;

/** adb shell am instrument -w org.pacificlife.sideload/.SideloadPreview. Uses this app's own APK as the sample file. */
public class SideloadPreview extends PreviewInstrumentation {
    private static ApkInfo own(Context c) { return ApkInfo.read(c, new File(c.getApplicationInfo().sourceDir)); }

    @Override protected List<Screen> screens() {
        List<Screen> l = new ArrayList<>();
        l.add(new Screen("files", new Factory() {
            @Override public View build(Context c, Theme t) {
                List<BrowserScreen.Entry> e = new ArrayList<>();
                for (String d : new String[]{"Download", "Oculus", "Pictures"}) e.add(new BrowserScreen.Entry(d, true, null));
                for (String a : new String[]{"pacific-performance-debug.apk", "firefox-reality-1.4.apk", "um-nome-bem-comprido-de-apk-para-testar-o-corte-no-meio-v2.3.1.apk"})
                    e.add(new BrowserScreen.Entry(a, false, null));
                return BrowserScreen.files(c, t, "/sdcard/Download", null, e, null, null, null);
            }
        }));
        l.add(new Screen("detail_same", new Factory() {
            @Override public View build(Context c, Theme t) {
                ApkInfo i = own(c);
                if (i != null) i.signerVerdict = ApkVerifier.SignerVerdict.SAME_SIGNER;
                return DetailScreen.build(c, t, i, "1.0 (1)", "9f2c4be7a1d03c5588e0f3b1aa04c7d2e6b94f10c3d85a7720e1b6c4d93f8a55", 0, false, new DetailScreen.Actions());
            }
        }));
        l.add(new Screen("detail_differentsigner", new Factory() {
            @Override public View build(Context c, Theme t) {
                ApkInfo i = own(c);
                if (i != null) i.signerVerdict = ApkVerifier.SignerVerdict.DIFFERENT_SIGNER;
                return DetailScreen.build(c, t, i, "0.9 (1)", "9f2c4be7a1d03c5588e0f3b1aa04c7d2e6b94f10c3d85a7720e1b6c4d93f8a55", 64, true, new DetailScreen.Actions());
            }
        }));
        l.add(new Screen("history", new Factory() {
            @Override public View build(Context c, Theme t) {
                return BrowserScreen.history(c, t, Arrays.asList(
                        "2026-12-03 16:40 | org.pacificlife.performance 1.0 | SUCCESS",
                        "2026-12-03 16:12 | org.mozilla.vrbrowser 1.4 | FAILED: INSTALL_FAILED_OLDER_SDK",
                        "2026-12-02 21:05 | org.pacificlife.sideload 1.0 | SUCCESS"), null, null);
            }
        }));
        return l;
    }
}
