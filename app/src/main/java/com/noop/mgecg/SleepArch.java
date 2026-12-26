package com.noop.mgecg;

// FILE VERSION 0.146.0 (18 Dec 2026): (E1REM, E2DEEP) display only (SLEEPV / remeval / deepeval): REM and deep are shown as estimates, REM against your usual (middle half of the last 30 stored nights' REM %, from 7 nights) with its 7-night median (night_stats rem_min), deep with its 7-night mean (deep_min) and how much of it falls in the first third of the night; the age check reads the 7-night mean only, never one night; the REM latency row is the median of the app's own rule over the last 14 nights (cache prefs rem_lat, bed -> min; no schema change); 'REM episodes of 3 min or more' reads 'REM periods' (FIX146: the 15-min-merged count of SPEC E1 / the stager); the confident REM minutes say 'about 3 in 4 confirmed in lab tests'. NIGHT_RULE stays 16.
// FILE VERSION 0.150.0 (22 Dec 2026): (T) (N10, agent NORMSBODY) a comment on the source of SL8's expected_n3 band (not traced to one paper; agrees with SHHS and older men's percentiles). Comment only.
// FILE VERSION 0.141.0 (15 Dec 2026): (0.141.0 SLEEPPOLISH) the screen's 'settle min' column and the alcohol check's 'settle' read 'still before sleep' (the strap's own wait of about 10 minutes of stillness before it calls sleep, not how fast you fell asleep; the check's note says it cannot show alcohol's shorter time to fall asleep). The HRV first / last 3 h figures follow SleepNight's 0.141.0 rule (the night value's). Numbers otherwise unchanged.
// FILE VERSION 0.121.0 (7 Dec 2026): (SLP60) the p60 rule: analyse() applies it to each night (SleepNight.applyStagerWake on the Rest page's V3 result) and stages the night by its
//   mask (SleepNight.staged), so 'asleep h' and the stages read as on the Rest page; awake after sleep onset (total / second half, the alcohol medians) = the night's own
//   wall-clock WASO from first sleep (SleepNight.wake), on this screen and on Rest's ARCHITECTURE card. Without V3's trees: the frame, as before.
// FILE VERSION 0.120.0 (7 Dec 2026, review): confidenceRows with V3 counts minutes and share at 60 % or more on V3's blocks as drawn (StageRingLayout.fromV3), as the chips and
//   the hatching do; load() feeds V3 the Rest page's H10 beats and phone light (same stages, same cache entry); 'a fixed 90 min for every night came closer' (SL11b: 52 vs 57-65).
// FILE VERSION 0.120.0 (7 Dec 2026): (SL11c) V3 is the main estimate (HealthModel.V3_MAIN true): confidenceRows read 'Confidence 60 % or more' (V3's own confidence, not two
//   estimates agreeing); analyse() stages past nights with HealthModel.v3Cached on the same padded window as the Rest page (cached, pulse strength as there); the texts no longer
//   say the stager assumes deep early and REM late (V3 has no clock). Age check = SL8 expected_n3 itself (deep 10-30 % under 40; at 40-59 men 3-25 % typical 13,
//   women 5-28 % typical 17, by Healthspan's 'male' setting, default male as there; 1-22 % from 60; was 3-28 % for both) and SL9 REM 12-28 %, flags only.
// FILE VERSION 0.119.0 (6 Dec 2026): (SL11) V3 as the main estimate when HealthModel.V3_MAIN; age check deep 3-28 % at 40-59 and REM 12-28 % (flags only). (review) confidenceRows counts
//   agreed minutes with the rule of the ring and the agree rows (HealthActivity.sureBins) and says 'agreed', not 'sure'.
// FILE VERSION 0.34.0 (1 Nov 2026): sleep architecture: stage confidence by stage, the age check, architecture metrics (REM latency, REM episodes, deep and REM by half of the night, waking in the second half)
// for the last night in the Sleep tab, and a screen with the same numbers for the last nights next to the drinks you logged (the alcohol pattern check). The stages are the app's own estimate (heart rate and
// movement, with a second pass using the strap's beat intervals to mark disagreement); nothing here is a polysomnography measurement.

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import static com.noop.mgecg.HealthViews.*;

final class SleepArch {
    private SleepArch() {}

    static final int WAKE = 0, LIGHT = 1, DEEP = 2, REM = 3;

    static final class Arch {
        final double[] mins = new double[4];                      // wake, light, deep, REM (minutes)
        double remLatency = Double.NaN, deep1, deep2, rem1, rem2, waso, waso2; int remEpisodes;
        double deepT1;      // 0.146.0 E2DEEP: deep minutes in the first third of the sleep period (onset to end; deep before onset counts as early)
        double sleepMin() { return mins[LIGHT] + mins[DEEP] + mins[REM]; }
        double share(int stage) { double s = sleepMin(); return s <= 0 ? Double.NaN : 100.0 * mins[stage] / s; }
    }

    private static int idx(String s) { return "wake".equals(s) ? WAKE : "deep".equals(s) ? DEEP : "rem".equals(s) ? REM : LIGHT; }

    /** Architecture of one night from stage segments (stage strings wake / light / deep / rem) between bed and end (unix seconds). */
    static Arch of(List<SleepStager.Segment> seg, long bed, long end) {
        Arch a = new Arch(); if (seg == null || seg.isEmpty()) return a;
        long onset = -1;
        for (SleepStager.Segment s : seg) if (!"wake".equals(s.stage) && Math.min(s.end, end) - Math.max(s.start, bed) >= 300) { onset = Math.max(s.start, bed); break; }
        if (onset < 0) onset = bed;
        long mid = (onset + end) / 2;
        long third = onset + (end - onset) / 3;      // 0.146.0 E2DEEP
        for (SleepStager.Segment s : seg) {
            long s0 = Math.max(s.start, bed), s1 = Math.min(s.end, end); if (s1 <= s0) continue; int k = idx(s.stage); a.mins[k] += (s1 - s0) / 60.0;
            if (k == DEEP) a.deepT1 += Math.max(0L, Math.min(s1, third) - s0) / 60.0;      // 0.146.0 E2DEEP
            long h1 = Math.min(s1, mid) - s0, h2 = s1 - Math.max(s0, mid); if (h1 < 0) h1 = 0; if (h2 < 0) h2 = 0;
            if (k == DEEP) { a.deep1 += h1 / 60.0; a.deep2 += h2 / 60.0; }
            if (k == REM) { a.rem1 += h1 / 60.0; a.rem2 += h2 / 60.0; if (s1 - s0 >= 180) { a.remEpisodes++; if (Double.isNaN(a.remLatency)) a.remLatency = (s0 - onset) / 60.0; } }
            if (k == WAKE && s0 >= onset) { a.waso += (s1 - s0) / 60.0; a.waso2 += h2 / 60.0; }
        }
        return a;
    }

