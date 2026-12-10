package com.noop.mgecg;

// FILE VERSION 0.129.0 (10 Dec 2026): (SAFEKEEP, review fix S 6) findH10 also finds an H10 ECG file the nightly archive packed (unpacked, checked, into the cache).
// FILE VERSION 0.101.0 (29 Nov 2026): NEW. How well the strap's beats agree with a Polar H10 worn at the same time, over every saved reading that has an H10 recording (h10_ecg_<unix>.csv beside it). For each reading the beats of the
// saved strip (found only in clean stretches of 5 s or more) are paired with the H10's R peaks (H10Compare: clock offset fitted, a pair is two beats within 40 ms) and the H10 beats that fall inside those clean stretches are counted:
// FOUND (strap beat paired), MISSED (H10 beat in a clean stretch with no strap beat), EXTRA (strap beat with no H10 beat) and the gap error (strap gap minus H10 gap between beats paired in a row). Results are kept in
// h10_validation.csv beside the reports, one line per reading, so a reading is only worked out once per build. Pure Java (no Android classes), so it is tested off the phone.

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

final class H10Validation {
    private H10Validation() {}

    static final String FILE = "h10_validation.csv";

    // The three file finders are copies of ProReportMaker's (that class pulls in Android types, so it cannot be loaded by the off-phone tests). Keep them the same.
    static long unixOf(File html) { String d = html.getName().replaceAll("[^0-9]", ""); try { return Long.parseLong(d.length() > 10 ? d.substring(0, 10) : d); } catch (Exception e) { return 0L; } }
    static File findBin(File dir, long unix) {
        File best = null; long bl = -1; File[] fs = dir.listFiles(); if (fs == null) return null;
        for (File f : fs) { String n = f.getName(); if (!n.startsWith("realtime_ecg_bin_") || !n.endsWith(".bin")) continue;
            try { long s = Long.parseLong(n.substring(17, n.length() - 4)); long d = Math.abs(s - unix); if (d <= 30 && f.length() > bl) { bl = f.length(); best = f; } } catch (NumberFormatException ignored) { } }
        return best;
    }
    static File findH10(File dir, double readingStart, double readingSeconds) {
        File best = null; long bs = -1; File[] fs = dir.listFiles(); if (fs == null) return null;
        for (File f : fs) { String n = f.getName(); if (!n.startsWith("h10_ecg_") || !n.endsWith(".csv")) continue;
            try { long s = Long.parseLong(n.substring(8, n.length() - 4)); if (s <= readingStart + 5 && s >= readingStart - 1800 && s > bs) { bs = s; best = f; } } catch (NumberFormatException ignored) { } }
        if (best == null) best = packedH10(dir, readingStart, readingStart - 1800, readingStart + 5, true);      // 0.129.0: one the nightly archive packed
        return best;
    }

    /** 0.129.0 (SAFEKEEP): the newest (newest = true) packed h10_ecg_<s>.csv with s in [lo, hi], unpacked (checked) into the cache; null when there is none. */
    static File packedH10(File dir, double t0, double lo, double hi, boolean newest) {
        List<File> l = packedH10All(dir, t0, lo, hi); return l.isEmpty() ? null : newest ? l.get(l.size() - 1) : l.get(0);
    }
    /** 0.129.0 (SAFEKEEP): every packed h10_ecg_<s>.csv with s in [lo, hi] not also in the folder, unpacked into the cache, oldest first. */
    static List<File> packedH10All(final File dir, double t0, final double lo, final double hi) {
        List<File> out = new ArrayList<File>();
        String[] span = ArchiveRead.daySpan((long) lo, (long) hi, java.util.TimeZone.getDefault());
        for (ArchiveRead.Entry e : ArchiveRead.find(dir, new ArchiveRead.Want() { @Override public boolean take(String n, long st, long mt) {
                if (!n.startsWith("h10_ecg_") || !n.endsWith(".csv") || new File(dir, n).exists()) return false;
                try { long s = Long.parseLong(n.substring(8, n.length() - 4)); return s >= lo && s <= hi; } catch (NumberFormatException x) { return false; } } }, span[0], span[1])) {
            File f = ArchiveRead.unpackOne(e, ArchiveRead.oneDir("mg_arch_h10"), 8); if (f != null) out.add(f);
        }
        return out;
    }

