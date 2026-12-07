package com.noop.mgecg;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;

// FILE VERSION 0.119.0 (6 Dec 2026): build() is split into grid() (frames -> the strip's raw trace, beats, the strap time of every second, lead-on) and buildFrom() (the packet, unchanged), so the off-phone tests can feed a
// synthetic grid. The hands-only runs L9 to L12 also carry noiseBlocks(): every 10 s the RMS of the residual (raw trace minus the raw median beat at each detected beat, the slow wander kept) in 0.5-5 Hz, 8-25 Hz and
// 48-52 Hz (zero-phase biquads, 1 s edges and the first 3 s of the reading left out) and the lead-on share. buildFloor() / floorFrom(): the packet of a strap with no lead (run L10 B and C, role "floor: ..."): no beats
// are needed; no beat times, a flat median beat, the noise blocks and the 0.67-40 Hz trace at 250 Hz (LeadPacket.setTrace) so the home copy can average it on strap A's beats. L8 packets also carry the noise
// blocks (L11 sets its noise against L8's; the L8 card and texts are unchanged). Every other run's packet is byte for byte as 0.118.0.
// FILE VERSION 0.108.0 (2 Dec 2026): the packet also carries (version 2) the R amplitude of every timed clean beat (rAmp: largest deflection in R's direction within 10 ms of the apex, from the window's own baseline
// -320..-200 ms) and the clean beats' windows (576 samples, the same cleaned windows the median beat is made of), so the home copy can rebuild the averaged beats from the beats every strap saw (SixLead) and show how
// steady the R was (LeadHistory.spread). Nothing that 0.107.0 put in the packet changes; the log line gains fields at its end.
// FILE VERSION 0.104.0 (1 Dec 2026): NEW. Builds the LeadPacket of one copy at the end of a lead run from the reading's own live raw frames (layout 16, 1,584 bytes, the realtime_ecg_bin file).
// The analyser's own beat detector is used (EcgR16Analyzer.stripQuiet: R peaks inside quality-3 stretches of 5 s or more, template aligned) and the report's own beat filter (EcgIntervals.clean, zero-phase 0.67-40 Hz + 50 Hz notch),
// but the beat is NOT turned R up: the median beat keeps the sign it was recorded with, so the lead sign survives. Nothing EcgIntervals or the analyser returns is changed. Pure Java (tested off the phone on a recorded reading).
//  - beat times: on the strap's sample clock (ReadingPull.sampleClock of the live frames), seconds from the time of the first sample. All copies use the live frame stamps, so a constant stamp offset cancels between straps.
//  - apex: the largest deflection of the median beat from its baseline (median of -320 to -200 ms) within 60 ms of the detector's alignment point; every beat time is moved by that one common shift, so the apex sits at sample PRE.
//  - clean beats: beats whose window correlates with the median beat at EcgIntervals.SHAPE_GATE or better (-100 to +450 ms), as the report does.
//  - noise: the median over the clean beats of the RMS of (beat - median beat) over the whole window, in microvolts.
final class LeadBeat {
    private LeadBeat() { }

    static final int FS = 500, PRE = 200, POST = 376, LEN = PRE + POST, MIN_BEATS = 8;
    static final int WIN_Z_MAX = 120000;      // 0.108.0: bytes for the deflated beat windows (LeadLink sends at most 262144 bytes a packet; a 2-minute run needs about 35 KB); more windows than fit are left out from the end
    /** Why build() returned null (shown in the log line). */
    static volatile String why = "";

    /** The live raw frames of a frame file: layout-16 frames with a good CRC, in the order they were written. */
    static List<byte[]> frames(byte[] bin) {
        List<byte[]> out = new ArrayList<>();
        if (bin == null) return out;
        for (byte[] f : ProAnalysis.frames(bin)) if (f.length == 1584 && ProAnalysis.crcOk(f)) out.add(f);
        return out;
    }

    private static double median(double[] v) { double[] c = v.clone(); Arrays.sort(c); int n = c.length; return n == 0 ? Double.NaN : n % 2 == 1 ? c[n / 2] : (c[n / 2 - 1] + c[n / 2]) / 2.0; }

