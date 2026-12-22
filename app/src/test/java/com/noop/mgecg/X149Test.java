package com.noop.mgecg;

// FILE VERSION 0.149.0 (21 Dec 2026): (X) NEW. Item X (agent STABLE21's ranked fixes 1-2, log only): X1 the automatic update self-test waits while a night rebuild is under way or due (SelfTestLogic.rebuildBusy / waitRebuild / deferLine, SelfTest's wait); X2a GATT_DISCONNECTED with its status, a key line; X2b every process exit logged once (ProcExit pending149 / takePending149); X2c the key lines by a per-day budget without the EVENT lines mg_strap_events.csv holds. Pure logic on synthetic values plus source guards for the Android wiring.

public final class X149Test {
    private X149Test() {}

    static final String SRC = "app/src/main/java/com/noop/mgecg/";

    static String ln(String day, String time, String text) { return day + " " + time + ".000\t1797800000000\t" + text; }

    public static void main(String[] a) throws Exception {
        T.suite("X149Test");
        // ---- X1: rebuild guard
        T.ok("X1 rebuildBusy: stored rule behind (due), or the last line 'NIGHT_REBUILD start' (under way)", SelfTestLogic.rebuildBusy(16, 17, "NIGHT_REBUILD done rule=15->16 nights=56 ms=77900")
                && SelfTestLogic.rebuildBusy(17, 17, "NIGHT_REBUILD start rule=16->17") && SelfTestLogic.rebuildBusy(0, 17, ""));
        T.ok("X1 rebuildBusy: not busy once done, after an error, or with no line at the current rule", !SelfTestLogic.rebuildBusy(17, 17, "NIGHT_REBUILD done rule=16->17 nights=79 ms=110000")
                && !SelfTestLogic.rebuildBusy(17, 17, "NIGHT_REBUILD error SQLiteException rule=16->17 nights=3 ms=900") && !SelfTestLogic.rebuildBusy(17, 17, "") && !SelfTestLogic.rebuildBusy(17, 17, null));
        final int[] polls = { 0 }; final long[] slept = { 0 };
        SelfTestLogic.Nap nap = new SelfTestLogic.Nap() { @Override public boolean nap(long ms) { slept[0] += ms; return true; } };
        long w5 = SelfTestLogic.waitRebuild(new SelfTestLogic.Busy() { @Override public boolean busy() { return polls[0]++ < 5; } }, nap, 15_000L, 900_000L);
        T.ok("X1 waitRebuild: busy for 5 polls -> waits 5 x 15 s = 75 s, then goes on", w5 == 75_000L && slept[0] == 75_000L);
        slept[0] = 0;
        long wMax = SelfTestLogic.waitRebuild(new SelfTestLogic.Busy() { @Override public boolean busy() { return true; } }, nap, 15_000L, 900_000L);
        T.ok("X1 waitRebuild: never done -> stops at the longest wait (900 s), never longer", wMax == 900_000L && slept[0] == 900_000L);
        long w0 = SelfTestLogic.waitRebuild(new SelfTestLogic.Busy() { @Override public boolean busy() { return false; } }, nap, 15_000L, 900_000L);
        long wi = SelfTestLogic.waitRebuild(new SelfTestLogic.Busy() { @Override public boolean busy() { return true; } }, new SelfTestLogic.Nap() { @Override public boolean nap(long ms) { return false; } }, 15_000L, 900_000L);
        T.ok("X1 waitRebuild: not busy -> 0 (no wait); interrupted -> -1", w0 == 0L && wi == -1L);
        String dl = SelfTestLogic.deferLine("wait", 16, 17, "NIGHT_REBUILD start rule=16->17", 60);
        T.ok("X1 deferLine: SELFTEST_AUTO_DEFER, the phase, the seconds, both rules, the rebuild line and why; one line of at most 300 characters; a SELFTEST key line",
                dl.equals("SELFTEST_AUTO_DEFER wait waited_s=60 night_rule=16/17 rebuild_last=NIGHT_REBUILD start rule=16->17 why=\"no update self-test during a night rebuild\"")
                && SelfTestLogic.deferLine("gave_up", 16, 17, new String(new char[400]).replace('\0', 'x'), 960).length() == 300 && !SelfTestLogic.deferLine("resume", 17, 17, "a\nb", 1).contains("\n")
                && SummaryExport.isLinkLine(dl));
        T.ok("X1 constants: poll 15 s, at most 15 min, then 30 s (the rebuild's own test starts 5 s after its done line); the 60-s start delay unchanged",
                SelfTest.AUTO_REBUILD_POLL_MS == 15_000L && SelfTest.AUTO_REBUILD_MAX_MS == 900_000L && SelfTest.AUTO_AFTER_REBUILD_MS == 30_000L && SelfTest.AUTO_DELAY_MS == 60_000L && SelfTest.REBUILD_DELAY_MS == 5_000L);
        String st = T.text(SRC + "SelfTest.java");
        int sl = st.indexOf("try { Thread.sleep(AUTO_DELAY_MS); }"), g = st.indexOf("if (SelfTestLogic.rebuildBusy(dm.getInt(\"night_rule\", 0), DayLog.NIGHT_RULE, dm.getString(\"rebuild_last\", \"\"))) {"),
            why = st.indexOf("String why = SelfTestLogic.autoLine("), run = st.indexOf("List<SelfTestLogic.Row> rows = runAndRecord(c);", why);
        T.ok("X1 wired: after the 60-s sleep, before the SELFTEST_AUTO line and the run, the auto test waits for the rebuild (waitRebuild, deferLine wait / resume / gave_up); interrupted -> return (not marked done)",
                sl > 0 && g > sl && why > g && run > why && st.contains("SelfTestLogic.waitRebuild(new SelfTestLogic.Busy()") && st.contains("SelfTestLogic.deferLine(\"wait\"") && st.contains("SelfTestLogic.deferLine(still ? \"gave_up\" : \"resume\"")
                && st.contains("if (w < 0) return;      // interrupted") && st.indexOf("p.edit().putInt(\"auto_code\", code).apply();") > run);
        T.ok("X1: SelfTest stays read-only (no strap, BLE, SQL write)", !H10FreezeTest.codeOf(st).contains("Gatt") && !st.contains("writeCharacteristic") && !st.contains("execSQL") && !H10FreezeTest.codeOf(st).contains("insert("));

        // ---- X2a: the disconnect status
        T.eq("X2a status 8", "GATT_DISCONNECTED status=8 (supervision timeout: the link went quiet)", MainActivity.disconnectLine149(8));
        T.ok("X2a statuses 0 / 19 / 22 / 133 named, an unknown one as its number only", MainActivity.disconnectLine149(0).equals("GATT_DISCONNECTED status=0 (a requested disconnect)") && MainActivity.disconnectLine149(19).endsWith("(ended by the strap)")
                && MainActivity.disconnectLine149(22).endsWith("(ended by this phone)") && MainActivity.disconnectLine149(133).startsWith("GATT_DISCONNECTED status=133 (GATT_ERROR") && MainActivity.disconnectLine149(257).equals("GATT_DISCONNECTED status=257"));
        T.ok("X2a: GATT_DISCONNECTED is a key-line token; the line is a key line, GATT_STATE_CHANGE alone is not (as before)", java.util.Arrays.asList(SummaryExport.LOG_TOKENS).contains("GATT_DISCONNECTED")
                && SummaryExport.isLinkLine(ln("2026-12-22", "10:00:00", MainActivity.disconnectLine149(8))) && !SummaryExport.isLinkLine(ln("2026-12-22", "10:00:00", "GATT_STATE_CHANGE state=0 status=8")));
        String ma = T.text(SRC + "MainActivity.java");
        T.ok("X2a wired: the DISCONNECTED branch logs disconnectLine149(status) (the old bare line kept as its was-line)", ma.contains("                logRaw(disconnectLine149(status));      // 0.149.0 X") && ma.contains("                // was: logRaw(\"GATT_DISCONNECTED\");      // 0.149.0 X (was)")
                && ma.indexOf("logRaw(disconnectLine149(status));") > ma.indexOf("BluetoothProfile.STATE_DISCONNECTED") && ma.indexOf("logRaw(disconnectLine149(status));") < ma.indexOf("PULL_LINK_LOST the running pull ended with the link"));

        // ---- X2b: every exit logged once
        java.util.List<String> f1 = java.util.Arrays.asList("Mon 21 Dec 10:00:02  SIGNALED", "Mon 21 Dec 09:00:01  USER_REQUESTED");
        String h1 = ProcExit.addPending149("", f1, ProcExit.PENDING_MAX149);
        T.eq("X2b addPending149: the fresh lines, newest first", "Mon 21 Dec 10:00:02  SIGNALED\nMon 21 Dec 09:00:01  USER_REQUESTED", h1);
        String h2 = ProcExit.addPending149(h1, java.util.Arrays.asList("Mon 21 Dec 11:00:00  LOW_MEMORY", "Mon 21 Dec 10:00:02  SIGNALED"), ProcExit.PENDING_MAX149);
        T.eq("X2b: a second check adds only what is new; a line already held is not held twice", "Mon 21 Dec 11:00:00  LOW_MEMORY\nMon 21 Dec 10:00:02  SIGNALED\nMon 21 Dec 09:00:01  USER_REQUESTED", h2);
        T.eq("X2b pendingOldestFirst149: logged oldest first", "[Mon 21 Dec 09:00:01  USER_REQUESTED, Mon 21 Dec 10:00:02  SIGNALED, Mon 21 Dec 11:00:00  LOW_MEMORY]", ProcExit.pendingOldestFirst149(h2).toString());
        java.util.List<String> many = new java.util.ArrayList<>(); for (int i = 40; i > 0; i--) many.add("exit " + i);
        String hm = ProcExit.addPending149("", many, ProcExit.PENDING_MAX149);
        T.ok("X2b: at most 24 held (the newest), never a newline inside a line; empty / null held -> nothing", hm.split("\n").length == 24 && hm.startsWith("exit 40\n") && hm.endsWith("exit 17")
                && ProcExit.addPending149("", java.util.Arrays.asList("a\nb"), 24).equals("a b") && ProcExit.pendingOldestFirst149("").isEmpty() && ProcExit.pendingOldestFirst149(null).isEmpty());
        String pe = T.text(SRC + "ProcExit.java");
        T.ok("X2b wired: check() keeps each fresh exit as pending, logs the pending ones at once when a log file is open (MainActivity.logReady149); takePending149 forgets what it returns; same lock",
                pe.contains("p.edit().putString(PENDING149, addPending149(p.getString(PENDING149, \"\"), fresh, PENDING_MAX149)).apply();") && pe.contains("if (MainActivity.logReady149()) for (String x : takePending149(c)) MainActivity.appLog(\"PROCESS_EXIT \" + x);")
                && pe.contains("static synchronized List<String> takePending149(Context c)") && pe.contains("static synchronized List<String> check(Context c)") && pe.contains("if (!o.isEmpty()) p.edit().remove(PENDING149).apply();"));
        T.ok("X2b wired: the screen start logs every exit not logged yet (pending), once; DayLogService / LoggerAlarmReceiver untouched (their check() call now keeps the lines)",
                ma.contains("ProcExit.check(MainActivity.this); for (String x : ProcExit.takePending149(MainActivity.this)) logRaw(\"PROCESS_EXIT \" + x);      // 0.149.0 X") && !ma.replaceAll("(?m)^\\s*// was: .*$", "").contains("for (String x : ProcExit.check(MainActivity.this))")
                && !T.text(SRC + "DayLogService.java").contains("0.149.0") && !T.text(SRC + "LoggerAlarmReceiver.java").contains("0.149.0") && T.text(SRC + "DayLogService.java").contains("ProcExit.check(app);") && T.text(SRC + "LoggerAlarmReceiver.java").contains("ProcExit.check(app);"));
        T.ok("X2b: logReady149 needs an open log file (a screen or the headless link)", ma.contains("static boolean logReady149() { try { MainActivity m = instance != null ? instance : headless; return m != null && m.rawLogFile != null; }"));

        // ---- X2c: per-day budget, EVENT lines out
        java.util.List<String> keep = new java.util.ArrayList<>(); java.util.TreeMap<String, int[]> days = new java.util.TreeMap<>();
        java.util.List<String> mine = new java.util.ArrayList<>();      // one log file spanning 3 days, oldest first: 7, 2 and 5 lines; budget 3 a day
        for (int i = 0; i < 7; i++) mine.add(ln("2026-12-20", "10:00:0" + i, "DAYLOG_RECONNECT n=" + i));
        for (int i = 0; i < 2; i++) mine.add(ln("2026-12-21", "10:00:0" + i, "DAYLOG_RECONNECT m=" + i));
        for (int i = 0; i < 5; i++) mine.add(ln("2026-12-22", "10:00:0" + i, "DAYLOG_RECONNECT k=" + i));
        boolean more = SummaryExport.take149(mine, keep, days, 3, 100);
        T.ok("X2c take149: each day's newest 3 (day 1: 3 of 7, day 2: 2 of 2, day 3: 3 of 5), newest first; more files wanted", more && keep.size() == 8 && keep.get(0).endsWith("k=4") && keep.get(2).endsWith("k=2") && keep.get(3).endsWith("m=1") && keep.get(5).endsWith("n=6") && keep.get(7).endsWith("n=4")
                && days.get("2026-12-20")[0] == 3 && days.get("2026-12-20")[1] == 4 && days.get("2026-12-21")[1] == 0 && days.get("2026-12-22")[1] == 2);
        java.util.List<String> k2 = new java.util.ArrayList<>(); java.util.TreeMap<String, int[]> d2 = new java.util.TreeMap<>();
        T.ok("X2c take149: the total cap stops it (false: read no older file)", !SummaryExport.take149(mine, k2, d2, 3, 4) && k2.size() == 4);
        // a synthetic week of 800 key lines a day, 32 % of them EVENT lines: the old newest-3,000 reached back 4 calendar days; the budget keeps all 7
        java.util.List<String> week = new java.util.ArrayList<>(); int evIn = 0;
        for (int d = 15; d <= 21; d++) for (int i = 0; i < 800; i++) { boolean ev = i % 25 < 8; String day = "2026-12-" + d; String t = String.format(java.util.Locale.UK, "%02d:%02d:%02d", i / 60 % 24, i % 60, i % 60);
            String text = ev ? "EVENT id=123 name=TEST seq=" + i + " src=0 ts=1797800000 sub=0 phoneMinusStrapS=0 payload=01 02" : "DAYLOG_RECONNECT i=" + i; if (ev) evIn++; week.add(ln(day, t, text)); }
        java.util.List<String> kw = new java.util.ArrayList<>(), kept = new java.util.ArrayList<>(); java.util.TreeMap<String, int[]> dw = new java.util.TreeMap<>(); int out = 0;
        for (String l : week) { if (SummaryExport.inStrapEvents149(l, 0L)) { out++; continue; } kept.add(l); }
        SummaryExport.take149(kept, kw, dw, SummaryExport.KEY_DAY_BUDGET149, SummaryExport.KEY_MAX149);
        int oldDays; { java.util.Set<String> s = new java.util.HashSet<>(); for (int i = week.size() - 1; i >= week.size() - 3000; i--) s.add(SummaryExport.keyDay149(week.get(i))); oldDays = s.size(); }
        T.ok("X2c on a synthetic week (800 key lines a day, 32 % EVENT): the old newest-3,000 covered " + oldDays + " days; now all 7 days, " + kw.size() + " lines, " + out + " EVENT lines left out",
                oldDays == 4 && dw.size() == 7 && out == evIn && kw.size() == 7 * 544 && SummaryExport.KEY_DAY_BUDGET149 == 1200 && SummaryExport.KEY_MAX149 == 15000);
        T.ok("X2c inStrapEvents149: an EVENT line Rows.eventRow turns into a row (so it is in mg_strap_events.csv); not a non-event line, not one before since",
                SummaryExport.inStrapEvents149(ln("2026-12-22", "10:00:00", "EVENT id=117 name=X seq=1 src=0 ts=1 sub=0 phoneMinusStrapS=0 payload=00"), 0L) && !SummaryExport.inStrapEvents149(ln("2026-12-22", "10:00:00", "DAYLOG_RECONNECT"), 0L)
                && !SummaryExport.inStrapEvents149(ln("2026-12-22", "10:00:00", "EVENT id=117 name=X payload=00"), 1797800000001L) && !SummaryExport.inStrapEvents149(null, 0L));
        T.ok("X2c keyDay149: the stamp's date, '' without one", SummaryExport.keyDay149(ln("2026-12-22", "10:00:00", "x")).equals("2026-12-22") && SummaryExport.keyDay149("GATT x").isEmpty() && SummaryExport.keyDay149(null).isEmpty());
        String hd = SummaryExport.keyHeader149(8, days, 3, 5);
        T.eq("X2c header: count as before, the budget, the days cut (kept of all), the EVENT lines left out", "# link-related lines of the app log, oldest first (8 lines; each day's newest 3 kept; days cut: 2026-12-20 3 of 7, 2026-12-22 3 of 5; 5 EVENT lines left out: they are in mg_strap_events.csv)", hd);
        String se = T.text(SRC + "SummaryExport.java");
        T.ok("X2c wired: logKeyLines leaves the EVENT lines out (same since as the events part), takes each file by take149, writes keyHeader149; the 3,000 cap only in was-lines",
                se.contains("if (isLinkLine(line)) { if (inStrapEvents149(line, since * 1000L)) { ev149[0]++; continue; }") && se.contains("if (!take149(mine, keep, days149, KEY_DAY_BUDGET149, KEY_MAX149)) break;")
                && se.contains("StringBuilder out = new StringBuilder(keyHeader149(keep.size(), days149, KEY_DAY_BUDGET149, ev149[0]) + \"\\n\");") && !se.replaceAll("(?m)^\\s*// was: .*$", "").contains("keep.size() < 3000")
                && se.indexOf("sink.put(\"mg_app_log_key_lines.txt\", logKeyLines(app, rs));") < se.indexOf("try { events(app, rs, sink, info, PP); }"));

        // ---- scope: log only
        for (String fn : new String[] { "SelfTest.java", "SelfTestLogic.java", "ProcExit.java", "SummaryExport.java", "MainActivity.java" }) {
            String code = tagged149(T.text(SRC + fn));
            T.ok(fn + ": its 0.149.0 lines hold no strap command, SQL write, permission or network call", !code.isEmpty() && !code.contains("writeCharacteristic") && !code.contains("execSQL") && !code.contains("insert(") && !code.contains("android.permission") && !code.contains("HttpURLConnection") && !code.contains("Socket") && !code.contains("SendGate.") && !code.contains("Protocol."));
        }
        System.exit(T.done());
    }

    /** The 0.149.0 lines of a file (tagged lines and begin / end blocks), was-lines left out. */
    static String tagged149(String t) {
        StringBuilder b = new StringBuilder(); boolean in = false;
        for (String l : t.split("\n")) {
            if (l.matches("\\s*// 0\\.149\\.0 [A-Z0-9]+ begin\\s*")) { in = true; continue; }
            if (l.matches("\\s*// 0\\.149\\.0 [A-Z0-9]+ end\\s*")) { in = false; continue; }
            if (in || (l.contains("// 0.149.0 ") && !l.contains("(was)"))) b.append(l).append('\n');
        }
        return b.toString();
    }
}
