package com.noop.mgecg;

// FILE VERSION 0.148.0 (21 Dec 2026): (L) NEW. The Readings library (ReadingsLib, RunsZip's plan, the LabMark hook, ReadingsData's fill): his test mark (written under the reading's own notes
//   key, out of every usual through LabMark.whyNotes, Baseline.fromStored, BaselineStore, OwnRange and the Readings rows), the suggestion rule (simulator-steady, upside-down on strap A, meter
//   note), the row words, the filters, lead sessions, the Send runs zip plan (folders, manifest, README, serial-bearing frames left out, the cap) and the page's wiring. Synthetic data only.

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;

public final class ReadingsLibTest {
    private ReadingsLibTest() {}

    static final String SRC = "app/src/main/java/com/noop/mgecg/";
    static final TimeZone UTC = TimeZone.getTimeZone("UTC");
    static final long T0 = 1797500000L;      // 17 Dec 2026 09:33:20 UTC, outside every LabMark block

    public static void main(String[] a) throws Exception {
        T.suite("ReadingsLibTest");
        flag(); suggestion(); words(); filters(); sessions(); zipPlan(); endToEnd(); wiring();
        System.exit(T.done());
    }

    static ReadingsIndex.Item item(long ts, int kind, String code) { ReadingsIndex.Item it = new ReadingsIndex.Item(); it.ts = ts; it.kind = kind; it.code = code; it.lx.strap = "A"; return it; }
    static Map<String, String> m(String... kv) { Map<String, String> x = new HashMap<String, String>(); for (int i = 0; i + 1 < kv.length; i += 2) x.put(kv[i], kv[i + 1]); return x; }

    // ------------------------------------------------------------------ (1) the mark and the one exclusion rule
    static void flag() throws Exception {
        T.ok("userTest: note user_test = 1 only", ReadingsLib.userTest(m("user_test", "1")) && ReadingsLib.userTest(m("user_test", " 1 ")) && !ReadingsLib.userTest(m("user_test", "0")) && !ReadingsLib.userTest(m()) && !ReadingsLib.userTest(null));
        T.eq("noteKey: the stored key nearest within 30 s (the reading's own notes)", 1000L, ReadingsLib.noteKey(Arrays.asList(970L, 1000L, 1040L), 1003L));
        T.eq("noteKey: none within 30 s -> the reading's own second", 2000L, ReadingsLib.noteKey(Arrays.asList(1000L, 2031L), 2000L));
        T.eq("noteKey: 30 s is still within (the 30-s rule of notesNear / forReading)", 1970L, ReadingsLib.noteKey(Arrays.asList(1970L), 2000L));
        T.eq("noteKey: a tie takes the earlier key", 1990L, ReadingsLib.noteKey(Arrays.asList(2010L, 1990L), 2000L));
        T.eq("LabMark.whyNotes: his mark", ReadingsLib.TEST_WHY, LabMark.whyNotes(m("user_test", "1")));
        T.eq("LabMark.whyNotes: the mark taken back (0) = counts", "", LabMark.whyNotes(m("user_test", "0")));
        T.eq("LabMark.whyNotes: a battery note keeps its own reason first", LabMark.BAT_WHY, LabMark.whyNotes(m("bat_design", "D07", "user_test", "1")));
        T.eq("LabMark.whyNotes: battery BODY (his own heartbeat) + his mark -> his mark", ReadingsLib.TEST_WHY, LabMark.whyNotes(m("bat_design", "BODY", "user_test", "1")));
        Map<String, String> meta = m("hr", "64", "hrv", "30", "hrvn", "40", "grade", "A");
        Baseline.Reading on = Baseline.fromStored(T0, UTC, m("user_test", "1"), meta, new HashMap<String, Double>(), "A", 0.06358);
        Baseline.Reading off = Baseline.fromStored(T0, UTC, m("user_test", "0"), meta, new HashMap<String, Double>(), "A", 0.06358);
        T.ok("Baseline.fromStored: a marked reading is out of every usual (excl, labOut: the Trends series too); taken back it counts", ReadingsLib.TEST_WHY.equals(on.excl) && on.labOut() && "".equals(off.excl) && !off.labOut());
        Baseline.Reading blk = Baseline.fromStored(1795725420L + 600L, UTC, m("user_test", "1"), meta, new HashMap<String, Double>(), "A", 0.06358);
        T.eq("Baseline.fromStored: a LabMark block's name comes first", "26 Nov lab block", blk.excl);
        // the band leaves it out (one marked reading among eight seated ones)
        List<Baseline.Reading> hist = new ArrayList<Baseline.Reading>();
        for (int i = 0; i < 9; i++) hist.add(Baseline.fromStored(T0 - (i + 1) * 86400L, UTC, i == 3 ? m("user_test", "1") : m(), m("hr", String.valueOf(60 + i), "hrv", "30", "hrvn", "40", "grade", "A"), new HashMap<String, Double>(), "A", 0.06358));
        Baseline.Reading tg = Baseline.fromStored(T0, UTC, m(), meta, new HashMap<String, Double>(), "A", 0.06358);
        Baseline.Band b = Baseline.band(hist, tg, Baseline.HR, null);
        T.eq("Baseline.band: the marked reading is counted out (outExcl 1)", 1, b.outExcl);
        // the mark on disk: under the reading's existing key, its other notes kept, the latest value wins
        File dir = tmp("mark");
        try {
            ReadingNotes.put(dir, T0 - 2, "tag", "Lying"); ReadingNotes.put(dir, T0 - 2, "run", "");
            ReadingNotes.put(dir, T0 + 3600, "tag", "Table");
            long k = ReadingsLib.markTest(dir, T0, true);
            T.eq("markTest: written under the reading's own notes key (phone start 2 s before the report's name)", T0 - 2, k);
            Map<String, String> n = ReadingNotes.forReading(dir, T0);
            T.ok("markTest: the reading's notes hold the mark AND its tag (nothing lost to a new key)", "1".equals(n.get("user_test")) && "Lying".equals(n.get("tag")));
            T.ok("markTest: the next reading is untouched", !ReadingNotes.forReading(dir, T0 + 3600).containsKey("user_test"));
            ReadingsLib.markTest(dir, T0, false);
            T.eq("markTest off: the latest value (0) wins", "0", ReadingNotes.forReading(dir, T0).get("user_test"));
            T.ok("markTest off: whyNotes '' again", LabMark.whyNotes(ReadingNotes.forReading(dir, T0)).isEmpty());
            long k2 = ReadingsLib.markTest(dir, T0 + 7200, true);
            T.eq("markTest: a reading with no notes gets its own second as the key", T0 + 7200, k2);
        } finally { rm(dir); }
    }

