package com.noop.mgecg;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

// FILE VERSION 0.143.0 (16 Dec 2026): NEW. The two drawings of "STRAPS WITH THE H10" on a lead run's result card (copy A only; LeadSheet.drawH10, the numbers from LeadH10):
//  overlay()  the H10's median beat (grey) and each strap's measured averaged beat (A blue, C orange, B aqua) on ONE microvolt axis, 300 ms before to 500 ms after the anchor's R peak ("0 = R peak of strap X,
//             lead Y"), a zero line, a dashed line at 0 ms, one scale bar (with ScaleSetting.tag() when a strap is drawn) and the legend inside the drawing;
//  strip()    5 s of the H10 (band-passed) and of every strap's own beat windows on the H10 clock (LeadH10.h10Points / lanePoints), one row each (H10, then A, C, B), each row its own scale (the strap rows with
//             ScaleSetting.tag()), dashed lines at the H10's R apexes, ticks every second from the run start (the H10 clock is the phone's at its first row: ±1 s; the slice start without a run start); setStart moves it.
//  Review 1 (16 Dec): the anchor's letter and lead on the overlay's axis; the scale tag on the bars; the strip counts from the run start; the series, ranges, bars, header and ticks are worked out when made / in
//  setStart, the dash effect is kept once per dp scale, so onDraw allocates nothing of its own.
// Draws 'No data' when there is nothing to draw. Research display, not a diagnosis. NOT RUN ON A DEVICE: compiled only.
final class LeadH10View extends View {
    static final int H10_COL = 0xFF9C9C9C, A_COL = 0xFF338CED, C_COL = 0xFFE76624, B_COL = 0xFF00A888, OTHER_COL = 0xFFFF8CA2, CARD_BG = 0xFF0D1015;
    static final double WIN_S = 5.0;
    private static final int BEFORE = 150, AFTER = 250;      // samples at 500 Hz: -300 .. +500 ms
    private static final int INK = HealthViews.INK, MUT = HealthViews.MUT;

