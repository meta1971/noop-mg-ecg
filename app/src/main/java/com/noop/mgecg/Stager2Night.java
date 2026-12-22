package com.noop.mgecg;

// FILE VERSION 0.149.0 (21 Dec 2026): (S) NEW. STAGER2 (Stager2) as the sleep stager on nights WITHOUT a chest strap: the model file (assets/stager2_final.json, read once, checked
//   against its SHA-256, parsed off the UI thread on the first night that needs it and kept), the night's inputs on STAGER2's grid (the strap's 1-s heart rate, R18 byte 22, as STAGER2 was
//   validated on, and the 1-s gravity vector after MotionSanity's flat guard, both from SleepStagerV3.fromR18's window), and the result as a SleepStagerV3.Result on V3's own 30-s grid, so
//   the stages, the bins and every screen take it as they take V3's; the p60 wake mask stays the night's V3 run's, exactly rule 16's (H: coordinator, 22 Dec, post hoc: V3's wake mask beat STAGER2's against wav2sleep). HealthModel.v3Cached (the only caller of SleepStagerV3.stage) asks forNight first: an H10 night
//   (fromR18 took the chest beats: they cover at least half the night) returns null and keeps V3 + H10 beats (STAGER2 FINAL option 2: level with V3 there, +0.016, CI spans 0); so does a
//   night whose model or inputs are missing, and V3 then stages it exactly as before, with the reason in the app log (STAGER2_FALLBACK).
//   Evidence (STAGER2 REPORT, FINAL): on sleep-lab sets it never trained on, kappa +0.088 over V3 on BIDSleep (CI +0.071 to +0.107) and +0.075 on AAUWSS (+0.035 to +0.108), both halves;
//   against wav2sleep on his 8 H10 nights, strap only, +0.105 over V3 with strap beats (CI +0.034 to +0.164) and +0.171 over V3 without beats; his 31 strap-A nights 48 / 231 / 83 / 101 min
//   wake / light / deep / REM (V3 as the app ran it 78 / 202 / 88 / 96). Licence / credits: see Stager2's header (own code; BIDSleep and sleep-accel ODC-By 1.0, AAUWSS CC BY 4.0).
// FILE VERSION 0.150.0 (22 Dec 2026): (N, REVIEW149 NIT-5/6/7, coordinator 22 Dec) the strap position at a night leaves out lead-run and lab readings (and a lead run in progress uses the user's own saved position), so a night keeps its staging on every rebuild; withWakeOf's fallback (V3 without its trees, or another grid) marks the V3 run for no sleep-start credit, so it is night rule 16's night as its log says; the fallback log lines say the sleep-start credit still applies when V3 stages a night because the model or the inputs are missing.

// FILE VERSION 0.149.0 (21 Dec 2026): (S) PLACEMENT GUARD (coordinator's decision): STAGER2 was trained and validated on wrist data only. On a night whose strap position setting is not the wrist (EcgPage's 'Strap position': Ankle, Thigh, Bicep, Chest), V3 stages it exactly as night rule 16 did (no onset credit either) and the app log gets STAGER2_FALLBACK reason=placement. The position at a night = the one recorded with the newest reading that started before the night ended (reading_notes 'pos'), or the setting as it is now for a night after the newest reading (or before every reading).
// FILE VERSION 0.150.0 (22 Dec 2026): (U3) REVIEW149 SHOULD-3: the user texts describe the hybrid as shown: on nights without the chest strap light / deep / REM come from STAGER2, awake or asleep is decided as before (the strap's sleep state and V3's p60 mask), and the two together were compared only with a chest-ECG sleep model (wav2sleep on the H10) on eight nights, never with a sleep lab; the stage note no longer says 'no beats'; the onset line and the confidence line name 'the newer model'. Text only.      // (after the earlier headers: Build149Test checks the file starts with its own)
import android.content.Context;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.List;

final class Stager2Night {
    private Stager2Night() {}