    private static double[] medianBeat(List<double[]> ws) {
        double[] m = new double[LEN], col = new double[ws.size()];
        for (int j = 0; j < LEN; j++) { for (int g = 0; g < col.length; g++) col[g] = ws.get(g)[j]; m[j] = median(col); }
        return m;
    }

    /** The windows of the beats at centre + shift, cut from the cleaned runs; at[] receives the grid index of each one. */
    private static List<double[]> cut(List<double[]> runs, List<Integer> runStart, int[] beats, int shift, List<Integer> at) {
        List<double[]> out = new ArrayList<>();
        for (int b : beats) {
            int c = b + shift;
            for (int r = 0; r < runs.size(); r++) {
                int i0 = runStart.get(r); double[] z = runs.get(r); int p = c - i0;
                if (p < EcgIntervals.EDGE_START || p > z.length - EcgIntervals.EDGE_END || p - PRE < 0 || p + POST > z.length) continue;
                double[] w = new double[LEN]; System.arraycopy(z, p - PRE, w, 0, LEN);
                out.add(w); at.add(c); break;
            }
        }
        return out;
    }

    /** 0.119.0: what build() takes from the frames: the strip's raw trace (uV, NaN = no sample) and its beats (grid indices), the strap time of every second of the grid (NaN = missing), of the first sample, the lead-on
     *  counts and the lead-on share of every second (NaN = no sample). */
    static final class Grid {
        double[] rawUv = new double[0], secT = new double[0], onSec = new double[0]; int[] beats = new int[0]; double strapStart = Double.NaN; long on, tot;
    }

    /** 0.119.0: the grid of the live raw frames, or null (why says why: too few frames). */
    static Grid grid(List<byte[]> frames) {
        // one frame per counter, in counter order (as the strip lays them out)
        HashMap<Long, byte[]> by = new HashMap<>();
        if (frames != null) for (byte[] f : frames) if (f != null && f.length == 1584) by.put(ProAnalysis.u32(f, 11), f);
        List<byte[]> recs = new ArrayList<>(by.values());
        recs.sort((a, b) -> Long.compare(ProAnalysis.u32(a, 11), ProAnalysis.u32(b, 11)));
        if (recs.size() < 20) { why = "only " + recs.size() + " live frames"; return null; }
        double[] clk = ReadingPull.sampleClock(recs);
        EcgR16Analyzer.Strip s = EcgR16Analyzer.stripQuiet(recs);
        Grid g = new Grid(); g.rawUv = s.rawUv; g.beats = s.beats;
        int n = s.rawUv.length;
        // the strap time of every second of the grid (NaN where the frame is missing) and of the first sample
        long first = ProAnalysis.u32(recs.get(0), 11); int nSec = n / FS;
        g.secT = new double[nSec]; Arrays.fill(g.secT, Double.NaN); g.onSec = new double[nSec]; Arrays.fill(g.onSec, Double.NaN);
        for (int i = 0; i < recs.size(); i++) {
            byte[] f = recs.get(i); long idx = ProAnalysis.u32(f, 11) - first; int cnt = Math.min(500, ProAnalysis.u16(f, 32));
            if (idx >= 0 && idx < nSec) g.secT[(int) idx] = clk[i];
            if (cnt > 0 && Double.isNaN(g.strapStart)) g.strapStart = clk[i];
            int o = 0;
            for (int k = 0; k < cnt; k++) { g.tot++; if ((f[34 + 3 * k] & 0x80) != 0) { g.on++; o++; } }
            if (idx >= 0 && idx < nSec && cnt > 0) g.onSec[(int) idx] = o / (double) cnt;
        }
        return g;
    }

    /** The packet of this copy, or null (why says why). frames = the live raw frames of the reading; run / letter / role / triAt / startMs go into the packet as given. */
    static LeadPacket build(List<byte[]> frames, String run, String letter, String role, long triAt, long startMs) {
        why = "";
        try {
            Grid g = grid(frames);
            if (g == null) return null;
            return buildFrom(g, run, letter, role, triAt, startMs);
        } catch (Throwable t) { why = "error " + t; return null; }
    }

