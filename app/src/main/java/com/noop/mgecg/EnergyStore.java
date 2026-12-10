package com.noop.mgecg;

// FILE VERSION 0.127.0 (9 Dec 2026, review fixes E2): a resting heart rate is taken only at 35-110 bpm (the still baseline, else the Activity screen's, else 60); showLoad = the
//   Activity page's rule for which finished energy load goes on screen (pure, tested).
// FILE VERSION 0.127.0 (9 Dec 2026): NEW (agent E). Reads what the energy estimate (EnergyModel, EnergyRing) needs, on a worker thread only; writes NOTHING to the database (no new table,
//   no stored-format change). Per minute from stress_min (StressV3.SQL_MIN, kept by the Today screen's load: 14 days + 1, minute start t in UTC minutes) and, for the minutes after its last
//   stored one (at most 36 hours), the same aggregation in memory (StressV3.MinuteAgg over r18, fed 10 minutes early as StressV3.load does). Mapping: n = sec, hrN = hr_n, steps = steps
//   (the app's step rule), HR = the stored median back at face value (+24 where walk = 1: the walking correction is not used here, the lock gate is), lost = lost / 100, movement = mot
//   (share of seconds with an acceleration step of 0.05 g or more: EnergyModel.SHARE), asleep = not awake (10 % or more of the seconds in state 2).
//   Awake resting heart rate = stress v2's still baseline exactly as Healthspan takes it (stress_bin read, the nights marked, StressModel.score), else the Activity screen's resting rate.
//   VO2 max = the saved one (healthspan 'vo2') else Healthspan's estimate. Profile from HrProfile (age from the year of birth, sex, maximum heart rate, the medicine switch).
//   Inputs typed once (preferences, healthspan): weight 'weight' (kg, the key Rockport already uses: one weight for the app), height 'height_cm' (NEW key), work hours 'energy_work'
//   ('07:30-15:30', optional, for one chip).

import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;
import java.util.TreeMap;

final class EnergyStore {
    private EnergyStore() {}

    static final String K_WEIGHT = "weight", K_HEIGHT = "height_cm", K_WORK = "energy_work";
    static final long TAIL_MAX_S = 36 * 3600L, WINDOW_S = 14 * 86400L;
    static final int HISTORY_DAYS = 14;
    static final double W_LO = 30, W_HI = 250, H_LO = 120, H_HI = 230;

    // ------------------------------------------------------------------ the typed inputs
    static SharedPreferences sp(Context c) { return HrProfile.sp(c); }
    static double weight(Context c) { float v = sp(c).getFloat(K_WEIGHT, 0f); return v >= W_LO && v <= W_HI ? v : Double.NaN; }
    static double height(Context c) { float v = sp(c).getFloat(K_HEIGHT, 0f); return v >= H_LO && v <= H_HI ? v : Double.NaN; }
    static String work(Context c) { return sp(c).getString(K_WORK, ""); }

    /** Saves the three inputs; returns "" or what is wrong (nothing is saved then). */
    static String save(Context c, String kg, String cm, String work) {
        double w, h;
        try { w = Double.parseDouble(kg.trim().replace(',', '.')); } catch (Exception e) { return "Type your weight in kg (for example 74)."; }
        try { h = Double.parseDouble(cm.trim().replace(',', '.')); } catch (Exception e) { return "Type your height in cm (for example 180)."; }
        if (w < W_LO || w > W_HI) return "Weight between 30 and 250 kg, please.";
        if (h < H_LO || h > H_HI) return "Height between 120 and 230 cm, please.";
        String wk = work == null ? "" : work.trim();
        if (!wk.isEmpty() && workWindow(wk) == null) return "Work hours like 07:30-15:30, or leave them blank.";
        sp(c).edit().putFloat(K_WEIGHT, (float) w).putFloat(K_HEIGHT, (float) h).putString(K_WORK, wk).apply();
        return "";
    }

