package com.noop.mgecg;
// FILE VERSION 0.146.0 (18 Dec 2026): (BATTERY) NEW, pure Java (no Android types; java.io only). Runs an ECG battery session as back-to-back readings through the Host interface
//   (the app side, implemented by wave 2): per reading the in-reading probe is armed again and the console caps reset, the design is played (SimLabSheet) or its WAV named for the
//   rig phone, the 118 / 119 awaited, the reading scored (BatteryScore) and the hypothesis bank updated; a 30 s gap, then the next step. Every step is a row in the append-only
//   battery_run.csv, so a session resumes after any interruption (an unfinished step is run again). Never runs in copies B / C / H. Sends nothing to the strap itself.
//   FIX146 (review R2): 'this phone plays' with no wired / USB-C audio output never runs silent readings: start / resume refuse with NO_AUDIO (the sheet offers the rig-phone mode),
//   and a session whose output goes away pauses before its next audio step. Host.audioOut() tells. replay() also takes the play mode of a SESSION_RESUME row.

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

final class BatteryRunner {
    /** SimLabSheet's mode of a battery reading (the reading note 'run' becomes "SK", a Lab S reading). */
    static final char MODE = 'K';
    static final String RUN_FILE = "battery_run.csv", RUN_HEADER = "ms,kind,session,step,design,reading,extra";
    static final String TRUTH = "battery_truth_", FRAMES = "battery_frames_", SCORE = "battery_score_";
    static final int MIN_BATTERY = 20, BUSY_TRIES = 36, CAL_N = 5;
    static final long POLL_MS = 2000, BUSY_MS = 5000;
    /** Largest lead trim (s): the trim must stay inside the silence before the first beat. */
    static final double TRIM_MAX_S = 0.8;

    /**
     * The app side of the battery (wave 2 implements it and calls setHost once, e.g. when the ECG page is built; copy A only). Every method is called on the main thread, except
     * events(), called from a worker thread while a reading is scored.
     */
    interface Host {
        /** Starts one free reading of planMs in battery mode: SimLabSheet.startBattery(step, d, planMs, thisPhonePlays) on the ECG page's sheet (it calls EcgPage.startSimReading);
         *  step.straps 2 or 3 = start the copies too (TriGo shared start) if the build can, else start this strap only. false = not started (a reading runs, not connected). */
        boolean startSimReading(EcgBattery.Step step, EcgDesigns.Design d, long planMs, boolean thisPhonePlays);
        /** An ECG reading is running on this phone (EcgPage.isRunning). */
        boolean readingRunning();
        /** Arms the read-only in-reading probe for the NEXT reading (prefs labrador_ecg_control research_opcode_inreading = true: it switches itself off at the START reply, MainActivity:11134-11139). */
        void armInReadingProbe();
        /** FrameMonitor.resetConsoleCaps() (P1, item B1): the console frame / byte caps start again, so a long battery keeps its console. */
        void resetConsoleCaps();
        /** The strap's clock now (unix s, sub-second), NaN when unknown (ClockSet.strapMinusPhone, or FrameMonitor.lastLive16 extrapolated). Recorded only. */
        double strapNowS();
        /** The copy's stored strap events of one id with unix seconds in [fromSec, toSec] (StrapEvents.raw(context, id, from, to, 20)). Called from a worker thread. */
        List<StrapEvents.Raw> events(int id, long fromSec, long toSec);
        /** Asks for an ordinary history pull now when the 118 / 119 did not arrive live (no-op if one runs or the app cannot). */
        void requestPull();
        /** A pull, a capture or a probe is running (MainActivity busy test): the next reading waits. */
        boolean strapBusy();
        /** The strap's battery %, -1 when unknown. Under MIN_BATTERY the session pauses. */
        int batteryPct();
        /** The app's files folder (getExternalFilesDir(null)): battery_*.csv, reading_notes.csv and the live raw bins live there. */
        File dir();
        /** Runs r on the main thread after ms. */
        void later(Runnable r, long ms);
        /** Shows a cue line on the ECG page (EcgPage.simCue). */
        void cue(String text);
        /** One key line in the app log (labrador_log_*.txt), every one starting with BATTERY_ (LOG_TOKENS). May be called from any thread (the lead trim comes from the audio thread). */
        void logLine(String line);
        /** FIX146: this phone lists a wired or USB audio output now (SimLabSheet.wiredOut). */
        boolean audioOut();
    }

