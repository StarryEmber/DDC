package com.dsh.monthcard;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

import java.util.Calendar;

public class Alarms {

    private static final int REQ = 2001;

    private static PendingIntent pi(Context c) {
        Intent i = new Intent(c, RemindReceiver.class);
        i.setAction("com.dsh.monthcard.REMIND");
        return PendingIntent.getBroadcast(c, REQ, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    public static void schedule(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        PendingIntent p = pi(c);
        am.cancel(p);
        long at = next(c);
        try {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p);
        } catch (Exception e) {
            am.set(AlarmManager.RTC_WAKEUP, at, p);
        }
    }

    public static void test(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        PendingIntent p = pi(c);
        am.cancel(p);
        long at = System.currentTimeMillis() + 2000L;
        try {
            am.setExact(AlarmManager.RTC_WAKEUP, at, p);
        } catch (Exception e) {
            am.set(AlarmManager.RTC_WAKEUP, at, p);
        }
    }

    public static long next(Context c) {
        Store s = new Store(c);
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, s.hour());
        cal.set(Calendar.MINUTE, s.minute());
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        if (cal.getTimeInMillis() <= System.currentTimeMillis() + 1000L) {
            cal.add(Calendar.DAY_OF_YEAR, 1);
        }
        return cal.getTimeInMillis();
    }
}