    /** The model file in the app's assets and its SHA-256 (STAGER2 preds/stager2_final.json, 484,263 bytes: 5 members, hmm alpha 0, tau 1.0, offsets +1.558 / 0 / +0.628 / +0.494). */
    static final String ASSET = "stager2_final.json";
    static final String ASSET_SHA256 = "6d40e33e44a05e2d4dda994fbe4ac531032e95431c737d0470e02588bd3ebc93";
    static final int ASSET_BYTES = 484263;
    /** Seconds of context either side of the staged epochs (= SleepStagerV3.PAD: STAGER2 ran on V3's window, firstEpoch - 600 .. the last epoch's end + 600). */
    static final int PAD = SleepStagerV3.PAD;
    /** A night lacks STAGER2's inputs when fewer than this share of its epochs have heart rate (10 or more of its 30 seconds), or fewer have movement: every training night had both
     *  (its features are referenced to the night's own heart rate and movement); V3, which has experts for a missing sensor, stages such a night as before. */
    static final double MIN_SHARE = 0.5;
    /** Result.sources of a STAGER2 night starts with this (StageRingLayout.beatSourceLine finds no beat source in it, so no beat line is shown). */
    static final String SOURCE = "STAGER2";
    /** User text (item U), for nights without the chest strap. No accuracy claim beyond this. */
    // was: static final String USER_STAGES = "Sleep stages on nights without the chest strap now come from a newer model trained on public sleep-lab recordings; it agrees better with sleep-lab scoring than the old one on nights it had never seen.";      // 0.150.0 U3 (was)
    static final String USER_STAGES = "On nights without the chest strap, with the strap on the wrist, light, deep and REM sleep now come from a newer model trained on public sleep-lab recordings; tested alone on sleep-lab nights it had never seen, it agreed better with lab scoring than the old one. Awake or asleep is still decided as before, by the strap's own sleep state and the old model. The two together have been compared only with a sleep model that reads the chest strap's ECG, on eight nights, not with a sleep lab.";      // 0.150.0 U3 (REVIEW149 SHOULD-3): the hybrid as shown (H): STAGER2's split inside sleep, V3's awake mask on the strap's frame; only STAGER2 alone was scored on sleep-lab nights, H only against wav2sleep (H10 ECG) on W2S's 8 nights
    // was: static final String USER_ONSET = "Sleep start now counts the quiet minutes before the strap switches to sleep when the model says you were asleep.";      // 0.150.0 U3 (was)
    static final String USER_ONSET = "Sleep start now counts the quiet minutes before the strap switches to sleep when the newer model says you were asleep. Those quiet minutes are shown as light sleep.";      // 0.150.0 U3: 'the newer model' (onsetCredit reads STAGER2's posteriors on these nights; the line above now names two models); integrator: + B150SLEEP's sentence for M1 (the credited minutes are shown as light)
    /** U: the two lines as shown under the night's stages (sleep detail) on a STAGER2 night. */
    static String userLine() { return USER_STAGES + " " + USER_ONSET; }
    /** U: the stage card's note on a STAGER2 night (in place of V3's), with the dataset credits; the usual ranges as V3's note gives them. No accuracy claim beyond the user line. */
    // was: static final String STAGES_NOTE = "Totals are the app's estimate from heart rate and movement (no beats). " + USER_STAGES + " The recordings: BIDSleep and sleep-accel (PhysioNet, ODC-By 1.0) and AAUWSS "      // 0.150.0 U3 (was)
    static final String STAGES_NOTE = "Totals are the app's estimate from heart rate and movement, with the strap's beat intervals for time awake. " + USER_STAGES + " The recordings: BIDSleep and sleep-accel (PhysioNet, ODC-By 1.0) and AAUWSS "      // 0.150.0 U3: '(no beats)' dropped (the awake mask is V3's, which uses the strap's beat intervals)
            // was: + "(Djanian et al. 2026, Zenodo 16919071, CC BY 4.0). Minutes at 60 % confidence or more are where the model rates its stage at 60 % or more. " + USER_ONSET + " Usual ranges: lab sleep studies scored to "      // 0.150.0 U3 (was)
            + "(Djanian et al. 2026, Zenodo 16919071, CC BY 4.0). Minutes at 60 % confidence or more are where the newer model rates its stage at 60 % or more. " + USER_ONSET + " Usual ranges: lab sleep studies scored to "      // 0.150.0 U3: 'the newer model' (the confidence is STAGER2's)
            + "today's rules - deep at 40-59 men 3 to 25 % of sleep (typical 13), women 5 to 28 % (typical 17); 10-30 % younger, 1-22 % from 60; REM 12 to 28 %; 146 lab nights at a mean age of 54 had deep at a "
            + "median of 24 % and REM 19 %. Read changes between nights rather than totals.";
    /** U: Trends. Every stored night is worked out again under night rule 17 (DayLog's rebuild), so a line holds one rule and the switch is not a change in the body. */
    static final String RULE17_NOTE = "Since version 0.149.0 every stored night was worked out again with the new sleep rules (night rule 17), so each line uses one rule and the switch does not show up as a change in you.";
    /** U: the stages' source in the ABOUT THE RING card (Explain.sleepRing). */
    // was: static final String RING_ROW = "On nights without the chest strap the stages come from a newer model (STAGER2) trained on public sleep-lab recordings: BIDSleep and sleep-accel (PhysioNet, ODC-By 1.0) and AAUWSS "      // 0.150.0 U3 (was)
    static final String RING_ROW = "On nights without the chest strap, with the strap on the wrist, awake or asleep is still decided as before (the strap's own sleep state and sleep stager V3), and light, deep and REM come from a newer model (STAGER2) trained on public sleep-lab recordings: BIDSleep and sleep-accel (PhysioNet, ODC-By 1.0) and AAUWSS "      // 0.150.0 U3: the hybrid as shown (V3 decides awake vs asleep)
            // was: + "(Djanian et al. 2026, Zenodo 16919071, CC BY 4.0). On nights with the chest strap they come from sleep stager V3 with its beats.";      // 0.150.0 U3 (was)
            + "(Djanian et al. 2026, Zenodo 16919071, CC BY 4.0). On nights with the chest strap, sleep stager V3 stages the night with the chest strap's beats; with the strap set to another place than the wrist, sleep stager V3 stages it as before. The quiet minutes counted at sleep start are shown as light sleep.";      // 0.150.0 U3: integrator (texts consistent with M1 and the placement guard): H10 nights = V3 with chest beats, strap-only wrist nights = the hybrid, other placements = V3; credited minutes shown as light

