package com.noop.mgecg;

// FILE VERSION 0.151.0 (23 Dec 2026): (CHEST) NEW. One night of the Polar H10's chest acceleration (the recorder's h10_acc_<unix s>.csv, plain or packed in the archive) read as a stream into
//   ChestAcc, and what the Rest page's card 'BREATHING AND POSITION, CHEST BELT' needs from it: breaths a minute per clear minute, one position a minute, the turns in bed, the comparison
//   with the strap's own 5-minute values, the small per-night cache text and the export's rows. Pure Java (no Android classes): NightChest151Test. The card is NightChestCard.
//   FILES: start second in [bed - BEFORE_S, end]; rows from bed - BEFORE_S to end + AFTER_S (ChestAcc holds 16 h at most, so not NightCpc's 14 h). The walking before bed and just
//   after waking teaches which way is up; without it the fit of an earlier night (KEEP_S back at most) is used and said so, else the position is 'not sure'.
//   A minute's position counts only with a clear breathing minute within WORN_MIN minutes (a belt lying on a table also has a 'position').
//   Stored night values are not touched: the night's breathing number stays the strap's. Nothing here goes into the database. Research only.

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

final class NightChest {
    private NightChest() {}

    /** Raise when a number can change: every cached night is then read again. */
    static final int RULE = 1;
    static final long BEFORE_S = 3L * 3600L, AFTER_S = 600L, MAX_NIGHT_S = 12L * 3600L, KEEP_S = 3L * 86400L;
    /** The card needs an hour of belt; the breathing number 30 clear minutes; the comparison with the strap 6 stretches. */
    static final int MIN_BELT_MIN = 60, MIN_CLEAR = 30, MIN_PAIRS = 6, WORN_MIN = 15;
    /** The recorder's file names (h10_acc_<unix s>.csv). */
    static final String PREFIX = "h10_acc_", SUFFIX = ".csv";
    static final int FRAME_NONE = 0, FRAME_OWN = 1, FRAME_KEPT = 2;

    // ------------------------------------------------------------------ reading
    /** One recorder file, plain or packed. */
    interface Src { String name(); long bytes(); long mtimeS(); InputStream open() throws IOException; }
    /** True = stop reading (the page is gone). */
    interface Stop { boolean stop(); }

    /** The unix second in h10_acc_<s>.csv, or -1. */
    static long stamp(String name) {
        if (name == null || !name.startsWith(PREFIX) || !name.endsWith(SUFFIX)) return -1L;
        try { return Long.parseLong(name.substring(PREFIX.length(), name.length() - SUFFIX.length())); } catch (NumberFormatException e) { return -1L; }
    }
    static boolean wanted(String name, long bed, long end) { long s = stamp(name); return s >= bed - BEFORE_S && s <= end; }

