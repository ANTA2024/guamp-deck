package app.guamp.deck;

import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.LruCache;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Secciones de contenido de los modulos: biblioteca de lectura y Retro Station. */
final class Content {
    private Content() {}

    static final String[] KOREADER = {"org.koreader.launcher.fdroid", "org.koreader.launcher"};
    private static final LruCache<String, Bitmap> covers = new LruCache<>(48);

    // ------------------------------------------------------------ piezas comunes
    static TextView heading(MainActivity a, String s) {
        TextView t = Theme.tv(a, s, 12, Theme.accent, true, true);
        t.setLetterSpacing(0.14f);
        t.setPadding(0, Theme.dp(16), 0, Theme.dp(8));
        return t;
    }

    static View note(MainActivity a, String s) {
        TextView t = Theme.tv(a, s, 13, Theme.dim, false, false);
        t.setLineSpacing(0, 1.2f);
        t.setPadding(Theme.dp(2), Theme.dp(4), Theme.dp(2), Theme.dp(8));
        return t;
    }

    static View permCard(final MainActivity a, String what) {
        LinearLayout c = new LinearLayout(a);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(Theme.dp(14), Theme.dp(12), Theme.dp(14), Theme.dp(12));
        Theme.card(c);
        c.addView(Theme.tv(a, "Acceso a archivos necesario", 16, Theme.text, true, false));
        TextView d = Theme.tv(a, what + " Android pide un permiso explícito de «acceso a todos los archivos». Solo se lee Books/ y Games/.", 13, Theme.dim, false, false);
        d.setPadding(0, Theme.dp(4), 0, Theme.dp(8));
        c.addView(d);
        c.addView(Screens.button(a, "CONCEDER ACCESO", v -> {
            try {
                a.startActivity(new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:" + a.getPackageName())));
            } catch (ActivityNotFoundException e) {
                a.startActivity(new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION));
            }
        }));
        return c;
    }

    private static View star(final MainActivity a, final String key, final String path, final Runnable refresh) {
        boolean on = Store.has(a, key, path);
        TextView s = Theme.tv(a, on ? "★" : "☆", 22, on ? Theme.accent : Theme.dim, false, false);
        s.setGravity(Gravity.CENTER);
        s.setMinWidth(Theme.dp(48));
        s.setMinHeight(Theme.dp(48));
        s.setContentDescription(on ? "Quitar de favoritos" : "Añadir a favoritos");
        s.setFocusable(true);
        s.setClickable(true);
        s.setOnClickListener(v -> { Store.toggle(a, key, path); refresh.run(); });
        return s;
    }

    private static Bitmap cover(String path) {
        Bitmap b = covers.get(path);
        if (b == null) {
            BitmapFactory.Options o = new BitmapFactory.Options();
            b = BitmapFactory.decodeFile(path, o);
            if (b != null) covers.put(path, b);
        }
        return b;
    }

