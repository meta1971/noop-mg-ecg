package com.noop.mgecg;

// FILE VERSION 0.151.0 (23 Dec 2026): (TAGAFTER) a tag set after the reading is used, and a changed tags file moves the stored readings to their new class without reading the reports again.
// FILE VERSION 0.122.0 (7 Dec 2026, B122E): META also keeps ecg-rhythm (the HRV usual takes Regular and Early beats readings only) and ecg-hrvn (NN pairs behind ecg-hrv), and the text
//   'Heartbeats found N in clean stretches' (hbeats: an older report's upper bound of its NN pairs); with
//   Baseline.VERSION B4 in the header the store is made again once from the reports.
// FILE VERSION 0.117.0 (6 Dec 2026): (B1) NEW. The readings behind "your usual" (Baseline): one line per saved report in baseline_readings.csv beside the reports, holding what the
//   report itself says (meta tags ecg-grade, ecg-hr, ecg-hrv, ecg-noise, ecg-r, ecg-rm, ecg-qt, ecg-qtm, ecg-rr, ecg-ver, ecg-uv and, from 0.117.0, ecg-pr, ecg-qrs, ecg-qtc; older
//   reports are back-filled from the report text with the readings-table and Trends patterns) and the posture tag. The reading notes (copy, lead run, afe_health, strap corner,
//   pro_pole_hz, scale) are read again whenever reading_notes.csv changes, so a note written after the report (afe_health, pro_pole_hz) is never missed. Microvolt numbers are kept
//   at the scale each reading was made with and re-based to the scale in use now on load (Baseline.fromStored). Worker threads only (the 0.113.0 'not responding' lesson): on the
//   main thread load() returns the last list built and never reads a file. Reads and writes only this app's own folder; nothing is sent anywhere. Not a diagnosis.
// FILE VERSION 0.117.0 (6 Dec 2026): (review) the built list is volatile and the main thread reads it without taking the lock (a worker holds it for the whole cold parse).

import android.content.Context;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;
import java.util.TreeMap;

final class BaselineStore {
    private BaselineStore() {}

    static final String FILE = "baseline_readings.csv";
    /** Store format; with Baseline.VERSION in the header, a change of either rebuilds the store from the reports. */
    static final String FORMAT = "1";
    /** The meta tags kept (names without "ecg-"). */
    static final String[] META = { "grade", "hr", "hrv", "noise", "r", "rm", "qt", "qtm", "rr", "ver", "uv", "pr", "qrs", "qtc", "rhythm", "hrvn" };      // 0.122.0: + rhythm, hrvn

    /** What one report says, as stored (one line). */
    static final class Entry {
        long ts, len, mtime; String posture = "";
        final Map<String, String> meta = new LinkedHashMap<String, String>();
        final Map<String, Double> text = new LinkedHashMap<String, Double>();
    }

    private static final Object LOCK = new Object();
    private static String tagsSeen = "";      // 0.151.0 TAGAFTER: under LOCK: the tags file the postures were last taken from
    private static TreeMap<Long, Entry> entries;          // under LOCK: the store as last read or built
    private static File entriesDir; private static long storeMtime = -1;
    private static volatile List<Baseline.Reading> built = Collections.emptyList(); private static String builtKey = "";      // review: volatile, read without the lock on the main thread

    // ------------------------------------------------------------------ Android entry points (interfaces published for 0.117.0)

    /** Worker thread: the readings of every saved report in dir, oldest first, at the scale in use now; reports newer than the store's last line are added first. Never null, never throws. */
    static List<Baseline.Reading> load(Context c, File dir) {
        if (dir == null) return Collections.emptyList();
        if (onMainThread()) return built;      // never parse on the main thread, and never wait for the lock a worker holds while it parses (review)
        try { return sync(dir, appCopy(), ScaleSetting.uv(), TimeZone.getDefault(), -1L); } catch (Throwable t) { return built; }
    }

    /** Worker thread: after the post-reading notes (afe_health, pro_pole_hz) were written: that reading's report and notes are read again (and any report the store lacks is added). */
    static void refresh(Context c, File dir, long startSec) {
        if (dir == null || onMainThread()) return;
        try { sync(dir, appCopy(), ScaleSetting.uv(), TimeZone.getDefault(), startSec); } catch (Throwable ignored) { }
    }

    static String appCopy() { return BuildConfig.COPY_C ? "C" : BuildConfig.COPY_B ? "B" : "A"; }

