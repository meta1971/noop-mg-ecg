package com.noop.mgecg;

// FILE VERSION 0.128.0 (10 Dec 2026): the Asleep 'usual' (chip and dotted line) is worked out on the same nights, DailySphere.usualNights: the newest 14 in the 30 days before last night
//   (it was the OLDEST 14 stored nights for the chip, because HealthModel sorts the nights oldest first, and every stored night for the dotted line). Nothing else changes.
// FILE VERSION 0.125.0 (8 Dec 2026): NEW. Reads the phone's records into DailySphere.In (the daily Recovery sphere's input). load() is the Android part (the strap's asleep minutes and your markers from the
//   database; call off the main thread); fill() is the rest, a plain function of lists the Health screen already holds (HealthModel.Data), tested in DailyDataTest.
//   Still heart rate of a minute = a StressV3 minute that is quiet (4 steps or fewer, little arm work, not recovering from effort), not read at the walking correction, with at least MIN_HR_SEC seconds of heart rate:
//   a GUESS at 'still and pulse-locked' (no daytime HRV is used anywhere). An hour needs MIN_STILL_MIN such minutes. Your usual for a clock hour = the median over the earlier days (up to the 14 the stress window holds)
//   of that day's hour median, from at least one day (striped under HEART_USUAL_DAYS).

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.TimeZone;

final class DailyData {
    private DailyData() {}

    static final int MIN_STILL_MIN = 10;        // GUESS: still minutes an hour needs to give a heart rate
    static final int MIN_USUAL_DAYS = 3;        // days behind a 'so far today' usual
    static final int LOAD_MIN_DAYS = 5;         // closed days behind the load dotted line and the heavy hour
    static final int HEAVY_MIN_HOURS = 20;      // hours with load behind the heavy hour

    // ------------------------------------------------------------------ the phone
    /** Everything for the sphere from the Health screen's data plus the strap's asleep minutes and your markers (database reads: off the main thread). Never null. */
    static DailySphere.In load(Context c, HealthModel.Data d) {
        long now = System.currentTimeMillis() / 1000L;
        long a0 = DayLoad.shift(TodayModel.dayStartOf(now), -1);
        byte[] sleep = new byte[(int) ((now - a0) / 60L) + 2];
        List<DailySphere.Mark> marks = new ArrayList<>();
        try {
            SQLiteDatabase db = ActivityStore.db(c);
            String[] a = { String.valueOf(a0), String.valueOf(now + 60L) };
            Cursor q = db.rawQuery("SELECT (ts-" + a0 + ")/60, SUM(CASE WHEN state=2 THEN 1 ELSE 0 END), COUNT(*) FROM r18 WHERE ts >= ? AND ts < ? GROUP BY 1", a);
            try { while (q.moveToNext()) { int m = q.getInt(0); if (m < 0 || m >= sleep.length) continue; sleep[m] = (byte) (2 * q.getInt(1) >= q.getInt(2) ? 2 : 1); } } finally { q.close(); }
            q = db.rawQuery("SELECT (ts-" + a0 + ")/60, state FROM r18_min WHERE ts >= ? AND ts < ?", a);
            try { while (q.moveToNext()) { int m = q.getInt(0); if (m < 0 || m >= sleep.length || sleep[m] != 0) continue; sleep[m] = (byte) (q.getInt(1) == 2 ? 2 : 1); } } finally { q.close(); }
        } catch (Throwable ignored) { }
        try {
            Cursor q = DayLog.db(c).rawQuery("SELECT ms, text FROM events WHERE kind = 'marker' AND ms >= ? AND ms <= ? ORDER BY ms", new String[] { String.valueOf(a0 * 1000L), String.valueOf(now * 1000L) });
            try { while (q.moveToNext()) marks.add(new DailySphere.Mark(q.getLong(0) / 1000L, IntakeNotifier.labelOf(String.valueOf(q.getString(1))), LaneRingLayout.MID)); } finally { q.close(); }
        } catch (Throwable ignored) { }
        return fill(d, a0, now, TimeZone.getDefault(), sleep, marks);
    }

