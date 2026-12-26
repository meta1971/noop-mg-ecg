package com.noop.mgecg;

// FILE VERSION 0.151.0 (23 Dec 2026): (GUESS) tick() also runs GuessStore.tick (the sealed guess) on its thread.
// FILE VERSION 0.128.0 (10 Dec 2026): the morning summary opens the Recovery page (the daily sphere; extra NavRules.EXTRA_RING); the strap-battery note opens Today as before. Request codes and flags unchanged.
// FILE VERSION 0.123.0 (RINGBUILD, 7 Dec 2026): the recovery line counts the nights Recovery v2 needs (TodayModel.recoveryNeeds).
// FILE VERSION 0.122.0 (7 Dec 2026): (B122-N1, AUD-TRENDS F9) the morning summary waits for the final wake: the night's end (its last 10-min sleep run) and then 20 minutes of
//   records with no SLEEP second (morningDue); a night already announced that grows by more than 20 minutes (back to sleep) updates the same notification. Was: the first
//   10 minutes awake after 05:00, and a 4-h guard that then blocked the real wake-up.
// FILE VERSION 0.56.0 (14 Nov 2026): tick() also runs AlertWatch.tick (Heart Watch) on its thread.
// FILE VERSION 0.12.0 (26 Oct): the daily notifications: a morning summary once a night, and a strap-battery alert. Research only.

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;

import java.util.Calendar;
import java.util.Locale;

/**
 * Two things a daily strap app should do without being opened. Called from the day-logger tick; does its work on its own thread and
 * at most once every ten minutes.
 *  - MORNING SUMMARY: once per night, after the final wake (0.122.0: the night's end and then 20 minutes of records with no SLEEP second), between 05:00 and 14:00 local
 *    time and only for a night of three hours or more: recovery, sleep against the goal, lowest five-minute heart rate and the plan; updated once more if he goes back to sleep.
 *  - BATTERY: when the strap reports 15% or less, once, until it has been charged above 30% again.
 * Both can be switched off in the You tab. Estimates, not a medical record.
 */
final class Daily {
    private Daily() {}

    static final String CHANNEL = "daily";
    static final int ID_MORNING = 4201, ID_BATTERY = 4202;
    static final String PREFS = "today";                       // the same file the You tab writes to
    private static long lastRunMs = 0L;

    static void tick(final Context c) {
        long now = System.currentTimeMillis();
        synchronized (Daily.class) {
            if (now - lastRunMs < 10L * 60L * 1000L) return;
            lastRunMs = now;
        }
        final Context app = c.getApplicationContext();
        new Thread(new Runnable() {
            @Override public void run() {
                try { morning(app); } catch (Throwable ignored) { }
                try { battery(app); } catch (Throwable ignored) { }
                try { AlertWatch.tick(app); } catch (Throwable ignored) { }      // 0.56.0: Heart Watch (night signs, heart rate at rest)
                try { GuessStore.tick(app); } catch (Throwable ignored) { }      // 0.151.0 GUESS: seals the evening guess after 18:00, opens it in the morning
            }
        }, "daily").start();
    }

