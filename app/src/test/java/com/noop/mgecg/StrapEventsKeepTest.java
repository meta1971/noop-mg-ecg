package com.noop.mgecg;

// FILE VERSION 0.147.0 (19 Dec 2026): (BAT63) renewed on purpose: want147 = the verbatim 0.136.0 decode (oldDecode, kept as the record of what older stored rows hold) with the 0.147.0 word changes (event 3 / 29 byte 9 'pack on', event 63 'now' / 'smoothed'); every other id still byte for byte. (EVTXT) renewed on purpose: want147 also 117 state names, 123 sub 4, 124 act / stream / unread pages / backlog, 110 decoded (no 0.136.0 decoder: name kept for a short body); names 120 'Wear-detect report', 61 / 62 named (no body text still).
// FILE VERSION 0.137.0 (13 Dec 2026): events 3, 110, 120 and 124 are stored in strap_events (his question 13 Dec 13:52); every other id handled exactly as in 0.136.0.

import java.util.Locale;
import java.util.Random;

/** StrapEvents.skip() keeps 3 / 110 / 120 / 124 now; decode() gives them a text (existing decoder for 3 and 124, else the event's name) and is byte for byte
 *  the 0.136.0 decode for every other id (61 / 62 / 109 included: no body text for 61 / 62, 109 without its address and name); the table, its key, the insert
 *  and the 30-day delete are unchanged. Pure, synthetic payloads (fixed seed). */
public final class StrapEventsKeepTest {
    private StrapEventsKeepTest() {}

    static final int[] NOW_KEPT = { 3, 110, 120, 124 };

    /** skip() of 0.136.0, verbatim. */
    static boolean oldSkip(int id) { return id == 3 || id == 110 || id == 120 || id == 124; }

