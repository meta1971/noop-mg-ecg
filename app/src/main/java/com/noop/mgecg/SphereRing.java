package com.noop.mgecg;

// FILE VERSION 0.112.0 (5 Dec 2026): the heart trace round every sphere is the wearer's OWN median beat (66 clean beats of the 5 Dec 2026 reading, lead I, 0.67-40 Hz: BEAT_TABLE, P wave, QRS with its S dip, ST segment, T wave) in place of the
//   generic sum-of-Gaussians PQRST; fewer, wider beats (BEATS_PAGE 24 to 12, BEATS_TODAY 8 to 6) and a bigger spike (AMP_PAGE 0.09 to 0.16, AMP_TODAY 0.13 to 0.18) so the P-QRS-T reads; 64 sample points per beat (was 21), every
//   point of the QRS kept; the trace line 1.25 x thicker (LINE_*_DP). A ring page's units still map to beats by groupSize / beatsOf: the 24-hour rings (effort, stress, Heart Watch, Active) are drawn at BEATS_PAGE beats, TWO HOURS
//   per beat (RingUnits.Units.maxBeats, dayBeats(hoursPerBeat)); a worst-first colour order keeps an irregular or red hour from being hidden by its neighbour (RingUnits.Units.order); rings with their own count (nights, days,
//   five-minute sleep bins, the Trends ring) keep one beat per item. VER sph1 to sph2 (every cache key). Display only.
// FILE VERSION 0.107.0 (2 Dec 2026): NEW. Every full ring is a glowing particle SPHERE (like the WHOOP "Healthspan" circle) with a HEART TRACE round its limb (design orb.py / sheet.png):
//   a dark core for the number; fine specks on a sphere shell projected to 2D (denser and brighter towards the limb, the far side dimmer, about 20 % inside the disc, a few bright stars);
//   a soft coloured limb glow and a faint halo; the specks near the limb and the heart trace are BRIGHT from 12 o'clock clockwise up to the value and FAINT after it, a white spark where it stops.
//   The heart trace: beats of the wearer's own median beat round the limb at radius R, the R spike pointing INWARD: R * (1 - amp * h * beat(u)).
// Performance: the sphere is baked ONCE per (radius px, colour, seed) into two cached bitmaps (base: core, body, halo, all specks dim; lit: bright limb specks and limb glow), from a fixed-seed
// java.util.Random (never the clock: no shimmer). Specks: about px * px * 0.012 Gaussian sprites (250 to 3,500, filtered blits of 12 pre-made sprites) plus fine dust points (drawPoints) up to the
// design's density; their glow is a blurred copy (BlurMaskFilter + extractAlpha, software bitmaps only). A frame draws the base bitmap, the lit bitmap clipped to the value's pie, a few cached paths
// and a small spark sprite: no BlurMaskFilter on a hardware canvas. The beat maths, the trace points, the speck layout and the unit-to-beat grouping are pure Java (test_rings/SphereRingTest).

import android.graphics.Bitmap;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.LruCache;

import java.util.ArrayList;
import java.util.Random;

final class SphereRing {
    private SphereRing() {}

    /** Bump when the look changes: it is part of every cache key. */
    static final String VER = "sph2";
    static final float AMP_TODAY = 0.18f, AMP_PAGE = 0.16f;      // inward R spike as a share of R: Today's small rings / the big ring pages (0.112.0: was 0.13 / 0.09)
    static final int BEATS_TODAY = 6, BEATS_PAGE = 12, MAX_BEATS = 96;      // 0.112.0: fewer, wider beats (was 8 / 24) so P, QRS and T read; MAX_BEATS: most beats of a ring with its own count
    static final int DAY_HOURS_PER_BEAT = 24 / BEATS_PAGE;         // the 24-hour rings (effort, stress, Heart Watch, Active): two hours per beat
    static final float LINE_FAINT_DP = 1.25f, LINE_CORE_DP = 1.5f, LINE_GLOW_DP = 4.375f;      // trace line widths in dp: 1.25 x the 1.0 / 1.2 / 3.5 of 0.108.2
    static final float MARGIN = 1.22f;                             // a sphere bitmap's half side as a share of R (halo, spark glow)
    static final float LIT_MIN = 0.004f, FULL = 0.999f;            // below LIT_MIN nothing is lit; from FULL on the whole limb is lit and there is no spark
    static final float CORE_DARK = 0.55f;                          // specks in the middle are dimmed by up to this share so the number reads

    // ------------------------------------------------------------------ pure: one heartbeat
    /**
     * The wearer's own median beat, 128 samples at u = i / 128 (u = 0..1 over 800 ms): 66 clean beats of the 5 Dec 2026 reading, lead I, 0.67 to 40 Hz, the R peak scaled to 1.0 at u = R_PEAK_U (-328 ms before it,
     * +472 ms after it), 0 for the first 5 samples, the median's own near-zero tail (|v| <= 0.015) after the T wave, and 0 at u = 1 (beat()) so the beat closes. Positive = INWARD on the ring (radius R * (1 - amp * v)); the S wave is negative (outward). The 128 samples straddle
     * the R apex (u 0.40625 and 0.4141 read 0.9436 and 0.9308): beat() puts the apex itself, (R_PEAK_U, 1.0), between them.
     */
    static final float[] BEAT_TABLE = {
        0.0000f, 0.0000f, 0.0000f, 0.0000f, 0.0000f, -0.0022f, -0.0038f, -0.0035f,
        0.0015f, 0.0003f, 0.0045f, 0.0044f, -0.0014f, -0.0099f, 0.0099f, 0.0099f,
        0.0205f, 0.0345f, 0.0514f, 0.0653f, 0.0684f, 0.0723f, 0.0937f, 0.1117f,
        0.1147f, 0.1214f, 0.1322f, 0.1290f, 0.1048f, 0.0778f, 0.0544f, 0.0327f,
        -0.0029f, -0.0151f, -0.0251f, -0.0173f, -0.0101f, -0.0112f, -0.0152f, -0.0216f,
        -0.0198f, -0.0098f, 0.0012f, -0.0062f, -0.0099f, -0.0179f, -0.0146f, -0.0187f,
        -0.0030f, 0.1095f, 0.3426f, 0.6692f, 0.9436f, 0.9308f, 0.4295f, -0.2761f,
        -0.6635f, -0.5023f, -0.1818f, 0.0059f, 0.0579f, 0.0619f, 0.0665f, 0.0721f,
        0.0919f, 0.0824f, 0.0983f, 0.1104f, 0.1293f, 0.1455f, 0.1377f, 0.1422f,
        0.1560f, 0.1707f, 0.1805f, 0.1929f, 0.2194f, 0.2404f, 0.2657f, 0.3013f,
        0.3200f, 0.3478f, 0.3925f, 0.4287f, 0.4636f, 0.4927f, 0.5120f, 0.5191f,
        0.5057f, 0.4714f, 0.4551f, 0.4177f, 0.3247f, 0.2416f, 0.1631f, 0.1116f,
        0.0564f, 0.0111f, -0.0189f, -0.0398f, -0.0646f, -0.0663f, -0.0681f, -0.0513f,
        -0.0539f, -0.0741f, -0.0646f, -0.0575f, -0.0624f, -0.0471f, -0.0365f, -0.0446f,
        -0.0450f, -0.0397f, -0.0228f, -0.0160f, -0.0113f, -0.0030f, -0.0153f, -0.0085f,
        0.0065f, 0.0142f, 0.0057f, 0.0030f, 0.0020f, 0.0020f, 0.0029f, 0.0018f,
    };
    static final int BEAT_N = 128, BEAT_APEX_I = 52;               // BEAT_APEX_I: the table interval (52 / 128 .. 53 / 128) that holds R_PEAK_U
    static final float R_PEAK_U = 0.41f;

