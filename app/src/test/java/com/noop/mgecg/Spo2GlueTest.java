package com.noop.mgecg;

// FILE VERSION 0.147.0 (19 Dec 2026): (FIXDG1) the SendGate guard scan reads code only (gates(): comments blanked, line numbers kept) and the probes show a live guard turned into a comment or a string drops the gated count 17 -> 16 (FIX-D; tags made strippable at the merge).
// FILE VERSION 0.146.0 (18 Dec 2026): (GLUE) NEW. L-BLE's strap glue: Spo2Glue's pure decisions (night key, window / report jobs, alarm times, lateness, the reading-wait rule, the
// holds, event 108 / 81 / 82 reply reads on real frames, R18 / R20 reads), RawCapture's D1 helpers, and source checks of MainActivity / LoggerAlarm(+Receiver) / EcgPage / ReadingPull:
// every direct write of the command characteristic has the SendGate line in front of it, isForbiddenOpcode ends in the allow-list, the hold and the guarded flag sit where they must,
// the five 119 buttons are not added, the raw capture's 81 is revision 2, the glue block sends only 26 / 62-probe / 81 / 82 / 84 / 106 through sendPuffinPayload, the alarms and their
// dispatch, copy H returns first in every static entry; and each of the seven files with its 0.146.0 lines out (UpdateCheckTest.un145 rules, tag 0.146.0) = 0.145.0 (git e83c46c).

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.TimeZone;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Spo2GlueTest {
    private Spo2GlueTest() {}

    static final String SRC = "app/src/main/java/com/noop/mgecg/";
    /** git e83c46c (0.145.0): SHA-256 of each file this builder edited. */
    static final String[][] BASE_0145 = {
        { "MainActivity.java", "287fa07afa95b2c8b4f9f138f5ef8e38de2a27f26e84da05e0f21b5fbb45502b" },
        { "LoggerAlarm.java", "4631f2eca04366f81f0d96e90d43b93e9e0a3abb5080d2659c3e3e7cf0692bf7" },
        { "LoggerAlarmReceiver.java", "66a51b9ec1844138eaec8ea0a54364bea35037856c409d10dd7c2a5876b46e89" },
        { "RawCapture.java", "6d953e2a6fb81442441558b249d3bba24b571678eca130712851ccf6c907898d" },
        { "EcgPage.java", "ab679705f6cb38c9e5aa78169829c5c0fed196bef8929a5042223d3dc30916a1" },
        { "ReadingPull.java", "2d722f1540b40cd7e21297fb30c619cb9ff0364793a6ecb527b9b15483678fb1" },
        { "InReadingProbe.java", "1c1b617089d6073cc126568eb1593f253efbe886a91ec78ce74c7031bea3aa7e" },
    };

    public static void main(String[] a) throws Exception {
        T.suite("Spo2GlueTest");
        night();
        jobs();
        wait_();
        holds();
        frames();
        d1();
        source();
        stripBack();
        System.exit(T.done());
    }

    static void night() {
        TimeZone utc = TimeZone.getTimeZone("UTC");
        long d = 1797292800000L;      // 2026-12-15 00:00 UTC
        String k23 = Spo2Glue.nightKey(d - 3600000L, utc), k07 = Spo2Glue.nightKey(d + 7 * 3600000L, utc), k13 = Spo2Glue.nightKey(d + 13 * 3600000L, utc);
        T.eq("night key: 23:00 and 07:00 the next morning are one night", k23, k07);
        T.eq("night key: the evening's date", "20261214", k23);
        T.ok("night key: 13:00 starts the next night", !k13.equals(k07) && k13.equals("20261215"));
    }

    static Spo2Catch.Plan plan(long now, long... slots) {
        Spo2Catch.Plan p = new Spo2Catch.Plan(); p.ok = true; p.slots = slots; p.slotHf = new boolean[slots.length]; p.now = now;
        p.k = Spo2Catch.indexAfter(p, now); p.nextT = p.k >= 0 ? slots[p.k] : -1L; return p;
    }

    static void jobs() {
        long now = 1797300000L;
        Spo2Catch.Plan p = plan(now + 30, now - 1200, now + 600, now + 1800, now + 3000);
        StringBuilder why = new StringBuilder();
        T.eq("window job: off", null, Spo2Glue.windowJob(p, false, true, 0, 0, false, now, why)); T.eq("why off", "catches off", why.toString());
        T.eq("window job: A4 not passed", null, Spo2Glue.windowJob(p, true, false, 0, 0, false, now, why)); T.ok("why A4", why.toString().startsWith("A4"));
        Spo2Catch.Plan bad = new Spo2Catch.Plan(); bad.why = "newest state 0 (not SLEEP)";
        T.eq("window job: plan not ok", null, Spo2Glue.windowJob(bad, true, true, 0, 0, false, now, why)); T.ok("why names the plan", why.toString().contains("newest state 0"));
        Spo2Glue.Job j = Spo2Glue.windowJob(p, true, true, 0, 0, false, now, why);
        T.ok("catch mode 0: T + 4", j != null && j.kind == Spo2Glue.J_CATCH && j.windowS == now + 600 && j.startS == now + 604 && j.ms == 90000 && j.label.equals(Spo2Catch.LABEL));
        T.eq("catch: alarm at T - 63 (the T - 60 probe first)", now + 537, Spo2Glue.alarmS(j));
        Spo2Glue.Job j1 = Spo2Glue.windowJob(p, true, true, 1, 3, false, now, why);
        T.eq("catch mode 1, odd catch: T - 20", now + 580, j1.startS);
        T.eq("catch mode 1 odd: alarm T - 63 still (T - 60 before T - 20)", now + 537, Spo2Glue.alarmS(j1));
        T.eq("catch mode 1, even catch: T + 4", now + 604, Spo2Glue.windowJob(p, true, true, 1, 2, false, now, why).startS);
        T.eq("18 catches tonight: none (FIX146: the cap is 18, SMOKE146 S1)", null, Spo2Glue.windowJob(p, true, true, 0, 18, false, now, why)); T.ok("why 18", why.toString().startsWith("18 catches"));
        Spo2Glue.Job s = Spo2Glue.windowJob(p, true, true, 0, 12, true, now, why);
        T.ok("A5 slot test: the first window k >= 1 whose T - 300 is 30 s ahead (k 1 = now + 600: T - 300 = now + 300)", s != null && s.kind == Spo2Glue.J_SLOT && s.k == 1 && s.windowS == now + 600 && s.startS == now + 300 && s.ms == 1800000);
        T.ok("A5 slot test is not held by the catch cap", s != null);
        Spo2Catch.Plan near = plan(now + 30, now - 1200, now + 200, now + 1400);
        Spo2Glue.Job s2 = Spo2Glue.windowJob(near, true, true, 0, 0, true, now, why);
        T.ok("A5: k 1 too close (T - 300 in the past): k 2", s2 != null && s2.k == 2 && s2.startS == now + 1100);
        T.eq("slot alarm = start - 3", now + 1097, Spo2Glue.alarmS(s2));
        Spo2Catch.Plan none = plan(now + 30, now - 1200); none.ok = true;
        T.eq("no next window: none", null, Spo2Glue.windowJob(none, true, true, 0, 0, false, now, why));
        // encode / decode
        Spo2Glue.Job back = Spo2Glue.Job.decode(j.encode());
        T.ok("job encode / decode", back != null && back.kind == j.kind && back.startS == j.startS && back.windowS == j.windowS && back.k == j.k && back.ms == j.ms && back.label.equals(Spo2Catch.LABEL));
        for (String b : new String[] { null, "", "x", "1;2", "7;10;10;1;1;0", "1;-5;0;0;0;0" }) T.eq("decode junk '" + b + "' = null", null, Spo2Glue.Job.decode(b));
        // lateness
        T.ok("catch startable to start + 20 s", Spo2Glue.startable(j, j.startS + 20) && !Spo2Glue.startable(j, j.startS + 21));
        Spo2Glue.Job e = Spo2Glue.ev120Job(now - 3000, now, null, true, true, why);
        double t120 = Spo2Catch.next120(now - 3000, now + 110);
        T.ok("report job: predicted = anchor + 7,200.06 n after now + 110, start = predicted - 100, 110 s", e != null && e.kind == Spo2Glue.J_EV120 && e.windowS == (long) Math.floor(t120) && e.startS == (long) Math.floor(t120 - 100) && e.ms == 110000);
        T.ok("report startable to start + 30 s", Spo2Glue.startable(e, e.startS + 30) && !Spo2Glue.startable(e, e.startS + 31));
        T.eq("report alarm = start - 3", e.startS - 3, Spo2Glue.alarmS(e));
        Spo2Catch.Plan w = plan(now, (long) Math.floor(t120) - 40);
        Spo2Glue.Job e2 = Spo2Glue.ev120Job(now - 3000, now, w, true, true, why);
        T.ok("report near a window (within 60 s): the next report instead", e2 != null && Math.abs(e2.windowS - (long) Math.floor(t120 + 7200.06)) <= 1);
        T.eq("report: no anchor", null, Spo2Glue.ev120Job(0, now, null, true, true, why));
        T.eq("report: off", null, Spo2Glue.ev120Job(now - 3000, now, null, false, true, why));
        T.eq("report: A4 not passed", null, Spo2Glue.ev120Job(now - 3000, now, null, true, false, why));
        T.ok("earliest of two jobs", Spo2Glue.earliest(j, e) == (Spo2Glue.alarmS(j) <= Spo2Glue.alarmS(e) ? j : e) && Spo2Glue.earliest(null, e) == e && Spo2Glue.earliest(j, null) == j);
    }

    static void wait_() {
        T.eq("reading: nothing runs: start now", Spo2Glue.START_NOW, Spo2Glue.readingAction(0, false));
        T.eq("reading: a catch with 84 s left: wait", Spo2Glue.WAIT, Spo2Glue.readingAction(84000, false));
        T.eq("reading: a catch just started (122 s with its stop check): wait", Spo2Glue.WAIT, Spo2Glue.readingAction(122000, false));
        T.eq("reading: a long capture: start, held", Spo2Glue.START_HELD, Spo2Glue.readingAction(122001, false));
        T.eq("reading: a lead run's shared start: start, held", Spo2Glue.START_HELD, Spo2Glue.readingAction(5000, true));
        T.ok("wait text for a catch", Spo2Glue.waitText(Spo2Catch.LABEL, 83200).startsWith("SpO2 catch running, 84 s."));
        T.ok("wait text for a guided-test catch", Spo2Glue.waitText("[GTEST A6] [SPO2 CATCH]", 1000).startsWith("SpO2 catch running, 1 s."));
        T.ok("wait text for a report capture", Spo2Glue.waitText(Spo2Glue.EV120_LABEL, 5000).startsWith("Strap report capture running, 5 s"));
        T.ok("wait text says how to cancel", Spo2Glue.waitText("[GTEST G2]", 5000).endsWith("Tap here to cancel."));
        // a timed capture's close + 2 s keeps every planned one within the wait (catch 120 s, report 110 + 10 s)
        T.ok("catch left at its start <= the wait", Spo2Glue.CATCH_CHECK_S * 1000L + 2000L <= Spo2Glue.WAIT_MAX_MS);
        T.ok("report capture left at its start <= the wait", Spo2Catch.EV120_MS + Spo2Glue.CLOSE_AFTER_MS + 2000L <= Spo2Glue.WAIT_MAX_MS);
    }

    static void holds() {
        String L = Spo2Catch.LABEL;
        for (int cmd : new int[] { 81, 82, 106 }) {
            T.ok("held while a catch runs: " + cmd + " of the reading", Spo2Glue.holds(cmd, "START_RAW_DATA [TEST IMU rev2 330000 ms]", L, true));
            T.ok("not held when none runs: " + cmd, !Spo2Glue.holds(cmd, "X", L, false));
            T.ok("the catch's own " + cmd + " passes", !Spo2Glue.holds(cmd, "STOP_RAW_DATA " + L, L, true));
        }
        T.ok("the guard's stop is held", Spo2Glue.holds(82, "STOP_RAW_DATA [GUARD]", L, true));
        T.ok("a guided-test catch label passes its own", !Spo2Glue.holds(81, "START_RAW_DATA rev2 120000 ms [GTEST A6] [SPO2 CATCH]", "[GTEST A6] [SPO2 CATCH]", true));
        T.ok("the raw capture's own label does not pass a catch's hold", Spo2Glue.holds(81, "START_RAW_DATA " + RawCapture.LABEL, L, true));
        for (int cmd = 0; cmd < 256; cmd++) if (cmd != 81 && cmd != 82 && cmd != 106 && Spo2Glue.holds(cmd, "X", L, true)) { T.ok("only 81 / 82 / 106 held (" + cmd + ")", false); break; }
        T.ok("only 81 / 82 / 106 are held (0..255)", true);
        T.ok("a null name is held", Spo2Glue.holds(106, null, L, true));
        T.ok("no label: nothing held", !Spo2Glue.holds(81, "X", "", true) && !Spo2Glue.holds(81, "X", null, true));
        T.eq("Spo2Catch.holds agrees for the catch label", Spo2Catch.holds(82, "STOP_RAW_DATA [GUARD]", true), Spo2Glue.holds(82, "STOP_RAW_DATA [GUARD]", L, true));
    }

    static byte[] hex(String s) { s = s.replace(" ", ""); byte[] b = new byte[s.length() / 2]; for (int i = 0; i < b.length; i++) b[i] = (byte) Integer.parseInt(s.substring(2 * i, 2 * i + 2), 16); return b; }

    static byte[] r18(long idx, long ts, int state, int b82, int b10) {
        byte[] f = new byte[124]; f[0] = (byte) 0xAA; f[1] = 1; f[8] = 47; f[9] = 18; f[10] = (byte) b10;
        for (int i = 0; i < 4; i++) { f[11 + i] = (byte) (idx >>> (8 * i)); f[15 + i] = (byte) (ts >>> (8 * i)); }
        f[81] = (byte) (state << 4); f[82] = (byte) b82; return f;
    }

    static byte[] r20(long idx, long ts) {
        byte[] f = new byte[2140]; f[0] = (byte) 0xAA; f[1] = 1; f[8] = 47; f[9] = 20;
        for (int i = 0; i < 4; i++) { f[11 + i] = (byte) (idx >>> (8 * i)); f[15 + i] = (byte) (ts >>> (8 * i)); }
        return f;
    }

    static void frames() {
        // event 108 payloads as stored (EVENTS_all, copy A): 00 | ts | sub | length 4 | 01 rr 00 00
        T.eq("event 108: rate 50 (a capture starts)", 50, Spo2Glue.ev108Rate(hex("00666ADF6A6606040001320000")));
        T.eq("event 108: rate 25 (back)", 25, Spo2Glue.ev108Rate(hex("00A46ADF6AAE07040001190000")));
        T.eq("event 108: ts", 0x6ADF6A66L, Spo2Glue.eventTs(hex("00666ADF6A6606040001320000")));
        T.eq("event 108: the 1-byte stub", -1, Spo2Glue.ev108Rate(hex("00")));
        T.eq("event 108: another inner revision", -1, Spo2Glue.ev108Rate(hex("00666ADF6A6606040002320000")));
        // 81 / 82 replies (lablog A, 9-10 Nov)
        long[] r1 = Spo2Glue.reply81(hex("AA 01 10 00 01 00 20 81 24 91 51 99 01 01 00 5C 26 05 00 00 86 0A 37 5C"));
        T.eq("81 reply, revision 1: result 1, 86,400,000 ms (24 h)", "[1, 1, 86400000]", Arrays.toString(r1));
        T.eq("81 re-send during a timer: result 0, the time left", "[0, 1, 83121000]", Arrays.toString(Spo2Glue.reply81(hex("AA 01 10 00 01 00 20 81 24 54 51 A4 00 01 68 53 F4 04 00 00 6C AC 75 74"))));
        T.eq("81 reply, revision 2: 330,000 ms", "[1, 2, 330000]", Arrays.toString(Spo2Glue.reply81(hex("AA 01 10 00 01 00 20 81 24 F9 51 23 01 02 10 09 05 00 00 00 7E AD EB 1D"))));
        T.eq("82 reply: result 1", 1, Spo2Glue.reply82(hex("AA 01 0C 00 01 00 27 11 24 C0 52 10 01 01 00 00 62 1F DB 4C")));
        T.eq("82 reply (revision 0 stop): result 0", 0, Spo2Glue.reply82(hex("AA 01 0C 00 01 00 27 11 24 EA 52 F2 00 01 00 00 6A 8A BE CD")));
        T.eq("an 82 reply is not an 81 reply", null, Spo2Glue.reply81(hex("AA 01 0C 00 01 00 27 11 24 C0 52 10 01 01 00 00 62 1F DB 4C")));
        T.eq("an 81 reply is not an 82 reply", -1, Spo2Glue.reply82(hex("AA 01 10 00 01 00 20 81 24 F9 51 23 01 02 10 09 05 00 00 00 7E AD EB 1D")));
        // R18 / R20
        List<byte[]> fr = new ArrayList<>();
        fr.add(r18(10, 1000, 1, 0, 0x80)); fr.add(r18(12, 1002, 2, 0, 0)); fr.add(r18(11, 1001, 2, 95, 0)); fr.add(r20(5, 1001)); fr.add(r20(6, 1050));
        T.eq("newest state by record index", 2, Spo2Glue.newestState(fr));
        T.ok("hasState 2 / not 0", Spo2Glue.hasState(fr, 2) && !Spo2Glue.hasState(fr, 0));
        T.eq("R18 span", "[1000, 1002]", Arrays.toString(Spo2Glue.r18Span(fr)));
        T.eq("no R18: no span", null, Spo2Glue.r18Span(new ArrayList<byte[]>()));
        T.eq("R20 newest in range", 1050L, Spo2Glue.r20LastTs(fr, 1000, 1100));
        T.eq("R20 none in range", -1L, Spo2Glue.r20LastTs(fr, 1100, 1200));
        T.eq("window seconds (b82 != 0 in T-2 .. T+35)", 1, Spo2Glue.windowSeconds(fr, 1000));
        T.ok("covers", Spo2Glue.covers(fr, 1002) && !Spo2Glue.covers(fr, 1003));
        T.eq("newest state without R18", -1, Spo2Glue.newestState(null));
    }

    static void d1() {
        T.eq("D1 chunk: 60 min left -> 600,000 (the clamp)", 600000, RawCapture.chunkMs(3600000L));
        T.eq("D1 chunk: 5 min left -> 330,000 (+ 30 s: the app's stop ends it)", 330000, RawCapture.chunkMs(300000L));
        T.eq("D1 chunk: nothing left -> 30,000", 30000, RawCapture.chunkMs(0L));
        T.eq("D1 chunk: never under 1,000", 30000, RawCapture.chunkMs(-5000L));
        T.eq("D1 body 600,000 = 02 C0 27 09 00", "[2, -64, 39, 9, 0]", Arrays.toString(RawCapture.body81(600000)));
        T.eq("D1 body = Spo2Catch.body", Arrays.toString(Spo2Catch.body(90000)), Arrays.toString(RawCapture.body81(90000)));
        T.ok("D1 re-send needed past 570 s left", RawCapture.needsResend(570001L) && !RawCapture.needsResend(570000L));
        T.eq("D1 after a re-send that found 10 s left: again 1 s after it ends", 11000L, RawCapture.nextResendMs(0, 10000L));
        T.eq("D1 after an accepted send: 590 s", 590000L, RawCapture.nextResendMs(1, 600000L));
        T.eq("D1 no reply: 590 s", 590000L, RawCapture.nextResendMs(-1, 0L));
        T.eq("D1 result 0 with a long left (odd): 590 s", 590000L, RawCapture.nextResendMs(0, 800000L));
        T.ok("D1 stop verify lines", RawCapture.stopVerifyLine(1, 1, false).endsWith(" ok") && RawCapture.stopVerifyLine(1, 0, true).contains("sent once more") && RawCapture.stopVerifyLine(2, -1, false).startsWith("CAPTURE_STOP_VERIFY try=2 result=-1"));
        // a 60-min capture on a strap that keeps every timer: sends at 0, 590 (left 10 s: +11 s), 601, 1191 ... never a gap longer than ~1.4 s
        long t = 0, end = 3600000L, timerEnd = 0, gap = 0, prevEnd = 0; int sends = 0;
        long next = 0;
        while (next < end) {
            t = next; sends++;
            long left = end - t; int ms = RawCapture.chunkMs(left);
            int result; long val;
            if (t >= timerEnd) { result = 1; val = ms; gap = Math.max(gap, t - timerEnd); timerEnd = t + ms + 300; }
            else { result = 0; val = timerEnd - t; }
            long n1 = RawCapture.needsResend(left) ? RawCapture.RESEND_EVERY_MS : -1L, n2 = RawCapture.nextResendMs(result, val), step = n2 < RawCapture.RESEND_EVERY_MS ? n2 : n1;
            if (step < 0L || sends > 40) break;
            next = t + step;
        }
        T.ok("D1 simulation: the timer covers 60 min with gaps under 1.5 s (" + sends + " sends, max gap " + gap + " ms)", timerEnd >= end && gap <= 1500 && sends <= 14);
        T.ok("D1 line names the revision-2 start and the checked stop", RawCapture.line("CAPTURE_START", "user", 1797300000000L, 60, 1797300000000L, "x").startsWith("CAPTURE_START why=user (start 81 [02][ms] rev 2, at most 600 s a send, re-sent every 590 s + 106 [01 01]; stop 106 [01 00] + 82 [01], its result checked) length=60 min"));
    }

    static int count(String s, String sub) { int n = 0; for (int i = s.indexOf(sub); i >= 0; i = s.indexOf(sub, i + 1)) n++; return n; }

    static String block(String s, String tag) { int a = s.indexOf("// 0.146.0 " + tag + " begin"), b = s.indexOf("// 0.146.0 " + tag + " end"); return a >= 0 && b > a ? s.substring(a, b) : ""; }

    static String member(String s, String head) { int a = s.indexOf(head); if (a < 0) return ""; int d = 0, i = s.indexOf('{', a); for (int k = i; k < s.length(); k++) { char c = s.charAt(k); if (c == '{') d++; else if (c == '}' && --d == 0) return s.substring(a, k + 1); } return ""; }

    // 0.147.0 FIXDG1 begin
    // FIX-D G1: the SendGate guard scan on code only (audit_tests 4 / FIXLIST AUDIT-TESTS G1)
    /** The text with every comment blanked (// to the line end, and slash-star blocks, also over several lines), string and char literals kept, every line break kept,
     *  so line k of the result is line k of the file. */
    static String noComments(String s) {
        StringBuilder o = new StringBuilder(s.length()); int st = 0;      // 0 code, 1 line comment, 2 block comment, 3 string, 4 char literal
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i), nx = i + 1 < s.length() ? s.charAt(i + 1) : 0;
            if (st == 0) { if (c == '/' && nx == '/') { st = 1; i++; continue; } if (c == '/' && nx == '*') { st = 2; i++; continue; } if (c == '"') st = 3; else if (c == '\'') st = 4; o.append(c); }
            else if (st == 1) { if (c == '\n') { st = 0; o.append(c); } }
            else if (st == 2) { if (c == '*' && nx == '/') { st = 0; i++; } else if (c == '\n') o.append(c); }
            else { o.append(c); if (c == '\\' && nx != 0) { o.append(nx); i++; } else if (c == (st == 3 ? '"' : '\'')) st = 0; else if (c == '\n') st = 0; }
        }
        return o.toString();
    }

    /** {direct writes of the command characteristic, those with the SendGate line (if (gateRefuses(...)) { opDone(); return; }) in their queued write before every TX line,
     *  those whose TX lines all come after the gate}: comments do not count (noComments, then NoDeleteGuardTest.code per line); the TX lines are read with their strings. */
    static int[] gates(String ma) {
        String[] ls = noComments(ma).split("\n", -1);
        int sv = 0, gated = 0, txAfter = 0;
        for (int i = 0; i < ls.length; i++) if (NoDeleteGuardTest.code(ls[i]).contains("cmdWrite.setValue(")) {
            sv++;
            int e = i; while (e > Math.max(0, i - 80) && !NoDeleteGuardTest.code(ls[e]).contains("enqueue(")) e--;
            int g = -1; for (int k = e; k < i; k++) { String ck = NoDeleteGuardTest.code(ls[k]); if (ck.contains("if (gateRefuses(") && ck.contains("{ opDone(); return; }")) { g = k; break; } }
            boolean txBefore = false, txLater = false;
            for (int k = e; k < i; k++) { String x = ls[k].trim(); boolean tx = x.startsWith("line(\"TX") || x.startsWith("logRaw(\"TX"); if (tx && g >= 0 && k < g) txBefore = true; if (tx && g >= 0 && k > g) txLater = true; }
            if (g >= 0 && !txBefore) gated++;
            if (txLater) txAfter++;
        }
        return new int[] { sv, gated, txAfter };
    }

    /** The 166f58f scan (raw lines): kept only to show the hole the probes close. */
    static int rawGated(String ma) {
        String[] ls = ma.split("\n", -1); int gated = 0;
        for (int i = 0; i < ls.length; i++) if (NoDeleteGuardTest.code(ls[i]).contains("cmdWrite.setValue(")) {
            int e = i; while (e > Math.max(0, i - 80) && !ls[e].contains("enqueue(")) e--;
            for (int k = e; k < i; k++) if (ls[k].contains("if (gateRefuses(") && ls[k].contains("{ opDone(); return; }")) { gated++; break; }
        }
        return gated;
    }

    /** Line numbers (0-based) of the live guard lines, in file order. */
    static List<Integer> guardLines(String ma) {
        String[] ls = noComments(ma).split("\n", -1); List<Integer> out = new ArrayList<>();
        for (int i = 0; i < ls.length; i++) { String c = NoDeleteGuardTest.code(ls[i]); if (c.contains("if (gateRefuses(") && c.contains("{ opDone(); return; }")) out.add(i); }
        return out;
    }

    static String probe(String ma, int line, String how) {
        String[] ls = ma.split("\n", -1); String l = ls[line], ind = l.substring(0, l.length() - l.replaceAll("^\\s+", "").length()), body = l.trim();
        if (how.equals("was")) ls[line] = ind + "// was: " + body;
        else if (how.equals("inline")) ls[line] = ind + "/* " + body.replace("*/", "* /") + " */";
        else if (how.equals("block")) ls[line] = ind + "/*\n" + l + "\n" + ind + "*/";
        else if (how.equals("javadoc")) ls[line] = ind + "/**\n" + l + "\n" + ind + " */";
        StringBuilder b = new StringBuilder(); for (int i = 0; i < ls.length; i++) { if (i > 0) b.append('\n'); b.append(ls[i]); }
        return b.toString();
    }

    /** G1 probes on copies of MainActivity's text (the file itself is never changed): one live guard turned into a comment must take the gated count from 17 to 16. */
    static void gateProbes(String ma) {
        List<Integer> gl = guardLines(ma);
        T.eq("G1: 17 live guard lines (code only)", 17, gl.size());
        T.eq("G1: the comment stripper keeps every line (line k = line k)", ma.split("\n", -1).length, noComments(ma).split("\n", -1).length);
        T.eq("G1: the raw-text scan and the code-only scan agree on the real file", rawGated(ma), gates(ma)[1]);
        int[][] picks = { { 0 }, { 5 }, { 16 } };
        String[] hows = { "was", "inline", "block", "javadoc" };
        for (int[] pk : picks) for (String how : hows) {
            String p = probe(ma, gl.get(pk[0]), how);
            int[] g = gates(p);
            T.eq("G1 probe: guard #" + pk[0] + " as a '" + how + "' comment: still 17 writes", 17, g[0]);
            T.eq("G1 probe: guard #" + pk[0] + " as a '" + how + "' comment: 16 gated, not 17 (the scan must fail)", 16, g[1]);
            T.eq("G1 probe: guard #" + pk[0] + " as a '" + how + "' comment: 16 sites with the TX lines after the gate", 16, g[2]);
            if (how.equals("was") || how.equals("block")) T.eq("G1 probe: the 166f58f raw-text scan was fooled by guard #" + pk[0] + " as '" + how + "' (17: the hole this closes)", 17, rawGated(p));
        }
        // a guard moved inside a string literal is not code either
        String q = probe(ma, gl.get(3), "was").replace("// was: if (gateRefuses(", "String s0147 = \"if (gateRefuses(");
        T.eq("G1 probe: guard #3 inside a string literal: 16 gated", 16, gates(q)[1]);
        // the stripper itself
        T.eq("G1 noComments: line comment out, string with // and /* kept", "a = \"x // y /* z\"; \nb;", noComments("a = \"x // y /* z\"; // c\nb;"));
        T.eq("G1 noComments: block over lines out, line breaks kept, char literal kept", "x\n\n y = '/';", noComments("x/* a\n b\n */ y = '/';"));
        T.eq("G1 noComments: escaped quote in a string", "s = \"a\\\"// b\";", noComments("s = \"a\\\"// b\";"));
    }

    // 0.147.0 FIXDG1 end
    static void source() throws Exception {
        String ma = T.text(SRC + "MainActivity.java"), code = NoDeleteGuardTest.codeOf(ma);
        // was: String[] ls = ma.split("\n", -1);      // 0.147.0 FIXDG1 (was)
        // was: int sv = 0, gated = 0;      // 0.147.0 FIXDG1 (was)
        // was: int txAfter = 0;      // 0.147.0 FIXDG1 (was)
        // was: for (int i = 0; i < ls.length; i++) if (NoDeleteGuardTest.code(ls[i]).contains("cmdWrite.setValue(")) {      // 0.147.0 FIXDG1 (was)
            // was: sv++;      // 0.147.0 FIXDG1 (was)
            // was: int e = i; while (e > Math.max(0, i - 80) && !ls[e].contains("enqueue(")) e--;      // 0.147.0 FIXDG1 (was)
            // was: int g = -1; for (int k = e; k < i; k++) if (ls[k].contains("if (gateRefuses(") && ls[k].contains("{ opDone(); return; }")) { g = k; break; }      // 0.147.0 FIXDG1 (was)
            // was: boolean txBefore = false, txLater = false;      // 0.147.0 FIXDG1 (was)
            // was: for (int k = e; k < i; k++) { String x = ls[k].trim(); boolean tx = x.startsWith("line(\"TX") || x.startsWith("logRaw(\"TX"); if (tx && g >= 0 && k < g) txBefore = true; if (tx && g >= 0 && k > g) txLater = true; }      // 0.147.0 FIXDG1 (was)
            // was: if (g >= 0 && !txBefore) gated++;      // 0.147.0 FIXDG1 (was)
            // was: if (txLater) txAfter++;      // 0.147.0 FIXDG1 (was)
        // was: }      // 0.147.0 FIXDG1 (was)
        int[] gc = gates(ma); int sv = gc[0], gated = gc[1], txAfter = gc[2];      // 0.147.0 FIXDG1: the gate scan reads code only (audit_tests 4: a live guard turned into a '// was:' line or put inside /* */ passed the raw-text scan)
        gateProbes(ma);      // 0.147.0 FIXDG1
        T.eq("F1: the direct writes of the command characteristic (0.145.0: 17)", 17, sv);
        T.eq("F1: every one has the SendGate line in its queued write, before every TX line (FIX146 review N4: a refusal logs SENDGATE only)", 17, gated);
        T.eq("F1: the TX lines come after the gate decision at every site", 17, txAfter);
        T.eq("F1: one writeCharacteristic per write site (no new writer)", 17, count(code, ".writeCharacteristic("));
        String fo = member(ma, "    private static boolean isForbiddenOpcode(int op) {");
        T.ok("F1: isForbiddenOpcode ends in the SendGate allow-list (op >= 146 only as the was-line)", fo.contains("return !SendGate.allows(op, guardedPath(op));") && !NoDeleteGuardTest.codeOf(fo).contains("return op >= 146;"));
        T.ok("F1: the window probe's guard pass sits beside the other probes'", fo.indexOf("if (WindowProbe.passesGuard(op)) return false;") > fo.indexOf("if (InReadingProbe.passesGuard(op)) return false;") && fo.indexOf("if (InReadingProbe.passesGuard(op))") > 0);
        T.ok("F1: the guarded path = the four guards", ma.contains("static boolean guardedPath(int op) { return StrapRestart.passesGuard(op) || OpcodeReadProbe.passesGuard(op) || InReadingProbe.passesGuard(op) || WindowProbe.passesGuard(op); }"));
        String sp = member(ma, "    private void sendPuffinPayload(int cmd, byte[] payload, String name) {");
        int fb = sp.indexOf("if (isForbiddenOpcode(cmd)) {"), rh = sp.indexOf("if (RawCapture.holds("), ch = sp.indexOf("if (capHolds146(cmd, name)) return;"), lk = sp.indexOf("if (gatt == null || cmdWrite == null) {"), gp = sp.indexOf("final boolean guarded146 = guardedPath(cmd);"), en = sp.indexOf("enqueue(() -> {"), gw = sp.indexOf("if (gateRefuses(f, name, guarded146)) { opDone(); return; }");
        T.ok("sendPuffinPayload: forbidden check, the raw capture's hold, the timed captures' hold, the link, the guarded flag before the queue, the gate in the queued write", fb > 0 && rh > fb && ch > rh && lk > ch && gp > lk && en > gp && gw > en);
        T.ok("F1: every refusal also writes the SENDGATE key line", member(ma, "    private void logRefused(int op, String path) {").contains("logRaw(SendGate.refuseLine(op, path));"));
        for (String b : new String[] { "r24r25r26Btn", "ecgGateStartBtn", "deviceConfigDuringPullBtn", "realAppSeqBtn", "ecgGateValueTestBtn" })
            T.ok("F1: the 119 button " + b + " is no longer added (was-line only)", !code.contains("addToCurrentSection(" + b + ");") && ma.contains("// was: addToCurrentSection(" + b + ");      // 0.146.0 SENDGATE (was)"));
        String rs = member(ma, "    static int rawCaptureStart(Context c, int minutes) {");
        T.ok("D1: rawCaptureStart sends revision 2 through rawCap81 (no 81 [01] in its code)", rs.contains("m.rawCap81(\"start\");      // 0.146.0 D1") && !NoDeleteGuardTest.codeOf(rs).contains("sendPuffinPayload(81, new byte[] { 1 }"));
        T.ok("D1: 106 [01 01] kept 600 ms after the 81", rs.contains("sendPuffinPayload(106, new byte[] { 1, 1 }, \"TOGGLE_IMU_MODE_ON \" + RawCapture.LABEL), 600);"));
        String r81 = member(ma, "    void rawCap81(String why) {");
        T.ok("D1: rawCap81 sends RawCapture.body81(chunkMs) labelled, re-armed every 590 s while needed", r81.contains("sendPuffinPayload(81, RawCapture.body81(ms), \"START_RAW_DATA rev2 \" + ms + \" ms \" + RawCapture.LABEL);") && r81.contains("RawCapture.RESEND_EVERY_MS") && r81.contains("RawCapture.state(this, now) != RawCapture.RUNNING) return;"));
        String sp2 = member(ma, "    private void rawCapStopPair() {");
        T.ok("D1: the stop pair arms the check (399 ms, before the 82 at 400 ms) and ends the re-sends", sp2.contains("rawStop82Sent146(); }, 399);") && sp2.contains("rawResendStop146();") && sp2.contains("STOP_RAW_DATA \" + RawCapture.LABEL); }, 400);"));
        T.ok("D1: the stop check resends once (82 [01], labelled)", member(ma, "    private void rawStopVerify146() {").contains("sendPuffinPayload(82, new byte[] { 1 }, \"STOP_RAW_DATA \" + RawCapture.LABEL + \" (stop check, once more)\");"));
        // the glue block sends only these
        String glue = NoDeleteGuardTest.codeOf(block(ma, "GLUE"));
        Matcher m = Pattern.compile("sendPuffinPayload\\((\\d+),").matcher(glue); TreeSet<Integer> ops = new TreeSet<>(); int nLit = 0; while (m.find()) { ops.add(Integer.parseInt(m.group(1))); nLit++; }
        T.eq("the glue's literal sends: 26 battery, 81 start (revision 2 bodies), 82 stop, 84 body location, 106 IMU", "[26, 81, 82, 84, 106]", ops.toString());
        T.eq("the glue's only non-literal send: the window probe's permitted GET", count(glue, "sendPuffinPayload("), nLit + count(glue, "m.sendPuffinPayload(cmd, body, name);"));
        T.eq("one window-probe send", 1, count(glue, "m.sendPuffinPayload(cmd, body, name);"));
        T.ok("the glue's window-probe send checks permitted() first", glue.indexOf("if (!WindowProbe.permitted(cmd, body)) throw") > 0 && glue.indexOf("if (!WindowProbe.permitted(cmd, body)) throw") < glue.indexOf("m.sendPuffinPayload(cmd, body, name);"));
        for (String no : new String[] { "Protocol.", "writeCharacteristic", "puffinFrame", "labradorBytes", "setValue(", ".delete(", "execSQL", "Files.write(" }) T.ok("the glue never uses '" + no + "'", !glue.contains(no));
        T.ok("the 81 bodies of the glue are revision 2 (Spo2Catch.body / RawCapture.body81)", glue.contains("sendPuffinPayload(81, Spo2Catch.body(ms),") && glue.contains("sendPuffinPayload(81, RawCapture.body81(ms),") && count(glue, "sendPuffinPayload(81,") == 2);
        for (String st : new String[] { "static void spo2CatchSetEnabled(Context c, boolean on, int mode) {", "static String spo2CatchStatus(Context c) {", "static void spo2CatchAwakeTest(Context c, int ms) {", "static boolean spo2CatchA4Passed(Context c) {",
                "static GuidedTest.Hooks guidedHooks(Context c) {", "static void slotTestArm(Context c) {", "static String requestWindowProbe(final String plan) {", "static void spo2CatchAlarm(Context app) {", "static void gtestAlarm(final Context app) {", "static boolean readingWaitCancel() {" })
            T.ok("static entry exists: " + st, ma.contains("    " + st));
        for (String st : new String[] { "static void spo2CatchSetEnabled(Context c, boolean on, int mode) {", "static void spo2CatchAwakeTest(Context c, int ms) {", "static void slotTestArm(Context c) {", "static String requestWindowProbe(final String plan) {", "static void spo2CatchAlarm(Context app) {", "static void gtestAlarm(final Context app) {", "private String capStart(", "private String windowProbe146(" })
            T.ok("copy H returns first: " + st, member(ma, "    " + st).replaceAll("\\s", "").contains("{if(BuildConfig.COPY_H"));
        T.ok("the hooks: every pull end calls afterPull146 right after the stored-ECG analysis", ma.contains("        runStoredEcgAnalysisIfPending();\n        try { afterPull146(); }"));
        T.ok("the hooks: GuidedTest.afterPull is posted (never called inside a hook)", glue.contains("mainH.post(() -> { try { GuidedTest.afterPull(guidedHooks(MainActivity.this)); }"));
        T.ok("the hooks: pullNow posts the pull, scheduleAt sets the 7103 alarm", member(block(ma, "GLUE"), "        @Override public int pullNow(final String why) {").contains("m.mainH.post(") && member(block(ma, "GLUE"), "        @Override public void scheduleAt(double strapS, String why) {").contains("LoggerAlarm.scheduleGtest(app, at)"));
        T.ok("A2: the logger's interval through SleepPull and the catch guard", ma.contains("            long dueMs = pullDueMs146();") && ma.contains("if (now - DayLog.lastPullMs(this) >= dueMs && !pullAvoid146()) dayLogPullNow();") && glue.contains("SleepPull.dueMs(DayLog.intervalMin(this), lastState146, false)") && glue.contains("SleepPull.nearCatch(p, strapNowFloor(this))"));
        T.ok("B1: the day-log tick sets keepConsole from the day logger", glue.contains("FrameMonitor.keepConsole = DayLog.enabled(this);") && ma.contains("            tick146();      // 0.146.0 NIGHTCON"));
        T.ok("reading wait: before the start in onEcgStartStopTapped", ma.contains("        if (!ecgSessionRunning && readingWaits146()) return;      // 0.146.0 RWAIT") && ma.indexOf("if (!ecgSessionRunning && readingWaits146()) return;") < ma.indexOf("            startEcgScreenSession();\n        } else {"));
        T.ok("81 length: worked out in the 15-s lambda, not before it", ma.contains("mainH.postDelayed(() -> { if (ecgSessionRunning) { final int rawMs = Math.max(1000, Math.min(600000, (imuPlannedSec > 0 ? imuPlannedSec + 30 : 330) * 1000)); imuRev = 2;"));
        T.ok("replies and events: the hooks", ma.contains("if (envType == 0x24) { try { strapReply146(envCmd, value); }") && ma.contains("try { onStrapEvent146(id, payload); }") && ma.contains("try { WindowProbe.onDisconnected(); }"));
        T.ok("B8: only live events (not a pull's)", glue.contains("if (BuildConfig.COPY_H || pullAckActive) return;"));
        // alarms
        String la = T.text(SRC + "LoggerAlarm.java"), lr = T.text(SRC + "LoggerAlarmReceiver.java");
        T.ok("alarms: 7102 SPO2_CATCH, 7103 GTEST_TICK, the 15-min 7101 unchanged", la.contains("CATCH_CODE = 7102, GTEST_CODE = 7103") && la.contains("ACTION_CATCH = \"SPO2_CATCH\", ACTION_GTEST = \"GTEST_TICK\"") && la.contains("PendingIntent.getBroadcast(c, 7101, new Intent(c, LoggerAlarmReceiver.class),"));
        T.ok("alarms: the catch alarm needs the day logger, copy H none", la.contains("static boolean scheduleCatch(Context c, long atMs) { return DayLog.enabled(c) && exactAt(") && member(la, "    private static boolean exactAt(").contains("if (BuildConfig.COPY_H) return false;"));
        T.ok("receiver: the two actions dispatched first and returned", lr.indexOf("if (dispatch146(c, i)) return;") > 0 && lr.indexOf("if (dispatch146(c, i)) return;") < lr.indexOf("final PendingResult pr = goAsync();") && lr.contains("MainActivity.spo2CatchAlarm(app)") && lr.contains("MainActivity.gtestAlarm(app)"));
        // EcgPage and ReadingPull
        String ep = T.text(SRC + "EcgPage.java"), rp = T.text(SRC + "ReadingPull.java");
        T.ok("EcgPage: the page kept, the wait message, the battery start on its own sheet", ep.contains("        current = this;      // 0.146.0 GLUE") && ep.contains("static void showWait(String text) {") && ep.contains("if (sim == null) sim = new SimLabSheet(this, a); return sim.startBattery(st, d, planMs, thisPhonePlays);"));
        T.ok("EcgPage: a tap on the cue pill cancels the reading wait first", ep.contains("cuePill.setOnClickListener(v -> { if (MainActivity.readingWaitCancel()) {"));
        T.ok("ReadingPull: the battery session's files and the guided tests' files in the Full pull", rp.contains("BatteryRunner.pullMembers(dir, (long) t0)") && rp.contains("TestFiles.isTest(n)"));
        T.ok("InReadingProbe: the step cap keeps its file under ReadingPull's 200,000 B (950 x ~180 B)", InReadingProbe.MAX_STEPS <= 1000);
    }

    // ---- the strip-back: the canonical UpdateCheckTest.un146 (wave 3; the un145 rules with the 0.146.0 tag)
    static String un146(String t) { return UpdateCheckTest.un146(t); }

    static String sha(byte[] d) throws Exception { StringBuilder s = new StringBuilder(); for (byte x : MessageDigest.getInstance("SHA-256").digest(d)) s.append(String.format("%02x", x & 255)); return s.toString(); }

    static void stripBack() throws Exception {
        for (String[] f : BASE_0145) T.eq(f[0] + " with the 0.146.0 lines out = 0.145.0 (git e83c46c, SHA-256)", f[1], sha(un146(T.text(SRC + f[0])).getBytes(StandardCharsets.UTF_8)));
        T.eq("un146 drops a tagged line, restores a was-line, drops a block and a header", "a\n  old();\nc", un146("// FILE VERSION 0.146.0 (x)\na\n  // was: old();      // 0.146.0 X (was)\n  nu();      // 0.146.0 X\n// 0.146.0 X begin\nb\n// 0.146.0 X end\nc"));
    }
}
