package com.noop.mgecg;

// FILE VERSION 0.151.0 (23 Dec 2026): (LIGHT) the way in to the light pages: the slim card on Today, the small round button on the Rest, Recovery, ECG and Trends pages, the switch (prefs ux, light_views, on by
//   default) and the memory of a phone that could not draw them. That memory is a small file, not a preference: the light pages run in another process. One hard failure (no WebGL 2, the picture lost, the
//   renderer crashed) or two others (too slow, an error in one page) hide the ways in; a picture that was drawn clears it; switching Light views off and on in You > Settings > Display tries again.

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;

import static com.noop.mgecg.HealthViews.*;

final class LightGate {
    private LightGate() {}

    static final String KEY = "light_views", LABEL = "Light views", OPEN = "See it in light";
    static final int GIVE_UP = 2;

    // ------------------------------------------------------------------ remembered failures (main thread: one small file)
    private static File note(Context c) { return new File(c.getApplicationContext().getFilesDir(), "light_failed"); }
    static int count(Context c) { try { return (int) Math.min(9, note(c).length()); } catch (Throwable t) { return 0; } }      // one byte a point: the length is the count
    static void failed(Context c, boolean hard, String why) { try { java.io.FileOutputStream o = new java.io.FileOutputStream(note(c), true); try { o.write(new byte[after(0, hard)]); } finally { o.close(); } } catch (Throwable ignored) { } }
    static void drew(Context c) { try { File f = note(c); if (f.exists()) f.delete(); } catch (Throwable ignored) { } }
    /** Points after one more failure: a hard one is enough on its own, a slow one needs a second. */
    static int after(int points, boolean hard) { return points + (hard ? GIVE_UP : 1); }
    /** What a page tells when it can not draw: only these two are the phone's own answer; an error inside one page must not hide the other six at once. */
    static boolean hard(String why) { return why != null && (why.startsWith("no WebGL") || why.startsWith("context lost")); }
    static final long RETURN_MS = 5000L;
    /** The picture went while the screen was away and the page hears of it just after coming back: no failure of the phone. */
    static boolean lostOnReturn(String why, long sinceResumeMs) { return why != null && (why.startsWith("context lost") || why.equals("renderer")) && sinceResumeMs >= 0 && sinceResumeMs < RETURN_MS; }
    static boolean givenUp(int points) { return points >= GIVE_UP; }

    static boolean on(Context c) {
        boolean sw = UxKit.sp(c).getBoolean(KEY, true); if (!sw) return false;
        return !givenUp(count(c));
    }
    private static android.content.SharedPreferences.OnSharedPreferenceChangeListener ear;      // kept here: the preferences hold it weakly
    /** The switch's words in You > Settings > Display. From then on, moving the switch forgets the failures. */
    static String label(Context c) {
        final Context app = c.getApplicationContext();
        if (ear == null) { ear = new android.content.SharedPreferences.OnSharedPreferenceChangeListener() { @Override public void onSharedPreferenceChanged(android.content.SharedPreferences p, String k) { if (KEY.equals(k)) drew(app); } }; UxKit.sp(app).registerOnSharedPreferenceChangeListener(ear); }
        return givenUp(count(app)) ? LABEL + " (not drawn on this phone; off and on tries again)" : LABEL;
    }
    /** Copy H holds no strap data of its own: no way in unless something is there. */
    static boolean has(HealthModel.Data d) { return d != null && ((d.day != null && d.day.newestTs > 0) || !d.readings.isEmpty()); }