    /** FIX146 (review R2): the refusal of 'this phone plays' with no wired / USB-C output (the sheet offers the rig-phone mode on it). */
    static final String NO_AUDIO = "No wired or USB-C audio output on this phone: 'This phone plays' would run silent readings. Connect the audio cable, or switch to 'Rig phone plays saved files' (the WAVs go to Download/sim).";

    static volatile Host host;
    static void setHost(Host h) { host = h; }
    private static BatteryRunner one;
    static synchronized BatteryRunner get() { if (one == null) one = new BatteryRunner(); return one; }
    /** Copy A only (B / C / H never show or run it). */
    static boolean allowed() { return !BuildConfig.COPY_B && !BuildConfig.COPY_C && !BuildConfig.COPY_H; }

    // ------------------------------------------------------------------ state (main thread)
    static final int IDLE = 0, READING = 2, WAITING = 3, SCORING = 4, GAP = 5, PAUSED = 6;
    int state = IDLE, session, stepIdx; long sessionKey; boolean thisPhone; String why = "";
    EcgDesigns.Design cur; EcgBattery.Step curStep; long planMs, readingStartSec, stopMs; double curOff48S; Stamps curStamps;
    HypothesisBank bank; private int gen, busyTries, bisectN;
    private long fixedNow = -1;      // tests

    /** AudioTrack time stamps of one played reading (SimLabSheet, C5). */
    static final class Stamps {
        long tsNs; double elAudio0S = Double.NaN, strapS = Double.NaN, ppm = Double.NaN; int n; long off48; final StringBuilder rows = new StringBuilder();
    }

    long now() { return fixedNow >= 0 ? fixedNow : System.currentTimeMillis(); }
    void fixNow(long ms) { fixedNow = ms; }
    boolean busy() { return state == READING || state == WAITING || state == SCORING || state == GAP; }

