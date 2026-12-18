package com.noop.mgecg;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

// FILE VERSION 0.144.0 (17 Dec 2026): (COMBINED) NEW. The three drawings of COMBINED ECG on copy A's lead-run result card (LeadSheet.drawCombined; the numbers from LeadCombined):
//  stack()     every device on ONE shared time axis, 5 s at a time (setStart; the card's '< 5 s' / '5 s >' move it as on the H10 strip): the H10 (grey, its own scale) when present, then each strap
//              (A blue, C orange, B green-aqua, the overlay's colours), the straps on one relative scale; dashed lines at the reference strap's R waves; ticks every second;
//  combined()  the same 5 s: the combined trace (white, bold) and, when the run has a lead-I and a lead-III strap, lead II (derived) under it (violet), each its own scale;
//  beats()     the averaged beats, 300 ms before to 500 ms after the R wave: each strap's faint in its colour, the combined one bold white, relative scale.
// Everything a drawing needs is worked out when made / in setStart; onDraw allocates nothing (the dash effect is kept once per dp scale). Draws 'No data' when there is nothing to draw.
// Research display, not a diagnosis. NOT RUN ON A DEVICE: compiled only.
final class LeadCombinedView extends View {
    static final double WIN_S = 5.0;
    static final int COMB_COL = 0xFFF2F4F8, LEAD2_COL = 0xFFB18CFF;
    private static final int BEFORE = 150, AFTER = 250;
    private static final int MODE_STACK = 0, MODE_COMB = 1, MODE_BEATS = 2;
    private static final int INK = HealthViews.INK, MUT = HealthViews.MUT;

