package com.noop.mgecg;

// FILE VERSION 0.147.0 (19 Dec 2026): (B1, X1) NEW. GuidedRun's runs H / I / X (tap-ended steps through GuidedRun.Runner) and GuidedEcg on SYNTHETIC readings: the breath-hold timeline (normal to 0:45, hold until the tap or 0:30, normal to 2:00, stops itself) and Auto-stop (coordinator MUST): runs H / I / X stay guide.active() until their own end (2:00 / 3:00), so the quality target, the 5-min cap and the lift-stop never end them early; the stored Auto-stop setting is never written.
//   the exercise timeline (still to 0:30, move until the tap or 1:30, recover to 3:00), the notes (guided_ecg codes incl. L1, BH_ / EX_ START / END in phone ms, EX_TYPE), the per-phase
//   numbers from the recorder's samples (heart rate per phase, R-R range, RMSSD, R amplitude and CV, contact losses, live SNR) and from H10 beats, the frontal axis from leads I and III,
//   in-hold minus out-hold, result 5 as 'High heart rate (readable)', the safety lines, the page hooks (source). Synthetic data only.

// FILE VERSION 0.148.0 (21 Dec 2026): (C) renewed on purpose: the strap's display labels are the IFU-aligned words of StrapWords.label (0.148.0 C); label147 / display147 / category() and their own checks unchanged.      // (after the earlier headers: an older suite checks the file starts with its own)
public final class GuidedEcgTest {
    private GuidedEcgTest() {}

    static final String SRC = "app/src/main/java/com/noop/mgecg/";
    static final long T0 = 1797600000000L;

    /** Beats at the given rate per phase window (s), R 900 uV; samples of `secs` seconds, 0.06358 uV / count. */
    static int[] ecg(int secs, double[][] rateWindows) {
        java.util.List<Double> beats = new java.util.ArrayList<Double>(); double t = 0.4;
        while (t < secs) { double bpm = 60; for (double[] w : rateWindows) if (t >= w[0] && t < w[1]) bpm = w[2]; beats.add(t); t += 60.0 / bpm; }
        int n = secs * 500; double[] uv = new double[n];
        for (double b : beats) { int c = (int) Math.round(b * 500); for (int i = Math.max(0, c - 60); i < Math.min(n, c + 140); i++) { double d = (i - c) / 500.0; uv[i] += 900 * Math.exp(-Math.pow(d / 0.010, 2)) - 200 * Math.exp(-Math.pow((d - 0.025) / 0.008, 2)) + 220 * Math.exp(-Math.pow((d - 0.25) / 0.045, 2)); } }
        java.util.Random r = new java.util.Random(4); int[] c = new int[n]; for (int i = 0; i < n; i++) c[i] = (int) Math.round((uv[i] + 5 * r.nextGaussian()) / 0.06358);
        return c;
    }
    static GuidedEcg.Recorder rec(int[] c, int offFrom, int offTo, int result, int hr) {
        GuidedEcg.Recorder r = new GuidedEcg.Recorder(); r.begin();
        for (int f = 0; f * 500 < c.length; f++) {
            int[] x = java.util.Arrays.copyOfRange(c, f * 500, f * 500 + 500); byte[] t = new byte[500];
            for (int k = 0; k < 500; k++) { int i = f * 500 + k; t[k] = (byte) (i >= offFrom && i < offTo ? 0x00 : 0x80); }
            r.feed(x, t, 500, T0 + (f + 1) * 1000L, (f + 1) * 500 >= c.length ? result : 0, hr);
        }
        r.end(); return r;
    }

    public static void main(String[] a) throws Exception {
        T.suite("GuidedEcgTest");
        timelines();
        numbers();
        hooks();
        autoStop();
        risk2();      // FINAL RISK-2 (REVIEW-CODE-2)
        System.exit(T.done());
    }

