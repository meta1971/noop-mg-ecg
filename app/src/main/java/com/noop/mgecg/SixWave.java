package com.noop.mgecg;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

// FILE VERSION 0.150.0 (22 Dec 2026): (X1) the SHOWN QRS edges (QRS onset, end, duration, the single-lead QRS and PR's end) by the slope threshold KQ_ON / KQ_OFF 0.06 (agent ECGDELIN option 3: global QRS onset bias +9.7 -> +2.9 ms, QRS -19.2 -> -5.2 ms on LUDB I+II+III; QTDB +9.2 -> +3.2 / -12.0 -> +1.3 ms; both halves); every other measure (PQ level, P, T wave, QT, axes, angle) keeps the 0.12 edges (KQ_REST): on held-out FDA ECGRDVQ the earlier onset made QT worse in both halves (agent XVALDELIN: MAE 10.3 -> 15.4 ms) and on PTB-XL the axes against 12SL got slightly worse. The card's typical errors (TYP_*) re-derived on PTB-XL. (X5) the QRS-T angle's reference words by the sex set in the app (SEX, from HrProfile.male via LeadSheet.load): ARIC frontal QRS-T 95th centile men 73, women 67 degrees (Zhang et al., Am J Cardiol 2007, n 13,973, age 45-64).
// FILE VERSION 0.150.0 (22 Dec 2026): (T) text only (NORMSECG P2-6, P2-7; integrator, the items B150TEXT left for B150SIX): angleRef calls ARIC a general population and adds the PTB-XL strictly-normal 95th centile (about 50 degrees, men and women alike); one card line after the axes gives the usual adult axes (QRS -30 to +90, AHA/ACCF/HRS 2009; QRS / T / P in the 50s, Rijnbeek 2014). No number the app computes changes.
// FILE VERSION 0.119.0 (6 Dec 2026): NEW. The waves of a six-lead result (SixLead.join), measured across the simultaneous limb leads. Pure Java 8, no Android classes (tested off the phone).
//  (1) frontal P, QRS and T axes from net areas (P: onset to offset of the P wave, against a straight line between its two ends; QRS: global onset to end; T: QRS end to T end; both against the PQ level)
//      fitted to the MEASURED limb leads (weighted least squares, weight 1 / noise^2; two leads: exact; areas do not depend on the timing between straps), and the frontal QRS-T angle
//      |QRS axis - T axis| (0..180 degrees). Usual adult range: upper limit of normal historically 45-60 degrees (Oehler et al., Ann Noninvasive Electrocardiol 2014, review); 100 degrees or more
//      abnormal (Aro et al., Europace 2012, frontal QRS-T >= 100 degrees and arrhythmic death).
//  (2) global intervals across the simultaneous leads: QRS onset = earliest, QRS end = latest over the leads with adequate signal (QRS peak-to-peak >= QRS_SNR_MIN x noise and >= QRS_REL_MIN of
//      the largest lead). T end = the tangent end of the vector magnitude of the measured limb leads, which is the latest T end over every frontal projection (each lead's own T end and the
//      latest of them are kept for the log: on the PTB-XL test the per-lead 'latest' rule erred 29 ms against 19 ms for the vector, two straps); shown only when at least one lead has an
//      adequate T (>= T_SNR_MIN x noise and >= T_REL_MIN of the largest T). Two straps (no closure): only the two MEASURED leads count and the timing between them is the join's assumption
//      (QRS energy centre), so the global numbers are marked approximate. QT = T end - QRS onset, QTc Fridericia = QT / RR^(1/3) (RR from the beats every strap saw).
//      Beside them each measured lead's own QRS and QT by the same method ("single-lead values").
//  (3) P wave and PR from the lead with the largest P that clears P_SNR_MIN x noise (usually II), the lead named; PR = P onset (that lead) to the global QRS onset. Not shown when the rhythm of
//      the beats every strap saw is irregular (P_IRREG_MAX_PCT).
//  (4) per-lead signal to noise (QRS, T, P peak against the averaged beat's noise): measured leads from the odd / even split of the strap's beat windows (else noise / sqrt(beats)),
//      derived leads by the join's sums (independent straps).
// The strap's own 0.40 Hz pole is undone on every lead first (UNDO_FC_HZ, EcgIntervals.undoHighPass, as the single-lead report does): left in, its tail after the QRS turned the T axis by
// +18 degrees and the QRS-T angle by +25 to +30 degrees on the PTB-XL strap-like check.
// Every number carries a confidence word and, on the card, a typical error (TYP_*); a number the noise does not allow is 'not shown' with the reason. A failure here never touches the join
// (SixLead catches it; Result.waves = null).
// Validation (E2, 6 Dec 2026): PhysioNet PTB-XL 500 Hz, leads I + III (+ II) only, strap-like chain (0.40 Hz pole, his held wrist / ankle noise, 0.67-40 Hz band, LeadPacket, SixLead.join)
// against the same measures from all 12 leads and against the PTB-XL+ 12SL global features (400 held-out records, folds 9-10).
final class SixWave {
    private SixWave() { }

    static final int FS = 500;
    static final String[] SIX = { "I", "II", "III", "aVR", "aVL", "aVF" };
    static final double[] ANG = { 0, 60, 120, -150, -30, 90 };                 // hexaxial direction of each lead's positive pole (degrees)

