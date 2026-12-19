package com.noop.mgecg;

// FILE VERSION 0.146.1 (19 Dec 2026): (NO62) allows(62) follows SendGate (refused since 0.146.1, A970): the 62 steps are skipped (not sent), not logged as strap silence.
// FILE VERSION 0.111.0 (4 Dec 2026): read-only opcode probe, the second step after AfeReadProbe (0.106.0). Pure Java (no Android types except java.io.File), tested off the phone against a fake strap.
//
// WHY: the 0.106.0 probe sent EMPTY bodies and only opcodes named in the official app's enum. NOOP's firmware-derived command matrix (docs/PROTOCOL_COMMANDS.md, WHOOP 5/MG fw 50.42.1.0) lists
// supported MG opcodes that the app's enum does not name: 62 GET_AFE_PARAMETERS (MAX86176 front end, which also carries the ECG channel), 152 gyro mode status, 147 GET_CLOCK (high-number clock,
// revision 1). It also says 84 and 141 need a revision byte (an empty body gets a revision failure, which is what the 0.106.0 reply 01 00 00 00 00 00 00 looked like).
// This probe sends ONLY GET / read opcodes with the documented bodies, one at a time, and records result + reply bytes. Nothing is written to the strap.
//
// Sent (20 single reads, then 132 + 5 reads of opcode 62):
//   26 GET_BATTERY_LEVEL (control, empty body)       11 GET_CLOCK (the old clock the app already uses; sent before AND after 147 to bracket it)
//   147 GET_CLOCK rev 1 [01]  -> [rev][u32 s][u16 ticks 1/32768]    1 LINK_VALID                152 gyro mode status [01]
//   84 GET_BODY_LOCATION_AND_STATUS [01]             141 GET_ADVERTISING_NAME [01] (name masked in the file)     67 GET_ALARM_TIME [01]
//   67 twice ([01] and the app's gen5 [04 01]); 2, 76, 80 with two bodies each, and 40, 42, 44, 98 with body [01] (addendum 587.4 PT1 / PT2: NOOP lists 2, 76, 80 as unsupported on the MG and the first probe sent 40/42/44/98 with empty bodies; a result other than 3 is a finding)
//   62 GET_AFE_PARAMETERS: body = channel u32, setting u32, value u32 (0); channels 1-6 x settings 1-5, 7-24 (not 6, 22) = 132 reads, then 5 reads NOOP says must fail (0/6/22 settings, channel 0 / 7).
// Never sent: any SET, toggle, trim, reboot, firmware, certificate, pairing or write opcode. MainActivity's wrapper refuses every opcode outside allows(); the opcode guard lets only 147 and 152 through
// (they are >= 146, which the guard blocks) and only while this probe runs.
public final class OpcodeReadProbe {

    interface Io { void send(int cmd, byte[] body, String name); void later(Runnable r, long ms); void cancel(Runnable r); }

    static final String FILE = "opcode_probe.txt";
    static final int GAP_MS = 250, TIMEOUT_MS = 3000, MAX_SILENT = 8;

    /** The only opcodes this probe sends. */
    static boolean allows(int op) {
        if (op == 62 && !SendGate.allows(62, false)) return false;      // 0.146.1 NO62: 62 is refused by SendGate, so its steps are skipped here, not sent and counted as silence (review N2)
        switch (op) { case 1: case 2: case 11: case 26: case 40: case 42: case 44: case 62: case 67: case 76: case 80: case 84: case 98: case 141: case 147: case 152: return true; default: return false; }
    }
    /** For MainActivity.isForbiddenOpcode: exactly the two GET opcodes at or above 146, only inside the probe's own send (the flag is set around io.send), never from the console boxes. */
    static volatile boolean sending = false;
    static boolean passesGuard(int op) { return (op == 147 || op == 152) && sending && active(); }

    static final class Step {
        final int op; final byte[] body; final String label; final String kind; final int ch, set;
        int res = -2; byte[] reply; long sentMs, replyMs; boolean echoOk = true;
        Step(int op, byte[] body, String label, String kind, int ch, int set) { this.op = op; this.body = body; this.label = label; this.kind = kind; this.ch = ch; this.set = set; }
    }

