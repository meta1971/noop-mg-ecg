package com.noop.mgecg;

// FILE VERSION 0.147.0 (19 Dec 2026): (C3) NEW. LiveSnr on SYNTHETIC R16 streams: a clean beat train gives SNR well above 30, the same train under 15-40 Hz noise under 12 (the cue), the
//   value is worked out once at 12 s from contact (frames before contact skipped), retried to 15 s, never after the verdict; the scipy helpers (steady-state start, odd padding, find_peaks
//   plateau / distance, numpy median / percentile, interpolation of bad samples); one() shows ONE unreadable cue when the SNR cue and the early cue are both on. Held body readings (off the
//   repo, BUILD_REPORT): the Java code over the agent's 32-s window agrees with ECGCONTACT's SNR on the side of 12 and 30 in >= 95 %. Synthetic data only.

public final class LiveSnrTest {
    private LiveSnrTest() {}

    /** Counts of a synthetic lead: 60 bpm beats (R 900 uV, S -200, T 250), plus Gaussian noise band-limited to 15-40 Hz of rms noiseUv; scale 0.0621 uV / count. */
    static int[] train(int n, double noiseUv, long seed) {
        java.util.Random r = new java.util.Random(seed); double[] w = new double[n]; for (int i = 0; i < n; i++) w[i] = r.nextGaussian();
        double[] nz = LiveSnr.sosfiltfilt(LiveSnr.BP_15_40, w); double rms = 0; for (double v : nz) rms += v * v; rms = Math.sqrt(rms / n);
        int[] c = new int[n];
        for (int i = 0; i < n; i++) {
            double t = i / 500.0, ph = t % 1.0;
            double uv = 900 * Math.exp(-Math.pow((ph - 0.4) / 0.010, 2)) - 200 * Math.exp(-Math.pow((ph - 0.425) / 0.008, 2)) + 250 * Math.exp(-Math.pow((ph - 0.70) / 0.045, 2)) + noiseUv * nz[i] / rms;
            c[i] = (int) Math.round(uv / 0.0621);
        }
        return c;
    }
    /** Feeds n counts as 500-sample frames (the first `offFrames` frames lead-off), result byte 0. */
    static LiveSnr feed(int[] c, int offFrames) {
        LiveSnr s = new LiveSnr();
        for (int f = 0; f * 500 < c.length; f++) {
            int m = Math.min(500, c.length - f * 500); int[] x = new int[m]; byte[] t = new byte[m];
            for (int k = 0; k < m; k++) { x[k] = c[f * 500 + k]; t[k] = (byte) (f < offFrames ? 0x00 : 0x80); }
            s.feed(x, t, m, 0);
        }
        return s;
    }

    public static void main(String[] a) throws Exception {
        T.suite("LiveSnrTest");
        helpers();
        int[] clean = train(24 * 500, 6.0, 1), noisy = train(24 * 500, 90.0, 2);
        LiveSnr c = feed(clean, 0), q = feed(noisy, 0);
        T.ok("C3: clean beats (noise 6 uV): SNR " + Math.round(c.snr()) + " >= 30, no cue", c.decided() && c.snr() >= 30 && !c.low());
        T.ok("C3: the same beats under 90 uV of 15-40 Hz noise: SNR " + String.format("%.1f", q.snr()) + " < 12, the cue", q.decided() && q.snr() < 12 && q.low());
        double[] out = new double[3]; int n12 = 20 * 500; int[] fr = new int[n12]; byte[] tg = new byte[n12]; for (int i = 0; i < n12; i++) { fr[i] = i / 500; tg[i] = (byte) 0x80; }
        double v = LiveSnr.snrOf(java.util.Arrays.copyOf(clean, n12), tg, fr, n12, out);
        T.ok("C3: snrOf = R-S / residual rms (R-S about 1,000 uV after the 0.5-40 Hz band: " + Math.round(out[0]) + "; beats " + (int) out[2] + ")", Math.abs(v - out[0] / out[1]) < 1e-9 && out[0] > 900 && out[0] < 1200 && out[2] >= 9);
        T.eq("C3: the live value = snrOf over contact to 20 s (audit C3)", String.format("%.6f", v), String.format("%.6f", c.snr()));
        LiveSnr late = feed(clean, 3);
        double vl = LiveSnr.snrOf(java.util.Arrays.copyOfRange(clean, 1500, 1500 + n12), tg, fr, n12);
        T.eq("C3: frames before contact (lead-off) are skipped: the window starts at contact", String.format("%.6f", vl), String.format("%.6f", late.snr()));
        T.ok("C3: one LIVE_SNR log line when decided", String.valueOf(c.takeLog()).startsWith("LIVE_SNR snr=") && c.takeLog() == null);
        LiveSnr shortR = feed(java.util.Arrays.copyOf(clean, 19 * 500), 0);
        T.ok("C3: under 20 s from contact: not decided", !shortR.decided() && Double.isNaN(shortR.snr()));
        int[] flat = new int[24 * 500]; LiveSnr fl = feed(flat, 0);
        T.ok("C3: no beats -> retried to 23 s, then decided as NaN, no cue", fl.decided() && Double.isNaN(fl.snr()) && !fl.low());
        LiveSnr vd = new LiveSnr(); int[] x = java.util.Arrays.copyOf(noisy, 500); byte[] t = new byte[500]; java.util.Arrays.fill(t, (byte) 0x80);
        vd.feed(x, t, 500, 1); for (int f = 1; f < 24; f++) vd.feed(java.util.Arrays.copyOfRange(noisy, f * 500, f * 500 + 500), t, 500, 0);
        T.ok("C3: after the strap's verdict nothing is worked out", !vd.decided() && !vd.low());
        q.reset(); T.ok("C3: reset clears", !q.decided() && !q.low() && Double.isNaN(q.snr()));
        byte[] fb = LiveCueTest.frame(500, 500, 0); LiveSnr ff = new LiveSnr(); for (int i = 0; i < 3; i++) ff.feedFrame(fb);
        T.ok("C3: feedFrame parses the live frame layout (status-only / short frames ignored)", !ff.decided() && sameAfter(new byte[10]) && sameAfter(null));

        // one(): ONE unreadable cue
        T.eq("C3: SNR cue alone: its words, key 101", LiveCue.SNR_TITLE + "|101", LiveCueTest.t(LiveCue.one(CoachRules.NOISY, false, Double.NaN, true, 9.4, LiveCue.OK, false)));
        String[] both = LiveCue.one(CoachRules.NOISY, true, 0.41, true, 9.4, LiveCue.OK, true);
        T.ok("C3: SNR cue and the early cue both on: ONE cue (the SNR words), research shows both values", both[0].equals(LiveCue.SNR_TITLE) && both[2].equals("101") && both[1].endsWith("(SNR 9.4, check 0.41)") && !both[0].equals(EcgPage.CUE_TITLE));
        T.ok("C3: the SNR cue keeps the early cue's rule (not over moving / buzz / no contact)", LiveCue.one(CoachRules.MOVING, false, Double.NaN, true, 9.0, LiveCue.OK, false) == null && LiveCue.one(CoachRules.BUZZ, true, 0.5, true, 9.0, LiveCue.OK, false) == null);
        T.ok("C3: the contact words come first (in the no-contact hint)", LiveCue.one(CoachRules.NO_CONTACT, true, 0.5, true, 9.0, LiveCue.NO_CONTACT_YET, false)[0].equals(LiveCue.NO_CONTACT_TITLE));
        T.eq("C3: the words (audit: no 'firmer touch'; 'probably')", "Probably unreadable: relax your hand and rest your forearm", LiveCue.SNR_TITLE);
        String lv = T.text("app/src/main/java/com/noop/mgecg/Live500.java"), lc = T.text("app/src/main/java/com/noop/mgecg/LiveCue.java"), ls = T.text("app/src/main/java/com/noop/mgecg/LiveSnr.java").replaceAll("(?m)^\\s*//.*$", "");
        T.ok("C3: Live500 feeds SNR every frame and resets it; LiveCue.now passes its state", lv.contains("try { SNR.feedFrame(f); String s7 = SNR.takeLog();") && lv.contains("try { SNR.reset(); } catch (Throwable ignored) { }      // 0.147.0 C3") && lc.contains("Live500.SNR.low(), Live500.SNR.snr()"));
        T.ok("C3: LiveSnr is pure (no Android, no store, no send)", !ls.contains("android.") && !ls.contains("ReadingNotes") && !ls.contains("SharedPreferences") && !ls.contains("Protocol.") && !ls.contains("java.io"));
        System.exit(T.done());
    }

