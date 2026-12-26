package com.noop.mgecg;

// FILE VERSION 0.149.0 (21 Dec 2026): (Q) NEW. Wave boundaries (agent ECGDELIN options 1 + 2) on synthetic beats: (1) a P wave after a T-P baseline drift: the 0.148.0 12 % walk
// FILE VERSION 0.151.0 (23 Dec 2026): (HRFIX) the analysis tag EcgReport.BUILD is 0.151.0 (heart-rate guards), renewed on purpose.
//   (copied here as old12) runs back into the drift, SixWave's slope walk (EcgSegments.fid, report path) stops at the P wave; the live path (s1 false) keeps the 12 % walk; pEdge / pPresent
//   unchanged. (2) a low T wave followed by the next beat's tall P (RR 640 ms): the 0.148.0 tangent search (copied here as oldTEnd) took the next P's down-slope as the T end; with the
//   200 ms cap W1Port.n2 and EcgSegments.fid end at the T wave. (3) a tangent that runs more than 120 ms (T on a raised level) is refused (NaN, why named) in W1Port and on the report path
//   of EcgSegments. (4) a normal beat: T end, QRS onset and offset identical to the 0.148.0 code. (5) the words (Q3) and the analysis tag (Q4). (6) strip-back: each file 0.149.0 Q touches
//   minus its 0.149.0 lines = git 5916910 (SHA-256). Synthetic data only.
// FILE VERSION 0.150.0 (22 Dec 2026): (V) renewed on purpose: the analysis tag EcgReport.BUILD is 0.150.0 (INTEGRATE150: early-beat typing E1 / E2, six-lead QRS edges X1).
import java.nio.charset.StandardCharsets;

public final class WaveBounds149Test {
    private WaveBounds149Test() {}

    /** golden.txt: the 18 ecg.*.qt.seg lines 0.149.0 Q moves (P onset, PR and its range, the TP segment that ends 25 ms before the P onset), as they were at 5916910 (GoldenTest has the new values). */
    static final String[] GOLDEN_Q_OLD = {
        "ecg.sinus.qt.seg.pOnMs = -202.0",
        "ecg.sinus.qt.seg.prMs = 160.0",
        "ecg.sinus.qt.seg.st60TpUv = -3.4361736441926567",
        "ecg.sinus.qt.seg.st80TpUv = -2.4178486662967202",
        "ecg.sinus.qt.seg.tpDurMs = 330.626183543986",
        "ecg.sinus.qt.seg.tpEndMs = 687.0",
        "ecg.sinus.qt.seg.tpFlatSdUv = 0.4714977512581918",
        "ecg.sinus.qt.seg.tpLevelUv = 18.175591884851144",
        "ecg.inverted.qt.seg.pOnMs = -204.0",
        "ecg.inverted.qt.seg.prHwMs = 2.0",
        "ecg.inverted.qt.seg.prMs = 160.0",
        "ecg.inverted.qt.seg.tpDurMs = 312.08692857042115",
        "ecg.inverted.qt.seg.tpEndMs = 665.0",
        "ecg.irregular.qt.seg.pOnMs = -198.0",
        "ecg.irregular.qt.seg.prHwMs = 4.0",
        "ecg.irregular.qt.seg.prMs = 154.0",
        "ecg.irregular.qt.seg.tpDurMs = 189.2740205529584",
        "ecg.irregular.qt.seg.tpEndMs = 549.0"
    };

    /** A golden.txt line with a 0.149.0 Q key put back to its 5916910 line (Build148Test's golden check); any other line as it is. */
    static String goldenOld(String line) {
        String k = line.split(" = ", 2)[0];
        for (String o : GOLDEN_Q_OLD) if (o.startsWith(k + " = ")) return o;
        return line;
    }

    static final int L = W1Port.LEN, R = W1Port.PRE;      // 575 samples, R at 200 (400 ms before, 750 ms after)

