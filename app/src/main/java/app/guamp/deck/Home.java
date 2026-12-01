package app.guamp.deck;

import android.content.Context;
import android.content.res.Configuration;
import android.os.Environment;
import android.os.StatFs;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextClock;
import android.widget.TextView;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;
import java.util.Locale;

/**
 * Portada (STATION): ocho módulos, la tarjeta RETOMAR y tres lecturas reales del sistema
 * (¿GUAMP es el inicio?, Nodo Base, almacenamiento). Nada de lo mostrado es decorativo: cada fila se mide al mostrarse.
 */
final class Home extends Screen {
    private TextView cont, rowHome, rowNode, rowStore, rowPad;
    private boolean land;
    private final List<Model.Module> mods;
    private final MainActivity ctx;
    private volatile boolean nodeBusy;

    Home(MainActivity a) { super(a); ctx = a; mods = Model.build(a); }

    static CharSequence wordmark() {
        SpannableString s = new SpannableString("GUAMP//DECK");
        s.setSpan(new ForegroundColorSpan(Theme.accent), 5, 7, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return s;
    }

    @Override View build() {
        land = a.getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(land ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        root.setPadding(Theme.dp(16), Theme.dp(10), Theme.dp(16), Theme.dp(10));

        LinearLayout head = new LinearLayout(a);
        head.setOrientation(LinearLayout.VERTICAL);

        // Una sola línea: marca a la izquierda, fecha a la derecha. El reloj es dato, no protagonista.
        LinearLayout top = new LinearLayout(a);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView mark = Theme.tv(a, wordmark(), 14, Theme.text, true, false);
        mark.setLetterSpacing(0.16f);
        top.addView(mark, new LinearLayout.LayoutParams(0, -2, 1f));
        TextClock date = new TextClock(a);
        date.setFormat24Hour("EEE d MMM");
        date.setFormat12Hour("EEE d MMM");
        date.setTextColor(Theme.dim);
        date.setTextSize(14);
        date.setAllCaps(true);
        date.setLetterSpacing(0.06f);
        top.addView(date);
        head.addView(top, new LinearLayout.LayoutParams(-1, -2));

        TextClock clock = new TextClock(a);
        clock.setFormat24Hour("HH:mm");
        clock.setFormat12Hour("HH:mm");
        clock.setTextColor(Theme.text);
        clock.setTextSize(land ? 34 : 36);
        clock.setTypeface(android.graphics.Typeface.create("sans-serif-condensed", android.graphics.Typeface.BOLD));
        clock.setIncludeFontPadding(false);
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-2, -2);
        cp.topMargin = Theme.dp(4);
        head.addView(clock, cp);

        // RETOMAR: acción real (último elemento abierto). Se oculta si no hay ninguno válido.
        cont = Theme.tv(a, "", 17, Theme.text, true, false);
        cont.setPadding(Theme.dp(14), Theme.dp(10), Theme.dp(14), Theme.dp(10));
        cont.setMinHeight(Theme.dp(56));
        cont.setGravity(Gravity.CENTER_VERTICAL);
        cont.setMaxLines(2);
        cont.setEllipsize(android.text.TextUtils.TruncateAt.END);
        Theme.card(cont);
        cont.setVisibility(View.GONE);
        cont.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { Content.openLast(ctx); } });
        LinearLayout.LayoutParams kp = new LinearLayout.LayoutParams(-1, -2);
        kp.topMargin = Theme.dp(10);
        head.addView(cont, kp);

        final float fs = a.getResources().getConfiguration().fontScale;
        TileGrid grid = new TileGrid(a, land ? 4 : 2, land ? 0 : Math.round(88 * Math.max(1f, fs)));   // la altura crece con la fuente: nada se corta
        for (int i = 0; i < mods.size(); i++) grid.addView(tile(mods.get(i), i));

