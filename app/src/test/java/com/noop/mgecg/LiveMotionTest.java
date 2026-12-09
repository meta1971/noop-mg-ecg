package com.noop.mgecg;

/** LiveMotion.feed on built R21 frames: a still frame, a frame with an EMPTY slot (the 8 Dec 21:12 L1 fault: it read as a 1 g drop and a moving second), real motion, and a short frame. */
public final class LiveMotionTest {
    private LiveMotionTest() {}

    static void put(byte[] f, int o, int v) { f[o] = (byte) v; f[o + 1] = (byte) (v >> 8); }

    /** 100 samples of gravity (gx, gy, gz in g) with a little noise; empty = slots set to all zero; jumpAt >= 0: from that slot on the x axis is +0.3 g. */
    static byte[] frame(double gx, double gy, double gz, int[] empty, int jumpAt, int validFrom) {
        byte[] f = new byte[1244];
        for (int k = 0; k < 100; k++) {
            double n = ((k * 7919) % 13 - 6) * 0.0002;
            double x = gx + n + (jumpAt >= 0 && k >= jumpAt ? 0.3 : 0), y = gy - n, z = gz + n;
            put(f, 28 + 2 * k, (int) Math.round(x * 4096)); put(f, 228 + 2 * k, (int) Math.round(y * 4096)); put(f, 428 + 2 * k, (int) Math.round(z * 4096));
            put(f, 640 + 2 * k, (int) Math.round(((k % 5) - 2) * 0.4 * 16.384)); put(f, 840 + 2 * k, (int) Math.round(0.3 * 16.384)); put(f, 1040 + 2 * k, (int) Math.round(-0.2 * 16.384));
            if (k < validFrom) { for (int o : new int[] { 28, 228, 428, 640, 840, 1040 }) put(f, o + 2 * k, 0); }
        }
        if (empty != null) for (int k : empty) for (int o : new int[] { 28, 228, 428, 640, 840, 1040 }) put(f, o + 2 * k, 0);
        return f;
    }

    public static void main(String[] a) {
        T.suite("LiveMotionTest");
        long now = 1_000_000L;
        LiveMotion.reset();
        T.ok("a still frame is decoded", LiveMotion.feed(frame(0.2, 0.17, 0.96, null, -1, 0), now));
        T.ok("a still frame is not moving", !LiveMotion.moving());
        double[] g = LiveMotion.gravity(now);
        T.ok("gravity is returned", g != null);
        T.near("gravity x", 0.2, g[0], 0.002); T.near("gravity y", 0.17, g[1], 0.002); T.near("gravity z", 0.96, g[2], 0.002);
        T.ok("step of a still frame is small", g[3] < 0.01);

        LiveMotion.reset();
        T.ok("a frame with the last slot empty is decoded", LiveMotion.feed(frame(0.2, 0.17, 0.96, new int[] { 99 }, -1, 0), now));
        T.ok("an empty last slot is NOT motion", !LiveMotion.moving());
        double[] g2 = LiveMotion.gravity(now);
        T.near("gravity x is not pulled down by the empty slot", 0.2, g2[0], 0.002); T.near("gravity z is not pulled down by the empty slot", 0.96, g2[2], 0.002);
        T.ok("the empty slot gives no 1 g step (was 1.0 in 0.123.0)", g2[3] < 0.01);
        T.eq("frame counted", 1, LiveMotion.frames()); T.eq("no moving second counted", 0, LiveMotion.movingSeconds());

        LiveMotion.reset();
        T.ok("two empty slots in the middle are decoded", LiveMotion.feed(frame(0.2, 0.17, 0.96, new int[] { 40, 41 }, -1, 0), now));
        T.ok("empty slots in the middle are not motion", !LiveMotion.moving()); T.ok("and give no step", LiveMotion.gravity(now)[3] < 0.01);

        LiveMotion.reset();
        T.ok("real motion is decoded", LiveMotion.feed(frame(0.2, 0.17, 0.96, null, 50, 0), now));
        T.ok("a 0.3 g jump IS motion", LiveMotion.moving());
        T.ok("and gives a step above 0.05 g (|a| moves from 0.995 to 1.096)", LiveMotion.gravity(now)[3] > 0.05);
        LiveMotion.reset();
        T.ok("motion with an empty last slot is decoded", LiveMotion.feed(frame(0.2, 0.17, 0.96, new int[] { 99 }, 50, 0), now));
        T.ok("motion with an empty last slot is still motion", LiveMotion.moving());

        LiveMotion.reset();
        T.ok("a frame with under 50 samples is ignored", !LiveMotion.feed(frame(0.2, 0.17, 0.96, null, -1, 51), now));
        T.eq("an ignored frame is not counted", 0, LiveMotion.frames());
        LiveMotion.reset();
        T.ok("a frame with exactly 50 samples is used", LiveMotion.feed(frame(0.2, 0.17, 0.96, null, -1, 50), now));
        T.ok("a wrong length is refused", !LiveMotion.feed(new byte[1000], now)); T.ok("null is refused", !LiveMotion.feed(null, now));
        LiveMotion.reset();
        T.ok("an all-zero frame is not a gravity vector", !LiveMotion.feed(new byte[1244], now));
        System.exit(T.done());
    }
}