    // ------------------------------------------------------------------ (2) the suggestion
    static ReadingsLib.Ex ex(double rmssd, double pairs, double hr, double rr) { ReadingsLib.Ex x = new ReadingsLib.Ex(); x.rmssd = rmssd; x.pairs = pairs; x.hrExact = hr; x.rrMs = rr; return x; }
    static void suggestion() {
        T.ok("wholeRate: exact HR 75.02 yes, 75.2 no", ReadingsLib.wholeRate(75.02, Double.NaN) && !ReadingsLib.wholeRate(75.2, Double.NaN));
        T.ok("wholeRate: from RR 800 ms (75.0) and 857 ms (70.01) yes; 836 ms (71.77) no; 500 ms (120.0) yes", ReadingsLib.wholeRate(Double.NaN, 800) && ReadingsLib.wholeRate(Double.NaN, 857) && !ReadingsLib.wholeRate(Double.NaN, 836) && ReadingsLib.wholeRate(Double.NaN, 500));
        T.ok("wholeRate: 1714 ms (35.006) yes; nothing known no", ReadingsLib.wholeRate(Double.NaN, 1714) && !ReadingsLib.wholeRate(Double.NaN, Double.NaN));
        String s = ReadingsLib.suggest(ex(3, 40, 75.0, Double.NaN), "A", "");
        T.ok("suggest: RMSSD 3 over 40 pairs at exactly 75 bpm -> 'steady like a simulator' (" + s + ")", s.startsWith("steady like a simulator: 75 bpm exactly"));
        T.ok("suggest: from the report's RR when the history has no exact HR (rr 800)", ReadingsLib.suggest(ex(2, 60, Double.NaN, 800), "B", "").startsWith("steady like a simulator"));
        T.eq("suggest: RMSSD 4 -> none", "", ReadingsLib.suggest(ex(4, 40, 75.0, Double.NaN), "A", ""));
        T.eq("suggest: 29 pairs -> none", "", ReadingsLib.suggest(ex(2, 29, 75.0, Double.NaN), "A", ""));
        T.eq("suggest: not a whole-number rate (71.77) -> none", "", ReadingsLib.suggest(ex(2, 40, Double.NaN, 836), "A", ""));
        ReadingsLib.Ex inv = ex(30, 200, 64.3, Double.NaN); inv.inverted = true;
        T.ok("suggest: upside-down beats on strap A (no position / wrist)", ReadingsLib.suggest(inv, "A", "").startsWith("upside-down beats on strap A") && ReadingsLib.suggest(inv, "A", "Wrist").startsWith("upside-down"));
        T.eq("suggest: upside-down on strap B (right wrist) or C (ankle) is a real placement -> none", "", ReadingsLib.suggest(inv, "B", "") + ReadingsLib.suggest(inv, "C", "Ankle R"));
        T.eq("suggest: strap A worn elsewhere (Ankle R) -> none", "", ReadingsLib.suggest(inv, "A", "Ankle R"));
        ReadingsLib.Ex mt = ex(30, 200, 64.3, Double.NaN); mt.meterNote = true;
        T.ok("suggest: a meter-run note", ReadingsLib.suggest(mt, "A", "").startsWith("a meter-run note"));
        T.eq("suggest: an ordinary heart reading -> none", "", ReadingsLib.suggest(ex(28, 250, 64.3, 933), "A", ""));
        ReadingsIndex.Item it = item(T0, ReadingsIndex.ORDINARY, "ECG"); it.lx.suggest = "steady like a simulator: 75 bpm exactly, beat-to-beat change 3 ms";
        T.ok("a suggestion is never a mark: the reading still counts (status SUGGESTED, not a test)", ReadingsLib.status(it) == ReadingsLib.SUGGESTED && !ReadingsLib.isTest(it));
        it.lx.userTest = "1"; T.eq("his mark -> TEST", ReadingsLib.TEST, ReadingsLib.status(it));
        ReadingsIndex.Item ld = item(T0, ReadingsIndex.LEAD, "L1"); ld.lx.excl = "26 Nov lab block";
        T.ok("a lead run in a LabMark block (stays on the Lead shelf) is a test too", ReadingsLib.isTest(ld) && ReadingsLib.testWhy(ld).equals("Kept out of your usual: 26 Nov lab block"));
        ReadingsIndex.Item lab = item(T0, ReadingsIndex.LAB, "LAB A");
        T.ok("a guided Lab run is a test (its own words)", ReadingsLib.isTest(lab) && ReadingsLib.testWhy(lab).startsWith("Lab run A"));
    }

