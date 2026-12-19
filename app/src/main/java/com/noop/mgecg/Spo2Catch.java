package com.noop.mgecg;

// FILE VERSION 0.146.0 (18 Dec 2026): (CATCH) NEW. A1 / A4 / A5 / A6 / B4 planner: when the strap's next SpO2 window opens, the body of the timed raw capture (81) that catches it with red /
// infrared, the awake-test pass rule, the next two-hour report (event 120). Pure Java (no Android), tested off the phone on synthetic and on held R18 records. Sends nothing itself.
//
// THE RULE (SPO2V 18 Dec, checked on straps A / B / C): a window opens at the LAST entry into strap state 2 (R18 byte 81 bits 4-5; entered from 1 or 3, the record before it contiguous)
// + 1,173 + 1,200 k RECORDS (record index u32 @11), lasts 30 s, and any exit from state 2 resets it (A 1,346 / 1,370, B 69 / 69, C 129 / 135). Across a strap record-clock pause (R18 ts
// jumps more than the index, steps of more than 2 s) the slots keep real time: the pause seconds are added. High-frequency mode: when the session's first 3 h (from its first SLEEP entry
// after WAKE or a gap of more than an hour) hold no run of 6 or more b82 seconds in 70-100, the first window after that is max(entry + 573, mode-on + 3), then + 1,200 k in that run
// (4 sessions); the first valid run ends the mode: later entries of the session are normal again (C 22 Nov, A 12 Nov, checked here on the held records). A capture that runs when
// a window is due skips it; one that starts 2-28 s after it opens holds it (8 / 8).
// FIX146: MAX_PER_NIGHT 12 -> 18 (SMOKE146 S1: the 12 cap held coverage near .58; 18 covers a night, about 5.5-5.9 MB, accepted). A record-index restart (strap reboot: the index
// drops while the strap time goes on, review N7) no longer makes the newest records look 14 h old: plan() keeps only the newest index run (currentRun), and the line says idx_restart=1.
public final class Spo2Catch {
    private Spo2Catch() {}

    /** Timed raw capture lengths (81 [02][u32 LE ms]): the catch, the nap test, the awake test (A4), the event-120 capture. */
    public static final int CATCH_MS = 90000, NAP_MS = 120000, A4_MS = 60000, EV120_MS = 110000;
    /** Catches per night at most (one costs about 305 KB of strap flash; A has about 18 windows a night). FIX146: 18 (was 12, SMOKE146 S1). */
    public static final int MAX_PER_NIGHT = 18;
    /** The schedule in records / seconds. */
    static final int FIRST_OFFSET = 1173, PERIOD = 1200, HF_OFFSET = 573, WINDOW_S = 30, HF_MODE_ON_PLUS_S = 3;
    static final long HF_AFTER_S = 10800L, SESSION_GAP_S = 3600L, PAUSE_MIN_S = 2L, GAP_MAX_REC = 300L, STALE_S = 3600L, HORIZON_S = 12L * 3600L;
    /** A valid SpO2 run: 6 or more contiguous seconds with b82 in 70-100 (56 / 52 and other values are flag words). */
    static final int VALID_RUN = 6, SPO2_LO = 70, SPO2_HI = 100;
    /** Catch start: mode 0 = T + 4 (holds the window); mode 1 alternates T + 4 / T - 20 (a capture running at T skips the window: slot-rule check). */
    static final int START_AFTER_S = 4, START_BEFORE_S = 20;
    /** A4: at least 40 raw optical frames (R20: type 47, layout 20, 2,140 B) with strap ts in [send, send + 70]. */
    static final int A4_MIN_FRAMES = 40, R20_LEN = 2140, A4_SPAN_S = 70;
    /** Event 120 report period: previous report + 7,200.06 s (within 0.5 s in 93-98 %, A); the capture starts 100 s before and runs 110 s. */
    static final double EV120_PERIOD_S = 7200.06, EV120_LEAD_S = 100.0;
    /** Label of the catch's own commands (RawCapture.holds pattern); key line tokens. */
    public static final String LABEL = "[SPO2 CATCH]";
    public static final String T_PLAN = "CATCH_PLAN", T_START = "CATCH_START", T_SKIP = "CATCH_SKIP", T_HOLD = "CATCH_HOLD", T_STOP_FORCED = "CATCH_STOP_FORCED", T_A4 = "CATCH_A4", T_EV120 = "CATCH_EV120", T_SLOT_TEST = "SLOT_TEST";
    /** spo2_catch.csv (one row per plan / start / skip / stop). */
    public static final String FILE = "spo2_catch.csv";
    public static final String CSV_HEADER = "phone_ms,strap_s,kind,mode,entry_ts,k,window_ts,start_ts,ms,detail";

