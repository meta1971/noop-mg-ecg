package com.noop.mgecg;

// FILE VERSION 0.147.0 (19 Dec 2026): (FINAL KWORD, TESTS-2 note, 20 Dec) event 63 'Remaining capacity' note: a K above 0 but outside 1900-2030 falls back to the copy's usual K and now says 'the usual value for this copy' (it said 'learnt by the decode check'; DecodeCheck.K63 never stores such a K, so held values do not change).
// FILE VERSION 0.147.0 (19 Dec 2026): (BAT63) STRAP BATTERY (EVENT 63): 'Current now' = bytes 1-2 (instant) and 'Current, smoothed (about 16 s)' = bytes 3-4 (s145.4: the old 'Average' / 'Present' names were reversed); remaining capacity = battery % x full capacity (K / 10 mAh, learnt K of DecodeCheck or the copy's usual 1960 / 1970), the '21.93-21.95, not a fixed factor' note gone (M3); STATUS 'Strap battery current' and 'Strap battery detail' rebuilt from the stored inner bytes (old stored rows read right too), event 3 / 29 byte 9 = the battery pack ('on the battery pack'; 'charging' only from event 110 byte 2 / event 117), the strap's own time left / time to full (event 3, COULD C1). (EVTXT) ECG END-OF-READING notes: 118 b3 / b2 / last byte (complete / stopped / failed), B first beat, C / D / E smallest / largest / median, placeholders named; 119 = the first 30-s window (S10). (SDROWS) per-second rows: f113 'Heart-rate tracker uncertainty (ln P)' (KALMAN; B's floor -4.614), byte 33 bit 3 = fit flag 2 (exact) and bit 7 a doubtful beat interval (INFERRED), 'Byte 32 bit 7' set / clear (not a stillness flag: set in ~5 % of still seconds), green LED steps 5-11 in mA (AfeApply map); STORAGE: room left (bytes 42-45 / 15, exact), records not yet sent (38-41, probably), oldest page pointer (14-17) instead of 'Undecoded bytes'. (EV112) STRAP BATTERY rows from the newest event 112 (sent at boot: health %, full capacity = event 63's K, cycles, cell voltage / temperature / current seen; EVENTS 3, console-checked; COULD C2).
// FILE VERSION 0.144.0 (17 Dec 2026): (AFEAPPLY, TEXTS) (AFEAPPLY) one STATUS row 'Optical settings applied' (AfeApply, the newest analysed reading, memory only). (TEXTS) words: bytes 106 / 107 shown as two values, 8 x the green photocurrent of slot B / A (was one 'Detector level' u16); the pulse strength index is relative to the light level; the gain word is the request; SpO2 windows 19.5 min after sleep starts then every 20 min; pulse-wave snapshots 40 s every 20 min. Display only: no BLE, command or stored value changes.
// FILE VERSION 0.129.0 (10 Dec 2026, review): the per-second record's bytes 71-72 row is named as event 63's board row, 'Board temperature (near skin)' (one sensor, one name; it was
//   'Ambient (inside the strap)'). Display words only: no stored text, CSV header or export changes.
// FILE VERSION 0.129.0 (10 Dec 2026): (B129-L) STRAP BATTERY (EVENT 63) temperatures follow R18 (INFERRED post hoc, D3 T2): 'Cell temperature' = body bytes 7-8 (= R18 69-70), 'Board temperature (near skin)' = body bytes 5-6 (= R18 71-72); the cell was read from 5-6 and 7-8 called ambient. STATUS 'Strap battery current' note names the stored order. Values, stored text, tables and CSV unchanged.
// FILE VERSION 0.123.0 (8 Dec 2026): (EXPORTFIX) typeRows: COUNT(*), MIN(ts), MAX(ts) of r18 as three sub-queries (one select with all three is a full table scan; MIN and MAX alone are primary-key lookups). Same values.
// FILE VERSION 0.122.0 (7 Dec 2026): (B122-N2) bytes 108 / 109 are named 'Pulse strength index' (a log pulse-power index, SL12), not 'Pulse signal-to-noise'.
// FILE VERSION 0.119.0 (6 Dec 2026): (SL13) RECORD TYPES row "Pulse-wave snapshots": 'pulse-wave snapshots stored: N, last at hh:mm' from daylog.db table r26 (DayLog.r26Count, on the strapdata thread).
// FILE VERSION 0.117.0 (6 Dec 2026): Simple mode only (UxKit.research false): group headings in plain words (Labels.plain), notes without their leading strap byte offsets (simpleNote), no record-layout group or live raw 500 Hz test row (simpleHides); pills 48 dp; raw exception text only in Research mode. Rows, values, Copy text and the row builders unchanged.
// FILE VERSION 0.116.0 (6 Dec 2026): STATUS row "Sensor chip (AFE)": whether the strap's sensor chip (MAX86176) takes its settings, from the strap console the app saved yesterday and
//   today (AfeHealth; the console is kept only during an ECG reading and 150 s after it). Read only: nothing is sent to the strap.
// FILE VERSION 0.114.0 (5 Dec 2026): text only: ECG FRONT END row "Gain and reference (measured on held runs)": 0.0636 (95 % 0.059-0.066) from the 5 Dec held runs, 64/1000, Apple Watch 0.061-0.066; the third party's 19 % sentence is gone. Value 120 V/V, 1.0 V unchanged.
// FILE VERSION 0.113.0 (5 Dec 2026): text fixes only: high-pass 0.40 Hz (measured), live R17 filter 0.500 Hz, gain note (160 V/V candidate, third party 75.93 nV), level step row,
//   remaining / battery % from the newest condition report (the fixed 21.95 is gone), layout 17 named, backlog = at the start of the last pull, survival counter once, saved ANR traces under process deaths.
// FILE VERSION 0.108.0 (2 Dec 2026): STORAGE block (oldest and newest record on the strap, pages not yet pulled, time at the read pointer, the time of the answer) from the newest
//   GET_DATA_RANGE answer (DataRange: kept by the hook in MainActivity.noteDataRange, else read from the app log line); falls back to the pointers in prefs "backlog". Sends nothing.
// FILE VERSION 0.54.4 (14 Nov 2026): the ECG FRONT END rows carry the 14 Nov evidence (sister-chip formula, the exact fast-recovery match, the external high-pass capacitor, range and noise; decode log 189-191). 0.39.0 (3 Nov): STRAP BATTERY block from event 63 (capacity, currents, temperatures). 0.13.0 (26 Oct): everything the strap sends while it is simply worn, on one page. Research only.

import android.app.Activity;
import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.database.Cursor;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import static com.noop.mgecg.HealthViews.*;

/**
 * "Strap data": every field the strap sends in its per-second record (R18) while worn, with the newest second decoded in full, the last 24 hours
 * summarised, the live heart-rate frames, the record types stored, and the strap events (wrist on and off, charging, taps) with the ECG end-of-reading
 * events decoded. Each row says which strap bytes it comes from. Values whose meaning is not decoded are shown raw and marked as such.
 * The row builders are pure, so they are tested off the phone. Not a medical record.
 */
final class StrapData {
    private StrapData() {}

    /** {group, label, value, note}. */
    static String[] row(String g, String l, String v, String n) { return new String[] {g, l, v, n == null ? "" : n}; }

    /** 0.117.0 (F4): rows Simple mode leaves out: the record layouts in the log (R16 to R21, Labels rec.*) and the live raw 500 Hz test (commands 126 / 127). Pure. */
    static boolean simpleHides(String[] x) { return x != null && x.length > 1 && ("RECORD TYPES IN THE LOG".equals(x[0]) || "Live raw 500 Hz test".equals(x[1])); }

    /** 0.117.0 (F4): a group heading in Simple mode, in plain words (Labels.TABLE: "STRAP BATTERY (EVENT 63)" -> "STRAP BATTERY"); unknown headings unchanged. Pure. */
    static String simpleHead(String g) { return g == null ? "" : Labels.plain(g); }

    /** 0.117.0 (F4): a note in Simple mode without its leading strap byte offsets ("bytes 75-76: LED current step" -> "LED current step"; a note that is only offsets -> "").
     *  The offset clause ends at the first ',' ':' or ';' outside brackets. Notes that do not start with "byte" are unchanged. Pure. */
    static String simpleNote(String n) {
        if (n == null) return "";
        String t = n.trim();
        if (!(t.startsWith("byte ") || t.startsWith("bytes ") || t.startsWith("Byte ") || t.startsWith("Bytes "))) return n;
        int depth = 0, cut = -1;
        for (int i = 0; i < t.length(); i++) { char c = t.charAt(i); if (c == '(') depth++; else if (c == ')') depth = Math.max(0, depth - 1); else if (depth == 0 && (c == ',' || c == ':' || c == ';')) { cut = i; break; } }
        if (cut < 0) return "";
        String rest = t.substring(cut + 1).trim();
        return rest.isEmpty() ? "" : Character.toUpperCase(rest.charAt(0)) + rest.substring(1);
    }

    static String state(int s) { return s == 0 ? "awake" : s == 1 ? "still" : s == 2 ? "sleep" : "up"; }

    static String clock(long sec) { return new SimpleDateFormat("EEE d MMM HH:mm:ss", Locale.UK).format(new Date(sec * 1000L)); }

    /** 0.74.0: the last Device Information strings, kept for the Strap data page (no serial is stored). */
    static void noteDeviceInfo(Context a, String label, String text) {
        if (label == null || text == null) return;
        String key = "Firmware Revision".equals(label) ? "fw" : "Hardware Revision".equals(label) ? "board" : "Model Number".equals(label) ? "model" : "Manufacturer Name".equals(label) ? "manuf" : null;
        if (key == null) return;
        a.getSharedPreferences("device_info", Context.MODE_PRIVATE).edit().putString(key, text.trim()).putLong("at_ms", System.currentTimeMillis()).apply();
    }

    /** 0.74.0: Firmware, Board and Model rows from the stored Device Information strings, inserted at position at. */
    static void addDeviceRows(Context a, List<String[]> st, int at) {
        try {
            android.content.SharedPreferences p = a.getSharedPreferences("device_info", Context.MODE_PRIVATE);
            long ms = p.getLong("at_ms", 0L);
            if (ms <= 0) { st.add(Math.min(at, st.size()), row("STATUS", "Firmware", "not read yet", "Read from the strap's Device Information service each time the link is made; nothing stored yet.")); return; }
            String when = ageText(Math.max(0L, (System.currentTimeMillis() - ms) / 1000L)) + " ago";
            String fw = p.getString("fw", ""), bd = p.getString("board", ""), md = p.getString("model", ""), mf = p.getString("manuf", "");
            st.add(Math.min(at, st.size()), row("STATUS", "Firmware", fw.length() == 0 ? "?" : fw, "Device Information string 2A26. Read " + when + ". Builds before 0.74.0 printed this one as \"Hardware Revision\" (the two labels were swapped)."));
            st.add(Math.min(at + 1, st.size()), row("STATUS", "Board", bd.length() == 0 ? "?" : bd, "Device Information string 2A27. Read " + when + "."));
            st.add(Math.min(at + 2, st.size()), row("STATUS", "Model", ((mf.length() == 0 ? "" : mf + " ") + md).trim(), "Manufacturer and model strings of the Device Information service."));
        } catch (Throwable ignored) { }
    }

    static String ageText(long sec) {
        if (sec < 0) sec = 0;
        if (sec < 90) return sec + " s";
        if (sec < 5400) return Math.round(sec / 60.0) + " min";
        return String.format(Locale.UK, "%.1f h", sec / 3600.0);
    }

