package com.noop.mgecg;

// FILE VERSION 0.149.0 (21 Dec 2026): (S) NEW. STAGER2, the two-stage no-beat sleep stager (agent STAGER2, 21 Dec, REPORT section FINAL), as the sleep stager on nights WITHOUT a chest strap (Stager2Night; HealthModel.v3Cached). The arithmetic is STAGER2's jsrc/com/noop/mgecg/Stager2.java unchanged (parity with its Python reference: 0 / 36,566 labels differ on 40 nights; here 0 differences on his 31 strap-A nights, Build149Test / harness); only the class is package-private and this header added.
// What it does: on what the strap gives at night, 1-Hz heart rate and the 1-s gravity vector. Stage 1: 44 night-referenced epoch features (heart-rate level / detrended level / rank / variability /
// within-epoch spread / slow wobble / steps; movement from the change of the 1-s gravity vector: level, peaks, share of active seconds, minutes since / until movement and posture changes;
// lead / lag bands), an MLP (one ReLU layer, 3 nets, log-probabilities averaged). Stage 2: an MLP on stage 1's log-probabilities in 10 context bands up to +-20 min and the night's mean / SD of
// the probabilities (the ultradian term is a switch in the model file; off in stager2_final.json). 5 such members (seeds 0-4), stage-2 log-p averaged. Decoder: 4-state HMM forward-backward,
// emissions exp(tau x mean log-p + offsets), alpha 0, tau 1.0, offsets wake / light / deep / REM +1.558 / 0 / +0.628 / +0.494 (fitted so the decoded shares of the training nights'
// out-of-fold outputs equal the scored shares); the most probable stage per epoch. Plain Java, no libraries, no Android.
// LICENCE / CREDITS: own code (STAGER2, this project). Weights (app/src/main/assets/stager2_final.json, 484,263 bytes) trained in this project on: BIDSleep v1.0.1 (PhysioNet, ODC-By 1.0,
// doi 10.13026/rees-1092), sleep-accel v1.0.0 (Walch O, Huang Y, Forger D, Goldstein C, Sleep 2019;42(12):zsz180, doi 10.1093/sleep/zsz180; PhysioNet, ODC-By 1.0) and AAUWSS 1.1
// (Djanian S, Nielsen TD, Nielsen SH, Bruun A, Physiol Meas 2026, doi 10.1088/1361-6579/ae5458; data Zenodo record 16919071, CC BY 4.0). The idea of night-referenced inputs and a
// stacked second net comes from the OpenHoop packages (github.com/DarioDML/OpenHoop, packages/*, Apache-2.0): the idea only, no OpenHoop code or weights. Stacking: Wolpert DH, Neural Networks
// 1992;5(2):241-259. Seed ensembles: Lakshminarayanan B, Pritzel A, Blundell C, NeurIPS 2017 (arXiv 1612.01474). RESEARCH ONLY: no wrist signal sees brain waves; every stage is an estimate.
//
// (STAGER2's own header, kept:)
// STAGER2 prototype (research; in the app since 0.149.0 through Stager2Night): two-stage no-beat sleep stager on what the strap gives at night: 1-Hz HR and the 1-s gravity vector.
// Stage 1: 44 night-referenced epoch features (HR level / detrended level / rank / variability / within-epoch spread / slow wobble / steps; movement from the
// change of the 1-s gravity vector: level, peaks, share of active seconds, minutes since / until movement and posture changes; lead / lag bands), an MLP
// (one ReLU layer, 3 nets, log-probabilities averaged). Stage 2: an MLP on stage 1's log-probabilities in 10 context bands up to +-20 min, the night's mean / SD
// of the probabilities and the night's own NREM-REM cycle (cos / sin of the SleepStagerV3.ultradian fit to the REM log-odds). Decoder: 4-state HMM forward-backward,
// emissions exp(tau (ln p - alpha ln prior)), most probable stage per epoch. Weights: a JSON resource written by STAGER2 export_model.py (trained on BIDSleep,
// sleep-accel and AAUWSS; OpenHoop v3's two-stage idea, Apache-2.0, ideas only: no OpenHoop code or weights). Plain Java, no libraries. Mirrors feats.py / model.py
// (parity test: parity.py). Input: per-second arrays on a grid whose second 0 is a multiple of 30 s; staged window = grid seconds [a, b), multiples of 30.
import java.util.*;