    /** 0.119.0: the packet from a grid (build() as 0.118.0 from here on; the hands-only runs add the noise blocks). */
    static LeadPacket buildFrom(Grid gr, String run, String letter, String role, long triAt, long startMs) {
        why = "";
        try {
            int n = gr.rawUv.length;
            if (n == 0 || gr.beats.length < MIN_BEATS) { why = "only " + gr.beats.length + " beats found"; return null; }
            int nSec = n / FS;
            double[] secT = gr.secT; double strapStart = gr.strapStart; long on = gr.on, tot = gr.tot;
            EcgR16Analyzer.Strip s = new EcgR16Analyzer.Strip(); s.rawUv = gr.rawUv; s.beats = gr.beats;      // 0.119.0: the strip's two fields this method reads, from the grid
            if (Double.isNaN(strapStart)) { why = "no samples"; return null; }
            // the cleaned runs, as recorded (no flip)
            List<double[]> runs = new ArrayList<>(); List<Integer> runStart = new ArrayList<>();
            int i = 0;
            while (i < n) {
                if (Double.isNaN(s.rawUv[i])) { i++; continue; }
                int j = i; while (j < n && !Double.isNaN(s.rawUv[j])) j++;
                if (j - i >= EcgIntervals.EDGE_START + EcgIntervals.EDGE_END + LEN) { runs.add(EcgIntervals.clean(Arrays.copyOfRange(s.rawUv, i, j))); runStart.add(i); }
                i = j;
            }
            // pass 1: the median beat at the detector's alignment point, its apex and sign
            List<Integer> at = new ArrayList<>();
            List<double[]> ws = cut(runs, runStart, s.beats, 0, at);
            if (ws.size() < MIN_BEATS) { why = "only " + ws.size() + " whole beats"; return null; }
            double[] m = medianBeat(ws);
            double base = median(Arrays.copyOfRange(m, PRE - 160, PRE - 100));
            int k0 = PRE; double best = 0;
            for (int k = PRE - 30; k <= PRE + 30; k++) if (Math.abs(m[k] - base) > Math.abs(best)) { best = m[k] - base; k0 = k; }
            int shift = k0 - PRE, rSign = best > 0 ? 1 : best < 0 ? -1 : 0;
            // pass 2: the same beats cut at the apex, the shape gate, the median of the clean ones
            at.clear(); ws = cut(runs, runStart, s.beats, shift, at);
            if (ws.size() < MIN_BEATS) { why = "only " + ws.size() + " whole beats"; return null; }
            m = medianBeat(ws);
            List<double[]> keep = new ArrayList<>(); List<Integer> keepAt = new ArrayList<>();
            for (int g = 0; g < ws.size(); g++) if (EcgIntervals.corr(ws.get(g), m, PRE - 50, PRE + 225) >= EcgIntervals.SHAPE_GATE) { keep.add(ws.get(g)); keepAt.add(at.get(g)); }
            if (keep.size() < MIN_BEATS) { why = "only " + keep.size() + " clean beats of " + ws.size(); return null; }
            m = medianBeat(keep);
            double[] res = new double[keep.size()];
            for (int g = 0; g < res.length; g++) { double q = 0; double[] w = keep.get(g); for (int j = 0; j < LEN; j++) q += (w[j] - m[j]) * (w[j] - m[j]); res[g] = Math.sqrt(q / LEN); }
            // beat times on the strap clock
            List<Double> bt = new ArrayList<>(); List<double[]> btW = new ArrayList<>();      // 0.108.0: btW = the window of each timed beat, in the same order (the times themselves are as before)
            for (int q = 0; q < keepAt.size(); q++) { int g = keepAt.get(q); int sec = g / FS; if (sec < 0 || sec >= nSec || Double.isNaN(secT[sec])) continue; bt.add(secT[sec] + (g - sec * FS) / (double) FS - strapStart); btW.add(keep.get(q)); }
            if (bt.size() < MIN_BEATS) { why = "only " + bt.size() + " timed beats"; return null; }
            List<Double> rr = new ArrayList<>();
            for (int g = 1; g < bt.size(); g++) { double d = bt.get(g) - bt.get(g - 1); if (d >= 0.3 && d <= 2.0) rr.add(d); }
            LeadPacket p = new LeadPacket();
            p.run = run == null ? "" : run; p.letter = letter == null ? "" : letter; p.role = role == null ? "" : role; p.triAt = triAt; p.startMs = startMs;
            p.strapStart = strapStart; p.uvPerCount = ScaleSetting.uv(); p.fs = FS; p.pre = PRE; p.rSign = rSign;
            p.beatS = new double[bt.size()]; for (int g = 0; g < p.beatS.length; g++) p.beatS[g] = bt.get(g);
            p.avgUv = new float[LEN]; for (int j = 0; j < LEN; j++) p.avgUv[j] = (float) m[j];
            double[] rra = new double[rr.size()]; for (int g = 0; g < rra.length; g++) rra[g] = rr.get(g);
            p.hr = rra.length == 0 ? 0.0 : 60.0 / median(rra); p.cleanBeats = p.beatS.length; p.noiseUv = median(res); p.leadOnShare = tot == 0 ? 0.0 : on / (double) tot;
            try {      // 0.108.0: the optional version-2 fields; nothing above depends on them, a failure here leaves a version-1 packet
                float[] amp = new float[btW.size()];
                for (int q = 0; q < amp.length; q++) amp[q] = (float) rAmp(btW.get(q), rSign);
                p.rAmpUv = amp;
                p.setWindows(btW, PRE, WIN_Z_MAX);
            } catch (Throwable t) { p.rAmpUv = null; p.winN = 0; p.winPre = 0; p.winLen = 0; p.winZ = null; }
            if (TriGo.isHandRun(run) || "L8".equals(run)) {      // 0.119.0: the noise blocks of the hands-only runs, and of L8 (L11 sets its noise against it); nothing above depends on them
                try { int[] apex = new int[s.beats.length]; for (int q = 0; q < apex.length; q++) apex[q] = s.beats[q] + shift; p.noiseBlk = noiseBlocks(s.rawUv, apex, secT, strapStart, gr.onSec); } catch (Throwable t) { p.noiseBlk = null; }
            }
            return p;
        } catch (Throwable t) { why = "error " + t; return null; }
    }