    /** The intervals (ms) of a heart rate ramping linearly from hr0 to hr1 bpm over secs, each multiplied by 1 + jitter x u (u uniform in -1..1, fixed seed). */
    static double[] ramp(double hr0, double hr1, double secs, double jitter, long seed) {
        java.util.Random r = new java.util.Random(seed); java.util.List<Double> l = new java.util.ArrayList<Double>(); double t = 0;
        while (t < secs) { double hr = hr0 + (hr1 - hr0) * t / secs; double rr = 60000.0 / hr; l.add(rr * (1 + jitter * (2 * r.nextDouble() - 1))); t += rr / 1000.0; }
        double[] o = new double[l.size()]; for (int i = 0; i < o.length; i++) o[i] = l.get(i); return o;
    }
    /** FINAL RISK-2 (REVIEW-CODE-2): exercise phases keep their beat intervals by the local +-12 % sliding rule; breath-hold keeps the accepted rule. */
    static void risk2() throws Exception {
        double[] up = ramp(70, 120, 60, 0.02, 147L);
        double[] trueRr = ramp(70, 120, 60, 0.0, 147L);
        double trueHr = 60000.0 / GuidedEcg.median(trueRr);
        double[] ex = GuidedEcg.finite(GuidedEcg.keptRr(up, true)), bh = GuidedEcg.finite(GuidedEcg.keptRr(up, false));
        T.ok("RISK-2: a 70 -> 120 bpm ramp over 60 s (2 % jitter, " + up.length + " intervals): exercise keeps at least 90 % (" + ex.length + ")", ex.length >= 0.9 * up.length);
        T.ok("RISK-2: ... and its heart rate is within 2 bpm of the true median (" + Math.round(60000.0 / GuidedEcg.median(ex) * 10) / 10.0 + " vs " + Math.round(trueHr * 10) / 10.0 + ")", Math.abs(60000.0 / GuidedEcg.median(ex) - trueHr) <= 2.0);
        double[] bhAll = GuidedEcg.keptRr(up, false);
        T.ok("RISK-2: the breath-hold rule (phase median +-20 %) drops the ramp's start at 70 bpm (" + bh.length + " of " + up.length + " kept), which is why exercise does not use it", Double.isNaN(bhAll[0]) && Double.isNaN(bhAll[1]) && bh.length < ex.length - 10);
        double[] down = ramp(120, 70, 90, 0.02, 148L), dt = ramp(120, 70, 90, 0.0, 148L); double[] exd = GuidedEcg.finite(GuidedEcg.keptRr(down, true));
        T.ok("RISK-2: a recovery ramp 120 -> 70 bpm over 90 s: at least 90 % kept, heart rate within 2 bpm", exd.length >= 0.9 * down.length && Math.abs(60000.0 / GuidedEcg.median(exd) - 60000.0 / GuidedEcg.median(dt)) <= 2.0);
        T.eq("RISK-2: keptRr(rr) is the breath-hold rule (keptRr(rr, false)) value for value", java.util.Arrays.toString(GuidedEcg.keptRr(up, false)), java.util.Arrays.toString(GuidedEcg.keptRr(up)));
        double[] ext = ramp(70, 120, 60, 0.0, 149L); int k = 40; ext[k] = ext[k] * 0.55; ext[k + 1] = ext[k + 1] * 0.45;      // an extra detection splits one interval in two
        double[] ke = GuidedEcg.keptRr(ext, true);
        T.ok("RISK-2: exercise still drops an extra detection's short + long pair and their neighbours (the local rule and the neighbour rule)", Double.isNaN(ke[k]) && Double.isNaN(ke[k + 1]) && Double.isNaN(ke[k - 1]) && Double.isNaN(ke[k + 2]) && !Double.isNaN(ke[k - 3]) && !Double.isNaN(ke[k + 4]));
        double[] oor = ramp(70, 120, 60, 0.0, 150L); oor[10] = 250; oor[20] = 2100; double[] ko = GuidedEcg.keptRr(oor, true);
        T.ok("RISK-2: exercise keeps the 300-2000 ms range", Double.isNaN(ko[10]) && Double.isNaN(ko[20]));
        // through measure(): a synthetic 60-s phase whose beats ramp 70 -> 120 bpm
        int fs = 500, n = 60 * fs; int[] cc = new int[n]; byte[] tg = new byte[n]; int[] fr = new int[n]; java.util.Arrays.fill(tg, (byte) 0x80);
        double t = 0.3; int beats = 0; java.util.List<Double> planted = new java.util.ArrayList<Double>();
        while (t < 59.7) { int k0 = (int) Math.round(t * fs); for (int q = -6; q <= 6; q++) cc[k0 + q] += (int) (14000 * (1 - Math.abs(q) / 7.0)); beats++; double hr = 70 + 50 * t / 60.0; double rr = 60.0 / hr; planted.add(rr * 1000.0); t += rr; }
        double[] pl = new double[planted.size() - 1]; for (int i = 0; i < pl.length; i++) pl[i] = planted.get(i); double plHr = 60000.0 / GuidedEcg.median(pl);
        GuidedEcg.Phase pe = new GuidedEcg.Phase(), pb = new GuidedEcg.Phase(); GuidedEcg.measure(pe, cc, tg, fr, true); GuidedEcg.measure(pb, cc, tg, fr);
        T.ok("RISK-2: measure(exercise) on a ramping phase keeps at least 90 % of the intervals (" + pe.kept + " of " + (pe.beats - 1) + ") and its HR is within 2 bpm of the planted median (" + Math.round(pe.hr) + " vs " + Math.round(plHr) + ")",
                pe.beats >= beats - 1 && pe.kept >= 0.9 * (pe.beats - 1) && Math.abs(pe.hr - plHr) <= 2.0);
        T.ok("RISK-2: measure(ph, c, t, f) (breath hold) on the same phase keeps fewer (" + pb.kept + ")", pb.kept < pe.kept);
        String g = T.text("app/src/main/java/com/noop/mgecg/GuidedEcg.java");
        T.ok("RISK-2: analyse() passes the run's kind (exercise = !breath()) to measure", g.contains("measure(ph, rec.counts(r[0], r[1]), rec.tags(r[0], r[1]), rec.frames(r[0], r[1]), !breath());") && g.contains("double[] ra0 = keptRr(all, exercise);"));
    }

