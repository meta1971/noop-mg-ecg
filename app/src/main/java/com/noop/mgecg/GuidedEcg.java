package com.noop.mgecg;

// FILE VERSION 0.147.0 (19 Dec 2026): (FINAL RISK-2, REVIEW-CODE-2, 20 Dec) an exercise run's phases keep their beat intervals by the local rule only (in range, within +-12 % of the sliding median of the 9 around each, not next to a dropped one; keptRr(rr, true), measure(..., exercise)): the phase-median +-20 % rule dropped the beats at both ends of a heart-rate ramp. Breath-hold runs keep the accepted rule (keptRr(rr) / measure(ph, c, t, f) unchanged).
// FILE VERSION 0.147.0 (19 Dec 2026): (B1, X1) NEW. GUIDED ECG on the GuidedRun framework (runs H = breath hold breathing out, I = breathing in, X = exercise; tap-ended steps in GuidedRun):
//   this class holds the plan numbers and safety lines GuidedRun's defs use, the phase times the run marked (BH_ / EX_ START / END from its cues and the tap), the notes, the live samples
//   of the reading (Recorder, fed by Live500 only while such a run records) and the result card per phase. Pure Java (no Android), tested off the phone. No strap command beyond the reading.
//   B1: phases BREATH / HOLD / RECOVERY: heart rate, R-R range and RMSSD (H10 if it recorded, else OUR beats from the reading's samples), the lead's R amplitude and its beat-to-beat CV,
//      T amplitude; frontal axis (atan2((I + 2 III) / sqrt 3, I)) and T axis (research) only when lead I and lead III ran together (axisI3 given): a single strap shows neither.
//   X1: phases STILL / MOVE / RECOVERY: heart rate from our beats against the H10, beats found, live SNR (LiveSnr's definition), contact losses (count, seconds).
//   The strap gives ONE verdict per reading (its window is about 7-37 s, the breathe-normally / sit-still phase): shown once, with that window, in the app's own words (StrapVerdict).
// FILE VERSION 0.148.0 (21 Dec 2026): (C) the guided card's strap result in StrapWords.label (IFU-aligned words); the exercise result-4 label unchanged.      // (after the 0.147.0 header: Build147Test checks it starts the file)
final class GuidedEcg {
    static final int BH_OUT = 1, BH_IN = 2, EX = 3;
    static final String[] EX_TYPES = { "Cycling, arm resting", "Marching on the spot", "Squats", "Arm moving", "Other" };
    static final int BH_HOLD_AT = 45, BH_HOLD_MAX = 30, BH_END_S = 120;
    static final int EX_MOVE_AT = 30, EX_MOVE_MAX = 90, EX_END_S = 180;
    static final String SAFETY_BH = "Sit down. Hold gently, don't strain. Stop if you feel dizzy.", SAFETY_EX = "Stop if you get chest pain, feel faint or unusually short of breath. If chest pain does not ease within a few minutes of stopping, call 999.";
    static final String TAP_BH = "Breathing again", TAP_EX = "Stopped";
    static final int FS = 500;

    final int kind; final String exType;
    long t0Ms = -1L, actStartMs = -1L, actEndMs = -1L, stopMs = -1L;

    GuidedEcg(int kind, String exType) { this.kind = kind; this.exType = kind == EX ? (exType == null || exType.isEmpty() ? "Other" : exType) : ""; }

    boolean breath() { return kind == BH_OUT || kind == BH_IN; }
    int actAt() { return breath() ? BH_HOLD_AT : EX_MOVE_AT; }
    int actMax() { return breath() ? BH_HOLD_MAX : EX_MOVE_MAX; }
    int endS() { return breath() ? BH_END_S : EX_END_S; }
    String title() { return breath() ? "Breath hold (" + (kind == BH_IN ? "breathe in" : "breathe out") + ")" : "Exercise ECG: " + exType; }
    String safety() { return breath() ? SAFETY_BH : SAFETY_EX; }
    String tapLabel() { return breath() ? TAP_BH : TAP_EX; }
    String[] phaseNames() { return breath() ? new String[] { "BREATH", "HOLD", "RECOVERY" } : new String[] { "STILL", "MOVE", "RECOVERY" }; }
    /** guided_ecg note value: H-out / H-in / X (no lead-run code: the lead link never carries it; a lead run L1 is noted as guided_ecg_layout L1). */
    String code() { return kind == BH_IN ? "H-in" : kind == BH_OUT ? "H-out" : "X"; }