    // Tunables (volatile like EcgIntervals' own; the app never changes them, the off-phone tests do).
    // QRS boundaries: the slope envelope (|d/dt| over 10 ms) walked out from its peak until it stays under max(KQ x its peak, NOISE_X x the window's quiet slope) for QUIET samples
    // was: static volatile double KQ_ON = 0.12, KQ_OFF = 0.12, NOISE_X = 3.0;      // 0.150.0 X1 (was)
    static volatile double KQ_ON = 0.06, KQ_OFF = 0.06, NOISE_X = 3.0;      // 0.150.0 X1: the SHOWN QRS edges (QRS onset / end / duration, single-lead QRS, PR's end) at 0.06 (ECGDELIN option 3): at 0.12 they sat inside the QRS
    // 0.150.0 X1: KQ_REST = the edges the PQ level, the P search, the T wave, QT and the axes keep (0.12, the shipped value). QT's reference behaviour (T end with TANGENT_MS, the card's QT) was validated with these edges; on the FDA ECGRDVQ set the 0.06 onset made the six-lead QT worse in both halves (agent XVALDELIN: MAE 10.3 -> 15.4 ms, bias +8.9 -> +15.0: the T end sits about 16 ms late there, so an earlier onset lengthens QT), and on PTB-XL the axes against 12SL got slightly worse (QRS axis MAE 7.7 -> 8.6, angle 11.8 -> 12.7 degrees, both halves).
    static volatile double KQ_REST = 0.12;      // 0.150.0 X1
    static volatile int QUIET = 6;
    // T end: tangent on the steepest descent after the T peak meeting the PQ level, plus TANGENT_MS (EcgIntervals' own rule); TEND = 0 tangent, 1 trapezium area (Vazquez-Seisdedos 2011)
    static volatile double TANGENT_MS = 15, BIPHASIC = 0.5, MAX_EXTRAP_MS = 120; static volatile int TEND = 0;
    // global T end: TEND_RULE 0 = the latest single-lead T end of the adequate leads, 1 = the tangent T end of the vector magnitude; TP_NEAR_MS: each lead's T peak within this of the vector's
    static volatile int TEND_RULE = 1, VM_ALL = 0; static volatile double TP_NEAR_MS = 60;
    // P: slope walk with KP x the P's own steepest slope, QUIET_P samples
    static volatile double KP = 0.20; static volatile int QUIET_P = 4;
    // adequacy
    static volatile double SIGMA_FLOOR_UV = 0.5;      // the least noise an averaged beat is given (uV)
    static volatile double QRS_SNR_MIN = 10, QRS_REL_MIN = 0.25, T_SNR_MIN = 8, T_REL_MIN = 0.20, P_SNR_MIN = 5, P_MIN_UV = 20;
    // P is not shown when more than this share of the beat-to-beat intervals (seen by every strap) are more than 15 % from their median (PTB-XL test: AF / flutter with a P shown 10 -> 3 of 31)
    static volatile double P_IRREG_MAX_PCT = 30;
    // axis confidence from the propagated area noise: good <= AX_GOOD, fair <= AX_FAIR, low <= AX_SHOW, else not shown (degrees, one SD)
    static volatile double AX_GOOD = 5, AX_FAIR = 12, AX_SHOW = 25;
    // the strap's own first-order high-pass undone on every lead before measuring (Hz, 0 = as joined); set from the validation
    static volatile double UNDO_FC_HZ = 0.40;
    static volatile int SEX = 0;      // 0.150.0 X5: the sex set in the app (HrProfile.male, put here by LeadSheet.load): 1 male, 2 female, 0 not known (off the phone: both numbers shown)
    // was: // typical errors quoted on the card: mean absolute error against the PTB-XL+ 12SL global values on the 400 held-out PTB-XL test records (folds 9-10), two straps (I and III),      // 0.150.0 X1 (was)
    // was: // strap-like chain (E2, 6 Dec 2026); NaN = not quoted. Biases there: QT -7 ms, QRS -13 ms (limb leads only), QRS-T angle +6 degrees, PR +6 ms.      // 0.150.0 X1 (was)
    // typical errors quoted on the card: mean absolute error against the PTB-XL+ 12SL global values; NaN = not quoted. 0.150.0 X1: re-derived on 1,200 PTB-XL test records (folds 9-10, the first 1,200 by ecg_id with 12SL values), two straps (I and III): each lead through the strap's 0.40 Hz pole, LeadBeat's own packet, SixLead.join (agent B150SIX, PtbSixHarness), with the shown QRS edges at 0.06 and everything else at KQ_REST.      // 0.150.0 X1
    // 0.150.0 X1: whole set (even / odd ecg_id): QT 15.9 (16.3 / 15.6) ms, QRS 11.1 (11.6 / 10.6) ms, QRS-T angle 11.8 (12.5 / 11.0), T axis 9.7 (10.4 / 9.1), QRS axis 7.7 (7.5 / 8.0), P axis 10.8 (11.6 / 10.0) degrees, PR 12.9 (12.6 / 13.3) ms. Biases: QT -5.5 ms, QRS +1.3 ms, angle +5.6 degrees, PR -1.3 ms. With 0.12 for the QRS too, this chain gave E2's biases back (QRS -12.8, QT -5.5, angle +5.6, PR +4.8; QRS 15.7, PR 14.3 ms); E2's errors were 1-4 higher (it added his wrist / ankle noise). Held out (agent XVALDELIN): FDA ECGRDVQ QT 10.3, QRS 12.2, PR 5.6 ms; PTB-XL folds 1-8 vs 12SL QT 19.2, QRS 11.4, PR 9.7 ms.      // 0.150.0 X1
    // was: static volatile double TYP_QT_MS = 19, TYP_QRS_MS = 16, TYP_ANGLE_DEG = 14, TYP_TAXIS_DEG = 12, TYP_QRSAXIS_DEG = 8, TYP_PAXIS_DEG = 12, TYP_PR_MS = 16;      // 0.150.0 X1 (was)
    static volatile double TYP_QT_MS = 16, TYP_QRS_MS = 11, TYP_ANGLE_DEG = 12, TYP_TAXIS_DEG = 10, TYP_QRSAXIS_DEG = 8, TYP_PAXIS_DEG = 11, TYP_PR_MS = 13;      // 0.150.0 X1: PTB-XL (above)

    /** One lead's fiducials (sample indices on the join's time base; NaN = not found). */
    static final class Lead {
        String name; boolean allow; double sigma = Double.NaN;
        double on = Double.NaN, off = Double.NaN, pp = Double.NaN, base = Double.NaN;
        double on6 = Double.NaN, off6 = Double.NaN;      // 0.150.0 X1: the shown QRS edges (KQ_ON / KQ_OFF); on / off = the KQ_REST edges
        double tPeak = Double.NaN, tAmp = Double.NaN, tEnd = Double.NaN;
        double pPeak = Double.NaN, pAmp = Double.NaN;
        boolean useQrs, useT;
    }

    /** What the card and the log show. Times in ms from the anchor's R apex (Result.pre); NaN = not measured. */
    public static final class Waves {
        public boolean ok; public String why = "";
        public String[] lead; public boolean[] measured, usedQrs, usedT;
        public double[] noiseUv, qrsSnrDb, tSnrDb, pSnrDb, leadQrsMs, leadQtMs;
        public double[] leadOnMs, leadOffMs, leadTEndMs, leadTAmpUv;      // each lead's own QRS onset / end, T end and T size (ms from the apex, uV)
        public double rrS = Double.NaN;
        public double qrsOnMs = Double.NaN, qrsOffMs = Double.NaN, tEndMs = Double.NaN, qrsMs = Double.NaN, qtMs = Double.NaN, qtcFMs = Double.NaN;
        public double qtMaxSingleMs = Double.NaN;          // the longest single-lead QT of the leads used for T (alignment-free)
        public double tEndVmMs = Double.NaN, tEndLatestMs = Double.NaN;      // T end of the vector magnitude, and the latest single-lead T end of the leads used (both kept for the log)
        public boolean approxTiming;                         // two straps: the timing between the measured leads is the join's assumption
        public String qrsConf = "", qtConf = "", qtWhy = "", qrsWhy = "";
        public String pLead = ""; public boolean pMeasured; public double pAmpUv = Double.NaN, pOnMs = Double.NaN, pOffMs = Double.NaN, pDurMs = Double.NaN, prMs = Double.NaN;
        public String pWhy = "";
        public double pAxisDeg = Double.NaN, qrsAxisDeg = Double.NaN, tAxisDeg = Double.NaN, angleDeg = Double.NaN;
        public double pAxisSd = Double.NaN, qrsAxisSd = Double.NaN, tAxisSd = Double.NaN, angleSd = Double.NaN;
        public String pAxisConf = "", qrsAxisConf = "", tAxisConf = "", angleConf = "", axisWhy = "";
        public String fitLeads = "";
    }

    // ---------------------------------------------------------------- from a join result

