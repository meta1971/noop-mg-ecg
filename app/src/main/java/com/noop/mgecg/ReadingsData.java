package com.noop.mgecg;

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
    static final class Lead { long startMs; String key = "", run = "", role = ""; }

    static final class Snap { final List<ReadingsIndex.Item> items; final String key; Snap(List<ReadingsIndex.Item> i, String k) { items = Collections.unmodifiableList(i); key = k; } }

    private static final Object LOCK = new Object();
    private static volatile Snap last;
    private static String leadsKey = ""; private static List<Lead> leadsHeld = new ArrayList<Lead>();      // under LOCK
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
            if (!lk.equals(leadsKey)) { leadsHeld = leads(LeadStore.ofLetter(ld, letter, LeadStore.KEEP)); leadsKey = lk; }
            List<Baseline.Reading> base = BaselineStore.load(c, dir);
            last = new Snap(build(dir, base, leadsHeld, tz), key);
            return last;
        }
    }

    static List<Lead> leads(List<LeadPacket> ps) {
        List<Lead> out = new ArrayList<Lead>();
        if (ps != null) for (LeadPacket p : ps) { Lead l = new Lead(); l.startMs = p.startMs; l.key = p.key(); l.run = p.run == null ? "" : p.run; l.role = p.role == null ? "" : p.role; out.add(l); }
        return out;
    }

    // ------------------------------------------------------------------ pure core (tested off the phone)

    /** One item per saved report in dir, newest first. base = BaselineStore's readings (QTc, R); leads = this copy's packets. Never throws for one bad file. */
    static List<ReadingsIndex.Item> build(File dir, List<Baseline.Reading> base, List<Lead> leads, TimeZone tz) {
        List<ReadingsIndex.Item> out = new ArrayList<ReadingsIndex.Item>();
        File[] all = dir == null ? null : dir.listFiles(); if (all == null) return out;
        Map<Long, Baseline.Reading> bs = new HashMap<Long, Baseline.Reading>(); if (base != null) for (Baseline.Reading r : base) bs.put(r.ts, r);
        Map<Long, Map<String, String>> notes = ReadingNotes.all(dir); Long[] nk = notes.keySet().toArray(new Long[0]);
        Map<Long, String> tags = BaselineStore.loadTags(dir);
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
            h = new String[] { g == null || g.trim().isEmpty() ? "-" : g.trim(), hr == null ? "-" : hr.trim(), rh == null || rh.equals("-") ? "" : MeaningBridge.unesc(rh), sm[0], sm[1] };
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
}