    /** Table indices of the trace samples of one beat: every sample of the QRS (47..60), every second one on the P wave, PR and ST segments, every one on the T wave's top and fall (86..100), two on the tail; 0.41 (the R apex) is added. */
    private static final int[] BEAT_AT = {
        0, 8, 12, 14, 16, 18, 20, 22, 24, 26, 28, 30, 32, 34, 36, 38, 40, 42, 44, 46,
        47, 48, 49, 50, 51, 52, 53, 54, 55, 56, 57, 58, 59, 60,
        62, 64, 66, 68, 70, 72, 74, 76, 78, 80, 82, 84,
        86, 87, 88, 89, 90, 91, 92, 93, 94, 95, 96, 97, 98, 99, 100,
        106, 120
    };

    /** The u places (0..1 of one beat, strictly increasing, the first 0, all below 1) the trace is sampled at: 64 of them (was 21), dense round the QRS so the R spike and the S dip stay sharp and the P and T waves smooth. */
    static final float[] BEAT_U = beatNodes();
    /** beat(BEAT_U[i]), computed once. */
    static final float[] BEAT_V = beatValues();

    private static float[] beatNodes() {
        float[] u = new float[BEAT_AT.length + 1];
        int k = 0; boolean apex = false;
        for (int i = 0; i < BEAT_AT.length; i++) {
            float x = BEAT_AT[i] / (float) BEAT_N;
            if (!apex && x > R_PEAK_U) { u[k++] = R_PEAK_U; apex = true; }
            u[k++] = x;
        }
        return u;
    }

    private static float[] beatValues() {
        float[] v = new float[BEAT_U.length];
        for (int i = 0; i < v.length; i++) v[i] = (float) beat(BEAT_U[i]);
        return v;
    }

    /** How far the beat reaches OUTWARD (the S wave) as a share of one spike height: -min(BEAT_V) = 0.6635. A trace of height h reaches R * (1 + amp * h * OUT_MAX) at most (0.106 R on a page ring, 0.119 R on Today's); labels outside a ring start past that. */
    static final float OUT_MAX = outMax();

    private static float outMax() {
        float m = 0f;
        for (float v : BEAT_V) m = Math.max(m, -v);
        return m;
    }

    /**
     * The wearer's median beat at u (0..1 of one beat): BEAT_TABLE read linearly, with the R apex (R_PEAK_U, 1.0) between table samples 52 and 53, and 0 at u = 1 (the closing taper); 0 outside (0, 1) and for NaN.
     * Pure and deterministic. R = 1.0 at R_PEAK_U, S minimum -0.66 at u 0.4375, T top 0.52 at u 0.68.
     */
    static double beat(double u) {
        if (!(u > 0.0) || u >= 1.0) return 0.0;
        int i = Math.min(BEAT_N - 1, (int) (u * BEAT_N));
        double u0 = i / (double) BEAT_N, u1 = (i + 1) / (double) BEAT_N, v0 = BEAT_TABLE[i], v1 = i + 1 < BEAT_N ? BEAT_TABLE[i + 1] : 0.0;
        if (i == BEAT_APEX_I) { if (u < R_PEAK_U) { u1 = R_PEAK_U; v1 = 1.0; } else { u0 = R_PEAK_U; v0 = 1.0; } }
        return v0 + (v1 - v0) * (u - u0) / (u1 - u0);
    }

    static float clamp01(float v) { return v != v ? 0f : v < 0f ? 0f : (v > 1f ? 1f : v); }

    /** Places along the turn (0..1, clockwise from 12 o'clock) of the trace samples: nb beats of BEAT_U each, then 1 (the start again). */
    static float[] traceT(int nb) {
        nb = Math.max(1, nb);
        int k = BEAT_U.length;
        float[] t = new float[nb * k + 1];
        for (int b = 0; b < nb; b++) for (int i = 0; i < k; i++) t[b * k + i] = (b + BEAT_U[i]) / nb;
        t[nb * k] = 1f;
        return t;
    }

    /** (x, y) pairs of the trace at traceT(nb). Beat b has height h[b] (null: 1). Radius R * (1 - amp * h * beat(u)): the R spike points inward. */
    static float[] traceXY(float cx, float cy, float R, int nb, float amp, float[] h) {
        nb = Math.max(1, nb);
        int k = BEAT_U.length;
        float[] xy = new float[2 * (nb * k + 1)];
        for (int b = 0; b < nb; b++) {
            float hb = h == null || b >= h.length ? 1f : h[b];
            for (int i = 0; i < k; i++) {
                double t = (b + BEAT_U[i]) / (double) nb, rr = R * (1.0 - amp * hb * BEAT_V[i]);
                int j = 2 * (b * k + i);
                xy[j] = cx + (float) (rr * Math.sin(2.0 * Math.PI * t));
                xy[j + 1] = cy - (float) (rr * Math.cos(2.0 * Math.PI * t));
            }
        }
        xy[2 * nb * k] = xy[0]; xy[2 * nb * k + 1] = xy[1];
        return xy;
    }

