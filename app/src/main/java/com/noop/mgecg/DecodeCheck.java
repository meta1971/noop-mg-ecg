package com.noop.mgecg;

// FILE VERSION 0.147.0 (19 Dec 2026): (FINAL NIT-6, REVIEW-CODE-2, 20 Dec) dataRangeOnce: dr34_free is checked once per GET_DATA_RANGE answer; the same kept answer passed again on the next pull is skipped (n counted each answer again and again).
// FILE VERSION 0.147.0 (19 Dec 2026): (D1) DECODEFIX ev63_u9: u16 @9 = floor(pct10 x K / 1000) with K learnt PER COPY (strap A 1960, B and C 1970 on the 19 Dec exports; was the fixed 196 / 100 of strap A, so B and C showed 100 % bad); K from the first >= 10 same-second event 63 / event 3 pairs whose K-intervals meet in ONE value in 1900-2030 (state kept by the caller in pref decode.ev63_k); before that n counted, bad 0; after it a miss is a mismatch, first_bad 'K changed'. (D1, S9) k63Key: the learnt K is kept per strap under decode.ev63_k.<12 hex of SHA-256 of the serial>, so a strap swap learns afresh (never the serial itself). (DC20) the 20 exact identities of AUDIT-DECODE S2 (R18 lock pair; events 63 / 3 / 29 / 110 / 117 / 124 / 120 / 118 / 119 fixed bytes and identities; R16 b22 / mask / progress / verdict / verdict HRV / q step; data-range u32 @42), appended after the 0.146.0 ids; (S9 body) a learnt K is replaced by 10 same-second misses in a row that meet in one other K (DECODE_K_CHANGED), state 'K cn clo chi lastTs' while a candidate builds; dataRange(rs, answer) for MainActivity. (REVIEW-CODE RISK-7) the S9 re-learn stands (DECODE_K_CHANGED); k112 puts a learnt / changed K beside event 112's full capacity.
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
// was: //   ev63_u9       event 63 u16 @9 == floor(pct10 x 196 / 100), pct10 of the latest event 3 at or before it (<= 600 s old: data guard as for event 29)      // 0.147.0 D1 (was)
//   ev63_u9       event 63 u16 @9 == floor(pct10 x K / 1000), pct10 of the latest event 3 at or before it (<= 600 s old: data guard as for event 29); K PER STRAP, learnt from the      // 0.147.0 D1
//                 first >= 10 same-second event 63 / event 3 pairs whose K-intervals [ceil(1000 u9 / pct10), floor((1000 (u9 + 1) - 1) / pct10)] meet in ONE value in 1900-2030      // 0.147.0 D1
//                 (19 Dec exports: A 1960 in 120 / 120 pairs, B 1970 in 93 / 93, C 1970 in 85 / 85); until learnt n is counted and bad stays 0; after it a miss = bad, first_bad 'K changed ...'      // 0.147.0 D1
//   ev123_bt      event 123 sub-id 1 (u16 @1) value 1 (b4) <-> event 11 in the same second, value 0 <-> event 12, matched per value per second, both ways
//   ev120_b21     event 120 b21 == (|gx| < 0.10 and |gy| < 0.50), gravity f32 @45 / @49 of the same-second R18
//   ev120_b22     event 120 b22 == R18 seconds in (ts - 91, ts - 1] with b108 (int8) != -128 (within 1: FIX146, SMOKE146 S2), ONLY on rows b1 / b2 = 2->2 or 1->2, and only when all 90 seconds are held
//   ev120_u17     event 120 (u16 @17 < 60) == (b16 > 0)
// 0.147.0 (AUDIT-DECODE S2, each exact on the held A / B / C data):      // 0.147.0 DC20
//   r18_lock_pair (int8) b108 == -128 <=> (int8) b109 == -128   ev63_fixed inner b0 == 3, b11 == 0   ev3_pack / ev29_pack byte 9 == R18 byte 10 bit 1 of the same second      // 0.147.0 DC20
//   ev110_fixed b0 == b1 == 1, b7 == 0, b4 bit 3 == (b6 == 8), b2 == (b3 in {2, 3}) unless b6 == 8   ev110_b3_117 b3 == the latest event 117 state      // 0.147.0 DC20
//   ev124_layout 01 | act | 01 | stream | u16 | 00 00 | f32: act 1 -> stream 3 / 4, act 2 / 3 -> 5, f32 == floor(1000 u16 / 131072) / 10      // 0.147.0 DC20
//   ev120_b19 b19 / b20 == max(0, floor(64 gx / gy)) of the R18 of t or t - 1 (the sub-second is not stored)   ev120_b25 b22 > 0 -> b25 == floor(128 k / b22)   ev120_b16 u17 < 60 -> b16 <= 1 + floor((59 - u17) / 5)      // 0.147.0 DC20
//   r16_b22 (not idle) bit 1 == state 1, bit 3 == q > 0, bits 4-7 0   r16_mask_res2 (b26 != 0) == result 2   r16_progress b25 in floor(100 n / 30) or 255, one step or a reset      // 0.147.0 DC20
//   r16_verdict (b22 bit 2) result 2 <=> hr 0, result 5 -> hr >= 100, hr 1-49 -> result 3   r16_verdict_hrv result 2 -> HRV 65535 AT the verdict frame   r16_q_step q 0 -> 0 / 1, -> 0 from 0 / 1      // 0.147.0 DC20
//   ev118_header b4 0, b39 0 / 2 / 3, b2 = floor(100 b3 / 30) (255 when failed), failed: A = B = FFFFFFFF, N = 0; stopped: N = 0, E = 0x8000   ev118_pct pct = 100 n / N      // 0.147.0 DC20
//   ev119_tail bytes 37-39 0, q0 + q1 + q2 + q3 == 100 with a complete 118   dr34_free data-range u32 @42 == 15 x (ring - behind)      // 0.147.0 DC20
// ev63_u9 K re-learn (AUDIT-BODY S9): 10 same-second misses in a row that meet in ONE other K replace the learnt K (DECODE_K_CHANGED); the misses before count bad.      // 0.147.0 DC20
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
            // was: "ev29_backlog", "ev29_b8", "ev29_battery", "ev63_temps", "ev63_u9", "ev123_bt", "ev120_b21", "ev120_b22", "ev120_u17" };      // 0.147.0 DC20 (was)
            "ev29_backlog", "ev29_b8", "ev29_battery", "ev63_temps", "ev63_u9", "ev123_bt", "ev120_b21", "ev120_b22", "ev120_u17",      // 0.147.0 DC20: DC20: the 0.147.0 identities follow (IDS147)
            "r18_lock_pair", "ev63_fixed", "ev3_pack", "ev29_pack", "ev110_fixed", "ev110_b3_117", "ev124_layout", "ev120_b19", "ev120_b25", "ev120_b16",      // 0.147.0 DC20
            "r16_b22", "r16_mask_res2", "r16_progress", "r16_verdict", "r16_verdict_hrv", "r16_q_step", "ev118_header", "ev118_pct", "ev119_tail", "dr34_free" };      // 0.147.0 DC20
    public static final String TOKEN = "DECODE_MISMATCH", FILE = "decode_check.csv", CSV_HEADER = "phone_ms,id,n,bad,first_bad";
    static final long EV3_MAX_AGE_S = 600L;
    private static final java.util.HashSet<Integer> SUBSEC = new java.util.HashSet<Integer>();
    static { for (int k = 0; k < 100; k++) SUBSEC.add((int) Math.floor(k * 32768.0 / 100.0)); }

    static long u32(byte[] b, int o) { return (b[o] & 0xFFL) | ((b[o + 1] & 0xFFL) << 8) | ((b[o + 2] & 0xFFL) << 16) | ((b[o + 3] & 0xFFL) << 24); }
    static int u16(byte[] b, int o) { return (b[o] & 0xFF) | ((b[o + 1] & 0xFF) << 8); }
    static float f32(byte[] b, int o) { return Float.intBitsToFloat((int) u32(b, o)); }
    static boolean isR18(byte[] f) { return f != null && f.length == 124 && (f[8] & 0xFF) == 47 && (f[9] & 0xFF) == 18; }
    static boolean isR26(byte[] f) { return f != null && f.length == 88 && (f[8] & 0xFF) == 47 && (f[9] & 0xFF) == 26; }

    // 0.147.0 D1 begin
    static final int K63_MIN = 1900, K63_MAX = 2030, K63_LEARN_N = 10;
    /** The pref (caller's prefs) that keeps one strap's ev63_u9 state between pulls: K63.encode(). */
    public static final String K63_PREF = "decode.ev63_k";
    /** 0.147.0 D1 (S9): the pref key for one strap: decode.ev63_k.<first 12 hex of SHA-256 of the serial> (the serial itself is never stored); decode.ev63_k when there is none. */
    public static String k63Key(String serial) {
        if (serial == null || serial.trim().isEmpty()) return K63_PREF;
        try { byte[] h = java.security.MessageDigest.getInstance("SHA-256").digest(serial.trim().getBytes("UTF-8")); StringBuilder s = new StringBuilder(); for (int i = 0; i < 6; i++) s.append(String.format("%02x", h[i] & 0xFF)); return K63_PREF + "." + s; }
        catch (Exception e) { return K63_PREF; }
    }
    /** 0.147.0 D1: the K of ev63_u9 (u16 @9 = floor(pct10 x K / 1000)) for ONE strap, learnt from same-second event 63 / event 3 pairs. k = 0 until learnt; while learning n pairs
     *  have narrowed K to [lo, hi]; lastTs = the newest pair used (a pair re-sent by a later pull is not counted twice). A pair whose interval misses [lo, hi] starts the learning again. */
    public static final class K63 {
        public int k, n, lo = K63_MIN, hi = K63_MAX; public long lastTs = -1L;
        /** FIX-A (AUDIT-BODY S9): once learnt, same-second pairs that miss K build a candidate (cn pairs narrowed to [clo, chi]); 10 in a row that meet in ONE other K in 1900-2030
         *  replace it (the full capacity the gauge learns can move as the cell ages: INFERRED); a pair that fits K drops the candidate. changedFrom = the K before, set in the call that changed it. */
        public int cn, clo = K63_MIN, chi = K63_MAX, changedFrom;
        /** "1960" once learnt (no candidate); "1960 cn clo chi lastTs" while a candidate builds; "0 n lo hi lastTs" while learning. */
        public String encode() { return k > 0 ? (cn > 0 ? k + " " + cn + " " + clo + " " + chi + " " + lastTs : Integer.toString(k)) : "0 " + n + " " + lo + " " + hi + " " + lastTs; }
        public static K63 decode(String s) {
            K63 x = new K63();
            try {
                String[] p = s == null ? new String[0] : s.trim().split(" ");
                if (p.length == 1 && !p[0].isEmpty()) { int v = Integer.parseInt(p[0]); if (v >= K63_MIN && v <= K63_MAX) x.k = v; }
                else if (p.length == 5 && "0".equals(p[0])) { x.n = Integer.parseInt(p[1]); x.lo = Integer.parseInt(p[2]); x.hi = Integer.parseInt(p[3]); x.lastTs = Long.parseLong(p[4]);
                    if (x.n < 0 || x.lo < K63_MIN || x.hi > K63_MAX || x.lo > x.hi) return new K63(); }
                else if (p.length == 5) { int v = Integer.parseInt(p[0]); if (v < K63_MIN || v > K63_MAX) return new K63(); x.k = v; x.cn = Integer.parseInt(p[1]); x.clo = Integer.parseInt(p[2]); x.chi = Integer.parseInt(p[3]); x.lastTs = Long.parseLong(p[4]);
                    if (x.cn < 0 || x.clo < K63_MIN || x.chi > K63_MAX || x.clo > x.chi) { x.cn = 0; x.clo = K63_MIN; x.chi = K63_MAX; } }
            } catch (RuntimeException e) { return new K63(); }
            return x;
        }
        /** One same-second pair (strap ts, pct10, u9): true when this pair made K learnt. */
        boolean learn(long ts, long pct10, int u9) {
            if (k > 0 || ts <= lastTs) return false;
            int[] iv = kInterval(pct10, u9);
            if (iv == null) return false;
            int a = Math.max(iv[0], K63_MIN), b = Math.min(iv[1], K63_MAX);
            if (a > b) return false;      // a pair that fits no K in 1900-2030 teaches nothing
            lastTs = ts;
            if (n == 0 || a > hi || b < lo) { n = 1; lo = a; hi = b; }      // the first pair, or one that does not fit the pairs so far: start again from it
            else { n++; lo = Math.max(lo, a); hi = Math.min(hi, b); }
            if (n >= K63_LEARN_N && lo == hi) { k = lo; return true; }
            return false;
        }
        /** FIX-A (AUDIT-BODY S9): one same-second pair once K is learnt: fits K -> the candidate is dropped; misses -> it narrows the candidate; true when 10 in a row met in one new K. */
        boolean relearn(long ts, long pct10, int u9) {
            if (k <= 0 || ts <= lastTs) return false;
            int[] iv = kInterval(pct10, u9);
            if (iv == null) return false;
            int a = Math.max(iv[0], K63_MIN), b = Math.min(iv[1], K63_MAX);
            if (a > b) return false;
            lastTs = ts;
            if (a <= k && k <= b) { cn = 0; clo = K63_MIN; chi = K63_MAX; return false; }
            if (cn == 0 || a > chi || b < clo) { cn = 1; clo = a; chi = b; }
            else { cn++; clo = Math.max(clo, a); chi = Math.min(chi, b); }
            if (cn >= K63_LEARN_N && clo == chi) { changedFrom = k; k = clo; n = cn; cn = 0; clo = K63_MIN; chi = K63_MAX; return true; }
            return false;
        }
    }
    /** {ceil(1000 u9 / pct10), floor((1000 (u9 + 1) - 1) / pct10)}: every K with floor(pct10 x K / 1000) == u9; null when pct10 <= 0 or no integer K fits. */
    static int[] kInterval(long pct10, int u9) {
        if (pct10 <= 0 || u9 < 0) return null;
        long a = (1000L * u9 + pct10 - 1) / pct10, b = (1000L * (u9 + 1) - 1) / pct10;
        return a > b ? null : new int[] { (int) a, (int) b };
    }
    /** As run(frames, events) with this strap's ev63_u9 state (updated in place; the caller stores k63.encode() in pref decode.ev63_k). learnt[0] = a line when K was learnt in this call. */
    public static java.util.List<Result> run(java.util.List<byte[]> frames, java.util.List<Ev> events, K63 k63, String[] learnt) { return run(frames, events, k63, learnt, null); }
    /** FIX-A (DC20): as above with the newest GET_DATA_RANGE answer (84 B frame, or null) for dr34_free. learnt[0] also carries DECODE_K_CHANGED when a learnt K was replaced (S9). */
    public static java.util.List<Result> run(java.util.List<byte[]> frames, java.util.List<Ev> events, K63 k63, String[] learnt, byte[] dataRange) {
        K63 k = k63 == null ? new K63() : k63; int before = k.k; k.changedFrom = 0;
        java.util.List<Result> rs = run0(frames, events, k, dataRange);
        if (learnt != null && learnt.length > 0 && before == 0 && k.k > 0) learnt[0] = "DECODE_EV63_K learnt K=" + k.k + " from " + k.n + " same-second event 63 / event 3 pairs (u9 = floor(pct10 x K / 1000))";
        else if (learnt != null && learnt.length > 0 && before > 0 && k.changedFrom > 0 && k.k != before) learnt[0] = "DECODE_K_CHANGED K " + before + " -> " + k.k + " from " + K63_LEARN_N + " same-second event 63 / event 3 pairs in a row (the misses before it were counted bad)";
        return rs;
    }
    // 0.147.0 D1 end
    /** Checks the frames of one pull (R18, R26; any order, duplicates allowed, other frames ignored) and the events of the same span. Results in IDS order. */
    // was: public static java.util.List<Result> run(java.util.List<byte[]> frames, java.util.List<Ev> events) {      // 0.147.0 D1 (was)
    public static java.util.List<Result> run(java.util.List<byte[]> frames, java.util.List<Ev> events) { return run(frames, events, null, null, null); }      // 0.147.0 D1: no stored state: K learnt afresh within this call (DC20: no data-range answer)
    private static java.util.List<Result> run0(java.util.List<byte[]> frames, java.util.List<Ev> events, K63 k63, byte[] dataRange) {      // 0.147.0 D1: the 0.146.0 body with this strap's K state (DC20: and the data-range answer)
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
                // was: Long p = latestEv3(ev3, e.ts); if (p != null) r.get("ev63_u9").check(u16(in, 9) == (int) (p.longValue() * 196L / 100L), w);      // 0.147.0 D1 (was)
                Long p = latestEv3(ev3, e.ts); if (p != null) ev63u9(r.get("ev63_u9"), k63, e.ts, p.longValue(), u16(in, 9), ev3.get(e.ts), w);      // 0.147.0 D1: K per strap (learnt), not 196 / 100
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
        checks147(r, r18, frames, ev, dataRange);      // 0.147.0 DC20: the 20 identities of 0.147.0 (AUDIT-DECODE S2)
        return new java.util.ArrayList<Result>(r.values());
    }

    // 0.147.0 D1 begin
    /** ev63_u9 for one event 63 (latest event 3 pct10 p, <= 600 s old): learnt K -> checked (a miss: first_bad 'K changed ...'); not yet -> counted, never bad, and a same-second event 3 (same) teaches K. */
    static void ev63u9(Result r, K63 k63, long ts, long p, int u9, Long same, String w) {
        if (k63.k > 0) {
            int[] iv = kInterval(p, u9);
            r.check(u9 == (int) (p * k63.k / 1000L), "K changed: learnt K " + k63.k + ", this pair fits K " + (iv == null ? "none" : iv[0] + "-" + iv[1]) + " (" + w + ")");
            if (same != null) k63.relearn(ts, same.longValue(), u9);      // FIX-A (AUDIT-BODY S9): 10 misses in a row that agree on one new K replace it
            return;
        }
        r.check(true, w);
        if (same != null) k63.learn(ts, same.longValue(), u9);
    }
    // 0.147.0 D1 end
    // 0.147.0 DC20 begin
    /** 0.147.0 (AUDIT-DECODE S2): R16 = the ECG record (1,584 B, type 47, layout 16): b10 0x83 = idle, idx u32 @11, ts u32 @15, q b21, b22 flags (bit 1 state 1, bit 2 the verdict frame,
     *  bit 3 q > 0), result b23, state b24, progress b25, mask b26, heart rate b27, strap HRV u16 @29, samples u16 @32. */
    static boolean isR16(byte[] f) { return f != null && f.length == 1584 && (f[8] & 0xFF) == 47 && (f[9] & 0xFF) == 16; }
    private static final java.util.HashSet<Integer> PROG = new java.util.HashSet<Integer>();
    static { for (int k = 0; k <= 30; k++) PROG.add(100 * k / 30); }
    /** One step of the strap's progress byte: floor(100 n / 30) -> floor(100 (n + 1) / 30). */
    static boolean progStep(int x, int y) { for (int k = 0; k < 30; k++) if (x == 100 * k / 30 && y == 100 * (k + 1) / 30) return true; return false; }
    /** 0.147.0 (S2): the 20 identities of 0.147.0, each exact on the held data of straps A / B / C (AUDIT-DECODE re-checks; OBSERVED). Frames: this pull's R16 (by index) and R18 (r18
     *  by second); events: this pull's span (117 older too); dataRange: the newest GET_DATA_RANGE answer (84 B) or null. Pure. */
    static void checks147(java.util.LinkedHashMap<String, Result> r, java.util.TreeMap<Long, byte[]> r18, java.util.List<byte[]> frames, java.util.List<Ev> ev, byte[] dataRange) {
        // ---- R16 (S2.11-16)
        java.util.TreeMap<Long, byte[]> r16 = new java.util.TreeMap<Long, byte[]>();
        if (frames != null) for (byte[] f : frames) if (isR16(f)) { long idx = u32(f, 11); if (!r16.containsKey(idx)) r16.put(idx, f); }
        byte[] prev = null; long prevIdx = -2L;
        for (java.util.Map.Entry<Long, byte[]> e : r16.entrySet()) {
            byte[] f = e.getValue(); long idx = e.getKey(); String w = "r16 idx " + idx;
            int b10 = f[10] & 0xFF, q = f[21] & 0xFF, b22 = f[22] & 0xFF, res = f[23] & 0xFF, st = f[24] & 0xFF, pg = f[25] & 0xFF, mask = f[26] & 0xFF, hr = f[27] & 0xFF, hrv = u16(f, 29), n = u16(f, 32);
            if (b10 != 0x83) r.get("r16_b22").check(((b22 >> 1) & 1) == (st == 1 ? 1 : 0) && ((b22 >> 3) & 1) == (q > 0 ? 1 : 0) && (b22 >> 4) == 0, w);      // ECGSTAT 6: 96,134 / 96,134
            r.get("r16_mask_res2").check((mask != 0) == (res == 2), w);      // ECGSTAT 1
            r.get("r16_progress").check(pg == 255 || PROG.contains(pg), w);      // ECGSTAT 3
            if (((b22 >> 2) & 1) == 1) {      // the verdict frame
                r.get("r16_verdict").check(((res == 2) == (hr == 0)) && (res != 5 || hr >= 100) && (hr < 1 || hr > 49 || res == 3), w + " (verdict)");      // ECGSTAT 1 479 / 479, KNOWLEDGE 8 371 / 371
                if (res == 2) r.get("r16_verdict_hrv").check(hrv == 65535, w + " (verdict)");      // only AT the verdict frame: later state-2 frames fill in
            }
            if (prev != null && idx == prevIdx + 1L) {
                long dt = u32(f, 15) - u32(prev, 15);
                if (dt >= 0L && dt <= 3L) {
                    int pa = prev[25] & 0xFF, qa = prev[21] & 0xFF;
                    r.get("r16_progress").check(pa == pg || pg == 0 || pg == 255 || pa == 255 || progStep(pa, pg), w + " (step " + pa + " -> " + pg + ")");
                    boolean idle = b10 == 0x83 || n == 0;      // the idle frame after STOP drops q 3 -> 0 (A 126, B 7, C 21): not a step inside a reading
                    if (!idle) r.get("r16_q_step").check(!(qa == 0 && q > 1) && !(qa > 1 && q == 0), w + " (q " + qa + " -> " + q + ")");      // ECGSTAT 2
                }
            }
            prev = f; prevIdx = idx;
        }
        // ---- events (S2.2-10, 17-19)
        java.util.TreeMap<Long, Integer> s117 = new java.util.TreeMap<Long, Integer>();
        java.util.TreeMap<Long, byte[]> e118 = new java.util.TreeMap<Long, byte[]>();
        if (ev != null) for (Ev e : ev) { if (e.id == 117 && e.inner.length >= 2) s117.put(e.ts, e.inner[1] & 0xFF); if (e.id == 118 && e.inner.length >= 40 && e.inner[0] == 2) e118.put(e.ts, e.inner); }
        if (ev != null) for (Ev e : ev) {
            byte[] in = e.inner; String w = "event " + e.id + " ts " + e.ts;
            if (e.id == 63 && in.length >= 12) r.get("ev63_fixed").check(in[0] == 3 && in[11] == 0, w);      // BATTERY s1
            if ((e.id == 3 || e.id == 29) && in.length >= 10) { byte[] f = r18.get(e.ts); if (f != null) r.get(e.id == 3 ? "ev3_pack" : "ev29_pack").check((in[9] & 0xFF) == ((f[10] >> 1) & 1), w); }      // byte 9 = R18 byte 10 bit 1 (the pack)
            if (e.id == 110 && in.length >= 8) {
                int b2 = in[2] & 0xFF, b3 = in[3] & 0xFF, b4 = in[4] & 0xFF, b6 = in[6] & 0xFF;
                r.get("ev110_fixed").check(in[0] == 1 && in[1] == 1 && in[7] == 0 && (((b4 >> 3) & 1) == 1) == (b6 == 8) && (b6 == 8 || (b2 == 1) == (b3 == 2 || b3 == 3)) && b2 <= 1, w);      // BATTERY s3 (4,803 / 4,803)
                java.util.Map.Entry<Long, Integer> s = s117.floorEntry(e.ts); if (s != null) r.get("ev110_b3_117").check(b3 == s.getValue(), w + " (117 state " + s.getValue() + ")");
            }
            if (e.id == 124 && in.length >= 12) {
                int act = in[1] & 0xFF, stt = in[3] & 0xFF, u = u16(in, 4);
                float exp = (float) (Math.floor(1000.0 * u / 131072.0) / 10.0), got = f32(in, 8);
                r.get("ev124_layout").check(in[0] == 1 && in[2] == 1 && in[6] == 0 && in[7] == 0 && ((act == 1 && (stt == 3 || stt == 4)) || ((act == 2 || act == 3) && stt == 5)) && Math.abs(got - exp) < 1e-4f, w);      // ECGSTAT 5 (2,285 / 2,285)
            }
            if (e.id == 120 && in.length >= 21) {      // sub-second is not stored: b19 / b20 must fit the R18 of t or t-1 (both held)
                byte[] f0 = r18.get(e.ts), f1 = r18.get(e.ts - 1L);
                if (f0 != null && f1 != null) {
                    int b19 = in[19] & 0xFF, b20 = in[20] & 0xFF;
                    r.get("ev120_b19").check(b19 == g64(f0, 45) || b19 == g64(f1, 45), w + " (b19)");      // MOTION s3 / VERIFY v4
                    r.get("ev120_b19").check(b20 == g64(f0, 49) || b20 == g64(f1, 49), w + " (b20)");
                }
            }
            if (e.id == 120 && in.length >= 26) { int b22 = in[22] & 0xFF, b25 = in[25] & 0xFF; if (b22 > 0) { boolean ok = false; for (int k = 0; k <= b22 && !ok; k++) ok = 128 * k / b22 == b25; r.get("ev120_b25").check(ok, w); } }      // OPTICAL s6
            if (e.id == 120 && in.length >= 19) { int u17 = u16(in, 17), b16 = in[16] & 0xFF; if (u17 < 60) r.get("ev120_b16").check(b16 <= 1 + (59 - u17) / 5, w); }      // MOTION s4
            if (e.id == 118 && in.length >= 40 && in[0] == 2) {
                int b2 = in[2] & 0xFF, b3 = in[3] & 0xFF, b39 = in[39] & 0xFF, E = u16(in, 17); long A = u32(in, 5), B = u32(in, 9), N = u32(in, 19), n1 = u32(in, 23), n2 = u32(in, 27);
                boolean ok = in[4] == 0 && (b39 == 0 || b39 == 2 || b39 == 3) && b2 == (b39 == 3 ? 255 : 100 * b3 / 30);
                if (b39 == 3) ok &= A == 0xFFFFFFFFL && B == 0xFFFFFFFFL && N == 0 && n1 == 0 && n2 == 0;
                if (b39 == 0) ok &= N == 0 && n1 == 0 && n2 == 0 && E == 0x8000;
                r.get("ev118_header").check(ok, w + " (b39 " + b39 + ")");      // ECGX D1
                if (N > 0) r.get("ev118_pct").check(Math.abs(f32(in, 31) - 100.0 * n1 / N) <= 0.01 && Math.abs(f32(in, 35) - 100.0 * n2 / N) <= 0.01, w);      // ECGX 1
            }
            if (e.id == 119 && in.length >= 40 && in[0] == 1) {
                r.get("ev119_tail").check(in[37] == 0 && in[38] == 0 && in[39] == 0, w);      // ECGX 1
                java.util.Map.Entry<Long, byte[]> m = e118.floorEntry(e.ts + 2L);
                if (m != null && e.ts - m.getKey() <= 2L && (m.getValue()[39] & 0xFF) == 2) r.get("ev119_tail").check(Math.abs(f32(in, 21) + f32(in, 25) + f32(in, 29) + f32(in, 33) - 100.0) <= 0.1, w + " (q sum)");
            }
        }
        drCheck(r.get("dr34_free"), dataRange);
    }
    /** 0.147.0 (S2.20, LIVEAPP 3: 4,226 / 4,226): the GET_DATA_RANGE answer (84 B; DataRange.parse checked its CRC before keeping it): u32 @42 == 15 x (ring - pages behind). Nothing without an answer. */
    static void drCheck(Result r, byte[] dataRange) {
        if (r == null || dataRange == null || dataRange.length != 84 || (dataRange[0] & 0xFF) != 0xAA || (dataRange[8] & 0xFF) != 0x24 || (dataRange[10] & 0xFF) != 34 || (dataRange[12] & 0xFF) != 1) return;
        long wr = u32(dataRange, 22), rd = u32(dataRange, 26), ring = u32(dataRange, 34), behind = wr >= rd ? wr - rd : (ring - rd) + wr;
        r.check(u32(dataRange, 42) == 15L * (ring - behind), "data range write " + wr + " read " + rd);
    }
    /** 0.147.0: dr34_free on results already made (MainActivity: the newest answer the app kept, DataRange.latest). */
    public static void dataRange(java.util.List<Result> rs, byte[] dataRange) { if (rs != null) for (Result x : rs) if ("dr34_free".equals(x.id)) drCheck(x, dataRange); }
    private static byte[] drLast147;
    /** FINAL (REVIEW-CODE-2 NIT-6): dataRange only for an answer not checked before (MainActivity passes the newest answer the app kept on every pull; the same answer again is skipped,
     *  so n counts each data-range answer once). True when it was checked. */
    static synchronized boolean dataRangeOnce(java.util.List<Result> rs, byte[] dataRange) {
        if (rs == null || dataRange == null || java.util.Arrays.equals(dataRange, drLast147)) return false;
        drLast147 = dataRange.clone(); dataRange(rs, dataRange); return true;
    }
    /** 0.147.0 (REVIEW-CODE RISK-7, AUDIT-DECODE S1 (c)): the learnt K against the full capacity of the newest event 112 (inner 01 | SoH | u16 @3 full capacity 0.1 mAh ...; A 1960 = 1960 on
     *  2 / 2 boots): ' event 112 full capacity C (the same)' / '(differs)', "" without a usable event 112. Pure. */
    static String k112(int k, byte[] in112) {
        if (k <= 0 || in112 == null || in112.length < 5 || (in112[0] & 0xFF) != 1) return "";
        int cap = u16(in112, 3); return " event 112 full capacity " + cap + (cap == k ? " (the same)" : " (differs)");
    }
    /** max(0, floor(64 x the gravity component f32 @o)) of one R18 (event 120 b19 / b20). */
    static int g64(byte[] f, int o) { return Math.max(0, (int) Math.floor(64.0 * f32(f, o))); }
    // 0.147.0 DC20 end
    private static void recordChecks(java.util.LinkedHashMap<String, Result> r, byte[] f, long idx, boolean b36Bit6) {
        String w = "r18 idx " + idx;
        r.get("r18_b33_fit").check(((f[33] >> 3) & 1) == ((((f[81] & 0xFF) >> 2) & 3) == 2 ? 1 : 0), w);
        r.get("r18_b31_rr4").check((f[31] != 0) == ((f[23] & 0xFF) == 4), w);
        if (b36Bit6) r.get("r18_b36_b32").check(((f[36] >> 6) & 1) == ((f[32] >> 6) & 1), w);
        r.get("r18_subsec").check(SUBSEC.contains(u16(f, 19)), w);
        r.get("r18_lock_pair").check((f[108] == (byte) -128) == (f[109] == (byte) -128), w);      // 0.147.0 DC20 (S2.1, OPTICAL s5): the two pulse-strength bytes lose the lock together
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
        // was: if (rs != null) for (Result x : rs) if (x.bad > 0) out.add(TOKEN + " id=" + x.id + " n=" + x.n + " bad=" + x.bad);      // 0.147.0 D1 (was)
        if (rs != null) for (Result x : rs) if (x.bad > 0) out.add(TOKEN + " id=" + x.id + " n=" + x.n + " bad=" + x.bad + ("ev63_u9".equals(x.id) ? " first_bad=" + x.firstBad : ""));      // 0.147.0 D1: ev63_u9 names its first bad ('K changed ...')
        return out;
    }

    /** One decode_check.csv row per identity (first_bad names the first failing record / event: index, ts or second only). */
    public static String csvRow(long phoneMs, Result x) { return phoneMs + "," + x.id + "," + x.n + "," + x.bad + "," + x.firstBad.replace(',', ';'); }
}