    // ------------------------------------------------------------------ pure
    /** d's lists into an In; sleep = per minute from a0 (0 no record, 1 awake, 2 asleep); marks = your markers (the ECG readings of d are added here). Every part that is missing stays empty. */
    static DailySphere.In fill(HealthModel.Data d, long a0, long now, TimeZone tz, byte[] sleep, List<DailySphere.Mark> marks) {
        DailySphere.In in = new DailySphere.In();
        in.tz = tz; in.a0 = a0; in.now = now; in.sleep = sleep == null ? new byte[0] : sleep;
        int mins = (int) ((now - a0) / 60L) + 2, hours = (int) ((now - a0) / 3600L) + 1;
        in.stress = new byte[mins]; in.stillHr = DailySphere.nan(hours); in.loadH = DailySphere.nan(hours);
        long ds = DailySphere.nextDay(a0, tz);                           // today's day start (04:00 local, also on a clock-change day)
        if (d == null) return in;
        in.marks.addAll(marks);
        for (HealthModel.Reading r : d.readings) { long t = r.timeMs / 1000L; if (t >= a0 && t <= now) in.marks.add(new DailySphere.Mark(t, "ECG reading" + (r.hr == null || "-".equals(r.hr) ? "" : ", " + r.hr + " bpm"), LaneRingLayout.PALE)); }
        minutes(d.stress3, in, a0, now, ds, tz);
        load(d, in, a0, now, ds);
        nights(d, in, a0, now, tz);
        sphere(d, in);
        chips(d, in, a0, now, ds, tz);
        days(d, in, a0, now, ds, tz);
        return in;
    }

