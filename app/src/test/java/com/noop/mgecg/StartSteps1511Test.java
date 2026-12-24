package com.noop.mgecg;

// FILE VERSION 0.151.1 (23 Dec 2026): (STARTRACE) NEW. A STOP soon after START is never followed by the start's late steps, and an old stop never switches a new start off. The REAL method bodies are taken out of
// MainActivity.java, once as they are and once with the 0.151.1 lines out (= 0.151.0), compiled into a small stand-in class with a recording send() and a fake clock (Rig below) and run: a normal start and
// a normal stop send the same commands at the same times in both; the race shows in the old text and not in the new one.

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class StartSteps1511Test {
    private StartSteps1511Test() {}

    static final String MA = "app/src/main/java/com/noop/mgecg/MainActivity.java";
    /** The methods taken word for word. */
    static final String[] TAKEN = { "private void runRealSequenceWithAbortHistorical()", "private void imuTestStop()", "private void stopEcgBecauseScreenClosed()", "private void stopEcgScreenSession()",
            "private void startEcgScreenSession()", "private void onEcgStartStopTapped()", "private void onStrapEcgSessionStopEvent(long ts)", "private void maybeSendEcgRestart()",
            "private void cleanupLeftoverEcgSessionIfGuarded()", "private void scheduleStoredEcgPull()", "private void stopRealEcg()", "private void pullWatchdog(long now, boolean userAsked)" };

    static final String RIG = "package com.noop.mgecg;\nimport java.util.*;\npublic class Rig@ {\n"
            // the fake clock and the message queue: due time, then the order of posting (as android.os.Handler)
            + "  static long clock; static class System { static long currentTimeMillis() { return clock; } }\n"
            + "  static class H { List<Object[]> q = new ArrayList<>(); long n; void postDelayed(Runnable r, long ms) { q.add(new Object[] { clock + ms, n++, r }); } void post(Runnable r) { postDelayed(r, 0); }\n"
            + "    void removeCallbacks(Runnable r) { q.removeIf(e -> e[2] == r); }\n"
            + "    void until(long t) { while (true) { Object[] b = null; for (Object[] e : q) if ((Long) e[0] <= t && (b == null || (Long) e[0] < (Long) b[0] || ((Long) e[0]).equals(b[0]) && (Long) e[1] < (Long) b[1])) b = e; if (b == null) break; q.remove(b); clock = Math.max(clock, (Long) b[0]); ((Runnable) b[2]).run(); } clock = t; } }\n"
            + "  H mainH = new H(), ui = new H(), ecgUiHandler = ui;\n"
            + "  static class V { String t = \"\"; void setText(Object s) { t = String.valueOf(s); } void setTextColor(int c) { } void setBackgroundColor(int c) { } void reset() { } int getTotalSamplesReceived() { return 0; } void sendStop() { } }\n"
            + "  V ecgStatusText = new V(), ecgStartStopButton = new V(), ecgHrText = new V(), ecgElapsedText = new V(), ecgWaveformView = new V(), ecgStoredResultText = null, ecgStrapVerdictText = null, ecgRhythmResultText = new V();\n"
            + "  static class SharedPreferences { Map<String, Object> m = new HashMap<>(); int getInt(String k, int d) { Object o = m.get(k); return o == null ? d : (Integer) o; } boolean getBoolean(String k, boolean d) { Object o = m.get(k); return o == null ? d : (Boolean) o; }\n"
            + "    SharedPreferences edit() { return this; } SharedPreferences putBoolean(String k, boolean v) { m.put(k, v); return this; } void apply() { } }\n"
            + "  SharedPreferences prefs = new SharedPreferences(); static final int MODE_PRIVATE = 0; SharedPreferences getSharedPreferences(String n, int m) { return prefs; }\n"
            + "  static class Build { static class VERSION { static final int SDK_INT = 30; } }\n"
            + "  static class BluetoothGatt { static final int CONNECTION_PRIORITY_HIGH = 1, CONNECTION_PRIORITY_BALANCED = 0; Rig@ r; void requestConnectionPriority(int p) { r.rec(\"PRIORITY \" + p); } }\n"
            + "  static class QuietPhone { static String begin(Object a, Object b) { return \"\"; } static String end(Object a) { return \"\"; } static boolean imuWanted(SharedPreferences p) { return p.getBoolean(\"imu\", true); } }\n"
            + "  static class LiveMotion { static int f; static void reset() { f = 0; } static int frames() { return f; } }\n"
            + "  static class RingGuard { static void reset(long t) { } }\n"
            + "  static class FrameMonitor { static boolean imuCapture; static void captureReset() { } }\n"
            + "  static class Live500 { static void reset() { } static void setMode(int m) { } static void setClean(boolean b) { } static boolean isLive(long n) { return false; } static long sinceLastFrameMs(long n) { return 99999L; } }\n"
            + "  static class Live500View { static boolean qualityColours; }\n"
            + "  BluetoothGatt gatt; Object cmdWrite; boolean ecgSessionRunning, ecgStopSent = true, ecgOfficialStopScheduled, ecgLeadOffShown, pendingEcgStoredAnalysis, ecgSessionEstablishedThisRun, ecgOfficialMode, ecgTailMode = true, ecgAutoRestart = true, pullAckActive;\n"
            + "  boolean labradorActive, recordingComplete, ecgEverRunThisConnection, ecgListenActive, maxEcgOnSeen, imuCmdSent, imuBeforeCmd; Object realtimeEcgBinaryFile;\n"
            + "  int ecgSeqVariant, liveRawN, liveRawGaps, liveRawMissing, imuRev, imuRawMs, imuRawResp, imuPlannedSec, realtimeEcgTotalBytes, labradorPacketCount, ecgListenGeneration, ecgZeroFrameRun, ecgStrapLiveHr, lastBatteryPct, ecgSegmentNo, ecgRuleRestarts,\n"
            + "      ecgStrapState, ecgStrapResult, ecgStrapMask, ecgStrapHr, ecgStrapHrv, ecgLastR17Seq, ecgCurrentQualityRunFrames, ecgSampleCounter, pullWatchdogResets, pendingRetries, pullGeneration; long lastLiveRawCtr, ecgListenStartedAtMs, ecgSessionStartMs, ecgSessionStartUnix, ecgSessionStopUnix,\n"
            + "      lastBatteryAtMs, ecgLastAutoRestartMs, ecgLastPeakSampleIndex, ecgRuleLastRestartMs, pendingEcgSinceMs, ecgRunningSinceMs, lastPullStepMs, lastHistRxMs, pullStartMs, pendingRetryMs; static final int WRIST_ARG = 0;\n"
            + "  List<Object> realtimeEcgFragments = new ArrayList<>(), ecgCommandResponsesThisAttempt = new ArrayList<>(), pulledR16 = new ArrayList<>(), pulledAux = new ArrayList<>(), pulledSeq = new ArrayList<>(), ecgLiveBeatIntervalsMs = new ArrayList<>(), ecgFullSessionIntervalsMs = new ArrayList<>(),\n"
            + "      ecgQ3Cur = new ArrayList<>(), ecgQ3Segments = new ArrayList<>(), ecgMarks = new ArrayList<>(); List<long[]> ecgFrameArrivalLog = new ArrayList<>(); List<byte[]> ecgSessionR17Frames = new ArrayList<>(); Map<String, Object> frameCensus = new HashMap<>(); Runnable ecgElapsedTicker;\n"
            + "  final StartSteps ecgSteps = new StartSteps(s -> logRaw(s));\n"
            // what is recorded: every send with its time
            + "  public List<String> out = new ArrayList<>(), log = new ArrayList<>(); long t0;\n"
            + "  void rec(String s) { out.add((clock - t0) + \" \" + s); }\n"
            + "  void send(int op, int arg, String name) { if (op == 0x7D) prefs.putBoolean(\"ecg_session_guard\", arg == 1); if (gatt == null || cmdWrite == null) return; rec(op + \" \" + arg + \" \" + name); }\n"
            + "  void sendPuffinPayload(int op, byte[] b, String name) { if (gatt == null || cmdWrite == null) return; rec(op + \" \" + Arrays.toString(b) + \" \" + name); }\n"
            + "  void line(String s) { } void logRaw(String s) { log.add((clock - t0) + \" \" + s); } void logCensus(String s) { } void runEcgListenHeartbeat(int g) { } void resetEcgSessionRules() { } void updateGraphSource(boolean b) { } void runRhythmRegularityAnalysis() { } void measureR17SampleRate() { }\n"
            + "  void updateEcgModeButton() { } void saveEcgHistoryEntry(Object o) { } void reportEcgAttemptVerdict() { } boolean ecgTailActive() { return ecgTailMode && ecgSessionRunning && !ecgOfficialMode; } void startEcgTailPull() { if (ecgTailActive()) rec(\"TAIL_PULL\"); } void startRealHistoricalPull() { rec(\"PULL\"); }\n"
            + "  void runStoredEcgAnalysis(long a, long b, boolean c, List<byte[]> d) { rec(\"ANALYSIS\"); } void recordPullOutcomeAndSummarize() { } void pullFailed1511(String w) { } static long strapNowFloor(Object o) { return 0L; } static void markBusy147(long a, long b) { } boolean readingWaits146() { return false; } void rawPauseForReading146() { }\n"
            // the script: 'time:action' in ms, in order; every action runs on the main thread after what was due before it
            + "  public Rig@(String setup) { clock = 1000000000000L; t0 = clock; gatt = new BluetoothGatt(); gatt.r = this; cmdWrite = this; for (String s : setup.split(\" \")) if (!s.isEmpty()) { String[] kv = s.split(\"=\"); if (kv[0].equals(\"variant\")) ecgSeqVariant = Integer.parseInt(kv[1]); else if (kv[0].equals(\"official\")) ecgOfficialMode = true;\n"
            + "      else if (kv[0].equals(\"nolink\")) { gatt = null; cmdWrite = null; } else prefs.m.put(kv[0], kv[1].equals(\"true\") ? (Object) true : kv[1].equals(\"false\") ? (Object) false : (Object) Integer.valueOf(kv[1])); } }\n"
            + "  public void run(String script) { for (String s : script.split(\" \")) { String[] p = s.split(\":\"); mainH.until(t0 + Long.parseLong(p[0])); act(p[1]); } }\n"
            + "  BluetoothGatt was; void act(String a) { switch (a) { case \"tap\": onEcgStartStopTapped(); break; case \"closed\": stopEcgBecauseScreenClosed(); break; case \"research\": runRealSequenceWithAbortHistorical(); break; case \"researchstop\": stopRealEcg(); break;\n"
            + "    case \"cap\": onStrapEcgSessionStopEvent(clock / 1000L); break; case \"rule\": maybeSendEcgRestart(); break; case \"hello\": cleanupLeftoverEcgSessionIfGuarded(); break; case \"drop\": @LINK@ was = gatt; gatt = null; cmdWrite = null; break;\n"
            + "    case \"back\": gatt = was; cmdWrite = this; break; case \"watchdog\": pullWatchdog(clock, true); break; case \"frames\": LiveMotion.f = 9; break; case \"plan\": imuPlannedSec = 60; break; case \"end\": break; default: throw new IllegalArgumentException(a); } }\n"
            + "  public String state() { return ecgSessionRunning + \" \" + ecgStartStopButton.t + \" capture=\" + FrameMonitor.imuCapture + \" guard=\" + prefs.getBoolean(\"ecg_session_guard\", false); }\n";

    static String method(String t, String sig) {
        int a = t.indexOf("\n    " + sig); if (a < 0) throw new IllegalStateException("not found: " + sig);
        int b = t.indexOf("\n    }", a); return t.substring(a, b + 6) + "\n";
    }

    static Class<?> oldC, newC;
    static File dir;

    static void build() throws Exception {
        dir = Files.createTempDirectory("startsteps").toFile();
        String now = T.text(MA), old = UpdateCheckTest.un1511(now);
        List<String> args = new ArrayList<>(Arrays.asList("-nowarn", "-encoding", "UTF-8", "-cp", System.getProperty("java.class.path"), "-d", dir.getPath()));
        String[] nm = { "Old", "New" }; String[] src = { old, now };
        for (int i = 0; i < 2; i++) {
            StringBuilder b = new StringBuilder(RIG.replace("Rig@", "Rig" + nm[i]).replace("@LINK@", i == 0 ? "" : "ecgSteps.end(\"link lost\");"));
            for (String s : TAKEN) b.append(method(src[i], s));
            File f = new File(dir, "Rig" + nm[i] + ".java"); Files.write(f.toPath(), b.append("}\n").toString().getBytes(StandardCharsets.UTF_8)); args.add(f.getPath());
        }
        javax.tools.JavaCompiler jc = javax.tools.ToolProvider.getSystemJavaCompiler();
        java.io.ByteArrayOutputStream err = new java.io.ByteArrayOutputStream();
        int rc = jc == null ? -1 : jc.run(null, err, err, args.toArray(new String[0]));
        T.ok("the taken methods compile (old and new): " + (rc == 0 ? "" : err.toString("UTF-8")), rc == 0);
        if (rc != 0) System.exit(T.done());
        // the rigs use the package-private StartSteps, so one loader defines both (its own copy of StartSteps, from the same class file)
        ClassLoader app = StartSteps1511Test.class.getClassLoader();
        final File d = dir;
        ClassLoader cl = new ClassLoader(app) {
            @Override protected Class<?> loadClass(String n, boolean r) throws ClassNotFoundException {
                Class<?> c = findLoadedClass(n); if (c != null) return c;
                if (n.startsWith("com.noop.mgecg.Rig") && !n.equals("com.noop.mgecg.RingGuard") || n.startsWith("com.noop.mgecg.StartSteps") && !n.contains("Test")) {
                    try {
                        File f = new File(d, n.replace('.', '/') + ".class"); byte[] b;
                        if (f.exists()) b = Files.readAllBytes(f.toPath());
                        else try (java.io.InputStream in = getParent().getResourceAsStream(n.replace('.', '/') + ".class")) { java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream(); byte[] k = new byte[4096]; int m; while ((m = in.read(k)) > 0) o.write(k, 0, m); b = o.toByteArray(); }
                        return defineClass(n, b, 0, b.length);
                    } catch (java.io.IOException e) { throw new ClassNotFoundException(n, e); }
                }
                return super.loadClass(n, r);
            }
        };
        oldC = cl.loadClass("com.noop.mgecg.RigOld"); newC = cl.loadClass("com.noop.mgecg.RigNew");
    }

    static final class Run { List<String> out, log; String state; }

    @SuppressWarnings("unchecked")
    static Run run(Class<?> c, String setup, String script) throws Exception {
        Object o = c.getConstructor(String.class).newInstance(setup); c.getMethod("run", String.class).invoke(o, script);
        Run r = new Run(); r.out = (List<String>) c.getField("out").get(o); r.log = (List<String>) c.getField("log").get(o); r.state = (String) c.getMethod("state").invoke(o); return r;
    }

    /** 'time op arg' of the sends that switch something: commands only, the names left out. */
    static List<String> cmds(Run r) { List<String> o = new ArrayList<>(); for (String s : r.out) { String[] p = s.split(" "); if (!p[1].matches("\\d+")) continue; o.add(p[0] + " " + p[1] + " " + (s.contains("[") && s.indexOf('[') < p[0].length() + p[1].length() + 3 ? s.substring(s.indexOf('['), s.indexOf(']') + 1) : p[2])); } return o; }
    static long last(Run r, String cmd) { long t = -1; for (String s : cmds(r)) if (s.substring(s.indexOf(' ') + 1).equals(cmd)) t = Long.parseLong(s.substring(0, s.indexOf(' '))); return t; }
    static int n(Run r, String cmd) { int k = 0; for (String s : cmds(r)) if (s.substring(s.indexOf(' ') + 1).equals(cmd)) k++; return k; }
    static int dropped(Run r, String kind) { int k = 0; for (String s : r.log) if (s.contains(kind + " step=")) k++; return k; }
    /** The strap at the end: does it record, and what is switched on (the last command of each kind)? */
    static String strap(Run r) { StringBuilder b = new StringBuilder(); String[][] k = { { "124", "2", "1" }, { "139", "1", "0" }, { "125", "1", "0" }, { "126", "1", "0" }, { "127", "1", "0" } };
        for (String[] x : k) { long on = last(r, x[0] + " " + x[1]), off = last(r, x[0] + " " + x[2]); if (on > off) b.append(x[0]).append(' '); }
        if (last(r, "81 [1]") > last(r, "82 [1]")) b.append("81 "); if (last(r, "106 [1, 1]") > last(r, "106 [1, 0]")) b.append("106 "); return b.toString().trim(); }

    static void same(String what, String setup, String script) throws Exception {
        Run a = run(oldC, setup, script), b = run(newC, setup, script);
        T.eq(what + ": the same commands, order and times as 0.151.0", a.out, b.out); T.ok(what + ": something was sent", b.out.size() > 3); T.eq(what + ": same end state", a.state, b.state); }

    public static void main(String[] a) throws Exception {
        T.suite("StartSteps1511Test");
        rules();
        build();
        normal();
        stops();
        turns();
        others();
        source();
        for (File f : new File(dir, "com/noop/mgecg").listFiles()) f.delete(); for (File f : new File[] { new File(dir, "RigOld.java"), new File(dir, "RigNew.java"), new File(dir, "com/noop/mgecg"), new File(dir, "com/noop"), new File(dir, "com"), dir }) f.delete();
        System.exit(T.done());
    }

    static void rules() {
        final List<String> log = new ArrayList<>(), ran = new ArrayList<>(); StartSteps s = new StartSteps(l -> log.add(l));
        s.step("x", () -> ran.add("x")).run(); T.eq("no start yet: a start step does nothing, one line", "[] [ECG_START_STEP_DROPPED step=x why=no start]", ran + " " + log); log.clear();
        s.begin(); Runnable one = s.step("one", () -> ran.add("one")); one.run(); T.eq("the live start's step runs", "[one] []", ran + " " + log); ran.clear();
        s.stop("STOP"); Runnable off = s.stopStep("off", () -> ran.add("off")); one.run(); off.run(); T.eq("after STOP: the start step is dropped, the stop step runs", "[off] [ECG_START_STEP_DROPPED step=one why=STOP]", ran + " " + log); ran.clear(); log.clear();
        s.end("link lost"); one.run(); T.eq("the first reason stays", "[ECG_START_STEP_DROPPED step=one why=STOP]", log.toString()); log.clear();
        s.begin(); Runnable two = s.step("two", () -> ran.add("two")); one.run(); off.run(); two.run(); T.eq("a newer START: old start and old stop steps dropped, its own runs", "[two] [ECG_START_STEP_DROPPED step=one why=newer START, ECG_STOP_STEP_DROPPED step=off why=newer START]", ran + " " + log); ran.clear(); log.clear();
        int k = s.join(); T.eq("join in a live start keeps its number", k, s.join()); two.run(); T.eq("and its steps", "[two]", ran.toString()); ran.clear();
        s.end("link lost"); two.run(); T.ok("link lost ends it", ran.isEmpty()); T.ok("join after a lost link: a new number", s.join() > k); two.run(); T.ok("the steps from before the loss stay dropped", ran.isEmpty()); s.step("three", () -> ran.add("three")).run(); T.eq("new steps run", "[three]", ran.toString());
    }

    static void normal() throws Exception {
        Run r = run(newC, "", "0:tap 60000:end");
        T.eq("normal start: the commands and times", "[0 123 0, 500 139 1, 1000 125 1, 1150 126 1, 1500 20 [0], 2000 124 2, 15000 81 [2, 16, 9, 5, 0], 15600 106 [1, 1], 19800 81 [1], 20400 106 [1, 1]]", cmds(r).toString());
        T.eq("normal start and stop: nothing dropped", 0, dropped(run(newC, "", "0:tap 25000:frames 60000:tap 90000:end"), "STEP_DROPPED"));
        r = run(newC, "", "0:tap 60000:tap 90000:end");
        T.eq("normal stop: the commands and times", "[60000 124 1, 60400 139 0, 60800 125 0, 61200 126 0, 61800 106 [1, 0], 62200 82 [1]]", cmds(r).subList(10, 16).toString());
        T.eq("normal stop: nothing left on, page says START", "/false START ECG capture=false guard=false", strap(r) + "/" + r.state);
        for (String set : new String[] { "", "ecg_liveraw_mode=0", "ecg_liveraw_mode=2", "ecg_savefiltered=true", "imu=false", "ecg_tail=false", "official=1", "variant=1", "variant=2", "variant=3", "variant=4", "ecg_liveraw_mode=0 ecg_tail=false imu=false" }) {
            same("start [" + set + "]", set, "0:tap 60000:end"); same("start, stop [" + set + "]", set, "0:tap 60000:tap 90000:end"); same("start, stop at 2.1 s [" + set + "]", set, "0:tap 2100:tap 30000:end"); }
        same("start, frames, stop", "", "0:tap 15700:frames 30000:tap 60000:end");
        same("lead run (shared start, planned length, 5 s to the next lead)", "", "0:tap 10:plan 17000:frames 62000:tap 82000:tap 82010:plan 99000:frames 144000:tap 170000:end");
        same("screen closed at 30 s", "", "0:tap 30000:closed 50000:end");
        same("restart at the 10-minute cap", "", "0:tap 601000:cap 640000:tap 670000:end");
        same("the strap's rule restart at 12 s", "", "0:tap 12000:rule 60000:tap 90000:end");
        same("research button and its STOP", "", "0:research 30000:researchstop 40000:end");
        same("leftover cleanup after a connect", "ecg_session_guard=true", "0:hello 10000:end");
        same("a link lost and back in the reading, then the rule restart and STOP", "", "0:tap 25000:drop 28000:back 40000:rule 60000:tap 90000:end");
    }

    static void stops() throws Exception {
        for (String set : new String[] { "", "ecg_savefiltered=true", "ecg_liveraw_mode=2", "variant=4" }) for (int t : new int[] { 0, 100, 499, 500, 600, 1000, 1150, 1200, 1400, 1500, 1600, 1900, 1999, 2000, 2100, 5000 }) for (String how : new String[] { "tap", "closed" }) {
            String w = how + " at " + t + " ms [" + set + "]"; Run r = run(newC, set, "0:tap " + t + ":" + how + " 90000:end");
            T.eq(w + ": the strap is off at the end", "", strap(r));
            for (String s : cmds(r)) { long at = Long.parseLong(s.substring(0, s.indexOf(' '))); if (at > t && (s.endsWith(" 124 2") || s.endsWith(" 124 3") || s.endsWith(" 139 1") || s.endsWith(" 125 1") || s.endsWith(" 126 1") || s.endsWith(" 127 1") || s.endsWith(" 20 [0]") || s.contains(" 81 ") || s.endsWith("[1, 1]"))) T.ok(w + ": a start command after the stop: " + s, false); }
            T.eq(w + ": one stop command at once, the toggles off at their times", t + " 124 1/" + (t + 400) + "/" + (t + 800), t + " 124 1/" + last(r, "139 0") + "/" + last(r, "125 0")); T.eq(w + ": 124 stop", (long) t, last(r, "124 1"));
            T.ok(w + ": the page no longer runs", r.state.startsWith("false")); T.ok(w + ": the dropped steps are in the log", dropped(r, "ECG_START_STEP_DROPPED") > 0); }
        for (int t : new int[] { 100, 600, 1200, 1600, 1900 }) T.ok("0.151.0 had the fault: STOP at " + t + " ms and the strap records on", strap(run(oldC, "", "0:tap " + t + ":tap 90000:end")).startsWith("124"));
        Run r = run(newC, "", "0:tap 600:tap 30000:end");
        T.eq("STOP at 0.6 s: each start step that was due writes one line", "[1000 ECG_START_STEP_DROPPED step=RAW_SAVE_ON 0x7D why=STOP, 1150 ECG_START_STEP_DROPPED step=LIVE_RAW_ON 0x7E why=STOP, 1500 ECG_START_STEP_DROPPED step=ABORT_HISTORICAL 0x14 why=STOP]", drops(r).subList(0, 3).toString());
        T.eq("closed: the reason in the line", "1500 ECG_START_STEP_DROPPED step=ABORT_HISTORICAL 0x14 why=screen closed", drops(run(newC, "", "0:tap 1200:closed 1600:end")).get(0));
    }

    static List<String> drops(Run r) { List<String> o = new ArrayList<>(); for (String s : r.log) if (s.contains("STEP_DROPPED")) o.add(s); return o; }

    static void turns() throws Exception {
        for (int stop : new int[] { 100, 600, 1200, 1600, 1900, 2100, 30000 }) for (int gap : new int[] { 0, 100, 390, 500, 900, 1300, 1700, 2100, 2500, 5000, 10000 }) {
            int s2 = stop + gap; String w = "start, stop at " + stop + ", start " + gap + " ms later"; Run r = run(newC, "ecg_savefiltered=true", "0:tap " + stop + ":tap " + s2 + ":tap " + (s2 + 60000) + ":end");
            Run one = run(newC, "ecg_savefiltered=true", "0:tap 60000:end");
            T.eq(w + ": the new start is on, whole", strap(one), strap(r)); T.ok(w + ": it runs, the capture is on", r.state.startsWith("true STOP capture=true"));
            List<String> want = new ArrayList<>(), got = new ArrayList<>(); for (String s : cmds(one)) want.add(s); for (String s : cmds(r)) { long at = Long.parseLong(s.substring(0, s.indexOf(' '))) - s2; String c = s.substring(s.indexOf(' ')); if (at > 0 || at == 0 && c.equals(" 123 0")) got.add(at + c); }
            List<String> stray = new ArrayList<>(got); stray.removeAll(want); if (gap == 0) stray.remove("0 124 1");
            T.eq(w + ": only its own commands after it", "[]", stray.toString()); T.ok(w + ": and all of them", got.containsAll(want));
            int bal = 0; for (String s : r.out) if (s.endsWith("PRIORITY 0") && Long.parseLong(s.split(" ")[0]) >= s2) bal++; T.eq(w + ": the fast link stays", 0, bal);
            boolean pull = false; for (String s : r.out) if (s.endsWith(" PULL") && Long.parseLong(s.split(" ")[0]) > s2) pull = true; T.ok(w + ": no pull of the old reading inside the start", !pull);
            r = run(newC, "ecg_savefiltered=true", "0:tap " + stop + ":tap " + s2 + ":tap " + (s2 + 700) + ":tap " + (s2 + 60000) + ":end"); T.eq(w + ", stop 0.7 s later: all off", "/false START ECG capture=false guard=false", strap(r) + "/" + r.state); }
        // the other way round 0.151.0 failed for 126 and 127 (their off comes after a quick new start's on; 139 and 125 were switched on again later)
        T.eq("0.151.0: START 0.1 s after STOP lost the filtered save (127)", "124 139 125 126 81 106", strap(run(oldC, "ecg_savefiltered=true", "0:tap 30000:tap 30100:tap 60000:end")));
        T.eq("0.151.1: it stays on", "124 139 125 126 127 81 106", strap(run(newC, "ecg_savefiltered=true", "0:tap 30000:tap 30100:tap 60000:end")));
    }

    static void others() throws Exception {
        for (int t : new int[] { 100, 900, 1600, 1900 }) {
            Run r = run(newC, "", "0:tap " + t + ":drop " + (t + 50) + ":back 60000:end"); for (String s : cmds(r)) T.ok("link lost at " + t + ": nothing of the old start on the next link: " + s, Long.parseLong(s.substring(0, s.indexOf(' '))) <= t);
            r = run(newC, "", "0:tap " + t + ":drop " + (t + 50) + ":back 5000:tap 60000:end"); T.eq("link lost at " + t + ", back, STOP: the full stop, all off", "/5000", strap(r) + "/" + last(r, "124 1"));
            r = run(newC, "", "0:tap " + t + ":drop " + (t + 50) + ":back 5000:tap 9000:tap 60000:end"); T.eq("then START again: whole", strap(run(newC, "", "0:tap 60000:end")), strap(r));
            r = run(newC, "", "0:research " + t + ":researchstop 60000:end"); T.eq("research STOP at " + t + ": not recording, both toggles off", false, strap(r).matches(".*(124|139|125).*"));
            r = run(newC, "", "0:tap 601000:cap " + (601000 + t) + ":tap 660000:end"); T.eq("STOP " + t + " ms after the cap's restart: off", "", strap(r)); }
        Run r = run(newC, "", "0:tap 12000:rule 12200:tap 60000:end"); T.eq("STOP inside the strap's rule restart: no 124 [3] after it", 0, n(r, "124 3")); T.eq("off", "", strap(r)); T.eq("0.151.0 sent it", 1, n(run(oldC, "", "0:tap 12000:rule 12200:tap 60000:end"), "124 3"));
        r = run(newC, "", "0:tap 601000:cap 601500:tap 601800:tap 640000:end"); T.eq("cap restart, STOP, START inside 1 s: one start in all after it", 2, n(r, "124 2")); T.eq("at its own time", 603800L, last(r, "124 2"));
        r = run(newC, "variant=4", "0:tap 25000:watchdog 90000:end"); T.eq("the watchdog ended the reading: the restart test at 45 s does nothing", 0, n(r, "124 3")); T.ok("its line", r.log.toString().contains("step=RESTART_TEST 0x7C arg 3 why=pull watchdog"));
        r = run(newC, "ecg_session_guard=true", "0:hello 300:tap 60000:end"); T.eq("START 0.3 s after the clean-up of a new link: whole", strap(run(newC, "", "0:tap 60000:end")), strap(r)); T.eq("no toggle off after it", 0, n(r, "125 0") + n(r, "139 0"));
        r = run(newC, "nolink=1", "0:tap 60000:end"); T.eq("copy H (never a strap link): nothing sent, nothing runs, no line", "[]/[]/false", r.out + "/" + drops(r) + "/" + r.state.split(" ")[0]);
        r = run(newC, "nolink=1", "0:research 100:researchstop 200:closed 60000:end"); T.eq("copy H, the research button: nothing either", "[]/[]", r.out + "/" + drops(r));
    }

    static void source() throws Exception {
        String t = T.text(MA), c = Build149Test.noComments(t);
        for (String s : TAKEN) { String m = Build149Test.noComments(method(t, s)); for (String l : m.split("\n")) if (l.contains("postDelayed(") && !l.contains("ecgSteps.") && !l.contains("runEcgListenHeartbeat") && !l.contains("ecgUiHandler") && !l.contains("runStoredEcgAnalysis") && !l.trim().equals("mainH.postDelayed(() -> {"))
            T.ok(s + ": a timed step that belongs to no start or stop: " + l.trim(), false); }
        T.eq("every place that ends a link ends the start", 3, c.split("ecgSteps\\.end\\(\"link lost\"\\)", -1).length - 1); T.eq("both watchdog clears", 2, c.split("ecgSteps\\.end\\(\"pull watchdog\"\\)", -1).length - 1); T.eq("the four stops", 4, c.split("ecgSteps\\.stop\\(", -1).length - 1); T.eq("the closed screen without a logger", 1, c.split("ecgSteps\\.end\\(\"screen closed\"\\)", -1).length - 1);
        T.eq("the 0.151.1 lines out: the 0.151.0 text (SHA-256 of git 2ae4cfe)", BASE, Build151Test.sha(UpdateCheckTest.un1511(t)));
        T.ok("StartSteps sends nothing", !Build149Test.noComments(T.text("app/src/main/java/com/noop/mgecg/StartSteps.java")).contains("send"));
    }
    static final String BASE = "efaace6042443f4376a68fc92e217e92f57355b2ffdfa1d9940ec32143596f51";
}
