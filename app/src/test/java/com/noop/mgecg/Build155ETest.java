package com.noop.mgecg;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** 0.155.0 E: SEGFIX (estimate for wrist and ankle together, TP level, U wave words, QT gate) and WEIGHTBEAT (weighted average beat). Here the arithmetic is pinned with invented beats;
 *  the rules were checked on real readings outside the repository. */
public final class Build155ETest {
    static final String SRC = "app/src/main/java/com/noop/mgecg/";
    static final int L = 575, R = 200;
    /** A plain beat shape to push through the arithmetic: P at -120, R at 0, T at +290 ms, U at +500 ms. */
    static double[] beat(double u) {
        double[] b = new double[L]; for (int i = 0; i < L; i++) { double t = (i - R) * 2.0; b[i] = g(t, -120, 18, 60) + g(t, -28, 8, -70) + g(t, 0, 9, 1000) + g(t, 26, 8, -80) + g(t, 290, 38, 220) + g(t, 500, 30, u); } return b;
    }
    static double g(double t, double c, double s, double a) { double z = (t - c) / s; return a * Math.exp(-0.5 * z * z); }
    static double rms(double[] a, double[] b, int from, int to) { double s = 0; for (int i = from; i < to; i++) s += (a[i] - b[i]) * (a[i] - b[i]); return Math.sqrt(s / (to - from)); }
    static List<double[]> noisy(int n, double u, double lo, double hi, long seed) {
        Random q = new Random(seed); List<double[]> o = new ArrayList<>(); double[] c = beat(u);
        for (int k = 0; k < n; k++) { double sd = k % 3 == 0 ? hi : lo, off = 40 * q.nextGaussian(); double[] b = new double[L]; for (int i = 0; i < L; i++) b[i] = c[i] + off + sd * q.nextGaussian(); o.add(b); }
        return o;
    }

