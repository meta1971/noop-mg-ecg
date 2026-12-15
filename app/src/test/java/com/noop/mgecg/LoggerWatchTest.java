package com.noop.mgecg;

// FILE VERSION 0.140.0 (15 Dec 2026): NEW. THE LOGGER ALARM LEAVES A LINE (copies B and C silent 14 Dec 16:34-20:48 with no reason in their export). LoggerWatch's verdicts (service
// restarted, no link loop, late alarm, a good link without pulls), the hourly heartbeat, the line's words, the backlog held while no screen holds the link loop (newest 12, in order);
// LoggerAlarmReceiver calls it before the restart and keeps its old steps in order; the key lines of the export take PROCESS_EXIT / LOGGER_HEALTH / LAST_CRASH / LOG_FILE_OPENED /
// LOGGER_ALARM / CAPTURE_ lines and still leave other lines out.

import java.util.List;

public final class LoggerWatchTest {
    private LoggerWatchTest() {}

    static final String SRC = "app/src/main/java/com/noop/mgecg/";
    static final long M = 60000L;

    public static void main(String[] a) throws Exception {
        T.suite("LoggerWatchTest");
        verdicts();
        lines();
        fourteenDec();
        source();
        System.exit(T.done());
    }

    static void verdicts() {
        long now = 1797268000000L;
        T.eq("all well", "OK", LoggerWatch.verdict(true, true, true, now, now - 10 * M, 30, now - 15 * M));
        T.eq("the service was not running", "SERVICE_RESTARTED", LoggerWatch.verdict(false, true, true, now, now - 10 * M, 30, now - 15 * M));
        T.eq("no screen holds the link loop", "NO_LINK_LOOP", LoggerWatch.verdict(true, false, false, now, now - 10 * M, 30, now - 15 * M));
        T.eq("a fresh process (killed): both", "SERVICE_RESTARTED+NO_LINK_LOOP", LoggerWatch.verdict(false, false, false, now, now - 10 * M, 30, now - 15 * M));
        T.eq("alarm 35 min apart: not late (two alarms + 5 min)", "OK", LoggerWatch.verdict(true, true, true, now, now - 10 * M, 30, now - 35 * M));
        T.eq("alarm 35 min + 1 ms apart: late", "ALARM_LATE", LoggerWatch.verdict(true, true, true, now, now - 10 * M, 30, now - 35 * M - 1));
        T.eq("the first run (no previous alarm): not late", "OK", LoggerWatch.verdict(true, true, true, now, now - 10 * M, 30, 0L));
        T.eq("good link, no pull for 60 min (interval 30 + 30): not yet", "OK", LoggerWatch.verdict(true, true, true, now, now - 60 * M, 30, now - 15 * M));
        T.eq("good link, no pull for 60 min + 1 ms: overdue", "PULL_OVERDUE", LoggerWatch.verdict(true, true, true, now, now - 60 * M - 1, 30, now - 15 * M));
        T.eq("link not good (out of range): no pull is normal", "OK", LoggerWatch.verdict(true, true, false, now, now - 300 * M, 30, now - 15 * M));
        T.eq("no link loop: the pull is not judged", "NO_LINK_LOOP", LoggerWatch.verdict(true, false, true, now, now - 300 * M, 30, now - 15 * M));
        T.eq("never pulled: not judged", "OK", LoggerWatch.verdict(true, true, true, now, 0L, 30, now - 15 * M));
        T.eq("interval 0 counts as 1 min", "PULL_OVERDUE", LoggerWatch.verdict(true, true, true, now, now - 31 * M - 1, 0, now - 15 * M));
        T.eq("everything at once, in a fixed order", "SERVICE_RESTARTED+ALARM_LATE+PULL_OVERDUE", LoggerWatch.verdict(false, true, true, now, now - 120 * M, 30, now - 240 * M));
        T.ok("a finding is always written", LoggerWatch.shouldLog("NO_LINK_LOOP", now, now - 1000L));
        T.ok("all well: written when none was written yet", LoggerWatch.shouldLog("OK", now, 0L));
        T.ok("all well: not again within the hour", !LoggerWatch.shouldLog("OK", now, now - 59 * M));
        T.ok("all well: again after an hour", LoggerWatch.shouldLog("OK", now, now - 60 * M));
    }

