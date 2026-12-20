package com.noop.mgecg;
// FILE VERSION 0.146.0 (18 Dec 2026): (BATTERY) NEW, pure Java (no Android). The ECG research battery's signals: a port of the ecgplan generator gen.py and its designs.py
//   (48 kHz mono 16-bit, 1 mV = 0.001 of full scale, cap 0.0041 FS, every beat time exact to the sample) WITH the ECGV fixes of 18 Dec: S1 / S2 step at the intended
//   second (designs.py placed it 4 s late, sign error); Q2 regular RR 845 ms beside Q1 (Q1 alone cannot split floor-on-8-ms from round-on-2-ms); P1's 2.0x / 2.5x pauses,
//   the last L1-L4 events and A1's x0.2 block inside the strap's scoring window; F1-F3 CV 0.20 measured inside that window. Each design records its purpose, the rules it
//   tests and its truth beat times. Nothing here plays or writes anything: SimLabSheet plays a Signal (fill48), BatteryRunner saves the session WAV (pcm16).
// FILE VERSION 0.147.0 (19 Dec 2026): (L2) ECG DESIGNS: twelve new WAVs in all() (l2(): ECGLAB D4 detector threshold, search-back, refractory, HRV filter, HRV window, result 6 long-only, N rule, T0 / Lp, D119, AF, HR byte; ECGH10B drop rule p at R-R ratios 1.25-1.32 / 0.68-0.75) and their l2* makers for the other ladder values; each names its HypothesisBank item.

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

/**
 * Time bases (all INFERRED from ecgplan / ECGV, the scorer never relies on them: it measures the lag of every reading):
 *   track t  = seconds of the design (gen.py: first beat at 0.6 s); the audio file / stream starts LEAD_S = 1 s earlier (silence).
 *   o        = the stream second (from the reading's first R16 sample) at which audio sample 0 is heard; old phone: Play pressed within ~4 s of Start (o 0..4),
 *              this phone: the runner aims o at O_NOM (lead trim from the AudioTrack time stamps and the calibration of the previous readings).
 *   strap s  = stream s + MS0_S (contact from the first sample; StrapDecode.MS0).
 * The strap's windows (strap s): B = first beat after T (G7, T in (6.50, 6.61]) or one later (G8), so B ~ 6.5-7.1; N / n1 window [B, 30.289); result-6 window [B, B + 30].
 */
final class EcgDesigns {
    private EcgDesigns() {}

    static final int FS = 500, SR = 48000, UP = SR / FS, HALF = 10 * UP;
    static final double FS_PER_MV = 0.001, CAP = 0.0041, LEAD_S = 1.0, T0 = 0.6, KAISER_BETA = 5.0;
    static final double MS0_S = 0.541, O_NOM = 2.0, O_LO = 0.0, O_HI = 4.0, B_MIN_S = 6.5, B_MAX_S = 7.1, WIN_S = 30.0, N1_END_S = 30.289;
    /** Track-time range inside [B, 30.289) for every o in [O_LO, O_HI] (the n1 / N window), and inside [B, B + 30 s] (the result-6 window). */
    static final double T_WIN_LO = B_MAX_S - MS0_S - LEAD_S - O_LO, T_N1_HI = N1_END_S - MS0_S - LEAD_S - O_HI, T_B30_HI = B_MIN_S + WIN_S - MS0_S - LEAD_S - O_HI;
    /** The nominal window used to measure a design's statistics (o = O_NOM, B in the middle of its range). */
    static final double B_NOM_S = 0.5 * (B_MIN_S + B_MAX_S);
    /** Nominal R16 counts per mV at the app scale 0.06358 uV per count (gain-step designs); the strap's counts depend on the phone's real output level. */
    static final double COUNTS_PER_MV = 1000.0 / 0.06358;

    static double trackAt(double strapS, double o) { return strapS - MS0_S - LEAD_S - o; }
    static double strapAt(double trackS, double o) { return trackS + MS0_S + LEAD_S + o; }

    // ------------------------------------------------------------------ one design
    static final class Design {
        String id = "", title = "", purpose = "", params = "";
        String[] rules = new String[0];          // HypothesisBank item ids this design tests
        double[] bt = new double[0];             // truth beat times (track s)
        double[] amps;                           // per beat (null = all 1)
        double[][] sec;                          // per beat {h, d, w} secondary peak (null = none)
        double[] qrsW;                           // per beat QRS width factor (null = all 1; M1 only)
        double durS;                             // track length (gen.track: last beat + 2 s)
        double playS;                            // seconds of track played (<= durS)
        boolean changed;                         // differs from designs.py (an ECGV fix or a new design)
        boolean audio = true;                    // false: a cue-only step (body, cell steps): nothing is played
        boolean thisPhoneOnly;                   // placement needs this phone's own playback (lead trim)
        double oDesign = O_NOM;                  // the o its placement assumed
        double[] events = new double[0];         // track times of its probe events (placement checks, truth file)
        final List<double[]> tones = new ArrayList<>();   // {start s, end s, Hz, peak mV} (gain-step designs)
        final List<double[]> noise = new ArrayList<>();   // {start s, end s, rms mV, seed} band-limited bursts
        int beats() { return bt.length; }
        /** A copy sharing the (never changed) arrays: a step may set its own playS without touching the cached design. */
        Design copy() {
            Design c = new Design(); c.id = id; c.title = title; c.purpose = purpose; c.params = params; c.rules = rules; c.bt = bt; c.amps = amps; c.sec = sec; c.qrsW = qrsW; c.durS = durS; c.playS = playS;
            c.changed = changed; c.audio = audio; c.thisPhoneOnly = thisPhoneOnly; c.oDesign = oDesign; c.events = events; c.tones.addAll(tones); c.noise.addAll(noise); return c;
        }
        double amp(int i) { return amps == null || i >= amps.length ? 1.0 : amps[i]; }
    }

    // ------------------------------------------------------------------ gen.py, ported exactly
    private static double g(double t, double c, double s, double a) { double u = (t - c) / s; return a * Math.exp(-0.5 * (u * u)); }

    /** gen.beat: one PQRST at t = 0 (s), mV. h = secondary peak height as a fraction of R at delay d (s), width w (s). qrs = QRS width factor. */
    static double beat(double t, double amp, double h, double d, double w, double qrs) {
        double y = g(t, -0.160, 0.025, 0.12) + g(t, -0.025, 0.008 * qrs, -0.10) + g(t, 0.0, 0.010 * qrs, 1.0) + g(t, 0.025, 0.008 * qrs, -0.25) + g(t, 0.280, 0.045, 0.30);
        if (h != 0) y = y + g(t, d, w, h);
        return amp * y;
    }
    static double beat(double t, double amp, double h, double d, double w) { return beat(t, amp, h, d, w, 1.0); }

    /** gen.track without noise: mV at 500 Hz, dur = last beat + 2 s when dur <= 0. */
    static double[] track(double[] bt, double[] amps, double[][] sec, double[] qrsW, double dur) {
        int n = bt.length; if (n == 0 && dur <= 0) return new double[0];
        if (dur <= 0) dur = bt[n - 1] + 2.0;
        int N = (int) (dur * FS); double[] y = new double[N];
        for (int k = 0; k < n; k++) {
            double lo = bt[k] - 0.4, hi = bt[k] + 0.7, a = amps == null || k >= amps.length ? 1.0 : amps[k];
            double h = 0, d = 0.30, w = 0.010; if (sec != null && k < sec.length && sec[k] != null) { h = sec[k][0]; d = sec[k][1]; w = sec[k][2]; }
            double q = qrsW == null || k >= qrsW.length ? 1.0 : qrsW[k];
            int i0 = Math.max(0, (int) Math.floor(lo * FS) - 1), i1 = Math.min(N - 1, (int) Math.ceil(hi * FS) + 1);
            for (int i = i0; i <= i1; i++) { double t = i / (double) FS; if (t > lo && t < hi) y[i] += beat(t - bt[k], a, h, d, w, q); }
        }
        return y;
    }

