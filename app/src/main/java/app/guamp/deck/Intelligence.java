package app.guamp.deck;

import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.os.BatteryManager;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.ServerSocket;
import java.net.URL;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Locale;

/**
 * GUAMP Intelligence: chat 100 % local con llama.cpp EMPAQUETADO en la propia app (libllama_server.so, compilado con el NDK, sin root,
 * sin Termux). El servidor solo escucha en 127.0.0.1, en un puerto aleatorio, con clave aleatoria de un solo uso (archivo 0600 en el
 * directorio privado, borrado tras arrancar). Se detiene al salir de la pantalla, por inactividad o por limite termico/de memoria.
 * El modelo se lee de Android/data/app.guamp.deck/files/models/*.gguf (no viaja dentro del APK).
 */
final class Intelligence extends Screens.Page {
    private static final int[] CTX = {1024, 2048, 4096};
    private static final int[] TOK = {128, 256, 512};
    private static final float MAX_BAT_C = 42.0f;          // limite termico conservador (bateria)
    private static final long IDLE_MS = 120_000, LEAVE_MS = 20_000;

    private final Handler h = new Handler(Looper.getMainLooper());
    private volatile Process proc;
    private volatile int port;
    private volatile String key;
    private volatile int pidCache = -1;
    private volatile String state = "APAGADO";             // APAGADO · CARGANDO · LISTO · GENERANDO · ERROR
    private volatile boolean cancel;
    private volatile HttpURLConnection conn;
    /** Texto recibido desde otra app (Compartir / seleccionar texto -> GUAMP Intelligence). Nunca se envia solo: se coloca en el campo. */
    static String pending;
    private static final String[][] TPL = {
            {"RESUMIR", "Resume el siguiente texto en 3 viñetas cortas, en español. No inventes datos.\n\nTEXTO:\n"},
            {"MEJORAR", "Corrige la ortografía y mejora la redacción del siguiente texto sin cambiar su significado. Devuelve solo el texto corregido.\n\nTEXTO:\n"},
            {"ESTUDIO", "Escribe 5 preguntas de estudio sobre el siguiente texto, numeradas.\n\nTEXTO:\n"},
            {"IDEAS", "Extrae las 5 ideas principales del siguiente texto como lista corta.\n\nTEXTO:\n"},
            {"TRADUCIR", "Traduce el siguiente texto al inglés si está en español, o al español si está en otro idioma. Devuelve solo la traducción.\n\nTEXTO:\n"},
            {"NOTAS", "Organiza estas notas en secciones con título y viñetas. No añadas información nueva.\n\nNOTAS:\n"},
            {"CÓDIGO", "Explica con palabras sencillas qué hace este código.\n\nCÓDIGO:\n"},
    };
    private int tmplI = -1;
    private final ArrayList<TextView> chips = new ArrayList<>();
    private int ctxI = 1, tokI = 1;
    private final ArrayList<String[]> msgs = new ArrayList<>();   // {rol, texto}
    private TextView modelBtn, status, chat, goBtn, loadBtn, ctxBtn, tokBtn, histBtn;
    private EditText input;
    private ScrollView sv;
    private String info = "";                               // ultima velocidad / 1er token
    private final Runnable idleStop = new Runnable() { public void run() { if (!"GENERANDO".equals(state)) unload("inactividad"); } };
    private final Runnable ticker = new Runnable() {
        public void run() { refresh(); if (!"APAGADO".equals(state)) h.postDelayed(this, 1500); }
    };

    Intelligence(MainActivity a) { super(a, "Intelligence"); }

    // ------------------------------------------------------------------ utilidades
    /** Mata motores huerfanos de ESTA app (mismo uid, cmdline con libllama_server). Se llama al abrir y al destruir la actividad. */
    static void sweepOrphans() {
        String[] l = new File("/proc").list();
        if (l == null) return;
        int me = android.os.Process.myPid();
        for (String s : l) {
            if (s.isEmpty() || !Character.isDigit(s.charAt(0))) continue;
            try (BufferedReader r = new BufferedReader(new java.io.FileReader("/proc/" + s + "/cmdline"))) {
                String c = r.readLine();
                int pid = Integer.parseInt(s);
                if (c != null && c.contains("libllama_server") && pid != me) android.os.Process.killProcess(pid);
            } catch (Exception ignored) {}
        }
    }

