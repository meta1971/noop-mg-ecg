package com.noop.mgecg;

// FILE VERSION 0.155.0 (25 Dec 2026): (STRESSWHY) NEW. One plain line under the Stress score when it was medium or high for half an hour or more: which sign drives it, and a likely reason when the journal has a mark for it.
//   Pure Java, reads StressV3's minutes and changes none of them: no score, no stored value. StressWhyRow draws it.
//   STRETCH: the newest run of today's medium and high minutes (StressV3.runs' 3-minute lanes), pauses of up to 5 minutes bridged, 30 or more medium or high minutes in it, ended at most 6 hours ago.
//   SIGN: the part of the score (heart rate, HRV, skin) with the most points over the stretch; 'mostly' from 60 % on.
//   THE NUMBER is not the score's own 'expected' rate (that is your calmest fifth): it is the middle of (this minute's rate less your middle rate of earlier days at the same hour, an hour either side, with as much movement).
//     It needs 60 such minutes on 3 days for half of the stretch or more; without them no number is given. Under 3 a minute it says 'close to your usual'.
//     A lost pulse lock is not held against it: in such stretches the strap's rate was checked against the chest belt and stood.
//   REASON: only when the heart rate drives it and is above the usual. A mark counts when it lies at most HOURS before the start, or inside the stretch with half of the stretch or more after it. It is called likely, never certain.

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

final class StressWhy {
    private StressWhy() {}

    static final int MIN_MIN = 30, BRIDGE_S = 300, RECENT_S = 6 * 3600, USUAL_MIN = 60, USUAL_DAYS = 3, CLOSE = 3; static final double MOSTLY = 0.6, HALF = 0.5;
    /** The journal's own kinds (DayLog events of kind 'marker'); carb_meal is the notification's meal. */
    static final String[] KIND = { "meal", "carb_meal", "alcohol", "caffeine", "workout_end" }; static final int[] HOURS = { 4, 4, 6, 3, 2 };
    static final String MEAL = "meal", ATE = "I ate"; static final String[] WHEN = { "Now", "1 hour ago", "2 hours ago", "3 hours ago" };
    static final String NOT_FELT = "It does not mean that you feel stressed.", OTHER = "A meal, a drink, heat or a cold can do this too. " + NOT_FELT, BUSY = "You were on the move for most of it.", UNWELL = "If you feel unwell, do not put it down to this.";

    static final class Mark { final long t; final String kind; Mark(long t, String kind) { this.t = t; this.kind = kind; } }
    static final class Stretch { long from, to; int min, high; boolean open; double[] part = new double[3]; double above = Double.NaN; int usualN; boolean busy; }      // part = points of heart rate, HRV, skin; busy = work or walking (load 2 or more) in half of it

    /** The newest stretch of today, or null. */
    static Stretch find(StressV3.Result r, TimeZone tz) { Stretch s = r == null ? null : find(r, r.dayStart, r.nowT + 60, tz); return s == null || r.nowT - s.to > RECENT_S ? null : s; }
    static Stretch find(StressV3.Result r, long from, long to, TimeZone tz) {
        if (r == null) return null; List<Stretch> l = new ArrayList<>();
        for (long[] q : StressV3.runs(r, from, to, StressV3.SMOOTH_MIN)) {
            if (q[2] > 1) continue; int n = (int) ((q[1] - q[0]) / 60); Stretch p = l.isEmpty() ? null : l.get(l.size() - 1);
            if (p == null || q[0] - p.to > BRIDGE_S) { p = new Stretch(); p.from = q[0]; l.add(p); } p.to = q[1]; p.min += n; if (q[2] == 0) p.high += n;
        }
        for (int i = l.size() - 1; i >= 0; i--) if (l.get(i).min >= MIN_MIN) { fill(r, l.get(i), tz); return l.get(i); }
        return null;
    }
    private static void fill(StressV3.Result r, Stretch s, TimeZone tz) {
        s.open = r.nowT - s.to <= 600; int n = 0, k = 0, bad = 0; double[] d = new double[(int) ((s.to - s.from) / 60) + 1]; double[][] memo = new double[24 * 4][];
        for (StressV3.Minute m : r.all) {
            if (m.t < s.from || m.t >= s.to || !m.scored()) continue; n++; s.part[0] += m.hrPts; s.part[1] += m.hrvPts; s.part[2] += m.skinPts; if (m.load >= StressV3.LOAD_GUARD) bad++;
            int h = hour(tz, m.t), c = 4 * h + m.load; if (memo[c] == null) memo[c] = usual(r, h, m.load, s.from, tz); if (Double.isNaN(memo[c][0]) || k == d.length) continue; d[k++] = m.hrS - memo[c][0]; s.usualN = Math.max(s.usualN, (int) memo[c][1]);
        }
        s.busy = n > 0 && bad >= HALF * n; if (k >= HALF * n && k > 0) s.above = ProDsp.median(d, 0, k);
    }
    /** {middle rate, minutes} of the awake minutes of earlier days within an hour of hour h and with the load; NaN without enough. */
    static double[] usual(StressV3.Result r, int h, int load, long from, TimeZone tz) {
        float[] v = new float[r.all.size()]; int c = 0, days = 0; long last = Long.MIN_VALUE, day = key(tz, from);
        for (StressV3.Minute m : r.all) { if (m.load != load || !m.awake || m.waking || Float.isNaN(m.hrS)) continue; long k = key(tz, m.t); if (k >= day) continue; int g = Math.abs(hour(tz, m.t) - h); if (g > 1 && g < 23) continue; v[c++] = m.hrS; if (k != last) { last = k; days++; } }
        if (c < USUAL_MIN || days < USUAL_DAYS) return new double[] { Double.NaN, c }; Arrays.sort(v, 0, c); return new double[] { c % 2 == 1 ? v[c / 2] : 0.5 * (v[c / 2 - 1] + v[c / 2]), c };
    }
    private static long local(TimeZone tz, long t) { return t + (tz == null ? 0 : tz.getOffset(t * 1000L) / 1000); }
    private static int hour(TimeZone tz, long t) { return (int) (Math.floorMod(local(tz, t), 86400L) / 3600L); }
    private static long key(TimeZone tz, long t) { return Math.floorDiv(local(tz, t) - 4 * 3600L, 86400L); }

