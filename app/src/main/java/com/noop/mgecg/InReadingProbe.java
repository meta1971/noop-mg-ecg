package com.noop.mgecg;

// FILE VERSION 0.146.1 (19 Dec 2026): (NO62) allows(62) follows SendGate (refused since 0.146.1, A970): the 62 steps are skipped (not sent), not logged as strap silence; start() refuses while 62 is refused (its 1-s reads are 62).
// FILE VERSION 0.146.0 (18 Dec 2026): (INREAD1HZ) C2: the tracker reads 62 ch 1 set 1 every 1 s (was 2 s), the extras still every 10 s (every 10th tick, was 5th), step cap 880 (was 800; FIX146: 880, not 950, after SMOKE146 S8: a 900-s reading stops the probe near 182 KB, under the Full pull's 200,000-byte limit for this file; the cap writes an INREAD_CAP key line). Nothing else changed.
// FILE VERSION 0.112.0 (5 Dec 2026): read-only opcode probe that runs INSIDE one ECG reading (armed by Health > You > Research and tests > RESEARCH > "Read opcodes during the next reading (read-only)"). Pure Java (no Android types except java.io.File), tested off the phone against a fake strap.
//
// WHY: the 0.111.0 probe (OpcodeReadProbe) read the AFE front end (62), body location (84) and gyro status (152) at IDLE. This one reads the same things WHILE the ECG subsystem runs, to see whether the settings change with ECG
// active, and whether set 1 of channel 1 (INFERRED green LED current, uA) equals the green LED current the strap reports in its optical record during the reading.
//
// WHAT IT SENDS (hard whitelist, allows()): 11, 26 (empty body), 62 [ch u32][set u32][0 u32], 84 [01], 147 [01], 152 [01]. Only GET bodies (permitted()). Never any SET, toggle, trim, reboot, firmware, certificate or write opcode.
// SCHEDULE (t = the moment the strap acknowledges the ECG generation START, 124, result 1):
//   TRACK  from t+12 s until the reading's STOP: every 2 s one 62 ch1 set1; every 10 s (the ticks at +12, +22, ...) additionally 62 ch2 set1, then 84, then 152; at +12 s first 147 [01] and 11 (the strap clock).
//   GRID   from t+22 s: the 62 grid exactly as OpcodeReadProbe (ch 1-6 x settings 1-5 and 7-24 without 6 and 22 = 132 reads), then 4 extra reads (ch 7 set 1, ch 7 set 2, ch 8 set 1, ch 0 set 1). Tracker ticks have priority.
//   AFTER  3 s after the 124 STOP reply: 147 [01], 62 ch1..6 set1, 84, 152, 26, then the probe ends.
// SAFETY: one command in flight (reply or 3 s timeout), 250 ms after each reply, never a retry, ends after 3 silent steps in a row; nothing within 1 s of one of the app's own control sends (81 / 106 / 126 predicted from the
// reading start, every other one seen on the TX log line; the history-pull stream 0x16 / 0x17 / 0x22 does not count: it never stops during a reading); nothing while the app's write queue is busy; abort the moment the app's
// STOP sequence begins (the reading flag drops), a second reading starts, or the link drops. All of it only when armed: with the switch off nothing here runs (the hooks are one volatile read).
public final class InReadingProbe {

    interface Io {
        /** Sends one GET frame through the app's own wrapper (queue, sequence number, opcode guard). Throws when the app side refuses (not connected, reading stopped, not permitted). */
        void send(int cmd, byte[] body, String name);
        void later(Runnable r, long ms);
        void cancel(Runnable r);
        long now();
        boolean connected();
        /** An ECG reading is running and the app has not begun its STOP sequence. */
        boolean readingRunning();
        /** Changes when another reading (or a 10-minute segment restart) starts. */
        long readingStartMs();
        /** The app's own BLE write queue is not idle. */
        boolean appBusy();
        /** Phone epoch ms of the app's own control sends that are scheduled but not yet seen (81 / 106 at +15 s, the rev 1 fallback, the staged 126). */
        long[] scheduledAppSends();
    }

