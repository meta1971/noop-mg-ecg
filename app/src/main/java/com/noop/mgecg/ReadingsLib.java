package com.noop.mgecg;

// FILE VERSION 0.148.0 (21 Dec 2026): (L) NEW. The Readings library (his word, 21 Dec 19:44: "we need a better way of the user seeing the saved data in an easy, intuitive way"): the pure
// FILE VERSION 0.151.0 (23 Dec 2026): (SAFELINE) line2: a rhythm word that gives no answer says so.
//   rules behind the Readings page's new parts. (1) his own TEST / LAB FLAG: the reading note 'user_test' (1 = a test or lab run, 0 = mark taken back; the latest wins), written under the
//   reading's existing notes key (BaselineStore.notesNear's rule, so the reading keeps its other notes) and read by LabMark.whyNotes, so a marked reading leaves every usual range (Baseline),
//   the Trends ECG series (TrendSeries through Reading.labOut), the pooled-beat card and the report card's history exactly as LabMark's own rules do; no table, no column, no new file.
//   (2) the app's SUGGESTION, shown, never applied by itself: 'steady like a simulator' (the report's RMSSD at most 3 ms over 30 or more pairs AND a whole-number rate: the ECG history's
//   exact HR within 0.05 bpm, else 60000 / the report's RR within its rounding), 'upside-down beats on strap A' (strap A has only ever been worn on the left wrist, where lead I is upright;
//   the inverted lab replays of 22 Nov to 3 Dec, agent ECTOPY, were all on A), 'a meter-run note' (labq_*). (3) the compact row's words; (4) the extra filters (real / tests / suggested,
//   position, strap verdict, strap); (5) lead SESSIONS: the lead-run readings of one sitting (each within 45 min of the next) on ONE card, every strap's packet and the H10 under each run;
//   (6) the 'Send runs' zip plan: one folder per reading (a session's readings inside its session folder), the manifest, the README, and unknown_frames_*.hex left out (raw device-info
//   frames that can hold the strap serial). Display / export only: no stored ECG value changes. Pure Java (java.io / java.util only), tested off the phone (ReadingsLibTest).

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;
import java.util.TreeSet;

final class ReadingsLib {
    private ReadingsLib() {}

    // ------------------------------------------------------------------ what a row knows beyond ReadingsIndex.Item
    /** One strap's packet of a lead run (LeadPacket reduced: the session card needs only these). */
    static final class Pkt { String letter = "", role = "", run = "", key = ""; long triAt, startMs; double hr = Double.NaN, noise = Double.NaN, leadOn = Double.NaN; int clean; }

    static final class Ex {
        int durS = -1;                                   // note dur_s (seconds the reading ran)
        int code, strapHr = -1;                          // the strap's verdict: result code (0 = none) and its HR byte (report meta ecg-strap "code/mask/hr", else notes result / strap_hr)
        int early = -1;                                  // report meta ecg-early (-1 = not stored)
        double rmssd = Double.NaN, pairs = Double.NaN, rrMs = Double.NaN, hrExact = Double.NaN;      // ecg-hrv, ecg-hrvn, ecg-rr; the ECG history's exact HR (newest 200 readings)
        boolean inverted, meterNote;                     // notes pro_inverted = 1 (or the history's sqi_inverted); a labq_ note (Lab One meter run)
        String strap = "";                               // this app's copy letter (A, B, C, H)
        String userTest = "";                            // the note user_test as stored: "1", "0" or ""
        String excl = "";                                // LabMark's reason through the reading's Baseline reading (any kind of reading), "" = none
        String suggest = "";                             // why the app suggests the test flag, "" = it does not
        final List<Pkt> pkts = new ArrayList<Pkt>();     // every strap's packet of this run that this copy holds
        boolean h10;                                     // an H10 ECG file of this copy overlaps the reading
    }

    // ------------------------------------------------------------------ (1) the user's test flag
    static final String TEST_NOTE = "user_test", TEST_ON = "1", TEST_OFF = "0";
    static final String TEST_WHY = "you marked it as a test or lab run";

    /** True when the reading's notes hold user_test = 1 (the latest value of the key). */
    static boolean userTest(Map<String, String> notes) { return notes != null && TEST_ON.equals(s(notes.get(TEST_NOTE))); }

