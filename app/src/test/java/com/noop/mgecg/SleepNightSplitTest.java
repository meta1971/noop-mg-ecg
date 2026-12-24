package com.noop.mgecg;

// FILE VERSION 0.151.1 (23 Dec 2026): (DATAFIX) AlertWatch.java is pinned with its 0.151.1 lines out.
// FILE VERSION 0.144.0 (17 Dec 2026): (RULE16) pins renewed on purpose: DayLog.NIGHT_RULE 16, RhythmData.REST_RULE 6; RhythmData is read through UpdateCheckTest.un144 first (its 0.144.0 lines out), so the 0.137.0 SHA pin stands. No other check changed.
// FILE VERSION 0.141.0 (16 Dec 2026): (0.141.0 REVIEWFIX) sources() takes the REVIEWFIX lines out of SleepNight.java first (NightBreathFuseTest.unrf; review 141 N3 changed one line there), so every 0.137.0 hash stands. No pin changed.
// FILE VERSION 0.141.0 (16 Dec 2026): pin renewed on purpose for 0.141.0 BREATHV2: DayLog.NIGHT_RULE 15; the source checks take the BREATHV2 lines out first (NightBreathFuseTest.unv2), so every 0.137.0 hash stands. Nothing else changed.
// FILE VERSION 0.141.0 (15 Dec 2026): (SLEEPPOLISH) sources() takes the 0.141.0 SLEEPPOLISH lines out of SleepNight.java first (SleepPolishTest.unpolish), then the BREATHFUSE ones; no pin changed.
// FILE VERSION 0.141.0 (15 Dec 2026): pins renewed on purpose for 0.141.0 BREATHFUSE: DayLog.NIGHT_RULE 14; the source checks read SleepNight.java and DayLog.java with the BREATHFUSE lines taken out first (NightBreathFuseTest.unfuse; NightBreathFuseTest checks them against 0.140.0). Nothing else changed.
// FILE VERSION 0.138.0 (14 Dec 2026): NEW. The night split fix (SleepNight.splitFix, night rule 13; DayLog.NIGHT_RULE 13, RhythmData.REST_RULE 5).
// FILE VERSION 0.149.0 (21 Dec 2026): (R) renewed on purpose: night rule 17 (DayLog.NIGHT_RULE 16 -> 17: STAGER2 on strap-only nights + the sleep-onset frame); REST_RULE 6 unchanged.      // (after the earlier headers)
// review fix R1 (14 Dec 2026): edge(): analyse()'s window never pre-joins a block whose start the window cut (evening guard read from a cut start); source checks follow mainCluster's one changed line.
// FILE VERSION 0.150.0 (22 Dec 2026): (M1) renewed on purpose: night rule 18 / rest rule 8 (DayLog.NIGHT_RULE, RhythmData.REST_RULE: M1 the sleep-start credit shown as light, N the placement in the stager cache key); the old lines kept as was-lines.

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/** SleepNight.clusters with the night split fix (0.138.0 SPLITFIX): each kept night takes in the nearest pass-1 cluster before it (ends <= 45 min before, >= 60 min asleep,
 *  starts 20:00-11:59 London) and after it (starts <= 45 min after, >= 90 min asleep), repeated outward. The two nights of his data (12-13 Dec early block, 31 Oct late
 *  block), the guards and their exact edges, chains, London time in GMT and BST, analyse() end to end, naps(), 2,000 fixed-seed random layouts against a verbatim copy of the
 *  0.137.0 clusters() (no qualifying block: byte-identical) and against a second, independent implementation of the rule, the rule numbers, the refresh paths, and the
 *  sources (every change tagged; stripping the tags gives the 0.137.0 files byte for byte). Pure, synthetic. */
public final class SleepNightSplitTest {
    private SleepNightSplitTest() {}

    static final String SRC = "app/src/main/java/com/noop/mgecg/";
    /** SHA-256 of the 0.137.0 files (main f09183c). */
    static final String SLEEPNIGHT_0137 = "c8143f4ecfc4b0e3d880df3b1d8f1c0a42e45e87e07afa91d8683ecd1d0ae917";
    static final String DAYLOG_0137 = "23909bcb0ca9bcc22e19e579fdd50fb9c34844443b43a1da396b37b1bda23591";
    static final String RHYTHMDATA_0137 = "09f92808ef5b2f9912aaf8face73804b95441ab55311bad92eac3a9a8e952082";
    static final String ALERTWATCH_0137 = "ad3a78497d4b67a12b4c5fc39dd3c594c754ccd78832af3f6aca0c29a42e0b50";
    static final String TAG = "0.138.0 SPLITFIX";

    static final ZoneId LON = ZoneId.of("Europe/London");
    static long t(int y, int mo, int d, int h, int mi) { return ZonedDateTime.of(y, mo, d, h, mi, 0, 0, LON).toEpochSecond(); }
    static long t(int y, int mo, int d, int h, int mi, int s) { return ZonedDateTime.of(y, mo, d, h, mi, s, 0, LON).toEpochSecond(); }
    static String hm(long ts) { ZonedDateTime z = java.time.Instant.ofEpochSecond(ts).atZone(LON); return String.format("%02d-%02d %02d:%02d:%02d", z.getMonthValue(), z.getDayOfMonth(), z.getHour(), z.getMinute(), z.getSecond()); }
    static String txt(List<long[]> cl) { StringBuilder s = new StringBuilder(); for (long[] c : cl) s.append('[').append(hm(c[0])).append(" .. ").append(hm(c[1])).append(", ").append(c[2]).append(" s]"); return s.length() == 0 ? "[]" : s.toString(); }
    static boolean same(List<long[]> a, List<long[]> b) { if (a.size() != b.size()) return false; for (int i = 0; i < a.size(); i++) if (!Arrays.equals(a.get(i), b.get(i))) return false; return true; }

    // ------------------------------------------------------------------ synthetic SLEEP seconds
    /** Adds one block's SLEEP seconds: start and end are SLEEP seconds, exactly n of the span's seconds are SLEEP, the rest in even holes of at most 500 s (so it stays one block). */
    static void block(List<Long> out, long start, long end, long n) {
        long m = end - start + 1, miss = m - n;
        int h = (int) ((miss + 499) / 500);
        if (miss < 0 || n < h + 1) throw new IllegalArgumentException("block " + start + " " + end + " " + n);
        long ts = start;
        for (int r = 0; r <= h; r++) {
            long run = n / (h + 1) + (r < n % (h + 1) ? 1 : 0);
            for (long q = 0; q < run; q++) out.add(ts++);
            if (r < h) ts += miss / h + (r < miss % h ? 1 : 0);
        }
        if (ts - 1 != end) throw new IllegalStateException("block end " + (ts - 1) + " != " + end);
    }
    static long[] arr(List<Long> l) { long[] a = new long[l.size()]; for (int i = 0; i < a.length; i++) a[i] = l.get(i); return a; }

    /** Records (ts, band state) every second of [from, to]: state 2 at SLEEP seconds, 0 (awake) elsewhere. */
    static SleepNight.GapStates awakeGaps(long[] sleep, long from, long to) {
        int n = (int) (to - from + 1); long[] ts = new long[n]; byte[] st = new byte[n];
        for (int i = 0; i < n; i++) ts[i] = from + i;
        for (long s : sleep) if (s >= from && s <= to) st[(int) (s - from)] = 2;
        return SleepNight.gapsOf(ts, st);
    }

    /** An R18 record: time, band state, heart rate; skin unavailable, SpO2 channels idle (no window), no beat intervals, no motion. */
    static byte[] rec(long ts, int state, int hr) {
        byte[] f = new byte[124]; f[8] = 47; f[9] = 18;
        for (int k = 0; k < 4; k++) f[15 + k] = (byte) (ts >>> (8 * k));
        f[22] = (byte) hr; f[81] = (byte) ((state & 3) << 4);
        f[73] = (byte) (-5000 & 255); f[74] = (byte) ((-5000 >> 8) & 255);
        f[78] = 12; f[80] = 12;
        return f;
    }
    /** Records every second of [from, to]: SLEEP seconds state 2 at 55 bpm, every other second awake (0) at 75 bpm (never credited as sleep by the 0.32.0 rule). */
    static List<byte[]> recs(long[] sleep, long from, long to) {
        boolean[] sl = new boolean[(int) (to - from + 1)];
        for (long s : sleep) if (s >= from && s <= to) sl[(int) (s - from)] = true;
        List<byte[]> r = new ArrayList<>();
        for (long ts = from; ts <= to; ts++) r.add(sl[(int) (ts - from)] ? rec(ts, 2, 55) : rec(ts, 0, 75));
        return r;
    }