    /** What one plan found. ok = a SLEEP run with a known entry is active in the newest record; slots = every window time of that run (strap s) up to 12 h after the newest record. */
    public static final class Plan {
        public boolean ok;
        public String why = "";
        public int records;
        public long now = -1L, entryIdx = -1L, entryTs = -1L, lastIdx = -1L, lastTs = -1L, pauseS, sessionStartTs = -1L, modeOnTs = -1L, firstValidTs = -1L;
        public int lastState = -1;
        /** hf: this run's windows from mode-on are high-frequency ones (slotHf marks them); before mode-on it is provisional (a valid run in a window before it turns it off). */
        public boolean hf, validSeen;
        public long[] slots = new long[0];
        public boolean[] slotHf = new boolean[0];
        /** The next window that opens after now (strap s), and its index in slots; -1 when none. */
        public long nextT = -1L;
        public int k = -1;
        /** FIX146: the records held an index restart (strap reboot); only the newest index run was planned. */
        public boolean idxRestart;
        @Override public String toString() { return line(this); }
    }

    static boolean isR18(byte[] f) { return f != null && f.length == 124 && (f[8] & 0xFF) == 47 && (f[9] & 0xFF) == 18; }
    static long u32(byte[] f, int o) { return (f[o] & 0xFFL) | ((f[o + 1] & 0xFFL) << 8) | ((f[o + 2] & 0xFFL) << 16) | ((f[o + 3] & 0xFFL) << 24); }
    static int state(byte[] f) { return ((f[81] & 0xFF) >> 4) & 3; }

