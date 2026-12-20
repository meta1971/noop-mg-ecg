package com.noop.mgecg;

// FILE VERSION 0.147.0 (19 Dec 2026): (FIXD PULSE) NEW. PulseWave behaviour (audit_tests 3.1 item 13: 26 of 30 sampled mutants survived; the DAYTIME PULSE SNAPSHOTS heart rate
// r.hr = 60 / ibi was untested): the R26 field readers, the LED current table, the percentile, a 72-a-minute run with breathing in its beat amplitude (rate, breathing, PI, LED
// current), the R18 DC cross-check, saturation and motion, segments / runs, the night list (strength and PI shares), the count line and the CSV row; plus a golden of every Run field
// on three fixed synthetic runs, written by the 166f58f classes (unchanged in 0.147.0). Synthetic records only.

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import java.util.TimeZone;

public final class PulseWaveTest {
    private PulseWaveTest() {}

    static void put16(byte[] f, int o, int v) { f[o] = (byte) v; f[o + 1] = (byte) (v >> 8); }
    static void put32(byte[] f, int o, long v) { for (int k = 0; k < 4; k++) f[o + k] = (byte) (v >>> (8 * k)); }

    /** One R26 record: 25 green samples (raw polarity), the accel step, the gain word, byte 81 / 82; sat = index of a difference to write as 32767 (-1 none). */
    static byte[] r26(long ts, long idx, int run, int[] s, double acc, int gain, int b81, int b82, int sat) {
        byte[] f = new byte[88];
        f[0] = (byte) 0xAA; f[1] = 1; f[8] = 47; f[9] = 26;
        put32(f, 11, idx); put32(f, 15, ts); put16(f, 19, (int) (idx * 1311 % 32768)); put16(f, 21, run);
        put32(f, 23, s[0]);
        for (int k = 0; k < 24; k++) put16(f, 27 + 2 * k, k == sat ? 32767 : s[k + 1] - s[k]);
        put32(f, 75, Float.floatToIntBits((float) acc)); put16(f, 79, gain); f[81] = (byte) b81; f[82] = (byte) b82;
        return f;
    }

    static final long T0 = 1797022800L;      // 2026-12-11 21:00 UTC
    static final int GW = 0x0B10;            // LED step 11 (33.5 mA), offset A step 1 (8 uA), no saturation flag

    /** A run of sec seconds at bpm, breathing br a minute in the beat amplitude (depth 20 %), level dc, amplitude amp counts; motion seconds and a saturated record optional. */
    static List<byte[]> run(long ts0, long idx0, int run, int sec, double bpm, double br, int dc, double amp, long seed, int[] moving, int satRec, int gainSatRec) {
        Random rnd = new Random(seed);
        List<byte[]> out = new ArrayList<>();
        double ph = 0.37;
        for (int r = 0; r < sec; r++) {
            int[] s = new int[25];
            for (int k = 0; k < 25; k++) {
                double t = r + k / 25.0;
                double period = 60.0 / bpm * (1.0 + 0.03 * StrictMath.sin(2 * StrictMath.PI * br / 60.0 * t + 1.0));
                ph += (1.0 / 25.0) / period; if (ph >= 1.0) ph -= 1.0;
                double shape = ph < 0.18 ? 0.5 - 0.5 * StrictMath.cos(StrictMath.PI * ph / 0.18) : StrictMath.exp(-(ph - 0.18) / 0.25);
                double a = amp * (1.0 + 0.2 * StrictMath.sin(2 * StrictMath.PI * br / 60.0 * t));
                s[k] = (int) Math.round(dc - a * shape + rnd.nextGaussian() * 6.0);
            }
            boolean mv = false; if (moving != null) for (int m : moving) if (m == r) mv = true;
            out.add(r26(ts0 + r, idx0 + r, run, s, mv ? 0.2 : 0.01, r == gainSatRec ? GW | 0x1000 : GW, 0, mv ? 0 : 1, r == satRec ? 11 : -1));
        }
        return out;
    }

    static byte[] r18(long ts, int b107, int b109) {
        byte[] f = new byte[124]; f[8] = 47; f[9] = 18; put32(f, 15, ts); f[107] = (byte) b107; f[109] = (byte) b109; return f;
    }

