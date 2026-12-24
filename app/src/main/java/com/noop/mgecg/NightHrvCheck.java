package com.noop.mgecg;

// FILE VERSION 0.153.0 (24 Dec 2026): (BELT) the text names the new place of the H10 START: the Chest belt row on Today.
// FILE VERSION 0.141.0 (15 Dec 2026): (0.141.0 SLEEPPOLISH) (G) the sleep audit's CANDIDATE night-HRV rule beside the app's value and the H10's on the card, one line a night, display only (candidate(): nightHrv's windows, gate-ok intervals through an 11-interval 20 % local median, RMSSD of neighbouring kept pairs, a 9 ms floor taken out in quadrature, median over windows). Night.cand / candWindows; RULE 1 -> 2 because the card's cache line (files/night_hrv_check.txt, not the database, not an export) carries them: cached nights are worked out once more. The export's four columns (cols) and every other number are unchanged.
// FILE VERSION 0.121.0 (7 Dec 2026): (HRV2) NEW. Night HRV check, a measurement path only: nothing here feeds recovery, Trends, the Rest page or any HRV number the app shows.
//   Per night it works out (1) the app's nightly RMSSD as it is now (SleepNight: gate-ok intervals, 5 % keep share, pooled bed..end), (2) the HRV1 proposal (HRV1/java HRV1Rule.nightHrv,
//   copied unchanged: neighbouring gate-ok pairs inside the 20 % rule, clock 5-min windows from bed with band SLEEP >= 80 % and >= 150 pairs, 1.4826 x median |d| less a 10 ms floor in
//   quadrature, night = median of >= 3 windows) and (3) a Polar H10 reference from the h10_rr_*.csv files on the SAME 5-min windows (H10Hrv's 20 % rule on the previous 11 intervals,
//   RMSSD of neighbouring kept intervals < 2.5 s apart, >= 200 kept beats a window, median of >= 3 windows), shown only when the H10 stream covers >= 80 % of bed..end.
//   Pure Java (no Android types): the phone side (database, files, thread, card) is NightHrvCard. Also the four export columns of mg_nights.csv, the cache line and the card text.

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;

final class NightHrvCheck {
    private NightHrvCheck() {}

    /** Version of the numbers below; a cached night of another version is worked out again. */
    // was: static final int RULE = 1;      // 0.141.0 SLEEPPOLISH (was)
    static final int RULE = 2;      // 0.141.0 SLEEPPOLISH (G): the cache line gains cand and candWindows (21 fields)
    /** HRV1 (POST HOC, 7 Dec 2026, simulation only: not yet validated on a real night). */
    static final int HRV_WIN_S = 300, HRV_MIN_PAIRS = 150, HRV_MIN_WINDOWS = 3; static final double HRV_SLEEP_SHARE = 0.8, HRV_FILTER = 0.2, GAUSS = 1.4826, HRV_NOISE_MS = 10.0;
    /** H10 reference: H10Hrv's filter and window count; the night is checked only when the H10 stream covers this share of bed..end. */
    static final int H10_MIN_BEATS = 200; static final double H10_FILTER = 0.2, H10_GAP_S = 2.5, H10_COVER_MIN = 0.8;
    /** The card's span and the H10 read margin either side of the night (the H10 rule looks back 11 intervals). */
    static final int NIGHTS = 14; static final long H10_MARGIN_S = 300L;
    static final String EXPORT_HEADER = "rmssd_app,rmssd_hrv1,rmssd_h10,h10_cover";

    static final class Night {
        long bedTs, endTs; int recs;
        double app = Double.NaN;                         // SleepNight's nightly RMSSD (= Night.rmssd, the 0.120.0 figure)
        double hrv1 = Double.NaN; int hrv1Windows;       // HRV1 rule
        double h10 = Double.NaN; int h10Windows, h10Beats; double cover;      // H10 on the same windows; cover = share of bed..end with an unbroken H10 stream
        double hrv1Same = Double.NaN, h10Same = Double.NaN; int same;          // medians over the windows both have (HRV1 and H10)
        double cand = Double.NaN; int candWindows;      // 0.141.0 SLEEPPOLISH (G): the candidate rule (display only), its windows
        boolean h10Ok() { return cover >= H10_COVER_MIN && !Double.isNaN(h10); }
        double errApp() { return h10Ok() && !Double.isNaN(app) ? app - h10 : Double.NaN; }
        double errHrv1() { return h10Ok() && !Double.isNaN(hrv1) ? hrv1 - h10 : Double.NaN; }
    }

