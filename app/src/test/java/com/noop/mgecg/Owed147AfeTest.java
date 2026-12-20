package com.noop.mgecg;

// FILE VERSION 0.147.0 (19 Dec 2026): (FINAL, 20 Dec) shortFlag check renewed on purpose for REVIEW-CODE-2 BUG-1 (2,700 s, at most).
// FILE VERSION 0.147.0 (19 Dec 2026): (TESTS-2) NEW. Tests owed after the 0.147.0 fix round for AfeWatch (R4 / AFEWIN / SMOKE-1 F1) and its predictor Spo2Catch (fixD_REPORT 'tests still
//   owed', audit_tests 3.1 items 4 / 7, section 6 R4): the State and Win encode / decode round trip with every field distinct (the R4 miss count, the remembered captures), each byte of the
//   setting word 75-80 changing alone, isSub4's high byte, the HOLD_S edges, the re-sent / new-index-run edges, pending entry 0, the PENDING_MAX overflow, the R20 freshness filter;
//   windowVerdict at every edge of the window words (WORDS_MIN, t - 10 .. t + 630, 2 s before a capture, CAP_LATE_S, the busy / raw-frame / 50-a-second capture starts, the 90 % cover,
//   the state check), the cross-night reset at exactly 2,700 s, nextSlot's 5-s match, the capture memory across pulls (earliest kept, CAPS_MAX), the predictor is Spo2Catch's own plan
//   (source); Spo2Catch: a slot at exactly 'until' (HORIZON 12 h), the valid-run rule (6 s, 70-100), the index-run selection (+120 s, ties, fallback, the 600-s jump), the A4 frame
//   filter and window, nearWindow edges, the event-120 period loop. Synthetic records only.

import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;

public final class Owed147AfeTest {
    private Owed147AfeTest() {}

    static final String SRC = "app/src/main/java/com/noop/mgecg/";
    static void le(byte[] b, int o, long v, int n) { for (int i = 0; i < n; i++) b[o + i] = (byte) (v >>> (8 * i)); }
    /** R18: index, second, setting bytes 75-80 as given (b76 low nibble = the step). */
    static byte[] r18(long idx, long ts, int b75, int b76, int b77, int b78, int b79, int b80) {
        byte[] f = new byte[124]; f[0] = (byte) 0xAA; f[1] = 1; f[8] = 47; f[9] = 18; le(f, 11, idx, 4); le(f, 15, ts, 4);
        f[75] = (byte) b75; f[76] = (byte) b76; f[77] = (byte) b77; f[78] = (byte) b78; f[79] = (byte) b79; f[80] = (byte) b80; return f;
    }
    static byte[] r18(long idx, long ts) { return r18(idx, ts, 80, 5, 1, 12, 2, 12); }
    /** A SLEEP record (state 2, optical at 25 a second: byte 10 bit 7), bytes 78-80 12 / 2 / 12 (no window). */
    static byte[] sleep(long ts) { byte[] f = r18(9000000L + ts - 1797600000L, ts); f[81] = (byte) (2 << 4); f[10] = (byte) 0x80; return f; }
    static void words(byte[] f) { f[78] = 11; f[79] = (byte) 178; f[80] = 7; }
    static byte[] r20(long ts) { byte[] f = new byte[2140]; f[0] = (byte) 0xAA; f[1] = 1; f[8] = 47; f[9] = 20; le(f, 15, ts, 4); return f; }
    static List<Long> L(long... v) { List<Long> o = new ArrayList<>(); for (long x : v) o.add(x); return o; }

    public static void main(String[] a) throws Exception {
        T.suite("Owed147AfeTest");
        state();
        word();
        hold();
        resent();
        pending();
        r20fresh();
        verdict();
        runs();
        caps();
        predictor();
        spo2plan();
        spo2runs();
        spo2misc();
        extra();
        System.exit(T.done());
    }

    static void state() {
        AfeWatch.State s = new AfeWatch.State();
        s.lastIdx = 11; s.lastWord = 0x123456789ABL; s.lastTs = 1797000001L; s.flagged = true; s.flagTs = 1797000002L; s.flagMs = 1797000003000L; s.restartSeenMs = 1797000004000L; s.ignoreBefore = 1797000005L;
        s.pending.add(1797000006L); s.pending.add(1797000007L);
        String e = s.encode();
        T.eq("State.encode: '2,' then every field in order, pending joined by ':'", "2,11,1250999896491,1797000001,1,1797000002,1797000003000,1797000004000,1797000005,1797000006:1797000007", e);
        AfeWatch.State d = AfeWatch.State.decode(e);
        T.ok("State round trip: lastIdx, lastWord, lastTs", d.lastIdx == 11 && d.lastWord == 0x123456789ABL && d.lastTs == 1797000001L);
        T.ok("State round trip: flagged, flagTs, flagMs", d.flagged && d.flagTs == 1797000002L && d.flagMs == 1797000003000L);
        T.ok("State round trip: restartSeenMs, ignoreBefore", d.restartSeenMs == 1797000004000L && d.ignoreBefore == 1797000005L);
        T.eq("State round trip: pending (order kept)", "[1797000006, 1797000007]", d.pending.toString());
        T.eq("State round trip: encode(decode(e)) = e", e, d.encode());
        s.flagged = false; s.pending.clear();
        AfeWatch.State d2 = AfeWatch.State.decode(s.encode());
        T.ok("State round trip: not flagged, no pending (empty last field)", !d2.flagged && d2.pending.isEmpty() && d2.flagTs == 1797000002L && s.encode().endsWith(",1797000005,"));
        T.ok("State.decode: 9 fields or version 3 -> fresh", AfeWatch.State.decode("2,1,2,3,1,5,6,7,8").lastIdx == -1L && AfeWatch.State.decode("3,1,2,3,1,5,6,7,8,").lastIdx == -1L && AfeWatch.State.decode(null).lastIdx == -1L);
        T.ok("State.decode: flagged only on '1'", !AfeWatch.State.decode("2,1,2,3,2,5,6,7,8,").flagged && AfeWatch.State.decode("2,1,2,3,1,5,6,7,8,").flagged);
        // Win: every field distinct (FixA147Test's case had lastT = firstMissT = lastMissT)
        AfeWatch.Win w = new AfeWatch.Win(); w.lastT = 101; w.miss = 2; w.firstMissT = 102; w.lastWrist = 103; w.lastMissT = 104; w.caps.put(200L, 195L); w.caps.put(300L, 290L);
        String we = w.encode();
        T.eq("Win.encode: '3,lastT,miss,firstMissT,lastWrist,lastMissT,t:c;...'", "3,101,2,102,103,104,200:195;300:290", we);
        AfeWatch.Win wd = AfeWatch.Win.decode(we);
        T.ok("Win round trip: lastT 101, miss 2 (the R4 missed count), firstMissT 102, lastWrist 103, lastMissT 104, caps", wd.lastT == 101 && wd.miss == 2 && wd.firstMissT == 102 && wd.lastWrist == 103 && wd.lastMissT == 104
                && wd.caps.size() == 2 && wd.caps.get(200L) == 195L && wd.caps.get(300L) == 290L && we.equals(wd.encode()));
        AfeWatch.Win w1 = AfeWatch.Win.decode("1,7,2,5"), w2 = AfeWatch.Win.decode("2,7,0,5,11");
        T.ok("Win.decode: the '1,...' form (no wrist), the '2,...' form with miss 0 keeps lastMissT 0", w1.lastT == 7 && w1.miss == 2 && w1.firstMissT == 5 && w1.lastMissT == 7 && w2.lastWrist == 11 && w2.lastMissT == 0L);
        T.ok("Win.decode: wrong field counts -> fresh ('1' with 5, '2' with 4, '3' with 6)", AfeWatch.Win.decode("1,7,2,5,9").lastT == 0 && AfeWatch.Win.decode("2,7,2,5").lastT == 0 && AfeWatch.Win.decode("3,7,2,5,9,9").lastT == 0);
        T.ok("Win.decode: a cap without its ':' is skipped", AfeWatch.Win.decode("3,1,0,0,0,0,5;6:7").caps.size() == 1);
    }

