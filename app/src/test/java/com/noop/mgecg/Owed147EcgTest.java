package com.noop.mgecg;

// FILE VERSION 0.147.0 (19 Dec 2026): (TESTS-2) NEW. Tests owed after the 0.147.0 fix round for the strap's ECG verdict side (fixD_REPORT 'tests still owed' FIX-B, audit_tests 3.1 items 1 /
//   3 / 11, section 5 items 3-5 / 11): StrapVerdict.category at HR 50 / 51 / 99 / 100 / 150 / 151 / 200 / 201 for codes 1 / 3 / 4 / 5 (and 0 / 2 / 6 / 7), every reason bit, label147 /
//   display147 ('High heart rate (readable)' iff code 5 and the HR byte in 100-200), describe; StrapBeatCheck parse118 / parse119 with every field distinct, the Ev118 end state and
//   placeholder predicates, measure() over the 118 window [max(B, 6100), 30289) ms (the 10-sample slack, the window end, B / 2 without the lead-on clock, WINDOW_S 29.1, B under
//   120,000 ms, the first 30-s window, ourN1, the amplitude stats and the SNR guard), the E / ours ratio only from a real E, the check rows at their thresholds; StrapTrust's strap-HRV row
//   (released / less reliable / result 2 / stopped / failed / no B / not released with the A + 31 rule and D119); an EarlyCue golden on 3 synthetic signals x 3 progress starts with the
//   exact progress rule floor(100 n / 30) (P8). Synthetic data only (SynthEcg frames from the repository's own template; no reading of a person).

// FILE VERSION 0.148.0 (21 Dec 2026): (C) renewed on purpose: the strap's display labels are the IFU-aligned words of StrapWords.label (0.148.0 C); label147 / display147 / category() and their own checks unchanged.      // (after the earlier headers: an older suite checks the file starts with its own)
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

public final class Owed147EcgTest {
    private Owed147EcgTest() {}

    static void le(byte[] b, int o, long v, int n) { for (int i = 0; i < n; i++) b[o + i] = (byte) (v >>> (8 * i)); }

    public static void main(String[] a) throws Exception {
        T.suite("Owed147EcgTest");
        verdict();
        parse();
        measure();
        textRows();
        trustHrv();
        earlyCue();
        System.exit(T.done());
    }

    static String cat(int code, int... hr) { StringBuilder b = new StringBuilder(); for (int h : hr) b.append(b.length() > 0 ? "|" : "").append(StrapVerdict.category(code, h)); return b.toString(); }
    static String lab(int code, int... hr) { StringBuilder b = new StringBuilder(); for (int h : hr) b.append(b.length() > 0 ? "|" : "").append(StrapVerdict.label147(code, h)); return b.toString(); }

    static void verdict() {
        int[] H = { 50, 51, 99, 100, 150, 151, 200, 201 };
        T.eq("category code 1 at 50 / 51 / 99 / 100 / 150 / 151 / 200 / 201", "Unreadable|Sinus rhythm|Sinus rhythm|Unreadable|Unreadable|Unreadable|Unreadable|Unreadable", cat(1, H));
        T.eq("category code 3", "Low heart rate|Unreadable|Unreadable|Unreadable|Unreadable|Unreadable|Unreadable|Unreadable", cat(3, H));
        T.eq("category code 3 at 0 / 1 / 49", "Low heart rate|Low heart rate|Low heart rate", cat(3, 0, 1, 49));
        T.eq("category code 4", "Unreadable|Possible AFib|Possible AFib|AFib with high heart rate|AFib with high heart rate|High heart rate|High heart rate|Unreadable", cat(4, H));
        T.eq("category code 5", "Unreadable|Unreadable|Unreadable|High heart rate, no AFib detected|High heart rate, no AFib detected|High heart rate|High heart rate|Unreadable", cat(5, H));
        T.eq("category code 6 at any rate: Inconclusive", "Inconclusive|Inconclusive|Inconclusive", cat(6, 0, 70, 250));
        T.eq("category codes 0 / 2 / 7 / -1: Unreadable", "Unreadable|Unreadable|Unreadable|Unreadable", StrapVerdict.category(0, 70) + "|" + StrapVerdict.category(2, 70) + "|" + StrapVerdict.category(7, 70) + "|" + StrapVerdict.category(-1, 70));
        T.eq("label147 code 5: 'High heart rate (readable)' iff the HR byte is 100-200", "Unreadable|Unreadable|Unreadable|High heart rate (readable)|High heart rate (readable)|High heart rate (readable)|High heart rate (readable)|Unreadable", lab(5, H));
        T.eq("label147 code 4 keeps its own words", "Unreadable|Possible AFib|Possible AFib|AFib with high heart rate|AFib with high heart rate|High heart rate|High heart rate|Unreadable", lab(4, H));
        T.eq("label147 codes 1 / 3 / 6 = category", StrapVerdict.category(1, 70) + "|" + StrapVerdict.category(3, 40) + "|" + StrapVerdict.category(6, 70), StrapVerdict.label147(1, 70) + "|" + StrapVerdict.label147(3, 40) + "|" + StrapVerdict.label147(6, 70));
        T.ok("display147 maps only the code-5 key", StrapVerdict.display147("High heart rate, no AFib detected").equals(StrapVerdict.HIGH_READABLE) && StrapVerdict.display147("High heart rate").equals("High heart rate") && StrapVerdict.display147("Sinus rhythm").equals("Sinus rhythm") && StrapVerdict.display147(null) == null);
        T.eq("reasons: each bit alone", "low amplitude|significant noise|unstable signal|not enough data", StrapVerdict.reasons(1) + "|" + StrapVerdict.reasons(2) + "|" + StrapVerdict.reasons(4) + "|" + StrapVerdict.reasons(8));
        T.eq("reasons: all four, in order", "low amplitude, significant noise, unstable signal, not enough data", StrapVerdict.reasons(15));
        T.eq("reasons: 0 -> none", "", StrapVerdict.reasons(0));
        T.eq("reasons: other bits", "other bits 0x10|significant noise, other bits 0x30|low amplitude, not enough data, other bits 0x80", StrapVerdict.reasons(16) + "|" + StrapVerdict.reasons(0x32) + "|" + StrapVerdict.reasons(0x89));
        T.eq("reasons: 6 = noise + unstable", "significant noise, unstable signal", StrapVerdict.reasons(6));
        T.eq("describe: label, code and HR", "Sinus rhythm (strap code 1, heart rate 64)", StrapVerdict.describe(1, 64, 0));
        T.eq("describe: result 2 with reasons", "Unreadable (strap code 2, heart rate 0); reasons: low amplitude, not enough data", StrapVerdict.describe(2, 0, 9));
        // was: T.eq("describe: result 5 at 120 shows the display label", "High heart rate (readable) (strap code 5, heart rate 120)", StrapVerdict.describe(5, 120, 0));      // 0.148.0 C (was)
        T.eq("describe: result 5 at 120 shows the display label (0.148.0 C: StrapWords.label)", "High heart rate, AFib not detected (strap code 5, heart rate 120)", StrapVerdict.describe(5, 120, 0));      // 0.148.0 C
        T.ok("describe with our HR: more than 5 bpm off adds the line; 5 bpm does not; code 0 never", StrapVerdict.describe(1, 70, 0, 76).endsWith("; strap HR byte 70 vs ECG 76 bpm") && StrapVerdict.describe(1, 70, 0, 75).equals(StrapVerdict.describe(1, 70, 0))
                && StrapVerdict.describe(0, 70, 0, 30).equals(StrapVerdict.describe(0, 70, 0)));
    }