    /** 0 heart rate, 1 HRV, 2 skin. */
    static int sign(Stretch s) { int b = 0; for (int i = 1; i < 3; i++) if (s.part[i] > s.part[b]) b = i; return b; }
    static boolean above(Stretch s) { return sign(s) == 0 && Math.round(s.above) >= CLOSE; }
    static long since(Stretch s) { return s.from - 6 * 3600L; }

    /** The marks that may explain the stretch, the newest of each sort, at most two, in time order. */
    static List<Mark> reasons(Stretch s, List<Mark> marks) {
        List<Mark> o = new ArrayList<>(); if (s == null || marks == null || !above(s)) return o;
        for (int i = marks.size() - 1; i >= 0; i--) {
            Mark m = marks.get(i); int k = Arrays.asList(KIND).indexOf(m.kind); if (k < 0) continue; boolean before = m.t <= s.from && s.from - m.t <= HOURS[k] * 3600L, in = m.t > s.from && s.to - m.t >= HALF * (s.to - s.from); if (!before && !in) continue;
            boolean have = false; for (Mark q : o) have |= sort(q.kind).equals(sort(m.kind)); if (!have) o.add(m);
        }
        java.util.Collections.sort(o, new java.util.Comparator<Mark>() { @Override public int compare(Mark a, Mark b) { return Long.compare(b.t, a.t); } });
        while (o.size() > 2) o.remove(2); java.util.Collections.reverse(o); return o;
    }
    static String sort(String kind) { return kind.equals("carb_meal") ? MEAL : kind; }
    /** The button 'I ate' is offered when the rate is above the usual, no reason is known and no meal of the last 4 hours is in the journal. */
    static boolean ask(Stretch s, List<Mark> marks, long now) { if (s == null || !above(s) || !reasons(s, marks).isEmpty()) return false; if (marks != null) for (Mark m : marks) if (sort(m.kind).equals(MEAL) && now - m.t < 4 * 3600L) return false; return true; }

    // ------------------------------------------------------------------ words
    static String at(long t, TimeZone tz) { long x = Math.floorMod(local(tz, t), 86400L); return String.format(Locale.UK, "%02d:%02d", x / 3600, x / 60 % 60); }
    static String when(Stretch s, TimeZone tz) { return (s.open ? "Since " + at(s.from, tz) : at(s.from, tz) + " to " + at(s.to, tz)) + (s.high >= HALF * s.min ? ", high" : s.high > 0 ? ", medium to high" : ", medium"); }
    static String drives(Stretch s) {
        int b = sign(s); double all = s.part[0] + s.part[1] + s.part[2]; String how = s.part[b] >= MOSTLY * all ? "Mostly" : "Partly";
        if (b == 1) return how + " your heartbeat: it varied less from beat to beat than it usually does at this rate.";
        if (b == 2) return how + " your skin: it cooled while the room did not.";
        if (Double.isNaN(s.above)) return how + " your heart rate: higher than in your calm times. Your usual for this hour is not known yet.";
        long d = Math.round(s.above); if (d < CLOSE) return how + " your heart rate, but it was " + (d <= -CLOSE ? "not above" : "close to") + " your usual for this hour. The score measures from your calmest times.";
        return how + " your heart rate: " + d + " a minute above your usual for this hour.";
    }
    private static String did(Mark m, TimeZone tz) { String k = sort(m.kind), t = at(m.t, tz); return k.equals(MEAL) ? "a meal at " + t : k.equals("alcohol") ? "a drink at " + t : k.equals("caffeine") ? "caffeine at " + t : "the end of a workout at " + t; }
    private static String can(Mark m) { String k = sort(m.kind); return k.equals(MEAL) ? "A big meal can raise the heart rate for some hours." : k.equals("alcohol") ? "Alcohol can raise the heart rate for some hours." : k.equals("caffeine") ? "Caffeine can raise the heart rate for a few hours." : "After a workout the heart rate stays up for a while."; }
    /** The whole line. */
    static String line(Stretch s, List<Mark> marks, TimeZone tz) {
        List<Mark> l = reasons(s, marks); String a = drives(s) + (s.busy ? " " + BUSY : ""); if (!above(s)) return a + " " + NOT_FELT; if (l.isEmpty()) return a + " " + OTHER;
        return a + " You logged " + did(l.get(0), tz) + (l.size() == 1 ? ". " + can(l.get(0)) : " and " + did(l.get(1), tz) + ". Both can raise the heart rate for some hours.") + " " + UNWELL;
    }
}