    /** A sink that records the run's cues, tap button changes, status lines and the stop. */
    static final class Rec implements GuidedRun.Sink {
        final java.util.List<String> cues = new java.util.ArrayList<>(), taps = new java.util.ArrayList<>(); String status = ""; boolean stopped;
        @Override public void cue(String text, String mark, int sec) { cues.add(sec + ":" + text + (mark == null ? "" : "@" + mark)); }
        @Override public void tick(String s) { status = s; }
        @Override public void stop() { stopped = true; }
        @Override public void tapStep(String label, boolean on) { taps.add(label + (on ? " on" : " off")); }
    }
    static void timelines() {
        GuidedRun.Def h = GuidedRun.byId("H"), i = GuidedRun.byId("I"), x = GuidedRun.byId("X");
        T.ok("F2: B1 / X1 are guided runs H / I / X of the existing framework (not A-G, never S)", "H".equals(h.id) && "I".equals(i.id) && "X".equals(x.id) && GuidedRun.byId("A").id.equals("A") && GuidedRun.byId("G").id.equals("G"));
        Rec r = new Rec(); GuidedRun.Runner run = new GuidedRun.Runner(h, r);
        run.tick(0.1);
        T.ok("B1: 0:00 'Breathe normally'; the safety line on the status", r.cues.get(0).equals("0:Breathe normally") && r.status.endsWith("  Sit down. Hold gently, don't strain. Stop if you feel dizzy."));
        run.tick(44.9); T.eq("B1: 0:44 nothing new", 1, r.cues.size());
        run.tick(45.0);
        T.ok("B1: 0:45 'Breathe out gently and hold' (mark BH_START), the tap button 'Breathing again'", r.cues.get(1).equals("45:Breathe out gently and hold@BH_START") && r.taps.get(0).equals("Breathing again on") && r.status.startsWith("Breathe out gently and hold. Tap 'Breathing again' when done (at most 30 s more)."));
        T.ok("B1: the tap at 1:02 ends the hold: 'Breathe normally' (mark BH_END), the button off", run.tap(62.0) && r.cues.get(2).equals("62:Breathe normally@BH_END") && r.taps.get(1).equals("Breathing again off"));
        T.ok("B1: a second tap does nothing", !run.tap(63.0));
        T.ok("B1: stops itself at 2:00", run.tick(119.9) && !run.tick(120.0) && r.stopped);
        Rec r2 = new Rec(); GuidedRun.Runner ri = new GuidedRun.Runner(i, r2); ri.tick(0); ri.tick(46); ri.tick(75.5);
        T.ok("B1: breathe-in words; no tap: the hold ends at its 30-s maximum (1:15)", r2.cues.get(1).equals("45:Breathe in gently and hold@BH_START") && r2.cues.get(2).equals("75:Breathe normally@BH_END"));
        Rec r3 = new Rec(); GuidedRun.Runner rx = new GuidedRun.Runner(x, r3); rx.tick(0); rx.tick(30); rx.tap(95); rx.tick(96);
        T.ok("X1: 'Sit still', 'Start now' (EX_START) with 'Stopped', the tap -> 'Recover, keep still' (EX_END)", r3.cues.equals(java.util.Arrays.asList("0:Sit still", "30:Start now@EX_START", "95:Recover, keep still@EX_END")) && r3.taps.get(0).equals("Stopped on")
                && r3.status.endsWith("  Stop if you get chest pain, feel faint or unusually short of breath. If chest pain does not ease within a few minutes of stopping, call 999."));
        T.ok("X1: stops itself at 3:00", rx.tick(179.9) && !rx.tick(180.0) && r3.stopped);
        Rec r4 = new Rec(); GuidedRun.Runner ry = new GuidedRun.Runner(x, r4); ry.tick(0); ry.tick(30); ry.tick(121);
        T.ok("X1: no tap: the movement ends after its 1:30 maximum (2:00)", r4.cues.get(2).equals("120:Recover, keep still@EX_END"));
        Rec r5 = new Rec(); GuidedRun.Runner ra = new GuidedRun.Runner(GuidedRun.byId("A"), r5); ra.tick(0); ra.tick(15); ra.tick(20); boolean st = ra.tick(44); boolean end = !ra.tick(45);
        T.ok("A-G unchanged: run A's two cues at 15 / 20 s, status 'Keep still', stop at 45 s, no tap", r5.cues.equals(java.util.Arrays.asList("15:Clench your LEFT fist hard", "20:Release and relax")) && st && end && r5.taps.isEmpty() && r5.status.startsWith("Keep still. The run stops by itself at 45 s"));
        GuidedEcg g = new GuidedEcg(GuidedEcg.BH_OUT, ""); g.start(T0); g.mark("BH_START", T0 + 45000L); g.mark("BH_END", T0 + 62000L);
        T.eq("B1: notes guided_ecg H-out, BH_START / BH_END in phone ms (from the run's marks)", "guided_ecg=H-out BH_START=" + (T0 + 45000L) + " BH_END=" + (T0 + 62000L), kv(g.notes(false)));
        T.eq("B1: in a lead run L1 the layout is its own note (no lead-run code)", "guided_ecg=H-in guided_ecg_layout=L1", kv(new GuidedEcg(GuidedEcg.BH_IN, "").notes(true)));
        GuidedEcg xe = new GuidedEcg(GuidedEcg.EX, "Squats"); xe.start(T0); xe.mark("EX_START", T0 + 30000L); xe.mark("EX_END", T0 + 95000L);
        T.eq("X1 (F3): notes guided_ecg X, EX_START / EX_END, EX_TYPE in its own key (never 'run')", "guided_ecg=X EX_START=" + (T0 + 30000L) + " EX_END=" + (T0 + 95000L) + " EX_TYPE=Squats", kv(xe.notes(false)));
        long[][] ph = g.phases(T0 + 120000L);
        T.eq("B1: phases BREATH / HOLD / RECOVERY from the marks", "0-45000 45000-62000 62000-120000", (ph[0][0] - T0) + "-" + (ph[0][1] - T0) + " " + (ph[1][0] - T0) + "-" + (ph[1][1] - T0) + " " + (ph[2][0] - T0) + "-" + (ph[2][1] - T0));
        T.ok("kinds: H / I / X <-> BH_OUT / BH_IN / EX", GuidedEcg.kindOf("H") == GuidedEcg.BH_OUT && GuidedEcg.kindOf("I") == GuidedEcg.BH_IN && GuidedEcg.kindOf("X") == GuidedEcg.EX && GuidedEcg.kindOf("A") == 0 && new GuidedEcg(GuidedEcg.EX, "").runId().equals("X"));
        T.eq("X1: the five exercise types", "Cycling, arm resting|Marching on the spot|Squats|Arm moving|Other", String.join("|", GuidedEcg.EX_TYPES));
        T.ok("F1: H / I / X readings out of every usual (Baseline.provoked) and Lab rows (badge LAB H / I / X); 'S' is not one of them", Baseline.provoked("H") && Baseline.provoked("I") && Baseline.provoked("X") && !Baseline.provoked("Squats") && !Baseline.provoked("S")
                && "LAB H".equals(ReadingsIndex.codeOf("", "H")) && "LAB X".equals(ReadingsIndex.codeOf("", "X")) && ReadingsIndex.kindOf("", "I") == ReadingsIndex.LAB && Baseline.provoked("A") && Baseline.provoked("G"));
    }