    private static Context app;                 // the application context (assets), from the first caller that has one
    private static Stager2.Model model;         // parsed once, kept for the process
    private static String loadFail;             // the model file was read and failed (size / checksum / parse): not tried again in this process
    private static String lastReason = "";      // why the last strap-only night fell back to V3 ("" = none)

    /** Keeps the application context for the asset read (cheap; any thread). The night paths call it (HealthModel.load / forNight / stagerWake, SummaryExport). */
    static void remember(Context c) {
        if (c == null) return;
        try { Context a = c.getApplicationContext(); synchronized (Stager2Night.class) { if (app == null) app = a != null ? a : c; } } catch (Throwable ignored) { }
    }

    /** The model, read and parsed on the first call (about half a second; call off the UI thread: v3Cached runs on worker threads). null when it cannot be had. */
    static synchronized Stager2.Model model() {
        if (model != null || loadFail != null) return model;
        byte[] b = null; String why = null;
        if (app != null) { try { b = readAll(app.getAssets().open(ASSET)); } catch (Throwable t) { why = "asset not readable (" + t.getClass().getSimpleName() + ")"; } }
        if (b == null) { try { InputStream in = Stager2Night.class.getClassLoader().getResourceAsStream("assets/" + ASSET); if (in != null) b = readAll(in); } catch (Throwable ignored) { } }      // the same file inside the APK, when no context was given yet
        if (b == null) {
            if (app != null) { loadFail = why != null ? why : "asset missing"; log("STAGER2_FALLBACK model " + loadFail + ": sleep stager V3 stages every night; the sleep-start credit still applies"); }      // 0.150.0 N: (REVIEW149 NIT-7) the log says what happens: V3's stages, the sleep-start credit with V3's posteriors
            // was: if (app != null) { loadFail = why != null ? why : "asset missing"; log("STAGER2_FALLBACK model " + loadFail + ": sleep stager V3 stages every night"); }      // 0.150.0 N (was)
            return null;                                                     // no context yet: tried again on the next night
        }
        load(b);
        return model;
    }

