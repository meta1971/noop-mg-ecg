package com.noop.mgecg;

// FILE VERSION 0.140.0 (15 Dec 2026): NEW. (1) mg_strap_events.csv: no event id is left out of the log rows any more (3 / 29 / 63 / 124 were); the rows of daylog.db strap_events that no
// log row holds follow, keyed as the table keys them (id, strap time, body; phone time within 3 s when the strap clock was not plausible), with the payload rebuilt so the body sits at byte 9
// as in a log row; eventRow itself unchanged. (2) mg_r18_minutes.csv: three columns at the very end, each checked against an independent computation on synthetic records (fixed seeds, gaps,
// minute edges): hr_lead7_mean (heart rate byte 22 of the record 7 s after each second), lock_held_s (byte 108 != -128), cadence_b59 (median 60 / (byte 59 x 0.00502) over the seconds the
// step counter rose against a record at most 2 s before); the first 17 columns equal the 0.139.0 per-minute pass for every minute (Minutes.add unchanged, SHA-256 of its text). (3) The
// export index lines of both files. The table is only read (no CREATE / INSERT / DELETE / ALTER on strap_events in SummaryExport).
// Review 140: (M6) a db row the table stored at phone time carries the strap's own clock from its stored text ('strap clock N not plausible'; unreadable: strap_ts empty, bytes 1-4 zero);
// (L1) cadence_b59 leaves out byte 59 >= 255 (a cap).

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;

public final class ExportMergeTest {
    private ExportMergeTest() {}

    static final String SRC = "app/src/main/java/com/noop/mgecg/";
    static final String OLD_MIN_HEADER = "minute_unix,minute_local,seconds,hr_mean,hr_min,hr_max,beat_intervals,skin_c_mean,cell_c_mean,steps_end,activity_max,sleep_state_mode,spo2_percent_max,b82_status_max,pulse_lock_lost_pct,optical_quality_mean,accel_step_max_g";
    /** SHA-256 of the text of Minutes.add and Rows.eventRow in 0.139.0 (= main f09183c), as RingMeaningTest.method cuts them. */
    static final String ADD_SHA = "6a6d0c6996b8c7c53947e7d8155fe6ebd30981ac489772858f0a499464079b19", EVENTROW_SHA = "9dabc48670af7ea16db980b15ba72d34c2eb51913915ccbb15e0d1cea1697036";