final class Stager2 {
    private Stager2() {}
    static final int EP = 30, MINV = 10, NF = 44;
    static final double CAP_MIN = 120.0, ZCAP = 5.0;
    static final int[][] BANDS = {{-2, -1}, {1, 2}, {-5, -3}, {3, 5}, {-10, -6}, {6, 10}, {-20, -11}, {11, 20}, {-40, -21}, {21, 40}};

    // ------------------------------------------------------------------ model
    static final class Net { double[][] w1; double[] b1; double[][] w2; double[] b2; }
    static final class Member { double[] mean1, scale1, mean2, scale2; Net[] nets1, nets2; }
    static final class Model {
        List<Member> members = new ArrayList<>();         // one member, or an ensemble whose stage-2 log-p are averaged
        double[] prior, off = new double[4]; double[][] trans; double alpha, tau; boolean argmax, ultra;
        double pmin = 70, pmax = 130, pstep = 2; int smooth = 11, minEpochs = 120;
    }
    static final class Result { int ea, eb; int[] label; double[][] post; double[][] X; double[][] lp1, lp2; }

    // ------------------------------------------------------------------ tiny JSON reader (objects, arrays, numbers, strings, true / false / null)
    static Object json(String s) { int[] p = {0}; Object o = val(s, p); return o; }
    static Object val(String s, int[] p) {
        ws(s, p); char c = s.charAt(p[0]);
        if (c == '{') { p[0]++; Map<String, Object> m = new LinkedHashMap<>(); ws(s, p); if (s.charAt(p[0]) == '}') { p[0]++; return m; }
            while (true) { ws(s, p); String k = (String) val(s, p); ws(s, p); p[0]++; m.put(k, val(s, p)); ws(s, p); char d = s.charAt(p[0]++); if (d == '}') return m; } }
        if (c == '[') { p[0]++; List<Object> l = new ArrayList<>(); ws(s, p); if (s.charAt(p[0]) == ']') { p[0]++; return l; }
            while (true) { l.add(val(s, p)); ws(s, p); char d = s.charAt(p[0]++); if (d == ']') return l; } }
        if (c == '"') { int q = s.indexOf('"', p[0] + 1); String r = s.substring(p[0] + 1, q); p[0] = q + 1; return r; }
        if (s.startsWith("true", p[0])) { p[0] += 4; return Boolean.TRUE; }
        if (s.startsWith("false", p[0])) { p[0] += 5; return Boolean.FALSE; }
        if (s.startsWith("null", p[0])) { p[0] += 4; return null; }
        int q = p[0]; while (q < s.length() && "+-0123456789.eE".indexOf(s.charAt(q)) >= 0) q++;
        double v = Double.parseDouble(s.substring(p[0], q)); p[0] = q; return v;
    }
    static void ws(String s, int[] p) { while (p[0] < s.length() && Character.isWhitespace(s.charAt(p[0]))) p[0]++; }
    @SuppressWarnings("unchecked") static double[] vec(Object o) { List<Object> l = (List<Object>) o; double[] r = new double[l.size()]; for (int i = 0; i < r.length; i++) r[i] = (Double) l.get(i); return r; }
    @SuppressWarnings("unchecked") static double[][] mat(Object o) { List<Object> l = (List<Object>) o; double[][] r = new double[l.size()][]; for (int i = 0; i < r.length; i++) r[i] = vec(l.get(i)); return r; }
    @SuppressWarnings("unchecked") static Net[] nets(Object o) {
        List<Object> l = (List<Object>) o; Net[] r = new Net[l.size()];
        for (int i = 0; i < r.length; i++) { Map<String, Object> m = (Map<String, Object>) l.get(i); Net n = new Net(); n.w1 = mat(m.get("w1")); n.b1 = vec(m.get("b1")); n.w2 = mat(m.get("w2")); n.b2 = vec(m.get("b2")); r[i] = n; }
        return r;
    }
    @SuppressWarnings("unchecked") static Model load(String text) {
        Map<String, Object> m = (Map<String, Object>) json(text); Model md = new Model();
        List<Object> mem = m.containsKey("members") ? (List<Object>) m.get("members") : Collections.singletonList((Object) m);
        for (Object o : mem) {
            Map<String, Object> mm = (Map<String, Object>) o;
            Map<String, Object> s1 = (Map<String, Object>) mm.get("stage1"), s2 = (Map<String, Object>) mm.get("stage2");
            Member b = new Member();
            b.mean1 = vec(s1.get("mean")); b.scale1 = vec(s1.get("scale")); b.nets1 = nets(s1.get("nets"));
            b.mean2 = vec(s2.get("mean")); b.scale2 = vec(s2.get("scale")); b.nets2 = nets(s2.get("nets")); md.ultra = (Boolean) s2.get("ultra");
            md.members.add(b);
        }
        Map<String, Object> dec = (Map<String, Object>) m.get("decoder");
        md.prior = vec(dec.get("prior")); md.trans = mat(dec.get("trans")); md.argmax = "argmax".equals(dec.get("kind"));
        md.alpha = (Double) dec.get("alpha"); md.tau = (Double) dec.get("tau");
        if (dec.containsKey("offsets")) md.off = vec(dec.get("offsets"));
        return md;
    }