    /** The point of the polyline (t, xy) at place tt (0..1), linear between samples (the drawn line itself). */
    static float[] at(float[] t, float[] xy, float tt) {
        int n = t.length;
        if (tt <= t[0]) return new float[] { xy[0], xy[1] };
        if (tt >= t[n - 1]) return new float[] { xy[2 * n - 2], xy[2 * n - 1] };
        int j = 1; while (j < n - 1 && t[j] < tt) j++;
        float a = t[j] > t[j - 1] ? (tt - t[j - 1]) / (t[j] - t[j - 1]) : 0f;
        return new float[] { xy[2 * j - 2] + a * (xy[2 * j] - xy[2 * j - 2]), xy[2 * j - 1] + a * (xy[2 * j + 1] - xy[2 * j - 1]) };
    }

    /** The part of the polyline between t0 and t1 (0..1, t0 < t1) as (x, y) pairs, cut exactly at both ends. Empty when the range is empty. */
    static float[] cut(float[] t, float[] xy, float t0, float t1) {
        t0 = clamp01(t0); t1 = clamp01(t1);
        if (!(t1 > t0)) return new float[0];
        int n = t.length, inner = 0;
        for (int i = 0; i < n; i++) if (t[i] > t0 && t[i] < t1) inner++;
        float[] out = new float[2 * (inner + 2)];
        float[] p = at(t, xy, t0); out[0] = p[0]; out[1] = p[1];
        int k = 2;
        for (int i = 0; i < n; i++) if (t[i] > t0 && t[i] < t1) { out[k++] = xy[2 * i]; out[k++] = xy[2 * i + 1]; }
        p = at(t, xy, t1); out[k++] = p[0]; out[k] = p[1];
        return out;
    }

    // ------------------------------------------------------------------ pure: what one beat of a ring page stands for
    /** The beats of a ring page's trace: n beats, height h (0..1 of the full spike), colour (RingUnits.OUTLINE = faint white) and brightness; ring = the beat with the white spark, or -1. */
    static final class Beats {
        final int n; final float[] h; final int[] col; final float[] al; int ring = -1;
        Beats(int n) { this.n = Math.max(0, n); h = new float[this.n]; col = new int[this.n]; al = new float[this.n]; }
    }

    /** Units per beat on a ring drawn with at most maxBeats beats: 1 up to maxBeats units, else the fewest consecutive units per beat that keeps the beats within maxBeats (n units make ceil(n / g) beats). */
    static int groupSize(int n, int maxBeats) { int m = Math.max(1, maxBeats); return n <= m ? 1 : (n + m - 1) / m; }

    /** Units per beat of a ring with its own count: 1 up to MAX_BEATS units, else enough consecutive units per beat to stay within MAX_BEATS. */
    static int groupSize(int n) { return groupSize(n, MAX_BEATS); }

    /** Units per beat of u as its page draws it: its own cap (u.maxBeats, the 24-hour rings: BEATS_PAGE) or MAX_BEATS. */
    static int groupSize(RingUnits.Units u) { return groupSize(u.n, u.maxBeats > 0 ? u.maxBeats : MAX_BEATS); }

    /** The beats of u as its page draws them: groupSize(u) units per beat (see beatsOf(u, maxBeats)). */
    static Beats beatsOf(RingUnits.Units u) {
        if (u == null || u.n <= 0) return null;
        return beatsOf(u, u.maxBeats > 0 ? u.maxBeats : MAX_BEATS);
    }

    /**
     * u as at most maxBeats beats: g = groupSize(u.n, maxBeats) consecutive units per beat (one beat per unit up to maxBeats units); beat k holds units k * g .. min(n, k * g + g) - 1. Height = 0.35 + 0.65 * the mean size of its
     * lit units; colour = the first colour of u.order that its units use (worst first: an irregular or red hour is never hidden by its neighbour), else the commonest lit colour (the first of a tie); brightness = the mean over the
     * units of that colour; the white spark beat = u.ring / g, so it holds the unit u.ring.
     */
    static Beats beatsOf(RingUnits.Units u, int maxBeats) {
        if (u == null || u.n <= 0) return null;
        int g = groupSize(u.n, maxBeats), n = (u.n + g - 1) / g;
        Beats b = new Beats(n);
        for (int k = 0; k < n; k++) {
            int from = k * g, to = Math.min(u.n, from + g);
            int best = RingUnits.OUTLINE, bestCount = 0;
            if (u.order != null) {
                for (int o = 0; o < u.order.length && best == RingUnits.OUTLINE; o++) {
                    for (int i = from; i < to; i++) if (u.col[i] != RingUnits.OUTLINE && u.col[i] == u.order[o]) { best = u.col[i]; break; }
                }
            }
            if (best == RingUnits.OUTLINE) {
                for (int i = from; i < to; i++) {
                    if (u.col[i] == RingUnits.OUTLINE) continue;
                    int cnt = 0; for (int j = from; j < to; j++) if (u.col[j] == u.col[i]) cnt++;
                    if (cnt > bestCount) { bestCount = cnt; best = u.col[i]; }
                }
            }
            float s = 0f, a = 0f; int m = 0;
            for (int i = from; i < to; i++) {
                if (best != RingUnits.OUTLINE && u.col[i] == RingUnits.OUTLINE) continue;
                s += u.size[i]; if (best == RingUnits.OUTLINE || u.col[i] == best) a += u.alpha[i];
                m++;
            }
            int ma = 0; for (int i = from; i < to; i++) if (best == RingUnits.OUTLINE ? u.col[i] == RingUnits.OUTLINE : u.col[i] == best) ma++;
            b.h[k] = 0.35f + 0.65f * clamp01(m > 0 ? s / m : 0.5f);
            b.col[k] = best;
            b.al[k] = clamp01(ma > 0 ? a / ma : 1f);
        }
        b.ring = u.ring >= 0 && u.ring < u.n ? u.ring / g : -1;
        return b;
    }

    /** The Active ring's day as DAY_HOURS_PER_BEAT hours per beat: 12 beats of two hours (dayBeats(..., DAY_HOURS_PER_BEAT)). */
    static Beats dayBeats(byte[] st, int nowMin, int colMove, int colSleep, int colStill) {
        return dayBeats(st, nowMin, colMove, colSleep, colStill, DAY_HOURS_PER_BEAT);
    }