    static double[] rrToTimes(double[] rr, double t0) { double[] t = new double[rr.length + 1]; double c = 0; t[0] = t0 + 0.0; for (int i = 0; i < rr.length; i++) { c += rr[i]; t[i + 1] = t0 + c; } return t; }
    static double[] rrToTimes(double[] rr) { return rrToTimes(rr, T0); }
    static double[] regular(double rr, int n) { double[] a = new double[n]; Arrays.fill(a, rr); return a; }
    private static void addN(List<Double> l, double v, int n) { for (int i = 0; i < n; i++) l.add(v); }
    private static double[] arr(List<Double> l) { double[] a = new double[l.size()]; for (int i = 0; i < a.length; i++) a[i] = l.get(i); return a; }
    /** gen.isolated: single off intervals (one interval off per event), gap normal intervals between events. */
    static double[] isolated(double base, double[] devs, int gap, int lead, int tail) {
        List<Double> rr = new ArrayList<>(); addN(rr, base, lead);
        for (double d : devs) { rr.add(base * (1 + d)); addN(rr, base, gap); }
        addN(rr, base, tail); return arr(rr);
    }
    /** gen.pairs: EL = early-late (premature + compensatory), LE = late-early. */
    static double[] pairs(double base, double[] devs, boolean el, int gap, int lead, int tail) {
        List<Double> rr = new ArrayList<>(); addN(rr, base, lead);
        for (double d : devs) { double a = el ? 1 - d : 1 + d, b = el ? 1 + d : 1 - d; rr.add(base * a); rr.add(base * b); addN(rr, base, gap); }
        addN(rr, base, tail); return arr(rr);
    }
    /** gen.step: rr1 until t_step, then rr2, up to dur. */
    static double[] step(double rr1, double rr2, double tStep, double dur, double t0) {
        List<Double> t = new ArrayList<>(); t.add(t0);
        while (t.get(t.size() - 1) < dur) { double l = t.get(t.size() - 1); t.add(l + (l < tStep ? rr1 : rr2)); }
        double[] d = new double[t.size() - 1]; for (int i = 0; i < d.length; i++) d[i] = t.get(i + 1) - t.get(i); return d;
    }
    static double[] step(double rr1, double rr2, double tStep, double dur) { return step(rr1, rr2, tStep, dur, T0); }

    /** gen.af_like on java.util.Random (numpy's generator is not reproduced): iid (rho 0) or AR(1) log-normal RR, exact CV over the whole list (population SD). */
    static double[] afLike(double base, double cv, int n, long seed, double rho) {
        Random r = new Random(seed); double s = Math.sqrt(Math.log(1 + cv * cv)); double[] e = new double[n];
        for (int i = 0; i < n; i++) e[i] = rho * (i > 0 ? e[i - 1] : 0) + Math.sqrt(1 - rho * rho) * r.nextGaussian();
        double[] x = new double[n]; for (int i = 0; i < n; i++) x[i] = Math.exp(s * e[i] - s * s / 2);
        double m = mean(x), sd = sd(x); for (int i = 0; i < n; i++) x[i] = base * (1 + cv * (x[i] - m) / sd);
        return x;
    }
    static double mean(double[] x) { double s = 0; for (double v : x) s += v; return x.length == 0 ? Double.NaN : s / x.length; }
    static double sd(double[] x) { double m = mean(x), s = 0; for (double v : x) s += (v - m) * (v - m); return Math.sqrt(s / x.length); }
    static double cv(double[] rr) { return sd(rr) / mean(rr); }
    /** gen.sd12: {SD1, SD2} (s). */
    static double[] sd12(double[] rr) {
        if (rr.length < 3) return new double[] { Double.NaN, Double.NaN };
        double[] d = new double[rr.length - 1]; for (int i = 0; i < d.length; i++) d[i] = rr[i + 1] - rr[i];
        double sd1 = sd(d) / Math.sqrt(2), v = sd(rr); double sd2 = Math.sqrt(Math.max(2 * v * v - sd1 * sd1, 0)); return new double[] { sd1, sd2 };
    }

    // ------------------------------------------------------------------ the 48 kHz stream (scipy resample_poly(x, 96, 1), window kaiser 5.0, ported exactly)
    private static double[] H;
    /** firwin(2 x 960 + 1, 1 / 96, window ('kaiser', 5.0)) x 96: the filter resample_poly designs for up = 96. */
    static synchronized double[] fir() {
        if (H != null) return H;
        int nt = 2 * HALF + 1; double alpha = 0.5 * (nt - 1), fc = 1.0 / UP; double[] h = new double[nt]; double i0b = i0(KAISER_BETA), s = 0;
        for (int i = 0; i < nt; i++) {
            double m = i - alpha, x = fc * m, sinc = x == 0 ? 1.0 : Math.sin(Math.PI * x) / (Math.PI * x), r = (i - alpha) / alpha;
            h[i] = fc * sinc * (i0(KAISER_BETA * Math.sqrt(1 - r * r)) / i0b); s += h[i];
        }
        for (int i = 0; i < nt; i++) h[i] = h[i] / s * UP;
        return H = h;
    }
    /** Modified Bessel function I0 (power series; |x| <= 5 here). */
    static double i0(double x) { double q = x * x / 4, t = 1, s = 1; for (int k = 1; k < 60; k++) { t *= q / ((double) k * k); s += t; if (t < 1e-18 * s) break; } return s; }

    /** A design ready to play: the 500 Hz track with LEAD_S of silence in front, and its 48 kHz form on demand. off48 = the lead trim (samples skipped, < 0 = held). */
    static final class Signal {
        final Design d; final double[] x; final int lead; final long n48; volatile long off48;
        Signal(Design d) { this.d = d; lead = (int) (LEAD_S * FS); double[] y = render(d); x = new double[lead + y.length]; System.arraycopy(y, 0, x, lead, y.length); n48 = (long) x.length * UP; }
        /** Samples to play (LEAD_S + playS). */
        long playSamples() { return Math.min(n48, Math.round((LEAD_S + d.playS) * SR)); }
        /** The 48 kHz value (mV) of sample k: sum over the 500 Hz samples i of x[i] h[k - 96 i + 960] (= scipy's upfirdn output after its own trim). */
        double mv48(long k) {
            double[] h = fir(); long a = (k - HALF + UP - 1) / UP, b = (k + HALF) / UP; if (k - HALF < 0) a = 0; if (b > x.length - 1) b = x.length - 1;
            double s = 0; for (long i = a; i <= b; i++) s += x[(int) i] * h[(int) (k - UP * i + HALF)];
            return s;
        }
        /** Seconds of silence left before the first sound at the read position (the lead trim must happen inside it). */
        double silenceLeftS(long pos) { double first = LEAD_S + firstSoundS(d); return first - (pos + off48) / (double) SR; }
    }
    /** Track second of the first sound of a design. */
    static double firstSoundS(Design d) {
        double t = Double.MAX_VALUE; if (d.bt.length > 0) t = d.bt[0] - 0.4;
        for (double[] tn : d.tones) t = Math.min(t, tn[0]); for (double[] z : d.noise) t = Math.min(t, z[0]);
        return t == Double.MAX_VALUE ? 0 : Math.max(0, t);
    }