    static final class Row {
        long unix; String build = ""; int seconds, nMg, nH10Clean, nPaired; double offsetS, timingSdMs, rrSdMs, rrBiasMs, hrMg, hrH10;
        int missed() { return Math.max(0, nH10Clean - nPaired); }
        int extra() { return Math.max(0, nMg - nPaired); }
        String line() { return String.format(Locale.US, "%d,%s,%d,%d,%d,%d,%.4f,%.2f,%.2f,%.2f,%.2f,%.2f", unix, build, seconds, nMg, nH10Clean, nPaired, offsetS, timingSdMs, rrSdMs, rrBiasMs, hrMg, hrH10); }
        static Row parse(String l) {
            try { String[] p = l.trim().split(","); if (p.length < 12) return null; Row r = new Row(); r.unix = Long.parseLong(p[0]); r.build = p[1]; r.seconds = Integer.parseInt(p[2]); r.nMg = Integer.parseInt(p[3]); r.nH10Clean = Integer.parseInt(p[4]); r.nPaired = Integer.parseInt(p[5]);
                r.offsetS = d(p[6]); r.timingSdMs = d(p[7]); r.rrSdMs = d(p[8]); r.rrBiasMs = d(p[9]); r.hrMg = d(p[10]); r.hrH10 = d(p[11]); return r; } catch (Exception e) { return null; }
        }
        private static double d(String s) { return s.equals("NaN") ? Double.NaN : Double.parseDouble(s); }
    }

    /** Stretches {start s, end s} where the strap's quality is 3 for at least minSec seconds (the rule the strip's beats are found under). */
    static double[][] cleanRuns(byte[] quality, double fs, double minSec) {
        List<double[]> out = new ArrayList<double[]>(); int n = quality.length, i = 0;
        while (i < n) {
            if (quality[i] < 3) { i++; continue; }
            int j = i; while (j < n && quality[j] >= 3) j++;
            if ((j - i) / fs >= minSec) out.add(new double[] { i / fs, j / fs });
            i = j;
        }
        return out.toArray(new double[out.size()][]);
    }

    /** One reading against its H10 file. Null when the strip has too few beats or the H10 file cannot be read. */
    static Row one(File report, File dir, String build) {
        try {
            long unix = unixOf(report); File bin = findBin(dir, unix); if (bin == null) return null;
            byte[] raw = java.nio.file.Files.readAllBytes(bin.toPath()); List<byte[]> mine = new ArrayList<byte[]>();
            for (byte[] f : ProAnalysis.frames(raw)) if (f.length == 1584 && (f[9] & 0xFF) == 16 && ProAnalysis.crcOk(f)) mine.add(f);
            if (mine.size() < 5) return null;
            EcgR16Analyzer.Strip s = EcgR16Analyzer.stripQuiet(mine); if (s == null || s.beats.length < 30) return null;
            double secs = s.mv.length / 500.0; File hf = findH10(dir, s.startUnix > 0 ? s.startUnix : unix, secs); if (hf == null) return null;
            double[][] h = H10Compare.read(hf); if (h == null) return null;
            ProAnalysis.Result mg = new ProAnalysis.Result(); mg.beatTimes = new double[s.beats.length]; for (int i = 0; i < s.beats.length; i++) mg.beatTimes[i] = s.beats[i] / 500.0;
            H10Compare.Result c = H10Compare.compare(mg, h, cleanRuns(s.quality, 500.0, 5.0)); if (c == null) return null;
            Row r = new Row(); r.unix = unix; r.build = build; r.seconds = (int) Math.round(secs); r.nMg = c.nMg; r.nH10Clean = c.nH10Clean; r.nPaired = c.nPaired; r.offsetS = c.offsetS;
            r.timingSdMs = c.timingSdMs; r.rrSdMs = c.rrDiffSdMs; r.rrBiasMs = c.rrDiffMedianMs; r.hrMg = c.hrMg; r.hrH10 = c.hrH10;
            return r;
        } catch (Throwable t) { return null; }
    }