    /** The plan from whole 124-byte R18 frames (duplicates and any order allowed; other frames ignored). Give it the records back to the session's start (the last 14 h of DayLog r18.rec
     *  plus the new pull): an entry can be hours old. nowStrapS = the strap clock now. */
    public static Plan plan(java.util.List<byte[]> r18Frames, long nowStrapS) {
        Plan p = new Plan(); p.now = nowStrapS;
        int[] runs = new int[1];
        r18Frames = currentRun(r18Frames, nowStrapS, runs);      // FIX146: after a record-index restart only the newest index run
        p.idxRestart = runs[0] > 1;
        java.util.TreeMap<Long, byte[]> by = new java.util.TreeMap<Long, byte[]>();
        if (r18Frames != null) for (byte[] f : r18Frames) if (isR18(f)) { long i = u32(f, 11); if (!by.containsKey(i)) by.put(i, f); }
        int n = by.size(); p.records = n;
        if (n == 0) { p.why = "no R18 records"; return p; }
        long[] idx = new long[n], ts = new long[n], cum = new long[n]; int[] st = new int[n], b82 = new int[n];
        int q = 0; for (java.util.Map.Entry<Long, byte[]> e : by.entrySet()) { byte[] f = e.getValue(); idx[q] = e.getKey(); ts[q] = u32(f, 15); st[q] = state(f); b82[q] = f[82] & 0xFF; q++; }
        long pause = 0L, sess = -1L, firstValid = -1L; int entryI = -1, lastEntry = -1, run = 0; boolean brk = false; String why = st[0] == 2 ? "SLEEP run began before the first record" : "";
        for (int i = 0; i < n; i++) {
            long dI = i > 0 ? idx[i] - idx[i - 1] : 0L, dT = i > 0 ? ts[i] - ts[i - 1] : 0L;
            if (i > 0 && dT - dI > PAUSE_MIN_S) pause += dT - dI;
            cum[i] = pause;
            if (st[i] == 0 || dT > SESSION_GAP_S) brk = true;
            if (i > 0) {
                if (st[i] == 2) {
                    if (st[i - 1] == 1 || st[i - 1] == 3) {
                        if (dI == 1L) {
                            if (lastEntry < 0 || brk) { sess = ts[i]; firstValid = -1L; }      // a new session: first entry, or WAKE / a gap of more than an hour since the last one
                            brk = false; lastEntry = i; entryI = i; why = "";
                        } else { entryI = -1; why = "the SLEEP entry fell in a gap of " + (dI - 1L) + " records"; }
                    } else if (st[i - 1] == 2) {
                        if (dI > GAP_MAX_REC) { entryI = -1; why = "a gap of " + (dI - 1L) + " records inside SLEEP"; }
                    } else { entryI = -1; why = "SLEEP after WAKE without STILL / UP (no rule)"; }
                } else entryI = -1;
            }
            boolean inRange = b82[i] >= SPO2_LO && b82[i] <= SPO2_HI;
            run = inRange ? (i > 0 && dI == 1L ? run + 1 : 1) : 0;
            if (run >= VALID_RUN && sess >= 0L && firstValid < 0L) firstValid = ts[i];      // the session's first valid SpO2 run (6th second)
        }
        int L = n - 1;
        p.lastIdx = idx[L]; p.lastTs = ts[L]; p.lastState = st[L]; p.sessionStartTs = sess; p.validSeen = firstValid >= 0L; p.firstValidTs = firstValid;
        if (st[L] != 2) { p.why = "newest state " + st[L] + " (not SLEEP)"; return p; }
        if (entryI < 0) { p.why = why.isEmpty() ? "no SLEEP entry seen" : why; return p; }
        if (nowStrapS >= 0L && nowStrapS - ts[L] > STALE_S) { p.why = "newest record " + (nowStrapS - ts[L]) + " s old"; return p; }
        p.entryIdx = idx[entryI]; p.entryTs = ts[entryI]; p.pauseS = cum[L] - cum[entryI];
        p.modeOnTs = sess >= 0L ? sess + HF_AFTER_S : -1L;
        // high-frequency mode for this run: entry after mode-on with no valid run before the entry, or entry before mode-on with no valid run before mode-on (then the normal
        // windows before mode-on stand). Before mode-on the answer is provisional: a valid run in a window before it turns it off at the next plan.
        if (sess < 0L) p.hf = false;
        else if (p.entryTs >= p.modeOnTs) p.hf = firstValid < 0L || firstValid > p.entryTs;
        else p.hf = firstValid < 0L || firstValid >= p.modeOnTs;
        java.util.List<Long> sl = new java.util.ArrayList<Long>(); java.util.List<Boolean> sh = new java.util.ArrayList<Boolean>();
        long until = ts[L] + HORIZON_S;
        if (!p.hf) {
            for (int k = 0; ; k++) { long t = tsAt(idx, ts, cum, entryI, FIRST_OFFSET + (long) PERIOD * k); if (t > until) break; sl.add(t); sh.add(false); }
        } else {
            long mo = p.modeOnTs;
            for (int k = 0; ; k++) { long t = tsAt(idx, ts, cum, entryI, FIRST_OFFSET + (long) PERIOD * k); if (t >= mo || t > until) break; sl.add(t); sh.add(false); }
            long sF = Math.max(HF_OFFSET, hAt(idx, ts, cum, entryI, mo + HF_MODE_ON_PLUS_S));
            for (int k = 0; ; k++) { long t = tsAt(idx, ts, cum, entryI, sF + (long) PERIOD * k); if (t > until) break; sl.add(t); sh.add(true); }
        }
        p.slots = new long[sl.size()]; p.slotHf = new boolean[sl.size()];
        for (int i = 0; i < sl.size(); i++) { p.slots[i] = sl.get(i); p.slotHf[i] = sh.get(i); }
        p.ok = true;
        p.k = indexAfter(p, nowStrapS);
        p.nextT = p.k >= 0 ? p.slots[p.k] : -1L;
        if (p.k < 0) p.why = "no window in the next 12 h";
        return p;
    }

    /** Hybrid offset (records + pause seconds) of record j from the entry record e. */
    private static long h(long[] idx, long[] cum, int e, int j) { return (idx[j] - idx[e]) + (cum[j] - cum[e]); }

    /** Strap ts of hybrid offset s after entry e: the last record at or before it, plus the seconds left (after the newest record: real time from it). */
    private static long tsAt(long[] idx, long[] ts, long[] cum, int e, long s) {
        int lo = e, hi = idx.length - 1;
        while (lo < hi) { int mid = (lo + hi + 1) >>> 1; if (h(idx, cum, e, mid) <= s) lo = mid; else hi = mid - 1; }
        return ts[lo] + (s - h(idx, cum, e, lo));
    }