    // ------------------------------------------------------------------ helpers (NaN-aware windows; window [k+lo, k+hi] clipped to [0, E))
    static boolean fin(double x) { return !Double.isNaN(x) && !Double.isInfinite(x); }
    static double[] nanArr(int n) { double[] a = new double[n]; Arrays.fill(a, Double.NaN); return a; }
    static double[] wmean(double[] x, int lo, int hi) {
        int E = x.length; double[] o = nanArr(E);
        for (int k = 0; k < E; k++) { double s = 0; int c = 0; for (int j = Math.max(0, k + lo); j <= Math.min(E - 1, k + hi); j++) if (fin(x[j])) { s += x[j]; c++; } if (c > 0) o[k] = s / c; }
        return o;
    }
    static double[] wmax(double[] x, int lo, int hi) {
        int E = x.length; double[] o = nanArr(E);
        for (int k = 0; k < E; k++) { double m = Double.NEGATIVE_INFINITY; boolean any = false; for (int j = Math.max(0, k + lo); j <= Math.min(E - 1, k + hi); j++) if (fin(x[j])) { any = true; if (x[j] > m) m = x[j]; } if (any) o[k] = m; }
        return o;
    }
    static double[] wmin(double[] x, int lo, int hi) {
        int E = x.length; double[] o = nanArr(E);
        for (int k = 0; k < E; k++) { double m = Double.POSITIVE_INFINITY; boolean any = false; for (int j = Math.max(0, k + lo); j <= Math.min(E - 1, k + hi); j++) if (fin(x[j])) { any = true; if (x[j] < m) m = x[j]; } if (any) o[k] = m; }
        return o;
    }
    static double[] wsd(double[] x, int lo, int hi) {
        int E = x.length; double[] o = nanArr(E);
        for (int k = 0; k < E; k++) {
            int a = Math.max(0, k + lo), b = Math.min(E - 1, k + hi); double s = 0; int c = 0;
            for (int j = a; j <= b; j++) if (fin(x[j])) { s += x[j]; c++; }
            if (c < 3) continue;
            double m = s / c, v = 0; for (int j = a; j <= b; j++) if (fin(x[j])) v += (x[j] - m) * (x[j] - m);
            o[k] = Math.sqrt(v / c);
        }
        return o;
    }
    static double median(double[] x, int a, int b) {
        int c = 0; for (int i = a; i < b; i++) if (fin(x[i])) c++;
        if (c == 0) return Double.NaN;
        double[] v = new double[c]; c = 0; for (int i = a; i < b; i++) if (fin(x[i])) v[c++] = x[i];
        Arrays.sort(v); return c % 2 == 1 ? v[c / 2] : 0.5 * (v[c / 2 - 1] + v[c / 2]);
    }
    static double[] wmedian(double[] x, int lo, int hi) {
        int E = x.length; double[] o = new double[E];
        for (int k = 0; k < E; k++) o[k] = median(x, Math.max(0, k + lo), Math.min(E, k + hi + 1));
        return o;
    }
    static double[][] sinceUntil(boolean[] ev) {
        int E = ev.length; double[] s = new double[E], u = new double[E]; int last = -1;
        for (int k = 0; k < E; k++) { if (ev[k]) last = k; s[k] = Math.log1p(last < 0 ? CAP_MIN : Math.min((k - last) / 2.0, CAP_MIN)); }
        int nxt = -1;
        for (int k = E - 1; k >= 0; k--) { if (ev[k]) nxt = k; u[k] = Math.log1p(nxt < 0 ? CAP_MIN : Math.min((nxt - k) / 2.0, CAP_MIN)); }
        return new double[][] {s, u};
    }