    // ------------------------------------------------------------------ the run log
    static final class Replay {
        int session; long key; boolean thisPhone; final Set<String> done = new HashSet<>(); final List<double[]> cal = new ArrayList<>(); final Map<Long, Long> readingKey = new LinkedHashMap<>();
        final Map<Integer, Integer> doneBySession = new LinkedHashMap<>(); int bisect;
    }
    static Replay replay(List<String> lines) {
        Replay r = new Replay(); long open = 0; int openS = 0; boolean openP = false; Set<String> doneOpen = new HashSet<>();
        Map<Long, Set<String>> doneByKey = new LinkedHashMap<>(); Map<Long, Integer> sessOfKey = new LinkedHashMap<>();
        if (lines != null) for (String ln : lines) {
            String[] c = ln.split(",", -1); if (c.length < 7 || c[0].equals("ms")) continue;
            String k = c[1]; int s; try { s = Integer.parseInt(c[2]); } catch (NumberFormatException e) { continue; }
            if (k.equals("SESSION_START")) { try { open = Long.parseLong(c[5]); } catch (NumberFormatException e) { open = 0; } openS = s; openP = c[6].contains("this_phone"); doneOpen = new HashSet<>(); doneByKey.put(open, doneOpen); sessOfKey.put(open, s); }
            else if ((k.equals("STEP_DONE") || k.equals("STEP_SKIP")) && s == openS) { doneOpen.add(s + "." + c[3]); if (k.equals("STEP_DONE") && c[4].startsWith("BISECT")) r.bisect++; }
            else if (k.equals("SESSION_RESUME") && s == openS) openP = c[6].contains("this_phone");      // FIX146: a resume may switch the play mode
            else if (k.equals("READ_END")) { try { r.readingKey.put(Long.parseLong(c[5]), open); } catch (NumberFormatException ignored) { } }
            else if (k.equals("CAL")) { String[] v = c[6].split(" "); try { r.cal.add(new double[] { Double.parseDouble(v[0]), v.length > 1 && !v[1].isEmpty() ? Double.parseDouble(v[1]) : Double.NaN }); } catch (NumberFormatException ignored) { } }
            else if (k.equals("SESSION_END") || k.equals("SESSION_STOP")) { if (s == openS) { open = 0; openS = 0; } }
        }
        r.session = openS; r.key = open; r.thisPhone = openP; r.done.addAll(doneOpen);
        for (Map.Entry<Long, Set<String>> e : doneByKey.entrySet()) { int s = sessOfKey.get(e.getKey()); int n = e.getValue().size(); Integer old = r.doneBySession.get(s); if (old == null || n > old) r.doneBySession.put(s, n); }
        return r;
    }
    private List<String> lines(String name) {
        List<String> l = new ArrayList<>(); Host h = host; if (h == null || h.dir() == null) return l;
        File f = new File(h.dir(), name); if (!f.isFile()) return l;
        try (BufferedReader br = new BufferedReader(new FileReader(f))) { String s; while ((s = br.readLine()) != null) l.add(s); } catch (Exception ignored) { }
        return l;
    }
    /** Appends body to a battery file of the app folder, the header first when the file is new. Never throws. */
    static void append(File dir, String name, String header, String body) {
        if (dir == null || body == null || body.isEmpty()) return;
        File f = new File(dir, name); boolean fresh = !f.isFile() || f.length() == 0;
        try (FileWriter w = new FileWriter(f, true)) { if (fresh && header != null) w.write(header + "\n"); w.write(body.endsWith("\n") ? body : body + "\n"); } catch (Exception ignored) { }
    }
    /** One row of battery_run.csv and the same as a BATTERY_<kind> key line in the app log. */
    private void log(String kind, int step, String design, String reading, String extra) {
        Host h = host; if (h == null) return;
        append(h.dir(), RUN_FILE, RUN_HEADER, now() + "," + kind + "," + session + "," + step + "," + clean(design) + "," + clean(reading) + "," + clean(extra));
        try { h.logLine("BATTERY_" + kind + " s=" + session + " step=" + step + (design == null || design.isEmpty() ? "" : " design=" + design.replace(' ', '_')) + (reading == null || reading.isEmpty() ? "" : " reading=" + reading) + (extra == null || extra.isEmpty() ? "" : " " + extra)); } catch (Throwable ignored) { }
    }
    private static String clean(String s) { return s == null ? "" : s.replace(',', ';').replace('\n', ' '); }
    HypothesisBank loadBank() { return HypothesisBank.replay(lines(HypothesisBank.FILE)); }

    // ------------------------------------------------------------------ start / resume / stop
    /** Starts session n (this phone plays, or the saved WAVs on the rig phone). null = started, else why not. */
    String start(int n, boolean thisPhonePlays) {
        String no = refuse(); if (no != null) return no;
        EcgBattery.Session s = EcgBattery.session(n); if (s == null) return "No session " + n + ".";
        if (thisPhonePlays && !host.audioOut()) return NO_AUDIO;      // FIX146 (R2)
        session = n; thisPhone = thisPhonePlays; sessionKey = now() / 1000L; stepIdx = 0; bisectN = 0; bank = loadBank(); why = "";
        log("SESSION_START", 0, "", String.valueOf(sessionKey), thisPhonePlays ? "this_phone" : "rig_phone_wav");
        host.resetConsoleCaps();      // per battery session (ECGV: the 5 MB cap never resets)
        state = GAP; schedule(0); return null;
    }
    /** Resumes the open session of the run log (an unfinished step runs again). null = resumed, else why not. */
    String resume() { return resume(false); }
    /** rig = true: resume with the rig phone playing (the sheet's answer to NO_AUDIO). */
    String resume(boolean rig) {
        String no = refuse(); if (no != null) return no;
        Replay r = replay(lines(RUN_FILE)); if (r.session == 0) return "No unfinished session.";
        if (r.thisPhone && !rig && !host.audioOut()) return NO_AUDIO;      // FIX146 (R2)
        session = r.session; sessionKey = r.key; thisPhone = r.thisPhone && !rig; bank = loadBank(); why = ""; bisectN = r.bisect;
        log("SESSION_RESUME", 0, "", String.valueOf(sessionKey), thisPhone ? "this_phone" : "rig_phone_wav");
        host.resetConsoleCaps(); state = GAP; schedule(0); return null;
    }
    private String refuse() {
        if (!allowed()) return "The battery runs in copy A only.";
        if (host == null) return "This build has no battery link (the app side is not installed).";
        if (busy()) return "A battery session is running.";
        if (host.readingRunning()) return "A reading is running.";
        return null;
    }
    /** Stops the session (Stop in the sheet, or a fault): the run log keeps it open for Resume. A running reading ends at its next tick. */
    void stop(String reason) {
        if (state == IDLE) return;
        log("SESSION_PAUSE", curStep == null ? 0 : curStep.index, cur == null ? "" : cur.id, "", reason);
        why = reason == null ? "" : reason; gen++; state = PAUSED;
    }
    /** Ends the session for good (no Resume). */
    void end(String reason) { log("SESSION_STOP", 0, "", "", reason); gen++; state = IDLE; why = reason == null ? "" : reason; }