    /** Checks and parses the model file's bytes (size, SHA-256, JSON); keeps the model, or the reason it failed (logged once). Tests and the parity harness call it with the asset file. */
    static synchronized boolean load(byte[] b) {
        try {
            if (b == null || b.length != ASSET_BYTES) { loadFail = "asset size " + (b == null ? -1 : b.length) + " (want " + ASSET_BYTES + ")"; }
            else if (!ASSET_SHA256.equals(sha256(b))) loadFail = "asset checksum differs";
            else { model = Stager2.load(new String(b, "UTF-8")); loadFail = null; }
        } catch (Throwable t) { model = null; loadFail = "asset not parsed (" + t.getClass().getSimpleName() + ")"; }
        if (model == null && loadFail != null) log("STAGER2_FALLBACK model " + loadFail + ": sleep stager V3 stages every night; the sleep-start credit still applies");      // 0.150.0 N: (REVIEW149 NIT-7)
        // was: if (model == null && loadFail != null) log("STAGER2_FALLBACK model " + loadFail + ": sleep stager V3 stages every night");      // 0.150.0 N (was)
        return model != null;
    }

    /** Tests only: forget the model and the context. */
    static synchronized void reset() { model = null; loadFail = null; app = null; lastReason = ""; testPlacement = null; posKey = Long.MIN_VALUE; }

    static synchronized String lastReason() { return lastReason; }
    static synchronized String loadFailure() { return loadFail; }

    /** True when V3's input has no chest-strap beats (fromR18 keeps the H10 beats only when they cover at least half the night): the nights STAGER2 stages. */
    static boolean strapOnly(SleepStagerV3.Input in) { return in != null && !"H10".equals(in.beatSource); }

    /** True when r came from STAGER2 (forNight). */
    static boolean isStager2(SleepStagerV3.Result r) { return r != null && r.sources != null && r.sources.startsWith(SOURCE); }

    /** HealthModel.v3Cached's question: STAGER2's stages for this night, or null = stage it with V3 as before (an H10 night; or the model or the night's inputs are missing: the reason is
     *  logged as STAGER2_FALLBACK with the night's bed time), or RULE16 = the strap sat elsewhere than the wrist (placement guard): V3 and no onset credit, night rule 16's night.
     *  recs = the records v3Cached got (bed - 600 .. end + 600), in = fromR18's input for [in.start, in.end). */
    static SleepStagerV3.Result forNight(List<byte[]> recs, SleepStagerV3.Input in) {
        if (in == null) return null;
        String pos = placement(in.end);
        if (!wristPlacement(pos)) { synchronized (Stager2Night.class) { lastReason = "placement " + pos.trim(); } log("STAGER2_FALLBACK bed=" + in.start + " reason=placement (" + pos.trim() + "): sleep stager V3 staged this night exactly as night rule 16 did (no onset credit)"); return RULE16; }
        if (!strapOnly(in)) return null;
        Stager2.Model md = model();
        if (md == null) { synchronized (Stager2Night.class) { lastReason = loadFail != null ? "model " + loadFail : "model not loaded yet (no context)"; } log("STAGER2_FALLBACK bed=" + in.start + " " + lastReason() + ": sleep stager V3 stages the night; the sleep-start credit still applies"); return null; }      // 0.150.0 N: (REVIEW149 NIT-7)
        // was: if (md == null) { synchronized (Stager2Night.class) { lastReason = loadFail != null ? "model " + loadFail : "model not loaded yet (no context)"; } log("STAGER2_FALLBACK bed=" + in.start + " " + lastReason() + ": sleep stager V3 staged this night"); return null; }      // 0.150.0 N (was)
        String[] why = new String[1];
        try {
            SleepStagerV3.Result r = stage(recs, in, md, false, why);
            if (r != null) return r;
        } catch (Throwable t) { why[0] = "error " + t.getClass().getSimpleName(); }
        synchronized (Stager2Night.class) { lastReason = why[0] != null ? why[0] : "no result"; }
        log("STAGER2_FALLBACK bed=" + in.start + " " + lastReason() + ": sleep stager V3 stages the night; the sleep-start credit still applies");      // 0.150.0 N: (REVIEW149 NIT-7)
        // was: log("STAGER2_FALLBACK bed=" + in.start + " " + lastReason() + ": sleep stager V3 staged this night");      // 0.150.0 N (was)
        return null;
    }

