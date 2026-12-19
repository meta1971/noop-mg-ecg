package com.noop.mgecg;
// FILE VERSION 0.146.0 (18 Dec 2026): (BATTERY) NEW. BatteryScore and CrossChecks.own119 / ids119 on synthetic strap records: a design written into R16 frames at a known lag
//   (and a known strap rule for N, n1 and B), its 118 / 119 built by the identities. The scorer finds the lag to the sample, the lead-on index, G7, aligns the truth to B, checks
//   the identities, writes the census, and drops exactly the candidates the synthetic strap contradicts.

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.zip.CRC32;

public final class BatteryScoreTest {
    private BatteryScoreTest() {}

    static void le16(byte[] b, int o, int v) { b[o] = (byte) v; b[o + 1] = (byte) (v >> 8); }
    static void le32(byte[] b, int o, long v) { for (int i = 0; i < 4; i++) b[o + i] = (byte) (v >> (8 * i)); }
    static void f32(byte[] b, int o, float v) { le32(b, o, Float.floatToIntBits(v) & 0xFFFFFFFFL); }

    /** One R16 frame (1,584 B, CRC good). */
    static byte[] frame(long counter, int n, int[] smp, int from, boolean contact, int q, int res, int prog, int mask, int hr, int hrv) {
        byte[] f = new byte[1584]; f[0] = (byte) 0xAA; f[1] = 1; le16(f, 2, 1576); f[8] = 0x2B;
        le32(f, 11, counter); le32(f, 15, 1797300000L + counter); le16(f, 19, 0);
        f[21] = (byte) q; f[23] = (byte) res; f[24] = 1; f[25] = (byte) prog; f[26] = (byte) mask; f[27] = (byte) hr; le16(f, 29, hrv); le16(f, 32, n);
        for (int i = 0; i < n; i++) { int v = smp[from + i] & 0x3FFFF; f[34 + 3 * i] = (byte) ((contact ? 0x80 : 0) | ((v >> 16) & 3)); f[35 + 3 * i] = (byte) (v >> 8); f[36 + 3 * i] = (byte) v; }
        CRC32 c = new CRC32(); c.update(f, 8, 1584 - 12); le32(f, 1580, c.getValue()); return f;
    }

    static final class Syn { List<byte[]> f16 = new ArrayList<>(); byte[] e118, e119; long B, A, N, n1, n2; double[] fid; int L; }

