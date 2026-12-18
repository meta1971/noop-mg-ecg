package com.noop.mgecg;

import java.util.List;
import java.util.Random;

/** 0.144.0 EARLYCUE: the early 'likely unreadable' cue (EarlyCue) on SYNTHETIC R16 frames only (SynthEcg; no owner reading in the repository), with the progress / result bytes
 *  set as the strap sends them; the screen words (EcgPage.cueText); the hooks (Live500, EcgPage) and that nothing is stored. Draft by agent deepecg (17 Dec 2026), 12 checks there. */
public final class EarlyCueTest {
    private EarlyCueTest() {}

    static final String SRC = "app/src/main/java/com/noop/mgecg/";

    /** progress 0 for the first 8 frames, then +3.3 a frame; verdict (byte 23 = code, byte 25 = 100) from frame 38. */
    static void status(List<byte[]> fs, int code) {
        for (int k = 0; k < fs.size(); k++) {
            byte[] f = fs.get(k); int p = k < 8 ? 0 : Math.min(99, (int) Math.round((k - 7) * 3.3));
            f[25] = (byte) p; f[23] = 0;
            if (k >= 38) { f[25] = 100; f[23] = (byte) code; }
        }
    }
    static void put(byte[] f, int k, int raw) { raw &= 0x3FFFF; int o = 34 + 3 * k; f[o] = (byte) (0x80 | ((raw >>> 16) & 3)); f[o + 1] = (byte) ((raw >>> 8) & 0xff); f[o + 2] = (byte) (raw & 0xff); }
    /** 25-35 Hz bursts (muscle-like) from second a to b, amplitude in counts. */
    static void emg(List<byte[]> fs, int a, int b, double amp, long seed) {
        Random r = new Random(seed);
        for (int s = a; s < b && s < fs.size(); s++) {
            byte[] f = fs.get(s); double fq = 25 + 10 * r.nextDouble();
            for (int k = 0; k < 500; k++) put(f, k, EarlyCue.raw(f, k) + (int) Math.round(amp * Math.sin(2 * Math.PI * fq * k / 500.0) * (((k / 60) % 2 == 0) ? 1 : 0.2)));
        }
    }
    static EarlyCue run(List<byte[]> fs) { return run(new EarlyCue(), fs); }
    static EarlyCue run(EarlyCue c, List<byte[]> fs) { for (byte[] f : fs) c.feed(f); return c; }