    static void word() {
        byte[] f = r18(1, 1, 0x12, 0xF3, 0x45, 0x67, 0x89, 0xAB);
        T.eq("word: byte 75 << 36 | byte 76 low nibble << 32 | 77 << 24 | 78 << 16 | 79 << 8 | 80", 0x123456789ABL, AfeWatch.word(f));
        int[] off = { 75, 77, 78, 79, 80 };
        for (int o : off) {
            AfeWatch.State st = new AfeWatch.State(); List<byte[]> fr = new ArrayList<>();
            for (int i = 0; i < 4; i++) { byte[] g = r18(100 + i, 5000 + i); if (i >= 2) g[o] = (byte) (g[o] + 1); fr.add(g); }
            AfeWatch.Out out = AfeWatch.step(st, fr, L(5002), 1000L, 0L);
            T.eq("byte " + o + " changing alone is one change (matched by the sub 4 at that second)", "1/1", out.changes + "/" + out.matched);
        }
        AfeWatch.State st = new AfeWatch.State(); List<byte[]> fr = new ArrayList<>();
        for (int i = 0; i < 4; i++) { byte[] g = r18(100 + i, 5000 + i); g[76] = (byte) (i >= 2 ? 0x16 : 0x15); fr.add(g); }
        T.eq("byte 76 low nibble changing alone (5 -> 6, rail nibble 1) is one change", 1, AfeWatch.step(st, fr, L(), 1000L, 0L).changes);
        T.ok("isSub4: u16 @1 must be 4 (01 04 01 = 260 is not; 00 04 00 is)", !AfeWatch.isSub4(new byte[] { 1, 4, 1 }) && AfeWatch.isSub4(new byte[] { 0, 4, 0 }) && !AfeWatch.isSub4(new byte[] { 4, 0, 0 }) && !AfeWatch.isSub4(new byte[] { 1, 4 }));
    }

    /** A state with pending changes from earlier pulls; one pull whose newest record is at newestTs (no change in it). */
    static boolean flagsWith(long before, long newestTs, long... pend) {
        AfeWatch.State st = new AfeWatch.State(); st.lastTs = before; for (long p : pend) st.pending.add(p);
        List<byte[]> fr = new ArrayList<>(); fr.add(r18(77, newestTs));
        AfeWatch.step(st, fr, L(), 1000L, 0L);
        return st.flagged;
    }

    static void hold() {
        T.ok("HOLD_S: the third pending change exactly 10 s before the pull's newest record counts -> flag", flagsWith(1000, 310, 100, 200, 300));
        T.ok("HOLD_S: 9 s before -> not yet", !flagsWith(1000, 309, 100, 200, 300));
        T.ok("D2: a pending change at exactly the last record of earlier pulls counts (t <= before)", flagsWith(300, 400, 100, 200, 300));
        T.ok("D2: one after it does not (two judged)", !flagsWith(299, 400, 100, 200, 300));
        T.ok("RUN_FLAG: two judged pending changes never flag", !flagsWith(1000, 999, 100, 200));
        AfeWatch.State st = new AfeWatch.State(); st.lastTs = 1000; st.pending.add(100L); st.pending.add(200L); st.pending.add(300L);
        List<byte[]> fr = new ArrayList<>(); fr.add(r18(77, 310));
        AfeWatch.Out o = AfeWatch.step(st, fr, L(), 4242L, 0L);
        T.ok("the flag: why sub4, since the first pending change, flagMs = the pull's phone time; the line names run 3, first 100, last 300", st.flagTs == 100 && st.flagMs == 4242L && "sub4".equals(o.why) && o.lines.get(0).startsWith("AFE_WATCH not_applying why=sub4 run=3 first=100 ") && o.lines.get(0).contains(" last=300 "));
    }

    static void resent() {
        // lastIdx 100, lastTs 5000: the same index again is re-sent up to 600 s later, a new index run after that
        AfeWatch.State a = new AfeWatch.State(); a.lastIdx = 100; a.lastTs = 5000; a.lastWord = AfeWatch.word(r18(1, 1));
        List<byte[]> fa = new ArrayList<>(); fa.add(r18(100, 5600)); AfeWatch.step(a, fa, L(), 1L, 0L);
        T.ok("index = lastIdx, 600 s later: re-sent, skipped (lastTs stays)", a.lastTs == 5000 && a.lastIdx == 100);
        AfeWatch.State b = new AfeWatch.State(); b.lastIdx = 100; b.lastTs = 5000; b.lastWord = AfeWatch.word(r18(1, 1));
        List<byte[]> fb = new ArrayList<>(); fb.add(r18(100, 5601)); AfeWatch.step(b, fb, L(), 1L, 0L);
        T.ok("index = lastIdx, 601 s later: a new index run, judged from it (lastTs 5601)", b.lastTs == 5601 && b.lastIdx == 100);
        AfeWatch.State c = new AfeWatch.State(); c.lastIdx = 100; c.lastTs = 5000; c.lastWord = AfeWatch.word(r18(1, 1));
        List<byte[]> fc = new ArrayList<>(); fc.add(r18(99, 5100)); AfeWatch.step(c, fc, L(), 1L, 0L);
        T.ok("a lower index within 600 s: re-sent, skipped", c.lastTs == 5000 && c.lastIdx == 100);
        AfeWatch.State z = new AfeWatch.State(); z.lastIdx = 0; z.lastTs = 5000; z.lastWord = AfeWatch.word(r18(1, 1));
        List<byte[]> fz = new ArrayList<>(); fz.add(r18(0, 5001)); AfeWatch.step(z, fz, L(), 1L, 0L);
        T.ok("lastIdx 0 counts as a judged record (index 0 re-sent 1 s later is skipped)", z.lastTs == 5000);
        // the index run after a new run: the record after it is a change candidate again
        AfeWatch.State n = new AfeWatch.State(); n.lastIdx = 100; n.lastTs = 5000; n.lastWord = AfeWatch.word(r18(1, 1));
        List<byte[]> fn = new ArrayList<>(); fn.add(r18(50, 6000)); fn.add(r18(51, 6001, 81, 5, 1, 12, 2, 12));
        AfeWatch.Out on = AfeWatch.step(n, fn, L(), 1L, 0L);
        T.eq("after a new index run, the next record's change is judged (unmatched)", "1/1", on.changes + "/" + on.unmatched);
        // judgeFromTs: a change at exactly the judged time counts, one second before does not
        for (long from : new long[] { 6001, 6002 }) {
            AfeWatch.State j = new AfeWatch.State(); List<byte[]> fj = new ArrayList<>(); fj.add(r18(50, 6000)); fj.add(r18(51, 6001, 81, 5, 1, 12, 2, 12));
            T.eq("judgeFromTs " + from + ": a change at 6001 " + (from == 6001 ? "is judged" : "is not judged"), from == 6001 ? 1 : 0, AfeWatch.step(j, fj, L(), 1L, from).changes);
        }
        AfeWatch.State i = new AfeWatch.State(); i.ignoreBefore = 6002; List<byte[]> fi = new ArrayList<>(); fi.add(r18(50, 6000)); fi.add(r18(51, 6001, 81, 5, 1, 12, 2, 12));
        T.eq("ignoreBefore (Restart strap) wins over an older judgeFromTs", 0, AfeWatch.step(i, fi, L(), 1L, 5000L).changes);
        T.ok("NEW_RUN_S 600", AfeWatch.NEW_RUN_S == 600L && AfeWatch.REARM_S == 60L);
    }

