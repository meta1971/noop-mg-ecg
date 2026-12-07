package com.noop.mgecg;

// FILE VERSION 0.119.0 (6 Dec 2026): NEW. The night as a HYPNOGRAM on Rest (THE WHOLE NIGHT card; replaces HealthViews.StageFlowView there): time along the bottom from bedtime to waking with the
//   clock hours (StageRingLayout.ticks, numbered every one, two, three or four hours as the width allows) and the bed / waking times at the ends; four rows from the top, awake, REM, light, deep
//   (the standard order), each with its name and a faint track in its colour; every block (StageRingLayout.Block: start, end, stage, confidence) a bar in its row and colour (the same
//   colour-blind-safe palette as the night ring); thin steps join the rows where the stage changes; a block under StageRingLayout.SURE_MIN confidence is lighter and HATCHED in the same colour,
//   never another one; nothing known: a gap. Draws only from the block list, so a new stager just fills that list. Text in sp (follows the text-size setting). Display only.

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.TypedValue;
import android.view.View;

import java.util.List;
import java.util.TimeZone;

import static com.noop.mgecg.HealthViews.*;

final class HypnogramView extends View {
    private final List<StageRingLayout.Block> blocks; private final long bed, end;
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG), line = new Paint(Paint.ANTI_ALIAS_FLAG), txt = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rc = new RectF();

    HypnogramView(Context c, List<StageRingLayout.Block> blocks, long bed, long end) {
        super(c);
        this.blocks = blocks; this.bed = bed; this.end = end;
        fill.setStyle(Paint.Style.FILL); line.setStyle(Paint.Style.STROKE); line.setStrokeCap(Paint.Cap.BUTT);
        setContentDescription(StageRingLayout.describe(null, bed, end, StageRingLayout.secs(blocks), TimeZone.getDefault()));
    }

    private float sp(float v) { return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v, getResources().getDisplayMetrics()); }

    @Override protected void onDraw(Canvas cv) {
        Context c = getContext();
        float w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0 || end <= bed) return;
        TimeZone tz = TimeZone.getDefault();
        float ts = Math.min(sp(10.5f), h / 11f), dot = dp(c, 6);
        txt.setTypeface(font(c, 400)); txt.setTextSize(ts);
        float nameW = 0f; for (String s : StageRingLayout.NAME) nameW = Math.max(nameW, txt.measureText(s));
        float x0 = dot + dp(c, 5) + nameW + dp(c, 8), pw = w - x0 - dp(c, 2);
        float axis = ts * 1.5f + dp(c, 6), y0 = dp(c, 2), ph = h - axis - y0, rh = ph / 4f, bh = rh * StageRingLayout.BAND;
        // rows: a dot and the name in the stage's colour family, a faint track
        for (int r = 0; r < 4; r++) {
            int st = StageRingLayout.ROW_STAGE[r], col = StageRingLayout.COL[st];
            float y = StageRingLayout.rowY(r, y0, ph);
            fill.setColor(col); cv.drawCircle(dot / 2f, y, dot / 2f, fill);
            txt.setTextAlign(Paint.Align.LEFT); txt.setColor(UxKit.muted(c, MUT)); cv.drawText(StageRingLayout.NAME[st], dot + dp(c, 5), y + ts * 0.36f, txt);
            fill.setColor(DotRing.withA(col, StageRingLayout.GUIDE_ALPHA)); rc.set(x0, y - bh / 2f, x0 + pw, y + bh / 2f); cv.drawRect(rc, fill);
        }
        // clock hours: a faint line up through the rows, a tick and the hour under the axis; bedtime and waking at the ends
        List<StageRingLayout.Tick> ticks = StageRingLayout.ticks(bed, end, tz);
        float[] pos = new float[ticks.size()];
        for (int k = 0; k < pos.length; k++) pos[k] = StageRingLayout.x(ticks.get(k).ts, bed, end, x0, pw);
        StageRingLayout.label(ticks, pos, pw * 3600f / (end - bed), txt.measureText("00"), x0, x0 + pw, txt.measureText("00:00") + 0.7f * txt.measureText("00"));
        float yb = y0 + ph, ty = yb + dp(c, 4) + ts;
        line.setStrokeWidth(Math.max(1f, dp(c, 1f)));
        for (int k = 0; k < ticks.size(); k++) {
            line.setColor(0x0FFFFFFF); cv.drawLine(pos[k], y0, pos[k], yb, line);
            line.setColor(DotRing.withA(MUT, 0.75f)); cv.drawLine(pos[k], yb, pos[k], yb + dp(c, 3), line);
            if (ticks.get(k).label) { txt.setTextAlign(Paint.Align.CENTER); txt.setColor(UxKit.muted(c, MUT)); cv.drawText(StageRingLayout.hh(ticks.get(k).hour), pos[k], ty, txt); }
        }
        line.setColor(0x26FFFFFF); cv.drawLine(x0, yb, x0 + pw, yb, line);
        txt.setColor(INK);
        txt.setTextAlign(Paint.Align.LEFT); cv.drawText(StageRingLayout.clock(bed, tz), x0, ty, txt);
        txt.setTextAlign(Paint.Align.RIGHT); cv.drawText(StageRingLayout.clock(end, tz), x0 + pw, ty, txt);
        if (blocks == null) return;
        // steps between rows where the stage changes
        line.setColor(DotRing.withA(0xFFFFFFFF, StageRingLayout.STEP_ALPHA));
        for (long[] s : StageRingLayout.steps(blocks)) {
            float x = StageRingLayout.x(s[0], bed, end, x0, pw);
            cv.drawLine(x, StageRingLayout.rowY(StageRingLayout.row((int) s[1]), y0, ph), x, StageRingLayout.rowY(StageRingLayout.row((int) s[2]), y0, ph), line);
        }
        // the blocks
        float hatch = Math.max(dp(c, 3.5f), bh / 3f), hw = Math.max(1f, dp(c, 1.3f));
        for (StageRingLayout.Block b : blocks) {
            int r = StageRingLayout.row(b.stage); if (r < 0) continue;
            int col = StageRingLayout.color(b.stage);
            float y = StageRingLayout.rowY(r, y0, ph), xa = StageRingLayout.x(b.start, bed, end, x0, pw), xb = Math.max(xa + 1f, StageRingLayout.x(b.end, bed, end, x0, pw));
            rc.set(xa, y - bh / 2f, xb, y + bh / 2f);
            if (b.sure()) { fill.setColor(DotRing.withA(col, StageRingLayout.BAND_ALPHA)); cv.drawRect(rc, fill); continue; }
            fill.setColor(DotRing.withA(col, StageRingLayout.UNSURE_UNDER)); cv.drawRect(rc, fill);
            int sc = cv.save();
            try {
                cv.clipRect(rc);
                line.setStrokeWidth(hw); line.setColor(DotRing.withA(col, StageRingLayout.STRIPE_ALPHA));
                for (float x = xa - bh; x < xb + hatch; x += hatch) cv.drawLine(x, rc.bottom, x + bh, rc.top, line);
            } finally { cv.restoreToCount(sc); }
            line.setStrokeWidth(Math.max(1f, dp(c, 0.8f))); line.setColor(DotRing.withA(col, 0.55f)); cv.drawRect(rc, line);
        }
    }
}
