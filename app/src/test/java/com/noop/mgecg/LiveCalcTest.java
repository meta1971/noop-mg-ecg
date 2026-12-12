package com.noop.mgecg;

import java.util.ArrayList;
import java.util.List;
import java.util.TimeZone;
import java.util.zip.CRC32;

/**
 * 0.132.0 (LIVEPAGE): the live heart-rate page. LiveCalc (beats from the live frames, HRV, early beats, signal share, breathing (Lomb-Scargle on the joined beats), the six-band ring,
 * the off-wrist state, the pulse), LiveSecs (in-memory per-second records fed by FrameMonitor.note) and the wiring: the page on Today's Live chip and the Heart tab,
 * the 60 s refresh leaving it alone, the faster sync (the reading's near-live tail pull, no clock set, never during a reading) only while the page is on screen.
 */
public final class LiveCalcTest {
    private LiveCalcTest() {}

    static final TimeZone UTC = TimeZone.getTimeZone("UTC");
    static final LiveCalc.Zone ZONE = new LiveCalc.Zone() { @Override public int of(int hr) { return HealthModel.zoneOfHr(hr, 167); } };

    /** One CRC-valid R18 frame (124 bytes) with the fields LiveSecs reads. */
    static byte[] r18(long ts, float accel, float gx, float gy, float gz, int steps, double skin, double cell) {
        byte[] f = new byte[124];
        f[0] = (byte) 0xAA; f[1] = 1; f[2] = (byte) (116 & 0xff); f[3] = 0; f[8] = 47; f[9] = 18;
        put32(f, 15, ts); put32(f, 41, Float.floatToIntBits(accel)); put32(f, 45, Float.floatToIntBits(gx)); put32(f, 49, Float.floatToIntBits(gy)); put32(f, 53, Float.floatToIntBits(gz));
        f[57] = (byte) (steps & 0xff); f[58] = (byte) ((steps >> 8) & 0xff);
        int sk = Double.isNaN(skin) ? -5000 : (int) Math.round(skin * 100); f[73] = (byte) (sk & 0xff); f[74] = (byte) ((sk >> 8) & 0xff);
        int ce = (int) Math.round(cell * 10); f[69] = (byte) (ce & 0xff); f[70] = (byte) ((ce >> 8) & 0xff);
        CRC32 c = new CRC32(); c.update(f, 8, 124 - 12); put32(f, 120, c.getValue());
        return f;
    }
    static void put32(byte[] f, int o, long v) { f[o] = (byte) v; f[o + 1] = (byte) (v >> 8); f[o + 2] = (byte) (v >> 16); f[o + 3] = (byte) (v >> 24); }

    /** Frames of a steady rhythm with breathing at br / min (rate rises on the in-breath), one frame a second, each carrying the beats that ended in that second. */
    static List<LiveCalc.Frame> rhythm(long t0, double seconds, double hr0, double swing, double br, double missShare, long seed) {
        java.util.Random r = new java.util.Random(seed);
        List<LiveCalc.Frame> out = new ArrayList<>();
        double t = 0; List<Integer> pending = new ArrayList<>(); double nextFrame = 1.0;
        while (t < seconds) {
            double h = hr0 + swing * Math.sin(2 * Math.PI * t * br / 60.0); int rr = (int) Math.round(60000.0 / h);
            t += rr / 1000.0; pending.add(rr);
            while (t >= nextFrame) {
                int[] a = new int[0];
                if (r.nextDouble() >= missShare) { a = new int[pending.size()]; for (int k = 0; k < a.length; k++) a[k] = pending.get(k); }
                pending.clear();
                out.add(new LiveCalc.Frame(t0 + (long) (nextFrame * 1000), (int) Math.round(h), a));
                nextFrame += 1.0;
            }
        }
        return out;
    }

