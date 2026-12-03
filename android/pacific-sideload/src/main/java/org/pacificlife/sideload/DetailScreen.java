package org.pacificlife.sideload;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.pacificlife.core.apk.ApkCompatibility;
import org.pacificlife.core.apk.ApkVerifier;
import org.pacificlife.ui.Icons;
import org.pacificlife.ui.Theme;
import org.pacificlife.ui.Ui;
import org.pacificlife.ui.Ui.Style;
import org.pacificlife.ui.Ui.Tone;

/** APK details: what it is, whether it can run here, WHO SIGNED IT (compared with the installed version), and the actions. */
final class DetailScreen {
    private DetailScreen() {}

    static final class Actions {
        View.OnClickListener install, uninstall, back, theme;
    }

    static View build(Context c, Theme t, ApkInfo info, String installedVersion, String sha256, int progressPct, boolean busy, Actions a) {
        LinearLayout root = new LinearLayout(c);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackground(Ui.page(t));
        int pad = Ui.dp(c, 24);
        root.setPadding(pad, Ui.dp(c, 18), pad, Ui.dp(c, 16));

        LinearLayout actions = new LinearLayout(c);
        actions.setGravity(Gravity.CENTER_VERTICAL);
        actions.addView(Ui.button(c, t, "Voltar", false, a.back), Ui.lp(c, -2, -2, 10, 0, 0, 0));
        actions.addView(Ui.button(c, t, "Tema: " + t.name, false, a.theme), Ui.lp(c, -2, -2, 10, 0, 0, 0));
        root.addView(Ui.header(c, t, Icons.apk(t.accent), "Detalhes do APK", info == null ? "arquivo não legível" : info.packageName, actions));

        if (info == null) {
            LinearLayout card = Ui.card(c, t);
            card.addView(Ui.text(c, t, "Este arquivo não é um APK legível.", Style.HEADING));
            root.addView(card, Ui.lp(c, -1, -2, 0, 14, 0, 0));
            return root;
        }

        LinearLayout cols = new LinearLayout(c);
        // left: identity
        LinearLayout id = Ui.card(c, t);
        LinearLayout top = new LinearLayout(c);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(Ui.icon(c, info.icon, 72));
        LinearLayout nm = new LinearLayout(c);
        nm.setOrientation(LinearLayout.VERTICAL);
        nm.addView(Ui.text(c, t, info.label, Style.HEADING));
        nm.addView(Ui.text(c, t, "versão " + info.versionName + " (" + info.versionCode + ")", Style.CAPTION), Ui.lp(c, -2, -2, 0, 4, 0, 0));
        top.addView(nm, Ui.lp(c, 0, -2, 14, 0, 0, 0).weightOf(1f));
        id.addView(top);
        Tone ct = info.compat.level == ApkCompatibility.Level.COMPATIBLE ? Tone.GOOD : info.compat.level == ApkCompatibility.Level.WARNING ? Tone.WARN : Tone.BAD;
        LinearLayout pills = new LinearLayout(c);
        pills.addView(Ui.pill(c, t, info.compat.level.name(), ct));
        pills.addView(Ui.pill(c, t, "API " + info.minSdk + "–" + info.targetSdk, Tone.NEUTRAL), Ui.lp(c, -2, -2, 8, 0, 0, 0));
        pills.addView(Ui.pill(c, t, installedVersion == null ? "não instalado" : "instalado " + installedVersion, installedVersion == null ? Tone.NEUTRAL : Tone.ACCENT), Ui.lp(c, -2, -2, 8, 0, 0, 0));
        id.addView(pills, Ui.lp(c, -2, -2, 0, 12, 0, 0));
        for (String r : info.compat.reasons) {
            TextView tv = Ui.text(c, t, "• " + r, Style.CAPTION);
            id.addView(tv, Ui.lp(c, -1, -2, 0, 6, 0, 0));
        }
        cols.addView(id, Ui.lp(c, 0, -2, 0, 0, 10, 0).weightOf(1f));

        // right: signer + hash + install
        LinearLayout right = new LinearLayout(c);
        right.setOrientation(LinearLayout.VERTICAL);
        LinearLayout sig = Ui.card(c, t);
        boolean diff = info.signerVerdict == ApkVerifier.SignerVerdict.DIFFERENT_SIGNER;
        LinearLayout sh = new LinearLayout(c);
        sh.setGravity(Gravity.CENTER_VERTICAL);
        sh.addView(Ui.icon(c, diff ? Icons.warning(t.bad) : Icons.check(t.good), 26));
        sh.addView(Ui.text(c, t, "ASSINATURA", Style.CAPTION), Ui.lp(c, -2, -2, 10, 0, 0, 0));
        sig.addView(sh);
        String verdict;
        switch (info.signerVerdict) {
            case DIFFERENT_SIGNER: verdict = "ASSINANTE DIFERENTE da versão instalada. O sistema deste aparelho NÃO bloqueia essa atualização. Instale só se confiar na origem."; break;
            case SAME_SIGNER: verdict = "Mesmo assinante da versão instalada."; break;
            case NOT_INSTALLED: verdict = "Ainda não instalado: não há assinante para comparar."; break;
            default: verdict = "Comparação de assinante indisponível."; break;
        }
        sig.addView(Ui.colored(c, t, verdict, Style.BODY, diff ? Tone.BAD : Tone.NEUTRAL), Ui.lp(c, -1, -2, 0, 8, 0, 0));
        sig.addView(Ui.text(c, t, "Assinante SHA-256: " + abbreviate(info.signerSha256), Style.CAPTION), Ui.lp(c, -1, -2, 0, 8, 0, 0));
        sig.addView(Ui.text(c, t, "Arquivo SHA-256: " + abbreviate(sha256), Style.CAPTION), Ui.lp(c, -1, -2, 0, 4, 0, 0));
        right.addView(sig, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout act = new LinearLayout(c);
        act.setGravity(Gravity.CENTER_VERTICAL);
        TextView install = Ui.button(c, t, installedVersion == null ? "Instalar" : "Atualizar", true, a.install);
        boolean blocked = info.compat.level == ApkCompatibility.Level.INCOMPATIBLE;
        install.setEnabled(!blocked && !busy);
        install.setAlpha(blocked || busy ? 0.4f : 1f);
        act.addView(install);
        if (installedVersion != null) act.addView(Ui.button(c, t, "Desinstalar", false, a.uninstall), Ui.lp(c, -2, -2, 10, 0, 0, 0));
        if (busy || progressPct > 0) {
            LinearLayout p = new LinearLayout(c);
            p.setOrientation(LinearLayout.VERTICAL);
            p.addView(Ui.text(c, t, "Copiando para o instalador: " + progressPct + "%", Style.CAPTION));
            p.addView(Ui.bar(c, t, progressPct / 100f, Tone.ACCENT), Ui.lp(c, -1, -2, 0, 6, 0, 0));
            act.addView(p, Ui.lp(c, 0, -2, 16, 0, 0, 0).weightOf(1f));
        }
        right.addView(act, Ui.lp(c, -1, -2, 0, 12, 0, 0));
        cols.addView(right, Ui.lp(c, 0, -2, 10, 0, 0, 0).weightOf(1.3f));

        ScrollView sv = new ScrollView(c);
        sv.addView(cols);
        root.addView(sv, Ui.lp(c, -1, 0, 0, 14, 0, 0).weightOf(1f));
        return root;
    }

    private static String abbreviate(String h) {
        if (h == null) return "indisponível";
        return h.length() > 20 ? h.substring(0, 12) + "…" + h.substring(h.length() - 8) : h;
    }
}