    // ------------------------------------------------------------------ (3) the row's words
    static void words() {
        T.eq("dur: 264 s -> 4:24", "4:24", ReadingsLib.dur(264)); T.eq("dur: none -> ''", "", ReadingsLib.dur(-1));
        T.eq("verdict 1 / 75", "Sinus rhythm", ReadingsLib.verdictGroup(1, 75)); T.eq("verdict 4 / 120", "Possible AFib", ReadingsLib.verdictGroup(4, 120));
        T.eq("verdict 5 / 120", "High heart rate", ReadingsLib.verdictGroup(5, 120)); T.eq("verdict 3 / 45", "Low heart rate", ReadingsLib.verdictGroup(3, 45));
        T.eq("verdict 6", "Inconclusive", ReadingsLib.verdictGroup(6, 70)); T.eq("verdict 2", "Unreadable", ReadingsLib.verdictGroup(2, 70)); T.eq("no verdict", "No verdict", ReadingsLib.verdictGroup(0, -1));
        T.eq("verdictWord uses StrapWords (IFU words)", "Possible AFib, high heart rate", ReadingsLib.verdictWord(4, 120));
        T.ok("strapMeta: '1/0/75' -> {1, 0, 75}; '-' / junk / code 0 -> null", Arrays.equals(new int[] { 1, 0, 75 }, ReadingsLib.strapMeta("1/0/75")) && ReadingsLib.strapMeta("-") == null && ReadingsLib.strapMeta("a/b/c") == null && ReadingsLib.strapMeta("0/0/0") == null && ReadingsLib.strapMeta(null) == null);
        ReadingsIndex.Item it = item(T0, ReadingsIndex.ORDINARY, "ECG");
        ReadingsLib.fill(it, new String[] { "A", "72", "Regular", "amber", "s", "1/0/75", "2", "6", "281", "836" }, m("dur_s", "264", "pos", "Wrist", "pro_inverted", "0"), "", null, null, null, "A");
        it.rhythm = "Regular"; it.qtcF = 433.2; it.rMv = 1.299; it.pos = "Wrist";
        T.eq("line2: rhythm · the strap's verdict · early beats", "Regular \u00b7 strap: Sinus rhythm \u00b7 2 early beats", ReadingsLib.line2(it));
        T.eq("line3: QTcF · R · position", "QTcF 433 \u00b7 R 1.30 mV \u00b7 Wrist", ReadingsLib.line3(it));
        T.ok("fill: dur, code / hr from ecg-strap, early, RMSSD, pairs, RR, strap, no suggestion", it.lx.durS == 264 && it.lx.code == 1 && it.lx.strapHr == 75 && it.lx.early == 2 && it.lx.rmssd == 6 && it.lx.pairs == 281 && it.lx.rrMs == 836 && "A".equals(it.lx.strap) && it.lx.suggest.isEmpty());
        ReadingsIndex.Item old = item(T0, ReadingsIndex.ORDINARY, "ECG");
        ReadingsLib.fill(old, new String[] { "B", "70", "", "-", "" }, m("result", "6", "strap_hr", "70"), "", new double[] { 70.0, 0 }, null, null, "A");
        T.ok("fill: an older report (no ecg-strap): the verdict from the notes result / strap_hr; no early count", old.lx.code == 6 && old.lx.strapHr == 70 && old.lx.early == -1 && old.lx.hrExact == 70.0);
        T.eq("line2 of an older report", "rhythm not stored \u00b7 strap: " + StrapWords.R6_LABEL, ReadingsLib.line2(old));
        ReadingsIndex.Item inv = item(T0, ReadingsIndex.ORDINARY, "ECG");
        ReadingsLib.fill(inv, new String[] { "A", "64", "Regular", "green", "", "1/0/64", "0", "30", "200", "937" }, m(), "", new double[] { 64.1, 1 }, null, null, "A");
        T.ok("fill: the history's inverted flag -> suggestion on strap A", inv.lx.inverted && inv.lx.suggest.startsWith("upside-down"));
        ReadingsIndex.Item sim = item(T0, ReadingsIndex.ORDINARY, "ECG");
        ReadingsLib.fill(sim, new String[] { "A", "75", "Regular", "green", "", "1/0/75", "0", "3", "300", "800" }, m("labq_one_K", "0.063"), "", null, null, null, "A");
        T.ok("fill: RMSSD 3 over 300 pairs at RR 800 -> simulator suggestion", sim.lx.suggest.startsWith("steady like a simulator: 75 bpm exactly") && sim.lx.meterNote);
        ReadingsIndex.Item mk = item(T0, ReadingsIndex.ORDINARY, "ECG");
        ReadingsLib.fill(mk, new String[] { "A", "75", "Regular" }, m("user_test", "1"), ReadingsLib.TEST_WHY, null, null, null, "A");
        ReadingsIndex.stamp(mk, UTC);
        T.ok("fill + stamp: a marked reading is a test and the search finds 'test'", ReadingsLib.isTest(mk) && ReadingsIndex.hit(mk.hay, "test", false) && !ReadingsIndex.hit(it.hay == null ? "" : it.hay, "test", false));
        T.ok("histNear: within 30 s, nearest; none beyond", ReadingsLib.histNear(map(T0 - 3, 70.0, T0 + 50, 80.0), T0)[0] == 70.0 && ReadingsLib.histNear(map(T0 + 31, 70.0), T0) == null && ReadingsLib.histNear(null, T0) == null);
    }
    static Map<Long, double[]> map(Object... kv) { Map<Long, double[]> x = new HashMap<Long, double[]>(); for (int i = 0; i + 1 < kv.length; i += 2) x.put((Long) kv[i], new double[] { (Double) kv[i + 1], 0 }); return x; }