    void start(long t0) { t0Ms = t0; actStartMs = -1L; actEndMs = -1L; stopMs = -1L; }

    /** The run's phase marks (phone ms), from GuidedRun's cues: BH_START / EX_START at the active step's cue, BH_END / EX_END at the tap or its maximum. */
    void mark(String mark, long nowMs) { if (mark == null) return; if (mark.endsWith("_START")) actStartMs = nowMs; else if (mark.endsWith("_END")) actEndMs = nowMs; }
    /** The run id of GuidedRun for this kind (H / I / X) and back. */
    String runId() { return kind == BH_IN ? "I" : kind == BH_OUT ? "H" : "X"; }
    static int kindOf(String runId) { return "H".equals(runId) ? BH_OUT : "I".equals(runId) ? BH_IN : "X".equals(runId) ? EX : 0; }

    /** The notes of the run {key, value}: guided_ecg, BH_START / BH_END or EX_START / EX_END / EX_TYPE (phone ms). */
    java.util.List<String[]> notes(boolean l1) {
        java.util.List<String[]> o = new java.util.ArrayList<String[]>();
        o.add(new String[] { "guided_ecg", code() });
        if (l1) o.add(new String[] { "guided_ecg_layout", "L1" });
        String a = breath() ? "BH_" : "EX_";
        if (actStartMs > 0) o.add(new String[] { a + "START", Long.toString(actStartMs) });
        if (actEndMs > 0) o.add(new String[] { a + "END", Long.toString(actEndMs) });
        if (!breath()) o.add(new String[] { "EX_TYPE", exType.replace(',', ';') });
        return o;
    }

    /** Phase windows in phone ms {start, end}: before / during / after the active phase (end = stopMs or the end of the plan). */
    long[][] phases(long endMs) {
        long a = actStartMs > 0 ? actStartMs : t0Ms + actAt() * 1000L, b = actEndMs > 0 ? actEndMs : a + actMax() * 1000L, e = endMs > 0 ? endMs : t0Ms + endS() * 1000L;
        return new long[][] { { t0Ms, Math.min(a, e) }, { Math.min(a, e), Math.min(b, e) }, { Math.min(b, e), e } };
    }

    // ------------------------------------------------------------------ the reading's live samples (fed by Live500 only while a guided ECG runs)
    static final class Recorder {
        private int[] cnt = new int[0]; private byte[] tag = new byte[0]; private long[] ms = new long[0]; private int[] frm = new int[0];      // FIX-B review NIT 12: allocated in begin(), not at class load in every copy
        private int n, frames; volatile boolean on; int lastResult, lastHr;
        synchronized void begin() { n = 0; frames = 0; lastResult = 0; lastHr = 0; if (cnt.length == 0) { cnt = new int[FS * 200]; tag = new byte[FS * 200]; ms = new long[FS * 200]; frm = new int[FS * 200]; } on = true; }
        synchronized void end() { on = false; }
        int size() { return n; }
        /** One live R16 frame; its samples are the second before arrivalMs (2 ms apart). */
        void feedFrame(byte[] f, long arrivalMs) {
            if (!on || f == null || f.length < 34) return;
            int m = (f[32] & 0xFF) | ((f[33] & 0xFF) << 8);
            if (m < 1 || m > 500 || f.length < 34 + 3 * m) return;
            int[] c = new int[m]; byte[] t = new byte[m];
            for (int k = 0; k < m; k++) { int b0 = f[34 + 3 * k] & 0xFF, b1 = f[35 + 3 * k] & 0xFF, b2 = f[36 + 3 * k] & 0xFF; int raw = ((b0 & 3) << 16) | (b1 << 8) | b2; if ((raw & 0x20000) != 0) raw -= 0x40000; c[k] = raw; t[k] = (byte) b0; }
            feed(c, t, m, arrivalMs, f[23] & 0xFF, f[27] & 0xFF);
        }
        synchronized void feed(int[] c, byte[] t, int m, long arrivalMs, int result, int hrByte) {
            if (!on) return;
            if (result != 0) { lastResult = result; lastHr = hrByte; }
            long first = arrivalMs - 2L * m;
            for (int k = 0; k < m; k++) {
                if (n == cnt.length) { int L = Math.max(FS * 200, cnt.length * 2); cnt = java.util.Arrays.copyOf(cnt, L); tag = java.util.Arrays.copyOf(tag, L); ms = java.util.Arrays.copyOf(ms, L); frm = java.util.Arrays.copyOf(frm, L); }
                cnt[n] = c[k]; tag[n] = t[k]; ms[n] = first + 2L * k; frm[n] = frames; n++;
            }
            frames++;
        }
        synchronized int[] range(long fromMs, long toMs) { int a = 0; while (a < n && ms[a] < fromMs) a++; int b = a; while (b < n && ms[b] < toMs) b++; return new int[] { a, b }; }
        synchronized int[] counts(int a, int b) { return java.util.Arrays.copyOfRange(cnt, a, b); }
        synchronized byte[] tags(int a, int b) { return java.util.Arrays.copyOfRange(tag, a, b); }
        synchronized int[] frames(int a, int b) { return java.util.Arrays.copyOfRange(frm, a, b); }
    }

