package com.noop.mgecg;

// FILE VERSION 0.151.0 (23 Dec 2026): (REBUILDFLAG) cutRebuild: a night rebuild whose done line never came.
// FILE VERSION 0.149.0 (21 Dec 2026): (X) X1 (STABLE21 P5): rebuildBusy / waitRebuild / deferLine: the automatic update self-test waits while a night rebuild is under way or still due (the 18 Dec WARN ran mid-rebuild), at most a set time, and logs why (SELFTEST_AUTO_DEFER). Pure.
// FILE VERSION 0.146.0 (18 Dec 2026): (F2C, F2A) exits(..., installMs): process exits within 120 s of the app's install / update time (PackageInfo.lastUpdateTime) or with reason 15 / 16 (package changed / updated) are not counted ('N install exits skipped'); the 5-argument form is unchanged. rebuildAutoLine: the line of the self-test that runs once after a night rebuild. Pure.
// FILE VERSION 0.142.0 (16 Dec 2026): (AUTOTEST, REBUILDLOG) autoDue / autoLine / detailLines (the self-test runs itself once per update and says why; a warned or failed row goes to the key log lines) and nightRebuildLine. Pure.
// FILE VERSION 0.124.0 (8 Dec 2026): NEW (stability item 3). The rules of the one-tap self-test (You > Research and tests > SELF-TEST): what each check reads, when it passes, warns or fails,
//   and the one line written to the app log. PURE JAVA (no Android): the readings come from SelfTest, which asks the phone; every rule here is tested on a computer (SelfTestLogicTest).
//   Nothing here sends a strap command or changes a stored value; a check that cannot run is a FAIL row ("check could not run"), never a silent pass.
//   A PASS means the checks below found nothing wrong on this phone at this moment. It is device evidence for those checks only; it does not test the strap, the ECG analysis or any score.

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

final class SelfTestLogic {
    private SelfTestLogic() {}

    static final int OK = 0, INFO = 1, WARN = 2, FAIL = 3;
    /** Thresholds (choices, not fitted): a stored-second gap of this length inside the last 24 h is reported; storage below these free sizes warns / fails. */
    static final long GAP_WARN_S = 30L * 60L, NEWEST_WARN_S = 75L * 60L, FREE_WARN_B = 1024L * 1024L * 1024L, FREE_FAIL_B = 100L * 1024L * 1024L;
    static final long DAY_S = 86400L, WEEK_S = 7L * DAY_S;
    /** The reason numbers of the system's exit records (ApplicationExitInfo, API 30 and up; 14 FREEZER is Android 12): crash-like and killed-by-the-system. */
    static final int R_SIGNALED = 2, R_LOW_MEMORY = 3, R_CRASH = 4, R_CRASH_NATIVE = 5, R_ANR = 6, R_INIT_FAIL = 7, R_EXCESSIVE = 9, R_DEPENDENCY = 12, R_OTHER = 13, R_FREEZER = 14;

    static final class Row {
        final String id, label, detail; final int status;
        Row(String id, String label, int status, String detail) { this.id = id; this.label = label; this.status = status; this.detail = detail == null ? "" : detail; }
    }

    static String statusWord(int s) { return s == OK ? "PASS" : s == INFO ? "INFO" : s == WARN ? "WARN" : "FAIL"; }

    /** The whole test: FAIL if any row failed, else WARN if any warned, else PASS (INFO rows never count). */
    static int overall(List<Row> rows) {
        int worst = OK;
        for (Row r : rows) { if (r.status == FAIL) return FAIL; if (r.status == WARN) worst = WARN; }
        return worst;
    }

    static String ageWords(long sec) {
        sec = Math.max(0L, sec);
        if (sec < 90L) return sec + " s";
        if (sec < 5400L) return Math.round(sec / 60.0) + " min";
        if (sec < 2L * DAY_S) return String.format(Locale.UK, "%.1f h", sec / 3600.0);
        return Math.round(sec / 86400.0) + " days";
    }

    static String clock(long unixS) {
        SimpleDateFormat f = new SimpleDateFormat("d MMM HH:mm", Locale.UK);
        f.setTimeZone(TimeZone.getDefault());
        return f.format(new Date(unixS * 1000L));
    }

