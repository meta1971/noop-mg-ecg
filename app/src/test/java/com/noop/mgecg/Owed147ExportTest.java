package com.noop.mgecg;

// FILE VERSION 0.147.0 (19 Dec 2026): (FINAL, 20 Dec) renewed on purpose: every Send-set member now has a catalogue line (mg_rhythm_screen.csv, FINAL CAT); onReply's source check names replyLetter (REVIEW-FREEZE-2 F4).
// FILE VERSION 0.147.0 (19 Dec 2026): (TESTS-2) NEW. Tests owed after the 0.147.0 fix round for E1 (export everything) and the export columns (fixD_REPORT 'tests still owed' FIX-A E1,
//   audit_tests section 5 item 9, section 6 E1): the member list of the 24-h Send set (the names SummaryExport writes, its part list for the Send options, the catalogue line of each, the
//   options A / B / C use), the Raw history set (every family folder and where copy A / B put it), the 180-s 'no answer' rule over a simulated clock (ExportAll.runA reads
//   SystemClock.elapsedRealtime directly: there is no clock seam, so the poll loop's decision functions stillWaiting / afterWait are driven here at 2-s steps), a late answer (source:
//   another request's reply and a final state are not overwritten), no URI grant in LeadLinkReceiver / ExportAll / LeadLink / ExportService's E1 path (source), and the b106 / b107 columns
//   at their byte edges. No health data.

// FILE VERSION 0.148.0 (21 Dec 2026): (E) renewed on purpose: the 24-h Send set gains mg_feel.csv (the morning feel ratings, 0.148.0 E), which has its catalogue line.      // (after the earlier headers: an older suite checks the file starts with its own)
// FILE VERSION 0.151.0 (23 Dec 2026): (CHEST) renewed on purpose: the export can hold mg_night_chest.csv, which has its catalogue line.
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

public final class Owed147ExportTest {
    private Owed147ExportTest() {}

    static final String SRC = "app/src/main/java/com/noop/mgecg/";

    public static void main(String[] a) throws Exception {
        T.suite("Owed147ExportTest");
        sendSet();
        rawSet();
        noAnswer();
        noGrant();
        columns();
        System.exit(T.done());
    }

