package app.guamp.deck;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.hardware.camera2.CameraManager;
import android.net.Uri;
import android.provider.MediaStore;
import android.provider.Settings;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;

/** Catalogo de modulos y acciones. Cada accion se comprueba contra PackageManager antes de mostrarse como disponible. */
final class Model {
    interface Factory { Screen make(MainActivity a); }

    static final class Action {
        final String title, sub;
        String[] pkgs;          // lanzar una app por paquete (primera instalada)
        Intent intent;          // o un intent generico
        Factory screen;         // o una pantalla propia
        Runnable run;           // o codigo propio
        String hint;            // que falta si no esta disponible

        Action(String title, String sub) { this.title = title; this.sub = sub; }

        boolean available(PackageManager pm) {
            if (pkgs != null) return launchFor(pm) != null;
            if (intent != null) return pm.resolveActivity(intent, 0) != null;
            return true;
        }

        Intent launchFor(PackageManager pm) {
            if (pkgs == null) return null;
            for (String p : pkgs) {
                Intent i = pm.getLaunchIntentForPackage(p);
                if (i != null) return i;
            }
            return null;
        }
    }

    static final class Module {
        final String id, name, tagline;
        final int glyph;
        final List<Action> actions = new ArrayList<>();
        Module(String id, String name, String tagline, int glyph) {
            this.id = id; this.name = name; this.tagline = tagline; this.glyph = glyph;
        }
        Module add(Action a) { actions.add(a); return this; }
    }

    static Action app(String title, String sub, String hint, String... pkgs) {
        Action a = new Action(title, sub);
        a.pkgs = pkgs;
        a.hint = hint;
        return a;
    }

    static Action intent(String title, String sub, Intent i) {
        Action a = new Action(title, sub);
        a.intent = i;
        return a;
    }

    static Action screen(String title, String sub, Factory f) {
        Action a = new Action(title, sub);
        a.screen = f;
        return a;
    }

    static Action run(String title, String sub, Runnable r) {
        Action a = new Action(title, sub);
        a.run = r;
        return a;
    }

    static final int COUNT = 8;

    static List<Module> build(final MainActivity m) {
        List<Module> l = new ArrayList<>();

        l.add(new Module("READ", "Leer", "Libros y cómics", Glyph.READ)
            .add(app("KOReader", "EPUB, PDF, DjVu, CBZ · biblioteca principal", "Instalar KOReader (apks/)",
                "org.koreader.launcher", "org.koreader.launcher.fdroid"))
            .add(app("Archivos", "Abre el gestor de archivos del sistema", "",
                "com.google.android.documentsui", "com.android.documentsui", "com.google.android.apps.nbu.files"))
            .add(run("Tema de lectura", Theme.reading ? "ACTIVO · papel cálido" : "Inactivo · alternar papel cálido / noche", new Runnable() {
                public void run() { Theme.setReading(m, !Theme.reading); m.restyle(); } }))
            .add(intent("Brillo y luz nocturna", "Abre Ajustes ▸ Pantalla", new Intent(Settings.ACTION_DISPLAY_SETTINGS)))
            .add(intent("No molestar", "Silenciar notificaciones durante la lectura", new Intent("android.settings.ZEN_MODE_SETTINGS"))));

        l.add(new Module("PLAY", "Jugar", "Retro y PSP", Glyph.PLAY)
            .add(app("RetroArch", "GB/GBC/GBA/NES/SNES/MD/PS1 con cores fijos", "Instalar RetroArch (apks/)",
                "com.retroarch.aarch64", "com.retroarch", "com.retroarch.ra32"))
            .add(app("PPSSPP", "PSP · 1× resolución como punto de partida", "Instalar PPSSPP (apks/)",
                "org.ppsspp.ppsspp", "org.ppsspp.ppssppgold"))
            .add(app("Flycast", "Dreamcast · experimental, juego por juego", "Instalar Flycast (apks/)", "com.flycast.emulator"))
            .add(intent("Emparejar mando", "Bluetooth del sistema", new Intent(Settings.ACTION_BLUETOOTH_SETTINGS)))
            .add(screen("Prueba de mando", "Botones, gatillos y sticks en vivo", new Factory() {
                public Screen make(MainActivity a) { return new Screens.Gamepad(a); } })));

        l.add(new Module("EXPLORE", "Explorar", "Saber sin conexión", Glyph.EXPLORE)
            .add(app("Kiwix", "Wikipedia y documentación sin conexión (.zim)", "Instalar Kiwix (apks/)",
                "org.kiwix.kiwixmobile", "org.kiwix.kiwixmobile.standalone"))
            .add(intent("Navegador", "Navegador predeterminado del sistema",
                Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_BROWSER)))
            .add(screen("Búsqueda unificada", "Apps y acciones de GUAMP//DECK", new Factory() {
                public Screen make(MainActivity a) { return new Screens.Search(a); } })));

