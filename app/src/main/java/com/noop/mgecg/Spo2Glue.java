package com.noop.mgecg;

// FILE VERSION 0.146.0 (18 Dec 2026): (GLUE) NEW. The pure decisions behind MainActivity's 0.146.0 strap glue (L-BLE): which timed capture the next window gets (A1 catch, A5 slot test)
//   and when its alarm fires, the next two-hour report capture (B4), whether a reading start waits for a running capture (reading-waits-for-catch guard), the hold of other paths'
//   81 / 82 / 106 while a timed capture runs, the night key of the 12-a-night cap, and the small frame reads the glue needs (event 108 rate, 81 / 82 replies, R18 state, R20 span,
//   window seconds). Pure Java (no Android), tested off the phone (Spo2GlueTest). Sends nothing; builds no strap frame.
//
// was: // Event 108 (OBSERVED, EVENTS_all A, 520 rows, all from pulls): payload 00 | ts u32 | sub u16 | inner length u16 = 4 | inner 01 rr 00 00, rr = 50 (0x32) when the optical rate goes      // 0.147.0 CAP124 (was)
// Event 108 (OBSERVED, EVENTS_all A, 520 rows, all from pulls): payload 00 | ts u32 | sub u16 | inner length u16 = 4 | inner 01 rr 00 00, rr = 50 (0x32) at the ECG session start (with      // 0.147.0 CAP124: CAP124 (S18)
// was: //   to 50 Hz (a capture starts) and 25 (0x19) when it goes back. 81 reply (OBSERVED, lablog 9-10 Nov): result @12, revision @13, u32 LE ms @14 (result 1: the timer accepted;      // 0.147.0 CAP124 (was)
//   event 113, 152 / 152) and 25 (0x19) at its stop (114, 152 / 152); never with a raw capture (0 / 29): a capture ends with event 124 act 2 stream 5 (StrapEvents.rawStreamOff). 81 reply (OBSERVED, lablog 9-10 Nov): result @12, revision @13, u32 LE ms @14 (result 1: the timer accepted;      // 0.147.0 CAP124: CAP124 (S18): 108 is the ECG session marker, not a capture marker (EVENTS 9, AUDIT-DECODE v108)
//   result 0: the time left of the running timer). 82 reply: result @12.
// FIX146 (reviews 146): pure helpers for the fixes: A4 frames accumulated across pulls (R5), a stale capture closer (R7), the R20 cut of a held reading (R9), the guided pull interval's
//   expiry (R3), the raw capture paused for a reading and resumed after it (R2), the 106 after a re-sent raw 81 (R1), the window jobs standing aside for a guided window test (B2 / R4);
//   newestState reads the newest record-index run (N7). DELTA (D2): staleImuOff.
// FILE VERSION 0.147.0 (19 Dec 2026): (CAP124) comment only: event 108 = 50 at the ECG session start (113) and 25 at its stop (114), never a raw capture; a capture ends with event 124 act 2 stream 5 (AUDIT-DECODE S18). No code change.
final class Spo2Glue {
    private Spo2Glue() {}

    static final int J_CATCH = 1, J_SLOT = 2, J_EV120 = 3;
    /** A5: the slot-rule test capture spans the window: 30 min started 300 s before it (SPEC A5). */
    static final int SLOT_MS = 1800000;
    static final long SLOT_LEAD_S = 300L;
    /** A3: the window probes at T - 60 and T + 10. The alarm fires 3 s before the first thing of a job. */
    static final long PROBE_BEFORE_S = 60L, PROBE_AFTER_S = 10L, ALARM_EARLY_S = 3L;
    /** How late a job may still start: a catch 20 s (T + 4 -> T + 24 still holds the window, slot rule 2-28 s), the others 30 s. */
    static final long CATCH_LATE_S = 20L, OTHER_LATE_S = 30L;
    /** A catch's stop check: 120 s after its start (T + 124 with a T + 4 start). */
    static final long CATCH_CHECK_S = 120L;
    /** Other timed captures: the closing stop 10 s after the strap's own timer should have ended them (it ends 0.3-0.4 s after the length asked, CMDV 2), so a 110-s report capture
     *  is over for a waiting reading within 122 s. */
    static final long CLOSE_AFTER_MS = 10000L;
    static final String SLOT_LABEL = "[SLOT TEST]", EV120_LABEL = "[EV120 CAPTURE]", A4_LABEL = "[SPO2 TEST]";
    /** The reading-waits-for-catch guard: a reading start waits for a capture that ends within this (catch: stop check at + 120 s). */
    static final long WAIT_MAX_MS = 122000L;
    static final int START_NOW = 0, WAIT = 1, START_HELD = 2;