    /** STAGER2 on V3's grid: epochs firstEpoch = ceil(in.start / 30) x 30 .. covering in.end (as SleepStagerV3.features), grid seconds firstEpoch - PAD .. + 30 nE + PAD.
     *  Heart rate = the strap's 1-s rate (R18 byte 22 > 30, the first record of each second; appHr = fromR18's rate instead, the sensitivity check); gravity = fromR18's (|g| < 8 per axis,
     *  flat stretches masked). Returns null (why[0] = the reason) when the night lacks the inputs (MIN_SHARE) or has no epoch. Pure (no Android). */
    static SleepStagerV3.Result stage(List<byte[]> recs, SleepStagerV3.Input in, Stager2.Model md, boolean appHr, String[] why) {
        long firstE = ((in.start + 29) / 30) * 30;
        int nE = (int) Math.max(0, (in.end - firstE + 29) / 30);
        if (nE == 0) { if (why != null) why[0] = "no epoch"; return null; }
        long t0 = firstE - PAD; int N = nE * 30 + 2 * PAD;
        double[] hr = new double[N], gx = new double[N], gy = new double[N], gz = new double[N];
        java.util.Arrays.fill(hr, Double.NaN); java.util.Arrays.fill(gx, Double.NaN); java.util.Arrays.fill(gy, Double.NaN); java.util.Arrays.fill(gz, Double.NaN);
        if (!appHr) {
            for (byte[] f : recs) {
                if (f == null || !R18Codec.isR18(f)) continue;
                long k = R18Codec.ts(f) - t0; if (k < 0 || k >= N) continue;
                int h = R18Codec.hr(f); if (h > 30 && Double.isNaN(hr[(int) k])) hr[(int) k] = h;
            }
        }
        int nts = in.ts == null ? 0 : in.ts.length;
        for (int i = 0; i < nts; i++) {
            long k = in.ts[i] - t0; if (k < 0 || k >= N) continue;
            if (appHr) hr[(int) k] = in.hr != null && in.hr[i] > 30 ? in.hr[i] : Double.NaN;
            if (in.gx != null) { gx[(int) k] = in.gx[i]; gy[(int) k] = in.gy[i]; gz[(int) k] = in.gz[i]; }
        }
        Stager2.Result s = Stager2.stage(md, hr, gx, gy, gz, PAD, PAD + 30 * nE);
        int n = s.label.length;
        if (n != nE) { if (why != null) why[0] = "grid " + n + " of " + nE + " epochs"; return null; }
        int epH = 0, epM = 0;
        for (int k = s.ea; k < s.eb; k++) { if (s.X[k][42] > 0) epH++; if (s.X[k][43] > 0) epM++; }
        if (epH < MIN_SHARE * n || epM < MIN_SHARE * n) { if (why != null) why[0] = "inputs: heart rate on " + epH + ", movement on " + epM + " of " + n + " epochs (needs half)"; return null; }
        return asResult(s, in.start, in.end, firstE, epH, epM, appHr);
    }

