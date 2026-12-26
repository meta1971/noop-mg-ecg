package com.noop.mgecg;

// FILE VERSION 0.155.0 (25 Dec 2026): (BELTLIVE) NEW. One marked moment of the page 'Belt live': its words, and its file h10_events_moment_<unix s>.csv: the belt's ECG from 60 s before to 60 s after (at most
//   5 minutes in all, about 60 KB for 2 minutes), the beats in it, and what was marked. The name begins with h10_events_, so the export of everything, the ECG export, the backups and the weekly zip take it by
//   the rules they already have; the nightly archive leaves it unpacked in the folder. Nothing here deletes a file. Pure Java.

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

final class BeltMoment {
    static final String PREFIX = "h10_events_moment_", SUFFIX = ".csv", HEAD = "MG_BELT_MOMENT,1";
    static final int MAX_S = 300, A_DAY = 40;

    int kind, beats, still = -1; long whenMs; double from, to, rate, top, before; String word = "";      // from / to: seconds after the file's first sample
    double fs; float[] v = new float[0], t = new float[0];                                               // microvolts and seconds after the first sample; NaN = a hole
    double[] bt = new double[0]; int[] bf = new int[0];                                                  // beats: time, 0 usual / 1 early / 2 in a fast run

    static String name(long whenMs) { return PREFIX + whenMs / 1000L + SUFFIX; }
    static long stamp(String n) { if (n == null || !n.startsWith(PREFIX) || !n.endsWith(SUFFIX)) return -1L; try { return Long.parseLong(n.substring(PREFIX.length(), n.length() - SUFFIX.length())); } catch (NumberFormatException e) { return -1L; } }

    /** The moment cut out of the engine's ring. */
    static BeltMoment of(BeltLive g, BeltLive.Event e) {
        BeltMoment m = new BeltMoment(); double a = e.from - BeltLive.SIDE, z = Math.min(e.to + BeltLive.SIDE, a + MAX_S); int n = 130 * (MAX_S + 5); float[] v = new float[n], t = new float[n]; int c = g.window(a, z, v, t);
        double t0 = c > 0 ? t[0] : 0; m.v = java.util.Arrays.copyOf(v, c); m.t = java.util.Arrays.copyOf(t, c); for (int i = 0; i < c; i++) m.t[i] -= t0;
        m.kind = e.kind; m.beats = e.beats; m.still = e.still; m.whenMs = e.ms; m.from = e.from - a - t0; m.to = e.to - a - t0; m.rate = e.rate; m.top = e.top; m.before = e.before; m.word = clean(e.word); m.fs = BeltLive.FS;
        List<BeltLive.Beat> b = g.between(a + t0, z); m.bt = new double[b.size()]; m.bf = new int[b.size()]; for (int i = 0; i < b.size(); i++) { m.bt[i] = b.get(i).t - a - t0; m.bf[i] = b.get(i).fast ? 2 : b.get(i).early ? 1 : 0; }
        return m;
    }

    static String clean(String w) { if (w == null) return ""; String s = w.replaceAll("[\\s,]+", " ").trim(); return s.length() > 60 ? s.substring(0, 60) : s; }

    String save() {
        StringBuilder b = new StringBuilder(HEAD).append('\n');
        b.append(String.format(Locale.US, "kind,%d\nwhen_ms,%d\nfrom_s,%.3f\nto_s,%.3f\nbeats,%d\nrate,%.2f\nfastest,%.2f\nusual_gap_s,%.3f\nstill,%d\nword,%s\n", kind, whenMs, from, to, beats, rate, top, before, still, word));
        for (int i = 0; i < bt.length; i++) b.append(String.format(Locale.US, "beat,%.3f,%d\n", bt[i], bf[i]));
        for (int i = 0; i < v.length; ) {      // one row a second: first time, step (ms), then the microvolts
            if (Float.isNaN(v[i])) { i++; continue; }
            int z = i; while (z < v.length && z - i < 130 && !Float.isNaN(v[z])) z++; double st = z - i > 1 ? (t[z - 1] - t[i]) * 1000.0 / (z - i - 1) : 1000 / BeltLive.FS;
            b.append(String.format(Locale.US, "uv,%.4f,%.4f,", t[i], st)); for (int k = i; k < z; k++) { if (k > i) b.append(' '); b.append(Math.round(v[k])); } b.append('\n'); i = z;
        }
        return b.append("END\n").toString();
    }

