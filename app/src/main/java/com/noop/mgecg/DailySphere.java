package com.noop.mgecg;

// FILE VERSION 0.128.0 (10 Dec 2026): number defects from the 0.127.0 audit (NUMBERS 12.1, 12.4, 12.5): usualNights() = the nights behind the Asleep 'usual' chip AND its dotted line
//   (the newest USUAL_NIGHTS_MAX = 14 nights in the UsualRule.DAYS = 30 days before last night's bed; before this the chip took the OLDEST 14 stored nights and the dotted line every night ever
//   stored); the Load chip names its unit ('load points'); Z prints Effort with one decimal as every other Effort in the app. Lanes, scores and cut-offs unchanged.
// FILE VERSION 0.125.0 (8 Dec 2026): NEW. THE DAILY RECOVERY SPHERE (design: claude/mg_design_daily_recovery_sphere.md, Y + Z; Ame 8 Dec 20:16 "I like Y ... definitely Z behind the sphere").
//   The Rest circle's layout (LaneRingLayout) with a CLOCK axis from 04:00 yesterday to now (24 to 48 hours) in place of the 30 nights. The sphere is split: the left half is Recovery v2 (the night that
//   ended last), the right half Fatigue v2 (today, at this clock time); bands, cut-offs and scores are the ones already in the app, nothing new is scored and there is NO daytime HRV.
//   Four lanes from the sphere out, colour = which lane, brightness = how much of it, striped = less certain, a dotted line = when you usually have it:
//     0 Asleep (violet): the strap's own asleep minutes, per half hour; brightness = the share of the half hour asleep.
//     1 Heart (green-teal): the still, pulse-locked heart rate of each hour against your usual still heart rate for that clock hour; brightness = how far ABOVE usual (HEART_FULL_BPM = full);
//                           at or below usual = faint. Striped when your usual for that hour rests on fewer than HEART_USUAL_DAYS days.
//     2 Load (rust): the hour's load (closed days: day_load; today: the effort ring's hours) against your heavy hour (the 90th percentile of your hours with load over the closed days).
//     3 Stress (magenta): stress v3's minutes, per half hour: (high minutes + half the medium minutes) / minutes with a score; nothing under STRESS_MIN_SHARE.
//   The dotted lines: asleep = your usual bed to wake (the median of your nights); heart = the evening hours where your usual still heart rate stands BUMP_BPM or more over your afternoon;
//   load and stress = the clock hours where your own median is at least half of your busiest hour's median. Dots on the rim: your markers and ECG readings (tap one for its name).
//   Every threshold below is a GUESS made for this first version, written on the screen's key; none has been checked against your days on a phone. An ESTIMATE from the strap's own records;
//   there is no ground truth for it on this strap.
//   Pure Java (no Android): DailyData reads the phone's records into an In, model() turns it into a LaneRingLayout.Model, DailySphereTest checks the rules.

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.GregorianCalendar;
import java.util.List;
import java.util.TimeZone;

final class DailySphere {
    private DailySphere() {}

    static final int ASLEEP = 0, HEART = 1, LOAD = 2, STRESS = 3, LANES = 4;
    static final String[] NAME = { "Asleep", "Heart", "Load", "Stress" };
    static final String[] INI = { "A", "H", "L", "S" };
    static final int[] COL = { LaneRingLayout.SLP, LaneRingLayout.CALM, LaneRingLayout.SAND, LaneRingLayout.HOT };
    static final String[] DOW = { "Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat" };