    private void schedule(long ms) { final int g = gen; Host h = host; if (h == null) return; h.later(() -> { if (g == gen) next(); }, ms); }

    /** Starts the next step that is not done (or ends the session). */
    void next() {
        Host h = host; if (h == null || state == IDLE || state == PAUSED) return;
        EcgBattery.Session s = EcgBattery.session(session); Replay r = replay(lines(RUN_FILE));
        EcgBattery.Step st = null; for (EcgBattery.Step x : s.steps) if (!r.done.contains(x.key())) { st = x; break; }
        if (st == null) { log("SESSION_END", 0, "", String.valueOf(sessionKey), "all steps done; " + (bank == null ? "" : bank.settledCount() + " items settled")); state = IDLE; why = "Session " + session + " finished."; h.cue("Battery session " + session + " finished."); return; }
        if (h.readingRunning() || h.strapBusy()) { if (++busyTries > BUSY_TRIES) { stop("the strap stayed busy for 3 minutes"); return; } state = GAP; schedule(BUSY_MS); return; }
        busyTries = 0;
        int bp = h.batteryPct(); if (bp >= 0 && bp < MIN_BATTERY) { stop("strap battery " + bp + " %"); return; }
        EcgDesigns.Design d;
        if (!st.audio) d = EcgDesigns.get(st.designId);
        else if (EcgBattery.BISECT.equals(st.designId)) {
            if (!thisPhone) { skip(st, "BISECT needs this phone's audio output"); return; }
            d = pick(bank, bisectN);
            if (d == null) { skip(st, "BISECT nothing left to split"); return; }
        } else d = EcgDesigns.get(st.designId);
        if (d == null) { skip(st, "unknown design " + st.designId); return; }
        if ((d.thisPhoneOnly || st.thisPhoneOnly) && !thisPhone && st.audio) { skip(st, "needs this phone's audio output"); return; }
        if (thisPhone && st.audio && !h.audioOut()) { stop("no wired or USB-C audio output: connect it and Resume, or Resume with the rig phone"); h.cue("Battery paused: no wired or USB-C audio output on this phone."); return; }      // FIX146 (R2): never a silent reading
        double play = EcgBattery.playS(st, d); double rs = st.audio ? EcgBattery.AUDIO_AT_S + EcgDesigns.LEAD_S + play + EcgBattery.TAIL_S : st.readS;
        EcgDesigns.Design dp = d; if (st.audio && play != d.playS) { dp = copyWithPlay(d, play); }
        cur = dp; curStep = st; planMs = Math.round(rs * 1000); curStamps = null; curOff48S = 0; stepIdx = st.index;
        h.armInReadingProbe(); h.resetConsoleCaps();      // per reading (the probe switches itself off at the START reply; ECGV)
        double sn = h.strapNowS();
        log("STEP_START", st.index, dp.id, "", (EcgBattery.BISECT.equals(st.designId) ? "BISECT " : "") + dp.params + (Double.isNaN(sn) ? "" : String.format(Locale.US, " strap_s=%.3f", sn)));
        state = READING;
        if (!h.startSimReading(st, dp, planMs, thisPhone && st.audio)) { state = GAP; log("STEP_RETRY", st.index, dp.id, "", "reading not started"); if (++busyTries > 3) { stop("the reading did not start"); return; } schedule(BUSY_MS); }
    }
    private static EcgDesigns.Design copyWithPlay(EcgDesigns.Design d, double play) { EcgDesigns.Design c = d.copy(); c.playS = play; return c; }
    private void skip(EcgBattery.Step st, String reason) { log("STEP_SKIP", st.index, st.designId, "", reason); state = GAP; schedule(0); }