    // ------------------------------------------------------------------ the cache
    static List<Row> readCache(File dir) {
        List<Row> out = new ArrayList<Row>(); String t = BeatEdits.read(new File(dir, FILE)); if (t == null) return out;
        for (String l : t.split("\n")) { Row r = Row.parse(l); if (r != null) out.add(r); }
        return out;
    }

    static void writeCache(File dir, List<Row> rows) {
        StringBuilder b = new StringBuilder(); for (Row r : rows) b.append(r.line()).append('\n');
        try { java.io.FileOutputStream o = new java.io.FileOutputStream(new File(dir, FILE)); try { o.write(b.toString().getBytes("UTF-8")); } finally { o.close(); } } catch (Exception ignored) { }
    }

    static boolean hasH10(File report, File dir) {
        long u = unixOf(report); if (u <= 0) return false;
        try { return findH10(dir, u, 90) != null; } catch (Throwable t) { return false; }
    }

    // ------------------------------------------------------------------ the totals
    static final class Total {
        int readings, found, missed, extra, nMg, nH10; double foundPct = Double.NaN, extraPct = Double.NaN, timingSdMs = Double.NaN, rrSdMs = Double.NaN, rrBiasMs = Double.NaN, worstFoundPct = Double.NaN;
    }

    static Total total(List<Row> rows) {
        Total t = new Total(); List<Double> tsd = new ArrayList<Double>(), rsd = new ArrayList<Double>(), rb = new ArrayList<Double>(); t.worstFoundPct = 101;
        for (Row r : rows) {
            if (r.nPaired < 20 || r.nH10Clean < 20) continue;
            t.readings++; t.found += r.nPaired; t.missed += r.missed(); t.extra += r.extra(); t.nMg += r.nMg; t.nH10 += r.nH10Clean;
            double fp = 100.0 * r.nPaired / r.nH10Clean; if (fp < t.worstFoundPct) t.worstFoundPct = fp;
            if (!Double.isNaN(r.timingSdMs)) tsd.add(r.timingSdMs); if (!Double.isNaN(r.rrSdMs)) rsd.add(r.rrSdMs); if (!Double.isNaN(r.rrBiasMs)) rb.add(r.rrBiasMs);
        }
        if (t.readings == 0) { t.worstFoundPct = Double.NaN; return t; }
        t.foundPct = 100.0 * t.found / t.nH10; t.extraPct = 100.0 * t.extra / Math.max(1, t.nMg);
        t.timingSdMs = med(tsd); t.rrSdMs = med(rsd); t.rrBiasMs = med(rb);
        return t;
    }

    private static double med(List<Double> a) {
        if (a.isEmpty()) return Double.NaN; double[] v = new double[a.size()]; for (int i = 0; i < v.length; i++) v[i] = a.get(i); java.util.Arrays.sort(v);
        return v.length % 2 == 1 ? v[v.length / 2] : (v[v.length / 2 - 1] + v[v.length / 2]) / 2.0;
    }

    static String say(Total t) {
        if (t == null || t.readings == 0) return "No reading with a Polar H10 recording beside it has been checked yet.";
        return String.format(Locale.UK, "On %d readings with an H10 worn at the same time: the strap found %.1f %% of the H10's beats inside its clean stretches (worst reading %.1f %%), and %.1f %% of the strap's beats had no H10 beat beside them. "
                + "Between beats paired in a row, the strap's gap differs from the H10's by %.1f ms (median of each reading's spread), bias %+.1f ms. This says how well the strap's beat times match the H10; it is not a check of the shape of the wave.",
                t.readings, t.foundPct, t.worstFoundPct, t.extraPct, t.rrSdMs, t.rrBiasMs);
    }
}