    /**
     * 0.20.0: the strap's battery from its condition reports (event 29), newest first as {ts, id, name, decoded}. Returns for example "88 %, about 7 days left at the last day's rate",
     * "96 %, charging" or "88 %" while there is too little history. The rate uses the non-charging reports of the last 24 hours (since the last charge if there was one) and needs
     * at least 6 hours and a fall of at least 1 point. Pure.
     */
    // was: static String batteryText(List<String[]> ev, long nowSec) {      // 0.147.0 BAT63 (was)
    static String batteryText(List<String[]> ev, long nowSec, int charging) {      // 0.147.0 BAT63: charging 1 / 0 / -1 (chargingFlag) for the battery-pack words
        // was: java.util.regex.Pattern pb = java.util.regex.Pattern.compile("battery ([0-9.]+) %"), pc = java.util.regex.Pattern.compile("charging (\\d)");      // 0.147.0 BAT63 (was)
        java.util.regex.Pattern pb = java.util.regex.Pattern.compile("battery ([0-9.]+) %"), pc = java.util.regex.Pattern.compile("(?:charging|pack on) (\\d)");      // 0.147.0 BAT63: byte 9 is the battery pack (stored text before 0.147.0 says charging, from 0.147.0 pack on): both read
        List<double[]> pts = new ArrayList<>();                      // {ts, percent, charging}, oldest first
        for (int i = ev.size() - 1; i >= 0; i--) {
            String[] r = ev.get(i);
            if (!"29".equals(r[1]) || r[3] == null) continue;
            java.util.regex.Matcher m = pb.matcher(r[3]), c = pc.matcher(r[3]);
            if (!m.find()) continue;
            pts.add(new double[] { Double.parseDouble(r[0]), Double.parseDouble(m.group(1)), c.find() ? Double.parseDouble(c.group(1)) : 0 });
        }
        if (pts.isEmpty()) return null;
        double[] last = pts.get(pts.size() - 1);
        String now = Math.round(last[1]) + " %";
        // was: if (last[2] == 1) return now + ", charging";      // 0.147.0 BAT63 (was)
        if (last[2] == 1) return now + packWord(charging);      // 0.147.0 BAT63: byte 9 = the battery pack is on (BATTERY E3 / E29, OBSERVED); charging only from event 110 byte 2 / event 117
        int from = 0;
        for (int i = 0; i < pts.size(); i++) { if (pts.get(i)[2] == 1 || pts.get(i)[0] < nowSec - 86400L) from = i + 1; }
        if (from >= pts.size() - 1) return now;
        double[] first = pts.get(from);
        double hours = (last[0] - first[0]) / 3600.0, fall = first[1] - last[1];
        if (hours < 6.0 || fall < 1.0) return now;
        double perHour = fall / hours;
        double days = last[1] / perHour / 24.0;
        return now + String.format(java.util.Locale.UK, ", about %.0f days left at the last day's rate (%.2f %% an hour)", days, perHour);
    }

    /** 0.21.0: "57 absences over 2 min, longest 5.8 h, total 10.9 h; 83 short drops" for the last 24 hours, by event id. Reads the database: call off the main thread. */
    static String rangeLine(Context a) {
        try {
            long nowS = System.currentTimeMillis() / 1000L;
            List<long[]> evs = new ArrayList<>();
            List<String[]> raw = StrapEvents.byIds(a, nowS - 86400L, 3000, 11, 12);
            for (int i = raw.size() - 1; i >= 0; i--) { String[] r = raw.get(i); evs.add(new long[] { Integer.parseInt(r[1]), Long.parseLong(r[0]) }); }
            long[] rs = rangeSummary(evs);
            return rs[0] + " absences over 2 min" + (rs[0] > 0 ? ", longest " + ageText(rs[2]) + ", total " + ageText(rs[3]) : "") + "; " + rs[1] + " short drops";
        } catch (Throwable t) { return ""; }
    }

    /** 0.21.0: the strap battery line (see batteryText), by event id. Reads the database: call off the main thread. */
    static String batteryLine(Context a) {
        // was: try { return batteryText(StrapEvents.byIds(a, System.currentTimeMillis() / 1000L - 3 * 86400L, 600, 29), System.currentTimeMillis() / 1000L); } catch (Throwable t) { return null; }      // 0.147.0 BAT63 (was)
        try { return batteryText(StrapEvents.byIds(a, System.currentTimeMillis() / 1000L - 3 * 86400L, 600, 29), System.currentTimeMillis() / 1000L, chargingNow(a)); } catch (Throwable t) { return null; }      // 0.147.0 BAT63: charging from events 110 / 117
    }

    /** 0.21.0: the logger's own counters in one line, from preferences (cheap, main thread is fine). */
    static String loggerLine(Context a) {
        try {
            android.content.SharedPreferences ld = a.getSharedPreferences("linkdiag", Context.MODE_PRIVATE);
            long nx = ld.getLong("alarm_next_ms", 0L);
            return "alarm every 15 min" + (nx > 0 ? ", next " + new java.text.SimpleDateFormat("HH:mm", Locale.UK).format(new Date(nx)) : "") + "; app swiped away " + ld.getInt("n_task_removed", 0) + " times; ran " + ld.getInt("n_alarm", 0)
                    + " alarm checks; restarted by the alarm " + ld.getInt("n_alarm_restart", 0) + " times; restarted by Android " + ld.getInt("n_svc_restart", 0) + " times";
        } catch (Throwable t) { return ""; }
    }

    /**
     * 0.19.3: how much of the last 24 hours the strap was out of reach, from its own "Bluetooth down" (12) and "Bluetooth up" (11) events, oldest first as {id, strapTime}.
     * Gaps of 2 minutes or more count as absences, shorter ones as drops. Returns {absences, drops, longestSec, totalSec}. Pure.
     */
    static long[] rangeSummary(java.util.List<long[]> ev) {
        long down = -1, longest = 0, total = 0; int away = 0, drops = 0;
        for (long[] e : ev) {
            if (e[0] == 12) down = e[1];
            else if (e[0] == 11 && down >= 0) {
                long d = e[1] - down; down = -1;
                if (d < 0) continue;
                if (d >= 120) { away++; total += d; if (d > longest) longest = d; } else drops++;
            }
        }
        return new long[] { away, drops, longest, total };
    }

    /** One line on what happened at each open and swipe-away (counts kept in preferences). Pure. */
    static String diagText(int kept, int rebuilt, int fresh, int swipeKeep, long lastMs, String lastKind) {
        String last = lastMs <= 0L ? "" : ". Last open: " + ("kept".equals(lastKind) ? "kept the link" : "rebuilt".equals(lastKind) ? "rebuilt the link" : "fresh start") + " at " + new SimpleDateFormat("d MMM HH:mm", Locale.UK).format(new Date(lastMs));
        return "Closed screens that kept the link " + swipeKeep + "; opens that kept it " + kept + ", rebuilt it " + rebuilt + ", fresh start " + fresh + last;
    }

    /** Is the all-day log running, and how fresh is the newest second? Pure. */
    static List<String[]> statusRows(boolean loggerOn, long newestTs, long nowSec) { return statusRows(loggerOn, newestTs, nowSec, false); }

    static List<String[]> statusRows(boolean loggerOn, long newestTs, long nowSec, boolean linkGood) {
        List<String[]> r = new ArrayList<>();
        String G = "STATUS";
        r.add(row(G, "Day logger", loggerOn ? "on" : "OFF", loggerOn ? null : "nothing is recorded; switch it on from the Today screen"));
        if (newestTs <= 0) { r.add(row(G, "Newest record", "none", null)); return r; }
        long age = nowSec - newestTs;
        String note = null;
        if (!loggerOn) { if (age > 600) note = "the logger was off, so the strap's history has not been pulled"; }
        else if (linkGood) { if (age > 75 * 60) note = "connected, but no history pulled for over an hour"; else if (age > 600) note = "stored seconds arrive with each history pull, about every 30 minutes; the link itself is live"; }
        else if (age > 600) note = "no new data: strap off the wrist or on the charger, flat, or Bluetooth off";
        r.add(row(G, "Newest record", ageText(age) + " ago", note));
        return r;
    }

    // ------------------------------------------------------------------ 0.108.0: strap storage from the data-range answer
    /**
     * The STORAGE block. d = the newest GET_DATA_RANGE answer (null = none found); bl = the pointers MainActivity keeps in prefs "backlog" as {write, read, ring, behind, at_ms}
     * (null = none). Pure.
     */
    static List<String[]> storageRows(DataRange.Info d, long[] bl, long nowMs) {
        List<String[]> r = new ArrayList<>();
        String G = "STORAGE";
        Locale L = Locale.UK;
        long nowS = nowMs / 1000L;
        String never = "The app asks the strap (command 34, GET_DATA_RANGE) at each history pull; this page only reads what was answered and never asks.";
        if (d == null) {
            if (bl != null && bl.length >= 5 && bl[2] > 0) {
                r.add(row(G, "Not yet pulled", String.format(L, "%,d pages at the start of the last pull (%.2f %% of the ring)", bl[3], 100.0 * bl[3] / bl[2]), "the backlog when the last pull began (the range is asked before the data): write pointer " + bl[0] + " minus read pointer " + bl[1] + ", with the wrap of the " + String.format(L, "%,d", bl[2]) + "-page ring; flash pages, not records"));
                r.add(row(G, "Oldest and newest record", "not read yet", "The record times of the answer are not kept by the app yet and the answer line was not found in the newest app logs."));
                r.add(row(G, "Answer received", bl[4] > 0 ? clock(bl[4] / 1000L) : "?", (bl[4] > 0 ? ageText(nowS - bl[4] / 1000L) + " ago. " : "") + never));
            } else {
                r.add(row(G, "Strap storage", "not read yet", "No answer to the data-range request is kept yet. " + never));
            }
            return r;
        }
        long ansS = d.answeredMs / 1000L;
        r.add(row(G, "Oldest record on the strap", d.firstUnix > 0 ? clock(d.firstUnix) : "none", "bytes 46-49 of the answer (u32 unix, strap time): the first stored record"));
        r.add(row(G, "Newest record on the strap", d.newestUnix > 0 ? clock(d.newestUnix) : "none", "bytes 70-73 (u32 unix, strap time; sub-second at 74-75)" + (ansS > 0 && d.newestUnix > 0 ? "; " + ageText(ansS - d.newestUnix) + " before the answer" : "")));
        if (d.firstUnix > 0 && d.newestUnix > d.firstUnix) r.add(row(G, "Span held", String.format(L, "%.1f days", (d.newestUnix - d.firstUnix) / 86400.0), "newest minus oldest record time"));
        r.add(row(G, "Not yet pulled", String.format(L, "%,d pages at the start of the last pull (%.2f %% of the ring)", d.behind, 100.0 * d.behind / d.ring), "the backlog when the last pull began (the range is asked before the data): write pointer (bytes 22-25) " + d.write + " minus read pointer (bytes 26-29) " + d.read + ", with the wrap; flash pages, not records"));
        if (d.readPtrUnix > 0) r.add(row(G, "Time at the read pointer", clock(d.readPtrUnix), "bytes 54-57" + (d.readPtr2Unix == d.readPtrUnix ? " (= 62-65)" : ", 62-65 = " + clock(d.readPtr2Unix)) + "; INFERRED: the oldest record not yet pulled"));
        r.add(row(G, "Flash ring", String.format(L, "%,d pages", d.ring), "bytes 34-37; bytes 30-33 = " + d.cycle + " (ring-cycle value)"));
        // was: if (d.raw != null && d.raw.length == 84) {      // 0.147.0 SDROWS (was)
        if (d.raw != null && d.raw.length == 84) { r.addAll(drRows(d));      // 0.147.0 SDROWS: bytes 38-45 decoded (LIVEAPP 3), 14-17 the oldest page (EVENTS 4)      // 0.147.0 SDROWS
            StringBuilder u = new StringBuilder("byte 13 = ").append(d.b13).append("; 38-45 =");
            for (int i = 38; i <= 45; i++) u.append(' ').append(String.format(Locale.UK, "%02X", d.raw[i] & 0xff));
            // was: r.add(row(G, "Undecoded bytes", u.toString(), "shown raw; meaning open"));      // 0.147.0 SDROWS (was)
            r.add(row(G, "Byte 13 and bytes 38-45 (raw)", u.toString(), "shown raw; byte 13 open; 38-45 decoded above"));      // 0.147.0 SDROWS: SDROWS (S23): 38-45 are no longer undecoded
        }
        r.add(row(G, "Answer received", ansS > 0 ? clock(ansS) : "?", (ansS > 0 ? ageText(nowS - ansS) + " ago, " : "")
                + ("log".equals(d.source) ? "found in the app log (the newest answer line). " : "kept by the app. ") + never));
        if (bl != null && bl.length >= 5 && bl[2] > 0 && bl[4] > d.answeredMs + 60000L)
            r.add(row(G, "Newer pointers", String.format(L, "%,d pages at the start of that pull", bl[3]), "kept by the app at " + clock(bl[4] / 1000L) + " (write " + bl[0] + ", read " + bl[1] + "); the record times of that answer were not found"));
        return r;
    }