    /** The notes key to write a reading's flag under: the stored key nearest to ts within 30 s (the key BaselineStore.notesNear and ReadingNotes.forReading pick), else ts itself. */
    static long noteKey(Iterable<Long> keys, long ts) {
        long best = ts, bd = 31;
        if (keys != null) for (Long k : keys) { if (k == null) continue; long d = Math.abs(k - ts); if (d < bd || (d == bd && k < best)) { bd = d; best = k; } }
        return best;
    }

    /** Worker thread: writes the flag (on = test / lab run, off = the mark taken back) as one appended line of reading_notes.csv; the reading's other notes are untouched. */
    static long markTest(File dir, long ts, boolean on) {
        if (dir == null) return -1L;
        long k = noteKey(ReadingNotes.all(dir).keySet(), ts);
        ReadingNotes.put(dir, k, TEST_NOTE, on ? TEST_ON : TEST_OFF);
        return k;
    }

    // ------------------------------------------------------------------ test status of a row
    static final int ANY = -1, REAL = 0, TEST = 1, SUGGESTED = 2;
    static final String[] STATUS = { "Real readings", "Tests & lab", "Suggested tests" };

    /** A test or lab reading: the Lab shelf (guided runs, Lab S, LabMark's ordinary readings), his own mark, or LabMark's reason on any reading (a lead run in a lab block too). */
    static boolean isTest(ReadingsIndex.Item it) {
        return it.kind == ReadingsIndex.LAB || TEST_ON.equals(it.lx.userTest) || !s(it.lx.excl).isEmpty() || !s(it.labWhy).isEmpty();
    }
    static int status(ReadingsIndex.Item it) { return isTest(it) ? TEST : !s(it.lx.suggest).isEmpty() ? SUGGESTED : REAL; }

    /** Why the reading is a test, in plain words ("" for a real one). */
    static String testWhy(ReadingsIndex.Item it) {
        if (TEST_ON.equals(it.lx.userTest)) return "You marked it as a test or lab run";
        String w = !s(it.labWhy).isEmpty() ? it.labWhy : s(it.lx.excl);
        if (!w.isEmpty()) return "Kept out of your usual: " + w;
        if (it.kind == ReadingsIndex.LAB) return "Lab run " + s(it.code).replace("LAB ", "") + " (guided or Lab S)";
        return "";
    }

    // ------------------------------------------------------------------ (2) the suggestion
    static final double SIM_RMSSD_MS = 3.0, WHOLE_BPM = 0.05; static final int SIM_PAIRS = 30;

    /** A whole-number rate: the exact HR within 0.05 bpm of a whole number; without it 60000 / rr (rr rounded to 1 ms) within 0.05 bpm plus the rounding's reach (30000 / rr^2). */
    static boolean wholeRate(double hrExact, double rrMs) {
        if (hrExact > 0) return Math.abs(hrExact - Math.rint(hrExact)) <= WHOLE_BPM;
        if (rrMs > 250) { double b = 60000.0 / rrMs; return Math.abs(b - Math.rint(b)) <= WHOLE_BPM + 30000.0 / (rrMs * rrMs); }
        return false;
    }

    /** Why the app suggests marking the reading as a test ("" = no suggestion). copy = this app's copy letter, pos = the position note. */
    static String suggest(Ex x, String copy, String pos) {
        if (x == null) return "";
        if (x.rmssd >= 0 && x.rmssd <= SIM_RMSSD_MS && x.pairs >= SIM_PAIRS && wholeRate(x.hrExact, x.rrMs)) {
            double b = x.hrExact > 0 ? x.hrExact : 60000.0 / x.rrMs;
            return String.format(Locale.UK, "steady like a simulator: %.0f bpm exactly, beat-to-beat change %.0f ms", b, x.rmssd);
        }
        String p = s(pos);
        if (x.inverted && "A".equals(copy) && (p.isEmpty() || p.startsWith("Wrist"))) return "upside-down beats on strap A, which is worn on the left wrist where they are upright (the lab replays looked like this)";
        if (x.meterNote) return "a meter-run note is stored with it";
        return "";
    }

