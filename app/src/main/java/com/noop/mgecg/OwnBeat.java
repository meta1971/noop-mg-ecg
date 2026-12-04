package com.noop.mgecg;

// FILE VERSION 0.101.0 (29 Nov 2026): NEW. Your usual heartbeat. Every report now carries its averaged beat as a small meta tag (ecg-beat: 4 ms steps from 400 ms before R, in microvolts, the PR level taken as zero, at the scale
// named in ecg-uv). This class writes and reads that tag, builds YOUR usual beat as the point-by-point median of your earlier readings, and says how far a newer beat sits from it. Nothing is compared with a population.
// Pure Java (no Android classes), so it is tested off the phone. Single lead, informal, not a diagnosis.

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

final class OwnBeat {
    private OwnBeat() {}

    /** The grid every beat is put on for comparison: -300 to +600 ms from the R peak, 4 ms apart. */
    static final double G0 = -300.0, G1 = 600.0, GSTEP = 4.0;
    static final int GN = (int) Math.round((G1 - G0) / GSTEP) + 1;
    static final int MIN_BASE = 5, MAX_BASE = 12;

    static final class Beat { double step, start; double[] v; }

    // ------------------------------------------------------------------ the tag
    /** avg: averaged beat in microvolts, dtMs apart, R at index rIdx. Returns the tag content or "-" when there is nothing usable. */
    static String tag(double[] avg, int rIdx, double dtMs) {
        if (avg == null || avg.length < 100 || dtMs <= 0 || rIdx < 100 || rIdx >= avg.length) return "-";
        int dec = (int) Math.max(1, Math.round(GSTEP / dtMs)); double step = dec * dtMs;
        int first = rIdx % dec, k0 = (rIdx - first) / dec;      // keeps R on the stored grid
        int a = Math.max(0, rIdx - (int) Math.round(200.0 / dtMs)), b = Math.max(a + 1, rIdx - (int) Math.round(120.0 / dtMs));
        double[] seg = Arrays.copyOfRange(avg, a, Math.min(avg.length, b)); Arrays.sort(seg); double base = seg.length == 0 ? 0 : seg[seg.length / 2];
        StringBuilder sb = new StringBuilder(); sb.append((int) Math.round(step)).append(',').append((int) Math.round(-k0 * step));
        for (int i = first; i < avg.length; i += dec) { double v = avg[i] - base; if (Double.isNaN(v)) return "-"; sb.append(',').append(Math.round(v)); }
        return sb.toString();
    }

    static Beat parse(String content) {
        if (content == null || content.length() < 20 || content.equals("-")) return null;
        try {
            String[] p = content.split(","); if (p.length < 60) return null;
            Beat b = new Beat(); b.step = Double.parseDouble(p[0]); b.start = Double.parseDouble(p[1]);
            if (!(b.step >= 1.0 && b.step <= 20.0)) return null;
            b.v = new double[p.length - 2]; for (int i = 2; i < p.length; i++) b.v[i - 2] = Double.parseDouble(p[i]);
            return b;
        } catch (NumberFormatException e) { return null; }
    }

    /** The beat on the comparison grid at the scale in use now: factor = scale now / scale of the reading. */
    static double[] toGrid(Beat b, double factor) {
        if (b == null) return null;
        double[] g = new double[GN];
        for (int i = 0; i < GN; i++) {
            double t = G0 + i * GSTEP, x = (t - b.start) / b.step; int j = (int) Math.floor(x);
            if (j < 0 || j + 1 >= b.v.length) { g[i] = Double.NaN; continue; }
            double f = x - j; g[i] = (b.v[j] * (1 - f) + b.v[j + 1] * f) * factor;
        }
        return g;
    }

    // ------------------------------------------------------------------ your usual beat
    /** Point-by-point median over the beats, NaN where fewer than half of them have a value. */
    static double[] median(List<double[]> beats) {
        double[] m = new double[GN]; int n = beats.size();
        for (int i = 0; i < GN; i++) {
            double[] c = new double[n]; int k = 0; for (double[] b : beats) if (!Double.isNaN(b[i])) c[k++] = b[i];
            if (k * 2 < n || k == 0) { m[i] = Double.NaN; continue; }
            double[] u = Arrays.copyOf(c, k); Arrays.sort(u); m[i] = k % 2 == 1 ? u[k / 2] : (u[k / 2 - 1] + u[k / 2]) / 2.0;
        }
        return m;
    }