    // ------------------------------------------------------------------ staging of a past night (same recipe as the Sleep tab)
    private static List<SleepStager.Sec> secsFrom(List<byte[]> recs, boolean withRr) {
        List<SleepStager.Sec> out = new ArrayList<SleepStager.Sec>(recs.size()); long last = -1;
        for (byte[] f : recs) {
            if (!R18Codec.isR18(f)) continue; long t = R18Codec.ts(f); if (t == last) continue; last = t;
            SleepStager.Sec s = new SleepStager.Sec(); s.ts = t; int h = R18Codec.hr(f); if (h > 30) s.hr = h;
            s.gx = R18Codec.f32(f, 45); s.gy = R18Codec.f32(f, 49); s.gz = R18Codec.f32(f, 53);
            if (Double.isNaN(s.gx) || Double.isInfinite(s.gx) || Double.isNaN(s.gy) || Double.isNaN(s.gz)) { s.gx = s.gy = s.gz = Double.NaN; }
            if (withRr) { int n = Math.min(4, R18Codec.u8(f, 23)); double[] rr = new double[n]; int k = 0; for (int i = 0; i < n; i++) { double v = R18Codec.rr(f, i); if (v > 300 && v < 2000) rr[k++] = v; } s.rr = Arrays.copyOf(rr, k); }
            out.add(s);
        }
        return out;
    }

    static final class Night {
        long bed, end; double tibH, tstH, agreePct, settle = Double.NaN, hrFirst3 = Double.NaN, hrLast3 = Double.NaN, rmFirst3 = Double.NaN, rmLast3 = Double.NaN; Arch arch = new Arch(); int drinks, dry;
    }

    /** Stages one night from its per-second records (with a margin either side); null when no night is found. */
    static Night analyse(List<byte[]> recs) { return analyse(recs, null); }

    /** 0.120.0 review: c != null -> V3 gets the Rest page's inputs for the night too (H10 beats and phone light, as HealthModel.forNight), so this screen reads the same
     *  stages as the Rest page and shares its cache entry (without them the key differs whenever the phone logged light: a second V3 run, and lux > 10 can move wake). */
    static Night analyse(List<byte[]> recs, Context c) {
        SleepNight.Night nt = SleepNight.analyse(recs); if (nt == null) return null;
        List<byte[]> night = new ArrayList<byte[]>(), padded = new ArrayList<byte[]>();
        for (byte[] f : recs) { long t = R18Codec.ts(f); if (t >= nt.bedTs && t <= nt.endTs) night.add(f); if (t >= nt.bedTs - 600L && t <= nt.endTs + 600L) padded.add(f); }
        if (night.size() < 1800) return null;
        List<SleepStager.Segment> a = SleepStager.stage(nt.bedTs, nt.endTs, secsFrom(night, false)), b = SleepStager.stage(nt.bedTs, nt.endTs, secsFrom(night, true));
        if (HealthModel.V3_MAIN) {                                     // 0.119.0 (SL11): V3 is the main estimate; agreement is then V3 against today's stager
            // 0.120.0 (SL11c): the Rest page's window (+-10 min) and cache, so a night reads the same here as there; review: with its H10 beats and phone light too
            List<double[]> h10 = null; long[] luxT = null; double[] lux = null;
            if (c != null) {
                try { Object[] lx = HealthModel.phoneLux(DayLog.db(c), nt.bedTs - 600L, nt.endTs + 600L); luxT = (long[]) lx[0]; lux = (double[]) lx[1]; } catch (Throwable ignored) { }
                try { h10 = H10Hrv.beatsBetween(c, nt.bedTs - 600L, nt.endTs + 600L); } catch (Throwable ignored) { }
            }
            SleepStagerV3.Result v = null;
            try { v = HealthModel.v3Cached(padded, nt.bedTs, nt.endTs, h10, luxT, lux); } catch (Throwable ignored) { v = null; }
            boolean main = v != null && !v.segs.isEmpty() && v.withTrees;                                                   // review: without trees today's stager, as HealthModel
            SleepNight.applyStagerWake(nt, main ? v : null);                                                                // 0.121.0: the p60 rule, as HealthModel.stagesFor
            SleepNight.Staged st = main ? SleepNight.staged(nt, v) : null;
            if (main) { b = a; a = SleepStagerV3.asSegments(st != null ? st.r : v); }
        }
        Night n = new Night(); n.bed = nt.bedTs; n.end = nt.endTs; n.tibH = nt.tibH; n.tstH = nt.tstH; n.arch = of(a, nt.bedTs, nt.endTs); n.settle = nt.settleMin; n.hrFirst3 = nt.hrFirst3; n.hrLast3 = nt.hrLast3; n.rmFirst3 = nt.rmFirst3; n.rmLast3 = nt.rmLast3;
        wasoOf(n.arch, nt);                                                                                                  // 0.121.0: the night's own WASO (mask), not the stage segments'
        int ag = 0, tot = 0; for (long t = nt.bedTs + 15; t < nt.endTs; t += 30) { int x = at(a, t), y = at(b, t); if (x < 0) continue; tot++; if (x == y) ag++; } n.agreePct = tot == 0 ? Double.NaN : 100.0 * ag / tot;
        return n;
    }
    /** 0.121.0: awake after sleep onset (total / second half) from the night's mask when it has one (SleepNight.wake: wall clock from first sleep, as MG_sleep124), so the
     *  architecture rows, this screen, the alcohol medians and the Rest page's 'awake after you first fell asleep' are one number. */
    static void wasoOf(Arch a, SleepNight.Night nt) {
        if (a == null || nt == null || Double.isNaN(nt.wasoMin) || Double.isNaN(nt.waso2Min)) return;
        a.waso = nt.wasoMin; a.waso2 = nt.waso2Min;
    }

    private static int at(List<SleepStager.Segment> seg, long t) { for (SleepStager.Segment s : seg) if (t >= s.start && t < s.end) return idx(s.stage); return -1; }