    public static void main(String[] args) throws Exception {
        T.suite("PulseWaveTest");
        readers();
        stats();
        oneRun();
        runs();
        nightList();
        breathingDirect();
        words();
        golden();
        System.exit(T.done());
    }

    static void readers() {
        int[] s = new int[25]; for (int k = 0; k < 25; k++) s[k] = 100000 + 37 * k * k - 500 * k;
        byte[] f = r26(T0, 4242, 7, s, 0.0125, GW, 3, 1, -1);
        f[81] = 0x5A;
        T.ok("isR26: 88 B, 47 / 26", PulseWave.isR26(f) && !PulseWave.isR26(Arrays.copyOf(f, 87)) && !PulseWave.isR26(null));
        T.eq("ts @15", T0, PulseWave.ts(f));
        T.eq("idx @11", 4242L, PulseWave.idx(f));
        T.eq("run @21", 7, PulseWave.run(f));
        T.eq("gain word = u16 @79 (byte 81 is not part of it)", GW, PulseWave.gain(f));
        T.eq("accStepG = f32 @75", 0.0125f, (float) PulseWave.accStepG(f));
        T.eq("samples: first sample and the running sum of the 24 differences", Arrays.toString(s), Arrays.toString(PulseWave.samples(f)));
        byte[] g = r26(T0, 1, 1, s, 0.0, GW, 0, 1, 4);
        boolean[] st = PulseWave.satSteps(g);
        T.ok("satSteps: only the step into sample 5 (difference 4 = 32767)", st[5] && !st[4] && !st[6] && !st[0]);
        put16(g, 27 + 2 * 9, -32768);
        T.ok("satSteps: -32768 too", PulseWave.satSteps(g)[10]);
        T.eq("ledMa step 7", 14.0, PulseWave.ledMa(0x0700));
        T.eq("ledMa step 8", 17.5, PulseWave.ledMa(0x0800));
        T.eq("ledMa step 9", 22.0, PulseWave.ledMa(0x0900));
        T.eq("ledMa step 10", 27.5, PulseWave.ledMa(0x0A00));
        T.eq("ledMa step 11", 33.5, PulseWave.ledMa(0x0B00));
        T.ok("ledMa step 6 and 12: not decoded (NaN)", Double.isNaN(PulseWave.ledMa(0x0600)) && Double.isNaN(PulseWave.ledMa(0x0C00)));
        T.eq("ledMa reads bits 8-11 only (saturation and offsets ignored)", 33.5, PulseWave.ledMa(0xFBF0 & 0x0FFF | 0x1000));
        T.eq("osaUa = bits 4-5 x 8 uA", "0.0 8.0 16.0 24.0", PulseWave.osaUa(0x00) + " " + PulseWave.osaUa(0x10) + " " + PulseWave.osaUa(0x20) + " " + PulseWave.osaUa(0xF0));
    }

    static void stats() {
        double[] v = { 5, 1, 4, 2, 3 };
        T.eq("pctl 0.9 of 1..5 = index floor(0.9 x 4) = 3 -> 4", 4.0, PulseWave.pctl(v, 5, 0.9));
        T.eq("pctl 0.5 of 1..5 = 3", 3.0, PulseWave.pctl(v, 5, 0.5));
        T.eq("pctl 0 = the smallest", 1.0, PulseWave.pctl(v, 5, 0.0));
        T.ok("pctl of none = NaN", Double.isNaN(PulseWave.pctl(v, 0, 0.5)));
        T.eq("median odd", 3.0, PulseWave.median(v, 5));
        T.eq("median even", 2.5, PulseWave.median(new double[] { 4, 1, 3, 2 }, 4));
        { double[] v0 = PulseWave.parab(1, 3, 1); T.ok("parab: vertex of 1, 3, 1 at offset 0, value 3", v0[0] == 0.0 && v0[1] == 3.0); }
        T.eq("parab: flat = offset 0", "[0.0, 2.0]", Arrays.toString(PulseWave.parab(2, 2, 2)));
        double[] pp = PulseWave.parab(1, 3, 2);
        T.near("parab: 1, 3, 2 -> offset 1/6", 1.0 / 6.0, pp[0], 1e-12);
        T.near("parab: 1, 3, 2 -> value 3 + 1/24", 3.0 + 1.0 / 24.0, pp[1], 1e-12);
        T.eq("crossUp: 0, 10 crosses 5 at 0.5", 0.5, PulseWave.crossUp(new double[] { 0, 10 }, 0, 1, 5));
        T.ok("crossUp: none = NaN", Double.isNaN(PulseWave.crossUp(new double[] { 0, 1 }, 0, 1, 5)));
        double[] sm = PulseWave.smooth(new double[] { 0, 0, 3, 0, 0 }, 25.0);      // h = 1: a 3-point mean
        T.eq("smooth at 25 Hz = 3-point moving mean (edges shorter)", "[0.0, 1.0, 1.0, 1.0, 0.0]", Arrays.toString(sm));
    }

