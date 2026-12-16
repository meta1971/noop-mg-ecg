package com.noop.mgecg;
// FILE VERSION 0.141.0 (15 Dec 2026): NEW. BreathEst's 0.141.0 EST2 methods (the B164 benchmark winners, exact ports of bench/scripts/blib.py, nb167.py f2peak / hmed).
// Pins: 32 seeded short windows (60 / 120 s; specF2, AR pole, count-adv, fusionB) and 12 seeded night windows (opticalWindowF2) to 1e-9 against values the Python
// computed on the same inputs (blib.py loaded by path; nb165 rrwin + nb167 f2peak); scipy's Butterworth sections bit for bit; numpy's pairwise sum and percentile;
// planted rates recovered (6-27 a minute, live 60 s and day 120 s; the night f^2 down to 6 a minute, which the app band cannot see); every gate at its edge (fusion spread 2,
// ratio 8, radius 0.9, CV 0.25, the 6-s gap, the 0.4 x W beat count, the 30-s hold, 3 windows a night); nulls; roots of known polynomials; the night pipeline shares
// spectral()'s numbers bit for bit. Off-phone equivalence on synthetic, PhysioNet and his own nights: est2_report.md (harness est2_harness/).

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** BreathEst EST2 methods against pinned Python values and planted signals. Pure, synthetic, fixed seeds. */
public final class BreathEst2Test {
    private BreathEst2Test() {}

    // ------------------------------------------------------------------ seeded inputs (also read by the off-phone harness, which computed the pins from them)
    static final int NPIN = 32, NNIGHT = 12;
    static final long N0 = 1797000000L;

    /** Pinned short window i: beats {t (s), rr (ms)} from 0 to 420 s (physical times; whole-ms R-R for odd i; missed beats; a hole before the end for i % 5 == 3). */
    static double[][] pinBeats(int i) {
        Random r = new Random(164100L + i);
        double hr = 42 + 70 * r.nextDouble(), rate = i % 8 == 0 ? 6.0 : i % 8 == 1 ? 27.0 : 5 + 25 * r.nextDouble();
        double amp = 0.005 + 0.07 * r.nextDouble(), may = 0.03 * r.nextDouble(), fm = 0.07 + 0.05 * r.nextDouble(), noise = 0.025 * r.nextDouble();
        double ph = 2 * Math.PI * r.nextDouble(), mean = 60.0 / hr, T = r.nextDouble(), end = pinEnd(i);
        List<Double> bt = new ArrayList<>();
        bt.add(T);
        while (T < 420) {
            double v = mean + amp * StrictMath.sin(2 * Math.PI * rate / 60 * T + ph) + may * StrictMath.sin(2 * Math.PI * fm * T) + noise * r.nextGaussian();
            T += Math.max(0.33, Math.min(2.0, v));
            if (r.nextDouble() < 0.02) continue;                                        // a missed beat: the next interval spans two
            if (i % 5 == 3 && T > end - 40 && T < end - 32) continue;                     // an 8-s hole: no window
            bt.add(T);
        }
        double[] t = new double[bt.size() - 1], rr = new double[bt.size() - 1];
        for (int k = 1; k < bt.size(); k++) { t[k - 1] = bt.get(k); double d = (bt.get(k) - bt.get(k - 1)) * 1000; rr[k - 1] = i % 2 == 1 ? Math.rint(d) : d; }
        return new double[][] {t, rr};
    }
    static double pinEnd(int i) { return 330 + 10 * (i % 7) + (i % 4 == 1 ? 0.375 : 0); }
    static int pinW(int i) { return i < NPIN / 2 ? 60 : 120; }

    /** Pinned night window i: RAW strap-like beats {second + w x 0.01, whole ms} from W - 40 to W + 340 (W = N0 + 300 i), 30 % of seconds dropped; no breathing for
     *  i % 6 == 3, a 25-s hole for i % 6 == 4; the heart rate passed (40-46 for i % 4 == 2, NaN = window mean for i % 6 == 5). */
    static double[][] pinNight(int i) {
        Random r = new Random(167100L + i);
        long W = N0 + 300L * i;
        double hr = i % 4 == 2 ? 40 + 6 * r.nextDouble() : 50 + 50 * r.nextDouble(), rate = i % 4 == 0 ? 6.0 : i % 4 == 1 ? 25.0 : 7 + 14 * r.nextDouble();
        double amp = 10 + 60 * r.nextDouble(), noise = 20 * r.nextDouble(), may = 30 * r.nextDouble(), ph = 2 * Math.PI * r.nextDouble(), T = W - 40 + r.nextDouble();
        if (i % 6 == 3) { amp = 1; noise = 40; may = 0; }                                // no breathing in the beats: not clear
        List<double[]> phys = new ArrayList<>();
        while (T < W + 340) {
            double v = 60000.0 / hr + amp * StrictMath.sin(2 * Math.PI * rate / 60 * T + ph) + may * StrictMath.sin(2 * Math.PI * 0.09 * T) + noise * r.nextGaussian();
            v = Math.max(320, Math.min(1950, v)); T += v / 1000;
            if (r.nextDouble() < 0.03) v *= 1.6;
            phys.add(new double[] {T, v});
        }
        List<double[]> out = new ArrayList<>();
        for (int a = 0; a < phys.size(); ) {
            long sec = (long) Math.floor(phys.get(a)[0]); int b = a;
            while (b < phys.size() && (long) Math.floor(phys.get(b)[0]) == sec) b++;
            boolean hole = i % 6 == 4 && sec > W + 100 && sec < W + 125;                  // a 25-s hole: no window
            if (r.nextDouble() >= 0.3 && !hole) for (int w = 0; w < Math.min(4, b - a); w++) out.add(new double[] {sec + w * 0.01, Math.rint(phys.get(a + w)[1])});
            a = b;
        }
        double[] t = new double[out.size()], rr = new double[out.size()];
        for (int k = 0; k < t.length; k++) { t[k] = out.get(k)[0]; rr[k] = out.get(k)[1]; }
        return new double[][] {t, rr, {i % 6 == 5 ? Double.NaN : hr, W}};
    }