    // ------------------------------------------------------------------ (3) the compact row
    /** "4:24" from seconds, "" when not stored. */
    static String dur(int s) { return s <= 0 ? "" : (s / 60) + ":" + String.format(Locale.UK, "%02d", s % 60); }

    /** The strap's verdict in the IFU words (StrapWords), "no strap verdict" without one. */
    static String verdictWord(int code, int hr) { return code <= 0 ? "no strap verdict" : StrapWords.label(code, hr); }

    /** The filter group of a verdict. */
    static String verdictGroup(int code, int hr) {
        if (code <= 0) return "No verdict";
        String w = StrapWords.label(code, hr);
        if (w.startsWith("Sinus")) return "Sinus rhythm";
        if (w.startsWith("Possible AFib")) return "Possible AFib";
        if (w.startsWith("High")) return "High heart rate";
        if (w.startsWith("Low")) return "Low heart rate";
        if (w.startsWith("Inconclusive")) return "Inconclusive";
        return "Unreadable";
    }

    /** The row's second line: "Regular · strap: Sinus rhythm · 2 early beats" (the rhythm word as the report has it; early beats only when stored). */
    static String line2(ReadingsIndex.Item it) {
        StringBuilder b = new StringBuilder();
        // was: part(b, s(it.rhythm).isEmpty() ? "rhythm not stored" : it.rhythm);      // 0.151.0 SAFELINE (was)
        part(b, s(it.rhythm).isEmpty() ? "rhythm not stored" : SafeWords151.row(it.rhythm));      // 0.151.0 SAFELINE
        part(b, "strap: " + verdictWord(it.lx.code, it.lx.strapHr));
        if (it.lx.early >= 0) part(b, it.lx.early == 1 ? "1 early beat" : it.lx.early + " early beats");
        return b.toString();
    }

    /** The row's third line: the stored numbers (QTcF · R · cuff, ReadingsIndex.numbersLine) and the position. */
    static String line3(ReadingsIndex.Item it) {
        StringBuilder b = new StringBuilder(ReadingsIndex.numbersLine(it));
        if (!s(it.pos).isEmpty()) part(b, it.pos);
        return b.toString();
    }

    /** The words the search finds for the library's fields (appended to the row's search text). */
    static String hay(ReadingsIndex.Item it) {
        StringBuilder b = new StringBuilder();
        int st = status(it);
        part(b, st == TEST ? "test lab run" : st == SUGGESTED ? "suggested test real" : "real");
        part(b, verdictWord(it.lx.code, it.lx.strapHr)); part(b, "strap " + s(it.lx.strap));
        if (it.lx.early > 0) part(b, "early beats");
        if (it.kind == ReadingsIndex.LEAD) part(b, "session");
        if (it.lx.h10) part(b, "h10");
        part(b, s(it.lx.suggest));
        return b.toString();
    }

    // ------------------------------------------------------------------ (4) the extra filters
    static final String NO_POS = "No position";

    static final class More {
        int real = ANY;
        final TreeSet<String> pos = new TreeSet<String>(), verdict = new TreeSet<String>(), strap = new TreeSet<String>();
        boolean any() { return real != ANY || !pos.isEmpty() || !verdict.isEmpty() || !strap.isEmpty(); }
        void clear() { real = ANY; pos.clear(); verdict.clear(); strap.clear(); }
        /** A status chip: the same chip again shows every reading. */
        void real(int r) { real = real == r ? ANY : r; }
    }

    static String posOf(ReadingsIndex.Item it) { return s(it.pos).isEmpty() ? NO_POS : s(it.pos); }
    static String strapOf(ReadingsIndex.Item it) { return s(it.lx.strap).isEmpty() ? "?" : s(it.lx.strap); }

    static boolean keep(ReadingsIndex.Item it, More m) {
        if (m == null) return true;
        if (m.real != ANY && status(it) != m.real) return false;
        if (!m.pos.isEmpty() && !m.pos.contains(posOf(it))) return false;
        if (!m.verdict.isEmpty() && !m.verdict.contains(verdictGroup(it.lx.code, it.lx.strapHr))) return false;
        return m.strap.isEmpty() || m.strap.contains(strapOf(it));
    }