    /** A 40-byte event 118 inner with every field distinct. */
    static byte[] e118(int b1, int prog, int secs, long A, long B, int C, int D, int E, long N, long n1, long n2, int end) {
        byte[] in = new byte[40]; in[0] = 2; in[1] = (byte) b1; in[2] = (byte) prog; in[3] = (byte) secs;
        le(in, 5, A, 4); le(in, 9, B, 4); le(in, 13, C, 2); le(in, 15, D, 2); le(in, 17, E, 2); le(in, 19, N, 4); le(in, 23, n1, 4); le(in, 27, n2, 4); in[39] = (byte) end; return in;
    }

    static void parse() {
        StrapBeatCheck.Ev118 e = StrapBeatCheck.parse118(1797000000L, e118(1, 73, 22, 0x01020304L, 0x0A0B0C0DL, 0x0506, 0x0708, 0x090A, 0x11121314L, 0x21222324L, 0x31323334L, 2));
        T.ok("parse118: A u32 @5, B u32 @9 (every byte)", e.a == 0x01020304L && e.b == 0x0A0B0C0DL);
        T.ok("parse118: C u16 @13, D u16 @15, E u16 @17", e.c == 0x0506 && e.d == 0x0708 && e.e == 0x090A);
        T.ok("parse118: N u32 @19, n1 u32 @23, n2 u32 @27", e.n == 0x11121314L && e.n1 == 0x21222324L && e.n2 == 0x31323334L);
        T.ok("parse118: b1 @1, seconds @3, end @39, ts", e.b1 == 1 && e.secs == 22 && e.end == 2 && e.ts == 1797000000L && !e.noBeats);
        StrapBeatCheck.Ev118 hi = StrapBeatCheck.parse118(1L, e118(0, 0, 200, 0xF0000000L, 0xF1000000L, 0xFFFE, 0x8001, 0xC000, 0xF2000000L, 1, 1, 0xFF));
        T.ok("parse118: high bits stay unsigned (A / B / N over 2^31, C / D / E over 32,767, seconds 200, end 255)", hi.a == 0xF0000000L && hi.b == 0xF1000000L && hi.n == 0xF2000000L && hi.c == 0xFFFE && hi.d == 0x8001 && hi.e == 0xC000 && hi.secs == 200 && hi.end == 255);
        T.ok("parse118: shorter than 31 bytes or byte 0 != 2 -> null", StrapBeatCheck.parse118(1L, new byte[30]) == null && StrapBeatCheck.parse118(1L, null) == null && StrapBeatCheck.parse118(1L, java.util.Arrays.copyOf(e118(0, 0, 0, 1, 1, 1, 1, 1, 1, 1, 1, 2), 30)) == null);
        byte[] w = e118(0, 0, 0, 1, 1, 1, 1, 1, 1, 1, 1, 2); w[0] = 1;
        T.ok("parse118: byte 0 = 1 -> null", StrapBeatCheck.parse118(1L, w) == null);
        StrapBeatCheck.Ev118 s31 = StrapBeatCheck.parse118(1L, java.util.Arrays.copyOf(e118(0, 0, 0, 1, 2, 3, 4, 5, 6, 7, 8, 0), 31));
        T.ok("parse118: a 31-byte older payload: parsed, end unknown (-1) = complete", s31 != null && s31.end == -1 && s31.done() && s31.n2 == 8);
        StrapBeatCheck.Ev118 s39 = StrapBeatCheck.parse118(1L, java.util.Arrays.copyOf(e118(0, 0, 0, 1, 2, 3, 4, 5, 6, 7, 8, 0), 39));
        T.ok("parse118: 39 bytes -> no end byte (-1); 40 -> byte 39 read", s39.end == -1 && StrapBeatCheck.parse118(1L, e118(0, 0, 0, 1, 2, 3, 4, 5, 6, 7, 8, 3)).end == 3);
        T.ok("noBeats: A and B both FFFFFFFF; one alone is not", StrapBeatCheck.parse118(1L, e118(0, 0, 0, 0xFFFFFFFFL, 0xFFFFFFFFL, 1, 1, 1, 0, 0, 0, 3)).noBeats && !StrapBeatCheck.parse118(1L, e118(0, 0, 0, 0xFFFFFFFFL, 6624, 1, 1, 1, 0, 0, 0, 0)).noBeats
                && !StrapBeatCheck.parse118(1L, e118(0, 0, 0, 7400, 0xFFFFFFFFL, 1, 1, 1, 0, 0, 0, 2)).noBeats);
        // parse119: n u32 @1, n1 u32 @5, n2 u32 @9, q0-q3 f32 @21 / 25 / 29 / 33
        byte[] q = new byte[40]; q[0] = 1; le(q, 1, 0x01020304L, 4); le(q, 5, 0x05060708L, 4); le(q, 9, 0x090A0B0CL, 4);
        float[] qs = { 10.5f, 20.25f, 30.125f, 39.125f }; for (int i = 0; i < 4; i++) le(q, 21 + 4 * i, Float.floatToIntBits(qs[i]) & 0xFFFFFFFFL, 4);
        StrapBeatCheck.Ev119 p = StrapBeatCheck.parse119(1797000001L, q);
        T.ok("parse119: n / n1 / n2 and the four quality shares", p.n == 0x01020304L && p.n1 == 0x05060708L && p.n2 == 0x090A0B0CL && p.q0 == 10.5 && p.q1 == 20.25 && p.q2 == 30.125 && p.q3 == 39.125 && p.ts == 1797000001L);
        T.ok("parse119: 37 bytes parsed, 36 -> null, byte 0 != 1 -> null", StrapBeatCheck.parse119(1L, java.util.Arrays.copyOf(q, 37)) != null && StrapBeatCheck.parse119(1L, java.util.Arrays.copyOf(q, 36)) == null && StrapBeatCheck.parse119(1L, e118(0, 0, 0, 1, 1, 1, 1, 1, 1, 1, 1, 2)) == null);
        // the end state and the placeholders
        StrapBeatCheck.Ev118 x = new StrapBeatCheck.Ev118();
        x.end = 2; boolean d2 = x.done(); x.end = -1; boolean dm = x.done(); x.end = 0; boolean st0 = x.stopped() && !x.done() && !x.failed(); x.end = 3; boolean f3 = x.failed() && !x.done() && !x.stopped(); x.end = 1; boolean e1 = !x.done() && !x.stopped() && !x.failed() && x.endText().isEmpty();
        T.ok("Ev118: done for end 2 or unknown; stopped 0; failed 3; end 1 is none of them", d2 && dm && st0 && f3 && e1);
        int[] sent = { 0x7FFF, 0x8000, 0xFFFF }; boolean allS = true; for (int v : sent) { x.e = v; allS &= x.sentinelE(); }
        x.e = 0x7FFE; boolean n1 = !x.sentinelE(); x.e = 0x8001; boolean n2 = !x.sentinelE(); x.e = 0xFFFE; boolean n3 = !x.sentinelE();
        T.ok("sentinelE: 0x7FFF / 0x8000 / 0xFFFF only (0x7FFE / 0x8001 / 0xFFFE are values)", allS && n1 && n2 && n3);
        StrapBeatCheck.Ev118 ok = StrapBeatCheck.parse118(1L, e118(0, 100, 30, 7400, 6624, 850, 950, 900, 31, 30, 29, 2));
        T.ok("ampOk: complete, beats, a real E > 0, N > 0", ok.ampOk());
        ok.e = 0; boolean z1 = !ok.ampOk(); ok.e = 900; ok.n = 0; boolean z2 = !ok.ampOk(); ok.n = 31; ok.end = 0; boolean z3 = !ok.ampOk(); ok.end = 2; ok.noBeats = true; boolean z4 = !ok.ampOk(); ok.noBeats = false; ok.e = 0x8000; boolean z5 = !ok.ampOk();
        T.ok("ampOk: false with E 0, N 0, a stopped window, no beats, or a placeholder E", z1 && z2 && z3 && z4 && z5);
        StrapBeatCheck.Ev118 sp = StrapBeatCheck.parse118(1L, e118(1, 73, 22, 0xFFFFFFFFL, 6624, 58, 176, 0x8000, 0, 0, 0, 0));
        T.eq("endText: stopped after its seconds", "stopped after 22 s of its 30-s window, before it finished (no beat count or amplitude)", sp.endText());
        sp.secs = -1; T.ok("endText: unknown seconds read 0", sp.endText().startsWith("stopped after 0 s "));
        sp.end = 3; T.eq("endText: failed", "failed: no contact run long enough to start its window (no beat count or amplitude)", sp.endText());
        T.ok("WINDOW_S 29.1, FS 500, ANCHOR 0", StrapBeatCheck.WINDOW_S == 29.1 && StrapBeatCheck.FS == 500 && StrapBeatCheck.ANCHOR_SAMPLES == 0);
    }

