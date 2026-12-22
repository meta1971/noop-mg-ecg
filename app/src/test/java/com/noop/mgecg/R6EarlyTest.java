package com.noop.mgecg;

// FILE VERSION 0.148.0 (21 Dec 2026): (H) NEW. R6Early (research only) on SYNTHETIC stream heads; FIX ROUND F1 (SMOKE148 issue 1, REVIEW148C S8): extras are counted against our beats' window fiducials (StrapDecode.window's way) only inside their span, as DETMAX did; never shown; pure. Synthetic data only.

public final class R6EarlyTest {
    private R6EarlyTest() {}

    /** A head of uv at 500 Hz, one unbroken stretch (headFlag 0), lead on from the first record (c = 1: strap ms of sample k = 541 + 2k). */
    static EcgR16Analyzer.Strip strip(double[] uv) {
        EcgR16Analyzer.Strip s = new EcgR16Analyzer.Strip(); int n = uv.length / 500;
        s.recStream0 = new int[n]; s.recCount = new int[n]; for (int i = 0; i < n; i++) { s.recStream0[i] = i * 500; s.recCount[i] = 500; }
        s.headUv = uv; s.headFlag = new byte[uv.length]; s.leadOnC = 1; return s;
    }

    static double[] with(double[] y, int[] at, double amp) { double[] z = y.clone(); for (int p : at) EarlyTypeTest.beat(z, p, false, amp); return z; }

