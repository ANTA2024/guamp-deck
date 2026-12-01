package app.guamp.deck;

import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.hardware.Sensor;
import android.hardware.SensorManager;
import android.hardware.input.InputManager;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.os.StatFs;
import android.os.SystemClock;
import android.os.Vibrator;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.DisplayMetrics;
import android.view.Choreographer;
import android.view.Gravity;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** Pantallas internas: diagnostico, sensores, mando, enfoque, notas y busqueda. */
final class Screens {
    private Screens() {}

    /** Pagina con cabecera (volver + titulo) y cuerpo desplazable. */
    abstract static class Page extends Screen {
        private final String title;
        LinearLayout col;
        Page(MainActivity a, String title) { super(a); this.title = title; }
        abstract void fill(LinearLayout col);

        @Override View build() {
            ScrollView sv = new ScrollView(a);
            sv.setFillViewport(true);
            sv.setVerticalScrollBarEnabled(false);
            col = new LinearLayout(a);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setPadding(Theme.dp(18), Theme.dp(6), Theme.dp(18), Theme.dp(18));
            sv.addView(col, new ScrollView.LayoutParams(-1, -2));
            col.addView(ModuleScreen.backButton(a, "GUAMP//DECK"));
            TextView t = Theme.tv(a, title.toUpperCase(Locale.ROOT), 30, Theme.text, true, false);
            t.setPadding(0, Theme.dp(8), 0, Theme.dp(14));
            col.addView(t);
            fill(col);
            return sv;
        }
    }

    static TextView mono(MainActivity a, float sp) {
        TextView t = Theme.tv(a, "", sp, Theme.text, false, true);
        t.setLineSpacing(0, 1.15f);
        return t;
    }

    static View button(final MainActivity a, String label, View.OnClickListener l) {
        TextView t = Theme.tv(a, label, 12, Theme.text, true, true);
        t.setLetterSpacing(0.1f);
        t.setGravity(Gravity.CENTER);
        t.setMinHeight(Theme.dp(48));
        t.setPadding(Theme.dp(14), 0, Theme.dp(14), 0);
        t.setContentDescription(label);
        t.setOnClickListener(l);
        Theme.card(t);
        return t;
    }

    static String read(String path) {
        try (BufferedReader r = new BufferedReader(new FileReader(path))) {
            return r.readLine();
        } catch (Exception e) {
            return null;
        }
    }

    // ------------------------------------------------------------------ DIAGNOSTICO
    static final class Diag extends Page {
        private TextView out;
        private final Handler h = new Handler(Looper.getMainLooper());
        private boolean running;
        private final long[] ft = new long[240];
        private int fn;
        private long last;
        private final Choreographer.FrameCallback cb = new Choreographer.FrameCallback() {
            public void doFrame(long ns) {
                if (!running) return;
                if (last != 0) ft[fn++ % ft.length] = ns - last;
                last = ns;
                Choreographer.getInstance().postFrameCallback(this);
            }
        };
        private final Runnable tick = new Runnable() {
            public void run() {
                if (!running) return;
                final long[] snap = Arrays.copyOf(ft, ft.length);
                final int n = fn;
                if (!busy) {
                    busy = true;
                    new Thread(new Runnable() {
                        public void run() {
                            final String r = report(snap, n);   // E/S de /sys y /proc fuera del hilo UI
                            h.post(new Runnable() { public void run() { busy = false; if (running) out.setText(r); } });
                        }
                    }).start();
                }
                h.postDelayed(this, 1000);
            }
        };
        private volatile boolean busy;

        Diag(MainActivity a) { super(a, "Diagnóstico"); }

        @Override void fill(LinearLayout c) {
            out = mono(a, 11.5f);
            c.addView(out);
            View b = button(a, "EXPORTAR INFORME", new View.OnClickListener() {
                public void onClick(View v) { export(); } });
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
            p.topMargin = Theme.dp(16);
            c.addView(b, p);
            out.setText("midiendo…");
        }

        @Override void onShow() {
            running = true;
            last = 0;
            fn = 0;
            Choreographer.getInstance().postFrameCallback(cb);
            h.post(tick);
        }

        @Override void onHide() {
            running = false;
            h.removeCallbacks(tick);
            Choreographer.getInstance().removeFrameCallback(cb);
        }

        String report() { return report(Arrays.copyOf(ft, ft.length), fn); }