    static boolean onMainThread() {
        try { return android.os.Looper.getMainLooper() != null && android.os.Looper.getMainLooper() == android.os.Looper.myLooper(); } catch (Throwable t) { return false; }      // off the phone (tests): never the main thread
    }

    // ------------------------------------------------------------------ pure core (tested off the phone)

    /** Brings the store up to date with the reports in dir and returns the readings (oldest first). refreshTs > 0: the report within 30 s of it is read again. */
    static List<Baseline.Reading> sync(File dir, String appCopy, double uvNow, TimeZone tz, long refreshTs) {
        synchronized (LOCK) {
            File store = new File(dir, FILE);
            if (entries == null || !dir.equals(entriesDir) || store.lastModified() != storeMtime) { entries = readStore(store); entriesDir = dir; storeMtime = store.lastModified(); }
            boolean changed = false;
            File[] all = dir.listFiles(); Map<Long, File> files = new HashMap<Long, File>();
            if (all != null) for (File f : all) { long t = tsOf(f.getName()); if (t > 0) files.put(t, f); }
            for (java.util.Iterator<Long> it = entries.keySet().iterator(); it.hasNext(); ) if (!files.containsKey(it.next())) { it.remove(); changed = true; }      // report deleted
            List<Long> todo = new ArrayList<Long>(files.keySet()); Collections.sort(todo, Collections.<Long>reverseOrder());      // newest first
            Map<Long, String> tags = null;
            for (long t : todo) {
                File f = files.get(t); Entry e = entries.get(t);
                boolean again = e == null || e.len != f.length() || e.mtime != f.lastModified() || (refreshTs > 0 && Math.abs(t - refreshTs) <= 30L);
                if (!again) continue;
                if (tags == null) tags = loadTags(dir);
                Entry n = parse(f, t, tags);
                if (n == null) { if (e != null) { entries.remove(t); changed = true; } continue; }      // a late tail or an unreadable file is not a reading
                entries.put(t, n); changed = true;
            }
            // 0.151.0 TAGAFTER begin
            File tf = new File(dir, "reading_tags.csv"); String tk = dir + "|" + tf.lastModified() + "|" + tf.length();
            if (!tk.equals(tagsSeen) && tf.exists() && tf.length() <= 2000000) {      // a tag was set or changed since: the stored readings follow, no report is read again
                if (tags == null) tags = loadTags(dir);
                for (Entry e : entries.values()) { String p = clean(tagNear(tags, e.ts)); if (!p.equals(e.posture == null ? "" : clean(e.posture))) { e.posture = p; changed = true; } }
            }
            tagsSeen = tk;
            // 0.151.0 TAGAFTER end
            if (changed) { writeStore(store, entries); storeMtime = store.lastModified(); }
            File nf = new File(dir, "reading_notes.csv");
            String key = Baseline.VERSION + "|" + entries.size() + "|" + (entries.isEmpty() ? 0 : entries.lastKey()) + "|" + storeMtime + "|" + nf.lastModified() + "|" + nf.length()
                    + "|" + uvNow + "|" + appCopy + "|" + (tz == null ? "" : tz.getID());
            if (!key.equals(builtKey) || changed) {
                Map<Long, Map<String, String>> notes = ReadingNotes.all(dir); Long[] nk = notes.keySet().toArray(new Long[0]);
                List<Baseline.Reading> out = new ArrayList<Baseline.Reading>(entries.size());
                for (Entry e : entries.values()) out.add(reading(e, notesNear(notes, nk, e.ts), appCopy, uvNow, tz));
                built = Collections.unmodifiableList(out); builtKey = key;
            }
            return built;
        }
    }

    /** The newest notes of the reading that started within 30 s of ts (the rule of ReadingNotes.forReading), or an empty map. */
    static Map<String, String> notesNear(Map<Long, Map<String, String>> notes, Long[] keys, long ts) {
        Map<String, String> best = null; long bd = 31;
        for (Long k : keys) { long d = Math.abs(k - ts); if (d < bd) { bd = d; best = notes.get(k); } }
        return best == null ? new HashMap<String, String>() : best;
    }

    /** One reading from a stored line and its notes (Baseline.fromStored: classes, method tags, re-base to uvNow). */
    static Baseline.Reading reading(Entry e, Map<String, String> notes, String appCopy, double uvNow, TimeZone tz) {
        Map<String, String> n = new HashMap<String, String>(notes == null ? new HashMap<String, String>() : notes);
        if (e.posture != null && !e.posture.isEmpty()) n.put("tag", e.posture);
        return Baseline.fromStored(e.ts, tz, n, e.meta, e.text, appCopy, uvNow);
    }

