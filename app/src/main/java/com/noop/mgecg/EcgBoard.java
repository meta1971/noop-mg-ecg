package com.noop.mgecg;

// FILE VERSION 0.151.0 (23 Dec 2026): (HRFIX) a reading HrGuards stopped gives no beat count, gaps, beat marks or average beat to the cards: they would show the hidden rate.
// FILE VERSION 0.148.0 (21 Dec 2026): (B) the strap's category from a history row is shown re-derived from code + byte 27 (MainActivity.historyCategory148).
// FILE VERSION 0.97.0 (28 Nov 2026): NEW. The ECG pieces of mockup boards 16 to 19, built on the data the app already keeps for a saved reading: a light copy of one reading (Lite: a 10 s stretch of the strip,
// the beat gaps, the average beat, the report's own words from its meta tags, the strap's own verdict from the ECG history), the strip view with R-R labels and the quality ribbon, the beat disc (one dot per beat),
// the average-beat view and the 24 hour heart-rate line with the ECG readings pinned on it. Display only: nothing here writes a report, a file or a setting, and nothing touches the live capture.
// The raw file is read with EcgR16Analyzer.stripQuiet, like the Strip and Rhythm screens. Pure helpers (pickWindow, seqGaps, avgBeat, discXY, discR) have no Android classes in them.

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.os.Handler;
import android.os.Looper;
import android.view.MotionEvent;
import android.view.View;

import java.io.File;
import java.io.FileInputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

final class EcgBoard {
    private EcgBoard() {}

    static final int FS = 500, WIN = 5000, AVG_PRE = 125, AVG_POST = 250;
    static final int BG = HealthViews.BG, INK = HealthViews.INK, MUT = HealthViews.MUT, GOLD = HealthViews.GOLD, TEAL = HealthViews.TEAL;
    static final int GREYTR = 0xFF7C8798, POOR = 0xFFFF5C8A, ROSE = 0xFFFF8CA2;

    // ------------------------------------------------------------------ one reading, light
    static final class Lite {
        String path; long unix; String err;
        double totalS, cleanS;
        RhythmLogic.Gaps g;
        double[] seqMs = new double[0];                  // every pair of neighbouring marked beats, in order; NaN = that gap was not measured (outside 300 to 2000 ms)
        boolean[] seqEarly = new boolean[0];
        float[] winMv = new float[0]; byte[] winQ = new byte[0]; int[] winBeats = new int[0]; int winStart;      // a 10 s stretch of the strip; beats relative to the stretch, winStart in samples
        float[] avg = new float[0]; int avgN;                                              // the average beat, mV, AVG_PRE samples before the R wave
        String hr = "-", hrv = "-", rhythm = "-", grade = "-", early = "-", noise = "-", rUv = "-";
        String strapCat, strapMask; int strapCode = -1; double qtMs = Double.NaN;
        EcgR16Analyzer.Strip s;                                                            // only when the whole strip was asked for (the wide view)
        boolean ok() { return err == null && winMv.length > 0; }
    }

