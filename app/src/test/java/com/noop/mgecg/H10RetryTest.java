package com.noop.mgecg;

// FILE VERSION 0.145.0 (17 Dec 2026): (COPYH) renewed on purpose: the read of DayLogActivity.java goes through UpdateCheckTest.un145 first (copy H's two guard lines, checked by Build145Test).
// FILE VERSION 0.140.0 (15 Dec 2026): NEW. H10 LOGGER RESILIENCE (the owner's request of 14 Dec 10:56). H10Retry's rules (keep the session after its first ECG frame, backoff 5 / 10 / 20 / 40 /
// 60 s, the count back to 1 after an accepted ECG start or in a new session, the log / panel words) and source guards of the recorder (DayLogActivity.java): the change is insertions only
// (stripping the '0.140.0 H10RETRY' lines and blocks gives the 0.139.0 file byte for byte, SHA-256), failStop's first statement hands a session that has recorded to retrySetup, which
// drops the link as onLost does and posts the reconnect, never ends the session (no finishStop / failStop, wanted untouched) and leaves the watchdog, the wake lock and the ECG start alone;
// only stop(), failStop and finishStop end a session; H10Retry is pure and used only by the recorder.
// Review 140 (M4): 'recorded' = an ECG frame arrived in this session (frames > 0, reset only at START), not the ECG start's acceptance; a storage failure ('could not write the ECG
// file') stops as before; the retry count starts again only after 60 s of ECG data following an accepted start (okAfterData), so a failure right after each start backs off to 60 s.

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

public final class H10RetryTest {
    private H10RetryTest() {}

    static final String SRC = "app/src/main/java/com/noop/mgecg/";
    static final String TAG = "// 0.140.0 H10RETRY";
    /** DayLogActivity.java of 0.139.0 (H10FreezeTest's pin before 0.140.0): the file with every H10RETRY insertion stripped must be exactly this. */
    static final String DAYLOG_0139_SHA = "d63b61aa59a64faff5e1a3dc274df12e49dbb34811a629ef7f7567ef51c7ded8";

    static String sha(byte[] d) throws Exception { StringBuilder s = new StringBuilder(); for (byte x : MessageDigest.getInstance("SHA-256").digest(d)) s.append(String.format("%02x", x & 255)); return s.toString(); }
    static int count(String s, String sub) { int n = 0; for (int i = s.indexOf(sub); i >= 0; i = s.indexOf(sub, i + 1)) n++; return n; }

    public static void main(String[] a) throws Exception {
        T.suite("H10RetryTest");
        rules();
        fourteenDec();
        source();
        System.exit(T.done());
    }