    private final boolean strip;
    private final LeadH10.Result r;
    private final String tag;      // ScaleSetting.tag() when made: written after every strap microvolt scale bar
    // overlay (fixed once made)
    private float[][] ser = new float[0][]; private int[] serCol = new int[0], serPre = new int[0]; private String[] serLab = new String[0];
    private boolean h10First; private float oLo = 1f, oHi = 0f, oBar; private String oBarText = "", zeroLab = "0 = R peak";
    // strip
    private List<LeadH10.Lane> lanes = new ArrayList<>(); private String[] rowLab = { "H10 chest" }; private int[] rowCol = { H10_COL };
    private double t0 = Double.NaN, runS = Double.NaN;
    private float[][] pts = new float[0][]; private float[] rowLo = new float[0], rowHi = new float[0], rowBar = new float[0]; private String[] rowBarText = new String[0];
    private String head = ""; private double[] tickS = new double[0]; private String[] tickLab = new String[0];

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); private final Path path = new Path();
    private DashPathEffect dash; private float dashU = Float.NaN;

    private LeadH10View(Context c, boolean strip, LeadH10.Result r, String tag) { super(c); this.strip = strip; this.r = r; this.tag = tag == null ? "" : tag; }

    /** Strap colour by letter: A blue, C orange, B aqua. */
    static int colour(String letter) { return "A".equals(letter) ? A_COL : "C".equals(letter) ? C_COL : "B".equals(letter) ? B_COL : OTHER_COL; }
    /** Order of the straps in the legend and the strip: A, C, B, then any other. */
    static int rank(String letter) { return "A".equals(letter) ? 0 : "C".equals(letter) ? 1 : "B".equals(letter) ? 2 : 3; }

    /** The overlay: names[i] / letters[i] / beats[i] = a strap's lead, its strap letter and its averaged beat (500 Hz, pre samples before the anchor's R peak, the H10 median beat's own layout);
     *  anchor = the strap and lead the H10 was matched on ("strap A, lead I"); tag = ScaleSetting.tag(). */
    static LeadH10View overlay(Context c, LeadH10.Result r, List<String> names, List<String> letters, List<float[]> beats, int pre, String anchor, String tag) {
        LeadH10View v = new LeadH10View(c, false, r, tag);
        int n = names == null || beats == null ? 0 : Math.min(names.size(), beats.size());
        List<Integer> ord = new ArrayList<>(); for (int i = 0; i < n; i++) ord.add(i);
        final List<String> ls = letters;
        java.util.Collections.sort(ord, new java.util.Comparator<Integer>() { @Override public int compare(Integer x, Integer y) { return Integer.compare(rank(at(ls, x)), rank(at(ls, y))); } });      // stable: same strap keeps its order
        List<float[]> all = new ArrayList<>(); List<Integer> col = new ArrayList<>(), pres = new ArrayList<>(); List<String> lab = new ArrayList<>(), sn = new ArrayList<>(), sl = new ArrayList<>();
        float[] h = r == null ? null : r.avg; int pr = r != null && r.avg != null ? r.pre : pre;
        if (h != null && h.length > 0) { all.add(h); col.add(H10_COL); lab.add("H10 chest"); pres.add(pr); v.h10First = true; }
        for (int i : ord) {
            float[] b = beats.get(i); if (b == null) continue;
            String lt = at(letters, i), nm = names.get(i) == null ? "" : names.get(i);
            all.add(b); col.add(colour(lt)); lab.add((lt.isEmpty() ? "" : lt + "  ") + nm); pres.add(pre); sn.add(nm); sl.add(lt);
        }
        int m = all.size();
        v.ser = all.toArray(new float[0][]); v.serCol = new int[m]; v.serPre = new int[m]; v.serLab = lab.toArray(new String[0]);
        for (int k = 0; k < m; k++) { v.serCol[k] = col.get(k); v.serPre[k] = pres.get(k); }
        // the one microvolt range over -300 .. +500 ms of every curve
        float lo = Float.POSITIVE_INFINITY, hi = Float.NEGATIVE_INFINITY;
        for (int k = 0; k < m; k++) { float[] b = v.ser[k]; int q = v.serPre[k]; for (int i = Math.max(0, q - BEFORE); i < Math.min(b.length, q + AFTER); i++) { float x = b[i]; if (Float.isNaN(x) || Float.isInfinite(x)) continue; if (x < lo) lo = x; if (x > hi) hi = x; } }
        if (m > 0 && lo <= hi) {
            lo = Math.min(lo, 0f); hi = Math.max(hi, 0f);
            if (hi - lo < 50f) { hi += 25f; lo -= 25f; }
            float padV = (hi - lo) * 0.08f; lo -= padV; hi += padV;
            v.oLo = lo; v.oHi = hi; v.oBar = LeadText.barUv(hi - lo); v.oBarText = uv(v.oBar) + (sn.isEmpty() ? "" : v.tag);      // the tag only when a strap's microvolts share the bar
        }
        String an = anchor == null ? "" : anchor.trim();
        v.zeroLab = an.isEmpty() ? "0 = R peak" : "0 = R peak of " + an;
        StringBuilder sb = new StringBuilder("H10 chest median beat");
        for (int i = 0; i < sn.size(); i++) sb.append(i == 0 ? " with strap " : ", strap ").append(sl.get(i)).append(" lead ").append(sn.get(i));
        v.setContentDescription(sb.append(", on one microvolt scale, 300 ms before to 500 ms after the R peak").append(an.isEmpty() ? "" : " of " + an).append('.').toString());
        return v;
    }

    /** The strip: the H10 and the lanes (A, C, B order), 5 s from the start given to setStart; runS = the run start on the H10 clock (s; NaN = count from the slice start); tag = ScaleSetting.tag(). */
    static LeadH10View strip(Context c, LeadH10.Result r, List<LeadH10.Lane> lanes, double runS, String tag) {
        LeadH10View v = new LeadH10View(c, true, r, tag);
        List<LeadH10.Lane> l = new ArrayList<>(); if (lanes != null) for (LeadH10.Lane x : lanes) if (x != null) l.add(x);
        java.util.Collections.sort(l, new java.util.Comparator<LeadH10.Lane>() { @Override public int compare(LeadH10.Lane x, LeadH10.Lane y) { return Integer.compare(rank(x.letter), rank(y.letter)); } });
        v.lanes = l;
        v.rowLab = new String[1 + l.size()]; v.rowCol = new int[1 + l.size()]; v.rowLab[0] = "H10 chest"; v.rowCol[0] = H10_COL;
        for (int k = 0; k < l.size(); k++) { v.rowLab[k + 1] = l.get(k).letter + "  " + l.get(k).lead; v.rowCol[k + 1] = colour(l.get(k).letter); }
        v.runS = Double.isInfinite(runS) ? Double.NaN : runS;
        StringBuilder sb = new StringBuilder("Five-second strip of the H10 chest ECG");
        for (LeadH10.Lane x : l) sb.append(", strap ").append(x.letter).append(" lead ").append(x.lead);
        v.setContentDescription(sb.append(", each row on its own scale, dashed lines at the H10 R waves.").toString());
        v.setStart(v.minStart());
        return v;
    }

    private static String at(List<String> l, int i) { return l == null || i < 0 || i >= l.size() || l.get(i) == null ? "" : l.get(i); }

    /** Rows of the strip (H10 + lanes). */
    int rows() { return 1 + lanes.size(); }
    /** The earliest start: the first H10 time (NaN without H10 rows). */
    double minStart() { return r == null || r.t == null || r.t.length == 0 ? Double.NaN : r.t[0]; }
    /** The latest start: the last H10 time minus 5 s (not before minStart). */
    double maxStart() { return r == null || r.t == null || r.t.length == 0 ? Double.NaN : Math.max(r.t[0], r.t[r.t.length - 1] - WIN_S); }
    double start() { return t0; }

    /** Moves the strip to start at s (H10 clock, seconds; clamped to minStart .. maxStart), works out the rows' points, scales, header and ticks, and redraws. */
    void setStart(double s) {
        double lo = minStart(), hi = maxStart();
        if (Double.isNaN(lo)) { t0 = Double.NaN; pts = new float[0][]; invalidate(); return; }
        if (Double.isNaN(s) || Double.isInfinite(s)) s = lo;
        t0 = Math.max(lo, Math.min(hi, s));
        int n = rows();
        pts = new float[n][]; rowLo = new float[n]; rowHi = new float[n]; rowBar = new float[n]; rowBarText = new String[n];
        try { pts[0] = LeadH10.h10Points(r, t0, t0 + WIN_S); } catch (Throwable e) { pts[0] = new float[0]; }
        for (int k = 1; k < n; k++) { try { pts[k] = LeadH10.lanePoints(lanes.get(k - 1), t0, t0 + WIN_S); } catch (Throwable e) { pts[k] = new float[0]; } }
        for (int k = 0; k < n; k++) {
            float[] q = pts[k]; float a = Float.POSITIVE_INFINITY, b = Float.NEGATIVE_INFINITY;
            if (q != null) for (int i = 0; i + 1 < q.length; i += 2) { float v = q[i + 1]; if (Float.isNaN(q[i]) || Float.isNaN(v) || Float.isInfinite(v)) continue; if (v < a) a = v; if (v > b) b = v; }
            if (a > b) { rowLo[k] = 1f; rowHi[k] = 0f; rowBarText[k] = ""; continue; }      // lo > hi = no points in this window
            if (b - a < 50f) { float m = (b + a) / 2f; b = m + 25f; a = m - 25f; }
            float padV = (b - a) * 0.06f; a -= padV; b += padV;
            rowLo[k] = a; rowHi[k] = b; rowBar[k] = LeadText.barUv(b - a); rowBarText[k] = uv(rowBar[k]) + (k > 0 ? tag : "");      // the strap rows: the app's scale tag
        }
        // header and ticks: seconds from the run start (the slice start without one)
        boolean fromRun = !Double.isNaN(runS);
        double base = fromRun ? runS : r.t[0];
        head = String.format(Locale.UK, fromRun ? "%d to %d s from the run start (±1 s)" : "%d to %d s of the H10 slice", Math.round(t0 - base), Math.round(t0 + WIN_S - base));
        double first = Math.ceil(t0 - base - 1e-9);
        List<Double> ts = new ArrayList<>(); for (double x = first; x <= t0 - base + WIN_S + 1e-9; x += 1.0) ts.add(x);
        tickS = new double[ts.size()]; tickLab = new String[ts.size()];
        for (int i = 0; i < tickS.length; i++) { tickS[i] = ts.get(i) + base - t0; tickLab[i] = String.format(Locale.UK, "%d s", (long) Math.rint(ts.get(i))); }      // tickS: s from t0
        invalidate();
    }

    private float d(float v) { return HealthViews.dp(getContext(), v); }

    /** The 3 dp dash, made once per dp scale. */
    private DashPathEffect dash() { float u = d(3); if (dash == null || u != dashU) { dash = new DashPathEffect(new float[] { u, u }, 0); dashU = u; } return dash; }

    @Override protected void onDraw(Canvas cv) {
        try {
            p.setPathEffect(null); p.setStyle(Paint.Style.FILL); p.setColor(CARD_BG);
            cv.drawRoundRect(0, 0, getWidth(), getHeight(), d(10), d(10), p);
            p.setTypeface(HealthViews.font(getContext(), 400));
            if (strip) drawStrip(cv); else drawOverlay(cv);
        } catch (Throwable e) { noData(cv, getWidth() / 2f, getHeight() / 2f); }
    }

    private void noData(Canvas cv, float x, float y) {
        p.setPathEffect(null); p.setStyle(Paint.Style.FILL); p.setColor(MUT); p.setTextSize(d(12)); p.setTextAlign(Paint.Align.CENTER); cv.drawText("No data", x, y, p);
    }

    private static String uv(float bar) { return bar >= 1000 ? String.format(Locale.UK, "%.0f mV", bar / 1000f) : String.format(Locale.UK, "%.0f uV", bar); }

    // ------------------------------------------------------------------ overlay
    private void drawOverlay(Canvas cv) {
        if (ser.length == 0 || oLo > oHi) { noData(cv, getWidth() / 2f, getHeight() / 2f); return; }
        float lo = oLo, hi = oHi;
        float L = d(10), R = getWidth() - d(10), T = d(10), B = getHeight() - d(22), pw = R - L, ph = B - T;
        if (pw <= 0 || ph <= 0) return;
        float yz = B - (0 - lo) / (hi - lo) * ph, xr = L + BEFORE * pw / (BEFORE + AFTER);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1f, d(0.7f))); p.setColor(0x33FFFFFF); cv.drawLine(L, yz, R, yz, p);
        p.setColor(0x55FFFFFF); p.setPathEffect(dash()); cv.drawLine(xr, T, xr, B, p); p.setPathEffect(null);
        for (int k = 0; k < ser.length; k++) {
            float[] b = ser[k]; int q = serPre[k];
            path.reset(); boolean pen = false;
            for (int i = -BEFORE; i < AFTER; i++) {
                int ix = q + i; if (ix < 0 || ix >= b.length || Float.isNaN(b[ix]) || Float.isInfinite(b[ix])) { pen = false; continue; }
                float x = L + (i + BEFORE) * pw / (BEFORE + AFTER), y = B - (b[ix] - lo) / (hi - lo) * ph;
                if (pen) path.lineTo(x, y); else { path.moveTo(x, y); pen = true; }
            }
            p.setStyle(Paint.Style.STROKE); p.setStrokeJoin(Paint.Join.ROUND); p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeWidth(d(k == 0 && h10First ? 2.4f : 2f)); p.setColor(serCol[k]); cv.drawPath(path, p);
        }
        // scale bar (top right), with the scale tag when a strap is drawn
        float bh = oBar / (hi - lo) * ph, bx = R - d(2);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(d(1.4f)); p.setColor(MUT); cv.drawLine(bx, T, bx, T + bh, p);
        p.setStyle(Paint.Style.FILL); p.setTextAlign(Paint.Align.RIGHT); p.setTextSize(d(9.5f)); cv.drawText(oBarText, bx - d(4), T + d(9), p);
        // legend (top left)
        p.setTextAlign(Paint.Align.LEFT); p.setTextSize(d(11));
        for (int k = 0; k < ser.length; k++) {
            float y = T + d(8) + k * d(15);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(d(3)); p.setColor(serCol[k]); cv.drawLine(L + d(2), y, L + d(16), y, p);
            p.setStyle(Paint.Style.FILL); p.setColor(INK); cv.drawText(serLab[k], L + d(22), y + d(4), p);
        }
        // time labels: the zero label kept clear of the two end labels (smaller text when it does not fit)
        float ty = getHeight() - d(7);
        p.setStyle(Paint.Style.FILL); p.setColor(MUT); p.setTextSize(d(10));
        float wl = p.measureText("-300 ms"), wr = p.measureText("+500 ms"), gap = d(6);
        p.setTextAlign(Paint.Align.LEFT); cv.drawText("-300 ms", L, ty, p);
        p.setTextAlign(Paint.Align.RIGHT); cv.drawText("+500 ms", R, ty, p);
        float left = L + wl + gap, right = R - wr - gap, room = right - left, wz = p.measureText(zeroLab);
        if (room > 0 && wz > room) { p.setTextSize(Math.max(d(8), d(10) * room / wz)); wz = p.measureText(zeroLab); }
        float cx = Math.max(left + wz / 2f, Math.min(right - wz / 2f, xr));
        p.setTextAlign(Paint.Align.CENTER); cv.drawText(zeroLab, cx, ty, p);
    }

    // ------------------------------------------------------------------ strip
    private void drawStrip(Canvas cv) {
        int n = rows();
        float L = d(8), R = getWidth() - d(8), T = d(4), B = getHeight() - d(24), pw = R - L;
        if (pw <= 0 || B <= T) return;
        if (Double.isNaN(t0) || pts.length < n) { noData(cv, getWidth() / 2f, getHeight() / 2f); return; }
        float rh = (B - T) / n;
        // dashed lines at the H10's R apexes
        if (r != null && r.rH != null) {
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1f, d(0.7f))); p.setColor(0x40FFFFFF); p.setPathEffect(dash());
            for (double tr : r.rH) { if (tr < t0 || tr > t0 + WIN_S) continue; float x = L + (float) ((tr - t0) / WIN_S) * pw; cv.drawLine(x, T, x, B, p); }
            p.setPathEffect(null);
        }
        for (int k = 0; k < n; k++) {
            float y0 = T + k * rh, top = y0 + d(16), bot = y0 + rh - d(4), ph = bot - top;
            int c = rowCol[k];
            if (k > 0) { p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1f, d(0.6f))); p.setColor(0x1FFFFFFF); cv.drawLine(L, y0, R, y0, p); }
            p.setStyle(Paint.Style.FILL); p.setTextAlign(Paint.Align.LEFT); p.setTextSize(d(11)); p.setColor(c); cv.drawText(rowLab[k], L, y0 + d(12), p);
            if (k == 0) { p.setTextAlign(Paint.Align.RIGHT); p.setColor(MUT); p.setTextSize(d(10)); cv.drawText(head, R, y0 + d(12), p); }
            float[] q = pts[k]; float lo = rowLo[k], hi = rowHi[k];
            if (ph <= 0) continue;
            if (q == null || lo > hi) { noData(cv, (L + R) / 2f, top + ph / 2f + d(4)); continue; }
            if (lo < 0 && hi > 0) { float yz = bot - (0 - lo) / (hi - lo) * ph; p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1f, d(0.6f))); p.setColor(0x22FFFFFF); cv.drawLine(L, yz, R, yz, p); }
            path.reset(); boolean pen = false; float px = Float.NaN;
            for (int i = 0; i + 1 < q.length; i += 2) {
                float xs = q[i], v = q[i + 1];
                if (Float.isNaN(xs) || Float.isNaN(v) || Float.isInfinite(v)) { pen = false; continue; }
                if (pen && !Float.isNaN(px) && xs - px > 0.06f) pen = false;      // a gap in the rows (a lost frame)
                float x = L + (float) (xs / WIN_S) * pw, y = bot - (v - lo) / (hi - lo) * ph;
                if (pen) path.lineTo(x, y); else { path.moveTo(x, y); pen = true; }
                px = xs;
            }
            p.setStyle(Paint.Style.STROKE); p.setStrokeJoin(Paint.Join.ROUND); p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeWidth(d(1.6f)); p.setColor(c); cv.drawPath(path, p);
            float bh = rowBar[k] / (hi - lo) * ph, bx = R - d(1);      // this row's own scale
            if (bh > 0 && bh <= ph) {
                p.setStrokeWidth(d(1.2f)); p.setColor(MUT); cv.drawLine(bx, bot - bh, bx, bot, p);
                p.setStyle(Paint.Style.FILL); p.setTextAlign(Paint.Align.RIGHT); p.setTextSize(d(9)); cv.drawText(rowBarText[k], bx - d(3), bot - d(2), p);
            }
        }
        // ticks every second from the run start (worked out in setStart)
        p.setTextSize(d(10)); p.setTextAlign(Paint.Align.CENTER);
        for (int i = 0; i < tickS.length; i++) {
            float x = L + (float) (tickS[i] / WIN_S) * pw;
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1f, d(0.8f))); p.setColor(MUT); cv.drawLine(x, B, x, B + d(5), p);
            p.setStyle(Paint.Style.FILL); cv.drawText(tickLab[i], Math.max(L + d(10), Math.min(R - d(10), x)), B + d(17), p);
        }
    }
}
