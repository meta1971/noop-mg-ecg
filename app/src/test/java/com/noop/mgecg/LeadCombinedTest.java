package com.noop.mgecg;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** 0.144.0 COMBINED: one combined ECG from several straps (LeadCombined), on SYNTHETIC beats only: three noisy copies of one synthetic ECG with known clock lags (+120 / -80 ms), one recorded upside
 *  down ('-I'), equal noise; alignment, sign, relative scale, the combined noise against 1 / sqrt(N), derived lead II = I + III, hidden with fewer than two straps; hooks (source). */
public final class LeadCombinedTest {
    private LeadCombinedTest() {}

    static final String SRC = "app/src/main/java/com/noop/mgecg/";
    static final int FS = 500, PRE = 200, LEN = 576;
    static final long T0 = 1797000000L;

    static void bump(double[] x, double c, double amp, double sd) { int a = (int) Math.max(0, c - 5 * sd), b = (int) Math.min(x.length - 1, c + 5 * sd); for (int i = a; i <= b; i++) { double z = (i - c) / sd; x[i] += amp * Math.exp(-0.5 * z * z); } }
    /** A lead's continuous trace (uV) with beats at the given sample indices: P, Q, R, S, T as Gaussians (sizes per lead). */
    static double[] ecg(int n, int[] beats, double p, double q, double r, double s, double t) {
        double[] x = new double[n];
        for (int c : beats) { bump(x, c - 80, p, 8); bump(x, c - 12, q, 3); bump(x, c, r, 4); bump(x, c + 12, s, 3.5); bump(x, c + 150, t, 22); }
        return x;
    }
    static int[] beats(long seed, int nBeats, int gapAfter, int gapSamples) {
        Random rn = new Random(seed); int[] b = new int[nBeats]; int c = 600; double dev = 0;
        for (int i = 0; i < nBeats; i++) { b[i] = c; dev = 0.7 * dev + 25 * rn.nextGaussian(); c += 425 + (int) Math.round(dev / 2.0) + (i == gapAfter ? gapSamples : 0); }
        return b;
    }
    /** A strap seeing trace x (true samples) with sign sg, gain g, noise sd, its clock off (s, whole samples), lead name: windows at every beat. extraLagAfter: a clock step (s) from beat index k on. */
    static LeadCombined.Strap strap(String letter, String lead, double[] x, int[] b, int sg, double g, double sd, double off, long seed, int stepFrom, double step) {
        Random rn = new Random(seed); List<float[]> w = new ArrayList<>(); List<Double> at = new ArrayList<>();
        for (int i = 0; i < b.length; i++) {
            int c = b[i]; if (c - PRE < 0 || c - PRE + LEN > x.length) continue;
            float[] v = new float[LEN]; for (int j = 0; j < LEN; j++) v[j] = (float) (sg * g * x[c - PRE + j] + sd * rn.nextGaussian());
            w.add(v); at.add(T0 + c / (double) FS + off + (i >= stepFrom ? step : 0));
        }
        double[] a = new double[at.size()]; for (int i = 0; i < a.length; i++) a[i] = at.get(i);
        return new LeadCombined.Strap(letter, lead, a, w.toArray(new float[0][]), PRE, 0.0);
    }
    static double corr(float[] a, float[] b, int from, int to) {
        double sa = 0, sb = 0, sab = 0, saa = 0, sbb = 0; int n = 0;
        for (int i = from; i < to; i++) { if (Float.isNaN(a[i]) || Float.isNaN(b[i])) continue; sa += a[i]; sb += b[i]; sab += a[i] * b[i]; saa += a[i] * a[i]; sbb += b[i] * b[i]; n++; }
        double ma = sa / n, mb = sb / n; return (sab / n - ma * mb) / Math.sqrt((saa / n - ma * ma) * (sbb / n - mb * mb));
    }

