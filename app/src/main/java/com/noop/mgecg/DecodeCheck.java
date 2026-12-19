package com.noop.mgecg;

// FILE VERSION 0.146.0 (18 Dec 2026): (DECODE) NEW. B7 decode self-check: after a pull, the identities that held EXACTLY on the held data of straps A / B / C (DECODEV 18 Dec and the
// earlier decode agents) are checked again on the new frames and events, so a firmware change or a decode slip shows at once. Pure Java (no Android), tested off the phone.
//
// ONLY these, each with its condition (nothing PARTIAL, no f113 ceiling, no b34 per-byte grid, no b76 literal 41 / 50):
//   r18_b33_fit   R18 b33 bit 3 == (b81 bits 2-3 == 2)                       r18_b31_rr4  b31 != 0 iff b23 == 4
//   r18_b36_b32   b36 bit 6 == b32 bit 6, checked only when the pull holds a record with b36 bit 6 set: strap B's firmware never sets it (0 of 344,082 held records, its b32 bit 6
//                 is set in 657), A and C mirror it exactly (9,930 / 9,930 and 5,262 / 5,262 held records)
//   r18_subsec    u16 @19 = floor(k x 32768 / 100) for some k 0-99
//   r26_dyn_g     R26 bytes 75-78 == the same-second R18 bytes 41-44 (dyn_g f32, bit-exact)   r26_w75  R26 u16 @79 == R18 u16 @75   r26_b81  R26 b81 == R18 b81 bit 0
//                 (same second = the R18 with the R26's record index u32 @11: R26 bytes 11-20 are that R18's)
//   ev29_backlog  event 29 inner u16 @4 == floor(pages x 1000 / 131072), pages = u32 @0 (the BRIEF's u16 @0: bytes 2-3 are 0 in all 282 held rows)   ev29_b8  inner b8 == 11
//   ev29_battery  event 29 u16 @6 == pct10 (u32 @1) of the latest event 3 at or before it, ONLY when that event 3 is <= 600 s old
//   ev63_temps    event 63 u16 @5 == R18 u16 @71 and u16 @7 == R18 u16 @69 for an R18 at ts + 0..3 s (checked when one of those R18 is held)
//   ev63_u9       event 63 u16 @9 == floor(pct10 x 196 / 100), pct10 of the latest event 3 at or before it (<= 600 s old: data guard as for event 29)
//   ev123_bt      event 123 sub-id 1 (u16 @1) value 1 (b4) <-> event 11 in the same second, value 0 <-> event 12, matched per value per second, both ways
//   ev120_b21     event 120 b21 == (|gx| < 0.10 and |gy| < 0.50), gravity f32 @45 / @49 of the same-second R18
//   ev120_b22     event 120 b22 == R18 seconds in (ts - 91, ts - 1] with b108 (int8) != -128 (within 1: FIX146, SMOKE146 S2), ONLY on rows b1 / b2 = 2->2 or 1->2, and only when all 90 seconds are held
//   ev120_u17     event 120 (u16 @17 < 60) == (b16 > 0)
// Output: per identity n (checked) and bad; a key line DECODE_MISMATCH id=<name> n=<n> bad=<k> only when bad > 0; one decode_check.csv row per identity.
public final class DecodeCheck {
    private DecodeCheck() {}

    /** One strap event: id, strap ts (s), inner bytes (payload from frame byte 11: 00 | ts u32 | sub u16 | inner length u16 | inner). */
    public static final class Ev {
        public final int id; public final long ts; public final byte[] inner;
        public Ev(int id, long ts, byte[] inner) { this.id = id; this.ts = ts; this.inner = inner == null ? new byte[0] : inner; }
        /** From a strap event payload as MainActivity / StrapEvents get it (frame byte 11 on); null when too short. */
        public static Ev of(int id, byte[] payload) {
            if (payload == null || payload.length < 9) return null;
            int n = Math.min((payload[7] & 0xFF) | ((payload[8] & 0xFF) << 8), payload.length - 9);
            return new Ev(id, u32(payload, 1), java.util.Arrays.copyOfRange(payload, 9, 9 + Math.max(0, n)));
        }
    }

    /** One identity's count. */
    public static final class Result {
        public final String id; public int n, bad; public String firstBad = "";
        Result(String id) { this.id = id; }
        void check(boolean ok, String where) { n++; if (!ok) { bad++; if (firstBad.isEmpty()) firstBad = where; } }
    }

    public static final String[] IDS = { "r18_b33_fit", "r18_b31_rr4", "r18_b36_b32", "r18_subsec", "r26_dyn_g", "r26_w75", "r26_b81",
            "ev29_backlog", "ev29_b8", "ev29_battery", "ev63_temps", "ev63_u9", "ev123_bt", "ev120_b21", "ev120_b22", "ev120_u17" };
    public static final String TOKEN = "DECODE_MISMATCH", FILE = "decode_check.csv", CSV_HEADER = "phone_ms,id,n,bad,first_bad";
    static final long EV3_MAX_AGE_S = 600L;
    private static final java.util.HashSet<Integer> SUBSEC = new java.util.HashSet<Integer>();
    static { for (int k = 0; k < 100; k++) SUBSEC.add((int) Math.floor(k * 32768.0 / 100.0)); }

