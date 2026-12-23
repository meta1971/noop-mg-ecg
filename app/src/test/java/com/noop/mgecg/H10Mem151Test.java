package com.noop.mgecg;

// FILE VERSION 0.151.0 (23 Dec 2026): (H10MEMFIX) a recording in the H10 that cannot be fetched whole: raw copy on the phone, removal rule, plain words; H10Rec against a simulated belt. Synthetic data only.

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;
import java.util.UUID;

public final class H10Mem151Test {
    private H10Mem151Test() {}

    static final String NAME = "MGH1797000000", FILE = "/" + NAME + "/SAMPLES.BPB";

    /** A belt with one exercise, its listed size apart from what its fetch really sends. */
    static final class Belt implements H10Rec.Port {
        final File dir; final Map<String, String> prefs = new HashMap<>(); final List<String> log = new ArrayList<>(), ops = new ArrayList<>(); final List<Runnable> q = new ArrayList<>();
        H10Rec rec; long now = 1797100000000L;
        String id = NAME; boolean on = false, has = true, endless = false, dead = false, interruptWorks = true, stopRefused = false; int listed = -1, getErr = 0, errAfter = 0, removeErr = 0, stallAfter = -1; byte[] data = new byte[0];
        byte[] leftOver = null; boolean streaming = false; int seq = 0, interrupts = 0;
        private final ByteArrayOutputStream msg = new ByteArrayOutputStream();
        Belt(File d) { dir = d; d.mkdirs(); rec = new H10Rec(this, TimeZone.getTimeZone("Europe/London")); rec.start(now); }
        public boolean notifyOn(final UUID ch) { q.add(new Runnable() { public void run() { rec.onNotifySwitch(ch, 0, now); } }); return true; }
        public boolean write(byte[] f, boolean wr) {
            q.add(new Runnable() { public void run() { rec.onWritten(0, now); } });
            if (wr) { interrupts++; ops.add("INT"); if (interruptWorks) streaming = false; return true; }
            msg.write(f, 1, f.length - 1);
            if (((f[0] >> 1) & 3) == 1) { byte[] m = msg.toByteArray(); msg.reset(); if (!dead) handle(m); }
            return true;
        }
        public void log(String s) { log.add(s); }
        public File dir() { return dir; }
        public String get(String k) { String v = prefs.get(k); return v == null ? "" : v; }
        public void put(String k, String v) { prefs.put(k, v); }
        public void stopDone() { ops.add("STOPDONE"); }
        void frame(final byte[] f) { q.add(new Runnable() { public void run() { rec.onNotify(H10Psftp.MTU, f, now); } }); }
        void ok(byte[] p) { if (leftOver != null) { frame(leftOver); leftOver = null; if (p.length > 0) { byte[] g = new byte[p.length + 1]; g[0] = 0x13; System.arraycopy(p, 0, g, 1, p.length); frame(g); return; } } if (p.length == 0) frame(new byte[] { 0, 0, 0 }); else for (byte[] f : H10Psftp.frames(p, 229)) frame(f); }
        void err(int e) { frame(new byte[] { 0, (byte) e, (byte) (e >> 8) }); }
        void stream(int n) { for (int i = 0; i < n; i++) { byte[] f = new byte[229]; f[0] = (byte) ((seq == 0 && i == 0 && !streaming ? 0 : 1) | 6 | ((seq & 15) << 4)); for (int k = 1; k < 229; k++) f[k] = (byte) (seq * 228 + k - 1 < data.length ? data[seq * 228 + k - 1] : (k % 3 == 0 ? 3 : 0xFF)); seq++; streaming = true; frame(f); } }
        void handle(byte[] m) {
            if ((m[1] & 0x80) != 0) {
                int c = m[0] & 255; ops.add("Q" + c);
                if (c == 16) { H10Psftp.PbOut o = new H10Psftp.PbOut().u(1, on ? 1 : 0); if (!id.isEmpty()) o.str(2, id); ok(o.done()); }
                else if (c == 15) { if (stopRefused) { err(106); return; } on = false; ok(new byte[0]); }
                else if (c == 14) { if (on || has) { err(106); return; } on = true; has = true; id = new String(m, 10, m.length - 10); data = new byte[0]; listed = -1; endless = false; ok(new byte[0]); }
                return;
            }
            int cmd = m[3]; String path = new String(m, 6, m.length - 6);
            ops.add((cmd == 0 ? "GET " : "REMOVE ") + path);
            if (cmd == 3) { if (streaming) return; if (removeErr != 0) { err(removeErr); return; } has = false; id = ""; ok(new byte[0]); return; }
            if (path.equals("/")) { ok(has ? new H10Psftp.PbOut().bytes(1, new H10Psftp.PbOut().str(1, id + "/").u(2, 0).done()).done() : new byte[0]); return; }
            if (path.endsWith("/")) { ok(new H10Psftp.PbOut().bytes(1, new H10Psftp.PbOut().str(1, "SAMPLES.BPB").u(2, listed >= 0 ? listed : data.length).done()).done()); return; }
            if (endless) { seq = 0; streaming = false; stream(6); return; }
            if (stallAfter > 0) { List<byte[]> fs = H10Psftp.frames(data, 229); for (int i = 0; i < stallAfter; i++) frame(fs.get(i)); return; }
            if (getErr != 0) { List<byte[]> fs = H10Psftp.frames(data, 229); for (int i = 0; i < errAfter; i++) frame(fs.get(i)); frame(new byte[] { (byte) ((errAfter > 0 ? 1 : 0) | errAfter << 4), (byte) getErr, 0 }); return; }
            ok(data);
        }
        void run() { int g = 0; while (!q.isEmpty() && g++ < 100000) q.remove(0).run(); }
        void ticks(int n) { for (int i = 0; i < n; i++) { now += 1000L; if (streaming) stream(2); rec.tick(now); run(); } }
        void link(long gap) { streaming = false; ops.clear(); rec.begin(now, true, 232, gap, true); run(); }
        void drop() { q.clear(); streaming = false; rec.linkGone(now); now += 5000L; }
        boolean said(String s) { for (String l : log) if (l.contains(s)) return true; return false; }
        int n(String op) { int k = 0; for (String o : ops) if (o.startsWith(op)) k++; return k; }
        String note() { return get(H10Rec.K_NOTE); }
        File raw() { return new File(dir, "h10_mem_raw_" + NAME + ".bin"); }
    }
    static byte[] beats(int n) { int[] v = new int[n]; for (int i = 0; i < n; i++) v[i] = 800 + i % 9; return H10RecTest.exercise(v, true, 1); }