    /** Raised-cosine bump of height amp on [t0, t1] ms (re R): zero slope at both ends, so its onset and end are exact. */
    static void hann(double[] b, double t0, double t1, double amp) {
        for (int i = 0; i < b.length; i++) {
            double t = (i - R) * 2.0;
            if (t > t0 && t < t1) b[i] += amp * 0.5 * (1 - Math.cos(2 * Math.PI * (t - t0) / (t1 - t0)));
        }
    }

    /** QRS: R 1000 uV (Gaussian, sigma 8 ms) with a small Q and S. */
    static double[] qrs() {
        double[] b = new double[L];
        for (int i = 0; i < L; i++) {
            double t = (i - R) * 2.0;
            b[i] = 1000 * Math.exp(-0.5 * t * t / 64.0) - 80 * Math.exp(-0.5 * (t + 18) * (t + 18) / 25.0) - 120 * Math.exp(-0.5 * (t - 20) * (t - 20) / 36.0);
        }
        return b;
    }

    /** The next beat's QRS at rrMs (same shape), for windows that reach it. */
    static void nextQrs(double[] b, double rrMs) {
        for (int i = 0; i < L; i++) {
            double t = (i - R) * 2.0 - rrMs;
            b[i] += 1000 * Math.exp(-0.5 * t * t / 64.0) - 80 * Math.exp(-0.5 * (t + 18) * (t + 18) / 25.0) - 120 * Math.exp(-0.5 * (t - 20) * (t - 20) / 36.0);
        }
    }

    /** 0.148.0 P onset (EcgSegments.fid before 0.149.0 Q): 12 % of the P height measured from a line through the first and last 8 samples of the search window. */
    static double old12(double[] b, int i0, EcgSegments.Fid f, double rrMs) {
        double[] bs = EcgSegments.smooth(b, 3);
        int onset = i0 + (int) Math.round(f.qrsOn / 2.0);
        int a = EcgSegments.pSearchStart(onset, i0, f.tEnd, rrMs, true), z = onset - 10, len = z - a + 1;
        double pLo = EcgSegments.median(bs, a, a + 8), pHi = EcgSegments.median(bs, z + 1 - 8, z + 1);
        double[] p = new double[len];
        for (int k = 0; k < len; k++) p[k] = bs[a + k] - (pLo + (pHi - pLo) * k / (len - 1.0));
        int pk = 0;
        for (int k = 0; k < len; k++) if (Math.abs(p[k]) > Math.abs(p[pk])) pk = k;
        double thr = EcgSegments.PTHR * Math.abs(p[pk]);
        int l = pk;
        while (l > 0 && Math.abs(p[l]) > thr) l--;
        return (a + l - i0) * 2.0;
    }

