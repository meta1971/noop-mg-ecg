package com.noop.mgecg;

// FILE VERSION 0.155.0 (25 Dec 2026): (BELTLIVE) NEW. The page 'Belt live' as plain geometry on a small Pen: where everything stands for a given width, height and text size, and how it is drawn (BeltLiveActivity
//   draws it on a Canvas, the build's pictures were drawn with the same code). Few, very large numbers: an earlier live page was dropped because its values could not be read. Sizes in dp. Pure Java.
//   Play is the page's clock: the frames come in lumps every 0.56 s, the trace must run evenly, so it runs about 2 seconds behind the belt and never jumps back.

import java.util.List;
import java.util.Locale;

final class BeltLiveArt {
    private BeltLiveArt() {}

    /** weight: 300, 400 or 600; align: -1 left, 0 middle, 1 right. */
    interface Pen {
        void path(float[] xy, int n, float width, int color);
        void circle(float x, float y, float r, int color);
        void rect(float l, float t, float r, float b, float radius, int color);
        void text(String s, float x, float y, float size, int weight, int color, int align);
        float width(String s, float size, int weight);
    }

    static final int BG = 0xFF07090C, INK = 0xFFF2F6FA, MUT = 0xFFB4BECC, LINE = 0xFF4EE3CB, GOLD = 0xFFF2B35B, ROSE = 0xFFFF8CA2, BLUE = 0xFF2FA8F0, GREEN = 0xFF5CE5A0, GLASS = 0x14FFFFFF;
    static final double SHOW = 6;                       // seconds on the screen
    static final float HEAD = 0.94f;                    // where 'now' stands across the trace
    static final double BACK_MAX = 594;                 // 10 minutes, less the 6 s shown
    static final String TITLE = "Belt live", LIVE = "Live", MARK = "Mark this moment", MOMENTS = "Marked moments", BUZZ = "Buzz when a fast run starts";
    static final String[] TABS = {"Trace", "Numbers", "Moments"};

    /** left, top, right, bottom. */
    static final class Box { final float l, t, r, b; Box(float l, float t, float r, float b) { this.l = l; this.t = t; this.r = r; this.b = b; } boolean in(float x, float y) { return x >= l && x < r && y >= t && y < b; } float w() { return r - l; } float h() { return b - t; } }

    /** What the page shows. A number that is not known is 0 or NaN. */
    static final class Data {
        int hr, state = BeltLive.WAIT; String why = "";                       // why: said instead of the state (belt off, preview, ...)
        int early60, early, marked60, marked; String since = "";              // counts of the last hour and since the start
        boolean fast; int fastRate;                                           // a fast run goes on now
        double hrv = Double.NaN; int hrvAge; boolean blind; double breath = Double.NaN; String lie = ""; double[] beat; int beatN;
        boolean buzz; String note = "";
    }

    // ------------------------------------------------------------------ the layout
    static final class Page {
        final float w, h, f; final Box back, trace, live, mark, body; final Box[] tab = new Box[3]; final float hrY, hrS, cntT, warnT; final List<String> warn;
        Page(Pen p, float w, float h, float f) {
            this.w = w; this.h = h; this.f = Math.min(1.6f, Math.max(1, f)); float s = this.f, m = 16;
            back = new Box(8, 6, 56, 54); float tt = 58, th = Math.max(44, 30 * s);
            for (int i = 0; i < 3; i++) tab[i] = new Box(m + (w - 2 * m) * i / 3, tt, m + (w - 2 * m) * (i + 1) / 3, tt + th);
            float y = tt + th; body = new Box(0, y + 8, w, h);
            hrS = Math.min(h * 0.15f, 112); hrY = y + 14 + hrS * 0.74f;
            warn = wrap(p, BeltMoment.ALARM, w - 2 * m, 12.5f * s); warnT = h - 8 - warn.size() * 15.5f * s;
            float mh = Math.max(48, 32 * s); mark = new Box(m, warnT - 10 - mh, w - m, warnT - 10);
            cntT = mark.t - 12 - countH(p, w, s); trace = new Box(0, hrY + 14, w, cntT - 10);
            float lw = Math.max(84, p.width(LIVE, 17 * s, 600) + 36); live = new Box(w - m - lw, trace.b - 54, w - m, trace.b - 6);
        }
    }
    private static final float NUM = 38, CAP = 13;
    private static float countH(Pen p, float w, float s) { return NUM * Math.min(s, 1.25f) * 0.8f + 4 + 16 * s; }

