package com.noop.mgecg;

// FILE VERSION 0.154.0 (24 Dec 2026): (PADS) NEW. Where every strap, pad and lead goes in the lying gel-pad runs: a body from the front, straps as coloured letters, pads as white boxes, leads as lines. Strap B stands at
//   the run's chest site and its lead goes to the arm pad, or to the breastbone pad in the Lewis run. Drawn with Canvas from fixed points; no files.
// 0.155.0 CHEST3 (26 Dec 2026): the pictures of the guided recordings: straps on both wrists and the left ankle; One clip (three leads to one join on the belly, the clip on the arm pad), its test (no chest pads yet) and Own clip (three separate leads).

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

final class LeadPadsView extends View {
    private static final int A = 0xFF4EA3F2, B = 0xFFFF6F6F, C = 0xFF57C98A, BODY = 0xFF2A3644, EDGE = 0xFF56677A, INK = HealthViews.INK, MUT = HealthViews.MUT;
    private static final float W = 1000f, H = 900f;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); private final Path path = new Path(); private final RectF rf = new RectF(); private String run = "PDV1";

    LeadPadsView(Context c) { super(c); setRun("PDV1"); }
    void setRun(String r) {
        // was: run = LeadPads.chest(r) ? r : "PDV1";      // 0.155.0 CHEST3 (was)
        run = LeadPads.handsOff(r) ? r : "PDV1";      // 0.155.0 CHEST3
        // was: setContentDescription("Picture. Strap A on the left wrist, its lead to the back of the right forearm. Strap C on the left thigh, its lead to the back of the left forearm. Strap B at " + LeadPads.site(run) + ", its lead to " + LeadPads.pad(LeadPads.role(run, "B")) + ".");      // 0.155.0 CHEST3 (was)
        if (LeadClip.is(run)) setContentDescription("Picture. Strap A on the left wrist, B on the right wrist, C on the left ankle. " + (LeadClip.own(run) ? "A's lead goes to a pad on the right forearm, C's lead to a pad on the left forearm, B's lead is the clip, on the pad at V1." : "Their three leads meet on the belly; one lead goes from there to the arm pad on the right forearm.") + (LeadClip.TEST.equals(run) ? "" : " Pads at V1 to V6 and at the top of the breastbone.")); else setContentDescription("Picture. Strap A on the left wrist, its lead to the back of the right forearm. Strap C on the left thigh, its lead to the back of the left forearm. Strap B at " + LeadPads.site(run) + ", its lead to " + LeadPads.pad(LeadPads.role(run, "B")) + ".");      // 0.155.0 CHEST3
        invalidate();
    }
    /** The height that keeps the picture's shape for a width. */
    static int heightFor(int w) { return Math.round(w * H / W); }

    /** Strap B's place on the drawn chest, from the front (his left is on the right of the picture). */
    static float[] siteAt(String v) {
        return "V2".equals(v) ? new float[] { 536, 300 } : "V3".equals(v) ? new float[] { 565, 325 } : "V4".equals(v) ? new float[] { 594, 350 } : "V5".equals(v) ? new float[] { 622, 350 } : "V6".equals(v) ? new float[] { 646, 350 } : new float[] { 464, 300 };
    }

    @Override protected void onDraw(Canvas cv) {
        try {
            float k = Math.min(getWidth() / W, getHeight() / H); if (!(k > 0)) return;
            int save = cv.save(); cv.translate((getWidth() - W * k) / 2f, 0); cv.scale(k, k);
            // the body
            shape(cv, 372, 170, 500, 152, 628, 170, 646, 300, 622, 640, 378, 640, 354, 300);
            shape(cv, 372, 172, 322, 190, 312, 250, 268, 480, 250, 640, 296, 646, 322, 490, 358, 300);
            shape(cv, 628, 172, 678, 190, 688, 250, 732, 480, 750, 640, 704, 646, 678, 490, 642, 300);
            shape(cv, 378, 640, 622, 640, 612, 880, 528, 880, 505, 690, 495, 690, 472, 880, 388, 880);
            dot(cv, 500, 78, 56); dot(cv, 272, 668, 26); dot(cv, 728, 668, 26);
            p.setStyle(Paint.Style.FILL); p.setColor(0xFF465668); rf.set(488, 190, 512, 372); cv.drawRoundRect(rf, 10, 10, p);
            p.setColor(0xFF76869A); rf.set(364, 452, 636, 472); cv.drawRect(rf, p); rf.set(468, 444, 532, 480); cv.drawRoundRect(rf, 14, 14, p);
            text(cv, "H10", 500, 510, 24, MUT, 1);
            if (LeadClip.is(run)) { clip(cv, LeadClip.own(run), LeadClip.TEST.equals(run)); cv.restoreToCount(save); return; }      // 0.155.0 CHEST3
            // the leads
            float[] b = siteAt(LeadPads.site(run)); boolean lw = LeadPads.lewis(run);
            lead(cv, A, 712, 606, 500, 720, 290, 570); lead(cv, C, 566, 762, 650, 700, 704, 520);
            if (lw) lead(cv, B, b[0] - 14, b[1] - 20, b[0] - 30, 250, 462, 210); else lead(cv, B, b[0] - 20, b[1] - 6, (b[0] + 350) / 2f, 240, 340, 306);
            // pads, then straps
            pad(cv, A, 274, 554); pad(cv, C, 712, 500); if (lw) pad(cv, B, 460, 194); else pad(cv, B, 328, 310);
            strap(cv, A, "A", 727, 612); strap(cv, C, "C", 556, 770); strap(cv, B, "B", b[0], b[1]);
            // the words
            text(cv, "Your right", 40, 60, 28, MUT, 0); text(cv, "Your left", 960, 60, 28, MUT, 2);
            text(cv, "pad: back of", 40, 548, 28, A, 0); text(cv, "right forearm", 40, 582, 28, A, 0);
            text(cv, "pad: back of", 960, 482, 28, C, 2); text(cv, "left forearm", 960, 516, 28, C, 2); text(cv, "A: left wrist", 960, 622, 28, A, 2); text(cv, "C: left thigh", 960, 780, 28, C, 2);
            if (lw) { text(cv, "pad: top of", 40, 176, 28, B, 0); text(cv, "breastbone", 40, 210, 28, B, 0); } else { text(cv, "pad: inside of", 40, 290, 28, B, 0); text(cv, "right upper arm", 40, 324, 28, B, 0); }
            text(cv, "B at " + LeadPads.site(run), 960, 250, 28, B, 2);
            cv.restoreToCount(save);
        } catch (Throwable ignored) { }
    }
    // 0.155.0 CHEST3 begin
    private void clip(Canvas cv, boolean own, boolean test) {
        final int G = 0xFFF2C14E, J = 0xFFB9C4D0; float[][] v = { siteAt("V1"), siteAt("V2"), { 563, 324 }, { 590, 350 }, { 620, 358 }, { 652, 358 }, { 474, 196 }, { 292, 480 }, { 708, 480 } };
        if (own) { lead(cv, A, 714, 600, 520, 640, 306, 486); lead(cv, C, 566, 826, 640, 700, 700, 500); lead(cv, G, 286, 600, 380, 470, 464, 318); }
        else { lead(cv, A, 714, 600, 640, 600, 520, 562); lead(cv, B, 286, 600, 360, 610, 480, 566); lead(cv, C, 566, 826, 480, 720, 500, 582); lead(cv, G, 478, 552, 390, 550, 308, 488); }
        for (int i = 0; i < v.length; i++) { if (i == 8 && !own || test && i != 7) continue; boolean here = own ? i == 0 : i == 7; rf.set(v[i][0] - 11, v[i][1] - 14, v[i][0] + 11, v[i][1] + 14); p.setPathEffect(null); p.setStyle(Paint.Style.FILL); p.setColor(0xFFFFFFFF); cv.drawRoundRect(rf, 5, 5, p); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(5); p.setColor(here ? G : own && i == 7 ? A : own && i == 8 ? C : EDGE); cv.drawRoundRect(rf, 5, 5, p); }
        if (!own) { rf.set(470, 546, 530, 584); p.setStyle(Paint.Style.FILL); p.setColor(J); cv.drawRoundRect(rf, 8, 8, p); }
        strap(cv, A, "A", 727, 606); strap(cv, B, "B", 273, 606); strap(cv, C, "C", 572, 840);
        text(cv, "Your right", 40, 60, 28, MUT, 0); text(cv, "Your left", 960, 60, 28, MUT, 2); text(cv, "B: right wrist", 40, 640, 28, B, 0); text(cv, "A: left wrist", 960, 640, 28, A, 2); text(cv, "C: left ankle", 960, 850, 28, C, 2);
        text(cv, "arm pad", 40, 480, 28, own ? A : G, 0); if (own) text(cv, "pad", 960, 480, 28, C, 2); else { text(cv, "the clip on it", 40, 514, 28, G, 0); text(cv, "the join,", 960, 730, 28, J, 2); text(cv, "on a dry cloth", 960, 764, 28, J, 2); }
        if (!test) { text(cv, "top pad", 40, 206, 28, INK, 0); text(cv, own ? "V1 (the clip)" : "V1 and V2:", 40, 296, 28, own ? G : INK, 0); text(cv, own ? "and V2:" : "each side of", 40, 330, 28, INK, 0); text(cv, own ? "each side" : "the breastbone", 40, 364, 28, INK, 0); text(cv, "V3 to V6", 960, 360, 28, INK, 2); }
    }
    // 0.155.0 CHEST3 end
    private void shape(Canvas cv, float... q) {
        path.reset(); for (int i = 0; i + 1 < q.length; i += 2) if (i == 0) path.moveTo(q[0], q[1]); else path.lineTo(q[i], q[i + 1]); path.close();
        p.setPathEffect(null); p.setStyle(Paint.Style.FILL); p.setColor(BODY); cv.drawPath(path, p); p.setStyle(Paint.Style.STROKE); p.setStrokeJoin(Paint.Join.ROUND); p.setStrokeWidth(3); p.setColor(EDGE); cv.drawPath(path, p);
    }
    private void dot(Canvas cv, float x, float y, float r) { p.setPathEffect(null); p.setStyle(Paint.Style.FILL); p.setColor(BODY); cv.drawCircle(x, y, r, p); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3); p.setColor(EDGE); cv.drawCircle(x, y, r, p); }
    private void lead(Canvas cv, int c, float x, float y, float mx, float my, float x2, float y2) { path.reset(); path.moveTo(x, y); path.quadTo(mx, my, x2, y2); p.setPathEffect(null); p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeWidth(7); p.setColor(c); cv.drawPath(path, p); }
    private void pad(Canvas cv, int c, float x, float y) { rf.set(x - 16, y - 21, x + 16, y + 21); p.setPathEffect(null); p.setStyle(Paint.Style.FILL); p.setColor(0xFFFFFFFF); cv.drawRoundRect(rf, 6, 6, p); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(6); p.setColor(c); cv.drawRoundRect(rf, 6, 6, p); }
    private void strap(Canvas cv, int c, String s, float x, float y) { rf.set(x - 25, y - 25, x + 25, y + 25); p.setPathEffect(null); p.setStyle(Paint.Style.FILL); p.setColor(c); cv.drawRoundRect(rf, 10, 10, p); text(cv, s, x, y + 11, 32, 0xFF05131E, 1); }
    private void text(Canvas cv, String s, float x, float y, float size, int c, int al) { p.setPathEffect(null); p.setStyle(Paint.Style.FILL); p.setColor(c); p.setTextSize(size); p.setTypeface(HealthViews.font(getContext(), 600)); p.setTextAlign(al == 1 ? Paint.Align.CENTER : al == 2 ? Paint.Align.RIGHT : Paint.Align.LEFT); cv.drawText(s, x, y, p); }
}