        l.add(new Module("MEDIA", "Media", "Música y vídeo", Glyph.MEDIA)
            .add(intent("Música", "Reproductor de música predeterminado",
                Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MUSIC)))
            .add(app("VLC", "Vídeo local, SMB/UPnP/DLNA desde la red local", "Instalar VLC (apks/)", "org.videolan.vlc"))
            .add(app("Auxio", "Reproductor de música local ligero", "Instalar Auxio (apks/)", "org.oxycblt.auxio")));

        l.add(new Module("MIND", "Inteligencia", "IA local y notas", Glyph.MIND)
            .add(screen("GUAMP Intelligence", "Chat de IA 100 % local (llama.cpp, sin Internet ni root). Las respuestas son texto generado, no hechos verificados.", new Factory() {
                public Screen make(MainActivity a) { return new Intelligence(a); } }))
            .add(screen("Notas", "Notas locales, sin sincronización", new Factory() {
                public Screen make(MainActivity a) { return new Screens.Notes(a); } })));

        l.add(new Module("LAB", "Laboratorio", "Linux y Nodo Base", Glyph.LAB)
            .add(app("Termux", "Terminal Linux, Python, herramientas de desarrollo", "", "com.termux"))
            .add(run("Estado del Nodo Base", "Comprueba sshd en 127.0.0.1:8022", new Runnable() {
                public void run() { probeNode(m); } })));

        l.add(new Module("TOOLS", "Herramientas", "Diagnóstico y sensores", Glyph.TOOLS)
            .add(screen("Prueba de hardware", "Pantalla, táctil, audio, cámaras, GPS, mando, OTG, microSD: PASA/FALLA", new Factory() {
                public Screen make(MainActivity a) { return new HwTest(a); } }))
            .add(screen("Diagnóstico de rendimiento", "CPU, RAM, batería, almacenamiento, fluidez UI", new Factory() {
                public Screen make(MainActivity a) { return new Screens.Diag(a); } }))
            .add(screen("Sensores en vivo", "Luz, acelerómetro, giroscopio, brújula: detectado vs responde", new Factory() {
                public Screen make(MainActivity a) { return new Screens2.LiveSensors(a); } }))
            .add(screen("Inventario de sensores", "Lista completa que reporta Android", new Factory() {
                public Screen make(MainActivity a) { return new Screens.Sensors(a); } }))
            .add(screen("GPS", "Satélites, fijación y permisos", new Factory() {
                public Screen make(MainActivity a) { return new Screens2.Gps(a); } }))
            .add(screen("Almacenamiento", "Volúmenes interno / microSD / OTG y prueba de E/S", new Factory() {
                public Screen make(MainActivity a) { return new Screens2.Storage(a); } }))
            .add(run("Linterna", "Alternar flash", new Runnable() { public void run() { torch(m); } }))
            .add(intent("Cámara", "Abre la cámara del sistema (sin modo documento propio)", new Intent(MediaStore.ACTION_IMAGE_CAPTURE)))
            .add(app("Grabadora", "Fossify Voice Recorder, sin conexión", "Instalar Fossify Voice Recorder (apks/)", "org.fossify.voicerecorder"))
            .add(app("Mapas offline", "Organic Maps / OsmAnd: GPS y mapas descargados", "Instalar Organic Maps (apks/)", "app.organicmaps", "net.osmand.plus"))
            .add(app("LocalSend", "Transferencia de archivos por LAN, sin nube", "Instalar LocalSend (apks/)", "org.localsend.localsend_app"))
            .add(screen("Enfoque", "Temporizador de concentración", new Factory() {
                public Screen make(MainActivity a) { return new Screens2.Timer(a); } })));
        l.add(new Module("SYSTEM", "Sistema", "Ajustes y mantenimiento", Glyph.SYSTEM)
            .add(intent("Wi-Fi", "Abre Ajustes ▸ Wi-Fi", new Intent(Settings.ACTION_WIFI_SETTINGS)))
            .add(intent("Bluetooth", "Abre Ajustes ▸ Bluetooth (mandos, auriculares)", new Intent(Settings.ACTION_BLUETOOTH_SETTINGS)))
            .add(intent("Pantalla", "Abre Ajustes ▸ Pantalla (brillo, luz nocturna, tamaño de letra)", new Intent(Settings.ACTION_DISPLAY_SETTINGS)))
            .add(intent("Sonido", "Abre Ajustes ▸ Sonido y vibración", new Intent(Settings.ACTION_SOUND_SETTINGS)))
            .add(intent("Almacenamiento", "Abre Ajustes ▸ Almacenamiento", new Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS)))
            .add(intent("Batería", "Abre Ajustes ▸ Batería", new Intent(Intent.ACTION_POWER_USAGE_SUMMARY)))
            .add(intent("Aplicaciones", "Abre Ajustes ▸ Apps", new Intent(Settings.ACTION_APPLICATION_SETTINGS)))
            .add(intent("Accesibilidad", "Abre Ajustes ▸ Accesibilidad (TalkBack, fuente, contraste)", new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)))
            .add(intent("Privacidad", "Abre Ajustes ▸ Privacidad", new Intent(Settings.ACTION_PRIVACY_SETTINGS)))
            .add(screen("Perfiles de uso", "Recomendaciones de ajuste por actividad (no cambian nada solas)", new Factory() {
                public Screen make(MainActivity a) { return new Screens2.Profiles(a); } }))
            .add(screen("Mantenimiento", "Recuperar Motorola, restaurar el inicio, llamadas de emergencia", new Factory() {
                public Screen make(MainActivity a) { return new Maintenance(a); } })));
        return l;
    }

    private static boolean torchOn;
    private static boolean torchCb;

    static void torch(MainActivity m) {
        try {
            CameraManager cm = (CameraManager) m.getSystemService(Context.CAMERA_SERVICE);
            if (!torchCb) {   // sincronizar con cambios hechos desde fuera (otra app, ajustes rapidos)
                torchCb = true;
                cm.registerTorchCallback(new CameraManager.TorchCallback() {
                    @Override public void onTorchModeChanged(String id, boolean enabled) { torchOn = enabled; }
                }, null);
            }
            for (String id : cm.getCameraIdList()) {
                if (Boolean.TRUE.equals(cm.getCameraCharacteristics(id)
                        .get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE))) {
                    torchOn = !torchOn;
                    cm.setTorchMode(id, torchOn);
                    Toast.makeText(m, torchOn ? "Linterna encendida" : "Linterna apagada", Toast.LENGTH_SHORT).show();
                    return;
                }
            }
            Toast.makeText(m, "Sin flash disponible", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(m, "Linterna: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    /** Conecta de verdad al puerto del Nodo Base y lee la cabecera SSH. */
    static void probeNode(final MainActivity m) {
        new Thread(new Runnable() {
            public void run() {
                String msg;
                try (Socket s = new Socket()) {
                    s.connect(new InetSocketAddress("127.0.0.1", 8022), 1500);
                    s.setSoTimeout(1500);
                    BufferedReader r = new BufferedReader(new InputStreamReader(s.getInputStream()));
                    msg = "Nodo Base ACTIVO · " + r.readLine();
                } catch (Exception e) {
                    msg = "Nodo Base SIN RESPUESTA en :8022 (" + e.getClass().getSimpleName() + ")";
                }
                final String out = msg;
                m.runOnUiThread(new Runnable() { public void run() { Toast.makeText(m, out, Toast.LENGTH_LONG).show(); } });
            }
        }).start();
    }
}