    // ------------------------------------------------------------------ (4) filters
    static void filters() {
        ReadingsIndex.Item r1 = item(T0, ReadingsIndex.ORDINARY, "ECG"); r1.pos = "Wrist"; r1.lx.code = 1; r1.lx.strapHr = 70;
        ReadingsIndex.Item r2 = item(T0 + 60, ReadingsIndex.ORDINARY, "ECG"); r2.lx.userTest = "1"; r2.lx.code = 6; r2.lx.strapHr = 70;
        ReadingsIndex.Item r3 = item(T0 + 120, ReadingsIndex.ORDINARY, "ECG"); r3.lx.suggest = "a meter-run note is stored with it"; r3.pos = "Ankle R";
        ReadingsIndex.Item r4 = item(T0 + 180, ReadingsIndex.LAB, "LAB"); r4.labWhy = "28 Nov lab block";
        List<ReadingsIndex.Item> all = Arrays.asList(r1, r2, r3, r4);
        T.ok("statusCounts: 1 real, 2 tests, 1 suggested", Arrays.equals(new int[] { 1, 2, 1 }, ReadingsLib.statusCounts(all)));
        ReadingsLib.More mo = new ReadingsLib.More();
        T.eq("no filter: every reading", 4, ReadingsLib.keep(all, mo).size());
        mo.real(ReadingsLib.REAL); T.eq("Real readings: r1 only", Arrays.asList(r1), ReadingsLib.keep(all, mo));
        mo.real(ReadingsLib.REAL); T.ok("the same chip again: every reading", mo.real == ReadingsLib.ANY && !mo.any());
        mo.real(ReadingsLib.TEST); T.eq("Tests & lab: r2, r4", Arrays.asList(r2, r4), ReadingsLib.keep(all, mo));
        mo.clear(); mo.real(ReadingsLib.SUGGESTED); T.eq("Suggested: r3", Arrays.asList(r3), ReadingsLib.keep(all, mo));
        mo.clear(); mo.pos.add("Ankle R"); T.eq("position Ankle R: r3", Arrays.asList(r3), ReadingsLib.keep(all, mo));
        mo.clear(); mo.verdict.add("Inconclusive"); T.eq("verdict Inconclusive: r2", Arrays.asList(r2), ReadingsLib.keep(all, mo));
        mo.clear(); mo.verdict.add("No verdict"); T.eq("verdict none: r3, r4", Arrays.asList(r3, r4), ReadingsLib.keep(all, mo));
        T.eq("values: positions present (blank = 'No position')", Arrays.asList("Ankle R", "No position", "Wrist"), ReadingsLib.values(all, ReadingsLib.POS));
        T.eq("values: one strap on one copy (no strap chips are drawn for a single value)", Arrays.asList("A"), ReadingsLib.values(all, ReadingsLib.STRAP));
    }