    // ------------------------------------------------------------------ the ways in
    /** Today: one slim card under the rings. Null = not shown. */
    static View card(final Activity a, final HealthModel.Data d) {
        if (!on(a) || !has(d)) return null;
        LinearLayout r = row(a); r.setBackground(glass(a, 18)); int p = Math.round(dp(a, 12)); r.setPadding(p, 0, p, 0);
        r.addView(new Orb(a), new LinearLayout.LayoutParams(Math.round(dp(a, 30)), Math.round(dp(a, 30))));
        // was: TextView t = HeartGraph.label(a, OPEN, 15, INK, 500); t.setPadding(p, 0, 0, 0); t.setSingleLine(true); r.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));      // 0.155.0 SCREENS (was)
        TextView t = HeartGraph.label(a, OPEN, 15, INK, 500); t.setPadding(p, 0, 0, 0); t.setSingleLine(true); r.addView(t);      // 0.155.0 SCREENS
        // was: TextView s = HeartGraph.label(a, "your day in one picture  \u203a", 12, MUT, 400); s.setSingleLine(true); r.addView(s);      // 0.155.0 SCREENS (was)
        TextView s = HeartGraph.label(a, "your day in one picture  \u203a", 12, MUT, 400); s.setSingleLine(true); s.setEllipsize(android.text.TextUtils.TruncateAt.END); s.setGravity(Gravity.END); s.setPadding(p, 0, 0, 0); r.addView(s, new LinearLayout.LayoutParams(0, -2, 1f));      // 0.155.0 SCREENS
        tap(a, r, d, "today"); return r;
    }
    /** A page's own small round button with its words beside it, at the right edge. Null = not shown. */
    static View button(final Activity a, final HealthModel.Data d, final String page) {
        if (!on(a) || !has(d)) return null;
        LinearLayout r = row(a); r.setGravity(Gravity.END | Gravity.CENTER_VERTICAL); r.setMinimumHeight(Math.round(dp(a, 48)));
        TextView t = HeartGraph.label(a, OPEN, 13, BLUE, 400); t.setPadding(0, 0, Math.round(dp(a, 10)), 0); r.addView(t);
        r.addView(new Orb(a), new LinearLayout.LayoutParams(Math.round(dp(a, 36)), Math.round(dp(a, 36))));
        tap(a, r, d, page); return r;
    }
    private static LinearLayout row(Activity a) { LinearLayout r = new LinearLayout(a); r.setOrientation(LinearLayout.HORIZONTAL); r.setGravity(Gravity.CENTER_VERTICAL); return r; }
    private static void tap(final Activity a, View v, final HealthModel.Data d, final String page) {
        v.setContentDescription(OPEN); HealthActivity.asButton(v);
        v.setOnClickListener(new View.OnClickListener() { private long last; @Override public void onClick(View x) { long n = android.os.SystemClock.uptimeMillis(); if (n - last < 1200L) return; last = n; try { LightBuild.open(a, d, page); } catch (Throwable ignored) { } } });
    }

    /** A small planet: dark ball, gold and violet edge light. */
    static final class Orb extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Orb(Context c) { super(c); }
        @Override protected void onDraw(Canvas cv) {
            float w = Math.min(getWidth(), getHeight()), x = getWidth() / 2f, y = getHeight() / 2f, r = w * 0.36f, d = w * 0.055f; if (w <= 0) return;
            p.setStyle(Paint.Style.FILL);
            p.setShader(new RadialGradient(x, y, w / 2f, new int[] { 0x558E93E8, 0x558E93E8, 0x008E93E8 }, new float[] { 0f, 0.68f, 1f }, Shader.TileMode.CLAMP)); cv.drawCircle(x, y, w / 2f, p);
            p.setShader(new RadialGradient(x - r * 0.35f, y - r * 0.4f, r * 1.5f, 0xFF2A3140, 0xFF07090C, Shader.TileMode.CLAMP)); cv.drawCircle(x, y, r, p); p.setShader(null);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(d); p.setStrokeCap(Paint.Cap.ROUND);
            p.setColor(0xFFA9ADF5); cv.drawArc(x - r, y - r, x + r, y + r, -84, 168, false, p); p.setColor(0xFFF2B35B); cv.drawArc(x - r, y - r, x + r, y + r, 96, 168, false, p);
        }
    }
}
