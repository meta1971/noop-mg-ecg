package com.noop.mgecg;

// FILE VERSION 0.144.0 (17 Dec 2026): (RULE16) unrf calls UpdateCheckTest.un144 first and v2sources reads DayLog through it, so every SHA pin stands; DayLog.NIGHT_RULE 16 renewed on purpose.
// FILE VERSION 0.150.0 (22 Dec 2026): (T) the Trends breathing-card check follows NORMSBODY N4's range sentence (renewed on purpose, was-line kept).
// FILE VERSION 0.141.0 (16 Dec 2026): (0.141.0 REVIEWFIX) review 141. unrf() is REVIEWFIX's strip-back (TAG3: its lines out, its was-lines restored); rfsources() checks that it gives
// SleepNight / Explain / HealthActivity / RecoveryV2 / LiveHr back as git ee6a34c byte for byte (DayBreath and LiveBreathRolling, never released, are edited directly: FILE VERSION
// lines only), N3's night check words and every code use of SleepNight.BR_NIGHT_CHECK (4: its definition, DayBreath.HOW, Explain twice). v2sources() and sources() now take the
// REVIEWFIX lines out first (unrf, then unv2, then unpolish), so every older hash stands. Pins renewed on purpose: v2sources' night check text (N3: 'the method was checked on
// public recordings (chest ECG beats) against a breathing sensor: 96 % ...; on your H10 nights it matched the chest strap's beats in 98 %'), Trends' breathing card ('For the value
// from beats, ...') and Recovery's WATCH ('For night breathing from beats, ... Night breathing from wrist movement: ...'). No night value, rule or count changed.
// FILE VERSION 0.141.0 (16 Dec 2026): (0.141.0 BREATHV2) night rule 15: the counted optical estimate is BreathEst.opticalWindowF2 (clear > 8, band 10 .. 0.45 x the window's heart rate,
// SleepNight.brHr), the wrist counts where it is not clear (unchanged), the night value = BreathEst.nightMedianOfHourly; brAll keeps the 0.140.0 app-band estimate as src BR_SRC_APP.
// The checks follow: ref141 writes rule 15 a second way (its own heart rate, clear test and hourly median); the 0.140.0-equality checks stay where they still apply (the BR_SRC_APP
// entries = breathing() bit for bit, every window); new: (e) slow breathing the app band cannot see, (f) brHr, (g) the hour key (wall-clock hours, not hours from bed), v2sources
// (every BREATHV2 line tagged: unv2 strips SleepNight / DayLog / Explain back to the pre-BREATHV2 merge, git 4e9b826, byte for byte; sources() and SleepNightSplitTest /
// SleepPolishTest call unv2 first). Pins renewed on purpose: DayLog.NIGHT_RULE 14 -> 15 (sources()); the report texts of (a) / (b) / (c) / e2e (rule 15 words); brAll sizes (three
// estimates a window); (b) / (c) compare with ref141 in place of 0.140.0's night value. Nothing else changed.
// FILE VERSION 0.141.0 (15 Dec 2026): (SLEEPPOLISH) sources() reads SleepNight.java with the 0.141.0 SLEEPPOLISH lines taken out first (SleepPolishTest.unpolish; that suite checks them), so every BREATHFUSE check and the 0.140.0 strip-back stand unchanged. No pin changed.
// FILE VERSION 0.141.0 (15 Dec 2026): NEW. Night breathing fusion (SleepNight 0.141.0 BREATHFUSE, DayLog.NIGHT_RULE 14): the optical clear windows exactly as 0.140.0 plus BreathEst
// FILE VERSION 0.149.0 (21 Dec 2026): (R) renewed on purpose: night rule 17 (DayLog.NIGHT_RULE 16 -> 17: STAGER2 on strap-only nights + the sleep-onset frame); REST_RULE 6 unchanged.      // (after the earlier headers)
// wrist-gravity clear windows of ASLEEP seconds on the same 5-min grid where the optical window is not clear.
// FILE VERSION 0.150.0 (22 Dec 2026): (M1) renewed on purpose: night rule 18 / rest rule 8 (DayLog.NIGHT_RULE, RhythmData.REST_RULE: M1 the sleep-start credit shown as light, N the placement in the stager cache key); the old lines kept as was-lines.

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.TimeZone;

/** SleepNight.vitals() / breathAll / nightWindows / nightBreathing / describe() / series() with wrist-gravity breathing (0.141.0 BREATHFUSE). The rule pieces on hand-made lists;
 *  Night.brAll holds both estimates of every window (optical = breathing()'s bit for bit, wrist = BreathEst.gravityWindow on asleep seconds), clear or not. (a) optical clear in the first half only, a 10 a minute gravity sine in
 *  the second: the night value uses both, counts right; (b) optical clear everywhere (and a clear wrist signal at another rate): bit-identical to 0.140.0's breathing (a verbatim
 *  copy of 0.140.0's vitals() lines below); (c) no gravity (NaN, or a store without gravity): bit-identical to 0.140.0; (d) awake, stager-wake and unlogged seconds' gravity never
 *  used; 24 fixed-seed random nights against the rule written a second way; analyse() end to end on R18 records (store() reads f32 @45 / 49 / 53); the sources (every change tagged;
 *  stripping the tags gives the 0.140.0 SleepNight.java and DayLog.java byte for byte). Pure, synthetic. */
public final class NightBreathFuseTest {
    private NightBreathFuseTest() {}

    static final String SRC = "app/src/main/java/com/noop/mgecg/";
    static final String TAG = "0.141.0 BREATHFUSE";
    /** SHA-256 of the 0.140.0 files (main 2523a39). */
    static final String SLEEPNIGHT_0140 = "b29e3c4db993d1e4d0aa3eb2fa361e1324d797995e0f923f17b2fd4e9c73a951";
    static final String DAYLOG_0140 = "ae78bffb60035fd56e43bfa7eefcebc80b281add80e6de6ac1f863023295a494";
    static final long BED = 1797030000L;      // a December 2026 night (on a UTC hour: BED % 3600 == 0); nothing here reads a clock or a zone
    /** 0.141.0 BREATHV2: the tag, and SHA-256 of the files before it (the 0.141.0 merge, git 4e9b826; BreathEst.java = est2's copy, which the lead added uncommitted). */
    static final String TAG2 = "0.141.0 BREATHV2";
    static final String SLEEPNIGHT_PREV2 = "9a3bb4a95aa31757b2fab36a62bec5e792d74b89449b6d9ce63c456a756f5838";
    static final String DAYLOG_PREV2 = "915464655d092ce45efa8af70c4e3ce15d18fdeaf9c3e9023f7986f6a449b7c3";
    static final String EXPLAIN_PREV2 = "8b890ab725af4c99db36471324ba9e7c9b69684c8fcda4765d8c81ca36a88043";
    static final String BREATHEST_EST2 = "10e71a1dd4ba867ed8fed17143b2d96cbbbe7f40df3a988c343e243e813c99f2";
    /** 0.141.0 REVIEWFIX (review 141): the tag, and SHA-256 of the files it changes with was-lines, as before it (git ee6a34c = 0.141.0 BREATHV2). DayBreath.java and
     *  LiveBreathRolling.java (never released) are edited directly: only their FILE VERSION lines carry the tag. BreathEst.java is not touched (BREATHEST_EST2 stands). */
    static final String TAG3 = "0.141.0 REVIEWFIX";
    static final String[][] PRE_RF = {
        { "SleepNight.java", "1f2a52c50bfbdb269c57afb97cceb77aa1b3f92d08917df5bef5be2afe63ac0b" },
        { "Explain.java", "43a713acbaca74585aa2035a66981bf1e36e6d1cba0194a08925ce4562a7b0f0" },
        { "HealthActivity.java", "0b31d21dcd5f440f301db4320ecc734fb8145a7677e4a3745d09064ceb7fc3e9" },
        { "RecoveryV2.java", "7e84325ddee7a8faffeeb3531229adf645747759ff05de1fb7dc431503d90bbb" },
        { "LiveHr.java", "83ee9f138e113fd506aec2e8c82ede303256ad034835c778c7b76aa00700dc26" },
    };

    public static void main(String[] args) throws Exception {
        T.suite("NightBreathFuseTest");
        rule();
        halfAndHalf();
        opticalEverywhere();
        noGravity();
        awakeNeverUsed();
        slowBreathing();
        heartRateCap();
        hourKey();
        randomNights();
        endToEnd();
        timing();
        sources();
        v2sources();
        rfsources();      // 0.141.0 REVIEWFIX
        System.exit(T.done());
    }

    // ------------------------------------------------------------------ synthetic stores
    static SleepNight.Vit vit(int span) {
        SleepNight.Vit v = new SleepNight.Vit();
        v.hr = new byte[span]; Arrays.fill(v.hr, (byte) 55);
        v.skin = new short[span]; Arrays.fill(v.skin, SleepNight.SKIN_NONE);
        v.gx = new float[span]; v.gy = new float[span]; v.gz = new float[span];
        Arrays.fill(v.gx, Float.NaN); Arrays.fill(v.gy, Float.NaN); Arrays.fill(v.gz, Float.NaN);
        return v;
    }

    /** Gate-ok beat intervals: RSA at brPerMin (1000 ms +- 60) plus Gaussian jitter noiseMs; kept only in seconds where opt[o] (o = the second the beat ends in, at most 4 a second,
     *  rrO = 4 o + slot, as store() writes them). */
    static void beats(SleepNight.Vit v, boolean[] opt, double brPerMin, double noiseMs, Random r) {
        int span = opt.length; int[] o4 = new int[2 * span + 8]; short[] val = new short[o4.length]; int[] per = new int[span]; int k = 0;
        double t = 0.37;
        while (true) {
            double rr = 1000.0 + 60.0 * Math.sin(2 * Math.PI * brPerMin / 60.0 * t) + noiseMs * r.nextGaussian();
            t += rr / 1000.0;
            if (t >= span) break;
            int o = (int) t;
            if (!opt[o] || per[o] >= 4 || !(rr > 300 && rr < 2000)) continue;
            o4[k] = 4 * o + per[o]; val[k] = (short) Math.round(rr); per[o]++; k++;
        }
        v.rrO = Arrays.copyOf(o4, k); v.rrV = Arrays.copyOf(val, k); v.nrr = k;
    }

    /** Wrist gravity in seconds [from, to): a breathing sine of perMin on x (amp g), half of it on y, z flat, Gaussian noise (g). */
    static void grav(SleepNight.Vit v, int from, int to, double perMin, double amp, double noise, Random r) {
        for (int o = from; o < to; o++) {
            double ph = 2 * Math.PI * perMin / 60.0 * (o + 0.5);
            v.gx[o] = (float) (0.31 + amp * Math.sin(ph) + noise * r.nextGaussian());
            v.gy[o] = (float) (-0.62 + 0.5 * amp * Math.sin(ph + 0.7) + noise * r.nextGaussian());
            v.gz[o] = (float) (0.72 + noise * r.nextGaussian());
        }
    }

    static SleepNight.Vit copy(SleepNight.Vit a, boolean withGravity) {
        SleepNight.Vit v = new SleepNight.Vit();
        v.hr = a.hr; v.skin = a.skin; v.rrO = a.rrO; v.rrV = a.rrV; v.nrr = a.nrr; v.spO = a.spO; v.spB = a.spB; v.spOk = a.spOk; v.nsp = a.nsp;
        if (withGravity) { v.gx = a.gx.clone(); v.gy = a.gy.clone(); v.gz = a.gz.clone(); }
        return v;
    }