    // ------------------------------------------------------------------ 0.119.0: the floor packet and the noise blocks
    static final int BLOCK_S = 10, SKIP_START_S = 3, TR_FS = 250;

    /** The packet of a strap with no lead (run L10 B / C), or null (why says why). */
    static LeadPacket buildFloor(List<byte[]> frames, String run, String letter, String role, long triAt, long startMs) {
        why = "";
        try {
            Grid g = grid(frames);
            if (g == null) return null;
            return floorFrom(g, run, letter, role, triAt, startMs);
        } catch (Throwable t) { why = "error " + t; return null; }
    }

    /** The floor packet from a grid: no beat times, a flat median beat (rSign 0), the noise blocks, the trace (0.67-40 Hz, 50 Hz notch, 250 Hz) and noiseUv = the median 8-25 Hz block RMS. */
    static LeadPacket floorFrom(Grid g, String run, String letter, String role, long triAt, long startMs) {
        why = "";
        try {
            int n = g.rawUv.length, nSec = n / FS;
            if (n == 0 || nSec < 10) { why = "only " + nSec + " s of samples"; return null; }
            if (Double.isNaN(g.strapStart)) { why = "no samples"; return null; }
            LeadPacket p = new LeadPacket();
            p.run = run == null ? "" : run; p.letter = letter == null ? "" : letter; p.role = role == null ? "" : role; p.triAt = triAt; p.startMs = startMs;
            p.strapStart = g.strapStart; p.uvPerCount = ScaleSetting.uv(); p.fs = FS; p.pre = PRE; p.rSign = 0;
            p.beatS = new double[0]; p.avgUv = new float[LEN]; p.hr = 0.0; p.cleanBeats = 0; p.leadOnShare = g.tot == 0 ? 0.0 : g.on / (double) g.tot;
            p.noiseBlk = noiseBlocks(g.rawUv, new int[0], g.secT, g.strapStart, g.onSec);
            double[] mid = new double[p.noiseBlk.length / LeadPacket.BLK]; int m = 0;
            for (int b = 0; b < mid.length; b++) { double v = p.noiseBlk[b * LeadPacket.BLK + 2]; if (!Double.isNaN(v)) mid[m++] = v; }
            p.noiseUv = m == 0 ? 0.0 : median(Arrays.copyOf(mid, m));
            double[] tr = floorTrace(g.rawUv);
            double[] x = new double[nSec * TR_FS]; for (int i = 0; i < x.length; i++) x[i] = tr[2 * i];
            float[] st = new float[nSec]; for (int k = 0; k < nSec; k++) st[k] = Double.isNaN(g.secT[k]) ? Float.NaN : (float) (g.secT[k] - g.strapStart);
            if (p.setTrace(x, st, TR_FS) == 0) { why = "the trace did not fit in a packet"; return null; }
            return p;
        } catch (Throwable t) { why = "error " + t; return null; }
    }