    private final int mode; private final LeadCombined.Result r; private final String tag;
    // rows (stack / combined): label, colour, scale group (rows of one group share a scale), the samples of the window (x s from t0 of the window, y)
    private String[] rowLab = new String[0]; private int[] rowCol = new int[0], rowGrp = new int[0]; private float[][] rowSrc = new float[0][];
    private float[][] px = new float[0][], py = new float[0][]; private int[] pn = new int[0]; private float[] lo = new float[0], hi = new float[0], bar = new float[0]; private String[] barText = new String[0];
    private boolean h10Row; private double t0 = Double.NaN; private String head = ""; private float[] tickX = new float[0]; private String[] tickLab = new String[0]; private float[] rX = new float[0]; private int rN;
    // beats
    private float[][] ser = new float[0][]; private int[] serCol = new int[0]; private float[] serW = new float[0]; private String[] serLab = new String[0]; private float bLo = 1f, bHi = 0f, bBar; private String bBarText = "";

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); private final Path path = new Path();
    private DashPathEffect dash; private float dashU = Float.NaN;

    private LeadCombinedView(Context c, int mode, LeadCombined.Result r, String tag) { super(c); this.mode = mode; this.r = r; this.tag = tag == null ? "" : tag; }

    private static Integer[] order(LeadCombined.Result r) {
        Integer[] o = new Integer[r.letters.length]; for (int i = 0; i < o.length; i++) o[i] = i;
        final String[] l = r.letters;
        Arrays.sort(o, new java.util.Comparator<Integer>() { @Override public int compare(Integer x, Integer y) { return Integer.compare(LeadH10View.rank(l[x]), LeadH10View.rank(l[y])); } });
        return o;
    }

    /** Graph 1: every device on one clock, 5 s from setStart. */
    static LeadCombinedView stack(Context c, LeadCombined.Result r, String tag) {
        LeadCombinedView v = new LeadCombinedView(c, MODE_STACK, r, tag);
        List<String> lab = new ArrayList<>(); List<Integer> col = new ArrayList<>(), grp = new ArrayList<>(); List<float[]> src = new ArrayList<>();
        if (r != null && r.ok) {
            v.h10Row = r.h10T != null && r.h10V != null;
            if (v.h10Row) { lab.add("H10 chest"); col.add(LeadH10View.H10_COL); grp.add(0); src.add(null); }
            for (int q : order(r)) { lab.add(r.letters[q] + "  " + (r.leads[q].isEmpty() ? "?" : r.leads[q])); col.add(LeadH10View.colour(r.letters[q])); grp.add(1); src.add(r.trace[q]); }
        }
        v.setRows(lab, col, grp, src);
        StringBuilder sb = new StringBuilder("Five seconds of every device on one clock, lined up on the R waves");
        if (r != null && r.ok) for (int q = 0; q < r.letters.length; q++) sb.append(", strap ").append(r.letters[q]).append(" lead ").append(r.leads[q]);
        v.setContentDescription(sb.append(v.h10Row ? ", and the H10 chest strap" : "").append("; straps on one relative scale.").toString());
        v.setStart(v.minStart());
        return v;
    }

    /** Graph 2, upper part: the combined trace and lead II (derived) when there is one, 5 s from setStart. */
    static LeadCombinedView combined(Context c, LeadCombined.Result r) {
        LeadCombinedView v = new LeadCombinedView(c, MODE_COMB, r, "");
        List<String> lab = new ArrayList<>(); List<Integer> col = new ArrayList<>(), grp = new ArrayList<>(); List<float[]> src = new ArrayList<>();
        if (r != null && r.ok) {
            lab.add("Combined (" + r.letters.length + " straps)"); col.add(COMB_COL); grp.add(1); src.add(r.comb);
            if (r.lead2 != null) { lab.add("lead II (derived)"); col.add(LEAD2_COL); grp.add(2); src.add(r.lead2); }
        }
        v.setRows(lab, col, grp, src);
        v.setContentDescription("Five seconds of the combined trace" + (r != null && r.lead2 != null ? " and of lead II derived from lead I and lead III" : "") + ".");
        v.setStart(v.minStart());
        return v;
    }

    /** Graph 2, lower part: the averaged beats (each strap faint, the combined bold), relative scale. */
    static LeadCombinedView beats(Context c, LeadCombined.Result r, String tag) {
        LeadCombinedView v = new LeadCombinedView(c, MODE_BEATS, r, tag);
        List<float[]> s = new ArrayList<>(); List<Integer> col = new ArrayList<>(); List<Float> wd = new ArrayList<>(); List<String> lab = new ArrayList<>();
        if (r != null && r.ok) {
            for (int q : order(r)) { if (r.avg[q] == null) continue; s.add(r.avg[q]); col.add((LeadH10View.colour(r.letters[q]) & 0x00FFFFFF) | 0x80000000); wd.add(1.5f); lab.add(r.letters[q] + "  " + r.leads[q]); }
            if (r.combAvg != null) { s.add(r.combAvg); col.add(COMB_COL); wd.add(2.8f); lab.add("combined"); }
        }
        int m = s.size(); v.ser = s.toArray(new float[0][]); v.serCol = new int[m]; v.serW = new float[m]; v.serLab = lab.toArray(new String[0]);
        float a = Float.POSITIVE_INFINITY, b = Float.NEGATIVE_INFINITY;
        for (int k = 0; k < m; k++) { v.serCol[k] = col.get(k); v.serW[k] = wd.get(k); float[] x = v.ser[k]; for (int i = Math.max(0, LeadCombined.PRE - BEFORE); i < Math.min(x.length, LeadCombined.PRE + AFTER); i++) { float y = x[i]; if (Float.isNaN(y) || Float.isInfinite(y)) continue; if (y < a) a = y; if (y > b) b = y; } }
        if (m > 0 && a <= b) { a = Math.min(a, 0f); b = Math.max(b, 0f); if (b - a < 50f) { b += 25f; a -= 25f; } float pad = (b - a) * 0.08f; v.bLo = a - pad; v.bHi = b + pad; v.bBar = LeadText.barUv(v.bHi - v.bLo); v.bBarText = uv(v.bBar) + " relative" + v.tag; }
        v.setContentDescription("Averaged beats of every strap, faint, and of the combined trace, bold, on one relative scale, 300 ms before to 500 ms after the R wave.");
        return v;
    }

    private void setRows(List<String> lab, List<Integer> col, List<Integer> grp, List<float[]> src) {
        int n = lab.size(); rowLab = lab.toArray(new String[0]); rowCol = new int[n]; rowGrp = new int[n]; rowSrc = src.toArray(new float[0][]);
        for (int k = 0; k < n; k++) { rowCol[k] = col.get(k); rowGrp[k] = grp.get(k); }
    }

    int rows() { return rowLab.length; }
    double minStart() { return r == null || !r.ok ? Double.NaN : 0.0; }
    double maxStart() { return r == null || !r.ok ? Double.NaN : Math.max(0.0, (r.n - 1) / (double) LeadCombined.FS - WIN_S); }
    double start() { return t0; }
    /** The middle of the reference's beats, for the first page. */
    double middle() { return r == null || !r.ok || r.beatT.length == 0 ? 0.0 : r.beatT[r.beatT.length / 2] - WIN_S / 2; }

    /** Moves the window to start at s (s from the grid start; clamped), works out the rows' points, scales, header, ticks and R marks, and redraws. */
    void setStart(double s) {
        double a = minStart(), b = maxStart();
        if (Double.isNaN(a) || mode == MODE_BEATS) { t0 = Double.NaN; invalidate(); return; }
        if (Double.isNaN(s) || Double.isInfinite(s)) s = a;
        t0 = Math.max(a, Math.min(b, s));
        int n = rows(), fs = LeadCombined.FS;
        px = new float[n][]; py = new float[n][]; pn = new int[n]; lo = new float[n]; hi = new float[n]; bar = new float[n]; barText = new String[n];
        int k0 = (int) Math.round(t0 * fs), k1 = Math.min(r.n - 1, k0 + (int) Math.round(WIN_S * fs));
        for (int k = 0; k < n; k++) {
            if (rowSrc[k] == null) {      // the H10 row: its own rows (about 130 a second) inside the window
                double[] ht = r.h10T; int i0 = Arrays.binarySearch(ht, t0); if (i0 < 0) i0 = -i0 - 1; int i1 = i0; while (i1 < ht.length && ht[i1] <= t0 + WIN_S) i1++;
                px[k] = new float[Math.max(0, i1 - i0)]; py[k] = new float[px[k].length];
                for (int i = i0; i < i1; i++) { px[k][i - i0] = (float) (ht[i] - t0); py[k][i - i0] = r.h10V[i]; }
                pn[k] = px[k].length;
            } else {
                float[] x = rowSrc[k]; int m = Math.max(0, k1 - k0 + 1); px[k] = new float[m]; py[k] = new float[m];
                for (int i = 0; i < m; i++) { px[k][i] = (float) (i / (double) fs); py[k][i] = x[k0 + i]; }
                pn[k] = m;
            }
        }
        // scales: one per group (group 0 = the H10 alone; the straps share group 1)
        for (int g = 0; g <= 2; g++) {
            float a1 = Float.POSITIVE_INFINITY, b1 = Float.NEGATIVE_INFINITY;
            for (int k = 0; k < n; k++) { if (rowGrp[k] != g) continue; for (int i = 0; i < pn[k]; i++) { float y = py[k][i]; if (Float.isNaN(y) || Float.isInfinite(y)) continue; if (y < a1) a1 = y; if (y > b1) b1 = y; } }
            for (int k = 0; k < n; k++) {
                if (rowGrp[k] != g) continue;
                if (a1 > b1) { lo[k] = 1f; hi[k] = 0f; barText[k] = ""; continue; }
                float a2 = a1, b2 = b1; if (b2 - a2 < 50f) { float c = (a2 + b2) / 2f; a2 = c - 25f; b2 = c + 25f; }
                float pad = (b2 - a2) * 0.06f; lo[k] = a2 - pad; hi[k] = b2 + pad; bar[k] = LeadText.barUv(hi[k] - lo[k]);
                barText[k] = uv(bar[k]) + (g == 0 ? "" : g == 1 ? " relative" + tag : tag);
            }
        }
        head = String.format(Locale.UK, "%d to %d s from the first beat", Math.round(t0 - (r.beatT.length > 0 ? r.beatT[0] : 0)), Math.round(t0 + WIN_S - (r.beatT.length > 0 ? r.beatT[0] : 0)));
        double base = r.beatT.length > 0 ? r.beatT[0] : 0.0, first = Math.ceil(t0 - base - 1e-9);
        List<Float> tx = new ArrayList<>(); List<String> tl = new ArrayList<>();
        for (double x = first; x <= t0 - base + WIN_S + 1e-9; x += 1.0) { tx.add((float) (x + base - t0)); tl.add(String.format(Locale.UK, "%d s", (long) Math.rint(x))); }
        tickX = new float[tx.size()]; tickLab = tl.toArray(new String[0]); for (int i = 0; i < tickX.length; i++) tickX[i] = tx.get(i);
        List<Float> rs = new ArrayList<>(); for (double bt : r.beatT) if (bt >= t0 && bt <= t0 + WIN_S) rs.add((float) (bt - t0));
        rX = new float[rs.size()]; for (int i = 0; i < rX.length; i++) rX[i] = rs.get(i); rN = rX.length;
        invalidate();
    }

    private float d(float v) { return HealthViews.dp(getContext(), v); }
    private DashPathEffect dash() { float u = d(3); if (dash == null || u != dashU) { dash = new DashPathEffect(new float[] { u, u }, 0); dashU = u; } return dash; }
    private static String uv(float b) { return b >= 1000 ? String.format(Locale.UK, "%.0f mV", b / 1000f) : String.format(Locale.UK, "%.0f uV", b); }

    @Override protected void onDraw(Canvas cv) {
        try {
            p.setPathEffect(null); p.setStyle(Paint.Style.FILL); p.setColor(LeadH10View.CARD_BG);
            cv.drawRoundRect(0, 0, getWidth(), getHeight(), d(10), d(10), p);
            p.setTypeface(HealthViews.font(getContext(), 400));
            if (mode == MODE_BEATS) drawBeats(cv); else drawRows(cv);
        } catch (Throwable e) { noData(cv, getWidth() / 2f, getHeight() / 2f); }
    }

    private void noData(Canvas cv, float x, float y) { p.setPathEffect(null); p.setStyle(Paint.Style.FILL); p.setColor(MUT); p.setTextSize(d(12)); p.setTextAlign(Paint.Align.CENTER); cv.drawText("No data", x, y, p); }

    private void drawRows(Canvas cv) {
        int n = rows();
        float L = d(8), R = getWidth() - d(8), T = d(4), B = getHeight() - d(24), pw = R - L;
        if (pw <= 0 || B <= T) return;
        if (Double.isNaN(t0) || n == 0 || pn.length < n) { noData(cv, getWidth() / 2f, getHeight() / 2f); return; }
        float rh = (B - T) / n, ws = (float) WIN_S;
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1f, d(0.7f))); p.setColor(0x40FFFFFF); p.setPathEffect(dash());
        for (int i = 0; i < rN; i++) { float x = L + rX[i] / ws * pw; cv.drawLine(x, T, x, B, p); }
        p.setPathEffect(null);
        for (int k = 0; k < n; k++) {
            float y0 = T + k * rh, top = y0 + d(16), bot = y0 + rh - d(4), ph = bot - top; int c = rowCol[k];
            if (k > 0) { p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1f, d(0.6f))); p.setColor(0x1FFFFFFF); cv.drawLine(L, y0, R, y0, p); }
            p.setStyle(Paint.Style.FILL); p.setTextAlign(Paint.Align.LEFT); p.setTextSize(d(11)); p.setColor(c); cv.drawText(rowLab[k], L, y0 + d(12), p);
            if (k == 0) { p.setTextAlign(Paint.Align.RIGHT); p.setColor(MUT); p.setTextSize(d(10)); cv.drawText(head, R, y0 + d(12), p); }
            if (ph <= 0) continue;
            if (lo[k] > hi[k]) { noData(cv, (L + R) / 2f, top + ph / 2f + d(4)); continue; }
            float a = lo[k], b = hi[k];
            path.reset(); boolean pen = false; float last = Float.NaN;
            for (int i = 0; i < pn[k]; i++) {
                float xs = px[k][i], v = py[k][i];
                if (Float.isNaN(v) || Float.isInfinite(v)) { pen = false; continue; }
                if (pen && rowSrc[k] == null && xs - last > 0.06f) pen = false;      // an H10 gap
                float x = L + xs / ws * pw, y = bot - (v - a) / (b - a) * ph;
                if (pen) path.lineTo(x, y); else { path.moveTo(x, y); pen = true; }
                last = xs;
            }
            p.setStyle(Paint.Style.STROKE); p.setStrokeJoin(Paint.Join.ROUND); p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeWidth(d(mode == MODE_COMB && k == 0 ? 2.2f : 1.6f)); p.setColor(c); cv.drawPath(path, p);
            float bh = bar[k] / (b - a) * ph, bx = R - d(1);
            if (bh > 0 && bh <= ph) { p.setStrokeWidth(d(1.2f)); p.setColor(MUT); cv.drawLine(bx, bot - bh, bx, bot, p); p.setStyle(Paint.Style.FILL); p.setTextAlign(Paint.Align.RIGHT); p.setTextSize(d(9)); cv.drawText(barText[k], bx - d(3), bot - d(2), p); }
        }
        p.setTextSize(d(10)); p.setTextAlign(Paint.Align.CENTER);
        for (int i = 0; i < tickX.length; i++) {
            float x = L + tickX[i] / ws * pw;
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1f, d(0.8f))); p.setColor(MUT); cv.drawLine(x, B, x, B + d(5), p);
            p.setStyle(Paint.Style.FILL); cv.drawText(tickLab[i], Math.max(L + d(10), Math.min(R - d(10), x)), B + d(17), p);
        }
    }

    private void drawBeats(Canvas cv) {
        if (ser.length == 0 || bLo > bHi) { noData(cv, getWidth() / 2f, getHeight() / 2f); return; }
        float L = d(10), R = getWidth() - d(10), T = d(10), B = getHeight() - d(22), pw = R - L, ph = B - T;
        if (pw <= 0 || ph <= 0) return;
        float yz = B - (0 - bLo) / (bHi - bLo) * ph, xr = L + BEFORE * pw / (BEFORE + AFTER);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1f, d(0.7f))); p.setColor(0x33FFFFFF); cv.drawLine(L, yz, R, yz, p);
        p.setColor(0x55FFFFFF); p.setPathEffect(dash()); cv.drawLine(xr, T, xr, B, p); p.setPathEffect(null);
        int pre = LeadCombined.PRE;
        for (int k = 0; k < ser.length; k++) {
            float[] b = ser[k]; path.reset(); boolean pen = false;
            for (int i = -BEFORE; i < AFTER; i++) {
                int ix = pre + i; if (ix < 0 || ix >= b.length || Float.isNaN(b[ix]) || Float.isInfinite(b[ix])) { pen = false; continue; }
                float x = L + (i + BEFORE) * pw / (BEFORE + AFTER), y = B - (b[ix] - bLo) / (bHi - bLo) * ph;
                if (pen) path.lineTo(x, y); else { path.moveTo(x, y); pen = true; }
            }
            p.setStyle(Paint.Style.STROKE); p.setStrokeJoin(Paint.Join.ROUND); p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeWidth(d(serW[k])); p.setColor(serCol[k]); cv.drawPath(path, p);
        }
        float bh = bBar / (bHi - bLo) * ph, bx = R - d(2);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(d(1.4f)); p.setColor(MUT); cv.drawLine(bx, T, bx, T + bh, p);
        p.setStyle(Paint.Style.FILL); p.setTextAlign(Paint.Align.RIGHT); p.setTextSize(d(9.5f)); cv.drawText(bBarText, bx - d(4), T + d(9), p);
        p.setTextAlign(Paint.Align.LEFT); p.setTextSize(d(11));
        for (int k = 0; k < ser.length; k++) {
            float y = T + d(8) + k * d(15);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(d(3)); p.setColor(serCol[k]); cv.drawLine(L + d(2), y, L + d(16), y, p);
            p.setStyle(Paint.Style.FILL); p.setColor(INK); cv.drawText(serLab[k], L + d(22), y + d(4), p);
        }
        float ty = getHeight() - d(7);
        p.setStyle(Paint.Style.FILL); p.setColor(MUT); p.setTextSize(d(10));
        p.setTextAlign(Paint.Align.LEFT); cv.drawText("-300 ms", L, ty, p);
        p.setTextAlign(Paint.Align.RIGHT); cv.drawText("+500 ms", R, ty, p);
        p.setTextAlign(Paint.Align.CENTER); cv.drawText("0 = R wave", xr, ty, p);
    }
    // ---- end of drawing
}