    /** A night over the store (bed = BED, span = the store's length) with mask mk (null = every second asleep); vitals() run. */
    static SleepNight.Night night(SleepNight.Vit v, byte[] mk) {
        int span = v.hr.length;
        SleepNight.Night n = new SleepNight.Night();
        n.bedTs = BED; n.firstSleepTs = BED; n.endTs = BED + span - 1; n.tibH = span / 3600.0;
        n.mark = new byte[span + SleepNight.TAIL_S];
        for (int o = 0; o < span; o++) n.mark[o] = mk == null ? SleepNight.M_ASLEEP : mk[o];
        n.vit = v;
        SleepNight.vitals(n);
        return n;
    }

    // ------------------------------------------------------------------ 0.140.0's breathing (SleepNight.vitals at main 2523a39), verbatim apart from Ref r in place of Night n
    static final class Ref { int brWindows; double brMedian = Double.NaN, brCi = Double.NaN; double[] brByHour = new double[0]; List<double[]> clear; }

    static Ref ref0140(SleepNight.Night n) {
        SleepNight.Vit v = n.vit; int span = v.hr.length; byte[] m = n.mark;
        boolean[] as = new boolean[span];
        for (int o = 0; o < span; o++) as[o] = o < m.length && m[o] == SleepNight.M_ASLEEP;
        int hours = (int) n.tibH + 1;
        Ref r = new Ref();
        List<double[]> rrA = new ArrayList<>();
        for (int i = 0; i < v.nrr; i++) { int o = v.rrO[i] >> 2; if (o < span && as[o]) rrA.add(new double[] {n.bedTs + o + (v.rrO[i] & 3) * 0.01, v.rrV[i]}); }
        List<double[]> clear = SleepNight.breathing(rrA, n.bedTs, n.endTs + 1);
        r.clear = clear;
        r.brWindows = clear.size(); r.brMedian = Double.NaN; r.brCi = Double.NaN;
        if (clear.size() >= 3) {
            double[] bv = new double[clear.size()];
            for (int q = 0; q < bv.length; q++) bv[q] = clear.get(q)[1];
            Arrays.sort(bv);
            r.brMedian = median(bv, 0, bv.length);
            r.brCi = 1.58 * (SleepNight.quantile(bv, 0.75) - SleepNight.quantile(bv, 0.25)) / Math.sqrt(bv.length);
        }
        r.brByHour = new double[hours];
        for (int hh = 0; hh < hours; hh++) {
            long a = n.bedTs + hh * 3600L, b = a + 3600;
            List<Double> in = new ArrayList<>();
            for (double[] w : clear) if (w[0] >= a && w[0] < b) in.add(w[1]);
            if (in.size() >= 2) { double[] w = new double[in.size()]; for (int q = 0; q < w.length; q++) w[q] = in.get(q); r.brByHour[hh] = median(w, 0, w.length); }
            else r.brByHour[hh] = Double.NaN;
        }
        return r;
    }

    /** SleepNight.median (private there), verbatim. */
    static double median(double[] v, int from, int to) {
        double[] a = Arrays.copyOfRange(v, from, to);
        Arrays.sort(a);
        int m = a.length / 2;
        return a.length % 2 == 1 ? a[m] : (a[m - 1] + a[m]) / 2.0;
    }

    /** The fusion written a second way: per grid window the 0.140.0 clear optical entry if there is one, else BreathEst.gravityWindow on a series of ONLY the asleep seconds with
     *  finite gravity (no use[] mask), added when clear. */
    static List<double[]> fuseRef(SleepNight.Night n, List<double[]> opt) {
        List<double[]> out = new ArrayList<>();
        SleepNight.Vit v = n.vit; int span = Math.min(v.gx.length, Math.min(v.gy.length, v.gz.length));
        for (long s = n.bedTs; s + 300 <= n.endTs + 1; s += 300) {
            double[] o = null;
            for (double[] w : opt) if (w[0] == s) o = w;
            if (o != null) { out.add(new double[] {o[0], o[1], o[2], BreathEst.SRC_OPTICAL}); continue; }
            long[] ts = new long[300]; float[][] g = new float[3][300]; int c = 0;
            for (int k = 0; k < 300; k++) {
                long off = s + k - n.bedTs;
                if (off < 0 || off >= span || n.mark[(int) off] != SleepNight.M_ASLEEP) continue;
                float x = v.gx[(int) off], y = v.gy[(int) off], z = v.gz[(int) off];
                if (Float.isNaN(x) || Float.isNaN(y) || Float.isNaN(z)) continue;
                ts[c] = s + k; g[0][c] = x; g[1][c] = y; g[2][c] = z; c++;
            }
            BreathEst.Est e = c == 0 ? null : BreathEst.gravityWindow(ts, g, null, c, s);
            if (e != null && e.clear) out.add(new double[] {s, e.perMin, e.ratio, BreathEst.SRC_WRIST});
        }
        return out;
    }

    /** The gate-ok intervals of asleep seconds as vitals() builds them ({time = bed + second + slot x 0.01, ms}, time order). */
    static List<double[]> rrAsleep(SleepNight.Night n) {
        SleepNight.Vit v = n.vit; int span = v.hr.length; List<double[]> rrA = new ArrayList<>();
        for (int i = 0; i < v.nrr; i++) { int o = v.rrO[i] >> 2; if (o < span && o < n.mark.length && n.mark[o] == SleepNight.M_ASLEEP) rrA.add(new double[] {n.bedTs + o + (v.rrO[i] & 3) * 0.01, v.rrV[i]}); }
        return rrA;
    }

    /** 0.141.0 BREATHV2: night rule 15 written a second way. Per grid window: the heart rate = 60000 / the median of the window's filtered intervals (else the median strap heart rate of
     *  its asleep seconds), the optical f^2 estimate counted when ratio > 8 and its peak is above the band's first bin (the clear test written here), else the wrist (fuseRef's own
     *  series of asleep seconds) when clear; the night value = per UTC hour (floor(start / 3600)) the median, then the median of those (NaN under 3); brCi / brByHour from the counted. */
    static final class V2 { List<double[]> counted = new ArrayList<>(); double value = Double.NaN, ci = Double.NaN; double[] byHour = new double[0]; int opt, wr; }
    static V2 ref141(SleepNight.Night n) {
        List<double[]> rr = BreathEst.localFilter(rrAsleep(n));
        SleepNight.Vit v = n.vit; int span = Math.min(v.gx.length, Math.min(v.gy.length, v.gz.length));
        V2 r = new V2();
        for (long s = n.bedTs; s + 300 <= n.endTs + 1; s += 300) {
            List<Double> in = new ArrayList<>(); for (double[] e : rr) if (e[0] >= s && e[0] < s + 300) in.add(e[1]);
            double hr = Double.NaN;
            if (!in.isEmpty()) { double[] a = new double[in.size()]; for (int q = 0; q < a.length; q++) a[q] = in.get(q); hr = 60000.0 / median(a, 0, a.length); }
            else { double[] h = new double[300]; int k = 0; for (long t = s; t < s + 300; t++) { long o = t - n.bedTs; if (o >= 0 && o < v.hr.length && n.mark[(int) o] == SleepNight.M_ASLEEP && (v.hr[(int) o] & 0xff) > 0) h[k++] = v.hr[(int) o] & 0xff; } if (k > 0) hr = median(h, 0, k); }
            BreathEst.Est f = BreathEst.opticalWindowF2(rr, s, hr);
            if (f != null && f.ratio > 8.0 && f.peak > 10) { r.counted.add(new double[] {s, f.perMin, f.ratio, BreathEst.SRC_OPTICAL}); r.opt++; continue; }
            long[] ts = new long[300]; float[][] g = new float[3][300]; int c = 0;
            for (int k = 0; k < 300; k++) {
                long off = s + k - n.bedTs;
                if (off < 0 || off >= span || n.mark[(int) off] != SleepNight.M_ASLEEP) continue;
                float x = v.gx[(int) off], y = v.gy[(int) off], z = v.gz[(int) off];
                if (Float.isNaN(x) || Float.isNaN(y) || Float.isNaN(z)) continue;
                ts[c] = s + k; g[0][c] = x; g[1][c] = y; g[2][c] = z; c++;
            }
            BreathEst.Est e = c == 0 ? null : BreathEst.gravityWindow(ts, g, null, c, s);
            if (e != null && e.clear) { r.counted.add(new double[] {s, e.perMin, e.ratio, BreathEst.SRC_WRIST}); r.wr++; }
        }
        if (r.counted.size() >= 3) {
            java.util.TreeMap<Long, List<Double>> hours = new java.util.TreeMap<>();
            for (double[] w : r.counted) { long h = Math.floorDiv((long) w[0], 3600L); if (!hours.containsKey(h)) hours.put(h, new ArrayList<Double>()); hours.get(h).add(w[1]); }
            double[] hm = new double[hours.size()]; int k = 0;
            for (List<Double> l : hours.values()) { double[] a = new double[l.size()]; for (int q = 0; q < a.length; q++) a[q] = l.get(q); hm[k++] = median(a, 0, a.length); }
            r.value = median(hm, 0, hm.length);
            r.ci = ci(values(r.counted));
        }
        int hours = (int) n.tibH + 1; r.byHour = new double[hours];
        for (int hh = 0; hh < hours; hh++) {
            long a = n.bedTs + hh * 3600L, b = a + 3600; List<Double> in = new ArrayList<>();
            for (double[] w : r.counted) if (w[0] >= a && w[0] < b) in.add(w[1]);
            if (in.size() >= 2) { double[] w = new double[in.size()]; for (int q = 0; q < w.length; q++) w[q] = in.get(q); r.byHour[hh] = median(w, 0, w.length); } else r.byHour[hh] = Double.NaN;
        }
        return r;
    }

    /** The night's breathing = rule 15 written a second way (ref141), bit for bit. */
    static void sameV2(String what, V2 r, SleepNight.Night n) {
        T.eq(what + ": brWindows = rule 15 written a second way", r.counted.size(), n.brWindows);
        T.eq(what + ": optical / wrist split", r.opt + " / " + r.wr, n.brOpticalWindows + " / " + n.brWristWindows);
        T.ok(what + ": counted list = rule 15 written a second way", sameList(r.counted, fused(n)));
        T.ok(what + ": brMedian = median of hourly medians, bit-identical (" + r.value + " / " + n.brMedian + ")", bits(r.value) == bits(n.brMedian));
        T.ok(what + ": brCi bit-identical (" + r.ci + " / " + n.brCi + ")", bits(r.ci) == bits(n.brCi));
        T.ok(what + ": brByHour identical " + Arrays.toString(r.byHour) + " / " + Arrays.toString(n.brByHour), Arrays.equals(r.byHour, n.brByHour));
    }

