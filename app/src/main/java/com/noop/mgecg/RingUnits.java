package com.noop.mgecg;

// FILE VERSION 0.126.0 (9 Dec 2026): the level / colour of a ring score is judged on the whole number the screens print (RingRules.shown), so the word and the number never disagree (66.6 printed 67 and read 'partly' before).
// FILE VERSION 0.123.0 (RINGBUILD, 7 Dec 2026): recovery dots = TodayModel.recoveryNow (v2). The ring pages now draw LaneRingView (LaneRingLayout); these units stay for older readers.
// FILE VERSION 0.122.0 (7 Dec 2026): (B122-R) effort(Day): the effort ring's hours from the day's own effort minutes (TodayModel.Day.trimpHour, walking-corrected) instead of the 5-minute medians.
// FILE VERSION 0.120.0 (7 Dec 2026): (SL11c) sleep(binStage, binSure, v3): with sleep stager V3 driving the night the paler bins are those under 60 % confidence; legend says so.
// FILE VERSION 0.119.0 (6 Dec 2026): STAGE_COL is StageRingLayout.COL (the colour-blind-safe stage palette: awake warm white, light sky blue, deep indigo, REM orange) and the sleep legend names
//   those colours. The night itself is now drawn by NightRingView (Rest, the Sleep ring page, Today's LAST NIGHT card); sleep() stays for any other caller. Units unchanged.
// FILE VERSION 0.112.0 (5 Dec 2026): the 24-hour rings (effort, stress, Heart Watch, Active) are drawn at SphereRing.BEATS_PAGE (12) beats, TWO HOURS per beat (Units.maxBeats; their legends say so); stress and Heart Watch carry a worst-first colour order (Units.order)
//   so a red or irregular hour is never hidden by the hour beside it. Nights, days and five-minute sleep bins keep one beat per unit. The units themselves (size, colour, brightness, ring) are unchanged.
// FILE VERSION 0.107.0 (2 Dec 2026): the legends under the ring pages describe the heart trace of the new sphere rings (one BEAT per unit, height and colour per unit, the white spark for today / now) instead of the dots of 0.99.0. Units themselves unchanged.

// FILE VERSION 0.99.0 (28 Nov 2026): NEW. What each dot on a ring page stands for (design canvas board 20). One dot is one real unit of the person's own data, never a share of the arc:
//   Recovery    : one dot per night, the last 30, oldest first; size and colour = that night's recovery against the nights before it (TodayModel.recovery)
//   Effort      : one dot per hour of the effort day (04:00 first); size = the effort that hour added (the hours add up to the ring's number)
//   Active      : 1,440 dots, one per minute (the day field of DotRing, states from ActivityPlus.DayStats.minState)
//   Sleep       : one dot per 5-minute bin of the last night (HealthModel.Data.binStage), coloured by stage
//   Stress      : one dot per hour of the day; colour and size = the mean of that hour's scored 5-minute bins
//   Fatigue     : one dot per day, the last 14; size and colour = the build-up from sleep alone as it stood at noon that day (FatigueModel parts 1 and 2)
//   Heart Watch : one dot per hour of the last 24; from the 5-minute rest windows AlertEngine looks at (clean windows, irregular windows)
// Pure Java, no Android: tested off the phone. Colours are the app's own (the values of DailyViews and HealthViews, repeated here as constants so the class loads anywhere).

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.GregorianCalendar;
import java.util.List;

final class RingUnits {
    private RingUnits() {}

    /** Colour code of a dot drawn as an empty outline (still to come, or nothing known). Never a real colour (those carry alpha 0xFF). */
    static final int OUTLINE = 0;
    static final int RED = 0xFFFF5C6C, AMBER = 0xFFF2B35B, OK = 0xFF5CE5A0;                    // = DailyViews
    static final int C_RECOVERY = 0xFF3DDC84, C_EFFORT = 0xFF2FA8F0, C_STRESS = 0xFFFF5C8A, C_FATIGUE = 0xFFFFD60A, C_HEART = 0xFFFF8A1F;      // = DailyViews.RING_*
    static final int[] STAGE_COL = StageRingLayout.COL;                                     // = HealthViews.STAGE: wake, light, deep, rem (0.119.0; pure, so this class still loads anywhere)
    static final float DIM = 0.28f;                                                          // brightness of a unit with nothing in it (asleep hour, no data)

