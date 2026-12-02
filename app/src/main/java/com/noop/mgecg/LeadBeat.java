package com.noop.mgecg;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;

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

    /** The packet of this copy, or null (why says why). frames = the live raw frames of the reading; run / letter / role / triAt / startMs go into the packet as given. */
    static LeadPacket build(List<byte[]> frames, String run, String letter, String role, long triAt, long startMs) {
        why = "";
        try {
            // one frame per counter, in counter order (as the strip lays them out)
            HashMap<Long, byte[]> by = new HashMap<>();
            if (frames != null) for (byte[] f : frames) if (f != null && f.length == 1584) by.put(ProAnalysis.u32(f, 11), f);
            List<byte[]> recs = new ArrayList<>(by.values());
            recs.sort((a, b) -> Long.compare(ProAnalysis.u32(a, 11), ProAnalysis.u32(b, 11)));
            if (recs.size() < 20) { why = "only " + recs.size() + " live frames"; return null; }
            double[] clk = ReadingPull.sampleClock(recs);
            EcgR16Analyzer.Strip s = EcgR16Analyzer.stripQuiet(recs);
            int n = s.rawUv.length;
            if (n == 0 || s.beats.length < MIN_BEATS) { why = "only " + s.beats.length + " beats found"; return null; }
            // the strap time of every second of the grid (NaN where the frame is missing) and of the first sample
            long first = ProAnalysis.u32(recs.get(0), 11); int nSec = n / FS;
            double[] secT = new double[nSec]; Arrays.fill(secT, Double.NaN);
            double strapStart = Double.NaN; long on = 0, tot = 0;
            for (int i = 0; i < recs.size(); i++) {
                byte[] f = recs.get(i); long idx = ProAnalysis.u32(f, 11) - first; int cnt = Math.min(500, ProAnalysis.u16(f, 32));
                if (idx >= 0 && idx < nSec) secT[(int) idx] = clk[i];
                if (cnt > 0 && Double.isNaN(strapStart)) strapStart = clk[i];
                for (int k = 0; k < cnt; k++) { tot++; if ((f[34 + 3 * k] & 0x80) != 0) on++; }
            }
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
            return p;
        } catch (Throwable t) { why = "error " + t; return null; }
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