    private File modelsDir() { File d = a.getExternalFilesDir("models"); if (d != null) d.mkdirs(); return d; }
    private File[] models() {
        File d = modelsDir();
        File[] l = d == null ? null : d.listFiles((x, n) -> n.toLowerCase(Locale.ROOT).endsWith(".gguf"));
        if (l != null) java.util.Arrays.sort(l, (x, y) -> Long.compare(x.length(), y.length()));   // el mas pequeno primero
        return l == null ? new File[0] : l;
    }
    /** Modelo elegido (preferencia por nombre); por defecto el mas pequeno. */
    private File model() {
        File[] l = models();
        if (l.length == 0) return null;
        String want = Theme.prefs(a).getString("ai_model", "");
        for (File f : l) if (f.getName().equals(want)) return f;
        return l[0];
    }
    private File libServer() { return new File(a.getApplicationInfo().nativeLibraryDir, "libllama_server.so"); }
    private boolean history() { return Theme.prefs(a).getBoolean("ai_hist", false); }

    private float batC() {
        Intent b = a.registerReceiver(null, new android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        return b == null ? 0 : b.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10f;
    }

    /** PID del servidor buscado en /proc (mismo uid, sin reflexion sobre APIs ocultas). */
    private int findPid() {
        String[] l = new File("/proc").list();
        if (l == null) return -1;
        for (String s : l) {
            if (s.isEmpty() || !Character.isDigit(s.charAt(0))) continue;
            try (BufferedReader r = new BufferedReader(new java.io.FileReader("/proc/" + s + "/cmdline"))) {
                String c = r.readLine();
                if (c != null && c.contains("libllama_server")) return Integer.parseInt(s);
            } catch (Exception ignored) {}
        }
        return -1;
    }

    private long rssMb() {
        int p = pidCache;                                      // cacheado al arrancar: el hilo UI no recorre /proc
        if (p < 0) return -1;
        String s = Screens.read("/proc/" + p + "/statm");
        try { return Long.parseLong(s.split(" ")[1]) * 4 / 1024; } catch (Exception e) { return -1; }
    }

    // ------------------------------------------------------------------ interfaz
    @Override void fill(LinearLayout c) {
        status = Screens.mono(a, 14);
        status.setPadding(Theme.dp(2), 0, 0, Theme.dp(10));
        c.addView(status);

        LinearLayout row = new LinearLayout(a);
        modelBtn = (TextView) Screens.button(a, "", v -> {
            if (!("APAGADO".equals(state) || "ERROR".equals(state))) { toast("Descarga el modelo para cambiarlo"); return; }
            File[] l = models();
            if (l.length < 2) { toast("Solo hay un modelo instalado"); return; }
            File cur = model(); int i = 0;
            for (int k = 0; k < l.length; k++) if (l[k].equals(cur)) i = k;
            Theme.prefs(a).edit().putString("ai_model", l[(i + 1) % l.length].getName()).apply();
            refresh();
        });
        modelBtn.setTextSize(14);
        c.addView(modelBtn, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout.LayoutParams mbp = (LinearLayout.LayoutParams) modelBtn.getLayoutParams();
        mbp.bottomMargin = Theme.dp(6);
        loadBtn = (TextView) Screens.button(a, "CARGAR", v -> { if ("APAGADO".equals(state) || "ERROR".equals(state)) load(); else unload("manual"); });
        ctxBtn = (TextView) Screens.button(a, "", v -> { if ("APAGADO".equals(state) || "ERROR".equals(state)) { ctxI = (ctxI + 1) % CTX.length; refresh(); } });
        tokBtn = (TextView) Screens.button(a, "", v -> { tokI = (tokI + 1) % TOK.length; refresh(); });
        histBtn = (TextView) Screens.button(a, "", v -> { Theme.prefs(a).edit().putBoolean("ai_hist", !history()).apply(); refresh(); });
        for (View b : new View[]{loadBtn, ctxBtn, tokBtn, histBtn}) ((TextView) b).setTextSize(14);
        LinearLayout rowA = new LinearLayout(a), rowB = new LinearLayout(a);
        View[][] pairs = {{loadBtn, histBtn}, {ctxBtn, tokBtn}};
        LinearLayout[] rws = {rowA, rowB};
        for (int r = 0; r < 2; r++) for (View b : pairs[r]) {
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1f);
            p.setMargins(Theme.dp(2), 0, Theme.dp(2), 0);
            rws[r].addView(b, p);
        }
        c.addView(rowA, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout.LayoutParams rbp = new LinearLayout.LayoutParams(-1, -2);
        rbp.topMargin = Theme.dp(6);
        c.addView(rowB, rbp);

        android.widget.HorizontalScrollView hs = new android.widget.HorizontalScrollView(a);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout cr = new LinearLayout(a);
        for (int i = 0; i < TPL.length; i++) {
            final int k = i;
            TextView ch = (TextView) Screens.button(a, TPL[i][0], v -> { tmplI = tmplI == k ? -1 : k; styleChips(); });
            ch.setTextSize(14);
            ch.setPadding(Theme.dp(14), 0, Theme.dp(14), 0);
            chips.add(ch);
            LinearLayout.LayoutParams chp = new LinearLayout.LayoutParams(-2, Theme.dp(48));
            chp.rightMargin = Theme.dp(6);
            cr.addView(ch, chp);
        }
        hs.addView(cr);
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(-1, -2);
        hp.topMargin = Theme.dp(10);
        c.addView(hs, hp);

        chat = Theme.tv(a, "", 16, Theme.text, false, false);
        chat.setLineSpacing(0, 1.15f);
        chat.setTextIsSelectable(true);
        chat.setHint("Elige una acción (RESUMIR, MEJORAR, TRADUCIR…), pega o escribe el texto y pulsa ENVIAR.\n\nPrimero CARGAR el modelo. Todo ocurre en este teléfono; las respuestas son generadas por IA y pueden contener errores.");
        chat.setHintTextColor(Theme.dim);
        chat.setMinHeight(Theme.dp(220));
        chat.setPadding(Theme.dp(4), Theme.dp(8), Theme.dp(4), Theme.dp(8));   // sin caja: la jerarquía la dan las cabeceras TÚ / IA
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-1, -2);
        cp.topMargin = Theme.dp(10);
        c.addView(chat, cp);

        input = new EditText(a);
        input.setHint("Escribe tu mensaje (sin conexión)…");
        input.setHintTextColor(Theme.dim);
        input.setTextColor(Theme.text);
        input.setTextSize(16);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        input.setMinLines(2);
        input.setPadding(Theme.dp(14), Theme.dp(10), Theme.dp(14), Theme.dp(10));
        input.setBackground(Theme.box(Theme.surface, Theme.line, 1, 3));
        LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(-1, -2);
        ip.topMargin = Theme.dp(10);
        c.addView(input, ip);

        LinearLayout row2 = new LinearLayout(a);
        row2.setMinimumHeight(Theme.dp(56));
        goBtn = (TextView) Screens.button(a, "ENVIAR", v -> { if ("GENERANDO".equals(state)) cancelGen(); else send(); });
        goBtn.setTextColor(Theme.onAccent);
        goBtn.setBackground(Theme.box(Theme.accent, Theme.accent, 1, 3));
        View nuevo = Screens.button(a, "NUEVA", v -> { if (!"GENERANDO".equals(state)) { msgs.clear(); chat.setText(""); } });
        View borrar = Screens.button(a, "BORRAR", v -> { new File(a.getFilesDir(), "ai_history.txt").delete(); toast("Historial borrado"); });
        row2.addView(goBtn, new LinearLayout.LayoutParams(0, -2, 1.3f));
        LinearLayout.LayoutParams p2 = new LinearLayout.LayoutParams(0, -1, 0.8f);
        p2.leftMargin = Theme.dp(6);
        row2.addView(nuevo, p2);
        LinearLayout.LayoutParams p3 = new LinearLayout.LayoutParams(0, -1, 1.2f);
        p3.leftMargin = Theme.dp(6);
        row2.addView(borrar, p3);
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
        rp.topMargin = Theme.dp(8);
        c.addView(row2, rp);

        // Acciones reales sobre la ultima respuesta de la IA (no sobre el texto del usuario)
        LinearLayout row3 = new LinearLayout(a);
        View toNotes = Screens.button(a, "A NOTAS", v -> {
            String r = lastAnswer();
            if (r == null) { toast("Aún no hay respuesta de la IA"); return; }
            if (Screens.Notes.append(a, "[IA · generado, sin verificar]\n" + r)) toast("Guardado en Notas"); else toast("No se pudo guardar");
        });
        View copy = Screens.button(a, "COPIAR", v -> {
            String r = lastAnswer();
            if (r == null) { toast("Aún no hay respuesta de la IA"); return; }
            ((android.content.ClipboardManager) a.getSystemService(android.content.Context.CLIPBOARD_SERVICE))
                    .setPrimaryClip(android.content.ClipData.newPlainText("Respuesta IA", r));
            toast("Copiado");
        });
        ((TextView) toNotes).setTextSize(14); ((TextView) copy).setTextSize(14);
        LinearLayout.LayoutParams n1 = new LinearLayout.LayoutParams(0, -2, 1f), n2 = new LinearLayout.LayoutParams(0, -2, 1f);
        n1.rightMargin = Theme.dp(3); n2.leftMargin = Theme.dp(3);
        row3.addView(toNotes, n1); row3.addView(copy, n2);
        LinearLayout.LayoutParams r3p = new LinearLayout.LayoutParams(-1, -2);
        r3p.topMargin = Theme.dp(6);
        c.addView(row3, r3p);

        c.addView(Content.note(a, "100 % local: el modelo corre dentro de GUAMP//DECK (llama.cpp, solo CPU, sin root, sin Internet). El historial está desactivado por defecto. Se descarga solo al salir, por inactividad o si la batería supera " + (int) MAX_BAT_C + " °C."));
        sv = (ScrollView) col.getParent();
        // Teclado: al cambiar la altura visible (adjustResize) se lleva el compositor a la vista para no tapar el último mensaje.
        sv.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
            public void onLayoutChange(View v, int l, int t, int r, int b, int ol, int ot, int or, int ob) {
                if (b - t < ob - ot && input != null && input.hasFocus()) sv.post(new Runnable() { public void run() { sv.fullScroll(View.FOCUS_DOWN); } });
            }
        });
        styleChips();
        refresh();
    }

    private void refresh() {
        if (status == null) return;
        File m = model();
        StringBuilder s = new StringBuilder();
        s.append("MODELO   ").append(m == null ? "— (no instalado)" : m.getName().replace(".gguf", "") + " · " + m.length() / 1048576 + " MB").append('\n');
        long rss = "APAGADO".equals(state) ? -1 : rssMb();
        s.append("ESTADO   ").append(state).append(rss >= 0 ? " · RAM " + rss + " MB" : "").append(" · ctx ").append(CTX[ctxI]).append('\n');
        s.append("VELOC.   ").append(info.isEmpty() ? "—" : info).append('\n');
        s.append(String.format(Locale.US, "BATERÍA  %.1f °C (límite %.0f)", batC(), MAX_BAT_C));
        status.setText(s);
        modelBtn.setText(m == null ? "MODELO: —" : "MODELO ▸ " + m.getName().replace(".gguf", "") + (models().length > 1 ? "  ⇄" : ""));
        loadBtn.setText("APAGADO".equals(state) || "ERROR".equals(state) ? "CARGAR" : "DESCARGAR");
        ctxBtn.setText("CTX " + CTX[ctxI]);
        tokBtn.setText("MAX " + TOK[tokI]);
        histBtn.setText("HIST. " + (history() ? "ON" : "OFF"));
        goBtn.setText("GENERANDO".equals(state) ? "DETENER" : "ENVIAR");
        if (m == null && chat.length() == 0)
            chat.setText("No hay modelo instalado.\n\nCopia un archivo .gguf (p. ej. Qwen2.5-0.5B-Instruct Q4_K_M, licencia Apache-2.0) a:\n" + modelsDir()
                    + "\n\nCon USB: adb push modelo.gguf <esa carpeta>.");
    }

    private void styleChips() {
        for (int i = 0; i < chips.size(); i++) {
            boolean on = i == tmplI;
            chips.get(i).setTextColor(on ? Theme.onAccent : Theme.text);
            chips.get(i).setBackground(on ? Theme.box(Theme.accent, Theme.accent, 1, 3) : Theme.box(Theme.surface, Theme.line, 1, 3));
        }
        if (input != null) input.setHint(tmplI < 0 ? "Escribe tu mensaje (sin conexión)…" : "Pega o escribe el texto a procesar con " + TPL[tmplI][0] + "…");
    }

    private CharSequence head(String s, int color) {
        android.text.SpannableString sp = new android.text.SpannableString(s);
        sp.setSpan(new android.text.style.ForegroundColorSpan(color), 0, s.length(), 0);
        sp.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD), 0, s.length(), 0);
        return sp;
    }

    /** Última respuesta del asistente en esta conversación, o null. */
    private String lastAnswer() {
        for (int i = msgs.size() - 1; i >= 0; i--) if ("assistant".equals(msgs.get(i)[0])) return msgs.get(i)[1].trim();
        return null;
    }

    private void toast(String s) { android.widget.Toast.makeText(a, s, android.widget.Toast.LENGTH_SHORT).show(); }
    private void ui(Runnable r) { a.runOnUiThread(r); }
    private void say(String s) { ui(() -> { chat.append(s); sv.post(() -> sv.fullScroll(View.FOCUS_DOWN)); }); }

    // ------------------------------------------------------------------ ciclo de vida del modelo
    private void load() {
        final File m = model();
        if (m == null) { toast("Instala un modelo .gguf primero"); return; }
        if (!libServer().isFile()) { state = "ERROR"; info = "falta libllama_server.so (APK sin motor)"; refresh(); return; }
        ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
        ((ActivityManager) a.getSystemService(Context.ACTIVITY_SERVICE)).getMemoryInfo(mi);
        long need = m.length() + (long) CTX[ctxI] * 64 * 1024 + 300L * 1048576;        // modelo + KV aprox. + holgura
        if (mi.availMem < need) { state = "ERROR"; info = "memoria insuficiente: libre " + mi.availMem / 1048576 + " MB, hacen falta ~" + need / 1048576; refresh(); return; }
        if (batC() >= MAX_BAT_C) { state = "ERROR"; info = "batería a " + batC() + " °C: espera a que baje"; refresh(); return; }
        state = "CARGANDO"; info = ""; refresh();
        h.post(ticker);
        final int ctx = CTX[ctxI];
        new Thread(() -> {
            try {
                ServerSocket ss = new ServerSocket(0, 1, java.net.InetAddress.getByName("127.0.0.1"));
                port = ss.getLocalPort(); ss.close();
                byte[] kb = new byte[16]; new SecureRandom().nextBytes(kb);
                StringBuilder k = new StringBuilder(); for (byte b : kb) k.append(String.format("%02x", b));
                key = k.toString();
                File kf = new File(a.getCacheDir(), "ai.key");
                try (FileOutputStream o = new FileOutputStream(kf)) { o.write(key.getBytes("UTF-8")); }
                kf.setReadable(false, false); kf.setReadable(true, true);
                ProcessBuilder pb = new ProcessBuilder(libServer().getPath(), "-m", m.getPath(), "--host", "127.0.0.1", "--port", String.valueOf(port),
                        "-c", String.valueOf(ctx), "-t", "4", "-C", "0xF0", "--cpu-strict", "1", "--api-key-file", kf.getPath(),
                        "--no-webui", "-np", "1", "--no-warmup");
                pb.directory(a.getCacheDir());
                pb.redirectErrorStream(true);
                long t0 = System.currentTimeMillis();
                proc = pb.start();
                final Process p = proc;
                pidCache = findPid();
                new Thread(() -> { try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()))) { while (r.readLine() != null) { /* se descarta: no se registran prompts */ } } catch (Exception ignored) {} }).start();
                boolean ok = false;
                for (int i = 0; i < 120 && !"APAGADO".equals(state); i++) {                 // 120 x 0,75 s = 90 s maximo
                    Thread.sleep(750);
                    try { p.exitValue(); break; } catch (IllegalThreadStateException alive) { /* sigue */ }
                    if (http("GET", "/health", null) == 200) { ok = true; break; }
                }
                kf.delete();
                if ("APAGADO".equals(state)) { stop(); return; }          // el usuario pulso DESCARGAR durante la carga
                if (ok) { state = "LISTO"; info = "cargado en " + (System.currentTimeMillis() - t0) / 1000.0 + " s"; h.postDelayed(idleStop, IDLE_MS); }
                else if (!"APAGADO".equals(state)) { stop(); state = "ERROR"; info = "el motor no arrancó (¿memoria/ABI?)"; }
            } catch (Exception e) { stop(); state = "ERROR"; info = e.getClass().getSimpleName(); }
            ui(this::refresh);
        }).start();
    }

    private int http(String method, String path, String body) {
        try {
            HttpURLConnection c = (HttpURLConnection) new URL("http://127.0.0.1:" + port + path).openConnection();
            c.setConnectTimeout(1500); c.setReadTimeout(2500); c.setRequestMethod(method);
            c.setRequestProperty("Authorization", "Bearer " + key);
            int rc = c.getResponseCode(); c.disconnect(); return rc;
        } catch (Exception e) { return -1; }
    }

    private void stop() {
        Process p = proc; proc = null;
        if (p != null) { p.destroy(); try { Thread.sleep(300); p.exitValue(); } catch (Exception e) { p.destroyForcibly(); } }
        int pid = findPid();                                   // por si quedó algun huérfano de ESTA app
        if (pid > 0) android.os.Process.killProcess(pid);
        key = null; pidCache = -1;
        new File(a.getCacheDir(), "ai.key").delete();             // la clave nunca sobrevive a un fallo
    }

    private void unload(String why) {
        cancel = true;
        HttpURLConnection c = conn; if (c != null) c.disconnect();
        new Thread(() -> { stop(); state = "APAGADO"; info = "descargado (" + why + ")"; ui(this::refresh); }).start();
        h.removeCallbacks(idleStop);
    }

    private void cancelGen() { cancel = true; HttpURLConnection c = conn; if (c != null) c.disconnect(); }

    // ------------------------------------------------------------------ conversacion
    private void send() {
        final String raw = input.getText().toString().trim();
        if (raw.isEmpty()) return;
        final String text = (tmplI >= 0 ? TPL[tmplI][1] : "") + raw;
        if (text.length() > (int) (CTX[ctxI] * 3 * 0.6) - TOK[tokI] * 3) { toast("Texto demasiado largo para el contexto " + CTX[ctxI] + ": recórtalo o sube CTX (recarga)"); return; }
        if (!"LISTO".equals(state)) { toast("Carga el modelo primero"); return; }
        if (batC() >= MAX_BAT_C) { toast("Batería demasiado caliente: espera"); return; }
        input.setText("");
        msgs.add(new String[]{"user", text});
        trim();
        state = "GENERANDO"; cancel = false; info = ""; h.removeCallbacks(idleStop); refresh();
        chat.append(chat.length() > 0 ? "\n\n" : "");
        chat.append(head("TÚ" + (tmplI >= 0 ? " · " + TPL[tmplI][0] : "") + "  (texto original, literal)", Theme.dim));
        chat.append("\n" + raw + "\n\n");
        chat.append(head("IA · GENERADO — puede contener errores", Theme.accent));
        chat.append("\n");
        final int maxTok = TOK[tokI];
        new Thread(() -> {
            StringBuilder ans = new StringBuilder();
            long t0 = System.currentTimeMillis(), tFirst = 0; int chunks = 0; String finalInfo = null;
            try {
                JSONObject req = new JSONObject();
                JSONArray ms = new JSONArray();
                ms.put(new JSONObject().put("role", "system").put("content", "Responde en español."));
                for (String[] m : msgs) ms.put(new JSONObject().put("role", m[0]).put("content", m[1]));
                req.put("messages", ms).put("stream", true).put("max_tokens", maxTok).put("temperature", 0.5).put("cache_prompt", true);
                HttpURLConnection c = (HttpURLConnection) new URL("http://127.0.0.1:" + port + "/v1/chat/completions").openConnection();
                conn = c;
                c.setRequestMethod("POST"); c.setDoOutput(true); c.setConnectTimeout(3000); c.setReadTimeout(60000);
                c.setRequestProperty("Content-Type", "application/json"); c.setRequestProperty("Authorization", "Bearer " + key);
                try (OutputStream o = c.getOutputStream()) { o.write(req.toString().getBytes("UTF-8")); }
                try (BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream(), "UTF-8"))) {
                    String ln; long lastTemp = 0;
                    while (!cancel && (ln = r.readLine()) != null) {
                        if (!ln.startsWith("data: ")) continue;
                        String d = ln.substring(6);
                        if (d.equals("[DONE]")) break;
                        JSONObject j = new JSONObject(d);
                        JSONArray ch = j.optJSONArray("choices");
                        if (ch != null && ch.length() > 0) {
                            JSONObject dl = ch.getJSONObject(0).optJSONObject("delta");
                            String t = dl == null || dl.isNull("content") ? "" : dl.optString("content", "");   // content puede ser null en el primer/ultimo fragmento
                            if (!t.isEmpty()) { if (tFirst == 0) tFirst = System.currentTimeMillis(); chunks++; ans.append(t); say(t); }
                        }
                        JSONObject tm = j.optJSONObject("timings");
                        if (tm != null) finalInfo = String.format(Locale.US, "gen %.1f t/s · prompt %.1f t/s · %d tok", tm.optDouble("predicted_per_second"), tm.optDouble("prompt_per_second"), tm.optInt("predicted_n"));
                        long now = System.currentTimeMillis();
                        if (now - lastTemp > 2000) {
                            lastTemp = now;
                            if (batC() >= MAX_BAT_C) { cancel = true; say("\n[detenido: límite térmico]"); }
                            if (tFirst > 0 && chunks > 3) { final String live = String.format(Locale.US, "~%.1f t/s (en vivo)", chunks * 1000.0 / (now - tFirst)); ui(() -> { info = live; }); }
                        }
                    }
                }
            } catch (Exception e) { if (!cancel) say("\n[error: " + e.getClass().getSimpleName() + "]"); }
            finally { HttpURLConnection c = conn; conn = null; if (c != null) c.disconnect(); }
            final String ft = finalInfo; final long ttft = tFirst == 0 ? -1 : tFirst - t0; final boolean was = cancel;
            if (ans.length() > 0) msgs.add(new String[]{"assistant", ans.toString()}); else if (!msgs.isEmpty()) msgs.remove(msgs.size() - 1);
            if (history() && ans.length() > 0) saveHist(text, ans.toString());
            ui(() -> {
                info = (ft != null ? ft : (was ? "cancelado" : "—")) + (ttft >= 0 ? " · 1er token " + ttft + " ms" : "");
                if (was) chat.append("\n[cancelado]");
                if (!"APAGADO".equals(state) && proc != null) { state = "LISTO"; h.postDelayed(idleStop, IDLE_MS); }   // si se descargo durante la generacion, NO resucitar el estado
                refresh();
            });
        }).start();
    }

    /** Mantiene el contexto dentro del presupuesto (~3 caracteres por token, 60 % del contexto para el historial). */
    private void trim() {
        int budget = (int) (CTX[ctxI] * 3 * 0.6) - TOK[tokI] * 3;
        int total = 0;
        for (String[] m : msgs) total += m[1].length();
        while (total > budget && msgs.size() > 1) { total -= msgs.get(0)[1].length(); msgs.remove(0); }
    }

    private void saveHist(String q, String r) {
        try (FileOutputStream o = new FileOutputStream(new File(a.getFilesDir(), "ai_history.txt"), true)) {
            o.write(("▸ " + q + "\n" + r + "\n\n").getBytes("UTF-8"));
        } catch (Exception ignored) {}
    }

    @Override void onShow() { h.removeCallbacks(leaveStop); if (pending != null && input != null) { String cur = input.getText().toString(); input.setText(cur.isEmpty() ? pending : cur + "\n\n" + pending); pending = null; } refresh(); if (!"APAGADO".equals(state)) h.post(ticker); }

    private final Runnable leaveStop = new Runnable() { public void run() { if (!"APAGADO".equals(state)) unload("al salir"); } };

    @Override void onHide() { h.postDelayed(leaveStop, LEAVE_MS); h.removeCallbacks(ticker); }
}