    static final String FILE = "opcode_probe_reading.txt";
    static final String VERSION = "0.112.0";
    // was: static final int GAP_MS = 250, TIMEOUT_MS = 3000, MAX_SILENT = 3, BUSY_RETRY_MS = 100, MAX_STEPS = 800;      // a 10-minute reading needs about 630 steps (300 ticks, 180 extras, 136 grid, 13 clock / AFTER); 800 lines stay under the Full pull's 200000-byte limit for this file      // 0.146.0 INREAD1HZ (was)
    static final int GAP_MS = 250, TIMEOUT_MS = 3000, MAX_SILENT = 3, BUSY_RETRY_MS = 100, MAX_STEPS = 880;      // 0.146.0 INREAD1HZ: at 1 s a 10-minute reading needs about 930 steps (600 ticks, 180 extras, 136 grid, 13 clock / AFTER); a 5.5-min reading about 560. FIX146 (SMOKE146 S8): cap 880 (was 950: 196,735 B for a 900-s reading at about 207 B a step, a stress case 200,539 B over ReadingPull's 200,000-B limit for this file) = about 182 KB; the cap writes an INREAD_CAP key line
    static final long GUARD_MS = 1000L, PREDICT_SLACK_MS = 100L;
    // was: static final long TRACK_START_MS = 12000L, TRACK_PERIOD_MS = 2000L, GRID_START_MS = 22000L;      // 0.146.0 INREAD1HZ (was)
    static final long TRACK_START_MS = 12000L, TRACK_PERIOD_MS = 1000L, GRID_START_MS = 22000L;      // 0.146.0 INREAD1HZ: 62 ch 1 set 1 every 1 s
    // was: static final int EXTRAS_EVERY_TICKS = 5;                  // every 10 s      // 0.146.0 INREAD1HZ (was)
    static final int EXTRAS_EVERY_TICKS = 10;                 // every 10 s      // 0.146.0 INREAD1HZ
    static final long AFTER_DELAY_MS = 3000L, STOP_ACK_WAIT_MS = 10000L, AFTER_GIVEUP_MS = 60000L;

    /** The only opcodes this probe sends. */
    static boolean allows(int op) {
        if (op == 62 && !SendGate.allows(62, false)) return false;      // 0.146.1 NO62: 62 is refused by SendGate, so its steps are skipped here, not sent and counted as silence (review N2)
        switch (op) { case 11: case 26: case 62: case 84: case 147: case 152: return true; default: return false; }
    }

    /** The only bodies: GETs. 11 and 26 empty, 84 / 147 / 152 [01], 62 = channel u32, setting u32, value u32 = 0. */
    static boolean permitted(int op, byte[] b) {
        if (b == null || !allows(op)) return false;
        switch (op) {
            case 11: case 26: return b.length == 0;
            case 84: case 147: case 152: return b.length == 1 && b[0] == 1;
            case 62:
                if (b.length != 12) return false;
                for (int i = 8; i < 12; i++) if (b[i] != 0) return false;      // value 0: a read, never a write
                return OpcodeReadProbe.u32(b, 0) <= 8L && OpcodeReadProbe.u32(b, 4) <= 24L;
            default: return false;
        }
    }

    /** For MainActivity.isForbiddenOpcode: exactly the two GET opcodes at or above 146, only inside this probe's own send (the flag is set around io.send), never from the console boxes. */
    static volatile boolean sending = false;
    static boolean passesGuard(int op) { return (op == 147 || op == 152) && sending && active(); }

    /** True from the first send of the AFTER set until the end (the app's send wrapper lets the AFTER set through when the reading flag is down). */
    static volatile boolean after = false;
    static boolean afterPhase() { return after; }

    /** One cheap volatile read in the app's log hook: nothing is parsed while no probe runs. */
    static volatile boolean watching = false;
    private static volatile long lastAppControlMs = 0L;

    private static volatile InReadingProbe cur;
    private static volatile InReadingProbe last;
    static volatile String lastRefusal = "";
    static volatile boolean lastDone = false;
    static volatile String lastSummary = "No in-reading opcode probe has run yet.";

    static boolean active() { InReadingProbe c = cur; return c != null && !c.done; }

    /**
     * The app logs every frame it sends as a line "TX ...". Called from MainActivity.logRaw only while a probe runs. A control send (anything but this probe's own sends and the history-pull stream) starts the 1 s quiet time.
     * The pull stream is SEND_HISTORICAL_DATA 0x16, its HISTORY_END acks 0x17 and GET_DATA_RANGE 0x22: they come every 0.2 to 1.3 s for the whole reading (decode log 22:01:35 to 22:03:07, 4 Dec) and are not control sends.
     */
    static void noteAppTx(String s) {
        InReadingProbe c = cur;
        if (c == null || c.done || s == null || !s.startsWith("TX ") || s.contains("name=INREAD ")) return;
        int i = s.indexOf("cmd=0x");
        if (i >= 0 && s.length() >= i + 8) {
            try {
                int op = Integer.parseInt(s.substring(i + 6, i + 8), 16);
                if (op == 0x16 || op == 0x17 || op == 0x22) return;
            } catch (NumberFormatException ignored) { }
        }
        lastAppControlMs = c.io.now();
    }