    // ------------------------------------------------------------------ the checks

    /** err != null: the database did not open or a query failed. firstTs / lastTs = oldest and newest stored second (0 = none). */
    static Row database(String err, long firstTs, long lastTs, long nowS) {
        if (err != null) return new Row("db", "Database", FAIL, "did not open or answer: " + err);
        if (lastTs <= 0L) return new Row("db", "Database", INFO, "opens; no records stored yet");
        if (lastTs > nowS + 600L) return new Row("db", "Database", WARN, "opens, but the newest record (" + clock(lastTs) + ") is ahead of the phone's clock");
        return new Row("db", "Database", OK, "opens; records from " + clock(firstTs) + ", newest " + ageWords(nowS - lastTs) + " ago");
    }

    static Row storage(long freeBytes, long dbBytes) {
        String mb = Math.round(freeBytes / 1048576.0) + " MB free" + (dbBytes > 0 ? ", database " + Math.round(dbBytes / 1048576.0) + " MB" : "");
        if (freeBytes < 0L) return new Row("space", "Storage", INFO, "free space not readable");
        if (freeBytes < FREE_FAIL_B) return new Row("space", "Storage", FAIL, mb + " (under 100 MB: writes will fail)");
        if (freeBytes < FREE_WARN_B) return new Row("space", "Storage", WARN, mb + " (under 1 GB)");
        return new Row("space", "Storage", OK, mb);
    }

    /** level = LinkState level (0 good, 1 warn, 2 bad); a strap out of reach is a WARN, not a fault of the app. */
    static Row link(boolean loggerOn, int level, String title, String detail) {
        if (!loggerOn) return new Row("link", "Strap link", INFO, "the logger is off in this copy");
        String d = (title == null ? "" : title) + (detail == null || detail.isEmpty() ? "" : " (" + detail + ")");
        return new Row("link", "Strap link", level == 0 ? OK : WARN, d);
    }

    /** ts[0..n) = stored seconds of the last 24 h, ascending. The strap's seconds arrive with each history pull (about every 30 min). */
    static Row logger(boolean loggerOn, long[] ts, int n, long nowS) {
        if (!loggerOn) return new Row("logger", "Logger survival", INFO, "the logger is off in this copy");
        if (n <= 0) return new Row("logger", "Logger survival", WARN, "no stored second in the last 24 h");
        long first = ts[0], last = ts[n - 1], gap = 0L, gapAt = 0L; int gaps = 0;
        for (int i = 1; i < n; i++) { long g = ts[i] - ts[i - 1]; if (g >= GAP_WARN_S) gaps++; if (g > gap) { gap = g; gapAt = ts[i - 1]; } }
        long span = Math.max(1L, last - first + 1L);
        double cover = 100.0 * n / span;
        String base = n + " stored seconds in the last 24 h (" + String.format(Locale.UK, "%.0f", Math.min(100.0, cover)) + " % of " + ageWords(span) + "), newest " + ageWords(nowS - last) + " ago";
        if (nowS - last > NEWEST_WARN_S) return new Row("logger", "Logger survival", WARN, base + ": no new second for over 75 min");
        if (gaps > 0) return new Row("logger", "Logger survival", WARN, base + "; " + gaps + " gap" + (gaps > 1 ? "s" : "") + " of 30 min or more, the longest " + ageWords(gap) + " from " + clock(gapAt));
        return new Row("logger", "Logger survival", OK, base + "; no gap of 30 min or more");
    }

    static Row battery(boolean exempt) {
        return exempt ? new Row("batt", "Battery optimisation", OK, "the app is exempt, so Android is less likely to stop the logger")
                : new Row("batt", "Battery optimisation", WARN, "not exempt: Android may stop the logger in the background");
    }