    static long bits(double d) { return Double.doubleToLongBits(d); }
    static double[] values(List<double[]> l) { double[] v = new double[l.size()]; for (int i = 0; i < v.length; i++) v[i] = l.get(i)[1]; return v; }
    static double ci(double[] v) { double[] s = v.clone(); Arrays.sort(s); return s.length < 3 ? Double.NaN : 1.58 * (SleepNight.quantile(s, 0.75) - SleepNight.quantile(s, 0.25)) / Math.sqrt(s.length); }
    static double med3(double[] v) { return v.length < 3 ? Double.NaN : median(v, 0, v.length); }
    /** Rows equal bit for bit in start, perMin, ratio and source (a 3-long row = breathing()'s, source optical). */
    static boolean sameList(List<double[]> a, List<double[]> b) {
        if (a.size() != b.size()) return false;
        for (int i = 0; i < a.size(); i++) {
            double[] x = a.get(i), y = b.get(i);
            for (int k = 0; k < 3; k++) if (bits(x[k]) != bits(y[k])) return false;
            if ((x.length > 3 ? x[3] : 0) != (y.length > 3 ? y[3] : 0)) return false;
        }
        return true;
    }
    /** The windows that count on night n, as rows. */
    static List<double[]> fused(SleepNight.Night n) { return SleepNight.rows(SleepNight.nightWindows(n.brAll)); }
    /** 0.141.0 BREATHV2: the clear 0.140.0 app-band entries of brAll (src BR_SRC_APP) as breathing()'s rows. */
    static List<double[]> appClear(SleepNight.Night n) { List<double[]> o = new ArrayList<>(); for (BreathEst.Est e : n.brAll) if (e.src == SleepNight.BR_SRC_APP && e.clear) o.add(new double[] {e.start, e.perMin, e.ratio}); return o; }
    /** The clear optical f^2 entries (src 0). */
    static List<double[]> f2Clear(SleepNight.Night n) { List<double[]> o = new ArrayList<>(); for (BreathEst.Est e : n.brAll) if (e.src == BreathEst.SRC_OPTICAL && e.clear) o.add(new double[] {e.start, e.perMin, e.ratio, BreathEst.SRC_OPTICAL}); return o; }
    static BreathEst.Est est(long s, int src, double perMin, boolean clear) { BreathEst.Est e = new BreathEst.Est(); e.start = s; e.src = src; e.perMin = perMin; e.clear = clear; e.ratio = clear ? 9 : 2; return e; }

    /** Night.brAll checked window by window (0.141.0 BREATHV2: three estimates a window): the app-band entries (BR_SRC_APP) = breathing()'s clear windows bit for bit (0.140.0's numbers)
     *  and = BreathEst.opticalWindow on the filtered asleep intervals clear or not; the optical f^2 entry (src 0) present exactly where the app-band one is (the same qualification
     *  rules), = opticalWindowF2 with SleepNight.brHr, clear = ratio > 8 and the peak above bin 10, peak inside the band; wrist present where the window has 240 asleep seconds with
     *  gravity, = gravityWindow on those seconds alone; time order, src 0 / 1 / 2 within a window; brMedian = nightBreathing(brAll). Returns the number of failures. */
    static int checkAll(SleepNight.Night n, Ref o) {
        int bad = 0; SleepNight.Vit v = n.vit; int span = Math.min(v.gx.length, Math.min(v.gy.length, v.gz.length));
        if (!sameList(o.clear, appClear(n))) bad++;
        List<double[]> rrF = BreathEst.localFilter(rrAsleep(n));
        long prev = Long.MIN_VALUE; int prevSrc = -1;
        for (BreathEst.Est e : n.brAll) {
            if (e.start < prev || (e.start == prev && e.src <= prevSrc)) bad++;
            if ((e.start - n.bedTs) % 300 != 0 || e.start + 300 > n.endTs + 1) bad++;
            if (e.src == BreathEst.SRC_OPTICAL) { if (e.clear != (e.ratio > 8.0 && e.peak > 10) || e.peak < 10 || e.peak > 57) bad++; }
            else if (e.src == BreathEst.SRC_WRIST || e.src == SleepNight.BR_SRC_APP) { if (e.clear != (e.ratio > 4.0 && e.perMin > 7.6 && e.perMin < 23.8)) bad++; }
            else bad++;
            prev = e.start; prevSrc = e.src;
        }
        for (long s = n.bedTs; s + 300 <= n.endTs + 1; s += 300) {
            BreathEst.Est f2 = null, ap = null; for (BreathEst.Est e : n.brAll) if (e.start == s) { if (e.src == BreathEst.SRC_OPTICAL) f2 = e; else if (e.src == SleepNight.BR_SRC_APP) ap = e; }
            BreathEst.Est apx = BreathEst.opticalWindow(rrF, s), f2x = BreathEst.opticalWindowF2(rrF, s, SleepNight.brHr(n, rrF, s));
            if ((ap == null) != (apx == null) || (f2 == null) != (f2x == null) || (f2 == null) != (ap == null)) bad++;
            if (ap != null && apx != null && (bits(ap.perMin) != bits(apx.perMin) || bits(ap.ratio) != bits(apx.ratio) || ap.clear != apx.clear)) bad++;
            if (f2 != null && f2x != null && (bits(f2.perMin) != bits(f2x.perMin) || bits(f2.ratio) != bits(f2x.ratio) || f2.clear != f2x.clear || f2.peak != f2x.peak)) bad++;
            BreathEst.Est w = null; for (BreathEst.Est e : n.brAll) if (e.start == s && e.src == BreathEst.SRC_WRIST) w = e;
            long[] ts = new long[300]; float[][] g = new float[3][300]; int c = 0;
            for (int k = 0; k < 300; k++) {
                long off = s + k - n.bedTs;
                if (off < 0 || off >= span || n.mark[(int) off] != SleepNight.M_ASLEEP || Float.isNaN(v.gx[(int) off]) || Float.isNaN(v.gy[(int) off]) || Float.isNaN(v.gz[(int) off])) continue;
                ts[c] = s + k; g[0][c] = v.gx[(int) off]; g[1][c] = v.gy[(int) off]; g[2][c] = v.gz[(int) off]; c++;
            }
            BreathEst.Est x = c < 240 ? null : BreathEst.gravityWindow(ts, g, null, c, s);
            if ((x == null) != (w == null)) bad++;
            else if (x != null && (bits(x.perMin) != bits(w.perMin) || bits(x.ratio) != bits(w.ratio) || x.clear != w.clear)) bad++;
        }
        if (bits(SleepNight.nightBreathing(n.brAll)) != bits(n.brMedian)) bad++;
        return bad;
    }
    static SimpleDateFormat fmt(String p) { SimpleDateFormat f = new SimpleDateFormat(p, Locale.UK); f.setTimeZone(TimeZone.getTimeZone("UTC")); return f; }

    /** No wrist window counted, and the 0.140.0 app-band entries = 0.140.0's breathing() bit for bit (0.141.0 BREATHV2: the night value itself is rule 15's, see sameV2). */
    static void noWrist(String what, Ref r, SleepNight.Night n) {
        T.eq(what + ": no wrist window", 0, n.brWristWindows);
        T.ok(what + ": brAll's app-band entries = 0.140.0's breathing() bit for bit (" + r.brWindows + " windows)", sameList(r.clear, appClear(n)));
    }

    // ------------------------------------------------------------------ the rule pieces on hand-made lists
    static void rule() {
        List<BreathEst.Est> all = new ArrayList<>();
        all.add(est(BED, 0, 12.0, true));        all.add(est(BED, 1, 16.0, true));          // optical clear wins over a clear wrist
        all.add(est(BED + 300, 0, 9.0, false));  all.add(est(BED + 300, 1, 11.0, true));    // optical not clear: the clear wrist counts
        all.add(est(BED + 600, 1, 20.0, false));                                              // wrist alone, not clear: nothing
        all.add(est(BED + 900, 0, 14.0, true));                                               // optical alone, clear
        all.add(est(BED + 1200, 0, 8.0, false)); all.add(est(BED + 1200, 1, 19.0, false));  // neither clear: nothing
        all.add(est(BED + 1500, 1, 13.0, true));                                              // wrist alone, clear
        List<BreathEst.Est> w = SleepNight.nightWindows(all);
        StringBuilder b = new StringBuilder(); for (BreathEst.Est e : w) b.append(e.start - BED).append(e.src == 0 ? "o" : "w").append(e.perMin).append(' ');
        T.eq("rule: nightWindows = per window optical if clear, else wrist if clear", "0o12.0 300w11.0 900o14.0 1500w13.0 ", b.toString());
        T.near("rule: nightBreathing = median of hourly medians; one hour here: median of those 4 (12, 11, 14, 13)", 12.5, SleepNight.nightBreathing(all), 1e-12);
        List<BreathEst.Est> withApp = new ArrayList<>(all);
        for (int k = 0; k < 6; k++) { BreathEst.Est x = est(BED + 300L * k, SleepNight.BR_SRC_APP, 30.0, true); withApp.add(x); }
        java.util.Collections.sort(withApp, new java.util.Comparator<BreathEst.Est>() { public int compare(BreathEst.Est x, BreathEst.Est y) { return x.start != y.start ? Long.compare(x.start, y.start) : Integer.compare(x.src, y.src); } });
        T.ok("rule (BREATHV2): clear BR_SRC_APP entries (the 0.140.0 reference) are never counted", SleepNight.rows(SleepNight.nightWindows(withApp)).size() == 4 && SleepNight.nightBreathing(withApp) == SleepNight.nightBreathing(all));
        List<BreathEst.Est> hrs = new ArrayList<>();
        for (int k = 0; k < 5; k++) hrs.add(est(BED + 300L * k, 0, 10.0, true));                      // hour BED/3600: five windows at 10
        hrs.add(est(BED + 3600, 0, 14.0, true));                                                        // the next hour: one window at 14
        T.near("rule (BREATHV2): median of hourly medians (10 and 14 -> 12), not the plain median of the 6 windows (10)", 12.0, SleepNight.nightBreathing(hrs), 1e-12);
        T.near("rule (BREATHV2): = BreathEst.nightMedianOfHourly of the counted windows", BreathEst.nightMedianOfHourly(SleepNight.nightWindows(hrs)), SleepNight.nightBreathing(hrs), 0);
        T.ok("rule: nightBreathing NaN under 3 counted windows", Double.isNaN(SleepNight.nightBreathing(all.subList(0, 4))) && Double.isNaN(SleepNight.nightBreathing(new ArrayList<BreathEst.Est>())) && Double.isNaN(SleepNight.nightBreathing(null)));
        T.eq("rule: nightWindows of nothing", 0, SleepNight.nightWindows(null).size());
        List<double[]> r = SleepNight.rows(w);
        T.ok("rule: rows {start, perMin, ratio, src}", r.size() == 4 && r.get(1)[0] == BED + 300 && r.get(1)[1] == 11.0 && r.get(1)[2] == 9 && r.get(1)[3] == BreathEst.SRC_WRIST && r.get(0)[3] == BreathEst.SRC_OPTICAL);
        T.eq("rule: srcCount", 2, SleepNight.srcCount(w, BreathEst.SRC_WRIST));
        SleepNight.Night n = new SleepNight.Night(); n.brWindows = 41; n.brOpticalWindows = 28; n.brWristWindows = 13;
        T.eq("rule: the report's split", ": 28 from beats, 13 from wrist movement", SleepNight.brSplit(n));
        n.brWindows = 0; n.brOpticalWindows = 0; n.brWristWindows = 0;
        T.eq("rule: no split with no window", "", SleepNight.brSplit(n));
    }

