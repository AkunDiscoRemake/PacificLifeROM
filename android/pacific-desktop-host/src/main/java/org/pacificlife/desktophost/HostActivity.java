package org.pacificlife.desktophost;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.lang.reflect.Method;

/**
 * Pacific Desktop Host (experiment, needs priv-app): embeds three REAL Android apps side by
 * side, each inside its own hidden android.app.ActivityView (= own virtual display + stack).
 * Nothing is faked: every pane is a separate process/task. Reflection is used because
 * ActivityView is not in the public SDK. Results are logged to logcat (tag PacificHost)
 * and shown in the status line, because VR panels cannot be screenshotted.
 *
 * Open question this answers on the device: can three activities in three containers be
 * RESUMED at once on Android 7.1.1? That is checked from outside with `dumpsys activity`.
 */
public class HostActivity extends Activity {
    private static final String TAG = "PacificHost";
    private static final String[][] APPS = {
        {"org.pacificlife.performance", "org.pacificlife.performance.MainActivity"},
        {"org.pacificlife.sideload", "org.pacificlife.sideload.MainActivity"},
        {"org.pacificlife.desktoplab", "org.pacificlife.desktoplab.LabActivity"},
    };
    private static final int MAX_TRIES = 20;
    private final Handler h = new Handler(Looper.getMainLooper());
    private TextView status;
    private final boolean[] started = new boolean[APPS.length];

    private void say(String s) {
        Log.i(TAG, s);
        if (status != null) status.append(s + "\n");
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        status = new TextView(this);
        status.setTextSize(11f);
        root.addView(status);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        root.addView(row, new LinearLayout.LayoutParams(-1, 0, 1f));
        setContentView(root);

        Class<?> av;
        try { av = Class.forName("android.app.ActivityView"); }
        catch (Throwable t) { say("ActivityView class missing: " + t); return; }

        for (int i = 0; i < APPS.length; i++) {
            final int idx = i;
            try {
                View v = (View) av.getConstructor(Context.class).newInstance(this);
                row.addView(v, new LinearLayout.LayoutParams(0, -1, 1f));
                say("pane " + i + ": ActivityView created (permission OK)");
                tryStart(av, v, idx, 0);
            } catch (Throwable t) {
                say("pane " + i + ": construction FAILED: " + rootCause(t));
            }
        }
    }

    /** startActivity throws until the view's virtual display is ready, so retry. */
    private void tryStart(final Class<?> av, final View v, final int idx, final int attempt) {
        h.postDelayed(() -> {
            try {
                Intent in = new Intent().setComponent(new ComponentName(APPS[idx][0], APPS[idx][1]))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                Method m = av.getMethod("startActivity", Intent.class);
                m.invoke(v, in);
                started[idx] = true;
                say("pane " + idx + ": startActivity OK (" + APPS[idx][0] + ") after " + (attempt + 1) + " tries");
            } catch (Throwable t) {
                if (attempt + 1 < MAX_TRIES) tryStart(av, v, idx, attempt + 1);
                else say("pane " + idx + ": startActivity FAILED: " + rootCause(t));
            }
        }, attempt == 0 ? 1500 : 500);
    }

    private static String rootCause(Throwable t) {
        while (t.getCause() != null) t = t.getCause();
        return t.getClass().getName() + ": " + t.getMessage();
    }
}