    /**
     * The Active ring's day as ceil(24 / hoursPerBeat) beats from the day start, hoursPerBeat hours each (1: one per hour as 0.108.x). Height = 0.35 + 0.65 * the share of moving minutes among the beat's known minutes; colour: asleep
     * (half or more of the known minutes asleep), else moving (5 or more moving minutes per hour of the beat, or 10 % of the known minutes), else still. A beat still to come (it starts at or after nowMin) is faint (alpha 1), a past
     * beat with no data a fainter one (alpha 0.55); the beat holding nowMin counts only its minutes so far. No spark (the now marker is drawn by the view).
     */
    static Beats dayBeats(byte[] st, int nowMin, int colMove, int colSleep, int colStill, int hoursPerBeat) {
        int hp = Math.max(1, Math.min(24, hoursPerBeat)), nb = (24 + hp - 1) / hp;
        Beats b = new Beats(nb);
        for (int k = 0; k < nb; k++) {
            int mv = 0, sl = 0, still = 0, m0 = k * hp * 60, m1 = Math.min(1440, m0 + hp * 60);
            boolean future = nowMin >= 0 && m0 >= nowMin;
            for (int m = m0; m < m1 && !future; m++) {
                if (nowMin >= 0 && m >= nowMin) break;
                byte s = st != null && m < st.length ? st[m] : DotRing.S_NONE;
                if (s == DotRing.S_MOVE) mv++; else if (s == DotRing.S_SLEEP) sl++; else if (s == DotRing.S_STILL) still++;
            }
            int known = mv + sl + still;
            if (future || known == 0) { b.h[k] = 0.35f; b.col[k] = RingUnits.OUTLINE; b.al[k] = future ? 1f : 0.55f; continue; }
            float share = mv / (float) known;
            b.h[k] = 0.35f + 0.65f * share;
            b.col[k] = sl * 2 >= known ? colSleep : (mv >= 5 * hp || share >= 0.10f) ? colMove : colStill;
            b.al[k] = 1f;
        }
        return b;
    }

    // ------------------------------------------------------------------ pure: the specks
    /** One sphere's specks. x, y: place from the centre in px; sig: Gaussian sigma in px; aBase: peak alpha in the base layer; aLit: peak alpha in the lit layer (0: not in it).
     *  The first main specks (the biggest) are drawn as Gaussian sprites; the rest are fine dust, drawn as tiny round points (cheap) for the design's density. */
    static final class Specks {
        final int n, main; final float[] x, y, sig, aBase, aLit;
        Specks(int n, int main) { this.n = n; this.main = Math.min(n, main); x = new float[n]; y = new float[n]; sig = new float[n]; aBase = new float[n]; aLit = new float[n]; }
    }

    /** Gaussian sprite specks for a bitmap of side px: about px * px * 0.012, 250 to 3,500. */
    static int speckCount(int side) { return Math.max(250, Math.min(3500, Math.round(side * (float) side * 0.012f))); }

    /** All specks (sprites and dust) of a sphere of radius R px: the design orb's count (0.045 S^2 for an orb of S = R / 0.38 px, seen at about 1.47x on the phone), at most 16,000. */
    static int totalCount(float R, int side) { float ro = R / 1.47f; return Math.max(speckCount(side), Math.min(16000, Math.round(0.31f * ro * ro))); }

    /** Speck size scale for a sphere of radius R px (1 at the design's 220 px Today orb seen at about 1.5x). */
    static float speckScale(float R) { return Math.max(0.8f, 1.5f * (float) Math.sqrt(R / 125f)); }

    /** Seen brightness of a speck or glow of tone-mapped value v on the dark page (the design's alpha = 1.8 x value). */
    static float seen(double v) { return (float) (v * Math.min(1.0, 1.8 * v)); }

    /** Quantiles of Gamma(shape 1.3, scale 1) at p = k / 512 (the top one at p = 0.9995): a cheap draw with the design's speck size distribution. Pure, built once. */
    private static final class GammaQ {
        static final float[] Q = build();
        private static float[] build() {
            int n = 8192; double[] xs = new double[n + 1], cdf = new double[n + 1];
            double prev = 0;
            for (int i = 0; i <= n; i++) {
                double q = i / (double) n, x = 18.0 * q * q, pdf = x <= 0 ? 0 : Math.pow(x, 0.3) * Math.exp(-x);
                xs[i] = x;
                cdf[i] = i == 0 ? 0 : cdf[i - 1] + 0.5 * (pdf + prev) * (x - xs[i - 1]);
                prev = pdf;
            }
            float[] out = new float[513];
            int j = 1;
            for (int k = 0; k <= 512; k++) {
                double p = (k == 512 ? 0.9995 : k / 512.0) * cdf[n];
                while (j < n && cdf[j] < p) j++;
                double a = cdf[j] > cdf[j - 1] ? (p - cdf[j - 1]) / (cdf[j] - cdf[j - 1]) : 0;
                out[k] = (float) (xs[j - 1] + a * (xs[j] - xs[j - 1]));
            }
            return out;
        }
    }

    /** A Gamma(1.3, scale) draw from one uniform of rnd (deterministic for a fixed seed). */
    static double gamma13(Random rnd, double scale) {
        float p = rnd.nextFloat() * 512f; int i = Math.min(511, (int) p); float f = p - i;
        return (GammaQ.Q[i] + f * (GammaQ.Q[i + 1] - GammaQ.Q[i])) * scale;
    }