    /** A 60-record strip (500 samples each, contact from the first sample: record i holds stream samples i x 500 ..): a QRS-like spike at each beat index given (height h, or 1.5 h for 'big'). */
    static EcgR16Analyzer.Strip strip(int[] beats, int big) {
        int recs = 60, fs = 500; EcgR16Analyzer.Strip s = new EcgR16Analyzer.Strip();
        double[] x = new double[recs * fs];
        for (int b : beats) { double h = b == big ? 1200.0 : 800.0; for (int i = -6; i <= 6; i++) if (b + i >= 0 && b + i < x.length) x[b + i] += h * (1 - Math.abs(i) / 7.0); if (b + 10 < x.length) x[b + 10] -= 200.0 * h / 800.0; }
        s.rawUv = x; s.beats = beats; s.mv = new double[x.length]; s.firstSampleIdx = 0;
        s.recStream0 = new int[recs]; s.recCount = new int[recs]; s.recQ = new int[recs];
        for (int i = 0; i < recs; i++) { s.recStream0[i] = i * fs; s.recCount[i] = fs; s.recQ[i] = i >= 3 ? 3 : 0; }
        return s;
    }
    static int[] everySecond() { int[] b = new int[60]; for (int k = 0; k < 60; k++) b[k] = k * 500 + 250; return b; }
    static StrapBeatCheck.Result res(long B, boolean win, boolean winOk) {
        StrapBeatCheck.Result r = new StrapBeatCheck.Result(); r.e118 = StrapBeatCheck.parse118(1L, e118(0, 100, 30, B + 800, B, 850, 950, 900, 31, 30, 29, 2));
        if (win) { r.win = new StrapDecode.Win(); r.win.c = 1; r.win.ok = winOk; r.win.n1 = 17; }
        return r;
    }

