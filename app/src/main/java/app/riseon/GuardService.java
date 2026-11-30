package app.riseon;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import java.util.Calendar;
import org.json.JSONObject;

public class GuardService extends Service {
    static final String CH_GUARD = "riseon_guard";
    static final String CH_WATER = "riseon_water";
    private final Handler handler = new Handler(Looper.getMainLooper());
    private SharedPreferences sp;
    private String fg = "";
    private long lastQuery = 0;
    private long lastTick = 0;

    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            try {
                tick();
            } catch (Exception e) {
                // ignore and keep running
            }
            handler.postDelayed(this, 5000);
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        sp = getSharedPreferences("rise", Context.MODE_PRIVATE);
        createChannels();
        Notification.Builder b = builder(CH_GUARD);
        b.setContentTitle("Riseon");
        b.setContentText("Koruma aktif");
        b.setOngoing(true);
        startForeground(1, b.build());
        long now = System.currentTimeMillis();
        lastQuery = now - 60000;
        lastTick = now;
        handler.post(ticker);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacks(ticker);
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private Notification.Builder builder(String channel) {
        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= 26) {
            b = new Notification.Builder(this, channel);
        } else {
            b = new Notification.Builder(this);
        }
        b.setSmallIcon(R.mipmap.ic_launcher);
        Intent open = new Intent(this, MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        b.setContentIntent(PendingIntent.getActivity(this, 0, open, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
        return b;
    }

    private void createChannels() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            nm.createNotificationChannel(new NotificationChannel(CH_GUARD, "Koruma", NotificationManager.IMPORTANCE_MIN));
            nm.createNotificationChannel(new NotificationChannel(CH_WATER, "Su hatirlaticisi", NotificationManager.IMPORTANCE_HIGH));
        }
    }

    private void tick() throws Exception {
        long now = System.currentTimeMillis();
        long dt = Math.min(15000, now - lastTick);
        lastTick = now;
        JSONObject cfg = new JSONObject(sp.getString("cfg", "{}"));
        JSONObject soc = cfg.optJSONObject("soc");
        JSONObject water = cfg.optJSONObject("water");
        boolean socOn = soc != null && soc.optBoolean("on", false);
        boolean waterOn = water != null && water.optBoolean("on", false);
        if (!socOn && !waterOn) {
            stopSelf();
            return;
        }
        if (socOn) {
            trackForeground(now);
            boolean ig = soc.optBoolean("ig", true);
            boolean tt = soc.optBoolean("tt", true);
            int limit = soc.optInt("lim", 60);
            boolean isSocial = (ig && fg.equals("com.instagram.android"))
                    || (tt && (fg.equals("com.zhiliaoapp.musically") || fg.equals("com.ss.android.ugc.trill")));
            long used = sp.getLong("used", 0);
            boolean locked = sp.getBoolean("locked", false);
            if (isSocial && !locked) {
                used += dt;
                sp.edit().putLong("used", used).apply();
                if (used >= limit * 60000L) {
                    locked = true;
                    sp.edit().putBoolean("locked", true).apply();
                }
            }
            if (isSocial && locked) {
                Intent i = new Intent(this, MainActivity.class);
                i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                i.putExtra("lock", true);
                startActivity(i);
            }
        }
        if (waterOn) {
            long next = sp.getLong("wnext", 0);
            int interval = water.optInt("int", 60);
            if (next == 0) {
                sp.edit().putLong("wnext", now + interval * 60000L).apply();
            } else if (now >= next) {
                Calendar c = Calendar.getInstance();
                int h = c.get(Calendar.HOUR_OF_DAY);
                sp.edit().putLong("wnext", now + interval * 60000L).apply();
                if (h >= 7 && h < 23) {
                    Notification.Builder b = builder(CH_WATER);
                    b.setContentTitle(cfg.optString("wt", "Su"));
                    b.setContentText(cfg.optString("wb", "Bir bardak su ic."));
                    b.setAutoCancel(true);
                    NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
                    nm.notify(2, b.build());
                }
            }
        }
    }

    private void trackForeground(long now) {
        UsageStatsManager usm = (UsageStatsManager) getSystemService(Context.USAGE_STATS_SERVICE);
        if (usm == null) {
            return;
        }
        UsageEvents events = usm.queryEvents(lastQuery, now);
        UsageEvents.Event e = new UsageEvents.Event();
        while (events.hasNextEvent()) {
            events.getNextEvent(e);
            int type = e.getEventType();
            if (type == UsageEvents.Event.MOVE_TO_FOREGROUND) {
                fg = e.getPackageName();
            } else if (type == UsageEvents.Event.MOVE_TO_BACKGROUND) {
                if (e.getPackageName().equals(fg)) {
                    fg = "";
                }
            }
        }
        lastQuery = now;
    }
}