    public static void main(String[] a) throws Exception {
        T.suite("H10Mem151Test");
        File tmp = Files.createTempDirectory("h10mem151").toFile();
        try { rules(tmp); belt(tmp); } finally { H10RecTest.wipe(tmp); }
        String src = T.text(H10RecTest.SRC + "DayLogActivity.java");
        T.ok("the H10 MEMORY BACKUP button shows the words; the recorder's Bluetooth lines are untouched", src.contains("String n151 = PolarH10.recNote(this)") && src.contains("h10Rec.append("));
        T.ok("the raw copies go with an export, never into the archive", EcgExport.wanted("h10_mem_raw_MGH1.bin") && !EcgExport.wanted("h10_other.bin") && !KeepRules.archivable("h10_mem_raw_MGH1.bin"));
        System.exit(T.done());
    }

    static void rules(File tmp) throws Exception {
        T.eq("name", NAME, H10MemRaw.exerciseName(FILE));
        T.eq("name: nothing but safe characters", "ab", H10MemRaw.exerciseName("/x/a.. b/SAMPLES.BPB"));
        T.eq("name: none", "unknown unknown unknown", H10MemRaw.exerciseName(null) + " " + H10MemRaw.exerciseName("SAMPLES.BPB") + " " + H10MemRaw.exerciseName("/SAMPLES.BPB"));
        File d = new File(tmp, "RAW"); d.mkdirs(); byte[] b = { 1, 2, 3, 4, 5 };
        H10MemRaw.Saved s = H10MemRaw.save(d, "X", b);
        T.ok("saved, read back", s.ok && !s.had && Arrays.equals(Files.readAllBytes(new File(d, "h10_mem_raw_X.bin").toPath()), b));
        T.ok("the same again: already there", H10MemRaw.save(d, "X", b).had && H10MemRaw.save(d, "X", new byte[] { 1, 2 }).had && d.list().length == 1);
        T.ok("more of the same: the rest is added", H10MemRaw.save(d, "X", new byte[] { 1, 2, 3, 4, 5, 6 }).ok && new File(d, "h10_mem_raw_X.bin").length() == 6);
        T.eq("other bytes: the next name", "h10_mem_raw_X_2.bin", H10MemRaw.save(d, "X", new byte[] { 9 }).file);
        T.ok("nothing came / no folder / no such folder: not ok", !H10MemRaw.save(d, "X", new byte[0]).ok && !H10MemRaw.save(null, "X", b).ok && !H10MemRaw.save(new File(d, "no/dir"), "X", b).ok);
        String k = H10MemRaw.key("N", "stall", 228), l = H10MemRaw.key("N", "long", 456);
        T.ok("may be cleared: past its size into filler at once; the same failure only the second time, and only when all its bytes came", H10MemRaw.mayClear(true, true, true, 456, 60, "long", "", l) && !H10MemRaw.mayClear(true, true, true, 228, 228, "stall", "", k) && H10MemRaw.mayClear(true, true, true, 228, 228, "stall", k, k));
        T.ok("never: a part of it only, bytes past the size that are no filler, an unknown size", !H10MemRaw.mayClear(true, true, true, 228, 229, "stall", k, k) && !H10MemRaw.mayClear(true, true, true, 456, 60, "more", "N|more|456", "N|more|456") && !H10MemRaw.mayClear(true, true, true, 228, -1, "stall", k, k));
        T.ok("never: not ours, still recording, no raw copy, no bytes, a link fault, another place", !H10MemRaw.mayClear(false, true, true, 456, 60, "long", l, l) && !H10MemRaw.mayClear(true, false, true, 456, 60, "long", l, l) && !H10MemRaw.mayClear(true, true, false, 456, 60, "long", l, l)
                && !H10MemRaw.mayClear(true, true, true, 0, 0, "refused 202", "N|refused 202|0", "N|refused 202|0") && !H10MemRaw.mayClear(true, true, true, 228, 60, "link", "N|link|228", "N|link|228") && !H10MemRaw.mayClear(true, true, true, 456, 60, "stall", k, H10MemRaw.key("N", "stall", 456)));
        byte[] fl = new byte[456]; for (int i = 0; i < 456; i++) fl[i] = (byte) (i < 72 ? 40 + i : i % 3 == 0 ? 3 : 0xFF); byte[] rr = Arrays.copyOf(beats(400), 456), zero = Arrays.copyOf(fl, 60); zero = Arrays.copyOf(zero, 456);
        T.ok("filler: FF FF 03 over and over, whatever its phase; not beats, not zeros, not the listed bytes alone", H10MemRaw.filler(fl, 60) && H10MemRaw.filler(Arrays.copyOf(fl, 455), 60) && H10MemRaw.filler(Arrays.copyOf(fl, 454), 60) && !H10MemRaw.filler(rr, 60) && !H10MemRaw.filler(zero, 60) && !H10MemRaw.filler(Arrays.copyOf(fl, 60), 60) && !H10MemRaw.filler(fl, -1) && !H10MemRaw.filler(null, 60));
        for (String n : new String[] { H10MemRaw.noteKept("11 Dec 14:40", 456), H10MemRaw.noteKept("", 0), H10MemRaw.noteCleared("11 Dec 14:40", 456), H10MemRaw.noteRefused("11 Dec 14:40", 456) }) T.ok("plain words, no long dash: " + n, n.indexOf('\u2014') < 0 && n.indexOf('\u2013') < 0 && !n.contains("GET") && !n.contains("link"));
    }

