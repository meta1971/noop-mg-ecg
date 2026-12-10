package com.noop.mgecg;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

/**
 * THE BURN-RATE RING (0.127.0, agent E). (1) The rings that were there before draw operation for operation as before: the Active ring (today and a finished day), Effort, Heart Watch
 * with no result, an empty Recovery ring and a model with every 0.125.0 extra (split sphere, hairlines, spokes, tick words, long ticks, named dots); their hashes were taken on the
 * 0.126.0 tree (base 608bca4) with RingOpsTest's dump and fake measure. (2) The new ring: built from the energy fixture day (EnergyModelTest.inOf), its operations are the same on every run
 * and frozen here; one radial bar per 10 minutes, striped bars as rungs, a dotted usual line with dotted risers, scale numbers 200 / 400 in the gap, the amber sphere lit to so far / need,
 * no lane tracks. Refresh the frozen new-ring hashes (a deliberate change only):  java -Drepo=. -Denergyring.print=1 -cp ... com.noop.mgecg.EnergyRingTest
 */
public final class EnergyRingTest {
    private EnergyRingTest() {}

    static final TimeZone UTC = TimeZone.getTimeZone("UTC");
    static final long T0 = 1_790_035_200L;

    // ------------------------------------------------------------------ (1) the rings that were there before
    static LaneRingLayout.Model[] legacy() {
        List<LaneRingLayout.Model> out = new ArrayList<>();
        ActivityPlus.DayStats s = new ActivityPlus.DayStats(); s.dayStart = T0 + 4 * 3600L;
        for (int i = 0; i < 1440; i++) s.minState[i] = (byte) (i < 100 ? DotRing.S_SLEEP : i < 400 ? ((i / 7) % 3 == 0 ? DotRing.S_MOVE : DotRing.S_STILL) : i < 900 ? ((i / 11) % 4 == 0 ? DotRing.S_NONE : (i / 5) % 2 == 0 ? DotRing.S_MOVE : DotRing.S_STILL) : DotRing.S_STILL);
        out.add(LaneRingLayout.active(s, s.dayStart + 15 * 3600L + 1234, 245, 240, UTC));
        out.add(LaneRingLayout.active(s, s.dayStart + 30 * 3600L, 245, 240, UTC));
        TodayModel.Day d = new TodayModel.Day(); d.dayStart = s.dayStart; d.newestTs = s.dayStart + 13 * 3600L; d.trimp = 140; d.effort = 11.3; d.maxHr = 171;
        d.zoneByMin = new byte[780]; d.walkByMin = new boolean[780];
        for (int i = 0; i < 780; i++) { d.zoneByMin[i] = (byte) ((i / 9) % 7 - 1); d.walkByMin[i] = (i / 13) % 5 == 0; }
        out.add(LaneRingLayout.effort(d, UTC));
        out.add(LaneRingLayout.heartWatch(null, T0 + 20 * 3600L, UTC));
        out.add(LaneRingLayout.recovery(new ArrayList<RecoveryV2.RingNight>(), 30, UTC));
        LaneRingLayout.Model m = new LaneRingLayout.Model();
        m.name = "Daily"; m.a0 = T0 + 4 * 3600L - 86400L; m.a1 = T0 + 17 * 3600L; m.clock = true; m.tz = UTC; m.t0 = "04:00"; m.t1 = "now"; m.longTicks = true;
        m.lanes = new LaneRingLayout.Lane[] { new LaneRingLayout.Lane("Asleep", "A", LaneRingLayout.SLP), new LaneRingLayout.Lane("Heart", "H", LaneRingLayout.CALM), new LaneRingLayout.Lane("Load", "L", LaneRingLayout.SAND), new LaneRingLayout.Lane("Stress", "S", LaneRingLayout.HOT) };
        for (long t = (long) m.a0; t < (long) m.a1; t += 1800L) { int h = (int) ((t - (long) m.a0) / 1800L); for (int k = 0; k < 4; k++) if ((h + 2 * k) % 5 != 0) m.blocks.add(new LaneRingLayout.Blk(t, t + 1800L, k, (h + k) % 3 != 0, 0.2f + 0.1f * ((h + k) % 8), 0, 1f)); }
        m.hairs.add(new LaneRingLayout.Blk(T0 - 2 * 3600L, T0 + 6 * 3600L, 0, true, Float.NaN)); m.hairs.add(new LaneRingLayout.Blk(T0 + 18 * 3600L - 86400L, T0 + 22 * 3600L - 86400L, 1, true, Float.NaN));
        m.spokes.add((double) T0); m.tickWord.put(T0, "Wed");
        m.split = true; m.big = "71%"; m.label = "RECOVERY"; m.sub = "recovered"; m.frac = 0.71f; m.col = 0xFF3DDC84; m.big2 = "34"; m.label2 = "FATIGUE"; m.sub2 = "medium"; m.frac2 = 0.34f; m.col2 = 0xFFFFD60A;
        m.dots.add(new LaneRingLayout.Dot(T0 + 3600L, LaneRingLayout.HOT, "x"));
        out.add(m);
        return out.toArray(new LaneRingLayout.Model[0]);
    }
    static final String[] LEGACY_NAME = { "active.today", "active.whole", "effort", "heartwatch.none", "recovery.empty", "daily125" };
    /** Taken on the 0.126.0 tree (base 608bca4): name.px.mode -> ops sha. */
    static final String[] LEGACY = {
            "active.today.340.plain 353 41c374a63f61e888", "active.today.340.labels 369 50e75b27c23220bb", "active.today.288.plain 353 89bfa7e3f1e52bb1", "active.today.288.labels 369 57344b5b7ba6927f",
            "active.today.120.plain 353 a799cf23a6180398", "active.today.120.labels 369 45577c5ce1bec31b", "active.whole.340.plain 361 7f0bb061fa319d0f", "active.whole.340.labels 384 33f7891b5f8a9e4f",
            "active.whole.288.plain 361 33f54986e25b5c82", "active.whole.288.labels 384 193c323f1f96d6ba", "active.whole.120.plain 361 3081494025c62774", "active.whole.120.labels 384 569ab0a001cf24ca",
            "effort.340.plain 189 6eabbdd681ca9762", "effort.340.labels 203 b42585c4aeeab4e8", "effort.288.plain 189 07e373887c97a4bf", "effort.288.labels 203 3248902313319416",
            "effort.120.plain 189 55884b42eb13a086", "effort.120.labels 203 5a3b90e4f814d31e", "heartwatch.none.340.plain 32 0875be94412b0a64", "heartwatch.none.340.labels 55 446e0915b4be5231",
            "heartwatch.none.288.plain 32 b8150b1b3209b720", "heartwatch.none.288.labels 55 4389c4b3416e8a8a", "heartwatch.none.120.plain 32 a9a948ce61a4ee12", "heartwatch.none.120.labels 55 d1a477106001fc34",
            "recovery.empty.340.plain 12 31d74b7f28a9c32e", "recovery.empty.340.labels 14 569a8502a6791094", "recovery.empty.288.plain 12 ecb7f2dc9b4d5c93", "recovery.empty.288.labels 14 b54ea2a44dec85df",
            "recovery.empty.120.plain 12 0a7a28d7c77cb402", "recovery.empty.120.labels 14 c28110ca83c7d281", "daily125.340.plain 680 693ef2486b56dfb9", "daily125.340.labels 699 ec5c21a1669fd7e9",
            "daily125.288.plain 680 7fc0a45e812969eb", "daily125.288.labels 699 82fa9b29cd025a6a", "daily125.120.plain 680 ebac63a8cb64e174", "daily125.120.labels 699 98fc39df36e82c13" };