    /** The waves of a six-lead join; null when r is not a six-lead result. */
    static Waves of(SixLead.Result r, LeadPacket[] ps) {
        if (r == null || !r.ok || r.leads == null || !r.leads.containsKey("II") || !r.leads.containsKey("aVF")) return null;
        int n = ps == null ? 0 : ps.length;
        double[] sb = { Double.NaN, Double.NaN, Double.NaN }; boolean[] mb = new boolean[3];
        double[] dv = r.divided;
        int[] order = new int[n]; int m = 0;
        if (r.anchor >= 0 && r.anchor < n) order[m++] = r.anchor;
        for (int k = 0; k < n; k++) if (k != r.anchor) order[m++] = k;
        for (int q = 0; q < m; q++) {
            int k = order[q];
            if (ps[k] == null || r.packetLead == null || k >= r.packetLead.length) continue;
            String l = r.packetLead[k]; int j = "I".equals(l) ? 0 : "II".equals(l) ? 1 : "III".equals(l) ? 2 : -1;
            if (j < 0 || mb[j] || !"measured".equals(r.kind.get(SIX[j]))) continue;
            mb[j] = true; sb[j] = sigmaOf(ps[k], r, dv != null && k < dv.length ? dv[k] : 1.0);
        }
        int nm = (mb[0] ? 1 : 0) + (mb[1] ? 1 : 0) + (mb[2] ? 1 : 0);
        if (nm < 2) return null;
        double[][] c = coeffs(mb);
        double[][] x = new double[6][]; double[] sig = new double[6]; boolean[] allow = new boolean[6], meas = new boolean[6];
        for (int i = 0; i < 6; i++) {
            float[] f = r.leads.get(SIX[i]); if (f == null) return null;
            x[i] = new double[f.length]; for (int s = 0; s < f.length; s++) x[i][s] = f[s];
            double v = 0; for (int j = 0; j < 3; j++) if (mb[j]) v += c[i][j] * c[i][j] * sb[j] * sb[j];
            sig[i] = Math.sqrt(v);
            meas[i] = i < 3 && mb[i];
            allow[i] = r.closure || meas[i];
        }
        double rr = !Double.isNaN(r.rhythmHr) && r.rhythmHr > 20 && r.rhythmHr < 250 ? 60.0 / r.rhythmHr : Double.NaN;
        if (Double.isNaN(rr)) { List<Double> h = new ArrayList<Double>(); for (LeadPacket p : ps) if (p != null && p.hr > 20 && p.hr < 250) h.add(p.hr); if (!h.isEmpty()) { double[] a = new double[h.size()]; for (int i = 0; i < a.length; i++) a[i] = h.get(i); rr = 60.0 / median(a); } }
        int[] fit = new int[nm]; double[] fs = new double[nm]; int fi = 0;
        for (int j = 0; j < 3; j++) if (mb[j]) { fit[fi] = j; fs[fi] = sb[j]; fi++; }
        Waves w = measure(SIX, x, r.pre, sig, allow, meas, rr, fit, fs);
        w.approxTiming = !r.closure;
        if (w.ok && !w.pLead.isEmpty() && !Double.isNaN(r.rhythmIrregPct) && r.rhythmIrregPct > P_IRREG_MAX_PCT) {      // AF-like timing: what the averaged beat shows before the QRS is not a P wave to trust
            w.pWhy = String.format(Locale.UK, "the rhythm is irregular (%.0f %% of intervals more than 15 %% from the median), so a P wave in the averaged beat is not reliable", r.rhythmIrregPct);
            w.pLead = ""; w.pAmpUv = w.pOnMs = w.pOffMs = w.pDurMs = w.prMs = w.pAxisDeg = w.pAxisSd = Double.NaN; w.pAxisConf = "";
        }
        if (w.approxTiming) finishApprox(w);
        return w;
    }

    /** Coefficients of the six leads (rows I, II, III, aVR, aVL, aVF) on the measured base leads (columns I, II, III), by the join's own sums. */
    static double[][] coeffs(boolean[] mb) {
        double[] I = { 1, 0, 0 }, II = { 0, 1, 0 }, III = { 0, 0, 1 };
        if (mb[0] && mb[1] && !mb[2]) III = new double[] { -1, 1, 0 };
        else if (mb[0] && mb[2] && !mb[1]) II = new double[] { 1, 0, 1 };
        else if (mb[1] && mb[2] && !mb[0]) I = new double[] { 0, 1, -1 };
        double[][] c = new double[6][3];
        for (int j = 0; j < 3; j++) { c[0][j] = I[j]; c[1][j] = II[j]; c[2][j] = III[j]; c[3][j] = -(I[j] + II[j]) / 2; c[4][j] = (I[j] - III[j]) / 2; c[5][j] = (II[j] + III[j]) / 2; }
        return c;
    }

    /** Noise (uV RMS) of a packet's averaged beat as joined: half the odd / even split of its beat windows (medians), else 1.2533 x its per-beat noise / sqrt(beats); divided by the join's divisor. */
    static double sigmaOf(LeadPacket p, SixLead.Result r, double div) {
        double d = div > 0 && !Double.isInfinite(div) ? div : 1.0;
        int nAvg = "confirmed".equals(r.avgFrom) && r.avgBeats > 0 ? r.avgBeats : Math.max(1, p.cleanBeats);
        try {
            float[][] w = p.windows();
            if (w != null && w.length >= 20 && p.winLen > p.winPre + 150 && p.winPre >= 100) {
                int L = p.winLen, ho = (w.length + 1) / 2, he = w.length / 2;
                double[] co = new double[ho], ce = new double[he]; double ss = 0; int cnt = 0;
                int lo = Math.max(0, p.winPre - 150), hi = Math.min(L, p.winPre + 300);
                for (int j = lo; j < hi; j++) {
                    for (int g = 0, a = 0, b = 0; g < w.length; g++) { if ((g & 1) == 0) co[a++] = w[g][j]; else ce[b++] = w[g][j]; }
                    double e = (median(co) - median(ce)) / 2.0; ss += e * e; cnt++;
                }
                double s = Math.sqrt(ss / Math.max(1, cnt));
                if (nAvg < w.length) s *= Math.sqrt(w.length / (double) nAvg);
                if (s > 0) return s / d;
            }
        } catch (Throwable ignored) { }
        return 1.2533 * p.noiseUv / Math.sqrt(nAvg) / d;
    }

    // ---------------------------------------------------------------- the measurement (any set of simultaneous leads)

