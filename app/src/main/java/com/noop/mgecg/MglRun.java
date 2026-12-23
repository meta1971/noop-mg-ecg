package com.noop.mgecg;

// FILE VERSION 0.151.0 (23 Dec 2026): (MGLAB) NEW. Runs the pack through the installed analyser: one flushed line per recording, resumable. Pure Java; writes only the file it is given.

import java.io.*;
import java.util.*;

/** One self-check: every recording through the app's analyser, one flushed line each, resumable. An answer is the rhythm word and the shown heart rate. */
final class MglRun {
    static final class Ans { String id, word; double hr; Ans(String i, String w, double h) { id = i; word = w; hr = h; } }
    interface Gate { boolean go(); }      // false = stop now (cancel, a reading starts, battery low); the finished lines stay

    static Ans answer(MglPack p, MglPack.Rec r) {
        try {
            EcgR16Analyzer.Result x = EcgR16Analyzer.analyse(MglFrames.frames(MglFrames.to500(p.uv(r), r.fs)));
            return new Ans(r.id, EcgReport.rhythmTile(x)[0], EcgReport.reportHr(x));
        } catch (Throwable t) { return new Ans(r.id, "ERR " + t.getClass().getSimpleName(), Double.NaN); }
    }
    static String line(Ans a) { return a.id + "\t" + a.word + "\t" + (Double.isNaN(a.hr) ? "" : String.format(Locale.US, "%.2f", a.hr)) + "\n"; }
    /** Whole lines of an earlier file; a torn last line is dropped. */
    static Map<String, Ans> read(File f) throws IOException {
        if (f == null || !f.isFile()) return new LinkedHashMap<>();
        ByteArrayOutputStream o = new ByteArrayOutputStream(); try (InputStream in = new FileInputStream(f)) { byte[] b = new byte[65536]; for (int k; (k = in.read(b)) > 0; ) o.write(b, 0, k); }
        return parse(o.toString("UTF-8"));
    }
    static Map<String, Ans> parse(String s) {
        Map<String, Ans> m = new LinkedHashMap<>(); int e = s.lastIndexOf('\n');
        if (e >= 0) for (String l : s.substring(0, e).split("\n")) { String[] c = l.split("\t", -1); if (c.length == 3 && !l.startsWith("#")) try { m.put(c[0], new Ans(c[0], c[1], c[2].isEmpty() ? Double.NaN : Double.parseDouble(c[2]))); } catch (NumberFormatException ignored) { } }
        return m;
    }
    /** The first line of a result file without its '# ', "" when there is none: which app, which pack, which run. */
    static String head(File f) {
        if (f == null || !f.isFile()) return "";
        try (BufferedReader in = new BufferedReader(new InputStreamReader(new FileInputStream(f), "UTF-8"))) { String l = in.readLine(); return l != null && l.startsWith("# ") ? l.substring(2) : ""; } catch (IOException e) { return ""; }
    }
    /** Runs what is missing in out; true = complete. A file with another head (another app version, pack or run) is started afresh: answers of two versions never mix. */
    static boolean run(MglPack p, String head, File out, Gate gate) throws IOException {
        Map<String, Ans> have = head.equals(head(out)) ? read(out) : new LinkedHashMap<>(); File t = new File(out.getPath() + ".part");
        try (Writer w = new OutputStreamWriter(new FileOutputStream(t), "UTF-8")) { w.write("# " + head + "\n"); for (Ans a : have.values()) w.write(line(a)); }
        if (!t.renameTo(out)) throw new IOException("the result file could not be written");
        try (Writer w = new OutputStreamWriter(new FileOutputStream(out, true), "UTF-8")) { for (MglPack.Rec r : p.recs) { if (have.containsKey(r.id)) continue; if (gate != null && !gate.go()) return false; w.write(line(answer(p, r))); w.flush(); } }
        return true;
    }
    static boolean same(Ans a, String word, double hr) { return a.word.equals(word) && (Double.isNaN(a.hr) ? Double.isNaN(hr) : Math.abs(a.hr - hr) < 0.5); }
}