    // 0.147.0 SDROWS begin
    /** 0.147.0 (AUDIT-DECODE S23; LIVEAPP 3, EVENTS 4): the decoded words of the data-range answer: bytes 42-45 = 15 x (ring - pages not yet pulled) exactly (4,226 / 4,226 answers), so the room
     *  left; bytes 38-41 = the records not yet sent (exact in 348 / 366: 'probably'); bytes 14-17 = the oldest page pointer (above the write pointer after the ring wrapped; the console's
     *  FLASH INIT 'Oldest'). Pure. */
    static List<String[]> drRows(DataRange.Info d) {
        List<String[]> r = new ArrayList<>();
        if (d == null || d.raw == null || d.raw.length != 84) return r;
        Locale L = Locale.UK; String G = "STORAGE";
        long room = DataRange.u32(d.raw, 42), unsent = DataRange.u32(d.raw, 38);
        boolean exact = room == 15L * (d.ring - d.behind);
        r.add(row(G, "Room left", String.format(L, "%,d pages (%.1f %% of the ring)", room / 15L, d.ring > 0 ? 100.0 * (room / 15L) / d.ring : 0.0), "bytes 42-45 / 15: 15 x (ring - pages not yet pulled), exact in every held answer (4,226 / 4,226)" + (exact ? "" : "; this answer does not fit it (" + room + ")")));
        r.add(row(G, "Records not yet sent", String.format(L, "%,d", unsent), "bytes 38-41: probably the count of records not yet sent (exact in 348 of 366 held answers)"));
        r.add(row(G, "Oldest page pointer", String.format(L, "%,d", d.writePrev), "bytes 14-17: the oldest stored page (it sits above the write pointer once the ring has wrapped; the strap console calls it Oldest); bytes 18-21 = " + d.readPrev + " (usually the read / trim pointer)"));
        return r;
    }
    /** 0.147.0 (S14 decode, S8 body; KALMAN 1-2 / 6, VERIFY 6 OBSERVED): R18 float 113-116 is ln P of the heart-rate tracker. */
    static final String F113_LABEL = "Heart-rate tracker uncertainty (ln P)";
    static final String F113_NOTE = "bytes 113 to 116 (float): the log of the heart-rate tracker's uncertainty; -5.287 at rest is its fixed point (firmware 50.40, straps A and C) and it rises while it predicts without beats or the wrist moves. "
            + "On strap B (firmware 50.35) the floor is -4.614 and it stays there when the lock is lost, so there it does not show a lost lock";
    /** 0.147.0 (S15; DecodeCheck r18_b33_fit exact on 6.9 M seconds, HRCROSS 6): byte 33. */
    static final String B33_NOTE = "byte 33: bits 4-6 = pulse signal level (0 clean; 32, 96, 112 increasingly poor); bit 3 = the fit check's flag 2 (byte 81 bits 2-3 = 2, exact); "
            + "bit 7 marks a doubtful beat interval (INFERRED: its beats match the ECG in only 25-38 %, at most 4 % truly early); bit 0 = beat-interval irregularity (INFERRED); bits 1-2 never set";
    /** 0.147.0 (S16; KALMAN 3 OBSERVED): byte 32 bit 7 is set only in still seconds (about 5 % of them); the tracker never makes a full update in a second with it set. */
    static final String B32_NOTE = "byte 32 bit 7: set only in still seconds (about 5 % of them, never with the wrist moving); the heart-rate tracker skips its full update in those seconds; meaning open";
    // 0.147.0 SDROWS end
    // ------------------------------------------------------------------ the newest second, every field
    static List<String[]> nowRows(byte[] f) {
        List<String[]> r = new ArrayList<>();
        if (f == null || !R18Codec.isR18(f)) return r;
        Locale L = Locale.UK;
        int n = Math.min(R18Codec.u8(f, 23), 4);
        StringBuilder rr = new StringBuilder();
        for (int k = 0; k < n; k++) { if (k > 0) rr.append(", "); rr.append(Math.round(R18Codec.rr(f, k))); }
        String H = "HEART";
        r.add(row(H, "Heart rate", R18Codec.hr(f) + " bpm", "byte 22; checked against a chest strap: median difference 0 bpm"));
        r.add(row(H, "Second heart-rate estimate", R18Codec.u8(f, 37) + " bpm", "byte 37"));
        r.add(row(H, "Beat intervals this second", n == 0 ? "none" : rr + " ms", "bytes 23 to 31; read as milliseconds; optical, so HRV from them reads high"));
        r.add(row(H, "Optical quality", R18Codec.u8(f, 40) + " of 255", "byte 40"));
        // was: r.add(row(H, "Pulse strength index", (byte) R18Codec.u8(f, 108) + " / " + (byte) R18Codec.u8(f, 109), "bytes 108 and 109 (int8): the log pulse power of the green slots B / A (SL12); -128 means the pulse lock is lost"));      // 0.122.0 (B122-N2)      // 0.144.0 TEXTS (was)
        r.add(row(H, "Pulse strength index", (byte) R18Codec.u8(f, 108) + " / " + (byte) R18Codec.u8(f, 109), "bytes 108 and 109 (int8): the log pulse power of the green slots B / A (SL12), relative to the light level (perfusion-like, about 1 count per dB); -128 means the pulse lock is lost"));      // 0.122.0 (B122-N2)      // 0.144.0 TEXTS
        // was: r.add(row(H, "Detector level", String.valueOf(R18Codec.u16(f, 106)), "bytes 106 and 107"));      // 0.144.0 TEXTS (was)
        r.add(row(H, "Green light, slot B / A", String.format(L, "%.1f / %.1f uA", R18Codec.u8(f, 106) / 8.0, R18Codec.u8(f, 107) / 8.0), "bytes 106 and 107: each 8 x the green photocurrent of slot B / slot A (uA); held from the previous second while the pulse lock is lost (108 / 109 = -128)"));      // 0.144.0 TEXTS
        r.add(row(H, "Lock-loss value", String.valueOf(R18Codec.u8(f, 105)), "byte 105; non-zero almost only when the pulse lock is lost; meaning of the number open"));
        {   int w1 = R18Codec.u8(f, 75) | (R18Codec.u8(f, 76) << 8), led = (w1 >> 8) & 15, sat = (w1 >> 12) & 15;      // 0.27.1: gain word 1 (OpenStrap layout, checked on 438,764 s)
            // was: String ledTxt = led == 12 ? "green paused" : led == 8 ? "17.5 mA" : led == 9 ? "22.0 mA" : led == 10 ? "27.5 mA" : led == 11 ? "33.5 mA" : "step " + led;      // 0.147.0 SDROWS (was)
            String ledTxt = led == 12 ? "green paused" : AfeApply.ledCurrent(led) > 0 ? String.format(L, "%.1f mA", AfeApply.ledCurrent(led) / 100.0) : "step " + led;      // 0.147.0 SDROWS: SDROWS (C6): steps 5-11 in mA by AfeApply.LED_STEP_CURRENT (9.0 / 11.5 / 14.0 / 17.5 / 22.0 / 27.5 / 33.5; R20 used = this map in 74,314 healthy records, FAULTRISK): the fault froze at 11.5 and 14.0
            // was: r.add(row(H, "Green LED and offsets", ledTxt + ", offsets " + 8 * ((w1 >> 4) & 3) + " / " + 8 * ((w1 >> 6) & 3) + " uA" + (sat != 0 ? ", SATURATED (flags " + sat + ")" : ""), "bytes 75-76: LED current step, photodiode offset steps (8 uA each), saturation flags"));      // 0.144.0 TEXTS (was)
            r.add(row(H, "Green LED and offsets", ledTxt + ", offsets " + 8 * ((w1 >> 4) & 3) + " / " + 8 * ((w1 >> 6) & 3) + " uA" + (sat != 0 ? ", SATURATED (flags " + sat + ")" : ""), "bytes 75-76: LED current step, photodiode offset steps (8 uA each), saturation flags (requested; the sensor chip may apply other values: see Optical settings applied)"));      // 0.144.0 TEXTS
            int fit = (R18Codec.u8(f, 81) >> 2) & 3;
            r.add(row(H, "Strap fit check", fit == 0 ? "settled" : "flag " + fit, "byte 81 bits 2-3, the strap's passive fit classifier; non-zero with movement and a lost pulse lock"));
            r.add(row(H, "Heart-rate source", (R18Codec.u8(f, 36) & 0x10) != 0 ? "infrared" : "green", "byte 36 bit 4"));
            // was: r.add(row(H, "SpO2 channels", R18Codec.spo2Window(f) ? "measuring (red and infrared on)" : "idle", "gain words 2 and 3; they switch on only in the SpO2 windows (strap sleep state, every 20 min; the marker values change with the strap's gain)"));      // 0.144.0 TEXTS (was)
            r.add(row(H, "SpO2 channels", R18Codec.spo2Window(f) ? "measuring (red and infrared on)" : "idle", "gain words 2 and 3; they switch on only in the SpO2 windows (strap sleep state: 19.5 min after it starts, then every 20 min; the marker values change with the strap's gain)"));      // 0.144.0 TEXTS
        }
        // was: r.add(row(H, "Signal-quality value", String.format(L, "%.3f", R18Codec.f32(f, 113)), "bytes 113 to 116 (float); about -5.3 when clean, moves toward -2 with motion"));      // 0.147.0 SDROWS (was)
        r.add(row(H, F113_LABEL, String.format(L, "%.3f", R18Codec.f32(f, 113)), F113_NOTE));      // 0.147.0 SDROWS: SDROWS (S14 decode / S8 body): f113 = ln P of the heart-rate tracker (KALMAN 1-2, VERIFY 6), not a signal-quality value
        r.add(row(H, "Pulse-search counter", String.valueOf(R18Codec.u8(f, 36) & 15), "byte 36 low nibble: steps about every 5 s while the pulse is not locked, almost never when it is (INFERRED)"));
        // was: r.add(row(H, "Cardiac flags", String.valueOf(R18Codec.u8(f, 33)), "byte 33: bits 4-6 = pulse signal level (0 clean; 32, 96, 112 increasingly poor), bit 7 an independent flag, bit 0 = beat-interval irregularity (INFERRED), bits 1-3 never set"));      // 0.147.0 SDROWS (was)
        r.add(row(H, "Cardiac flags", String.valueOf(R18Codec.u8(f, 33)), B33_NOTE));      // 0.147.0 SDROWS: SDROWS (S15): bit 3 = the fit check's flag 2, exact (DecodeCheck r18_b33_fit); bit 7 a doubtful beat interval (INFERRED)
        r.add(row(H, "Heart-rate quality flags", String.valueOf(R18Codec.u8(f, 36)), "byte 36: bit 7 is set in almost every second (OpenStrap: the two heart-rate estimates agree), bit 4 = infrared source (never set in 88,209 s); other bits open"));
        String M = "MOTION";
        double gx = R18Codec.f32(f, 45), gy = R18Codec.f32(f, 49), gz = R18Codec.f32(f, 53);
        r.add(row(M, "Largest acceleration step", String.format(L, "%.4f g", R18Codec.f32(f, 41)), "bytes 41 to 44: the largest change of the acceleration magnitude between two samples of the 100 Hz motion record in this second (exact against the raw record); about 0.002 at rest, 0.3 jogging"));
        r.add(row(M, "Gravity direction", String.format(L, "x %.3f  y %.3f  z %.3f", gx, gy, gz) + String.format(L, "  (%.3f g)", Math.sqrt(gx * gx + gy * gy + gz * gz)), "bytes 45 to 56: the mean of the 100 raw accelerometer samples of the second / 4,096 counts per g; which way the strap's axes point"));
        r.add(row(M, "Step counter", String.valueOf(R18Codec.steps(f)), "bytes 57 and 58; running total"));
        r.add(row(M, "Step interval (about x 5 ms)", String.valueOf(R18Codec.u16(f, 59)), "byte 59"));
        int act = R18Codec.u8(f, 63);
        r.add(row(M, "Activity class", R18Codec.activityName(act), "byte 63; none, walk or run (walk against run not yet separated)"));
        // was: r.add(row(M, "Stillness flag", (R18Codec.u8(f, 32) & 0x80) != 0 ? "still" : "moving or unset", "byte 32 bit 7; a candidate, not proven"));      // 0.147.0 SDROWS (was)
        r.add(row(M, "Byte 32 bit 7", (R18Codec.u8(f, 32) & 0x80) != 0 ? "set" : "clear", B32_NOTE));      // 0.147.0 SDROWS: SDROWS (S16): set only in still seconds but in only 3-6 % of them, so 'moving or unset' was wrong for ~95 % of still seconds; the tracker skips its full update then (KALMAN 3)
        String T = "TEMPERATURE";
        r.add(row(T, "Skin", R18Codec.skinOk(f) ? String.format(L, "%.2f \u00b0C", R18Codec.skinC(f)) : "not available", "bytes 73 and 74"));
        r.add(row(T, "Strap battery cell", String.format(L, "%.1f \u00b0C", R18Codec.i16(f, 69) / 10.0), "bytes 69 and 70"));
        r.add(row(T, EV63_BOARD_LABEL, String.format(L, "%.1f \u00b0C", R18Codec.i16(f, 71) / 10.0), "bytes 71 and 72; the same sensor as the board temperature of event 63 (STRAP BATTERY)"));      // 0.129.0 review: one name for one sensor
        String S = "STATE";
        r.add(row(S, "Sleep state", state(R18Codec.state(f)), "byte 81 bits 4 and 5: awake, still, sleep or up; an envelope, not a stage. Awake and still are the firmware's own wake/still flag (still after motion stays under 1 to 5 parts in 150)"));
        r.add(row(S, "Byte 81 bits 0-1", String.valueOf(R18Codec.u8(f, 81) & 0x03), "a flags snapshot, meaning open; always 0 or 1. Bits 2-3 are the strap fit check (Heart section); bits 4-5 the sleep state"));
        int b82 = R18Codec.u8(f, 82);
        // was: r.add(row(S, "Blood-oxygen byte", b82 == 0 ? "no window" : String.valueOf(b82), "byte 82; a percentage only inside the sleep-only window (about every 20 minutes), other values are status codes"));      // 0.144.0 TEXTS (was)
        r.add(row(S, "Blood-oxygen byte", b82 == 0 ? "no window" : String.valueOf(b82), "byte 82; a percentage only inside the sleep-only window (30 s, 19.5 minutes after the strap's sleep state starts, then every 20 minutes while it stays in sleep; any change of sleep state starts the count again), other values are status codes"));      // 0.144.0 TEXTS
        r.add(row(S, "Optical sampling", (R18Codec.u8(f, 10) & 0x80) != 0 ? "25 Hz" : "50 Hz", "byte 10 bit 7; 50 Hz only while an ECG runs"));
        r.add(row(S, "Battery pack", R18Codec.packAttached(f) ? "attached" : "not attached", "byte 10 bit 1; set in every second of a battery-pack session (25,039 of them, 24 Oct to 12 Nov). Take ECG readings with the pack off"));
        r.add(row(S, "Optical gain word", String.format(Locale.UK, "0x%04X", R18Codec.u16(f, 75)), "bytes 75 and 76, the only live one of three: bits 4-7 photodiode offsets, 8-11 green LED step, 12-15 saturation flags (decoded in the Heart section)"));
        String E = "ECG FRONT END";      // 0.53.9: what is known and what is inferred about the ECG chain (decode log 182-186); not read from this second's record
        r.add(row(E, "Sampling", "500 a second", "register 0x90 = 0x82 (the 6 Nov console dump): ECG on, divide by 64, so a 32,000 Hz clock. Measured, not assumed: the mains line falls at 49.97 Hz at 500 a second (33 clean stretches); at 512 it would be at 48.8 Hz"));
        r.add(row(E, "Gain and reference (measured on held runs)", "120 V/V, 1.0 V", "1 count = 0.06358 \u00b5V = 1.0 V / (2^17 \u00d7 120); full scale \u00b18.33 mV. Measured 5 Dec on held runs: 0.0636 (95 % 0.059-0.066) from the TRI meter run and the strap's own pole; the strap's microvolt stream uses 64/1000 (gain 120); an Apple Watch comparison gives 0.061-0.066. Gain 160 strongly disfavoured; the cell step checks it to ~1 %."));
        r.add(row(E, "Output limit", "+-126,976 counts", "= +-8.07 mV = 62 x 2048, exactly the documented fast-recovery trigger (+-2048 x the six-bit threshold in register 0x92) with code 62; a hard limit (72,547 stored samples sit on it, none beyond). Inferred reading; the strap flags the 250 samples that follow"));
        r.add(row(E, "Level step", "about +3 %", "more counts per volt when a tone peaks above about 58,000 counts (5 Dec tone runs; where it arises is open: 26 Nov bursts went the other way)"));
        r.add(row(E, "Gain registers", "0x91, 0x92", "0x91: polarity bit 7, PGA code bits 6:4 (x1 x2 x4 x8, 7 = x16), INA code bits 1:0 (20, then 30 / 40 / 60 inferred); total = INA x PGA. 0x92: fast-recovery mode bits 7:6, threshold bits 5:0 (n / 64 of full scale). The strap's own bytes are not printed by its console"));
        r.add(row(E, "Counts to volts by total gain", "63.58 nV at 120", "At 1.0 V (inferred), nanovolts a count and full scale: " + AfeDecode.lsbTable(1.0).replace("\n", "; ")));
        r.add(row(E, "High-pass (analog)", "0.40 Hz (measured)", "Observed for this chip: the input is coupled through a capacitor on balls CAPP and CAPN against the chip's internal resistor. Measured on this strap: step decays with no phone in the path 0.382 to 0.416 s (corner 0.38 to 0.42 Hz); tone runs 0.396 s. ADI's own MAX86176 wrist board fits 1 uF with the note '0.5 Hz', so the strap fits about 1 uF (inferred). The live filtered stream (R17) is firmware: R16 delayed 0.264 s through a second-order Butterworth high-pass at 0.500 Hz with a small droop (-1.7 % at 10 Hz); R17 per R16 count is 0.0640, the firmware's scale for gain 120. No digital DC-removal bit is known"));
        r.add(row(E, "Input range and noise", "+-8.07 mV; 0.6 uV rms", "Data sheet cover: DC offset +-1300 mV, AC range above 90 mV p-p; noise 0.6 uV rms over 0.05 to 40 Hz at an unstated gain (9.4 counts here). No 0.5 to 40 Hz figure is published. With a finger on the strap shows 24 to 26 uV between beats (body or electrode); the no-finger floor is not measured"));
        String R = "THIS RECORD";
        r.add(row(R, "Strap time", clock(R18Codec.ts(f)), "bytes 15 to 18"));
        r.add(row(R, "Record counter", String.valueOf(R18Codec.u32(f, 11)), "bytes 11 to 14; +1 per second"));
        return r;
    }

