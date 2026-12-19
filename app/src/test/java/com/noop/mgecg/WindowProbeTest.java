package com.noop.mgecg;

// FILE VERSION 0.146.1 (19 Dec 2026): (NO62) renewed on purpose: 62 refused by SendGate (A970); off1461 covers WIN / NIGHT17 / STATE, PACK reads no 62.
// FILE VERSION 0.146.0 (18 Dec 2026): (PROBE62) NEW. WindowProbe against a fake strap: the four plans (WIN 20, NIGHT17 17, PACK 1, STATE 13) with their exact GET bodies, the whitelist and
// GET-only bodies, one command at a time in order, the csv lines (header, values, echo check, 151 masked), the 151 / 152 guard only inside the probe's own send, the stops (3 silent steps,
// busy, a send that throws, a dropped link), one probe at a time, the B8 event triggers.

import java.util.ArrayList;
import java.util.List;
import java.util.PriorityQueue;

public final class WindowProbeTest {
    private WindowProbeTest() {}

    /** A fake app + strap: a clock, a task queue, the strap's replies 40 ms after each send. */
    static final class Fake implements WindowProbe.Io {
        long t = 1797000000000L; int seqTask = 0;
        final PriorityQueue<long[]> q = new PriorityQueue<>((x, y) -> x[0] != y[0] ? Long.compare(x[0], y[0]) : Long.compare(x[1], y[1]));
        final java.util.Map<Long, Runnable> tasks = new java.util.HashMap<>();
        final List<String> sends = new ArrayList<>(), lines = new ArrayList<>(), logs = new ArrayList<>(); final List<Boolean> guardInSend = new ArrayList<>();
        String header = null, file = null; boolean busy = false, silent = false, throwOn = false, echoBad = false; int busyAfter = -1, dropAfter = -1;
        @Override public void send(int cmd, byte[] body, String name) {
            if (throwOn) throw new IllegalStateException("refused");
            guardInSend.add(WindowProbe.passesGuard(cmd));
            sends.add(cmd + ":" + WindowProbeTest.hex(body) + ":" + name);
            if (busyAfter >= 0 && sends.size() >= busyAfter) busy = true;
            if (dropAfter >= 0 && sends.size() >= dropAfter) { later(new Runnable() { @Override public void run() { WindowProbe.onDisconnected(); } }, 10); return; }
            if (silent) return;
            final byte[] f = reply(cmd, body);
            later(new Runnable() { @Override public void run() { WindowProbe.onReply(cmd, f); } }, 40);
        }
        byte[] reply(int cmd, byte[] body) {
            byte[] rec;
            if (cmd == 62) { rec = new byte[12]; System.arraycopy(body, 0, rec, 0, 8); if (echoBad) rec[0] = 9; long v = 1000L * (body[0] & 0xFF) + (body[4] & 0xFF); for (int i = 0; i < 4; i++) rec[8 + i] = (byte) (v >>> (8 * i)); }
            else if (cmd == 151) { rec = new byte[28]; rec[0] = 1; for (int i = 1; i < 8; i++) rec[i] = (byte) (0x80 + i); byte[] name = "PACKNAME01".getBytes(java.nio.charset.StandardCharsets.US_ASCII); System.arraycopy(name, 0, rec, 9, name.length); byte[] s2 = "ZZ9".getBytes(java.nio.charset.StandardCharsets.US_ASCII); System.arraycopy(s2, 0, rec, 24, 3); }
            else if (cmd == 34) rec = new byte[84];
            else rec = new byte[] { 1, 2, 0, 0 };
            byte[] f = new byte[13 + rec.length + 4]; f[0] = (byte) 0xAA; f[1] = 1; f[8] = 0x24; f[10] = (byte) cmd; f[12] = 1; System.arraycopy(rec, 0, f, 13, rec.length); return f;
        }
        @Override public void later(Runnable r, long ms) { long id = seqTask++; tasks.put(id, r); q.add(new long[] { t + ms, id }); }
        @Override public void cancel(Runnable r) { }
        @Override public long now() { return t; }
        @Override public long strapS() { return t / 1000L - 1; }
        @Override public boolean busy() { return busy; }
        @Override public void append(String file, String header, String line) { this.file = file; this.header = header; lines.add(line); }
        @Override public void log(String line) { logs.add(line); }
        void run() { int n = 0; while (!q.isEmpty() && n++ < 100000) { long[] e = q.poll(); t = Math.max(t, e[0]); Runnable r = tasks.remove(e[1]); if (r != null) r.run(); } }
    }

    static String hex(byte[] b) { StringBuilder s = new StringBuilder(); for (byte x : b) s.append(String.format("%02X", x & 255)); return s.toString(); }

