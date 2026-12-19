package com.noop.mgecg;
// FILE VERSION 0.146.0 (18 Dec 2026): (BATTERY) NEW. EcgDesigns against the Python generator (battery_fixture.txt, made by python3 from ecgplan gen.py / designs.py):
//   the designs the port keeps unchanged (and the originals of the ones it fixes) equal sample for sample (500 Hz track and the undithered 48 kHz 16-bit stream);
//   every beat re-detected at its own time; the cap respected by every design; the ECGV fixes place their events where stated.

import java.io.ByteArrayOutputStream;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class EcgDesignsTest {
    private EcgDesignsTest() {}

    static String sha(byte[] b) throws Exception { StringBuilder s = new StringBuilder(); for (byte x : MessageDigest.getInstance("SHA-256").digest(b)) s.append(String.format("%02x", x & 255)); return s.toString(); }

    /** The originals of the designs the port changes (designs.py parameters). */
    static EcgDesigns.Design orig(String id) {
        EcgDesigns.Design d = new EcgDesigns.Design(); d.id = id; double[] rr;
        switch (id) {
            case "orig_L1_short": rr = EcgDesigns.isolated(1.0, new double[] { -.08, -.14, -.20, -.26, -.32 }, 3, 10, 24); break;
            case "orig_L2_long": rr = EcgDesigns.isolated(1.0, new double[] { .08, .14, .20, .26, .32 }, 3, 10, 24); break;
            case "orig_L3_EL": rr = EcgDesigns.pairs(1.0, new double[] { .10, .18, .26, .34 }, true, 3, 10, 24); break;
            case "orig_L4_LE": rr = EcgDesigns.pairs(1.0, new double[] { .10, .18, .26, .34 }, false, 3, 10, 24); break;
            case "orig_S1_step20p7": rr = EcgDesigns.step(1.0, 0.8, 20.7 + 4, 55); break;
            case "orig_S2_step17p5": rr = EcgDesigns.step(1.0, 0.8, 17.5 + 4, 55); break;
            case "orig_P1_pauses": rr = EcgDesigns.isolated(0.857, new double[] { .3, .6, 1.0, 1.5 }, 8, 10, 24); break;
            case "orig_A1_ampsteps": { rr = EcgDesigns.regular(0.857, 50); double[] a = new double[50]; for (int i = 0; i < 50; i++) a[i] = i < 10 ? 1 : i < 20 ? .5 : i < 30 ? .3 : i < 40 ? .2 : 1; d.amps = a; break; }
            default: return EcgDesigns.get(id);
        }
        d.bt = EcgDesigns.rrToTimes(rr); d.durS = d.bt[d.bt.length - 1] + 2.0; d.playS = d.durS; return d;
    }

    public static void main(String[] a) throws Exception {
        T.suite("EcgDesignsTest");
        List<String> fx = T.lines("app/src/test/java/com/noop/mgecg/battery_fixture.txt");
        int designLines = 0;
        for (String ln : fx) {
            if (ln.startsWith("#") || ln.trim().isEmpty()) continue;
            String[] c = ln.split("\\|");
            if (c[0].equals("RR")) {
                double[] rr = c[1].equals("isolated_1.0_short") ? EcgDesigns.isolated(1.0, new double[] { -.08, -.14, -.20, -.26, -.32 }, 3, 10, 24)
                    : c[1].equals("pairs_1.0_LE") ? EcgDesigns.pairs(1.0, new double[] { .10, .18, .26, .34 }, false, 3, 10, 24)
                    : c[1].equals("step_1.0_0.8_24.7") ? EcgDesigns.step(1.0, 0.8, 24.7, 55) : EcgDesigns.isolated(0.857, new double[] { .3, .6, 1.0, 1.5 }, 8, 10, 24);
                double s = 0; for (double v : rr) s += v;
                T.eq("RR " + c[1] + ": count", Integer.parseInt(c[2]), rr.length);
                T.near("RR " + c[1] + ": sum", Double.parseDouble(c[3]), s, 1e-12);
                T.near("RR " + c[1] + ": first", Double.parseDouble(c[4]), rr[0], 1e-15);
                T.near("RR " + c[1] + ": last", Double.parseDouble(c[5]), rr[rr.length - 1], 1e-15);
                continue;
            }
            if (c[0].equals("APEX")) { T.near("template apex offset (gen.beat)", Double.parseDouble(c[1]), EcgDesigns.apexS(), 1.5e-6); continue; }
            designLines++;
            String id = c[0]; EcgDesigns.Design d = orig(id);
            T.ok(id + ": exists in the port", d != null); if (d == null) continue;
            if (!id.startsWith("orig_")) T.ok(id + ": marked unchanged", !d.changed);
            T.eq(id + ": beats", Integer.parseInt(c[1]), d.bt.length);
            double bs = 0; for (double v : d.bt) bs += v;
            T.near(id + ": sum of beat times", Double.parseDouble(c[2]), bs, 1e-9);
            T.near(id + ": first beat", Double.parseDouble(c[3]), d.bt[0], 1e-12);
            T.near(id + ": last beat", Double.parseDouble(c[4]), d.bt[d.bt.length - 1], 1e-12);
            double[] y = EcgDesigns.track(d.bt, d.amps, d.sec, d.qrsW, 0);
            T.eq(id + ": 500 Hz samples", Integer.parseInt(c[5]), y.length);
            ByteArrayOutputStream bo = new ByteArrayOutputStream(); double s = 0, ss = 0;
            for (double v : y) { long q = Math.round(v * 1e6); for (int i = 0; i < 8; i++) bo.write((int) (q >> (8 * i)) & 255); s += v; ss += v * v; }
            T.eq(id + ": 500 Hz track equals gen.track (SHA-256 of round(mV x 1e6))", c[6], sha(bo.toByteArray()));
            T.near(id + ": 500 Hz sum", Double.parseDouble(c[7]), s, 1e-6);
            T.near(id + ": 500 Hz sum of squares", Double.parseDouble(c[8]), ss, 1e-6);
            EcgDesigns.Signal sg = new EcgDesigns.Signal(d);
            T.eq(id + ": 48 kHz samples", Long.parseLong(c[9]), sg.n48);
            byte[] pcm = new byte[(int) (2 * sg.n48)]; EcgDesigns.pcm16(sg, pcm, (int) sg.n48, 0, null);
            T.eq(id + ": 48 kHz 16-bit stream equals gen.to_wav without dither, sample for sample (SHA-256)", c[10], sha(pcm));
            long sum = 0, sq = 0, mx = 0; for (int i = 0; i < sg.n48; i++) { int v = (short) ((pcm[2 * i] & 255) | (pcm[2 * i + 1] << 8)); sum += v; sq += (long) v * v; mx = Math.max(mx, Math.abs(v)); }
            T.eq(id + ": 48 kHz sum", Long.parseLong(c[11]), sum); T.eq(id + ": 48 kHz sum of squares", Long.parseLong(c[12]), sq); T.eq(id + ": 48 kHz max", Long.parseLong(c[13]), mx);
            int k0 = Integer.parseInt(c[14]); String[] smp = c[15].split(","); StringBuilder got = new StringBuilder();
            for (int i = 0; i < smp.length; i++) { int v = (short) ((pcm[2 * (k0 + i)] & 255) | (pcm[2 * (k0 + i) + 1] << 8)); got.append(i == 0 ? "" : ",").append(v); }
            T.eq(id + ": 16 samples at the first R", c[15], got.toString());
        }
        T.eq("fixture: 14 design lines", 14, designLines);

        // every design: identity, purpose, rules, cap, beats re-detected at their own time
        Map<String, EcgDesigns.Design> all = EcgDesigns.all();
        T.ok("at least 30 fixed designs (" + all.size() + ")", all.size() >= 30);
        List<EcgDesigns.Design> check = new ArrayList<>(all.values());
        check.add(EcgDesigns.detector(0.42)); check.add(EcgDesigns.refractory(240)); check.add(EcgDesigns.hrvFilter(0.30)); check.add(EcgDesigns.result6(10.9, 5, true));
        check.add(EcgDesigns.afBisect(0.12, 0.0)); check.add(EcgDesigns.nRegular(842)); check.add(EcgDesigns.nStep(21.6, EcgDesigns.O_NOM)); check.add(EcgDesigns.placed("N1END", 30288, 0.856, 2.0, -18.2)); check.add(EcgDesigns.placed("G7T", 6556, 0.4, 2.0, -18.2));
        Map<String, Integer> ids = new HashMap<>();
        for (EcgDesigns.Design d : check) {
            ids.put(d.id, ids.containsKey(d.id) ? ids.get(d.id) + 1 : 1);
            T.ok(d.id + ": purpose and rules", d.purpose.length() > 20 && d.rules.length > 0 && !d.title.isEmpty());
            if (!d.audio) { T.ok(d.id + ": cue-only step has no sound", d.bt.length == 0 && d.tones.isEmpty()); continue; }
            EcgDesigns.Signal sg = new EcgDesigns.Signal(d);
            double pk = EcgDesigns.peakFs(sg);
            T.ok(d.id + ": peak " + String.format("%.5f", pk) + " FS within the cap " + EcgDesigns.CAP + " (with 1 LSB of dither)", pk + 1.0 / 32767 <= EcgDesigns.CAP);
            T.ok(d.id + ": sound at all", pk > 0.00005);
            if (d.bt.length == 0) continue;
            // apex of every beat at its own time (48 kHz, before quantising), parabolic: within half a sample; second peaks closer than 60 ms and noise bursts excepted
            double ap = EcgDesigns.apexS(); int bad = 0, tested = 0; double worst = 0;
            for (int i = 0; i < d.bt.length; i++) {
                double[] sc = d.sec != null && i < d.sec.length ? d.sec[i] : null;
                if (sc != null && sc[0] != 0 && Math.abs(sc[1]) < 0.06) continue;
                if (d.qrsW != null && i < d.qrsW.length && d.qrsW[i] != 1) continue;
                boolean inNoise = false; for (double[] z : d.noise) if (d.bt[i] > z[0] - 0.1 && d.bt[i] < z[1] + 0.1) inNoise = true; if (inNoise) continue;
                if (i + 1 < d.bt.length && d.bt[i + 1] - d.bt[i] < 0.25) continue;
                double want = (EcgDesigns.LEAD_S + apexOf(d, i)) * EcgDesigns.SR; long c0 = Math.round(want);
                long best = c0; double bv = -1e9; for (long k = c0 - 96; k <= c0 + 96; k++) { double v = sg.mv48(k); if (v > bv) { bv = v; best = k; } }
                double ym = sg.mv48(best - 1), y0 = sg.mv48(best), yp = sg.mv48(best + 1), den = ym - 2 * y0 + yp, frac = den == 0 ? 0 : 0.5 * (ym - yp) / den;
                double err = best + frac - want; worst = Math.max(worst, Math.abs(err)); tested++; if (Math.abs(err) > 0.5) bad++;
            }
            T.ok(d.id + ": every beat's R apex within 0.5 sample at 48 kHz of the analytic signal's (" + tested + " beats, worst " + String.format("%.3f", worst) + ")", bad == 0 && tested > 0);
            // independent re-detection on the 16-bit stream decimated to 500 Hz: 5-25 Hz band, local maxima, adaptive threshold (40 % of the local beat height): each truth beat found once within 12 ms
            if (d.sec == null && d.noise.isEmpty() && d.qrsW == null) {
                int n500 = (int) (sg.n48 / EcgDesigns.UP); double[] z = new double[n500];
                for (int i = 0; i < n500; i++) z[i] = Math.rint(sg.mv48((long) i * EcgDesigns.UP) * EcgDesigns.FS_PER_MV * 32767) / 32767.0 / EcgDesigns.FS_PER_MV;
                double[] f = ProDsp.filtfilt(z, ProDsp.bandPass(5, 25, EcgDesigns.FS)); int found = 0, extra = 0;
                List<Integer> pk2 = new ArrayList<>();
                for (int i = 1; i + 1 < n500; i++) {
                    if (!(f[i] > f[i - 1] && f[i] >= f[i + 1])) continue;
                    double loc = 0; for (int j = Math.max(0, i - 200); j < Math.min(n500, i + 200); j++) loc = Math.max(loc, f[j]);
                    if (f[i] >= 0.4 * loc && loc > 0) pk2.add(i);
                }
                for (double b : d.bt) { double want = (EcgDesigns.LEAD_S + b) * EcgDesigns.FS; int hit = 0; for (int p : pk2) if (Math.abs(p - want) <= 6) hit++; if (hit == 1) found++; }
                for (int p : pk2) { boolean near = false; for (double b : d.bt) if (Math.abs(p - (EcgDesigns.LEAD_S + b) * EcgDesigns.FS) <= 6) near = true; if (!near) extra++; }
                T.ok(d.id + ": every beat re-detected once from the 16-bit stream (" + found + " of " + d.bt.length + ", extra " + extra + ")", found == d.bt.length && extra == 0);
            }
        }
        for (Map.Entry<String, Integer> e : ids.entrySet()) T.eq("design id unique: " + e.getKey(), 1, e.getValue());

        // ECGV fixes: events where stated
        double lo = EcgDesigns.T_WIN_LO, n1hi = EcgDesigns.T_N1_HI, b30 = EcgDesigns.T_B30_HI;
        T.near("window track range starts at B max - MS0 - LEAD - o_lo", 7.1 - 0.541 - 1 - 0, lo, 1e-9);
        for (String id : new String[] { "S1_step20p7", "S2_step17p5" }) {
            EcgDesigns.Design d = all.get(id); double want = id.startsWith("S1") ? 20.7 : 17.5; double[] bt = d.bt; int first08 = -1;
            for (int i = 0; i + 1 < bt.length; i++) if (Math.abs(bt[i + 1] - bt[i] - 0.8) < 1e-6) { first08 = i; break; }
            double st = EcgDesigns.strapAt(bt[first08], EcgDesigns.O_NOM);
            T.ok(id + ": the 800 ms intervals start at the first beat at or after strap " + want + " s (at " + String.format("%.3f", st) + ")", st >= want - 1e-9 && st < want + 1.0);
            T.ok(id + ": marked changed (ECGV sign fix)", d.changed);
        }
        // S1 splits the window ends at o = O_NOM, S2 does not (N by floor on the exact beats, B = first beat after 6.55 s)
        T.eq("S1 at o 2: N over [B, 30.289) = 30", 30, nOf(all.get("S1_step20p7").bt, 2.0, false)); T.eq("S1 at o 2: N over [B, B + 30] = 37", 37, nOf(all.get("S1_step20p7").bt, 2.0, true));
        T.eq("S2 at o 2: N over [B, 30.289) = 37", 37, nOf(all.get("S2_step17p5").bt, 2.0, false)); T.eq("S2 at o 2: N over [B, B + 30] = 37", 37, nOf(all.get("S2_step17p5").bt, 2.0, true));
        // Q2 splits floor-8 from round-2 (across o 0..4 s): floor on 8-ms beats always 35, round on 2-ms beats 36 on at least half the offsets; Q1 gives 35 under both
        int q2f = 0, q2r = 0, q1f = 0, q1r = 0, tot = 0;
        for (double o = 0; o <= 4.0001; o += 0.05) { tot++; if (nGrid(all.get("Q2_rr845").bt, o, 8, true) == 35) q2f++; if (nGrid(all.get("Q2_rr845").bt, o, 2, false) == 36) q2r++; if (nGrid(all.get("Q1_rr859").bt, o, 8, true) == 35) q1f++; if (nGrid(all.get("Q1_rr859").bt, o, 2, false) == 35) q1r++; }
        T.eq("Q2: floor on 8-ms beats = 35 at every offset", tot, q2f); T.ok("Q2: round on 2-ms beats = 36 on at least half the offsets (" + q2r + " of " + tot + ")", 2 * q2r >= tot);
        T.eq("Q1: floor-8 = 35 at every offset", tot, q1f); T.eq("Q1: round-2 = 35 at every offset (Q1 alone cannot split them)", tot, q1r);
        for (String id : new String[] { "L1_short", "L2_long", "L3_EL", "L4_LE" }) {
            EcgDesigns.Design d = all.get(id); double[] bt = d.bt; int nev = 0; boolean in = true;
            for (int i = 0; i + 1 < bt.length; i++) if (Math.abs(bt[i + 1] - bt[i] - 1.0) > 0.05) { nev++; if (bt[i] < lo - 1e-9 || bt[i + 1] > n1hi + 1e-9) in = false; }
            T.ok(id + ": all " + nev + " off intervals inside [B, 30.289) for o 0..4 s (track " + String.format("%.2f-%.2f", lo, n1hi) + ")", in && nev >= 5);
        }
        { EcgDesigns.Design d = all.get("P1_pauses"); double[] bt = d.bt; int nev = 0; boolean in = true;
          for (int i = 0; i + 1 < bt.length; i++) if (bt[i + 1] - bt[i] > 0.857 * 1.05) { nev++; if (bt[i] < lo - 1e-9 || bt[i + 1] > b30 + 1e-9) in = false; }
          T.ok("P1: the 1.3 / 1.6 / 2.0 / 2.5 x pauses all inside [B, B + 30] for o 0..4 s", in && nev == 4); }
        { EcgDesigns.Design d = all.get("A1_ampsteps"); int f = -1, l = -1; for (int i = 0; i < d.bt.length; i++) if (d.amp(i) == 0.2) { if (f < 0) f = i; l = i; }
          T.ok("A1: the x0.2 block (10 beats) inside [B, B + 30] for o 0..4 s", l - f == 9 && d.bt[f] >= lo && d.bt[l] <= b30); }
        double[][] tgt = { { 1.8 }, { 1.0 }, { 0.45 } }; int fi = 0;
        for (String id : new String[] { "F1_cv20_sd1hi", "F2_cv20_iid", "F3_cv20_sd2hi" }) {
            EcgDesigns.Design d = all.get(id); double[] bt = d.bt, rr = new double[bt.length - 1]; for (int i = 0; i < rr.length; i++) rr[i] = bt[i + 1] - bt[i];
            int[] w = EcgDesigns.windowIntervals(bt, EcgDesigns.O_NOM); double[] wr = new double[w.length]; for (int i = 0; i < w.length; i++) wr[i] = rr[w[i]];
            T.near(id + ": CV inside the nominal window = 0.20", 0.20, EcgDesigns.cv(wr), 1e-9);
            double[] q = EcgDesigns.sd12(wr); double ratio = q[0] / q[1];
            T.ok(id + ": SD1/SD2 inside the window " + String.format("%.2f", ratio) + " within 15 % of " + tgt[fi][0], Math.abs(Math.log(ratio / tgt[fi][0])) < Math.log(1.15));
            double mn = 9; for (double v : rr) mn = Math.min(mn, v); T.ok(id + ": shortest interval 0.36 s or more", mn >= 0.36);
            T.ok(id + ": window holds 30 or more intervals", w.length >= 30); fi++;
        }
        { EcgDesigns.Design d = all.get("F4_cvladder"); double[] bt = d.bt; double[] b1 = new double[25], b2 = new double[25], b3 = new double[25];
          for (int i = 0; i < 25; i++) { b1[i] = bt[i + 1] - bt[i]; b2[i] = bt[i + 26] - bt[i + 25]; b3[i] = bt[i + 51] - bt[i + 50]; }
          T.near("F4: block 1 CV 0.06", 0.06, EcgDesigns.cv(b1), 1e-9); T.near("F4: block 2 CV 0.10", 0.10, EcgDesigns.cv(b2), 1e-9); T.near("F4: block 3 CV 0.14", 0.14, EcgDesigns.cv(b3), 1e-9); }
        // the parametric designs
        { EcgDesigns.Design d = EcgDesigns.result6(10.9, 5, true); double[] bt = d.bt; int in = 0, late = 0;
          for (int i = 0; i + 1 < bt.length; i++) { double r = bt[i + 1] - bt[i]; if (Math.abs(r - 1.0) > 0.05) { if (bt[i] >= lo && bt[i + 1] <= n1hi) in++; else if (EcgDesigns.strapAt(bt[i], 0) > 30.289 && EcgDesigns.strapAt(bt[i + 1], 4) <= 36.5 + 1e-9) late++; } }
          T.eq("result6(10.9 %, 5, extra): 5 off intervals inside [B, 30.289) for o 0..4", 5, in); T.eq("result6: the extra one between 30.289 and B + 30 for o 0..4", 1, late); }
        { EcgDesigns.Design d = EcgDesigns.placed("N1END", 30288, 0.856, 2.0, -18.2); double ap = EcgDesigns.apexS(); double best = 1e9;
          for (double b : d.bt) best = Math.min(best, Math.abs(1000 * EcgDesigns.strapAt(b + ap, 2.0) - 18.2 - 30288));
          T.ok("placed(N1END, 30288): a beat's fiducial at 30288 ms at o 2 (off by " + String.format("%.4f", best) + " ms)", best < 0.001); T.ok("placed: this phone only", d.thisPhoneOnly); }
        { EcgDesigns.Design d = EcgDesigns.detector(0.42); T.ok("detector(0.42): every 2nd beat at 0.42", d.amp(1) == 0.42 && d.amp(2) == 1 && d.amp(3) == 0.42); }
        { EcgDesigns.Design d = EcgDesigns.hrvFilter(0.30); double r0 = d.bt[1] - d.bt[0], r1 = d.bt[2] - d.bt[1]; T.near("hrvFilter(0.30): |dRR| = 0.30 x 857 ms", 0.30 * 0.857, Math.abs(r1 - r0), 1e-9); }

        // lead trim moves the stream by whole samples, inside the silence only
        { EcgDesigns.Signal sg = new EcgDesigns.Signal(all.get("Q1_rr859")); float[] p0 = new float[4800], p1 = new float[4800];
          EcgDesigns.fill48(sg, p0, 4800, 48000 + 480, null); sg.off48 = 480; EcgDesigns.fill48(sg, p1, 4800, 48000, null); boolean same = true; for (int i = 0; i < 4800; i++) if (p0[i] != p1[i]) same = false;
          T.ok("lead trim: off48 = 480 plays sample k + 480 at k", same); sg.off48 = 0; T.ok("silence left at the start ~ 1 s lead + 0.6 - 0.4", Math.abs(sg.silenceLeftS(0) - 1.2) < 1e-9); }
        { EcgDesigns.Signal sg = new EcgDesigns.Signal(all.get("Q1_rr859")); float[] p = new float[48000]; EcgDesigns.fill48(sg, p, 48000, 0, new java.util.Random(7)); double mx = 0, m = 0; for (float v : p) { mx = Math.max(mx, Math.abs(v)); m += v; }
          T.ok("dither: the silent lead stays within +-1 LSB", mx <= 1.0 / 32767 + 1e-9); T.ok("dither: mean about 0", Math.abs(m / 48000) < 2e-6); }
        System.exit(T.done());
    }

    /** The analytic signal (sum of gen.beat over the beats near t), mV. */
    static double analytic(EcgDesigns.Design d, double t) {
        double y = 0;
        for (int k = 0; k < d.bt.length; k++) {
            if (!(t > d.bt[k] - 0.4 && t < d.bt[k] + 0.7)) continue;
            double[] sc = d.sec != null && k < d.sec.length ? d.sec[k] : null; double q = d.qrsW == null || k >= d.qrsW.length ? 1 : d.qrsW[k];
            y += EcgDesigns.beat(t - d.bt[k], d.amp(k), sc == null ? 0 : sc[0], sc == null ? .3 : sc[1], sc == null ? .01 : sc[2], q);
        }
        return y;
    }
    /** Track second of beat i's R apex in the analytic signal (golden-section search within 3 ms of the template apex). */
    static double apexOf(EcgDesigns.Design d, int i) {
        double a = d.bt[i] + EcgDesigns.apexS() - 0.003, b = d.bt[i] + EcgDesigns.apexS() + 0.003, g = (Math.sqrt(5) - 1) / 2;
        for (int it = 0; it < 80; it++) { double c = b - g * (b - a), e = a + g * (b - a); if (analytic(d, c) > analytic(d, e)) b = e; else a = c; }
        return 0.5 * (a + b);
    }

    /** N = floor(30000 / median RR) over [B, 30.289) or [B, B + 30] (strap s), B = first beat after 6.55 s, exact beat times at offset o. */
    static int nOf(double[] bt, double o, boolean b30) {
        List<Double> s = new ArrayList<>(); double B = -1; for (double b : bt) { double t = EcgDesigns.strapAt(b, o); if (B < 0 && t > 6.55) B = t; }
        double hi = b30 ? B + 30 : 30.289; for (double b : bt) { double t = EcgDesigns.strapAt(b, o); if (t >= B && t < hi) s.add(t); }
        double[] rr = new double[s.size() - 1]; for (int i = 0; i < rr.length; i++) rr[i] = s.get(i + 1) - s.get(i);
        return (int) Math.floor(30.0 / ProDsp.median(rr) + 1e-9);
    }
    /** N on a beat grid of g ms (beats rounded to it), floor or round, window [B, 30.289). */
    static int nGrid(double[] bt, double o, int g, boolean floor) {
        List<Double> s = new ArrayList<>(); double B = -1;
        for (double b : bt) { double t = Math.rint(EcgDesigns.strapAt(b, o) * 1000 / g) * g; if (B < 0 && t > 6550) B = t; if (B >= 0 && t >= B && t < 30289) s.add(t); }
        double[] rr = new double[s.size() - 1]; for (int i = 0; i < rr.length; i++) rr[i] = s.get(i + 1) - s.get(i);
        double v = 30000.0 / ProDsp.median(rr); return floor ? (int) Math.floor(v + 1e-9) : (int) Math.round(v);
    }
}
