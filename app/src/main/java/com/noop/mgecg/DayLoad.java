package com.noop.mgecg;

// FILE VERSION 0.151.1 (23 Dec 2026): (DATAFIX) active minutes are read again when the Activity rule changed (row otherwise unchanged); a day without any record is not 'missing'; the export starts its first day at 04:00 (exportDay0, addNights).
// FILE VERSION 0.145.0 (17 Dec 2026): (EFFORT) the day-load history uses Today's new effort rule with the trust split (TodayModel.minuteLoad2: heart-rate zones from seconds with the pulse lock held, motion-only minutes zoned from movement where the lock is lost): EFFORT_RULE 1 -> 2, so every stored day of the last 56 that is still held second by second is worked out again once by the existing redo path (values change on purpose, his word 17 Dec 19:47); computeFromDb reads each second's lock bytes (108-109) and dyn_g (41-44) from the stored record (substr of rec; read only, no table or column change). The export pass above (EXPORTFIX's mg_day_load.csv columns, the same rule as MG_days.py 1.0) is unchanged; its history_effort / history_trimp columns carry the stored rows (rule 2).
// FILE VERSION 0.123.0 (RINGBUILD, 7 Dec 2026): EXTENDED, on EXPORTFIX's class (everything above the line '===== RINGBUILD' is EXPORTFIX's, unchanged). THE DAY-LOAD HISTORY (Ame 7 Dec 21:51: "Keep a day load history then."). One row per local 04:00-to-04:00 day in table
//   day_load of daylog.db: effort (walking-corrected, TodayModel.minuteLoad: the SAME rule as Today's effort, from the later of waking and 04:00), its load per hour from 04:00,
//   zone minutes, walking-corrected minutes, steps (the app's one step rule; the strap's counter beside it), active minutes (the Activity screen's detector, its day cache),
//   hours logged, the waking time used, the day's stress mean and scored minutes (from the stress model in use, through FatigueV2.DayStress), and the version of each rule.
//   WHEN: a day is written once it has closed (the newest record is past its 04:00 end); the last 7 closed days are written again if records arrived inside them later (a record
//   count per day). FIRST RUN: the closed days of the last BACKFILL_DAYS (56, Fatigue v2's load span) still held second by second (r18; the Activity screen keeps 60 days by default)
//   are back-filled once from the stored records, on its own 'dayload' thread, never on the UI thread; a day with only minute rows (compacted) is not back-filled (src says so).
//   A row's stress mean is filled when the stress model has that day (stress v3 keeps 14 days; older back-filled days have none). Fatigue v2's 'this week vs the month' reads it;
//   Recovery v2 shows the day before's effort and stress from it (shown, not counted). Exported in EXPORTFIX's mg_day_load.csv: its columns first, then EXT_HEADER (exportCsv). Estimates, no ground truth.
// Pure parts (compute, rows, csv text) need no Android; the database parts are marked.
// FILE VERSION 0.123.0 (8 Dec 2026): NEW (EXPORTFIX). mg_day_load.csv of the export preset 'For analysis': one row per local 04:00 day with TodayModel's effort and steps
//   rules, worked out in the same pass over the per-second records as mg_r18_minutes.csv. Same columns, rules and rounding as MG_days.py 1.0's mg_day_load.csv
//   (the Termux script that reads the daily backup), so the two files can be read by the same model code.

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;

/**
 * Per 04:00 day (TodayModel.dayStartOf): effort minutes, zones, trimp and effort as TodayModel.compute counts them (minutes from the later of 04:00 and the end of the
 * night that ends in the day, 20 or more heart rates over 30 a minute, their median, minus 24 bpm in minutes of 100 or more steps, zones of the maximum heart rate), steps by
 * MgCalibrations' one step rule (MinuteSteps: one second apart, a rise of 11 or less, minutes of 30 or more records; corrected = Helio-equivalent), walk / run minutes
 * (activity class seconds / 60). APPROXIMATED (not TodayModel figures): still / moving minutes (minutes with 30+ records whose mean accel step @41 is under / at least 0.03 g,
 * ActivityDetector's still level) and the night chosen for a day (the first night that ends within 20 h after 04:00). Pure: fed in time order, tested off the phone.
 */
final class DayLoad {
    static final String HEADER = "day,day_start_local,day_start_unix,count_from_unix,day_end_unix,logged_h,steps_raw,steps,walk_min,run_min,still_min,moving_min,"
            + "hr_mean,hr_min_1min,hr_max_1min,effort_minutes,zone0_min,zone1_min,zone2_min,zone3_min,zone4_min,zone5_min,walk_corrected_min,trimp,effort,"
            + "max_hr,max_hr_rule,night_end_unix,asleep_h";
    static final double STILL_G = 0.03;
    static final long NIGHT_WINDOW_S = 20L * 3600L;