    static void numbers() {
        // breath hold: 60 bpm, 48 bpm in the hold (45-75 s), 66 bpm after
        int[] c = ecg(120, new double[][] { { 0, 45, 60 }, { 45, 75, 48 }, { 75, 120, 66 } });
        GuidedEcg b = new GuidedEcg(GuidedEcg.BH_OUT, ""); b.start(T0); b.mark("BH_START", T0 + 45000L); b.mark("BH_END", T0 + 75000L);
        java.util.List<GuidedEcg.Phase> ps = b.analyse(rec(c, -1, -1, 1, 58), null, T0 + 120000L);
        T.ok("B1: three phases named BREATH / HOLD / RECOVERY", ps.size() == 3 && ps.get(0).name.equals("BREATH") && ps.get(1).name.equals("HOLD") && ps.get(2).name.equals("RECOVERY"));
        T.near("B1: BREATH heart rate 60 (strap ECG beats)", 60.0, ps.get(0).hr, 1.0); T.near("B1: HOLD heart rate 48", 48.0, ps.get(1).hr, 1.0); T.near("B1: RECOVERY 66", 66.0, ps.get(2).hr, 1.0);
        T.ok("B1: R-R range in the hold about 1,250 ms; RMSSD small on a steady rhythm", Math.abs(ps.get(1).rrMin - 1250) < 15 && Math.abs(ps.get(1).rrMax - 1250) < 15 && ps.get(1).rmssd < 10 && "strap ECG beats".equals(ps.get(1).src));
        T.ok("B1: R amplitude about 900 uV (" + Math.round(ps.get(0).rAmp) + "), CV under 5 %, T positive", ps.get(0).rAmp > 700 && ps.get(0).rAmp < 1000 && ps.get(0).rCv < 0.05 && ps.get(0).tAmp > 100);
        double[][] h10 = new double[100][]; for (int i = 0; i < 100; i++) h10[i] = new double[] { i * 1.2, 1200 };
        java.util.List<GuidedEcg.Phase> ph = b.analyse(rec(c, -1, -1, 1, 58), h10, T0 + 120000L);
        T.ok("B1: with H10 beats the breath-hold numbers come from the H10", "H10".equals(ph.get(0).src) && Math.abs(ph.get(0).hr - 50) < 0.01 && ph.get(0).rrMin == 1200);
        String card = b.card(ps, 1, 58, "I", null, Double.NaN);
        T.ok("B1: card: title, safety line, phases; a single strap shows no axis rows; the strap's ONE result with its window, in the app's own words", card.startsWith("BREATH HOLD (BREATHE OUT)\nSit down. Hold gently, don't strain. Stop if you feel dizzy.") && card.contains("\n\nHOLD  (45-75 s)\nHeart rate 48 bpm") && !card.contains("axis")
                && card.endsWith("The strap's own result (one per reading; its window is about 7-37 s: the breathe-normally phase, not the hold): Sinus rhythm (result 1, heart rate 58 bpm)."));
        double[][] ax = { { 800, 300, 200, 100 }, { 700, 500, 180, 120 }, { 800, 300, 200, 100 } };
        String c2 = b.card(ps, 1, 58, "I", ax, 40.0);
        T.ok("B1: with leads I and III (L1): frontal and T (research) axes per phase; in-hold minus out-hold", c2.contains("Frontal axis " + Math.round(GuidedEcg.axisDeg(700, 500)) + " deg, T axis (research) " + Math.round(GuidedEcg.axisDeg(180, 120)) + " deg") && c2.contains("In-hold minus out-hold axis: " + Math.round(40.0 - GuidedEcg.axisDeg(700, 500)) + " deg"));
        T.near("axis: lead I only -> 30 deg", 30.0, GuidedEcg.axisDeg(1, 0), 1e-9); T.near("axis: lead III only -> 90 deg", 90.0, GuidedEcg.axisDeg(0, 1), 1e-9); T.near("axis: I = III -> 60 deg (lead II)", 60.0, GuidedEcg.axisDeg(1, 1), 1e-9);
        T.ok("axis: a missing lead -> NaN", Double.isNaN(GuidedEcg.axisDeg(Double.NaN, 1)) && Double.isNaN(GuidedEcg.axisDeg(0, 0)));

        // exercise: 70 bpm still, 115 bpm moving (30-100 s), a 1-s contact loss at 50 s, recovery 90
        int[] e = ecg(180, new double[][] { { 0, 30, 70 }, { 30, 100, 115 }, { 100, 180, 90 } });
        GuidedEcg x = new GuidedEcg(GuidedEcg.EX, "Marching on the spot"); x.start(T0); x.mark("EX_START", T0 + 30000L); x.mark("EX_END", T0 + 100000L);
        java.util.List<GuidedEcg.Phase> xs = x.analyse(rec(e, 50 * 500, 51 * 500, 5, 112), new double[][] { { 10, 860 }, { 11, 860 }, { 12, 860 }, { 13, 860 }, { 14, 860 }, { 15, 860 } }, T0 + 180000L);
        T.ok("X1: phases STILL / MOVE / RECOVERY", xs.get(0).name.equals("STILL") && xs.get(1).name.equals("MOVE") && xs.get(2).name.equals("RECOVERY"));
        T.near("X1: MOVE heart rate from the strap ECG beats 115", 115.0, xs.get(1).ecgHr, 2.0);
        T.ok("X1: one contact loss of 1.0 s in MOVE, none elsewhere", xs.get(1).lossN == 1 && Math.abs(xs.get(1).lossS - 1.0) < 1e-9 && xs.get(0).lossN == 0 && xs.get(2).lossN == 0);
        T.ok("X1: beats found per phase (STILL about 35)", Math.abs(xs.get(0).beats - 35) <= 2);
        T.ok("X1: live SNR per phase (clean synthetic: 30 or more)", xs.get(0).snr >= 30);
        T.ok("X1: the H10 heart rate in STILL (70 bpm from 860 ms beats), none in MOVE", Math.abs(xs.get(0).h10Hr - 60000.0 / 860) < 0.01 && Double.isNaN(xs.get(1).h10Hr));
        String xc = x.card(xs, 5, 112, "I", null, Double.NaN);
        T.ok("X1: card: safety line, H10 / our beats per phase, SNR words, contact losses, the strap's ONE result (result 5 in the app's own words)", xc.startsWith("EXERCISE ECG: MARCHING ON THE SPOT\nStop if you get chest pain, feel faint or unusually short of breath. If chest pain does not ease within a few minutes of stopping, call 999.")
                // was: && xc.contains("H10 not recording") && xc.contains("(30 or more: clean)") && xc.contains("contact lost 1 time, 1.0 s") && xc.endsWith("The strap's own result (one per reading; its window is about 7-37 s: mostly the sit-still phase): High heart rate (readable) (result 5, heart rate 112 bpm)."));      // 0.148.0 C (was)
                && xc.contains("H10 not recording") && xc.contains("(30 or more: clean)") && xc.contains("contact lost 1 time, 1.0 s") && xc.endsWith("The strap's own result (one per reading; its window is about 7-37 s: mostly the sit-still phase): High heart rate, AFib not detected (result 5, heart rate 112 bpm)."));      // 0.148.0 C
        // was: T.eq("result labels are the app's own (StrapVerdict.category), one label across screens", StrapVerdict.category(4, 110) + " (result 4, heart rate 110 bpm)", GuidedEcg.strapResult(4, 110));      // 0.148.0 C (was)
        T.eq("result labels are the app's own (StrapVerdict.category), one label across screens", StrapWords.label(4, 110) + " (result 4, heart rate 110 bpm)", GuidedEcg.strapResult(4, 110));      // 0.148.0 C
        // was: T.ok("result 5 at 100-150 bpm: the one result-5 label 'High heart rate (readable)' (FIX-B TN, SMOKE-1), never an error word", GuidedEcg.strapResult(5, 120).startsWith(StrapVerdict.HIGH_READABLE) && !GuidedEcg.strapResult(5, 120).toLowerCase(java.util.Locale.UK).contains("error"));      // 0.148.0 C (was)
        T.ok("result 5 at 100-150 bpm: StrapWords.label (0.148.0 C: 'High heart rate, AFib not detected'), never an error word", GuidedEcg.strapResult(5, 120).startsWith(StrapWords.label(5, 120)) && !GuidedEcg.strapResult(5, 120).toLowerCase(java.util.Locale.UK).contains("error"));      // 0.148.0 C
    }

