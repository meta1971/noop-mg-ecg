package com.noop.mgecg;

// FILE VERSION 0.151.0 (23 Dec 2026): (GUESS) NEW. The sealed guess on the screen: the small morning card on Today, the line in Trends, and the full page (a sphere of light specks that opens to the marks, a range bar per number,
//   the running score, the nights before, 'How the guess is made'). Draws from GuessStore.book (memory); reads no disk, no database. The sphere runs at 30 frames a second for 3 seconds, then stands still.

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.Random;
import java.util.TimeZone;

import static com.noop.mgecg.HealthViews.*;

final class GuessPage {
    private GuessPage() {}

    private static LinearLayout box(Context c) { LinearLayout l = new LinearLayout(c); l.setOrientation(LinearLayout.VERTICAL); l.setBackground(glass(c, 20)); int p = Math.round(dp(c, 16)); l.setPadding(p, p, p, p); return l; }
    private static TextView text(Context c, String s, float sp, int col) { TextView t = HeartGraph.label(c, s, sp, col, 400); t.setLineSpacing(0, 1.25f); return t; }
    private static TextView centred(Context c, String s, float sp, int col) { TextView t = text(c, s, sp, col); t.setGravity(Gravity.CENTER_HORIZONTAL); return t; }

    /** The Today card, or null: only between 04:00 and noon, for the night just gone, until its page has been opened. */
    static View card(final Activity a) {
        final GuessModel.Book b = GuessStore.book; if (b == null) return null;
        final String eve = GuessModel.cardFor(b, System.currentTimeMillis(), GuessStore.seen(a), TimeZone.getDefault()); if (eve == null) return null;
        final boolean open = b.valid(eve) != null; final LinearLayout l = box(a);
        l.addView(HeartGraph.label(a, "THE SEALED GUESS", 11, MUT, 400));
        l.addView(text(a, open ? "Last night's guess is ready to open." : GuessModel.head(b, eve)[0], 16, INK), HeartGraph.lp(a, -1, -2, 8));
        l.addView(text(a, open ? "Written down before you slept. Did I get it right?" : GuessModel.head(b, eve)[1], 12, MUT), HeartGraph.lp(a, -1, -2, 4));
        TextView go = HeartGraph.pill(a, open ? "Open the guess" : "See the score", 0x1AFFFFFF, INK); go.setMinHeight(Math.round(dp(a, 48))); l.addView(go, HeartGraph.lp(a, -1, -2, 12));
        View.OnClickListener k = new View.OnClickListener() { @Override public void onClick(View v) { l.setVisibility(View.GONE); show(a); } };
        go.setOnClickListener(k); l.setOnClickListener(k); return l;
    }