    /** "07:30-15:30" -> {minutes after 04:00 of the start, of the end}; null when it cannot be read or does not fit inside one 04:00 day. Pure. */
    static int[] workWindow(String s) {
        if (s == null) return null;
        String[] a = s.trim().replace('–', '-').split("\\s*-\\s*");
        if (a.length != 2) return null;
        int f = hm(a[0]), t = hm(a[1]); if (f < 0 || t < 0) return null;
        int f4 = Math.floorMod(f - 240, 1440), t4 = Math.floorMod(t - 240, 1440);
        return t4 > f4 ? new int[] { f4, t4 } : null;
    }
    private static int hm(String s) {
        String[] p = s.trim().split("[:.]");
        try { int h = Integer.parseInt(p[0].trim()), m = p.length > 1 ? Integer.parseInt(p[1].trim()) : 0; return h >= 0 && h < 24 && m >= 0 && m < 60 ? h * 60 + m : -1; } catch (Exception e) { return -1; }
    }

    // ------------------------------------------------------------------ the load
    static final class Out {
        long dayStart, nowTs; boolean needInput, noData; String why = "";
        double weight = Double.NaN, height = Double.NaN; String work = ""; int workFrom = -1, workTo = -1;
        EnergyModel.Result r; LaneRingLayout.Model ring; String[][] chips; long ms;
    }

