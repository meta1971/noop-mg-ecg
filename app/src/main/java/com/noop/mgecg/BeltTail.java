package com.noop.mgecg;

// FILE VERSION 0.155.0 (25 Dec 2026): (BELTLIVE) NEW. Reads one of the H10 recorder's growing csv files (h10_ecg_ or h10_acc_) from where it stopped last time and gives the rows to BeltLive as the frames they came
//   in. The recorder writes and flushes a whole frame at once; a frame seen half written waits for its other half, and a cut last line is never used. Pure Java, read only.

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;

final class BeltTail {
    final File f; final boolean acc; long pos; long lastPhone;
    /** Set by the caller when the recorder has done with this file: its last frame is taken as it is. */
    boolean ended; private int full; private long held = -1;
    private final byte[] buf = new byte[1 << 17];
    private final int[] v = new int[3 * 600]; private int n; private long ph, ns;
    BeltTail(File f, boolean acc) { this.f = f; this.acc = acc; }

    /** Reads at most one buffer (128 KB, some 30 s of ECG). True when more is waiting. from = rows with an older phone_ms are left out. */
    boolean pump(BeltLive g, long from) throws IOException {
        long len = f.length(); if (len <= pos) return false;
        RandomAccessFile r = new RandomAccessFile(f, "r"); int k;
        try { r.seek(pos); k = r.read(buf, 0, (int) Math.min(buf.length, len - pos)); } finally { r.close(); }
        if (k <= 0) return false; int end = k; while (end > 0 && buf[end - 1] != '\n') end--;
        if (end == 0) { if (k == buf.length) pos += k; return k == buf.length; }      // no line in 128 KB: not a file of ours, stepped over
        boolean more = pos + k < len; int w = acc ? 5 : 3, a = 0; if (more) { a = end; end = cutFrame(end, w); if (end == 0) end = a; a = 0; }      // a frame is never cut in two
        else if (!ended && len != held) {      // only half of the newest frame may be written yet: it waits until it is as long as the others, or until the next look finds nothing more
            int g0 = cutFrame(end, w), c = 0; for (int i = g0; i < end; i++) if (buf[i] == '\n') c++; if (full == 0 || c % full != 0) { held = len; end = g0; if (end == 0) return false; }
        }
        long[] c = new long[5];
        while (a < end) {
            int z = a; while (buf[z] != '\n') z++;
            if (row(a, z, c, w) && c[0] >= from) {
                double st = c[1] - ns; if (n > 0 && (c[0] != ph || n >= 600 || !(st > 0 && st < (acc ? 60e6 : 7.7e6 + 20000)) || !acc && Math.abs(st - 1e9 / 130) > 20000)) give(g);
                ph = c[0]; ns = c[1]; if (acc) { v[3 * n] = (int) c[2]; v[3 * n + 1] = (int) c[3]; v[3 * n + 2] = (int) c[4]; } else v[n] = (int) c[2]; n++;
            }
            a = z + 1;
        }
        give(g); pos += end; return more;
    }
    /** The start of the last group of rows with one phone_ms in the buffer (0 when there is only one group). */
    private int cutFrame(int end, int w) { int z = end, a = lineStart(z); String p = first(a); while (a > 0) { int b = lineStart(a); if (!first(b).equals(p)) return a; a = b; } return 0; }
    private int lineStart(int z) { int i = z - 2; while (i >= 0 && buf[i] != '\n') i--; return i + 1; }
    private String first(int a) { int z = a; while (z < buf.length && buf[z] != ',' && buf[z] != '\n') z++; return new String(buf, a, z - a, java.nio.charset.StandardCharsets.US_ASCII); }

    private boolean row(int a, int z, long[] c, int w) {
        int k = 0, d = 0; long x = 0; boolean neg = false;
        for (int i = a; i <= z; i++) {
            int ch = i == z ? ',' : buf[i];
            if (ch >= '0' && ch <= '9') { x = x * 10 + ch - '0'; if (++d > 19) return false; }
            else if (ch == ',') { if (d == 0 || k >= w) return false; c[k++] = neg ? -x : x; x = 0; d = 0; neg = false; }
            else if (ch == '-' && d == 0 && !neg) neg = true; else if (ch == '\r' && i == z - 1) continue; else return false;
        }
        if (k != w) return false; for (int i = 2; i < w; i++) if (Math.abs(c[i]) > 1000000) return false; return true;
    }
    private void give(BeltLive g) { if (n == 0) return; full = Math.max(full, n); int[] o = java.util.Arrays.copyOf(v, acc ? 3 * n : n); if (acc) g.acc(ph, ns, o, n); else g.frame(ph, ns, o, n); lastPhone = ph; n = 0; }
}