    public static void main(String[] a) throws Exception {
        T.suite("Build155ETest");
        // ---- WEIGHTBEAT
        List<double[]> same = new ArrayList<>(); for (int i = 0; i < 12; i++) same.add(beat(0));
        T.ok("beats exactly alike: the weighted mean is that beat", rms(WeightBeat.of(same, R, 1000), beat(0), 0, L) < 1e-9);
        List<double[]> n = noisy(90, 0, 15, 90, 5L); double[] plain = EcgSegments.meanOf(n, null), w = WeightBeat.of(n, R, 1000); double[] c = beat(0);
        double op = 0, ow = 0; for (int i = 0; i < L; i++) { op += (plain[i] - c[i]) / L; ow += (w[i] - c[i]) / L; } double ep = 0, ew = 0; for (int i = 0; i < L; i++) { ep += Math.pow(plain[i] - c[i] - op, 2) / L; ew += Math.pow(w[i] - c[i] - ow, 2) / L; }
        T.ok("a third of the beats noisy: under half the noise power is left (" + ew / ep + ")", ew < 0.5 * ep);
        T.ok("R, T and P heights are not pulled down", Math.abs(w[R] - ow - 1000) < 12 && Math.abs(w[R + 145] - ow - 220) < 12 && Math.abs(w[R - 60] - ow - 60) < 12);
        WeightBeat wb = new WeightBeat(n, R, 1000); WeightBeat.Work wk = wb.work(90); int[] all = new int[90]; for (int i = 0; i < 90; i++) all[i] = i;
        T.ok("a resample of every beat once is the mean itself", rms(wb.mean(all, wk), wb.mean(), 0, L) < 0.5); T.ok("resamples share one array", wb.mean(all, wk) == wk.out);
        T.ok("the input beats are left alone", rms(n.get(0), noisy(90, 0, 15, 90, 5L).get(0), 0, L) == 0); T.ok("fewer effective beats than beats, more than the quiet ones alone would lose", wb.effective() < 90 && wb.effective() > 45);
        List<double[]> next = noisy(60, 0, 10, 10, 6L); for (int k = 0; k < 60; k++) for (int i = 0; i < L; i++) next.get(k)[i] += g((i - R) * 2.0, 760 + 8 * (k % 9), 12, 1000);
        double[] we = new WeightBeat(next, R, 760).weights(); double mn = 1e9, mx = 0; for (double v : we) { mn = Math.min(mn, v); mx = Math.max(mx, v); } T.ok("a next beat that comes at another time is not noise", mx < 2 * mn);
        EcgSegments.Result s = EcgSegments.measure(n, 1.0, 3.0, R), live = EcgSegments.measure(n, 1.0, 3.0, R, false); EcgSegments.Fid fp = EcgSegments.fid(plain, s.rIdx, 1000);
        T.ok("QRS and PR come from the plain mean, to the bit", s.qrsMs == fp.qrsMs && s.qrsOnMs == fp.qrsOn && (!s.pPresent || s.prMs == fp.pr)); T.ok("the live figures keep the plain mean", !live.weighted && s.weighted && Arrays.equals(live.avg, plain));
        T.eq("same beats, same answer", s.st60SdUv, EcgSegments.measure(n, 1.0, 3.0, R).st60SdUv);
        // ---- SEGFIX 1
        T.ok("PR 112 -> 140, QT 410 -> 415", LeadEstimate.pr(112) == 140 && LeadEstimate.qt(410) == 415);
        T.ok("QRS: end in the dip + 18; notch may be in + 10; never a step down", LeadEstimate.qrs(84) == 102 && LeadEstimate.qrs(104) == 114 && LeadEstimate.qrs(97) == 108 && LeadEstimate.qrs(98) == 108 && LeadEstimate.qrs(130) == 140);
        boolean up = true; for (double v = 40; v < 200; v++) if (LeadEstimate.qrs(v + 1) < LeadEstimate.qrs(v)) up = false; T.ok("the QRS rule only rises", up);
        T.ok("lead I by its class: left wrist and its mirror", LeadEstimate.leadI("I@wrist L") && LeadEstimate.leadI("-I@wrist R") && !LeadEstimate.leadI("III@ankle L") && !LeadEstimate.leadI("II@ankle L") && !LeadEstimate.leadI("?@ankle L") && !LeadEstimate.leadI(null));
        T.ok("and by the page's words", LeadEstimate.leadIFrom(null, false) && LeadEstimate.leadIFrom("Wrist", false) && LeadEstimate.leadIFrom("minus I: right wrist; x", false) && !LeadEstimate.leadIFrom("III: left ankle; x", false) && !LeadEstimate.leadIFrom("Ankle L", false));
        MetricMeaning pr = MetricMeaning.get(MetricMeaning.PR), qrs = MetricMeaning.get(MetricMeaning.QRS); ReadingSummary.Line l = ReadingSummary.judge(pr, 112, null);
        T.ok("PR 112 on the wrist is compared as 140, called an estimate, shown as 112", l.adult == ReadingSummary.AD_IN && l.value == 112 && l.clause.contains("compared as 140 ms, an estimate for wrist and ankle together"));
        ReadingSummary.Line l3 = ReadingSummary.judge(pr, 112, null, false); T.ok("the same 112 on another lead is compared as measured", l3.adult == ReadingSummary.AD_EDGE_LO && !l3.clause.contains("estimate"));
        T.ok("QRS: the line at 120 starts at 111 measured, as in 0.153; 104 is not called wide", ReadingSummary.judge(qrs, 104, null).adult == ReadingSummary.AD_IN && ReadingSummary.judge(qrs, 110, null).adult == ReadingSummary.AD_IN && ReadingSummary.judge(qrs, 111, null).adult == ReadingSummary.AD_EDGE_HI && ReadingSummary.judge(qrs, 126, null).adult == ReadingSummary.AD_OUT_HI);
        String rep = T.text(SRC + "EcgReport.java"), mb = T.text(SRC + "MeaningBridge.java");
        T.ok("the stored tags take the measured values", mb.contains("tag(\"ecg-pr\", x == null ? Double.NaN : x.prMs) + tag(\"ecg-qrs\", x == null ? Double.NaN : x.qrsMs)") && !mb.contains("LeadEstimate") && !T.text(SRC + "TrendSeries.java").contains("LeadEstimate") && !T.text(SRC + "Baseline.java").contains("LeadEstimate"));
        EcgSeg.Pt p = new EcgSeg.Pt(); EcgSeg.fromText(p, "PR interval 112 ms (\u00b14); with wrist and ankle together, about 140 ms (an estimate) x QRS duration 84 ms (\u00b12); with wrist and ankle together, about 102 ms (an estimate)"); T.ok("the trend reader still takes the measured value out of the report", p.v[EcgSeg.PR] == 112 && p.v[EcgSeg.QRS] == 84);
        // ---- SEGFIX 2
        List<double[]> ub = new ArrayList<>(); for (int i = 0; i < 12; i++) ub.add(beat(25)); EcgSegments.Result t = EcgSegments.measure(ub, 1.0, 0.5, R);
        T.ok("a 25 uV U wave does not reach the TP level: " + t.tpLevelUv, Math.abs(t.tpLevelUv) < 3 && Math.abs(t.st60TpUv - (t.st60Uv - t.tpLevelUv)) < 1e-9); T.ok("TP is read just before P", t.tpEndMs <= t.pOnMs - 29 && t.tpEndMs - t.tpStartMs == 40);
        T.ok("a fast heart has no TP: not measurable", Double.isNaN(EcgSegments.measure(ub, 0.52, 0.5, R).tpLevelUv));
        // ---- SEGFIX 3
        T.eq("seen stays seen", EcgSegments.U_SEEN, t.uState); EcgSegments.Result no = EcgSegments.measure(noisy(60, 0, 2, 2, 7L), 1.0, 0.3, R); T.ok("quiet and no U: said so", no.uState == EcgSegments.U_ABSENT && EcgSegments.uWords(no).startsWith("not seen, though"));
        EcgSegments.Result few = EcgSegments.measure(noisy(20, 7, 60, 60, 8L), 1.0, 13, R), more = EcgSegments.measure(noisy(80, 7, 60, 60, 8L), 1.0, 7, R);
        T.ok("too noisy: how many more beats (" + few.uMore + ", " + more.uMore + ")", few.uState == EcgSegments.U_NOISY && EcgSegments.uWords(few).startsWith("too noisy to see: needs about ") && few.uMore > 0 && (more.uState != EcgSegments.U_NOISY || more.uMore < few.uMore + 20));
        T.eq("fast heart: cannot be judged", EcgSegments.U_FAST, EcgSegments.measure(noisy(20, 0, 5, 5, 9L), 0.66, 1, R).uState);
        // ---- SEGFIX 4
        String an = T.text(SRC + "EcgR16Analyzer.java"); int at = an.indexOf("static void openQt155"); String gate = an.substring(at, an.indexOf("s.qtWideShown = true", at));
        for (String k : new String[] { "r.early != 0", "r.shapeBlocked", "r.inconclusive", "r.hrGuard != null", "r.inverted", "QT155_USABLE * r.recordsIn", "r.lateArt >", "\"Regular\".equals" }) T.ok("the wider QT range never opens past: " + k, gate.contains(k));
        T.ok("after the heart-rate checks", an.indexOf("HrGuards.apply(res, all)") < an.indexOf("try { openQt155(res); }")); T.eq("15 ms", 15.0, EcgIntervals.QT_WIDE_MS);
        System.exit(T.done());
    }
}
