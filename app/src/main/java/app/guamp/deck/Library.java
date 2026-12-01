package app.guamp.deck;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.pdf.PdfRenderer;
import android.os.Environment;
import android.os.ParcelFileDescriptor;
import android.os.storage.StorageManager;
import android.os.storage.StorageVolume;
import android.util.Xml;

import org.json.JSONObject;
import org.xmlpull.v1.XmlPullParser;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.URI;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** Indexa libros (EPUB/PDF/CBZ...) y juegos bajo Books/ y Games/ de cada volumen. Metadatos y portadas con cache. */
final class Library {
    static final String[] BOOK_EXT = {"epub", "pdf", "cbz", "fb2", "djvu", "mobi"};
    static final String[] SYSTEMS = {"GB", "GBC", "GBA", "NES", "SNES", "MD", "PS1", "PSP", "N64", "DC"};
    static final String[] GAME_EXT = {"gb", "gbc", "gba", "nes", "sfc", "smc", "md", "gen", "cue", "chd", "pbp", "cso", "iso", "z64", "n64", "gdi", "cdi", "zip"};

    static final class Item {
        String path, title, author = "", kind, sys = "", coverPath;
        long mtime, size;
        boolean bad;
    }

    private Library() {}

    static boolean hasAccess() { return Environment.isExternalStorageManager(); }

    /** Raices de almacenamiento (interno + microSD si esta montada). */
    static List<File> volumes(Context c) {
        List<File> l = new ArrayList<>();
        StorageManager sm = (StorageManager) c.getSystemService(Context.STORAGE_SERVICE);
        for (StorageVolume v : sm.getStorageVolumes()) {
            File d = v.getDirectory();
            if (d != null && Environment.MEDIA_MOUNTED.equals(v.getState())) l.add(d);
        }
        if (l.isEmpty()) l.add(Environment.getExternalStorageDirectory());
        return l;
    }

    private static boolean in(String[] a, String x) {
        for (String s : a) if (s.equals(x)) return true;
        return false;
    }

    private static void walk(File d, int depth, List<File> out, String[] exts) {
        File[] fs = d.listFiles();
        if (fs == null) return;
        for (File f : fs) {
            if (f.getName().startsWith(".")) continue;
            if (f.isDirectory()) { if (depth < 4) walk(f, depth + 1, out, exts); }
            else if (in(exts, FileProv.ext(f.getName()))) out.add(f);
        }
    }

    static List<Item> books(Context c) {
        Map<String, JSONObject> cache = loadCache(c);
        List<Item> res = new ArrayList<>();
        File covers = new File(c.getCacheDir(), "covers");
        covers.mkdirs();
        for (File v : volumes(c)) {
            List<File> fs = new ArrayList<>();
            walk(new File(v, "Books"), 0, fs, BOOK_EXT);
            for (File f : fs) res.add(describe(f, cache, covers));
        }
        saveCache(c, res);
        sort(res);
        return res;
    }

    static List<Item> games(Context c) {
        List<Item> res = new ArrayList<>();
        for (File v : volumes(c)) {
            File root = new File(v, "Games");
            File[] sysDirs = root.listFiles();
            if (sysDirs == null) continue;
            for (File sd : sysDirs) {
                String sys = sd.getName().toUpperCase(Locale.ROOT);
                if (!sd.isDirectory() || !in(SYSTEMS, sys)) continue;
                List<File> fs = new ArrayList<>();
                walk(sd, 0, fs, GAME_EXT);
                for (File f : fs) {
                    Item it = new Item();
                    it.path = f.getAbsolutePath(); it.kind = "GAME"; it.sys = sys;
                    it.title = stripExt(f.getName()); it.size = f.length(); it.mtime = f.lastModified();
                    res.add(it);
                }
            }
        }
        sort(res);
        return res;
    }

    static void sort(List<Item> l) {
        Collections.sort(l, new Comparator<Item>() {
            public int compare(Item a, Item b) { return a.title.compareToIgnoreCase(b.title); }
        });
    }