    static void oneRun() {
        List<byte[]> recs = run(T0, 1000, 3, 40, 72.0, 15.0, 300000, 1500.0, 7L, null, -1, -1);
        PulseWave.Run r = PulseWave.analyseRun(recs);
        T.ok("a 40-s run analyses", r != null);
        if (r == null) return;
        T.near("pulse rate 72 a minute (60 / median beat interval)", 72.0, r.hr, 1.0);
        T.ok("about one beat per 0.83 s (46-49 beats)", r.beats >= 46 && r.beats <= 49);
        T.near("breathing 15 a minute from the beat amplitude", 15.0, r.br, 1.0);
        T.ok("breathing dominance >= 0.5 and depth >= 5 %", r.brDom >= PulseWave.DOM_MIN && r.brDepth >= PulseWave.DEPTH_MIN);
        T.eq("records", 40, r.records);
        T.eq("start = first strap second", T0, r.start);
        T.eq("run number", 3, r.run);
        T.eq("gain word of the run", GW, r.gainWord);
        T.eq("LED current 33.5 mA", 33.5, r.ledMa);
        T.near("AC about the planted 1500 counts", 1500.0, r.ac, 150.0);
        T.near("AC per mA = AC / 33.5", r.ac / 33.5, r.acPerMa, 1e-9);
        T.near("AC in uA = AC x 32 / 2^19", r.ac * PulseWave.K_UA, r.acUa, 1e-12);
        T.near("level about 300000 - the mean pulse", 300000.0 - 0.4 * 1500, r.dc, 400.0);
        T.near("DC from R26 = level x K + 8 uA (offset step 1)", r.dc * PulseWave.K_UA + 8.0, r.dc26, 1e-9);
        T.ok("no R18 given: dc18 NaN, DC = dc26", Double.isNaN(r.dc18) && r.dcUa == r.dc26);
        T.near("PI = 100 AC / DC", 100.0 * r.acUa / r.dcUa, r.pi, 1e-9);
        T.ok("PI in (0, 20]", r.pi > 0 && r.pi <= 20.0);
        T.eq("strapOk = share of byte 82 = 1", 1.0, r.strapOk);
        T.ok("rise 0.02-0.5 s and width > rise", r.rise >= 0.02 && r.rise <= 0.5 && r.width > r.rise);
        T.ok("quality >= QUALITY_MIN on a clean run", r.quality >= PulseWave.QUALITY_MIN);
        T.eq("no motion: cMot 1", 1.0, r.cMot);
        T.eq("no saturation: cSat 1", 1.0, r.cSat);
        T.ok("intervals 0.3-2 s, one fewer than the beats at most", r.ibis.length >= r.beats - 2 && r.ibis.length <= r.beats - 1);
        // the R18 DC cross-check: fresh seconds only, inside the run
        List<byte[]> r18 = new ArrayList<>();
        for (int k = -2; k < 42; k++) r18.add(r18(T0 + k, k < 0 || k >= 40 ? 40 : (k % 5 == 0 ? 255 : 200), k == 7 ? -128 : 12));
        r18.add(new byte[100]);
        byte[] odd = r18(T0 + 3, 8, 12); odd[9] = 19; r18.add(odd);                       // another layout: ignored
        PulseWave.Run q = PulseWave.analyseRun(recs, r18);
        T.eq("dc18 = median of byte 107 / 8 over fresh seconds of the run (255, 109 = -128 and other layouts out)", 25.0, q.dc18);
        T.eq("DC = dc18 when there is one", 25.0, q.dcUa);
        T.near("PI on the R18 DC", 100.0 * q.acUa / 25.0, q.pi, 1e-9);
        T.eq("dcR18 of nothing = NaN", true, Double.isNaN(PulseWave.dcR18(null, 0, 1)));
        T.eq("dcR18 window: [from, to) (5 and 10 in, 15 out)", 7.5, PulseWave.dcR18(Arrays.asList(r18(10, 40, 0), r18(11, 80, 0), r18(12, 120, 0)), 10, 12));
        // the strap's own still gate
        List<byte[]> half = new ArrayList<>(recs); for (int i = 0; i < 10; i++) half.get(i)[82] = 0;
        T.eq("strapOk 0.75 with 10 of 40 at byte 82 = 0", 0.75, PulseWave.analyseRun(half).strapOk);
        for (int i = 0; i < 10; i++) half.get(i)[82] = 1;
        // gain saturation flag: no PI
        List<byte[]> gs = run(T0, 1000, 3, 40, 72.0, 15.0, 300000, 1500.0, 7L, null, -1, 5);
        PulseWave.Run g = PulseWave.analyseRun(gs);
        T.ok("a record with the saturation bits: cSat < 1", g.cSat < 1.0);
        T.ok("the gain word is the commonest one (39 of 40)", g.gainWord == GW);
    }

