package app.riseon;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.Calendar;

public class Alarms {
    static PendingIntent pi(Context c, int code, String kind) {
        Intent i = new Intent(c, AlarmReceiver.class);
        i.setAction("app.riseon." + kind + code);
        i.putExtra("kind", kind);
        i.putExtra("slot", code);
        return PendingIntent.getBroadcast(c, code, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    static long next(int h, int m, boolean[] days) {
        Calendar now = Calendar.getInstance();
        for (int d = 0; d < 8; d++) {
            Calendar t = Calendar.getInstance();
            t.add(Calendar.DAY_OF_YEAR, d);
            t.set(Calendar.HOUR_OF_DAY, h);
            t.set(Calendar.MINUTE, m);
            t.set(Calendar.SECOND, 0);
            t.set(Calendar.MILLISECOND, 0);
            if (t.getTimeInMillis() <= now.getTimeInMillis() + 1000) continue;
            int idx = (t.get(Calendar.DAY_OF_WEEK) + 5) % 7;
            if (days == null || (idx < days.length && days[idx])) return t.getTimeInMillis();
        }
        return -1;
    }

    static void reschedule(Context c) {
        try {
            SharedPreferences sp = c.getSharedPreferences("rise", Context.MODE_PRIVATE);
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            for (int i = 0; i < 4; i++) am.cancel(pi(c, i, i == 0 ? "alarm" : "remind"));
            String s = sp.getString("alarmcfg", null);
            if (s == null) return;
            JSONObject o = new JSONObject(s);
            if (o.optBoolean("on")) {
                JSONArray da = o.optJSONArray("days");
                boolean[] days = new boolean[7];
                for (int i = 0; i < 7; i++) days[i] = da != null && da.optBoolean(i);
                long t = next(o.optInt("h"), o.optInt("m"), days);
                if (t > 0) {
                    Intent show = new Intent(c, MainActivity.class);
                    PendingIntent sh = PendingIntent.getActivity(c, 9, show, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
                    am.setAlarmClock(new AlarmManager.AlarmClockInfo(t, sh), pi(c, 0, "alarm"));
                }
            }
            if (o.optBoolean("rem", true)) {
                int[][] slots = {{10, 0}, {15, 0}, {19, 30}};
                for (int i = 0; i < 3; i++) {
                    long t = next(slots[i][0], slots[i][1], null);
                    if (t > 0) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, pi(c, i + 1, "remind"));
                }
            }
        } catch (Exception e) {
        }
    }
}