    static final int[] AFE_SETTINGS = { 1, 2, 3, 4, 5, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 23, 24 };

    static byte[] afeBody(int ch, int set) {
        byte[] b = new byte[12];
        for (int i = 0; i < 4; i++) { b[i] = (byte) (ch >>> (8 * i)); b[4 + i] = (byte) (set >>> (8 * i)); }
        return b;
    }

    static java.util.List<Step> plan() {
        java.util.List<Step> s = new java.util.ArrayList<Step>();
        s.add(new Step(26, new byte[0], "GET_BATTERY_LEVEL(26) [control]", "ctl", 0, 0));
        s.add(new Step(11, new byte[] { 0 }, "GET_CLOCK(11) [old clock, before 147]", "clk", 0, 0));
        s.add(new Step(147, new byte[] { 1 }, "GET_CLOCK(147) rev 1", "clk", 0, 0));
        s.add(new Step(11, new byte[] { 0 }, "GET_CLOCK(11) [old clock, after 147]", "clk", 0, 0));
        s.add(new Step(1, new byte[0], "LINK_VALID(1)", "rd", 0, 0));
        s.add(new Step(152, new byte[] { 1 }, "GET_GYRO_MODE_STATUS(152) rev 1", "rd", 0, 0));
        s.add(new Step(84, new byte[] { 1 }, "GET_BODY_LOCATION_AND_STATUS(84) rev 1", "rd", 0, 0));
        s.add(new Step(141, new byte[] { 1 }, "GET_ADVERTISING_NAME(141) rev 1 [name masked]", "name", 0, 0));
        s.add(new Step(67, new byte[] { 1 }, "GET_ALARM_TIME(67) [01] (NOOP form)", "rd", 0, 0));
        s.add(new Step(67, new byte[] { 4, 1 }, "GET_ALARM_TIME(67) [04 01] (the app's own gen5 slot form)", "rd", 0, 0));
        for (int ch = 1; ch <= 6; ch++)
            for (int k = 0; k < AFE_SETTINGS.length; k++)
                s.add(new Step(62, afeBody(ch, AFE_SETTINGS[k]), "GET_AFE_PARAMETERS(62) ch " + ch + " set " + AFE_SETTINGS[k], "afe", ch, AFE_SETTINGS[k]));
        int[][] neg = { { 1, 0 }, { 1, 6 }, { 1, 22 }, { 0, 1 }, { 7, 1 } };
        for (int[] n : neg) s.add(new Step(62, afeBody(n[0], n[1]), "GET_AFE_PARAMETERS(62) ch " + n[0] + " set " + n[1] + " [NOOP: must fail]", "neg", n[0], n[1]));
        // PT1 / PT2 (addendum 587.4): the U-listed GETs with the bodies the first probe never sent
        s.add(new Step(2, new byte[0], "GET_MAX_PROTOCOL_VERSION(2) empty [NOOP: unsupported on MG]", "u", 0, 0));
        s.add(new Step(2, new byte[] { 1 }, "GET_MAX_PROTOCOL_VERSION(2) [01]", "u", 0, 0));
        s.add(new Step(76, new byte[] { 0 }, "GET_ADVERTISING_NAME_HARVARD(76) [00] [NOOP: unsupported on MG]", "mask", 0, 0));
        s.add(new Step(76, new byte[] { 1 }, "GET_ADVERTISING_NAME_HARVARD(76) [01]", "mask", 0, 0));
        s.add(new Step(80, new byte[] { 0 }, "GET_ALL_HAPTICS_PATTERN(80) [00] [NOOP: unsupported on MG]", "u", 0, 0));
        s.add(new Step(80, new byte[] { 1 }, "GET_ALL_HAPTICS_PATTERN(80) [01]", "u", 0, 0));
        s.add(new Step(40, new byte[] { 1 }, "GET_LED_DRIVE(40) [01] (rev38oh: empty body = 3)", "u", 0, 0));
        s.add(new Step(42, new byte[] { 1 }, "GET_TIA_GAIN(42) [01] (rev38oh: empty body = 3)", "u", 0, 0));
        s.add(new Step(44, new byte[] { 1 }, "GET_BIAS_OFFSET(44) [01] (rev38oh: empty body = 3)", "u", 0, 0));
        s.add(new Step(98, new byte[] { 1 }, "GET_EXTENDED_BATTERY_INFO(98) [01] (rev38oh: empty body = 3)", "u", 0, 0));
        return s;
    }

