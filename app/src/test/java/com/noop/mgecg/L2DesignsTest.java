package com.noop.mgecg;

// FILE VERSION 0.147.0 (19 Dec 2026): (L2) NEW. The twelve ECGLAB D4 / ECGH10B designs: each is generated and its R-R pattern and amplitudes checked EXACTLY against the parameters of
//   the reports (detector ratios, the small 2nd beat after B, the 0.8 x R second peak, the period-5 long-short |dRR| ladder, the alternans step, long-only result-6 intervals in the
//   window, the 857 -> 1000 ms step at strap 15 s, the 150-bpm lattice shift, short / long / paired D119 intervals, jitter and prematures at matched CV, the HR-byte intervals, the
//   drop-rule ratios 1.25-1.32 / 0.75-0.68); every design names its HypothesisBank item and the new items exist; battery session 8 plays them. Synthetic data only.

import java.util.Map;

public final class L2DesignsTest {
    private L2DesignsTest() {}

    static double[] rr(EcgDesigns.Design d) { double[] r = new double[d.bt.length - 1]; for (int i = 0; i < r.length; i++) r[i] = d.bt[i + 1] - d.bt[i]; return r; }
    static boolean near(double a, double b) { return Math.abs(a - b) < 1e-9; }

    public static void main(String[] a) throws Exception {
        T.suite("L2DesignsTest");
        Map<String, EcgDesigns.Design> l2 = EcgDesigns.l2();
        T.eq("twelve designs (11 ECGLAB + ECGH10B's)", 12, l2.size());
        HypothesisBank b = HypothesisBank.seeded();
        for (EcgDesigns.Design d : l2.values()) {
            T.ok(d.id + ": in the battery's design list (all())", EcgDesigns.all().containsKey(d.id) && EcgDesigns.get(d.id) == EcgDesigns.all().get(d.id));
            boolean named = d.rules.length > 0; for (String r : d.rules) named &= b.item(r) != null;
            T.ok(d.id + ": names a HypothesisBank item that exists (" + String.join(",", d.rules) + ")", named);
            T.ok(d.id + ": purpose cites its report", d.purpose.contains("ECGLAB") || d.purpose.contains("ECGH10B"));
        }
        // DET
        EcgDesigns.Design det = l2.get("L2_DET_a038"); double[] r = rr(det); boolean reg = true; for (double v : r) reg &= near(v, 0.857);
        boolean amp = true; for (int i = 0; i < det.bt.length; i++) amp &= det.amp(i) == (i % 2 == 1 ? 0.38 : 1.0);
        T.ok("DET: 70 bpm (857 ms), every 2nd beat at 0.38 x R", reg && amp && det.bt.length == 61);
        for (double x : new double[] { 0.41, 0.44, 0.47 }) { EcgDesigns.Design dx = EcgDesigns.l2Det(x, false); T.ok("DET ladder " + x + ": alternate ratio", dx.amp(1) == x && dx.amp(2) == 1.0 && dx.amp(3) == x); }
        EcgDesigns.Design ds = EcgDesigns.l2Det(0.40, true); int small = 0; for (int i = 0; i < ds.bt.length; i++) if (ds.amp(i) != 1.0) { small++; T.ok("DET single: beat " + i + " is every 8th at 0.40", i % 8 == 7 && ds.amp(i) == 0.40); }
        T.eq("DET single: 7 small beats in 61", 7, small);
        // search-back
        EcgDesigns.Design sb = l2.get("L2_SB_rr0857"); double tb = EcgDesigns.trackAt(EcgDesigns.B_NOM_S, EcgDesigns.O_NOM); int iB = 0; while (sb.bt[iB] <= tb) iB++;
        int sm = -1; for (int i = 0; i < sb.bt.length; i++) if (sb.amp(i) != 1.0) { T.ok("search-back: one small beat only", sm < 0); sm = i; }
        T.ok("search-back: the 2nd beat after nominal B at 0.45, regular 857 ms", sm == iB + 2 && sb.amp(sm) == 0.45 && near(rr(sb)[5], 0.857) && near(sb.events[0], sb.bt[sm]));
        T.ok("search-back: rr 700 / 1000 makers", near(rr(EcgDesigns.l2SearchBack(700))[3], 0.700) && near(rr(EcgDesigns.l2SearchBack(1000))[3], 1.000));
        // refractory
        EcgDesigns.Design rf = l2.get("L2_REFR_d150"); boolean sec = true; for (double[] s : rf.sec) sec &= s[0] == 0.8 && near(s[1], 0.150) && s[2] == 0.010;
        T.ok("REFR: a 0.8 x R second peak 150 ms after every beat, 60 bpm", sec && near(rr(rf)[0], 1.0));
        for (double dm : new double[] { 200, 250, 300, 350 }) T.ok("REFR ladder " + dm + " ms", near(EcgDesigns.l2Refr(dm).sec[3][1], dm / 1000.0));
        // HRV filter
        double[] hr = rr(l2.get("L2_HRVF_186s")); boolean pat = true; int k = 0;
        for (double x : EcgDesigns.L2_HRVF_X) for (int p = 0; p < EcgDesigns.L2_HRVF_PERIODS; p++) for (int j = 0; j < 5; j++) { double want = j == 3 ? 0.857 * (1 + x / 2) : j == 4 ? 0.857 * (1 - x / 2) : 0.857; pat &= near(hr[k++], want); }
        T.ok("HRVF: period 5 {N, N, N, L, S}, |L - S| = x 857 ms, x 0.31 / 0.32 / 0.33 / 0.34, 11 periods each", pat);
        T.near("HRVF: the long-short |dRR| of the 0.33 block = 0.33 x 857 ms", 0.33 * 0.857, hr[2 * 55 + 3] - hr[2 * 55 + 4], 1e-9);
        double dur = l2.get("L2_HRVF_186s").bt[l2.get("L2_HRVF_186s").bt.length - 1]; T.ok("HRVF: about 186 s of pattern (" + Math.round(dur) + " s)", dur > 180 && dur < 196);
        // HRV window
        double[] hw = rr(l2.get("L2_HRVW_step")); boolean st = true; for (int i = 0; i < hw.length; i++) st &= near(hw[i], i < 40 ? 0.857 : 0.857 + (i % 2 == 0 ? 0.05 : -0.05));
        T.ok("HRVW: regular 40 intervals, then alternans +-50 ms; the event at the step beat", st && near(l2.get("L2_HRVW_step").events[0], l2.get("L2_HRVW_step").bt[40]));
        // result 6 long only
        EcgDesigns.Design r6 = l2.get("L2_RES6_l150_k4"); double[] r6r = rr(r6); int longs = 0; boolean onlyLong = true;
        for (double v : r6r) { if (!near(v, 1.0)) { longs++; onlyLong &= near(v, 1.15); } }
        T.ok("RES6: exactly 4 isolated intervals 15 % long, no short / compensatory one", longs == 4 && onlyLong);
        boolean inWin = true; for (double e : r6.events) inWin &= e >= EcgDesigns.T_WIN_LO && e + 1.15 <= EcgDesigns.T_N1_HI; T.ok("RES6: every event inside [B, 30.289) for o 0-4 s", inWin);
        for (int c : new int[] { 3, 5, 6 }) { int n = 0; for (double v : rr(EcgDesigns.l2Res6(15, c, false))) if (!near(v, 1.0)) n++; T.eq("RES6 count " + c, c, n); }
        int nx = 0; for (double v : rr(EcgDesigns.l2Res6(15, 4, true))) if (!near(v, 1.0)) nx++; T.eq("RES6 4 + 1 late", 5, nx);
        for (double tp : new double[] { 10.6, 11.0, 11.4 }) { boolean ok = true; for (double v : rr(EcgDesigns.l2Res6(tp, 4, false))) ok &= near(v, 1.0) || near(v, 1 + tp / 100); T.ok("RES6 t ladder " + tp + " %", ok); }
        // N rule
        EcgDesigns.Design nr = l2.get("L2_NRULE_857to1000"); double ts = EcgDesigns.trackAt(15.0, EcgDesigns.O_NOM); boolean nst = true;
        for (int i = 0; i + 1 < nr.bt.length; i++) nst &= near(nr.bt[i + 1] - nr.bt[i], nr.bt[i] < ts ? 0.857 : 1.0);
        T.ok("NRULE: 857 ms before strap 15 s, 1000 ms after", nst && near(nr.events[0], ts));
        // T0 / Lp
        EcgDesigns.Design t0 = l2.get("L2_T0LP_p000"), t1 = EcgDesigns.l2T0(100);
        T.ok("T0 / Lp: 150 bpm regular (400 ms), the lattice shifted 100 ms by the maker", near(rr(t0)[7], 0.4) && near(t1.bt[0] - t0.bt[0], 0.1) && t0.bt.length == 141);
        // D119
        double[] dsr = rr(l2.get("L2_D119_short")); java.util.List<Double> offs = new java.util.ArrayList<>(); for (double v : dsr) if (!near(v, 0.857)) offs.add(v);
        T.ok("D119 short: isolated 15 / 20 / 25 / 30 % short intervals, the next one 857 (non-compensatory)", offs.size() == 4 && near(offs.get(0), 0.857 * 0.85) && near(offs.get(3), 0.857 * 0.70) && near(dsr[5], 0.857 * 0.85) && near(dsr[6], 0.857));
        double[] dl = rr(EcgDesigns.l2D119("long")); T.ok("D119 long: +15 % first", near(dl[5], 0.857 * 1.15) && near(dl[6], 0.857));
        double[] sl = rr(EcgDesigns.l2D119("SL")); T.ok("D119 SL: short-long pair at 20 %", near(sl[5], 0.857 * 0.8) && near(sl[6], 0.857 * 1.2));
        double[] lsr = rr(EcgDesigns.l2D119("LS")); T.ok("D119 LS: long-short pair at 20 %", near(lsr[5], 0.857 * 1.2) && near(lsr[6], 0.857 * 0.8));
        // AF
        T.near("AF jitter: CV 0.15 exactly over the 60 intervals", 0.15, EcgDesigns.cv(rr(l2.get("L2_AF_cv015"))), 1e-9);
        for (double cv : new double[] { 0.13, 0.17 }) T.near("AF jitter CV " + cv, cv, EcgDesigns.cv(rr(EcgDesigns.l2Af(cv, false))), 1e-9);
        EcgDesigns.Design pre = EcgDesigns.l2Af(0.15, true); double[] pr = rr(pre); int np = 0; for (double v : pr) if (v < 0.857 - 1e-9) np++;
        T.near("AF prematures: matched CV 0.15", 0.15, EcgDesigns.cv(pr), 1e-9); T.eq("AF prematures: 8 premature beats", 8, np);
        // HR byte
        T.ok("HRB: regular 849 ms (70.67 bpm); 851 ms by the maker", near(rr(l2.get("L2_HRB_rr0849"))[10], 0.849) && near(rr(EcgDesigns.l2HrByte(851, false))[10], 0.851));
        EcgDesigns.Design hs = EcgDesigns.l2HrByte(849, true); double t25 = EcgDesigns.trackAt(25.0, EcgDesigns.O_NOM); boolean hst = true; for (int i = 0; i + 1 < hs.bt.length; i++) hst &= near(hs.bt[i + 1] - hs.bt[i], hs.bt[i] < t25 ? 0.849 : 0.800);
        T.ok("HRB step: 800 ms from strap 25 s", hst);
        // drop rule p
        double[] dp = rr(l2.get("L2_P_drop")); java.util.List<Double> ratios = new java.util.ArrayList<>(); for (double v : dp) if (!near(v, 0.857)) ratios.add(v / 0.857);
        boolean rat = ratios.size() == 16; for (int i = 0; i < 8 && rat; i++) rat &= Math.abs(ratios.get(i) - EcgDesigns.L2_P_LONG[i]) < 1e-9 && Math.abs(ratios.get(8 + i) - EcgDesigns.L2_P_SHORT[i]) < 1e-9;
        T.ok("HRVP (ECGH10B): ratios 1.25-1.32 then 0.75-0.68, each isolated (5 normal beats apart)", rat && near(dp[5], 0.857 * 1.25) && near(dp[6], 0.857));
        // bank and battery
        T.ok("bank: the new items (SEARCHB, HRVWIN, HRBYTE, D119, HRVP) with candidates; the 0.146.0 items kept", b.item("SEARCHB").cands.size() == 2 && b.item("HRVWIN").cands.size() == 3 && b.item("HRBYTE").cands.size() == 3 && b.item("D119").cands.size() == 3 && b.item("HRVP").cands.size() == 8
                && b.item("DET") != null && b.item("RES6") != null && b.item("G7T") != null && b.item("ID119_N") != null);
        T.ok("audit L2: HRVF is the pair family, HRVP the RR-ratio family; both HRV-filter designs test both", b.item("HRVP").title.contains("RR-ratio family") && java.util.Arrays.asList(l2.get("L2_HRVF_186s").rules).containsAll(java.util.Arrays.asList("HRVF", "HRVP"))
                && java.util.Arrays.asList(l2.get("L2_P_drop").rules).containsAll(java.util.Arrays.asList("HRVP", "HRVF")));
        EcgBattery.Session s8 = EcgBattery.session(8);
        T.ok("battery: session 8 plays the twelve designs, under 25 minutes (" + String.format("%.1f", EcgBattery.minutes(s8)) + ")", s8 != null && s8.steps.size() == 12 && EcgBattery.minutes(s8) <= 25.0);
        System.exit(T.done());
    }
}