    /** STAGER2's labels and HMM posteriors as V3's Result: segs / blocks tile [start, end] as SleepStagerV3.stage cuts them, an epoch's confidence = the posterior of its label
     *  (the hatching under 60 %; the p60 wake mask itself comes from the night's V3 run, withWakeOf), stage seconds and shares, REM latency and V3's self-check flags. withTrees = true: the night paths read it as 'this
     *  stager drives the night' (HealthModel.stagesFor, SleepArch, SleepNight.stagerUsable); STAGER2 has no trees and no cycle term (cycle empty). */
    static SleepStagerV3.Result asResult(Stager2.Result s, long start, long end, long firstE, int epH, int epM, boolean appHr) {
        SleepStagerV3.Result r = new SleepStagerV3.Result();
        int n = s.label.length;
        r.firstEpoch = firstE; r.epochs = n; r.label = s.label; r.post = s.post; r.withTrees = true; r.epH = epH; r.epM = epM; r.epR = 0;
        r.conf = new double[n];
        for (int k = 0; k < n; k++) r.conf[k] = s.post[k][s.label[k]];
        int k = 0;
        while (k < n) {
            int j = k; double cs = 0;
            while (j < n && r.label[j] == r.label[k]) { cs += r.conf[j]; j++; }
            long s0 = k == 0 ? start : firstE + 30L * k, s1 = j == n ? end : firstE + 30L * j;
            if (s1 > s0) { r.segs.add(new SleepStagerV3.Seg(s0, s1, r.label[k], (float) (cs / (j - k)))); r.stageSecs[r.label[k]] += s1 - s0; }
            int a = k;
            while (a < j) {
                boolean sure = r.conf[a] >= SleepStagerV3.SURE; int b = a; double cb = 0;
                while (b < j && (r.conf[b] >= SleepStagerV3.SURE) == sure) { cb += r.conf[b]; b++; }
                long b0 = a == 0 ? start : firstE + 30L * a, b1 = b == n ? end : firstE + 30L * b;
                if (b1 > b0) r.blocks.add(new SleepStagerV3.Seg(b0, b1, r.label[k], (float) (cb / (b - a))));
                a = b;
            }
            k = j;
        }
        long sleep = r.stageSecs[SleepStagerV3.LIGHT] + r.stageSecs[SleepStagerV3.DEEP] + r.stageSecs[SleepStagerV3.REM], all = sleep + r.stageSecs[SleepStagerV3.WAKE];
        if (all > 0) r.pctOfSleep[SleepStagerV3.WAKE] = 100.0 * r.stageSecs[SleepStagerV3.WAKE] / all;
        for (int q = 1; q < 4; q++) r.pctOfSleep[q] = sleep > 0 ? 100.0 * r.stageSecs[q] / sleep : Double.NaN;
        int on = -1; for (int i = 0; i < n; i++) if (r.label[i] != SleepStagerV3.WAKE) { on = i; break; }
        if (on >= 0) for (int i = on; i < n; i++) if (r.label[i] == SleepStagerV3.REM) { r.remLatencyMin = (i - on) / 2.0; break; }
        SleepStagerV3.selfCheck(r, n);
        r.sources = SOURCE + " (heart rate and movement, no beats" + (appHr ? ", app heart rate" : "") + "), heart rate " + epH + ", movement " + epM + " of " + n + " epochs";
        return r;
    }

    static String sha256(byte[] b) throws Exception {
        byte[] d = java.security.MessageDigest.getInstance("SHA-256").digest(b);
        StringBuilder s = new StringBuilder(); for (byte x : d) s.append(String.format("%02x", x & 0xff)); return s.toString();
    }

    private static byte[] readAll(InputStream in) throws java.io.IOException {
        try { ByteArrayOutputStream o = new ByteArrayOutputStream(1 << 19); byte[] buf = new byte[1 << 16]; int r; while ((r = in.read(buf)) > 0) o.write(buf, 0, r); return o.toByteArray(); }
        finally { try { in.close(); } catch (Throwable ignored) { } }
    }

    private static void log(String s) { try { MainActivity.appLog(s); } catch (Throwable ignored) { } }