    // ------------------------------------------------------------------ pins (python3 -I est2_harness/pins.py; blib.py / nb167.py on exactly these inputs)
    /** {valid, specF2 rate, ratio, edge, AR rate, radius, count rate, n, CV, fusion median, fusion valid} per pinned short window. */
    static final double[][] PIN = {
        {1.0, 6.138948218985513, 622.8049989339492, 0.0, 22.194718925881922, 0.8777257705249482, 5.970149253731343, 5.0, 0.029009710919628357, 6.138948218985513, 0.0},   // 0
        {1.0, 26.89453125, 75.30117757399402, 0.0, 27.225724016360722, 0.9878071853393302, 24.935064935064936, 24.0, 0.23580162478608352, 26.89453125, 0.0},   // 1
        {1.0, 12.188070939956312, 25.923357896045445, 0.0, 12.575140097192023, 0.9270573594326074, 13.150684931506849, 12.0, 0.23474938692286673, 12.575140097192023, 1.0},   // 2
        {0.0, Double.NaN, Double.NaN, Double.NaN, Double.NaN, Double.NaN, Double.NaN, Double.NaN, Double.NaN, Double.NaN, Double.NaN},   // 3
        {1.0, 12.554227305822991, 170.88864198184862, 0.0, 12.767685957107187, 0.9865293828619821, 12.521739130434781, 12.0, 0.07922116155777652, 12.554227305822991, 1.0},   // 4
        {1.0, 16.797298433642435, 150.93712184136612, 0.0, 16.8388077529004, 0.9830733006731732, 16.822429906542055, 15.0, 0.09734890960747503, 16.822429906542055, 1.0},   // 5
        {1.0, 6.740746114759133, 9.387224224607985, 0.0, 29.038867220465757, 0.9886941805662921, 27.93103448275862, 27.0, 0.1713328182271706, 27.93103448275862, 0.0},   // 6
        {1.0, 8.380485434712153, 49.43770637955147, 0.0, 6.6495926592963555, 0.953242868536166, 9.473684210526317, 9.0, 0.2906673951891385, 8.380485434712153, 0.0},   // 7
        {0.0, Double.NaN, Double.NaN, Double.NaN, Double.NaN, Double.NaN, Double.NaN, Double.NaN, Double.NaN, Double.NaN, Double.NaN},   // 8
        {1.0, 26.91437671755689, 37.182066831471175, 0.0, 26.63770440639262, 0.9523341445802126, 21.524663677130043, 20.0, 0.33947698872269305, 26.63770440639262, 0.0},   // 9
        {1.0, 21.04549604666115, 721.3005884621798, 0.0, 20.924155589603828, 0.9935121268920911, 20.960698689956335, 20.0, 0.05842396576532599, 20.960698689956335, 1.0},   // 10
        {1.0, 25.10699924646576, 29.297827100099628, 0.0, 24.635767939289632, 0.9534508549577771, 21.509433962264154, 19.0, 0.30114886225495036, 24.635767939289632, 0.0},   // 11
        {1.0, 10.811962054829053, 92.09878138639877, 0.0, 10.683887193516746, 0.9920305361926004, 10.859728506787329, 10.0, 0.04724120592267216, 10.811962054829053, 1.0},   // 12
        {0.0, Double.NaN, Double.NaN, Double.NaN, Double.NaN, Double.NaN, Double.NaN, Double.NaN, Double.NaN, Double.NaN, Double.NaN},   // 13
        {1.0, 26.89453125, 977.6227605134314, 0.0, 27.376990236353773, 0.9951500303859948, 26.431718061674008, 25.0, 0.18669268810940168, 26.89453125, 1.0},   // 14
        {1.0, 6.500919649813446, 6.733821153424317, 0.0, 6.516009061672106, 0.974455794211751, 14.867256637168142, 14.0, 0.3723129905834094, 6.516009061672106, 0.0},   // 15
        {1.0, 6.031259966997722, 1206.6092049778995, 0.0, 6.0352530132119595, 0.9995042777276224, 6.140724946695095, 12.0, 0.06393033838194008, 6.0352530132119595, 1.0},   // 16
        {1.0, 26.89453125, 43.226827089633545, 0.0, 27.006521480270102, 0.9422102307354479, 18.773784355179703, 37.0, 0.46193414629580815, 26.89453125, 0.0},   // 17
        {0.0, Double.NaN, Double.NaN, Double.NaN, Double.NaN, Double.NaN, Double.NaN, Double.NaN, Double.NaN, Double.NaN, Double.NaN},   // 18
        {1.0, 23.538059456018853, 404.09988261751766, 0.0, 23.619308700943407, 0.9873808408004453, 22.97872340425532, 45.0, 0.14351848471523448, 23.538059456018853, 1.0},   // 19
        {1.0, 19.717276036657417, 918.8592816220984, 0.0, 19.69709225870127, 0.9947267572291958, 19.1792656587473, 37.0, 0.1561362382024001, 19.69709225870127, 1.0},   // 20
        {1.0, 23.93331438449828, 41.08632881664133, 0.0, 24.8690848654909, 0.8768231721316925, 20.338983050847457, 40.0, 0.3021278554233201, 23.93331438449828, 0.0},   // 21
        {1.0, 11.275762390742614, 80.09153334813901, 0.0, 11.133832464693342, 0.9691781638809449, 11.74468085106383, 23.0, 0.1539578937457493, 11.275762390742614, 1.0},   // 22
        {0.0, Double.NaN, Double.NaN, Double.NaN, Double.NaN, Double.NaN, Double.NaN, Double.NaN, Double.NaN, Double.NaN, Double.NaN},   // 23
        {1.0, 6.922418849034761, 281.3670290908917, 0.0, 6.405955638009663, 0.9948864324449553, 7.011235955056179, 13.0, 0.08033511429986283, 6.922418849034761, 1.0},   // 24
        {1.0, 26.89453125, 136.5213676416681, 0.0, 26.988700263012735, 0.985370131334108, 24.86257928118393, 49.0, 0.22787912611702565, 26.89453125, 0.0},   // 25
        {1.0, 25.011684867704965, 8.036472454352348, 0.0, 28.001881855797198, 0.9922314108815363, 26.143790849673202, 50.0, 0.22184811946889432, 26.143790849673202, 0.0},   // 26
        {1.0, 7.452779266236465, 1584.9458510520362, 0.0, 7.490961145841364, 0.9991543757371415, 7.563025210084033, 15.0, 0.07673101835188939, 7.490961145841364, 1.0},   // 27
        {0.0, Double.NaN, Double.NaN, Double.NaN, Double.NaN, Double.NaN, Double.NaN, Double.NaN, Double.NaN, Double.NaN, Double.NaN},   // 28
        {1.0, 18.51667572254639, 543.5067530718993, 0.0, 18.5308840191543, 0.9925310387860478, 18.46153846153846, 36.0, 0.06783977720678437, 18.51667572254639, 1.0},   // 29
        {1.0, 6.057496489141558, 22.231633735140765, 0.0, 6.116342548972788, 0.9828081983462373, 17.987152034261243, 35.0, 0.2871775023157214, 6.116342548972788, 0.0},   // 30
        {1.0, 10.03527818687893, 675.8343580024109, 0.0, 10.000623692198804, 0.9964432439846839, 10.0, 19.0, 0.05573800450499489, 10.000623692198804, 1.0},   // 31
    };
    /** {present, perMin, ratio, clear, peak bin} per pinned night window. */
    static final double[][] PIN_NIGHT = {
        {1.0, 6.051858434910186, 399.6384434271001, 1.0, 13.0},   // 0
        {1.0, 24.93831268988172, 35.25941307373283, 1.0, 53.0},   // 1
        {1.0, 13.187194282792026, 30.00511328713099, 1.0, 28.0},   // 2
        {1.0, 26.44253300586618, 2.9744383070484113, 0.0, 56.0},   // 3
        {0.0, Double.NaN, Double.NaN, 0.0, -1.0},   // 4
        {1.0, 5.465366788815204, 43.348223265632534, 1.0, 12.0},   // 5
        {1.0, 14.57662908803109, 14.562374175042498, 1.0, 31.0},   // 6
        {1.0, 16.930779879978612, 42.796345851577186, 1.0, 36.0},   // 7
        {1.0, 6.034213281493989, 39.68050432891104, 1.0, 13.0},   // 8
        {1.0, 19.1613229052523, 5.2988477837705945, 0.0, 41.0},   // 9
        {0.0, Double.NaN, Double.NaN, 0.0, -1.0},   // 10
        {1.0, 12.56210387635464, 62.99024802609335, 1.0, 27.0},   // 11
    };