    // ------------------------------------------------------------------ the numbers

    /** recs sorted by time (one per second); bed / end = indices of the night's first and last record (SleepNight.analyse's bedTs / endTs); h10 = {time s, rr ms}
     *  in time order, from at least H10_MARGIN_S before bed (null or empty = none). */
    static Night compute(List<byte[]> recs, int bed, int end, List<double[]> h10) {
        Night r = new Night(); int n = recs.size(); long[] ts = new long[n];
        for (int i = 0; i < n; i++) ts[i] = R18Codec.ts(recs.get(i));
        r.bedTs = ts[bed]; r.endTs = ts[end]; r.recs = end - bed + 1;
        List<double[]> g = SleepNight.rrWords(recs, ts, bed, end, true);
        r.app = SleepNight.rmssd(g, 0, g.size(), 100);                               // exactly SleepNight.analyse's nt.rmssd for this bed..end
        List<double[]> w1 = new ArrayList<>(), w2 = new ArrayList<>();
        r.hrv1 = nightHrv(recs, ts, bed, end, w1); r.hrv1Windows = w1.size();
        List<double[]> w3 = new ArrayList<>(); r.cand = candidate(recs, ts, bed, end, w3); r.candWindows = w3.size();      // 0.141.0 SLEEPPOLISH (G)
        List<double[]> b = dedupe(h10);
        for (double[] x : b) if (x[0] >= r.bedTs && x[0] < r.endTs + 1) r.h10Beats++;
        r.cover = h10Cover(b, r.bedTs, r.endTs);
        r.h10 = h10Night(recs, ts, bed, end, b, w2); r.h10Windows = w2.size();
        Map<Long, Double> m = new HashMap<>(); for (double[] x : w1) m.put((long) x[0], x[1]);
        List<Double> a1 = new ArrayList<>(), a2 = new ArrayList<>();
        for (double[] x : w2) { Double y = m.get((long) x[0]); if (y != null) { a1.add(y); a2.add(x[1]); } }
        r.same = a1.size(); if (r.same > 0) { r.hrv1Same = median(a1); r.h10Same = median(a2); }
        return r;
    }

    /** HRV1 rule = HRV1/java/com/noop/mgecg/HRV1Rule.nightHrv, unchanged (parity with the Termux line). windowsOut (may be null) gets {window start, value}. */
    static double nightHrv(List<byte[]> recs, long[] ts, int bed, int end, List<double[]> windowsOut) {
        int cap = 4 * (end - bed + 1); double[] t = new double[cap], v = new double[cap]; boolean[] g = new boolean[cap]; int n = 0;
        for (int q = bed; q <= end; q++) {
            byte[] f = recs.get(q); boolean ok = SleepNight.rrGateOk(f); int c = Math.min(R18Codec.u8(f, 23), 4);
            for (int w = 0; w < c; w++) { double x = R18Codec.rr(f, w); if (x > 300 && x < 2000) { t[n] = ts[q] + w * 0.01; v[n] = x; g[n] = ok; n++; } }
        }
        int[] gi = new int[n]; int m = 0; for (int i = 0; i < n; i++) if (g[i]) gi[m++] = i;
        boolean[] keep = new boolean[n]; double[] w11 = new double[11];
        for (int j = 0; j < m; j++) {
            int a = Math.max(0, j - 5), b = Math.min(m, j + 6), k = 0; for (int q = a; q < b; q++) w11[k++] = v[gi[q]];
            Arrays.sort(w11, 0, k); double med = k % 2 == 1 ? w11[k / 2] : 0.5 * (w11[k / 2 - 1] + w11[k / 2]);
            keep[gi[j]] = Math.abs(v[gi[j]] - med) <= HRV_FILTER * med;
        }
        List<Double> vals = new ArrayList<>(); int p = 1, q0 = bed; double[] ad = new double[n];
        for (long a = ts[bed]; a + HRV_WIN_S <= ts[end]; a += HRV_WIN_S) {
            int recN = 0, sleepN = 0; while (q0 <= end && ts[q0] < a) q0++;
            for (int q = q0; q <= end && ts[q] < a + HRV_WIN_S; q++) { recN++; if (R18Codec.state(recs.get(q)) == 2) sleepN++; }
            while (p < n && t[p] < a) p++;
            int k = 0;
            for (int i = p; i < n && t[i] < a + HRV_WIN_S; i++) if (keep[i] && keep[i - 1] && t[i] - t[i - 1] < 2.5) ad[k++] = Math.abs(v[i] - v[i - 1]);
            if (k < HRV_MIN_PAIRS || sleepN < HRV_SLEEP_SHARE * Math.max(1, recN)) continue;
            Arrays.sort(ad, 0, k); double x = GAUSS * (k % 2 == 1 ? ad[k / 2] : 0.5 * (ad[k / 2 - 1] + ad[k / 2]));
            x = Math.sqrt(Math.max(x * x - HRV_NOISE_MS * HRV_NOISE_MS, 0.09 * x * x));          // the strap's own timing floor (10 ms rms in successive differences, cleanest held pulls), never more than 70 % off
            vals.add(x); if (windowsOut != null) windowsOut.add(new double[] {a, x});
        }
        if (vals.size() < HRV_MIN_WINDOWS) return Double.NaN;
        Collections.sort(vals); int s = vals.size(); return s % 2 == 1 ? vals.get(s / 2) : 0.5 * (vals.get(s / 2 - 1) + vals.get(s / 2));
    }