    /** The member names in SummaryExport's code (sink.put / sink.part / files.put with a literal name). */
    static TreeSet<String> members() throws Exception {
        String code = live(T.text(SRC + "SummaryExport.java")); TreeSet<String> s = new TreeSet<>();
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(?:sink\\.put|sink\\.part|files\\.put)\\(\\s*(?:[^\"()]*\\?\\s*)?\"(mg_[a-z0-9_]+\\.(?:csv|txt|json))\"").matcher(code);
        while (m.find()) s.add(m.group(1));
        return s;
    }

    static void sendSet() throws Exception {
        TreeSet<String> mem = members();
        T.eq("24-h Send set: the member names SummaryExport writes (pinned; mg_v26 splits into mg_v26_p<N>.csv past 20,000 rows)",
                // was: "[mg_app_log_key_lines.txt, mg_day_load.csv, mg_ecg_readings.csv, mg_ecg_status.csv, mg_export_info.csv, mg_idx_runs.csv, mg_nights.csv, mg_pulse_wave.csv, mg_r16_fixture.json, mg_r16_fixture_hex.txt, mg_r18_minutes.csv, mg_rhythm_screen.csv, mg_strap_events.csv, mg_v26.csv]",      // 0.148.0 E (was)
                // was: "[mg_app_log_key_lines.txt, mg_day_load.csv, mg_ecg_readings.csv, mg_ecg_status.csv, mg_export_info.csv, mg_feel.csv, mg_idx_runs.csv, mg_nights.csv, mg_pulse_wave.csv, mg_r16_fixture.json, mg_r16_fixture_hex.txt, mg_r18_minutes.csv, mg_rhythm_screen.csv, mg_strap_events.csv, mg_v26.csv]",      // 0.148.0 E      // 0.151.0 CHEST (was)
                "[mg_app_log_key_lines.txt, mg_day_load.csv, mg_ecg_readings.csv, mg_ecg_status.csv, mg_export_info.csv, mg_feel.csv, mg_idx_runs.csv, mg_night_chest.csv, mg_nights.csv, mg_pulse_wave.csv, mg_r16_fixture.json, mg_r16_fixture_hex.txt, mg_r18_minutes.csv, mg_rhythm_screen.csv, mg_strap_events.csv, mg_v26.csv]",      // 0.151.0 CHEST: renewed on purpose: the chest belt's nights (only when he has opened one on the Rest page), with a catalogue line
                mem.toString());
        T.ok("the parts of a v26 over 20,000 rows are named mg_v26_p<N>.csv (and the catalogue describes them as v26)", T.text(SRC + "SummaryExport.java").contains("nparts == 1 ? \"mg_v26.csv\" : \"mg_v26_p\" + part + \".csv\"") && ExportCatalog.what("v26_p3.csv").equals(ExportCatalog.what("v26.csv")) && SummaryExport.V26_PART_ROWS == 20000);
        StringBuilder undescribed = new StringBuilder();
        for (String n : mem) if (ExportCatalog.what(ExportCatalog.shortName(n)).isEmpty()) undescribed.append(undescribed.length() > 0 ? "," : "").append(n);
        // FINAL CAT (main session) renewed on purpose (diff read): mg_rhythm_screen.csv now has its catalogue line (was pinned as the one without: "mg_rhythm_screen.csv")
        T.eq("every member has its catalogue line (the rhythm-screen file too)", "", undescribed.toString());
        SummaryExport.Options o = new SummaryExport.Options(); o.days = 1; o.raw = false; o.analysis = false;
        T.eq("the Send options' parts, in the order they run", "[ECG readings, nights, record counter, minutes, rhythm windows, pulse wave, history files, app log lines, strap events, saving]", Arrays.toString(SummaryExport.parts(o)));
        SummaryExport.Options an = new SummaryExport.Options(); an.analysis = true;
        T.eq("the 'For analysis' preset is not the Send set", "[ECG readings, nights, minutes and day load, saving]", Arrays.toString(SummaryExport.parts(an)));
        T.ok("a 1-day Send set reads its raw-heavy parts for that day only (rawSince = since)", SummaryExport.rawSince(1000L, 1000L + 86400L, false) == 1000L && SummaryExport.rawSince(1000L, 1000L + 30 * 86400L, false) == 1000L + 23 * 86400L);
        String ea = T.text(SRC + "ExportAll.java");
        T.ok("copy A's Send set: days of the window, raw off, analysis off, through ExportJob (the usual 24-h Send path)", ea.contains("SummaryExport.Options o = new SummaryExport.Options(); o.days = (int) w[2]; o.raw = false; o.analysis = false;") && ea.contains("send = ExportJob.runNow(c, o, null);"));
        T.ok("copies B / C: the same options, days clamped 1-7", ea.contains("o.days = Math.max(1, Math.min(MAX_DAYS, days)); o.raw = false; o.analysis = false;") && ea.contains("r = ExportJob.runNow(c, o, null);"));
        T.ok("the Send set travels unchanged as one entry send/<id>.zip (A/send/ in copy A)", ea.contains("String path = prefix + \"send/\" + nm;") && ea.contains("sendSet(c, z, \"A/\", send, ix);") && ea.contains("sendSet(c, z, \"\", r, ix);"));
        long[] w = ExportAll.window(0, 1797000000000L, 0L);
        T.eq("the 24-h choice asks for a 1-day Send set", 1L, w[2]);
    }

    static void rawSet() {
        String[][] fam = {
            { "historical_bin_1797000000.bin", "raw" }, { "labrador_log_1797000000.txt", "logs" }, { "labrador_analysis_1797000000.txt", "logs" }, { "labrador_snapshot_1797000000.txt", "logs" },
            { "labrador_bin_1797000000.bin", "logs" }, { "lead_link_log.txt", "logs" }, { "unknown_frames_20261219.hex", "frames" }, { "realtime_ecg_bin_1797000000.bin", "live" },
            { "live_imu_1797000000.bin", "live" }, { "reading_notes.csv", "notes" }, { "reading_tags.csv", "notes" }, { "bp_captures.csv", "notes" }, { "lead_packet_B_1797000000.bin", "lead" },
            { "h10_ecg_1797000000.csv", "h10" }, { "h10_acc_1797000000.csv", "h10" }, { "h10_rr_1797000000.csv", "h10" }, { "h10_events_1797000000.csv", "h10" }, { "h10_log_1797000000.txt", "h10" },
            { "h10_validation.csv", "h10" }, { "ecg_report_1797000000.html", "readings" }, { "ecg_strip_1797000000.png", "readings" }, { "ecg_psd_1797000000.csv", "readings" }, { "console_new_1797000000.txt", "readings" } };
        TreeSet<String> folders = new TreeSet<>(); StringBuilder bad = new StringBuilder();
        for (String[] f : fam) { String g = ExportAll.familyOf(f[0]); folders.add(String.valueOf(g)); if (!f[1].equals(g)) bad.append(f[0]).append("->").append(g).append(' '); }
        T.eq("Raw history set: every family as listed", "", bad.toString());
        T.eq("Raw history set: the family folders", "[frames, h10, lead, live, logs, notes, raw, readings]", folders.toString());
        String[] out = { "historical_bin_1797000000.txt", "historical_bin.bin", "labrador_log_1.csv", "h10_rr_1.txt", "ecg_report_1.png", "MG_full_pull_1.zip", "r18.rec", "mg_v26.csv", "lead_packet_B.txt", "unknown_frames_x.txt", "" };
        StringBuilder in = new StringBuilder(); for (String n : out) if (ExportAll.familyOf(n) != null) in.append(n).append(' ');
        T.eq("names outside the families are not exported (wrong suffix, no '_' form, other files)", "", in.toString());
        Map<String, String> pa = new LinkedHashMap<>(), pb = new LinkedHashMap<>();
        for (String g : folders) { ExportAll.Item it = new ExportAll.Item(g, "x", 1, 1, null, null); pa.put(g, ExportAll.pathOf("A", it)); pb.put(g, ExportAll.pathOf("B", it)); }
        T.eq("copy A's paths (under A/ except H10 / readings)", "{frames=frames/x, h10=H10/x, lead=lead/x, live=live/x, logs=logs/x, notes=notes/x, raw=raw/x, readings=H10/readings/x}", pa.toString());
        T.eq("copy B's paths keep their folders", "{frames=frames/x, h10=h10/x, lead=lead/x, live=live/x, logs=logs/x, notes=notes/x, raw=raw/x, readings=readings/x}", pb.toString());
        long t0 = 1797000000L, t1 = t0 + 86400L;
        T.ok("a raw bin touches the window by write time: written at t0 -> in, 1 ms before -> out", ExportAll.touches(t0 * 1000L, t0 - 3600, t0, t1) && !ExportAll.touches(t0 * 1000L - 1, t0 - 3600, t0, t1));
        T.ok("... its name stamp at t1 -> in, t1 + 1 -> out", ExportAll.touches(t1 * 1000L, t1, t0, t1) && !ExportAll.touches(t1 * 1000L, t1 + 1, t0, t1));
        T.ok("a reading by its name: t0 and t1 in, t0 - 1 / t1 + 1 out", ExportAll.readingInWindow(t0, t0, t1) && ExportAll.readingInWindow(t1, t0, t1) && !ExportAll.readingInWindow(t0 - 1, t0, t1) && !ExportAll.readingInWindow(t1 + 1, t0, t1));
        T.ok("take(): a lead packet is never taken by the family rule (the lead folder is planned apart)", ExportAll.take("lead_packet_B_1797000100.bin", 10, t0 * 1000L + 100, null, null, t0, t1) == null);
        T.ok("take(): notes are taken whole whatever their time", ExportAll.take("reading_notes.csv", 10, 5L, null, null, t0, t1) != null);
    }

    /** The A poll loop of runA on a simulated clock: copies' replies {letter -> {state change times (ms after the requests) and states}}; returns when the loop ends and each final line. */
    static String loop(Map<String, Object[][]> plan) {
        Map<String, String> state = new LinkedHashMap<>(); Map<String, Long> ack = new LinkedHashMap<>();
        for (String l : plan.keySet()) { state.put(l, ExportAll.SENT); ack.put(l, 0L); }
        long el = 0L;
        while (true) {
            for (Map.Entry<String, Object[][]> e : plan.entrySet()) for (Object[] ch : e.getValue()) if ((Long) ch[0] <= el) {
                String st = (String) ch[1]; String cur = state.get(e.getKey());
                if (ExportAll.finalState(cur) && !ExportAll.READY.equals(st)) continue;      // as onReply: a final state is kept (a 'ready' still lands)
                if (!st.equals(cur)) { state.put(e.getKey(), st); if (ExportAll.ACCEPTED.equals(st)) ack.put(e.getKey(), (Long) ch[0]); }
            }
            boolean wait = false; for (String s : state.values()) if (ExportAll.stillWaiting(s, el)) wait = true;
            if (!wait) break;
            el += ExportAll.POLL_MS;
        }
        StringBuilder b = new StringBuilder("end=" + el / 1000 + "s");
        for (Map.Entry<String, String> e : state.entrySet()) b.append(' ').append(e.getKey()).append('=').append(ExportAll.afterWait(e.getValue(), ack.get(e.getKey()), 0L));
        return b.toString();
    }
    static Object[][] ev(Object... x) { Object[][] o = new Object[x.length / 2][]; for (int i = 0; i < o.length; i++) o[i] = new Object[] { ((Number) x[2 * i]).longValue(), x[2 * i + 1] }; return o; }

    static void noAnswer() throws Exception {
        Map<String, Object[][]> p = new LinkedHashMap<>(); p.put("B", ev()); p.put("C", ev(4000, ExportAll.ACCEPTED, 60000, ExportAll.READY));
        T.eq("B silent, C acks at +4 s and is ready at +60 s: the wait ends at 180 s, B 'no answer in 180 s', C ready", "end=180s B=no answer in 180 s C=ready", loop(p));
        p.clear(); p.put("B", ev(2000, ExportAll.ACCEPTED, 300000, ExportAll.READY)); p.put("C", ev(1000, ExportAll.BUSY));
        T.eq("B acks and is ready at +300 s (past 180 s, inside 15 min): waited for; C busy", "end=300s B=ready C=busy", loop(p));
        p.clear(); p.put("B", ev(2000, ExportAll.ACCEPTED)); p.put("C", ev(2000, ExportAll.NOT_INSTALLED));
        T.eq("B acks and never finishes: 15 min, then 'no answer (accepted at +2 s, ...)'", "end=900s B=no answer (accepted at +2 s, not ready in 15 min) C=not installed", loop(p));
        p.clear(); p.put("B", ev(178000, ExportAll.ACCEPTED, 200000, ExportAll.READY)); p.put("C", ev(181000, ExportAll.ACCEPTED, 190000, ExportAll.READY));
        T.eq("an ack at +178 s keeps the wait; an ack at +181 s comes after the 180-s cut when nothing else waits", "end=200s B=ready C=ready", loop(p));
        p.clear(); p.put("C", ev(181000, ExportAll.ACCEPTED));
        T.eq("a late ack (+181 s) with nothing else to wait for: the loop has already ended: 'no answer in 180 s'", "end=180s C=no answer in 180 s", loop(p));
        p.clear(); p.put("B", ev(1000, ExportAll.REFUSED, 5000, ExportAll.ACCEPTED)); p.put("C", ev(1000, ExportAll.ACCEPTED, 10000, ExportAll.READY));
        T.eq("a final state is not undone by a later 'accepted' while the loop waits for another copy", "end=10s B=refused C=ready", loop(p));
        p.clear(); p.put("B", ev(1000, ExportAll.REFUSED, 7000, ExportAll.READY)); p.put("C", ev(1000, ExportAll.ACCEPTED, 10000, ExportAll.READY));
        T.eq("... a 'ready' still lands (onReply lets only 'ready' replace a final state)", "end=10s B=ready C=ready", loop(p));
        p.clear(); p.put("B", ev(1000, ExportAll.REFUSED, 5000, ExportAll.ACCEPTED, 7000, ExportAll.READY));
        T.eq("with every copy final the loop ends at once: later replies are late", "end=2s B=refused", loop(p));
        p.clear(); p.put("B", ev(1000, ExportAll.FAILED, 5000, ExportAll.ACCEPTED));
        T.eq("failed stays failed", "end=2s B=failed", loop(p));
        T.ok("the limits: 180 s for an ack, 15 min for an acked copy, a 2-s poll", ExportAll.ACK_WAIT_MS == 180000L && ExportAll.DONE_WAIT_MS == 900000L && ExportAll.POLL_MS == 2000L);
        T.ok("stillWaiting at the 15-min edge: 899,999 ms yes, 900,000 no", ExportAll.stillWaiting(ExportAll.ACCEPTED, 899999L) && !ExportAll.stillWaiting(ExportAll.ACCEPTED, 900000L) && ExportAll.stillWaiting(ExportAll.SENT, 0L));
        T.eq("afterWait: an ack time before the request reads +0 s", "no answer (accepted at +0 s, not ready in 15 min)", ExportAll.afterWait(ExportAll.ACCEPTED, 500L, 1000L));
        T.eq("afterWait: +4.999 s reads +4 s", "no answer (accepted at +4 s, not ready in 15 min)", ExportAll.afterWait(ExportAll.ACCEPTED, 5999L, 1000L));
        T.ok("finalState: ready / busy / refused / failed / not installed / no answer; not sent / accepted / null", ExportAll.finalState(ExportAll.READY) && ExportAll.finalState(ExportAll.BUSY) && ExportAll.finalState(ExportAll.REFUSED) && ExportAll.finalState(ExportAll.FAILED)
                && ExportAll.finalState(ExportAll.NOT_INSTALLED) && ExportAll.finalState(ExportAll.NO_ANSWER) && !ExportAll.finalState(ExportAll.SENT) && !ExportAll.finalState(ExportAll.ACCEPTED) && !ExportAll.finalState(null));
        String ea = live(T.text(SRC + "ExportAll.java"));
        // FINAL F4 (REVIEW-FREEZE-2) renewed on purpose (diff read): a reply also needs the letter B or C (was "if (req != REQ || l == null) { ...")
        T.ok("source: a reply of another request (or a letter other than B / C) is ignored and logged; a final state is overwritten only by 'ready'", ea.contains("if (req != REQ || !replyLetter(l)) { LeadLink.log(c, \"EXPORT_ALL_LATE req=\" + req + \" letter=\" + l); return; }") && ea.contains("if (finalState(r.state) && !READY.equals(st)) return;"));
        T.ok("source: the request id is cleared when the run ends (a reply after it is late)", ea.contains("} finally { RUNNING.set(false); REQ = 0L; }"));
        T.ok("source: the loop polls stillWaiting on elapsedRealtime and the index line comes from afterWait", ea.contains("for (Reply r : REPLIES.values()) if (stillWaiting(r.state, el)) wait = true;") && ea.contains("String st = afterWait(r.state, r.ackAtMs, reqMs);"));
    }

    static void noGrant() throws Exception {
        for (String f : new String[] { "LeadLinkReceiver.java", "ExportAll.java", "LeadLink.java" }) {
            String s = NoDeleteGuardTest.codeOf(T.text(SRC + f));
            T.ok(f + ": no URI grant (grantUriPermission, FLAG_GRANT_*, revokeUriPermission, takePersistableUriPermission)", !s.contains("grantUriPermission(") && !s.contains("FLAG_GRANT_") && !s.contains("revokeUriPermission(") && !s.contains("takePersistableUriPermission("));
        }
        String es = NoDeleteGuardTest.codeOf(T.text(SRC + "ExportService.java"));
        int a = es.indexOf("private int exportAll147("), b = es.indexOf("static boolean startAll147(", a), c = es.indexOf("static Notification build(");
        String e1 = a > 0 && b > a ? es.substring(a, b) : "";
        T.ok("ExportService's E1 path (exportAll147): no URI grant", !e1.isEmpty() && !e1.contains("FLAG_GRANT_") && !e1.contains("grantUriPermission("));
        int n = 0; for (int i = es.indexOf("FLAG_GRANT_"); i >= 0; i = es.indexOf("FLAG_GRANT_", i + 1)) { n++; if (i < c) n += 100; }
        T.eq("ExportService: the only grants are the two read grants of the user's own Send share sheet in build() (as at 166f58f)", 2, n);
        String old = new String(java.nio.file.Files.readAllBytes(T.repo(SRC + "ExportService.java").toPath()), java.nio.charset.StandardCharsets.UTF_8);
        T.ok("... the two lines as before (Intent.ACTION_SEND with the Send zip, its chooser)", old.contains(".addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);") && old.contains("Intent chooser = Intent.createChooser(send, \"Send \" + id + \".zip\").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_GRANT_READ_URI_PERMISSION);"));
        String lp = NoDeleteGuardTest.codeOf(T.text(SRC + "LeadPull.java"));
        T.ok("LeadPull (the provider B / C serve through): no URI grant", !lp.contains("grantUriPermission(") && !lp.contains("FLAG_GRANT_"));
        String ea = NoDeleteGuardTest.codeOf(T.text(SRC + "ExportAll.java"));
        T.ok("ExportAll's request and reply broadcasts go only under the signature permission (LeadLink.PERM)", count(ea, "c.sendBroadcast(it, LeadLink.PERM);") == 2 && count(ea, "sendBroadcast(") == 2);
    }
    /** The code lines with their strings (comment lines and was-lines dropped, an inline '      // ' comment cut). */
    static String live(String t) { StringBuilder b = new StringBuilder(); for (String l : t.split("\n", -1)) { String x = l.trim(); if (x.startsWith("//") || x.startsWith("*") || x.startsWith("/*")) continue; int k = l.indexOf("      // "); b.append(k >= 0 ? l.substring(0, k) : l).append('\n'); } return b.toString(); }
    static int count(String s, String sub) { int n = 0; for (int i = s.indexOf(sub); i >= 0; i = s.indexOf(sub, i + 1)) n++; return n; }

    static void columns() {
        T.eq("b106107: det 0 -> 0, 0", ",0,0", SummaryExport.b106107(0L));
        T.eq("b106107: det 0xFFFF -> 255, 255 (unsigned)", ",255,255", SummaryExport.b106107(0xFFFFL));
        T.eq("b106107: only the low two bytes (0x1_0102 -> 2, 1)", ",2,1", SummaryExport.b106107(0x10102L));
        T.eq("b106107: det -1 (no record) -> empty", ",,", SummaryExport.b106107(-1L));
        String h = SummaryExport.Rows.V26_HEADER; List<String> cols = new ArrayList<>(Arrays.asList(h.split(",")));
        T.ok("v26 header: r18_det106 kept before the new columns, r18_b106 / r18_b107 the last two, each once", cols.indexOf("r18_det106") >= 0 && cols.indexOf("r18_det106") < cols.indexOf("r18_b106") && cols.get(cols.size() - 2).equals("r18_b106") && cols.get(cols.size() - 1).equals("r18_b107")
                && cols.indexOf("r18_b106") == cols.lastIndexOf("r18_b106"));
        List<String> tok = Arrays.asList(SummaryExport.LOG_TOKENS);
        T.ok("key-line tokens: MAIN_STALL / STRAP_RESTART / EXPORT_ALL once each", tok.indexOf("MAIN_STALL") == tok.lastIndexOf("MAIN_STALL") && tok.indexOf("STRAP_RESTART") == tok.lastIndexOf("STRAP_RESTART") && tok.indexOf("EXPORT_ALL") == tok.lastIndexOf("EXPORT_ALL") && tok.contains("MAIN_STALL"));
    }
}
