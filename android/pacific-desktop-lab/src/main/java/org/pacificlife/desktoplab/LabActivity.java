package org.pacificlife.desktoplab;

import android.app.Activity;
import android.app.ActivityOptions;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.ImageReader;
import android.os.Bundle;
import android.util.Log;
import android.view.Display;
import android.widget.ScrollView;
import android.widget.TextView;

import java.lang.reflect.Method;
import java.util.Arrays;

/**
 * Experiment B (investigation only): what does an UNPRIVILEGED app get when it tries to
 * use virtual displays on Android 7.1.1 / Oculus Go? Every step is reported with the exact
 * exception, because the failure message is the finding. Nothing here bypasses a check.
 * Results go to logcat (tag PacificLab) since VR panels cannot be screenshotted.
 */
public class LabActivity extends Activity {
    private static final String TAG = "PacificLab";
    private final StringBuilder out = new StringBuilder();
    private TextView tv;

    private void log(String s) { Log.i(TAG, s); out.append(s).append('\n'); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        tv = new TextView(this);
        tv.setTextSize(12f);
        ScrollView sv = new ScrollView(this);
        sv.addView(tv);
        setContentView(sv);
        new Thread(this::run).start();
    }

    private void run() {
        try { probeApis(); } catch (Throwable t) { log("probeApis crashed: " + t); }
        int[][] variants = {
            {0},
            {DisplayManager.VIRTUAL_DISPLAY_FLAG_OWN_CONTENT_ONLY},
            {DisplayManager.VIRTUAL_DISPLAY_FLAG_PUBLIC | DisplayManager.VIRTUAL_DISPLAY_FLAG_OWN_CONTENT_ONLY},
            {DisplayManager.VIRTUAL_DISPLAY_FLAG_PRESENTATION},
        };
        for (int[] v : variants) {
            try { tryDisplay(v[0]); } catch (Throwable t) { log("tryDisplay(flags=" + v[0] + ") crashed: " + t); }
        }
        runOnUiThread(() -> { try { activityViewTest(); } catch (Throwable t) { log("activityViewTest crashed: " + t); } tv.setText(out.toString()); });
        try { stackOnDisplayTest(); } catch (Throwable t) { log("stackOnDisplayTest crashed: " + t); }
        log("DONE");
    }

    /** The Android 7 mechanism for embedding an app: hidden android.app.ActivityView. */
    private void activityViewTest() throws Exception {
        log("== ActivityView (hidden class) construction");
        try {
            Class<?> c = Class.forName("android.app.ActivityView");
            final android.view.View v = (android.view.View) c.getConstructor(Context.class).newInstance(this);
            addContentView(v, new android.view.ViewGroup.LayoutParams(640, 360));
            log("  ActivityView constructed OK (container created)");
            v.postDelayed(() -> {
                try {
                    Intent i = new Intent().setComponent(new ComponentName("org.pacificlife.performance",
                            "org.pacificlife.performance.MainActivity"));
                    c.getMethod("startActivity", Intent.class).invoke(v, i);
                    log("  ActivityView.startActivity: no exception (verify with am stack list)");
                } catch (Throwable t) { log("  ActivityView.startActivity FAILED: " + rootCause(t)); }
            }, 2000);
        } catch (Throwable t) {
            log("  ActivityView construction FAILED: " + rootCause(t));
        }
    }

    private void stackOnDisplayTest() throws Exception {
        log("== IActivityManager.createStackOnDisplay(0)");
        try {
            Object am = Class.forName("android.app.ActivityManagerNative").getMethod("getDefault").invoke(null);
            Object r = Class.forName("android.app.IActivityManager").getMethod("createStackOnDisplay", int.class).invoke(am, 0);
            log("  returned: " + r);
        } catch (Throwable t) { log("  FAILED: " + rootCause(t)); }
    }

    private static String rootCause(Throwable t) {
        while (t.getCause() != null) t = t.getCause();
        return t.getClass().getName() + ": " + t.getMessage();
    }

    private void probeApis() throws Exception {
        log("== API presence (reflection, on-device framework)");
        for (String c : new String[]{"android.app.ActivityView", "android.app.ActivityContainer",
                "android.app.IActivityContainer", "android.app.ActivityManagerNative"}) {
            try { Class.forName(c); log("class " + c + " : PRESENT"); }
            catch (Throwable t) { log("class " + c + " : " + t.getClass().getSimpleName()); }
        }
        for (Method m : ActivityOptions.class.getDeclaredMethods()) {
            String n = m.getName().toLowerCase();
            if (n.contains("display") || n.contains("stack") || n.contains("windowing"))
                log("ActivityOptions." + m.getName() + Arrays.toString(m.getParameterTypes()));
        }
        Class<?> amn = Class.forName("android.app.ActivityManagerNative");
        Object am = amn.getMethod("getDefault").invoke(null);
        for (Method m : Class.forName("android.app.IActivityManager").getDeclaredMethods()) {
            String n = m.getName().toLowerCase();
            if (n.contains("container") || n.contains("ondisplay") || n.contains("createstack"))
                log("IActivityManager." + m.getName() + Arrays.toString(m.getParameterTypes()));
        }
        log("ActivityManager proxy: " + (am == null ? "null" : am.getClass().getName()));
    }

    private void tryDisplay(int flags) throws Exception {
        log("== createVirtualDisplay flags=0x" + Integer.toHexString(flags));
        DisplayManager dm = (DisplayManager) getSystemService(Context.DISPLAY_SERVICE);
        ImageReader ir = ImageReader.newInstance(1280, 720, PixelFormat.RGBA_8888, 2);
        VirtualDisplay vd;
        try {
            vd = dm.createVirtualDisplay("pacific-lab-" + flags, 1280, 720, 240, ir.getSurface(), flags);
        } catch (Throwable t) {
            log("  createVirtualDisplay FAILED: " + t);
            ir.close();
            return;
        }
        if (vd == null) { log("  createVirtualDisplay returned null"); ir.close(); return; }
        Display d = vd.getDisplay();
        log("  created: displayId=" + d.getDisplayId() + " flags=0x" + Integer.toHexString(d.getFlags()));

        Intent i = new Intent().setComponent(new ComponentName("org.pacificlife.performance",
                "org.pacificlife.performance.MainActivity")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        // Attempt 1: ActivityOptions.setLaunchDisplayId (hidden), only if it exists on this build.
        try {
            ActivityOptions o = ActivityOptions.makeBasic();
            Method m = ActivityOptions.class.getMethod("setLaunchDisplayId", int.class);
            m.invoke(o, d.getDisplayId());
            startActivity(i, o.toBundle());
            log("  setLaunchDisplayId launch: no exception (verify with dumpsys)");
        } catch (NoSuchMethodException e) {
            log("  setLaunchDisplayId: method does NOT exist on this build");
        } catch (Throwable t) {
            log("  setLaunchDisplayId launch FAILED: " + t);
        }
        // Attempt 2: a display context. In API 25 this changes metrics, not the target stack.
        try {
            createDisplayContext(d).startActivity(i);
            log("  displayContext.startActivity: no exception (verify with dumpsys)");
        } catch (Throwable t) {
            log("  displayContext.startActivity FAILED: " + t);
        }
        try { Thread.sleep(2500); } catch (InterruptedException ignored) { }
        log("  (check: adb shell am stack list; dumpsys display)");
        Thread.sleep(500);
        vd.release();
        ir.close();
    }
}