    /** The design at lag L (stream samples of track 0) in a record of secs seconds, the strap's fiducials = our mapping + offMs, its rule: B = first beat > 6550 (G7), N = nfn(30000 / median)
     *  on 8-ms beats in [B, 30289), n1 = beats in [B, E), D = 1. */
    static Syn make(EcgDesigns.Design d, int L, int secs, double offMs, boolean roundN, double E, long seed) {
        Syn s = new Syn(); s.L = L; double[] y = EcgDesigns.render(d); java.util.Random r = new java.util.Random(seed);
        int N0 = 245, total = N0 + 500 * (secs - 1); int[] smp = new int[total];
        int played = Math.min(y.length, (int) Math.round(d.playS * 500));      // the audio stops after playS, as the real playback does
        for (int k = 0; k < total; k++) { int i = k - L; double v = i >= 0 && i < played ? y[i] : 0; smp[k] = (int) Math.round(v * EcgDesigns.COUNTS_PER_MV + 30 * r.nextGaussian()); }
        long f1 = 5000; int pos = 0;
        for (int sct = 0; sct < secs; sct++) {
            int n = sct == 0 ? N0 : 500; int prog = sct < 7 ? 0 : Math.min(100, (sct - 6) * 100 / 30); int q = sct < 2 ? 1 : sct < 4 ? 2 : 3;
            s.f16.add(frame(f1 + sct, n, smp, pos, true, q, prog == 100 ? 1 : 0, prog, 0, 70, sct > 40 ? 22 : 65535)); pos += n;
        }
        s.f16.add(0, frame(f1 - 1, 0, smp, 0, true, 0, 0, 0, 0, 0, 65535));      // the empty frame every reading opens with
        double ap = EcgDesigns.apexS(); s.fid = new double[d.bt.length];
        for (int i = 0; i < d.bt.length; i++) s.fid[i] = StrapDecode.strapMs(L + (d.bt[i] + ap) * 500, 1) + StrapDecode.FID_UP_MS + offMs;
        double B = -1, A = -1; List<Double> win = new ArrayList<>(); int n1 = 0;
        for (double t : s.fid) { double q = BatteryScore.q8(t); if (B < 0 && q > 6550) B = q; else if (B >= 0 && A < 0) A = q; if (B >= 0 && q >= B && q < 30289) win.add(q); if (B >= 0 && q >= B && q < E) n1++; }
        double[] rr = new double[win.size() - 1]; for (int i = 0; i < rr.length; i++) rr[i] = win.get(i + 1) - win.get(i);
        double med = BatteryScore.med(rr, 0), v = 30000.0 / med; long NN = roundN ? Math.round(v) : (long) Math.floor(v + 1e-9);
        s.B = (long) B; s.A = (long) A; s.N = NN; s.n1 = n1; s.n2 = n1 - 1;
        byte[] e = new byte[40]; e[0] = 2; e[1] = 0; e[2] = 0x64; e[3] = 0x1E; le32(e, 5, s.A); le32(e, 9, s.B); le16(e, 13, 900); le16(e, 15, 1100); le16(e, 17, 1000);
        le32(e, 19, NN); le32(e, 23, n1); le32(e, 27, s.n2); f32(e, 31, (float) (100.0 * n1 / NN)); f32(e, 35, (float) (100.0 * s.n2 / NN)); e[39] = 2; s.e118 = e;
        byte[] g = new byte[40]; g[0] = 1; long u5 = Math.max(n1 - 1, 0); le32(g, 1, NN); le32(g, 5, u5); le32(g, 9, s.n2); f32(g, 13, (float) (100.0 * u5 / NN)); f32(g, 17, (float) (100.0 * s.n2 / NN));
        int[] qc = new int[4]; for (int k = 1; k <= 30; k++) { int q = k < 2 ? 1 : k < 4 ? 2 : 3; qc[q]++; }
        for (int i = 0; i < 4; i++) f32(g, 21 + 4 * i, (float) (100.0 * qc[i] / 30)); s.e119 = g;
        return s;
    }
    static StrapEvents.Raw raw(long ts, byte[] in) { StrapEvents.Raw r = new StrapEvents.Raw(); r.ts = ts; r.in = in; return r; }

    static BatteryScore.Input input(EcgDesigns.Design d, Syn s) {
        BatteryScore.Input in = new BatteryScore.Input(); in.reading = "1797300100"; in.startSec = 1797300100L; in.endSec = 1797300160L; in.session = 1; in.step = 1; in.d = d; in.f16 = s.f16;
        in.ev118 = new ArrayList<>(); in.ev118.add(raw(in.endSec + 6, s.e118)); in.ev119 = new ArrayList<>(); in.ev119.add(raw(in.endSec + 6, s.e119)); return in;
    }