    // ------------------------------------------------------------------ the last 24 hours
    static List<String[]> dayRows(List<byte[]> recs, long nowSec) {
        List<String[]> r = new ArrayList<>();
        String G = "LAST 24 HOURS";
        int n = recs.size();
        if (n == 0) { r.add(row(G, "Records", "none yet", null)); return r; }
        Locale L = Locale.UK;
        long first = R18Codec.ts(recs.get(0)), last = R18Codec.ts(recs.get(n - 1));
        long span = Math.max(1L, Math.min(86400L, nowSec - first));
        r.add(row(G, "Seconds recorded", n + " of " + span, String.format(L, "%.1f %% covered", 100.0 * n / span)));
        double hs = 0; int hmin = 999, hmax = 0, hn = 0, withRr = 0, rrN = 0, lockLost = 0, optSum = 0, still = 0, walk = 0, run = 0, spo2Win = 0;
        int[] st = new int[4];
        double[] skin = new double[n]; int sk = 0;
        double cmin = 99, cmax = -99, amin = 99, amax = -99;
        long stepsGained = 0; int prevSteps = -1;
        for (byte[] f : recs) {
            int hr = R18Codec.hr(f);
            if (hr > 0) { hs += hr; hn++; hmin = Math.min(hmin, hr); hmax = Math.max(hmax, hr); }
            int c = Math.min(R18Codec.u8(f, 23), 4);
            if (c > 0) { withRr++; rrN += c; }
            if ((byte) R18Codec.u8(f, 108) == -128) lockLost++;
            optSum += R18Codec.u8(f, 40);
            if ((R18Codec.u8(f, 32) & 0x80) != 0) still++;
            int a = R18Codec.u8(f, 63);
            if (a == 1) walk++; else if (a == 2) run++;
            st[R18Codec.state(f)]++;
            if (R18Codec.skinOk(f)) skin[sk++] = R18Codec.skinC(f);
            double cc = R18Codec.i16(f, 69) / 10.0, aa = R18Codec.i16(f, 71) / 10.0;
            cmin = Math.min(cmin, cc); cmax = Math.max(cmax, cc); amin = Math.min(amin, aa); amax = Math.max(amax, aa);
            int s = R18Codec.steps(f);
            if (prevSteps >= 0 && s >= prevSteps && s - prevSteps < 500) stepsGained += s - prevSteps;
            prevSteps = s;
            if (R18Codec.spo2Window(f) && R18Codec.u8(f, 82) > 0 && R18Codec.u8(f, 82) <= 100) spo2Win++;
        }
        r.add(row(G, "Heart rate", hn == 0 ? "\u2014" : String.format(L, "%d to %d, average %.0f bpm", hmin, hmax, hs / hn), "byte 22"));
        r.add(row(G, "Beat intervals", rrN + " in " + withRr + " seconds", String.format(L, "%.0f %% of seconds carry at least one", 100.0 * withRr / n)));
        r.add(row(G, "Pulse lock lost", String.format(L, "%.0f %% of seconds", 100.0 * lockLost / n), "pulse strength index at its floor (-128)"));
        r.add(row(G, "Optical quality", String.format(L, "average %.0f of 255", optSum / (double) n), null));
        if (sk > 0) {
            double[] s2 = Arrays.copyOf(skin, sk); Arrays.sort(s2);
            r.add(row(G, "Skin temperature", String.format(L, "%.1f to %.1f, median %.2f \u00b0C", s2[0], s2[sk - 1], s2[sk / 2]), "bytes 73 and 74"));
        }
        r.add(row(G, "Strap cell and inside temperature", String.format(L, "%.1f to %.1f and %.1f to %.1f \u00b0C", cmin, cmax, amin, amax), "bytes 69 to 72"));
        r.add(row(G, "Steps counted", String.valueOf(stepsGained), "byte 57 and 58, sum of rises"));
        r.add(row(G, "Walking and running", (walk / 60) + " min and " + (run / 60) + " min", "activity class, byte 63"));
        r.add(row(G, "Strap sleep state", String.format(L, "awake %s, still %s, sleep %s, up %s", hm(st[0]), hm(st[1]), hm(st[2]), hm(st[3])), "byte 81 bits 4 and 5"));
        r.add(row(G, "Blood-oxygen windows", String.valueOf(spo2Win / 30), "seconds with a value in the sleep-only window, divided by 30"));
        r.add(row(G, "Newest record", clock(last), null));
        return r;
    }