    static List<ReadingsIndex.Item> keep(List<ReadingsIndex.Item> all, More m) {
        List<ReadingsIndex.Item> out = new ArrayList<ReadingsIndex.Item>();
        if (all != null) for (ReadingsIndex.Item it : all) if (keep(it, m)) out.add(it);
        return out;
    }

    static final int POS = 0, VERDICT = 1, STRAP = 2;
    /** The values present for a filter group, sorted (a chip row shows a group only when it holds two or more). */
    static List<String> values(List<ReadingsIndex.Item> all, int which) {
        TreeSet<String> v = new TreeSet<String>();
        if (all != null) for (ReadingsIndex.Item it : all) v.add(which == POS ? posOf(it) : which == VERDICT ? verdictGroup(it.lx.code, it.lx.strapHr) : strapOf(it));
        return new ArrayList<String>(v);
    }

    /** {real, tests, suggested}. */
    static int[] statusCounts(List<ReadingsIndex.Item> all) {
        int[] n = new int[3];
        if (all != null) for (ReadingsIndex.Item it : all) n[status(it)]++;
        return n;
    }

    // ------------------------------------------------------------------ (5) lead sessions
    static final long SESSION_GAP_S = 2700L;

    static final class Session {
        final List<ReadingsIndex.Item> runs = new ArrayList<ReadingsIndex.Item>();      // oldest first (the order of the sitting)
        long from() { return runs.isEmpty() ? 0L : runs.get(0).ts; }
        long to() { return runs.isEmpty() ? 0L : runs.get(runs.size() - 1).ts; }
        /** "L1, LBV3, LBV3". */
        String codes() { StringBuilder b = new StringBuilder(); for (ReadingsIndex.Item r : runs) { if (b.length() > 0) b.append(", "); b.append(r.code); } return b.toString(); }
        /** The devices of the sitting: this copy's strap, every packet's strap, H10 when a file overlaps ("A B C H10"). */
        String devices() {
            TreeSet<String> d = new TreeSet<String>(); boolean h = false;
            for (ReadingsIndex.Item r : runs) { if (!s(r.lx.strap).isEmpty() && !"H".equals(r.lx.strap)) d.add(r.lx.strap); for (Pkt p : r.lx.pkts) d.add(p.letter); h |= r.lx.h10; }
            StringBuilder b = new StringBuilder(); for (String x : d) { if (b.length() > 0) b.append(' '); b.append(x); }
            if (h) b.append(b.length() > 0 ? " " : "").append("H10");
            return b.toString();
        }
    }

    /** A day's rows (newest first, as ReadingsIndex.byDay gives them): an Item for each ordinary or lab reading, a Session for the lead-run readings of one sitting (each within 45 min of
     *  the next), placed where its newest run is. A lone lead run is a session of one (its card still shows every strap). */
    static List<Object> rows(List<ReadingsIndex.Item> day) {
        List<Object> out = new ArrayList<Object>(); Session open = null;
        if (day != null) for (ReadingsIndex.Item it : day) {
            if (it.kind != ReadingsIndex.LEAD) { out.add(it); continue; }
            if (open != null && open.from() - it.ts <= SESSION_GAP_S) { open.runs.add(0, it); continue; }
            open = new Session(); open.runs.add(it); out.add(open);
        }
        return out;
    }

    /** "B · lead II · 64 bpm · 212 clean beats · noise 9 µV · contact 98 %" (each number only when the packet holds it). */
    static String pktLine(Pkt p) {
        StringBuilder b = new StringBuilder(s(p.letter).isEmpty() ? "?" : p.letter);
        if (!s(p.role).isEmpty()) part(b, LeadText.leadName(p.role));
        if (p.hr > 0 && !Double.isInfinite(p.hr)) part(b, Math.round(p.hr) + " bpm");
        if (p.clean > 0) part(b, p.clean + " clean beats");
        if (p.noise >= 0 && !Double.isInfinite(p.noise)) part(b, String.format(Locale.UK, "noise %.0f \u00b5V", p.noise));
        if (p.leadOn >= 0 && p.leadOn <= 1) part(b, "contact " + Math.round(100 * p.leadOn) + " %");
        return b.toString();
    }