    /** The dots of one ring: n units, each with a size 0..1, a colour (or OUTLINE) and a brightness 0..1. */
    static final class Units {
        final int n; final float[] size; final int[] col; final float[] alpha;
        int ring = -1;                         // index of the dot that gets a white ring (today, now), or -1
        int maxBeats = 0;                      // 0.112.0: most beats the page ring draws for these units (0: one beat per unit, grouped only above SphereRing.MAX_BEATS); the 24-hour rings: SphereRing.BEATS_PAGE, two hours per beat
        int[] order = null;                    // 0.112.0: colours worst first; a beat that holds several units takes the first of these its units use (null: the commonest colour)
        String legend = "";                    // one or two sentences under the ring: what a dot is
        byte[] minState; int nowMin = -1, startHour;      // the day ring (Active): states per minute, minutes elapsed, clock hour of the top
        Units(int n) { this.n = Math.max(0, n); size = new float[this.n]; col = new int[this.n]; alpha = new float[this.n]; for (int i = 0; i < this.n; i++) { size[i] = 0.5f; alpha[i] = 1f; col[i] = OUTLINE; } }
        void set(int i, float s, int c, float a) { if (i < 0 || i >= n) return; size[i] = clamp01(s); col[i] = c; alpha[i] = clamp01(a); }
        boolean day() { return minState != null; }
        int lit() { int k = 0; for (int i = 0; i < n; i++) if (col[i] != OUTLINE) k++; return k; }
    }

    static float clamp01(float v) { return v != v ? 0f : v < 0f ? 0f : v > 1f ? 1f : v; }
    /** "one hour", "two hours", "3 hours" (the legends of the 24-hour rings). */
    static String hoursWord(int h) { return h <= 1 ? "one hour" : h == 2 ? "two hours" : h + " hours"; }
    static Units none(String why) { Units u = new Units(0); u.legend = why; return u; }

    private static List<TodayModel.NightStat> byBed(List<TodayModel.NightStat> nights) {
        List<TodayModel.NightStat> ns = new ArrayList<TodayModel.NightStat>(nights == null ? new ArrayList<TodayModel.NightStat>() : nights);
        Collections.sort(ns, new Comparator<TodayModel.NightStat>() { @Override public int compare(TodayModel.NightStat a, TodayModel.NightStat b) { return Long.compare(a.bed, b.bed); } });
        return ns;
    }

    static int recoveryColor(double r) { r = RingRules.shown(r); return r >= RingRules.REC_HIGH_FROM ? OK : r >= RingRules.REC_LOW_FROM ? AMBER : RED; }      // 0.126.0: the one rule (RingRules), on the printed number
    static int levelColor(double s) { return s < 20 ? OK : s < 50 ? AMBER : RED; }
    static int fatigueColor(double s) { s = RingRules.shown(s); return s < FatigueModel.LOW_BELOW ? OK : s < FatigueModel.HIGH_FROM ? AMBER : RED; }      // 0.126.0: on the printed number

    // ------------------------------------------------------------------ recovery: the last nights
    static Units recovery(List<TodayModel.NightStat> nights, int max) {
        List<TodayModel.NightStat> ns = byBed(nights);
        if (ns.isEmpty()) return none("No nights stored yet.");
        int from = Math.max(0, ns.size() - Math.max(1, max));
        Units u = new Units(ns.size() - from);
        int scored = 0;
        for (int k = from; k < ns.size(); k++) {
            double[] r = TodayModel.recoveryNow(ns.get(k), ns);      // 0.123.0: THE recovery
            int i = k - from;
            if (r == null) u.set(i, 0.35f, OUTLINE, 1f);
            else { u.set(i, 0.15f + 0.85f * (float) (r[0] / 100.0), recoveryColor(r[0]), 1f); scored++; }
        }
        u.ring = u.n - 1;
        u.legend = "One beat of the trace round the sphere is one night, the last " + u.n + ", oldest at the top, clockwise. Height and colour show that night's recovery; the white spark marks today. Faint beats: nights too early for a recovery (" + scored + " scored).";
        return u;
    }

    // ------------------------------------------------------------------ effort: hour by hour
    /** hrT / hrV: the 5-minute median heart rates of the last 24 h (TodayModel.Day); trimp: the day's total; dayStart: where today's effort starts counting. */
    static Units effort(long[] hrT, float[] hrV, double trimp, long dayStart, long newestTs, int maxHr) {
        if (hrT == null || hrV == null || newestTs <= 0) return none("No heart rate yet today.");
        long ds4 = TodayModel.dayStartOf(newestTs);
        double[] tr = new double[24];
        int m = Math.min(hrT.length, hrV.length);
        for (int i = 0; i < m; i++) {
            if (hrT[i] < dayStart) continue;
            int k = (int) ((hrT[i] - ds4) / 3600L);
            if (hrT[i] < ds4 || k < 0 || k >= 24) continue;
            tr[k] += TodayModel.zoneOf(hrV[i], maxHr) * 5.0;
        }
        return effortHours(tr, trimp, newestTs);
    }

