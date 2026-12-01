package app.guamp.deck;

import android.app.Dialog;
import android.bluetooth.BluetoothAdapter;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.hardware.input.InputManager;
import android.hardware.usb.UsbManager;
import android.media.AudioAttributes;
import android.media.AudioDeviceInfo;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioRecord;
import android.media.AudioTrack;
import android.media.MediaRecorder;
import android.os.BatteryManager;
import android.os.storage.StorageManager;
import android.os.storage.StorageVolume;
import android.view.InputDevice;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * GUAMP HARDWARE TEST: lista de comprobaciones fisicas. Cada una guarda PASA / FALLA / PENDIENTE y una nota (con fecha) en las preferencias.
 * Principio: la app NUNCA marca PASA por su cuenta cuando la prueba requiere al usuario (oir, ver, tocar, mover, enchufar); solo
 * rellena la nota con lo que SI puede medir (p. ej. dedos simultaneos, pico del microfono, dispositivos USB detectados).
 */
final class HwTest extends Screens.Page {
    private static final String[][] TESTS = {
            {"display", "Pantalla y color", "Recorre rojo, verde, azul, blanco y negro a pantalla completa. Busca píxeles muertos, manchas, quemado."},
            {"touch", "Multitáctil", "Toca con varios dedos a la vez; se cuenta el máximo simultáneo y se dibuja cada punto."},
            {"speaker", "Altavoz", "Reproduce un tono de 1 kHz durante 2 s. Marca PASA si lo oyes claro y sin distorsión."},
            {"jack", "Jack / auriculares", "Conecta auriculares con cable: se detecta el tipo; luego prueba el tono (pulsa PROBAR)."},
            {"mic", "Micrófono", "Habla o golpea suave el teléfono durante 3 s; se mide el pico de la señal."},
            {"camera", "Cámaras", "Lista las cámaras y abre la cámara del sistema; comprueba enfoque, flash y cámara frontal."},
            {"gps", "GPS", "Abre la pantalla GPS: necesita cielo abierto y 1–3 minutos para una fijación."},
            {"sensors", "Sensores", "Abre Sensores en vivo: mueve, gira y tapa el sensor de luz/proximidad y mira que los valores cambien."},
            {"bt", "Bluetooth", "Estado del adaptador y dispositivos emparejados."},
            {"pad", "Mando", "Conecta un mando (Bluetooth o USB): se detecta; luego prueba botones y sticks en la pantalla Mando."},
            {"otg", "OTG / USB host", "Conecta un dispositivo USB con adaptador OTG: se lista lo detectado."},
            {"sd", "MicroSD", "Inserta una microSD: se listan los volúmenes de almacenamiento y su estado."},
            {"battery", "Batería", "Lee nivel, temperatura, tensión y estado. La autonomía real requiere una prueba larga y queda PENDIENTE."},
    };

    HwTest(MainActivity a) { super(a, "Prueba de hardware"); }

    private static String get(Context c, String id) { return Theme.prefs(c).getString("hw_" + id, "PENDIENTE||"); }
    private void set(String id, String st, String note) {
        String stamp = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(new Date());
        Theme.prefs(a).edit().putString("hw_" + id, st + "|" + note.replace('|', '/').replace('\n', ' ') + "|" + stamp).apply();
        rebuild();
    }

    private LinearLayout host;
    private TextView summary;

    @Override void fill(LinearLayout c) {
        summary = Theme.tv(a, "", 13, Theme.dim, false, true);
        summary.setPadding(Theme.dp(2), 0, 0, Theme.dp(10));
        c.addView(summary);
        c.addView(Content.note(a, "Aquí tú decides. GUAMP//DECK solo marca PASA cuando la medida es objetiva y suficiente; lo que dependa de oír, ver o mover algo queda PENDIENTE hasta que lo confirmes. Los resultados se conservan en el teléfono."));
        host = new LinearLayout(a);
        host.setOrientation(LinearLayout.VERTICAL);
        c.addView(host);
        rebuild();
    }

    @Override void onShow() { if (host != null) rebuild(); }

