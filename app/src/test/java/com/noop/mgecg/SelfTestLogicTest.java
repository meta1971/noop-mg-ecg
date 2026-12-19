package com.noop.mgecg;

// FILE VERSION 0.146.0 (18 Dec 2026): (F2C, F2A) the install-exit skip of SelfTestLogic.exits (6 arguments) and the once-per-rebuild self-test line and rule; the checks above unchanged.
import java.util.List;

/** The self-test rules (SelfTestLogic): each check's pass / warn / fail edges, the overall verdict and the log line. */
public final class SelfTestLogicTest {
    private SelfTestLogicTest() {}

    static final long NOW = 1_790_000_000L, H = 3600L, D = 86400L;
    static SelfTestLogic.Row ok(boolean b) { return null; }

    static long[] secs(long from, long to) { long[] t = new long[(int) (to - from + 1)]; for (int i = 0; i < t.length; i++) t[i] = from + i; return t; }
    static long[] join(long[] a, long[] b) { long[] t = new long[a.length + b.length]; System.arraycopy(a, 0, t, 0, a.length); System.arraycopy(b, 0, t, a.length, b.length); return t; }

    public static void main(String[] args) {
        T.suite("SelfTestLogicTest");
        int OK = SelfTestLogic.OK, INFO = SelfTestLogic.INFO, WARN = SelfTestLogic.WARN, FAIL = SelfTestLogic.FAIL;

        // ---- database
        T.eq("db error is FAIL", FAIL, SelfTestLogic.database("SQLiteException x", 0, 0, NOW).status);
        T.ok("db error text kept", SelfTestLogic.database("SQLiteException x", 0, 0, NOW).detail.contains("SQLiteException x"));
        T.eq("db empty is INFO", INFO, SelfTestLogic.database(null, 0, 0, NOW).status);
        T.eq("db newest in the future is WARN", WARN, SelfTestLogic.database(null, NOW - D, NOW + 3600, NOW).status);
        T.eq("db newest 599 s ahead is still OK (clock slack)", OK, SelfTestLogic.database(null, NOW - D, NOW + 599, NOW).status);
        T.eq("db normal is OK", OK, SelfTestLogic.database(null, NOW - 30 * D, NOW - 600, NOW).status);

        // ---- storage
        T.eq("storage 5 GB OK", OK, SelfTestLogic.storage(5L << 30, 600L << 20).status);
        T.eq("storage exactly 1 GB OK", OK, SelfTestLogic.storage(1L << 30, 0).status);
        T.eq("storage 900 MB WARN", WARN, SelfTestLogic.storage(900L << 20, 0).status);
        T.eq("storage 99 MB FAIL", FAIL, SelfTestLogic.storage(99L << 20, 0).status);
        T.eq("storage unreadable INFO", INFO, SelfTestLogic.storage(-1, 0).status);

        // ---- link
        T.eq("link: logger off INFO", INFO, SelfTestLogic.link(false, 2, "x", "y").status);
        T.eq("link good OK", OK, SelfTestLogic.link(true, 0, "Live", "66 bpm").status);
        T.eq("link warn WARN", WARN, SelfTestLogic.link(true, 1, "Connected", "").status);
        T.eq("link bad is WARN, not FAIL (a strap out of reach is not an app fault)", WARN, SelfTestLogic.link(true, 2, "Not connected", "").status);

        // ---- logger survival
        long[] day = secs(NOW - D + 100, NOW - 60);
        T.eq("logger: 1 s a second to 60 s ago: OK", OK, SelfTestLogic.logger(true, day, day.length, NOW).status);
        T.eq("logger off INFO", INFO, SelfTestLogic.logger(false, day, day.length, NOW).status);
        T.eq("logger no data WARN", WARN, SelfTestLogic.logger(true, new long[0], 0, NOW).status);
        long[] gap = join(secs(NOW - 6 * H, NOW - 4 * H), secs(NOW - 4 * H + 40 * 60, NOW - 60));
        SelfTestLogic.Row g = SelfTestLogic.logger(true, gap, gap.length, NOW);
        T.eq("logger: a 40 min gap WARN", WARN, g.status); T.ok("logger: the gap is named", g.detail.contains("1 gap") && g.detail.contains("40 min"));
        long[] gap29 = join(secs(NOW - 6 * H, NOW - 4 * H), secs(NOW - 4 * H + 29 * 60, NOW - 60));
        T.eq("logger: a 29 min gap is not reported", OK, SelfTestLogic.logger(true, gap29, gap29.length, NOW).status);
        long[] gap30 = join(secs(NOW - 6 * H, NOW - 4 * H), secs(NOW - 4 * H + 30 * 60, NOW - 60));
        T.eq("logger: a 30 min gap is reported", WARN, SelfTestLogic.logger(true, gap30, gap30.length, NOW).status);
        long[] old = secs(NOW - 5 * H, NOW - 76 * 60);
        T.eq("logger: newest 76 min old WARN", WARN, SelfTestLogic.logger(true, old, old.length, NOW).status);
        long[] fresh = secs(NOW - 5 * H, NOW - 74 * 60);
        T.eq("logger: newest 74 min old OK (a pull comes about every 30 min)", OK, SelfTestLogic.logger(true, fresh, fresh.length, NOW).status);
        T.eq("battery exempt OK", OK, SelfTestLogic.battery(true).status);
        T.eq("battery not exempt WARN", WARN, SelfTestLogic.battery(false).status);

        // ---- process exits
        long nowMs = NOW * 1000L;
        int[] r1 = { SelfTestLogic.R_CRASH }; long[] t1 = { nowMs - H * 1000L };
        T.eq("exits: a crash 1 h ago FAIL", FAIL, SelfTestLogic.exits(34, r1, t1, 1, nowMs).status);
        int[] r2 = { SelfTestLogic.R_ANR }; T.eq("exits: an ANR 1 h ago FAIL", FAIL, SelfTestLogic.exits(34, r2, t1, 1, nowMs).status);
        int[] r2b = { SelfTestLogic.R_CRASH_NATIVE }; T.eq("exits: a native crash FAIL", FAIL, SelfTestLogic.exits(34, r2b, t1, 1, nowMs).status);
        int[] r3 = { SelfTestLogic.R_SIGNALED }; T.eq("exits: killed by a signal 1 h ago WARN", WARN, SelfTestLogic.exits(34, r3, t1, 1, nowMs).status);
        int[] r3b = { SelfTestLogic.R_LOW_MEMORY }; T.eq("exits: low memory WARN", WARN, SelfTestLogic.exits(34, r3b, t1, 1, nowMs).status);
        int[] r4 = { 10, 16, 1 }; long[] t4 = { nowMs - H * 1000L, nowMs - 2 * H * 1000L, nowMs - 3 * H * 1000L };
        T.eq("exits: user swipe, update and self exit are not faults", OK, SelfTestLogic.exits(34, r4, t4, 3, nowMs).status);
        long[] t5 = { nowMs - 3 * D * 1000L };
        SelfTestLogic.Row e5 = SelfTestLogic.exits(34, r1, t5, 1, nowMs);
        T.eq("exits: a crash 3 days ago is not today's FAIL", OK, e5.status); T.ok("exits: but it is counted in the 7 days", e5.detail.contains("1 crash / ANR"));
        long[] t6 = { nowMs - 8 * D * 1000L };
        T.ok("exits: an 8 day old crash is out of the 7 days", SelfTestLogic.exits(34, r1, t6, 1, nowMs).detail.contains("0 crash / ANR"));
        T.eq("exits: Android 10 has no history INFO", INFO, SelfTestLogic.exits(29, r1, t1, 1, nowMs).status);
        T.eq("exits: none OK", OK, SelfTestLogic.exits(34, new int[0], new long[0], 0, nowMs).status);

        // ---- last crash
        T.eq("crash none OK", OK, SelfTestLogic.crash("", 0, nowMs).status);
        T.eq("crash null OK", OK, SelfTestLogic.crash(null, 0, nowMs).status);
        String cr = "Tue 8 Dec 20:00:00  thread main\njava.lang.IllegalStateException: x\n at a.b";
        T.eq("crash 2 h ago FAIL", FAIL, SelfTestLogic.crash(cr, nowMs - 2 * H * 1000L, nowMs).status);
        T.ok("crash text names the exception", SelfTestLogic.crash(cr, nowMs - 2 * H * 1000L, nowMs).detail.contains("IllegalStateException"));
        T.eq("crash 23 h ago FAIL", FAIL, SelfTestLogic.crash(cr, nowMs - 23 * H * 1000L, nowMs).status);
        T.eq("crash 25 h ago WARN (24 h edge)", WARN, SelfTestLogic.crash(cr, nowMs - 25 * H * 1000L, nowMs).status);
        T.eq("crash 3 days ago WARN", WARN, SelfTestLogic.crash(cr, nowMs - 3 * D * 1000L, nowMs).status);
        T.eq("crash 10 days ago OK", OK, SelfTestLogic.crash(cr, nowMs - 10 * D * 1000L, nowMs).status);

        // ---- review fixes: a bare newline crash text, and the newest crash is not the newest kill
        T.eq("crash text of only a newline is none", OK, SelfTestLogic.crash("\n", nowMs - H * 1000L, nowMs).status);
        int[] rk = { SelfTestLogic.R_SIGNALED, SelfTestLogic.R_CRASH }; long[] tk = { nowMs - H * 1000L, nowMs - 20 * H * 1000L };
        SelfTestLogic.Row ek = SelfTestLogic.exits(34, rk, tk, 2, nowMs);
        T.eq("exits: crash 20 h + kill 1 h is FAIL", FAIL, ek.status); T.ok("exits: the crash age is the crash's own (20 h), not the kill's", ek.detail.contains("newest 20.0 h ago"));

        // ---- migrations
        T.eq("migrations: all current OK", OK, SelfTestLogic.migrations(11, 11, 0, 5000, true).status);
        T.eq("migrations: no records INFO", INFO, SelfTestLogic.migrations(0, 11, -1, -1, false).status);
        T.eq("migrations: night rule behind WARN", WARN, SelfTestLogic.migrations(10, 11, 0, 5000, true).status);
        T.eq("migrations: 3 days missing WARN", WARN, SelfTestLogic.migrations(11, 11, 3, 5000, true).status);
        T.eq("migrations: day-load unreadable WARN", WARN, SelfTestLogic.migrations(11, 11, -1, 5000, true).status);
        T.eq("migrations: stress table missing WARN", WARN, SelfTestLogic.migrations(11, 11, 0, -1, true).status);
        T.eq("migrations: no stress minutes WARN", WARN, SelfTestLogic.migrations(11, 11, 0, 0, true).status);

        // ---- ring data
        T.eq("rings OK", OK, SelfTestLogic.ringsData(true, true, 2, 2).status);
        T.eq("rings no night WARN", WARN, SelfTestLogic.ringsData(true, false, 2, 2).status);
        T.eq("rings one day-load row WARN", WARN, SelfTestLogic.ringsData(true, true, 1, 2).status);
        T.eq("rings no records INFO", INFO, SelfTestLogic.ringsData(false, false, 0, 2).status);

        // ---- export
        T.eq("export none INFO", INFO, SelfTestLogic.export(false, false, false, "", 0, nowMs).status);
        T.eq("export running INFO", INFO, SelfTestLogic.export(true, true, false, "", nowMs, nowMs).status);
        T.eq("export ok OK", OK, SelfTestLogic.export(true, false, true, "saved", nowMs - 600000L, nowMs).status);
        SelfTestLogic.Row ex = SelfTestLogic.export(true, false, false, "No space left", nowMs - 600000L, nowMs);
        T.eq("export failed WARN", WARN, ex.status); T.ok("export failure text kept", ex.detail.contains("No space left"));

        // ---- overall and the log line
        List<SelfTestLogic.Row> rows = SelfTestLogic.newList();
        rows.add(SelfTestLogic.database(null, NOW - D, NOW - 60, NOW)); rows.add(SelfTestLogic.link(false, 2, "", ""));
        T.eq("overall: OK + INFO = PASS", OK, SelfTestLogic.overall(rows));
        rows.add(SelfTestLogic.battery(false));
        T.eq("overall: a WARN = WARN", WARN, SelfTestLogic.overall(rows));
        rows.add(SelfTestLogic.crash(cr, nowMs - H * 1000L, nowMs));
        T.eq("overall: a FAIL beats a WARN", FAIL, SelfTestLogic.overall(rows));
        String line = SelfTestLogic.line("0.124.0-pro", "A", rows);
        T.eq("log line", "SELFTEST FAIL v0.124.0-pro copy=A ok=1 warn=1 fail=1 info=1 | db=PASS link=INFO batt=WARN crash=FAIL", line);
        T.ok("text starts with the verdict", SelfTestLogic.text("0.124.0-pro", "A", NOW, rows).contains(", copy A: FAIL"));
        T.eq("empty list is PASS", OK, SelfTestLogic.overall(SelfTestLogic.newList()));
        // 0.146.0 F2C begin
        // ---- 0.146.0 (F2c): exits caused by an install / update are skipped (the 5-argument form is unchanged: the checks above)
        long inst = nowMs - 2 * H * 1000L;
        int[] ru = { SelfTestLogic.R_SIGNALED, SelfTestLogic.R_PACKAGE_UPDATED }; long[] tu = { inst + 30_000L, nowMs - 3 * H * 1000L };
        T.eq("install: the old form still warns on the kill at the update", WARN, SelfTestLogic.exits(34, ru, tu, 2, nowMs).status);
        SelfTestLogic.Row iu = SelfTestLogic.exits(34, ru, tu, 2, nowMs, inst);
        T.eq("install: a kill 30 s after the update and a reason 16 exit are skipped: OK", OK, iu.status);
        T.ok("install: '2 install exits skipped', and the 7-day count leaves them out", iu.detail.endsWith("; 2 install exits skipped") && iu.detail.contains("(last 7 days: 0 exits, 0 crash / ANR, 0 ended by Android)"));
        T.ok("install: one skipped is singular", SelfTestLogic.exits(34, new int[] { SelfTestLogic.R_PACKAGE_STATE }, new long[] { nowMs - H * 1000L }, 1, nowMs, 0L).detail.endsWith("; 1 install exit skipped"));
        T.eq("install: the window edge, 120 s before, is skipped", OK, SelfTestLogic.exits(34, new int[] { SelfTestLogic.R_SIGNALED }, new long[] { inst - 120_000L }, 1, nowMs, inst).status);
        T.eq("install: 121 s after is counted", WARN, SelfTestLogic.exits(34, new int[] { SelfTestLogic.R_SIGNALED }, new long[] { inst + 121_000L }, 1, nowMs, inst).status);
        T.eq("install: a crash right after the update stays counted (FAIL)", FAIL, SelfTestLogic.exits(34, new int[] { SelfTestLogic.R_CRASH }, new long[] { inst + 10_000L }, 1, nowMs, inst).status);
        T.eq("install: an ANR in the window stays counted", FAIL, SelfTestLogic.exits(34, new int[] { SelfTestLogic.R_ANR }, new long[] { inst - 5_000L }, 1, nowMs, inst).status);
        T.eq("install: time unknown (0): only reasons 15 / 16 skipped", WARN, SelfTestLogic.exits(34, ru, tu, 2, nowMs, 0L).status);
        T.ok("install: time unknown: reason 16 still skipped", SelfTestLogic.exits(34, ru, tu, 2, nowMs, 0L).detail.endsWith("; 1 install exit skipped"));
        T.eq("install: nothing skipped = the old text", SelfTestLogic.exits(34, r1, t1, 1, nowMs).detail, SelfTestLogic.exits(34, r1, t1, 1, nowMs, inst).detail);
        T.eq("install: a skipped exit older than 7 days is not counted in the words", SelfTestLogic.exits(34, new int[0], new long[0], 0, nowMs).detail, SelfTestLogic.exits(34, new int[] { 16 }, new long[] { nowMs - 8 * D * 1000L }, 1, nowMs, inst).detail);
        T.eq("install: Android 10 still INFO", INFO, SelfTestLogic.exits(29, ru, tu, 2, nowMs, inst).status);
        T.ok("installExit: 15 and 16 always, other reasons only in the window, never a crash", SelfTestLogic.installExit(15, 0L, 0L) && SelfTestLogic.installExit(16, 0L, 0L) && SelfTestLogic.installExit(13, 1000L, 100_000L) && !SelfTestLogic.installExit(13, 1000L, 0L) && !SelfTestLogic.installExit(SelfTestLogic.R_CRASH_NATIVE, 1000L, 1000L) && !SelfTestLogic.installExit(SelfTestLogic.R_INIT_FAIL, 1000L, 1000L));
        // 0.146.0 F2C end
        // 0.146.0 F2A begin
        // ---- 0.146.0 (F2a): the self-test once after a night rebuild
        String dn = "NIGHT_REBUILD done rule=15->16 nights=55 ms=34000";
        T.eq("rebuild line", "SELFTEST_AUTO why=rebuild night_rule=16/16 rebuild_last=NIGHT_REBUILD done rule=15->16 nights=55 ms=34000", SelfTestLogic.rebuildAutoLine(16, 16, dn));
        T.eq("rebuild line: none", "SELFTEST_AUTO why=rebuild night_rule=0/16 rebuild_last=none", SelfTestLogic.rebuildAutoLine(0, 16, null));
        T.ok("rebuild line: one line, 300 characters at most", SelfTestLogic.rebuildAutoLine(1, 2, "a\nb" + new String(new char[500]).replace('\0', 'z')).length() <= 300 && !SelfTestLogic.rebuildAutoLine(1, 2, "a\nb").contains("\n"));
        T.ok("due: a new done line", SelfTestLogic.rebuildTestDue(dn, null) && SelfTestLogic.rebuildTestDue(dn, "NIGHT_REBUILD done rule=14->15 nights=50 ms=1"));
        T.ok("not due: the same done line again (once per rebuild)", !SelfTestLogic.rebuildTestDue(dn, dn));
        T.ok("not due: a start or error line, or none", !SelfTestLogic.rebuildTestDue("NIGHT_REBUILD start rule=15->16", null) && !SelfTestLogic.rebuildTestDue("NIGHT_REBUILD error X rule=15->16 nights=1 ms=2", null) && !SelfTestLogic.rebuildTestDue(null, null) && !SelfTestLogic.rebuildTestDue("", null));
        T.ok("the key lines take it (SELFTEST)", SummaryExport.isLinkLine("x\t1\t" + SelfTestLogic.rebuildAutoLine(16, 16, dn)));
        try {
            String st = T.text("app/src/main/java/com/noop/mgecg/SelfTest.java"), dl = T.text("app/src/main/java/com/noop/mgecg/DayLog.java");
            int ar = st.indexOf("static void autoAfterRebuild(Context cx) {");
            String body = ar < 0 ? "" : st.substring(ar, st.indexOf("// 0.146.0 F2A end", ar));
            T.ok("autoAfterRebuild: once per rebuild (rebuildTestDue under the class lock), its own daemon thread, application context, never throws", body.contains("synchronized (SelfTest.class) { if (!SelfTestLogic.rebuildTestDue(done, rebuildTested)) return; rebuildTested = done; }")
                    && body.contains("t.setDaemon(true);") && body.contains("final Context c = cx.getApplicationContext();") && body.indexOf("try {") < body.indexOf("new Thread(") && body.contains("Thread.sleep(REBUILD_DELAY_MS)") && body.contains("runAndRecord(c);"));
            T.ok("autoAfterRebuild is called once, right after DayLog's done line", dl.contains("rebuildLog(c, SelfTestLogic.nightRebuildLine(\"done\", rebuildFrom, NIGHT_RULE, rebuilt, (System.nanoTime() - rebuildT0) / 1000000L));      // 0.142.0 REBUILDLOG\n            if (rebuildFrom >= 0) SelfTest.autoAfterRebuild(c);") && dl.split("SelfTest.autoAfterRebuild\\(", -1).length == 2);
            T.ok("the exit row passes the install time", st.contains("rows.add(SelfTestLogic.exits(api, rs, tm, n, nowMs, inst));") && st.contains("getPackageInfo(c.getPackageName(), 0).lastUpdateTime"));
        } catch (Exception x) { T.ok("sources readable: " + x, false); }
        // 0.146.0 F2A end
        System.exit(T.done());
    }
}