    static void measure() {
        EcgR16Analyzer.Strip s = strip(everySecond(), -1);
        // the 118 window on the lead-on clock (c = 1): [max(B, 6100), 30289) ms = stream samples [round((max(B, 6100) - 541) / 2), round((30289 - 541) / 2) = 14874)
        StrapBeatCheck.Result r = res(5000, true, false); StrapBeatCheck.measure(r, s);
        T.ok("B 5000 (< 6100): the 118 window from 6100 ms (sample 2780) to 30289 ms (14874): beats 3250 .. 14750 = 24", r.window118 && r.windowFromB && r.beats == 24);
        StrapBeatCheck.Result r8 = res(8000, true, false); StrapBeatCheck.measure(r8, s);
        T.ok("B 8000: from B (sample 3730): 23 beats", r8.window118 && r8.beats == 23);
        T.ok("ourN1 only from a usable window (win.ok): 17; else -1", r8.ourN1 == -1 && measured(res(8000, true, true), s).ourN1 == 17);
        // the 10-sample slack before w0 and the open end at w1: beats placed at the edges
        int w0 = (int) Math.round((8000 - 541) / 2.0), w1 = (int) Math.round((30289 - 541) / 2.0);
        T.eq("fixture: w0 3730 / w1 14874", "3730/14874", w0 + "/" + w1);
        int[] edge = { 1000, w0 - 11, w0 - 10, 6000, 9000, w1 - 1, w1, 20000 };
        StrapBeatCheck.Result re = res(8000, true, false); StrapBeatCheck.measure(re, strip(edge, -1));
        T.eq("beats at w0 - 11 (out), w0 - 10 (in: 10-sample slack), w1 - 1 (in), w1 (out) and others: 4 counted", 4, re.beats);
        // no lead-on clock: w0 = first sample + B / 2, w1 = w0 + 29.1 s
        StrapBeatCheck.Result rn = res(5000, false, false); StrapBeatCheck.measure(rn, s);
        T.ok("no lead-on clock: B 5000 -> samples 2500 .. 2500 + 14550: beats 2750 .. 16750 = 29 (WINDOW_S 29.1)", rn.windowFromB && !rn.window118 && rn.beats == 29);
        EcgR16Analyzer.Strip s2 = strip(everySecond(), -1); s2.firstSampleIdx = 1000;
        StrapBeatCheck.Result rf = res(5000, false, false); StrapBeatCheck.measure(rf, s2);
        T.eq("no lead-on clock, first sample at 1000: samples 3500 .. 18050 -> 29 beats from 3750", 29, rf.beats);
        StrapBeatCheck.Result rc0 = res(5000, true, false); rc0.win.c = 0; StrapBeatCheck.measure(rc0, s);
        T.ok("a window with c 0 = no lead-on clock: the B / 2 window", !rc0.window118 && rc0.beats == 29);
        // B at or past 120,000 ms: not a window from B; the first 30-s window from the first quality > 0 record (3: samples 1500 .. 16500)
        StrapBeatCheck.Result rb = res(120000, false, false); StrapBeatCheck.measure(rb, s);
        T.ok("B 120,000 ms: not from B; the first 30 records from record 3: 30 beats", !rb.windowFromB && rb.windowFirst30 && rb.beats == 30);
        StrapBeatCheck.Result rb1 = res(119999, false, false); StrapBeatCheck.measure(rb1, s);
        T.ok("B 119,999 ms: from B (past the strip: no beats)", rb1.windowFromB && rb1.beats == 0);
        StrapBeatCheck.Result r0 = new StrapBeatCheck.Result(); StrapBeatCheck.measure(r0, s);
        T.ok("no event 118: the whole reading (60 beats)", !r0.windowFromB && !r0.windowFirst30 && !r0.window118 && r0.beats == 60);
        // amplitude statistics: one beat 1.5 x the others
        int[] bb = everySecond(); EcgR16Analyzer.Strip sb = strip(bb, bb[10]);
        StrapBeatCheck.Result ra = new StrapBeatCheck.Result(); StrapBeatCheck.measure(ra, sb);
        T.ok("amplitudes: min = median within 0.2 % (59 equal beats; " + ra.ourMinUv + " / " + ra.ourMedianUv + " / " + ra.ourMaxUv + "), max 1.5 x (" + String.format(Locale.UK, "%.3f", ra.maxRatio) + ")", Math.abs(ra.ourMinUv - ra.ourMedianUv) < 0.002 * ra.ourMedianUv && Math.abs(ra.maxRatio - 1.5) < 0.005 && Math.abs(ra.ourMaxUv / ra.ourMedianUv - ra.maxRatio) < 1e-12);
        T.ok("template share 1.0 (every beat the same shape), SNR finite", Math.abs(ra.templateShare - 1.0) < 1e-12 && !Double.isNaN(ra.snrDb) && !Double.isInfinite(ra.snrDb));
        StrapBeatCheck.Result r2 = new StrapBeatCheck.Result(); StrapBeatCheck.measure(r2, strip(new int[] { 5250, 9250 }, -1));
        T.ok("2 beats: no amplitude stats (3 needed)", r2.beats == 2 && Double.isNaN(r2.ourMedianUv) && Double.isNaN(r2.maxRatio) && Double.isNaN(r2.templateShare));
        StrapBeatCheck.Result r3 = new StrapBeatCheck.Result(); StrapBeatCheck.measure(r3, strip(new int[] { 5250, 9250, 13250 }, -1));
        T.ok("3 beats: stats", r3.beats == 3 && !Double.isNaN(r3.ourMedianUv) && !Double.isNaN(r3.templateShare));
        StrapBeatCheck.Result rs = res(8000, true, false); EcgR16Analyzer.Strip ss = strip(everySecond(), -1); ss.rawUv = new double[ss.rawUv.length]; StrapBeatCheck.measure(rs, ss);
        T.ok("SNR guard: a flat signal (no 40-100 Hz power) gives no SNR", Double.isNaN(rs.snrDb));
        EcgR16Analyzer.Strip sh = strip(everySecond(), -1); sh.rawUv = java.util.Arrays.copyOf(sh.rawUv, 499); sh.beats = new int[] { 250 };
        StrapBeatCheck.Result rsh = new StrapBeatCheck.Result(); StrapBeatCheck.measure(rsh, sh);
        T.ok("under one second of samples: nothing measured", rsh.beats == 0 && Double.isNaN(rsh.snrDb));
        // golden of our measures on the synthetic strip (written by these classes; a filter, window or amplitude change moves them)
        StrapBeatCheck.Result g = new StrapBeatCheck.Result(); StrapBeatCheck.measure(g, s);
        T.near("golden: our median amplitude, whole reading", 827.3886919069222, g.ourMedianUv, 1e-6);
        T.near("golden: min / max", 827.2219172191303, g.ourMinUv, 1e-6); T.near("golden: max", 827.5423703551946, g.ourMaxUv, 1e-6);
        T.near("golden: SNR (5-25 Hz over 40-100 Hz, notched), whole reading", 13.059542799411021, g.snrDb, 1e-9);
        StrapBeatCheck.Result g8 = res(8000, true, false); StrapBeatCheck.measure(g8, s);
        T.near("golden: SNR over the 118 window", 13.05471063846115, g8.snrDb, 1e-9);
        int[] sm = everySecond(); EcgR16Analyzer.Strip ssm = strip(sm, -1); for (int i = -6; i <= 6; i++) ssm.rawUv[sm[20] + i] *= 0.5; ssm.rawUv[sm[20] + 10] *= 0.5;
        StrapBeatCheck.Result rm = new StrapBeatCheck.Result(); StrapBeatCheck.measure(rm, ssm);
        T.ok("min: one beat at half height -> ourMinUv about half the median (the smallest, not the second smallest)", Math.abs(rm.ourMinUv / rm.ourMedianUv - 0.5) < 0.005);
        // the dominant-template threshold 0.9: each beat with its own small bump (5 positions in turn) correlates about 0.955 with the median beat at 0.3 x, about 0.89 at 0.5 x
        T.ok("template share: correlation about 0.955 -> every beat counts (1.0); about 0.89 -> none (0.0)", Math.abs(bumped(0.3).templateShare - 1.0) < 1e-12 && bumped(0.5).templateShare == 0.0);
        // exactly one second of samples is enough (n = 500, a run of 500 is filtered)
        EcgR16Analyzer.Strip s500 = strip(everySecond(), -1); s500.rawUv = java.util.Arrays.copyOf(s500.rawUv, 500); s500.beats = new int[] { 250 };
        StrapBeatCheck.Result r500 = new StrapBeatCheck.Result(); StrapBeatCheck.measure(r500, s500);
        T.eq("exactly 500 samples: measured (1 beat)", 1, r500.beats);
        EcgR16Analyzer.Strip sn = strip(everySecond(), -1); sn.beats = new int[0];
        StrapBeatCheck.Result rnb = new StrapBeatCheck.Result(); StrapBeatCheck.measure(rnb, sn);
        T.ok("no beats: nothing measured (no SNR either)", rnb.beats == 0 && Double.isNaN(rnb.snrDb));
        // the lead-on clock with no window end in the records (a short strip): B on its clock, to B + 29.1 s
        EcgR16Analyzer.Strip s20 = strip(java.util.Arrays.copyOf(everySecond(), 20), -1); s20.rawUv = java.util.Arrays.copyOf(s20.rawUv, 10000);
        s20.recStream0 = java.util.Arrays.copyOf(s20.recStream0, 20); s20.recCount = java.util.Arrays.copyOf(s20.recCount, 20); s20.recQ = java.util.Arrays.copyOf(s20.recQ, 20);
        StrapBeatCheck.Result r20 = res(8000, true, false); StrapBeatCheck.measure(r20, s20);
        T.ok("short strip (no 30289 ms in it): B on the lead-on clock (sample 3730) to the strip end: 13 beats, not the 118 window", !r20.window118 && r20.windowFromB && r20.beats == 13);
        StrapBeatCheck.Result r20n = res(8000, false, false); StrapBeatCheck.measure(r20n, s20);
        T.eq("... without the clock: B / 2 (sample 4000): 12 beats", 12, r20n.beats);
        // no usable B but the lead-on clock: the 118 window 6.1-30.3 s
        StrapBeatCheck.Result rq = res(8000, true, false); rq.e118.noBeats = true; StrapBeatCheck.measure(rq, s);
        T.ok("no beats in event 118, lead-on clock: our numbers over 6100-30289 ms (24 beats), not from B", rq.window118 && !rq.windowFromB && !rq.windowFirst30 && rq.beats == 24);
        StrapBeatCheck.Result rq2 = res(120000, true, false); StrapBeatCheck.measure(rq2, s);
        T.ok("B past 120 s, lead-on clock: the same 118 window", rq2.window118 && !rq2.windowFromB && rq2.beats == 24);
        // firstWindow edges
        int[] q10 = new int[60]; q10[10] = 3;
        T.ok("firstWindow: a window starting at the strip end is none (w0 = w1)", StrapBeatCheck.firstWindow(q10, 5000) == null && StrapBeatCheck.firstWindow(q10, 5001) != null);
        int[] q0 = new int[60]; q0[0] = 1;
        T.eq("firstWindow: quality > 0 in record 0 -> 0 .. 15000", "[0, 15000]", java.util.Arrays.toString(StrapBeatCheck.firstWindow(q0, 30000)));
        T.ok("n1EndMs: 30289 up to a lead-on shift under 4 s, 29611 from it", StrapDecode.n1EndMs(1) == 30289.0 && StrapDecode.n1EndMs(2000) == 30289.0 && StrapDecode.n1EndMs(2001) == 29611.0 && StrapDecode.E_START_MS == 6100.0);
    }
    static StrapBeatCheck.Result measured(StrapBeatCheck.Result r, EcgR16Analyzer.Strip s) { StrapBeatCheck.measure(r, s); return r; }
    static StrapBeatCheck.Result bumped(double amp) {
        int[] beats = everySecond(); EcgR16Analyzer.Strip s = strip(beats, -1);
        for (int k = 0; k < beats.length; k++) { int b = beats[k] + 60 + 25 * (k % 5); for (int i = -6; i <= 6; i++) s.rawUv[b + i] += amp * 800.0 * (1 - Math.abs(i) / 7.0); }
        return measured(new StrapBeatCheck.Result(), s);
    }


