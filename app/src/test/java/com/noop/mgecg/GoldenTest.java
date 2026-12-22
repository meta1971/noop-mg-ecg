package com.noop.mgecg;

// FILE VERSION 0.149.0 (21 Dec 2026): (Q) golden.txt renewed on purpose: the wave boundaries (P onset by SixWave's slope walk, T-end caps) move 18 ecg.*.qt.seg values of the three synthetic ECG cases: pOnMs and prMs (sinus -202 -> -214 / 160 -> 172, inverted -204 -> -214 / 160 -> 170, irregular -198 -> -212 / 154 -> 168), prHwMs (inverted 2 -> 3, irregular 4 -> 2) and the TP segment that ends 25 ms before the P onset (tpEndMs, tpDurMs; sinus also tpFlatSdUv, tpLevelUv, st60TpUv, st80TpUv). Every other value unchanged (Build148Test checks it); QT, T, QRS unchanged.
// FILE VERSION 0.148.0 (21 Dec 2026): (D) golden.txt renewed on purpose: the recovery rule's HRV part is 0.6 last night + 0.4 the 7-night balance (RecoveryV2 v2.1, agent RECOV), so 22 recovery.* values move beyond the 1e-6 tolerance (typical, hrv80, hrv20, rhr44 incl. its band 2 -> 3, rhr64, br19, skin35, cover60, partial, noskin: score and part0; worst.part0); recovery.best moved by under 1e-12 and keeps its old text; every other key unchanged (Build148Test checks the file against 1ab4e28 key by key).
// FILE VERSION 0.145.0 (17 Dec 2026): (STILLDAY) golden.txt renewed on purpose: three NEW keys (Dump of StressV3.Result's new fields: stress.brTodayN = 0, stress.hrvMeasMin = 161, stress.stillMin = 391) and, from the dayval tweak (the day HRV window takes only minutes with 40 or more pairs and needs 180 pairs, was 120), three stress values: stress.hrvMin 21 -> 20, stress.days.14.mean and stress.dayMean14 22.5217 -> 22.5064; and, from OVERNIGHT 5 (ECG P1b: early-beat chains also leave the uneven check), the synthetic irregular ECG's ecg.irregular.timing.unevenOf 167 -> 165 and unevenShare .7066 -> .7152 (still uneven); every one of the other 1,570 values is unchanged.
import java.io.File;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TimeZone;

/**
 * GOLDEN NUMBERS: today's outputs of the scores, frozen. Inputs are fixed (seeded synthetic series, and the 10 real ECG seconds in the repository), so a
 * change to a score, a band, a weight or a rule shows up here as FAIL lines with the old and the new value. That is the point: a build that changes a
 * score on purpose ships the new golden.txt in the same zip and says so in its note; a build that changes one by accident goes red.
 *
 * These are NOT measurements of anyone and NOT proof that a score is right: they only say it has not moved. Tolerance 1e-6 (absolute and relative).
 * To refresh after a declared change:  java -Drepo=. -Dgolden.write=1 -cp ... com.noop.mgecg.GoldenTest   (run from the repository root), then upload golden.txt.
 */
public final class GoldenTest {
    private GoldenTest() {}

    static final String FILE = "app/src/test/java/com/noop/mgecg/golden.txt";
    static final TimeZone UTC = TimeZone.getTimeZone("UTC");
    static final long DAY0 = 1_790_035_200L;            // midnight UTC of the scenario's "today" (a multiple of 86400)

    static final Map<String, Double> G = new LinkedHashMap<>();

    static void put(String k, double v) { if (G.containsKey(k)) throw new IllegalStateException("duplicate key " + k); G.put(k, v); }

