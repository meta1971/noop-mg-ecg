package com.noop.mgecg;

// FILE VERSION 0.151.1 (23 Dec 2026): (TRUTH) NEW. Three facts worked out from the stored nights, in place of dated numbers in the HRV page's text: the pulse early in the night against 3 to 4 hours in,
//   HRV in the last 2 hours against the first 2, and the usual wake time on Monday to Friday and at weekends. A line exists only with enough nights and when it holds on at least 70 % of them,
//   in the older half and in the newer half of the nights each (the two pulse / HRV lines), so that one good month cannot make a fact.
//   Pure Java, no Android (NightFactsLine reads the day log and draws). Estimates from the strap, against his own nights only.

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

final class NightFacts {
    private NightFacts() {}

    /** Bump when measure() changes: every kept night is then worked out again. */
    static final int RULE = 1;
    static final int MIN_NIGHTS = 14, MIN_EACH = 5, MAX_NIGHTS = 90;
    static final double HOLDS = 0.70;
    static final long H = 3600L;
    /** A fact needs a night this long from first sleep to waking; HRV needs more, so that its two spans never touch. */
    static final long MIN_SPAN_S = 4 * H, MIN_SPAN_HRV_S = 5 * H;
    /** The least seconds of heart rate in the first 30 minutes and in the hour from 3 to 4 hours in, and the least 5-minute windows with HRV in each 2-hour span. */
    static final int MIN_EARLY_S = 900, MIN_LATE_S = 1200, MIN_WINS = 6;
    /** Smallest differences worth a line: 1 bpm, 5 % of HRV, 15 minutes. */
    static final double MIN_BPM = 1.0, MIN_RATIO = 1.05, MIN_WAKE_MIN = 15.0;

    /** One stored night: first sleep, last sleep second, whether part of it is missing. nRec = the records the stored row was made with. */
    static final class Night {
        long bed, first, end, nRec; boolean partial;
        Night(long bed, long first, long end, boolean partial, long nRec) { this.bed = bed; this.first = first; this.end = end; this.partial = partial; this.nRec = nRec; }
    }

    /** What one night gives: heart rate (bpm) in the first 30 minutes and from 3 to 4 hours in, HRV (ms) over the first and last 2 hours; NaN = not enough to say. */
    static final class Vals { double hr0 = Double.NaN, hr3 = Double.NaN, hrv0 = Double.NaN, hrv1 = Double.NaN; }

    /** The nights that count, oldest first: whole, at least MIN_SPAN_S long, one per night (of two that overlap, an old row and its replacement, the longer), the newest MAX_NIGHTS. */
    static List<Night> usable(List<Night> all) {
        List<Night> s = new ArrayList<Night>();
        if (all != null) for (Night n : all) if (n != null && !n.partial && n.first > 0 && n.end - n.first >= MIN_SPAN_S) s.add(n);
        Collections.sort(s, new Comparator<Night>() { @Override public int compare(Night a, Night b) { return Long.compare(a.first, b.first); } });
        List<Night> out = new ArrayList<Night>();
        for (Night n : s) {
            Night p = out.isEmpty() ? null : out.get(out.size() - 1);
            if (p != null && n.first <= p.end) { if (n.end - n.first > p.end - p.first) out.set(out.size() - 1, n); } else out.add(n);
        }
        return out.size() > MAX_NIGHTS ? new ArrayList<Night>(out.subList(out.size() - MAX_NIGHTS, out.size())) : out;
    }

