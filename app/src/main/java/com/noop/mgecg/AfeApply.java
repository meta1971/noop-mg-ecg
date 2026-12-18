package com.noop.mgecg;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

// FILE VERSION 0.144.0 (17 Dec 2026): (AFEAPPLY) NEW. Did the strap's sensor chip use the optical settings the strap asked for? (agent deepdecode, 17 Dec, spec S1.)
//   Pure Java (no Android), DISPLAY ONLY: nothing is stored, sent or exported. EcgAux.attach0 calls check() on each analysed reading's stored records (R20 optical + R18) and
//   keeps the newest result in memory (note / newest); the Strap data page shows it as the row 'Optical settings applied'. It needs no strap console (AfeHealth reads the
//   console's 'AFE settings don't match' lines; this reads the records themselves).
//   Join: R20 frame (2,140 B, byte 9 = 20) and R18 record (124 B, byte 9 = 18) on the record index (u32 LE @11; not the time: RTC sets).
//   Requested (R18 gain word, bytes 75-76): green LED step = byte 76 & 0x0F, current by LED_STEP_CURRENT (x 0.01 mA: 5 9.00 .. 11 33.50); photodiode offsets A = (byte 75 >> 4) & 3,
//   B = (byte 75 >> 6) & 3 (8 uA a step). Applied (R20): green current u16 LE @28 (x 0.01 mA), offsets u16 LE @38 (A) and @45 (B) in 0.01 uA (800 = one 8-uA step).
//   A frame is BAD when the step has no current in the table or the applied current or either offset differs from the requested ones, AND the same test against the previous
//   second's R18 (record index - 1) fails too (skipped when that record is absent): the chip may apply a change one second late.
//   A reading is NOT_APPLYING when 3 or more joined frames in a row are bad. GREEN_OFF: R20 byte 26 (green samples) = 0 while the other blocks sampled (bytes 1292, 1714 > 0) =
//   the step-12 request (dark / ambient-only frames; one evening, 24 Oct).
//   OBSERVED on the 17 Dec data pack (83,288 R20 frames with an R18 twin, 628 readings): 602 readings 0 bad frames, 4 with 1-2 isolated frames, 22 with every frame bad
//   (A 24 Oct 4, 5 Dec 13, 6 Dec 5; last 6 Dec 13:46); B and C none. So by the records the fault is NOT continuous since 5 Dec.

final class AfeApply {
    private AfeApply() {}

    static final int R20_LEN = 2140, R18_LEN = 124;
    /** Green LED step -> current in 0.01 mA (R18 byte 76 low nibble); steps outside the table have no known current. */
    static final int[] LED_STEP = { 5, 6, 7, 8, 9, 10, 11 };
    static final int[] LED_STEP_CURRENT = { 900, 1150, 1400, 1750, 2200, 2750, 3350 };
    static final int OFFSET_UNIT = 800;      // 0.01 uA: one 8-uA offset step
    static final int RUN_FLAG = 3, MIN_FRAMES = 3;

    static final int NOT_ENOUGH = 0, OK = 1, NOT_APPLYING = 2;

    static final class Result {
        int verdict = NOT_ENOUGH;
        int n, bad, longestRun, greenOff;
        /** Newest bad frame (else newest joined frame): requested / applied green current (0.01 mA; -1 = no table value) and offsets (steps; applied -1 = not a whole step). */
        int reqI = -1, appI = -1, reqOA = -1, appOA = -1, reqOB = -1, appOB = -1;
        long newestTs;

        /** "green 11.5 / 33.5 mA, offset A 2/0, B 1/1" (requested / applied). */
        String pair() {
            return String.format(Locale.UK, "green %s / %s mA, offset A %s/%s, B %s/%s", ma(reqI), ma(appI), st(reqOA), st(appOA), st(reqOB), st(appOB));
        }
        private static String ma(int v) { return v < 0 ? "?" : String.format(Locale.UK, "%.1f", v / 100.0); }
        private static String st(int v) { return v < 0 ? "?" : String.valueOf(v); }
    }

    static int ledCurrent(int step) { for (int i = 0; i < LED_STEP.length; i++) if (LED_STEP[i] == step) return LED_STEP_CURRENT[i]; return -1; }

    static long u32(byte[] f, int o) { return (f[o] & 0xFFL) | ((f[o + 1] & 0xFFL) << 8) | ((f[o + 2] & 0xFFL) << 16) | ((f[o + 3] & 0xFFL) << 24); }
    static int u16(byte[] f, int o) { return (f[o] & 0xFF) | ((f[o + 1] & 0xFF) << 8); }

    static boolean isR20(byte[] f) { return f != null && f.length == R20_LEN && (f[9] & 0xFF) == 20; }
    static boolean isR18(byte[] f) { return f != null && f.length == R18_LEN && (f[9] & 0xFF) == 18; }