    // ------------------------------------------------------------------ during the reading (SimLabSheet)
    /** Once a second from SimLabSheet.tick for a battery reading: the cue; true = the planned end (or a stop) is reached. */
    boolean onTick(long elMs, long readingStartMs) {
        Host h = host; if (h == null) return true;
        if (state != READING || cur == null || curStep == null) return true;
        double el = elMs / 1000.0; String cue = null;
        for (EcgBattery.Cue c : curStep.cues) if (c.atS <= el) cue = c.text;
        int left = (int) Math.max(0, (planMs - elMs) / 1000);
        String head = String.format(Locale.UK, "Battery %d.%d  \u00b7  %s  \u00b7  %d:%02d left", session, curStep.index, cur.title, left / 60, left % 60);
        if (curStep.audio && !thisPhone && el < 6) cue = "PRESS PLAY on the rig phone now: " + wavName(curStep, cur) + " (" + (int) Math.max(0, 5 - el) + " s)";
        h.cue(cue == null ? head : cue + "\n" + head);
        return elMs >= planMs;
    }
    /** The lead trim (48 kHz samples, > 0 = skip) once the first AudioTrack time stamp gives the reading second of audio sample 0: moves the design's o to its planned value
     *  with the calibration of earlier readings (stream start against the reading clock). 0 without calibration. */
    long leadTrim(double elAudio0S, double silenceLeftS) {
        if (cur == null || Double.isNaN(elAudio0S)) return 0;
        double[] cal = calibration(); if (Double.isNaN(cal[0])) return 0;
        double shift = (elAudio0S - cal[0]) - cur.oDesign, lim = Math.min(TRIM_MAX_S, silenceLeftS - 0.15); if (lim <= 0) return 0;
        shift = Math.max(-lim, Math.min(lim, shift)); curOff48S = Math.round(shift * EcgDesigns.SR) / (double) EcgDesigns.SR;
        log("TRIM", curStep == null ? 0 : curStep.index, cur.id, "", String.format(Locale.US, "%.4f s0=%.4f el0=%.4f", curOff48S, cal[0], elAudio0S));
        return Math.round(shift * EcgDesigns.SR);
    }
    /** {s0 median (reading s of stream sample 0), B alignment median (ms)} of the last CAL_N calibrated readings; NaN when none. */
    double[] calibration() {
        List<double[]> c = replay(lines(RUN_FILE)).cal; if (c.isEmpty()) return new double[] { Double.NaN, Double.NaN };
        int a = Math.max(0, c.size() - CAL_N); double[] s0 = new double[c.size() - a]; List<Double> al = new ArrayList<>();
        for (int i = a; i < c.size(); i++) { s0[i - a] = c.get(i)[0]; if (!Double.isNaN(c.get(i)[1])) al.add(c.get(i)[1]); }
        double[] aa = new double[al.size()]; for (int i = 0; i < aa.length; i++) aa[i] = al.get(i);
        return new double[] { ProDsp.median(s0), aa.length == 0 ? Double.NaN : ProDsp.median(aa) };
    }

    /** From SimLabSheet.finished for a battery reading: waits for the 118 / 119, then scores on a worker thread. */
    void onReadingEnd(final long startSec, final File dir, Stamps st) {
        Host h = host; if (h == null || state != READING || cur == null) return;
        readingStartSec = startSec; stopMs = now(); curStamps = st; if (st != null) curOff48S = st.off48 / (double) EcgDesigns.SR;
        log("READ_END", curStep.index, cur.id, String.valueOf(startSec), st == null ? "no_stamps" : String.format(Locale.US, "stamps=%d el0=%.4f", st.n, st.elAudio0S));
        state = WAITING; poll(0, false);
    }
    private void poll(final int tries, final boolean pulled) {
        final int g = gen; final Host h = host; if (h == null) return;
        final long s0 = readingStartSec;
        new Thread(() -> {
            boolean have = false;
            try { List<StrapEvents.Raw> a = h.events(118, s0 + 1, s0 + 7200), b = h.events(119, s0 + 1, s0 + 7200); have = !a.isEmpty() && !b.isEmpty(); } catch (Throwable ignored) { }
            final boolean hv = have;
            h.later(() -> {
                if (g != gen || state != WAITING) return;
                double waited = (now() - stopMs) / 1000.0;
                if (hv || waited >= EcgBattery.EVENTS_WAIT_S + (pulled ? 40 : 0)) { if (!hv && !pulled) { h.requestPull(); poll(tries + 1, true); return; } score(); }
                else h.later(() -> { if (g == gen) poll(tries + 1, pulled); }, POLL_MS);
            }, 0);
        }, "battery-poll").start();
    }