    static volatile boolean lastDone = false;
    static volatile String lastSummary = "No opcode probe has run yet.";

    private static volatile OpcodeReadProbe cur;
    static boolean active() { OpcodeReadProbe c = cur; return c != null && !c.done; }

    private final Io io;
    private final java.io.File dir;
    private final java.util.List<Step> steps = plan();
    private int idx = -1, token = 0, silent = 0;
    private int awaitCmd = -1;
    private volatile boolean done = false, finished = false;
    private String stopWhy = "", note = "";
    private final StringBuilder log = new StringBuilder();
    private long t0;

    private OpcodeReadProbe(java.io.File dir, Io io) { this.dir = dir; this.io = io; }

    static void start(java.io.File dir, Io io) {
        OpcodeReadProbe c = new OpcodeReadProbe(dir, io);
        cur = c;
        lastDone = false;
        lastSummary = "Opcode probe running...";
        c.t0 = System.currentTimeMillis();
        c.next();
    }

    private synchronized void next() {
        if (done) return;
        idx++;
        if (idx >= steps.size()) { finish(); return; }
        final Step st = steps.get(idx);
        if (!allows(st.op)) { st.res = -3; io.later(new Runnable() { @Override public void run() { next(); } }, 1L); return; }
        awaitCmd = st.op;
        final int myToken = ++token;
        st.sentMs = System.currentTimeMillis();
        try {
            sending = true;
            try { io.send(st.op, st.body, "OPCODE_READ " + st.label); } finally { sending = false; }
            io.later(new Runnable() { @Override public void run() { onTimeout(myToken); } }, TIMEOUT_MS);
        } catch (Throwable t) {
            // a send that throws must neither crash the app nor leave active() true (the 147 / 152 guard window)
            st.res = -4; awaitCmd = -1; stopWhy = "stopped: send failed (" + t + ")";
            finish();
        }
    }

    private synchronized void onTimeout(int which) {
        if (which != token || done) return;
        Step st = steps.get(idx);
        if (st.res == -2) st.res = -1;
        awaitCmd = -1;
        if (!st.kind.equals("u") && !st.kind.equals("mask") && !st.kind.equals("neg")) silent++;     // the opcodes NOOP lists as unsupported are expected to stay silent: they must not end the run
        if (silent >= MAX_SILENT) {
            if (steps.get(0).res == 1 && st.kind.equals("afe")) {
                // the control answered but opcode 62 stays silent (gated?): skip the rest of the grid, keep the later steps
                while (idx + 1 < steps.size() && steps.get(idx + 1).kind.equals("afe")) idx++;
                note = "opcode 62: " + MAX_SILENT + " silent GETs in a row, the rest of the grid was not sent (the battery control answered)";
                silent = 0;
            } else { stopWhy = "stopped after " + MAX_SILENT + " steps in a row with no reply (if the battery control answered, this is a result for that opcode, not a link fault)"; finish(); return; }
        }
        try { io.later(new Runnable() { @Override public void run() { next(); } }, GAP_MS); } catch (Throwable t) { stopWhy = "stopped: scheduler failed (" + t + ")"; finish(); }
    }

    static void onReply(int cmd, byte[] f) {
        OpcodeReadProbe c = cur;
        if (c != null && !c.done) c.reply(cmd, f);
    }

