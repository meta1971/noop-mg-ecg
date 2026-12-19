package com.noop.mgecg;

// FILE VERSION 0.146.0 (18 Dec 2026): (SPO2NIGHT) NEW, item A8. The night line from the strap's SpO2 windows (R18 byte 82), display only: per window a level (median of the
//   70-100 values at window seconds 4 and later, 8 or more of them; SPO2DISC 2), the codes 1 / 2 / 3 (whole values only; firmware: 1 = its value 69 or lower, 2 = 101-103,
//   3 = 104 or more), the flags 0x10 at seconds 0 and 1 (the first window after a wear or data break, SPO2V 7), 0x20 / 0x80 (movement in the last 10 s); the night median and
//   spread (p10-p90) over the counted windows. 0x20 / 0x80 also mark seconds 0-3 of most windows (SPO2DISC 1: start-of-window flags stop at second 4), so only seconds 4+ count as movement. Plain words; no single window is shown as a fact (windows of one night differ by about 2 points,
//   SPO2DISC 2: strap pairs agree on the night, not on the window; FIX146: the texts name no cause that was not measured). Spo2.java (the gated rule, SleepNight's numbers, golden.txt) is untouched. Pure Java. Research only.

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** The strap's night SpO2 windows as one plain line. Input: one entry per second, ts ascending; window seconds are the seconds with byte 82 not 0 (SPO2V 7: 0 outside windows). */
final class Spo2Night {
    private Spo2Night() {}

    static final int LO = 70, HI = 100, SKIP_S = 4, MIN_SECONDS = 8, MAX_GAP_S = 3, MIN_WINDOWS = 3;
    static final int F_BREAK = 0x10, F_MOVE_A = 0x20, F_MOVE_B = 0x80, FLAG_MASK = 0xBC;

    static final class Win {
        long start, end; int seconds, pctSeconds, counted; double level = Double.NaN;
        int code1, code2, code3, moveSeconds, flagSeconds, otherSeconds, breakBits; boolean afterBreak; int stateAtStart = -1;
        boolean hasLevel() { return !Double.isNaN(level); }
    }
    static final class Night {
        final List<Win> windows = new ArrayList<>();
        int counted, afterBreak, moveWindows, code1Windows, code23Windows, asleepWindows;
        double median = Double.NaN, p10 = Double.NaN, p90 = Double.NaN;
        String text = "";
    }

    /** What byte 82 holds: 1 = a percentage (70-100), 2 = a code (1, 2, 3 as whole values), 3 = a flag word (0xBC subset, 4 or more, not 70-100), 0 = no window, -1 = other. */
    static int kind(int b) {
        if (b == 0) return 0;
        if (b >= LO && b <= HI) return 1;
        if (b >= 1 && b <= 3) return 2;
        if (b >= 4 && (b & ~FLAG_MASK) == 0) return 3;
        return -1;
    }

    static Night lines(long[] ts, int[] b82, int[] state) { return lines(ts, b82, state, ts == null ? 0 : Math.min(ts.length, b82 == null ? 0 : b82.length)); }

    /** ts unix seconds ascending (one per second), b82 per second, state = strap sleep state per second (R18 b81 bits 4-5; null or -1 = not known). */
    static Night lines(long[] ts, int[] b82, int[] state, int n) {
        Night out = new Night();
        Win cur = null; List<Integer> vals = new ArrayList<>(); long last = 0;
        for (int i = 0; i < n; i++) {
            int b = b82[i];
            if (b == 0) continue;
            long t = ts[i];
            if (cur != null && t - last > MAX_GAP_S) { close(cur, vals, out); cur = null; }
            if (cur == null) { cur = new Win(); cur.start = t; cur.stateAtStart = state != null && i < state.length ? state[i] : -1; vals.clear(); }
            cur.end = t; cur.seconds++;
            int sec = (int) (t - cur.start);
            switch (kind(b)) {
                case 1: cur.pctSeconds++; if (sec >= SKIP_S) vals.add(b); break;
                case 2: if (b == 1) cur.code1++; else if (b == 2) cur.code2++; else cur.code3++; break;
                case 3: cur.flagSeconds++; if ((b & (F_MOVE_A | F_MOVE_B)) != 0 && sec >= SKIP_S) cur.moveSeconds++; if ((b & F_BREAK) != 0 && sec <= 1) cur.breakBits++; break;
                default: cur.otherSeconds++;
            }
            last = t;
        }
        if (cur != null) close(cur, vals, out);
        List<Double> lv = new ArrayList<>();
        for (Win w : out.windows) {
            if (w.hasLevel()) { out.counted++; lv.add(w.level); }
            if (w.afterBreak) out.afterBreak++;
            if (w.moveSeconds > 0) out.moveWindows++;
            if (w.code1 > 0) out.code1Windows++;
            if (w.code2 + w.code3 > 0) out.code23Windows++;
            if (w.stateAtStart == 2) out.asleepWindows++;
        }
        if (!lv.isEmpty()) {
            Collections.sort(lv);
            out.median = quantile(lv, 0.5); out.p10 = quantile(lv, 0.10); out.p90 = quantile(lv, 0.90);
        }
        out.text = text(out);
        return out;
    }