    /** Null when the text is of another version, cut off or not readable. */
    static BeltMoment load(String s) {
        try {
            if (s == null || !s.startsWith(HEAD + "\n") || !s.endsWith("END\n")) return null; BeltMoment m = new BeltMoment(); int cap = 130 * (MAX_S + 10), c = 0; float[] v = new float[cap], t = new float[cap]; List<double[]> bs = new ArrayList<double[]>();
            for (String l : s.split("\n")) {
                int k = l.indexOf(','); if (k < 0) continue; String key = l.substring(0, k), x = l.substring(k + 1);
                if (key.equals("kind")) m.kind = Integer.parseInt(x); else if (key.equals("when_ms")) m.whenMs = Long.parseLong(x); else if (key.equals("from_s")) m.from = Double.parseDouble(x); else if (key.equals("to_s")) m.to = Double.parseDouble(x);
                else if (key.equals("beats")) m.beats = Integer.parseInt(x); else if (key.equals("rate")) m.rate = Double.parseDouble(x); else if (key.equals("fastest")) m.top = Double.parseDouble(x); else if (key.equals("usual_gap_s")) m.before = Double.parseDouble(x);
                else if (key.equals("still")) m.still = Integer.parseInt(x); else if (key.equals("word")) m.word = x;
                else if (key.equals("beat")) { String[] q = x.split(","); bs.add(new double[] {Double.parseDouble(q[0]), Integer.parseInt(q[1])}); }
                else if (key.equals("uv")) {
                    String[] q = x.split(",", 3), u = q[2].split(" "); double a = Double.parseDouble(q[0]), st = Double.parseDouble(q[1]) / 1000; if (c + u.length + 1 > cap) return null;
                    if (c > 0 && a - t[c - 1] > 0.02) { t[c] = (float) a; v[c++] = Float.NaN; }
                    for (int i = 0; i < u.length; i++) { t[c] = (float) (a + i * st); v[c++] = Integer.parseInt(u[i]); }
                }
            }
            m.v = java.util.Arrays.copyOf(v, c); m.t = java.util.Arrays.copyOf(t, c); m.bt = new double[bs.size()]; m.bf = new int[bs.size()]; for (int i = 0; i < bs.size(); i++) { m.bt[i] = bs.get(i)[0]; m.bf[i] = (int) bs.get(i)[1]; }
            return m;
        } catch (RuntimeException e) { return null; }
    }

    // ------------------------------------------------------------------ words
    static final String NOT = "Not a diagnosis.";
    static final String ALARM = "This is not a heart alarm. With chest pain, fainting or trouble breathing call 999.";
    /** 'Fast run, 7 s, about 135 a minute.' */
    static String what(int kind, double secs, double rate, int beats, String word) {
        if (kind == BeltLive.RUN) return "Fast run, " + (secs >= 90 ? Math.round(secs / 60) + " min" : Math.max(1, Math.round(secs)) + " s") + ", about " + 5 * Math.round(rate / 5) + " a minute.";
        if (kind == BeltLive.FEW) return beats + " early beats in a row.";
        if (kind == BeltLive.GAP) return String.format(Locale.UK, "Long gap, %.1f s between two beats.", rate);
        return word == null || word.isEmpty() ? "Your mark." : "Your mark: " + word;
    }
    String what() { return what(kind, to - from, rate, beats, word); }
    String line() { return kind == BeltLive.MARK ? what() : what() + " " + NOT; }
}