    public static void main(String[] a) throws Exception {
        T.suite("WindowProbeTest");
        plans();
        if (BuildConfig.COPY_H) T.eq("copy H: the probe never starts", "copy H uses no strap", WindowProbe.start(new Fake(), WindowProbe.WIN, "T+10"));
        else { runs(); stops(); }
        events();
        System.exit(T.done());
    }

    static void plans() {
        T.eq("WIN: 20 reads", 20, WindowProbe.plan(WindowProbe.WIN).size());
        T.eq("NIGHT17: 17 reads", 17, WindowProbe.plan(WindowProbe.NIGHT17).size());
        T.eq("PACK: 1 read", 1, WindowProbe.plan(WindowProbe.PACK).size());
        T.eq("STATE: 13 reads", 13, WindowProbe.plan(WindowProbe.STATE).size());
        T.eq("unknown plan: none", 0, WindowProbe.plan("X").size());
        StringBuilder w = new StringBuilder(); for (WindowProbe.Step s : WindowProbe.plan(WindowProbe.WIN)) w.append(s.op == 62 ? s.ch + "/" + s.set : "" + s.op).append(' ');
        T.eq("WIN order: ch 2 / 4 / 5 x 13, 1, 9, 10, 11, 12, then ch 1 sets 21, 24", "2/13 2/1 2/9 2/10 2/11 2/12 4/13 4/1 4/9 4/10 4/11 4/12 5/13 5/1 5/9 5/10 5/11 5/12 1/21 1/24 ", w.toString());
        StringBuilder n = new StringBuilder(); for (WindowProbe.Step s : WindowProbe.plan(WindowProbe.NIGHT17)) n.append(s.op == 62 ? s.ch + "/" + s.set : "" + s.op).append(' ');
        T.eq("NIGHT17 order (reins P1)", "2/1 2/9 2/10 2/11 2/12 4/1 4/9 4/10 4/11 4/12 6/1 6/9 6/10 6/11 6/12 84 152 ", n.toString());
        StringBuilder st = new StringBuilder(); for (WindowProbe.Step s : WindowProbe.plan(WindowProbe.STATE)) st.append(s.op == 62 ? s.ch + "/" + s.set : "" + s.op).append(' ');
        T.eq("STATE order", "1/1 1/13 2/1 2/13 3/1 3/13 4/1 4/13 5/1 5/13 6/1 6/13 34 ", st.toString());
        T.eq("62 body = [ch u32][set u32][0 u32] (as InReadingProbe / OpcodeReadProbe)", hex(OpcodeReadProbe.afeBody(2, 13)), hex(WindowProbe.plan(WindowProbe.WIN).get(0).body));
        T.eq("62 body bytes", "020000000D0000000000000000".substring(0, 24), hex(WindowProbe.afeBody(2, 13)));
        for (String p : new String[] { WindowProbe.WIN, WindowProbe.NIGHT17, WindowProbe.PACK, WindowProbe.STATE })
            for (WindowProbe.Step s : WindowProbe.plan(p)) if (!WindowProbe.permitted(s.op, s.body)) T.ok(p + ": every step is a permitted GET (" + s.label + ")", false);
        T.ok("every planned step is a permitted GET", true);
        java.util.Set<Integer> al = new java.util.TreeSet<>(); for (int op = 0; op < 256; op++) if (WindowProbe.allows(op)) al.add(op);
        T.eq("whitelist 34 / 62 / 84 / 151 / 152", "[34, 62, 84, 151, 152]", al.toString());
        byte[] wr = WindowProbe.afeBody(1, 1); wr[8] = 5;
        T.ok("a 62 with a value (a write) is refused", !WindowProbe.permitted(62, wr));
        T.ok("62 channel 9 / setting 25 refused", !WindowProbe.permitted(62, WindowProbe.afeBody(9, 1)) && !WindowProbe.permitted(62, WindowProbe.afeBody(1, 25)));
        T.ok("84 / 151 / 152 need [01]; 34 empty; null refused", !WindowProbe.permitted(84, new byte[] { 0 }) && !WindowProbe.permitted(151, new byte[] { 1, 1 }) && !WindowProbe.permitted(34, new byte[] { 0 }) && WindowProbe.permitted(34, new byte[0]) && !WindowProbe.permitted(62, null));
        T.ok("a non-whitelisted opcode is refused whatever its body", !WindowProbe.permitted(119, new byte[] { 1 }) && !WindowProbe.permitted(147, new byte[] { 1 }));
        // was: T.ok("every whitelisted opcode passes SendGate (151 / 152 guarded)", SendGate.allows(34, false) && SendGate.allows(62, false) && SendGate.allows(84, false) && SendGate.allows(151, true) && SendGate.allows(152, true));      // 0.146.1 NO62 (was)
        T.ok("every whitelisted opcode but 62 passes SendGate (151 / 152 guarded; 62 refused since 0.146.1)", SendGate.allows(34, false) && !SendGate.allows(62, false) && SendGate.allows(84, false) && SendGate.allows(151, true) && SendGate.allows(152, true));      // 0.146.1 NO62: renewed on purpose
        T.ok("0.146.1 NO62: WIN / NIGHT17 / STATE off (they read 62), PACK not, unknown not", WindowProbe.off1461(WindowProbe.WIN) && WindowProbe.off1461(WindowProbe.NIGHT17) && WindowProbe.off1461(WindowProbe.STATE) && !WindowProbe.off1461(WindowProbe.PACK) && !WindowProbe.off1461("X") && !WindowProbe.off1461(null));      // 0.146.1 NO62
        boolean pack62 = false; for (WindowProbe.Step s : WindowProbe.plan(WindowProbe.PACK)) pack62 |= s.op == 62; T.ok("0.146.1 NO62: the plan left on (PACK) reads no 62", !pack62);      // 0.146.1 NO62
        T.ok("file name probe62_<yyyyMMdd>.csv", WindowProbe.fileName(1797000000000L).matches("probe62_20[0-9]{6}\\.csv"));
    }