    private void score() {
        final Host h = host; if (h == null) return; state = SCORING; final int g = gen;
        final EcgDesigns.Design d = cur; final EcgBattery.Step st = curStep; final long s0 = readingStartSec; final Stamps sp = curStamps; final double off = curOff48S; final HypothesisBank b = bank; final long stop = stopMs;
        final double[] cal = calibration(); final int sess = session; final boolean tp = thisPhone; final long pm = planMs, key = sessionKey;
        new Thread(() -> {
            BatteryScore.Result R;
            try {
                BatteryScore.Input in = new BatteryScore.Input();
                in.reading = String.valueOf(s0); in.startSec = s0; in.session = sess; in.step = st.index; in.sessionKey = String.valueOf(key); in.d = d; in.off48S = off;
                in.playMode = !st.audio ? "none" : tp ? "this_phone" : "rig_phone_wav"; in.endSec = s0 + pm / 1000L;
                if (sp != null) { in.elAudio0S = sp.elAudio0S; in.playStrapS = sp.strapS; in.playTsNs = sp.tsNs; in.stampN = sp.n; }
                in.s0CalS = cal[0];
                File bin = ProReportMaker.findBin(h.dir(), s0);
                if (bin != null) { byte[] raw = java.nio.file.Files.readAllBytes(bin.toPath()); for (byte[] f : ProAnalysis.frames(raw)) { if (!ProAnalysis.crcOk(f)) continue; if (f.length == 1584) in.f16.add(f); else if (f.length == 240) in.f17.add(f); } }
                in.ev118 = h.events(118, s0 + 1, s0 + 7200); in.ev119 = h.events(119, s0 + 1, s0 + 7200);
                R = BatteryScore.score(in, b);
                if (bin == null) R.notes.put("bat_flag", "no_live_raw_file");
            } catch (Throwable t) { R = new BatteryScore.Result(); R.why = "error " + t.getClass().getSimpleName(); }
            final BatteryScore.Result fr = R;
            h.later(() -> { if (g == gen) afterScore(fr, d, st, s0, sp, stop); }, 0);
        }, "battery-score").start();
    }

    private void afterScore(BatteryScore.Result R, EcgDesigns.Design d, EcgBattery.Step st, long s0, Stamps sp, long stop) {
        Host h = host; if (h == null) return; File dir = h.dir(); String key = String.valueOf(sessionKey);
        append(dir, TRUTH + key + ".csv", BatteryScore.TRUTH_HEADER, R.truth.toString());
        if (sp != null && sp.rows.length() > 0) append(dir, TRUTH + key + ".csv", BatteryScore.TRUTH_HEADER, sp.rows.toString());
        append(dir, FRAMES + key + ".csv", BatteryScore.FRAMES_HEADER, R.frames.toString());
        append(dir, SCORE + key + ".csv", BatteryScore.SCORE_HEADER, R.score.toString());
        if (bank != null) { List<String> rows = bank.drain(); if (!rows.isEmpty()) append(dir, HypothesisBank.FILE, HypothesisBank.HEADER, String.join("\n", rows)); }
        for (Map.Entry<String, String> e : R.notes.entrySet()) ReadingNotes.put(dir, s0, e.getKey(), e.getValue());
        ReadingNotes.put(dir, s0, "bat_session_key", key);
        if (!Double.isNaN(R.s0S) && R.lagOk && R.aligned) { String al = R.notes.get("bat_align_ms"); log("CAL", st.index, d.id, String.valueOf(s0), String.format(Locale.US, "%.4f %s", R.s0S, al == null ? "" : al)); }
        if ("-1".equals(R.notes.get("bat_c"))) { log("STEP_FAIL", st.index, d.id, String.valueOf(s0), "no contact in the reading"); stop("no contact: check the wiring (rig) or the fingertip, then Resume"); return; }
        log("STEP_DONE", st.index, (EcgBattery.BISECT.equals(st.designId) ? "BISECT " : "") + d.id, String.valueOf(s0), (R.why.isEmpty() ? "ok" : R.why) + (bank == null ? "" : "; settled " + bank.settledCount()));
        if (EcgBattery.BISECT.equals(st.designId)) bisectN++;
        EcgBattery.Session s = EcgBattery.session(session);
        if (!s.backToBack) { state = PAUSED; why = "Step " + st.index + " done. Tap Resume for the next one at its time."; log("SESSION_PAUSE", st.index, d.id, "", "one reading per tap"); return; }
        state = GAP; long wait = Math.max(0, Math.round(EcgBattery.GAP_S * 1000) - (now() - stop)); schedule(wait);
    }

