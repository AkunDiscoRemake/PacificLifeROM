package org.pacificlife.sideload;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.widget.FrameLayout;

import org.pacificlife.ui.Theme;
import org.pacificlife.ui.ThemePrefs;

public class HistoryActivity extends Activity {
    private Theme theme;
    private FrameLayout holder;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        theme = ThemePrefs.get(this);
        holder = new FrameLayout(this);
        setContentView(holder);
        render();
    }

    private void render() {
        holder.removeAllViews();
        holder.addView(BrowserScreen.history(this, theme, History.all(this),
                new View.OnClickListener() { @Override public void onClick(View v) { finish(); } },
                new View.OnClickListener() { @Override public void onClick(View v) { theme = theme.other(); ThemePrefs.set(HistoryActivity.this, theme); render(); } }));
    }
}