    /** 0.122.0 (B122-R): the hours from the day's own effort minutes (TodayModel.Day.trimpHour: walking-corrected, exactly the minutes the effort number counts). */
    static Units effort(TodayModel.Day d) {
        if (d == null || d.newestTs <= 0 || d.trimpHour == null) return none("No heart rate yet today.");
        return effortHours(d.trimpHour.clone(), d.trimp, d.newestTs);
    }

    private static Units effortHours(double[] tr, double trimp, long newestTs) {
        long ds4 = TodayModel.dayStartOf(newestTs);
        double tot = 0; for (double v : tr) tot += v;
        double scale = tot > 0 && trimp > 0 ? trimp / tot : 0.0;
        double[] eff = new double[24]; double cum = 0, prev = 0, mx = 0;
        for (int k = 0; k < 24; k++) { cum += tr[k] * scale; double e = TodayModel.effortOf(cum); eff[k] = e - prev; prev = e; if (eff[k] > mx) mx = eff[k]; }
        Units u = new Units(24);
        int now = (int) Math.max(0, Math.min(23, (newestTs - ds4) / 3600L));
        for (int k = 0; k < 24; k++) {
            long slot = ds4 + 3600L * k;
            if (slot > newestTs) u.set(k, 0.3f, OUTLINE, 1f);
            else if (eff[k] > 0.005 && mx > 0) u.set(k, 0.15f + 0.85f * (float) (eff[k] / mx), C_EFFORT, 1f);
            else u.set(k, 0.12f, C_EFFORT, DIM);
        }
        u.ring = now;
        u.maxBeats = SphereRing.BEATS_PAGE;
        int g = SphereRing.groupSize(u);
        u.legend = "One beat of the trace round the sphere is " + hoursWord(g) + " of today, 04:00 at the top, clockwise. Height is the effort " + (g == 1 ? "that hour" : "those " + hoursWord(g)) + " added" + (g == 1 ? "" : " (the average per hour)") + "; the hours add up to the number; the white spark marks " + (g == 1 ? "this hour" : "the beat of this hour") + ". Dim beats: nothing counted. Faint white beats: hours to come.";
        return u;
    }

    // ------------------------------------------------------------------ stress: hour by hour
    static Units stress(StressModel.Result r, long nowTs) {
        if (r == null || r.dayStart <= 0) return none("Stress is not scored yet today.");
        int[] cnt = new int[24]; double[] sum = new double[24];
        for (StressModel.Bin b : r.bins) {
            if (b.score < 0) continue;
            int k = (int) Math.floor((b.t - r.dayStart) / 3600.0);
            if (k < 0 || k >= 24) continue;
            sum[k] += b.score; cnt[k]++;
        }
        Units u = new Units(24);
        for (int k = 0; k < 24; k++) {
            long slot = r.dayStart + 3600L * k;
            if (slot > nowTs) u.set(k, 0.3f, OUTLINE, 1f);
            else if (cnt[k] >= 2) { double mean = sum[k] / cnt[k]; u.set(k, 0.30f + 0.70f * (float) (mean / 100.0), levelColor(mean), 1f); }
            else u.set(k, 0.12f, C_STRESS, DIM);
        }
        u.ring = (int) Math.max(0, Math.min(23, (nowTs - r.dayStart) / 3600L));
        u.maxBeats = SphereRing.BEATS_PAGE; u.order = new int[] { RED, AMBER, OK };
        int g = SphereRing.groupSize(u);
        u.legend = "One beat of the trace round the sphere is " + hoursWord(g) + " of today, 04:00 at the top, clockwise. " + (g == 1 ? "Colour and height are that hour's stress" : "Colour is the worst stress of those " + hoursWord(g) + " and height their average") + " (green low, amber medium, red high); the white spark marks " + (g == 1 ? "this hour" : "the beat of this hour") + ". Dim beats: asleep or too little data. Faint white beats: hours to come.";
        return u;
    }

    // ------------------------------------------------------------------ sleep: five minutes at a time
    static Units sleep(int[] binStage, boolean[] binSure) { return sleep(binStage, binSure, false); }