    static List<String> wrap(Pen p, String t, float w, float size) {
        List<String> o = new java.util.ArrayList<String>(); String l = ""; for (String q : t.split(" ")) { String n = l.isEmpty() ? q : l + " " + q; if (!l.isEmpty() && p.width(n, size, 400) > w) { o.add(l); l = q; } else l = n; } if (!l.isEmpty()) o.add(l); return o;
    }
    private static float fit(Pen p, String t, float size, int weight, float w) { float q = p.width(t, size, weight); return q > w ? size * w / q : size; }

    // ------------------------------------------------------------------ words
    static String state(Data d) { if (!d.why.isEmpty()) return d.why; switch (d.state) { case BeltLive.GOOD: return "Signal good"; case BeltLive.SLIP: return "Belt slipping"; case BeltLive.DRY: return "Pads dry or loose"; case BeltLive.NONE: return "No data"; default: return "Listening"; } }
    static int stateCol(Data d) { return !d.why.isEmpty() || d.state == BeltLive.SLIP || d.state == BeltLive.DRY ? GOLD : d.state == BeltLive.GOOD ? GREEN : d.state == BeltLive.NONE ? ROSE : MUT; }
    static String ago(double s) { int q = (int) Math.round(s); return q < 60 ? q + " s ago" : q / 60 + " min " + (q % 60 < 10 ? "0" : "") + q % 60 + " s ago"; }

    // ------------------------------------------------------------------ the page without its trace
    static void top(Pen p, Page g, int on, String title) {
        p.path(new float[] {36, 20, 26, 30, 36, 40}, 3, 2.4f, INK); p.text(title, 62, 37, fit(p, title, 19 * Math.min(g.f, 1.35f), 600, g.w - 78), 600, INK, -1);
        for (int i = 0; i < 3; i++) { Box b = g.tab[i]; if (i == on) p.rect(b.l + 2, b.t, b.r - 2, b.b, 14, 0x2A4EE3CB); p.text(TABS[i], (b.l + b.r) / 2, (b.t + b.b) / 2 + 5.4f * g.f, fit(p, TABS[i], 15.5f * g.f, 600, b.w() - 12), 600, i == on ? LINE : MUT, 0); }
    }