    // minute records: still heart rate by hour (+ your usual by clock hour), stress minutes (+ the clock hours you usually have it)
    private static void minutes(StressV3.Result sr, DailySphere.In in, long a0, long now, long ds, TimeZone tz) {
        if (sr == null) return;
        // [day key][clock hour] -> list of still heart rates, and stress points; day key = floor((t - a0) / 86400) (negative = before the window)
        java.util.TreeMap<Integer, ArrayList<Float>[]> hrBy = new java.util.TreeMap<>();
        java.util.TreeMap<Integer, double[]> stBy = new java.util.TreeMap<>();
        java.util.TreeMap<Integer, int[]> stN = new java.util.TreeMap<>();
        ArrayList<Float>[] winHr = newLists(in.stillHr.length);
        for (StressV3.Minute m : sr.all) {
            long t = m.t; if (t > now) continue;
            boolean still = m.quiet() && !m.walkCorr && m.hrN >= StressV3.MIN_HR_SEC && !Float.isNaN(m.hr);
            if (t >= a0) {
                int i = (int) ((t - a0) / 60L), h = (int) ((t - a0) / 3600L);
                if (i >= 0 && i < in.stress.length && m.scored()) { int ln = StressV3.laneOf(m.score); in.stress[i] = (byte) (ln == 0 ? 3 : ln == 1 ? 2 : 1); }
                if (still && h >= 0 && h < winHr.length) winHr[h].add(m.hr);
            } else {
                int dk = (int) Math.floorDiv(t - a0, 86400L), ch = DailySphere.clockHour(t, tz);
                if (still) { ArrayList<Float>[] v = hrBy.get(dk); if (v == null) { v = newLists(24); hrBy.put(dk, v); } v[ch].add(m.hr); }
                if (m.scored()) {
                    double[] s = stBy.get(dk); int[] n = stN.get(dk);
                    if (s == null) { s = new double[24]; n = new int[24]; stBy.put(dk, s); stN.put(dk, n); }
                    int ln = StressV3.laneOf(m.score); n[ch]++; if (ln == 0) s[ch] += 1.0; else if (ln == 1) s[ch] += 0.5;
                }
            }
        }
        for (int h = 0; h < winHr.length; h++) if (winHr[h].size() >= MIN_STILL_MIN) in.stillHr[h] = med(winHr[h]);
        for (int ch = 0; ch < 24; ch++) {
            double[] v = new double[hrBy.size()]; int n = 0;
            for (ArrayList<Float>[] day : hrBy.values()) if (day[ch].size() >= MIN_STILL_MIN) v[n++] = med(day[ch]);
            if (n >= 1) { in.usualHr[ch] = DailySphere.median(v, n); in.usualHrDays[ch] = n; }
        }
        in.usualHeartHrs = DailySphere.bumpHours(in.usualHr);
        double[][] byDay = new double[stBy.size()][24]; int k = 0;
        for (java.util.Map.Entry<Integer, double[]> e : stBy.entrySet()) { Arrays.fill(byDay[k], Double.NaN); int[] n = stN.get(e.getKey()); for (int h = 0; h < 24; h++) if (n[h] >= 20) byDay[k][h] = e.getValue()[h]; k++; }
        in.usualStressHrs = DailySphere.busyHours(byDay, LOAD_MIN_DAYS);
        // chips: heart now, stress so far today against the same span of the earlier days
        for (int h = in.stillHr.length - 1; h >= 0; h--) if (!Double.isNaN(in.stillHr[h])) { in.heartNow = in.stillHr[h]; double u = in.usualHr[DailySphere.clockHour(a0 + h * 3600L, tz)]; in.heartUsualNow = Double.isNaN(u) ? Double.NaN : u; break; }
        int hi = 0, scoredToday = 0; for (StressV3.Minute m : sr.all) if (m.t >= ds && m.t <= now && m.scored()) { scoredToday++; if (StressV3.laneOf(m.score) == 0) hi++; }
        if (scoredToday > 0) in.stressHighMin = hi;
        double[] prev = new double[14]; int pn = 0; long span = now - ds;
        for (int dd = 1; dd <= 14; dd++) {
            long s0 = DailySphere.addDays(ds, tz, -dd), s1 = s0 + span; int sc = 0, hh = 0;
            for (StressV3.Minute m : sr.all) if (m.t >= s0 && m.t < s1 && m.scored()) { sc++; if (StressV3.laneOf(m.score) == 0) hh++; }
            if (sc >= Math.max(30, (int) (span / 60L / 3))) prev[pn++] = hh;
        }
        if (pn >= MIN_USUAL_DAYS) in.stressHighUsual = DailySphere.median(prev, pn);
    }

    @SuppressWarnings("unchecked")
    private static ArrayList<Float>[] newLists(int n) { ArrayList<Float>[] a = new ArrayList[n]; for (int i = 0; i < n; i++) a[i] = new ArrayList<Float>(); return a; }
    private static double med(List<Float> v) { double[] a = new double[v.size()]; for (int i = 0; i < a.length; i++) a[i] = v.get(i); return DailySphere.median(a, a.length); }

