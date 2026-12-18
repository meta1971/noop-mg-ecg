package com.noop.mgecg;

// FILE VERSION 0.145.0 (17 Dec 2026): (STILLDAY) NEW. ONE 'still, awake, pulse locked' test for a window of seconds, shared by the daytime HRV parts: stress v3's per-minute
//   beat intervals (StressV3.MinuteAgg keeps a minute's intervals, its HRV pairs and its breathing beats, only when the minute passes) and DayBreath's still windows (its rules
//   R1-R4 plus R5 below). Ame 17 Dec 19:47: "Do items 1-3 in the build" (item 1: daytime stress / HRV / breathing only from still windows, with how many still minutes each is
//   based on, and 'too few' instead of a number).
//   WHY (strap A, Nov-Dec, work days 07-17, agent analysis 17 Dec): beat intervals are present in 88 % of asleep seconds but in 7.4 % of awake seconds; awake seconds with
//   dyn_g < 0.01 g are 66 % usable with the pulse lock held in 89 %; walking seconds 0 %. Byte 22 (the strap's heart rate) is present every second but is HELD / smoothed while
//   the lock is lost and lags 7-9 s, so it cannot carry HRV.
//   RULES (DayBreath's, same limits; a missing record counts against the window):
//     R1 byte 63 (activity class) == 0 in >= STILL_SHARE (90 %) of the window's seconds (no walking);
//     R2 median dyn_g (f32 @41, over the records present) <= DYN_MAX_G (0.015 g);
//     R3 sleep state 0 or 1 (awake / still) in >= AWAKE_SHARE (80 %) of the seconds;
//     R4 wrist angle steady: every 10-s mean gravity vector within ANGLE_MAX_DEG (10 degrees) of the first one;
//     R5 (new) pulse lock held (byte 109 != 0x80 and byte 108 != 0x80) in >= LOCK_SHARE (80 %) of the seconds. OBSERVED: bytes 108 and 109 are 0x80 together in 599,122 of
//       599,122 seconds (strap A, week of 7 Dec 2026), so either byte gives the same test; 80 % = stress v3's 'pulse lock lost in 20 % of seconds or more' line (LOST_UNSURE_PCT).
//   Pure Java (no Android), nothing stored. Tested off the phone (Build145Test).
final class StillGate {
    private StillGate() {}

    static final double DYN_MAX_G = DayBreath.DYN_MAX_G, STILL_SHARE = DayBreath.STILL_SHARE, AWAKE_SHARE = DayBreath.AWAKE_SHARE, ANGLE_MAX_DEG = DayBreath.ANGLE_MAX_DEG;
    static final int ANGLE_BLOCK_S = DayBreath.ANGLE_BLOCK_S;
    static final double LOCK_SHARE = 0.80;
    /** Coverage words: the HRV part of stress needs this many still minutes today before it is said to be based on them; breathing (stress page) needs this many. */
    static final int HRV_MIN_STILL = 10, BR_MIN_STILL = 5;

    /** Pulse lock lost in this second: byte 109 (or byte 108) at its floor 0x80. */
    static boolean lockLost(byte[] f) { return R18Codec.u8(f, 109) == 0x80 || R18Codec.u8(f, 108) == 0x80; }

    /** Seconds needed out of len for a share (ceil, as DayBreath: 108 of 120 at 90 %). */
    static int need(double share, int len) { return (int) Math.ceil(share * len - 1e-9); }

    /** One window [start, start + len) of seconds; feed each second once (any order inside the window), then still(). Reusable (reset). */
    static final class Win {
        final int len; long start; int act0, awake, lock, nd; final float[] dyn; final double[][] blk; final int[] bc;
        Win(int len) { this.len = len; dyn = new float[2 * len]; int nb = Math.max(1, (len + ANGLE_BLOCK_S - 1) / ANGLE_BLOCK_S); blk = new double[nb][3]; bc = new int[nb]; }
        void reset(long start) { this.start = start; act0 = 0; awake = 0; lock = 0; nd = 0; for (int b = 0; b < bc.length; b++) { bc[b] = 0; blk[b][0] = blk[b][1] = blk[b][2] = 0; } }
        /** One second's fields: activity class (byte 63), sleep state, dyn_g (NaN = none), gravity x / y / z (g, NaN = none), lock lost. Seconds outside the window are ignored. */
        void add(long ts, int act63, int state, float dynG, float gx, float gy, float gz, boolean lost) {
            long k = ts - start; if (k < 0 || k >= len) return;
            if (act63 == 0) act0++;
            if (state == 0 || state == 1) awake++;
            if (!lost) lock++;
            if (fin(dynG) && nd < dyn.length) dyn[nd++] = dynG;
            int b = (int) (k / ANGLE_BLOCK_S);
            if (fin(gx) && fin(gy) && fin(gz) && b < bc.length) { blk[b][0] += gx; blk[b][1] += gy; blk[b][2] += gz; bc[b]++; }
        }
        /** One R18 record (124 B). */
        void add(byte[] f) {
            if (!R18Codec.isR18(f)) return;
            add(R18Codec.ts(f), R18Codec.u8(f, 63), R18Codec.state(f), R18Codec.f32(f, 41), R18Codec.f32(f, 45), R18Codec.f32(f, 49), R18Codec.f32(f, 53), lockLost(f));
        }
        boolean r1() { return act0 >= need(STILL_SHARE, len); }
        boolean r3() { return awake >= need(AWAKE_SHARE, len); }
        boolean r5() { return lock >= need(LOCK_SHARE, len); }
        boolean r2() { if (nd == 0) return false; float[] c = java.util.Arrays.copyOf(dyn, nd); java.util.Arrays.sort(c); double md = nd % 2 == 1 ? c[nd / 2] : 0.5 * (c[nd / 2 - 1] + c[nd / 2]); return md <= DYN_MAX_G; }
        boolean r4() {
            int f = -1;
            for (int b = 0; b < bc.length; b++) {
                if (bc[b] == 0) continue;
                if (f < 0) { f = b; continue; }
                if (DayBreath.angleDeg(blk[f][0], blk[f][1], blk[f][2], blk[b][0], blk[b][1], blk[b][2]) > ANGLE_MAX_DEG) return false;
            }
            return true;
        }
        /** R1-R5 all pass. */
        boolean still() { return r1() && r3() && r5() && r2() && r4(); }
    }

    private static boolean fin(double v) { return !Double.isNaN(v) && !Double.isInfinite(v); }

    /** 'based on N still minutes today' when n >= need, else 'too few still minutes today (N; needs M)'. */
    static String basedOn(int n, int need) {
        return n >= need ? "based on " + n + (n == 1 ? " still minute" : " still minutes") + " today" : "too few still minutes today (" + n + "; needs " + need + ")";
    }
}