    /** The first panel: heart rate, state, counts, the mark button, the sentence. */
    static void trace(Pen p, Page g, Data d) {
        float s = g.f, m = 16; String hr = d.hr > 0 ? String.valueOf(d.hr) : "\u2013"; int c = d.fast ? ROSE : INK; p.text(hr, m - 4, g.hrY, g.hrS, 300, c, -1);
        float x = Math.min(m + p.width(hr, g.hrS, 300) + 10, g.w * 0.56f), r = g.w - m - x; float y = g.hrY - g.hrS * 0.42f;
        p.text(d.fast ? "a minute, fast run" : "beats a minute", x, y, fit(p, d.fast ? "a minute, fast run" : "beats a minute", 15 * s, 400, r), 400, d.fast ? ROSE : MUT, -1);
        String st = state(d); float z = 18 * s; List<String> l = wrap(p, st, r - 16, z); if (l.size() > 2 || l.size() > 1 && s > 1.2f) { z = 15 * s; l = wrap(p, st, r - 16, z); }
        for (int i = 0; i < l.size() && i < 3; i++) { float yy = y + (i + 1) * z * 1.22f + 2; if (i == 0) p.circle(x + 5, yy - z * 0.33f, 5, stateCol(d)); p.text(l.get(i), x + 16, yy, fit(p, l.get(i), z, 600, r - 16), 600, INK, -1); }
        count(p, g, m, d.early60, d.early, "early beats", d.since, GOLD); count(p, g, g.w / 2 + 4, d.marked60, d.marked, "moments", d.since, BLUE);
        Box b = g.mark; p.rect(b.l, b.t, b.r, b.b, 18, 0x332FA8F0); p.text(MARK, (b.l + b.r) / 2, (b.t + b.b) / 2 + 6 * s, fit(p, MARK, 18 * s, 600, b.w() - 24), 600, INK, 0);
        for (int i = 0; i < g.warn.size(); i++) p.text(g.warn.get(i), m, g.warnT + (i + 0.8f) * 15.5f * s, 12.5f * s, 400, MUT, -1);
    }
    private static void count(Pen p, Page g, float x, int hour, int all, String what, String since, int col) {
        float s = g.f, z = NUM * Math.min(s, 1.25f), y = g.cntT + z * 0.76f, w = g.w / 2 - 22; String a = String.valueOf(hour); p.text(a, x, y, z, 300, col, -1);
        float x1 = x + p.width(a, z, 300) + 8, r = x + w - x1; p.text("last hour", x1, y - 15 * Math.min(s, 1.2f), fit(p, "last hour", CAP * s, 400, r), 400, MUT, -1); String q = all + (since.isEmpty() ? " in all" : " since " + since); p.text(q, x1, y, fit(p, q, CAP * s, 400, r), 400, MUT, -1);
        p.text(what, x, y + 4 + 14 * s, fit(p, what, 14.5f * s, 600, w), 600, INK, -1);
    }

    // ------------------------------------------------------------------ the running trace (drawn alone, up to 30 times a second)
    /** The trace's scale, moved gently so that nothing jumps. */
    static final class Scale { double mid = Double.NaN, up = 900; }
    /** Room for one picture of the trace; kept by its view, so nothing is made anew per picture. */
    static final class Buf { final float[] v = new float[1000], t = new float[1000], xy = new float[2000], q = new float[1000]; int n; }

