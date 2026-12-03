package org.pacificlife.ui;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.View.MeasureSpec;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * Renders screens to PNG INSIDE the device, with its real fonts and density, no Activity and no headset needed.
 * (VR panels cannot be captured with screencap; this draws the View tree into a Bitmap instead.)
 *
 * An app subclasses this, declares it as an {@code <instrumentation>} on itself, and runs
 *   adb shell am instrument -w <package>/<subclass>
 * Output: /sdcard/Android/data/<package>/files/preview/<screen>_<theme>.png (2560x1440, what the Go's 2D panel is).
 */
public abstract class PreviewInstrumentation extends Instrumentation {
    public interface Factory { View build(Context ctx, Theme theme); }

    public static final class Screen {
        public final String name; public final Factory factory;
        public Screen(String name, Factory factory) { this.name = name; this.factory = factory; }
    }

    protected abstract List<Screen> screens();

    @Override public void onCreate(Bundle args) { super.onCreate(args); start(); }

    @Override public void onStart() {
        super.onStart();
        final Context ctx = getTargetContext();
        final File dir = new File(ctx.getExternalFilesDir(null), "preview");
        dir.mkdirs();
        final List<String> written = new ArrayList<>();
        final List<String> failed = new ArrayList<>();
        for (final Theme theme : new Theme[]{Theme.GLASS, Theme.SPECTRUM}) {
            for (final Screen s : screens()) {
                runOnMainSync(new Runnable() { @Override public void run() {
                    try {
                        View v = s.factory.build(ctx, theme);
                        int w = 2560, h = 1440;
                        v.measure(MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY));
                        v.layout(0, 0, w, h);
                        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
                        v.draw(new Canvas(b));
                        File f = new File(dir, s.name + "_" + theme.name.toLowerCase() + ".png");
                        FileOutputStream o = new FileOutputStream(f);
                        b.compress(Bitmap.CompressFormat.PNG, 100, o);
                        o.close();
                        b.recycle();
                        written.add(f.getName());
                    } catch (Throwable t) {
                        failed.add(s.name + "/" + theme.name + ": " + t);
                        Log.e("PacificPreview", "render failed " + s.name, t);
                    }
                } });
            }
        }
        Log.i("PacificPreview", "wrote " + written + " to " + dir + (failed.isEmpty() ? "" : "  FAILED " + failed));
        Bundle result = new Bundle();
        result.putString("dir", dir.getAbsolutePath());
        result.putString("written", written.toString());
        result.putString("failed", failed.toString());
        finish(failed.isEmpty() ? Activity.RESULT_OK : Activity.RESULT_CANCELED, result);
    }
}