    // ------------------------------------------------------------------ (5) lead sessions
    static ReadingsLib.Pkt pk(String letter, String key, String run, long startMs, double hr, int clean, double noise, double on) {
        ReadingsLib.Pkt p = new ReadingsLib.Pkt(); p.letter = letter; p.key = key; p.run = run; p.startMs = startMs; p.hr = hr; p.clean = clean; p.noise = noise; p.leadOn = on; p.role = letter.equals("A") ? "I" : letter.equals("B") ? "II" : "III"; p.triAt = startMs - 30000; return p;
    }
    static void sessions() {
        long e = 1797367200L;      // 15 Dec 20:40 UTC
        ReadingsIndex.Item l1 = item(e + 60, ReadingsIndex.LEAD, "L1"), l2 = item(e + 12 * 60, ReadingsIndex.LEAD, "LBV3"), l3 = item(e + 25 * 60, ReadingsIndex.LEAD, "LBV3");
        ReadingsIndex.Item o = item(e + 5 * 60, ReadingsIndex.ORDINARY, "ECG"), early = item(e - 3 * 3600, ReadingsIndex.LEAD, "L7");
        List<ReadingsIndex.Item> day = Arrays.asList(l3, l2, o, l1, early);      // newest first, as byDay gives it
        List<Object> rows = ReadingsLib.rows(day);
        T.eq("rows: the sitting (3 runs within 45 min of each other) is ONE session at its newest run, the ordinary reading on its own, the 17:40 run its own session", 3, rows.size());
        T.ok("rows: order session(3) / ordinary / session(1)", rows.get(0) instanceof ReadingsLib.Session && rows.get(1) == o && rows.get(2) instanceof ReadingsLib.Session);
        ReadingsLib.Session s = (ReadingsLib.Session) rows.get(0);
        T.eq("session runs in the order of the sitting", Arrays.asList(l1, l2, l3), s.runs);
        T.eq("session codes", "L1, LBV3, LBV3", s.codes());
        List<ReadingsLib.Pkt> all = Arrays.asList(pk("A", "L1|1", "L1", (e + 60) * 1000L, 64, 230, 8, 0.99), pk("B", "L1|1", "L1", (e + 61) * 1000L, 64.4, 220, 11, 0.97), pk("C", "L1|1", "L1", (e + 60) * 1000L, 63.8, 210, 14, 0.95),
            pk("B", "L7|9", "L7", (e + 60) * 1000L, 70, 100, 9, 0.9));
        l1.leadKey = "L1|1";
        List<ReadingsLib.Pkt> got = ReadingsLib.pktsOf(all, l1.leadKey, "L1", l1.ts);
        T.eq("pktsOf: the three straps of the run (same key), A B C", "ABC", got.get(0).letter + got.get(1).letter + got.get(2).letter);
        T.eq("pktsOf: without this copy's own packet, the same run code within 30 s", 3, ReadingsLib.pktsOf(all, "", "L1", e + 62).size());
        T.eq("pktsOf: another run code at the same time is not this run", 0, ReadingsLib.pktsOf(all, "", "L3", e + 62).size());
        l1.lx.pkts.addAll(got); l2.lx.h10 = true;
        T.eq("devices: A B C H10", "A B C H10", s.devices());
        T.eq("pktLine", "B \u00b7 lead II \u00b7 64 bpm \u00b7 220 clean beats \u00b7 noise 11 \u00b5V \u00b7 contact 97 %", ReadingsLib.pktLine(got.get(1)));
        ReadingsLib.Pkt bare = new ReadingsLib.Pkt(); bare.letter = "C";
        T.eq("pktLine: a packet without numbers says only its strap", "C", ReadingsLib.pktLine(bare));
        T.eq("pktFile = LeadStore.name's rule", "L1_" + (got.get(0).triAt) + "_A.bin", ReadingsLib.pktFile(got.get(0)));
        File[] fs = { new File("h10_ecg_" + (e + 30) + ".csv"), new File("h10_rr_1797367000.csv"), new File("h10_ecg_x.csv") };
        T.eq("h10Spans: only h10_ecg_<start>.csv", 1, ReadingsLib.h10Spans(fs).size());
        List<long[]> sp = new ArrayList<long[]>(); sp.add(new long[] { e, e + 600 });
        T.ok("h10Over: overlap / none / unknown duration 60 s", ReadingsLib.h10Over(sp, e + 590, 300) && !ReadingsLib.h10Over(sp, e + 601, 300) && ReadingsLib.h10Over(sp, e - 50, -1) && !ReadingsLib.h10Over(sp, e - 61, -1));
        ReadingsLib.Session one = (ReadingsLib.Session) rows.get(2);
        T.eq("a lone lead run is a session of one", Arrays.asList(early), one.runs);
        String st = ReadingsLib.sessionText(s, UTC);
        T.ok("sessionText: the header, each run and every strap line, H10", st.startsWith("Lead session Tue 15 Dec 2026, 20:41 to 21:05: 3 runs (L1, LBV3, LBV3); devices A B C H10") && st.contains("    B \u00b7 lead II") && st.contains("H10: an H10 ECG file overlaps"));
    }

