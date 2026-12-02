package app.riseon;

import android.app.Notification;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.os.VibrationEffect;
import android.os.Vibrator;

/** Alarm calarken uygulama kapali olsa bile surekli ses + titresim (on plan servisi). */
public class RingService extends Service {
    static volatile boolean ringing = false;
    private MediaPlayer mp;
    private Vibrator vib;
    private PowerManager.WakeLock wl;
    private final Handler h = new Handler(Looper.getMainLooper());
    private final Runnable auto = new Runnable() {
        public void run() { stopSelf(); }
    };

    static void start(Context c) {
        Intent i = new Intent(c, RingService.class);
        if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i);
        else c.startService(i);
    }

    static void stop(Context c) {
        c.stopService(new Intent(c, RingService.class));
    }

    @Override
    public int onStartCommand(Intent in, int flags, int id) {
        AlarmReceiver.channels(this);
        Intent open = new Intent(this, MainActivity.class);
        open.putExtra("alarm", true);
        open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(this, 11, open, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Notification n = AlarmReceiver.builder(this, "riseon_ring")
                .setSmallIcon(getApplicationInfo().icon)
                .setContentTitle("RiseOn alarm")
                .setContentText("Kalk! Görevini yap, alarm kapansın.")
                .setCategory(Notification.CATEGORY_ALARM)
                .setPriority(Notification.PRIORITY_MAX)
                .setOngoing(true)
                .setFullScreenIntent(pi, true)
                .setContentIntent(pi)
                .build();
        try {
            if (Build.VERSION.SDK_INT >= 29) startForeground(1001, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
            else startForeground(1001, n);
        } catch (Exception e) {
            AlarmReceiver.log(this, "startForeground hata: " + e);
            stopSelf();
            return START_NOT_STICKY;
        }
        if (ringing) return START_NOT_STICKY;
        ringing = true;
        try {
            PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
            wl = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "riseon:ring");
            wl.acquire(11 * 60 * 1000L);
        } catch (Exception e) {
        }
        try {
            Uri u = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
            if (u == null) u = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE);
            mp = new MediaPlayer();
            mp.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build());
            mp.setDataSource(this, u);
            mp.setLooping(true);
            mp.setVolume(1f, 1f);
            mp.prepare();
            mp.start();
            AlarmReceiver.log(this, "çalıyor");
        } catch (Exception e) {
            AlarmReceiver.log(this, "ses hata: " + e);
        }
        try {
            vib = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
            long[] pat = {0, 600, 400, 600, 400, 1000, 800};
            if (Build.VERSION.SDK_INT >= 26) vib.vibrate(VibrationEffect.createWaveform(pat, 0));
            else vib.vibrate(pat, 0);
        } catch (Exception e) {
        }
        h.postDelayed(auto, 10 * 60 * 1000L);
        return START_NOT_STICKY;
    }

    @Override
    public void onDestroy() {
        ringing = false;
        h.removeCallbacks(auto);
        try { if (mp != null) { mp.stop(); mp.release(); } } catch (Exception e) {}
        try { if (vib != null) vib.cancel(); } catch (Exception e) {}
        try { if (wl != null && wl.isHeld()) wl.release(); } catch (Exception e) {}
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent i) { return null; }
}
