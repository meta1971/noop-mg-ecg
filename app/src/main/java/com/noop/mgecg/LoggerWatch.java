package com.noop.mgecg;

// FILE VERSION 0.140.0 (15 Dec 2026): NEW. THE LOGGER ALARM LEAVES A LINE. On 14 Dec copies B and C logged nothing from 16:34 (B) / 16:36 (C) until he opened them at 20:48 / 20:49:
//   no pull, no reconnect, no strap event, while copy A carried on (pulls 17:05, 17:35). Their export showed no reason: the app cannot log its own death, the 15-minute alarm
//   (LoggerAlarmReceiver) wrote only preferences, and the PROCESS_EXIT / LOGGER_HEALTH lines of the next start are not key lines. From 0.140.0 each alarm run decides here whether
//   to write one 'LOGGER_ALARM ...' line into the app log (every run that finds something wrong, otherwise a heartbeat once an hour): the service was not running (Android ended the
//   process and the alarm started it again), no screen holds the strap link loop in the process, the alarm itself came late (the process was stopped or held), or a good link has
//   pulled nothing for the interval + 30 min. With no screen to write into, the line waits in preferences and is written, with its own time, by the next run that has one.
//   So next time the key lines tell 'alarm ran, loop gone' from 'nothing ran at all (force stop / frozen)'. Pure Java, tested by LoggerWatchTest.

/** What one logger alarm run found, and whether it is worth a line in the app log. Pure. */
final class LoggerWatch {
    private LoggerWatch() { }

    static final long ALARM_MS = 15L * 60L * 1000L;          // LoggerAlarm.EVERY_MS
    static final long LATE_MS = 2L * ALARM_MS + 5L * 60L * 1000L;      // a gap of more than two alarms and 5 min: at least one alarm did not run on time
    static final long PULL_GRACE_MS = 30L * 60L * 1000L;     // a good link with no pull for the interval + 30 min
    static final long HEARTBEAT_MS = 60L * 60L * 1000L;      // an all-well line at most once an hour
    static final int BACKLOG_MAX = 12;                        // lines kept while no screen can take them

    /** "OK", or the findings joined by '+': SERVICE_RESTARTED, NO_LINK_LOOP, ALARM_LATE, PULL_OVERDUE. */
    static String verdict(boolean serviceAlive, boolean linkLoop, boolean linkGood, long now, long lastPullMs, int intervalMin, long prevAlarmMs) {
        StringBuilder v = new StringBuilder();
        if (!serviceAlive) add(v, "SERVICE_RESTARTED");
        if (!linkLoop) add(v, "NO_LINK_LOOP");
        if (prevAlarmMs > 0L && now - prevAlarmMs > LATE_MS) add(v, "ALARM_LATE");
        if (linkLoop && linkGood && lastPullMs > 0L && now - lastPullMs > Math.max(1, intervalMin) * 60000L + PULL_GRACE_MS) add(v, "PULL_OVERDUE");
        return v.length() == 0 ? "OK" : v.toString();
    }

    private static void add(StringBuilder v, String s) { if (v.length() > 0) v.append('+'); v.append(s); }

    /** Every finding is written; "OK" only when the last line written is an hour old or more (or none was written yet). */
    static boolean shouldLog(String verdict, long now, long lastLogMs) { return !"OK".equals(verdict) || lastLogMs <= 0L || now - lastLogMs >= HEARTBEAT_MS; }

    /** The app-log line (no time stamp: the log adds it). */
    static String line(String verdict, boolean serviceAlive, boolean linkLoop, String linkChip, long now, long lastPullMs, long prevAlarmMs, boolean overlay) {
        return "LOGGER_ALARM verdict=" + verdict + " service=" + (serviceAlive ? "running" : "restarted_by_alarm") + " link_loop=" + (linkLoop ? "yes" : "no")
                + " link=" + (linkChip == null || linkChip.isEmpty() ? "-" : linkChip.replace(' ', '_')) + " last_pull_min=" + (lastPullMs > 0L ? String.valueOf(Math.max(0L, now - lastPullMs) / 60000L) : "none")
                + " alarm_gap_min=" + (prevAlarmMs > 0L ? String.valueOf(Math.max(0L, now - prevAlarmMs) / 60000L) : "first") + " overlay=" + overlay;
    }

    /** The backlog with one more line (newest last), at most BACKLOG_MAX lines; each held line carries the time it was made. */
    static String hold(String backlog, String stamp, String line) {
        String add = "(held from " + stamp + ") " + line;
        java.util.List<String> l = lines(backlog);
        l.add(add);
        while (l.size() > BACKLOG_MAX) l.remove(0);
        StringBuilder b = new StringBuilder();
        for (String s : l) { if (b.length() > 0) b.append('\n'); b.append(s); }
        return b.toString();
    }

    /** The held lines, oldest first. */
    static java.util.List<String> lines(String backlog) {
        java.util.List<String> l = new java.util.ArrayList<>();
        if (backlog != null) for (String s : backlog.split("\n")) if (!s.trim().isEmpty()) l.add(s);
        return l;
    }
}
