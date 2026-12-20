package com.noop.mgecg;

// FILE VERSION 0.147.0 (19 Dec 2026): (FIXD R18) NEW. R18Codec behaviour (audit_tests 3.1 item 2 / 5 item 7: 43 of 50 mutants survived, no test called scan / scanFile / csv /
// skinC / skinOk / packAttached / rawActive): the field readers, every column of the exported r18 CSV, and the history-file frame scanner (AA 01 sync, length, CRC32 span and tail,
// frames across scanFile's buffer edge, the select hook). Synthetic bytes only.

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.zip.CRC32;

public final class R18CodecTest {
    private R18CodecTest() {}

    static void put16(byte[] f, int o, int v) { f[o] = (byte) v; f[o + 1] = (byte) (v >> 8); }
    static void put32(byte[] f, int o, long v) { for (int k = 0; k < 4; k++) f[o + k] = (byte) (v >>> (8 * k)); }

    /** A frame of tot bytes: AA 01, length tot - 8 at 2-3, bytes 4-7 = 0x55 0x66 0x77 0x88 (so a reader of the wrong header byte sees a different length), body from fill, CRC32 of
     *  bytes 8 .. tot - 4 in the last 4 bytes (little end first). */
    static byte[] frame(int tot, byte[] body) {
        byte[] f = new byte[tot];
        if (body != null) System.arraycopy(body, 0, f, 0, Math.min(body.length, tot));
        f[0] = (byte) 0xAA; f[1] = 1; put16(f, 2, tot - 8); f[4] = 0x55; f[5] = 0x66; f[6] = 0x77; f[7] = (byte) 0x88;
        CRC32 c = new CRC32(); c.update(f, 8, tot - 12); put32(f, tot - 4, c.getValue());
        return f;
    }

    /** An R18 record with a distinct value in every field the CSV reads. */
    static byte[] r18(long ts, int seed) {
        byte[] f = new byte[124];
        for (int i = 10; i < 120; i++) f[i] = (byte) (31 * i + 7 * seed);       // background: every byte distinct from its neighbours
        f[8] = 47; f[9] = 18;
        f[10] = (byte) 0x82;                     // flags: bit 7 set (25 Hz, raw not active), bit 1 set (battery pack)
        put32(f, 11, 123456 + seed);             // record index
        put32(f, 15, ts);
        put16(f, 19, 16384);                     // sub-second 0.5
        f[21] = 9;
        f[22] = (byte) 61;                       // hr
        f[23] = 3;                               // 3 R-R words
        put16(f, 24, 1001); put16(f, 26, 998); put16(f, 28, 1003); put16(f, 30, 777);
        f[32] = (byte) 128; f[33] = 0x11; f[34] = 42; f[35] = (byte) 0x5D;      // b35: bits 6:5 = 2
        f[36] = 77; f[37] = 66;
        f[38] = 58; f[39] = 59;
        f[40] = (byte) 250;
        put32(f, 41, Float.floatToIntBits(0.0123f)); put32(f, 45, Float.floatToIntBits(-0.25f)); put32(f, 49, Float.floatToIntBits(0.5f)); put32(f, 53, Float.floatToIntBits(0.875f));
        put16(f, 57, 4321); put16(f, 59, 1234);
        f[63] = 1;                               // walk
        put16(f, 69, 312); put16(f, 71, -15);    // therm 31.2, -1.5
        put16(f, 73, 3412);                      // skin 34.12
        put16(f, 75, 0x1A2B); put16(f, 77, 0x0C01); put16(f, 79, 0x0C02);
        f[81] = (byte) 0xE6;                     // onwrist 2, wake_q 1, state 2, hi 3
        f[82] = 97;
        f[105] = 5; f[106] = 6; f[107] = 7; f[108] = (byte) 200; f[109] = 9;
        put32(f, 113, Float.floatToIntBits(1.5f));
        return frame(124, f);
    }

    public static void main(String[] args) throws Exception {
        T.suite("R18CodecTest");
        readers();
        csv();
        scan();
        scanFile();
        System.exit(T.done());
    }