    // ------------------------------------------------------------------ 0.137.0 clusters(), verbatim (main f09183c, SleepNight.java 232-280) apart from the class prefix and the pass-1 copy
    static List<long[]> oldClusters(long[] sleepTs, SleepNight.GapStates gaps) { return oldClusters(sleepTs, gaps, null); }
    static List<long[]> oldClusters(long[] sleepTs, SleepNight.GapStates gaps, List<long[]> pass1) {
        List<long[]> blocks = new ArrayList<>();
        int i = 0;
        while (i < sleepTs.length) {
            int j = i;
            while (j + 1 < sleepTs.length && sleepTs[j + 1] - sleepTs[j] <= 600) j++;
            if (sleepTs[j] - sleepTs[i] >= 600) blocks.add(new long[] {sleepTs[i], sleepTs[j], j - i + 1});
            i = j + 1;
        }
        List<long[]> out = new ArrayList<>();
        long[] cur = null;
        for (long[] b : blocks) {
            boolean bigBlock = SleepNight.nightSized(b);
            boolean join = false;
            if (cur != null) {
                long gap = b[0] - cur[1];
                int bk = gap <= SleepNight.NAP_GUARD_S ? SleepNight.BR_NONE : SleepNight.bridgeKind(cur[1], b[0], gaps);
                join = gap <= SleepNight.NAP_GUARD_S || bk == SleepNight.BR_OFF || ((bigBlock && gap <= SleepNight.NIGHT_JOIN_S || bk == SleepNight.BR_UP) && cur[2] >= SleepNight.DOZE_SHARE * b[2]);
            }
            if (join) { cur[1] = b[1]; cur[2] += b[2]; }
            else { if (cur != null) out.add(cur); cur = new long[] {b[0], b[1], b[2]}; }
        }
        if (cur != null) out.add(cur);
        if (pass1 != null) for (long[] c : out) pass1.add(c.clone());      // test only: pass 1's clusters before pass 2
        List<long[]> joined = new ArrayList<>();
        for (long[] c : out) {
            long[] p = joined.isEmpty() ? null : joined.get(joined.size() - 1);
            boolean twoNights = p != null && SleepNight.nightSized(p) && SleepNight.nightSized(c);
            boolean twoHalves = p != null && !SleepNight.nightSized(p) && !SleepNight.nightSized(c) && p[2] >= SleepNight.SPLIT_PIECE_MIN_S && c[2] >= SleepNight.SPLIT_PIECE_MIN_S && SleepNight.nightSized(new long[] {p[0], c[1], p[2] + c[2]});
            boolean near = p != null && c[0] - p[1] <= SleepNight.NIGHT_JOIN_S, share = p != null && p[2] >= SleepNight.DOZE_SHARE * c[2];
            if (near && (twoNights || twoHalves) && share) { p[1] = c[1]; p[2] += c[2]; }
            else if (near && twoNights) joined.set(joined.size() - 1, c);
            else joined.add(c);
        }
        List<long[]> keep = new ArrayList<>();
        for (long[] c : joined) if (SleepNight.nightSized(c)) keep.add(c);
        return keep;
    }

    // ------------------------------------------------------------------ the rule, written a second way (index ranges over pass 1, java.time for the clock)
    static boolean evening(long ts) { int h = java.time.Instant.ofEpochSecond(ts).atZone(LON).getHour(); return h >= 20 || h < 12; }

    /** The rule from the old result: oldKept = the 0.137.0 nights, pass1 = pass 1's clusters. Each pass-1 cluster belongs to the night holding it (owner, updated as nights grow). */
    static List<long[]> refNew(List<long[]> oldKept, List<long[]> pass1) {
        int n = pass1.size(), K = oldKept.size();
        int[] owner = new int[n]; Arrays.fill(owner, -1);
        int[] lo = new int[K], hi = new int[K]; long[] s = new long[K], e = new long[K], sl = new long[K]; boolean[] alive = new boolean[K];
        for (int k = 0; k < K; k++) {
            long[] c = oldKept.get(k); s[k] = c[0]; e[k] = c[1]; sl[k] = c[2]; alive[k] = true; lo[k] = -1;
            for (int i = 0; i < n; i++) if (pass1.get(i)[0] >= c[0] && pass1.get(i)[1] <= c[1]) { owner[i] = k; if (lo[k] < 0) lo[k] = i; hi[k] = i; }
            if (lo[k] < 0) throw new IllegalStateException("night without pass-1 clusters");
        }
        for (int k = 0; k < K; k++) {
            if (!alive[k]) continue;
            boolean any = true;
            while (any) {
                any = false;
                int pi = lo[k] - 1;
                if (pi >= 0) {
                    int pk = owner[pi];
                    long ps = pk >= 0 ? s[pk] : pass1.get(pi)[0], pe = pk >= 0 ? e[pk] : pass1.get(pi)[1], psl = pk >= 0 ? sl[pk] : pass1.get(pi)[2];
                    if (s[k] - pe <= 2700 && psl >= 3600 && evening(ps)) {
                        s[k] = ps; sl[k] += psl;
                        int from = pk >= 0 ? lo[pk] : pi;
                        for (int q = from; q <= pi; q++) owner[q] = k;
                        lo[k] = from; if (pk >= 0) alive[pk] = false; any = true;
                    }
                }
                int qi = hi[k] + 1;
                if (qi < n) {
                    int qk = owner[qi];
                    long qs = qk >= 0 ? s[qk] : pass1.get(qi)[0], qe = qk >= 0 ? e[qk] : pass1.get(qi)[1], qsl = qk >= 0 ? sl[qk] : pass1.get(qi)[2];
                    if (qs - e[k] <= 2700 && qsl >= 5400) {
                        e[k] = qe; sl[k] += qsl;
                        int to = qk >= 0 ? hi[qk] : qi;
                        for (int q = qi; q <= to; q++) owner[q] = k;
                        hi[k] = to; if (qk >= 0) alive[qk] = false; any = true;
                    }
                }
            }
        }
        List<long[]> out = new ArrayList<>();
        for (int k = 0; k < K; k++) if (alive[k]) out.add(new long[] {s[k], e[k], sl[k]});
        return out;
    }

    /** True when some pass-1 cluster outside a 0.137.0 night meets the new rule next to it (the first step of any join). */
    static boolean anyQualifies(List<long[]> oldKept, List<long[]> pass1) {
        for (long[] c : oldKept)
            for (long[] f : pass1) {
                if (f[0] >= c[0] && f[1] <= c[1]) continue;
                if (f[1] < c[0] && c[0] - f[1] <= 2700 && f[2] >= 3600 && evening(f[0])) return true;
                if (f[0] > c[1] && f[0] - c[1] <= 2700 && f[2] >= 5400) return true;
            }
        return false;
    }

    /** New and old on one layout, with and without gap states; returns the new clusters (no gaps). */
    static List<long[]> both(String what, long[] sl, long from, long to, List<long[]> wantNew, List<long[]> wantOld) {
        List<long[]> nw = SleepNight.clusters(sl), od = oldClusters(sl, null);
        T.eq(what + ": new clusters", txt(wantNew), txt(nw));
        T.eq(what + ": 0.137.0 clusters", txt(wantOld), txt(od));
        SleepNight.GapStates g = awakeGaps(sl, from, to);
        T.eq(what + ": new clusters with awake gap records", txt(wantNew), txt(SleepNight.clusters(sl, g)));
        return nw;
    }
    static List<long[]> L(long[]... c) { return new ArrayList<>(Arrays.asList(c)); }

    public static void main(String[] a) throws Exception {
        T.suite("SleepNightSplitTest");
        constants();
        clock();
        dec12();
        oct31();
        guards();
        chains();
        endToEnd();
        edge();
        random();
        rules();
        sources();
        System.exit(T.done());
    }