    /** v3: the bins come from sleep stager V3 (HealthModel.Data.stagesFromV3) and binSure is its confidence of 60 % or more. */
    static Units sleep(int[] binStage, boolean[] binSure, boolean v3) {
        if (binStage == null || binStage.length == 0) return none("No night staged yet.");
        Units u = new Units(binStage.length);
        for (int i = 0; i < u.n; i++) {
            int st = binStage[i];
            if (st < 0 || st > 3) u.set(i, 0.4f, OUTLINE, 1f);
            else u.set(i, st == 0 ? 0.8f : 0.6f, STAGE_COL[st], binSure != null && i < binSure.length && binSure[i] ? 1f : 0.62f);
        }
        int per = SphereRing.groupSize(u);      // one beat per bin up to SphereRing.MAX_BEATS (96) bins; over that consecutive bins share a beat
        u.legend = "One beat of the trace round the sphere is " + (per == 1 ? "five minutes" : (5 * per) + " minutes") + " of last night, from bed at the top, clockwise. White: awake. Sky blue: light. Indigo: deep. Orange: REM. " + (v3 ? "Paler where the method is less certain (below 60 %)." : "Paler where the two stage estimates disagree.");
        return u;
    }

    // ------------------------------------------------------------------ fatigue: day by day
    /** The fatigue build-up (sleep debt and body signs, FatigueModel parts 1 and 2) as it stood at noon on each of the last [days] days. */
    static Units fatigue(List<TodayModel.NightStat> nights, double goalH, long newestTs, int days) {
        if (nights == null || nights.isEmpty() || newestTs <= 0) return none("No nights stored yet.");
        days = Math.max(2, days);
        Units u = new Units(days);
        int ok = 0;
        for (int j = days - 1; j >= 0; j--) {
            GregorianCalendar c = new GregorianCalendar(); c.setTimeInMillis(newestTs * 1000L);
            c.set(GregorianCalendar.HOUR_OF_DAY, 12); c.set(GregorianCalendar.MINUTE, 0); c.set(GregorianCalendar.SECOND, 0); c.set(GregorianCalendar.MILLISECOND, 0);
            c.add(GregorianCalendar.DAY_OF_MONTH, -j);
            long t = Math.min(newestTs, c.getTimeInMillis() / 1000L);
            double v = Double.NaN;
            try { v = FatigueModel.compute(nights, goalH, null, Double.NaN, 0L, t).builtUp; } catch (Throwable ignored) { }
            int i = days - 1 - j;
            if (Double.isNaN(v)) u.set(i, 0.3f, OUTLINE, 1f);
            else { u.set(i, 0.15f + 0.85f * (float) (v / 100.0), fatigueColor(v), 1f); ok++; }
        }
        u.ring = days - 1;
        u.legend = "One beat of the trace round the sphere is one day, the last " + days + ", oldest at the top, clockwise. Height and colour show what had built up from sleep that day; the white spark marks today. The lit edge of the sphere (the score) adds today's stress, effort and time awake. Faint beats: too few nights then (" + ok + " scored).";
        return u;
    }

    // ------------------------------------------------------------------ heart watch: the rest windows, hour by hour
    static Units heartWatch(AlertEngine.Result a) {
        if (a == null || a.winNow <= 0) return none("Heart Watch has no rest windows yet.");
        Units u = new Units(24);
        for (int k = 0; k < 24; k++) {
            int use = a.hrUse[k], irr = a.hrIrr[k];
            if (use <= 0) u.set(k, 0.3f, OUTLINE, 1f);
            else u.set(k, 0.30f + 0.70f * Math.min(1f, use / 12f), irr == 0 ? C_HEART : irr == 1 ? AMBER : RED, 1f);
        }
        u.ring = 23;
        u.maxBeats = SphereRing.BEATS_PAGE; u.order = new int[] { RED, AMBER, C_HEART };
        int g = SphereRing.groupSize(u);
        u.legend = "One beat of the trace round the sphere is " + (g == 1 ? "one of the last 24 hours" : hoursWord(g) + " of the last 24") + ", the oldest at the top, clockwise; the white spark marks the newest " + (g == 1 ? "hour" : "beat") + ". Orange: clean rest windows and a regular pulse. Amber: one borderline window. Red: two or more irregular windows" + (g == 1 ? "" : " (a beat shows the worst of its hours)") + ". Faint beat: no clean rest window " + (g == 1 ? "that hour" : "in those hours") + " (the rhythm is only judged at rest).";
        return u;
    }

    // ------------------------------------------------------------------ active: the day field
    static Units active(byte[] minState, int nowMin, int startHour) {
        if (minState == null) return none("Not shown yet. It needs today's per-second records from the day logger.");
        Units u = new Units(0);
        u.minState = minState; u.nowMin = nowMin; u.startHour = startHour;
        u.legend = "One beat of the trace is " + hoursWord(SphereRing.DAY_HOURS_PER_BEAT) + ". Teal: on the move. Slate: still. Violet: asleep. Faint beats: still to come. The day starts at the top and runs clockwise.";
        return u;
    }
}