    static void readers() {
        byte[] f = r18(1797000000L, 1);
        T.ok("isR18: 124 B, type 47, layout 18", R18Codec.isR18(f) && !R18Codec.isR18(Arrays.copyOf(f, 123)) && !R18Codec.isR18(null));
        T.eq("ts = u32 @15", 1797000000L, R18Codec.ts(f));
        T.eq("hr = byte 22", 61, R18Codec.hr(f));
        T.eq("state = byte 81 bits 4-5", 2, R18Codec.state(f));
        T.eq("skinC = i16 @73 / 100", 34.12, R18Codec.skinC(f));
        T.ok("skinOk with a skin value", R18Codec.skinOk(f));
        byte[] g = f.clone(); put16(g, 73, -5000); g[75] = 0; g[72] = 0;
        T.ok("skinOk false at -5000 (unavailable)", !R18Codec.skinOk(g));
        T.eq("skinC -50.0 at -5000", -50.0, R18Codec.skinC(g));
        byte[] h = f.clone(); put16(h, 73, 0xEC78); h[74] = (byte) 0xEC; h[75] = 0x13;      // -5000 in 73-74, another byte at 75
        T.ok("skinOk reads 73-74 only (byte 75 is not the skin)", !R18Codec.skinOk(h));
        byte[] k = f.clone(); put16(k, 73, 2999); put16(k, 74, -5000);                         // 73 = 0xB7, 74-75 = -5000 (a reader one byte off sees -5000)
        T.ok("skinOk at a value whose bytes 74-75 read -5000", R18Codec.skinOk(k) && R18Codec.skinC(k) == (short) ((k[73] & 0xff) | ((k[74] & 0xff) << 8)) / 100.0);
        T.eq("activityName 0", "none", R18Codec.activityName(0));
        T.eq("activityName 1", "walk", R18Codec.activityName(1));
        T.eq("activityName 2", "run", R18Codec.activityName(2));
        T.eq("activityName 3", "code3", R18Codec.activityName(3));
        T.ok("rawActive: byte 10 bit 7 set = 25 Hz = not active", !R18Codec.rawActive(f));
        byte[] r = f.clone(); r[10] = 0x02; r[11] = (byte) 0x80;
        T.ok("rawActive: byte 10 bit 7 clear = active (byte 11 not read)", R18Codec.rawActive(r));
        byte[] r2 = f.clone(); r2[10] = (byte) 0x80; r2[11] = 0;
        T.ok("rawActive false with bit 7 of byte 10, whatever byte 11 is", !R18Codec.rawActive(r2));
        T.ok("packAttached: byte 10 bit 1", R18Codec.packAttached(f));
        byte[] p = f.clone(); p[10] = (byte) 0x80; p[11] = 0x02;
        T.ok("packAttached false without bit 1 of byte 10", !R18Codec.packAttached(p));
        T.eq("steps = u16 @57", 4321, R18Codec.steps(f));
        T.eq("hrAlt2 / hrAlt3 = bytes 38 / 39", "58/59", R18Codec.hrAlt2(f) + "/" + R18Codec.hrAlt3(f));
        T.eq("b32", 128, R18Codec.b32(f));
        T.eq("rr: 3 words, the 4th 0", "1001.0 998.0 1003.0 0.0", R18Codec.rr(f, 0) + " " + R18Codec.rr(f, 1) + " " + R18Codec.rr(f, 2) + " " + R18Codec.rr(f, 3));
        byte[] w = f.clone(); w[23] = 9;
        T.eq("rr: a count over 4 reads 4 words", 777.0, R18Codec.rr(w, 3));
        T.eq("f32 @41", 0.0123f, R18Codec.f32(f, 41));
        T.eq("i16 negative", -15, R18Codec.i16(f, 71));
        T.eq("u32 of 0xF1DEBC9A", 0xF1DEBC9AL, R18Codec.u32(new byte[] { (byte) 0x9A, (byte) 0xBC, (byte) 0xDE, (byte) 0xF1 }, 0));
        byte[] s = f.clone(); s[78] = 0x0B; s[80] = 0x07;
        T.ok("spo2Window: low nibbles of 78 and 80 in 1-11", R18Codec.spo2Window(s) && !R18Codec.spo2Window(f));
    }