    static void constants() {
        T.eq("PRE_JOIN_GAP_S", 2700L, SleepNight.PRE_JOIN_GAP_S);
        T.eq("PRE_JOIN_MIN_S", 3600L, SleepNight.PRE_JOIN_MIN_S);
        T.eq("PRE_JOIN_FROM_H", 20, SleepNight.PRE_JOIN_FROM_H);
        T.eq("PRE_JOIN_TO_H (the guard's noon end)", 12, SleepNight.PRE_JOIN_TO_H);
        T.eq("POST_JOIN_GAP_S", 2700L, SleepNight.POST_JOIN_GAP_S);
        T.eq("POST_JOIN_MIN_S", 5400L, SleepNight.POST_JOIN_MIN_S);
        T.eq("guard clock", "Europe/London", SleepNight.PRE_JOIN_TZ.getID());
        T.eq("older constants unchanged: NAP_GUARD_S / NIGHT_JOIN_S / DOZE_SHARE / SPLIT_PIECE_MIN_S", "1800 10800 0.3 6300",
                SleepNight.NAP_GUARD_S + " " + SleepNight.NIGHT_JOIN_S + " " + SleepNight.DOZE_SHARE + " " + SleepNight.SPLIT_PIECE_MIN_S);
    }

    static void clock() {
        // GMT (December) and BST (July): the guard reads London's wall clock, not UTC and not the machine's zone
        long[][] yes = { {t(2026, 12, 12, 20, 0)}, {t(2026, 12, 12, 23, 40)}, {t(2026, 12, 13, 0, 0)}, {t(2026, 12, 13, 3, 0)}, {t(2026, 12, 13, 11, 59, 59)},
                         {t(2026, 7, 15, 20, 0)}, {t(2026, 7, 16, 1, 0)}, {t(2026, 3, 29, 1, 30)}, {t(2026, 10, 25, 1, 30)} };
        long[][] no = { {t(2026, 12, 12, 19, 59, 59)}, {t(2026, 12, 12, 12, 0)}, {t(2026, 12, 12, 19, 10)}, {t(2026, 12, 12, 15, 0)}, {t(2026, 7, 15, 19, 59, 59)}, {t(2026, 7, 15, 12, 0)} };
        for (long[] y : yes) T.ok("eveningStart " + hm(y[0]) + " London: true", SleepNight.eveningStart(y[0]));
        for (long[] y : no) T.ok("eveningStart " + hm(y[0]) + " London: false", !SleepNight.eveningStart(y[0]));
        long bst2000 = t(2026, 7, 15, 20, 0);
        T.eq("15 Jul 20:00 London = 19:00 UTC", 19, java.time.Instant.ofEpochSecond(bst2000).atZone(ZoneId.of("UTC")).getHour());
        T.ok("15 Jul 19:30 UTC (20:30 London) passes, though UTC says 19", SleepNight.eveningStart(bst2000 + 1800));
        // the guard agrees with java.time on every 10th minute of a whole year
        int bad = 0;
        for (long ts = t(2026, 1, 1, 0, 0); ts < t(2027, 1, 1, 0, 0); ts += 600) if (SleepNight.eveningStart(ts) != evening(ts)) bad++;
        T.eq("eveningStart = java.time London hour in [20, 24) or [0, 12), 2026 every 10 min", 0, bad);
    }

    /** OBSERVED shape, night 12-13 Dec (MG_hunt138 N1 / MG_nightsplit): block 23:40-01:10 with 89 min SLEEP, wake 37 min, main 01:47-08:29 night-sized (6 h asleep). */
    static void dec12() {
        long p0 = t(2026, 12, 12, 23, 40), p1 = t(2026, 12, 13, 1, 10), n0 = t(2026, 12, 13, 1, 47), n1 = t(2026, 12, 13, 8, 29);
        List<Long> l = new ArrayList<>(); block(l, p0, p1, 5340); block(l, n0, n1, 21600); long[] sl = arr(l);
        T.eq("12-13 Dec: wake between the blocks 37 min", 2220L, n0 - p1);
        T.ok("12-13 Dec: 89 min is under DOZE_SHARE of the night (why pass 1 left it)", 5340 < SleepNight.DOZE_SHARE * 21600);
        both("12-13 Dec", sl, p0 - 7200, n1 + 600, L(new long[] {p0, n1, 5340 + 21600}), L(new long[] {n0, n1, 21600}));
        // mainCluster (what analyse() searches) over the records of DayLog's window: from 23:40 now
        List<byte[]> r = recs(sl, p0 - 7200, n1 + 600);
        long[] ts = new long[r.size()]; int[] st = new int[r.size()];
        for (int i = 0; i < ts.length; i++) { ts[i] = R18Codec.ts(r.get(i)); st[i] = R18Codec.state(r.get(i)); }
        long[] mc = SleepNight.mainCluster(ts, st);
        T.eq("12-13 Dec: main cluster of the window", hm(p0) + " " + hm(n1) + " 26940", mc == null ? "null" : hm(mc[0]) + " " + hm(mc[1]) + " " + mc[2]);
        // the old window main cluster started at 01:47
        List<Long> sl2 = new ArrayList<>(); for (int i = 0; i < ts.length; i++) if (st[i] == 2) sl2.add(ts[i]);
        byte[] s8 = new byte[st.length]; for (int i = 0; i < st.length; i++) s8[i] = (byte) st[i];
        List<long[]> om = oldClusters(arr(sl2), SleepNight.gapsOf(ts, s8));
        T.eq("12-13 Dec: 0.137.0 main cluster of the window", hm(n0), om.size() == 1 ? hm(om.get(0)[0]) : "?");
    }

    /** OBSERVED shape, night 31 Oct: main 22:51-04:39 night-sized, wake 37 min (04:39-05:16), block 05:16-07:53 with 157 min asleep. */
    static void oct31() {
        long n0 = t(2026, 10, 31, 22, 51), n1 = t(2026, 11, 1, 4, 39), q0 = t(2026, 11, 1, 5, 16), q1 = t(2026, 11, 1, 7, 53);
        List<Long> l = new ArrayList<>(); block(l, n0, n1, 18600); block(l, q0, q1, 9420); long[] sl = arr(l);
        T.ok("31 Oct: the late block is not night-sized (span 2 h 37)", !SleepNight.nightSized(new long[] {q0, q1, 9420}));
        List<long[]> nw = both("31 Oct", sl, n0 - 7200, q1 + 600, L(new long[] {n0, q1, 18600 + 9420}), L(new long[] {n0, n1, 18600}));
        // naps(): the late block was a nap after the 0.137.0 night; inside the night now
        long newest = t(2026, 11, 1, 12, 0);
        T.eq("31 Oct: naps after the 0.137.0 night end (04:39)", 1, SleepNight.naps(sl, n1, newest).size());
        T.eq("31 Oct: naps after the new night end (07:53)", 0, SleepNight.naps(sl, nw.get(0)[1], newest).size());
    }