    static void hooks() throws Exception {
        String ep = T.text(SRC + "EcgPage.java"), lv = T.text(SRC + "Live500.java"), ge = T.text(SRC + "GuidedEcg.java").replaceAll("(?m)^\\s*//.*$", ""), gr = T.text(SRC + "GuidedRun.java");
        T.ok("hooks (F2): the Lab lists runs H / I / X through startRun (cuff before / after and the get-ready kept, F6); X picks its type first", ep.contains("for (final String gid : new String[] { \"H\", \"I\", \"X\" })") && ep.contains("if (\"X\".equals(gid)) gecgType147(); else startRun(gid);") && ep.contains("startRun(\"X\"); }).show();"));
        T.ok("hooks: the run's cues carry the phase marks and the one cue slot; the tap ends the step through GuidedRun", ep.contains("try { gecgCue147(text, mark); } catch (Throwable ignored) { }") && ep.contains("@Override public void tapStep(String label, boolean on) { gecgTapShow147(label, on); }") && ep.contains("if (guide.tap()) {"));
        T.ok("hooks: notes and card at the end; no auto-send after it (its card stays)", ep.contains("if (gecg != null) { try { gecgFinish147(startSec, d, endMs); }") && ep.contains("if (stopReason == 2 && !wasStand && !gecgRan147) {"));
        T.ok("hooks: Live500 records the live frames only while a guided ECG runs", lv.contains("try { GREC.feedFrame(f, arrivalMs); } catch (Throwable ignored) { }      // 0.147.0 B1") && ep.contains("Live500.GREC.begin();") && ep.contains("Live500.GREC.end();"));
        T.ok("hooks: no second chooser and no own timer loop", !ep.contains("gecgChooser147") && !ep.contains("gecgLoop") && gr.contains("static final class Runner {"));
        T.ok("hooks: GuidedEcg is pure (no Android, no strap send, no store)", !ge.contains("android.") && !ge.contains("ReadingNotes") && !ge.contains("SharedPreferences") && !ge.contains("Protocol.") && !ge.contains("sendCommand"));
        T.eq("hooks: the strap's lead from lead_role, else the copy's usual place", "III I -I III I", EcgPage.gecgLead147("III left ankle", "A") + " " + EcgPage.gecgLead147("I left wrist; x", "C") + " " + EcgPage.gecgLead147(null, "B") + " " + EcgPage.gecgLead147("", "C") + " " + EcgPage.gecgLead147(null, "A"));
    }