    public static void main(String[] a) throws Exception {
        T.suite("BatteryScoreTest");
        // ---- own119 / ids119
        EcgDesigns.Design q1 = EcgDesigns.get("Q1_rr859");
        Syn s = make(q1, 1500, 55, 5.0, false, 30290, 1);
        byte[] decoy = s.e119.clone(); le32(decoy, 1, s.N + 3);
        List<StrapEvents.Raw> ev = new ArrayList<>(); ev.add(raw(1797300166L, s.e119)); ev.add(raw(1797300161L, decoy));
        T.ok("own119: the body that fits the 118 by the identities wins over a nearer one", CrossChecks.own119(ev, 1797300160L, s.e118) == s.e119);
        T.ok("own119: with no 118 the nearest valid body", CrossChecks.own119(ev, 1797300160L, null) == decoy);
        byte[] ff = s.e119.clone(); le32(ff, 1, 0xFFFFFFFFL); List<StrapEvents.Raw> ev2 = new ArrayList<>(); ev2.add(raw(1797300160L, ff));
        T.ok("own119: an FF body is not valid", CrossChecks.own119(ev2, 1797300160L, s.e118) == null);
        T.ok("own119: null list", CrossChecks.own119(null, 0, null) == null);
        Map<String, String> ids = CrossChecks.ids119(s.e119, s.e118, s.f16);
        for (String k : new String[] { "id119_N", "id119_n1", "id119_f13", "id119_f17", "id119_q" }) T.eq("ids119: " + k + " holds on the synthetic pair", "1", ids.get(k));
        T.eq("ids119: 118 A / B on the 8-ms grid", "1", ids.get("id118_8ms"));
        byte[] bad = s.e119.clone(); le32(bad, 5, s.n1); Map<String, String> ib = CrossChecks.ids119(bad, s.e118, s.f16);
        T.eq("ids119: u32@5 = n1 (not n1 - 1) fails", "0", ib.get("id119_n1")); T.eq("ids119: and then f32@13 fails too", "0", ib.get("id119_f13"));
        byte[] badq = s.e119.clone(); f32(badq, 33, 50f); T.eq("ids119: a wrong q3 fails the quality window", "0", CrossChecks.ids119(badq, s.e118, s.f16).get("id119_q"));
        T.eq("ids119: no frames: the quality window not testable", "", CrossChecks.ids119(s.e119, s.e118, new ArrayList<byte[]>()).get("id119_q"));
        T.eq("ids119: no 118: N not testable", "", CrossChecks.ids119(s.e119, null, s.f16).get("id119_N"));
        T.ok("ids119: null bodies never throw", CrossChecks.ids119(null, null, null).get("id119_N").isEmpty());
        byte[] odd = s.e118.clone(); le32(odd, 9, s.B + 2); T.eq("ids119: B off the 8-ms grid fails id118_8ms", "0", CrossChecks.ids119(s.e119, odd, s.f16).get("id118_8ms"));

        // ---- score a clean design (Q1): lag, c, G7, alignment, identities, census
        HypothesisBank b = HypothesisBank.seeded(); b.fixClock(1797300200000L);
        BatteryScore.Result R = BatteryScore.score(input(q1, s), b);
        T.ok("Q1: lag found (" + R.notes.get("bat_lag_s") + ")", R.lagOk && Math.abs(R.lagS * 500 - 1500) <= 1.0);
        T.ok("Q1: correlation high", R.corr > 0.95);
        T.eq("Q1: lead-on index 1 (contact from the first sample)", "1", R.notes.get("bat_c"));
        T.eq("Q1: G7 (progress starts at f1 + 7)", 7, R.g);
        T.ok("Q1: aligned to the 118 B (offset " + R.notes.get("bat_align_ms") + " ms)", R.aligned && Math.abs(Double.parseDouble(R.notes.get("bat_align_ms")) - 5) <= 4.5);
        T.eq("Q1: N note", String.valueOf(s.N), R.notes.get("bat_N")); T.eq("Q1: D = n1 - n2", "1", R.notes.get("bat_D"));
        T.eq("Q1: result 1 at the verdict", 1, R.result);
        T.ok("Q1: drift measured (about 0 ppm)", !R.notes.get("bat_drift_ppm").isEmpty() && Math.abs(Double.parseDouble(R.notes.get("bat_drift_ppm"))) < 500);
        T.ok("Q1: the identity items settled after one reading? no, one agreeing reading only", b.item("ID119_N").cand("HOLDS").support == 1 && !b.item("ID119_N").settled());
        T.ok("Q1: the census has one row per frame (" + s.f16.size() + ")", R.frames.toString().split("\n").length == s.f16.size());
        T.ok("Q1: truth rows, one per beat, with the aligned strap ms", R.truth.toString().split("\n").length == q1.bt.length && R.truth.toString().split("\n")[0].split(",", -1)[7].length() > 0);
        T.ok("Q1: tested N1END, NRULE, RES6, G7T and the identities", R.tested.contains("N1END") && R.tested.contains("NRULE") && R.tested.contains("RES6") && R.tested.contains("G7T") && R.tested.contains("ID119_Q"));
        T.ok("Q1: the true N1END class (30288, 30296] survives", b.item("N1END").cand("E_30288-30296").alive);
        T.ok("Q1: the true NRULE (floor8, 30289) survives", b.item("NRULE").cand("floor8_W30289").alive);
        T.ok("Q1: the true G7 class (T = 6550 in [6544, 6552)) survives", b.item("G7T").cand("T_6544-6552").alive);
        T.ok("Q1: score rows: the reading row and one per tested item", R.score.toString().split("\n").length == 1 + R.tested.size());
        // a second reading of the same rule at another lag: the identities settle
        Syn s2 = make(q1, 1830, 55, 3.0, false, 30290, 2); BatteryScore.Result R2 = BatteryScore.score(input(q1, s2), b);
        T.ok("Q1 again: lag found", R2.lagOk && Math.abs(R2.lagS * 500 - 1830) <= 1.0);
        T.ok("identities settled by two agreeing readings", b.item("ID119_N").settled() && b.item("ID119_Q").settled() && b.item("ID118_8MS").settled());

        // ---- Q2 (RR 845) with the strap on floor-8: round-2 must not survive where it decides
        HypothesisBank b2 = HypothesisBank.seeded();
        int decided = 0;
        for (int L : new int[] { 1500, 1503, 1507, 1611, 1702, 1777, 1858, 1913 }) {
            Syn q = make(EcgDesigns.get("Q2_rr845"), L, 55, 0.0, false, 30290, L); BatteryScore.Result rq = BatteryScore.score(input(EcgDesigns.get("Q2_rr845"), q), b2);
            T.ok("Q2 at lag " + L + ": scored and aligned", rq.lagOk && rq.aligned);
            if (rq.notes.containsKey("bat_hyp_NRULE") && !rq.notes.get("bat_hyp_NRULE").contains("dropped 0")) decided++;
        }
        T.ok("Q2: the floor-8 truth never dropped (" + b2.item("NRULE").state() + ", " + decided + " readings decided)", b2.item("NRULE").cand("floor8_W30289").alive);
        T.ok("Q2: the 2-ms candidates are not decided off the lattice (845 ms: 844 / 846 intervals, the median's parity)", b2.item("NRULE").cand("round2_W30289").alive);
        // the same with a round-2 strap: floor-8 goes
        HypothesisBank b3 = HypothesisBank.seeded();
        for (int L : new int[] { 1500, 1611, 1702, 1913 }) { Syn q = make(EcgDesigns.get("BN_rr840") == null ? EcgDesigns.nRegular(840) : EcgDesigns.get("BN_rr840"), L, 55, 0.0, true, 30290, L); BatteryScore.score(input(EcgDesigns.nRegular(840), q), b3); }
        T.ok("RR 840 with a round strap: floor-8 dropped, round-2 kept (" + b3.item("NRULE").state() + ")", !b3.item("NRULE").cand("floor8_W30289").alive && b3.item("NRULE").cand("round2_W30289").alive);

        // ---- a design the strap did not see (silence): no lag, nothing tested but the identities
        Syn z = make(q1, 1500, 55, 5.0, false, 30290, 9); EcgDesigns.Design other = EcgDesigns.get("T1_hrsteps");
        HypothesisBank b4 = HypothesisBank.seeded(); BatteryScore.Result rz = BatteryScore.score(input(other, z), b4);
        T.ok("wrong design: no valid lag or no alignment, the rules untouched", !(rz.lagOk && rz.aligned) && b4.item("NRULE").alive().size() == 4 && b4.item("N1END").alive().size() == 4);
        // ---- a cue-only step: the census and identities, no lag
        EcgDesigns.Design body = EcgDesigns.get("BODY"); BatteryScore.Result rb = BatteryScore.score(input(body, s), HypothesisBank.seeded());
        T.ok("cue-only: scored without a lag, census written", !rb.lagOk && rb.frames.length() > 0 && rb.why.contains("no beats"));
        T.ok("score never throws on empty input", BatteryScore.score(new BatteryScore.Input(), null) != null);

        // ---- the detector bisection: the strap counted the small beats (n1 = all beats)
        EcgDesigns.Design bd = EcgDesigns.detector(0.42); Syn sd = make(bd, 1600, 50, 2.0, false, 30290, 5);
        HypothesisBank b5 = HypothesisBank.seeded(); BatteryScore.Result rd = BatteryScore.score(input(bd, sd), b5);
        T.ok("BD 0.42 counted: the classes above 0.42 dropped, (0.41, 0.42] kept (" + b5.item("DET").state() + ")", rd.aligned && !b5.item("DET").cand("T_0.42-0.43").alive && b5.item("DET").cand("T_0.41-0.42").alive);

        // ---- nominal predictions (the picker's view)
        BatteryScore.Ctx cx = BatteryScore.nominal(EcgDesigns.get("S1_step20p7"), EcgDesigns.O_NOM);
        HypothesisBank sb = HypothesisBank.seeded();
        T.eq("nominal S1: floor-8 over [B, 30289) = 30", 30, BatteryScore.predict("NRULE", sb.item("NRULE").cand("floor8_W30289"), cx));
        T.eq("nominal S1: floor-8 over [B, B + 30000] = 37", 37, BatteryScore.predict("NRULE", sb.item("NRULE").cand("floor8_WB30"), cx));
        BatteryScore.Ctx c840 = BatteryScore.nominal(EcgDesigns.nRegular(840), EcgDesigns.O_NOM);
        T.eq("nominal RR 840: floor-8 = 35", 35, BatteryScore.predict("NRULE", sb.item("NRULE").cand("floor8_W30289"), c840));
        T.eq("nominal RR 840: round-2 = 36", 36, BatteryScore.predict("NRULE", sb.item("NRULE").cand("round2_W30289"), c840));
        BatteryScore.Ctx cr6 = BatteryScore.nominal(EcgDesigns.result6(10.4, 5, false), EcgDesigns.O_NOM);
        T.eq("nominal result6(10.4 %, 5): t in [9.9, 10.4), K 5 -> 6", 1, BatteryScore.predict("RES6", sb.item("RES6").cand("t9.9-10.4_K5_W30289"), cr6));
        T.eq("nominal result6(10.4 %, 5): t in [10.4, 11.2) -> not 6", 0, BatteryScore.predict("RES6", sb.item("RES6").cand("t10.4-11.2_K5_W30289"), cr6));
        BatteryScore.Ctx cn1 = BatteryScore.nominal(EcgDesigns.placed("N1END", 30288, 0.856, EcgDesigns.O_NOM, StrapDecode.FID_UP_MS), EcgDesigns.O_NOM);
        int pa = BatteryScore.predict("N1END", sb.item("N1END").cand("E_30280-30288"), cn1), pb = BatteryScore.predict("N1END", sb.item("N1END").cand("E_30288-30296"), cn1);
        T.ok("nominal placed beat at 30288: (30280, 30288] and (30288, 30296] predict n1 one apart (" + pa + " / " + pb + ")", pa >= 0 && pb == pa + 1);
        Map<String, Double> st = BatteryScore.afStats(BatteryScore.nominal(EcgDesigns.get("F2_cv20_iid"), EcgDesigns.O_NOM));
        T.ok("afStats: CV of F2 in its window about 0.20 (" + st.get("CV") + ")", Math.abs(st.get("CV") - 0.20) < 0.02);
        T.ok("cleanBeats: Q1 yes, H1 / A1 / BD no", BatteryScore.cleanBeats(q1) && !BatteryScore.cleanBeats(EcgDesigns.get("H1_sec_narrow")) && !BatteryScore.cleanBeats(EcgDesigns.get("A1_ampsteps")) && !BatteryScore.cleanBeats(bd));
        T.eq("param()", 0.42, BatteryScore.param(bd, "ratio")); T.ok("param() absent = NaN", Double.isNaN(BatteryScore.param(bd, "nope")));
        T.ok("median variants", BatteryScore.med(new double[] { 4, 1, 3, 2 }, 0) == 2.5 && BatteryScore.med(new double[] { 4, 1, 3, 2 }, 1) == 2 && BatteryScore.med(new double[] { 4, 1, 3, 2 }, 2) == 3);
        // source rules for the new files
        for (String f : new String[] { "EcgDesigns", "EcgBattery", "HypothesisBank", "BatteryScore", "BatteryRunner", "BatterySheet" }) {
            String src = T.text("app/src/main/java/com/noop/mgecg/" + f + ".java");
            T.ok(f + ": FILE VERSION 0.146.0 header", src.startsWith("package com.noop.mgecg;\n// FILE VERSION 0.146.0 (18 Dec 2026): (BATTERY)"));
            for (String no : new String[] { "android.bluetooth", "BluetoothGatt", "writeCharacteristic", "PolarPmd", "Protocol.", ".delete(", "void send(int cmd" }) T.ok(f + ": no " + no, !src.contains(no));
        }
        System.exit(T.done());
    }
}