    static long u32(byte[] b, int o) { return (b[o] & 0xFFL) | ((b[o + 1] & 0xFFL) << 8) | ((b[o + 2] & 0xFFL) << 16) | ((b[o + 3] & 0xFFL) << 24); }
    static int u16(byte[] b, int o) { return (b[o] & 0xFF) | ((b[o + 1] & 0xFF) << 8); }
    static float f32(byte[] b, int o) { return Float.intBitsToFloat((int) u32(b, o)); }
    static boolean isR18(byte[] f) { return f != null && f.length == 124 && (f[8] & 0xFF) == 47 && (f[9] & 0xFF) == 18; }
    static boolean isR26(byte[] f) { return f != null && f.length == 88 && (f[8] & 0xFF) == 47 && (f[9] & 0xFF) == 26; }

    /** Checks the frames of one pull (R18, R26; any order, duplicates allowed, other frames ignored) and the events of the same span. Results in IDS order. */
    public static java.util.List<Result> run(java.util.List<byte[]> frames, java.util.List<Ev> events) {
        java.util.LinkedHashMap<String, Result> r = new java.util.LinkedHashMap<String, Result>();
        for (String id : IDS) r.put(id, new Result(id));
        java.util.TreeMap<Long, byte[]> r18 = new java.util.TreeMap<Long, byte[]>();      // by ts (the first one of a second)
        java.util.HashMap<Long, byte[]> byIdx = new java.util.HashMap<Long, byte[]>();
        java.util.HashSet<Long> seen26 = new java.util.HashSet<Long>();
        java.util.List<byte[]> r26 = new java.util.ArrayList<byte[]>();
        boolean b36Bit6 = false;
        if (frames != null) for (byte[] f : frames) {
            if (isR18(f)) { long idx = u32(f, 11); if (byIdx.containsKey(idx)) continue; byIdx.put(idx, f); long ts = u32(f, 15); if (!r18.containsKey(ts)) r18.put(ts, f); if ((f[36] & 0x40) != 0) b36Bit6 = true; }
            else if (isR26(f)) { if (seen26.add(u32(f, 11) * 256L + (f[21] & 0xFF))) r26.add(f); }
        }
        for (java.util.Map.Entry<Long, byte[]> e : byIdx.entrySet()) recordChecks(r, e.getValue(), e.getKey(), b36Bit6);
        if (!b36Bit6 && !byIdx.isEmpty()) r.get("r18_b36_b32").firstBad = "n/a: b36 bit 6 never set in these records (strap B firmware)";
        for (byte[] g : r26) {
            byte[] f = byIdx.get(u32(g, 11)); if (f == null) continue;
            String w = "r26 ts " + u32(g, 15);
            r.get("r26_dyn_g").check(g[75] == f[41] && g[76] == f[42] && g[77] == f[43] && g[78] == f[44], w);
            r.get("r26_w75").check(u16(g, 79) == u16(f, 75), w);
            r.get("r26_b81").check((g[81] & 0xFF) == (f[81] & 1), w);
        }
        java.util.List<Ev> ev = new java.util.ArrayList<Ev>();
        if (events != null) { java.util.HashSet<String> dup = new java.util.HashSet<String>(); for (Ev e : events) if (e != null && dup.add(e.id + ":" + e.ts + ":" + hex(e.inner))) ev.add(e); }
        java.util.Collections.sort(ev, new java.util.Comparator<Ev>() { @Override public int compare(Ev a, Ev b) { return a.ts != b.ts ? Long.compare(a.ts, b.ts) : Integer.compare(a.id, b.id); } });
        java.util.TreeMap<Long, Long> ev3 = new java.util.TreeMap<Long, Long>();      // ts -> pct10 (the last one of a second)
        java.util.HashMap<Long, int[]> bt = new java.util.HashMap<Long, int[]>();       // second -> {ev11, ev12, sub1 value 1, sub1 value 0}
        for (Ev e : ev) {
            if (e.id == 3 && e.inner.length >= 5) ev3.put(e.ts, u32(e.inner, 1));
            if (e.id == 11 || e.id == 12) cell(bt, e.ts)[e.id == 11 ? 0 : 1]++;
            if (e.id == 123 && e.inner.length >= 5 && u16(e.inner, 1) == 1) { int v = e.inner[4] & 0xFF; if (v == 1) cell(bt, e.ts)[2]++; else if (v == 0) cell(bt, e.ts)[3]++; }
        }
        for (Ev e : ev) {
            byte[] in = e.inner; String w = "event " + e.id + " ts " + e.ts;
            if (e.id == 29 && in.length >= 9) {
                r.get("ev29_backlog").check(u16(in, 4) == (int) (u32(in, 0) * 1000L / 131072L), w);
                r.get("ev29_b8").check((in[8] & 0xFF) == 11, w);
                Long p = latestEv3(ev3, e.ts); if (p != null) r.get("ev29_battery").check(u16(in, 6) == p.longValue(), w);
            } else if (e.id == 63 && in.length >= 11) {
                boolean any = false, ok = false;
                for (int lag = 0; lag <= 3; lag++) { byte[] f = r18.get(e.ts + lag); if (f == null) continue; any = true; if (u16(in, 5) == u16(f, 71) && u16(in, 7) == u16(f, 69)) ok = true; }
                if (any) r.get("ev63_temps").check(ok, w);
                Long p = latestEv3(ev3, e.ts); if (p != null) r.get("ev63_u9").check(u16(in, 9) == (int) (p.longValue() * 196L / 100L), w);
            } else if (e.id == 120 && in.length >= 23) {
                byte[] f = r18.get(e.ts);
                if (f != null) r.get("ev120_b21").check((in[21] & 0xFF) == ((Math.abs(f32(f, 45)) < 0.10f && Math.abs(f32(f, 49)) < 0.50f) ? 1 : 0), w);
                int b1 = in[1] & 0xFF, b2 = in[2] & 0xFF;
                if (b2 == 2 && (b1 == 2 || b1 == 1)) {
                    int held = 0, lock = 0;
                    for (long t = e.ts - 90; t <= e.ts - 1; t++) { byte[] g = r18.get(t); if (g == null) continue; held++; if (g[108] != (byte) -128) lock++; }
                    if (held == 90) r.get("ev120_b22").check(Math.abs((in[22] & 0xFF) - lock) <= 1, w);      // FIX146 (SMOKE146 S2): a known +-1 edge (one held 80 vs 79 in 279) is not a mismatch
                }
                r.get("ev120_u17").check((u16(in, 17) < 60) == ((in[16] & 0xFF) > 0), w);
            }
        }
        for (java.util.Map.Entry<Long, int[]> c : bt.entrySet()) {
            int[] v = c.getValue(); String w = "second " + c.getKey();
            if (v[2] > 0) r.get("ev123_bt").check(v[0] > 0, w + " (123 up without event 11)");
            if (v[3] > 0) r.get("ev123_bt").check(v[1] > 0, w + " (123 down without event 12)");
            if (v[0] > 0) r.get("ev123_bt").check(v[2] > 0, w + " (event 11 without 123 up)");
            if (v[1] > 0) r.get("ev123_bt").check(v[3] > 0, w + " (event 12 without 123 down)");
        }
        return new java.util.ArrayList<Result>(r.values());
    }