    private void rebuild() {
        if (host == null) return;
        host.removeAllViews();
        int p = 0, f = 0, n = 0;
        for (final String[] t : TESTS) {
            String[] r = get(a, t[0]).split("\\|", -1);
            String st = r[0];
            if (st.equals("PASA")) p++; else if (st.equals("FALLA")) f++; else n++;
            LinearLayout card = new LinearLayout(a);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(Theme.dp(14), Theme.dp(10), Theme.dp(14), Theme.dp(10));
            Theme.card(card);
            LinearLayout head = new LinearLayout(a);
            TextView name = Theme.tv(a, t[1], 17, Theme.text, true, false);
            TextView chip = Theme.tv(a, st, 12, st.equals("PASA") ? Theme.accent : st.equals("FALLA") ? 0xFFFF6B6B : Theme.dim, true, true);
            chip.setGravity(android.view.Gravity.END);
            head.addView(name, new LinearLayout.LayoutParams(0, -2, 1f));
            head.addView(chip, new LinearLayout.LayoutParams(-2, -2));
            card.addView(head);
            TextView d = Theme.tv(a, t[2], 13, Theme.dim, false, false);
            d.setPadding(0, Theme.dp(3), 0, 0);
            card.addView(d);
            if (r.length > 1 && !r[1].isEmpty()) {
                TextView note = Theme.tv(a, r[1] + (r.length > 2 && !r[2].isEmpty() ? "  · " + r[2] : ""), 12, Theme.text, false, true);
                note.setPadding(0, Theme.dp(6), 0, 0);
                card.addView(note);
            }
            LinearLayout btns = new LinearLayout(a);
            btns.addView(small("PROBAR", v -> run(t[0])), lp());
            btns.addView(small("PASA", v -> set(t[0], "PASA", noteOf(t[0]))), lp());
            btns.addView(small("FALLA", v -> set(t[0], "FALLA", noteOf(t[0]))), lp());
            LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, -2);
            bp.topMargin = Theme.dp(8);
            card.addView(btns, bp);
            card.setContentDescription(t[1] + ", " + st);
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-1, -2);
            cp.bottomMargin = Theme.dp(8);
            host.addView(card, cp);
        }
        summary.setText(String.format(Locale.US, "%d PASA · %d FALLA · %d PENDIENTE  (de %d)", p, f, n, TESTS.length));
    }

    private View small(String s, View.OnClickListener l) {
        TextView t = (TextView) Screens.button(a, s, l);
        t.setTextSize(12);
        t.setPadding(0, 0, 0, 0);
        t.setMinHeight(Theme.dp(52));
        return t;
    }
    private LinearLayout.LayoutParams lp() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1f);
        p.setMargins(Theme.dp(2), 0, Theme.dp(2), 0);
        return p;
    }

    /** Nota por defecto al marcar a mano: conserva lo ultimo medido automaticamente. */
    private String noteOf(String id) { String[] r = get(a, id).split("\\|", -1); return r.length > 1 ? r[1] : ""; }
    /** Medida automatica: guarda la nota y devuelve la prueba a PENDIENTE (un PASA antiguo no debe contradecir la nota nueva). */
    private void auto(String id, String note) {
        Theme.prefs(a).edit().putString("hw_" + id, "PENDIENTE|" + note.replace('|', '/').replace('\n', ' ') + "|" + new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(new Date())).apply();
        rebuild();
    }

    // ------------------------------------------------------------------ acciones
    private void run(String id) {
        try {
            switch (id) {
                case "display": display(); break;
                case "touch": touch(); break;
                case "speaker": tone(); break;
                case "jack": jack(); break;
                case "mic": mic(); break;
                case "camera": camera(); break;
                case "gps": a.push(new Screens2.Gps(a)); break;
                case "sensors": a.push(new Screens2.LiveSensors(a)); break;
                case "bt": bt(); break;
                case "pad": pad(); break;
                case "otg": otg(); break;
                case "sd": sd(); break;
                case "battery": battery(); break;
                default: break;
            }
        } catch (Exception e) { auto(id, "no se pudo ejecutar: " + e.getClass().getSimpleName()); }
    }

    private Dialog full() {
        Dialog dlg = new Dialog(a, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);
        return dlg;
    }

    private void display() {
        final int[] cols = {0xFFFF0000, 0xFF00FF00, 0xFF0000FF, 0xFFFFFFFF, 0xFF000000};
        final Dialog d = full();
        final View v = new View(a);
        final int[] i = {0};
        v.setBackgroundColor(cols[0]);
        v.setOnClickListener(x -> { if (++i[0] >= cols.length) d.dismiss(); else v.setBackgroundColor(cols[i[0]]); });
        d.setContentView(v);
        d.setOnDismissListener(x -> auto("display", "5 colores recorridos; confirma a mano"));
        d.show();
    }

    private void touch() {
        final Dialog d = full();
        final int[] max = {0};
        final float[][] pts = new float[10][2];
        final boolean[] on = new boolean[10];
        final Paint pt = new Paint(Paint.ANTI_ALIAS_FLAG);
        pt.setColor(Theme.accent);
        View v = new View(a) {
            @Override protected void onDraw(Canvas cv) {
                cv.drawColor(0xFF000000);
                pt.setTextSize(Theme.dp(18));
                cv.drawText("Dedos ahora/máx: " + count(on) + " / " + max[0] + "   (toca con el botón Atrás para salir)", Theme.dp(12), Theme.dp(40), pt);
                for (int k = 0; k < 10; k++) if (on[k]) cv.drawCircle(pts[k][0], pts[k][1], Theme.dp(34), pt);
            }
            @Override public boolean onTouchEvent(MotionEvent e) {
                for (int k = 0; k < 10; k++) on[k] = false;
                if (e.getActionMasked() != MotionEvent.ACTION_UP && e.getActionMasked() != MotionEvent.ACTION_CANCEL)
                    for (int k = 0; k < e.getPointerCount() && k < 10; k++) { int id = Math.min(e.getPointerId(k), 9); on[id] = true; pts[id][0] = e.getX(k); pts[id][1] = e.getY(k); }
                max[0] = Math.max(max[0], count(on));
                invalidate();
                return true;
            }
        };
        d.setContentView(v);
        d.setOnDismissListener(x -> { if (max[0] > 0) auto("touch", "máx. " + max[0] + " dedos simultáneos"); });
        d.show();
    }

    private static int count(boolean[] b) { int n = 0; for (boolean x : b) if (x) n++; return n; }

    private void tone() {
        new Thread(() -> {
            int sr = 22050, n = sr * 2;
            short[] s = new short[n];
            for (int i = 0; i < n; i++) s[i] = (short) (9000 * Math.sin(2 * Math.PI * 1000 * i / sr));
            AudioTrack t = new AudioTrack(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build(),
                    new AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(sr).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build(),
                    n * 2, AudioTrack.MODE_STATIC, AudioManager.AUDIO_SESSION_ID_GENERATE);
            t.write(s, 0, n);
            t.play();
            try { Thread.sleep(2200); } catch (InterruptedException ignored) {}
            t.release();
            a.runOnUiThread(() -> auto("speaker", "tono 1 kHz reproducido (2 s); confirma a mano"));
        }).start();
    }

    private void jack() {
        AudioManager am = (AudioManager) a.getSystemService(Context.AUDIO_SERVICE);
        StringBuilder s = new StringBuilder();
        for (AudioDeviceInfo d : am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)) {
            int ty = d.getType();
            if (ty == AudioDeviceInfo.TYPE_WIRED_HEADPHONES || ty == AudioDeviceInfo.TYPE_WIRED_HEADSET || ty == AudioDeviceInfo.TYPE_USB_HEADSET)
                s.append(ty == AudioDeviceInfo.TYPE_WIRED_HEADSET ? "auricular con micro" : ty == AudioDeviceInfo.TYPE_USB_HEADSET ? "USB" : "auriculares").append(' ');
        }
        auto("jack", s.length() == 0 ? "no hay auriculares con cable conectados" : "detectado: " + s.toString().trim());
        if (s.length() > 0) tone();
    }

    private void mic() {
        if (a.checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            a.requestPermissions(new String[]{android.Manifest.permission.RECORD_AUDIO}, 9);
            auto("mic", "concede el permiso de micrófono y pulsa PROBAR otra vez");
            return;
        }
        auto("mic", "grabando 3 s… habla o golpea suave");
        new Thread(() -> {
            int sr = 16000, peak = 0; String err = null;
            AudioRecord r = null;
            try {
                int buf = AudioRecord.getMinBufferSize(sr, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT);
                if (buf <= 0) throw new IllegalStateException("buffer");
                r = new AudioRecord(MediaRecorder.AudioSource.MIC, sr, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, Math.max(buf, sr));
                if (r.getState() != AudioRecord.STATE_INITIALIZED) throw new IllegalStateException("micrófono ocupado o no inicializado");
                r.startRecording();
                short[] b = new short[sr / 4];
                long end = System.currentTimeMillis() + 3000;
                while (System.currentTimeMillis() < end) { int k = r.read(b, 0, b.length); for (int i = 0; i < k; i++) peak = Math.max(peak, Math.abs(b[i])); }
            } catch (Throwable e) { err = e.getClass().getSimpleName() + (e.getMessage() == null ? "" : ": " + e.getMessage()); }
            finally { if (r != null) { try { r.stop(); } catch (Exception ignored) {} r.release(); } }
            final int pk = peak; final String er = err;
            // NUNCA se marca PASA solo: el ruido ambiente o un golpe no prueban un micrófono sano. Se anota la medida y decide el usuario.
            a.runOnUiThread(() -> auto("mic", er != null ? "error: " + er : "pico " + pk + "/32767 → " + (pk > 1500 ? "señal clara" : "casi silencio") + "; confirma a mano"));
        }).start();
    }

    private void camera() throws Exception {
        CameraManager cm = (CameraManager) a.getSystemService(Context.CAMERA_SERVICE);
        StringBuilder s = new StringBuilder();
        for (String id : cm.getCameraIdList()) {
            CameraCharacteristics cc = cm.getCameraCharacteristics(id);
            Integer f = cc.get(CameraCharacteristics.LENS_FACING);
            Boolean fl = cc.get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
            s.append("#").append(id).append(f != null && f == CameraCharacteristics.LENS_FACING_FRONT ? " frontal" : " trasera").append(Boolean.TRUE.equals(fl) ? "+flash" : "").append("  ");
        }
        auto("camera", s.length() == 0 ? "ninguna cámara expuesta" : s.toString().trim());
        try { a.startActivity(new Intent("android.media.action.STILL_IMAGE_CAMERA").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); }
        catch (Exception e) { android.widget.Toast.makeText(a, "No hay app de cámara", android.widget.Toast.LENGTH_SHORT).show(); }
    }

    @SuppressWarnings("deprecation")
    private void bt() {
        BluetoothAdapter ad = BluetoothAdapter.getDefaultAdapter();
        if (ad == null) { auto("bt", "sin adaptador Bluetooth"); return; }
        int n = 0;
        try { n = ad.getBondedDevices().size(); } catch (SecurityException ignored) { n = -1; }
        auto("bt", "adaptador " + (ad.isEnabled() ? "encendido" : "apagado") + " · emparejados: " + (n < 0 ? "n/d (permiso)" : n));
    }

    private void pad() {
        int n = 0;
        StringBuilder s = new StringBuilder();
        for (int id : InputDevice.getDeviceIds()) {
            InputDevice d = InputDevice.getDevice(id);
            if (d != null && ((d.getSources() & InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD || (d.getSources() & InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK)) { n++; s.append(d.getName()).append("; "); }
        }
        auto("pad", n == 0 ? "ningún mando detectado" : n + " detectado(s): " + s);
        a.push(new Screens.Gamepad(a));
    }

    private void otg() {
        UsbManager um = (UsbManager) a.getSystemService(Context.USB_SERVICE);
        boolean host = a.getPackageManager().hasSystemFeature("android.hardware.usb.host");
        auto("otg", "USB host " + (host ? "soportado" : "NO soportado") + " · dispositivos detectados: " + um.getDeviceList().size());
    }

    private void sd() {
        StorageManager sm = (StorageManager) a.getSystemService(Context.STORAGE_SERVICE);
        StringBuilder s = new StringBuilder();
        for (StorageVolume v : sm.getStorageVolumes()) s.append(v.isRemovable() ? "extraíble" : "interno").append(" ").append(v.getState()).append("; ");
        auto("sd", s.toString().trim());
    }

    private void battery() {
        Intent b = a.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (b == null) { auto("battery", "sin lectura"); return; }
        int lvl = b.getIntExtra(BatteryManager.EXTRA_LEVEL, -1), sc = b.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
        auto("battery", String.format(Locale.US, "%d%% · %.1f °C · %.2f V · estado %d · cargador %d (autonomía real: PENDIENTE)",
                lvl * 100 / Math.max(sc, 1), b.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10f, b.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) / 1000f,
                b.getIntExtra(BatteryManager.EXTRA_STATUS, 0), b.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)));
    }
}