    // ------------------------------------------------------------------ stage-1 features (feats.py)
    static double[][] features(double[] hr, double[] gx, double[] gy, double[] gz, int a, int b, int[] range) {
        int N = hr.length, E = N / EP, ea = a / EP, eb = Math.min(b / EP, E);
        range[0] = ea; range[1] = eb;
        double[] hm = nanArr(E), hs = nanArr(E), hp = nanArr(E), mot = nanArr(E), mmax = nanArr(E); int[] nm = new int[E];
        double[][] gm = new double[E][3];
        int L = E * EP;
        double[] cs = new double[L + 1]; int[] cc = new int[L + 1];
        for (int i = 0; i < L; i++) { boolean f = fin(hr[i]); cs[i + 1] = cs[i] + (f ? hr[i] : 0.0); cc[i + 1] = cc[i] + (f ? 1 : 0); }
        double[] m = nanArr(L);
        for (int i = 1; i < L; i++) {
            double dx = gx[i] - gx[i - 1], dy = gy[i] - gy[i - 1], dz = gz[i] - gz[i - 1];
            double v = Math.sqrt(dx * dx + dy * dy + dz * dz); if (fin(v)) m[i] = v;
        }
        for (int e = 0; e < E; e++) {
            int s0 = e * EP; double s = 0; int c = 0;
            for (int i = s0; i < s0 + EP; i++) if (fin(hr[i])) { s += hr[i]; c++; }
            if (c >= MINV) { hm[e] = s / c; double v = 0; for (int i = s0; i < s0 + EP; i++) if (fin(hr[i])) v += (hr[i] - hm[e]) * (hr[i] - hm[e]); hs[e] = Math.sqrt(v / c); }
            double sd = 0; int cd = 0;
            for (int i = s0; i < s0 + EP; i++) {
                int lo = Math.max(i - 30, 0), hi = Math.min(i + 31, L); int cnt = cc[hi] - cc[lo];
                if (cnt == 0 || !fin(hr[i])) continue;
                double d = hr[i] - (cs[hi] - cs[lo]) / cnt; sd += d * d; cd++;
            }
            if (cd >= MINV) hp[e] = Math.sqrt(sd / cd);
            double sm = 0, mx = Double.NEGATIVE_INFINITY; int cm = 0;
            for (int i = s0; i < s0 + EP; i++) if (fin(m[i])) { sm += m[i]; cm++; if (m[i] > mx) mx = m[i]; }
            nm[e] = cm;
            if (cm >= MINV) { mot[e] = sm / cm; mmax[e] = mx; }
            double gxs = 0, gys = 0, gzs = 0; int cg = 0;
            for (int i = s0; i < s0 + EP; i++) if (fin(gx[i]) && fin(gy[i]) && fin(gz[i])) { gxs += gx[i]; gys += gy[i]; gzs += gz[i]; cg++; }
            if (cg >= MINV) { gm[e][0] = gxs / cg; gm[e][1] = gys / cg; gm[e][2] = gzs / cg; } else gm[e][0] = gm[e][1] = gm[e][2] = Double.NaN;
        }
        double[][] X = new double[E][NF];
        for (double[] r : X) Arrays.fill(r, Double.NaN);
        boolean[] hasH = new boolean[E]; for (int e = 0; e < E; e++) hasH[e] = fin(hm[e]);
        double hmed = median(hm, ea, eb);
        if (fin(hmed)) {
            double[] dev = new double[eb - ea]; for (int e = ea; e < eb; e++) dev[e - ea] = Math.abs(hm[e] - hmed);
            double mad = Math.max(1.4826 * median(dev, 0, dev.length), 1.0);
            double[] hz = new double[E]; for (int e = 0; e < E; e++) hz[e] = (hm[e] - hmed) / mad;
            double[] hz2 = wmean(hz, -2, 2), hz10 = wmean(hz, -10, 10), rmed = wmedian(hm, -60, 60), h2 = wmean(hm, -2, 2), h10 = wmean(hm, -10, 10), mn20 = wmin(hm, -20, 20);
            int nref = 0; for (int e = ea; e < eb; e++) if (fin(hm[e])) nref++;
            double[] ref = new double[nref]; nref = 0; for (int e = ea; e < eb; e++) if (fin(hm[e])) ref[nref++] = hm[e];
            Arrays.sort(ref);
            double[][] lsd = new double[4][]; int[] W = {2, 5, 10, 20};
            for (int j = 0; j < 4; j++) { double[] v = wsd(hm, -W[j], W[j]); for (int e = 0; e < E; e++) v[e] = Math.log(v[e] + 0.5); double md = median(v, ea, eb); for (int e = 0; e < E; e++) v[e] -= md; lsd[j] = v; }
            double[] lw = new double[E]; for (int e = 0; e < E; e++) lw[e] = Math.log(hs[e] + 0.2); double mdw = median(lw, ea, eb); for (int e = 0; e < E; e++) lw[e] -= mdw;
            double[] lw5 = wmean(lw, -5, 5);
            double[] lh = new double[E]; for (int e = 0; e < E; e++) lh[e] = Math.log(hp[e] + 0.1); double mdh = median(lh, ea, eb); for (int e = 0; e < E; e++) lh[e] -= mdh;
            double[] lh5 = wmean(lh, -5, 5);
            double[] f15 = wmean(hm, 1, 5), b15 = wmean(hm, -5, -1), f110 = wmean(hm, 1, 10), b110 = wmean(hm, -10, -1);
            double[] hzlag = wmean(hz, -10, -3), hzlead = wmean(hz, 3, 10), lsdlag = wmean(lsd[1], -20, -6), lsdlead = wmean(lsd[1], 6, 20);
            for (int e = 0; e < E; e++) {
                double[] r = X[e];
                r[0] = hz[e]; r[1] = hz2[e]; r[2] = hz10[e]; r[3] = (h2[e] - rmed[e]) / mad; r[4] = (h10[e] - rmed[e]) / mad;
                if (hasH[e]) { int lo = lowerB(ref, hm[e] - 1e-9), hi = upperB(ref, hm[e] + 1e-9); r[5] = (lo + 0.5 * (hi - lo)) / ref.length; }
                r[6] = (h2[e] - mn20[e]) / mad; r[7] = lsd[0][e]; r[8] = lsd[1][e]; r[9] = lsd[2][e]; r[10] = lsd[3][e];
                r[11] = lw[e]; r[12] = lw5[e]; r[13] = lh[e]; r[14] = lh5[e];
                r[15] = Math.log1p(Math.abs(f15[e] - b15[e]) / mad); r[16] = (f110[e] - b110[e]) / mad;
                r[36] = hzlag[e]; r[37] = hzlead[e]; r[40] = lsdlag[e]; r[41] = lsdlead[e];
                if (!hasH[e]) for (int j = 0; j < 17; j++) r[j] = Double.NaN;
                for (int j = 0; j < NF; j++) if (Double.isInfinite(r[j])) r[j] = Double.NaN;
            }
        }
        for (int e = 0; e < E; e++) X[e][42] = hasH[e] ? 1 : 0;
        boolean[] hasM = new boolean[E]; boolean anyM = false;
        for (int e = 0; e < E; e++) { hasM[e] = fin(mot[e]); if (e >= ea && e < eb && hasM[e]) anyM = true; }
        double mmed = median(m, ea * EP, eb * EP);
        if (fin(mmed) && anyM) {
            mmed = Math.max(mmed, 1e-5);
            double[] lm = new double[E], lx = new double[E], nact = new double[E], nmd = new double[E]; boolean[] big = new boolean[E], act = new boolean[E];
            for (int e = 0; e < E; e++) {
                lm[e] = Math.log(mot[e] / mmed + 0.1); lx[e] = Math.log(mmax[e] / mmed + 0.1);
                int na = 0, nb = 0; for (int i = e * EP; i < e * EP + EP; i++) if (fin(m[i])) { if (m[i] > 3 * mmed) na++; if (m[i] > 10 * mmed) nb++; }
                nact[e] = hasM[e] ? na : Double.NaN; nmd[e] = hasM[e] ? nm[e] : Double.NaN; big[e] = hasM[e] && nb >= 1; act[e] = hasM[e] && na >= 3;
            }
            double[][] lmw = {wmean(lm, -2, 2), wmean(lm, -5, 5), wmean(lm, -10, 10), wmean(lm, -20, 20), wmean(lm, -60, 60)};
            double[] lx5 = wmax(lx, -5, 5), lx10 = wmax(lx, -10, 10);
            double[] a10 = wmean(nact, -10, 10), d10 = wmean(nmd, -10, 10), a30 = wmean(nact, -30, 30), d30 = wmean(nmd, -30, 30);
            double[][] sb = sinceUntil(big), sa = sinceUntil(act);
            double[] ang = nanArr(E); boolean[] post = new boolean[E];
            for (int e = 1; e < E; e++) {
                double[] p = gm[e], q = gm[e - 1];
                double c = (p[0] * q[0] + p[1] * q[1] + p[2] * q[2]) / (Math.sqrt(p[0] * p[0] + p[1] * p[1] + p[2] * p[2]) * Math.sqrt(q[0] * q[0] + q[1] * q[1] + q[2] * q[2]));
                if (fin(c)) { ang[e] = Math.toDegrees(Math.acos(Math.max(-1.0, Math.min(1.0, c)))); post[e] = ang[e] >= 10.0; }
            }
            double[] lang = new double[E]; for (int e = 0; e < E; e++) lang[e] = Math.log1p(ang[e]);
            double[] lang5 = wmax(lang, -5, 5);
            double[][] sp = sinceUntil(post);
            double[] lmlag = wmean(lm, -10, -3), lmlead = wmean(lm, 3, 10);
            for (int e = 0; e < E; e++) {
                double[] r = X[e];
                r[17] = lm[e]; r[18] = lmw[0][e]; r[19] = lmw[1][e]; r[20] = lmw[2][e]; r[21] = lmw[3][e]; r[22] = lmw[4][e];
                r[23] = lx[e]; r[24] = lx5[e]; r[25] = lx10[e]; r[26] = a10[e] / d10[e]; r[27] = a30[e] / d30[e];
                r[28] = sb[0][e]; r[29] = sb[1][e]; r[30] = sa[0][e]; r[31] = sa[1][e]; r[32] = lang[e]; r[33] = lang5[e]; r[34] = sp[0][e]; r[35] = sp[1][e];
                r[38] = lmlag[e]; r[39] = lmlead[e];
                if (!hasM[e]) { for (int j = 17; j < 36; j++) r[j] = Double.NaN; r[38] = r[39] = Double.NaN; }
                for (int j = 17; j < 40; j++) if (Double.isInfinite(r[j])) r[j] = Double.NaN;
            }
        } else Arrays.fill(hasM, false);
        for (int e = 0; e < E; e++) X[e][43] = hasM[e] ? 1 : 0;
        return X;
    }
    static int lowerB(double[] a, double v) { int lo = 0, hi = a.length; while (lo < hi) { int mm = (lo + hi) >>> 1; if (a[mm] < v) lo = mm + 1; else hi = mm; } return lo; }
    static int upperB(double[] a, double v) { int lo = 0, hi = a.length; while (lo < hi) { int mm = (lo + hi) >>> 1; if (a[mm] <= v) lo = mm + 1; else hi = mm; } return lo; }

