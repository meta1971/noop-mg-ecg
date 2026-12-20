package com.noop.mgecg;

// FILE VERSION 0.146.1 (19 Dec 2026): (AFEWATCH) NEW. AfeWatch on synthetic R18 / R20 frames: the setting word (rail flags out), event 123 sub 4, the 3-s match, the run of 3 unmatched changes,
// the state across pulls, index gaps, the clear after a matched change, the raw-optical (R20) path (only with a pending change, never with green-off frames), the 19 Dec pattern (37 matched,
// then 06:01:26 / 06:05:27 / 07:32:24 unmatched: flag at the third, first = 06:01:26), and the review cases: B1 flag and clear in one pull, B2 re-sent records judged once, B3 Restart strap
// re-arms, R1 a healthy strap asking a step outside 5-11, R2 a late event clears a pending change, the 10-s hold, N3 'since' of the R20 flag, N5 records before judgeFromTs, an index reset.
// Synthetic data only.
// FILE VERSION 0.147.0 (19 Dec 2026): (N6) new n6(): readingNote (flagged from the onset, no Restart strap after the flag), Baseline reads it as a sensor-chip fault, toTag (onset to now, not already tagged), the chipLine words, the hooks. (R4) new r4(): the missed-window path on synthetic SLEEP records (a ran window, two missed in a row flag why=windows, a ran window clears, state change / raw capture / under 90 % cover / incomplete windows not judged, Restart re-arms, Win encode / decode, the MainActivity hook). (AFEWIN, FIX-A) renewed on purpose: R4 windows are judged once the records reach t + 630 (was t + 50), so the synthetic nights run 600 s longer; the sleep records carry byte 10 bit 7 (25 a second); the guard names windowStep(..., o, busy). (SMOKE-1 F1) renewed on purpose: a ran window carries its window words (bytes 78-80); the capture cases put the raw frames at t - 10 (a capture from t + 3 on no longer excuses a window with no words).

import java.util.ArrayList;
import java.util.List;

public final class AfeWatchTest {
    private AfeWatchTest() {}

    static void put32(byte[] f, int o, long v) { f[o] = (byte) v; f[o + 1] = (byte) (v >>> 8); f[o + 2] = (byte) (v >>> 16); f[o + 3] = (byte) (v >>> 24); }
    static void put16(byte[] f, int o, int v) { f[o] = (byte) v; f[o + 1] = (byte) (v >>> 8); }

    /** R18 record: index, strap second, b75, b76, b78. */
    static byte[] r18(long idx, long ts, int b75, int b76, int b78) {
        byte[] f = new byte[124]; f[0] = (byte) 0xAA; f[1] = 1; f[8] = 47; f[9] = 18;
        put32(f, 11, idx); put32(f, 15, ts); f[75] = (byte) b75; f[76] = (byte) b76; f[77] = 1; f[78] = (byte) b78; f[79] = 2; f[80] = 12;
        return f;
    }

    /** R20 frame: index, second, green current (0.01 mA), offsets A / B (0.01 uA), green samples. */
    static byte[] r20(long idx, long ts, int green, int oa, int ob, int greenSamples) {
        byte[] f = new byte[2140]; f[0] = (byte) 0xAA; f[1] = 1; f[8] = 47; f[9] = 20;
        put32(f, 11, idx); put32(f, 15, ts); f[26] = (byte) greenSamples; put16(f, 28, green); put16(f, 38, oa); put16(f, 45, ob); f[1292] = 25; f[1714] = 25;
        return f;
    }

    static List<Long> L(long... v) { List<Long> o = new ArrayList<Long>(); for (long x : v) o.add(x); return o; }

    /** n records from idx0 / ts0, b76 step switching at the offsets stepAt (stepAt[0] = 0). */
    static List<byte[]> run(long idx0, long ts0, int n, int b75, int[] stepAt, int[] steps) {
        List<byte[]> fr = new ArrayList<byte[]>(); int step = steps[0], k = 1;
        for (int i = 0; i < n; i++) { if (k < stepAt.length && i == stepAt[k]) { step = steps[k]; k++; } fr.add(r18(idx0 + i, ts0 + i, b75, step, 12)); }
        return fr;
    }

    static AfeWatch.Out step(AfeWatch.State st, List<byte[]> fr, List<Long> s4) { return AfeWatch.step(st, fr, s4, 1000L, 0L); }