    public static void main(String[] a) throws Exception {
        T.suite("LiveCalcTest");

        // 1. the frame buffer
        LiveCalc.clear();
        T.ok("a frame is kept", LiveCalc.add(100000L, 70, new int[] { 850 }));
        T.ok("a frame over 1.5 s older is not", !LiveCalc.add(98000L, 70, new int[] { 850 }));
        T.ok("a frame with the same millisecond (one BLE burst) is kept, 1 ms later", LiveCalc.add(100000L, 71, new int[0]) && LiveCalc.newest().ms == 100001L);
        T.ok("a rate of 0 is not", !LiveCalc.add(101000L, 0, new int[0]));
        T.ok("a rate over 250 is not", !LiveCalc.add(101000L, 251, new int[0]));
        T.ok("a frame later is", LiveCalc.add(101000L, 72, new int[] { 840, 30000 }));
        T.eq("intervals outside 250-2500 ms are dropped", 1, LiveCalc.newest().rr.length);
        List<LiveCalc.Frame> old = new ArrayList<>(); old.add(new LiveCalc.Frame(98000L, 69, new int[] { 870 })); old.add(new LiveCalc.Frame(100500L, 69, new int[] { 870 }));
        T.eq("prefill merges frames at times not held", 2, LiveCalc.prefill(old));
        T.eq("buffer in time order after prefill", 98000L, LiveCalc.frames(0, Long.MAX_VALUE).get(0).ms);
        T.eq("the merged frame sits between", 100500L, LiveCalc.frames(100200L, 100900L).get(0).ms);
        T.eq("a frame at a time already held is not merged twice", 0, LiveCalc.prefill(old));
        LiveCalc.add(100000L + LiveCalc.KEEP_MS + 5000L, 70, new int[0]);
        T.eq("frames older than 6 minutes leave the buffer", 1, LiveCalc.frames(0, Long.MAX_VALUE).size());

        // 2. beats from frames
        List<LiveCalc.Frame> fr = new ArrayList<>();
        fr.add(new LiveCalc.Frame(10000L, 74, new int[] { 800, 820 }));
        fr.add(new LiveCalc.Frame(11000L, 74, new int[] { 810 }));
        fr.add(new LiveCalc.Frame(12000L, 74, new int[0]));
        fr.add(new LiveCalc.Frame(13000L, 74, new int[] { 560 }));
        List<LiveCalc.Beat> b = LiveCalc.beats(fr);
        T.eq("4 beats", 4, b.size());
        T.eq("the frame's last interval ends at the frame", 10000L, b.get(1).endMs);
        T.eq("the interval before it ends one interval earlier", 9180L, b.get(0).endMs);
        T.ok("next frame's beat joins and is chained by its own interval", b.get(2).joined && b.get(2).endMs == 10810L);
        T.ok("after a frame without intervals the beat does not join and ends at its frame", !b.get(3).joined && b.get(3).endMs == 13000L);
        T.ok("560 ms against a median of 810 = early, joined or not", b.get(3).early);
        List<LiveCalc.Frame> fe = new ArrayList<>();
        long tt = 20000L; int[] seq = { 1000, 1000, 1000, 1000, 700, 1300, 1000, 1000 };
        for (int v : seq) { tt += v; fe.add(new LiveCalc.Frame(tt, 60, new int[] { v })); }
        List<LiveCalc.Beat> be = LiveCalc.beats(fe);
        T.ok("700 after 1000 = early", be.get(4).early && be.get(4).odd);
        T.ok("1300 after 700 = odd (late), not early", be.get(5).odd && !be.get(5).early);
        T.ok("the 1000 after the pause is not early (median, not the pause)", !be.get(6).early && !be.get(6).odd);
        T.eq("one early beat", 1, LiveCalc.earlyBeats(be));
        List<LiveCalc.Frame> fl = new ArrayList<>(); fl.add(new LiveCalc.Frame(10000L, 70, new int[] { 850 })); fl.add(new LiveCalc.Frame(11000L, 70, new int[] { 2400 }));
        T.ok("a chain that would end 1.25 s after its frame arrived is re-anchored at the frame", LiveCalc.beats(fl).get(1).endMs == 11000L && !LiveCalc.beats(fl).get(1).joined);
        int[] rg = LiveCalc.hrRange(be);
        T.eq("rate range leaves out the early beat and its neighbour", 60, rg[1]);

        // 3. HRV (RMSSD, 12 % rule, beats next to an odd one left out)
        List<LiveCalc.Frame> fa = new ArrayList<>();
        tt = 0L; for (int k = 0; k < 40; k++) { int v = k % 2 == 0 ? 1000 : 1040; tt += v; fa.add(new LiveCalc.Frame(tt, 59, new int[] { v })); }
        T.near("alternating 1000 / 1040 ms: RMSSD 40", 40.0, LiveCalc.rmssd(LiveCalc.beats(fa)), 1e-9);
        List<LiveCalc.Frame> fb = new ArrayList<>(fa); tt += 600; fb.add(new LiveCalc.Frame(tt, 59, new int[] { 600 }));
        for (int k = 0; k < 4; k++) { int v = k % 2 == 0 ? 1000 : 1040; tt += v; fb.add(new LiveCalc.Frame(tt, 59, new int[] { v })); }
        T.near("an early beat does not raise it", 40.0, LiveCalc.rmssd(LiveCalc.beats(fb)), 1e-9);
        List<LiveCalc.Frame> fc = new ArrayList<>(); tt = 0L; for (int k = 0; k < 6; k++) { tt += 1000; fc.add(new LiveCalc.Frame(tt, 60, new int[] { 1000 })); }
        T.ok("under 10 differences = NaN", Double.isNaN(LiveCalc.rmssd(LiveCalc.beats(fc))));
        List<LiveCalc.Frame> fd = new ArrayList<>(); tt = 0L; for (int k = 0; k < 30; k++) { int v = k % 2 == 0 ? 1000 : 1150; tt += v; fd.add(new LiveCalc.Frame(tt, 55, new int[] { v })); }
        T.ok("differences of 15 % are all left out", Double.isNaN(LiveCalc.rmssd(LiveCalc.beats(fd))));

        // 4. signal share
        List<LiveCalc.Frame> fs = new ArrayList<>(); for (int k = 0; k < 10; k++) fs.add(new LiveCalc.Frame(1000L * (k + 1), 70, k < 6 ? new int[] { 850 } : new int[0]));
        T.eq("6 of 10 frames carried beat times = 60 %", 60, LiveCalc.signalPct(fs));
        T.eq("no frames = -1", -1, LiveCalc.signalPct(new ArrayList<LiveCalc.Frame>()));

        // 5. breathing: Lomb-Scargle on the joined beats (two estimates a second apart must agree before it shows)
        long now0 = 1797000000000L;
        List<LiveCalc.Frame> rh = rhythm(now0 - 90000L, 90.0, 71, 6.5, 14.0, 0.0, 3);
        LiveCalc.resetBreath();
        List<LiveCalc.Beat> rb = LiveCalc.beats(rh);
        double b1 = LiveCalc.breathUpdate(rb);
        List<LiveCalc.Frame> rh2 = rhythm(now0 - 89000L, 90.0, 71, 6.5, 14.0, 0.0, 3);
        double b2 = LiveCalc.breathUpdate(LiveCalc.beats(rh2));
        T.ok("first estimate alone is not shown", Double.isNaN(b1));
        T.near("breathing 14 / min read back", 14.0, b2, 1.0);
        LiveCalc.resetBreath();
        List<LiveCalc.Frame> flat = rhythm(now0 - 90000L, 90.0, 60, 0.0, 14.0, 0.0, 4);
        LiveCalc.breathUpdate(LiveCalc.beats(flat)); double b3 = LiveCalc.breathUpdate(LiveCalc.beats(flat));
        T.ok("no breathing swing = no number", Double.isNaN(b3));

        // 6. the ring: six bands, words, numbers, taps, movement, the ball
        LiveCalc.resetBreath();
        List<LiveCalc.Frame> live = rhythm(now0 - 75000L, 75.0, 71, 6.5, 14.0, 0.17, 5);
        long now = live.get(live.size() - 1).ms + 300L;
        List<LiveSecs.Sec> secs = new ArrayList<>();
        for (int k = 60; k >= 4; k--) { LiveSecs.Sec q = new LiveSecs.Sec(); q.ts = now / 1000L - k; q.accelG = k < 12 ? 0.30 : 0.01; q.gz = 1; secs.add(q); }
        long[] taps = { now - 30000L, now - 90000L };
        LiveCalc.build(now - 1000L, live.subList(0, live.size() - 1), secs, taps, false, ZONE, UTC);
        LiveCalc.Out o = LiveCalc.build(now, live, secs, taps, false, ZONE, UTC);
        T.eq("six lanes", 6, o.m.lanes.length);
        T.eq("lane words in order", "HEART RATE,RHYTHM,BREATHING,HRV,SIGNAL,MOVEMENT", String.join(",", o.words));
        T.ok("live", o.live);
        T.eq("ball: the newest frame's rate", String.valueOf(live.get(live.size() - 1).hr), o.m.big);
        T.eq("ball label", "HEART RATE", o.m.label);
        T.ok("page ring (thicker bands)", o.m.page);
        T.eq("one tap inside the minute", 1, o.m.dots.size());
        T.near("the tap sits 30 s ago on the axis", 30.0, o.m.dots.get(0).at, 0.01);
        int[] perLane = new int[6]; for (LaneRingLayout.Blk k : o.m.blocks) perLane[k.lane]++;
        T.ok("every lane has blocks", perLane[0] > 40 && perLane[1] > 40 && perLane[2] > 40 && perLane[3] > 20 && perLane[4] > 40 && perLane[5] > 40);
        int dark = 0; for (LaneRingLayout.Blk k : o.m.blocks) if (k.lane == 4 && k.alpha < 0.2f) dark++;
        T.ok("signal band: dark seconds where frames carried no beat time", dark >= 4);
        T.ok("signal number", o.vals[4].startsWith("BEATS ") && o.vals[4].endsWith(" %"));
        T.ok("signal share near 83 %", o.sigPct >= 70 && o.sigPct <= 95);
        T.eq("moving in the last 10 s of records", "MOVING", o.vals[5]);
        T.ok("heart-rate range number", o.vals[0].endsWith(" BPM") && o.vals[0].contains("–"));
        T.ok("HRV number in ms", o.vals[3].endsWith(" MS") || o.vals[3].equals("—"));
        T.ok("breathing number", o.vals[2].endsWith(" /MIN") || o.vals[2].equals("—"));
        boolean zoneOk = true; for (LaneRingLayout.Blk k : o.m.blocks) if (k.lane == 0 && k.col != LiveCalc.zoneCol(1) && k.col != LiveCalc.zoneCol(2) && k.col != LiveCalc.zoneCol(0)) zoneOk = false;
        T.ok("heart-rate band in the person's zone colours", zoneOk);
        T.ok("rrNow from the newest beat", o.rrNow > 700 && o.rrNow < 1000);
        List<LiveSecs.Sec> still = new ArrayList<>(); for (LiveSecs.Sec q : secs) { LiveSecs.Sec c = new LiveSecs.Sec(); c.ts = q.ts; c.accelG = 0.01; still.add(c); }
        T.eq("still", "STILL", LiveCalc.build(now, live, still, null, false, ZONE, UTC).vals[5]);
        T.eq("no records = a dash", "—", LiveCalc.build(now, live, null, null, false, ZONE, UTC).vals[5]);

        // 7. no live frame for 10 s
        long later = now + 12000L;
        LiveCalc.Out off = LiveCalc.build(later, live, secs, taps, false, ZONE, UTC);
        T.ok("not live after 10 s without a frame", !off.live);
        T.eq("ball says no live beats", "NO LIVE BEATS", off.m.label);
        T.eq("ball number is a dash", "—", off.m.big);
        T.ok("ball grey", off.m.col == LiveCalc.C_OFF);
        T.ok("signal word says when it stopped", off.vals[4].startsWith("STOPPED "));
        T.eq("other numbers are dashes", "—", off.vals[0]);
        T.eq("off-wrist event names it", "OFF WRIST", LiveCalc.build(later, live, secs, taps, true, ZONE, UTC).m.label);
        T.eq("no frames at all", "waiting for the strap", LiveCalc.build(later, new ArrayList<LiveCalc.Frame>(), null, null, false, ZONE, UTC).m.sub);

        // 8. the pulse
        T.near("pulse at the beat start", 1.0, LiveCalc.pulseScale(0.0), 1e-9);
        T.near("pulse peak 5.5 % at 12 % of the beat", 1.055, LiveCalc.pulseScale(0.12), 1e-6);
        T.ok("pulse back near 1 at the end of the beat", LiveCalc.pulseScale(0.99) < 1.003);
        T.near("outside the beat", 1.0, LiveCalc.pulseScale(1.2), 1e-9);
        T.eq("next pulse one interval on", 10800L, LiveCalc.nextPulse(10000L, 10100L, 800));
        T.eq("a clock far behind restarts at now", 20000L, LiveCalc.nextPulse(10000L, 20000L, 800));
        T.eq("intervals are clamped to 300 ms", 10300L, LiveCalc.nextPulse(10000L, 10100L, 100));
        T.eq("steps today", 1200, LiveCalc.stepsToday(4200, 3000));
        T.eq("steps today across the 16-bit wrap", 600, LiveCalc.stepsToday(100, 65036));
        T.eq("a counter restart gives no number", -1, LiveCalc.stepsToday(100, 3000));
        T.eq("a wrap from a mid-range start still counts", 17536, LiveCalc.stepsToday(2000, 50000));

        // 9. LiveSecs: decode, feed, range, pruning, the battery temperature bands
        LiveSecs.clear();
        long ts = 1797000000L;
        byte[] f1 = r18(ts, 0.25f, 0.1f, 0.34f, 0.93f, 4005, 32.26, 26.8);
        LiveSecs.feed(ts * 1000L + 4000L, f1);
        LiveSecs.Sec n = LiveSecs.newest();
        T.ok("a CRC-valid R18 is kept", n != null && n.ts == ts);
        T.near("movement g", 0.25, n.accelG, 1e-6);
        T.eq("steps", 4005, n.steps);
        T.near("skin", 32.26, n.skinC, 1e-9);
        T.near("battery cell", 26.8, n.cellC, 1e-9);
        T.near("arm angle from gravity", Math.toDegrees(Math.acos(0.93 / Math.sqrt(0.01 + 0.34 * 0.34 + 0.93 * 0.93))), n.tiltDeg(), 0.01);
        byte[] bad = f1.clone(); bad[60] ^= 1;
        LiveSecs.feed(ts * 1000L, r18(ts + 1, 0.1f, 0, 0, 1, 1, 30, 20).clone()); LiveSecs.Sec n2 = LiveSecs.newest();
        T.eq("newer record becomes the newest", ts + 1, n2.ts);
        LiveSecs.clear(); LiveSecs.feed(ts * 1000L, bad);
        T.ok("a frame with a bad CRC is not kept", LiveSecs.newest() == null);
        T.ok("skin unavailable = NaN", Double.isNaN(LiveSecs.decode(r18(ts, 0, 0, 0, 1, 0, Double.NaN, 25), 0L).skinC));
        byte[] two = new byte[248]; System.arraycopy(r18(ts + 2, 0, 0, 0, 1, 0, 30, 25), 0, two, 0, 124); System.arraycopy(r18(ts + 3, 0, 0, 0, 1, 0, 30, 25), 0, two, 124, 124);
        LiveSecs.feed(ts * 1000L + 5000L, two);
        T.eq("two frames in one run both kept", 2, LiveSecs.range(ts, ts + 10).size());
        T.ok("a record stamped far in the future is not kept", LiveSecs.range(ts + 900, ts + 1000).isEmpty() && rangeAfterFuture(ts));
        LiveSecs.clear();
        for (int k = 0; k < 700; k++) LiveSecs.feed((ts + 700) * 1000L, r18(ts + k, 0, 0, 0, 1, k, 30, 25));
        T.ok("at most 600 records and 10 minutes kept", LiveSecs.range(0, Long.MAX_VALUE).size() <= 601 && LiveSecs.range(0, ts + 98).isEmpty());
        T.eq("cool at 20.1 C", "cool", LiveSecs.cellZoneWord(20.1));
        T.eq("normal at 25 C", "normal", LiveSecs.cellZoneWord(25.0));
        T.eq("hot at 39.6 C", "hot", LiveSecs.cellZoneWord(39.6));

        // 10. FrameMonitor feeds LiveSecs; other frame types do not
        LiveSecs.clear();
        FrameMonitor.note(ts * 1000L + 3000L, "0005", r18(ts + 5, 0.05f, 0, 0, 1, 77, 31, 24));
        T.eq("FrameMonitor.note hands a type-47 frame to LiveSecs", ts + 5, LiveSecs.newest() == null ? -1L : LiveSecs.newest().ts);
        byte[] t40 = new byte[32]; t40[0] = (byte) 0xAA; t40[1] = 1; t40[2] = 24; t40[8] = 40;
        LiveSecs.clear(); FrameMonitor.note(ts * 1000L, "0005", t40);
        T.ok("a live heart-rate frame is not a per-second record", LiveSecs.newest() == null);

        // 10b. LiveHr keeps every live frame in memory with an arrival number (two frames in one burst both reach the page)
        List<LiveHr.Sample> before = LiveHr.since(0L);
        long seq0 = before.isEmpty() ? 0L : before.get(before.size() - 1).seq;
        LiveHr.onRealtimeFrame(null, t40(72, new int[] { 830, 845 }));
        LiveHr.onRealtimeFrame(null, t40(73, new int[] { 820 }));
        List<LiveHr.Sample> got = LiveHr.since(seq0);
        T.eq("two frames back to back: both kept", 2, got.size());
        T.ok("arrival numbers rise", got.size() == 2 && got.get(1).seq == got.get(0).seq + 1);
        T.ok("intervals kept in ms with the type-40 flag", got.size() == 2 && got.get(0).rr.length == 2 && got.get(0).rr[1] == 845 && (got.get(0).flags & 0x100) != 0);
        byte[] badCrc = t40(74, new int[] { 800 }); badCrc[16] ^= 1;
        LiveHr.onRealtimeFrame(null, badCrc);
        T.eq("a frame with a bad CRC is not kept", 2, LiveHr.since(seq0).size());

        // 11. colours, wiring and the faster sync (source guards)
        String hg = T.text("app/src/main/java/com/noop/mgecg/HeartGraph.java");
        T.ok("LiveCalc.ZONE_COL equals HeartGraph.ZONE_COL", hg.contains("static final int[] ZONE_COL = {0xFF6A73F2, 0xFF4CB4FF, 0xFF2EE0B8, 0xFFF2B35B, 0xFFFF6B6B};"));
        String ha = T.text("app/src/main/java/com/noop/mgecg/HealthActivity.java");
        T.ok("render draws the live page for ringPage LIVE_PAGE", ha.contains("default: v = ringPage == LIVE_PAGE ? liveView() : ringPage >= 0 ? ringPageView(ringPage) : todayTab();"));
        T.ok("LIVE_PAGE is not a ring number (0-6)", ha.contains("static final int LIVE_PAGE = 7;"));
        T.ok("Today's head carries the Live HR chip", ha.contains("\"Today\", liveAndLink()));") && ha.contains("smallChip(\"\\u2665  Live HR\")"));
        T.ok("the link chip stays on Today's head", ha.contains("r.addView(linkChip(), new LinearLayout.LayoutParams(-2, -2));"));
        T.ok("the Live chip opens the page", ha.contains("lc.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { showLive(); } });"));
        T.ok("the Heart tab row opens the page", ha.contains("\"Live heart rate ›\""));
        T.ok("the 60 s refresh leaves the live page alone", ha.contains("if (!(tab == 0 && ringPage == LIVE_PAGE)) renderKeepScroll();"));
        T.ok("the page root runs only while shown", ha.contains("new LiveScreen.Root(this, ctl)"));
        String ls = T.text("app/src/main/java/com/noop/mgecg/LiveScreen.java");
        T.ok("every frame is taken by arrival number, bursts included", ls.contains("for (LiveHr.Sample s : LiveHr.since(lastSeq)) {"));
        T.ok("frames merged when the page shows are not fed twice (lastSeq moves to the newest held)", ls.contains("lastSeq = Math.max(lastSeq, nw.seq);"));
        T.ok("the live pull leaves the 30-min pull timer alone", !T.text("app/src/main/java/com/noop/mgecg/MainActivity.java").substring(T.text("app/src/main/java/com/noop/mgecg/MainActivity.java").indexOf("private void liveTailStart()")).substring(0, 700).contains("setLastPullMs"));
        T.ok("breathing starts fresh each time the page shows", ls.contains("LiveCalc.resetBreath();"));
        T.ok("the loop keeps the faster sync every 2 s", ls.contains("if (now - lastKeep >= 2000L) { lastKeep = now; try { MainActivity.liveTailKeep(); }"));
        T.ok("the loop stops when not visible", ls.contains("if (!on) return;") && ls.contains("ctl.visible(vis == VISIBLE && getWindowToken() != null)") && ls.contains("onDetachedFromWindow() { ctl.visible(false);"));
        String ma = T.text("app/src/main/java/com/noop/mgecg/MainActivity.java");
        T.ok("each tail pull is kept only by its owner (a reading never adopts the live page's pull)", ma.contains("boolean live = liveTailGen == pullGeneration; return (live ? liveTailActive() : ecgTailActive()) ? Integer.MAX_VALUE : MAX_HISTORY_AUTO_CONTINUES;")
                && ma.contains("boolean liveOwned = liveTailGen == pullGeneration;") && ma.contains("if (liveOwned ? liveTailActive() : ecgTailActive()) {"));
        T.ok("live tail is off during a reading, a stored-ECG fetch, 20 s after a stop and without live heart rate for 2 min",
                ma.contains("return now < liveTailUntilMs && now >= liveTailBlockUntilMs && !ecgSessionRunning && !pendingEcgStoredAnalysis && now - LiveHr.lastLiveMs() < 120000L;"));
        T.ok("a reading start ends the live page's pull first", ma.contains("private void startEcgScreenSession() {\n\n        try { endLiveTailPull(\"reading_start\"); }"));
        T.eq("both reading stops block the live tail for 20 s", 2, count(ma, "ecgSessionRunning = false; ecgStopSent = true;      // 0.108.1\n        liveTailBlockUntilMs = System.currentTimeMillis() + 20000L;"));
        T.ok("a link drop ends the live page's pull", ma.contains("logRaw(\"GATT_DISCONNECTED\");\n                mainH.post(() -> { try { endLiveTailPull(\"link_lost\"); }"));
        T.ok("endLiveTailPull ends only the live page's own pull", ma.contains("if (!pullAckActive || liveTailGen != pullGeneration) return;"));
        T.ok("re-asks posted for one pull never go out in another", ma.contains("if (pullAckActive && acGen == pullGeneration) {") && ma.contains("if (pullAckActive && tkGen == pullGeneration) {"));
        T.ok("a fresh double tap ends the reminder buzz also during a pull", ma.contains("if (id == 14 && (!pullAckActive || (payload.length >= 5 && Math.abs(System.currentTimeMillis() / 1000L - Protocol.u32le(payload, 1)) <= 15L)))"));
        T.ok("live tail lapses 8 s after the page was last on screen", ma.contains("liveTailUntilMs = System.currentTimeMillis() + 8000L;"));
        String start = ma.substring(ma.indexOf("private void liveTailStart()"), ma.indexOf("private void liveTailStart()") + 600);
        T.ok("live tail pull = the near-live pull without SET_CLOCK", start.contains("startRealHistoricalPull(true);") && !start.contains("sendRealSetClock") && !start.contains("sendZeroArg") && !start.contains("sendPuffinPayload"));
        T.ok("never starts over a running pull or before the live heart rate is armed on this link", start.contains("pullAckActive || !liveTailActive()) return;") && start.contains("if (gatt != realtimeGatt) return;"));
        String fm = T.text("app/src/main/java/com/noop/mgecg/FrameMonitor.java");
        T.ok("FrameMonitor hands type 47 to LiveSecs", fm.contains("if (type == 47) LiveSecs.feed(nowMs, f);"));
        T.ok("no new strap command anywhere in the live files", !ls.contains("sendPuffinPayload") && !ls.contains("sendZeroArg") && !T.text("app/src/main/java/com/noop/mgecg/LiveHrRing.java").contains("MainActivity"));

        System.exit(T.done());
    }

    /** A CRC-valid type-40 live heart-rate frame (32 bytes): heart rate @16, interval count @17, u16 interval words (ms) @18. */
    static byte[] t40(int hr, int[] rr) {
        byte[] f = new byte[32]; f[0] = (byte) 0xAA; f[1] = 1; f[2] = 24; f[3] = 0; f[8] = 40; f[16] = (byte) hr; f[17] = (byte) rr.length;
        for (int k = 0; k < rr.length; k++) { f[18 + 2 * k] = (byte) (rr[k] & 0xff); f[19 + 2 * k] = (byte) ((rr[k] >> 8) & 0xff); }
        CRC32 c = new CRC32(); c.update(f, 8, f.length - 12); put32(f, 28, c.getValue());
        return f;
    }

    static int count(String s, String sub) { int n = 0, i = 0; while ((i = s.indexOf(sub, i)) >= 0) { n++; i += sub.length(); } return n; }

    static boolean rangeAfterFuture(long ts) {
        LiveSecs.feed(ts * 1000L, r18(ts + 5000, 0, 0, 0, 1, 0, 30, 25));
        return LiveSecs.range(ts + 4000, ts + 6000).isEmpty();
    }
}
