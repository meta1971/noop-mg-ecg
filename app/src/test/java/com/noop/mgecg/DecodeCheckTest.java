package com.noop.mgecg;

// FILE VERSION 0.147.0 (19 Dec 2026): (P7) the type-54 check's label says battery-pack frames (audit_tests P7; wording only, the check is unchanged).
// FILE VERSION 0.147.0 (19 Dec 2026): (D1) renewed on purpose: an event 63 u9 one off in a 1-pair pull is counted, not bad (K not learnt yet); new d1(): K learnt per strap from the 19 Dec battery pairs (A 1960, B / C 1970), a pull mixing K gives 1 bad with first_bad 'K changed', < 10 pairs not learnt, state across pulls, re-sent pairs, rubbish state. (DC20, FIX-A) the synthetic R18 loses byte 109 with 108 (r18_lock_pair); renewed on purpose: stored K 1960 + strap B's 12 pairs = 10 bad then K 1970 re-learnt (AUDIT-BODY S9; was 12 / 12 bad), with the candidate state tests.
// FILE VERSION 0.146.0 (18 Dec 2026): (DECODE) NEW. DecodeCheck (B7): every identity passes on frames / events built to hold it and fails (bad, first_bad) when one byte is broken; the
// conditions (event 3 age 600 s, event 120 b22 only on 2->2 / 1->2 with 90 held seconds, event 63 R18 lag 0..3 s, event 123 per value per second, R26 by record index, b36 only when the
// firmware sets it); duplicates and order; the key line only when bad > 0; the csv rows. Real held frames of strap A (three R18, one R26 of the same second; an event 29 with its event 3,
// an event 123 pair with events 11 / 12: bytes only, no identifiers) pass with 0 bad. Scratch run over all held data (A 1 Dec - 18 Dec, B and C from 20 Nov): 0 bad in every identity.
// Also FrameMonitor 0.146.0 (no test of its own): B2 UNKNOWN_FRAME (known set, 3 lines per type / layout a day, text masked, day count) and B1 (console kept while keepConsole, the 3,000-frame
// window cap only without it, caps reset on a new date and by resetConsoleCaps()), on a temporary folder.

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public final class DecodeCheckTest {
    private DecodeCheckTest() {}

    static byte[] h(String s) { byte[] b = new byte[s.length() / 2]; for (int i = 0; i < b.length; i++) b[i] = (byte) Integer.parseInt(s.substring(2 * i, 2 * i + 2), 16); return b; }
    static void le(byte[] b, int o, long v, int n) { for (int i = 0; i < n; i++) b[o + i] = (byte) (v >>> (8 * i)); }
    static void f32(byte[] b, int o, float v) { le(b, o, Float.floatToIntBits(v) & 0xFFFFFFFFL, 4); }

    /** A synthetic R18 that holds every R18 identity: index, ts, sub-second k = 0, fit 0, b23 0. */
    // was: static byte[] r18(long idx, long ts) { byte[] f = new byte[124]; f[0] = (byte) 0xAA; f[1] = 1; f[8] = 47; f[9] = 18; le(f, 11, idx, 4); le(f, 15, ts, 4); f[108] = (byte) -128; return f; }      // 0.147.0 DC20 (was)
    static byte[] r18(long idx, long ts) { byte[] f = new byte[124]; f[0] = (byte) 0xAA; f[1] = 1; f[8] = 47; f[9] = 18; le(f, 11, idx, 4); le(f, 15, ts, 4); f[108] = (byte) -128; f[109] = (byte) -128; return f; }      // 0.147.0 DC20: DC20: byte 109 lost with 108 (r18_lock_pair, OPTICAL s5: never one without the other)
    static byte[] r26(byte[] r18) { byte[] g = new byte[88]; g[0] = (byte) 0xAA; g[1] = 1; g[8] = 47; g[9] = 26; System.arraycopy(r18, 11, g, 11, 10); System.arraycopy(r18, 41, g, 75, 4); g[79] = r18[75]; g[80] = r18[76]; g[81] = (byte) (r18[81] & 1); return g; }
    static DecodeCheck.Result get(List<DecodeCheck.Result> rs, String id) { for (DecodeCheck.Result r : rs) if (r.id.equals(id)) return r; return null; }
    static String nb(List<DecodeCheck.Result> rs, String id) { DecodeCheck.Result r = get(rs, id); return r.n + "/" + r.bad; }

    // real held frames of strap A (R18 x 3 consecutive, the R26 of the middle second), 1 Dec - 18 Dec pack
    static final String[] REAL_R18 = {
        "AA01740001003FB12F12803365E90104660E6B513800470000000000000000000021D20083470000F800BA063C485131BEA4187B3F5C6F84BDCCF5AC00000000000000000021012E01660C6008010C020C010000000000000000000000000000000000000000000001008FA12B31000000274198C0000000297E867C",
        "AA01740001003FB12F12803465E90105660E6B51380048045703C603E602F1028020EC0083480000EC80D57F3CB83E38BEAE5B793F140EF1BDCCF5AC00000000000000000021012E01650C6008010C020C000000000000000000000000000000000000000000000001008A9D2C320000004DCF98C00000009DA41C39",
        "AA01740001003FB12F12803565E90106660E6B513800470197030000000000008020B00683470000FB00DD4E3CD7B33EBEF6A4783F52D80ABECCF5AC00000000000000000021012E01640C6008010C020C00000000000000000000000000000000000000000000000100889C2C3200000071EF96C000000084506BE3" };
    static final String REAL_R26 = "AA015000010035412F1A803465E90105660E6B51382900370101002AFF2AFF08FF72FF19FF9CFE9CFDB8FC4CFD64FD5AFCB7FB0BFDD4FD5DFE9DFEE0FE76FE95FFA0002F014C0120010D0180D57F3C6008000100388C164D";

    public static void main(String[] a) throws Exception {
        T.suite("DecodeCheckTest");
        r18s();
        r26s();
        events();
        d1();      // 0.147.0 D1
        output();
        real();
        frameMonitor();
        System.exit(T.done());
    }

    static void r18s() {
        List<byte[]> l = new ArrayList<>(); for (int i = 0; i < 10; i++) l.add(r18(100 + i, 1797000000L + i));
        l.get(3)[36] |= 0x40; l.get(3)[32] |= 0x40;      // bit 6 mirrored: the firmware sets b36 bit 6
        List<DecodeCheck.Result> rs = DecodeCheck.run(l, null);
        T.eq("ids in order", Arrays.asList(DecodeCheck.IDS).toString(), idsOf(rs));
        for (String id : new String[] { "r18_b33_fit", "r18_b31_rr4", "r18_b36_b32", "r18_subsec" }) T.eq(id + ": 10 records, 0 bad", "10/0", nb(rs, id));
        byte[] f = l.get(5);
        f[81] = (byte) (2 << 2); T.eq("b33 bit 3 must follow fit 2", "10/1", nb(DecodeCheck.run(l, null), "r18_b33_fit"));
        f[33] = 8; T.eq("b33 bit 3 with fit 2 holds", "10/0", nb(DecodeCheck.run(l, null), "r18_b33_fit"));
        f[23] = 4; T.eq("b23 4 needs b31 != 0", "10/1", nb(DecodeCheck.run(l, null), "r18_b31_rr4"));
        f[31] = 2; T.eq("b23 4 with b31 2 holds", "10/0", nb(DecodeCheck.run(l, null), "r18_b31_rr4"));
        f[23] = 3; T.eq("b31 != 0 with b23 3 fails", "10/1", nb(DecodeCheck.run(l, null), "r18_b31_rr4")); f[31] = 0; f[23] = 0;
        f[32] = 0x40; T.eq("b32 bit 6 without b36 bit 6 fails", "10/1", nb(DecodeCheck.run(l, null), "r18_b36_b32")); f[32] = 0;
        le(f, 19, 327, 2); T.eq("sub-second 327 = floor(1 x 32768 / 100)", "10/0", nb(DecodeCheck.run(l, null), "r18_subsec"));
        le(f, 19, 32440, 2); T.eq("sub-second 32440 = floor(99 x 32768 / 100)", "10/0", nb(DecodeCheck.run(l, null), "r18_subsec"));
        le(f, 19, 328, 2); List<DecodeCheck.Result> bad = DecodeCheck.run(l, null);
        T.eq("sub-second 328 is off the 1/100 grid", "10/1", nb(bad, "r18_subsec")); T.eq("first_bad names the record", "r18 idx 105", get(bad, "r18_subsec").firstBad); le(f, 19, 0, 2);
        // strap B firmware: b36 bit 6 never set -> not checked
        List<byte[]> b = new ArrayList<>(); for (int i = 0; i < 5; i++) b.add(r18(200 + i, 1797000100L + i)); b.get(2)[32] = 0x40;
        DecodeCheck.Result rb = get(DecodeCheck.run(b, null), "r18_b36_b32");
        T.ok("b36 bit 6 never set (strap B firmware): not checked, noted", rb.n == 0 && rb.bad == 0 && rb.firstBad.startsWith("n/a"));
        // duplicates / any order
        List<byte[]> d = new ArrayList<>(l); d.addAll(l); Collections.shuffle(d, new java.util.Random(3));
        T.eq("duplicates count once", "10/0", nb(DecodeCheck.run(d, null), "r18_b33_fit"));
        T.ok("null / empty input: all n 0", get(DecodeCheck.run(null, null), "r18_b33_fit").n == 0 && DecodeCheck.run(new ArrayList<byte[]>(), new ArrayList<DecodeCheck.Ev>()).size() == DecodeCheck.IDS.length);
    }

    static String idsOf(List<DecodeCheck.Result> rs) { List<String> s = new ArrayList<>(); for (DecodeCheck.Result r : rs) s.add(r.id); return s.toString(); }

    static void r26s() {
        List<byte[]> l = new ArrayList<>(); for (int i = 0; i < 4; i++) { byte[] f = r18(300 + i, 1797000200L + i); f32(f, 41, 0.0125f * (i + 1)); f[75] = (byte) (10 + i); f[76] = 3; f[81] = (byte) (i & 1); l.add(f); }
        List<byte[]> fr = new ArrayList<>(l); for (byte[] f : l) fr.add(r26(f)); fr.add(r26(l.get(0)));
        List<DecodeCheck.Result> rs = DecodeCheck.run(fr, null);
        T.eq("R26: 4 pairs (a duplicate once), 0 bad", "4/0 4/0 4/0", nb(rs, "r26_dyn_g") + " " + nb(rs, "r26_w75") + " " + nb(rs, "r26_b81"));
        byte[] g = r26(l.get(2)); g[77] ^= 1; List<byte[]> f2 = new ArrayList<>(l); f2.add(g);
        T.eq("R26 dyn_g one bit off", "1/1", nb(DecodeCheck.run(f2, null), "r26_dyn_g"));
        g = r26(l.get(2)); g[80] = 9; f2 = new ArrayList<>(l); f2.add(g); T.eq("R26 u16 @79 off", "1/1", nb(DecodeCheck.run(f2, null), "r26_w75"));
        g = r26(l.get(1)); g[81] = 0; f2 = new ArrayList<>(l); f2.add(g); T.eq("R26 b81 != R18 b81 bit 0", "1/1", nb(DecodeCheck.run(f2, null), "r26_b81"));
        g = r26(r18(999, 1797000201L)); f2 = new ArrayList<>(l); f2.add(g); T.eq("R26 without its R18 (by index) is not checked", "0/0", nb(DecodeCheck.run(f2, null), "r26_dyn_g"));
    }

    static DecodeCheck.Ev ev(int id, long ts, byte[] in) { return new DecodeCheck.Ev(id, ts, in); }
    static byte[] ev3(long pct10) { byte[] in = new byte[20]; le(in, 1, pct10, 4); return in; }
    static byte[] ev29(long pages, int pct10) { byte[] in = new byte[12]; le(in, 0, pages, 4); le(in, 4, pages * 1000 / 131072, 2); le(in, 6, pct10, 2); in[8] = 11; return in; }

    static void events() {
        long t = 1797010000L;
        List<DecodeCheck.Ev> e = new ArrayList<>();
        e.add(ev(3, t, ev3(797))); e.add(ev(29, t + 300, ev29(126, 797))); e.add(ev(29, t + 900, ev29(70000, 797)));
        List<DecodeCheck.Result> rs = DecodeCheck.run(null, e);
        T.eq("event 29 backlog (also past 65,535 pages)", "2/0", nb(rs, "ev29_backlog")); T.eq("event 29 b8 11", "2/0", nb(rs, "ev29_b8"));
        T.eq("event 29 battery: only with an event 3 <= 600 s old", "1/0", nb(rs, "ev29_battery"));
        byte[] x = ev29(126, 797); x[8] = 10; byte[] y = ev29(126, 790); byte[] z = ev29(126, 797); z[4] = 1;
        List<DecodeCheck.Ev> e2 = new ArrayList<>(); e2.add(ev(3, t, ev3(797))); e2.add(ev(29, t + 10, x)); e2.add(ev(29, t + 20, y)); e2.add(ev(29, t + 30, z));
        List<DecodeCheck.Result> r2 = DecodeCheck.run(null, e2);
        T.eq("event 29 b8 10 fails", "3/1", nb(r2, "ev29_b8")); T.eq("event 29 battery 79.0 vs 79.7 fails", "3/1", nb(r2, "ev29_battery")); T.eq("event 29 backlog off by 1 fails", "3/1", nb(r2, "ev29_backlog"));
        T.eq("event 3 after the event 29 is not 'latest'", "0/0", nb(DecodeCheck.run(null, Arrays.asList(ev(29, t, ev29(5, 500)), ev(3, t + 1, ev3(500)))), "ev29_battery"));
        T.eq("short event 29 bodies are skipped", "0/0", nb(DecodeCheck.run(null, Arrays.asList(ev(29, t, new byte[4]))), "ev29_b8"));
        // event 63 against R18 at ts + 0..3
        List<byte[]> fr = new ArrayList<>(); for (int i = 0; i < 6; i++) { byte[] f = r18(500 + i, t + i); le(f, 71, 321, 2); le(f, 69, 305, 2); fr.add(f); }
        le(fr.get(0), 71, 999, 2);      // the same second differs, + 1 matches: still passes (lag 0..3)
        byte[] in63 = new byte[11]; le(in63, 5, 321, 2); le(in63, 7, 305, 2); le(in63, 9, 797 * 196 / 100, 2);
        List<DecodeCheck.Ev> e3 = new ArrayList<>(); e3.add(ev(3, t, ev3(797))); e3.add(ev(63, t, in63));
        List<DecodeCheck.Result> r3 = DecodeCheck.run(fr, e3);
        T.eq("event 63 temperatures at lag 0..3", "1/0", nb(r3, "ev63_temps")); T.eq("event 63 u9 = floor(pct10 x 196 / 100)", "1/0", nb(r3, "ev63_u9"));
        byte[] b63 = in63.clone(); le(b63, 7, 306, 2); le(b63, 9, 797 * 196 / 100 + 1, 2);
        List<DecodeCheck.Result> r3b = DecodeCheck.run(fr, Arrays.asList(ev(3, t, ev3(797)), ev(63, t, b63)));
        // was: T.eq("event 63 cell temperature off", "1/1", nb(r3b, "ev63_temps")); T.eq("event 63 u9 off by one", "1/1", nb(r3b, "ev63_u9"));      // 0.147.0 D1 (was)
        T.eq("event 63 cell temperature off", "1/1", nb(r3b, "ev63_temps")); T.eq("event 63 u9 off by one: K not learnt yet in a 1-pair pull, counted, not bad (0.147.0 D1: renewed on purpose)", "1/0", nb(r3b, "ev63_u9"));      // 0.147.0 D1
        T.eq("event 63 without R18 in ts..ts + 3 is not checked", "0/0", nb(DecodeCheck.run(fr, Arrays.asList(ev(63, t + 100, in63))), "ev63_temps"));
        // event 123 sub 1 vs 11 / 12, per value per second
        byte[] up = h("0101000201000000"), down = h("0101000200000000"), sub4 = h("0104000200000000");
        List<DecodeCheck.Result> r4 = DecodeCheck.run(null, Arrays.asList(ev(123, t, up), ev(11, t, new byte[0]), ev(123, t + 7, down), ev(12, t + 7, new byte[0]), ev(123, t + 9, sub4)));
        T.eq("event 123: up with 11, down with 12, both ways (sub 4 ignored)", "4/0", nb(r4, "ev123_bt"));
        List<DecodeCheck.Result> r5 = DecodeCheck.run(null, Arrays.asList(ev(123, t, up), ev(12, t, new byte[0]), ev(11, t + 50, new byte[0])));
        T.eq("event 123 up with only a 12 that second, and an 11 alone", "3/3", nb(r5, "ev123_bt"));
        List<DecodeCheck.Result> r6 = DecodeCheck.run(null, Arrays.asList(ev(123, t, up), ev(11, t, new byte[0]), ev(123, t, down), ev(12, t, new byte[0])));
        T.eq("a second holding both (6 A seconds): matched per value", "4/0", nb(r6, "ev123_bt"));
        // event 120
        List<byte[]> g = new ArrayList<>(); for (int i = 0; i <= 91; i++) { byte[] f = r18(600 + i, t + 1000 - 91 + i); if (i % 3 == 0) f[108] = 5; f32(f, 45, 0.05f); f32(f, 49, -0.4f); g.add(f); }
        int lock = 0; for (byte[] f : g) { long ts = DecodeCheck.u32(f, 15); if (ts >= t + 1000 - 90 && ts <= t + 999 && f[108] != (byte) -128) lock++; }
        byte[] i120 = new byte[32]; i120[1] = 2; i120[2] = 2; i120[21] = 1; i120[22] = (byte) lock; le(i120, 17, 30, 2); i120[16] = 1;
        List<DecodeCheck.Result> r7 = DecodeCheck.run(g, Arrays.asList(ev(120, t + 1000, i120)));
        T.eq("event 120 b21 (|gx| < 0.10, |gy| < 0.50 -> 1)", "1/0", nb(r7, "ev120_b21")); T.eq("event 120 b22 = lock seconds (2->2, 90 held)", "1/0", nb(r7, "ev120_b22")); T.eq("event 120 u17 < 60 iff b16 > 0", "1/0", nb(r7, "ev120_u17"));
        byte[] j1 = i120.clone(); j1[22] = (byte) (lock + 1);
        T.eq("event 120 b22 one off: not a mismatch (FIX146, SMOKE146 S2: the known +-1 edge)", "1/0", nb(DecodeCheck.run(g, Arrays.asList(ev(120, t + 1000, j1))), "ev120_b22"));
        byte[] j = i120.clone(); j[22] = (byte) (lock + 2); j[21] = 0; j[16] = 0;
        List<DecodeCheck.Result> r8 = DecodeCheck.run(g, Arrays.asList(ev(120, t + 1000, j)));
        T.eq("event 120 b22 off, b21 off, u17 30 with b16 0", "1/1 1/1 1/1", nb(r8, "ev120_b22") + " " + nb(r8, "ev120_b21") + " " + nb(r8, "ev120_u17"));
        byte[] w = j.clone(); w[1] = 1; w[2] = 3; T.eq("event 120 b22 not checked on 1->3 (wrist-off rows)", "0/0", nb(DecodeCheck.run(g, Arrays.asList(ev(120, t + 1000, w))), "ev120_b22"));
        byte[] o = i120.clone(); o[1] = 1; T.eq("event 120 b22 checked on 1->2", "1/0", nb(DecodeCheck.run(g, Arrays.asList(ev(120, t + 1000, o))), "ev120_b22"));
        List<byte[]> g2 = new ArrayList<>(g); g2.remove(40); T.eq("event 120 b22 not checked with a second missing", "0/0", nb(DecodeCheck.run(g2, Arrays.asList(ev(120, t + 1000, i120))), "ev120_b22"));
        T.eq("event 120 b21 needs the same-second R18", "0/0", nb(DecodeCheck.run(g, Arrays.asList(ev(120, t + 5000, i120))), "ev120_b21"));
        T.eq("events from payload (frame byte 11 on)", "29 1797322575 12", evOf());
        T.ok("Ev.of: too short gives null", DecodeCheck.Ev.of(3, new byte[5]) == null);
    }

    static String evOf() { byte[] p = new byte[9 + 12]; le(p, 1, 1797322575L, 4); p[7] = 12; DecodeCheck.Ev e = DecodeCheck.Ev.of(29, p); return e.id + " " + e.ts + " " + e.inner.length; }

    static void output() {
        List<byte[]> l = new ArrayList<>(); for (int i = 0; i < 3; i++) l.add(r18(700 + i, 1797020000L + i)); le(l.get(1), 19, 5, 2);
        List<DecodeCheck.Result> rs = DecodeCheck.run(l, null);
        List<String> ln = DecodeCheck.lines(rs);
        T.eq("one key line, only for bad > 0", "[DECODE_MISMATCH id=r18_subsec n=3 bad=1]", ln.toString());
        T.eq("no line when all hold", "[]", DecodeCheck.lines(DecodeCheck.run(l.subList(0, 1), null)).toString());
        T.eq("csv row", "5,r18_subsec,3,1,r18 idx 701", DecodeCheck.csvRow(5L, get(rs, "r18_subsec")));
        T.eq("csv header", "phone_ms,id,n,bad,first_bad", DecodeCheck.CSV_HEADER);
        T.ok("lines(null) empty", DecodeCheck.lines(null).isEmpty());
    }

    static void real() {
        List<byte[]> fr = new ArrayList<>(); for (String s : REAL_R18) fr.add(h(s)); fr.add(h(REAL_R26));
        List<DecodeCheck.Ev> e = new ArrayList<>();
        e.add(DecodeCheck.Ev.of(3, cat(h("00" + "16F5206B" + "0000" + "1400"), h("021d030000471000000000121206001e00000000"))));
        e.add(new DecodeCheck.Ev(29, 1797322575L, h("7e00000000001d030b000100")));
        e.add(new DecodeCheck.Ev(123, 1796624895L, h("0101000201000000"))); e.add(new DecodeCheck.Ev(11, 1796624895L, new byte[0]));
        e.add(new DecodeCheck.Ev(123, 1796624888L, h("0101000200000000"))); e.add(new DecodeCheck.Ev(12, 1796624888L, new byte[0]));
        T.eq("real event 3 ts from its payload", 1797322006L, e.get(0).ts);
        List<DecodeCheck.Result> rs = DecodeCheck.run(fr, e);
        int bad = 0; for (DecodeCheck.Result r : rs) bad += r.bad;
        T.eq("real held frames: 0 bad", 0, bad);
        T.eq("real: 3 R18, 1 R26 pair, event 29 x 3 identities, event 123 x 4", "3 1 1/1/1 4", get(rs, "r18_subsec").n + " " + get(rs, "r26_dyn_g").n + " " + get(rs, "ev29_backlog").n + "/" + get(rs, "ev29_b8").n + "/" + get(rs, "ev29_battery").n + " " + get(rs, "ev123_bt").n);
        T.ok("real: the middle R18 has b23 4 and b31 2 (the identity's rare side)", (fr.get(1)[23] & 0xFF) == 4 && fr.get(1)[31] == 2);
    }

    static byte[] cat(byte[] a, byte[] b) { byte[] o = Arrays.copyOf(a, a.length + b.length); System.arraycopy(b, 0, o, a.length, b.length); return o; }

    // ------------------------------------------------------------------ FrameMonitor 0.146.0 (B1 / B2)
    static byte[] frame(int type, int layout, int len) { byte[] f = new byte[len]; f[0] = (byte) 0xAA; f[1] = 1; f[2] = (byte) (len - 8); f[8] = (byte) type; f[9] = (byte) layout; return f; }

    static int lines(java.io.File dir) throws Exception { int n = 0; java.io.File[] fs = dir.listFiles(); if (fs != null) for (java.io.File f : fs) if (f.getName().startsWith("unknown_frames_")) n += java.nio.file.Files.readAllLines(f.toPath()).size(); return n; }

    static void frameMonitor() throws Exception {
        T.ok("known: history 18 / 20 / 21 / 22 / 26, live 16 / 17 / 21, replies, events, console, type 0", FrameMonitor.known(47, 18) && FrameMonitor.known(47, 22) && FrameMonitor.known(43, 21) && FrameMonitor.known(36, 99) && FrameMonitor.known(50, 7) && FrameMonitor.known(0, 0) && FrameMonitor.known(54, 1));
        T.ok("unknown: history 19 / 24, live 20, type 60", !FrameMonitor.known(47, 19) && !FrameMonitor.known(47, 24) && !FrameMonitor.known(43, 20) && !FrameMonitor.known(60, 0));
        byte[] u = frame(47, 24, 64); byte[] txt = "NAME12345".getBytes(java.nio.charset.StandardCharsets.US_ASCII); System.arraycopy(txt, 0, u, 12, txt.length); u[22] = 0x41; u[23] = 0x42;
        String ln = FrameMonitor.unknownLine(u);
        T.ok("UNKNOWN_FRAME line: type, layout, length, 24-byte head", ln.startsWith("UNKNOWN_FRAME type=47 layout=24 len=64 head=AA013800000000002F18") && ln.length() == "UNKNOWN_FRAME type=47 layout=24 len=64 head=".length() + 48);
        T.ok("UNKNOWN_FRAME line: the text run is masked (no text in hex or plain)", !ln.contains("4E414D45") && !ln.contains("NAME") && ln.contains("******************"));
        T.ok("UNKNOWN_FRAME line: a 2-byte printable run stays", ln.endsWith("4142"));
        final List<String> got = new ArrayList<>(); FrameMonitor.keyLog = new FrameMonitor.KeyLog() { @Override public void line(String x) { got.add(x); } };
        long day1 = 1797000000000L, day2 = day1 + 86400000L;
        for (int i = 0; i < 5; i++) FrameMonitor.note(day1 + i, "0005", frame(47, 24, 64));
        FrameMonitor.note(day1 + 9, "0005", frame(47, 19, 40)); FrameMonitor.note(day1 + 10, "0005", frame(47, 18, 124));
        T.eq("3 key lines per type / layout a day (+1 for another layout), none for a known one", 4, got.size());
        T.eq("day count: every unknown frame", 6, FrameMonitor.unknownToday());
        FrameMonitor.note(day2, "0005", frame(47, 24, 64));
        T.ok("a new day: the count and the per-key lines start again", got.size() == 5 && FrameMonitor.unknownToday() == 1 && FrameMonitor.unknownDay().length() == 8);
        FrameMonitor.keyLog = null; FrameMonitor.note(day2 + 1, "0005", frame(60, 1, 20));
        T.ok("no key log set: nothing breaks, still counted", FrameMonitor.unknownToday() == 2);
        // B1 on a temporary folder
        java.io.File dir = java.nio.file.Files.createTempDirectory("fm146").toFile();
        try {
            FrameMonitor.captureTo(dir); FrameMonitor.captureWindow(0L); FrameMonitor.keepConsole = false;
            long t = day1 + 3600000L;
            FrameMonitor.note(t, "fd4b0005", frame(50, 1, 76));
            T.eq("console outside a reading window, keepConsole off: not kept", 0, lines(dir));
            FrameMonitor.keepConsole = true; FrameMonitor.note(t + 1, "fd4b0005", frame(50, 2, 76));
            T.eq("keepConsole on: kept", 1, lines(dir));
            T.ok("console bytes counted for the day cap", FrameMonitor.consoleBytesToday() > 100 && FrameMonitor.CONSOLE_DAY_CAP == 30000000L);
            FrameMonitor.keepConsole = false; FrameMonitor.captureWindow(t + 600000L); FrameMonitor.captureReset();
            for (int i = 0; i < 3005; i++) FrameMonitor.note(t + 10 + i, "fd4b0005", frame(50, i & 255, 76));
            T.eq("inside a reading window without keepConsole: the 3,000-frame cap", 3001, lines(dir));
            FrameMonitor.keepConsole = true; FrameMonitor.note(t + 4000, "fd4b0005", frame(50, 9, 76));
            T.eq("keepConsole: past the 3,000 frames (the day cap holds)", 3002, lines(dir));
            FrameMonitor.keepConsole = false; FrameMonitor.note(t + 4001, "fd4b0005", frame(50, 10, 76));
            T.eq("keepConsole off again: the window cap", 3002, lines(dir));
            FrameMonitor.resetConsoleCaps(); FrameMonitor.note(t + 4002, "fd4b0005", frame(50, 11, 76));
            T.eq("resetConsoleCaps: kept again", 3003, lines(dir));
            FrameMonitor.captureWindow(day2 + 7200000L); FrameMonitor.keepConsole = false;
            for (int i = 0; i < 3005; i++) FrameMonitor.note(t + 5000 + i, "fd4b0005", frame(50, i & 255, 76));
            T.eq("the window cap holds again the same day (2,999 more after the reset's one)", 3003 + 2999, lines(dir));
            FrameMonitor.note(day2 + 3600000L, "fd4b0005", frame(50, 12, 76));
            T.eq("a new date resets the caps", 3003 + 3000, lines(dir));
            FrameMonitor.note(day2 + 3600001L, "fd4b0005", frame(54, 0, 28));
            // was: T.eq("strap event frames (type 54) still kept as before", 3003 + 3001, lines(dir));      // 0.147.0 P7 (was)
            T.eq("battery-pack frames (type 54) still kept as before", 3003 + 3001, lines(dir));      // 0.147.0 P7: frame type 54 = the battery pack (KNOWLEDGE 4; audit_tests P7, wording only)
        } finally {
            FrameMonitor.keepConsole = false; FrameMonitor.captureWindow(0L);
            java.io.File[] fs = dir.listFiles(); if (fs != null) for (java.io.File f : fs) f.delete(); dir.delete();
        }
    }
    // 0.147.0 D1 begin
    /** Battery pairs {pct10, u9} as the three straps sent them on 19 Dec (battery level only: no time, no identifier). */
    static final int[][] PAIRS_A = {{658, 1289}, {656, 1285}, {653, 1279}, {651, 1275}, {648, 1270}, {646, 1266}, {643, 1260}, {641, 1256}, {638, 1250}, {635, 1244}, {632, 1238}, {629, 1232}};
    static final int[][] PAIRS_B = {{683, 1345}, {681, 1341}, {678, 1335}, {676, 1331}, {673, 1325}, {671, 1321}, {668, 1315}, {666, 1312}, {663, 1306}, {661, 1302}, {658, 1296}, {656, 1292}};
    static final int[][] PAIRS_C = {{749, 1475}, {747, 1471}, {744, 1465}, {742, 1461}, {739, 1455}, {737, 1451}, {734, 1445}, {732, 1442}, {729, 1436}, {727, 1432}, {724, 1426}, {722, 1422}};
    static byte[] in63(int u9) { byte[] in = new byte[11]; le(in, 9, u9, 2); return in; }
    /** Same-second event 3 / event 63 pairs, one every 720 s from t0. */
    static List<DecodeCheck.Ev> pairs(int[][] p, long t0) { List<DecodeCheck.Ev> e = new ArrayList<>(); for (int i = 0; i < p.length; i++) { e.add(ev(3, t0 + 720L * i, ev3(p[i][0]))); e.add(ev(63, t0 + 720L * i, in63(p[i][1]))); } return e; }
    static void d1() {
        long t0 = 1797600000L;
        T.eq("kInterval {658, 1289} = 1959..1960", "[1959, 1960]", Arrays.toString(DecodeCheck.kInterval(658, 1289)));
        T.eq("kInterval {683, 1345} = 1970..1970 (one value)", "[1970, 1970]", Arrays.toString(DecodeCheck.kInterval(683, 1345)));
        T.ok("kInterval: pct10 0 -> null", DecodeCheck.kInterval(0, 5) == null);
        String[][] cases = { { "A", "1960" }, { "B", "1970" }, { "C", "1970" } };
        int[][][] sets = { PAIRS_A, PAIRS_B, PAIRS_C };
        for (int s = 0; s < 3; s++) {
            DecodeCheck.K63 k = new DecodeCheck.K63(); String[] ln = new String[1];
            List<DecodeCheck.Result> rs = DecodeCheck.run(null, pairs(sets[s], t0), k, ln);
            T.eq("strap " + cases[s][0] + " pairs: K learnt = " + cases[s][1], cases[s][1], Integer.toString(k.k));
            T.eq("strap " + cases[s][0] + ": learnt at the 10th pair", 10, k.n);
            T.eq("strap " + cases[s][0] + ": 12 counted, 0 bad (2 checked after learning)", "12/0", nb(rs, "ev63_u9"));
            T.ok("strap " + cases[s][0] + ": a DECODE_EV63_K line when learnt", ln[0] != null && ln[0].startsWith("DECODE_EV63_K learnt K=" + cases[s][1] + " from 10 "));
            T.eq("strap " + cases[s][0] + ": state stored as the bare K", cases[s][1], k.encode());
        }
        // the old constant 196 / 100 on B: was 12 / 12 bad, now 0 (K 1970 learnt)
        int oldBad = 0; for (int[] p : PAIRS_B) if (p[1] != p[0] * 196 / 100) oldBad++;
        T.eq("strap B against the 0.146.0 constant 196 / 100: every pair failed", 12, oldBad);
        T.eq("strap B without a stored state (run(frames, events)): 0 bad now", "12/0", nb(DecodeCheck.run(null, pairs(PAIRS_B, t0)), "ev63_u9"));
        // a pull mixing K: A's 12 pairs then one pair of K 1970 -> 1 bad, first_bad 'K changed'
        List<DecodeCheck.Ev> mix = pairs(PAIRS_A, t0); int pm = 626, um = pm * 1970 / 1000;
        T.ok("the mixed pair differs under 1960", um != pm * 1960 / 1000);
        mix.add(ev(3, t0 + 720L * 12, ev3(pm))); mix.add(ev(63, t0 + 720L * 12, in63(um)));
        DecodeCheck.K63 km = new DecodeCheck.K63();
        List<DecodeCheck.Result> rm = DecodeCheck.run(null, mix, km, null);
        T.eq("a pull mixing K: 13 counted, 1 bad", "13/1", nb(rm, "ev63_u9"));
        T.ok("a pull mixing K: first_bad says 'K changed' with the learnt K", get(rm, "ev63_u9").firstBad.startsWith("K changed: learnt K 1960, this pair fits K 1970-1971 (event 63 ts "));
        T.ok("a pull mixing K: the DECODE_MISMATCH line names first_bad", DecodeCheck.lines(rm).toString().contains("DECODE_MISMATCH id=ev63_u9 n=13 bad=1 first_bad=K changed: learnt K 1960"));
        T.ok("other identities' lines keep the 0.146.0 form (no first_bad)", !DecodeCheck.lines(DecodeCheck.run(null, Arrays.asList(ev(29, t0, new byte[] { 1, 0, 0, 0, 0, 0, 0, 0, 10 })))).toString().contains("first_bad"));
        // fewer than 10 pairs: not learnt, counted, never bad
        DecodeCheck.K63 k9 = new DecodeCheck.K63();
        List<DecodeCheck.Result> r9 = DecodeCheck.run(null, pairs(Arrays.copyOf(PAIRS_A, 9), t0), k9, null);
        T.eq("9 pairs: not learnt", 0, k9.k); T.eq("9 pairs: 9 counted, 0 bad", "9/0", nb(r9, "ev63_u9"));
        T.ok("9 pairs: the learning state is kept ('0 9 lo hi lastTs')", k9.encode().startsWith("0 9 ") && k9.encode().endsWith(" " + (t0 + 720L * 8)));
        // across pulls: the state carried by encode / decode; a re-sent pair is not counted twice
        DecodeCheck.K63 kp = DecodeCheck.K63.decode(k9.encode());
        T.eq("decode(encode) keeps n / lo / hi / lastTs", k9.encode(), kp.encode());
        List<DecodeCheck.Ev> p2 = pairs(PAIRS_A, t0).subList(16, 24);      // pairs 9-12 (the 9th re-sent)
        DecodeCheck.run(null, p2, kp, null);
        T.eq("next pull: learnt 1960 from the stored 9 + 1 new pair (the re-sent 9th not counted)", "1960 10", kp.k + " " + kp.n);
        // stored K, then a strap that now fits only 1970: every pair bad
        DecodeCheck.K63 ks = DecodeCheck.K63.decode("1960");
        T.eq("stored K 1960 decodes as learnt", 1960, ks.k);
        // FIX-A (AUDIT-BODY S9) renewed on purpose: the first 10 misses meet in one new K (1970): it replaces 1960, the misses before it count bad, the 2 after it fit (was 12 / 12 bad)
        String[] kc = new String[1];
        T.eq("stored K 1960, strap B's pairs: 10 bad, then K re-learnt 1970 (S9)", "12/10 1970", nb(DecodeCheck.run(null, pairs(PAIRS_B, t0), ks, kc), "ev63_u9") + " " + ks.k);
        T.ok("S9: one DECODE_K_CHANGED line 1960 -> 1970; the state is the bare new K", kc[0] != null && kc[0].startsWith("DECODE_K_CHANGED K 1960 -> 1970 from 10 ") && "1970".equals(ks.encode()));
        DecodeCheck.K63 kc9 = DecodeCheck.K63.decode("1960"); DecodeCheck.run(null, pairs(Arrays.copyOf(PAIRS_B, 9), t0), kc9, null);
        T.ok("S9: 9 misses keep K and carry the candidate ('1960 9 1970 1970 lastTs'), decode(encode) keeps it", kc9.k == 1960 && kc9.encode().startsWith("1960 9 ") && kc9.encode().equals(DecodeCheck.K63.decode(kc9.encode()).encode()));
        List<DecodeCheck.Ev> brk = pairs(Arrays.copyOf(PAIRS_B, 9), t0); brk.addAll(pairs(Arrays.copyOf(PAIRS_A, 1), t0 + 720L * 9)); brk.addAll(pairs(Arrays.copyOf(PAIRS_B, 9), t0 + 720L * 10));
        DecodeCheck.K63 kb = DecodeCheck.K63.decode("1960"); DecodeCheck.run(null, brk, kb, null);
        T.ok("S9: a pair that fits the learnt K drops the candidate (9 + fit + 9 misses: K stays 1960)", kb.k == 1960 && kb.cn == 9);
        T.ok("S9: decode of a bad candidate keeps the K and drops the candidate", DecodeCheck.K63.decode("1960 3 2000 1950 5").k == 1960 && DecodeCheck.K63.decode("1960 3 2000 1950 5").cn == 0 && DecodeCheck.K63.decode("2500 3 1960 1960 5").k == 0);
        // pairs that fit no K in 1900-2030 teach nothing; a pair against the pairs so far starts the learning again
        DecodeCheck.K63 kx = new DecodeCheck.K63();
        DecodeCheck.run(null, Arrays.asList(ev(3, t0, ev3(600)), ev(63, t0, in63(600))), kx, null);
        T.eq("a pair fitting K 1000 only: not counted for learning", 0, kx.n);
        DecodeCheck.K63 kr = new DecodeCheck.K63();
        List<DecodeCheck.Ev> rr = pairs(Arrays.copyOf(PAIRS_B, 5), t0); rr.addAll(pairs(PAIRS_A, t0 + 720L * 5));
        DecodeCheck.run(null, rr, kr, null);
        T.eq("5 B pairs then A's 12 before learning: learning restarts at A's first and learns 1960 at its 10th", "1960 10", kr.k + " " + kr.n);
        // event 63 needs an event 3 <= 600 s old to be counted; learning needs the same second
        DecodeCheck.K63 kl = new DecodeCheck.K63(); List<DecodeCheck.Ev> lag = new ArrayList<>();
        for (int i = 0; i < 12; i++) { lag.add(ev(3, t0 + 720L * i, ev3(PAIRS_A[i][0]))); lag.add(ev(63, t0 + 720L * i + 5, in63(PAIRS_A[i][1]))); }
        List<DecodeCheck.Result> rl = DecodeCheck.run(null, lag, kl, null);
        T.eq("event 3 five seconds before each event 63: counted (12 / 0), not learnt (not the same second)", "12/0 0", nb(rl, "ev63_u9") + " " + kl.k);
        T.ok("decode of rubbish / out-of-range values: a fresh state", DecodeCheck.K63.decode("x y").k == 0 && DecodeCheck.K63.decode("2500").k == 0 && DecodeCheck.K63.decode("0 3 2000 1950 5").n == 0 && DecodeCheck.K63.decode(null).n == 0);
        T.ok("the pref key is decode.ev63_k", "decode.ev63_k".equals(DecodeCheck.K63_PREF));
        String k1 = DecodeCheck.k63Key("4A1234567"), k2 = DecodeCheck.k63Key("4B7654321");
        T.ok("S9: one key per strap: decode.ev63_k.<12 hex>, different straps differ, the serial is not in it", k1.matches("decode\\.ev63_k\\.[0-9a-f]{12}") && !k1.equals(k2) && !k1.contains("4A1234567") && k1.equals(DecodeCheck.k63Key(" 4A1234567 ")));
        T.ok("S9: no serial -> the plain key", "decode.ev63_k".equals(DecodeCheck.k63Key("")) && "decode.ev63_k".equals(DecodeCheck.k63Key(null)));
    }
    // 0.147.0 D1 end
}