    static void guards() {
        // evening doze 19:10-20:30 (starts before 20:00), 70 min asleep, then the night: never joined by the new rule
        long d0 = t(2026, 12, 5, 19, 10), d1 = t(2026, 12, 5, 20, 30);
        for (int gapMin : new int[] {31, 40, 45}) {
            long n0 = d1 + gapMin * 60L, n1 = n0 + 9 * 3600;
            List<Long> l = new ArrayList<>(); block(l, d0, d1, 4200); block(l, n0, n1, 28800); long[] sl = arr(l);
            both("evening doze 19:10-20:30, 70 min, gap " + gapMin + " min: not joined", sl, d0 - 3600, n1 + 600, L(new long[] {n0, n1, 28800}), L(new long[] {n0, n1, 28800}));
        }
        { // at exactly 30 min the 0.44.0 rule (any gap <= 30 min) joins it, as before; the new rule plays no part
            long n0 = d1 + 1800, n1 = n0 + 9 * 3600;
            List<Long> l = new ArrayList<>(); block(l, d0, d1, 4200); block(l, n0, n1, 28800); long[] sl = arr(l);
            both("evening doze, gap exactly 30 min: joined by the unchanged 30-min rule (old = new)", sl, d0 - 3600, n1 + 600, L(new long[] {d0, n1, 33000}), L(new long[] {d0, n1, 33000}));
        }
        // the same doze starting at 20:00:00 joins; at 19:59:59 it does not (edge of the evening guard)
        for (int sh : new int[] {0, -1}) {
            long s0 = t(2026, 12, 5, 20, 0) + sh, s1 = s0 + 4800, n0 = s1 + 2400, n1 = n0 + 9 * 3600;
            List<Long> l = new ArrayList<>(); block(l, s0, s1, 4200); block(l, n0, n1, 28800); long[] sl = arr(l);
            long[] want = sh == 0 ? new long[] {s0, n1, 33000} : new long[] {n0, n1, 28800};
            both("doze starting " + hm(s0) + ", 70 min, gap 40 min: " + (sh == 0 ? "joined" : "not joined"), sl, s0 - 3600, n1 + 600, L(want), L(new long[] {n0, n1, 28800}));
        }
        // BST: 20:00 London is 19:00 UTC
        for (int sh : new int[] {0, -1}) {
            long s0 = t(2026, 7, 15, 20, 0) + sh, s1 = s0 + 4800, n0 = s1 + 2400, n1 = n0 + 8 * 3600;
            List<Long> l = new ArrayList<>(); block(l, s0, s1, 4200); block(l, n0, n1, 25200); long[] sl = arr(l);
            long[] want = sh == 0 ? new long[] {s0, n1, 29400} : new long[] {n0, n1, 25200};
            both("BST doze starting " + hm(s0) + " London: " + (sh == 0 ? "joined" : "not joined"), sl, s0 - 3600, n1 + 600, L(want), L(new long[] {n0, n1, 25200}));
        }
        // after midnight: a block 00:20-01:40 (80 min) before a night from 02:20 joins (the guard runs from 20:00 through the night to 11:59)
        {
            long s0 = t(2026, 12, 6, 0, 20), s1 = t(2026, 12, 6, 1, 40), n0 = t(2026, 12, 6, 2, 20), n1 = t(2026, 12, 6, 9, 0);
            List<Long> l = new ArrayList<>(); block(l, s0, s1, 4800); block(l, n0, n1, 21600); long[] sl = arr(l);
            both("block 00:20-01:40, 80 min, gap 40 min: joined", sl, s0 - 3600, n1 + 600, L(new long[] {s0, n1, 26400}), L(new long[] {n0, n1, 21600}));
        }
        // pre-block sleep: 50 min no; 3599 s no; 3600 s yes (block 23:00-00:05, gap 37 min, night 00:42-07:30)
        for (long need : new long[] {3000, 3599, 3600}) {
            long s0 = t(2026, 12, 7, 23, 0), s1 = t(2026, 12, 8, 0, 5), n0 = s1 + 2220, n1 = t(2026, 12, 8, 7, 30);
            List<Long> l = new ArrayList<>(); block(l, s0, s1, need); block(l, n0, n1, 21600); long[] sl = arr(l);
            long[] want = need >= 3600 ? new long[] {s0, n1, 21600 + need} : new long[] {n0, n1, 21600};
            both("pre-block " + need + " s asleep, gap 37 min: " + (need >= 3600 ? "joined" : "not joined"), sl, s0 - 3600, n1 + 600, L(want), L(new long[] {n0, n1, 21600}));
        }
        // pre gap: 50 min no; 2701 s no; 2700 s yes (block 23:00-00:30, 89 min asleep)
        for (long gap : new long[] {3000, 2701, 2700}) {
            long s0 = t(2026, 12, 8, 23, 0), s1 = t(2026, 12, 9, 0, 30), n0 = s1 + gap, n1 = t(2026, 12, 9, 8, 0);
            List<Long> l = new ArrayList<>(); block(l, s0, s1, 5340); block(l, n0, n1, 21600); long[] sl = arr(l);
            long[] want = gap <= 2700 ? new long[] {s0, n1, 26940} : new long[] {n0, n1, 21600};
            both("pre-block 89 min, gap " + gap + " s: " + (gap <= 2700 ? "joined" : "not joined"), sl, s0 - 3600, n1 + 600, L(want), L(new long[] {n0, n1, 21600}));
        }
        // post-block after a 35-min wake: 60 min (decode log 123.3 test 7) no; 5399 s no; 5400 s yes
        for (long need : new long[] {3600, 5399, 5400}) {
            long n0 = t(2026, 12, 9, 23, 0), n1 = t(2026, 12, 10, 6, 0), q0 = n1 + 2100, q1 = q0 + 5700;
            List<Long> l = new ArrayList<>(); block(l, n0, n1, 21600); block(l, q0, q1, need); long[] sl = arr(l);
            long[] want = need >= 5400 ? new long[] {n0, q1, 21600 + need} : new long[] {n0, n1, 21600};
            both("post-block " + need + " s asleep after a 35-min wake: " + (need >= 5400 ? "joined" : "not joined"), sl, n0 - 3600, q1 + 600, L(want), L(new long[] {n0, n1, 21600}));
        }
        // post gap: 100 min asleep after 50 min no; 2701 s no; 2700 s yes
        for (long gap : new long[] {3000, 2701, 2700}) {
            long n0 = t(2026, 12, 10, 23, 0), n1 = t(2026, 12, 11, 6, 0), q0 = n1 + gap, q1 = q0 + 6300;
            List<Long> l = new ArrayList<>(); block(l, n0, n1, 21600); block(l, q0, q1, 6000); long[] sl = arr(l);
            long[] want = gap <= 2700 ? new long[] {n0, q1, 27600} : new long[] {n0, n1, 21600};
            both("post-block 100 min, gap " + gap + " s: " + (gap <= 2700 ? "joined" : "not joined"), sl, n0 - 3600, q1 + 600, L(want), L(new long[] {n0, n1, 21600}));
        }
        // a post-block has no clock guard (an early-morning or late-morning end is a night's end)
        {
            long n0 = t(2026, 12, 11, 23, 0), n1 = t(2026, 12, 12, 9, 30), q0 = n1 + 2400, q1 = q0 + 6000;
            List<Long> l = new ArrayList<>(); block(l, n0, n1, 30000); block(l, q0, q1, 6000); long[] sl = arr(l);
            both("post-block 10:10-11:50, 100 min, gap 40 min: joined", sl, n0 - 3600, q1 + 600, L(new long[] {n0, q1, 36000}), L(new long[] {n0, n1, 30000}));
        }
        // no block near: identical to 0.137.0
        {
            long n0 = t(2026, 12, 12, 23, 0), n1 = t(2026, 12, 13, 7, 0), e0 = n0 - 4 * 3600, e1 = e0 + 3600, q0 = n1 + 3 * 3600, q1 = q0 + 2400;
            List<Long> l = new ArrayList<>(); block(l, e0, e1, 3000); block(l, n0, n1, 25000); block(l, q0, q1, 2000); long[] sl = arr(l);
            both("night with no block near: same as 0.137.0", sl, e0 - 3600, q1 + 600, L(new long[] {n0, n1, 25000}), L(new long[] {n0, n1, 25000}));
        }
    }