    static void pending() {
        AfeWatch.State st = new AfeWatch.State(); st.pending.add(100L);
        AfeWatch.Out o = AfeWatch.step(st, new ArrayList<byte[]>(), L(101), 1L, 0L);
        T.ok("a late sub 4 for the ONLY pending change (entry 0) drops it", o.lateMatched == 1 && st.pending.isEmpty());
        AfeWatch.State f = new AfeWatch.State(); f.pending.add(100L); f.flagged = true; f.flagTs = 100L;
        AfeWatch.Out of = AfeWatch.step(f, new ArrayList<byte[]>(), L(103), 1L, 0L);
        T.ok("a late sub 4 3 s after pending entry 0 clears a flag (ok_again at that change)", !f.flagged && of.cleared && of.clearedTs == 100L);
        AfeWatch.State g = new AfeWatch.State(); g.pending.add(100L); AfeWatch.step(g, new ArrayList<byte[]>(), L(104), 1L, 0L);
        T.ok("a sub 4 4 s after: no match, kept", g.pending.size() == 1);
        // PENDING_MAX: 16 kept, the first of the run kept, the second dropped
        AfeWatch.State p = new AfeWatch.State(); for (int i = 0; i < 16; i++) p.pending.add(1000L + i);
        p.lastIdx = 50; p.lastTs = 1999; p.lastWord = AfeWatch.word(r18(1, 1)); p.flagged = true; p.flagTs = 1000;
        List<byte[]> fr = new ArrayList<>(); fr.add(r18(51, 2000, 81, 5, 1, 12, 2, 12));
        AfeWatch.Out op = AfeWatch.step(p, fr, L(), 1L, 0L);
        T.ok("PENDING_MAX 16: an unmatched change past it keeps 16, the first (1000) stays, the second (1001) goes, the new one last", p.pending.size() == 16 && p.pending.get(0) == 1000L && p.pending.get(1) == 1002L && p.pending.get(15) == 2000L && op.refresh);
        AfeWatch.State q = new AfeWatch.State(); for (int i = 0; i < 15; i++) q.pending.add(1000L + i); q.lastIdx = 50; q.lastTs = 1999; q.lastWord = AfeWatch.word(r18(1, 1)); q.flagged = true;
        AfeWatch.step(q, fr, L(), 1L, 0L);
        T.ok("15 pending + 1 = 16, nothing dropped", q.pending.size() == 16 && q.pending.get(1) == 1001L);
        T.eq("PENDING_MAX", 16, AfeWatch.PENDING_MAX);
        T.eq("oldestPending: the first, -1 when none", "1000/-1", AfeWatch.oldestPending(p) + "/" + AfeWatch.oldestPending(new AfeWatch.State()));
    }

    /** R20 frame as AfeWatchTest builds it: green current 14.0 mA, offsets 8 / 8 uA, 25 green samples. */
    static byte[] r20used(long idx, long ts) { byte[] f = r20(ts); le(f, 11, idx, 4); f[26] = 25; le(f, 28, 1400, 2); le(f, 38, 800, 2); le(f, 45, 800, 2); f[1292] = 25; f[1714] = 25; return f; }

    static void r20fresh() {
        // one unmatched change (asked step 3) at ts 8850, then 6 frames using 14.0 mA at 8900-8905; judgeFromTs 8800
        List<byte[]> fr = new ArrayList<>();
        for (int i = 0; i < 100; i++) fr.add(r18(700 + i, 8800 + i, 80, i < 50 ? 7 : 3, 1, 12, 2, 12));
        for (int i = 0; i < 6; i++) { fr.add(r18(800 + i, 8900 + i, 80, 3, 1, 12, 2, 12)); fr.add(r20used(800 + i, 8900 + i)); }
        AfeWatch.State st = new AfeWatch.State(); AfeWatch.Out o = AfeWatch.step(st, fr, L(), 1L, 8800L);
        T.eq("R20 frames at or after the judged time (8800) are read: flag why=r20", "true/r20/6", o.startFlag + "/" + o.why + "/" + (o.r20 == null ? -1 : o.r20.n));
        AfeWatch.State s2 = new AfeWatch.State(); AfeWatch.Out o2 = AfeWatch.step(s2, fr, L(), 1L, 8906L);
        T.ok("judged from 8906 (after every frame): no R20 frame read, no flag", !o2.startFlag && (o2.r20 == null || o2.r20.n == 0));
        AfeWatch.State s3 = new AfeWatch.State(); AfeWatch.Out o3 = AfeWatch.step(s3, fr, L(), 1L, 8905L);
        T.ok("judged from 8905: the frame at exactly 8905 is read (1 frame: under the 3-frame minimum, no flag)", !o3.startFlag && o3.r20 != null && o3.r20.n == 1);
    }

    /** Records [t0, t0 + n) in SLEEP. */
    static TreeMap<Long, byte[]> nightMap(long t0, int n) { TreeMap<Long, byte[]> m = new TreeMap<>(); for (int i = 0; i < n; i++) m.put(t0 + i, sleep(t0 + i)); return m; }
    static void wordsAt(TreeMap<Long, byte[]> m, long from, long to) { for (long s = from; s <= to; s++) { byte[] f = m.get(s); if (f != null) words(f); } }
    static int v(TreeMap<Long, byte[]> m, long t, long[] r20, List<long[]> busy, long cap) { return AfeWatch.windowVerdict(m, r20, t, busy, cap); }

