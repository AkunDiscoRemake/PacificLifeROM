package org.pacificlife.sdksample;

import android.content.Context;
import android.view.View;
import java.util.ArrayList;
import java.util.List;
import org.pacificlife.sdk.PacificSdk;
import org.pacificlife.ui.PreviewInstrumentation;
import org.pacificlife.ui.Theme;

/** adb shell am instrument -w org.pacificlife.sdksample/.SamplePreview */
public class SamplePreview extends PreviewInstrumentation {
    @Override protected List<Screen> screens() {
        List<Screen> l = new ArrayList<>();
        l.add(new Screen("sdk", new Factory() {
            @Override public View build(Context c, Theme t) {
                return SampleScreen.build(c, t, PacificSdk.get(c).features(), "plano: janela única (pré-visualização)", null);
            }
        }));
        return l;
    }
}
