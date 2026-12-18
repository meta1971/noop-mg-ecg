package com.noop.mgecg;

// FILE VERSION 0.145.0 (17 Dec 2026): (REM) NEW. SleepCpc on synthetic beats and a synthetic ECG only (agent cpcbuild, 53 checks; OVERNIGHT 1: the third class name 'very slow swings' checked).

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/** 0.145.x CPC: SleepCpc (cardiopulmonary coupling, Thomas 2005) on SYNTHETIC beats and a SYNTHETIC ECG only (no owner data in the repository).
 *  Coupled breathing-rate RSA -> stable; coupled 0.05 Hz -> unstable; coupled 0.0078 Hz -> very slow swings; uncoupled noise -> low coherence; gaps and the artefact mask; FFT vs a direct DFT;
 *  the R-peak helper on a synthetic 130-Hz ECG (both polarities, a gap); the night summary; purity. Draft by agent cpcbuild (17 Dec 2026). */
public final class SleepCpcTest {
    private SleepCpcTest() {}

    /** Beats for durS seconds: N-N = 1000 + nnA sin(2 pi f t) + noise (ms); R amplitude = 1000 + edA sin(2 pi f t + ph) + noise (uV). Returns {t, amp}. */
    static double[][] beats(double durS, double f, double nnA, double edA, double ph, double nnNoise, double edNoise, long seed) {
        Random r = new Random(seed); List<double[]> b = new ArrayList<>(); double t = 1000.0;
        while (t < 1000.0 + durS) {
            double nn = 1000 + nnA * Math.sin(2 * Math.PI * f * t) + nnNoise * r.nextGaussian(); t += nn / 1000.0;
            b.add(new double[] { t, 1000 + edA * Math.sin(2 * Math.PI * f * t + ph) + edNoise * r.nextGaussian() });
        }
        double[] tt = new double[b.size()], aa = new double[b.size()]; for (int i = 0; i < tt.length; i++) { tt[i] = b.get(i)[0]; aa[i] = b.get(i)[1]; }
        return new double[][] { tt, aa };
    }

    static boolean all(SleepCpc.Night n, int cls) { if (n.nWindows == 0) return false; for (SleepCpc.Window w : n.windows) if (w.cls != cls) return false; return true; }
    static double minLog(SleepCpc.Night n) { double m = 1e9; for (SleepCpc.Window w : n.windows) m = Math.min(m, w.logRatio); return m; }
    static double maxLog(SleepCpc.Night n) { double m = -1e9; for (SleepCpc.Window w : n.windows) m = Math.max(m, w.logRatio); return m; }
    static double meanCoh(SleepCpc.Night n) { double s = 0; for (SleepCpc.Window w : n.windows) s += 0.5 * (w.cohHf + w.cohLf); return n.nWindows == 0 ? Double.NaN : s / n.nWindows; }

