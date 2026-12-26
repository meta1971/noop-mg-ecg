package com.noop.mgecg;

// FILE VERSION 0.155.0 (25 Dec 2026): (CHEST3) NEW. The averaged beat in 12 leads on ECG paper: three rows of four, one small square = 0.04 s and 0.1 mV (25 mm/s, 10 mm/mV when a square is 1 mm). The squares grow with the
//   view's width, so the picture keeps its proportions. An empty box says 'not recorded'; a name with a star is worked out from other leads. Nothing is stored or sent.

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

final class Lead12View extends View {
    static final int BOX = 22, HIGH = 26, COLS = 4, ROWS = 3, LEFT = 60;      // small squares: a box is 0.88 s wide and 2.6 mV high (taller when a lead needs it); LEFT = samples drawn before the spike x 2 ms = 120 ms more than the P wave needs
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); private final Path path = new Path(); private Lead12.Result r = new Lead12.Result(); private int[] high = { HIGH, HIGH, HIGH }, up = { 16, 16, 16 };

    Lead12View(Context c) { super(c); }
    /** Squares above and below the zero line for a row: what its leads need, 8 above and 8 below at least. */
    static int[] room(Lead12.Result r, int row) {
        double hi = 0.6, lo = -0.6; for (String n : Lead12.SHEET[row]) { Lead12.Lead l = r.leads.get(n); if (l != null) for (int i = FROM; i < Math.min(r.end, FROM + SHOWN); i++) { hi = Math.max(hi, l.uv[i] / 1000.0); lo = Math.min(lo, l.uv[i] / 1000.0); } }
        return new int[] { Math.min(40, (int) Math.ceil(hi * 10) + 5), Math.min(40, (int) Math.ceil(-lo * 10) + 2) };      // 5 above: the lead's name
    }
    static final int FROM = Lead12.PRE - 130, SHOWN = BOX * 20 - 10;      // 260 ms before the spike, then as far as the box goes
    void set(Lead12.Result x) { r = x; for (int i = 0; i < ROWS; i++) { int[] m = room(x, i); up[i] = m[0]; high[i] = m[0] + m[1]; } setContentDescription(words(x)); requestLayout(); invalidate(); }
    static String words(Lead12.Result x) { StringBuilder b = new StringBuilder("Average beat in 12 leads. "); for (String[] row : Lead12.SHEET) for (String n : row) { Lead12.Lead l = x.leads.get(n); b.append(n).append(l == null ? " not recorded. " : l.measured ? " measured. " : " worked out. "); } return b.toString(); }
    int squaresHigh() { return high[0] + high[1] + high[2] + 2; }
    int wide; @Override protected void onMeasure(int ws, int hs) { int w = wide > 0 ? wide : MeasureSpec.getSize(ws); setMeasuredDimension(w, Math.round(w / (float) (BOX * COLS + 1) * squaresHigh())); }

    @Override protected void onDraw(Canvas cv) {
        try {
            float q = getWidth() / (float) (BOX * COLS + 1); int nx = BOX * COLS + 1, ny = squaresHigh(); if (!(q > 0)) return;
            p.setStyle(Paint.Style.FILL); p.setColor(0xFFFFF7F4); cv.drawRect(0, 0, getWidth(), getHeight(), p); p.setStyle(Paint.Style.STROKE);
            for (int k = 0; k <= nx; k++) { p.setStrokeWidth(k % 5 == 0 ? 1.6f : 0.8f); p.setColor(k % 5 == 0 ? 0xFFE9A8A0 : 0xFFF6D9D4); cv.drawLine(k * q, 0, k * q, ny * q, p); }
            for (int k = 0; k <= ny; k++) { p.setStrokeWidth(k % 5 == 0 ? 1.6f : 0.8f); p.setColor(k % 5 == 0 ? 0xFFE9A8A0 : 0xFFF6D9D4); cv.drawLine(0, k * q, nx * q, k * q, p); }
            float top = 1; for (int row = 0; row < ROWS; row++) {
                for (int col = 0; col < COLS; col++) {
                    String n = Lead12.SHEET[row][col]; Lead12.Lead l = r.leads.get(n); float x0 = col * BOX + 0.5f, y0 = top + up[row];
                    p.setPathEffect(null); p.setStyle(Paint.Style.FILL); p.setTypeface(HealthViews.font(getContext(), 600)); p.setTextSize(Math.max(3.4f * q, HealthViews.dp(getContext(), 12))); p.setColor(l == null ? 0xFF8A7E7C : 0xFF1C1716); cv.drawText(l != null && !l.measured ? n + "*" : n, (x0 + 1) * q, (top + 3.6f) * q, p);
                    if (l == null) { p.setTextSize(Math.max(2.4f * q, HealthViews.dp(getContext(), 10))); cv.drawText("not recorded", (x0 + 1) * q, (top + 7.4f) * q, p); continue; }
                    path.reset(); int end = Math.min(r.end, FROM + SHOWN); for (int i = FROM; i < end; i++) { float x = (x0 + (i - FROM) / 20f) * q, y = (y0 - l.uv[i] / 100f) * q; if (i == FROM) path.moveTo(x, y); else path.lineTo(x, y); }
                    p.setStyle(Paint.Style.STROKE); p.setStrokeJoin(Paint.Join.ROUND); p.setStrokeWidth(Math.max(2f, 0.42f * q)); p.setColor(0xFF1C1716); cv.drawPath(path, p);
                }
                top += high[row];
            }
        } catch (Throwable ignored) { }
    }
}
