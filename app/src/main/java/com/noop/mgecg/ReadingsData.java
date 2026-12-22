package com.noop.mgecg;

// FILE VERSION 0.148.0 (21 Dec 2026): (L) the Readings library: head() also keeps ecg-strap, ecg-early, ecg-hrv, ecg-hrvn and ecg-rr; load() reads every lead packet this copy holds (all straps, for the session card) and the ECG history's exact HR and inverted flag (prefs, newest 200, read only); build() fills each row's library fields (ReadingsLib.fill: notes dur_s / result / strap_hr / pro_inverted / labq_ / user_test, LabMark's reason through the Baseline reading, the H10 files of the folder listing) before stamp(). Still nothing written.
// FILE VERSION 0.147.0 (19 Dec 2026): (M1) a reading whose Baseline numbers meet LabMark's test-signal rule (RMSSD 2 ms or less over 30 or more pairs) also goes to the Lab shelf, badge LAB (ReadingsIndex.markLab147, before stamp()); the time and strap rules stay in stamp().
// FILE VERSION 0.123.0 (7 Dec 2026, READUX): NEW. The rows of the Readings page, built from what the app already holds, off the main thread and kept:
//   the report files ecg_report_<s>.html (late tails left out, HealthModel's rule) and their heads (ecg-grade, ecg-hr, ecg-rhythm, ecg-sum, ecg-sum1; each head read once, cached by
//   name|time|length as HealthModel does); QTc Fridericia and R from BaselineStore (the store behind 'your usual': the 0.117.0 tags or the report text, R re-based to the scale in use
//   now, as Trends shows them); reading_notes.csv (lead_run, run, where, pos, bp_before, bp_after; ReadingNotes.all, the reading within 30 s); reading_tags.csv (the posture tag,
//   ReadingTag's rule: 90 s before to 30 s after the start; else the note "tag"); this copy's lead packets (LeadStore, the run's key and role for the result card, matched within 30 s).
//   Nothing is written except what BaselineStore.load writes today. No field is invented: a value the files do not hold stays empty.

import android.content.Context;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;

final class ReadingsData {
    private ReadingsData() {}

    /** A lead packet of this copy, reduced to what the page needs (the packets themselves are large). */
    // was: static final class Lead { long startMs; String key = "", run = "", role = ""; }      // 0.148.0 L (was)
    static final class Lead { long startMs; String key = "", run = "", role = ""; String letter = ""; long triAt; double hr = Double.NaN, noise = Double.NaN, leadOn = Double.NaN; int clean; }      // 0.148.0 L: + the copy letter and the packet's numbers (the session card)

    static final class Snap { final List<ReadingsIndex.Item> items; final String key; Snap(List<ReadingsIndex.Item> i, String k) { items = Collections.unmodifiableList(i); key = k; } }

    private static final Object LOCK = new Object();
    private static volatile Snap last;
    private static String leadsKey = ""; private static List<Lead> leadsHeld = new ArrayList<Lead>();      // under LOCK
    private static List<Lead> allHeld148 = new ArrayList<Lead>();      // 0.148.0 L: every packet this copy holds (all straps), under LOCK
    private static final HashMap<String, String[]> HEADS = new HashMap<String, String[]>();      // name|lastModified|length -> {grade, hr, rhythm, sum, sum1} or {null} for a late tail

    /** The last rows built (any thread; never reads a file). Null before the first load. */
    static Snap held() { return last; }

    /** Worker thread: the rows, rebuilt only when a report, the notes, the tags, the lead packets, the scale or the time zone changed. On the main thread: the rows held. */
    static Snap load(Context c) {
        if (BaselineStore.onMainThread()) return last;
        synchronized (LOCK) {
            File dir = c.getExternalFilesDir(null); if (dir == null) return last;
            File ld = LeadLink.dir(c); String letter = LeadLink.letter(c); double uv = ScaleSetting.uv(); TimeZone tz = TimeZone.getDefault();
            String lk = listKey(ld, ".bin");
            String key = listKey(dir, ".html") + "#" + fileKey(new File(dir, "reading_notes.csv")) + "#" + fileKey(new File(dir, "reading_tags.csv")) + "#" + lk + "#" + uv + "#" + tz.getID();
            Snap s = last; if (s != null && s.key.equals(key)) return s;
            // was: if (!lk.equals(leadsKey)) { leadsHeld = leads(LeadStore.ofLetter(ld, letter, LeadStore.KEEP)); leadsKey = lk; }      // 0.148.0 L (was)
            if (!lk.equals(leadsKey)) { List<LeadPacket> ps148 = LeadStore.all(ld); List<LeadPacket> own148 = new ArrayList<LeadPacket>(); for (LeadPacket p : ps148) if (p.letter.equals(letter) && own148.size() < LeadStore.KEEP) own148.add(p); leadsHeld = leads(own148); allHeld148 = leads(ps148); leadsKey = lk; }      // 0.148.0 L: one read of the packets, this copy's own as before (LeadStore.ofLetter's rule) and every strap's for the session card
            List<Baseline.Reading> base = BaselineStore.load(c, dir);
            // was: last = new Snap(build(dir, base, leadsHeld, tz), key);      // 0.148.0 L (was)
            last = new Snap(build(dir, base, leadsHeld, tz, hist148(c), allHeld148), key);      // 0.148.0 L: + the ECG history's exact HR / inverted flag and every strap's packets
            return last;
        }
    }