    static void rules() {
        T.ok("keep: wanted and an ECG frame received", H10Retry.keep(true, true, "could not switch on notifications (status 133)"));
        T.ok("keep: not before the session's first ECG frame (START still shows the reason)", !H10Retry.keep(true, false, "could not switch on notifications (status 133)"));
        T.ok("keep: not after STOP", !H10Retry.keep(false, true, "x"));
        T.ok("keep: not when neither", !H10Retry.keep(false, false, "x"));
        T.ok("keep: a storage failure stops as before (M4)", !H10Retry.keep(true, true, "could not write the ECG file: java.io.IOException: ENOSPC (No space left on device)"));
        T.ok("keep: a null reason is not storage", H10Retry.keep(true, true, null));
        T.ok("storage: the ECG file write only", H10Retry.storage("could not write the ECG file: x") && !H10Retry.storage("ECG start refused, code 6: x") && !H10Retry.storage(null));
        long c0 = 1797240000000L;
        T.eq("okAfterData: no accepted start = no reset", 0L, H10Retry.okAfterData(0L, c0));
        T.eq("okAfterData: 59.999 s of data after the start = no reset", 0L, H10Retry.okAfterData(c0, c0 + 59999L));
        T.eq("okAfterData: 60 s of data = reset", c0, H10Retry.okAfterData(c0, c0 + 60000L));
        T.eq("okAfterData: no frame since the start (an older frame time) = no reset", 0L, H10Retry.okAfterData(c0, c0 - 5000L));
        long[] want = { 5000L, 10000L, 20000L, 40000L, 60000L, 60000L, 60000L };
        for (int n = 1; n <= want.length; n++) T.eq("delay of reconnect " + n, want[n - 1], H10Retry.delayMs(n));
        T.eq("delay of a count of 0 (guard) = the first step", 5000L, H10Retry.delayMs(0));
        T.eq("delay of a very large count = 60 s", 60000L, H10Retry.delayMs(1000000));
        long s0 = 1797230149000L;
        T.eq("first retry of a session", 1, H10Retry.nextFails(0, 0L, 0L, s0));
        T.eq("second retry, no ECG start accepted in between", 2, H10Retry.nextFails(1, s0 + 60000L, s0 + 1000L, s0));
        T.eq("fifth retry", 5, H10Retry.nextFails(4, s0 + 60000L, s0 + 1000L, s0));
        T.eq("an ECG start accepted after the last retry: back to 1", 1, H10Retry.nextFails(4, s0 + 60000L, s0 + 70000L, s0));
        T.eq("the last retry belongs to an earlier session: 1", 1, H10Retry.nextFails(7, s0 - 1000L, 0L, s0));
        T.eq("an accepted start at the same ms as the retry does not reset", 3, H10Retry.nextFails(2, s0 + 5000L, s0 + 5000L, s0));
        String l = H10Retry.line("could not switch on notifications (status 133)", 2, 10000L, true, true);
        T.ok("log line: RETRY first, the reason, kept, the number, the wait " + l, l.startsWith("RETRY could not switch on notifications (status 133): the session is kept (no STOP)") && l.contains("reconnect 2 in 10 s") && l.contains("the accelerometer") && l.contains("H10 memory"));
        String l2 = H10Retry.line("x", 1, 5000L, false, false);
        T.ok("log line without ACC / H10 memory names neither " + l2, !l2.contains("accelerometer") && !l2.contains("H10 memory") && l2.contains("reconnect 1 in 5 s"));
        T.eq("panel words", "could not switch on notifications (status 133): trying again in 20 s", H10Retry.status("could not switch on notifications (status 133)", 20000L));
    }

    /** 14 Dec: the two failures were CCCD status 133 on a reconnect of a session that had recorded since START. Model of failStop's choice and the waits. */
    static void fourteenDec() {
        // session from 06:35:49 recording (everConnected), failure at 08:38:35: kept, first reconnect after 5 s
        long start = 1797230149000L, fail1 = 1797237515823L;
        boolean kept = H10Retry.keep(true, true, "could not switch on notifications (status 133)");
        int n = H10Retry.nextFails(0, 0L, start + 60000L, start);
        T.ok("08:38:35 failure: session kept (0.139.0 stopped here until START at 09:22:30)", kept && n == 1 && H10Retry.delayMs(n) == 5000L);
        // out of range for 44 min: the setup keeps failing; waits grow to 60 s and stay there; over 44 min that is at most about 50 tries
        long t = fail1; int fails = 0; long last = 0L; int tries = 0;
        while (t < fail1 + 44L * 60000L) { fails = H10Retry.nextFails(fails, last, start + 60000L, start); last = t; t += H10Retry.delayMs(fails) + 3000L; tries++; }
        T.ok("44 min of failures: " + tries + " tries, never fewer than one a minute, never more than one each 5 s", tries >= 40 && tries <= 60);
        // the ECG start accepted again: the next failure starts at 5 s
        T.eq("after recording resumed, the next failure waits 5 s", 5000L, H10Retry.delayMs(H10Retry.nextFails(fails, last, last + 30000L, start)));
        // a failure before the first frame of a session: not kept (START by hand, reason shown), as 0.139.0
        T.ok("a failure at START (first connect) is not kept", !H10Retry.keep(true, false, "could not switch on notifications (status 133)"));
        // review 140 M4: a failure right after every accepted ECG start (before 60 s of data): the count grows, the waits reach 60 s (no 5-s loop)
        int f2 = 0; long last2 = 0L, now2 = start + 3600000L; long sum = 0L;
        for (int k = 0; k < 12; k++) { long cp = now2 + 4000L, lastFrame = cp + 800L; now2 = lastFrame + 200L; f2 = H10Retry.nextFails(f2, last2, H10Retry.okAfterData(cp, lastFrame), start); last2 = now2; sum += H10Retry.delayMs(f2); now2 += H10Retry.delayMs(f2); }
        T.eq("failure after each accepted start: the 12th wait is 60 s", 60000L, H10Retry.delayMs(f2));
        T.ok("... 12 cycles take at least 8 min, not 1 min of 5-s tries (" + (sum / 1000L) + " s)", sum >= 480000L);
    }