    /** The H10 reference on nightHrv's windows (clock 5 min from bed, band SLEEP in >= 80 % of the window's records). beats {t s, rr ms} in time order. An interval is kept
     *  when 300-2000 ms and within 20 % of the median of the 11 before it (H10Hrv); RMSSD = root mean square of the differences of neighbouring kept intervals under 2.5 s
     *  apart; a window counts with >= 200 kept beats and >= 150 pairs. Night = median of >= 3 windows (NaN otherwise). windowsOut (may be null) gets {window start, value}. */
    static double h10Night(List<byte[]> recs, long[] ts, int bed, int end, List<double[]> beats, List<double[]> windowsOut) {
        int n = beats == null ? 0 : beats.size();
        if (n < H10_MIN_BEATS) return Double.NaN;
        double[] t = new double[n], v = new double[n];
        for (int i = 0; i < n; i++) { t[i] = beats.get(i)[0]; v[i] = beats.get(i)[1]; }
        boolean[] keep = new boolean[n]; double[] w = new double[11];
        for (int j = 0; j < n; j++) {
            int lo = Math.max(0, j - 11), k = 0; double ref;
            if (j - lo >= 5) { for (int q = lo; q < j; q++) w[k++] = v[q]; Arrays.sort(w, 0, k); ref = k % 2 == 1 ? w[k / 2] : 0.5 * (w[k / 2 - 1] + w[k / 2]); } else ref = v[j];
            keep[j] = v[j] > 300 && v[j] < 2000 && Math.abs(v[j] - ref) <= H10_FILTER * ref;
        }
        List<Double> vals = new ArrayList<>(); int p = 0, q0 = bed;
        for (long a = ts[bed]; a + HRV_WIN_S <= ts[end]; a += HRV_WIN_S) {
            int recN = 0, sleepN = 0; while (q0 <= end && ts[q0] < a) q0++;
            for (int q = q0; q <= end && ts[q] < a + HRV_WIN_S; q++) { recN++; if (R18Codec.state(recs.get(q)) == 2) sleepN++; }
            while (p < n && t[p] < a) p++;
            int kept = 0, np = 0; double s = 0;
            for (int i = p; i < n && t[i] < a + HRV_WIN_S; i++) {
                if (!keep[i]) continue;
                kept++;
                if (i > 0 && keep[i - 1] && t[i] - t[i - 1] > 0 && t[i] - t[i - 1] < H10_GAP_S) { double d = v[i] - v[i - 1]; s += d * d; np++; }
            }
            if (kept < H10_MIN_BEATS || np < HRV_MIN_PAIRS || sleepN < HRV_SLEEP_SHARE * Math.max(1, recN)) continue;
            double x = Math.sqrt(s / np);
            vals.add(x); if (windowsOut != null) windowsOut.add(new double[] {a, x});
        }
        if (vals.size() < HRV_MIN_WINDOWS) return Double.NaN;
        return median(vals);
    }

