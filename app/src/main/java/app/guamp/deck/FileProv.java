package app.guamp.deck;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.Locale;

/**
 * Entrega de SOLO LECTURA de documentos de la biblioteca a otras apps (p.ej. KOReader) mediante permiso temporal de URI.
 * No exportado. Solo sirve archivos con extension de documento situados bajo una carpeta Books/ de un volumen de almacenamiento.
 */
public final class FileProv extends ContentProvider {
    static final String AUTH = "app.guamp.deck.files";
    private static final String[] EXT = {"epub", "pdf", "cbz", "fb2", "djvu", "mobi", "txt", "zim"};

    static Uri uriFor(File f) { return new Uri.Builder().scheme("content").authority(AUTH).path(f.getAbsolutePath()).build(); }

    static String ext(String name) {
        int i = name.lastIndexOf('.');
        return i < 0 ? "" : name.substring(i + 1).toLowerCase(Locale.ROOT);
    }

    static String mime(String name) {
        switch (ext(name)) {
            case "epub": return "application/epub+zip";
            case "pdf": return "application/pdf";
            case "cbz": return "application/vnd.comicbook+zip";
            case "fb2": return "application/x-fictionbook+xml";
            case "djvu": return "image/vnd.djvu";
            case "mobi": return "application/x-mobipocket-ebook";
            default: return "text/plain";
        }
    }

    /** Volumen primario (emulated/N) o tarjeta (UUID), directamente bajo Books/ o Kiwix/ en la RAIZ del volumen. */
    private static final java.util.regex.Pattern ROOTS =
            java.util.regex.Pattern.compile("^/storage/(emulated/[0-9]+|[0-9A-Fa-f]{4}-[0-9A-Fa-f]{4})/(Books|Kiwix)/.+");

    private static File check(Uri u) throws FileNotFoundException {
        try {
            File f = new File(u.getPath()).getCanonicalFile();
            String p = f.getPath();
            boolean okExt = false;
            for (String e : EXT) if (e.equals(ext(f.getName()))) okExt = true;
            boolean okDir = ROOTS.matcher(p).matches();   // solo /storage/<volumen>/(Books|Kiwix)/..., ya canonizado (sin .. ni enlaces)
            if (!okExt || !okDir) throw new SecurityException("ruta no permitida");
            if (!f.isFile()) throw new FileNotFoundException();
            return f;
        } catch (IOException e) {
            throw new FileNotFoundException();
        }
    }

    @Override public boolean onCreate() { return true; }

    @Override public ParcelFileDescriptor openFile(Uri u, String mode) throws FileNotFoundException {
        if (!"r".equals(mode)) throw new SecurityException("solo lectura");
        return ParcelFileDescriptor.open(check(u), ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override public Cursor query(Uri u, String[] proj, String sel, String[] args, String sort) {
        try {
            File f = check(u);
            MatrixCursor c = new MatrixCursor(new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE});
            c.addRow(new Object[]{f.getName(), f.length()});
            return c;
        } catch (FileNotFoundException e) {
            return null;
        }
    }

    @Override public String getType(Uri u) { return mime(u.getLastPathSegment() == null ? "" : u.getLastPathSegment()); }
    @Override public Uri insert(Uri u, ContentValues v) { throw new UnsupportedOperationException(); }
    @Override public int delete(Uri u, String s, String[] a) { throw new UnsupportedOperationException(); }
    @Override public int update(Uri u, ContentValues v, String s, String[] a) { throw new UnsupportedOperationException(); }
}