    static void csv() {
        byte[] f = r18(1797000000L, 1);
        String[] head = R18Codec.HEADER.split(","), got = R18Codec.csv(f).split(",", -1);
        T.eq("csv: one column per header name", head.length, got.length);
        Object[][] want = {
            { "ts", "1797000000" }, { "sub_s", "0.5000" }, { "rec_idx", "123457" }, { "raw_active", "0" }, { "hr", "61" }, { "rr_n", "3" },
            { "rr1_ms", "1001.0" }, { "rr2_ms", "998.0" }, { "rr3_ms", "1003.0" }, { "rr4_ms", "0.0" }, { "alt_hr", "66" }, { "b33", "17" }, { "b36", "77" },
            { "dyn_g", "0.0123" }, { "grav_x", "-0.2500" }, { "grav_y", "0.5000" }, { "grav_z", "0.8750" }, { "steps", "4321" }, { "step_interval", "1234" }, { "activity", "1" },
            { "therm1_c", "31.2" }, { "therm2_c", "-1.5" }, { "skin_c", "34.12" }, { "w75", String.valueOf(0x1A2B) }, { "onwrist", "2" }, { "wake_q", "1" }, { "state", "2" },
            { "b81_hi", "3" }, { "b82", "97" }, { "spo2_window", "0" }, { "b35_state", "2" }, { "b34", "42" }, { "b40", "250" }, { "b105", "5" },
            { "opt106", "6" }, { "opt107", "7" }, { "opt108", "200" }, { "opt109", "9" }, { "f113", "1.5000" }, { "b32", "128" }, { "hr38", "58" }, { "hr39", "59" },
            { "flags10", "130" }, { "optical_hz", "25" }, { "w77", String.valueOf(0x0C01) }, { "w79", String.valueOf(0x0C02) }, { "activity_name", "walk" }, { "skin_ok", "1" },
        };
        T.eq("csv: every header column has a check", head.length, want.length);
        for (int i = 0; i < Math.min(head.length, want.length); i++) {
            T.eq("csv column " + i + " is " + want[i][0], want[i][0], head[i]);
            T.eq("csv column " + want[i][0], want[i][1], i < got.length ? got[i] : "(none)");
        }
        byte[] g = f.clone(); g[10] = 0x00; put16(g, 73, -5000); g[23] = 0; g[78] = 0x0B; g[80] = 0x07; g[63] = 2;
        String[] x = R18Codec.csv(g).split(",", -1);
        T.eq("csv: raw active 1, 50 Hz", "1|50", x[3] + "|" + x[43]);
        T.eq("csv: no skin = empty skin_c and skin_ok 0", "|0", x[22] + "|" + x[47]);
        T.eq("csv: rr_n 0 and four 0.0 words", "0 0.0 0.0 0.0 0.0", x[5] + " " + x[6] + " " + x[7] + " " + x[8] + " " + x[9]);
        T.eq("csv: SpO2 window 1, activity run", "1|run", x[29] + "|" + x[46]);
    }

    static byte[] concat(List<byte[]> parts) { int n = 0; for (byte[] p : parts) n += p.length; byte[] d = new byte[n]; int o = 0; for (byte[] p : parts) { System.arraycopy(p, 0, d, o, p.length); o += p.length; } return d; }

    static List<byte[]> scanAll(byte[] d) { final List<byte[]> out = new ArrayList<>(); R18Codec.scan(d, new R18Codec.Visitor() { @Override public void frame(byte[] f) { out.add(f); } }); return out; }