    static void lines() {
        long now = 1797268000000L;
        String l = LoggerWatch.line("NO_LINK_LOOP", true, false, "OFFLINE", now, now - 47 * M - 5000L, now - 15 * M, false);
        T.eq("the line", "LOGGER_ALARM verdict=NO_LINK_LOOP service=running link_loop=no link=OFFLINE last_pull_min=47 alarm_gap_min=15 overlay=false", l);
        T.eq("first run, never pulled, chip with spaces", "LOGGER_ALARM verdict=SERVICE_RESTARTED service=restarted_by_alarm link_loop=yes link=NOT_CONNECTED last_pull_min=none alarm_gap_min=first overlay=true",
                LoggerWatch.line("SERVICE_RESTARTED", false, true, "NOT CONNECTED", now, 0L, 0L, true));
        T.ok("no chip: '-'", LoggerWatch.line("OK", true, true, null, now, now, now, true).contains(" link=- "));
        String b = "";
        for (int i = 0; i < 15; i++) b = LoggerWatch.hold(b, "2026-12-14 16:" + (40 + i) + ":00", "LOGGER_ALARM verdict=NO_LINK_LOOP n=" + i);
        List<String> h = LoggerWatch.lines(b);
        T.eq("the backlog keeps the newest 12", 12, h.size());
        T.eq("... oldest first (3..14)", "(held from 2026-12-14 16:43:00) LOGGER_ALARM verdict=NO_LINK_LOOP n=3", h.get(0));
        T.eq("... newest last", "(held from 2026-12-14 16:54:00) LOGGER_ALARM verdict=NO_LINK_LOOP n=14", h.get(11));
        T.eq("an empty backlog has no lines", 0, LoggerWatch.lines("").size());
        T.eq("a null backlog has no lines", 0, LoggerWatch.lines(null).size());
        T.ok("every held line is a key line of the export", SummaryExport.isLinkLine("2026-12-14 17:00:00.000\t1797267600000\t" + h.get(0)));
    }

    /** What the alarm would have written for B on 14 Dec, had its process lived (pull 16:34, link good) or been ended and started again by the alarm. */
    static void fourteenDec() {
        long pull = 1797266055643L;                                   // B's last DAYLOG_PULL_DONE, 16:34:15
        T.eq("16:49 (15 min after the pull): all well", "OK", LoggerWatch.verdict(true, true, true, pull + 15 * M, pull, 30, pull));
        T.eq("17:35 with a live loop and a good link but no pull: PULL_OVERDUE", "PULL_OVERDUE", LoggerWatch.verdict(true, true, true, pull + 61 * M, pull, 30, pull + 46 * M));
        T.eq("ended and started again by the alarm at 17:30: SERVICE_RESTARTED + NO_LINK_LOOP + ALARM_LATE", "SERVICE_RESTARTED+NO_LINK_LOOP+ALARM_LATE",
                LoggerWatch.verdict(false, false, false, pull + 56 * M, pull, 30, pull - 5 * M));
        T.ok("force-stopped (no alarm runs): no LOGGER_ALARM line at all, the gap itself says so; the next start writes PROCESS_EXIT", SummaryExport.isLinkLine("x\t1\tPROCESS_EXIT Mon 14 Dec 16:41:07  USER_REQUESTED (swiped away or force stopped in settings)"));
    }

    static void source() throws Exception {
        String r = T.text(SRC + "LoggerAlarmReceiver.java");
        int sch = r.indexOf("LoggerAlarm.schedule(app);"), w = r.indexOf("watch(app);"), rs = r.indexOf("if (!DayLogService.alive) { DayLogService.bump(app, \"alarm_restart\"); DayLogService.start(app); }"), ks = r.indexOf("KeepAlive.checkStale(app);");
        T.ok("receiver: the next alarm first, the watch before the restart, the old steps in order", sch > 0 && w > sch && rs > w && ks > rs && r.indexOf("if (DayLog.enabled(app)) {") < w);
        T.ok("receiver: the watch never throws (whole body in try / catch)", r.contains("    static void watch(Context app) {\n        try {") && r.contains("        } catch (Throwable ignored) { }\n    }\n}"));
        T.ok("receiver: held lines go out first when a screen holds the link loop", r.indexOf("for (String h : LoggerWatch.lines(held)) MainActivity.appLog(h);") < r.indexOf("if (loop) MainActivity.appLog(line);"));
        T.ok("receiver: its own preferences file (loggerwatch)", r.contains("getSharedPreferences(\"loggerwatch\", Context.MODE_PRIVATE)"));
        T.ok("LoggerWatch is pure (no android.)", !T.text(SRC + "LoggerWatch.java").contains("android."));
        for (String tok : new String[] { "PROCESS_EXIT", "LOGGER_HEALTH", "LAST_CRASH", "LOG_FILE_OPENED", "LOGGER_ALARM", "CAPTURE_" })
            T.ok("key lines take " + tok, java.util.Arrays.asList(SummaryExport.LOG_TOKENS).contains(tok));
        T.ok("key line: PROCESS_EXIT", SummaryExport.isLinkLine("2026-12-14 20:48:20.000\t1797281300000\tPROCESS_EXIT Mon 14 Dec 16:41:07  LOW_MEMORY, was foreground service"));
        T.ok("key line: LOGGER_HEALTH", SummaryExport.isLinkLine("2026-12-14 20:48:20.000\t1797281300000\tLOGGER_HEALTH batteryExempt=true overlay=true taskRemoved=0"));
        T.ok("key line: CAPTURE_START", SummaryExport.isLinkLine("2026-12-14 20:48:20.000\t1797281300000\tCAPTURE_START why=user"));
        T.ok("still not a key line: an R18 decode line", !SummaryExport.isLinkLine("2026-12-14 20:48:20.000\t1797281300000\tR18_DECODE ts=1797281300 hr=61"));
        T.ok("old tokens kept (DAYLOG_, EASY_CONNECT, EVENT id=124)", java.util.Arrays.asList(SummaryExport.LOG_TOKENS).containsAll(java.util.Arrays.asList("DAYLOG_", "EASY_CONNECT", "EVENT id=124", "HEADLESS", "MAIN_DESTROY")));
    }
}