    static List<double[]> list(double[] t, double[] v) { List<double[]> l = new ArrayList<>(); for (int k = 0; k < t.length; k++) l.add(new double[] {t[k], v[k]}); return l; }

    /** Clean beats 0..dur s: intervals mean + amp sin(2 pi rate t / 60) (s), times their running sum; {t, rr ms}. */
    static double[][] planted(double hr, double rate, double amp, double dur, double t0) {
        List<double[]> b = new ArrayList<>(); double T = t0;
        while (T < t0 + dur) { double v = 60.0 / hr + amp * StrictMath.sin(2 * Math.PI * rate / 60 * T); T += v; b.add(new double[] {T, v * 1000}); }
        double[] t = new double[b.size()], rr = new double[b.size()];
        for (int k = 0; k < t.length; k++) { t[k] = b.get(k)[0]; rr[k] = b.get(k)[1]; }
        return new double[][] {t, rr};
    }

    static BreathEst.Rate rate(double v) { BreathEst.Rate r = new BreathEst.Rate(); r.perMin = v; return r; }

    public static void main(String[] args) {
        T.suite("BreathEst2Test");

        // 1. pinned against the Python (blib.py) on identical inputs
        T.eq("pinned short windows present", NPIN, PIN.length);
        int nValid = 0, nFus = 0, nNull = 0;
        for (int i = 0; i < PIN.length; i++) {
            double[][] b = pinBeats(i); double[] p = PIN[i];
            double[] y = BreathEst.window4(b[0], b[1], b[0].length, pinEnd(i), pinW(i));
            T.eq("pin " + i + ": window qualifies as in Python", p[0] == 1, y != null);
            if (y == null) { nNull++; continue; }
            nValid++;
            BreathEst.Fusion f = BreathEst.fusionB(y);
            T.near("pin " + i + ": specF2 rate", p[1], f.spec.perMin, 1e-9);
            T.near("pin " + i + ": specF2 ratio", p[2], f.spec.q, 1e-9 * Math.max(1, Math.abs(p[2])));
            T.eq("pin " + i + ": specF2 edge", p[3] == 1, f.spec.edge);
            T.ok("pin " + i + ": AR rate " + p[4] + " vs " + f.ar.perMin, Double.isNaN(p[4]) ? Double.isNaN(f.ar.perMin) : Math.abs(p[4] - f.ar.perMin) <= 1e-9);
            T.ok("pin " + i + ": AR radius", Double.isNaN(p[5]) ? Double.isNaN(f.ar.q) : Math.abs(p[5] - f.ar.q) <= 1e-9);
            T.ok("pin " + i + ": count rate", Double.isNaN(p[6]) ? Double.isNaN(f.count.perMin) : Math.abs(p[6] - f.count.perMin) <= 1e-9);
            T.eq("pin " + i + ": count intervals", (int) p[7], f.count.n);
            T.ok("pin " + i + ": count CV", Double.isNaN(p[8]) ? Double.isNaN(f.count.q) : Math.abs(p[8] - f.count.q) <= 1e-9);
            T.ok("pin " + i + ": fusion median", Double.isNaN(p[9]) ? Double.isNaN(f.median) : Math.abs(p[9] - f.median) <= 1e-9);
            T.eq("pin " + i + ": fusion valid", p[10] == 1, f.valid);
            if (f.valid) nFus++;
            T.eq("pin " + i + ": the gates are the gate functions", BreathEst.specOk(f.spec.q, f.spec.edge) + "/" + BreathEst.arOk(f.ar.q) + "/" + BreathEst.countOk(f.count.q, f.count.n),
                    f.spec.ok + "/" + f.ar.ok + "/" + f.count.ok);
        }
        T.ok("pins cover valid (" + nValid + "), null (" + nNull + "), fusion valid (" + nFus + ") and not (" + (nValid - nFus) + ")",
                nValid >= 20 && nNull >= 3 && nFus >= 5 && nValid - nFus >= 3);
        T.eq("pinned night windows present", NNIGHT, PIN_NIGHT.length);
        int nClear = 0, nNotClear = 0;
        for (int i = 0; i < PIN_NIGHT.length; i++) {
            double[][] b = pinNight(i); double[] p = PIN_NIGHT[i];
            BreathEst.Est e = BreathEst.opticalWindowF2(BreathEst.localFilter(list(b[0], b[1])), (long) b[2][1], b[2][0]);
            T.eq("night pin " + i + ": present", p[0] == 1, e != null);
            if (e == null) continue;
            T.near("night pin " + i + ": perMin", p[1], e.perMin, 1e-9);
            T.near("night pin " + i + ": ratio", p[2], e.ratio, 1e-9 * Math.max(1, p[2]));
            T.eq("night pin " + i + ": clear", p[3] == 1, e.clear);
            T.eq("night pin " + i + ": peak bin", (int) p[4], e.peak);
            if (e.clear) nClear++; else nNotClear++;
        }
        int nNullN = 0; for (double[] p : PIN_NIGHT) if (p[0] == 0) nNullN++;
        T.ok("night pins cover clear (" + nClear + "), not clear (" + nNotClear + ") and null (" + nNullN + ")", nClear >= 4 && nNotClear >= 2 && nNullN >= 1);

        // 2. scipy's Butterworth band-pass (order 2, 0.10-0.50 Hz, fs 4), bit for bit; specF2's band; numpy helpers
        double[][] sos = {{0x1.144bfb34bd970p-4, 0x1.144bfb34bd970p-3, 0x1.144bfb34bd970p-4, 1.0, -0x1.243717ff1d2bbp+0, 0x1.fc3246307455ep-2},
                          {1.0, -2.0, 1.0, 1.0, -0x1.cd95bda18c308p+0, 0x1.a9df63e36a5aep-1}};
        boolean same = BreathEst.BP_SOS.length == 2;
        for (int s = 0; s < 2 && same; s++) for (int k = 0; k < 6; k++) same &= Double.doubleToLongBits(sos[s][k]) == Double.doubleToLongBits(BreathEst.BP_SOS[s][k]);
        T.ok("BP_SOS == scipy.signal.butter(2, [0.10, 0.50], 'band', fs=4, output='sos') bit for bit", same);
        T.eq("specF2 band: first FFT bin (0.08 Hz -> 82 / 1024)", 82, BreathEst.SF2_K0);
        T.eq("specF2 band: bins up to 0.45 Hz (460 / 1024)", 379, BreathEst.SF2_NB);
        {   // numpy's pairwise summation (300 values over 11 decades): numpy 1.1175264287624399E11; a left-to-right sum gives ...402E11
            double[] P10 = {1e-3, 1e-2, 1e-1, 1e0, 1e1, 1e2, 1e3, 1e4, 1e5, 1e6, 1e7, 1e8}, a = new double[300];
            for (int k = 0; k < 300; k++) a[k] = ((k * 7919) % 1001 - 500) * P10[(k * 13) % 12];
            double seq = 0; for (double v : a) seq += v;
            T.ok("npSum == np.sum bit for bit (111752642876.24399), not the left-to-right sum (" + seq + ")", BreathEst.npSum(a, 0, 300) == 111752642876.24399 && seq != 111752642876.24399);
            T.ok("npSum / n == ndarray.mean (372508809.58747995)", BreathEst.npSum(a, 0, 300) / 300 == 372508809.58747995);
        }
        T.ok("percentile75 == np.percentile(.., 75): 11 values (0.7555499999999999), 6 values (0.8717)",
                BreathEst.percentile75(new double[] {0.0012, 0.2987, 0.2741, 0.8906, 0.4547, 0.9916, 0.0601, 1.3402, 0.4922, 0.6205, 0.4898}) == 0.7555499999999999
                && BreathEst.percentile75(new double[] {0.3569, 0.1054, 0.9305, 0.0293, 0.6953, 1.3442}) == 0.8717);
        T.near("percentile75 of {4, 1, 2, 3} (numpy 3.25)", 3.25, BreathEst.percentile75(new double[] {4, 1, 2, 3}), 0);
        T.near("percentile75 of 1 value", 7, BreathEst.percentile75(new double[] {7}), 0);

        // 3. roots: companion matrix + balanc + hqr
        {
            double[] c = {1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0}; double[] re = new double[10], im = new double[10];
            double[] rad = {0.95, 0.9, 0.7, 0.5, 0.3}, ang = {0.4, 0.9, 1.5, 2.2, 2.9};
            double[][] poly = {{1}};
            for (int q = 0; q < 5; q++) {                                                 // multiply by z^2 - 2 r cos a z + r^2
                double[] f = {1, -2 * rad[q] * Math.cos(ang[q]), rad[q] * rad[q]}, o = new double[poly[0].length + 2];
                for (int x = 0; x < poly[0].length; x++) for (int k = 0; k < 3; k++) o[x + k] += poly[0][x] * f[k];
                poly[0] = o;
            }
            double[][] rt = BreathEst.polyRoots(poly[0]);
            T.ok("polyRoots converges on a degree-10 polynomial", rt != null);
            int found = 0;
            if (rt != null) for (int q = 0; q < 5; q++) for (int k = 0; k < 10; k++)
                if (Math.abs(rt[0][k] - rad[q] * Math.cos(ang[q])) < 1e-12 && Math.abs(rt[1][k] - rad[q] * Math.sin(ang[q])) < 1e-12) { found++; break; }
            T.eq("polyRoots: the 5 planted upper-half poles within 1e-12", 5, found);
            double[] c10 = new double[11]; c10[0] = 1; c10[10] = 1e-10;
            double[][] r10 = BreathEst.polyRoots(c10); double worst = 0;
            if (r10 != null) for (int k = 0; k < 10; k++) worst = Math.max(worst, Math.abs(Math.hypot(r10[0][k], r10[1][k]) - 0.1));
            T.ok("polyRoots: z^10 + 1e-10 -> 10 roots on |z| = 0.1 within 1e-13 (needs the balancing; numpy's eigvals balances too) (" + worst + ")", r10 != null && worst < 1e-13);
            double[][] r2 = BreathEst.polyRoots(new double[] {1, -0.2, -0.15});         // (z - 0.5)(z + 0.3)
            T.ok("polyRoots: real roots 0.5 and -0.3", r2 != null && Math.abs(Math.max(r2[0][0], r2[0][1]) - 0.5) < 1e-15 && Math.abs(Math.min(r2[0][0], r2[0][1]) + 0.3) < 1e-15 && r2[1][0] == 0 && r2[1][1] == 0);
        }

        // 4. planted rates: live 60 s and day 120 s
        for (double rr : new double[] {6, 8, 10, 12, 15, 18, 24, 27}) {
            double[][] b = planted(rr > 20 ? 80 : 62, rr, 0.04, 400, N0);
            double end = b[0][b[0].length - 1];
            BreathEst.Fusion lf = BreathEst.liveFusion(b[0], b[1], b[0].length, end), df = BreathEst.dayFusion(b[0], b[1], b[0].length, end);
            T.ok("planted " + rr + "/min: live 60 s fusion valid", lf != null && lf.valid);
            if (lf != null && lf.valid) T.near("planted " + rr + "/min: live 60 s value", rr, lf.perMin, 0.6);
            T.ok("planted " + rr + "/min: day 120 s fusion valid", df != null && df.valid);
            if (df != null && df.valid) T.near("planted " + rr + "/min: day 120 s value", rr, df.perMin, 0.4);
            if (df != null) { T.near("planted " + rr + "/min: AR pole (120 s)", rr, df.ar.perMin, 0.4); T.ok("planted " + rr + "/min: AR radius > 0.9", df.ar.ok); }
            T.ok("dayFusion == fusionWindow(.., 120)", df != null && BreathEst.fusionWindow(b[0], b[1], b[0].length, end, 120).median == df.median
                    && BreathEst.window4(b[0], b[1], b[0].length, end, BreathEst.DAY_W).length == 480);
            T.ok("liveFusion == fusionWindow(.., 60) == fusionB(window4(.., 60))", lf != null && BreathEst.fusionWindow(b[0], b[1], b[0].length, end, 60).median == lf.median
                    && BreathEst.fusionB(BreathEst.window4(b[0], b[1], b[0].length, end, 60)).median == lf.median);
        }
        // night f^2: planted 6 / 7 / 9 / 13 / 18 a minute recovered and clear; the app band (16-51) cannot see 6 or 7
        for (double rr : new double[] {6, 7, 9, 13, 18}) {
            double[][] b = planted(60, rr, 0.04, 400, N0 - 40);
            List<double[]> l = BreathEst.localFilter(list(b[0], b[1]));
            BreathEst.Est e = BreathEst.opticalWindowF2(l, N0, 60), old = BreathEst.opticalWindow(l, N0);
            T.ok("night f^2 planted " + rr + "/min: clear", e != null && e.clear);
            if (e != null) T.near("night f^2 planted " + rr + "/min: value", rr, e.perMin, 0.2);
            if (rr < 7.5) T.ok("night app band at " + rr + "/min: not recovered (blind below 7.5)", old == null || !old.clear || Math.abs(old.perMin - rr) > 1);
            BreathEst.Est en = BreathEst.opticalWindowF2(l, N0, Double.NaN);
            T.ok("night f^2 " + rr + "/min with HR NaN (window mean): same answer here", en != null && e != null && en.clear == e.clear && Math.abs(en.perMin - e.perMin) < 1e-12);
        }

        // 5. gates at their edges
        T.ok("specOk: ratio 8 not, 8.000001 yes, edge never", !BreathEst.specOk(8.0, false) && BreathEst.specOk(8.000001, false) && !BreathEst.specOk(100, true));
        T.ok("arOk: radius 0.9 not, 0.9000001 yes", !BreathEst.arOk(0.9) && BreathEst.arOk(0.9000001) && !BreathEst.arOk(Double.NaN));
        T.ok("countOk: CV 0.25 not, 0.2499999 yes; 1 interval not", !BreathEst.countOk(0.25, 5) && BreathEst.countOk(0.2499999, 5) && !BreathEst.countOk(0.1, 1) && BreathEst.countOk(0.1, 2) && !BreathEst.countOk(Double.NaN, 5));
        T.ok("f2Clear: ratio 8 not, 8.000001 yes; first bin never", !BreathEst.f2Clear(8.0, 3) && BreathEst.f2Clear(8.000001, 3) && !BreathEst.f2Clear(50, 0));
        {
            BreathEst.Fusion f = BreathEst.fuse3(rate(12), rate(14), rate(13));
            T.ok("fusion: spread exactly 2.0 is valid, value = median 13", f.valid && f.perMin == 13 && f.spread == 2.0);
            f = BreathEst.fuse3(rate(12), rate(Math.nextUp(14.0)), rate(13));
            T.ok("fusion: spread just over 2 is not valid (median kept, value NaN)", !f.valid && Double.isNaN(f.perMin) && f.median == 13);
            f = BreathEst.fuse3(rate(12), rate(Double.NaN), rate(13));
            T.ok("fusion: two of three present is not enough (FUSION_NEED 3)", !f.valid && Double.isNaN(f.median));
            f = BreathEst.fuse3(rate(12), null, rate(Double.POSITIVE_INFINITY));
            T.ok("fusion: null and infinite count as absent", !f.valid && Double.isNaN(f.median));
            BreathEst.Rate gated = rate(13); gated.ok = false;
            f = BreathEst.fuse3(rate(12.5), gated, rate(13.5));
            T.ok("fusion ignores the methods' own gates (summarize.py)", f.valid && f.perMin == 13);
        }
        {   // window rules (run.py): beats 2.5 s apart at 941.25 + 2.5 m (none on a boundary), R-R near 1000 ms (all kept); window end 1000
            double[] t = new double[61], rr = new double[61];
            for (int k = 0; k < 61; k++) { t[k] = 941.25 + 2.5 * (k - 30); rr[k] = 1000 + 30 * Math.sin(k); }            // m = -30 .. 30
            T.eq("window rules: 24 beats in [940, 1000]", 24, countIn(t, 61, 1000, 60));
            T.ok("window rules: 60 s with 24 beats (0.4 x 60) qualifies", BreathEst.window4(t, rr, 61, 1000, 60) != null);
            T.ok("window rules: 23 beats -> null (the 5-s gap left is allowed)", BreathEst.window4(drop(t, 40), drop(rr, 40), 60, 1000, 60) == null);
            T.eq("window rules: 48 beats in [880, 1000]", 48, countIn(t, 61, 1000, 120));
            T.ok("window rules: 120 s with 48 beats qualifies, 47 -> null", BreathEst.window4(t, rr, 61, 1000, 120) != null && BreathEst.window4(drop(t, 20), drop(rr, 20), 60, 1000, 120) == null);
            double[] t1 = new double[100], r1 = new double[100];                              // 1-s beats 900.5 .. 999.5, none after
            for (int k = 0; k < 100; k++) { t1[k] = 900.5 + k; r1[k] = 1000 + 30 * Math.sin(k); }
            T.ok("window rules: end 6.0 s after the last kept beat qualifies (no closing beat given)", BreathEst.window4(t1, r1, 100, 1005.5, 60) != null);
            T.ok("window rules: end 6.25 s after -> null", BreathEst.window4(t1, r1, 100, 1005.75, 60) == null);
            double[] tg = new double[60], rg = new double[60];                                // a gap of exactly 6.0 s inside, then 6.25 s
            for (int k = 0; k < 60; k++) { tg[k] = 930 + k + (k >= 30 ? 5.0 : 0); rg[k] = 1000 + 30 * Math.sin(k); }
            T.ok("window rules: a 6.0-s gap inside qualifies", BreathEst.window4(tg, rg, 60, tg[59], 60) != null);
            for (int k = 30; k < 60; k++) tg[k] += 0.25;
            T.ok("window rules: a 6.25-s gap inside -> null", BreathEst.window4(tg, rg, 60, tg[59], 60) == null);
            // beats after end: a closing beat 1 s later changes nothing (values are held at the last beat); one 6.5 s later makes the crossing gap 6.5 -> null (blib's rule)
            double[] tc = java.util.Arrays.copyOf(t1, 101), rc = java.util.Arrays.copyOf(r1, 101);
            tc[100] = 1000.5; rc[100] = 1000;
            double[] w0 = BreathEst.window4(t1, r1, 100, 1000.25, 60), w1 = BreathEst.window4(tc, rc, 101, 1000.25, 60);
            T.ok("window rules: a closing beat after end (1 s) gives the same window", w0 != null && w1 != null && java.util.Arrays.equals(w0, w1));
            tc[100] = 1006.0;
            T.ok("window rules: a closing beat 6.5 s after the last one -> null; without it the window stands (the causal rule)", BreathEst.window4(tc, rc, 101, 1000.25, 60) == null && w0 != null);
        }
        {   // window values are the R-R in seconds: a beat on the grid gives exactly rr / 1000 there
            double[] t = new double[80], rr = new double[80];
            for (int k = 0; k < 80; k++) { t[k] = 3000 + k; rr[k] = 1000 + 37 * Math.sin(k); }
            double[] y = BreathEst.window4(t, rr, 80, 3079, 60);
            T.ok("window4: value at a beat time = rr / 1000 (s), exact", y != null && y[0] == rr[19] / 1000.0 && y[236] == rr[78] / 1000.0);
        }
        {   // the 20 % filter (seconds) inside window4: a 1300-ms beat in 1000s is dropped, the window equals the one built without it
            double[] t = new double[90], rr = new double[90], t2 = new double[89], rr2 = new double[89];
            for (int k = 0, q = 0; k < 90; k++) { t[k] = 2000 + k; rr[k] = k == 40 ? 1300 : 1000 + 50 * Math.sin(2 * Math.PI * 0.25 * k); if (k != 40) { t2[q] = t[k]; rr2[q] = rr[k]; q++; } }
            double[] a = BreathEst.window4(t, rr, 90, 2089, 60), b = BreathEst.window4(t2, rr2, 89, 2089, 60);
            T.ok("window4: an outlier R-R (+30 %) is filtered exactly as if absent", a != null && b != null && java.util.Arrays.equals(a, b));
        }
        {   // specF2: a dominant 4.8/min wave puts the f^2 peak in the band's first bins -> edge, not ok; blib reads bin 1 when the peak is bin 0
            double[] y = new double[480];
            for (int k = 0; k < 480; k++) y[k] = 1.0 + 0.08 * Math.sin(2 * Math.PI * 0.08 * k / 4.0);
            BreathEst.Rate s = BreathEst.specF2(y);
            T.ok("specF2: a 4.8/min peak at the band's foot (bin 1) is edge and not ok (blib 4.840233995064482)", s.edge && !s.ok && Math.abs(s.perMin - 4.840233995064482) < 1e-9);
            for (int k = 0; k < 480; k++) y[k] = 1.0 + 0.08 * Math.sin(2 * Math.PI * 0.075 * k / 4.0);
            s = BreathEst.specF2(y);
            T.ok("specF2: a peak in bin 0 reads bin 1 = 83 / 1024 Hz = 4.86328125/min (blib's clip, kept), edge", s.edge && !s.ok && s.perMin == 4.86328125);
            // heart-rate cap: mean interval 2 s (30 a minute) caps the band at 0.225 Hz = 13.5 a minute; a 16/min rhythm is not reported
            for (int k = 0; k < 480; k++) y[k] = 2.0 + 0.05 * Math.sin(2 * Math.PI * (16 / 60.0) * k / 4.0) + 0.01 * Math.sin(2 * Math.PI * 0.15 * k / 4.0);
            s = BreathEst.specF2(y);
            T.ok("specF2: the heart-rate cap (0.45 x HR) holds the search under 13.5/min", s.perMin <= 13.5 + 1e-9);
            for (int k = 0; k < 480; k++) y[k] = 1.25 + 0.05 * Math.sin(2 * Math.PI * (20.5 / 60) * k / 4.0);
            s = BreathEst.specF2(y);
            T.near("specF2: 20.5/min under a 0.8-Hz heart rate is inside 0.45 x HR (21.6/min) and found (blib 20.509460156231466)", 20.509460156231466, s.perMin, 1e-9);
        }
        {   // night f^2: HR 40 caps the band at bin 38 (17.8 a minute): a 20/min rhythm is not found; HR 70 finds it
            double[][] b = planted(60, 20, 0.04, 400, N0 - 40);
            List<double[]> l = BreathEst.localFilter(list(b[0], b[1]));
            BreathEst.Est lo = BreathEst.opticalWindowF2(l, N0, 40), hi = BreathEst.opticalWindowF2(l, N0, 70);
            T.ok("night f^2: HR 40 -> band ends at bin 38, 20/min not reported", lo != null && lo.peak <= 38 && Math.abs(lo.perMin - 20) > 1);
            T.ok("night f^2: HR 70 -> 20/min found and clear", hi != null && hi.clear && Math.abs(hi.perMin - 20) < 0.2);
            T.ok("night f^2: HR 9 (band empty) -> null", BreathEst.opticalWindowF2(l, N0, 9) == null);
            double[][] s = planted(60, 4.69, 0.06, 400, N0 - 40);
            BreathEst.Est e = BreathEst.opticalWindowF2(BreathEst.localFilter(list(s[0], s[1])), N0, 60);
            T.ok("night f^2: a 4.7/min peak sits in the first bin (10) -> not clear", e != null && e.peak == 10 && !e.clear);
            // count / gap rules are opticalWindow's
            List<double[]> e144 = new ArrayList<>(), e143 = new ArrayList<>();
            for (int k = 0; k < 144; k++) e144.add(new double[] {N0 + 1 + k * (298.0 / 143), 1000 + 40 * Math.sin(2 * Math.PI * 0.2 * k * (298.0 / 143))});
            for (int k = 0; k < 143; k++) e143.add(new double[] {N0 + 1 + k * (298.0 / 142), 1000 + 40 * Math.sin(2 * Math.PI * 0.2 * k * (298.0 / 142))});
            T.ok("night f^2: 144 intervals a window, 143 null", BreathEst.opticalWindowF2(e144, N0, 60) != null && BreathEst.opticalWindowF2(e143, N0, 60) == null);
            List<double[]> gap = new ArrayList<>(); for (int k = -10; k < 310; k++) { double tt = N0 + 0.5 + k; if (tt - N0 > 100.5 && tt - N0 < 121.0) continue; gap.add(new double[] {tt, 1000 + 40 * Math.sin(0.2 * tt)}); }
            T.ok("night f^2: a 20.5-s gap -> null", BreathEst.opticalWindowF2(gap, N0, 60) == null);
        }
        {   // the night pipeline is spectral()'s: welchBins(16..51) gives spectral()'s ratio and rate bit for bit
            int good = 0;
            for (int i = 0; i < 20; i++) {
                Random r = new Random(5100 + i); double[] y = new double[1200];
                for (int k = 0; k < 1200; k++) y[k] = 1000 + 40 * Math.sin(2 * Math.PI * (0.1 + 0.25 * r.nextDouble()) * k / 4.0) + 20 * r.nextGaussian();
                BreathEst.Est e = BreathEst.spectral(y, N0, 0); double[] pw = BreathEst.welchBins(y, 16, 51);
                int best = 0; for (int q = 1; q < pw.length; q++) if (pw[q] > pw[best]) best = q;
                double med = BreathEst.medianOf(pw, pw.length);
                if (pw[best] / med == e.ratio) good++;
            }
            T.eq("welchBins(16..51) reproduces spectral()'s ratio bit for bit (20 windows)", 20, good);
        }

        // 6. LiveSmoother (summarize.py T4 'median last 30 s') and nightMedianOfHourly (nb167 hmed)
        {
            BreathEst.LiveSmoother sm = new BreathEst.LiveSmoother();
            T.ok("smoother: nothing yet -> NaN", Double.isNaN(sm.push(0, Double.NaN)));
            T.near("smoother: one value", 12, sm.push(10, 12), 0);
            T.near("smoother: two values -> their mean", 13, sm.push(20, 14), 0);
            T.near("smoother: three -> median", 14, sm.push(30, 16), 0);
            T.near("smoother: a fourth replaces the oldest", 16, sm.push(40, 20), 0);
            sm = new BreathEst.LiveSmoother();
            sm.push(100, 15);
            T.near("smoother: held 29.9 s later", 15, sm.push(129.9, Double.NaN), 0);
            T.ok("smoother: gone 30 s later", Double.isNaN(sm.push(130, Double.NaN)));
            sm.reset(); T.ok("smoother: reset", Double.isNaN(sm.push(131, Double.NaN)));
            sm.reset(); sm.push(200, 10); sm.push(205, 20); sm.push(210, 30);
            T.near("smoother at a 5-s cadence: the latest 3 valid values (20, 30, 40), not 4", 30, sm.push(215, 40), 0);
            sm.reset();
            BreathEst.Fusion inval = BreathEst.fuse3(rate(10), rate(20), rate(15));
            T.ok("smoother: an invalid fusion is no value", Double.isNaN(sm.push(140, inval)) && !Double.isNaN(sm.push(150, BreathEst.fuse3(rate(10), rate(11), rate(12)))));
        }
        {
            List<BreathEst.Est> n = new ArrayList<>();
            T.ok("night value: null / none -> NaN", Double.isNaN(BreathEst.nightMedianOfHourly(null)) && Double.isNaN(BreathEst.nightMedianOfHourly(n)));
            long h0 = 1797000000L / 3600 * 3600;
            n.add(est(h0 + 300, 10, true)); n.add(est(h0 + 600, 11, true)); n.add(null); n.add(est(h0 + 900, 30, false));
            T.ok("night value: 2 clear windows -> NaN (needs 3; nulls and not-clear skipped)", Double.isNaN(BreathEst.nightMedianOfHourly(n)));
            n.add(est(h0 + 1200, 12, true));
            T.near("night value: 3 clear in one hour -> their median", 11, BreathEst.nightMedianOfHourly(n), 0);
            n.add(est(h0 + 3600 + 300, 8, true));                                         // hour 2: one window
            T.near("night value: median of hourly medians (11, 8) = 9.5, the plain median would be 10.5", 9.5, BreathEst.nightMedianOfHourly(n), 1e-12);
            T.near("night value: the hour is the wall-clock hour (origin 0 == nb167)", BreathEst.nightMedianOfHourly(n, 0), BreathEst.nightMedianOfHourly(n), 0);
            List<BreathEst.Est> hk = new ArrayList<>();
            hk.add(est(h0 + 100, 10, true)); hk.add(est(h0 + 3500, 20, true)); hk.add(est(h0 + 3599, 30, true)); hk.add(est(h0 + 3601, 12, true));
            T.near("night value: 3600-s hours ({10, 20, 30} | {12}) -> median(20, 12) = 16", 16, BreathEst.nightMedianOfHourly(hk), 1e-12);
            T.near("night value: an origin 1,000 s later regroups ({10, 11} -> hour -1, {12, 8} -> hour 0): median(10.5, 10)", 10.25, BreathEst.nightMedianOfHourly(n, h0 + 1000), 1e-12);
        }

        // 7. nulls and degenerate input
        T.ok("window4: null arrays, n < 2, NaN end, W <= 0 -> null", BreathEst.window4(null, new double[3], 3, 10, 60) == null && BreathEst.window4(new double[1], new double[1], 1, 10, 60) == null
                && BreathEst.window4(new double[] {1, 2}, new double[] {1000, 1000}, 2, Double.NaN, 60) == null && BreathEst.window4(new double[] {1, 2}, new double[] {1000, 1000}, 2, 2, 0) == null);
        T.ok("liveFusion / dayFusion on no beats -> null", BreathEst.liveFusion(new double[0], new double[0], 0, 100) == null && BreathEst.dayFusion(new double[0], new double[0], 0, 100) == null);
        T.ok("fusionB(null) -> null", BreathEst.fusionB(null) == null);
        T.ok("specF2 / arPole / countAdv of 1 sample -> no estimate", Double.isNaN(BreathEst.specF2(new double[] {1}).perMin) && Double.isNaN(BreathEst.arPole(new double[] {1}).perMin) && Double.isNaN(BreathEst.countAdv(new double[] {1}).perMin));
        double[] flat = new double[240]; java.util.Arrays.fill(flat, 1.0);
        T.ok("a constant window: no AR pole, no count, so no fusion", Double.isNaN(BreathEst.arPole(flat).perMin) && Double.isNaN(BreathEst.countAdv(flat).perMin) && !BreathEst.fusionB(flat).valid);
        T.ok("sosfiltfilt: 15 samples (not longer than the padding) -> null, 16 -> filtered", BreathEst.sosfiltfilt(BreathEst.BP_SOS, new double[15]) == null && BreathEst.sosfiltfilt(BreathEst.BP_SOS, new double[16]) != null);

        System.exit(T.done());
    }

    static BreathEst.Est est(long start, double v, boolean clear) { BreathEst.Est e = new BreathEst.Est(); e.start = start; e.perMin = v; e.clear = clear; return e; }
    static int countIn(double[] t, int n, double end, int w) { int c = 0; for (int k = 0; k < n; k++) if (t[k] >= end - w && t[k] <= end) c++; return c; }
    static double[] drop(double[] a, int k) { double[] o = new double[a.length - 1]; for (int i = 0, q = 0; i < a.length; i++) if (i != k) o[q++] = a[i]; return o; }
}