    /**
     * The specks of a sphere of radius R px in a bitmap of side px, from a fixed seed (as the design's orb()): points on a shell projected to 2D (20 % inside the disc), the far side dimmer,
     * brighter towards the limb, 1.2 % stars; the limb specks (beyond 0.82 R) are dim in the base layer and bright in the lit layer. Sorted so the biggest come first (the sprites).
     */
    static Specks specks(float R, int side, long seed) {
        int n = totalCount(R, side);
        Random rnd = new Random(seed * 0x5DEECE66DL + 0x2F1A7L);
        float[] x = new float[n], y = new float[n], sig = new float[n], aB = new float[n], aL = new float[n];
        float sc = speckScale(R);
        for (int i = 0; i < n; i++) {
            double z = rnd.nextDouble() * 2.0 - 1.0, phi = rnd.nextDouble() * 2.0 * Math.PI;
            double pr = Math.sqrt(1.0 - z * z) * 0.99;
            if (rnd.nextDouble() < 0.20) pr = Math.pow(rnd.nextDouble(), 0.7) * 0.9;
            x[i] = (float) (R * pr * Math.cos(phi)); y[i] = (float) (R * pr * Math.sin(phi));
            double size = (gamma13(rnd, 0.22) + 0.32) * sc;
            double u = 0.2 + 0.8 * rnd.nextDouble();
            double body = u * u * (z > 0 ? 1.0 : 0.45) * (0.3 + 0.7 * pr * pr);
            double core = 1.0 - CORE_DARK * Math.exp(-(pr / 0.42) * (pr / 0.42));
            boolean star = rnd.nextDouble() < 0.012, limb = pr > 0.82;      // 0.107.0 merge: only the outer band changes with the value (0.6 showed a wedge across the disc)
            if (star) { size *= 1.3; body = 1.4; }
            double bBase = star ? body : body * (limb ? 0.5 : 0.7), bLit = limb && !star ? body : 0.0;
            sig[i] = (float) size;
            aB[i] = seen(1.0 - Math.exp(-1.1 * 1.4 * bBase * core));
            aL[i] = bLit > 0 ? seen(1.0 - Math.exp(-1.1 * 1.4 * bLit * core)) : 0f;
        }
        long[] ord = new long[n];                                    // biggest first: (MAX - bits of the positive size) << 32 | index, one primitive sort
        for (int i = 0; i < n; i++) ord[i] = ((long) (Integer.MAX_VALUE - Float.floatToIntBits(sig[i])) << 32) | i;
        java.util.Arrays.sort(ord);
        Specks s = new Specks(n, speckCount(side));
        for (int k = 0; k < n; k++) { int i = (int) (ord[k] & 0xFFFFFFFFL); s.x[k] = x[i]; s.y[k] = y[i]; s.sig[k] = sig[i]; s.aBase[k] = aB[i]; s.aLit[k] = aL[i]; }
        return s;
    }

    static int side(int R) { return 2 * (int) Math.ceil(R * MARGIN) + 2; }

    static int mix(int c, int to, float u) { return DotRing.lerp(c, to, u); }
    static int withA(int c, float a) { return DotRing.withA(c, a); }

    // ------------------------------------------------------------------ Android: the baked layers
    /** Sphere layers and sparks are kept (a few MB) and shared by the views: never recycled. */
    private static final class Cache {
        static final LruCache<String, Bitmap> C = new LruCache<String, Bitmap>(32 * 1024 * 1024) {
            @Override protected int sizeOf(String k, Bitmap b) { return b.getByteCount(); }
        };
    }

    private static final float[] GAUSS_POS = { 0f, 0.15f, 0.30f, 0.45f, 0.60f, 0.75f, 0.90f, 1f };

    /** A Gaussian of colour col (alpha 1 at the centre) over a radius of 2.6 sigma, as a radial gradient of radius 1 at the origin (placed with a local matrix; the spark sprite). */
    private static RadialGradient unitGauss(int col) {
        int[] c = new int[GAUSS_POS.length];
        for (int i = 0; i < c.length; i++) { double q = 2.6 * GAUSS_POS[i]; c[i] = withA(col, i == c.length - 1 ? 0f : (float) Math.exp(-q * q / 2.0)); }
        return new RadialGradient(0f, 0f, 1f, c, GAUSS_POS, Shader.TileMode.CLAMP);
    }

    static final int SPRITES = 12;      // Gaussian sprite sizes per layer (geometric steps between the smallest and the biggest sprite speck)

    /** A Gaussian sprite of colour col (peak alpha 1 on the centre pixel), sigma px, cut at 2.6 sigma. Side 2h + 1. */
    private static Bitmap gaussSprite(float sigma, int col) {
        int h = Math.max(1, (int) Math.ceil(2.6f * sigma)), w = 2 * h + 1;
        int[] px = new int[w * w];
        float cut = 2.6f * sigma * 2.6f * sigma, k = 1f / (2f * sigma * sigma);
        for (int y = 0; y < w; y++) for (int x = 0; x < w; x++) { float d2 = (x - h) * (x - h) + (y - h) * (y - h); px[y * w + x] = d2 > cut ? 0 : withA(col, (float) Math.exp(-d2 * k)); }
        return Bitmap.createBitmap(px, w, w, Bitmap.Config.ARGB_8888);
    }

    /** Draws specks (alpha a[i]) of one colour into cv centred on (cx, cy): sprites (filtered blits, no per-speck shader) and dust points; then their soft glow (blurred copy, sigma ~ R / 53) under them. */
    private static void speckLayer(Canvas cv, int sidePx, float cx, float cy, float R, Specks s, float[] a, int col, float glowGain) {
        Bitmap lay = Bitmap.createBitmap(sidePx, sidePx, Bitmap.Config.ARGB_8888);
        Canvas lc = new Canvas(lay);
        float lo = Float.MAX_VALUE, hi = 0f;
        for (int i = 0; i < s.main; i++) { lo = Math.min(lo, s.sig[i]); hi = Math.max(hi, s.sig[i]); }
        float span = hi > lo ? (float) Math.log(hi / lo) : 0f;
        Bitmap[] spr = new Bitmap[SPRITES];
        Paint p = new Paint(Paint.FILTER_BITMAP_FLAG);
        for (int i = 0; i < s.main; i++) {
            if (a[i] < 0.004f) continue;
            int k = span > 0f ? Math.max(0, Math.min(SPRITES - 1, Math.round((float) Math.log(s.sig[i] / lo) / span * (SPRITES - 1)))) : 0;
            if (spr[k] == null) spr[k] = gaussSprite(span > 0f ? lo * (float) Math.exp(span * k / (SPRITES - 1)) : lo, col);
            float off = (spr[k].getWidth() - 1) / 2f + 0.5f;
            p.setAlpha(Math.max(1, Math.min(255, Math.round(a[i] * 255f))));
            lc.drawBitmap(spr[k], cx + s.x[i] - off, cy + s.y[i] - off, p);
        }
        for (Bitmap b : spr) if (b != null) b.recycle();
        dust(lc, cx, cy, s, a, col);
        try {
            float sigma = Math.max(1f, R / 53f);
            Paint bp = new Paint(); bp.setMaskFilter(new BlurMaskFilter(Math.max(1f, (sigma - 0.5f) / 0.57735f), BlurMaskFilter.Blur.NORMAL));      // software canvas only
            int[] offXY = new int[2];
            Bitmap glow = lay.extractAlpha(bp, offXY);
            Paint gp = new Paint(Paint.FILTER_BITMAP_FLAG); gp.setColor(col);
            int full = (int) glowGain; float rest = glowGain - full;
            for (int k = 0; k < full; k++) cv.drawBitmap(glow, offXY[0], offXY[1], gp);
            if (rest > 0.05f) { gp.setAlpha(Math.round(rest * 255f)); cv.drawBitmap(glow, offXY[0], offXY[1], gp); }
            glow.recycle();
        } catch (Throwable ignored) { }
        cv.drawBitmap(lay, 0f, 0f, null);
        lay.recycle();
    }

