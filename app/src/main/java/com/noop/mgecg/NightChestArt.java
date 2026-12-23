package com.noop.mgecg;

// FILE VERSION 0.151.0 (23 Dec 2026): (CHEST) NEW. The two drawings of the card 'BREATHING AND POSITION, CHEST BELT' as plain geometry on a small Pen (NightChestCard draws them on a Canvas):
//   the night's breathing line with the position strip under it on one time axis, and the lying figure for the position with the most minutes (seen from above, head at the top).
//   Sizes are in dp. Pure Java.

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

final class NightChestArt {
    private NightChestArt() {}

    /** The few strokes needed. align: -1 left, 0 middle, 1 right. */
    interface Pen {
        void path(float[] xy, float width, int color);
        void circle(float x, float y, float r, int color);
        void rect(float l, float t, float r, float b, float radius, int color);
        void text(String s, float x, float y, float size, int color, int align);
    }

    static final int INK = 0xFFF2F6FA, MUT = 0xFF98A3B3, GRID = 0x1FFFFFFF;
    /** Colours by ChestAcc's position numbers: not sure grey, back blue, front gold, left violet, right teal, up rose. */
    static final int[] COL = {0xFF4A5362, 0xFF2FA8F0, 0xFFF2B35B, 0xFF8E93E8, 0xFF4EE3CB, 0xFFFF8CA2};

    static final float CHART_H = 142f;

    /** The night in w x CHART_H dp: rate scale, line, strip, clock hours. mut = the muted text colour in use. */
    static void chart(Pen p, float w, NightChest.Night r, TimeZone tz, int mut) {
        if (r == null || w < 60) return;
        float x0 = 24, x1 = w - 2, y0 = 8, y1 = 92, s0 = 102, s1 = 116; double t0 = r.bed, t1 = Math.max(r.bed + 1, r.end);
        double[] line = NightChest.line(r.rate); int[] g = NightChest.range(line); int mid = (g[0] + g[1]) / 2;
        for (int v : new int[] {g[0], mid, g[1]}) {
            float y = yOf(v, g, y0, y1); p.path(new float[] {x0, y, x1, y}, 1, GRID); p.text(String.valueOf(v), x0 - 6, y + 4, 11, mut, 1);
        }
        for (int i = 0; i < line.length; ) {
            if (Double.isNaN(line[i])) { i++; continue; }
            int j = i; while (j < line.length && !Double.isNaN(line[j])) j++;
            if (j - i == 1) p.circle(xOf(r.start + 60.0 * i + 30, t0, t1, x0, x1), yOf(line[i], g, y0, y1), 1.2f, INK);
            else { float[] q = new float[2 * (j - i)]; for (int k = i; k < j; k++) { q[2 * (k - i)] = xOf(r.start + 60.0 * k + 30, t0, t1, x0, x1); q[2 * (k - i) + 1] = yOf(line[k], g, y0, y1); } p.path(q, 1.8f, INK); }
            i = j;
        }
        p.rect(x0, s0, x1, s1, 3, 0x14FFFFFF);
        if (r.frame != NightChest.FRAME_NONE) for (int i = 0; i < r.n(); ) {
            int j = i; while (j < r.n() && r.pos[j] == r.pos[i] && r.belt[j] == r.belt[i]) j++;
            if (r.belt[i]) p.rect(xOf(r.start + 60.0 * i, t0, t1, x0, x1), s0, xOf(r.start + 60.0 * j, t0, t1, x0, x1), s1, 0, COL[r.pos[i]]);
            i = j;
        }
        SimpleDateFormat f = new SimpleDateFormat("HH:mm", Locale.UK); f.setTimeZone(tz);
        p.text(f.format(new Date(r.bed * 1000L)), x0, 134, 11, mut, -1); p.text(f.format(new Date(r.end * 1000L)), x1, 134, 11, mut, 1);
        long m = r.bed + (r.end - r.bed) / 2; p.text(f.format(new Date(m * 1000L)), (x0 + x1) / 2, 134, 11, mut, 0);
    }
    static float xOf(double t, double t0, double t1, float x0, float x1) { return (float) (x0 + (x1 - x0) * Math.max(0, Math.min(1, (t - t0) / (t1 - t0)))); }
    static float yOf(double v, int[] g, float y0, float y1) { return (float) (y1 - (y1 - y0) * Math.max(0, Math.min(1, (v - g[0]) / (double) (g[1] - g[0])))); }

    static final float FIG_W = 84f, FIG_H = 112f;

    /** The lying figure in FIG_W x FIG_H dp, from above, head at the top. On his left side he faces the right edge of the picture, on his right side the left edge. */
    static void figure(Pen p, int pos) {
        if (pos < ChestAcc.BACK || pos > ChestAcc.RIGHT) return;
        int c = COL[pos], bed = 0xFF161C25, pil = 0xFF232C39, dim = mix(c, bed, 0.62f);
        p.rect(4, 0, 80, 112, 12, bed); p.rect(20, 5, 64, 27, 8, pil);
        if (pos == ChestAcc.BACK || pos == ChestAcc.FRONT) {
            if (pos == ChestAcc.BACK) { p.path(new float[] {33, 41, 26, 53, 24, 66}, 6, dim); p.path(new float[] {51, 41, 58, 53, 60, 66}, 6, dim); }
            else { p.path(new float[] {33, 40, 21, 36, 23, 21}, 6, dim); p.path(new float[] {51, 40, 63, 36, 61, 21}, 6, dim); }
            p.path(new float[] {38, 68, 36, 86, 35, 103}, 8, c); p.path(new float[] {46, 68, 48, 86, 49, 103}, 8, c);
            p.path(new float[] {37, 42, 38, 66}, 13, c); p.path(new float[] {47, 42, 46, 66}, 13, c);
            p.path(new float[] {42, 40, 42, 66}, 9, c); p.circle(42, 20, 8.5f, c);
            if (pos == ChestAcc.BACK) { p.circle(39, 19, 1.1f, bed); p.circle(45, 19, 1.1f, bed); }
            return;
        }
        float s = pos == ChestAcc.LEFT ? 1 : -1;
        p.path(m(s, 40, 41, 52, 50, 62, 44), 6, dim);
        p.path(m(s, 37, 68, 55, 78, 42, 99), 8, dim);
        p.path(m(s, 37, 68, 57, 72, 48, 94), 8, c);
        p.path(m(s, 39, 42, 34, 54, 37, 67), 15, c);
        p.circle(42 + s * 1, 20, 8.5f, c); p.circle(42 + s * 9, 21, 1.8f, c); p.circle(42 + s * 5, 18, 1.1f, bed);
    }
    private static float[] m(float s, float... q) { for (int i = 0; i < q.length; i += 2) q[i] = 42 + s * (q[i] - 42); return q; }
    static int mix(int a, int b, float k) { int o = 0xFF; for (int sh = 16; sh >= 0; sh -= 8) o = (o << 8) | Math.round(k * ((a >> sh) & 0xFF) + (1 - k) * ((b >> sh) & 0xFF)); return o; }
}