    static final class Step {
        final int op; final byte[] body; final String label, phase; final int ch, set;
        int num, res = -2; byte[] reply; long sentMs, replyMs; boolean echoOk = true;
        Step(String phase, int op, byte[] body, String label, int ch, int set) { this.phase = phase; this.op = op; this.body = body; this.label = label; this.ch = ch; this.set = set; }
    }

    private static final int P_RUN = 0, P_STOPPING = 1, P_AFTER = 2, P_DONE = 3;

    private final Io io;
    private final java.io.File dir;
    private final long t0;
    private final String appVersion;
    private long readingStart;
    private int phase = P_RUN;
    private volatile boolean done = false;
    private final java.util.ArrayDeque<Step> trackQ = new java.util.ArrayDeque<Step>();
    private final java.util.ArrayDeque<Step> afterQ = new java.util.ArrayDeque<Step>();
    private final java.util.List<Step> grid = new java.util.ArrayList<Step>();
    private final java.util.List<Step> all = new java.util.ArrayList<Step>();
    private final java.util.List<String> events = new java.util.ArrayList<String>();
    private int gridIdx = 0, nextTick = 0, stepNo = 0, sentCount = 0, silent = 0, token = 0, pumpGen = 0, skippedTicks = 0;
    private Step inflight;
    private volatile int awaitOp = -1;       // read outside the lock by onReply: replies nobody waits for (the app's pull stream) do not touch the lock
    private Runnable pumpTask;
    private long readyAt = 0L, stopDetectMs = 0L, stopAckMs = 0L, endMs = 0L;
    private int stopAckRes = -1;
    private String endCode = "", endDetail = "";
    private java.io.File noteDir;
    private long noteStartSec = -1L;

    private InReadingProbe(java.io.File dir, Io io, long t0, String appVersion) { this.dir = dir; this.io = io; this.t0 = t0; this.appVersion = appVersion == null ? "unknown" : appVersion; }

    /**
     * Starts the probe at the strap's acknowledgement of the ECG generation START (t0 = phone ms at that reply). Returns null (and sets lastRefusal) when it must not run: no reading active, not connected, another probe running.
     * Nothing is sent before t0 + 12 s.
     */
    static synchronized InReadingProbe start(java.io.File dir, Io io, long t0, String appVersion) {
        if (!SendGate.allows(62, false)) { lastRefusal = "off since 0.146.1: its 1-s reads are opcode 62, refused (A970)"; return null; }      // 0.146.1 NO62: not armed (review D4)
        if (active()) { lastRefusal = "an in-reading probe is already running"; return null; }
        try {
            if (!io.connected()) { lastRefusal = "the strap is not connected"; return null; }
            if (!io.readingRunning()) { lastRefusal = "no ECG reading is active"; return null; }
        } catch (Throwable t) { lastRefusal = "state unreadable (" + t + ")"; return null; }
        InReadingProbe c = new InReadingProbe(dir, io, t0, appVersion);
        synchronized (c) {
            c.readingStart = io.readingStartMs();
            c.buildGrid();
            lastRefusal = "";
            lastDone = false;
            lastSummary = "In-reading opcode probe running...";
            lastAppControlMs = t0;
            cur = c; last = c; watching = true; after = false;
            c.events.add(String.format(java.util.Locale.US, "+0.0 s: the strap acknowledged the ECG generation START (phone ms %d); first send not before +%d s", t0, TRACK_START_MS / 1000L));
            c.schedulePump(Math.max(1L, t0 + TRACK_START_MS - io.now()));
        }
        return c;
    }

    // ---------------------------------------------------------------- plan

    private static Step afe(String phase, int ch, int set, String tag) {
        return new Step(phase, 62, OpcodeReadProbe.afeBody(ch, set), "GET_AFE_PARAMETERS(62) ch " + ch + " set " + set + " " + tag, ch, set);
    }

    private void buildGrid() {
        for (int ch = 1; ch <= 6; ch++)
            for (int k = 0; k < OpcodeReadProbe.AFE_SETTINGS.length; k++) grid.add(afe("GRID", ch, OpcodeReadProbe.AFE_SETTINGS[k], "[grid]"));
        int[][] extra = { { 7, 1 }, { 7, 2 }, { 8, 1 }, { 0, 1 } };
        for (int[] e : extra) grid.add(afe("GRID", e[0], e[1], "[grid extra, NOOP: must fail]"));
    }

    private long tickDue(int k) { return t0 + TRACK_START_MS + TRACK_PERIOD_MS * k; }

