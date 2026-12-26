package com.noop.mgecg;

// FILE VERSION 0.155.0 (25 Dec 2026): (LIGHTBODY) NEW. What the light pages 'Your stride', 'Where the heat went', 'Work and rest', 'The thump' and 'Which side' show, one JSON object a page.
//   Pure Java (no Android; tested in Build155NTest). LightBodyRead reads the files and the day log and calls this off the UI thread. Nothing is stored by this class.
//   YOUR STRIDE: the longest unbroken walk in the strap's motion frames (R21, 100 samples a second) of one day: turning speed 0.4 to 3 Hz, a swing = a peak of 40 degrees a second or more, swings 0.7 to 1.6 s apart.
//     A stride = the main axis (under 8 Hz) from 0.25 s before one swing for one typical stride. LIKENESS = correlation with the middle (median) stride; under 0.8 it is not taken for a walk.
//   WHERE THE HEAT WENT: 5-minute means of the strap's skin temperature (28 to 42 degrees: a strap that is off soon reads less); the first hour in bed against the third.
//   WORK AND REST: of each second at a heart rate of 38 to 190 the share QT / R-R, QT from the rule fitted on the phone (LightQt); a day counts with 95 % of its seconds or more.
//   THE THUMP, WHICH SIDE: the chest belt's ECG and acceleration laid on the main spike over one night (Fold). The belt's own clock: a frame's last sample carries the frame's stamp, the samples between two stamps are
//     spread evenly (right for files written before and after H10STAMP). About 25 samples a second, at another place in every beat: a local line with an 8 ms weight over all beats gives 5 ms steps. A beat counts when
//     the gaps around it are regular (within 20 %) and the chest moved under 30 mg around it. The lying side of a beat is that of its minute (NightChest, ChestAcc). The two halves (groups of ten beats) give the noise.

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

final class LightBody {
    private LightBody() {}

    static final int RULE = 1;                       // raise when a number can change: kept pages are then worked out again
    static final String NO_STRIDE = "This lights up after a walk with 'Record my movements' (on Today) running, a minute or more without a stop. The ankle strap joins after Export everything.";
    static final String NO_HEAT = "This lights up after a night with the strap on, once its records are on the phone.";
    static final String NO_WORK = "This lights up after three whole days with the strap on. A day counts when the strap logged 95 of every 100 seconds.";
    static final String NO_THUMP = "This lights up after a night with the chest belt (H10) on. Start the belt on Today before you go to bed.";
    static final String NO_SIDE = "This lights up after a night with the chest belt (H10) on. Walk about for a minute with it on before bed, so it learns which way is up.";