    // ------------------------------------------------------------------ (a)
    static void halfAndHalf() {
        int span = 7200; Random r = new Random(141);
        SleepNight.Vit v = vit(span);
        boolean[] opt = new boolean[span]; for (int o = 0; o < 3600; o++) opt[o] = true;
        beats(v, opt, 15.0, 4.0, r);
        grav(v, 0, 3600, 12.0, 0.004, 0.0004, r);          // the wrist says 12 where the beats say 15: the beats must win there
        grav(v, 3600, span, 10.0, 0.004, 0.0004, r);
        SleepNight.Night n = night(v, null);
        Ref o = ref0140(n);
        T.eq("(a) 0.140.0: 12 optical windows (first half)", 12, o.brWindows);
        T.near("(a) 0.140.0 night value = the beats' 15", 15.0, o.brMedian, 0.15);
        T.eq("(a) optical windows", 12, n.brOpticalWindows);
        T.eq("(a) wrist windows (second half)", 12, n.brWristWindows);
        T.eq("(a) brWindows = 24", 24, n.brWindows);
        List<double[]> f = fused(n);
        T.eq("(a) brAll window by window (optical = breathing()'s, wrist = gravityWindow on asleep seconds, order, value through nightBreathing)", 0, checkAll(n, o));
        T.eq("(a) brAll holds every estimate: 12 optical f^2 + 24 wrist + 12 optical app-band (the windows that qualify)", 48, n.brAll.size());
        int bad = 0;
        for (double[] w : f) {
            boolean wr = w[3] == BreathEst.SRC_WRIST; long off = (long) w[0] - BED;
            if (wr != (off >= 3600)) bad++;
            if (wr ? Math.abs(w[1] - 10.0) > 0.3 : Math.abs(w[1] - 15.0) > 0.15) bad++;
        }
        T.eq("(a) first half from beats at 15, second half from the wrist at 10 (never the wrist's 12 of the first half)", 0, bad);
        V2 r2 = ref141(n);
        T.ok("(a) fused list = rule 15 written a second way", sameList(r2.counted, f));
        int wrClearUnderOptical = 0; for (BreathEst.Est e : n.brAll) if (e.src == BreathEst.SRC_WRIST && e.clear && e.start < BED + 3600 && Math.abs(e.perMin - 12.0) < 0.3) wrClearUnderOptical++;
        T.eq("(a) brAll keeps the clear wrist windows at 12 under the clear optical ones (not counted)", 12, wrClearUnderOptical);
        double[] all = values(f);
        T.ok("(a) night value between the two (uses both): " + n.brMedian, n.brMedian > 10.3 && n.brMedian < 14.7);
        T.ok("(a) night value = median of the hourly medians (hour 1 from beats, hour 2 from the wrist), bit for bit", bits(r2.value) == bits(n.brMedian));
        T.near("(a) ... = the middle of 15 and 10", 12.5, n.brMedian, 0.2);
        T.ok("(a) brCi from the fused windows", bits(ci(all)) == bits(n.brCi));
        T.near("(a) hour 1 from beats", 15.0, n.brByHour[0], 0.15);
        T.near("(a) hour 2 from the wrist", 10.0, n.brByHour[1], 0.3);
        T.ok("(a) hour 3 none", n.brByHour.length == 3 && Double.isNaN(n.brByHour[2]));
        String d = SleepNight.describe(n, fmt("EEE d MMM HH:mm"), fmt("HH:mm"));
        T.ok("(a) report: '(24 clear 5-min windows asleep: 12 from beats, 12 from wrist movement; value = median of hourly medians; window median +-'", d.contains("(24 clear 5-min windows asleep: 12 from beats, 12 from wrist movement; value = median of hourly medians; window median +-"));
        T.ok("(a) report: the wrist note (rule 15's checks)", d.contains("  (breathing from wrist movement is less exact than from beats: on your H10 nights within 1 a minute of the chest strap's beats in 77 % of the 5-minute stretches where it is used, from beats 98 %; one person)\n"));
        // applyStagerWake's path: vitals() again on the same night gives the same numbers (idempotent)
        double m0 = n.brMedian; int w0 = n.brWristWindows; SleepNight.vitals(n);
        T.ok("(a) vitals() twice: same", bits(m0) == bits(n.brMedian) && w0 == n.brWristWindows);
    }

    // ------------------------------------------------------------------ (b)
    static void opticalEverywhere() {
        int span = 9000; Random r = new Random(142);
        SleepNight.Vit v = vit(span);
        boolean[] opt = new boolean[span]; Arrays.fill(opt, true);
        beats(v, opt, 13.0, 4.0, r);
        grav(v, 0, span, 17.0, 0.006, 0.0003, r);           // a strong, clear wrist signal at another rate everywhere
        SleepNight.Night n = night(v, null);
        Ref o = ref0140(n);
        T.eq("(b) every window clear from beats (0.140.0)", 30, o.brWindows);
        T.eq("(b) every window counted from beats (rule 15)", 30, n.brOpticalWindows);
        noWrist("(b) optical clear everywhere, clear wrist at 17", o, n);
        sameV2("(b) optical clear everywhere", ref141(n), n);
        T.near("(b) night value: the planted 13", 13.0, n.brMedian, 0.15);
        BreathEst.Est e = SleepNight.wristWindow(n, v, BED + 600, new long[300], new float[3][300], new boolean[300]);
        T.ok("(b) the wrist window there is clear at 17 (fusion had something to replace and did not)", e != null && e.clear && Math.abs(e.perMin - 17.0) < 0.3);
        T.ok("(b) the windows that count = the optical f^2 estimates, every one clear", sameList(f2Clear(n), fused(n)) && f2Clear(n).size() == 30);
        T.eq("(b) brAll window by window", 0, checkAll(n, o));
        int wc = 0; for (BreathEst.Est x : n.brAll) if (x.src == BreathEst.SRC_WRIST && x.clear) wc++;
        T.eq("(b) brAll still holds the 30 clear wrist windows (kept for a later pooled rule, not counted)", 30, wc);
        String d = SleepNight.describe(n, fmt("EEE d MMM HH:mm"), fmt("HH:mm"));
        T.ok("(b) report: '30 from beats, 0 from wrist movement', no wrist note", d.contains("(30 clear 5-min windows asleep: 30 from beats, 0 from wrist movement") && !d.contains("breathing from wrist movement is less exact"));
    }

    // ------------------------------------------------------------------ (c)
    static void noGravity() {
        int span = 7200; Random r = new Random(141);
        SleepNight.Vit v = vit(span);
        boolean[] opt = new boolean[span]; for (int o = 0; o < 3600; o++) opt[o] = true;
        beats(v, opt, 15.0, 4.0, r);
        SleepNight.Night n = night(v, null);
        noWrist("(c) gravity all NaN", ref0140(n), n); sameV2("(c) gravity all NaN", ref141(n), n);
        T.eq("(c) the 12 windows of the first hour from beats", 12, n.brOpticalWindows);
        SleepNight.Night n2 = night(copy(v, false), null);
        noWrist("(c) a store without gravity (empty arrays)", ref0140(n2), n2); sameV2("(c) a store without gravity", ref141(n2), n2);
        SleepNight.Night n3 = night(copy(v, true), null); n3.vit = null; SleepNight.vitals(n3);
        T.ok("(c) no store: vitals() does nothing (as 0.140.0)", Double.isNaN(n3.brMedian) || n3.brMedian == n.brMedian);
        T.eq("(c) brAll window by window", 0, checkAll(n, ref0140(n)));
        int wr = 0; for (BreathEst.Est x : n.brAll) if (x.src == BreathEst.SRC_WRIST) wr++;
        T.eq("(c) no wrist estimate at all without gravity", 0, wr);
        T.eq("(c) breathAll with no night: optical only", 0, SleepNight.srcCount(SleepNight.breathAll(null, new ArrayList<double[]>(), BED, BED + 900), BreathEst.SRC_WRIST));
        String d = SleepNight.describe(n, fmt("EEE d MMM HH:mm"), fmt("HH:mm"));
        T.ok("(c) report: '12 from beats, 0 from wrist movement'", d.contains("(12 clear 5-min windows asleep: 12 from beats, 0 from wrist movement; value = median of hourly medians; window median +-"));
        SleepNight.Vit e = vit(span);
        SleepNight.Night n4 = night(e, null);
        T.ok("(c) nothing at all: '(0 clear 5-min windows asleep)' with no split", SleepNight.describe(n4, fmt("EEE d MMM HH:mm"), fmt("HH:mm")).contains("breathing n/a per min (0 clear 5-min windows asleep); by hour"));
    }

    // ------------------------------------------------------------------ (d)
    static void awakeNeverUsed() {
        int span = 7200;
        byte[] mk = new byte[span]; Arrays.fill(mk, SleepNight.M_ASLEEP);
        for (int w = 4; w <= 7; w++) for (int k = 100; k < 200; k++) mk[300 * w + k] = SleepNight.M_AWAKE;          // 200 asleep s: under 240, no window
        for (int w = 12; w <= 15; w++) for (int k = 120; k < 150; k++) mk[300 * w + k] = SleepNight.M_AWAKE;        // 270 asleep s: counted, awake part left out
        for (int w = 20; w <= 21; w++) for (int k = 0; k < 100; k++) mk[300 * w + k] = SleepNight.M_SURE_WAKE;      // the stager's sure wake: not asleep
        SleepNight.Night[] nn = new SleepNight.Night[3];
        for (int variant = 0; variant < 3; variant++) {
            Random r = new Random(143);
            SleepNight.Vit v = vit(span);
            grav(v, 0, span, 10.0, 0.004, 0.0004, r);
            Random q = new Random(7);
            for (int o = 0; o < span; o++) {
                if (mk[o] == SleepNight.M_ASLEEP) continue;
                if (variant == 0) { double ph = 2 * Math.PI * 18.0 / 60.0 * (o + 0.5); v.gx[o] = (float) (0.31 + 0.05 * Math.sin(ph)); v.gy[o] = (float) (q.nextGaussian()); v.gz[o] = 0.9f; }
                else if (variant == 1) { v.gx[o] = Float.NaN; v.gy[o] = Float.NaN; v.gz[o] = Float.NaN; }
                else { v.gx[o] = 0f; v.gy[o] = 0f; v.gz[o] = 0f; }
            }
            nn[variant] = night(v, mk);
        }
        SleepNight.Night a = nn[0];
        T.eq("(d) wrist windows: 24 - 4 (100 s awake) - 2 (stager wake)", 18, a.brWristWindows);
        T.eq("(d) no optical window", 0, a.brOpticalWindows);
        T.near("(d) night value 10 (the awake 18 a minute never enters)", 10.0, a.brMedian, 0.3);
        List<double[]> fa = fused(a);
        T.eq("(d) brAll window by window", 0, checkAll(a, ref0140(a)));
        T.eq("(d) brAll: no wrist estimate at all in the 6 windows under 240 asleep seconds", 18, SleepNight.srcCount(a.brAll, BreathEst.SRC_WRIST));
        int inShort = 0; for (double[] w : fa) { int k = (int) (((long) w[0] - BED) / 300); if ((k >= 4 && k <= 7) || k == 20 || k == 21) inShort++; }
        T.eq("(d) no window where under 240 s are asleep", 0, inShort);
        for (int variant = 1; variant < 3; variant++) {
            SleepNight.Night b = nn[variant];
            String w = variant == 1 ? "no record (NaN)" : "zero";
            T.ok("(d) awake seconds carrying a strong 18 a minute = awake seconds with " + w + ": brMedian / brCi / brByHour / counts identical",
                    bits(a.brMedian) == bits(b.brMedian) && bits(a.brCi) == bits(b.brCi) && Arrays.equals(a.brByHour, b.brByHour) && a.brWindows == b.brWindows && a.brWristWindows == b.brWristWindows);
            T.ok("(d) window lists identical (" + w + ")", sameList(fa, fused(b)));
            boolean allSame = a.brAll.size() == b.brAll.size();
            for (int i = 0; allSame && i < a.brAll.size(); i++) { BreathEst.Est x = a.brAll.get(i), y = b.brAll.get(i); allSame = x.start == y.start && x.src == y.src && bits(x.perMin) == bits(y.perMin) && bits(x.ratio) == bits(y.ratio) && x.clear == y.clear; }
            T.ok("(d) brAll identical, clear or not (" + w + ")", allSame);
        }
        T.ok("(d) fused list = the rule written a second way (asleep seconds only, no mask)", sameList(fuseRef(a, new ArrayList<double[]>()), fa));
        sameV2("(d) wrist only", ref141(a), a);
        Random r = new Random(144);
        SleepNight.Vit v = vit(span); grav(v, 0, span, 10.0, 0.004, 0.0004, r);
        byte[] aw = new byte[span]; Arrays.fill(aw, SleepNight.M_AWAKE);
        SleepNight.Night all = night(v, aw);
        T.ok("(d) a night of awake seconds with clean gravity: no breathing", all.brWindows == 0 && Double.isNaN(all.brMedian));
    }