    // 0.141.0 SLEEPPOLISH begin
    /** (G) The 15 Dec sleep audit's CANDIDATE night-HRV rule (INFERRED, POST HOC: chosen after looking at 7 H10 nights; there Spearman 0.96, slope 1.03, MAE 0.56 ms against
     *  the H10, the floor 9.0 ms on every leave-one-night-out fold). NOT USED by any score, screen value or export: one line on this card. Gate-ok intervals are kept when within
     *  CAND_SHARE of the median of the 2 x CAND_HALF + 1 gate-ok intervals around them (BreathEst.localFilter's logic, written here for HRV); a pair = two neighbouring intervals
     *  of the record order (300-2000 ms), both kept, under 2.5 s apart; a window = nightHrv's (5 min from bed, band SLEEP in >= HRV_SLEEP_SHARE of its records, >= HRV_MIN_PAIRS
     *  pairs); its value = sqrt(max(0, RMSSD^2 - CAND_FLOOR_MS^2)) (the optical timing floor taken out); the night = the median of >= HRV_MIN_WINDOWS windows. */
    static final double CAND_SHARE = 0.20, CAND_FLOOR_MS = 9.0;
    static final int CAND_HALF = 5;
    static final String CAND_HOW = "Candidate (not used): a rule the 15 Dec sleep check picked after looking at 7 H10 nights: 5-minute windows mostly asleep, beats within 20 % of their 11 neighbours, "
            + "a 9 ms timing floor taken out, the middle of the windows. It changes no number anywhere else; it needs new H10 nights before it could be used.";

    /** (G) The candidate rule on recs[bed..end] (sorted, one per second); windowsOut (may be null) gets {window start, value}. NaN under HRV_MIN_WINDOWS windows. */
    static double candidate(List<byte[]> recs, long[] ts, int bed, int end, List<double[]> windowsOut) {
        int cap = 4 * (end - bed + 1); double[] t = new double[cap], v = new double[cap]; boolean[] g = new boolean[cap]; int n = 0;
        for (int q = bed; q <= end; q++) {
            byte[] f = recs.get(q); boolean ok = SleepNight.rrGateOk(f); int c = Math.min(R18Codec.u8(f, 23), 4);
            for (int w = 0; w < c; w++) { double x = R18Codec.rr(f, w); if (x > 300 && x < 2000) { t[n] = ts[q] + w * 0.01; v[n] = x; g[n] = ok; n++; } }
        }
        boolean[] keep = candKeep(v, g, n);
        List<Double> vals = new ArrayList<>(); int p = 1, q0 = bed;
        for (long a = ts[bed]; a + HRV_WIN_S <= ts[end]; a += HRV_WIN_S) {
            int recN = 0, sleepN = 0; while (q0 <= end && ts[q0] < a) q0++;
            for (int q = q0; q <= end && ts[q] < a + HRV_WIN_S; q++) { recN++; if (R18Codec.state(recs.get(q)) == 2) sleepN++; }
            while (p < n && t[p] < a) p++;
            int k = 0; double s = 0;
            for (int i = p; i < n && t[i] < a + HRV_WIN_S; i++) if (keep[i] && keep[i - 1] && t[i] - t[i - 1] < 2.5) { double d = v[i] - v[i - 1]; s += d * d; k++; }
            if (k < HRV_MIN_PAIRS || sleepN < HRV_SLEEP_SHARE * Math.max(1, recN)) continue;
            double x = candFloor(Math.sqrt(s / k));
            vals.add(x); if (windowsOut != null) windowsOut.add(new double[] {a, x});
        }
        if (vals.size() < HRV_MIN_WINDOWS) return Double.NaN;
        return median(vals);
    }