    static final class Cmp {
        double rToday = Double.NaN, rUsual = Double.NaN;          // R height, uV
        double qrsPct = Double.NaN, sttPct = Double.NaN, allPct = Double.NaN;     // rms difference as a share of the usual beat's own size in that stretch
        double tToday = Double.NaN, tUsual = Double.NaN;          // T peak (largest value 120 to 450 ms after R), uV
        double stToday = Double.NaN, stUsual = Double.NaN;        // level 60 ms after the J point taken as 100 ms after R, uV
        int nBase;
    }

    private static int ix(double ms) { return (int) Math.round((ms - G0) / GSTEP); }

    private static double rms(double[] a, double[] b, double t0, double t1, boolean diff) {
        double s = 0; int n = 0;
        for (int i = Math.max(0, ix(t0)); i <= Math.min(GN - 1, ix(t1)); i++) { if (Double.isNaN(a[i]) || Double.isNaN(b[i])) continue; double d = diff ? a[i] - b[i] : b[i]; s += d * d; n++; }
        return n < 5 ? Double.NaN : Math.sqrt(s / n);
    }

    private static double peak(double[] a, double t0, double t1, boolean abs) {
        double best = Double.NaN;
        for (int i = Math.max(0, ix(t0)); i <= Math.min(GN - 1, ix(t1)); i++) { double v = a[i]; if (Double.isNaN(v)) continue; if (Double.isNaN(best) || (abs ? Math.abs(v) > Math.abs(best) : v > best)) best = v; }
        return best;
    }

    static Cmp compare(double[] today, double[] usual, int nBase) {
        Cmp c = new Cmp(); c.nBase = nBase;
        if (today == null || usual == null) return c;
        c.rToday = peak(today, -40, 40, false); c.rUsual = peak(usual, -40, 40, false);
        c.tToday = peak(today, 120, 450, true); c.tUsual = peak(usual, 120, 450, true);
        c.stToday = at(today, 160.0); c.stUsual = at(usual, 160.0);
        double q = rms(today, usual, -40, 80, true), qb = rms(today, usual, -40, 80, false); c.qrsPct = qb > 0 ? 100.0 * q / qb : Double.NaN;
        double s = rms(today, usual, 80, 600, true), sb = rms(today, usual, 80, 600, false); c.sttPct = sb > 0 ? 100.0 * s / sb : Double.NaN;
        double a = rms(today, usual, -300, 600, true), ab = rms(today, usual, -300, 600, false); c.allPct = ab > 0 ? 100.0 * a / ab : Double.NaN;
        return c;
    }

    private static double at(double[] a, double ms) { int i = ix(ms); return i >= 0 && i < GN ? a[i] : Double.NaN; }

    static String say(Cmp c) {
        if (c == null || Double.isNaN(c.allPct)) return "Not enough earlier beats to build your usual beat yet.";
        String how = c.allPct < 15 ? "very close to" : c.allPct < 30 ? "close to" : c.allPct < 50 ? "somewhat different from" : "clearly different from";
        StringBuilder b = new StringBuilder(String.format(Locale.UK, "The newest beat is %s your usual beat (difference %.0f %% overall: %.0f %% in the QRS, %.0f %% in the ST and T stretch; your usual is the median of %d earlier readings).", how, c.allPct, c.qrsPct, c.sttPct, c.nBase));
        if (!Double.isNaN(c.rToday) && !Double.isNaN(c.rUsual) && c.rUsual > 0) b.append(String.format(Locale.UK, " R height %.0f against %.0f µV.", c.rToday, c.rUsual));
        if (!Double.isNaN(c.tToday) && !Double.isNaN(c.tUsual)) b.append(String.format(Locale.UK, " T peak %+.0f against %+.0f µV.", c.tToday, c.tUsual));
        b.append(" A different electrode place or a different time of day changes the shape too; compare readings made the same way.");
        return b.toString();
    }

    // ------------------------------------------------------------------ files
    /** The first max bytes of a report (its head holds the meta tags). */
    static String readHead(File f, int max) {
        try {
            java.io.FileInputStream in = new java.io.FileInputStream(f);
            try { byte[] b = new byte[(int) Math.min(max, f.length())]; int o = 0, k; while (o < b.length && (k = in.read(b, o, b.length - o)) > 0) o += k; return new String(b, 0, o, "UTF-8"); } finally { in.close(); }
        } catch (Exception e) { return ""; }
    }

    static double num(String s) {
        if (s == null || s.equals("-")) return Double.NaN;
        try { return Double.parseDouble(s.trim()); } catch (NumberFormatException e) { return Double.NaN; }
    }