    /**
     * Puts the tracker tick(s) that are due on the priority queue. A late tick is not repeated: when earlier tracker steps are still waiting (the 1 s quiet time held them back) a new ch 1 read is not added (counted in
     * skippedTicks), and the 10 s extras are added once.
     */
    private void enqueueTicks(long now) {
        boolean ch1 = false, extras = false, first = false; int lastK = -1, n = 0;
        while (now >= tickDue(nextTick)) { int k = nextTick++; n++; ch1 = true; lastK = k; if (k == 0) first = true; if (k % EXTRAS_EVERY_TICKS == 0) extras = true; }
        if (!ch1) return;
        boolean pending = !trackQ.isEmpty();
        String tag = "[tick " + lastK + ", nominal +" + ((TRACK_START_MS + TRACK_PERIOD_MS * lastK) / 1000L) + " s]";
        if (first) {
            trackQ.addLast(new Step("TRACK", 147, new byte[] { 1 }, "GET_CLOCK(147) rev 1 [clock +12 s]", 0, 0));
            trackQ.addLast(new Step("TRACK", 11, new byte[0], "GET_CLOCK(11) [clock +12 s]", 0, 0));
        }
        if (pending && !first) skippedTicks += n; else { trackQ.addLast(afe("TRACK", 1, 1, tag)); skippedTicks += n - 1; }
        if (extras && !hasPendingExtras()) {
            trackQ.addLast(afe("TRACK", 2, 1, tag));
            trackQ.addLast(new Step("TRACK", 84, new byte[] { 1 }, "GET_BODY_LOCATION_AND_STATUS(84) rev 1 " + tag, 0, 0));
            trackQ.addLast(new Step("TRACK", 152, new byte[] { 1 }, "GET_GYRO_MODE_STATUS(152) rev 1 " + tag, 0, 0));
        }
    }

    private long prevCh1Set1 = 0L;

    private boolean hasPendingExtras() { for (Step s : trackQ) if (s.op == 84 || s.op == 152) return true; return false; }

    private void buildAfter() {
        afterQ.addLast(new Step("AFTER", 147, new byte[] { 1 }, "GET_CLOCK(147) rev 1 [clock after STOP]", 0, 0));
        for (int ch = 1; ch <= 6; ch++) afterQ.addLast(afe("AFTER", ch, 1, "[after STOP]"));
        afterQ.addLast(new Step("AFTER", 84, new byte[] { 1 }, "GET_BODY_LOCATION_AND_STATUS(84) rev 1 [after STOP]", 0, 0));
        afterQ.addLast(new Step("AFTER", 152, new byte[] { 1 }, "GET_GYRO_MODE_STATUS(152) rev 1 [after STOP]", 0, 0));
        afterQ.addLast(new Step("AFTER", 26, new byte[0], "GET_BATTERY_LEVEL(26) [after STOP]", 0, 0));
    }

    // ---------------------------------------------------------------- scheduling

    private void schedulePump(long ms) {
        if (done) return;
        try {
            if (pumpTask != null) io.cancel(pumpTask);
            final int g = ++pumpGen;
            pumpTask = new Runnable() { @Override public void run() { pump(g); } };
            io.later(pumpTask, Math.max(1L, ms));
        } catch (Throwable t) { finish("stopped", "scheduler failed (" + t + ")"); }
    }

    /** How long to wait before the next send is allowed: 1 s after an app control send seen, 1 s either side of one predicted, and while the app's write queue is busy. */
    private long guardWait(long now) {
        long w = 0L;
        long a = lastAppControlMs;
        if (a > 0L && a + GUARD_MS + PREDICT_SLACK_MS > now) w = a + GUARD_MS + PREDICT_SLACK_MS - now;      // the log line comes a few ms before the write: 100 ms of slack
        long[] ps = null;
        try { ps = io.scheduledAppSends(); } catch (Throwable ignored) { }
        if (ps != null) for (long p : ps) if (p > now - GUARD_MS - PREDICT_SLACK_MS && p < now + GUARD_MS + PREDICT_SLACK_MS) w = Math.max(w, p + GUARD_MS + PREDICT_SLACK_MS - now);
        try { if (io.appBusy()) w = Math.max(w, (long) BUSY_RETRY_MS); } catch (Throwable ignored) { }
        return w;
    }

    private synchronized void pump(int g) {
        try { pumpBody(g); } catch (Throwable t) { safeFinish("internal error in pump: " + t); }
    }