    /** The design's 500 Hz track in mV: beats, then tone and noise segments added. */
    static double[] render(Design d) {
        double[] y = track(d.bt, d.amps, d.sec, d.qrsW, d.durS);
        if (y.length < (int) (d.durS * FS)) y = Arrays.copyOf(y, (int) (d.durS * FS));
        for (double[] tn : d.tones) { int a = (int) Math.round(tn[0] * FS), b = Math.min(y.length, (int) Math.round(tn[1] * FS)); for (int i = Math.max(0, a); i < b; i++) { double u = (i - a) / (double) FS, len = (b - a) / (double) FS; y[i] += tn[3] * edge(u, len) * Math.sin(2 * Math.PI * tn[2] * u); } }
        for (double[] z : d.noise) {
            int a = (int) Math.round(z[0] * FS), b = Math.min(y.length, (int) Math.round(z[1] * FS)); if (b <= a) continue;
            Random r = new Random((long) z[3]); double[] w = new double[b - a]; for (int i = 0; i < w.length; i++) w[i] = r.nextGaussian();
            w = ProDsp.filtfilt(w, ProDsp.bandPass(20, 150, FS)); double rms = 0; for (double v : w) rms += v * v; rms = Math.sqrt(rms / w.length);
            for (int i = 0; i < w.length; i++) { double u = i / (double) FS, len = w.length / (double) FS; y[a + i] += z[2] / rms * w[i] * edge(u, len); }
        }
        return y;
    }
    private static double edge(double u, double len) { double e = 0.01; return u < e ? 0.5 * (1 - Math.cos(Math.PI * u / e)) : len - u < e ? 0.5 * (1 - Math.cos(Math.PI * (len - u) / e)) : 1; }

    /** n float samples (full-scale units) from sample pos: the 48 kHz stream x 0.001, clamped at CAP (never reached by a checked design), plus +-1 LSB TPDF dither as gen.to_wav. */
    static void fill48(Signal s, float[] out, int n, long pos, Random rng) {
        long off = s.off48;
        for (int i = 0; i < n; i++) {
            long k = pos + i + off; double v = k < 0 || k >= s.n48 ? 0 : s.mv48(k) * FS_PER_MV;
            if (v > CAP) v = CAP; else if (v < -CAP) v = -CAP;
            if (rng != null) v += (rng.nextDouble() - rng.nextDouble()) / 32767.0;
            out[i] = (float) v;
        }
    }
    /** 16-bit little-endian bytes as gen.to_wav (round(x * 32767 + d), clipped); rng null = no dither (the fixture comparison). */
    static void pcm16(Signal s, byte[] out, int n, long pos, Random rng) {
        long off = s.off48;
        for (int i = 0; i < n; i++) {
            long k = pos + i + off; double x = k < 0 || k >= s.n48 ? 0 : s.mv48(k) * FS_PER_MV;
            double dv = rng == null ? 0 : rng.nextDouble() - rng.nextDouble();
            long q = (long) Math.rint(x * 32767 + dv);      // numpy round = half to even
            int v = (int) Math.max(-32768, Math.min(32767, q)); out[2 * i] = (byte) v; out[2 * i + 1] = (byte) (v >> 8);
        }
    }
    /** Largest |value| of the 48 kHz stream in full-scale units, every sample (the cap check of the tests). */
    static double peakFs(Signal s) {
        double mx = 0; long n = s.n48;
        for (long k = 0; k < n; k++) mx = Math.max(mx, Math.abs(s.mv48(k)));
        return mx * FS_PER_MV;
    }

    // ------------------------------------------------------------------ the designs
    private static Design make(String id, String title, String purpose, String[] rules, double[] bt, boolean changed) {
        Design d = new Design(); d.id = id; d.title = title; d.purpose = purpose; d.rules = rules; d.bt = bt; d.changed = changed;
        d.durS = bt.length == 0 ? 0 : bt[bt.length - 1] + 2.0; d.playS = d.durS; return d;
    }
    private static double[] devs(double... v) { return v; }
    private static double[] endTimes(double[] bt, double[] rr, double base, double tol) { List<Double> l = new ArrayList<>(); for (int i = 0; i < rr.length; i++) if (Math.abs(rr[i] / base - 1) > tol) l.add(bt[i + 1]); return arr(l); }
    private static double[] startTimes(double[] bt, double[] rr, double base, double tol) { List<Double> l = new ArrayList<>(); for (int i = 0; i < rr.length; i++) if (Math.abs(rr[i] / base - 1) > tol) l.add(bt[i]); return arr(l); }

