package app.riseon;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.AudioAttributes;
import android.media.RingtoneManager;
import android.os.Build;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.Calendar;

public class AlarmReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent in) {
        String kind = in.getStringExtra("kind");
        try {
            if ("alarm".equals(kind)) ring(c);
            else remind(c);
        } catch (Exception e) {
            log(c, "hata: " + e);
        }
        Alarms.reschedule(c);
    }

    static Notification.Builder builder(Context c, String ch) {
        if (Build.VERSION.SDK_INT >= 26) return new Notification.Builder(c, ch);
        return new Notification.Builder(c);
    }

    static void channels(Context c) {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        NotificationChannel a = new NotificationChannel("riseon_alarm", "Alarm", NotificationManager.IMPORTANCE_HIGH);
        AudioAttributes aa = new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build();
        a.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM), aa);
        a.enableVibration(true);
        a.setBypassDnd(true);
        nm.createNotificationChannel(a);
        NotificationChannel g = new NotificationChannel("riseon_ring", "Alarm çalıyor", NotificationManager.IMPORTANCE_HIGH);
        g.setSound(null, null);
        g.enableVibration(false);
        g.setBypassDnd(true);
        nm.createNotificationChannel(g);
        NotificationChannel r = new NotificationChannel("riseon_remind", "Hatırlatmalar", NotificationManager.IMPORTANCE_DEFAULT);
        nm.createNotificationChannel(r);
    }

    static void log(Context c, String m) {
        try {
            c.getSharedPreferences("rise", Context.MODE_PRIVATE).edit()
                    .putString("lastring", new java.text.SimpleDateFormat("dd.MM HH:mm:ss", java.util.Locale.US).format(new java.util.Date()) + " " + m).apply();
        } catch (Exception e) {
        }
    }

    void ring(Context c) {
        channels(c);
        log(c, "tetiklendi");
        try {
            RingService.start(c);
            log(c, "tetiklendi, servis başlatıldı");
        } catch (Exception e) {
            log(c, "servis başlamadı: " + e);
            fallback(c);
        }
        try {
            Intent open = new Intent(c, MainActivity.class);
            open.putExtra("alarm", true);
            open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            c.startActivity(open);
        } catch (Exception e) {
        }
    }

    void fallback(Context c) {
        try {
            Intent open = new Intent(c, MainActivity.class);
            open.putExtra("alarm", true);
            open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            PendingIntent pi = PendingIntent.getActivity(c, 11, open, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            Notification n = builder(c, "riseon_alarm").setSmallIcon(c.getApplicationInfo().icon)
                    .setContentTitle("RiseOn alarm").setContentText("Kalk! Görevini yap, alarm kapansın.")
                    .setCategory(Notification.CATEGORY_ALARM).setPriority(Notification.PRIORITY_MAX)
                    .setFullScreenIntent(pi, true).setContentIntent(pi).setAutoCancel(true).build();
            ((NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE)).notify(1002, n);
        } catch (Exception e) {
        }
    }

    void remind(Context c) throws Exception {
        SharedPreferences sp = c.getSharedPreferences("rise", Context.MODE_PRIVATE);
        String s = sp.getString("alarmcfg", null);
        if (s == null) return;
        JSONObject o = new JSONObject(s);
        if (!o.optBoolean("rem", true)) return;
        JSONArray rm = o.optJSONArray("rm");
        String txt = "Bugün hareket etmeyi unutma.";
        if (rm != null && rm.length() > 0) txt = rm.optString(Calendar.getInstance().get(Calendar.DAY_OF_YEAR) % rm.length(), txt);
        channels(c);
        Intent open = new Intent(c, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(c, 12, open, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Notification n = builder(c, "riseon_remind")
                .setSmallIcon(c.getApplicationInfo().icon)
                .setContentTitle(o.optString("title", "RiseOn"))
                .setContentText(txt)
                .setContentIntent(pi)
                .setAutoCancel(true)
                .build();
        ((NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE)).notify(2000 + (int) (System.currentTimeMillis() % 1000), n);
    }
}