    /** (G) keep[i]: interval i (of n, values v) is gate-ok (g[i]) and within CAND_SHARE of the median of the gate-ok intervals j - CAND_HALF .. j + CAND_HALF around it (j = its place
     *  among the gate-ok ones; the upper middle of the sorted values, as BreathEst.localFilter). */
    static boolean[] candKeep(double[] v, boolean[] g, int n) {
        int[] gi = new int[n]; int m = 0; for (int i = 0; i < n; i++) if (g[i]) gi[m++] = i;
        boolean[] keep = new boolean[n]; double[] nb = new double[2 * CAND_HALF + 1];
        for (int j = 0; j < m; j++) {
            int a = Math.max(0, j - CAND_HALF), b = Math.min(m, j + CAND_HALF + 1), k = 0;
            for (int q = a; q < b; q++) nb[k++] = v[gi[q]];
            Arrays.sort(nb, 0, k); double md = nb[k / 2];
            keep[gi[j]] = Math.abs(v[gi[j]] - md) <= CAND_SHARE * md;
        }
        return keep;
    }

    /** (G) A window's RMSSD r (ms) with the optical timing floor taken out in quadrature: sqrt(max(0, r^2 - CAND_FLOOR_MS^2)). */
    static double candFloor(double r) { return Math.sqrt(Math.max(0.0, r * r - CAND_FLOOR_MS * CAND_FLOOR_MS)); }
    // 0.141.0 SLEEPPOLISH end
    /** Share of bed..end (endTs + 1 - bedTs seconds) spanned by neighbouring H10 beats under 2.5 s apart, both inside the night: a dropped link or a strap off the skin is not covered. */
    static double h10Cover(List<double[]> beats, long bedTs, long endTs) {
        if (beats == null || endTs < bedTs) return 0.0;
        double s = 0;
        for (int i = 1; i < beats.size(); i++) {
            double t0 = beats.get(i - 1)[0], t1 = beats.get(i)[0], dt = t1 - t0;
            if (t0 >= bedTs && t1 <= endTs + 1 && dt > 0 && dt < H10_GAP_S) s += dt;
        }
        return Math.min(1.0, s / (endTs + 1 - bedTs));
    }

    /** Beats in time order without exact repeats (the same beat read from two overlapping files). */
    static List<double[]> dedupe(List<double[]> h10) {
        List<double[]> b = new ArrayList<>();
        if (h10 == null) return b;
        double[] last = null;
        for (double[] x : h10) { if (last != null && Math.abs(x[0] - last[0]) < 1e-6 && x[1] == last[1]) continue; b.add(x); last = x; }
        return b;
    }

    static double median(List<Double> v) {
        if (v.isEmpty()) return Double.NaN;
        List<Double> b = new ArrayList<>(v); Collections.sort(b); int n = b.size();
        return n % 2 == 1 ? b.get(n / 2) : 0.5 * (b.get(n / 2 - 1) + b.get(n / 2));
    }

    // ------------------------------------------------------------------ H10 files (H10Hrv.beatsBetween's choice of files, for the cache key)

    /** The number after the last '_' of a file name (seconds; a millisecond stamp is divided by 1000); 0 when there is none. = H10Hrv.stamp. */
    static long stamp(String name) {
        try { int u = name.lastIndexOf('_'), d = name.lastIndexOf('.'); long v = Long.parseLong(name.substring(u + 1, d > u ? d : name.length()).replaceAll("[^0-9]", "")); return v > 100000000000L ? v / 1000L : v; }
        catch (Exception e) { return 0L; }
    }

    /** True for a file H10Hrv.beatsBetween(fromS, toS) reads. */
    static boolean h10FileIn(String name, long modifiedS, long fromS, long toS) {
        long st = stamp(name);
        return name.startsWith("h10_rr_") && name.endsWith(".csv") && modifiedS >= fromS && (st == 0 || st <= toS);
    }

    /** One file into the H10 signature of a night (name, size, time written): a file added, grown or rewritten changes it. */
    static long sigStep(long sig, String name, long length, long modifiedMs) { return ((sig * 31L + name.hashCode()) * 31L + length) * 31L + modifiedMs; }

    // ------------------------------------------------------------------ mg_nights.csv: four columns at the end

    interface Source { Night night(long bedTs, long endTs); }

    /** rmssd_app, rmssd_hrv1, rmssd_h10 (only when the H10 covers >= 80 % of the night), h10_cover (0.00-1.00). Blank when unknown. */
    static String cols(Night n) {
        if (n == null) return ",,,";
        return num(n.app, 1) + "," + num(n.hrv1, 1) + "," + (n.h10Ok() ? num(n.h10, 1) : "") + "," + num(n.cover, 2);
    }