    static List<Lead> leads(List<LeadPacket> ps) {
        List<Lead> out = new ArrayList<Lead>();
        // was: if (ps != null) for (LeadPacket p : ps) { Lead l = new Lead(); l.startMs = p.startMs; l.key = p.key(); l.run = p.run == null ? "" : p.run; l.role = p.role == null ? "" : p.role; out.add(l); }      // 0.148.0 L (was)
        if (ps != null) for (LeadPacket p : ps) { Lead l = new Lead(); l.startMs = p.startMs; l.key = p.key(); l.run = p.run == null ? "" : p.run; l.role = p.role == null ? "" : p.role; l.letter = p.letter == null ? "" : p.letter; l.triAt = p.triAt; l.hr = p.hr; l.noise = p.noiseUv; l.leadOn = p.leadOnShare; l.clean = p.cleanBeats; out.add(l); }      // 0.148.0 L: + letter and numbers
        return out;
    }

    // ------------------------------------------------------------------ pure core (tested off the phone)

    /** One item per saved report in dir, newest first. base = BaselineStore's readings (QTc, R); leads = this copy's packets. Never throws for one bad file. */
    // was: static List<ReadingsIndex.Item> build(File dir, List<Baseline.Reading> base, List<Lead> leads, TimeZone tz) {      // 0.148.0 L (was)
    static List<ReadingsIndex.Item> build(File dir, List<Baseline.Reading> base, List<Lead> leads, TimeZone tz) { return build(dir, base, leads, tz, null, null); }      // 0.148.0 L
    static List<ReadingsIndex.Item> build(File dir, List<Baseline.Reading> base, List<Lead> leads, TimeZone tz, Map<Long, double[]> hist, List<Lead> allLeads) {      // 0.148.0 L: hist = the ECG history (start -> {exact HR, inverted}), allLeads = every strap's packets
        List<ReadingsIndex.Item> out = new ArrayList<ReadingsIndex.Item>();
        File[] all = dir == null ? null : dir.listFiles(); if (all == null) return out;
        Map<Long, Baseline.Reading> bs = new HashMap<Long, Baseline.Reading>(); if (base != null) for (Baseline.Reading r : base) bs.put(r.ts, r);
        Map<Long, Map<String, String>> notes = ReadingNotes.all(dir); Long[] nk = notes.keySet().toArray(new Long[0]);
        Map<Long, String> tags = BaselineStore.loadTags(dir);
        List<long[]> h10s148 = ReadingsLib.h10Spans(all); List<ReadingsLib.Pkt> pk148 = pkts148(allLeads); String copy148 = ExportMark.copyLetter();      // 0.148.0 L
        for (File f : all) {
            long ts = BaselineStore.tsOf(f.getName()); if (ts <= 0) continue;
            try {
                String[] h = head(f); if (h[0] == null) continue;      // a late tail ("0 of 3 seconds"), not a reading
                Map<String, String> nt = BaselineStore.notesNear(notes, nk, ts);
                ReadingsIndex.Item it = new ReadingsIndex.Item(); it.ts = ts; it.file = f;
                it.grade = h[0]; it.bpm = OwnBeat.num(h[1]); it.rhythm = h[2]; it.sum = h[3]; it.sum1 = h[4];
                String leadRun = ReadingsIndex.s(nt.get("lead_run")), run = ReadingsIndex.s(nt.get("run"));
                Lead l = leadAt(leads, ts * 1000L);
                if (l != null) { it.leadKey = l.key; it.leadRole = l.role; if (leadRun.isEmpty()) leadRun = l.run; }
                it.kind = ReadingsIndex.kindOf(leadRun, run); it.code = ReadingsIndex.codeOf(leadRun, run); it.run = leadRun.isEmpty() ? run : leadRun;
                String tg = BaselineStore.tagNear(tags, ts); if (tg.isEmpty()) tg = ReadingsIndex.s(nt.get("tag"));
                it.tag = ReadingsIndex.tagOf(tg);
                it.where = ReadingsIndex.s(nt.get("where")); it.pos = ReadingsIndex.s(nt.get("pos"));
                it.cuffBefore = ReadingsIndex.cuffPair(nt.get("bp_before")); it.cuffAfter = ReadingsIndex.cuffPair(nt.get("bp_after"));
                Baseline.Reading br = bs.get(ts);
                if (br != null) { it.qtcF = br.val(Baseline.QTC); double r = br.val(Baseline.R); it.rMv = Double.isNaN(r) ? Double.NaN : r / 1000.0; }
                ReadingsIndex.markLab147(it, br);      // 0.147.0 M1: the test-signal rule through the reading's Baseline numbers (FIX-B NEEDS, applied at the merge)
                ReadingsLib.fill(it, h, nt, br == null ? "" : br.excl, ReadingsLib.histNear(hist, ts), pk148, h10s148, copy148);      // 0.148.0 L: the library's fields, before stamp() (its search words)
                out.add(ReadingsIndex.stamp(it, tz));
            } catch (Throwable ignored) { }
        }
        Collections.sort(out, new Comparator<ReadingsIndex.Item>() { @Override public int compare(ReadingsIndex.Item a, ReadingsIndex.Item b) { return Long.compare(b.ts, a.ts); } });
        return out;
    }