    static String strip(String src, String tag, List<String> single, int[] nBlocks, StringBuilder blocks) { return H10RecTest.strip(src, tag, single, blocks, nBlocks); }

    static void source() throws Exception {
        // was: String src = T.text(SRC + "DayLogActivity.java");      // 0.145.0 COPYH (was)
        String src = UpdateCheckTest.un145(T.text(SRC + "DayLogActivity.java"));      // 0.145.0 COPYH
        List<String> single = new ArrayList<>(); int[] nb = { 0 }; StringBuilder blocks = new StringBuilder();
        String kept = strip(src, TAG, single, nb, blocks);
        T.eq("DayLogActivity.java with the H10RETRY insertions stripped = 0.139.0 byte for byte (SHA-256)", DAYLOG_0139_SHA, sha(kept.getBytes(StandardCharsets.UTF_8)));
        T.eq("H10RETRY blocks: file header, retrySetup", 2, nb[0]);
        T.eq("H10RETRY single lines: the failStop hook", 1, single.size());
        T.ok("the hook is failStop's first statement, on the session's ECG frames and the reason", src.contains("    private static void failStop(String msg) {\n        if (H10Retry.keep(wanted, frames > 0L, msg)) { retrySetup(msg); return; }      " + TAG));
        T.ok("... and failStop's old body follows it unchanged", Pattern.compile("retrySetup\\(msg\\); return; \\}      " + Pattern.quote(TAG) + "[^\n]*\n        log\\(\"FAIL \" \\+ msg\\);\n        wanted = false;").matcher(src).find());
        String c1 = NoDeleteGuardTest.codeOf(src);
        int resets = 0; for (String ln : c1.split("\n")) if (!ln.contains("private static long") && Pattern.compile("(^|[^A-Za-z0-9_.])frames\\s*(=[^=]|\\+=|-=|--)").matcher(ln).find()) resets++;
        T.eq("frames is set in one place (START) besides its declaration and counted in one place (each ECG frame)", "1 1", resets + " " + count(c1, "frames++"));
        T.ok("... the reset in start(), the count in onData", RingMeaningTest.method(src, "public static synchronized void start(Context c, boolean record) {").contains("frames = 0L") && RingMeaningTest.method(src, "    private static void onData(byte[] v) {").contains("frames++"));
        String code = NoDeleteGuardTest.codeOf(blocks.toString());
        T.eq("retrySetup is called only by the hook", 1, count(NoDeleteGuardTest.codeOf(src), "retrySetup(msg)"));
        T.ok("retrySetup drops the link as onLost does (closeGatt, closeEcgFile, recording false) and posts the reconnect after the backoff",
                code.contains("closeGatt();") && code.contains("closeEcgFile();") && code.contains("recording = false;") && code.contains("H.removeCallbacks(reconnect);") && code.contains("H.postDelayed(reconnect, d);")
                && code.indexOf("closeGatt();") < code.indexOf("H.postDelayed(reconnect, d);"));
        T.ok("retrySetup: the count (reset only after 60 s of data) and the wait from H10Retry, one log line, the panel words", code.contains("retryFails = H10Retry.nextFails(retryFails, retryLastMs, H10Retry.okAfterData(cpOkMs, lastFrameMs), sessionStamp * 1000L);") && code.contains("long d = H10Retry.delayMs(retryFails);")
                && code.contains("log(H10Retry.line(msg, retryFails, d, accSession, recSession));") && code.contains("set(H10Retry.status(msg, d));"));
        T.ok("retrySetup clears the connect timeouts (a stale one would cut the new connect short)", code.contains("H.removeCallbacks(connectTimeout); H.removeCallbacks(autoTimeout);"));
        for (String no : new String[] { "finishStop(", "failStop(", "writeCp(", "wakeTick(", "H.removeCallbacks(watchdog", "H.removeCallbacks(notifyTick", "recFinishing(", "recUnreachable(", "accStopAfterEcg(", "DayLogService.stop", "unregisterReceiver" })
            T.ok("retrySetup never calls / uses '" + no + "'", !code.contains(no));
        java.util.regex.Matcher asg = java.util.regex.Pattern.compile("(^|[^A-Za-z0-9_.])(wanted|everConnected|attempts|recordToFile|sessionStamp|cpOkMs|lastFrameMs|kickPending|accSession|recSession|accOn|recOn)\\s*(=[^=]|\\+\\+|--|\\+=)").matcher(code);
        List<String> wrote = new ArrayList<>(); while (asg.find()) wrote.add(asg.group(2));
        T.ok("retrySetup writes no session / watchdog / setting field " + wrote, wrote.isEmpty());
        // only stop(), failStop and finishStop end a session (set wanted = false)
        String c0 = NoDeleteGuardTest.codeOf(src); List<String> enders = new ArrayList<>();
        java.util.regex.Matcher wf = java.util.regex.Pattern.compile("(^|[^A-Za-z0-9_.])wanted = false").matcher(c0);
        while (wf.find()) { int i = wf.start(); int ls = c0.lastIndexOf('\n', i) + 1; if (c0.substring(ls, i).contains("boolean")) continue;      // the field's declaration
            int m = Math.max(c0.lastIndexOf("private static void ", i), c0.lastIndexOf("public static synchronized void ", i));
            String sig = c0.substring(m, c0.indexOf('(', m)); enders.add(sig.substring(sig.lastIndexOf(' ') + 1));
        }
        T.eq("the methods that end a session (wanted = false)", Arrays.asList("stop", "failStop", "finishStop"), enders);
        // the reconnect loop itself never gives up on a session that has recorded
        T.ok("onLost ends only a session that never recorded", src.contains("if (!everConnected && attempts >= 2) { failStop("));
        T.ok("the reconnect runnable returns only when not wanted", src.contains("            synchronized (PolarH10.class) {\n                if (!wanted) return;\n                attempts++;"));
        // H10Retry pure, used only by the recorder
        String h = T.text(SRC + "H10Retry.java");
        T.ok("H10Retry.java has no android. reference (pure Java)", !java.util.regex.Pattern.compile("(^|[^A-Za-z0-9_.\"/])android\\.[a-z]+\\.[A-Z*]", java.util.regex.Pattern.MULTILINE).matcher(h).find());
        for (String no : new String[] { "BluetoothGatt", "writeCharacteristic", "PolarPmd", "BluetoothAdapter", "BluetoothDevice", "MainActivity", "Protocol.", "PolarH10", "FileWriter", "FileOutputStream" })
            T.ok("H10Retry.java: no '" + no + "'", !h.contains(no));
        List<String> users = new ArrayList<>(); File[] fs = T.repo(SRC).listFiles(); Arrays.sort(fs);
        for (File x : fs) { String nm = x.getName(); if (!nm.endsWith(".java") || nm.equals("H10Retry.java")) continue; if (NoDeleteGuardTest.codeOf(new String(Files.readAllBytes(x.toPath()), StandardCharsets.UTF_8)).contains("H10Retry")) users.add(nm); }
        T.eq("only the H10 recorder uses H10Retry", Arrays.asList("DayLogActivity.java"), users);
    }
}