    private void pumpBody(int g) {
        if (g != pumpGen || done) return;
        pumpTask = null;
        long now = io.now();
        boolean running;
        try {
            if (!io.connected()) { finish("disconnected", "the strap link dropped"); return; }
            running = io.readingRunning();
            if (phase == P_RUN) {
                if (!running) { enterStopping(now); return; }
                if (io.readingStartMs() != readingStart) { finish("second reading", "another reading (or a 10-minute segment restart) started"); return; }
            } else if (phase == P_AFTER) {
                if (running) { finish("second reading", "another reading started during the AFTER set"); return; }
            } else { return; }
        } catch (Throwable t) { finish("stopped", "state unreadable (" + t + ")"); return; }
        if (inflight != null) return;        // one at a time: the reply or the timeout calls the pump again
        Step st = null; boolean fromTrack = false; long nextEvent = Long.MAX_VALUE;
        if (phase == P_RUN) {
            long due = tickDue(nextTick);
            if (now >= due) enqueueTicks(now);
            if (!trackQ.isEmpty()) { st = trackQ.peekFirst(); fromTrack = true; }
            else if (now >= t0 + GRID_START_MS && gridIdx < grid.size()) st = grid.get(gridIdx);
            else {
                nextEvent = tickDue(nextTick);
                if (now < t0 + GRID_START_MS && gridIdx < grid.size()) nextEvent = Math.min(nextEvent, t0 + GRID_START_MS);
            }
        } else {
            if (now - stopAckMs > AFTER_DELAY_MS + AFTER_GIVEUP_MS) { finish("reading stopped", "the AFTER set could not be finished within " + AFTER_GIVEUP_MS / 1000L + " s (the app stayed busy)"); return; }
            if (afterQ.isEmpty()) { finish("completed", "the AFTER set was sent"); return; }
            st = afterQ.peekFirst();
        }
        if (st == null) { schedulePump(nextEvent - now); return; }
        long wait = Math.max(readyAt - now, guardWait(now));
        if (wait > 0L) { schedulePump(wait); return; }
        dispatch(st, fromTrack);
    }

    private void dispatch(Step st, boolean fromTrack) {
        long now = io.now();
        if (fromTrack) trackQ.pollFirst(); else if (phase == P_RUN) gridIdx++; else afterQ.pollFirst();
        st.num = ++stepNo;
        all.add(st);
        if (!permitted(st.op, st.body)) { st.res = -3; schedulePump(1L); return; }      // a step outside the whitelist or with a non-GET body is never sent
        if (sentCount >= MAX_STEPS) { try { FrameMonitor.KeyLog k = FrameMonitor.keyLog; if (k != null) k.line("INREAD_CAP steps=" + MAX_STEPS + " at_s=" + (now - t0) / 1000L + ": the in-reading probe stops here (its file stays under the Full pull's 200,000-B limit)"); } catch (Throwable ignored) { } }      // 0.146.0 INREAD1HZ: FIX146 the cap is logged
        if (sentCount >= MAX_STEPS) { st.res = -3; finish("stopped", "step cap " + MAX_STEPS + " reached"); return; }
        st.sentMs = now; sentCount++; inflight = st; awaitOp = st.op;
        final int my = ++token;
        try {
            sending = true;
            try { io.send(st.op, st.body, "INREAD " + st.label); } finally { sending = false; }
            io.later(new Runnable() { @Override public void run() { onTimeout(my); } }, TIMEOUT_MS);
        } catch (Throwable t) {
            inflight = null; awaitOp = -1; sentCount--; st.res = -4; st.sentMs = 0L;
            boolean stopped = false, second = false;
            try { stopped = phase == P_RUN && !io.readingRunning(); second = phase == P_AFTER && io.readingRunning(); } catch (Throwable ignored) { }
            if (stopped) enterStopping(io.now());
            else if (second) finish("second reading", "another reading started before the next AFTER step");
            else finish("stopped", "send failed (" + t + ")");
        }
    }

    private synchronized void onTimeout(int which) {
        try { onTimeoutBody(which); } catch (Throwable t) { safeFinish("internal error in timeout: " + t); }
    }

    private void onTimeoutBody(int which) {
        if (which != token || done || inflight == null) return;
        Step st = inflight;
        if (st.res == -2) st.res = -1;
        inflight = null; awaitOp = -1;
        readyAt = io.now() + GAP_MS;
        if (phase == P_RUN || phase == P_AFTER) {
            silent++;
            if (silent >= MAX_SILENT) { finish("silent", MAX_SILENT + " steps in a row with no reply (no retry was made)"); return; }
            schedulePump(GAP_MS);
        }
    }

    static void onReply(int cmd, byte[] f) {
        InReadingProbe c = cur;
        if (c != null && !c.done && (cmd == 124 || cmd == c.awaitOp)) c.reply(cmd, f);
    }

