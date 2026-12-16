package com.noop.mgecg;

// FILE VERSION 0.141.0 (16 Dec 2026): (0.141.0 REVIEWFIX) review 141. NEW 10 (F1, KNOWN LIMIT, NOT A GATE): beats with no breathing in them (the review's probe P2 re-created: heart
// rate a random walk 67-133 bpm in 15-ms steps, 25-ms beat noise, 40 runs x 20 min, seed 141): the share of 10-s ticks with a valid fusion and with a SHOWN value is measured and
// pinned with a tolerance (a change either way means a new rule: a stillness gate, or a looser estimator), and the shown values are plausible rates. NEW 11 (N1): a clock that
// goes back 1 h (with beats in the ring, and with the ring emptied by frames without beats) then 180 s of clean 15-a-minute beats shows 15 at once; a 3-s step back starts
// nothing again. Words renewed on purpose (2, 9): kvText '15 a minute (estimate; not yet checked on you)' (F2), NEEDS 'needs 1 minute of steady beats; only meaningful while you
// keep still' and reason() 'needs 1 minute of steady beats (N s so far); only meaningful while you keep still' (F1: no stillness test live, so no claim of one).
// FILE VERSION 0.141.0 (16 Dec 2026): (0.141.0 BREATHV2) rewritten with LiveBreathRolling: BreathEst.liveFusion on the trailing 60 s every 10 s (the benchmark's scored cadence), the
// shown value = BreathEst.LiveSmoother (median of the last 3 valid values, each held at most 30 s; equal to a LiveSmoother fed the same values), the 0.2 / 0.8 smoothing and the
// ratio > 8 rule gone, the ring (window + 60 s, CAP, 300-2000 ms, time order, a clock going back), the throttle, a planted 15-a-minute rhythm in live frames, beats that stop, the
// tick = BreathEst.liveFusion on the same beats, the words (label 'Breathing (live, last minute)', the live check), thread safety, LiveHr feeding it, nothing stored or sent.
// FILE VERSION 0.141.0 (15 Dec 2026): NEW (DAYLIVE). LiveBreathRolling (300-s optical window, ratio > 8, 0.2 / 0.8 smoothing; replaced by BREATHV2 above).

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.zip.CRC32;

public final class LiveBreathRollingTest {
    private LiveBreathRollingTest() {}

    static final String SRC = "app/src/main/java/com/noop/mgecg/";
    static final long T0 = 1_797_300_000_000L;      // phone ms
    /** 0.141.0 REVIEWFIX F1: the measured shares of 10-s ticks on beats with NO breathing (section 10, the review's probe P2): fusion valid, and a value shown. A KNOWN LIMIT
     *  (live has no stillness test), pinned so that a change either way is seen; LiveBreathRolling's header gives the same numbers. */
    static final double PIN_VALID = 0.090, PIN_SHOWN = 0.181;
    static final String PIN_VALID_TXT = "9.0", PIN_SHOWN_TXT = "18.1";

    /** Live frames once a second from startMs for secs seconds: beats of mean +- amp ms at hz, each frame holding the beats that ended in its second (at most 4). Every frame's
     *  intervals also go into ft / fv as the ring times them (frame ms / 1000 + slot x 0.01) when they are not null. Returns the last frame time. */
    static long feed(LiveBreathRolling L, long startMs, int secs, double mean, double amp, double hz, boolean tick, List<Double> ft, List<Double> fv) {
        double tb = startMs / 1000.0, end = startMs / 1000.0 + secs;
        List<Integer> cur = new ArrayList<>();
        long sec = startMs / 1000L;
        long last = startMs;
        while (true) {
            double rr = mean + amp * Math.sin(2 * Math.PI * hz * tb);
            double nt = tb + rr / 1000.0;
            while ((long) Math.floor(nt) > sec) {                    // close the frames of the seconds before this beat
                int[] a = new int[cur.size()]; for (int k = 0; k < a.length; k++) a[k] = cur.get(k);
                last = (sec + 1) * 1000L;
                if (ft != null) for (int k = 0; k < a.length; k++) { ft.add(last / 1000.0 + k * 0.01); fv.add((double) a[k]); }
                if (tick) L.onBeats(last, a); else L.add(last, a);
                cur.clear(); sec++;
                if (sec >= (long) end) return last;
            }
            if (cur.size() < 4) cur.add((int) Math.round(rr));
            tb = nt;
        }
    }
    static long feed(LiveBreathRolling L, long startMs, int secs, double mean, double amp, double hz, boolean tick) { return feed(L, startMs, secs, mean, amp, hz, tick, null, null); }

