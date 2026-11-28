package com.noop.mgecg;

// FILE VERSION 0.99.0 (28 Nov 2026): owed(), extraMs() (a free reading runs a minute longer while a cuff reading is owed), noneSince() (Today says so), nudgeDue() (the notification after a reading).
// FILE VERSION 0.98.0 (28 Nov 2026): NEW. The blood pressure CARD of Today and the ECG tab (boards 16 and 19): the last cuff reading, the median of the readings of one sitting, and the last seven as two thin lines,
// plus the "cuff reading for this ECG?" prompt after a saved reading. A cuff LOG only (BpCapture holds the numbers): nothing is estimated from the strap, no colour or word judges a value. Pure helpers, no Android
// classes (tested off the phone); SparkView is the only view.

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

final class BpLog {
    private BpLog() { }

    static final long SITTING_MS = 20L * 60000L;        // readings this close (before the newest one) count as one sitting
    static final long PROMPT_AGE_MS = 45L * 60000L;     // a reading older than this no longer asks for a cuff reading
    static final long PROMPT_BEFORE_MS = 10L * 60000L;  // a cuff reading from this long before the ECG start counts as its cuff reading
    static final long CUFF_EXTRA_MS = 60000L;           // 0.99.0: a cuff reading takes about a minute (inflate, measure, read, type), so a reading that is still owed one runs this much longer
    static final long NUDGE_GAP_MS = 3L * 3600000L;     // 0.99.0: at most one "cuff reading?" notification in this time
    static final long NUDGE_AFTER_MS = 3L * 60000L;     // 0.99.0: the notification comes this long after a reading ends

    /** 0.99.0: true when no cuff reading was logged from PROMPT_BEFORE_MS before the reading's start until now. */
    static boolean owed(long startMs, long nowMs, List<BpCapture.Cap> caps) {
        if (startMs <= 0L) return false;
        if (caps != null) for (BpCapture.Cap c : caps) if (c.ms >= startMs - PROMPT_BEFORE_MS && c.ms <= nowMs) return false;
        return true;
    }

    /** 0.99.0: the extra running time of a free reading: CUFF_EXTRA_MS while a cuff reading is owed and the person has this switched on, else 0. */
    static long extraMs(boolean on, long startMs, long nowMs, List<BpCapture.Cap> caps) { return on && owed(startMs, nowMs, caps) ? CUFF_EXTRA_MS : 0L; }

    /** 0.99.0: true when no cuff reading has been logged since midnightMs. */
    static boolean noneSince(List<BpCapture.Cap> caps, long midnightMs) {
        if (caps != null) for (BpCapture.Cap c : caps) if (c.ms >= midnightMs) return false;
        return true;
    }

    /** 0.99.0: whether the "cuff reading for this ECG?" notification should be posted now: the usual prompt rule, not a lead run (the 12-lead session asks by itself), and not within NUDGE_GAP_MS of the last one. */
    static boolean nudgeDue(long startMs, long nowMs, long skippedStartMs, long lastNudgeMs, boolean leadRun, List<BpCapture.Cap> caps) {
        if (leadRun) return false;
        if (lastNudgeMs > 0L && nowMs - lastNudgeMs < NUDGE_GAP_MS) return false;
        return wantsPrompt(startMs, nowMs, skippedStartMs, caps);
    }

    /** One sitting: the newest reading and the ones up to SITTING_MS before it; the medians of those. */
    static final class Sitting { int n; double sys, dia, pulse; long firstMs, lastMs; }

    static double median(double[] a) {
        if (a.length == 0) return Double.NaN;
        double[] b = Arrays.copyOf(a, a.length); Arrays.sort(b);
        int m = b.length / 2;
        return b.length % 2 == 1 ? b[m] : (b[m - 1] + b[m]) / 2.0;
    }

    /** Medians of the sitting that ends at the newest capture (caps in time order, as BpCapture.load returns them); n = 0 for an empty list. Pulse median over the readings that have one (0 = none). */
    static Sitting sitting(List<BpCapture.Cap> caps) {
        Sitting s = new Sitting();
        if (caps == null || caps.isEmpty()) return s;
        long last = caps.get(caps.size() - 1).ms;
        List<Double> sy = new ArrayList<>(), di = new ArrayList<>(), pu = new ArrayList<>();
        long first = last;
        for (int i = caps.size() - 1; i >= 0; i--) {
            BpCapture.Cap c = caps.get(i);
            if (last - c.ms > SITTING_MS) break;
            sy.add((double) c.sys); di.add((double) c.dia); if (c.pulse > 0) pu.add((double) c.pulse); first = c.ms;
        }
        s.n = sy.size(); s.firstMs = first; s.lastMs = last;
        s.sys = median(toArray(sy)); s.dia = median(toArray(di)); s.pulse = pu.isEmpty() ? 0 : median(toArray(pu));
        return s;
    }