    // ------------------------------------------------------------------ placement guard
    /** The strap position setting (EcgPage: preferences 'labrador_ecg_control', key 'position_tag'; "" = Wrist) and the per-reading copy of it (reading_notes.csv, key 'pos'). */
    static final String POS_PREFS = "labrador_ecg_control", POS_KEY = "position_tag", POS_NOTE = "pos";
    /** forNight's answer for a night STAGER2 must not stage because of where the strap sat: v3Cached stages it with V3 and marks it (onsetOff) so it is exactly night rule 16's night. Never returned to anyone else. */
    static final SleepStagerV3.Result RULE16 = new SleepStagerV3.Result();
    /** Tests and harnesses only: the position of every night (null = read it from the app). */
    static volatile String testPlacement;
    private static final java.util.Set<SleepStagerV3.Result> ONSET_OFF = java.util.Collections.synchronizedSet(java.util.Collections.newSetFromMap(new java.util.WeakHashMap<SleepStagerV3.Result, Boolean>()));
    private static long posKey = Long.MIN_VALUE; private static long[] posStart = new long[0]; private static String[] posVal = new String[0];

    /** True for a position STAGER2 was trained and validated on: the wrist ("" is the setting's default, Wrist), or none known ("H10 in hands" names the chest strap, not this strap). */
    static boolean wristPlacement(String pos) { String p = pos == null ? "" : pos.trim(); return p.isEmpty() || p.equalsIgnoreCase("Wrist") || p.startsWith("H10"); }

    /** The strap position at a night that ended at `end` (pure): the one recorded with the newest reading that started at or before `end` when a later reading exists (the setting was
     *  known then and kept); for a night after the newest reading, or before every reading, the setting as it is now. starts ascending, pos aligned with it. */
    static String placementAt(long end, long[] starts, String[] pos, String setting) {
        int lo = 0, hi = starts.length; while (lo < hi) { int m = (lo + hi) >>> 1; if (starts[m] <= end) lo = m + 1; else hi = m; }
        int i = lo - 1;
        if (i < 0 || i == starts.length - 1) return setting == null ? "" : setting;
        return pos[i] == null ? "" : pos[i];
    }

    // 0.150.0 N begin
    /** The key of the user's own strap position that LeadRun keeps while a lead run holds the setting (LeadRun.forceSettings / restoreSettings). */
    static final String LEAD_SAVED_POS = "lead_saved_pos";
    /** (N, REVIEW149 NIT-5) A reading whose notes say where the strap usually sits: not a lead run (note lead_run: the strap sat at the lead's site for 2 minutes) and not a lab run (note run
     *  'S' + mode: a Lab S design run). Pure. */
    static boolean ordinaryReading(java.util.Map<String, String> notes) {
        if (notes == null) return true;
        String lr = notes.get("lead_run"), run = notes.get("run");
        return (lr == null || lr.trim().isEmpty()) && (run == null || !run.trim().startsWith("S"));
    }
    /** (N) The position setting as it counts for a night: the setting, or the user's own saved one while a lead run holds the setting (savedMs > 0). Pure. */
    static String settingNow(String setting, long savedMs, String savedPos) { return savedMs > 0L ? (savedPos == null ? "" : savedPos) : (setting == null ? "" : setting); }
    // 0.150.0 N end
    /** The strap position at the night that ended at `end`, from this copy's own setting and reading notes ("" when no context: the JVM, tests). Reads reading_notes.csv once per size / time. */
    static synchronized String placement(long end) {
        String t = testPlacement; if (t != null) return t;
        if (app == null) return "";
        String setting = "";
        try { android.content.SharedPreferences pp = app.getSharedPreferences(POS_PREFS, Context.MODE_PRIVATE); setting = settingNow(pp.getString(POS_KEY, ""), pp.getLong(LeadRun.SAVED_MS, 0L), pp.getString(LEAD_SAVED_POS, "")); } catch (Throwable ignored) { }      // 0.150.0 N: (REVIEW149 NIT-5) during a lead run the setting holds the lead's site: the user's own position (lead_saved_pos) counts
        // was: try { setting = app.getSharedPreferences(POS_PREFS, Context.MODE_PRIVATE).getString(POS_KEY, ""); } catch (Throwable ignored) { }      // 0.150.0 N (was)
        try {
            java.io.File dir = app.getExternalFilesDir(null), f = dir == null ? null : new java.io.File(dir, "reading_notes.csv");
            long key = f == null || !f.exists() ? -1L : f.length() * 31L + f.lastModified();
            if (key != posKey) {
                java.util.TreeMap<Long, String> m = new java.util.TreeMap<Long, String>();
                if (key != -1L) for (java.util.Map.Entry<Long, java.util.Map<String, String>> e : ReadingNotes.all(dir).entrySet()) { String v = e.getValue().get(POS_NOTE); if (v != null && ordinaryReading(e.getValue())) m.put(e.getKey(), v); }      // 0.150.0 N: (REVIEW149 NIT-5) lead-run and lab readings left out (their position is the lead's site or a lab design, not where the strap sleeps)
                // was: if (key != -1L) for (java.util.Map.Entry<Long, java.util.Map<String, String>> e : ReadingNotes.all(dir).entrySet()) { String v = e.getValue().get(POS_NOTE); if (v != null) m.put(e.getKey(), v); }      // 0.150.0 N (was)
                long[] st = new long[m.size()]; String[] pv = new String[m.size()]; int k = 0;
                for (java.util.Map.Entry<Long, String> e : m.entrySet()) { st[k] = e.getKey(); pv[k] = e.getValue(); k++; }
                posStart = st; posVal = pv; posKey = key;
            }
        } catch (Throwable ignored) { }
        return placementAt(end, posStart, posVal, setting);
    }

