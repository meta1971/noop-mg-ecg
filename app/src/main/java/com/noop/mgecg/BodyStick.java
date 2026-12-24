package com.noop.mgecg;

// FILE VERSION 0.153.0 (24 Dec 2026): (BODYTEACH) a part whose device is not worn is dashed in the standing drawing too.
// FILE VERSION 0.153.0 (24 Dec 2026): (BODYVIEW) the plain figure for a phone that cannot draw 3D (no WebGL 2, the web view ended): the same frames (BodySolver.frameJson) as lines on a Canvas. The points are
//   pure arithmetic (points(), tested off the phone): x to his left, y up, z the way he faces at the start, metres. Measured parts are solid blue, worked-out parts dashed and paler, as in the 3D page.

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.view.View;

final class BodyStick extends View {
    static final String[] JOINTS = { "pelvis", "chest", "thigh_L", "thigh_R", "shin_L", "shin_R", "forearm_L", "forearm_R" };
    /** The points: 0 pelvis, 1 waist, 2 neck, 3 head, 4/5 shoulders L R, 6/7 elbows, 8/9 hands, 10/11 hips, 12/13 knees, 14/15 ankles, 16/17 toes. */
    static final int[][] LINES = { { 0, 1, -1 }, { 1, 2, 1 }, { 2, 3, -1 }, { 4, 5, 1 }, { 4, 6, -1 }, { 5, 7, -1 }, { 6, 8, 6 }, { 7, 9, 7 }, { 10, 11, -1 }, { 10, 12, -1 }, { 11, 13, -1 }, { 12, 14, 4 }, { 13, 15, -1 }, { 14, 16, -1 }, { 15, 17, -1 } };

    /** Numbers of "key":[..] in a frame's text, or null. */
    static double[] nums(String json, String key, int n) {
        if (json == null) return null; int i = json.indexOf("\"" + key + "\""); if (i < 0) return null; i = json.indexOf('[', i); int e = i < 0 ? -1 : json.indexOf(']', i); if (e < 0) return null;
        String[] p = json.substring(i + 1, e).split(","); if (p.length != n) return null; double[] v = new double[n];
        try { for (int k = 0; k < n; k++) { v[k] = Double.parseDouble(p[k].trim()); if (Double.isNaN(v[k]) || Double.isInfinite(v[k])) return null; } } catch (RuntimeException x) { return null; }
        return v;
    }
    /** v turned by the quaternion q (w, x, y, z), added to p. */
    static double[] at(double[] p, double[] q, double x, double y, double z) {
        double w = q[0], a = q[1], b = q[2], c = q[3], tx = 2 * (b * z - c * y), ty = 2 * (c * x - a * z), tz = 2 * (a * y - b * x);
        return new double[] { p[0] + x + w * tx + b * tz - c * ty, p[1] + y + w * ty + c * tx - a * tz, p[2] + z + w * tz + a * ty - b * tx };
    }
    /** The 18 points of a frame; joints that are missing stand upright. Null without a chest. */
    static double[][] points(String json) {
        double[][] q = new double[JOINTS.length][]; for (int i = 0; i < q.length; i++) q[i] = nums(json, JOINTS[i], 4); if (q[1] == null) return null;
        if (q[0] == null) q[0] = q[1]; for (int i = 2; i < q.length; i++) if (q[i] == null) q[i] = i < 6 ? new double[] { 1, 0, 0, 0 } : q[1];
        double[] r = nums(json, "root", 3); if (r == null) r = new double[] { 0, 0.915, 0 }; double[][] p = new double[18][]; double[] o = { 0, 0, 0 };
        p[0] = r; p[1] = at(r, q[0], 0, 0.16, 0); p[2] = at(p[1], q[1], 0, 0.39, 0); p[3] = at(p[2], q[1], 0, 0.17, 0.01);
        for (int s = 0; s < 2; s++) {
            double x = s == 0 ? 1 : -1; p[4 + s] = at(p[1], q[1], x * 0.178, 0.345, 0);
            double[] down = at(o, q[1], 0, -1, 0), fore = at(o, q[6 + s], 0, -1, 0), u = new double[3]; double l = 0; for (int k = 0; k < 3; k++) { u[k] = 0.62 * down[k] + 0.38 * fore[k]; l += u[k] * u[k]; } l = Math.sqrt(l);
            if (l < 0.05) { u = down; l = 1; } p[6 + s] = new double[] { p[4 + s][0] + 0.29 * u[0] / l, p[4 + s][1] + 0.29 * u[1] / l, p[4 + s][2] + 0.29 * u[2] / l };
            p[8 + s] = at(p[6 + s], q[6 + s], 0, -0.38, 0); p[10 + s] = at(r, q[0], x * 0.092, -0.03, 0); p[12 + s] = at(p[10 + s], q[2 + s], 0, -0.42, 0); p[14 + s] = at(p[12 + s], q[4 + s], 0, -0.42, 0); p[16 + s] = at(p[14 + s], q[4 + s], 0, -0.06, 0.16);
        }
        double low = 9; for (double[] a : p) low = Math.min(low, a[1]); for (double[] a : p) a[1] -= low;      // nothing under the floor
        return p;
    }
    /** Which way the chest faces, radians. */
    static double heading(String json) { double[] q = nums(json, "chest", 4); if (q == null) return 0; double[] f = at(new double[] { 0, 0, 0 }, q, 0, 0, 1); return Math.hypot(f[0], f[2]) < 0.3 ? Double.NaN : Math.atan2(f[0], f[2]); }