    /** names / x: the leads on one time base, apex of the anchor at pre; sigma: each lead's averaged-beat noise (uV); allow: may set a global boundary; measured: shown as measured;
     *  rrS: the RR interval (s); fit / fitSigma: indices into SIX order of the measured limb leads (0 I, 1 II, 2 III) with their noise, for the axes (null = no axes). */
    static Waves measure(String[] names, double[][] x0, int pre, double[] sigma, boolean[] allow, boolean[] measured, double rrS, int[] fit, double[] fitSigma) {
        Waves w = new Waves();
        int nl = names.length;
        w.lead = names.clone(); w.measured = measured.clone(); w.usedQrs = new boolean[nl]; w.usedT = new boolean[nl];
        sigma = sigma.clone(); for (int i = 0; i < nl; i++) if (!(sigma[i] >= SIGMA_FLOOR_UV)) sigma[i] = SIGMA_FLOOR_UV;      // a noise of 0 (or NaN) would make every SNR test pass or fail blindly
        w.noiseUv = sigma.clone(); w.qrsSnrDb = nan(nl); w.tSnrDb = nan(nl); w.pSnrDb = nan(nl); w.leadQrsMs = nan(nl); w.leadQtMs = nan(nl);
        w.leadOnMs = nan(nl); w.leadOffMs = nan(nl); w.leadTEndMs = nan(nl); w.leadTAmpUv = nan(nl);
        w.rrS = rrS;
        double rr = Double.isNaN(rrS) ? 1.0 : Math.max(0.33, Math.min(2.0, rrS));
        int len = x0[0].length;
        if (pre < 120 || len < pre + 200) { w.why = "averaged beats too short"; return w; }
        double[][] x = new double[nl][], xs = new double[nl][], env = new double[nl][];
        for (int i = 0; i < nl; i++) {
            x[i] = UNDO_FC_HZ > 0 ? EcgIntervals.undoHighPass(x0[i], UNDO_FC_HZ) : x0[i].clone();
            xs[i] = smooth(x[i], 4);
            env[i] = slopeEnv(x[i], 2);
        }
        Lead[] L = new Lead[nl];
        // 1. QRS per lead
        double ppMax = 0;
        for (int i = 0; i < nl; i++) {
            Lead d = L[i] = new Lead(); d.name = names[i]; d.allow = allow[i]; d.sigma = sigma[i];
            int a0 = Math.max(2, pre - 40), a1 = Math.min(len - 3, pre + 50);
            int pk = a0; for (int s = a0; s <= a1; s++) if (env[i][s] > env[i][pk]) pk = s;
            double[] q = Arrays.copyOfRange(env[i], 5, Math.min(60, pre - 100));
            Arrays.sort(q);
            double quiet = q.length == 0 ? 0 : q[q.length / 2];
            // was: double thOn = Math.max(KQ_ON * env[i][pk], NOISE_X * quiet), thOff = Math.max(KQ_OFF * env[i][pk], NOISE_X * quiet);      // 0.150.0 X1 (was)
            double thOn = Math.max(KQ_REST * env[i][pk], NOISE_X * quiet), thOff = Math.max(KQ_REST * env[i][pk], NOISE_X * quiet);      // 0.150.0 X1: the edges every measure but the shown QRS uses (0.12, as shipped)
            int on = walk(env[i], pk, -1, thOn, QUIET, 75), off = walk(env[i], pk, +1, thOff, QUIET, 100);
            if (on < 0 || off < 0) continue;
            d.on = on; d.off = off;
            int s6 = walk(env[i], pk, -1, Math.max(KQ_ON * env[i][pk], NOISE_X * quiet), QUIET, 75), e6 = walk(env[i], pk, +1, Math.max(KQ_OFF * env[i][pk], NOISE_X * quiet), QUIET, 100);      // 0.150.0 X1: the shown QRS edges
            d.on6 = s6 < 0 ? on : s6; d.off6 = e6 < 0 ? off : e6;      // 0.150.0 X1: no quiet stretch at the lower threshold: the KQ_REST edge
            double mx = -1e18, mn = 1e18; for (int s = on; s <= off; s++) { mx = Math.max(mx, x[i][s]); mn = Math.min(mn, x[i][s]); }
            d.pp = mx - mn; ppMax = Math.max(ppMax, d.pp);
            // was: w.leadQrsMs[i] = (off - on) * 1000.0 / FS; w.leadOnMs[i] = ms(on - pre); w.leadOffMs[i] = ms(off - pre);      // 0.150.0 X1 (was)
            w.leadQrsMs[i] = (d.off6 - d.on6) * 1000.0 / FS; w.leadOnMs[i] = ms(d.on6 - pre); w.leadOffMs[i] = ms(d.off6 - pre);      // 0.150.0 X1: shown edges
            if (sigma[i] > 0) w.qrsSnrDb[i] = 20 * Math.log10(d.pp / sigma[i]);
        }
        double gOn = Double.NaN, gOff = Double.NaN; int nq = 0;
        for (int i = 0; i < nl; i++) {
            Lead d = L[i];
            if (!d.allow || Double.isNaN(d.on) || !(d.pp >= QRS_REL_MIN * ppMax) || !(sigma[i] > 0 && d.pp >= QRS_SNR_MIN * sigma[i])) continue;
            d.useQrs = true; w.usedQrs[i] = true; nq++;
            gOn = Double.isNaN(gOn) ? d.on : Math.min(gOn, d.on); gOff = Double.isNaN(gOff) ? d.off : Math.max(gOff, d.off);
        }
        if (nq == 0) { w.why = "no lead has a clear QRS"; w.qrsWhy = "no lead with a clear QRS"; w.qtWhy = w.qrsWhy; w.pWhy = w.qrsWhy; w.axisWhy = w.qrsWhy; return w; }
        int on = (int) gOn, off = (int) gOff;
        double gOn6 = Double.NaN, gOff6 = Double.NaN; for (int i = 0; i < nl; i++) if (L[i].useQrs) { gOn6 = Double.isNaN(gOn6) ? L[i].on6 : Math.min(gOn6, L[i].on6); gOff6 = Double.isNaN(gOff6) ? L[i].off6 : Math.max(gOff6, L[i].off6); }      // 0.150.0 X1
        int on6 = (int) gOn6, off6 = (int) gOff6;      // 0.150.0 X1: the shown QRS onset / end (QRS, PR); on / off (KQ_REST) for the PQ level, the P search, T, QT and the axes
        // was: w.qrsOnMs = ms(on - pre); w.qrsOffMs = ms(off - pre); w.qrsMs = ms(off - on);      // 0.150.0 X1 (was)
        w.qrsOnMs = ms(on6 - pre); w.qrsOffMs = ms(off6 - pre); w.qrsMs = ms(off6 - on6);      // 0.150.0 X1
        w.qrsConf = nq >= 2 ? "good" : "fair";
        // 2. PQ level of every lead
        for (int i = 0; i < nl; i++) L[i].base = median(x[i], Math.max(0, on - 10), Math.max(1, on - 3));
        // 3. P (before T: the next beat's P limits the T search): the lead with the largest P that clears the noise
        int pWinLo = Math.max(5, on - (int) Math.round(Math.min(0.30, 0.45 * rr) * FS)), pWinHi = on - 20;
        int pl = -1;
        if (pWinHi > pWinLo + 20) for (int i = 0; i < nl; i++) {
            Lead d = L[i];
            int pp = pWinLo; for (int s = pWinLo; s <= pWinHi; s++) if (Math.abs(xs[i][s] - d.base) > Math.abs(xs[i][pp] - d.base)) pp = s;
            d.pPeak = pp; d.pAmp = Math.abs(xs[i][pp] - d.base);
            if (sigma[i] > 0) w.pSnrDb[i] = 20 * Math.log10(d.pAmp / sigma[i]);
            if (!(sigma[i] > 0 && d.pAmp >= P_SNR_MIN * sigma[i]) || d.pAmp < P_MIN_UV) continue;
            if (pl < 0 || d.pAmp > L[pl].pAmp * 1.0001 || (d.pAmp > L[pl].pAmp * 0.98 && measured[i] && !measured[pl])) pl = i;
        }
        int pOn = -1, pOff = -1;
        if (pl < 0) w.pWhy = "no lead shows a P wave clearly above the noise";
        else {
            int[] b = pBounds(xs[pl], (int) L[pl].pPeak, on);
            pOn = b[0]; pOff = b[1];
            double pr = ms(on - pOn), pd = ms(pOff - pOn);
            if (pOn < 0 || pOff <= pOn || pd < 40 || pd > 180 || pr < 70 || pr > 400) { w.pWhy = "the P wave in lead " + names[pl] + " has no clear start or end"; pOn = -1; }
            else {
                w.pLead = names[pl]; w.pMeasured = measured[pl]; w.pAmpUv = xs[pl][(int) L[pl].pPeak] - L[pl].base;
                // was: w.pOnMs = ms(pOn - pre); w.pOffMs = ms(pOff - pre); w.pDurMs = pd; w.prMs = pr;      // 0.150.0 X1 (was)
                w.pOnMs = ms(pOn - pre); w.pOffMs = ms(pOff - pre); w.pDurMs = pd; w.prMs = ms(on6 - pOn);      // 0.150.0 X1: PR ends at the shown QRS onset (the P wave itself and its checks keep the KQ_REST onset)
            }
        }
        // 4. T, before the next beat's P (its PR as this beat's, else 200 ms). The T peak of the vector magnitude (the measured limb leads' frontal vector, or the RMS of the allowed leads)
        //    fixes where each lead's own T peak is looked for (+-TP_NEAR_MS), so a late bump in a lead with a flat T is not taken for its T.
        int cap = Math.min(len - 4, on + (int) Math.round(rr * FS) - (pOn >= 0 ? on - pOn : (int) (0.20 * FS)) - 5);
        int tLo = off + 25, tHi = Math.min(Math.min(len - 40, cap - 20), pre + (int) Math.round(Math.min(0.62 * rr, 0.60) * FS));
        double[] vm = vmag(x, L, allow, sigma, fit, fitSigma, len);
        double vFloor = median(vm, Math.max(0, on - 15), Math.max(1, on - 2));
        double tMax = 0; int tpg = -1;
        if (tHi > tLo + 10) {
            double[] vs = smooth(vm, 4);
            tpg = tLo; for (int s = tLo; s <= tHi; s++) if (vs[s] > vs[tpg]) tpg = s;
            int a0 = Math.max(tLo, tpg - (int) Math.round(TP_NEAR_MS * FS / 1000.0)), a1 = Math.min(tHi, tpg + (int) Math.round(TP_NEAR_MS * FS / 1000.0));
            for (int i = 0; i < nl; i++) {
                Lead d = L[i];
                int tp = a0; for (int s = a0; s <= a1; s++) if (Math.abs(xs[i][s] - d.base) > Math.abs(xs[i][tp] - d.base)) tp = s;
                d.tPeak = tp; d.tAmp = Math.abs(xs[i][tp] - d.base); tMax = Math.max(tMax, d.tAmp);
                w.tSnrDb[i] = 20 * Math.log10(d.tAmp / sigma[i]);
                d.tEnd = tEnd(xs[i], tp, d.base, cap + 1);
                w.leadTAmpUv[i] = d.tAmp; w.leadTEndMs[i] = ms(d.tEnd - pre);
                if (!Double.isNaN(d.on) && !Double.isNaN(d.tEnd)) w.leadQtMs[i] = ms(d.tEnd - d.on);
            }
            double ve = tEnd(vs, tpg, vFloor, cap + 1);
            if (!Double.isNaN(ve)) w.tEndVmMs = ms(ve - pre);
        }
        double gTe = Double.NaN; int nt = 0; double tSnrSet = Double.NaN; double qtMax = Double.NaN;
        for (int i = 0; i < nl; i++) {
            Lead d = L[i];
            if (!d.allow || Double.isNaN(d.tEnd) || !(d.tAmp >= T_REL_MIN * tMax) || !(d.tAmp >= T_SNR_MIN * sigma[i])) continue;
            d.useT = true; w.usedT[i] = true; nt++;
            if (Double.isNaN(gTe) || d.tEnd > gTe) { gTe = d.tEnd; tSnrSet = d.tAmp / sigma[i]; }
            if (!Double.isNaN(w.leadQtMs[i])) qtMax = Double.isNaN(qtMax) ? w.leadQtMs[i] : Math.max(qtMax, w.leadQtMs[i]);
        }
        if (!Double.isNaN(gTe)) w.tEndLatestMs = ms(gTe - pre);
        if (TEND_RULE == 1 && nt > 0) { if (Double.isNaN(w.tEndVmMs)) nt = 0; else gTe = pre + w.tEndVmMs * FS / 1000.0; }
        w.qtMaxSingleMs = qtMax;
        if (nt == 0) w.qtWhy = tMax == 0 ? "no T wave found" : "the T wave is too small against the noise in every lead";
        else {
            w.tEndMs = ms(gTe - pre); w.qtMs = ms(gTe - on);
            if (!Double.isNaN(rrS)) w.qtcFMs = w.qtMs / Math.cbrt(rrS);
            w.qtConf = tSnrSet >= 15 && nt >= 2 ? "good" : tSnrSet >= 15 || nt >= 2 ? "fair" : "low";
            if (w.qtMs < 200 || w.qtMs > 700) { w.qtWhy = "T end outside 200-700 ms"; w.qtMs = Double.NaN; w.qtcFMs = Double.NaN; w.tEndMs = Double.NaN; w.qtConf = ""; nt = 0; }
        }
        // 5. axes from net areas on the measured limb leads
        if (fit != null && fit.length >= 2) {
            StringBuilder fl = new StringBuilder(); for (int j : fit) fl.append(fl.length() == 0 ? "" : ", ").append(SIX[j]);
            w.fitLeads = fl.toString();
            double[] a = new double[fit.length];
            for (int k = 0; k < fit.length; k++) a[k] = area(x[fit[k]], on, off, L[fit[k]].base, L[fit[k]].base);
            double[] v = fitAxis(fit, a, fitSigma, off - on + 1);
            w.qrsAxisDeg = v[0]; w.qrsAxisSd = v[1]; w.qrsAxisConf = conf(v[1]);
            if (nt > 0) {
                int te = (int) Math.round(gTe);
                for (int k = 0; k < fit.length; k++) a[k] = area(x[fit[k]], off, te, L[fit[k]].base, L[fit[k]].base);
                v = fitAxis(fit, a, fitSigma, te - off + 1);
                w.tAxisDeg = v[0]; w.tAxisSd = v[1]; w.tAxisConf = conf(v[1]);
                if (w.tAxisConf.isEmpty()) { w.tAxisDeg = Double.NaN; w.axisWhy = "T vector too small against the noise"; }
            } else w.axisWhy = "T end not measured";
            if (pOn >= 0) {
                for (int k = 0; k < fit.length; k++) { double[] y = x[fit[k]]; a[k] = area(y, pOn, pOff, median(y, Math.max(0, pOn - 5), pOn + 1), median(y, pOff, Math.min(len, pOff + 6))); }
                v = fitAxis(fit, a, fitSigma, pOff - pOn + 1);
                w.pAxisDeg = v[0]; w.pAxisSd = v[1]; w.pAxisConf = conf(v[1]);
                if (w.pAxisConf.isEmpty()) w.pAxisDeg = Double.NaN;
            }
            if (w.qrsAxisConf.isEmpty()) w.qrsAxisDeg = Double.NaN;
            if (!Double.isNaN(w.qrsAxisDeg) && !Double.isNaN(w.tAxisDeg)) {
                double d = Math.abs(wrap(w.qrsAxisDeg - w.tAxisDeg));
                w.angleDeg = d; w.angleSd = Math.sqrt(w.qrsAxisSd * w.qrsAxisSd + w.tAxisSd * w.tAxisSd); w.angleConf = conf(w.angleSd);
                if (w.angleConf.isEmpty()) w.angleDeg = Double.NaN;
            }
        }
        w.ok = true;
        return w;
    }

