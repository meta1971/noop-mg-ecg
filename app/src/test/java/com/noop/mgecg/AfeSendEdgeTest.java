package com.noop.mgecg;

// FILE VERSION 0.147.0 (19 Dec 2026): (FIXD EDGES) NEW. Edges the 166f58f suites left open (audit_tests 3.1 items 6 and 12): AfeApply (LED steps 6 / 7, the 3-frame minimum, the
// green-off test's second and third bytes, the Result defaults, a 0 mA applied current, an offset that is not a whole step, u32 of a time stamp with the top bit set, the row note's
// clock, 'longest run' at 1 bad frame, the not-applying and green-off sentences) and SendGate (an 11-byte strap frame is a strap frame, 10 bytes is not; opOf of a non-frame is -1;
// the custom-frame refusal names byte 10 as the opcode). Synthetic records only.

import java.util.ArrayList;
import java.util.List;
import java.util.TimeZone;

public final class AfeSendEdgeTest {
    private AfeSendEdgeTest() {}

    public static void main(String[] args) throws Exception {
        T.suite("AfeSendEdgeTest");
        afe();
        gate();
        System.exit(T.done());
    }

    static byte[] r18(long idx, long ts, int step, int oa, int ob) { byte[] f = AfeApplyTest.r18(0, step, oa, ob); AfeApplyTest.put32(f, 11, idx); AfeApplyTest.put32(f, 15, ts); return f; }
    static byte[] r20(long idx, long ts, int curr, int oa, int ob) { byte[] f = AfeApplyTest.r20(0, curr, oa, ob); AfeApplyTest.put32(f, 11, idx); AfeApplyTest.put32(f, 15, ts); return f; }