    /** The reading of one report: the head's meta tags and the text numbers. Null for a late tail ("0 of 3 seconds") or an unreadable file. */
    static Entry parse(File f, long ts, Map<Long, String> tags) {
        String txt = ReadingsTable.plain(f); if (txt == null || txt.isEmpty()) return null;
        String head = head(f, 16000); if (head == null || OwnRange.fragment(head)) return null;
        Entry e = new Entry(); e.ts = ts; e.len = f.length(); e.mtime = f.lastModified();
        fill(e, head, txt);
        e.posture = tags == null ? "" : tagNear(tags, ts);
        return e;
    }

    /** Fills an entry from a report's head (meta tags) and plain text (ReadingsTable.plain). Pure. */
    static void fill(Entry e, String head, String txt) {
        for (String k : META) { String v = OwnRange.meta(head, "ecg-" + k); if (v != null && !v.trim().isEmpty()) e.meta.put(k, clean(v)); }
        ReadingsTable.Row r = new ReadingsTable.Row(); ReadingsTable.fromText(r, txt);
        EcgSeg.Pt p = new EcgSeg.Pt(); EcgSeg.fromText(p, txt);
        if (!e.meta.containsKey("grade") && !"-".equals(r.grade)) e.meta.put("grade", r.grade);
        if (!e.meta.containsKey("hr") && !Double.isNaN(r.hr)) e.meta.put("hr", String.valueOf((long) Math.round(r.hr)));
        if (!e.meta.containsKey("hrv") && !Double.isNaN(r.rmssd)) e.meta.put("hrv", String.valueOf((long) Math.round(r.rmssd)));
        // intervals: the 0.117.0 tags when the report has them (the summary's own figures), else the report text (the readings-table / Trends patterns)
        put(e.text, "qrs", tagOr(e.meta, "qrs", p.v[EcgSeg.QRS])); put(e.text, "qtc", tagOr(e.meta, "qtc", p.v[EcgSeg.QTC])); put(e.text, "pr", tagOr(e.meta, "pr", p.v[EcgSeg.PR]));
        put(e.text, "p", p.v[EcgSeg.P]); put(e.text, "t", p.v[EcgSeg.T]); put(e.text, "st", p.v[EcgSeg.ST]); put(e.text, "tpe", p.v[EcgSeg.TPE]);
        double beats = ReadingsTable.grab(txt, "(\\d+) clean beats laid on top"); if (Double.isNaN(beats)) beats = r.beats;
        put(e.text, "beats", beats); put(e.text, "avgNoise", r.avgNoise); put(e.text, "rText", r.R);
        put(e.text, "hbeats", ReadingsTable.grab(txt, "Heartbeats found (\\d+) in clean stretches"));      // 0.122.0: for a report without ecg-hrvn, the upper bound of its NN pairs (Baseline.hrvOutWhy)
    }

    private static double tagOr(Map<String, String> meta, String k, double fallback) {
        String v = meta.get(k); if (v == null) return fallback;
        double d = Baseline.numOf(v); return Double.isNaN(d) && "-".equals(v.trim()) ? Double.NaN : Double.isNaN(d) ? fallback : d;      // "-" = the report measured it and withheld it
    }

    private static void put(Map<String, Double> m, String k, double v) { if (!Double.isNaN(v) && !Double.isInfinite(v)) m.put(k, v); }

    private static String clean(String v) { return v.replace('\t', ' ').replace('\n', ' ').replace(';', ',').replace('=', ':').trim(); }

    static long tsOf(String name) {
        if (name == null || !name.startsWith("ecg_report_") || !name.endsWith(".html")) return -1L;
        try { long t = Long.parseLong(name.substring(11, name.length() - 5)); return t > 1600000000L && t < 2000000000L ? t : -1L; } catch (NumberFormatException e) { return -1L; }
    }

    private static String head(File f, int max) {
        try { FileInputStream in = new FileInputStream(f); try { byte[] b = new byte[max]; int n = in.read(b); return n <= 0 ? null : new String(b, 0, n, "UTF-8"); } finally { in.close(); } } catch (Exception e) { return null; }
    }