    /** Two straps: the global numbers rest on the join's assumed timing between the two measured leads; at best "fair". */
    private static void finishApprox(Waves w) {
        if ("good".equals(w.qrsConf)) w.qrsConf = "fair";
        if ("good".equals(w.qtConf)) w.qtConf = "fair";
    }

    // ---------------------------------------------------------------- pieces

    /** Tangent (TEND 0) or trapezium-area (TEND 1) T end after the peak tp, on the smoothed lead xs with the PQ level base, before index len (the next beat's P); NaN when it cannot be placed
     *  or the tangent runs more than MAX_EXTRAP_MS past its point. A later opposite lobe of at least BIPHASIC of the main one within 100 ms (a biphasic T) is taken as the T's last lobe. */
    static double tEnd(double[] xs, int tp, double base, int len) {
        len = Math.min(len, xs.length);
        double sg = Math.signum(xs[tp] - base); if (sg == 0 || tp >= len - 4) return Double.NaN;
        int last = tp, lim = Math.min(len - 4, tp + 50);
        double amp = Math.abs(xs[tp] - base);
        int op = -1; for (int s = tp + 5; s <= lim; s++) if (-sg * (xs[s] - base) >= BIPHASIC * amp && (op < 0 || -sg * (xs[s] - base) > -sg * (xs[op] - base))) op = s;
        if (op > 0) {      // the opposite lobe must be a lobe: the trace comes back towards the level after it
            boolean back = false; for (int s = op; s <= Math.min(len - 4, op + 50); s++) if (-sg * (xs[s] - base) < 0.5 * -sg * (xs[op] - base)) { back = true; break; }
            if (back) { last = op; sg = -sg; }
        }
        int end = Math.min(len - 3, last + 100), ts = last; double best = 0;
        for (int s = last + 1; s < end; s++) { double d1 = (xs[s + 1] - xs[s - 1]) / 2.0; if (-sg * d1 > best) { best = -sg * d1; ts = s; } }
        if (best <= 1e-9) return Double.NaN;
        double te;
        if (TEND == 1) {
            int tr = Math.min(len - 3, ts + 75); double bA = -1; int bi = -1;
            for (int s = ts + 1; s <= tr; s++) { double A = 0.5 * sg * (xs[ts] - xs[s]) * (2.0 * tr - s - ts); if (A > bA) { bA = A; bi = s; } }
            if (bi < 0) return Double.NaN;
            te = bi;
        } else {
            double slope = (xs[ts + 1] - xs[ts - 1]) / 2.0;
            double ext = (base - xs[ts]) / slope;
            if (ext * 1000.0 / FS > MAX_EXTRAP_MS) return Double.NaN;
            te = ts + ext + TANGENT_MS * FS / 1000.0;
        }
        if (!(te > last) || te > len - 3) return Double.NaN;
        return te;
    }

