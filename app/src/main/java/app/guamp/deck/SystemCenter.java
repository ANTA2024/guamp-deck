package app.guamp.deck;

import android.app.ActivityManager;
import android.app.NotificationManager;
import android.bluetooth.BluetoothAdapter;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.media.AudioManager;
import android.net.wifi.WifiManager;
import android.os.BatteryManager;
import android.os.Environment;
import android.os.PowerManager;
import android.os.StatFs;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.accessibility.AccessibilityManager;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Locale;

/**
 * Centro SISTEMA. Controla de forma directa lo que Android permite a una app (brillo con WRITE_SETTINGS, volumen,
 * Bluetooth, No molestar con acceso a la política, escala de fuente) y abre Ajustes solo cuando existe una limitación técnica:
 * Wi-Fi y datos (desde Android 10 una app no puede conmutarlos), y cualquier permiso especial que el usuario debe conceder.
 * El diagnóstico usa estados documentados; si falta una medición el estado es DESCONOCIDO, nunca «bien».
 */
final class SystemCenter extends Screens.Page {
    static final int UNK = 0, OK = 1, WARN = 2, CRIT = 3;
    static final String[] NAME = {"DESCONOCIDO", "NORMAL", "AVISO", "CRÍTICO"};

    private LinearLayout box;
    private TextView headState;

    SystemCenter(MainActivity a) { super(a, "Sistema"); }

    private int stateColor(int st) {
        if (st == OK) return Theme.accent;
        if (st == UNK) return Theme.dim;
        return Theme.reading ? (st == WARN ? 0xFF7A4A00 : 0xFFA63A18) : (st == WARN ? 0xFFFFB454 : 0xFFFF7A66);
    }

    @Override void fill(LinearLayout c) {
        box = c;
        render();
    }

    @Override void onShow() { if (box != null) render(); }

    /** Cambio de escala de letra u orientación: se reconstruye con las nuevas métricas. */
    @Override void onConfig() { if (box != null) render(); }

    private void render() {
        box.removeViews(2, box.getChildCount() - 2);   // conserva el botón volver y el título de Page
        int[] st = new int[4];
        String[] val = new String[4], lim = new String[4];
        // --- mediciones reales
        Intent b = a.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        int lvl = b == null ? -1 : b.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        boolean chg = b != null && b.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0;
        int tenth = b == null ? Integer.MIN_VALUE : b.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Integer.MIN_VALUE);
        float tc = tenth == Integer.MIN_VALUE || tenth == 0 ? Float.NaN : tenth / 10f;
        // batería
        if (lvl < 0) { st[0] = UNK; val[0] = "sin lectura"; }
        else { st[0] = chg ? OK : (lvl < 5 ? CRIT : lvl < 15 ? WARN : OK); val[0] = lvl + " %" + (chg ? " · cargando" : ""); }
        lim[0] = "Aviso < 15 %, crítico < 5 % (sin cargador)";
        // temperatura (fuente: sensor de la batería; CPU/GPU no son accesibles para una app sin permisos del sistema)
        if (Float.isNaN(tc)) { st[1] = UNK; val[1] = "sin lectura"; }
        else { st[1] = tc >= 45 ? CRIT : tc >= 40 ? WARN : OK; val[1] = String.format(Locale.US, "%.1f °C", tc); }
        lim[1] = "Fuente: sensor de batería · aviso ≥ 40 °C, crítico ≥ 45 °C";
        // memoria: disponible frente a usada
        ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
        ((ActivityManager) a.getSystemService(Context.ACTIVITY_SERVICE)).getMemoryInfo(mi);
        if (mi.totalMem <= 0) { st[2] = UNK; val[2] = "sin lectura"; }
        else {
            double freePct = 100.0 * mi.availMem / mi.totalMem;
            st[2] = freePct < 8 ? CRIT : freePct < 15 ? WARN : OK;
            val[2] = String.format(Locale.US, "disponible %.1f GB · usada %.1f de %.1f GB", mi.availMem / 1e9, (mi.totalMem - mi.availMem) / 1e9, mi.totalMem / 1e9);
        }
        lim[2] = "Disponible: aviso < 15 %, crítico < 8 % de la RAM total (incluye caché recuperable)";
        // almacenamiento interno
        try {
            StatFs sf = new StatFs(Environment.getExternalStorageDirectory().getPath());
            double fp = 100.0 * sf.getAvailableBytes() / sf.getTotalBytes();
            st[3] = fp < 5 ? CRIT : fp < 15 ? WARN : OK;
            val[3] = String.format(Locale.US, "libres %.1f GB de %.1f GB", sf.getAvailableBytes() / 1e9, sf.getTotalBytes() / 1e9);
        } catch (Exception e) { st[3] = UNK; val[3] = "sin lectura"; }
        lim[3] = "Libre: aviso < 15 %, crítico < 5 %";
        // estado térmico del sistema (API 29+)
        int thermal = UNK; String thVal = "no disponible";
        if (android.os.Build.VERSION.SDK_INT >= 29) {
            int ts = ((PowerManager) a.getSystemService(Context.POWER_SERVICE)).getCurrentThermalStatus();
            thermal = ts <= PowerManager.THERMAL_STATUS_LIGHT ? OK : ts <= PowerManager.THERMAL_STATUS_MODERATE ? WARN : CRIT;
            String[] tn = {"ninguno", "ligero", "moderado", "severo", "crítico", "emergencia", "apagado"};
            thVal = ts >= 0 && ts < tn.length ? tn[ts] : "?";
        }
        int worst = OK; boolean anyUnk = false;
        int[] all = {st[0], st[1], st[2], st[3], thermal};
        for (int s : all) { if (s == UNK) anyUnk = true; else worst = Math.max(worst, s); }