        String report(long[] ft, int fn) {
            StringBuilder s = new StringBuilder();
            s.append("== SISTEMA\n");
            s.append(Build.MODEL).append(" · Android ").append(Build.VERSION.RELEASE)
                    .append(" (API ").append(Build.VERSION.SDK_INT).append(")\n");
            s.append("parche ").append(Build.VERSION.SECURITY_PATCH).append(" · ABI ").append(Build.SUPPORTED_ABIS[0]).append('\n');
            DisplayMetrics dm = a.getResources().getDisplayMetrics();
            s.append(String.format(Locale.US, "pantalla %dx%d · %ddpi · %.0f Hz\n", dm.widthPixels, dm.heightPixels, dm.densityDpi,
                    ((WindowManager) a.getSystemService(Context.WINDOW_SERVICE)).getDefaultDisplay().getRefreshRate()));

            s.append("\n== CPU (MHz actuales)\n");
            StringBuilder cpu = new StringBuilder();
            int seen = 0;
            for (int i = 0; i < 8; i++) {
                String f = read("/sys/devices/system/cpu/cpu" + i + "/cpufreq/scaling_cur_freq");
                if (f != null) { seen++; try { cpu.append(String.format(Locale.US, "cpu%d %4d  ", i, Long.parseLong(f.trim()) / 1000)); } catch (NumberFormatException e) { cpu.append("cpu" + i + "  off  "); } if (i == 3) cpu.append('\n'); }
            }
            s.append(seen > 0 ? cpu.toString() : "sin acceso a cpufreq desde una app (SELinux)").append('\n');
            s.append(Runtime.getRuntime().availableProcessors()).append(" núcleos visibles\n");

            s.append("\n== MEMORIA\n");
            ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
            ((ActivityManager) a.getSystemService(Context.ACTIVITY_SERVICE)).getMemoryInfo(mi);
            s.append(String.format(Locale.US, "RAM disponible %d / %d MB%s\n", mi.availMem >> 20, mi.totalMem >> 20, mi.lowMemory ? "  [BAJA]" : ""));
            long swT = 0, swF = 0;
            try (BufferedReader r = new BufferedReader(new FileReader("/proc/meminfo"))) {
                for (String l; (l = r.readLine()) != null; ) {
                    if (l.startsWith("SwapTotal:")) swT = Long.parseLong(l.replaceAll("\\D+", ""));
                    if (l.startsWith("SwapFree:")) swF = Long.parseLong(l.replaceAll("\\D+", ""));
                }
            } catch (Exception ignored) {}
            s.append(String.format(Locale.US, "swap/zram usado %d / %d MB\n", (swT - swF) >> 10, swT >> 10));
            String psi = read("/proc/pressure/memory");
            s.append("presión de memoria: ").append(psi == null ? "sin acceso" : psi).append('\n');

            s.append("\n== BATERÍA\n");
            Intent b = a.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            BatteryManager bm = (BatteryManager) a.getSystemService(Context.BATTERY_SERVICE);
            if (b != null) {
                s.append(String.format(Locale.US, "nivel %d%% · %.1f °C · %.2f V · %s\n", b.getIntExtra("level", -1),
                        b.getIntExtra("temperature", 0) / 10f, b.getIntExtra("voltage", 0) / 1000f,
                        b.getIntExtra("plugged", 0) != 0 ? "con cargador" : "con batería"));
            }
            int ua = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW);
            s.append(String.format(Locale.US, "corriente %d mA\n", ua / 1000));

            String cyc = read("/sys/class/power_supply/battery/cycle_count");
            String hlth = read("/sys/class/power_supply/battery/health");
            s.append("ciclos: ").append(cyc == null ? "sin acceso desde la app" : cyc).append(" · salud: ").append(hlth == null ? "n/d" : hlth).append('\n');

            s.append("\n== ALMACENAMIENTO\n");
            StatFs d = new StatFs(Environment.getDataDirectory().getPath());
            s.append(String.format(Locale.US, "datos libres %.1f / %.1f GB\n", d.getAvailableBytes() / 1e9, d.getTotalBytes() / 1e9));

