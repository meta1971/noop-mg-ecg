package com.noop.mgecg;

// FILE VERSION 0.151.0 (23 Dec 2026): (MGLAB) NEW. A public recording as the strap would send it, in memory only. Pure Java.

import java.util.*;

/** Any sampling rate to 500 a second (polyphase, Kaiser 5) and on to the strap's R16 frames, so the app's own analyser reads a public recording exactly as it reads the strap. */
final class MglFrames {
    private MglFrames() { }
    static double[] to500(double[] x, int fs) {
        if (fs == 500) return x.clone();
        int g = gcd(500, fs), up = 500 / g, dn = fs / g, q = Math.max(up, dn), half = 10 * q; double[] h = new double[2 * half + 1]; double s = 0;
        for (int i = 0; i < h.length; i++) { double t = (i - half) / (double) q, u = (i - half) / (double) half; h[i] = (i == half ? 1 : Math.sin(Math.PI * t) / (Math.PI * t)) * i0(5 * Math.sqrt(1 - u * u)); s += h[i]; }
        int n = (int) (((long) x.length * up + dn - 1) / dn); double[] y = new double[n];
        for (int i = 0; i < n; i++) { long c = (long) i * dn; double v = 0; int a = (int) Math.max(0, (c - half + up - 1) / up), b = (int) Math.min(x.length - 1, (c + half) / up); for (int k = a; k <= b; k++) v += x[k] * h[(int) (c - (long) k * up) + half]; y[i] = v * up / s; }
        return y;
    }
    private static int gcd(int a, int b) { return b == 0 ? a : gcd(b, a % b); }
    private static double i0(double x) { double s = 1, t = 1; for (int k = 1; k < 40; k++) { t *= (x / (2 * k)) * (x / (2 * k)); s += t; } return s; }

    static List<byte[]> frames(double[] uv500) {
        List<byte[]> out = new ArrayList<>(); double lsb = ScaleSetting.uv(); long t0 = 1700000000L;      // the same scale goes in and comes out, so the setting changes nothing but rounding
        for (int s = 0; s + 1 <= uv500.length / 500; s++) {
            byte[] f = new byte[1584]; f[0] = (byte) 0xAA; f[1] = 1; f[8] = 47; f[9] = 16; le(f, 11, 100000 + s); le(f, 15, t0 + s); f[21] = 3; f[32] = (byte) 0xF4; f[33] = 1;
            for (int k = 0; k < 500; k++) { long v = Math.round(uv500[s * 500 + k] / lsb); int raw = (int) Math.max(-126976, Math.min(126976, v)) & 0x3FFFF, o = 34 + 3 * k; f[o] = (byte) (0x80 | raw >>> 16 & 3); f[o + 1] = (byte) (raw >>> 8); f[o + 2] = (byte) raw; }
            out.add(f);
        }
        return out;
    }
    private static void le(byte[] f, int o, long v) { for (int i = 0; i < 4; i++) f[o + i] = (byte) (v >>> 8 * i); }
}