    /** Builds YOUR usual beat from the newest MAX_BASE readings before the last one that have a beat tag. beats = {grid beat per reading, oldest first}. Returns {usual, newest} or null with fewer than MIN_BASE earlier. */
    static double[][] usualAndNewest(List<double[]> beatsOldestFirst) {
        int n = beatsOldestFirst.size(); if (n < MIN_BASE + 1) return null;
        List<double[]> base = new ArrayList<double[]>(beatsOldestFirst.subList(Math.max(0, n - 1 - MAX_BASE), n - 1));
        return new double[][] { median(base), beatsOldestFirst.get(n - 1) };
    }

    /** Everything the one-page PDF needs from the earlier readings of the same folder. */
    static final class Hist { double[] usual, q1, q3; int n; double[] qt = new double[0], rr = new double[0]; }

    /** 0.101.0: from the report heads in dir: the usual beat (median of the newest MAX_BASE usable readings before `before`, each re-based to the scale in use, plus the middle half at every point) and the QT/RR pairs of all of them.
     *  Reports without the tags (not yet back-filled) are skipped. usual is null with fewer than MIN_BASE readings. */
    static Hist history(File dir, long before, double uvNow) {
        Hist h = new Hist(); File[] fs = dir == null ? null : dir.listFiles(); if (fs == null) return h;
        List<long[]> order = new ArrayList<long[]>(); List<File> files = new ArrayList<File>();
        for (File f : fs) { String n = f.getName(); if (!n.startsWith("ecg_report_") || !n.endsWith(".html")) continue; long u = 0; try { String d = n.replaceAll("[^0-9]", ""); u = Long.parseLong(d.length() > 10 ? d.substring(0, 10) : d); } catch (Exception e) { continue; } if (u >= before) continue; order.add(new long[] { u, files.size() }); files.add(f); }
        java.util.Collections.sort(order, new java.util.Comparator<long[]>() { @Override public int compare(long[] a, long[] b) { return a[0] < b[0] ? -1 : a[0] > b[0] ? 1 : 0; } });
        List<double[]> grids = new ArrayList<double[]>(); List<Double> qs = new ArrayList<Double>(), rs = new ArrayList<Double>();
        for (long[] o : order) {
            String head = readHead(files.get((int) o[1]), 9000); String g = OwnRange.meta(head, "ecg-grade"); if (g == null || g.equals("D") || g.equals("-")) continue;
            double q = num(OwnRange.meta(head, "ecg-qt")), r = num(OwnRange.meta(head, "ecg-rr"));
            String qm = OwnRange.meta(head, "ecg-qtm"); if (qm == null || qm.equals("-")) qm = W1Port.METHOD_TAG_0108;      // 0.109.0 (X7b-3): the personal QT-RR line never mixes QT methods
            if (!Double.isNaN(q) && !Double.isNaN(r) && qm.equals(EcgIntervals.W1_QT ? W1Port.METHOD_TAG : W1Port.METHOD_TAG_0108)) { qs.add(q); rs.add(r); }
            Beat b = parse(OwnRange.meta(head, "ecg-beat")); if (b == null) continue; double uv = num(OwnRange.meta(head, "ecg-uv")); double[] gr = toGrid(b, Double.isNaN(uv) || uv <= 0 ? 1.0 : uvNow / uv); if (gr != null) grids.add(gr);
        }
        h.qt = new double[qs.size()]; h.rr = new double[qs.size()]; for (int i = 0; i < qs.size(); i++) { h.qt[i] = qs.get(i); h.rr[i] = rs.get(i); }
        if (grids.size() >= MIN_BASE) {
            List<double[]> base = new ArrayList<double[]>(grids.subList(Math.max(0, grids.size() - MAX_BASE), grids.size())); h.n = base.size(); h.usual = median(base); h.q1 = new double[GN]; h.q3 = new double[GN];
            for (int i = 0; i < GN; i++) { double[] col = new double[base.size()]; int k = 0; for (double[] b : base) if (!Double.isNaN(b[i])) col[k++] = b[i]; if (k < 4) { h.q1[i] = Double.NaN; h.q3[i] = Double.NaN; continue; } double[] u = java.util.Arrays.copyOf(col, k); java.util.Arrays.sort(u); h.q1[i] = u[(int) Math.floor(0.25 * (k - 1))]; h.q3[i] = u[(int) Math.ceil(0.75 * (k - 1))]; }
        }
        return h;
    }
}
