package app.guamp.deck;

import android.content.Intent;
import android.provider.Settings;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/**
 * Modo Mantenimiento: salida deliberada hacia el sistema Motorola y los ajustes críticos.
 * No cambia ni desactiva nada: solo abre pantallas del sistema. Las acciones que dejan GUAMP
 * (launcher original) exigen mantener pulsado, para que no ocurran por accidente.
 */
final class Maintenance extends Screens.Page {
    Maintenance(MainActivity a) { super(a, "Mantenimiento"); }

    @Override void fill(LinearLayout c) {
        c.addView(Content.note(a, "MODO MANTENIMIENTO. Desde aquí puedes llegar al sistema Motorola y a los ajustes críticos. "
                + "GUAMP//DECK sigue siendo el inicio predeterminado: al pulsar Inicio volverás aquí. "
                + "Para quitar GUAMP como inicio: Ajustes ▸ Apps ▸ Apps predeterminadas ▸ App de inicio."));
        boolean held = true;
        if (android.os.Build.VERSION.SDK_INT >= 29) {
            android.app.role.RoleManager rm = (android.app.role.RoleManager) a.getSystemService(android.content.Context.ROLE_SERVICE);
            held = rm != null && rm.isRoleHeld(android.app.role.RoleManager.ROLE_HOME);
        }
        c.addView(Content.note(a, held ? "INICIO ACTUAL: GUAMP//DECK (correcto)."
                : "INICIO ACTUAL: otro. Tras un fallo grave Android puede borrar la elección. Usa «RESTAURAR GUAMP COMO INICIO»."));
        if (!held) action(c, "RESTAURAR GUAMP COMO INICIO", "Diálogo oficial del sistema: confirma y listo.", false, new Runnable() {
            public void run() {
                try { a.startActivity(((android.app.role.RoleManager) a.getSystemService(android.content.Context.ROLE_SERVICE))
                        .createRequestRoleIntent(android.app.role.RoleManager.ROLE_HOME)); }
                catch (Exception e) { toast(); } } });
        action(c, "LAUNCHER MOTOROLA", "Abre el inicio original una sola vez. MANTÉN PULSADO 1,5 s.", true, new Runnable() {
            public void run() { openOriginal(); } });
        action(c, "AJUSTES DEL SISTEMA", "Wi-Fi, Bluetooth, batería, almacenamiento, pantalla.", false, new Runnable() {
            public void run() { open(Settings.ACTION_SETTINGS); } });
        action(c, "APPS PREDETERMINADAS", "Cambiar o restaurar la app de inicio.", false, new Runnable() {
            public void run() { open(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS); } });
        action(c, "ACCESIBILIDAD", "TalkBack, tamaño de fuente, contraste.", false, new Runnable() {
            public void run() { open(Settings.ACTION_ACCESSIBILITY_SETTINGS); } });
        action(c, "TELÉFONO / EMERGENCIAS", "Marcador del sistema (incluye llamadas de emergencia).", false, new Runnable() {
            public void run() { open(Intent.ACTION_DIAL); } });
        action(c, "INFO DE ESTA APP", "Detener, borrar caché o desinstalar GUAMP//DECK.", false, new Runnable() {
            public void run() {
                try { a.startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        android.net.Uri.parse("package:" + a.getPackageName())).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); }
                catch (Exception e) { toast(); } } });
    }

    private void toast() { Toast.makeText(a, "No disponible", Toast.LENGTH_SHORT).show(); }

    private void open(String action) {
        try { a.startActivity(new Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); }
        catch (Exception e) { toast(); }
    }

    /** Abre el HOME de otro paquete (Motorola) con componente explícito. */
    private void openOriginal() {
        Intent h = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
        for (android.content.pm.ResolveInfo r : a.getPackageManager().queryIntentActivities(h, 0)) {
            if (!r.activityInfo.packageName.equals(a.getPackageName())) {
                a.startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
                        .setClassName(r.activityInfo.packageName, r.activityInfo.name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                return;
            }
        }
        Toast.makeText(a, "No se encontró otro lanzador", Toast.LENGTH_SHORT).show();
    }

    private void action(LinearLayout c, String name, String what, final boolean hold, final Runnable go) {
        LinearLayout r = new LinearLayout(a);
        r.setOrientation(LinearLayout.VERTICAL);
        Theme.card(r);
        r.addView(Theme.tv(a, name, 17, Theme.text, true, false));
        TextView d = Theme.tv(a, what, 14, Theme.dim, false, false);
        d.setPadding(0, Theme.dp(3), 0, 0);
        r.addView(d);
        r.setContentDescription(name + ". " + what);
        r.setFocusable(true);
        if (hold) {
            r.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { Toast.makeText(a, "Mantén pulsado para salir de GUAMP", Toast.LENGTH_SHORT).show(); } });
            r.setOnLongClickListener(new View.OnLongClickListener() {
                public boolean onLongClick(View v) { go.run(); return true; } });
        } else {
            r.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { go.run(); } });
        }
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.bottomMargin = Theme.dp(8);
        c.addView(r, p);
    }
}
