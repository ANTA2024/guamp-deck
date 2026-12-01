package app.guamp.deck;

import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;

abstract class Screen {
    final MainActivity a;
    View view;

    Screen(MainActivity a) { this.a = a; }

    abstract View build();

    void onShow() {}
    void onHide() {}
    /** Cambio de orientacion: las pantallas con layout dependiente la reconstruyen. */
    void onConfig() {}
    boolean onKey(KeyEvent e) { return false; }
    boolean onMotion(MotionEvent e) { return false; }
}
