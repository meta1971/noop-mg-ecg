package com.noop.mgecg;

// FILE VERSION 0.129.1 (10 Dec 2026): comment only (value range seen on three straps).

// FILE VERSION 0.122.0 (7 Dec 2026): (B122-N2) the per-second gate is the pulse lock (byte 108 above its floor of -128) plus a still wrist (accel step @41 at most 0.05 g in that
//   second and in the records of the seconds either side) instead of 'byte 108 >= 30': byte 108 is a log pulse power index (SL12, A677), not a signal-to-noise ratio, and among locked
//   seconds it reads HIGHER while moving. One rule everywhere: SleepNight's night numbers (it had an ungated 70-100 path with a one-second 'lowest') now come from here, over the
//   night's asleep seconds. Window counting, 76-99, the 4-s skip and 8 counted seconds are unchanged. Summary: windowSeconds / nightSeconds, belowText ('2 of 21' windows, the share
//   of the night the windows cover); windows(ts, b82, ok, n) for callers that keep the seconds themselves. Records are de-duplicated by second.
// FILE VERSION 0.66.0 (16 Nov 2026): a second counts when byte 82 is 76-99, pulse SNR is 30 or more and it is not in the first 4 seconds of the window (decode log 238).
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * The strap's sleep-only SpO2 measurement windows, read from the per-second records (R18). Pure Java.
 *
 * While the wearer sleeps the strap runs a measurement of about 30 s roughly every 20 minutes. During it the
 * AGC words 2 and 3 leave their constants ({@link R18Codec#spo2Window}) and byte 82 carries a percentage-like
 * value (85-100 seen on straps A / B / C), with a few other small codes (2, 8, 16, 32, 128-168) that are flags, not
 * percentages. 0.122.0 rule: a second counts only when byte 82 is 76-99 (flag words and the value 100 are left
 * out), the pulse is locked (byte 108 as int8 above its floor of -128), the wrist is still (accel step @41 at most
 * 0.05 g in that second and in the seconds either side) and it is not one of the first 4 seconds of the window
 * (the value is unsettled then). A window needs 8 counted seconds. 0.66.0 to 0.121.0 used 'byte 108 at least 30'
 * as a pulse SNR; byte 108 is a log pulse power index (SL12), so that gate is gone. No calibration against a
 * reference oximeter has been done, so these are the strap's own estimates: a trend and an alarm-free overview,
 * not a measurement to act on. A count of windows below 94 % is a count of 30-s samples, not time below 94 %.
 * Research only.
 */
final class Spo2 {
    private Spo2() {}

    /** One measurement window. [median]/[min]/[max] are over the counted values (76-99, pulse locked, wrist still, after the first 4 seconds). */
    static final class Window {
        long start, end;       // unix seconds of the first and last second inside the window
        int seconds;           // seconds in the window
        int valid;             // seconds counted (value 76-99, pulse locked, wrist still, not in the first 4 seconds)
        int median = -1, min = -1, max = -1;
        int flagSeconds;       // seconds whose byte 82 was a status code rather than a percentage
        int rejected;          // seconds with a percentage-like value (76-100) that was left out (pulse lock lost, moving, 100, or the first 4 seconds)
    }

    static final class Summary {
        int windows, validWindows, median = -1, min = -1, max = -1, below94, below90;
        long first, last;
        int windowSeconds;     // 0.122.0: seconds inside the windows that count (validWindows)
        int countedSeconds;    // 0.122.0: counted seconds in those windows
        long nightSeconds;     // 0.122.0: the night's asleep seconds when a night set it (SleepNight), else 0: the share of the night the windows cover
    }

    static final int LO = 76, HI = 99, SKIP_START_S = 4, MAX_GAP_S = 3, MIN_VALID_SECONDS = 8;
    /** 0.122.0: byte 108 at its floor (int8 -128) = pulse lock lost: the second does not count. */
    static final int PULSE_FLOOR = -128;
    /** 0.122.0: a second counts only when the accel step (@41, the largest change of |a| between the 100 Hz samples of that second, SL10) is at most this in it and in the
     *  records of the seconds either side. 0.05 g = IrregularWatch.MOT_G; the still floor is about 0.006 g and a twitch 0.02 g or more (SL10). */
    static final double MOTION_MAX_G = 0.05;

    /** 0.122.0: the wrist is still in this record (accel step @41 at most MOTION_MAX_G; not a number = not still). */
    static boolean still(byte[] f) { float a = R18Codec.f32(f, 41); return a <= MOTION_MAX_G; }

    /** 0.122.0: the per-second gate: pulse locked (byte 108 above its floor) and a still wrist in this second and in prev / next when they are the records of the seconds
     *  just before / after (null or another second: not checked). The value test (76-99) and the 4-s skip are applied by the window. */
    static boolean gateOk(byte[] prev, byte[] f, byte[] next) {
        if (f[108] == PULSE_FLOOR || !still(f)) return false;
        long t = R18Codec.ts(f);
        if (prev != null && t - R18Codec.ts(prev) == 1 && !still(prev)) return false;
        if (next != null && R18Codec.ts(next) - t == 1 && !still(next)) return false;
        return true;
    }

    /** Windows from R18 records in any order (one record per second is used). Records that are not R18 are ignored. */
    static List<Window> windows(List<byte[]> recs) {
        List<byte[]> r = new ArrayList<>();
        for (byte[] f : recs) if (R18Codec.isR18(f)) r.add(f);
        Collections.sort(r, new Comparator<byte[]>() {
            @Override public int compare(byte[] a, byte[] b) { return Long.compare(R18Codec.ts(a), R18Codec.ts(b)); }
        });
        List<byte[]> u = new ArrayList<>(r.size());
        long last = Long.MIN_VALUE;
        for (byte[] f : r) { long t = R18Codec.ts(f); if (t != last) { u.add(f); last = t; } }
        int n = 0;
        for (byte[] f : u) if (R18Codec.spo2Window(f)) n++;
        long[] ts = new long[n]; int[] b82 = new int[n]; boolean[] ok = new boolean[n];
        int k = 0;
        for (int i = 0; i < u.size(); i++) {
            byte[] f = u.get(i);
            if (!R18Codec.spo2Window(f)) continue;
            ts[k] = R18Codec.ts(f); b82[k] = R18Codec.u8(f, 82);
            ok[k] = gateOk(i > 0 ? u.get(i - 1) : null, f, i + 1 < u.size() ? u.get(i + 1) : null);
            k++;
        }
        return windows(ts, b82, ok, n);
    }

    /** 0.122.0: windows from the window seconds themselves: ts ascending (one per second), byte 82 and gateOk of each. Two seconds more than MAX_GAP_S apart start a new window. */
    static List<Window> windows(long[] ts, int[] b82, boolean[] ok, int n) {
        List<Window> out = new ArrayList<>();
        Window cur = null;
        int[] vals = new int[600];
        int nv = 0;
        long lastTs = 0;
        for (int i = 0; i < n; i++) {
            long t = ts[i];
            if (cur != null && t - lastTs > MAX_GAP_S) { close(cur, vals, nv, out); cur = null; nv = 0; }
            if (cur == null) { cur = new Window(); cur.start = t; }
            cur.end = t; cur.seconds++;
            int b = b82[i];
            int sec = (int) (t - cur.start);
            if (b >= LO && b <= HI && ok[i] && sec >= SKIP_START_S) { if (nv < vals.length) vals[nv++] = b; cur.valid++; }
            else if (b >= LO && b <= 100) cur.rejected++;
            else if (b != 0) cur.flagSeconds++;
            lastTs = t;
        }
        if (cur != null) close(cur, vals, nv, out);
        return out;
    }

    private static void close(Window w, int[] vals, int nv, List<Window> out) {
        if (nv > 0) {
            int[] v = Arrays.copyOf(vals, nv);
            Arrays.sort(v);
            w.min = v[0]; w.max = v[nv - 1];
            w.median = nv % 2 == 1 ? v[nv / 2] : (int) Math.round(0.5 * (v[nv / 2 - 1] + v[nv / 2]));
        }
        out.add(w);
    }

    /** Summary over windows that have at least {@link #MIN_VALID_SECONDS} valid seconds. */
    static Summary summarize(List<Window> ws) {
        Summary s = new Summary();
        s.windows = ws.size();
        List<Integer> med = new ArrayList<>();
        for (Window w : ws) {
            if (w.valid < MIN_VALID_SECONDS || w.median < 0) continue;
            s.validWindows++;
            s.windowSeconds += (int) (w.end - w.start + 1); s.countedSeconds += w.valid;
            med.add(w.median);
            if (s.first == 0 || w.start < s.first) s.first = w.start;
            if (w.end > s.last) s.last = w.end;
            if (w.median < 94) s.below94++;
            if (w.median < 90) s.below90++;
        }
        if (!med.isEmpty()) {
            Collections.sort(med);
            int n = med.size();
            s.median = n % 2 == 1 ? med.get(n / 2) : (int) Math.round(0.5 * (med.get(n / 2 - 1) + med.get(n / 2)));
            s.min = med.get(0); s.max = med.get(n - 1);
        }
        return s;
    }

    private static String hm(long unix) {
        return new SimpleDateFormat("HH:mm", Locale.UK).format(new Date(unix * 1000L));
    }

    /** 0.122.0: 'windows below 94 %' as '2 of 21', plus the share of the night all the windows cover when the night is known (they sample about 30 s every 20 minutes). */
    static String belowText(Summary s, int below) {
        if (s == null || s.validWindows == 0) return "\u2014";
        return below + " of " + s.validWindows + (s.nightSeconds > 0 ? String.format(Locale.UK, " (the windows cover %s of the night)", sharePct(s)) : "");
    }

    /** 0.122.0: the share of the night the counted windows cover, '2.6 %' ('' without a night). */
    static String sharePct(Summary s) {
        if (s == null || s.nightSeconds <= 0) return "";
        double p = 100.0 * s.windowSeconds / s.nightSeconds;
        return String.format(Locale.UK, p < 10 ? "%.1f %%" : "%.0f %%", p);
    }

    /** One plain line for the summaries. */
    static String describe(Summary s) {
        if (s.validWindows == 0) return "SpO2 (strap estimate): no sleep measurement windows yet";
        return String.format(Locale.UK, "SpO2 (strap estimate, not calibrated): %d windows %s-%s, median %d%%, window range %d-%d%%, windows below 94%%: %s",
                s.validWindows, hm(s.first), hm(s.last), s.median, s.min, s.max, belowText(s, s.below94));
    }
}
