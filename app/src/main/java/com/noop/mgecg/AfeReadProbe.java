package com.noop.mgecg;

// FILE VERSION 0.106.0 (2 Dec 2026): read-only probe of the strap's analog-front-end GET opcodes.
// Sends ONLY read opcodes, each with an empty body, one at a time, and records the COMMAND_RESPONSE
// (result byte + record bytes). Nothing is ever written to the strap. Confirmed by the official
// WHOOP app 5.479.1 decompile (opcode enum iv0/e.java):
//   26 GET_BATTERY_LEVEL  (positive control - we know this answers)
//   40 GET_LED_DRIVE      (optical/PPG front-end drive)
//   42 GET_TIA_GAIN       (transimpedance-amplifier gain; PPG side of the AFE)
//   44 GET_BIAS_OFFSET    (front-end bias offset)
// None of these is the ECG INA x PGA gain (chip registers 0x91/0x92, never exposed over BLE in the
// console route). This probe maps what the strap will actually answer; a GET opcode cannot change state.
// Pure Java (no Android types except java.io.File), so it can be tested off the phone against a fake strap.
public final class AfeReadProbe {

    interface Io { void send(int cmd, byte[] body, String name); void later(Runnable r, long ms); void cancel(Runnable r); }

    static final int GAP_MS = 300, TIMEOUT_MS = 3000;
    static final int[] OPS = { 26, 34, 40, 42, 44, 84, 98 };
    static final String[] NAMES = {
            "GET_BATTERY_LEVEL(26) [control]",
            "GET_DATA_RANGE(34)",
            "GET_LED_DRIVE(40)",
            "GET_TIA_GAIN(42)",
            "GET_BIAS_OFFSET(44)",
            "GET_BODY_LOCATION_AND_STATUS(84)",
            "GET_EXTENDED_BATTERY_INFO(98)"
    };

    static volatile boolean lastDone = false;
    static volatile String lastSummary = "No AFE read has run yet.";

    private static AfeReadProbe cur;
    static boolean active() { AfeReadProbe c = cur; return c != null && !c.done; }

    private final Io io;
    private final java.io.File dir;
    private int idx = -1;
    private int awaitCmd = -1;
    private boolean done = false;
    private Object timer;
    private final StringBuilder log = new StringBuilder();
    private final int[] resCode = new int[OPS.length];      // -2 = not sent, -1 = no response, else result byte
    private final String[] resHex = new String[OPS.length];
    private final String[] resAscii = new String[OPS.length];

    private AfeReadProbe(java.io.File dir, Io io) { this.dir = dir; this.io = io; for (int i = 0; i < OPS.length; i++) resCode[i] = -2; }

    static void start(java.io.File dir, Io io) {
        AfeReadProbe c = new AfeReadProbe(dir, io);
        cur = c;
        lastDone = false;
        lastSummary = "AFE read running...";
        c.next();
    }

    private synchronized void next() {
        idx++;
        if (idx >= OPS.length) { finish(); return; }
        final int cmd = OPS[idx];
        awaitCmd = cmd;
        final Object myTimer = new Object();
        timer = myTimer;
        io.send(cmd, new byte[0], "AFE_READ " + NAMES[idx]);
        io.later(new Runnable() { @Override public void run() { onTimeout(myTimer); } }, TIMEOUT_MS);
    }

    private synchronized void onTimeout(Object which) {
        if (which != timer || done) return;
        if (resCode[idx] == -2) { resCode[idx] = -1; resHex[idx] = ""; resAscii[idx] = ""; }
        awaitCmd = -1;
        io.later(new Runnable() { @Override public void run() { next(); } }, GAP_MS);
    }

    static void onReply(int cmd, byte[] f) {
        AfeReadProbe c = cur;
        if (c != null && !c.done) c.reply(cmd, f);
    }

    private synchronized void reply(int cmd, byte[] f) {
        if (done || cmd != awaitCmd || f == null || f.length < 13) return;
        int res = f[12] & 0xFF, recA = 13, recE = f.length - 4;
        if (recE < recA) recE = recA;
        resCode[idx] = res;
        resHex[idx] = hex(f, recA, recE);
        StringBuilder a = new StringBuilder();
        for (int i = recA; i < recE; i++) { int b = f[i] & 0xFF; a.append(b >= 32 && b <= 126 ? (char) b : '.'); }
        resAscii[idx] = a.toString();
        log.append("reply cmd ").append(cmd).append(" result ").append(res)
           .append(" bytes ").append(resHex[idx]).append('\n');
        awaitCmd = -1;
        timer = null;      // cancel the pending timeout for this step
        io.later(new Runnable() { @Override public void run() { next(); } }, GAP_MS);
    }

    private void finish() {
        done = true;
        StringBuilder s = new StringBuilder();
        s.append("AFE registers read over BLE (read-only; nothing was written).\n\n");
        for (int i = 0; i < OPS.length; i++) {
            s.append(NAMES[i]).append(":\n  ");
            if (resCode[i] == -2) s.append("not sent");
            else if (resCode[i] == -1) s.append("no response within 3 s");
            else {
                s.append("result ").append(resCode[i]).append(" (")
                 .append(resCode[i] == 1 ? "SUCCESS" : resCode[i] == 0 ? "FAILURE" : resCode[i] == 2 ? "PENDING" : resCode[i] == 3 ? "UNSUPPORTED" : "code " + resCode[i])
                 .append(")");
                if (resHex[i] != null && resHex[i].length() > 0) s.append("  bytes ").append(resHex[i]);
            }
            s.append('\n');
        }
        boolean ctrlOk = resCode[0] == 1;
        s.append('\n');
        s.append(ctrlOk
                ? "The battery control answered, so the probe path works; any UNSUPPORTED/no-response above is the strap refusing that opcode, not a broken probe.\n"
                : "The battery control did NOT answer cleanly - treat the whole run as inconclusive (link or timing), not as the strap refusing these opcodes.\n");
        s.append("Note: 40/42 are the PPG/front-end drive and gain; 44 is the front-end bias; 34/84/98 are data-range/body-location/battery. The ECG INA x PGA gain (chip 0x91/0x92) may not appear in any of these.\n");
        lastSummary = s.toString();
        lastDone = true;
        try {
            if (dir != null) {
                java.io.File out = new java.io.File(dir, "afe_read.txt");
                java.io.FileWriter w = new java.io.FileWriter(out, false);
                w.write(lastSummary);
                w.write("\nraw log:\n");
                w.write(log.toString());
                w.close();
            }
        } catch (Throwable ignored) { }
    }

    private static String hex(byte[] b, int from, int to) {
        StringBuilder s = new StringBuilder();
        for (int i = from; i < to && i < b.length; i++) { if (s.length() > 0) s.append(' '); s.append(String.format("%02X", b[i] & 0xFF)); }
        return s.toString();
    }
}