    /** reasons / tsMs of the process exits Android keeps for this app (newest first). api < 30 has none. */
    static Row exits(int api, int[] reasons, long[] tsMs, int n, long nowMs) {
        if (api < 30) return new Row("exits", "Process exits", INFO, "Android " + api + " keeps no exit history (needs 11)");
        int crash24 = 0, kill24 = 0, crash7 = 0, kill7 = 0, all7 = 0; long newestCrash = 0L, newestKill = 0L; int newestReason = -1;
        for (int i = 0; i < n; i++) {
            long age = (nowMs - tsMs[i]) / 1000L; if (age > WEEK_S) continue;
            all7++;
            boolean crash = reasons[i] == R_CRASH || reasons[i] == R_CRASH_NATIVE || reasons[i] == R_ANR || reasons[i] == R_INIT_FAIL;
            boolean kill = reasons[i] == R_SIGNALED || reasons[i] == R_LOW_MEMORY || reasons[i] == R_EXCESSIVE || reasons[i] == R_DEPENDENCY || reasons[i] == R_OTHER || reasons[i] == R_FREEZER;
            if (crash) { crash7++; if (age <= DAY_S) crash24++; if (tsMs[i] > newestCrash) newestCrash = tsMs[i]; }
            if (kill) { kill7++; if (age <= DAY_S) kill24++; if (tsMs[i] > newestKill) { newestKill = tsMs[i]; newestReason = reasons[i]; } }
        }
        String tail = " (last 7 days: " + all7 + " exits, " + crash7 + " crash / ANR, " + kill7 + " ended by Android)";
        if (crash24 > 0) return new Row("exits", "Process exits", FAIL, crash24 + " crash or ANR exit" + (crash24 > 1 ? "s" : "") + " in the last 24 h, newest " + ageWords((nowMs - newestCrash) / 1000L) + " ago" + tail);
        if (kill24 > 0) return new Row("exits", "Process exits", WARN, "Android ended the app " + kill24 + " time" + (kill24 > 1 ? "s" : "") + " in the last 24 h (reason " + newestReason + ")" + tail);
        return new Row("exits", "Process exits", OK, "no crash, ANR or system kill in the last 24 h" + tail);
    }

    // 0.146.0 F2C begin
    /** 0.146.0 (F2c): reasons 15 PACKAGE_STATE_CHANGE and 16 PACKAGE_UPDATED (ApplicationExitInfo, API 30 and up), and the window either side of the install / update time. */
    static final int R_PACKAGE_STATE = 15, R_PACKAGE_UPDATED = 16;
    static final long INSTALL_WINDOW_MS = 120_000L;

    /** An exit caused by installing or updating the app: reason 15 / 16, or any other reason but a crash, native crash, ANR or start failure within INSTALL_WINDOW_MS of installMs
     *  (PackageInfo.lastUpdateTime; 0 or less = unknown). A crash right after an update stays counted: that is what the test is for. */
    static boolean installExit(int reason, long tsMs, long installMs) {
        if (reason == R_PACKAGE_STATE || reason == R_PACKAGE_UPDATED) return true;
        boolean crash = reason == R_CRASH || reason == R_CRASH_NATIVE || reason == R_ANR || reason == R_INIT_FAIL;
        return !crash && installMs > 0L && Math.abs(tsMs - installMs) <= INSTALL_WINDOW_MS;
    }

    /** As exits(api, reasons, tsMs, n, nowMs), without the install exits (an update ends the running process; Android may record that as a kill): they are not counted, and the
     *  detail ends '; N install exits skipped' when the last 7 days held any. installMs = PackageInfo.lastUpdateTime (0 = unknown: only reasons 15 / 16 are skipped). */
    static Row exits(int api, int[] reasons, long[] tsMs, int n, long nowMs, long installMs) {
        if (api < 30) return exits(api, reasons, tsMs, n, nowMs);
        int m = 0, skipped = 0; int[] r = new int[Math.max(0, n)]; long[] t = new long[Math.max(0, n)];
        for (int i = 0; i < n; i++) {
            if (installExit(reasons[i], tsMs[i], installMs)) { if ((nowMs - tsMs[i]) / 1000L <= WEEK_S) skipped++; continue; }
            r[m] = reasons[i]; t[m] = tsMs[i]; m++;
        }
        Row x = exits(api, r, t, m, nowMs);
        return skipped == 0 ? x : new Row(x.id, x.label, x.status, x.detail + "; " + skipped + (skipped == 1 ? " install exit skipped" : " install exits skipped"));
    }