    /** The first sample index of the grid that carries a sample (-1 = none). */
    private static int firstSample(double[] x) { for (int i = 0; i < x.length; i++) if (!Double.isNaN(x[i])) return i; return -1; }

    /** The floor trace at 500 Hz: each stretch of samples of 2 s or more, from SKIP_START_S after the first sample, filtered zero-phase 0.67-40 Hz with a 50 Hz notch; its first and last 0.5 s and everything else NaN. */
    static double[] floorTrace(double[] raw) {
        int n = raw.length; double[] out = new double[n]; Arrays.fill(out, Double.NaN);
        int f0 = firstSample(raw); if (f0 < 0) return out;
        int from = f0 + SKIP_START_S * FS, i = from;
        while (i < n) {
            if (Double.isNaN(raw[i])) { i++; continue; }
            int j = i; while (j < n && !Double.isNaN(raw[j])) j++;
            if (j - i >= 2 * FS) {
                double[] z = Arrays.copyOfRange(raw, i, j);
                z = Bq.run(Bq.hp(0.67), z); z = Bq.run(Bq.lp(40.0), z); z = Bq.run(Bq.notch(50.0, 10.0), z);
                for (int k = FS / 2; k < z.length - FS / 2; k++) out[i + k] = z[k];
            }
            i = j;
        }
        return out;
    }