    /** The fine dust (specks after s.main) as tiny round points of diameter 2.4 sigma, batched by alpha (16 steps) and size (4 steps): a few drawPoints calls. */
    private static void dust(Canvas cv, float cx, float cy, Specks s, float[] a, int col) {
        if (s.n <= s.main) return;
        float smin = Float.MAX_VALUE, smax = 0f;
        for (int i = s.main; i < s.n; i++) { smin = Math.min(smin, s.sig[i]); smax = Math.max(smax, s.sig[i]); }
        float span = Math.max(1e-3f, smax - smin);
        int[] cnt = new int[64];
        for (int i = s.main; i < s.n; i++) { int k = dustKey(a[i], s.sig[i], smin, span); if (k >= 0) cnt[k]++; }
        float[][] pts = new float[64][]; int[] fill = new int[64];
        for (int k = 0; k < 64; k++) if (cnt[k] > 0) pts[k] = new float[2 * cnt[k]];
        for (int i = s.main; i < s.n; i++) { int k = dustKey(a[i], s.sig[i], smin, span); if (k < 0) continue; pts[k][fill[k]++] = cx + s.x[i]; pts[k][fill[k]++] = cy + s.y[i]; }
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
        for (int k = 0; k < 64; k++) {
            if (pts[k] == null) continue;
            int ab = k >> 2, sb = k & 3;
            p.setColor(withA(col, (ab + 0.5f) / 16f));
            p.setStrokeWidth(Math.max(0.9f, 2.4f * (smin + (sb + 0.5f) / 4f * span)));
            cv.drawPoints(pts[k], 0, fill[k], p);
        }
    }
    private static int dustKey(float a, float sig, float smin, float span) {
        if (a < 1f / 64f) return -1;
        int ab = Math.min(15, (int) (a * 16f)), sb = Math.min(3, (int) ((sig - smin) / span * 4f));
        return ab * 4 + sb;
    }

    /** A radial gradient of colour col with alpha[i] at rho[i] (rho = distance / R, increasing), over radius rMax * R. */
    private static RadialGradient radial(float cx, float cy, float R, float rMax, int col, float[] rho, float[] alpha) {
        int[] c = new int[rho.length]; float[] pos = new float[rho.length];
        for (int i = 0; i < rho.length; i++) { c[i] = withA(col, alpha[i]); pos[i] = Math.min(1f, rho[i] / rMax); }
        return new RadialGradient(cx, cy, rMax * R, c, pos, Shader.TileMode.CLAMP);
    }

    /** Bakes the two layers of a sphere of radius R px in colour color: [0] base (dark core, body, halo, every speck dim), [1] lit (bright limb specks, limb glow). */
    static Bitmap[] bake(int R, int color, long seed) {
        int side = side(R);
        float c = side / 2f;
        int speckCol = mix(color, 0xFFFFFFFF, 0.30f);
        Specks s = specks(R, side, seed);
        Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG); fill.setStyle(Paint.Style.FILL);