    // 0.155.0 LATEWAKE begin
    /** Today's figures belong to the day that began at 04:00 (ds): their own start is the LATER of waking and 04:00, so after a wake past 06:00 the sphere lost today's load, steps and effort. */
    static boolean sameDay155(TodayModel.Day y, long ds) { return y.dayStart > ds - 7200L && y.dayStart < ds + 82800L; }
    // 0.155.0 LATEWAKE end
    // load by hour: yesterday's closed day, today's effort hours; the heavy hour and the dotted line from the closed days
    private static void load(HealthModel.Data d, DailySphere.In in, long a0, long now, long ds) {
        List<double[]> hoursOfDays = new ArrayList<>();
        double[] all = new double[d.dayLoads.size() * 24 + 24]; int n = 0;
        for (DayLoad.Row r : d.dayLoads) {
            if (r.nRec <= 0 || r.loadH == null || r.loadH.length != 24) continue;
            if (Math.abs(r.day - a0) < 7200L) { for (int h = 0; h < 24 && h < in.loadH.length; h++) in.loadH[h] = r.loadH[h]; }
            double[] byClock = DailySphere.nan(24);
            for (int h = 0; h < 24; h++) { byClock[(4 + h) % 24] = r.loadH[h]; if (r.loadH[h] > 0) all[n++] = r.loadH[h]; }
            if (r.day < a0 - 7200L || r.day > a0 + 7200L) hoursOfDays.add(byClock);
        }
        // was: if (d.day != null && d.day.trimpHour != null && Math.abs(d.day.dayStart - ds) < 7200L)      // 0.155.0 LATEWAKE (was)
        if (d.day != null && d.day.trimpHour != null && sameDay155(d.day, ds))      // 0.155.0 LATEWAKE
            for (int h = 0, off = (int) ((ds - a0) / 3600L); h < 24 && off + h < in.loadH.length; h++) in.loadH[off + h] = d.day.trimpHour[h];
        if (n >= HEAVY_MIN_HOURS) in.loadHeavy = DailySphere.percentile(all, n, 0.90);
        in.usualLoadHrs = DailySphere.busyHours(hoursOfDays.toArray(new double[0][]), LOAD_MIN_DAYS);
    }

    // your usual bed and time in bed; last night's asleep time against your usual
    private static void nights(HealthModel.Data d, DailySphere.In in, long a0, long now, TimeZone tz) {
        List<TodayModel.NightStat> ns = new ArrayList<>();
        for (TodayModel.NightStat s : d.nights) if (!s.partial && s.bed > 0 && s.end > s.bed) ns.add(s);
        TodayModel.NightStat last = null;
        // was: for (TodayModel.NightStat s : ns) if (s.end > a0 + 12 * 3600L && !Double.isNaN(s.tstH) && (last == null || s.end > last.end)) last = s;      // 0.155.0 PARTNIGHT (was)
        for (TodayModel.NightStat s : d.nights) if (s.bed > 0 && s.end > s.bed && s.end > a0 + 12 * 3600L && !Double.isNaN(s.tstH) && (last == null || s.end > last.end)) last = s;      // 0.155.0 PARTNIGHT
        // 0.128.0: ONE set of nights for the chip's usual and the dotted line (DailySphere.usualNights: the newest 14 in the 30 days before last night's bed, or before now when there is no
        // last night), from the nights that can serve both (a time asleep, 16 h in bed or less); the list is sorted oldest first, so it must not be cut at its first 14 (0.125.0 did).
        List<TodayModel.NightStat> ok = new ArrayList<>();
        for (TodayModel.NightStat s : ns) if (s != last && !Double.isNaN(s.tstH) && s.end - s.bed <= 16 * 3600L) ok.add(s);
        long[] okBed = new long[ok.size()];
        for (int i = 0; i < ok.size(); i++) okBed[i] = ok.get(i).bed;
        int[] pick = DailySphere.usualNights(okBed, ok.size(), last != null ? last.bed : now);
        long[] bed = new long[pick.length], end = new long[pick.length]; double[] u = new double[pick.length];
        for (int j = 0; j < pick.length; j++) { TodayModel.NightStat s = ok.get(pick[j]); bed[j] = s.bed; end[j] = s.end; u[j] = s.tstH * 60.0; }
        long[] w = DailySphere.usualSleepWindow(bed, end, pick.length, tz);
        in.usualBedAfterNoon = w[0]; in.usualSleepLen = w[1];
        if (last == null) return;
        in.asleepMin = last.tstH * 60.0;
        if (pick.length >= MIN_USUAL_DAYS) in.usualAsleepMin = DailySphere.median(u, pick.length);
    }

