package app.guamp.deck;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Vibrator;

/** Fin del temporizador de enfoque: lo dispara AlarmManager aunque el proceso haya muerto. */
public final class TimerReceiver extends BroadcastReceiver {
    static final String CH = "focus";

    static PendingIntent pending(Context c) {
        return PendingIntent.getBroadcast(c, 1, new Intent(c, TimerReceiver.class), PendingIntent.FLAG_UPDATE_CURRENT);
    }

    static void schedule(Context c, long endWallMs) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endWallMs, pending(c));
    }

    static void cancel(Context c) {
        ((AlarmManager) c.getSystemService(Context.ALARM_SERVICE)).cancel(pending(c));
    }

    /** Re-registra la alarma si hay una sesion en curso (tras reinicio o force-stop, que borran las alarmas). */
    static void restore(Context c) {
        android.content.SharedPreferences p = Theme.prefs(c);
        if (p.getBoolean("timer_running", false) && p.getLong("timer_end", 0) > System.currentTimeMillis()) schedule(c, p.getLong("timer_end", 0));
    }

    @Override public void onReceive(Context c, Intent i) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(i.getAction())) {
            android.content.SharedPreferences p = Theme.prefs(c);
            if (p.getBoolean("timer_running", false) && p.getLong("timer_end", 0) <= System.currentTimeMillis()) { /* termino mientras estaba apagado: avisar */ }
            else { restore(c); return; }
        }
        // marcar como terminado en las preferencias (la pantalla lo leera al abrirse)
        Theme.prefs(c).edit().putBoolean("timer_running", false).putLong("timer_rem", 0).apply();
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        nm.createNotificationChannel(new NotificationChannel(CH, "Enfoque", NotificationManager.IMPORTANCE_HIGH));
        PendingIntent open = PendingIntent.getActivity(c, 2, new Intent(c, MainActivity.class), PendingIntent.FLAG_UPDATE_CURRENT);
        Notification n = new Notification.Builder(c, CH)
                .setSmallIcon(R.drawable.ic_launcher)
                .setContentTitle("Sesión de enfoque completada")
                .setContentText("GUAMP//DECK")
                .setContentIntent(open)
                .setAutoCancel(true)
                .build();
        nm.notify(10, n);
        Vibrator v = (Vibrator) c.getSystemService(Context.VIBRATOR_SERVICE);
        if (v != null) v.vibrate(600);
    }
}