    // 0.146.0 F2C end
    /** last = the text CrashLog kept ("" = none); atMs = when. */
    static Row crash(String last, long atMs, long nowMs) {
        if (last == null || last.trim().isEmpty()) return new Row("crash", "Last crash", OK, "none recorded");
        long age = Math.max(0L, (nowMs - atMs) / 1000L);
        String[] ln = last.trim().split("\n"); String first = ln[0]; if (first.length() > 80) first = first.substring(0, 80);
        String second = ln.length > 1 ? ln[1] : ""; if (second.length() > 100) second = second.substring(0, 100);
        String d = ageWords(age) + " ago: " + first + (second.isEmpty() ? "" : " | " + second);
        return new Row("crash", "Last crash", age <= DAY_S ? FAIL : age <= WEEK_S ? WARN : OK, age <= WEEK_S ? d : "none in the last 7 days (the newest, " + ageWords(age) + " ago)");
    }

    /** nightStored / nightNow = DayLog night rule kept vs built in; dayLoadMissing = closed days without a day-load row (-1 unreadable); stressRows = stress minutes of the last 14 days (-1 table missing). */
    static Row migrations(int nightStored, int nightNow, int dayLoadMissing, long stressRows, boolean haveRecords) {
        if (!haveRecords) return new Row("migr", "Migrations", INFO, "no records yet: nothing to migrate");
        StringBuilder w = new StringBuilder(), d = new StringBuilder();
        d.append("night rule ").append(nightStored).append(" of ").append(nightNow);
        if (nightStored < nightNow) w.append("stored nights are rebuilt on the next Today open (rule ").append(nightStored).append(" < ").append(nightNow).append("); ");
        d.append(", day-load rows missing ").append(dayLoadMissing < 0 ? "unreadable" : String.valueOf(dayLoadMissing));
        if (dayLoadMissing < 0) w.append("day-load table unreadable; ");
        else if (dayLoadMissing > 0) w.append(dayLoadMissing).append(" closed day(s) not yet in the day-load history (Today fills them in the background); ");
        d.append(", stress minutes in 14 days ").append(stressRows < 0 ? "table missing" : String.valueOf(stressRows));
        if (stressRows <= 0) w.append("no stress minutes stored for the last 14 days; ");
        return w.length() == 0 ? new Row("migr", "Migrations", OK, d.toString()) : new Row("migr", "Migrations", WARN, w.toString().trim() + " [" + d + "]");
    }

    /** What the ring pages read: a stored night of the last 3 days (night_stats keeps earlier nights only) and the day-load rows of the last two closed days. (This checks the data the rings draw from, not the pixels.) */
    static Row ringsData(boolean haveRecords, boolean nightLast, int dayLoadRows, int dayLoadWanted) {
        if (!haveRecords) return new Row("rings", "Ring data", INFO, "no records yet");
        String d = "a stored night within the last 3 days " + (nightLast ? "present" : "missing") + ", day-load rows " + dayLoadRows + " of " + dayLoadWanted + " for the last closed days";
        return nightLast && dayLoadRows >= dayLoadWanted ? new Row("rings", "Ring data", OK, d) : new Row("rings", "Ring data", WARN, d);
    }

    /** The newest export of this run of the app (kept in memory only): none = not run since the app started. */
    static Row export(boolean haveSnap, boolean running, boolean ok, String result, long updatedMs, long nowMs) {
        if (!haveSnap) return new Row("export", "Data export", INFO, "no export since the app started (an export is not run by this test)");
        if (running) return new Row("export", "Data export", INFO, "an export is running now");
        String a = ageWords(Math.max(0L, (nowMs - updatedMs) / 1000L)) + " ago";
        if (ok) return new Row("export", "Data export", OK, "the last export finished " + a);
        String r = result == null ? "" : result; if (r.length() > 100) r = r.substring(0, 100);
        return new Row("export", "Data export", WARN, "the last export did not finish (" + a + "): " + r);
    }

    // ------------------------------------------------------------------ the output