    static void runs() {
        List<byte[]> a = run(T0, 1000, 3, 20, 70.0, 14.0, 250000, 1200.0, 1L, null, -1, -1);
        List<byte[]> mix = new ArrayList<>(a);
        mix.add(a.get(5).clone());                                     // a duplicate
        java.util.Collections.reverse(mix);                             // any order
        List<List<byte[]>> sg = PulseWave.segments(mix);
        T.eq("segments: one piece (duplicate dropped, order restored)", 1, sg.size());
        T.eq("segments: 20 records", 20, sg.get(0).size());
        List<byte[]> gap = new ArrayList<>(a); gap.remove(10);
        T.eq("segments: a missing record splits", 2, PulseWave.segments(gap).size());
        List<byte[]> rn = new ArrayList<>(a); byte[] x = rn.get(12).clone(); put16(x, 21, 4); rn.set(12, x);
        T.eq("segments: a run number change splits (twice: into and out of it)", 3, PulseWave.segments(rn).size());
        List<byte[]> b = run(T0 + 600, 2000, 4, 20, 70.0, 14.0, 250000, 1200.0, 2L, null, -1, -1);
        List<byte[]> both = new ArrayList<>(b); both.addAll(a);
        T.eq("splitRuns: two runs", 2, PulseWave.splitRuns(both).size());
        List<byte[]> j6 = new ArrayList<>(a); for (int i = 10; i < 20; i++) { byte[] y = j6.get(i).clone(); put32(y, 15, PulseWave.ts(y) + 6); j6.set(i, y); }
        T.eq("splitRuns: a jump of 6 s splits", 2, PulseWave.splitRuns(j6).size());
        List<byte[]> j5 = new ArrayList<>(a); for (int i = 10; i < 20; i++) { byte[] y = j5.get(i).clone(); put32(y, 15, PulseWave.ts(y) + 4); j5.set(i, y); }
        T.eq("splitRuns: a jump of 5 s does not", 1, PulseWave.splitRuns(j5).size());
        T.eq("countRuns: the same rule", 3, PulseWave.countRuns(new long[] { 10, 11, 17, 18, 18 }, new int[] { 1, 1, 1, 2, 2 }, 5));
        T.eq("countRuns: none", 0, PulseWave.countRuns(new long[0], new int[0], 0));
        List<PulseWave.Run> all = PulseWave.analyseAll(both, new PulseWave.R18Source() { @Override public List<byte[]> between(long f, long t) { List<byte[]> o = new ArrayList<>(); for (long s = f; s < t; s++) o.add(r18(s, 160, 3)); return o; } });
        T.eq("analyseAll: one Run per run, oldest first", T0 + "," + (T0 + 600), all.get(0).start + "," + all.get(1).start);
        T.eq("analyseAll: the R18 source gives dc18", 20.0, all.get(0).dc18);
        T.ok("analyseRun of no R26 = null", PulseWave.analyseRun(new ArrayList<byte[]>()) == null);
        // motion and saturation
        List<byte[]> m = run(T0, 1000, 3, 30, 80.0, 16.0, 260000, 1300.0, 3L, new int[] { 4, 5, 6, 20, 21, 22 }, 15, -1);
        PulseWave.Run rm = PulseWave.analyseRun(m);
        T.near("motion: cMot = 1 - 6 / 30", 0.8, rm.cMot, 1e-12);
        T.ok("a saturated difference: that second is bad (cSat = 1 - 1 / 30)", Math.abs(rm.cSat - (1.0 - 1.0 / 30)) < 1e-12);
        T.near("still 80 a minute", 80.0, rm.hr, 1.5);
        // a 50 Hz series (R20) with no motion input: gain word 0, no LED current
        double[] v = new double[50 * 30];
        for (int i = 0; i < v.length; i++) { double t = i / 50.0, ph = (t * 66.0 / 60.0) % 1.0; v[i] = 200000 - 900 * (ph < 0.18 ? 0.5 - 0.5 * StrictMath.cos(StrictMath.PI * ph / 0.18) : StrictMath.exp(-(ph - 0.18) / 0.25)); }
        PulseWave.Run ser = PulseWave.analyseSeries(v, 50.0, 0.0);
        T.near("analyseSeries: 66 a minute at 50 Hz", 66.0, ser.hr, 0.5);
        T.ok("analyseSeries: gain 0 = no LED current, no PI", Double.isNaN(ser.ledMa) && Double.isNaN(ser.pi));
        v[100] = PulseWave.FULL_SCALE;
        T.near("analyseSeries: one sample on the rail = one bad second of 30", 1.0 - 1.0 / 30, PulseWave.analyseSeries(v, 50.0, 0.0).cSat, 1e-12);
    }