    private synchronized void reply(int cmd, byte[] f) {
        if (done || cmd != awaitCmd || f == null || f.length < 17 || idx < 0 || idx >= steps.size()) return;
        Step st = steps.get(idx);
        if (st.res != -2) return;
        int recA = 13, recE = f.length - 4;
        if (recE < recA) recE = recA;
        st.res = f[12] & 0xFF;
        st.replyMs = System.currentTimeMillis();
        st.reply = java.util.Arrays.copyOfRange(f, recA, recE);
        if (st.op == 62 && st.reply.length >= 8) {
            long a = u32(st.reply, 0), b = u32(st.reply, 4);
            st.echoOk = (a == (long) st.ch && b == (long) st.set);
        }
        silent = 0;
        awaitCmd = -1;
        token++;      // cancels the pending timeout of this step
        log.append(String.format("%03d cmd %d result %d bytes %s\n", idx, st.op, st.res, bodyText(st)));
        try { io.later(new Runnable() { @Override public void run() { next(); } }, GAP_MS); } catch (Throwable t) { stopWhy = "stopped: scheduler failed (" + t + ")"; finish(); }
    }

    static String resName(int r) { return r == 1 ? "SUCCESS" : r == 0 ? "FAILURE" : r == 2 ? "PENDING" : r == 3 ? "UNSUPPORTED" : r == -1 ? "NO REPLY" : r == -2 ? "not sent" : r == -3 ? "refused" : r == -4 ? "send failed" : "code " + r; }

    static long u32(byte[] b, int o) { return (b[o] & 0xFFL) | ((b[o + 1] & 0xFFL) << 8) | ((b[o + 2] & 0xFFL) << 16) | ((b[o + 3] & 0xFFL) << 24); }

    private String bodyText(Step st) {
        if (st.reply == null) return "";
        if (st.kind.equals("mask")) return "<masked, " + st.reply.length + " bytes>";
        if (st.kind.equals("name")) {
            int n = Math.min(3, st.reply.length);
            return hex(st.reply, 0, n) + " <name masked, " + st.reply.length + " bytes>";
        }
        return hex(st.reply, 0, st.reply.length);
    }

    private String clockText(Step st) {
        if (st.reply == null || st.reply.length < 7) return "";
        if (st.op == 147) {
            long sec = u32(st.reply, 1);
            int ticks = (st.reply[5] & 0xFF) | ((st.reply[6] & 0xFF) << 8);
            long ms = Math.round(ticks * 1000.0 / 32768.0);
            long phone = st.replyMs;
            return String.format("rev %d, strap %d s + %d ticks (%d ms); strap minus phone at receipt %+d ms",
                    st.reply[0] & 0xFF, sec, ticks, ms, sec * 1000L + ms - phone);
        }
        return "";
    }

    private void finish() {
        if (finished) return;
        finished = true;
        done = true;
        try { finishInner(); } catch (Throwable t) { lastSummary = "Opcode probe finished with an error in its report: " + t; }
        lastDone = true;
    }