    static void scan() {
        byte[] a = r18(1797000000L, 1), b = r18(1797000001L, 2), c = r18(1797000002L, 3);
        byte[] small = frame(16, new byte[] { 0, 0, 0, 0, 0, 0, 0, 0, 1, 2, 3, 4 });      // len 8: the shortest frame the scanner takes
        byte[] bad = r18(1797000003L, 4); bad[50] ^= 1;                                     // CRC no longer matches
        byte[] wrongSync = r18(1797000004L, 5); wrongSync[1] = 2;                           // AA 02: not a frame (its CRC is still right)
        byte[] shortLen = frame(16, null); put16(shortLen, 2, 7);                           // length 7: refused
        List<byte[]> parts = new ArrayList<>();
        parts.add(new byte[] { 1, (byte) 0xAA, 3 }); parts.add(a); parts.add(new byte[] { (byte) 0xAA }); parts.add(b); parts.add(bad); parts.add(small); parts.add(wrongSync); parts.add(shortLen); parts.add(c);
        byte[] tail = Arrays.copyOf(r18(1797000005L, 6), 100);                              // cut off: no frame
        parts.add(tail);
        byte[] d = concat(parts);
        final List<byte[]> got = new ArrayList<>();
        int n = R18Codec.scan(d, new R18Codec.Visitor() { @Override public void frame(byte[] f) { got.add(f); } });
        T.eq("scan: 4 frames (a, b, the 16-B one, c); the bad CRC, AA 02, length 7 and the cut tail are skipped", 4, n);
        T.eq("scan: visited = returned", 4, got.size());
        if (got.size() == 4) {
            T.ok("scan: frame 1 = a, byte for byte", Arrays.equals(a, got.get(0)));
            T.ok("scan: frame 2 = b", Arrays.equals(b, got.get(1)));
            T.ok("scan: frame 3 = the 16-B frame", Arrays.equals(small, got.get(2)));
            T.ok("scan: frame 4 = c", Arrays.equals(c, got.get(3)));
        }
        // CRC tail bytes: one bit in each of the four CRC bytes
        for (int k = 0; k < 4; k++) { byte[] e = a.clone(); e[120 + k] ^= (byte) 0x80; T.eq("scan: a flipped top bit in CRC byte " + k + " drops the frame", 0, scanAll(e).size()); }
        for (int k = 0; k < 4; k++) { byte[] e = a.clone(); e[120 + k] ^= 0x01; T.eq("scan: a flipped low bit in CRC byte " + k + " drops the frame", 0, scanAll(e).size()); }
        byte[] e8 = a.clone(); e8[8] ^= 1; T.eq("scan: the CRC covers byte 8 (first body byte)", 0, scanAll(e8).size());
        byte[] e119 = a.clone(); e119[119] ^= 1; T.eq("scan: the CRC covers byte tot - 5 (last body byte)", 0, scanAll(e119).size());
        byte[] e4 = a.clone(); e4[4] ^= 1; T.eq("scan: header bytes 4-7 are outside the CRC", 1, scanAll(e4).size());
        // a length whose high byte matters
        byte[] big = frame(8 + 300, null); for (int i = 8; i < 304; i++) big[i] = (byte) i; big = frame(308, big);
        T.eq("scan: a 308-B frame (length 300: high byte 1)", 1, scanAll(big).size());
        T.ok("scan: the 308-B frame whole", scanAll(big).size() == 1 && Arrays.equals(big, scanAll(big).get(0)));
        // the high bytes of the length and CRC are read with the right masks (a length byte >= 0x80)
        byte[] l200 = frame(8 + 200, null); T.eq("scan: length 200 (low byte 0xC8)", 1, scanAll(l200).size());
        T.eq("scan: empty input", 0, scanAll(new byte[0]).size());
        T.eq("scan: 7 bytes", 0, scanAll(new byte[] { (byte) 0xAA, 1, 8, 0, 0, 0, 0 }).size());
        // back to back without gaps
        T.eq("scan: 3 frames back to back", 3, scanAll(concat(Arrays.asList(a, b, c))).size());
    }