    /** The files' key: names and sizes; a file still written after the night counts as 'closed', so a recording that goes on does not read the night again. */
    static String key(List<Src> fs, long end) {
        java.util.zip.CRC32 c = new java.util.zip.CRC32(); StringBuilder b = new StringBuilder();
        for (Src f : fs) b.append(f.name()).append(':').append(f.mtimeS() > end + AFTER_S ? "closed" : String.valueOf(f.bytes())).append('|');
        byte[] x = b.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8); c.update(x, 0, x.length);
        return fs.size() + "-" + Long.toHexString(c.getValue());
    }

    /** One csv (phone_ms,sample_time_ns,x_mg,y_mg,z_mg) into c: rows with fromMs <= phone_ms < toMs, one frame per group of the same phone_ms. The header, a bad row and a last row
     *  without its line end are left out. No text is made per row. False when stopped. */
    static boolean feed(InputStream in, ChestAcc c, long fromMs, long toMs, Stop stop) throws IOException {
        byte[] b = new byte[1 << 16]; long[] f = new long[5], sn = new long[512]; int[] x = new int[512], y = new int[512], z = new int[512];
        int n = 0, col = 0, dig = 0, k; long v = 0, ph = Long.MIN_VALUE; boolean neg = false, bad = false;
        c.newFile();
        while ((k = in.read(b)) > 0) {
            if (stop != null && stop.stop()) return false;
            for (int i = 0; i < k; i++) {
                int ch = b[i];
                if (ch >= '0' && ch <= '9') { v = v * 10 + (ch - '0'); if (++dig > 18) bad = true; }
                else if (ch == ',' || ch == '\n') {
                    if (dig == 0 || col > 4) bad = true; else f[col] = neg ? -v : v;
                    col++; v = 0; dig = 0; neg = false;
                    if (ch == '\n') {
                        if (!bad && col == 5 && f[0] >= fromMs && f[0] < toMs && Math.abs(f[2]) < 40000 && Math.abs(f[3]) < 40000 && Math.abs(f[4]) < 40000) {
                            if (f[0] != ph || n == 512) { if (n > 0) c.frame(ph, sn, x, y, z, n); n = 0; ph = f[0]; }
                            sn[n] = f[1]; x[n] = (int) f[2]; y[n] = (int) f[3]; z[n++] = (int) f[4];
                        }
                        col = 0; bad = false;
                    }
                }
                else if (ch == '-' && dig == 0 && !neg) neg = true;
                else if (ch != '\r') bad = true;
            }
        }
        if (n > 0) c.frame(ph, sn, x, y, z, n);
        return true;
    }

    // ------------------------------------------------------------------ the night
    /** One night. Minute i starts at start + 60 i: rate (breaths a minute, NaN = not clear), pos (ChestAcc's numbers), belt = the minute has 30 s or more of data. */
    static final class Night {
        long bed, end, start; String key = ""; boolean whole = true;                 // whole = every file was read to its end
        double[] rate = new double[0]; int[] pos = new int[0]; boolean[] belt = new boolean[0];
        int frame; long frameBed; double[] up;                                       // FRAME_*; the night the fit comes from; up in the belt's axes
        List<Long> turns = new ArrayList<>();
        int n() { return rate.length; }
        int beltMin() { int c = 0; for (boolean q : belt) if (q) c++; return c; }
        int clearMin() { int c = 0; for (double q : rate) if (!Double.isNaN(q)) c++; return c; }
        /** Median of the clear minutes; NaN under MIN_CLEAR of them. */
        double median() { return clearMin() < MIN_CLEAR ? Double.NaN : med(rate, 0, rate.length); }
        /** Minutes in a position; 'not sure' only where the belt has data. */
        int minutes(int p) { int c = 0; for (int i = 0; i < pos.length; i++) if (belt[i] && pos[i] == p) c++; return c; }
        /** The lying position with the most minutes; UNSURE when none has 10 or the fit is not known. */
        int most() { int b = ChestAcc.UNSURE, m = 9; for (int p = ChestAcc.BACK; p <= ChestAcc.RIGHT; p++) if (minutes(p) > m) { m = minutes(p); b = p; } return b; }
        boolean shown() { return beltMin() >= MIN_BELT_MIN; }
    }

    /** Median of the numbers in v[a, z) (NaN left out); NaN without one. */
    static double med(double[] v, int a, int z) {
        double[] w = new double[Math.max(0, z - a)]; int c = 0;
        for (int i = Math.max(0, a); i < Math.min(z, v.length); i++) if (!Double.isNaN(v[i])) w[c++] = v[i];
        if (c == 0) return Double.NaN;
        Arrays.sort(w, 0, c); return c % 2 == 1 ? w[c / 2] : 0.5 * (w[c / 2 - 1] + w[c / 2]);
    }

    /** Reads the files (start order) and works the night out; kept = an earlier night's {up x, y, z} (or null) and keptBed its bed time. Null when stopped or without any data. */
    static Night work(List<Src> fs, long bed, long end, double[] kept, long keptBed, Stop stop) {
        end = Math.min(end, bed + MAX_NIGHT_S);
        ChestAcc c = new ChestAcc(); boolean whole = true;
        for (Src f : fs) {
            InputStream in = null;
            try { in = f.open(); if (!feed(in, c, (bed - BEFORE_S) * 1000L, (end + AFTER_S) * 1000L, stop)) return null; }
            catch (IOException e) { whole = false; }
            finally { if (in != null) try { in.close(); } catch (IOException ignored) { } }
        }
        if (c.seconds() < 60) return null;
        c.finish();
        Night r = of(c, bed, end, kept, keptBed); r.whole = whole; r.key = key(fs, end);
        return stop != null && stop.stop() ? null : r;
    }

    /** The night from a finished ChestAcc. */
    static Night of(ChestAcc c, long bed, long end, double[] kept, long keptBed) {
        Night r = new Night(); r.bed = bed; r.end = end;
        ChestAcc.Frame fr = c.learn();
        if (fr.up != null && fr.front != null) { r.frame = FRAME_OWN; r.frameBed = bed; }
        else if (kept != null) { fr = ChestAcc.frameOf(kept); if (fr.front != null) { r.frame = FRAME_KEPT; r.frameBed = keptBed; } }
        if (r.frame != FRAME_NONE) r.up = fr.up; else fr = new ChestAcc.Frame();
        List<ChestAcc.Win> w = c.minutes(); int[] ps = c.positions(fr);
        int a = 0, z; while (a < w.size() && w.get(a).start < bed) a++;
        z = a; while (z < w.size() && w.get(z).start + 60L <= end) z++;
        int n = z - a; r.start = a < w.size() ? w.get(a).start : bed;
        r.rate = new double[n]; r.pos = new int[n]; r.belt = new boolean[n];
        for (int i = 0; i < n; i++) { ChestAcc.Win q = w.get(a + i); r.rate[i] = q.clear ? q.perMin : Double.NaN; r.belt[i] = c.haveIn(a + i) >= 30; }
        for (int i = 0; i < n; i++) if (worn(r.rate, i)) r.pos[i] = ps[a + i];
        for (long t : c.lyingTurns(fr)) if (t >= bed && t <= end && n > 0 && worn(r.rate, (int) Math.max(0, Math.min(n - 1, (t - r.start) / 60)))) r.turns.add(t);
        return r;
    }

    private static boolean worn(double[] rate, int i) { for (int j = Math.max(0, i - WORN_MIN); j <= Math.min(rate.length - 1, i + WORN_MIN); j++) if (!Double.isNaN(rate[j])) return true; return false; }

    /** The line of the chart: per minute the median of the clear minutes within 4 either side, NaN (a gap) under 4 of them. */
    static double[] line(double[] rate) {
        double[] o = new double[rate.length];
        for (int i = 0; i < o.length; i++) { int c = 0; for (int j = Math.max(0, i - 4); j <= Math.min(rate.length - 1, i + 4); j++) if (!Double.isNaN(rate[j])) c++; o[i] = c >= 4 ? med(rate, i - 4, i + 5) : Double.NaN; }
        return o;
    }

    /** The chart's range {low, high}, whole numbers an even number (6 or more) apart; {8, 20} without a value. */
    static int[] range(double[] line) {
        double lo = Double.MAX_VALUE, hi = -1; for (double q : line) if (!Double.isNaN(q)) { lo = Math.min(lo, q); hi = Math.max(hi, q); }
        if (hi < 0) return new int[] {8, 20};
        int a = (int) Math.floor(lo), b = (int) Math.ceil(hi); while (b - a < 6) { if (a > 0) a--; if (b - a < 6) b++; }
        if ((b - a) % 2 == 1) b++;
        return new int[] {a, b};
    }

    /** The strap's counted 5-minute values {start s, breaths a minute} beside the belt over the same 5 minutes (median of 3 or more clear minutes, 30 s over at each end):
     *  {stretches, median of strap - belt, share within 1 a minute}; null under MIN_PAIRS. */
    static double[] pair(Night r, List<double[]> strap) {
        if (r == null || strap == null) return null;
        double[] d = new double[strap.size()]; int c = 0, in = 0;
        for (double[] s : strap) {
            double[] v = new double[8]; int k = 0;
            for (int i = 0; i < r.n() && k < 8; i++) { double t = r.start + 60.0 * i; if (t >= s[0] - 30 && t + 60 <= s[0] + 330 && !Double.isNaN(r.rate[i])) v[k++] = r.rate[i]; }
            if (k < 3 || Double.isNaN(s[1])) continue;
            d[c] = s[1] - med(v, 0, k); if (Math.abs(d[c]) <= 1.0) in++; c++;
        }
        return c < MIN_PAIRS ? null : new double[] {c, med(d, 0, c), in / (double) c};
    }

    // ------------------------------------------------------------------ the cache text (one small file a night, own format)
    static String fileName(long bed) { return "night_chest_" + bed + ".txt"; }

    static String save(Night r) {
        StringBuilder b = new StringBuilder("MG_NIGHT_CHEST,").append(RULE).append('\n');
        b.append(r.bed).append(',').append(r.end).append(',').append(r.start).append(',').append(r.n()).append(',').append(r.key).append('\n');
        b.append(r.frame).append(',').append(r.frameBed);
        for (int j = 0; j < 3; j++) b.append(',').append(r.up == null ? "0" : String.format(Locale.US, "%.6f", r.up[j]));
        b.append('\n').append(r.turns.size()); for (long t : r.turns) b.append(',').append(t); b.append('\n');
        for (int i = 0; i < r.n(); i++) b.append(Double.isNaN(r.rate[i]) ? "" : String.format(Locale.US, "%.3f", r.rate[i])).append(',').append(r.pos[i]).append(',').append(r.belt[i] ? 1 : 0).append('\n');
        return b.append("END\n").toString();
    }

    /** Null for another version, a cut file or anything unreadable. */
    static Night load(String t) {
        try {
            String[] l = t.split("\n", -1); if (!l[0].equals("MG_NIGHT_CHEST," + RULE)) return null;
            Night r = new Night(); String[] a = l[1].split(","); r.bed = Long.parseLong(a[0]); r.end = Long.parseLong(a[1]); r.start = Long.parseLong(a[2]); int n = Integer.parseInt(a[3]); r.key = a[4];
            if (n < 0 || !l[4 + n].equals("END")) return null;
            a = l[2].split(","); r.frame = Integer.parseInt(a[0]); r.frameBed = Long.parseLong(a[1]);
            if (r.frame != FRAME_NONE) r.up = new double[] {Double.parseDouble(a[2]), Double.parseDouble(a[3]), Double.parseDouble(a[4])};
            a = l[3].split(","); for (int i = 1; i <= Integer.parseInt(a[0]); i++) r.turns.add(Long.parseLong(a[i]));
            r.rate = new double[n]; r.pos = new int[n]; r.belt = new boolean[n];
            for (int i = 0; i < n; i++) {
                a = l[4 + i].split(",", -1); r.rate[i] = a[0].isEmpty() ? Double.NaN : Double.parseDouble(a[0]); r.pos[i] = Integer.parseInt(a[1]); r.belt[i] = a[2].equals("1");
                if (r.pos[i] < 0 || r.pos[i] >= ChestAcc.POS.length) return null;
            }
            return r;
        } catch (RuntimeException e) { return null; }
    }

    /** True when a cached night may be shown as it is: same night, same files (or none left to read), and no newer way to know the position. */
    static boolean fresh(Night r, long bed, long end, List<Src> fs, boolean haveKept) {
        if (r == null || r.bed != bed || r.end != Math.min(end, bed + MAX_NIGHT_S)) return false;
        if (fs.isEmpty()) return true;
        return r.key.equals(key(fs, r.end)) && (r.frame != FRAME_NONE || !haveKept);
    }

    /** The newest earlier night (KEEP_S back at most) that learnt its own fit; null without one. */
    static Night keptFor(List<Night> all, long bed) {
        Night b = null; for (Night q : all) if (q != null && q.frame == FRAME_OWN && q.end <= bed && q.end >= bed - KEEP_S && (b == null || q.bed > b.bed)) b = q;
        return b;
    }

    // ------------------------------------------------------------------ the export
    static final String CSV_HEADER = "night_ending,bed_unix,end_unix,belt_min,clear_min,breaths_per_min,back_min,left_min,right_min,front_min,up_min,not_sure_min,turns,position_from";

    /** The export's rows, oldest night first, nights ending at or after since; null without one. turns and the positions are empty when the belt's fit is not known. */
    static String csv(List<Night> all, long since, TimeZone tz) {
        List<Night> l = new ArrayList<>(); for (Night q : all) if (q != null && q.end >= since && q.shown()) l.add(q);
        if (l.isEmpty()) return null;
        // a night whose bed or wake time was worked out again leaves its older text behind: of nights that overlap the longest is kept
        java.util.Collections.sort(l, new java.util.Comparator<Night>() { @Override public int compare(Night a, Night b) { return Long.compare(a.bed, b.bed); } });
        for (int i = 1; i < l.size(); ) { Night a = l.get(i - 1), q = l.get(i); if (q.bed < a.end) l.remove(q.end - q.bed > a.end - a.bed ? i - 1 : i); else i++; if (i < 1) i = 1; }
        java.text.SimpleDateFormat d = new java.text.SimpleDateFormat("yyyy-MM-dd", Locale.UK); d.setTimeZone(tz);
        StringBuilder b = new StringBuilder(CSV_HEADER).append('\n');
        for (Night r : l) {
            boolean f = r.frame != FRAME_NONE; double m = r.median();
            b.append(d.format(new java.util.Date(r.end * 1000L))).append(',').append(r.bed).append(',').append(r.end).append(',').append(r.beltMin()).append(',').append(r.clearMin()).append(',').append(Double.isNaN(m) ? "" : String.format(Locale.US, "%.2f", m));
            for (int p : new int[] {ChestAcc.BACK, ChestAcc.LEFT, ChestAcc.RIGHT, ChestAcc.FRONT, ChestAcc.UPRIGHT}) b.append(',').append(f ? String.valueOf(r.minutes(p)) : "");
            b.append(',').append(r.minutes(ChestAcc.UNSURE)).append(',').append(f ? String.valueOf(r.turns.size()) : "").append(',').append(r.frame == FRAME_OWN ? "this_night" : f ? "earlier_night" : "not_known").append('\n');
        }
        return b.toString();
    }

    // ------------------------------------------------------------------ words
    static final String TITLE = "BREATHING AND POSITION, CHEST BELT";
    static final String WORKING = "Reading the chest belt for this night (can take up to a minute)\u2026";
    static final String GAPS = "Gaps in the line: you moved, or the belt could not read it clearly.";
    static final String NO_FIT = "Position: not sure. Walk about for a minute with the belt on before bed, and it learns which way is up.";
    static final String KEPT = "The belt's fit is taken from an earlier night, so the position is less sure.";
    static final String TAP = "Tap for how this is read", TAP_CLOSE = "Tap to close";
    static final String[] WORDS = {"Not sure", "Back", "Front", "Left side", "Right side", "Up"};
    static final int[] ORDER = {ChestAcc.BACK, ChestAcc.LEFT, ChestAcc.RIGHT, ChestAcc.FRONT, ChestAcc.UPRIGHT, ChestAcc.UNSURE};

    static String hm(int min) { return min >= 60 ? (min / 60) + " h " + (min % 60) + " m" : min + " m"; }
    static String one(double v) { return Double.isNaN(v) ? "\u2014" : String.format(Locale.UK, "%.1f", v); }
    /** 'clear in 379 of 476 minutes'; under MIN_CLEAR: why there is no number. */
    static String clearLine(Night r) { return (r.clearMin() < MIN_CLEAR ? "too few clear minutes: " : "clear in ") + r.clearMin() + " of " + r.beltMin() + " minutes"; }
    /** 'the same' / '0.7 lower' / '0.4 higher'. */
    static String than(double d) { return Math.abs(d) < 0.05 ? "the same" : one(Math.abs(d)) + (d < 0 ? " lower" : " higher"); }
    /** 'Strap: 9.5 a minute, 0.7 lower'; the difference is worked out from the two shown numbers, so they add up. */
    static String strapLine(double belt, double strap) {
        if (Double.isNaN(strap)) return "Strap: no breathing value for this night";
        return "Strap: " + one(strap) + " a minute" + (Double.isNaN(belt) ? "" : ", " + than(Math.round(strap * 10) / 10.0 - Math.round(belt * 10) / 10.0));
    }
    /** 'Where both read it (50 stretches of 5 minutes): strap the same, 92 % within 1 a minute.'; empty without enough. */
    static String pairLine(double[] p) { return p == null ? "" : "Where both read it (" + (int) p[0] + " stretches of 5 minutes): strap " + than(p[1]) + ", " + Math.round(100 * p[2]) + " % within 1 a minute."; }
    static String mostLine(Night r) { switch (r.most()) { case ChestAcc.BACK: return "Mostly on your back"; case ChestAcc.FRONT: return "Mostly on your front"; case ChestAcc.LEFT: return "Mostly on your left side"; case ChestAcc.RIGHT: return "Mostly on your right side"; default: return ""; } }
    static String turnsLine(Night r) { int n = r.turns.size(); return n == 0 ? "No turns in bed" : n == 1 ? "1 turn in bed" : n + " turns in bed"; }
    /** The belt covered less of the night than 90 %: how much. Empty otherwise. */
    static String coverLine(Night r) { int all = (int) ((r.end - r.bed) / 60); return r.beltMin() >= 0.9 * all ? "" : "The belt recorded " + hm(r.beltMin()) + " of this " + hm(all) + " night."; }

    static final String WHY = "BREATHING\nThe belt feels your chest rise and fall. Each minute gets a rate only when that movement is clear, and the big number is the middle of those minutes. "
            + "Checked on one of your nights and on 34 other people with a real breathing belt.\n\n"
            + "THE STRAP\nThe strap works breathing out from your beats and wrist movement. It reads different minutes from the belt, so the two night figures can differ. The line 'Where both read it' compares the same minutes. "
            + "Your night record and Recovery still use the strap's number.\n\n"
            + "POSITION\nThe belt feels which way is down. Walking with it on teaches it which way is up. Left and right were checked in one session where you lay on each side when told, and against your ankle strap. "
            + "'Up' is sitting or standing. 'Not sure' is moving, or half way between two positions.\n\n"
            + "TURNS\nA turn is a change from one lying position to another. Getting up is not counted.\n\nResearch only. Not a medical device.";
}