    /** A fusion with the given value, valid or not (the rest of its fields do not matter to the ring). */
    static BreathEst.Fusion fu(double perMin, boolean valid) { BreathEst.Fusion f = new BreathEst.Fusion(); f.valid = valid; f.perMin = valid ? perMin : Double.NaN; f.median = perMin; f.spread = valid ? 0.5 : 3.0; return f; }

    static byte[] frame40(long unix, int hr, int[] rr) {
        byte[] f = new byte[32];
        f[0] = (byte) 0xAA; f[1] = 0x01; f[2] = 24; f[3] = 0; f[8] = 40;
        for (int k = 0; k < 4; k++) f[10 + k] = (byte) (unix >>> (8 * k));
        f[16] = (byte) hr; f[17] = (byte) rr.length;
        for (int k = 0; k < rr.length; k++) { f[18 + 2 * k] = (byte) rr[k]; f[19 + 2 * k] = (byte) (rr[k] >> 8); }
        CRC32 c = new CRC32(); c.update(f, 8, f.length - 12);
        long v = c.getValue(); for (int k = 0; k < 4; k++) f[28 + k] = (byte) (v >>> (8 * k));
        return f;
    }

    public static void main(String[] a) throws Exception {
        T.suite("LiveBreathRollingTest");
        T.ok("0: the settings: 60-s window (BreathEst.LIVE_W), a 10-s step (the benchmark's scored cadence), the ring keeps 120 s", LiveBreathRolling.WINDOW_S == 60 && LiveBreathRolling.WINDOW_S == BreathEst.LIVE_W
                && LiveBreathRolling.STEP_S == 10 && LiveBreathRolling.KEEP_MS == 120_000L && LiveBreathRolling.LIVE.windowS == 60 && LiveBreathRolling.LIVE.stepS == 10);
        T.ok("0: LiveSmoother as est2 built it: the last 3 valid values, each held under 30 s", BreathEst.LiveSmoother.SMOOTH_N == 3 && BreathEst.LiveSmoother.SMOOTH_HOLD_S == 30.0);

        // 1. the ring: 120 s, the 300-2000 ms range, time order, CAP, a clock going back
        LiveBreathRolling r = new LiveBreathRolling();
        for (int s = 0; s < 1000; s++) r.add(T0 + s * 1000L, new int[] {1000});
        T.ok("1: about 120 s kept (" + r.size() + " beats)", r.size() >= 120 && r.size() <= 122);
        T.ok("1: nothing older than 120 s", r.oldestT() >= (T0 + 999_000L) / 1000.0 - 120.0);
        T.ok("1: time order", r.ordered());
        LiveBreathRolling q = new LiveBreathRolling();
        q.add(T0, new int[] {200, 2500, 900, 300, 2000, 0, -5, 1999, 301});
        T.eq("1: only 301-1999 ms kept", 3, q.size());
        LiveBreathRolling cap = new LiveBreathRolling();
        for (int i = 0; i < 3000; i++) cap.add(T0 + 50L * i, new int[] {800, 800, 800, 800});      // 80 beats a second for 150 s
        T.eq("1: never more than CAP beats", LiveBreathRolling.CAP, cap.size());
        T.ok("1: still in time order at CAP", cap.ordered());
        LiveBreathRolling back = new LiveBreathRolling();
        for (int s = 0; s < 60; s++) back.add(T0 + s * 1000L, new int[] {1000});
        back.add(T0 + 59_000L - 10_000L, new int[] {1000});
        T.eq("1: the clock went back 10 s: the ring starts again", 1, back.size());
        back.add(T0 + 49_000L - 2_000L, new int[] {1000});
        T.ok("1: a small step back keeps order (2 beats)", back.size() == 2 && back.ordered());
        r.add(T0, null);
        T.ok("1: null frame ignored", r.ordered());

        // 2. a planted 15-a-minute rhythm in live frames: a value after a minute of beats, the 10-s throttle
        LiveBreathRolling L = new LiveBreathRolling();
        long end = feed(L, T0, 90, 923, 40, 0.25, true);
        BreathEst.Est e = L.shown(end);
        T.ok("2: a live value after 90 s", e != null);
        if (e != null) T.near("2: 15 a minute", 15.0, e.perMin, 0.4);
        T.eq("2: words, with the label (0.141.0 REVIEWFIX F2: renewed on purpose)", "15 a minute (estimate; not yet checked on you)", L.kvText(end));
        BreathEst.Fusion lf = L.latest();
        T.ok("2: the latest fusion is valid: all three estimates present and within 2 a minute", lf != null && lf.valid && lf.spread <= BreathEst.FUSION_SPREAD && !Double.isNaN(lf.spec.perMin) && !Double.isNaN(lf.ar.perMin) && !Double.isNaN(lf.count.perMin));
        long at = L.latestAtMs();
        T.ok("2: worked out at most every 10 s (last at most 10 s ago)", end - at < 10_000L && end - at >= 0);
        T.eq("2: the label follows the window", "Breathing (live, last minute)", LiveBreathRolling.LABEL);
        T.eq("2: the detail label", "Live (last minute)", LiveBreathRolling.DETAIL_LABEL);
        LiveBreathRolling th = new LiveBreathRolling();
        T.ok("2: first tick runs", th.tick(T0));
        T.ok("2: 9.999 s later: no", !th.tick(T0 + 9_999L));
        T.ok("2: 10 s later: runs", th.tick(T0 + 10_000L));
        LiveBreathRolling few = new LiveBreathRolling();
        long e4 = feed(few, T0, 40, 923, 40, 0.25, true);
        T.ok("2: under a minute of beats: no value", few.shown(e4) == null);
        T.ok("2: and the reason says so with the seconds so far (" + few.kvText(e4) + "; 0.141.0 REVIEWFIX F1: renewed on purpose)", few.kvText(e4).matches("—  \\(needs 1 minute of steady beats \\([0-9]+ s so far\\); only meaningful while you keep still\\)"));
        T.eq("2: what it needs (0.141.0 REVIEWFIX F1: renewed on purpose; live has no stillness test, so it claims none)", "needs 1 minute of steady beats; only meaningful while you keep still", LiveBreathRolling.NEEDS);

        // 3. the shown value = LiveSmoother: median of the last 3 valid values younger than 30 s; an invalid fusion adds nothing
        LiveBreathRolling sm = new LiveBreathRolling();
        sm.keepResult(fu(15, true), T0);
        T.near("3: one value: shown as it is", 15.0, sm.shown(T0).perMin, 0);
        sm.keepResult(fu(10, true), T0 + 10_000L);
        T.near("3: two values: their middle", 12.5, sm.shown(T0 + 10_000L).perMin, 1e-12);
        sm.keepResult(fu(21, true), T0 + 20_000L);
        T.near("3: three values: the median (15)", 15.0, sm.shown(T0 + 20_000L).perMin, 0);
        T.near("3: 29.999 s after the first: still the three", 15.0, sm.shown(T0 + 29_999L).perMin, 0);
        T.near("3: 30 s after the first: it has gone (10, 21 -> 15.5)", 15.5, sm.shown(T0 + 30_000L).perMin, 1e-12);
        sm.keepResult(fu(40, false), T0 + 30_000L);
        T.near("3: an invalid fusion adds nothing (15.5)", 15.5, sm.shown(T0 + 30_000L).perMin, 1e-12);
        T.ok("3: the raw latest is kept beside it (invalid)", sm.latest() != null && !sm.latest().valid);
        sm.keepResult(null, T0 + 40_000L);
        T.near("3: a window that did not qualify adds nothing either (21 alone at 40 s)", 21.0, sm.shown(T0 + 40_000L).perMin, 0);
        T.ok("3: 30 s after the last valid one: no value, a dash", sm.shown(T0 + 50_000L) == null && sm.kvText(T0 + 50_000L).startsWith("—  ("));
        LiveBreathRolling s4 = new LiveBreathRolling();
        s4.keepResult(fu(10, true), T0); s4.keepResult(fu(11, true), T0 + 1_000L); s4.keepResult(fu(12, true), T0 + 2_000L); s4.keepResult(fu(30, true), T0 + 3_000L);
        T.near("3: a fourth value pushes the oldest out (11, 12, 30 -> 12)", 12.0, s4.shown(T0 + 3_000L).perMin, 0);
        // the same as a LiveSmoother fed the same values, at the 10-s cadence (random valid / invalid values)
        LiveBreathRolling sq = new LiveBreathRolling(); BreathEst.LiveSmoother ref = new BreathEst.LiveSmoother(); Random rnd = new Random(1410); int mism = 0;
        for (int k = 0; k < 2000; k++) {
            long ms = T0 + 10_000L * k; boolean ok = rnd.nextDouble() < 0.6; double v = 8 + 12 * rnd.nextDouble();
            sq.keepResult(ok ? fu(v, true) : rnd.nextBoolean() ? fu(v, false) : null, ms);
            double want = ref.push(ms / 1000.0, ok ? v : Double.NaN), got = sq.shownValue(ms);
            if (Double.doubleToLongBits(want) != Double.doubleToLongBits(got)) mism++;
        }
        T.eq("3: shown value = BreathEst.LiveSmoother fed the same values, bit for bit (2000 steps of 10 s)", 0, mism);
        LiveBreathRolling od = new LiveBreathRolling();
        od.keepResult(fu(12, true), T0 + 10_000L); od.keepResult(fu(9, true), T0 + 5_000L);
        T.ok("3: an older result does not replace a newer one", od.latestAtMs() == T0 + 10_000L && od.shown(T0 + 10_000L).perMin == 12.0);
        T.ok("3: nothing yet: no value", new LiveBreathRolling().shown(T0) == null && new LiveBreathRolling().kvText(T0).equals("—  (" + LiveBreathRolling.NEEDS + ")"));

        // 4. the tick = BreathEst.liveFusion on the ring's beats (frame time + slot x 0.01), end = the whole second
        LiveBreathRolling L3 = new LiveBreathRolling();
        List<Double> ft = new ArrayList<>(), fv = new ArrayList<>();
        long e2 = feed(L3, T0, 100, 923, 40, 0.25, false, ft, fv);
        L3.tick(e2);
        double endS = Math.floorDiv(e2, 1000L);
        int nkeep = 0; double[] tt = new double[ft.size()], vv = new double[ft.size()];
        for (int k = 0; k < ft.size(); k++) if (ft.get(k) >= e2 / 1000.0 - 120.0) { tt[nkeep] = ft.get(k); vv[nkeep] = fv.get(k); nkeep++; }
        BreathEst.Fusion direct = BreathEst.liveFusion(tt, vv, nkeep, endS), lw = L3.latest();
        T.ok("4: the ring's tick = BreathEst.liveFusion on the same beats, bit for bit", lw != null && direct != null && lw.valid == direct.valid && Double.doubleToLongBits(lw.perMin) == Double.doubleToLongBits(direct.perMin)
                && Double.doubleToLongBits(lw.spread) == Double.doubleToLongBits(direct.spread));
        T.ok("4: = fusionB on window4's 60 s (BreathEst.fusionWindow)", direct != null && Double.doubleToLongBits(BreathEst.fusionWindow(tt, vv, nkeep, endS, 60).perMin) == Double.doubleToLongBits(direct.perMin));
        LiveBreathRolling L120 = new LiveBreathRolling(120, 10);
        long e120 = feed(L120, T0, 200, 923, 40, 0.25, true);
        T.ok("4: a 120-s ring (tests only) runs BreathEst.fusionWindow(.., 120) and shows 15", L120.shown(e120) != null && Math.abs(L120.shown(e120).perMin - 15) < 0.4 && L120.reason(e120).startsWith("needs 2 minutes"));
        T.ok("4: no beats: no fusion, no exception", BreathEst.liveFusion(new double[0], new double[0], 0, endS) == null && BreathEst.liveFusion(null, null, 0, endS) == null);

        // 5. beats that stop: the held value lasts under 30 s after the last valid one
        LiveBreathRolling st = new LiveBreathRolling();
        long e3 = feed(st, T0, 90, 923, 40, 0.25, true);
        long lastValid = st.latestAtMs();
        T.ok("5: before the stop: a value", st.shown(e3) != null && st.latest() != null && st.latest().valid);
        st.add(e3 + 15_000L, new int[0]);                       // a frame with no beats 15 s on (the strap stopped sending intervals)
        T.ok("5: a tick 15 s after the last beat runs", st.tick(e3 + 15_000L));
        T.ok("5: its window ends 15 s after the last beat: no fusion (window4's 6-s rule)", st.latest() == null);
        T.ok("5: the held value still shows (under 30 s since the last valid one)", st.shown(lastValid + 29_999L) != null);
        T.ok("5: 30 s after the last valid one: no value", st.shown(lastValid + 30_000L) == null);
        T.ok("5: reason without a running count once the beats are old", st.reason(e3 + 40_000L).equals(LiveBreathRolling.NEEDS));

        // 6. thread safety smoke test: 4 feeders and a reader
        final LiveBreathRolling M = new LiveBreathRolling();
        final AtomicLong clock = new AtomicLong(T0);
        final AtomicInteger errors = new AtomicInteger(), ticks = new AtomicInteger();
        final boolean[] stop = {false};
        Thread[] w = new Thread[4];
        for (int i = 0; i < 4; i++) {
            w[i] = new Thread(new Runnable() { @Override public void run() {
                try { for (int k = 0; k < 20000; k++) { long ms = clock.addAndGet(50L); M.onBeats(ms, new int[] {900 + (k % 50), 905}); } }
                catch (Throwable t) { errors.incrementAndGet(); }
            } });
        }
        Thread rd = new Thread(new Runnable() { @Override public void run() {
            try { while (!stop[0]) { long ms = clock.get(); if (M.tick(ms)) ticks.incrementAndGet(); M.shown(ms); M.kvText(ms); M.size(); M.reason(ms); } }
            catch (Throwable t) { errors.incrementAndGet(); }
        } });
        rd.start(); for (Thread t : w) t.start(); for (Thread t : w) t.join(); stop[0] = true; rd.join();
        T.eq("6: no exception in 4 feeders and a reader", 0, errors.get());
        T.ok("6: ring bounded (" + M.size() + ")", M.size() <= LiveBreathRolling.CAP && M.size() > 0);
        T.ok("6: ring in time order", M.ordered());
        T.ok("6: ticks throttled (" + ticks.get() + " over " + (clock.get() - T0) / 1000 + " s)", ticks.get() <= (clock.get() - T0) / 10_000L + 1);

        // 7. cost of one tick (desktop JIT)
        LiveBreathRolling[] Cs = new LiveBreathRolling[600]; long ce = 0;
        for (int k = 0; k < Cs.length; k++) { Cs[k] = new LiveBreathRolling(); ce = feed(Cs[k], T0, 120, 923, 40, 0.25, false); }
        for (int k = 0; k < 100; k++) Cs[k].tick(ce);                                   // warm-up
        long c0 = System.nanoTime(); int runs = 0, valid = 0;
        for (int k = 100; k < 600; k++) { if (Cs[k].tick(ce)) runs++; if (Cs[k].latest() != null && Cs[k].latest().valid) valid++; }
        double perTick = (System.nanoTime() - c0) / 1e6 / Math.max(1, runs);
        T.eq("7: every timed tick gave a valid fusion (a full 120-s ring)", 500, valid);
        System.out.println(String.format(java.util.Locale.UK, "  one live tick (ring copy + liveFusion on 60 s): %.3f ms on this computer, %d ticks (one every 10 s on the phone)", perTick, runs));
        T.ok("7: a tick well under 50 ms here (" + String.format(java.util.Locale.UK, "%.3f", perTick) + " ms)", runs == 500 && perTick < 50);

        // 8. LiveHr feeds it: a real CRC-checked type-40 frame (no Context needed for the ring; the database part fails quietly off the phone)
        int before = LiveBreathRolling.LIVE.size();
        LiveHr.onRealtimeFrame(null, frame40(1797300000L, 66, new int[] {910, 925}));
        T.eq("8: a valid frame's two intervals reach the live ring", before + 2, LiveBreathRolling.LIVE.size());
        byte[] bad = frame40(1797300001L, 66, new int[] {910}); bad[29] ^= 1;
        LiveHr.onRealtimeFrame(null, bad);
        T.eq("8: a frame with a bad CRC adds nothing", before + 2, LiveBreathRolling.LIVE.size());
        LiveHr.onRealtimeFrame(null, frame40(1797300002L, 0, new int[] {910}));
        T.eq("8: heart rate 0 (off the wrist): nothing", before + 2, LiveBreathRolling.LIVE.size());

        // 9. source: the hook, nothing stored, nothing sent, the estimator, the cadence and its source, the words
        String lh = T.text(SRC + "LiveHr.java"), raw = T.text(SRC + "LiveBreathRolling.java"), lb = LiveCalcTest.stripComments(raw);
        String orf = RingMeaningTest.method(lh, "static void onRealtimeFrame(final Context c, byte[] f) {");
        T.ok("9: onRealtimeFrame hands the intervals over before keep()", orf.indexOf("LiveBreathRolling.LIVE.onBeats(s.ms, s.rr);") > 0 && orf.indexOf("LiveBreathRolling.LIVE.onBeats(s.ms, s.rr);") < orf.indexOf("keep(c, s);"));
        T.ok("9: LiveHr still keeps no recent list (LiveCalcTest)", !lh.contains("RECENT") && !lh.contains("since("));
        T.ok("9: LiveBreathRolling: no Android, no files, no settings, no Bluetooth", !lb.contains("android") && !lb.contains("java.io") && !lb.contains("Preferences") && !lb.contains("Gatt") && !lb.contains("write"));
        String fh = RingMeaningTest.method(T.text(SRC + "HealthActivity.java"), "private void fillHrNow(LinearLayout p) {");
        T.ok("9: the Now card's row", fh.contains("kv(p, LiveBreathRolling.LABEL, LiveBreathRolling.LIVE.kvText(System.currentTimeMillis()));"));
        T.ok("9: the live estimate goes through BreathEst.liveFusion and the shown value through BreathEst.LiveSmoother only", lb.contains("BreathEst.liveFusion(t, v, n, end)") && lb.contains("new BreathEst.LiveSmoother()")
                && !lb.contains("opticalWindow") && !lb.contains("spectral") && !lb.contains("liveWindow"));
        T.ok("9: the 0.2 / 0.8 smoothing and the ratio > 8 rule are gone", !lb.contains("SMOOTH_NEW") && !lb.contains("LIVE_RATIO") && !lb.contains("0.8 *") && !lb.contains("ratio > "));
        T.ok("9: the header states the cadence and its source", raw.contains("CADENCE AND ITS SOURCE: 10 s is the cadence the benchmark scored") && raw.contains("a 5-s cadence was never scored"));
        T.eq("9: the live check (the shown value's benchmark figure, 82.8 % -> 83 %)", "not yet checked against a chest breathing sensor on you; on public recordings at rest 83 % within 1 a minute when shown", LiveBreathRolling.LIVE_CHECK);
        // 0.141.0 REVIEWFIX: the words claim no stillness test (F1) and label the shown number (F2)
        boolean oldClaim = false;
        for (String ln : raw.split("\n")) { String tl = ln.trim(); if (!tl.startsWith("//") && !tl.startsWith("*") && !tl.startsWith("/*") && tl.contains("of steady beats while you keep still")) oldClaim = true; }
        T.ok("9: no code line says the live value waits for stillness (F1): 'needs ... of steady beats while you keep still' is gone", !oldClaim && LiveBreathRolling.STILL_ONLY.equals("only meaningful while you keep still"));
        T.eq("9: the label after a shown live number (F2)", "(estimate; not yet checked on you)", LiveBreathRolling.UNCHECKED);
        T.ok("9: the class header states the known limit with its measured shares (not a gate)", raw.contains("KNOWN LIMIT, NOT A GATE: live breathing has NO stillness or quality test") && raw.contains("the fusion was valid in " + PIN_VALID_TXT + " % of the 10-s ticks and a value") && raw.contains("was SHOWN (smoothed) in " + PIN_SHOWN_TXT + " %"));
        T.ok("9: the Breathing dialog says live cannot tell whether you move (F1)", DayBreath.HOW.contains("\n" + DayBreath.LIVE_MOVING + "\n") && DayBreath.LIVE_MOVING.equals("Live cannot tell whether you are moving: a live number while you move, talk or work is not your breathing.")
                && !DayBreath.HOW.contains("It only shows when you have been still") && DayBreath.HOW.contains("By day it only shows after 2 still minutes."));

        // 10. 0.141.0 REVIEWFIX F1, KNOWN LIMIT, NOT A GATE: beats with NO breathing in them (heart rate a random walk 67-133 bpm in 15-ms steps, 25-ms beat noise; the review's
        //     probe P2, 40 runs x 20 min, seed 141). Live has no stillness or quality test, so the fusion is sometimes valid and a value SHOWS. Measured and pinned (PIN_*): a change
        //     either way is a new rule (a stillness gate would take it near 0; a looser fusion up). The screens say so instead of claiming a gate (NEEDS, DayBreath.LIVE_MOVING).
        Random nr = new Random(141);
        int nTicks = 0, nValid = 0, nShown = 0; double vLo = Double.POSITIVE_INFINITY, vHi = Double.NEGATIVE_INFINITY;
        for (int rep = 0; rep < 40; rep++) {
            LiveBreathRolling M2 = new LiveBreathRolling();
            long ms = T0 + rep * 10_000_000L; double hrr = 600 + nr.nextDouble() * 200, tb = ms / 1000.0;
            List<Integer> cur = new ArrayList<>(); long sec = ms / 1000L;
            for (int step = 0; step < 1200; ) {
                hrr += nr.nextGaussian() * 15; hrr = Math.max(450, Math.min(900, hrr));          // heart rate: a random walk 67-133 bpm
                double v = hrr + nr.nextGaussian() * 25;                                          // beat-to-beat noise, no breathing
                double nt = tb + v / 1000.0;
                while ((long) Math.floor(nt) > sec) {
                    int[] fr = new int[cur.size()]; for (int k = 0; k < fr.length; k++) fr[k] = cur.get(k);
                    long fms = (sec + 1) * 1000L; M2.add(fms, fr);
                    if (M2.tick(fms)) {
                        nTicks++; BreathEst.Fusion f = M2.latest(); if (f != null && f.valid) nValid++;
                        double sv = M2.shownValue(fms); if (!Double.isNaN(sv)) { nShown++; vLo = Math.min(vLo, sv); vHi = Math.max(vHi, sv); }
                    }
                    cur.clear(); sec++; step++;
                }
                if (cur.size() < 4) cur.add((int) Math.round(v));
                tb = nt;
            }
        }
        double shValid = (double) nValid / nTicks, shShown = (double) nShown / nTicks;
        System.out.println(String.format(java.util.Locale.UK, "  noise-only beats (no breathing): %d ticks, fusion valid in %.1f %%, a value SHOWN in %.1f %%, shown values %.1f-%.1f a minute (KNOWN LIMIT, not a gate)", nTicks, 100 * shValid, 100 * shShown, vLo, vHi));
        T.eq("10: 40 runs x 20 min = 4800 ten-second ticks", 4800, nTicks);
        T.near("10: KNOWN LIMIT: the fusion is valid on beats with no breathing in " + String.format(java.util.Locale.UK, "%.1f", 100 * shValid) + " % of ticks (pinned " + PIN_VALID_TXT + " % +- 2 points)", PIN_VALID, shValid, 0.02);
        T.near("10: KNOWN LIMIT: a value is SHOWN on beats with no breathing in " + String.format(java.util.Locale.UK, "%.1f", 100 * shShown) + " % of ticks (pinned " + PIN_SHOWN_TXT + " % +- 2.5 points; no gate)", PIN_SHOWN, shShown, 0.025);
        T.ok("10: the shown values are plausible breathing rates (" + String.format(java.util.Locale.UK, "%.1f-%.1f", vLo, vHi) + " a minute), so nothing on screen gives them away", nShown > 0 && vLo >= 8 && vHi <= 30);

        // 11. 0.141.0 REVIEWFIX N1: the clock goes back: the ring, the smoother, the throttle and the kept result start again, so a value comes back at once
        LiveBreathRolling cb = new LiveBreathRolling();
        long cb1 = feed(cb, T0, 180, 923, 40, 0.25, true);
        T.ok("11: before the jump: 15", cb.shown(cb1) != null && Math.abs(cb.shown(cb1).perMin - 15) < 0.4);
        long cb2 = feed(cb, cb1 - 3_600_000L, 180, 923, 40, 0.25, true);
        BreathEst.Est cbe = cb.shown(cb2);
        T.ok("11: clock back 1 h, then 180 s of clean 15-a-minute beats: 15 shows (" + (cbe == null ? "none" : String.format(java.util.Locale.UK, "%.2f", cbe.perMin)) + ")", cbe != null && Math.abs(cbe.perMin - 15) < 0.4);
        T.ok("11: the kept result is on the new clock (at most 10 s old)", cb.latestAtMs() <= cb2 && cb2 - cb.latestAtMs() < 10_000L && cb.ordered());
        LiveBreathRolling cz = new LiveBreathRolling();
        long cz1 = feed(cz, T0, 180, 923, 40, 0.25, true);
        for (int k = 1; k <= 150; k++) cz.onBeats(cz1 + k * 1000L, new int[0]);                // frames without beats for 150 s: the ring empties
        T.eq("11: frames without beats for 150 s: the ring is empty", 0, cz.size());
        long cz2 = feed(cz, cz1 + 150_000L - 3_600_000L, 180, 923, 40, 0.25, true);
        BreathEst.Est cze = cz.shown(cz2);
        T.ok("11: an EMPTY ring when the clock goes back 1 h (behind the last tick): 15 shows after 180 s (" + (cze == null ? "none" : String.format(java.util.Locale.UK, "%.2f", cze.perMin)) + ")", cze != null && Math.abs(cze.perMin - 15) < 0.4);
        LiveBreathRolling cs = new LiveBreathRolling();
        long cs1 = feed(cs, T0, 90, 923, 40, 0.25, true); long at1 = cs.latestAtMs(); int n1 = cs.size();
        cs.add(cs1 - 3_000L, new int[] {923});
        T.ok("11: a 3-s step back (a clock nudge) starts nothing again: the ring, the kept result and the value stay", cs.size() == n1 + 1 && cs.latestAtMs() == at1 && cs.shown(cs1) != null && cs.ordered());
        System.exit(T.done());
    }
}