    static String stripExt(String n) {
        int i = n.lastIndexOf('.');
        String s = i > 0 ? n.substring(0, i) : n;
        return s.replace('_', ' ');
    }

    // ---------------------------------------------------------------- metadatos
    private static Item describe(File f, Map<String, JSONObject> cache, File covers) {
        Item it = new Item();
        it.path = f.getAbsolutePath(); it.kind = FileProv.ext(f.getName()).toUpperCase(Locale.ROOT);
        it.mtime = f.lastModified(); it.size = f.length();
        JSONObject j = cache.get(it.path);
        try {
            if (j != null && j.getLong("m") == it.mtime && j.getLong("s") == it.size) {
                it.title = j.getString("t"); it.author = j.optString("a"); it.bad = j.optBoolean("bad");
                String cp = j.optString("c");
                if (!cp.isEmpty() && new File(cp).exists()) it.coverPath = cp;
                return it;
            }
        } catch (Exception ignored) {}
        it.title = stripExt(f.getName());
        File cov = new File(covers, Integer.toHexString(it.path.hashCode()) + "_" + it.mtime + ".png");
        try {
            Bitmap b = null;
            switch (FileProv.ext(f.getName())) {
                case "epub": b = epub(f, it); break;
                case "pdf": b = pdf(f); break;
                case "cbz": b = cbz(f); break;
                default: break;
            }
            if (b != null) {
                try (FileOutputStream o = new FileOutputStream(cov)) { b.compress(Bitmap.CompressFormat.PNG, 90, o); }
                it.coverPath = cov.getAbsolutePath();
            }
        } catch (Throwable t) {
            it.bad = true;   // archivo corrupto/ilegible: se lista igualmente, marcado
        }
        return it;
    }

    private static Bitmap thumb(byte[] data) {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(data, 0, data.length, o);
        if (o.outWidth <= 0) return null;
        o.inSampleSize = Math.max(1, o.outWidth / 240);
        o.inJustDecodeBounds = false;
        return BitmapFactory.decodeByteArray(data, 0, data.length, o);
    }

    private static byte[] readAll(InputStream in) throws Exception {
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        for (int n; (n = in.read(buf)) > 0; ) bo.write(buf, 0, n);
        in.close();
        return bo.toByteArray();
    }

    private static String ln(String tag) { return tag.substring(tag.indexOf(':') + 1); }

    private static Bitmap epub(File f, Item it) throws Exception {
        try (ZipFile z = new ZipFile(f)) {
            ZipEntry ce = z.getEntry("META-INF/container.xml");
            if (ce == null) throw new Exception("sin container.xml");
            String opf = null;
            XmlPullParser p = Xml.newPullParser();
            p.setInput(z.getInputStream(ce), null);
            for (int e = p.getEventType(); e != XmlPullParser.END_DOCUMENT; e = p.next())
                if (e == XmlPullParser.START_TAG && ln(p.getName()).equals("rootfile")) { opf = p.getAttributeValue(null, "full-path"); break; }
            if (opf == null) throw new Exception("sin rootfile");
            ZipEntry oe = z.getEntry(opf);
            if (oe == null) throw new Exception("sin opf");
            Map<String, String[]> items = new HashMap<>();   // id -> {href, properties}
            String coverId = null, coverHref = null;
            p = Xml.newPullParser();
            p.setInput(z.getInputStream(oe), null);
            String cur = "";
            for (int e = p.getEventType(); e != XmlPullParser.END_DOCUMENT; e = p.next()) {
                if (e == XmlPullParser.START_TAG) {
                    cur = ln(p.getName());
                    if (cur.equals("item")) {
                        String props = p.getAttributeValue(null, "properties");
                        items.put(p.getAttributeValue(null, "id"), new String[]{p.getAttributeValue(null, "href"), props == null ? "" : props});
                        if (props != null && props.contains("cover-image")) coverHref = p.getAttributeValue(null, "href");
                    } else if (cur.equals("meta") && "cover".equals(p.getAttributeValue(null, "name"))) {
                        coverId = p.getAttributeValue(null, "content");
                    }
                } else if (e == XmlPullParser.TEXT) {
                    String t = p.getText().trim();
                    if (t.isEmpty()) continue;
                    if (cur.equals("title") && it.title.equals(stripExt(f.getName()))) it.title = t;
                    else if (cur.equals("creator") && it.author.isEmpty()) it.author = t;
                }
            }
            if (coverHref == null && coverId != null && items.containsKey(coverId)) coverHref = items.get(coverId)[0];
            if (coverHref == null) return null;
            String base = opf.contains("/") ? opf.substring(0, opf.lastIndexOf('/') + 1) : "";
            String path = URI.create("x:/" + base).resolve(coverHref.replace(" ", "%20")).getPath().substring(1);
            ZipEntry ze = z.getEntry(path);
            if (ze == null) ze = z.getEntry(java.net.URLDecoder.decode(path, "UTF-8"));
            return ze == null ? null : thumb(readAll(z.getInputStream(ze)));
        }
    }

