package com.noop.mgecg;

// FILE VERSION 0.147.0 (19 Dec 2026): (R1) ECGRING 3B2 (his pick): the first 10 beats of the reading at their own gaps (MAX_PER_TURN 40 -> 10), the R spike OUTWARD (radius R x (1 + amp x v), amp 0.28 = AMP_OUT; was AMP_TODAY 0.18 inward), the ring radius cut to R / (1 + amp) so the spikes stay in view; sphere, line widths and colours unchanged; caption and content description say 'the first 10 beats'. (R1, C1) v clamped to [-1, 1] so a T wave taller than R stays inside the ring.
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

// FILE VERSION 0.144.0 (17 Dec 2026): (ECGRING) NEW. THE READING'S OWN ECG ROUND THE RING (his words 17 Dec 18:03 'Also change the image on the ECG screen. Left of the 59 BPM. Use the ECG waveform
// round the circumference, like the other rings'). Replaces the beat disc (EcgBoard.BeatDiscView: one dot per beat on a spiral) on the ECG card for a reading with an averaged beat.
//  Style: the other rings' (SphereRing, 0.107.0 / 0.112.0): the glowing particle sphere (SphereRing.layers, amber = the card's gold), the trace round the limb with the R spike pointing INWARD
//  (radius R x (1 - amp x v), amp = SphereRing.AMP_TODAY), the same line widths and paints (glow, core, faint). Content: THIS reading: its beats in order clockwise from 12 o'clock, one turn =
//  the whole reading or its first MAX_PER_TURN (40) beats; each beat drawn from the reading's own averaged beat (EcgBoard.Lite.avg, R wave scaled to 1, upright), placed at its own time, so the
//  spacing follows each beat-to-beat gap (a longer gap is wider spacing: breathing still shows); a gap that was not measured (outside 300 to 2000 ms) gets the reading's median gap and is drawn
//  grey; an early beat's spike is white. Pure layout (layout, traceXY) tested off the phone; the View builds its paths when its size is known: onDraw allocates nothing. Nothing is stored.
final class EcgRing {
    private EcgRing() {}

    // was: static final int MAX_PER_TURN = 40, MIN_BEATS = 5;      // 0.147.0 R1 (was)
    static final int MAX_PER_TURN = 10, MIN_BEATS = 5;      // 0.147.0 R1: the first 10 beats of the reading, at their own gaps (his pick 3B2; was 40)
    static final float AMP_OUT = 0.28f;      // 0.147.0 R1: the R spike points OUTWARD by 28 % of the ring radius (was SphereRing.AMP_TODAY 0.18, inward); the ring radius is cut to R / (1 + AMP_OUT)
    static final int FS = EcgBoard.FS;
    /** The early-beat mark (+-60 ms about the R wave) and the baseline step between beat windows (ms). Each beat window is drawn at every sample (2 ms). */
    static final double EARLY_MS = 60.0, FILL_MS = 20.0;
    static final int GOLD = 0, GREY = 1, WHITE = 2;

    /** Where each shown beat sits on the turn. t[k] = beat k's R wave (0..1 clockwise from 12 o'clock), gap[k] = ms from beat k to beat k + 1 (the last one: to the turn's end), grey[k] = that gap
     *  was not measured (median gap used), early[k]; total = ms of one turn; truncated = only the first n beats of the reading are shown. */
    static final class Layout {
        int n; double[] t, gap; boolean[] grey, early; double totalMs; boolean truncated; int beatsInReading;
    }