    /** Worker threads only. viewDayStart = the Activity page's day (local 04:00); st = its DayStats (the Active ring's states; may be null); activityRest = its resting heart rate (fallback). */
    static Out load(Context c, long viewDayStart, ActivityPlus.DayStats st, double activityRest) {
        long t0 = System.currentTimeMillis();
        Out o = new Out(); o.dayStart = viewDayStart; o.nowTs = t0 / 1000L;
        o.weight = weight(c); o.height = height(c); o.work = work(c);
        int[] ww = workWindow(o.work); if (ww != null) { o.workFrom = ww[0]; o.workTo = ww[1]; }
        if (Double.isNaN(o.weight) || Double.isNaN(o.height)) { o.needInput = true; return o; }
        SQLiteDatabase db = DayLog.db(c);
        long newest = ActivityStore.newestTs(c);
        if (newest <= 0) { o.noData = true; o.why = "No strap records yet."; return o; }
        TimeZone tz = TimeZone.getDefault();

        // the days: the viewed one and the 14 before it
        long[] starts = new long[HISTORY_DAYS + 1];
        for (int k = 0; k <= HISTORY_DAYS; k++) starts[k] = ActivityStore.shiftDay(viewDayStart, k - HISTORY_DAYS);
        long from = Math.min(starts[0], newest - WINDOW_S);

        // the stored minutes, then the newest ones in memory
        TreeMap<Long, StressV3.Minute> byT = new TreeMap<>(); long last = 0;
        if (hasTable(db, "stress_min")) {
            Cursor q = db.rawQuery("SELECT t, sec, hr_n, steps, hr, mot, lost, awake, walk FROM stress_min WHERE t >= ? ORDER BY t", new String[] { String.valueOf(from) });
            try {
                while (q.moveToNext()) {
                    StressV3.Minute x = new StressV3.Minute(); x.t = q.getLong(0); x.sec = q.getInt(1); x.hrN = q.getInt(2); x.steps = q.getInt(3);
                    x.hr = q.isNull(4) ? Float.NaN : (float) q.getDouble(4); x.mot = q.isNull(5) ? Float.NaN : (float) q.getDouble(5); x.lostPct = q.isNull(6) ? Float.NaN : (float) q.getDouble(6);
                    x.awake = q.getInt(7) == 1; x.walkCorr = q.getInt(8) == 1;
                    byT.put(x.t, x); last = Math.max(last, x.t);
                }
            } finally { q.close(); }
        }
        long tailFrom = last > 0 ? last - 120L : Math.min(viewDayStart, TodayModel.dayStartOf(newest));
        tailFrom = Math.max(tailFrom, newest - TAIL_MAX_S) / 60L * 60L;
        if (newest >= tailFrom) {
            StressV3.MinuteAgg agg = new StressV3.MinuteAgg();
            Cursor q = db.rawQuery("SELECT rec FROM r18 WHERE ts >= ? ORDER BY ts", new String[] { String.valueOf(tailFrom - 600L) });
            try { while (q.moveToNext()) { byte[] b = q.getBlob(0); if (b != null) agg.feed(b); } } finally { q.close(); }
            for (StressV3.Minute x : agg.finish()) if (x.t >= tailFrom) byT.put(x.t, x);
        }

        // the profile
        double age = HrProfile.age(c), hrMax = HrProfile.maxHr(c); boolean male = HrProfile.male(c), med = HrProfile.onMedicine(c);
        float v = sp(c).getFloat("vo2", 0f); double vo2 = v > 0 ? v : Double.NaN;
        double rhr = Double.NaN; String rhrSrc;
        try { rhr = restAwake(db, newest, tz); } catch (Throwable ignored) { rhr = Double.NaN; }
        if (inRest(rhr)) rhrSrc = "the stress screen's still baseline, as Healthspan uses";
        else if (inRest(activityRest)) { rhr = activityRest; rhrSrc = "the Activity screen's resting rate; the still baseline is not ready (or outside 35-110 bpm)"; }
        else { rhr = 60; rhrSrc = "60, a stand-in until a resting rate is known"; }
        EnergyModel.In in = new EnergyModel.In();
        in.p = EnergyModel.profile(o.weight, o.height, age, male, hrMax, rhr, vo2, med); in.sc = EnergyModel.SHARE; in.rhrSrc = rhrSrc; in.nowTs = o.nowTs;
        for (StressV3.Minute x : byT.tailMap(newest - WINDOW_S, true).values()) in.window.add(minute(x));

        long todayStart = TodayModel.dayStartOf(o.nowTs);
        boolean any = false;
        for (int k = 0; k <= HISTORY_DAYS; k++) {
            long ds = starts[k], de = ActivityStore.shiftDay(ds, 1); int len = (int) ((de - ds) / 60L);
            EnergyModel.DayIn d = new EnergyModel.DayIn(); d.dayStart = ds; d.mins = new EnergyModel.Minute[len]; d.weekday = ActivityPlus.weekdayIndex(ds); d.today = ds == todayStart;
            int lastRec = -1;
            for (StressV3.Minute x : byT.subMap(ds, true, de, false).values()) { int i = (int) ((x.t - ds) / 60L); if (i >= 0 && i < len) { d.mins[i] = minute(x); lastRec = Math.max(lastRec, i); } }
            d.finished = de <= newest;
            int nowMin = (int) Math.max(0L, Math.min(len, (o.nowTs - ds) / 60L));
            d.upto = d.finished ? len : Math.min(nowMin, lastRec + 1);
            if (k == HISTORY_DAYS) { if (st != null && st.dayStart == ds) d.part = st.minState; any = lastRec >= 0; }
            in.days.add(d);
        }
        if (!any) {
            o.noData = true;
            o.why = viewDayStart < newest - WINDOW_S ? "The energy estimate reads the minutes the app keeps for the last 14 days; this day is older." : "No per-minute records for this day yet.";
            return o;
        }
        o.r = EnergyModel.compute(in);
        o.ring = EnergyRing.model(o.r, o.nowTs, tz);
        o.chips = EnergyRing.chips(o.r, o.nowTs, tz, o.workFrom, o.workTo);
        o.ms = System.currentTimeMillis() - t0;
        return o;
    }

    /** E2: a resting heart rate the model takes (35-110 bpm). */
    static boolean inRest(double v) { return !Double.isNaN(v) && v >= EnergyModel.RHR_LO && v <= EnergyModel.RHR_HI; }

