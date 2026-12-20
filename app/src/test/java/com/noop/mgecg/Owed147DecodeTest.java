package com.noop.mgecg;

// FILE VERSION 0.147.0 (19 Dec 2026): (FINAL, 20 Dec) K 1899 / 2031 renewed on purpose (FINAL KWORD): an out-of-range K reads 'the usual value for this copy', never 'learnt'.
// FILE VERSION 0.147.0 (19 Dec 2026): (TESTS-2) NEW. Tests owed after the 0.147.0 fix round (fixD_REPORT 'tests still owed', audit_tests sections 3.1 / 5 / 6) for the decoder side:
//   DecodeCheck's weak identities at their edges (ev120_b21 gx / gy halves and both thresholds, ev120_u17 at 60 and its high byte, ev29_backlog at 131,072 pages, ev63_temps lag 0..3,
//   the event-3 age at exactly 600 s, isR18 / isR26 fed other frames, Ev.of with a long inner length), D1 extras (two K values left after 10 pairs, K outside 1900-2030 never learnt,
//   the edges 1900 / 2030, a re-learn spanning two pulls through the stored state, kInterval edges, a re-sent pair after learning) and the event 63 battery rows of StrapData
//   (instant / smoothed labels with negative currents, the pct > 0 guard, the learnt-K range 1900-2030 and the capacity text). Synthetic bytes only: no serial, no health data.

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class Owed147DecodeTest {
    private Owed147DecodeTest() {}

    static void le(byte[] b, int o, long v, int n) { for (int i = 0; i < n; i++) b[o + i] = (byte) (v >>> (8 * i)); }
    static void f32(byte[] b, int o, float v) { le(b, o, Float.floatToIntBits(v) & 0xFFFFFFFFL, 4); }
    /** A 124-byte R18 (type 47, layout 18) that holds every R18 identity: index, ts, sub-second 0, both pulse-strength bytes lost. */
    static byte[] r18(long idx, long ts) { byte[] f = new byte[124]; f[0] = (byte) 0xAA; f[1] = 1; f[8] = 47; f[9] = 18; le(f, 11, idx, 4); le(f, 15, ts, 4); f[108] = (byte) -128; f[109] = (byte) -128; return f; }
    static byte[] frame(int len, int type, int layout, long idx, long ts) { byte[] f = new byte[len]; f[0] = (byte) 0xAA; f[1] = 1; f[8] = (byte) type; f[9] = (byte) layout; if (len >= 19) { le(f, 11, idx, 4); le(f, 15, ts, 4); } return f; }
    static DecodeCheck.Result get(List<DecodeCheck.Result> rs, String id) { for (DecodeCheck.Result r : rs) if (r.id.equals(id)) return r; return null; }
    static String nb(List<DecodeCheck.Result> rs, String id) { DecodeCheck.Result r = get(rs, id); return r == null ? "none" : r.n + "/" + r.bad; }
    static DecodeCheck.Ev ev(int id, long ts, byte[] in) { return new DecodeCheck.Ev(id, ts, in); }
    static List<DecodeCheck.Result> run(List<byte[]> fr, DecodeCheck.Ev... e) { return DecodeCheck.run(fr, Arrays.asList(e)); }
    static byte[] ev3(long pct10) { byte[] in = new byte[20]; le(in, 1, pct10, 4); return in; }
    static byte[] in63(int u9) { byte[] in = new byte[11]; le(in, 9, u9, 2); return in; }

    public static void main(String[] a) throws Exception {
        T.suite("Owed147DecodeTest");
        ev120b21();
        ev120u17();
        ev29backlog();
        ev63temps();
        ev3age();
        frameFilters();
        evOf();
        d1extras();
        battery63();
        extra();
        System.exit(T.done());
    }

    /** One event 120 (b21 set as given, u17 70 so ev120_u17 holds with b16 0) against a same-second R18 with gravity gx @45 / gy @49. */
    static String b21(float gx, float gy, int b21) {
        long t = 1797600000L; byte[] f = r18(1, t); f32(f, 45, gx); f32(f, 49, gy);
        byte[] in = new byte[32]; in[21] = (byte) b21; le(in, 17, 70, 2);
        List<byte[]> fr = new ArrayList<>(); fr.add(f);
        return nb(run(fr, ev(120, t, in)), "ev120_b21");
    }

    static void ev120b21() {
        T.eq("ev120_b21: |gx| 0.05, |gy| 0.40 -> 1", "1/0", b21(0.05f, 0.40f, 1));
        T.eq("ev120_b21: gy exactly 0.50 is not under 0.50 -> 0", "1/0", b21(0.05f, 0.50f, 0));
        T.eq("ev120_b21: gy exactly 0.50 with b21 1 -> bad", "1/1", b21(0.05f, 0.50f, 1));
        T.eq("ev120_b21: gy -0.50 (absolute value) -> 0", "1/0", b21(0.05f, -0.50f, 0));
        T.eq("ev120_b21: gy 0.49 -> 1", "1/0", b21(0.05f, 0.49f, 1));
        T.eq("ev120_b21: gx exactly 0.10 is not under 0.10 -> 0", "1/0", b21(0.10f, 0.0f, 0));
        T.eq("ev120_b21: gx -0.10 -> 0", "1/0", b21(-0.10f, 0.0f, 0));
        T.eq("ev120_b21: gx 0.099 -> 1", "1/0", b21(0.099f, 0.0f, 1));
        T.eq("ev120_b21: gx 0.20 with gy 0 -> 0 (both halves needed)", "1/0", b21(0.20f, 0.0f, 0));
        T.eq("ev120_b21: gx 0.20 with gy 0 and b21 1 -> bad", "1/1", b21(0.20f, 0.0f, 1));
        T.eq("ev120_b21: gx 0 with gy 0.90 -> 0 (the gy half)", "1/0", b21(0.0f, 0.90f, 0));
        T.eq("ev120_b21: gx 0 with gy 0.90 and b21 1 -> bad", "1/1", b21(0.0f, 0.90f, 1));
        // the offsets: gy is f32 @49 (bytes 49-52), gx f32 @45 (45-48); a read one byte later sees a different number
        long t = 1797600000L; byte[] f = r18(1, t); f32(f, 45, 0.05f); f32(f, 49, 0.90f); f[53] = 0;
        byte[] in = new byte[32]; in[21] = 0; le(in, 17, 70, 2); List<byte[]> fr = new ArrayList<>(); fr.add(f);
        T.eq("ev120_b21: gy read at byte 49 (0.90 -> 0); one byte later it would read a tiny number", "1/0", nb(run(fr, ev(120, t, in)), "ev120_b21"));
        byte[] g = r18(1, t); f32(g, 45, 0.90f); f32(g, 49, 0.0f); byte[] in1 = in.clone(); in1[21] = 0; List<byte[]> fg = new ArrayList<>(); fg.add(g);
        T.eq("ev120_b21: gx read at byte 45 (0.90 -> 0)", "1/0", nb(run(fg, ev(120, t, in1)), "ev120_b21"));
        T.eq("ev120_b21: an event 120 shorter than 23 bytes is not checked", "0/0", nb(run(fr, ev(120, t, new byte[22])), "ev120_b21"));
    }

    static String u17(int u17, int b16) { byte[] in = new byte[32]; le(in, 17, u17, 2); in[16] = (byte) b16; return nb(run(null, ev(120, 1797600000L, in)), "ev120_u17"); }

    static void ev120u17() {
        T.eq("ev120_u17: u17 59 with b16 1 holds", "1/0", u17(59, 1));
        T.eq("ev120_u17: u17 60 with b16 0 holds (60 is not under 60)", "1/0", u17(60, 0));
        T.eq("ev120_u17: u17 60 with b16 1 -> bad", "1/1", u17(60, 1));
        T.eq("ev120_u17: u17 59 with b16 0 -> bad", "1/1", u17(59, 0));
        T.eq("ev120_u17: u17 300 (high byte 1) with b16 0 holds; read from byte 18 it would be 1", "1/0", u17(300, 0));
        T.eq("ev120_u17: u17 276 (low byte 20, high byte 1) with b16 1 -> bad (the high byte counts)", "1/1", u17(276, 1));
        T.eq("ev120_u17: u17 0 with b16 255 holds (b16 read unsigned)", "1/0", u17(0, 255));
    }

    static byte[] ev29(long pages, int u16) { byte[] in = new byte[12]; le(in, 0, pages, 4); le(in, 4, u16, 2); in[8] = 11; return in; }

    static void ev29backlog() {
        long t = 1797010000L;
        T.eq("ev29_backlog: 131,072 pages = 1000", "1/0", nb(run(null, ev(29, t, ev29(131072, 1000))), "ev29_backlog"));
        T.eq("ev29_backlog: 131,071 pages = 999 (rounded down)", "1/0", nb(run(null, ev(29, t, ev29(131071, 999))), "ev29_backlog"));
        T.eq("ev29_backlog: 131,072 pages with 999 -> bad", "1/1", nb(run(null, ev(29, t, ev29(131072, 999))), "ev29_backlog"));
        T.eq("ev29_backlog: 131 pages = 0 (under one per mille)", "1/0", nb(run(null, ev(29, t, ev29(131, 0))), "ev29_backlog"));
        T.eq("ev29_backlog: 132 pages = 1", "1/0", nb(run(null, ev(29, t, ev29(132, 1))), "ev29_backlog"));
        T.eq("ev29_backlog: 8,388,608 pages (byte 2 = 0x80) = 64,000", "1/0", nb(run(null, ev(29, t, ev29(8388608L, 64000))), "ev29_backlog"));
        T.eq("ev29_backlog: a body of exactly 9 bytes is checked, 8 is not", "1/0 0/0", nb(run(null, ev(29, t, Arrays.copyOf(ev29(131072, 1000), 9))), "ev29_backlog") + " " + nb(run(null, ev(29, t, Arrays.copyOf(ev29(131072, 1000), 8))), "ev29_backlog"));
    }

    static void ev63temps() {
        long t = 1797020000L;
        byte[] in = new byte[11]; le(in, 5, 321, 2); le(in, 7, 305, 2);
        String[] lag = new String[6];
        for (int L = 0; L <= 5; L++) { byte[] f = r18(100 + L, t + L); le(f, 71, 321, 2); le(f, 69, 305, 2); List<byte[]> fr = new ArrayList<>(); fr.add(f); lag[L] = nb(run(fr, ev(63, t, in)), "ev63_temps"); }
        T.eq("ev63_temps: the matching R18 alone at lag 0 / 1 / 2 / 3 -> checked, holds; at lag 4 / 5 -> not checked", "1/0 1/0 1/0 1/0 0/0 0/0", String.join(" ", lag));
        byte[] f1 = r18(200, t - 1); le(f1, 71, 321, 2); le(f1, 69, 305, 2); List<byte[]> fb = new ArrayList<>(); fb.add(f1);
        T.eq("ev63_temps: an R18 one second BEFORE the event is not in the window", "0/0", nb(run(fb, ev(63, t, in)), "ev63_temps"));
        byte[] x0 = r18(300, t); le(x0, 71, 999, 2); le(x0, 69, 305, 2); byte[] x4 = r18(304, t + 4); le(x4, 71, 321, 2); le(x4, 69, 305, 2);
        List<byte[]> fx = new ArrayList<>(); fx.add(x0); fx.add(x4);
        T.eq("ev63_temps: a mismatching R18 at lag 0 and a matching one at lag 4 -> bad (lag 4 is outside)", "1/1", nb(run(fx, ev(63, t, in)), "ev63_temps"));
        byte[] y0 = r18(400, t); le(y0, 71, 321, 2); le(y0, 69, 306, 2); byte[] y3 = r18(403, t + 3); le(y3, 71, 321, 2); le(y3, 69, 305, 2);
        List<byte[]> fy = new ArrayList<>(); fy.add(y0); fy.add(y3);
        T.eq("ev63_temps: a mismatch at lag 0 and a match at lag 3 -> holds (any lag 0..3)", "1/0", nb(run(fy, ev(63, t, in)), "ev63_temps"));
        byte[] z = r18(500, t); le(z, 71, 305, 2); le(z, 69, 321, 2); List<byte[]> fz = new ArrayList<>(); fz.add(z);
        T.eq("ev63_temps: @5 = R18 @71 and @7 = R18 @69 (swapped -> bad)", "1/1", nb(run(fz, ev(63, t, in)), "ev63_temps"));
    }

    static void ev3age() {
        long t = 1797030000L;
        byte[] e29 = ev29(5, 0); le(e29, 6, 797, 2);
        T.eq("event 3 600 s before: checked and holds", "1/0", nb(run(null, ev(3, t, ev3(797)), ev(29, t + 600, e29)), "ev29_battery"));
        T.eq("event 3 601 s before: not checked", "0/0", nb(run(null, ev(3, t, ev3(797)), ev(29, t + 601, e29)), "ev29_battery"));
        T.eq("event 3 in the same second: checked", "1/0", nb(run(null, ev(3, t, ev3(797)), ev(29, t, e29)), "ev29_battery"));
        T.eq("ev63_u9: an event 3 600 s before counts the event 63; 601 s does not", "1/0 0/0", nb(run(null, ev(3, t, ev3(797)), ev(63, t + 600, in63(1562))), "ev63_u9") + " " + nb(run(null, ev(3, t, ev3(797)), ev(63, t + 601, in63(1562))), "ev63_u9"));
        T.eq("EV3_MAX_AGE_S", 600L, DecodeCheck.EV3_MAX_AGE_S);
        T.eq("the newest event 3 at or before wins (797 then 790 -> 790)", "1/0", nb(run(null, ev(3, t, ev3(797)), ev(3, t + 100, ev3(790)), ev(29, t + 200, ev29Batt(790))), "ev29_battery"));
    }
    static byte[] ev29Batt(int pct10) { byte[] e = ev29(5, 0); le(e, 6, pct10, 2); return e; }

    static void frameFilters() {
        long t = 1797040000L;
        List<byte[]> fr = new ArrayList<>(); fr.add(r18(1000, t)); fr.add(r18(1001, t + 1));
        byte[][] fakes = { frame(124, 47, 20, 2000, t + 2), frame(124, 48, 18, 2001, t + 3), frame(123, 47, 18, 2002, t + 4), frame(125, 47, 18, 2003, t + 5), frame(88, 47, 18, 2004, t + 6) };
        for (byte[] f : fakes) le(f, 19, 328, 2);      // off the sub-second grid: a frame taken as an R18 would be bad
        List<byte[]> all = new ArrayList<>(fr); for (byte[] f : fakes) all.add(f);
        T.eq("isR18: only 124-byte type 47 layout 18 frames count (layout 20, type 48, 123 / 125 / 88 bytes ignored)", "2/0", nb(DecodeCheck.run(all, null), "r18_subsec"));
        T.ok("isR18 / isR26 direct", DecodeCheck.isR18(r18(1, 1)) && !DecodeCheck.isR18(frame(124, 47, 26, 1, 1)) && !DecodeCheck.isR18(frame(124, 46, 18, 1, 1)) && !DecodeCheck.isR18(frame(88, 47, 18, 1, 1)) && !DecodeCheck.isR18(null)
                && DecodeCheck.isR26(frame(88, 47, 26, 1, 1)) && !DecodeCheck.isR26(frame(124, 47, 26, 1, 1)) && !DecodeCheck.isR26(frame(88, 47, 18, 1, 1)) && !DecodeCheck.isR26(frame(88, 48, 26, 1, 1)) && !DecodeCheck.isR26(null));
        // fake R26 frames that point at a held R18's index: counted only when really an R26 (88 bytes, type 47, layout 26)
        byte[] base = r18(3000, t + 10); f32(base, 41, 0.5f);
        byte[][] r26fakes = { frame(124, 47, 26, 3000, t + 10), frame(88, 48, 26, 3000, t + 10), frame(88, 47, 25, 3000, t + 10), frame(89, 47, 26, 3000, t + 10), frame(87, 47, 26, 3000, t + 10) };
        List<byte[]> f2 = new ArrayList<>(); f2.add(base); for (byte[] g : r26fakes) { System.arraycopy(base, 11, g, 11, 10); f2.add(g); }
        T.eq("isR26: no fake R26 (124 bytes, type 48, layout 25, 89 / 87 bytes) is paired with the R18", "0/0", nb(DecodeCheck.run(f2, null), "r26_dyn_g"));
        byte[] real = frame(88, 47, 26, 3000, t + 10); System.arraycopy(base, 11, real, 11, 10); System.arraycopy(base, 41, real, 75, 4); f2.add(real);
        T.eq("isR26: the real R26 is paired (dyn_g equal)", "1/0", nb(DecodeCheck.run(f2, null), "r26_dyn_g"));
        T.ok("isR16 only for 1,584-byte type 47 layout 16", DecodeCheck.isR16(frame(1584, 47, 16, 1, 1)) && !DecodeCheck.isR16(frame(1583, 47, 16, 1, 1)) && !DecodeCheck.isR16(frame(1584, 47, 18, 1, 1)) && !DecodeCheck.isR16(frame(1584, 46, 16, 1, 1)));
    }

    static byte[] payload(long ts, int declared, int present) { byte[] p = new byte[9 + present]; le(p, 1, ts, 4); le(p, 7, declared, 2); for (int i = 0; i < present; i++) p[9 + i] = (byte) (i + 1); return p; }

    static void evOf() {
        DecodeCheck.Ev e = DecodeCheck.Ev.of(124, payload(1797322575L, 300, 300));
        T.eq("Ev.of: inner length 300 (u16 @7 with its high byte)", 300, e.inner.length);
        T.ok("Ev.of: id, ts (u32 @1) and the inner bytes from byte 9", e.id == 124 && e.ts == 1797322575L && e.inner[0] == 1 && e.inner[299] == (byte) 300);
        T.eq("Ev.of: declared 400, 300 present -> 300 (never past the payload)", 300, DecodeCheck.Ev.of(1, payload(1L, 400, 300)).inner.length);
        T.eq("Ev.of: declared 5, 300 present -> 5", 5, DecodeCheck.Ev.of(1, payload(1L, 5, 300)).inner.length);
        T.eq("Ev.of: declared 256 (high byte only), 300 present -> 256", 256, DecodeCheck.Ev.of(1, payload(1L, 256, 300)).inner.length);
        DecodeCheck.Ev z = DecodeCheck.Ev.of(1, new byte[9]);
        T.ok("Ev.of: a 9-byte payload -> an event with no inner bytes; 8 bytes -> null", z != null && z.inner.length == 0 && DecodeCheck.Ev.of(1, new byte[8]) == null && DecodeCheck.Ev.of(1, null) == null);
        T.eq("Ev.of: ts with the top byte set (u32, not negative)", 0xF0000001L, DecodeCheck.Ev.of(1, payload(0xF0000001L, 0, 0)).ts);
        T.eq("Ev: a null inner becomes empty", 0, new DecodeCheck.Ev(3, 1L, null).inner.length);
    }

    /** Same-second event 3 / event 63 pairs {pct10, u9}, one every 720 s from t0. */
    static List<DecodeCheck.Ev> pairs(int[][] p, long t0) { List<DecodeCheck.Ev> e = new ArrayList<>(); for (int i = 0; i < p.length; i++) { e.add(ev(3, t0 + 720L * i, ev3(p[i][0]))); e.add(ev(63, t0 + 720L * i, in63(p[i][1]))); } return e; }
    /** pct10 levels whose K-interval is exactly [K, K], one per level from 500 up (synthetic battery levels). */
    static int[][] pin(int k, int n) { List<int[]> o = new ArrayList<>(); for (int p = 500; p < 1000 && o.size() < n; p++) { int u = p * k / 1000; int[] iv = DecodeCheck.kInterval(p, u); if (iv != null && iv[0] == k && iv[1] == k) o.add(new int[] { p, u }); } return o.toArray(new int[0][]); }

    static void d1extras() {
        long t0 = 1797600000L;
        // two K values left after 10 and more pairs: not learnt until a pair splits them
        int[][] two = new int[12][]; int q = 0; for (int p = 501; p < 1000 && q < 12; p++) { int u = p * 1960 / 1000; int[] iv = DecodeCheck.kInterval(p, u); if (iv != null && iv[0] == 1959 && iv[1] == 1960) two[q++] = new int[] { p, u }; }
        T.eq("fixture: 12 levels whose K-interval is 1959-1960", 12, q);
        DecodeCheck.K63 k = new DecodeCheck.K63();
        List<DecodeCheck.Result> rs = DecodeCheck.run(null, pairs(two, t0), k, null);
        T.ok("12 pairs that all leave K 1959 or 1960: not learnt (n 12, lo 1959, hi 1960), counted, not bad", k.k == 0 && k.n == 12 && k.lo == 1959 && k.hi == 1960 && "12/0".equals(nb(rs, "ev63_u9")));
        String[] ln = new String[1];
        DecodeCheck.run(null, pairs(new int[][] { { 500, 980 } }, t0 + 720L * 12), k, ln);
        T.ok("the next pair (1960-1961) splits them: learnt 1960 at pair 13", k.k == 1960 && k.n == 13 && ln[0] != null && ln[0].startsWith("DECODE_EV63_K learnt K=1960 from 13 "));
        // K outside 1900-2030: never learnt; the edges 1900 and 2030 are learnt
        for (int kk : new int[] { 1895, 1899, 2031, 2040 }) {
            int[][] pp = pin(kk, 12); DecodeCheck.K63 x = new DecodeCheck.K63();
            List<DecodeCheck.Result> r = DecodeCheck.run(null, pairs(pp, t0), x, null);
            T.ok("12 pairs of K " + kk + " (outside 1900-2030): never learnt, nothing learnt from them (n 0), counted, never bad", pp.length == 12 && x.k == 0 && x.n == 0 && "12/0".equals(nb(r, "ev63_u9")));
        }
        for (int kk : new int[] { 1900, 2030 }) {
            DecodeCheck.K63 x = new DecodeCheck.K63(); DecodeCheck.run(null, pairs(pin(kk, 10), t0), x, null);
            T.eq("10 pairs of K " + kk + " (the range edge): learnt", kk, x.k);
            DecodeCheck.K63 y = new DecodeCheck.K63(); DecodeCheck.run(null, pairs(pin(kk, 9), t0), y, null);
            T.ok("9 pairs of K " + kk + ": not yet (n 9)", y.k == 0 && y.n == 9);
        }
        T.ok("stored K 1899 / 2031 decode as not learnt; 1900 / 2030 as learnt", DecodeCheck.K63.decode("1899").k == 0 && DecodeCheck.K63.decode("2031").k == 0 && DecodeCheck.K63.decode("1900").k == 1900 && DecodeCheck.K63.decode("2030").k == 2030);
        T.ok("learning state with lo 1899 or hi 2031 decodes fresh", DecodeCheck.K63.decode("0 3 1899 1960 5").n == 0 && DecodeCheck.K63.decode("0 3 1950 2031 5").n == 0 && DecodeCheck.K63.decode("0 3 1900 2030 5").n == 3);
        // kInterval edges
        T.eq("kInterval(1000, 1960) = exactly 1960", "[1960, 1960]", Arrays.toString(DecodeCheck.kInterval(1000, 1960)));
        T.eq("kInterval(1000, 65535) = 65535 (no overflow at the u16 top)", "[65535, 65535]", Arrays.toString(DecodeCheck.kInterval(1000, 65535)));
        T.ok("kInterval: no integer K fits (pct10 3000, u9 1) -> null; u9 negative -> null; pct10 negative -> null", DecodeCheck.kInterval(3000, 1) == null && DecodeCheck.kInterval(500, -1) == null && DecodeCheck.kInterval(-5, 10) == null);
        T.eq("kInterval(1, 0) = 0..999 (pct10 0.1 %)", "[0, 999]", Arrays.toString(DecodeCheck.kInterval(1, 0)));
        T.eq("kInterval(1001, 1962)", "[1961, 1961]", Arrays.toString(DecodeCheck.kInterval(1001, 1962)));
        DecodeCheck.K63 big = new DecodeCheck.K63(); DecodeCheck.run(null, pairs(new int[][] { { 1000, 65535 } }, t0), big, null);
        T.ok("a pair at u9 65535 fits no K in range: teaches nothing", big.n == 0 && big.k == 0);
        // pct10 0 in a pull: counted (an event 3 is held), never a division
        T.eq("event 3 at 0.0 %: the event 63 is counted, not bad, nothing learnt", "1/0", nb(DecodeCheck.run(null, pairs(new int[][] { { 0, 0 } }, t0), new DecodeCheck.K63(), null), "ev63_u9"));
        // a re-learn spanning two pulls through the stored state (9 misses, the state stored, 3 more misses in the next pull)
        int[][] k1970 = pin(1970, 12);
        DecodeCheck.K63 s = DecodeCheck.K63.decode("1960");
        List<DecodeCheck.Result> r1 = DecodeCheck.run(null, pairs(Arrays.copyOf(k1970, 9), t0), s, null);
        String stored = s.encode();
        T.ok("re-learn: 9 misses -> 9 bad, K still 1960, the candidate stored '1960 9 1970 1970 lastTs'", "9/9".equals(nb(r1, "ev63_u9")) && s.k == 1960 && stored.equals("1960 9 1970 1970 " + (t0 + 720L * 8)));
        DecodeCheck.K63 s2 = DecodeCheck.K63.decode(stored); String[] l2 = new String[1];
        List<DecodeCheck.Ev> rest = pairs(k1970, t0).subList(16, 24);      // pairs 9-12 (the 9th re-sent by the next pull)
        List<DecodeCheck.Result> r2 = DecodeCheck.run(null, rest, s2, l2);
        T.ok("re-learn: the next pull (the 9th pair re-sent, not counted twice by the learner) changes K to 1970 at the 10th miss; DECODE_K_CHANGED", s2.k == 1970 && s2.changedFrom == 1960 && l2[0] != null && l2[0].startsWith("DECODE_K_CHANGED K 1960 -> 1970 from 10 ") && s2.encode().equals("1970"));
        T.eq("re-learn: in that pull the re-sent 9th and the 10th were checked against 1960 (bad), the two after against 1970", "4/2", nb(r2, "ev63_u9"));
        // after learning, a re-sent pair (ts <= lastTs) does not build a candidate
        DecodeCheck.K63 kr = DecodeCheck.K63.decode("1960"); kr.lastTs = t0 + 720L * 20;
        DecodeCheck.run(null, pairs(Arrays.copyOf(k1970, 5), t0), kr, null);
        T.ok("after learning: pairs older than the newest used (re-sent) build no candidate", kr.k == 1960 && kr.cn == 0);
        // relearn needs the same second: an event 3 a second before each event 63 is checked (bad) but builds no candidate
        DecodeCheck.K63 kn = DecodeCheck.K63.decode("1960"); List<DecodeCheck.Ev> lag = new ArrayList<>();
        for (int i = 0; i < 12; i++) { lag.add(ev(3, t0 + 720L * i, ev3(k1970[i][0]))); lag.add(ev(63, t0 + 720L * i + 1, in63(k1970[i][1]))); }
        List<DecodeCheck.Result> rn = DecodeCheck.run(null, lag, kn, null);
        T.ok("after learning: event 3 one second before each event 63 -> 12 checked, 12 bad, no candidate, K kept", "12/12".equals(nb(rn, "ev63_u9")) && kn.k == 1960 && kn.cn == 0);
        T.ok("the learning constants: 1900-2030, 10 pairs", DecodeCheck.K63_MIN == 1900 && DecodeCheck.K63_MAX == 2030 && DecodeCheck.K63_LEARN_N == 10);
        T.ok("k63Key: 12 hex of SHA-256, the same strap gives the same key, the plain key never holds a serial", DecodeCheck.k63Key("AB12").length() == "decode.ev63_k.".length() + 12 && DecodeCheck.k63Key("AB12").equals(DecodeCheck.k63Key("AB12")) && !DecodeCheck.k63Key("AB12").contains("AB12"));
    }

    static String[] find(List<String[]> rows, String label) { for (String[] x : rows) if (label.equals(x[1])) return x; return null; }
    static byte[] e63(int inst, int ema, int rem) { byte[] in = new byte[12]; in[0] = 3; le(in, 1, inst & 0xFFFF, 2); le(in, 3, ema & 0xFFFF, 2); le(in, 5, 312, 2); le(in, 7, 287, 2); le(in, 9, rem, 2); return in; }

    static void battery63() {
        long ts = 1765400000L;
        List<String[]> r = StrapData.battery63Rows(e63(-12598, 5, 1285), ts, ts + 60, 65.6, 0L, 1960);
        T.eq("instant row: bytes 1-2 signed, 0.01 mA (-125.98)", "-125.98 mA", find(r, StrapData.CUR_NOW_LABEL)[2]);
        T.eq("smoothed row: bytes 3-4 (+0.05)", "+0.05 mA", find(r, StrapData.CUR_SMOOTH_LABEL)[2]);
        T.ok("the instant note says 'at that moment', the smoothed note 'about 16 s' (EMA); neither says average", find(r, StrapData.CUR_NOW_LABEL)[3].startsWith("bytes 1-2, 0.01 mA: the current at that moment") && find(r, StrapData.CUR_SMOOTH_LABEL)[3].equals("bytes 3-4, 0.01 mA: the same current smoothed over about 16 s")
                && !find(r, StrapData.CUR_NOW_LABEL)[3].contains("average") && !find(r, StrapData.CUR_SMOOTH_LABEL)[3].contains("average"));
        T.eq("labels", "Current now|Current, smoothed (about 16 s)", StrapData.CUR_NOW_LABEL + "|" + StrapData.CUR_SMOOTH_LABEL);
        List<String[]> r2 = StrapData.battery63Rows(e63(0x7FFF, -32768, 65535), ts, ts, Double.NaN, 0L, 0);
        T.ok("the i16 extremes: +327.67 / -327.68 mA; remaining 65535 (about 6553.5 mAh)", "+327.67 mA".equals(find(r2, StrapData.CUR_NOW_LABEL)[2]) && "-327.68 mA".equals(find(r2, StrapData.CUR_SMOOTH_LABEL)[2]) && "65535 (about 6553.5 mAh)".equals(find(r2, "Remaining capacity")[2]));
        T.eq("remaining capacity value: 1285 (about 128.5 mAh)", "1285 (about 128.5 mAh)", find(r, "Remaining capacity")[2]);
        T.ok("capacity text: K 1960, full capacity 196.0 mAh, learnt by the decode check", find(r, "Remaining capacity")[3].equals(StrapData.REM_NOTE + " (this strap: K 1960, full capacity 196.0 mAh, learnt by the decode check)"));
        T.ok("REM_NOTE: worked out from the battery %, not measured", StrapData.REM_NOTE.startsWith("bytes 9-10, 0.1 mAh: worked out by the strap from its battery %") && StrapData.REM_NOTE.contains("not measured separately"));
        // the learnt K is used only inside 1900-2030
        String[] ks = new String[5]; int[] kv = { 1899, 1900, 2030, 2031, -1 };
        for (int i = 0; i < kv.length; i++) ks[i] = find(StrapData.battery63Rows(e63(100, 100, 1285), ts, ts, 65.6, 0L, kv[i]), "Remaining capacity")[3];
        int dk = StrapData.defaultK(); String usual = String.format(java.util.Locale.UK, "(this strap: K %d, full capacity %.1f mAh, the usual value for this copy)", dk, dk / 10.0);
        String usualK = String.format(java.util.Locale.UK, "(this strap: K %d, full capacity %.1f mAh", dk, dk / 10.0);
        // FINAL KWORD (main session) renewed on purpose (diff read): an out-of-range K now also SAYS the usual value (was only "contains(usualK)", with 'learnt by the decode check' after it)
        T.ok("K 1899 -> the copy's usual K, called the usual value (out of range; learntK() never gives one: K63.decode keeps 0 or 1900-2030)", ks[0].endsWith(usual));
        T.ok("K 1900 -> learnt, full capacity 190.0 mAh", ks[1].endsWith("(this strap: K 1900, full capacity 190.0 mAh, learnt by the decode check)"));
        T.ok("K 2030 -> learnt, full capacity 203.0 mAh", ks[2].endsWith("(this strap: K 2030, full capacity 203.0 mAh, learnt by the decode check)"));
        T.ok("K 2031 / -1 -> the copy's usual K, called the usual value (FINAL KWORD renewed on purpose: K 2031 endsWith(usual), was contains(usualK))", ks[3].endsWith(usual) && ks[3].contains(usualK) && ks[4].endsWith(usual));
        T.ok("K 2031: the ratio note names the usual K, not 2031", find(StrapData.battery63Rows(e63(100, 100, 1285), ts, ts, 65.6, 0L, 2031), "Remaining / battery %")[3].contains(String.format(java.util.Locale.UK, "%.2f for K %d", dk / 100.0, dk)));
        // the ratio row only with a battery % above 0
        T.ok("battery % 0 -> no ratio row (never a division by 0)", find(StrapData.battery63Rows(e63(100, 100, 1285), ts, ts, 0.0, 0L, 1960), "Remaining / battery %") == null);
        T.ok("battery % 0.5 -> a ratio row (any level above 0)", find(StrapData.battery63Rows(e63(100, 100, 10), ts, ts, 0.5, 0L, 1960), "Remaining / battery %") != null);
        T.ok("the report's time 1 (above 0) is shown", find(StrapData.battery63Rows(e63(100, 100, 1306), ts, ts, 66.3, 1L, 1970), "Remaining / battery %")[3].contains("(" + StrapData.clock(1L) + ")"));
        T.ok("no body (null) -> 'none stored yet'", "none stored yet".equals(StrapData.battery63Rows(null, ts, ts, 65.6, 0L, 1960).get(0)[2]));
        T.ok("battery % NaN or negative -> no ratio row", find(StrapData.battery63Rows(e63(100, 100, 1285), ts, ts, Double.NaN, 0L, 1960), "Remaining / battery %") == null && find(StrapData.battery63Rows(e63(100, 100, 1285), ts, ts, -1.0, 0L, 1960), "Remaining / battery %") == null);
        String[] ratio = find(StrapData.battery63Rows(e63(100, 100, 1306), ts, ts, 66.3, 0L, 1970), "Remaining / battery %");
        T.ok("ratio 1306 / 66.3 = 19.70 (two decimals), note: remaining 1306 / battery 66.3 %, 19.70 for K 1970, no clock without its time", ratio != null && "19.70".equals(ratio[2]) && ratio[3].startsWith("remaining 1306 / battery 66.3 % of the newest condition report; a fixed factor per strap: full capacity / 100 = 19.70 for K 1970"));
        String[] rt = find(StrapData.battery63Rows(e63(100, 100, 1306), ts, ts, 66.3, ts - 30, 1970), "Remaining / battery %");
        T.ok("with the report's time: its clock in brackets", rt[3].startsWith("remaining 1306 / battery 66.3 % of the newest condition report (" + StrapData.clock(ts - 30) + ")"));
        T.ok("no '21.9' / '220 mAh' / 'not a fixed factor' in any row", !String.valueOf(rowsText(r)).contains("21.9") && !rowsText(r).contains("220 mAh") && !rowsText(r).contains("not a fixed factor"));
        // received row, short bodies
        T.ok("received row: clock and age (60 s ago); a future time reads 0 s", "60 s ago".equals(find(r, "Received")[3]) && StrapData.clock(ts).equals(find(r, "Received")[2]) && "0 s ago".equals(find(StrapData.battery63Rows(e63(1, 1, 1), ts, ts - 50, Double.NaN, 0L, 0), "Received")[3]));
        T.ok("a body of 10 bytes -> 'none stored yet'; 11 bytes -> the rows", "none stored yet".equals(StrapData.battery63Rows(new byte[10], ts, ts, Double.NaN, 0L, 0).get(0)[2]) && StrapData.battery63Rows(new byte[11], ts, ts, Double.NaN, 0L, 0).size() == 6);
        T.eq("rows in order", "Received|Remaining capacity|Remaining / battery %|Current now|Current, smoothed (about 16 s)|Cell temperature|Board temperature (near skin)", labels(r));
        T.ok("every row in the STRAP BATTERY (EVENT 63) group", allGroup(r, "STRAP BATTERY (EVENT 63)"));
    }
    static String rowsText(List<String[]> r) { StringBuilder b = new StringBuilder(); for (String[] x : r) b.append(String.join("|", x)).append('\n'); return b.toString(); }
    static String labels(List<String[]> r) { StringBuilder b = new StringBuilder(); for (String[] x : r) b.append(b.length() > 0 ? "|" : "").append(x[1]); return b.toString(); }
    static boolean allGroup(List<String[]> r, String g) { for (String[] x : r) if (!g.equals(x[0])) return false; return !r.isEmpty(); }
    /** An R16 frame (1,584 B, type 47, layout 16): q b21, flags b22, result b23, state b24, progress b25, mask b26, hr b27, samples 250. */
    static byte[] r16(long idx, long ts, int q, int b22, int res, int pg, int mask, int hr) {
        byte[] f = new byte[1584]; f[0] = (byte) 0xAA; f[8] = 47; f[9] = 16; f[10] = 0x03; le(f, 11, idx, 4); le(f, 15, ts, 4);
        f[21] = (byte) q; f[22] = (byte) b22; f[23] = (byte) res; f[24] = 1; f[25] = (byte) pg; f[26] = (byte) mask; f[27] = (byte) hr; le(f, 32, 250, 2); return f;
    }
    static byte[] dr(long wr, long rd, long ring, long free) { byte[] d = new byte[84]; d[0] = (byte) 0xAA; d[8] = 0x24; d[10] = 34; d[12] = 1; le(d, 22, wr, 4); le(d, 26, rd, 4); le(d, 34, ring, 4); le(d, 42, free, 4); return d; }

    /** Edges found by the audit tool's surviving mutants at e3a987e. */
    static void extra() {
        long t = 1797800000L;
        T.ok("K63.decode: a candidate with chi exactly 2030 / clo exactly 1900 is kept", DecodeCheck.K63.decode("1960 3 1960 2030 5").cn == 3 && DecodeCheck.K63.decode("1960 3 1900 1965 5").cn == 3);
        int[][] k1970 = pin(1970, 3);
        DecodeCheck.K63 ke = DecodeCheck.K63.decode("1960"); ke.lastTs = t;
        DecodeCheck.run(null, pairs(new int[][] { k1970[0] }, t), ke, null);
        T.ok("after learning: a pair at exactly the newest used second is not counted again (no candidate)", ke.cn == 0);
        DecodeCheck.K63 k0 = new DecodeCheck.K63(); k0.lastTs = t;
        DecodeCheck.run(null, pairs(pin(1960, 1), t), k0, null);
        T.ok("learning: a pair at exactly lastTs is not used", k0.n == 0);
        // an empty 'learnt' array is never written into (no exception), for a learnt and for a changed K
        boolean ok = true;
        try { DecodeCheck.run(null, pairs(pin(1960, 10), t), new DecodeCheck.K63(), new String[0]); DecodeCheck.run(null, pairs(pin(1970, 10), t), DecodeCheck.K63.decode("1960"), new String[0]); } catch (RuntimeException e) { ok = false; }
        T.ok("run(): learnt = new String[0] is left alone when K is learnt or changed", ok);
        // event 3 of exactly 5 bytes (00 | pct10) is the battery level
        byte[] e29 = new byte[12]; le(e29, 6, 797, 2); e29[8] = 11;
        byte[] e3 = new byte[5]; le(e3, 1, 797, 4);
        T.eq("an event 3 of exactly 5 bytes gives the level (event 29 battery checked)", "1/0", nb(run(null, ev(3, t, e3), ev(29, t + 10, e29)), "ev29_battery"));
        T.eq("an event 3 of 4 bytes is not a level", "0/0", nb(run(null, ev(3, t, new byte[4]), ev(29, t + 10, e29)), "ev29_battery"));
        // ev63_temps: one of the two fields off is bad
        byte[] in = new byte[11]; le(in, 5, 321, 2); le(in, 7, 305, 2);
        byte[] a = r18(1, t); le(a, 71, 321, 2); le(a, 69, 306, 2); List<byte[]> fa = new ArrayList<>(); fa.add(a);
        byte[] b = r18(1, t); le(b, 71, 322, 2); le(b, 69, 305, 2); List<byte[]> fb = new ArrayList<>(); fb.add(b);
        T.eq("ev63_temps: @5 matches, @7 off -> bad; @5 off, @7 matches -> bad", "1/1 1/1", nb(run(fa, ev(63, t, in)), "ev63_temps") + " " + nb(run(fb, ev(63, t, in)), "ev63_temps"));
        // r16_verdict: hr 1 with result 1 is bad (1-49 is result 3); hr 49 / 50 edges
        List<byte[]> v = new ArrayList<>(); v.add(r16(10, t, 3, 0x0E, 1, 100, 0, 1));
        T.eq("r16_verdict: result 1 with hr 1 -> bad", "1/1", nb(DecodeCheck.run(v, null), "r16_verdict"));
        List<byte[]> v49 = new ArrayList<>(); v49.add(r16(10, t, 3, 0x0E, 1, 100, 0, 49)); List<byte[]> v50 = new ArrayList<>(); v50.add(r16(10, t, 3, 0x0E, 1, 100, 0, 50));
        T.eq("r16_verdict: result 1 at hr 49 -> bad, at 50 -> holds", "1/1 1/0", nb(DecodeCheck.run(v49, null), "r16_verdict") + " " + nb(DecodeCheck.run(v50, null), "r16_verdict"));
        List<byte[]> v99 = new ArrayList<>(); v99.add(r16(10, t, 3, 0x0E, 5, 100, 0, 99)); List<byte[]> v100 = new ArrayList<>(); v100.add(r16(10, t, 3, 0x0E, 5, 100, 0, 100));
        T.eq("r16_verdict: result 5 at hr 99 -> bad, at 100 -> holds", "1/1 1/0", nb(DecodeCheck.run(v99, null), "r16_verdict") + " " + nb(DecodeCheck.run(v100, null), "r16_verdict"));
        // r16_progress: two records in the same second (dt 0) are still a step
        List<byte[]> p = new ArrayList<>(); p.add(r16(20, t, 3, 0x0A, 0, 10, 0, 0)); p.add(r16(21, t, 3, 0x0A, 0, 20, 0, 0));
        T.eq("r16_progress: records 1 s apart or in the same second are steps (10 -> 20 skips one: bad)", "3/1", nb(DecodeCheck.run(p, null), "r16_progress"));
        List<byte[]> p4 = new ArrayList<>(); p4.add(r16(20, t, 3, 0x0A, 0, 10, 0, 0)); p4.add(r16(21, t + 4, 3, 0x0A, 0, 20, 0, 0));
        T.eq("r16_progress: 4 s apart is not a step (only the values checked)", "2/0", nb(DecodeCheck.run(p4, null), "r16_progress"));
        // event 117 states only from event 117 (an event 3 is not a charging state)
        byte[] i110 = { 1, 1, 0, 0, 0, 0, 0, 0 }; byte[] e3b = new byte[14]; e3b[1] = 5;
        T.eq("ev110_b3_117: no event 117 held (only an event 3) -> not checked", "0/0", nb(run(null, ev(3, t - 60, e3b), ev(110, t, i110)), "ev110_b3_117"));
        byte[] f118 = new byte[40]; f118[0] = 1; f118[39] = 2;
        byte[] c119 = new byte[40]; c119[0] = 1; le(c119, 21, Float.floatToIntBits(10.0f) & 0xFFFFFFFFL, 4);
        T.eq("ev119_tail q sum: only with a complete event 118 (byte 0 = 2): a 118 with byte 0 = 1 is none", "1/0", nb(run(null, ev(118, t, f118), ev(119, t, c119)), "ev119_tail"));
        // ev3_pack: a body of exactly 10 bytes is checked
        byte[] f = r18(30, t); f[10] = 2; List<byte[]> ff = new ArrayList<>(); ff.add(f); byte[] p10 = new byte[10]; p10[9] = 1;
        T.eq("ev3_pack: a 10-byte event 3 is checked, 9 bytes not", "1/0 0/0", nb(run(ff, ev(3, t, p10)), "ev3_pack") + " " + nb(run(ff, ev(3, t, java.util.Arrays.copyOf(p10, 9))), "ev3_pack"));
        // ev124: act 1 with stream 4, act 3 with stream 5
        byte[] e124 = new byte[12]; e124[0] = 1; e124[1] = 1; e124[2] = 1; e124[3] = 4; le(e124, 4, 532, 2); le(e124, 8, Float.floatToIntBits(0.4f) & 0xFFFFFFFFL, 4);
        byte[] e124b = e124.clone(); e124b[1] = 3; e124b[3] = 5;
        T.eq("ev124_layout: act 1 stream 4 and act 3 stream 5 hold", "1/0 1/0", nb(run(null, ev(124, t, e124)), "ev124_layout") + " " + nb(run(null, ev(124, t, e124b)), "ev124_layout"));
        // ev120_b25: k may equal b22 (b25 = 128)
        byte[] j120 = new byte[32]; j120[22] = 7; j120[25] = (byte) 128; le(j120, 17, 70, 2);
        T.eq("ev120_b25: b25 128 = floor(128 x 7 / 7) holds", "1/0", nb(run(null, ev(120, t, j120)), "ev120_b25"));
        // dr34_free when the write pointer has wrapped
        T.eq("dr34_free: write 100 behind read 131,000 on a 131,072 ring (172 behind) holds", "1/0", nb(DecodeCheck.run(null, null, null, null, dr(100, 131000, 131072, 15L * (131072 - 172))), "dr34_free"));
        T.eq("dr34_free: equal pointers -> nothing behind", "1/0", nb(DecodeCheck.run(null, null, null, null, dr(500, 500, 131072, 15L * 131072)), "dr34_free"));
        T.ok("k112: no event 112 (null) -> \"\"", DecodeCheck.k112(1960, null).isEmpty() && DecodeCheck.k112(-5, new byte[] { 1, 0, 0, (byte) 0xA8, 0x07 }).isEmpty() && DecodeCheck.k112(1960, new byte[] { 1, 0, 0, (byte) 0xA8, 0x07 }).equals(" event 112 full capacity 1960 (the same)"));
    }
}