    /** The noise blocks (LeadPacket.noiseBlk) of a raw trace (uV, NaN = no sample) with its beats at apex[] (grid indices; none = no beat removed): the raw median beat (at least MIN_BEATS whole windows) with its
     *  baseline (-320..-200 ms) taken off is removed at every beat, each sample by its nearest beat; then per stretch of 4 s or more (from SKIP_START_S after the first sample) the residual is filtered zero-phase in
     *  0.5-5 Hz, 8-25 Hz and 48-52 Hz and its first and last second left out; one block a BLOCK_S seconds of the grid: RMS of each band over its kept samples (NaN with fewer than half), start time from secT, lead-on
     *  share = the mean of onSec over its seconds. */
    static float[] noiseBlocks(double[] raw, int[] apex, double[] secT, double strapStart, double[] onSec) {
        int n = raw.length, nSec = n / FS, nb = Math.min((nSec + BLOCK_S - 1) / BLOCK_S, LeadPacket.MAX_BLK);
        double[] r = raw.clone();
        int[] ap = apex == null ? new int[0] : apex.clone(); Arrays.sort(ap);
        List<double[]> ws = new ArrayList<>();
        for (int a : ap) {
            if (a - PRE < 0 || a + POST > n) continue;
            boolean ok = true; for (int j = a - PRE; j < a + POST && ok; j++) if (Double.isNaN(raw[j])) ok = false;
            if (ok) ws.add(Arrays.copyOfRange(raw, a - PRE, a + POST));
        }
        if (ws.size() >= MIN_BEATS) {
            double[] t = medianBeat(ws); double b0 = median(Arrays.copyOfRange(t, PRE - 160, PRE - 100));
            for (int j = 0; j < LEN; j++) t[j] -= b0;
            {      // the template again from the beats laid on it to a quarter sample (a beat is timed to the nearest sample: the first median is a little blurred)
                List<double[]> w2 = new ArrayList<>();
                for (int a : ap) {
                    if (a - PRE - 3 < 0 || a + POST + 3 > n) continue;
                    double[] sg = fitBeat(raw, a, t); if (sg[1] == 1 && sg[0] == 0 && Double.isNaN(raw[a])) continue;
                    double[] x = new double[LEN]; boolean ok = true;
                    for (int j = 0; j < LEN && ok; j++) { double v = tAt(raw, a - PRE + j + sg[0]); if (Double.isNaN(v)) ok = false; x[j] = v; }
                    if (ok) w2.add(x);
                }
                if (w2.size() >= MIN_BEATS) { t = medianBeat(w2); b0 = median(Arrays.copyOfRange(t, PRE - 160, PRE - 100)); for (int j = 0; j < LEN; j++) t[j] -= b0; }
            }
            for (int q = 0; q < ap.length; q++) {
                int a = ap[q], lo = Math.max(a - PRE, q > 0 ? (ap[q - 1] + a) / 2 : Integer.MIN_VALUE), hi = Math.min(a + POST, q + 1 < ap.length ? (a + ap[q + 1]) / 2 : Integer.MAX_VALUE);
                double[] sg = fitBeat(raw, a, t);      // the beat's own sub-sample place and size, so a beat that is only timed to the nearest sample leaves no QRS edge behind
                for (int j = Math.max(0, lo); j < Math.min(n, hi); j++) if (!Double.isNaN(r[j])) r[j] -= sg[1] * tAt(t, j - a + PRE - sg[0]);
            }
        }
        double[][] band = new double[3][n]; for (double[] b : band) Arrays.fill(b, Double.NaN);
        int f0 = firstSample(raw);
        if (f0 >= 0) {
            int i = f0 + SKIP_START_S * FS;
            while (i < n) {
                if (Double.isNaN(r[i])) { i++; continue; }
                int j = i; while (j < n && !Double.isNaN(r[j])) j++;
                if (j - i >= 4 * FS) {
                    double[] z = Arrays.copyOfRange(r, i, j);
                    double[][] y = { Bq.run(Bq.lp(5.0), Bq.run(Bq.hp(0.5), z)), Bq.run(Bq.lp(25.0), Bq.run(Bq.hp(8.0), z)), Bq.run(Bq.bp(50.0, 12.5), z) };
                    for (int c = 0; c < 3; c++) for (int k = FS; k < z.length - FS; k++) band[c][i + k] = y[c][k];
                }
                i = j;
            }
        }
        float[] out = new float[nb * LeadPacket.BLK];
        int bs = BLOCK_S * FS;
        for (int b = 0; b < nb; b++) {
            int lo = b * bs, hi = Math.min(n, lo + bs);
            double t0 = Double.NaN; for (int k = lo / FS; k < Math.min(nSec, (hi + FS - 1) / FS) && Double.isNaN(t0); k++) if (k < secT.length && !Double.isNaN(secT[k])) t0 = secT[k] - (k - lo / FS) - strapStart;
            out[b * LeadPacket.BLK] = (float) t0;
            for (int c = 0; c < 3; c++) {
                double ss = 0; int m = 0;
                for (int k = lo; k < hi; k++) { double v = band[c][k]; if (!Double.isNaN(v)) { ss += v * v; m++; } }
                out[b * LeadPacket.BLK + 1 + c] = m >= (hi - lo) / 2 && m > 0 ? (float) Math.sqrt(ss / m) : Float.NaN;
            }
            double so = 0; int mo = 0; for (int k = lo / FS; k < Math.min(nSec, hi / FS); k++) if (onSec != null && k < onSec.length && !Double.isNaN(onSec[k])) { so += onSec[k]; mo++; }
            out[b * LeadPacket.BLK + 4] = mo == 0 ? Float.NaN : (float) (so / mo);
        }
        return out;
    }