    static void verdict() {
        long t0 = 1797650000L, t = t0 + 1200;
        TreeMap<Long, byte[]> m = nightMap(t0, 2000);
        T.eq("no words, full cover, SLEEP: missed (0)", 0, v(m, t, null, null, 0L));
        m = nightMap(t0, 2000); wordsAt(m, t, t + 9);
        T.eq("WORDS_MIN: 10 s of words -> ran (1)", 1, v(m, t, null, null, 0L));
        m = nightMap(t0, 2000); wordsAt(m, t, t + 8);
        T.eq("9 s of words -> missed", 0, v(m, t, null, null, 0L));
        m = nightMap(t0, 2000); wordsAt(m, t - 10, t - 1);
        T.eq("10 s of words at t - 10 .. t - 1 -> ran (the window may start 10 s early)", 1, v(m, t, null, null, 0L));
        m = nightMap(t0, 2000); wordsAt(m, t - 11, t - 2);
        T.eq("10 s of words at t - 11 .. t - 2 (one before the span) -> missed", 0, v(m, t, null, null, 0L));
        m = nightMap(t0, 2000); wordsAt(m, t + 621, t + 630);
        T.eq("10 s of words ending at t + 630 -> ran (up to 600 s late)", 1, v(m, t, null, null, 0L));
        m = nightMap(t0, 2000); wordsAt(m, t + 622, t + 631);
        T.eq("10 s of words ending at t + 631 -> missed", 0, v(m, t, null, null, 0L));
        // a capture at c >= t + 3: 2 s of words before it count as ran
        m = nightMap(t0, 2000); wordsAt(m, t + 2, t + 3);
        T.eq("raw frames from t + 4 with words at t + 2 / t + 3 (2 s before) -> ran", 1, v(m, t, new long[] { t + 4 }, null, 0L));
        m = nightMap(t0, 2000); wordsAt(m, t + 3, t + 3);
        T.eq("raw frames from t + 4 with 1 s of words before -> missed (judged)", 0, v(m, t, new long[] { t + 4 }, null, 0L));
        m = nightMap(t0, 2000);
        T.eq("CAP_LATE_S: raw frames from t + 2 -> not judged (-1)", -1, v(m, t, new long[] { t + 2 }, null, 0L));
        T.eq("CAP_LATE_S: raw frames from t + 3 and no words -> missed", 0, v(m, t, new long[] { t + 3 }, null, 0L));
        T.eq("raw frames at t - 30 -> a capture (not judged)", -1, v(m, t, new long[] { t - 30 }, null, 0L));
        T.eq("raw frames at t - 31 only -> no capture -> missed", 0, v(m, t, new long[] { t - 31 }, null, 0L));
        T.eq("raw frames at t + 50 -> a capture from t + 50 (no words before it) -> missed", 0, v(m, t, new long[] { t + 50 }, null, 0L));
        T.eq("a remembered capture at t + 2 -> not judged; at t + 3 -> missed", "-1/0", v(m, t, null, null, t + 2) + "/" + v(m, t, null, null, t + 3));
        // the app's busy spans: start + 5 is the capture start
        List<long[]> b1 = new ArrayList<>(); b1.add(new long[] { t - 3, t + 100 });
        T.eq("a busy span from t - 3 (capture start t + 2) -> not judged", -1, v(m, t, null, b1, 0L));
        List<long[]> b2 = new ArrayList<>(); b2.add(new long[] { t - 2, t + 100 });
        T.eq("a busy span from t - 2 (capture start t + 3) -> judged, missed", 0, v(m, t, null, b2, 0L));
        List<long[]> b3 = new ArrayList<>(); b3.add(new long[] { t - 200, t - 20 });
        T.eq("a busy span ending at t - 20 (BUSY_BEFORE_S) -> a capture -> not judged", -1, v(m, t, null, b3, 0L));
        List<long[]> b4 = new ArrayList<>(); b4.add(new long[] { t - 200, t - 21 });
        T.eq("a busy span ending at t - 21 -> no capture -> missed", 0, v(m, t, null, b4, 0L));
        List<long[]> b5 = new ArrayList<>(); b5.add(new long[] { t + 30, t + 200 });
        T.eq("a busy span from t + 30 (start t + 35) -> judged, missed", 0, v(m, t, null, b5, 0L));
        List<long[]> b6 = new ArrayList<>(); b6.add(new long[] { t + 31, t + 200 });
        T.eq("a busy span from t + 31 is not near the window -> missed", 0, v(m, t, null, b6, 0L));
        // 50-a-second records (byte 10 bit 7 clear) as a capture start
        m = nightMap(t0, 2000); m.get(t - 10)[10] = 0;
        T.eq("a 50-a-second record at t - 10 -> not judged", -1, v(m, t, null, null, 0L));
        m = nightMap(t0, 2000); m.get(t - 11)[10] = 0;
        T.eq("a 50-a-second record at t - 11 is outside -> missed", 0, v(m, t, null, null, 0L));
        m = nightMap(t0, 2000); m.get(t + 2)[10] = 0;
        T.eq("a 50-a-second record at t + 2 -> not judged", -1, v(m, t, null, null, 0L));
        m = nightMap(t0, 2000); m.get(t + 3)[10] = 0;
        T.eq("a 50-a-second record at t + 3 -> judged, missed", 0, v(m, t, null, null, 0L));
        // cover: 28 of the 31 seconds t .. t + 30 = 90 %
        m = nightMap(t0, 2000); for (int i = 0; i < 3; i++) m.remove(t + 5 + i);
        T.eq("cover 28 / 31 -> judged (90 %)", 0, v(m, t, null, null, 0L));
        m.remove(t + 20);
        T.eq("cover 27 / 31 -> not judged", -1, v(m, t, null, null, 0L));
        m = nightMap(t0, 2000); m.remove(t - 1); m.remove(t + 31); m.remove(t + 40);
        T.eq("records missing outside t .. t + 30 do not lower the cover", 0, v(m, t, null, null, 0L));
        // the state: every record from t - 10 to t + 50 in state 2
        m = nightMap(t0, 2000); m.get(t + 50)[81] = (byte) (3 << 4);
        T.eq("state 3 at t + 50 -> not judged", -1, v(m, t, null, null, 0L));
        m = nightMap(t0, 2000); m.get(t + 51)[81] = (byte) (3 << 4);
        T.eq("state 3 at t + 51 -> judged, missed", 0, v(m, t, null, null, 0L));
        m = nightMap(t0, 2000); m.get(t - 10)[81] = (byte) (1 << 4);
        T.eq("state 1 at t - 10 -> not judged", -1, v(m, t, null, null, 0L));
        m = nightMap(t0, 2000); m.get(t - 11)[81] = (byte) (1 << 4);
        T.eq("state 1 at t - 11 -> judged", 0, v(m, t, null, null, 0L));
        m = nightMap(t0, 2000); m.get(t + 10)[81] = (byte) ((2 << 4) | 0xC0);
        T.eq("state read from byte 81 bits 4-5 only (bits 6-7 set, still state 2)", 0, v(m, t, null, null, 0L));
        T.ok("the window constants", AfeWatch.WORDS_MIN == 10 && AfeWatch.WORDS_BEFORE_CAP == 2 && AfeWatch.CAP_LATE_S == 3 && AfeWatch.WIN_HEALTHY_S == 600 && AfeWatch.WIN_S == 30 && AfeWatch.WIN_EARLY_S == 10 && AfeWatch.WIN_LATE_S == 50 && AfeWatch.WIN_COVER_PCT == 90 && AfeWatch.BUSY_BEFORE_S == 20);
    }

    static List<byte[]> night(long t0, int n) { List<byte[]> fr = new ArrayList<>(); for (int i = 0; i < n; i++) fr.add(sleep(t0 + i)); return fr; }

    static void runs() {
        long t0 = 1797650000L, A = t0 + 1200;
        for (long gap : new long[] { 2700, 2701 }) {
            long B = A + gap; AfeWatch.State st = new AfeWatch.State(); AfeWatch.Win w = new AfeWatch.Win();
            AfeWatch.windowStep(st, w, new long[] { A, B }, night(t0, (int) (B - t0 + 640)), 1000L, new AfeWatch.Out());
            T.ok("cross-night reset: two misses " + gap + " s apart -> " + (gap == 2700 ? "a run of 2, flag" : "a new run (over 2,700 s), no flag"), gap == 2700 ? st.flagged && w.miss == 2 && st.flagTs == A : !st.flagged && w.miss == 1 && w.firstMissT == B);
        }
        T.eq("WIN_GAP_MAX_S", 2700L, AfeWatch.WIN_GAP_MAX_S);
        long[] s = { 100, 1300, 2500 };
        T.ok("nextSlot: the previous miss within 5 s of a slot (105), one slot between -> continues", AfeWatch.nextSlot(s, 105, 2500) && AfeWatch.nextSlot(s, 95, 2500));
        T.ok("nextSlot: 6 s off every slot -> a new run", !AfeWatch.nextSlot(s, 106, 2500) && !AfeWatch.nextSlot(s, 94, 2500));
        T.ok("nextSlot: a slot 5 s after the previous miss is that miss's own slot, not one between", AfeWatch.nextSlot(new long[] { 100, 105, 1300, 2500 }, 100, 1300));
        T.ok("nextSlot: a slot 6 s after the previous miss counts as between (2 between -> no)", !AfeWatch.nextSlot(new long[] { 100, 106, 1300, 2500 }, 100, 2500));
        T.ok("nextSlot: previous miss at or after t -> no; previous miss 0 -> no", !AfeWatch.nextSlot(s, 2500, 2500) && !AfeWatch.nextSlot(s, 0, 2500) && !AfeWatch.nextSlot(new long[0], 100, 200));
        // Restart strap clears the run and the count
        AfeWatch.State st = new AfeWatch.State(); AfeWatch.Win w = new AfeWatch.Win(); long[] sl = { A, A + 1200, A + 2400 };
        AfeWatch.windowStep(st, w, sl, night(t0, 1200 + 640), 1000L, new AfeWatch.Out());
        T.ok("one miss stored (run 1)", w.miss == 1 && w.lastT == A && !st.flagged);
        String re = AfeWatch.rearm(st, (A + 600) * 1000L);
        AfeWatch.windowStep(st, w, sl, night(t0, 2400 + 640), 2000L, new AfeWatch.Out());
        T.ok("Restart strap between the two misses: the run starts again at the next (run 1, no flag); no rearm line without a flag", re == null && !st.flagged && w.miss == 1 && w.firstMissT == A + 1200 && st.ignoreBefore == A + 660);
    }

