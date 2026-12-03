package org.pacificlife.sdksample;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.widget.FrameLayout;

import org.pacificlife.sdk.Feature;
import org.pacificlife.sdk.PacificSdk;
import org.pacificlife.ui.Theme;
import org.pacificlife.ui.ThemePrefs;

/**
 * Minimal SDK consumer: shows what this device really supports and why. It is an ordinary app (not a priv-app), so
 * EMBEDDED_APP_WINDOWS is expected to read UNAVAILABLE here: the SDK reports the truth for THIS process.
 * The same report goes to logcat (tag PacificSdk) because VR panels cannot be screenshotted.
 */
public class SampleActivity extends Activity {
    private FrameLayout holder;
    private Theme theme;
    private PacificSdk.Runtime rt;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        theme = ThemePrefs.get(this);
        rt = PacificSdk.get(this);
        rt.logTo("PacificSdk");
        holder = new FrameLayout(this);
        setContentView(holder);
        render();
    }

    private void render() {
        // Typical use: pick a code path from what is really available.
        String plan = rt.isAvailable(Feature.EMBEDDED_APP_WINDOWS)
                ? "plano: embutir apps em janelas"
                : "plano: janela única (embutir não está disponível para este app)";
        holder.removeAllViews();
        holder.addView(SampleScreen.build(this, theme, rt.features(), plan, new View.OnClickListener() {
            @Override public void onClick(View v) { theme = theme.other(); ThemePrefs.set(SampleActivity.this, theme); render(); }
        }));
    }
}
