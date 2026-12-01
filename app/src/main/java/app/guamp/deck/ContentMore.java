package app.guamp.deck;

import android.content.ContentUris;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Environment;
import android.os.StatFs;
import android.provider.MediaStore;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Secciones EXPLORAR (conocimiento offline, marcadores) y MEDIA (biblioteca multimedia). */
final class ContentMore {
    private ContentMore() {}

    static final String[] KIWIX = {"org.kiwix.kiwixmobile.standalone", "org.kiwix.kiwixmobile"};

    // ------------------------------------------------------------ EXPLORE
    static void explore(final MainActivity a, final LinearLayout col) {
        StatFs sf = new StatFs(Environment.getExternalStorageDirectory().getPath());
        col.addView(Content.heading(a, "CONOCIMIENTO OFFLINE"));
        col.addView(Content.note(a, String.format(Locale.US,
                "Espacio libre: %.1f GB de %.1f GB. Compruébalo antes de descargar colecciones (Wikipedia completa ≈ 100 GB; las «mini» ocupan decenas de MB).",
                sf.getAvailableBytes() / 1e9, sf.getTotalBytes() / 1e9)));
        if (!Library.hasAccess()) {
            col.addView(Content.permCard(a, "Para listar tus archivos .zim (carpeta Kiwix/)."));
        } else {
            final LinearLayout zims = new LinearLayout(a);
            zims.setOrientation(LinearLayout.VERTICAL);
            col.addView(zims);
            new Thread(() -> {
                final List<File> z = new ArrayList<>();
                for (File v : Library.volumes(a)) {
                    File[] fs = new File(v, "Kiwix").listFiles();
                    if (fs != null) for (File f : fs) if (FileProv.ext(f.getName()).equals("zim")) z.add(f);
                }
                a.runOnUiThread(() -> {
                    if (!zims.isAttachedToWindow()) return;
                    if (z.isEmpty()) {
                        zims.addView(Content.note(a, "Sin archivos .zim. Colócalos en Kiwix/ (almacenamiento interno o microSD) y ábrelos desde aquí."));
                        return;
                    }
                    for (final File f : z) {
                        TextView r = Theme.tv(a, f.getName() + "\n" + (f.length() >> 20) + " MB · abrir en Kiwix", 14, Theme.text, false, false);
                        r.setPadding(Theme.dp(14), Theme.dp(10), Theme.dp(14), Theme.dp(10));
                        r.setMinHeight(Theme.dp(56));
                        Theme.card(r);
                        r.setOnClickListener(v -> openZim(a, f));
                        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
                        p.bottomMargin = Theme.dp(6);
                        zims.addView(r, p);
                    }
                });
            }).start();
        }
        col.addView(Content.heading(a, "MARCADORES"));
        final LinearLayout bm = new LinearLayout(a);
        bm.setOrientation(LinearLayout.VERTICAL);
        final EditText url = new EditText(a);
        url.setSingleLine();
        url.setHint("https://…  (o «título | https://…»)");
        url.setHintTextColor(Theme.dim);
        url.setTextColor(Theme.text);
        url.setTextSize(14);
        url.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        url.setPadding(Theme.dp(14), Theme.dp(10), Theme.dp(14), Theme.dp(10));
        url.setBackground(Theme.box(Theme.surface, Theme.line, 1, 3));
        col.addView(url, new LinearLayout.LayoutParams(-1, -2));
        final Runnable[] draw = new Runnable[1];
        draw[0] = () -> {
            bm.removeAllViews();
            List<String> l = Store.list(a, "bookmarks");
            if (l.isEmpty()) bm.addView(Content.note(a, "Sin marcadores. Guarda direcciones (incluida documentación servida en tu red local)."));
            for (final String e : l) {
                final String[] tu = e.contains("\t") ? e.split("\t", 2) : new String[]{e, e};
                LinearLayout row = new LinearLayout(a);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(Theme.dp(14), Theme.dp(8), Theme.dp(4), Theme.dp(8));
                Theme.card(row);
                row.addView(Theme.tv(a, tu[0].equals(tu[1]) ? tu[1] : tu[0] + "\n" + tu[1], 14, Theme.text, false, false),
                        new LinearLayout.LayoutParams(0, -2, 1f));
                TextView del = Theme.tv(a, "✕", 18, Theme.dim, false, false);
                del.setGravity(Gravity.CENTER);
                del.setMinWidth(Theme.dp(48));
                del.setMinHeight(Theme.dp(48));
                del.setContentDescription("Eliminar marcador");
                del.setFocusable(true);
                del.setClickable(true);
                del.setOnClickListener(v -> { Store.toggle(a, "bookmarks", e); draw[0].run(); });
                row.addView(del);
                row.setOnClickListener(v -> {
                    try {
                        a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(tu[1])).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                    } catch (Exception ex) {
                        Toast.makeText(a, "No se pudo abrir", Toast.LENGTH_SHORT).show();
                    }
                });
                LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
                p.topMargin = Theme.dp(6);
                bm.addView(row, p);
            }
        };
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, -2);
        bp.topMargin = Theme.dp(6);
        col.addView(Screens.button(a, "GUARDAR MARCADOR", v -> {
            String raw = url.getText().toString().trim();
            String title = raw, u = raw;
            if (raw.contains("|")) { title = raw.substring(0, raw.indexOf('|')).trim(); u = raw.substring(raw.indexOf('|') + 1).trim(); }
            Uri parsed = Uri.parse(u);
            if (parsed.getScheme() == null || !(parsed.getScheme().equals("http") || parsed.getScheme().equals("https"))) {
                Toast.makeText(a, "Solo direcciones http(s)", Toast.LENGTH_SHORT).show();
                return;
            }
            Store.toggle(a, "bookmarks", title + "\t" + u);
            url.setText("");
            draw[0].run();
        }), bp);
        col.addView(bm);
        draw[0].run();
        col.addView(Content.note(a, "Artículos guardados: se gestionan dentro de Kiwix (sus propios marcadores); GUAMP//DECK no los lee."));
    }

    static void openZim(MainActivity a, File f) {
        // Kiwix solo carga el ZIM por ruta (file://), no por content://; necesita su propio permiso de todos los archivos
        android.os.StrictMode.VmPolicy old = android.os.StrictMode.getVmPolicy();
        android.os.StrictMode.setVmPolicy(new android.os.StrictMode.VmPolicy.Builder().build());
        Intent i = new Intent(Intent.ACTION_VIEW).setDataAndType(Uri.fromFile(f), "application/octet-stream")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        for (String pk : KIWIX) if (a.getPackageManager().getLaunchIntentForPackage(pk) != null) { i.setPackage(pk); break; }
        try {
            a.startActivity(i);
            Store.setLast(a, "EXPLORE", f.getAbsolutePath());
        } catch (Exception e) {
            Toast.makeText(a, "Kiwix no pudo abrir el archivo (" + e.getClass().getSimpleName() + ")", Toast.LENGTH_LONG).show();
        } finally {
            android.os.StrictMode.setVmPolicy(old);   // la relajacion solo dura lo que tarda el intent
        }
    }

    // ------------------------------------------------------------ MEDIA
    static void media(final MainActivity a, final LinearLayout col) {
        boolean perm = Library.hasAccess()
                || a.checkSelfPermission(android.Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED;
        if (!perm) {
            col.addView(Content.heading(a, "BIBLIOTECA"));
            col.addView(Content.note(a, "Para listar tu música y vídeo, GUAMP//DECK necesita permiso de lectura de medios."));
            col.addView(Screens.button(a, "CONCEDER PERMISO",
                    v -> a.requestPermissions(new String[]{android.Manifest.permission.READ_EXTERNAL_STORAGE}, 5)));
            return;
        }
        final LinearLayout host = new LinearLayout(a);
        host.setOrientation(LinearLayout.VERTICAL);
        col.addView(host);
        host.addView(Content.note(a, "Leyendo biblioteca multimedia…"));
        new Thread(() -> {
            final List<String[]> au = query(a, MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, true);
            final List<String[]> vi = query(a, MediaStore.Video.Media.EXTERNAL_CONTENT_URI, false);
            a.runOnUiThread(() -> {
                if (!host.isAttachedToWindow()) return;
                host.removeAllViews();
                host.addView(Content.heading(a, "MÚSICA · " + au.size()));
                if (au.isEmpty()) host.addView(Content.note(a, "Sin música indexada por Android. Copia archivos a Music/."));
                for (String[] m : au) host.addView(mediaRow(a, m, true));
                host.addView(Content.heading(a, "VÍDEO · " + vi.size()));
                if (vi.isEmpty()) host.addView(Content.note(a, "Sin vídeo indexado por Android. Copia archivos a Movies/."));
                for (String[] m : vi) host.addView(mediaRow(a, m, false));
            });
        }).start();
    }

    /** {titulo, detalle, uri, mime} */
    private static List<String[]> query(MainActivity a, Uri base, boolean audio) {
        List<String[]> l = new ArrayList<>();
        String extra = audio ? MediaStore.Audio.AudioColumns.ARTIST : MediaStore.MediaColumns.RESOLUTION;
        try (Cursor c = a.getContentResolver().query(base,
                new String[]{MediaStore.MediaColumns._ID, MediaStore.MediaColumns.TITLE, MediaStore.MediaColumns.DURATION,
                        MediaStore.MediaColumns.MIME_TYPE, extra},
                null, null, MediaStore.MediaColumns.DATE_MODIFIED + " DESC")) {
            while (c != null && c.moveToNext() && l.size() < 40) {
                long dur = c.getLong(2) / 1000;
                String x = c.getString(4);
                String det = (x == null || x.equals("<unknown>") ? "" : x + " · ") + String.format(Locale.US, "%d:%02d", dur / 60, dur % 60);
                l.add(new String[]{c.getString(1), det, ContentUris.withAppendedId(base, c.getLong(0)).toString(), c.getString(3)});
            }
        } catch (Exception ignored) {}
        return l;
    }

    private static View mediaRow(final MainActivity a, final String[] m, final boolean audio) {
        TextView t = Theme.tv(a, m[0] + "\n" + m[1], 14, Theme.text, false, false);
        t.setPadding(Theme.dp(14), Theme.dp(8), Theme.dp(14), Theme.dp(8));
        t.setMinHeight(Theme.dp(56));
        t.setContentDescription(m[0] + ", " + m[1]);
        Theme.card(t);
        t.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse(m[2]), m[3])
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
            String[] prefer = audio ? new String[]{"org.oxycblt.auxio", "org.videolan.vlc"} : new String[]{"org.videolan.vlc"};
            for (String pk : prefer) if (a.getPackageManager().getLaunchIntentForPackage(pk) != null) { i.setPackage(pk); break; }
            try {
                a.startActivity(i);
                Store.setLast(a, "MEDIA", m[2]);
                Store.push(a, "recent_media", m[2], 8);
            } catch (Exception e) {
                Toast.makeText(a, "No hay reproductor para este archivo", Toast.LENGTH_LONG).show();
            }
        });
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.bottomMargin = Theme.dp(6);
        t.setLayoutParams(p);
        return t;
    }
}