    /** One night from its records (R18, any order kept as read: by time). Heart rate only while the pulse lock holds; HRV = the median
     *  of the 5-minute windows of each span (one bad stretch cannot make the figure), each window by the night value's own rule (SleepNight.rmssdSpan: gated intervals, 5 % keep share, over 100 differences). */
    static Vals measure(List<byte[]> recs, long first, long end) {
        Vals v = new Vals();
        if (recs == null || end - first < MIN_SPAN_S) return v;
        double[] a = new double[1800], b = new double[3600]; int na = 0, nb = 0;
        List<double[]> rr = new ArrayList<double[]>(); long last = Long.MIN_VALUE;
        for (byte[] f : recs) {
            if (!R18Codec.isR18(f)) continue;
            long t = R18Codec.ts(f); if (t <= last || t < first || t > end) continue; last = t;
            boolean asleep = R18Codec.state(f) == 2;
            int h = R18Codec.hr(f);
            if (h > 0 && R18Codec.u8(f, 108) != 0x80) {
                if (t < first + 1800L) a[na++] = h;      // every second: the quiet minutes counted at sleep start are not in the strap's own sleep state yet
                else if (asleep && t >= first + 3 * H && t < first + 4 * H) b[nb++] = h;
            }
            if (asleep && end - first >= MIN_SPAN_HRV_S && (t < first + 2 * H || t > end - 2 * H) && SleepNight.rrGateOk(f)) {
                int c = Math.min(R18Codec.u8(f, 23), 4);
                for (int w = 0; w < c; w++) { double x = R18Codec.rr(f, w); if (x > 300 && x < 2000) rr.add(new double[] {t + w * 0.01, x}); }
            }
        }
        if (na >= MIN_EARLY_S && nb >= MIN_LATE_S) { v.hr0 = median(a, na); v.hr3 = median(b, nb); }
        double x = windows(rr, first), y = windows(rr, end - 2 * H + 1);
        if (x > 0 && y > 0) { v.hrv0 = x; v.hrv1 = y; }
        return v;
    }

    private static double windows(List<double[]> rr, long from) {
        List<Double> o = new ArrayList<Double>();
        for (long s = from; s < from + 2 * H; s += 300L) { double x = SleepNight.rmssdSpan(rr, s, s + 300L); if (x > 0) o.add(x); }
        return o.size() < MIN_WINS ? Double.NaN : median(o);
    }

    /** Holds = at least 70 % of the nights go the same way as the median, in the older half and in the newer half each (d: one signed difference a night, oldest first). */
    static boolean bothHalves(List<Double> d, boolean up) {
        int n = d.size(), h = n / 2;
        return share(d.subList(0, h), up) >= HOLDS && share(d.subList(h, n), up) >= HOLDS;
    }
    private static double share(List<Double> d, boolean up) { int k = 0; for (double x : d) if (up ? x > 0 : x < 0) k++; return d.isEmpty() ? 0 : k / (double) d.size(); }

    /** (a) The pulse line, or null. */
    static String pulse(List<Vals> all) {
        List<Double> d = new ArrayList<Double>(); int up = 0, down = 0;
        if (all != null) for (Vals v : all) { double x = v.hr3 - v.hr0; if (Double.isNaN(x)) continue; d.add(x); if (x > 0) up++; else if (x < 0) down++; }
        int n = d.size(), k = Math.max(up, down); double m = median(d);
        if (n < MIN_NIGHTS || k < HOLDS * n || Math.abs(m) < MIN_BPM || m > 0 != up > down || !bothHalves(d, m > 0)) return null;
        return String.format(Locale.UK, "PULSE. From 3 to 4 hours into the night your pulse is usually about %.0f bpm %s than in your first 30 minutes asleep: on %d of %d nights it was %s. Strap estimate.",
                Math.abs(m), m > 0 ? "higher" : "lower", k, n, m > 0 ? "higher" : "lower");
    }

    private static List<Double> logs(List<Double> d) { List<Double> o = new ArrayList<Double>(); for (double x : d) o.add(Math.log(x)); return o; }
    /** (b) The HRV line, or null. The ratio is the median of the nights' own ratios. */
    static String hrv(List<Vals> all) {
        List<Double> d = new ArrayList<Double>(); int up = 0, down = 0;
        if (all != null) for (Vals v : all) { double x = v.hrv1 / v.hrv0; if (Double.isNaN(x) || Double.isInfinite(x)) continue; d.add(x); if (x > 1) up++; else if (x < 1) down++; }
        int n = d.size(), k = Math.max(up, down); double m = median(d);
        if (n < MIN_NIGHTS || k < HOLDS * n || Math.max(m, 1 / m) < MIN_RATIO || m > 1 != up > down || !bothHalves(logs(d), m > 1)) return null;
        return String.format(Locale.UK, "HRV. In the last 2 hours of the night it is usually about %.1f times what it was in the first 2 hours: on %d of %d nights it was %s. Strap estimate.", m, k, n, m > 1 ? "higher" : "lower");
    }

