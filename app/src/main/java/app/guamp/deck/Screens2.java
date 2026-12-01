package app.guamp.deck;

import android.content.Context;
import android.content.pm.PackageManager;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.location.GnssStatus;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.os.StatFs;
import android.os.SystemClock;
import android.os.storage.StorageManager;
import android.os.storage.StorageVolume;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.Locale;

/** Temporizador persistente, sensores en vivo, GPS y almacenamiento. */
final class Screens2 {
    private Screens2() {}

    // ------------------------------------------------------------------ ENFOQUE (persistente)
    /** Estado en SharedPreferences con hora de pared + AlarmManager: sobrevive a navegacion, suspension y muerte del proceso. */
    static final class Timer extends Screens.Page {
        private TextView time, go;
        private final Handler h = new Handler(Looper.getMainLooper());
        private final Runnable tick = new Runnable() {
            public void run() { draw(); if (running() && remaining() > 0) h.postDelayed(this, 250); else if (running()) { finishUi(); } }
        };

        Timer(MainActivity a) { super(a, "Enfoque"); }

        private boolean running() { return Theme.prefs(a).getBoolean("timer_running", false); }
        private long end() { return Theme.prefs(a).getLong("timer_end", 0); }
        private long total() { return Theme.prefs(a).getLong("timer_total", 25 * 60_000L); }

        private long remaining() {
            if (running()) return Math.max(0, end() - System.currentTimeMillis());
            long r = Theme.prefs(a).getLong("timer_rem", -1);
            return r < 0 ? total() : r;
        }

        @Override void fill(LinearLayout c) {
            time = Theme.tv(a, "", 72, Theme.text, false, false);
            time.setTypeface(android.graphics.Typeface.create("sans-serif-thin", android.graphics.Typeface.NORMAL));
            time.setGravity(Gravity.CENTER);
            time.setPadding(0, Theme.dp(30), 0, Theme.dp(30));
            time.setContentDescription("Tiempo restante");
            c.addView(time, new LinearLayout.LayoutParams(-1, -2));
            LinearLayout presets = new LinearLayout(a);
            for (final int m : new int[]{5, 15, 25, 45, 90}) {
                View b = Screens.button(a, m + "′", v -> {
                    stopTimer();
                    Theme.prefs(a).edit().putLong("timer_total", m * 60_000L).putLong("timer_rem", m * 60_000L).apply();
                    draw();
                });
                LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1f);
                p.setMargins(Theme.dp(2), 0, Theme.dp(2), 0);
                ((TextView) b).setPadding(0, 0, 0, 0);
                presets.addView(b, p);
            }
            c.addView(presets, new LinearLayout.LayoutParams(-1, -2));
            go = (TextView) Screens.button(a, "INICIAR", v -> { if (running()) pauseTimer(); else startTimer(); });
            go.setTextColor(Theme.onAccent);
            go.setBackground(Theme.box(Theme.accent, Theme.accent, 1, 3));
            LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(-1, Theme.dp(56));
            gp.topMargin = Theme.dp(18);
            c.addView(go, gp);
            c.addView(Content.note(a, "Sigue contando aunque salgas de esta pantalla o se apague el teléfono: avisa con notificación y vibración."));
            draw();
        }

        void startTimer() {
            long rem = remaining();
            if (rem <= 0) rem = total();
            long end = System.currentTimeMillis() + rem;
            Theme.prefs(a).edit().putBoolean("timer_running", true).putLong("timer_end", end).apply();
            TimerReceiver.schedule(a, end);
            a.getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            h.removeCallbacks(tick);
            h.post(tick);
        }

        void pauseTimer() {
            long rem = remaining();
            TimerReceiver.cancel(a);
            Theme.prefs(a).edit().putBoolean("timer_running", false).putLong("timer_rem", rem).apply();
            a.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            h.removeCallbacks(tick);
            draw();
        }

        void stopTimer() {
            TimerReceiver.cancel(a);
            Theme.prefs(a).edit().putBoolean("timer_running", false).putLong("timer_rem", -1).apply();
            a.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            h.removeCallbacks(tick);
        }