    // ------------------------------------------------------------------ the result card
    static final class Phase {
        String name; double s0, s1; int beats = 0; double hr = Double.NaN, rrMin = Double.NaN, rrMax = Double.NaN, rmssd = Double.NaN; String src = "";
        int kept;      // SMOKE-1 F2: kept intervals (our beats)
        double h10Hr = Double.NaN, ecgHr = Double.NaN; double rAmp = Double.NaN, rCv = Double.NaN, tAmp = Double.NaN; double snr = Double.NaN; int lossN; double lossS;
    }

    /** Per phase from the recorder's samples and the H10 beats {time s since t0, rr ms} (may be null). */
    java.util.List<Phase> analyse(Recorder rec, double[][] h10, long endMs) {
        java.util.List<Phase> out = new java.util.ArrayList<Phase>();
        long[][] w = phases(endMs); String[] nm = phaseNames();
        for (int p = 0; p < 3; p++) {
            Phase ph = new Phase(); ph.name = nm[p]; ph.s0 = (w[p][0] - t0Ms) / 1000.0; ph.s1 = (w[p][1] - t0Ms) / 1000.0;
            int[] r = rec.range(w[p][0], w[p][1]);
            measure(ph, rec.counts(r[0], r[1]), rec.tags(r[0], r[1]), rec.frames(r[0], r[1]), !breath());      // FINAL RISK-2: an exercise run keeps its intervals by the local rule only
            if (h10 != null) {
                java.util.List<Double> rr = new java.util.ArrayList<Double>();
                java.util.List<Double> all = new java.util.ArrayList<Double>();      // FIX-B review NIT 15: an out-of-range interval breaks the pairs (NaN), it is not jumped over
                for (double[] b : h10) if (b[0] >= ph.s0 && b[0] < ph.s1) { boolean ok = b[1] >= 300 && b[1] <= 2000; if (ok) rr.add(b[1]); all.add(ok ? b[1] : Double.NaN); }
                if (rr.size() >= 5) {
                    double[] v = new double[rr.size()]; for (int i = 0; i < v.length; i++) v[i] = rr.get(i);
                    double[] va = new double[all.size()]; for (int i = 0; i < va.length; i++) va[i] = all.get(i);
                    ph.h10Hr = 60000.0 / mean(v);
                    if (breath()) { ph.src = "H10"; ph.hr = ph.h10Hr; ph.rrMin = min(v); ph.rrMax = max(v); ph.rmssd = rmssdPairs(va); }
                }
            }
            out.add(ph);
        }
        return out;
    }