    static String sha(String s) throws Exception { StringBuilder b = new StringBuilder(); for (byte x : MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8))) b.append(String.format("%02x", x & 255)); return b.toString(); }

    public static void main(String[] a) throws Exception {
        T.suite("ExportMergeTest");
        events();
        minutes();
        source();
        System.exit(T.done());
    }

    // ------------------------------------------------------------------ strap events
    static String payloadHex(long ts, int sub, int[] inner, boolean spaces) {
        int[] p = new int[9 + inner.length];
        p[0] = 0; p[1] = (int) (ts & 255); p[2] = (int) ((ts >> 8) & 255); p[3] = (int) ((ts >> 16) & 255); p[4] = (int) ((ts >> 24) & 255); p[5] = sub & 255; p[6] = (sub >> 8) & 255; p[7] = inner.length & 255; p[8] = (inner.length >> 8) & 255;
        System.arraycopy(inner, 0, p, 9, inner.length);
        StringBuilder s = new StringBuilder(); for (int x : p) { if (spaces && s.length() > 0) s.append(' '); s.append(String.format("%02X", x)); } return s.toString();
    }
    static String hex(int[] v) { StringBuilder s = new StringBuilder(); for (int x : v) s.append(String.format("%02X", x)); return s.toString(); }
    static String logLine(long ms, int id, String name, String src, long ts, int sub, int[] inner) {
        return "2026-12-14 16:34:06.918\t" + ms + "\tEVENT id=" + id + " name=" + name + " seq=12 ch=0005 src=" + src + " frameLen=" + (24 + inner.length) + " payloadLen=" + (9 + inner.length) + " ts=" + ts
                + " sub=0.500 tsPlausible=" + (ts > 1700000000L && ts < ms / 1000L + 86400L ? 1 : 0) + " payload=" + payloadHex(ts, 16384, inner, true);
    }

    static void events() {
        for (int id = 0; id < 256; id++) if (SummaryExport.Rows.skipEvent(id)) { T.ok("no event id is left out (" + id + ")", false); break; }
        T.ok("no event id is left out of the log rows (0..255)", true);
        long ms = 1797266046918L, ts = 1797266040L;
        int[] in3 = { 0x01, 0xE8, 0x03, 0, 0, 0x2C, 0x10, 0, 0, 0 }, in63 = { 0x00, 0x34, 0x12, 0x10, 0x0E, 0x2C, 0x01, 0x0B, 0x01, 0x80, 0x02 };
        String r3 = SummaryExport.Rows.eventRow(logLine(ms, 3, "BATTERY_LEVEL", "live", ts, 0, in3), 0L), r63 = SummaryExport.Rows.eventRow(logLine(ms, 63, "EXTENDED_BATTERY_INFORMATION", "pull", ts, 0, in63), 0L);
        T.ok("event 3 gives a row " + r3, r3 != null && r3.startsWith(ms + ",3,BATTERY_LEVEL,12,live," + ts + ",") && r3.endsWith("," + (9 + in3.length) + "," + payloadHex(ts, 16384, in3, false)));
        T.ok("event 63 gives a row", r63 != null && r63.startsWith(ms + ",63,EXTENDED_BATTERY_INFORMATION,12,pull," + ts + ","));
        for (int id : new int[] { 29, 124, 16, 110, 120 }) T.ok("event " + id + " gives a row", SummaryExport.Rows.eventRow(logLine(ms, id, "N" + id, "live", ts, 0, in3), 0L) != null);
        T.ok("the period still applies (a row before since is left out)", SummaryExport.Rows.eventRow(logLine(ms, 3, "B", "live", ts, 0, in3), ms + 1) == null);
        // body and key, as StrapEvents.inner / the table key
        T.eq("innerHex = the body (bytes 9 ..)", hex(in3), SummaryExport.Rows.innerHex(payloadHex(ts, 16384, in3, false)));
        T.eq("innerHex: a length field longer than the bytes = what is there", "AABB", SummaryExport.Rows.innerHex("00" + "08C2A16B" + "0040" + "0900" + "AABB"));
        T.eq("innerHex: below 9 bytes = null", null, SummaryExport.Rows.innerHex("0011223344556677"));
        T.eq("innerHex: lower case in, upper case out", "ABCD", SummaryExport.Rows.innerHex("00" + "08c2a16b" + "0040" + "0200" + "abcd"));
        T.eq("eventKey, plausible strap clock: id|ts|body", "3|" + ts + "|" + hex(in3), SummaryExport.Rows.eventKey(3, ms, payloadHex(ts, 16384, in3, false)));
        T.eq("eventKey, strap clock not plausible: id|P<phone s>|body", "16|P" + (ms / 1000L) + "|" + hex(in3), SummaryExport.Rows.eventKey(16, ms, payloadHex(1000L, 0, in3, false)));
        T.eq("eventKey, strap clock 2 h ahead of the phone: still plausible (StrapEvents.store's rule: under a day)", "16|" + (ms / 1000L + 7200L) + "|" + hex(in3), SummaryExport.Rows.eventKey(16, ms, payloadHex(ms / 1000L + 7200L, 0, in3, false)));
        T.eq("eventKey, strap clock over a day ahead: not plausible", "16|P" + (ms / 1000L) + "|" + hex(in3), SummaryExport.Rows.eventKey(16, ms, payloadHex(ms / 1000L + 86400L, 0, in3, false)));
        // merge
        Set<String> seen = new HashSet<>(); Map<Integer, String> names = new HashMap<>();
        SummaryExport.Rows.noteEvent(r3, seen, names); SummaryExport.Rows.noteEvent(r63, seen, names);
        SummaryExport.Rows.noteEvent("1797266003332,0x1D,TIMER_0x1D,,,,,,8,0011223344556677", seen, names);
        T.eq("two keys noted, the timer row skipped", 2, seen.size());
        T.eq("names noted", "BATTERY_LEVEL", names.get(3));
        T.ok("a stored event the log holds is not added again", SummaryExport.Rows.dbSeen(seen, 3, ts, hex(in3).toLowerCase(Locale.US), "battery 100.0 %, 4140 mV, charger 0"));
        T.ok("a stored event the log lacks is added (other time)", !SummaryExport.Rows.dbSeen(seen, 3, ts + 300, hex(in3), "battery 100.0 %"));
        T.ok("... (other body)", !SummaryExport.Rows.dbSeen(seen, 63, ts, hex(in3), "x"));
        T.ok("... (other id)", !SummaryExport.Rows.dbSeen(seen, 29, ts, hex(in3), "x"));
        String rbad = SummaryExport.Rows.eventRow(logLine(ms, 16, "SET_RTC", "live", 1000L, 0, in3), 0L);
        SummaryExport.Rows.noteEvent(rbad, seen, names);
        for (int d = -3; d <= 3; d++) T.ok("strap clock not plausible: the table's phone-time row " + d + " s off matches", SummaryExport.Rows.dbSeen(seen, 16, ms / 1000L + d, hex(in3), "; strap clock 1000 not plausible, stored at phone time"));
        T.ok("... 4 s off does not", !SummaryExport.Rows.dbSeen(seen, 16, ms / 1000L + 4, hex(in3), "strap clock 1000 not plausible, stored at phone time"));
        // the db row and its round trip
        String db = SummaryExport.Rows.dbEventRow(1797266050000L, ts, 63, "Extended battery", hex(in63).toLowerCase(Locale.US));
        String[] c = db.split(",", -1);
        T.eq("db row: 10 columns", 10, c.length);
        T.eq("db row: log_ms, id, name, seq empty, src db, strap_ts, sub_s / phone_minus empty", "1797266050000|63|Extended battery||db|" + ts + "||", c[0] + "|" + c[1] + "|" + c[2] + "|" + c[3] + "|" + c[4] + "|" + c[5] + "|" + c[6] + "|" + c[7]);
        T.eq("db row: payload rebuilt (00, ts LE, sub-second 00 00, length LE, body)", payloadHex(ts, 0, in63, false), c[9]);
        T.eq("db row: payload_len", String.valueOf(9 + in63.length), c[8]);
        Set<String> s2 = new HashSet<>(); SummaryExport.Rows.noteEvent(db, s2, null);
        T.ok("db row round trip: its key is the table's key", s2.contains("63|" + ts + "|" + hex(in63)) && SummaryExport.Rows.dbSeen(s2, 63, ts, hex(in63), "x"));
        // M6: a phone-time row
        String decBad = "; strap clock 1000 not plausible, stored at phone time";
        T.eq("strapClockOf: the strap's own clock from the stored text", 1000L, SummaryExport.Rows.strapClockOf(decBad));
        T.eq("strapClockOf: with a decoded text before it", 4294967295L, SummaryExport.Rows.strapClockOf("battery 71.0 %, 4012 mV, charger 0; strap clock 4294967295 not plausible, stored at phone time"));
        T.eq("strapClockOf: none", -1L, SummaryExport.Rows.strapClockOf("battery 71.0 %"));
        T.eq("strapClockOf: null", -1L, SummaryExport.Rows.strapClockOf(null));
        T.eq("strapClockOf: over 32 bits", -1L, SummaryExport.Rows.strapClockOf("strap clock 9999999999 not plausible"));
        String[] cb = SummaryExport.Rows.dbEventRow(1797266050000L, 1797266050L, 16, "SET_RTC", hex(in3), decBad).split(",", -1);
        T.eq("phone-time row: strap_ts = the strap's own clock, not the table's phone time", "1000", cb[5]);
        T.eq("phone-time row: payload bytes 1-4 = the strap's own clock", payloadHex(1000L, 0, in3, false), cb[9]);
        T.eq("phone-time row: log_ms stays the table's ms", "1797266050000", cb[0]);
        String[] cu = SummaryExport.Rows.dbEventRow(1797266050000L, 1797266050L, 16, "SET_RTC", hex(in3), "x; strap clock ? not plausible").split(",", -1);
        T.eq("phone-time row, clock unreadable: strap_ts empty", "", cu[5]);
        T.eq("phone-time row, clock unreadable: payload bytes 1-4 zero", payloadHex(0L, 0, in3, false), cu[9]);
        T.eq("a plausible row: the 6-argument form = the 5-argument form", SummaryExport.Rows.dbEventRow(1L, ts, 3, "B", hex(in3)), SummaryExport.Rows.dbEventRow(1L, ts, 3, "B", hex(in3), "battery 100.0 %"));
        T.ok("db row: a name with a comma is quoted", SummaryExport.Rows.dbEventRow(1L, ts, 999, "Event, odd", "").contains(",\"Event, odd\",,db,"));
        T.eq("db row: empty body", payloadHex(ts, 0, new int[0], false), SummaryExport.Rows.dbEventRow(1L, ts, 999, "x", null).split(",", -1)[9]);
        // random: every log row's key equals the key of the db row the table would store for it
        Random rnd = new Random(140);
        int same = 0;
        for (int k = 0; k < 2000; k++) {
            int id = rnd.nextInt(130); long t = 1797200000L + rnd.nextInt(100000); int[] inner = new int[rnd.nextInt(40)]; for (int i = 0; i < inner.length; i++) inner[i] = rnd.nextInt(256);
            long m = t * 1000L + rnd.nextInt(5000);
            String row = SummaryExport.Rows.eventRow(logLine(m, id, "N", "live", t, 0, inner), 0L);
            Set<String> sk = new HashSet<>(); SummaryExport.Rows.noteEvent(row, sk, null);
            if (SummaryExport.Rows.dbSeen(sk, id, t, hex(inner), "") && !SummaryExport.Rows.dbSeen(sk, id, t + 1, hex(inner), "")) same++;
        }
        T.eq("2,000 random events: the log row's key = the table key (and only it)", 2000, same);
    }

    // ------------------------------------------------------------------ minutes
    static byte[] rec(long ts, int hr, int b108, int steps, int b59, Random r) {
        byte[] f = new byte[124];
        for (int i = 0; i < f.length; i++) f[i] = (byte) r.nextInt(256);
        f[8] = 47; f[9] = 18;
        f[15] = (byte) ts; f[16] = (byte) (ts >> 8); f[17] = (byte) (ts >> 16); f[18] = (byte) (ts >> 24);
        f[22] = (byte) hr; f[108] = (byte) b108; f[57] = (byte) steps; f[58] = (byte) (steps >> 8); f[59] = (byte) b59; f[60] = 0;
        f[73] = (byte) (r.nextBoolean() ? 0x78 : 0xC4); f[74] = (byte) (r.nextBoolean() ? 0x0D : (byte) 0xEC);      // skin sometimes -5000 (0xEC78)
        return f;
    }

    /** The 20 columns of each minute worked out without SummaryExport's pass: the 0.139.0 Minutes per minute for the first 17, the rules above for the 3 new. */
    static Map<Long, String> expected(List<byte[]> rs) {
        Map<Long, List<byte[]>> byMin = new TreeMap<>(); Map<Long, Integer> hrAt = new HashMap<>();
        for (byte[] f : rs) { long ts = R18Codec.ts(f); byMin.computeIfAbsent(ts / 60L, k -> new ArrayList<>()).add(f); hrAt.put(ts, R18Codec.hr(f)); }
        Map<Long, List<Double>> cad = new HashMap<>();
        for (int i = 1; i < rs.size(); i++) {
            long t0 = R18Codec.ts(rs.get(i - 1)), t1 = R18Codec.ts(rs.get(i));
            if (t1 - t0 >= 1 && t1 - t0 <= 2 && R18Codec.steps(rs.get(i)) > R18Codec.steps(rs.get(i - 1)) && (rs.get(i)[59] & 255) > 0 && (rs.get(i)[59] & 255) < 255) cad.computeIfAbsent(t1 / 60L, k -> new ArrayList<>()).add(60.0 / ((rs.get(i)[59] & 255) * 0.00502));
        }
        Map<Long, String> out = new TreeMap<>();
        for (Map.Entry<Long, List<byte[]>> e : byMin.entrySet()) {
            SummaryExport.Minutes m = new SummaryExport.Minutes(); m.reset(e.getKey());
            double ls = 0; int ln = 0, held = 0;
            for (byte[] f : e.getValue()) { m.add(f); long ts = R18Codec.ts(f); Integer h = hrAt.get(ts + 7); if (h != null && h > 0) { ls += h; ln++; } if (f[108] != (byte) -128) held++; }
            String old = m.row(); String[] oc = old.trim().split(",", -1); StringBuilder first = new StringBuilder(); for (int i = 0; i < 17; i++) { if (i > 0) first.append(','); first.append(oc[i]); }
            List<Double> cv = cad.get(e.getKey()); String cs = "";
            if (cv != null && !cv.isEmpty()) { java.util.Collections.sort(cv); int n = cv.size(); cs = String.format(Locale.US, "%.1f", n % 2 == 1 ? cv.get(n / 2) : (cv.get(n / 2 - 1) + cv.get(n / 2)) / 2.0); }
            out.put(e.getKey(), first + "," + (ln > 0 ? String.format(Locale.US, "%.1f", ls / ln) : "") + "," + held + "," + cs);
        }
        return out;
    }

    static List<String> run(List<byte[]> rs) throws Exception {
        StringBuilder sb = new StringBuilder(); SummaryExport.MinutePass mp = new SummaryExport.MinutePass(sb);
        for (byte[] f : rs) mp.rec(f);
        mp.end();
        List<String> l = new ArrayList<>(); for (String s : sb.toString().split("\n")) if (!s.isEmpty()) l.add(s);
        T.eq("rows counted = rows written", (long) l.size(), mp.rows);
        return l;
    }

    static void minutes() throws Exception {
        T.eq("header: the 0.139.0 header + three columns at the end", OLD_MIN_HEADER + ",hr_lead7_mean,lock_held_s,cadence_b59", SummaryExport.MIN_HEADER);
        Random r = new Random(7);
        long t0 = 1797265200L;      // 14 Dec 16:20:00
        // hand-made minute: seconds 0..59 hr 60+s, 7-s lead from the next minute's first 7 s
        List<byte[]> rs = new ArrayList<>();
        for (int s = 0; s < 67; s++) rs.add(rec(t0 + s, 60 + s, s % 3 == 0 ? -128 : 5, 100 + s / 2, 120, r));
        List<String> rows = run(rs);
        T.eq("two minutes", 2, rows.size());
        String[] c0 = rows.get(0).split(",", -1);
        T.eq("20 columns", 20, c0.length);
        T.eq("hr_lead7_mean of minute 1 = mean of hr at s+7, s 0..59 = mean(67..126) = 96.5", "96.5", c0[17]);
        T.eq("lock_held_s = 40 (every third second lost)", "40", c0[18]);
        T.eq("cadence_b59 = 60 / (120 x 0.00502) = 99.6 (counter rose every other second)", "99.6", c0[19]);
        String[] c1 = rows.get(1).split(",", -1);
        T.eq("minute 2 (7 s): no record 7 s after any of them", "", c1[17]);
        // a record at exactly 7 s past a minute's end closes it; one at 6 s still feeds it
        List<byte[]> e = new ArrayList<>(); e.add(rec(t0 + 59, 70, 0, 0, 0, r)); e.add(rec(t0 + 66, 90, 0, 0, 0, r)); e.add(rec(t0 + 67, 99, 0, 0, 0, r));
        T.eq("6 s past the minute feeds it (59 + 7 = 66)", "90.0", run(e).get(0).split(",", -1)[17]);
        // a gap: no record 7 s later -> empty; hr 0 at s+7 -> not counted
        List<byte[]> g = new ArrayList<>(); g.add(rec(t0, 70, 0, 0, 0, r)); g.add(rec(t0 + 7, 0, 0, 0, 0, r)); g.add(rec(t0 + 30, 80, 0, 0, 0, r));
        T.eq("hr 0 at s+7 and a gap: empty", "", run(g).get(0).split(",", -1)[17]);
        // cadence: counter rising over a 3-s gap does not count; b59 0 does not count; even count -> mean of the middle two
        List<byte[]> cd = new ArrayList<>(); cd.add(rec(t0, 0, 0, 10, 100, r)); cd.add(rec(t0 + 3, 0, 0, 11, 100, r)); cd.add(rec(t0 + 4, 0, 0, 12, 0, r)); cd.add(rec(t0 + 5, 0, 0, 13, 100, r)); cd.add(rec(t0 + 7, 0, 0, 14, 200, r));
        T.eq("cadence: (119.5 + 59.8) / 2 over the two qualifying seconds", String.format(Locale.US, "%.1f", (60.0 / (100 * 0.00502) + 60.0 / (200 * 0.00502)) / 2), run(cd).get(0).split(",", -1)[19]);
        List<byte[]> c255 = new ArrayList<>(); c255.add(rec(t0, 0, 0, 10, 100, r)); c255.add(rec(t0 + 1, 0, 0, 11, 255, r)); c255.add(rec(t0 + 2, 0, 0, 12, 254, r));
        T.eq("cadence: byte 59 = 255 left out (a cap, L1); 254 kept", String.format(Locale.US, "%.1f", 60.0 / (254 * 0.00502)), run(c255).get(0).split(",", -1)[19]);
        List<byte[]> only255 = new ArrayList<>(); only255.add(rec(t0, 0, 0, 10, 100, r)); only255.add(rec(t0 + 1, 0, 0, 11, 255, r));
        T.eq("cadence: only 255 seconds = empty", "", run(only255).get(0).split(",", -1)[19]);
        List<byte[]> nc = new ArrayList<>(); for (int s = 0; s < 30; s++) nc.add(rec(t0 + s, 60, 0, 500, 120, r));
        T.eq("cadence: a counter that never rose = empty", "", run(nc).get(0).split(",", -1)[19]);
        // fixed-seed random days with gaps: every row equals the independent computation
        for (int seed = 1; seed <= 6; seed++) {
            Random q = new Random(1400 + seed); List<byte[]> day = new ArrayList<>(); long t = t0 + q.nextInt(60); int steps = q.nextInt(60000);
            for (int k = 0; k < 6000; k++) {
                int gap = q.nextInt(100) < 92 ? 1 : q.nextInt(100) < 70 ? 2 + q.nextInt(8) : 30 + q.nextInt(900);
                t += gap; if (q.nextInt(5) < 2) steps = (steps + 1 + q.nextInt(2)) & 0xFFFF;
                day.add(rec(t, q.nextInt(10) == 0 ? 0 : 40 + q.nextInt(120), q.nextInt(4) == 0 ? -128 : q.nextInt(60) - 20, steps, q.nextInt(12) == 0 ? 0 : 60 + q.nextInt(196), q));
            }
            List<String> got = run(day); Map<Long, String> want = expected(day);
            int ok = 0, n = 0; long prev = -1; boolean ordered = true;
            for (String row : got) { long mn = Long.parseLong(row.substring(0, row.indexOf(','))) / 60L; if (mn <= prev) ordered = false; prev = mn; n++; if (row.equals(want.get(mn))) ok++; }
            T.eq("seed " + seed + ": one row per minute with records", want.size(), got.size());
            T.eq("seed " + seed + ": every row = the independent computation (first 17 columns = 0.139.0's)", n, ok);
            T.ok("seed " + seed + ": rows in time order", ordered);
        }
    }

    static void source() throws Exception {
        String s = T.text(SRC + "SummaryExport.java");
        T.eq("Minutes.add unchanged (SHA-256 of its text = 0.139.0)", ADD_SHA, sha(RingMeaningTest.method(s, "void add(byte[] f) {")));
        T.eq("Rows.eventRow unchanged (SHA-256 of its text = 0.139.0)", EVENTROW_SHA, sha(RingMeaningTest.method(s, "static String eventRow(String line, long sinceMs) {")));
        String row = RingMeaningTest.method(s, "String row() {");
        T.ok("Minutes.row: the 17 columns of 0.139.0 first, word for word, then the three new", row.contains("            return minute * 60L + \",\" + lf.format(new Date(minute * 60000L)) + \",\" + n + \",\"\n"
                + "                    + (hrN > 0 ? String.format(L, \"%.1f\", hrSum / hrN) : \"\") + \",\" + (hrN > 0 ? hrMin : \"\") + \",\" + (hrN > 0 ? hrMax : \"\") + \",\" + rr + \",\"\n"
                + "                    + (skinN > 0 ? String.format(L, \"%.2f\", skinSum / skinN) : \"\") + \",\" + String.format(L, \"%.1f\", cellSum / n) + \",\" + steps + \",\" + act + \",\" + mode + \",\" + (spo2 > 0 ? spo2 : \"\") + \",\" + (stat > 0 ? stat : \"\") + \",\"\n"
                + "                    + String.format(L, \"%.0f\", 100.0 * lost / n) + \",\" + String.format(L, \"%.0f\", opt / (double) n) + \",\" + String.format(L, \"%.4f\", acc)\n"));
        String ev = RingMeaningTest.method(s, "private static void events(Context app, long since, ExportSink sink, StringBuilder info, Progress pg) throws Exception {");
        T.ok("events(): every written log row is noted right after it is written", ev.contains("p.write(row); p.write(\"\\n\");\n                        rows++;\n                        Rows.noteEvent(row, seen, names);"));
        T.ok("events(): the stored events after the log rows, into the same file", ev.indexOf("dbRows = dbEvents(app, since, p, seen, names);") > ev.indexOf("Rows.noteEvent(row, seen, names);") && ev.indexOf("dbRows = dbEvents(") < ev.indexOf("} finally { p.close(); }"));
        T.ok("events(): export_info event_rows_db", ev.contains(".append(\"event_rows_db,\").append(dbRows)"));
        String de = RingMeaningTest.method(s, "private static int dbEvents(");
        T.ok("dbEvents: one read of the existing table, by phone store time, strap time order", de.contains("\"SELECT ts, id, ms, inner, dec FROM strap_events WHERE ms >= ? ORDER BY ts, id\""));
        T.ok("dbEvents: no table yet = no rows (the query's failure only), a write error still fails the export", de.contains("catch (RuntimeException e) { return 0; }") && de.contains("throws java.io.IOException"));
        T.ok("dbEvents: skips what the log holds, writes Rows.dbEventRow", de.contains("if (Rows.dbSeen(seen, id, ts, in, dec)) continue;") && de.contains("p.write(Rows.dbEventRow(ms, ts, id, nm != null ? nm : StrapEvents.name(id), in, dec));"));
        String code = NoDeleteGuardTest.codeOf(s).toUpperCase(Locale.US);
        for (String no : new String[] { "CREATE TABLE IF NOT EXISTS STRAP_EVENTS", "INTO STRAP_EVENTS", "ALTER TABLE STRAP_EVENTS", "UPDATE STRAP_EVENTS", "DELETE FROM STRAP_EVENTS", "DROP TABLE STRAP_EVENTS" })
            T.ok("SummaryExport: no '" + no + "' (the table is only read)", !s.toUpperCase(Locale.US).contains(no));
        String rm = RingMeaningTest.method(s, "static long[] r18Minutes(SQLiteDatabase db, long since, Appendable out, DayLoad dl, Progress pg) throws java.io.IOException {");
        T.ok("r18Minutes feeds every per-second record to the pass and ends it", rm.contains("if (mp.rec(f) && pg != null && (mp.rows & 0x3FF) == 0) pg.pct(pctOf(ts, lohi));") && rm.contains("mp.end();\n        return new long[] {mp.rows, recs};"));
        T.ok("r18Minutes: the same query and the day-load feed as before", rm.contains("\"SELECT rec FROM r18 WHERE ts >= ? ORDER BY ts\"") && rm.contains("if (dl != null) dl.add(ts, R18Codec.hr(f), R18Codec.steps(f), R18Codec.u8(f, 63), R18Codec.f32(f, 41));"));
        String w1 = ExportCatalog.what("r18_minutes.csv"), w2 = ExportCatalog.what("strap_events.csv");
        T.ok("index: cadence_b59 says 255 is left out", w1.contains("255 = cap, left out"));
        T.ok("index: r18_minutes names the three new columns", w1.startsWith("Per minute from the strap's per-second records: heart rate, beat intervals, skin, steps, state, SpO2 byte, pulse lock, quality, motion") && w1.contains("hr_lead7_mean") && w1.contains("lock_held_s") && w1.contains("cadence_b59"));
        T.ok("index: strap_events says every id and src db", w2.contains("every event id") && w2.contains("src db") && w2.contains("3, 29, 63 and 124"));
        T.eq("index: strap_events time column unchanged", "[0, 0, 2]", java.util.Arrays.toString(ExportCatalog.timeCols("strap_events.csv")));
    }
}