    /** (c) {usual wake Monday to Friday, usual wake at weekends (minutes after local midnight), mornings Monday to Friday, weekend mornings}, or null: under MIN_EACH of a kind, under MIN_NIGHTS in all, under
     *  15 minutes apart, or it does not hold: 70 % of the weekend mornings past the usual Monday to Friday time and 70 % of the Monday to Friday mornings short of the usual weekend time (or both the other way). */
    static double[] wake(List<Night> nights, TimeZone tz) {
        List<Double> w = new ArrayList<Double>(), e = new ArrayList<Double>(); Calendar c = Calendar.getInstance(tz, Locale.UK);
        if (nights != null) for (Night n : nights) {
            c.setTimeInMillis(n.end * 1000L); int d = c.get(Calendar.DAY_OF_WEEK);
            (d == Calendar.SATURDAY || d == Calendar.SUNDAY ? e : w).add(60.0 * c.get(Calendar.HOUR_OF_DAY) + c.get(Calendar.MINUTE));
        }
        if (w.size() < MIN_EACH || e.size() < MIN_EACH || w.size() + e.size() < MIN_NIGHTS) return null;
        double mw = median(w), me = median(e); int s = me > mw ? 1 : -1, kw = 0, ke = 0;
        if (Math.abs(me - mw) < MIN_WAKE_MIN) return null;
        for (double x : e) if (s * (x - mw) > 0) ke++;
        for (double x : w) if (s * (me - x) > 0) kw++;
        return ke < HOLDS * e.size() || kw < HOLDS * w.size() ? null : new double[] {mw, me, w.size(), e.size()};
    }
    static String wakeText(double[] w) {
        return w == null ? null : String.format(Locale.UK, "You usually wake about %s on Monday to Friday and about %s at weekends (%d and %d mornings).", clock(w[0]), clock(w[1]), (int) w[2], (int) w[3]);
    }
    static String clock(double min) { int t = (int) Math.round(min); return String.format(Locale.UK, "%02d:%02d", t / 60 % 24, t % 60); }

    /** What a kept night was made from: the rule, its span, the records of its stored row and its newest record. Another value = work it out again. */
    static String sign(Night n, long newest) { return RULE + "," + n.first + "," + n.end + "," + n.nRec + "," + newest; }
    static String keep(String sign, Vals v) { return sign + ";" + v.hr0 + ";" + v.hr3 + ";" + v.hrv0 + ";" + v.hrv1; }
    /** The kept values, or null when there are none, they were made from something else, or they cannot be read. */
    static Vals kept(String s, String sign) {
        if (s == null) return null;
        String[] p = s.split(";"); if (p.length != 5 || !p[0].equals(sign)) return null;
        try { Vals v = new Vals(); v.hr0 = Double.parseDouble(p[1]); v.hr3 = Double.parseDouble(p[2]); v.hrv0 = Double.parseDouble(p[3]); v.hrv1 = Double.parseDouble(p[4]); return v; } catch (NumberFormatException x) { return null; }
    }

    static double median(List<Double> v) { double[] a = new double[v.size()]; for (int i = 0; i < a.length; i++) a[i] = v.get(i); return median(a, a.length); }
    private static double median(double[] v, int n) { if (n == 0) return Double.NaN; double[] a = Arrays.copyOf(v, n); Arrays.sort(a); return n % 2 == 1 ? a[n / 2] : 0.5 * (a[n / 2 - 1] + a[n / 2]); }
}
