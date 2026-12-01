package app.guamp.deck;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Locale;

/** Lista de acciones de un modulo. El estado (ABRIR / NO INSTALADA) se calcula al mostrarse, no se asume. */
final class ModuleScreen extends Screen {
    private final Model.Module mod;
    private final int idx;
    private LinearLayout list, content;

    ModuleScreen(MainActivity a, Model.Module m, int idx) { super(a); mod = m; this.idx = idx; }

    static View backButton(final MainActivity a, String title) {
        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView back = Theme.tv(a, "‹  VOLVER", 12, Theme.accent, true, true);
        back.setLetterSpacing(0.12f);
        back.setGravity(Gravity.CENTER_VERTICAL);
        back.setMinHeight(Theme.dp(48));
        back.setMinWidth(Theme.dp(96));
        back.setContentDescription("Volver");
        back.setFocusable(true);
        back.setClickable(true);
        back.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { a.pop(); } });
        row.addView(back);
        View sp = new View(a);
        row.addView(sp, new LinearLayout.LayoutParams(0, 1, 1f));
        row.addView(Theme.tv(a, title, 11, Theme.dim, false, true));
        return row;
    }

    @Override View build() {
        ScrollView sv = new ScrollView(a);
        sv.setFillViewport(true);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(Theme.dp(18), Theme.dp(6), Theme.dp(18), Theme.dp(18));
        sv.addView(col, new ScrollView.LayoutParams(-1, -2));

        col.addView(backButton(a, String.format(Locale.US, "%02d / %02d", idx + 1, Model.COUNT)));

        LinearLayout head = new LinearLayout(a);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(new Glyph(a, mod.glyph), new LinearLayout.LayoutParams(Theme.dp(44), Theme.dp(44)));
        LinearLayout t = new LinearLayout(a);
        t.setOrientation(LinearLayout.VERTICAL);
        t.setPadding(Theme.dp(14), 0, 0, 0);
        t.addView(Theme.tv(a, mod.name.toUpperCase(Locale.ROOT), 34, Theme.text, true, false));
        t.addView(Theme.tv(a, mod.tagline, 12, Theme.dim, false, true));
        head.addView(t);
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(-1, -2);
        hp.topMargin = Theme.dp(10);
        hp.bottomMargin = Theme.dp(18);
        col.addView(head, hp);

        content = new LinearLayout(a);
        content.setOrientation(LinearLayout.VERTICAL);
        col.addView(content, new LinearLayout.LayoutParams(-1, -2));
        TextView ah = Content.heading(a, "ACCESOS");
        col.addView(ah);
        list = new LinearLayout(a);
        list.setOrientation(LinearLayout.VERTICAL);
        col.addView(list, new LinearLayout.LayoutParams(-1, -2));
        fill();
        return sv;
    }

    private void fill() {
        list.removeAllViews();
        for (final Model.Action ac : mod.actions) {
            final boolean ok = ac.available(a.getPackageManager());
            LinearLayout row = new LinearLayout(a);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(Theme.dp(14), Theme.dp(12), Theme.dp(14), Theme.dp(12));
            row.setMinimumHeight(Theme.dp(64));
            Theme.card(row);

            LinearLayout txt = new LinearLayout(a);
            txt.setOrientation(LinearLayout.VERTICAL);
            TextView title = Theme.tv(a, ac.title, 17, ok ? Theme.text : Theme.dim, true, false);
            TextView sub = Theme.tv(a, ac.sub, 12, Theme.dim, false, false);
            sub.setPadding(0, Theme.dp(3), 0, 0);
            txt.addView(title);
            txt.addView(sub);
            row.addView(txt, new LinearLayout.LayoutParams(0, -2, 1f));

            TextView chip = Theme.tv(a, ok ? "ABRIR" : "NO INSTALADA", 10, ok ? Theme.accent : Theme.dim, true, true);
            chip.setLetterSpacing(0.1f);
            chip.setPadding(Theme.dp(8), Theme.dp(4), Theme.dp(8), Theme.dp(4));
            chip.setBackground(Theme.box(0, ok ? Theme.accent : Theme.line, 1, 2));
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-2, -2);
            cp.leftMargin = Theme.dp(10);
            row.addView(chip, cp);

            row.setContentDescription(ac.title + ". " + ac.sub + ". " + (ok ? "Disponible" : "No instalada"));
            row.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { fire(a, ac); }
            });
            LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
            rp.bottomMargin = Theme.dp(8);
            list.addView(row, rp);
        }
    }

    static void fire(MainActivity a, Model.Action ac) {
        boolean ok = ac.available(a.getPackageManager());
        if (!ok) {
            Toast.makeText(a, ac.hint != null && !ac.hint.isEmpty() ? ac.hint : "No disponible en este equipo", Toast.LENGTH_LONG).show();
            return;
        }
        try {
            if (ac.screen != null) a.push(ac.screen.make(a));
            else if (ac.run != null) ac.run.run();
            else if (ac.pkgs != null) a.startActivity(ac.launchFor(a.getPackageManager()));
            else a.startActivity(new Intent(ac.intent).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (ActivityNotFoundException | SecurityException e) {
            Toast.makeText(a, "No se pudo abrir: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    @Override void onShow() {
        if (list == null) return;
        fill();   // reflejar instalaciones nuevas al volver
        content.removeAllViews();
        if (mod.id.equals("READ")) Content.read(a, content);
        else if (mod.id.equals("PLAY")) Content.play(a, content);
        else if (mod.id.equals("EXPLORE")) ContentMore.explore(a, content);
        else if (mod.id.equals("MEDIA")) ContentMore.media(a, content);
    }
}