    // ------------------------------------------------------------------ MLP
    static double[][] logp(double[][] X, double[] mean, double[] scale, Net[] nets) {
        int E = X.length, d = mean.length; double[][] out = new double[E][4];
        double[] z = new double[d];
        for (int k = 0; k < E; k++) {
            for (int j = 0; j < d; j++) { double x = X[k][j]; z[j] = fin(x) ? Math.max(-ZCAP, Math.min(ZCAP, (x - mean[j]) / scale[j])) : 0.0; }
            for (Net n : nets) {
                int H = n.b1.length; double[] lg = n.b2.clone();
                for (int h = 0; h < H; h++) { double s = n.b1[h]; for (int j = 0; j < d; j++) s += z[j] * n.w1[j][h]; if (s > 0) for (int c = 0; c < 4; c++) lg[c] += s * n.w2[h][c]; }
                double mx = Math.max(Math.max(lg[0], lg[1]), Math.max(lg[2], lg[3])), se = 0;
                for (int c = 0; c < 4; c++) se += Math.exp(lg[c] - mx);
                double ls = Math.log(se);
                for (int c = 0; c < 4; c++) out[k][c] += (lg[c] - mx - ls) / nets.length;
            }
        }
        return out;
    }

    // ------------------------------------------------------------------ stage 2
    static double[][] ultradian(double[] sig, boolean[] valid, Model md) {
        int E = sig.length; double[] co = new double[E], si = new double[E];
        int nok = 0; for (int k = 0; k < E; k++) if (fin(sig[k]) && valid[k]) nok++;
        if (nok < md.minEpochs) return new double[][] {co, si};
        int[] oi = new int[nok]; int c = 0; for (int k = 0; k < E; k++) if (fin(sig[k]) && valid[k]) oi[c++] = k;
        double[] s = new double[E]; int j = 0;
        for (int k = 0; k < E; k++) {
            if (fin(sig[k]) && valid[k]) { s[k] = sig[k]; continue; }
            if (k < oi[0]) { s[k] = sig[oi[0]]; continue; }
            if (k > oi[nok - 1]) { s[k] = sig[oi[nok - 1]]; continue; }
            while (j + 1 < nok && oi[j + 1] <= k) j++;
            s[k] = sig[oi[j]] + (sig[oi[j + 1]] - sig[oi[j]]) * (k - oi[j]) / (double) (oi[j + 1] - oi[j]);
        }
        int h = md.smooth / 2; double[] cs = new double[E + 1]; for (int k = 0; k < E; k++) cs[k + 1] = cs[k] + s[k];
        double[] sm = new double[E]; for (int k = 0; k < E; k++) { int a = Math.max(0, k - h), b = Math.min(E, k + h + 1); sm[k] = (cs[b] - cs[a]) / (b - a); }
        double[] so = new double[nok], to = new double[nok]; double tc = 0, mu = 0;
        for (int i = 0; i < nok; i++) { so[i] = sm[oi[i]]; to[i] = oi[i] * 0.5; tc += to[i]; mu += so[i]; }
        tc /= nok; mu /= nok;
        double vs = 0; for (int i = 0; i < nok; i++) vs += (so[i] - mu) * (so[i] - mu); vs /= nok;
        double bestR2 = -1, bestP = 0; double[] bestB = null;
        int nP = (int) Math.round((md.pmax - md.pmin) / md.pstep) + 1;
        for (int ip = 0; ip < nP; ip++) {
            double P = md.pmin + md.pstep * ip; double[][] G = new double[4][4]; double[] r = new double[4], x = new double[4], cw = new double[nok], sw = new double[nok];
            for (int i = 0; i < nok; i++) {
                double w = 2 * Math.PI * to[i] / P; cw[i] = Math.cos(w); sw[i] = Math.sin(w);
                x[0] = 1; x[1] = to[i] - tc; x[2] = cw[i]; x[3] = sw[i];
                for (int a = 0; a < 4; a++) { r[a] += x[a] * so[i]; for (int b = 0; b < 4; b++) G[a][b] += x[a] * x[b]; }
            }
            double[] beta = SleepStagerV3.solve4(G, r);
            if (beta == null) continue;
            double rm = 0; double[] res = new double[nok];
            for (int i = 0; i < nok; i++) { res[i] = so[i] - (beta[0] + beta[1] * (to[i] - tc) + beta[2] * cw[i] + beta[3] * sw[i]); rm += res[i]; }
            rm /= nok; double rv = 0; for (int i = 0; i < nok; i++) rv += (res[i] - rm) * (res[i] - rm); rv /= nok;
            double r2 = 1 - rv / Math.max(vs, 1e-12);
            if (r2 > bestR2) { bestR2 = r2; bestP = P; bestB = beta; }
        }
        if (bestB == null) return new double[][] {co, si};
        double phi = Math.atan2(-bestB[3], bestB[2]);
        for (int k = 0; k < E; k++) { double ang = 2 * Math.PI * (k * 0.5) / bestP + phi; co[k] = Math.cos(ang); si[k] = Math.sin(ang); }
        return new double[][] {co, si};
    }