    static String line(String version, String copy, List<Row> rows) {
        int ok = 0, info = 0, warn = 0, fail = 0;
        for (Row r : rows) { if (r.status == OK) ok++; else if (r.status == INFO) info++; else if (r.status == WARN) warn++; else fail++; }
        StringBuilder b = new StringBuilder("SELFTEST ").append(statusWord(overall(rows))).append(" v").append(version).append(" copy=").append(copy)
                .append(" ok=").append(ok).append(" warn=").append(warn).append(" fail=").append(fail).append(" info=").append(info).append(" |");
        for (Row r : rows) b.append(' ').append(r.id).append('=').append(statusWord(r.status));
        return b.toString();
    }

    // ------------------------------------------------------------------ 0.142.0 (AUTOTEST, REBUILDLOG): the test runs itself once after each update; the night rebuild marks itself in the log

    /** The self-test runs by itself in the first process of each new versionCode: ranCode = the versionCode of the last automatic run (0 = never), nowCode = this build's. A build whose code is unknown (0) never runs it. */
    static boolean autoDue(int ranCode, int nowCode) { return nowCode > 0 && ranCode != nowCode; }

    /** The line that says why the automatic run happened and what the night rebuild last said ("" = none logged). One line, no newline, at most 300 characters. */
    static String autoLine(int ranCode, int nowCode, int storedNightRule, int nightRule, String rebuildLast) {
        String r = rebuildLast == null || rebuildLast.trim().isEmpty() ? "none" : rebuildLast.trim().replace('\n', ' ');
        String l = "SELFTEST_AUTO code=" + nowCode + " prev=" + ranCode + " night_rule=" + storedNightRule + "/" + nightRule + " rebuild_last=" + r;
        return l.length() > 300 ? l.substring(0, 300) : l;
    }

    /** One line per row that warned or failed, with its detail, so an update's problem is in the key log lines without opening the You tab. The strap-link row is left out (its text can name the strap). */
    static List<String> detailLines(List<Row> rows) {
        List<String> out = new ArrayList<>();
        for (Row r : rows) {
            if (r.status != WARN && r.status != FAIL) continue;
            if ("link".equals(r.id)) continue;
            String d = r.detail.replace('\n', ' ');
            if (d.length() > 220) d = d.substring(0, 220);
            out.add("SELFTEST_ROW " + r.id + "=" + statusWord(r.status) + " " + d);
        }
        return out;
    }

    /** phase = "start", "done" or "error <Name>"; from / to = the stored and the built-in night rule; n = nights worked out; ms = milliseconds since the start. */
    static String nightRebuildLine(String phase, int from, int to, int n, long ms) {
        return "NIGHT_REBUILD " + phase + " rule=" + from + "->" + to + ("start".equals(phase) ? "" : " nights=" + n + " ms=" + ms);
    }

    // 0.146.0 F2A begin
    /** 0.146.0 (F2a): the line of the self-test that runs once after a night rebuild finished ('NIGHT_REBUILD done ...'): one line, no newline, at most 300 characters. */
    static String rebuildAutoLine(int storedNightRule, int nightRule, String rebuildDone) {
        String r = rebuildDone == null || rebuildDone.trim().isEmpty() ? "none" : rebuildDone.trim().replace('\n', ' ');
        String l = "SELFTEST_AUTO why=rebuild night_rule=" + storedNightRule + "/" + nightRule + " rebuild_last=" + r;
        return l.length() > 300 ? l.substring(0, 300) : l;
    }

    /** Once per rebuild: due when the newest rebuild line is a 'done' line not tested yet (tested = the done line of the last such run in this process, null = none). */
    static boolean rebuildTestDue(String rebuildLast, String tested) {
        return rebuildLast != null && rebuildLast.startsWith("NIGHT_REBUILD done ") && !rebuildLast.equals(tested);
    }