    static void chains() {
        // two pre-blocks in a chain: 21:30-22:40 (65 min), wake 40, 23:20-00:30 (65 min), wake 40, night 01:10-08:00
        long a0 = t(2026, 11, 20, 21, 30), a1 = t(2026, 11, 20, 22, 40), b0 = t(2026, 11, 20, 23, 20), b1 = t(2026, 11, 21, 0, 30), n0 = t(2026, 11, 21, 1, 10), n1 = t(2026, 11, 21, 8, 0);
        { List<Long> l = new ArrayList<>(); block(l, a0, a1, 3900); block(l, b0, b1, 3900); block(l, n0, n1, 21600); long[] sl = arr(l);
          both("chain of two pre-blocks: both joined", sl, a0 - 3600, n1 + 600, L(new long[] {a0, n1, 29400}), L(new long[] {n0, n1, 21600})); }
        // the chain stops at the first block that fails: the earlier block starts 19:30 (guard)
        long c0 = t(2026, 11, 20, 19, 30), c1 = t(2026, 11, 20, 20, 40), c2 = t(2026, 11, 20, 21, 20), c3 = t(2026, 11, 20, 22, 30), m0 = t(2026, 11, 20, 23, 10), m1 = t(2026, 11, 21, 7, 0);
        { List<Long> l = new ArrayList<>(); block(l, c0, c1, 3900); block(l, c2, c3, 3900); block(l, m0, m1, 25200); long[] sl = arr(l);
          both("chain: block 21:20 joined, block 19:30 (guard) not", sl, c0 - 3600, m1 + 600, L(new long[] {c2, m1, 29100}), L(new long[] {m0, m1, 25200})); }
        // the chain stops when the nearer block fails (50 min), even though the one before it would qualify
        { List<Long> l = new ArrayList<>(); block(l, a0, a1, 3900); block(l, b0, b1, 3000); block(l, n0, n1, 21600); long[] sl = arr(l);
          both("chain: nearer block 50 min fails, the earlier one is not reached", sl, a0 - 3600, n1 + 600, L(new long[] {n0, n1, 21600}), L(new long[] {n0, n1, 21600})); }
        // post chain: two 95-min blocks after 40-min wakes both join; a second one of 80 min stops it
        long p0 = t(2026, 11, 22, 23, 0), p1 = t(2026, 11, 23, 4, 0);
        long q0 = p1 + 2400, q1 = q0 + 5900, r0 = q1 + 2400, r1 = r0 + 5900;
        { List<Long> l = new ArrayList<>(); block(l, p0, p1, 16000); block(l, q0, q1, 5700); block(l, r0, r1, 5700); long[] sl = arr(l);
          both("post chain of two 95-min blocks: both joined", sl, p0 - 3600, r1 + 600, L(new long[] {p0, r1, 27400}), L(new long[] {p0, p1, 16000})); }
        { List<Long> l = new ArrayList<>(); block(l, p0, p1, 16000); block(l, q0, q1, 5700); block(l, r0, r1, 4800); long[] sl = arr(l);
          both("post chain: the 80-min block after it is not joined", sl, p0 - 3600, r1 + 600, L(new long[] {p0, q1, 21700}), L(new long[] {p0, p1, 16000})); }
        // two 0.137.0 nights linked by a 100-min block (40-min wakes each side) become one: the first night's post-join takes the block, then the second night
        long e0 = t(2026, 11, 24, 19, 0), e1 = t(2026, 11, 24, 22, 30), f0 = t(2026, 11, 24, 23, 10), f1 = t(2026, 11, 25, 0, 50), g0 = t(2026, 11, 25, 1, 30), g1 = t(2026, 11, 25, 8, 40);
        { List<Long> l = new ArrayList<>(); block(l, e0, e1, 11880); block(l, f0, f1, 6000); block(l, g0, g1, 25200); long[] sl = arr(l);
          both("two old nights linked by a 100-min block: one night", sl, e0 - 3600, g1 + 600, L(new long[] {e0, g1, 43080}), L(new long[] {e0, e1, 11880}, new long[] {g0, g1, 25200})); }
        // ... with a 70-min block instead: the second night takes it (pre-join), the first night (from 19:00) stays apart (evening guard)
        long h0 = t(2026, 11, 24, 23, 10), h1 = t(2026, 11, 25, 0, 20), k0 = t(2026, 11, 25, 1, 0);
        { List<Long> l = new ArrayList<>(); block(l, e0, e1, 11880); block(l, h0, h1, 4200); block(l, k0, g1, 25200); long[] sl = arr(l);
          both("two old nights and a 70-min block: block joins the later night only", sl, e0 - 3600, g1 + 600, L(new long[] {e0, e1, 11880}, new long[] {h0, g1, 29400}), L(new long[] {e0, e1, 11880}, new long[] {k0, g1, 25200})); }
    }

    /** analyse() end to end on records of DayLog's window (cluster start - 2 h .. end + 10 min): the night starts / ends with the joined block. */
    static void endToEnd() {
        long p0 = t(2026, 12, 12, 23, 40), p1 = t(2026, 12, 13, 1, 10), n0 = t(2026, 12, 13, 1, 47), n1 = t(2026, 12, 13, 8, 29);
        List<Long> l = new ArrayList<>(); block(l, p0, p1, 5340); block(l, n0, n1, 21600); long[] sl = arr(l);
        List<long[]> cl = SleepNight.clusters(sl);
        SleepNight.Night nt = SleepNight.analyse(recs(sl, cl.get(0)[0] - 7200, cl.get(0)[1] + 600));
        T.ok("12-13 Dec analyse: a night", nt != null);
        if (nt != null) {
            T.eq("12-13 Dec analyse: bed (was 01:47 on this synthetic night, 01:34 on his)", hm(p0), hm(nt.bedTs));
            T.eq("12-13 Dec analyse: first sleep", hm(p0), hm(nt.firstSleepTs));
            T.eq("12-13 Dec analyse: end", hm(n1), hm(nt.endTs));
            T.eq("12-13 Dec analyse: asleep seconds = both blocks' SLEEP seconds", 26940, nt.asleepFrameS);
        }
        long m0 = t(2026, 10, 31, 22, 51), m1 = t(2026, 11, 1, 4, 39), q0 = t(2026, 11, 1, 5, 16), q1 = t(2026, 11, 1, 7, 53);
        List<Long> l2 = new ArrayList<>(); block(l2, m0, m1, 18600); block(l2, q0, q1, 9420); long[] sl2 = arr(l2);
        List<long[]> cl2 = SleepNight.clusters(sl2);
        SleepNight.Night n2 = SleepNight.analyse(recs(sl2, cl2.get(0)[0] - 7200, cl2.get(0)[1] + 600));
        T.ok("31 Oct analyse: a night", n2 != null);
        if (n2 != null) {
            T.eq("31 Oct analyse: bed", hm(m0), hm(n2.bedTs));
            T.eq("31 Oct analyse: end (was 04:39)", hm(q1), hm(n2.endTs));
            T.eq("31 Oct analyse: asleep seconds", 28020, n2.asleepFrameS);
        }
    }

    // ------------------------------------------------------------------ review fix R1: the window edge (analyse() re-clusters records from 2 h before the cluster)
    static int[] states(long[] sleep, long from, long to) { int[] st = new int[(int) (to - from + 1)]; for (long s : sleep) if (s >= from && s <= to) st[(int) (s - from)] = 2; return st; }
    static long[] secs(long from, long to) { long[] ts = new long[(int) (to - from + 1)]; for (int i = 0; i < ts.length; i++) ts[i] = from + i; return ts; }
    static long[] window(long[] sl, long[] cc) { return SleepNight.mainCluster(secs(cc[0] - 7200, cc[1] + 600), states(sl, cc[0] - 7200, cc[1] + 600)); }
    /** The candidate's window clustering without the edge (what mainCluster did before review fix R1). */
    static long[] windowNoEdge(long[] sl, long[] cc) {
        long from = cc[0] - 7200, to = cc[1] + 600; long[] ts = secs(from, to); int[] st = states(sl, from, to); byte[] s8 = new byte[st.length]; for (int i = 0; i < st.length; i++) s8[i] = (byte) st[i];
        List<Long> w = new ArrayList<>(); for (long s : sl) if (s >= from && s <= to) w.add(s);
        long[] best = null; for (long[] c : SleepNight.clusters(arr(w), SleepNight.gapsOf(ts, s8))) if (best == null || c[2] >= best[2]) best = c; return best;
    }
    static String mc(long[] c) { return c == null ? "null" : hm(c[0]) + " " + hm(c[1]) + " " + c[2]; }