    static String nightOf(long bed, long end, TimeZone tz) {
        String d0 = LightLeads.fmt(bed * 1000L, tz, "d MMMM"), d1 = LightLeads.fmt(end * 1000L, tz, "d MMMM"); if (d0.equals(d1)) return "Night of " + d0;
        return "Night of " + (LightLeads.fmt(bed * 1000L, tz, "MMMM").equals(LightLeads.fmt(end * 1000L, tz, "MMMM")) ? LightLeads.fmt(bed * 1000L, tz, "d") : d0) + " to " + d1;
    }
    /** "a", "a and b", "a, b and c". */
    static String list(List<String> l) { StringBuilder b = new StringBuilder(); for (int i = 0; i < l.size(); i++) b.append(i == 0 ? "" : i == l.size() - 1 ? " and " : ", ").append(l.get(i)); return b.toString(); }
    static String f1(double v) { return String.format(Locale.UK, "%.1f", v); }
    static String cap(String s) { return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1); }

    // ------------------------------------------------------------------ your stride
    static final int MAX_FRAMES = 3 * 3600, PIECE = 1200, MIN_STRIDES = 30, ROWS = 60, COLS = 37; static final double SWING = 40, NEAR = 0.70, FAR = 1.60, ALIKE = 0.8, ODD = 0.95;
    /** The motion frames of one day, time order; at most three hours. */
    static final class Motion {
        double[] at = new double[600]; short[] g = new short[600 * 300]; int n;      // at = the frame's stamp (its last sample), g = x, y, z of the turning speed
        void add(byte[] f) {
            if (f.length != 1244 || (f[9] & 0xFF) != 21 || n >= MAX_FRAMES) return; double t = R18Codec.u32(f, 15) + R18Codec.u16(f, 19) / 32768.0; if (n > 0 && t <= at[n - 1] + 0.5) return;
            if (n == at.length) { at = Arrays.copyOf(at, Math.min(MAX_FRAMES, 2 * n)); g = Arrays.copyOf(g, at.length * 300); }
            at[n] = t; for (int k = 0; k < 100; k++) for (int c = 0; c < 3; c++) { int v = R18Codec.i16(f, 640 + 200 * c + 2 * k); g[(n * 100 + k) * 3 + c] = (short) (Math.abs(v) > 1990 * 16.384 ? 0 : v); }
            n++;
        }
    }
    static final class Walk { double from, to, likeness, cadence, top; int strides; double[][] rows; double[] like; double strideS; boolean ankle; }

    /** The longest walk; null without one of MIN_STRIDES. */
    static Walk walk(Motion m, boolean ankle) {
        Walk best = null;
        for (int a = 0; a < m.n; ) {
            int z = a + 1; while (z < m.n && z - a < PIECE && m.at[z] - m.at[z - 1] < 1.5) z++;
            if (z - a >= 20) { int n = (z - a) * 100; double[][] v = new double[3][n]; for (int i = 0; i < n; i++) for (int c = 0; c < 3; c++) v[c][i] = m.g[(a * 100 + i) * 3 + c] / 16.384;
                if (ankle) { double[] q = new double[n]; for (int i = 0; i < n; i++) q[i] = Math.sqrt(v[0][i] * v[0][i] + v[1][i] * v[1][i] + v[2][i] * v[2][i]); best = longer(best, bout(m, a, v, q, true)); }
                else for (int c = 0; c < 3; c++) for (int sg = 1; sg >= -1; sg -= 2) { double[] q = v[c]; if (sg < 0) { q = q.clone(); for (int i = 0; i < n; i++) q[i] = -q[i]; } best = longer(best, bout(m, a, v, q, false)); } }      // an arm swings both ways: one way of one axis is one stride
            a = z;
        }
        return best;
    }
    static Walk longer(Walk a, Walk b) { return b == null || a != null && (a.strides > b.strides || a.strides == b.strides && a.likeness >= b.likeness) ? a : b; }

    private static Walk bout(Motion m, int f0, double[][] v, double[] q, boolean ankle) {
        double[] y = ProDsp.filtfilt(q, ProDsp.bandPass(0.4, 3, 100)); int[] pk = ProDsp.findPeaks(y, SWING, (int) (NEAR * 100)); int s = 0, bs = 0, bn = 0;
        for (int i = 1; i <= pk.length; i++) if (i == pk.length || pk[i] - pk[i - 1] > FAR * 100) { if (i - s > bn) { bn = i - s; bs = s; } s = i; }
        if (bn < MIN_STRIDES) return null; int[] p = Arrays.copyOfRange(pk, bs, bs + bn); int a = p[0], z = p[bn - 1], ax = 0; double top = -1;
        for (int c = 0; c < 3; c++) { double d = ProDsp.std(Arrays.copyOfRange(v[c], a, z), 0); if (d > top) { top = d; ax = c; } }
        double[] lo = ProDsp.filtfilt(v[ax], ProDsp.butterLow(2, 8, 100)), at = new double[bn]; for (int i = 0; i < bn; i++) { double u = 0; for (int k = Math.max(0, p[i] - 10); k < Math.min(lo.length, p[i] + 10); k++) if (Math.abs(lo[k]) > Math.abs(u)) u = lo[k]; at[i] = u; }
        double sg = ProDsp.median(at) < 0 ? -1 : 1; for (int i = 0; i < lo.length; i++) lo[i] *= sg;
        for (int i = 0; i < bn; i++) { int k0 = Math.max(0, p[i] - 10), k = k0; for (int j = k0; j < Math.min(lo.length, p[i] + 10); j++) if (lo[j] > lo[k]) k = j; p[i] = k; }
        double[] d = new double[bn - 1]; for (int i = 0; i + 1 < bn; i++) d[i] = (p[i + 1] - p[i]) / 100.0;
        Walk w = new Walk(); w.ankle = ankle; w.strideS = ProDsp.median(d); List<double[]> r = new ArrayList<>(); double st = w.strideS * 100 / (COLS - 1);
        for (int i = 0; i + 1 < bn; i++) { double[] u = new double[COLS]; for (int k = 0; k < COLS; k++) { double x = p[i] - 25 + k * st; int j = (int) Math.floor(x); if (j < 0 || j + 1 >= lo.length) { u = null; break; } u[k] = lo[j] + (x - j) * (lo[j + 1] - lo[j]); } if (u != null) r.add(u); }
        if (r.size() < MIN_STRIDES - 2) return null; double[] t = new double[COLS], h = new double[r.size()]; for (int k = 0; k < COLS; k++) { for (int i = 0; i < h.length; i++) h[i] = r.get(i)[k]; t[k] = ProDsp.median(h); }
        w.like = new double[r.size()]; for (int i = 0; i < w.like.length; i++) w.like[i] = ProDsp.corr(r.get(i), t); w.likeness = ProDsp.median(w.like); if (!(w.likeness >= ALIKE)) return null;
        w.rows = r.toArray(new double[0][]); for (double x : t) w.top = Math.max(w.top, x); w.strides = bn; w.from = when(m, f0, p[0]); w.to = when(m, f0, p[bn - 1]); w.cadence = 120 * (bn - 1) / Math.max(1, w.to - w.from); return w;
    }
    private static double when(Motion m, int f0, int i) { return m.at[f0 + i / 100] - 1 + (i % 100 + 1) / 100.0; }

    static String strideHead(int n, double like, boolean ankle) { return n + (ankle ? " strides, " : " arm swings, ") + (like >= 0.97 ? "almost all alike" : like >= 0.9 ? "much alike" : "each a little different"); }
    static String strideJson(Walk w, String where, TimeZone tz) {
        if (w == null) return null; int n = Math.min(ROWS, w.rows.length), odd = 0, odds = 0; for (double v : w.like) if (v < ODD) odds++; StringBuilder b = new StringBuilder("["); double[] c = Arrays.copyOf(w.like, n), top = new double[1];
        for (int i = 0; i < n; i++) { if (i > 0) b.append(','); b.append('['); for (int k = 0; k < COLS; k++) { if (k > 0) b.append(','); LightData.num(b, w.rows[i][k], 0); top[0] = Math.max(top[0], Math.abs(w.rows[i][k])); } b.append(']'); if (c[i] < ODD) odd++; }
        String t0 = LightLeads.fmt((long) (w.from * 1000), tz, "HH:mm"), t1 = LightLeads.fmt((long) (w.to * 1000), tz, "HH:mm");
        String note = (w.ankle ? "Each row is one stride of your " + where + ": how fast it swings, from one swing to the next. " : "Each row is one swing of your " + where + " and back, two steps: how fast it turns. ") + (n < w.rows.length ? "The first " + n + " are drawn. " : "")
            + (odd > 0 ? (odd == 1 ? "The rose row is" : "Rose rows are") + " a bit different from the rest. " : "") + String.format(Locale.UK, "A typical one matches the middle one %.2f out of 1.", w.likeness);
        return new LightData.J().n("v", 1).s("page", "stride").s("title", LightLeads.fmt((long) (w.from * 1000), tz, "d MMMM") + ", " + t0 + " to " + t1 + ", " + where).raw("ok", "true").s("head", strideHead(w.strides, 10 * odds <= w.like.length ? w.likeness : Math.min(w.likeness, 0.96), w.ankle)).s("note", note)
            .n("cad", Math.round(w.cadence)).n("top", Math.ceil(top[0])).raw("rows", b.append(']').toString()).a("c", c, 2).n("lead", 0.25 / w.strideS)
            .sheet(new String[][] {
                { "One row", String.format(Locale.UK, "%.1f seconds of the strap's turning speed, 100 times a second. It starts a quarter of a second before the swing.", w.strideS) },
                { "Height", "The fastest part of a swing is about " + Math.round(w.top) + " degrees a second here." },
                { "Steps a minute", "Two steps for each " + (w.ankle ? "stride of one ankle" : "swing of the arm") + ", over the longest walk without a stop on that day." },
                { "Likeness", "1 means the same shape as the middle " + (w.ankle ? "stride" : "swing") + ". Rose: under " + ODD + "." },
                w.ankle ? null : new String[] { "Wrist only", "The wrist shows your arm, not your foot. With the ankle strap recording too, this page shows the ankle after Export everything in this copy." },
                { "Keep in mind", "One walk. Shoes, ground, pace and how the strap sits all change the shape. This is no test of how you walk." } }).end();
    }

    // ------------------------------------------------------------------ where the heat went
    static final int HEAT_STEP = 300, HEAT_MIN = 60, HEAT_BINS = 12; static final double HEAT_CHANGE = 0.7;
    static final class Heat {
        final String letter, where; final double[] sum; final int[] c; final long bed;
        Heat(String letter, String where, long bed, long end) { this.letter = letter; this.where = where; this.bed = bed; int n = (int) Math.max(1, (Math.min(end, bed + NightChest.MAX_NIGHT_S) - bed) / HEAT_STEP); sum = new double[n]; c = new int[n]; }
        void add(long t, double skin) { long k = Math.floorDiv(t - bed, (long) HEAT_STEP); if (k < 0 || k >= c.length || !(skin > 28 && skin < 42)) return; sum[(int) k] += skin; c[(int) k]++; }
        double[] line() { double[] o = new double[c.length]; for (int i = 0; i < o.length; i++) o[i] = c[i] < HEAT_MIN ? Double.NaN : sum[i] / c[i]; return o; }
        int bins() { int k = 0; for (int x : c) if (x >= HEAT_MIN) k++; return k; }
        /** Mean of hour h in bed; NaN under 40 minutes of it. */
        double hour(int h) { double s = 0; int k = 0; for (int i = h * 12; i < h * 12 + 12 && i < c.length; i++) if (c[i] >= HEAT_MIN) { s += sum[i] / c[i]; k++; } return k < 8 ? Double.NaN : s / k; }
        double change() { return hour(2) - hour(0); }
    }
    /** An hour of the night or more. */
    static boolean enough(Heat h) { return h != null && h.bins() >= HEAT_BINS; }
    /** "left wrist", "wrists", "wrists and left ankle". */
    static String places(List<String> w) { List<String> l = new ArrayList<>(w); if (l.contains("left wrist") && l.contains("right wrist")) { l.remove("right wrist"); l.set(l.indexOf("left wrist"), "wrists"); } return list(l); }
    static String heatHead(List<Heat> l) {
        int up = 0, dn = 0, n = 0; List<String> w = new ArrayList<>(); for (Heat h : l) { double d = h.change(); if (Double.isNaN(d)) continue; n++; w.add(h.where); if (d >= HEAT_CHANGE) up++; else if (d <= -HEAT_CHANGE) dn++; }
        if (n == 0) return "Your skin temperature through the night"; String who = "your " + places(w);
        return up == n ? "Early in the night " + who + " warmed up" : dn == n ? "Early in the night " + who + " cooled down" : up + dn == 0 ? "Early in the night " + who + " stayed about as warm" : "Early in the night the straps did not warm alike";
    }
    /** [slot, minutes] when the clocks change in the night, for MGX.clock; null else. */
    static String dst(long bed, int n, TimeZone tz) { int a = tz.getOffset(bed * 1000L); for (int k = 1; k < n; k++) { int o = tz.getOffset((bed + (long) k * HEAT_STEP) * 1000L); if (o != a) return "[" + k + "," + (o - a) / 60000 + "]"; } return null; }
    static String heatJson(List<Heat> l, long bed, long end, boolean copyA, TimeZone tz) {
        if (l.isEmpty()) return null; StringBuilder s = new StringBuilder("["), ch = new StringBuilder(); double lo = 99, hi = 0; int n = 0; List<String> gone = new ArrayList<>(Arrays.asList("A", "B", "C"));
        for (Heat h : l) {
            double[] v = h.line(); n = v.length; for (double x : v) if (!Double.isNaN(x)) { lo = Math.min(lo, x); hi = Math.max(hi, x); } if (s.length() > 1) s.append(','); s.append(new LightData.J().s("n", h.letter).s("w", h.where).a("v", v, 2).end()); gone.remove(h.letter);
            if (!Double.isNaN(h.change())) ch.append(ch.length() == 0 ? "" : ", ").append(h.where).append(' ').append(f1(h.hour(0))).append(" to ").append(f1(h.hour(2))).append('\u00b0');
        }
        String miss = !copyA || gone.isEmpty() ? "" : (gone.size() == 1 ? "Strap " + gone.get(0) + " is" : "Straps " + list(gone) + " are") + " not here: " + (gone.size() == 1 ? "it keeps its night in its own copy and joins" : "they keep their nights in their own copies and join") + " after Export everything, if worn that night. ";
        String note = (ch.length() > 0 ? "First hour in bed against the third: " + ch + ". " : "") + miss + "Bedding and the room play a part too.";
        double a = Math.floor(lo), z = Math.ceil(hi); while (z - a < 4) { if (z - hi <= lo - a) z++; else a--; }
        return new LightData.J().n("v", 1).s("page", "heat").s("title", nightOf(bed, end, tz) + ", skin temperature").raw("ok", "true").s("head", heatHead(l)).s("note", note).raw("dst", dst(bed, n, tz)).n("m0", LightData.minuteOf(bed, tz)).n("step", HEAT_STEP / 60).n("lo", a).n("hi", z).raw("straps", s.append(']').toString())
            .sheet(new String[][] {
                { "Each point", "The average of 5 minutes of the strap's own skin sensor, in degrees Celsius. A gap: the strap was off or did not log." },
                { "Colours", "Teal is strap A, rose is strap B, violet is strap C. The page takes A for the left wrist, B for the right wrist and C for the left ankle." },
                { "Warming up", "Said when the third hour in bed is " + HEAT_CHANGE + " degrees or more above the first. Skin of hands and feet often warms as you fall asleep, because more blood goes there." },
                { "Other straps", copyA ? "Copy A keeps strap A only. B and C are read from the last zip that Export everything made here, as long as it is still on the phone and covers this night." : "This copy keeps only its own strap. Copy A can show all three." },
                { "Keep in mind", "One night. A strap under the cover reads warmer than one outside it. This is skin, not body temperature." } }).end();
    }

    // ------------------------------------------------------------------ work and rest
    static final double WHOLE = 0.95; static final int HR_LO = 38, HR_HI = 190, WORK_MIN = 3, WORK_DAYS = 90;
    static final class Day { long day; int len, n; int[] hist; double busy, beats; boolean whole() { return n >= WHOLE * len; } }      // day = local midnight, len = its seconds, busy in hours of 24, beats of the whole day, hist = what they are worked out from
    static double share(int hr, LightQt.Rule q) { double rr = 60.0 / hr; return Math.min(1, q.qt(rr) / 1000 / rr); }
    /** hist[hr] = seconds at that rate. */
    static Day day(long day, int len, int[] hist, LightQt.Rule q) { Day d = new Day(); d.hist = hist; d.day = day; d.len = len; double s = 0, b = 0; for (int h = HR_LO; h <= HR_HI && h < hist.length; h++) { d.n += hist[h]; s += hist[h] * share(h, q); b += hist[h] * (double) h / 60; } if (d.n > 0) { d.busy = 24 * s / d.n; d.beats = b * 86400 / d.n; } return d; }
    static String workHead(double busy) { return busy < 11.4 ? "Your heart rests more than it works" : busy <= 12.6 ? "Your heart rests about as long as it works" : "Your heart works more than it rests"; }
    /** all = every day looked at, any order; more = older days still to be read. */
    static String workJson(List<Day> all, LightQt.Rule q, boolean more, TimeZone tz) {
        List<Day> l = new ArrayList<>(); int seen = 0; for (Day d : all) { if (d.n > 0) seen++; if (d.whole()) l.add(d); } if (l.size() < WORK_MIN) return null;
        java.util.Collections.sort(l, new java.util.Comparator<Day>() { @Override public int compare(Day a, Day b) { return Long.compare(a.day, b.day); } });
        int n = l.size(); double[] w = new double[n], b = new double[n], pc = new double[n]; String[] d = new String[n]; for (int i = 0; i < n; i++) { Day x = l.get(i); w[i] = x.busy; b[i] = Math.round(x.beats / 10) * 10; pc[i] = 100.0 * x.n / x.len; d[i] = LightLeads.fmt(x.day * 1000L + 43200000L, tz, "EEE d MMM"); }
        double mb = Math.round(ProDsp.median(w) * 10) / 10.0;
        String note = "Gold is the time your heart spends firing and recovering, blue is its electrical rest between beats. Typical day: " + f1(mb) + " hours busy, " + f1(24 - mb) + " at rest, about " + String.format(Locale.UK, "%,d", Math.round(ProDsp.median(b) / 1000) * 1000) + " beats. "
            + n + " of the last " + seen + " days count: those with 95 of every 100 seconds logged." + (q.own ? "" : " The QT comes from a general rule, not yet from your own readings.") + (more ? " Older days join next time." : "");
        return new LightData.J().n("v", 1).s("page", "work").s("title", n + " whole days, " + LightLeads.fmt(l.get(0).day * 1000L + 43200000L, tz, "d MMMM") + " to " + LightLeads.fmt(l.get(n - 1).day * 1000L + 43200000L, tz, "d MMMM")).raw("ok", "true").s("head", workHead(mb)).s("note", note)
            .a("busy", w, 2).a("beats", b, 0).a("pc", pc, 1).a("d", d)
            .sheet(new String[][] {
                { "One ring", "One day, midnight to midnight, as 24 hours. The oldest day is inside, the newest outside. Gold and blue are the sums of the day, not its clock times." },
                { "Busy", "From the start of each main spike to the end of its recovery wave (QT)." },
                { "How", LightQt.how(q) },
                { "Fast hours", "The rule comes from readings at rest. At a fast rate it is an estimate." },
                { "Whole days", "Days with 95 of every 100 seconds or more at a heart rate of " + HR_LO + " to " + HR_HI + ". The missing seconds are taken as the rest of that day." },
                { "Keep in mind", "Rest here means electrical rest. The muscle is still filling and moving then." } }).end();
    }

    // ------------------------------------------------------------------ the belt's files
    interface Stop { boolean stop(); }
    /** The rows of one recorder file: phone ms, sensor ns, 1 or 3 values. */
    static final class Csv { long[] ph = new long[4096], sn = new long[4096]; int[][] v; int n; final int w; double off; Csv(int w) { this.w = w; v = new int[w][4096]; }
        private void row(long[] f) { if (n == ph.length) { ph = Arrays.copyOf(ph, 2 * n); sn = Arrays.copyOf(sn, 2 * n); for (int k = 0; k < w; k++) v[k] = Arrays.copyOf(v[k], 2 * n); } ph[n] = f[0]; sn[n] = f[1]; for (int k = 0; k < w; k++) v[k][n] = (int) f[2 + k]; n++; } }
    static final int MAX_ROWS = 400000;      // a file is half an hour: 234,000 ECG rows
    /** Rows with from <= phone ms < to; the header, a bad row and a cut last row are left out. Null when stopped. */
    static Csv csv(InputStream in, int w, long from, long to, Stop stop) throws IOException {
        Csv o = new Csv(w); byte[] b = new byte[1 << 16]; long[] f = new long[2 + w]; int col = 0, dig = 0, k; long v = 0; boolean neg = false, bad = false;
        while ((k = in.read(b)) > 0) {
            if (stop != null && stop.stop()) return null;
            for (int i = 0; i < k; i++) {
                int ch = b[i];
                if (ch >= '0' && ch <= '9') { v = v * 10 + (ch - '0'); if (++dig > 18) bad = true; }
                else if (ch == ',' || ch == '\n') { if (dig == 0 || col > 1 + w) bad = true; else f[col] = neg ? -v : v; col++; v = 0; dig = 0; neg = false; if (ch == '\n') { if (!bad && col == 2 + w && f[0] >= from && f[0] < to && o.n < MAX_ROWS) o.row(f); col = 0; bad = false; } }
                else if (ch == '-' && dig == 0 && !neg) neg = true; else if (ch != '\r') bad = true;
            }
        }
        if (o.n > 0) { int s = Math.max(1, o.n / 500), m = 0; double[] d = new double[o.n / s + 1]; for (int i = 0; i < o.n; i += s) d[m++] = o.ph[i] / 1e3 - o.sn[i] / 1e9; o.off = ProDsp.median(d, 0, m); }
        return o;
    }
    /** The true sample times (s, sensor clock) of rows whose frames' last rows carry the sensor's stamp; brk = the first row of each unbroken stretch, closed by n. nomMs = the nominal step. */
    static double[] times(Csv c, double nomMs, List<Integer> brk) {
        double[] t = new double[c.n]; int p = -1; double pt = 0; boolean have = false;
        for (int j = 0; j < c.n; j++) {
            if (j + 1 < c.n && c.ph[j + 1] == c.ph[j] && Math.abs((c.sn[j + 1] - c.sn[j]) / 1e6 - nomMs) <= Math.max(0.2, 0.03 * nomMs)) continue;
            int m = j - p; double s = c.sn[j] / 1e9, st = have ? (s - pt) / m : 0; boolean ok = have && Math.abs(st * 1000 / nomMs - 1) < 0.06; if (!ok) { st = nomMs / 1000; brk.add(p + 1); }
            for (int i = 1; i <= m; i++) t[p + i] = s - (m - i) * st; p = j; pt = s; have = true;
        }
        brk.add(c.n); return t;
    }

    // ------------------------------------------------------------------ the fold on the beat
    static final double LIM = 30, G0 = -0.25, GS = 0.005, W0 = -0.32, WS = 0.004, BIN = 0.0025, B0 = -0.3; static final int GN = 211, WN = 260, NB = 460, KEEP = 512, MIN_BEATS = 60, POSN = 6;
    /** One lying position: running sums of the movement on the beat (two halves), up to KEEP spread beats of the ECG. */
    static final class Pos {
        int n, step = 1, kept; final double[][] w = new double[2][NB], x = new double[2][NB], xx = new double[2][NB]; final double[][][] v = new double[2][3][NB], xv = new double[2][3][NB]; final float[][] e = new float[KEEP][]; double rr;
        void beat(double[] s, double[][] a, int i0, int m, double r, double gap, float[] ecg) {
            int h = n / 10 % 2; for (int i = i0; i < i0 + m && i < s.length; i++) { double u = s[i] - r; int k = (int) Math.floor((u - B0) / BIN); if (k < 0 || k >= NB) continue; w[h][k]++; x[h][k] += u; xx[h][k] += u * u; for (int c = 0; c < 3; c++) { v[h][c][k] += a[c][i]; xv[h][c][k] += u * a[c][i]; } }
            if (n % step == 0) { if (kept == KEEP) { for (int i = 0; i < KEEP / 2; i++) e[i] = e[2 * i]; kept = KEEP / 2; step *= 2; } if (n % step == 0) e[kept++] = ecg; } rr += gap; n++;
        }
        /** The movement curve of axis c, mg; h = 0 or 1 a half, 2 all. */
        double[] move(int c, int h) {
            double[] o = new double[GN];
            for (int g = 0; g < GN; g++) { double t = G0 + g * GS, s0 = 0, s1 = 0, s2 = 0, y0 = 0, y1 = 0; int mid = (int) ((t - B0) / BIN); for (int k = Math.max(0, mid - 16); k <= Math.min(NB - 1, mid + 16); k++) { double q = (t - B0 - BIN * (k + 0.5)) / 0.008; q = Math.exp(-0.5 * q * q); for (int i = h == 2 ? 0 : h; i <= (h == 2 ? 1 : h); i++) { s0 += q * w[i][k]; s1 += q * x[i][k]; s2 += q * xx[i][k]; y0 += q * v[i][c][k]; y1 += q * xv[i][c][k]; } }
                double a1 = s1 - t * s0, a2 = s2 - 2 * t * s1 + t * t * s0, b1 = y1 - t * y0, d = s0 * a2 - a1 * a1; o[g] = d == 0 ? Double.NaN : (y0 * a2 - b1 * a1) / d; }
            return o;
        }
        /** The middle (median) beat of the ECG, uV, level zero 80 to 60 ms before the spike. */
        double[] ecg() { double[] o = new double[WN], q = new double[kept]; for (int k = 0; k < WN; k++) { for (int i = 0; i < kept; i++) q[i] = e[i][k]; o[k] = ProDsp.median(q); } int a = (int) Math.round((-0.08 - W0) / WS); double z = 0; for (int k = a; k < a + 5; k++) z += o[k] / 5; for (int k = 0; k < WN; k++) o[k] -= z; return o; }
        double noise(int c) { double[] a = move(c, 0), b = move(c, 1), d = new double[GN]; for (int i = 0; i < GN; i++) d[i] = (a[i] - b[i]) / 2; return ProDsp.std(d, 0); }
    }
    static final class Beats { double[] r; float[][] w; double off, from, to; }

    /** Main spikes of one unbroken stretch [a, b) of the ECG and the ECG around them. */
    static Beats beats(Csv c, double[] t, int a, int b) {
        int n = b - a; double[] x = new double[n]; for (int i = 0; i < n; i++) x[i] = c.v[0][a + i]; double[] y = ProDsp.filtfilt(x, ProDsp.bandPass(5, 25, 130)), en = new double[n]; double s = 0;
        for (int i = 0; i < n + 6; i++) { if (i < n) s += y[i] * y[i]; if (i >= 13) s -= y[i - 13] * y[i - 13]; if (i >= 6) en[i - 6] = s / 13; }
        int g = n / 65 + 1; double[] m = new double[g]; for (int i = 0; i < g; i++) for (int k = Math.max(0, i * 65 - 260); k < Math.min(n, i * 65 + 260); k++) m[i] = Math.max(m[i], en[k]); double top = 4 * ProDsp.median(m);
        double[] pt = new double[n / 30 + 8], pv = new double[pt.length]; int np = 0;
        for (int i = 0; i < n; ) {
            if (en[i] <= th(m, i, top)) { i++; continue; } int z = i; while (z < n && en[z] > th(m, z, top)) z++; int j = Math.max(0, i - 5); for (int k = j; k < Math.min(n, z + 5); k++) if (Math.abs(y[k]) > Math.abs(y[j])) j = k; i = z; if (j <= 45 || j >= n - 100) continue;
            int k = j - 3; for (int q = j - 3; q <= j + 3; q++) if (x[q] > x[k]) k = q; double d = x[k - 1] - 2 * x[k] + x[k + 1], f = k + (d == 0 ? 0 : Math.max(-0.6, Math.min(0.6, 0.5 * (x[k - 1] - x[k + 1]) / d))), v = Math.abs(y[j]);
            if (np > 0 && f - pt[np - 1] < 0.28 * 130) { if (v > pv[np - 1]) { pt[np - 1] = f; pv[np - 1] = v; } } else if (np < pt.length) { pt[np] = f; pv[np++] = v; }
        }
        Beats o = new Beats(); o.off = c.off; o.from = t[a]; o.to = t[b - 1]; o.r = new double[np]; o.w = new float[np][WN];
        for (int i = 0; i < np; i++) { int q = (int) pt[i]; double r = o.r[i] = t[a + q] + (pt[i] - q) * (t[a + q + 1] - t[a + q]); int k = Math.max(0, q - 45); for (int u = 0; u < WN; u++) { double at = r + W0 + u * WS; while (k < n - 2 && t[a + k + 1] <= at) k++; o.w[i][u] = (float) (x[k] + (at - t[a + k]) / (t[a + k + 1] - t[a + k]) * (x[k + 1] - x[k])); } }
        return o;
    }
    private static double th(double[] m, int i, double top) { int g = Math.min(m.length - 1, i / 65), h = Math.min(m.length - 1, g + 1); double f = (i - g * 65) / 65.0; return 0.25 * Math.min(top, m[g] * (1 - f) + m[h] * f); }
    private static int first(double[] s, double v) { int k = Arrays.binarySearch(s, v); return k < 0 ? -k - 1 : k; }

    static final class Fold {
        final NightChest.Night night; final Pos[] pos = new Pos[POSN]; int beats; Fold(NightChest.Night n) { night = n; }
        /** One stretch of the movement with every stretch of ECG that overlaps it. */
        void add(Csv acc, List<Beats> ecg) {
            List<Integer> br = new ArrayList<>(); double[] t = times(acc, 40, br);
            for (int q = 0; q + 1 < br.size(); q++) {
                int a = br.get(q), z = br.get(q + 1); if (z - a < 500) continue; double[] s = Arrays.copyOfRange(t, a, z); double fs = (z - a - 1) / (s[z - a - 1] - s[0]); double[][] v = new double[3][];
                for (int c = 0; c < 3; c++) { double[] x = new double[z - a]; for (int i = 0; i < x.length; i++) x[i] = acc.v[c][a + i]; v[c] = ProDsp.filtfilt(x, ProDsp.butterHigh2(0.7, fs)); }
                for (Beats e : ecg) { if (Math.abs(e.off - acc.off) > 3 || e.to < s[0] || e.from > s[s.length - 1]) continue;
                    for (int i = 2; i + 1 < e.r.length; i++) {
                        double r = e.r[i], g = r - e.r[i - 1], gp = e.r[i - 1] - e.r[i - 2], gn = e.r[i + 1] - r; if (r < s[0] + 0.5 || r > s[s.length - 1] - 1.4 || g < 0.45 || g > 1.6 || gn < 0.45 || gn > 1.6 || Math.abs(g / gp - 1) >= 0.2 || Math.abs(gn / g - 1) >= 0.2) continue;
                        long ph = (long) Math.floor(r + e.off); if (ph < night.bed || ph >= night.end) continue; int i0 = first(s, r - 0.32), i1 = i0; double mx = 0; while (i1 < s.length && s[i1] < r + 0.86) { double u = s[i1] - r; if (u > -0.3 && u < 0.75) for (int c = 0; c < 3; c++) mx = Math.max(mx, Math.abs(v[c][i1])); i1++; }
                        if (mx >= LIM) continue; int k = (int) Math.floorDiv(ph - night.start, 60L), p = k >= 0 && k < night.pos.length ? night.pos[k] : ChestAcc.UNSURE; if (pos[p] == null) pos[p] = new Pos(); pos[p].beat(s, v, i0, i1 - i0, r, g, e.w[i]); beats++;
                    } }
            }
        }
        /** Every stretch of 30 s or more of an ECG file. */
        static List<Beats> ecg(Csv c) { List<Integer> br = new ArrayList<>(); double[] t = times(c, 1000 / 130.0, br); List<Beats> o = new ArrayList<>(); for (int q = 0; q + 1 < br.size(); q++) if (br.get(q + 1) - br.get(q) >= 4000) o.add(beats(c, t, br.get(q), br.get(q + 1))); return o; }
        int n(int p) { return pos[p] == null ? 0 : pos[p].n; }
    }

    // ------------------------------------------------------------------ the thump
    static final String[] ON = { "way you lay not known", "on your back", "on your front", "on your left side", "on your right side", "sitting or up" };
    /** {ms, height above the dip before it} of the highest top of y between a and b (s) that stands out from the noise; null without one. */
    static double[] top(double[] y, double a, double b, double noise) {
        int k = -1; for (int i = Math.max(1, (int) Math.round((a - G0) / GS)); i <= Math.min(GN - 2, (int) Math.round((b - G0) / GS)); i++) if (y[i] > y[i - 1] && y[i] >= y[i + 1] && (k < 0 || y[i] > y[k])) k = i; if (k < 0) return null;
        double lo = y[k]; for (int i = Math.max(0, k - 20); i < k; i++) lo = Math.min(lo, y[i]); if (y[k] - lo < Math.max(0.4, 8 * noise)) return null; double d = y[k - 1] - 2 * y[k] + y[k + 1]; return new double[] { 1000 * (G0 + GS * (k + (d == 0 ? 0 : 0.5 * (y[k - 1] - y[k + 1]) / d))), y[k] - lo };
    }
    /** The back when it has enough beats, else the position with the most. */
    static int thumpPos(Fold f) { if (f.n(ChestAcc.BACK) >= MIN_BEATS) return ChestAcc.BACK; int b = 0; for (int p = 0; p < POSN; p++) if (f.n(p) > f.n(b)) b = p; return b; }
    static String thumpJson(Fold f, TimeZone tz) {
        int p = thumpPos(f); if (f.n(p) < MIN_BEATS) return null; Pos q = f.pos[p]; double[] z = q.move(2, 2), x = q.move(0, 2), e = q.ecg(), one = top(z, 0.04, 0.16, q.noise(2)), two = top(x, 0.33, 0.56, q.noise(0)); if (one == null && two == null) return null;
        int a = (int) Math.round((-0.2 - G0) / GS), b = (int) Math.round((0.65 - G0) / GS); int ea = (int) Math.round((-0.2 - W0) / WS), eb = (int) Math.round((0.65 - W0) / WS);
        String head = one != null && two != null ? "Two small thumps follow the spark" : one != null ? "A small thump follows the spark" : "A late thump follows the spark";
        String note = "Gold is your heart's electric signal. Teal is your chest moving, from the belt's own movement sensor: the average of " + String.format(Locale.UK, "%,d", q.n) + " beats lying still. " + (one != null ? "The first thump comes about " + Math.round(one[0]) + " ms after the spike" + (two != null ? ", the second at about " + Math.round(two[0]) : "") + ". " : "The clear one comes about " + Math.round(two[0]) + " ms after the spike. ") + "Times may carry a small fixed sensor delay.";
        return new LightData.J().n("v", 1).s("page", "thump").s("title", nightOf(f.night.bed, f.night.end, tz) + ", " + String.format(Locale.UK, "%,d", q.n) + " beats, " + ON[p]).raw("ok", "true").s("head", head).s("note", note)
            .n("one", one == null ? Double.NaN : Math.round(one[0])).n("two", two == null ? Double.NaN : Math.round(two[0])).n("ms0", -200).n("step", GS * 1000).n("estep", WS * 1000).a("z", Arrays.copyOfRange(z, a, b + 1), 2).a("x", Arrays.copyOfRange(x, a, b + 1), 2).a("e", Arrays.copyOfRange(e, ea, eb + 1), 0)
            .sheet(new String[][] {
                { "Gold", "The middle beat of the belt's ECG. The spike is time zero." },
                { "Teal", "Your chest moving in the same moments. The lines behind it are copies, for depth only." },
                { "Two views", "Front to back and head to foot are two directions of the same sensor. The first thump is read front to back, the second head to foot." },
                { "How strong", (one != null ? "The first is about " + f1(one[1]) + " thousandths of gravity from dip to top" + (two != null ? ", the second about " + f1(two[1]) : "") + "." : "It is about " + f1(two[1]) + " thousandths of gravity from dip to top.") + " One beat alone is mostly lost in breathing and noise." },
                { "How", "The sensor feels about 25 times a second. Many beats, each caught at slightly other moments, fill in the steps between." },
                { "Left out", "Beats with movement, and beats whose gap differs much from the one before or after." },
                { "Which beats", p == ChestAcc.BACK ? "Only beats lying on your back: on a side the thumps have another shape and time." : "This night has too few still beats on your back, so these are beats " + (p == 0 ? "without a known position" : ON[p]) + "." },
                { "Keep in mind", "The sensor may be late by a small fixed time nobody has measured, so compare nights, not the times themselves. The average beat gap here was " + Math.round(1000 * q.rr / q.n) + " ms." } }).end();
    }

    // ------------------------------------------------------------------ which side
    static final int SIDE_MIN = 5; static final double SIDE_DIFF = 0.8;
    static final int[] LIE = { ChestAcc.BACK, ChestAcc.LEFT, ChestAcc.RIGHT, ChestAcc.FRONT }; static final String[] BTN = { "", "Back", "Front", "Left side", "Right side" };
    static String sideHead(double[] h, List<String> on) {
        if (h.length == 1) return cap(on.get(0)) + ", the whole time that counts"; double lo = 1e9, hi = 0; for (double v : h) { lo = Math.min(lo, v); hi = Math.max(hi, v); }
        return lo < SIDE_DIFF * hi ? (h.length > 2 ? "Your beat looks different on each side" : "Your beat looks different when you turn") : "Your beat looks much the same either way";
    }
    static String sideJson(Fold f, TimeZone tz) {
        NightChest.Night q = f.night; List<Integer> ps = new ArrayList<>(); List<String> on = new ArrayList<>(), mins = new ArrayList<>(), hs = new ArrayList<>(); if (q.frame == NightChest.FRAME_NONE) return null; for (int p : LIE) if (q.minutes(p) >= SIDE_MIN && f.n(p) >= MIN_BEATS) ps.add(p); if (ps.isEmpty()) return null;
        int a = (int) Math.round((-0.3 - W0) / WS), b = WN; StringBuilder s = new StringBuilder("["); double[] h = new double[ps.size()];
        for (int i = 0; i < h.length; i++) {
            int p = ps.get(i); double[] e = f.pos[p].ecg(); for (int k = (int) Math.round((-0.04 - W0) / WS); k <= (int) Math.round((0.04 - W0) / WS); k++) h[i] = Math.max(h[i], e[k]); int m = q.minutes(p); on.add(ON[p]); mins.add((m >= 60 ? m / 60 + " h " + m % 60 : String.valueOf(m)) + " min " + ON[p]); hs.add(String.format(Locale.UK, "%.2f mV ", h[i] / 1000) + ON[p]);
            if (i > 0) s.append(','); s.append(new LightData.J().s("n", BTN[p]).s("on", ON[p]).n("min", m).n("beats", f.pos[p].n).n("h", Math.round(h[i])).a("w", Arrays.copyOfRange(e, a, b), 0).end());
        }
        String note = "The belt's spike was " + list(hs) + ". It comes from " + list(mins) + ", in one night" + (h.length > 1 ? ", so it is a first look. The ECG alone shows that you turned, not to which side: the belt's movement sensor tells the side." : ". Another way of lying needs " + SIDE_MIN + " minutes to show here.");
        return new LightData.J().n("v", 1).s("page", "side").s("title", nightOf(q.bed, q.end, tz) + ", chest belt").raw("ok", "true").s("head", sideHead(h, on)).s("note", note).n("ms0", -300).n("step", WS * 1000).raw("pos", s.append(']').toString())
            .sheet(new String[][] {
                { "Each line", "The middle beat of the belt while you lay that way, without beats in movement." },
                { "Which way", "From the belt's movement sensor, minute by minute. Left and right were checked while you lay on each side." + (q.frame == NightChest.FRAME_KEPT ? " The way the belt sat is taken from an earlier night, so it is less sure." : "") },
                { "Shown", "Only ways of lying with " + SIDE_MIN + " minutes or more." },
                { "Why it changes", "Most likely your heart moves a little inside your chest when you turn, and the belt can shift on the skin." },
                { "Different", "Said when the smallest spike is under " + Math.round(100 * SIDE_DIFF) + " % of the largest." },
                { "Keep in mind", "One night, and one or two spells on a side. It says nothing about your health." } }).end();
    }
}