    static double[][] secondInputs(double[][] lp, int ea, int eb, boolean[] hasH, boolean[] hasM, Model md) {
        int E = lp.length, nb = BANDS.length, D = 4 + 4 * nb + 8 + 2 + 2; double[][] X = new double[E][D];
        boolean[] valid = new boolean[E]; for (int k = 0; k < E; k++) valid[k] = hasH[k] || hasM[k];
        double[][] cs = new double[E + 1][4]; int[] cn = new int[E + 1];
        for (int k = 0; k < E; k++) { for (int c = 0; c < 4; c++) cs[k + 1][c] = cs[k][c] + (valid[k] ? lp[k][c] : 0.0); cn[k + 1] = cn[k] + (valid[k] ? 1 : 0); }
        double[] mu = new double[4], sd = new double[4]; int np = 0;
        for (int k = ea; k < eb; k++) if (valid[k]) { np++; for (int c = 0; c < 4; c++) mu[c] += Math.exp(lp[k][c]); }
        for (int c = 0; c < 4; c++) mu[c] = np > 0 ? mu[c] / np : Double.NaN;
        for (int k = ea; k < eb; k++) if (valid[k]) for (int c = 0; c < 4; c++) { double d = Math.exp(lp[k][c]) - mu[c]; sd[c] += d * d; }
        for (int c = 0; c < 4; c++) sd[c] = np > 0 ? Math.sqrt(sd[c] / np) : Double.NaN;
        double[][] cyc = {new double[E], new double[E]};
        if (md.ultra) {
            double[] sig = new double[E];
            for (int k = 0; k < E; k++) { double a = lp[k][0], b = lp[k][1], c = lp[k][2], m = Math.max(Math.max(a, b), c); sig[k] = lp[k][3] - (m + Math.log(Math.exp(a - m) + Math.exp(b - m) + Math.exp(c - m))); }
            cyc = ultradian(sig, valid, md);
        }
        for (int k = 0; k < E; k++) {
            double[] r = X[k]; int p = 0;
            for (int c = 0; c < 4; c++) r[p++] = valid[k] ? lp[k][c] : Double.NaN;
            for (int[] bd : BANDS) {
                int a = Math.min(Math.max(k + bd[0], 0), E), b = Math.min(Math.max(k + bd[1] + 1, 0), E); int n = cn[b] - cn[a];
                for (int c = 0; c < 4; c++) r[p++] = n > 0 ? (cs[b][c] - cs[a][c]) / n : Double.NaN;
            }
            for (int c = 0; c < 4; c++) r[p++] = mu[c];
            for (int c = 0; c < 4; c++) r[p++] = sd[c];
            r[p++] = cyc[0][k]; r[p++] = cyc[1][k]; r[p++] = hasH[k] ? 1 : 0; r[p++] = hasM[k] ? 1 : 0;
        }
        return X;
    }