    private final long[] nightEnd; private final double[] nightAsleep;
    private final int maxHr; private final String maxHrRule;
    private final List<String> rows = new ArrayList<>();
    private final SimpleDateFormat dayF = new SimpleDateFormat("yyyy-MM-dd", Locale.US), minF = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US);
    private long prevT = -1, prevS, lastT;
    private Day day;

    /** nights: {wake unix, asleep hours} of the export's nights (any order). */
    DayLoad(List<double[]> nights, int maxHr, String maxHrRule) {
        double[][] n = nights.toArray(new double[0][]);
        Arrays.sort(n, new java.util.Comparator<double[]>() { @Override public int compare(double[] a, double[] b) { return Double.compare(a[0], b[0]); } });
        nightEnd = new long[n.length]; nightAsleep = new double[n.length];
        for (int i = 0; i < n.length; i++) { nightEnd[i] = (long) n[i][0]; nightAsleep[i] = n[i][1]; }
        this.maxHr = maxHr; this.maxHrRule = maxHrRule;
    }

    private final class Day {
        final long d0, d1, cf, nightEndTs; final double asleepH;
        long logged, walk, run, hrSum, hrN; int[] zone = new int[6]; int trimp, walkCorr, mins, still, moving; double raw, cor, hr1Min = Double.NaN, hr1Max = Double.NaN;
        long bucket = Long.MIN_VALUE; double[] bHr = new double[60]; int bHrN, bSteps, bN; double bDyn; int bDn;
        Day(long d0, long d1, long cf, long ne, double ah) { this.d0 = d0; this.d1 = d1; this.cf = cf; this.nightEndTs = ne; this.asleepH = ah; }

        void closeBucket() {
            if (bucket == Long.MIN_VALUE) return;
            if (bHrN >= 20) {
                double med = TodayModel.median(bHr, bHrN);
                int sm = bSteps;
                if (sm >= MgCalibrations.WALK_SPM) walkCorr++;
                int z = TodayModel.zoneOf(MgCalibrations.walkHr(med, sm), maxHr);
                zone[z]++; trimp += z; mins++;
                if (Double.isNaN(hr1Min) || med < hr1Min) hr1Min = med;
                if (Double.isNaN(hr1Max) || med > hr1Max) hr1Max = med;
            }
            if (bN >= MgCalibrations.MIN_MINUTE_RECORDS) {
                raw += bSteps; cor += MgCalibrations.corrected(bSteps);
                if (bDn > 0) { if (bDyn / bDn < STILL_G) still++; else moving++; }
            }
            bucket = Long.MIN_VALUE; bHrN = 0; bSteps = 0; bN = 0; bDyn = 0; bDn = 0;
        }

        String row(long lastTs) {
            closeBucket();
            long end = Math.min(d1, lastTs + 1);
            double eff = 21.0 * (1.0 - Math.exp(-Math.max(0, trimp) / 150.0));
            StringBuilder b = new StringBuilder(220);
            b.append(dayF.format(new Date(d0 * 1000L))).append(',').append(minF.format(new Date(d0 * 1000L))).append(',').append(d0).append(',').append(cf).append(',').append(end).append(',')
             .append(SummaryExport.Rows.num(logged / 3600.0, 2)).append(',').append(Math.round(raw)).append(',').append(Math.round(cor)).append(',').append(walk / 60).append(',').append(run / 60).append(',')
             .append(still).append(',').append(moving).append(',').append(hrN > 0 ? SummaryExport.Rows.num((double) hrSum / hrN, 1) : "").append(',')
             .append(SummaryExport.Rows.num(hr1Min, 1)).append(',').append(SummaryExport.Rows.num(hr1Max, 1)).append(',').append(mins);
            for (int z : zone) b.append(',').append(z);
            b.append(',').append(walkCorr).append(',').append(trimp).append(',').append(SummaryExport.Rows.num(eff, 1)).append(',').append(maxHr).append(',').append(SummaryExport.Rows.q(maxHrRule)).append(',')
             .append(nightEndTs > 0 ? String.valueOf(nightEndTs) : "").append(',').append(nightEndTs > 0 ? SummaryExport.Rows.num(asleepH, 2) : "");
            return b.toString();
        }
    }

    /** The first local 04:00 after d0 (TodayModel.dayStartOf of a time in the next day; DST-safe). */
    static long nextDay(long d0) { return TodayModel.dayStartOf(d0 + 86400L + 3 * 3600L); }

    /** One per-second record (time order): heart rate (0 = none), the strap's step counter, activity class, accel step @41 (g, NaN = none). */
    void add(long ts, int hr, int steps, int act, double dyn) {
        if (day == null || ts >= day.d1 || ts < day.d0) {
            if (day != null) rows.add(day.row(lastT));
            long d0 = TodayModel.dayStartOf(ts), d1 = nextDay(d0), cf = d0, ne = 0; double ah = Double.NaN;
            int k = Arrays.binarySearch(nightEnd, d0 + 1);                        // the first night that ends after 04:00
            if (k < 0) k = -k - 1;
            if (k < nightEnd.length && nightEnd[k] < d0 + NIGHT_WINDOW_S) { cf = nightEnd[k]; ne = nightEnd[k]; ah = nightAsleep[k]; }
            day = new Day(d0, d1, cf, ne, ah);
        }
        lastT = ts;
        day.logged++;
        int dlt = MgCalibrations.stepDelta(prevT, prevS, ts, steps);
        prevT = ts; prevS = steps;
        if (ts < day.cf) return;
        long b = (ts - day.cf) / 60L;
        if (b != day.bucket) { day.closeBucket(); day.bucket = b; }
        day.bN++; day.bSteps += dlt;
        if (hr > 30) { if (day.bHrN < 60) day.bHr[day.bHrN++] = hr; day.hrSum += hr; day.hrN++; }
        if (act == 1) day.walk++; else if (act == 2) day.run++;
        if (!Double.isNaN(dyn)) { day.bDyn += dyn; day.bDn++; }
    }

    /** The rows so far plus the open day (to the newest record). */
    List<String> finish() {
        List<String> out = new ArrayList<>(rows);
        if (day != null) out.add(day.row(lastT));
        return out;
    }

    // ===================================================================== RINGBUILD: the persisted day-load history (table day_load), on top of EXPORTFIX's export pass above


    /** Rule versions written with each row: a row made with another version is worked out again. */
    // was: static final int EFFORT_RULE = 1;        // TodayModel.minuteLoad = 0.122.0 (B122-R): walking-corrected minute zones, Edwards weights, from the later of waking and 04:00      // 0.145.0 EFFORT (was)
    static final int EFFORT_RULE = 2;      // 0.145.0 EFFORT: 2 = TodayModel.minuteLoad2 (0.145.0): heart-rate zones from lock-held seconds, motion-only minutes where the lock is lost; 1 = minuteLoad (0.122.0)
    static final int STEPS_RULE = 1;         // MgCalibrations.MinuteSteps (0.122.0, the app's one step rule)
    static int stressRule() { return RingRules.STRESS_V3 ? StressV3.VERSION : StressModel.RULE; }
    static String activeRule() { return "detector cache " + ActivityStore.CACHE_VERSION; }
    static final int BACKFILL_DAYS = FatigueV2.LOAD_SPAN_DAYS;      // 56
    static final int RECHECK_DAYS = 7;

    static final String SQL_CREATE = "CREATE TABLE IF NOT EXISTS day_load (day INTEGER PRIMARY KEY, effort REAL, trimp REAL, load_h TEXT, zone_min TEXT, walk_corr_min INTEGER, "
            + "steps INTEGER, steps_raw INTEGER, active_min INTEGER, logged_h REAL, wake_ts INTEGER, stress_mean REAL, stress_min INTEGER, n_rec INTEGER, "
            + "effort_rule INTEGER, steps_rule INTEGER, active_rule TEXT, stress_rule INTEGER, src TEXT, made_ms INTEGER)";

    /** One day. day = unix seconds of its local 04:00. */
    static final class Row {
        long day, wakeTs; double effort = Double.NaN, trimp, loggedH = Double.NaN, stressMean = Double.NaN;
        double[] loadH = new double[24]; int[] zoneMin = new int[6];
        int walkCorrMin, steps, stepsRaw, activeMin = -1, stressMin, effortRule, stepsRule, stressRule; long nRec;
        String activeRule = "", src = "";
        /** As Fatigue v2's input day (load per hour from 04:00, hours logged). */
        FatigueV2.Day toFat() { FatigueV2.Day d = new FatigueV2.Day(); d.start = day; d.loadHour = loadH.clone(); d.loggedH = loggedH; return d; }
    }

    // ------------------------------------------------------------------ pure
    /**
     * A closed day from its per-second columns (ts ascending, one a second; records outside [day, dayEnd) may be present, only the day's are used, those just before set the step
     * counter). wakeTs: the end of the morning's night (wakeIn; 0 = none: the day counts from 04:00), the waking time TodayModel.compute counts Today's effort from during the day.
     */
    // was: static Row compute(long day, long dayEnd, long wakeTs, long[] ts, int[] hr, int[] steps, int[] act, int n, int maxHr) {      // 0.145.0 EFFORT (was)
    static Row compute(long day, long dayEnd, long wakeTs, long[] ts, int[] hr, int[] steps, int[] act, int n, int maxHr) { return compute(day, dayEnd, wakeTs, ts, hr, steps, act, null, null, n, maxHr); }      // 0.145.0 EFFORT
    /** 0.145.0 EFFORT: compute with each second's pulse lock (lost[k]) and dyn_g (null = not known: every second locked, no motion-only minute). */      // 0.145.0 EFFORT
    static Row compute(long day, long dayEnd, long wakeTs, long[] ts, int[] hr, int[] steps, int[] act, boolean[] lost, float[] dyn, int n, int maxHr) {      // 0.145.0 EFFORT
        Row r = new Row(); r.day = day;
        long ds = wakeTs > day && wakeTs < dayEnd ? wakeTs : day;
        r.wakeTs = ds == day ? 0L : ds;
        // was: TodayModel.MinuteLoad ml = TodayModel.minuteLoad(ts, hr, steps, act, n, ds, dayEnd - 1, maxHr);      // 0.145.0 EFFORT (was)
        TodayModel.MinuteLoad ml = TodayModel.minuteLoad2(ts, hr, steps, act, lost, dyn, n, ds, dayEnd - 1, maxHr);      // 0.145.0 EFFORT
        r.trimp = ml.trimp; r.effort = TodayModel.effortOf(ml.trimp); r.loadH = ml.trimpHour.clone(); r.zoneMin = ml.zoneMin.clone();
        r.walkCorrMin = ml.walkCorrectedMin; r.steps = ml.steps; r.stepsRaw = ml.stepsRaw;
        long c = 0; for (int k = 0; k < n; k++) if (ts[k] >= day && ts[k] < dayEnd) c++;
        r.nRec = c; r.loggedH = c / 3600.0;
        r.effortRule = EFFORT_RULE; r.stepsRule = STEPS_RULE;
        return r;
    }

    /** The waking time of the day by EXPORTFIX's rule (NIGHT_WINDOW_S): the first night end after 04:00 and within 20 h of it (the morning's; a night of the evening that ends
     *  before the next 04:00 does not move it), or 0 (the day counts from 04:00). */
    static long wakeIn(List<TodayModel.NightStat> nights, long day, long dayEnd) {
        long best = 0;
        if (nights != null) for (TodayModel.NightStat s : nights) if (s.end > day && s.end < day + NIGHT_WINDOW_S && s.end < dayEnd && (best == 0 || s.end < best)) best = s.end;
        return best;
    }

    static String joinD(double[] v) { StringBuilder b = new StringBuilder(); for (int i = 0; i < v.length; i++) b.append(i == 0 ? "" : ",").append(Math.round(v[i])); return b.toString(); }
    static String joinI(int[] v) { StringBuilder b = new StringBuilder(); for (int i = 0; i < v.length; i++) b.append(i == 0 ? "" : ",").append(v[i]); return b.toString(); }
    static double[] splitD(String s, int n) { double[] o = new double[n]; if (s == null) return o; String[] a = s.split(","); for (int i = 0; i < n && i < a.length; i++) { try { o[i] = Double.parseDouble(a[i]); } catch (Exception ignored) { } } return o; }
    static int[] splitI(String s, int n) { int[] o = new int[n]; if (s == null) return o; String[] a = s.split(","); for (int i = 0; i < n && i < a.length; i++) { try { o[i] = Integer.parseInt(a[i].trim()); } catch (Exception ignored) { } } return o; }

    /** Day stress for Fatigue v2 from the stored day means, the live model's days taking precedence (a day the model still holds is read from it). */
    static final class StressHistory implements FatigueV2.DayStress {
        final Map<Long, Double> stored = new HashMap<>(); final FatigueV2.DayStress live; final TimeZone tz;
        StressHistory(List<Row> rows, FatigueV2.DayStress live, TimeZone tz) {
            this.live = live; this.tz = tz == null ? TimeZone.getDefault() : tz;
            if (rows != null) for (Row r : rows) if (!Double.isNaN(r.stressMean) && r.stressRule == stressRule()) stored.put(FatigueV2.dayKey(r.day + 1, this.tz), r.stressMean);
        }
        @Override public double mean(long dayStart) {
            double v = live == null ? Double.NaN : live.mean(dayStart);
            if (!Double.isNaN(v)) return v;
            Double s = stored.get(FatigueV2.dayKey(dayStart + 1, tz));
            return s == null ? Double.NaN : s;
        }
        @Override public double floor() { return live != null ? live.floor() : FatigueV2.STRESS_FLOOR; }
    }

    /** Fatigue v2's input days: the stored closed days plus today (from Today's own minutes, load per hour from 04:00). */
    static List<FatigueV2.Day> fatDays(List<Row> rows, TodayModel.Day today) {
        List<FatigueV2.Day> out = new ArrayList<>();
        long t4 = today == null || today.newestTs <= 0 ? 0L : TodayModel.dayStartOf(today.newestTs);
        if (rows != null) for (Row r : rows) if (r.day != t4) out.add(r.toFat());
        // was: if (t4 > 0) { FatigueV2.Day d = new FatigueV2.Day(); d.start = t4; d.loadHour = today.trimpHour.clone(); d.loggedH = Double.NaN; out.add(d); }      // 0.155.0 HOURCUT (was)
        if (t4 > 0) { FatigueV2.Day d = new FatigueV2.Day(); d.start = t4; d.asOf = today.newestTs; d.loadHour = today.trimpHour.clone(); d.loggedH = Double.NaN; out.add(d); }      // 0.155.0 HOURCUT
        return out;
    }

    // ------------------------------------------------------------------ export: EXPORTFIX's mg_day_load.csv columns first, then these (one file, one name)
    /** The history's columns appended after HEADER in mg_day_load.csv (joined on day_start_unix; empty where the history has no row for the day). history_effort /
     *  history_trimp = the stored row's (TodayModel.minuteLoad), beside the export pass's own effort / trimp so the two can be checked against each other. */
    static final String EXT_HEADER = "load_by_hour_from_04,active_min,stress_mean,stress_scored_min,history_effort,history_trimp,effort_rule,steps_rule,active_rule,stress_rule,history_source";
    static final int EXT_N = EXT_HEADER.split(",").length;

    static String extColumns(Row r) {
        if (r == null) { StringBuilder e = new StringBuilder(); for (int i = 1; i < EXT_N; i++) e.append(','); return e.toString(); }
        return joinD(r.loadH).replace(',', ';') + ',' + (r.activeMin < 0 ? "" : String.valueOf(r.activeMin)) + ',' + fmt(r.stressMean, 1) + ',' + r.stressMin + ',' + fmt(r.effort, 2) + ','
                + fmt(r.trimp, 0) + ',' + r.effortRule + ',' + r.stepsRule + ',' + r.activeRule + ',' + (r.stressRule == 0 ? "" : String.valueOf(r.stressRule)) + ',' + r.src;
    }

    /** mg_day_load.csv: HEADER + EXT_HEADER, then each export row (DayLoad.finish(), the export's own pass) with the stored history row of the same day_start_unix appended. */
    static String exportCsv(List<String> rows, List<Row> stored) {
        Map<Long, Row> by = new HashMap<>(); if (stored != null) for (Row r : stored) by.put(r.day, r);
        StringBuilder b = new StringBuilder(HEADER).append(',').append(EXT_HEADER).append('\n');
        if (rows != null) for (String s : rows) {
            String[] c = s.split(",", 4); Row r = null;
            try { r = by.get(Long.parseLong(c[2])); } catch (Exception ignored) { }
            b.append(s).append(',').append(extColumns(r)).append('\n');
        }
        return b.toString();
    }
    private static String fmt(double v, int dec) { return Double.isNaN(v) ? "" : String.format(Locale.UK, "%." + dec + "f", v); }

    // ------------------------------------------------------------------ database (worker threads only)
    static void create(SQLiteDatabase db) { db.execSQL(SQL_CREATE); }

    static List<Row> rows(SQLiteDatabase db, long since) {
        List<Row> out = new ArrayList<>();
        try {
            create(db);
            Cursor q = db.rawQuery("SELECT day, effort, trimp, load_h, zone_min, walk_corr_min, steps, steps_raw, active_min, logged_h, wake_ts, stress_mean, stress_min, n_rec, "
                    + "effort_rule, steps_rule, active_rule, stress_rule, src FROM day_load WHERE day >= ? ORDER BY day", new String[] { String.valueOf(since) });
            try {
                while (q.moveToNext()) {
                    Row r = new Row(); r.day = q.getLong(0); r.effort = q.isNull(1) ? Double.NaN : q.getDouble(1); r.trimp = q.isNull(2) ? 0 : q.getDouble(2);
                    r.loadH = splitD(q.getString(3), 24); r.zoneMin = splitI(q.getString(4), 6); r.walkCorrMin = q.getInt(5); r.steps = q.getInt(6); r.stepsRaw = q.getInt(7);
                    r.activeMin = q.isNull(8) ? -1 : q.getInt(8); r.loggedH = q.isNull(9) ? Double.NaN : q.getDouble(9); r.wakeTs = q.isNull(10) ? 0L : q.getLong(10);
                    r.stressMean = q.isNull(11) ? Double.NaN : q.getDouble(11); r.stressMin = q.isNull(12) ? 0 : q.getInt(12); r.nRec = q.isNull(13) ? 0 : q.getLong(13);
                    r.effortRule = q.getInt(14); r.stepsRule = q.getInt(15); r.activeRule = q.isNull(16) ? "" : q.getString(16); r.stressRule = q.isNull(17) ? 0 : q.getInt(17); r.src = q.isNull(18) ? "" : q.getString(18);
                    out.add(r);
                }
            } finally { q.close(); }
        } catch (Throwable ignored) { }
        return out;
    }

    static void put(SQLiteDatabase db, Row r) {
        db.execSQL("INSERT OR REPLACE INTO day_load (day, effort, trimp, load_h, zone_min, walk_corr_min, steps, steps_raw, active_min, logged_h, wake_ts, stress_mean, stress_min, n_rec, "
                + "effort_rule, steps_rule, active_rule, stress_rule, src, made_ms) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                new Object[] { r.day, Double.isNaN(r.effort) ? null : (Object) r.effort, r.trimp, joinD(r.loadH), joinI(r.zoneMin), r.walkCorrMin, r.steps, r.stepsRaw,
                        r.activeMin < 0 ? null : (Object) r.activeMin, Double.isNaN(r.loggedH) ? null : (Object) r.loggedH, r.wakeTs, Double.isNaN(r.stressMean) ? null : (Object) r.stressMean,
                        r.stressMin, r.nRec, r.effortRule, r.stepsRule, r.activeRule, r.stressRule == 0 ? null : (Object) r.stressRule, r.src, DayLog.nowMs() });
    }

    /** Active minutes of one closed day: the Activity screen's day summary (its own cache, else worked out now). -1 when unknown. Android. */
    interface Active { int minutes(long day); }

    /**
     * Writes every closed day of the last BACKFILL_DAYS that has no row, a row made with other rules, or (the last RECHECK_DAYS) a different record count; and fills the stress
     * mean of rows that lack it where the stress model now has the day. newest = the newest record; nights = the stored nights (for the waking time); active may be null.
     * Returns {days written, stress means filled}. Worker thread only (it reads up to 56 days of per-second columns the first time).
     */
    static int[] update(SQLiteDatabase db, long newest, List<TodayModel.NightStat> nights, FatigueV2.DayStress stress, StressV3.Result v3, Active active, int maxHr) {
        int wrote = 0, filled = 0;
        if (newest <= 0) return new int[] { 0, 0 };
        create(db);
        long today = TodayModel.dayStartOf(newest), first = shift(today, -BACKFILL_DAYS);
        Map<Long, Row> have = new HashMap<>(); for (Row r : rows(db, first)) have.put(r.day, r);
        long oldest = 0; Cursor oq = db.rawQuery("SELECT MIN(ts) FROM r18", null); try { if (oq.moveToFirst() && !oq.isNull(0)) oldest = oq.getLong(0); } finally { oq.close(); }
        for (long day = first; day < today; day = shift(day, 1)) {
            long end = shift(day, 1);
            if (oldest == 0 || end <= oldest) continue;                                   // before the first stored second
            Row old = have.get(day);
            boolean recheck = day >= shift(today, -RECHECK_DAYS), redo = old == null || old.effortRule != EFFORT_RULE || old.stepsRule != STEPS_RULE;
            if (!redo && recheck) { long c = count(db, day, end); redo = c != old.nRec; }
            if (!redo && active != null && staleActive(old)) { int m = -1; try { m = active.minutes(day); } catch (Throwable ignored) { } if (m >= 0) { old.activeMin = m; old.activeRule = activeRule(); put(db, old); wrote++; } }      // 0.151.1 DATAFIX
            if (redo) {
                Row r = computeFromDb(db, day, end, wakeIn(nights, day, end), maxHr);
                if (r == null) continue;
                if (active != null) { try { r.activeMin = active.minutes(day); } catch (Throwable ignored) { } }
                r.activeRule = activeRule();
                if (old != null && Double.isNaN(r.stressMean)) { r.stressMean = old.stressMean; r.stressMin = old.stressMin; r.stressRule = old.stressRule; }
                setStress(r, stress, v3);
                put(db, r); have.put(day, r); wrote++;
            } else if ((Double.isNaN(old.stressMean) || old.stressRule != stressRule()) && setStress(old, stress, v3)) { put(db, old); filled++; }
        }
        return new int[] { wrote, filled };
    }

    /** The stress mean (and scored minutes with v3) of r's day from the live model; true when set. */
    static boolean setStress(Row r, FatigueV2.DayStress stress, StressV3.Result v3) {
        if (stress == null) return false;
        double m = stress.mean(r.day);
        if (Double.isNaN(m)) return false;
        r.stressMean = m; r.stressRule = stressRule(); r.stressMin = 0;
        if (v3 != null) for (StressV3.Day d : StressV3.days(v3)) if (Math.abs(d.dayStart - r.day) < 2 * 3600L) r.stressMin = d.scoredMin;
        return true;
    }

    static long count(SQLiteDatabase db, long from, long to) {
        Cursor q = db.rawQuery("SELECT COUNT(*) FROM r18 WHERE ts >= ? AND ts < ?", new String[] { String.valueOf(from), String.valueOf(to) });
        try { return q.moveToFirst() ? q.getLong(0) : 0L; } finally { q.close(); }
    }

    /** A closed day from r18's columns (no record blobs); null when the day has no per-second record (compacted or never logged). */
    static Row computeFromDb(SQLiteDatabase db, long day, long end, long wake, int maxHr) {
        List<long[]> rows = new ArrayList<>();
        // was: Cursor q = db.rawQuery("SELECT ts, hr, steps, act FROM r18 WHERE ts >= ? AND ts < ? ORDER BY ts", new String[] { String.valueOf(day - 600L), String.valueOf(end) });      // 0.145.0 EFFORT (was)
        List<byte[]> lk = new ArrayList<>();      // 0.145.0 EFFORT: bytes 108-109 (lock) and 41-44 (dyn_g) of each stored record
        Cursor q = db.rawQuery("SELECT ts, hr, steps, act, substr(rec, 109, 2), substr(rec, 42, 4) FROM r18 WHERE ts >= ? AND ts < ? ORDER BY ts", new String[] { String.valueOf(day - 600L), String.valueOf(end) });      // 0.145.0 EFFORT
        // was: try { while (q.moveToNext()) rows.add(new long[] { q.getLong(0), q.getInt(1), q.getInt(2), q.isNull(3) ? 0 : q.getInt(3) }); } finally { q.close(); }      // 0.145.0 EFFORT (was)
        try { while (q.moveToNext()) { rows.add(new long[] { q.getLong(0), q.getInt(1), q.getInt(2), q.isNull(3) ? 0 : q.getInt(3) }); byte[] a = q.isNull(4) ? null : q.getBlob(4), b = q.isNull(5) ? null : q.getBlob(5); byte[] x = new byte[6]; if (a != null && a.length == 2) { x[0] = a[0]; x[1] = a[1]; } if (b != null && b.length == 4) System.arraycopy(b, 0, x, 2, 4); else { x[4] = (byte) 0xC0; x[5] = (byte) 0x7F; } lk.add(x); } } finally { q.close(); }      // 0.145.0 EFFORT: a record without the bytes counts as locked with dyn_g unknown
        // was: int n = rows.size(); long[] ts = new long[n]; int[] hr = new int[n], st = new int[n], ac = new int[n]; int inDay = 0;      // 0.145.0 EFFORT (was)
        int n = rows.size(); long[] ts = new long[n]; int[] hr = new int[n], st = new int[n], ac = new int[n]; int inDay = 0; boolean[] lost = new boolean[n]; float[] dyn = new float[n];      // 0.145.0 EFFORT
        for (int i = 0; i < n; i++) { long[] r = rows.get(i); ts[i] = r[0]; hr[i] = (int) r[1]; st[i] = (int) r[2]; ac[i] = (int) r[3]; if (r[0] >= day) inDay++; }
        for (int i = 0; i < n; i++) { byte[] x = lk.get(i); lost[i] = lockBytesLost(x[0], x[1]); dyn[i] = dynOf(x); }      // 0.145.0 EFFORT
        if (inDay == 0) return null;
        // was: Row r = compute(day, end, wake, ts, hr, st, ac, n, maxHr);      // 0.145.0 EFFORT (was)
        Row r = compute(day, end, wake, ts, hr, st, ac, lost, dyn, n, maxHr);      // 0.145.0 EFFORT
        r.src = "r18";
        return r;
    }

    // 0.145.0 EFFORT begin
    /** Bytes 108 and 109 of a record: the pulse lock is lost when either is 0x80 (StillGate.lockLost). */
    static boolean lockBytesLost(byte b108, byte b109) { return (b108 & 0xff) == 0x80 || (b109 & 0xff) == 0x80; }
    /** dyn_g (f32 LE) from x[2..5] (computeFromDb's 6 bytes: a record without them holds the NaN bits 0x7FC00000); NaN when it is not finite. */
    static float dynOf(byte[] x) { int v = (x[2] & 0xff) | ((x[3] & 0xff) << 8) | ((x[4] & 0xff) << 16) | ((x[5] & 0xff) << 24); float f = Float.intBitsToFloat(v); return Float.isNaN(f) || Float.isInfinite(f) ? Float.NaN : f; }

    // 0.145.0 EFFORT end
    // ------------------------------------------------------------------ Android: when to write
    private static final java.util.concurrent.atomic.AtomicBoolean FILLING = new java.util.concurrent.atomic.AtomicBoolean(false);
    static volatile String lastNote = "";
    static final int INLINE_MAX = 2;

    // 0.151.1 DATAFIX begin
    static boolean staleActive(Row r) { return !activeRule().equals(r.activeRule); }

    /** Rows whose active minutes were made by an earlier Activity rule and can be made again (their records are still there). */
    static int staleActives(SQLiteDatabase db, long newest) {
        long today = TodayModel.dayStartOf(newest); int n = 0;
        for (Row r : rows(db, shift(today, -BACKFILL_DAYS))) if (r.day < today && staleActive(r) && any(db, r.day, shift(r.day, 1))) n++;
        return n;
    }

    /** At least one stored second in [from, to). */
    static boolean any(SQLiteDatabase db, long from, long to) {
        Cursor q = db.rawQuery("SELECT 1 FROM r18 WHERE ts >= ? AND ts < ? LIMIT 1", new String[] { String.valueOf(from), String.valueOf(to) });
        try { return q.moveToFirst(); } finally { q.close(); }
    }

    /** Where the export's day pass starts: the 04:00 of the day since lies in (0 = all records). */
    static long exportDay0(long since) { return since <= 0L ? 0L : TodayModel.dayStartOf(since); }

    /** The export's nights {wake, asleep hours} plus the stored nights that ended between the first day's 04:00 and since (the night table leaves them out). */
    static List<double[]> addNights(List<double[]> have, List<TodayModel.NightStat> stored, long since) {
        List<double[]> out = new ArrayList<>(have); long d0 = exportDay0(since);
        if (stored != null && since > 0L) for (TodayModel.NightStat s : stored) {
            if (s.end <= d0 || s.end >= d0 + NIGHT_WINDOW_S || s.bed >= since) continue;
            boolean dup = false; for (double[] h : have) if (Math.abs(h[0] - s.end) < 3600.0) dup = true;
            if (!dup) out.add(new double[] { s.end, s.tstH });
        }
        return out;
    }
    // 0.151.1 DATAFIX end
    /** Closed days without a row in the last BACKFILL_DAYS (with records after their start). */
    static int missing(SQLiteDatabase db, long newest) {
        create(db);
        long today = TodayModel.dayStartOf(newest), first = shift(today, -BACKFILL_DAYS);
        java.util.HashSet<Long> have = new java.util.HashSet<>(); for (Row r : rows(db, first)) if (r.effortRule == EFFORT_RULE && r.stepsRule == STEPS_RULE) have.add(r.day);
        long oldest = 0; Cursor oq = db.rawQuery("SELECT MIN(ts) FROM r18", null); try { if (oq.moveToFirst() && !oq.isNull(0)) oldest = oq.getLong(0); } finally { oq.close(); }
        // was: int n = 0; for (long day = first; day < today; day = shift(day, 1)) if (oldest > 0 && shift(day, 1) > oldest && !have.contains(day)) n++;      // 0.151.1 DATAFIX (was)
        int n = 0; for (long day = first; day < today; day = shift(day, 1)) if (oldest > 0 && shift(day, 1) > oldest && !have.contains(day) && any(db, day, shift(day, 1))) n++;      // 0.151.1 DATAFIX
        return n;
    }

    /** Called by HealthModel.load (worker thread): the day that just closed is written here (up to INLINE_MAX days); a longer gap (the first run, or after weeks away) is
     *  back-filled on its own thread ("dayload"), once at a time; Today reads the rows that exist and picks up the rest at its next refresh. */
    static void refresh(final android.content.Context c, final SQLiteDatabase db, final long newest, final List<TodayModel.NightStat> nights, final FatigueV2.DayStress stress, final StressV3.Result v3, final int maxHr) {
        if (newest <= 0) return;
        final Active act = new Active() { @Override public int minutes(long day) {
            ActivityStore.Settings st = ActivityStore.settings(c); ActivityStore.Summary su = ActivityStore.summaryFor(c, day, ActivityStore.params(c, st), newest);
            return su != null && su.ok ? su.activeMin : -1; } };
        // was: int miss = missing(db, newest);      // 0.151.1 DATAFIX (was)
        int miss = missing(db, newest) + staleActives(db, newest);      // 0.151.1 DATAFIX
        if (miss <= INLINE_MAX) { int[] w = update(db, newest, nights, stress, v3, act, maxHr); if (w[0] + w[1] > 0) lastNote = "day load: " + w[0] + " days written, " + w[1] + " stress means"; return; }
        if (!FILLING.compareAndSet(false, true)) return;
        Thread t = new Thread(new Runnable() { @Override public void run() {
            long t0 = System.currentTimeMillis();
            try { int[] w = update(db, newest, nights, stress, v3, act, maxHr); lastNote = "day load back-fill: " + w[0] + " days in " + (System.currentTimeMillis() - t0) / 1000 + " s"; DayLog.addEvent(c, "dayload", lastNote); }
            catch (Throwable e) { lastNote = "day load back-fill stopped: " + e.getClass().getSimpleName(); }
            finally { FILLING.set(false); }
        } }, "dayload");
        t.setDaemon(true); t.setPriority(Thread.MIN_PRIORITY); t.start();
    }

    /** The local 04:00 k days after day (k < 0: before), across clock changes. */
    static long shift(long day, int k) {
        java.util.GregorianCalendar c = new java.util.GregorianCalendar(); c.setTimeInMillis(day * 1000L); c.add(java.util.GregorianCalendar.DAY_OF_MONTH, k);
        return TodayModel.dayStartOf(c.getTimeInMillis() / 1000L + 3600L);
    }
}