    // ------------------------------------------------------------------ random nights
    static void randomNights() {
        int allOk = 0, optUnclear = 0, wrUnclear = 0, f2Only = 0, appOnly = 0, app0140 = 0;
        int nights = 24, optTot = 0, wrTot = 0, kept = 0, keptOf = 0, override = 0, refOk = 0, countOk = 0, valOk = 0, noGravOk = 0, awakeOk = 0;
        for (int it = 0; it < nights; it++) {
            Random r = new Random(1410 + it);
            int span = 3600 * (2 + r.nextInt(2)) + r.nextInt(600);
            SleepNight.Vit v = vit(span);
            boolean[] opt = new boolean[span];
            for (int s = 0; s < span; s += 300) {
                double u = r.nextDouble(); int e = Math.min(span, s + 300);
                if (u < 0.75) for (int o = s; o < e; o++) opt[o] = true;
                if (u >= 0.55 && u < 0.75) { int g0 = s + r.nextInt(240), gl = 10 + r.nextInt(50); for (int o = g0; o < Math.min(e, g0 + gl); o++) opt[o] = false; }
            }
            double noise = new double[] {3, 15, 30, 45, 120, 200}[r.nextInt(6)];      // the last two: many windows qualify but are not clear
            beats(v, opt, 9 + 9 * r.nextDouble(), noise, r);
            for (int s = 0; s < span; s += 300) {
                double u = r.nextDouble(); int e = Math.min(span, s + 300);
                if (u < 0.2) continue;
                grav(v, s, e, 8 + 12 * r.nextDouble(), u < 0.45 ? 0.0003 : 0.004, 0.0005, r);
            }
            byte[] mk = new byte[span]; Arrays.fill(mk, SleepNight.M_ASLEEP);
            int runs = r.nextInt(12);
            for (int k = 0; k < runs; k++) {
                int a0 = r.nextInt(span), len = 30 + r.nextInt(370), c = r.nextInt(5);
                byte code = c == 0 ? SleepNight.M_SURE_WAKE : c == 1 ? SleepNight.M_NONE : SleepNight.M_AWAKE;
                for (int o = a0; o < Math.min(span, a0 + len); o++) { mk[o] = code; if (code == SleepNight.M_NONE) { v.gx[o] = v.gy[o] = v.gz[o] = Float.NaN; v.hr[o] = 0; } }
            }
            SleepNight.Night n = night(v, mk);
            Ref o = ref0140(n); V2 r2 = ref141(n);
            List<double[]> f = fused(n), fr = r2.counted, fc = f2Clear(n);
            if (checkAll(n, o) == 0) allOk++;
            if (sameList(o.clear, appClear(n))) app0140++;
            for (BreathEst.Est e : n.brAll) if (e.src == BreathEst.SRC_OPTICAL && !e.clear) optUnclear++; else if (e.src == BreathEst.SRC_WRIST && !e.clear) wrUnclear++;
            optTot += n.brOpticalWindows; wrTot += n.brWristWindows;
            for (double[] w : fc) { keptOf++; for (double[] x : f) if (x[0] == w[0] && x[3] == BreathEst.SRC_OPTICAL && bits(x[1]) == bits(w[1]) && bits(x[2]) == bits(w[2])) { kept++; break; } }
            for (double[] x : f) if (x[3] == BreathEst.SRC_WRIST) for (double[] w : fc) if (w[0] == x[0]) override++;
            for (double[] w : fc) { boolean a = false; for (double[] x : o.clear) if (x[0] == w[0]) a = true; if (!a) f2Only++; }
            for (double[] x : o.clear) { boolean a = false; for (double[] w : fc) if (x[0] == w[0]) a = true; if (!a) appOnly++; }
            if (sameList(f, fr)) refOk++;
            if (n.brOpticalWindows == fc.size() && n.brWindows == fr.size() && n.brWristWindows == fr.size() - fc.size()) countOk++;
            if (bits(r2.value) == bits(n.brMedian) && bits(r2.ci) == bits(n.brCi) && Arrays.equals(r2.byHour, n.brByHour)) valOk++;
            SleepNight.Night ng = night(copy(v, false), mk); Ref og = ref0140(ng); V2 rg = ref141(ng);
            if (ng.brWindows == rg.counted.size() && bits(ng.brMedian) == bits(rg.value) && bits(ng.brCi) == bits(rg.ci) && Arrays.equals(ng.brByHour, rg.byHour) && ng.brWristWindows == 0 && sameList(og.clear, appClear(ng))) noGravOk++;
            SleepNight.Vit vw = copy(v, true);
            for (int q = 0; q < span; q++) if (mk[q] != SleepNight.M_ASLEEP) { double ph = 2 * Math.PI * 0.3 * (q + 0.5); vw.gx[q] = (float) (0.3 + 0.05 * Math.sin(ph)); vw.gy[q] = (float) (0.05 * Math.cos(ph)); vw.gz[q] = 0.5f; }
            SleepNight.Night nw = night(vw, mk);
            if (bits(nw.brMedian) == bits(n.brMedian) && bits(nw.brCi) == bits(n.brCi) && Arrays.equals(nw.brByHour, n.brByHour) && nw.brWristWindows == n.brWristWindows) awakeOk++;
        }
        System.out.println("  random nights: " + nights + ", counted optical f^2 windows " + optTot + ", counted wrist windows " + wrTot + "; in brAll also " + optUnclear + " optical f^2 and " + wrUnclear + " wrist windows not clear; clear by f^2 only " + f2Only + ", by the 0.140.0 app band only " + appOnly);
        T.eq("random: brAll window by window on every night", nights, allOk);
        T.eq("random: brAll's app-band entries = 0.140.0's breathing() on every night (bit for bit)", nights, app0140);
        T.ok("random: unclear windows of both sources kept in brAll (" + optUnclear + " / " + wrUnclear + ")", optUnclear > 10 && wrUnclear > 10);
        T.ok("random: both sources exercised (optical " + optTot + ", wrist " + wrTot + ")", optTot > 100 && wrTot > 50);
        T.ok("random: the f^2 and app-band clear sets differ somewhere (f^2 only " + f2Only + ", app band only " + appOnly + ")", f2Only + appOnly > 0);
        T.eq("random: every clear optical f^2 window counted with its exact numbers (never replaced)", keptOf, kept);
        T.eq("random: no wrist window where the optical f^2 one is clear", 0, override);
        T.eq("random: fused list = rule 15 written a second way", nights, refOk);
        T.eq("random: counts (optical = the clear f^2 windows, wrist = the rest)", nights, countOk);
        T.eq("random: brMedian (median of hourly medians) / brCi / brByHour = rule 15 written a second way", nights, valOk);
        T.eq("random: without gravity = the f^2 windows alone (rule 15 written a second way), app-band entries = 0.140.0", nights, noGravOk);
        T.eq("random: gravity of awake / stager-wake seconds replaced by a strong 18 a minute: identical", nights, awakeOk);
    }

    // ------------------------------------------------------------------ cost on a 10-hour night with both sources everywhere
    static void timing() {
        int span = 36000; Random r = new Random(146);
        SleepNight.Vit v = vit(span);
        boolean[] opt = new boolean[span]; Arrays.fill(opt, true);
        beats(v, opt, 14.0, 6.0, r); grav(v, 0, span, 11.0, 0.004, 0.0004, r);
        night(v, null);                                                          // warm-up
        long a = System.nanoTime(); SleepNight.Night n = night(v, null); long ms = (System.nanoTime() - a) / 1000000L;
        System.out.println("  10-h night, both sources in all 120 windows: vitals() " + ms + " ms on this computer (brAll " + n.brAll.size() + " estimates)");
        T.eq("timing: brAll = 120 optical f^2 + 120 wrist + 120 optical app-band", 360, n.brAll.size());
        T.ok("timing: vitals() under 10 s here (" + ms + " ms)", ms < 10000);
    }

    // ------------------------------------------------------------------ analyse() on R18 records
    static void f32(byte[] f, int o, float x) { int b = Float.floatToIntBits(x); for (int k = 0; k < 4; k++) f[o + k] = (byte) (b >>> (8 * k)); }

    static byte[] rec(long ts, int state, int hr, int b63, boolean gateOk, List<Integer> rr, float gx, float gy, float gz) {
        byte[] f = new byte[124]; f[8] = 47; f[9] = 18;
        for (int k = 0; k < 4; k++) f[15 + k] = (byte) (ts >>> (8 * k));
        f[22] = (byte) hr; int c = Math.min(4, rr.size()); f[23] = (byte) c;
        for (int k = 0; k < c; k++) { int v = rr.get(k); f[24 + 2 * k] = (byte) v; f[25 + 2 * k] = (byte) (v >> 8); }
        f[33] = (byte) (gateOk ? 0 : 0x10); f[63] = (byte) b63; f[81] = (byte) ((state & 3) << 4);
        f[73] = (byte) (-5000 & 255); f[74] = (byte) ((-5000 >> 8) & 255); f[78] = 12; f[80] = 12;
        f32(f, 45, gx); f32(f, 49, gy); f32(f, 53, gz);
        return f;
    }