        void finishUi() {
            a.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            Theme.prefs(a).edit().putBoolean("timer_running", false).putLong("timer_rem", 0).apply();
            draw();
        }

        void draw() {
            if (time == null) return;
            long s = (remaining() + 999) / 1000;
            time.setText(String.format(Locale.US, "%02d:%02d", s / 60, s % 60));
            go.setText(running() ? "PAUSAR" : (Theme.prefs(a).getLong("timer_rem", -1) == 0 ? "NUEVA SESIÓN" : "INICIAR"));
        }

        @Override void onShow() {
            if (time == null) return;
            if (Theme.prefs(a).getLong("timer_rem", -1) == 0 && !running()) Theme.prefs(a).edit().putLong("timer_rem", -1).apply();
            if (running()) { TimerReceiver.restore(a); a.getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); h.removeCallbacks(tick); h.post(tick); }
            draw();
        }

        // el temporizador NO se pausa al salir: solo se suelta la pantalla encendida y el refresco de UI
        @Override void onHide() {
            h.removeCallbacks(tick);
            a.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        }
    }

    // ------------------------------------------------------------------ SENSORES EN VIVO
    static final class LiveSensors extends Screens.Page implements SensorEventListener {
        private static final int[] TYPES = {Sensor.TYPE_LIGHT, Sensor.TYPE_ACCELEROMETER, Sensor.TYPE_GYROSCOPE,
                Sensor.TYPE_MAGNETIC_FIELD, Sensor.TYPE_PROXIMITY, Sensor.TYPE_PRESSURE};
        private static final String[] NAMES = {"Luz ambiental (lx)", "Acelerómetro (m/s²)", "Giroscopio (rad/s)",
                "Magnetómetro / brújula (µT)", "Proximidad (cm)", "Barómetro (hPa)"};
        private final TextView[] rows = new TextView[TYPES.length];
        private final float[][] first = new float[TYPES.length][];
        private final boolean[] moved = new boolean[TYPES.length];
        private final long[] count = new long[TYPES.length];
        private final float[] acc = new float[3], mag = new float[3];
        private boolean hasAcc, hasMag;
        private TextView heading;
        private SensorManager sm;

        LiveSensors(MainActivity a) { super(a, "Sensores en vivo"); }

        @Override void fill(LinearLayout c) {
            sm = (SensorManager) a.getSystemService(Context.SENSOR_SERVICE);
            c.addView(Content.note(a, "DETECTADO = existe en Android. RESPONDE = el valor cambió mientras esta pantalla estaba abierta (mueve, tapa o ilumina el teléfono). Sin cambio no se da por probado."));
            for (int i = 0; i < TYPES.length; i++) {
                rows[i] = Theme.tv(a, "", 13, Theme.text, false, true);
                rows[i].setPadding(Theme.dp(14), Theme.dp(10), Theme.dp(14), Theme.dp(10));
                Theme.card(rows[i]);
                rows[i].setFocusable(true);
                LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
                p.bottomMargin = Theme.dp(6);
                c.addView(rows[i], p);
                rows[i].setText(NAMES[i] + "\n" + (sm.getDefaultSensor(TYPES[i]) == null ? "NO DETECTADO" : "detectado · esperando eventos…"));
            }
            heading = Theme.tv(a, "Rumbo: —", 15, Theme.accent, true, true);
            heading.setPadding(Theme.dp(4), Theme.dp(8), 0, 0);
            c.addView(heading);
        }

        @Override void onShow() {
            if (sm == null) return;
            for (int i = 0; i < TYPES.length; i++) { first[i] = null; moved[i] = false; count[i] = 0; }
            for (int t : TYPES) {
                Sensor s = sm.getDefaultSensor(t);
                if (s != null) sm.registerListener(this, s, SensorManager.SENSOR_DELAY_UI);
            }
        }

        @Override void onHide() { if (sm != null) sm.unregisterListener(this); }

        @Override public void onSensorChanged(SensorEvent e) {
            for (int i = 0; i < TYPES.length; i++) {
                if (e.sensor.getType() != TYPES[i]) continue;
                count[i]++;
                if (first[i] == null) first[i] = e.values.clone();
                else for (int k = 0; k < Math.min(3, e.values.length); k++) {
                    float tol = TYPES[i] == Sensor.TYPE_LIGHT ? 1f : TYPES[i] == Sensor.TYPE_PRESSURE ? 0.3f : 0.15f;
                    if (Math.abs(e.values[k] - first[i][k]) > tol) moved[i] = true;
                }
                StringBuilder v = new StringBuilder();
                for (int k = 0; k < Math.min(3, e.values.length); k++) v.append(String.format(Locale.US, "%8.2f", e.values[k]));
                rows[i].setText(NAMES[i] + "\n" + v + "\n" + (moved[i] ? "RESPONDE ✔" : "detectado · aún sin cambios") + " · " + count[i] + " eventos");
            }
            if (e.sensor.getType() == Sensor.TYPE_ACCELEROMETER) { System.arraycopy(e.values, 0, acc, 0, 3); hasAcc = true; }
            if (e.sensor.getType() == Sensor.TYPE_MAGNETIC_FIELD) { System.arraycopy(e.values, 0, mag, 0, 3); hasMag = true; }
            if (hasAcc && hasMag) {
                float[] r = new float[9], o = new float[3];
                if (SensorManager.getRotationMatrix(r, null, acc, mag)) {
                    SensorManager.getOrientation(r, o);
                    heading.setText(String.format(Locale.US, "Rumbo magnético: %.0f°", (Math.toDegrees(o[0]) + 360) % 360));
                }
            }
        }

        @Override public void onAccuracyChanged(Sensor s, int acc) {}
    }

    // ------------------------------------------------------------------ GPS
    static final class Gps extends Screens.Page implements LocationListener {
        private TextView out;
        private LocationManager lm;
        private int sats, used;
        private Location last;
        private long since;
        private boolean listening;
        private final GnssStatus.Callback cb = new GnssStatus.Callback() {
            @Override public void onSatelliteStatusChanged(GnssStatus s) {
                sats = s.getSatelliteCount();
                used = 0;
                for (int i = 0; i < sats; i++) if (s.usedInFix(i)) used++;
                draw();
            }
        };

        Gps(MainActivity a) { super(a, "GPS"); }

        @Override void fill(LinearLayout c) {
            out = Screens.mono(a, 13);
            c.addView(out);
            c.addView(Screens.button(a, "PERMISO DE UBICACIÓN", v ->
                    a.requestPermissions(new String[]{android.Manifest.permission.ACCESS_FINE_LOCATION}, 6)));
            c.addView(Content.note(a, "Sin cielo abierto es normal no obtener fijación. El resultado de una prueba en exterior queda PENDIENTE hasta que ocurra."));
            lm = (LocationManager) a.getSystemService(Context.LOCATION_SERVICE);
            draw();
        }

        boolean perm() { return a.checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED; }

        @Override void onShow() {
            if (lm == null) return;
            since = SystemClock.elapsedRealtime();
            if (perm() && !listening) {
                try {
                    lm.registerGnssStatusCallback(cb, new Handler(Looper.getMainLooper()));
                    lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000, 0, this);
                    listening = true;
                } catch (Exception e) { Toast.makeText(a, "GPS: " + e.getMessage(), Toast.LENGTH_LONG).show(); }
            }
            draw();
        }

        @Override void onHide() {
            if (listening) { lm.unregisterGnssStatusCallback(cb); lm.removeUpdates(this); listening = false; }
        }

        void draw() {
            if (out == null) return;
            StringBuilder s = new StringBuilder();
            s.append("permiso: ").append(perm() ? "concedido" : "NO concedido").append('\n');
            s.append("proveedor GPS: ").append(lm != null && lm.isProviderEnabled(LocationManager.GPS_PROVIDER) ? "activado" : "desactivado en Ajustes").append('\n');
            s.append("satélites vistos: ").append(sats).append(" · usados en fijación: ").append(used).append('\n');
            if (last != null) s.append(String.format(Locale.US, "FIJACIÓN: %.5f, %.5f ±%.0f m%n", last.getLatitude(), last.getLongitude(), last.getAccuracy()));
            else s.append("fijación: ninguna").append(listening ? " (esperando " + (SystemClock.elapsedRealtime() - since) / 1000 + " s)" : "");
            out.setText(s);
        }

        @Override public void onLocationChanged(Location l) { last = l; draw(); }
        @Override public void onStatusChanged(String p, int s, Bundle b) {}
        @Override public void onProviderEnabled(String p) { draw(); }
        @Override public void onProviderDisabled(String p) { draw(); }
    }

    // ------------------------------------------------------------------ ALMACENAMIENTO
    static final class Storage extends Screens.Page {
        private LinearLayout list;
        Storage(MainActivity a) { super(a, "Almacenamiento"); }

        @Override void fill(LinearLayout c) {
            list = new LinearLayout(a);
            list.setOrientation(LinearLayout.VERTICAL);
            c.addView(list);
            draw();
        }

        @Override void onShow() { if (list != null) draw(); }

        void draw() {
            list.removeAllViews();
            StorageManager sm = (StorageManager) a.getSystemService(Context.STORAGE_SERVICE);
            File[] ext = a.getExternalFilesDirs(null);
            int n = 0;
            for (StorageVolume v : sm.getStorageVolumes()) {
                n++;
                File d = v.getDirectory();
                String free = "—";
                if (d != null && "mounted".equals(v.getState())) {
                    try { StatFs sf = new StatFs(d.getPath()); free = String.format(Locale.US, "%.1f / %.1f GB libres", sf.getAvailableBytes() / 1e9, sf.getTotalBytes() / 1e9); }
                    catch (Exception ignored) {}
                }
                final File probe = dirFor(ext, d);
                LinearLayout row = new LinearLayout(a);
                row.setOrientation(LinearLayout.VERTICAL);
                row.setPadding(Theme.dp(14), Theme.dp(10), Theme.dp(14), Theme.dp(10));
                Theme.card(row);
                row.addView(Theme.tv(a, v.getDescription(a) + (v.isPrimary() ? " · principal" : "") + (v.isRemovable() ? " · extraíble" : ""), 16, Theme.text, true, false));
                row.addView(Theme.tv(a, v.getState() + " · " + free, 12, Theme.dim, false, true));
                final TextView res = Theme.tv(a, probe == null ? "sin carpeta de prueba en este volumen" : "", 12, Theme.accent, false, true);
                row.addView(res);
                if (probe != null) row.setOnClickListener(x -> res.setText(ioTest(probe)));
                LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
                p.bottomMargin = Theme.dp(8);
                list.addView(row, p);
            }
            list.addView(Content.note(a, n + " volumen(es). Toca uno para medir E/S (escribe y lee 32 MB en la carpeta propia de la app y lo borra). OTG y microSD: PENDIENTE de prueba con hardware físico."));
        }

        private File dirFor(File[] ext, File root) {
            if (root == null) return null;
            for (File f : ext) if (f != null && f.getPath().startsWith(root.getPath())) return f;
            return null;
        }

        private String ioTest(File dir) {
            try {
                dir.mkdirs();
                File f = new File(dir, "iotest.bin");
                byte[] buf = new byte[1 << 20];
                new java.util.Random(1).nextBytes(buf);
                long t0 = SystemClock.elapsedRealtime();
                try (FileOutputStream o = new FileOutputStream(f)) { for (int i = 0; i < 32; i++) o.write(buf); o.getFD().sync(); }
                long t1 = SystemClock.elapsedRealtime();
                long tot = 0;
                try (FileInputStream in = new FileInputStream(f)) { for (int r; (r = in.read(buf)) > 0; ) tot += r; }
                long t2 = SystemClock.elapsedRealtime();
                f.delete();
                return String.format(Locale.US, "escritura %.0f MB/s · lectura %.0f MB/s (lectura puede venir de caché)", 32000.0 / Math.max(1, t1 - t0), tot / 1e3 / Math.max(1, t2 - t1));
            } catch (Exception e) {
                return "fallo: " + e.getMessage();
            }
        }
    }

    // ------------------------------------------------------------------ PERFILES
    /** Perfiles como RECOMENDACIONES: muestra el estado real y abre el ajuste correspondiente. No ejecuta nada privilegiado. */
    static final class Profiles extends Screens.Page {
        Profiles(MainActivity a) { super(a, "Perfiles"); }

        private String state() {
            StringBuilder s = new StringBuilder();
            try {
                int br = android.provider.Settings.System.getInt(a.getContentResolver(), android.provider.Settings.System.SCREEN_BRIGHTNESS, -1);
                int auto = android.provider.Settings.System.getInt(a.getContentResolver(), android.provider.Settings.System.SCREEN_BRIGHTNESS_MODE, 0);
                s.append(String.format(Locale.US, "brillo %d/255 (%s)%n", br, auto == 1 ? "auto" : "manual"));
            } catch (Exception ignored) {}
            android.os.PowerManager pm = (android.os.PowerManager) a.getSystemService(Context.POWER_SERVICE);
            s.append("ahorro de batería: ").append(pm.isPowerSaveMode() ? "activo" : "inactivo").append('\n');
            android.app.NotificationManager nm = (android.app.NotificationManager) a.getSystemService(Context.NOTIFICATION_SERVICE);
            s.append("No molestar: ").append(nm.getCurrentInterruptionFilter() == android.app.NotificationManager.INTERRUPTION_FILTER_ALL ? "apagado" : "activo").append('\n');
            android.net.wifi.WifiManager wm = (android.net.wifi.WifiManager) a.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            s.append("Wi-Fi: ").append(wm.isWifiEnabled() ? "encendido" : "apagado");
            return s.toString();
        }

        private void card(LinearLayout c, String name, String what, final String action) {
            LinearLayout r = new LinearLayout(a);
            r.setOrientation(LinearLayout.VERTICAL);
            r.setPadding(Theme.dp(14), Theme.dp(10), Theme.dp(14), Theme.dp(10));
            Theme.card(r);
            r.addView(Theme.tv(a, name, 17, Theme.text, true, false));
            TextView d = Theme.tv(a, what, 13, Theme.dim, false, false);
            d.setPadding(0, Theme.dp(3), 0, 0);
            r.addView(d);
            r.setContentDescription(name + ". " + what);
            r.setOnClickListener(v -> {
                try { a.startActivity(new android.content.Intent(action).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)); }
                catch (Exception e) { Toast.makeText(a, "No disponible", Toast.LENGTH_SHORT).show(); }
            });
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
            p.bottomMargin = Theme.dp(8);
            c.addView(r, p);
        }

        @Override void fill(LinearLayout c) {
            c.addView(Content.note(a, "Recomendaciones basadas en lo medido (ver docs/OPTIMIZACIONES.md). Tocar abre el ajuste del sistema; GUAMP//DECK no cambia nada por su cuenta. Ningún perfil ha demostrado una mejora de rendimiento medible: son hábitos de eficiencia y concentración."));
            final TextView st = Screens.mono(a, 12);
            st.setText(state());
            st.setPadding(Theme.dp(2), 0, 0, Theme.dp(12));
            c.addView(st);
            card(c, "READ", "Brillo manual bajo, luz nocturna, No molestar. Evita sincronización en segundo plano.", android.provider.Settings.ACTION_DISPLAY_SETTINGS);
            card(c, "PLAY", "Cargador conectado, Wi-Fi apagado, mando Bluetooth. Observa la temperatura en Diagnóstico.", android.provider.Settings.ACTION_BLUETOOTH_SETTINGS);
            card(c, "MEDIA", "Auriculares con cable (menor consumo que Bluetooth); reproduce archivos locales, sin streaming.", android.provider.Settings.ACTION_SOUND_SETTINGS);
            card(c, "LAB", "Con cargador y buena ventilación; cargas largas en Termux con termux-wake-lock solo mientras se usan.", android.provider.Settings.ACTION_BATTERY_SAVER_SETTINGS);
            card(c, "ECO", "Ahorro de batería, brillo bajo, Wi-Fi y Bluetooth apagados si no se usan.", android.provider.Settings.ACTION_BATTERY_SAVER_SETTINGS);
            card(c, "DEFAULT", "Ajustes de pantalla del sistema: brillo automático y valores originales.", android.provider.Settings.ACTION_DISPLAY_SETTINGS);
        }
    }
}