    static void caps() {
        long t0 = 1797650000L; long[] slots = new long[40]; for (int i = 0; i < 40; i++) slots[i] = t0 + 1200 + 1200L * i;
        List<byte[]> fr = night(t0, 600); for (long t : slots) fr.add(r20(t - 10));
        AfeWatch.Win w = new AfeWatch.Win(); AfeWatch.windowStep(new AfeWatch.State(), w, slots, fr, 1000L, new AfeWatch.Out());
        T.ok("CAPS_MAX: raw frames near 40 waiting windows -> the 32 newest kept", w.caps.size() == 32 && w.caps.firstKey() == slots[8] && w.caps.lastKey() == slots[39] && AfeWatch.CAPS_MAX == 32);
        long t = slots[0]; AfeWatch.Win e = new AfeWatch.Win(); e.caps.put(t, t - 10);
        List<byte[]> f2 = night(t0, 600); f2.add(r20(t - 25)); AfeWatch.windowStep(new AfeWatch.State(), e, new long[] { t }, f2, 1000L, new AfeWatch.Out());
        T.eq("a remembered capture start moves to an earlier raw frame seen in a later pull", (Long) (t - 25), e.caps.get(t));
        List<byte[]> f3 = night(t0, 600); f3.add(r20(t - 5)); AfeWatch.windowStep(new AfeWatch.State(), e, new long[] { t }, f3, 1000L, new AfeWatch.Out());
        T.eq("... and not to a later one", (Long) (t - 25), e.caps.get(t));
        List<byte[]> f4 = night(t0, 600); f4.add(r20(t - 31)); f4.add(r20(t + 51)); AfeWatch.Win g = new AfeWatch.Win();
        AfeWatch.windowStep(new AfeWatch.State(), g, new long[] { t }, f4, 1000L, new AfeWatch.Out());
        T.ok("raw frames at t - 31 / t + 51 are not near the window: nothing remembered", g.caps.isEmpty());
        // remembered across pulls -> the window is skipped for good; the memory dropped once judged
        AfeWatch.Win k = AfeWatch.Win.decode(e.encode()); AfeWatch.State ks = new AfeWatch.State(); AfeWatch.Out ko = new AfeWatch.Out();
        AfeWatch.windowStep(ks, k, new long[] { t }, night(t0, 1200 + 640), 2000L, ko);
        T.ok("the capture remembered in 'win' (decoded in a later pull without the raw frames) skips the window; the memory is dropped", k.miss == 0 && k.lastT == t && k.caps.isEmpty() && ko.lines.get(0).startsWith("AFE_WATCH window_skipped t=" + t));
        AfeWatch.Win j = new AfeWatch.Win(); j.lastT = t; j.caps.put(t, t - 10); j.caps.put(t - 1200, t - 1210);
        AfeWatch.windowStep(new AfeWatch.State(), j, new long[] { t }, night(t0, 10), 1000L, new AfeWatch.Out());
        T.ok("caps of windows already judged (t <= lastT) are dropped", j.caps.isEmpty());
    }

    static void predictor() throws Exception {
        String ma = T.text(SRC + "MainActivity.java"), aw = NoDeleteGuardTest.codeOf(T.text(SRC + "AfeWatch.java"));
        int a = ma.indexOf("    private void winStep147("), b = ma.indexOf("\n    }\n", a);
        String ws = a > 0 && b > a ? ma.substring(a, b) : "";
        T.ok("R4: the window path takes Spo2Catch's own plan (lastPlan146) and passes its slots", ws.contains("Spo2Catch.Plan p = lastPlan146;") && ws.contains("AfeWatch.windowStep(st, w, p.slots, fr, System.currentTimeMillis(), o, busy);"));
        int n = 0, plan = 0; for (int i = ma.indexOf("lastPlan146 = "); i >= 0; i = ma.indexOf("lastPlan146 = ", i + 1)) { n++; String ln = ma.substring(ma.lastIndexOf('\n', i) + 1, ma.indexOf('\n', i)); if (ln.contains("Spo2Catch.Plan p = Spo2Catch.plan(") || ln.trim().startsWith("lastPlan146 = p;")) plan++; }
        T.ok("R4: every assignment of the plan is a Spo2Catch.plan result (" + n + ")", n >= 3 && n == plan);
        T.ok("R4: AfeWatch holds no window rule of its own (no 1173 / 1,200 / 573 / Spo2Catch.plan)", !aw.contains("1173") && !aw.contains("1200") && !aw.contains("573") && !aw.contains("Spo2Catch.plan") && !aw.contains("FIRST_OFFSET"));
    }

    /** A Spo2Catch fixture: 10 records in state 1, the SLEEP entry, then SLEEP records; n = records from the entry on; valid = b82 run {from, length, value} after the entry. */
    static List<byte[]> plan(long t0, int n, int runFrom, int runLen, int value) {
        List<byte[]> fr = new ArrayList<>(); long idx = 5000;
        for (int i = 0; i < 10; i++) { byte[] f = r18(idx++, t0 + i); f[81] = (byte) (1 << 4); fr.add(f); }
        for (int i = 0; i < n; i++) { byte[] f = r18(idx++, t0 + 10 + i); f[81] = (byte) (2 << 4); if (i >= runFrom && i < runFrom + runLen) f[82] = (byte) value; fr.add(f); }
        return fr;
    }