    /** b = the samples in the window that begins at time from (window()'s form); beats: {seconds after from, 0 usual / 1 early / 2 fast}; back = seconds behind live (0 = live, -1 = a kept moment). w x h dp from (0, 0). */
    static void run(Pen p, float w, float h, float f, Buf b, List<float[]> beats, double from, Scale z, double back, String wait) {
        float px = w * HEAD / (float) SHOW, base = h * 0.68f;
        for (long i = (long) Math.floor(from * 5) + 1; i / 5.0 < from + SHOW / HEAD; i++) { float x = (float) (i / 5.0 - from) * px; p.rect(x, 0, x + 1, h, 0, i % 5 == 0 ? 0x26FFFFFF : 0x0DFFFFFF); }
        if (b.n < 20) { p.text(wait, w / 2, h / 2, fit(p, wait, 17 * f, 400, w - 32), 400, MUT, 0); return; }
        int k = 0; for (int i = 0; i < b.n; i++) if (!Float.isNaN(b.v[i])) b.q[k++] = b.v[i]; java.util.Arrays.sort(b.q, 0, k); double mid = b.q[k / 2], up = Math.max(500, Math.max(b.q[(int) (k * 0.996)] - mid, 0.8 * (mid - b.q[(int) (k * 0.004)])));
        if (Double.isNaN(z.mid)) { z.mid = mid; z.up = up; } else { z.mid += 0.06 * (mid - z.mid); z.up += (up > z.up ? 0.12 : 0.02) * (up - z.up); }
        double sc = (h * 0.68 - 26 - 16 * Math.min(f, 1.3f)) / z.up;
        for (int i = 0; i < b.n; ) {
            if (Float.isNaN(b.v[i])) { i++; continue; }
            int c = 0; while (i < b.n && !Float.isNaN(b.v[i])) { b.xy[2 * c] = b.t[i] * px; b.xy[2 * c + 1] = (float) Math.max(2, Math.min(h - 14, base - (b.v[i] - z.mid) * sc)); c++; i++; }
            if (c < 2) continue; p.path(b.xy, c, 11, 0x124EE3CB); p.path(b.xy, c, 5.5f, 0x2E4EE3CB); p.path(b.xy, c, 2f, LINE);
            if (i >= b.n && back == 0) { p.circle(b.xy[2 * c - 2], b.xy[2 * c - 1], 9, 0x334EE3CB); p.circle(b.xy[2 * c - 2], b.xy[2 * c - 1], 3.6f, INK); }
        }
        float s = Math.min(f, 1.3f), lastE = -99, r0 = -1, r1 = -1;
        for (float[] q : beats) {
            float x = q[0] * px; if (x < 0 || x > w) continue; int c = q[1] == 2 ? ROSE : q[1] == 1 ? GOLD : 0x8098A3B3; p.rect(x - 1.5f, h - 10, x + 1.5f, h - 2, 1, c);
            if (q[1] == 1) { p.path(new float[] {x - 7, 8, x + 7, 8, x, 18, x - 7, 8}, 4, 2, GOLD); if (x - lastE > 60 * s) { p.text("early", x, 20 + 15 * s, 15 * s, 600, GOLD, x < 30 ? -1 : x > w - 30 ? 1 : 0); lastE = x; } }
            if (q[1] == 2) { if (r0 < 0) r0 = x; r1 = x; }
        }
        if (r0 >= 0) { p.rect(r0 - 6, 4, r1 + 6, 8, 2, ROSE); float c = Math.max(40, Math.min(w - 40, (r0 + r1) / 2)); p.text("fast run", c, 12 + 16 * s, 16 * s, 600, ROSE, 0); }
        for (int i = 0; i < 6; i++) p.rect(i * 3, 0, i * 3 + 3, h, 0, (0xE0 - i * 0x25) << 24 | BG & 0xFFFFFF);
    }
    static void liveButton(Pen p, Page g, double back) {
        Box b = g.live; p.rect(b.l, b.t, b.r, b.b, 18, 0xFF17424A); p.text(LIVE, (b.l + b.r) / 2, (b.t + b.b) / 2 + 6 * g.f, 17 * g.f, 600, LINE, 0); String t = ago(back); float z = 17 * g.f, x = p.width(t, z, 600); z = fit(p, t, z, 600, b.l - 40);
        p.rect(16, b.t + 4, 16 + Math.min(x, b.l - 40) + 20, b.b - 4, 14, 0xE011161C); p.text(t, 26, (b.t + b.b) / 2 + 6 * g.f, z, 600, INK, -1);
    }

