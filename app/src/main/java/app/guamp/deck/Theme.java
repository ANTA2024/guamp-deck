package app.guamp.deck;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.view.View;
import android.widget.TextView;

/** Paleta (noche / lectura) y helpers de UI. Un solo acento por tema. */
final class Theme {
    static boolean reading;
    static int bg, surface, surface2, line, text, dim, accent, onAccent;
    static float density = 1f;

    static void init(Context c) {
        density = c.getResources().getDisplayMetrics().density;
        reading = prefs(c).getBoolean("reading", false);
        apply();
    }

    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("deck", 0); }

    static void setReading(Context c, boolean r) {
        reading = r;
        prefs(c).edit().putBoolean("reading", r).apply();
        apply();
    }

    private static void apply() {
        if (reading) {
            // PAPER (GIDS): contrastes medidos texto 14,1:1, tenue 7,2:1, acento 5,3:1
            bg = 0xFFEFE7D6; surface = 0xFFE4DAC4; surface2 = 0xFFD9CDB2; line = 0xFFB5A78C;
            text = 0xFF1D1A14; dim = 0xFF51493C; accent = 0xFFA63A18; onAccent = 0xFFFFFFFF;
        } else {
            // STATION (GIDS): texto 15,8:1, tenue 9,0:1, señal 16,2:1
            bg = 0xFF0F100E; surface = 0xFF1A1C18; surface2 = 0xFF272A23; line = 0xFF3A3D35;
            text = 0xFFECEAE0; dim = 0xFFB4B2A6; accent = 0xFFC8FF3D; onAccent = 0xFF0F100E;
        }
    }

    static int dp(float v) { return Math.round(v * density); }

    static TextView tv(Context c, CharSequence s, float sp, int color, boolean bold, boolean mono) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(Math.max(14f, sp));   // GIDS: nada por debajo de 14 sp (etiquetas 16)
        t.setTextColor(color);
        t.setTypeface(mono ? Typeface.create("monospace", bold ? Typeface.BOLD : Typeface.NORMAL)
                : Typeface.create(bold ? "sans-serif-condensed" : "sans-serif", bold ? Typeface.BOLD : Typeface.NORMAL));
        t.setIncludeFontPadding(false);
        return t;
    }

    static GradientDrawable box(int fill, int stroke, float strokeDp, float radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setStroke(Math.max(1, dp(strokeDp)), stroke);
        g.setCornerRadius(dp(radiusDp));
        return g;
    }

    /** Fondo de tarjeta: reposo, y foco/pulsado con borde de acento (navegacion por mando o D-pad). */
    static void card(View v) {
        StateListDrawable s = new StateListDrawable();
        GradientDrawable hot = box(surface2, accent, 3f, 3);   // foco visible: contorno de 3 dp
        s.addState(new int[]{android.R.attr.state_focused}, hot);
        s.addState(new int[]{android.R.attr.state_pressed}, hot);
        s.addState(new int[]{}, box(surface, line, 1, 3));
        v.setBackground(s);
        v.setFocusable(true);
        v.setClickable(true);
    }
}