    static void endToEnd() {
        int pre = 1200, sleep = 10800, post = 1200, all = pre + sleep + post, half = 5400;
        long t0 = BED - pre, s0 = BED;
        Random r = new Random(145);
        List<List<Integer>> rr = new ArrayList<>(); for (int i = 0; i < all; i++) rr.add(new ArrayList<Integer>());
        double t = 0.37;
        while (true) { double v = 1000.0 + 60.0 * Math.sin(2 * Math.PI * 0.25 * t) + 4.0 * r.nextGaussian(); t += v / 1000.0; if (t >= all) break; rr.get((int) t).add((int) Math.round(v)); }
        List<byte[]> recs = new ArrayList<>();
        int holeA = pre + half + 2000, holeB = holeA + 30;          // 30 s the strap did not log, inside the wrist half (bridged as asleep, no gravity)
        byte[] probe = null; int probeO = pre + half + 1234;
        for (int i = 0; i < all; i++) {
            if (i >= holeA && i < holeB) continue;
            boolean asl = i >= pre && i < pre + sleep;
            int o = i - pre;
            double perMin = asl ? (o < half ? 12.0 : 10.0) : 15.0, ph = 2 * Math.PI * perMin / 60.0 * (i + 0.5);
            float gx = (float) (0.31 + (asl ? 0.004 : 0.2) * Math.sin(ph) + 0.0004 * r.nextGaussian()), gy = (float) (-0.62 + 0.002 * Math.sin(ph + 0.7) + 0.0004 * r.nextGaussian()), gz = (float) (0.72 + 0.0004 * r.nextGaussian());
            byte[] f = rec(t0 + i, asl ? 2 : 0, asl ? 55 : 75, asl ? 0 : 1, asl && o < half, rr.get(i), gx, gy, gz);
            if (i == probeO) probe = f;
            recs.add(f);
        }
        SleepNight.Night n = SleepNight.analyse(recs);
        T.ok("e2e: a night", n != null);
        if (n == null) return;
        T.eq("e2e: bed = first SLEEP second", s0, n.bedTs);
        T.eq("e2e: end = last SLEEP second", s0 + sleep - 1, n.endTs);
        int po = (int) (t0 + probeO - n.bedTs);
        T.ok("e2e: store() gravity = the record's f32 @45 / 49 / 53", n.vit.gx[po] == R18Codec.f32(probe, 45) && n.vit.gy[po] == R18Codec.f32(probe, 49) && n.vit.gz[po] == R18Codec.f32(probe, 53));
        int ho = (int) (t0 + holeA - n.bedTs);
        T.ok("e2e: NaN where the second has no record", Float.isNaN(n.vit.gx[ho]) && Float.isNaN(n.vit.gy[ho + 29]) && Float.isNaN(n.vit.gz[ho + 15]));
        T.eq("e2e: gravity arrays span the night", sleep, n.vit.gx.length);
        T.eq("e2e: optical windows (first half)", 18, n.brOpticalWindows);
        T.eq("e2e: wrist windows (second half)", 18, n.brWristWindows);
        T.eq("e2e: brWindows", 36, n.brWindows);
        T.ok("e2e: night value between 10 and 15 (both used): " + n.brMedian, n.brMedian > 10.3 && n.brMedian < 14.7);
        T.eq("e2e: brAll window by window", 0, checkAll(n, ref0140(n)));
        String d = SleepNight.describe(n, fmt("EEE d MMM HH:mm"), fmt("HH:mm"));
        T.ok("e2e: report '(36 clear 5-min windows asleep: 18 from beats, 18 from wrist movement; value = median of hourly medians; window median +-'", d.contains("(36 clear 5-min windows asleep: 18 from beats, 18 from wrist movement; value = median of hourly medians; window median +-"));
        sameV2("e2e", ref141(n), n);
        SleepNight.Series se = SleepNight.series(recs, n);
        T.ok("e2e: a chart", se != null && se.brWrist.length == se.n);
        if (se == null) return;
        int wr = 0, wrBad = 0, wrEarly = 0, beat = 0, beatBad = 0;
        for (int m = 0; m < se.n; m++) {
            long ts = se.t0 + 60L * m;
            if (Float.isNaN(se.br[m])) continue;
            if (se.brWrist[m]) { wr++; if (ts < s0 + half - 300 || ts > s0 + sleep) wrEarly++; if (ts >= s0 + half + 300 && ts < s0 + sleep - 300 && Math.abs(se.br[m] - 10.0) > 0.3) wrBad++; }
            else { beat++; if (Math.abs(se.br[m] - 15.0) > 0.15) beatBad++; }
        }
        T.ok("e2e chart: wrist minutes marked (" + wr + ") and beat minutes (" + beat + ")", wr >= 80 && beat >= 80);
        T.eq("e2e chart: no wrist minute before the wrist half or outside the night", 0, wrEarly);
        T.eq("e2e chart: wrist minutes inside the wrist half read 10", 0, wrBad);
        T.eq("e2e chart: beat minutes read 15", 0, beatBad);
        // 0.141.0 BREATHV2: the chart's optical windows = rule 15's f^2 estimate on the asleep gate-ok intervals (SLEEPPOLISH F), written here: 60000 / median of the window's filtered intervals, clear > 8
        long t1 = n.endTs + 1200L; List<double[]> rrG = new ArrayList<>();
        for (byte[] f : recs) { long ts = R18Codec.ts(f); if (ts < se.t0 || ts > t1 || !SleepNight.rrGateOk(f)) continue; int c = Math.min(R18Codec.u8(f, 23), 4); for (int w = 0; w < c; w++) { double x = R18Codec.rr(f, w); if (x > 300 && x < 2000) rrG.add(new double[] {ts + w * 0.01, x}); } }
        List<double[]> rf = BreathEst.localFilter(SleepNight.asleepOnly(n, rrG)); int f2n = 0, f2Bad = 0;
        for (long s = se.t0; s + 300 <= t1; s += 300) {
            List<Double> in = new ArrayList<>(); for (double[] e : rf) if (e[0] >= s && e[0] < s + 300) in.add(e[1]);
            if (in.isEmpty()) continue;
            double[] a = new double[in.size()]; for (int q = 0; q < a.length; q++) a[q] = in.get(q);
            BreathEst.Est e = BreathEst.opticalWindowF2(rf, s, 60000.0 / median(a, 0, a.length));
            if (e == null || !(e.ratio > 8.0 && e.peak > 10)) continue;
            f2n++; int m = (int) ((s - se.t0) / 60L); for (int q = m; q < m + 5 && q < se.n; q++) if (se.brWrist[q] || se.br[q] != (float) e.perMin) f2Bad++;
        }
        T.ok("e2e chart: every clear optical f^2 window drawn with its value, not marked wrist (" + f2n + " windows)", f2n >= 15 && f2Bad == 0);
    }

    // ------------------------------------------------------------------ (e) 0.141.0 BREATHV2: slow breathing the 0.140.0 app band cannot see
    static void slowBreathing() {
        int span = 10800; Random r = new Random(151);
        SleepNight.Vit v = vit(span);
        boolean[] opt = new boolean[span]; Arrays.fill(opt, true);
        beats(v, opt, 6.5, 4.0, r);                                   // 6.5 a minute: under the app band's first bin (7.5 a minute), inside f^2's (from 4.7)
        SleepNight.Night n = night(v, null);
        Ref o = ref0140(n);
        T.ok("(e) 6.5 a minute: the 0.140.0 app band cannot see it: its clear windows read the second harmonic, about 13 (" + o.brWindows + " of 36, night " + o.brMedian + ")", o.brWindows == 0 || Math.abs(o.brMedian - 13.0) < 0.5);
        T.eq("(e) rule 15: every window clear from beats (f^2)", 36, n.brOpticalWindows);
        T.near("(e) rule 15: the night reads the planted 6.5", 6.5, n.brMedian, 0.15);
        sameV2("(e) slow night", ref141(n), n);
        T.eq("(e) brAll window by window", 0, checkAll(n, o));
        // a night with a slow first hour (6.5, as in deep sleep) and 12 after: 0.140.0 reads the 12 only
        SleepNight.Vit w = vit(span); boolean[] all = new boolean[span]; Arrays.fill(all, true);
        int[] o4 = new int[3 * span]; short[] val = new short[o4.length]; int[] per = new int[span]; int k = 0; double t = 0.37;
        while (true) { double br = t < 3600 ? 6.5 : 12.0, x = 1000.0 + 60.0 * Math.sin(2 * Math.PI * br / 60.0 * t) + 4.0 * r.nextGaussian(); t += x / 1000.0; if (t >= span) break; int q = (int) t; if (per[q] >= 4) continue; o4[k] = 4 * q + per[q]; val[k] = (short) Math.round(x); per[q]++; k++; }
        w.rrO = Arrays.copyOf(o4, k); w.rrV = Arrays.copyOf(val, k); w.nrr = k;
        SleepNight.Night m = night(w, null); Ref om = ref0140(m);
        T.ok("(e) slow first hour: 0.140.0 misses it (its first hour reads " + om.brByHour[0] + ": nothing or the harmonic; night " + om.brMedian + ")", (Double.isNaN(om.brByHour[0]) || om.brByHour[0] > 12) && Math.abs(om.brMedian - 12.0) < 1.1);
        T.eq("(e) slow first hour: rule 15 counts every window", 36, m.brOpticalWindows);
        T.near("(e) slow first hour: hour 1 reads 6.5", 6.5, m.brByHour[0], 0.2);
        T.near("(e) slow first hour: the night value = median of the hourly medians (6.5, 12, 12) = 12", 12.0, m.brMedian, 0.3);
        sameV2("(e) slow first hour", ref141(m), m);
    }

    // ------------------------------------------------------------------ (f) 0.141.0 BREATHV2: the heart rate that caps the f^2 band (SleepNight.brHr)
    static void heartRateCap() {
        SleepNight.Night n = new SleepNight.Night(); n.bedTs = BED; n.endTs = BED + 899; n.mark = new byte[900 + SleepNight.TAIL_S];
        Arrays.fill(n.mark, 0, 900, SleepNight.M_ASLEEP);
        SleepNight.Vit v = vit(900); for (int o = 0; o < 900; o++) v.hr[o] = (byte) (o < 451 ? 50 : 58); n.vit = v;
        List<double[]> rr = new ArrayList<>(); rr.add(new double[] {BED + 10.0, 1000}); rr.add(new double[] {BED + 11.0, 1000}); rr.add(new double[] {BED + 12.2, 1200}); rr.add(new double[] {BED + 299.99, 1500}); rr.add(new double[] {BED + 300.0, 900});
        T.near("(f) brHr: 60000 / the median of the window's intervals (1000, 1000, 1200, 1500 -> 1100 ms)", 60000.0 / 1100.0, SleepNight.brHr(n, rr, BED), 1e-12);
        T.near("(f) brHr: the next window's own interval only (900 ms)", 60000.0 / 900.0, SleepNight.brHr(n, rr, BED + 300), 1e-12);
        T.near("(f) brHr: no interval in the window -> the median strap heart rate of its asleep seconds (150 s at 50, 150 at 58 -> 54)", 54.0, SleepNight.brHr(n, rr, BED + 300 + 1), 1e-12);
        for (int o = 600; o < 900; o++) n.mark[o] = SleepNight.M_AWAKE;
        T.ok("(f) brHr: no interval and no asleep second -> NaN", Double.isNaN(SleepNight.brHr(n, rr, BED + 600)));
        n.vit = null; T.ok("(f) brHr: no store -> NaN", Double.isNaN(SleepNight.brHr(n, rr, BED + 600)) && Double.isNaN(SleepNight.brHr(null, new ArrayList<double[]>(), BED)));
        T.eq("(f) firstAtOrAfter: the first interval at or after", 3, SleepNight.firstAtOrAfter(rr, BED + 12.3));
        T.eq("(f) firstAtOrAfter: none after -> size", rr.size(), SleepNight.firstAtOrAfter(rr, BED + 1000));
        // through vitals(): a slow heart (1500 ms, 40 a minute) caps the band at 0.45 x 40 / 60 Hz = bin 38; breathing at 9 a minute (bin 19) is found under it
        int span = 3600; Random r = new Random(152); SleepNight.Vit s = vit(span); boolean[] all = new boolean[span]; Arrays.fill(all, true);
        int[] o4 = new int[3 * span]; short[] val = new short[o4.length]; int[] per = new int[span]; int k = 0; double t = 0.37;
        while (true) { double x = 1500.0 + 80.0 * Math.sin(2 * Math.PI * 9.0 / 60.0 * t) + 4.0 * r.nextGaussian(); t += x / 1000.0; if (t >= span) break; int q = (int) t; if (per[q] >= 4) continue; o4[k] = 4 * q + per[q]; val[k] = (short) Math.round(x); per[q]++; k++; }
        s.rrO = Arrays.copyOf(o4, k); s.rrV = Arrays.copyOf(val, k); s.nrr = k;
        SleepNight.Night m = night(s, null);
        int cap = (int) Math.floor(Math.min(0.45, 0.45 * (60000.0 / 1500.0) / 60.0) * 128), over = 0, f2 = 0;
        for (BreathEst.Est e : m.brAll) if (e.src == BreathEst.SRC_OPTICAL) { f2++; if (e.peak > cap + 1) over++; }
        T.ok("(f) heart rate 40: " + f2 + " optical f^2 estimates, none peaking above the 0.45 x HR cap (bin " + cap + ")", f2 >= 10 && over == 0);
        T.near("(f) heart rate 40: the night reads the planted 9", 9.0, m.brMedian, 0.2);
        T.eq("(f) brAll window by window", 0, checkAll(m, ref0140(m)));
    }