    // ------------------------------------------------------------------ the bisection picker
    /** The next self-adjusting design: the k-th open item in turn (NRULE, RES6, DET, REFR, HRVF, AFRULE, N1END, G7T), the design that best splits its live candidates. null = nothing to split. */
    static EcgDesigns.Design pick(HypothesisBank b, int k) {
        if (b == null) return null;
        String[] order = { "NRULE", "RES6", "DET", "REFR", "HRVF", "AFRULE", "N1END", "G7T" };
        for (int t = 0; t < order.length; t++) {
            String it = order[(k + t) % order.length]; HypothesisBank.Item x = b.item(it); if (x == null || x.settled() || x.refuted()) continue;
            EcgDesigns.Design d = pickFor(b, it); if (d != null) return d;
        }
        return null;
    }
    static EcgDesigns.Design pickFor(HypothesisBank b, String it) {
        double fid = StrapDecode.FID_UP_MS;
        switch (it) {
            case "DET": { double v = b.nextParam(it); return Double.isNaN(v) ? null : EcgDesigns.detector(v); }
            case "REFR": { double v = b.nextParam(it); return Double.isNaN(v) ? null : EcgDesigns.refractory(v); }
            case "HRVF": { double v = b.nextParam(it); return Double.isNaN(v) ? null : EcgDesigns.hrvFilter(v); }
            case "N1END": { double v = b.nextParam(it); return Double.isNaN(v) ? null : EcgDesigns.placed("N1END", v, 0.856, EcgDesigns.O_NOM, fid); }
            case "G7T": { double v = b.nextParam(it); return Double.isNaN(v) ? null : EcgDesigns.placed("G7T", 8 * Math.rint(v / 8), 0.4, EcgDesigns.O_NOM, fid); }
            case "AFRULE": {
                List<EcgDesigns.Design> pool = new ArrayList<>(); HypothesisBank.Item x = b.item(it);
                for (HypothesisBank.Cand c : x.alive()) if (c.id.equals("CV")) { double m = Math.max(0.04, Math.min(0.30, 0.5 * (c.vlo + c.vhi))); for (double rho : new double[] { -0.5, 0.0, 0.7 }) pool.add(EcgDesigns.afBisect(m, rho)); }
                if (pool.isEmpty()) for (double cv : new double[] { 0.08, 0.14, 0.20 }) for (double rho : new double[] { -0.5, 0.7 }) pool.add(EcgDesigns.afBisect(cv, rho));
                EcgDesigns.Design best = null; int bs = -1;
                for (EcgDesigns.Design d : pool) { Map<String, Double> st = BatteryScore.afStats(BatteryScore.nominal(d, EcgDesigns.O_NOM)); int sc = 0;
                    for (HypothesisBank.Cand c : x.alive()) { Double v = st.get(c.id); if (v != null && v > c.vlo && v < c.vhi) sc++; } if (sc > bs) { bs = sc; best = d; } }
                return bs > 0 ? best : null;
            }
            default: {
                List<EcgDesigns.Design> pool = new ArrayList<>();
                if (it.equals("NRULE")) { for (double rr : new double[] { 840, 845, 832, 851, 864, 870 }) pool.add(EcgDesigns.nRegular(rr)); for (double s : new double[] { 20.2, 20.9, 21.6, 22.3, 23.0 }) pool.add(EcgDesigns.nStep(s, EcgDesigns.O_NOM)); }
                else if (it.equals("RES6")) { for (double dev : new double[] { 10.4, 11.2, 12.0 }) for (int k = 3; k <= 5; k++) for (boolean ex : new boolean[] { false, true }) pool.add(EcgDesigns.result6(dev, k, ex)); }
                else return null;
                HypothesisBank.Item x = b.item(it); EcgDesigns.Design best = null; int bs = 0;
                for (EcgDesigns.Design d : pool) { final BatteryScore.Ctx cx = BatteryScore.nominal(d, EcgDesigns.O_NOM); int sc = HypothesisBank.splitScore(x, c -> BatteryScore.predict(it, c, cx)); if (sc > bs) { bs = sc; best = d; } }
                return best;
            }
        }
    }