    // ------------------------------------------------------------------ the second panel
    static void numbers(Pen p, Page g, Data d) {
        float s = g.f, m = 16, t = g.body.t, bh = Math.min(g.h * 0.34f, 250), rh = (g.h - t - bh - 14) / 2, cw = (g.w - 2 * m - 10) / 2;
        cell(p, m, t, cw, rh, s, d.hr > 0 ? String.valueOf(d.hr) : "\u2013", "Heart rate", "beats a minute", INK);
        cell(p, m + cw + 10, t, cw, rh, s, Double.isNaN(d.hrv) ? "\u2013" : String.valueOf(Math.round(d.hrv)), "HRV, ms", Double.isNaN(d.hrv) ? "needs 3 still minutes" : (d.blind ? "last 5 clear minutes" : "last 5 still minutes") + (d.hrvAge > 1 ? ", " + d.hrvAge + " min ago" : ""), LINE);
        cell(p, m, t + rh + 8, cw, rh - 4, s, Double.isNaN(d.breath) ? "\u2013" : String.valueOf(Math.round(d.breath)), "Breaths a minute", Double.isNaN(d.breath) ? "not clear now" : "from your chest moving", BLUE);
        cell(p, m + cw + 10, t + rh + 8, cw, rh - 4, s, d.lie.isEmpty() ? "\u2013" : d.lie, "You are", d.lie.isEmpty() ? "walk a minute, it learns" : "from the belt", GOLD);
        beat(p, m, g.h - bh - 2, g.w - 2 * m, bh - 8, s, d.beat, d.beatN);
    }
    private static void cell(Pen p, float x, float y, float w, float h, float s, String num, String name, String sub, int col) {
        p.rect(x, y, x + w, y + h, 18, GLASS); float in = w - 24, a = 15 * s, b = 12.5f * s, foot = a + b * 1.35f + 14; boolean word = num.length() > 4; String[] l = {num};
        float z = Math.min(96, (h - foot - 8) * 1.05f); if (word) { if (num.indexOf(',') > 0) l = num.split(", ", 2); z = Math.min(32 * Math.min(s, 1.2f), (h - foot - 8) / l.length); }
        float yy = y + h - foot - (word ? 6 : 4) - (l.length - 1) * z * 1.05f; for (int i = 0; i < l.length; i++) p.text(l[i], x + 12, yy + i * z * 1.05f, fit(p, l[i], z, word ? 600 : 300, in), word ? 600 : 300, col, -1);
        p.text(name, x + 12, y + h - 10 - b * 1.35f, fit(p, name, a, 600, in), 600, INK, -1); p.text(sub, x + 12, y + h - 10, fit(p, sub, b, 400, in), 400, MUT, -1);
    }
    /** The average beat (BeltLive.average) with P, the spike and T named. */
    static void beat(Pen p, float x, float y, float w, float h, float s, double[] a, int n) {
        p.rect(x, y, x + w, y + h, 18, GLASS); String c = a == null ? "Your average beat: needs 10 good beats" : "The average of your last " + n + " good beats"; p.text(c, x + 12, y + h - 10, fit(p, c, 13.5f * s, 400, w - 24), 400, MUT, -1);
        if (a == null) return; float t = y + 24 * s, b = y + h - 20 * s - 8, x0 = x + 14, dx = (w - 28) / (a.length - 1); double lo = 0, hi = 0; for (double q : a) { lo = Math.min(lo, q); hi = Math.max(hi, q); } if (hi - lo < 1) return;
        float sc = (float) ((b - t) / (hi - lo)); float[] xy = new float[2 * a.length]; for (int i = 0; i < a.length; i++) { xy[2 * i] = x0 + i * dx; xy[2 * i + 1] = (float) (b - (a[i] - lo) * sc); }
        p.path(xy, a.length, 9, 0x164EE3CB); p.path(xy, a.length, 2.4f, LINE); int[] q = BeltLive.parts(a); String[] nm = {"P", "spike", "T"}; int[] col = {BLUE, INK, GOLD};
        for (int i = 0; i < 3; i++) if (q[i] >= 0) { float px = xy[2 * q[i]], py = xy[2 * q[i] + 1]; boolean up = a[q[i]] >= 0; p.circle(px, py, 4, col[i]); if (i == 1) p.text(nm[i], px + 10, up ? py + 12 : py, 15 * s, 600, col[i], -1); else p.text(nm[i], px, up ? py - 10 : py + 8 + 13 * s, 17 * s, 600, col[i], 0); }
    }