    private static final LinkedHashMap<String, Lite> CACHE = new LinkedHashMap<String, Lite>(8, 0.75f, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<String, Lite> e) { return size() > 6; }
    };
    static String key(File f) { return f.getAbsolutePath() + "|" + f.length() + "|" + f.lastModified(); }
    static synchronized Lite cached(File f) { return CACHE.get(key(f)); }

    interface Done { void got(Lite l); }

    /** Reads the reading off the main thread and calls back on it. A finished light copy is kept for the next time (not the whole-strip copy, not a failure). */
    private static final Map<String, List<Done>> PENDING = new java.util.HashMap<String, List<Done>>();

    static void load(Context ctx, final File report, final boolean keepFull, final Done cb) {
        final Context app = ctx.getApplicationContext();
        final String k = key(report);
        if (!keepFull) {
            Lite c = cached(report);
            if (c != null) { cb.got(c); return; }
            synchronized (EcgBoard.class) {                                                  // the same reading already being read: wait for that one instead of starting another
                List<Done> w = PENDING.get(k);
                if (w != null) { w.add(cb); return; }
                w = new ArrayList<Done>(); w.add(cb); PENDING.put(k, w);
            }
        }
        new Thread(new Runnable() {
            @Override public void run() {
                final Lite l = build(app, report, keepFull);
                final List<Done> who = new ArrayList<Done>();
                if (keepFull) who.add(cb);
                else synchronized (EcgBoard.class) {
                    if (l.err == null) CACHE.put(k, l);
                    List<Done> w = PENDING.remove(k); if (w != null) who.addAll(w);
                }
                new Handler(Looper.getMainLooper()).post(new Runnable() { @Override public void run() { for (Done d : who) d.got(l); } });
            }
        }, "ecg-board").start();
    }

    static Lite build(Context c, File report, boolean keepFull) {
        Lite l = new Lite();
        l.path = report.getAbsolutePath(); l.unix = ProReportMaker.unixOf(report);
        String head = readHead(report, 16000);
        if (head != null) {
            l.hr = nz(OwnRange.meta(head, "ecg-hr")); l.hrv = nz(OwnRange.meta(head, "ecg-hrv")); l.rhythm = nz(OwnRange.meta(head, "ecg-rhythm"));
            l.grade = nz(OwnRange.meta(head, "ecg-grade")); l.early = nz(OwnRange.meta(head, "ecg-early")); l.noise = nz(OwnRange.meta(head, "ecg-noise")); l.rUv = nz(OwnRange.meta(head, "ecg-r"));
        }
        try {                                                                              // the strap's own verdict and the stored QT, from the ECG history entry that started within 20 s of this reading
            org.json.JSONArray arr = new org.json.JSONArray(c.getSharedPreferences("labrador_ecg_control", Context.MODE_PRIVATE).getString("ecg_history_json", "[]"));
            for (int i = arr.length() - 1; i >= 0; i--) {
                org.json.JSONObject o = arr.optJSONObject(i);
                if (o == null || l.unix <= 0 || Math.abs(o.optLong("start") - l.unix) > 20L) continue;
                // was: if (o.has("code")) { l.strapCode = o.optInt("code", -1); l.strapCat = o.optString("category", null); }      // 0.148.0 B (was)
                if (o.has("code")) { l.strapCode = o.optInt("code", -1); l.strapCat = MainActivity.historyCategory148(o.optString("category", null), o.has("avgHr") && o.has("liveHr"), l.strapCode, o.optInt("avgHr")); }      // 0.148.0 B: shown from code + byte 27 when both bytes are stored (row not rewritten)
                org.json.JSONObject sd = o.optJSONObject("stored");
                if (sd != null && sd.optDouble("qtMs", 0.0) > 0.0) l.qtMs = sd.optDouble("qtMs");
                break;
            }
        } catch (Throwable ignored) { }
        try {
            File bin = ProReportMaker.findBin(report.getParentFile(), l.unix);
            if (bin == null) { l.err = "The raw file for this reading is not on this phone."; return l; }
            List<byte[]> mine = new ArrayList<byte[]>();
            for (byte[] f : ProAnalysis.frames(readAll(bin))) if (f.length == 1584 && (f[9] & 0xFF) == 16 && ProAnalysis.crcOk(f)) mine.add(f);
            if (mine.size() < 5) { l.err = "The raw file holds too few records to draw."; return l; }
            EcgR16Analyzer.Strip s = EcgR16Analyzer.stripQuiet(mine);
            int n = s.mv.length;
            if (n < FS * 3) { l.err = "The strip is too short to draw."; return l; }
            l.totalS = n / (double) FS;
            int q3 = 0; for (int i = 0; i < n; i++) if (s.quality[i] == 3 && !Double.isNaN(s.mv[i])) q3++;
            l.cleanS = q3 / (double) FS;
            l.g = RhythmLogic.of(s.beats, FS);
            double[] sm = new double[Math.max(0, s.beats.length - 1)]; boolean[] se = new boolean[sm.length];
            seqGaps(s.beats, l.g, sm, se); l.seqMs = sm; l.seqEarly = se;
            int w0 = pickWindow(s.quality, s.mv, WIN), wl = Math.min(WIN, n - w0);
            l.winStart = w0; l.winMv = new float[wl]; l.winQ = new byte[wl];
            for (int i = 0; i < wl; i++) { l.winMv[i] = (float) s.mv[w0 + i]; l.winQ[i] = s.quality[w0 + i]; }
            int[] wb = new int[s.beats.length]; int nb = 0;
            for (int b : s.beats) if (b >= w0 && b < w0 + wl) wb[nb++] = b - w0;
            l.winBeats = Arrays.copyOf(wb, nb);
            int[] cnt = new int[1]; l.avg = avgBeat(s.mv, s.quality, s.beats, AVG_PRE, AVG_POST, 150, cnt); l.avgN = cnt[0];
            if (OwnRange.meta(head == null ? "" : head, "ecg-guard") != null) { l.g = null; l.seqMs = new double[0]; l.seqEarly = new boolean[0]; l.winBeats = new int[0]; l.avg = new float[0]; l.avgN = 0; s.beats = new int[0]; }      // 0.151.0 HRFIX: the strip stays, nothing on it can be counted
            if (keepFull) l.s = s;
        } catch (Throwable t) { l.err = "Could not read the stored samples: " + t.getClass().getSimpleName(); }
        return l;
    }

    static String nz(String s) { return s == null || s.trim().isEmpty() ? "-" : s.trim(); }

    private static String readHead(File f, int max) {
        try {
            FileInputStream in = new FileInputStream(f);
            try { byte[] b = new byte[max]; int n = in.read(b); return n <= 0 ? null : new String(b, 0, n, "UTF-8"); } finally { in.close(); }
        } catch (Exception e) { return null; }
    }

    private static byte[] readAll(File f) throws java.io.IOException {
        FileInputStream in = new FileInputStream(f);
        try {
            byte[] b = new byte[(int) f.length()];
            int off = 0, k;
            while (off < b.length && (k = in.read(b, off, b.length - off)) > 0) off += k;
            return b;
        } finally { in.close(); }
    }

    // ------------------------------------------------------------------ pure helpers (no Android classes)

    /** Start sample of the stretch of len samples with the most clean (quality 3, usable) samples; the earliest one on a tie. The whole strip when it is shorter than len. */
    static int pickWindow(byte[] q, double[] mv, int len) {
        int n = mv.length;
        if (n <= len) return 0;
        int[] pre = new int[n + 1];
        for (int i = 0; i < n; i++) pre[i + 1] = pre[i] + (q[i] == 3 && !Double.isNaN(mv[i]) ? 1 : 0);
        int best = 0, bestC = -1;
        for (int s = 0; s + len <= n; s += 250) {
            int c = pre[s + len] - pre[s];
            if (c > bestC) { bestC = c; best = s; }
        }
        return best;
    }

    /** Every pair of neighbouring marked beats: the gap in ms, or NaN when it is outside RhythmLogic's 300 to 2000 ms (not measured); early[k] from the report's rule, taken from the kept gaps in order. */
    static void seqGaps(int[] beats, RhythmLogic.Gaps g, double[] ms, boolean[] early) {
        int kept = 0;
        for (int i = 1; i < beats.length && i - 1 < ms.length; i++) {
            double gap = (beats[i] - beats[i - 1]) * 1000.0 / FS;
            if (gap >= RhythmLogic.MIN_GAP_MS && gap <= RhythmLogic.MAX_GAP_MS) {
                ms[i - 1] = gap;
                early[i - 1] = g != null && kept < g.early.length && g.early[kept];
                kept++;
            } else { ms[i - 1] = Double.NaN; early[i - 1] = false; }
        }
    }

    /** The average beat: per sample the median over the beats that sit in clean stretches, each with the level of its first 50 ms taken off. Null-length result when fewer than 10 beats qualify. cnt[0] = beats used. */
    static float[] avgBeat(double[] mv, byte[] q, int[] beats, int pre, int post, int cap, int[] cnt) {
        int len = pre + post, n = mv.length;
        List<double[]> segs = new ArrayList<double[]>();
        for (int b : beats) {
            if (segs.size() >= cap) break;
            if (b - pre < 0 || b + post > n || q[b] != 3) continue;
            double[] seg = new double[len]; boolean good = true; double base = 0; int bn = 0;
            for (int i = 0; i < len; i++) {
                double v = mv[b - pre + i];
                if (Double.isNaN(v)) { good = false; break; }
                seg[i] = v;
                if (i < 25) { base += v; bn++; }
            }
            if (!good) continue;
            base /= bn;
            for (int i = 0; i < len; i++) seg[i] -= base;
            segs.add(seg);
        }
        cnt[0] = segs.size();
        if (segs.size() < 10) return new float[0];
        float[] out = new float[len]; double[] col = new double[segs.size()];
        for (int i = 0; i < len; i++) {
            for (int k = 0; k < col.length; k++) col[k] = segs.get(k)[i];
            Arrays.sort(col);
            out[i] = (float) (col.length % 2 == 1 ? col[col.length / 2] : (col[col.length / 2 - 1] + col[col.length / 2]) / 2.0);
        }
        return out;
    }

    /** Beat disc: dot k of n on a golden-angle spiral, the first at the centre. x, y in -1..1 of the disc radius. */
    static void discXY(int k, int n, double[] out) {
        double a = k * 2.399963229728653, r = 0.94 * Math.sqrt((k + 0.5) / Math.max(1, n));
        out[0] = r * Math.cos(a); out[1] = r * Math.sin(a);
    }

    /** Beat disc: dot radius as a share of the disc radius; a longer gap is a bigger dot. The unmeasured get the median size. */
    static double discR(double gap, double lo, double hi, int n) {
        double base = 0.62 / Math.sqrt(Math.max(8, n));
        double t = Double.isNaN(gap) || hi - lo < 1e-9 ? 0.5 : (gap - lo) / (hi - lo);
        return base * (0.55 + 0.95 * Math.max(0, Math.min(1, t)));
    }

    /** What the strap and this app each say, in plain classes: 1 regular, 2 irregular, 0 neither (not judged or not comparable). */
    static int appClass(String word) { return "Regular".equals(word) ? 1 : ("AF-like pattern".equals(word) || "Irregular".equals(word)) ? 2 : 0; }
    static int strapClass(int code, String cat) { return code == 1 && "Sinus rhythm".equals(cat) ? 1 : (code == 4 && cat != null && cat.contains("AFib")) ? 2 : 0; }
    static String agree(int strap, int app) {
        if (strap == 0 || app == 0) return "These two do not say the same kind of thing, so they are not compared here.";
        return strap == app ? "They agree." : "They differ. Repeat the reading; the report shows each one's reasons.";
    }

    static String fmtMs(double v) { return String.format(Locale.US, "%.0f", v); }

    // ------------------------------------------------------------------ the strip
    /**
     * A stretch of the strip: gold trace where the strap marked the signal clean, grey where it did not (not measured), a ring on every marked beat, the gap before it in ms above, a ribbon
     * of the strap's quality under it and a time scale. mode 0: a tap calls onTap; mode 1: touch puts a cursor with that gap; mode 2: drag moves the stretch, a tap puts the cursor.
     */
    static final class StripView extends View {
        private float[] mv = new float[0]; private byte[] q = new byte[0]; private int[] beats = new int[0];
        private int offset, start, len = WIN;
        private final boolean axis; private final int mode; private final float fixedDp;
        private float cursorX = -1f, downX, downY, lastX; private boolean moved;
        Runnable onTap;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path clean = new Path(), grey = new Path();

        StripView(Context c, boolean axis, int mode, float fixedDp) { super(c); this.axis = axis; this.mode = mode; this.fixedDp = fixedDp; }

        void setData(float[] mv, byte[] q, int[] beats, int offsetSamples, int start) {
            this.mv = mv; this.q = q; this.beats = beats; this.offset = offsetSamples; this.start = Math.max(0, start);
            this.len = Math.max(1, Math.min(WIN, mv.length - this.start));
            invalidate();
        }
        int start() { return start; }
        private float d(float v) { return HealthViews.dp(getContext(), v); }

        @Override protected void onMeasure(int w, int h) {
            int ww = MeasureSpec.getSize(w);
            int hh = fixedDp > 0 ? Math.round(d(fixedDp)) : MeasureSpec.getSize(h);
            setMeasuredDimension(ww, hh);
        }

        @Override protected void onDraw(Canvas cv) {
            float w = getWidth(), h = getHeight();
            float left = axis ? d(34) : d(4), right = d(6), top = d(22), ribH = d(7), labH = d(16), gap = d(9);
            float pb = h - labH - ribH - gap, pw = w - left - right, ph = pb - top;
            if (mv.length == 0 || pw <= 0 || ph <= 0) return;
            int n = Math.min(len, mv.length - start);
            // vertical range: the middle 99 % of the stretch around its median, never narrower than 0.5 mV
            float[] tmp = new float[n]; int m = 0;
            for (int i = 0; i < n; i++) { float v = mv[start + i]; if (!Float.isNaN(v)) tmp[m++] = v; }
            float med = 0f, half = 0.25f;
            if (m > 10) {
                float[] srt = Arrays.copyOf(tmp, m); Arrays.sort(srt);
                med = srt[m / 2]; float lo = srt[(int) (m * 0.005f)], hi = srt[Math.min(m - 1, (int) (m * 0.995f))];
                half = Math.max(0.25f, Math.max(hi - med, med - lo) * 1.12f);
            }
            float mid = top + ph / 2f;
            // grid
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1f, d(0.6f))); p.setColor(0x14FFFFFF);
            for (int s = 0; s * FS <= n; s++) { float x = left + s * FS * pw / n; cv.drawLine(x, top, x, pb, p); }
            p.setStyle(Paint.Style.FILL); p.setTextSize(d(10)); p.setColor(MUT); p.setTypeface(HealthViews.font(getContext(), 400));
            if (axis) {
                float step = half * 2f > 1.6f ? 0.5f : 0.25f;
                p.setTextAlign(Paint.Align.RIGHT);
                for (float v = (float) (Math.ceil((med - half) / step) * step); v <= med + half; v += step) {
                    float y = mid - (v - med) / half * (ph / 2f);
                    p.setStyle(Paint.Style.STROKE); p.setColor(0x14FFFFFF); cv.drawLine(left, y, w - right, y, p);
                    p.setStyle(Paint.Style.FILL); p.setColor(MUT);
                    cv.drawText(Math.abs(v) < 1e-4 ? "0" : String.format(Locale.US, step >= 0.5f ? "%.1f" : "%.2f", v), left - d(5), y + d(3.5f), p);
                }
                p.setTextAlign(Paint.Align.LEFT); cv.drawText("mV", d(2), top - d(8), p);
            } else {
                p.setStyle(Paint.Style.STROKE); p.setColor(0x14FFFFFF); cv.drawLine(left, mid, w - right, mid, p);
            }
            // trace, in two paths: clean (quality 3) and the rest
            clean.reset(); grey.reset();
            boolean penC = false, penG = false; float px = 0, py = 0; boolean havePrev = false;
            for (int i = 0; i < n; i++) {
                float v = mv[start + i];
                if (Float.isNaN(v)) { penC = false; penG = false; havePrev = false; continue; }
                float x = left + i * pw / n, y = mid - (v - med) / half * (ph / 2f);
                if (y < top) y = top; else if (y > pb) y = pb;
                boolean good = q[start + i] == 3;
                Path to = good ? clean : grey;
                if (good) { if (!penC) { if (havePrev) clean.moveTo(px, py); else clean.moveTo(x, y); penC = true; } penG = false; }
                else { if (!penG) { if (havePrev) grey.moveTo(px, py); else grey.moveTo(x, y); penG = true; } penC = false; }
                to.lineTo(x, y); px = x; py = y; havePrev = true;
            }
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(d(1.5f)); p.setStrokeJoin(Paint.Join.ROUND); p.setStrokeCap(Paint.Cap.ROUND);
            p.setColor(GREYTR); cv.drawPath(grey, p);
            p.setColor(GOLD); cv.drawPath(clean, p);
            // a ring on every marked beat (above an upward R wave, below a downward one) and the gap before it
            p.setStrokeWidth(d(1.3f)); p.setTextAlign(Paint.Align.CENTER); p.setTextSize(d(9.5f));
            int prevB = -1; float prevX = 0; int pairIdx = 0;
            int firstB = -1, lastB = -1, nbw = 0;
            for (int b : beats) if (b >= start && b < start + n) { if (firstB < 0) firstB = b; lastB = b; nbw++; }
            float avgSp = nbw > 1 ? (lastB - firstB) * pw / n / (nbw - 1) : 1e9f;                // typical room between two beats on screen
            int every = avgSp >= d(24) ? 1 : (avgSp >= d(12) ? 2 : 0);                            // a label on every gap, on every other gap, or none
            for (int b : beats) {
                if (b < start || b >= start + n) continue;
                float v = mv[b]; if (Float.isNaN(v)) continue;
                float x = left + (b - start) * pw / n, y = mid - (v - med) / half * (ph / 2f);
                if (y < top) y = top; else if (y > pb) y = pb;
                float my = y < mid ? y - d(8) : y + d(8);
                if (my < top - d(8)) my = top - d(8);
                p.setStyle(Paint.Style.STROKE); p.setColor(GOLD); cv.drawCircle(x, my, d(3.2f), p);
                if (prevB >= 0) {
                    double gp = (b - prevB) * 1000.0 / FS;
                    if (every > 0 && pairIdx % every == 0 && gp >= RhythmLogic.MIN_GAP_MS && gp <= RhythmLogic.MAX_GAP_MS) {
                        p.setStyle(Paint.Style.FILL); p.setColor(MUT); cv.drawText(fmtMs(gp), (x + prevX) / 2f, top - d(8), p);
                    }
                    pairIdx++;
                }
                prevB = b; prevX = x;
            }
            // ribbon: the strap's quality
            float ry = pb + gap;
            int i0 = 0;
            p.setStyle(Paint.Style.FILL);
            while (i0 < n) {
                boolean good = q[start + i0] == 3 && !Float.isNaN(mv[start + i0]); int i1 = i0;
                while (i1 + 1 < n && (q[start + i1 + 1] == 3 && !Float.isNaN(mv[start + i1 + 1])) == good) i1++;
                p.setColor(good ? TEAL : POOR);
                float x0 = left + i0 * pw / n, x1 = left + (i1 + 1) * pw / n;
                cv.drawRoundRect(new RectF(x0 + (i0 > 0 ? d(1) : 0), ry, x1 - (i1 + 1 < n ? d(1) : 0), ry + ribH), d(3.5f), d(3.5f), p);
                i0 = i1 + 1;
            }
            // time scale, seconds from the start of the reading
            p.setColor(MUT); p.setTextSize(d(10));
            for (int s = 0; s * FS <= n; s += 2) {
                float x = left + s * FS * pw / n;
                // was: p.setTextAlign(s == 0 ? Paint.Align.LEFT : Paint.Align.CENTER);      // 0.155.0 SCREENS (was)
                p.setTextAlign(s == 0 ? Paint.Align.LEFT : x + d(12) > w ? Paint.Align.RIGHT : Paint.Align.CENTER);      // 0.155.0 SCREENS
                long sec = Math.round((offset + start) / (double) FS) + s;
                cv.drawText(sec + " s", x, h - d(2), p);
            }
            // the cursor and what is under it
            if (cursorX >= left && cursorX <= w - right) {
                int si = start + Math.round((cursorX - left) / pw * n);
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(d(1)); p.setColor(0xCCFFFFFF); cv.drawLine(cursorX, top - d(2), cursorX, ry + ribH, p);
                int a = -1, b2 = -1;
                for (int k = 0; k + 1 < beats.length; k++) if (beats[k] <= si && beats[k + 1] > si) { a = beats[k]; b2 = beats[k + 1]; break; }
                String l1, l2 = null;
                if (a >= 0) {
                    double gp = (b2 - a) * 1000.0 / FS;
                    if (gp >= RhythmLogic.MIN_GAP_MS && gp <= RhythmLogic.MAX_GAP_MS) { l1 = "R–R " + fmtMs(gp) + " ms"; l2 = fmtMs(60000.0 / gp) + " bpm"; }
                    else { l1 = "Gap not measured"; }
                } else l1 = String.format(Locale.US, "%.1f s", (offset + si) / (double) FS);
                p.setTextSize(d(11)); p.setTextAlign(Paint.Align.LEFT); p.setStyle(Paint.Style.FILL);
                float tw = Math.max(p.measureText(l1), l2 == null ? 0f : p.measureText(l2)) + d(16), th = (l2 == null ? d(24) : d(40));
                float bx = Math.min(Math.max(cursorX - tw / 2f, left), w - right - tw), by = top + d(4);
                p.setColor(0xF0151B22); cv.drawRoundRect(new RectF(bx, by, bx + tw, by + th), d(8), d(8), p);
                p.setColor(INK); cv.drawText(l1, bx + d(8), by + d(16), p);
                if (l2 != null) { p.setColor(GOLD); cv.drawText(l2, bx + d(8), by + d(32), p); }
            }
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            float x = e.getX();
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    downX = x; downY = e.getY(); lastX = x; moved = false;
                    if (mode == 1) { cursorX = x; invalidate(); }
                    return true;
                case MotionEvent.ACTION_MOVE:
                    if (Math.abs(x - downX) > d(8)) moved = true;
                    if (mode != 0 && Math.abs(x - downX) > Math.abs(e.getY() - downY) && getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                    if (mode == 1) { cursorX = x; invalidate(); }
                    if (mode == 2 && moved && mv.length > len) {
                        float pw = getWidth() - d(34) - d(6);
                        int ds = Math.round(-(x - lastX) / pw * len);
                        start = Math.max(0, Math.min(mv.length - len, start + ds)); lastX = x; cursorX = -1f; invalidate();
                    } else lastX = x;
                    return true;
                case MotionEvent.ACTION_UP:
                    if (mode == 0 && !moved && onTap != null) onTap.run();
                    else if (mode == 2 && !moved) { cursorX = cursorX >= 0 ? -1f : x; invalidate(); }
                    else if (mode == 1) { cursorX = -1f; invalidate(); }
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    if (mode == 1) { cursorX = -1f; invalidate(); }
                    return true;
                default: return true;
            }
        }
    }

    // ------------------------------------------------------------------ the beat disc
    /** One dot per beat on a spiral, the first at the centre; a bigger dot is a longer gap, so breathing shows as rings. Grey outlines: gaps that were not measured. A white ring: an early beat. */
    static final class BeatDiscView extends View {
        private final double[] ms; private final boolean[] early; private double lo = 1e9, hi = -1e9;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        BeatDiscView(Context c, double[] ms, boolean[] early) {
            super(c); this.ms = ms; this.early = early;
            for (double v : ms) if (!Double.isNaN(v)) { if (v < lo) lo = v; if (v > hi) hi = v; }
        }
        @Override protected void onMeasure(int w, int h) { int s = MeasureSpec.getSize(w); setMeasuredDimension(s, s); }
        @Override protected void onDraw(Canvas cv) {
            float size = getWidth(), cx = size / 2f, cy = size / 2f, R = size / 2f - HealthViews.dp(getContext(), 2);
            int n = ms.length; double[] xy = new double[2];
            for (int pass = 0; pass < 2; pass++) for (int k = 0; k < n; k++) {
                boolean ok = !Double.isNaN(ms[k]);
                discXY(k, n, xy);
                float x = cx + (float) (xy[0] * R), y = cy + (float) (xy[1] * R), r = (float) (discR(ms[k], lo, hi, n) * R);
                if (pass == 0) {                                                            // the glow, then the dots
                    if (!ok) continue;
                    p.setStyle(Paint.Style.FILL); p.setColor(HealthViews.alpha(GOLD, 0.13f)); cv.drawCircle(x, y, r * 2.2f, p);
                } else if (ok) {
                    p.setStyle(Paint.Style.FILL); p.setColor(HealthViews.alpha(GOLD, 0.95f)); cv.drawCircle(x, y, r, p);
                    if (early[k]) { p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(HealthViews.dp(getContext(), 1.2f)); p.setColor(0xFFFFFFFF); cv.drawCircle(x, y, r + HealthViews.dp(getContext(), 2f), p); }
                } else {
                    p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(HealthViews.dp(getContext(), 1f)); p.setColor(HealthViews.alpha(MUT, 0.8f)); cv.drawCircle(x, y, Math.max(r, HealthViews.dp(getContext(), 2f)), p);
                }
            }
        }
    }

    // ------------------------------------------------------------------ the average beat
    static final class AvgBeatView extends View {
        private final float[] a; private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); private final Path path = new Path();
        AvgBeatView(Context c, float[] a) { super(c); this.a = a; }
        private float d(float v) { return HealthViews.dp(getContext(), v); }
        @Override protected void onDraw(Canvas cv) {
            if (a.length < 10) return;
            float w = getWidth(), h = getHeight(), left = d(34), right = d(8), top = d(10), bot = h - d(20), pw = w - left - right, ph = bot - top;
            float lo = 1e9f, hi = -1e9f; for (float v : a) { if (v < lo) lo = v; if (v > hi) hi = v; }
            lo = Math.min(lo, -0.1f); hi = Math.max(hi, 0.3f); float pad = (hi - lo) * 0.08f; lo -= pad; hi += pad;
            p.setTextSize(d(10)); p.setTypeface(HealthViews.font(getContext(), 400));
            float step = hi - lo > 1.6f ? 0.5f : 0.25f;
            p.setTextAlign(Paint.Align.RIGHT);
            for (float v = (float) (Math.ceil(lo / step) * step); v <= hi; v += step) {
                float y = bot - (v - lo) / (hi - lo) * ph;
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1f, d(0.6f))); p.setColor(Math.abs(v) < 1e-4 ? 0x33FFFFFF : 0x14FFFFFF); cv.drawLine(left, y, w - right, y, p);
                p.setStyle(Paint.Style.FILL); p.setColor(MUT); cv.drawText(Math.abs(v) < 1e-4 ? "0" : String.format(Locale.US, step >= 0.5f ? "%.1f" : "%.2f", v), left - d(5), y + d(3.5f), p);
            }
            path.reset();
            for (int i = 0; i < a.length; i++) { float x = left + i * pw / (a.length - 1), y = bot - (a[i] - lo) / (hi - lo) * ph; if (i == 0) path.moveTo(x, y); else path.lineTo(x, y); }
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(d(1.8f)); p.setStrokeJoin(Paint.Join.ROUND); p.setColor(GOLD); cv.drawPath(path, p);
            p.setStyle(Paint.Style.FILL); p.setColor(MUT); p.setTextAlign(Paint.Align.CENTER);
            for (int ms = 0; ms <= 400; ms += 200) {
                int idx = AVG_PRE + ms * FS / 1000; if (idx >= a.length) break;
                float x = left + idx * pw / (a.length - 1);
                cv.drawText(ms == 0 ? "R" : ms + " ms", x, h - d(4), p);
            }
        }
    }

    // ------------------------------------------------------------------ heart rate, last 24 hours, with the ECG readings pinned
    static final class HrDayView extends View {
        private HeartGraph.Data dd; private long[] ecg = new long[0];
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); private final Path path = new Path();
        HrDayView(Context c) { super(c); }
        void setData(HeartGraph.Data d, long[] ecgSecs) { this.dd = d; this.ecg = ecgSecs == null ? new long[0] : ecgSecs; invalidate(); }
        private float d(float v) { return HealthViews.dp(getContext(), v); }
        @Override protected void onDraw(Canvas cv) {
            if (dd == null) return;
            float w = getWidth(), h = getHeight(), left = d(30), right = d(8), top = d(10), bot = h - d(20), pw = w - left - right, ph = bot - top;
            float lo = 1e9f, hi = -1e9f;
            for (int b = 0; b < dd.nb; b++) if (dd.cnt[b] > 0) { lo = Math.min(lo, dd.mean[b]); hi = Math.max(hi, dd.mean[b]); }
            if (hi < lo) { p.setColor(MUT); p.setTextSize(d(12)); p.setTextAlign(Paint.Align.CENTER); cv.drawText("No heart rate in the last 24 hours", w / 2f, h / 2f, p); return; }
            lo = (float) (Math.floor(Math.min(lo, 50f) / 20f) * 20f); hi = (float) (Math.ceil(Math.max(hi, 100f) / 20f) * 20f);
            p.setTextSize(d(10)); p.setTypeface(HealthViews.font(getContext(), 400)); p.setTextAlign(Paint.Align.RIGHT);
            for (float v = lo; v <= hi + 0.1f; v += 20f) {
                float y = bot - (v - lo) / (hi - lo) * ph;
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1f, d(0.6f))); p.setColor(0x14FFFFFF); cv.drawLine(left, y, w - right, y, p);
                p.setStyle(Paint.Style.FILL); p.setColor(MUT); cv.drawText(String.valueOf(Math.round(v)), left - d(5), y + d(3.5f), p);
            }
            long span = Math.max(1L, dd.t1 - dd.t0);
            p.setTextAlign(Paint.Align.CENTER);
            java.util.Calendar cal = java.util.Calendar.getInstance(); cal.setTimeInMillis(dd.t0 * 1000L);
            cal.set(java.util.Calendar.MINUTE, 0); cal.set(java.util.Calendar.SECOND, 0); cal.set(java.util.Calendar.MILLISECOND, 0);
            cal.add(java.util.Calendar.HOUR_OF_DAY, 1);
            while (cal.getTimeInMillis() / 1000L < dd.t1) {
                if (cal.get(java.util.Calendar.HOUR_OF_DAY) % 6 == 0) {
                    float x = left + (cal.getTimeInMillis() / 1000L - dd.t0) * pw / span;
                    p.setStyle(Paint.Style.STROKE); p.setColor(0x14FFFFFF); cv.drawLine(x, top, x, bot, p);
                    p.setStyle(Paint.Style.FILL); p.setColor(MUT); cv.drawText(String.format(Locale.UK, "%02d", cal.get(java.util.Calendar.HOUR_OF_DAY)), x, h - d(4), p);
                }
                cal.add(java.util.Calendar.HOUR_OF_DAY, 1);
            }
            path.reset(); boolean pen = false;
            for (int b = 0; b < dd.nb; b++) {
                if (dd.cnt[b] <= 0) { pen = false; continue; }
                float x = left + (b + 0.5f) * pw / dd.nb, y = bot - (dd.mean[b] - lo) / (hi - lo) * ph;
                if (!pen) { path.moveTo(x, y); pen = true; } else path.lineTo(x, y);
            }
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(d(1.8f)); p.setStrokeJoin(Paint.Join.ROUND); p.setStrokeCap(Paint.Cap.ROUND); p.setColor(ROSE); cv.drawPath(path, p);
            for (long t : ecg) {
                if (t < dd.t0 || t >= dd.t1) continue;
                int b = (int) Math.min(dd.nb - 1, (t - dd.t0) * dd.nb / span), bb = -1;
                for (int k = 0; k < dd.nb; k++) { int c = b + (k % 2 == 0 ? k / 2 : -(k + 1) / 2); if (c >= 0 && c < dd.nb && dd.cnt[c] > 0) { bb = c; break; } }
                if (bb < 0) continue;
                float x = left + (t - dd.t0) * pw / span, y = bot - (dd.mean[bb] - lo) / (hi - lo) * ph;
                p.setStyle(Paint.Style.FILL); p.setColor(GOLD); cv.drawCircle(x, y, d(4.5f), p);
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(d(1.2f)); p.setColor(BG); cv.drawCircle(x, y, d(4.5f), p);
            }
        }
    }
}
