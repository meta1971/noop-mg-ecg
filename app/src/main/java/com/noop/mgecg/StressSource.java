package com.noop.mgecg;

// FILE VERSION 0.123.0 (RINGBUILD, 7 Dec 2026): NEW. The stress model behind ONE interface, so the Stress ring, its page, Fatigue v2's day stress and the day-load history do not care
//   which version runs: V3 (StressV3, per minute; RingRules.STRESS_V3, the default) or V2 (StressModel, 5-minute bins). Pure Java. Estimates, no ground truth.

import java.util.ArrayList;
import java.util.List;
import java.util.TimeZone;

interface StressSource extends FatigueV2.DayStress {
    int version();
    /** Today's score 0-100, -1 when not scored. */
    int today();
    String level();
    /** The usual of the last week (mean of the day means), NaN when not known. */
    double week();
    long dayStart();
    long now();
    /** Today's ring: {start, end, lane (0 high, 1 medium, 2 low), sure 1/0} from 'from' to 'to', joined runs, ascending. */
    List<long[]> runs(long from, long to);
    /** Today's minutes by lane: {high, medium, low}, and the minutes held at medium under load (v3; 0 with v2). */
    int[] minutes();
    int cappedMin();

    /** Stress v3 (per minute; drawn as runs of 3 minutes or more). */
    final class V3 implements StressSource {
        final StressV3.Result r;
        V3(StressV3.Result r) { this.r = r; }
        @Override public int version() { return StressV3.VERSION; }
        @Override public int today() { return r == null ? -1 : r.today; }
        @Override public String level() { return r == null ? "" : r.level(); }
        @Override public double week() { return r == null ? Double.NaN : r.week; }
        @Override public long dayStart() { return r == null ? 0L : r.dayStart; }
        @Override public long now() { return r == null ? 0L : r.nowT; }
        @Override public List<long[]> runs(long from, long to) { return r == null ? new ArrayList<long[]>() : StressV3.runs(r, from, to, StressV3.SMOOTH_MIN); }
        @Override public int[] minutes() { return r == null ? new int[3] : new int[] { r.highMin, r.medMin, r.lowMin }; }
        @Override public int cappedMin() { return r == null ? 0 : r.cappedMin; }
        @Override public double mean(long dayStart) { return StressV3.dayMean(r, dayStart); }
        @Override public double floor() { return FatigueV2.STRESS_FLOOR_V3; }
    }

    /** Stress v2 (5-minute bins; every bin sure). */
    final class V2 implements StressSource {
        final StressModel.Result r; final FatigueV2.StressDays days;
        V2(StressModel.Result r, TimeZone tz) { this.r = r; this.days = FatigueV2.StressDays.of(r, tz == null ? TimeZone.getDefault() : tz); }
        @Override public int version() { return 2; }
        @Override public int today() { return r == null ? -1 : r.today; }
        @Override public String level() { return r == null ? "" : r.level(); }
        @Override public double week() { return r == null ? Double.NaN : r.week; }
        @Override public long dayStart() { return r == null ? 0L : r.dayStart; }
        @Override public long now() { return r == null ? 0L : r.nowT; }
        @Override public List<long[]> runs(long from, long to) {
            List<long[]> out = new ArrayList<>();
            if (r == null) return out;
            for (StressModel.Bin b : r.bins) {
                if (b.score < 0 || b.t < from || b.t >= to) continue;
                int lane = StressV3.laneOf(b.score); long s = b.t, e = b.t + StressModel.BIN_S;
                if (!out.isEmpty()) { long[] p = out.get(out.size() - 1); if (p[1] == s && p[2] == lane) { p[1] = e; continue; } }
                out.add(new long[] { s, e, lane, 1 });
            }
            return out;
        }
        @Override public int[] minutes() { return r == null ? new int[3] : new int[] { r.highMin, r.medMin, r.lowMin }; }
        @Override public int cappedMin() { return 0; }
        @Override public double mean(long dayStart) { return days.mean(dayStart); }
        @Override public double floor() { return FatigueV2.STRESS_FLOOR; }
    }
}