    // ------------------------------------------------------------------ the third panel: one row a moment (its own small drawing, w x rowH)
    static float rowH(float f) { return 92 + 46 * Math.min(1.6f, f); }
    static Box share(Pen p, float w, float f) { float s = Math.min(1.6f, f), q = Math.max(80, p.width("Share", 15 * s, 600) + 30); return new Box(w - 12 - q, 8, w - 12, 8 + Math.max(44, 28 * s)); }
    static void row(Pen p, float w, float f, BeltMoment m, String when) {
        float s = Math.min(1.6f, f), h = rowH(f) - 8; p.rect(0, 0, w, h, 18, GLASS); Box b = share(p, w, f); p.rect(b.l, b.t + 4, b.r, b.b - 4, 14, 0x332FA8F0); p.text("Share", (b.l + b.r) / 2, (b.t + b.b) / 2 + 5 * s, 15 * s, 600, INK, 0);
        p.text(when, 12, 12 + 15 * s, fit(p, when, 16 * s, 600, b.l - 20), 600, m.kind == BeltLive.RUN ? ROSE : m.kind == BeltLive.MARK ? BLUE : GOLD, -1);
        List<String> l = wrap(p, m.line(), w - 24, 13.5f * s); float y0 = Math.max(b.b, 12 + 20 * s); if (l.size() == 1) y0 -= 0; else if (p.width(l.get(0), 13.5f * s, 400) < b.l - 20) y0 = 14 + 17 * s;
        for (int i = 0; i < l.size() && i < 2; i++) p.text(l.get(i), 12, y0 + (i + 1) * 15.5f * s - 2, 13.5f * s, 400, INK, -1);
        float t = y0 + Math.min(2, l.size()) * 15.5f * s + 6; mini(p, 12, t, w - 24, h - t - 8, m, Math.max(0, m.from - 2), Math.min(m.t.length == 0 ? 0 : m.t[m.t.length - 1], Math.max(m.from + 8, Math.min(m.to + 2, m.from + 18))));
    }
    /** A still piece of a moment's ECG, fast beats and early beats marked under it. */
    static void mini(Pen p, float x, float y, float w, float h, BeltMoment m, double from, double to) {
        if (to - from < 1 || h < 10) return; int c = 0, a = 0; while (a < m.t.length && m.t[a] < from) a++; int z = a; while (z < m.t.length && m.t[z] < to) z++; if (z - a < 10) return;
        float[] q = new float[z - a]; for (int i = a; i < z; i++) if (!Float.isNaN(m.v[i])) q[c++] = m.v[i]; java.util.Arrays.sort(q, 0, c); if (c < 10) return; float mid = q[c / 2], up = Math.max(300, q[(int) (c * 0.997)] - mid), dn = Math.max(up * 0.25f, mid - q[(int) (c * 0.003)]), sc = h / (up + dn), px = (float) (w / (to - from));
        float[] xy = new float[2 * (z - a)]; for (int i = a; i <= z; ) { int k = 0; while (i < z && !Float.isNaN(m.v[i])) { xy[2 * k] = x + (float) (m.t[i] - from) * px; xy[2 * k + 1] = Math.max(y, Math.min(y + h, y + (up - (m.v[i] - mid)) * sc)); k++; i++; } if (k > 1) { p.path(xy, k, 4, 0x2A4EE3CB); p.path(xy, k, 1.4f, LINE); } i++; }
        for (int i = 0; i < m.bt.length; i++) if (m.bf[i] > 0 && m.bt[i] > from && m.bt[i] < to) { float q0 = x + (float) (m.bt[i] - from) * px; p.rect(q0 - 1.5f, y + h, q0 + 1.5f, y + h + 5, 1, m.bf[i] == 2 ? ROSE : GOLD); }
    }
    /** A kept moment opened: its words where the heart rate stood, the trace in the same place, Share where the mark button was. */
    static final String DRAG = "Drag the trace to look around.", SAVED = "Share also keeps a copy of the picture in Download/" + ProReportMaker.FOLDER + ".";
    static void kept(Pen p, Page g, BeltMoment m) {
        float s = g.f; List<String> l = wrap(p, m.line(), g.w - 32, 20 * Math.min(s, 1.3f)); float z = 20 * Math.min(s, 1.3f), y = g.tab[0].t + 8 + z; for (int i = 0; i < l.size() && i < 3; i++) p.text(l.get(i), 16, y + i * z * 1.25f, fit(p, l.get(i), z, 600, g.w - 32), 600, INK, -1);
        String t = m.still < 0 ? "Movement was not recorded." : m.still == 1 ? "Your body was still." : "You were moving."; y += Math.min(3, l.size()) * z * 1.25f; p.text(t, 16, y, 13.5f * s, 400, MUT, -1); p.text(DRAG, 16, y + 17 * s, fit(p, DRAG, 13.5f * s, 400, g.w - 32), 400, MUT, -1);
        List<String> q = wrap(p, SAVED, g.w - 32, 13.5f * s); for (int i = 0; i < q.size(); i++) p.text(q.get(i), 16, g.cntT + (i + 0.9f) * 16 * s, 13.5f * s, 400, INK, -1);
        Box b = g.mark; p.rect(b.l, b.t, b.r, b.b, 18, 0x332FA8F0); p.text("Share", (b.l + b.r) / 2, (b.t + b.b) / 2 + 6 * s, 18 * s, 600, INK, 0);
        for (int i = 0; i < g.warn.size(); i++) p.text(g.warn.get(i), 16, g.warnT + (i + 0.8f) * 15.5f * s, 12.5f * s, 400, MUT, -1);
    }
    static final float SHEET_W = 540;
    static int sheetRows(BeltMoment m) { return (int) Math.max(3, Math.min(8, Math.ceil((m.to - m.from + 14) / 8))); }
    static float sheetH(BeltMoment m) { return 96 + sheetRows(m) * 92 + 40; }
    /** The picture 'Share' sends: 8 seconds a row, from 4 s before the moment. */
    static void sheet(Pen p, BeltMoment m, String when) {
        float w = SHEET_W; int n = sheetRows(m); p.rect(0, 0, w, sheetH(m), 0, BG); p.text(when, 20, 34, 20, 600, INK, -1); p.text(m.line(), 20, 58, fit(p, m.line(), 15, 400, w - 40), 400, INK, -1); p.text("Polar H10 chest belt, one lead. Each row is 8 seconds, a mark every second.", 20, 78, 12, 400, MUT, -1);
        for (int i = 0; i < n; i++) { float y = 92 + i * 92; double a = m.from - 4 + 8 * i; for (int k = 0; k <= 8; k++) p.rect(20 + k * (w - 40) / 8, y, 21 + k * (w - 40) / 8, y + 82, 0, 0x26FFFFFF); mini(p, 20, y + 4, w - 40, 70, m, a, a + 8); }
        p.text("MG Heart. Research only, not a medical device.", 20, sheetH(m) - 16, 12, 400, MUT, -1);
    }
    static final String EMPTY = "Nothing marked yet. A fast run, a long gap or your own mark is kept here with a minute of ECG on each side. Not everything is found: an empty list does not mean that nothing happened.";

    // ------------------------------------------------------------------ the page's clock
    static final class Play {
        static final double LAG = 2.4;                  // seconds behind the belt's newest sample at the moment it comes in: the link sends late now and then, and the marks are settled by then
        double head = Double.NaN; int jumps; private double est = Double.NaN, last = Double.NaN, seen = Double.NaN;
        /** now = any even clock in seconds, newest = the belt's newest sample time; returns the time at the right end of the trace. */
        double at(double now, double newest) {
            if (Double.isNaN(newest)) return head;
            if (newest != seen) { double e = newest - now; if (Double.isNaN(est) || Math.abs(e - est) > 3) est = e; else est += (e > est ? 0.15 : 0.03) * (e - est); seen = newest; }
            double goal = Math.min(now + est - LAG, newest), dt = Double.isNaN(last) ? 0 : Math.max(0, now - last); last = now;
            double was = head; if (Double.isNaN(head) || Math.abs(goal - head) > 3) { if (!Double.isNaN(head)) jumps++; head = goal; }
            else head += dt * (1 + Math.max(-0.08, Math.min(0.08, 0.5 * (goal - head - dt))));
            if (head > newest) head = Double.isNaN(was) || was > newest ? newest : Math.max(was, newest); return head;
        }
    }
}