    // ------------------------------------------------------------------ files for the rig phone and the Full pull
    /** The WAV name of a step for the rig phone: Bat_S<session>_<step 2 digits>_<design>.wav. */
    static String wavName(EcgBattery.Step st, EcgDesigns.Design d) { return String.format(Locale.US, "Bat_S%d_%02d_%s.wav", st.session, st.index, d == null ? st.designId : d.id); }
    /** The steps of a session the rig phone can play from saved files (audio, fixed design, not this-phone-only). */
    static List<EcgBattery.Step> wavSteps(EcgBattery.Session s) {
        List<EcgBattery.Step> l = new ArrayList<>(); if (s == null) return l;
        for (EcgBattery.Step st : s.steps) { if (!st.audio || st.thisPhoneOnly || EcgBattery.BISECT.equals(st.designId)) continue; EcgDesigns.Design d = EcgDesigns.get(st.designId); if (d != null && !d.thisPhoneOnly) l.add(st); }
        return l;
    }

    /** The battery files a Full pull of the reading at startSec carries (its session's truth / frames / score, the bank, the run log), each at most 4 MB. Empty when the reading is
     *  not a battery reading. For ReadingPull (whoever wires it): put every entry under its own name. */
    static Map<String, byte[]> pullMembers(File dir, long startSec) {
        Map<String, byte[]> m = new LinkedHashMap<>(); if (dir == null) return m;
        try {
            List<String> l = new ArrayList<>(); File rf = new File(dir, RUN_FILE); if (!rf.isFile()) return m;
            try (BufferedReader br = new BufferedReader(new FileReader(rf))) { String s; while ((s = br.readLine()) != null) l.add(s); }
            Replay r = replay(l); Long key = null; for (Map.Entry<Long, Long> e : r.readingKey.entrySet()) if (Math.abs(e.getKey() - startSec) <= 30) key = e.getValue();
            if (key == null || key == 0) return m;
            for (String n : new String[] { TRUTH + key + ".csv", FRAMES + key + ".csv", SCORE + key + ".csv", HypothesisBank.FILE, RUN_FILE }) {
                File f = new File(dir, n); if (f.isFile() && f.length() <= 4000000L) m.put(n, java.nio.file.Files.readAllBytes(f.toPath()));
            }
        } catch (Exception ignored) { }
        return m;
    }

    // ------------------------------------------------------------------ for the sheet
    /** {done, total} steps of session n in its most complete run. */
    int[] progress(int n) { Replay r = replay(lines(RUN_FILE)); EcgBattery.Session s = EcgBattery.session(n); Integer d = r.doneBySession.get(n); if (r.session == n) d = r.done.size(); return new int[] { d == null ? 0 : d, s == null ? 0 : s.steps.size() }; }
    /** The open session of the run log (0 = none). */
    int openSession() { return replay(lines(RUN_FILE)).session; }
    String status() {
        String[] names = { "idle", "", "reading", "waiting for the strap's 118 / 119", "scoring", "gap before the next reading", "paused" };
        return state == IDLE ? (why.isEmpty() ? "Idle." : why) : "Session " + session + ", step " + stepIdx + ": " + names[state] + (why.isEmpty() || state != PAUSED ? "" : " (" + why + ")");
    }
    static String joinDoubles(double[] a) { return Arrays.toString(a); }
}