    /** seqMs = every gap between neighbouring beats in order (NaN = not measured), early = per gap's later beat... as EcgBoard.Lite.seqEarly (per gap). null when there are under MIN_BEATS beats or no
     *  measured gap (the caller keeps the old picture or none). */
    static Layout layout(double[] seqMs, boolean[] early, int maxBeats) {
        if (seqMs == null || seqMs.length + 1 < MIN_BEATS) return null;
        double[] ok = new double[seqMs.length]; int m = 0; for (double v : seqMs) if (!Double.isNaN(v) && v > 0) ok[m++] = v;
        if (m == 0) return null;
        double[] s = Arrays.copyOf(ok, m); Arrays.sort(s); double med = m % 2 == 1 ? s[m / 2] : 0.5 * (s[m / 2 - 1] + s[m / 2]);
        Layout L = new Layout(); L.beatsInReading = seqMs.length + 1;
        int n = Math.min(L.beatsInReading, Math.max(MIN_BEATS, maxBeats)); L.n = n; L.truncated = n < L.beatsInReading;
        L.t = new double[n]; L.gap = new double[n]; L.grey = new boolean[n]; L.early = new boolean[n];
        for (int k = 0; k < n; k++) {
            boolean real = k < seqMs.length && !Double.isNaN(seqMs[k]) && seqMs[k] > 0;
            L.gap[k] = real ? seqMs[k] : med; L.grey[k] = !real;      // the last gap of a whole reading closes the turn: not a measured gap, so grey
            L.early[k] = k > 0 && early != null && k - 1 < early.length && early[k - 1];      // seqEarly[i] belongs to the gap ending at beat i + 1
        }
        double acc = 0; for (int k = 0; k < n; k++) { L.t[k] = acc; acc += L.gap[k]; }
        L.totalMs = acc; for (int k = 0; k < n; k++) L.t[k] /= acc;
        return L;
    }

    /** The averaged beat as the ring's shape: level taken off (its first 40 ms), R wave (sample pre) scaled to +1 (turned over when it points down). null when unusable. */
    static float[] shape(float[] avg, int pre) {
        if (avg == null || avg.length < 20 || pre <= 0 || pre >= avg.length) return null;
        double base = 0; int nb = Math.min(20, pre); for (int i = 0; i < nb; i++) base += avg[i]; base /= nb;
        double r = 0; for (int i = Math.max(0, pre - 10); i <= Math.min(avg.length - 1, pre + 10); i++) if (Math.abs(avg[i] - base) > Math.abs(r)) r = avg[i] - base;
        if (!(Math.abs(r) > 1e-9) || Double.isNaN(r)) return null;
        float[] v = new float[avg.length]; for (int i = 0; i < v.length; i++) v[i] = (float) ((avg[i] - base) / r);
        return v;
    }

    /** The trace round the ring: (x, y) pairs and a colour per point (GOLD / GREY / WHITE), radius R x (1 - amp x v). Each beat: every sample of its window of the shape (pre samples before the
     *  R wave, so the R apex itself is a point), cut at half the gap to each neighbour; between windows the baseline every FILL_MS. Returns {xy (float[]), colour (int[])}. */
    static Object[] traceXY(Layout L, float[] v, int pre, float cx, float cy, float R, float amp) {
        List<double[]> pts = new ArrayList<>();      // {time ms on the turn, value, colour}
        double T = L.totalMs, preMs = pre * 1000.0 / FS, postMs = (v.length - 1 - pre) * 1000.0 / FS, step = 1000.0 / FS;
        for (int k = 0; k < L.n; k++) {
            double rk = L.t[k] * T, prevGap = k > 0 ? L.gap[k - 1] : L.gap[L.n - 1];
            boolean greyBefore = k > 0 ? L.grey[k - 1] : L.grey[L.n - 1];
            int j0 = (int) Math.ceil(pre - Math.min(preMs, prevGap / 2) / step - 1e-9), j1 = (int) Math.floor(pre + Math.min(postMs, L.gap[k] / 2) / step + 1e-9);
            for (int j = Math.max(0, j0); j <= Math.min(v.length - 1, j1); j++) {
                double off = (j - pre) * step;
                int c = L.early[k] && Math.abs(off) <= EARLY_MS ? WHITE : (off < 0 ? greyBefore : L.grey[k]) ? GREY : GOLD;
                pts.add(new double[] { rk + off, v[j], c });
            }
            double endK = rk + (Math.min(v.length - 1, j1) - pre) * step, nextStart = (k + 1 < L.n ? L.t[k + 1] * T : T) - Math.min(preMs, L.gap[k] / 2);
            for (double tm = endK + FILL_MS; tm < nextStart; tm += FILL_MS) pts.add(new double[] { tm, 0.0, L.grey[k] ? GREY : GOLD });
        }
        if (!pts.isEmpty()) pts.add(pts.get(0).clone());      // the turn closes
        float[] xy = new float[2 * pts.size()]; int[] cc = new int[pts.size()];
        for (int i = 0; i < pts.size(); i++) {
            // was: double[] q = pts.get(i); double u = ((q[0] % T) + T) % T / T, rr = R * (1.0 - amp * q[1]);      // 0.147.0 R1 (was)
            double[] q = pts.get(i); double u = ((q[0] % T) + T) % T / T, rr = R * (1.0 + amp * Math.max(-1.0, Math.min(1.0, q[1])));      // 0.147.0 R1: radius R x (1 + amp x v), v clamped to [-1, 1] (C1: a tall T stays inside the ring): the R spike points outward
            xy[2 * i] = cx + (float) (rr * Math.sin(2 * Math.PI * u)); xy[2 * i + 1] = cy - (float) (rr * Math.cos(2 * Math.PI * u)); cc[i] = (int) q[2];
        }
        return new Object[] { xy, cc };
    }