            s.append("\n== TEMPERATURAS (zonas térmicas)\n");
            int zs = 0;
            for (int z = 0; z < 40 && zs < 6; z++) {
                String ty = read("/sys/class/thermal/thermal_zone" + z + "/type"), tp = read("/sys/class/thermal/thermal_zone" + z + "/temp");
                if (ty != null && tp != null && !ty.contains("step") && (ty.startsWith("cpu-1-") || ty.startsWith("gpu-usr") || ty.startsWith("emmc") || ty.startsWith("pm6125"))) {
                    try { s.append(String.format(Locale.US, "%-14s %.1f °C\n", ty, Long.parseLong(tp.trim()) / 1000f)); zs++; } catch (NumberFormatException ignored) {}
                }
            }
            if (zs == 0) s.append("sin acceso a zonas térmicas desde la app\n");

            s.append("\n== CÓDECS DE VÍDEO CON ACELERACIÓN POR HARDWARE (decodificadores)\n");
            try {
                java.util.TreeSet<String> hw = new java.util.TreeSet<>();
                for (android.media.MediaCodecInfo ci : new android.media.MediaCodecList(android.media.MediaCodecList.ALL_CODECS).getCodecInfos()) {
                    if (ci.isEncoder() || !ci.isHardwareAccelerated()) continue;
                    for (String t : ci.getSupportedTypes()) if (t.startsWith("video/")) hw.add(t.substring(6));
                }
                s.append(hw.isEmpty() ? "ninguno reportado" : hw.toString()).append('\n');
            } catch (Exception e) { s.append("no disponible\n"); }

            s.append("\n== BLOQUEOS DEL HILO UI (vista abierta)\n");
            int n = Math.min(fn, ft.length);
            if (n < 30) s.append("recopilando… (").append(n).append(" fotogramas)\n");
            else {
                long mx = 0; int jank = 0;
                for (int k = 0; k < n; k++) { if (ft[k] > mx) mx = ft[k]; if (ft[k] > 25_000_000L) jank++; }
                s.append(String.format(Locale.US, "fotogramas >25 ms: %d de %d · peor %.1f ms\n", jank, n, mx / 1e6));
                s.append("(el intervalo normal es el refresco de pantalla; solo los picos indican bloqueo)\n");
            }
            s.append("presión de memoria (PSI) y procesos: solo por adb, ver tools/baseline.sh\n");
            return s.toString();
        }

