package com.noop.mgecg;

// FILE VERSION 0.132.0 (12 Dec 2026): NEW. Pure Java (no Android). The newest per-second records (R18) as they arrive in a history pull, kept in memory for the live
//   heart-rate screen (movement band, skin temperature, arm angle, steps, battery cell temperature). Fed by FrameMonitor.note for every type-47 notification; nothing is
//   stored, sent or changed: the same frames still reach the history file and the day database exactly as before.

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** In-memory copy of the newest R18 records seen in history notifications (at most 600, at most 10 minutes behind the newest). */
final class LiveSecs {
    private LiveSecs() {}

    static final int CAP = 600;
    static final long SPAN_S = 600L;

    /** One per-second record, decoded with R18Codec's offsets (decode log rev21 section 6, ledger part 2). */
    static final class Sec {
        long ts;              // strap unix seconds (R18 u32 @15)
        long arrivedMs;       // phone time the notification came in
        double accelG;        // f32 @41: largest step in acceleration within the second (g)
        double gx, gy, gz;    // f32 @45 / 49 / 53: gravity vector (g)
        int steps;            // u16 @57: the strap's step counter
        int activity;         // u8 @63: 0 none, 1 walk, 2 run
        double skinC;         // i16 @73 / 100, NaN when the strap marks it unavailable (-5000)
        double cellC;         // i16 @69 / 10: battery cell temperature
        /** Tilt of the strap face from flat, degrees (0 = face up or down, 90 = on its side); NaN without a gravity vector. */
        double tiltDeg() {
            double n = Math.sqrt(gx * gx + gy * gy + gz * gz);
            if (!(n > 0.2) || n > 5.0) return Double.NaN;
            return Math.toDegrees(Math.acos(Math.min(1.0, Math.abs(gz) / n)));
        }
    }

    private static final Object LOCK = new Object();
    private static final TreeMap<Long, Sec> secs = new TreeMap<>();

    static void clear() { synchronized (LOCK) { secs.clear(); } }

    static Sec decode(byte[] f, long arrivedMs) {
        if (!R18Codec.isR18(f)) return null;
        Sec s = new Sec();
        s.ts = R18Codec.ts(f);
        s.arrivedMs = arrivedMs;
        s.accelG = R18Codec.f32(f, 41);
        s.gx = R18Codec.f32(f, 45); s.gy = R18Codec.f32(f, 49); s.gz = R18Codec.f32(f, 53);
        s.steps = R18Codec.steps(f);
        s.activity = R18Codec.u8(f, 63);
        s.skinC = R18Codec.skinOk(f) ? R18Codec.skinC(f) : Double.NaN;
        s.cellC = R18Codec.i16(f, 69) / 10.0;
        if (Double.isNaN(s.accelG) || Double.isInfinite(s.accelG) || s.accelG < 0 || s.accelG > 16) s.accelG = Double.NaN;
        return s;
    }

    /** Every CRC-valid R18 frame in one notification (or any byte run of whole frames) is kept. Never throws. */
    static void feed(final long nowMs, byte[] value) {
        try {
            if (value == null || value.length < 124) return;
            R18Codec.scan(value, new R18Codec.Visitor() {
                @Override public void frame(byte[] fr) {
                    Sec s = decode(fr, nowMs);
                    if (s == null || s.ts < 1700000000L || s.ts > nowMs / 1000L + 600L) return;
                    synchronized (LOCK) {
                        secs.put(s.ts, s);
                        long newest = secs.lastKey();
                        while (!secs.isEmpty() && (secs.size() > CAP || secs.firstKey() < newest - SPAN_S)) secs.pollFirstEntry();
                    }
                }
            });
        } catch (Throwable ignored) { }
    }

    /** The newest record, or null. */
    static Sec newest() { synchronized (LOCK) { Map.Entry<Long, Sec> e = secs.lastEntry(); return e == null ? null : e.getValue(); } }

    /** Records with strap time in [fromS, toS], oldest first. */
    static List<Sec> range(long fromS, long toS) {
        List<Sec> out = new ArrayList<>();
        synchronized (LOCK) { for (Sec s : secs.subMap(fromS, true, toS, true).values()) out.add(s); }
        return out;
    }

    /** Battery temperature zone by the strap's own rule (event 110 byte 4, A757; hysteresis left out): 0 normal, 1 cool (20.1 C or less), 2 hot (39.6 C or more). */
    static int cellZone(double c) { return Double.isNaN(c) ? 0 : c <= 20.1 ? 1 : c >= 39.6 ? 2 : 0; }
    static String cellZoneWord(double c) { int z = cellZone(c); return z == 1 ? "cool" : z == 2 ? "hot" : "normal"; }
}