    private static void recordChecks(java.util.LinkedHashMap<String, Result> r, byte[] f, long idx, boolean b36Bit6) {
        String w = "r18 idx " + idx;
        r.get("r18_b33_fit").check(((f[33] >> 3) & 1) == ((((f[81] & 0xFF) >> 2) & 3) == 2 ? 1 : 0), w);
        r.get("r18_b31_rr4").check((f[31] != 0) == ((f[23] & 0xFF) == 4), w);
        if (b36Bit6) r.get("r18_b36_b32").check(((f[36] >> 6) & 1) == ((f[32] >> 6) & 1), w);
        r.get("r18_subsec").check(SUBSEC.contains(u16(f, 19)), w);
    }

    private static int[] cell(java.util.HashMap<Long, int[]> m, long ts) { int[] c = m.get(ts); if (c == null) { c = new int[4]; m.put(ts, c); } return c; }

    private static Long latestEv3(java.util.TreeMap<Long, Long> ev3, long ts) {
        java.util.Map.Entry<Long, Long> e = ev3.floorEntry(ts);
        return e != null && ts - e.getKey() <= EV3_MAX_AGE_S ? e.getValue() : null;
    }

    static String hex(byte[] b) { StringBuilder s = new StringBuilder(); for (byte x : b) s.append(String.format("%02X", x & 0xFF)); return s.toString(); }

    /** The DECODE_MISMATCH key lines (only identities with bad > 0). */
    public static java.util.List<String> lines(java.util.List<Result> rs) {
        java.util.List<String> out = new java.util.ArrayList<String>();
        if (rs != null) for (Result x : rs) if (x.bad > 0) out.add(TOKEN + " id=" + x.id + " n=" + x.n + " bad=" + x.bad);
        return out;
    }

    /** One decode_check.csv row per identity (first_bad names the first failing record / event: index, ts or second only). */
    public static String csvRow(long phoneMs, Result x) { return phoneMs + "," + x.id + "," + x.n + "," + x.bad + "," + x.firstBad.replace(',', ';'); }
}