        void export() {
            try {
                File dir = a.getExternalFilesDir(null);
                File f = new File(dir, "diag-" + new java.text.SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(new java.util.Date()) + ".txt");
                try (FileOutputStream o = new FileOutputStream(f)) { o.write(report().getBytes("UTF-8")); }
                Toast.makeText(a, "Guardado: " + f.getAbsolutePath(), Toast.LENGTH_LONG).show();
            } catch (Exception e) {
                Toast.makeText(a, "No se pudo exportar: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        }
    }

    // ------------------------------------------------------------------ SENSORES
    static final class Sensors extends Page {
        Sensors(MainActivity a) { super(a, "Sensores"); }

        @Override void fill(LinearLayout c) {
            SensorManager sm = (SensorManager) a.getSystemService(Context.SENSOR_SERVICE);
            List<Sensor> l = sm.getSensorList(Sensor.TYPE_ALL);
            TextView n = Theme.tv(a, l.size() + " sensores reportados por Android", 12, Theme.dim, false, true);
            n.setPadding(0, 0, 0, Theme.dp(12));
            c.addView(n);
            for (Sensor s : l) {
                LinearLayout row = new LinearLayout(a);
                row.setOrientation(LinearLayout.VERTICAL);
                row.setPadding(Theme.dp(14), Theme.dp(10), Theme.dp(14), Theme.dp(10));
                Theme.card(row);
                row.setFocusable(true);
                row.addView(Theme.tv(a, s.getName(), 14, Theme.text, true, false));
                String type = s.getStringType().replace("android.sensor.", "");
                TextView sub = Theme.tv(a, String.format(Locale.US, "%s · %s · %.2f mA · rango %.1f%s", type, s.getVendor(),
                        s.getPower(), s.getMaximumRange(), s.isWakeUpSensor() ? " · wake-up" : ""), 11, Theme.dim, false, true);
                sub.setPadding(0, Theme.dp(3), 0, 0);
                row.addView(sub);
                LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
                p.bottomMargin = Theme.dp(6);
                c.addView(row, p);
            }
        }
    }

    // ------------------------------------------------------------------ MANDO
    static final class Gamepad extends Page {
        private TextView devs, log, axes;
        private final ArrayList<String> lines = new ArrayList<>();

        Gamepad(MainActivity a) { super(a, "Prueba de mando"); }

        @Override void fill(LinearLayout c) {
            devs = mono(a, 12);
            axes = mono(a, 12);
            log = mono(a, 12);
            c.addView(devs);
            View sp = new View(a);
            c.addView(sp, new LinearLayout.LayoutParams(-1, Theme.dp(14)));
            c.addView(axes);
            View sp2 = new View(a);
            c.addView(sp2, new LinearLayout.LayoutParams(-1, Theme.dp(14)));
            c.addView(log);
            refreshDevices();
            axes.setText("Mueve un stick o pulsa un gatillo…");
            log.setText("Pulsa botones del mando Bluetooth. START del mando o Atrás para salir.");
        }

        void refreshDevices() {
            StringBuilder s = new StringBuilder("== MANDOS DETECTADOS\n");
            int n = 0;
            for (int id : InputDevice.getDeviceIds()) {
                InputDevice d = InputDevice.getDevice(id);
                if (d != null && ((d.getSources() & InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD
                        || (d.getSources() & InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK)) {
                    s.append(d.getName()).append('\n'); n++;
                }
            }
            devs.setText(n == 0 ? s.append("ninguno (empareja uno en PLAY ▸ Emparejar mando)").toString() : s.toString());
        }

        @Override void onShow() { if (devs != null) refreshDevices(); }

        @Override boolean onKey(KeyEvent e) {
            if (e.getKeyCode() == KeyEvent.KEYCODE_BACK) return false;
            if (e.getKeyCode() == KeyEvent.KEYCODE_BUTTON_START && e.getAction() == KeyEvent.ACTION_UP) { a.pop(); return true; }
            if (e.getRepeatCount() == 0) {
                lines.add(0, (e.getAction() == KeyEvent.ACTION_DOWN ? "▼ " : "▲ ") + KeyEvent.keyCodeToString(e.getKeyCode()).replace("KEYCODE_", ""));
                while (lines.size() > 10) lines.remove(lines.size() - 1);
                StringBuilder s = new StringBuilder("== ÚLTIMOS EVENTOS\n");
                for (String l : lines) s.append(l).append('\n');
                log.setText(s);
            }
            return true;
        }

        @Override boolean onMotion(MotionEvent e) {
            if ((e.getSource() & (InputDevice.SOURCE_JOYSTICK | InputDevice.SOURCE_GAMEPAD)) == 0) return false;
            axes.setText(String.format(Locale.US,
                    "== EJES\nL  x %+.2f  y %+.2f\nR  x %+.2f  y %+.2f\nLT %.2f   RT %.2f\nHAT %+.0f %+.0f",
                    e.getAxisValue(MotionEvent.AXIS_X), e.getAxisValue(MotionEvent.AXIS_Y),
                    e.getAxisValue(MotionEvent.AXIS_Z), e.getAxisValue(MotionEvent.AXIS_RZ),
                    e.getAxisValue(MotionEvent.AXIS_LTRIGGER), e.getAxisValue(MotionEvent.AXIS_RTRIGGER),
                    e.getAxisValue(MotionEvent.AXIS_HAT_X), e.getAxisValue(MotionEvent.AXIS_HAT_Y)));
            return true;
        }
    }

    // ------------------------------------------------------------------ ENFOQUE
    static final class Timer extends Page {
        private TextView time, go;
        private long remaining = 25 * 60_000L, endAt;
        private boolean running;
        private final Handler h = new Handler(Looper.getMainLooper());
        private final Runnable tick = new Runnable() {
            public void run() {
                if (!running) return;
                remaining = Math.max(0, endAt - SystemClock.elapsedRealtime());
                draw();
                if (remaining == 0) { finish(); return; }
                h.postDelayed(this, 250);
            }
        };

        Timer(MainActivity a) { super(a, "Enfoque"); }

        @Override void fill(LinearLayout c) {
            time = Theme.tv(a, "", 72, Theme.text, false, false);
            time.setTypeface(android.graphics.Typeface.create("sans-serif-thin", android.graphics.Typeface.NORMAL));
            time.setGravity(Gravity.CENTER);
            time.setPadding(0, Theme.dp(30), 0, Theme.dp(30));
            time.setContentDescription("Tiempo restante");
            c.addView(time, new LinearLayout.LayoutParams(-1, -2));

            LinearLayout presets = new LinearLayout(a);
            for (final int m : new int[]{15, 25, 45, 90}) {
                View b = button(a, m + "′", new View.OnClickListener() {
                    public void onClick(View v) { stop(); remaining = m * 60_000L; draw(); } });
                LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1f);
                p.setMargins(Theme.dp(3), 0, Theme.dp(3), 0);
                presets.addView(b, p);
            }
            c.addView(presets, new LinearLayout.LayoutParams(-1, -2));

            go = (TextView) button(a, "INICIAR", new View.OnClickListener() {
                public void onClick(View v) { if (running) stop(); else start(); } });
            go.setTextColor(Theme.onAccent);
            go.setBackground(Theme.box(Theme.accent, Theme.accent, 1, 3));
            LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(-1, Theme.dp(56));
            gp.topMargin = Theme.dp(18);
            c.addView(go, gp);
            draw();
        }

        void start() {
            if (remaining <= 0) remaining = 25 * 60_000L;
            endAt = SystemClock.elapsedRealtime() + remaining;
            running = true;
            a.getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            h.post(tick);
            draw();
        }

        void stop() {
            running = false;
            h.removeCallbacks(tick);
            a.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            draw();
        }

        void finish() {
            stop();
            Vibrator vb = (Vibrator) a.getSystemService(Context.VIBRATOR_SERVICE);
            if (vb != null) vb.vibrate(600);
            Toast.makeText(a, "Sesión de enfoque completada", Toast.LENGTH_LONG).show();
        }

        void draw() {
            long s = (remaining + 999) / 1000;
            time.setText(String.format(Locale.US, "%02d:%02d", s / 60, s % 60));
            go.setText(running ? "PAUSAR" : "INICIAR");
        }

        // LIMITE: sin servicio ni notificacion, el temporizador se PAUSA al salir de la pantalla o apagarla
        @Override void onHide() { if (running) stop(); }
    }

    // ------------------------------------------------------------------ NOTAS
    static final class Notes extends Page {
        private EditText ed;
        Notes(MainActivity a) { super(a, "Notas"); }

        /** Añade un bloque al final de notes.txt de forma atómica (temporal + renombrado). Devuelve false si no se pudo. */
        static boolean append(MainActivity a, String block) {
            try {
                File f = new File(a.getFilesDir(), "notes.txt"), tmp = new File(a.getFilesDir(), "notes.tmp");
                StringBuilder s = new StringBuilder();
                if (f.exists()) try (FileInputStream in = new FileInputStream(f); BufferedReader r = new BufferedReader(new InputStreamReader(in, "UTF-8"))) {
                    for (String l; (l = r.readLine()) != null; ) s.append(l).append('\n');
                }
                if (s.length() > 0 && !s.toString().endsWith("\n\n")) s.append('\n');
                s.append(block.trim()).append("\n");
                try (FileOutputStream o = new FileOutputStream(tmp)) { o.write(s.toString().getBytes("UTF-8")); o.getFD().sync(); }
                return tmp.renameTo(f);
            } catch (Exception e) { return false; }
        }

        @Override void fill(LinearLayout c) {
            ed = new EditText(a);
            ed.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
            ed.setGravity(Gravity.TOP | Gravity.START);
            ed.setMinLines(14);
            ed.setTextColor(Theme.text);
            ed.setHintTextColor(Theme.dim);
            ed.setHint("Escribe aquí. Se guarda en el equipo, sin sincronización.");
            ed.setTextSize(16);
            ed.setPadding(Theme.dp(14), Theme.dp(12), Theme.dp(14), Theme.dp(12));
            ed.setBackground(Theme.box(Theme.surface, Theme.line, 1, 3));
            File f = new File(a.getFilesDir(), "notes.txt");
            if (f.exists()) {
                try (FileInputStream in = new FileInputStream(f); BufferedReader r = new BufferedReader(new InputStreamReader(in, "UTF-8"))) {
                    StringBuilder s = new StringBuilder();
                    for (String l; (l = r.readLine()) != null; ) s.append(l).append('\n');
                    ed.setText(s);
                } catch (Exception ignored) {}
            }
            c.addView(ed, new LinearLayout.LayoutParams(-1, -2));
            ed.addTextChangedListener(new TextWatcher() {
                public void beforeTextChanged(CharSequence s, int x, int y, int z) {}
                public void onTextChanged(CharSequence s, int x, int y, int z) {}
                public void afterTextChanged(Editable e) { saver.removeCallbacks(save); saver.postDelayed(save, 800); }
            });
        }

        private final Handler saver = new Handler(Looper.getMainLooper());
        private final Runnable save = new Runnable() { public void run() { onHide(); } };

        @Override void onHide() {
            if (ed == null) return;
            try {
                File tmp = new File(a.getFilesDir(), "notes.tmp");
                try (FileOutputStream o = new FileOutputStream(tmp)) { o.write(ed.getText().toString().getBytes("UTF-8")); o.getFD().sync(); }
                if (!tmp.renameTo(new File(a.getFilesDir(), "notes.txt"))) throw new java.io.IOException("rename");
            } catch (Exception e) {
                Toast.makeText(a, "No se pudo guardar la nota", Toast.LENGTH_LONG).show();
            }
        }
    }

    // ------------------------------------------------------------------ BUSQUEDA
    static final class Search extends Page {
        private LinearLayout results;
        private final List<Object[]> index = new ArrayList<>();   // {titulo, Intent|Model.Action}

        private final MainActivity ctx;
        Search(MainActivity a) { super(a, "Buscar"); ctx = a; }

        @Override void fill(LinearLayout c) {
            PackageManager pm = a.getPackageManager();
            Intent q = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
            for (ResolveInfo r : pm.queryIntentActivities(q, 0)) {
                if (r.activityInfo.packageName.equals(a.getPackageName())) continue;
                Intent i = pm.getLaunchIntentForPackage(r.activityInfo.packageName);
                if (i != null) index.add(new Object[]{r.loadLabel(pm).toString(), i});
            }
            for (Model.Module m : Model.build(a))
                for (Model.Action ac : m.actions) index.add(new Object[]{m.name + " ▸ " + ac.title, ac});
            java.util.Collections.sort(index, new java.util.Comparator<Object[]>() {
                public int compare(Object[] x, Object[] y) { return ((String) x[0]).compareToIgnoreCase((String) y[0]); } });

            final EditText ed = new EditText(a);
            ed.setSingleLine();
            ed.setHint("apps y acciones");
            ed.setHintTextColor(Theme.dim);
            ed.setTextColor(Theme.text);
            ed.setTextSize(18);
            ed.setPadding(Theme.dp(14), Theme.dp(12), Theme.dp(14), Theme.dp(12));
            ed.setBackground(Theme.box(Theme.surface, Theme.accent, 1.5f, 3));
            c.addView(ed, new LinearLayout.LayoutParams(-1, -2));
            results = new LinearLayout(a);
            results.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
            rp.topMargin = Theme.dp(12);
            c.addView(results, rp);
            ed.addTextChangedListener(new TextWatcher() {
                public void beforeTextChanged(CharSequence s, int x, int y, int z) {}
                public void onTextChanged(CharSequence s, int x, int y, int z) {}
                public void afterTextChanged(Editable e) { show(e.toString().trim().toLowerCase(Locale.ROOT)); }
            });
            show("");
        }

        void show(String q) {
            results.removeAllViews();
            int n = 0;
            for (final Object[] e : index) {
                if (!q.isEmpty() && !((String) e[0]).toLowerCase(Locale.ROOT).contains(q)) continue;
                if (n++ >= 40) break;
                TextView t = Theme.tv(a, (String) e[0], 15, Theme.text, false, false);
                t.setPadding(Theme.dp(14), 0, Theme.dp(14), 0);
                t.setMinHeight(Theme.dp(48));
                t.setGravity(Gravity.CENTER_VERTICAL);
                Theme.card(t);
                t.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        try {
                            if (e[1] instanceof Intent) ctx.startActivity((Intent) e[1]);
                            else ModuleScreen.fire(ctx, (Model.Action) e[1]);
                        } catch (Exception ex) { Toast.makeText(ctx, "No se pudo abrir", Toast.LENGTH_SHORT).show(); }
                    }
                });
                LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
                p.bottomMargin = Theme.dp(5);
                results.addView(t, p);
            }
            if (n == 0) results.addView(Theme.tv(a, "Sin resultados", 13, Theme.dim, false, true));
        }
    }
}
