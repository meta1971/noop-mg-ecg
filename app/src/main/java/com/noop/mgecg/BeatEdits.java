package com.noop.mgecg;

// FILE VERSION 0.101.0 (29 Nov 2026): NEW. Hand corrections to the beats of one saved strip: relabel a beat (normal, early or odd, noise), delete a false one, add a missed one, then the heart-rate variability of what is left.
// The corrected list lives in a small text file beside the report (<report>.beats); the report, the raw file and every stored number are left as they were. Pure Java (no Android classes), so it is tested off the phone.
// Rule for the numbers: only intervals between two NORMAL beats that sit next to each other count, 300 to 2000 ms, and an interval that has a deleted beat between its two ends is left out (a deleted beat may have been a real one).

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.TreeMap;
import java.util.TreeSet;

final class BeatEdits {
    static final byte N = 0, V = 1, X = 2;        // normal, early or odd-shaped, noise
    static final String[] WORD = { "normal", "early or odd", "noise" };

    private final int[] orig;
    private final TreeMap<Integer, Byte> cur = new TreeMap<Integer, Byte>();
    private final TreeSet<Integer> deleted = new TreeSet<Integer>(), added = new TreeSet<Integer>();

    BeatEdits(int[] beats) {
        orig = beats == null ? new int[0] : beats.clone();
        for (int b : orig) cur.put(b, N);
    }

    int size() { return cur.size(); }
    boolean edited() { return !deleted.isEmpty() || !added.isEmpty() || anyLabel(); }
    private boolean anyLabel() { for (byte b : cur.values()) if (b != N) return true; return false; }

    int[] idx() { int[] a = new int[cur.size()]; int k = 0; for (int i : cur.keySet()) a[k++] = i; return a; }
    byte[] lab() { byte[] a = new byte[cur.size()]; int k = 0; for (byte b : cur.values()) a[k++] = b; return a; }

    boolean has(int i) { return cur.containsKey(i); }
    byte labelAt(int i) { Byte b = cur.get(i); return b == null ? N : b; }
    void label(int i, byte l) { if (cur.containsKey(i) && l >= N && l <= X) cur.put(i, l); }
    void delete(int i) { if (!cur.containsKey(i)) return; cur.remove(i); if (added.remove(i)) return; deleted.add(i); }
    /** Adds a beat; false when one is within 100 ms (50 samples) already. */
    boolean add(int i, byte l) {
        Integer lo = cur.floorKey(i), hi = cur.ceilingKey(i);
        if ((lo != null && i - lo < 50) || (hi != null && hi - i < 50)) return false;
        cur.put(i, l); if (!deleted.remove(i)) added.add(i); return true;
    }
    /** Index of the beat nearest to sample s within tol samples, or -1. */
    int nearest(int s, int tol) {
        Integer lo = cur.floorKey(s), hi = cur.ceilingKey(s); int best = -1, bd = tol + 1;
        if (lo != null && s - lo < bd) { bd = s - lo; best = lo; }
        if (hi != null && hi - s < bd) { best = hi; }
        return best;
    }
    void reset() { cur.clear(); deleted.clear(); added.clear(); for (int b : orig) cur.put(b, N); }

    // ------------------------------------------------------------------ the numbers
    static final class Stats {
        int kept, normal, early, noise, deleted, added, nn, pairs;
        double meanRrMs = Double.NaN, hrBpm = Double.NaN, sdnnMs = Double.NaN, rmssdMs = Double.NaN, pnn50 = Double.NaN, sd1Ms = Double.NaN, sd2Ms = Double.NaN;
    }