    /** The line in Trends (the way back to the page later in the day), or null before the first sealed guess. */
    static View link(final Activity a) {
        GuessModel.Book b = GuessStore.book; if (b == null || b.seals.isEmpty()) return null;
        LinearLayout l = box(a); String s = GuessModel.scoreLine(b);
        l.addView(HeartGraph.label(a, "THE SEALED GUESS  \u203a", 11, MUT, 400));
        l.addView(text(a, s.isEmpty() ? "The first guess opens in the morning." : s + ".", 15, INK), HeartGraph.lp(a, -1, -2, 6));
        l.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { show(a); } }); return l;
    }

    static void show(final Activity a) {
        GuessModel.Book b = GuessStore.book; if (b == null || a.isFinishing()) return;
        final Dialog dlg = new Dialog(a, android.R.style.Theme_Black_NoTitleBar_Fullscreen); dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);
        ScrollView sv = new ScrollView(a); sv.setBackgroundColor(BG); sv.setVerticalScrollBarEnabled(false);
        LinearLayout col = new LinearLayout(a); col.setOrientation(LinearLayout.VERTICAL); int pad = Math.round(dp(a, 16)); col.setPadding(pad, Math.round(dp(a, 30)), pad, Math.round(dp(a, 28))); sv.addView(col);
        LinearLayout top = new LinearLayout(a); top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(HeartGraph.label(a, "The sealed guess", 26, INK, 300), new LinearLayout.LayoutParams(0, -2, 1f));
        TextView close = HeartGraph.pill(a, "Close", 0x1AFFFFFF, INK); close.setMinHeight(Math.round(dp(a, 48))); top.addView(close); col.addView(top);
        close.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { dlg.dismiss(); } });
        TimeZone tz = TimeZone.getDefault(); String tonight = GuessModel.evening(System.currentTimeMillis(), tz), eve = b.opens.isEmpty() ? null : b.opens.lastKey();
        if (eve != null) GuessStore.markSeen(a, eve);
        GuessModel.Seal wait = b.opens.containsKey(tonight) ? null : b.seals.get(tonight), s = eve == null ? null : b.valid(eve); GuessModel.Open o = eve == null ? null : b.opens.get(eve);
        if (s != null) col.addView(text(a, "Sealed " + GuessModel.date(eve, "EEE d MMM") + " at " + GuessModel.clock(s.ms, tz) + ", before you slept", 13, MUT), HeartGraph.lp(a, -1, -2, 6));
        String[] h = eve == null ? new String[] { "Nothing to open yet.", "The first guess opens in the morning." } : GuessModel.head(b, eve);
        col.addView(new Sphere(a, s != null, s == null ? "" : GuessModel.count(b, eve)), HeartGraph.lp(a, -1, Math.round(dp(a, 230)), 4));
        col.addView(centred(a, h[0], 22, INK), HeartGraph.lp(a, -1, -2, 2)); col.addView(centred(a, h[1], 13, MUT), HeartGraph.lp(a, -1, -2, 6));
        for (int k = 0; s != null && k < GuessModel.N; k++) if (s.lo[k] >= 0) {
            LinearLayout c = box(a); c.addView(HeartGraph.label(a, GuessModel.NAME[k], 14, MUT, 400)); boolean hit = GuessModel.hit(s.lo[k], s.hi[k], o.v[k]);
            c.addView(text(a, GuessModel.said(k, s.lo[k], s.hi[k], o.v[k]), 16, INK), HeartGraph.lp(a, -1, -2, 6));
            c.addView(new Bar(a, s.lo[k], s.hi[k], o.v[k]), HeartGraph.lp(a, -1, Math.round(dp(a, 34)), 6));
            c.addView(text(a, GuessModel.mark(k, s.lo[k], s.hi[k], o.v[k]), 15, o.v[k] < 0 ? MUT : hit ? TEAL : GOLD), HeartGraph.lp(a, -1, -2, 4)); col.addView(c, HeartGraph.lp(a, -1, -2, 12));
        }
        String sc = GuessModel.scoreLine(b); if (!sc.isEmpty()) col.addView(centred(a, sc, 18, INK), HeartGraph.lp(a, -1, -2, 18));
        if (wait != null) col.addView(centred(a, "Tonight's guess was sealed at " + GuessModel.clock(wait.ms, tz) + ". It opens in the morning.", 13, MUT), HeartGraph.lp(a, -1, -2, 10));
        LinearLayout past = box(a); past.addView(HeartGraph.label(a, "THE NIGHTS BEFORE", 11, MUT, 400)); int n = 0;
        for (String e : b.opens.descendingKeySet()) {
            if (e.equals(eve) || n >= 14) continue; GuessModel.Seal p = b.valid(e); StringBuilder t = new StringBuilder(GuessModel.date(e, "EEE d MMM") + ":  ");
            if (p == null) t.append("partial".equals(b.opens.get(e).why) ? "not marked" : "no guess");
            else { String sep = ""; for (int k = 0; k < GuessModel.N; k++) if (p.lo[k] >= 0) { int v = b.opens.get(e).v[k]; t.append(sep).append(GuessModel.NAME[k]).append(v < 0 ? " not marked" : GuessModel.hit(p.lo[k], p.hi[k], v) ? " hit" : " miss"); sep = ", "; } }
            past.addView(text(a, t.toString(), 13, INK), HeartGraph.lp(a, -1, -2, 8)); n++;
        }
        if (n > 0) col.addView(past, HeartGraph.lp(a, -1, -2, 18));
        LinearLayout how = box(a); how.addView(HeartGraph.label(a, "HOW THE GUESS IS MADE", 11, MUT, 400)); for (String t : GuessModel.HOW) how.addView(text(a, t, 13, INK), HeartGraph.lp(a, -1, -2, 10));
        col.addView(how, HeartGraph.lp(a, -1, -2, 12));
        dlg.setContentView(sv); dlg.getWindow().setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT); dlg.show();
    }

    /** The guessed range as a band, the real value as a bright dot. */
    static final class Bar extends View {
        private final int lo, hi, v; private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Bar(Context c, int lo, int hi, int v) { super(c); this.lo = lo; this.hi = hi; this.v = v; setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO); }
        @Override protected void onDraw(Canvas cv) {
            float w = getWidth(), y = getHeight() / 2f, r = dp(getContext(), 7), m = dp(getContext(), 14), a0 = v < 0 ? lo : Math.min(lo, v), a1 = Math.max(hi, v), g = 0.4f * Math.max(1, hi - lo), k = (w - 2 * m) / (a1 - a0 + 2 * g);
            float x0 = m + (lo - a0 + g) * k, x1 = m + (hi - a0 + g) * k, x = m + (v - a0 + g) * k; int col = GuessModel.hit(lo, hi, v) ? TEAL : GOLD;
            p.setColor(0x22FFFFFF); cv.drawRoundRect(m, y - dp(getContext(), 1), w - m, y + dp(getContext(), 1), r, r, p);
            p.setColor(alpha(TEAL, 0.32f)); cv.drawRoundRect(x0 - r, y - r, x1 + r, y + r, r, r, p); if (v < 0) return;
            p.setColor(alpha(col, 0.30f)); cv.drawCircle(x, y, r * 1.8f, p); p.setColor(INK); cv.drawCircle(x, y, r * 0.85f, p);
        }
    }

    /** A sphere of light specks (fixed seed) that turns and opens to a ring in 3 seconds, then stands still; closed and still when there is nothing to open. */
    static final class Sphere extends View {
        static final int SPECKS = 900; static final long RUN_MS = 3000L, FRAME_MS = 33L;
        private final float[] y = new float[SPECKS], th = new float[SPECKS], u = new float[SPECKS]; private final float[][] pt = new float[3][2 * SPECKS]; private final int[] np = new int[3];
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); private final boolean opens; private final String mid; private long t0 = -1L;
        Sphere(Context c, boolean opens, String mid) {
            super(c); this.opens = opens; this.mid = mid; p.setTypeface(font(c, 300)); p.setTextAlign(Paint.Align.CENTER); Random r = new Random(151); p.setStrokeCap(Paint.Cap.ROUND); setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            for (int i = 0; i < SPECKS; i++) { y[i] = 2f * r.nextFloat() - 1f; th[i] = (float) (2 * Math.PI * r.nextFloat()); u[i] = r.nextFloat(); }
        }
        @Override protected void onDraw(Canvas cv) {
            if (t0 < 0) t0 = opens && android.animation.ValueAnimator.areAnimatorsEnabled() ? SystemClock.uptimeMillis() : opens ? SystemClock.uptimeMillis() - RUN_MS : 0L;
            float t = opens ? Math.min(1f, (SystemClock.uptimeMillis() - t0) / (float) RUN_MS) : 0f, s = Math.max(0f, Math.min(1f, (t - 0.25f) / 0.65f)), e = s * s * (3 - 2 * s);
            float cx = getWidth() / 2f, cy = getHeight() / 2f, R = Math.min(cx, cy) * 0.72f, turn = 1.4f * (1 - (1 - t) * (1 - t)); np[0] = np[1] = np[2] = 0;
            for (int i = 0; i < SPECKS; i++) {
                float q = (float) Math.sqrt(1 - y[i] * y[i]), x = q * (float) Math.cos(th[i] + turn), z = q * (float) Math.sin(th[i] + turn), d = Math.max(0.05f, (float) Math.hypot(x, y[i]));
                float to = Math.max(d, 0.86f + 0.42f * u[i] * u[i]), f = (d + e * (to - d)) / d; int b = z > 0.4f ? 2 : z > -0.3f ? 1 : 0;
                pt[b][np[b]++] = cx + R * f * x; pt[b][np[b]++] = cy + R * f * y[i];
            }
            for (int b = 0; b < 3; b++) { p.setStrokeWidth(dp(getContext(), 1f + 0.45f * b)); p.setColor(alpha(b == 2 ? INK : b == 1 ? TEAL : VIOLET, 0.35f + 0.25f * b)); cv.drawPoints(pt[b], 0, np[b], p); }
            p.setColor(alpha(INK, e)); p.setTextSize(dp(getContext(), 34)); cv.drawText(mid, cx, cy + dp(getContext(), 12), p);      // the marks, as the sphere opens
            if (opens && t < 1f) postInvalidateDelayed(FRAME_MS);
        }
    }
}