    public static void main(String[] args) throws Exception {
        T.suite("LeadCombinedTest");
        int[] b = beats(1, 240, -1, 0); int n = b[b.length - 1] + 1000;
        double[] I = ecg(n, b, 80, -60, 1100, -250, 260);
        // ---- three copies of lead I: A as recorded, C clock +120 ms, B clock -80 ms and upside down; equal noise 40 uV
        List<LeadCombined.Strap> s3 = new ArrayList<>();
        s3.add(strap("A", "I", I, b, 1, 1.0, 40, 0.000, 11, 1 << 30, 0));
        s3.add(strap("C", "I", I, b, 1, 1.0, 40, 0.120, 12, 1 << 30, 0));
        s3.add(strap("B", "-I", I, b, -1, 1.0, 40, -0.080, 13, 1 << 30, 0));
        LeadCombined.Result r = LeadCombined.of(s3, 0, null, null);
        T.ok("three straps: worked out (" + r.why + ")", r.ok);
        T.eq("reference = the preferred strap A", "A", r.refLetter);
        T.eq("order kept: A, C, B", "A,C,B", String.join(",", r.letters));
        T.near("C's lag +120 ms (error < 4 ms)", 120.0, r.lagMs[1], 4.0);
        T.near("B's lag -80 ms (error < 4 ms)", -80.0, r.lagMs[2], 4.0);
        T.ok("every beat matched (" + r.pairs[1] + ", " + r.pairs[2] + " of " + r.of[1] + ")", r.pairs[1] >= r.of[1] - 1 && r.pairs[2] >= r.of[2] - 1);
        T.eq("B shows lead I after the sign correction", "I", r.leads[2]);
        T.ok("B's R is positive after the correction (" + r.rUv[2] + ")", r.rUv[2] > 900);
        T.ok("B's trace lies on A's (corr " + corr(r.trace[0], r.trace[2], 0, r.n) + ")", corr(r.trace[0], r.trace[2], 0, r.n) > 0.9);
        T.ok("combined averaged beat upright and on A's (corr " + corr(r.combAvg, r.avg[0], 0, LEN) + ")", corr(r.combAvg, r.avg[0], 0, LEN) > 0.99 && r.combAvg[PRE] > 900);
        T.eq("combined from 3", 3, r.combFrom);
        double single = r.bestNoiseUv, comb = r.combNoiseUv, ideal = single / Math.sqrt(3);
        T.ok("single-strap noise near 40 uV (" + single + ")", single > 34 && single < 46);
        T.ok("combined noise within 20 % of 1/sqrt(3) of the single (" + comb + " vs " + ideal + ")", Math.abs(comb - ideal) <= 0.2 * ideal);
        T.ok("combined noise below every single strap", comb < r.noiseUv[0] && comb < r.noiseUv[1] && comb < r.noiseUv[2]);
        T.ok("averaged beats from most beats (" + r.avgBeats + " of " + b.length + ")", r.avgBeats >= b.length - 6);
        T.eq("no lead II without a lead-III strap", null, r.lead2);
        T.eq("no H10 given: none carried", null, r.h10T);

        // ---- two straps: the mean, 1/sqrt(2)
        List<LeadCombined.Strap> s2 = new ArrayList<>(); s2.add(s3.get(0)); s2.add(s3.get(1));
        LeadCombined.Result r2 = LeadCombined.of(s2, -1, null, null);
        T.ok("two straps: the mean, noise within 10 % of 1/sqrt(2) (" + r2.combNoiseUv + " vs " + r2.bestNoiseUv / Math.sqrt(2) + ")", r2.ok && Math.abs(r2.combNoiseUv - r2.bestNoiseUv / Math.sqrt(2)) <= 0.1 * r2.bestNoiseUv / Math.sqrt(2));
        T.eq("two straps: reference A by letter", "A", r2.refLetter);

        // ---- relative scale: C recorded at half the size, still scaled to A's R
        List<LeadCombined.Strap> sh = new ArrayList<>(); sh.add(strap("A", "I", I, b, 1, 1.0, 5, 0, 21, 1 << 30, 0)); sh.add(strap("C", "I", I, b, 1, 0.5, 5, 0.05, 22, 1 << 30, 0));
        LeadCombined.Result rs = LeadCombined.of(sh, 0, null, null);
        T.near("relative scale: C's averaged R = A's (half-size recording)", rs.avg[0][PRE], rs.avg[1][PRE], 0.03 * rs.avg[0][PRE]);
        T.near("C's own R as recorded ~ half", 0.5 * rs.rUv[0], rs.rUv[1], 0.05 * rs.rUv[0]);

        // ---- derived lead II = I + III (as recorded)
        double[] II = ecg(n, b, 120, -40, 1500, -150, 380), III = new double[n]; for (int i = 0; i < n; i++) III[i] = II[i] - I[i];
        List<LeadCombined.Strap> se = new ArrayList<>(); se.add(strap("A", "I", I, b, 1, 1.0, 4, 0, 31, 1 << 30, 0)); se.add(strap("C", "-III", III, b, -1, 1.0, 4, 0.1, 32, 1 << 30, 0));
        LeadCombined.Result re = LeadCombined.of(se, 0, null, null);
        T.ok("lead I + lead III straps: lead II derived (" + re.lead2Of + ")", re.ok && re.lead2 != null && "A + C".equals(re.lead2Of));
        float[] trueII = new float[LEN]; for (int j = 0; j < LEN; j++) trueII[j] = (float) (II[b[100] - PRE + j] - II[b[100] - PRE]);
        double err = 0; for (int j = 50; j < 400; j++) err = Math.max(err, Math.abs((re.lead2Avg[j] - re.lead2Avg[50]) - (trueII[j] - trueII[50])));
        T.ok("derived lead II = the true lead II (largest error " + err + " uV of R 1500)", err < 0.02 * 1500);
        T.ok("a lead-III strap upside down ('-III') is turned over first", "III".equals(re.leads[1]));

        // ---- per stretch: a 6-s gap and a 10-ms clock step after it
        int[] bg = beats(2, 160, 80, 3000); int ng = bg[bg.length - 1] + 1000; double[] Ig = ecg(ng, bg, 80, -60, 1100, -250, 260);
        List<LeadCombined.Strap> sg = new ArrayList<>(); sg.add(strap("A", "I", Ig, bg, 1, 1.0, 10, 0, 41, 1 << 30, 0)); sg.add(strap("C", "I", Ig, bg, 1, 1.0, 10, 0.1, 42, 81, 0.010));
        LeadCombined.Lag lg = LeadCombined.lag(sortedRel(sg.get(0)), sortedRel(sg.get(1)), 0);
        T.eq("a 6-s gap splits the reference into two stretches", 2, lg.segLag.length);
        T.ok("each stretch its own lag (" + lg.segLag[0] * 1000 + " / " + lg.segLag[1] * 1000 + " ms)", Math.abs(lg.segLag[0] - 0.100) < 0.002 && Math.abs(lg.segLag[1] - 0.110) < 0.002);
        LeadCombined.Result rg = LeadCombined.of(sg, 0, null, null);
        T.ok("after the step the traces still lie on each other (corr " + corr(rg.trace[0], rg.trace[1], rg.n / 2, rg.n) + ")", rg.ok && corr(rg.trace[0], rg.trace[1], rg.n / 2, rg.n) > 0.95);

        // ---- 0.144.0 REVIEWFIX (review 144 finding 3): a very regular rhythm (R-R spread ~5 ms) with the straps' beat lists starting / ending on different beats: the one-beat alias must not win
        int wrong = 0, cases = 0; double worst = 0;
        for (int cs = 0; cs < 120; cs++) {
            Random rn = new Random(1000 + cs); int nb = 150; double[] tt = new double[nb]; double t = 0;
            for (int i = 0; i < nb; i++) { tt[i] = t; t += 0.80 + 0.005 * rn.nextGaussian(); }
            double lagTrue = -0.23 + 0.46 * rn.nextDouble(); int a0 = 3 + rn.nextInt(8), a1 = 3 + rn.nextInt(8), b0 = rn.nextInt(11), b1 = rn.nextInt(11);
            double[] ref = java.util.Arrays.copyOfRange(tt, b0, nb - b1), x = new double[nb - a0 - a1];
            for (int i = 0; i < x.length; i++) x[i] = tt[a0 + i] + lagTrue + 0.004 * rn.nextGaussian();
            LeadCombined.Lag lgr = LeadCombined.lag(ref, x, 0.0); cases++;
            double e2 = lgr.ok ? Math.abs(lgr.lagS - lagTrue) : 1.0; worst = Math.max(worst, e2); if (e2 > 0.004) wrong++;
        }
        T.eq("regular rhythm (sd 5 ms), staggered ends, true lag within +-0.23 s: every lag right to 4 ms (" + cases + " cases, worst " + String.format(java.util.Locale.UK, "%.1f", worst * 1000) + " ms)", 0, wrong);
        int[] br = new int[200]; { Random rn = new Random(77); int c = 600; for (int i = 0; i < br.length; i++) { br[i] = c; c += 400 + (int) Math.round(1.25 * rn.nextGaussian()); } }      // R-R 800 ms +- 2.5 ms
        int nr = br[br.length - 1] + 1000; double[] Ir = ecg(nr, br, 80, -60, 1100, -250, 260);
        int[] brA = java.util.Arrays.copyOfRange(br, 0, 190), brC = java.util.Arrays.copyOfRange(br, 7, 200);
        List<LeadCombined.Strap> sr = new ArrayList<>(); sr.add(strap("A", "I", Ir, brA, 1, 1.0, 20, 0, 61, 1 << 30, 0)); sr.add(strap("C", "I", Ir, brC, 1, 1.0, 20, 0.200, 62, 1 << 30, 0));
        LeadCombined.Result rr2 = LeadCombined.of(sr, 0, null, null);
        T.ok("regular rhythm through of(): C's +200 ms found although its beats start 7 beats later (" + (rr2.ok ? rr2.lagMs[1] : Double.NaN) + ")", rr2.ok && Math.abs(rr2.lagMs[1] - 200.0) < 4.0);
        T.ok("blend line only when the leads differ (0.144.0 REVIEWFIX, review 144 finding 4)", LeadCombined.lines(re, "").contains("Combined trace blends different leads: a picture of the beat, not one standard lead.") && !LeadCombined.lines(r, "").contains("Combined trace blends different leads: a picture of the beat, not one standard lead."));

        // ---- the H10 carried on the grid clock (stacked graph only)
        double[] ht = new double[2000]; float[] hv = new float[2000]; for (int i = 0; i < ht.length; i++) { ht[i] = T0 + 1.0 + i / 130.0; hv[i] = (float) Math.sin(i / 10.0); }
        LeadCombined.Result rh = LeadCombined.of(s2, 0, ht, hv);
        T.ok("H10 rows carried inside the grid, relative to its start", rh.h10T != null && rh.h10T.length > 1000 && rh.h10T[0] >= 0 && rh.h10T[rh.h10T.length - 1] <= (rh.n - 1) / 500.0 + 1e-9);
        T.ok("the H10 is not in the combined trace (same combined with and without it)", rh.combNoiseUv == r2.combNoiseUv);

        // ---- hidden / not worked out
        List<LeadCombined.Strap> one = new ArrayList<>(); one.add(s3.get(0));
        T.ok("one strap: not worked out (section hidden)", !LeadCombined.of(one, 0, null, null).ok && !LeadCombined.section(one));
        T.ok("no strap: not worked out", !LeadCombined.of(new ArrayList<LeadCombined.Strap>(), -1, null, null).ok && !LeadCombined.section(new ArrayList<LeadCombined.Strap>()) && !LeadCombined.section(null));
        T.ok("two straps: section shown", LeadCombined.section(s2));
        List<LeadCombined.Strap> few = new ArrayList<>(); few.add(s3.get(0)); few.add(new LeadCombined.Strap("C", "I", new double[] { T0, T0 + 1 }, new float[2][LEN], PRE, 0));
        T.ok("a second strap with 2 beats: hidden", !LeadCombined.section(few));
        int[] other = beats(9, 240, -1, 0); double[] Io = ecg(other[other.length - 1] + 1000, other, 80, -60, 1100, -250, 260);
        List<LeadCombined.Strap> mis = new ArrayList<>(); mis.add(s3.get(0)); mis.add(s3.get(1)); mis.add(strap("B", "I", Io, other, 1, 1, 20, 0.3, 51, 1 << 30, 0));
        LeadCombined.Result rm = LeadCombined.of(mis, 0, null, null);
        T.ok("a strap of other minutes is left out, the rest combined (" + String.join(",", rm.letters) + "; " + String.join(";", rm.dropped) + ")", rm.ok && rm.letters.length == 2 && rm.dropped.length == 1 && rm.dropped[0].startsWith("B: only "));
        boolean threw = false; try { LeadCombined.of(null, 3, null, null); List<LeadCombined.Strap> bad = new ArrayList<>(); bad.add(null); bad.add(new LeadCombined.Strap(null, null, null, null, -1, Double.NaN)); LeadCombined.of(bad, 0, new double[3], new float[2]); } catch (Throwable t) { threw = true; }
        T.ok("odd input: no throw", !threw);

        // ---- words and log
        List<String> ln = LeadCombined.lines(r, " (scale x)");
        T.ok("line 1: 'Combined from 3 straps ... noise X uV vs best single Y uV' (" + ln.get(0) + ")", ln.get(0).startsWith("Combined from 3 straps (A lead I, C lead I, B lead I); noise ") && ln.get(0).contains(" uV vs best single ") && ln.get(0).endsWith("(scale x)."));
        T.ok("line 2: lags and relative scale (" + ln.get(1) + ")", ln.get(1).startsWith("Lined up on the R waves against strap A: strap C +120 ms") && ln.get(1).contains("strap B -80 ms") && ln.get(1).contains("Relative scale: every strap scaled to strap A's median R ("));
        T.ok("lead II line", LeadCombined.lines(re, "").contains("Lead II (derived) = lead I + lead III (straps A + C), as recorded, not rescaled (Einthoven)."));
        T.ok("not worked out: one line", LeadCombined.lines(LeadCombined.of(one, 0, null, null), "").size() == 1);
        String lgLine = LeadCombined.log("k1", r);
        T.ok("LEAD_COMBINED log line (" + lgLine + ")", lgLine.startsWith("LEAD_COMBINED key=k1 ok=1 n=3 ref=A letters=A,C,B leads=I,I,I lags_ms=+0.0,+120.0,-80.0 pairs=") && lgLine.contains(" lead2=0 h10=0 "));

        // ---- hooks and FREEZE (source)
        String sh2 = T.text(SRC + "LeadSheet.java"), lc = T.text(SRC + "LeadCombined.java"), lv = T.text(SRC + "LeadCombinedView.java");
        T.ok("LeadSheet: worked out on the worker thread in load(), copy A only", sh2.contains("if (!CopyB.B && l.ps != null && l.ps.length >= 2) { try { combinedInto(l, key); } catch (Throwable ignored) { } }      // 0.144.0 COMBINED"));
        T.ok("LeadSheet: drawn after the H10 section, copy A only", sh2.contains("if (l.comb != null && !CopyB.B) { try { drawCombined(a, col, l); } catch (Throwable ignored) { } }      // 0.144.0 COMBINED") && sh2.indexOf("drawCombined(a, col, l);") > sh2.indexOf("drawH10(a, col, l);"));
        T.ok("LeadSheet: LEAD_COMBINED logged once per result", sh2.contains("if (got.combLog != null) synchronized (combLogged) { if (!got.combLog.equals(combLogged[0])) { combLogged[0] = got.combLog; LeadLink.log(app, got.combLog); } }"));
        T.ok("LeadSheet: the section caption", sh2.contains("\"COMBINED ECG\""));
        String code = (lc + lv).replaceAll("(?m)^\\s*//.*$", "");
        for (String bad : new String[] { "Gatt", "writeCharacteristic", "execSQL", "insert", "SharedPreferences", "putString", "ReadingNotes", "java.io", "sendCommand", "Protocol.", "LeadStore.put" })
            T.ok("LeadCombined / LeadCombinedView hold no '" + bad + "' (display only, nothing stored or sent)", !code.contains(bad));
        T.ok("LeadCombined is pure (no android.)", !lc.replaceAll("(?m)^\\s*//.*$", "").contains("android."));
        int od = lv.indexOf("protected void onDraw("), oe = lv.indexOf("// ---- end of drawing");
        T.ok("LeadCombinedView: no 'new ' inside the drawing code (no allocation in onDraw)", od > 0 && oe > od && !lv.substring(od, oe).contains("new "));
        System.exit(T.done());
    }

    static double[] sortedRel(LeadCombined.Strap s) { double[] a = s.at.clone(); java.util.Arrays.sort(a); for (int i = 0; i < a.length; i++) a[i] -= T0; return a; }
}