    // ------------------------------------------------------------------ (g) 0.141.0 BREATHV2: the hour key = wall-clock (UTC) hours, nb167's floor(start / 3600), not hours from bed
    static void hourKey() {
        long bed = BED + 2700;                                                         // bed at 45 past: windows at :45, :50, :55 lie in one clock hour, :00 and :05 in the next
        List<BreathEst.Est> l = new ArrayList<>();
        double[] v = {10, 10, 10, 14, 14};
        for (int k = 0; k < 5; k++) l.add(est(bed + 300L * k, 0, v[k], true));
        T.near("(g) clock hours: (10, 10, 10) and (14, 14) -> 12 (hours from bed would put all five in one hour: 10)", 12.0, SleepNight.nightBreathing(l), 1e-12);
        T.near("(g) = BreathEst.nightMedianOfHourly(.., 0) (nb167's key)", BreathEst.nightMedianOfHourly(l, 0L), SleepNight.nightBreathing(l), 0);
        T.near("(g) hours from bed would read 10 (not what the app does)", 10.0, BreathEst.nightMedianOfHourly(l, bed), 1e-12);
        T.ok("(g) under 3 counted windows: NaN", Double.isNaN(SleepNight.nightBreathing(l.subList(0, 2))));
    }

    // ------------------------------------------------------------------ sources
    /** 0.141.0 BREATHV2's strip-back: every line tagged TAG2 and every TAG2 begin..end block taken out, and each was-line ('<indent>// was: <old line>      // TAG2 (was)') turned back
     *  into the old line (DayLog's 'NIGHT_RULE = 14;' was-line gets its 'static final int ' back). Gives the pre-BREATHV2 files (git 4e9b826) byte for byte; sources(),
     *  SleepNightSplitTest and SleepPolishTest call it first. */
    static String unv2(String src) {
        String[] ln = src.split("\n", -1); StringBuilder o = new StringBuilder(); boolean in = false, first = true;
        String was = "      // " + TAG2 + " (was)";
        for (String s : ln) {
            String keep = null;
            if (s.contains("// " + TAG2 + " begin")) in = true;
            else if (s.contains("// " + TAG2 + " end")) in = false;
            else if (in) { }
            else if (s.endsWith(was) && s.contains("// was: ")) {
                int w = s.indexOf("// was: ");
                String body = s.substring(w + 8, s.length() - was.length());
                keep = s.substring(0, w) + (body.startsWith("NIGHT_RULE = ") ? "static final int " + body : body);
            }
            else if (!s.contains(TAG2)) keep = s;
            if (keep != null) { if (!first) o.append('\n'); o.append(keep); first = false; }
        }
        return o.toString();
    }

    static void v2sources() throws Exception {
        String[][] pre = { { "SleepNight.java", SLEEPNIGHT_PREV2 }, { "DayLog.java", DAYLOG_PREV2 }, { "Explain.java", EXPLAIN_PREV2 } };
        for (String[] f : pre) {
            String s = UpdateCheckTest.un142(T.text(SRC + f[0]));      // 0.142.0: its lines out first (a no-op for the files it does not touch)
            T.eq(f[0] + " with the REVIEWFIX lines out (unrf), then the BREATHV2 lines and block taken out and the was-lines restored = the 0.141.0 merge before it, git 4e9b826 (SHA-256)", f[1], sha(unv2(unrf(s))));      // 0.141.0 REVIEWFIX: unrf first
            T.ok(f[0] + ": a FILE VERSION 0.141.0 BREATHV2 line", s.contains("// FILE VERSION 0.141.0 (16 Dec 2026): (0.141.0 BREATHV2)"));
        }
        String be = T.text(SRC + "BreathEst.java");
        T.eq("BreathEst.java = est2's file (BREATHV2 adds nothing to it; SHA-256)", BREATHEST_EST2, sha(be));
        T.ok("BreathEst.java: no BREATHV2 line", !be.contains(TAG2));
        String dl = UpdateCheckTest.un144(T.text(SRC + "DayLog.java")), sn = T.text(SRC + "SleepNight.java");      // 0.144.0: un144 first
        T.ok("DayLog: NIGHT_RULE 15 line", dl.contains("    static final int NIGHT_RULE = 15;      // 0.141.0 BREATHV2: 15 = night breathing by NIGHTBR167 M1 (optical f^2 window clear > 8, else wrist clear > 4; the median of the hourly medians); stored nights rebuilt once\n"));
        T.ok("DayLog: rule 14 kept as a was-line", dl.contains("    // was: NIGHT_RULE = 14;      // 0.141.0 BREATHFUSE: 14 = "));
        T.eq("DayLog: one NIGHT_RULE definition", 1, count(dl, "static final int NIGHT_RULE = "));
        T.ok("breathAll: the counted optical estimate is opticalWindowF2 with the window's heart rate", sn.contains("            BreathEst.Est o = BreathEst.opticalWindowF2(rr, s, brHr(n, rr, s));      // " + TAG2));
        T.ok("breathAll: the 0.140.0 app-band estimate kept as BR_SRC_APP", sn.contains("            BreathEst.Est a = BreathEst.opticalWindow(rr, s);      // " + TAG2) && sn.contains("            if (a != null) { a.src = BR_SRC_APP; out.add(a); }      // " + TAG2));
        T.ok("nightBreathing: BreathEst.nightMedianOfHourly of the counted windows", sn.contains("        return BreathEst.nightMedianOfHourly(w);      // " + TAG2));
        T.ok("vitals(): the night value still through nightBreathing only (line unchanged)", sn.contains("        n.brMedian = nightBreathing(n.brAll);      // 0.141.0 BREATHFUSE"));
        T.eq("BR_SRC_APP = 2 (beside SRC_OPTICAL 0 and SRC_WRIST 1)", 2, SleepNight.BR_SRC_APP);
        T.ok("BreathEst numbers as est2 ported them (f^2 from bin 10, clear > 8, 3 windows)", BreathEst.F2_K_LO == 10 && BreathEst.F2_CLEAR_RATIO == 8.0 && BreathEst.F2_HR_SHARE == 0.45 && BreathEst.F2_F_MAX == 0.45 && BreathEst.NIGHT_MIN_WINDOWS == 3);
        int b0 = sn.indexOf("// " + TAG2 + " begin"), b1 = sn.indexOf("// " + TAG2 + " end");
        String blk = b0 < 0 || b1 < 0 ? "" : sn.substring(b0, b1);
        T.ok("the BREATHV2 block reads no database, file, clock or phone setting", blk.length() > 500 && !blk.contains("System.currentTimeMillis") && !blk.contains("TimeZone") && !blk.contains("SQLite") && !blk.contains("File") && !blk.contains("Context"));
        T.eq("SleepNight: one BREATHV2 block", 1, count(sn, "// " + TAG2 + " begin"));
        T.eq("the night check (screens; 0.141.0 REVIEWFIX N3: renewed on purpose, whose beats were checked against what)", "the method was checked on public recordings (chest ECG beats) against a breathing sensor: 96 % within 1 a minute; on your H10 nights it matched the chest strap's beats in 98 %", SleepNight.BR_NIGHT_CHECK);
        T.eq("the wrist check, where it is used (screens)", "on your H10 nights within 1 a minute of the chest strap's beats in 77 % of the 5-minute stretches where it is used", SleepNight.BR_WRIST_CHECK);
        T.ok("Explain: Trends' breathing card gives the night check and the hourly rule (0.141.0 REVIEWFIX N3: renewed on purpose, 'For the value from beats, ...')", Explain.trend("Breathing").contains("the night's value is the middle of its hourly values. For the value from beats, " + SleepNight.BR_NIGHT_CHECK + "."));
        String w = ""; for (String[] row : Explain.recoveryV2()) if (row[0].equals(Explain.recoveryV2()[Explain.recoveryV2().length - 1][0])) w = row[1];
        T.ok("Explain: Recovery's WATCH gives both night checks, no 95 % / 83 % (0.141.0 REVIEWFIX N3: renewed on purpose, two sentences)", w.contains("Skin has not been checked against a thermometer. For night breathing from beats, " + SleepNight.BR_NIGHT_CHECK + ". Night breathing from wrist movement: " + SleepNight.BR_WRIST_CHECK + " (one person). HRV from this strap") && !w.contains("83 %") && !w.contains("95 %"));
        for (String f : new String[] {"DayLog.java", "SummaryExport.java", "ExportCatalog.java", "TodayModel.java"}) T.ok(f + ": BR_SRC_APP and brHr are not stored or exported", !T.text(SRC + f).contains("BR_SRC_APP") && !T.text(SRC + f).contains("brHr"));
        T.ok("night_stats layout unchanged", dl.contains("CREATE TABLE IF NOT EXISTS night_stats (bed INTEGER PRIMARY KEY, tst_h REAL, hr_low5 REAL, rmssd REAL, skin REAL, br REAL, spo2 INTEGER)"));
    }

    // ------------------------------------------------------------------ 0.141.0 REVIEWFIX (review 141)
    /** 0.141.0 REVIEWFIX's strip-back: every line tagged TAG3 and every TAG3 begin..end block taken out, and each was-line ('<indent>// was: <old line>      // TAG3 (was)') turned
     *  back into the old line. Gives SleepNight / Explain / HealthActivity / RecoveryV2 / LiveHr as git ee6a34c byte for byte; v2sources(), sources(), SleepNightSplitTest and
     *  SleepPolishTest call it before unv2 / unpolish. */
    static String unrf(String src) {
        src = UpdateCheckTest.un144(src);      // 0.144.0: its edits out first
        String[] ln = src.split("\n", -1); StringBuilder o = new StringBuilder(); boolean in = false, first = true;
        String was = "      // " + TAG3 + " (was)";
        for (String s : ln) {
            String keep = null;
            if (s.contains("// " + TAG3 + " begin")) in = true;
            else if (s.contains("// " + TAG3 + " end")) in = false;
            else if (in) { }
            else if (s.endsWith(was) && s.contains("// was: ")) { int w = s.indexOf("// was: "); keep = s.substring(0, w) + s.substring(w + 8, s.length() - was.length()); }
            else if (!s.contains(TAG3)) keep = s;
            if (keep != null) { if (!first) o.append('\n'); o.append(keep); first = false; }
        }
        return o.toString();
    }

    /** The text as it runs now: the REVIEWFIX was-lines (comments holding the old lines) left out, so a check on code cannot pass on an old line. */
    static String rfNow(String src) {
        StringBuilder o = new StringBuilder(); String was = "      // " + TAG3 + " (was)";
        for (String s : src.split("\n", -1)) if (!(s.endsWith(was) && s.contains("// was: "))) o.append(s).append('\n');
        return o.toString();
    }