    static int[] decode(double[][] lp, Model md, double[][] postOut) {
        int E = lp.length; int[] lab = new int[E];
        if (md.argmax) { for (int k = 0; k < E; k++) lab[k] = argmax(lp[k]); return lab; }
        double[][] e = new double[E][4], f = new double[E][4], bk = new double[E][4];
        for (int k = 0; k < E; k++) { double mx = Double.NEGATIVE_INFINITY; for (int c = 0; c < 4; c++) { e[k][c] = md.tau * (lp[k][c] - md.alpha * Math.log(md.prior[c])) + md.off[c]; mx = Math.max(mx, e[k][c]); } for (int c = 0; c < 4; c++) e[k][c] = Math.exp(e[k][c] - mx); }
        double s = 0; for (int c = 0; c < 4; c++) { f[0][c] = md.prior[c] * e[0][c]; s += f[0][c]; } for (int c = 0; c < 4; c++) f[0][c] /= s;
        for (int k = 1; k < E; k++) { s = 0; for (int c = 0; c < 4; c++) { double v = 0; for (int q = 0; q < 4; q++) v += f[k - 1][q] * md.trans[q][c]; f[k][c] = v * e[k][c]; s += f[k][c]; } for (int c = 0; c < 4; c++) f[k][c] /= s; }
        for (int c = 0; c < 4; c++) bk[E - 1][c] = 1;
        for (int k = E - 2; k >= 0; k--) { s = 0; for (int q = 0; q < 4; q++) { double v = 0; for (int c = 0; c < 4; c++) v += md.trans[q][c] * e[k + 1][c] * bk[k + 1][c]; bk[k][q] = v; s += v; } for (int q = 0; q < 4; q++) bk[k][q] /= s; }
        for (int k = 0; k < E; k++) { double t = 0; double[] p = new double[4]; for (int c = 0; c < 4; c++) { p[c] = f[k][c] * bk[k][c]; t += p[c]; } for (int c = 0; c < 4; c++) p[c] /= t; lab[k] = argmax(p); if (postOut != null) postOut[k] = p; }
        return lab;
    }
    static int argmax(double[] v) { int b = 0; for (int c = 1; c < v.length; c++) if (v[c] > v[b]) b = c; return b; }