    /** This copy's packet of the run that started within 30 s of startMs (LeadStore.keyOfReading's rule), or null. */
    static Lead leadAt(List<Lead> leads, long startMs) {
        if (leads != null) for (Lead l : leads) if (Math.abs(l.startMs - startMs) <= 30000L) return l;
        return null;
    }

    /** {grade, hr, rhythm, sum, sum1} of a report head ("-" / "" when absent), {null, ...} for a late tail. Each file is read once (16 KB, the reach HealthModel reads). */
    static String[] head(File f) {
        String key = f.getName() + "|" + f.lastModified() + "|" + f.length();
        synchronized (HEADS) { String[] h = HEADS.get(key); if (h != null) return h; }
        String hd = OwnBeat.readHead(f, 16000);
        String[] h;
        int tot = HealthModel.fragmentSeconds(hd);
        if (tot >= 0 && tot < 20) h = new String[] { null, null, null, null, null };
        else {
            String g = OwnRange.meta(hd, "ecg-grade"), hr = OwnRange.meta(hd, "ecg-hr"), rh = OwnRange.meta(hd, "ecg-rhythm"); String[] sm = MeaningBridge.latest(hd);
            // was: h = new String[] { g == null || g.trim().isEmpty() ? "-" : g.trim(), hr == null ? "-" : hr.trim(), rh == null || rh.equals("-") ? "" : MeaningBridge.unesc(rh), sm[0], sm[1] };      // 0.148.0 L (was)
            h = new String[] { g == null || g.trim().isEmpty() ? "-" : g.trim(), hr == null ? "-" : hr.trim(), rh == null || rh.equals("-") ? "" : MeaningBridge.unesc(rh), sm[0], sm[1], OwnRange.meta(hd, "ecg-strap"), OwnRange.meta(hd, "ecg-early"), OwnRange.meta(hd, "ecg-hrv"), OwnRange.meta(hd, "ecg-hrvn"), OwnRange.meta(hd, "ecg-rr") };      // 0.148.0 L: + strap verdict, early beats, HRV, NN pairs, RR (the library row and the test suggestion)
        }
        synchronized (HEADS) { if (HEADS.size() > 4000) HEADS.clear(); HEADS.put(key, h); }
        return h;
    }

    /** The names, lengths and times of the files with this ending in d (the cache key of a folder). */
    static String listKey(File d, String end) {
        File[] fs = d == null ? null : d.listFiles(); if (fs == null) return "0";
        long h = 1125899906842597L; int n = 0;
        List<String> names = new ArrayList<String>();
        for (File f : fs) { String nm = f.getName(); if (nm.endsWith(end)) names.add(nm + "|" + f.length() + "|" + f.lastModified()); }
        Collections.sort(names); for (String s : names) { h = 31 * h + s.hashCode(); n++; }
        return n + ":" + Long.toHexString(h);
    }

    static String fileKey(File f) { return f.exists() ? f.length() + "|" + f.lastModified() : "-"; }
    // 0.148.0 L begin
    /** The packets as the library needs them. */
    static List<ReadingsLib.Pkt> pkts148(List<Lead> ls) {
        List<ReadingsLib.Pkt> out = new ArrayList<ReadingsLib.Pkt>();
        if (ls != null) for (Lead l : ls) { ReadingsLib.Pkt p = new ReadingsLib.Pkt(); p.letter = l.letter; p.role = l.role; p.run = l.run; p.key = l.key; p.triAt = l.triAt; p.startMs = l.startMs; p.hr = l.hr; p.noise = l.noise; p.leadOn = l.leadOn; p.clean = l.clean; out.add(p); }
        return out;
    }
    /** Worker thread: the ECG history (prefs labrador_ecg_control / ecg_history_json, the newest 200; read only) as start -> {exact ECG HR (NaN without the stored analysis), inverted 0 / 1}. */
    static Map<Long, double[]> hist148(Context c) {
        Map<Long, double[]> m = new HashMap<Long, double[]>();
        try {
            org.json.JSONArray arr = new org.json.JSONArray(c.getSharedPreferences("labrador_ecg_control", Context.MODE_PRIVATE).getString("ecg_history_json", "[]"));
            for (int i = 0; i < arr.length(); i++) {
                org.json.JSONObject o = arr.optJSONObject(i); if (o == null || o.optLong("start", 0L) <= 0L) continue;
                org.json.JSONObject s = o.optJSONObject("stored");
                m.put(o.optLong("start"), new double[] { s == null ? Double.NaN : s.optDouble("hr", Double.NaN), s != null && s.optBoolean("sqi_inverted", false) ? 1 : 0 });
            }
        } catch (Throwable ignored) { }
        return m;
    }
    // 0.148.0 L end
}