    static String row(List<String[]> rows, String start) { for (String[] x : rows) if (x[0].startsWith(start)) return x[1]; return null; }

    static void textRows() {
        StrapBeatCheck.Result r = new StrapBeatCheck.Result(); r.strapResult = 1; r.ourMedianUv = 870; r.ourMinUv = 800; r.ourMaxUv = 950; r.beats = 24; r.window118 = true;
        r.e118 = StrapBeatCheck.parse118(1L, e118(0, 100, 30, 7400, 6624, 850, 950, 900, 31, 30, 29, 2));
        T.eq("ours row: median / min / max, beats, the 118 window, E / ours from a real E", "median 870 uV, min 800, max 950 (24 beats, the strap's 118 window, 6.1-30.3 s of its clock); E / ours = 1.03 (about 1.03 on 96 readings)", row(StrapBeatCheck.rows(r), "Ours, 0.5-100 Hz"));
        r.e118.e = 0x8000;
        T.ok("ours row: no E / ours with a placeholder E", !row(StrapBeatCheck.rows(r), "Ours, 0.5-100 Hz").contains("E / ours"));
        r.e118.e = 900; r.e118.end = 0;
        T.ok("ours row: no E / ours from a stopped window", !row(StrapBeatCheck.rows(r), "Ours, 0.5-100 Hz").contains("E / ours"));
        r.e118 = null; r.window118 = false; r.windowFromB = true;
        T.ok("ours row: the window words (B to B + 29.1 s / first 30-s window / whole reading)", row(StrapBeatCheck.rows(r), "Ours").contains("B to B + 29.1 s") && wordsFor(false, false, true).contains("the strap's first 30-s window") && wordsFor(false, false, false).contains("whole reading"));
        StrapBeatCheck.Result ce = new StrapBeatCheck.Result(); ce.strapResult = 1; ce.e118 = StrapBeatCheck.parse118(1L, e118(0, 100, 30, 7400, 6624, 700, 950, 900, 31, 30, 29, 2));
        T.ok("amplitude row: C / E 0.78 under 0.85 -> the extra-detection note", row(StrapBeatCheck.rows(ce), "Strap amplitude E / C / D").contains("C / E = 0.78: C / E under 0.85 = extra or misplaced strap detections"));
        ce.e118.c = 765; T.ok("C / E exactly 0.85 -> no note", !row(StrapBeatCheck.rows(ce), "Strap amplitude E / C / D").contains("under 0.85"));
        ce.e118.e = 1; ce.e118.c = 1; T.ok("E 1 uV is a real E (ampOk)", ce.e118.ampOk() && row(StrapBeatCheck.rows(ce), "Strap amplitude E / C / D").startsWith("1 / 1 / 950 uV"));
        StrapBeatCheck.Result c = new StrapBeatCheck.Result(); c.maxRatio = 1.25; c.templateShare = 0.85; c.snrDb = 12.34;
        List<String[]> cr = StrapBeatCheck.checkRows(c);
        T.ok("checkRows: max ratio 1.25 flags (at or above)", row(cr, "Max-amplitude ratio").startsWith("1.25  FLAG"));
        c.maxRatio = 1.2499; T.ok("checkRows: 1.2499 is below the flag (shown 1.25, not flagged)", row(StrapBeatCheck.checkRows(c), "Max-amplitude ratio").equals("1.25  (below the 1.25 flag)"));
        T.eq("checkRows: SNR row", "12.3 dB (5-25 Hz over 40-100 Hz, 50 Hz notched); lower = noisier", row(cr, "Our SNR"));
        T.ok("checkRows: nothing measured -> 'too few clean beats'", "too few clean beats to check".equals(row(StrapBeatCheck.checkRows(new StrapBeatCheck.Result()), "Verdict check")));
        T.eq("templateWord at 0.85 / 0.8499 / 0.4 / 0.3999 / NaN", "like readings the strap called sinus (about 0.9+)|like readings the strap called inconclusive (about 0.6)|like readings the strap called inconclusive (about 0.6)|like readings the strap called unreadable (about 0.2)|",
                StrapBeatCheck.templateWord(0.85) + "|" + StrapBeatCheck.templateWord(0.8499) + "|" + StrapBeatCheck.templateWord(0.4) + "|" + StrapBeatCheck.templateWord(0.3999) + "|" + StrapBeatCheck.templateWord(Double.NaN));
        T.eq("resultName 0-6 and others", "no verdict yet|1 sinus rhythm|2 unreadable|3 low heart rate (under 50 bpm; never seen on your heart)|4 possible AFib (seen on AF replays and irregular runs)|5 high heart rate (readable)|6 inconclusive|9",
                StrapBeatCheck.resultName(0) + "|" + StrapBeatCheck.resultName(1) + "|" + StrapBeatCheck.resultName(2) + "|" + StrapBeatCheck.resultName(3) + "|" + StrapBeatCheck.resultName(4) + "|" + StrapBeatCheck.resultName(5) + "|" + StrapBeatCheck.resultName(6) + "|" + StrapBeatCheck.resultName(9));
        StrapBeatCheck.Result q = new StrapBeatCheck.Result(); q.e119 = new StrapBeatCheck.Ev119(); q.e119.q3 = 70.25;
        T.eq("event 119 row: the quality-3 share", "70.3 % of the first 30 s (normal about 67-73 %)", row(StrapBeatCheck.rows(q), "Event 119 quality 3 share"));
        StrapBeatCheck.Result h = new StrapBeatCheck.Result(); h.strapRmssd = 0;
        T.eq("strap HRV 0 -> not released", "not released (65535; why: see below)", row(StrapBeatCheck.rows(h), "Strap HRV"));
        h.strapRmssd = 1; T.ok("strap HRV 1 ms -> shown", row(StrapBeatCheck.rows(h), "Strap HRV").startsWith("1 ms; agrees with a chest strap"));
    }
    static String wordsFor(boolean w118, boolean fromB, boolean first30) { StrapBeatCheck.Result r = new StrapBeatCheck.Result(); r.ourMedianUv = 1; r.ourMinUv = 1; r.ourMaxUv = 1; r.window118 = w118; r.windowFromB = fromB; r.windowFirst30 = first30; return row(StrapBeatCheck.rows(r), "Ours"); }