    private static String hm(int seconds) { int m = seconds / 60; return (m / 60) + "h " + String.format(Locale.UK, "%02d", m % 60) + "m"; }

    // ------------------------------------------------------------------ everything else
    static List<String[]> liveRows() {
        List<String[]> r = new ArrayList<>();
        String G = "LIVE FROM THE STRAP";
        LiveHr.Sample s = LiveHr.latest();
        if (s == null) { r.add(row(G, "Real-time heart rate", "no frame yet since the app started", "needs the live stream switched on; the day logger does this")); return r; }
        StringBuilder rr = new StringBuilder();
        for (int i = 0; i < s.rr.length; i++) { if (i > 0) rr.append(", "); rr.append(s.rr[i]); }
        r.add(row(G, "Real-time heart rate", s.hr + " bpm  \u00b7  " + LiveHr.ageText(s), "type-40 frame or the heart-rate characteristic"));
        r.add(row(G, "Beat intervals in that frame", s.rr.length == 0 ? "none" : rr + " ms", "milliseconds"));
        return r;
    }

    static List<String[]> typeRows(Context c) {
        List<String[]> r = new ArrayList<>();
        String G = "RECORD TYPES IN THE LOG";
        try {
            Cursor q = DayLog.db(c).rawQuery("SELECT (SELECT COUNT(*) FROM r18), (SELECT MIN(ts) FROM r18), (SELECT MAX(ts) FROM r18)", null);
            if (q.moveToFirst()) r.add(row(G, "Per-second records (layout 18)", q.getLong(0) + " seconds", q.getLong(0) > 0 ? "from " + clock(q.getLong(1)) : null));
            q.close();
            q = DayLog.db(c).rawQuery("SELECT ver, COUNT(*) FROM other_rec GROUP BY ver ORDER BY ver", null);
            while (q.moveToNext()) {
                int v = q.getInt(0);
                String what = v == 16 ? "ECG, 500 samples per second" : v == 17 ? "filtered ECG (R17), 100 a second" : v == 20 ? "raw optical, 50 Hz" : v == 21 ? "raw motion, 100 Hz" : v == 26 ? "pulse packets" : v == 22 ? "layout 22, not decoded" : "other";
                r.add(row(G, "Layout " + v, q.getLong(1) + " seconds", what));
            }
            q.close();
            long[] pw = DayLog.r26Count(c);      // 0.119.0 (SL13): the pulse-wave snapshots now kept in table r26 (30 days); this runs on the "strapdata" thread
            // was: r.add(row(G, "Pulse-wave snapshots", PulseWave.countLine(pw[0], pw[1], null), "layout 26: the strap's 25 Hz green pulse wave, 18 to 40 s a snapshot, " + pw[2] + " seconds kept (30 days)"));      // 0.144.0 TEXTS (was)
            r.add(row(G, "Pulse-wave snapshots", PulseWave.countLine(pw[0], pw[1], null), "layout 26: the strap's 25 Hz green pulse wave, 40 s a snapshot, every 20 min (15 after a forced one), started up to 80 s early at a still moment; " + pw[2] + " seconds kept (30 days)"));      // 0.144.0 TEXTS
        } catch (Throwable ignored) { }
        return r;
    }

    /**
     * 0.39.0: event 63 (extended battery) body, layout checked on 11 MG and 221 WHOOP 5 events (decode log 102.4): 00 | average current s16 (0.01 mA) |
     * present current s16 (0.01 mA) | board temperature s16 (0.1 C, = R18 bytes 71-72) | cell temperature s16 (0.1 C, = R18 bytes 69-70) | remaining u16.
     * remaining = 21.93-21.95 x the event 3 battery level % in 11 of 11 (unit INFERRED 0.1 mAh, so about 220 mAh at 100 %). Pure.
     * 0.113.0: that factor does not hold (5 Dec: 1346 against 68.7 % = 19.59), so the page shows remaining / battery % of the newest condition report
     * (event 29) when one is given ([pct] > 0, at strap time [pctTs]), and no level line otherwise.
     * 0.129.0: the two temperatures follow R18 (StrapEvents.ev63CellC / ev63BoardC; INFERRED post hoc, D3 T2): 'Cell temperature' = body 7-8, 'Board temperature
     * (near skin)' = body 5-6. Before, the cell was read from 5-6 and 7-8 was called ambient. Values and the stored event text are unchanged.
     * 0.147.0 (M1-M3, s145.4 / VERIFY 2 OBSERVED): bytes 1-2 are the current NOW (instant) and 3-4 the same current smoothed over about 16 s (the names above are the old,      // 0.147.0 BAT63
     * reversed reading); remaining = floor(battery % x 10 x K / 1000) on every held event, K = the full capacity in 0.1 mAh (A 1960, B / C 1970): a fixed factor per strap.      // 0.147.0 BAT63
     */
    static final String EV63_CELL_LABEL = "Cell temperature", EV63_BOARD_LABEL = "Board temperature (near skin)";      // 0.129.0

    static List<String[]> battery63Rows(byte[] in, long ts, long nowSec) { return battery63Rows(in, ts, nowSec, Double.NaN, 0L); }
    // 0.147.0 BAT63 begin
    /** 0.147.0 (M1, s145.4 OBSERVED): bytes 1-2 = the current now (instant), 3-4 = the same current smoothed over about 16 s. */
    static final String CUR_NOW_LABEL = "Current now", CUR_SMOOTH_LABEL = "Current, smoothed (about 16 s)";
    /** 0.147.0 (M3, VERIFY 2 / BATTERY OBSERVED): remaining (bytes 9-10) = floor(battery % x 10 x K / 1000) on every held event, K = the full capacity in 0.1 mAh. */
    static final String REM_NOTE = "bytes 9-10, 0.1 mAh: worked out by the strap from its battery % (battery % x full capacity, rounded down), not measured separately";
    /** 0.147.0 (M3): the usual K of this copy (strap A 1960, B and C 1970: VERIFY 2 / D1 on the 19 Dec exports). */
    static int defaultK() { return BuildConfig.COPY_B || BuildConfig.COPY_C ? 1970 : 1960; }
    static List<String[]> battery63Rows(byte[] in, long ts, long nowSec, double pct, long pctTs) { return battery63Rows(in, ts, nowSec, pct, pctTs, 0); }
    /** 0.147.0: this strap's learnt K (DecodeCheck D1, prefs decode_check, key per strap), 0 when not learnt yet. */
    static int learntK(Context a) {
        try { String k = DecodeCheck.k63Key(StrapLock.serial(a, MainActivity.RESEARCH_STRAP_SERIAL)); return DecodeCheck.K63.decode(a.getSharedPreferences(MainActivity.DECODE_PREFS147, Context.MODE_PRIVATE).getString(k, "")).k; }
        catch (Throwable t) { return 0; }
    }
    /** 0.147.0 (S6 body, S13 decode): the battery-pack words of the battery line: byte 9 says the pack is on; charging = 1 / 0 from event 110 byte 2 or event 117, -1 unknown. Pure. */
    static String packWord(int charging) { return charging == 1 ? ", charging on the battery pack" : charging == 0 ? ", on the battery pack, not charging" : ", on the battery pack"; }
    /** 0.147.0: as batteryText(ev, nowSec) with the charging state (1 / 0 / -1). Pure. */
    static String batteryText(List<String[]> ev, long nowSec) { return batteryText(ev, nowSec, -1); }
    /** 0.147.0 (BATTERY E110 / E117, OBSERVED): is the strap charging now? The newer of event 110 (byte 2 = charging, exact 1,013 / 1,013 on A) and event 117 (state 2 / 3 = constant
     *  current / voltage = charging, 0 / 4 = off or done): 1 / 0, or -1 when neither is held or the newer one is over 30 min old. Pure. */
    static int chargingFlag(byte[] in110, long ts110, byte[] in117, long ts117, long nowSec) {
        boolean h110 = in110 != null && in110.length >= 3, h117 = in117 != null && in117.length >= 2;
        if (h110 && (!h117 || ts110 >= ts117)) return nowSec - ts110 > 1800L ? -1 : (in110[2] & 0xFF) == 1 ? 1 : 0;
        if (h117) { int s = in117[1] & 0xFF; return nowSec - ts117 > 1800L ? -1 : s == 2 || s == 3 ? 1 : 0; }
        return -1;
    }
    static int chargingNow(Context a) {
        try { StrapEvents.Raw e110 = StrapEvents.newest(a, 110), e117 = StrapEvents.newest(a, 117); return chargingFlag(e110 == null ? null : e110.in, e110 == null ? 0L : e110.ts, e117 == null ? null : e117.in, e117 == null ? 0L : e117.ts, System.currentTimeMillis() / 1000L); }
        catch (Throwable t) { return -1; }
    }
    /** 0.147.0 (M2): the STATUS line of the newest event 63, rebuilt from its stored inner bytes (StrapEvents.ev63Text), so a row stored before 0.147.0 is not shown with the old
     *  'average ... now' words; the stored line (fallback) when the bytes cannot be read. */
    static String ev63Status(Context a, String stored) {
        try { StrapEvents.Raw r = StrapEvents.newest(a, 63); if (r != null && r.in.length >= 11) return new SimpleDateFormat("EEE d MMM HH:mm", Locale.UK).format(new Date(r.ts * 1000L)) + "  " + StrapEvents.ev63Text(r.in); }
        catch (Throwable ignored) { }
        return stored;
    }
    /** 0.147.0 (S13, C1): the STATUS line of the newest event 3 from its stored bytes: level, mV, the battery pack, and the strap's own time left / time to full. */
    static String ev3Status(Context a, String stored) {
        try { StrapEvents.Raw r = StrapEvents.newest(a, 3); if (r != null && r.in.length >= 10) return new SimpleDateFormat("EEE d MMM HH:mm", Locale.UK).format(new Date(r.ts * 1000L)) + "  " + ev3Text(r.in); }
        catch (Throwable ignored) { }
        return stored;
    }
    /** 0.147.0 (S13, C1; BATTERY E3 OBSERVED): event 3 in words: level (u32 @1 / 10), mV (u32 @5), byte 9 = the battery pack on; the strap's own time left T = b13 x 1440 + b12 x 60 + b11 min
     *  (= floor(level x 10 x T100 / 1000) on every held event; it re-learns T100 in steps) and time to full F = b16 x 60 + b15 min (a linear estimate it keeps at every level). Pure. */
    static String ev3Text(byte[] in) {
        if (in == null || in.length < 10) return "";
        StringBuilder s = new StringBuilder(String.format(Locale.UK, "battery %.1f %%, %d mV, %s", StrapEvents.u32(in, 1) / 10.0, StrapEvents.u32(in, 5), (in[9] & 0xFF) == 1 ? "on the battery pack" : "battery pack off"));
        if (in.length >= 14) { int t = (in[13] & 0xFF) * 1440 + (in[12] & 0xFF) * 60 + (in[11] & 0xFF); if (t > 0) s.append("; the strap's own estimate: ").append(dhm(t)).append(" left"); }
        if (in.length >= 17) { int f = (in[16] & 0xFF) * 60 + (in[15] & 0xFF); if (f > 0) s.append((in[9] & 0xFF) == 1 ? ", " + dhm(f) + " to full" : ", a charge to full would take about " + dhm(f)); }
        return s.toString();
    }
    /** 0.147.0: minutes as '4 d 22 h 27 min' / '50 min'. Pure. */
    static String dhm(int min) { int d = min / 1440, h = (min % 1440) / 60, m = min % 60; return (d > 0 ? d + " d " : "") + (d > 0 || h > 0 ? h + " h " : "") + m + " min"; }
    // 0.147.0 BAT63 end