    static void nightList() {
        List<PulseWave.Run> rs = new ArrayList<>();
        double[] amps = { 1500, 1200, 1800, 900 };
        for (int i = 0; i < 4; i++) rs.add(PulseWave.analyseRun(run(T0 + 3600L * (3 - i), 1000 + 100 * i, 10 + i, 40, 60.0 + 4 * i, 15.0, 300000, amps[i], 10L + i, null, -1, -1)));
        PulseWave.Run low = new PulseWave.Run(); low.quality = PulseWave.QUALITY_MIN - 1; low.start = T0; rs.add(low); rs.add(null);
        List<PulseWave.Snapshot> sn = PulseWave.night(rs);
        T.eq("night: one snapshot per run with quality >= 50 (the low one and null out)", 4, sn.size());
        boolean order = true; for (int i = 1; i < sn.size(); i++) order &= sn.get(i).time > sn.get(i - 1).time;
        T.ok("night: oldest first", order);
        double[] apm = new double[4]; for (int i = 0; i < 4; i++) apm[i] = rs.get(i).acPerMa;
        double ms = PulseWave.median(apm, 4);
        for (PulseWave.Snapshot s : sn) {
            PulseWave.Run r = null; for (int i = 0; i < 4; i++) if (rs.get(i).start == s.time) r = rs.get(i);
            T.near("night: strength = 100 x AC per mA / the night's median (" + s.time + ")", 100.0 * r.acPerMa / ms, s.strengthPct, 1e-9);
            T.eq("night: hr / br / quality / pi copied", r.hr + "/" + r.br + "/" + r.quality + "/" + r.pi, s.hr + "/" + s.br + "/" + s.quality + "/" + s.pi);
        }
        double[] pis = new double[4]; for (int i = 0; i < 4; i++) pis[i] = rs.get(i).pi;
        double mp = PulseWave.median(pis, 4);
        T.near("night: PI share = 100 x PI / the night's median PI (3 or more PIs)", 100.0 * sn.get(0).pi / mp, sn.get(0).piPct, 1e-9);
        List<PulseWave.Snapshot> two = PulseWave.night(rs.subList(0, 2));
        T.ok("night: under 3 PIs = no PI share", Double.isNaN(two.get(0).piPct) && !Double.isNaN(two.get(0).strengthPct));
    }