    private static SharedPreferences sp(Context c) { return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE); }

    // ------------------------------------------------------------------ morning summary
    private static void morning(Context c) {
        SharedPreferences p = sp(c);
        if (!p.getBoolean("n_morning", true)) return;
        long now = System.currentTimeMillis(), nowSec = now / 1000L;
        if (now < p.getLong("morning_retry_ms", 0L)) return;
        Calendar cal = Calendar.getInstance();
        int hour = cal.get(Calendar.HOUR_OF_DAY);
        if (hour < 5 || hour >= 14) return;
        long lastSleep = 0L, newest = 0L;
        Cursor q = DayLog.db(c).rawQuery("SELECT MAX(ts) FROM r18 WHERE state = 2", null);
        try { if (q.moveToFirst()) lastSleep = q.getLong(0); } finally { q.close(); }
        q = DayLog.db(c).rawQuery("SELECT MAX(ts) FROM r18", null);
        try { if (q.moveToFirst()) newest = q.getLong(0); } finally { q.close(); }
        // 0.122.0 (F9): the records (not the phone's clock: a pull lags up to 30 min) must show 20 minutes after the last SLEEP second
        if (lastSleep <= 0L || newest - lastSleep < FINAL_WAKE_S || nowSec - lastSleep > 12L * 3600L) return;
        if (lastSleep == p.getLong("morning_seen_sleep", 0L)) return;                       // this last sleep second was judged already
        int maxHr = p.getInt("maxhr", 167);
        double goal = p.getFloat("goal", 8.0f);
        TodayModel.Day d = DayLog.today(c, maxHr, goal);
        SleepNight.Night n = d == null ? null : d.night;
        if (n == null || n.tstH < 3.0 || n.endTs <= 0L || nowSec - n.endTs > 12L * 3600L) {
            p.edit().putLong("morning_retry_ms", now + 30L * 60L * 1000L).apply();
            return;
        }
        long postedEnd = p.getLong("morning_end", 0L);
        if (postedEnd == 0L) postedEnd = p.getLong("morning_last_sleep", 0L);              // announced by 0.121.0 or earlier (the last SLEEP second then)
        int due = morningDue(newest, lastSleep, n, postedEnd);
        p.edit().putLong("morning_seen_sleep", lastSleep).apply();
        if (due == 0) return;
        post(c, ID_MORNING, "Morning summary", summaryText(d, goal));                       // a second post (due 2) replaces the first: same id
        p.edit().putLong("morning_end", n.endTs).putLong("morning_last_sleep", lastSleep).apply();
    }

    /** 0.122.0 (F9): 20 minutes of records with no SLEEP second after the night's end = the final wake. */
    static final long FINAL_WAKE_S = 1200L;

    /** 0.122.0 (F9): 0 = not yet / nothing new, 1 = announce the night, 2 = announce it again (the announced night grew by more than FINAL_WAKE_S: he went back to sleep).
     *  newestTs = the newest record, lastSleepTs = the newest SLEEP second, n = the latest night (DayLog.today), postedEnd = the end of the night announced last (0 = none). Pure. */
    static int morningDue(long newestTs, long lastSleepTs, SleepNight.Night n, long postedEnd) {
        if (n == null || n.tstH < 3.0 || n.endTs <= 0L) return 0;
        if (newestTs - Math.max(n.endTs, lastSleepTs) < FINAL_WAKE_S) return 0;          // asleep, or not 20 minutes of records awake after the final wake
        if (postedEnd <= 0L || n.bedTs > postedEnd) return 1;                               // a night not announced yet (nights do not overlap)
        return n.endTs > postedEnd + FINAL_WAKE_S ? 2 : 0;                                  // the announced night: again only when it grew
    }

    /** One short block of text: recovery, sleep, lowest heart rate, HRV, and the plan. Pure, so it can be tested off the phone. */
    static String summaryText(TodayModel.Day d, double goalH) {
        SleepNight.Night n = d.night;
        StringBuilder s = new StringBuilder();
        if (Double.isNaN(d.recovery)) s.append("Recovery shows after ").append(TodayModel.recoveryNeeds()).append(" nights (").append(d.baselineNights).append(" so far). ");
        else s.append("Recovery ").append(Math.round(d.recovery)).append("%. ");
        // was: s.append("Slept ").append(HealthModel.hm(n.tstH)).append(" (goal ").append(Math.round(goalH)).append(" h).");      // 0.155.0 GOALHALF (was)
        s.append("Slept ").append(HealthModel.hm(n.tstH)).append(" (goal ").append(String.format(Locale.UK, goalH == Math.rint(goalH) ? "%.0f" : "%.1f", goalH)).append(" h).");      // 0.155.0 GOALHALF
        if (n.partial) s.append(' ').append(SleepNight.partialNote(n));                    // 0.122.0 (F5)
        if (!Double.isNaN(n.hrLow5)) s.append(" Lowest five-minute heart rate ").append(Math.round(n.hrLow5)).append(".");
        if (!Double.isNaN(n.rmssd) && n.rmssd > 0) s.append(" HRV ").append(Math.round(n.rmssd)).append(" ms (optical).");
        s.append("\n").append(DailyViews.plan(d.recovery));
        return s.toString();
    }

    // ------------------------------------------------------------------ strap battery
    private static void battery(Context c) {
        SharedPreferences p = sp(c);
        if (!p.getBoolean("n_battery", true)) return;
        int pct = -1;
        long at = 0L;
        Cursor q = DayLog.db(c).rawQuery("SELECT text, ms FROM events WHERE kind = 'battery' ORDER BY id DESC LIMIT 1", null);
        try { if (q.moveToFirst()) { try { pct = Integer.parseInt(q.getString(0).trim()); } catch (Exception ignored) { } at = q.getLong(1); } } finally { q.close(); }
        long now = System.currentTimeMillis();
        if (pct < 0 || now - at > 3L * 3600L * 1000L) return;                       // no recent reading: say nothing
        if (pct >= 30) { if (p.getBoolean("bat_alerted", false)) p.edit().putBoolean("bat_alerted", false).apply(); return; }
        if (pct <= 15 && !p.getBoolean("bat_alerted", false)) {
            post(c, ID_BATTERY, "Strap battery " + pct + "%", "Charge the strap soon so the all-day log carries on without a gap.");
            p.edit().putBoolean("bat_alerted", true).apply();
        }
    }

    // ------------------------------------------------------------------ notification
    private static void post(Context c, int id, String title, String text) {
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            if (nm.getNotificationChannel(CHANNEL) == null) {
                NotificationChannel ch = new NotificationChannel(CHANNEL, "Daily summary and strap", NotificationManager.IMPORTANCE_DEFAULT);
                ch.setDescription("Your morning numbers and a low strap-battery warning");
                nm.createNotificationChannel(ch);
            }
            Intent open = new Intent(c, HealthActivity.class).setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            int ring = NavRules.ringForNotice(id); if (ring >= 0) open.putExtra(NavRules.EXTRA_RING, ring);      // 0.128.0: morning summary = the Recovery page; battery = Today
            PendingIntent pi = PendingIntent.getActivity(c, id, open, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            Notification n = new Notification.Builder(c, CHANNEL)
                    .setSmallIcon(android.R.drawable.ic_menu_info_details)
                    .setContentTitle(title)
                    .setContentText(text.indexOf('\n') > 0 ? text.substring(0, text.indexOf('\n')) : text)
                    .setStyle(new Notification.BigTextStyle().bigText(text))
                    .setContentIntent(pi)
                    .setAutoCancel(true)
                    .build();
            nm.notify(id, n);
        } catch (Throwable ignored) { }
    }
}
