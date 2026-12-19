package com.noop.mgecg;

// FILE VERSION 0.146.1 (19 Dec 2026): (NO62) renewed on purpose: 62 is off the allow-list (A970); the probes' own 62 steps are refused (new check), the rest of the probe check as before.
// FILE VERSION 0.146.0 (18 Dec 2026): (SENDGATE) NEW. DELTA (BLE N5): non-frame bytes are refused (fail closed); the builders all give AA 01 frames. F1 SendGate: the allow-list is exactly the BRIEF's (CMDV call-site census of 0.145.0), the guarded four pass only on their path, every
// newly refused opcode is refused, frames are judged by type 0x23 and opcode byte 10 as Protocol / MainActivity build them, custom frame types are refused; MainActivity scan: every literal
// opcode in a live (non-dev-view) send path is allowed, every refused literal sits in a dev-view method listed here, the read probes' own lists pass with their guard.

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class SendGateTest {
    private SendGateTest() {}

    static final String SRC = "app/src/main/java/com/noop/mgecg/";
    /** BRIEF 0.146.0: the allow-list (CMDV, code call sites). */
    // was: static final int[] BRIEF_ALLOWED = { 1, 2, 3, 10, 11, 19, 20, 22, 23, 26, 34, 40, 42, 44, 62, 66, 67, 69, 76, 80, 81, 82, 84, 98, 106, 115, 116, 117, 118, 121, 123, 124, 125, 126, 127, 128, 139, 141, 145 };      // 0.146.1 NO62 (was)
    static final int[] BRIEF_ALLOWED = { 1, 2, 3, 10, 11, 19, 20, 22, 23, 26, 34, 40, 42, 44, 66, 67, 69, 76, 80, 81, 82, 84, 98, 106, 115, 116, 117, 118, 121, 123, 124, 125, 126, 127, 128, 139, 141, 145 };      // 0.146.1 NO62: 62 out (A970)
    static final int[] BRIEF_GUARDED = { 29, 147, 151, 152 };
    /** BRIEF / SPEC F1: the opcodes refused from 0.146.0 that were open before (or in dev-view paths). */
    static final int[] NEWLY_REFUSED = { 14, 15, 33, 48, 61, 63, 68, 79, 97, 103, 107, 108, 119, 120, 146, 153, 154, 160 };
    /** CMDV AUTO / USER: the methods of MainActivity that send in normal use (the live paths). A literal opcode in one of them must be allowed. */
    static final String[] LIVE_METHODS = { "onServicesDiscovered", "sendRealSetClock", "startRealHistoricalPull", "handlePuffinMetadata", "runPullAckStep", "sendCursorAckFromStatus31Fields",
            "noteClockCheck", "dayLogTickBody", "sendToggleRealtimeHr", "strapAlarmSet", "strapAlarmClear", "buzzStrap", "cleanupLeftoverEcgSessionIfGuarded", "maybeSendEcgRestart",
            "onStrapEcgSessionStopEvent", "runRealSequenceWithAbortHistorical", "stopEcgScreenSession", "stopEcgBecauseScreenClosed", "imuTestStop", "rawCaptureStart", "rawCapStopPair",
            "readDeviceSettings", "requestStrapConfigScan", "requestAfeRead", "requestOpcodeProbe", "inReadingDisarm", "requestStrapRestart", "sendPullAckGenerationChecked" };
    /** Dev-view / experiment methods (CMDV 'DEV VIEW (block in F1)') whose literal opcode or frame type the gate refuses: method:op (type 0x2F / 0x3F custom frames as method:type/op). */
    static final String[] DEV_REFUSED = { "probeExitHighFreqSync:97", "sendR22Flag:120", "setDeviceConfigValue:119", "buildUi:63", "handleRxFrame:t47/1", "buildUi:t47/1", "runUltimateEcgAttempt:t63/63" };

    public static void main(String[] a) throws Exception {
        T.suite("SendGateTest");
        lists();
        frames();
        probes();
        scan();
        System.exit(T.done());
    }

    static void lists() {
        Set<Integer> open = new TreeSet<>(), guarded = new TreeSet<>();
        for (int op = -5; op <= 300; op++) { if (SendGate.allows(op, false)) open.add(op); if (SendGate.allows(op, true)) guarded.add(op); }
        Set<Integer> want = new TreeSet<>(); for (int op : BRIEF_ALLOWED) want.add(op);
        T.eq("allows(op, false) = the BRIEF allow-list exactly", want, open);
        Set<Integer> wantG = new TreeSet<>(want); for (int op : BRIEF_GUARDED) wantG.add(op);
        T.eq("allows(op, true) = the allow-list + 29 / 147 / 151 / 152", wantG, guarded);
        for (int op : BRIEF_GUARDED) T.ok("guarded " + op + " refused off its path", !SendGate.allows(op, false));
        for (int op : NEWLY_REFUSED) { T.ok("refused " + op + " (normal path)", !SendGate.allows(op, false)); T.ok("refused " + op + " (guarded path too)", !SendGate.allows(op, true)); }
        for (int op : new int[] { 25, 32, 36, 37, 38, 45, 83, 96, 99, 129, 135, 138, 140, 142, 143, 144, 155, 156, 157, 158, 159 }) T.ok("destructive " + op + " refused on every path", !SendGate.allows(op, false) && !SendGate.allows(op, true));
        T.ok("out of range refused (-1, 256)", !SendGate.allows(-1, true) && !SendGate.allows(256, true));
        T.eq("refuseLine words", "SENDGATE refused op=119 name=SET_DEVICE_CONFIG_VALUE", SendGate.refuseLine(119, "SET_DEVICE_CONFIG_VALUE"));
        T.eq("refuseLine null name", "SENDGATE refused op=7 name=", SendGate.refuseLine(7, null));
        T.ok("every allowed opcode was a send path of 0.145.0 (not refused there by name either: no '[destructive]' name)", allNotDestructive());
    }

    static boolean allNotDestructive() { for (int op : BRIEF_ALLOWED) if (FrameMonitor.cmdName(op).contains("destructive")) return false; for (int op : BRIEF_GUARDED) if (op != 29 && FrameMonitor.cmdName(op).contains("destructive")) return false; return true; }

    static void frames() {
        // the app's real builders: byte 8 = type, byte 10 = opcode
        for (int op = 0; op < 256; op++) {
            byte[] p = Protocol.puffinFrame(0x23, op, new byte[] { 1 }, 7), l = Protocol.labradorBytes(0x23, op, new byte[0], 9);
            if (SendGate.allowsFrame(p, false) != SendGate.allows(op, false) || SendGate.allowsFrame(l, true) != SendGate.allows(op, true)) { T.ok("frame and opcode agree for op " + op, false); return; }
        }
        T.ok("puffinFrame / labradorBytes frames: allowsFrame = allows(opcode) for all 256 opcodes", true);
        T.eq("frame layout: type at 8, opcode at 10 (puffinFrame)", "35/81", (Protocol.puffinFrame(0x23, 81, new byte[] { 2, 0x60, (byte) 0xEA, 0, 0 }, 3)[8] & 0xFF) + "/" + (Protocol.puffinFrame(0x23, 81, new byte[] { 2 }, 3)[10] & 0xFF));
        T.ok("CLIENT_HELLO (145) passes", SendGate.allowsFrame(Protocol.clientHello(), false));
        T.eq("CLIENT_HELLO opcode", 145, SendGate.opOf(Protocol.clientHello()));
        T.ok("SET_DEVICE_CONFIG_VALUE frame (119) refused", !SendGate.allowsFrame(Protocol.puffinFrame(0x23, 119, new byte[] { 1, 2, 3 }, 1), true));
        T.ok("custom frame type 0x2F (dev view PULL 01 00) refused although opcode 1 is allowed", !SendGate.allowsFrame(Protocol.labrador(0x2F, 0x01, 0x00, 4), false));
        T.ok("custom frame type 0x3F refused", !SendGate.allowsFrame(Protocol.labrador(0x3F, 0x3F, 0, 4), true));
        T.ok("REBOOT frame 29 only on the guarded path", SendGate.allowsFrame(Protocol.puffinFrame(0x23, 29, new byte[0], 2), true) && !SendGate.allowsFrame(Protocol.puffinFrame(0x23, 29, new byte[0], 2), false));
        T.ok("bytes that are not a strap frame are refused (DELTA BLE N5: fail closed)", !SendGate.allowsFrame(new byte[] { 1, 2, 3 }, false) && !SendGate.allowsFrame(new byte[20], true) && !SendGate.allowsFrame(new byte[] { (byte) 0xAA, 1, 0 }, true));
        T.ok("every builder of the 17 writers gives an AA 01 frame of 16 B or more (nothing legitimate refused): hello, puffinFrame, labradorBytes, labrador",
                SendGate.isStrapFrame(Protocol.clientHello()) && Protocol.clientHello().length >= 16 && SendGate.isStrapFrame(Protocol.puffinFrame(0x23, 3, new byte[0], 1)) && Protocol.puffinFrame(0x23, 3, new byte[0], 1).length >= 16
                && SendGate.isStrapFrame(Protocol.labradorBytes(0x23, 1, new byte[0], 1)) && Protocol.labradorBytes(0x23, 1, new byte[0], 1).length >= 16 && SendGate.isStrapFrame(Protocol.labrador(0x23, 117, 1, 1)) && Protocol.labrador(0x23, 117, 1, 1).length >= 16
                && SendGate.allowsFrame(Protocol.puffinFrame(0x23, 10, new byte[8], 1), false) && SendGate.allowsFrame(Protocol.labradorBytes(0x23, 26, new byte[0], 1), false));
        T.ok("null frame refused", !SendGate.allowsFrame(null, true));
        T.eq("refuseLine(frame) names a custom type", "SENDGATE refused op=1 name=PULL [frame type 47]", SendGate.refuseLine(Protocol.labrador(0x2F, 1, 0, 1), "PULL"));
        T.eq("refuseLine(frame) for a command frame", "SENDGATE refused op=120 name=X", SendGate.refuseLine(Protocol.puffinFrame(0x23, 120, new byte[0], 1), "X"));
    }

    static void probes() {
        T.ok("0.146.1 NO62: opcode 62 refused on both paths, as a frame too", !SendGate.allows(62, false) && !SendGate.allows(62, true) && !SendGate.allowsFrame(new byte[] { (byte) 0xAA, 1, 16, 0, 0, 1, 0, 0, 0x23, 5, 62, 2, 0, 0, 0, 1, 0, 0, 0 }, false));      // 0.146.1 NO62
        int bad = 0; StringBuilder who = new StringBuilder();
        for (int op = 0; op < 256; op++) {
            boolean g = op == 147 || op == 151 || op == 152;
            if (op == 62) continue;      // 0.146.1 NO62: the probes keep their 62 steps, SendGate refuses them (checked below)
            if (OpcodeReadProbe.allows(op) && !SendGate.allows(op, g)) { bad++; who.append(" OpcodeReadProbe:").append(op); }
            if (InReadingProbe.allows(op) && !SendGate.allows(op, g)) { bad++; who.append(" InReadingProbe:").append(op); }
            if (WindowProbe.allows(op) && !SendGate.allows(op, g)) { bad++; who.append(" WindowProbe:").append(op); }
        }
        for (int op : AfeReadProbe.OPS) if (!SendGate.allows(op, false)) { bad++; who.append(" AfeReadProbe:").append(op); }
        for (int op : new int[] { 115, 116, 117, 118, 121, 128 }) if (!SendGate.allows(op, false)) { bad++; who.append(" StrapConfigScan:").append(op); }
        T.eq("every read probe's own opcode passes (147 / 151 / 152 with the guard)" + who, 0, bad);
        T.ok("StrapRestart.OPCODE passes only guarded", SendGate.allows(StrapRestart.OPCODE, true) && !SendGate.allows(StrapRestart.OPCODE, false));
    }

    // ------------------------------------------------------------------ MainActivity scan
    static final String LIT = "(0x[0-9A-Fa-f]+|\\d+)";
    static final Pattern[] OP_CALLS = {
        Pattern.compile("\\bsendPuffinPayload\\(\\s*" + LIT + "\\s*,"), Pattern.compile("\\bsend\\(\\s*" + LIT + "\\s*,"), Pattern.compile("\\bsendWithCallback\\(\\s*" + LIT + "\\s*,"),
        Pattern.compile("\\bsendZeroArg\\(\\s*" + LIT + "\\s*,"), Pattern.compile("\\bsendPullAckGenerationChecked\\(\\s*" + LIT + "\\s*,"), Pattern.compile("\\bsendManualCommand\\(\\s*" + LIT + "\\s*,"),
        Pattern.compile("\\bpuffinFrame\\(\\s*0x23\\s*,\\s*" + LIT + "\\s*,"), Pattern.compile("\\blabrador(?:Bytes|U32)?\\(\\s*0x23\\s*,\\s*" + LIT + "\\s*,"),
    };
    static final Pattern TYPED = Pattern.compile("\\b(?:sendCustom|sendNamed)\\(\\s*" + LIT + "\\s*,\\s*" + LIT + "\\s*,");
    /** A method header at class level (4 spaces) or in the GATT callback class (8 spaces); anonymous run() bodies do not count. */
    static final Pattern MEMBER = Pattern.compile("^(?:    |        )(?:@\\w+\\s+)*(?:(?:private|public|protected|static|final|synchronized)\\s+)*[\\w<>\\[\\],.]+\\s+(\\w+)\\s*\\(");
    static int lit(String s) { return s.startsWith("0x") || s.startsWith("0X") ? Integer.parseInt(s.substring(2), 16) : Integer.parseInt(s); }

    static final class Site { final int line, op, type; final String method; Site(int line, String method, int type, int op) { this.line = line; this.method = method; this.type = type; this.op = op; } }

    static List<Site> sites(String src) {
        String[] ls = src.split("\n", -1);
        StringBuilder code = new StringBuilder(); int[] lineAt; List<Integer> starts = new ArrayList<>(); String[] meth = new String[ls.length]; String cur = "?";
        for (int i = 0; i < ls.length; i++) {
            String c = NoDeleteGuardTest.code(ls[i]);
            Matcher m = MEMBER.matcher(c);
            if (m.find() && !NoDeleteGuardTest.NOT_A_NAME.contains(m.group(1)) && !m.group(1).equals("run") && !c.contains(" = ")) cur = m.group(1);
            meth[i] = cur; starts.add(code.length()); code.append(c).append('\n');
        }
        lineAt = new int[starts.size()]; for (int i = 0; i < lineAt.length; i++) lineAt[i] = starts.get(i);
        String cs = code.toString(); List<Site> out = new ArrayList<>();
        for (Pattern p : OP_CALLS) { Matcher m = p.matcher(cs); while (m.find()) { int ln = lineOf(lineAt, m.start()); out.add(new Site(ln + 1, meth[ln], 0x23, lit(m.group(1)))); } }
        Matcher m = TYPED.matcher(cs); while (m.find()) { int ln = lineOf(lineAt, m.start()); out.add(new Site(ln + 1, meth[ln], lit(m.group(1)), lit(m.group(2)))); }
        return out;
    }
    static int lineOf(int[] starts, int pos) { int k = Arrays.binarySearch(starts, pos); return k >= 0 ? k : -k - 2; }

    static void scan() throws Exception {
        String src = T.text(SRC + "MainActivity.java");      // the file as it is (every tagged line is live code)
        List<Site> ss = sites(src);
        Set<String> live = new TreeSet<>(Arrays.asList(LIVE_METHODS)), devRef = new TreeSet<>(Arrays.asList(DEV_REFUSED));
        Set<Integer> liveOps = new TreeSet<>(); Map<String, Integer> refusedSeen = new TreeMap<>(); int nLive = 0; StringBuilder badLive = new StringBuilder(), badDev = new StringBuilder();
        for (Site s : ss) {
            boolean ok = s.type == 0x23 && SendGate.allows(s.op, false);
            String key = s.method + ":" + (s.type == 0x23 ? "" : "t" + s.type + "/") + s.op;
            if (live.contains(s.method)) { nLive++; liveOps.add(s.op); if (!ok) badLive.append(' ').append(key).append(" (line ").append(s.line).append(')'); }
            else if (!ok) { refusedSeen.put(key, s.line); if (!devRef.contains(key)) badDev.append(' ').append(key).append(" (line ").append(s.line).append(')'); }
        }
        T.ok("MainActivity scan finds the literal send sites (" + ss.size() + ")", ss.size() >= 120);
        T.ok("live send paths found (" + nLive + " sites)", nLive >= 60);
        T.eq("every literal opcode in a live send path is allowed" + badLive, "", badLive.toString());
        Set<Integer> wantLive = new TreeSet<>(Arrays.asList(3, 10, 11, 19, 20, 22, 23, 26, 34, 66, 67, 69, 81, 82, 106, 121, 123, 124, 125, 126, 127, 139));
        T.eq("the live literal opcodes are CMDV's AUTO / USER ones", wantLive, liveOps);
        T.eq("every refused literal sits in a listed dev-view method" + badDev, "", badDev.toString());
        T.ok("the scan sees the dev-view refusals of 0.145.0 (" + refusedSeen.keySet() + ")", refusedSeen.size() >= 1);
        for (String mth : LIVE_METHODS) T.ok("live method exists in MainActivity: " + mth, Pattern.compile("^(?:    |        )(?:[\\w<>\\[\\],.]+\\s+)+" + mth + "\\s*\\(", Pattern.MULTILINE).matcher(src).find());
    }
}
