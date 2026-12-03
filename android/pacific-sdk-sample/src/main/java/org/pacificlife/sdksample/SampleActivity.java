package org.pacificlife.sdksample;

import android.app.Activity;
import android.graphics.Typeface;
import android.os.Bundle;
import android.widget.ScrollView;
import android.widget.TextView;

import org.pacificlife.sdk.Feature;
import org.pacificlife.sdk.PacificSdk;

/**
 * Minimal SDK consumer: shows what this device really supports and why. It is an ordinary app (not a priv-app), so
 * EMBEDDED_APP_WINDOWS is expected to read UNAVAILABLE here: the SDK reports the truth for THIS process.
 * The same report goes to logcat (tag PacificSdk) because VR panels cannot be screenshotted.
 */
public class SampleActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        PacificSdk.Runtime rt = PacificSdk.get(this);
        rt.logTo("PacificSdk");

        // Typical use: pick a code path from what is really available.
        String plan = rt.isAvailable(Feature.EMBEDDED_APP_WINDOWS)
                ? "plan: embed apps in windows"
                : "plan: single-window fallback (embedding not available to this app)";

        TextView tv = new TextView(this);
        tv.setTypeface(Typeface.MONOSPACE);
        tv.setTextSize(12f);
        tv.setPadding(24, 24, 24, 24);
        tv.setText(rt.describe() + "\n" + plan + "\n");
        ScrollView sv = new ScrollView(this);
        sv.addView(tv);
        setContentView(sv);
    }
}