    /** E2, the Activity page's rule (UI thread): a finished energy load goes on screen unless the page is closing, the page has moved on to another load (generation), or a newer
     *  load of this generation is already shown (shownEg = the load number on screen). Loads of one generation are ordered by their number; an older generation never shows. Pure. */
    static boolean showLoad(boolean finishing, int gen, int generation, int eg, int shownEg) { return !finishing && gen == generation && eg >= shownEg; }

    /** stress_min's minute in the energy model's terms (see the header). */
    static EnergyModel.Minute minute(StressV3.Minute x) {
        EnergyModel.Minute e = new EnergyModel.Minute();
        e.n = x.sec; e.hrN = x.hrN; e.steps = x.steps;
        e.hr = Float.isNaN(x.hr) ? Double.NaN : x.hr + (x.walkCorr ? MgCalibrations.WALK_HR_BIAS : 0.0);
        e.lost = Float.isNaN(x.lostPct) ? 0.0 : x.lostPct / 100.0;
        e.mot = Float.isNaN(x.mot) ? 0.0 : x.mot;
        e.asleep = !x.awake;
        return e;
    }

    private static double restCache = Double.NaN; private static long restAt, restNewestDay;      // the still baseline moves slowly: kept 15 minutes (the nights' search reads 15 days of records)

    /** Stress v2's still baseline as Healthspan reads it (HealthModel.Data.stressV2: the stored 5-minute bins, the nights marked, scored), or NaN; worked out at most every 15 minutes. */
    static synchronized double restAwake(SQLiteDatabase db, long newest, TimeZone tz) {
        long now = System.currentTimeMillis(), day = TodayModel.dayStartOf(newest);
        if (restAt > 0 && now - restAt < 15 * 60000L && restNewestDay == day) return restCache;
        restCache = restAwakeNow(db, newest, tz); restAt = now; restNewestDay = day;
        return restCache;
    }

    static double restAwakeNow(SQLiteDatabase db, long newest, TimeZone tz) {
        if (!hasTable(db, "stress_bin")) return Double.NaN;
        long windowStart = newest - StressModel.WINDOW_DAYS * 86400L;
        List<StressModel.Bin> all = new ArrayList<>();
        Cursor r = db.rawQuery("SELECT t, hr, spm, awake, sec FROM stress_bin WHERE t >= ? ORDER BY t", new String[] { String.valueOf(windowStart) });
        try { while (r.moveToNext()) { StressModel.Bin b = new StressModel.Bin(); b.t = r.getLong(0); b.hr = r.isNull(1) ? Float.NaN : (float) r.getDouble(1); b.spm = (float) r.getDouble(2); b.awake = r.getInt(3) == 1; b.sec = r.getInt(4); all.add(b); } } finally { r.close(); }
        if (all.isEmpty()) return Double.NaN;
        long[] ends = null;
        try { long[][] fr = StressModel.nightFrames(db, windowStart - 86400L, newest); StressModel.markNights(all, fr); ends = new long[fr.length]; for (int i = 0; i < fr.length; i++) ends[i] = fr[i][1]; } catch (Throwable ignored) { }
        StressModel.Result s = StressModel.score(all, TodayModel.dayStartOf(newest), newest, Double.NaN, tz, ends);
        return !s.fallback && s.bandN[0] >= StressModel.MIN_BAND_BINS ? s.bandBase[0] : Double.NaN;
    }

    static boolean hasTable(SQLiteDatabase db, String name) {
        Cursor q = db.rawQuery("SELECT 1 FROM sqlite_master WHERE type = 'table' AND name = ?", new String[] { name });
        try { return q.moveToFirst(); } finally { q.close(); }
    }

    static String fmt1(double v) { return Double.isNaN(v) ? "" : (v == Math.rint(v) ? String.valueOf((long) v) : String.format(Locale.UK, "%.1f", v)); }
}