    /** Beats, R / T amplitude, R CV, SNR and contact losses of one phase's samples; HR / R-R / RMSSD from our beats (the H10 may replace them for a breath hold). The breath-hold rule. */
    static void measure(Phase ph, int[] c, byte[] t, int[] f) { measure(ph, c, t, f, false); }
    /** As above; exercise = an exercise run's phase (FINAL RISK-2: keptRr without the phase-median rule, so a heart-rate ramp keeps its ends). */
    static void measure(Phase ph, int[] c, byte[] t, int[] f, boolean exercise) {
        int n = c.length; boolean[] bad = new boolean[n]; int run = 0; int off = 0;
        for (int i = 0; i < n; i++) {
            boolean lo = (t[i] & 0x80) == 0; bad[i] = lo || (t[i] & 0x40) != 0 || Math.abs(c[i]) >= LiveSnr.RAIL;
            if (lo) { off++; run++; } else { if (run >= 250) ph.lossN++; run = 0; }
        }
        if (run >= 250) ph.lossN++;
        ph.lossS = off / (double) FS;
        if (n < 5 * FS) return;
        double[] raw = new double[n]; for (int i = 0; i < n; i++) raw[i] = c[i];
        double[] k = LiveSnr.detect(raw, bad);
        ph.beats = k.length;
        if (k.length >= 3) {
            double[] all = new double[k.length - 1]; for (int i = 1; i < k.length; i++) all[i - 1] = (k[i] - k[i - 1]) * 1000.0 / FS;
            double[] ra0 = keptRr(all, exercise); double[] rr = finite(ra0);      // SMOKE-1 F2: intervals within +-20 % of the phase median only (an extra or missed detection is left out), RMSSD over consecutive kept pairs (NIT 15); FINAL RISK-2: exercise by the local rule only
            ph.kept = rr.length;
            if (rr.length >= MIN_KEPT) { ph.ecgHr = 60000.0 / median(rr); ph.hr = ph.ecgHr; ph.rrMin = min(rr); ph.rrMax = max(rr); ph.rmssd = rmssdPairs(ra0); ph.src = "strap ECG beats"; }      // HR from the median interval; under MIN_KEPT kept intervals: '-'
            double[] x = LiveSnr.interpBad(raw, bad); for (int i = 0; i < n; i++) x[i] *= ScaleSettingUv.uv();
            double[] wv = LiveSnr.sosfiltfilt(LiveSnr.BP_05_40, x);
            double[] ra = new double[k.length], ta = new double[k.length]; int q = 0;
            for (double kk : k) {
                int a = (int) Math.rint(kk); if (a - 125 < 0 || a + 200 >= n) continue;
                boolean b = false; for (int i = a - 125; i <= a + 200; i++) if (bad[i]) { b = true; break; } if (b) continue;
                double base = LiveSnr.median(java.util.Arrays.copyOfRange(wv, a - 125, a - 75));
                ra[q] = wv[a] - base; double tb = 0; for (int i = a + 75; i <= a + 200; i++) if (Math.abs(wv[i] - base) > Math.abs(tb)) tb = wv[i] - base; ta[q] = tb; q++;
            }
            if (q >= 3) {
                ra = java.util.Arrays.copyOf(ra, q); ta = java.util.Arrays.copyOf(ta, q);
                ph.rAmp = LiveSnr.median(ra.clone()); ph.tAmp = LiveSnr.median(ta.clone());
                double[] ab = new double[q]; for (int i = 0; i < q; i++) ab[i] = Math.abs(ra[i]);
                double mu = mean(ab), sd = 0; for (double v : ab) sd += (v - mu) * (v - mu); sd = Math.sqrt(sd / Math.max(1, q - 1)); ph.rCv = mu > 0 ? sd / mu : Double.NaN;
            }
        }
        ph.snr = LiveSnr.snrOf(c, t, f, n);
    }

    /** Frontal axis in degrees from the net amplitudes of lead I and lead III (theta = atan2(2 III + I, sqrt(3) I)); NaN when either is missing. */
    static double axisDeg(double leadI, double leadIII) {
        if (Double.isNaN(leadI) || Double.isNaN(leadIII) || (leadI == 0 && leadIII == 0)) return Double.NaN;
        return Math.toDegrees(Math.atan2(2 * leadIII + leadI, Math.sqrt(3) * leadI));
    }

    /** The strap's result in the app's own words (StrapVerdict.category: one label across screens; result 5 = 'High heart rate, no AFib detected' at 100-150 bpm). */
    static String strapResult(int result, int hrByte) { return strapResult(result, hrByte, false); }
    /** exercise = an exercise card: a result 4 at 100-200 bpm reads 'Irregular at a high rate (research label, not a diagnosis)' (result 4 also comes on regular hearts at 72-112 bpm, AUDIT-ECG), never 'AFib with high heart rate'. */
    static String strapResult(int result, int hrByte, boolean exercise) {
        if (result == 0) return "no verdict";
        try {
            // was: String w = exercise && result == 4 && hrByte >= 100 && hrByte <= 200 ? EX_RESULT4 : StrapVerdict.label147(result, Math.max(0, hrByte));      // 0.148.0 C (was)
            String w = exercise && result == 4 && hrByte >= 100 && hrByte <= 200 ? EX_RESULT4 : StrapWords.label(result, Math.max(0, hrByte));      // 0.148.0 C: the IFU-aligned label
            return w + " (result " + result + (hrByte > 0 ? ", heart rate " + hrByte + " bpm" : "") + ")";
        } catch (Throwable e) { return "result " + result; }
    }
    static final String EX_RESULT4 = "Irregular at a high rate (research label, not a diagnosis)";
    /** The strap's one verdict window in words (its last 30 frames before the verdict, about 7-37 s without a reset). */
    String verdictWindow() { return breath() ? "its window is about 7-37 s: the breathe-normally phase, not the hold" : "its window is about 7-37 s: mostly the sit-still phase"; }