    /** decode() of 0.136.0 (main 5a66688), verbatim apart from the helpers' class name. */
    static String oldDecode(int id, byte[] payload) {
        byte[] in = StrapEvents.inner(payload);
        Locale L = Locale.UK;
        if (id == 119 && in.length >= 37 && in[0] == 1)
            return String.format(L, "N=%d n1=%d n2=%d pct1=%.1f pct2=%.1f quality 0/1/2/3 = %.1f/%.1f/%.1f/%.1f %%",
                    u32(in, 1), u32(in, 5), u32(in, 9), f32(in, 13), f32(in, 17), f32(in, 21), f32(in, 25), f32(in, 29), f32(in, 33));
        if (id == 118 && in.length >= 39 && in[0] == 2)
            return String.format(L, "window %d s, progress %d; A=%d B=%d C=%d D=%d E=%d; N=%d n1=%d n2=%d pct1=%.1f pct2=%.1f",
                    u8(in, 3), u8(in, 2), u32(in, 5), u32(in, 9), u16(in, 13), u16(in, 15), u16(in, 17), u32(in, 19), u32(in, 23), u32(in, 27), f32(in, 31), f32(in, 35));
        if (id == 29 && in.length >= 11)
            return String.format(L, "backlog %d pages (%.1f %%), battery %.1f %%, flash status %d, charging %d, wrist %d", u32(in, 0), u16(in, 4) / 10.0, u16(in, 6) / 10.0, u8(in, 8), u8(in, 9), u8(in, 10));
        if (id == 3 && in.length >= 10)
            return String.format(L, "battery %.1f %%, %d mV, charger %d", u32(in, 1) / 10.0, u32(in, 5), u8(in, 9));
        if (id == 63 && in.length >= 11)
            return String.format(L, "current %.2f mA average, %.2f mA now (positive = charging); temperatures %.1f and %.1f C; remaining %d (x0.1 mAh, inferred)",
                    (short) u16(in, 1) / 100.0, (short) u16(in, 3) / 100.0, StrapEvents.ev63BoardC(in), StrapEvents.ev63CellC(in), u16(in, 9));
        if (id == 123 && in.length >= 3) {
            int sid = u16(in, 1);
            String nm = sid == 1 ? "Bluetooth link " + (in.length > 4 && u8(in, 4) == 1 ? "up" : "down") : sid == 4 ? "sensor mode change" : sid == 6 ? "power pack detected" : sid == 7 && in.length >= 8 ? String.format(L, "value %.1f", f32(in, 4)) : "";
            return "sub-id " + sid + (nm.isEmpty() ? "" : ": " + nm);
        }
        if (id == 124 && in.length >= 5) {
            int ph = u8(in, 1), stt = u8(in, 3), val = in.length >= 6 ? u16(in, 4) : u8(in, 4);
            return "phase " + ph + (ph == 1 ? " (start)" : ph == 2 ? " (stop)" : ph == 3 ? " (raw data on)" : "") + ", state " + stt + (stt == 3 || stt == 4 ? " (ECG pair)" : stt == 5 ? " (raw-data collection)" : "") + ", value " + val + " (builds between sessions; meaning open)";
        }
        if (id == 117 && in.length >= 2) return "state " + u8(in, 1);
        if (id == 109 && in.length >= 27)
            return String.format(L, "battery pack: battery %.1f %%, colourway %d, type %d (its address and name are not shown)", u16(in, 23) / 10.0, u8(in, 25), u8(in, 26));
        return "";
    }
    // 0.147.0 BAT63 begin
    /** 0.147.0: the decoder text from 0.147.0 on = the 0.136.0 text above (oldDecode stays verbatim: it documents what rows stored before 0.147.0 hold) with the 0.147.0 word
     *  changes, renewed on purpose: event 3 / 29 byte 9 'pack on' (the battery pack, not charging); event 63 'current X mA now, Y mA smoothed (about 16 s)' (bytes 1-2 instant,
     *  3-4 smoothed: the old text said 'average' for the instant one). Every other id: oldDecode byte for byte. */
    static String want147(int id, byte[] payload) {
        String o = oldDecode(id, payload); byte[] in = StrapEvents.inner(payload);
        if (id == 110 && in.length >= 7) { int s = u8(in, 3); return "Ten-minute report: charging " + u8(in, 2) + ", charger state " + s + (s == 0 ? " (off or paused)" : s == 2 ? " (constant current)" : s == 3 ? " (constant voltage)" : s == 4 ? " (done)" : "") + (u8(in, 6) == 8 ? ", hot pause" : ""); }      // 0.147.0 EVTXT (C4): no 0.136.0 decoder; a short body keeps the name
        if (o.isEmpty()) return o;
        if (id == 3) return o.replace(", charger ", ", pack on ");
        if (id == 29) return o.replace(", charging ", ", pack on ");
        if (id == 117) { int s = u8(in, 1); return o + (s == 0 ? " (off or paused)" : s == 2 ? " (constant current)" : s == 3 ? " (constant voltage)" : s == 4 ? " (done)" : ""); }      // 0.147.0 EVTXT (C3)
        if (id == 123) return o.equals("sub-id 4: sensor mode change") ? "sub-id 4: AFE configuration changed" : o;      // 0.147.0 EVTXT (S12)
        if (id == 124) { int act = u8(in, 1); return "act " + act + (act == 1 ? " (sources 3 and 4 on: an ECG or raw start)" : act == 2 ? " (raw stream off)" : act == 3 ? " (raw stream on)" : "") + ", stream " + u8(in, 3)      // 0.147.0 EVTXT (S11)
                + ", unread pages " + (in.length >= 6 ? u16(in, 4) : u8(in, 4)) + " (probably)" + (in.length >= 12 ? String.format(Locale.UK, ", backlog %.1f %%", f32(in, 8)) : ""); }      // 0.147.0 EVTXT
        if (id == 63) return String.format(Locale.UK, "current %.2f mA now, %.2f mA smoothed (about 16 s) (positive = charging); temperatures %.1f and %.1f C; remaining %d (x0.1 mAh = battery %% x full capacity)",
                (short) u16(in, 1) / 100.0, (short) u16(in, 3) / 100.0, StrapEvents.ev63BoardC(in), StrapEvents.ev63CellC(in), u16(in, 9));
        return o;
    }
    // 0.147.0 BAT63 end
    static int u8(byte[] b, int o) { return StrapEvents.u8(b, o); }
    static int u16(byte[] b, int o) { return StrapEvents.u16(b, o); }
    static long u32(byte[] b, int o) { return StrapEvents.u32(b, o); }
    static float f32(byte[] b, int o) { return StrapEvents.f32(b, o); }