    static StrapTrust.In in118() { StrapTrust.In in = new StrapTrust.In(); in.has118 = true; in.a = 7400; in.b = 6624; in.n1 = 30; return in; }
    static String hrv(StrapTrust.In in) { return StrapTrust.hrvText(in, new StrapTrust.Verdict()); }

    static void trustHrv() {
        StrapTrust.In in = in118(); in.hrvByte = 38;
        T.eq("released: the value and HRV_RULE", "38 ms: " + StrapBeatCheck.HRV_RULE + ".", hrv(in));
        in.hrvByte = 1; T.ok("1 ms is released", hrv(in).startsWith("1 ms: "));
        in.hrvByte = 65534; T.ok("65534 is released; 65535 and 0 are not", hrv(in).startsWith("65534 ms: ") && !StrapTrust.hrvReleased(65535) && !StrapTrust.hrvReleased(0) && !StrapTrust.hrvReleased(-1));
        in.hrvByte = 38; StrapTrust.Verdict v = new StrapTrust.Verdict(); v.hrvOff = true; in.ourRmssdWin = 40.4; in.ourRmssdWinPairs = 25;
        T.eq("released, HRV direct sign: less reliable, ours over its window", "38 ms: " + StrapBeatCheck.HRV_RULE + "; less reliable here: ours over its window 40 ms (25 pairs).", StrapTrust.hrvText(in, v));
        StrapTrust.Verdict v2 = new StrapTrust.Verdict(); v2.showOurHrv = true; in.ourRmssd = 33.6;
        T.eq("released, ours shown first: less reliable, ours", "38 ms: " + StrapBeatCheck.HRV_RULE + "; less reliable here, ours 34 ms.", StrapTrust.hrvText(in, v2));
        in.ourRmssd = Double.NaN; T.eq("... without ours", "38 ms: " + StrapBeatCheck.HRV_RULE + "; less reliable here.", StrapTrust.hrvText(in, v2));
        StrapTrust.In r2 = in118(); r2.result = 2; r2.hrvByte = 65535;
        T.eq("result 2: not released, the later value not used", "not released (65535): a 2 always carries HRV 65535 in its verdict record (93 of 93 held); a value it sends after the verdict is not used.", hrv(r2));
        StrapTrust.In st = new StrapTrust.In(); st.end118 = 0; st.secs118 = 22;
        T.eq("no complete 118, stopped after 22 s", "not released (65535): the strap's window was stopped after 22 s, before its check finished.", hrv(st));
        st.secs118 = -1; T.ok("stopped, seconds unknown -> 0 s", hrv(st).contains("stopped after 0 s,"));
        st.end118 = 3; T.eq("failed", "not released (65535): the strap's window failed (no contact run long enough to start it).", hrv(st));
        st.end118 = -1; T.eq("no event 118", "not released (65535); no event 118 to say why.", hrv(st));
        StrapTrust.In nb = in118(); nb.a = StrapTrust.NONE32; nb.b = StrapTrust.NONE32;
        T.eq("no first beat B", "not released (65535): the strap found no first beat B.", hrv(nb));
        StrapTrust.In nr = in118(); nr.ourBeatsAfterB = 32;
        String rule = Character.toUpperCase(StrapBeatCheck.HRV_RULE.charAt(0)) + StrapBeatCheck.HRV_RULE.substring(1);
        T.eq("not released, contact for 32 beats after B (need 32: A unknown): enough, yet none came", "not released (65535). The first value comes about 31 kept beat intervals after A, the end of its first accepted interval (about beat B + 32 when none is left out). " + rule
                + ". Contact held for 32 beats after B, enough, yet none came: it left more intervals out after its window.", hrv(nr));
        nr.ourBeatsAfterB = 31; T.ok("31 beats: 'only 31 ... it needed 32'", hrv(nr).endsWith(". Contact held for only 31 beats after B; it needed 32."));
        nr.beatsBA147 = 3; nr.ourBeatsAfterB = 33; T.ok("A = B + 3: it needs 34 (33 is not enough)", hrv(nr).endsWith("it needed 34."));
        nr.ourBeatsAfterB = 34; T.ok("... 34 is", hrv(nr).contains("Contact held for 34 beats after B, enough"));
        nr.beatsBA147 = 0; nr.ourBeatsAfterB = 31; T.ok("A = B (0) counts as 1: needs 32", hrv(nr).endsWith("it needed 32."));
        nr.ourBeatsAfterB = -1; T.ok("our beats unknown: no contact sentence", hrv(nr).endsWith(rule + "."));
        StrapTrust.In dd = in118(); dd.has119 = true; dd.n2x119 = 25;
        T.ok("D119 = (n1 - 2) - 119 n2 = 3, named as OPEN", hrv(dd).contains("; D119 3 (what it counts is OPEN). ") && StrapTrust.d119(dd) == 3);
        dd.n2x119 = 40; T.eq("D119 never below 0", 0L, StrapTrust.d119(dd));
        dd.has119 = false; T.ok("no event 119: no D119", StrapTrust.d119(dd) == -1 && !hrv(dd).contains("D119"));
        StrapTrust.In one = in118(); one.has119 = true; one.n1 = 1; one.n2x119 = 0; T.eq("n1 under 2: D119 unknown", -1L, StrapTrust.d119(one));
        StrapTrust.In ev = in118(); ev.hrvByte = 41; ev.result = 1;
        String row = null; for (String[] x : StrapTrust.evaluate(ev).rows) if ("Strap HRV".equals(x[0])) row = x[1];
        T.eq("evaluate(): the 'Strap HRV' row is hrvText", "41 ms: " + StrapBeatCheck.HRV_RULE + ".", row);
        T.ok("no superseded rule words in any of these rows", !hrv(nr).contains("31 adjacent-pair") && !hrv(nr).contains("B + 32 + D119") && !hrv(dd).contains("B + 32 + D119"));
    }