    /** Hybrid offset of strap time t after entry e (the last record at or before t, plus the seconds after it). */
    private static long hAt(long[] idx, long[] ts, long[] cum, int e, long t) {
        int j = e; for (int i = e; i < idx.length; i++) if (ts[i] <= t) j = i; else break;
        return h(idx, cum, e, j) + (t - ts[j]);
    }

    /** Index in p.slots of the first window that opens after t, or -1. */
    static int indexAfter(Plan p, long t) {
        if (p == null || !p.ok) return -1;
        for (int i = 0; i < p.slots.length; i++) if (p.slots[i] > t) return i;
        return -1;
    }

    /** The first window that opens after t (strap s), or -1 (MainActivity: nextAfter(plan, now + 30) leaves time for the alarm). */
    public static long nextAfter(Plan p, long t) { int i = indexAfter(p, t); return i >= 0 ? p.slots[i] : -1L; }

    /** The 81 body: revision 2, the length in ms as u32 LE (90,000 = 02 90 5F 01 00). */
    public static byte[] body(int ms) { return new byte[] { 2, (byte) ms, (byte) (ms >>> 8), (byte) (ms >>> 16), (byte) (ms >>> 24) }; }

    /** Strap second the catch starts for the plan's next window: mode 0 = T + 4; mode 1 alternates T + 4 (nth even) / T - 20 (nth odd); nth = catches already made tonight. -1 without a window. */
    public static long catchStartTs(Plan p, int mode, int nth) {
        if (p == null || p.nextT < 0L) return -1L;
        return mode == 1 && (nth & 1) == 1 ? p.nextT - START_BEFORE_S : p.nextT + START_AFTER_S;
    }

    /** True when ts lies within marginS of a planned window (from marginS before it opens to marginS after its 30 s end). */
    public static boolean nearWindow(Plan p, long ts, long marginS) {
        if (p == null || !p.ok) return false;
        for (long t : p.slots) if (ts >= t - marginS && ts <= t + WINDOW_S + marginS) return true;
        return false;
    }

    /** A4: the raw optical frames (R20, 2,140 B) the strap stored with ts in [send, send + 70], each record once. */
    public static int a4Count(java.util.List<byte[]> frames, long sendStrapS) {
        java.util.HashSet<Long> seen = new java.util.HashSet<Long>();
        if (frames != null) for (byte[] f : frames) {
            if (f == null || f.length != R20_LEN || (f[8] & 0xFF) != 47 || (f[9] & 0xFF) != 20) continue;
            long t = u32(f, 15);
            if (t >= sendStrapS && t <= sendStrapS + A4_SPAN_S) seen.add(u32(f, 11));
        }
        return seen.size();
    }

    /** A4 passed: an 81 sent with no reading made the strap store raw optical data (40 or more R20 frames within 70 s of the send). */
    public static boolean a4Pass(java.util.List<byte[]> frames, long sendStrapS) { return a4Count(frames, sendStrapS) >= A4_MIN_FRAMES; }

    /** B4: the next two-hour report (event 120) after nowS: last + 7,200.06 n, the smallest n >= 1 that lies after now. lastEv120Ts = the newest event 120 (or the WRIST_ON second). -1 without one. */
    public static double next120(double lastEv120Ts, double nowS) {
        if (lastEv120Ts <= 0) return -1;
        long n = Math.max(1L, (long) Math.floor((nowS - lastEv120Ts) / EV120_PERIOD_S) + 1L);
        double t = lastEv120Ts + EV120_PERIOD_S * n;
        while (t <= nowS) { n++; t = lastEv120Ts + EV120_PERIOD_S * n; }
        return t;
    }

    /** B4: the event-120 capture starts 100 s before the predicted report and runs 110 s (EV120_MS), so it ends 10 s after it. */
    public static double ev120CaptureStart(double predicted) { return predicted - EV120_LEAD_S; }