    /** The card's lines: title, safety, one block per phase. lead = 'I' / 'III' / '-I' / '' (the strap's lead), otherAxis = the other hold kind's last HOLD axis (NaN none), axisI3 = per phase
     *  {lead I amplitude, lead III amplitude, lead I T, lead III T} when a second lead is there (null for a single strap). */
    String card(java.util.List<Phase> ps, int result, int hrByte, String lead, double[][] axisI3, double otherAxis) {
        java.util.Locale L = java.util.Locale.UK; StringBuilder b = new StringBuilder();
        b.append(title().toUpperCase(L)).append("\n").append(safety());
        double holdAxis = Double.NaN;
        for (int p = 0; p < ps.size(); p++) {
            Phase ph = ps.get(p);
            b.append("\n\n").append(ph.name).append(String.format(L, "  (%.0f-%.0f s)", ph.s0, ph.s1));
            if (breath()) {
                b.append("\nHeart rate ").append(f0(ph.hr)).append(" bpm, R-R ").append(f0(ph.rrMin)).append("-").append(f0(ph.rrMax)).append(" ms, RMSSD ").append(f0(ph.rmssd)).append(" ms").append(ph.src.isEmpty() ? "" : " (" + ph.src + ")");
                b.append("\nLead ").append(lead.isEmpty() ? "of this strap" : lead).append(": R ").append(f0(ph.rAmp)).append(" uV, beat-to-beat CV ").append(Double.isNaN(ph.rCv) ? "-" : String.format(L, "%.1f %%", 100 * ph.rCv)).append(", T ").append(f0(ph.tAmp)).append(" uV");
                if (axisI3 != null && p < axisI3.length) {      // lead I and lead III together (straps A and C, L1): a single strap shows no axis
                    double ax = axisDeg(axisI3[p][0], axisI3[p][1]), tx = axisDeg(axisI3[p][2], axisI3[p][3]);
                    if (p == 1) holdAxis = ax;
                    b.append("\nFrontal axis ").append(Double.isNaN(ax) ? "-" : f0(ax) + " deg").append(", T axis (research) ").append(Double.isNaN(tx) ? "-" : f0(tx) + " deg");
                }
            } else {
                b.append("\nHeart rate: strap ECG ").append(f0(ph.ecgHr)).append(" bpm, H10 ").append(Double.isNaN(ph.h10Hr) ? "not recording" : f0(ph.h10Hr) + " bpm").append("; beats found ").append(ph.beats);
                b.append("\nLive SNR ").append(Double.isNaN(ph.snr) ? "-" : String.format(L, "%.1f", ph.snr)).append(Double.isNaN(ph.snr) ? "" : ph.snr < LiveSnr.LOW ? " (under 12: likely unreadable)" : ph.snr >= LiveSnr.HIGH ? " (30 or more: clean)" : " (12-30)");
                b.append("; contact lost ").append(ph.lossN).append(ph.lossN == 1 ? " time, " : " times, ").append(String.format(L, "%.1f s", ph.lossS));
            }
        }
        if (breath() && !Double.isNaN(holdAxis) && !Double.isNaN(otherAxis))
            b.append("\n\nIn-hold minus out-hold axis: ").append(f0(kind == BH_IN ? holdAxis - otherAxis : otherAxis - holdAxis)).append(" deg");
        b.append("\n\nThe strap's own result (one per reading; ").append(verdictWindow()).append("): ").append(strapResult(result, hrByte, !breath())).append(".");
        return b.toString();
    }