    static List<LaneRingLayout.Op> ops(LaneRingLayout.Model m, int px, boolean labels) { return LaneRingLayout.render(m, px, 2.6f, labels, RingOpsTest.MS, 0xFFE8EDF3, 0xFF8A93A0, 0xFF6F7886); }

    // ------------------------------------------------------------------ (2) the new ring
    /** Frozen ops of the burn-rate ring on the fixture day (today to 20:00): px.mode -> count sha. */
    static final String[] ENERGY = { "340.labels 327 7bf144b54cdbf614", "288.plain 307 3fa4ffb0505187b7" };

    static LaneRingLayout.Model energy() throws Exception {
        EnergyModelTest.Fix f = EnergyModelTest.fixture();
        long day0 = 1_790_049_600L;
        EnergyModel.Result R = EnergyModel.compute(EnergyModelTest.inOf(f, day0, 960));
        return EnergyRing.model(R, R.view.in.dayStart + 960 * 60L + 30, UTC);
    }

    public static void main(String[] a) throws Exception {
        T.suite("EnergyRingTest");
        // (1)
        LaneRingLayout.Model[] lm = legacy(); int k = 0;
        for (int i = 0; i < lm.length; i++) {
            T.ok(LEGACY_NAME[i] + ": no bars", !LaneRingLayout.hasBars(lm[i]));
            for (int p : new int[] { 340, 288, 120 }) for (int lb = 0; lb < 2; lb++) {
                List<LaneRingLayout.Op> o = ops(lm[i], p, lb == 1);
                T.eq("unchanged ops " + LEGACY_NAME[i] + "." + p + "." + (lb == 1 ? "labels" : "plain"), LEGACY[k++], LEGACY_NAME[i] + "." + p + "." + (lb == 1 ? "labels" : "plain") + " " + o.size() + " " + RingOpsTest.sha(RingOpsTest.dump(o)));
            }
        }
        // (2)
        LaneRingLayout.Model m = energy(), m2 = energy();
        T.ok("the energy ring has bars", LaneRingLayout.hasBars(m));
        String[] got = new String[2]; int[] px = { 340, 288 }; boolean[] lab = { true, false };
        for (int i = 0; i < 2; i++) {
            List<LaneRingLayout.Op> o = ops(m, px[i], lab[i]);
            String dmp = RingOpsTest.dump(o);
            T.eq("the same ops on a second build and render (" + px[i] + ")", dmp, RingOpsTest.dump(ops(m2, px[i], lab[i])));
            got[i] = px[i] + "." + (lab[i] ? "labels" : "plain") + " " + o.size() + " " + RingOpsTest.sha(dmp);
            if (System.getProperty("energyring.print") != null) System.out.println("ENERGY " + got[i]);
            else T.eq("frozen ops of the energy ring " + px[i], ENERGY[i], got[i]);
        }
        T.eq("96 bars to 20:00 (one per 10 minutes)", 96, m.bars.size());
        T.eq("usual line over the same 96 bins", 96, m.usual.size());
        T.ok("no lanes (no tracks, no initials)", m.lanes.length == 0);
        T.ok("scale 420 kcal/h with circles at 200 and 400", m.barMax == 420.0 && m.barTicks.length == 2 && m.barTicks[0] == 200 && m.barTicks[1] == 400);
        List<LaneRingLayout.Op> o = ops(m, 340, true);
        int sph = 0, dashedLines = 0, dottedArcs = 0, texts200 = 0, amber = 0; boolean striped = false; int unsure = 0;
        for (LaneRingLayout.Bar b : m.bars) if (!b.sure) unsure++;
        for (LaneRingLayout.Op x : o) {
            if (x.kind == LaneRingLayout.SPHERE) { sph++; if (x.col == EnergyRing.AMBER) amber++; }
            if (x.kind == LaneRingLayout.LINE && x.on > 0) dashedLines++;
            if (x.kind == LaneRingLayout.ARC && x.on > 0) dottedArcs++;
            if (x.kind == LaneRingLayout.TEXT && ("200".equals(x.text) || "400".equals(x.text))) texts200++;
        }
        T.ok("some bars striped (lock lost in half or more of the 10 minutes): " + unsure, unsure > 0);
        T.eq("one sphere, amber", 1, amber); T.eq("one sphere op", 1, sph);
        T.eq("a dotted arc per usual bin", 96, dottedArcs);
        T.ok("dotted risers join the usual steps", dashedLines > 10);
        T.eq("scale numbers 200 and 400 in the gap", 2, texts200);
        int plainTexts = 0; for (LaneRingLayout.Op x : ops(m, 288, false)) if (x.kind == LaneRingLayout.TEXT && ("200".equals(x.text) || "400".equals(x.text))) plainTexts++;
        T.eq("no scale numbers without labels", 0, plainTexts);
        T.ok("sphere words: kcal so far, rate now", "KCAL SO FAR".equals(m.label) && m.sub.startsWith("now about ") && m.sub.endsWith(" kcal/h"));
        T.ok("sphere lit to so far / need (0..1)", m.frac > 0.5f && m.frac < 1f);
        T.eq("ends at now", "now", m.t1); T.eq("starts at the day start (04:00 local)", StageRingLayout.clock((long) m.a0, UTC), m.t0);
        // a finished day: the whole circle, the range in the sphere
        EnergyModelTest.Fix f = EnergyModelTest.fixture();
        EnergyModel.Result Rw = EnergyModel.compute(EnergyModelTest.inOf(f, 1_790_049_600L, 960));
        LaneRingLayout.Model mw = EnergyRing.model(Rw, Rw.view.in.dayStart + 2 * 86400L, UTC);
        T.ok("a finished day reads KCAL THAT DAY with its range", "KCAL THAT DAY".equals(mw.label) && mw.sub.startsWith("range "));
        T.eq("a finished day ends where it began", mw.t0, mw.t1);
        // bars grow the scale only when needed
        LaneRingLayout.Model big = energy(); big.bars.add(new LaneRingLayout.Bar(big.a0, big.a0 + 600, 655.0, LaneRingLayout.CALM, true));
        T.ok("bars stay within the outer edge (heights clamped)", allInside(big));
        System.out.println(String.format(Locale.ROOT, "energy ring: %d bars, %d striped, %d ops at 340 with labels", m.bars.size(), unsure, o.size()));
        System.exit(T.done());
    }

    static boolean allInside(LaneRingLayout.Model m) {
        LaneRingLayout.Geom g = LaneRingLayout.geom(170f, 2.6f, Math.min(RingOpsTest.MS.sp(10.5f), 0.085f * 170f), 4);
        for (LaneRingLayout.Op x : ops(m, 340, true)) if (x.kind == LaneRingLayout.ARC && x.on == 0f && x.r + x.w / 2f > g.outerEdge + 0.01f && x.r < g.outerEdge) return false;      // solid arcs (bars, rungs, the field); the dotted line is a line
        return true;
    }
}