    private static double[] toArray(List<Double> l) { double[] a = new double[l.size()]; for (int i = 0; i < a.length; i++) a[i] = l.get(i); return a; }

    /** The last n systolic values, oldest first. */
    static double[] lastSys(List<BpCapture.Cap> caps, int n) {
        int k = Math.min(n, caps == null ? 0 : caps.size()); double[] a = new double[k];
        for (int i = 0; i < k; i++) a[i] = caps.get(caps.size() - k + i).sys;
        return a;
    }

    static double[] lastDia(List<BpCapture.Cap> caps, int n) {
        int k = Math.min(n, caps == null ? 0 : caps.size()); double[] a = new double[k];
        for (int i = 0; i < k; i++) a[i] = caps.get(caps.size() - k + i).dia;
        return a;
    }

    /** True when the newest saved ECG (started at readingStartMs) is recent, has no cuff reading from PROMPT_BEFORE_MS before its start until now, and was not skipped (skippedStartMs = the start of the reading the person said "not now" to). */
    static boolean wantsPrompt(long readingStartMs, long nowMs, long skippedStartMs, List<BpCapture.Cap> caps) {
        if (readingStartMs <= 0L || nowMs < readingStartMs) return false;
        if (nowMs - readingStartMs > PROMPT_AGE_MS) return false;
        if (skippedStartMs == readingStartMs) return false;
        if (caps != null) for (BpCapture.Cap c : caps) if (c.ms >= readingStartMs - PROMPT_BEFORE_MS && c.ms <= nowMs) return false;
        return true;
    }

    /** "now", "12 min ago", "today 16:40", "yesterday 21:05" or "27 Nov 21:05" for a past time; hhmm = the clock text of the time, dayDiff = calendar days before today (0, 1, ...). */
    static String when(long ms, long nowMs, String hhmm, int dayDiff, String dayMonth) {
        long age = nowMs - ms;
        if (age < 0) age = 0;
        if (age < 60000L) return "just now";
        if (age < 3600000L) return (age / 60000L) + " min ago";
        if (dayDiff <= 0) return "today " + hhmm;
        if (dayDiff == 1) return "yesterday " + hhmm;
        return dayMonth + " " + hhmm;
    }

    static String pair(double sys, double dia) { return Math.round(sys) + "/" + Math.round(dia); }

    /** Systolic and diastolic of the last readings as two thin neutral lines with a dot on each reading. */
    static final class SparkView extends View {
        private final double[] sys, dia;
        private final Paint pLine = new Paint(Paint.ANTI_ALIAS_FLAG), pDot = new Paint(Paint.ANTI_ALIAS_FLAG), pTxt = new Paint(Paint.ANTI_ALIAS_FLAG);
        SparkView(Context c, double[] sys, double[] dia) {
            super(c); this.sys = sys; this.dia = dia;
            float d = c.getResources().getDisplayMetrics().density;
            pLine.setStyle(Paint.Style.STROKE); pLine.setStrokeWidth(1.6f * d);
            pDot.setStyle(Paint.Style.FILL);
            pTxt.setTextSize(10.5f * d); pTxt.setColor(0xFF98A3B3);
        }
        @Override protected void onDraw(Canvas cv) {
            int n = Math.min(sys.length, dia.length);
            if (n < 1) return;
            float w = getWidth(), h = getHeight(), d = getResources().getDisplayMetrics().density;
            double lo = Double.MAX_VALUE, hi = -Double.MAX_VALUE;
            for (int i = 0; i < n; i++) { lo = Math.min(lo, Math.min(sys[i], dia[i])); hi = Math.max(hi, Math.max(sys[i], dia[i])); }
            lo -= 8; hi += 8; if (hi - lo < 40) { double m = (hi + lo) / 2; lo = m - 20; hi = m + 20; }
            float padL = 30 * d, padR = 8 * d, padT = 6 * d, padB = 6 * d;
            cv.drawText(String.valueOf(Math.round(hi)), 0, padT + 8 * d, pTxt);
            cv.drawText(String.valueOf(Math.round(lo)), 0, h - padB, pTxt);
            for (int k = 0; k < 2; k++) {
                double[] v = k == 0 ? sys : dia;
                int col = k == 0 ? 0xFFE6ECF4 : 0xFF7F8CA0;
                pLine.setColor(col); pDot.setColor(col);
                float px = 0, py = 0;
                for (int i = 0; i < n; i++) {
                    float x = n == 1 ? padL + (w - padL - padR) / 2 : padL + (w - padL - padR) * i / (n - 1);
                    float y = (float) (padT + (h - padT - padB) * (1 - (v[i] - lo) / (hi - lo)));
                    if (i > 0) cv.drawLine(px, py, x, y, pLine);
                    cv.drawCircle(x, y, 3f * d, pDot);
                    px = x; py = y;
                }
            }
        }
    }
}