    private synchronized void reply(int cmd, byte[] f) {
        try { replyBody(cmd, f); } catch (Throwable t) { safeFinish("internal error in reply: " + t); }
    }

    private void replyBody(int cmd, byte[] f) {
        if (done) return;
        if (cmd == 124) { on124(f); return; }
        Step st = inflight;
        if (st == null || cmd != st.op || f == null || f.length < 17 || st.res != -2) return;
        int recE = Math.max(13, f.length - 4);
        st.res = f[12] & 0xFF;
        st.replyMs = io.now();
        st.reply = java.util.Arrays.copyOfRange(f, 13, recE);
        if (st.op == 62 && st.reply.length >= 8) st.echoOk = OpcodeReadProbe.u32(st.reply, 0) == (long) st.ch && OpcodeReadProbe.u32(st.reply, 4) == (long) st.set;
        inflight = null; awaitOp = -1; token++;       // cancels the timeout of this step
        readyAt = st.replyMs + GAP_MS;
        if (phase == P_RUN && st.op == 62 && st.res == 1 && st.ch == 1 && st.set == 1 && st.echoOk && st.reply.length >= 12) {   // a 62 read that acts as a write would show here: stop at once
            long v = OpcodeReadProbe.u32(st.reply, 8);
            if (v == 0L && prevCh1Set1 > 0L) { finish("stopped", "62 ch 1 set 1 fell from " + prevCh1Set1 + " to 0: possible write, nothing more is sent"); return; }
            if (v > 0L) prevCh1Set1 = v;
        }
        if (phase == P_RUN || phase == P_AFTER) { silent = 0; schedulePump(GAP_MS); }
    }

    /** The strap's reply to a 124 command: after the app's STOP began it is the STOP reply (the AFTER set is due 3 s later); while the reading runs it is the app's own restart of the generation (noted, nothing changes). */
    private void on124(byte[] f) {
        int res = f != null && f.length > 12 ? f[12] & 0xFF : -1;
        long now = io.now();
        try {
            if (phase == P_RUN) {
                if (io.readingRunning()) {
                    if (io.readingStartMs() != readingStart) { finish("second reading", "another reading (or a 10-minute segment restart) started"); return; }
                    events.add(String.format(java.util.Locale.US, "+%.1f s: the app's own 124 reply, result %d (generation restarted by the app, not a STOP)", (now - t0) / 1000.0, res));
                    return;
                }
                enterStopping(now);
            }
        } catch (Throwable t) { finish("stopped", "state unreadable (" + t + ")"); return; }
        if (phase != P_STOPPING || stopAckMs != 0L) return;
        stopAckMs = now; stopAckRes = res;
        events.add(String.format(java.util.Locale.US, "+%.1f s: the strap's 124 STOP reply, result %d", (now - t0) / 1000.0, res));
        if (res != 1) { finish("reading stopped", "the 124 STOP reply had result " + res + " (not SUCCESS): the AFTER set was not sent"); return; }
        try {
            io.later(new Runnable() { @Override public void run() { startAfter(); } }, AFTER_DELAY_MS);
        } catch (Throwable t) { finish("stopped", "scheduler failed (" + t + ")"); }
    }

    private void enterStopping(long now) {
        if (phase != P_RUN) return;
        phase = P_STOPPING;
        stopDetectMs = now;
        pumpGen++;
        try { if (pumpTask != null) io.cancel(pumpTask); } catch (Throwable ignored) { }
        pumpTask = null;
        events.add(String.format(java.util.Locale.US, "+%.1f s: the app's STOP sequence began: the probe stopped sending (%d tracker and %d grid steps were not sent)", (now - t0) / 1000.0, trackQ.size(), grid.size() - gridIdx));
        try {
            io.later(new Runnable() { @Override public void run() { stopWait(); } }, STOP_ACK_WAIT_MS);
        } catch (Throwable t) { finish("stopped", "scheduler failed (" + t + ")"); }
    }

    private synchronized void stopWait() {
        try { stopWaitBody(); } catch (Throwable t) { safeFinish("internal error in stop wait: " + t); }
    }

    private void stopWaitBody() {
        if (done || phase != P_STOPPING || stopAckMs != 0L) return;
        finish("reading stopped", "no 124 STOP reply within " + STOP_ACK_WAIT_MS / 1000L + " s: the AFTER set was not sent");
    }

    private synchronized void startAfter() {
        try { startAfterBody(); } catch (Throwable t) { safeFinish("internal error before the AFTER set: " + t); }
    }

