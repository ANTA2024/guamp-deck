package app.guamp.deck;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.List;

/** Listas persistentes simples (favoritos, recientes) en SharedPreferences. Una ruta por linea. */
final class Store {
    private Store() {}

    private static SharedPreferences p(Context c) { return Theme.prefs(c); }

    static List<String> list(Context c, String key) {
        List<String> l = new ArrayList<>();
        String s = p(c).getString(key, "");
        if (s.isEmpty()) return l;
        for (String x : s.split("\n")) if (!x.isEmpty()) l.add(x);
        return l;
    }

    private static void save(Context c, String key, List<String> l) {
        StringBuilder b = new StringBuilder();
        for (String x : l) b.append(x).append('\n');
        p(c).edit().putString(key, b.toString()).apply();
    }

    static boolean has(Context c, String key, String v) { return list(c, key).contains(v); }

    /** Alterna pertenencia; devuelve el nuevo estado. */
    static boolean toggle(Context c, String key, String v) {
        List<String> l = list(c, key);
        boolean now = !l.remove(v);
        if (now) l.add(v);
        save(c, key, l);
        return now;
    }

    /** Mueve al frente (recientes), con tope. */
    static void push(Context c, String key, String v, int max) {
        List<String> l = list(c, key);
        l.remove(v);
        l.add(0, v);
        while (l.size() > max) l.remove(l.size() - 1);
        save(c, key, l);
    }

    static void setLast(Context c, String kind, String path) { p(c).edit().putString("last", kind + "|" + path).apply(); }

    /** {tipo, ruta} del ultimo elemento abierto o null. */
    static String[] last(Context c) {
        String s = p(c).getString("last", "");
        int i = s.indexOf('|');
        return i < 0 ? null : new String[]{s.substring(0, i), s.substring(i + 1)};
    }
}