    private static void close(Win w, List<Integer> vals, Night out) {
        w.counted = vals.size();
        if (vals.size() >= MIN_SECONDS) { List<Integer> s = new ArrayList<>(vals); Collections.sort(s); int k = s.size(); w.level = k % 2 == 1 ? s.get(k / 2) : 0.5 * (s.get(k / 2 - 1) + s.get(k / 2)); }
        w.afterBreak = w.breakBits >= 2;
        out.windows.add(w);
    }

    /** Linear-interpolated quantile of a sorted list (numpy's default). */
    static double quantile(List<Double> s, double p) {
        if (s.isEmpty()) return Double.NaN;
        double x = p * (s.size() - 1); int i = (int) Math.floor(x);
        if (i >= s.size() - 1) return s.get(s.size() - 1);
        return s.get(i) + (x - i) * (s.get(i + 1) - s.get(i));
    }

    /** From R18 records in any order (one per second used): the seconds of the windows with their byte 82 and state. */
    static Night fromR18(List<byte[]> recs) {
        List<byte[]> r = new ArrayList<>();
        if (recs != null) for (byte[] f : recs) if (R18Codec.isR18(f)) r.add(f);
        Collections.sort(r, new Comparator<byte[]>() { @Override public int compare(byte[] a, byte[] b) { return Long.compare(R18Codec.ts(a), R18Codec.ts(b)); } });
        long[] ts = new long[r.size()]; int[] b = new int[r.size()], st = new int[r.size()]; int n = 0; long lastT = Long.MIN_VALUE;
        for (byte[] f : r) { long t = R18Codec.ts(f); if (t == lastT) continue; lastT = t; ts[n] = t; b[n] = R18Codec.u8(f, 82); st[n] = R18Codec.state(f); n++; }
        return lines(Arrays.copyOf(ts, n), Arrays.copyOf(b, n), Arrays.copyOf(st, n), n);
    }

    static String pct(double v) { return Double.isNaN(v) ? "\u2014" : String.valueOf((int) Math.round(v)); }

    /** The plain-words line. Never one window's value as a fact. */
    static String text(Night n) {
        if (n == null || n.windows.isEmpty()) return "SpO2 windows (strap): none this night.";
        StringBuilder b = new StringBuilder();
        if (n.counted < MIN_WINDOWS) {
            b.append(String.format(Locale.UK, "SpO2 windows (strap): %d of %d gave a steady reading - not enough for a night level (%d needed). ", n.counted, n.windows.size(), MIN_WINDOWS));
        } else {
            String lo = pct(n.p10), hi = pct(n.p90);
            b.append(String.format(Locale.UK, "SpO2 windows (strap): %d of %d gave a steady reading. Night level %s %%", n.counted, n.windows.size(), pct(n.median)));
            b.append(lo.equals(hi) ? String.format(Locale.UK, " (most windows %s %%). ", lo) : String.format(Locale.UK, " (most windows %s-%s %%). ", lo, hi));
            b.append("One window alone can be about 2 points off the night level: read the night level, not single windows. ");      // FIX146 (review NIT 2): no cause that was not measured
        }
        if (n.afterBreak > 0) b.append(String.format(Locale.UK, "%s right after the strap was off or the data broke (the strap marks its first seconds). ", count(n.afterBreak, "window started", "windows started")));
        if (n.moveWindows > 0) b.append(String.format(Locale.UK, "Movement marked in %s. ", count(n.moveWindows, "window", "windows")));
        if (n.code23Windows > 0) b.append(String.format(Locale.UK, "%s seconds the strap placed above 100 (codes 2 / 3; the cause is not known); not counted. ", n.code23Windows == 1 ? "1 window had" : n.code23Windows + " windows had"));
        if (n.code1Windows > 0) b.append(String.format(Locale.UK, "%s seconds the strap placed below its 70-100 range (code 1): it gives no value for them; the cause is not known. ", n.code1Windows == 1 ? "1 window had" : n.code1Windows + " windows had"));
        b.append("Strap estimate, not checked against an oximeter.");
        return b.toString().trim();
    }
    private static String count(int k, String one, String many) { return k + " " + (k == 1 ? one : many); }

    /** SPO2_NIGHT key line. */
    static String keyLine(Night n) {
        if (n == null) return "SPO2_NIGHT windows=0";
        return String.format(Locale.UK, "SPO2_NIGHT windows=%d counted=%d median=%s p10=%s p90=%s after_break=%d move=%d code1=%d code23=%d asleep=%d",
                n.windows.size(), n.counted, pct(n.median), pct(n.p10), pct(n.p90), n.afterBreak, n.moveWindows, n.code1Windows, n.code23Windows, n.asleepWindows);
    }
}