    /** The last nights from the day logger with the drinks logged around each (call off the main thread). */
    static List<Night> load(Context c, List<TodayModel.NightStat> nights, int max) {
        List<Night> out = new ArrayList<Night>(); List<Long> drinks = new ArrayList<Long>(), dry = new ArrayList<Long>();
        try { HrvScreen.SQLiteHelper.markers(c, "alcohol", drinks); HrvScreen.SQLiteHelper.markers(c, "no_alcohol", dry); } catch (Throwable ignored) { }
        List<TodayModel.NightStat> ns = new ArrayList<TodayModel.NightStat>(nights); Collections.sort(ns, new java.util.Comparator<TodayModel.NightStat>() { @Override public int compare(TodayModel.NightStat x, TodayModel.NightStat y) { return Long.compare(y.bed, x.bed); } });
        int cnt = 0;
        for (TodayModel.NightStat s : ns) {
            if (cnt++ >= max) break;
            try {
                // was: Cursor cu = DayLog.db(c).rawQuery("SELECT rec FROM r18 WHERE ts BETWEEN ? AND ? ORDER BY ts", new String[] { String.valueOf(s.bed - 7200L), String.valueOf(s.bed + 13 * 3600L) });      // 0.155.0 TWOSLEEPS (was)
                Cursor cu = DayLog.db(c).rawQuery("SELECT rec FROM r18 WHERE ts BETWEEN ? AND ? ORDER BY ts", new String[] { String.valueOf(s.bed - 7200L), String.valueOf(s.end > s.bed ? s.end + 600L : s.bed + 13 * 3600L) });      // 0.155.0 TWOSLEEPS
                List<byte[]> recs = new ArrayList<byte[]>(); try { while (cu.moveToNext()) { byte[] b = cu.getBlob(0); if (b != null) recs.add(b); } } finally { cu.close(); }
                Night n = analyse(recs, c); if (n == null) continue;      // 0.120.0 review: the Rest page's V3 inputs
                noteRemLatency(c, n.bed, n.arch.remLatency);      // 0.146.0 E1REM: each night staged here fills the REM latency cache (the same stages and rule as the Rest page)
                for (long m : drinks) if (m / 1000L >= n.bed - 10L * 3600L && m / 1000L <= n.bed + 3600L) n.drinks++;
                for (long m : dry) if (m / 1000L >= n.bed - 10L * 3600L && m / 1000L <= n.bed + 3600L) n.dry++;
                out.add(n);
            } catch (Throwable ignored) { }
        }
        return out;
    }

    // ------------------------------------------------------------------ Sleep tab rows for the last night
    /** Rows {label, value} for the stage confidence and age check card. */
    static List<String[]> confidenceRows(HealthModel.Data d, double age) { return confidenceRows(d, age, d == null ? null : d.binSure); }

    /** 0.119.0 review: ok = per five-minute bin whether the shown stage is backed (HealthActivity.sureBins: the second estimate V3 where it ran, else today's two-run
     *  agreement), so this card counts with the same rule as the ring, the hypnogram and the 'agree' rows; the words say 'agreed', never 'sure'. */
    static List<String[]> confidenceRows(HealthModel.Data d, double age, boolean[] ok) { return confidenceRows(d, age, ok, null); }
    // Source of SL8 expected_n3 (NORMSBODY N10, 22 Dec 2026): SL8 is this project's audit item, not a paper, and the band is not traced to one published table. It agrees with the Sleep Heart Health Study (Redline 2004: women had about twice men's slow-wave sleep; Walsleben 2004: men lose about 1.9 points a decade) and with older men's percentiles (Smagula 2016).      // 0.150.0 T: N10

    /** 0.120.0 (SL11c): SL8 expected_n3 (AASM-scored deep % of sleep, flags only): {low, typical, high}; male null = the Healthspan default (male), as Healthspan reads it. */
    static double[] expectedN3(double age, Boolean male) {
        if (age < 40) return new double[] {10, 20, 30};
        if (age < 60) return male == null || male ? new double[] {3, 13, 25} : new double[] {5, 17, 28};
        return new double[] {1, 10, 22};
    }

    /** SL9: REM 12-28 % of sleep (flags only). */
    static final double REM_LO = 12, REM_HI = 28;