    public static void main(String[] a) throws Exception {
        T.suite("AfeWatchTest");
        // word / sub 4 / match
        T.ok("word: byte 76 bits 4-7 (rail flags) left out", AfeWatch.word(r18(1, 1, 80, 7, 12)) == AfeWatch.word(r18(1, 1, 80, 23, 12)));
        T.ok("word: byte 76 low nibble, byte 75 and byte 78 count", AfeWatch.word(r18(1, 1, 80, 7, 12)) != AfeWatch.word(r18(1, 1, 80, 3, 12)) && AfeWatch.word(r18(1, 1, 80, 7, 12)) != AfeWatch.word(r18(1, 1, 176, 7, 12)) && AfeWatch.word(r18(1, 1, 80, 7, 12)) != AfeWatch.word(r18(1, 1, 80, 7, 11)));
        T.ok("isSub4: inner 01 04 00 .. yes, sub 1 no, short / null no", AfeWatch.isSub4(new byte[] { 1, 4, 0, 0, 0 }) && !AfeWatch.isSub4(new byte[] { 1, 1, 0, 0, 0 }) && !AfeWatch.isSub4(new byte[] { 1, 4 }) && !AfeWatch.isSub4(null));
        long[] s4 = { 100L, 200L };
        T.ok("matched: within 3 s either side, not 4", AfeWatch.matched(s4, 103L) && AfeWatch.matched(s4, 97L) && AfeWatch.matched(s4, 200L) && !AfeWatch.matched(s4, 104L) && !AfeWatch.matched(s4, 96L) && !AfeWatch.matched(new long[0], 5L));
        T.eq("constants", "3/3/10/AFE_WATCH", AfeWatch.MATCH_S + "/" + AfeWatch.RUN_FLAG + "/" + AfeWatch.HOLD_S + "/" + AfeWatch.TOKEN);

        // healthy
        AfeWatch.State st = new AfeWatch.State();
        AfeWatch.Out o = step(st, run(1000, 50000, 600, 80, new int[] { 0, 100, 200, 300, 400, 500 }, new int[] { 5, 6, 7, 6, 5, 7 }), L(50100, 50199, 50301, 50400, 50502));
        T.eq("healthy: 5 changes, 5 matched, no line, no flag", "5/5/0/false/0", o.changes + "/" + o.matched + "/" + o.lines.size() + "/" + st.flagged + "/" + st.pending.size());
        // rail flags
        st = new AfeWatch.State();
        List<byte[]> fr = new ArrayList<byte[]>(); for (int i = 0; i < 50; i++) fr.add(r18(10 + i, 900 + i, 80, i % 2 == 0 ? 7 : 23, 12));
        T.eq("rail flags 7 <-> 23 are not changes", 0, step(st, fr, L()).changes);

        // fault over two pulls
        st = new AfeWatch.State();
        o = step(st, run(2000, 60000, 300, 80, new int[] { 0, 100, 200 }, new int[] { 7, 3, 5 }), L());
        T.eq("two unmatched: pending 2, no flag, an 'unmatched' line", "2/false/1", st.pending.size() + "/" + st.flagged + "/" + o.lines.size());
        T.ok("unmatched line", o.lines.get(0).startsWith("AFE_WATCH unmatched changes=2 matched=0 pending=2"));
        String enc = st.encode();
        AfeWatch.State st2 = AfeWatch.State.decode(enc);
        T.eq("state survives encode / decode (pending kept)", enc, st2.encode());
        T.eq("oldestPending", 60100L, AfeWatch.oldestPending(st2));
        o = step(st2, run(2300, 60300, 60, 80, new int[] { 0 }, new int[] { 9 }), L());
        T.eq("third unmatched (first record of the next pull): pending 3, no flag yet (D2: this pull's change counts from the next pull)", "3/false", st2.pending.size() + "/" + st2.flagged);
        o = step(st2, run(2360, 60360, 200, 80, new int[] { 0, 50 }, new int[] { 9, 4 }), L());
        T.eq("next pull (still no event for them): flag why=sub4 since 60100", "true/true/sub4/60100", o.startFlag + "/" + st2.flagged + "/" + o.why + "/" + o.sinceTs);
        T.ok("not_applying line", o.lines.size() == 1 && o.lines.get(0).startsWith("AFE_WATCH not_applying why=sub4 run=3 first=60100") && o.lines.get(0).contains("last=60300") && o.lines.get(0).contains("Restart strap"));
        o = step(st2, run(2560, 60560, 30, 80, new int[] { 0, 10 }, new int[] { 4, 8 }), L());
        T.eq("flagged: a further unmatched change, no line, refresh", "1/0/true", o.unmatched + "/" + o.lines.size() + "/" + o.refresh);
        o = step(st2, run(2590, 60590, 100, 80, new int[] { 0, 10 }, new int[] { 8, 6 }), L(60601));
        T.eq("matched change after the flag: cleared, ok_again, pending empty", "true/false/1/0", o.cleared + "/" + st2.flagged + "/" + o.lines.size() + "/" + st2.pending.size());
        T.ok("ok_again line", o.lines.get(0).startsWith("AFE_WATCH ok_again ts=60600"));

        // hold: a third unmatched change in the last 10 s of a pull waits for the next pull
        st = new AfeWatch.State();
        o = step(st, run(3000, 70000, 300, 80, new int[] { 0, 100, 200, 295 }, new int[] { 7, 3, 5, 6 }), L());
        T.eq("hold: 3 pending but the third is 4 s before the newest record: no flag yet", "3/false", st.pending.size() + "/" + st.flagged);
        o = step(st, run(3300, 70300, 30, 80, new int[] { 0 }, new int[] { 6 }), L());
        T.eq("hold: next pull, no event for it: flag", true, o.startFlag);
        // R2: the event of a pending change arrives with the next pull
        st = new AfeWatch.State();
        step(st, run(4000, 80000, 300, 80, new int[] { 0, 100, 200 }, new int[] { 7, 3, 5 }), L());
        o = step(st, run(4300, 80300, 60, 80, new int[] { 0 }, new int[] { 9 }), L(80201));
        T.eq("R2: a late sub 4 for the second pending change drops both, the third alone: no flag", "2/1/false", o.lateMatched + "/" + st.pending.size() + "/" + st.flagged);
        // B1: U, U, U then M in one pull
        st = new AfeWatch.State();
        List<byte[]> uuum = run(5000, 90000, 500, 80, new int[] { 0, 100, 200, 300, 400 }, new int[] { 7, 3, 5, 6, 7 });
        o = step(st, uuum, L(90400));
        T.eq("B1: four changes, the last matched: no flag left (the flag is decided after the pull)", "4/1/false", o.changes + "/" + o.matched + "/" + st.flagged);
        // B2: re-sent records are not judged again
        st = new AfeWatch.State();
        List<byte[]> p1 = run(6000, 100000, 300, 80, new int[] { 0, 100, 200 }, new int[] { 7, 3, 5 });
        step(st, p1, L());
        List<byte[]> p2 = new ArrayList<byte[]>(p1.subList(150, 300)); p2.addAll(run(6300, 100300, 50, 80, new int[] { 0 }, new int[] { 5 }));
        o = step(st, p2, L());
        T.eq("B2: a pull that re-sends 150 judged records: 0 changes, pending stays 2, no flag", "0/2/false", o.changes + "/" + st.pending.size() + "/" + st.flagged);
        // B3: Restart strap re-arms a flag; a fault after it flags again
        st = new AfeWatch.State();
        step(st, run(7000, 110000, 400, 80, new int[] { 0, 100, 200, 300 }, new int[] { 7, 3, 5, 6 }), L());
        T.eq("B3: three unmatched in one pull: not yet (D2)", false, st.flagged);
        step(st, run(7400, 110400, 50, 80, new int[] { 0 }, new int[] { 6 }), L());
        T.eq("B3: flagged at the next pull, before the restart", true, st.flagged);
        String re = AfeWatch.rearm(st, 110500L * 1000L);
        T.ok("B3: rearm drops the flag and pending, judges from restart + 60", re != null && re.startsWith("AFE_WATCH rearmed") && !st.flagged && st.pending.isEmpty() && st.ignoreBefore == 110560L);
        T.ok("B3: the same restart is applied once", AfeWatch.rearm(st, 110500L * 1000L) == null && st.ignoreBefore == 110560L);
        o = step(st, run(7450, 110450, 600, 80, new int[] { 0, 80, 250, 350, 450 }, new int[] { 6, 7, 3, 5, 6 }), L());
        T.eq("B3: the change 30 s after the restart not judged; three later unmatched pending", "3/3/false", o.unmatched + "/" + st.pending.size() + "/" + st.flagged);
        o = step(st, run(8050, 111050, 30, 80, new int[] { 0 }, new int[] { 6 }), L());
        T.eq("B3: next pull: flag again after the restart", true, o.startFlag);
        T.eq("rearm with no restart / no flag: no line", null, AfeWatch.rearm(new AfeWatch.State(), 0L));

        // R20 path
        st = new AfeWatch.State();
        fr = new ArrayList<byte[]>();
        for (int i = 0; i < 6; i++) { fr.add(r18(800 + i, 9000 + i, 80, 3, 12)); fr.add(r20(800 + i, 9000 + i, 1400, 800, 800, 25)); }
        o = step(st, fr, L());
        T.eq("R1: asked 3 / used 14.0 mA with no pending change: no flag", "false/6", o.startFlag + "/" + (o.r20 == null ? -1 : o.r20.bad));
        st = new AfeWatch.State();
        List<byte[]> pre = run(700, 8800, 100, 80, new int[] { 0, 50 }, new int[] { 7, 3 });
        fr = new ArrayList<byte[]>(pre);
        for (int i = 0; i < 6; i++) { fr.add(r18(800 + i, 8900 + i, 80, 3, 12)); fr.add(r20(800 + i, 8900 + i, 1400, 800, 800, 25)); }
        o = step(st, fr, L());
        T.eq("R20 with one unmatched change pending: flag why=r20, since = that change (N3)", "true/r20/8850", o.startFlag + "/" + o.why + "/" + o.sinceTs);
        T.ok("R20 line carries the asked / used pair", o.lines.get(0).startsWith("AFE_WATCH not_applying why=r20 frames=6 bad=6 run=6 since=8850") && o.lines.get(0).contains("14.0"));
        st = new AfeWatch.State();
        fr = new ArrayList<byte[]>(run(700, 8800, 100, 80, new int[] { 0, 50 }, new int[] { 7, 12 }));
        for (int i = 0; i < 6; i++) { fr.add(r18(800 + i, 8900 + i, 80, 12, 12)); fr.add(r20(800 + i, 8900 + i, 0, 800, 800, 0)); }
        T.eq("R20: green-off frames never flag", false, step(st, fr, L()).startFlag);
        st = new AfeWatch.State();
        AfeWatch.rearm(st, 8950L * 1000L);
        fr = new ArrayList<byte[]>(run(700, 8800, 300, 80, new int[] { 0, 250 }, new int[] { 7, 3 }));
        for (int i = 0; i < 6; i++) fr.add(r20(800 + i, 8900 + i, 1400, 800, 800, 25));
        o = step(st, fr, L());
        T.eq("D1: pre-restart bad R20 frames + one unmatched change after the restart: no flag", "1/false/0", st.pending.size() + "/" + o.startFlag + "/" + (o.r20 == null ? -1 : o.r20.n));

        // N5: changes before judgeFromTs not judged; index reset
        st = new AfeWatch.State();
        o = AfeWatch.step(st, run(9000, 120000, 300, 80, new int[] { 0, 100, 200 }, new int[] { 7, 3, 5 }), L(), 1000L, 120150L);
        T.eq("N5: a change before judgeFromTs is not judged", "1/1", o.changes + "/" + st.pending.size());
        st = new AfeWatch.State();
        step(st, run(9000, 130000, 100, 80, new int[] { 0 }, new int[] { 7 }), L());
        o = step(st, run(10, 131000, 100, 80, new int[] { 0, 50 }, new int[] { 7, 5 }), L(131050));
        T.eq("index reset (lower index 900 s later): a new run, its change judged", "1/1", o.changes + "/" + o.matched);
        st = new AfeWatch.State();
        fr = new ArrayList<byte[]>(); fr.add(r18(10, 100, 80, 7, 12)); fr.add(r18(11, 101, 80, 7, 12)); fr.add(r18(20, 200, 80, 3, 12)); fr.add(r18(21, 201, 80, 3, 12));
        T.eq("a change across an index gap is not judged", 0, step(st, fr, L()).changes);

        // the 19 Dec pattern
        st = new AfeWatch.State();
        long t0 = 1797634800L; List<byte[]> night = new ArrayList<byte[]>(); List<Long> sub = new ArrayList<Long>();
        int stp = 5; long idx = 33560000L, last = t0;
        long[] bad = { 1797660086L, 1797660327L, 1797665544L };
        for (int c = 0; c < 37; c++) { long t = t0 + 300L * (c + 1); for (long s = last; s < t; s++) night.add(r18(idx++, s, 80, stp, 12)); stp = stp == 5 ? 7 : 5; sub.add(t); last = t; }
        for (long b : bad) { for (long s = last; s < b; s++) night.add(r18(idx++, s, 80, stp, 12)); stp = stp == 5 ? 3 : 5; last = b; }
        for (long s = last; s < last + 30; s++) night.add(r18(idx++, s, 80, stp, 12));
        o = step(st, night, sub);
        T.eq("19 Dec pattern in one pull: 40 changes, 37 matched, 3 pending, no flag yet (D2)", "40/37/3/false", o.changes + "/" + o.matched + "/" + st.pending.size() + "/" + o.startFlag);
        List<byte[]> more = new ArrayList<byte[]>(); for (long s = last + 30; s < last + 90; s++) more.add(r18(idx++, s, 80, stp, 12));
        o = step(st, more, sub);
        T.eq("19 Dec pattern, next pull: flag since 06:01:26", "true/1797660086", o.startFlag + "/" + o.sinceTs);
        T.ok("19 Dec pattern: the line names 07:32:24 as last", o.lines.get(0).contains("last=1797665544"));

        // decode / banner / clock / null
        T.eq("decode: empty -> fresh", new AfeWatch.State().encode(), AfeWatch.State.decode("").encode());
        T.eq("decode: junk -> fresh", new AfeWatch.State().encode(), AfeWatch.State.decode("x,y").encode());
        T.eq("decode: the old 6-field form -> fresh", new AfeWatch.State().encode(), AfeWatch.State.decode("1,2,3,1,5,6").encode());
        T.eq("decode: bad number -> fresh", new AfeWatch.State().encode(), AfeWatch.State.decode("2,1,2,3,1,5,6,7,8,9:z").encode());
        String b = AfeWatch.banner("A", 1797660086L);
        T.ok("banner: strap letter, since, Restart strap path", b.startsWith("Strap A sensor chip: not taking its settings since ") && b.contains("Restart strap") && b.contains("You > Research and tests"));
        T.eq("clock(0) = '-'", "-", AfeWatch.clock(0L));
        T.ok("null frames: no change, no throw", AfeWatch.step(new AfeWatch.State(), null, null, 0L, 0L).changes == 0);
        n6();      // 0.147.0 N6
        r4();      // 0.147.0 R4
        System.exit(T.done());
    }
    // 0.147.0 R4 begin
    /** Records of strap seconds [ts0, ts0 + n): state st (byte 81 bits 4-5), byte 82 = SpO2 (70-100) and the window words (bytes 78-80) inside the given windows {t, ran}, else 0 and 12 / 2 / 12. */
    static List<byte[]> sleep(long ts0, int n, int st, long[] ranAt) {
        List<byte[]> fr = new ArrayList<byte[]>();
        for (int i = 0; i < n; i++) {
            byte[] f = r18(5000000L + ts0 + i - 1797600000L, ts0 + i, 30, 5, 12); f[81] = (byte) (st << 4); f[10] = (byte) 0x80;      // FIX-A AFEWIN: byte 10 bit 7 set = optical at 25 a second (worn, no ECG / capture)
            for (long w : ranAt) if (ts0 + i >= w + 2 && ts0 + i <= w + 28) { f[82] = (byte) 95; f[78] = 11; f[79] = (byte) 178; f[80] = 7; }      // FIX-A (SMOKE-1 F1a) renewed on purpose: a ran window shows its window words (A: 11 / 178 / 7)
            fr.add(f);
        }
        return fr;
    }
    static void r4() throws Exception {
        long t0 = 1797650000L; long[] slots = { t0 + 1200, t0 + 2400, t0 + 3600, t0 + 4800, t0 + 6000 };
        AfeWatch.State st = new AfeWatch.State(); AfeWatch.Win w = new AfeWatch.Win();
        AfeWatch.Out o = new AfeWatch.Out();
        AfeWatch.windowStep(st, w, slots, sleep(t0, 3100, 2, new long[] { t0 + 1200 }), 1000L, o);      // FIX-A AFEWIN renewed on purpose: windows judged once the records reach t + 630 (was t + 50; FAULTRISK: a healthy window starts within 600 s)
        T.ok("R4: a window the strap ran (SpO2 values) is not a miss; the next one is (run 1), no flag yet", w.miss == 1 && !st.flagged && w.lastT == t0 + 2400 && o.lines.size() == 1 && o.lines.get(0).startsWith("AFE_WATCH window_missed t=" + (t0 + 2400)));
        AfeWatch.Out o2 = new AfeWatch.Out();
        AfeWatch.windowStep(st, w, slots, sleep(t0, 4300, 2, new long[] { t0 + 1200 }), 2000L, o2);
        T.ok("R4: the second missed window in a row raises the flag why=windows since the first", st.flagged && o2.startFlag && "windows".equals(o2.why) && st.flagTs == t0 + 2400 && st.flagMs == 2000L
                && o2.lines.get(o2.lines.size() - 1).startsWith("AFE_WATCH not_applying why=windows missed=2 first=" + (t0 + 2400)));
        AfeWatch.Out o3 = new AfeWatch.Out();
        AfeWatch.windowStep(st, w, slots, sleep(t0, 5500, 2, new long[] { t0 + 4800 }), 3000L, o3);
        T.ok("R4: a window the strap runs again clears the flag (ok_again) and the run", !st.flagged && o3.cleared && w.miss == 0 && o3.lines.get(o3.lines.size() - 1).contains("ok_again"));
        T.ok("R4: windows already judged are not judged again", w.lastT == t0 + 4800);
        AfeWatch.State s2 = new AfeWatch.State(); AfeWatch.Win w2 = new AfeWatch.Win(); AfeWatch.Out o4 = new AfeWatch.Out();
        List<byte[]> awake = sleep(t0, 3100, 2, new long[0]); for (byte[] f : awake) { long ts = AfeWatch.u32(f, 15); if (ts > t0 + 2400 - 5 && ts < t0 + 2400 + 20) f[81] = (byte) (3 << 4); }
        AfeWatch.windowStep(s2, w2, slots, awake, 1000L, o4);
        T.ok("R4: a window with a state change in it is not judged (the strap resets its windows)", w2.miss == 1 && !s2.flagged && w2.firstMissT == t0 + 1200);
        AfeWatch.State s3 = new AfeWatch.State(); AfeWatch.Win w3 = new AfeWatch.Win(); AfeWatch.Out o5 = new AfeWatch.Out();
        List<byte[]> cap = sleep(t0, 3100, 2, new long[0]); cap.add(r20(1, t0 + 2400 - 10, 500, 0, 0, 25));      // FIX-A (SMOKE-1 F1b) renewed on purpose: the capture began before the window (was t + 10)
        AfeWatch.windowStep(s3, w3, slots, cap, 1000L, o5);
        T.ok("R4: a window with a timed raw capture (R20 frames) begun before it is not judged (FIX-A: final, window_skipped)", w3.miss == 1 && !s3.flagged && w3.lastT == t0 + 2400 && o5.lines.get(o5.lines.size() - 1).startsWith("AFE_WATCH window_skipped t=" + (t0 + 2400)));
        AfeWatch.State s4 = new AfeWatch.State(); AfeWatch.Win w4 = new AfeWatch.Win(); AfeWatch.Out o6 = new AfeWatch.Out();
        List<byte[]> holes = sleep(t0, 4300, 2, new long[0]); java.util.Iterator<byte[]> it = holes.iterator(); while (it.hasNext()) { long ts = AfeWatch.u32(it.next(), 15); if (ts >= t0 + 1200 && ts < t0 + 1210) it.remove(); }
        AfeWatch.windowStep(s4, w4, slots, holes, 1000L, o6);
        T.ok("R4: a window whose records cover under 90 % of its 30 s is not judged", w4.firstMissT == t0 + 2400 && w4.miss == 2);
        AfeWatch.State s5 = new AfeWatch.State(); AfeWatch.Win w5 = new AfeWatch.Win(); AfeWatch.Out o7 = new AfeWatch.Out();
        AfeWatch.windowStep(s5, w5, slots, sleep(t0, 1800, 2, new long[0]), 1000L, o7);
        T.ok("R4: a window not yet complete in the records (t + 630 s after the newest: FIX-A AFEWIN) waits", w5.miss == 0 && w5.lastT == 0L);
        w5.miss = 1; w5.lastT = t0 + 100; s5.ignoreBefore = t0 + 1000; AfeWatch.windowStep(s5, w5, slots, sleep(t0, 1240, 2, new long[0]), 1000L, new AfeWatch.Out());
        T.ok("R4: after Restart strap (ignoreBefore) the run starts again", w5.miss == 0);
        AfeWatch.Win e0 = new AfeWatch.Win(); e0.lastT = 7; e0.miss = 2; e0.firstMissT = 5; AfeWatch.Win e = AfeWatch.Win.decode(e0.encode());
        T.ok("R4: Win encode / decode; rubbish -> fresh", e.lastT == 7 && e.miss == 2 && e.firstMissT == 5 && AfeWatch.Win.decode("x").miss == 0 && AfeWatch.Win.decode(null).lastT == 0L);
        T.ok("R4: no slots -> nothing", nothing());
        // FIX-A (REVIEW-CODE BUG-2): no miss run across nights; a window before the onset does not clear a flag; the first use is seeded from the pull
        long n2 = t0 + 19L * 3600L; long[] slots2 = { t0 + 1200, n2 + 1200 };
        AfeWatch.State x1 = new AfeWatch.State(); AfeWatch.Win y1 = new AfeWatch.Win();
        AfeWatch.windowStep(x1, y1, slots2, sleep(t0, 1900, 2, new long[0]), 1000L, new AfeWatch.Out());
        AfeWatch.windowStep(x1, y1, slots2, sleep(n2, 1900, 2, new long[0]), 2000L, new AfeWatch.Out());
        T.ok("BUG-2: two misses 19 h apart -> no flag, run 1 after the second", !x1.flagged && y1.miss == 1 && y1.firstMissT == n2 + 1200);
        AfeWatch.State x2 = new AfeWatch.State(); AfeWatch.Win y2 = new AfeWatch.Win(); long[] slots3 = { t0 + 1200, t0 + 2400, t0 + 3600 };
        List<byte[]> skip = sleep(t0, 4300, 2, new long[0]); skip.add(r20(1, t0 + 2400 - 10, 500, 0, 0, 25));      // FIX-A (SMOKE-1 F1b) renewed on purpose: a capture from t - 10 skips the window (one from t + 10 is now judged)
        AfeWatch.windowStep(x2, y2, slots3, skip, 1000L, new AfeWatch.Out());
        T.ok("BUG-2: misses 2,400 s apart with one capture-skipped window between -> flag", x2.flagged && x2.flagTs == t0 + 1200);
        AfeWatch.State x3 = new AfeWatch.State(); x3.flagged = true; x3.flagTs = t0 + 1800; AfeWatch.Win y3 = new AfeWatch.Win(); AfeWatch.Out o9 = new AfeWatch.Out();
        AfeWatch.windowStep(x3, y3, new long[] { t0 + 1200 }, sleep(t0, 1900, 2, new long[] { t0 + 1200 }), 1000L, o9);
        T.ok("BUG-2: a sub-4 flag at T plus a ran window at T - 600 judged in the same pull -> still flagged", x3.flagged && !o9.cleared && y3.lastT == t0 + 1200);
        String ma = T.text("app/src/main/java/com/noop/mgecg/MainActivity.java");
        T.ok("R4: MainActivity runs the window path in afeWatch1461 after the sub-4 step, on the plan's records, state in prefs 'win' (FIX-A AFEWIN: with the app's busy spans)", ma.contains("try { winStep147(sp, st, snap, o); }") && ma.contains("AfeWatch.windowStep(st, w, p.slots, fr, System.currentTimeMillis(), o, busy);") && ma.contains("sp.edit().putString(\"win\", w.encode()).apply();"));
        T.ok("BUG-2: winStep147 seeds a fresh Win from this pull's first record (first use judges only this pull's windows)", ma.contains("if (w.lastT == 0L) { long[] sp0 = Spo2Glue.r18Span(snap); if (sp0 != null) w.lastT = sp0[0]; }"));
        T.ok("RISK-9: the plan's records are released after the watch", ma.contains("afeWatch1461(c, snap);      // 0.146.1 AFEWATCH: is the sensor chip still taking its settings (A970)\n            lastPlanFrames147 = null;"));
    }
    static boolean nothing() { AfeWatch.State s = new AfeWatch.State(); AfeWatch.Win w = new AfeWatch.Win(); AfeWatch.Out o = new AfeWatch.Out(); AfeWatch.windowStep(s, w, new long[0], null, 1L, o); AfeWatch.windowStep(s, w, null, null, 1L, o); return o.lines.isEmpty() && !s.flagged; }
    // 0.147.0 R4 end
    // 0.147.0 N6 begin
    static void n6() throws Exception {
        AfeWatch.State st = new AfeWatch.State(); long t0 = 1797600000L;
        T.ok("N6: not flagged -> no note", AfeWatch.readingNote(st, 0L, t0) == null);
        st.flagged = true; st.flagTs = t0; st.flagMs = (t0 + 3600L) * 1000L;
        String n = AfeWatch.readingNote(st, 0L, t0 + 60);
        T.ok("N6: flagged: 'AFE_NOT_APPLYING source=afe_watch since=<onset>' (no comma)", n != null && n.startsWith("AFE_NOT_APPLYING source=afe_watch since=" + t0 + " (") && !n.contains(","));
        T.ok("N6: a reading before the onset -> no note", AfeWatch.readingNote(st, 0L, t0 - 1) == null);
        T.ok("N6: Restart strap sent after the flag was raised -> no note (the next pull re-arms)", AfeWatch.readingNote(st, st.flagMs + 1000L, t0 + 60) == null && AfeWatch.readingNote(st, st.flagMs - 1000L, t0 + 60) != null);
        java.util.Map<String, String> notes = new java.util.HashMap<String, String>(); notes.put("afe_health", n);
        Baseline.Reading r = Baseline.fromStored(t0 + 60, java.util.TimeZone.getTimeZone("UTC"), notes, new java.util.HashMap<String, String>(), null, "A", 0.0636);
        T.ok("N6: Baseline reads the note as a sensor-chip fault (out of every usual; Trends' EcgPoint.good uses the same afeFault)", r.afeFault());
        java.util.Map<String, String> ok = new java.util.HashMap<String, String>(); ok.put("afe_health", "OK boot=3");
        T.ok("N6: an OK note stays in", !Baseline.fromStored(t0 + 60, java.util.TimeZone.getTimeZone("UTC"), ok, new java.util.HashMap<String, String>(), null, "A", 0.0636).afeFault());
        java.util.Map<Long, java.util.Map<String, String>> all = new java.util.HashMap<Long, java.util.Map<String, String>>();
        all.put(t0 - 100, new java.util.HashMap<String, String>()); all.put(t0 + 10, ok); all.put(t0 + 500, notes); all.put(t0 + 900, new java.util.HashMap<String, String>()); all.put(t0 + 99999, new java.util.HashMap<String, String>());
        T.eq("N6: readings to tag when the flag starts: from the onset to now, not those already AFE_NOT_APPLYING", "[" + (t0 + 10) + ", " + (t0 + 900) + "]", AfeWatch.toTag(all, t0, t0 + 1000).toString());
        T.ok("N6: no onset -> nothing to tag", AfeWatch.toTag(all, 0L, t0 + 1000).isEmpty() && AfeWatch.toTag(null, t0, t0).isEmpty());
        String ha = T.text("app/src/main/java/com/noop/mgecg/HealthActivity.java"), ep = T.text("app/src/main/java/com/noop/mgecg/EcgPage.java"), ma = T.text("app/src/main/java/com/noop/mgecg/MainActivity.java");
        T.ok("N6: chipLine no longer says 'checked after each reading' (only in its was-lines)", HealthActivity.CHIP_NOT_YET147.contains("after each pull") && !UpdateCheckTest.un147(ha).equals(ha)
                && !Build147Test.tagged(ha).contains("checked after each reading") && ha.contains("return CHIP_NOT_YET147;      // 0.147.0 N6"));
        T.ok("N6: EcgPage tags after the console check of each reading; MainActivity tags the readings since the onset when a flag starts", ep.contains("try { afeWatchNote147(ctx, d, startSec); } catch (Throwable ignored) { }      // 0.147.0 N6")
                && ma.contains("if (o.startFlag && st.flagged) afeTag147(c, st);      // 0.147.0 N6"));
        T.ok("N6: AfeWatch stays pure (no Android words)", !T.text("app/src/main/java/com/noop/mgecg/AfeWatch.java").contains("android.") && !T.text("app/src/main/java/com/noop/mgecg/AfeWatch.java").contains("Context"));
    }
    // 0.147.0 N6 end
}