        // --- cabecera: nunca «bien» si faltan mediciones
        LinearLayout hd = new LinearLayout(a);
        hd.setOrientation(LinearLayout.VERTICAL);
        hd.setPadding(0, 0, 0, Theme.dp(8));
        hd.addView(Theme.tv(a, "ESTADO GENERAL", 14, Theme.dim, true, false));
        String top = worst >= WARN ? NAME[worst] : anyUnk ? "INCOMPLETO" : "NORMAL";
        headState = Theme.tv(a, top, 40, worst >= WARN ? stateColor(worst) : anyUnk ? Theme.dim : Theme.accent, true, false);
        hd.addView(headState);
        hd.addView(Theme.tv(a, anyUnk ? "Hay mediciones sin datos; no se declara «normal» completo." : "5 de 5 mediciones con datos.", 14, Theme.dim, false, false));
        box.addView(hd);

        // --- diagnóstico visual con límites documentados
        box.addView(Content.heading(a, "DIAGNÓSTICO"));
        diagRow("Batería", val[0], st[0], lim[0], lvl < 0 ? -1 : lvl / 100f);
        diagRow("Temperatura", val[1], st[1], lim[1], Float.isNaN(tc) ? -1 : Math.min(1f, tc / 50f));
        diagRow("Memoria", val[2], st[2], lim[2], mi.totalMem > 0 ? (float) (1.0 - (double) mi.availMem / mi.totalMem) : -1);
        diagRow("Almacenamiento", val[3], st[3], lim[3], -2);
        diagRow("Estado térmico del sistema", thVal, thermal, "Fuente: PowerManager (Android 10+). Ninguno/ligero normal · moderado aviso · severo o peor crítico", -1);
        box.addView(link("Informe técnico completo", "CPU, sensores y fluidez de la interfaz", new Runnable() { public void run() { a.push(new Screens.Diag(a)); } }));
        box.addView(link("Prueba de hardware", "Pantalla, táctil, audio, cámaras, GPS, mando", new Runnable() { public void run() { a.push(new HwTest(a)); } }));

        // --- controles directos
        box.addView(Content.heading(a, "CONTROLES"));
        brightness();
        volume();
        bluetooth();
        wifi();
        dnd();
        fontScale();

