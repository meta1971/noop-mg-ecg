package com.noop.mgecg;
// FILE VERSION 0.146.0 (18 Dec 2026): (BATTERY) NEW. BatteryRunner against a fake Host (temporary folder, virtual clock): a session's readings back to back, the in-reading probe
//   armed and the console caps reset before every reading, the 118 / 119 awaited, the reading scored into battery_truth_ / frames_ / score_<s>.csv and the bank, the 30 s gap, the
//   resume of an interrupted session at its unfinished step, the rig-phone skips, the lead trim from the calibration, the Full pull members, copy A only.

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class BatteryRunnerTest {
    private BatteryRunnerTest() {}

    static final class Fake implements BatteryRunner.Host {
        final File dir; final List<Object[]> q = new ArrayList<>(); long clock = 1797400000000L; int arms, resets, starts, pulls; String lastCue = ""; boolean running;
        final List<StrapEvents.Raw> e118 = new ArrayList<>(), e119 = new ArrayList<>(); final List<String> started = new ArrayList<>(); long lastStart; EcgDesigns.Design lastDesign; long lastPlan;
        Fake(File d) { dir = d; }
        @Override public boolean startSimReading(EcgBattery.Step st, EcgDesigns.Design d, long planMs, boolean tp) {
            starts++; started.add(st.key() + " " + d.id + (tp ? " this" : " rig")); lastDesign = d; lastPlan = planMs; lastStart = clock / 1000L; running = true;
            if (d.audio && d.bt.length > 0) try {      // the strap's record of the design, and its 118 / 119 after the stop
                BatteryScoreTest.Syn s = BatteryScoreTest.make(d, 1400 + starts * 37, (int) (planMs / 1000) + 1, 4.0, false, 30290, starts);
                ByteArrayOutputStream bo = new ByteArrayOutputStream(); for (byte[] f : s.f16) bo.write(f);
                Files.write(new File(dir, "realtime_ecg_bin_" + lastStart + ".bin").toPath(), bo.toByteArray());
                synchronized (this) { e118.add(BatteryScoreTest.raw(lastStart + planMs / 1000 + 6, s.e118)); e119.add(BatteryScoreTest.raw(lastStart + planMs / 1000 + 6, s.e119)); }
            } catch (Exception e) { throw new RuntimeException(e); }
            return true;
        }
        @Override public boolean readingRunning() { return running; }
        @Override public void armInReadingProbe() { arms++; }
        @Override public void resetConsoleCaps() { resets++; }
        @Override public double strapNowS() { return clock / 1000.0 + 0.25; }
        @Override public synchronized List<StrapEvents.Raw> events(int id, long from, long to) { List<StrapEvents.Raw> o = new ArrayList<>(); for (StrapEvents.Raw r : id == 118 ? e118 : e119) if (r.ts >= from && r.ts <= to) o.add(r); return o; }
        @Override public void requestPull() { pulls++; }
        @Override public boolean strapBusy() { return false; }
        @Override public int batteryPct() { return 80; }
        @Override public File dir() { return dir; }
        @Override public synchronized void later(Runnable r, long ms) { q.add(new Object[] { clock + ms, r }); }
        @Override public void cue(String text) { lastCue = text; }
        final List<String> logLines = new ArrayList<>(); @Override public synchronized void logLine(String l) { logLines.add(l); }
        boolean audio = true; @Override public boolean audioOut() { return audio; }      // FIX146: this phone's wired / USB output (Fix146Test turns it off)
        /** Runs the queued work in time order on this thread (worker threads add to it); stops when idle for 3 s of real time or after max runs. */
        int pump(BatteryRunner run, int max) throws Exception {
            int n = 0; long idle = System.currentTimeMillis();
            while (n < max) {
                Object[] next = null;
                synchronized (this) { for (Object[] o : q) if (next == null || (Long) o[0] < (Long) next[0]) next = o; if (next != null) q.remove(next); }
                if (next == null) { if (System.currentTimeMillis() - idle > 3000) break; Thread.sleep(20); continue; }
                clock = Math.max(clock, (Long) next[0]); run.fixNow(clock); ((Runnable) next[1]).run(); n++; idle = System.currentTimeMillis();
                if (run.state == BatteryRunner.READING) break;
            }
            return n;
        }
        /** Plays the running reading to its planned end and hands the stop to the runner (as SimLabSheet does). */
        void read(BatteryRunner run, BatteryRunner.Stamps st) {
            long el = 0; while (!run.onTick(el, clock)) { el += 1000; if (el > 600000) break; }
            clock += el; run.fixNow(clock); running = false; run.onReadingEnd(lastStart, dir, st);
        }
    }

    static String text(File f) throws Exception { return f.isFile() ? new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8) : ""; }
    static int count(String s, String sub) { int n = 0, i = 0; while ((i = s.indexOf(sub, i)) >= 0) { n++; i += sub.length(); } return n; }

    public static void main(String[] a) throws Exception {
        T.suite("BatteryRunnerTest");
        boolean copyA = !BuildConfig.COPY_B && !BuildConfig.COPY_C && !BuildConfig.COPY_H;
        if (!copyA) {      // copies B / C / H: never runs (no row, no start)
            T.ok("copy B / C / H: the battery is not allowed", !BatteryRunner.allowed());
            File d0 = Files.createTempDirectory("battery_copy").toFile(); BatteryRunner.host = new Fake(d0);
            String why = new BatteryRunner().start(1, true);
            T.ok("copy B / C / H: start refused, copy A only (" + why + ")", why != null && why.contains("copy A only"));
            T.ok("copy B / C / H: resume refused", new BatteryRunner().resume() != null);
            T.eq("copy B / C / H: nothing written", 0, d0.listFiles().length);
            BatteryRunner.host = null; rm(d0); System.exit(T.done());
        }
        T.ok("copy A: the battery is allowed", BatteryRunner.allowed());
        String src = T.text("app/src/main/java/com/noop/mgecg/BatteryRunner.java");
        T.ok("allowed() reads COPY_B, COPY_C and COPY_H", src.contains("static boolean allowed() { return !BuildConfig.COPY_B && !BuildConfig.COPY_C && !BuildConfig.COPY_H; }"));
        T.ok("refuse(): copies B / C / H refused before anything starts", src.indexOf("if (!allowed()) return") > 0 && src.indexOf("if (!allowed()) return") < src.indexOf("String refuse()") + 200);
        String sim = T.text("app/src/main/java/com/noop/mgecg/SimLabSheet.java");
        T.ok("SimLabSheet: the battery row only through allowed() (B / C / H: no row)", sim.contains("if (BatteryRunner.allowed()) batteryRow(box, d);") && sim.contains("if (BuildConfig.COPY_H || !BatteryRunner.allowed()) return;"));
        T.ok("SimLabSheet: startBattery refuses copy H", sim.contains("if (BuildConfig.COPY_H || !BatteryRunner.allowed() || p.isRunning() || d == null) return false;"));
        T.ok("SimLabSheet: C5 polls getTimestamp after every write of a reading", sim.contains("if (reading) stampPoll(t, bat, i + m);      // 0.146.0 C5") && sim.contains("t.getTimestamp(ts)"));
        T.ok("SimLabSheet: playDirect fills a battery design from EcgDesigns, the others as before", sim.contains("if (bat != null) EcgDesigns.fill48(bat, s, m, i, rng); else SimDirect.fill(tr, s, m, i, rng);"));
        T.ok("SimLabSheet: no wired output = the step's WAV saved and the rig-phone cue", sim.contains("if (thisPhonePlays && batSig != null && !batPlays) { batFallback = true;") && sim.contains("saveStepWav(nm, sg)") && sim.contains("on the rig phone now."));
        BatteryRunner none = new BatteryRunner(); BatteryRunner.host = null;
        T.ok("no host: start refused with a reason", none.start(1, true) != null);

        File dir = Files.createTempDirectory("battery_run").toFile();
        Fake h = new Fake(dir); BatteryRunner.host = h; BatteryRunner r = new BatteryRunner(); r.fixNow(h.clock);
        T.eq("start session 1 (this phone)", null, r.start(1, true));
        T.eq("start: the console caps reset for the session", 1, h.resets);
        T.ok("start again while running: refused", r.start(1, true) != null);
        h.pump(r, 10);
        T.eq("step 1 started", 1, h.starts); T.eq("step 1 is Q1, this phone plays", "1.1 Q1_rr859 this", h.started.get(0));
        T.eq("before the reading: the in-reading probe armed", 1, h.arms); T.eq("before the reading: the console caps reset again", 2, h.resets);
        T.eq("plan = 2 s + 1 s lead + 46 s + 3 s", 52000L, h.lastPlan);
        T.eq("state READING", BatteryRunner.READING, r.state);
        BatteryRunner.Stamps st = new BatteryRunner.Stamps(); st.n = 12; st.elAudio0S = 2.13; st.tsNs = 123456789L; st.strapS = 1797400002.5;
        h.read(r, st);
        T.ok("the cue names the session, step and design", h.lastCue.contains("Battery 1.1") && h.lastCue.contains("Q1"));
        T.eq("after the stop: waiting for the 118 / 119", BatteryRunner.WAITING, r.state);
        h.pump(r, 50);
        T.eq("step 2 started after the gap", 2, h.starts); T.eq("step 2 is Q2", "1.2 Q2_rr845 this", h.started.get(1));
        T.eq("probe armed again for reading 2", 2, h.arms); T.eq("caps reset again for reading 2", 3, h.resets);
        String log = text(new File(dir, BatteryRunner.RUN_FILE));
        T.ok("run log: header, SESSION_START, STEP_START, READ_END, CAL, STEP_DONE", log.startsWith(BatteryRunner.RUN_HEADER) && log.contains(",SESSION_START,1,") && log.contains(",STEP_START,1,1,Q1_rr859,") && log.contains(",READ_END,1,1,Q1_rr859,") && log.contains(",STEP_DONE,1,1,Q1_rr859,") && log.contains(",CAL,1,1,"));
        String key = String.valueOf(1797400000L);
        String truth = text(new File(dir, "battery_truth_" + key + ".csv")), frames = text(new File(dir, "battery_frames_" + key + ".csv")), score = text(new File(dir, "battery_score_" + key + ".csv"));
        T.ok("truth file: header and one row per beat of Q1", truth.startsWith(BatteryScore.TRUTH_HEADER) && count(truth, ",Q1_rr859,") == EcgDesigns.get("Q1_rr859").bt.length);
        T.ok("frames file: header and the census rows", frames.startsWith(BatteryScore.FRAMES_HEADER) && frames.split("\n").length > 50);
        T.ok("score file: header and the reading row", score.startsWith(BatteryScore.SCORE_HEADER) && score.contains(",_reading,1,1,"));
        String bank = text(new File(dir, HypothesisBank.FILE));
        T.ok("bank file: header and test rows", bank.startsWith(HypothesisBank.HEADER) && bank.contains(",ID119_N,HOLDS,T,1,1,"));
        String notes = text(new File(dir, "reading_notes.csv"));
        T.ok("notes: bat_design, bat_lag_s, bat_play_ts_ns, bat_session_key for the reading", notes.contains(h.lastStart - 0 > 0 ? ",bat_design,Q1_rr859" : "x") && notes.contains(",bat_lag_s,") && notes.contains(",bat_play_ts_ns,123456789") && notes.contains(",bat_session_key," + key));
        T.ok("the bank reloads from the file", r.loadBank().item("ID119_N").cand("HOLDS").support == 1);
        boolean allTok = true; for (String l : h.logLines) if (!l.startsWith("BATTERY_")) allTok = false;
        T.ok("app log key lines: every one starts with BATTERY_ (" + h.logLines.size() + ")", allTok && h.logLines.size() >= 5);
        String kl = String.join("\n", h.logLines);
        T.ok("app log key lines: session start, step start, reading end, step done", kl.contains("BATTERY_SESSION_START s=1") && kl.contains("BATTERY_STEP_START s=1 step=1 design=Q1_rr859") && kl.contains("BATTERY_READ_END s=1 step=1") && kl.contains("BATTERY_STEP_DONE s=1 step=1"));
        T.ok("the gap: reading 2 starts 30 s after reading 1 stopped", h.clock - (1797400000000L + 52000) >= 30000 - 1);
        long firstStart = 1797400000L;
        Map<String, byte[]> pm = BatteryRunner.pullMembers(dir, firstStart);
        T.ok("Full pull members: truth / frames / score of the session, the bank, the run log", pm.size() == 5 && pm.containsKey("battery_truth_" + key + ".csv") && pm.containsKey(BatteryRunner.RUN_FILE));
        T.eq("Full pull members: none for another reading", 0, BatteryRunner.pullMembers(dir, firstStart + 5000).size());

        // the app is killed during reading 2: a new runner resumes at the unfinished step 2
        BatteryRunner r2 = new BatteryRunner(); h.running = false; h.q.clear(); h.clock += 60000; r2.fixNow(h.clock);
        T.eq("open session in the run log", 1, r2.openSession());
        T.eq("progress: 1 of 15 done", "1/15", r2.progress(1)[0] + "/" + r2.progress(1)[1]);
        T.eq("resume", null, r2.resume());
        h.pump(r2, 10);
        T.eq("resume: step 2 runs again (unfinished)", "1.2 Q2_rr845 this", h.started.get(h.started.size() - 1));
        h.read(r2, null); h.pump(r2, 50);
        T.eq("resume: then step 3", "1.3 S1_step20p7 this", h.started.get(h.started.size() - 1));
        String sc2 = text(new File(dir, "battery_score_" + key + ".csv"));
        T.ok("resume: the redone step 2 scored and aligned (no stamps: the wide lag search)", sc2.contains(",1,2,Q2_rr845,_reading,1,1,ok"));
        T.ok("resume: the CAL row only from aligned readings", count(text(new File(dir, BatteryRunner.RUN_FILE)), ",CAL,") == 1);
        T.ok("resume: the lead trim uses the calibration of reading 1 (" + String.format("%.4f", r2.calibration()[0]) + ")", !Double.isNaN(r2.calibration()[0]));
        double s0 = r2.calibration()[0]; r2.cur = EcgDesigns.get("S1_step20p7").copy();
        long off = r2.leadTrim(s0 + 2.0 + 0.3, 1.0);
        T.eq("lead trim: audio 0.3 s late in stream time -> skip 0.3 s (14,400 samples)", 14400L, off);
        T.eq("lead trim: bounded by the silence left", Math.round((0.5 - 0.15) * 48000), r2.leadTrim(s0 + 2.0 + 0.7, 0.5));
        T.eq("lead trim: early audio -> held", -9600L, r2.leadTrim(s0 + 2.0 - 0.2, 1.0));
        r2.stop("test stop");
        T.eq("stop: paused", BatteryRunner.PAUSED, r2.state); T.ok("stop: the running reading ends at its next tick", r2.onTick(1000, h.clock));
        T.ok("stop: the session stays open for Resume", log.length() > 0 && r2.openSession() == 1);
        r2.end("test end"); T.eq("end: idle, nothing open", 0, r2.openSession());

        // rig phone: session 2's bisections are skipped (they need this phone's output)
        File d2 = Files.createTempDirectory("battery_rig").toFile(); Fake h2 = new Fake(d2); BatteryRunner.host = h2;
        BatteryRunner.append(d2, BatteryRunner.RUN_FILE, BatteryRunner.RUN_HEADER, "1,SESSION_START,2,0,,1797500000,rig_phone_wav\n2,STEP_DONE,2,1,H2_sec_broad,1797500010,ok\n3,STEP_DONE,2,2,F4_cvladder,1797500100,ok");
        BatteryRunner r3 = new BatteryRunner(); r3.fixNow(h2.clock);
        T.eq("rig phone: resume session 2", null, r3.resume());
        h2.pump(r3, 100);
        String l2 = text(new File(d2, BatteryRunner.RUN_FILE));
        T.eq("rig phone: the 14 bisections skipped", 14, count(l2, ",STEP_SKIP,2,"));
        T.ok("rig phone: then the session ends", l2.contains(",SESSION_END,2,") && r3.state == BatteryRunner.IDLE && h2.starts == 0);

        // the picker
        HypothesisBank b = HypothesisBank.seeded();
        EcgDesigns.Design p0 = BatteryRunner.pick(b, 0), p2 = BatteryRunner.pick(b, 2);
        T.ok("pick: NRULE first (a design that splits floor / round or the window ends): " + (p0 == null ? null : p0.id), p0 != null && p0.rules[0].equals("NRULE"));
        T.ok("pick: the 3rd in turn is the detector at the bank's split (0.42): " + (p2 == null ? null : p2.id), p2 != null && p2.id.equals("BD_r420"));
        T.ok("pick: N1END places a beat at a class edge", BatteryRunner.pickFor(b, "N1END").params.startsWith("target_ms=30288"));
        T.ok("pick: RES6 picks a result-6 design", BatteryRunner.pickFor(b, "RES6").id.startsWith("B6_"));
        T.ok("wavName", BatteryRunner.wavName(EcgBattery.session(1).steps.get(0), EcgDesigns.get("Q1_rr859")).equals("Bat_S1_01_Q1_rr859.wav"));
        T.eq("rig phone WAVs of session 1: all 15", 15, BatteryRunner.wavSteps(EcgBattery.session(1)).size());
        T.eq("rig phone WAVs of session 2: the 2 fixed ones", 2, BatteryRunner.wavSteps(EcgBattery.session(2)).size());
        T.eq("rig phone WAVs of session 4: none (body readings)", 0, BatteryRunner.wavSteps(EcgBattery.session(4)).size());
        BatteryRunner.host = null; rm(dir); rm(d2);
        System.exit(T.done());
    }

    /** Removes a test's temporary folder. */
    static void rm(File f) { File[] k = f.listFiles(); if (k != null) for (File x : k) rm(x); f.delete(); }
}