    /** The packets of a run: the same key as this copy's own packet when it has one, else every packet of the same run code that started within 30 s of the reading. */
    static List<Pkt> pktsOf(List<Pkt> all, String ownKey, String run, long tsSec) {
        List<Pkt> out = new ArrayList<Pkt>();
        if (all != null) for (Pkt p : all) {
            boolean same = !s(ownKey).isEmpty() ? ownKey.equals(p.key) : s(run).equals(p.run) && Math.abs(p.startMs - tsSec * 1000L) <= 30000L;
            if (same) out.add(p);
        }
        java.util.Collections.sort(out, new java.util.Comparator<Pkt>() { @Override public int compare(Pkt a, Pkt b) { return a.letter.compareTo(b.letter); } });
        return out;
    }

    /** The packet's file name in lead_packets/ (LeadStore.name's rule: run, shared start, copy letter). */
    static String pktFile(Pkt p) { return safe(p.run) + "_" + p.triAt + "_" + safe(p.letter) + ".bin"; }

    /** {start s, end s} of each H10 ECG file in a folder listing (h10_ecg_<start>.csv; the end is the file's last write). */
    static List<long[]> h10Spans(File[] all) {
        List<long[]> out = new ArrayList<long[]>();
        if (all != null) for (File f : all) {
            String n = f.getName(); if (!n.startsWith("h10_ecg_") || !n.endsWith(".csv")) continue;
            try { long st = Long.parseLong(n.substring(8, n.length() - 4)); if (st > 1600000000L && st < 2000000000L) out.add(new long[] { st, Math.max(st, f.lastModified() / 1000L) }); } catch (NumberFormatException ignored) { }
        }
        return out;
    }

    /** True when an H10 span overlaps [ts, ts + dur] (dur unknown: 60 s). */
    static boolean h10Over(List<long[]> spans, long ts, int durS) {
        long end = ts + (durS > 0 ? durS : 60);
        if (spans != null) for (long[] s : spans) if (s[0] <= end && s[1] >= ts) return true;
        return false;
    }

    /** The newest-200 ECG history (start s -> {exact ECG HR, inverted 0 / 1}) entry within 30 s of ts, or null. */
    static double[] histNear(Map<Long, double[]> hist, long ts) {
        if (hist == null) return null;
        double[] best = null; long bd = 31;
        for (Map.Entry<Long, double[]> e : hist.entrySet()) { long d = Math.abs(e.getKey() - ts); if (d < bd) { bd = d; best = e.getValue(); } }
        return best;
    }

    /** Fills the library fields of one row from what ReadingsData read: h = ReadingsData.head (index 5.. = ecg-strap, ecg-early, ecg-hrv, ecg-hrvn, ecg-rr), the reading's notes, LabMark's reason
     *  (Baseline.Reading.excl, "" none), the history entry (histNear, null none), every packet this copy holds, the H10 spans, this app's copy letter. Never throws for a missing field. */
    static void fill(ReadingsIndex.Item it, String[] h, Map<String, String> notes, String excl, double[] hist, List<Pkt> allPkts, List<long[]> h10, String copy) {
        Ex x = it.lx; Map<String, String> n = notes == null ? new java.util.HashMap<String, String>() : notes;
        x.strap = s(copy);
        x.durS = (int) num(n.get("dur_s"), -1);
        String sv = h != null && h.length > 5 ? h[5] : null;
        int[] v = strapMeta(sv);
        if (v != null) { x.code = v[0]; x.strapHr = v[2]; }
        else { x.code = (int) num(n.get("result"), 0); x.strapHr = (int) num(n.get("strap_hr"), -1); }
        x.early = h != null && h.length > 6 ? (int) num(h[6], -1) : -1;
        x.rmssd = h != null && h.length > 7 ? num(h[7], Double.NaN) : Double.NaN;
        x.pairs = h != null && h.length > 8 ? num(h[8], Double.NaN) : Double.NaN;
        x.rrMs = h != null && h.length > 9 ? num(h[9], Double.NaN) : Double.NaN;
        if (hist != null && hist.length > 1) { x.hrExact = hist[0]; if (hist[1] > 0) x.inverted = true; }
        if ("1".equals(s(n.get("pro_inverted")))) x.inverted = true;
        for (String k : n.keySet()) if (k != null && k.startsWith("labq_")) { x.meterNote = true; break; }
        x.userTest = s(n.get(TEST_NOTE));
        x.excl = s(excl);
        x.pkts.clear(); x.pkts.addAll(pktsOf(allPkts, it.leadKey, it.run, it.ts));
        x.h10 = h10Over(h10, it.ts, x.durS);
        x.suggest = suggest(x, x.strap, it.pos);
    }

