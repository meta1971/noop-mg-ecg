package com.noop.mgecg;

// FILE VERSION 0.146.1 (19 Dec 2026): (NO62) off1461 / OFF1461: the WIN, NIGHT17 and STATE plans read opcode 62 and are off (MainActivity asks before it starts one; PACK = 151 only stays). The plans and the engine are unchanged.
// FILE VERSION 0.146.0 (18 Dec 2026): (PROBE62) NEW. A3 / B6 / B8: read-only front-end reads around the strap's SpO2 windows, once a night, for the battery pack and at wrist / charger
// events. The OpcodeReadProbe pattern: pure Java (no Android types), its own Io, one GET at a time, tested off the phone against a fake strap. Nothing is ever written to the strap.
//
// PLANS (bodies as OpcodeReadProbe / InReadingProbe send them, CMDV 18 Dec: 62 = [channel u32][setting u32][value u32 = 0], 45 / 45 fields echoed in the 5 Dec reading):
//   WIN      62 ch 2 / 4 / 5 x settings 13, 1, 9, 10, 11, 12, then the globals 21 and 24 on ch 1 = 20 reads (at T + 10 and T - 60 of a window: red / IR channel state in and out of it).
//   NIGHT17  reins P1: 62 ch 2 / 4 / 6 x settings 1, 9, 10, 11, 12 (15), 84 [01], 152 [01] = 17 (once, after the first pull with no state 2 after a night).
//   PACK     151 [01] GET_BATTERY_PACK_INFO (B6; never answered in its one unaligned send of 12 Sep). Its reply bytes 8-23 and any text are masked in the file.
//   STATE    62 ch 1-6 x settings 1, 13 (12), 34 (empty body, GET_DATA_RANGE) = 13 (B8: at wrist on / off, charger and battery-low events, + 5 s and + 65 s).
// SAFETY: hard whitelist 34 / 62 / 84 / 151 / 152 with GET bodies only (permitted()); one command in flight (reply or 3 s timeout), 250 ms after each reply, no retry, ends after 3 silent
// steps in a row; nothing while the app is busy (a reading, a pull, a capture, another probe: Io.busy()); 151 / 152 pass MainActivity's opcode guard only inside this probe's own send.
// FILE: probe62_<yyyyMMdd>.csv, one line per step as it ends (phone ms, strap s, trigger, plan, opcode, channel, setting, result, value, reply bytes, note). Key line PROBE62 at the end.
public final class WindowProbe {

    interface Io {
        /** Sends one GET frame through the app's own wrapper (queue, sequence number, opcode guard). Throws when the app side refuses (not connected, busy, not permitted). */
        void send(int cmd, byte[] body, String name);
        void later(Runnable r, long ms);
        void cancel(Runnable r);
        /** Phone epoch ms. */
        long now();
        /** The strap clock now in s (ClockSet), -1 when unknown. */
        long strapS();
        /** A reading, a pull, a capture or another probe runs: nothing may be sent. */
        boolean busy();
        /** Appends one line to the named file in the app's files folder (the header first when the file is new). */
        void append(String file, String header, String line);
        /** One app log line (the PROBE62 key line). */
        void log(String line);
    }

    static final String WIN = "WIN", NIGHT17 = "NIGHT17", PACK = "PACK", STATE = "STATE";
    static final String TOKEN = "PROBE62", LABEL = "[WINDOW PROBE]";
    static final String HEADER = "phone_ms,strap_s,trigger,plan,op,ch,set,result,value,reply,note";
    static final int GAP_MS = 250, TIMEOUT_MS = 3000, MAX_SILENT = 3;
    /** B8: the STATE plan runs twice after a wrist / charger / battery event. */
    static final long[] STATE_DELAYS_MS = { 5000L, 65000L };
    static final int[] WIN_CH = { 2, 4, 5 }, WIN_SET = { 13, 1, 9, 10, 11, 12 }, WIN_GLOBAL = { 21, 24 };
    static final int[] NIGHT_CH = { 2, 4, 6 }, NIGHT_SET = { 1, 9, 10, 11, 12 }, STATE_SET = { 1, 13 };
    /** Battery low for B8: event 3 battery below 15.0 % (u32 @1 of its inner bytes = % x 10). */
    static final int LOW_PCT10 = 150;