    // ------------------------------------------------------------------ night key (MAX_PER_NIGHT)
    /** The night a phone time belongs to: the local date of (time - 12 h), so 23:00 and 07:00 count as one night. */
    static String nightKey(long phoneMs, java.util.TimeZone tz) {
        java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.UK);
        if (tz != null) f.setTimeZone(tz);
        return f.format(new java.util.Date(phoneMs - 12L * 3600000L));
    }

    // ------------------------------------------------------------------ jobs
    static final class Job {
        int kind, k = -1, ms, mode;
        long startS = -1L, windowS = -1L;
        String label = "";
        String encode() { return kind + ";" + startS + ";" + windowS + ";" + k + ";" + ms + ";" + mode; }
        static Job decode(String s) {
            if (s == null || s.isEmpty()) return null;
            try {
                String[] p = s.split(";");
                Job j = new Job(); j.kind = Integer.parseInt(p[0]); j.startS = Long.parseLong(p[1]); j.windowS = Long.parseLong(p[2]); j.k = Integer.parseInt(p[3]); j.ms = Integer.parseInt(p[4]); j.mode = Integer.parseInt(p[5]);
                j.label = labelOf(j.kind);
                return j.kind >= J_CATCH && j.kind <= J_EV120 && j.startS > 0L ? j : null;
            } catch (Throwable t) { return null; }
        }
        @Override public String toString() { return kindName(kind) + " start=" + startS + " window=" + windowS + " k=" + k + " ms=" + ms + " mode=" + mode; }
    }
    static String labelOf(int kind) { return kind == J_CATCH ? Spo2Catch.LABEL : kind == J_SLOT ? SLOT_LABEL : kind == J_EV120 ? EV120_LABEL : ""; }
    static String kindName(int kind) { return kind == J_CATCH ? "CATCH" : kind == J_SLOT ? "SLOT" : kind == J_EV120 ? "EV120" : "?"; }

    /** The next window job, or null with the reason in why. A5 (armed once) takes the first window k >= 1 whose start (T - 300) is still 30 s ahead; else the catch of the plan's next
     *  window (Spo2Catch.catchStartTs, mode bit 0), at most MAX_PER_NIGHT a night. Both need the switch on and the A4 pass. nowS = strap now. */
    static Job windowJob(Spo2Catch.Plan p, boolean enabled, boolean a4, int mode, int nTonight, boolean slotArmed, long nowS, StringBuilder why) {
        if (!enabled) { note(why, "catches off"); return null; }
        if (!a4) { note(why, "A4 awake test not passed yet"); return null; }
        if (p == null || !p.ok) { note(why, p == null ? "no plan" : "plan: " + p.why); return null; }
        if (slotArmed) {
            for (int i = 1; i < p.slots.length; i++) {
                long t = p.slots[i];
                if (t - SLOT_LEAD_S > nowS + 30L) { Job j = new Job(); j.kind = J_SLOT; j.windowS = t; j.k = i; j.startS = t - SLOT_LEAD_S; j.ms = SLOT_MS; j.mode = mode; j.label = SLOT_LABEL; return j; }
            }
            note(why, "slot test armed: no window k >= 1 far enough ahead");
            return null;
        }
        if (nTonight >= Spo2Catch.MAX_PER_NIGHT) { note(why, Spo2Catch.MAX_PER_NIGHT + " catches tonight"); return null; }
        if (p.nextT < 0L) { note(why, "no next window"); return null; }
        long st = Spo2Catch.catchStartTs(p, mode & 1, nTonight);
        if (st <= nowS + 5L) { note(why, "next window too close (start " + st + ", now " + nowS + ")"); return null; }
        Job j = new Job(); j.kind = J_CATCH; j.windowS = p.nextT; j.k = p.k; j.startS = st; j.ms = Spo2Catch.CATCH_MS; j.mode = mode; j.label = Spo2Catch.LABEL;
        return j;
    }

    /** B4: the next event-120 capture (110 s, ends 10 s after the predicted report), skipping a report whose capture would come within 60 s of a planned window (up to 3 tries ahead).
     *  anchor = newest event 120 or WRIST_ON second (strap s). null with why when none. */
    static Job ev120Job(double anchor, long nowS, Spo2Catch.Plan p, boolean enabled, boolean a4, StringBuilder why) {
        if (!enabled) { note(why, "catches off"); return null; }
        if (!a4) { note(why, "A4 awake test not passed yet"); return null; }
        if (anchor <= 0) { note(why, "no event 120 or WRIST_ON stored"); return null; }
        double t = Spo2Catch.next120(anchor, nowS + Spo2Catch.EV120_LEAD_S + 10.0);
        for (int n = 0; n < 3 && t > 0; n++, t += Spo2Catch.EV120_PERIOD_S) {
            double s = Spo2Catch.ev120CaptureStart(t);
            if (Spo2Catch.nearWindow(p, (long) Math.floor(s), 60L) || Spo2Catch.nearWindow(p, (long) Math.floor(t) + 10L, 60L)) continue;
            Job j = new Job(); j.kind = J_EV120; j.windowS = (long) Math.floor(t); j.startS = (long) Math.floor(s); j.ms = Spo2Catch.EV120_MS; j.label = EV120_LABEL;
            return j;
        }
        note(why, "the next 3 reports all fall within 60 s of a window");
        return null;
    }

    /** Strap second the job's alarm fires: a catch at min(T - 60, start) - 3 (the T - 60 probe comes first), the others at start - 3. */
    static long alarmS(Job j) {
        if (j == null) return -1L;
        long first = j.kind == J_CATCH ? Math.min(j.windowS - PROBE_BEFORE_S, j.startS) : j.startS;
        return first - ALARM_EARLY_S;
    }

    /** The earlier of two jobs' alarms (null-safe). */
    static Job earliest(Job a, Job b) { if (a == null) return b; if (b == null) return a; return alarmS(b) < alarmS(a) ? b : a; }

    /** True when the job's start may still run at strap second now (not more than its lateness past it). */
    static boolean startable(Job j, long nowS) { return j != null && nowS <= j.startS + (j.kind == J_CATCH ? CATCH_LATE_S : OTHER_LATE_S); }

    private static void note(StringBuilder why, String s) { if (why != null) { why.setLength(0); why.append(s); } }

    // ------------------------------------------------------------------ the reading-waits-for-catch guard
    /** What a reading start does while a timed capture has capLeftMs left: START_NOW (none), WAIT (ends within WAIT_MAX_MS; shown, cancellable), START_HELD (a long capture, or a lead run's
     *  shared start time that cannot move: the reading starts and the capture's hold keeps its 81 / 82 / 106 out, as in 0.145.0). */
    static int readingAction(long capLeftMs, boolean leadRun) {
        if (capLeftMs <= 0L) return START_NOW;
        if (leadRun || capLeftMs > WAIT_MAX_MS) return START_HELD;
        return WAIT;
    }

    /** The wait message: 'SpO2 catch running, 84 s' for a catch, else the capture's name. */
    static String waitText(String label, long leftMs) {
        long s = Math.max(1L, (leftMs + 999L) / 1000L);
        String what = label != null && label.contains(Spo2Catch.LABEL) ? "SpO2 catch running" : label != null && label.contains(EV120_LABEL) ? "Strap report capture running"
                : label != null && label.contains(A4_LABEL) ? "SpO2 awake test running" : "Strap capture running";
        return what + ", " + s + " s. The reading starts when it ends. Tap here to cancel.";
    }

    // ------------------------------------------------------------------ holds
    /** True when another path's raw / motion command (81, 82, 106) must not go out: a timed capture labelled label runs and the command is not its own (its name lacks the label). */
    static boolean holds(int cmd, String name, String label, boolean running) {
        return running && label != null && !label.isEmpty() && (cmd == 81 || cmd == 82 || cmd == 106) && (name == null || !name.contains(label));
    }

    // ------------------------------------------------------------------ frame reads
    /** Event 108's optical rate (inner byte 1: 50 or 25), -1 when the payload is not that shape. payload = frame bytes from 11 (00 | ts | sub | length | inner). */
    static int ev108Rate(byte[] payload) {
        if (payload == null || payload.length < 11) return -1;
        int n = (payload[7] & 0xFF) | ((payload[8] & 0xFF) << 8);
        if (n < 2 || payload.length < 9 + n) return -1;
        return (payload[9] & 0xFF) == 1 ? payload[10] & 0xFF : -1;
    }

    /** Strap second of an event payload (u32 @1), -1. */
    static long eventTs(byte[] payload) { return payload == null || payload.length < 5 ? -1L : u32(payload, 1); }

    /** A START_RAW_DATA (81) reply frame: {result, revision, ms}; null when it is not one. */
    static long[] reply81(byte[] f) {
        if (f == null || f.length < 18 || (f[8] & 0xFF) != 0x24 || (f[10] & 0xFF) != 81) return null;
        return new long[] { f[12] & 0xFF, f[13] & 0xFF, u32(f, 14) };
    }

    /** A STOP_RAW_DATA (82) reply's result, -1 when it is not one. */
    static int reply82(byte[] f) { return f == null || f.length < 13 || (f[8] & 0xFF) != 0x24 || (f[10] & 0xFF) != 82 ? -1 : f[12] & 0xFF; }

    static boolean isR18(byte[] f) { return f != null && f.length == 124 && (f[8] & 0xFF) == 47 && (f[9] & 0xFF) == 18; }
    static boolean isR20(byte[] f) { return f != null && f.length == 2140 && (f[8] & 0xFF) == 47 && (f[9] & 0xFF) == 20; }
    static long u32(byte[] b, int o) { return (b[o] & 0xFFL) | ((b[o + 1] & 0xFFL) << 8) | ((b[o + 2] & 0xFFL) << 16) | ((b[o + 3] & 0xFFL) << 24); }

    /** The strap state (R18 b81 bits 4-5) of the newest R18 record by index, -1 without one. */
    static int newestState(java.util.List<byte[]> frames) {
        long best = -1L; int st = -1;
        java.util.List<byte[]> run = Spo2Catch.currentRun(frames, -1L, null);      // FIX146: after a record-index restart, the newest index run
        for (byte[] f : run) if (isR18(f)) { long i = u32(f, 11); if (i > best) { best = i; st = ((f[81] & 0xFF) >> 4) & 3; } }
        return st;
    }

    /** True when any R18 record holds state st. */
    static boolean hasState(java.util.List<byte[]> frames, int st) {
        if (frames != null) for (byte[] f : frames) if (isR18(f) && (((f[81] & 0xFF) >> 4) & 3) == st) return true;
        return false;
    }

    /** {first, last} R18 strap second, or null without R18. */
    static long[] r18Span(java.util.List<byte[]> frames) {
        long lo = Long.MAX_VALUE, hi = Long.MIN_VALUE;
        if (frames != null) for (byte[] f : frames) if (isR18(f)) { long t = u32(f, 15); if (t < lo) lo = t; if (t > hi) hi = t; }
        return lo == Long.MAX_VALUE ? null : new long[] { lo, hi };
    }

    /** A4 second tap (the 600-s cap, OPEN): the newest R20 strap second in [fromS, toS], -1 without one. Its distance from the send tells how long the strap kept the capture. */
    static long r20LastTs(java.util.List<byte[]> frames, long fromS, long toS) {
        long hi = -1L;
        if (frames != null) for (byte[] f : frames) if (isR20(f)) { long t = u32(f, 15); if (t >= fromS && t <= toS && t > hi) hi = t; }
        return hi;
    }

    /** A5 scorer: R18 seconds with b82 != 0 (window seconds, Spo2Night) in [t - 2, t + 35]; 0 = the window did not show (skipped). */
    static int windowSeconds(java.util.List<byte[]> frames, long t) {
        java.util.HashSet<Long> s = new java.util.HashSet<Long>();
        if (frames != null) for (byte[] f : frames) if (isR18(f)) { long ts = u32(f, 15); if (ts >= t - 2L && ts <= t + 35L && (f[82] & 0xFF) != 0) s.add(ts); }
        return s.size();
    }

    /** True when the R18 records reach past second t (a scorer may judge t). */
    static boolean covers(java.util.List<byte[]> frames, long t) { long[] sp = r18Span(frames); return sp != null && sp[1] >= t; }

    // ------------------------------------------------------------------ FIX146 helpers (pure)
    /** R5: the A4 awake test's raw optical frames over consecutive pulls: the stored distinct R20 record indexes ("" = none) plus this pull's R20 with strap ts in [send, send + 70]. */
    static String a4Accumulate(String stored, java.util.List<byte[]> frames, long sendS) {
        java.util.TreeSet<Long> s = a4Set(stored);
        if (frames != null) for (byte[] f : frames) if (isR20(f)) { long t = u32(f, 15); if (t >= sendS && t <= sendS + Spo2Catch.A4_SPAN_S) s.add(u32(f, 11)); }
        StringBuilder b = new StringBuilder(); for (Long v : s) { if (b.length() > 0) b.append(','); b.append(v); }
        return b.toString();
    }
    /** R5: how many distinct R20 records the accumulated A4 list holds. */
    static int a4Distinct(String stored) { return a4Set(stored).size(); }
    private static java.util.TreeSet<Long> a4Set(String stored) {
        java.util.TreeSet<Long> s = new java.util.TreeSet<Long>();
        if (stored != null && !stored.isEmpty()) for (String x : stored.split(",")) { try { s.add(Long.parseLong(x.trim())); } catch (NumberFormatException ignored) { } }
        return s;
    }
    /** R5: the pulled R18 reach past the 60-s test's span (+ 60 s): every R20 of it has been pulled, so it is decided. */
    static boolean a4Covered(java.util.List<byte[]> frames, long sendS) { return covers(frames, sendS + Spo2Catch.A4_SPAN_S + 60L); }

    /** R7: a closing check that runs at or after the capture's hold end is stale (the hold already lapsed, the strap's own timer ended the capture): it must not re-arm the holds. */
    static boolean closerStale(long nowMs, long capUntilMs) { return capUntilMs <= 0L || nowMs >= capUntilMs; }

    /** DELTA (D2): a stale closer of a MOTION capture still turns IMU mode off (106 [01 00]) when linked and not inside a reading; nothing else is sent. */
    static boolean staleImuOff(boolean motion, boolean reading, boolean linked) { return motion && !reading && linked; }

    /** R9: the reading second at which a running capture's strap timer ends inside a reading of readingMs starting now; -1 when it ends before the start or after the reading. */
    static long r20CutAtS(long nowMs, long timerEndMs, long readingMs) { long d = timerEndMs - nowMs; return d > 0L && d < readingMs ? (d + 999L) / 1000L : -1L; }
    /** R9: the READING_R20_CUT line (times: reading seconds and strap seconds). */
    static String r20CutLine(String label, long cutS, long readingS, double strapNowS) {
        return "READING_R20_CUT capture=" + (label == null ? "" : label.replace(' ', '_')) + " timer_end_s=+" + cutS + " reading_s=" + readingS
                + (Double.isNaN(strapNowS) ? "" : " reading_start_strap_s=" + (long) Math.floor(strapNowS) + " timer_end_strap_s=" + ((long) Math.floor(strapNowS) + cutS))
                + ": the capture's strap timer ends inside the reading and cuts its R20 there (a timer end cuts a concurrent reading's R20)";
    }

    /** R3 / TREE R1: the guided test's pull interval in force: g only while its run is active and before its expiry (planned end + 30 min); else 0 (the normal plan). */
    static int pullEvery(int g, long untilMs, long nowMs, boolean runActive) { return g != 0 && runActive && untilMs > 0L && nowMs <= untilMs ? g : 0; }

    /** R2: a reading starts while the raw capture runs: the capture is paused first (its own 82), so no capture timer can end inside the reading. */
    static boolean pauseForReading(boolean rawRunning, boolean paused) { return rawRunning && !paused; }
    static final int RESUME_WAIT = 0, RESUME_NOW = 1, RESUME_DROP = 2;
    /** R2: the paused capture's chain goes again this long after the reading ended (its stop 106 / 82 are out by then). */
    static final long RESUME_AFTER_MS = 10000L;
    /** R2: what the paused capture does now: wait (a reading runs or waits, or it ended under RESUME_AFTER_MS ago), resume (its planned end still ahead), or drop the pause. */
    static int resumeAction(boolean paused, boolean readingOrWaiting, long readingEndedMs, long nowMs, boolean rawRunning) {
        if (!paused) return RESUME_DROP;
        if (readingOrWaiting || (readingEndedMs > 0L && nowMs - readingEndedMs < RESUME_AFTER_MS)) return RESUME_WAIT;
        return rawRunning ? RESUME_NOW : RESUME_DROP;
    }

    /** R1: a raw-capture 81 answered result 1 that was a re-send, its follow-up or the reconnect send gets 106 [01 01] again (the start and the resume send their own). */
    static boolean imuAfter81(String why, long result) { return result == 1L && why != null && !why.isEmpty() && !"start".equals(why) && !"resume".equals(why); }

    /** B2 / R4: the CATCH_SKIP line of a window job that stands aside for a guided window test (A5 / A6 / A6B / A6C). */
    static String gtestSkipLine(int kind, long windowS, String testId) {
        return Spo2Catch.T_SKIP + " " + kindName(kind) + " window=" + windowS + " reason=gtest id=" + (testId == null ? "" : testId) + " (the guided test makes its own window captures and probes)";
    }

    // ------------------------------------------------------------------ the settings row
    /** One status text for the research row (no identifiers). */
    static String status(boolean on, int mode, long a4PassMs, int a4Frames, long a4SendMs, int a4Ms, int nTonight, Job next, Job ev120, boolean slotArmed, String slotLast, String last, java.util.TimeZone tz) {
        java.text.SimpleDateFormat hm = new java.text.SimpleDateFormat("dd MMM HH:mm:ss", java.util.Locale.UK); if (tz != null) hm.setTimeZone(tz);
        StringBuilder b = new StringBuilder();
        b.append("SpO2 window catches: ").append(on ? "on" : "off").append(" (mode ").append(mode & 1).append((mode & 1) == 1 ? ": T+4 / T-20 alternating" : ": T+4").append(")\n");
        if (a4PassMs > 0L) b.append("A4 awake test: passed ").append(hm.format(new java.util.Date(a4PassMs))).append(" (").append(a4Frames).append(" raw optical frames)\n");
        else if (a4SendMs > 0L) b.append("A4 awake test: sent ").append(hm.format(new java.util.Date(a4SendMs))).append(" (").append(a4Ms / 1000).append(" s); ").append(a4Frames >= 0 ? a4Frames + " raw optical frames so far (40 needed)" : "waiting for the next pull").append('\n');
        else b.append("A4 awake test: not run yet (catches start only after it passes)\n");
        b.append("Catches tonight: ").append(nTonight).append(" of ").append(Spo2Catch.MAX_PER_NIGHT).append('\n');
        if (next != null) b.append("Next: ").append(kindName(next.kind)).append(" at strap ").append(hm.format(new java.util.Date(next.startS * 1000L))).append(" (window ").append(hm.format(new java.util.Date(next.windowS * 1000L))).append(")\n");
        if (ev120 != null) b.append("Next report capture: ").append(hm.format(new java.util.Date(ev120.startS * 1000L))).append('\n');
        b.append("Slot-rule test: ").append(slotArmed ? "armed (the next window k >= 1)" : slotLast == null || slotLast.isEmpty() ? "not armed" : slotLast).append('\n');
        if (last != null && !last.isEmpty()) b.append("Last: ").append(last);
        return b.toString().trim();
    }
}