    /** {code, mask, hr} of the report meta ecg-strap ("1/0/75"), null when absent ("-") or malformed. */
    static int[] strapMeta(String v) {
        if (v == null) return null;
        String[] p = v.trim().split("/"); if (p.length < 3) return null;
        try { int c = Integer.parseInt(p[0].trim()), m = Integer.parseInt(p[1].trim()), hr = Integer.parseInt(p[2].trim()); return c > 0 ? new int[] { c, m, hr } : null; } catch (NumberFormatException e) { return null; }
    }

    // ------------------------------------------------------------------ (6) the 'Send runs' zip plan
    /** At most this many readings in one zip (a Full pull is about 5 MB packed; 40 is about 200 MB). */
    static final int SEND_MAX = 40;
    static final String MANIFEST = "00_MANIFEST.csv", README = "00_README.txt";

    /** Raw device-info frames (unknown_frames_*.hex) can hold the strap serial and token: never in a zip meant to be passed on. Every other Full pull file goes in. */
    static boolean keepMember(String name) { return name != null && !(name.startsWith("unknown_frames_") && name.endsWith(".hex")); }

    /** "2026-12-21_1830_ECG_1797881637" (local date and clock, the type badge without spaces, the report's start second). */
    static String folder(ReadingsIndex.Item it, TimeZone tz) { return fmt("yyyy-MM-dd_HHmm", it.ts * 1000L, tz) + "_" + safe(it.code) + "_" + it.ts; }

    /** "2026-12-16_2041_session_L1-L1-L1" (the first run's date and clock, the run codes in order). */
    static String sessionFolder(Session s, TimeZone tz) {
        StringBuilder b = new StringBuilder(); for (ReadingsIndex.Item r : s.runs) { if (b.length() > 0) b.append('-'); b.append(safe(r.code)); }
        String c = b.toString(); if (c.length() > 60) c = c.substring(0, 60);
        return fmt("yyyy-MM-dd_HHmm", s.from() * 1000L, tz) + "_session_" + c;
    }

    /** The zip's path of each reading, in the order they go in (oldest first): a session's readings under their session folder. */
    static List<String[]> plan(List<ReadingsIndex.Item> chosen, TimeZone tz) {
        List<ReadingsIndex.Item> old = new ArrayList<ReadingsIndex.Item>(chosen == null ? new ArrayList<ReadingsIndex.Item>() : chosen);
        java.util.Collections.sort(old, new java.util.Comparator<ReadingsIndex.Item>() { @Override public int compare(ReadingsIndex.Item a, ReadingsIndex.Item b) { return Long.compare(b.ts, a.ts); } });
        List<String[]> out = new ArrayList<String[]>();
        for (Object o : rows(old)) {
            if (o instanceof Session) { Session s = (Session) o; String sf = sessionFolder(s, tz) + "/"; for (ReadingsIndex.Item r : s.runs) out.add(new String[] { String.valueOf(r.ts), sf + folder(r, tz) + "/", sf }); }
            else { ReadingsIndex.Item r = (ReadingsIndex.Item) o; out.add(new String[] { String.valueOf(r.ts), folder(r, tz) + "/", "" }); }
        }
        java.util.Collections.sort(out, new java.util.Comparator<String[]>() { @Override public int compare(String[] a, String[] b) { return Long.compare(Long.parseLong(a[0]), Long.parseLong(b[0])); } });
        return out;
    }

    static final String MANIFEST_HEAD = "folder,start_unix,start_local,duration_s,type,session_folder,strap,position,tag,grade,heart_rate_bpm,rhythm,strap_verdict,early_beats,qtcf_ms,counts_for_usual,test_reason,suggested_test,lead_straps,h10";

