package com.noop.mgecg;

// FILE VERSION 0.147.0 (19 Dec 2026): (FIXD R16) NEW. The R16 ECG record parse that C2 (lead-on share), X1 (contact losses), C3 (from contact) and V1 / T2 (the strap's own
// fields) build on (audit_tests 3.1 items 8 and 14): EcgWhoopSpec.r16Sample / r16LeadOn / r16FastRecovery / r16Count (the 500 cap and its high byte) / r16LeadOffCount and the
// lead-off I/Q trailer (r16LeadOffMeanMag / MeanI, LEAD_OFF_I_THRESHOLD); EcgR16Analyzer.stripQuiet: the 1584-B record filter, the record index, the strap's result / mask / HR
// bytes 23 / 26 / 27 and HRV bytes 29-30, samples placed by record index, beats from the quality-3 stretches. Synthetic records only (no side effects: stripQuiet).

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class R16ParseTest {
    private R16ParseTest() {}

    static void put16(byte[] f, int o, int v) { f[o] = (byte) v; f[o + 1] = (byte) (v >> 8); }
    static void put32(byte[] f, int o, long v) { for (int k = 0; k < 4; k++) f[o + k] = (byte) (v >>> (8 * k)); }

    /** One sample word: tag (bit 7 lead-on, bit 6 fast recovery) and an 18-bit two's-complement value. */
    static void sample(byte[] f, int i, int v, boolean on, boolean fast) {
        int o = EcgWhoopSpec.F_SAMPLES + 3 * i, u = v & 0x3FFFF;
        f[o] = (byte) ((on ? 0x80 : 0) | (fast ? 0x40 : 0) | ((u >> 16) & 3)); f[o + 1] = (byte) (u >> 8); f[o + 2] = (byte) u;
    }

    /** A 1584-B R16 record: sequence idx, unix ts, quality byte 21, count, samples from v (lead-on unless off[i]). */
    static byte[] r16(long idx, long ts, int q, int count, int[] v, boolean[] off) {
        byte[] f = new byte[1584];
        f[0] = (byte) 0xAA; f[1] = 1; f[8] = 47; f[9] = 16;
        put32(f, 11, idx); put32(f, 15, ts); f[21] = (byte) q;
        put16(f, EcgWhoopSpec.F_COUNT, count);
        for (int i = 0; i < Math.min(500, v.length); i++) sample(f, i, v[i], off == null || !off[i], false);
        return f;
    }

    /** I/Q trailer: n pairs. */
    static void iq(byte[] f, int n, int[] i, int[] q) {
        f[EcgWhoopSpec.F_LEADOFF_IQ] = (byte) n;
        for (int k = 0; k < i.length; k++) { put16(f, EcgWhoopSpec.F_LEADOFF_IQ + 1 + 2 * k, i[k]); put16(f, EcgWhoopSpec.F_LEADOFF_IQ + 1 + 22 + 2 * k, q[k]); }
    }

    public static void main(String[] args) throws Exception {
        T.suite("R16ParseTest");
        words();
        trailer();
        strip();
        detector();
        System.exit(T.done());
    }

    static void words() {
        byte[] f = new byte[1584];
        sample(f, 0, 131071, true, false);       // largest positive
        sample(f, 1, -131072, true, false);      // smallest negative
        sample(f, 2, 131072, false, false);      // 2^17 wraps to -2^17
        sample(f, 3, -1, false, true);
        sample(f, 4, 0, true, true);
        sample(f, 5, 65536, true, false);        // bit 16 only (tag bits 1-0 = 01)
        T.eq("r16Sample +131071", 131071, EcgWhoopSpec.r16Sample(f, 0));
        T.eq("r16Sample -131072", -131072, EcgWhoopSpec.r16Sample(f, 1));
        T.eq("r16Sample 2^17 is the first negative (two's complement at 18 bits)", -131072, EcgWhoopSpec.r16Sample(f, 2));
        T.eq("r16Sample -1", -1, EcgWhoopSpec.r16Sample(f, 3));
        T.eq("r16Sample 65536 (tag bit 0)", 65536, EcgWhoopSpec.r16Sample(f, 5));
        byte[] g = new byte[1584]; sample(g, 0, 131071, true, false); g[EcgWhoopSpec.F_SAMPLES] = (byte) (0x80 | 0x01); g[EcgWhoopSpec.F_SAMPLES + 1] = (byte) 0xFF; g[EcgWhoopSpec.F_SAMPLES + 2] = (byte) 0xFF;
        T.eq("r16Sample 0x1FFFF = 131071 (just under the sign bit)", 131071, EcgWhoopSpec.r16Sample(g, 0));
        T.ok("r16LeadOn = tag bit 7", EcgWhoopSpec.r16LeadOn(f, 0) && !EcgWhoopSpec.r16LeadOn(f, 2) && !EcgWhoopSpec.r16LeadOn(f, 3));
        byte[] h = new byte[1584]; h[EcgWhoopSpec.F_SAMPLES] = 0x01; h[EcgWhoopSpec.F_SAMPLES + 3] = (byte) 0x81; h[EcgWhoopSpec.F_SAMPLES + 6] = 0x40;
        T.ok("r16LeadOn: tag 0x01 (bit 0 only) is OFF, 0x81 is ON, 0x40 is OFF", !EcgWhoopSpec.r16LeadOn(h, 0) && EcgWhoopSpec.r16LeadOn(h, 1) && !EcgWhoopSpec.r16LeadOn(h, 2));
        T.ok("r16FastRecovery = tag bit 6", EcgWhoopSpec.r16FastRecovery(f, 3) && EcgWhoopSpec.r16FastRecovery(f, 4) && !EcgWhoopSpec.r16FastRecovery(f, 0) && EcgWhoopSpec.r16FastRecovery(h, 2));
        put16(f, EcgWhoopSpec.F_COUNT, 6);
        T.eq("r16Count = u16 @32", 6, EcgWhoopSpec.r16Count(f));
        T.eq("r16LeadOffCount over the counted samples (2 of 6 off)", 2, EcgWhoopSpec.r16LeadOffCount(f));
        T.eq("r16FastRecoveryCount (2 of 6)", 2, EcgWhoopSpec.r16FastRecoveryCount(f));
        put16(f, EcgWhoopSpec.F_COUNT, 500); T.eq("r16Count 500", 500, EcgWhoopSpec.r16Count(f));
        put16(f, EcgWhoopSpec.F_COUNT, 501); T.eq("r16Count is capped at 500 (501 -> 500)", 500, EcgWhoopSpec.r16Count(f));
        put16(f, EcgWhoopSpec.F_COUNT, 0x0101); T.eq("r16Count high byte: 257", 257, EcgWhoopSpec.r16Count(f));
        put16(f, EcgWhoopSpec.F_COUNT, 0xFFFF); T.eq("r16Count 65535 -> 500", 500, EcgWhoopSpec.r16Count(f));
        put16(f, EcgWhoopSpec.F_COUNT, 0);
        T.eq("r16LeadOffCount with count 0", 0, EcgWhoopSpec.r16LeadOffCount(f));
        // a full record: 500 samples, the first 37 off
        boolean[] off = new boolean[500]; for (int i = 0; i < 37; i++) off[i] = true;
        byte[] full = r16(1, 1797000000L, 3, 500, new int[500], off);
        T.eq("r16LeadOffCount 37 of 500", 37, EcgWhoopSpec.r16LeadOffCount(full));
        T.eq("r16LeadOffCount of a 499-sample count (sample 0 off counted)", 37, EcgWhoopSpec.r16LeadOffCount(r16(1, 1797000000L, 3, 499, new int[500], off)));
        boolean[] off0 = new boolean[500]; off0[0] = true;
        T.eq("r16LeadOffCount: sample 0 alone off = 1 (the loop starts at 0)", 1, EcgWhoopSpec.r16LeadOffCount(r16(1, 1797000000L, 3, 500, new int[500], off0)));
    }

    static void trailer() {
        byte[] f = new byte[1584];
        iq(f, 2, new int[] { 300, 100 }, new int[] { 400, 0 });
        T.eq("r16LeadOffMeanMag: mean of |I + jQ| (500, 100)", 300.0, EcgWhoopSpec.r16LeadOffMeanMag(f));
        T.eq("r16LeadOffMeanI: mean I", 200.0, EcgWhoopSpec.r16LeadOffMeanI(f));
        byte[] g = new byte[1584];
        iq(g, 11, new int[] { 78, 80, 76, 79, 81, 77, 78, 80, 79, 78, -2 }, new int[] { -21, -20, -22, -21, -21, -20, -22, -21, -21, -20, 1000 });
        double s = 0, m = 0; int[] I = { 78, 80, 76, 79, 81, 77, 78, 80, 79, 78, -2 }, Q = { -21, -20, -22, -21, -21, -20, -22, -21, -21, -20, 1000 };
        for (int k = 0; k < 11; k++) { s += I[k]; m += Math.hypot(I[k], Q[k]); }
        T.near("r16LeadOffMeanI: 11 pairs, a negative I (signed int16)", s / 11, EcgWhoopSpec.r16LeadOffMeanI(g), 1e-12);
        T.near("r16LeadOffMeanMag: 11 pairs, signed Q", m / 11, EcgWhoopSpec.r16LeadOffMeanMag(g), 1e-12);
        g[EcgWhoopSpec.F_LEADOFF_IQ] = (byte) 200;
        T.near("count over 11 reads 11 pairs (byte read unsigned)", s / 11, EcgWhoopSpec.r16LeadOffMeanI(g), 1e-12);
        g[EcgWhoopSpec.F_LEADOFF_IQ] = 0;
        T.eq("count 0 -> 0", 0.0, EcgWhoopSpec.r16LeadOffMeanI(g));
        T.eq("count 0 -> 0 (mag)", 0.0, EcgWhoopSpec.r16LeadOffMeanMag(g));
        byte[] big = new byte[1584]; iq(big, 1, new int[] { 0x1234 }, new int[] { 0 });
        T.eq("I reads its high byte", (double) 0x1234, EcgWhoopSpec.r16LeadOffMeanI(big));
        int need = EcgWhoopSpec.F_LEADOFF_IQ + 1 + 44;
        byte[] edge = new byte[need]; iq(edge, 1, new int[] { 90 }, new int[] { 0 });
        T.eq("a record of exactly trailer length is read (I)", 90.0, EcgWhoopSpec.r16LeadOffMeanI(edge));
        T.eq("a record of exactly trailer length is read (mag)", 90.0, EcgWhoopSpec.r16LeadOffMeanMag(edge));
        byte[] shrt = new byte[need - 1]; shrt[EcgWhoopSpec.F_LEADOFF_IQ] = 1; shrt[EcgWhoopSpec.F_LEADOFF_IQ + 1] = 90;
        T.eq("one byte shorter -> 0 (I)", 0.0, EcgWhoopSpec.r16LeadOffMeanI(shrt));
        T.eq("one byte shorter -> 0 (mag)", 0.0, EcgWhoopSpec.r16LeadOffMeanMag(shrt));
        T.eq("LEAD_OFF_I_THRESHOLD 200 (the contact bit drops at I about 200)", 200.0, EcgWhoopSpec.LEAD_OFF_I_THRESHOLD);
        T.eq("LEAD_OFF_MAG_THRESHOLD 250", 250.0, EcgWhoopSpec.LEAD_OFF_MAG_THRESHOLD);
        T.eq("F_LEADOFF_IQ = 34 + 1500", 1534, EcgWhoopSpec.F_LEADOFF_IQ);
    }

    /** A synthetic ECG at 60 a minute: an R spike (+1200 counts, 20 ms wide) at 0.25 s of every second, a little baseline wander. */
    static int[] secondOf(int rec) {
        int[] v = new int[500];
        for (int k = 0; k < 500; k++) {
            double t = rec + k / 500.0;
            double r = Math.exp(-Math.pow((k - 125) / 4.0, 2)) * 1200.0 - Math.exp(-Math.pow((k - 135) / 5.0, 2)) * 300.0;
            v[k] = (int) Math.round(r + 40 * Math.sin(2 * Math.PI * 0.2 * t));
        }
        return v;
    }

    static void strip() {
        long first = 0x80000010L;                // a sequence number with the top bit set (read unsigned)
        long ts0 = 1797000000L;
        List<byte[]> recs = new ArrayList<>();
        for (int r = 0; r < 20; r++) {
            byte[] f = r16(first + r, ts0 + r, 3, 500, secondOf(r), null);
            if (r == 12) { f[23] = 1; f[26] = 0x05; f[27] = 64; put16(f, 29, 0x0123); }       // the verdict record: result 1, mask 5, HR 64, HRV 0x123 (high byte 1)
            if (r == 14) { put16(f, 29, 0xFFFF); }                                              // 0xFFFF = none
            if (r == 15) { put16(f, 29, 41); }
            if (r == 17) { f[23] = 0; f[26] = 9; f[27] = 99; }                                  // result 0: bytes 26 / 27 not taken
            recs.add(f);
        }
        List<byte[]> in = new ArrayList<>(recs);
        Collections.reverse(in);                                                                // any order
        in.add(new byte[1585]); in.add(new byte[1583]);                                          // other lengths: ignored
        EcgR16Analyzer.Strip s = EcgR16Analyzer.stripQuiet(in);
        T.eq("strip: 20 records x 500 samples", 10000, s.rawUv.length);
        T.eq("strip: first sequence number (unsigned)", first, s.firstSeq);
        T.eq("strip: start = the first record's unix second", ts0, s.startUnix);
        int nan = 0; for (double x : s.rawUv) if (Double.isNaN(x)) nan++;
        T.eq("strip: every sample placed (record index - first)", 0, nan);
        T.near("strip: sample 125 of record 0 = the R peak, in uV", (1200.0 - 300.0 * Math.exp(-4.0) + 40 * Math.sin(2 * Math.PI * 0.2 * 0.25)) * ScaleSetting.uv(), s.rawUv[125], 1.0 * ScaleSetting.uv());
        T.near("strip: record 7's peak sits at 7 x 500 + 125", s.rawUv[125], s.rawUv[7 * 500 + 125], 50 * ScaleSetting.uv());
        T.eq("strip: strap result (byte 23 of the record with a result)", 1, s.strapResult);
        T.eq("strip: strap mask (byte 26 of the same record)", 5, s.strapMask);
        T.eq("strip: strap HR (byte 27 of the same record)", 64, s.strapHr);
        // MERGE (renewed on purpose): FIX-B S3 shows the strap HRV of the verdict record (StrapDecode.hrvPick), not the last value of the reading (FIX-D wrote this check on a0777ac: 41)
        T.eq("strip: strap HRV = the value in the strap's verdict record (0.147.0 S3: record 12, 0x0123 = 291; the later 41 is not taken)", 291, s.strapRmssd);
        { List<byte[]> v2 = new ArrayList<>(); for (byte[] f : recs) v2.add(f.clone()); put16(v2.get(12), 29, 0xFFFF); v2.get(13)[24] = 2; v2.get(14)[24] = 2; v2.get(15)[24] = 2;
          T.eq("strip: verdict record 0xFFFF -> its first value after the verdict while the state byte stays 2 (record 15: 41)", 41, EcgR16Analyzer.stripQuiet(v2).strapRmssd);
          v2.get(14)[24] = 0;
          T.eq("strip: the state byte leaves 2 before a value comes -> no strap HRV (S3: never a value from state 0)", -1, EcgR16Analyzer.stripQuiet(v2).strapRmssd); }
        List<byte[]> only12 = new ArrayList<>(recs.subList(0, 13));
        T.eq("strip: HRV with its high byte (0x0123 = 291)", 291, EcgR16Analyzer.stripQuiet(only12).strapRmssd);
        T.ok("strip: beats found on the quality-3 stretch, about one a second", s.beats.length >= 17 && s.beats.length <= 20);
        boolean near = s.beats.length > 0;
        for (int b : s.beats) near &= Math.abs(b % 500 - 125) <= 6;
        T.ok("strip: every beat at the R peak (sample 125 of its second, +-6)", near);
        T.ok("strip: the first beat is the first R peak (beats[0] set)", s.beats.length > 0 && s.beats[0] / 500 <= 1 && s.beats[0] % 500 >= 119);
        T.eq("strip: quality byte copied per sample", 3, (int) s.quality[4321]);
        // quality under 3: no beats
        List<byte[]> q2 = new ArrayList<>(); for (byte[] f : recs) { byte[] g = f.clone(); g[21] = 2; q2.add(g); }
        T.eq("strip: no beats when the quality byte is under 3", 0, EcgR16Analyzer.stripQuiet(q2).beats.length);
        // a gap in the sequence: the missing second stays NaN
        List<byte[]> gap = new ArrayList<>(recs); gap.remove(5);
        EcgR16Analyzer.Strip sg = EcgR16Analyzer.stripQuiet(gap);
        int ng = 0; for (int k = 5 * 500; k < 6 * 500; k++) if (Double.isNaN(sg.rawUv[k])) ng++;
        T.eq("strip: a missing record leaves its 500 samples empty", 500, ng);
        T.ok("strip: the record after the gap in its own place", !Double.isNaN(sg.rawUv[6 * 500]) && sg.rawUv.length == 10000);
        // rail and fast recovery are not ECG
        List<byte[]> fr = new ArrayList<>(recs); byte[] x = recs.get(3).clone(); sample(x, 10, 5, true, true); sample(x, 11, EcgWhoopSpec.R16_RAIL, true, false); fr.set(3, x);
        EcgR16Analyzer.Strip sf = EcgR16Analyzer.stripQuiet(fr);
        T.ok("strip: a fast-recovery sample and a rail sample are empty, flagged 2 and 1", Double.isNaN(sf.rawUv[3 * 500 + 10]) && sf.flags[3 * 500 + 10] == 2 && Double.isNaN(sf.rawUv[3 * 500 + 11]) && sf.flags[3 * 500 + 11] == 1);
        T.ok("strip of nothing: empty", EcgR16Analyzer.stripQuiet(new ArrayList<byte[]>()).rawUv.length == 0);
        T.ok("strip of other lengths only: empty", EcgR16Analyzer.stripQuiet(java.util.Arrays.asList(new byte[1585], new byte[100])).rawUv.length == 0);
    }

    /** A usable-looking record: 500 samples, quality q, contact on all but offN samples, a good I/Q trailer unless given. */
    static byte[] rec500(int q, int offN) { boolean[] off = new boolean[500]; for (int i = 0; i < offN; i++) off[i] = true; byte[] f = r16(9, 1797000000L, q, 500, secondOf(0), off); iq(f, 2, new int[] { 78, 80 }, new int[] { -21, -20 }); return f; }

    static void detector() {
        T.ok("usable: a clean quality-3 second", EcgR16Analyzer.usable(rec500(3, 0)));
        T.ok("usable: quality 1 admitted (MIN_STRAP_Q 1), quality 0 not", EcgR16Analyzer.usable(rec500(1, 0)) && !EcgR16Analyzer.usable(rec500(0, 0)));
        T.ok("usable: 450 contact samples yes, 449 no", EcgR16Analyzer.usable(rec500(3, 50)) && !EcgR16Analyzer.usable(rec500(3, 51)));
        byte[] c449 = rec500(3, 51); iq(c449, 0x8B, new int[] { 78, 80, 78, 80, 78, 80, 78, 80, 78, 80, 78 }, new int[] { -21, -20, -21, -20, -21, -20, -21, -20, -21, -20, -21 });
        T.ok("usable: the contact count stops at sample 499 (a trailer byte with bit 7 is not a sample)", !EcgR16Analyzer.usable(c449));
        T.ok("tagFlag: the same 449 + trailer record is flagged", EcgR16Analyzer.tagFlag(c449));
        byte[] magHi = rec500(3, 0); iq(magHi, 2, new int[] { 150, 150 }, new int[] { 250, 250 });      // I 150 (under 200), |I + jQ| 291 (over 250)
        T.ok("usable: needs BOTH the mean I and the mean magnitude under their thresholds", !EcgR16Analyzer.usable(magHi) && EcgR16Analyzer.tagFlag(magHi));
        byte[] iHi = rec500(3, 0); iq(iHi, 2, new int[] { 210, 210 }, new int[] { 0, 0 });
        T.ok("usable: mean I 210 > 200 alone fails it", !EcgR16Analyzer.usable(iHi) && EcgR16Analyzer.tagFlag(iHi));
        byte[] cnt = rec500(3, 0); put16(cnt, 32, 499);
        T.ok("usable: a count other than 500 is not usable", !EcgR16Analyzer.usable(cnt));
        byte[] fr = rec500(3, 0); sample(fr, 7, 10, true, true);
        T.ok("usable: a fast-recovery sample makes it unusable", !EcgR16Analyzer.usable(fr) && EcgR16Analyzer.tagFlag(fr));
        byte[] big = rec500(3, 0); sample(big, 9, 125000, true, false);
        T.ok("usable: |sample| 125000 is over the limit", !EcgR16Analyzer.usable(big));
        T.ok("tagFlag false on the clean second", !EcgR16Analyzer.tagFlag(rec500(3, 0)));
        T.eq("sample(): the 18-bit value (as r16Sample)", EcgWhoopSpec.r16Sample(big, 9), EcgR16Analyzer.sample(big, 9));
        // beforePremature
        List<Integer> pk = java.util.Arrays.asList(0, 500, 1000, 1300, 2000, 2500);      // intervals 500 500 300 700 500, median 500
        T.eq("beforePremature: the beat before the 300 interval (< 0.8 x 500)", "[1000]", new java.util.TreeSet<>(EcgR16Analyzer.beforePremature(pk, 0.8)).toString());
        List<Integer> pk4 = java.util.Arrays.asList(0, 500, 800, 1300);                     // 4 beats: intervals 500 300 500
        T.eq("beforePremature: 4 beats are enough", "[500]", new java.util.TreeSet<>(EcgR16Analyzer.beforePremature(pk4, 0.8)).toString());
        T.ok("beforePremature: 3 beats -> none", EcgR16Analyzer.beforePremature(java.util.Arrays.asList(0, 500, 700), 0.8).isEmpty());
        List<Integer> pk5 = java.util.Arrays.asList(0, 400, 1000, 1600, 2000);              // intervals 400 600 600 400: even, median 500
        T.eq("beforePremature: even median (400 + 600) / 2 = 500: 400 < 0.81 x 500", "[0, 1600]", new java.util.TreeSet<>(EcgR16Analyzer.beforePremature(pk5, 0.81)).toString());
        T.ok("beforePremature: 400 is not < 0.8 x 500", EcgR16Analyzer.beforePremature(pk5, 0.8).isEmpty());
        // detectorFloor: FLOOR_FRAC x the median of the blocks' 99.5th percentiles
        double[] e = new double[4 * 10]; for (int i = 0; i < e.length; i++) e[i] = (i / 10 + 1) * 10.0;      // blocks of 10: 10, 20, 30, 40
        T.near("detectorFloor: even block count (median of 10, 20, 30, 40 = 25) x 0.10", 2.5, EcgR16Analyzer.detectorFloor(e, 10), 1e-12);
        T.near("detectorFloor: odd block count (10, 20, 30 -> 20) x 0.10", 2.0, EcgR16Analyzer.detectorFloor(java.util.Arrays.copyOf(e, 30), 10), 1e-12);
        T.eq("detectorFloor of nothing", 0.0, EcgR16Analyzer.detectorFloor(new double[0], 10));
        // subSample
        T.near("subSample: parabola through 0.5, 1.0, 0.7 -> -0.125 (towards the larger side)", 0.5 * (0.5 - 0.7) / (0.5 - 2.0 + 0.7), EcgR16Analyzer.subSample(new double[] { 0.5, 1.0, 0.7 }, 1), 1e-12);
        T.eq("subSample at the first lag", 0.0, EcgR16Analyzer.subSample(new double[] { 1.0, 0.5, 0.2 }, 0));
        T.eq("subSample at the last lag", 0.0, EcgR16Analyzer.subSample(new double[] { 0.2, 0.5, 1.0 }, 2));
        T.eq("subSample not a maximum", 0.0, EcgR16Analyzer.subSample(new double[] { 1.0, 0.5, 1.0 }, 1));
        // percentile (numpy linear)
        T.near("percentile 50 of 1..4 = 2.5", 2.5, EcgR16Analyzer.percentile(new double[] { 4, 1, 3, 2 }, 0, 4, 50), 1e-12);
        T.near("percentile 99.5 of 0..100", 99.5, EcgR16Analyzer.percentile(java.util.stream.IntStream.rangeClosed(0, 100).asDoubleStream().toArray(), 0, 101, 99.5), 1e-9);
        // peaks on 20 s of the synthetic ECG: one per second at sample 125 (+-3)
        double[] x = new double[20 * 500]; for (int r = 0; r < 20; r++) { int[] v = secondOf(r); for (int k = 0; k < 500; k++) x[r * 500 + k] = v[k]; }
        List<Integer> p = EcgR16Analyzer.peaks(x);
        boolean at = p.size() >= 19; for (int q : p) at &= Math.abs(q % 500 - 125) <= 3;
        T.ok("peaks: 19-20 beats, each at its R peak (" + p.size() + ")", at);
        // dropSettling: the first record WITH samples is second 0
        List<byte[]> rs = new ArrayList<>();
        byte[] empty = r16(100, 1797000000L, 3, 0, new int[0], null); rs.add(empty);                      // seq 100, no samples
        for (int r = 0; r < 20; r++) rs.add(r16(101 + r, 1797000001L + r, 3, 500, new int[500], null));
        rs.add(new byte[10]);
        List<byte[]> kept = EcgR16Analyzer.dropSettling(rs, 13);
        T.eq("dropSettling: second 0 = seq 101 (the empty seq-100 record does not count): seq 101-113 go, 114-120 and the odd one stay", 7 + 1, kept.size());
        long firstKept = Long.MAX_VALUE; for (byte[] f : kept) if (f.length == 1584) firstKept = Math.min(firstKept, EcgR16Analyzer.u32(f, 11) & 0xffffffffL);
        T.eq("dropSettling: the first kept record is seq 114", 114L, firstKept);
    }
}