        Bitmap base = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888);
        Canvas bc = new Canvas(base);
        // the dark core: the page darkened a little behind the number
        fill.setShader(radial(c, c, R, 0.72f, 0xFF000000, new float[] { 0f, 0.30f, 0.50f, 0.72f }, new float[] { 0.45f, 0.36f, 0.16f, 0f }));
        bc.drawCircle(c, c, 0.72f * R, fill);
        // the body: a faint tint inside, rising towards the limb (0.06 + 0.30 rho^5, tone-mapped, as seen)
        float[] rb = { 0f, 0.30f, 0.50f, 0.65f, 0.75f, 0.82f, 0.88f, 0.92f, 0.95f, 0.975f, 1f };
        float[] ab = new float[rb.length];
        for (int i = 0; i < rb.length; i++) { double x = 0.06 + 0.30 * Math.pow(rb[i], 5); ab[i] = Math.max(0.012f, seen(1.0 - Math.exp(-1.1 * x))); }
        fill.setShader(radial(c, c, R, 1f, color, rb, ab));
        bc.drawCircle(c, c, R, fill);
        // the faint halo just outside the limb
        fill.setShader(radial(c, c, R, 1.2f, color, new float[] { 0f, 0.995f, 1f, 1.03f, 1.06f, 1.10f, 1.15f, 1.2f }, new float[] { 0f, 0f, 0.075f, 0.058f, 0.028f, 0.009f, 0.002f, 0f }));
        bc.drawCircle(c, c, 1.2f * R, fill);
        speckLayer(bc, side, c, c, R, s, s.aBase, speckCol, 1.3f);

        Bitmap lit = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888);
        Canvas lc = new Canvas(lit);
        // the lit limb glow: a soft band at the limb that brightens with the value
        float[] rl = { 0.70f, 0.80f, 0.88f, 0.93f, 0.97f, 1f, 1.03f, 1.07f, 1.12f };
        float[] al = new float[rl.length];
        for (int i = 0; i < rl.length; i++) { double d = (rl[i] - 0.975) / (rl[i] < 0.975 ? 0.09 : 0.05); al[i] = (float) (0.09 * Math.exp(-d * d)); }
        al[0] = 0f; al[al.length - 1] = 0f;
        fill.setShader(radial(c, c, R, 1.12f, color, rl, al));
        lc.drawCircle(c, c, 1.12f * R, fill);
        speckLayer(lc, side, c, c, R, s, s.aLit, speckCol, 1.3f);
        return new Bitmap[] { base, lit };
    }

    /** The cached layers of a sphere (baked on a miss). keep = false bakes without caching (a caller that composes its own cached bitmap). */
    static Bitmap[] layers(int R, int color, long seed, boolean keep) {
        String kb = "b|" + R + "|" + color + "|" + seed + "|" + VER, kl = "l|" + R + "|" + color + "|" + seed + "|" + VER;
        Bitmap b = Cache.C.get(kb), l = Cache.C.get(kl);
        if (b != null && l != null) return new Bitmap[] { b, l };
        Bitmap[] out = bake(R, color, seed);
        if (keep) { Cache.C.put(kb, out[0]); Cache.C.put(kl, out[1]); }
        return out;
    }

    /** The spark sprite for a sphere of radius R: a small white Gaussian with a wider glow in the ring's colour. Side = 2 * half. */
    static Bitmap spark(int R, int color, float density) {
        String key = "k|" + R + "|" + color + "|" + Math.round(density * 100f) + "|" + VER;
        Bitmap hit = Cache.C.get(key); if (hit != null) return hit;
        int half = sparkHalf(R);
        Bitmap b = Bitmap.createBitmap(2 * half, 2 * half, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(b);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); p.setStyle(Paint.Style.FILL);
        float sg = Math.max(0.084f * R, 3f * density), sw = Math.max(0.022f * R, 0.85f * density);
        float rg = Math.min(half - 1f, 2.6f * sg), rw = Math.min(half - 1f, 2.6f * sw);
        Matrix m = new Matrix();
        RadialGradient g = unitGauss(color); m.setScale(rg, rg); m.postTranslate(half, half); g.setLocalMatrix(m);
        p.setShader(g); p.setAlpha(Math.round(0.45f * 255f)); cv.drawCircle(half, half, rg, p);
        RadialGradient w = unitGauss(0xFFFFFFFF); m.setScale(rw, rw); m.postTranslate(half, half); w.setLocalMatrix(m);
        p.setShader(w); p.setAlpha(Math.round(0.95f * 255f)); cv.drawCircle(half, half, rw, p);
        Cache.C.put(key, b);
        return b;
    }
    static int sparkHalf(int R) { return (int) Math.ceil(Math.max(0.24f * R, 10f)) + 2; }

    // ------------------------------------------------------------------ Android: the score sphere (Today's rings, scoreBitmap)
    /** One drawn score ring's cached state: the layers, the trace paths, the value pie and the spark place. Rebuilt only when the size, colour or value changes. One per ring; UI thread only. */
    static final class Trace {
        private float kcx = Float.NaN, kcy, kAmp, kFrac = -1f, kDensity; private int kR = -1, kBeats, kColor; private long kSeed;
        private float[] t, xy;
        final Path full = new Path(), on = new Path(), pie = new Path();
        Bitmap base, lit, spark; int sparkHalf; float sx, sy;
        final Paint faint = stroke(), glow = stroke(), core = stroke();
        private static Paint stroke() { Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); p.setStyle(Paint.Style.STROKE); p.setStrokeJoin(Paint.Join.ROUND); p.setStrokeCap(Paint.Cap.BUTT); return p; }

        void prepare(float cx, float cy, int R, float frac, int color, long seed, int beats, float amp, float density, boolean keep) {
            boolean look = R != kR || color != kColor || seed != kSeed || density != kDensity;
            if (look || base == null || lit == null) {
                Bitmap[] l = layers(R, color, seed, keep); base = l[0]; lit = l[1];
                spark = spark(R, color, density); sparkHalf = sparkHalf(R);
                int tc = mix(color, 0xFFFFFFFF, 0.35f);
                faint.setStrokeWidth(Math.max(1f, LINE_FAINT_DP * density)); faint.setColor(withA(tc, 0.20f));
                glow.setStrokeWidth(LINE_GLOW_DP * density); glow.setColor(withA(color, 0.25f));
                core.setStrokeWidth(Math.max(1f, LINE_CORE_DP * density)); core.setColor(tc);
            }
            boolean geo = look || cx != kcx || cy != kcy || beats != kBeats || amp != kAmp;
            if (geo) {
                t = traceT(beats); xy = traceXY(cx, cy, R, beats, amp, null);
                full.rewind(); poly(full, xy); full.close();
            }
            if (geo || frac != kFrac) {
                on.rewind(); pie.rewind();
                if (frac > LIT_MIN) {
                    poly(on, frac >= FULL ? xy : cut(t, xy, 0f, frac));
                    if (frac >= FULL) on.close();
                    float pr = 1.2f * R;
                    pie.moveTo(cx, cy); pie.arcTo(new RectF(cx - pr, cy - pr, cx + pr, cy + pr), -90f, 360f * frac, false); pie.close();
                    float[] p = at(t, xy, frac); sx = p[0]; sy = p[1];
                }
            }
            kcx = cx; kcy = cy; kR = R; kFrac = frac; kColor = color; kSeed = seed; kBeats = beats; kAmp = amp; kDensity = density;
        }
    }

    static void poly(Path p, float[] xy) {
        if (xy.length < 4) return;
        p.moveTo(xy[0], xy[1]);
        for (int i = 2; i + 1 < xy.length; i += 2) p.lineTo(xy[i], xy[i + 1]);
    }

    /** The lit layer, clipped to the value's pie from 12 o'clock (no clip when full, nothing when under LIT_MIN). */
    private static void drawLit(Canvas cv, Bitmap lit, float left, float top, float frac, Path pie) {
        if (frac <= LIT_MIN) return;
        if (frac >= FULL) { cv.drawBitmap(lit, left, top, null); return; }
        int sc = cv.save();
        try { cv.clipPath(pie); cv.drawBitmap(lit, left, top, null); } finally { cv.restoreToCount(sc); }
    }

    /**
     * A score sphere of radius R centred near (cx, cy) (snapped to whole pixels), lit from 12 o'clock to frac, with beats heartbeats of height amp round the limb.
     * tr keeps the paths between frames (null: built now). Returns false when nothing could be drawn (too small): the caller draws its old arc.
     */
    static boolean drawScore(Canvas cv, float density, float cx, float cy, float R, float frac, int color, long seed, int beats, float amp, Trace tr) {
        return drawScore(cv, density, cx, cy, R, frac, color, seed, beats, amp, tr, true);
    }

    private static boolean drawScore(Canvas cv, float density, float cx, float cy, float R, float frac, int color, long seed, int beats, float amp, Trace tr, boolean keep) {
        if (!(R >= 6f)) return false;
        if (tr == null) tr = new Trace();
        frac = clamp01(frac);
        int Ri = Math.round(R), side = side(Ri);
        float left = Math.round(cx - side / 2f), top = Math.round(cy - side / 2f), ccx = left + side / 2f, ccy = top + side / 2f;
        tr.prepare(ccx, ccy, Ri, frac, color, seed, beats, amp, density, keep);
        cv.drawBitmap(tr.base, left, top, null);
        drawLit(cv, tr.lit, left, top, frac, tr.pie);
        cv.drawPath(tr.full, tr.faint);
        if (frac > LIT_MIN) { cv.drawPath(tr.on, tr.glow); cv.drawPath(tr.on, tr.core); }
        if (frac > LIT_MIN && frac < FULL) cv.drawBitmap(tr.spark, Math.round(tr.sx) - tr.sparkHalf, Math.round(tr.sy) - tr.sparkHalf, null);
        return true;
    }

    /** Today's ring: a sphere filling a ring cell of diameter dia (limb at 94 % of the half), BEATS_TODAY (6) beats, the R spike AMP_TODAY (18 %) of R. */
    static boolean draw(Canvas cv, float density, float cx, float cy, float dia, float frac, int color, long seed, Trace tr) {
        return drawScore(cv, density, cx, cy, dia / 2f * 0.94f, frac, color, seed, BEATS_TODAY, AMP_TODAY, tr);
    }

    /** A full score sphere composed into one px x px software bitmap (DotRing.scoreBitmap for full sweeps); the limb at 82 % of the half size. Not cached here (the caller caches it). */
    static Bitmap composeScore(int px, float frac, int color, long seed, float density) {
        px = Math.max(8, px);
        Bitmap b = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(b);
        float R = px / 2f * 0.82f;
        boolean small = R / Math.max(0.5f, density) < 60f;
        drawScore(cv, density, px / 2f, px / 2f, R, frac, color, seed, small ? BEATS_TODAY : BEATS_PAGE, small ? AMP_TODAY : AMP_PAGE, null, false);
        return b;
    }

    // ------------------------------------------------------------------ Android: the ring page sphere (one beat per unit, or per group of units: beatsOf)
    /** A ring page's cached trace: one Path per run of beats sharing a colour and brightness, with their paints, and the spark place. UI thread only. */
    static final class UnitTrace {
        private float kcx = Float.NaN, kcy, kAmp, kFrac = -1f, kDensity; private int kR = -1, kColor; private long kSeed; private Beats kb;
        final ArrayList<Path> paths = new ArrayList<Path>(); final ArrayList<Paint> glows = new ArrayList<Paint>(), cores = new ArrayList<Paint>();
        final Path pie = new Path();
        Bitmap base, lit, spark; int sparkHalf; float sx = Float.NaN, sy;

        void prepare(float cx, float cy, int R, float frac, int color, long seed, Beats b, float amp, float density) {
            boolean look = R != kR || color != kColor || seed != kSeed || density != kDensity;
            if (look || base == null || lit == null) {
                Bitmap[] l = layers(R, color, seed, true); base = l[0]; lit = l[1];
                spark = spark(R, color, density); sparkHalf = sparkHalf(R);
            }
            boolean geo = look || cx != kcx || cy != kcy || b != kb || amp != kAmp;
            if (geo) {
                paths.clear(); glows.clear(); cores.clear(); sx = Float.NaN;
                int n = Math.max(1, b.n);
                float[] t = traceT(n), xy = traceXY(cx, cy, R, n, amp, b.h);
                int i = 0;
                while (i < b.n) {
                    int j = i + 1;
                    while (j < b.n && b.col[j] == b.col[i] && b.al[j] == b.al[i]) j++;
                    Path p = new Path(); poly(p, cut(t, xy, i / (float) n, j / (float) n));
                    if (i == 0 && j == b.n) p.close();
                    Paint core = Trace.stroke();
                    Paint glow = null;
                    if (b.col[i] == RingUnits.OUTLINE) {
                        core.setStrokeWidth(Math.max(1f, LINE_FAINT_DP * density)); core.setColor(withA(0xFFFFFFFF, 0.30f * b.al[i]));
                    } else {
                        core.setStrokeWidth(Math.max(1f, LINE_CORE_DP * density)); core.setColor(withA(mix(b.col[i], 0xFFFFFFFF, 0.35f), b.al[i]));
                        glow = Trace.stroke(); glow.setStrokeWidth(LINE_GLOW_DP * density); glow.setColor(withA(b.col[i], 0.25f * b.al[i]));
                    }
                    paths.add(p); glows.add(glow); cores.add(core);
                    i = j;
                }
                if (b.ring >= 0 && b.ring < b.n) { float[] p = at(t, xy, (b.ring + R_PEAK_U) / n); sx = p[0]; sy = p[1]; }
            }
            if (geo || frac != kFrac) {
                pie.rewind();
                if (frac > LIT_MIN && frac < FULL) { float pr = 1.2f * R; pie.moveTo(cx, cy); pie.arcTo(new RectF(cx - pr, cy - pr, cx + pr, cy + pr), -90f, 360f * frac, false); pie.close(); }
            }
            kcx = cx; kcy = cy; kR = R; kFrac = frac; kColor = color; kSeed = seed; kb = b; kAmp = amp; kDensity = density;
        }
    }

    /** A ring page's sphere: lit to frac, the trace one beat per entry of b (a unit, or a group of units: beatsOf), the beat b.ring marked with the spark at its R spike. b null or empty: a plain score sphere of BEATS_PAGE (12) beats (plain keeps its paths). False when nothing was drawn. */
    static boolean drawUnits(Canvas cv, float density, float cx, float cy, float R, float frac, int color, long seed, Beats b, UnitTrace ut, Trace plain) {
        if (b == null || b.n <= 0) return drawScore(cv, density, cx, cy, R, frac, color, seed, BEATS_PAGE, AMP_PAGE, plain);
        if (!(R >= 6f) || ut == null) return false;
        frac = clamp01(frac);
        int Ri = Math.round(R), side = side(Ri);
        float left = Math.round(cx - side / 2f), top = Math.round(cy - side / 2f), ccx = left + side / 2f, ccy = top + side / 2f;
        ut.prepare(ccx, ccy, Ri, frac, color, seed, b, b.n > 48 ? 0.10f : AMP_PAGE, density);
        cv.drawBitmap(ut.base, left, top, null);
        drawLit(cv, ut.lit, left, top, frac, ut.pie);
        for (int i = 0; i < ut.paths.size(); i++) {
            Paint g = ut.glows.get(i);
            if (g != null) cv.drawPath(ut.paths.get(i), g);
            cv.drawPath(ut.paths.get(i), ut.cores.get(i));
        }
        if (!Float.isNaN(ut.sx)) cv.drawBitmap(ut.spark, Math.round(ut.sx) - ut.sparkHalf, Math.round(ut.sy) - ut.sparkHalf, null);
        return true;
    }
}