    // 0.146.0 F2A end
    // 0.149.0 X begin
    /** 0.149.0 (X1, STABLE21 P5): a night rebuild is under way (its last line is 'NIGHT_REBUILD start') or still due (the stored night rule is behind the built-in one: the first
     *  nightStats call will delete and rebuild the stored nights). 18 Dec (0.145.0): the update self-test ran 60 s after the start while the rule 15 -> 16 rebuild of 56 nights
     *  was still going (77.9 s) and warned on migr / rings. 0.149.0's rule 17 rebuilds copy A's 79 nights on install day. */
    static boolean rebuildBusy(int storedRule, int nightRule, String rebuildLast) {
        return storedRule < nightRule || (rebuildLast != null && rebuildLast.startsWith("NIGHT_REBUILD start"));
    }
    // 0.151.0 SIDEPROC begin
    /** The light pages (:light) and the self-check (:check) have processes of their own that Android closes once they are left: that is no end of the app. A crash there still counts. */
    static boolean sideExit(String process, int reason) {
        // was: return process != null && (process.endsWith(":light") || process.endsWith(":check")) && !(reason == R_CRASH || reason == R_CRASH_NATIVE || reason == R_ANR || reason == R_INIT_FAIL);      // 0.155.0 BODYPROC (was)
        return process != null && (process.endsWith(":light") || process.endsWith(":check") || process.endsWith(":body")) && !(reason == R_CRASH || reason == R_CRASH_NATIVE || reason == R_ANR || reason == R_INIT_FAIL);      // 0.155.0 BODYPROC
    }
    // 0.151.0 SIDEPROC end
    // 0.151.0 REBUILDFLAG begin
    /** 0.151.0: the last rebuild line is a 'start' whose 'done' never came (the app was closed during it): the rule it came from, or -1. Asked only where no rebuild can be running
     *  (inside DayLog's night lock). "NIGHT_REBUILD start rule=17->18" -> 17. */
    static int cutRebuild(String rebuildLast) {
        if (rebuildLast == null || !rebuildLast.startsWith("NIGHT_REBUILD start")) return -1;
        int a = rebuildLast.indexOf("rule="), b = rebuildLast.indexOf("->", a + 1);
        try { return a > 0 && b > a ? Math.max(0, Integer.parseInt(rebuildLast.substring(a + 5, b).trim())) : 0; } catch (NumberFormatException e) { return 0; }
    }
    // 0.151.0 REBUILDFLAG end
    /** Is the rebuild still busy? (read again at each poll) */
    interface Busy { boolean busy(); }
    /** Sleep ms; false when interrupted. */
    interface Nap { boolean nap(long ms); }
    /** Polls every pollMs while busy, at most maxMs: the ms waited, or -1 when interrupted. Pure (the clock is the naps). */
    static long waitRebuild(Busy b, Nap n, long pollMs, long maxMs) {
        long w = 0L;
        while (w < maxMs && b.busy()) { if (!n.nap(pollMs)) return -1L; w += pollMs; }
        return w;
    }
    /** The line that says the automatic run waits for a rebuild (phase 'wait'), goes on after it ('resume') or goes on although it is still busy after the longest wait ('gave_up').
     *  One line, no newline, at most 300 characters; a SELFTEST key line. */
    static String deferLine(String phase, int storedRule, int nightRule, String rebuildLast, long waitedS) {
        String r = rebuildLast == null || rebuildLast.trim().isEmpty() ? "none" : rebuildLast.trim().replace('\n', ' ');
        String l = "SELFTEST_AUTO_DEFER " + phase + " waited_s=" + waitedS + " night_rule=" + storedRule + "/" + nightRule + " rebuild_last=" + r + " why=\"no update self-test during a night rebuild\"";
        return l.length() > 300 ? l.substring(0, 300) : l;
    }
    // 0.149.0 X end
    /** A plain text copy of the result, for the log or a message. */
    static String text(String version, String copy, long nowS, List<Row> rows) {
        StringBuilder b = new StringBuilder("Self-test ").append(clock(nowS)).append(", v").append(version).append(", copy ").append(copy).append(": ").append(statusWord(overall(rows))).append('\n');
        for (Row r : rows) b.append(statusWord(r.status)).append("  ").append(r.label).append(": ").append(r.detail).append('\n');
        return b.toString().trim();
    }

    static List<Row> newList() { return new ArrayList<Row>(); }
}