    /** Every fixed design of the battery by id (insertion order = designs.py order, then the new ones). */
    static synchronized Map<String, Design> all() {
        if (ALL != null) return ALL;
        Map<String, Design> D = new LinkedHashMap<>();
        // Q1 (unchanged) and Q2 (NEW, ECGV): 2-ms beats round, 8-ms beats floor; Q1 RR 859 gives 35 under both, Q2 RR 845 splits them (floor-8 35, round-2 36 or 35 by the median's parity)
        put(D, make("Q1_rr859", "Q1 regular 859 ms", "Beat-time grid: N = 30000 / median under floor or round, 2-ms or 8-ms beats (N 34 = floor on 2 ms).", new String[] { "NRULE", "N1END", "ID119", "ID118" }, rrToTimes(regular(0.859, 60)), false));
        put(D, make("Q2_rr845", "Q2 regular 845 ms", "Beside Q1: floor on 8-ms beats gives 35, round on 2-ms beats 36 (35 on an odd interval count).", new String[] { "NRULE", "N1END", "ID119", "ID118" }, rrToTimes(regular(0.845, 60)), true));
        // S1 / S2 (FIXED): the 1000 -> 800 ms step at the intended strap second (designs.py: +4 s instead of - LEAD_S - o)
        for (double[] ss : new double[][] { { 20.7 }, { 17.5 } }) {
            String id = ss[0] == 20.7 ? "S1_step20p7" : "S2_step17p5"; double ts = trackAt(ss[0], O_NOM);
            Design d = make(id, (ss[0] == 20.7 ? "S1" : "S2") + " step at " + ss[0] + " s", "N window: a 1000 to 800 ms step at strap " + ss[0] + " s; N 30 vs 37 says which side of the window midpoint the step fell (window end 30289 or B + 30000).", new String[] { "NRULE", "ID119" }, rrToTimes(step(1.0, 0.8, ts, 55)), true);
            d.params = String.format(Locale.US, "step_track_s=%.3f", ts); d.events = new double[] { ts }; put(D, d);
        }
        // L1-L4 (FIXED): lead 10 -> 5 intervals, so every event sits in [B, 30.289) for o 0..4 s
        Object[][] L = { { "L1_short", isolated(1.0, devs(-.08, -.14, -.20, -.26, -.32), 3, 5, 24) }, { "L2_long", isolated(1.0, devs(.08, .14, .20, .26, .32), 3, 5, 24) },
                         { "L3_EL", pairs(1.0, devs(.10, .18, .26, .34), true, 3, 5, 24) }, { "L4_LE", pairs(1.0, devs(.10, .18, .26, .34), false, 3, 5, 24) } };
        for (Object[] l : L) {
            double[] rr = (double[]) l[1], bt = rrToTimes(rr); String id = (String) l[0];
            Design d = make(id, id.replace('_', ' '), "Drop rule (D119) and the RMSSD filter: isolated singles / pairs, 3 normal intervals apart, all inside [B, 30.289).", new String[] { "D119", "HRVF", "ID119" }, bt, true);
            d.events = startTimes(bt, rr, 1.0, 0.05); d.params = "lead=5;gap=3"; put(D, d);
        }
        // H1 / H2 / H3 (unchanged): secondary peak ramps
        int n = 9 * 8; double[] hs = new double[n]; for (int i = 0; i < n; i++) hs[i] = 0.30 + 0.025 * (i / 8);
        double[][] s1 = new double[n + 10][], s2 = new double[n + 10][];
        for (int i = 0; i < 10; i++) { s1[i] = new double[] { 0, .3, .01 }; s2[i] = new double[] { 0, .3, .01 }; }
        for (int i = 0; i < n; i++) { s1[10 + i] = new double[] { hsPy(i), .30, .010 }; s2[10 + i] = new double[] { hsPy(i), .30, .040 }; }
        Design h1 = make("H1_sec_narrow", "H1 narrow second peak ramp", "Detector ratio: a QRS-like second peak at +300 ms, 0.30 to 0.50 x R in 0.025 steps of 8 beats; live HR doubles at h*.", new String[] { "DET" }, rrToTimes(regular(1.0, n + 10)), false); h1.sec = s1; put(D, h1);
        Design h2 = make("H2_sec_broad", "H2 broad second peak ramp", "Energy against amplitude detector: the same ramp with a broad (T-like) peak.", new String[] { "DET" }, rrToTimes(regular(1.0, n + 10)), false); h2.sec = s2; put(D, h2);
        int nd = 7 * 8; double[][] s3 = new double[nd + 10][]; for (int i = 0; i < 10; i++) s3[i] = new double[] { 0, .3, .01 };
        for (int i = 0; i < nd; i++) s3[10 + i] = new double[] { .8, dsPy(i), .010 };
        Design h3 = make("H3_refractory", "H3 refractory ladder", "Refractory period: a 0.8 x R second peak at 120 to 360 ms after each beat, 8 beats per step.", new String[] { "REFR" }, rrToTimes(regular(1.0, nd + 10)), false); h3.sec = s3; put(D, h3);
        // A1 (FIXED): x1 block cut to 4 beats so the x0.2 block sits inside [B, B + 30]
        double[] am = new double[44]; for (int i = 0; i < 44; i++) am[i] = i < 4 ? 1 : i < 14 ? .5 : i < 24 ? .3 : i < 34 ? .2 : 1;
        Design a1 = make("A1_ampsteps", "A1 amplitude steps", "Threshold adaptation: x1 (4 beats), 0.5, 0.3, 0.2, 1 (10 beats each); missed beats and resets.", new String[] { "DET", "RESET" }, rrToTimes(regular(0.857, 44)), true);
        a1.amps = am; a1.events = new double[] { a1.bt[4], a1.bt[14], a1.bt[24], a1.bt[33] }; a1.params = "x1=4;x0.5=10;x0.3=10;x0.2=10;x1=10"; put(D, a1);
        // P1 (FIXED): pauses 6 normal beats apart, lead 6, so the 2.0x and 2.5x pauses sit inside [B, B + 30]
        double[] prr = isolated(0.857, devs(.3, .6, 1.0, 1.5), 6, 6, 24); double[] pbt = rrToTimes(prr);
        Design p1 = make("P1_pauses", "P1 pause ladder", "Reset trigger: single pauses 1.3 / 1.6 / 2.0 / 2.5 x, 6 normal beats apart, all inside [B, B + 30].", new String[] { "RESET" }, pbt, true);
        p1.events = startTimes(pbt, prr, 0.857, 0.05); p1.params = "lead=6;gap=6"; put(D, p1);
        // F1-F3 (FIXED): CV 0.20 exactly over the intervals inside the nominal window, SD1/SD2 near 1.8 / 1.0 / 0.45 there
        put(D, afDesign("F1_cv20_sd1hi", 0.20, -0.5, 1.8, 11)); put(D, afDesign("F2_cv20_iid", 0.20, 0.0, 1.0, 11)); put(D, afDesign("F3_cv20_sd2hi", 0.20, 0.7, 0.45, 11));
        // F4 (ported; java.util.Random, so the RR differ from numpy's): CV ladder 0.06 / 0.10 / 0.14, 25 intervals each
        double[] f4 = new double[75]; System.arraycopy(afLike(.8, .06, 25, 5, 0), 0, f4, 0, 25); System.arraycopy(afLike(.8, .10, 25, 6, 0), 0, f4, 25, 25); System.arraycopy(afLike(.8, .14, 25, 7, 0), 0, f4, 50, 25);
        put(D, make("F4_cvladder", "F4 CV ladder", "AF threshold: CV 0.06 / 0.10 / 0.14, 25 intervals each (exact CV per block).", new String[] { "AFRULE" }, rrToTimes(f4), false));
        // T1 / B1 (unchanged)
        List<Double> t1 = new ArrayList<>(); seg(t1, 1, 15); seg(t1, 2.0 / 3, 15); seg(t1, 1, 15); seg(t1, .5, 15); seg(t1, 1, 15);
        put(D, make("T1_hrsteps", "T1 heart-rate steps", "Live-HR estimator and latency: 60 / 90 / 60 / 120 / 60 bpm, 15 s each.", new String[] { "LIVEHR" }, rrToTimes(arr(t1)), false));
        put(D, make("B1_150bpm", "B1 150 bpm", "Dense beats: localises S - L per reading (G7 / G8); also result 5.", new String[] { "G7T", "ID119" }, rrToTimes(regular(0.4, 140)), false));
        // NEW: M1 morphology (ecgplan rank 3): fixed RR 1 s, every 5th beat x0.7 / x0.5 / x0.4, QRS x1.5, bifid R, in turn
        double[] mbt = rrToTimes(regular(1.0, 52)); double[] ma = new double[mbt.length], mq = new double[mbt.length]; double[][] ms = new double[mbt.length][]; Arrays.fill(ma, 1); Arrays.fill(mq, 1);
        for (int i = 5, j = 0; i < mbt.length; i += 5, j++) { int kind = j % 5; if (kind == 0) ma[i] = .7; else if (kind == 1) ma[i] = .5; else if (kind == 2) ma[i] = .4; else if (kind == 3) mq[i] = 1.5; else ms[i] = new double[] { .6, .030, .008 }; }
        Design m1 = make("M1_morph", "M1 odd beats", "Morphology part of D119: every 5th beat smaller (0.7 / 0.5 / 0.4), wide (QRS x1.5) or bifid, at a fixed RR.", new String[] { "D119" }, mbt, true);
        m1.amps = ma; m1.qrsW = mq; m1.sec = ms; put(D, m1);
        // NEW: session 3 base rhythm, low-amplitude beats (mask bit 0), noise bursts (resets, mask bit 1)
        put(D, make("R0_rr857", "R0 regular 70 bpm", "Base rhythm for the timed finger lifts (the lifts are cued, nothing in the sound changes).", new String[] { "LEADOFF", "RESET" }, rrToTimes(regular(0.857, 70)), true));
        for (double lv : new double[] { 0.15, 0.10, 0.07 }) {
            String id = String.format(Locale.US, "LA_amp%03d", (int) Math.round(lv * 100));
            Design d = make(id, "Low amplitude " + lv + " mV", "Mask bit 0 (low amplitude): R " + lv + " mV at 70 bpm for the whole reading.", new String[] { "MASK" }, rrToTimes(regular(0.857, 60)), true);
            double[] a = new double[d.bt.length]; Arrays.fill(a, lv); d.amps = a; put(D, d);
        }
        int zi = 0;
        for (double snr : new double[] { 6, 0, -6 }) {
            String id = "Z" + (++zi) + "_snr" + (snr > 0 ? "p" : snr < 0 ? "m" : "") + (int) Math.abs(snr);
            Design d = make(id, "Noise bursts " + (int) snr + " dB", "Resets and mask bit 1: 20-150 Hz bursts at " + (int) snr + " dB signal-to-noise for 1, 2 and 4 s inside [B, B + 30].", new String[] { "RESET", "MASK" }, rrToTimes(regular(0.857, 60)), true);
            double rms = Math.sqrt(sumsq(render(d)) / (d.durS * FS)) / Math.pow(10, snr / 20.0);
            d.noise.add(new double[] { 8.0, 9.0, rms, 101 + zi }); d.noise.add(new double[] { 14.0, 16.0, rms, 201 + zi }); d.noise.add(new double[] { 20.0, 24.0, rms, 301 + zi });
            d.events = new double[] { 8.0, 14.0, 20.0 }; d.params = String.format(Locale.US, "noise_rms_mV=%.4f", rms); put(D, d);
        }
        // NEW: session 6 gain step (nominal counts at the app scale): 10 Hz bursts 1 s, then 30k-count probes 0.05 / 0.2 / 1 / 3 s after; and a slow ramp
        int gi = 0;
        for (double pk : new double[] { 52000, 57000, 62000 }) {
            Design d = make("GB" + (++gi) + "_" + (int) (pk / 1000) + "k", "Gain step " + (int) (pk / 1000) + "k", "Gain step: 10 Hz bursts peaking at " + (int) pk + " counts (nominal), then 30,000-count probes 0.05 / 0.2 / 1 / 3 s after (release time).", new String[] { "GAINSTEP" }, new double[0], true);
            double t = 4.0; List<Double> ev = new ArrayList<>();
            for (int c = 0; c < 4; c++) { d.tones.add(new double[] { t, t + 1.0, 10, pk / COUNTS_PER_MV }); ev.add(t); double[] after = { 0.05, 0.2, 1.0, 3.0 }; d.tones.add(new double[] { t + 1.0 + after[c], t + 1.0 + after[c] + 0.2, 10, 30000 / COUNTS_PER_MV }); t += 6.0; }
            d.events = arr(ev); d.durS = t + 4.0; d.playS = d.durS; put(D, d);
        }
        Design gr = make("GR1_ramp", "Gain ramp", "Level-triggered or held gain step: 10 Hz from 40,000 to 63,500 counts (nominal) over 20 s.", new String[] { "GAINSTEP" }, new double[0], true);
        for (int c = 0; c < 20; c++) gr.tones.add(new double[] { 4.0 + c, 5.0 + c, 10, (40000 + 23500 * c / 19.0) / COUNTS_PER_MV });
        gr.durS = 28; gr.playS = 28; put(D, gr);
        // cue-only steps (nothing played)
        Design body = make("BODY", "Body reading", "Own heartbeat, no rig: posture / breath hold / time of day (QRS axis, R by hour).", new String[] { "AXIS" }, new double[0], true); body.audio = false; body.durS = 60; body.playS = 60; put(D, body);
        Design cs = make("CS1_cellsteps", "Cell steps", "K: the cell, switch and divider on the strap (as Scale lab run B), three straps at once.", new String[] { "K" }, new double[0], true); cs.audio = false; cs.durS = 425; cs.playS = 425; put(D, cs);
        for (Design d : l2().values()) put(D, d);      // 0.147.0 L2: the ECGLAB / ECGH10B designs
        return ALL = D;
    }
    private static Map<String, Design> ALL;
    private static void put(Map<String, Design> D, Design d) { D.put(d.id, d); }
    static Design get(String id) { return all().get(id); }
    private static void seg(List<Double> l, double rr, double s) { int k = (int) (s / rr); for (int i = 0; i < k; i++) l.add(rr); }
    private static double sumsq(double[] y) { double s = 0; for (double v : y) s += v * v; return s; }
    /** numpy's arange value k: start, then start + k x ((start + step) - start). */
    static double arangePy(double start, double step, int k) { return k == 0 ? start : start + k * ((start + step) - start); }
    /** np.repeat(np.arange(0.30, 0.501, 0.025), 8)[i]. */
    private static double hsPy(int i) { return arangePy(0.30, 0.025, i / 8); }
    /** np.repeat(np.arange(0.12, 0.361, 0.04), 8)[i]. */
    private static double dsPy(int i) { return arangePy(0.12, 0.04, i / 8); }