    static void rfsources() throws Exception {
        for (String[] f : PRE_RF) {
            String s = UpdateCheckTest.un142(T.text(SRC + f[0]));      // 0.142.0: its lines out first (HealthActivity)
            T.eq("REVIEWFIX: " + f[0] + " with the REVIEWFIX lines taken out and the was-lines restored = git ee6a34c, 0.141.0 BREATHV2 (SHA-256)", f[1], sha(unrf(s)));
            T.ok("REVIEWFIX: " + f[0] + ": a FILE VERSION 0.141.0 REVIEWFIX line", s.contains("// FILE VERSION 0.141.0 (16 Dec 2026): (0.141.0 REVIEWFIX) review 141"));
        }
        for (String f : new String[] {"DayBreath.java", "LiveBreathRolling.java"})
            T.ok("REVIEWFIX: " + f + " (never released, edited directly): a FILE VERSION 0.141.0 REVIEWFIX line", T.text(SRC + f).contains("// FILE VERSION 0.141.0 (16 Dec 2026): (0.141.0 REVIEWFIX) review 141"));
        T.ok("REVIEWFIX: BreathEst.java not touched (no REVIEWFIX line; its SHA is checked in v2sources)", !T.text(SRC + "BreathEst.java").contains(TAG3));
        // N3: every code use of BR_NIGHT_CHECK, and none of the old words left on a screen
        java.io.File dir = T.repo(SRC); String[] names = dir.list(); java.util.Arrays.sort(names);
        StringBuilder users = new StringBuilder(); int uses = 0, oldWords = 0;
        for (String nm : names) {
            if (!nm.endsWith(".java")) continue;
            String now = rfNow(T.text(SRC + nm)), code = LiveCalcTest.stripComments(now);
            int k = count(code, "BR_NIGHT_CHECK");
            if (k > 0) { uses += k; users.append(nm).append(' ').append(k).append(' '); }
            if (now.contains("checked against real breathing sensors on public recordings") || now.contains("from beats was \" + SleepNight.BR_NIGHT_CHECK") || now.contains("From beats it was \" + SleepNight.BR_NIGHT_CHECK")
                    || now.contains("the value from your beats was \" + SleepNight.BR_NIGHT_CHECK")) oldWords++;
        }
        T.eq("REVIEWFIX N3: code uses of BR_NIGHT_CHECK (its definition, DayBreath.HOW, Explain twice)", "DayBreath.java 1 Explain.java 2 SleepNight.java 1 ", users.toString());
        T.eq("REVIEWFIX N3: no file keeps the old night check words or a sentence built for them", 0, oldWords);
        String how = DayBreath.HOW, tr = Explain.trend("Breathing"), w = "";
        for (String[] row : Explain.recoveryV2()) if (row[0].equals(Explain.recoveryV2()[Explain.recoveryV2().length - 1][0])) w = row[1];
        T.ok("REVIEWFIX N3: the Breathing dialog: 'At night (asleep) the value comes from your beats, and the method was checked on public recordings (chest ECG beats) ...'", how.contains("At night (asleep) the value comes from your beats, and " + SleepNight.BR_NIGHT_CHECK + ".\n"));
        // was: T.ok("REVIEWFIX N3: Trends' breathing card: 'For the value from beats, the method was checked ...'", tr.contains(" For the value from beats, the method was checked on public recordings (chest ECG beats) against a breathing sensor: 96 % within 1 a minute; on your H10 nights it matched the chest strap's beats in 98 %. Adults usually"));      // 0.150.0 T (was)
        T.ok("REVIEWFIX N3: Trends' breathing card: 'For the value from beats, the method was checked ...'", tr.contains(" For the value from beats, the method was checked on public recordings (chest ECG beats) against a breathing sensor: 96 % within 1 a minute; on your H10 nights it matched the chest strap's beats in 98 %. In 10,000 adults measured"));      // 0.150.0 T: renewed on purpose: the breathing range sentence after BR_NIGHT_CHECK is NORMSBODY N4's (Natarajan 2021), was 'Adults usually breathe about 12 to 16 times a minute asleep'
        T.ok("REVIEWFIX N3: Recovery's WATCH: the beats check and the wrist check in sentences of their own", w.contains(". For night breathing from beats, the method was checked on public recordings (chest ECG beats) against a breathing sensor: 96 % within 1 a minute; on your H10 nights it matched the chest strap's beats in 98 %. Night breathing from wrist movement: on your H10 nights within 1 a minute of the chest strap's beats in 77 % of the 5-minute stretches where it is used (one person). "));
        System.out.println("  REVIEWFIX: " + PRE_RF.length + " files strip back to git ee6a34c; BR_NIGHT_CHECK used in " + users.toString().trim());
    }

    static String sha(String s) throws Exception {
        StringBuilder b = new StringBuilder(); for (byte x : MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8))) b.append(String.format("%02x", x & 255)); return b.toString();
    }

    /** The file with every line tagged TAG and every TAG begin..end block taken out, and each tagged was-line ('<indent>// was: <old line>      // TAG (was)') turned back into the
     *  old line (DayLog's 'NIGHT_RULE = 13;' was-line, in the house style, gets its 'static final int ' back). SleepNightSplitTest calls this first. */
    static String unfuse(String src) {
        String[] ln = src.split("\n", -1); StringBuilder o = new StringBuilder(); boolean in = false, first = true;
        String was = "      // " + TAG + " (was)";
        for (String s : ln) {
            String keep = null;
            if (s.contains("// " + TAG + " begin")) in = true;
            else if (s.contains("// " + TAG + " end")) in = false;
            else if (in) { }
            else if (s.endsWith(was) && s.contains("// was: ")) {
                int w = s.indexOf("// was: ");
                String body = s.substring(w + 8, s.length() - was.length());
                keep = s.substring(0, w) + (body.startsWith("NIGHT_RULE = ") ? "static final int " + body : body);
            }
            else if (!s.contains(TAG)) keep = s;
            if (keep != null) { if (!first) o.append('\n'); o.append(keep); first = false; }
        }
        return o.toString();
    }

    static int count(String s, String sub) { int n = 0, i = 0; while ((i = s.indexOf(sub, i)) >= 0) { n++; i += sub.length(); } return n; }

    static void sources() throws Exception {
        String sn = SleepPolishTest.unpolish(unv2(unrf(T.text(SRC + "SleepNight.java")))), dl = unv2(UpdateCheckTest.un142(T.text(SRC + "DayLog.java"))), cv = T.text(SRC + "SleepChartView.java");      // 0.142.0: its DayLog lines out first;      // 0.141.0 SLEEPPOLISH: its lines out first; 0.141.0 BREATHV2: its lines out before that (v2sources checks them); 0.141.0 REVIEWFIX: its lines out before both (rfsources checks them)
        T.eq("SleepNight.java with the BREATHFUSE lines and block taken out and the was-lines restored = 0.140.0 (SHA-256)", SLEEPNIGHT_0140, sha(unfuse(sn)));
        T.eq("DayLog.java with the BREATHFUSE lines taken out and the was-line restored = 0.140.0 (SHA-256)", DAYLOG_0140, sha(unfuse(dl)));
        // was: T.eq("DayLog.NIGHT_RULE 16 (0.144.0 RULE16: renewed on purpose; un144 gives the BREATHV2 15 back)", 16, DayLog.NIGHT_RULE);      // 0.144.0 RULE16: renewed on purpose      // 0.149.0 R (was)
        T.eq("DayLog.NIGHT_RULE 18 (0.150.0 M1: renewed on purpose; un144 gives the BREATHV2 15 back)", 18, DayLog.NIGHT_RULE);      // 0.150.0 M1: renewed on purpose: night rule 18 / rest rule 8 (0.150.0: M1 the sleep-start credit shown as light, N the placement in the stager cache key)
        // was: T.eq("DayLog.NIGHT_RULE 17 (0.149.0 R: renewed on purpose; un144 gives the BREATHV2 15 back)", 17, DayLog.NIGHT_RULE);      // 0.149.0 R: renewed on purpose: night rule 17 (STAGER2 on strap-only nights + the onset frame)      // 0.150.0 M1 (was)
        T.ok("DayLog: NIGHT_RULE 14 line as asked", dl.contains("    static final int NIGHT_RULE = 14;      // 0.141.0 BREATHFUSE: 14 = night breathing = optical clear windows plus wrist-gravity clear windows where optical is not clear; stored nights rebuilt once\n"));
        T.ok("DayLog: rule 13 kept as a was-line", dl.contains("    // was: NIGHT_RULE = 13;      // 0.138.0 SPLITFIX: 13 = "));
        T.eq("DayLog: one NIGHT_RULE definition", 1, count(dl, "static final int NIGHT_RULE = "));
        T.ok("DayLog: night_stats layout unchanged", dl.contains("CREATE TABLE IF NOT EXISTS night_stats (bed INTEGER PRIMARY KEY, tst_h REAL, hr_low5 REAL, rmssd REAL, skin REAL, br REAL, spo2 INTEGER)"));
        for (String f : new String[] {"DayLog.java", "SummaryExport.java", "ExportCatalog.java", "TodayModel.java"}) {
            String s = T.text(SRC + f);
            T.ok(f + ": the window counts are not stored or exported", !s.contains("brWristWindows") && !s.contains("brOpticalWindows") && !s.contains("brWindows"));
        }
        T.ok("vitals(): brAll from the asleep gate-ok intervals on breathing()'s grid, then the night rule", sn.contains("        n.brAll = breathAll(n, rrA, n.bedTs, n.endTs + 1);") && sn.contains("        List<BreathEst.Est> used = nightWindows(n.brAll); List<double[]> clear = rows(used);"));
        T.ok("vitals(): the night's value through nightBreathing only", sn.contains("        n.brMedian = nightBreathing(n.brAll);") && sn.contains("            // was: n.brMedian = median(bv, 0, bv.length);      // " + TAG + " (was)"));
        T.eq("nightBreathing: defined once, called once in SleepNight", 2, count(sn, "nightBreathing("));
        T.eq("nightWindows: defined once, used by vitals(), nightBreathing and series() (plus one mention in a comment)", 5, count(sn, "nightWindows("));
        T.ok("series(): the same rule on the chart's grid", sn.contains("for (double[] w : rows(nightWindows(breathAll(nt, rrG, t0, t1)))) {"));
        T.eq("breathAll: defined once, called by vitals() and series()", 3, count(sn, "breathAll("));
        T.ok("nightWindows uses BreathEst.fuse (optical when clear, else wrist when clear)", sn.contains("BreathEst.Est f = BreathEst.fuse(o, w);"));
        T.ok("store(): gravity = R18Codec.f32 @45 / 49 / 53", sn.contains("v.gx[oi] = R18Codec.f32(f, 45); v.gy[oi] = R18Codec.f32(f, 49); v.gz[oi] = R18Codec.f32(f, 53);"));
        T.ok("Vit gravity is float[] (12 B a second)", sn.contains("float[] gx = new float[0], gy = new float[0], gz = new float[0];"));
        int b0 = sn.indexOf("// " + TAG + " begin"), b1 = sn.indexOf("// " + TAG + " end");
        String blk = b0 < 0 || b1 < 0 ? "" : sn.substring(b0, b1);
        T.ok("the BREATHFUSE block uses BreathEst.opticalWindow / localFilter / gravityWindow / fuse / median", blk.contains("BreathEst.opticalWindow(rr, s)") && blk.contains("BreathEst.localFilter(rr0)") && blk.contains("BreathEst.gravityWindow(ts, g, use, c, s)") && blk.contains("BreathEst.fuse(o, w)") && blk.contains("BreathEst.median(w)"));
        T.ok("the BREATHFUSE block reads no database, file, clock or phone setting", !blk.contains("System.currentTimeMillis") && !blk.contains("TimeZone") && !blk.contains("SQLite") && !blk.contains("File") && !blk.contains("Context"));
        T.ok("BreathEst numbers as the lead wrote them (300 s, >= 240 s of gravity, clear > 4)", BreathEst.WIN == 300 && BreathEst.MIN_GRAV_S == 240 && BreathEst.CLEAR_RATIO == 4.0 && BreathEst.SRC_WRIST == 1);
        T.ok("SleepChartView marks wrist minutes (thin line, '(wrist)' in the readout)", cv.contains("s.brWrist[m]") && cv.contains("\" (wrist)\"") && cv.contains("thin line = from wrist movement"));
    }
}
