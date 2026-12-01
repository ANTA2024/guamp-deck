package app.guamp.deck;

import android.app.AlertDialog;
import android.content.Context;

import java.io.File;
import java.io.FileOutputStream;

/**
 * Perfil por juego (solo RetroArch). GUAMP no puede escribir en Android/data/com.retroarch (almacenamiento con ambito, Android 11), asi que
 * genera una configuracion MINIMA propia en su carpeta (/sdcard/GUAMP/profiles/<id>.cfg) y se la pasa a RetroArch por CONFIGFILE; el resto usa los
 * valores por defecto de RetroArch. Sin perfil, se sigue usando la configuracion normal de RetroArch. Nada se escribe fuera de GUAMP.
 * "Recuperar partida" = guardado/carga automatica de estado (savestate_auto_save/load): es lo unico que distingue reabrir de reanudar.
 */
final class GameProfile {
    static final String[] KEYS = {"autostate", "fps", "smooth", "intscale", "lowlat"};
    static final String[] LABELS = {"Recuperar partida automáticamente (guarda/carga estado)", "Mostrar FPS en pantalla", "Filtro bilineal (suaviza píxeles)", "Escala entera (píxeles nítidos)", "Audio de baja latencia (más exigente)"};

    private static String key(String path) { return "gp|" + path; }

    static boolean[] get(Context c, String path) {
        String s = Theme.prefs(c).getString(key(path), "");
        boolean[] b = new boolean[KEYS.length];
        for (int i = 0; i < KEYS.length; i++) b[i] = ("," + s + ",").contains("," + KEYS[i] + ",");
        return b;
    }

    static boolean any(Context c, String path) { for (boolean x : get(c, path)) if (x) return true; return false; }

    static String summary(Context c, String path) {
        boolean[] b = get(c, path);
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < b.length; i++) if (b[i]) s.append(KEYS[i]).append(' ');
        return s.toString().trim();
    }

    /** Identificador estable de 16 hex (SHA-1 truncado de la ruta): sin colisiones practicas y sin caracteres de ruta. */
    private static String id(String path) {
        try {
            byte[] d = java.security.MessageDigest.getInstance("SHA-1").digest(path.getBytes("UTF-8"));
            StringBuilder s = new StringBuilder();
            for (int i = 0; i < 8; i++) s.append(String.format("%02x", d[i]));
            return s.toString();
        } catch (Exception e) { return Integer.toHexString(path.hashCode()); }
    }

    /** Ruta de la configuracion de perfil (se crea/actualiza), o null si el juego no tiene perfil. */
    static String cfgFor(Context c, String path) {
        if (!any(c, path)) return null;
        boolean[] b = get(c, path);
        // Android 11 impide que RetroArch lea Android/data/<otra app>: el perfil va en almacenamiento compartido (GUAMP tiene acceso a todos los archivos)
        if (!android.os.Environment.isExternalStorageManager()) return null;
        File dir = new File(android.os.Environment.getExternalStorageDirectory(), "GUAMP/profiles");
        dir.mkdirs();
        File f = new File(dir, id(path) + ".cfg");
        StringBuilder s = new StringBuilder();
        s.append("# generado por GUAMP//DECK\n");   // sin el nombre del juego: evita inyectar lineas de configuracion desde un nombre de archivo
        s.append("config_save_on_exit = \"false\"\n");
        s.append("savestate_auto_save = \"").append(b[0]).append("\"\nsavestate_auto_load = \"").append(b[0]).append("\"\n");
        s.append("fps_show = \"").append(b[1]).append("\"\n");
        s.append("video_smooth = \"").append(b[2]).append("\"\n");
        s.append("video_scale_integer = \"").append(b[3]).append("\"\n");
        s.append("audio_latency = \"").append(b[4] ? 32 : 64).append("\"\n");
        try (FileOutputStream o = new FileOutputStream(f)) { o.write(s.toString().getBytes("UTF-8")); } catch (Exception e) { return null; }
        return f.getAbsolutePath();
    }

    static void edit(final MainActivity a, final Library.Item it, final Runnable done) {
        if (it.sys.equals("PSP")) {
            new AlertDialog.Builder(a, android.R.style.Theme_DeviceDefault_Dialog_Alert).setTitle("Perfil de " + it.title)
                    .setMessage("PPSSPP guarda su configuración en su propio almacenamiento privado: GUAMP//DECK no puede escribirla sin privilegios. Ajusta resolución y gráficos dentro de PPSSPP (Ajustes → Gráficos).")
                    .setPositiveButton("OK", null).show();
            return;
        }
        final boolean[] b = get(a, it.path);
        new AlertDialog.Builder(a, android.R.style.Theme_DeviceDefault_Dialog_Alert).setTitle("Perfil de " + it.title)
                .setMultiChoiceItems(LABELS, b, (d, i, on) -> b[i] = on)
                .setPositiveButton("GUARDAR", (d, w) -> {
                    StringBuilder s = new StringBuilder();
                    for (int i = 0; i < b.length; i++) if (b[i]) s.append(s.length() > 0 ? "," : "").append(KEYS[i]);
                    Theme.prefs(a).edit().putString(key(it.path), s.toString()).apply();
                    if (done != null) done.run();
                })
                .setNegativeButton("CANCELAR", null).show();
    }
}