    /** mg_nights.csv with EXPORT_HEADER added at the END of the header and cols(night) at the end of each row; the night is found by its bed_unix and wake_unix
     *  columns (by name). Every other byte is unchanged. A header without those columns: the text is returned as it is. */
    static String withColumns(String csv, Source src) {
        if (csv == null || csv.isEmpty()) return csv;
        String[] lines = csv.split("\n", -1);
        List<String> h = Arrays.asList(lines[0].split(",", -1));
        int ib = h.indexOf("bed_unix"), ie = h.indexOf("wake_unix");
        if (ib < 0 || ie < 0) return csv;
        StringBuilder b = new StringBuilder(csv.length() + 32 * lines.length);
        for (int i = 0; i < lines.length; i++) {
            String ln = lines[i];
            if (i == 0) b.append(ln).append(',').append(EXPORT_HEADER);
            else if (ln.isEmpty()) b.append(ln);
            else {
                String[] p = ln.split(",", -1); Night nt = null;
                try { if (p.length > Math.max(ib, ie)) nt = src.night(Long.parseLong(p[ib].trim()), Long.parseLong(p[ie].trim())); } catch (Throwable ignored) { }
                b.append(ln).append(',').append(cols(nt));
            }
            if (i < lines.length - 1) b.append('\n');
        }
        return b.toString();
    }

    static String num(double v, int dec) { return Double.isNaN(v) || Double.isInfinite(v) ? "" : String.format(Locale.US, "%." + dec + "f", v); }

    // ------------------------------------------------------------------ cache line (tab separated; the phone keeps one per night)

    /** key = {cluster start, cluster end, cluster sleep seconds, records in the cluster window} (zeros when the night came from the export), sig = H10 signature. */
    static String line(long[] key, long sig, Night n) {
        StringBuilder b = new StringBuilder().append(RULE);
        for (int i = 0; i < 4; i++) b.append('\t').append(key == null ? 0L : key[i]);
        b.append('\t').append(n.bedTs).append('\t').append(n.endTs).append('\t').append(n.recs).append('\t').append(sig);
        // was: double[] d = {n.app, n.hrv1, n.hrv1Windows, n.h10, n.h10Windows, n.h10Beats, n.cover, n.same, n.hrv1Same, n.h10Same};      // 0.141.0 SLEEPPOLISH (was)
        double[] d = {n.app, n.hrv1, n.hrv1Windows, n.h10, n.h10Windows, n.h10Beats, n.cover, n.same, n.hrv1Same, n.h10Same, n.cand, n.candWindows};      // 0.141.0 SLEEPPOLISH (G)
        for (double x : d) b.append('\t').append(x);
        return b.toString();
    }

    /** Fields of a cache line of this RULE: {key[4], bed, end, recs, sig} as longs in k (length 8); the night as stored. null for another version or a bad line. */
    static Night parse(String ln, long[] k) {
        try {
            String[] p = ln.split("\t", -1);
            // was: if (p.length != 19 || Integer.parseInt(p[0]) != RULE) return null;      // 0.141.0 SLEEPPOLISH (was)
            if (p.length != 21 || Integer.parseInt(p[0]) != RULE) return null;      // 0.141.0 SLEEPPOLISH (G)
            for (int i = 0; i < 8; i++) k[i] = Long.parseLong(p[i + 1]);
            Night n = new Night(); n.bedTs = k[4]; n.endTs = k[5]; n.recs = (int) k[6];
            n.app = Double.parseDouble(p[9]); n.hrv1 = Double.parseDouble(p[10]); n.hrv1Windows = (int) Double.parseDouble(p[11]);
            n.h10 = Double.parseDouble(p[12]); n.h10Windows = (int) Double.parseDouble(p[13]); n.h10Beats = (int) Double.parseDouble(p[14]);
            n.cover = Double.parseDouble(p[15]); n.same = (int) Double.parseDouble(p[16]); n.hrv1Same = Double.parseDouble(p[17]); n.h10Same = Double.parseDouble(p[18]);
            n.cand = Double.parseDouble(p[19]); n.candWindows = (int) Double.parseDouble(p[20]);      // 0.141.0 SLEEPPOLISH (G)
            return n;
        } catch (Throwable t) { return null; }
    }

    // ------------------------------------------------------------------ the card's text

