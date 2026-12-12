package com.noop.mgecg;

import java.util.ArrayList;
import java.util.List;

/**
 * 0.133.0 (LIVEREAD): the live heart-rate page made readable. LiveHist (pure: the in-memory history of the page's numbers, the six tiles' words and numbers, the state line, the 5-minute
 * graph series, the movement spells, the Calm pacer and its HRV baseline) and the source guards of the new page (no words on the ring, one builder, no new strap command, the pacer stops
 * when the page is not shown).
 */
public final class LiveHistTest {
    private LiveHistTest() {}

    static final String SRC = "app/src/main/java/com/noop/mgecg/";

    static LiveCalc.Out out(boolean live, int hr, int zone, String move, double now10, double ago) {
        LiveCalc.Out o = new LiveCalc.Out();
        o.live = live; o.hr = hr; o.zone = zone; o.move = move; o.hrNow10 = now10; o.hrAgo = ago;
        o.vals = new String[] { "—", "—", "—", "—", "—", "—" };
        return o;
    }

    public static void main(String[] a) throws Exception {
        T.suite("LiveHistTest");

        // 1. the history: one snapshot a step, live builds only, 20 minutes kept
        LiveHist.clear(); LiveCalc.clear();
        long t0 = 1_800_000_000_000L;
        LiveCalc.Out lv = out(true, 72, 1, "STILL", 72, 69); lv.sigPct = 80; lv.early = 0; lv.rmssd = 44; lv.br = 14;
        T.ok("a live build adds the first snapshot", LiveHist.note(t0, lv));
        T.ok("a build a second later is not another snapshot", !LiveHist.note(t0 + 1000L, lv));
        T.ok("a build 4.7 s later is (the step has 400 ms slack)", LiveHist.note(t0 + 4700L, lv));
        T.ok("a build older than the newest is ignored", !LiveHist.note(t0 + 100L, lv));
        T.ok("a build while not live is ignored", !LiveHist.note(t0 + 20000L, out(false, 0, -1, "—", Double.NaN, Double.NaN)));
        T.ok("a null build is ignored", !LiveHist.note(t0 + 20000L, null));
        T.eq("two snapshots held", 2, LiveHist.since(0L).size());
        T.eq("the snapshot carries the numbers", 72, LiveHist.since(0L).get(0).hr);
        T.near("... HRV", 44.0, LiveHist.since(0L).get(0).rmssd, 0.001);
        T.ok("... not moving", !LiveHist.since(0L).get(0).moving);
        LiveHist.note(t0 + 25L * 60000L, lv);
        T.eq("snapshots older than 20 minutes are dropped", 1, LiveHist.since(0L).size());
        T.eq("since() keeps only the newer", 0, LiveHist.since(t0 + 26L * 60000L).size());

        // 2. rebuilt from the held frames (the page opens with the last 5 minutes already in)
        LiveHist.clear(); LiveCalc.clear();
        List<LiveCalc.Frame> fr = LiveCalcTest.rhythm(t0 - 400000L, 400.0, 70, 5.0, 14.0, 0.1, 11);
        LiveCalc.prefill(fr);
        long now = fr.get(fr.size() - 1).ms + 300L;
        LiveCalc.Frame lastF = fr.get(fr.size() - 1);
        LiveHist.Snap s0 = LiveHist.at(now);
        T.ok("at(): a snapshot for a time with frames behind it", s0 != null);
        T.eq("... the newest frame's rate", lastF.hr, s0.hr);
        T.ok("... HRV from the minute's beats", !Double.isNaN(s0.rmssd) && s0.rmssd > 0);
        T.ok("... no breathing (its estimate has a state of its own)", Double.isNaN(s0.br));
        T.ok("at(): none when the newest frame is over 10 s old", LiveHist.at(now + 60000L) == null);
        T.ok("at(): none before any frame", LiveHist.at(t0 - 700000L) == null);
        int added = LiveHist.backfill(now);
        T.ok("backfill adds about 5 minutes of steps", added >= 55 && added <= 60);
        T.eq("a second backfill adds nothing", 0, LiveHist.backfill(now));
        List<LiveHist.Snap> all = LiveHist.since(0L);
        boolean sorted = true; for (int i = 1; i < all.size(); i++) if (all.get(i).ms <= all.get(i - 1).ms) sorted = false;
        T.ok("snapshots stay in time order", sorted);
        T.ok("the oldest is about 5 minutes back", now - all.get(0).ms >= 290000L && now - all.get(0).ms <= 300000L);
        LiveHist.clear(); LiveHist.note(now - 50000L, lv); LiveHist.backfill(now);
        boolean kept = false; for (LiveHist.Snap s : LiveHist.since(0L)) if (s.ms == now - 50000L && s.hr == 72) kept = true;
        T.ok("backfill leaves a real snapshot where one exists", kept);

        // 3. the words
        T.eq("change: up", "+3 vs a minute ago", LiveHist.change(3.2, "a minute ago"));
        T.eq("change: down (ASCII hyphen)", "-2 vs 5 min", LiveHist.change(-1.6, "5 min"));
        T.eq("change: rounds to nothing", "same as start", LiveHist.change(0.4, "start"));
        T.eq("change: no number", "", LiveHist.change(Double.NaN, "start"));
        T.eq("zone 0 still", "Resting", LiveHist.stateWord(0, "STILL"));
        T.eq("zone 1 no records", "Resting", LiveHist.stateWord(1, "—"));
        T.eq("zone 1 moving", "Light activity", LiveHist.stateWord(1, "MOVING"));
        T.eq("zone 2 moving", "Moderate", LiveHist.stateWord(2, "MOVING"));
        T.eq("zone 2 arm still", "Raised, arm still", LiveHist.stateWord(2, "STILL"));
        T.eq("zone 2 no records", "Moderate", LiveHist.stateWord(2, "—"));
        T.eq("zone 3", "Hard", LiveHist.stateWord(3, "MOVING"));
        T.eq("zone 4", "Maximum", LiveHist.stateWord(4, "STILL"));
        T.eq("zone unknown", "", LiveHist.stateWord(-1, "STILL"));
        T.eq("rising at +5", "rising", LiveHist.trendWord(5.0));
        T.eq("falling at -5", "falling", LiveHist.trendWord(-5.0));
        T.eq("steady inside", "steady", LiveHist.trendWord(4.9));
        T.eq("no trend without both means", "", LiveHist.trendWord(Double.NaN));
        T.eq("the state line", "Resting  \u00b7  steady  \u00b7  +3 vs a minute ago", LiveHist.stateLine(out(true, 72, 1, "STILL", 72, 69)));
        T.eq("the state line with a fall", "Moderate  \u00b7  falling  \u00b7  -8 vs a minute ago", LiveHist.stateLine(out(true, 120, 2, "MOVING", 112, 120)));
        T.eq("the state line without the minute-ago mean", "Resting", LiveHist.stateLine(out(true, 72, 1, "STILL", 72, Double.NaN)));
        T.eq("the state line when not live", "", LiveHist.stateLine(out(false, 0, -1, "—", Double.NaN, Double.NaN)));
        T.eq("the state line when there is no zone and no means", "", LiveHist.stateLine(out(true, 72, -1, "—", Double.NaN, Double.NaN)));

        // 4. the tiles
        LiveCalc.Out to = out(true, 72, 1, "MOVING", 72, 69);
        to.vals = new String[] { "60–80 BPM", "REGULAR", "14 /MIN", "44 MS", "BEATS 80 %", "MOVING" };
        to.early = 0; to.sigPct = 80; to.rmssd = 44; to.br = 14.4;
        List<LiveCalc.Frame> f5 = new ArrayList<>(); f5.add(new LiveCalc.Frame(now - 100000L, 60, null)); f5.add(new LiveCalc.Frame(now - 50000L, 90, null)); f5.add(new LiveCalc.Frame(now - 1000L, 72, null));
        List<LiveHist.Snap> hist = new ArrayList<>();
        hist.add(new LiveHist.Snap(now - 200000L, 70, 70, 0, 40.0, 13.0, false));
        hist.add(new LiveHist.Snap(now - 100000L, 71, 90, 0, 42.0, 15.0, false));
        List<double[]> spells = new ArrayList<>(); spells.add(new double[] { -20, -10 }); spells.add(new double[] { -5, -1 });
        LiveHist.Tile[] t = LiveHist.tiles(to, hist, f5, spells, 0, now);
        T.eq("six tiles", 6, t.length);
        T.eq("tile names in band order", "HEART RATE,RHYTHM,BREATHING,HRV,SIGNAL,MOVEMENT", t[0].name + "," + t[1].name + "," + t[2].name + "," + t[3].name + "," + t[4].name + "," + t[5].name);
        T.eq("heart rate value", "72", t[0].value); T.eq("heart rate unit", "bpm", t[0].unit); T.eq("heart rate range", "60\u201390", t[0].delta);
        T.eq("rhythm: no early beats reads 0, never \"Regular\"", "0", t[1].value); T.eq("... with its unit", "early beats", t[1].unit); T.eq("rhythm: no early beats, no change text", "", t[1].delta);
        T.eq("breathing value", "14", t[2].value); T.eq("breathing unit", "/min", t[2].unit); T.eq("breathing range of the history", "13\u201315", t[2].delta);
        T.eq("HRV value", "44", t[3].value); T.eq("HRV unit", "ms", t[3].unit); T.eq("HRV against the first snapshot (3 min back)", "+4 vs 3 min", t[3].delta);
        T.eq("signal value", "80", t[4].value); T.eq("signal unit", "% timed", t[4].unit); T.eq("signal average", "avg 80 %", t[4].delta);
        T.eq("movement word", "Moving", t[5].value); T.eq("movement spells", "2 spells", t[5].delta);
        to.early = 2; to.vals[1] = "2 EARLY";
        LiveHist.Tile[] t2 = LiveHist.tiles(to, hist, f5, new ArrayList<double[]>(), 3, now);
        T.eq("rhythm: early beats", "2", t2[1].value); T.eq("... unit", "early beats", t2[1].unit); T.eq("... 5-minute count", "3 in 5 min", t2[1].delta);
        T.eq("movement: none", "none in 5 min", t2[5].delta);
        to.early = 1; T.eq("one early beat", "early beat", LiveHist.tiles(to, hist, f5, spells, 0, now)[1].unit);
        LiveCalc.Out calm = out(true, 60, 0, "STILL", 60, 60); calm.br = 6.0; calm.rmssd = 50; calm.sigPct = 100;
        LiveHist.Tile[] t3 = LiveHist.tiles(calm, new ArrayList<LiveHist.Snap>(), f5, new ArrayList<double[]>(), 0, now);
        T.eq("movement: still", "Still", t3[5].value);
        T.eq("HRV change needs an older snapshot", "", t3[3].delta);
        T.eq("breathing change needs two estimates", "", t3[2].delta);
        LiveHist.Tile[] t4 = LiveHist.tiles(out(false, 0, -1, "—", Double.NaN, Double.NaN), hist, f5, spells, 0, now);
        boolean dashes = true; for (LiveHist.Tile q : t4) if (!"—".equals(q.value) || q.unit.length() > 0 || q.delta.length() > 0) dashes = false;
        T.ok("not live: six dashes and no texts", dashes);

        // 5. the strips and the graph
        List<LiveCalc.Frame> flat = new ArrayList<>();
        for (int k = 0; k < 120; k++) flat.add(new LiveCalc.Frame(now - 120000L + k * 1000L, k < 60 ? 60 : 80, null));
        List<double[]> line = LiveHist.hrLine(flat, now);
        T.eq("one point per frame", 120, line.size());
        T.near("the first point: its own rate", 60.0, line.get(0)[1], 0.001);
        T.near("a point just after the step: the mean of the last 5 s (60, 60, 80, 80, 80)", 72.0, line.get(62)[1], 0.001);
        T.near("the newest point is 80", 80.0, line.get(119)[1], 0.001);
        T.near("the newest point sits 1 s before now", -(now - flat.get(119).ms) / 1000.0, line.get(119)[0], 0.001);
        List<double[]> br = LiveHist.series(hist, now, LiveHist.F_BR);
        T.eq("series: breathing points", 2, br.size()); T.near("... at 200 s before now", -200.0, br.get(0)[0], 0.001); T.near("... value", 13.0, br.get(0)[1], 0.001);
        hist.add(new LiveHist.Snap(now - 50000L, 70, -1, 0, Double.NaN, Double.NaN, false));
        T.eq("series: a missing value is left out", 2, LiveHist.series(hist, now, LiveHist.F_HRV).size());
        T.eq("series: signal share -1 is left out", 2, LiveHist.series(hist, now, LiveHist.F_SIG).size());

        // early beats: a planted pair of short intervals
        List<LiveCalc.Frame> eb = new ArrayList<>();
        for (int k = 0; k < 40; k++) eb.add(new LiveCalc.Frame(now - 60000L + k * 1000L, 60, new int[] { 1000 }));
        eb.add(new LiveCalc.Frame(now - 60000L + 40000L, 60, new int[] { 600, 400 }));
        for (int k = 41; k < 60; k++) eb.add(new LiveCalc.Frame(now - 60000L + k * 1000L, 60, new int[] { 1000 }));
        List<Double> tk = LiveHist.earlyTicks(eb, now);
        T.ok("early beats: the planted short intervals are ticks", tk.size() >= 1 && tk.size() <= 2);
        boolean tkIn = true; for (double x : tk) if (x > 0 || x < -300) tkIn = false;
        T.ok("... all inside the last 5 minutes, before now", tkIn);
        T.eq("a steady rhythm has no ticks", 0, LiveHist.earlyTicks(LiveCalcTest.rhythm(now - 60000L, 60.0, 70, 0.0, 14.0, 0.0, 3), now + 1000L).size());

        // movement spells
        long nowS = now / 1000L; long nowExact = nowS * 1000L;
        List<LiveSecs.Sec> secs = new ArrayList<>();
        int[] mv = { -100, -99, -98, -97, -96, -95, -80, -79, -50, -49, -45, -44, -10, -9 };      // 100-95 | 80-79 | 50-49 + 45-44 (gap of 3 s bridged) | 10-9
        for (int k = 120; k >= 1; k--) {
            LiveSecs.Sec q = new LiveSecs.Sec(); q.ts = nowS - k; q.accelG = 0.01;
            for (int m : mv) if (m == -k) q.accelG = 0.30;
            secs.add(q);
        }
        List<double[]> sp = LiveHist.moveSpans(secs, nowExact);
        T.eq("movement: four spells", 4, sp.size());
        T.near("spell 1 starts 100 s ago", -100.0, sp.get(0)[0], 0.001); T.near("spell 1 ends 94 s ago", -94.0, sp.get(0)[1], 0.001);
        T.near("spell 3 bridges a gap of 3 s: starts 50 s ago", -50.0, sp.get(2)[0], 0.001); T.near("... ends 43 s ago", -43.0, sp.get(2)[1], 0.001);
        T.near("spell 4 ends 8 s ago", -8.0, sp.get(3)[1], 0.001);
        T.eq("no records, no spells", 0, LiveHist.moveSpans(new ArrayList<LiveSecs.Sec>(), nowExact).size());
        List<LiveSecs.Sec> nan = new ArrayList<>(); LiveSecs.Sec qn = new LiveSecs.Sec(); qn.ts = nowS - 5; qn.accelG = Double.NaN; nan.add(qn);
        T.eq("a record without a movement number is not a spell", 0, LiveHist.moveSpans(nan, nowExact).size());
        List<LiveSecs.Sec> old = new ArrayList<>(); LiveSecs.Sec qo = new LiveSecs.Sec(); qo.ts = nowS - 400; qo.accelG = 0.5; old.add(qo);
        T.eq("a record older than 5 minutes is not drawn", 0, LiveHist.moveSpans(old, nowExact).size());

        // 6. Calm
        T.near("pacer: empty at the start", 0.0, LiveHist.paceSize(0L), 0.0001);
        T.near("pacer: half way in", 0.5, LiveHist.paceSize(2000L), 0.0001);
        T.near("pacer: full after 4 s", 1.0, LiveHist.paceSize(4000L), 0.0001);
        T.near("pacer: half way out (3 s into the 6 s out-breath)", 0.5, LiveHist.paceSize(7000L), 0.0001);
        T.near("pacer: empty again after 10 s", 0.0, LiveHist.paceSize(10000L), 0.0001);
        T.near("pacer: the cycle repeats", LiveHist.paceSize(1234L), LiveHist.paceSize(11234L), 0.0001);
        T.near("pacer: a negative time wraps", LiveHist.paceSize(9000L), LiveHist.paceSize(-1000L), 0.0001);
        T.ok("breathing in until 4 s", LiveHist.paceIn(3999L) && !LiveHist.paceIn(4000L) && LiveHist.paceIn(10000L));
        T.eq("word in", "Breathe in", LiveHist.paceWord(0L)); T.eq("word out", "Breathe out", LiveHist.paceWord(5000L));
        T.eq("4 s left at the start of the in-breath", 4, LiveHist.paceLeft(0L));
        T.eq("1 s left at the end of it", 1, LiveHist.paceLeft(3999L));
        T.eq("6 s left at the start of the out-breath", 6, LiveHist.paceLeft(4000L));
        T.eq("1 s left at the end of it", 1, LiveHist.paceLeft(9999L));
        T.eq("six breaths a minute", 6, (int) (60000L / (LiveHist.PACE_IN_MS + LiveHist.PACE_OUT_MS)));
        List<LiveHist.Snap> cs = new ArrayList<>();
        cs.add(new LiveHist.Snap(now - 90000L, 70, 80, 0, Double.NaN, Double.NaN, false));
        cs.add(new LiveHist.Snap(now - 60000L, 70, 80, 0, 30.0, Double.NaN, false));
        cs.add(new LiveHist.Snap(now - 30000L, 70, 80, 0, 36.0, Double.NaN, false));
        T.near("baseline: the HRV at the start when there was one", 41.0, LiveHist.baseline(cs, now - 90000L, 41.0), 0.0001);
        T.near("baseline: else the first HRV after the start", 30.0, LiveHist.baseline(cs, now - 90000L, Double.NaN), 0.0001);
        T.ok("baseline: none yet", Double.isNaN(LiveHist.baseline(cs, now - 10000L, Double.NaN)));
        List<double[]> hv = LiveHist.hrvSince(cs, now - 90000L, now);
        T.eq("HRV since the start: two points", 2, hv.size()); T.near("... the first 60 s back", -60.0, hv.get(0)[0], 0.001); T.near("... its value", 36.0, hv.get(1)[1], 0.001);

        // 7. LiveCalc.build carries the zone and the two means the state line needs
        LiveCalc.clear(); LiveCalc.resetBreath();
        List<LiveCalc.Frame> lf = LiveCalcTest.rhythm(t0 - 75000L, 75.0, 71, 0.0, 14.0, 0.0, 5);
        long n2 = lf.get(lf.size() - 1).ms + 300L;
        LiveCalc.Out ob = LiveCalc.build(n2, lf, null, null, false, LiveCalcTest.ZONE, LiveCalcTest.UTC);
        T.eq("build: zone of 71 bpm at max 167 (62..96 = zone 1)", 1, ob.zone);
        T.near("build: the mean of the last 10 s", 71.0, ob.hrNow10, 1.01);
        T.near("build: the mean 55 to 65 s ago", 71.0, ob.hrAgo, 1.01);
        LiveCalc.Out ob2 = LiveCalc.build(n2 + 30000L, lf, null, null, false, LiveCalcTest.ZONE, LiveCalcTest.UTC);
        T.eq("build: not live = no zone", -1, ob2.zone);
        T.ok("build: not live = no means", Double.isNaN(ob2.hrNow10) && Double.isNaN(ob2.hrAgo));
        List<LiveCalc.Frame> shortF = LiveCalcTest.rhythm(t0 - 20000L, 20.0, 71, 0.0, 14.0, 0.0, 5);
        LiveCalc.Out ob3 = LiveCalc.build(shortF.get(shortF.size() - 1).ms + 300L, shortF, null, null, false, LiveCalcTest.ZONE, LiveCalcTest.UTC);
        T.ok("build: no mean a minute ago before a minute of frames", Double.isNaN(ob3.hrAgo) && ob3.zone == 1);

        // 8. source guards of the page
        String hrr = T.text(SRC + "LiveHrRing.java"), lui = T.text(SRC + "LiveUi.java"), lch = T.text(SRC + "LiveCharts.java"), ls = T.text(SRC + "LiveScreen.java"), lh = T.text(SRC + "LiveHist.java"), ha = T.text(SRC + "HealthActivity.java");
        T.ok("no words or numbers written along the ring any more", !hrr.contains("drawTextOnPath") && !hrr.contains("bandWords") && hrr.contains("void setModel(LaneRingLayout.Model model)") && hrr.contains("void setLit(int lane)"));
        T.ok("the page body is built by LiveUi in liveView", ha.contains("LiveUi.addBody(this, col, lv);") && ha.contains("new LiveScreen.Controller(this, lv, maxHr())"));
        T.ok("the old four strap tiles are gone from HealthActivity", !ha.contains("lv.tileAge") && !ha.contains("lab = { \"SKIN\", \"ARM ANGLE\", \"STRAP STEPS\", \"MOVEMENT\" }"));
        T.ok("the tiles are tappable: a tap lights the band", lui.contains("v.light(k)") && ls.contains("ring.setLit(lit)"));
        T.ok("tile values are 38 sp, strap values 22 sp", lui.contains("tile(c, k, LiveHist.NAMES[k], 38,") && lui.contains("tv(c, \"\u2014\", 22, INK, 400)"));
        T.ok("the switch has Live and Calm", lui.contains("tv(c, \"Live\", 14, INK, 400)") && lui.contains("tv(c, \"Calm\", 14, MUT, 400)"));
        T.ok("the strip note and the faster-sync note are on the page", lui.contains("Strips: the last 5 minutes. Tap a tile to light its band on the ring.") && lui.contains("Faster sync is on while this screen is open"));
        T.ok("history: one note a build, a refill when the page opens and when the stored frames arrive", ls.contains("LiveHist.note(now, o);") && count(ls, "LiveHist.backfill(") == 2);
        T.ok("the pacer runs only while the page is shown and Calm is on", ls.contains("if (!on && v.pacer != null) v.pacer.run(false, 0L);") && ls.contains("if (v.pacer != null && v.mode == MODE_CALM) v.pacer.run(true, calmFrom);") && ls.contains("} else if (v.pacer != null) v.pacer.run(false, 0L);"));
        T.ok("the pacer stops when its view leaves the window", lch.contains("onDetachedFromWindow"));
        T.ok("Calm start does not build again (a second build in the second would step the breathing tracker twice)", ls.contains("showNew(lastOut, now)") && !ls.contains("try { build(now); }"));
        T.ok("LiveHist is pure (no Android)", !lh.contains("android.") && !lh.contains("import android"));
        T.ok("no strap command, no MainActivity in the new views and tests of them", !lui.contains("sendPuffinPayload") && !lui.contains("sendZeroArg") && !lch.contains("sendPuffinPayload") && !lch.contains("sendZeroArg") && !lui.contains("MainActivity") && !lch.contains("MainActivity") && !lh.contains("MainActivity"));
        T.ok("nothing is stored or sent from the history", !lh.contains("SharedPreferences") && !lh.contains("FileOutputStream") && !lh.contains("SQLite") && !lh.contains("write("));
        T.ok("the ring's bands and lane letters stay (LiveCalc.build keeps the page model)", T.text(SRC + "LiveCalc.java").contains("m.page = true; m.words = true;"));
        T.ok("values shrink to fit their tile instead of clipping (live tiles 38 to 22 sp, Calm 30 to 18 sp)", ls.contains("LiveUi.fit(v.tileVal[k], v.tileUnit[k], 38f, 22f);") && ls.contains("LiveUi.fit(v.calmVal[k], v.calmUnit[k], 30f, 18f);") && lui.contains("static void fit(TextView val, TextView unit, float maxSp, float minSp)"));
        T.ok("the change text sits on its own line and ellipsizes", lui.contains("delta[idx].setEllipsize(android.text.TextUtils.TruncateAt.END);") && !lui.contains("top.addView(delta[idx]"));
        T.ok("a tap on the tab already shown starts nothing", ls.contains("|| m == mode) return;"));
        T.ok("no 'Regular' claim on the rhythm tile", !lh.contains("t[1].value = \"Regular\""));
        T.ok("the graph breaks its fill at a gap and drops a label the foot would hit", lch.contains("{ fill.lineTo(lastX, y1); fill.close(); first = true; }") && lch.contains("boolean leftFits"));
        T.ok("the pacer ball uses the real sphere", lch.contains("LaneRingLayout.SPHERE"));

        System.exit(T.done());
    }

    static int count(String s, String sub) { int n = 0, i = 0; while ((i = s.indexOf(sub, i)) >= 0) { n++; i += sub.length(); } return n; }
}