    private void startAfterBody() {
        if (done || phase != P_STOPPING) return;
        try {
            if (!io.connected()) { finish("disconnected", "the strap link dropped before the AFTER set"); return; }
            if (io.readingRunning()) { finish("second reading", "another reading started before the AFTER set"); return; }
        } catch (Throwable t) { finish("stopped", "state unreadable (" + t + ")"); return; }
        phase = P_AFTER; after = true; silent = 0;
        buildAfter();
        events.add(String.format(java.util.Locale.US, "+%.1f s: the AFTER set may start (3 s after the STOP reply, and not within 1 s of an app control send)", (io.now() - t0) / 1000.0));
        schedulePump(1L);
    }

    /** MainActivity: the strap link dropped. */
    static void onDisconnected() {
        InReadingProbe c = cur;
        if (c != null && !c.done) c.disconnected();
    }

    private synchronized void disconnected() { if (!done) finish("disconnected", "the strap link dropped"); }

    // ---------------------------------------------------------------- notes in reading_notes.csv

    /**
     * EcgPage.finishReading: opcode_probe_reading yes|no and opcode_probe_reading_steps N for the reading that started at startMs (page clock). "yes" when the newest probe started at this reading's START reply
     * (the reply came from 5 s before to 10 s after the page's start time). If the probe is still in its AFTER set, the two lines are written again when it ends (the newest line of a key wins).
     */
    static void writeNotes(java.io.File d, long startSec, long startMs) {
        if (d == null) return;
        InReadingProbe c = last;
        if (c != null && c.t0 - startMs >= -5000L && c.t0 - startMs <= 16000L) { c.registerNotes(d, startSec); return; }
        ReadingNotes.put(d, startSec, "opcode_probe_reading", "no");
        ReadingNotes.put(d, startSec, "opcode_probe_reading_steps", "0");
    }

    private synchronized void registerNotes(java.io.File d, long startSec) { noteDir = d; noteStartSec = startSec; putNotes(); }

    private void putNotes() {
        if (noteDir == null || noteStartSec < 0L) return;
        ReadingNotes.put(noteDir, noteStartSec, "opcode_probe_reading", "yes");
        ReadingNotes.put(noteDir, noteStartSec, "opcode_probe_reading_steps", String.valueOf(sentCount));
    }

    // ---------------------------------------------------------------- end and file

    private void safeFinish(String detail) { try { if (!done) finish("stopped", detail); } catch (Throwable ignored) { } }

    private void finish(String code, String detail) {
        if (done) return;
        done = true; phase = P_DONE;
        endCode = code; endDetail = detail;
        watching = false; after = false;
        endMs = io.now();
        try { if (pumpTask != null) io.cancel(pumpTask); } catch (Throwable ignored) { }
        pumpTask = null;
        if (inflight != null) { if (inflight.res == -2) inflight.res = -1; inflight = null; }
        awaitOp = -1;
        try { writeFile(); } catch (Throwable t) { lastSummary = "In-reading opcode probe ended; its file could not be written: " + t; }
        try { putNotes(); } catch (Throwable ignored) { }
        lastDone = true;
    }

    static String hex(byte[] b) {
        StringBuilder s = new StringBuilder();
        if (b != null) for (int i = 0; i < b.length; i++) { if (i > 0) s.append(' '); s.append(String.format("%02X", b[i] & 0xFF)); }
        return s.toString();
    }

    private String clockText(Step st) {
        if (st.reply == null || st.reply.length < 6) return "";
        long sec; int ticks;
        if (st.op == 147) { if (st.reply.length < 7) return ""; sec = OpcodeReadProbe.u32(st.reply, 1); ticks = (st.reply[5] & 0xFF) | ((st.reply[6] & 0xFF) << 8); }
        else if (st.op == 11) { sec = OpcodeReadProbe.u32(st.reply, 0); ticks = (int) (st.reply.length >= 8 ? OpcodeReadProbe.u32(st.reply, 4) : ((st.reply[4] & 0xFF) | ((st.reply[5] & 0xFF) << 8))); }      // 11: sec u32, then ticks u32 of 1/32768 s (ClockSet.strapMinusPhone reads it so)
        else return "";
        if (ticks < 0 || ticks > 32767) return "strap " + sec + " s + " + ticks + " ticks (out of range)";
        long ms = Math.round(ticks * 1000.0 / 32768.0);
        return String.format(java.util.Locale.US, "strap %d s + %d ticks (%d ms); strap minus phone at receipt %+d ms", sec, ticks, ms, sec * 1000L + ms - st.replyMs);
    }