    static List<String[]> confidenceRows(HealthModel.Data d, double age, boolean[] ok, Boolean male) {
        List<String[]> r = new ArrayList<String[]>(); if (d == null || d.binStage == null || d.binStage.length == 0) return r;
        int[] sure = new int[4], all = new int[4]; int sb = 0, ab = 0;
        for (int i = 0; i < d.binStage.length; i++) { int k = d.binStage[i]; if (k < 0) continue; all[k]++; ab++; if (ok != null && i < ok.length && ok[i]) { sure[k]++; sb++; } }
        String[] nm = { "Awake", "Light", "Deep", "REM" }; int[] order = { DEEP, REM, LIGHT, WAKE };
        boolean v3 = d.stagesFromV3;                                   // 0.120.0 (SL11c): V3's own confidence, not two estimates agreeing
        // 0.120.0 review: with V3 the minutes and the share at 60 % or more are counted on V3's blocks as drawn (StageRingLayout.fromV3: the hatching, the chips and THE
        // WHOLE NIGHT row), not on the 5-min bins, so this card never disagrees with them (bins gave 69 % beside 'Hatched: 34 %' on SL5's plain_7)
        List<StageRingLayout.Block> vb = v3 ? StageRingLayout.fromV3(d.stagesV3) : null; boolean byBlocks = vb != null && !vb.isEmpty();
        long[] okSecs = byBlocks ? StageRingLayout.sureSecs(vb) : null;
        for (int k : order) { double tot = d.stageSecs[k] / 60.0, okMin = byBlocks ? okSecs[k] / 60.0 : sure[k] * 5.0; r.add(v3 ? new String[] { nm[k] + ", total (confidence 60 % or more)", String.format(Locale.UK, "%.0f min  (%.0f min)", tot, Math.min(tot, okMin)) }
                : new String[] { nm[k] + ", total (agreed)", String.format(Locale.UK, "%.0f min  (%.0f min agreed)", tot, Math.min(tot, sure[k] * 5.0)) }); }
        if (v3) for (int i = 0; i < r.size(); i++) if (r.get(i)[0].equals(nm[REM] + ", total (confidence 60 % or more)")) r.set(i, confidentRemRow(d.stageSecs[REM] / 60.0, byBlocks ? okSecs[REM] / 60.0 : sure[REM] * 5.0));      // 0.146.0 E1REM: the same row, reworded (no second line)
        r.add(new String[] { v3 ? "Confidence 60 % or more" : "The two estimates agree on", byBlocks ? (100 - StageRingLayout.unsurePct(vb)) + " % of the night" : ab == 0 ? "-" : Math.round(100.0 * sb / ab) + " % of the night" });
        double sleep = (d.stageSecs[LIGHT] + d.stageSecs[DEEP] + d.stageSecs[REM]) / 60.0;
        if (sleep > 60) {
            double dp = 100.0 * d.stageSecs[DEEP] / 60.0 / sleep, rp = 100.0 * d.stageSecs[REM] / 60.0 / sleep;
            // was: r.add(new String[] { "Share of sleep: deep / REM", String.format(Locale.UK, "%.0f %% / %.0f %%", dp, rp) });      // 0.146.0 E1REM (was)
            List<double[]> prior = priorNights(d.nights, shownBed(d));      // 0.146.0 E1REM: the stored nights before this one (V3 stage minutes, not partial)
            // was: Week wk = week(prior, d.stageSecs[DEEP] / 60.0, d.stageSecs[REM] / 60.0, sleep);      // 0.146.0 E2DEEP: this night and the 6 stored before it      // 0.155.0 PARTWEEK (was)
            Week wk = week(prior, d.day != null && d.day.night != null && d.day.night.partial ? Double.NaN : d.stageSecs[DEEP] / 60.0, d.stageSecs[REM] / 60.0, sleep);      // 0.146.0 E2DEEP: this night and the 6 stored before it      // 0.155.0 PARTWEEK
            r.addAll(stageRows(prior, wk, dp, rp));      // 0.146.0 E1REM: REM and deep as estimates, REM against your usual, the 7-night median / mean
            // 0.119.0 (SL8 / SL9): AASM-scored ranges, men and women together (SL8 expected_n3: deep 10-30 % under 40, 3-28 % at 40-59, 1-22 % from 60; HMC lab nights at
            // age ~54: deep median 24 %, REM 19 % [14-23]); REM 12-28 % (SL9). Was 20 - 0.375 x (age - 22.5) +- 3.5 for deep (5-12 % at 53, out of date) and 20-25 % for REM. Flags only.
            // 0.120.0 (SL11c): SL8 expected_n3 itself (by sex when the Healthspan setting gives it; at 40-59 men 3-25 %, women 5-28 %) and SL9 REM 12-28 %. Flags only.
            double[] n3 = expectedN3(age, male); double dLo = n3[0], dHi = n3[2];
            r.add(new String[] { "Usual at your age: deep / REM", String.format(Locale.UK, "about %.0f to %.0f %% (typical %.0f) / %.0f to %.0f %%", dLo, dHi, n3[1], REM_LO, REM_HI) });
            // was: StringBuilder v = new StringBuilder();      // 0.146.0 E2DEEP (was)
            // was: if (dp > dHi) v.append("Deep is above the usual range. "); if (dp < dLo) v.append("Deep is below the usual range. "); if (rp > REM_HI) v.append("REM is above the usual range. "); if (rp < REM_LO) v.append("REM is below the usual range. ");      // 0.146.0 E2DEEP (was)
            // was: r.add(new String[] { "Reading", v.length() == 0 ? "Within the usual ranges." : v.toString().trim() });      // 0.146.0 E2DEEP (was)
            r.add(new String[] { "Reading", ageReading(wk, dLo, dHi) });      // 0.146.0 E2DEEP: the age check on the 7-night mean only, never one night
        }
        return r;
    }

    /** Rows {label, value} for the architecture card (computed from the stages the Sleep tab already holds). */
    // was: static List<String[]> architectureRows(HealthModel.Data d, long bed, long end) {      // 0.146.0 E1REM (was)
    static List<String[]> architectureRows(HealthModel.Data d, long bed, long end, double[] lat14) {      // 0.146.0 E1REM: lat14 = the REM latencies of the newest 14 nights (remLatencies; null = none)
        List<String[]> r = new ArrayList<String[]>(); if (d == null || d.stages == null || d.stages.isEmpty()) return r; Arch a = of(d.stages, bed, end);
        if (d.day != null && d.day.night != null && d.day.night.bedTs == bed && d.day.night.endTs == end) wasoOf(a, d.day.night);      // 0.121.0
        r.add(new String[] { "Awake after sleep onset: total / second half", Math.round(a.waso) + " / " + Math.round(a.waso2) + " min" });
        // was: r.add(new String[] { "REM latency (stager's estimate)", Double.isNaN(a.remLatency) ? "no REM found" : Math.round(a.remLatency) + " min" });      // 0.146.0 E1REM (was)
        r.add(new String[] { "REM latency", latencyText(lat14) });      // 0.146.0 E1REM: the median of the app's own rule over the newest 14 nights; one night's value is not shown
        // was: r.add(new String[] { "REM episodes of 3 min or more", String.valueOf(a.remEpisodes) });      // 0.146.0 E1REM (was)
        r.add(new String[] { "REM periods", String.valueOf(remPeriods(d.stages, bed, end)) });      // 0.146.0 E1REM: FIX146 (review R4): the SPEC / SLEEPV meaning, REM stretches merged across gaps under 15 min
        r.add(new String[] { "Deep: first half / second half of the night", Math.round(a.deep1) + " / " + Math.round(a.deep2) + " min" });
        r.add(new String[] { "Deep in the first third of the night", frontText(a) });      // 0.146.0 E2DEEP: front-loading in plain words
        r.add(new String[] { "REM: first half / second half", Math.round(a.rem1) + " / " + Math.round(a.rem2) + " min" });
        // was: if (d.stagesFromV3) r.add(new String[] { "Read with care", "The stager has no clock: it does not assume deep early or REM late, it fits the night's own 70-130 min cycle. On 195 lab nights its REM latency was off by about an hour on average (a fixed 90 min for every night came closer), and its deep in the second half only loosely followed the lab's, so read these halves and the REM latency loosely. The awake time and your heart rate and HRV across the night are measured." });      // 0.146.0 E1REM (was)
        if (d.stagesFromV3) r.add(new String[] { "Read with care", "The stager has no clock: it does not assume deep early or REM late, it fits the night's own 70-130 min cycle. On 195 lab nights its REM latency was off by about an hour on average (a fixed 90 min for every night came closer), so the REM latency is shown only as the median of your last 14 nights; its deep in the second half only loosely followed the lab's, so read these halves loosely. The awake time and your heart rate and HRV across the night are measured." });      // 0.146.0 E1REM
        else r.add(new String[] { "Read with care", "The stager assumes deep sleep early and REM late (its cycle prior), so these halves and the REM latency reflect that assumption and cannot confirm the pattern. The awake time and your heart rate and HRV across the night are measured, not assumed." });
        return r;
    }

    // ------------------------------------------------------------------ screen: the last nights and the alcohol pattern check
    private static String f0(double v) { return Double.isNaN(v) ? "-" : String.format(Locale.UK, "%.0f", v); }
    private static double med(List<Double> v) { if (v.isEmpty()) return Double.NaN; List<Double> b = new ArrayList<Double>(v); Collections.sort(b); int n = b.size(); return n % 2 == 1 ? b.get(n / 2) : 0.5 * (b.get(n / 2 - 1) + b.get(n / 2)); }

