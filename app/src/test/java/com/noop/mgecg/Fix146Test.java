package com.noop.mgecg;

// FILE VERSION 0.146.0 (18 Dec 2026): (FIX146) NEW. The fixes after the two 0.146.0 reviews (REVIEW146-BLE, REVIEW146-TREE) and the real-data smoke test (SMOKE146): each bug / risk
//   item's logic on synthetic data where it is pure (guided scoring on a worker, window jobs standing aside for a guided window test, own-capture hold counting, the hypothesis bank's
//   support rule with the reviewer's reproduction, the shared-start press, the raw capture's pause / resume and 106 after a re-sent 81, the guided pull interval's expiry, A4 over
//   consecutive pulls, the stale capture closer, the R20 cut line, the battery's no-output refusal, the REM periods count, the phone SpO2 only beside the strap's, the record-index
//   restart, A6B's step order, the in-reading probe cap, the decode +-1 edge) and the glue's wiring by source checks (MainActivity, ReadingPull). DELTA: the resume waits for the
//   stored-ECG pull and a shared start (D1), a stale motion closer turns IMU mode off (D2), the event-120 replan keeps job_win_done (N1), non-frame bytes refused (N5). Synthetic data only.

import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public final class Fix146Test {
    private Fix146Test() {}

    static final String SRC = "app/src/main/java/com/noop/mgecg/";
    static final long T0 = 1_796_300_000_000L;

    static String member(String s, String head) { return Spo2GlueTest.member(s, head); }
    static String code(String s) { return NoDeleteGuardTest.codeOf(s); }

    public static void main(String[] a) throws Exception {
        T.suite("Fix146Test");
        String ma = T.text(SRC + "MainActivity.java"), glue = Spo2GlueTest.block(ma, "GLUE");
        boolean H = BuildConfig.COPY_H, A = !BuildConfig.COPY_B && !BuildConfig.COPY_C && !BuildConfig.COPY_H;      // copy H runs no guided test, the battery runs in copy A only

        // ---- 1 (TREE B1 + BLE R6): scoring and the 'SpO2 now' card on the worker; only the state update under the lock
        if (!H) {
            GuidedTest.forget();
            final List<Runnable> q = new ArrayList<>();
            GuidedTest.setWorker(q::add);
            try {
                GuidedSynth.Hooks h = new GuidedSynth.Hooks(T0);
                GuidedTest.start(h, "G4"); h.runTo(T0 + 200_000L, 1000);
                GuidedTest.stop(h, "owner");
                GuidedTest.Run r = GuidedTest.current(h);
                h.runTo(r.endMs + GuidedTest.CLOSE1_MS + 1000L, 1000);
                h.pullEnds(new ArrayList<byte[]>());
                T.ok("1: pass 1 due: the scorer's reads are queued for the worker, nothing read on the caller's thread", q.size() == 1 && r.scored == 0 && r.scoring == 1 && h.framesThread.isEmpty() && h.logCount("GTEST_SCORE") == 0);
                h.runTo(h.now + 5000L, 1000);
                T.eq("1: no second request while pass 1 is on the worker", 1, q.size());
                Thread w = new Thread(q.remove(0), "gtest-score-test"); w.start(); w.join();
                T.ok("1: the worker read the frames and stored the result under the lock", r.scored == 1 && r.scoring == 0 && "gtest-score-test".equals(h.framesThread) && h.logCount("GTEST_SCORE") == 1 && !r.card.isEmpty());
                T.ok("1: the worker set the next alarm (pass 2 at +10 min)", !h.alarms.isEmpty());
                h.runTo(r.endMs + GuidedTest.CLOSE2_MS + 1000L, 5000);
                h.pullEnds(new ArrayList<byte[]>());
                T.eq("1: pass 2 queued", 1, q.size());
                Thread w2 = new Thread(q.remove(0), "gtest-score-test2"); w2.start(); w2.join();
                T.ok("1: pass 2 on the worker ends the test (DONE, GTEST_END once)", GuidedTest.current(h).phase == GuidedTest.DONE && h.logCount("GTEST_END") == 1);
                // a result that comes back after the owner stopped the closing is dropped
                GuidedTest.forget(); q.clear();
                GuidedSynth.Hooks h2 = new GuidedSynth.Hooks(T0);
                GuidedTest.start(h2, "G4"); h2.runTo(T0 + 100_000L, 1000); GuidedTest.stop(h2, "owner");
                GuidedTest.Run r2 = GuidedTest.current(h2);
                h2.runTo(r2.endMs + GuidedTest.CLOSE1_MS + 1000L, 1000); h2.pullEnds(new ArrayList<byte[]>());
                GuidedTest.stop(h2, "again");
                if (!q.isEmpty()) q.remove(0).run();
                T.ok("1: a late worker result after Stop in closing is dropped (no score)", GuidedTest.current(h2).phase == GuidedTest.DONE && h2.logCount("GTEST_SCORE") == 0);
            } finally { GuidedTest.setWorker(null); GuidedTest.forget(); }
        }
        {
            T.ok("1: the host gives the guided tests a worker thread (gtest-score)", glue.contains("GuidedTest.setWorker(java.util.concurrent.Executors.newSingleThreadExecutor(r -> { Thread t = new Thread(r, \"gtest-score\"); t.setDaemon(true); return t; }));"));
            String gt = T.text(SRC + "GuidedTest.java");
            T.ok("1: GuidedTest reads frames / events only inside scoreWork (the worker), the card's compute inside work()", code(member(gt, "    private static void score(final Hooks h,")).contains("work(") && !code(member(gt, "    private static void score(final Hooks h,")).contains("h.framesBetween")
                    && code(member(gt, "    private static void scoreWork(")).contains("h.framesBetween(") && code(member(gt, "    private static void nowCard(final Hooks h, final Run r) {")).contains("work("));
        }

        // ---- 2 (TREE B2 + BLE R4): window jobs stand aside for a guided window test; the scorer counts only the test's own captures
        {
            GuidedTest.Run run = new GuidedTest.Run(); run.id = "A6"; run.phase = GuidedTest.RUNNING;
            T.ok("2: a running A6 / A6B / A6C / A5 is a window test, G4 is not, a closing A6 is not", GuidedTest.windowTestRunning(run) && wt("A6B") && wt("A6C") && wt("A5") && !wt("G4") && !wt("D2"));
            run.phase = GuidedTest.CLOSING; T.ok("2: closing: the app's catches run again", !GuidedTest.windowTestRunning(run));
            T.ok("2: the CATCH_SKIP line names reason=gtest", Spo2Glue.gtestSkipLine(Spo2Glue.J_CATCH, 1797000000L, "A6").startsWith("CATCH_SKIP CATCH window=1797000000 reason=gtest id=A6"));
            String pj = member(glue, "    private void planJobs146(Context c, Spo2Catch.Plan p, long nowS, long nowMs, boolean ev120Only) {"), js = member(glue, "    private void jobStart146(Spo2Glue.Job j) {");
            T.ok("2: planJobs146 plans no window or report job while a guided window test runs", pj.contains("String gt = gtestWindow146(c);") && pj.contains("else if (gt != null) { w = null;") && pj.contains("Spo2Glue.Job e = gt != null ? null :"));
            T.ok("2: jobStart146 skips with reason=gtest", js.contains("if (gt != null) why = \"gtest\";") && js.contains("Spo2Glue.gtestSkipLine(j.kind, j.windowS, gt)"));
            T.ok("2: the catch's WIN probes go through catchProbe146 (skipped for a guided window test)", glue.contains("catchProbe146(\"T-60\", false, j.windowS)") && glue.contains("catchProbe146(\"T+10\", true, j.windowS)")
                    && member(glue, "    private void catchProbe146(").contains("reason=gtest") && !code(member(glue, "    private void timeline146(")).contains("windowProbe146(WindowProbe.WIN"));
            // scorer: A1 catch data in the span but the test's capture refused (no mark) -> not counted; with the mark only its own span counts
            long S = 1_797_000_000L; double w1 = S + 2073, w2 = w1 + 1200;
            List<byte[]> f = new ArrayList<>();
            for (int s = 0; s < 4000; s++) { long ts = S + s; boolean in1 = ts >= w1 && ts < w1 + 30, in2 = ts >= w2 && ts < w2 + 30; f.add(GuidedSynth.r18(s, ts, s < 900 ? 1 : 2, in1 || in2 ? 96 : 0)); }
            f.addAll(GuidedSynth.r20Run(10_000 + 2077, (long) w1 + 4, 90, 0.75));      // an A1 catch at T1 + 4 (90 s)
            f.addAll(GuidedSynth.r20Run(10_000 + 3277, (long) w2 + 4, 90, 0.75));      // and at T2 + 4
            GuidedTest.Run noCap = run("A6", w2 + 700, "LIE", S, "SLEEP_ENTRY", S + 900, "WINDOW_T", w1);
            TestScore.Score s0 = TestScore.score(GuidedTests.A6, noCap, f, new ArrayList<TestScore.Ev>(), 2);
            T.ok("2: the test's captures refused (no CAPTURE_ marks): the A1 catch's 90 s are not credited", has(s0, "catch 1 did not run") && has(s0, "catch 2 did not run") && !has(s0, "held red / infrared for 90 s") && !s0.headline.contains("held 90"));
            GuidedTest.Run own = run("A6", w2 + 700, "LIE", S, "SLEEP_ENTRY", S + 900, "WINDOW_T", w1, "CAPTURE_OPTICAL_120000", w1 + 5, "CAPTURE_OPTICAL_600000", w2 + 5);
            List<byte[]> f2 = new ArrayList<>(f.subList(0, 4000));
            f2.addAll(GuidedSynth.r20Run(20_000, (long) w1 + 5, 100, 0.75));      // the test's catch 1 (120 s asked, 100 s stored)
            f2.addAll(GuidedSynth.r20Run(30_000, (long) w1 + 300, 50, 0.75));      // red / infrared of something else later in the window-1 span: outside the test's capture
            f2.addAll(GuidedSynth.r20Run(40_000, (long) w2 + 5, 420, 0.75));      // the test's catch 2 (600 s asked, 420 s held)
            TestScore.Score s1 = TestScore.score(GuidedTests.A6, own, f2, new ArrayList<TestScore.Ev>(), 2);
            T.ok("2: holds only inside the test's own capture spans (catch 1: 100 s of the 150 s in the window span; catch 2: 420 s)", has(s1, "catch 1: 100 s of red / infrared held (pass at 60 s or more: PASS)") && has(s1, "catch 2 held red / infrared for 420 s"));
            T.ok("2: the phone value only beside the strap's on the same seconds", has(s1, "beside the strap's 96 % on the same") && s1.headline.contains("beside strap 96 %"));
        }

        // ---- 3 (TREE B3): see HypothesisBankTest (the reviewer's reproduction); here the battery's sheet text still holds
        {
            HypothesisBank b = HypothesisBank.seeded();
            b.test("r1", "NRULE", c -> 35, 35); b.test("r2", "NRULE", c -> c.tag(0).equals("floor") ? 35 : 36, 36); b.test("r3", "NRULE", c -> c.tag(2).equals("W30289") ? 30 : 37, 30);
            T.ok("3: the reviewer's reproduction (RtHb): NRULE stays OPEN after the single step reading (" + b.item("NRULE").state() + ")", !b.item("NRULE").settled() && b.item("NRULE").state().contains("1 reading agrees, 2 needed"));
            HypothesisBank rb = HypothesisBank.replay(b.drain());
            T.ok("3: and after replay from battery_bank.csv", !rb.item("NRULE").settled() && rb.item("NRULE").alive().size() == 1);
        }

        // ---- 4 (BLE B1): the shared-start press is a lead start; no capture starts during the countdown
        {
            long now = 1_797_000_000_000L;
            LeadRun.fired(now);
            T.ok("4: firedWithin: 0 .. 5 s after the fire, not before, not after", LeadRun.firedWithin(now, 5000L) && LeadRun.firedWithin(now + 4999L, 5000L) && !LeadRun.firedWithin(now + 5000L, 5000L) && !LeadRun.firedWithin(now - 1L, 5000L));
            T.eq("4: at the click (LeadRun.fired just ran, begin() not yet): a running catch with 60 s left -> START_HELD, never WAIT", Spo2Glue.START_HELD, Spo2Glue.readingAction(60000L, LeadRun.active() || LeadRun.armPending(now) || LeadRun.firedWithin(now + 20L, 5000L)));
            T.eq("4: a free reading still waits for a short capture", Spo2Glue.WAIT, Spo2Glue.readingAction(60000L, false));
            LeadRun.fired(0L);
            String rw = member(glue, "    private boolean readingWaits146() {"), bw = member(glue, "    private String busyWhy146(boolean skipCap, boolean skipWindowProbe) {");
            T.ok("4: readingWaits146 counts LeadRun.firedWithin(now, 5000) as the shared start", rw.contains("boolean lead = LeadRun.active() || LeadRun.armPending(now) || LeadRun.firedWithin(now, 5000L);") && rw.contains("Spo2Glue.readingAction(left, lead)"));
            T.ok("4: busyWhy146 refuses while a shared start is armed (LeadRun.armPending or a TRI-GO armed), before the pull / capture checks", bw.contains("if (LeadRun.armPending(now) || triArmedNow()) return \"a shared start is armed\";")
                    && bw.indexOf("triArmedNow()") < bw.indexOf("capRunning(now)") && member(glue, "    private String capStart(").contains("busyWhy146(false, true)"));
        }

        // ---- 5 (BLE R1): 106 again after a re-sent 81 the strap took
        {
            T.ok("5: imuAfter81: resend / reconnect with result 1 only (start and resume send their own 106)", Spo2Glue.imuAfter81("resend", 1) && Spo2Glue.imuAfter81("reconnect", 1) && !Spo2Glue.imuAfter81("resend", 0) && !Spo2Glue.imuAfter81("start", 1) && !Spo2Glue.imuAfter81("resume", 1) && !Spo2Glue.imuAfter81("", 1));
            String r81 = member(glue, "    private void on81Reply146(long[] r) {");
            T.ok("5: the raw capture's reply branch sends 106 [01 01] labelled 600 ms later when imuAfter81 (not while paused)", r81.contains("if (Spo2Glue.imuAfter81(w81, r[0]) && !rawPaused146) mainH.postDelayed(") && r81.contains("sendPuffinPayload(106, new byte[] { 1, 1 }, \"TOGGLE_IMU_MODE_ON \" + RawCapture.LABEL + ")
                    && r81.contains("}, 600);") && member(glue, "    void rawCap81(String why) {").contains("last81Why146 = why;"));
        }

        // ---- 6 (BLE R2): a reading pauses the raw capture and resumes it after
        {
            T.ok("6: pause only a running capture not yet paused", Spo2Glue.pauseForReading(true, false) && !Spo2Glue.pauseForReading(true, true) && !Spo2Glue.pauseForReading(false, false));
            long n = 1_000_000L;
            T.eq("6: wait while the reading runs", Spo2Glue.RESUME_WAIT, Spo2Glue.resumeAction(true, true, 0L, n, true));
            T.eq("6: wait 10 s after its end (its stop pair goes out)", Spo2Glue.RESUME_WAIT, Spo2Glue.resumeAction(true, false, n - 9000L, n, true));
            T.eq("6: then resume while the planned end is ahead", Spo2Glue.RESUME_NOW, Spo2Glue.resumeAction(true, false, n - 10000L, n, true));
            T.eq("6: the planned end passed: drop (the stop pair follows)", Spo2Glue.RESUME_DROP, Spo2Glue.resumeAction(true, false, n - 20000L, n, false));
            String pf = member(glue, "    private void rawPauseForReading146() {"), rs = member(glue, "    private void rawResumeStep146() {");
            T.ok("6: the pause sends the capture's own 82 [01], labelled, logs CAPTURE_PAUSED_FOR_READING and stops the re-sends", pf.contains("sendPuffinPayload(82, new byte[] { 1 }, \"STOP_RAW_DATA \" + RawCapture.LABEL + \" (paused for a reading)\");") && pf.contains("CAPTURE_PAUSED_FOR_READING") && pf.contains("rawResendStop146();"));
            T.ok("6: the resume sends the revision-2 chain and 106, logs CAPTURE_RESUMED", rs.contains("rawCap81(\"resume\");") && rs.contains("CAPTURE_RESUMED") && rs.contains("sendPuffinPayload(106, new byte[] { 1, 1 }"));
            T.ok("6: right before the reading starts in onEcgStartStopTapped (after the wait guard)", ma.indexOf("if (!ecgSessionRunning && readingWaits146()) return;") < ma.indexOf("if (!ecgSessionRunning) rawPauseForReading146();") && ma.indexOf("if (!ecgSessionRunning) rawPauseForReading146();") < ma.indexOf("            startEcgScreenSession();\n        } else {"));
            T.ok("6: while paused the capture's hold lets the reading's 81 / 82 / 106 through, and no capture 81 goes", ma.contains("if (RawCapture.holds(cmd, name, RawCapture.running(this, System.currentTimeMillis()) && !rawPaused146)) {") && member(glue, "    void rawCap81(String why) {").contains("if (rawPaused146 && !\"resume\".equals(why)) return;")
                    && member(glue, "    private void rawCapResendAfterReply146(int result, long ms) {").contains("if (rawPaused146) return;"));
        }

        // ---- 7 (BLE R3 + TREE R1): the guided pull interval expires
        {
            long now = 1_797_000_000_000L;
            T.eq("7: in force while the run is active and before its expiry", -1, Spo2Glue.pullEvery(-1, now + 1000L, now, true));
            T.eq("7: past its expiry: the normal plan", 0, Spo2Glue.pullEvery(-1, now - 1L, now, true));
            T.eq("7: no active run: the normal plan", 0, Spo2Glue.pullEvery(-1, now + 1000L, now, false));
            T.eq("7: no expiry stored (an old value): the normal plan", 0, Spo2Glue.pullEvery(3, 0L, now, true));
            GuidedTest.Run r = new GuidedTest.Run(); r.id = "A6"; r.startMs = now;
            T.eq("7: A6's expiry = start + 70 min + its 50-min SLEEP wait + the +10 min pull + 30 min", now + (70 + 50 + 10 + 30) * 60_000L, GuidedTest.pullEveryUntilMs(r));
            r.id = "A5"; T.eq("7: A5: 120 min + 4 h wait + 10 + 30 min", now + (120 + 240 + 10 + 30) * 60_000L, GuidedTest.pullEveryUntilMs(r));
            T.ok("7: pullDueMs146 clears an expired / orphaned interval; setPullEveryMin stores the expiry; process start clears it with no active run", member(glue, "    private long pullDueMs146() {").contains("clearPullEvery146(this, \"expired or no guided run active\")")
                    && member(glue, "        @Override public void setPullEveryMin(int n) {").contains("GuidedTest.pullEveryUntilMs(GuidedTest.current(this))") && member(glue, "    private void glueInit146() {").contains("clearPullEvery146(app, \"process start"));
            GuidedTest.Run d = GuidedTest.decode("id=G4\nL=1;2;3;4;5;6;7;8;9;10;99999;12;0;0;0;-1;-1;\nI=1;0;-1;0;0;0;0;0;0;1;0;\nE=x;5;\nM=A|1.0|zz\nM=B|2.0|3\n");
            T.ok("7: decode re-arms the alarm after a restart (alarmMs 0) and skips corrupt E / M fields instead of dropping the run", d != null && d.alarmMs == 0L && d.everyNext.length == 1 && d.marks.size() == 1 && d.marks.get(0).text.equals("B"));
        }

        // ---- 8 (BLE R5): A4 over consecutive pulls
        {
            long send = 1_797_000_000L;
            List<byte[]> p1 = new ArrayList<>(), p2 = new ArrayList<>();
            for (int i = 0; i < 30; i++) p1.add(GuidedSynth.r20(500 + i, send + 2 + i, 50, 10, 0.1, 20, 0.4, 1.2, 0, 8, 0));
            for (int i = 30; i < 60; i++) p2.add(GuidedSynth.r20(500 + i, send + 2 + i, 50, 10, 0.1, 20, 0.4, 1.2, 0, 8, 0));
            p2.add(GuidedSynth.r20(500 + 29, send + 31, 50, 10, 0.1, 20, 0.4, 1.2, 0, 8, 0));      // one record pulled twice
            p2.add(GuidedSynth.r20(900, send + 200, 50, 10, 0.1, 20, 0.4, 1.2, 0, 8, 0));      // outside [send, send + 70]
            String acc = Spo2Glue.a4Accumulate("", p1, send);
            T.ok("8: one pull holds 30 (under 40, as the reviewer's split)", Spo2Glue.a4Distinct(acc) == 30 && Spo2Catch.a4Count(p1, send) == 30);
            acc = Spo2Glue.a4Accumulate(acc, p2, send);
            T.eq("8: the next pull adds its 30 (a record pulled twice counted once, one outside the span not): 60 >= 40", 60, Spo2Glue.a4Distinct(acc));
            List<byte[]> r18 = new ArrayList<>(); r18.add(GuidedSynth.r18(1, send + 129, 0, 0));
            T.ok("8: decided once the pulled records pass send + 130", !Spo2Glue.a4Covered(r18, send) && Spo2Glue.a4Covered(Arrays.asList(GuidedSynth.r18(2, send + 130, 0, 0)), send));
            String a4 = member(glue, "    private void a4Score146(Context c, java.util.List<byte[]> snap, long nowMs) {");
            T.ok("8: a4Score146 judges the accumulated count (prefs a4_idx), a new A4 clears it", a4.contains("Spo2Glue.a4Accumulate(sp.getString(\"a4_idx\", \"\"), snap, send)") && a4.contains("best = Spo2Glue.a4Distinct(acc)") && member(glue, "    private void a4Start146(int ms) {").contains(".putString(\"a4_idx\", \"\")"));
        }

        // ---- 9 (BLE R7): a late closer never re-arms the holds
        {
            T.ok("9: closerStale: at or past the hold end (or no capture)", Spo2Glue.closerStale(1000L, 1000L) && Spo2Glue.closerStale(5000L, 1000L) && !Spo2Glue.closerStale(999L, 1000L) && Spo2Glue.closerStale(5L, 0L));
            String cc = member(glue, "    private void capClose(String why) {");
            T.ok("9: capClose checks the capture number and the time first (CAPTURE_CLOSE_STALE, capClear, nothing sent), before the in-reading hold extension", cc.indexOf("Spo2Glue.closerStale(now, capUntilMs)") > 0 && cc.indexOf("capCloseFor146 != capSeq146") > 0
                    && cc.indexOf("CAPTURE_CLOSE_STALE") < cc.indexOf("if (ecgSessionRunning) { capUntilMs = Math.max(capUntilMs, now + 20000L);") && cc.indexOf("CAPTURE_CLOSE_STALE") < cc.indexOf("if (cap108 && !\"user\".equals(why))"));
        }

        // ---- 10 (BLE R8): event 120 / WRIST_ON replans the report job only
        {
            String re = member(glue, "    private void replanEv120_146() {");
            T.ok("10: replanEv120 keeps the window job (ev120Only) and recomputes a missing / stale plan from the newest stored records", re.contains("planJobs146(c, p, nowS, nowMs, true);") && re.contains("if (p == null || nowS + 30L - p.now > PLAN_STALE_S146) {") && re.contains("Spo2Catch.plan(planFrames146(c, null, nowS, true), nowS + 30L)"));
            String pj = member(glue, "    private void planJobs146(Context c, Spo2Catch.Plan p, long nowS, long nowMs, boolean ev120Only) {");
            T.ok("10: ev120Only takes the stored window job as it is; a dispatched window is not planned again", pj.contains("if (ev120Only) {\n            w = Spo2Glue.Job.decode(sp.getString(\"job_win\", \"\"));") && pj.contains("sp.getLong(\"job_win_done\", -1L)") && glue.contains(".putLong(\"job_win_done\", w.windowS)"));
        }

        // ---- 11 (BLE R9): READING_R20_CUT
        {
            T.eq("11: a catch with 60 s left cuts a 330-s reading's R20 at +61 s", 61L, Spo2Glue.r20CutAtS(0L, 60400L, 330000L));
            T.eq("11: a timer that ends after the reading: no cut", -1L, Spo2Glue.r20CutAtS(0L, 400000L, 330000L));
            T.eq("11: a timer already over: no cut", -1L, Spo2Glue.r20CutAtS(5000L, 4000L, 330000L));
            String l = Spo2Glue.r20CutLine("[SPO2 CATCH]", 61, 330, 1797000000.4);
            T.ok("11: the line names the times (" + l + ")", l.startsWith("READING_R20_CUT capture=[SPO2_CATCH] timer_end_s=+61 reading_s=330 reading_start_strap_s=1797000000 timer_end_strap_s=1797000061") && SummaryExport.isLinkLine("x\t1\t" + l));
            T.ok("11: logged in the START_HELD branch", member(glue, "    private boolean readingWaits146() {").contains("if (cut > 0L) logRaw(Spo2Glue.r20CutLine(capLabel, cut, rdMs / 1000L, strapNowS(this)));"));
        }

        // ---- 12 (TREE R2): 'this phone plays' with no output refuses, offers the rig phone
        if (A) {
            File dir = Files.createTempDirectory("fix146bat").toFile();
            try {
                BatteryRunnerTest.Fake h = new BatteryRunnerTest.Fake(dir); h.audio = false;
                BatteryRunner.setHost(h);
                BatteryRunner r = new BatteryRunner(); r.fixNow(h.clock);
                T.eq("12: start with this phone and no output: refused with NO_AUDIO", BatteryRunner.NO_AUDIO, r.start(1, true));
                T.eq("12: nothing started, no run row", 0, h.starts);
                T.ok("12: the rig-phone mode starts", r.start(1, false) == null);
                r.end("test");
                h.audio = true; T.ok("12: with the output connected this phone starts", r.start(1, true) == null);
                h.audio = false; h.pump(r, 50);
                T.ok("12: the output gone before an audio step: the session pauses (no silent reading)", r.state == BatteryRunner.PAUSED && r.why.contains("no wired or USB-C audio output") && h.lastCue.contains("Battery paused"));
                T.eq("12: resume with this phone and still no output: refused", BatteryRunner.NO_AUDIO, r.resume());
                T.ok("12: resume with the rig phone (the sheet's offer)", r.resume(true) == null && !r.thisPhone && BatteryRunner.replay(Files.readAllLines(new File(dir, BatteryRunner.RUN_FILE).toPath())).thisPhone == false);
                r.end("test");
            } finally { BatteryRunner.setHost(null); File[] l = dir.listFiles(); if (l != null) for (File x : l) Files.deleteIfExists(x.toPath()); Files.deleteIfExists(dir.toPath()); }
        }
        {
            String bs = T.text(SRC + "BatterySheet.java");
            T.ok("12: the sheet offers the rig phone on NO_AUDIO", bs.contains("if (BatteryRunner.NO_AUDIO.equals(why)) { noAudio(d[0], s.number, resume); return; }") && bs.contains("\"Switch to the rig phone\"") && bs.contains("BatteryRunner.get().resume(true)"));
            T.ok("12: the host answers from the phone's audio outputs", glue.contains("@Override public boolean audioOut() { return SimLabSheet.wiredOut(app); }"));
        }

        // ---- 13 (TREE R3): battery files once in the Full pull
        {
            String rp = T.text(SRC + "ReadingPull.java"), rc = Build146Test.codeLines(rp);
            T.ok("13: no date-window battery files (TestFiles.pullMembers not called), the session's own files once (BatteryRunner.pullMembers), one manifest line, the README line once", !rc.contains("TestFiles.pullMembers(") && Spo2GlueTest.count(rc, "BatteryRunner.pullMembers(") == 1
                    && Spo2GlueTest.count(rc, "TestFiles.PULL_README") == 1 && Spo2GlueTest.count(rc, "of the ECG test battery") == 1);
        }

        // ---- 14 (TREE R4): REM periods = the 15-min-merged count
        {
            long b = 1_797_000_000L, e = b + 8 * 3600L;
            List<SleepStager.Segment> sg = new ArrayList<>(Arrays.asList(seg(b, b + 3600, "light"), seg(b + 3600, b + 3700, "rem"), seg(b + 3700, b + 4300, "light"), seg(b + 4300, b + 4900, "rem"),
                    seg(b + 4900, b + 5800, "light"), seg(b + 5800, b + 6400, "rem"), seg(b + 6400, b + 7300, "deep"), seg(b + 7300, b + 7310, "rem"), seg(b + 7310, e, "light")));
            T.eq("14: gaps 10 min (merged), 15 min (new), 15 min (new); a 10-s REM bout counts: 3 periods", 3, SleepArch.remPeriods(sg, b, e));
            T.eq("14: the old rule (stretches of 3 min or more) would say 2 here", 2, SleepArch.of(sg, b, e).remEpisodes);
            T.eq("14: clipped to [bed, end]", 1, SleepArch.remPeriods(sg, b, b + 5000));
            T.eq("14: no stages", 0, SleepArch.remPeriods(null, b, e));
            T.ok("14: the row shows the merged count", T.text(SRC + "SleepArch.java").contains("r.add(new String[] { \"REM periods\", String.valueOf(remPeriods(d.stages, bed, end)) });"));
        }

        // ---- NIT: A7 phone % only beside the strap's on the same seconds
        {
            TreeMap<Long, Integer> ph = new TreeMap<>(); for (long t = 100; t < 130; t++) ph.put(t, 95);
            String none = HealthActivity.phoneSpo2Text(ph, new HashMap<Long, Integer>());
            T.ok("NIT A7: no strap value on those seconds: no phone value in the line (" + none + ")", none != null && !none.contains("95") && none.contains("is not shown"));
            Map<Long, Integer> st = new HashMap<>(); st.put(110L, 96); st.put(111L, 96); st.put(112L, 3);
            String both = HealthActivity.phoneSpo2Text(ph, st);
            T.ok("NIT A7: the phone's median over the 2 shared seconds, beside the strap's", both.contains("Phone SpO2 95 % over 2 seconds") && both.contains("on the same 2 seconds: 96 %"));
            Spo2Calc.Result res = new Spo2Calc.Result(); Spo2Calc.Sec x = new Spo2Calc.Sec(); x.ts = 1; x.pct = 97; res.secs.add(x); res.median = 97;
            String c0 = Spo2Calc.card(96, res, new Spo2Calc.Agree());
            T.ok("NIT A7: the card without shared seconds shows no phone value (" + c0 + ")", !c0.contains("97 %") && c0.contains("estimate not shown") && c0.contains(Spo2Calc.LABEL));
        }
        // ---- NIT: no unmeasured cause in Spo2Night's text
        {
            String sn = Build146Test.codeLines(T.text(SRC + "Spo2Night.java"));
            T.ok("NIT Spo2Night: no 'blood flow' / 'common cause' / 'poor contact' in its texts", !sn.contains("blood flow") && !sn.contains("common cause") && !sn.contains("poor contact") && sn.contains("the cause is not known"));
        }
        // ---- NIT: record-index restart (strap reboot)
        {
            long ts0 = 1_797_000_000L; List<byte[]> fr = new ArrayList<>();
            for (int i = 0; i < 5000; i++) fr.add(GuidedSynth.r18(20_000 + i, ts0 + i, 2, 0));      // the old index run (SLEEP)
            long rb = ts0 + 9000;      // reboot, then a new index run from 0: WAKE, STILL, SLEEP entry
            for (int i = 0; i < 4000; i++) fr.add(GuidedSynth.r18(i, rb + i, i < 600 ? 0 : i < 1500 ? 1 : 2, 0));
            Spo2Catch.Plan p = Spo2Catch.plan(fr, rb + 4000 + 30);
            T.ok("NIT N7: after a reboot the plan reads the new index run (" + Spo2Catch.line(p) + ")", p.ok && p.idxRestart && p.entryTs == rb + 1500 && p.lastTs == rb + 3999 && Spo2Catch.line(p).contains("idx_restart=1"));
            T.eq("NIT N7: newestState reads the new run", 2, Spo2Glue.newestState(fr));
            List<byte[]> fr2 = new ArrayList<>(); for (int i = 0; i < 400; i++) fr2.add(GuidedSynth.r18(30 + i, ts0 + i, 2, 0));
            for (int i = 0; i < 400; i++) fr2.add(GuidedSynth.r18(30 + i, ts0 + i, 2, 0));
            int[] runs = new int[1]; T.ok("NIT N7: one run (duplicates): every record once", Spo2Catch.currentRun(fr2, -1L, runs).size() == 400 && runs[0] == 1);
            List<byte[]> cs = new ArrayList<>(); for (int i = 0; i < 1000; i++) cs.add(GuidedSynth.r18(100 + i, ts0 + 7200 + i, 1, 0));      // strap clock 2 h fast
            for (int i = 1000; i < 2000; i++) cs.add(GuidedSynth.r18(100 + i, ts0 + i, 1, 0));      // then set right (the time jumps back)
            List<byte[]> cur = Spo2Catch.currentRun(cs, ts0 + 2100, runs);
            T.ok("NIT N7: a strap clock set back: the run after the set (the other lies in the future)", runs[0] == 2 && cur.size() == 1000 && Spo2Catch.u32(cur.get(0), 11) == 1100);
            GuidedTest.Run gr = new GuidedTest.Run(); GuidedTest.track(gr, fr.subList(0, 5000)); GuidedTest.track(gr, fr.subList(5000, 9000));
            T.ok("NIT N7: the guided test's tracking starts again after the restart (entry in the new run)", gr.entryS == rb + 1500 && gr.lastIdx == 3999);
        }
        // ---- NIT: one wake lock per request kind
        T.ok("NIT N1: catch alarm and guided tick hold their own wake locks", glue.contains("gtest ? \"mgecg:gtest\" : \"mgecg:spo2catch\"") && glue.contains("wakeFor146(app, 60000L, true);") && glue.contains("wakeFor146(app, 220000L);"));

        // ---- DELTA (REVIEW146-DELTA): D1 / D2 / N1 / N5
        {
            String rs = member(glue, "    private void rawResumeStep146() {");
            T.ok("DELTA D1: the resume also waits for a pull (the reading's stored-ECG pull at stop + 3 s) and a shared-start countdown", rs.contains("boolean reading = ecgSessionRunning || readingWaitUntilMs > 0L || pullAckActive || LeadRun.armPending(now) || triArmedNow();"));
            long n = 1_000_000L;
            T.eq("DELTA D1: while the stored-ECG pull runs: wait (the 10 s count from its end)", Spo2Glue.RESUME_WAIT, Spo2Glue.resumeAction(true, true, 0L, n, true));
            T.ok("DELTA D2: staleImuOff only for a motion capture, linked, not in a reading", Spo2Glue.staleImuOff(true, false, true) && !Spo2Glue.staleImuOff(false, false, true) && !Spo2Glue.staleImuOff(true, true, true) && !Spo2Glue.staleImuOff(true, false, false));
            String cc = member(glue, "    private void capClose(String why) {");
            int st = cc.indexOf("CAPTURE_CLOSE_STALE"), off = cc.indexOf("if (imuOff) sendPuffinPayload(106, new byte[] { 1, 0 }, \"TOGGLE_IMU_MODE_OFF \" + label);"), clr = cc.indexOf("capClear(); return;", st);
            T.ok("DELTA D2: the stale branch sends 106 [01 00] (labelled) before capClear, no 82, no hold extension", st > 0 && off > st && clr > off && cc.substring(st, clr).indexOf("sendPuffinPayload(82") < 0 && cc.indexOf("Spo2Glue.staleImuOff(capMotion, ecgSessionRunning, linked146())") > 0);
            String pj = member(glue, "    private void planJobs146(Context c, Spo2Catch.Plan p, long nowS, long nowMs, boolean ev120Only) {");
            int eo = pj.indexOf("if (ev120Only) {"), el = pj.indexOf("else if (gt != null)");
            T.ok("DELTA N1: the event-120 replan drops a stored window job already dispatched (job_win_done)", eo > 0 && el > eo && pj.substring(eo, el).contains("sp.getLong(\"job_win_done\", -1L)"));
            T.ok("DELTA N5: non-frame bytes refused, an AA 01 command frame passes", !SendGate.allowsFrame(new byte[] { 1, 2, 3 }, true) && SendGate.allowsFrame(Protocol.clientHello(), false));
            String[] ls = ma.split("\n", -1); int sites = 0, built = 0;
            for (int i = 0; i < ls.length; i++) if (NoDeleteGuardTest.code(ls[i]).contains("cmdWrite.setValue(")) {
                sites++; boolean b = false;
                for (int k = i; k >= Math.max(0, i - 80) && !b; k--) { String x = ls[k]; if (x.contains("Protocol.clientHello()") || x.contains("Protocol.puffinFrame(") || x.contains("Protocol.labradorBytes(") || (x.contains("buildManualFrame(") && !x.contains("private byte[]")) || x.matches("\\s*Protocol\\.labrador\\(.*") || x.contains("= Protocol.labrador(")) b = true; if (x.contains("enqueue(")) break; }
                if (b) built++;
            }
            T.ok("DELTA N5: all 17 writers build their frame with an AA 01 builder (hello / puffinFrame / labradorBytes / labrador / buildManualFrame: 16 B or more)", sites == 17 && built == 17);
        }

        // ---- SMOKE146
        {
            for (GuidedTest.Def d : GuidedTests.ALL) {
                boolean ok = true; int[] last = new int[4]; Arrays.fill(last, Integer.MIN_VALUE);
                for (GuidedTest.Step s : d.steps) { if (s.anchor == GuidedTest.AT_PREV) continue; if (s.atS < last[s.anchor]) ok = false; last[s.anchor] = s.atS; if (s.action == GuidedTest.WAIT_STATE || s.action == GuidedTest.WAIT_WINDOW) Arrays.fill(last, Integer.MIN_VALUE); }
                T.ok("SMOKE S9: " + d.id + ": steps of one anchor in time order (none is skipped as late)", ok);
            }
            if (!H) {
            GuidedTest.forget();
            GuidedSynth.Hooks h = new GuidedSynth.Hooks(T0); h.strapMinusPhoneS = 1000.0;
            final long S0 = T0 / 1000 + 1000; final int E = 1000;
            GuidedTestTest.Nap nap = new GuidedTestTest.Nap(S0, E);
            GuidedTest.start(h, "A6B");
            h.runTo(T0 + 780_000L, 1000); h.pullEnds(nap.upTo(780, true));
            h.runTo(T0 + 1_140_000L, 1000); h.pullEnds(nap.upTo(1140, false));
            h.runTo(T0 + 1_625_000L, 1000); h.pullEnds(nap.upTo(1625, false));
            h.runTo(T0 + (E + 1280) * 1000L, 1000); h.pullEnds(nap.upTo(E + 1280, false));
            h.runTo(T0 + (E + 2420) * 1000L, 1000);
            long at600 = -1; for (long[] c : h.captures) if (c[2] == 600_000L) at600 = c[0];
            boolean missed = false; for (String l : h.log) if (l.startsWith("GTEST_STEP id=A6B") && l.contains("MISSED")) missed = true;
            T.ok("SMOKE S9: A6B reaches its 600-s capture at T2 + 5, no step MISSED (" + h.captures.size() + " captures)", at600 > 0 && Math.abs((at600 / 1000.0 + 1000.0) - (S0 + E + 1173 + 1205)) <= 1.0 && !missed);
            T.ok("SMOKE S9: A6B: palm up before it, palm down after it", h.cues.toString().contains("turn your palm UP") && h.cues.toString().contains("palm back down") && h.cues.indexOf("Slowly turn your palm back down.") > 0);
            GuidedTest.forget();
            }
            T.eq("SMOKE S8: in-reading probe cap 880 steps (about 182 KB)", 880, InReadingProbe.MAX_STEPS);
            T.ok("SMOKE S8: the cap writes an INREAD_CAP key line", T.text(SRC + "InReadingProbe.java").contains("k.line(\"INREAD_CAP steps=\"") && SummaryExport.isLinkLine("x\t1\tINREAD_CAP steps=880"));
            T.eq("SMOKE S1: 18 catches a night", 18, Spo2Catch.MAX_PER_NIGHT);
            T.ok("SMOKE S1: the default catch mode is 0 (T + 4 only)", glue.contains("int mode = sp.getInt(\"mode\", 0);") && !glue.contains("getInt(\"mode\", 1)"));
        }
        System.exit(T.done());
    }

    static boolean wt(String id) { GuidedTest.Run r = new GuidedTest.Run(); r.id = id; r.phase = GuidedTest.RUNNING; return GuidedTest.windowTestRunning(r); }
    static SleepStager.Segment seg(long a, long b, String st) { return SleepArchTest.seg(a, b, st); }
    static boolean has(TestScore.Score s, String p) { for (String o : s.observed) if (o.contains(p)) return true; return false; }
    /** A run with marks (name, strap s pairs) and an end time. */
    static GuidedTest.Run run(String id, double endS, Object... kv) {
        GuidedTest.Run r = new GuidedTest.Run(); r.id = id; r.offS = 0; r.endMs = Math.round(endS * 1000); r.phase = GuidedTest.CLOSING;
        for (int i = 0; i + 1 < kv.length; i += 2) { double t = ((Number) kv[i + 1]).doubleValue(); r.marks.add(new GuidedTest.Mark((String) kv[i], t, Math.round(t * 1000))); }
        return r;
    }
}