    /** P onset and offset (indices) by the slope walk on the smoothed lead from the P peak; the offset never reaches the QRS onset. {-1, -1} when not found. */
    static int[] pBounds(double[] xs, int pp, int qrsOn) {
        int n = xs.length;
        double[] e = new double[n];
        for (int s = 2; s < n - 2; s++) e[s] = Math.abs(xs[s + 1] - xs[s - 1]) / 2.0;
        double[] es = smooth(e, 2);
        int u = Math.max(3, pp - 35), up = pp; for (int s = u; s <= pp; s++) if (es[s] > es[up]) up = s;
        int dn = pp; for (int s = pp; s <= Math.min(qrsOn - 2, pp + 35); s++) if (es[s] > es[dn]) dn = s;
        double sMax = Math.max(es[up], es[dn]);
        if (!(sMax > 0)) return new int[] { -1, -1 };
        int on = walk(es, up, -1, KP * sMax, QUIET_P, 60);
        int off = walk(es, dn, +1, KP * sMax, QUIET_P, 60);
        if (on < 0) return new int[] { -1, -1 };
        if (off < 0 || off > qrsOn - 2) off = qrsOn - 2;
        return new int[] { on, off };
    }

    /** Weighted least squares frontal vector (X along lead I, Y along +90 degrees) from net areas of the measured limb leads; {axis deg, SD deg}. nW = samples in the area. */
    static double[] fitAxis(int[] fit, double[] a, double[] sig, int nW) {
        double sxx = 0, sxy = 0, syy = 0, bx = 0, by = 0;
        double[] va = new double[fit.length];
        for (int k = 0; k < fit.length; k++) {
            double s = sig != null && k < sig.length && sig[k] > 0 ? sig[k] : 1.0;
            va[k] = s * s * Math.max(1, nW) * 6.0 / ((double) FS * FS) + 1e-30;      // area variance: noise correlated over about 6 samples (40 Hz band)
            double ph = Math.toRadians(ANG[fit[k]]), cx = Math.cos(ph), cy = Math.sin(ph), wt = 1.0 / va[k];
            sxx += wt * cx * cx; sxy += wt * cx * cy; syy += wt * cy * cy; bx += wt * cx * a[k]; by += wt * cy * a[k];
        }
        double det = sxx * syy - sxy * sxy;
        if (!(Math.abs(det) > 0)) return new double[] { Double.NaN, Double.NaN };
        double X = (syy * bx - sxy * by) / det, Y = (sxx * by - sxy * bx) / det;
        double cxx = syy / det, cyy = sxx / det, cxy = -sxy / det;      // covariance of (X, Y)
        double m2 = X * X + Y * Y;
        if (!(m2 > 0)) return new double[] { Double.NaN, Double.NaN };
        double var = (Y * Y * cxx + X * X * cyy - 2 * X * Y * cxy) / (m2 * m2);
        return new double[] { Math.toDegrees(Math.atan2(Y, X)), Math.toDegrees(Math.sqrt(Math.max(0, var))) };
    }

    /** Net area (uV s) of x over [a, b] against a straight line from level b0 at a to level b1 at b. */
    static double area(double[] x, int a, int b, double b0, double b1) {
        if (b <= a) return 0;
        double s = 0; int a2 = Math.max(0, a), b2 = Math.min(x.length - 1, b);
        for (int i = a2; i <= b2; i++) s += x[i] - (b0 + (b1 - b0) * (i - a) / (double) (b - a));
        return s / FS;
    }