    /** t at the fractional index p (Catmull-Rom cubic; the ends held). */
    private static double tAt(double[] t, double p) {
        int n = t.length; if (p <= 0) return t[0]; if (p >= n - 1) return t[n - 1];
        int q = (int) Math.floor(p); double f = p - q, y0 = t[Math.max(0, q - 1)], y1 = t[q], y2 = t[q + 1], y3 = t[Math.min(n - 1, q + 2)];
        return y1 + 0.5 * f * (y2 - y0 + f * (2 * y0 - 5 * y1 + 4 * y2 - y3 + f * (3 * (y1 - y2) + y3 - y0)));
    }

    /** {shift in samples (-2..+2: 0.25 steps, then 1/32 about the best), size (0.7..1.4)} of the template t that fits the beat at a best over -40..+40 ms (least squares, the beat's own PR level taken off); {0, 1}
     *  when the beat is not whole. */
    static double[] fitBeat(double[] raw, int a, double[] t) {
        int lo = a - 20, hi = a + 20; if (a - PRE < 0 || a + POST > raw.length) return new double[] { 0, 1 };
        double[] base = Arrays.copyOfRange(raw, a - 160, a - 99); for (double v : base) if (Double.isNaN(v)) return new double[] { 0, 1 };
        double off = median(base), bestE = Double.MAX_VALUE, bs = 0, bg = 1;
        for (int k = lo; k <= hi; k++) if (Double.isNaN(raw[k])) return new double[] { 0, 1 };
        for (int pass = 0; pass < 2; pass++) {
            double c0 = bs, span = pass == 0 ? 2.0 : 0.25, step = pass == 0 ? 0.25 : 0.03125;
            for (double s = c0 - span; s <= c0 + span + 1e-9; s += step) {
                if (s < -2.0 - 1e-9 || s > 2.0 + 1e-9) continue;
                double xy = 0, yy = 0, xx = 0;
                for (int k = lo; k <= hi; k++) { double y = tAt(t, k - a + PRE - s), x = raw[k] - off; xy += x * y; yy += y * y; xx += x * x; }
                if (!(yy > 0)) continue;
                double g = Math.max(0.7, Math.min(1.4, xy / yy)), e = xx - 2 * g * xy + g * g * yy;
                if (e < bestE) { bestE = e; bs = s; bg = g; }
            }
        }
        return new double[] { bs, bg };
    }