    static String fileName(long phoneMs) { return "probe62_" + new java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.UK).format(new java.util.Date(phoneMs)) + ".csv"; }

    /** The only opcodes this probe sends. */
    static boolean allows(int op) { switch (op) { case 34: case 62: case 84: case 151: case 152: return true; default: return false; } }

    /** The only bodies: GETs. 34 empty; 84 / 151 / 152 [01]; 62 = channel u32 (0-8), setting u32 (0-24), value u32 = 0. */
    static boolean permitted(int op, byte[] b) {
        if (b == null || !allows(op)) return false;
        switch (op) {
            case 34: return b.length == 0;
            case 84: case 151: case 152: return b.length == 1 && b[0] == 1;
            case 62:
                if (b.length != 12) return false;
                for (int i = 8; i < 12; i++) if (b[i] != 0) return false;
                return u32(b, 0) <= 8L && u32(b, 4) <= 24L;
            default: return false;
        }
    }

    /** For MainActivity's opcode guard: exactly the two GETs at or above 146 that this probe sends, only inside its own send. */
    static volatile boolean sending = false;
    static boolean passesGuard(int op) { return (op == 151 || op == 152) && sending && active(); }

    static byte[] afeBody(int ch, int set) {
        byte[] b = new byte[12];
        for (int i = 0; i < 4; i++) { b[i] = (byte) (ch >>> (8 * i)); b[4 + i] = (byte) (set >>> (8 * i)); }
        return b;
    }

    static long u32(byte[] b, int o) { return (b[o] & 0xFFL) | ((b[o + 1] & 0xFFL) << 8) | ((b[o + 2] & 0xFFL) << 16) | ((b[o + 3] & 0xFFL) << 24); }

    static final class Step {
        final int op, ch, set; final byte[] body; final String label;
        int res = -2; byte[] reply; long sentMs, sentStrapS = -1L; boolean echoOk = true;
        Step(int op, byte[] body, String label, int ch, int set) { this.op = op; this.body = body; this.label = label; this.ch = ch; this.set = set; }
    }

    private static Step afe(int ch, int set) { return new Step(62, afeBody(ch, set), "GET_AFE_PARAMETERS(62) ch " + ch + " set " + set, ch, set); }

    // 0.146.1 NO62 begin
    /** 0.146.1 (A970): the plans that read opcode 62 are off (SendGate refuses 62 on every path); PACK (151 only) stays. */
    static final String OFF1461 = "off since 0.146.1: opcode 62 reads are not sent (A970)";
    static boolean off1461(String planName) { return WIN.equals(planName) || NIGHT17.equals(planName) || STATE.equals(planName); }
    // 0.146.1 NO62 end
    /** The steps of a plan (empty for an unknown name). */
    static java.util.List<Step> plan(String name) {
        java.util.List<Step> s = new java.util.ArrayList<Step>();
        if (WIN.equals(name)) {
            for (int ch : WIN_CH) for (int set : WIN_SET) s.add(afe(ch, set));
            for (int set : WIN_GLOBAL) s.add(afe(1, set));
        } else if (NIGHT17.equals(name)) {
            for (int ch : NIGHT_CH) for (int set : NIGHT_SET) s.add(afe(ch, set));
            s.add(new Step(84, new byte[] { 1 }, "GET_BODY_LOCATION_AND_STATUS(84) rev 1", 0, 0));
            s.add(new Step(152, new byte[] { 1 }, "GET_GYRO_MODE_STATUS(152) rev 1", 0, 0));
        } else if (PACK.equals(name)) {
            s.add(new Step(151, new byte[] { 1 }, "GET_BATTERY_PACK_INFO(151) rev 1 [reply masked]", 0, 0));
        } else if (STATE.equals(name)) {
            for (int ch = 1; ch <= 6; ch++) for (int set : STATE_SET) s.add(afe(ch, set));
            s.add(new Step(34, new byte[0], "GET_DATA_RANGE(34)", 0, 0));
        }
        return s;
    }

    private static volatile WindowProbe cur;
    static volatile String lastSummary = "No window probe has run yet.";
    static boolean active() { WindowProbe c = cur; return c != null && !c.done; }

    private final Io io;
    private final String planName, trigger;
    private final java.util.List<Step> steps;
    private int idx = -1, token = 0, silent = 0, sent = 0;
    private volatile int awaitOp = -1;
    private volatile boolean done = false;
    private String endWhy = "";

    private WindowProbe(Io io, String planName, String trigger) { this.io = io; this.planName = planName; this.trigger = clean(trigger); this.steps = plan(planName); }

    static String clean(String s) { return s == null || s.isEmpty() ? "-" : s.replace(',', ';').replace(' ', '_').replace('\n', '_'); }

    /** Starts plan planName (WIN / NIGHT17 / PACK / STATE); trigger names why (T+10, T-60, NIGHT, WRIST_ON+5 ...). Returns "" when started, else why it did not start. */
    static synchronized String start(Io io, String planName, String trigger) {
        if (BuildConfig.COPY_H) return "copy H uses no strap";      // copy H never touches a strap
        if (io == null) return "no app link";
        if (active()) return "a window probe is already running";
        if (plan(planName).isEmpty()) return "unknown plan " + planName;
        try { if (io.busy()) return "the app is busy (a reading, a pull, a capture or another probe)"; } catch (Throwable t) { return "state unreadable (" + t + ")"; }
        WindowProbe c = new WindowProbe(io, planName, trigger);
        cur = c;
        lastSummary = "Window probe " + planName + " running...";
        c.next();
        return "";
    }

    private synchronized void next() {
        if (done) return;
        idx++;
        if (idx >= steps.size()) { finish("completed"); return; }
        final Step st = steps.get(idx);
        if (!permitted(st.op, st.body)) { st.res = -3; row(st, "refused: not a whitelisted GET"); later(new Runnable() { @Override public void run() { next(); } }, 1L); return; }
        boolean busy;
        try { busy = io.busy(); } catch (Throwable t) { busy = true; }
        if (busy) { st.res = -4; row(st, "not sent: the app became busy"); finish("busy"); return; }
        st.sentMs = io.now();
        try { st.sentStrapS = io.strapS(); } catch (Throwable ignored) { }
        awaitOp = st.op;
        final int my = ++token;
        try {
            sending = true;
            try { io.send(st.op, st.body, "WINDOW_PROBE " + st.label + " " + LABEL); } finally { sending = false; }
            sent++;
            io.later(new Runnable() { @Override public void run() { onTimeout(my); } }, TIMEOUT_MS);
        } catch (Throwable t) {
            st.res = -4; awaitOp = -1; row(st, "send failed: " + clean(String.valueOf(t)));
            finish("send failed");
        }
    }

    private void later(Runnable r, long ms) { try { io.later(r, ms); } catch (Throwable t) { finish("scheduler failed"); } }

    private synchronized void onTimeout(int which) {
        if (which != token || done || idx < 0 || idx >= steps.size()) return;
        Step st = steps.get(idx);
        if (st.res == -2) st.res = -1;
        awaitOp = -1; token++;
        row(st, "no reply");
        silent++;
        if (silent >= MAX_SILENT) { finish(MAX_SILENT + " silent steps"); return; }
        later(new Runnable() { @Override public void run() { next(); } }, GAP_MS);
    }

    /** MainActivity: every command reply (type 0x24) with its opcode and the whole frame. */
    static void onReply(int cmd, byte[] f) {
        WindowProbe c = cur;
        if (c != null && !c.done && cmd == c.awaitOp) c.reply(cmd, f);
    }

    private synchronized void reply(int cmd, byte[] f) {
        if (done || cmd != awaitOp || f == null || f.length < 17 || idx < 0 || idx >= steps.size()) return;
        Step st = steps.get(idx);
        if (st.res != -2) return;
        st.res = f[12] & 0xFF;
        st.reply = java.util.Arrays.copyOfRange(f, 13, Math.max(13, f.length - 4));
        if (st.op == 62 && st.reply.length >= 8) st.echoOk = u32(st.reply, 0) == st.ch && u32(st.reply, 4) == st.set;
        awaitOp = -1; token++; silent = 0;
        row(st, st.op == 62 && !st.echoOk ? "echo mismatch" : st.op == 151 ? "masked" : "");
        later(new Runnable() { @Override public void run() { next(); } }, GAP_MS);
    }

    /** MainActivity: the strap link dropped. */
    static void onDisconnected() { WindowProbe c = cur; if (c != null && !c.done) c.dropped(); }
    private synchronized void dropped() { if (!done) finish("disconnected"); }

    /** The reply bytes as written to the file: 151 masks bytes 8-23 and every run of 3 or more printable characters (a pack name or serial is never written). */
    static String replyText(int op, byte[] r) {
        if (r == null) return "";
        boolean[] mask = new boolean[r.length];
        if (op == 151) {
            for (int i = 8; i < Math.min(24, r.length); i++) mask[i] = true;
            int i = 0;
            while (i < r.length) { int j = i; while (j < r.length && r[j] >= 0x20 && r[j] <= 0x7E) j++; if (j - i >= 3) for (int k = i; k < j; k++) mask[k] = true; i = Math.max(j, i + 1); }
        }
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < r.length; i++) s.append(mask[i] ? "**" : String.format("%02X", r[i] & 0xFF));
        return s.toString();
    }

    /** One csv line of a finished step. */
    static String csvLine(Step st, String trigger, String planName, String note) {
        String value = st.op == 62 && st.reply != null && st.reply.length >= 12 && st.echoOk ? String.valueOf(u32(st.reply, 8)) : "";
        return st.sentMs + "," + st.sentStrapS + "," + trigger + "," + planName + "," + st.op + "," + (st.op == 62 ? String.valueOf(st.ch) : "") + "," + (st.op == 62 ? String.valueOf(st.set) : "")
                + "," + st.res + "," + value + "," + replyText(st.op, st.reply) + "," + clean(note);
    }

    private void row(Step st, String note) {
        try { io.append(fileName(st.sentMs > 0L ? st.sentMs : io.now()), HEADER, csvLine(st, trigger, planName, note)); } catch (Throwable ignored) { }
    }

    private void finish(String why) {
        if (done) return;
        done = true; endWhy = why; awaitOp = -1; token++;
        int ok = 0, fail = 0, none = 0, other = 0;
        for (Step st : steps) { if (st.res == 1) ok++; else if (st.res == 0) fail++; else if (st.res == -1) none++; else if (st.res != -2) other++; }
        String line = TOKEN + " plan=" + planName + " trigger=" + trigger + " steps=" + steps.size() + " sent=" + sent + " ok=" + ok + " fail=" + fail + " no_reply=" + none + " other=" + other + " end=" + clean(why);
        lastSummary = line;
        try { io.log(line); } catch (Throwable ignored) { }
    }

    // ---------------------------------------------------------------- B8: which strap events call for a STATE read
    private static volatile int lastPct10 = -1;

    /** The trigger name for a strap event (payload from frame byte 11: 00 | ts u32 | sub u16 | inner length u16 | inner), or null: 9 WRIST_ON, 10 WRIST_OFF, 7 CHARGE_ON, 8 CHARGE_OFF,
     *  117 CHARGER_<state>, 3 BATTERY_LOW when the battery falls below 15 % (once per crossing). MainActivity starts STATE at + 5 s and + 65 s (STATE_DELAYS_MS) with trigger + "+5" / "+65". */
    static String stateTrigger(int id, byte[] payload) {
        switch (id) {
            case 9: return "WRIST_ON";
            case 10: return "WRIST_OFF";
            case 7: return "CHARGE_ON";
            case 8: return "CHARGE_OFF";
            case 117: { byte[] in = inner(payload); return in.length >= 2 ? "CHARGER_" + (in[1] & 0xFF) : "CHARGER"; }
            case 3: {
                byte[] in = inner(payload); if (in.length < 5) return null;
                int pct10 = (int) u32(in, 1), prev = lastPct10; lastPct10 = pct10;
                return pct10 < LOW_PCT10 && (prev < 0 || prev >= LOW_PCT10) ? "BATTERY_LOW" : null;
            }
            default: return null;
        }
    }

    static byte[] inner(byte[] p) {
        if (p == null || p.length < 9) return new byte[0];
        int n = Math.min((p[7] & 0xFF) | ((p[8] & 0xFF) << 8), p.length - 9);
        return java.util.Arrays.copyOfRange(p, 9, 9 + Math.max(0, n));
    }

    /** Tests: forget the battery level seen. */
    static void resetEvents() { lastPct10 = -1; }
}