    static boolean sameAfter(byte[] f) { LiveSnr s = new LiveSnr(); s.feedFrame(f); return !s.decided(); }

    static void helpers() {
        double[] k = new double[200]; java.util.Arrays.fill(k, 3.0);
        double[] y = LiveSnr.filtfilt(LiveSnr.N50, k); boolean c = true; for (double v : y) c &= Math.abs(v - 3.0) < 1e-9;
        T.ok("helpers: filtfilt of a constant through a notch (DC gain 1) starts in its steady state: the constant", c);
        double[] z = LiveSnr.sosfiltfilt(LiveSnr.BP_05_40, k); boolean zz = true; for (double v : z) zz &= Math.abs(v) < 1e-9;
        T.ok("helpers: a band-pass of a constant is 0 everywhere (steady-state start, no edge transient)", zz);
        double[] ramp = new double[100]; for (int i = 0; i < 100; i++) ramp[i] = i;
        double[] lp = LiveSnr.sosfilt(new double[][] { { 0.5, 0.5, 0, 1, 0, 0 } }, ramp, ramp[0]);
        T.ok("helpers: sosfilt direct form II transposed (2-tap mean)", Math.abs(lp[10] - 9.5) < 1e-12 && Math.abs(lp[0] - 0.0) < 1e-12);
        T.eq("helpers: find_peaks: a flat top at its middle", "[3]", java.util.Arrays.toString(LiveSnr.findPeaks(new double[] { 0, 1, 2, 2, 2, 1, 0 }, new double[7], 1)));
        T.eq("helpers: find_peaks distance keeps the higher", "[2, 9]", java.util.Arrays.toString(LiveSnr.findPeaks(new double[] { 0, 1, 5, 1, 3, 1, 0, 0, 1, 4, 0 }, new double[11], 3)));
        T.eq("helpers: find_peaks height per sample", "[9]", java.util.Arrays.toString(LiveSnr.findPeaks(new double[] { 0, 1, 5, 1, 3, 1, 0, 0, 1, 4, 0 }, new double[] { 9, 9, 9, 9, 9, 9, 9, 9, 9, 3, 9 }, 1)));
        T.ok("helpers: numpy median / percentile", LiveSnr.median(new double[] { 4, 1, 3, 2 }) == 2.5 && LiveSnr.median(new double[] { 5, 1, 3 }) == 3 && Math.abs(LiveSnr.percentile(new double[] { 1, 2, 3, 4, 5 }, 99.5) - 4.98) < 1e-12);
        double[] ib = LiveSnr.interpBad(new double[] { 9, 1, 0, 0, 4, 9 }, new boolean[] { true, false, true, true, false, true });
        T.eq("helpers: bad samples linearly interpolated, the ends held", "[1.0, 1.0, 2.0, 3.0, 4.0, 4.0]", java.util.Arrays.toString(ib));
    }
}