    public static void main(String[] a) throws Exception {
        T.suite("EarlyCueTest");
        T.ok("the guard is on in the app", EarlyCue.STALE_DECAY);
        T.eq("threshold 0.27 / clear 0.20 (one for every copy)", "0.27/0.2", EarlyCue.T_CUE + "/" + EarlyCue.T_CLEAR);
        T.eq("guard: 750 samples (1.5 s) without a beat halve the remembered heights", "750/0.5", EarlyCue.STALE + "/" + EarlyCue.DECAY);

        List<byte[]> clean = SynthEcg.frames(1, 45, 950, 30, 1, 60, 1797000000L, false); status(clean, 1);
        EarlyCue c = run(clean);
        T.ok("clean: value under 0.27 (" + c.decidedMedian + ")", c.decidedMedian < EarlyCue.T_CUE);
        T.eq("clean: decided at progress start + 4", 12, c.decidedFrame);
        T.eq("clean: DONE at the verdict", EarlyCue.DONE, c.state());
        T.eq("clean: no show / clear line", null, c.takeLog());

        List<byte[]> noisy = SynthEcg.frames(2, 45, 950, 30, 1, 60, 1797000000L, false); status(noisy, 2); emg(noisy, 0, 45, 6000, 7);
        EarlyCue n = new EarlyCue(); int shownAt = -1; String showLine = null;
        for (int k = 0; k < noisy.size(); k++) { n.feed(noisy.get(k)); String l = n.takeLog(); if (l != null && showLine == null) showLine = l; if (shownAt < 0 && n.showing()) shownAt = k; }
        T.ok("noisy: cue shown (median " + n.decidedMedian + ")", n.decidedMedian > EarlyCue.T_CUE && shownAt >= 0);
        T.ok("noisy: shown at frame 12-13 (got " + shownAt + ")", shownAt >= 12 && shownAt <= 13);
        T.eq("noisy: not cleared", -1, n.clearedFrame);
        T.ok("noisy: one show line 'EARLY_CUE show frame=.. p5=0...' (" + showLine + ")", showLine != null && showLine.startsWith("EARLY_CUE show frame=" + shownAt + " p5=0."));
        T.eq("noisy: hidden at the verdict (DONE)", false, n.showing());
        T.ok("summary line 'EARLY_CUE p5=0... at=.. shown=1 cleared=no iv=..' (" + n.logLine() + ")", n.logLine().startsWith("EARLY_CUE p5=0.") && n.logLine().contains(" shown=1 cleared=no iv="));

        List<byte[]> clears = SynthEcg.frames(3, 45, 950, 30, 1, 60, 1797000000L, false); status(clears, 1); emg(clears, 0, 13, 6000, 9);
        EarlyCue cl = new EarlyCue(); String clearLine = null;
        for (byte[] f : clears) { cl.feed(f); String l = cl.takeLog(); if (l != null && l.startsWith("EARLY_CUE clear")) clearLine = l; }
        T.ok("noisy first 5 s of progress, then clean: shown then cleared (" + cl.decidedMedian + ", cleared " + cl.clearedFrame + ")", cl.decidedMedian > EarlyCue.T_CUE && cl.clearedFrame > cl.decidedFrame);
        T.eq("cleared: the clear line", "EARLY_CUE clear frame=" + cl.clearedFrame, clearLine);
        T.ok("cleared: the summary says so", cl.logLine().contains(" shown=1 cleared=" + cl.clearedFrame + " "));

        // the blinded detector: one huge deflection 0.5-1.5 s into the run sets the seed far above the beats
        List<byte[]> spike = SynthEcg.frames(4, 45, 950, 30, 1, 60, 1797000000L, false); status(spike, 1);
        for (int k = 100; k < 112; k++) put(spike.get(1), k, EarlyCue.raw(spike.get(1), k) + 120000);
        EarlyCue s0 = run(new EarlyCue(false), spike), s1 = run(spike);
        T.ok("start-up spike, no guard: no value (" + s0.decidedMedian + ", intervals " + s0.nIv + ")", Double.isNaN(s0.decidedMedian));
        T.ok("start-up spike, guard (the app): value under 0.27 (" + s1.decidedMedian + ")", s1.decidedMedian < EarlyCue.T_CUE);
        T.ok("no value: the summary says none", s0.logLine().startsWith("EARLY_CUE p5=none at=-1 shown=0"));

        List<byte[]> gap = SynthEcg.frames(5, 46, 950, 30, 1, 60, 1797000000L, false); gap.remove(20); status(gap, 1);
        EarlyCue g = run(gap); T.ok("missing frame: filters restart, value found (" + g.decidedMedian + ")", g.decidedMedian < EarlyCue.T_CUE);

        List<byte[]> np = SynthEcg.frames(6, 45, 950, 30, 1, 60, 1797000000L, false); for (byte[] f : np) { f[25] = 0; f[23] = 0; }
        EarlyCue q = run(np); T.ok("no progress byte: never decides", q.decidedFrame < 0 && q.state() == EarlyCue.OFF);

        // never throws; a cut, short, zero or foreign frame changes nothing
        EarlyCue z = new EarlyCue(); boolean threw = false;
        try {
            z.feed(null); z.feed(new byte[10]); z.feed(new byte[1584]); byte[] zf = new byte[1584]; zf[9] = 16; z.feed(zf);
            byte[] big = new byte[1584]; big[9] = 16; big[32] = (byte) 0xF4; big[33] = 1; for (int i = 34; i < 1534; i++) big[i] = (byte) 0xFF; for (int k = 0; k < 60; k++) z.feed(big);
            byte[] odd = noisy.get(20).clone(); odd[32] = (byte) 250; odd[33] = 0; z.feed(odd);
        } catch (Throwable t) { threw = true; }
        T.ok("cut / zero / full-scale / short-count frames: no throw", !threw);
        T.eq("... and no cue", false, z.showing());

        // reset: a new reading starts clean (Live500.reset calls it)
        EarlyCue r = run(noisy.subList(0, 20)); boolean wasOn = r.showing(); r.reset();
        T.ok("reset: the cue goes and the value is forgotten", wasOn && !r.showing() && r.state() == EarlyCue.OFF && Double.isNaN(r.decidedMedian) && r.decidedFrame == -1 && r.nIv == 0 && r.takeLog() == null);
        run(r, clean); T.ok("reset: the next reading is judged on its own frames", r.decidedMedian < EarlyCue.T_CUE && r.decidedFrame == 12);

        // ---- the screen words (EcgPage.cueText): only over NOISY or calmer hints, or none
        for (int k = 0; k < CoachRules.KINDS; k++) {
            boolean over = k == CoachRules.NONE || k >= CoachRules.NOISY;
            String[] t = EcgPage.cueText(k, true, false, 0.41);
            T.ok("cueText over " + CoachRules.NAME[k] + ": " + (over ? "the cue" : "the coach's own words"), over ? t != null && t[0].equals("Likely unreadable.") : t == null);
            T.eq("cueText off for " + CoachRules.NAME[k], null, EcgPage.cueText(k, false, true, 0.41));
        }
        T.eq("cueText body (plain words)", "Muscle noise is too high for the strap's check. Let the hand go loose, or stop and start again.", EcgPage.cueText(CoachRules.NOISY, true, false, 0.41)[1]);
        T.ok("cueText research: the check value", EcgPage.cueText(CoachRules.GOOD, true, true, 0.412)[1].endsWith(" (check 0.41)"));
        T.ok("cueText research without a value: no number", !EcgPage.cueText(CoachRules.GOOD, true, true, Double.NaN)[1].contains("(check"));
        T.ok("the card key is not a coach kind (rose by coachColour)", EcgPage.CUE_KIND >= CoachRules.KINDS && EcgPage.coachColour(EcgPage.CUE_KIND) == HealthViews.ROSE);

        // ---- hooks and FREEZE (source)
        String lv = T.text(SRC + "Live500.java"), ep = T.text(SRC + "EcgPage.java"), ec = T.text(SRC + "EarlyCue.java");
        T.eq("Live500: one feed hook, inside a try / catch, after the frame check", 1, count(lv, "CUE.feed(f)"));
        T.ok("Live500: the hook sits right after the layout check and never throws", lv.contains("if (f == null || f.length < 1584 || (f[9] & 0xFF) != 16) return 0;\n        try { CUE.feed(f); String cl = CUE.takeLog(); if (cl != null) MainActivity.appLog(cl); } catch (Throwable ignored) { }      // 0.144.0 EARLYCUE"));
        T.ok("Live500: reset() resets the cue", lv.contains("    static void reset() {\n        if (sessionMs > 0) prevSnap = snapNow();      // 0.109.0 (X7-6)\n        try { CUE.reset(); } catch (Throwable ignored) { }      // 0.144.0 EARLYCUE"));
        T.eq("EcgPage: the summary line once, in finishReading", 1, count(ep, "MainActivity.appLog(Live500.CUE.logLine())"));
        T.ok("EcgPage: no auto-restart wired to the cue", !ep.contains("CUE.showing()) start") && count(ep, "Live500.CUE.") == 5);
        String code = ec.replaceAll("(?m)^\\s*//.*$", "");
        for (String bad : new String[] { "android.", "Gatt", "writeCharacteristic", "execSQL", "insert", "SharedPreferences", "putString", "ReadingNotes", "java.io", "sendCommand", "Protocol." })
            T.ok("EarlyCue.java holds no '" + bad + "' (pure, display only, nothing stored or sent)", !code.contains(bad));
        System.exit(T.done());
    }

    static int count(String s, String sub) { int n = 0; for (int i = s.indexOf(sub); i >= 0; i = s.indexOf(sub, i + 1)) n++; return n; }
}