    // ------------------------------------------------------------------ H (coordinator, 22 Dec, post hoc): V3's wake mask, STAGER2's stages
    /** STAGER2 result -> the V3 run of the same night whose wake (WAKE at 60 % or more) is the p60 mask, exactly rule 16's. Weak keys: an entry goes with its result. */
    private static final java.util.Map<SleepStagerV3.Result, SleepStagerV3.Result> WAKE_OF = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<SleepStagerV3.Result, SleepStagerV3.Result>());
    /** v3Cached on a STAGER2 night: pairs STAGER2's result s2 with the night's V3 run v3 (the p60 mask) and returns s2; returns v3 itself (night rule 16's night, logged) when V3 would not
     *  have driven the night under rule 16 (no trees or no blocks: the old stager then stages it, as before) or the two grids differ. */
    static SleepStagerV3.Result withWakeOf(SleepStagerV3.Result s2, SleepStagerV3.Result v3) {
        if (s2 == null || v3 == null) return v3;
        String why = !v3.withTrees || v3.segs.isEmpty() ? "V3 without its trees" : v3.firstEpoch != s2.firstEpoch || v3.label.length != s2.label.length || v3.conf.length != v3.label.length ? "grid" : null;
        if (why != null) { synchronized (Stager2Night.class) { lastReason = why; } onsetOff(v3); log("STAGER2_FALLBACK bed=" + v3.firstEpoch + " reason=" + why + ": sleep stager V3 staged this night as night rule 16 did (no sleep-start credit)"); return v3; }      // 0.150.0 N: (REVIEW149 NIT-6) the V3 run is marked for no sleep-start credit, so the night is rule 16's as the log says
        // was: if (why != null) { synchronized (Stager2Night.class) { lastReason = why; } log("STAGER2_FALLBACK bed=" + v3.firstEpoch + " reason=" + why + ": sleep stager V3 staged this night as night rule 16 did"); return v3; }      // 0.150.0 N (was)
        WAKE_OF.put(s2, v3);
        return s2;
    }
    /** The V3 run whose wake is r's p60 mask (H), or null (r is its own mask: a V3 night). */
    static SleepStagerV3.Result wakeOf(SleepStagerV3.Result r) { return r == null ? null : WAKE_OF.get(r); }

    /** Marks a V3 result as a placement-guarded night (no onset credit: night rule 16's night). */
    static void onsetOff(SleepStagerV3.Result r) { if (r != null) ONSET_OFF.add(r); }
    /** True when r is such a night (SleepNight.onsetCredit then credits nothing). */
    static boolean isOnsetOff(SleepStagerV3.Result r) { return r != null && ONSET_OFF.contains(r); }
}