    static void spo2plan() {
        long t0 = 1797700000L, E = t0 + 10;
        Spo2Catch.Plan p = Spo2Catch.plan(plan(t0, 1174, 100, 6, 95), E + 1173);
        T.ok("fixture: a normal (not high-frequency) plan from the entry", p.ok && !p.hf && p.entryTs == E && p.slots[0] == E + 1173 && p.slots[1] == E + 2373);
        T.ok("HORIZON 12 h: with the newest record at entry + 1,173 the 37th slot lies exactly at 'until' (newest + 43,200) and is kept", p.slots.length == 37 && p.slots[36] == p.lastTs + 43200L && Spo2Catch.HORIZON_S == 43200L);
        Spo2Catch.Plan p2 = Spo2Catch.plan(plan(t0, 1173, 100, 6, 95), E + 1172);
        T.ok("one record fewer: that slot is 1 s after 'until' -> 36 slots", p2.ok && p2.slots.length == 36);
        Spo2Catch.Plan p3 = Spo2Catch.plan(plan(t0, 1175, 100, 6, 95), E + 1174);
        T.eq("one record more: 37", 37, p3.slots.length);
        // the valid SpO2 run: 6 contiguous seconds in 70-100 turns the high-frequency mode off for the session
        T.ok("a run of 6 at 95 -> normal; 5 -> high-frequency", !Spo2Catch.plan(plan(t0, 1174, 100, 6, 95), E + 1173).hf && Spo2Catch.plan(plan(t0, 1174, 100, 5, 95), E + 1173).hf);
        T.ok("value 70 and 100 are valid; 69 and 101 are flag words", !Spo2Catch.plan(plan(t0, 1174, 100, 6, 70), E + 1173).hf && !Spo2Catch.plan(plan(t0, 1174, 100, 6, 100), E + 1173).hf
                && Spo2Catch.plan(plan(t0, 1174, 100, 6, 69), E + 1173).hf && Spo2Catch.plan(plan(t0, 1174, 100, 6, 101), E + 1173).hf);
        Spo2Catch.Plan pv = Spo2Catch.plan(plan(t0, 1174, 100, 6, 95), E + 1173);
        T.eq("firstValidTs = the 6th second of the run", E + 105, pv.firstValidTs);
        List<byte[]> brk = plan(t0, 1174, 100, 6, 95); brk.remove(10 + 103);      // a record missing inside the run: two runs of 3 and 2
        T.ok("a gap inside the run restarts it (3 + 2 seconds -> not valid)", Spo2Catch.plan(brk, E + 1173).hf);
        T.ok("VALID_RUN 6, SPO2 70-100", Spo2Catch.VALID_RUN == 6 && Spo2Catch.SPO2_LO == 70 && Spo2Catch.SPO2_HI == 100);
        // staleness: newest record exactly 3,600 s old is fresh, 3,601 stale
        T.ok("STALE_S: newest 3,600 s old -> ok; 3,601 -> not", Spo2Catch.plan(plan(t0, 1174, 100, 6, 95), E + 1173 + 3600).ok && !Spo2Catch.plan(plan(t0, 1174, 100, 6, 95), E + 1173 + 3601).ok);
        T.ok("nextT: the first slot after now", pv.nextT == E + 1173 + 1200 && pv.k == 1);
    }

    static List<byte[]> seq(long idx0, long ts0, int n) { List<byte[]> fr = new ArrayList<>(); for (int i = 0; i < n; i++) fr.add(r18(idx0 + i, ts0 + i)); return fr; }
    static int[] cur(List<byte[]> fr, long now) { int[] runs = new int[1]; List<byte[]> r = Spo2Catch.currentRun(fr, now, runs); return new int[] { runs[0], r.size(), r.isEmpty() ? -1 : (int) (Spo2Catch.u32(r.get(r.size() - 1), 15) - 1797000000L) }; }

    static void spo2runs() {
        long T0 = 1797000000L;
        // run 1: index 1000-1100 at T0 .. T0 + 100; run 2 (after a reboot): index 10-60 at T0 + 5000 .. T0 + 5050
        List<byte[]> fr = seq(1000, T0, 101); fr.addAll(seq(10, T0 + 5000, 51));
        T.eq("two index runs; the newest by strap time kept", "2 51 5050", str(cur(fr, T0 + 5100)));
        T.eq("the newer run's newest record exactly now + 120 -> still kept", "2 51 5050", str(cur(fr, T0 + 4930)));
        T.eq("now + 121 -> that run is in the future, the other kept", "2 101 100", str(cur(fr, T0 + 4929)));
        T.eq("every run in the future -> the last one in index order (fallback)", "2 101 100", str(cur(fr, T0 - 1000)));
        // a tie of newest times: the first run in index order wins (strictly later needed to replace it)
        List<byte[]> tie = seq(10, T0 + 1000, 11); tie.addAll(seq(100, T0 + 210, 801));
        T.eq("two runs with the same newest time: the first kept", "2 11 1010", str(cur(tie, T0 + 2000)));
        // RESTART_JUMP_S 600: a backward jump of exactly 600 s stays one run, 601 splits
        List<byte[]> j600 = seq(10, T0 + 1000, 11); j600.addAll(seq(21, T0 + 410, 5));
        List<byte[]> j601 = seq(10, T0 + 1000, 11); j601.addAll(seq(21, T0 + 409, 5));
        T.eq("a jump back of 600 s: one run", 1, cur(j600, T0 + 2000)[0]);
        T.eq("a jump back of 601 s: two runs", 2, cur(j601, T0 + 2000)[0]);
        // an index held twice: the later time replaces only when it is more than 600 s later
        List<byte[]> d0 = seq(1, T0, 50); d0.add(r18(50, T0 + 49 + 600));
        List<byte[]> d1 = seq(1, T0, 50); d1.add(r18(50, T0 + 49 + 601));
        T.eq("the same index 600 s later: the first copy kept", 49, cur(d0, T0 + 5000)[2]);
        T.eq("the same index 601 s later: the later one (a reboot's new run)", 650, cur(d1, T0 + 5000)[2]);
        T.ok("plan() says idx_restart for two runs", Spo2Catch.plan(fr, T0 + 5100).idxRestart && Spo2Catch.line(Spo2Catch.plan(fr, T0 + 5100)).contains(" idx_restart=1") && !Spo2Catch.plan(seq(1, T0, 20), T0 + 30).idxRestart);
    }
    static String str(int[] v) { return v[0] + " " + v[1] + " " + v[2]; }

    static byte[] r20f(int len, int type, int layout, long idx, long ts) { byte[] f = new byte[len]; f[0] = (byte) 0xAA; f[8] = (byte) type; f[9] = (byte) layout; le(f, 11, idx, 4); le(f, 15, ts, 4); return f; }

