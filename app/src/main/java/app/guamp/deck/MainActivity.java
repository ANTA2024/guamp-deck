package app.guamp.deck;

import android.app.Activity;
import android.content.Intent;
import android.content.res.Configuration;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import java.util.ArrayList;

/** Unica actividad: pila de pantallas propias. Lanzador (HOME) solo si el usuario habilita el alias. */
public class MainActivity extends Activity {
    private FrameLayout frame;
    private final ArrayList<Screen> stack = new ArrayList<>();

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Intelligence.sweepOrphans();   // un motor huerfano de una ejecucion anterior (app matada) no debe sobrevivir
        Theme.init(this);
        applyWindow();
        frame = new FrameLayout(this);
        frame.setBackgroundColor(Theme.bg);
        setContentView(frame);
        push(new Home(this));
        guardCrashLoop();
        handleIncomingText(getIntent());
    }

    /**
     * Como HOME, un fallo repetido dejaría al usuario en un bucle de reinicios. Se anota la hora de cada cierre por excepción;
     * si hubo 3 en los últimos 2 minutos, se abre el Modo Mantenimiento en vez de insistir con la portada.
     */
    private void guardCrashLoop() {
        final android.content.SharedPreferences sp = Theme.prefs(this);
        final Thread.UncaughtExceptionHandler prev = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
            public void uncaughtException(Thread t, Throwable e) {
                try {
                    long now = System.currentTimeMillis();
                    String old = sp.getString("crashes", "");
                    StringBuilder sb = new StringBuilder();
                    for (String p : old.split(",")) if (p.length() > 0 && now - Long.parseLong(p) < 120000L) sb.append(p).append(',');
                    sp.edit().putString("crashes", sb.append(now).toString()).commit();
                } catch (Throwable ignored) {}
                if (prev != null) prev.uncaughtException(t, e);
            }
        });
        int n = 0;
        long now = System.currentTimeMillis();
        try { for (String p : sp.getString("crashes", "").split(",")) if (p.length() > 0 && now - Long.parseLong(p) < 120000L) n++; } catch (Exception ignored) {}
        if (n >= 3) { sp.edit().remove("crashes").apply(); push(new Maintenance(this)); }
    }

    static final int REQ_IMPORT = 77;

    /** Importa documentos elegidos con el selector del sistema a Books/Importados (copia, en segundo plano). */
    void pickImport() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*")
                .putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                .putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"application/epub+zip", "application/pdf", "application/vnd.comicbook+zip", "application/zip"});
        startActivityForResult(i, REQ_IMPORT);
    }

    @Override protected void onActivityResult(int req, int res, Intent d) {
        super.onActivityResult(req, res, d);
        if (req != REQ_IMPORT || res != RESULT_OK || d == null) return;
        final ArrayList<android.net.Uri> uris = new ArrayList<>();
        if (d.getClipData() != null) for (int k = 0; k < d.getClipData().getItemCount(); k++) uris.add(d.getClipData().getItemAt(k).getUri());
        else if (d.getData() != null) uris.add(d.getData());
        new Thread(() -> {
            int ok = 0, fail = 0;
            java.io.File dir = new java.io.File(android.os.Environment.getExternalStorageDirectory(), "Books/Importados");
            dir.mkdirs();
            for (android.net.Uri u : uris) {
                String name = "importado-" + System.currentTimeMillis() + ".bin";
                try (android.database.Cursor c = getContentResolver().query(u, new String[]{android.provider.OpenableColumns.DISPLAY_NAME}, null, null, null)) {
                    if (c != null && c.moveToFirst() && c.getString(0) != null) name = new java.io.File(c.getString(0)).getName();
                } catch (Exception ignored) {}
                String ext = FileProv.ext(name);
                if (!(ext.equals("epub") || ext.equals("pdf") || ext.equals("cbz"))) continue;   // solo formatos de la biblioteca
                java.io.File out = new java.io.File(dir, name);
                for (int k = 1; out.exists(); k++) {   // nunca sobrescribir: sufijo numerico
                    int dot = name.lastIndexOf('.');
                    out = new java.io.File(dir, name.substring(0, dot) + " (" + k + ")" + name.substring(dot));
                }
                final java.io.File fout = out, part = new java.io.File(dir, "." + out.getName() + ".part");   // se copia a .part y se renombra: nunca queda un libro a medias
                try (java.io.InputStream in = getContentResolver().openInputStream(u); java.io.FileOutputStream o = new java.io.FileOutputStream(part)) {
                    byte[] buf = new byte[16384];
                    for (int n; (n = in.read(buf)) > 0; ) o.write(buf, 0, n);
                    o.getFD().sync();
                    if (part.renameTo(fout)) ok++; else { part.delete(); fail++; }
                } catch (Exception e) { part.delete(); fail++; }   // disco lleno, origen ilegible, etc.
            }
            final int n = ok, nf = fail;
            runOnUiThread(() -> { android.widget.Toast.makeText(this, n + " archivo(s) importado(s)" + (nf > 0 ? " · " + nf + " con error (espacio o archivo ilegible)" : ""), android.widget.Toast.LENGTH_SHORT).show(); top().onShow(); });
        }).start();
    }

    /** Cambia de tema sin perder la pila de pantallas. */
    void restyle() {
        applyWindow();
        frame.setBackgroundColor(Theme.bg);
        for (Screen sc : stack) sc.view = null;
        Screen t = top();
        t.view = t.build();
        swap(t);
        t.onShow();
    }

    private void applyWindow() {
        int flags = Theme.reading ? View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR : 0;
        getWindow().getDecorView().setSystemUiVisibility(flags);
        getWindow().setStatusBarColor(Theme.bg);
        getWindow().setNavigationBarColor(Theme.bg);
    }

    Screen top() { return stack.get(stack.size() - 1); }

    void push(Screen s) {
        if (!stack.isEmpty()) top().onHide();
        stack.add(s);
        show(s);
    }

    void pop() {
        if (stack.size() < 2) return;
        top().onHide();
        stack.remove(stack.size() - 1);
        Screen t = top();
        if (t.view == null) t.view = t.build();
        show(t);
    }

    /** Sustituye la vista de la pantalla actual (p.ej. al rotar). */
    void swap(Screen s) {
        frame.removeAllViews();
        frame.addView(s.view, new ViewGroup.LayoutParams(-1, -1));
    }

    private void show(Screen s) {
        if (s.view == null) s.view = s.build();
        swap(s);
        s.onShow();
    }

    @Override protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        while (stack.size() > 1) pop();   // Home pulsado: volver a la portada
        handleIncomingText(i);
    }

    /** Texto compartido (ACTION_SEND) o seleccionado (PROCESS_TEXT) desde otra app: abre GUAMP Intelligence con el texto en el campo, SIN enviarlo. */
    void handleIncomingText(Intent i) {
        if (i == null) return;
        CharSequence t = null;
        if (Intent.ACTION_SEND.equals(i.getAction()) && "text/plain".equals(i.getType())) t = i.getCharSequenceExtra(Intent.EXTRA_TEXT);
        else if (Intent.ACTION_PROCESS_TEXT.equals(i.getAction())) t = i.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT);
        if (t == null || t.length() == 0) return;
        String s = t.toString();
        Intelligence.pending = s.length() > 6000 ? s.substring(0, 6000) : s;
        i.setAction(Intent.ACTION_MAIN);                  // no reprocesar al rotar/recrear
        push(new Intelligence(this));
    }

    @Override public void onBackPressed() {
        if (stack.size() > 1) pop();   // en la portada, no hace nada (no cierra el lanzador)
    }

    @Override protected void onResume() { super.onResume(); top().onShow(); }
    @Override protected void onDestroy() { Intelligence.sweepOrphans(); super.onDestroy(); }

    @Override protected void onPause() { top().onHide(); super.onPause(); }

    @Override public void onConfigurationChanged(Configuration c) {
        super.onConfigurationChanged(c);
        for (Screen sc : stack) { if (sc == top()) sc.onConfig(); else sc.view = null; }   // las demas se reconstruyen al volver
    }

    @Override public boolean dispatchKeyEvent(KeyEvent e) {
        return top().onKey(e) || super.dispatchKeyEvent(e);
    }

    @Override public boolean dispatchGenericMotionEvent(MotionEvent e) {
        return top().onMotion(e) || super.dispatchGenericMotionEvent(e);
    }
}
