package com.noop.mgecg;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.zip.CRC32;

/** A synthetic ECG reading as strap R16 frames (1584 bytes: header from a REAL frame of the repository sample, 500 samples a second, fresh CRC-32). */
final class SynthEcg {
    private SynthEcg() {}

    /** seconds of ECG, a mean beat interval in ms with an AR(1) spread sd, polarity +1 / -1, noise sd in counts, unix start; amplitudes in counts (about 15,700 = 1 mV). */
    static List<byte[]> frames(long seed, int seconds, double meanRr, double rrSd, int polarity, double noiseSd, long startUnix, boolean irregular) throws Exception {
        Random r = new Random(seed);
        int n = seconds * 500;
        double[] x = new double[n];
        double t = 0.4, dev = 0;
        while (t < seconds - 0.5) {
            dev = 0.8 * dev + rrSd * Math.sqrt(1 - 0.64) * r.nextGaussian();
            double rr = irregular ? Math.max(350, Math.min(1700, 780 * Math.exp(0.28 * r.nextGaussian()))) : meanRr + dev;
            beat(x, t, polarity);
            t += rr / 1000.0;
        }
        for (int i = 0; i < n; i++) x[i] += noiseSd * r.nextGaussian() + 400 * Math.sin(2 * Math.PI * 0.25 * i / 500.0);
        List<byte[]> tmpl = EcgBeatsTest.frames("LIVE");
        List<byte[]> out = new ArrayList<>();
        for (int s = 0; s < seconds; s++) {
            byte[] f = tmpl.get(s % tmpl.size()).clone();
            long unix = startUnix + s;
            for (int b = 0; b < 4; b++) f[15 + b] = (byte) (unix >>> (8 * b));
            long seq = 100000L + s;                                    // the record counter (u32 at 11) steps by 1 a second
            for (int b = 0; b < 4; b++) f[11 + b] = (byte) (seq >>> (8 * b));
            for (int k = 0; k < 500; k++) {
                int raw = (int) Math.round(x[s * 500 + k]) & 0x3FFFF;
                int o = 34 + 3 * k;
                f[o] = (byte) (0x80 | ((raw >>> 16) & 3)); f[o + 1] = (byte) ((raw >>> 8) & 0xff); f[o + 2] = (byte) (raw & 0xff);
            }
            f[21] = 3;
            CRC32 c = new CRC32(); c.update(f, 8, f.length - 12);
            long v = c.getValue();
            for (int b = 0; b < 4; b++) f[f.length - 4 + b] = (byte) (v >>> (8 * b));
            out.add(f);
        }
        return out;
    }

    static void gauss(double[] x, double centre, double amp, double sdSec) {
        int from = (int) Math.max(0, Math.floor((centre - 4 * sdSec) * 500)), to = (int) Math.min(x.length - 1, Math.ceil((centre + 4 * sdSec) * 500));
        for (int i = from; i <= to; i++) { double d = (i / 500.0 - centre) / sdSec; x[i] += amp * Math.exp(-0.5 * d * d); }
    }

    /** P, Q, R, S, T of one beat with the R wave at time t (s); polarity -1 turns the whole beat over. */
    static void beat(double[] x, double t, int pol) {
        double R = 15000.0 * pol;
        gauss(x, t - 0.16, 0.12 * R, 0.022);
        gauss(x, t - 0.022, -0.10 * R, 0.008);
        gauss(x, t, R, 0.011);
        gauss(x, t + 0.024, -0.18 * R, 0.010);
        gauss(x, t + 0.26, 0.28 * R, 0.045);
    }
}