    /** The vector magnitude on the join's time base: the frontal vector of the measured limb leads (weighted least squares per sample, each against its PQ level) when fit has two or
     *  more leads and VM_ALL is 0, else the RMS over the allowed leads of (lead - its PQ level). */
    static double[] vmag(double[][] x, Lead[] L, boolean[] allow, double[] sigma, int[] fit, double[] fitSigma, int len) {
        double[] v = new double[len];
        if (VM_ALL == 0 && fit != null && fit.length >= 2) {
            double sxx = 0, sxy = 0, syy = 0; double[] cx = new double[fit.length], cy = new double[fit.length], wt = new double[fit.length];
            for (int k = 0; k < fit.length; k++) { double ph = Math.toRadians(ANG[fit[k]]); cx[k] = Math.cos(ph); cy[k] = Math.sin(ph); double sg = fitSigma != null && k < fitSigma.length && fitSigma[k] > 0 ? fitSigma[k] : 1; wt[k] = 1 / (sg * sg); sxx += wt[k] * cx[k] * cx[k]; sxy += wt[k] * cx[k] * cy[k]; syy += wt[k] * cy[k] * cy[k]; }
            double det = sxx * syy - sxy * sxy;
            if (Math.abs(det) > 0) {
                for (int s = 0; s < len; s++) {
                    double bx = 0, by = 0;
                    for (int k = 0; k < fit.length; k++) { double y = x[fit[k]][s] - L[fit[k]].base; bx += wt[k] * cx[k] * y; by += wt[k] * cy[k] * y; }
                    double X = (syy * bx - sxy * by) / det, Y = (sxx * by - sxy * bx) / det;
                    v[s] = Math.sqrt(X * X + Y * Y);
                }
                return v;
            }
        }
        int n = 0;
        for (int i = 0; i < x.length; i++) if (allow[i]) { n++; for (int s = 0; s < len; s++) { double y = x[i][s] - L[i].base; v[s] += y * y; } }
        for (int s = 0; s < len; s++) v[s] = Math.sqrt(v[s] / Math.max(1, n));
        return v;
    }

    static String conf(double sd) { return Double.isNaN(sd) ? "" : sd <= AX_GOOD ? "good" : sd <= AX_FAIR ? "fair" : sd <= AX_SHOW ? "low" : ""; }

    /** Walks from 'from' in one direction until env has stayed under thr for 'quiet' samples; returns the first quiet sample, or -1 within 'max' samples. */
    static int walk(double[] env, int from, int step, double thr, int quiet, int max) {
        int i = from, q = 0;
        while (i + step > 1 && i + step < env.length - 2 && Math.abs(i - from) < max) {
            i += step;
            q = env[i] < thr ? q + 1 : 0;
            if (q >= quiet) return i - step * (quiet - 1);
        }
        return -1;
    }

    /** |d/dt| (uV per sample) averaged over 2h + 1 samples. */
    static double[] slopeEnv(double[] x, int h) {
        int n = x.length; double[] d = new double[n];
        for (int i = 1; i < n - 1; i++) d[i] = Math.abs(x[i + 1] - x[i - 1]) / 2.0;
        d[0] = d[1]; d[n - 1] = d[n - 2];
        return smooth(d, h);
    }

    /** Centred moving average over 2h + 1 samples (the ends shortened). */
    static double[] smooth(double[] x, int h) {
        int n = x.length; double[] y = new double[n];
        for (int i = 0; i < n; i++) { int a = Math.max(0, i - h), b = Math.min(n - 1, i + h); double s = 0; for (int k = a; k <= b; k++) s += x[k]; y[i] = s / (b - a + 1); }
        return y;
    }

    static double wrap(double d) { while (d > 180) d -= 360; while (d <= -180) d += 360; return d; }
    static double ms(double samples) { return samples * 1000.0 / FS; }
    private static double[] nan(int n) { double[] v = new double[n]; Arrays.fill(v, Double.NaN); return v; }
    static double median(double[] v) { if (v.length == 0) return Double.NaN; double[] s = v.clone(); Arrays.sort(s); int n = s.length; return (n & 1) == 1 ? s[n / 2] : 0.5 * (s[n / 2 - 1] + s[n / 2]); }
    static double median(double[] x, int a, int b) { a = Math.max(0, a); b = Math.min(x.length, b); if (b <= a) return x[Math.max(0, Math.min(x.length - 1, a))]; return median(Arrays.copyOfRange(x, a, b)); }

    // ---------------------------------------------------------------- the card and the log

    private static String deg(double v) { return String.format(Locale.UK, "%d°", Math.round(v)); }
    private static String msT(double v) { return String.format(Locale.UK, "%d ms", Math.round(v)); }