    static void runs() {
        Fake f = new Fake();
        T.eq("start WIN", "", WindowProbe.start(f, WindowProbe.WIN, "T+10"));
        T.ok("active while running", WindowProbe.active());
        T.eq("a second start is refused", "a window probe is already running", WindowProbe.start(new Fake(), WindowProbe.STATE, "x"));
        f.run();
        T.ok("done after the run", !WindowProbe.active());
        T.eq("WIN: 20 sends", 20, f.sends.size());
        T.ok("WIN: first send 62 ch 2 set 13 with the probe label", f.sends.get(0).startsWith("62:020000000D0000000000000000".substring(0, 27)) && f.sends.get(0).contains("[WINDOW PROBE]"));
        T.eq("WIN: 20 csv lines", 20, f.lines.size());
        T.eq("csv header", WindowProbe.HEADER, f.header);
        T.ok("csv file name", f.file != null && f.file.startsWith("probe62_"));
        String[] c0 = f.lines.get(0).split(",", -1);
        T.eq("csv line: 11 columns", 11, c0.length);
        T.eq("csv line: trigger, plan, op, ch, set, result, value", "T+10|WIN|62|2|13|1|2013", c0[2] + "|" + c0[3] + "|" + c0[4] + "|" + c0[5] + "|" + c0[6] + "|" + c0[7] + "|" + c0[8]);
        T.ok("csv line: strap s present", Long.parseLong(c0[1]) > 1700000000L);
        T.eq("PROBE62 key line", "PROBE62 plan=WIN trigger=T+10 steps=20 sent=20 ok=20 fail=0 no_reply=0 other=0 end=completed", f.logs.get(0));
        boolean anyGuard = false; for (boolean g : f.guardInSend) anyGuard |= g;
        T.ok("62 never passes the >= 146 guard", !anyGuard);
        T.ok("guard closed outside the probe's send", !WindowProbe.passesGuard(151) && !WindowProbe.passesGuard(152));
        // one command at a time: each send after the previous reply (40 ms) + 250 ms
        // NIGHT17: 84 and 152, 152 passes the guard inside the send only
        Fake g = new Fake(); WindowProbe.start(g, WindowProbe.NIGHT17, "NIGHT"); g.run();
        T.eq("NIGHT17: 17 sends", 17, g.sends.size());
        T.ok("NIGHT17: 152 [01] passed the guard inside the send, 84 did not need it", g.guardInSend.get(16) && !g.guardInSend.get(15) && g.sends.get(16).startsWith("152:01:") && g.sends.get(15).startsWith("84:01:"));
        // PACK: masked
        Fake p = new Fake(); WindowProbe.start(p, WindowProbe.PACK, "USER"); p.run();
        String[] pc = p.lines.get(0).split(",", -1);
        T.ok("PACK: 151 [01] inside the guard", p.sends.get(0).startsWith("151:01:") && p.guardInSend.get(0));
        StringBuilder stars = new StringBuilder(); for (int i = 0; i < 38; i++) stars.append('*');
        T.eq("PACK: reply bytes 8-23 and the printable run at 24-26 masked", "0181828384858687" + stars + "00", pc[9]);
        T.ok("PACK: none of the pack's text in the file (hex or plain)", !p.lines.get(0).contains("5041434B") && !p.lines.get(0).contains("5A5A39") && !p.lines.get(0).contains("PACKNAME") && !p.lines.get(0).contains("ZZ9"));
        T.eq("PACK: note", "masked", pc[10]);
        T.eq("replyText leaves other opcodes alone", "414243", WindowProbe.replyText(84, new byte[] { 0x41, 0x42, 0x43 }));
        // STATE: 34 empty body
        Fake s = new Fake(); WindowProbe.start(s, WindowProbe.STATE, "WRIST_ON+5"); s.run();
        T.ok("STATE: 13 sends, the last 34 with an empty body", s.sends.size() == 13 && s.sends.get(12).startsWith("34::"));
        // echo mismatch
        Fake e = new Fake(); e.echoBad = true; WindowProbe.start(e, WindowProbe.STATE, "x"); e.run();
        String[] ec = e.lines.get(0).split(",", -1);
        T.ok("echo mismatch: value left out, noted", ec[8].isEmpty() && ec[10].equals("echo_mismatch"));
        T.eq("trigger cleaned (no commas / spaces)", "a;b_c", WindowProbe.clean("a,b c"));
        T.eq("unknown plan refused", "unknown plan Z", WindowProbe.start(new Fake(), "Z", "x"));
        T.eq("null link refused", "no app link", WindowProbe.start(null, WindowProbe.WIN, "x"));
    }