    static void belt(File tmp) throws Exception {
        // good fetch: as before
        Belt g = new Belt(new File(tmp, "GOOD")); g.data = beats(300); g.link(-1L);
        T.ok("good fetch: saved, removed, a new one runs; no raw file, no words", g.rec.state == H10Rec.REC && g.on && !g.raw().exists() && g.note().isEmpty() && g.interrupts == 0 && H10Rec.read(new File(g.dir, "h10_rr_rec_1797000000.csv")).n == 300);

        // over-long fetch: one connection is enough
        Belt o = new Belt(new File(tmp, "LONG")); o.data = Arrays.copyOf(beats(25), 60); o.listed = 60; o.endless = true; o.link(-1L);
        T.ok("over-long: the raw bytes are on the phone before anything is removed", o.raw().length() == 456 && o.n("REMOVE") == 0 && o.said("456 bytes in h10_mem_raw_" + NAME + ".bin, size and content checked"));
        T.ok("over-long: the belt is told to stop", o.interrupts == 1 && o.rec.state == H10Rec.BUSY);
        o.ticks(4);
        T.ok("over-long: then removed, and a new recording runs", o.n("REMOVE " + FILE) == 1 && o.n("Q14") == 1 && o.rec.state == H10Rec.REC && o.on && !NAME.equals(o.id) && o.id.equals(o.rec.sessionId));
        byte[] raw = Files.readAllBytes(o.raw().toPath());
        T.ok("over-long: the raw file starts with the listed bytes", Arrays.equals(Arrays.copyOf(raw, 60), Arrays.copyOf(beats(25), 60)));
        T.eq("over-long: the words", "Put right: the recording of 11 Dec 14:40 in the belt could not be read whole. The 456 bytes that came are saved on the phone and the belt was cleared, so it can record again.", o.note());
        o.data = beats(500); long t0 = o.rec.sinceMs; o.now += 400000L; T.ok("STOP taken", o.rec.atStop(o.now)); o.ticks(2);
        T.ok("new session after it: 500 beats on the phone, the belt empty, STOP over", H10Rec.read(new File(o.dir, "h10_rr_rec_" + t0 / 1000 + ".csv")).n == 500 && !o.has && o.n("STOPDONE") == 1);
        T.ok("the words stay for this session and go at the next START", H10MemRaw.cleared(o.note())); o.rec.start(o.now); T.ok("gone", o.note().isEmpty());

        // the belt goes on sending in spite of the interrupt: nothing is removed on this link, the next one removes without a fetch
        Belt e = new Belt(new File(tmp, "ENDLESS")); e.listed = 60; e.endless = true; e.interruptWorks = false; e.link(-1L); e.ticks(15);
        T.ok("sends on for 10 s: the step ends, nothing removed, the words say it is tried again", e.rec.state == H10Rec.IDLE && e.n("REMOVE") == 0 && e.has && e.said("did not stop sending in 10 s") && e.note().contains("tried again at the next connection"));
        e.drop(); e.link(8000L);
        T.ok("next connection: removed without a new fetch, a new one runs", e.n("GET " + FILE) == 0 && e.n("REMOVE") == 1 && e.rec.state == H10Rec.REC && H10MemRaw.cleared(e.note()));

        // the recording grew since: fetched again, not removed on old knowledge
        Belt w = new Belt(new File(tmp, "GREW")); w.prefs.put(H10Rec.K_FAIL, NAME + "|long|456"); H10MemRaw.save(w.dir, NAME, new byte[456]); w.data = beats(900); w.link(-1L);
        T.ok("listed bigger than the raw copy: fetched whole first", w.n("GET " + FILE) == 1 && H10Rec.read(new File(w.dir, "h10_rr_rec_1797000000.csv")).n == 900 && w.rec.state == H10Rec.REC);

        // silent belt
        Belt s = new Belt(new File(tmp, "SILENT")); s.data = beats(300); s.dead = true; for (int i = 0; i < 3; i++) { s.link(i == 0 ? -1L : 70000L); s.ticks(35); s.drop(); }
        T.ok("silent belt, 3 connections: nothing removed, no raw file", s.has && s.n("REMOVE") == 0 && !s.raw().exists());
        s.dead = false; s.link(70000L);
        T.ok("silent belt back: fetched whole", H10Rec.read(new File(s.dir, "h10_rr_rec_1797000000.csv")).n == 300 && s.rec.state == H10Rec.REC);

        // the belt answers but hands nothing over
        Belt z = new Belt(new File(tmp, "NOBYTES")); z.data = beats(300); z.getErr = 202; for (int i = 0; i < 3; i++) { z.link(i == 0 ? -1L : 70000L); z.ticks(3); T.eq("no bytes: never removed (" + i + ")", 0, z.n("REMOVE")); z.drop(); }
        T.ok("no bytes: the words say so", z.note().startsWith("The belt could not hand over the recording of 11 Dec 14:40. It is still in the belt"));

        // disconnect mid-fetch, twice at the same place: the link's fault
        Belt c = new Belt(new File(tmp, "CUT")); c.data = beats(600); c.stallAfter = 2;
        for (int i = 0; i < 2; i++) { c.link(i == 0 ? -1L : 70000L); T.eq("cut: fetch asked", 1, c.n("GET " + FILE)); c.drop(); }
        T.ok("disconnect mid-fetch twice: the bytes are kept, nothing counted, nothing removed", c.raw().length() == 456 && c.has && c.get(H10Rec.K_FAIL).isEmpty());
        c.stallAfter = -1; c.link(70000L);
        T.ok("then fetched whole", H10Rec.read(new File(c.dir, "h10_rr_rec_1797000000.csv")).n == 600 && c.rec.state == H10Rec.REC);

        // stalls at the same place on 2 connections with the link up
        Belt t = new Belt(new File(tmp, "STALL")); t.data = beats(600); t.stallAfter = 3; t.link(-1L); t.ticks(33);
        T.ok("first stall: kept, no new recording, words", t.has && t.n("REMOVE") == 0 && t.n("Q14") == 0 && t.raw().length() == 684 && t.note().contains("684 bytes"));
        t.drop(); t.link(70000L); t.ticks(36);
        T.ok("second stall at the same place, half of it still on the belt: never removed, however often", t.has && t.id.equals(NAME) && t.n("REMOVE") == 0 && t.n("Q14") == 0);
        t.drop(); t.stallAfter = -1; t.link(70000L); T.ok("and it is fetched whole when it can be", t.rec.state == H10Rec.REC && H10Rec.read(new File(t.dir, "h10_rr_rec_1797000000.csv")).n == 600);
        // all its bytes came, the last frame's end mark never does
        Belt t2 = new Belt(new File(tmp, "STALLEND")); t2.data = beats(600); t2.stallAfter = 3; t2.listed = 684; t2.link(-1L); t2.ticks(33); boolean kept = t2.has && t2.n("REMOVE") == 0; t2.drop(); t2.link(70000L); t2.ticks(36);
        T.ok("a stall after all its listed bytes: kept once, then removed after its raw copy", kept && !t2.id.equals(NAME) && t2.on && t2.rec.state == H10Rec.REC && t2.said("the same on 2 connections"));
        // the listed size is wrong and real beats come past it
        Belt wr = new Belt(new File(tmp, "WRONGSIZE")); wr.data = beats(9000); wr.listed = 60; for (int i = 0; i < 3; i++) { wr.link(i == 0 ? -1L : 70000L); wr.ticks(4); T.ok("beats past a wrong size: kept (" + i + ")", wr.has && wr.id.equals(NAME) && wr.n("REMOVE") == 0 && wr.n("Q14") == 0 && wr.raw().length() == 456); wr.drop(); }
        wr.listed = -1; wr.link(70000L); T.ok("and fetched whole once the size is right", H10Rec.read(new File(wr.dir, "h10_rr_rec_1797000000.csv")).n == 9000 && wr.rec.state == H10Rec.REC);
        Belt u = new Belt(new File(tmp, "STALL2")); u.data = beats(600); u.stallAfter = 3; u.link(-1L); u.ticks(33); u.drop(); u.stallAfter = 2; u.link(70000L); u.ticks(36);
        T.ok("second stall at another place: still kept", u.has && u.id.equals(NAME) && u.n("REMOVE") == 0);
        u.drop(); u.stallAfter = -1; u.link(70000L); T.ok("and fetched whole when it can be", u.rec.state == H10Rec.REC && H10Rec.read(new File(u.dir, "h10_rr_rec_1797000000.csv")).n == 600);

        // the belt's own error after some bytes, twice
        Belt f = new Belt(new File(tmp, "ERR")); f.data = beats(600); f.getErr = 106; f.errAfter = 1; f.link(-1L); f.ticks(4); boolean first = f.has && f.n("REMOVE") == 0; f.drop(); f.link(70000L); f.ticks(5);
        T.ok("the belt's own error half way, twice: kept", first && f.has && f.id.equals(NAME) && f.n("REMOVE") == 0);

        // remove refused
        Belt r = new Belt(new File(tmp, "REFUSED")); r.listed = 60; r.endless = true; r.removeErr = 106; r.link(-1L); r.ticks(4);
        T.ok("remove refused: no new recording over it, the words, tried again", r.has && r.n("Q14") == 0 && r.rec.state == H10Rec.IDLE && r.note().startsWith("The belt did not delete the recording of"));
        r.removeErr = 0; r.drop(); r.link(70000L);
        T.ok("next connection: removed, a new one runs", r.rec.state == H10Rec.REC && r.on && H10MemRaw.cleared(r.note()));

        // still recording and the stop is refused: never removed
        Belt q = new Belt(new File(tmp, "RUNNING")); q.listed = 60; q.endless = true; q.on = true; q.stopRefused = true; q.link(-1L); q.ticks(5);
        T.ok("a recording that may still run is never removed", q.has && q.n("REMOVE") == 0 && q.n("Q14") == 0 && q.rec.state == H10Rec.IDLE);
        // not this app's
        Belt n = new Belt(new File(tmp, "OTHER")); n.id = "POLARBEAT"; n.listed = 60; n.endless = true; n.link(-1L); n.ticks(5);
        T.ok("another app's recording is never removed", n.has && n.n("REMOVE") == 0);
        // no room for the raw copy
        Belt m = new Belt(new File(tmp, "NOROOM")); File keep = m.dir; m.listed = 60; m.endless = true; Belt m2 = new Belt(new File(keep, "x")); m2.listed = 60; m2.endless = true; H10RecTest.wipe(m2.dir); m2.link(-1L); m2.ticks(5);
        T.ok("the raw copy cannot be written: never removed", m2.has && m2.n("REMOVE") == 0 && m2.said("no raw copy of"));

        // STOP: the over-long recording stays, the next START clears it without a fetch
        Belt p = new Belt(new File(tmp, "STOP")); p.has = false; p.id = ""; p.link(-1L); String own = p.rec.sessionId; p.listed = 60; p.endless = true; p.rec.atStop(p.now); p.ticks(3);
        T.ok("over-long at STOP: raw copy, kept on the belt, STOP over", p.has && p.n("STOPDONE") == 1 && p.n("REMOVE") == 0 && new File(p.dir, "h10_mem_raw_" + own + ".bin").length() == 456);
        p.rec.start(p.now); p.link(-1L);
        T.ok("next START: removed, a new one runs", p.n("REMOVE") == 1 && p.n("GET /" + own + "/SAMPLES.BPB") == 0 && p.rec.state == H10Rec.REC);
        // STOP pressed while the belt is being cleared
        Belt h = new Belt(new File(tmp, "STOPMID")); h.listed = 60; h.endless = true; h.link(-1L); h.rec.atStop(h.now); h.ticks(6);
        T.ok("STOP while clearing: ends, no new recording is started", h.n("STOPDONE") == 1 && h.n("Q14") == 0 && h.rec.state == H10Rec.DONE);

        // 23 Dec: a left-over frame of the fetch before comes first on the next connection
        Belt v = new Belt(new File(tmp, "LEFTOVER")); v.data = beats(300); v.leftOver = new byte[229]; v.leftOver[0] = 0x47; v.link(-1L);
        T.ok("left-over frame: the status is not taken from it", v.rec.state == H10Rec.BUSY && v.said("a left-over frame came before the reply")); v.ticks(4);
        T.ok("left-over frame: asked again, then all as usual", v.n("Q16") == 2 && v.rec.state == H10Rec.REC && H10Rec.read(new File(v.dir, "h10_rr_rec_1797000000.csv")).n == 300);
        // the link closes while clearing
        Belt x = new Belt(new File(tmp, "DROPCLEAR")); x.listed = 60; x.endless = true; x.interruptWorks = false; x.link(-1L); x.ticks(2); x.drop(); x.ticks(3);
        T.ok("link closed while clearing: nothing more is sent", x.has && x.n("REMOVE") == 0 && x.rec.state == H10Rec.IDLE);
    }
}
