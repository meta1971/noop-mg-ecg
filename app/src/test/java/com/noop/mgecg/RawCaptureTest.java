package com.noop.mgecg;

// FILE VERSION 0.146.0 (18 Dec 2026): (D1) renewed ON PURPOSE for D1 (L-BLE): the CAPTURE_ line names the revision-2 start (81 [02][ms], at most 600 s a send, re-sent every 590 s) and the checked stop; new checks of RawCapture's D1 helpers (chunkMs, body81, needsResend, nextResendMs, stopVerifyLine). The MainActivity source checks read the file through UpdateCheckTest.un142, whose chain takes the 0.146.0 lines out first once un146 is in it (wave 3), so they stand unchanged.
// FILE VERSION 0.140.0 (15 Dec 2026): NEW. TIMED RAW MOTION CAPTURE (the owner's word 14 Dec 22:32). RawCapture's rules: lengths 30 / 60 / 120 (default 60), running / past its time / ended
// by a Stop while away, the hold of other paths' 81 / 82 / 106 while it runs (its own commands pass), the start refusals, the words of its lines; a day of events (start, reconnects in its
// time send nothing, the timer's stop, a stop left over at the next connection, a Stop while away). Source guards of MainActivity.java: insertions only (stripping the '0.140.0 RAWCAP' lines and
// blocks gives 0.137.0's file byte for byte, SHA-256 = the pin before 0.140.0), the commands are exactly the 0.46.0 test's / the stale-stream guard's bodies (81 [01], 106 [01 01], 106 [01 00],
// 82 [01]) and only those, each with the capture's label, START only in rawCaptureStart (never on a reconnect), the hold sits in sendPuffinPayload after the forbidden-opcode check and before
// the link check, the reconnect check 20 s after GATT_CONNECTED; RawCapture holds no strap command code; the alarm and the settings row call it. 107 / 108 (raw optical) are not sent anywhere.
// Review 140: H1 the capture's frames go to live_imu_*.bin when no reading runs (never into the last reading's file); H2 no stop pair inside an ECG reading (the timed stop waits
// in 15-s steps, the user's Stop is refused, the 82 is not sent if a reading started in the 400 ms); M1 RESEND: marked after the stop pair, the pair repeated once at the first
// check after the next connection, then cleared; M2 START refused with the day logger off; M3 the button acts on the label he saw.

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class RawCaptureTest {
    private RawCaptureTest() {}

    static final String SRC = "app/src/main/java/com/noop/mgecg/";
    static final String TAG = "// 0.140.0 RAWCAP";
    /** MainActivity.java in 0.137.0 .. 0.139.0 (main f09183c; H10FreezeTest's pin before 0.140.0). */
    static final String MAIN_0137_SHA = "5dfd16e868056a9c77a6c3bde0178f90f5b8eff2c5e62856b66544c64bcab051";
    static final long M = 60000L;

    static String sha(byte[] d) throws Exception { StringBuilder s = new StringBuilder(); for (byte x : MessageDigest.getInstance("SHA-256").digest(d)) s.append(String.format("%02x", x & 255)); return s.toString(); }
    static int count(String s, String sub) { int n = 0; for (int i = s.indexOf(sub); i >= 0; i = s.indexOf(sub, i + 1)) n++; return n; }

    public static void main(String[] a) throws Exception {
        T.suite("RawCaptureTest");
        rules();
        day();
        source();
        System.exit(T.done());
    }

    static void rules() {
        T.eq("lengths", "[30, 60, 120]", Arrays.toString(RawCapture.MINUTES));
        T.eq("default 60", 60, RawCapture.DEFAULT_MIN);
        for (int m : new int[] { 30, 60, 120 }) T.eq("length " + m + " kept", m, RawCapture.duration(m));
        for (int m : new int[] { 0, -5, 45, 90, 121, 600 }) T.eq("length " + m + " -> 60", 60, RawCapture.duration(m));
        T.eq("next 30 -> 60", 60, RawCapture.nextDuration(30)); T.eq("next 60 -> 120", 120, RawCapture.nextDuration(60)); T.eq("next 120 -> 30", 30, RawCapture.nextDuration(120)); T.eq("next of junk -> 120", 120, RawCapture.nextDuration(7));
        long s = 1797300000000L;
        T.eq("end = start + length", s + 60 * M, RawCapture.endMs(s, 60, 0L));
        T.eq("a Stop while away ends it then", s + 10 * M, RawCapture.endMs(s, 60, s + 10 * M));
        T.eq("a Stop after the planned end changes nothing", s + 30 * M, RawCapture.endMs(s, 30, s + 50 * M));
        T.eq("not active: IDLE", RawCapture.IDLE, RawCapture.state(false, s, 60, 0L, s + 1));
        T.eq("active without a start: IDLE", RawCapture.IDLE, RawCapture.state(true, 0L, 60, 0L, s));
        T.eq("in its time: RUNNING", RawCapture.RUNNING, RawCapture.state(true, s, 60, 0L, s + 60 * M - 1));
        T.eq("at its end: EXPIRED", RawCapture.EXPIRED, RawCapture.state(true, s, 60, 0L, s + 60 * M));
        T.eq("Stop while away: EXPIRED at once", RawCapture.EXPIRED, RawCapture.state(true, s, 120, s + 5 * M, s + 5 * M));
        T.eq("remaining", 25 * M, RawCapture.remainingMs(s, 30, 0L, s + 5 * M));
        T.eq("remaining past the end = 0", 0L, RawCapture.remainingMs(s, 30, 0L, s + 50 * M));
        // the hold
        String[][] other = { { "81", "START_RAW_DATA [TEST IMU rev2 330000 ms]" }, { "81", "START_RAW_DATA [TEST IMU rev1 fallback]" }, { "106", "TOGGLE_IMU_MODE_ON [TEST IMU]" }, { "106", "TOGGLE_IMU_MODE_ON [TEST IMU rev1]" },
                { "106", "TOGGLE_IMU_MODE_OFF [TEST IMU]" }, { "82", "STOP_RAW_DATA [TEST IMU]" }, { "106", "TOGGLE_IMU_MODE_OFF [GUARD]" }, { "82", "STOP_RAW_DATA [GUARD]" } };
        for (String[] o : other) {
            T.ok("while it runs: held " + o[1], RawCapture.holds(Integer.parseInt(o[0]), o[1], true));
            T.ok("when none runs: sent " + o[1], !RawCapture.holds(Integer.parseInt(o[0]), o[1], false));
        }
        for (String[] own : new String[][] { { "81", "START_RAW_DATA " + RawCapture.LABEL }, { "106", "TOGGLE_IMU_MODE_ON " + RawCapture.LABEL }, { "106", "TOGGLE_IMU_MODE_OFF " + RawCapture.LABEL }, { "82", "STOP_RAW_DATA " + RawCapture.LABEL } })
            T.ok("its own command passes: " + own[1], !RawCapture.holds(Integer.parseInt(own[0]), own[1], true));
        for (int cmd = 0; cmd < 256; cmd++) if (cmd != 81 && cmd != 82 && cmd != 106 && RawCapture.holds(cmd, "X", true)) { T.ok("only 81 / 82 / 106 are held (" + cmd + ")", false); break; }
        T.ok("only 81 / 82 / 106 are held (0..255 checked)", true);
        T.ok("a null name is held too (81)", RawCapture.holds(81, null, true));
        // refusals
        T.eq("start: logger on, linked, idle", RawCapture.OK, RawCapture.startRefusal(true, true, false, false, false));
        T.eq("start: the day logger off first (M2)", RawCapture.LOGGER_OFF, RawCapture.startRefusal(false, false, true, true, true));
        T.eq("start: the day logger off, all else well (M2)", RawCapture.LOGGER_OFF, RawCapture.startRefusal(false, true, false, false, false));
        T.eq("start: not connected", RawCapture.NOT_CONNECTED, RawCapture.startRefusal(true, false, true, true, true));
        T.eq("start: during an ECG reading", RawCapture.READING, RawCapture.startRefusal(true, true, true, true, true));
        T.eq("start: one already runs", RawCapture.ALREADY, RawCapture.startRefusal(true, true, true, false, true));
        T.eq("start: during a pull", RawCapture.PULLING, RawCapture.startRefusal(true, true, false, false, true));
        for (int r : new int[] { 1, 2, 3, 4, 5, 6 }) T.ok("refusal " + r + " has words", !RawCapture.refusalText(r).isEmpty());
        T.ok("the logger-off words say to turn on the day logger first", RawCapture.refusalText(RawCapture.LOGGER_OFF).startsWith("Turn on the day logger first"));
        T.ok("the reading words fit Start and Stop", RawCapture.refusalText(RawCapture.READING).equals("An ECG reading is running: try again after the reading."));
        // M1 RESEND
        T.eq("stop pair sent, in its time: RESEND", RawCapture.RESEND, RawCapture.state(true, s, 60, s + 5 * M, true, s + 6 * M));
        T.eq("stop pair sent, past its time: RESEND", RawCapture.RESEND, RawCapture.state(true, s, 60, s + 61 * M, true, s + 3 * 60 * M));
        T.eq("not sent: the 5-argument state", RawCapture.RUNNING, RawCapture.state(true, s, 60, 0L, false, s + 6 * M));
        T.eq("cleared: IDLE whatever stop_sent says", RawCapture.IDLE, RawCapture.state(false, s, 60, 0L, true, s));
        T.ok("RESEND holds nothing", !RawCapture.holds(82, "STOP_RAW_DATA [GUARD]", RawCapture.state(true, s, 60, s + 5 * M, true, s + 6 * M) == RawCapture.RUNNING));
        T.ok("startable: IDLE and RESEND only", RawCapture.startable(RawCapture.IDLE) && RawCapture.startable(RawCapture.RESEND) && !RawCapture.startable(RawCapture.RUNNING) && !RawCapture.startable(RawCapture.EXPIRED));
        T.ok("status RESEND", RawCapture.statusText(true, s, 60, s + 5 * M, true, s + 6 * M).contains("the stop is sent once more at the next connection"));
        // M3 the button
        T.eq("label Start, idle: start", RawCapture.BTN_START, RawCapture.buttonAction(true, RawCapture.IDLE));
        T.eq("label Start, waiting for the repeat: start", RawCapture.BTN_START, RawCapture.buttonAction(true, RawCapture.RESEND));
        T.eq("label Start, a capture runs (started elsewhere): only refreshed", RawCapture.BTN_RUNNING, RawCapture.buttonAction(true, RawCapture.RUNNING));
        T.eq("label Stop, running: stop", RawCapture.BTN_STOP, RawCapture.buttonAction(false, RawCapture.RUNNING));
        T.eq("label Stop, past its time: stop", RawCapture.BTN_STOP, RawCapture.buttonAction(false, RawCapture.EXPIRED));
        T.eq("label Stop, the timer already ended it: only refreshed, never a new start", RawCapture.BTN_ENDED, RawCapture.buttonAction(false, RawCapture.IDLE));
        T.eq("label Stop, ended and waiting for the repeat: only refreshed", RawCapture.BTN_ENDED, RawCapture.buttonAction(false, RawCapture.RESEND));
        // words
        String b = RawCapture.backlog("Mon 14 Dec 16:30  backlog 812 pages (0.6 %), battery 71.0 %", 2400L, 1588L, 812L, 0L);
        T.eq("backlog words", "backlog: event29 Mon 14 Dec 16:30  backlog 812 pages (0.6 %), battery 71.0 % | data_range write=2400 read=1588 behind_pages=812", b);
        T.eq("backlog with nothing known", "backlog: event29 none | data_range none", RawCapture.backlog(null, -1L, -1L, -1L, 0L));
        String l = RawCapture.line("CAPTURE_START", "user", s, 60, s, b);
        // was: T.ok("start line " + l, l.startsWith("CAPTURE_START why=user (start 81 [01] + 106 [01 01]; stop 106 [01 00] + 82 [01]) length=60 min start=") && l.contains(" ran_min=0; backlog: event29 Mon 14 Dec"));      // 0.146.0 D1 (was)
        T.ok("start line " + l, l.startsWith("CAPTURE_START why=user (start 81 [02][ms] rev 2, at most 600 s a send, re-sent every 590 s + 106 [01 01]; stop 106 [01 00] + 82 [01], its result checked) length=60 min start=") && l.contains(" ran_min=0; backlog: event29 Mon 14 Dec"));      // 0.146.0 D1: renewed on purpose (revision 2, checked stop)
        // 0.146.0 D1 begin
        T.eq("D1: one send asks for the time left + 30 s, at most 600,000 ms", 600000, RawCapture.chunkMs(60 * M));
        T.eq("D1: the last send of a capture: left + 30 s", 330000, RawCapture.chunkMs(5 * M));
        T.eq("D1: body 81 rev 2, 600,000 ms = 02 C0 27 09 00", "[2, -64, 39, 9, 0]", Arrays.toString(RawCapture.body81(600000)));
        T.ok("D1: every length of the capture (30 / 60 / 120 min) needs re-sends", RawCapture.needsResend(30 * M) && RawCapture.needsResend(60 * M) && RawCapture.needsResend(120 * M) && !RawCapture.needsResend(9 * M));
        T.eq("D1: a re-send that found the timer running (10 s left): again 1 s after it ends", 11000L, RawCapture.nextResendMs(0, 10000L));
        T.eq("D1: after an accepted send: 590 s", 590000L, RawCapture.nextResendMs(1, 600000L));
        T.ok("D1: the stop check words", RawCapture.stopVerifyLine(1, 1, false).equals("CAPTURE_STOP_VERIFY try=1 result=1 ok") && RawCapture.stopVerifyLine(1, -1, true).contains("82 [01] sent once more"));
        // 0.146.0 D1 end
        T.ok("cleanup line names its kind and run time", RawCapture.line("CAPTURE_CLEANUP", "reconnect", s, 30, s + 95 * M, "backlog: x").startsWith("CAPTURE_CLEANUP why=reconnect") && RawCapture.line("CAPTURE_CLEANUP", "reconnect", s, 30, s + 95 * M, "x").contains("ran_min=95"));
        T.ok("status idle", RawCapture.statusText(false, 0L, 60, 0L, s).startsWith("Off."));
        T.ok("status running: minutes left", RawCapture.statusText(true, s, 30, 0L, s + 10 * M).contains("(20 min left)"));
        T.ok("status past its time", RawCapture.statusText(true, s, 30, 0L, s + 40 * M).startsWith("Ended at "));
    }

    /** A capture's day, as MainActivity drives it (the state machine only; the commands are checked on the source). */
    static void day() {
        long s = 1797300000000L; int min = 60; boolean active = true; long stop = 0L;
        List<String> sent = new ArrayList<>();
        sent.add("81"); sent.add("106on");                                                                  // rawCaptureStart
        // reconnects at +5, +20, +59 min: in its time: nothing sent
        for (long t : new long[] { 5, 20, 59 }) { int st = RawCapture.state(active, s, min, stop, s + t * M); T.eq("reconnect at +" + t + " min: still running, nothing sent", RawCapture.RUNNING, st); }
        // timer at +60 min + 1 s: past its time -> stop
        int st = RawCapture.state(active, s, min, stop, s + 60 * M + 1000L);
        T.eq("timer at its end: EXPIRED -> stop", RawCapture.EXPIRED, st);
        boolean stopSent = false;
        if (st == RawCapture.EXPIRED) { sent.add("106off"); sent.add("82"); stopSent = true; stop = s + 60 * M + 1000L; }
        // M1: timer and alarm checks while RESEND send nothing; the first check after the next connection repeats the pair, then IDLE
        T.eq("after the stop: RESEND", RawCapture.RESEND, RawCapture.state(active, s, min, stop, stopSent, s + 75 * M));
        T.eq("next connection 2 h later: still RESEND -> the pair once more", RawCapture.RESEND, RawCapture.state(active, s, min, stop, stopSent, s + 180 * M));
        sent.add("106off"); sent.add("82"); active = false;
        T.eq("commands of one capture: start pair once, stop pair twice (once more after the next connection)", "[81, 106on, 106off, 82, 106off, 82]", sent.toString());
        T.eq("after the repeat: IDLE (later reconnects send nothing)", RawCapture.IDLE, RawCapture.state(active, s, min, stop, false, s + 240 * M));
        // left on: the app was away at the end; the first check after the next connection (+3 h) cleans up
        T.eq("left on, next connection 3 h later: EXPIRED -> CAPTURE_CLEANUP", RawCapture.EXPIRED, RawCapture.state(true, s, 120, 0L, s + 180 * M));
        // Stop while away: ended now, the stop goes out at the next connection even inside the planned time
        T.eq("Stop while away at +10, connection at +12 of 120: EXPIRED -> cleanup", RawCapture.EXPIRED, RawCapture.state(true, s, 120, s + 10 * M, s + 12 * M));
        // the hold during the run, released by the stop (state cleared first)
        T.ok("the ECG reading's motion request during the run is held", RawCapture.holds(81, "START_RAW_DATA [TEST IMU rev2 330000 ms]", RawCapture.state(true, s, 60, 0L, s + 30 * M) == RawCapture.RUNNING));
        T.ok("after the stop the guard's stop is sent again", !RawCapture.holds(82, "STOP_RAW_DATA [GUARD]", RawCapture.state(false, s, 60, 0L, s + 30 * M) == RawCapture.RUNNING));
        T.ok("past its time (stop not yet out) nothing is held: the guard may stop it too", !RawCapture.holds(82, "STOP_RAW_DATA [GUARD]", RawCapture.state(true, s, 60, 0L, s + 61 * M) == RawCapture.RUNNING));
    }

    static void source() throws Exception {
        String src = UpdateCheckTest.un142(T.text(SRC + "MainActivity.java"));      // 0.142.0: its AUTOTEST line out first
        List<String> single = new ArrayList<>(); int[] nb = { 0 }; StringBuilder blocks = new StringBuilder();
        String kept = H10RecTest.strip(src, TAG, single, blocks, nb);
        T.eq("MainActivity.java with the RAWCAP insertions stripped = 0.137.0 byte for byte (SHA-256)", MAIN_0137_SHA, sha(kept.getBytes(StandardCharsets.UTF_8)));
        T.eq("RAWCAP blocks: file header, the capture", 2, nb[0]);
        T.eq("RAWCAP single lines: the hold, the reconnect check, the capture frames (H1)", 3, single.size());
        int hr = src.indexOf("    private void handleRealtimeEcgFrame("), r16 = src.indexOf("handleLiveRawR16(value); return; }", hr),
                h1 = src.indexOf("if (value.length == 1244 && (value[9] & 0xff) == 21 && !ecgSessionRunning && RawCapture.active(this)) { LiveMotion.feed(value, System.currentTimeMillis()); saveLiveImuFragment(value); return; }", hr),
                old21 = src.indexOf("if (value.length == 1244 && (value[9] & 0xff) == 21) { if (!imuCmdSent) imuBeforeCmd = true;", hr);
        T.ok("H1: the capture's frames go to live_imu when no reading runs, right before the old R21 line (which writes into an open reading file)", hr > 0 && r16 > hr && h1 > r16 && old21 > h1 && old21 - h1 < 400);
        int sp = src.indexOf("    private void sendPuffinPayload(int cmd, byte[] payload, String name) {"), fb = src.indexOf("logRaw(\"TX_BLOCKED_FORBIDDEN_OPCODE cmd=\" + cmd + \" name=\" + name);", sp),
                hd = src.indexOf("if (RawCapture.holds(cmd, name, RawCapture.running(this, System.currentTimeMillis()))) {", sp), lk = src.indexOf("if (gatt == null || cmdWrite == null) {", sp);
        T.ok("the hold: in sendPuffinPayload after the forbidden-opcode check, before the link check", sp > 0 && fb > sp && hd > fb && lk > hd && lk - hd < 400);
        T.ok("the hold logs and returns", src.substring(hd, lk).contains("logRaw(\"CAPTURE_HOLD \" + name + ") && src.substring(hd, lk).contains("return; }"));
        int gc = src.indexOf("logRaw(\"GATT_CONNECTED\");"), ig = src.indexOf("imuGuardDone = false;", gc), rc = src.indexOf("mainH.postDelayed(() -> rawCapCheck(\"reconnect\"), 20000L);", gc);
        T.ok("the reconnect check: right after GATT_CONNECTED's imuGuardDone = false, 20 s later", gc > 0 && ig > gc && rc > ig && rc - ig < 60);
        String bc = NoDeleteGuardTest.codeOf(blocks.toString());
        Matcher m = Pattern.compile("sendPuffinPayload\\((\\d+), new byte\\[\\] \\{ ([0-9, ]+) \\}").matcher(bc);
        List<String> cmds = new ArrayList<>(); while (m.find()) cmds.add(m.group(1) + " [" + m.group(2) + "]");
        T.eq("the capture's commands: 81 [1], 106 [1, 1], 106 [1, 0], 82 [1] and nothing else", "[81 [1], 106 [1, 1], 106 [1, 0], 82 [1]]", cmds.toString());
        T.eq("every sendPuffinPayload of the capture is one of those", 4, count(bc, "sendPuffinPayload("));
        String raw = blocks.toString();
        T.eq("each carries the capture's label", 4, count(raw, "+ RawCapture.LABEL)"));
        String old = kept;
        for (String body : new String[] { "sendPuffinPayload(81, new byte[] { 1 }", "sendPuffinPayload(106, new byte[] { 1, 1 }", "sendPuffinPayload(106, new byte[] { 1, 0 }", "sendPuffinPayload(82, new byte[] { 1 }" })
            T.ok("the same call and body exist in 0.137.0's code (0.46.0 test / stale-stream guard): " + body, old.contains(body));
        for (String no : new String[] { " send(", "Protocol.", "puffinFrame", "writeCharacteristic", "isForbiddenOpcode", "FrameMonitor.imuCapture" })
            T.ok("the capture block never uses '" + no.trim() + "'", !bc.contains(no));
        Matcher asg = Pattern.compile("(^|[^A-Za-z0-9_.])(gatt|cmdWrite|imuGuardDone|ecgSessionRunning|pullAckActive|imuCmdSent|instance|headless)\\s*(=[^=]|\\+\\+|--)").matcher(bc);
        List<String> wrote = new ArrayList<>(); while (asg.find()) wrote.add(asg.group(2));
        T.ok("the capture block writes no link / reading / pull / guard field " + wrote, wrote.isEmpty());
        String st = RingMeaningTest.method(raw, "static int rawCaptureStart(Context c, int minutes) {"), ck = RingMeaningTest.method(raw, "private void rawCapCheck(String why) {"), en = RingMeaningTest.method(raw, "private void rawCapEnd(String kind, String why) {");
        T.ok("START (81, 106 on) only in rawCaptureStart", st.contains("sendPuffinPayload(81,") && st.contains("sendPuffinPayload(106, new byte[] { 1, 1 }") && count(bc, "sendPuffinPayload(81,") == 1 && count(bc, "new byte[] { 1, 1 }") == 1);
        T.ok("the check sends nothing in its time and never START (only through rawCapEnd / rawCapRepeat)", !ck.contains("sendPuffinPayload") && ck.contains("rawCapEnd(\"reconnect\".equals(why) || \"alarm\".equals(why) ? \"CAPTURE_CLEANUP\" : \"CAPTURE_STOP\", why);") && ck.indexOf("if (st == RawCapture.RUNNING) {") < ck.indexOf("rawCapEnd("));
        int ckRead = ck.indexOf("if (ecgSessionRunning) { mainH.removeCallbacks(rawCapAfterReading); mainH.postDelayed(rawCapAfterReading, 15000L);");
        T.ok("H2: past its time during an ECG reading the stop waits in 15-s steps (checked right before rawCapEnd)", ckRead > 0 && ckRead < ck.indexOf("rawCapEnd(") && ck.indexOf("if (gatt == null || cmdWrite == null) { logRaw(\"CAPTURE_STOP_WAITS") < ckRead);
        int ckRs = ck.indexOf("if (st == RawCapture.RESEND) {");
        T.ok("M1: RESEND acts only on the reconnect check (and its own wait), linked, not inside a reading, through rawCapRepeat", ckRs > 0 && ck.indexOf("if (!\"reconnect\".equals(why) && !\"resend\".equals(why)) return;", ckRs) > ckRs
                && ck.indexOf("if (ecgSessionRunning) { mainH.removeCallbacks(rawCapResend); mainH.postDelayed(rawCapResend, 15000L);", ckRs) > ckRs && ck.indexOf("rawCapRepeat(why);", ckRs) > ck.indexOf("if (ecgSessionRunning) { mainH.removeCallbacks(rawCapResend)", ckRs));
        T.ok("M1: the stop marks it sent (RESEND; the capture stays marked) before the stop pair, never clears it", en.indexOf("RawCapture.stopSentNow(this, System.currentTimeMillis());") > 0 && en.indexOf("RawCapture.stopSentNow(") < en.indexOf("rawCapStopPair();") && !en.contains("RawCapture.clear("));
        String rp = RingMeaningTest.method(raw, "private void rawCapRepeat(String why) {"), pr = RingMeaningTest.method(raw, "private void rawCapStopPair() {");
        T.ok("M1: the repeat clears, logs CAPTURE_STOP_REPEAT, sends the pair", rp.indexOf("RawCapture.clear(this);") > 0 && rp.indexOf("RawCapture.clear(this);") < rp.indexOf("rawCapStopPair();") && rp.contains("rawCapLog(\"CAPTURE_STOP_REPEAT\""));
        T.ok("the stop pair: 106 off, then 82 400 ms later only when no reading started meanwhile (H2)", pr.indexOf("sendPuffinPayload(106, new byte[] { 1, 0 }") > 0 && pr.contains("mainH.postDelayed(() -> { if (!ecgSessionRunning) sendPuffinPayload(82, new byte[] { 1 }, \"STOP_RAW_DATA \" + RawCapture.LABEL); }, 400);"));
        String so = RingMeaningTest.method(raw, "static int rawCaptureStop(Context c) {");
        T.ok("H2: the user's Stop inside an ECG reading is refused (READING), before any stop is sent", so.indexOf("if (m != null && m.ecgSessionRunning) return RawCapture.READING;") > 0 && so.indexOf("if (m != null && m.ecgSessionRunning) return RawCapture.READING;") < so.indexOf("m.rawCapEnd("));
        T.ok("M2: START asks the day logger first", st.contains("int r = RawCapture.startRefusal(DayLog.enabled(c), m != null && m.gatt != null && m.cmdWrite != null, !RawCapture.startable(RawCapture.state(c, now)),"));
        T.ok("start: the refusals first, then the state saved, the line, 81, 106 600 ms later, the timer", st.indexOf("if (r != RawCapture.OK) return r;") < st.indexOf("RawCapture.begin(m, now, min);") && st.indexOf("RawCapture.begin(") < st.indexOf("sendPuffinPayload(81,") && st.contains("RawCapture.LABEL), 600);") && st.contains("m.mainH.postDelayed(m.rawCapTimer, RawCapture.remainingMs(m, now) + 1000L);"));
        T.eq("rawCapCheck(\"reconnect\") is posted once (GATT_CONNECTED)", 1, count(src, "rawCapCheck(\"reconnect\")"));
        T.eq("rawCapCheck call sites: the timer, after a reading, the repeat's wait, the alarm, the reconnect", 5, count(src, "rawCapCheck(\""));
        // the pure class
        String rcSrc = T.text(SRC + "RawCapture.java"), rcCode = NoDeleteGuardTest.codeOf(rcSrc);
        for (String no : new String[] { "Protocol.", "puffin", "BluetoothGatt", "writeCharacteristic", "PolarPmd", "BluetoothAdapter", "BluetoothDevice", "MainActivity", "PolarH10", "FileWriter", "FileOutputStream" })
            T.ok("RawCapture.java: no '" + no + "'", !rcCode.contains(no));
        T.ok("RawCapture.java declares no strap send(int cmd, ...)", !Pattern.compile("void\\s+send\\s*\\(\\s*int\\s+cmd").matcher(rcCode).find());
        T.ok("RawCapture: its own preferences file (raw_capture)", rcSrc.contains("static final String PREFS = \"raw_capture\";"));
        // callers
        T.ok("the logger alarm asks for the check", T.text(SRC + "LoggerAlarmReceiver.java").contains("MainActivity.rawCaptureAlarm(app);"));
        String ha = T.text(SRC + "HealthActivity.java");
        T.ok("settings: the row, the length and the button", ha.contains("valueRow(\"Raw motion capture (timed): length\"") && ha.contains("MainActivity.rawCaptureStart(HealthActivity.this, RawCapture.choice(HealthActivity.this))") && ha.contains("MainActivity.rawCaptureStop(HealthActivity.this)"));
        T.ok("M3: the button keeps the label it shows in its tag and acts through buttonAction", ha.contains("rcb.setTag(idle0);") && ha.contains("int act = RawCapture.buttonAction(Boolean.TRUE.equals(rcb.getTag()), RawCapture.state(HealthActivity.this, System.currentTimeMillis()));")
                && ha.contains("int r = act == RawCapture.BTN_START ? MainActivity.rawCaptureStart(") && ha.contains("rcb.setTag(idleNow);") && ha.contains("\"The capture has already ended.\""));
        T.ok("settings: it sits after 'Live motion capture (test)'", ha.indexOf("valueRow(\"Raw motion capture (timed): length\"") > ha.indexOf("toggleRow(\"Live motion capture (test)\"") && ha.indexOf("toggleRow(\"Live motion capture (test)\"") > 0);
        // 107 / 108 (raw optical): named in the frame-name table only, sent nowhere
        List<String> optical = new ArrayList<>(); File[] fs = T.repo(SRC).listFiles(); Arrays.sort(fs);
        for (File x : fs) { if (!x.getName().endsWith(".java")) continue; String c = NoDeleteGuardTest.codeOf(new String(Files.readAllBytes(x.toPath()), StandardCharsets.UTF_8)); if (Pattern.compile("(sendPuffinPayload|send)\\((107|108|0x6B|0x6C)\\s*,").matcher(c).find()) optical.add(x.getName()); }
        T.eq("no file sends 107 / 108 (raw optical not added: no body format is known)", "[]", optical.toString());
        T.ok("no INTERNET permission", !T.text("app/src/main/AndroidManifest.xml").contains("android.permission.INTERNET"));
    }
}
