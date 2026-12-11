package com.noop.mgecg;

// FILE VERSION 0.129.1 (10 Dec 2026): comment only: R20 blocks 1 and 2 hold samples only while an SpO2 window runs (they were noted as never filled).

// FILE VERSION 0.109.0 (3 Dec 2026, X7; round 3 X7d): r21Samples(): an R21 frame holding 99 samples (byte 24, the 100th all zero) is read as 99, for the report's motion trace (EcgAux) only;
//   motion() (DayLog saving) stays exactly 0.108.2 (100 samples), as do the live LiveMotion / RingGuard.
/**
 * One-second summaries of the two records the strap banks beside the stored ECG: R21 (1244 B, wrist motion at 100 Hz) and
 * R20 (2140 B, optical deep buffer at 50 Hz). Pure Java. The full samples stay in the raw history files; these few numbers per
 * second are what the all-day database keeps so motion and pulse quality can be lined up with the ECG later.
 *
 * R21: from byte 28 int16 LE accelerometer x,y,z (100 samples each, 4096 counts per g); three header words; from byte 640 int16
 *      LE gyroscope x,y,z (100 each, 16.384 counts per degree/second). Checked 22 Oct 2026: |a| 1.0014 g on a still wrist.
 * R20: five blocks of 422 bytes from byte 26. Block byte 0 = samples in the block (25 in the first, partial record, otherwise 50);
 *      bytes 1-3 LED A (driver byte, current u16 in units of 0.01 mA); 4-6 LED B; slot A = samples at block+21 and slot B at
 *      block+221, 4-byte LE signed 24-bit. Blocks: 0 green (the pulse), 1 and 2 = the SpO2 pair (driver 3 at 127.5 mA, driver 2 at
 *      53 mA): they hold samples ONLY while an SpO2 window runs (0.129.1: 93 of 85,686 stored frames, 3 Dec 14:27-14:28 and 6 Nov 22:22,
 *      A741 / A742; zero in every other frame), 3 (LED current 0) and 4 ambient (dark reference).
 */
final class AuxSummary {
    private AuxSummary() {}

    static final int R20_LEN = 2140, R21_LEN = 1244;

    /** 0.109.0 (X7-5, D2 fix 12, A603.8 / K7): the samples an R21 frame really holds. Byte 24 is the sample count: 99 in the first live frames of a reading, whose 100th sample is all zero
     *  (OBSERVED LabD: byte 24 = 99 with the last sample zero in 94 of 3,457 frames, 100 with no zero sample in the other 3,363); the zero sample read as a 1 g jolt and marked a false
     *  "moving" second at 15-19 s in 109 of 110 readings. Used only when 1..99 AND every missing sample is zero on all three accelerometer axes, else 100 (a frame that does not fit keeps the 0.108 reading). */
    static int r21Samples(byte[] f) {
        if (f == null || f.length != R21_LEN) return 100;
        int ns = f[24] & 0xff;
        if (ns < 1 || ns >= 100) return 100;
        for (int k = ns; k < 100; k++) if (i16(f, 28 + 2 * k) != 0 || i16(f, 228 + 2 * k) != 0 || i16(f, 428 + 2 * k) != 0) return 100;
        return ns;
    }
    static final int[] R20_BLOCK = {26, 448, 870, 1292, 1714};

    static final class Motion { double accSdG, accMeanG, gyroDps; int n; }
    static final class Optical { double greenMa, greenDc, greenSd, ambientDc; int greenN; }

    private static int i16(byte[] f, int o) { return (short) ((f[o] & 0xff) | ((f[o + 1] & 0xff) << 8)); }
    private static int s24(byte[] f, int o) {
        int v = (f[o] & 0xff) | ((f[o + 1] & 0xff) << 8) | ((f[o + 2] & 0xff) << 16);
        return (v << 8) >> 8;
    }

    static Motion motion(byte[] f) {
        if (f == null || f.length != R21_LEN) return null;
        Motion m = new Motion();
        m.n = 100;
        double sum = 0, sum2 = 0, gs = 0;
        for (int k = 0; k < 100; k++) {
            double x = i16(f, 28 + 2 * k) / 4096.0, y = i16(f, 228 + 2 * k) / 4096.0, z = i16(f, 428 + 2 * k) / 4096.0;
            double a = Math.sqrt(x * x + y * y + z * z);
            sum += a; sum2 += a * a;
            double gx = i16(f, 640 + 2 * k), gy = i16(f, 840 + 2 * k), gz = i16(f, 1040 + 2 * k);
            gs += gx * gx + gy * gy + gz * gz;
        }
        m.accMeanG = sum / 100.0;
        m.accSdG = Math.sqrt(Math.max(0, sum2 / 100.0 - m.accMeanG * m.accMeanG));
        m.gyroDps = Math.sqrt(gs / 300.0) / 16.384;
        return m;
    }

    static Optical optical(byte[] f) {
        if (f == null || f.length != R20_LEN) return null;
        Optical o = new Optical();
        int b0 = R20_BLOCK[0];
        int n = f[b0] & 0xff;
        if (n > 50) n = 50;
        o.greenN = n;
        o.greenMa = ((f[b0 + 2] & 0xff) | ((f[b0 + 3] & 0xff) << 8)) * 0.01;
        if (n > 0) {
            double s = 0, s2 = 0;
            for (int k = 0; k < n; k++) { double v = s24(f, b0 + 21 + 4 * k); s += v; s2 += v * v; }
            o.greenDc = s / n;
            o.greenSd = Math.sqrt(Math.max(0, s2 / n - o.greenDc * o.greenDc));
        }
        int b4 = R20_BLOCK[4];
        int na = Math.min(50, f[b4] & 0xff);
        if (na > 0) { double s = 0; for (int k = 0; k < na; k++) s += s24(f, b4 + 21 + 4 * k); o.ambientDc = s / na; }
        return o;
    }
}