    // was: static List<String[]> battery63Rows(byte[] in, long ts, long nowSec, double pct, long pctTs) {      // 0.147.0 BAT63 (was)
    static List<String[]> battery63Rows(byte[] in, long ts, long nowSec, double pct, long pctTs, int k) {      // 0.147.0 BAT63: k = this strap's learnt K (0 = not learnt: the copy's usual K)
        List<String[]> r = new ArrayList<>();
        String G = "STRAP BATTERY (EVENT 63)";
        if (in == null || in.length < 11) { r.add(row(G, "Extended battery", "none stored yet", "kept from 0.39.0 on; the strap sends event 63 now and then while connected")); return r; }
        int rem = StrapEvents.u16(in, 9);
        int kk = k >= DecodeCheck.K63_MIN && k <= DecodeCheck.K63_MAX ? k : defaultK();      // 0.147.0 BAT63: K for the remaining-capacity notes
        double avg = (short) StrapEvents.u16(in, 1) / 100.0, now = (short) StrapEvents.u16(in, 3) / 100.0;
        double cell = StrapEvents.ev63CellC(in), board = StrapEvents.ev63BoardC(in);      // 0.129.0: cell = body 7-8, board = body 5-6 (as R18 69-70 / 71-72)
        r.add(row(G, "Received", clock(ts), ageText(Math.max(0, nowSec - ts)) + " ago"));
        // was: r.add(row(G, "Remaining capacity", String.format(Locale.UK, "%d (about %.1f mAh)", rem, rem / 10.0), "bytes 9-10; unit INFERRED 0.1 mAh"));      // 0.147.0 BAT63 (was)
        r.add(row(G, "Remaining capacity", String.format(Locale.UK, "%d (about %.1f mAh)", rem, rem / 10.0), REM_NOTE + String.format(Locale.UK, " (this strap: K %d, full capacity %.1f mAh%s)", kk, kk / 10.0, kk == k && k > 0 ? ", learnt by the decode check" : ", the usual value for this copy")));      // 0.147.0 BAT63: unit 0.1 mAh OBSERVED: = battery % x full capacity, not measured separately (M3) (FINAL KWORD: a K outside 1900-2030 falls back to the usual value and says so)
        // was: if (pct > 0) r.add(row(G, "Remaining / battery %", String.format(Locale.UK, "%.1f", rem / pct), String.format(Locale.UK, "remaining %d / battery %.1f %% of the newest condition report", rem, pct)      // 0.147.0 BAT63 (was)
        if (pct > 0) r.add(row(G, "Remaining / battery %", String.format(Locale.UK, "%.2f", rem / pct), String.format(Locale.UK, "remaining %d / battery %.1f %% of the newest condition report", rem, pct)      // 0.147.0 BAT63: two decimals: K / 100 = 19.60 (A) or 19.70 (B, C), rounded down
                // was: + (pctTs > 0 ? " (" + clock(pctTs) + ")" : "") + "; not a fixed factor: 21.93 to 21.95 against the event 3 level in 11 events on 3 Nov"));      // 0.147.0 BAT63 (was)
                + (pctTs > 0 ? " (" + clock(pctTs) + ")" : "") + String.format(Locale.UK, "; a fixed factor per strap: full capacity / 100 = %.2f for K %d (floor(battery %% x 10 x K / 1000) in every held event 63: A 1960 in 524 / 524, B and C 1970 in 93 / 93 and 85 / 85)", kk / 100.0, kk)));      // 0.147.0 BAT63: the 21.93-21.95 text (3 Nov) is superseded (VERIFY 2, OBSERVED)
        // was: r.add(row(G, "Average current", String.format(Locale.UK, "%+.2f mA", avg), "bytes 1-2, 0.01 mA; negative = draining, positive = charging"));      // 0.147.0 BAT63 (was)
        r.add(row(G, CUR_NOW_LABEL, String.format(Locale.UK, "%+.2f mA", avg), "bytes 1-2, 0.01 mA: the current at that moment (it dips when the charger pauses); negative = draining, positive = charging"));      // 0.147.0 BAT63: bytes 1-2 = the INSTANT current (s145.4, OBSERVED); avg keeps its old name
        // was: r.add(row(G, "Present current", String.format(Locale.UK, "%+.2f mA", now), "bytes 3-4, 0.01 mA"));      // 0.147.0 BAT63 (was)
        r.add(row(G, CUR_SMOOTH_LABEL, String.format(Locale.UK, "%+.2f mA", now), "bytes 3-4, 0.01 mA: the same current smoothed over about 16 s"));      // 0.147.0 BAT63: bytes 3-4 = the smoothed current (EMA, about 16 s; s145.4, OBSERVED)
        r.add(row(G, EV63_CELL_LABEL, String.format(Locale.UK, "%.1f C", cell), "bytes 7-8, 0.1 C; the battery cell (inferred); equals 'Strap battery cell' of the per-second record (bytes 69-70)"));
        r.add(row(G, EV63_BOARD_LABEL, String.format(Locale.UK, "%.1f C", board), "bytes 5-6, 0.1 C; a sensor on the board near the skin and the charge input (inferred); equals the per-second record's 'Board temperature (near skin)' (bytes 71-72); 0.9-2.2 C below R18 skin on the MG"));
        return r;
    }

    // 0.147.0 EV112 begin
    /** 0.147.0 (AUDIT-DECODE C2; EVENTS 3 OBSERVED, checked against the strap console's health register dump at both boots): event 112 (sent at boot) inner 20 B = 01 | u16 SoH x10 |
     *  u16 full capacity 0.1 mAh | u16 cycles x10 | u16 max / min cell mV | i16 max / min temperature x10 | i16 max / min current 0.01 mA | 00. k = the learnt K of event 63 (0 none). Pure. */
    static List<String[]> ev112Rows(byte[] in, long ts, long nowSec, int k) {
        List<String[]> r = new ArrayList<>();
        if (in == null || in.length < 19 || (in[0] & 0xFF) != 1) return r;
        String G = "STRAP BATTERY (EVENT 63)"; Locale L = Locale.UK; int cap = StrapEvents.u16(in, 3);
        String when = "event 112, sent at the strap's boot: " + clock(ts) + " (" + ageText(Math.max(0L, nowSec - ts)) + " ago)";
        r.add(row(G, "Battery health", String.format(L, "%.1f %%", StrapEvents.u16(in, 1) / 10.0), when + "; the fuel gauge's state of health"));
        r.add(row(G, "Full capacity", String.format(L, "%.1f mAh", cap / 10.0), "bytes 3-4, 0.1 mAh" + (k > 0 ? (k == cap ? "; the same as event 63's K (" + k + ")" : "; event 63's K is " + k) : "")));
        r.add(row(G, "Charge cycles", String.format(L, "%.1f", StrapEvents.u16(in, 5) / 10.0), "bytes 5-6 / 10"));
        r.add(row(G, "Cell voltage seen", String.format(L, "%.3f to %.3f V", StrapEvents.u16(in, 9) / 1000.0, StrapEvents.u16(in, 7) / 1000.0), "bytes 9-10 lowest, 7-8 highest (mV)"));
        r.add(row(G, "Cell temperature seen", String.format(L, "%.1f to %.1f C", (short) StrapEvents.u16(in, 13) / 10.0, (short) StrapEvents.u16(in, 11) / 10.0), "bytes 13-14 lowest, 11-12 highest (0.1 C)"));
        r.add(row(G, "Current seen", String.format(L, "%+.2f to %+.2f mA", (short) StrapEvents.u16(in, 17) / 100.0, (short) StrapEvents.u16(in, 15) / 100.0), "bytes 17-18 lowest, 15-16 highest (0.01 mA; + = charging)"));
        return r;
    }
    // 0.147.0 EV112 end
    // 0.147.0 EVTXT begin
    /** 0.147.0 (AUDIT-DECODE S10; ECGX 1 / 4, ECGH10 2 OBSERVED): what events 118 / 119 hold. Both describe the strap's FIRST 30-s window (they differ from the verdict when its count restarted). */
    static final String EV118_NOTE = "window = b3, seconds of the strap's first 30-s window done; progress b2 = floor(100 x b3 / 30) (255 = failed); the last byte 2 complete / 0 stopped / 3 failed; "
            + "B = the first beat of the window (8-ms grid); C / D / E = smallest / largest / typical (median) beat size (E 32768 on a stopped reading and 32767 on a failed one are placeholders, not microvolts); A and n2 open";
    static final String EV119_NOTE = "the strap's own beat counts and quality mix (q0-q3) for its first 30-s window, counted from its first lead-on run of 100 samples + 250-290 samples";
    // 0.147.0 EVTXT end
    static List<String[]> eventRows(Context c, long nowSec) {
        List<String[]> r = new ArrayList<>();
        StrapEvents.Raw e63 = StrapEvents.newest(c, 63);                  // 0.39.0
        List<String[]> ev = StrapEvents.recent(c, nowSec - 86400L, 5000);
        double pct = Double.NaN; long pctTs = 0L;                         // 0.113.0: the newest condition report's battery %, for remaining / battery %
        java.util.regex.Pattern pb = java.util.regex.Pattern.compile("battery ([0-9.]+) %");
        for (String[] e : ev) {
            if (!"29".equals(e[1]) || e[3] == null) continue;
            java.util.regex.Matcher m = pb.matcher(e[3]);
            if (m.find()) { try { pct = Double.parseDouble(m.group(1)); pctTs = Long.parseLong(e[0]); } catch (Throwable ignored) { } break; }
        }
        // was: r.addAll(battery63Rows(e63 == null ? null : e63.in, e63 == null ? 0 : e63.ts, nowSec, pct, pctTs));      // 0.147.0 BAT63 (was)
        r.addAll(battery63Rows(e63 == null ? null : e63.in, e63 == null ? 0 : e63.ts, nowSec, pct, pctTs, learntK(c))); try { StrapEvents.Raw e112 = StrapEvents.newest(c, 112); if (e112 != null) r.addAll(ev112Rows(e112.in, e112.ts, nowSec, learntK(c))); } catch (Throwable ignored) { }      // 0.147.0 BAT63: with the learnt K; EV112 (COULD C2): the battery health the strap sends at boot
        String G = "STRAP EVENTS";
        if (ev.isEmpty()) { r.add(row(G, "Events in the last 24 hours", "none stored yet", "kept from this version on; the strap sends them while the app is connected")); return r; }
        int[] ids = {9, 10, 7, 8, 14, 60, 11, 12, 113, 114};
        for (int id : ids) {
            int cnt = 0; long newest = 0;
            for (String[] e : ev) if (Integer.parseInt(e[1]) == id) { cnt++; if (newest == 0) newest = Long.parseLong(e[0]); }
            if (cnt > 0) r.add(row(G, StrapEvents.name(id), cnt + " in 24 h", "latest " + clock(newest)));
        }
        int shown = 0;
        for (String[] e : ev) {
            int id = Integer.parseInt(e[1]);
            if (id != 118 && id != 119) continue;
            // was: r.add(row("ECG END-OF-READING EVENTS", StrapEvents.name(id) + "  " + clock(Long.parseLong(e[0])), e[3], id == 119 ? "the strap's own beat count and quality mix for its 30 s window" : "A to E and n2 are only partly decoded"));      // 0.147.0 EVTXT (was)
            r.add(row("ECG END-OF-READING EVENTS", StrapEvents.name(id) + "  " + clock(Long.parseLong(e[0])), e[3], id == 119 ? EV119_NOTE : EV118_NOTE));      // 0.147.0 EVTXT: EVTXT (S10): the settled 118 / 119 fields (ECGX OBSERVED)
            if (++shown >= 6) break;
        }
        return r;
    }

