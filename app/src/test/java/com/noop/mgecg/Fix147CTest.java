package com.noop.mgecg;

// FILE VERSION 0.147.0 (19 Dec 2026): NEW (FIX-C). The settled heart-rate trust rule (AUDIT-BODY M2 + C1) in HealthModel: levels at their edges, the re-lock guard, dyn60 / lockedRun /
//   dynOf, the tags, the Data forms, the per-second form = load()'s newest-first form, the read-only query. Synthetic data only (no health data, no serial).
import java.util.Random;

public final class Fix147CTest {
    private Fix147CTest() {}

    static final String SRC = "app/src/main/java/com/noop/mgecg/";
    static final double NaN = Double.NaN;
    static final int NO_RUN = Integer.MAX_VALUE;

    static String levels(long[][] since, double[] dyn, int[] run) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < dyn.length; i++) b.append(i == 0 ? "" : "/").append(HealthModel.trustLevel(since[i][0], dyn[i], run[i]));
        return b.toString();
    }

    /** load()'s newest-first view of record i: (ts[i] - span, ts[i]], newest first. */
    static int back(long[] ts, boolean[] lost, float[] dyn, int i, long[] lt, boolean[] ll, float[] ld) {
        int c = 0; for (int j = i; j >= 0 && ts[j] > ts[i] - HealthModel.LOCK_SCAN_S; j--, c++) { lt[c] = ts[j]; ll[c] = lost[j]; ld[c] = dyn[j]; } return c;
    }

    static byte[] le(float v) { int b = Float.floatToIntBits(v); return new byte[] { (byte) b, (byte) (b >> 8), (byte) (b >> 16), (byte) (b >> 24) }; }

    public static void main(String[] a) throws Exception {
        T.suite("Fix147CTest");
        // ---- M2: the audit's table (since, dyn60) -> level, with no re-lock guard (run unknown / long)
        T.eq("M2 table: (0, 0.9) 0; (45, 0.02) 0; (45, 0.06) 2; (5, 0.2) 1; (20, 0.02) 0; (31, 0.2) 2; (-1, 0) 2; (-2, 0.9) 0",
                "0/0/2/1/0/2/2/0", levels(new long[][] { { 0 }, { 45 }, { 45 }, { 5 }, { 20 }, { 31 }, { -1 }, { -2 } }, new double[] { 0.9, 0.02, 0.06, 0.2, 0.02, 0.2, 0.0, 0.9 },
                        new int[] { NO_RUN, NO_RUN, NO_RUN, NO_RUN, NO_RUN, NO_RUN, NO_RUN, NO_RUN }));
        T.eq("M2 dyn60 NaN (no motion known) is never still: (20, NaN) 1; (45, NaN) 2; (60, NaN) 2", "1/2/2",
                levels(new long[][] { { 20 }, { 45 }, { 60 } }, new double[] { NaN, NaN, NaN }, new int[] { NO_RUN, NO_RUN, NO_RUN }));
        T.eq("M2 edges: (60, 0.049) 0; (61, 0) 2; (60, 0.05) 2; (30, 0.05) 1; (31, 0.05) 2; (1, 0.05) 1; (1, 0.0499) 0", "0/2/2/1/2/1/0",
                levels(new long[][] { { 60 }, { 61 }, { 60 }, { 30 }, { 31 }, { 1 }, { 1 } }, new double[] { 0.049, 0.0, 0.05, 0.05, 0.05, 0.05, 0.0499 },
                        new int[] { NO_RUN, NO_RUN, NO_RUN, NO_RUN, NO_RUN, NO_RUN, NO_RUN }));
        // ---- C1: locked, first 10 s of a re-lock, 60-s motion >= 0.1 g -> estimate
        T.eq("C1 edges: run 0 / 9 at 0.1 g estimate; run 10 normal; 0.0999 g normal; NaN normal; run -1 (unknown) normal; run 5 at 0.9 g estimate", "1/1/0/0/0/0/1",
                levels(new long[][] { { 0 }, { 0 }, { 0 }, { 0 }, { 0 }, { 0 }, { 0 } }, new double[] { 0.1, 0.1, 0.1, 0.0999, NaN, 0.5, 0.9 }, new int[] { 0, 9, 10, 3, 3, -1, 5 }));
        T.eq("C1 never touches lost seconds: (5, 0.2, run 3) 1; (45, 0.02, run 0) 0", "1/0", levels(new long[][] { { 5 }, { 45 } }, new double[] { 0.2, 0.02 }, new int[] { 3, 0 }));
        T.eq("one-argument form = no motion known: 0, 1, 10 s, 30, 31, -1, -2", "0/1/1/1/2/2/0",
                HealthModel.trustLevel(0) + "/" + HealthModel.trustLevel(1) + "/" + HealthModel.trustLevel(10) + "/" + HealthModel.trustLevel(30) + "/" + HealthModel.trustLevel(31) + "/" + HealthModel.trustLevel(-1) + "/" + HealthModel.trustLevel(-2));
        T.ok("the limits", HealthModel.STILL_LOST_S == 60L && HealthModel.EST_LOST_S == 30L && HealthModel.RELOCK_S == 10L && HealthModel.DYN_WIN_S == 60L && HealthModel.STILL_G == 0.05 && HealthModel.RELOCK_MOVE_G == 0.1);
        // ---- tags
        T.eq("tag: locked", "  \u00b7  pulse locked", HealthModel.trustTag(0, 0.01, 10));
        T.eq("tag: C1", "  \u00b7  estimate, pulse lock just regained", HealthModel.trustTag(0, 0.3, 2));
        T.eq("tag: lost 45 s, still", "  \u00b7  pulse lock lost 45 s, wrist still", HealthModel.trustTag(45, 0.02, -1));
        T.eq("tag: lost 20 s, moving", "  \u00b7  estimate", HealthModel.trustTag(20, 0.3, -1));
        T.eq("tag: lost 45 s, moving / 61 s still / 3,599 s / none in 2 h", "  \u00b7  estimate, pulse lock lost 45 s|  \u00b7  estimate, pulse lock lost 1 min|  \u00b7  estimate, pulse lock lost 59 min|  \u00b7  estimate, pulse lock lost 120+ min",
                HealthModel.trustTag(45, 0.3, -1) + "|" + HealthModel.trustTag(61, 0.0, -1) + "|" + HealthModel.trustTag(3599, 0.0, -1) + "|" + HealthModel.trustTag(-1, 0.0, -1));
        T.eq("tag: unknown", "", HealthModel.trustTag(-2, 0.0, 0));
        T.eq("one-argument tag: lost 10 s with no motion known reads estimate (D1 showed nothing)", "  \u00b7  estimate", HealthModel.trustTag(10));
        // ---- Data forms (what HealthActivity is asked to call: NEEDS HealthActivity)
        HealthModel.Data d = new HealthModel.Data();
        T.ok("a new Data: unknown, normal, no tag", HealthModel.trustLevel(d) == 0 && "".equals(HealthModel.trustTag(d)) && Double.isNaN(d.nowDyn60) && d.nowLockRun == -1);
        d.nowTs = 1_000L; d.nowSinceLock = 45; d.nowDyn60 = 0.02; d.nowLockRun = -1;
        T.eq("Data: lost 45 s, still", "  \u00b7  pulse lock lost 45 s, wrist still", HealthModel.trustTag(d));
        T.eq("Data live: within 60 s of the record / 61 s", "  \u00b7  pulse lock lost 45 s, wrist still|", HealthModel.liveTrustTag(d, 1_060_000L) + "|" + HealthModel.liveTrustTag(d, 1_061_000L));
        T.ok("Data grey: not when still at 45 s", !HealthModel.greyHr(d, false, 0L));
        d.nowDyn60 = 0.3;
        T.ok("Data grey: 45 s moving; live only within 60 s of the record; null Data never", HealthModel.greyHr(d, false, 0L) && HealthModel.greyHr(d, true, 1_060_000L) && !HealthModel.greyHr(d, true, 1_061_000L) && !HealthModel.greyHr(null, false, 0L));
        T.eq("null Data: level 0, no tags", "0||", HealthModel.trustLevel((HealthModel.Data) null) + "|" + HealthModel.trustTag((HealthModel.Data) null) + "|" + HealthModel.liveTrustTag(null, 0L));
        // ---- dyn60 / lockedRun / dynOf
        long[] t1 = { 1000, 999, 941, 940, 900 }; float[] d1 = { 0.1f, 0.3f, 0.2f, 5f, 7f };
        T.near("dyn60: (t - 60, t]: 1000, 999, 941 in; 940 out", 0.2, HealthModel.dyn60(t1, d1, 5), 1e-6);
        T.near("dyn60: NaN / Inf skipped", 0.15, HealthModel.dyn60(new long[] { 10, 9, 8 }, new float[] { 0.1f, Float.NaN, 0.2f }, 3), 1e-6);
        T.ok("dyn60: none finite -> NaN; n = 1", Double.isNaN(HealthModel.dyn60(new long[] { 10 }, new float[] { Float.POSITIVE_INFINITY }, 1)) && Math.abs(HealthModel.dyn60(new long[] { 10 }, new float[] { 0.4f }, 1) - 0.4) < 1e-6);
        T.eq("lockedRun: newest lost -1; first locked 0; 3 in a row before; a 2-s gap breaks it; capped at 10; n 0", "-1/0/3/1/10/-1",
                HealthModel.lockedRun(new long[] { 10, 9 }, new boolean[] { true, false }, 2) + "/" + HealthModel.lockedRun(new long[] { 10, 9 }, new boolean[] { false, true }, 2) + "/"
                + HealthModel.lockedRun(new long[] { 10, 9, 8, 7, 6 }, new boolean[] { false, false, false, false, true }, 5) + "/" + HealthModel.lockedRun(new long[] { 10, 9, 7 }, new boolean[] { false, false, false }, 3) + "/"
                + HealthModel.lockedRun(new long[] { 20, 19, 18, 17, 16, 15, 14, 13, 12, 11, 10, 9, 8 }, new boolean[13], 13) + "/" + HealthModel.lockedRun(new long[0], new boolean[0], 0));
        T.near("dynOf: 4 little-endian bytes = R18Codec.f32", 0.0625, HealthModel.dynOf(le(0.0625f)), 0);
        { byte[] f = new byte[124]; byte[] x = le(0.375f); System.arraycopy(x, 0, f, 41, 4); T.near("dynOf(substr(rec, 42, 4)) = R18Codec.f32(rec, 41)", R18Codec.f32(f, 41), HealthModel.dynOf(java.util.Arrays.copyOfRange(f, 41, 45)), 0); }
        T.ok("dynOf: null, 3 bytes, infinity -> NaN; NaN stays NaN", Float.isNaN(HealthModel.dynOf(null)) && Float.isNaN(HealthModel.dynOf(new byte[3])) && Float.isNaN(HealthModel.dynOf(le(Float.POSITIVE_INFINITY))) && Float.isNaN(HealthModel.dynOf(le(Float.NaN))));
        // ---- the per-second form = load()'s newest-first form, on a synthetic day with gaps, lock runs and missing motion
        { Random r = new Random(147); int n = 30000; long[] ts = new long[n]; boolean[] lost = new boolean[n]; float[] dyn = new float[n]; long t = 1_797_000_000L; boolean lk = true, mv = false;
          for (int i = 0; i < n; i++) { t += r.nextInt(100) == 0 ? 2 + r.nextInt(400) : 1; if (r.nextInt(40) == 0) lk = !lk; if (r.nextInt(200) == 0) mv = !mv; if (r.nextInt(3000) == 0) t += 7300; ts[i] = t; lost[i] = !lk;
            dyn[i] = r.nextInt(50) == 0 ? Float.NaN : (float) (mv ? 0.05 + 0.3 * r.nextDouble() : 0.06 * r.nextDouble()); }
          int[] lv = HealthModel.trustLevels(ts, lost, dyn, n); long[] lt = new long[8000]; boolean[] ll = new boolean[8000]; float[] ld = new float[8000]; int same = 0; int[] cnt = new int[3]; int c1 = 0;
          for (int i = 0; i < n; i++) { int c = back(ts, lost, dyn, i, lt, ll, ld); long s = HealthModel.sinceLock(lt, ll, c); double d6 = HealthModel.dyn60(lt, ld, c); int run = HealthModel.lockedRun(lt, ll, c);
            if (HealthModel.trustLevel(s, d6, run) == lv[i]) same++; cnt[lv[i]]++; if (s == 0 && lv[i] == 1) c1++; }
          T.eq("trustLevels (per second) = load()'s newest-first rule at every record", n, same);
          T.ok("the synthetic day reaches every level and the re-lock guard (" + cnt[0] + " / " + cnt[1] + " / " + cnt[2] + ", C1 " + c1 + ")", cnt[0] > 1000 && cnt[1] > 1000 && cnt[2] > 1000 && c1 > 100); }
        T.eq("trustLevels: empty", 0, HealthModel.trustLevels(new long[0], new boolean[0], new float[0], 0).length);
        // ---- load(): one read-only query with the lock bytes and dyn; the night's copy carries them
        String hm = T.text(SRC + "HealthModel.java");
        T.ok("load(): reads substr(rec, 42, 4) with the lock bytes (read only) and fills nowDyn60 / nowLockRun", hm.contains("q = db.rawQuery(\"SELECT ts, substr(rec, 109, 2), substr(rec, 42, 4) FROM r18 WHERE ts > ? ORDER BY ts DESC\", new String[] {String.valueOf(newest - LOCK_SCAN_S)});")
                && hm.contains("d.nowSinceLock = sinceLock(lt, ll, kk); d.nowDyn60 = kk > 0 ? dyn60(lt, ld, kk) : Double.NaN; d.nowLockRun = lockedRun(lt, ll, kk);"));
        T.ok("forNight carries them", hm.contains("d.nowDyn60 = base.nowDyn60; d.nowLockRun = base.nowLockRun;"));
        // ---- Explain's PULSE LOCK row: the rule and this strap's numbers
        // FINAL NIT-7 (REVIEW-CODE-2) renewed on purpose (diff read): the row ends with LOCK_MEASURED (was "{\"PULSE LOCK\", HealthModel.LOCK_INFO + \" \" + HealthModel.TRUST_RULE},")
        T.ok("Explain PULSE LOCK = LOCK_INFO + TRUST_RULE + LOCK_MEASURED", T.text(SRC + "Explain.java").contains("{\"PULSE LOCK\", HealthModel.LOCK_INFO + \" \" + HealthModel.TRUST_RULE + \" \" + HealthModel.LOCK_MEASURED},"));
        T.ok("NIT-7: the PULSE LOCK numbers are labelled 'measured on your own H10 periods (Dec 2026)'", HealthModel.LOCK_MEASURED.contains("measured on your own H10 periods (Dec 2026)") && HealthModel.LOCK_MEASURED.contains("re-lock guard"));
        { String[] row = null; for (String[] r : Explain.heartNow(167)) if ("PULSE LOCK".equals(r[0])) row = r;
          T.ok("NIT-7: the shown PULSE LOCK row ends with the label, after this strap's numbers", row != null && row[1].endsWith(HealthModel.LOCK_MEASURED) && row[1].indexOf(HealthModel.TRUST_RULE) < row[1].indexOf(HealthModel.LOCK_MEASURED)); }
        char me = BuildConfig.COPY_C ? 'C' : BuildConfig.COPY_B ? 'B' : 'A';
        T.eq("TRUST_RULE is this copy's strap", HealthModel.trustRule(me), HealthModel.TRUST_RULE);
        T.ok("TRUST_RULE states 60 s / 0.05 g / 30 s / 10 s and the measured share per strap", HealthModel.trustRule('A').contains("up to 60 s after losing it while the wrist is still (average movement under 0.05 g")
                && HealthModel.trustRule('A').contains("'estimate' for the first 30 s and goes grey") && HealthModel.trustRule('A').contains("first 10 s after the lock comes back while moving")
                && HealthModel.trustRule('A').endsWith("strap A showed as measured were more than 10 bpm off in 0.22-0.24 % of the time.") && HealthModel.trustRule('B').endsWith("strap B showed as measured were more than 10 bpm off in 0.68-0.90 % of the time.")
                && HealthModel.trustRule('C').endsWith("strap C showed as measured were more than 10 bpm off in 0.25-0.42 % of the time."));
        T.ok("no old 'goes grey ... after 30 s' rule text left in the shown rows", !UpdateCheckTest.un147(T.text(SRC + "Explain.java")).equals(T.text(SRC + "Explain.java")) && !T.text(SRC + "Explain.java").replaceAll("(?m)^.*// was: .*$", "").contains("The number goes grey, with how long the lock has been lost, after 30 s."));
        // ---- S5: LOCK_INFO per strap (AUDIT-BODY S5, H10 periods, awake lock-lost seconds, both halves)
        T.eq("S5 LOCK_INFO = this copy's strap", HealthModel.lockInfo(me), HealthModel.LOCK_INFO);
        T.eq("S5 strap A", "When the strap loses the pulse lock (movement), the number is the strap's held estimate. Against a chest strap (Polar H10) strap A's number was within 5 bpm 95 % of the time in the first 10 s after losing lock, 76 % at 11-30 s and 61 % after that (16 h awake with the lock lost, both halves).", HealthModel.lockInfo('A'));
        T.eq("S5 strap B (tracker without a motion check: OBSERVED; firmware cause: 'probably')", "When the strap loses the pulse lock (movement), the number is the strap's held estimate. Against a chest strap (Polar H10) strap B's number was within 5 bpm 72 % of the time in the first 10 s after losing lock, 47 % at 11-30 s and 17 % after that (9 h awake with the lock lost, both halves). Its heart-rate tracker has no motion check, so it reads high after losing the lock while moving (probably its older firmware, 50.35).", HealthModel.lockInfo('B'));
        T.eq("S5 strap C", "When the strap loses the pulse lock (movement), the number is the strap's held estimate. Against a chest strap (Polar H10) strap C's number was within 5 bpm 78 % of the time in the first 10 s after losing lock, 54 % at 11-30 s and 48 % after that (7 h awake with the lock lost, both halves).", HealthModel.lockInfo('C'));
        T.ok("S5 copy H (no strap) shows A's text; no strap A numbers in copies B / C", HealthModel.lockInfo('H').equals(HealthModel.lockInfo('A')) && !HealthModel.lockInfo('B').contains("95 %") && !HealthModel.lockInfo('C').contains("95 %"));
        T.ok("S5 the old single text (88 / 71 / 55-62 %) is gone from the shown value", !HealthModel.LOCK_INFO.contains("88 %") && !HealthModel.LOCK_INFO.contains("55-62"));
        // ---- S4: 24-hour low / average / high and zones over trusted seconds only
        { int n = 3600; long t0 = 1_797_100_000L; long[] ts = new long[n]; int[] hr = new int[n], st = new int[n]; boolean[] lost = new boolean[n]; float[] dyn = new float[n];
          for (int i = 0; i < n; i++) { ts[i] = t0 + i; hr[i] = 60; st[i] = 0; dyn[i] = 0.01f; }
          for (int i = 1000; i < 1045; i++) { lost[i] = true; hr[i] = 70; }                          // lost 45 s, still: trusted (level 0)
          for (int i = 1900; i < 2000; i++) dyn[i] = 0.6f;                                                // moving with the lock held: trusted
          for (int i = 2000; i < 2300; i++) { lost[i] = true; hr[i] = 125; dyn[i] = 0.6f; }           // lost while moving: 30 s estimate + 270 s grey, left out
          for (int i = 2300; i < 2305; i++) { dyn[i] = 0.6f; }                                          // re-lock while the 60-s mean is >= 0.1 g: 5 s estimate (C1), left out
          hr[3000] = 0; hr[3001] = 25;                                                                   // no heart rate: neither counted nor left out
          long from = t0 + 600;                                                                          // records before only feed the rule
          HealthModel.Day24 z = HealthModel.day24(ts, hr, st, lost, dyn, n, from, 167);
          int[] lv = HealthModel.trustLevels(ts, lost, dyn, n); long lo = 0, trusted = 0; for (int i = 600; i < n; i++) { if (hr[i] <= 30) continue; if (lv[i] == 0) trusted++; else lo++; }
          T.eq("S4 left out = the untrusted heart-rate seconds (300 lost while moving + the re-lock guard's seconds)", lo, z.leftOutS);
          T.ok("S4 the re-lock seconds are among them (" + z.leftOutS + " >= 305)", z.leftOutS >= 305);
          T.eq("S4 trusted seconds counted", trusted, z.n);
          T.eq("S4 low / high: 60 / 70 (the 125s left out; the 45 lost-still seconds at 70 kept)", "60/70", z.min + "/" + z.max);
          T.near("S4 average over trusted seconds", (60.0 * (z.n - 45) + 70.0 * 45) / z.n, z.mean, 1e-9);
          long zs = 0; for (long v : z.zones) zs += v; T.eq("S4 zones add up to the trusted seconds", z.n, zs);
          T.eq("S4 zone of 60 / 70 at max 167: 0 (under 62) and 1", (z.n - 45) + "/45", z.zones[0] + "/" + z.zones[1]);
          long[] zt = java.util.Arrays.copyOfRange(ts, 600, n); int[] zh = java.util.Arrays.copyOfRange(hr, 600, n), zst = java.util.Arrays.copyOfRange(st, 600, n);
          boolean[] none = new boolean[zt.length]; float[] still = new float[zt.length];
          T.eq("S4 with every second locked and still, the zones = zonesFor (0.122.0)", java.util.Arrays.toString(HealthModel.zonesFor(zt, zh, zst, 167)), java.util.Arrays.toString(HealthModel.day24(zt, zh, zst, none, still, zt.length, zt[0], 167).zones));
          HealthModel.Day24 e = HealthModel.day24(new long[0], new int[0], new int[0], new boolean[0], new float[0], 0, 0L, 167);
          T.ok("S4 empty: nothing, mean NaN", e.n == 0 && e.leftOutS == 0 && Double.isNaN(e.mean) && e.max == 0); }
        T.eq("S4 footnote: none / 59 s / 3,599 s / 1 h / 1.5 h", "|1 min of estimates left out|60 min of estimates left out|1.0 h of estimates left out|1.5 h of estimates left out",
                HealthModel.leftOutNote(0) + "|" + HealthModel.leftOutNote(59) + "|" + HealthModel.leftOutNote(3599) + "|" + HealthModel.leftOutNote(3600) + "|" + HealthModel.leftOutNote(5400));
        // FINAL ZONE renewed on purpose (diff read): load() also fills d.zoneEstSec = z.estZones (was "... d.hr24LeftOutS = z.leftOutS; if (z.n > 0) ...")
        T.ok("S4 load(): the 24-h numbers come from day24 (read-only query with the lock bytes and dyn); the night's copy carries leftOut", hm.contains("try { Day24 z = day24(db, newest, maxHr); d.zoneSec = z.zones; d.hr24LeftOutS = z.leftOutS; d.zoneEstSec = z.estZones; if (z.n > 0) { d.hr24Mean = z.mean; d.hr24Min = z.min; d.hr24Max = z.max; } } catch (Throwable ignored) { }")
                && hm.contains("q = db.rawQuery(\"SELECT ts, hr, steps, substr(rec, 109, 2), substr(rec, 42, 4) FROM r18 WHERE ts >= ? AND ts <= ? ORDER BY ts\"") && hm.contains("d.hr24LeftOutS = base.hr24LeftOutS;"));
        // ---- S3: the walking correction per strap, lock-lost seconds only
        T.eq("S3 bias per strap A / B / C / H", "5.0/25.0/19.0/5.0", MgCalibrations.walkBias('A') + "/" + MgCalibrations.walkBias('B') + "/" + MgCalibrations.walkBias('C') + "/" + MgCalibrations.walkBias('H'));
        T.ok("S3 this copy's strap and bias", MgCalibrations.STRAP == me && MgCalibrations.WALK_BIAS == MgCalibrations.walkBias(me));
        T.eq("S3 walkHrLost: lost + 100 steps; locked + 100 steps; lost + 99 steps", (120.0 - MgCalibrations.WALK_BIAS) + "/120.0/120.0",
                MgCalibrations.walkHrLost(120, 100, true) + "/" + MgCalibrations.walkHrLost(120, 100, false) + "/" + MgCalibrations.walkHrLost(120, 99, true));
        T.eq("S3 copy A 5 / B 25 / C 19 on a lost walking second at 100 bpm", "95.0/75.0/81.0", MgCalibrations.walkHrLost(100, 120, true, MgCalibrations.walkBias('A')) + "/" + MgCalibrations.walkHrLost(100, 120, true, MgCalibrations.walkBias('B')) + "/" + MgCalibrations.walkHrLost(100, 120, true, MgCalibrations.walkBias('C')));
        T.eq("S3 text A", "the strap reads about 5 bpm high when walking with the pulse lock lost (chest strap, 105 min)", MgCalibrations.walkText('A'));
        T.eq("S3 text B / C", "the strap reads about 25 bpm high when walking with the pulse lock lost (chest strap, 105 min)|the strap reads about 19 bpm high when walking with the pulse lock lost (chest strap, 105 min)", MgCalibrations.walkText('B') + "|" + MgCalibrations.walkText('C'));
        T.ok("S3 the Activity detector scores walking minutes with this strap's bias; its cache version moved so cached days are redone", new ActivityDetector.Params().walkHrBias == MgCalibrations.WALK_BIAS && "5".equals(ActivityStore.CACHE_VERSION));
        { int n = 340; long t0 = 1_797_200_000L; long[] ts = new long[n]; int[] hr = new int[n], st = new int[n]; boolean[] lost = new boolean[n]; float[] dyn = new float[n];
          for (int i = 0; i < n; i++) { ts[i] = t0 + i; st[i] = (2 * i) & 0xFFFF; dyn[i] = 0.01f; hr[i] = 100; if (i >= 300) { lost[i] = true; hr[i] = 140; } }      // 120 steps a minute; lost 1-40 s, still: trusted
          HealthModel.Day24 z = HealthModel.day24(ts, hr, st, lost, dyn, n, t0, 167);
          long[] want = new long[5]; for (int i = 0; i < n; i++) want[HealthModel.zoneOfHr((int) Math.round(i >= 300 ? 140 - MgCalibrations.WALK_BIAS : 100), 167)]++;
          T.eq("S3 24-h zones: locked walking seconds uncorrected, lost walking seconds at heart rate minus this strap's bias", java.util.Arrays.toString(want), java.util.Arrays.toString(z.zones));
          T.ok("S3 (that day has 300 locked + 40 lost trusted seconds, none left out)", z.n == 340 && z.leftOutS == 0); }
        String act = T.text(SRC + "ActivityActivity.java").replaceAll("(?m)^.*// was: .*$", "");
        T.ok("S3 Activity texts give this strap's bias, no '24 bpm' left in the shown lines", act.contains("In such minutes \" + MgCalibrations.walkText(MgCalibrations.STRAP) + \", \"") && act.contains("so their intensity is scored at the strap rate minus \" + Math.round(MgCalibrations.WALK_BIAS) + \" bpm, not at face value.")
                && !act.contains("minus 24 bpm") && !act.contains("read 24 bpm higher"));
        String hs = T.text(SRC + "HrvScreen.java").replaceAll("(?m)^.*// was: .*$", "");
        T.ok("S3 the calibration card's walking line gives this strap's bias", hs.contains("In sustained walking %s, so use the H10 for those minutes.\", r.sustainedMin24, r.sustainedLost24, r.sustainedHr24, MgCalibrations.walkText(MgCalibrations.STRAP));") && !hs.contains("24 bpm too high"));
        for (String f : new String[] { "TodayModel.java", "StressV3.java", "StressModel.java", "DayLoad.java", "EnergyStore.java", "SleepNight.java", "DayLog.java" })
            T.ok("S3 stored rules keep 24 and their version: " + f + " has no 0.147.0 line", !T.text(SRC + f).contains("0.147.0"));
        T.ok("S3 effort (EFFORT_RULE 2) and stress still use the 0.122.0 correction (24)", DayLoad.EFFORT_RULE == 2 && MgCalibrations.WALK_HR_BIAS == 24.0 && T.text(SRC + "TodayModel.java").contains("int z = zoneOf(MgCalibrations.walkHr(median(mb[i], mc[i]), sm), maxHr);")
                && T.text(SRC + "StressV3.java").contains("M.hr = (float) MgCalibrations.walkHr(med, steps);") && T.text(SRC + "EnergyStore.java").contains("x.hr + (x.walkCorr ? MgCalibrations.WALK_HR_BIAS : 0.0)"));
        zone147();      // FINAL (main-session ZONE decision)
        System.exit(T.done());
    }

    /** FINAL ZONE (main-session decision, 20 Dec): the left-out seconds as their own grey band 'estimate (lock lost)', by zone at the walking-corrected heart rate; low / average /
     *  high and the zones stay over trusted seconds; display only. */
    static void zone147() throws Exception {
        int n = 4000; long t0 = 1_797_300_000L; long[] ts = new long[n]; int[] hr = new int[n], st = new int[n]; boolean[] lost = new boolean[n]; float[] dyn = new float[n];
        int steps = 0;
        for (int i = 0; i < n; i++) { ts[i] = t0 + i; hr[i] = 60; dyn[i] = 0.01f; st[i] = steps & 0xFFFF; }
        for (int i = 1000; i < 1600; i++) { lost[i] = true; hr[i] = 125; dyn[i] = 0.6f; }                                   // lost while moving, no steps: 600 s left out at 125 (zone 2 at max 167)
        for (int i = 2000; i < 2600; i++) { lost[i] = true; hr[i] = 140; dyn[i] = 0.6f; }                                   // lost while WALKING (120 steps a minute): left out, at 140 minus this strap's bias
        for (int i = 0; i < n; i++) { if (i >= 2000 && i < 2600) steps += 2; st[i] = steps & 0xFFFF; }
        HealthModel.Day24 z = HealthModel.day24(ts, hr, st, lost, dyn, n, t0, 167);
        int[] lv = HealthModel.trustLevels(ts, lost, dyn, n); MgCalibrations.MinuteSteps ms = new MgCalibrations.MinuteSteps(0L); for (int i = 0; i < n; i++) ms.feed(ts[i], st[i]);
        long[] want = new long[5]; long lo = 0, sum = 0, tn = 0; int mn = 999, mx = 0;
        for (int i = 0; i < n; i++) { if (hr[i] <= 30) continue; if (lv[i] != 0) { lo++; want[HealthModel.zoneOfHr((int) Math.round(MgCalibrations.walkHrLost(hr[i], ms.steps(ms.bucket(ts[i])), lost[i])), 167)]++; } else { tn++; sum += hr[i]; mn = Math.min(mn, hr[i]); mx = Math.max(mx, hr[i]); } }
        T.eq("ZONE: the estimate band by zone = each left-out second at its minute's walking-corrected heart rate (walkHrLost)", java.util.Arrays.toString(want), java.util.Arrays.toString(z.estZones));
        long es = 0; for (long v : z.estZones) es += v; T.eq("ZONE: the band adds up to the left-out seconds", z.leftOutS, es);
        T.ok("ZONE: the moving, lock-lost seconds are in it (" + z.leftOutS + " >= 1,200)", z.leftOutS >= 1200 && lo == z.leftOutS);
        int wz = HealthModel.zoneOfHr((int) Math.round(140 - MgCalibrations.WALK_BIAS), 167), sz = HealthModel.zoneOfHr(125, 167);
        T.ok("ZONE: walking lost seconds land in the zone of 140 minus this strap's bias (zone " + wz + "), the others at 125 (zone " + sz + ")", z.estZones[wz] >= 590 && z.estZones[sz] >= 590);
        T.eq("ZONE: low / average / high and the zones stay over trusted seconds only (as before: the first still-wrist seconds of a loss are trusted)", mn + "/" + mx + "/" + tn + "/" + (double) sum / tn, z.min + "/" + z.max + "/" + z.n + "/" + z.mean);
        long zs = 0; for (long v : z.zones) zs += v; T.eq("ZONE: the trusted zones add up to the trusted seconds", z.n, zs);
        T.eq("ZONE: copy B's bias (25) moves the walking band: 140 - 25 = 115 is steady (zone 2)", 2, HealthModel.zoneOfHr((int) Math.round(MgCalibrations.walkHrLost(140, 120, true, MgCalibrations.walkBias('B'))), 167));
        HealthModel.Day24 e = HealthModel.day24(new long[0], new int[0], new int[0], new boolean[0], new float[0], 0, 0L, 167);
        T.eq("ZONE: empty -> no band", "[0, 0, 0, 0, 0]", java.util.Arrays.toString(e.estZones));
        // FINAL N2 (REVIEW-FINAL) renewed on purpose (diff read): the band is 'estimate (lock lost)' (was 'estimate (moving, lock lost)'), here and in the line below
        T.eq("ZONE: band names", "Estimate|(lock lost)|estimate (lock lost)", HealthModel.EST_BAND_NAME + "|" + HealthModel.EST_BAND_WHY + "|" + HealthModel.EST_BAND);
        T.eq("ZONE: the line under the band (strap A: 5 bpm)", "Grey: 3h 10m estimate (lock lost), left out of the zones above and of low / average / high. At its heart rate with this strap's walking correction (minus about 5 bpm in walking minutes with the lock lost) it was easy 2h 00m, steady 1h 00m, hard 0h 10m.",
                HealthModel.estZoneLine(new long[] { 0, 7200, 3600, 600, 0 }, 'A'));
        T.ok("ZONE: the line names copy B's and C's correction; none / null -> ''", HealthModel.estZoneLine(new long[] { 60, 0, 0, 0, 0 }, 'B').contains("minus about 25 bpm") && HealthModel.estZoneLine(new long[] { 60, 0, 0, 0, 0 }, 'C').contains("minus about 19 bpm")
                && HealthModel.estZoneLine(new long[] { 60, 0, 0, 0, 0 }, 'C').endsWith("it was resting 0h 01m.") && "".equals(HealthModel.estZoneLine(new long[5], 'A')) && "".equals(HealthModel.estZoneLine(null, 'A')));
        String hm = T.text(SRC + "HealthModel.java");
        T.ok("ZONE: the night's copy carries the band; Data starts with an empty one", hm.contains("d.zoneEstSec = base.zoneEstSec;") && new HealthModel.Data().zoneEstSec.length == 5);
        String ha = T.text(SRC + "HealthActivity.java");
        T.ok("ZONE: the zone card draws the trusted bar then the grey band, and the estimate row + line after the zone rows (display only)", ha.contains("z.addView(zoneBar147(d), lp(-1, dpi(10), 12));") && ha.contains("        estBand147(z, d);\n")
                && ha.indexOf("estBand147(z, d);") < ha.indexOf("expandable(\"h_zones\", z, new Filler()") && ha.indexOf("z.addView(zoneBar147(d)") < ha.indexOf("estBand147(z, d);"));
        T.ok("ZONE: the band uses the left-out seconds; ZoneBarView (pinned) still gets only the trusted zones; the line comes from estZoneLine with this strap", ha.contains("long lo = d.hr24LeftOutS;") && ha.contains("r.addView(new ZoneBarView(this, d.zoneSec), new LinearLayout.LayoutParams(0, -1, (float) tr));")
                && ha.contains("String line = HealthModel.estZoneLine(d.zoneEstSec, MgCalibrations.STRAP);") && ha.contains("r.addView(tv(\"  \" + HealthModel.EST_BAND_NAME, 13, MUT, 400)") && ha.contains("r.addView(tv(HealthModel.EST_BAND_WHY, 12, MUT, 400));"));
        T.ok("ZONE: HealthViews (ZoneBarView) untouched", !T.text(SRC + "HealthViews.java").contains("0.147.0"));
        // NIT-8 (REVIEW-CODE-2): every second an estimate -> the 24-h row and Today strip show a dash with the note (they vanished)
        T.eq("NIT-8: allLeftOut", "\u2014 (9.1 h of estimates left out)|\u2014 (45 min of estimates left out)", HealthModel.allLeftOut(32760) + "|" + HealthModel.allLeftOut(2700));
        T.ok("NIT-8: the Heart page row and Today's strip fall back to it when there is no trusted second", ha.contains("; else if (d.hr24LeftOutS > 0) kv(p, \"Last 24 hours\", HealthModel.allLeftOut(d.hr24LeftOutS));")
                && ha.contains(": d.hr24LeftOutS > 0 ? HealthModel.allLeftOut(d.hr24LeftOutS) : \"\", 12, MUT, 400));"));
        { int m = 4000; long u0 = 1_797_400_000L; long[] us = new long[m]; int[] uh = new int[m], ust = new int[m]; boolean[] ul = new boolean[m]; float[] ud = new float[m];
          for (int i = 0; i < m; i++) { us[i] = u0 + i; uh[i] = 110; ul[i] = true; ud[i] = 0.5f; }
          HealthModel.Day24 y = HealthModel.day24(us, uh, ust, ul, ud, m, u0, 167);
          T.ok("NIT-8: a day with every second untrusted: no trusted second (max 0, so the row needs the fallback), all of it left out and in the band", y.n == 0 && y.max == 0 && y.leftOutS == m && y.estZones[HealthModel.zoneOfHr(110, 167)] == m); }
    }
}