    static void edge() {
        T.eq("PRE_JOIN_EDGE_S = NAP_GUARD_S + 600 (a cut unit starts at most 40 min into the window)", 2400L, SleepNight.PRE_JOIN_EDGE_S);
        // sofa doze 19:45-21:30 (95 min asleep), awake 40 min, bed 22:10-05:45: the whole log refuses it (starts 19:45); the window (from 20:10) cuts it to a 20:10 start
        { long d0 = t(2026, 12, 15, 19, 45), d1 = t(2026, 12, 15, 21, 30), n0 = t(2026, 12, 15, 22, 10), n1 = t(2026, 12, 16, 5, 45);
          List<Long> l = new ArrayList<>(); block(l, d0, d1, 5700); block(l, n0, n1, 25200); long[] sl = arr(l);
          List<long[]> cl = both("doze 19:45-21:30, bed 22:10: not joined (whole log)", sl, d0 - 3600, n1 + 600, L(new long[] {n0, n1, 25200}), L(new long[] {n0, n1, 25200}));
          T.eq("doze 19:45 cut by the window at 20:10: main cluster of the window = the whole-log night", mc(cl.get(0)), mc(window(sl, cl.get(0))));
          T.ok("... the candidate without the edge joined the cut doze (the fault R1 fixes)", windowNoEdge(sl, cl.get(0))[0] < n0);
          SleepNight.Night nt = SleepNight.analyse(recs(sl, cl.get(0)[0] - 7200, cl.get(0)[1] + 600));
          T.eq("doze cut by the window: analyse bed 22:10 (0.137.0: 22:10; candidate without R1: 20:21)", hm(n0), nt == null ? "null" : hm(nt.bedTs));
          T.eq("doze cut by the window: analyse asleep = the night's SLEEP seconds", 25200, nt == null ? -1 : nt.asleepFrameS); }
        // BST: doze 19:40-21:40 (100 min), awake 35 min, bed 22:15-06:30
        { long d0 = t(2026, 6, 20, 19, 40), d1 = t(2026, 6, 20, 21, 40), n0 = t(2026, 6, 20, 22, 15), n1 = t(2026, 6, 21, 6, 30);
          List<Long> l = new ArrayList<>(); block(l, d0, d1, 6000); block(l, n0, n1, 27000); long[] sl = arr(l);
          List<long[]> cl = SleepNight.clusters(sl);
          T.eq("BST doze 19:40, bed 22:15: whole-log night", hm(n0), hm(cl.get(0)[0]));
          SleepNight.Night nt = SleepNight.analyse(recs(sl, cl.get(0)[0] - 7200, cl.get(0)[1] + 600));
          T.eq("BST doze cut by the window: analyse bed 22:15", hm(n0), nt == null ? "null" : hm(nt.bedTs)); }
        // the cut falls in a wake inside the doze: blocks 19:30-20:05 and 20:25-21:30 (one cluster from 19:30 in the whole log), awake 40 min, bed 22:10
        { long a0 = t(2026, 12, 17, 19, 30), a1 = t(2026, 12, 17, 20, 5), b0 = t(2026, 12, 17, 20, 25), b1 = t(2026, 12, 17, 21, 30), n0 = t(2026, 12, 17, 22, 10), n1 = t(2026, 12, 18, 5, 45);
          List<Long> l = new ArrayList<>(); block(l, a0, a1, 1800); block(l, b0, b1, 3700); block(l, n0, n1, 25200); long[] sl = arr(l);
          List<long[]> cl = both("doze 19:30 with a 20-min wake, bed 22:10: not joined (whole log)", sl, a0 - 3600, n1 + 600, L(new long[] {n0, n1, 25200}), L(new long[] {n0, n1, 25200}));
          T.eq("window from 20:10 sees only the doze's second block (20:25, 62 min): not pre-joined", mc(cl.get(0)), mc(window(sl, cl.get(0))));
          T.ok("... the candidate without the edge joined it", windowNoEdge(sl, cl.get(0))[0] == b0); }
        // the edge exactly: a 70-min block starting 2400 s after the window's first record is refused there, at 2401 s it joins (the whole log joins both)
        for (long off : new long[] {2400, 2401}) {
            long w0 = t(2026, 12, 19, 20, 0), p0 = w0 + off, p1 = p0 + 4800, n0 = p1 + 2400, n1 = n0 + 8 * 3600;
            List<Long> l = new ArrayList<>(); block(l, p0, p1, 4200); block(l, n0, n1, 25200); long[] sl = arr(l);
            T.eq("edge " + off + " s: whole log joins the block", hm(p0), hm(SleepNight.clusters(sl).get(0)[0]));
            long[] m = SleepNight.mainCluster(secs(w0, n1 + 600), states(sl, w0, n1 + 600));
            T.eq("edge " + off + " s: window main cluster starts " + (off > 2400 ? "with the block" : "with the night"), hm(off > 2400 ? p0 : n0), m == null ? "null" : hm(m[0]));
        }
        // a chain seen whole by the window: two pre-blocks (21:30, 23:20) and the night 01:10: analyse bed 21:30
        { long a0 = t(2026, 11, 20, 21, 30), a1 = t(2026, 11, 20, 22, 40), b0 = t(2026, 11, 20, 23, 20), b1 = t(2026, 11, 21, 0, 30), n0 = t(2026, 11, 21, 1, 10), n1 = t(2026, 11, 21, 8, 0);
          List<Long> l = new ArrayList<>(); block(l, a0, a1, 3900); block(l, b0, b1, 3900); block(l, n0, n1, 21600); long[] sl = arr(l);
          List<long[]> cl = SleepNight.clusters(sl);
          SleepNight.Night nt = SleepNight.analyse(recs(sl, cl.get(0)[0] - 7200, cl.get(0)[1] + 600));
          T.eq("chain of two pre-blocks through analyse: bed 21:30", hm(a0), nt == null ? "null" : hm(nt.bedTs)); }
        // KNOWN LIMIT (fallback to 0.137.0): the strap went on 5 min before a qualifying block (no records before it): the whole log joins the block, the window cannot tell
        // a strap put on from a cut and keeps the night alone, as 0.137.0 did; with 40 min + 1 s of records before the block the window joins it too
        { long p0 = t(2026, 12, 12, 23, 40), p1 = t(2026, 12, 13, 1, 10), n0 = t(2026, 12, 13, 1, 47), n1 = t(2026, 12, 13, 8, 29);
          List<Long> l = new ArrayList<>(); block(l, p0, p1, 5340); block(l, n0, n1, 21600); long[] sl = arr(l);
          T.eq("strap on 5 min before the block: whole log joins it", hm(p0), hm(SleepNight.clusters(sl).get(0)[0]));
          long[] m = SleepNight.mainCluster(secs(p0 - 300, n1 + 600), states(sl, p0 - 300, n1 + 600));
          T.eq("strap on 5 min before the block: window main cluster = the night alone (0.137.0 result)", hm(n0), m == null ? "null" : hm(m[0]));
          long[] m2 = SleepNight.mainCluster(secs(p0 - 2401, n1 + 600), states(sl, p0 - 2401, n1 + 600));
          T.eq("strap on 40 min 1 s before the block: window main cluster from the block", hm(p0), m2 == null ? "null" : hm(m2[0])); }
        // 400 fixed-seed evening layouts (doze from 18:00-22:00 London, 60-150 min, 31-45 min awake, a 6-9 h night; GMT and BST days): the window's main cluster
        // (records every second from 2 h before the whole-log night) starts where the whole log's night starts
        Random r = new Random(1381L); int bad = 0, badNoEdge = 0, joined = 0, n = 400;
        for (int it = 0; it < n; it++) {
            long day = t(2026, 1, 3, 0, 0) + (long) r.nextInt(355) * 86400L;
            long d0 = day + 18 * 3600 + r.nextInt(4 * 3600), span = 3600 + r.nextInt(5400), d1 = d0 + span;
            long dsl = Math.max(3000, Math.round((span + 1) * (0.6 + 0.4 * r.nextDouble()))); dsl = Math.min(dsl, span + 1);
            long n0 = d1 + 1860 + r.nextInt(841), nspan = 6 * 3600 + r.nextInt(3 * 3600), n1 = n0 + nspan;
            long nsl = Math.min(nspan + 1, Math.round((nspan + 1) * (0.85 + 0.15 * r.nextDouble())));
            List<Long> l = new ArrayList<>(); block(l, d0, d1, dsl); block(l, n0, n1, nsl); long[] sl = arr(l);
            List<long[]> cl = SleepNight.clusters(sl, awakeGaps(sl, d0 - 3 * 3600, n1 + 3600));
            if (cl.size() != 1) { bad++; continue; }
            long[] cc = cl.get(0); if (cc[0] == d0) joined++;
            long[] m = window(sl, cc), m0 = windowNoEdge(sl, cc);
            if (m == null || m[0] != cc[0]) bad++;
            if (m0 == null || m0[0] != cc[0]) badNoEdge++;
        }
        System.out.println("  edge layouts: " + n + ", doze joined by the whole log " + joined + ", window start differs: " + bad + " (candidate without the edge: " + badNoEdge + ")");
        T.eq("edge layouts: the window's main cluster starts where the whole-log night starts (all " + n + ")", 0, bad);
        T.ok("edge layouts exercise the fault: without the edge the window differs on some (" + badNoEdge + ")", badNoEdge > 0);
        T.ok("edge layouts hold joined dozes too (" + joined + ")", joined > 0);
    }