    private final Paint pt = new Paint(Paint.ANTI_ALIAS_FLAG); private final DashPathEffect dash; private double[][] p; private boolean[] on = new boolean[JOINTS.length]; private double yaw; private boolean seen;
    BodyStick(Context c) { super(c); float d = c.getResources().getDisplayMetrics().density; dash = new DashPathEffect(new float[] { 7 * d, 6 * d }, 0); setContentDescription("Plain figure of your body"); }
    /** The newest frame (null = no picture); gap = joints whose device is silent. */
    void frame(String json, String gap) {
        double[][] n = points(json); if (n == null) { if (json == null) { p = null; invalidate(); } return; } p = n; double h = heading(json); if (!seen && !Double.isNaN(h)) { yaw = h + 0.5; seen = true; }
        for (int i = 0; i < on.length; i++) on[i] = (i == 1 || i == 4 || i == 6 || i == 7) && (gap == null || !(" " + gap + " ").contains(" " + JOINTS[i] + " ")); invalidate();
    }
    @Override protected void onDraw(Canvas c) {
        if (p == null || getWidth() <= 0) return; float d = getResources().getDisplayMetrics().density, s = Math.min((getHeight() - 90 * d) / 2.05f, getWidth() / 1.9f), cx = getWidth() / 2f, by = getHeight() - 34 * d; if (s <= 0) return;
        float[][] x = new float[p.length][]; for (int i = 0; i < x.length; i++) { double a = p[i][0] - p[0][0], b = p[i][2] - p[0][2]; x[i] = new float[] { (float) (cx + s * (a * Math.cos(yaw) - b * Math.sin(yaw))), (float) (by - s * p[i][1] + s * 0.12 * (a * Math.sin(yaw) + b * Math.cos(yaw))) }; }
        pt.setStyle(Paint.Style.STROKE); pt.setPathEffect(null); pt.setStrokeWidth(d); pt.setColor(0xFF2A3847); c.drawLine(20 * d, by, getWidth() - 20 * d, by, pt); pt.setStrokeCap(Paint.Cap.ROUND);
        for (int[] l : LINES) { boolean m = l[2] >= 0 && on[l[2]]; pt.setColor(m ? 0xFF4A9BFF : 0x99B9C4D0); pt.setStrokeWidth((m ? 9 : 5) * d); pt.setPathEffect(m ? null : dash); c.drawLine(x[l[0]][0], x[l[0]][1], x[l[1]][0], x[l[1]][1], pt); }
        pt.setPathEffect(null); pt.setStrokeWidth(4 * d); pt.setColor(0xFFB9C4D0); c.drawCircle(x[3][0], x[3][1], 0.095f * s, pt);
    }
}