    // ------------------------------------------------------------ READ
    static void read(final MainActivity a, final LinearLayout col) {
        if (!Library.hasAccess()) { col.addView(permCard(a, "La biblioteca lee EPUB, PDF y CBZ desde Books/ del almacenamiento interno y la microSD.")); return; }
        final EditText q = new EditText(a);
        q.setSingleLine();
        q.setHint("buscar título o autor");
        q.setHintTextColor(Theme.dim);
        q.setTextColor(Theme.text);
        q.setTextSize(16);
        q.setPadding(Theme.dp(14), Theme.dp(10), Theme.dp(14), Theme.dp(10));
        q.setBackground(Theme.box(Theme.surface, Theme.line, 1, 3));
        q.setContentDescription("Buscar en la biblioteca");
        col.addView(q, new LinearLayout.LayoutParams(-1, -2));
        final LinearLayout host = new LinearLayout(a);
        host.setOrientation(LinearLayout.VERTICAL);
        col.addView(host);
        host.addView(note(a, "Indexando biblioteca…"));
        final List<Library.Item>[] box = new List[1];
        final Runnable render = new Runnable() {
            public void run() { if (box[0] != null) renderBooks(a, host, box[0], q.getText().toString().trim().toLowerCase(Locale.ROOT), this); }
        };
        q.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int x, int y, int z) {}
            public void onTextChanged(CharSequence s, int x, int y, int z) {}
            public void afterTextChanged(Editable e) { render.run(); }
        });
        new Thread(() -> {
            final List<Library.Item> l = Library.books(a);
            a.runOnUiThread(() -> { if (host.isAttachedToWindow()) { box[0] = l; render.run(); } });
        }).start();
    }

    private static void renderBooks(final MainActivity a, LinearLayout host, List<Library.Item> all, String q, Runnable again) {
        host.removeAllViews();
        host.addView(Screens.button(a, "IMPORTAR ARCHIVOS", v -> a.pickImport()));
        if (all.isEmpty()) {
            host.addView(note(a, "Biblioteca vacía. Copia EPUB, PDF o CBZ a Books/ (almacenamiento interno o microSD) o usa IMPORTAR."));
            return;
        }
        List<Library.Item> shown = new ArrayList<>();
        for (Library.Item it : all)
            if (q.isEmpty() || (it.title + " " + it.author).toLowerCase(Locale.ROOT).contains(q)) shown.add(it);
        if (shown.isEmpty()) { host.addView(note(a, "Sin resultados para «" + q + "»")); return; }
        if (q.isEmpty()) {
            List<String> rec = Store.list(a, "recent_read");
            boolean head = false;
            for (String p : rec) for (Library.Item it : all) if (it.path.equals(p)) {
                if (!head) { host.addView(heading(a, "CONTINUAR")); head = true; }
                host.addView(bookRow(a, it, again));
            }
            List<Library.Item> fav = new ArrayList<>();
            for (Library.Item it : all) if (Store.has(a, "fav_read", it.path)) fav.add(it);
            if (!fav.isEmpty()) { host.addView(heading(a, "FAVORITOS · " + fav.size())); for (Library.Item it : fav) host.addView(bookRow(a, it, again)); }
        }
        host.addView(heading(a, (q.isEmpty() ? "BIBLIOTECA · " : "RESULTADOS · ") + shown.size()));
        for (Library.Item it : shown) host.addView(bookRow(a, it, again));
    }

    private static View bookRow(final MainActivity a, final Library.Item it, final Runnable refresh) {
        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Theme.dp(10), Theme.dp(8), Theme.dp(4), Theme.dp(8));
        Theme.card(row);
        Bitmap b = it.coverPath == null ? null : cover(it.coverPath);
        View cv;
        if (b != null) {
            ImageView iv = new ImageView(a);
            iv.setImageBitmap(b);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            iv.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            cv = iv;
        } else {
            TextView ph = Theme.tv(a, it.kind, 12, Theme.dim, true, true);
            ph.setGravity(Gravity.CENTER);
            ph.setBackground(Theme.box(Theme.surface2, Theme.line, 1, 2));
            cv = ph;
        }
        row.addView(cv, new LinearLayout.LayoutParams(Theme.dp(50), Theme.dp(72)));
        LinearLayout t = new LinearLayout(a);
        t.setOrientation(LinearLayout.VERTICAL);
        t.setPadding(Theme.dp(12), 0, Theme.dp(6), 0);
        TextView title = Theme.tv(a, it.title, 15, Theme.text, true, false);
        title.setMaxLines(2);
        title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        t.addView(title);
        String sub = (it.author.isEmpty() ? "" : it.author + " · ") + it.kind + " · " + (it.size >> 10) + " KB" + (it.bad ? " · ILEGIBLE" : "");
        TextView st = Theme.tv(a, sub, 12, it.bad ? Theme.accent : Theme.dim, false, false);
        st.setMaxLines(2);
        st.setPadding(0, Theme.dp(3), 0, 0);
        t.addView(st);
        row.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
        row.addView(star(a, "fav_read", it.path, refresh));
        row.setContentDescription(it.title + (it.author.isEmpty() ? "" : ", " + it.author) + ", " + it.kind);
        row.setOnClickListener(v -> { openBook(a, it); refresh.run(); });
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.bottomMargin = Theme.dp(6);
        row.setLayoutParams(p);
        return row;
    }

    static void openBook(MainActivity a, Library.Item it) {
        File f = new File(it.path);
        if (it.bad) { Toast.makeText(a, "Archivo ilegible o corrupto; se intentará abrir igualmente", Toast.LENGTH_SHORT).show(); }
        if (!f.isFile()) { Toast.makeText(a, "El archivo ya no existe", Toast.LENGTH_SHORT).show(); return; }
        Intent i = new Intent(Intent.ACTION_VIEW).setDataAndType(FileProv.uriFor(f), FileProv.mime(f.getName()))
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
        for (String pk : KOREADER) {
            if (a.getPackageManager().getLaunchIntentForPackage(pk) != null) { i.setPackage(pk); break; }
        }
        try {
            a.startActivity(i);
            Store.push(a, "recent_read", it.path, 8);
            Store.setLast(a, "READ", it.path);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(a, i.getPackage() == null ? "No hay ninguna app para abrir " + it.kind : "KOReader no pudo abrir este archivo", Toast.LENGTH_LONG).show();
        }
    }

    // ------------------------------------------------------------ PLAY
    private static String core(String sys) {
        switch (sys) {
            case "GB": case "GBC": return "gambatte";
            case "GBA": return "mgba";
            case "NES": return "fceumm";
            case "SNES": return "snes9x";
            case "MD": return "genesis_plus_gx";
            case "PS1": return "pcsx_rearmed";
            default: return null;
        }
    }

    static void play(final MainActivity a, final LinearLayout col) {
        if (!Library.hasAccess()) { col.addView(permCard(a, "Retro Station lee las ROM que tú pongas en Games/<consola>/ (GB, GBC, GBA, NES, SNES, MD, PS1, PSP…).")); return; }
        final LinearLayout host = new LinearLayout(a);
        host.setOrientation(LinearLayout.VERTICAL);
        col.addView(host);
        host.addView(note(a, "Buscando juegos…"));
        final List<Library.Item>[] box = new List[1];
        final Runnable render = new Runnable() {
            public void run() { if (box[0] != null) renderGames(a, host, box[0], this); }
        };
        new Thread(() -> {
            final List<Library.Item> l = Library.games(a);
            a.runOnUiThread(() -> { if (host.isAttachedToWindow()) { box[0] = l; render.run(); } });
        }).start();
    }

    private static void renderGames(final MainActivity a, LinearLayout host, List<Library.Item> all, Runnable again) {
        host.removeAllViews();
        if (all.isEmpty()) {
            host.addView(note(a, "Sin juegos. Coloca tus propias copias (o homebrew) en Games/GB, Games/GBA, Games/MD… del almacenamiento interno o la microSD. Los emuladores no incluyen ROM ni BIOS."));
            return;
        }
        List<String> rec = Store.list(a, "recent_play");
        boolean head = false;
        for (String p : rec) for (Library.Item it : all) if (it.path.equals(p)) {
            if (!head) { host.addView(heading(a, "RECIENTES")); head = true; }
            host.addView(gameRow(a, it, again));
        }
        for (String sys : Library.SYSTEMS) {
            List<Library.Item> g = new ArrayList<>();
            for (Library.Item it : all) if (it.sys.equals(sys)) g.add(it);
            if (g.isEmpty()) continue;
            host.addView(heading(a, sys + " · " + g.size()));
            // favoritos primero
            for (Library.Item it : g) if (Store.has(a, "fav_play", it.path)) host.addView(gameRow(a, it, again));
            for (Library.Item it : g) if (!Store.has(a, "fav_play", it.path)) host.addView(gameRow(a, it, again));
        }
    }

    private static View gameRow(final MainActivity a, final Library.Item it, final Runnable refresh) {
        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Theme.dp(14), Theme.dp(8), Theme.dp(4), Theme.dp(8));
        row.setMinimumHeight(Theme.dp(60));
        Theme.card(row);
        LinearLayout t = new LinearLayout(a);
        t.setOrientation(LinearLayout.VERTICAL);
        t.addView(Theme.tv(a, it.title, 16, Theme.text, true, false));
        String c = core(it.sys);
        String how = it.sys.equals("PSP") ? "PPSSPP" : c == null ? "sin núcleo configurado" : "RetroArch · " + c;
        TextView s = Theme.tv(a, it.sys + " · " + how + " · " + (it.size >> 10) + " KB" + (GameProfile.any(a, it.path) ? " · perfil: " + GameProfile.summary(a, it.path) : " · mantén pulsado: perfil"), 12, Theme.dim, false, false);
        s.setPadding(0, Theme.dp(3), 0, 0);
        t.addView(s);
        row.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
        row.addView(star(a, "fav_play", it.path, refresh));
        row.setContentDescription(it.title + ", " + it.sys);
        row.setOnClickListener(v -> { launchGame(a, it); refresh.run(); });
        row.setOnLongClickListener(v -> { GameProfile.edit(a, it, refresh); return true; });
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.bottomMargin = Theme.dp(6);
        row.setLayoutParams(p);
        return row;
    }

    /** Lanza el juego en el emulador adecuado. Solo RetroArch (con nucleo ya instalado) y PPSSPP estan cableados. */
    static void launchGame(MainActivity a, Library.Item it) {
        try {
            if (it.sys.equals("PSP")) {
                Intent i = a.getPackageManager().getLaunchIntentForPackage("org.ppsspp.ppsspp");
                if (i == null) { Toast.makeText(a, "PPSSPP no está instalado", Toast.LENGTH_LONG).show(); return; }
                i.setAction(Intent.ACTION_VIEW).setData(Uri.fromFile(new File(it.path)));
                a.startActivity(i);
            } else {
                String c = core(it.sys);
                if (c == null) { Toast.makeText(a, "Sin núcleo para " + it.sys + " (aún no integrado)", Toast.LENGTH_LONG).show(); return; }
                if (a.getPackageManager().getLaunchIntentForPackage("com.retroarch") == null) {
                    Toast.makeText(a, "RetroArch no está instalado", Toast.LENGTH_LONG).show(); return;
                }
                if (a.getPackageManager().checkPermission(android.Manifest.permission.READ_EXTERNAL_STORAGE, "com.retroarch")
                        != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                    // RetroArch (targetSdk 28) no pide el permiso al lanzarse por intent: guiar al usuario a concederlo
                    Toast.makeText(a, "RetroArch necesita el permiso «Almacenamiento»: actívalo en la pantalla que se abre", Toast.LENGTH_LONG).show();
                    a.startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:com.retroarch")));
                    return;
                }
                Intent i = new Intent(Intent.ACTION_MAIN)
                        .setComponent(new ComponentName("com.retroarch", "com.retroarch.browser.retroactivity.RetroActivityFuture"))
                        .putExtra("ROM", it.path)
                        .putExtra("LIBRETRO", "/data/data/com.retroarch/cores/" + c + "_libretro_android.so")
                        .putExtra("CONFIGFILE", cfgOf(a, it))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                a.startActivity(i);
            }
            Store.push(a, "recent_play", it.path, 8);
            Store.setLast(a, "PLAY", it.path);
        } catch (Exception e) {
            Toast.makeText(a, "No se pudo lanzar: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    /** Configuracion de perfil del juego si existe; si no, la normal de RetroArch. */
    private static String cfgOf(MainActivity a, Library.Item it) {
        String p = GameProfile.cfgFor(a, it.path);
        if (p == null && GameProfile.any(a, it.path)) Toast.makeText(a, "Perfil NO aplicado: GUAMP necesita «acceso a todos los archivos» para crearlo", Toast.LENGTH_LONG).show();
        return p != null ? p : "/storage/emulated/0/Android/data/com.retroarch/files/retroarch.cfg";
    }

    static String title(String path) {
        return Library.stripExt(new File(path).getName());
    }

    // ------------------------------------------------------------ CONTINUAR (portada)
    /** {modulo, titulo} del ultimo elemento abierto, o null si no existe ya. */
    /** {modulo, titulo, verbo}. Verbo honesto: solo LEER delega la posicion en KOReader; el resto REABRE (no hay recuperacion de partida/posicion). */
    static String[] lastInfo(MainActivity a) {
        String[] l = Store.last(a);
        if (l == null) return null;
        switch (l[0]) {
            case "READ": return new File(l[1]).isFile() ? new String[]{"LEER", Library.titleFor(a, l[1]), "CONTINUAR"} : null;
            case "PLAY": return new File(l[1]).isFile() ? new String[]{"JUGAR", title(l[1]), "REABRIR"} : null;
            case "EXPLORE": return new File(l[1]).isFile() ? new String[]{"EXPLORAR", title(l[1]), "REABRIR"} : null;
            case "MEDIA": {
                String n = null;
                try (android.database.Cursor c = a.getContentResolver().query(Uri.parse(l[1]), new String[]{android.provider.MediaStore.MediaColumns.DISPLAY_NAME}, null, null, null)) {
                    if (c != null && c.moveToFirst()) n = c.getString(0);
                } catch (Exception ignored) {}
                return n == null ? null : new String[]{"MEDIA", title(n), "REABRIR"};
            }
            default: return null;
        }
    }

    static void openLast(MainActivity a) {
        String[] l = Store.last(a);
        if (l == null) return;
        Library.Item it = new Library.Item();
        it.path = l[1];
        it.title = title(l[1]);
        switch (l[0]) {
            case "READ":
                it.kind = FileProv.ext(it.path).toUpperCase(Locale.ROOT);
                openBook(a, it);
                break;
            case "PLAY": {
                it.kind = "GAME";
                String[] seg = it.path.split("/");
                for (int i = 0; i + 1 < seg.length; i++) if (seg[i].equals("Games")) it.sys = seg[i + 1].toUpperCase(Locale.ROOT);
                launchGame(a, it);
                break;
            }
            case "EXPLORE": ContentMore.openZim(a, new File(it.path)); break;
            case "MEDIA": {
                Uri u = Uri.parse(l[1]);
                String mime = a.getContentResolver().getType(u);
                try {
                    Intent mi = new Intent(Intent.ACTION_VIEW).setDataAndType(u, mime).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
                    boolean au = mime != null && mime.startsWith("audio");   // mismo reproductor preferido que al abrir desde MEDIA
                    for (String pk : au ? new String[]{"org.oxycblt.auxio", "org.videolan.vlc"} : new String[]{"org.videolan.vlc"})
                        if (a.getPackageManager().getLaunchIntentForPackage(pk) != null) { mi.setPackage(pk); break; }
                    a.startActivity(mi);
                } catch (Exception e) { Toast.makeText(a, "No se pudo abrir el archivo (¿reproductor instalado?)", Toast.LENGTH_LONG).show(); }
                break;
            }
            default: break;
        }
    }
}
