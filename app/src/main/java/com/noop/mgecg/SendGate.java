package com.noop.mgecg;

// FILE VERSION 0.146.1 (19 Dec 2026): (NO62) opcode 62 (GET_AFE_PARAMETERS) leaves the allow-list: refused on every path (A970: on 19 Dec 04:15, as on 5 Dec, GET 62 reads were the last thing sent before strap A's sensor chip stopped taking its settings; Restart strap cleared it on 6 Dec).
// FILE VERSION 0.146.0 (18 Dec 2026): (SENDGATE) NEW. F1: the one allow-list every strap command passes, whatever path builds it. Pure Java (no Android), tested off the phone.
//
// WHY: until 0.145.0 the app had a DENY list (MainActivity.isForbiddenOpcode) that left 14, 15, 33, 48, 61, 103, 119 and 120 open, and 17 direct writers that skipped it (CMDV 18 Dec).
// From 0.146.0 an opcode goes out only when it is on the list below (the opcodes of the app's own live send paths, CMDV call-site census of 0.145.0). Everything else is refused, every custom
// frame type included. MainActivity asks allows() / allowsFrame() at its one choke point and before each direct write, and logs refuseLine() when the answer is no.
// The guarded four: 29 (REBOOT_STRAP) only on the user-confirmed restart path (StrapRestart.passesGuard), 147 / 151 / 152 only inside a read probe's own send (the probes' passesGuard).
// Command frame layout (the puffin / labrador builders, MainActivity.buildManualFrame, the client hello): AA 01 | len u16 | 00 01 | crc16 u16 | type @8 | seq @9 | opcode @10 | body ... | crc32.
public final class SendGate {
    private SendGate() {}

    /** The command frame type (byte 8 of every frame the app writes to the strap). */
    static final int TYPE_COMMAND = 0x23;

    /** Allowed on every path: the opcodes of the app's live send paths (CMDV 18 Dec, code call sites of 0.145.0). */
    // was: static final int[] ALLOWED = { 1, 2, 3, 10, 11, 19, 20, 22, 23, 26, 34, 40, 42, 44, 62, 66, 67, 69, 76, 80, 81, 82, 84, 98, 106,      // 0.146.1 NO62 (was)
    static final int[] ALLOWED = { 1, 2, 3, 10, 11, 19, 20, 22, 23, 26, 34, 40, 42, 44, 66, 67, 69, 76, 80, 81, 82, 84, 98, 106,      // 0.146.1 NO62: 62 out (A970)
            115, 116, 117, 118, 121, 123, 124, 125, 126, 127, 128, 139, 141, 145 };
    /** Allowed only when the caller says the send comes from its guarded path: 29 (the user-confirmed restart), 147 / 151 / 152 (a read probe's own send). */
    static final int[] GUARDED = { 29, 147, 151, 152 };

    private static final boolean[] OPEN = new boolean[256], GUARD = new boolean[256];
    static {
        for (int op : ALLOWED) OPEN[op] = true;
        for (int op : GUARDED) GUARD[op] = true;
    }

    /** True when opcode op may be sent; guardedPath = the send comes from the restart path (29) or from inside a read probe's own send (147 / 151 / 152). */
    public static boolean allows(int op, boolean guardedPath) {
        if (op < 0 || op > 255) return false;
        if (OPEN[op]) return true;
        return guardedPath && GUARD[op];
    }

    /** True when the frame f may be written. A strap frame (AA 01 header, at least 11 bytes) must be a command frame (type 0x23 at byte 8) whose opcode (byte 10) allows() passes:
     *  any other type (a custom frame) is refused. DELTA (BLE N5): bytes that are not a strap frame are refused too (fail closed: every one of the 17 writers builds an AA 01
     *  frame of 16 B or more, review-delta 4). null: false (nothing to send). */
    public static boolean allowsFrame(byte[] f, boolean guardedPath) {
        if (f == null) return false;
        if (!isStrapFrame(f)) return false;
        if ((f[8] & 0xFF) != TYPE_COMMAND) return false;
        return allows(f[10] & 0xFF, guardedPath);
    }

    /** A strap frame: AA 01 header and room for type, sequence and opcode. */
    static boolean isStrapFrame(byte[] f) { return f != null && f.length >= 11 && (f[0] & 0xFF) == 0xAA && f[1] == 1; }

    /** The opcode of a strap frame (byte 10), or -1. */
    static int opOf(byte[] f) { return isStrapFrame(f) ? f[10] & 0xFF : -1; }

    /** The log line of a refusal (key line token SENDGATE). */
    public static String refuseLine(int op, String name) { return "SENDGATE refused op=" + op + " name=" + (name == null ? "" : name); }

    /** The same for a frame: a custom frame type is named in the line. */
    static String refuseLine(byte[] f, String name) {
        if (isStrapFrame(f) && (f[8] & 0xFF) != TYPE_COMMAND) return refuseLine(f[10] & 0xFF, (name == null ? "" : name) + " [frame type " + (f[8] & 0xFF) + "]");
        return refuseLine(opOf(f), name);
    }
}