    // ------------------------------------------------------------------ (6) the Send runs plan
    static void zipPlan() {
        long e = 1797367200L;
        ReadingsIndex.Item l1 = item(e + 60, ReadingsIndex.LEAD, "L1"), l2 = item(e + 12 * 60, ReadingsIndex.LEAD, "LBV3"), o = item(e + 5 * 60, ReadingsIndex.ORDINARY, "ECG"), lab = item(e + 40 * 60, ReadingsIndex.LAB, "LAB A");
        o.lx.durS = 264; o.tag = "Lying"; o.rhythm = "Regular, early beats"; o.bpm = 72.4; o.grade = "A"; o.qtcF = 433; o.lx.code = 1; o.lx.strapHr = 75; o.lx.early = 2; o.lx.suggest = "a meter-run note is stored with it";
        l1.lx.pkts.add(pk("B", "k", "L1", 0, 64, 220, 11, 0.97)); l1.lx.pkts.add(pk("C", "k", "L1", 0, 64, 220, 11, 0.97)); l1.lx.h10 = true;
        T.eq("folder: date_clock_type_start", "2026-12-15_2045_ECG_" + (e + 300), ReadingsLib.folder(o, UTC));
        T.eq("folder: a Lab run's badge without spaces", "2026-12-15_2120_LABA_" + (e + 2400), ReadingsLib.folder(lab, UTC));
        List<ReadingsIndex.Item> chosen = Arrays.asList(lab, l2, o, l1);
        List<String[]> plan = ReadingsLib.plan(chosen, UTC);
        T.eq("plan: one entry per reading, in time order", "" + l1.ts + o.ts + l2.ts + lab.ts, plan.get(0)[0] + plan.get(1)[0] + plan.get(2)[0] + plan.get(3)[0]);
        T.eq("plan: a session's readings inside the session folder", "2026-12-15_2041_session_L1-LBV3/2026-12-15_2041_L1_" + l1.ts + "/", plan.get(0)[1]);
        T.ok("plan: the ordinary and the lab reading have their own folder (no session)", plan.get(1)[2].isEmpty() && plan.get(3)[2].isEmpty() && plan.get(2)[2].equals("2026-12-15_2041_session_L1-LBV3/"));
        String mf = ReadingsLib.manifest(chosen, UTC);
        String[] ln = mf.split("\n");
        T.eq("manifest: header + 4 rows", 5, ln.length);
        T.eq("manifest: the header", ReadingsLib.MANIFEST_HEAD, ln[0]);
        T.eq("manifest: every row has the header's 20 fields (quoted commas kept together)", 20, fields(ln[2]).size());
        T.eq("manifest: the ordinary row", Arrays.asList("2026-12-15_2045_ECG_" + o.ts + "/", "" + o.ts, "2026-12-15 20:45:00", "264", "ECG", "", "A", "", "Lying", "A", "72", "Regular, early beats", "Sinus rhythm", "2", "433", "yes", "", "a meter-run note is stored with it", "", ""), fields(ln[2]));
        T.ok("manifest: the lead row names its session, straps and H10", fields(ln[1]).get(5).equals("2026-12-15_2041_session_L1-LBV3/") && fields(ln[1]).get(18).equals("B C") && fields(ln[1]).get(19).equals("yes"));
        T.ok("manifest: the lab row says it does not count, and why", fields(ln[4]).get(15).equals("no") && fields(ln[4]).get(16).startsWith("Lab run A"));
        T.eq("zipName: one day", "MG_runs_A_2026-12-15_4.zip", ReadingsLib.zipName("A", chosen, UTC));
        T.eq("zipName: a range", "MG_runs_B_2026-12-14_to_2026-12-15_2.zip", ReadingsLib.zipName("B", Arrays.asList(o, item(o.ts - 86400, 0, "ECG")), UTC));
        T.eq("rangeText: one day", "Tue 15 Dec 2026", ReadingsLib.rangeText(chosen, UTC));
        T.ok("keepMember: unknown_frames_*.hex out (serial), every other file in", !ReadingsLib.keepMember("unknown_frames_20261221.hex") && ReadingsLib.keepMember("ecg_500hz_live.csv") && ReadingsLib.keepMember("live_raw_1797881637.bin") && ReadingsLib.keepMember("firmware_console.txt") && !ReadingsLib.keepMember(null));
        String rd = ReadingsLib.readme("made_by=MG Heart 0.148.0-pro copy=A kind=runs", 4, 1, "Tue 15 Dec 2026");
        T.ok("readme: the mark line first, counts, the layout and what is left out", rd.startsWith("made_by=MG Heart 0.148.0-pro copy=A kind=runs\nMG Heart: Send runs. 4 readings (1 lead session), Tue 15 Dec 2026.") && rd.contains("00_MANIFEST.csv") && rd.contains("unknown_frames_*.hex") && rd.contains("packets/"));
        // the cap: never more than SEND_MAX, a session never cut in half
        List<ReadingsIndex.Item> many = new ArrayList<ReadingsIndex.Item>();
        for (int i = 0; i < 45; i++) many.add(item(e - i * 3600L, ReadingsIndex.ORDINARY, "ECG"));
        T.eq("capped: 45 ordinary -> the newest 40", 40, ReadingsLib.capped(many).size());
        T.eq("capped: the newest kept", e, ReadingsLib.capped(many).get(0).ts);
        List<ReadingsIndex.Item> withS = new ArrayList<ReadingsIndex.Item>();
        for (int i = 0; i < 38; i++) withS.add(item(e - i * 3600L, ReadingsIndex.ORDINARY, "ECG"));
        for (int i = 0; i < 3; i++) withS.add(item(e - 38 * 3600L - i * 600L, ReadingsIndex.LEAD, "L1"));
        T.eq("capped: 38 + a 3-run session -> 38 (the session waits whole for the next zip)", 38, ReadingsLib.capped(withS).size());
        T.eq("capped: a session bigger than the cap alone still goes whole", 3, ReadingsLib.capped(withS.subList(38, 41)).size());
        T.eq("csv: a field with a comma or a quote is quoted", "\"a, \"\"b\"\"\"", ReadingsLib.csv("a, \"b\""));
    }