    /** Beat times at 60 a minute for 40 s with beat amplitudes 1 + depth x sin(2 pi f t) (+ jitter). */
    static double[][] beatsAmp(double perMin, double depth, double jitter, long seed) {
        Random rnd = new Random(seed); int n = 40; double[] t = new double[n], a = new double[n];
        for (int i = 0; i < n; i++) { t[i] = i * 1.0; a[i] = 1000.0 * (1.0 + depth * StrictMath.sin(2 * StrictMath.PI * perMin / 60.0 * t[i])) * (1.0 + jitter * rnd.nextGaussian()); }
        return new double[][] { t, a };
    }

    static void breathingDirect() {
        double[][] b15 = beatsAmp(15.0, 0.2, 0.0, 1L);
        double[] r15 = PulseWave.breathing(b15[0], b15[1], 60.0);
        T.near("breathing(): 15 a minute planted -> 15", 15.0, r15[0], 0.5);
        double[][] b5 = beatsAmp(4.0, 0.3, 0.0, 2L);
        T.ok("breathing(): a 4-a-minute swing peaks at the band's first bin (6 a minute): no rate", Double.isNaN(PulseWave.breathing(b5[0], b5[1], 60.0)[0]));
        double[][] bj = beatsAmp(15.0, 0.0, 0.15, 3L);
        double[] rj = PulseWave.breathing(bj[0], bj[1], 60.0);
        T.ok("breathing(): 15 % jitter and no breathing: no rate (dominance " + rj[1] + ", depth " + rj[2] + ")", Double.isNaN(rj[0]));
        double[][] bs = beatsAmp(15.0, 0.02, 0.0, 4L);
        double[] rs = PulseWave.breathing(bs[0], bs[1], 60.0);
        T.ok("breathing(): a 2 % swing is under DEPTH_MIN 5 %: no rate, depth reported", Double.isNaN(rs[0]) && rs[2] < PulseWave.DEPTH_MIN && rs[2] > 0);
        T.ok("breathing(): under 10 beats -> NaN x 3", Double.isNaN(PulseWave.breathing(new double[] { 0, 1, 2 }, new double[] { 1, 2, 3 }, 60.0)[1]));
        T.ok("breathing(): no heart rate -> NaN", Double.isNaN(PulseWave.breathing(b15[0], b15[1], Double.NaN)[0]));
        double[][] b25 = beatsAmp(25.0, 0.2, 0.0, 5L);
        T.ok("breathing(): 25 a minute is over 0.45 x a 50-a-minute pulse (band cut at 22.5): no rate", Double.isNaN(PulseWave.breathing(b25[0], b25[1], 50.0)[0]));
        PulseWave.Run e = new PulseWave.Run();
        T.eq("Run defaults: start -1, run -1, no intervals, no beats", "-1 -1 0 0", e.start + " " + e.run + " " + e.ibis.length + " " + e.beatList.size());
        T.ok("Run defaults: AC / DC in uA NaN", Double.isNaN(e.acUa) && Double.isNaN(e.dc26) && Double.isNaN(e.dc18) && Double.isNaN(e.dcUa) && Double.isNaN(e.strapOk));
    }