    static void stops() {
        Fake s = new Fake(); s.silent = true; WindowProbe.start(s, WindowProbe.WIN, "T-60"); s.run();
        T.eq("silent strap: stops after 3 steps", 3, s.sends.size());
        T.ok("silent strap: 3 no-reply rows and the key line", s.lines.size() == 3 && s.lines.get(0).contains(",-1,") && s.logs.get(0).endsWith("no_reply=3 other=0 end=3_silent_steps"));
        Fake b = new Fake(); b.busy = true;
        T.ok("busy app: not started", WindowProbe.start(b, WindowProbe.WIN, "x").startsWith("the app is busy") && b.sends.isEmpty());
        Fake b2 = new Fake(); b2.busyAfter = 5; WindowProbe.start(b2, WindowProbe.WIN, "x"); b2.run();
        T.ok("app busy mid-run: stops before the next send", b2.sends.size() == 5 && b2.logs.get(0).endsWith("end=busy"));
        Fake t = new Fake(); t.throwOn = true; WindowProbe.start(t, WindowProbe.WIN, "x"); t.run();
        T.ok("a send that throws: stops, not active", t.logs.get(0).endsWith("end=send_failed") && !WindowProbe.active() && t.lines.size() == 1);
        Fake d = new Fake(); d.dropAfter = 3; WindowProbe.start(d, WindowProbe.WIN, "x"); d.run();
        T.ok("dropped link: stops", d.sends.size() == 3 && d.logs.get(0).endsWith("end=disconnected") && !WindowProbe.active());
        T.ok("a reply nobody waits for is ignored", !WindowProbe.active()); WindowProbe.onReply(62, new byte[20]);
    }

    static byte[] ev(int id, byte[] inner) { byte[] p = new byte[9 + inner.length]; p[7] = (byte) inner.length; System.arraycopy(inner, 0, p, 9, inner.length); return p; }

    static void events() {
        WindowProbe.resetEvents();
        T.eq("event 9: WRIST_ON", "WRIST_ON", WindowProbe.stateTrigger(9, ev(9, new byte[2])));
        T.eq("event 10: WRIST_OFF", "WRIST_OFF", WindowProbe.stateTrigger(10, ev(10, new byte[2])));
        T.eq("event 7 / 8: charging", "CHARGE_ON/CHARGE_OFF", WindowProbe.stateTrigger(7, null) + "/" + WindowProbe.stateTrigger(8, null));
        T.eq("event 117: charger state byte 1", "CHARGER_3", WindowProbe.stateTrigger(117, ev(117, new byte[] { 0, 3 })));
        T.eq("other events: none", null, WindowProbe.stateTrigger(29, ev(29, new byte[12])));
        byte[] b20 = new byte[20]; b20[1] = (byte) 200; byte[] b14 = new byte[20]; b14[1] = (byte) 140; byte[] b13 = new byte[20]; b13[1] = (byte) 130;
        T.eq("battery 20.0 %: none", null, WindowProbe.stateTrigger(3, ev(3, b20)));
        T.eq("battery 14.0 %: BATTERY_LOW once", "BATTERY_LOW", WindowProbe.stateTrigger(3, ev(3, b14)));
        T.eq("battery 13.0 % after it: none", null, WindowProbe.stateTrigger(3, ev(3, b13)));
        T.eq("back above and down again: once more", "BATTERY_LOW", WindowProbe.stateTrigger(3, ev(3, b20)) == null ? WindowProbe.stateTrigger(3, ev(3, b13)) : "x");
        T.eq("short event 3 body: none", null, WindowProbe.stateTrigger(3, ev(3, new byte[2])));
        T.ok("STATE delays + 5 s and + 65 s", WindowProbe.STATE_DELAYS_MS.length == 2 && WindowProbe.STATE_DELAYS_MS[0] == 5000L && WindowProbe.STATE_DELAYS_MS[1] == 65000L);
    }
}
