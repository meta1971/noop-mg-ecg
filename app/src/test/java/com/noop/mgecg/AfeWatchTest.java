package com.noop.mgecg;

// FILE VERSION 0.146.1 (19 Dec 2026): (AFEWATCH) NEW. AfeWatch on synthetic R18 / R20 frames: the setting word (rail flags out), event 123 sub 4, the 3-s match, the run of 3 unmatched changes,
// the state across pulls, index gaps, the clear after a matched change, the raw-optical (R20) path (only with a pending change, never with green-off frames), the 19 Dec pattern (37 matched,
// then 06:01:26 / 06:05:27 / 07:32:24 unmatched: flag at the third, first = 06:01:26), and the review cases: B1 flag and clear in one pull, B2 re-sent records judged once, B3 Restart strap
// re-arms, R1 a healthy strap asking a step outside 5-11, R2 a late event clears a pending change, the 10-s hold, N3 'since' of the R20 flag, N5 records before judgeFromTs, an index reset.
// Synthetic data only.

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
        System.exit(T.done());
    }
}