    /** 0.148.0 W1Port.delin N2 T end (no 200 ms cap, no 120 ms refusal), for the comparison only. */
    static double oldTEnd(double[] b, double rrMs) {
        int n = b.length, i0 = W1Port.rIndex(b);
        double[] ad = W1Port.gradient(W1Port.smooth(W1Port.lpCopy(b, W1Port.LPD_HZ), W1Port.QSM));
        for (int i = 0; i < n; i++) ad[i] = Math.abs(ad[i]);
        double sm = Double.NEGATIVE_INFINITY;
        for (int i = Math.max(0, i0 - 40); i <= Math.min(n - 1, i0 + 50); i++) sm = Math.max(sm, ad[i]);
        boolean[] big = new boolean[n], lowm = new boolean[n];
        for (int i = 0; i < n; i++) { big[i] = ad[i] >= W1Port.BIG * sm; lowm[i] = ad[i] < W1Port.LOW * sm; }
        int fs = -1, ls = -1;
        for (int i = Math.max(0, i0 - 50); i <= i0; i++) if (big[i]) { fs = i; break; }
        for (int i = i0; i <= Math.min(n - 1, i0 + 60); i++) if (big[i]) ls = i;
        int onset = W1Port.consec(lowm, fs - 1, -1, W1Port.QN), J = W1Port.consec(lowm, ls + 1, 1, W1Port.QN);
        double base = W1Port.median(b, Math.max(onset - 20, 0), Math.max(onset - 5, 1)), qOn = (onset - i0) * 2.0, qOff = (J - i0) * 2.0;
        int lo = (int) Math.rint((qOff + 40) / 2.0) + i0, hi = Math.min((int) Math.rint(Math.min(qOff + 420, 0.62 * rrMs) / 2.0) + i0, n - 5);
        double[] y = W1Port.smooth(b, W1Port.TSM);
        for (int i = 0; i < n; i++) y[i] -= base;
        int ta = lo;
        for (int i = lo + 1; i < hi; i++) if (Math.abs(y[i]) > Math.abs(y[ta])) ta = i;
        int tp = y[ta] < 0 ? -1 : 1;
        double[] yy = W1Port.lpCopy(b, W1Port.TLP_HZ);
        for (int i = 0; i < n; i++) yy[i] = (yy[i] - base) * tp;
        double[] dy = W1Port.gradient(yy);
        int zE = Math.min(Math.min(ta + 150, n - 2), i0 + (int) Math.rint((rrMs + qOn - 20) / 2.0));
        int dd = ta;
        for (int i = ta + 1; i < zE; i++) if (dy[i] < dy[dd]) dd = i;
        return dy[dd] < 0 ? (dd - i0) * 2.0 + yy[dd] / (-dy[dd]) + W1Port.TOFF_MS : Double.NaN;
    }

    /** 0.148.0 EcgSegments.fid T end (search to the next QRS onset - 20 ms, no 200 ms cap, no refusal), for the comparison only. */
    static double oldSegTEnd(double[] b, int i0, EcgSegments.Fid f, double rrMs) {
        int n = b.length;
        int lo = (int) Math.rint((f.qrsOff + 40) / 2.0) + i0, hi = Math.min((int) Math.rint(Math.min(f.qrsOff + 420, 0.62 * rrMs) / 2.0) + i0, n - 5);
        double[] y = EcgSegments.smooth(b, 5);
        for (int i = 0; i < n; i++) y[i] -= f.base;
        int ta = lo;
        for (int i = lo; i < hi; i++) if (Math.abs(y[i]) > Math.abs(y[ta])) ta = i;
        double tp = y[ta] < 0 ? -1 : 1;
        double[] yy = new double[n];
        for (int i = 0; i < n; i++) yy[i] = y[i] * tp;
        double[] dy = EcgSegments.gradient(yy, 2.0);
        int z = Math.min(ta + 150, n - 2);
        z = Math.max(Math.min(z, i0 + (int) Math.rint((rrMs + f.qrsOn - 20) / 2.0)), ta + 1);
        int dd = ta;
        for (int i = ta; i < z; i++) if (dy[i] < dy[dd]) dd = i;
        return dy[dd] < 0 ? (dd - i0) * 2.0 + yy[dd] / (-dy[dd]) + EcgSegments.TEND_OFF_MS : Double.NaN;
    }

    static int rOf(double[] b) { int ri = R; for (int i = R - 12; i <= R + 12; i++) if (b[i] > b[ri]) ri = i; return ri; }