    // ------------------------------------------------------------------ Recovery v2 (rule scenarios on the seed-7 history of RecoveryV2Test)
    static void recovery() {
        List<RecoveryV2.Night> base = RecoveryV2Test.earlier(30, 7);
        String[] names = { "typical", "hrv80", "hrv20", "rhr44", "rhr64", "br19", "skin35", "cover60", "cover40", "partial", "noskin", "best", "worst" };
        for (int s = 0; s < names.length; s++) {
            RecoveryV2.Night n = RecoveryV2Test.typical();
            switch (s) {
                case 1: n.hrv = 80; break; case 2: n.hrv = 20; break; case 3: n.rhr = 44; break; case 4: n.rhr = 64; break; case 5: n.br = 19; break; case 6: n.skin = 35; break;
                case 7: n.cover = 60; break; case 8: n.cover = 40; break; case 9: n.partial = true; break; case 10: n.skin = Double.NaN; break;
                case 11: n = RecoveryV2Test.night(RecoveryV2Test.T0, 500, 30, 12, 8, 30, 5, 99); break;
                case 12: n = RecoveryV2Test.night(RecoveryV2Test.T0, 5, 100, 2, 30, 38, 95, 99); break;
                default: break;
            }
            RecoveryV2.Result r = RecoveryV2.compute(n, base);
            String k = "recovery." + names[s];
            put(k + ".score", r.score); put(k + ".band", r.band()); put(k + ".baseNights", r.baseNights);
            for (int p = 0; p < RecoveryV2.N_COUNTED; p++) {
                put(k + ".part" + p + ".score", r.parts[p].score); put(k + ".part" + p + ".weight", r.parts[p].weight); put(k + ".part" + p + ".level", r.parts[p].level);
            }
        }
        RecoveryV2.Result mid = RecoveryV2.compute(RecoveryV2Test.typical(), base);
        for (int p = 0; p < RecoveryV2.N_COUNTED; p++) { put("recovery.usual" + p + ".p25", mid.parts[p].band.p25); put("recovery.usual" + p + ".med", mid.parts[p].band.med); put("recovery.usual" + p + ".p75", mid.parts[p].band.p75); }
    }

    // ------------------------------------------------------------------ the usual band
    static void usual() {
        double[] v = { 40, 42, 44, 45, 46, 47, 49, 52, 55, 61, 38, 43 };
        UsualRule.Band b = UsualRule.ofValues(v, v.length);
        put("usual.n", b.n); put("usual.p25", b.p25); put("usual.med", b.med); put("usual.p75", b.p75); put("usual.enough", b.enough ? 1 : 0);
        for (double x : new double[]{ 30, 38, 44, 47, 52, 58, 70 }) put("usual.level.hrv." + (int) x, UsualRule.level(x, b, 0, UsualRule.floor(UsualRule.HRV, b.med)));
        for (int m = 0; m < UsualRule.ABS.length; m++) { put("usual.floor." + m + ".nan", UsualRule.floor(m, Double.NaN)); put("usual.floor." + m + ".50", UsualRule.floor(m, 50)); }
        put("usual.few.enough", UsualRule.ofValues(new double[]{ 1, 2, 3, 4 }, 4).enough ? 1 : 0);
    }

    // ------------------------------------------------------------------ Fatigue v2
    static FatigueV2.Input fatigueInput(long seed, boolean withStress, boolean withDays) {
        Random r = new Random(seed);
        FatigueV2.Input in = new FatigueV2.Input();
        in.tz = UTC; in.goalH = 8.0; in.nowTs = DAY0 + 14 * 3600L;
        for (int k = 0; k < 28; k++) {
            FatigueV2.Night n = new FatigueV2.Night();
            n.bed = DAY0 - k * 86400L - 3600L + Math.round(40 * 60 * r.nextGaussian());
            n.wake = n.bed + Math.round((7.2 + 0.5 * r.nextGaussian()) * 3600);
            n.tstH = 6.9 + 0.5 * r.nextGaussian(); n.hrLow5 = 52 + 2.5 * r.nextGaussian(); n.rmssd = 44 + 6 * r.nextGaussian();
            n.skin = 33.8 + 0.25 * r.nextGaussian(); n.br = 14.5 + 0.5 * r.nextGaussian(); n.deepMin = 80 + 15 * r.nextGaussian(); n.remMin = 95 + 15 * r.nextGaussian();
            in.nights.add(n);
        }
        if (withDays) for (int k = 0; k < 60; k++) {
            FatigueV2.Day d = new FatigueV2.Day();
            d.start = DAY0 + 4 * 3600L - k * 86400L; d.loggedH = 22;
            long dn = Math.floorDiv(d.start, 86400L);
            boolean work = FatigueV2.workday(dn);
            for (int h = 3; h < 20; h++) d.loadHour[h] = (work ? 1.0 + 2.0 * r.nextDouble() : 0.3 * r.nextDouble()) * (h < 12 ? 1.0 : 0.7);
            in.days.add(d);
        }
        if (withStress) in.stress = new FatigueV2.DayStress() {
            @Override public double mean(long dayStart) { return 38 + 5 * Math.sin(dayStart / 86400.0); }
            @Override public double floor() { return FatigueV2.STRESS_FLOOR_V3; }
        };
        return in;
    }

