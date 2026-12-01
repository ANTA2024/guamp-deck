package app.guamp.deck;

import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.provider.Settings;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Locale;

/**
 * Cajon de aplicaciones: todas las apps con icono de lanzador (visibles gracias a <queries> en el manifiesto, sin QUERY_ALL_PACKAGES).
 * Tocar = abrir · mantener = informacion de la app (ajustes del sistema; desde alli se puede desinstalar a mano). No desinstala nada por si misma.
 */
final class Apps extends Screens.Page {
    private static final class Row { String label, pkg; Intent launch; }
    private final ArrayList<Row> rows = new ArrayList<>();
    private LinearLayout list;
    private TextView count;

    Apps(MainActivity a) { super(a, "Apps"); }

    @Override void fill(LinearLayout c) {
        PackageManager pm = a.getPackageManager();
        for (ResolveInfo r : pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)) {
            if (r.activityInfo.packageName.equals(a.getPackageName())) continue;
            Row w = new Row();
            w.label = String.valueOf(r.loadLabel(pm));
            w.pkg = r.activityInfo.packageName;
            w.launch = pm.getLaunchIntentForPackage(w.pkg);
            if (w.launch != null) rows.add(w);
        }
        Collections.sort(rows, (x, y) -> x.label.compareToIgnoreCase(y.label));

        final EditText q = new EditText(a);
        q.setSingleLine();
        q.setHint("buscar aplicación…");
        q.setHintTextColor(Theme.dim);
        q.setTextColor(Theme.text);
        q.setTextSize(16);
        q.setInputType(InputType.TYPE_CLASS_TEXT);
        q.setPadding(Theme.dp(14), Theme.dp(10), Theme.dp(14), Theme.dp(10));
        q.setBackground(Theme.box(Theme.surface, Theme.line, 1, 3));
        c.addView(q, new LinearLayout.LayoutParams(-1, -2));
        count = Theme.tv(a, "", 12, Theme.dim, false, true);
        count.setPadding(Theme.dp(2), Theme.dp(8), 0, Theme.dp(6));
        c.addView(count);
        list = new LinearLayout(a);
        list.setOrientation(LinearLayout.VERTICAL);
        c.addView(list);
        q.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int i, int j, int k) {}
            public void onTextChanged(CharSequence s, int i, int j, int k) {}
            public void afterTextChanged(Editable e) { show(e.toString().trim().toLowerCase(Locale.ROOT)); }
        });
        show("");
    }

    private void show(String f) {
        list.removeAllViews();
        PackageManager pm = a.getPackageManager();
        int n = 0;
        for (final Row w : rows) {
            if (!f.isEmpty() && !w.label.toLowerCase(Locale.ROOT).contains(f) && !w.pkg.toLowerCase(Locale.ROOT).contains(f)) continue;
            n++;
            LinearLayout r = new LinearLayout(a);
            r.setGravity(android.view.Gravity.CENTER_VERTICAL);
            r.setPadding(Theme.dp(12), Theme.dp(8), Theme.dp(12), Theme.dp(8));
            r.setMinimumHeight(Theme.dp(56));
            r.setFocusable(true);
            Theme.card(r);
            ImageView ic = new ImageView(a);
            try { Drawable d = pm.getApplicationIcon(w.pkg); ic.setImageDrawable(d); } catch (Exception ignored) {}
            r.addView(ic, new LinearLayout.LayoutParams(Theme.dp(36), Theme.dp(36)));
            LinearLayout t = new LinearLayout(a);
            t.setOrientation(LinearLayout.VERTICAL);
            t.addView(Theme.tv(a, w.label, 16, Theme.text, true, false));
            t.addView(Theme.tv(a, w.pkg, 11, Theme.dim, false, true));
            LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, -2, 1f);
            tp.leftMargin = Theme.dp(12);
            r.addView(t, tp);
            r.setContentDescription(w.label + ". Tocar para abrir, mantener para ver información de la aplicación");
            r.setOnClickListener(v -> {
                try { a.startActivity(w.launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); }
                catch (Exception e) { android.widget.Toast.makeText(a, "No se pudo abrir " + w.label + " (¿deshabilitada o sin permiso?)", android.widget.Toast.LENGTH_LONG).show(); }
            });
            r.setOnLongClickListener(v -> {
                a.startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + w.pkg)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                return true;
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.bottomMargin = Theme.dp(6);
            list.addView(r, lp);
        }
        count.setText(n + " de " + rows.size() + " aplicaciones");
        if (n == 0) list.addView(Content.note(a, "Ninguna aplicación coincide. Prueba con otra parte del nombre."));
    }
}