    static String asText(List<String[]> rows) {
        StringBuilder b = new StringBuilder("MG strap data, ").append(clock(System.currentTimeMillis() / 1000L)).append('\n');
        String g = "";
        for (String[] x : rows) {
            if (!x[0].equals(g)) { g = x[0]; b.append('\n').append(g).append('\n'); }
            b.append("  ").append(x[1]).append(": ").append(x[2]);
            if (!x[3].isEmpty()) b.append("  [").append(x[3]).append(']');
            b.append('\n');
        }
        return b.toString();
    }

    // ------------------------------------------------------------------ screen
    static void show(final Activity a) {
        final Dialog dlg = new Dialog(a, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        int pad = Math.round(dp(a, 16));
        root.setPadding(pad, Math.round(dp(a, 30)), pad, Math.round(dp(a, 14)));
        LinearLayout top = new LinearLayout(a);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(HeartGraph.label(a, "Strap data", 22, INK, 300));
        top.addView(new View(a), new LinearLayout.LayoutParams(0, 1, 1f));
        final TextView copy = HeartGraph.pill(a, "Copy", 0x1AFFFFFF, INK); copy.setMinHeight(Math.round(dp(a, 48))); HealthActivity.asButton(copy);
        top.addView(copy);
        TextView close = HeartGraph.pill(a, "Close", 0x1AFFFFFF, INK); close.setMinHeight(Math.round(dp(a, 48))); HealthActivity.asButton(close);
        close.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { dlg.dismiss(); } });
        LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(-2, -2);
        cl.leftMargin = Math.round(dp(a, 8));
        top.addView(close, cl);
        root.addView(top);
        root.addView(HeartGraph.label(a, "Everything the strap sends while it is worn. Nothing here needs an ECG reading.", 12, MUT, 400), HeartGraph.lp(a, -1, -2, 6));
        LinearLayout actions = new LinearLayout(a);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        TextView lfBtn = HeartGraph.pill(a, "Live frames", 0x1A2EE6A8, 0xFF2EE6A8); lfBtn.setMinHeight(Math.round(dp(a, 48))); HealthActivity.asButton(lfBtn);
        lfBtn.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { a.startActivity(new android.content.Intent(a, LiveFramesActivity.class)); } });
        actions.addView(lfBtn);
        TextView pnBtn = HeartGraph.pill(a, "Pull now", 0x1AFFFFFF, INK); pnBtn.setMinHeight(Math.round(dp(a, 48))); HealthActivity.asButton(pnBtn);
        pnBtn.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) {
            if (!MainActivity.linkRunning()) MainActivity.startLinkHost(a);
            MainActivity.requestPull();
            android.widget.Toast.makeText(a, "Pull requested", android.widget.Toast.LENGTH_SHORT).show();
        } });
        LinearLayout.LayoutParams pl2 = new LinearLayout.LayoutParams(-2, -2);
        pl2.leftMargin = Math.round(dp(a, 8));
        actions.addView(pnBtn, pl2);
        root.addView(actions, HeartGraph.lp(a, -2, -2, 8));
        final LinearLayout body = new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        body.addView(HeartGraph.label(a, "Reading the log\u2026", 14, MUT, 400));
        ScrollView sv = new ScrollView(a);
        sv.addView(body);
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
        dlg.setContentView(root);
        dlg.getWindow().setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT);
        dlg.show();
        new Thread(new Runnable() {
            @Override public void run() {
                final List<String[]> rows = new ArrayList<>();
                try {
                    long now = System.currentTimeMillis() / 1000L;
                    Cursor q = DayLog.db(a).rawQuery("SELECT rec FROM r18 WHERE ts >= ? ORDER BY ts", new String[] {String.valueOf(now - 86400L)});
                    List<byte[]> recs = new ArrayList<>();
                    while (q.moveToNext()) recs.add(q.getBlob(0));
                    q.close();
                    if (recs.isEmpty()) {
                        q = DayLog.db(a).rawQuery("SELECT rec FROM r18 ORDER BY ts DESC LIMIT 1", null);
                        if (q.moveToFirst()) recs.add(q.getBlob(0));
                        q.close();
                    }
                    long newest = 0L;
                    Cursor nq = DayLog.db(a).rawQuery("SELECT MAX(ts) FROM r18", null);
                    try { if (nq.moveToFirst()) newest = nq.getLong(0); } finally { nq.close(); }
                    LinkState.Info li = MainActivity.linkState(a);
                    List<String[]> st = statusRows(DayLog.enabled(a), newest, now, li.level == LinkState.GOOD);
                    st.add(Math.min(1, st.size()), row("STATUS", "Strap link", li.title, li.detail));
                    st.add(Math.min(2, st.size()), row("STATUS", "Logger service", DayLogService.alive ? "running" : (DayLog.enabled(a) ? "NOT running" : "off"),
                            "The foreground service (the \"MG day logger\" notification) is what stops Android ending the app when you swipe it away. After an app update or a restart it must be started again; the app now does that when it opens."));
                    st.add(Math.min(3, st.size()), row("STATUS", "Daily backup", Backup.shortStatus(a), Backup.statusText(a)));
                    try { String[] ch = ChargeLog.summary(a); st.add(Math.min(4, st.size()), row("STATUS", "Charging", ch[0], ch[1])); } catch (Throwable ignored) { }      // 0.38.0: charge sessions from events 7, 8 and 117
                    {   // 0.19.3: out of range summary from the strap's own connection events
                        long nowS = System.currentTimeMillis() / 1000L;
                        java.util.List<long[]> evs = new java.util.ArrayList<>();
                        java.util.List<String[]> raw = StrapEvents.byIds(a, nowS - 86400L, 3000, 11, 12);          // 0.20.1: by id; a limit on all events cut the night off
                        for (int i = raw.size() - 1; i >= 0; i--) { String[] r = raw.get(i); int id = Integer.parseInt(r[1]); if (id == 11 || id == 12) evs.add(new long[] { id, Long.parseLong(r[0]) }); }
                        long[] rs = rangeSummary(evs);
                        st.add(Math.min(3, st.size()), row("STATUS", "Out of range (24 h)", rs[0] + " absences over 2 min" + (rs[0] > 0 ? ", longest " + ageText(rs[2]) + ", total " + ageText(rs[3]) : "") + "; " + rs[1] + " short drops",
                                "From the strap's own Bluetooth up and down events in the last 24 hours. While the phone is out of reach the strap keeps everything (about three weeks of storage) and the logger pulls it by itself when the strap is back in range. The events of an absence arrive with the first pull after you are back."));
                    }
                    String btv = "?";
                    try { android.bluetooth.BluetoothAdapter ad = android.bluetooth.BluetoothAdapter.getDefaultAdapter(); if (ad != null) btv = ad.isEnabled() ? "ON" : "switch OFF (BLE-only or off)"; } catch (Throwable ignored) { }
                    android.content.SharedPreferences ck = a.getSharedPreferences("clockchk", Context.MODE_PRIVATE);
                    st.add(Math.min(3, st.size()), row("STATUS", "Phone Bluetooth", btv, "The official WHOOP app runs ECG only on a fully ready link (connected, bonded, hello exchanged, clock set). The live raw stream also works with the Bluetooth switch off (BLE-only): the readings of 28 and 29 Oct ran that way."));
                    addDeviceRows(a, st, 4);      // 0.74.0
                    if (ck.getLong("at_ms", 0L) > 0) st.add(Math.min(4, st.size()), row("STATUS", "Strap clock", String.format(java.util.Locale.UK, "%+.2f s against the phone", ck.getFloat("diff_s", 0f)), "Measured after the last clock set (includes the Bluetooth delay of some tens of milliseconds). Before the sub-second set it was about -0.4 to -1.1 s."));
                    // 0.19.0: logger health: why the app process ended, crashes, swipes, the 15 minute alarm, battery and overlay settings
                    android.content.SharedPreferences ld = a.getSharedPreferences("linkdiag", Context.MODE_PRIVATE);
                    String pe = ProcExit.stored(a);
                    String[] pel = pe.isEmpty() ? new String[0] : pe.split("\n");
                    String anr = "";      // 0.113.0: saved ANR traces and main-thread stalls (AnrTrace), after the exit lines
                    try {
                        List<String> al = AnrTrace.summaryLines(a);
                        if (al != null && !al.isEmpty()) { StringBuilder ab = new StringBuilder("\nSaved ANR traces and main-thread stalls:"); for (String s : al) ab.append('\n').append(s); anr = ab.toString(); }
                    } catch (Throwable ignored) { }
                    st.add(Math.min(5, st.size()), row("STATUS", "App process deaths", pel.length == 0 ? (android.os.Build.VERSION.SDK_INT < 30 ? "not available below Android 11" : "none recorded yet") : "last " + pel.length + " shown, newest " + pel[0].substring(0, Math.min(pel[0].length(), 60)),
                            (pel.length == 0 ? "Android keeps the reason each time it ends this app (system exit history, read at every start and by the 15 minute alarm). A line looks like: when, REASON, importance when it ended, process." : pe) + anr));
                    String cr = CrashLog.last(a);
                    st.add(Math.min(6, st.size()), row("STATUS", "Last app crash", cr.isEmpty() ? "none recorded" : cr.substring(0, Math.min(cr.length(), 60)), cr.isEmpty() ? "An uncaught exception would be stored here with its stack." : cr));
                    long trm = ld.getLong("task_removed_ms", 0L), alm = ld.getLong("alarm_ms", 0L);
                    java.text.SimpleDateFormat hf = new java.text.SimpleDateFormat("EEE d MMM HH:mm", java.util.Locale.UK);
                    st.add(Math.min(7, st.size()), row("STATUS", "Logger survival", "swiped away " + ld.getInt("n_task_removed", 0) + "x, alarm ran " + ld.getInt("n_alarm", 0) + "x, restarted by alarm " + ld.getInt("n_alarm_restart", 0) + "x",
                            "Battery optimisation: " + (KeepAlive.batteryExempt(a) ? "exempt (good)" : "NOT exempt (Android may end the app)") + ". Display over other apps: " + (android.os.Build.VERSION.SDK_INT < 23 || android.provider.Settings.canDrawOverlays(a) ? "allowed" : "not allowed")
                                    + ". Last swipe away: " + (trm > 0 ? hf.format(new java.util.Date(trm)) : "never counted") + ". Next alarm due: " + (ld.getLong("alarm_next_ms", 0L) > 0 ? hf.format(new java.util.Date(ld.getLong("alarm_next_ms", 0L))) + (System.currentTimeMillis() > ld.getLong("alarm_next_ms", 0L) + 300000L ? " (OVERDUE by " + ageText((System.currentTimeMillis() - ld.getLong("alarm_next_ms", 0L)) / 1000L) + ")" : "") : "unknown")
                                    + ". Last alarm: " + (alm > 0 ? hf.format(new java.util.Date(alm)) + (ld.getBoolean("alarm_alive", true) ? " (service was running)" : " (service was NOT running, the alarm started it)") : "not yet")
                                    + ". Restarts of the service by Android itself: see Link owner starts."));
                    {
                        // was: String bt = batteryText(StrapEvents.byIds(a, now - 3 * 86400L, 600, 29), now);      // 0.147.0 BAT63 (was)
                        String bt = batteryText(StrapEvents.byIds(a, now - 3 * 86400L, 600, 29), now, chargingNow(a));      // 0.147.0 BAT63: charging from events 110 / 117
                        if (bt != null) st.add(Math.min(5, st.size()), row("STATUS", "Strap battery", bt, "From the strap's own condition report, every 10 minutes. The rate is the fall over the last 24 hours without charging; it includes ECG readings and the live stream."));
                    }
                    android.content.SharedPreferences bl = a.getSharedPreferences("backlog", Context.MODE_PRIVATE);
                    {   String b3 = StrapEvents.lastDec(a, 3), b63 = StrapEvents.lastDec(a, 63);      // 0.27.1
                        // was: if (b3 != null) st.add(Math.min(5, st.size()), row("STATUS", "Strap battery detail", b3, "Event 3: level, voltage and charger flag."));      // 0.147.0 BAT63 (was)
                        if (b3 != null) st.add(Math.min(5, st.size()), row("STATUS", "Strap battery detail", ev3Status(a, b3), "Event 3: level, voltage and the battery-pack flag (byte 9: the pack is on, not whether it charges), and the strap's own time left / time to full (bytes 11-13 / 15-16)."));      // 0.147.0 BAT63: built from the stored bytes (old rows said charger), pack wording, strap time left
                        // was: if (b63 != null) st.add(Math.min(6, st.size()), row("STATUS", "Strap battery current", b63, "Event 63: average and present current (negative on the wrist, about +137 mA on the charger), the two temperatures (first the board near the skin, then the battery cell), remaining capacity."));      // 0.129.0: the order named as stored (board 5-6, cell 7-8)      // 0.147.0 BAT63 (was)
                        if (b63 != null) st.add(Math.min(6, st.size()), row("STATUS", "Strap battery current", ev63Status(a, b63), "Event 63: the current now and the same current smoothed over about 16 s (negative on the wrist, about +137 mA on the charger), the two temperatures (first the board near the skin, then the battery cell), remaining capacity (battery % x full capacity). Built from the stored bytes, so rows stored before 0.147.0 read the right way round too."));      // 0.129.0: the order named as stored (board 5-6, cell 7-8)      // 0.147.0 BAT63: the line rebuilt from the stored inner bytes (M1 / M2)
                    }
                    String cond = StrapEvents.lastDec(a, 29);
                    if (bl.getLong("ring", 0L) > 0 || cond != null) {
                        long ring = bl.getLong("ring", 0L), beh = bl.getLong("behind", 0L);
                        st.add(Math.min(4, st.size()), row("STATUS", "Strap storage", ring > 0 ? String.format(java.util.Locale.UK, "%,d pages behind at the start of the last pull (%.2f %%)", beh, 100.0 * beh / ring) : "no pull yet",
                                (ring > 0 ? "Flash ring of " + String.format(java.util.Locale.UK, "%,d", ring) + " pages; read pointer " + bl.getLong("read", 0L) + ", write pointer " + bl.getLong("write", 0L) + ", at the start of the last pull (the range is asked before the data). " : "")
                                        + (cond != null ? "Strap condition report (every 10 minutes): " + cond : "No condition report received yet.")));
                    }
                    android.content.SharedPreferences lrp = a.getSharedPreferences("liveraw", Context.MODE_PRIVATE);
                    if (lrp.getInt("n_ok", 0) + lrp.getInt("n_bad", 0) + lrp.getInt("r126", -1) + lrp.getInt("r127", -1) > -2) {
                        st.add(Math.min(5, st.size()), row("STATUS", "Live raw 500 Hz test", lrp.getInt("n_ok", 0) + " frames ok / " + lrp.getInt("n_bad", 0) + " bad",
                                "Command 126 answered " + (lrp.getInt("r126", -1) < 0 ? "not yet" : String.valueOf(lrp.getInt("r126", -1))) + ", command 127 answered " + (lrp.getInt("r127", -1) < 0 ? "not yet" : String.valueOf(lrp.getInt("r127", -1)))
                                        + " (1 = accepted). Gaps " + lrp.getInt("gaps", 0) + ", missing records " + lrp.getInt("missing", 0) + ". Last frame lag " + String.format(java.util.Locale.UK, "%.1f", lrp.getFloat("lag_s", 0f)) + " s including the clock offset; last record counter " + lrp.getLong("last_ctr", 0L) + ", " + lrp.getInt("last_n", 0) + " samples. Frame census: " + lrp.getString("census", "none yet")));
                    }
                    android.content.SharedPreferences dp = a.getSharedPreferences("linkdiag", Context.MODE_PRIVATE);
                    st.add(Math.min(6, st.size()), row("STATUS", "Swipe-away and reopen", dp.getInt("n_kept", 0) + " kept / " + dp.getInt("n_rebuilt", 0) + " rebuilt / " + dp.getInt("n_fresh", 0) + " fresh",
                            diagText(dp.getInt("n_kept", 0), dp.getInt("n_rebuilt", 0), dp.getInt("n_fresh", 0), dp.getInt("n_swipe_keep", 0), dp.getLong("last_ms", 0L), dp.getString("last_kind", ""))
                            + ". Fresh start after a swipe means Android killed the app process."));
                    st.add(Math.min(7, st.size()), row("STATUS", "Link owner starts",
                            dp.getInt("n_host", 0) + " invisible / " + dp.getInt("n_destroy", 0) + " screens ended / " + dp.getInt("n_svc_restart", 0) + " service restarts",
                            "Invisible = started by the app with no screen. Screens ended counts every time the strap-link screen was destroyed, kept or not. Service restarts = Android brought the logger service back after ending it. Service starts " + dp.getInt("n_svc_start", 0) + "."));
                    try {      // 0.116.0 (N1): sensor chip (AfeHealth) from the console capture of yesterday and today; read only
                        AfeHealth.Result ah = AfeHealth.analyseHex(AfeHealth.readHexFiles(a.getExternalFilesDir(null), 6000000L, AfeHealth.days(System.currentTimeMillis())));
                        String det = ah.state == AfeHealth.State.UNKNOWN ? "No strap console saved yesterday or today: the app keeps it only during an ECG reading and 150 s after it."
                                : (ah.state == AfeHealth.State.AFE_NOT_APPLYING ? ah.banner(ExportMark.copyLetter(a), 0L, null) + " " : "") + ah.readmeLine(null);
                        st.add(Math.min(3, st.size()), row("STATUS", "Sensor chip (AFE)", ah.status(), det));
                        AfeHealthPrefs.save(a, ah);
                    } catch (Throwable t) { st.add(row("STATUS", "Sensor chip (AFE)", "could not be read", UxKit.research(a) ? String.valueOf(t) : "Part of this page did not load; the rest works.")); }
                    try { st.add(Math.min(4, st.size()), row("STATUS", "Optical settings applied", AfeApply.rowValue(), AfeApply.rowNote())); } catch (Throwable ignored) { }      // 0.144.0 AFEAPPLY: the newest analysed reading's check (memory only)
                    rows.addAll(st);
                    try {      // 0.108.0: STORAGE block from the newest GET_DATA_RANGE answer (read only, nothing is sent)
                        android.content.SharedPreferences bp = a.getSharedPreferences("backlog", Context.MODE_PRIVATE);
                        long[] blv = bp.getLong("ring", 0L) > 0 ? new long[] { bp.getLong("write", 0L), bp.getLong("read", 0L), bp.getLong("ring", 0L), bp.getLong("behind", 0L), bp.getLong("at_ms", 0L) } : null;
                        rows.addAll(storageRows(DataRange.newest(a), blv, System.currentTimeMillis()));
                    } catch (Throwable t) { rows.add(row("STORAGE", "Strap storage", "could not be read", UxKit.research(a) ? String.valueOf(t) : "Part of this page did not load; the rest works.")); }
                    if (!recs.isEmpty()) rows.addAll(nowRows(recs.get(recs.size() - 1)));
                    rows.addAll(liveRows());
                    rows.addAll(dayRows(recs, now));
                    rows.addAll(eventRows(a, now));
                    rows.addAll(typeRows(a));
                } catch (Throwable t) { rows.add(row("ERROR", "Could not read the log", UxKit.research(a) ? String.valueOf(t) : "Part of this page did not load; the rest works.", null)); }
                final boolean res = UxKit.research(a);      // 0.117.0 (F4): Simple mode: plain headings, no byte offsets in the notes (Copy keeps everything)
                a.runOnUiThread(new Runnable() {
                    @Override public void run() {
                        body.removeAllViews();
                        String g = "";
                        for (String[] x : rows) {
                            if (!res && simpleHides(x)) continue;
                            if (!x[0].equals(g)) {
                                g = x[0];
                                TextView h = HeartGraph.label(a, res ? g : simpleHead(g), 11, 0xFF6EC3FF, 600);
                                h.setLetterSpacing(0.14f);
                                body.addView(h, HeartGraph.lp(a, -1, -2, 18));
                            }
                            LinearLayout rw = new LinearLayout(a);
                            rw.setOrientation(LinearLayout.VERTICAL);
                            LinearLayout line = new LinearLayout(a);
                            line.setOrientation(LinearLayout.HORIZONTAL);
                            TextView l = HeartGraph.label(a, x[1], 13, INK, 400);
                            TextView v = HeartGraph.label(a, x[2], 13, INK, 600);
                            v.setGravity(Gravity.END);
                            line.addView(l, new LinearLayout.LayoutParams(0, -2, 0.9f));
                            line.addView(v, new LinearLayout.LayoutParams(0, -2, 1.3f));
                            rw.addView(line);
                            String nt = res ? x[3] : simpleNote(x[3]);
                            if (!nt.isEmpty()) rw.addView(HeartGraph.label(a, nt, 10.5f, MUT, 400));
                            body.addView(rw, HeartGraph.lp(a, -1, -2, 9));
                        }
                        copy.setOnClickListener(new View.OnClickListener() {
                            @Override public void onClick(View v) {
                                try {
                                    ClipboardManager cm = (ClipboardManager) a.getSystemService(Context.CLIPBOARD_SERVICE);
                                    cm.setPrimaryClip(ClipData.newPlainText("MG strap data", asText(rows)));
                                    android.widget.Toast.makeText(a, "Copied", android.widget.Toast.LENGTH_SHORT).show();
                                } catch (Throwable ignored) { }
                            }
                        });
                    }
                });
            }
        }, "strapdata").start();
    }
}
