package com.noop.mgecg;

// FILE VERSION 0.147.0 (19 Dec 2026): (FINAL NIT-3, REVIEW-CODE-2, 20 Dec) battery-pack frames: the day cap is checked before a frame joins the unique set, so the set holds at most 1,000 frames a day (it kept growing after the cap) and is cleared with the day caps (packSeen147()).
// FILE VERSION 0.147.0 (19 Dec 2026): (PACKCAP) frame types 53 / 54 / 55 are kept once per frame a day (the live 0004 frame and its byte-identical 0005 copy from the pull count once), day cap 1,000 (was 400 counting both; AUDIT-DATA S1); the Live frames screen names type 54 'battery pack'. Storage and names only.
// FILE VERSION 0.146.0 (18 Dec 2026): (NIGHTCON, UNKFRAME) B1: console frames (type 50) are kept outside a reading's window too while keepConsole is on (set by MainActivity from the day logger), with their own 30 MB a day; every capture cap resets when the date changes; resetConsoleCaps(). B2: a frame of a type / layout the app does not know gives a key line UNKNOWN_FRAME (3 per type / layout a day, printable text masked) and is counted per day.
// FILE VERSION 0.107.0 (2 Dec 2026): cmdName tags 29 REBOOT_STRAP, 96 ENTER_HIGH_FREQ_SYNC and 140 SET_ADVERTISING_NAME "[destructive]" like the other blocked opcodes (all three are refused by MainActivity.isForbiddenOpcode). Names only.
// 0.51.0 (10 Nov 2026): console frames also feed ConsoleCatalog (AfeDecode); lastLive16(). FILE VERSION 0.20.0 (27 Oct 2026): what the strap is sending, live. Pure Java (no Android), tested off the phone on real frames.

import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;

/**
 * Counts and remembers every notification the strap sends, so the "Live frames" screen can show the packets arriving (type 43 live raw ECG, type 40 live heart rate,
 * type 47 history, 48 to 50 events and logs, 36 command replies). One call per notification, cheap: a counter, a small ring of arrival times for the rate, and a copy of
 * the first 36 bytes for the line shown on screen (formatted only when the screen is open). Live types and history types keep separate line rings so a history pull
 * (hundreds of frames a second) cannot push the live lines off the screen.
 */
final class FrameMonitor {
    private FrameMonitor() {}

    static final int HEAD = 36, LIVE_LINES = 120, HIST_LINES = 80, RATE_N = 12;

    static final class Entry {
        final long ms; final String ch; final int len; final byte[] head;
        Entry(long ms, String ch, int len, byte[] head) { this.ms = ms; this.ch = ch; this.len = len; this.head = head; }
    }

    static final class Row {
        final int key;
        long total, lastMs;
        final long[] ring = new long[RATE_N];
        int rn;
        Entry last;
        Row(int key) { this.key = key; }
    }

    /** What the screen shows for one row. */
    static final class RowInfo {
        String name, last;
        long total;
        double perSecond, agoSeconds;
        boolean active;
        int type;
    }

    private static final Object LOCK = new Object();
    private static final HashMap<Integer, Row> rows = new HashMap<>();
    private static final ArrayDeque<Entry> live = new ArrayDeque<>(), hist = new ArrayDeque<>();
    private static long sinceMs = System.currentTimeMillis();

    static void clear() {
        synchronized (LOCK) { rows.clear(); live.clear(); hist.clear(); sinceMs = System.currentTimeMillis(); }
    }

    static long sinceMs() { synchronized (LOCK) { return sinceMs; } }

    private static boolean isWhoop(byte[] f) { return f != null && f.length >= 12 && (f[0] & 0xFF) == 0xAA && f[1] == 1; }

    static int typeOf(byte[] f) { return isWhoop(f) ? (f[8] & 0xFF) : 0; }

    /** Key: type, then layout (types 43 and 47) or command (type 36), then length. */
    static int keyOf(byte[] f) {
        int type = typeOf(f), sub = 0;
        if (type == 43 || type == 47) sub = f[9] & 0xFF;
        else if (type == 36 && f.length > 10) sub = f[10] & 0xFF;
        return (type << 24) | (sub << 16) | (f.length & 0xFFFF);
    }