    /** reading_tags.csv once (unix second -> posture tag), for ReadingTag.forReading's rule: the tag noted from 90 s before to 30 s after the start. */
    static Map<Long, String> loadTags(File dir) {
        Map<Long, String> m = new TreeMap<Long, String>();
        File f = new File(dir, "reading_tags.csv"); if (!f.exists() || f.length() > 2000000) return m;
        try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(f), "UTF-8"))) {
            String ln; while ((ln = br.readLine()) != null) { int c = ln.indexOf(','); if (c < 1) continue; try { m.put((long) Double.parseDouble(ln.substring(0, c)), ln.substring(c + 1).trim()); } catch (NumberFormatException ignored) { } }
        } catch (Exception ignored) { }
        return m;
    }

    static String tagNear(Map<Long, String> tags, long ts) {
        String best = ""; double bd = 1e9;
        // was: for (Map.Entry<Long, String> e : tags.entrySet()) { double d = e.getKey() - ts; if (d >= -90 && d <= 30 && Math.abs(d) < bd) { bd = Math.abs(d); best = e.getValue(); } }      // 0.151.0 TAGAFTER (was)
        for (Map.Entry<Long, String> e : tags.entrySet()) { double d = e.getKey() - ts; if (ReadingTag.isSet(e.getValue())) { if (Math.abs(d) <= 2) { bd = -1; best = ReadingTag.plain(e.getValue()); } continue; } if (d >= -90 && d <= 30 && Math.abs(d) < bd) { bd = Math.abs(d); best = e.getValue(); } }      // 0.151.0 TAGAFTER
        return best;
    }

    // ------------------------------------------------------------------ the file
    private static String header() { return "# baseline_readings format " + FORMAT + " rules " + Baseline.VERSION + ": ts, report length, report time, posture, meta k=v;..., text k=v;..."; }

    static TreeMap<Long, Entry> readStore(File f) {
        TreeMap<Long, Entry> m = new TreeMap<Long, Entry>();
        if (f == null || !f.exists() || f.length() > 20000000) return m;
        try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(f), "UTF-8"))) {
            String ln = br.readLine(); if (ln == null || !ln.equals(header())) return m;      // another format or rule version: rebuilt from the reports
            while ((ln = br.readLine()) != null) { Entry e = decode(ln); if (e != null) m.put(e.ts, e); }
        } catch (Exception e) { return new TreeMap<Long, Entry>(); }
        return m;
    }

    static void writeStore(File f, TreeMap<Long, Entry> m) {
        File tmp = new File(f.getParentFile(), f.getName() + ".tmp");
        try {
            Writer w = new OutputStreamWriter(new FileOutputStream(tmp), "UTF-8");
            try { w.write(header()); w.write('\n'); for (Entry e : m.values()) { w.write(encode(e)); w.write('\n'); } } finally { w.close(); }
            if (!tmp.renameTo(f)) { f.delete(); if (!tmp.renameTo(f)) tmp.delete(); }
        } catch (Exception e) { tmp.delete(); }
    }

    static String encode(Entry e) {
        StringBuilder b = new StringBuilder().append(e.ts).append('\t').append(e.len).append('\t').append(e.mtime).append('\t').append(clean(e.posture == null ? "" : e.posture)).append('\t');
        boolean first = true; for (Map.Entry<String, String> x : e.meta.entrySet()) { if (!first) b.append(';'); first = false; b.append(x.getKey()).append('=').append(x.getValue()); }
        b.append('\t'); first = true;
        for (Map.Entry<String, Double> x : e.text.entrySet()) { if (!first) b.append(';'); first = false; b.append(x.getKey()).append('=').append(String.format(Locale.US, "%.4f", x.getValue())); }
        return b.toString();
    }

    static Entry decode(String ln) {
        String[] p = ln.split("\t", -1); if (p.length < 6) return null;
        try {
            Entry e = new Entry(); e.ts = Long.parseLong(p[0]); e.len = Long.parseLong(p[1]); e.mtime = Long.parseLong(p[2]); e.posture = p[3];
            for (String kv : p[4].split(";")) { int i = kv.indexOf('='); if (i > 0) e.meta.put(kv.substring(0, i), kv.substring(i + 1)); }
            for (String kv : p[5].split(";")) { int i = kv.indexOf('='); if (i > 0) { double d = Baseline.numOf(kv.substring(i + 1)); if (!Double.isNaN(d)) e.text.put(kv.substring(0, i), d); } }
            return e;
        } catch (Exception x) { return null; }
    }

    /** For tests: forget what is held in memory (the file stays). */
    // was: static void forget() { synchronized (LOCK) { entries = null; entriesDir = null; storeMtime = -1; built = Collections.emptyList(); builtKey = ""; } }      // 0.151.0 TAGAFTER (was)
    static void forget() { synchronized (LOCK) { tagsSeen = ""; entries = null; entriesDir = null; storeMtime = -1; built = Collections.emptyList(); builtKey = ""; } }      // 0.151.0 TAGAFTER
}