    /** 00_MANIFEST.csv: one row per reading (the plan's order), every field as the Readings page shows it. */
    static String manifest(List<ReadingsIndex.Item> chosen, TimeZone tz) {
        StringBuilder b = new StringBuilder(MANIFEST_HEAD).append('\n');
        java.util.Map<Long, ReadingsIndex.Item> by = new java.util.HashMap<Long, ReadingsIndex.Item>(); if (chosen != null) for (ReadingsIndex.Item it : chosen) by.put(it.ts, it);
        for (String[] p : plan(chosen, tz)) {
            ReadingsIndex.Item it = by.get(Long.parseLong(p[0])); if (it == null) continue;
            StringBuilder ls = new StringBuilder(); for (Pkt k : it.lx.pkts) { if (ls.length() > 0) ls.append(' '); ls.append(k.letter); }
            String[] f = { p[1], String.valueOf(it.ts), fmt("yyyy-MM-dd HH:mm:ss", it.ts * 1000L, tz), it.lx.durS > 0 ? String.valueOf(it.lx.durS) : "", it.code, p[2], s(it.lx.strap), s(it.pos),
                ReadingsIndex.NO_TAG.equals(it.tag) ? "" : it.tag, it.gradeLetter() == '-' ? "" : String.valueOf(it.gradeLetter()), Double.isNaN(it.bpm) ? "" : String.valueOf(Math.round(it.bpm)), s(it.rhythm),
                it.lx.code > 0 ? verdictWord(it.lx.code, it.lx.strapHr) : "", it.lx.early >= 0 ? String.valueOf(it.lx.early) : "", Double.isNaN(it.qtcF) || it.qtcF <= 0 ? "" : String.valueOf(Math.round(it.qtcF)),
                isTest(it) ? "no" : "yes", testWhy(it), isTest(it) ? "" : s(it.lx.suggest), ls.toString(), it.lx.h10 ? "yes" : "" };
            for (int i = 0; i < f.length; i++) { if (i > 0) b.append(','); b.append(csv(f[i])); }
            b.append('\n');
        }
        return b.toString();
    }

    /** 00_README.txt: what is in the zip and how it is laid out. made = ExportMark.line (made_by=... copy=... kind=runs). */
    static String readme(String made, int readings, int sessions, String range) {
        return (s(made).isEmpty() ? "" : made + "\n")
            + "MG Heart: Send runs. " + readings + " reading" + (readings == 1 ? "" : "s") + (sessions > 0 ? " (" + sessions + " lead session" + (sessions == 1 ? "" : "s") + ")" : "") + ", " + range + ".\n"
            + "Layout (the same every time):\n"
            + "  00_MANIFEST.csv   one row per reading: its folder, start, duration, type, strap, position, tag, grade, heart rate, rhythm, the strap's verdict, early beats, QTcF,\n"
            + "                    whether it counts for your usual ranges (no = a test or lab run), why, the app's suggestion, the lead run's straps, H10.\n"
            + "  <date>_<clock>_<type>_<start>/                 one folder per reading: the reading's Full pull files (README.txt inside explains each file).\n"
            + "  <date>_<clock>_session_<runs>/<reading>/       the readings of one lead session (each within 45 minutes of the next), with packets/ = every strap's lead packet\n"
            + "                    of those runs that this copy holds (MGLP format, LeadPacket) and session.txt (each strap's numbers per run).\n"
            + "Left out on purpose: unknown_frames_*.hex (raw device-info frames that can hold the strap serial). The serial is masked in the text files.\n"
            + "Times: folder names use the phone's clock; start_unix is the strap's start second (the report's name). Research only: not a diagnosis.\n";
    }

    /** session.txt of a session folder: per run its time, code and every strap's line (pktLine), and H10. */
    static String sessionText(Session s, TimeZone tz) {
        StringBuilder b = new StringBuilder("Lead session " + fmt("EEE d MMM yyyy, HH:mm", s.from() * 1000L, tz) + " to " + fmt("HH:mm", s.to() * 1000L, tz) + ": " + s.runs.size() + " run" + (s.runs.size() == 1 ? "" : "s") + " (" + s.codes() + "); devices " + s.devices() + "\n");
        for (ReadingsIndex.Item r : s.runs) {
            b.append(fmt("HH:mm:ss", r.ts * 1000L, tz)).append("  ").append(r.code).append("  this copy: ").append(Double.isNaN(r.bpm) ? "-" : Math.round(r.bpm) + " bpm").append(", grade ").append(r.gradeLetter()).append('\n');
            for (Pkt p : r.lx.pkts) b.append("    ").append(pktLine(p)).append('\n');
            if (r.lx.h10) b.append("    H10: an H10 ECG file overlaps this run (in the reading's folder)\n");
        }
        return b.toString();
    }