    static void show(final Activity a, final HealthModel.Data d) {
        final Dialog dlg = new Dialog(a, android.R.style.Theme_Black_NoTitleBar_Fullscreen); dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout root = new LinearLayout(a); root.setOrientation(LinearLayout.VERTICAL); root.setBackgroundColor(BG); int pad = Math.round(dp(a, 16)); root.setPadding(pad, Math.round(dp(a, 30)), pad, Math.round(dp(a, 14)));
        LinearLayout top = new LinearLayout(a); top.setOrientation(LinearLayout.HORIZONTAL); top.setGravity(Gravity.CENTER_VERTICAL);
        // was: top.addView(HeartGraph.label(a, "Sleep architecture", 22, INK, 300)); top.addView(new View(a), new LinearLayout.LayoutParams(0, 1, 1f));      // 0.155.0 SCREENS (was)
        top.addView(HeartGraph.label(a, "Sleep architecture", 22, INK, 300), new LinearLayout.LayoutParams(0, -2, 1f));      // 0.155.0 SCREENS
        TextView close = HeartGraph.pill(a, "Close", 0x1AFFFFFF, INK); close.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { dlg.dismiss(); } }); top.addView(close); root.addView(top);
        final LinearLayout col = new LinearLayout(a); col.setOrientation(LinearLayout.VERTICAL); ScrollView sv = new ScrollView(a); sv.addView(col); root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
        final TextView status = HeartGraph.label(a, "Staging the last nights from the day logger...", 13, MUT, 400); col.addView(status, HeartGraph.lp(a, -1, -2, 14)); dlg.setContentView(root); dlg.show();
        final List<TodayModel.NightStat> nights = new ArrayList<TodayModel.NightStat>(d.nights);
        new Thread(new Runnable() { @Override public void run() {
            List<Night> r0 = null; try { r0 = load(a, nights, 12); } catch (Throwable ignored) { }
            final List<Night> r = r0;
            a.runOnUiThread(new Runnable() { @Override public void run() { try { fill(a, col, status, r); } catch (Throwable ignored) { } } });
        } }, "sleep-arch").start();
    }

    private static TextView text(Context a, String t, int sp, int color) { TextView x = HeartGraph.label(a, t, sp, color, 400); x.setLineSpacing(0, 1.25f); return x; }

    private static void fill(Activity a, LinearLayout col, TextView status, List<Night> nights) {
        if (nights == null || nights.isEmpty()) { status.setText("No staged nights yet."); return; }
        col.removeView(status); SimpleDateFormat f = new SimpleDateFormat("EEE d MMM", Locale.UK); StringBuilder sb = new StringBuilder();
        // was: sb.append("EACH NIGHT\nin bed h | asleep h | settle min | awake in 2nd half min | heart rate first 3 h / last 3 h | HRV first 3 h / last 3 h (optical) | drinks\n");      // 0.141.0 SLEEPPOLISH (was)
        sb.append("EACH NIGHT\nin bed h | asleep h | still before sleep min | awake in 2nd half min | heart rate first 3 h / last 3 h | HRV first 3 h / last 3 h (optical) | drinks\n");      // 0.141.0 SLEEPPOLISH (A): the strap's stillness wait before it calls sleep
        for (Night n : nights) {
            Arch x = n.arch; sb.append(f.format(new Date(n.bed * 1000L))).append(":  ").append(String.format(Locale.UK, "%.1f", n.tibH)).append(" | ").append(String.format(Locale.UK, "%.1f", n.tstH)).append(" | ").append(f0(n.settle)).append(" | ").append(f0(x.waso2)).append(" | ")
              .append(f0(n.hrFirst3)).append("/").append(f0(n.hrLast3)).append(" | ").append(f0(n.rmFirst3)).append("/").append(f0(n.rmLast3)).append(" | ")
              .append(n.drinks > 0 ? String.valueOf(n.drinks) : n.dry > 0 ? "none (marked)" : "-").append('\n');
        }
        TextView t1 = text(a, sb.toString().trim(), 11, INK); t1.setTypeface(android.graphics.Typeface.MONOSPACE); col.addView(t1, HeartGraph.lp(a, -1, -2, 8));
        List<List<Double>> dg = new ArrayList<List<Double>>(), yg = new ArrayList<List<Double>>(); for (int i = 0; i < 5; i++) { dg.add(new ArrayList<Double>()); yg.add(new ArrayList<Double>()); } int nd = 0, ny = 0;
        for (Night n : nights) {
            double[] v = { n.settle, n.arch.waso2, n.hrFirst3, n.rmFirst3, n.rmLast3 };
            if (n.drinks > 0) { nd++; for (int i = 0; i < 5; i++) if (!Double.isNaN(v[i])) dg.get(i).add(v[i]); }
            else if (n.dry > 0) { ny++; for (int i = 0; i < 5; i++) if (!Double.isNaN(v[i])) yg.get(i).add(v[i]); }
        }
        // was: String cmp = (nd >= 2 && ny >= 2) ? String.format(Locale.UK, "After drinks (%d nights): settle %s min, awake in the second half %s min, heart rate in the first 3 h %s, HRV first 3 h %s and last 3 h %s ms.\nAlcohol-free (%d nights): %s, %s, %s, %s, %s.", nd, f0(med(dg.get(0))), f0(med(dg.get(1))), f0(med(dg.get(2))), f0(med(dg.get(3))), f0(med(dg.get(4))), ny, f0(med(yg.get(0))), f0(med(yg.get(1))), f0(med(yg.get(2))), f0(med(yg.get(3))), f0(med(yg.get(4))))      // 0.141.0 SLEEPPOLISH (was)
        String cmp = (nd >= 2 && ny >= 2) ? String.format(Locale.UK, "After drinks (%d nights): still before sleep %s min, awake in the second half %s min, heart rate in the first 3 h %s, HRV first 3 h %s and last 3 h %s ms.\nAlcohol-free (%d nights): %s, %s, %s, %s, %s.", nd, f0(med(dg.get(0))), f0(med(dg.get(1))), f0(med(dg.get(2))), f0(med(dg.get(3))), f0(med(dg.get(4))), ny, f0(med(yg.get(0))), f0(med(yg.get(1))), f0(med(yg.get(2))), f0(med(yg.get(3))), f0(med(yg.get(4))))      // 0.141.0 SLEEPPOLISH (A)
            : String.format(Locale.UK, "Your own comparison needs at least 2 nights of each. Logged so far: %d with drinks, %d alcohol-free. Use the A drink and No alcohol today buttons on the HRV screen.", nd, ny);
        LinearLayout c = new LinearLayout(a); c.setOrientation(LinearLayout.VERTICAL); c.setBackground(glass(a, 18)); int p = Math.round(dp(a, 16)); c.setPadding(p, p, p, p);
        c.addView(HeartGraph.label(a, "ALCOHOL PATTERN CHECK", 11, MUT, 400)); c.addView(text(a, cmp, 13, INK), HeartGraph.lp(a, -1, -2, 8));
        // was: c.addView(text(a, "What a review of 20 studies in healthy volunteers found (Ebrahim 2013): at every dose alcohol shortens the time to fall asleep, makes the first half more consolidated and the second half more disrupted, delays the first REM period, raises slow-wave sleep in the first half, and lowers total REM at moderate and high doses. The table uses what the strap measures (settling time, waking in the second half, heart rate and HRV). Deep and REM timing are left out: " + (HealthModel.V3_MAIN ? "on lab nights the stager's timing of the first REM was off by about an hour on average, too loose to test that part of the pattern." : "the stager assumes deep early and REM late, so it cannot test that part of the pattern."), 12, MUT), HeartGraph.lp(a, -1, -2, 10));      // 0.141.0 SLEEPPOLISH (was)
        c.addView(text(a, "What a review of 20 studies in healthy volunteers found (Ebrahim 2013): at every dose alcohol shortens the time to fall asleep, makes the first half more consolidated and the second half more disrupted, delays the first REM period, raises slow-wave sleep in the first half, and lowers total REM at moderate and high doses. The table uses what the strap measures (the stillness before the strap called sleep, waking in the second half, heart rate and HRV). Still before sleep is the strap's own wait of about 10 minutes of stillness, not how fast you fell asleep, so it cannot show the shorter time to fall asleep. Deep and REM timing are left out: " + (HealthModel.V3_MAIN ? "on lab nights the stager's timing of the first REM was off by about an hour on average, too loose to test that part of the pattern." : "the stager assumes deep early and REM late, so it cannot test that part of the pattern."), 12, MUT), HeartGraph.lp(a, -1, -2, 10));      // 0.141.0 SLEEPPOLISH (A)
        col.addView(c, HeartGraph.lp(a, -1, -2, 12));
        TextView lim = text(a, HealthModel.V3_MAIN ? "Stage totals are the app's own estimates (sleep stager V3: heart rate, beat intervals and movement, fitted on 195 lab sleep studies), not polysomnography, so look at changes between nights rather than the totals."
                : "Stage totals are the app's own estimates from heart rate and movement, not polysomnography. On your 8 nights of 21 to 31 Oct they put deep at 11 to 26 % and REM at 10 to 45 % of sleep, above the usual ranges for your age, so look at changes between nights rather than the totals.", 12, MUT); col.addView(lim, HeartGraph.lp(a, -1, -2, 6));
    }
    // 0.146.0 E1REM begin
    // ------------------------------------------------------------------ 0.146.0 (E1 REM / E2 deep, display only): estimates, your usual, the 7-night median / mean, the 14-night REM latency
    // Why (SLEEPV 18 Dec, remeval / deepeval 'what to show'): on the bench one night's REM is off by 9-12 points and deep by ~11, the per-night REM latency by about an hour, so
    // the card shows each night as an estimate, REM against your own usual, and only multi-night figures for the latency and the age check. Nothing here changes a stored value.
    /** Nights for your usual REM (the newest 30 stored before this night), from 7; the 7-night set (this night + the 6 stored before); the REM latency median (newest 14, from 7). */
    static final int USUAL_NIGHTS = 30, USUAL_MIN = 7, WEEK_NIGHTS = 7, LAT_NIGHTS = 14, LAT_MIN = 7;
    /** Two bed times closer than this are one night (HealthActivity.nightIdx's rule). */
    static final long SAME_NIGHT_S = 3600L;
    /** The REM latency cache: preferences file rem_lat, key = the night's bed (unix s), value = the app's own REM latency in minutes (NO_REM = no REM stretch of 3 min). */
    static final String LAT_PREFS = "rem_lat";
    static final float NO_REM = -9999f;
    static final long LAT_KEEP_S = 60L * 86400L, LAT_SPAN_S = 28L * 86400L;

    /** The stage-confidence row of REM with V3, reworded (0.146.0): 'N min confident REM - about 3 in 4 confirmed in lab tests' (bench T4b: confident REM precision .72-.94 on 3 lab sets). */
    static String[] confidentRemRow(double totMin, double okMin) {
        return new String[] { "REM, total (confidence 60 % or more)", String.format(Locale.UK, "%.0f min  (%.0f min confident REM - about 3 in 4 confirmed in lab tests)", totMin, Math.min(totMin, okMin)) };
    }

    /** The bed time of the night the card shows (the Rest page's night; the bins' start without one). */
    static long shownBed(HealthModel.Data d) { return d == null ? 0L : d.day != null && d.day.night != null ? d.day.night.bedTs : d.binStart; }

    /** {deep, REM, sleep} minutes of a stored night with V3's stage minutes, or null (no stages, part of the night missing, or 60 min asleep or less). */
    static double[] stagesOf(TodayModel.NightStat s) {
        if (s == null || s.partial || Double.isNaN(s.deepMin) || Double.isNaN(s.remMin) || Double.isNaN(s.lightMin)) return null;
        double sl = s.lightMin + s.deepMin + s.remMin;
        return sl > 60 ? new double[] { s.deepMin, s.remMin, sl } : null;
    }

    /** The stored nights before bed (more than SAME_NIGHT_S earlier) with stages, oldest first: {bed, deep, REM, sleep} minutes. */
    static List<double[]> priorNights(List<TodayModel.NightStat> nights, long bed) {
        List<double[]> o = new ArrayList<double[]>(); if (nights == null) return o;
        for (TodayModel.NightStat s : nights) { if (s == null || s.bed >= bed - SAME_NIGHT_S) continue; double[] x = stagesOf(s); if (x != null) o.add(new double[] { s.bed, x[0], x[1], x[2] }); }
        Collections.sort(o, new java.util.Comparator<double[]>() { @Override public int compare(double[] x, double[] y) { return Double.compare(x[0], y[0]); } });
        return o;
    }

    /** Your usual REM: % of sleep over the newest USUAL_NIGHTS prior nights; median and middle half (UsualRule.pct, linear between ranks). */
    static final class Usual { int n; double med = Double.NaN, p25 = Double.NaN, p75 = Double.NaN; }
    static Usual remUsual(List<double[]> prior) {
        Usual u = new Usual(); if (prior == null) return u;
        int from = Math.max(0, prior.size() - USUAL_NIGHTS); double[] v = new double[prior.size() - from];
        for (int i = from; i < prior.size(); i++) { double[] x = prior.get(i); v[u.n++] = 100.0 * x[2] / x[3]; }
        Arrays.sort(v, 0, u.n);
        if (u.n > 0) { u.med = UsualRule.pct(v, u.n, 0.5); u.p25 = UsualRule.pct(v, u.n, 0.25); u.p75 = UsualRule.pct(v, u.n, 0.75); }
        return u;
    }

    /** The 7-night set: this night (deep, REM, sleep minutes) and the newest 6 prior nights. The figures are worked out only with all 7 (n = how many there are). */
    static final class Week { int n; double remMedMin = Double.NaN, remMedPct = Double.NaN, remMeanPct = Double.NaN, deepMeanMin = Double.NaN, deepMeanPct = Double.NaN; }
    static Week week(List<double[]> prior, double deep, double rem, double sleep) {
        Week w = new Week(); List<double[]> s = new ArrayList<double[]>();
        // was: if (prior != null) for (int i = Math.max(0, prior.size() - (WEEK_NIGHTS - 1)); i < prior.size(); i++) s.add(prior.get(i));      // 0.155.0 PARTWEEK (was)
        if (prior != null) for (int i = Math.max(0, prior.size() - (sleep > 60 && !Double.isNaN(deep) && !Double.isNaN(rem) ? WEEK_NIGHTS - 1 : WEEK_NIGHTS)); i < prior.size(); i++) s.add(prior.get(i));      // this night left out: the 7 before it      // 0.155.0 PARTWEEK
        if (sleep > 60 && !Double.isNaN(deep) && !Double.isNaN(rem)) s.add(new double[] { 0, deep, rem, sleep });
        w.n = s.size(); if (w.n < WEEK_NIGHTS) return w;
        List<Double> rm = new ArrayList<Double>(), rp = new ArrayList<Double>(); double dm = 0, dpc = 0, rpc = 0;
        for (double[] x : s) { rm.add(x[2]); rp.add(100.0 * x[2] / x[3]); dm += x[1]; dpc += 100.0 * x[1] / x[3]; rpc += 100.0 * x[2] / x[3]; }
        w.remMedMin = med(rm); w.remMedPct = med(rp); w.remMeanPct = rpc / w.n; w.deepMeanMin = dm / w.n; w.deepMeanPct = dpc / w.n;
        return w;
    }

    static long r5(double min) { return 5L * Math.round(min / 5.0); }
    private static String waitText(int n) { return "after " + WEEK_NIGHTS + " nights with stages (" + n + " so far)"; }

    /** The REM and deep rows of the stage-confidence card (in place of 'Share of sleep: deep / REM'): dp / rp = this night's deep / REM % of sleep. Whole %, minutes to 5. */
    static List<String[]> stageRows(List<double[]> prior, Week wk, double dp, double rp) {
        List<String[]> r = new ArrayList<String[]>(); Usual u = remUsual(prior); int n7 = wk == null ? 0 : wk.n;
        String usual = u.n >= USUAL_MIN ? String.format(Locale.UK, "your usual %.0f to %.0f %% (median %.0f %%, middle half of your last %d nights)", u.p25, u.p75, u.med, u.n)
                : "your usual range shows after " + USUAL_MIN + " stored nights with stages (" + u.n + " so far)";
        r.add(new String[] { "REM (estimate)", String.format(Locale.UK, "%.0f %% of sleep; ", rp) + usual });
        r.add(new String[] { "REM, 7-night median", n7 >= WEEK_NIGHTS ? String.format(Locale.UK, "about %d min (%.0f %% of sleep)", r5(wk.remMedMin), wk.remMedPct) : waitText(n7) });
        r.add(new String[] { "Deep (estimate)", String.format(Locale.UK, "%.0f %% of sleep", dp) });
        r.add(new String[] { "Deep, 7-night mean", n7 >= WEEK_NIGHTS ? String.format(Locale.UK, "about %d min (%.0f %% of sleep)", r5(wk.deepMeanMin), wk.deepMeanPct) : waitText(n7) });
        return r;
    }

    /** The age check's 'Reading' row: the 7-night mean against the age ranges (deep dLo..dHi, REM REM_LO..REM_HI); with fewer than 7 nights no verdict (one night is too uncertain). */
    static String ageReading(Week wk, double dLo, double dHi) {
        if (wk == null || wk.n < WEEK_NIGHTS) return "The age check uses the mean of your last " + WEEK_NIGHTS + " nights with stages (" + (wk == null ? 0 : wk.n) + " so far): one night's deep and REM are too uncertain to compare with these ranges.";
        StringBuilder v = new StringBuilder(String.format(Locale.UK, "Mean of your last %d nights: deep %.0f %%, REM %.0f %% of sleep. ", WEEK_NIGHTS, wk.deepMeanPct, wk.remMeanPct)); int k = v.length();
        if (wk.deepMeanPct > dHi) v.append("Deep is above the usual range. "); if (wk.deepMeanPct < dLo) v.append("Deep is below the usual range. ");
        if (wk.remMeanPct > REM_HI) v.append("REM is above the usual range. "); if (wk.remMeanPct < REM_LO) v.append("REM is below the usual range. ");
        if (v.length() == k) v.append("Within the usual ranges.");
        return v.toString().trim();
    }

    /** Front-loading in plain words: the share of the night's deep in the first third of the sleep period (lab nights: about 70 %). */
    static String frontText(Arch a) {
        if (a == null || a.mins[DEEP] < 5) return "Too little deep to say";
        double sh = 100.0 * Math.min(a.deepT1, a.mins[DEEP]) / a.mins[DEEP]; long p = Math.round(sh);
        return (sh >= 60 ? "Mostly early: about " : sh >= 40 ? "Partly early: about " : "Spread through the night: about ") + p + " % of the night's deep came in the first third (stager estimate)";      // FIX146 (review NIT 3): an estimate, said so
    }

    /** FIX146 (review R4): REM periods as SPEC E1 and the stager count them (SleepStagerV3.selfCheck: a new period after 30 or more 30-s epochs without REM): the REM stretches
     *  inside [bed, end] merged across gaps under 15 min. The old count of REM stretches of 3 min or more is no longer shown. */
    static final long REM_MERGE_S = 900L;
    static int remPeriods(List<SleepStager.Segment> seg, long bed, long end) {
        if (seg == null) return 0;
        List<long[]> rem = new ArrayList<long[]>();
        for (SleepStager.Segment s : seg) { if (!"rem".equals(s.stage)) continue; long s0 = Math.max(s.start, bed), s1 = Math.min(s.end, end); if (s1 > s0) rem.add(new long[] { s0, s1 }); }
        java.util.Collections.sort(rem, (x, y) -> Long.compare(x[0], y[0]));
        int n = 0; long lastEnd = Long.MIN_VALUE;
        for (long[] x : rem) { if (n == 0 || x[0] - lastEnd >= REM_MERGE_S) n++; lastEnd = Math.max(lastEnd, x[1]); }
        return n;
    }

    private static long parseBed(String k) { try { return Long.parseLong(k); } catch (Throwable t) { return -1L; } }

    /** Keeps the app's own REM latency of one night (null-safe, never throws; display cache only, not the database): a key within SAME_NIGHT_S of bed is the same night (replaced),
     *  keys more than LAT_KEEP_S before bed go. Called where a night is staged: the Rest page (architectureRows with a Context), the by-night screen (load) and DayLog's night rebuild. */
    static void noteRemLatency(Context c, long bed, double latMin) {
        if (c == null || bed <= 0L) return;
        try {
            SharedPreferences p = c.getApplicationContext().getSharedPreferences(LAT_PREFS, Context.MODE_PRIVATE);
            SharedPreferences.Editor e = p.edit(); boolean ch = false; String key = String.valueOf(bed);
            for (String k : new ArrayList<String>(p.getAll().keySet())) { long b = parseBed(k); if (b <= 0L || b < bed - LAT_KEEP_S || (b != bed && Math.abs(b - bed) < SAME_NIGHT_S)) { e.remove(k); ch = true; } }
            float v = Double.isNaN(latMin) || Double.isInfinite(latMin) ? NO_REM : (float) latMin;
            if (!p.contains(key) || p.getFloat(key, NO_REM - 1f) != v) { e.putFloat(key, v); ch = true; }
            if (ch) e.apply();
        } catch (Throwable ignored) { }
    }

    /** The same for a night DayLog stages (night_stats rebuild): V3 with its trees under the p60 rule, as the Rest page stages it (HealthModel.stagesFor); otherwise nothing is kept. */
    static void noteRemLatency(Context c, SleepNight.Night n, SleepStagerV3.Result v) {
        try {
            if (c == null || n == null || !HealthModel.V3_MAIN || v == null || v.segs.isEmpty() || !v.withTrees) return;
            SleepNight.Staged st = SleepNight.staged(n, v);
            noteRemLatency(c, n.bedTs, of(SleepStagerV3.asSegments(st != null ? st.r : v), n.bedTs, n.endTs).remLatency);
        } catch (Throwable ignored) { }
    }

    /** The cached latencies of the newest LAT_NIGHTS nights up to bed (NaN = no REM that night), or null when the cache cannot be read. */
    static double[] remLatencies(Context c, long bed) {
        try {
            java.util.Map<String, ?> all = c.getApplicationContext().getSharedPreferences(LAT_PREFS, Context.MODE_PRIVATE).getAll();
            long[] b = new long[all.size()]; double[] v = new double[all.size()]; int n = 0;
            for (java.util.Map.Entry<String, ?> e : all.entrySet()) { long x = parseBed(e.getKey()); if (x <= 0L || !(e.getValue() instanceof Float)) continue; float f = (Float) e.getValue(); b[n] = x; v[n] = f <= NO_REM + 1f ? Double.NaN : f; n++; }
            return latencyPick(Arrays.copyOf(b, n), Arrays.copyOf(v, n), bed);
        } catch (Throwable t) { return null; }
    }

    /** Pure: of the nights with bed in (bed - LAT_SPAN_S, bed + SAME_NIGHT_S), one per night (of two closer than SAME_NIGHT_S the later), the newest LAT_NIGHTS latencies, oldest first. */
    static double[] latencyPick(long[] beds, double[] lat, long bed) {
        int m = beds == null ? 0 : Math.min(beds.length, lat.length); Integer[] ix = new Integer[m]; for (int i = 0; i < m; i++) ix[i] = i;
        final long[] bb = beds; Arrays.sort(ix, new java.util.Comparator<Integer>() { @Override public int compare(Integer x, Integer y) { return Long.compare(bb[x], bb[y]); } });
        List<Integer> keep = new ArrayList<Integer>();
        for (int i : ix) {
            if (beds[i] <= bed - LAT_SPAN_S || beds[i] >= bed + SAME_NIGHT_S) continue;
            if (!keep.isEmpty() && beds[i] - beds[keep.get(keep.size() - 1)] < SAME_NIGHT_S) keep.set(keep.size() - 1, i); else keep.add(i);
        }
        int from = Math.max(0, keep.size() - LAT_NIGHTS); double[] o = new double[keep.size() - from];
        for (int i = from; i < keep.size(); i++) o[i - from] = lat[keep.get(i)];
        return o;
    }

    /** The REM latency row's value: 'about N min, median of K nights' (K = nights with REM among the newest 14; N to 5 min), from LAT_MIN nights; before that, how many so far. */
    static String latencyText(double[] lat) {
        int k = 0; double[] v = new double[lat == null ? 0 : lat.length];
        if (lat != null) for (double x : lat) if (!Double.isNaN(x) && !Double.isInfinite(x)) v[k++] = x;
        if (k < LAT_MIN) return "shown as the median of your last " + LAT_NIGHTS + " nights, from " + LAT_MIN + " nights with REM (" + k + " so far)";
        Arrays.sort(v, 0, k);
        double m = k % 2 == 1 ? v[k / 2] : 0.5 * (v[k / 2 - 1] + v[k / 2]);
        return "about " + r5(m) + " min, median of " + k + " nights";
    }

    /** The architecture rows without the latency cache (the 0.145.0 signature): the REM latency row then says it waits for nights. HealthActivity calls the Context form below. */
    static List<String[]> architectureRows(HealthModel.Data d, long bed, long end) { return architectureRows(d, bed, end, null); }

    /** The architecture rows of the Rest page: keeps this night's REM latency in the cache, then shows the newest 14 nights' median. Main thread is fine (preferences only). */
    static List<String[]> architectureRows(Context c, HealthModel.Data d, long bed, long end) {
        double[] lat = null;
        try {
            if (d != null && d.stages != null && !d.stages.isEmpty()) noteRemLatency(c, bed, of(d.stages, bed, end).remLatency);
            lat = c == null ? null : remLatencies(c, bed);
        } catch (Throwable ignored) { lat = null; }
        return architectureRows(d, bed, end, lat);
    }
    // 0.146.0 E1REM end
}