    // ------------------------------------------------------------------ EarlyCue golden
    /** Progress byte by the exact rule (ECGSTAT 3, audit P8): 0 before progress frame 1 at frame p0, then floor(100 n / 30) for n = 1 .. 29, the verdict (code, 100) at n = 30. */
    static void status(List<byte[]> fs, int p0, int code) {
        for (int k = 0; k < fs.size(); k++) {
            byte[] f = fs.get(k); int n = k - p0 + 1;
            f[23] = 0; f[25] = (byte) (n <= 0 ? 0 : Math.min(100, 100 * n / 30));
            if (n >= 30) { f[25] = 100; f[23] = (byte) code; }
        }
    }
    static void put(byte[] f, int k, int raw) { raw &= 0x3FFFF; int o = 34 + 3 * k; f[o] = (byte) (0x80 | ((raw >>> 16) & 3)); f[o + 1] = (byte) ((raw >>> 8) & 0xff); f[o + 2] = (byte) (raw & 0xff); }
    static void emg(List<byte[]> fs, int a, int b, double amp, long seed) {
        Random r = new Random(seed);
        for (int s = a; s < b && s < fs.size(); s++) { byte[] f = fs.get(s); double fq = 25 + 10 * r.nextDouble(); for (int k = 0; k < 500; k++) put(f, k, EarlyCue.raw(f, k) + (int) Math.round(amp * Math.sin(2 * Math.PI * fq * k / 500.0) * (((k / 60) % 2 == 0) ? 1 : 0.2))); }
    }
    /** One trace: signal 0 clean, 1 noisy throughout (result 2), 2 noisy for its first 14 s then clean, 3 noisy for 20 s then clean, 4 clean with a missing frame (20) and a
     *  250-sample frame (30), 5 noise bursts 0-14 s and 20-26 s; progress from frame p0. */
    static List<byte[]> trace(int sig, int p0) throws Exception {
        List<byte[]> fs = SynthEcg.frames(31 + sig, 75, sig == 3 ? 820 : 950, 30, 1, 60, 1797000000L, false);
        if (sig == 1) emg(fs, 0, 75, 6000, 71); else if (sig == 2) emg(fs, 0, 14, 6000, 72); else if (sig == 3) emg(fs, 0, 20, 4500, 73); else if (sig == 5) { emg(fs, 0, 14, 6000, 75); emg(fs, 20, 26, 6000, 76); }
        status(fs, p0, sig == 1 ? 2 : 1);
        if (sig == 4) { fs.remove(20); byte[] h = fs.get(30); h[32] = (byte) 250; h[33] = 0; }
        return fs;
    }
    static String dump(int sig, int p0) throws Exception {
        EarlyCue c = new EarlyCue(); StringBuilder st = new StringBuilder(), lg = new StringBuilder();
        for (byte[] f : trace(sig, p0)) { st.append(c.feed(f)); String l = c.takeLog(); if (l != null) lg.append('[').append(l).append(']'); }
        return String.format(Locale.UK, "s%d p%d median=%.6f frame=%d cleared=%d iv=%d states=%s log=%s end=%s", sig, p0, c.decidedMedian, c.decidedFrame, c.clearedFrame, c.nIv, st, lg, c.logLine());
    }
    /** Written by the 0.147.0 EarlyCue (unchanged since 0.144.0, so the 166f58f class): -Dearlycue.print=1 prints the lines. */
    static final String[] GOLDEN = {
        "s0 p8 median=0.044627 frame=12 cleared=-1 iv=36 states=000000000000000000000000000000000000033333333333333333333333333333333333333 log= end=EARLY_CUE p5=0.045 at=12 shown=0 cleared=no iv=36",
        "s0 p15 median=0.046256 frame=19 cleared=-1 iv=43 states=000000000000000000000000000000000000000000003333333333333333333333333333333 log= end=EARLY_CUE p5=0.046 at=19 shown=0 cleared=no iv=43",
        "s0 p25 median=0.046711 frame=29 cleared=-1 iv=54 states=000000000000000000000000000000000000000000000000000000333333333333333333333 log= end=EARLY_CUE p5=0.047 at=29 shown=0 cleared=no iv=54",
        "s1 p8 median=0.671703 frame=12 cleared=-1 iv=49 states=000000000000111111111111111111111111133333333333333333333333333333333333333 log=[EARLY_CUE show frame=12 p5=0.672] end=EARLY_CUE p5=0.672 at=12 shown=1 cleared=no iv=49",
        "s1 p15 median=0.707741 frame=19 cleared=-1 iv=58 states=000000000000000000011111111111111111111111113333333333333333333333333333333 log=[EARLY_CUE show frame=19 p5=0.708] end=EARLY_CUE p5=0.708 at=19 shown=1 cleared=no iv=58",
        "s1 p25 median=0.673867 frame=29 cleared=-1 iv=70 states=000000000000000000000000000001111111111111111111111111333333333333333333333 log=[EARLY_CUE show frame=29 p5=0.674] end=EARLY_CUE p5=0.674 at=29 shown=1 cleared=no iv=70",
        "s2 p8 median=0.630443 frame=12 cleared=19 iv=41 states=000000000000111111122222222222222222233333333333333333333333333333333333333 log=[EARLY_CUE show frame=12 p5=0.630][EARLY_CUE clear frame=19] end=EARLY_CUE p5=0.630 at=12 shown=1 cleared=19 iv=41",
        "s2 p15 median=0.045867 frame=19 cleared=-1 iv=49 states=000000000000000000000000000000000000000000003333333333333333333333333333333 log= end=EARLY_CUE p5=0.046 at=19 shown=0 cleared=no iv=49",
        "s2 p25 median=0.044109 frame=29 cleared=-1 iv=59 states=000000000000000000000000000000000000000000000000000000333333333333333333333 log= end=EARLY_CUE p5=0.044 at=29 shown=0 cleared=no iv=59",
        "s3 p0 median=0.581447 frame=4 cleared=25 iv=32 states=000011111111111111111111122223333333333333333333333333333333333333333333333 log=[EARLY_CUE show frame=4 p5=0.581][EARLY_CUE clear frame=25] end=EARLY_CUE p5=0.581 at=4 shown=1 cleared=25 iv=32",
        "s4 p8 median=0.044736 frame=12 cleared=-1 iv=32 states=00000000000000000000000000000000000033333333333333333333333333333333333333 log= end=EARLY_CUE p5=0.045 at=12 shown=0 cleared=no iv=32",
        "s5 p8 median=0.627684 frame=12 cleared=20 iv=43 states=000000000000111111112222222222222222233333333333333333333333333333333333333 log=[EARLY_CUE show frame=12 p5=0.628][EARLY_CUE clear frame=20] end=EARLY_CUE p5=0.628 at=12 shown=1 cleared=20 iv=43",
        "s0 p0 median=0.044095 frame=4 cleared=-1 iv=28 states=000000000000000000000000000003333333333333333333333333333333333333333333333 log= end=EARLY_CUE p5=0.044 at=4 shown=0 cleared=no iv=28",
    };