    static void words() {
        TimeZone utc = TimeZone.getTimeZone("UTC");
        T.eq("countLine", "pulse-wave snapshots stored: 3, last at 21:00", PulseWave.countLine(3, T0, utc));
        T.eq("countLine 3 h 59 min later", "pulse-wave snapshots stored: 12, last at 00:59", PulseWave.countLine(12, T0 + 3 * 3600 + 59 * 60, utc));
        T.eq("countLine none", "pulse-wave snapshots stored: 0", PulseWave.countLine(0, T0, utc));
        T.eq("countLine no time", "pulse-wave snapshots stored: 0", PulseWave.countLine(5, 0, utc));
        T.eq("csv header columns = row columns", PulseWave.csvHeader().split(",").length, PulseWave.csvRow(new PulseWave.Run()).split(",", -1).length);
        T.eq("csv row of an empty run (NaN fields empty, zeros as numbers)", "-1,-1,0,0,0.0,0,,0,0.0,0,0.0,,0,,,0.00,0,0,0.0,0.00,0.0", PulseWave.csvRow(new PulseWave.Run()));
    }

    // ------------------------------------------------------------------ golden: every Run field on three fixed runs (166f58f = 0.147.0, PulseWave unchanged)
    static List<Field> fields(Class<?> c) {
        List<Field> fs = new ArrayList<>();
        for (Field f : c.getDeclaredFields()) if (!Modifier.isStatic(f.getModifiers()) && !f.isSynthetic()) { f.setAccessible(true); fs.add(f); }
        fs.sort(new Comparator<Field>() { @Override public int compare(Field a, Field b) { return a.getName().compareTo(b.getName()); } });
        return fs;
    }

    static String dumpRun(String k, PulseWave.Run r) throws Exception {
        StringBuilder b = new StringBuilder();
        for (Field f : fields(PulseWave.Run.class)) {
            Object v = f.get(r);
            String s;
            if (v instanceof double[]) s = Arrays.toString((double[]) v);
            else if (v instanceof List) {
                StringBuilder lb = new StringBuilder();
                for (Object o : (List<?>) v) { PulseWave.Beat x = (PulseWave.Beat) o; lb.append(x.t).append(' ').append(x.tFoot).append(' ').append(x.tPeak).append(' ').append(x.ac).append(' ').append(x.rise).append(' ').append(x.width).append(' ').append(x.ok).append(';'); }
                s = "n " + ((List<?>) v).size() + " sha " + UpdateCheckTest.sha(lb.toString().getBytes(StandardCharsets.UTF_8)).substring(0, 16);
            } else s = String.valueOf(v);
            if (v instanceof double[] && ((double[]) v).length > 8) s = "n " + ((double[]) v).length + " sha " + UpdateCheckTest.sha(s.getBytes(StandardCharsets.UTF_8)).substring(0, 16);
            b.append(k).append('.').append(f.getName()).append(" = ").append(s).append('\n');
        }
        b.append(k).append(".csv = ").append(PulseWave.csvRow(r)).append('\n');
        return b.toString();
    }

    static String dump() throws Exception {
        StringBuilder b = new StringBuilder();
        b.append(dumpRun("A", PulseWave.analyseRun(run(T0, 1000, 3, 40, 72.0, 15.0, 300000, 1500.0, 7L, null, -1, -1))));
        List<byte[]> r18 = new ArrayList<>(); for (int k = 0; k < 30; k++) r18.add(r18(T0 + 5000 + k, 150 + k, 12));
        b.append(dumpRun("B", PulseWave.analyseRun(run(T0 + 5000, 3000, 9, 30, 55.0, 12.0, 180000, 800.0, 21L, new int[] { 3, 4, 17 }, 12, 25), r18)));
        b.append(dumpRun("C", PulseWave.analyseRun(run(T0 + 9000, 7000, 2, 25, 95.0, 20.0, 400000, 2500.0, 33L, null, 8, -1))));
        return b.toString();
    }

    /** SHA-256 of dump() on the 166f58f classes (PulseWave, unchanged in 0.147.0). */
    static final String GOLDEN_SHA = "a7a42b1e91baaac806d4a8c4d22df0d733cd5e638c29921305effc6d447709a0";

    static void golden() throws Exception {
        String d = dump();
        if (System.getProperty("pulsegolden.print") != null) System.out.print(d);
        T.eq("golden: every Run field on runs A / B / C (SHA-256 of the dump; -Dpulsegolden.print=1 prints it)", GOLDEN_SHA, UpdateCheckTest.sha(d.getBytes(StandardCharsets.UTF_8)));
    }
}