    private static Bitmap pdf(File f) throws Exception {
        try (ParcelFileDescriptor pfd = ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY);
             PdfRenderer r = new PdfRenderer(pfd)) {
            if (r.getPageCount() < 1) return null;
            try (PdfRenderer.Page pg = r.openPage(0)) {
                int w = 240, h = Math.max(1, w * pg.getHeight() / pg.getWidth());
                Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
                new Canvas(b).drawColor(Color.WHITE);
                pg.render(b, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
                return b;
            }
        }
    }

    private static Bitmap cbz(File f) throws Exception {
        try (ZipFile z = new ZipFile(f)) {
            List<String> names = new ArrayList<>();
            for (Enumeration<? extends ZipEntry> en = z.entries(); en.hasMoreElements(); ) {
                ZipEntry e = en.nextElement();
                String x = FileProv.ext(e.getName());
                if (!e.isDirectory() && (x.equals("jpg") || x.equals("jpeg") || x.equals("png") || x.equals("webp"))) names.add(e.getName());
            }
            if (names.isEmpty()) return null;
            Collections.sort(names);
            return thumb(readAll(z.getInputStream(z.getEntry(names.get(0)))));
        }
    }

    static String titleFor(Context c, String path) {
        JSONObject j = loadCache(c).get(path);
        return j == null ? stripExt(new File(path).getName()) : j.optString("t", stripExt(new File(path).getName()));
    }

    // ---------------------------------------------------------------- cache
    private static Map<String, JSONObject> loadCache(Context c) {
        Map<String, JSONObject> m = new HashMap<>();
        try (FileInputStream in = new FileInputStream(new File(c.getFilesDir(), "lib-index.json"))) {
            JSONObject o = new JSONObject(new String(readAll(in), "UTF-8"));
            java.util.Iterator<String> k = o.keys();
            while (k.hasNext()) { String key = k.next(); m.put(key, o.getJSONObject(key)); }
        } catch (Exception ignored) {}
        return m;
    }

    private static void saveCache(Context c, List<Item> l) {
        try {
            JSONObject o = new JSONObject();
            for (Item it : l) {
                JSONObject j = new JSONObject();
                j.put("m", it.mtime); j.put("s", it.size); j.put("t", it.title); j.put("a", it.author);
                j.put("c", it.coverPath == null ? "" : it.coverPath); j.put("bad", it.bad);
                o.put(it.path, j);
            }
            File tmp = new File(c.getFilesDir(), "lib-index.tmp");
            try (FileOutputStream out = new FileOutputStream(tmp)) { out.write(o.toString().getBytes("UTF-8")); }
            tmp.renameTo(new File(c.getFilesDir(), "lib-index.json"));
        } catch (Exception ignored) {}
    }
}