    static void earlyCue() throws Exception {
        List<String> got = new ArrayList<>();
        for (int sig = 0; sig < 3; sig++) for (int p0 : new int[] { 8, 15, 25 }) got.add(dump(sig, p0));
        got.add(dump(3, 0)); got.add(dump(4, 8)); got.add(dump(5, 8)); got.add(dump(0, 0));
        if ("1".equals(System.getProperty("earlycue.print"))) for (String g : got) System.out.println("        \"" + g + "\",");
        T.eq("EarlyCue golden: 13 traces", GOLDEN.length, got.size());
        for (int i = 0; i < Math.min(GOLDEN.length, got.size()); i++) T.eq("EarlyCue golden " + i + " (median at 6 decimals, decided frame, clear frame, intervals, state per frame)", GOLDEN[i], got.get(i));
        T.ok("the progress fixture: floor(100 n / 30): 3, 6, 10, 13 ... 96, then 100 with the verdict at n = 30", progressOk());
    }
    static boolean progressOk() throws Exception {
        List<byte[]> fs = SynthEcg.frames(1, 40, 950, 30, 1, 60, 1797000000L, false); status(fs, 8, 1);
        int[] want = { 0, 0, 0, 0, 0, 0, 0, 0, 3, 6, 10, 13, 16, 20, 23, 26, 30 };
        for (int k = 0; k < want.length; k++) if ((fs.get(k)[25] & 0xFF) != want[k]) return false;
        return (fs.get(36)[25] & 0xFF) == 96 && (fs.get(37)[25] & 0xFF) == 100 && fs.get(37)[23] == 1 && fs.get(36)[23] == 0;
    }
}