    /** The card caption for the ring (plain words). */
    static String caption(Layout L, boolean anyEarly) {
        // was: return "Your average beat from this reading, drawn round the ring at each beat's own time, clockwise from the top. Wider spacing is a longer gap. Grey was not measured."      // 0.144.0 REVIEWFIX: the shape is the average beat, the timing each beat's own      // 0.147.0 R1 (was)
                // was: + (anyEarly ? " A white spike is an early beat." : "") + (L != null && L.truncated ? " The ring shows the first " + L.n + " of " + L.beatsInReading + " beats." : "");      // 0.147.0 R1 (was)
        return "Your average beat from this reading, drawn round the ring at " + (L != null && L.n < MAX_PER_TURN ? "each of its " + L.n + " beats' own times" : "each of the first " + MAX_PER_TURN + " beats' own times") + ", clockwise from the top, the R spike pointing outward. Wider spacing is a longer gap. Grey was not measured."      // 0.147.0 R1: the 'average beat' words kept (F8), 'the first 10 beats'
                + (anyEarly && shownEarly(L) ? " A white spike is an early beat." : "") + (L != null && L.truncated ? " The reading had " + L.beatsInReading + " beats." : "");      // 0.147.0 R1: the early words only when an early beat is among the beats shown
    }

    // 0.147.0 R1 begin
    /** The ring's radius for the room R (px): R / (1 + AMP_OUT), so a spike of v = 1 reaches R and stays in view. */
    static int ringRadius(float R) { return Math.round(R / (1f + AMP_OUT)); }
    /** The ring view's content description (plain words). */
    static String contentDescription(Layout L) {
        return "This reading's average beat drawn round a ring at " + (L.n < MAX_PER_TURN ? "each of its " + L.n + " beats' own times" : "each of the first " + MAX_PER_TURN + " beats' own times") + ", clockwise from the top, the R spike pointing outward; wider spacing is a longer gap"
                + (L.truncated ? "; " + L.beatsInReading + " beats in the reading" : "") + ".";
    }
    /** True when an early beat is among the beats shown (or no layout to tell). */
    static boolean shownEarly(Layout L) { if (L == null || L.early == null) return true; for (boolean e : L.early) if (e) return true; return false; }
    // 0.147.0 R1 end
    /** The ring view for a reading, or null (fewer than MIN_BEATS beats, no measured gap or no usable averaged beat): the caller keeps the beat disc and its caption. */
    static View view(Context c, double[] seqMs, boolean[] early, float[] avg) {
        Layout L = layout(seqMs, early, MAX_PER_TURN); float[] v = shape(avg, EcgBoard.AVG_PRE);
        return L == null || v == null ? null : new RingView(c, L, v, EcgBoard.AVG_PRE);
    }