    /** "MG_runs_A_2026-12-21_12.zip" (one day) or "MG_runs_A_2026-12-19_to_2026-12-21_30.zip"; the count is the readings in it. */
    static String zipName(String copy, List<ReadingsIndex.Item> chosen, TimeZone tz) {
        long lo = Long.MAX_VALUE, hi = Long.MIN_VALUE; int n = chosen == null ? 0 : chosen.size();
        if (chosen != null) for (ReadingsIndex.Item it : chosen) { lo = Math.min(lo, it.ts); hi = Math.max(hi, it.ts); }
        if (n == 0) return "MG_runs_" + safe(copy) + "_none.zip";
        String a = fmt("yyyy-MM-dd", lo * 1000L, tz), z = fmt("yyyy-MM-dd", hi * 1000L, tz);
        return "MG_runs_" + safe(copy) + "_" + (a.equals(z) ? a : a + "_to_" + z) + "_" + n + ".zip";
    }

    /** "Sun 21 Dec" or "19 Dec to 21 Dec" for the README and the toast. */
    static String rangeText(List<ReadingsIndex.Item> chosen, TimeZone tz) {
        long lo = Long.MAX_VALUE, hi = Long.MIN_VALUE; if (chosen == null || chosen.isEmpty()) return "no readings";
        for (ReadingsIndex.Item it : chosen) { lo = Math.min(lo, it.ts); hi = Math.max(hi, it.ts); }
        String a = fmt("EEE d MMM yyyy", lo * 1000L, tz), z = fmt("EEE d MMM yyyy", hi * 1000L, tz);
        return a.equals(z) ? a : fmt("d MMM", lo * 1000L, tz) + " to " + fmt("d MMM yyyy", hi * 1000L, tz);
    }

    /** The newest SEND_MAX of the chosen readings (a lead session is never cut in half: its older runs stay with it). */
    static List<ReadingsIndex.Item> capped(List<ReadingsIndex.Item> chosen) {
        List<ReadingsIndex.Item> out = new ArrayList<ReadingsIndex.Item>(); if (chosen == null) return out;
        List<ReadingsIndex.Item> nf = new ArrayList<ReadingsIndex.Item>(chosen);
        java.util.Collections.sort(nf, new java.util.Comparator<ReadingsIndex.Item>() { @Override public int compare(ReadingsIndex.Item a, ReadingsIndex.Item b) { return Long.compare(b.ts, a.ts); } });
        for (Object o : rows(nf)) {
            List<ReadingsIndex.Item> add = new ArrayList<ReadingsIndex.Item>();
            if (o instanceof Session) add.addAll(((Session) o).runs); else add.add((ReadingsIndex.Item) o);
            if (!out.isEmpty() && out.size() + add.size() > SEND_MAX) break;
            out.addAll(add);
        }
        return out;
    }

    // ------------------------------------------------------------------ small
    static String csv(String v) { String x = v == null ? "" : v; return x.contains(",") || x.contains("\"") || x.contains("\n") ? "\"" + x.replace("\"", "\"\"").replace('\n', ' ') + "\"" : x; }
    static String safe(String v) { return v == null ? "" : v.replaceAll("[^A-Za-z0-9]", ""); }
    static double num(String v, double dflt) { try { if (v == null) return dflt; double d = Double.parseDouble(v.trim()); return Double.isNaN(d) || Double.isInfinite(d) ? dflt : d; } catch (NumberFormatException e) { return dflt; } }
    static String s(String v) { return v == null ? "" : v.trim(); }
    private static void part(StringBuilder b, String p) { if (p != null && !p.trim().isEmpty()) { if (b.length() > 0) b.append(" \u00b7 "); b.append(p.trim()); } }
    static String fmt(String pat, long ms, TimeZone tz) { SimpleDateFormat f = new SimpleDateFormat(pat, Locale.UK); f.setTimeZone(tz == null ? TimeZone.getDefault() : tz); return f.format(new Date(ms)); }
}