    static final String HOW = "Measurement only: recovery, Trends and every HRV number elsewhere are unchanged.\n"
            // was: + "To check a night: You > Tools and research screens > Day logger and export > START H10 RECORDING at bedtime (H10 on, electrodes wet; R-R beats are saved all night). "      // 0.153.0 BELT (was)
            + "To check a night: Today > Chest belt (H10) > START at bedtime (H10 on, electrodes wet; R-R beats are saved all night). "      // 0.153.0 BELT
            + "Stop it after you get up, tap Sync now, then come back here.";

    /** nights newest first. */
    static String cardText(List<Night> nights, TimeZone tz) {
        StringBuilder b = new StringBuilder();
        if (nights == null || nights.isEmpty()) return "No nights in the day log yet.\n\n" + HOW;
        int nOk = 0, nA = 0, nH = 0; double sA = 0, aA = 0, sH = 0, aH = 0;
        for (Night n : nights) {
            if (!n.h10Ok()) continue;
            nOk++;
            double e = n.errApp(); if (!Double.isNaN(e)) { nA++; sA += e; aA += Math.abs(e); }
            e = n.errHrv1(); if (!Double.isNaN(e)) { nH++; sH += e; aH += Math.abs(e); }
        }
        b.append("RMSSD in ms. Nights with the H10 over 80 % of the night: ").append(nOk).append(" of ").append(nights.size()).append('\n');
        if (nOk > 0) {
            b.append("Against the H10, mean error (mean size): app ").append(nA > 0 ? sgn(sA / nA) + " (" + num(aA / nA, 1) + ")" : "-")
                    .append(" · HRV1 ").append(nH > 0 ? sgn(sH / nH) + " (" + num(aH / nH, 1) + ")" : "-").append('\n');
        }
        SimpleDateFormat d = new SimpleDateFormat("EEE d MMM, HH:mm", Locale.UK), hm = new SimpleDateFormat("HH:mm", Locale.UK);
        d.setTimeZone(tz); hm.setTimeZone(tz);
        for (Night n : nights) {
            b.append('\n').append(d.format(new Date(n.bedTs * 1000L))).append('-').append(hm.format(new Date(n.endTs * 1000L))).append('\n');
            b.append("  app ").append(val(n.app)).append(" · HRV1 ").append(val(n.hrv1)).append(" (").append(n.hrv1Windows).append(" windows)");
            if (n.h10Ok()) {
                b.append(" · H10 ").append(num(n.h10, 1)).append(" (").append(n.h10Windows).append(" windows, ").append(Math.round(100 * n.cover)).append(" % of the night)\n");
                b.append("  error: app ").append(err(n.app, n.h10)).append(" · HRV1 ").append(err(n.hrv1, n.h10));
                if (n.same > 0) b.append(" · same ").append(n.same).append(" windows: HRV1 ").append(num(n.hrv1Same, 1)).append(", H10 ").append(num(n.h10Same, 1));
            } else if (n.cover > 0) {
                b.append("\n  H10 ").append(Math.round(100 * n.cover)).append(" % of the night").append(n.cover >= H10_COVER_MIN ? " but under 3 asleep windows" : " (needs 80 %)");
            } else b.append("\n  no H10 that night");
            b.append("\n  candidate (not used) ").append(val(n.cand)).append(" (").append(n.candWindows).append(" windows)").append(n.h10Ok() ? " \u00b7 app " + val(n.app) + " \u00b7 H10 " + num(n.h10, 1) + " \u00b7 error " + err(n.cand, n.h10) : "");      // 0.141.0 SLEEPPOLISH (G): one line a night
            b.append('\n');
        }
        // was: b.append('\n').append(HOW);      // 0.141.0 SLEEPPOLISH (was)
        b.append('\n').append(HOW).append('\n').append(CAND_HOW);      // 0.141.0 SLEEPPOLISH (G)
        return b.toString();
    }

    private static String val(double v) { return Double.isNaN(v) ? "-" : num(v, 1); }
    private static String sgn(double v) { return (v >= 0 ? "+" : "") + num(v, 1); }
    private static String err(double x, double ref) { return Double.isNaN(x) || Double.isNaN(ref) || ref <= 0 ? "-" : sgn(x - ref) + " (" + String.format(Locale.US, "%+.0f", 100.0 * (x - ref) / ref) + " %)"; }
}