    /** The sphere and the reading's trace. Everything is built in onSizeChanged; onDraw only draws. */
    static final class RingView extends View {
        private final Layout L; private final float[] v; private final int pre;
        private Bitmap base, lit; private float left, top;
        private final ArrayList<Path> paths = new ArrayList<>(); private final ArrayList<Paint> glows = new ArrayList<>(), cores = new ArrayList<>();
        RingView(Context c, Layout L, float[] v, int pre) {
            super(c); this.L = L; this.v = v; this.pre = pre;
            // was: setContentDescription("This reading's average beat drawn round a ring at each beat's own time, " + L.n + " beats clockwise from the top; wider spacing is a longer gap" + (L.truncated ? "; the first " + L.n + " of " + L.beatsInReading + " beats" : "") + ".");      // 0.147.0 R1 (was)
            setContentDescription(contentDescription(L));      // 0.147.0 R1: 'the first 10 beats'
        }
        @Override protected void onMeasure(int w, int h) { int s = MeasureSpec.getSize(w); setMeasuredDimension(s, s); }
        @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
            super.onSizeChanged(w, h, ow, oh);
            paths.clear(); glows.clear(); cores.clear(); base = null; lit = null;
            int size = Math.min(w, h); if (size < 16) return;
            float density = getResources().getDisplayMetrics().density, R = size / 2f * 0.82f;
            // was: int Ri = Math.round(R), side = SphereRing.side(Ri), color = HealthViews.GOLD;      // 0.147.0 R1 (was)
            int Ri = ringRadius(R), side = SphereRing.side(Ri), color = HealthViews.GOLD;      // 0.147.0 R1: R / (1 + AMP_OUT), so the outward spikes stay in view
            left = Math.round(w / 2f - side / 2f); top = Math.round(h / 2f - side / 2f);
            float cx = left + side / 2f, cy = top + side / 2f;
            try { Bitmap[] l = SphereRing.layers(Ri, color, 0x45C6L, true); base = l[0]; lit = l[1]; } catch (Throwable e) { base = null; lit = null; }
            // was: Object[] tr = traceXY(L, v, pre, cx, cy, Ri, SphereRing.AMP_TODAY); float[] xy = (float[]) tr[0]; int[] cc = (int[]) tr[1];      // 0.147.0 R1 (was)
            Object[] tr = traceXY(L, v, pre, cx, cy, Ri, AMP_OUT); float[] xy = (float[]) tr[0]; int[] cc = (int[]) tr[1];      // 0.147.0 R1: outward, amp 0.28
            int i = 0, n = cc.length;
            while (i < n - 1) {
                int j = i + 1; while (j < n - 1 && cc[j] == cc[i]) j++;
                Path p = new Path(); p.moveTo(xy[2 * i], xy[2 * i + 1]); for (int q = i + 1; q <= j; q++) p.lineTo(xy[2 * q], xy[2 * q + 1]);
                Paint core = stroke(), glow = null; int k = cc[i];
                if (k == GREY) { core.setStrokeWidth(Math.max(1f, SphereRing.LINE_FAINT_DP * density)); core.setColor(SphereRing.withA(0xFFFFFFFF, 0.30f)); }
                else {
                    int cl = k == WHITE ? 0xFFFFFFFF : color;
                    core.setStrokeWidth(Math.max(1f, SphereRing.LINE_CORE_DP * density)); core.setColor(SphereRing.mix(cl, 0xFFFFFFFF, 0.35f));
                    glow = stroke(); glow.setStrokeWidth(SphereRing.LINE_GLOW_DP * density); glow.setColor(SphereRing.withA(cl, 0.25f));
                }
                paths.add(p); glows.add(glow); cores.add(core);
                i = j;
            }
        }
        private static Paint stroke() { Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); p.setStyle(Paint.Style.STROKE); p.setStrokeJoin(Paint.Join.ROUND); p.setStrokeCap(Paint.Cap.BUTT); return p; }
        @Override protected void onDraw(Canvas cv) {
            try {
                if (base != null) cv.drawBitmap(base, left, top, null);
                if (lit != null) cv.drawBitmap(lit, left, top, null);      // the whole reading: fully lit
                for (int i = 0; i < paths.size(); i++) { Paint g = glows.get(i); if (g != null) cv.drawPath(paths.get(i), g); cv.drawPath(paths.get(i), cores.get(i)); }
            } catch (Throwable ignored) { }
        }
        // ---- end of drawing
    }
}