    /** Stage the staged window [a, b) (grid seconds, multiples of 30) of a night; hr in bpm (NaN none), gravity in g (NaN none). */
    static Result stage(Model md, double[] hr, double[] gx, double[] gy, double[] gz, int a, int b) {
        Result r = new Result(); int[] rg = new int[2];
        r.X = features(hr, gx, gy, gz, a, b, rg); r.ea = rg[0]; r.eb = rg[1];
        int E = r.X.length; boolean[] hasH = new boolean[E], hasM = new boolean[E];
        for (int k = 0; k < E; k++) { hasH[k] = r.X[k][42] > 0; hasM[k] = r.X[k][43] > 0; }
        double[][] lp2 = new double[E][4];
        for (Member mb : md.members) {
            double[][] l1 = logp(r.X, mb.mean1, mb.scale1, mb.nets1);
            if (r.lp1 == null) r.lp1 = l1;                          // first member's stage-1 output (parity / debugging)
            double[][] l2 = logp(secondInputs(l1, r.ea, r.eb, hasH, hasM, md), mb.mean2, mb.scale2, mb.nets2);
            for (int k = 0; k < E; k++) for (int c = 0; c < 4; c++) lp2[k][c] += l2[k][c] / md.members.size();
        }
        r.lp2 = Arrays.copyOfRange(lp2, r.ea, r.eb);
        r.post = new double[r.lp2.length][];
        r.label = decode(r.lp2, md, r.post);
        return r;
    }
}