    static final int BLOCK_S = 1800;                   // one block = half an hour
    static final double HEART_FULL_BPM = 12.0;         // GUESS: still heart rate this far over your usual for the hour = full brightness (the evening of 6 beers read +12 to +14, A-log rev21 s82)
    static final int HEART_USUAL_DAYS = 5;             // fewer days behind the usual of that hour = striped (UsualRule asks for 5 nights as well)
    static final double ASLEEP_MIN_SHARE = 0.20, STRESS_MIN_SHARE = 0.10;
    static final int STRESS_MIN_MINUTES = 10;          // a half hour needs this many scored minutes to be drawn
    static final int ASLEEP_MIN_MINUTES = 6;           // ... and this many minutes with any record for the asleep lane
    static final double BUMP_BPM = 4.0;                // evening hours (17-22) at least this far over your afternoon (12-16) usual still heart rate
    static final double BUSY_HALF = 0.5;               // load / stress dotted line: hours at or over this share of your busiest hour's median
    static final float A_LO = 0.22f, A_HI = 0.92f;     // the faintest and the brightest block
    static final int MAX_DOTS = 40;

    // ------------------------------------------------------------------ the input
    /** A dot on the rim: when, what to say when it is tapped, its colour. */
    static final class Mark { final long ts; final String name; final int col; Mark(long ts, String name, int col) { this.ts = ts; this.name = name == null ? "" : name; this.col = col; } }

    /** One of the two days beside each other in Z. NaN / -1 = not known. */
    static final class DayCol {
        String label = ""; double steps = Double.NaN, effort = Double.NaN, stress = Double.NaN, stillHr = Double.NaN; int ecg = -1;
    }

    /** Everything the sphere draws, from the phone's records. All per-minute / per-hour arrays start at a0; a missing array or NaN = no record. */
    static final class In {
        TimeZone tz = TimeZone.getDefault();
        long a0, now;                                     // unix seconds: 04:00 yesterday (local) and now
        byte[] sleep = new byte[0];                       // per minute from a0: 0 no record, 1 awake, 2 asleep
        double[] stillHr = new double[0];                 // per hour from a0: the median still, pulse-locked heart rate; NaN none
        double[] usualHr = nan(24); int[] usualHrDays = new int[24];     // by clock hour: your usual still heart rate and the days behind it
        double[] loadH = new double[0];                   // per hour from a0: load; NaN none
        double loadHeavy = Double.NaN;                    // your heavy hour (90th percentile of hours with load)
        byte[] stress = new byte[0];                      // per minute from a0: 0 none, 1 low, 2 medium, 3 high
        boolean[] usualLoadHrs = new boolean[24], usualStressHrs = new boolean[24], usualHeartHrs = new boolean[24];      // dotted lines by clock hour
        long usualBedAfterNoon = -1L, usualSleepLen = -1L;  // your usual bed, as seconds after 12:00 local, and your usual time in bed (seconds); -1 unknown
        List<Mark> marks = new ArrayList<>();
        // chips: this value and your usual by this time of day (NaN = not known)
        double asleepMin = Double.NaN, usualAsleepMin = Double.NaN, heartNow = Double.NaN, heartUsualNow = Double.NaN, loadSoFar = Double.NaN, loadUsualSoFar = Double.NaN;
        int stressHighMin = -1; double stressHighUsual = Double.NaN;
        // the sphere
        boolean recScored, fatScored; String recBig = "—", recSub = "", fatBig = "—", fatSub = ""; float recFrac, fatFrac; int recCol = 0xFF8A93A0, fatCol = 0xFF8A93A0;
        // Z
        DayCol dayA = new DayCol(), dayB = new DayCol();
    }

    static double[] nan(int n) { double[] a = new double[n]; Arrays.fill(a, Double.NaN); return a; }
    static float clamp01(double v) { return (float) Math.max(0.0, Math.min(1.0, v)); }
    static float alpha(double x) { return A_LO + (A_HI - A_LO) * clamp01(x); }