    static void scanFile() throws Exception {
        // a file far larger than scanFile's buffer (chunk 1000: buffer = 2 x 65,543 + 65,543), with frames of three lengths and junk between some, so frames cross the buffer edge
        List<byte[]> parts = new ArrayList<>(); List<byte[]> want = new ArrayList<>();
        java.util.Random rnd = new java.util.Random(18);
        for (int i = 0; i < 4200; i++) {
            byte[] f;
            int kind = i % 7;
            if (kind == 3) { byte[] body = new byte[1000]; rnd.nextBytes(body); f = frame(1000, body); }
            else if (kind == 5) { byte[] body = new byte[16]; rnd.nextBytes(body); f = frame(16, body); }
            else f = r18(1797000000L + i, i);
            parts.add(f); want.add(f);
            if (i % 11 == 0) { byte[] junk = new byte[1 + rnd.nextInt(9)]; rnd.nextBytes(junk); junk[0] = (byte) 0xAA; parts.add(junk); }
        }
        byte[] d = concat(parts);
        T.ok("scanFile: the test file is over 3 buffers long (" + d.length + " B)", d.length > 3 * 3 * 65543);
        List<byte[]> mem = scanAll(d);
        T.eq("scan(byte[]) finds every frame", want.size(), mem.size());
        File tmp = File.createTempFile("r18codec", ".bin"); tmp.deleteOnExit();
        try (FileOutputStream o = new FileOutputStream(tmp)) { o.write(d); }
        for (int chunk : new int[] { 1000, 4 << 20 }) {
            final List<byte[]> got = new ArrayList<>();
            int n = R18Codec.scanFile(tmp, new R18Codec.Visitor() { @Override public void frame(byte[] f) { got.add(f); } }, chunk);
            T.eq("scanFile chunk " + chunk + ": the same count as scan", want.size(), n);
            boolean same = got.size() == want.size();
            for (int i = 0; same && i < got.size(); i++) same = Arrays.equals(want.get(i), got.get(i));
            T.ok("scanFile chunk " + chunk + ": the same frames, byte for byte, in order", same);
        }
        final List<byte[]> dflt = new ArrayList<>();
        T.eq("scanFile (default chunk) count", want.size(), R18Codec.scanFile(tmp, new R18Codec.Visitor() { @Override public void frame(byte[] f) { dflt.add(f); } }));
        T.ok("scanFile (default chunk) first and last frames", dflt.size() == want.size() && Arrays.equals(want.get(0), dflt.get(0)) && Arrays.equals(want.get(want.size() - 1), dflt.get(dflt.size() - 1)));
        // select: only the 1000-B frames are copied; every valid frame is counted
        final List<byte[]> sel = new ArrayList<>();
        int n = R18Codec.scanFile(tmp, new R18Codec.Visitor() { @Override public void frame(byte[] f) { sel.add(f); } }, 1000, new R18Codec.Select() { @Override public boolean want(byte[] b, int off, int len) { return len == 1000; } });
        int thousand = 0; for (byte[] f : want) if (f.length == 1000) thousand++;
        T.eq("scanFile select: every valid frame counted", want.size(), n);
        T.eq("scanFile select: only the selected frames visited", thousand, sel.size());
        boolean ok = true; int j = 0; for (byte[] f : want) if (f.length == 1000) { ok &= j < sel.size() && Arrays.equals(f, sel.get(j)); j++; }
        T.ok("scanFile select: the selected frames whole, in order", ok);
        // a bad frame and a 16-B frame right at the end of the file
        byte[] end = concat(Arrays.asList(r18(1L, 1), frame(16, null)));
        byte[] endBad = end.clone(); endBad[60] ^= 4;
        File t2 = File.createTempFile("r18codec", ".bin"); t2.deleteOnExit();
        try (FileOutputStream o = new FileOutputStream(t2)) { o.write(endBad); }
        final List<byte[]> e2 = new ArrayList<>();
        T.eq("scanFile: a bad R18 then a 16-B frame at the very end: 1", 1, R18Codec.scanFile(t2, new R18Codec.Visitor() { @Override public void frame(byte[] f) { e2.add(f); } }, 1000));
        T.ok("scanFile: that one is the 16-B frame", e2.size() == 1 && e2.get(0).length == 16);
        tmp.delete(); t2.delete();
    }
}