    private void writeFile() throws java.io.IOException {
        java.util.Locale us = java.util.Locale.US;
        java.text.SimpleDateFormat df = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.UK);
        int track = 0, gridN = 0, afterN = 0, refused = 0, echoBad = 0;
        java.util.TreeMap<String, Integer> byRes = new java.util.TreeMap<String, Integer>();
        for (Step st : all) {
            if (st.res == -3) { refused++; continue; }
            if (st.res == -4 || st.sentMs == 0L) continue;
            if (st.phase.equals("TRACK")) track++; else if (st.phase.equals("GRID")) gridN++; else afterN++;
            String k = st.res >= 0 ? st.res + " " + OpcodeReadProbe.resName(st.res) : OpcodeReadProbe.resName(st.res);
            Integer n = byRes.get(k); byRes.put(k, n == null ? 1 : n + 1);
            if (st.op == 62 && !st.echoOk) echoBad++;
        }
        StringBuilder f = new StringBuilder();
        f.append("OPCODE READ DURING A READING ").append(VERSION).append(" (read-only GET opcodes 11, 26, 62, 84, 147, 152; nothing was written to the strap)\n");
        f.append("app version: ").append(appVersion).append('\n');
        f.append("armed: yes (the switch \"Read opcodes during the next reading (read-only)\" was ON at the strap's START reply and was switched OFF then)\n");
        f.append("started (phone): ").append(df.format(new java.util.Date(t0))).append(" = the strap's reply to the 124 START, phone epoch ms ").append(t0).append('\n');
        f.append("schedule: TRACK from +12 s, GRID from +22 s, AFTER 3 s after the 124 STOP reply; one command at a time, 250 ms after each reply, 3 s timeout, no retry, stop after 3 silent steps; no send within 1 s of an app control send\n");
        f.append("\nstep | phase | s since 124 START reply (0.1 s) | phone epoch ms at send | opcode | label | result | reply bytes (frame bytes 13..len-4) | detail\n");
        for (Step st : all) {
            if (st.res == -4 || (st.sentMs == 0L && st.res != -3)) continue;
            long sent = st.sentMs;
            String rel = sent == 0L ? "-" : String.format(us, "%.1f", (sent - t0) / 1000.0);
            String res = st.res >= 0 ? st.res + " " + OpcodeReadProbe.resName(st.res) : OpcodeReadProbe.resName(st.res);
            StringBuilder det = new StringBuilder();
            if (st.op == 62 && st.reply != null && st.reply.length >= 12)
                det.append(String.format(us, "ch %d set %d value %d (0x%08X)", OpcodeReadProbe.u32(st.reply, 0), OpcodeReadProbe.u32(st.reply, 4), OpcodeReadProbe.u32(st.reply, 8), OpcodeReadProbe.u32(st.reply, 8))).append(st.echoOk ? "" : " ECHO MISMATCH");
            String ct = clockText(st); if (ct.length() > 0) det.append(ct);
            if (st.res == -3) det.append("refused: outside the whitelist or not a GET body, never sent");
            if (st.res == -1 && stopDetectMs > 0L && st.sentMs <= stopDetectMs && st.sentMs + TIMEOUT_MS > stopDetectMs) det.append("still waiting for its reply when the app's STOP sequence began; none came");
            f.append(String.format(us, "%03d | %s | %s | %s | %d | %s | %s | %s | %s\n", st.num, st.phase, rel, sent == 0L ? "-" : String.valueOf(sent), st.op, st.label, res, hex(st.reply), det));
        }
        f.append("\nevents:\n");
        for (String e : events) f.append("  ").append(e).append('\n');
        f.append("\nfooter:\n");
        f.append("steps sent: ").append(sentCount).append(" (TRACK ").append(track).append(", GRID ").append(gridN).append(" of ").append(grid.size()).append(", AFTER ").append(afterN).append("); refused (never sent): ").append(refused).append('\n');
        f.append("results by code:");
        if (byRes.isEmpty()) f.append(" none"); else for (java.util.Map.Entry<String, Integer> e : byRes.entrySet()) f.append(' ').append(e.getKey()).append(' ').append(e.getValue()).append(';');
        f.append('\n');
        f.append("echo mismatches (62): ").append(echoBad).append('\n');
        f.append("tracker ticks not added because earlier tracker steps were still waiting: ").append(skippedTicks).append('\n');
        f.append("ended: ").append(endCode).append(" (").append(endDetail).append(") at +").append(String.format(us, "%.1f", (endMs - t0) / 1000.0)).append(" s\n");
        String text = f.toString();
        lastSummary = "In-reading opcode probe ended: " + endCode + " (" + endDetail + "); " + sentCount + " steps sent. File: " + FILE + " (in the Full pull).";
        if (dir != null) {
            java.io.FileWriter w = new java.io.FileWriter(new java.io.File(dir, FILE), false);
            try { w.write(text); } finally { w.close(); }
        }
    }
}