        // --- sistema y privacidad con estados reales
        box.addView(Content.heading(a, "SISTEMA"));
        AccessibilityManager am = (AccessibilityManager) a.getSystemService(Context.ACCESSIBILITY_SERVICE);
        box.addView(link("Accesibilidad", (am != null && am.isTouchExplorationEnabled() ? "TalkBack activo" : "TalkBack apagado") + " · letra " + Math.round(a.getResources().getConfiguration().fontScale * 100) + " %",
                new Runnable() { public void run() { open(Settings.ACTION_ACCESSIBILITY_SETTINGS); } }));
        boolean files = android.os.Build.VERSION.SDK_INT >= 30 && Environment.isExternalStorageManager();
        box.addView(link("Privacidad de GUAMP", "Archivos: " + (files ? "acceso total concedido" : "sin acceso total") + " · sin cuentas, sin red salvo 127.0.0.1",
                new Runnable() { public void run() { open(Settings.ACTION_PRIVACY_SETTINGS); } }));
        int apps = a.getPackageManager().getInstalledApplications(0).size();
        box.addView(link("Aplicaciones", apps + " instaladas · el cajón de GUAMP las lista y busca", new Runnable() { public void run() { a.push(new Apps(a)); } }));
        box.addView(link("Perfiles de uso", "Recomendaciones por actividad (no cambian nada solas)", new Runnable() { public void run() { a.push(new Screens2.Profiles(a)); } }));
        box.addView(link("Mantenimiento", "Recuperar Motorola, restaurar el inicio, emergencias", new Runnable() { public void run() { a.push(new Maintenance(a)); } }));
        box.addView(link("Todos los ajustes de Android", "Para lo que una app no puede cambiar", new Runnable() { public void run() { open(Settings.ACTION_SETTINGS); } }));
    }

    // ---------------------------------------------------------------- piezas
    private void diagRow(String name, String value, int st, String limits, float frac) {
        LinearLayout r = new LinearLayout(a);
        r.setOrientation(LinearLayout.VERTICAL);
        r.setPadding(Theme.dp(2), Theme.dp(8), Theme.dp(2), Theme.dp(10));
        LinearLayout l1 = new LinearLayout(a);
        l1.setGravity(Gravity.CENTER_VERTICAL);
        TextView n = Theme.tv(a, name, 17, Theme.text, true, false);
        l1.addView(n, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView chip = Theme.tv(a, NAME[st], 14, st == OK ? Theme.onAccent : Theme.text, true, false);
        chip.setPadding(Theme.dp(8), Theme.dp(3), Theme.dp(8), Theme.dp(3));
        chip.setBackground(Theme.box(st == OK ? Theme.accent : 0, stateColor(st), 2, 2));
        if (st != OK) chip.setTextColor(stateColor(st));
        l1.addView(chip);
        r.addView(l1, new LinearLayout.LayoutParams(-1, -2));
        TextView v = Theme.tv(a, value, 16, Theme.text, false, false);
        v.setPadding(0, Theme.dp(2), 0, 0);
        r.addView(v);
        if (frac >= 0) r.addView(bar(frac, st), new LinearLayout.LayoutParams(-1, Theme.dp(8)));
        TextView l = Theme.tv(a, limits, 14, Theme.dim, false, false);
        l.setPadding(0, Theme.dp(4), 0, 0);
        r.addView(l);
        r.setContentDescription(name + ": " + value + ". Estado " + NAME[st] + ". " + limits);
        r.setFocusable(true);
        box.addView(r, new LinearLayout.LayoutParams(-1, -2));
        box.addView(rule());
    }

    private View bar(final float frac, final int st) {
        View v = new View(a) {
            @Override protected void onDraw(android.graphics.Canvas cv) {
                android.graphics.Paint p = new android.graphics.Paint();
                p.setColor(Theme.line);
                cv.drawRect(0, 0, getWidth(), getHeight(), p);
                p.setColor(stateColor(st));
                cv.drawRect(0, 0, getWidth() * Math.max(0f, Math.min(1f, frac)), getHeight(), p);
            }
        };
        v.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, Theme.dp(8));
        lp.topMargin = Theme.dp(6);
        v.setLayoutParams(lp);
        return v;
    }

    private View rule() {
        View v = new View(a);
        v.setBackgroundColor(Theme.line);
        v.setLayoutParams(new LinearLayout.LayoutParams(-1, Math.max(1, Theme.dp(1))));
        return v;
    }

    /** Fila de acción: título, descripción de lo que realmente hace, objetivo táctil completo. */
    private View link(String title, String sub, final Runnable go) {
        LinearLayout r = new LinearLayout(a);
        r.setOrientation(LinearLayout.VERTICAL);
        r.setMinimumHeight(Theme.dp(56));
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(Theme.dp(2), Theme.dp(8), Theme.dp(2), Theme.dp(8));
        r.addView(Theme.tv(a, title, 17, Theme.text, true, false));
        TextView s = Theme.tv(a, sub, 14, Theme.dim, false, false);
        s.setPadding(0, Theme.dp(2), 0, 0);
        r.addView(s);
        r.setFocusable(true);
        r.setClickable(true);
        r.setContentDescription(title + ". " + sub);
        r.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { go.run(); } });
        LinearLayout w = new LinearLayout(a);
        w.setOrientation(LinearLayout.VERTICAL);
        w.addView(r, new LinearLayout.LayoutParams(-1, -2));
        w.addView(rule());
        return w;
    }

    private void open(String action) {
        try { a.startActivity(new Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); }
        catch (Exception e) { Toast.makeText(a, "No disponible", Toast.LENGTH_SHORT).show(); }
    }

    private LinearLayout labelled(String name, String sub) {
        LinearLayout r = new LinearLayout(a);
        r.setOrientation(LinearLayout.VERTICAL);
        r.setPadding(Theme.dp(2), Theme.dp(8), Theme.dp(2), Theme.dp(8));
        r.addView(Theme.tv(a, name, 17, Theme.text, true, false));
        if (sub != null) { TextView s = Theme.tv(a, sub, 14, Theme.dim, false, false); s.setPadding(0, Theme.dp(2), 0, 0); r.addView(s); }
        return r;
    }

    private SeekBar seek(int max, int cur, final SeekBar.OnSeekBarChangeListener l, String desc) {
        SeekBar sb = new SeekBar(a);
        sb.setMax(max);
        sb.setProgress(cur);
        sb.setMinimumHeight(Theme.dp(48));
        sb.setPadding(Theme.dp(8), Theme.dp(8), Theme.dp(8), Theme.dp(8));
        sb.getProgressDrawable().setTint(Theme.accent);
        sb.getThumb().setTint(Theme.accent);
        sb.setContentDescription(desc);
        sb.setOnSeekBarChangeListener(l);
        return sb;
    }

    private void brightness() {
        boolean can = Settings.System.canWrite(a);
        LinearLayout r = labelled("Brillo", can ? "Se aplica al instante (ajuste del sistema)" : "Requiere permiso «Modificar ajustes del sistema»");
        if (can) {
            int cur = 128;
            try { cur = Settings.System.getInt(a.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS); } catch (Exception ignored) {}
            r.addView(seek(255, cur, new SeekBar.OnSeekBarChangeListener() {
                public void onProgressChanged(SeekBar s, int p, boolean user) {
                    if (!user) return;
                    try {
                        Settings.System.putInt(a.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL);
                        Settings.System.putInt(a.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, Math.max(10, p));
                    } catch (Exception ignored) {}
                }
                public void onStartTrackingTouch(SeekBar s) {}
                public void onStopTrackingTouch(SeekBar s) {}
            }, "Brillo de pantalla"), new LinearLayout.LayoutParams(-1, -2));
        } else {
            r.setClickable(true);
            r.setFocusable(true);
            r.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                try { a.startActivity(new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, android.net.Uri.parse("package:" + a.getPackageName())).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); }
                catch (Exception e) { toast(); } } });
        }
        box.addView(r);
        box.addView(rule());
    }

    private void volume() {
        final AudioManager au = (AudioManager) a.getSystemService(Context.AUDIO_SERVICE);
        LinearLayout r = labelled("Volumen multimedia", "Música, vídeo y juegos");
        r.addView(seek(au.getStreamMaxVolume(AudioManager.STREAM_MUSIC), au.getStreamVolume(AudioManager.STREAM_MUSIC), new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int p, boolean user) { if (user) au.setStreamVolume(AudioManager.STREAM_MUSIC, p, 0); }
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) {}
        }, "Volumen multimedia"), new LinearLayout.LayoutParams(-1, -2));
        box.addView(r);
        box.addView(rule());
    }

    private void bluetooth() {
        final BluetoothAdapter bt = BluetoothAdapter.getDefaultAdapter();
        if (bt == null) { box.addView(link("Bluetooth", "Este equipo no tiene Bluetooth", new Runnable() { public void run() {} })); return; }
        final boolean on = bt.isEnabled();
        box.addView(link("Bluetooth: " + (on ? "ENCENDIDO" : "APAGADO"), "Tocar para " + (on ? "apagarlo" : "encenderlo") + " · mantener pulsado: emparejar mandos y auriculares",
                new Runnable() { public void run() {
                    try {
                        boolean ok = on ? bt.disable() : bt.enable();
                        if (!ok) { toast(); open(Settings.ACTION_BLUETOOTH_SETTINGS); }
                        else { box.postDelayed(new Runnable() { public void run() { render(); } }, 900); box.postDelayed(new Runnable() { public void run() { render(); } }, 2500); }   // el adaptador tarda en cambiar de estado
                    } catch (SecurityException e) { open(Settings.ACTION_BLUETOOTH_SETTINGS); }
                } }));
        box.getChildAt(box.getChildCount() - 1).setOnLongClickListener(new View.OnLongClickListener() {
            public boolean onLongClick(View v) { open(Settings.ACTION_BLUETOOTH_SETTINGS); return true; } });
    }

    private void wifi() {
        WifiManager wm = (WifiManager) a.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
        boolean on = wm != null && wm.isWifiEnabled();
        box.addView(link("Wi-Fi: " + (on ? "ENCENDIDO" : "APAGADO"),
                "Android no deja que una app lo conmute: abre el panel del sistema (limitación técnica)",
                new Runnable() { public void run() {
                    if (android.os.Build.VERSION.SDK_INT < 29) { open(Settings.ACTION_WIFI_SETTINGS); return; }
                    try { a.startActivity(new Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); }
                    catch (Exception e) { open(Settings.ACTION_WIFI_SETTINGS); } } }));
    }

    private void dnd() {
        final NotificationManager nm = (NotificationManager) a.getSystemService(Context.NOTIFICATION_SERVICE);
        if (!nm.isNotificationPolicyAccessGranted()) {
            box.addView(link("No molestar", "Requiere conceder el acceso a la política de notificaciones (una vez)",
                    new Runnable() { public void run() { open(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS); } }));
            return;
        }
        final boolean on = nm.getCurrentInterruptionFilter() != NotificationManager.INTERRUPTION_FILTER_ALL;
        box.addView(link("No molestar: " + (on ? "ACTIVO" : "APAGADO"), "Tocar para " + (on ? "desactivarlo" : "silenciar todo salvo alarmas"),
                new Runnable() { public void run() {
                    nm.setInterruptionFilter(on ? NotificationManager.INTERRUPTION_FILTER_ALL : NotificationManager.INTERRUPTION_FILTER_ALARMS);
                    box.postDelayed(new Runnable() { public void run() { render(); } }, 400);
                } }));
    }

    private void fontScale() {
        float cur = a.getResources().getConfiguration().fontScale;
        LinearLayout r = labelled("Tamaño de letra: " + Math.round(cur * 100) + " %",
                Settings.System.canWrite(a) ? "Se aplica a todo el sistema" : "Requiere el permiso «Modificar ajustes del sistema» (ver Brillo)");
        if (Settings.System.canWrite(a)) {
            LinearLayout row = new LinearLayout(a);
            final float[] opts = {1.0f, 1.15f, 1.3f, 1.5f};
            for (final float f : opts) {
                TextView t = Theme.tv(a, Math.round(f * 100) + " %", 15, Math.abs(cur - f) < 0.02f ? Theme.onAccent : Theme.text, true, false);
                t.setGravity(Gravity.CENTER);
                t.setMinHeight(Theme.dp(48));
                t.setContentDescription("Tamaño de letra " + Math.round(f * 100) + " por ciento");
                t.setBackground(Math.abs(cur - f) < 0.02f ? Theme.box(Theme.accent, Theme.accent, 1, 3) : Theme.box(Theme.surface, Theme.line, 1, 3));
                Theme.card(t);
                if (Math.abs(cur - f) < 0.02f) t.setBackground(Theme.box(Theme.accent, Theme.accent, 1, 3));
                t.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                    try { Settings.System.putFloat(a.getContentResolver(), Settings.System.FONT_SCALE, f); } catch (Exception e) { toast(); } } });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
                lp.setMargins(Theme.dp(2), Theme.dp(6), Theme.dp(2), 0);
                row.addView(t, lp);
            }
            r.addView(row, new LinearLayout.LayoutParams(-1, -2));
        } else {
            r.setClickable(true);
            r.setFocusable(true);
            r.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { open(Settings.ACTION_DISPLAY_SETTINGS); } });
        }
        box.addView(r);
        box.addView(rule());
    }

    private void toast() { Toast.makeText(a, "No se pudo cambiar: se abre el ajuste del sistema", Toast.LENGTH_SHORT).show(); }
}