    /** Event payload as the store path gets it (frame byte 11 on): 00 | unix u32 | sub u16 | inner length u16 | inner. */
    static byte[] payload(long ts, byte[] in) {
        byte[] p = new byte[9 + in.length];
        p[1] = (byte) ts; p[2] = (byte) (ts >> 8); p[3] = (byte) (ts >> 16); p[4] = (byte) (ts >> 24);
        p[7] = (byte) in.length; p[8] = (byte) (in.length >> 8);
        System.arraycopy(in, 0, p, 9, in.length);
        return p;
    }
    static void put32(byte[] b, int o, long v) { b[o] = (byte) v; b[o + 1] = (byte) (v >> 8); b[o + 2] = (byte) (v >> 16); b[o + 3] = (byte) (v >> 24); }
    static void put16(byte[] b, int o, int v) { b[o] = (byte) v; b[o + 1] = (byte) (v >> 8); }
    static boolean kept(int id) { for (int k : NOW_KEPT) if (k == id) return true; return false; }

    public static void main(String[] a) throws Exception {
        T.suite("StrapEventsKeepTest");
        long ts = 1765630000L;

        // 1. the four ids are no longer skipped; no id is skipped; 61 / 62 / 109 were never skipped and still are not
        for (int id : NOW_KEPT) { T.ok("event " + id + " was skipped in 0.136.0", oldSkip(id)); T.ok("event " + id + " is stored now (skip false)", !StrapEvents.skip(id)); }
        int skipped = 0, changed = 0;
        for (int id = 0; id <= 65535; id++) { if (StrapEvents.skip(id)) skipped++; if (StrapEvents.skip(id) != oldSkip(id) && !kept(id)) changed++; }
        T.eq("no event id is skipped (0-65535)", 0, skipped);
        T.eq("skip() unchanged for every id other than 3 / 110 / 120 / 124", 0, changed);
        for (int id : new int[] { 61, 62, 109 }) T.ok("event " + id + " stored as before (skip false then and now)", !oldSkip(id) && !StrapEvents.skip(id));

        // 2. their stored text: 3 and 124 by their existing decoders, 110 / 120 by name
        byte[] e3 = new byte[14]; put32(e3, 1, 553); put32(e3, 5, 3912); e3[9] = 1; e3[11] = 7; e3[12] = 8; e3[13] = 9;
        // was: T.eq("event 3 text = its 0.27.1 decoder", "battery 55.3 %, 3912 mV, charger 1", StrapEvents.decode(3, payload(ts, e3)));      // 0.147.0 BAT63 (was)
        T.eq("event 3 text = its 0.27.1 decoder, byte 9 named the battery pack (0.147.0)", "battery 55.3 %, 3912 mV, pack on 1", StrapEvents.decode(3, payload(ts, e3)));      // 0.147.0 BAT63: renewed on purpose: byte 9 = battery pack on (BATTERY E3, OBSERVED)
        byte[] e124 = new byte[12]; e124[0] = 1; e124[1] = 1; e124[2] = 1; e124[3] = 3; put16(e124, 4, 4321); put32(e124, 8, Float.floatToIntBits(12.5f));
        // was: T.eq("event 124 text = its 0.69.0 decoder", "phase 1 (start), state 3 (ECG pair), value 4321 (builds between sessions; meaning open)", StrapEvents.decode(124, payload(ts, e124)));      // 0.147.0 EVTXT (was)
        T.eq("event 124 text from 0.147.0 (act / stream / unread pages, backlog %)", "act 1 (sources 3 and 4 on: an ECG or raw start), stream 3, unread pages 4321 (probably), backlog 12.5 %", StrapEvents.decode(124, payload(ts, e124)));      // 0.147.0 EVTXT: renewed on purpose (AUDIT-DECODE S11)
        byte[] e110 = new byte[12]; e110[2] = 1; e110[3] = 4; e110[4] = 4; e110[5] = 3;
        // was: T.eq("event 110 text = its name", "Ten-minute report", StrapEvents.decode(110, payload(ts, e110)));      // 0.147.0 EVTXT (was)
        T.eq("event 110 text from 0.147.0 = its name + charging / charger state (BATTERY s3)", "Ten-minute report: charging 1, charger state 4 (done)", StrapEvents.decode(110, payload(ts, e110)));      // 0.147.0 EVTXT: renewed on purpose (COULD C4)
        byte[] e120 = new byte[32]; e120[1] = 2; put16(e120, 4, 7200); e120[9] = 1; e120[22] = 88;
        // was: T.eq("event 120 text = its name", "Two-hour report", StrapEvents.decode(120, payload(ts, e120)));      // 0.147.0 EVTXT (was)
        T.eq("event 120 text = its name (from 0.147.0: the wear-detect report)", "Wear-detect report", StrapEvents.decode(120, payload(ts, e120)));      // 0.147.0 EVTXT: renewed on purpose (AUDIT-DECODE S22)
        T.eq("event 110 with an empty body = its name", "Ten-minute report", StrapEvents.decode(110, payload(ts, new byte[0])));
        T.eq("event 3 body too short for its decoder = its name", "Battery level", StrapEvents.decode(3, payload(ts, new byte[9])));
        T.eq("event 124 body too short for its decoder = its name", "Collection policy change", StrapEvents.decode(124, payload(ts, new byte[4])));
        for (int id : NOW_KEPT) T.ok("event " + id + " never stores an empty text", !StrapEvents.decode(id, payload(ts, new byte[0])).isEmpty() && !StrapEvents.decode(id, new byte[0]).isEmpty());
        // was: T.eq("event 3 text = the 0.136.0 text where that decoded", oldDecode(3, payload(ts, e3)), StrapEvents.decode(3, payload(ts, e3)));      // 0.147.0 BAT63 (was)
        T.eq("event 3 text = the 0.136.0 text with the 0.147.0 words where that decoded", want147(3, payload(ts, e3)), StrapEvents.decode(3, payload(ts, e3)));      // 0.147.0 BAT63: renewed on purpose
        // was: T.eq("event 124 text = the 0.136.0 text where that decoded", oldDecode(124, payload(ts, e124)), StrapEvents.decode(124, payload(ts, e124)));      // 0.147.0 EVTXT (was)
        T.eq("event 124 text = the 0.147.0 text where the 0.136.0 one decoded", want147(124, payload(ts, e124)), StrapEvents.decode(124, payload(ts, e124)));      // 0.147.0 EVTXT: renewed on purpose

        // 3. every other id: decode() byte for byte as 0.136.0 (all 256 one-byte ids, bodies 0-60 bytes, fixed-seed random bytes plus the 118 / 119 tags)
        Random r = new Random(137);
        int cases = 0, diff = 0, diffKept = 0;
        for (int id = 0; id <= 255; id++) {
            for (int len = 0; len <= 60; len++) {
                for (int rep = 0; rep < 4; rep++) {
                    byte[] in = new byte[len]; r.nextBytes(in);
                    if (len > 0 && rep == 1) in[0] = 1; if (len > 0 && rep == 2) in[0] = 2;
                    if (len > 2 && rep == 3) { in[1] = (byte) (1 + r.nextInt(7)); in[2] = 0; }
                    byte[] p = payload(ts, in);
                    // was: String now = StrapEvents.decode(id, p), old = oldDecode(id, p);      // 0.147.0 BAT63 (was)
                    String now = StrapEvents.decode(id, p), old = want147(id, p);      // 0.147.0 BAT63: the 0.136.0 text with the 0.147.0 word changes (want147); every other id still byte for byte
                    cases++;
                    if (kept(id)) { if (!old.isEmpty() ? !old.equals(now) : !StrapEvents.name(id).equals(now)) diffKept++; }
                    else if (!old.equals(now)) diff++;
                }
            }
            // a payload shorter than its header or a lying length field
            byte[] shortP = new byte[r.nextInt(9)]; r.nextBytes(shortP);
            // was: if (!kept(id) && !oldDecode(id, shortP).equals(StrapEvents.decode(id, shortP))) diff++;      // 0.147.0 BAT63 (was)
            if (!kept(id) && !want147(id, shortP).equals(StrapEvents.decode(id, shortP))) diff++;      // 0.147.0 BAT63
            byte[] lie = payload(ts, new byte[20]); put16(lie, 7, 400); r.nextBytes(lie); put16(lie, 7, 400);
            // was: if (!kept(id) && !oldDecode(id, lie).equals(StrapEvents.decode(id, lie))) diff++;      // 0.147.0 BAT63 (was)
            if (!kept(id) && !want147(id, lie).equals(StrapEvents.decode(id, lie))) diff++;      // 0.147.0 BAT63
            cases += 2;
        }
        T.ok("decode() of every other id byte for byte as 0.136.0 on " + cases + " payloads (" + diff + " differ)", cases > 60000 && diff == 0);
        T.ok("3 / 124: the 0.136.0 decoder text where it decoded, else the name; 110 / 120: the name (" + diffKept + " differ)", diffKept == 0);

        // 4. 61 / 62 / 109: no body text for 61 / 62 (pack address / name), 109 without its address and name
        byte[] secret = new byte[30]; for (int i = 0; i < 23; i++) secret[i] = (byte) (0xA0 + i);
        put16(secret, 23, 871); secret[25] = 4; secret[26] = 2;
        for (int id : new int[] { 61, 62 }) {
            T.eq("event " + id + " text empty as before", "", StrapEvents.decode(id, payload(ts, secret)));
            // was: T.eq("event " + id + " name as before", "Event " + id, StrapEvents.name(id));      // 0.147.0 EVTXT (was)
            T.eq("event " + id + " named from 0.147.0 (no body text still)", id == 61 ? "Firmware versions" : "Device info (boot count)", StrapEvents.name(id));      // 0.147.0 EVTXT: renewed on purpose (COULD C2: names only)
        }
        String t109 = StrapEvents.decode(109, payload(ts, secret));
        T.eq("event 109 text as before", "battery pack: battery 87.1 %, colourway 4, type 2 (its address and name are not shown)", t109);
        T.eq("event 109 text = 0.136.0", oldDecode(109, payload(ts, secret)), t109);
        int dep = 0;
        for (int k = 0; k < 200; k++) {
            byte[] o = secret.clone(); for (int i = 0; i < 23; i++) o[i] = (byte) r.nextInt(256);
            if (!t109.equals(StrapEvents.decode(109, payload(ts, o)))) dep++;
            for (int id : new int[] { 61, 62 }) if (!StrapEvents.decode(id, payload(ts, o)).isEmpty()) dep++;
        }
        T.eq("109 / 61 / 62 text does not depend on body bytes 0-22 (address / name) over 200 random bodies", 0, dep);

        // 5. names unchanged for the four ids (the stored text of 110 / 120)
        T.eq("name 3", "Battery level", StrapEvents.name(3));
        T.eq("name 110", "Ten-minute report", StrapEvents.name(110));
        // was: T.eq("name 120", "Two-hour report", StrapEvents.name(120));      // 0.147.0 EVTXT (was)
        T.eq("name 120 (0.147.0: the wear-detect report)", "Wear-detect report", StrapEvents.name(120));      // 0.147.0 EVTXT: renewed on purpose
        T.eq("name 124", "Collection policy change", StrapEvents.name(124));

        // 6. stored format and store path unchanged (source text): same table, columns and key; same insert; one 30-day delete; skip() still consulted first
        String src = T.text("app/src/main/java/com/noop/mgecg/StrapEvents.java");
        T.ok("table, columns and key unchanged", src.contains("\"CREATE TABLE IF NOT EXISTS strap_events (ts INTEGER, id INTEGER, ms INTEGER, inner TEXT, dec TEXT, PRIMARY KEY (ts, id, inner))\""));
        T.ok("insert unchanged (INSERT OR IGNORE, same columns)", src.contains("d.execSQL(\"INSERT OR IGNORE INTO strap_events (ts, id, ms, inner, dec) VALUES (?, ?, ?, ?, ?)\", new Object[] {ts, id, now, hex(in), dec});"));
        T.ok("30-day delete unchanged", src.contains("d.execSQL(\"DELETE FROM strap_events WHERE ms < \" + (System.currentTimeMillis() - 30L * 86400000L));"));
        int dels = 0; for (int k = src.indexOf("DELETE FROM"); k >= 0; k = src.indexOf("DELETE FROM", k + 1)) dels++;
        T.eq("one DELETE FROM in StrapEvents.java", 1, dels);
        T.ok("store() guard unchanged (skip consulted first)", src.contains("if (payload == null || payload.length < 9 || skip(id)) return;"));
        T.ok("store() still on its one worker thread", src.contains("EXEC.execute(new Runnable() {") && src.contains("Executors.newSingleThreadExecutor()"));
        T.ok("store() still decodes into dec", src.contains("String dec = decode(id, payload);"));
        String ma = T.text("app/src/main/java/com/noop/mgecg/MainActivity.java");
        T.ok("MainActivity passes every event frame to StrapEvents.store", ma.contains("StrapEvents.store(this, id, payload);"));
        System.exit(T.done());
    }
}