    static void putFatigue(String k, FatigueV2.Result r) {
        put(k + ".score", r.score); put(k + ".addedToday", r.addedToday);
        for (int g = 0; g < FatigueV2.GROUPS; g++) { put(k + ".lane" + g, r.lane[g]); put(k + ".lanePts" + g, r.lanePts[g]); }
        for (int p = 0; p < FatigueV2.PARTS; p++) { put(k + ".part" + p + ".score", r.parts[p].score); put(k + ".part" + p + ".weight", r.parts[p].weight); put(k + ".part" + p + ".tier", r.parts[p].tier); }
    }

    static void fatigue() {
        putFatigue("fatigue.all", FatigueV2.compute(fatigueInput(5, true, true)));
        putFatigue("fatigue.nostress", FatigueV2.compute(fatigueInput(5, false, true)));
        putFatigue("fatigue.nodays", FatigueV2.compute(fatigueInput(5, true, false)));
        FatigueV2.Input late = fatigueInput(5, true, true); late.nowTs = DAY0 + 22 * 3600L;
        putFatigue("fatigue.evening", FatigueV2.compute(late));
        FatigueV2.Result[] week = FatigueV2.days(fatigueInput(5, true, true), 7);
        for (int i = 0; i < week.length; i++) put("fatigue.week" + i + ".score", week[i].score);
    }

    // ------------------------------------------------------------------ AF screen
    static void af() {
        Random r = new Random(11);
        int[] sinus = new int[5], irr = new int[5];
        for (int i = 0; i < 100; i++) {
            sinus[AfScreenTest.run(AfScreenTest.sinus(r, 150)).state]++;
            irr[AfScreenTest.run(AfScreenTest.af(r, 150)).state]++;
        }
        for (int s = 1; s <= 4; s++) { put("af.sinus150.state" + s, sinus[s]); put("af.irregular150.state" + s, irr[s]); }
        Random q = new Random(21);
        for (int len : new int[]{ 40, 52, 64, 90, 128, 200 }) {
            int f = 0, st = 0;
            for (int i = 0; i < 50; i++) { if (AfScreenTest.run(AfScreenTest.af(q, len)).state == AfScreen.AF_LIKE) f++; if (AfScreenTest.run(AfScreenTest.sinus(q, len)).state == AfScreen.AF_LIKE) st++; }
            put("af.irregular.len" + len + ".aflike", f); put("af.sinus.len" + len + ".aflike", st);
        }
        AfScreen.Outcome o = AfScreenTest.run(AfScreenTest.af(new Random(5), 200));
        for (int i = 0; i < 7; i++) put("af.dash200." + i, o.dash[i]);
        put("af.dash200.state", o.state); put("af.dash200.cleaned", o.cleaned); put("af.dash200.premature", o.premature);
    }

    // ------------------------------------------------------------------ the real ECG seconds
    static void ecg() throws Exception {
        List<byte[]> live = EcgBeatsTest.frames("LIVE");
        List<Integer> pk = EcgR16Analyzer.peaks(EcgBeatsTest.trace(live));
        put("ecg.sample.peaks", pk.size());
        for (int i = 0; i < pk.size(); i++) put("ecg.sample.peak" + i, pk.get(i));
    }

    static void all() throws Exception {
        recovery(); usual(); fatigue(); af(); ecg();
        GoldenMore.add();
    }

    public static void main(String[] a) throws Exception {
        T.suite("GoldenTest");
        all();
        File f = T.repo(FILE);
        if (System.getProperty("golden.write") != null) {
            PrintWriter w = new PrintWriter(f, "UTF-8");
            for (Map.Entry<String, Double> e : G.entrySet()) w.println(e.getKey() + " = " + e.getValue());
            w.close();
            System.out.println("wrote " + G.size() + " values to " + f.getPath());
            System.exit(0);
        }
        Map<String, Double> want = new LinkedHashMap<>();
        for (String line : T.lines(FILE)) {
            line = line.trim(); if (line.isEmpty()) continue;
            int i = line.indexOf(" = ");
            want.put(line.substring(0, i), Double.valueOf(line.substring(i + 3)));
        }
        for (Map.Entry<String, Double> e : want.entrySet()) {
            Double got = G.get(e.getKey());
            if (got == null) { T.ok("golden key still produced: " + e.getKey(), false); continue; }
            double w = e.getValue(), g = got;
            boolean same = Double.isNaN(w) ? Double.isNaN(g) : (!Double.isNaN(g) && Math.abs(w - g) <= 1e-6 + 1e-6 * Math.abs(w));
            T.ok(e.getKey() + " want " + w + " got " + g, same);
        }
        for (String k : G.keySet()) if (!want.containsKey(k)) T.ok("new value not in golden.txt: " + k, false);
        System.exit(T.done());
    }
}