    /** Auto-stop (on by default: report quality, else 5 min) and the lift-stop must not end a guided breath-hold (2:00) or exercise run (3:00) early: both are gated by
     *  guide.active(), which stays true from START until the run's own end (Runner.tick false only at stopSec), whether or not the step was tapped; the stored setting is untouched. */
    static void autoStop() throws Exception {
        for (String id : new String[] { "H", "I", "X" }) {
            GuidedRun.Def d = GuidedRun.byId(id); Rec r = new Rec(); GuidedRun.Runner run = new GuidedRun.Runner(d, r);
            boolean alive = true, early = false; int firstFalse = -1;
            for (int k = 0; k <= d.stopSec * 5 + 5; k++) { double s = k / 5.0; boolean on = run.tick(s); if (!on && firstFalse < 0) firstFalse = k; if (s < d.stopSec && (!on || r.stopped)) { alive = false; early = r.stopped; } }
            T.ok("auto-stop: run " + id + " stays active (guide.active()) every 0.2 s up to its own end at " + d.stopSec + " s, untapped past the step's max; no stop before it", alive && !early);
            T.ok("auto-stop: run " + id + " stops the reading itself at its end (Sink.stop)", r.stopped);
            T.eq("auto-stop: run " + id + " ends exactly at its stopSec (" + d.stopSec + " s), by the run itself", d.stopSec * 5, firstFalse);
        }
        T.ok("auto-stop: B1 2:00 and X1 3:00", GuidedRun.byId("H").stopSec == 120 && GuidedRun.byId("I").stopSec == 120 && GuidedRun.byId("X").stopSec == 180);
        String ep = T.text(SRC + "EcgPage.java");
        T.ok("auto-stop: EcgPage's auto-stop is off while a guided run is active (quality target and the 5-min cap)", ep.contains("boolean auto = pr.getBoolean(\"auto_stop\", true) && !guide.active() && !LeadRun.active();")
                && ep.contains("if (auto && !autoStopped && (enough ? (quality || timeUp) : elA > NewLookActivity.AUTO_MIN_MS && (quality || timeUp))) {"));
        T.ok("auto-stop: the lift-stop too", ep.contains("return running && !autoStopped && pr.getBoolean(\"auto_stop\", true) && !guide.active() && !LeadRun.holdsLift()"));
        T.ok("auto-stop: runs H / I / X start through guide.start (run_id from the Lab), so guide.active() covers them", ep.contains("GuidedRun.Def d = GuidedRun.byId(rid);") && ep.contains("guide.start(d, startMs, sink);")
                && ep.contains("for (final String gid : new String[] { \"H\", \"I\", \"X\" })"));
        T.ok("auto-stop: the guided pieces never write the stored Auto-stop setting", !T.text(SRC + "GuidedEcg.java").contains("auto_stop") && !T.text(SRC + "LiveCue.java").contains("auto_stop") && !Build147Test.tagged(T.text(SRC + "EcgPage.java")).contains("auto_stop")
                && !Build147Test.tagged(T.text(SRC + "GuidedRun.java")).contains("auto_stop"));
        T.ok("auto-stop: NewLookActivity's own auto-stop runs only without EcgPage (updateQuality hands over to it first)", T.text(SRC + "NewLookActivity.java").contains("if (ecgPage != null) { ecgPage.update(running, live); return; }      // 0.41.0"));
    }

    static String kv(java.util.List<String[]> n) { StringBuilder b = new StringBuilder(); for (String[] x : n) { if (b.length() > 0) b.append(' '); b.append(x[0]).append('=').append(x[1]); } return b.toString(); }
}