    static String f0(double v) { return Double.isNaN(v) ? "-" : String.valueOf(Math.round(v)); }
    static double mean(double[] v) { double s = 0; for (double x : v) s += x; return v.length == 0 ? Double.NaN : s / v.length; }
    static double min(double[] v) { double m = Double.POSITIVE_INFINITY; for (double x : v) m = Math.min(m, x); return v.length == 0 ? Double.NaN : m; }
    static double max(double[] v) { double m = Double.NEGATIVE_INFINITY; for (double x : v) m = Math.max(m, x); return v.length == 0 ? Double.NaN : m; }
    /** SMOKE-1 F2: kept intervals per phase before HR, R-R and RMSSD are shown (fewer: '-'). */
    static final int MIN_KEPT = 10;
    /** SMOKE-1 F2: the kept intervals, others NaN (a break: no RMSSD difference across them). Kept = in range (300-2000 ms), within +-20 % of the phase median of the in-range ones AND within
     *  +-12 % of the local median of the 9 around it, and not next to a dropped one (an extra or early detection leaves a short + long pair; the report's NN path drops both too).
     *  Held check (SMOKE-1 harness, 224 clean result-1 readings, 573 breath-hold-shaped phases): phase / report RMSSD median 1.00, over 2x (and +15 ms) 0.9 % of phases (was 33.7 %), 7 phases '-'.
     *  This is the breath-hold rule (keptRr(rr, false)). */
    static double[] keptRr(double[] rr) { return keptRr(rr, false); }
    /** FINAL (REVIEW-CODE-2 RISK-2): exercise = an exercise run's phase (STILL / MOVE / RECOVERY): the heart rate ramps (e.g. 70 -> 120 -> 70 bpm), so the phase-median +-20 % rule would drop
     *  the beats at both ends of the ramp; an exercise phase keeps an interval when it is in range, within +-12 % of the local (sliding) median of the 9 around it and not next to a dropped one.
     *  The breath-hold rule (exercise false) is unchanged. */
    static double[] keptRr(double[] rr, boolean exercise) {
        int n = rr == null ? 0 : rr.length; double[] in = new double[n], a = new double[n], o = new double[n]; if (n == 0) return o;
        int m = 0; double[] v = new double[n];
        for (int i = 0; i < n; i++) { boolean ok = rr[i] >= 300 && rr[i] <= 2000; in[i] = ok ? rr[i] : Double.NaN; if (ok) v[m++] = rr[i]; }
        double pm = m > 0 ? median(java.util.Arrays.copyOf(v, m)) : Double.NaN;
        for (int i = 0; i < n; i++) {
            double d = in[i]; if (Double.isNaN(d) || (!exercise && Math.abs(d - pm) > 0.2 * pm)) { a[i] = Double.NaN; continue; }
            double lm = median(finite(java.util.Arrays.copyOfRange(in, Math.max(0, i - 4), Math.min(n, i + 5))));
            a[i] = Math.abs(d - lm) <= 0.12 * lm ? d : Double.NaN;
        }
        for (int i = 0; i < n; i++) o[i] = Double.isNaN(a[i]) || (i > 0 && Double.isNaN(a[i - 1])) || (i + 1 < n && Double.isNaN(a[i + 1])) ? Double.NaN : a[i];
        return o;
    }
    static double[] finite(double[] x) { double[] o = new double[x.length]; int n = 0; for (double v : x) if (!Double.isNaN(v)) o[n++] = v; return java.util.Arrays.copyOf(o, n); }
    static double median(double[] x) { if (x.length == 0) return Double.NaN; double[] s = x.clone(); java.util.Arrays.sort(s); int m = s.length / 2; return s.length % 2 == 1 ? s[m] : (s[m - 1] + s[m]) / 2.0; }
    /** FIX-B review NIT 15: RMSSD over pairs of consecutive intervals that are both valid (NaN = an interval left out: no difference across it); NaN with no pair. */
    static double rmssdPairs(double[] rr) { double s = 0; int n = 0; for (int i = 1; i < rr.length; i++) if (!Double.isNaN(rr[i]) && !Double.isNaN(rr[i - 1])) { double d = rr[i] - rr[i - 1]; s += d * d; n++; } return n == 0 ? Double.NaN : Math.sqrt(s / n); }
    static double rmssd(double[] rr) { if (rr.length < 2) return Double.NaN; double s = 0; for (int i = 1; i < rr.length; i++) s += (rr[i] - rr[i - 1]) * (rr[i] - rr[i - 1]); return Math.sqrt(s / (rr.length - 1)); }

    /** The microvolt scale for the amplitudes (the app's one setting; 0.06358 when it cannot be read, e.g. off the phone). */
    static final class ScaleSettingUv { static double uv() { try { double v = ScaleSetting.uv(); return v > 0.02 && v < 0.2 ? v : 0.06358; } catch (Throwable e) { return 0.06358; } } }
}