    /** A CSV line split on commas outside quotes. */
    static List<String> fields(String line) {
        List<String> out = new ArrayList<String>(); StringBuilder b = new StringBuilder(); boolean q = false;
        for (int i = 0; i < line.length(); i++) { char c = line.charAt(i); if (c == '"') { if (q && i + 1 < line.length() && line.charAt(i + 1) == '"') { b.append('"'); i++; } else q = !q; } else if (c == ',' && !q) { out.add(b.toString()); b.setLength(0); } else b.append(c); }
        out.add(b.toString()); return out;
    }

    // ------------------------------------------------------------------ end to end: reports + notes on disk -> the Readings rows, BaselineStore and the history path
    static void endToEnd() throws Exception {
        File dir = tmp("e2e");
        try {
            for (int i = 0; i < 5; i++) Merge147Test.report(dir, T0 + i * 3600L, "A", 60 + i, 20 + i, 40);
            for (int i = 0; i < 5; i++) { ReadingNotes.put(dir, T0 + i * 3600L - 2, "tag", "Table"); ReadingNotes.put(dir, T0 + i * 3600L - 2, "dur_s", "180"); ReadingNotes.put(dir, T0 + i * 3600L - 2, "result", "1"); ReadingNotes.put(dir, T0 + i * 3600L - 2, "strap_hr", String.valueOf(60 + i)); }
            List<Baseline.Reading> base = BaselineStore.sync(dir, "A", 0.06358, UTC, -1L);
            List<ReadingsIndex.Item> rows = ReadingsData.build(dir, base, null, UTC, null, null);
            T.eq("rows: five readings, none a test", "5/0", rows.size() + "/" + ReadingsLib.statusCounts(rows)[1]);
            T.ok("rows: the notes reached the library fields (dur 180, verdict 1)", rows.get(0).lx.durS == 180 && rows.get(0).lx.code == 1 && "Sinus rhythm".equals(ReadingsLib.verdictGroup(rows.get(0).lx.code, rows.get(0).lx.strapHr)));
            OwnRange.Hist h0 = OwnRange.load(dir, "");
            ReadingsLib.markTest(dir, T0 + 2 * 3600L, true);      // the 11:33 reading
            base = BaselineStore.sync(dir, "A", 0.06358, UTC, -1L);
            rows = ReadingsData.build(dir, base, null, UTC, null, null);
            ReadingsIndex.Item mk = null; for (ReadingsIndex.Item it : rows) if (it.ts == T0 + 2 * 3600L) mk = it;
            T.ok("after the mark: that row is a test (Lab shelf, LAB badge, his reason), the others real", mk != null && ReadingsLib.isTest(mk) && mk.kind == ReadingsIndex.LAB && ReadingsLib.TEST_WHY.equals(mk.labWhy) && ReadingsLib.statusCounts(rows)[0] == 4);
            T.ok("after the mark: its tag survives (the mark went under the reading's own notes key)", mk != null && "Table".equals(mk.tag));
            Baseline.Reading bm = null; for (Baseline.Reading r : base) if (r.ts == T0 + 2 * 3600L) bm = r;
            T.ok("BaselineStore (your usual, Trends): the marked reading's excl is his reason, labOut", bm != null && ReadingsLib.TEST_WHY.equals(bm.excl) && bm.labOut());
            OwnRange.Hist h1 = OwnRange.load(dir, "");
            T.eq("OwnRange (the report card's / PDF's history): one more left out after the mark", h0.labOut + 1, h1.labOut);
            ReadingsLib.markTest(dir, T0 + 2 * 3600L, false);
            base = BaselineStore.sync(dir, "A", 0.06358, UTC, -1L);
            rows = ReadingsData.build(dir, base, null, UTC, null, null);
            T.eq("mark taken off: five real readings again", 5, ReadingsLib.statusCounts(rows)[0]);
        } finally { rm(dir); }
    }