    public static void main(String[] a) throws Exception {
        T.suite("SleepCpcTest");
        T.eq("constants (remhrv / Thomas 2005): 2 Hz, 1024 / 512 / 256, step 256 (remhrv 252), 300-2000 ms, 20 %, 11, 200-6000 uV, cover 0.8",
                "2.0 1024/512/256 256/252 300.0-2000.0 0.2 11 200.0-6000.0 0.8", SleepCpc.FS + " " + SleepCpc.WIN + "/" + SleepCpc.SUB + "/" + SleepCpc.SUB_STEP + " " + SleepCpc.STEP + "/" + SleepCpc.STEP_REMHRV
                + " " + SleepCpc.NN_MIN + "-" + SleepCpc.NN_MAX + " " + SleepCpc.NN_DEV + " " + SleepCpc.MED_N + " " + SleepCpc.AMP_MIN + "-" + SleepCpc.AMP_MAX + " " + SleepCpc.MIN_COVER);
        T.eq("bands HF 0.1-0.4 / LF 0.01-0.1 / VLF 0.0039-0.01 Hz", "0.1-0.4 0.01-0.1 0.0039-0.01", SleepCpc.HF_LO + "-" + SleepCpc.HF_HI + " " + SleepCpc.LF_LO + "-" + SleepCpc.LF_HI + " " + SleepCpc.VLF_LO + "-" + SleepCpc.VLF_HI);

        // (5) FFT against a direct DFT
        Random r = new Random(5); double[] re = new double[512], im = new double[512];
        for (int i = 0; i < 512; i++) { re[i] = r.nextGaussian(); im[i] = r.nextGaussian(); }
        double[] r0 = re.clone(), i0 = im.clone(); SleepCpc.fft(re, im); double err = 0;
        for (int k = 0; k < 512; k++) { double sr = 0, si = 0; for (int n = 0; n < 512; n++) { double ang = -2 * Math.PI * k * n / 512; sr += r0[n] * Math.cos(ang) - i0[n] * Math.sin(ang); si += r0[n] * Math.sin(ang) + i0[n] * Math.cos(ang); } err = Math.max(err, Math.max(Math.abs(sr - re[k]), Math.abs(si - im[k]))); }
        T.ok("FFT 512 = direct DFT within 1e-9 (max err " + err + ")", err < 1e-9);
        double[] e8 = { 1, 0, 0, 0, 0, 0, 0, 0 }, z8 = new double[8]; SleepCpc.fft(e8, z8); boolean flat = true; for (int k = 0; k < 8; k++) flat &= Math.abs(e8[k] - 1) < 1e-12 && Math.abs(z8[k]) < 1e-12;
        T.ok("FFT of an impulse is flat", flat);
        boolean threw = false; try { SleepCpc.fft(new double[6], new double[6]); } catch (IllegalArgumentException x) { threw = true; }
        T.ok("FFT refuses a length that is not a power of two", threw);

        // (1) breathing-rate RSA (0.25 Hz) coupled to the EDR at 0.25 Hz -> stable
        double[][] b1 = beats(3600, 0.25, 40, 120, 0.6, 8, 25, 11);
        SleepCpc.Night n1 = SleepCpc.analyse(b1[0], b1[1], null);
        T.ok("RSA 0.25 Hz coupled: >= 20 windows (" + n1.nWindows + ")", n1.nWindows >= 20);
        T.ok("RSA 0.25 Hz coupled: every window stable (" + n1.line() + ")", all(n1, SleepCpc.STABLE));
        T.ok("RSA 0.25 Hz coupled: log10 HFC/LFC > 1 in every window (min " + minLog(n1) + ")", minLog(n1) > 1);
        T.ok("RSA 0.25 Hz coupled: HF coherence > 0.9 (" + n1.windows[0].cohHf + ")", n1.windows[0].cohHf > 0.9);
        T.near("summary: 100 % stable", 1.0, n1.shareStable, 1e-12);
        T.near("summary: minutes = windows x 2.13 min", n1.nStable * 256 / 2.0 / 60, n1.minStable, 1e-9);
        T.near("summary: coverage 1 on a gap-free hour", 1.0, n1.coverage, 1e-12);
        T.ok("summary line 'CPC win=..' (" + n1.line() + ")", n1.line().startsWith("CPC win=" + n1.nWindows + "/" + n1.nPossible + " cover=1.00 stable="));

        // (2) 0.05 Hz oscillation coupled to the EDR at 0.05 Hz -> LFC dominant (unstable)
        double[][] b2 = beats(3600, 0.05, 60, 150, 0.3, 8, 25, 12);
        SleepCpc.Night n2 = SleepCpc.analyse(b2[0], b2[1], null);
        T.ok("0.05 Hz coupled: every window unstable (" + n2.line() + ")", all(n2, SleepCpc.UNSTABLE));
        T.ok("0.05 Hz coupled: log10 HFC/LFC < -1 in every window (max " + maxLog(n2) + ")", maxLog(n2) < -1);
        T.ok("0.05 Hz coupled: LF coherence > 0.9 (" + n2.windows[0].cohLf + ")", n2.windows[0].cohLf > 0.9);

        // very low frequency (0.0078 Hz, 128-s period) coupled -> wake / REM-like
        double[][] b3 = beats(3600, 2.0 / 256, 60, 150, 0.3, 8, 25, 13);
        SleepCpc.Night n3 = SleepCpc.analyse(b3[0], b3[1], null);
        T.ok("0.0078 Hz coupled: every window very slow swings (" + n3.line() + ")", all(n3, SleepCpc.WAKE_REM));
        T.eq("class names (OVERNIGHT 1: the third is very slow swings)", "unstable/stable/very slow swings", SleepCpc.CLASS_NAME[0] + "/" + SleepCpc.CLASS_NAME[1] + "/" + SleepCpc.CLASS_NAME[2]);
        T.ok("0.0078 Hz coupled: VLFC > LFC and HFC", n3.windows[0].vlfc > n3.windows[0].lfc && n3.windows[0].vlfc > n3.windows[0].hfc);

        // (3) uncoupled noise -> low coherence
        double[][] b4 = beats(3600, 0.25, 0, 0, 0, 25, 60, 14); Random q = new Random(99); for (int i = 0; i < b4[1].length; i++) b4[1][i] = 1000 + 60 * q.nextGaussian();
        SleepCpc.Night n4 = SleepCpc.analyse(b4[0], b4[1], null);
        T.ok("uncoupled noise: windows analysed (" + n4.nWindows + ")", n4.nWindows >= 20);
        T.ok("uncoupled noise: mean squared coherence < 0.5 (" + meanCoh(n4) + ")", meanCoh(n4) < 0.5);
        T.ok("uncoupled noise: coherence far below the coupled case (" + meanCoh(n4) + " vs " + n1.windows[0].cohHf + ")", meanCoh(n4) < 0.6 * n1.windows[0].cohHf);
        double hc = 0; for (SleepCpc.Window w : n4.windows) hc += w.hfc; hc /= n4.nWindows;
        double h1 = 0; for (SleepCpc.Window w : n1.windows) h1 += w.hfc; h1 /= n1.nWindows;
        T.ok("uncoupled noise: HFC under 1/5 of the coupled RSA case (" + hc + " vs " + h1 + ")", hc < h1 / 5);

        // (4) gaps: a 10-min hole (beats removed) -> windows covering it skipped, the rest kept; artefact mask = removal
        double[][] b5 = beats(3600, 0.25, 40, 120, 0.6, 8, 25, 15); double g0 = 1000 + 1500, g1 = g0 + 600;
        List<Integer> keep = new ArrayList<>(); boolean[] art = new boolean[b5[0].length];
        for (int i = 0; i < b5[0].length; i++) { if (b5[0][i] >= g0 && b5[0][i] < g1) art[i] = true; else keep.add(i); }
        double[] tg = new double[keep.size()], ag = new double[keep.size()]; for (int i = 0; i < tg.length; i++) { tg[i] = b5[0][keep.get(i)]; ag[i] = b5[1][keep.get(i)]; }
        SleepCpc.Night n5 = SleepCpc.analyse(tg, ag, null, 1000, 4600, SleepCpc.STEP);
        boolean cov = true, noOverlap = true, before = false, after = false;
        for (SleepCpc.Window w : n5.windows) {
            cov &= w.cover >= 0.8; double ov = Math.max(0, Math.min(w.centreS + 256, g1 + 1.5) - Math.max(w.centreS - 256, g0 - 1.5));
            noOverlap &= ov <= 0.2 * 512 + 3; before |= w.centreS + 256 <= g0; after |= w.centreS - 256 >= g1;
        }
        T.ok("gap: some windows skipped (" + n5.nWindows + " of " + n5.nPossible + ")", n5.nWindows > 0 && n5.nWindows < n5.nPossible);
        T.ok("gap: every kept window has >= 80 % valid samples", cov);
        T.ok("gap: no kept window overlaps the hole by more than 20 %", noOverlap);
        T.ok("gap: windows kept before and after the hole", before && after);
        T.ok("gap: coverage between 0 and 1 (" + n5.coverage + ")", n5.coverage > 0 && n5.coverage < 1);
        T.ok("gap: still stable everywhere it is measured", all(n5, SleepCpc.STABLE));
        SleepCpc.Night n6 = SleepCpc.analyse(b5[0], b5[1], art, 1000, 4600, SleepCpc.STEP);
        boolean same = n6.nWindows == n5.nWindows; for (int i = 0; same && i < n5.nWindows; i++) same = n5.windows[i].centreS == n6.windows[i].centreS && n5.windows[i].logRatio == n6.windows[i].logRatio;
        T.ok("artefact mask on the hole = the beats removed", same);
        SleepCpc.Night sh = SleepCpc.analyse(Arrays.copyOf(b1[0], 300), Arrays.copyOf(b1[1], 300), null);
        T.eq("5 minutes of beats: no window, no crash", 0, sh.nWindows);
        T.eq("null input: empty night", 0, SleepCpc.analyse(null, null, null).nWindows);
        double[][] b7 = beats(3600, 0.25, 40, 120, 0.6, 8, 25, 16); for (int i = 0; i < b7[1].length; i++) b7[1][i] *= 8;
        T.eq("R amplitudes above 6000 uV: every beat dropped, no window", 0, SleepCpc.analyse(b7[0], b7[1], null).nWindows);
        double[] ct = new double[21], ca = new double[21]; for (int i = 0; i < 21; i++) { ct[i] = i < 10 ? i : i - 0.6; ca[i] = 1000; } ca[15] = 7000;
        boolean[] ok = SleepCpc.cleanBeats(ct, ca);
        T.eq("clean beats: first beat never kept, 1000 ms kept, a 400-ms interval dropped, the next kept, a 7000-uV beat dropped", "false true false true false true", ok[0] + " " + ok[5] + " " + ok[10] + " " + ok[11] + " " + ok[15] + " " + ok[16]);

        // (6) R-peak helper on a synthetic 130-Hz ECG: Gaussian QRS + T wave + 0.3-Hz wander + noise, amplitude breathing at 0.25 Hz, both polarities, a 3-s gap
        for (int pol = 1; pol >= -1; pol -= 2) {
            Random g = new Random(60 + pol); double fs = 130; int ns = (int) (300 * fs);
            List<Double> bt = new ArrayList<>(), ba = new ArrayList<>(); double t = 1.0;
            while (t < 299) { bt.add(t); ba.add(900 + 150 * Math.sin(2 * Math.PI * 0.25 * t)); t += 0.85 + 0.15 * Math.sin(2 * Math.PI * 0.1 * t) + 0.02 * g.nextGaussian(); }
            double[] tt = new double[ns], u = new double[ns];
            for (int i = 0; i < ns; i++) { tt[i] = 1797000000.0 + i / fs; u[i] = 200 * Math.sin(2 * Math.PI * 0.3 * i / fs) + 15 * g.nextGaussian(); }
            for (int k = 0; k < bt.size(); k++) {
                double tk = bt.get(k), A = ba.get(k); int c = (int) (tk * fs);
                for (int i = Math.max(0, c - 40); i < Math.min(ns, c + 80); i++) { double s = i / fs - tk; u[i] += pol * (A * Math.exp(-0.5 * s * s / (0.012 * 0.012)) + 0.25 * A * Math.exp(-0.5 * (s - 0.28) * (s - 0.28) / (0.04 * 0.04))); }
            }
            int cut0 = (int) (150 * fs), cut1 = (int) (153 * fs); double[] t2 = new double[ns - (cut1 - cut0)], u2 = new double[t2.length]; int m = 0;
            for (int i = 0; i < ns; i++) if (i < cut0 || i >= cut1) { t2[m] = tt[i]; u2[m] = u[i]; m++; }
            SleepCpc.Peaks P = SleepCpc.detectR(t2, u2);
            int truth = 0, hit = 0; double maxDt = 0; List<double[]> pairs = new ArrayList<>();
            for (int k = 0; k < bt.size(); k++) {
                double tk = 1797000000.0 + bt.get(k); if (tk < t2[0] + 0.5 || tk > t2[m - 1] - 0.5 || (bt.get(k) > 149.5 && bt.get(k) < 153.5)) continue;
                truth++; int j = Arrays.binarySearch(P.t, tk); if (j < 0) j = -j - 1; double best = 1e9; int bj = -1;
                for (int jj = Math.max(0, j - 1); jj <= Math.min(P.t.length - 1, j); jj++) if (Math.abs(P.t[jj] - tk) < best) { best = Math.abs(P.t[jj] - tk); bj = jj; }
                if (best <= 0.010) { hit++; maxDt = Math.max(maxDt, best); pairs.add(new double[] { ba.get(k), P.amp[bj] }); }
            }
            String w = pol > 0 ? "upright" : "inverted";
            T.eq("R peaks (" + w + "): polarity found", pol, P.pol);
            T.ok("R peaks (" + w + "): every true beat found within 10 ms (" + hit + "/" + truth + ", worst " + Math.round(maxDt * 1000) + " ms)", hit == truth && truth > 300);
            T.ok("R peaks (" + w + "): no extra beats (" + P.t.length + " vs " + truth + ")", P.t.length <= truth + 2);
            double sx = 0, sy = 0, sxx = 0, syy = 0, sxy = 0; for (double[] p : pairs) { sx += p[0]; sy += p[1]; sxx += p[0] * p[0]; syy += p[1] * p[1]; sxy += p[0] * p[1]; }
            int np = pairs.size(); double rr = (np * sxy - sx * sy) / Math.sqrt((np * sxx - sx * sx) * (np * syy - sy * sy));
            T.ok("R peaks (" + w + "): amplitude follows the breathing modulation (r " + rr + ")", rr > 0.95);
            T.ok("R peaks (" + w + "): amplitude in uV, positive (median " + SleepCpc.median(P.amp) + ")", SleepCpc.median(P.amp) > 700 && SleepCpc.median(P.amp) < 1100);
            if (pol > 0) {   // whole chain: synthetic ECG -> peaks -> CPC is analysed only with >= 8.5 min; here check the night object is sane on 5 min
                SleepCpc.Night ne = SleepCpc.analyse(P.t, P.amp, null); T.eq("5-min synthetic ECG: no CPC window (needs 8.5 min)", 0, ne.nWindows);
            }
        }
        long[] pm = { 1000000, 1000008, 1000015 }; long[] sn = { 5000000000L, 5007692307L, 5015384615L };
        double[] ax = SleepCpc.h10TimeAxis(pm, sn);
        T.near("time axis: sample clock moved onto the phone clock (s)", 1000.0, ax[0], 1e-3);
        T.near("time axis: sample spacing kept", 0.0076923, ax[1] - ax[0], 1e-6);

        // purity: no Android, no file or network access
        java.io.File f = T.repo("app/src/main/java/com/noop/mgecg/SleepCpc.java");
        T.ok("SleepCpc.java is in the app", f.isFile());
        if (f.isFile()) {
            String code = new String(java.nio.file.Files.readAllBytes(f.toPath()), "UTF-8").replaceAll("(?m)^\\s*//.*$", "");
            for (String bad : new String[] { "import android", "android.", "java.io", "java.net", "SharedPreferences", "execSQL" })
                T.ok("SleepCpc.java holds no '" + bad + "' (pure, runs on the JVM)", !code.contains(bad));
        }
        System.exit(T.done());
    }
}
