package com.noop.mgecg;

import java.util.ArrayList;
import java.util.List;
import java.util.zip.CRC32;

/**
 * Strap frames against REAL ones held in the repository (mg_live_r16_126_sample.txt: a 29 Oct 2026 reading, command, strap reply and ECG seconds, live and stored).
 * Guards: the command builder (byte for byte against a frame the strap answered), the frame checks, and the 18-bit sample decoder.
 */
public final class ProtocolTest {
    private ProtocolTest() {}

    /** 0 when the frame is well formed: header CRC-16, declared length, body CRC-32. Otherwise a code naming the first fault. */
    static int frameFault(byte[] f) {
        if (f.length < 12 || (f[0] & 0xff) != 0xAA) return 1;
        int declared = (f[2] & 0xff) | ((f[3] & 0xff) << 8);
        if (declared != f.length - 8) return 2;
        int h = Protocol.crc16Modbus(f, 0, 6);
        if (((f[6] & 0xff) | ((f[7] & 0xff) << 8)) != h) return 3;
        CRC32 c = new CRC32(); c.update(f, 8, f.length - 12);
        if (c.getValue() != Protocol.u32le(f, f.length - 4)) return 4;
        return 0;
    }

    public static void main(String[] a) throws Exception {
        T.suite("ProtocolTest");
        List<String> all = T.lines("mg_live_r16_126_sample.txt");

        // 1. The start command of the sample (opcode 126 on), byte for byte; and the strap's reply is a well formed frame.
        String cmd = "AA 01 0C 00 00 01 E7 41 23 2F 7E 01 01 00 00 00 CD D1 DA 9F";
        String rsp = "AA 01 0C 00 01 00 27 11 24 B1 7E 2F 01 01 00 00 E7 2E DB 55";
        T.eq("labrador(0x23, 126, 1, seq 0x2F) = the frame the strap answered", cmd, Protocol.hex(Protocol.labrador(0x23, 126, 1, 0x2F)));
        T.ok("sample command frame lines are in the file", all.contains(cmd) && all.contains(rsp));
        T.eq("command frame is well formed", 0, frameFault(Protocol.hex(cmd)));
        T.eq("strap reply frame is well formed", 0, frameFault(Protocol.hex(rsp)));
        T.eq("puffinFrame and labrador agree for a one-byte arg", Protocol.hex(Protocol.labrador(0x23, 126, 1, 0x2F)),
                Protocol.hex(Protocol.puffinFrame(0x23, 126, new byte[]{1, 1}, 0x2F)));
        T.eq("CRC-16/MODBUS check value (123456789)", 0x4B37, Protocol.crc16Modbus("123456789".getBytes("US-ASCII"), 0, 9));

        // 2. Every command the builders can make is well formed (types, opcodes, arg lengths, sequence numbers).
        int bad = 0, n = 0;
        for (int type : new int[]{0x23, 0x25}) for (int op = 0; op < 256; op += 5) for (int arg : new int[]{0, 1, 2, 255}) for (int seq : new int[]{0, 1, 127, 255}) {
            bad += frameFault(Protocol.labrador(type, op, arg, seq)) != 0 ? 1 : 0; n++;
            bad += frameFault(Protocol.labradorU32(type, op, 0x12345678L * (arg + 1), seq)) != 0 ? 1 : 0; n++;
            bad += frameFault(Protocol.puffinFrame(type, op, new byte[]{1, (byte) arg, 7, 9, 11}, seq)) != 0 ? 1 : 0; n++;
        }
        T.eq("generated command frames malformed (of " + n + ")", 0, bad);
        T.ok("every command frame is 4-byte aligned in its inner part", ((Protocol.labrador(0x23, 126, 1, 1).length - 12) % 4) == 0
                && ((Protocol.labradorU32(0x23, 126, 5L, 1).length - 12) % 4) == 0);

        // 3. The ECG seconds of the sample: well formed, live = stored except byte 8 and the CRC, consecutive seconds, 500 samples, decoder.
        List<byte[]> live = new ArrayList<>(), stored = new ArrayList<>();
        for (String s : all) {
            boolean isLive = s.startsWith("LIVE"), isStored = s.startsWith("STORED");
            if (!isLive && !isStored) continue;
            String hex = s.substring(s.indexOf(':') + 1).trim();
            byte[] f = new byte[hex.length() / 2];
            for (int i = 0; i < f.length; i++) f[i] = (byte) Integer.parseInt(hex.substring(2 * i, 2 * i + 2), 16);
            (isLive ? live : stored).add(f);
        }
        T.eq("live seconds in the sample", 10, live.size());
        T.eq("stored seconds in the sample", 10, stored.size());
        long prev = -1;
        for (int i = 0; i < live.size(); i++) {
            byte[] f = live.get(i), g = stored.get(i);
            T.eq("live second " + i + " length", 1584, f.length);
            T.eq("live second " + i + " frame fault", 0, frameFault(f));
            T.eq("stored second " + i + " frame fault", 0, frameFault(g));
            T.eq("live second " + i + " type byte 8", 0x2B, f[8] & 0xff);
            T.eq("stored second " + i + " type byte 8", 0x2F, g[8] & 0xff);
            T.eq("layout byte 9 (16)", 0x10, f[9] & 0xff);
            T.eq("sample count (bytes 32-33)", 500, (f[32] & 0xff) | ((f[33] & 0xff) << 8));
            boolean same = true;
            for (int k = 0; k < f.length - 4; k++) if (k != 8 && f[k] != g[k]) same = false;
            T.ok("live and stored identical except byte 8 and the CRC, second " + i, same);
            long unix = Protocol.u32le(f, 15);
            T.ok("unix seconds step by 1 (second " + i + ")", prev < 0 || unix == prev + 1);
            prev = unix;
            T.ok("plausible date (2026)", unix > 1767225600L && unix < 1798761600L);
            // decoder against an independent one: bits 1:0 of byte 0, byte 1, byte 2 = signed 18-bit
            int contact = 0, mism = 0;
            for (int k = 0; k < 500; k++) {
                int o = 34 + 3 * k;
                int raw = ((f[o] & 3) << 16) | ((f[o + 1] & 0xff) << 8) | (f[o + 2] & 0xff);
                int want = (raw << 14) >> 14;
                if (EcgR16Analyzer.sample(f, k) != want) mism++;
                if (want < -131072 || want > 131071) mism++;
                contact += (f[o] >> 7) & 1;
            }
            T.eq("decoder mismatches in second " + i, 0, mism);
            T.eq("lead-on samples in second " + i, 500, contact);
        }
        System.exit(T.done());
    }
}