    Stats stats(double fs) {
        Stats s = new Stats(); s.kept = cur.size(); s.deleted = deleted.size(); s.added = added.size();
        int n = cur.size(); int[] ix = idx(); byte[] lb = lab();
        for (byte b : lb) { if (b == N) s.normal++; else if (b == V) s.early++; else s.noise++; }
        double[] rr = new double[n]; boolean[] ok = new boolean[n];      // rr[i] = interval from beat i to beat i+1
        for (int i = 0; i + 1 < n; i++) {
            double ms = (ix[i + 1] - ix[i]) * 1000.0 / fs;
            boolean span = deleted.higher(ix[i]) != null && deleted.higher(ix[i]) < ix[i + 1];
            ok[i] = lb[i] == N && lb[i + 1] == N && !span && ms >= 300.0 && ms <= 2000.0; rr[i] = ms;
        }
        double[] nn = new double[n]; int m = 0; for (int i = 0; i + 1 < n; i++) if (ok[i]) nn[m++] = rr[i];
        s.nn = m; if (m < 2) return s;
        double sum = 0; for (int i = 0; i < m; i++) sum += nn[i]; double mean = sum / m; s.meanRrMs = mean; s.hrBpm = 60000.0 / mean;
        double ss = 0; for (int i = 0; i < m; i++) ss += (nn[i] - mean) * (nn[i] - mean); s.sdnnMs = Math.sqrt(ss / (m - 1));
        double d2 = 0, dm = 0; int dn = 0, over = 0;
        for (int i = 0; i + 2 < n; i++) if (ok[i] && ok[i + 1]) { double d = rr[i + 1] - rr[i]; d2 += d * d; dm += d; dn++; if (Math.abs(d) > 50.0) over++; }
        s.pairs = dn; if (dn < 2) return s;
        s.rmssdMs = Math.sqrt(d2 / dn); s.pnn50 = 100.0 * over / dn;
        double mdm = dm / dn, v = 0; for (int i = 0; i + 2 < n; i++) if (ok[i] && ok[i + 1]) { double d = rr[i + 1] - rr[i] - mdm; v += d * d; }
        s.sd1Ms = Math.sqrt(v / (dn - 1) / 2.0); double t = 2.0 * s.sdnnMs * s.sdnnMs - s.sd1Ms * s.sd1Ms; s.sd2Ms = t > 0 ? Math.sqrt(t) : Double.NaN;
        return s;
    }

    /** Text for the sheet. */
    static String describe(Stats s) {
        StringBuilder b = new StringBuilder();
        b.append(s.kept).append(" beats kept: ").append(s.normal).append(" normal, ").append(s.early).append(" early or odd, ").append(s.noise).append(" noise. ")
         .append(s.deleted).append(" deleted, ").append(s.added).append(" added by hand.\n");
        if (Double.isNaN(s.rmssdMs)) { b.append("Not enough normal-to-normal intervals next to each other (").append(s.nn).append(" intervals, ").append(s.pairs).append(" pairs) for variability."); return b.toString(); }
        b.append(String.format(Locale.UK, "From %d intervals (%d neighbouring pairs):\nMean gap %.0f ms (%.0f bpm)\nSDNN %.0f ms\nRMSSD %.0f ms\npNN50 %.0f %%\nSD1 %.0f ms, SD2 %.0f ms", s.nn, s.pairs, s.meanRrMs, s.hrBpm, s.sdnnMs, s.rmssdMs, s.pnn50, s.sd1Ms, s.sd2Ms));
        return b.toString();
    }

    // ------------------------------------------------------------------ the file beside the report
    /** One line per change: "L index 0|1|2" (label), "D index" (deleted original), "A index 0|1|2" (added). */
    String save() {
        StringBuilder b = new StringBuilder("beats-v1\n");
        for (int d : deleted) b.append("D ").append(d).append('\n');
        for (int a : added) b.append("A ").append(a).append(' ').append(labelAt(a)).append('\n');
        for (java.util.Map.Entry<Integer, Byte> e : cur.entrySet()) if (e.getValue() != N && !added.contains(e.getKey())) b.append("L ").append(e.getKey()).append(' ').append(e.getValue()).append('\n');
        return b.toString();
    }

    /** Applies a saved text to the original beats; unreadable lines are skipped. */
    static BeatEdits load(int[] beats, String text) {
        BeatEdits e = new BeatEdits(beats);
        if (text == null) return e;
        for (String line : text.split("\n")) {
            String[] p = line.trim().split(" ");
            try {
                if (p.length >= 2 && p[0].equals("D")) e.delete(Integer.parseInt(p[1]));
                else if (p.length >= 3 && p[0].equals("A")) e.add(Integer.parseInt(p[1]), Byte.parseByte(p[2]));
                else if (p.length >= 3 && p[0].equals("L")) e.label(Integer.parseInt(p[1]), Byte.parseByte(p[2]));
            } catch (NumberFormatException ignored) { }
        }
        return e;
    }

    static String read(java.io.File f) {
        try {
            if (f == null || !f.isFile() || f.length() > 200000) return null;
            java.io.FileInputStream in = new java.io.FileInputStream(f);
            try { byte[] b = new byte[(int) f.length()]; int o = 0, k; while (o < b.length && (k = in.read(b, o, b.length - o)) > 0) o += k; return new String(b, 0, o, "UTF-8"); } finally { in.close(); }
        } catch (Exception e) { return null; }
    }

    /** Writes the text; an unedited list removes the file. Returns false when it could not be written. */
    static boolean write(java.io.File f, BeatEdits e) {
        try {
            if (f == null) return false;
            if (!e.edited()) { if (f.exists()) return f.delete(); return true; }
            java.io.FileOutputStream out = new java.io.FileOutputStream(f);
            try { out.write(e.save().getBytes("UTF-8")); } finally { out.close(); }
            return true;
        } catch (Exception x) { return false; }
    }
}