    private void finishInner() {
        int ok = 0, fail = 0, uns = 0, none = 0, pend = 0, other = 0, echoBad = 0, sent = 0;
        StringBuilder grid = new StringBuilder();
        StringBuilder file = new StringBuilder();
        file.append("OPCODE READ PROBE 0.111.0 (read-only; nothing was written to the strap)\n");
        file.append("started ").append(new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.UK).format(new java.util.Date(t0))).append(" (phone), ")
            .append((System.currentTimeMillis() - t0) / 1000L).append(" s\n");
        if (stopWhy.length() > 0) file.append("NOTE: ").append(stopWhy).append('\n');
        if (note.length() > 0) file.append("NOTE: ").append(note).append('\n');
        file.append("\nstep | opcode | label | result | reply bytes (frame bytes 13..len-4)\n");
        int echoAll = 0, r1All = 0;
        for (Step q : steps) if (q.kind.equals("afe") && q.res == 1) { r1All++; if (!q.echoOk) echoAll++; }
        final boolean echoRule = echoAll * 2 <= r1All;      // if most result-1 replies differ, the echo layout assumption is wrong: keep them as reads
        for (int i = 0; i < steps.size(); i++) {
            Step st = steps.get(i);
            if (st.res != -2 && st.res != -3) sent++;
            file.append(String.format("%03d | %d | %s | %d %s | %s", i, st.op, st.label, st.res, resName(st.res), bodyText(st)));
            String ct = clockText(st); if (ct.length() > 0) file.append(" | ").append(ct);
            if (st.op == 62 && st.reply != null && st.reply.length >= 12) file.append(String.format(" | ch %d set %d value %d (0x%08X)%s", u32(st.reply, 0), u32(st.reply, 4), u32(st.reply, 8), u32(st.reply, 8), st.echoOk ? "" : " ECHO MISMATCH"));
            file.append('\n');
            if (st.kind.equals("afe")) {
                if (st.res == 1 && !st.echoOk && echoRule) { other++; }       // a result 1 whose echoed channel / setting differ is not counted as a read
                else if (st.res == 1) { ok++; if (st.reply != null && st.reply.length >= 12) grid.append(String.format("c%d s%d=%X  ", st.ch, st.set, u32(st.reply, 8))); }
                else if (st.res == 0) fail++;
                else if (st.res == 3) uns++;
                else if (st.res == 2) pend++;
                else if (st.res == -1) none++;
                else other++;
                if (!st.echoOk) echoBad++;
            }
        }
        file.append("\n62 grid (132 reads): SUCCESS ").append(ok).append(", FAILURE ").append(fail).append(", UNSUPPORTED ").append(uns).append(", PENDING ").append(pend)
            .append(", no reply ").append(none).append(", other (incl. result 1 with echo mismatch, and steps not sent) ").append(other).append(", echo mismatches ").append(echoBad).append(echoRule ? "" : " (echo rule off: most replies differ)").append('\n');
        file.append("62 successes (channel, setting = value hex): ").append(grid.length() == 0 ? "none" : grid.toString()).append('\n');
        file.append("\nraw log:\n").append(log);
        // short text for the dialog
        StringBuilder s = new StringBuilder();
        s.append("Read-only opcode probe (nothing written). ").append(sent).append(" sent");
        if (stopWhy.length() > 0) s.append("; ").append(stopWhy);
        if (note.length() > 0) s.append("; ").append(note);
        s.append(".\n\n");
        boolean ctl = steps.get(0).res == 1;
        for (int i = 0; i < steps.size(); i++) {
            Step st = steps.get(i);
            if (st.kind.equals("afe") || st.kind.equals("neg")) continue;
            s.append(st.op).append(" ").append(resName(st.res));
            if (st.res >= 0 && st.reply != null) { String bt = bodyText(st); if (bt.length() > 40) bt = bt.substring(0, 40) + "..."; if (bt.length() > 0) s.append("  ").append(bt); }
            String ct = clockText(st); if (ct.length() > 0) s.append("\n   ").append(ct);
            s.append('\n');
        }
        s.append("\n62 AFE: ").append(ok).append(" ok, ").append(fail).append(" fail, ").append(uns).append(" unsupported, ").append(none).append(" no reply of 132");
        if (ok > 0) { String g = grid.toString(); if (g.length() > 300) g = g.substring(0, 300) + "..."; s.append("\n").append(g); }
        s.append("\n\n").append(ctl ? "The battery control answered, so the path works." : "The battery control did NOT answer: treat the run as inconclusive (link or timing).");
        s.append("\nFull table: opcode_probe.txt (in the Full pull).");
        lastSummary = s.toString();
        try {
            if (dir != null) {
                java.io.FileWriter w = new java.io.FileWriter(new java.io.File(dir, FILE), false);
                w.write(file.toString());
                w.close();
            }
        } catch (Throwable ignored) { }
        lastDone = true;
    }

    private static String hex(byte[] b, int from, int to) {
        StringBuilder s = new StringBuilder();
        for (int i = from; i < to && i < b.length; i++) { if (s.length() > 0) s.append(' '); s.append(String.format("%02X", b[i] & 0xFF)); }
        return s.toString();
    }
}
