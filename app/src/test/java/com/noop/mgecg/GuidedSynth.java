package com.noop.mgecg;

// FILE VERSION 0.146.0 (18 Dec 2026): (GTEST) NEW: synthetic frames (R18, R20 red / infrared, events) and a fake GuidedTest.Hooks for GuidedTestTest, TestScoreTest, Spo2CalcTest, Spo2NightTest.

import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class GuidedSynth {
    private GuidedSynth() {}

    static void u16(byte[] f, int o, int v) { f[o] = (byte) v; f[o + 1] = (byte) (v >> 8); }
    static void u32(byte[] f, int o, long v) { f[o] = (byte) v; f[o + 1] = (byte) (v >> 8); f[o + 2] = (byte) (v >> 16); f[o + 3] = (byte) (v >> 24); }
    static void s24(byte[] f, int o, int v) { f[o] = (byte) v; f[o + 1] = (byte) (v >> 8); f[o + 2] = (byte) (v >> 16); f[o + 3] = 0; }

    /** An R18 record: idx, ts, state, b82, movement bit, fit class, b105, step counter, b59, dyn_g. */
    static byte[] r18(long idx, long ts, int state, int b82, int move, int fit, int b105, int steps, int b59, double dyn) {
        byte[] f = new byte[124]; f[8] = 47; f[9] = 18;
        u32(f, 11, idx); u32(f, 15, ts);
        f[81] = (byte) ((state << 4) | (fit << 2) | (move & 1)); f[82] = (byte) b82; f[105] = (byte) b105; u16(f, 57, steps); f[59] = (byte) b59;
        u32(f, 41, Float.floatToIntBits((float) dyn));
        return f;
    }
    static byte[] r18(long idx, long ts, int state, int b82) { return r18(idx, ts, state, b82, 0, 0, 0, 0, 0, 0.005); }

    /** An R20 frame with red (block 1) and infrared (block 2) sines in slot B: values in uA = dc + ac/2 sin(2 pi f t); range 16 / 32 uA, offsets offR / offI (uA). n samples. */
    static byte[] r20(long idx, long ts, int n, double dcR, double acR, double dcI, double acI, double hz, double offR, double offI, int sample0) {
        byte[] f = new byte[AuxSummary.R20_LEN]; f[8] = 47; f[9] = 20;
        u32(f, 11, idx); u32(f, 15, ts);
        int[] rng = { 32, 16, 32, 32, 32 };
        for (int b = 0; b < 5; b++) { int o = AuxSummary.R20_BLOCK[b]; f[o] = (byte) (b == 1 || b == 2 ? n : 50); u32(f, o + 15, rng[b]); }
        u16(f, AuxSummary.R20_BLOCK[1] + 19, (int) Math.round(offR * 100)); u16(f, AuxSummary.R20_BLOCK[2] + 19, (int) Math.round(offI * 100));
        double scR = 16 / 524288.0, scI = 32 / 524288.0;
        for (int k = 0; k < n; k++) {
            double t = (sample0 + k) / 50.0, w = Math.sin(2 * Math.PI * hz * t);
            double red = dcR + acR / 2 * w, ir = dcI + acI / 2 * w;
            s24(f, AuxSummary.R20_BLOCK[1] + 221 + 4 * k, (int) Math.round((red - offR) / scR));
            s24(f, AuxSummary.R20_BLOCK[2] + 221 + 4 * k, (int) Math.round((ir - offI) / scI));
        }
        return f;
    }
    /** n consecutive R20 frames from idx0 / ts0 whose R = (acR/dcR)/(acI/dcI) is r (dc red 10 uA, dc IR 20 uA incl. the 8 uA offset). */
    static List<byte[]> r20Run(long idx0, long ts0, int n, double r) {
        List<byte[]> o = new ArrayList<>();
        double dcR = 10, dcI = 20, acI = 0.4, acR = r * (acI / dcI) * dcR;
        for (int i = 0; i < n; i++) o.add(r20(idx0 + i, ts0 + i, 50, dcR, acR, dcI, acI, 1.2, 0, 8, 50 * i));
        return o;
    }

    // ------------------------------------------------------------------ fake hooks
    static final class Hooks implements GuidedTest.Hooks {
        long now; double strapMinusPhoneS = 1000.25; boolean clock = true;
        final List<String> log = new ArrayList<>(), cues = new ArrayList<>(), marks = new ArrayList<>(), probes = new ArrayList<>(), pulls = new ArrayList<>(), stops = new ArrayList<>();
        final List<long[]> captures = new ArrayList<>(); final List<String> captureLabels = new ArrayList<>(); final List<Integer> pullEvery = new ArrayList<>(); final List<Double> alarms = new ArrayList<>();
        final List<byte[]> store = new ArrayList<>(), lastPull = new ArrayList<>(); final List<TestScore.Ev> events = new ArrayList<>();
        double[] plan = new double[0]; int captureRc, probeRc, pullRc; int state = -1;
        final Map<String, String> kv = new HashMap<>(); final File dir;
        Hooks(long now) throws Exception { this.now = now; dir = Files.createTempDirectory("gtest").toFile(); }
        @Override public long nowMs() { return now; }
        @Override public double nowStrapS() { return clock ? now / 1000.0 + strapMinusPhoneS : Double.NaN; }
        @Override public int capture(int kind, long ms, String label) { if (captureRc != 0) return captureRc; captures.add(new long[] { now, kind, ms }); captureLabels.add(label); return 0; }
        @Override public int stopCapture(String label) { stops.add(label); return 0; }
        @Override public int probe(String kind) { if (probeRc != 0) return probeRc; probes.add(now / 1000 + ":" + kind); return 0; }
        @Override public int pullNow(String why) { if (pullRc != 0) return pullRc; pulls.add(now / 1000 + ":" + why); return 0; }
        @Override public void setPullEveryMin(int n) { pullEvery.add(n); }
        @Override public void scheduleAt(double strapS, String why) { alarms.add(strapS); }
        @Override public void mark(String text) { marks.add(text); }
        @Override public void cue(String text, boolean vibrate, boolean beep) { cues.add(text); }
        @Override public void log(String keyLine) { log.add(keyLine); }
        @Override public int stateNow() { return state; }
        @Override public List<byte[]> lastPullFrames() { return new ArrayList<>(lastPull); }
        volatile String framesThread = "";      // FIX146: the thread the scorer read the frames on
        @Override public List<byte[]> framesBetween(double fromS, double toS) {
            framesThread = Thread.currentThread().getName();
            List<byte[]> o = new ArrayList<>();
            for (byte[] f : store) { long t = R18Codec.isR18(f) ? R18Codec.ts(f) : Spo2Calc.isR20(f) ? Spo2Calc.ts(f) : -1; if (t >= fromS && t <= toS) o.add(f); }
            return o;
        }
        @Override public List<TestScore.Ev> eventsBetween(double fromS, double toS) { List<TestScore.Ev> o = new ArrayList<>(); for (TestScore.Ev e : events) if (e.ts >= fromS && e.ts <= toS) o.add(e); return o; }
        @Override public double[] spo2Plan() { return plan; }
        @Override public File dir() { return dir; }
        @Override public void save(String key, String value) { kv.put(key, value); }
        @Override public String load(String key) { return kv.get(key); }
        double strapNow() { return now / 1000.0 + strapMinusPhoneS; }
        boolean logHas(String p) { for (String s : log) if (s.startsWith(p) || s.contains(p)) return true; return false; }
        int logCount(String p) { int n = 0; for (String s : log) if (s.startsWith(p)) n++; return n; }
        /** Advance the clock in steps of stepMs to t (phone ms), ticking the frame each step. */
        void runTo(long t, long stepMs) { while (now < t) { now = Math.min(t, now + stepMs); GuidedTest.tick(this); } }
        /** A pull that ends now with these frames (also kept in the store). */
        void pullEnds(List<byte[]> frames) { lastPull.clear(); lastPull.addAll(frames); store.addAll(frames); GuidedTest.afterPull(this); }
    }
}