    /** Indices of the RR intervals whose both beats lie inside the nominal window [B_NOM, B_NOM + 30] (strap s at o = O_NOM). */
    static int[] windowIntervals(double[] bt, double o) {
        List<Integer> l = new ArrayList<>(); double lo = trackAt(B_NOM_S, o), hi = trackAt(B_NOM_S + WIN_S, o);
        for (int i = 0; i + 1 < bt.length; i++) if (bt[i] >= lo && bt[i + 1] <= hi) l.add(i);
        int[] a = new int[l.size()]; for (int i = 0; i < a.length; i++) a[i] = l.get(i); return a;
    }

    /** F1-F3 and the AF bisection: AF-like RR (base 0.8 s, 70 intervals) whose intervals inside the nominal window have exactly the CV asked; the first seed from seed0 whose
     *  window SD1/SD2 lies within 15 % of the target (or the closest of 200) and whose shortest interval is 0.36 s or more. */
    static Design afDesign(String id, double cvWin, double rho, double sdRatio, long seed0) {
        double[] best = null; double bestErr = Double.MAX_VALUE; long bestSeed = seed0;
        for (long sd = seed0; sd < seed0 + 200; sd++) {
            double[] rr = afLike(0.8, cvWin, 70, sd, rho); double[] bt = rrToTimes(rr); int[] w = windowIntervals(bt, O_NOM); if (w.length < 10) continue;
            double[] wr = new double[w.length]; for (int i = 0; i < w.length; i++) wr[i] = rr[w[i]];
            double m = mean(wr), s = sd(wr), k = cvWin / (s / m);
            double[] r2 = rr.clone(); for (int i = 0; i < r2.length; i++) r2[i] = m + (rr[i] - m) * k;      // the whole list scaled about the window mean: exact CV in the window
            double mn = Double.MAX_VALUE; for (double v : r2) mn = Math.min(mn, v); if (mn < 0.36) continue;
            double[] bt2 = rrToTimes(r2); int[] w2 = windowIntervals(bt2, O_NOM); if (w2.length != w.length) continue;
            double[] wr2 = new double[w2.length]; for (int i = 0; i < w2.length; i++) wr2[i] = r2[w2[i]];
            double cvw = cv(wr2); if (Math.abs(cvw - cvWin) > 1e-9) continue;
            double[] q = sd12(wr2); double err = Math.abs(Math.log(q[0] / q[1] / sdRatio));
            if (err < bestErr) { bestErr = err; best = r2; bestSeed = sd; }
            if (err < Math.log(1.15)) break;
        }
        if (best == null) best = afLike(0.8, cvWin, 70, seed0, rho);      // FIX146 (review NIT 8): no seed of 200 met the 0.36-s floor: the first unscaled list (its params say the CV it has), never a null
        double[] bt = rrToTimes(best); int[] w = windowIntervals(bt, O_NOM); double[] wr = new double[w.length]; for (int i = 0; i < w.length; i++) wr[i] = best[w[i]];
        double[] q = sd12(wr);
        Design d = make(id, id.replace('_', ' '), String.format(Locale.US, "AF rule: CV %.2f inside the window (%d intervals), SD1/SD2 %.2f there (target %.2f); CV against SD1 against the ratio.", cvWin, w.length, q[0] / q[1], sdRatio), new String[] { "AFRULE" }, bt, true);
        d.params = String.format(Locale.US, "cv_win=%.4f;sd1_sd2_win=%.3f;rho=%.2f;seed=%d;n_win=%d", cv(wr), q[0] / q[1], rho, bestSeed, w.length); return d;
    }