    // ------------------------------------------------------------------ 2,000 fixed-seed random layouts
    static void random() {
        Random r = new Random(138262L);
        int layouts = 2000, quiet = 0, joins = 0, sameQuiet = 0, diffJoins = 0, refOk = 0, shapeOk = 0, withGaps = 0;
        for (int it = 0; it < layouts; it++) {
            long t0 = t(2026, 3, 1, 15, 0) + (long) r.nextInt(275) * 86400L + r.nextInt(5 * 3600);
            List<Long> l = new ArrayList<>();
            List<long[]> gapsIv = new ArrayList<>();                          // {from, to, kind} of the gaps between blocks
            long tt = t0; int nseg = 3 + r.nextInt(4); boolean near = it % 2 == 0;      // near: medium and night blocks take turns, mostly 30-48 min apart
            for (int s = 0; s < nseg; s++) {
                int kind = near ? (s % 2 == 1 ? 0 : 4 + r.nextInt(5)) : r.nextInt(10);
                long span = kind < 4 ? 3 * 3600 + r.nextInt(6 * 3600) : kind < 9 ? 3000 + r.nextInt(6000) : 600 + r.nextInt(4200);
                long m = span + 1, n;
                int pick = r.nextInt(12);
                if (pick == 0 && m >= 3600) n = Math.min(m, 3599 + r.nextInt(2));
                else if (pick == 1 && m >= 5400) n = Math.min(m, 5399 + r.nextInt(2));
                else n = Math.max(m / 2, Math.min(m, Math.round(m * (0.5 + 0.5 * r.nextDouble()))));
                n = Math.max(n, (m - n + 499) / 500 + 1);
                block(l, tt, tt + span, n);
                tt += span;
                if (s == nseg - 1) break;
                int g = near && r.nextInt(5) > 0 ? r.nextInt(14) : r.nextInt(20);
                long gap = g < 12 ? 1801 + r.nextInt(900) : g < 14 ? 2699 + r.nextInt(3) : g < 16 ? 2701 + r.nextInt(7300) : g < 18 ? 10800 + r.nextInt(5 * 3600) : 601 + r.nextInt(1199);
                gapsIv.add(new long[] {tt + 1, tt + gap - 1, r.nextInt(4)});
                if (gap > 2400 && r.nextInt(5) == 0) { long mid = tt + gap / 2, len = 60 + r.nextInt(400); for (long q = mid; q < mid + len; q++) l.add(q); }      // a short SLEEP run inside the gap (no block)
                tt += gap;
            }
            java.util.Collections.sort(l);
            long[] sl = arr(l);
            SleepNight.GapStates gs = null;
            if (r.nextBoolean()) {                                            // records with band states: awake / up / none / mixed per gap, still or awake in the holes
                withGaps++;
                long from = sl[0] - 3600, to = sl[sl.length - 1] + 3600; int holeSt = r.nextInt(2);
                boolean[] isSl = new boolean[(int) (to - from + 1)]; for (long s : sl) isSl[(int) (s - from)] = true;
                byte[] kindAt = new byte[isSl.length]; Arrays.fill(kindAt, (byte) 9);
                for (long[] gv : gapsIv) for (long q = gv[0]; q <= gv[1]; q++) kindAt[(int) (q - from)] = (byte) gv[2];
                long[] ts = new long[isSl.length]; byte[] st = new byte[isSl.length]; int c = 0;
                for (int i = 0; i < isSl.length; i++) {
                    if (isSl[i]) { ts[c] = from + i; st[c++] = 2; continue; }
                    int k = kindAt[i];
                    if (k == 2) continue;                                     // the strap logged nothing here
                    ts[c] = from + i; st[c++] = (byte) (k == 9 ? holeSt : k == 0 ? 0 : k == 1 ? 3 : (i % 7 == 0 ? 0 : 3));
                }
                gs = SleepNight.gapsOf(Arrays.copyOf(ts, c), Arrays.copyOf(st, c));
            }
            List<long[]> pass1 = new ArrayList<>();
            List<long[]> od = oldClusters(sl, gs, pass1);
            List<long[]> nw = SleepNight.clusters(sl, gs);
            boolean q = anyQualifies(od, pass1);
            if (q) { joins++; if (!same(nw, od)) diffJoins++; } else { quiet++; if (same(nw, od)) sameQuiet++; }
            if (same(nw, refNew(od, pass1))) refOk++;
            boolean shape = true;
            for (int i = 0; i < nw.size(); i++) { long[] c = nw.get(i); if (!SleepNight.nightSized(c) || (i > 0 && c[0] <= nw.get(i - 1)[1])) shape = false; }
            for (long[] o : od) { boolean in = false; for (long[] c : nw) if (o[0] >= c[0] && o[1] <= c[1]) in = true; if (!in) shape = false; }
            long sumNew = 0, sumOld = 0; for (long[] c : nw) sumNew += c[2]; for (long[] c : od) sumOld += c[2];
            if (sumNew < sumOld) shape = false;
            if (shape) shapeOk++;
        }
        System.out.println("  random layouts: " + layouts + " (" + withGaps + " with gap records), no qualifying block " + quiet + ", a qualifying block " + joins);
        T.ok("random: at least 400 layouts with no qualifying block (" + quiet + ")", quiet >= 400);
        T.ok("random: at least 400 layouts with a qualifying block (" + joins + ")", joins >= 400);
        T.eq("random: no qualifying block -> byte-identical to the 0.137.0 clusters()", quiet, sameQuiet);
        T.eq("random: a qualifying block -> the clusters change", joins, diffJoins);
        T.eq("random: new clusters() = the rule written a second way (refNew) on every layout", layouts, refOk);
        T.eq("random: every new cluster night-sized, in order, holding every old night, sleep never less", layouts, shapeOk);
    }