    /** Biquads (RBJ cookbook), run forward then backward (zero phase). Pure Java. */
    static final class Bq {
        final double b0, b1, b2, a1, a2, dc;      // dc = the gain at 0 Hz
        Bq(double b0, double b1, double b2, double a0, double a1, double a2) { this.b0 = b0 / a0; this.b1 = b1 / a0; this.b2 = b2 / a0; this.a1 = a1 / a0; this.a2 = a2 / a0; double den = 1 + this.a1 + this.a2; dc = Math.abs(den) < 1e-12 ? 0 : (this.b0 + this.b1 + this.b2) / den; }
        private static double w(double f, int fs) { return 2 * Math.PI * f / fs; }
        static Bq lp(double f) { return lp(f, FS); }
        static Bq hp(double f) { return hp(f, FS); }
        static Bq bp(double f, double q) { return bp(f, q, FS); }
        static Bq notch(double f, double q) { return notch(f, q, FS); }
        static Bq lp(double f, int fs) { double w = w(f, fs), c = Math.cos(w), al = Math.sin(w) / (2 * Math.sqrt(0.5)); return new Bq((1 - c) / 2, 1 - c, (1 - c) / 2, 1 + al, -2 * c, 1 - al); }
        static Bq hp(double f, int fs) { double w = w(f, fs), c = Math.cos(w), al = Math.sin(w) / (2 * Math.sqrt(0.5)); return new Bq((1 + c) / 2, -(1 + c), (1 + c) / 2, 1 + al, -2 * c, 1 - al); }
        static Bq bp(double f, double q, int fs) { double w = w(f, fs), c = Math.cos(w), al = Math.sin(w) / (2 * q); return new Bq(al, 0, -al, 1 + al, -2 * c, 1 - al); }
        static Bq notch(double f, double q, int fs) { double w = w(f, fs), c = Math.cos(w), al = Math.sin(w) / (2 * q); return new Bq(1, -2 * c, 1, 1 + al, -2 * c, 1 - al); }
        /** Forward then backward over the series padded at both ends by its odd mirror image (up to 1500 samples, 3 s at 500 Hz), each pass started at the steady state of its first value; the padding is cut off again. */
        static double[] run(Bq f, double[] x) {
            int n = x.length; if (n == 0) return new double[0];
            int pad = Math.min(n - 1, 3 * FS); double[] p = new double[n + 2 * pad];
            for (int i = 0; i < pad; i++) { p[i] = 2 * x[0] - x[pad - i]; p[n + pad + i] = 2 * x[n - 1] - x[n - 2 - i]; }
            System.arraycopy(x, 0, p, pad, n);
            double[] y = once(f, p); reverse(y); y = once(f, y); reverse(y);
            return Arrays.copyOfRange(y, pad, pad + n);
        }
        private static double[] once(Bq f, double[] x) {
            double[] y = new double[x.length]; if (x.length == 0) return y; double c = x[0], x1 = 0, x2 = 0, y1 = 0, y2 = 0;
            for (int i = 0; i < x.length; i++) { double xi = x[i] - c, v = f.b0 * xi + f.b1 * x1 + f.b2 * x2 - f.a1 * y1 - f.a2 * y2; x2 = x1; x1 = xi; y2 = y1; y1 = v; y[i] = v + f.dc * c; }
            return y;
        }
        private static void reverse(double[] y) { for (int i = 0, j = y.length - 1; i < j; i++, j--) { double t = y[i]; y[i] = y[j]; y[j] = t; } }
    }

    /** One log line for a packet. 0.108.0: r_amp_med (median single-beat R, uV as recorded), r_iqr (its IQR, uV), r_spread (IQR / |median|), win (beat windows carried), ver (wire version) at the end. */
    static String line(LeadPacket p) {
        if (p == null) return "none (" + why + ")";
        double[] st = LeadHistory.ampStats(p);
        return String.format(java.util.Locale.US, "run=%s copy=%s key=%s lead=%s sign=%+d hr=%.1f clean=%d noise_uV=%.1f lead_on=%.3f strap_start=%.3f uv_per_count=%.5f bytes=%d",
                p.run, p.letter, p.key(), SixLead.leadOf(p.role), p.rSign, p.hr, p.cleanBeats, p.noiseUv, p.leadOnShare, p.strapStart, p.uvPerCount, p.toBytes().length)
                + String.format(java.util.Locale.US, " r_amp_med=%.0f r_iqr=%.0f r_spread=%.3f win=%d ver=%d", st[1], st[2] - st[0], LeadHistory.spread(p), p.winN, p.hasExt() ? 2 : 1);
    }

    /** 0.108.0: the largest deflection (in the median beat's R direction; either way when that is 0) within 10 ms of the apex of one beat window, from the window's own baseline (median of -320 to -200 ms), uV. */
    static double rAmp(double[] w, int rSign) {
        double base = median(Arrays.copyOfRange(w, PRE - 160, PRE - 100)), best = 0, bestScore = Double.NEGATIVE_INFINITY;
        for (int k = PRE - 5; k <= PRE + 5; k++) {
            double v = w[k] - base, score = rSign > 0 ? v : rSign < 0 ? -v : Math.abs(v);
            if (!Double.isNaN(v) && score > bestScore) { best = v; bestScore = score; }
        }
        return best;
    }
}
