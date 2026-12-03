package org.pacificlife.performance;

import android.content.Context;
import android.view.View;
import java.util.ArrayList;
import java.util.List;
import org.pacificlife.ui.PreviewInstrumentation;
import org.pacificlife.ui.Theme;

/** adb shell am instrument -w org.pacificlife.performance/.PerformancePreview : renders the real screen with real data. */
public class PerformancePreview extends PreviewInstrumentation {
    @Override protected List<Screen> screens() {
        List<Screen> l = new ArrayList<>();
        l.add(new Screen("performance", new Factory() {
            @Override public View build(Context ctx, Theme t) {
                Sampler sm = new Sampler();
                sm.sample();
                try { Thread.sleep(400); } catch (InterruptedException ignored) { }   // CPU % needs two samples
                return PerformanceScreen.build(ctx, t, sm.sample(), null);
            }
        }));
        return l;
    }
}