    /** The card lines of the waves (after the join's own lines); empty when the result has none. Every number with its confidence; "±" = the noise of this run combined with the typical
     *  error of the PTB-XL strap-like test (TYP_*). */
    static List<String> lines(LeadPacket[] ps, SixLead.Result r) {
        List<String> out = new ArrayList<String>();
        Waves w = r == null ? null : r.waves;
        if (w == null) return out;
        if (!w.ok) { out.add("Waves across the leads  ·  not measured: " + w.why); return out; }
        // axes and the QRS-T angle
        StringBuilder a = new StringBuilder("Frontal axes from net areas (measured leads " + w.fitLeads + ")");
        a.append("  ·  QRS ").append(axis(w.qrsAxisDeg, w.qrsAxisSd, TYP_QRSAXIS_DEG, w.qrsAxisConf));
        a.append("  ·  T ").append(Double.isNaN(w.tAxisDeg) ? "not shown" + (w.axisWhy.isEmpty() ? "" : " (" + w.axisWhy + ")") : axis(w.tAxisDeg, w.tAxisSd, TYP_TAXIS_DEG, w.tAxisConf));
        a.append("  ·  P ").append(Double.isNaN(w.pAxisDeg) ? "not shown" : axis(w.pAxisDeg, w.pAxisSd, TYP_PAXIS_DEG, w.pAxisConf));
        out.add(a.toString());
        out.add("Usual adult axes on a 12-lead ECG  ·  QRS -30° to +90° (AHA/ACCF/HRS 2009), turning left with age: in healthy people in their 50s the QRS axis is about +55° (men) and +40° (women), T about 0° to +85°, P about 0° to +80° (Rijnbeek 2014).");      // 0.150.0 T: NORMSECG P2-7 (text only): one axis reference line after the axes line
        if (!Double.isNaN(w.angleDeg))
            // was: out.add("QRS-T angle (frontal)  ·  " + axis(w.angleDeg, w.angleSd, TYP_ANGLE_DEG, w.angleConf) + "  ·  usual in adults: under about 45-60°; 100° or more is abnormal on a 12-lead ECG. A research number on straps, not a diagnosis.");      // 0.150.0 X5 (was)
            out.add("QRS-T angle (frontal)  ·  " + axis(w.angleDeg, w.angleSd, TYP_ANGLE_DEG, w.angleConf) + "  ·  " + angleRef(SEX));      // 0.150.0 X5
        else out.add("QRS-T angle (frontal)  ·  not shown" + (w.axisWhy.isEmpty() ? "" : ": " + w.axisWhy));
        // global intervals beside the single-lead values
        StringBuilder g = new StringBuilder("Across the leads  ·  QRS ");
        g.append(Double.isNaN(w.qrsMs) ? "not shown" : msT(w.qrsMs) + pm(TYP_QRS_MS, "ms"));
        if (!Double.isNaN(w.qtMs)) {
            g.append("  ·  QT ").append(msT(w.qtMs)).append(pm(TYP_QT_MS, "ms"));
            if (!Double.isNaN(w.qtcFMs)) g.append("  ·  QTc ").append(msT(w.qtcFMs)).append(String.format(Locale.UK, " (Fridericia, %.0f a minute)", 60.0 / w.rrS));
            g.append("  ·  ").append(w.qtConf);
        } else g.append("  ·  QT not shown").append(w.qtWhy.isEmpty() ? "" : ": " + w.qtWhy);
        g.append(w.approxTiming ? "  ·  two straps: the timing between the two leads is the join's assumption, so these are approximate" : "  ·  three straps: timing from the closure");
        out.add(g.toString());
        StringBuilder s = new StringBuilder("Single leads, same method");
        for (int i = 0; i < w.lead.length; i++) if (w.measured[i]) s.append("  ·  ").append(w.lead[i]).append(": QRS ").append(Double.isNaN(w.leadQrsMs[i]) ? "-" : String.valueOf(Math.round(w.leadQrsMs[i])))
                .append(", QT ").append(Double.isNaN(w.leadQtMs[i]) ? "-" : String.valueOf(Math.round(w.leadQtMs[i]))).append(" ms");
        out.add(s.toString());
        // P and PR
        if (!w.pLead.isEmpty()) out.add(String.format(Locale.UK, "P wave from lead %s (%s, the largest P, %+.0f uV)  ·  P %s  ·  PR %s%s", w.pLead, w.pMeasured ? "measured" : "worked out", w.pAmpUv, msT(w.pDurMs), msT(w.prMs), pm(TYP_PR_MS, "ms")));
        else out.add("P wave and PR  ·  not shown: " + w.pWhy);
        // signal to noise per lead
        StringBuilder n = new StringBuilder("Signal to noise, QRS / T / P (dB)");
        for (int i = 0; i < w.lead.length; i++) n.append("  ·  ").append(w.lead[i]).append(w.measured[i] ? "" : "*").append(' ').append(db(w.qrsSnrDb[i])).append('/').append(db(w.tSnrDb[i])).append('/').append(db(w.pSnrDb[i]));
        StringBuilder uq = new StringBuilder(), ut = new StringBuilder();
        for (int i = 0; i < w.lead.length; i++) { if (w.usedQrs[i]) uq.append(uq.length() == 0 ? "" : ", ").append(w.lead[i]); if (w.usedT[i]) ut.append(ut.length() == 0 ? "" : ", ").append(w.lead[i]); }
        n.append("  ·  QRS onset and end from ").append(uq.length() == 0 ? "none" : uq).append("; T from ").append(ut.length() == 0 ? "none" : ut).append("  ·  * worked out from the measured leads");
        out.add(n.toString());
        return out;
    }

    // 0.150.0 X5 begin
    /** The reference words of the frontal QRS-T angle by the sex set in the app (1 male, 2 female, else both): the 95th centile of the frontal angle in ARIC (Zhang et al., Am J Cardiol 2007;100:844-9,
     *  13,973 adults aged 45-64: men 73, women 67 degrees) and Aro et al. (Europace 2012: 100 degrees or more abnormal). */
    static String angleRef(int sex) {
        // was: String who = sex == 1 ? "men: under 73° in 95 of 100 (sex as set in the app)" : sex == 2 ? "women: under 67° in 95 of 100 (sex as set in the app)" : "under 73° (men) or 67° (women) in 95 of 100";      // 0.150.0 T (was)
        String who = sex == 1 ? "men under 73° in 95 of 100 (sex as set in the app)" : sex == 2 ? "women under 67° in 95 of 100 (sex as set in the app)" : "under 73° (men) or 67° (women) in 95 of 100";      // 0.150.0 T: NORMSECG P2-6 (text only): the ARIC words as its suggested full text
        // was: return "usual in adults aged 45 to 64 (ARIC study), " + who + "; 100° or more is abnormal on a 12-lead ECG. This is the frontal angle; the spatial one from a 12-lead runs wider. A research number on straps, not a diagnosis.";      // 0.150.0 T (was)
        return "usual in a general population aged 45 to 64 (ARIC study): " + who + "; among ECGs read as normal, 95 in 100 are under about 50° in men and women alike (PTB-XL); 100° or more is abnormal on a 12-lead ECG. This is the frontal angle; the spatial one from a 12-lead runs wider. A research number on straps, not a diagnosis.";      // 0.150.0 T: NORMSECG P2-6 (text only): ARIC is a general population; the PTB-XL strictly-normal 95th centile (48 deg men, 48 women, aged 45-64) beside it
    }
    // 0.150.0 X5 end
    /** "36° ±15° (signal good)", "(approximate)" when the noise alone is large. */
    private static String axis(double v, double sd, double typ, String conf) {
        if (Double.isNaN(v)) return "not shown";
        double pm = Math.sqrt((Double.isNaN(sd) ? 0 : sd * sd) + (Double.isNaN(typ) ? 0 : typ * typ));
        return deg(v) + (pm > 0 ? String.format(Locale.UK, " ±%.0f°", pm) : "") + ("low".equals(conf) ? " (approximate: noisy)" : "");
    }

    private static String pm(double typ, String unit) { return Double.isNaN(typ) ? "" : String.format(Locale.UK, " (±%.0f %s)", typ, unit); }

    private static String db(double v) { return Double.isNaN(v) ? "-" : String.valueOf(Math.round(v)); }

    /** Fields added at the end of LEAD_JOIN ("" without waves). */
    static String logTail(SixLead.Result r) {
        Waves w = r == null ? null : r.waves;
        if (w == null) return "";
        StringBuilder snr = new StringBuilder();
        if (w.lead != null) for (int i = 0; i < w.lead.length; i++) snr.append(snr.length() == 0 ? "" : ",").append(w.lead[i]).append(':').append(db(w.qrsSnrDb[i])).append('/').append(db(w.tSnrDb[i])).append('/').append(db(w.pSnrDb[i]));
        return String.format(Locale.US, " waves=%d qrs_axis_w=%.1f t_axis=%.1f p_axis=%.1f qrst_deg=%.1f qrst_sd=%.1f g_qrs_ms=%.0f g_qt_ms=%.0f g_qtcf_ms=%.0f qt_max1_ms=%.0f p_lead=%s p_ms=%.0f pr_ms=%.0f approx=%d snr=%s",
                w.ok ? 1 : 0, w.qrsAxisDeg, w.tAxisDeg, w.pAxisDeg, w.angleDeg, w.angleSd, w.qrsMs, w.qtMs, w.qtcFMs, w.qtMaxSingleMs, w.pLead.isEmpty() ? "-" : w.pLead, w.pDurMs, w.prMs, w.approxTiming ? 1 : 0, snr.length() == 0 ? "-" : snr);
    }
}