    public static void main(String[] a) throws Exception {
        T.suite("WaveBounds149Test");
        // ---- (1) P wave after a T-P baseline drift (the baseline still coming back up after the previous beat): P 80 uV on -220 .. -120 ms, drift -80 uV x exp(-(t + 400) / 80 ms):
        //      the line through the window ends runs under the drift, so the 12 % walk stays above threshold back to the window start (as LUDB 151: -324 against -210 ms)
        double[] pb = qrs();
        hann(pb, -220, -120, 80);
        hann(pb, 150, 450, 250);
        for (int i = 0; i < L; i++) { double t = (i - R) * 2.0; pb[i] -= 80 * Math.exp(-(t + 400) / 80.0); }
        int ri = rOf(pb);
        EcgSegments.Fid f1 = EcgSegments.fid(pb, ri, 1000);
        double o1 = old12(pb, ri, f1, 1000);
        T.ok("drift beat: QRS and T found, P found and not at the window edge", f1 != null && f1.hasT && f1.hasP && !f1.pEdge);
        T.ok("drift beat: the 0.148.0 12 % walk ran back into the drift (more than 40 ms before the true P onset -220 ms): " + o1, o1 < -260);
        T.near("drift beat: P onset by the slope walk within 10 ms of the true onset -220 ms", -220 + 3, f1.pOn, 10);
        T.near("drift beat: PR = QRS onset - P onset", f1.qrsOn - f1.pOn, f1.pr, 1e-9);
        T.ok("drift beat: P peak and P offset still from the 12 % walk window (peak -170 +- 6, offset after the peak)", Math.abs(f1.pPeak + 170) <= 6 && f1.pOff > f1.pPeak);
        int onIdx = ri + (int) Math.round(f1.qrsOn / 2.0), pkIdx = ri + (int) Math.round(f1.pPeak / 2.0);
        T.eq("drift beat: the onset is exactly SixWave.pBounds on smooth(b, 4) from the table's P peak and QRS onset", (double) ((SixWave.pBounds(SixWave.smooth(pb, 4), pkIdx, onIdx)[0] - ri) * 2.0), f1.pOn);
        EcgSegments.Fid fl = EcgSegments.fid(pb, ri, 1000, false);
        T.ok("drift beat: the live path (s1 false, LiveMeasure's 0.108.2 notes) keeps the 12 % walk", fl != null && fl.hasP && fl.pOn < -260);
        // the same beat through EcgSegments.measure (the table): 12 identical beats, PR from the slope walk, pPresent unchanged
        java.util.List<double[]> beats = new java.util.ArrayList<>();
        for (int k = 0; k < 12; k++) beats.add(pb.clone());
        EcgSegments.Result s1 = EcgSegments.measure(beats, 1.0, 1.0, R);
        T.ok("drift beat in measure(): P present, PR = QRS onset - slope-walk onset, PR range found (identical beats: half-width 0)", s1.valid && s1.pPresent && Math.abs(s1.prMs - (s1.qrsOnMs - f1.pOn)) < 1e-9 && s1.prHwMs == 0.0 && s1.prOk);
        // a beat without a P wave (AF-like flat baseline + drift): still no P (pEdge / pPresent rule unchanged)
        double[] np = qrs();
        hann(np, 150, 450, 250);
        for (int i = 0; i < L; i++) { double t = (i - R) * 2.0; np[i] += 3 * Math.sin(2 * Math.PI * t / 160.0); }
        java.util.List<double[]> nb = new java.util.ArrayList<>();
        for (int k = 0; k < 12; k++) nb.add(np.clone());
        T.ok("no-P beat: pPresent stays false (3 uV ripple, P rule = 3 % of R or 4 x noise)", !EcgSegments.measure(nb, 1.0, 1.0, R).pPresent);

        // ---- (2) a low T wave (120 uV on 120 .. 360 ms) and the next beat's tall P (150 uV on 420 .. 520 ms), RR 640 ms
        double[] tb = qrs();
        hann(tb, -220, -120, 80);
        hann(tb, 120, 360, 120);
        hann(tb, 420, 520, 150);
        nextQrs(tb, 640);
        double oldW = oldTEnd(tb, 640);
        W1Port.Fid w = W1Port.n2(tb, 640);
        T.ok("next-P beat: the 0.148.0 tangent search took the next P wave's down-slope (T end after 450 ms): " + oldW, oldW > 450);
        T.ok("next-P beat: W1Port.n2 T end now on the T wave (360 .. 400 ms; tangent + 20 ms): " + w.tEndMs, w.tEndMs > 355 && w.tEndMs < 400);
        T.near("next-P beat: QT = T end - QRS onset", w.tEndMs - w.qrsOnMs, w.qtMs, 1e-9);
        int rt = rOf(tb);
        EcgSegments.Fid ft = EcgSegments.fid(tb, rt, 640);
        double oldS = oldSegTEnd(tb, rt, ft, 640);
        T.ok("next-P beat: the 0.148.0 table T end ran into the next P too: " + oldS, oldS > 450);
        T.ok("next-P beat: EcgSegments.fid T end now on the T wave (350 .. 400 ms; tangent + 15 ms): " + ft.tEnd, ft.tEnd > 350 && ft.tEnd < 400);
        T.ok("next-P beat: the search end is 200 ms after the T peak", EcgSegments.tEndSearchEnd(300, L, rt, 640, ft.qrsOn, true) == 300 + W1Port.TEND_SEARCH_N
                && EcgSegments.tEndSearchEnd(300, L, rt, 640, ft.qrsOn, false) == Math.min(300 + 150, L - 2));

        // ---- (3) a tangent that runs more than 120 ms: a T bump (50 uV on 150 .. 350 ms) on a level raised 100 uV from 60 ms to the window end
        double[] rb = qrs();
        hann(rb, -220, -120, 80);
        for (int i = 0; i < L; i++) { double t = (i - R) * 2.0; if (t > 60) rb[i] += 100 * Math.min(1, (t - 60) / 40.0); }
        hann(rb, 150, 350, 50);
        double oldR = oldTEnd(rb, 1000);
        W1Port.Fid wr = W1Port.n2(rb, 1000);
        T.ok("raised level: the 0.148.0 tangent ran far (T end > 450 ms): " + oldR, oldR > 450);
        T.ok("raised level: W1Port.n2 refuses it (T end and QT NaN, why named)", Double.isNaN(wr.tEndMs) && Double.isNaN(wr.qtMs) && wr.why.equals("T end tangent runs more than 120 ms") && !Double.isNaN(wr.qrsOnMs) && !Double.isNaN(wr.tPeakMs));
        int rr2 = rOf(rb);
        EcgSegments.Fid fr = EcgSegments.fid(rb, rr2, 1000), frl = EcgSegments.fid(rb, rr2, 1000, false);
        T.ok("raised level: EcgSegments.fid refuses it on the report path (T found, T end and QT NaN)", fr.hasT && Double.isNaN(fr.tEnd) && Double.isNaN(fr.qt));
        T.ok("raised level: the live path (s1 false) keeps its 0.108.2 T end", frl.hasT && !Double.isNaN(frl.tEnd) && frl.tEnd > 450);

        // ---- (4) a normal beat (RR 1000 ms, T 250 uV on 150 .. 450 ms): T end, QRS onset and offset as in 0.148.0
        double[] ob = qrs();
        hann(ob, -220, -120, 80);
        hann(ob, 150, 450, 250);
        W1Port.Fid wo = W1Port.n2(ob, 1000);
        T.eq("normal beat: W1Port.n2 T end identical to the 0.148.0 code", oldTEnd(ob, 1000), wo.tEndMs);
        T.ok("normal beat: W1Port.n2 T end near the true end 450 ms (+ 20 ms tangent offset, within 40)", Math.abs(wo.tEndMs - 470) < 40);
        int ro = rOf(ob);
        EcgSegments.Fid fo = EcgSegments.fid(ob, ro, 1000), fol = EcgSegments.fid(ob, ro, 1000, false);
        T.eq("normal beat: EcgSegments.fid T end identical to the 0.148.0 code", oldSegTEnd(ob, ro, fo, 1000), fo.tEnd);
        T.ok("normal beat: QRS onset / offset identical on both paths (the QRS rules are not touched)", fo.qrsOn == fol.qrsOn && fo.qrsOff == fol.qrsOff && fo.qrsOn < 0 && fo.qrsOff > 0);
        T.near("normal beat: slope-walk P onset within 10 ms of -220", -217, fo.pOn, 10);
        T.near("normal beat: the 12 % walk within 15 ms of -220 (both fine on a clean beat)", -215, old12(ob, ro, fo, 1000), 15);

        // ---- (5) words (Q3) and the analysis tag (Q4)
        MetricMeaning q = MetricMeaning.get(MetricMeaning.QT), qc = MetricMeaning.get(MetricMeaning.QTC);
        T.ok("QT: median error about 11 ms, some readings much further off; no 'Typical error 12 ms'", q.uncText.startsWith("Median error about 11 ms against 104 annotated ECGs, but some readings are much further off") && !q.uncText.contains("Typical error 12"));
        T.ok("QTc: median error about 11 ms, some readings much further off", qc.uncText.startsWith("Median error about 11 ms (some readings are much further off)") && !qc.uncText.contains("Typical error 12"));
        T.ok("QTc range and EcgOpinion: the strap / chest-strap gap depends on how the T end is measured, which is closer to a 12-lead is not known", qc.range.contains("depends on how the end of the T wave is measured")
                && qc.range.contains("Which of the two is closer to a hospital 12-lead ECG is not known") && EcgOpinion.QTC_CHEST147.contains("Which of the two is closer to a hospital 12-lead ECG is not known")
                && !qc.range.contains("15 to 26") && !EcgOpinion.QTC_CHEST147.contains("15 to 26") && !MetricMeaning.qtcFor(true).range.contains("15 to 26"));
        // was: T.eq("Q4: the analysis tag (ecg-ver) marks the new wave-boundary method", "0.149.0", EcgReport.BUILD);      // 0.150.0 V (was)
        // was: T.eq("Q4: the analysis tag (ecg-ver) marks the new wave-boundary method (0.149.0; 0.150.0 since E1 / E2 / X1)", "0.150.0", EcgReport.BUILD);      // 0.150.0 V: renewed on purpose: the analysis tag 0.150.0      // 0.151.0 HRFIX (was)
        T.eq("Q4: the analysis tag (ecg-ver) marks the new wave-boundary method (0.149.0; 0.150.0 since E1 / E2 / X1)", "0.151.0", EcgReport.BUILD);      // 0.150.0 V: renewed on purpose: the analysis tag 0.150.0      // 0.151.0 HRFIX: renewed on purpose: the analysis tag 0.151.0 (heart-rate guards)
        T.ok("Q4: still counts as the 0.116.0 HRV method for Baseline", Baseline.atLeast(EcgReport.BUILD, "0.116.0"));
        T.ok("the caps are SixWave.tEnd's own limits (200 ms = 100 samples, 120 ms)", W1Port.TEND_SEARCH_N * W1Port.DT == 200.0 && W1Port.TEND_MAX_EXTRAP_MS == SixWave.MAX_EXTRAP_MS);

        { String gt = T.text("app/src/test/java/com/noop/mgecg/golden.txt"); int moved = 0, back = 0; for (String l : gt.split("\n", -1)) { String o = goldenOld(l); if (!o.equals(l)) moved++; }
          for (String o : GOLDEN_Q_OLD) if (gt.contains("\n" + o + "\n")) back++;
          T.ok("golden.txt: the 18 ecg.*.qt.seg values Q moves hold their new values (" + moved + " moved, " + back + " still old)", moved == 18 && back == 0); }
        // ---- (6) strip-back: each file 0.149.0 Q touches, its 0.149.0 lines out (UpdateCheckTest.un149) = git 5916910
        String[][] base = {
            { "app/src/main/java/com/noop/mgecg/EcgSegments.java", "cf8d939df3dc3a936ba3d17fb38eebd0bd375233338d27e3f85369d0a51e156d" },
            { "app/src/main/java/com/noop/mgecg/W1Port.java", "82172c804e30018b0ef621df9b2a4c8c52065cd225589f04cd0c527070293705" },
            { "app/src/main/java/com/noop/mgecg/EcgOpinion.java", "68dbca4fff27e7eef5b79f17992806e332c998bab87aa0cd9051edbafdb6d580" },
            { "app/src/main/java/com/noop/mgecg/MetricMeaning.java", "ab5ac04749cb47111812b757afed021c05c1b263a06e7b9cf7823e55f86e44ff" },
            { "app/src/main/java/com/noop/mgecg/EcgReport.java", "5489f33f22fb03ecd09f21228889a8fc5438d84e3eb6e449789efbdcfae212ea" },
            { "app/src/test/java/com/noop/mgecg/Merge147Test.java", "df0f90628d203d099d5c308ee0b1d72f7bd3a62306b6e5953aa02bb034f20f4a" },
            { "app/src/test/java/com/noop/mgecg/Fix147BTest.java", "ad2121c925ab8a77f8bbdb8db79fbe23cea05972ed129253d3472d540398175a" },
            { "app/src/test/java/com/noop/mgecg/QtBand148Test.java", "372e7b1100cf706330757eb0bb90c74c723656a30d75644ad4ff9ea9ad26f9ca" },
            { "app/src/test/java/com/noop/mgecg/Build148Test.java", "1ac4bd81d42fc6befbe2bda9c0bd436222acbc52c66cbfd8e14496ccae03248b" },
            { "app/src/test/java/com/noop/mgecg/GoldenTest.java", "7fe4c576b6ce07ec8da7f9fbe2b1da1f4714e53e7db7a006e7ba7abc159a05c6" },
            { "app/src/test/java/com/noop/mgecg/H10FreezeTest.java", "443ab9b61776262e3d2e15ca7f3ec11a711956c28b0559b2369d07c4c3c8e07a" },
        };
        for (String[] f : base) {
            String tx = T.text(f[0]);
            T.ok(f[0] + ": has 0.149.0 Q lines (or its Q header)", tx.contains("// 0.149.0 Q") || tx.contains("\n// FILE VERSION 0.149.0 (21 Dec 2026): (Q) "));
            T.eq(f[0] + ": minus its 0.149.0 lines = git 5916910", f[1], UpdateCheckTest.sha(UpdateCheckTest.un149(tx).getBytes(StandardCharsets.UTF_8)));
        }
        for (String f : new String[]{ "EcgSegments.java", "W1Port.java", "EcgOpinion.java", "MetricMeaning.java" })
            T.ok(f + ": FILE VERSION 0.149.0 (Q) header", T.text("app/src/main/java/com/noop/mgecg/" + f).contains("\n// FILE VERSION 0.149.0 (21 Dec 2026): (Q) "));
        // renewed after the merge into b149 (BUILDER149): EcgReport also carries item P's lines and Q's QT wording (text sweep); was: every 0.149.0 line of EcgReport counted, 2 wanted
        // was: { String er = T.text("app/src/main/java/com/noop/mgecg/EcgReport.java"); int build = 0, text = 0, other = 0;      // 0.155.0 PINS (was)
        { String er = UpdateCheckTest.un1550(T.text("app/src/main/java/com/noop/mgecg/EcgReport.java")); int build = 0, text = 0, other = 0;      // 0.155.0 PINS: renewed on purpose (SEGFIX / WEIGHTBEAT)
          for (String l : er.split("\n")) { if (!l.contains("// 0.149.0 Q")) continue;
              if (l.contains("String BUILD = ")) build++; else if (l.contains("QT_WRIST_NOTE = ") || l.contains("median error about 11 ms") || l.contains("typical error 12 ms")) text++; else other++; }
          T.ok("EcgReport: its 0.149.0 Q lines are the BUILD value line and its was-line (" + build + ") and the QT wording lines with their was-lines (" + text + "), nothing else (" + other + ")", build == 2 && text == 6 && other == 0); }
        System.exit(T.done());
    }
}