    /** True when a raw / motion command of another path (81, 82, 106) must wait: a catch runs and the command is not the catch's own (its name holds LABEL). */
    public static boolean holds(int cmd, String name, boolean catchRunning) {
        return catchRunning && (cmd == 81 || cmd == 82 || cmd == 106) && (name == null || !name.contains(LABEL));
    }

    /** Stop check: true when an R18 record at or after afterS shows the 25-Hz optical mode again (byte 10 bit 7): the capture ended by itself. Else MainActivity sends 82 [01] (CATCH_STOP_FORCED). */
    public static boolean backTo25Hz(java.util.List<byte[]> r18Frames, long afterS) {
        if (r18Frames != null) for (byte[] f : r18Frames) if (isR18(f) && u32(f, 15) >= afterS && (f[10] & 0x80) != 0) return true;
        return false;
    }

    /** The CATCH_PLAN key line. */
    public static String line(Plan p) {
        if (p == null) return T_PLAN + " none";
        return T_PLAN + " ok=" + (p.ok ? 1 : 0) + " state=" + p.lastState + " entry_ts=" + p.entryTs + " entry_idx=" + p.entryIdx + " pause_s=" + p.pauseS + " hf=" + (p.hf ? 1 : 0)
                + " k=" + p.k + " next=" + p.nextT + " slots=" + p.slots.length + " records=" + p.records + " newest=" + p.lastTs + (p.idxRestart ? " idx_restart=1" : "") + (p.why.isEmpty() ? "" : " why=" + p.why.replace(' ', '_'));
    }

    /** FIX146: a backward jump of the strap time by more than this (s) between records in index order splits index runs (a record-index restart after a strap reboot). */
    static final long RESTART_JUMP_S = 600L;
    /** FIX146: the R18 records of the current index run. Records are keyed by index; at an index held twice with strap times more than RESTART_JUMP_S apart the later time wins (a
     *  reboot's new index run reuses low indexes). In index order the runs split where the strap time jumps back by more than RESTART_JUMP_S. The run kept is the one whose newest
     *  record (by index) has the latest strap time not past now + 120 s (a strap clock set back after a wrong clock puts the old run in the future); every record when there is one
     *  run. runsOut[0] = the number of runs. Duplicates of one record are kept once. */
    static java.util.List<byte[]> currentRun(java.util.List<byte[]> r18Frames, long nowStrapS, int[] runsOut) {
        java.util.TreeMap<Long, byte[]> by = new java.util.TreeMap<Long, byte[]>();
        if (r18Frames != null) for (byte[] f : r18Frames) if (isR18(f)) {
            long i = u32(f, 11); byte[] o = by.get(i);
            if (o == null || (u32(f, 15) > u32(o, 15) + RESTART_JUMP_S)) by.put(i, f);
        }
        java.util.List<java.util.List<byte[]>> runs = new java.util.ArrayList<java.util.List<byte[]>>();
        java.util.List<byte[]> cur = null; long lastTs = Long.MIN_VALUE;
        for (byte[] f : by.values()) {
            long t = u32(f, 15);
            if (cur == null || t < lastTs - RESTART_JUMP_S) { cur = new java.util.ArrayList<byte[]>(); runs.add(cur); }
            cur.add(f); lastTs = t;
        }
        if (runsOut != null && runsOut.length > 0) runsOut[0] = runs.size();
        if (runs.size() <= 1) return runs.isEmpty() ? new java.util.ArrayList<byte[]>() : runs.get(0);
        java.util.List<byte[]> best = null; long bestTs = Long.MIN_VALUE;
        for (java.util.List<byte[]> r : runs) {
            long t = u32(r.get(r.size() - 1), 15);
            if (nowStrapS >= 0L && t > nowStrapS + 120L) continue;
            if (best == null || t > bestTs) { best = r; bestTs = t; }
        }
        return best != null ? best : runs.get(runs.size() - 1);
    }

    /** One spo2_catch.csv row (no identifiers). */
    public static String csvRow(long phoneMs, long strapS, String kind, int mode, Plan p, long startTs, int ms, String detail) {
        String d = detail == null ? "" : detail.replace(',', ';').replace('\n', ' ');
        return phoneMs + "," + strapS + "," + kind + "," + mode + "," + (p == null ? -1L : p.entryTs) + "," + (p == null ? -1 : p.k) + "," + (p == null ? -1L : p.nextT) + "," + startTs + "," + ms + "," + d;
    }
}