    // ------------------------------------------------------------------ parametric designs for the bisections (session 2)
    /** Detector threshold: every 2nd beat at ratio r of the big one (70 bpm, 60 beats). Counted iff r >= the threshold (LabD: 0.49-0.52 counted, 0.34-0.36 missed). */
    static Design detector(double r) {
        double[] bt = rrToTimes(regular(0.857, 60)); double[] a = new double[bt.length]; for (int i = 0; i < a.length; i++) a[i] = i % 2 == 1 ? r : 1;
        Design d = make(String.format(Locale.US, "BD_r%03d", (int) Math.round(r * 1000)), "Detector " + fmt(r, 3), "Detector threshold bisection: alternate beats at " + fmt(r, 3) + " x R.", new String[] { "DET" }, bt, true);
        d.amps = a; d.params = "ratio=" + fmt(r, 4); d.playS = Math.min(d.durS, 45); return d;
    }
    /** Refractory: a 0.8 x R narrow second peak dMs after every beat (60 bpm, 50 beats). Counted iff d > the refractory period. */
    static Design refractory(double dMs) {
        double[] bt = rrToTimes(regular(1.0, 50)); double[][] s = new double[bt.length][]; for (int i = 0; i < s.length; i++) s[i] = new double[] { .8, dMs / 1000.0, .010 };
        Design d = make(String.format(Locale.US, "BR_d%03d", (int) Math.round(dMs)), "Refractory " + Math.round(dMs) + " ms", "Refractory bisection: a 0.8 x R second peak " + Math.round(dMs) + " ms after each beat.", new String[] { "REFR" }, bt, true);
        d.sec = s; d.params = "delay_ms=" + fmt(dMs, 1); d.playS = Math.min(d.durS, 45); return d;
    }
    /** HRV filter: RR alternating base +- x base / 2 (so every |dRR| = x x base), base 857 ms, 60 beats. Pairs kept iff x <= the filter fraction. */
    static Design hrvFilter(double x) {
        double base = 0.857; double[] rr = new double[60]; for (int i = 0; i < rr.length; i++) rr[i] = base * (1 + (i % 2 == 0 ? 0.5 : -0.5) * x);
        Design d = make(String.format(Locale.US, "BV_x%03d", (int) Math.round(x * 1000)), "HRV filter " + fmt(x, 3), "RMSSD filter bisection: every successive difference = " + fmt(x, 3) + " x median.", new String[] { "HRVF" }, rrToTimes(rr), true);
        d.params = "dRR_frac=" + fmt(x, 4); d.playS = d.durS; return d;
    }
    /** Result 6: count off intervals of deviation devPct % (alternately short / long, single, 3 normal apart) inside [B, 30.289), plus one more in (30.289, B + 30] when extra. */
    static Design result6(double devPct, int count, boolean extra) {
        double base = 1.0, d = devPct / 100.0; List<Double> rr = new ArrayList<>(); int lead = (int) Math.ceil((T_WIN_LO - T0) / base) + 1; addN(rr, base, lead);
        List<Double> ev = new ArrayList<>(); double t = T0 + lead * base;
        for (int k = 0; k < count; k++) { double v = base * (1 + (k % 2 == 0 ? -d : d)); ev.add(t); rr.add(v); t += v; addN(rr, base, 3); t += 3 * base; }
        if (extra) { double te = 0.5 * (trackAt(N1_END_S, O_LO) + T_B30_HI); while (t + base <= te) { rr.add(base); t += base; } ev.add(t); double v = base * (1 + (count % 2 == 0 ? -d : d)); rr.add(v); t += v; }
        addN(rr, base, 12);
        Design ds = make(String.format(Locale.US, "B6_d%03d_k%d%s", (int) Math.round(devPct * 10), count, extra ? "x" : ""), "Result 6 " + fmt(devPct, 2) + " % x" + count + (extra ? " + late" : ""),
            "Result-6 bisection: " + count + " intervals off by " + fmt(devPct, 2) + " %" + (extra ? ", one more between 30.289 s and B + 30 s" : "") + ".", new String[] { "RES6" }, rrToTimes(arr(rr)), true);
        ds.events = arr(ev); ds.params = "dev_pct=" + fmt(devPct, 3) + ";count=" + count + ";extra=" + (extra ? 1 : 0); ds.playS = Math.min(ds.durS, 46); return ds;
    }
    /** AF rule bisection: AF-like RR with CV cvWin inside the window and AR(1) rho. */
    static Design afBisect(double cvWin, double rho) {
        Design d = afDesign(String.format(Locale.US, "BF_cv%03d_r%s%02d", (int) Math.round(cvWin * 1000), rho < 0 ? "m" : "p", (int) Math.round(Math.abs(rho) * 10)), cvWin, rho, rho < 0 ? 1.8 : rho > 0.3 ? 0.45 : 1.0, 31);
        d.playS = Math.min(d.durS, 46); return d;
    }
    /** N rule: a regular rhythm of rrMs. */
    static Design nRegular(double rrMs) {
        Design d = make(String.format(Locale.US, "BN_rr%03d", (int) Math.round(rrMs)), "Regular " + fmt(rrMs, 0) + " ms", "N rule: regular " + fmt(rrMs, 1) + " ms (floor / round, 2-ms / 8-ms beats).", new String[] { "NRULE", "N1END" }, rrToTimes(regular(rrMs / 1000.0, 60)), true);
        d.params = "rr_ms=" + fmt(rrMs, 2); d.playS = Math.min(d.durS, 46); return d;
    }
    /** N window end: the 1000 -> 800 ms step at strap second strapS (planned for o). */
    static Design nStep(double strapS, double o) {
        double ts = trackAt(strapS, o);
        Design d = make(String.format(Locale.US, "BS_%04d", (int) Math.round(strapS * 100)), "Step at " + fmt(strapS, 2) + " s", "N window end: the 1000 to 800 ms step at strap " + fmt(strapS, 2) + " s.", new String[] { "NRULE" }, rrToTimes(step(1.0, 0.8, ts, 55)), true);
        d.events = new double[] { ts }; d.oDesign = o; d.params = "step_strap_s=" + fmt(strapS, 3); d.playS = Math.min(d.durS, 46); return d;
    }
    /** A beat whose strap-clock fiducial lands at strapMs (planned for o, fidMs = fiducial minus apex): rr spacing (a multiple of 8 ms, so every beat sits on the target's 8-ms lattice
     *  and the strap's tick of each beat is fixed relative to B), used for the n1 end (rr 856) and G7 T (rr 400). This phone only. */
    static Design placed(String item, double strapMs, double rr, double o, double fidMs) {
        double tb = trackAt((strapMs - fidMs) / 1000.0, o) - apexS(); int k = (int) Math.floor((tb - T0) / rr); double t0 = tb - k * rr; if (t0 < 0.45) t0 += rr;
        int n = (int) Math.ceil((44.0 - t0) / rr);
        Design d = make(String.format(Locale.US, "B%s_%05d", item.equals("G7T") ? "G" : "E", (int) Math.round(strapMs)), item + " beat at " + fmt(strapMs, 0) + " ms", "Bisection: a beat at strap " + fmt(strapMs, 0) + " ms (fiducial), rr " + fmt(rr * 1000, 0) + " ms.", new String[] { item }, rrToTimes(regular(rr, n), t0), true);
        d.thisPhoneOnly = true; d.oDesign = o; d.events = new double[] { tb }; d.params = "target_ms=" + fmt(strapMs, 1) + ";rr=" + fmt(rr, 3) + ";fid_ms=" + fmt(fidMs, 1); d.playS = Math.min(d.durS, 44); return d;
    }