    // ------------------------------------------------------------------ the page's wiring (source guards; the UI itself runs only on the phone)
    static void wiring() throws Exception {
        String rd = T.text(SRC + "ReadingsData.java");
        int mk = rd.indexOf("ReadingsIndex.markLab147(it, br);"), fl = rd.indexOf("ReadingsLib.fill(it, h, nt, br == null ? \"\" : br.excl, ReadingsLib.histNear(hist, ts), pk148, h10s148, copy148);"), st = rd.indexOf("out.add(ReadingsIndex.stamp(it, tz));");
        T.ok("ReadingsData: fill after markLab147 and before stamp() (its search words)", mk > 0 && fl > mk && st > fl);
        T.ok("ReadingsData: one read of the packets, own ones as LeadStore.ofLetter did, all for the session card", rd.contains("List<LeadPacket> ps148 = LeadStore.all(ld);") && rd.contains("leadsHeld = leads(own148); allHeld148 = leads(ps148);"));
        T.ok("ReadingsData: the history is read, never written", rd.contains("getString(\"ecg_history_json\", \"[]\")") && !rd.contains("putString("));
        String ra = T.text(SRC + "ReadingsActivity.java");
        T.ok("ReadingsActivity: status chips, group chips, the library filter before the page's own (list and grid)", ra.contains("chipsStatus148();") && ra.contains("chipsGroups148();") && ra.contains("ReadingsIndex.apply(ReadingsLib.keep(items, more), f)") && ra.contains("ReadingsIndex.grid(ReadingsLib.keep(items, more), f, rows)"));
        T.ok("ReadingsActivity: day rows with session cards, the mark on a worker thread, Send day / Send these / Share this reading in Research mode", ra.contains("dayRows148(d.items);") && ra.contains("ReadingsLib.markTest(dir, it.ts, on);") && ra.contains("\"readings-mark\"")
                && ra.contains("RunsZip.send(this, chosen)") && ra.contains("RunsZip.shareOne(ReadingsActivity.this, it)") && ra.contains("if (!UxKit.research(this)) return;"));
        T.ok("ReadingsActivity: Clear filters clears the library's too", ra.contains("f.clear(); more.clear(); search.setText(\"\");"));
        String rz = T.text(SRC + "RunsZip.java"), rl = T.text(SRC + "ReadingsLib.java");
        T.ok("RunsZip: every Full pull file but the serial-bearing frames (keepMember), events_db too, the manifest and README first", rz.contains("if (ReadingsLib.keepMember(e.getKey())) put(z, p[1] + e.getKey(), e.getValue());") && rz.contains("ReadingPull.addEventsDb(a, files);")
                && rz.indexOf("ReadingsLib.README") < rz.indexOf("ReadingsLib.MANIFEST") && rz.indexOf("ReadingsLib.MANIFEST, ReadingsLib.manifest") < rz.indexOf("for (String[] p : ReadingsLib.plan(chosen, tz))"));
        T.ok("RunsZip / ReadingsLib: no delete, no file truncation, no SQL, no strap call", NoDeleteGuardTest.writers(NoDeleteGuardTest.codeOf(rz)) == 0 && !NoDeleteGuardTest.codeOf(rz).contains(".delete(") && !NoDeleteGuardTest.codeOf(rl).contains(".delete(")
                && NoDeleteGuardTest.writers(NoDeleteGuardTest.codeOf(rl)) == 0 && !rz.contains("execSQL") && !rz.contains("SendGate") && !rz.contains("Protocol."));
        T.ok("ReadingsLib.markTest appends one note (ReadingNotes.put, append mode)", rl.contains("ReadingNotes.put(dir, k, TEST_NOTE, on ? TEST_ON : TEST_OFF);") && T.text(SRC + "ReadingNotes.java").contains("new FileWriter(new File(dir, \"reading_notes.csv\"), true)"));
        T.ok("LabMark.whyNotes reads the mark (one hook: Baseline, OwnRange, PooledSegments, TrendSeries through Reading.labOut)", T.text(SRC + "LabMark.java").contains("ReadingsLib.userTest(notes) ? ReadingsLib.TEST_WHY : \"\""));
        T.ok("the zips are saved the Full pull's / the page's own way", T.text(SRC + "ReadingPull.java").contains("static Uri newZip148(ContentResolver cr, String name) { return newZipUri(cr, name); }") && T.text(SRC + "ReadingPdf.java").contains("static Uri save148(Activity a, String name, ProPdfAndroid pen) throws Exception { return save(a, name, pen); }"));
    }

    static File tmp(String n) { File d = new File(System.getProperty("java.io.tmpdir"), "readingslib_" + n + "_" + System.nanoTime()); d.mkdirs(); return d; }
    static void rm(File d) { File[] fs = d.listFiles(); if (fs != null) for (File f : fs) f.delete(); d.delete(); }
}