    static void afe() {
        T.eq("LED step 6 -> 11.50 mA", 1150, AfeApply.ledCurrent(6));
        T.eq("LED step 7 -> 14.00 mA", 1400, AfeApply.ledCurrent(7));
        T.eq("LED steps 8 / 9 / 10", "1750/2200/2750", AfeApply.ledCurrent(8) + "/" + AfeApply.ledCurrent(9) + "/" + AfeApply.ledCurrent(10));
        T.eq("MIN_FRAMES 3, RUN_FLAG 3", "3/3", AfeApply.MIN_FRAMES + "/" + AfeApply.RUN_FLAG);
        AfeApply.Result d = new AfeApply.Result();
        T.eq("Result defaults: -1 for every requested / applied value, NOT_ENOUGH", "-1 -1 -1 -1 -1 -1 0", d.reqI + " " + d.appI + " " + d.reqOA + " " + d.appOA + " " + d.reqOB + " " + d.appOB + " " + d.verdict);
        T.eq("pair of the defaults", "green ? / ? mA, offset A ?/?, B ?/?", d.pair());
        // u32 with the top bit set (record index and time)
        long idx = 0xF1DEBC90L, ts = 0x9ABCDEF0L;
        List<byte[]> two = new ArrayList<>();
        for (int k = 0; k < 2; k++) { two.add(r18(idx + k, ts + k, 7, 1, 2)); two.add(r20(idx + k, ts + k, 1400, 800, 1600)); }
        AfeApply.Result r2 = AfeApply.check(two);
        T.eq("2 joined frames: NOT_ENOUGH (fewer than 3)", AfeApply.NOT_ENOUGH, r2.verdict);
        T.eq("2 joined frames: n 2", 2, r2.n);
        T.eq("newestTs = u32 @15 of the newest R20 (top bit set)", ts + 1, r2.newestTs);
        T.eq("step 7 asked and used: pair", "green 14.0 / 14.0 mA, offset A 1/1, B 2/2", r2.pair());
        List<byte[]> three = new ArrayList<>(two); three.add(r18(idx + 2, ts + 2, 7, 1, 2)); three.add(r20(idx + 2, ts + 2, 1400, 800, 1600));
        AfeApply.Result r3 = AfeApply.check(three);
        T.eq("3 joined frames, all matching: OK", AfeApply.OK, r3.verdict);
        T.eq("3 joined frames: newest time", ts + 2, r3.newestTs);
        // applied current 0 and an offset that is not a whole step
        List<byte[]> z = new ArrayList<>();
        for (int k = 0; k < 4; k++) { z.add(r18(100 + k, 1797000000L + k, 6, 2, 1)); z.add(r20(100 + k, 1797000000L + k, k == 2 ? 0 : 1150, k == 2 ? 400 : 1600, 800)); }
        AfeApply.Result rz = AfeApply.check(z);
        T.eq("one bad frame (0 mA, offset 400): 1 bad, longest run 1, OK", "1/1/" + AfeApply.OK, rz.bad + "/" + rz.longestRun + "/" + rz.verdict);
        T.eq("the bad frame shown: applied 0 mA (0.0, not ?), offset A not a whole step (-1)", "green 11.5 / 0.0 mA, offset A 2/?, B 1/1", rz.pair());
        T.eq("appOA = -1 when the offset is not a whole 8-uA step", -1, rz.appOA);
        TimeZone keep = TimeZone.getDefault();
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
            String note = AfeApply.rowNote(rz, 1797000000L);
            T.ok("row note: the reading's clock (d MMM HH:mm)", note.contains(" Newest reading 11 Dec 14:40: "));
            T.ok("row note: '1 of 4 s did not match (longest run 1 s)'", note.contains("1 of 4 s did not match (longest run 1 s); "));
            T.ok("row note: OK has no 'kept other settings' sentence", !note.contains("kept other settings"));
            T.ok("row note: no green-off sentence without green-off frames", !note.contains("Green LED off"));
            T.ok("row note: start 0 -> '?'", AfeApply.rowNote(rz, 0).contains(" Newest reading ?: "));
            String ok = AfeApply.rowNote(r3, 1797000000L);
            T.ok("row note: 0 bad -> no 'longest run'", ok.contains("0 of 3 s did not match; ") && !ok.contains("longest run"));
            List<byte[]> bad = new ArrayList<>();
            for (int k = 0; k < 5; k++) { bad.add(r18(200 + k, 1797000100L + k, 11, 2, 1)); bad.add(r20(200 + k, 1797000100L + k, 1150, 0, 800)); }
            byte[] dark = r20(299, 1797000199L, 3350, 1600, 800); dark[26] = 0; bad.add(dark);
            AfeApply.Result rb = AfeApply.check(bad);
            T.eq("5 bad in a row: NOT_APPLYING, run 5", AfeApply.NOT_APPLYING + "/5", rb.verdict + "/" + rb.longestRun);
            T.eq("a green-off frame without its R18 still counts as green-off", 1, rb.greenOff);
            String nb = AfeApply.rowNote(rb, 1797000100L);
            T.ok("row note: NOT_APPLYING sentence", nb.contains(" The chip kept other settings than the strap asked for, 3 s or more in a row."));
            T.ok("row note: green-off sentence with 1 frame", nb.contains(" Green LED off in 1 s (a dark, ambient-only request)."));
            T.ok("row note of 2 frames: NOT_ENOUGH words", AfeApply.rowNote(r2, 1797000000L).contains("only 2 s of optical records to check."));
        } finally { TimeZone.setDefault(keep); }
        // green-off needs all three bytes
        byte[] g = AfeApplyTest.r20(0, 3350, 1600, 800);
        g[26] = 0; g[1292] = 5; g[1714] = 5; T.ok("greenOff: 26 = 0, 1292 and 1714 > 0", AfeApply.greenOff(g));
        g[1292] = 0; T.ok("greenOff: false when 1292 = 0", !AfeApply.greenOff(g));
        g[1292] = 5; g[1714] = 0; T.ok("greenOff: false when 1714 = 0", !AfeApply.greenOff(g));
        g[1714] = (byte) 200; g[1292] = (byte) 200; T.ok("greenOff: bytes over 127 are > 0", AfeApply.greenOff(g));
        g[26] = 1; T.ok("greenOff: false with green samples", !AfeApply.greenOff(g));
        g[26] = 0; g[1292] = 1; g[1714] = 1; T.ok("greenOff: 1 in bytes 1292 and 1714 is > 0", AfeApply.greenOff(g));
        List<byte[]> ob = new ArrayList<>();
        for (int k = 0; k < 3; k++) { ob.add(r18(300 + k, 1797000300L + k, 11, 2, 1)); ob.add(r20(300 + k, 1797000300L + k, 3350, 1600, 400)); }
        AfeApply.Result rob = AfeApply.check(ob);
        T.eq("appOB = -1 when offset B is not a whole 8-uA step (400)", -1, rob.appOB);
        TimeZone keep2 = TimeZone.getDefault();
        try { TimeZone.setDefault(TimeZone.getTimeZone("UTC")); T.ok("row note: start 1 is a time (1 Jan 00:00), only 0 is '?'", AfeApply.rowNote(rob, 1L).contains(" Newest reading 1 Jan 00:00: ")); }
        finally { TimeZone.setDefault(keep2); }
        AfeApply.Result na = new AfeApply.Result(); na.verdict = AfeApply.NOT_APPLYING;
        T.eq("rowValue of null / OK / NOT_APPLYING / NOT_ENOUGH", "not checked yet/yes/NO/not enough frames", AfeApply.rowValue(null) + "/" + AfeApply.rowValue(r3) + "/" + AfeApply.rowValue(na) + "/" + AfeApply.rowValue(r2));
        T.eq("u32 LE of F1 DE BC 9A", 0x9ABCDEF1L, AfeApply.u32(new byte[] { (byte) 0xF1, (byte) 0xDE, (byte) 0xBC, (byte) 0x9A }, 0));
    }

    static void gate() {
        byte[] f11 = new byte[11]; f11[0] = (byte) 0xAA; f11[1] = 1; f11[8] = 0x23; f11[10] = 26;
        T.ok("SendGate: an 11-byte AA 01 frame is a strap frame", SendGate.isStrapFrame(f11));
        T.eq("SendGate: opOf the 11-byte frame = byte 10", 26, SendGate.opOf(f11));
        byte[] f10 = new byte[10]; f10[0] = (byte) 0xAA; f10[1] = 1;
        T.ok("SendGate: 10 bytes is not", !SendGate.isStrapFrame(f10));
        T.eq("SendGate: opOf of a non-frame = -1", -1, SendGate.opOf(f10));
        T.eq("SendGate: opOf null = -1", -1, SendGate.opOf(null));
        T.ok("SendGate: AA 02 is not a strap frame", !SendGate.isStrapFrame(new byte[] { (byte) 0xAA, 2, 0, 0, 0, 0, 0, 0, 0x23, 0, 26 }));
        T.ok("SendGate: allowsFrame on the 11-byte command frame of an allowed opcode", SendGate.allowsFrame(f11, false));
        byte[] custom = new byte[16]; custom[0] = (byte) 0xAA; custom[1] = 1; custom[8] = 0x24; custom[10] = 26; custom[11] = 99;
        T.eq("SendGate: a custom frame type is named, the opcode is byte 10", "SENDGATE refused op=26 name=X [frame type 36]", SendGate.refuseLine(custom, "X"));
        T.eq("SendGate: a non-frame's refusal has op -1", "SENDGATE refused op=-1 name=Y", SendGate.refuseLine(f10, "Y"));
        T.eq("SendGate: a refused command frame: its opcode", "SENDGATE refused op=62 name=", SendGate.refuseLine(new byte[] { (byte) 0xAA, 1, 0, 0, 0, 0, 0, 0, 0x23, 0, 62 }, null));
        T.ok("SendGate: out-of-range opcodes refused", !SendGate.allows(-1, true) && !SendGate.allows(256, true));
    }
}