    // 0.147.0 L2 begin
    /** 0.147.0 L2: one WAV for each design of ECGLAB D4 (19 Dec: threshold, search-back, refractory, HRV filter, HRV window, result 6, N, T0 / Lp, D119, AF, HR byte) and ECGH10B's
     *  drop-rule design (normal beats at R-R ratios 1.25-1.32 and 0.68-0.75); the other values of each ladder through the l2* makers. Each names the HypothesisBank item it tests. */
    static Map<String, Design> l2() {
        Map<String, Design> D = new LinkedHashMap<>();
        for (Design d : new Design[] { l2Det(0.38, false), l2SearchBack(857), l2Refr(150), l2HrvFilter(), l2HrvWindow(), l2Res6(15.0, 4, false), l2NRule(), l2T0(0), l2D119("short"), l2Af(0.15, false), l2HrByte(849, false), l2DropP() }) D.put(d.id, d);
        return D;
    }
    static final double L2_BASE = 0.857;
    /** DET: every 2nd beat (single = every 8th) at ratio r of the big one, 70 bpm, 60 beats (ladder 0.38 / 0.41 / 0.44 / 0.47; singles 0.40 / 0.45). Counted iff r >= the threshold. */
    static Design l2Det(double r, boolean single) {
        double[] bt = rrToTimes(regular(L2_BASE, 60)); double[] a = new double[bt.length];
        for (int i = 0; i < a.length; i++) a[i] = (single ? i % 8 == 7 : i % 2 == 1) ? r : 1;
        Design d = make(String.format(Locale.US, "L2_DET_%s%03d", single ? "s" : "a", (int) Math.round(r * 100)), "Detector " + (single ? "single " : "alternate ") + fmt(r, 2), "Detector threshold (ECGLAB D4 DET): " + (single ? "every 8th beat" : "every 2nd beat") + " at " + fmt(r, 2) + " x R, 70 bpm; the strap counts it iff the ratio reaches its threshold (0.35-0.49 open).", new String[] { "DET" }, bt, true);
        d.amps = a; d.params = "ratio=" + fmt(r, 3) + ";single=" + (single ? 1 : 0); d.playS = Math.min(d.durS, 46); return d;
    }
    /** Search-back: the 2nd beat after B (nominal B, o = O_NOM) at 0.45 x R, regular rrMs (700 / 857 / 1000): A - B = 1.12 RR or RR + 103 ms. */
    static Design l2SearchBack(double rrMs) {
        double rr = rrMs / 1000.0; double[] bt = rrToTimes(regular(rr, 60)); double tb = trackAt(B_NOM_S, O_NOM); int iB = 0; while (iB < bt.length && bt[iB] <= tb) iB++;
        double[] a = new double[bt.length]; Arrays.fill(a, 1.0); a[iB + 2] = 0.45;
        Design d = make(String.format(Locale.US, "L2_SB_rr%04d", (int) Math.round(rrMs)), "Search-back rr " + Math.round(rrMs), "Search-back (ECGLAB D4): the 2nd beat after B small (0.45 x R), regular " + Math.round(rrMs) + " ms: A - B = 1.12 RR or RR + 103 ms.", new String[] { "SEARCHB" }, bt, true);
        d.amps = a; d.events = new double[] { bt[iB + 2] }; d.params = "rr_ms=" + fmt(rrMs, 1) + ";small_beat=" + (iB + 2) + ";ratio=0.45"; d.playS = Math.min(d.durS, 46); return d;
    }
    /** Refractory: a QRS-like 0.8 x R second peak dMs after every beat, 60 bpm (ladder 150 / 200 / 250 / 300 / 350 ms, one delay per reading). */
    static Design l2Refr(double dMs) {
        Design r = refractory(dMs); Design d = make(String.format(Locale.US, "L2_REFR_d%03d", (int) Math.round(dMs)), "Refractory " + Math.round(dMs) + " ms (ECGLAB)", "Refractory (ECGLAB D4 REFR): a 0.8 x R QRS-like second peak " + Math.round(dMs) + " ms after each beat, 60 bpm; one delay of 150-350 ms per reading.", new String[] { "REFR" }, r.bt, true);
        d.sec = r.sec; d.params = r.params; d.playS = Math.min(d.durS, 46); return d;
    }
    static final double[] L2_HRVF_X = { 0.31, 0.32, 0.33, 0.34 };
    static final int L2_HRVF_PERIODS = 11;
    /** HRV filter: period 5 {N, N, N, L, S}, L = N (1 + x / 2), S = N (1 - x / 2), so the long-short pair has |dRR| = x N; four blocks x = 0.31 / 0.32 / 0.33 / 0.34, 11 periods each
     *  (about 186 s); the HRV byte jumps when the big pair is let in (kept iff x <= f). */
    static Design l2HrvFilter() {
        List<Double> rr = new ArrayList<>(); List<Double> ev = new ArrayList<>(); double t = T0;
        for (double x : L2_HRVF_X) { ev.add(t); for (int p = 0; p < L2_HRVF_PERIODS; p++) for (int j = 0; j < 5; j++) { double v = j == 3 ? L2_BASE * (1 + x / 2) : j == 4 ? L2_BASE * (1 - x / 2) : L2_BASE; rr.add(v); t += v; } }
        addN(rr, L2_BASE, 4);
        Design d = make("L2_HRVF_186s", "HRV filter long-short", "HRV filter (ECGLAB D4 HRVF): period-5 long-short pairs with |dRR| = 0.31 / 0.32 / 0.33 / 0.34 x 857 ms, 11 periods each; the HRV byte jumps when the big pair is let in (pair family HRVF; the RR-ratio family HRVP predicts its own jumps).", new String[] { "HRVF", "HRVP" }, rrToTimes(arr(rr)), true);
        d.events = arr(ev); d.params = "x=0.31,0.32,0.33,0.34;periods=" + L2_HRVF_PERIODS + ";base_ms=857"; return d;
    }
    /** HRV window: regular 857 ms for 40 intervals, then alternans +-50 ms for 60: the HRV byte ramps in steps of 1/30 per new pair (a 30-pair window). */
    static Design l2HrvWindow() {
        double[] rr = new double[100]; for (int i = 0; i < 100; i++) rr[i] = i < 40 ? L2_BASE : L2_BASE + (i % 2 == 0 ? 0.050 : -0.050);
        double[] bt = rrToTimes(rr);
        Design d = make("L2_HRVW_step", "HRV window step", "HRV window (ECGLAB D4): regular 857 ms, then alternans +-50 ms from interval 40 at a known beat; the byte should ramp 1/30 per pair.", new String[] { "HRVWIN" }, bt, true);
        d.events = new double[] { bt[40] }; d.params = "step_interval=40;alt_ms=50"; return d;
    }
    /** Result 6 (ECGLAB D4 RES6): isolated single intervals devPct % LONG (no compensatory pause), count inside [B, 30.289), one more in (30.289, B + 30] when extra; 3 normal apart. */
    static Design l2Res6(double devPct, int count, boolean extra) {
        double base = 1.0, dv = devPct / 100.0; List<Double> rr = new ArrayList<>(); int lead = (int) Math.ceil((T_WIN_LO - T0) / base) + 1; addN(rr, base, lead);
        List<Double> ev = new ArrayList<>(); double t = T0 + lead * base;
        for (int k = 0; k < count; k++) { ev.add(t); rr.add(base * (1 + dv)); t += base * (1 + dv); addN(rr, base, 3); t += 3 * base; }
        if (extra) { double te = 0.5 * (trackAt(N1_END_S, O_LO) + T_B30_HI); while (t + base <= te) { rr.add(base); t += base; } ev.add(t); rr.add(base * (1 + dv)); t += base * (1 + dv); }
        addN(rr, base, 12);
        Design d = make(String.format(Locale.US, "L2_RES6_l%03d_k%d%s", (int) Math.round(devPct * 10), count, extra ? "x" : ""), "Result 6 long " + fmt(devPct, 1) + " % x" + count + (extra ? " + late" : ""), "Result 6 (ECGLAB D4 RES6): " + count + " isolated intervals " + fmt(devPct, 1) + " % long, no compensatory pause" + (extra ? ", one more between 30.289 s and B + 30 s" : "") + ".", new String[] { "RES6" }, rrToTimes(arr(rr)), true);
        d.events = arr(ev); d.params = "dev_pct=" + fmt(devPct, 2) + ";count=" + count + ";extra=" + (extra ? 1 : 0) + ";long_only=1"; d.playS = Math.min(d.durS, 46); return d;
    }
    /** N rule (ECGLAB D4 NRULE): 857 ms for the first 15 s of the strap clock, then 1000 ms: an early window gives 35, the whole window 30-31. */
    static Design l2NRule() {
        double ts = trackAt(15.0, O_NOM);
        Design d = make("L2_NRULE_857to1000", "N rule 857 -> 1000 ms", "N rule (ECGLAB D4 NRULE): 857 ms for the first 15 s (strap clock), then 1000 ms; N 35 = an early median window, 30-31 = the whole window.", new String[] { "NRULE" }, rrToTimes(step(L2_BASE, 1.0, ts, 55)), true);
        d.events = new double[] { ts }; d.params = String.format(Locale.US, "step_track_s=%.3f;step_strap_s=15", ts); d.playS = Math.min(d.durS, 46); return d;
    }
    /** T0 / Lp (ECGLAB D4 G7): 150 bpm regular, the lattice shifted by phaseMs (0-400 in steps that bracket T) with the progress-start frame read from the strap. */
    static Design l2T0(double phaseMs) {
        double[] bt = rrToTimes(regular(0.4, 140), T0 + phaseMs / 1000.0);
        Design d = make(String.format(Locale.US, "L2_T0LP_p%03d", (int) Math.round(phaseMs)), "T0 / Lp 150 bpm +" + Math.round(phaseMs) + " ms", "Start threshold T0 / Lp (ECGLAB D4): 150 bpm regular, the beat lattice shifted " + Math.round(phaseMs) + " ms; brackets T to 400 ms with fp.", new String[] { "G7T" }, bt, true);
        d.params = "rr_ms=400;phase_ms=" + fmt(phaseMs, 1); d.playS = Math.min(d.durS, 46); return d;
    }
    /** D119 (ECGLAB D4): kind short / long = isolated non-compensatory intervals 15 / 20 / 25 / 30 % short / long (the next one 857); SL / LS = pairs at 0.20. */
    static Design l2D119(String kind) {
        double[] rr; double[] dv = { .15, .20, .25, .30 };
        if ("long".equals(kind)) rr = isolated(L2_BASE, dv, 3, 5, 24);
        else if ("SL".equals(kind)) rr = pairs(L2_BASE, new double[] { .20, .20, .20 }, true, 3, 5, 24);
        else if ("LS".equals(kind)) rr = pairs(L2_BASE, new double[] { .20, .20, .20 }, false, 3, 5, 24);
        else { double[] neg = new double[dv.length]; for (int i = 0; i < dv.length; i++) neg[i] = -dv[i]; rr = isolated(L2_BASE, neg, 3, 5, 24); kind = "short"; }
        double[] bt = rrToTimes(rr);
        Design d = make("L2_D119_" + kind, "D119 " + kind, "D119 (ECGLAB D4): " + ("short".equals(kind) ? "isolated short intervals only (15-30 %, non-compensatory)" : "long".equals(kind) ? "isolated long intervals only (15-30 %)" : kind + " pairs at 20 %") + ", 3 normal apart.", new String[] { "D119" }, bt, true);
        d.events = startTimes(bt, rr, L2_BASE, 0.05); d.params = "kind=" + kind + ";base_ms=857"; return d;
    }
    /** AF (ECGLAB D4): random jitter of CV cv (13 / 15 / 17 %) or, with prematures, 8 random premature beats (coupling c, compensatory 2 - c) whose CV over the 60 intervals is cv. */
    static Design l2Af(double cv, boolean prem) {
        double[] rr;
        if (!prem) rr = afLike(L2_BASE, cv, 60, 41, 0.0);
        else {
            int n = 60, m = 8; double c = 1 - cv / Math.sqrt(2.0 * m / n); rr = regular(L2_BASE, n); Random r = new Random(43); boolean[] used = new boolean[n]; int put = 0;
            while (put < m) { int i = 2 + r.nextInt(n - 4); if (used[i] || used[i + 1] || used[i - 1] || (i + 2 < n && used[i + 2])) continue; used[i] = used[i + 1] = true; rr[i] = L2_BASE * c; rr[i + 1] = L2_BASE * (2 - c); put++; }
        }
        Design d = make(String.format(Locale.US, "L2_AF_%s%03d", prem ? "pre" : "cv", (int) Math.round(cv * 100)), (prem ? "Prematures CV " : "Jitter CV ") + fmt(cv, 2), "AF rule (ECGLAB D4): " + (prem ? "8 random premature beats with compensatory pauses" : "random jitter") + " at CV " + fmt(cv, 2) + " over the 60 intervals (jitter against prematures at matched CV).", new String[] { "AFRULE" }, rrToTimes(rr), true);
        d.params = "cv=" + fmt(cv(rr), 4) + ";prematures=" + (prem ? 1 : 0); d.playS = Math.min(d.durS, 46); return d;
    }
    /** HR byte (ECGLAB D4): regular rrMs (849 / 851 ms = 70.67 / 70.51 bpm); with step, 800 ms from strap 25 s on (the window end). */
    static Design l2HrByte(double rrMs, boolean stepAt25) {
        double rr = rrMs / 1000.0; double ts = trackAt(25.0, O_NOM);
        double[] bt = stepAt25 ? rrToTimes(step(rr, 0.800, ts, 55)) : rrToTimes(regular(rr, 60));
        Design d = make(String.format(Locale.US, "L2_HRB_rr%04d%s", (int) Math.round(rrMs), stepAt25 ? "s" : ""), "HR byte rr " + Math.round(rrMs) + (stepAt25 ? " + step" : ""), "HR byte (ECGLAB D4): regular " + Math.round(rrMs) + " ms (" + fmt(60000.0 / rrMs, 2) + " bpm)" + (stepAt25 ? ", 800 ms from strap 25 s (window end)" : "") + ": round(60000 / mean RR) over [B, B + 29 s) or not.", new String[] { "HRBYTE" }, bt, true);
        if (stepAt25) d.events = new double[] { ts };
        d.params = "rr_ms=" + fmt(rrMs, 1) + ";step25=" + (stepAt25 ? 1 : 0); d.playS = Math.min(d.durS, 46); return d;
    }
    static final double[] L2_P_LONG = { 1.25, 1.26, 1.27, 1.28, 1.29, 1.30, 1.31, 1.32 }, L2_P_SHORT = { 0.75, 0.74, 0.73, 0.72, 0.71, 0.70, 0.69, 0.68 };
    /** ECGH10B drop rule p: normal-shape beats at R-R ratios 1.25-1.32 and 0.75-0.68 of the base (isolated, non-compensatory, 5 normal apart): an RR is dropped iff |RR / last kept - 1| > p. */
    static Design l2DropP() {
        double[] dv = new double[16]; for (int i = 0; i < 8; i++) { dv[i] = L2_P_LONG[i] - 1; dv[8 + i] = L2_P_SHORT[i] - 1; }
        double[] rr = isolated(L2_BASE, dv, 5, 5, 12); double[] bt = rrToTimes(rr);
        Design d = make("L2_P_drop", "Drop rule p ratios", "HRV drop rule p (ECGH10B): isolated normal beats at R-R ratios 1.25-1.32 and 0.75-0.68 of 857 ms, 5 normal apart; an RR is dropped iff |RR / last kept - 1| > p (p in [0.270, 0.275) on real beats); the pair family (HRVF) predicts other drops, so it splits the two.", new String[] { "HRVP", "HRVF" }, bt, true);
        d.events = startTimes(bt, rr, L2_BASE, 0.05); d.params = "ratios=1.25..1.32,0.75..0.68;gap=5;base_ms=857"; return d;
    }
    // 0.147.0 L2 end
    private static double APEX = Double.NaN;
    /** Seconds from a beat's t to the R apex of the template (gen.beat; about -0.04 ms). */
    static synchronized double apexS() {
        if (!Double.isNaN(APEX)) return APEX;
        double best = -1e9, at = 0; for (int i = -50000; i < 50000; i++) { double t = i * 1e-6, v = beat(t, 1, 0, .3, .01); if (v > best) { best = v; at = t; } }
        return APEX = at;
    }

    static String fmt(double v, int d) { return String.format(Locale.US, "%." + d + "f", v); }

    /** The truth file rows of a design: beat index, track s, amplitude, second peak, and its purpose / params as comment lines. */
    static String truthRows(Design d, long startSec) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < d.bt.length; i++) {
            double[] s = d.sec != null && i < d.sec.length ? d.sec[i] : null;
            sb.append(startSec).append(',').append(d.id).append(',').append(i).append(',').append(fmt(d.bt[i], 6)).append(',').append(fmt(d.amp(i), 4)).append(',')
              .append(s == null ? "" : fmt(s[0], 3) + "@" + fmt(s[1] * 1000, 1)).append(',').append(d.qrsW == null || i >= d.qrsW.length ? "" : fmt(d.qrsW[i], 2)).append('\n');
        }
        return sb.toString();
    }
}