    /** The frame's applied settings match what this R18 record asked for. */
    static boolean matches(byte[] r20, byte[] r18) {
        int req = ledCurrent(r18[76] & 0x0F);
        if (req < 0 || u16(r20, 28) != req) return false;
        return u16(r20, 38) == ((r18[75] >> 4) & 3) * OFFSET_UNIT && u16(r20, 45) == ((r18[75] >> 6) & 3) * OFFSET_UNIT;
    }

    static boolean greenOff(byte[] r20) { return (r20[26] & 0xFF) == 0 && (r20[1292] & 0xFF) > 0 && (r20[1714] & 0xFF) > 0; }

    /** One reading's records (any order; other layouts ignored). Never throws on odd input (an empty or short list gives NOT_ENOUGH). */
    static Result check(List<byte[]> recs) {
        Result r = new Result();
        if (recs == null) return r;
        Map<Long, byte[]> r18 = new HashMap<>();
        java.util.TreeMap<Long, byte[]> r20 = new java.util.TreeMap<>();
        for (byte[] f : recs) {
            if (isR18(f)) r18.put(u32(f, 11), f);
            else if (isR20(f)) r20.put(u32(f, 11), f);
        }
        int run = 0; byte[] shownF = null, shownR = null;
        for (Map.Entry<Long, byte[]> e : r20.entrySet()) {
            byte[] f = e.getValue(), q = r18.get(e.getKey());
            if (greenOff(f)) r.greenOff++;
            if (q == null) continue;
            r.n++;
            byte[] p = r18.get(e.getKey() - 1);
            boolean bad = !matches(f, q) && (p == null || !matches(f, p));
            if (bad) { r.bad++; run++; r.longestRun = Math.max(r.longestRun, run); shownF = f; shownR = q; } else run = 0;
            if (!bad && r.bad == 0) { shownF = f; shownR = q; }
            r.newestTs = Math.max(r.newestTs, u32(f, 15));
        }
        if (shownF != null) {
            r.reqI = ledCurrent(shownR[76] & 0x0F); r.appI = u16(shownF, 28);
            r.reqOA = (shownR[75] >> 4) & 3; r.reqOB = (shownR[75] >> 6) & 3;
            int a = u16(shownF, 38), b = u16(shownF, 45);
            r.appOA = a % OFFSET_UNIT == 0 ? a / OFFSET_UNIT : -1; r.appOB = b % OFFSET_UNIT == 0 ? b / OFFSET_UNIT : -1;
        }
        r.verdict = r.n < MIN_FRAMES ? NOT_ENOUGH : r.longestRun >= RUN_FLAG ? NOT_APPLYING : OK;
        return r;
    }

    // ---- the newest reading's result, in memory only (this app process; nothing stored)
    private static volatile Result newest; private static volatile long newestStart;

    static void note(long readingStartUnix, Result r) { if (r != null && r.n > 0) { newest = r; newestStart = readingStartUnix; } }
    static void clearNewest() { newest = null; newestStart = 0; }

    /** Strap data row value: "yes" / "NO" / "not enough frames" / "not checked yet". */
    static String rowValue() { return rowValue(newest); }
    static String rowValue(Result r) {
        if (r == null) return "not checked yet";
        return r.verdict == NOT_APPLYING ? "NO" : r.verdict == OK ? "yes" : "not enough frames";
    }
    /** Strap data row note (plain words). */
    static String rowNote() { return rowNote(newest, newestStart); }
    static String rowNote(Result r, long startUnix) {
        String what = "Whether the strap's sensor chip used the optical settings the strap asked for (green LED current and the two photodiode offsets), from a reading's own records.";
        if (r == null) return what + " Checked on each ECG reading analysed while the app runs (nothing is stored); no reading analysed since the app started.";
        String when = startUnix > 0 ? new java.text.SimpleDateFormat("d MMM HH:mm", Locale.UK).format(new java.util.Date(startUnix * 1000L)) : "?";
        StringBuilder b = new StringBuilder(what).append(" Newest reading ").append(when).append(": ");
        if (r.verdict == NOT_ENOUGH) b.append("only ").append(r.n).append(" s of optical records to check.");
        else b.append(r.bad).append(" of ").append(r.n).append(" s did not match").append(r.bad > 0 ? " (longest run " + r.longestRun + " s)" : "").append("; ").append(r.pair()).append(" (asked / used).");
        if (r.verdict == NOT_APPLYING) b.append(" The chip kept other settings than the strap asked for, " + RUN_FLAG + " s or more in a row.");
        if (r.greenOff > 0) b.append(" Green LED off in ").append(r.greenOff).append(" s (a dark, ambient-only request).");
        return b.toString();
    }
}