    // the sphere's two halves: the Recovery and Fatigue rings the screen already has
    private static void sphere(HealthModel.Data d, DailySphere.In in) {
        LaneRingLayout.Model r = d.rings[0], f = d.rings[5];
        if (r != null && !"—".equals(r.big)) { in.recScored = true; in.recBig = r.big; in.recSub = r.sub; in.recFrac = r.frac; in.recCol = r.col; }
        if (f != null && !"—".equals(f.big)) { in.fatScored = true; in.fatBig = f.big; in.fatSub = f.sub; in.fatFrac = f.frac; in.fatCol = f.col; }
    }

    // load so far today against your usual by this time of day
    private static void chips(HealthModel.Data d, DailySphere.In in, long a0, long now, long ds, TimeZone tz) {
        // was: if (d.day == null || d.day.trimpHour == null || Math.abs(d.day.dayStart - ds) >= 7200L) return;      // 0.155.0 LATEWAKE (was)
        if (d.day == null || d.day.trimpHour == null || !sameDay155(d.day, ds)) return;      // 0.155.0 LATEWAKE
        int hNow = (int) Math.max(0, Math.min(23, (now - ds) / 3600L));
        double so = 0; for (int h = 0; h <= hNow; h++) so += d.day.trimpHour[h];
        if (so > 0) in.loadSoFar = so;
        double[] u = new double[d.dayLoads.size()]; int k = 0;
        for (DayLoad.Row r : d.dayLoads) {
            if (r.nRec <= 0 || r.loadH == null || r.loadH.length != 24 || r.day >= ds - 7200L) continue;
            // was: double s = 0; for (int h = 0; h <= hNow; h++) s += r.loadH[h]; u[k++] = s;      // 0.155.0 SAMEHOUR (was)
            double s = 0; for (int h = 0; h <= hNow; h++) s += r.loadH[h] * (h < hNow ? 1.0 : Math.min(1.0, Math.max(0L, now - ds - hNow * 3600L) / 3600.0)); u[k++] = s;      // 0.155.0 SAMEHOUR
        }
        if (k >= MIN_USUAL_DAYS) in.loadUsualSoFar = DailySphere.median(u, k);
    }

    // Z: yesterday and today side by side
    private static void days(HealthModel.Data d, DailySphere.In in, long a0, long now, long ds, TimeZone tz) {
        in.dayA.label = "Yesterday"; in.dayB.label = "Today";
        for (DayLoad.Row r : d.dayLoads) if (Math.abs(r.day - a0) < 7200L) { in.dayA.steps = r.steps; in.dayA.effort = r.effort; in.dayA.stress = r.stressMean; }
        // was: if (d.day != null && Math.abs(d.day.dayStart - ds) < 7200L) { in.dayB.steps = d.day.steps; in.dayB.effort = d.day.effort; }      // 0.155.0 LATEWAKE (was)
        if (d.day != null && sameDay155(d.day, ds)) { in.dayB.steps = d.day.steps; in.dayB.effort = d.day.effort; }      // 0.155.0 LATEWAKE
        if (d.stress3 != null) {
            double s = 0; int n = 0;
            for (StressV3.Minute m : d.stress3.all) if (m.t >= ds && m.t <= now && m.scored()) { s += m.score; n++; }
            if (n >= StressV3.MIN_TODAY_MIN) in.dayB.stress = s / n;
        }
        int h24 = Math.min(24, in.stillHr.length);
        in.dayA.stillHr = medOf(in.stillHr, 0, h24); in.dayB.stillHr = medOf(in.stillHr, 24, in.stillHr.length);
        int ea = 0, eb = 0, any = 0;
        for (HealthModel.Reading r : d.readings) { long t = r.timeMs / 1000L; if (t >= a0 && t < ds) ea++; else if (t >= ds && t <= now) eb++; }
        in.dayA.ecg = ea; in.dayB.ecg = eb;
    }

    private static double medOf(double[] v, int from, int to) {
        double[] b = new double[Math.max(0, to - from)]; int n = 0;
        for (int i = from; i < to && i < v.length; i++) if (!Double.isNaN(v[i])) b[n++] = v[i];
        return DailySphere.median(b, n);
    }
}