    // ------------------------------------------------------------------ time helpers
    static int clockHour(long ts, TimeZone tz) { GregorianCalendar c = new GregorianCalendar(tz); c.setTimeInMillis(ts * 1000L); return c.get(Calendar.HOUR_OF_DAY); }
    static int dow(long ts, TimeZone tz) { GregorianCalendar c = new GregorianCalendar(tz); c.setTimeInMillis(ts * 1000L); return c.get(Calendar.DAY_OF_WEEK) - 1; }
    /** The same wall-clock time one calendar day later in tz (a 04:00 stays 04:00 across a clock change, so the step is 23, 24 or 25 h). */
    static long addDays(long ts, TimeZone tz, int n) { GregorianCalendar c = new GregorianCalendar(tz); c.setTimeInMillis(ts * 1000L); c.add(Calendar.DAY_OF_MONTH, n); return c.getTimeInMillis() / 1000L; }
    static long nextDay(long ts, TimeZone tz) { return addDays(ts, tz, 1); }
    static long localMidnight(long ts, TimeZone tz) { GregorianCalendar c = new GregorianCalendar(tz); c.setTimeInMillis(ts * 1000L); c.set(Calendar.HOUR_OF_DAY, 0); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0); return c.getTimeInMillis() / 1000L; }
    static long localNoon(long ts, TimeZone tz) { GregorianCalendar c = new GregorianCalendar(tz); c.setTimeInMillis(ts * 1000L); c.set(Calendar.HOUR_OF_DAY, 12); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0); return c.getTimeInMillis() / 1000L; }
    static String hhmm(long ts, TimeZone tz) { GregorianCalendar c = new GregorianCalendar(tz); c.setTimeInMillis(ts * 1000L); return String.format(java.util.Locale.UK, "%02d:%02d", c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE)); }
    static String startWord(long a0, TimeZone tz) { return DOW[dow(a0, tz)] + " " + hhmm(a0, tz); }

    static double median(double[] v, int n) {
        if (n <= 0) return Double.NaN;
        double[] b = Arrays.copyOf(v, n); Arrays.sort(b);
        return n % 2 == 1 ? b[n / 2] : 0.5 * (b[n / 2 - 1] + b[n / 2]);
    }

    /** The p-quantile (0..1) of the first n values of v (nearest rank below: index floor(p * (n - 1))); NaN for n under 1. */
    static double percentile(double[] v, int n, double p) {
        if (n <= 0) return Double.NaN;
        double[] b = Arrays.copyOf(v, n); Arrays.sort(b);
        return b[(int) Math.floor(Math.max(0.0, Math.min(1.0, p)) * (n - 1))];
    }

    // ------------------------------------------------------------------ your usual (derived from your own days)
    /**
     * The clock hours at which you usually have something: byDay[day][clock hour] = that day's value (NaN = none); an hour counts when its median over the days that have it is
     * above zero and at least BUSY_HALF of the largest hour median. Needs minDays days with a value for at least one hour; fewer = nothing.
     */
    static boolean[] busyHours(double[][] byDay, int minDays) {
        boolean[] out = new boolean[24];
        double[] med = nan(24); double top = 0;
        for (int h = 0; h < 24; h++) {
            double[] v = new double[byDay == null ? 0 : byDay.length]; int n = 0;
            if (byDay != null) for (double[] d : byDay) if (d != null && d.length == 24 && !Double.isNaN(d[h])) v[n++] = d[h];
            if (n >= minDays) { med[h] = median(v, n); if (med[h] > top) top = med[h]; }
        }
        if (top <= 0) return out;
        for (int h = 0; h < 24; h++) out[h] = !Double.isNaN(med[h]) && med[h] > 0 && med[h] >= BUSY_HALF * top;
        return out;
    }

    /** The evening hours (17 to 22) where your usual still heart rate stands BUMP_BPM or more over the median of your afternoon (12 to 16) hours; none without an afternoon baseline. */
    static boolean[] bumpHours(double[] usualHr) {
        boolean[] out = new boolean[24];
        if (usualHr == null || usualHr.length != 24) return out;
        double[] a = new double[5]; int n = 0;
        for (int h = 12; h <= 16; h++) if (!Double.isNaN(usualHr[h])) a[n++] = usualHr[h];
        if (n < 3) return out;
        double base = median(a, n);
        for (int h = 17; h <= 22; h++) out[h] = !Double.isNaN(usualHr[h]) && usualHr[h] - base >= BUMP_BPM;
        return out;
    }

    /**
     * 0.128.0: which nights make the Asleep 'usual' (the chip's median time asleep and the dotted bed-to-wake line use the SAME nights): the newest USUAL_NIGHTS_MAX (14) nights whose bed is
     * before refBed (last night's bed, so last night is never its own usual) and no more than USUAL_NIGHT_DAYS (30) days before it. Why 14: the sphere's other usuals (still heart rate by
     * clock hour, high-stress minutes) rest on up to 14 earlier days (the stress-minute window), so all four chips compare with about the last two weeks; it is also the cap the 0.125.0 code
     * meant (min(k, 14)), which took the oldest 14 because the night list is sorted oldest first. Why 30 days: the window of 'your usual' everywhere else (UsualRule.DAYS, Recovery v2's
     * nights 'in the 30 days before'), so with few nights worn nothing older than 30 days counts. Returns the indices into bed[0..n), newest first (equal beds: the later index first).
     */
    static int[] usualNights(long[] bed, int n, long refBed) {
        List<Integer> in = new ArrayList<>();
        long from = refBed - (long) (USUAL_NIGHT_DAYS * 86400L);
        for (int i = 0; i < n && i < bed.length; i++) if (bed[i] > 0 && bed[i] < refBed && bed[i] >= from) in.add(i);
        final long[] b = bed;
        Collections.sort(in, new Comparator<Integer>() { @Override public int compare(Integer x, Integer y) { int c = Long.compare(b[y], b[x]); return c != 0 ? c : Integer.compare(y, x); } });
        int k = Math.min(USUAL_NIGHTS_MAX, in.size());
        int[] out = new int[k];
        for (int i = 0; i < k; i++) out[i] = in.get(i);
        return out;
    }
    static final int USUAL_NIGHTS_MAX = 14;                    // see usualNights
    static final double USUAL_NIGHT_DAYS = UsualRule.DAYS;     // 30

    /** Your usual bed (seconds after 12:00 local) and time in bed (seconds), the medians over your nights; {-1, -1} with fewer than 3 nights. bed[i], end[i] = unix seconds. */
    static long[] usualSleepWindow(long[] bed, long[] end, int n, TimeZone tz) {
        double[] b = new double[Math.max(0, n)], l = new double[Math.max(0, n)]; int m = 0;
        for (int i = 0; i < n; i++) {
            if (bed[i] <= 0 || end[i] <= bed[i] || end[i] - bed[i] > 16 * 3600L) continue;
            long noon = localNoon(bed[i], tz); long after = bed[i] - noon; if (after < 0) after += 86400L;       // a bed before 12:00 belongs to the evening before
            b[m] = after; l[m] = end[i] - bed[i]; m++;
        }
        if (m < 3) return new long[] { -1L, -1L };
        return new long[] { Math.round(median(b, m)), Math.round(median(l, m)) };
    }

    // ------------------------------------------------------------------ the model
    static LaneRingLayout.Model model(In in) {
        LaneRingLayout.Model m = new LaneRingLayout.Model();
        TimeZone tz = in.tz == null ? TimeZone.getDefault() : in.tz;
        long a0 = in.a0, a1 = Math.max(in.now, in.a0 + 3600L);
        m.name = "Recovery today"; m.a0 = a0; m.a1 = a1; m.clock = true; m.longTicks = true; m.tz = tz; m.steps = false;
        m.t0 = startWord(a0, tz); m.t1 = "now";
        m.lanes = new LaneRingLayout.Lane[LANES];
        for (int k = 0; k < LANES; k++) m.lanes[k] = new LaneRingLayout.Lane(NAME[k], INI[k], COL[k]);
        // midnights: the weekday on the tick and a faint spoke
        for (long md = localMidnight(localMidnight(a0, tz) + 93600L, tz); md < a1; md = localMidnight(md + 86400L + 7200L, tz)) { m.tickWord.put(md, DOW[dow(md, tz)]); m.spokes.add((double) md); }
        // the blocks, half an hour at a time
        for (long t = a0; t < a1 && t < in.now + 1; t += BLOCK_S) {
            long e = Math.min(t + BLOCK_S, a1);
            asleepBlock(in, m, t, e); heartBlock(in, m, t, e, tz); loadBlock(in, m, t, e); stressBlock(in, m, t, e);
        }
        hairlines(in, m, tz);
        List<Mark> inWin = new ArrayList<Mark>();                // the NEWEST MAX_DOTS marks of the window (markers and ECG readings are in two lists, so sort by time first)
        for (Mark k : in.marks) if (k.ts >= a0 && k.ts <= a1) inWin.add(k);
        Collections.sort(inWin, new Comparator<Mark>() { @Override public int compare(Mark x, Mark y) { return x.ts < y.ts ? -1 : (x.ts > y.ts ? 1 : 0); } });
        for (int i = Math.max(0, inWin.size() - MAX_DOTS); i < inWin.size(); i++) { Mark k = inWin.get(i); m.dots.add(new LaneRingLayout.Dot(k.ts, k.col, DOW[dow(k.ts, tz)] + " " + hhmm(k.ts, tz) + "  " + k.name)); }
        // the sphere: Recovery on the left, Fatigue on the right
        m.split = true; m.words = true;
        m.big = in.recBig; m.label = "RECOVERY"; m.sub = in.recSub; m.frac = in.recScored ? Math.max(0.02f, in.recFrac) : 0f; m.col = in.recCol;
        m.big2 = in.fatBig; m.label2 = "FATIGUE"; m.sub2 = in.fatSub; m.frac2 = in.fatScored ? Math.max(0.02f, in.fatFrac) : 0f; m.col2 = in.fatCol;
        m.chip = chips(in);
        m.legend = legend();
        m.desc = "Recovery " + in.recBig + (in.recSub.isEmpty() ? "" : ", " + in.recSub) + " and fatigue " + in.fatBig + (in.fatSub.isEmpty() ? "" : ", " + in.fatSub) + "; the day from " + m.t0 + " to now in four lanes: asleep, still heart rate, load, stress.";
        return m;
    }

    private static void asleepBlock(In in, LaneRingLayout.Model m, long t, long e) {
        int i0 = (int) ((t - in.a0) / 60L), i1 = (int) ((e - in.a0) / 60L), n = 0, asleep = 0;
        for (int i = i0; i < i1 && i < in.sleep.length; i++) { if (i < 0 || in.sleep[i] == 0) continue; n++; if (in.sleep[i] == 2) asleep++; }
        if (n < ASLEEP_MIN_MINUTES) return;
        double share = asleep / (double) n; if (share < ASLEEP_MIN_SHARE) return;
        m.blocks.add(new LaneRingLayout.Blk(t, e, ASLEEP, n >= 0.7 * (i1 - i0), alpha(share)));
    }

    private static void heartBlock(In in, LaneRingLayout.Model m, long t, long e, TimeZone tz) {
        int h = (int) ((t - in.a0) / 3600L);
        if (h < 0 || h >= in.stillHr.length || Double.isNaN(in.stillHr[h])) return;
        int ch = clockHour(t, tz); double u = in.usualHr[ch];
        if (Double.isNaN(u)) { m.blocks.add(new LaneRingLayout.Blk(t, e, HEART, false, A_LO)); return; }       // no usual for this hour: faint and striped
        double x = (in.stillHr[h] - u) / HEART_FULL_BPM;
        m.blocks.add(new LaneRingLayout.Blk(t, e, HEART, in.usualHrDays[ch] >= HEART_USUAL_DAYS, x > 0 ? alpha(x) : A_LO));
    }

    private static void loadBlock(In in, LaneRingLayout.Model m, long t, long e) {
        int h = (int) ((t - in.a0) / 3600L);
        if (h < 0 || h >= in.loadH.length || Double.isNaN(in.loadH[h]) || in.loadH[h] <= 0) return;
        if (Double.isNaN(in.loadHeavy) || in.loadHeavy <= 0) { m.blocks.add(new LaneRingLayout.Blk(t, e, LOAD, false, alpha(0.5))); return; }
        m.blocks.add(new LaneRingLayout.Blk(t, e, LOAD, true, alpha(in.loadH[h] / in.loadHeavy)));
    }

    private static void stressBlock(In in, LaneRingLayout.Model m, long t, long e) {
        int i0 = (int) ((t - in.a0) / 60L), i1 = (int) ((e - in.a0) / 60L), n = 0, hi = 0, med = 0;
        for (int i = i0; i < i1 && i < in.stress.length; i++) { if (i < 0 || in.stress[i] == 0) continue; n++; if (in.stress[i] == 3) hi++; else if (in.stress[i] == 2) med++; }
        if (n < STRESS_MIN_MINUTES) return;
        double share = (hi + 0.5 * med) / n; if (share < STRESS_MIN_SHARE) return;
        m.blocks.add(new LaneRingLayout.Blk(t, e, STRESS, n >= 0.7 * (i1 - i0), alpha(share)));
    }

    private static void hairlines(In in, LaneRingLayout.Model m, TimeZone tz) {
        // asleep: your usual bed to wake, on each evening that touches the axis
        if (in.usualBedAfterNoon >= 0 && in.usualSleepLen > 0) {
            for (long noon = localNoon(in.a0 - 86400L, tz); noon <= m.a1 + 86400L; noon = localNoon(noon + 86400L + 7200L, tz)) {
                double s = Math.max(m.a0, noon + in.usualBedAfterNoon), e = Math.min(m.a1, noon + in.usualBedAfterNoon + in.usualSleepLen);
                if (e - s >= 1200.0) m.hairs.add(new LaneRingLayout.Blk(s, e, ASLEEP, true, Float.NaN));
            }
        }
        // heart, load, stress: the clock hours where you usually have it, merged into runs
        boolean[][] sets = { in.usualHeartHrs, null, in.usualLoadHrs, in.usualStressHrs };
        for (int lane = 1; lane < LANES; lane++) {
            boolean[] set = sets[lane == HEART ? 0 : lane == LOAD ? 2 : 3]; if (set == null) continue;
            double rs = Double.NaN;
            for (long t = in.a0; t < m.a1; t += 3600L) {
                boolean on = set[clockHour(t, tz)];
                if (on && Double.isNaN(rs)) rs = t;
                if ((!on || t + 3600L >= m.a1) && !Double.isNaN(rs)) { double re = on ? Math.min(t + 3600L, m.a1) : t; m.hairs.add(new LaneRingLayout.Blk(rs, re, lane, true, Float.NaN)); rs = Double.NaN; }
            }
        }
    }

    // ------------------------------------------------------------------ words
    static String hm(double min) { if (Double.isNaN(min)) return "—"; int t = (int) Math.round(min); return t < 60 ? t + " min" : (t / 60) + " h " + String.format(java.util.Locale.UK, "%02d", t % 60); }
    static String n1(double v) { return Double.isNaN(v) ? "—" : String.format(java.util.Locale.UK, "%.1f", v); }

    static String[] chips(In in) {
        String[] c = new String[LANES];
        c[ASLEEP] = Double.isNaN(in.asleepMin) ? "no sleep seen in this window" : hm(in.asleepMin) + " asleep" + (Double.isNaN(in.usualAsleepMin) ? "" : " · usual " + hm(in.usualAsleepMin));
        c[HEART] = Double.isNaN(in.heartNow) ? "not enough still minutes this hour" : Math.round(in.heartNow) + " bpm still" + (Double.isNaN(in.heartUsualNow) ? "" : " · usual " + Math.round(in.heartUsualNow));
        c[LOAD] = Double.isNaN(in.loadSoFar) ? "no load yet today" : n1(in.loadSoFar) + " load points so far" + (Double.isNaN(in.loadUsualSoFar) ? "" : " · usual " + n1(in.loadUsualSoFar));      // 0.128.0: the unit (load points, not Effort)
        c[STRESS] = in.stressHighMin < 0 ? "not scored yet today" : in.stressHighMin + " min high" + (Double.isNaN(in.stressHighUsual) ? "" : " · usual " + Math.round(in.stressHighUsual));
        return c;
    }

    static String legend() {
        return "Left of the sphere: Recovery v2 (the night that ended last). Right: Fatigue v2 (today, at this clock time). Round the ring: yesterday 04:00 (just right of 12 o'clock) to now (just left), "
                + "with the weekday at midnight. Lanes from the sphere out: asleep, still heart rate against your usual for that hour, work load, stress. Colour = which lane; brighter = more of it; "
                + "striped = less certain; the dotted line = when you usually have it; the dots on the rim = your markers and ECG readings (tap one for its name). Tap the sphere for the numbers. "
                + "Brightness scales are first guesses and not yet checked against your days. " + LaneRingLayout.NO_TRUTH;
    }

    // ------------------------------------------------------------------ Z: the numbers behind it (text, pure)
    /** Two days side by side: {row label, A, B}. */
    static List<String[]> twoDays(DayCol a, DayCol b) {
        List<String[]> r = new ArrayList<>();
        r.add(new String[] { "", a.label, b.label });
        r.add(new String[] { "Steps", num0(a.steps), num0(b.steps) });
        r.add(new String[] { "Effort", n1(a.effort), n1(b.effort) });      // 0.128.0: one decimal, as the Effort ring and page (was a whole number)
        r.add(new String[] { "Stress, mean", num0(a.stress), num0(b.stress) });
        r.add(new String[] { "Still heart rate", Double.isNaN(a.stillHr) ? "—" : Math.round(a.stillHr) + " bpm", Double.isNaN(b.stillHr) ? "—" : Math.round(b.stillHr) + " bpm" });
        r.add(new String[] { "ECG readings", a.ecg < 0 ? "—" : String.valueOf(a.ecg), b.ecg < 0 ? "—" : String.valueOf(b.ecg) });
        return r;
    }

    static String num0(double v) { return Double.isNaN(v) ? "—" : String.valueOf(Math.round(v)); }

    /** The Fatigue lane rows: "Sleep   63  ·  12.4 pts". names / lane / pts have the same length. */
    static List<String[]> fatLanes(String[] names, double[] lane, double[] pts) {
        List<String[]> r = new ArrayList<>();
        for (int i = 0; i < names.length; i++)
            r.add(new String[] { names[i], Double.isNaN(lane[i]) ? "not worked out" : Math.round(lane[i]) + (Double.isNaN(pts[i]) ? "" : "  ·  " + n1(pts[i]) + " pts") });
        return r;
    }

    /** The marks of the window, newest last, as "09:41  Caffeine" lines for the day of ts >= from. */
    static List<String> marksSince(List<Mark> marks, long from, TimeZone tz) {
        List<String> out = new ArrayList<>();
        List<Mark> s = new ArrayList<>(marks);
        java.util.Collections.sort(s, new java.util.Comparator<Mark>() { @Override public int compare(Mark x, Mark y) { return Long.compare(x.ts, y.ts); } });
        for (Mark k : s) if (k.ts >= from) out.add(hhmm(k.ts, tz) + "  " + k.name);
        return out;
    }
}