    public static void main(String[] a) throws Exception {
        T.suite("R6EarlyTest");
        int n = 40 * 500; double[] y = EarlyTypeTest.noise(n, 11, 4.0);
        for (int p = 200; p < n - 400; p += 500) EarlyTypeTest.beat(y, p, false, 1000.0);
        R6Early.Result R = R6Early.of(strip(y), false);
        T.ok("clean: the rebuild finds about our beats (" + (R == null ? -1 : R.rebuilt) + " / fiducials " + (R == null ? -1 : R.fids) + "), 0 extras, no flag, no line",
                R != null && R.rebuilt >= 34 && R.fids >= 34 && Math.abs(R.rebuilt - R.fids) <= 3 && R.extras == 0 && !R.flag && R6Early.line(R, 1) == null);
        // the strap's double counting: half-size QRS-like peaks 450 ms after three beats inside 6.1-30.3 s; our beat finder leaves them out, the MAX30001-style rebuild counts them
        int[] at = { 10 * 500 + 200 + 225, 16 * 500 + 200 + 225, 22 * 500 + 200 + 225 };
        double[] z = with(y, at, 500.0);
        R6Early.Result Z = R6Early.of(strip(z), false);
        double t2 = (541 + 2.0 * at[1]) / 1000.0;
        T.ok("extra peaks our beats leave out: fiducials unchanged (" + (Z == null ? -1 : Z.fids) + "), >= 2 extras, flagged, called near the 2nd (about " + String.format(java.util.Locale.US, "%.1f", t2) + " s; got " + (Z == null ? "-" : String.format(java.util.Locale.US, "%.2f", Z.callS)) + ")",
                Z != null && R != null && Z.fids == R.fids && Z.extras >= 2 && Z.flag && Math.abs(Z.callS - t2) < 0.2);
        // full-size peaks: our beat finder counts them too -> not extras (this is what fired on 233 of 240 result-1 readings before F1: extras were counted against the rebuild alone)
        R6Early.Result F = R6Early.of(strip(with(y, at, 1000.0)), false);
        T.ok("peaks our beats also count: they are fiducials, 0 extras", F != null && R != null && F.fids > R.fids && F.extras == 0 && !F.flag);
        String l = R6Early.line(Z, 6);
        T.ok("the line: R6_EARLY, extras, rebuilt, fids, window, call time, the strap's code, 'shown=no'", l != null && l.startsWith("R6_EARLY extras=") && l.contains(" fids=") && l.contains("window=6.1-30.3s") && l.contains("strap_result=6") && l.contains("research=\"strap likely double-counting, result 6 likely\" shown=no"));
        // extras only after 30.3 s: ignored
        R6Early.Result W = R6Early.of(strip(with(y, new int[] { 33 * 500 + 425, 35 * 500 + 425, 37 * 500 + 425 }, 500.0)), false);
        T.ok("extra peaks only after 30.3 s: not counted", W != null && W.extras == 0 && !W.flag);
        // the stretch: broken at the 7-s proxy point, or ending inside the window (n1 not countable) -> null, as DETMAX
        EcgR16Analyzer.Strip b = strip(z); for (int i = 3000; i < 3500; i++) b.headFlag[i] = 1;
        EcgR16Analyzer.Strip e = strip(z); for (int i = 9000; i < 9100; i++) e.headFlag[i] = 1;
        T.ok("a break at the 7-s point, or a stretch ending inside the window: null (no fiducials to count against)", R6Early.of(b, false) == null && R6Early.of(e, false) == null && R6Early.fiducials(b, false) == null);
        EcgR16Analyzer.Strip nf = strip(z); nf.headFlag = null;
        T.ok("no head / no flags / no lead-on / null: null, never throws", R6Early.of(null, false) == null && R6Early.of(new EcgR16Analyzer.Strip(), true) == null && R6Early.of(nf, false) == null && R6Early.line(null, 0) == null);
        // the lead's polarity: the fiducial offset and the latency follow it
        double[] fu = R6Early.fiducials(strip(y), false), fd = R6Early.fiducials(strip(y), true);
        T.ok("polarity: fiducials move by FID_DOWN - FID_UP (26.3 ms) when inverted", fu != null && fd != null && fu.length == fd.length && fu.length > 0 && Math.abs(fd[0] - fu[0] - (StrapDecode.FID_DOWN_MS - StrapDecode.FID_UP_MS)) < 1e-9);
        T.ok("constants as DETMAX's odd-half config (k 2, HOFF 32, RHSF 3, RAVG 2, PAVG 8, WNDW 8, ts 375, 6100-30289 ms, >= 2, 60 ms, latency 128 / 104 ms, proxy B 7000 ms)",
                R6Early.K == 2 && R6Early.HOFF == 32 && R6Early.RHSF == 3 && R6Early.RAVG == 2 && R6Early.PAVG == 8 && R6Early.WNDW == 8 && R6Early.START_TICK == 375
                && R6Early.FROM_MS == 6100 && R6Early.TO_MS == 30289 && R6Early.EXTRAS_MIN == 2 && R6Early.MATCH_MS == 60 && R6Early.LAT_UP_MS == 128 && R6Early.LAT_DOWN_MS == 104 && R6Early.PROXY_B_MS == 7000);
        // scipy reference: butter(2, [5, 25], 'band', fs=125) step response, first 4 outputs (DETMAX lib.py)
        double[] st = R6Early.sosfilt(R6Early.BP, new double[] { 1, 1, 1, 1 });
        T.ok("the band-pass SOS is scipy's (step response " + String.format(java.util.Locale.US, "%.6f %.6f", st[0], st[1]) + ")", Math.abs(st[0] - R6Early.BP[0][0] * R6Early.BP[1][0]) < 1e-12 && Math.abs(st[1]) < 1.0);
        String ma = T.text("app/src/main/java/com/noop/mgecg/MainActivity.java");
        T.ok("MainActivity: one log line in the stored analysis, the lead's polarity passed, nothing shown", ma.contains("String r6 = R6Early.line(R6Early.of(strip, r.inverted), ecgStrapResult); if (r6 != null) logRaw(r6);") && H10FreezeTest.count(ma, "R6Early.") == 2);
        T.ok("R6_EARLY is a key-line token; R6Early is pure", java.util.Arrays.asList(SummaryExport.LOG_TOKENS).contains("R6_EARLY") && !H10FreezeTest.codeOf(T.text("app/src/main/java/com/noop/mgecg/R6Early.java")).contains("android."));
        System.exit(T.done());
    }
}