        // Lecturas reales (solo vertical: en horizontal no hay altura)
        LinearLayout info = new LinearLayout(a);
        info.setOrientation(LinearLayout.VERTICAL);
        rowHome = infoRow(info, "INICIO", new View.OnClickListener() {
            public void onClick(View v) { ctx.push(new Maintenance(ctx)); } });
        rowNode = infoRow(info, "NODO BASE", new View.OnClickListener() {
            public void onClick(View v) { probeNode(); } });
        rowPad = infoRow(info, "MANDO", new View.OnClickListener() {
            public void onClick(View v) { try { ctx.startActivity(new android.content.Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)); } catch (Exception ignored) {} } });
        rowStore = infoRow(info, "ESPACIO", new View.OnClickListener() {
            public void onClick(View v) { ctx.push(new Screens2.Storage(ctx)); } });

        LinearLayout bar = new LinearLayout(a);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.addView(btn("APPS", new View.OnClickListener() {
            public void onClick(View v) { ctx.push(new Apps(ctx)); } }));
        bar.addView(btn("BUSCAR", new View.OnClickListener() {
            public void onClick(View v) { ctx.push(new Screens.Search(ctx)); } }));
        View mt = btn("MANTENIM.", new View.OnClickListener() {
            public void onClick(View v) { android.widget.Toast.makeText(a, "Mantén pulsado para abrir el Modo Mantenimiento", android.widget.Toast.LENGTH_SHORT).show(); } });
        mt.setContentDescription("Modo Mantenimiento. Mantén pulsado para abrir.");
        mt.setOnLongClickListener(new View.OnLongClickListener() {
            public boolean onLongClick(View v) { ctx.push(new Maintenance(ctx)); return true; } });
        bar.addView(mt);
        bar.addView(btn(Theme.reading ? "NOCHE" : "PAPEL", new View.OnClickListener() {
            public void onClick(View v) { Theme.setReading(ctx, !Theme.reading); ctx.restyle(); } }));

        if (land) {
            LinearLayout left = new LinearLayout(a);
            left.setOrientation(LinearLayout.VERTICAL);
            left.addView(head, new LinearLayout.LayoutParams(-1, 0, 1f));
            bar.setOrientation(LinearLayout.VERTICAL);
            left.addView(bar, new LinearLayout.LayoutParams(-1, -2));
            root.addView(left, new LinearLayout.LayoutParams(Theme.dp(200), -1));
            LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(0, -1, 1f);
            gp.leftMargin = Theme.dp(16);
            root.addView(grid, gp);
            return root;
        }
        if (fs > 1.2f) {   // fuente grande: 2 + 2 para que ninguna etiqueta se parta
            View[] bs = new View[bar.getChildCount()];
            for (int i = 0; i < bs.length; i++) bs[i] = bar.getChildAt(i);
            bar.removeAllViews();
            bar.setOrientation(LinearLayout.VERTICAL);
            for (int k = 0; k < bs.length; k += 2) {
                LinearLayout row = new LinearLayout(a);
                row.addView(bs[k]);
                if (k + 1 < bs.length) row.addView(bs[k + 1]);
                LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
                if (k > 0) rp.topMargin = Theme.dp(6);
                bar.addView(row, rp);
            }
        }
        root.addView(head, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(-1, -2);
        gp.topMargin = Theme.dp(12);
        root.addView(grid, gp);
        LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(-1, -2);
        ip.topMargin = Theme.dp(8);
        root.addView(info, ip);
        View fill = new View(a);
        root.addView(fill, new LinearLayout.LayoutParams(-1, 0, 1f));
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, -2);
        bp.topMargin = Theme.dp(8);
        bp.leftMargin = bp.rightMargin = -Theme.dp(3);
        root.addView(bar, bp);
        ScrollView sv = new ScrollView(a);
        sv.setFillViewport(true);
        sv.setVerticalScrollBarEnabled(false);
        sv.addView(root, new ScrollView.LayoutParams(-1, -2));
        return sv;
    }

    /** Fila de información: etiqueta tenue a la izquierda, valor medido a la derecha, filete inferior. Toda la fila es objetivo táctil (≥48 dp). */
    private TextView infoRow(LinearLayout host, String label, View.OnClickListener l) {
        LinearLayout r = new LinearLayout(a);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setMinimumHeight(Theme.dp(48));
        r.setPadding(Theme.dp(2), 0, Theme.dp(2), 0);
        r.setFocusable(true);
        r.setClickable(true);
        r.setOnClickListener(l);
        TextView k = Theme.tv(a, label, 14, Theme.dim, true, false);
        k.setLetterSpacing(0.1f);
        k.setMinWidth(Theme.dp(104));
        k.setPadding(0, 0, Theme.dp(8), 0);
        r.addView(k, new LinearLayout.LayoutParams(-2, -2));
        TextView v = Theme.tv(a, "…", 15, Theme.text, false, false);
        v.setGravity(Gravity.END);
        r.addView(v, new LinearLayout.LayoutParams(0, -2, 1f));
        View rule = new View(a);
        rule.setBackgroundColor(Theme.line);
        LinearLayout wrap = new LinearLayout(a);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.addView(r, new LinearLayout.LayoutParams(-1, -2));
        wrap.addView(rule, new LinearLayout.LayoutParams(-1, Math.max(1, Theme.dp(1))));
        host.addView(wrap, new LinearLayout.LayoutParams(-1, -2));
        return v;
    }

    private View btn(String label, View.OnClickListener l) {
        TextView t = Theme.tv(a, label, 14, Theme.text, true, false);
        t.setLetterSpacing(0.08f);
        t.setGravity(Gravity.CENTER);
        t.setMinHeight(Theme.dp(52));
        t.setContentDescription(label);
        t.setOnClickListener(l);
        Theme.card(t);
        LinearLayout.LayoutParams p = land ? new LinearLayout.LayoutParams(-1, -2)
                : new LinearLayout.LayoutParams(0, -2, 1f);
        p.setMargins(Theme.dp(land ? 0 : 3), Theme.dp(land ? 4 : 0), Theme.dp(land ? 0 : 3), 0);
        t.setLayoutParams(p);
        return t;
    }

    /** Módulo: glifo, nombre y una línea de qué contiene. Sin numeración decorativa. */
    private View tile(final Model.Module m, final int idx) {
        LinearLayout t = new LinearLayout(a);
        t.setOrientation(LinearLayout.VERTICAL);
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setPadding(Theme.dp(12), Theme.dp(8), Theme.dp(12), Theme.dp(8));
        Theme.card(t);
        t.setContentDescription(m.name + ", " + m.tagline);
        t.addView(new Glyph(a, m.glyph), new LinearLayout.LayoutParams(Theme.dp(26), Theme.dp(26)));
        TextView nm = Theme.tv(a, m.name.toUpperCase(Locale.ROOT), 18, Theme.text, true, false);
        nm.setMaxLines(1);
        nm.setAutoSizeTextTypeUniformWithConfiguration(14, 18, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
        LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(-1, -2);
        np.topMargin = Theme.dp(4);
        t.addView(nm, np);
        TextView tag = Theme.tv(a, m.tagline, 14, Theme.dim, false, false);
        tag.setMaxLines(1);
        tag.setEllipsize(android.text.TextUtils.TruncateAt.END);
        t.addView(tag);
        t.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { ctx.push(m.id.equals("SYSTEM") ? new SystemCenter(ctx) : new ModuleScreen(ctx, m, idx)); }
        });
        return t;
    }

    private boolean homeHeld() {
        if (android.os.Build.VERSION.SDK_INT < 29) return true;
        android.app.role.RoleManager rm = (android.app.role.RoleManager) a.getSystemService(Context.ROLE_SERVICE);
        return rm == null || rm.isRoleHeld(android.app.role.RoleManager.ROLE_HOME);
    }

    private void probeNode() {
        if (nodeBusy || rowNode == null) return;
        nodeBusy = true;
        rowNode.setText("comprobando…");
        new Thread(new Runnable() {
            public void run() {
                String msg;
                try (Socket s = new Socket()) {
                    s.connect(new InetSocketAddress("127.0.0.1", 8022), 1200);
                    s.setSoTimeout(1200);
                    String h = new BufferedReader(new InputStreamReader(s.getInputStream())).readLine();
                    msg = h != null && h.startsWith("SSH-") ? "activo · SSH en :8022" : "responde, sin cabecera SSH";
                } catch (Exception e) {
                    msg = "sin respuesta en :8022";
                }
                final String out = msg;
                ctx.runOnUiThread(new Runnable() { public void run() {
                    nodeBusy = false;
                    if (rowNode != null) rowNode.setText(out);
                } });
            }
        }).start();
    }

    @Override void onShow() {
        String[] li = Content.lastInfo(a);
        if (li == null) cont.setVisibility(View.GONE);
        else {
            cont.setText(li[2] + "  ▸  " + li[1] + "\n" + li[0]);
            cont.setContentDescription(li[2] + ": " + li[1] + ", " + li[0]);
            cont.setVisibility(View.VISIBLE);
        }
        if (rowHome != null) {
            boolean held = homeHeld();
            // Solo se muestra la fila INICIO cuando hay algo que corregir: no es un indicador decorativo.
            ((View) ((View) rowHome.getParent()).getParent()).setVisibility(held ? View.GONE : View.VISIBLE);
            rowHome.setText("otro inicio activo · tocar para restaurar");
            rowHome.setTextColor(Theme.accent);
        }
        if (rowStore != null) {
            try {
                StatFs sf = new StatFs(Environment.getExternalStorageDirectory().getPath());
                rowStore.setText(String.format(Locale.US, "%.1f GB libres de %.0f", sf.getAvailableBytes() / 1e9, sf.getTotalBytes() / 1e9));
            } catch (Exception e) { rowStore.setText("no se pudo leer"); }
        }
        if (rowPad != null) {
            String pad = null;
            for (int id : android.view.InputDevice.getDeviceIds()) {
                android.view.InputDevice d = android.view.InputDevice.getDevice(id);
                if (d == null || d.isVirtual()) continue;
                int src = d.getSources();
                if ((src & android.view.InputDevice.SOURCE_GAMEPAD) == android.view.InputDevice.SOURCE_GAMEPAD
                        || (src & android.view.InputDevice.SOURCE_JOYSTICK) == android.view.InputDevice.SOURCE_JOYSTICK) { pad = d.getName(); break; }
            }
            rowPad.setText(pad != null ? "conectado · " + pad : "sin mando · tocar para emparejar");
            rowPad.setEllipsize(android.text.TextUtils.TruncateAt.END);
            rowPad.setSingleLine(true);
        }
        probeNode();
    }

    @Override void onConfig() {
        view = build();
        a.swap(this);
        onShow();
    }

    /** Rejilla de celdas iguales; con rowDp>0 las filas tienen altura fija (retrato), con 0 se reparte la altura (horizontal). */
    static final class TileGrid extends ViewGroup {
        private final int cols, rowDp;
        TileGrid(Context c, int cols, int rowDp) { super(c); this.cols = cols; this.rowDp = rowDp; }

        @Override protected void onMeasure(int wms, int hms) {
            int w = MeasureSpec.getSize(wms), h = MeasureSpec.getSize(hms);
            int n = getChildCount(), rows = (n + cols - 1) / cols, gap = Theme.dp(8);
            if (rowDp > 0) h = rows * Theme.dp(rowDp) + (rows - 1) * gap;
            setMeasuredDimension(w, h);
            int cw = (w - gap * (cols - 1)) / cols, ch = (h - gap * (rows - 1)) / rows;
            for (int i = 0; i < n; i++)
                getChildAt(i).measure(MeasureSpec.makeMeasureSpec(cw, MeasureSpec.EXACTLY),
                        MeasureSpec.makeMeasureSpec(ch, MeasureSpec.EXACTLY));
        }

        @Override protected void onLayout(boolean ch, int l, int t, int r, int b) {
            int n = getChildCount(), gap = Theme.dp(8);
            for (int i = 0; i < n; i++) {
                View v = getChildAt(i);
                int x = (i % cols) * (v.getMeasuredWidth() + gap), y = (i / cols) * (v.getMeasuredHeight() + gap);
                v.layout(x, y, x + v.getMeasuredWidth(), y + v.getMeasuredHeight());
            }
        }
    }
}