    static void spo2misc() {
        long s = 1797300000L; List<byte[]> fr = new ArrayList<>();
        fr.add(r20f(2140, 47, 20, 1, s)); fr.add(r20f(2140, 47, 20, 2, s + 70)); fr.add(r20f(2140, 47, 20, 3, s - 1)); fr.add(r20f(2140, 47, 20, 4, s + 71));
        fr.add(r20f(2139, 47, 20, 5, s + 5)); fr.add(r20f(2141, 47, 20, 6, s + 5)); fr.add(r20f(2140, 48, 20, 7, s + 5)); fr.add(r20f(2140, 47, 21, 8, s + 5)); fr.add(r20f(2140, 47, 20, 1, s + 3)); fr.add(null);
        T.eq("a4Count: R20 frames (2,140 B, type 47, layout 20) with ts in [send, send + 70], each index once (the others: 2,139 / 2,141 B, type 48, layout 21, outside, a repeat)", 2, Spo2Catch.a4Count(fr, s));
        List<byte[]> f40 = new ArrayList<>(); for (int i = 0; i < 40; i++) f40.add(r20f(2140, 47, 20, 100 + i, s + i));
        T.ok("a4Pass: 40 frames pass, 39 do not", Spo2Catch.a4Pass(f40, s) && !Spo2Catch.a4Pass(f40.subList(0, 39), s));
        // nearWindow edges
        Spo2Catch.Plan p = Spo2Catch.plan(plan(1797700000L, 1174, 100, 6, 95), 1797700010L + 1173);
        long t = p.slots[1];
        T.ok("nearWindow: from margin before the slot to margin after its 30-s end", Spo2Catch.nearWindow(p, t - 60, 60) && !Spo2Catch.nearWindow(p, t - 61, 60) && Spo2Catch.nearWindow(p, t + 30 + 60, 60) && !Spo2Catch.nearWindow(p, t + 91, 60));
        T.ok("nearWindow: a plan that is not ok -> false", !Spo2Catch.nearWindow(new Spo2Catch.Plan(), t, 60) && !Spo2Catch.nearWindow(null, t, 60));
        // the event-120 period loop: a report exactly one period after the last is the next one only when strictly after now
        double last = 1797600000.0, now = last + Spo2Catch.EV120_PERIOD_S;
        T.ok("next120: now = last + 7,200.06 exactly -> the report after that (strictly after now)", Spo2Catch.next120(last, now) > now && Math.abs(Spo2Catch.next120(last, now) - (last + 2 * Spo2Catch.EV120_PERIOD_S)) < 1e-6);
        T.ok("next120: now just before one period -> last + 7,200.06; no last -> -1", Math.abs(Spo2Catch.next120(last, now - 1.0) - now) < 1e-6 && Spo2Catch.next120(0, now) == -1);
        T.ok("next120: 10 periods later -> the 11th", Math.abs(Spo2Catch.next120(last, last + 10 * Spo2Catch.EV120_PERIOD_S + 5) - (last + 11 * Spo2Catch.EV120_PERIOD_S)) < 1e-6);
        T.ok("indexAfter: the first slot strictly after t", Spo2Catch.indexAfter(p, p.slots[2]) == 3 && Spo2Catch.indexAfter(p, p.slots[2] - 1) == 2 && Spo2Catch.nextAfter(p, p.slots[p.slots.length - 1]) == -1L);
        T.ok("backTo25Hz: a record at or after afterS with byte 10 bit 7", backTo(true, 0) && backTo(true, 1) == false && !backTo(false, 0));
    }
    static boolean backTo(boolean bit7, int late) { byte[] f = r18(1, 1797300010L); f[10] = (byte) (bit7 ? 0x80 : 0); List<byte[]> l = new ArrayList<>(); l.add(f); return Spo2Catch.backTo25Hz(l, 1797300010L + late); }
    /** The wrist path, sessions, busy spans, Restart strap, the N6 / RISK-6 helpers and a few window-path edges (from the audit tool's surviving mutants at e3a987e). */
    static void extra() {
        // rearm
        AfeWatch.State r = new AfeWatch.State(); r.flagged = true; r.flagTs = 1797000000L; r.pending.add(5L);
        String ln = AfeWatch.rearm(r, 1797000100999L);
        T.ok("rearm: the line names the restart second (ms / 1000), the flag dropped, judged from restart + 60 s", ln != null && ln.startsWith("AFE_WATCH rearmed after Restart strap at " + AfeWatch.clock(1797000100L) + " (the flag since " + AfeWatch.clock(1797000000L) + " is dropped") && r.ignoreBefore == 1797000160L && r.pending.isEmpty());
        r.pending.add(9L);
        T.ok("rearm: the same restart again changes nothing (pending kept)", AfeWatch.rearm(r, 1797000100999L) == null && r.pending.size() == 1);
        T.ok("rearm: a newer restart by 1 ms is applied", AfeWatch.rearm(r, 1797000101000L) == null && r.pending.isEmpty() && r.restartSeenMs == 1797000101000L);
        AfeWatch.State r1 = new AfeWatch.State(); AfeWatch.rearm(r1, 1L);
        T.ok("rearm: restart at phone ms 1 (above 0) is applied; 0 is not", r1.restartSeenMs == 1L && r1.ignoreBefore == 60L && AfeWatch.rearm(new AfeWatch.State(), 0L) == null);
        AfeWatch.State r2 = new AfeWatch.State(); r2.ignoreBefore = 5000L; AfeWatch.rearm(r2, 1000L * 1000L);
        T.eq("rearm: ignoreBefore never moves back", 5000L, r2.ignoreBefore);
        // sessions
        List<long[]> ev = new ArrayList<>(); ev.add(new long[] { 0, 113 }); ev.add(new long[] { 10, 114 });
        T.eq("sessions: 113 at second 0 -> 114: [-5, 15]", "[-5, 15]", sp(AfeWatch.sessions(ev, 99)));
        List<long[]> e2 = new ArrayList<>(); e2.add(new long[] { 0, 115 }); e2.add(new long[] { 3, 115 }); e2.add(new long[] { 10, 116 });
        T.eq("sessions: a second 115 while one is open is ignored", "[-5, 15]", sp(AfeWatch.sessions(e2, 99)));
        List<long[]> e3 = new ArrayList<>(); e3.add(new long[] { 0, 113 }); e3.add(new long[] { 50, 116 }); e3.add(new long[] { 60, 114 }); e3.add(new long[] { 70, 114 });
        T.eq("sessions: a 116 with no 115 and a second 114 are ignored", "[-5, 65]", sp(AfeWatch.sessions(e3, 99)));
        List<long[]> e4 = new ArrayList<>(); e4.add(new long[] { 0, 113 }); e4.add(new long[] { 20, 115 });
        T.eq("sessions: open ones (113 at 0, 115 at 20) run to openTo", "[-5, 99] [15, 99]", sp(AfeWatch.sessions(e4, 99)));
        List<long[]> e5 = new ArrayList<>(); e5.add(new long[] { 20, 114 }); e5.add(new long[] { 10, 113 });
        T.eq("sessions: events in any order (sorted by time)", "[5, 25]", sp(AfeWatch.sessions(e5, 99)));
        T.ok("sessions: null -> none", AfeWatch.sessions(null, 5).isEmpty());
        // busy
        List<long[]> b = new ArrayList<>(); b.add(new long[] { 10, 20 });
        T.ok("busy: a span touching either end counts (20..30, 0..10); one second apart does not", AfeWatch.busy(b, 20, 30) && AfeWatch.busy(b, 0, 10) && !AfeWatch.busy(b, 21, 30) && !AfeWatch.busy(b, 0, 9));
        // the wrist path
        long t = 1797700000L; List<long[]> none = new ArrayList<>();
        AfeWatch.State w0 = new AfeWatch.State(); AfeWatch.Win wn = new AfeWatch.Win(); AfeWatch.wristStep(w0, wn, null, L(), none, t, 1L, 0L, new AfeWatch.Out());
        T.ok("wristStep: no wrist events (null) -> nothing", !w0.flagged && wn.lastWrist == 0);
        T.ok("wristStep: the event exactly at lastWrist is not judged again", !wrist(t, t, L(), none, 0L, t + 100, t));
        T.ok("wristStep: an unhealthy event at exactly the judged time flags; one second before does not", wrist(t, 0L, L(), none, t, t + 100, t) && !wrist(t, 0L, L(), none, t + 1, t + 100, t));
        T.ok("wristStep: sub 4 5 s after -> healthy; 6 s after -> unhealthy; 5 s before -> healthy", !wrist(t, 0L, L(t + 5), none, 0L, t + 100, t) && wrist(t, 0L, L(t + 6), none, 0L, t + 100, t) && !wrist(t, 0L, L(t - 5), none, 0L, t + 100, t));
        List<long[]> ses = new ArrayList<>(); ses.add(new long[] { t - 100, t - 5 });
        T.ok("wristStep: a session ending 5 s before the event -> not judged; 6 s before -> judged", !wrist(t, 0L, L(), ses, 0L, t + 100, t) && wrist(t, 0L, L(), one(t - 100, t - 6), 0L, t + 100, t));
        T.ok("wristStep: a session starting 5 s after -> not judged", !wrist(t, 0L, L(), one(t + 5, t + 50), 0L, t + 100, t));
        T.ok("wristStep: newest record exactly 10 s after -> judged; 9 s -> waits", wrist(t, 0L, L(), none, 0L, t + 10, t) && !wrist(t, 0L, L(), none, 0L, t + 9, t));
        // RISK-6 / N6 helpers
        // FINAL BUG-1 (REVIEW-CODE-2) renewed on purpose (diff read): SHORT_FLAG_S 2,700 s, at most (was "2,399 s -> true": shortFlag(100, 2499) && !shortFlag(100, 2500))
        T.ok("shortFlag: no clear time (0) -> false; 2,700 s -> true, 2,701 s -> false", !AfeWatch.shortFlag(100L, 0L) && AfeWatch.shortFlag(100L, 2800L) && !AfeWatch.shortFlag(100L, 2801L));
        java.util.Map<Long, java.util.Map<String, String>> notes = new java.util.HashMap<>();
        notes.put(5L, note("AFE_NOT_APPLYING source=afe_watch since=1")); notes.put(100L, note("AFE_NOT_APPLYING source=afe_watch since=1")); notes.put(101L, note("AFE_NOT_APPLYING source=afe_watch since=1")); notes.put(50L, note("OK"));
        T.eq("toUntag: onset 1 (above 0), readings up to and including untilSec 100", "[5, 100]", AfeWatch.toUntag(notes, 1L, 100L).toString());
        T.eq("toTag: from the onset to now inclusive, the untagged ones", "[50]", AfeWatch.toTag(notes, 1L, 100L).toString());
        AfeWatch.State nf = new AfeWatch.State(); nf.flagged = true; nf.flagTs = 1000L; nf.flagMs = 0L;
        T.ok("readingNote: null state -> null; restart at phone ms 1 after a flag raised at 0 -> null", AfeWatch.readingNote(null, 0L, 5L) == null && AfeWatch.readingNote(nf, 1L, 1500L) == null);
        nf.flagMs = 5000L;
        T.ok("readingNote: a restart at exactly the flag's phone time -> still noted; 1 ms later -> null", AfeWatch.readingNote(nf, 5000L, 1500L) != null && AfeWatch.readingNote(nf, 5001L, 1500L) == null);
        nf.flagTs = 0L; T.ok("readingNote: no onset (0) -> null", AfeWatch.readingNote(nf, 0L, 1500L) == null);
        // the window path: the overloads, words at the capture second, other frames, the judging edges, a window at the onset
        long t0 = 1797650000L, A = t0 + 1200;
        TreeMap<Long, byte[]> m = nightMap(t0, 2000);
        T.ok("windowVerdict overloads (no busy spans, no remembered capture) = the full form", AfeWatch.windowVerdict(m, null, A) == 0 && AfeWatch.windowVerdict(m, null, A, null) == 0);
        wordsAt(m, A + 3, A + 4);
        T.eq("a capture at t + 4 with words at t + 3 / t + 4: only the one before it counts -> missed", 0, v(m, A, new long[] { A + 4 }, null, 0L));
        List<byte[]> fr = night(t0, 1200 + 640); byte[] l21 = r20(A - 10); l21[9] = 21; fr.add(l21); byte[] t48 = r20(A - 10); t48[8] = 48; fr.add(t48); byte[] s2139 = java.util.Arrays.copyOf(r20(A - 10), 2139); fr.add(s2139);
        AfeWatch.State so = new AfeWatch.State(); AfeWatch.Win wo = new AfeWatch.Win(); AfeWatch.windowStep(so, wo, new long[] { A }, fr, 1000L, new AfeWatch.Out());
        T.ok("windowStep: 2,140-byte frames of layout 21 / type 48 and a 2,139-byte frame are not raw captures (the window is judged: missed)", wo.miss == 1 && wo.caps.isEmpty());
        AfeWatch.State sj = new AfeWatch.State(); AfeWatch.Win wj = new AfeWatch.Win(); AfeWatch.windowStep(sj, wj, new long[] { A }, night(t0, 1200 + 631), 1000L, new AfeWatch.Out());
        AfeWatch.State sk = new AfeWatch.State(); AfeWatch.Win wk = new AfeWatch.Win(); AfeWatch.windowStep(sk, wk, new long[] { A }, night(t0, 1200 + 630), 1000L, new AfeWatch.Out());
        T.ok("windowStep: records reaching exactly t + 630 -> judged; t + 629 -> waits", wj.lastT == A && wj.miss == 1 && wk.lastT == 0L && wk.miss == 0);
        AfeWatch.State si = new AfeWatch.State(); si.ignoreBefore = A; AfeWatch.Win wi = new AfeWatch.Win(); AfeWatch.windowStep(si, wi, new long[] { A }, night(t0, 1200 + 640), 1000L, new AfeWatch.Out());
        T.ok("windowStep: a slot at exactly ignoreBefore is judged", wi.miss == 1);
        List<byte[]> ran = night(t0, 1200 + 640); for (byte[] f : ran) { long ts = AfeWatch.u32(f, 15); if (ts >= A && ts <= A + 20) words(f); }
        AfeWatch.State sf = new AfeWatch.State(); sf.flagged = true; sf.flagTs = A; AfeWatch.Out of = new AfeWatch.Out();
        AfeWatch.windowStep(sf, new AfeWatch.Win(), new long[] { A }, ran, 1000L, of);
        T.ok("a window that ran exactly at the flag's onset does not clear it", sf.flagged && !of.cleared);
        AfeWatch.State sg = new AfeWatch.State(); sg.flagged = true; sg.flagTs = A - 1; AfeWatch.Out og = new AfeWatch.Out();
        AfeWatch.windowStep(sg, new AfeWatch.Win(), new long[] { A }, ran, 1000L, og);
        T.ok("... one second after the onset it does (ok_again at the window)", !sg.flagged && og.cleared && og.clearedTs == A);
        // step(): only R18 records are records (an R20 frame with a new index is not)
        AfeWatch.State sr = new AfeWatch.State(); List<byte[]> f2 = new ArrayList<>(); f2.add(r18(1, 100)); f2.add(r18(2, 101)); byte[] x = r20(102); le(x, 11, 3, 4); f2.add(x);
        AfeWatch.step(sr, f2, L(), 1L, 0L);
        T.ok("step(): an R20 frame (index 3) is not taken as a record (lastIdx 2, lastTs 101)", sr.lastIdx == 2 && sr.lastTs == 101);
        AfeWatch.State sd = new AfeWatch.State(); List<byte[]> f3 = new ArrayList<>(); f3.add(r18(1, 100)); f3.add(r18(1, 100, 81, 5, 1, 12, 2, 12)); f3.add(r18(2, 101));
        T.eq("step(): a repeated index keeps its first copy (no change from the second copy)", 0, AfeWatch.step(sd, f3, L(), 1L, 0L).changes);
    }
    static String sp(List<long[]> l) { StringBuilder b = new StringBuilder(); for (long[] x : l) b.append(b.length() > 0 ? " " : "").append(java.util.Arrays.toString(x)); return b.toString(); }
    static List<long[]> one(long a, long b) { List<long[]> l = new ArrayList<>(); l.add(new long[] { a, b }); return l; }
    static java.util.Map<String, String> note(String v) { java.util.Map<String, String> m = new java.util.HashMap<>(); m.put("afe_health", v); return m; }
    /** One wrist event at ts with the given sub-4 seconds and sessions: does it raise the flag? */
    static boolean wrist(long ts, long lastWrist, List<Long> s4, List<long[]> ses, long judgeFrom, long newest, long unused) {
        AfeWatch.State st = new AfeWatch.State(); AfeWatch.Win w = new AfeWatch.Win(); w.lastWrist = lastWrist;
        AfeWatch.wristStep(st, w, L(ts), s4, ses, newest, 1L, judgeFrom, new AfeWatch.Out());
        return st.flagged;
    }
}