    /** Call once per notification with the arrival time, the short characteristic id (for example "0005") and the value. */
    // 0.25.0: raw capture of frames that are not decoded yet (console log type 50 and the device-info channel 0007), to unknown_frames_<date>.hex
    static volatile boolean imuCapture; private static int capImu;      // 0.46.0 TEST (Settings > Live motion capture, off by default): while on, frames of any type other than 40 / 43 / 48 / 50 / 53-55 are saved raw (first 400 of a reading) so a live IMU stream can be decoded
    private static volatile java.io.File capDir; private static int cap50, cap07, capPuf; private static long capBytes;      // 0.42.4: capPuf = types 53 / 54 / 55 (strap-originated puffin events and relative-event frames), kept always: only 4 type-54 frames in 53 pulls, never stored raw
    static void captureTo(java.io.File dir) { if (dir != null) capDir = dir; }
    private static volatile long capUntil;                                       // 0.25.2: console (type 50) frames are kept only while a reading runs and for 150 s after it
    static void captureWindow(long untilMs) { capUntil = untilMs; }
    static void captureReset() { synchronized (LOCK) { cap50 = 0; capImu = 0; } }
    // 0.146.0 NIGHTCON begin
    /** 0.146.0 (B1): while on, console frames (type 50) are kept outside a reading's window too (MainActivity sets it at each day-log tick from DayLog.enabled). They go to the same
     *  unknown_frames_<date>.hex and ConsoleCatalog. Console text has its own cap, 30 MB a day (CONSOLE_DAY_CAP); the 3,000-frame cap of a reading's window applies only while keepConsole is off. */
    static volatile boolean keepConsole;
    static final long CONSOLE_DAY_CAP = 30000000L;
    private static String capDay = ""; private static long conBytes;
    /** 0.146.0 (B1): resets the console caps (the reading window's 3,000 frames and the day's 30 MB), e.g. at the start of each ECG battery session. */
    public static void resetConsoleCaps() { synchronized (LOCK) { cap50 = 0; conBytes = 0L; } }
    /** Under LOCK, with the capture file's date: a new date resets every day cap (console, device-info, strap events, the 5 MB of the other kinds). */
    // was: private static void dayCaps(String day) { if (!day.equals(capDay)) { capDay = day; cap50 = 0; cap07 = 0; capPuf = 0; capBytes = 0L; conBytes = 0L; } }      // 0.147.0 PACKCAP (was)
    private static void dayCaps(String day) { if (!day.equals(capDay)) { capDay = day; cap50 = 0; cap07 = 0; capPuf = 0; capBytes = 0L; conBytes = 0L; packSeen147.clear(); } }      // 0.147.0 PACKCAP: PACKCAP: the unique-frame set starts again each day
    static long consoleBytesToday() { synchronized (LOCK) { return conBytes; } }
    // 0.147.0 PACKCAP begin
    /** 0.147.0 (AUDIT-DECODE / KNOWLEDGE 4): types 53 / 54 / 55 = strap frames of the battery pack (54) and its relatives; a live frame on channel 0004 comes again byte for byte on 0005 with
     *  the next pull (19 Dec: 140 live, 249 pulled), so each frame is kept once a day (by its bytes) and the day cap counts unique frames: 1,000 (AUDIT-DATA S1). Storage only. */
    static final int PACK_DAY_CAP147 = 1000;
    private static final java.util.HashSet<String> packSeen147 = new java.util.HashSet<String>();
    static String packKey147(byte[] f) { StringBuilder s = new StringBuilder(f.length * 2); for (byte b : f) s.append(String.format("%02X", b & 0xFF)); return s.toString(); }
    static int packToday147() { synchronized (LOCK) { return capPuf; } }
    /** FINAL (REVIEW-CODE-2 NIT-3): the frames in today's unique set (at most PACK_DAY_CAP147: the cap is checked before a frame is added; cleared with the day caps). */
    static int packSeen147() { synchronized (LOCK) { return packSeen147.size(); } }
    // 0.147.0 PACKCAP end
    // 0.146.0 NIGHTCON end
    // 0.146.0 UNKFRAME begin
    /** 0.146.0 (B2): where the UNKNOWN_FRAME key lines go (MainActivity sets it to its log). */
    interface KeyLog { void line(String s); }
    static volatile KeyLog keyLog;
    static final int UNKNOWN_LINES_PER_KEY = 3, UNKNOWN_HEAD = 24;
    private static String unkDay = ""; private static int unkCount;
    private static final HashMap<Integer, Integer> unkLines = new HashMap<>();
    /** The types / layouts the app knows: replies 36, live HR 40, events / metadata / console 48-50, strap events 53-55 (any layout); live 43 layouts 16 / 17 / 21; history 47 layouts
     *  16 / 17 / 18 / 20 / 21 / 22 / 26. Type 0 (not a strap frame, e.g. the device-info channel) is not judged here. */
    static boolean known(int type, int layout) {
        switch (type) {
            case 0: case 36: case 40: case 48: case 49: case 50: case 53: case 54: case 55: return true;
            case 43: return layout == 16 || layout == 17 || layout == 21;
            case 47: return layout == 16 || layout == 17 || layout == 18 || layout == 20 || layout == 21 || layout == 22 || layout == 26;
            default: return false;
        }
    }
    /** The key line of an unknown frame: type, layout (byte 9), length, the first 24 bytes in hex with every run of 3 or more printable characters masked (no name or serial is printed). */
    static String unknownLine(byte[] f) {
        int n = Math.min(UNKNOWN_HEAD, f.length); boolean[] m = new boolean[n]; int i = 0;
        while (i < n) { int j = i; while (j < n && f[j] >= 0x20 && f[j] <= 0x7E) j++; if (j - i >= 3) for (int k = i; k < j; k++) m[k] = true; i = Math.max(j, i + 1); }
        StringBuilder h = new StringBuilder(); for (int k = 0; k < n; k++) h.append(m[k] ? "**" : String.format("%02X", f[k] & 0xFF));
        return "UNKNOWN_FRAME type=" + typeOf(f) + " layout=" + (f.length > 9 ? f[9] & 0xFF : -1) + " len=" + f.length + " head=" + h;
    }
    /** Counts an unknown frame (per day) and returns its key line when one is due (3 per type / layout a day), else null. */
    static String unknown(long nowMs, byte[] f) {
        String day = new SimpleDateFormat("yyyyMMdd", Locale.UK).format(new Date(nowMs)); int k = (typeOf(f) << 8) | (f.length > 9 ? f[9] & 0xFF : 0);
        synchronized (LOCK) {
            if (!day.equals(unkDay)) { unkDay = day; unkCount = 0; unkLines.clear(); }
            unkCount++;
            Integer c = unkLines.get(k); int cn = c == null ? 0 : c;
            if (cn >= UNKNOWN_LINES_PER_KEY) return null;
            unkLines.put(k, cn + 1);
        }
        return unknownLine(f);
    }
    /** Unknown frames seen today (unknownDay(), yyyyMMdd), for the prefs and mg_export_info. */
    static int unknownToday() { synchronized (LOCK) { return unkCount; } }
    static String unknownDay() { synchronized (LOCK) { return unkDay; } }
    // 0.146.0 UNKFRAME end
    private static void capture(long nowMs, String ch, byte[] f, int kind) {
        java.io.File dir = capDir; if (dir == null) return;
        synchronized (LOCK) {
            dayCaps(new java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.UK).format(new java.util.Date(nowMs)));      // 0.146.0 NIGHTCON
            // was: if (kind == 1) { if (cap50 >= 3000) return; cap50++; } else if (kind == 2) { if (capPuf >= 400) return; capPuf++; } else if (kind == 3) { if (capImu >= 400) return; capImu++; } else { if (cap07 >= 300) return; cap07++; }      // 0.146.0 NIGHTCON (was)
            // was: if (kind == 1) { if (!keepConsole && cap50 >= 3000) return; cap50++; } else if (kind == 2) { if (capPuf >= 400) return; capPuf++; } else if (kind == 3) { if (capImu >= 400) return; capImu++; } else { if (cap07 >= 300) return; cap07++; }      // 0.146.0 NIGHTCON: no frame cap while keepConsole (the day cap below holds)      // 0.147.0 PACKCAP (was)
            if (kind == 1) { if (!keepConsole && cap50 >= 3000) return; cap50++; } else if (kind == 2) { if (capPuf >= PACK_DAY_CAP147 || !packSeen147.add(packKey147(f))) return; capPuf++; } else if (kind == 3) { if (capImu >= 400) return; capImu++; } else { if (cap07 >= 300) return; cap07++; }      // 0.147.0 PACKCAP: PACKCAP (AUDIT-DATA S1): types 53 / 54 / 55 count unique frames (the 0004 frame and its byte-identical 0005 copy from a pull once) and the day cap is 1,000 (was 400 counting both: 389 by 14:20 on 19 Dec) (FINAL NIT-3: the cap is checked first, so the set holds at most 1,000 frames a day)
            // was: if (capBytes > 5000000L) return;      // 0.146.0 NIGHTCON (was)
            if (kind == 1 ? conBytes > CONSOLE_DAY_CAP : capBytes > 5000000L) return;      // 0.146.0 NIGHTCON: console 30 MB a day, the other kinds 5 MB a day
            try (java.io.FileWriter w = new java.io.FileWriter(new java.io.File(dir, "unknown_frames_" + new java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.UK).format(new java.util.Date(nowMs)) + ".hex"), true)) {
                // was: StringBuilder sb = new StringBuilder(); for (byte b : f) sb.append(String.format("%02X", b & 0xFF)); String ln = nowMs + " " + (ch.length() >= 8 ? ch.substring(4, 8) : ch) + " " + f.length + " " + sb + "\n"; w.write(ln); capBytes += ln.length();      // 0.146.0 NIGHTCON (was)
                StringBuilder sb = new StringBuilder(); for (byte b : f) sb.append(String.format("%02X", b & 0xFF)); String ln = nowMs + " " + (ch.length() >= 8 ? ch.substring(4, 8) : ch) + " " + f.length + " " + sb + "\n"; w.write(ln); if (kind == 1) conBytes += ln.length(); else capBytes += ln.length();      // 0.146.0 NIGHTCON
            } catch (Exception ignored) { }
        }
    }
    static void note(long nowMs, String ch, byte[] f) {
        if (f == null || f.length == 0) return;
        int key = keyOf(f);
        if (!known(key >>> 24, f.length > 9 ? f[9] & 0xFF : 0)) { String u = unknown(nowMs, f); KeyLog kl = keyLog; if (u != null && kl != null) { try { kl.line(u); } catch (Throwable ignored) { } } }      // 0.146.0 UNKFRAME
        // was: if (capDir != null && ch != null) { int ty = key >>> 24; if (ty == 50 && nowMs <= capUntil) { capture(nowMs, ch, f, 1); try { ConsoleCatalog.feed(capDir, f, nowMs); } catch (Throwable ignored) { } } /* 0.51.0: console catalogue and register lines */ else if (ty == 53 || ty == 54 || ty == 55) capture(nowMs, ch, f, 2); else if (imuCapture && ty != 40 && ty != 43 && ty != 48 && ty != 50) capture(nowMs, ch, f, 3); }      // 0.146.0 NIGHTCON (was)
        if (capDir != null && ch != null) { int ty = key >>> 24; if (ty == 50 && (nowMs <= capUntil || keepConsole)) { capture(nowMs, ch, f, 1); try { ConsoleCatalog.feed(capDir, f, nowMs); } catch (Throwable ignored) { } } /* 0.51.0: console catalogue and register lines */ else if (ty == 53 || ty == 54 || ty == 55) capture(nowMs, ch, f, 2); else if (imuCapture && ty != 40 && ty != 43 && ty != 48 && ty != 50) capture(nowMs, ch, f, 3); }      // 0.146.0 NIGHTCON: console also while keepConsole (the day logger is on)
        Entry e = new Entry(nowMs, ch, f.length, Arrays.copyOf(f, Math.min(f.length, HEAD)));
        int type = key >>> 24;
        synchronized (LOCK) {
            Row r = rows.get(key);
            if (r == null) { r = new Row(key); rows.put(key, r); }
            r.total++; r.lastMs = nowMs; r.last = e;
            r.ring[r.rn % RATE_N] = nowMs; r.rn++;
            ArrayDeque<Entry> q = (type == 47 || type == 36) ? hist : live;
            q.addFirst(e);
            int cap = q == live ? LIVE_LINES : HIST_LINES;
            while (q.size() > cap) q.removeLast();
        }
    }

    /** 0.51.0: {phone ms of arrival, strap time in s} of the newest live R16 frame, or null (the scale lab dates the audio start on the strap clock). */
    static double[] lastLive16() {
        synchronized (LOCK) {
            Row best = null; for (Row r : rows.values()) if ((r.key >>> 24) == 43 && ((r.key >>> 16) & 0xFF) == 16 && r.last != null && (best == null || r.lastMs > best.lastMs)) best = r;
            if (best == null || best.last.head.length < 21) return null;
            byte[] h = best.last.head; return new double[] { best.last.ms, u32(h, 15) + u16(h, 19) / 32768.0 };
        }
    }

    static String layoutName(int type, int layout) {
        if (type == 43) {
            switch (layout) {
                case 16: return "live raw ECG 500 Hz";
                case 17: return "live filtered ECG 100 Hz";
                default: return "live raw layout " + layout;
            }
        }
        switch (layout) {
            case 16: return "history: raw ECG 500 Hz";
            case 17: return "history: filtered ECG";
            case 18: return "history: per-second summary";
            case 20: return "history: raw optical 50 Hz";
            case 21: return "history: raw motion 100 Hz";
            case 26: return "history: pulse packet";
            default: return "history layout " + layout;
        }
    }

    // 0.106.0: full strap command map from the official app 5.479.1 opcode enum (iv0/e.java). 126/127 kept as our experimental live/save cells.
    static String cmdName(int c) {
        switch (c) {
            case 1: return "LINK_VALID";
            case 2: return "GET_MAX_PROTOCOL_VERSION";
            case 3: return "TOGGLE_REALTIME_HR";
            case 7: return "REPORT_VERSION_INFO";
            case 10: return "SET_CLOCK_DEPRECATED";
            case 11: return "GET_CLOCK_DEPRECATED";
            case 14: return "TOGGLE_GENERIC_HR_PROFILE";
            case 16: return "TOGGLE_R7_DATA_COLLECTION";
            case 19: return "RUN_HAPTIC_PATTERN_MAVERICK";
            case 20: return "ABORT_HISTORICAL_TRANSMITS";
            case 22: return "SEND_HISTORICAL_DATA";
            case 23: return "HISTORICAL_DATA_RESULT";
            case 25: return "FORCE_TRIM [destructive]";
            case 26: return "GET_BATTERY_LEVEL";
            case 29: return "REBOOT_STRAP [destructive]";
            case 32: return "POWER_CYCLE_STRAP [destructive]";
            case 33: return "SET_READ_POINTER";
            case 34: return "GET_DATA_RANGE";
            case 35: return "GET_HELLO_HARVARD";
            case 36: return "START_FIRMWARE_LOAD [destructive]";
            case 37: return "LOAD_FIRMWARE_DATA [destructive]";
            case 38: return "PROCESS_FIRMWARE_IMAGE [destructive]";
            case 39: return "SET_LED_DRIVE";
            case 40: return "GET_LED_DRIVE";
            case 41: return "SET_TIA_GAIN";
            case 42: return "GET_TIA_GAIN";
            case 43: return "SET_BIAS_OFFSET";
            case 44: return "GET_BIAS_OFFSET";
            case 45: return "ENTER_BLE_DFU [destructive]";
            case 52: return "SET_DP_TYPE";
            case 53: return "FORCE_DP_TYPE";
            case 63: return "SEND_R10_R11_REALTIME";
            case 66: return "SET_ALARM_TIME";
            case 67: return "GET_ALARM_TIME";
            case 68: return "RUN_ALARM";
            case 69: return "DISABLE_ALARM";
            case 76: return "GET_ADVERTISING_NAME_HARVARD";
            case 77: return "SET_ADVERTISING_NAME_HARVARD";
            case 79: return "RUN_HAPTICS_PATTERN";
            case 80: return "GET_ALL_HAPTICS_PATTERN";
            case 81: return "START_RAW_DATA";
            case 82: return "STOP_RAW_DATA";
            case 83: return "VERIFY_FIRMWARE_IMAGE [destructive]";
            case 84: return "GET_BODY_LOCATION_AND_STATUS";
            case 96: return "ENTER_HIGH_FREQ_SYNC [destructive]";
            case 97: return "EXIT_HIGH_FREQ_SYNC";
            case 98: return "GET_EXTENDED_BATTERY_INFO";
            case 105: return "TOGGLE_IMU_MODE_HISTORICAL";
            case 106: return "TOGGLE_IMU_MODE";
            case 107: return "ENABLE_OPTICAL_DATA";
            case 108: return "TOGGLE_OPTICAL_MODE";
            case 115: return "START_DEVICE_CONFIG_KEY_EXCHANGE";
            case 116: return "SEND_NEXT_DEVICE_CONFIG";
            case 117: return "START_FF_KEY_EXCHANGE";
            case 118: return "SEND_NEXT_FF";
            case 119: return "SET_DEVICE_CONFIG_VALUE";
            case 120: return "SET_FF_VALUE";
            case 121: return "GET_DEVICE_CONFIG_VALUE";
            case 122: return "STOP_HAPTICS";
            case 123: return "SELECT_WRIST";
            case 124: return "TOGGLE_LABRADOR_DATA_GENERATION";
            case 125: return "TOGGLE_LABRADOR_RAW_SAVE";
            case 126: return "live raw ECG on/off [experimental]";
            case 127: return "save filtered ECG [experimental]";
            case 128: return "GET_FF_VALUE";
            case 131: return "SET_RESEARCH_PACKET";
            case 132: return "GET_RESEARCH_PACKET";
            case 139: return "TOGGLE_LABRADOR_FILTERED";
            case 140: return "SET_ADVERTISING_NAME [destructive]";
            case 141: return "GET_ADVERTISING_NAME";
            case 142: return "START_FIRMWARE_LOAD_NEW [destructive]";
            case 143: return "LOAD_FIRMWARE_DATA_NEW [destructive]";
            case 144: return "PROCESS_FIRMWARE_IMAGE_NEW [destructive]";
            case 145: return "GET_HELLO";
            case 146: return "SET_CLOCK";
            case 147: return "GET_CLOCK";
            case 151: return "GET_BATTERY_PACK_INFO";
            case 153: return "TOGGLE_PERSISTENT_R20";
            case 154: return "TOGGLE_PERSISTENT_R21";
            case 155: return "START_CERTIFICATE_TRANSFER [destructive]";
            case 156: return "LOAD_CERTIFICATE [destructive]";
            case 157: return "VERIFY_CERTIFICATE [destructive]";
            case 158: return "PROCESS_CERTIFICATE [destructive]";
            case 159: return "LOCK_DEVICE [destructive]";
            case 160: return "TOGGLE_REALTIME_STEPS";
            default: return "command " + c;
        }
    }

    static String nameOf(int key) {
        int type = key >>> 24, sub = (key >>> 16) & 0xFF, len = key & 0xFFFF;
        switch (type) {
            case 0: return "other (not a strap frame), " + len + " B";
            case 36: return "36 reply: " + cmdName(sub) + ", " + len + " B";
            case 40: return "40 live heart rate, " + len + " B";
            case 43: return "43 " + layoutName(43, sub) + ", " + len + " B";
            case 47: return "47 " + layoutName(47, sub) + ", " + len + " B";
            case 48: return "48 event, " + len + " B";
            case 49: return "49 metadata, " + len + " B";
            // was: case 50: return "50 console log, " + len + " B";      // 0.147.0 PACKCAP (was)
            case 50: return "50 console log, " + len + " B"; case 54: return "54 battery pack, " + len + " B";      // 0.147.0 PACKCAP: PACKCAP (AUDIT-TEXT, KNOWLEDGE 4): frame type 54 = the battery pack (EVENTS 3, CONSOLE 8)
            default: return type + " type " + type + ", " + len + " B";
        }
    }

    private static long u32(byte[] f, int o) { return (f[o] & 0xFFL) | ((f[o + 1] & 0xFFL) << 8) | ((f[o + 2] & 0xFFL) << 16) | ((f[o + 3] & 0xFFL) << 24); }
    private static int u16(byte[] f, int o) { return (f[o] & 0xFF) | ((f[o + 1] & 0xFF) << 8); }

    /** The fields worth seeing at a glance, from the stored head of the frame. */
    static String detail(Entry e) {
        byte[] f = e.head;
        int type = typeOf(f);
        if (type == 0) return "";
        StringBuilder s = new StringBuilder();
        if ((type == 43 || type == 47) && f.length >= 26) {
            int layout = f[9] & 0xFF;
            s.append("ctr ").append(u32(f, 11));
            if (layout == 16 && f.length >= 34) s.append("  n ").append(u16(f, 32));
            if (layout == 17 && f.length >= 34) s.append("  n ").append(u16(f, 32));
            if (layout == 16 || layout == 17) s.append("  q ").append(f[21] & 0xFF).append("  st ").append(f[24] & 0xFF).append("  prog ").append(f[25] & 0xFF);
            if (layout == 16 && (f[24] & 0xFF) == 2) s.append("  result ").append(f[23] & 0xFF).append("  avgHR ").append(f[27] & 0xFF);
            if (layout == 18 && f.length >= 23) s.append("  HR ").append(f[22] & 0xFF);
            if (f.length >= 21) {
                double rec = u32(f, 15) + u16(f, 19) / 32768.0;
                double d = e.ms / 1000.0 - rec;
                if (d > -5 && d < 100000) s.append(type == 43 ? "  lag " : "  age ").append(String.format(Locale.UK, "%.2f s", d));
            }
        } else if (type == 40 && f.length >= 17) {
            s.append("HR ").append(f[16] & 0xFF).append(" bpm");
        } else if (type == 36 && f.length >= 13) {
            s.append("result ").append(f[12] & 0xFF);
        } else if (type == 48 && f.length >= 11) {
            s.append("id ").append(f[10] & 0xFF);
        }
        return s.toString();
    }

    static String line(Entry e) {
        int key = keyOf(e.head.length == e.len ? e.head : padded(e));
        return new SimpleDateFormat("HH:mm:ss.S", Locale.UK).format(new Date(e.ms)) + "  " + e.ch + "  " + shortName(key) + "  " + detail(e);
    }

    private static byte[] padded(Entry e) { byte[] b = Arrays.copyOf(e.head, e.len); return b; }

    static String shortName(int key) {
        int type = key >>> 24, sub = (key >>> 16) & 0xFF, len = key & 0xFFFF;
        if (type == 0) return "other " + len + "B";
        if (type == 43 || type == 47) return type + " L" + sub + " " + len + "B";
        if (type == 36) return "36 c" + sub + " " + len + "B";
        return type + " " + len + "B";
    }

    static List<RowInfo> rows(long nowMs) {
        List<RowInfo> out = new ArrayList<>();
        synchronized (LOCK) {
            for (Row r : rows.values()) {
                RowInfo i = new RowInfo();
                i.type = r.key >>> 24;
                i.name = nameOf(r.key);
                i.total = r.total;
                i.agoSeconds = (nowMs - r.lastMs) / 1000.0;
                int n = Math.min(r.rn, RATE_N);
                double rate = 0;
                if (n >= 2 && i.agoSeconds < 12) {
                    long newest = r.ring[(r.rn - 1) % RATE_N], oldest = r.ring[(r.rn - n) % RATE_N];
                    if (newest > oldest) rate = (n - 1) * 1000.0 / (newest - oldest);
                }
                i.perSecond = rate;
                i.active = i.agoSeconds < 2.5;
                i.last = r.last == null ? "" : detail(r.last);
                out.add(i);
            }
        }
        Collections.sort(out, new Comparator<RowInfo>() {
            @Override public int compare(RowInfo a, RowInfo b) {
                int ra = rank(a.type), rb = rank(b.type);
                if (ra != rb) return Integer.compare(ra, rb);
                return a.name.compareTo(b.name);
            }
        });
        return out;
    }

    /** Live types first (43, 40), then events and logs, then history, then replies. */
    private static int rank(int type) {
        switch (type) { case 43: return 0; case 40: return 1; case 48: return 2; case 49: return 3; case 50: return 4; case 47: return 5; case 36: return 6; default: return 7; }
    }

    static List<String> lines(boolean history, int max) {
        List<String> out = new ArrayList<>();
        synchronized (LOCK) {
            for (Entry e : history ? hist : live) { if (out.size() >= max) break; out.add(line(e)); }
        }
        return out;
    }

    /** The table as plain text (used by the Copy button and the tests). */
    static String table(long nowMs) {
        StringBuilder s = new StringBuilder();
        for (RowInfo i : rows(nowMs)) {
            s.append(String.format(Locale.UK, "%-44s %8d %6.1f/s %7.1fs  %s\n", i.name, i.total, i.perSecond, i.agoSeconds, i.last));
        }
        return s.toString();
    }
}
