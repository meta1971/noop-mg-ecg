package com.noop.mgecg;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

import java.util.List;

// FILE VERSION 0.123.0 (7 Dec 2026, LEADUX): NEW. Draws one picture of a lead run (LeadDraw: the seated body map or the clasp close-up) with Canvas paths, no bitmaps. The steps are worked out once per
// run and size (main thread, pure arithmetic, no files).
final class LeadDiagram extends View {
    private final boolean body;
    private String run = "";
    private List<LeadDraw.Op> ops; private int opsW, opsH;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF rf = new RectF();

    LeadDiagram(Context c, boolean body) { super(c); this.body = body; }

    void setRun(String r) {
        String n = r == null ? "" : r;
        if (n.equals(run)) return;
        run = n; ops = null;
        try {
            StringBuilder sb = new StringBuilder(body ? "Body map of run " : "Clasp close-up of run ").append(TriGo.base(n)).append(": ");
            for (String[] row : LeadPlace.rows(n)) sb.append("strap ").append(row[0]).append(" on the ").append(row[2]).append(", ").append(row[3]).append("; ");
            setContentDescription(sb.toString());
        } catch (Throwable ignored) { }
        invalidate();
    }

    @Override protected void onDraw(Canvas cv) {
        try {
            int w = getWidth(), h = getHeight(); if (w <= 0 || h <= 0 || run.isEmpty()) return;
            float d = getResources().getDisplayMetrics().density;
            if (ops == null || opsW != w || opsH != h) { ops = body ? LeadDraw.body(run, w / d, h / d) : LeadDraw.clasp(run, w / d, h / d); opsW = w; opsH = h; }
            for (LeadDraw.Op o : ops) draw(cv, o, d);
        } catch (Throwable ignored) { }
    }

    private void draw(Canvas cv, LeadDraw.Op o, float d) {
        p.setPathEffect(null); p.setShader(null);
        switch (o.kind) {
            case LeadDraw.PATH: {
                path.reset();
                for (int i = 0; i + 1 < o.pts.length; i += 2) { if (i == 0) path.moveTo(o.pts[i] * d, o.pts[i + 1] * d); else path.lineTo(o.pts[i] * d, o.pts[i + 1] * d); }
                p.setColor(o.color);
                if (o.fill) { path.close(); p.setStyle(Paint.Style.FILL); }
                else { p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(o.stroke * d); p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeJoin(Paint.Join.ROUND); if (o.dash) p.setPathEffect(new DashPathEffect(new float[] { 3f * d, 3f * d }, 0)); }
                cv.drawPath(path, p);
                break;
            }
            case LeadDraw.RRECT:
                rf.set(o.x * d, o.y * d, (o.x + o.w) * d, (o.y + o.h) * d);
                p.setStyle(Paint.Style.FILL); p.setColor(o.color); cv.drawRoundRect(rf, o.r * d, o.r * d, p);
                if (o.edgeW > 0f && o.edge != 0) { p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(o.edgeW * d); p.setColor(o.edge); cv.drawRoundRect(rf, o.r * d, o.r * d, p); }
                break;
            case LeadDraw.CIRCLE:
                p.setStyle(Paint.Style.FILL); p.setColor(o.color); cv.drawCircle(o.x * d, o.y * d, o.r * d, p);
                if (o.edgeW > 0f && o.edge != 0) { p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(o.edgeW * d); p.setColor(o.edge); cv.drawCircle(o.x * d, o.y * d, o.r * d, p); }
                break;
            case LeadDraw.TEXT:
                p.setStyle(Paint.Style.FILL); p.setColor(o.color); p.setTextSize(o.size * d); p.setTypeface(HealthViews.font(getContext(), o.weight));
                p.setTextAlign(o.align == 1 ? Paint.Align.CENTER : o.align == 2 ? Paint.Align.RIGHT : Paint.Align.LEFT);
                cv.drawText(o.text, o.x * d, o.y * d, p);
                break;
            case LeadDraw.HATCH: {
                rf.set(o.x * d, o.y * d, (o.x + o.w) * d, (o.y + o.h) * d);
                path.reset(); path.addRoundRect(rf, o.r * d, o.r * d, Path.Direction.CW);
                int save = cv.save();
                cv.clipPath(path);
                p.setStyle(Paint.Style.FILL); p.setColor(0x1AFFFFFF); cv.drawRect(rf, p);
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1f, 1.1f * d)); p.setColor(o.color); p.setStrokeCap(Paint.Cap.BUTT);
                float step = Math.max(2f, o.stroke * d);
                for (float x = rf.left - rf.height(); x < rf.right; x += step) cv.drawLine(x, rf.bottom, x + rf.height(), rf.top, p);
                cv.restoreToCount(save);
                p.setStrokeWidth(Math.max(1f, 0.8f * d)); p.setColor(0x66C9D2DC); cv.drawRoundRect(rf, o.r * d, o.r * d, p);
                break;
            }
            default: break;
        }
    }
}