    static void rules() throws Exception {
        // was: T.eq("DayLog.NIGHT_RULE 16 (0.144.0 RULE16: renewed on purpose; was 15, BREATHV2)", 16, DayLog.NIGHT_RULE);      // 0.144.0 RULE16: renewed on purpose      // 0.149.0 R (was)
        T.eq("DayLog.NIGHT_RULE 18 (0.150.0 M1: renewed on purpose; was 17, 0.149.0 R)", 18, DayLog.NIGHT_RULE);      // 0.150.0 M1: renewed on purpose: night rule 18 / rest rule 8 (0.150.0: M1 the sleep-start credit shown as light, N the placement in the stager cache key)
        // was: T.eq("DayLog.NIGHT_RULE 17 (0.149.0 R: renewed on purpose; was 16, RULE16)", 17, DayLog.NIGHT_RULE);      // 0.149.0 R: renewed on purpose: night rule 17 (STAGER2 on strap-only nights + the onset frame)      // 0.150.0 M1 (was)
        // was: T.eq("RhythmData.REST_RULE 6 (0.144.0 RULE16: renewed on purpose, bumped with the night rule as its own comment asks; was 5)", 6, RhythmData.REST_RULE);      // 0.144.0 RULE16: renewed on purpose      // 0.149.0 R (was)
        T.eq("RhythmData.REST_RULE 8 (0.150.0 M1: renewed on purpose, bumped with night rule 18; was 7)", 8, RhythmData.REST_RULE);      // 0.150.0 M1: renewed on purpose: night rule 18 / rest rule 8 (0.150.0: M1 the sleep-start credit shown as light, N the placement in the stager cache key)
        // was: T.eq("RhythmData.REST_RULE 7 (0.149.0 R: renewed on purpose, bumped with night rule 17; was 6)", 7, RhythmData.REST_RULE);      // 0.149.0 R: renewed on purpose: rest rule 7 with night rule 17 (coordinator's decision)      // 0.150.0 M1 (was)
        String aw = T.text(SRC + "AlertWatch.java"), dl = T.text(SRC + "DayLog.java"), rd = T.text(SRC + "RhythmData.java");
        // was: T.eq("AlertWatch.java byte-identical to 0.137.0 (its refresh on a new rule unchanged)", ALERTWATCH_0137, sha(T.text(SRC + "AlertWatch.java")));      // 0.151.1 DATAFIX (was)
        T.eq("AlertWatch.java byte-identical to 0.137.0 (its refresh on a new rule unchanged)", ALERTWATCH_0137, sha(UpdateCheckTest.un1511(T.text(SRC + "AlertWatch.java"))));      // 0.151.1 DATAFIX: renewed on purpose, AlertWatch reads the newest record (RestScan)
        T.ok("AlertWatch refreshes the kept nights when nc_rule != DayLog.NIGHT_RULE", aw.contains("p.getInt(\"nc_rule\", 0) == DayLog.NIGHT_RULE) return;") && aw.contains(".putInt(\"nc_rule\", DayLog.NIGHT_RULE).apply();"));
        T.ok("DayLog rebuilds night_stats once on a higher rule (line unchanged)", dl.contains("if (mp.getInt(\"night_rule\", 0) < NIGHT_RULE) { d.execSQL(\"DELETE FROM night_stats\"); mp.edit().putInt(\"night_rule\", NIGHT_RULE).apply(); }"));
        T.ok("RhythmData keys the cached rest nights by REST_RULE (line unchanged)", rd.contains("String key = REST_RULE + \"_\" + cc[0] + \"_\" + cc[1];"));
    }

    static String sha(String s) throws Exception {
        StringBuilder b = new StringBuilder(); for (byte x : MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8))) b.append(String.format("%02x", x & 255)); return b.toString();
    }
    /** The file with every line tagged TAG and every TAG begin..end block taken out, and a tagged 'was' line turned back into the old line (prefix restored, tag dropped). */
    static String strip(String src, String wasPrefix, String oldPrefix) {
        String[] ln = src.split("\n", -1); StringBuilder o = new StringBuilder(); boolean in = false, firstLine = true;
        for (String s : ln) {
            String keep = null;
            if (s.contains("// " + TAG + " begin")) in = true;
            else if (s.contains("// " + TAG + " end")) in = false;
            else if (in) { }
            else if (s.contains(TAG + " (was)") && wasPrefix != null && s.startsWith(wasPrefix)) keep = oldPrefix + s.substring(wasPrefix.length(), s.lastIndexOf("      // " + TAG + " (was)"));
            else if (!s.contains(TAG)) keep = s;
            if (keep != null) { if (!firstLine) o.append('\n'); o.append(keep); firstLine = false; }
        }
        return o.toString();
    }
    static int tagged(String src) { int n = 0; for (String s : src.split("\n", -1)) if (s.contains(TAG)) n++; return n; }

    static void sources() throws Exception {
        String sn = NightBreathFuseTest.unfuse(SleepPolishTest.unpolish(NightBreathFuseTest.unv2(NightBreathFuseTest.unrf(T.text(SRC + "SleepNight.java"))))), dl = NightBreathFuseTest.unfuse(NightBreathFuseTest.unv2(UpdateCheckTest.un142(T.text(SRC + "DayLog.java")))), rd = UpdateCheckTest.un144(T.text(SRC + "RhythmData.java"));      // 0.144.0: un144 first; 0.141.0: REVIEWFIX, then BREATHV2, then SLEEPPOLISH, then BREATHFUSE lines out first
        T.eq("SleepNight.java with the SPLITFIX lines and block taken out and the was-line restored = 0.137.0 (SHA-256)", SLEEPNIGHT_0137, sha(strip(sn, "        // was: try { for (long[] c : clusters(", "        try { for (long[] c : clusters(")));      // review fix R1: mainCluster's one line
        T.eq("DayLog.java with the SPLITFIX lines taken out and the was-line restored = 0.137.0 (SHA-256)", DAYLOG_0137, sha(strip(dl, "    // was: NIGHT_RULE = 12;", "    static final int NIGHT_RULE = 12;")));
        T.eq("RhythmData.java with the SPLITFIX lines taken out and the was-line restored = 0.137.0 (SHA-256)", RHYTHMDATA_0137, sha(strip(rd, "    // was: REST_RULE = 4;", "    static final int REST_RULE = 4;")));
        System.out.println("  tagged lines: SleepNight " + tagged(sn) + ", DayLog " + tagged(dl) + ", RhythmData " + tagged(rd));
        T.eq("DayLog: one NIGHT_RULE definition", 1, count(dl, "static final int NIGHT_RULE = "));
        T.ok("DayLog: NIGHT_RULE = 13 tagged", dl.contains("static final int NIGHT_RULE = 13;      // " + TAG));
        T.eq("RhythmData: one REST_RULE definition", 1, count(rd, "static final int REST_RULE = "));
        // clusters(): the pass-1 copy after pass 1, splitFix once between pass 2 and the night-sized filter
        int c0 = sn.indexOf("static List<long[]> clusters(long[] sleepTs, GapStates gaps) {"), c1 = sn.indexOf("private static double median(", c0);
        String body = c0 < 0 || c1 < 0 ? "" : sn.substring(c0, c1);
        int pass1End = body.indexOf("if (cur != null) out.add(cur);"), copy = body.indexOf("List<long[]> first = new ArrayList<>(); for (long[] c : out) first.add(c.clone());"),
            pass2 = body.indexOf("List<long[]> joined = new ArrayList<>();"), pass2End = body.indexOf("else joined.add(c);"), call = body.indexOf("joined = splitFix(joined, first, edgeOf(gaps));"),
            filter = body.indexOf("for (long[] c : joined) if (nightSized(c)) keep.add(c);");
        T.ok("clusters(): pass 1 < copy < pass 2 < pass 2 end < splitFix < night-sized filter", pass1End > 0 && pass1End < copy && copy < pass2 && pass2 < pass2End && pass2End < call && call < filter);
        T.eq("splitFix called once in clusters() (with the edge of its gap states)", 1, count(sn, "splitFix(joined, first, edgeOf(gaps))"));
        int b0 = sn.indexOf("// " + TAG + " begin"), b1 = sn.indexOf("// " + TAG + " end");
        String blk = b0 < 0 || b1 < 0 ? "" : sn.substring(b0, b1);
        T.ok("the SPLITFIX block holds the constants, eveningStart and splitFix", blk.contains("static final long PRE_JOIN_GAP_S = 2700L;") && blk.contains("static final long PRE_JOIN_MIN_S = 3600L;") && blk.contains("static final int PRE_JOIN_FROM_H = 20;")
                && blk.contains("static final long POST_JOIN_GAP_S = 2700L;") && blk.contains("static final long POST_JOIN_MIN_S = 5400L;") && blk.contains("static boolean eveningStart(long ts)") && blk.contains("static List<long[]> splitFix("));
        T.ok("the SPLITFIX block reads no database, file, clock or phone setting", !blk.contains("System.currentTimeMillis") && !blk.contains("TimeZone.getDefault") && !blk.contains("SQLite") && !blk.contains("File") && !blk.contains("Context"));
        T.ok("mainCluster takes clusters() with the window's gap states and its first record as the edge (review fix R1)", sn.contains("for (long[] c : clusters(Arrays.copyOf(sl, ns), new EdgeGaps(gapsOf(ts, s8), ts.length > 0 ? ts[0] : Long.MIN_VALUE))) if (best == null || c[2] >= best[2]) best = c;"));
        T.eq("EdgeGaps made only in mainCluster", 1, count(sn, "new EdgeGaps("));
    }
    static int count(String s, String sub) { int n = 0, i = 0; while ((i = s.indexOf(sub, i)) >= 0) { n++; i += sub.length(); } return n; }
}
