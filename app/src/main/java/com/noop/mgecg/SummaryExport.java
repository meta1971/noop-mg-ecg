package com.noop.mgecg;

// FILE VERSION 0.153.0 (24 Dec 2026): (BODYREC) mg_body_marks_YYYYMMDD.jsonl beside the movement tests (BodyMarks.export, read only).
// FILE VERSION 0.153.0 (24 Dec 2026): (BODYVIEW) mg_body_tests_YYYYMMDD.jsonl after mg_night_chest.csv, one file a day with movement tests (BodyTests.export, read only).
// FILE VERSION 0.151.1 (23 Dec 2026): (DATAFIX) mg_day_load.csv starts at the 04:00 of its first day, so that day is whole; every other table starts at the chosen time as before.
// FILE VERSION 0.151.0 (23 Dec 2026): (LOGTOKEN) STAGER2_FALLBACK and LEAD_H10 are key-line tokens of the export.
// FILE VERSION 0.151.0 (23 Dec 2026): (CHEST) mg_night_chest.csv after mg_feel.csv, when a night with the chest belt has been opened on the Rest page (its small cache files, read only).
// FILE VERSION 0.149.0 (21 Dec 2026): (S) mg_nights.csv: the night loop hands its context to Stager2Night before staging, so a strap-only night is staged by STAGER2 as on the screens (the file's stage columns follow).
// FILE VERSION 0.149.0 (21 Dec 2026): (X) X2a: GATT_DISCONNECTED is a key-line token; X2c (STABLE21 P3): the key lines keep each day's newest 1,200 (at most 15,000) instead of the newest 3,000, and leave out the EVENT lines mg_strap_events.csv already holds; the header says the days cut and the lines left out.
// FILE VERSION 0.148.0 (21 Dec 2026): (E) the summary export adds mg_feel.csv (the morning feel ratings 1-5 of its period: unix_ms, local time, rating), beside mg_nights.csv.
// FILE VERSION 0.148.0 (21 Dec 2026): (G) the key lines also take IRW_CONFIRM. Only the token list: one inserted line.
// FILE VERSION 0.148.0 (21 Dec 2026): (H) the key lines also take R6_EARLY (research line). Only the token list: one inserted line.
// FILE VERSION 0.148.0 (21 Dec 2026): (C) the key lines of the app log also take ECG_STRAP_OVERCOUNT (research line). Only the token list: one inserted line.
// FILE VERSION 0.147.0 (19 Dec 2026): (SXCOLS) mg_v26.csv gains r18_b106 / r18_b107 (bytes 106 and 107 apart: slot B / slot A, 8 x the green photocurrent; AUDIT-DECODE S21); r18_det106 kept as it was. (TOKENS147) MAIN_STALL, STRAP_RESTART and EXPORT_ALL are key-line tokens (AUDIT-STABLE S3).
// FILE VERSION 0.146.1 (19 Dec 2026): (TOKENS) the key lines of the app log also take AFE_WATCH (the sensor-chip watch, A970).
// FILE VERSION 0.146.0 (18 Dec 2026): (UNKFRAME) B2: mg_export_info gets one row a day of unknown strap frames, unknown_frames_<yyyyMMdd>,<count> (the count FrameMonitor keeps, stored by MainActivity in prefs UNKNOWN_PREFS under UNKNOWN_KEY + day; days of the export's raw period; today's live count when higher). Pure helper unknownFrameRows; nothing else changes.
// FILE VERSION 0.146.0 (18 Dec 2026): (TOKENS, B9EXPORT) the key lines of the app log also take TODAY_LOAD_STUCK and the new 0.146.0 lines (CATCH_, SPO2_, PROBE62, UNKNOWN_FRAME, DECODE_, GTEST_, SENDGATE, BATTERY_; a strap battery-level line still is not one); before export_info the research test files of the period are added when present (TestFiles.export: mg_spo2_catch.csv, mg_spo2_calc.csv, mg_probe62.csv, mg_decode_check.csv, mg_tests.csv, test_* / *_score.txt, battery_*.csv). Minutes, rows, columns and the events part unchanged.
// FILE VERSION 0.144.0 (17 Dec 2026): (TEXTS) one comment only: 25 pulse-wave samples a second (the first and 24 differences). No column, header or value changes.
// FILE VERSION 0.142.0 (16 Dec 2026): (AUTOTEST, REBUILDLOG) LOG_TOKENS takes SELFTEST (the SELFTEST, SELFTEST_AUTO and SELFTEST_ROW lines) and NIGHT_REBUILD, so the app_log_key_lines.txt of the next export shows them. Only the token list: no column, no file, no other line changes. The original line is kept as a 'was142' comment (UpdateCheckTest.un142 restores it).
// FILE VERSION 0.140.0 (15 Dec 2026): (1) mg_strap_events.csv holds EVERY strap event id: the log rows no longer leave out 3 (battery), 29 (condition report), 63 (extended battery) and
//   124 (skipEvent keeps nothing out; 0.137.0 stores 3 / 110 / 120 / 124 in daylog.db, but the export read only the log and dropped 3 / 63 there, so the 24h exports of 14 Dec had none);
//   after the log rows come the events of daylog.db table strap_events (same period, by phone store time) that no log row of the export holds (key id + strap time + body, as the
//   table's own key), src 'db', payload rebuilt from the stored body (00, strap time, sub-second 00 00, body length, body; sub_s empty). The table is read as it is: no schema change.
//   export_info gains event_rows_db. (2) mg_r18_minutes.csv gains three columns at the very end (nothing else moves): hr_lead7_mean (mean of the heart rate byte 22 taken 7 s later,
//   i.e. re-timed by the measured 7-s lag), lock_held_s (seconds with byte 108 != -128), cadence_b59 (median of 60 / (byte 59 x 0.00502) over the seconds where the step counter
//   u16 at 57 rose against the record before it, at most 2 s earlier; byte 59 from 1 to 254, 255 = cap left out (review 140 L1); empty when none). Review 140 M6: a db row stored at
//   phone time (strap clock not plausible) carries the strap's own clock from its stored text. (3) The key lines of the app log also take PROCESS_EXIT, LOGGER_HEALTH, LAST_CRASH,
//   LOG_FILE_OPENED, LOGGER_ALARM and CAPTURE_ (why a process ended, written at the next start; the logger alarm's line; the timed raw motion capture), so a silent stretch like B / C on
//   14 Dec 16:34-20:48 shows its cause.
// FILE VERSION 0.129.0 (10 Dec 2026, review fix S 11): run() lets one export run at a time whichever screen starts it (HealthActivity's summary export did not go
//   through ExportJob); a second gets 'An export is already being made'.
// FILE VERSION 0.129.0 (10 Dec 2026): (SAFEKEEP) the raw-heavy parts (history files, app log lines, strap events, Include raw) also read the files the nightly archive packed:
//   those of the period are unpacked, each checked (size and CRC32), into the cache for this run only (SafeKeep.unpackForExport) and removed again at its end; listed()
//   adds them to the folder's files. export_info gains archived_files_read / archived_files_left_out (left out only when there is no room to unpack) ONLY when the
//   period has packed files, so an export without any is byte for byte as before. The nights' H10 files (h10_rr_) are never packed and are read as before.
// FILE VERSION 0.123.0 (8 Dec 2026): (EXPORTFIX) every file is streamed into the export zip and its folder copy (ExportSink; no whole-file texts, no zip in memory);
//   progress 'part k of n' with a percentage (Progress); presets (Options): All data reads the raw-heavy parts (ecg_status, r16 fixture, v26, log lines, strap events) for the
//   last 7 days unless raw is ticked (export_info raw_parts_from_unix, an index note); 'For analysis' = readings, nights, minutes and mg_day_load.csv (DayLoad, same pass as
//   the minutes); nights: a cluster ending before the period is not analysed, and a night's row comes from table export_night while its records, H10 files, phone light,
//   rule and time zone are unchanged (no V3 staging again). The export is listed from its start (ExportCatalog.begin / finish / fail). Files, columns and rows unchanged.
// FILE VERSION 0.123.0 (RINGBUILD, 7 Dec 2026): mg_nights.csv gains three columns at the VERY END (after lowest5_hr_old; nothing else moves): recovery (THE recovery of the night:
//   Recovery v2, or v1 under the Research switch, against the stored nights before it), recovery_rule (v2 / v1), beat_cover_pct (Recovery v2's quality rule). New file mg_day_load.csv
//   in All data: EXPORTFIX's day-load columns (DayLoad, the same pass as the minutes), then the history's (DayLoad.EXT_HEADER: load by hour, active minutes, stress mean, rule versions).
// FILE VERSION 0.123.0 (INT123 merge, 7 Dec 2026): RINGBUILD's columns on EXPORTFIX's streamed export. Both presets: mg_nights.csv + recovery, recovery_rule, beat_cover_pct
//   (Rows.appendColumns after lowest5_hr_old); mg_day_load.csv = DayLoad.exportCsv (EXPORTFIX's columns, then EXT_HEADER), fed in the minutes pass with the nights file's wake
//   times (wakeAndAsleep, as EXPORTFIX's preset); All data now writes it too, after mg_rhythm_screen.csv. A night served by the export_night cache takes its recovery triple
//   from the new column export_night.rec (written with the row; a missing triple or another recovery rule (v1 / v2) = cache miss, the night is worked out again).
// FILE VERSION 0.123.0 (REV123 review, 8 Dec 2026): mg_nights.csv recovery of a stored night = its STORED stat (DayLog.nightStats) against the stored nights before it, as the
//   Recovery ring and Trends read it, worked out at every export (cheap: no night analysed), so a cached row never keeps a score made before an earlier night changed; a night not
//   stored yet (the newest) is keyed by its cluster start (nightStats' key), so it is never in its own baseline. Rows, cache key and columns unchanged.
// FILE VERSION 0.122.0 (7 Dec 2026): (B122-N2) mg_nights.csv: the SpO2 columns are the night's own (Spo2's gated rule over asleep seconds, SleepNight.Night.spo2); lowest5_hr,
//   mean_hr, skin_c and breathing_per_min follow the 0.122.0 vitals (asleep seconds); ONE hidden column at the very end, lowest5_hr_old = the 0.121.0 resting heart rate
//   (export only, for one release; Rows.moveColumnToEnd puts it after the night HRV check's four).
// FILE VERSION 0.121.0 (7 Dec 2026): (SLP60) mg_nights.csv: the p60 rule, as on the screens (HealthModel.stagesForExport with the night): asleep_h, efficiency_pct and the stage
//   minutes are the Rest page's (light + deep + REM = asleep); three columns at the END (read by name, nothing shifts): waso_min (awake after first sleep, wall clock),
//   woke_5min (wakings of 5 min or more), sure_wake_min (frame asleep minutes the stager's sure wake took out; 0 without its trees). Nights outside the window are not staged.
// FILE VERSION 0.120.0 (7 Dec 2026): (SL11c) mg_nights.csv: sleep stager V3 is the main estimate, so its stage columns are V3's (HealthModel.stagesForExport, fed like the
//   Rest page: H10 beats and phone light; a night the screens staged comes from the cache); nights that end before the export window are counted but not staged (their rows
//   were dropped anyway). Columns unchanged; 'solid' bins = V3's 60 % confidence bins.
// FILE VERSION 0.119.0 (6 Dec 2026): (SL13) mg_export_info.csv gains r26_rows and r26_runs, and the export gains mg_pulse_wave.csv: one row per pulse-wave snapshot
//   kept in daylog.db table r26 in the period (PulseWave.csvRow: pulse rate, amplitude, amplitude per mA, level, PI where valid, rise, width, breathing, quality).

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;
import android.os.Build;
import android.provider.MediaStore;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * "Export summary": writes small CSV files into Download/MGsummary so the big raw history files never have to leave the phone.
 * Files: mg_nights.csv and mg_ecg_readings.csv (same columns as the project files of the same name; 0.121.0: mg_nights.csv adds seven at the end, the p60 rule's three then the night HRV check's four; 0.122.0: then lowest5_hr_old, one release), mg_idx_runs.csv (record counter
 * against strap clock), mg_strap_events.csv (strap events and 0x1D timer messages from the app log), mg_v26.csv (one row per optical
 * pulse record), mg_ecg_status.csv (one row per stored-ECG second: status block, lead-off, contact, fast-recovery share, noise proxy),
 * mg_export_info.csv (what was read). The row logic is in the pure nested class {@link Rows} so it can be tested off the phone.
 * RESEARCH ONLY.
 */
final class SummaryExport {
    private SummaryExport() {}

    static final String FOLDER = "MGsummary" + CopyB.SFX;

    static final class Result {
        String note = "";
        final ArrayList<Uri> uris = new ArrayList<>();
    }

    // ------------------------------------------------------------------ pure row logic (no Android types)
    static final class Rows {
        private Rows() {}

        // was: static final String V26_HEADER = "ts,idx,run_number,level_u32,level,first,last,min,max,mean,sd,sum,mean_abs_step,acc_step_g,gain_word,poor_signal,good_pulse,mode10,"      // 0.53.6: named after decode log 169.2 (24 pulse-wave samples a second, 40 s every 20 minutes)      // 0.144.0 TEXTS (was)
        static final String V26_HEADER = "ts,idx,run_number,level_u32,level,first,last,min,max,mean,sd,sum,mean_abs_step,acc_step_g,gain_word,poor_signal,good_pulse,mode10,"      // 0.53.6: named after decode log 169.2 (25 pulse-wave samples a second: the first and 24 differences, 40 s every 20 minutes)      // 0.144.0 TEXTS
                // was: + "r18_hr,r18_det106,r18_psnr108,r18_psnr109";      // 0.147.0 SXCOLS (was)
                + "r18_hr,r18_det106,r18_psnr108,r18_psnr109,r18_b106,r18_b107";      // 0.147.0 SXCOLS: SXCOLS (AUDIT-DECODE S21): bytes 106 and 107 apart (slot B / slot A, each 8 x the green photocurrent, OPTICAL 4); r18_det106 kept as it was (b106 + 256 x b107) for old scripts
        static final String V16_HEADER = "ts,sub_s,idx,b10,quality,b22,result,state,progress,mask,avg_hr,live_hr,hrv,n_leadoff,lead_i,lead_q,"
                + "contact_frac,fastrec_frac,hf_uv";
        static final String EVENT_HEADER = "log_ms,id,name,seq,src,strap_ts,sub_s,phone_minus_strap_s,payload_len,payload_hex";
        static final String IDX_HEADER = "start_ts,end_ts,n,missing_s,idx_first,idx_last,offset_first,offset_min,offset_max,reason,dt_prev_s,offset_step";
        /** 0.122.0: the 0.121.0 resting heart rate (the strap's 1-s heart rate, every in-bed record; SleepNight.Night.hrLow5Old), one release, export only. */
        static final String OLD_RHR_COL = "lowest5_hr_old";

        /** 0.123.0: the recovery columns at the very end of mg_nights.csv. */
        static final String REC_COLS = "recovery,recovery_rule,beat_cover_pct";

        /** 0.123.0: header columns cols (comma-separated, n of them) appended to every row: the value of vals for the row's key column (empty cells when none). csv unchanged without the key. */
        static String appendColumns(String csv, String keyCol, String cols, java.util.Map<String, String> vals) {
            if (csv == null || csv.isEmpty()) return csv;
            String[] lines = csv.split("\n", -1);
            int k = java.util.Arrays.asList(lines[0].split(",", -1)).indexOf(keyCol);
            if (k < 0) return csv;
            int n = cols.split(",", -1).length; StringBuilder empty = new StringBuilder(); for (int i = 1; i < n; i++) empty.append(',');
            StringBuilder b = new StringBuilder(csv.length() + 32 * lines.length);
            for (int i = 0; i < lines.length; i++) {
                if (i > 0) b.append('\n');
                if (lines[i].isEmpty()) continue;
                if (i == 0) { b.append(lines[0]).append(',').append(cols); continue; }
                String[] c = lines[i].split(",", -1); String v = vals == null || k >= c.length ? null : vals.get(c[k]);
                b.append(lines[i]).append(',').append(v == null ? empty.toString() : v);
            }
            return b.toString();
        }

        /** 0.122.0: the column named name moved to the end of every row (nothing else moves); csv unchanged when there is no such column. */
        static String moveColumnToEnd(String csv, String name) {
            if (csv == null || csv.isEmpty()) return csv;
            String[] lines = csv.split("\n", -1);
            int k = java.util.Arrays.asList(lines[0].split(",", -1)).indexOf(name);
            if (k < 0) return csv;
            StringBuilder b = new StringBuilder(csv.length() + 16);
            for (int i = 0; i < lines.length; i++) {
                if (!lines[i].isEmpty()) {
                    String[] p = lines[i].split(",", -1);
                    StringBuilder r = new StringBuilder(lines[i].length());
                    boolean first = true;
                    for (int j = 0; j < p.length; j++) { if (j == k) continue; if (!first) r.append(','); r.append(p[j]); first = false; }
                    r.append(',').append(k < p.length ? p[k] : "");
                    b.append(r);
                }
                if (i < lines.length - 1) b.append('\n');
            }
            return b.toString();
        }
        static final String NIGHTS_HEADER = "night_ending,bed_local,wake_local,bed_unix,wake_unix,asleep_h,in_bed_h,efficiency_pct,lowest5_hr,mean_hr,"
                + "rmssd_optical_ms,skin_c,breathing_per_min,restless_spells,spo2_windows,spo2_median,spo2_min,spo2_max,stage_wake_min,"
                + "stage_light_min,stage_deep_min,stage_rem_min,solid_bins,bins_total,logged_h,source_pull,waso_min,woke_5min,sure_wake_min," + OLD_RHR_COL;      // 0.121.0: waso..sure_wake; 0.122.0: OLD_RHR_COL (moved to the very end on export)
        static final String READINGS_HEADER = "start_local,start_unix,hr_bpm,hrv_ms,rhythm,grade,source_pull";

        /** Event ids left out of mg_strap_events.csv. 0.140.0: none (3 battery, 29 condition report, 63 extended battery and 124 ECG state were left out until 0.139.0). */
        static boolean skipEvent(int id) { return false; }

        /** 0.140.0: the body of an event payload (hex, as payload_hex): bytes 9 .. 9 + min(u16 at 7, what is there), upper case, as StrapEvents.inner / its table keep it; null below 9 bytes. */
        static String innerHex(String payloadHex) {
            if (payloadHex == null) return null;
            int nb = payloadHex.length() / 2;
            if (nb < 9) return null;
            int len;
            try { len = Integer.parseInt(payloadHex.substring(14, 16), 16) | (Integer.parseInt(payloadHex.substring(16, 18), 16) << 8); } catch (Exception e) { return null; }
            int n = Math.max(0, Math.min(len, nb - 9));
            return payloadHex.substring(18, 18 + 2 * n).toUpperCase(Locale.US);
        }

        /** 0.140.0: the strap_events key of an event received at phone time ms: "id|strap ts|body" when the strap clock is plausible (as StrapEvents.store decides), else
         *  "id|P<phone s>|body" (the table then keeps phone time); null for a payload below 9 bytes. */
        static String eventKey(int id, long ms, String payloadHex) {
            String in = innerHex(payloadHex);
            if (in == null) return null;
            long ts;
            try { ts = Long.parseLong(payloadHex.substring(8, 10) + payloadHex.substring(6, 8) + payloadHex.substring(4, 6) + payloadHex.substring(2, 4), 16); } catch (Exception e) { return null; }
            boolean plausible = ts > 1700000000L && ts < ms / 1000L + 86400L;
            return id + "|" + (plausible ? String.valueOf(ts) : "P" + (ms / 1000L)) + "|" + in;
        }

        /** 0.140.0: notes one written mg_strap_events.csv row (from eventRow): its key in seen, its name in names (first one per id). Timer rows (0x1D) and short payloads are skipped. */
        static void noteEvent(String row, java.util.Set<String> seen, java.util.Map<Integer, String> names) {
            if (row == null) return;
            String[] c = row.split(",", -1);
            if (c.length < 10) return;
            int id; long ms;
            try { id = Integer.parseInt(c[1]); ms = Long.parseLong(c[0]); } catch (Exception e) { return; }
            String k = eventKey(id, ms, c[c.length - 1]);
            if (k != null) seen.add(k);
            if (names != null && c.length == 10 && !c[2].isEmpty() && !names.containsKey(id)) names.put(id, c[2]);
        }

        /** 0.140.0: true when a log row of this export holds the daylog.db row (ts, id, inner, dec): the same key; a row the table stored at phone time (dec says the strap clock was
         *  not plausible) matches a log row received within 3 s of it. */
        static boolean dbSeen(java.util.Set<String> seen, int id, long ts, String inner, String dec) {
            String in = inner == null ? "" : inner.toUpperCase(Locale.US);
            if (dec != null && dec.contains("not plausible")) {
                for (long d = -3; d <= 3; d++) if (seen.contains(id + "|P" + (ts + d) + "|" + in)) return true;
                return false;
            }
            return seen.contains(id + "|" + ts + "|" + in);
        }

        /** 0.140.0: a mg_strap_events.csv row for an event kept only in daylog.db: log_ms = when the app stored it, src db, strap_ts = its ts, the payload rebuilt as the
         *  log writes it (00, ts u32 little-endian, sub-second 00 00 (not kept by the table), body length u16, body), seq / sub_s / phone_minus_strap_s empty. */
        static String dbEventRow(long ms, long ts, int id, String name, String inner) { return dbRow(ms, ts, String.valueOf(ts), id, name, inner); }

        /** Review 140 (M6): as dbEventRow, but a row the table stored at phone time (dec: 'strap clock N not plausible, stored at phone time') gets the strap's own clock N
         *  in strap_ts and payload bytes 1-4 (the table's ts is phone time, never written as a strap value); unreadable N: strap_ts empty, payload bytes 1-4 zero. */
        static String dbEventRow(long ms, long ts, int id, String name, String inner, String dec) {
            if (dec == null || !dec.contains("not plausible")) return dbEventRow(ms, ts, id, name, inner);
            long st = strapClockOf(dec);
            return st >= 0L ? dbRow(ms, st, String.valueOf(st), id, name, inner) : dbRow(ms, 0L, "", id, name, inner);
        }

        /** Review 140 (M6): N of 'strap clock N not plausible' in a stored decode text, or -1. */
        static long strapClockOf(String dec) {
            if (dec == null) return -1L;
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("strap clock (\\d{1,10}) not plausible").matcher(dec);
            if (!m.find()) return -1L;
            long v = Long.parseLong(m.group(1));
            return v <= 0xFFFFFFFFL ? v : -1L;
        }

        private static String dbRow(long ms, long payloadTs, String strapTsCol, int id, String name, String inner) {
            String in = inner == null ? "" : inner.toUpperCase(Locale.US);
            int n = in.length() / 2;
            long ts = payloadTs;
            String p = String.format(Locale.US, "00%02X%02X%02X%02X0000%02X%02X", ts & 0xff, (ts >> 8) & 0xff, (ts >> 16) & 0xff, (ts >> 24) & 0xff, n & 0xff, (n >> 8) & 0xff) + in.substring(0, 2 * n);
            return ms + "," + id + "," + q(name) + ",,db," + strapTsCol + ",,," + (p.length() / 2) + "," + p;
        }

        static String num(double v, int dec) {
            if (Double.isNaN(v) || Double.isInfinite(v)) return "";
            return String.format(Locale.US, "%." + dec + "f", v);
        }

        static String q(String s) {
            if (s == null) return "";
            if (s.indexOf(',') < 0 && s.indexOf('"') < 0 && s.indexOf('\n') < 0) return s;
            return "\"" + s.replace("\"", "\"\"") + "\"";
        }

        static int u8(byte[] f, int o) { return f[o] & 0xff; }
        static int u16(byte[] f, int o) { return (f[o] & 0xff) | ((f[o + 1] & 0xff) << 8); }
        static int i16(byte[] f, int o) { return (short) u16(f, o); }
        static long u32(byte[] f, int o) {
            return (f[o] & 0xffL) | ((f[o + 1] & 0xffL) << 8) | ((f[o + 2] & 0xffL) << 16) | ((f[o + 3] & 0xffL) << 24);
        }

        static boolean isV26(byte[] f) { return f != null && f.length == 88 && u8(f, 8) == 47 && u8(f, 9) == 26; }
        static boolean isV16(byte[] f) { return f != null && f.length == 1584 && u8(f, 8) == 47 && u8(f, 9) == 16; }

        /** v26 optical pulse record: the columns up to flags10 (the R18 columns are appended by the caller). */
        static String v26(byte[] f) {
            long ts = u32(f, 15), idx = u32(f, 11);
            long u = u32(f, 23);
            int[] v = new int[24];
            long sum = 0;
            int mn = Integer.MAX_VALUE, mx = Integer.MIN_VALUE;
            for (int k = 0; k < 24; k++) {
                v[k] = i16(f, 27 + 2 * k);
                sum += v[k];
                if (v[k] < mn) mn = v[k];
                if (v[k] > mx) mx = v[k];
            }
            double mean = sum / 24.0, ss = 0, st = 0;
            for (int k = 0; k < 24; k++) {
                ss += (v[k] - mean) * (v[k] - mean);
                if (k > 0) st += Math.abs(v[k] - v[k - 1]);
            }
            StringBuilder b = new StringBuilder(160);
            b.append(ts).append(',').append(idx).append(',').append(u16(f, 21)).append(',').append(u).append(',').append((int) u)
                    .append(',').append(v[0]).append(',').append(v[23]).append(',').append(mn).append(',').append(mx)
                    .append(',').append(num(mean, 1)).append(',').append(num(Math.sqrt(ss / 24.0), 1)).append(',').append(sum)
                    .append(',').append(num(st / 23.0, 1))
                    .append(',').append(num(Float.intBitsToFloat((int) u32(f, 75)), 4))
                    .append(',').append(u16(f, 79)).append(',').append(u8(f, 81)).append(',').append(u8(f, 82)).append(',').append(u8(f, 10));
            return b.toString();
        }

        /** v16 stored-ECG record: one row for the second. Lead-off block read as in section 21.4 of the decode log (n at 1534, I at 1535, Q at 1557). */
        static String v16(byte[] f) {
            long ts = u32(f, 15);
            int n = Math.min(u8(f, 1534), 11);
            double si = 0, sq = 0;
            for (int k = 0; k < n; k++) { si += u16(f, 1535 + 2 * k); sq += i16(f, 1557 + 2 * k); }
            int cnt = Math.min(u16(f, 32), 500);
            int contact = 0, fast = 0, hn = 0;
            double hs = 0;
            long p1 = 0, p2 = 0;
            boolean f1 = false, f2 = false;
            for (int k = 0; k < cnt; k++) {
                int o = 34 + 3 * k;
                int b0 = u8(f, o);
                boolean fr = (b0 & 0x40) != 0;
                if ((b0 & 0x80) != 0) contact++;
                if (fr) fast++;
                long raw = ((long) (b0 & 3) << 16) | ((long) u8(f, o + 1) << 8) | u8(f, o + 2);
                if ((raw & 0x20000L) != 0) raw -= 0x40000L;
                if (k >= 2 && !fr && !f1 && !f2) {
                    double d2 = raw - 2.0 * p1 + p2;
                    hs += d2 * d2;
                    hn++;
                }
                p2 = p1; f2 = f1;
                p1 = raw; f1 = fr;
            }
            StringBuilder b = new StringBuilder(140);
            b.append(ts).append(',').append(num(u16(f, 19) / 32768.0, 3)).append(',').append(u32(f, 11)).append(',').append(u8(f, 10))
                    .append(',').append(u8(f, 21)).append(',').append(u8(f, 22)).append(',').append(u8(f, 23)).append(',').append(u8(f, 24))
                    .append(',').append(u8(f, 25)).append(',').append(u8(f, 26)).append(',').append(u8(f, 27)).append(',').append(u8(f, 28))
                    .append(',').append(u16(f, 29)).append(',').append(n)
                    .append(',').append(n > 0 ? num(si / n, 1) : "").append(',').append(n > 0 ? num(sq / n, 1) : "")
                    .append(',').append(cnt > 0 ? num(contact / (double) cnt, 3) : "").append(',').append(cnt > 0 ? num(fast / (double) cnt, 3) : "")
                    .append(',').append(hn > 20 ? num(Math.sqrt(hs / hn / 6.0) * ProAnalysis.uv(), 1) : "");
            return b.toString();
        }

        private static String tok(String text, String key) {
            String t = " " + text + " ";
            int i = t.indexOf(" " + key + "=");
            if (i < 0) return "";
            int s = i + key.length() + 2;
            int e = t.indexOf(' ', s);
            return e < 0 ? t.substring(s) : t.substring(s, e);
        }

        /** One CSV row for a log line of the form "yyyy-MM-dd HH:mm:ss.SSS TAB ms TAB text", or null when the line is not wanted. */
        static String eventRow(String line, long sinceMs) {
            if (line == null) return null;
            int a = line.indexOf('\t');
            if (a < 0) return null;
            int b = line.indexOf('\t', a + 1);
            if (b < 0) return null;
            String text = line.substring(b + 1);
            boolean ev = text.startsWith("EVENT id=");
            boolean t1d = !ev && text.startsWith("RECORDING_COMPLETE raw=");
            if (!ev && !t1d) return null;
            long ms;
            try { ms = Long.parseLong(line.substring(a + 1, b)); } catch (Exception e) { return null; }
            if (ms < sinceMs) return null;
            StringBuilder o = new StringBuilder(140);
            if (t1d) {
                String raw = tok(text, "raw");
                o.append(ms).append(",0x1D,TIMER_0x1D,,,,,,").append(raw.length() / 2).append(',').append(raw);
                return o.toString();
            }
            int id;
            try { id = Integer.parseInt(tok(text, "id")); } catch (Exception e) { return null; }
            if (skipEvent(id)) return null;
            String payload = tok(text, "payload");
            int pi = text.indexOf(" payload=");                                  // 0.15.2: the hex is written with spaces and tok() stopped at the first one
            if (pi >= 0) payload = text.substring(pi + 9).replaceAll("[^0-9A-Fa-f]", "");
            o.append(ms).append(',').append(id).append(',').append(q(tok(text, "name"))).append(',').append(tok(text, "seq")).append(',')
                    .append(tok(text, "src")).append(',').append(tok(text, "ts")).append(',').append(tok(text, "sub")).append(',')
                    .append(tok(text, "phoneMinusStrapS")).append(',').append(payload.length() / 2).append(',').append(payload);
            return o.toString();
        }

        /** Runs of the record counter (bytes 11-14) against the strap clock: a new run starts when the offset idx - ts steps by more than 2 or the clock jumps by more than 10 minutes. */
        static final class IdxRuns {
            final StringBuilder out = new StringBuilder(IDX_HEADER).append('\n');
            int rows = 0;
            private boolean open;
            private long rStart, rEnd, rIdxFirst, rIdxLast, rOffFirst, rOffMin, rOffMax, rGap, rStep, lastOff, prevRunOffFirst;
            private int rN;
            private String rReason = "start";

            void add(long ts, long idx) {
                long off = idx - ts;
                if (!open) { begin(ts, idx, off, "start", 0, 0); return; }
                long gap = ts - rEnd;
                boolean g = gap > 600, s = Math.abs(off - lastOff) > 2;
                if (g || s) {
                    flush();
                    begin(ts, idx, off, g && s ? "gap+step" : g ? "gap" : "step", gap, off - lastOff);
                    return;
                }
                rEnd = ts; rN++; rIdxLast = idx; lastOff = off;
                if (off < rOffMin) rOffMin = off;
                if (off > rOffMax) rOffMax = off;
            }

            private void begin(long ts, long idx, long off, String reason, long gap, long step) {
                open = true;
                rStart = rEnd = ts; rN = 1; rIdxFirst = rIdxLast = idx; rOffFirst = rOffMin = rOffMax = lastOff = off;
                rReason = reason; rGap = gap; rStep = step;
            }

            private void flush() {
                if (!open) return;
                out.append(rStart).append(',').append(rEnd).append(',').append(rN).append(',').append(rEnd - rStart + 1 - rN).append(',')
                        .append(rIdxFirst).append(',').append(rIdxLast).append(',').append(rOffFirst).append(',').append(rOffMin).append(',')
                        .append(rOffMax).append(',').append(rReason).append(',').append(rGap).append(',').append(rStep).append('\n');
                rows++;
            }

            String finish() { flush(); open = false; return out.toString(); }
        }
    }

    // ------------------------------------------------------------------ the export
    /** days = 0 means everything on the phone; otherwise the history files and logs of the last [days] days. Runs on the calling thread (call from a worker). */
    // ------------------------------------------------------------------ real R16 frames for upstream (0.13.1)
    /**
     * Cuts a handful of REAL stored-ECG frames out of the history files for a bug report or a decoder test, byte for byte: real strap clock, real
     * counter, original CRC32, nothing rebased. Picks the newest reading that reached a normal verdict: the zero-sample record that opens it, the first
     * record with samples, three consecutive quality-3 seconds, the second before the verdict and the verdict record, plus one record of each lead-off
     * layout (10 and 11 slots). An R16 frame carries no serial, MAC or account data; the samples are the wearer's own ECG. Pure Java, tested off the phone.
     */
    static final class Fixture {
        private Fixture() {}
        static int u8(byte[] f, int o) { return f[o] & 0xff; }
        static int u16(byte[] f, int o) { return (f[o] & 0xff) | ((f[o + 1] & 0xff) << 8); }
        static long u32(byte[] f, int o) { return (f[o] & 0xffL) | ((f[o + 1] & 0xffL) << 8) | ((f[o + 2] & 0xffL) << 16) | ((f[o + 3] & 0xffL) << 24); }
        static boolean has(byte[] f) { return u16(f, 32) > 0; }
        static String hex(byte[] f, int from, int to) { StringBuilder s = new StringBuilder((to - from) * 2); for (int i = from; i < to; i++) s.append(String.format("%02x", f[i] & 0xff)); return s.toString(); }
        static String utc(long t) { SimpleDateFormat d = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US); d.setTimeZone(java.util.TimeZone.getTimeZone("UTC")); return d.format(new Date(t * 1000L)) + " UTC"; }
        static int stretch(List<Long> run, TreeMap<Long, byte[]> fr) {
            for (int i = 0; i + 2 < run.size(); i++) {
                boolean ok = true;
                for (int j = i; j < i + 3 && ok; j++) { byte[] f = fr.get(run.get(j)); ok = u8(f, 21) == 3 && u16(f, 32) == 500; }
                if (ok) return i;
            }
            return -1;
        }
        static boolean verdict(List<Long> run, TreeMap<Long, byte[]> fr) {
            for (long k : run) { byte[] f = fr.get(k); if (u8(f, 24) == 2 && u8(f, 23) == 1) return true; }
            return false;
        }
        /** {json, hex text, one-line summary}; json and hex are null when no suitable reading exists. */
        static String[] build(TreeMap<Long, byte[]> fr) {
            if (fr.isEmpty()) return new String[] {null, null, "no R16 records found"};
            List<List<Long>> runs = new ArrayList<>();
            List<Long> cur = new ArrayList<>();
            for (long k : fr.keySet()) {
                if (!cur.isEmpty() && k - cur.get(cur.size() - 1) > 2) { runs.add(cur); cur = new ArrayList<>(); }
                cur.add(k);
            }
            runs.add(cur);
            List<Long> pickRun = null, anyRun = null;
            for (List<Long> r : runs) { if (stretch(r, fr) < 0) continue; anyRun = r; if (verdict(r, fr)) pickRun = r; }
            if (pickRun == null) pickRun = anyRun;
            if (pickRun == null) return new String[] {null, null, "no reading with three consecutive quality-3 seconds"};
            LinkedHashMap<Long, String> pick = new LinkedHashMap<>();
            Long open = null, first = null;
            for (long k : pickRun) { if (!has(fr.get(k))) open = k; else if (first == null) first = k; }
            if (open != null && (first == null || open < first)) pick.put(open, "zero-sample record that opens the reading (declared count 0)");
            if (first != null && !pick.containsKey(first)) pick.put(first, "first record with samples");
            int g = stretch(pickRun, fr);
            for (int j = g; j < g + 3; j++) if (!pick.containsKey(pickRun.get(j))) pick.put(pickRun.get(j), "quality 3, 500 samples");
            int vi = -1;
            for (int i = 0; i < pickRun.size(); i++) if (u8(fr.get(pickRun.get(i)), 24) == 2) { vi = i; break; }
            if (vi > 0 && !pick.containsKey(pickRun.get(vi - 1))) pick.put(pickRun.get(vi - 1), "second before the verdict (state 1)");
            if (vi >= 0 && !pick.containsKey(pickRun.get(vi))) pick.put(pickRun.get(vi), "first state-2 record: the verdict (result byte 23, reason mask byte 26)");
            for (int ln = 10; ln <= 11; ln++) {
                Long k = null;
                for (long x : pickRun) { byte[] f = fr.get(x); if (u8(f, 1534) == ln && has(f)) { k = x; break; } }
                if (k == null) for (Long x : fr.descendingKeySet()) { byte[] f = fr.get(x); if (u8(f, 1534) == ln && has(f)) { k = x; break; } }
                if (k != null && !pick.containsKey(k)) pick.put(k, "lead-off count " + ln + " (I words 1535-1556, Q words 1557-1578)");
            }
            TreeMap<Long, String> sorted = new TreeMap<>(pick);
            StringBuilder j = new StringBuilder(80000), h = new StringBuilder(30000);
            j.append("{\n \"description\": \"Real, unedited R16 (layout 16, 1584 B) frames from one WHOOP MG, hardware WS50_r00, firmware 50.40.1.0. Strap clock and counter as recorded, original CRC32. ")
             .append("Sample = signed 18-bit, big-endian in the 3-byte slot from frame byte 34 ((b0&3)<<16|b1<<8|b2); b0 bit 7 = contact, bit 6 = fast recovery. Lead-off block bytes 1534-1579.\",\n \"frames\": [\n");
            boolean firstFrame = true;
            for (Map.Entry<Long, String> e : sorted.entrySet()) {
                byte[] f = fr.get(e.getKey());
                int n = Math.min(u16(f, 32), 500), contact = 0, fast = 0;
                int[] s = new int[n];
                for (int k = 0; k < n; k++) {
                    int b0 = u8(f, 34 + 3 * k), v = ((b0 & 3) << 16) | (u8(f, 35 + 3 * k) << 8) | u8(f, 36 + 3 * k);
                    if (v >= 131072) v -= 262144;
                    s[k] = v; contact += (b0 >> 7) & 1; fast += (b0 >> 6) & 1;
                }
                if (!firstFrame) j.append(",\n");
                firstFrame = false;
                j.append("  {\"label\": \"").append(e.getValue()).append("\", \"strap_time_utc\": \"").append(utc(u32(f, 15))).append("\", \"frame_len\": ").append(f.length)
                 .append(", \"crc32_ok\": true,\n   \"inner_hex_frame_bytes_8_to_1579\": \"").append(hex(f, 8, f.length - 4)).append("\",\n   \"frame_hex\": \"").append(hex(f, 0, f.length)).append("\",\n")
                 .append("   \"decoded\": {\"counter\": ").append(u32(f, 11)).append(", \"strap_unix\": ").append(u32(f, 15)).append(", \"sub_second_q15\": ").append(u16(f, 19))
                 .append(", \"byte10\": ").append(u8(f, 10)).append(", \"quality\": ").append(u8(f, 21)).append(", \"flags22\": ").append(u8(f, 22)).append(", \"result\": ").append(u8(f, 23))
                 .append(", \"state\": ").append(u8(f, 24)).append(", \"progress\": ").append(u8(f, 25)).append(", \"reason_mask\": ").append(u8(f, 26)).append(", \"avg_hr\": ").append(u8(f, 27))
                 .append(", \"live_hr\": ").append(u8(f, 28)).append(", \"hrv_u16\": ").append(u16(f, 29)).append(", \"byte31\": ").append(u8(f, 31)).append(", \"declared_count\": ").append(u16(f, 32))
                 .append(", \"leadoff_count\": ").append(u8(f, 1534)).append(", \"leadoff_I\": [");
                for (int k = 0; k < 11; k++) j.append(k > 0 ? ", " : "").append(u16(f, 1535 + 2 * k));
                j.append("], \"leadoff_Q\": [");
                for (int k = 0; k < 11; k++) j.append(k > 0 ? ", " : "").append((short) u16(f, 1557 + 2 * k));
                j.append("], \"contact_flag_samples\": ").append(contact).append(", \"fast_recovery_flag_samples\": ").append(fast).append(", \"samples\": [");
                for (int k = 0; k < n; k++) j.append(k > 0 ? "," : "").append(s[k]);
                j.append("]}}");
                h.append("# ").append(e.getValue()).append(" | strap ").append(utc(u32(f, 15))).append(" | counter ").append(u32(f, 11)).append(" | quality ").append(u8(f, 21)).append(" | state ").append(u8(f, 24))
                 .append(" | result ").append(u8(f, 23)).append(" | count ").append(u16(f, 32)).append(" | lead-off n ").append(u8(f, 1534)).append('\n').append(hex(f, 0, f.length)).append('\n');
            }
            j.append("\n ]\n}\n");
            return new String[] {j.toString(), h.toString(), sorted.size() + " frames from the reading starting " + utc(pickRun.get(0)) + " (" + pickRun.size() + " records)"};
        }
    }

    static Result run(Context c, int days) { return run(c, days, false); }

    static Result run(Context c, int days, boolean rawHistory) { Options o = new Options(); o.days = days; o.raw = rawHistory; return run(c, o, null); }

    // ------------------------------------------------------------------ 0.123.0 (EXPORTFIX): presets, progress, streamed files
    /** What to export. analysis = the preset 'For analysis (all days, small)': minutes, nights, day load and readings of every day, nothing raw. */
    static final class Options { int days; boolean raw, analysis; }

    /** Progress of a running export: part k of n (1-based) and how far that part is, 0-100. Called on the export's thread. */
    interface Progress { void part(int k, int n, String what); void pct(int pct); }

    static final Progress NO_PROGRESS = new Progress() { @Override public void part(int k, int n, String what) { } @Override public void pct(int pct) { } };

    /** 0.123.0: All data reads the raw-heavy parts (stored-ECG status, the R16 fixture, pulse packets, app log lines, strap events) for the last RAW_DAYS days only, unless
     *  Include raw is ticked (those parts read every history file and every log: most of the time and memory of an All-data export). */
    static final int RAW_DAYS = 7;

    /** The parts' names, in the order they run, for the progress line. */
    static String[] parts(Options o) {
        return o.analysis ? new String[] {"ECG readings", "nights", "minutes and day load", "saving"}
                : new String[] {"ECG readings", "nights", "record counter", "minutes", "rhythm windows", "pulse wave", "history files", "app log lines", "strap events", "saving"};
    }

    /** Pure: the start of the raw-heavy parts for this export (= since when raw is ticked or the period is RAW_DAYS days or shorter). */
    static long rawSince(long since, long now, boolean raw) {
        long lim = now - RAW_DAYS * 86400L;
        return raw || (since > 0 && since >= lim) ? since : lim;
    }

    /** 0.129.0 (review S 11): one export at a time, whichever screen starts it (the unpacked copies of packed files are shared by the run). */
    private static final java.util.concurrent.atomic.AtomicBoolean IN_RUN = new java.util.concurrent.atomic.AtomicBoolean(false);

    static Result run(Context c, Options o, Progress pg) {
        if (!IN_RUN.compareAndSet(false, true)) { Result busy = new Result(); busy.note = "An export is already being made; try again when it is done."; return busy; }
        try { return runOne(c, o, pg); } finally { IN_RUN.set(false); }
    }

    private static Result runOne(Context c, Options o, Progress pg) {
        final Progress P = pg != null ? pg : NO_PROGRESS;
        Result res = new Result();
        Context app = c.getApplicationContext();
        long nowMs = DayLog.nowMs();
        long now = nowMs / 1000L;
        int days = o.analysis ? 0 : o.days;
        long since = days <= 0 ? 0L : now - days * 86400L;
        final long rs = rawSince(since, now, o.raw);
        String[] names = parts(o); int np = names.length, k = 0;
        StringBuilder info = new StringBuilder("key,value\n");
        SimpleDateFormat full = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss Z", Locale.US);
        info.append("exported_at,").append(Rows.q(full.format(new Date(nowMs)))).append('\n');
        info.append("exported_unix,").append(now).append('\n');
        info.append("window_days,").append(days <= 0 ? "all" : String.valueOf(days)).append('\n');
        String ver = "?";
        try { ver = app.getPackageManager().getPackageInfo(app.getPackageName(), 0).versionName; info.append("app_version,").append(ver).append('\n'); } catch (Throwable ignored) { }
        String phone = Build.MANUFACTURER + " " + Build.MODEL + " android " + Build.VERSION.RELEASE;
        info.append("phone,").append(Rows.q(phone)).append('\n');
        if (o.analysis) info.append("preset,analysis\n");
        if (!o.analysis && rs != since) info.append("raw_parts_from_unix,").append(rs).append('\n');      // 0.123.0
        StringBuilder notes = new StringBuilder();
        if (o.analysis) notes.append("Preset 'For analysis (all days, small)': minutes, nights, day load and ECG readings of every day; no raw-heavy parts.\n");
        else if (rs != since) notes.append("Raw-heavy parts (ecg_status, r16_fixture, v26, app_log_key_lines, strap_events) cover the last ").append(RAW_DAYS)
                .append(" days only, from ").append(ExportCatalog.local(rs)).append(" (tick Include raw for every day).\n");
        SQLiteDatabase db = null;
        try { db = DayLog.db(app); } catch (Throwable t) { info.append("error_db,").append(Rows.q(String.valueOf(t))).append('\n'); }
        ExportCatalog.Open out = null;
        List<double[]> nightEnds = new ArrayList<>();
        ArchiveRead.Unpacked up = null;      // 0.129.0
        try {
            out = ExportCatalog.begin(app, nowMs, days, o.analysis);
            ExportSink sink = out.sink;
            final ExportCatalog.Open fo = out;
            Progress PP = new Progress() {                                     // the catalogue row follows the parts (the list shows 'making, part k of n')
                @Override public void part(int kk, int nn, String what) { P.part(kk, nn, what); ExportCatalog.progress(fo, "part " + kk + " of " + nn + ": " + what); }
                @Override public void pct(int pct) { P.pct(pct); }
            };

            // ---- ECG readings saved by the app (same columns as mg_ecg_readings.csv)
            PP.part(++k, np, names[k - 1]);
            try {
                List<HealthModel.Reading> rl = HealthModel.readings(app);
                Collections.sort(rl, new Comparator<HealthModel.Reading>() {
                    @Override public int compare(HealthModel.Reading a, HealthModel.Reading b) { return Long.compare(a.timeMs, b.timeMs); }
                });
                SimpleDateFormat mm = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US);
                StringBuilder b = new StringBuilder(Rows.READINGS_HEADER).append('\n');
                for (HealthModel.Reading r : rl) {
                    b.append(mm.format(new Date(r.timeMs))).append(',').append(r.timeMs / 1000L).append(',').append(Rows.q(r.hr)).append(',')
                            .append(Rows.q(r.hrv)).append(',').append(Rows.q(r.rhythm)).append(',').append(Rows.q(r.grade)).append(",app\n");
                }
                sink.put("mg_ecg_readings.csv", ExportCatalog.filterSince(b.toString(), 1, 1, since));
                info.append("readings,").append(rl.size()).append('\n');
            } catch (Throwable t) { sink.abort(); info.append("error_readings,").append(Rows.q(String.valueOf(t))).append('\n'); }

            PP.part(++k, np, names[k - 1]);
            if (db != null) {
                try {
                    java.util.Map<String, String> recCols = new java.util.HashMap<String, String>();      // 0.123.0 (RINGBUILD): bed_unix -> recovery, rule, beat coverage
                    String ns = Rows.appendColumns(Rows.moveColumnToEnd(NightHrvCard.exportColumns(app, db, ExportCatalog.filterSince(nights(app, db, info, since, PP, recCols), 4, 1, since)), Rows.OLD_RHR_COL),
                            "bed_unix", Rows.REC_COLS, recCols);      // 0.122.0: lowest5_hr_old last; 0.123.0 (RINGBUILD): the recovery columns after it
                    sink.put("mg_nights.csv", ns);
                    try { Object[] fr148 = MorningFeel.rows(app, since * 1000L); sink.put("mg_feel.csv", MorningFeel.csv((long[]) fr148[0], (int[]) fr148[1], since, java.util.TimeZone.getDefault())); } catch (Throwable ignored) { }      // 0.148.0 E: the morning feel ratings of the export's period (events kind 'feel', read only)
                    try { String nc151 = NightChestCard.exportCsv(app, since); if (nc151 != null) sink.put("mg_night_chest.csv", nc151); } catch (Throwable ignored) { }      // 0.151.0 CHEST: the chest belt's breathing and position, nights opened on the Rest page (read only)
                    BodyMarks.export(app, sink, since);      // 0.153.0 BODYREC: his own marks of what he did (body_marks_YYYYMMDD.jsonl, read only)
                    BodyTests.export(app, sink, since);      // 0.153.0 BODYVIEW: the movement tests of the live 3D body (body_tests_YYYYMMDD.jsonl, read only)
                    nightEnds = wakeAndAsleep(ns);
                } catch (Throwable t) { sink.abort(); info.append("error_nights,").append(Rows.q(String.valueOf(t))).append('\n'); }
            }

            if (o.analysis) {
                PP.part(++k, np, names[k - 1]);
                if (db != null) {
                    try {
                        // was: DayLoad dl = new DayLoad(nightEnds, HrProfile.maxHr(app), HrProfile.peak(app) > 0 ? "measured peak" : String.format(Locale.UK, "208 - 0.7 x %.0f (Tanaka)", Math.floor(HrProfile.age(app))));      // 0.151.1 DATAFIX (was)
                        DayLoad dl = new DayLoad(DayLoad.addNights(nightEnds, storedNights1511(app, since), since), HrProfile.maxHr(app), HrProfile.peak(app) > 0 ? "measured peak" : String.format(Locale.UK, "208 - 0.7 x %.0f (Tanaka)", Math.floor(HrProfile.age(app))));      // 0.151.1 DATAFIX
                        ExportSink.Part p = sink.part("mg_r18_minutes.csv");
                        long[] mr;
                        try { mr = r18Minutes(db, since, p, dl, PP); } finally { p.close(); }
                        List<String> dr = dl.finish();
                        p = sink.part("mg_day_load.csv");
                        try { p.write(DayLoad.exportCsv(dr, DayLoad.rows(db, 0L))); } finally { p.close(); }      // 0.123.0 (RINGBUILD): EXPORTFIX's columns, then the history's (EXT_HEADER)
                        info.append("r18_records,").append(mr[1]).append('\n').append("minute_rows,").append(mr[0]).append('\n').append("day_load_rows,").append(dr.size()).append('\n');
                    } catch (Throwable t) { sink.abort(); info.append("error_minutes,").append(Rows.q(String.valueOf(t))).append('\n'); }
                }
            } else {
                if (db != null) {
                    // ---- record counter against the strap clock, from the day-logger database
                    try {
                        PP.part(++k, np, names[k - 1]);
                        Rows.IdxRuns ir = new Rows.IdxRuns();
                        long[] lohi = r18Span(db);
                        Cursor q = db.rawQuery("SELECT ts, substr(rec,12,4) FROM r18 ORDER BY ts", null);
                        long n = 0;
                        try {
                            while (q.moveToNext()) {
                                byte[] b = q.getBlob(1);
                                if (b == null || b.length < 4) continue;
                                long idx = (b[0] & 0xffL) | ((b[1] & 0xffL) << 8) | ((b[2] & 0xffL) << 16) | ((b[3] & 0xffL) << 24);
                                long ts = q.getLong(0);
                                ir.add(ts, idx);
                                if ((++n & 0x3FFF) == 0) PP.pct(pctOf(ts, lohi));
                            }
                        } finally { q.close(); }
                        sink.put("mg_idx_runs.csv", ExportCatalog.filterSince(ir.finish(), 1, 1, since));
                        PP.part(++k, np, names[k - 1]);
                        DayLoad dlx = null;                                            // 0.123.0 (RINGBUILD): mg_day_load.csv in All data too, fed by the same pass as the minutes
                        // was: try { dlx = new DayLoad(nightEnds, HrProfile.maxHr(app), HrProfile.peak(app) > 0 ? "measured peak" : String.format(Locale.UK, "208 - 0.7 x %.0f (Tanaka)", Math.floor(HrProfile.age(app)))); } catch (Throwable ignored) { dlx = null; }      // 0.151.1 DATAFIX (was)
                        try { dlx = new DayLoad(DayLoad.addNights(nightEnds, storedNights1511(app, since), since), HrProfile.maxHr(app), HrProfile.peak(app) > 0 ? "measured peak" : String.format(Locale.UK, "208 - 0.7 x %.0f (Tanaka)", Math.floor(HrProfile.age(app)))); } catch (Throwable ignored) { dlx = null; }      // 0.151.1 DATAFIX
                        ExportSink.Part p = sink.part("mg_r18_minutes.csv");
                        try { r18Minutes(db, since, p, dlx, PP); } finally { p.close(); }
                        PP.part(++k, np, names[k - 1]);
                        p = sink.part("mg_rhythm_screen.csv");
                        try { IrregularWatch.csv(db, since, p); } finally { p.close(); }      // 0.50.0: every 5-minute pulse-regularity window (flags 1 rest, 2 irregular, 4 clean signal, 8 asleep)
                        if (dlx != null) {                                             // 0.123.0 (RINGBUILD): EXPORTFIX's columns, then the history's (EXT_HEADER)
                            try { List<String> dr = dlx.finish(); String dt = DayLoad.exportCsv(dr, DayLoad.rows(db, 0L)); p = sink.part("mg_day_load.csv"); try { p.write(dt); } finally { p.close(); } info.append("day_load_rows,").append(dr.size()).append('\n'); }
                            catch (Throwable t) { sink.abort(); info.append("error_day_load,").append(Rows.q(String.valueOf(t))).append('\n'); }
                        }
                        info.append("r18_records,").append(n).append('\n').append("idx_runs,").append(ir.rows).append('\n');
                        if (lohi[0] > 0) info.append("r18_first_ts,").append(lohi[0]).append('\n').append("r18_last_ts,").append(lohi[1]).append('\n');
                        q = db.rawQuery("SELECT ver, COUNT(*) FROM other_rec GROUP BY ver ORDER BY ver", null);
                        try { while (q.moveToNext()) info.append("other_rec_v").append(q.getInt(0)).append(',').append(q.getLong(1)).append('\n'); } finally { q.close(); }
                    } catch (Throwable t) { sink.abort(); info.append("error_idx,").append(Rows.q(String.valueOf(t))).append('\n'); }
                    while (k < 5) PP.part(++k, np, names[k - 1]);
                    // ---- 0.119.0 (SL13): the pulse-wave snapshots kept in table r26 (30 days): counts, and one row per snapshot with the PulseWave numbers
                    PP.part(++k, np, names[k - 1]);
                    try {
                        long[] pw = DayLog.r26Count(app);
                        info.append("r26_rows,").append(pw[2]).append('\n').append("r26_runs,").append(pw[0]).append('\n');
                        StringBuilder pb = new StringBuilder(PulseWave.csvHeader()).append('\n');
                        for (PulseWave.Run pr : PulseWave.analyseAll(DayLog.r26Rows(app, since, Long.MAX_VALUE), DayLog.r18Source(app))) pb.append(PulseWave.csvRow(pr)).append('\n');
                        sink.put("mg_pulse_wave.csv", pb.toString());
                    } catch (Throwable t) { sink.abort(); info.append("error_r26,").append(Rows.q(String.valueOf(t))).append('\n'); }
                } else while (k < 6) PP.part(++k, np, names[k - 1]);

                // ---- 0.129.0 (SAFEKEEP): packed history files and app logs of the raw period, unpacked (checked) for this run
                try {
                    up = SafeKeep.unpackForExport(app, rs);
                    if (up.wanted > 0) {
                        UNPACKED = up.files;
                        info.append("archived_files_read,").append(up.files.size()).append('\n');
                        if (up.leftOut > 0) info.append("archived_files_left_out,").append(up.leftOut).append('\n');
                        notes.append(up.files.size()).append(" history and log files of this period were read from the archive (Download/").append(Backup.ROOT).append("/archive holds a copy).\n");
                        if (up.leftOut > 0) notes.append(up.leftOut).append(" archived files were left out: no room to unpack them. Free some space (share and delete old backup zips) and export again.\n");
                    }
                } catch (Throwable t) { info.append("error_archive,").append(Rows.q(String.valueOf(t))).append('\n'); }
                // ---- v16 (stored ECG) and v26 (optical pulse) records from the raw history files (0.123.0: All data: the last RAW_DAYS days unless raw is ticked)
                PP.part(++k, np, names[k - 1]);
                try { scanBins(app, db, rs, now, sink, info, PP); } catch (Throwable t) { sink.abort(); info.append("error_bins,").append(Rows.q(String.valueOf(t))).append('\n'); }

                // ---- the link-related lines of the app log (0.15.0), so a connection question can be answered from the export
                PP.part(++k, np, names[k - 1]);
                try { sink.put("mg_app_log_key_lines.txt", logKeyLines(app, rs)); } catch (Throwable t) { sink.abort(); info.append("error_log_lines,").append(Rows.q(String.valueOf(t))).append('\n'); }

                // ---- strap events and 0x1D timer messages from the app log
                PP.part(++k, np, names[k - 1]);
                try { events(app, rs, sink, info, PP); } catch (Throwable t) { sink.abort(); info.append("error_events,").append(Rows.q(String.valueOf(t))).append('\n'); }
            }

            // 0.146.0 B9EXPORT begin
            try { TestFiles.export(app, rs, sink, info); } catch (Throwable t) { sink.abort(); info.append("error_testfiles,").append(Rows.q(String.valueOf(t))).append('\n'); }      // research test files of the period, when present
            // 0.146.0 B9EXPORT end
            try { info.append(unknownFrameRows(app.getSharedPreferences(UNKNOWN_PREFS, Context.MODE_PRIVATE).getAll(), rs > 0 ? new SimpleDateFormat("yyyyMMdd", Locale.UK).format(new Date(rs * 1000L)) : "", FrameMonitor.unknownDay(), FrameMonitor.unknownToday())); } catch (Throwable ignored) { }      // 0.146.0 UNKFRAME: B2, unknown frames a day into export_info (read only)
            PP.part(np, np, names[np - 1]);
            sink.put("mg_export_info.csv", info.toString());
            long newest = 0L;
            try {
                if (db != null) { Cursor nq = db.rawQuery("SELECT MAX(ts) FROM r18", null); try { if (nq.moveToFirst()) newest = nq.getLong(0); } finally { nq.close(); } }
            } catch (Throwable ignored) { }
            return ExportCatalog.finish(out, since, ver, phone, newest, o.raw && !o.analysis ? rawBins(app, since) : null, notes.toString(), PP);
        } catch (Throwable t) {
            ExportCatalog.fail(out, t);
            res.note = "Export failed: " + (t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage());
            return res;
        } finally { UNPACKED = null; ArchiveRead.release(up); }      // 0.129.0: the unpacked copies go; the zips keep the files
    }

    /** {MIN(ts), MAX(ts)} of r18 ({0, 0} when empty): two primary-key lookups. 0.123.0: as two sub-queries; "SELECT MIN(ts), MAX(ts) FROM r18" in one select is a FULL table
     *  scan in SQLite (0.5 s on a desktop over 3.96 M rows, seconds on a phone, the database held all that time: the export's longest hold, 0.92 s in the bench). */
    static long[] r18Span(SQLiteDatabase db) {
        long[] r = {0L, 0L};
        Cursor q = db.rawQuery("SELECT (SELECT MIN(ts) FROM r18), (SELECT MAX(ts) FROM r18)", null);
        try { if (q.moveToFirst() && !q.isNull(0)) { r[0] = q.getLong(0); r[1] = q.getLong(1); } } finally { q.close(); }
        return r;
    }

    /** Pure: how far ts is through {lo, hi}, 0-100. */
    static int pctOf(long ts, long[] lohi) { return lohi[1] <= lohi[0] ? 0 : (int) Math.max(0, Math.min(100, 100L * (ts - lohi[0]) / (lohi[1] - lohi[0]))); }

    /** Pure: {wake unix, asleep hours} of each row of an mg_nights.csv text (columns by name). */
    static List<double[]> wakeAndAsleep(String csv) {
        List<double[]> out = new ArrayList<>();
        String[] ln = csv.split("\n");
        if (ln.length == 0) return out;
        List<String> h = Arrays.asList(ln[0].split(",", -1));
        int w = h.indexOf("wake_unix"), a = h.indexOf("asleep_h");
        if (w < 0) return out;
        for (int i = 1; i < ln.length; i++) {
            if (ln[i].isEmpty()) continue;
            String[] p = ln[i].split(",", -1);
            try { out.add(new double[] {Long.parseLong(p[w]), a >= 0 && a < p.length && !p[a].isEmpty() ? Double.parseDouble(p[a]) : Double.NaN}); } catch (Exception ignored) { }
        }
        return out;
    }

    // 0.146.0 UNKFRAME begin
    /** 0.146.0 (B2): where MainActivity keeps the daily count of unknown strap frames (FrameMonitor.unknownToday() for FrameMonitor.unknownDay()): SharedPreferences UNKNOWN_PREFS, an int under UNKNOWN_KEY + yyyyMMdd. */
    static final String UNKNOWN_PREFS = "frame_monitor", UNKNOWN_KEY = "unknown_frames_";
    /** Pure: the export_info rows 'unknown_frames_<yyyyMMdd>,<count>' in day order, for the days from fromDay on (yyyyMMdd; empty or null = every stored day); today's live count is used
     *  when it is higher than the stored one (the store lags the frames). Keys that are not UNKNOWN_KEY + 8 digits with a number are skipped. */
    static String unknownFrameRows(Map<String, ?> stored, String fromDay, String today, int todayCount) {
        TreeMap<String, Long> m = new TreeMap<>();
        if (stored != null) for (Map.Entry<String, ?> e : stored.entrySet()) {
            String k = e.getKey(); Object v = e.getValue();
            if (k == null || !k.startsWith(UNKNOWN_KEY) || !(v instanceof Number)) continue;
            String day = k.substring(UNKNOWN_KEY.length());
            if (day.matches("\\d{8}")) m.put(day, ((Number) v).longValue());
        }
        if (today != null && today.matches("\\d{8}") && todayCount > 0) { Long have = m.get(today); if (have == null || have < todayCount) m.put(today, (long) todayCount); }
        StringBuilder b = new StringBuilder();
        for (Map.Entry<String, Long> e : m.entrySet()) if (fromDay == null || fromDay.isEmpty() || e.getKey().compareTo(fromDay) >= 0) b.append(UNKNOWN_KEY).append(e.getKey()).append(',').append(e.getValue()).append('\n');
        return b.toString();
    }
    // 0.146.0 UNKFRAME end
    // was: static final String[] LOG_TOKENS = {"HEADLESS", "LINK_WATCHDOG", "LINK_HOST", "MAIN_DESTROY", "DAYLOG_", "BT_WATCHDOG", "BT_STUCK", "EASY_CONNECT", "RECONNECT", "ERROR", "Exception", "REALTIME_HR", "PULL_", "KEY_LIST", "GET_FF", "DEVICE_CONFIG_VALUE", "DEVICE_SETTINGS", "EVENT id=117", "EVENT id=123", "EVENT id=124",      // 0.146.0 TOKENS (was)
    // was: static final String[] LOG_TOKENS = {"TODAY_LOAD_STUCK", "TODAY_LOAD", "CATCH_", "SPO2_", "PROBE62", "UNKNOWN_FRAME", "DECODE_", "GTEST_", "SENDGATE", "BATTERY_", "READING_WAIT", "READING_DURING_CAPTURE", "SLOT_TEST", "READING_R20_CUT", "INREAD_CAP", "HEADLESS", "LINK_WATCHDOG", "LINK_HOST", "MAIN_DESTROY", "DAYLOG_", "BT_WATCHDOG", "BT_STUCK", "EASY_CONNECT", "RECONNECT", "ERROR", "Exception", "REALTIME_HR", "PULL_", "KEY_LIST", "GET_FF", "DEVICE_CONFIG_VALUE", "DEVICE_SETTINGS", "EVENT id=117", "EVENT id=123", "EVENT id=124",      // 0.146.0 TOKENS: the stuck Today load (HealthActivity) and the 0.146.0 lines first (wave 3: + the reading that waits for a catch / starts during a capture, the slot-rule test); the rest as before      // 0.146.1 TOKENS (was)
    // was: static final String[] LOG_TOKENS = {"TODAY_LOAD_STUCK", "TODAY_LOAD", "CATCH_", "SPO2_", "PROBE62", "UNKNOWN_FRAME", "DECODE_", "GTEST_", "SENDGATE", "AFE_WATCH", "BATTERY_", "READING_WAIT", "READING_DURING_CAPTURE", "SLOT_TEST", "READING_R20_CUT", "INREAD_CAP", "HEADLESS", "LINK_WATCHDOG", "LINK_HOST", "MAIN_DESTROY", "DAYLOG_", "BT_WATCHDOG", "BT_STUCK", "EASY_CONNECT", "RECONNECT", "ERROR", "Exception", "REALTIME_HR", "PULL_", "KEY_LIST", "GET_FF", "DEVICE_CONFIG_VALUE", "DEVICE_SETTINGS", "EVENT id=117", "EVENT id=123", "EVENT id=124",      // 0.146.1 TOKENS: + AFE_WATCH (A970)      // 0.147.0 TOKENS147 (was)
    // was: static final String[] LOG_TOKENS = {"TODAY_LOAD_STUCK", "TODAY_LOAD", "CATCH_", "SPO2_", "PROBE62", "UNKNOWN_FRAME", "DECODE_", "GTEST_", "SENDGATE", "AFE_WATCH", "MAIN_STALL", "STRAP_RESTART", "EXPORT_ALL", "BATTERY_", "READING_WAIT", "READING_DURING_CAPTURE", "SLOT_TEST", "READING_R20_CUT", "INREAD_CAP", "HEADLESS", "LINK_WATCHDOG", "LINK_HOST", "MAIN_DESTROY", "DAYLOG_", "BT_WATCHDOG", "BT_STUCK", "EASY_CONNECT", "RECONNECT", "ERROR", "Exception", "REALTIME_HR", "PULL_", "KEY_LIST", "GET_FF", "DEVICE_CONFIG_VALUE", "DEVICE_SETTINGS", "EVENT id=117", "EVENT id=123", "EVENT id=124",      // 0.146.1 TOKENS: + AFE_WATCH (A970)      // 0.147.0 TOKENS147: TOKENS147 (AUDIT-STABLE S3): main-thread stalls, Restart strap and export-everything lines reach app_log_key_lines (stalls were invisible in every 24h export)      // 0.151.0 LOGTOKEN (was)
    static final String[] LOG_TOKENS = {"STAGER2_FALLBACK", "LEAD_H10", "TODAY_LOAD_STUCK", "TODAY_LOAD", "CATCH_", "SPO2_", "PROBE62", "UNKNOWN_FRAME", "DECODE_", "GTEST_", "SENDGATE", "AFE_WATCH", "MAIN_STALL", "STRAP_RESTART", "EXPORT_ALL", "BATTERY_", "READING_WAIT", "READING_DURING_CAPTURE", "SLOT_TEST", "READING_R20_CUT", "INREAD_CAP", "HEADLESS", "LINK_WATCHDOG", "LINK_HOST", "MAIN_DESTROY", "DAYLOG_", "BT_WATCHDOG", "BT_STUCK", "EASY_CONNECT", "RECONNECT", "ERROR", "Exception", "REALTIME_HR", "PULL_", "KEY_LIST", "GET_FF", "DEVICE_CONFIG_VALUE", "DEVICE_SETTINGS", "EVENT id=117", "EVENT id=123", "EVENT id=124",      // 0.146.1 TOKENS: + AFE_WATCH (A970)      // 0.147.0 TOKENS147: TOKENS147 (AUDIT-STABLE S3): main-thread stalls, Restart strap and export-everything lines reach app_log_key_lines (stalls were invisible in every 24h export)      // 0.151.0 LOGTOKEN: + the sleep stager's fallback and the lead run's H10 lines
            "ECG_STRAP_OVERCOUNT",      // 0.148.0 C: the research line of a result 4 / 5 with the strap's HR byte > 10 bpm above our ECG
            "R6_EARLY",      // 0.148.0 H: the early result-6 research line
            "IRW_CONFIRM",      // 0.148.0 G: the Irregular Watch's 7-day confirmation line
            // was142: "PROCESS_EXIT", "LOGGER_HEALTH", "LAST_CRASH", "LOG_FILE_OPENED", "LOGGER_ALARM", "CAPTURE_"};      // 0.27.1; 0.140.0: the last line (why a process ended, the logger alarm, the timed raw motion capture)
            "GATT_DISCONNECTED",      // 0.149.0 X: X2a (STABLE21 P1): the link drop with its GATT status
            "PROCESS_EXIT", "LOGGER_HEALTH", "LAST_CRASH", "LOG_FILE_OPENED", "LOGGER_ALARM", "CAPTURE_", "SELFTEST", "NIGHT_REBUILD"};      // 0.142.0 AUTOTEST: and the self-test lines (SELFTEST, SELFTEST_AUTO, SELFTEST_ROW) and the night rebuild lines

    /** 0.129.0 (SAFEKEEP): this run's unpacked copies of packed history files and app logs; null outside a run (exports run one at a time). */
    private static volatile List<File> UNPACKED;

    /** The app folder's files, plus this run's unpacked copies (their names and write times are the originals'). */
    static File[] listed(File dir) {
        File[] fs = dir == null ? null : dir.listFiles(); List<File> u = UNPACKED;
        if (fs == null || u == null || u.isEmpty()) return fs;
        File[] o = Arrays.copyOf(fs, fs.length + u.size()); for (int i = 0; i < u.size(); i++) o[fs.length + i] = u.get(i); return o;
    }

    /** Pure: is this log line about the strap link? */
    static boolean isLinkLine(String line) {
        // was: for (String t : LOG_TOKENS) if (line.indexOf(t) >= 0) return true;      // 0.146.0 TOKENS (was)
        for (String t : LOG_TOKENS) if (line.indexOf(t) >= 0 && !("BATTERY_".equals(t) && strapBatteryOnly(line))) return true;      // 0.146.0 TOKENS: BATTERY_ is the test battery's token, not the strap's battery-level lines
        return false;
    }
    // 0.146.0 TOKENS begin
    /** 0.146.0: the strap's own battery names (event 3 BATTERY_LEVEL and its 'BATTERY_LEVEL pct=' line, event 63 EXTENDED_BATTERY_INFORMATION, the GET_* commands, the H10's BATTERY_TOO_LOW)
     *  hold 'BATTERY_' too: a line whose only 'BATTERY_' is one of them is not a key line by that token (~130 strap battery lines a day stay out, as before 0.146.0). Pure. */
    static final String[] STRAP_BATTERY_NAMES = { "EXTENDED_BATTERY_INFORMATION", "EXTENDED_BATTERY_INFO", "GET_BATTERY_PACK_INFO", "GET_BATTERY_LEVEL", "BATTERY_LEVEL", "BATTERY_TOO_LOW", "IGNORE_BATTERY_OPTIMIZATION" };
    static boolean strapBatteryOnly(String line) {
        String s = line; for (String n : STRAP_BATTERY_NAMES) s = s.replace(n, "");
        return s.indexOf("BATTERY_") < 0;
    }
    // 0.146.0 TOKENS end

    // was: /** The newest 3,000 link-related lines of the app's text logs in the period, oldest first. */      // 0.149.0 X (was)
    /** The link-related lines of the app's text logs in the period, oldest first: the newest KEY_DAY_BUDGET149 of each day (at most KEY_MAX149 in all), without the EVENT lines mg_strap_events.csv holds (0.149.0 X2c). */      // 0.149.0 X
    static String logKeyLines(Context app, long since) throws Exception {
        File dir = app.getExternalFilesDir(null);
        File[] fs = dir == null ? null : listed(dir);      // 0.129.0: and this run's unpacked copies of packed files
        List<File> logs = new ArrayList<>();
        if (fs != null) for (File f : fs) {
            String n = f.getName();
            if (!n.startsWith("labrador_log_") || !n.endsWith(".txt")) continue;
            if (since > 0 && f.lastModified() < since * 1000L) continue;
            logs.add(f);
        }
        Collections.sort(logs, new Comparator<File>() { @Override public int compare(File a, File b) { return b.getName().compareTo(a.getName()); } });   // newest first
        ArrayList<String> keep = new ArrayList<>();
        java.util.TreeMap<String, int[]> days149 = new java.util.TreeMap<>(); int[] ev149 = { 0 };      // 0.149.0 X: X2c: lines kept / cut per day; EVENT lines left out
        for (File f : logs) {
            ArrayList<String> mine = new ArrayList<>();
            BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8), 1 << 16);
            // was: try { String line; while ((line = r.readLine()) != null) if (isLinkLine(line)) mine.add(line.length() > 400 ? line.substring(0, 400) : line); } finally { r.close(); }      // 0.149.0 X (was)
            try { String line; while ((line = r.readLine()) != null) if (isLinkLine(line)) { if (inStrapEvents149(line, since * 1000L)) { ev149[0]++; continue; } mine.add(line.length() > 400 ? line.substring(0, 400) : line); } } finally { r.close(); }      // 0.149.0 X: X2c: an EVENT line mg_strap_events.csv holds stays out
            // was: for (int i = mine.size() - 1; i >= 0 && keep.size() < 3000; i--) keep.add(mine.get(i));      // 0.149.0 X (was)
            // was: if (keep.size() >= 3000) break;      // 0.149.0 X (was)
            if (!take149(mine, keep, days149, KEY_DAY_BUDGET149, KEY_MAX149)) break;      // 0.149.0 X: X2c (STABLE21 P3): a per-day budget, not the newest 3,000 (which covered 3.7 of 7 days)
        }
        // was: StringBuilder out = new StringBuilder("# link-related lines of the app log, oldest first (" + keep.size() + " lines)\n");      // 0.149.0 X (was)
        StringBuilder out = new StringBuilder(keyHeader149(keep.size(), days149, KEY_DAY_BUDGET149, ev149[0]) + "\n");      // 0.149.0 X: X2c: the budget, the days cut and the EVENT lines left out
        for (int i = keep.size() - 1; i >= 0; i--) out.append(keep.get(i)).append('\n');
        return out.toString();
    }

    // 0.149.0 X begin
    /** 0.149.0 (X2c, STABLE21 P3): the key lines of each day kept (newest first), and the most in one export. 7-day export of 21 Dec: the newest 3,000 lines reached back only
     *  3.7 days, and 974 of them (32 %) were EVENT lines (ids 117 / 123 / 124) that mg_strap_events.csv already holds; a day of 0.147.0 had 668 key lines. */
    static final int KEY_DAY_BUDGET149 = 1200, KEY_MAX149 = 15000;
    /** Pure: the day of a stamped log line ('yyyy-MM-dd HH:mm:ss.SSS TAB ms TAB text'), "" when it has no stamp. */
    static String keyDay149(String line) {
        return line != null && line.length() >= 10 && line.charAt(4) == '-' && line.charAt(7) == '-' && Character.isDigit(line.charAt(0)) && Character.isDigit(line.charAt(9)) ? line.substring(0, 10) : "";
    }
    /** Pure: an EVENT line that this export's mg_strap_events.csv holds (Rows.eventRow makes its row from the same log files and the same since). */
    static boolean inStrapEvents149(String line, long sinceMs) { return line != null && line.indexOf("EVENT id=") >= 0 && Rows.eventRow(line, sinceMs) != null; }
    /** Pure: one log file's key lines (oldest first) taken newest first into keep while their day has budget left and keep holds fewer than max; days: day -> {kept, cut}.
     *  false once keep is full (the caller stops reading older files). */
    static boolean take149(List<String> mineOldestFirst, List<String> keep, Map<String, int[]> days, int budget, int max) {
        for (int i = mineOldestFirst.size() - 1; i >= 0; i--) {
            if (keep.size() >= max) return false;
            String l = mineOldestFirst.get(i), d = keyDay149(l); int[] c = days.get(d); if (c == null) { c = new int[2]; days.put(d, c); }
            if (c[0] < budget) { keep.add(l); c[0]++; } else c[1]++;
        }
        return keep.size() < max;
    }
    /** Pure: the file's first line: the count (as before), the per-day budget, each day cut with its kept / all, and the EVENT lines left out. */
    static String keyHeader149(int n, Map<String, int[]> days, int budget, int eventsOut) {
        StringBuilder b = new StringBuilder("# link-related lines of the app log, oldest first (").append(n).append(" lines; each day's newest ").append(budget).append(" kept");
        int cut = 0; for (Map.Entry<String, int[]> e : days.entrySet()) if (e.getValue()[1] > 0) { b.append(cut++ == 0 ? "; days cut: " : ", ").append(e.getKey().isEmpty() ? "no date" : e.getKey()).append(' ').append(e.getValue()[0]).append(" of ").append(e.getValue()[0] + e.getValue()[1]); }
        b.append("; ").append(eventsOut).append(" EVENT lines left out: they are in mg_strap_events.csv)");
        return b.toString();
    }
    // 0.149.0 X end
    /** The raw history files (historical_bin_*.bin) in the app folder whose stamp falls in the period. */
    static List<File> rawBins(Context app, long since) {
        List<File> out = new ArrayList<>();
        File dir = app.getExternalFilesDir(null);
        File[] fs = dir == null ? null : listed(dir);      // 0.129.0: and this run's unpacked copies of packed files
        if (fs == null) return out;
        for (File f : fs) {
            String n = f.getName();
            if (!n.startsWith("historical_bin_") || !n.endsWith(".bin")) continue;
            long stamp = 0;
            try { stamp = Long.parseLong(n.substring("historical_bin_".length(), n.length() - 4)); } catch (Exception ignored) { }
            if (since > 0 && stamp > 0 && stamp < since) continue;
            out.add(f);
        }
        Collections.sort(out, new Comparator<File>() { @Override public int compare(File a, File b) { return a.getName().compareTo(b.getName()); } });
        return out;
    }

    // ------------------------------------------------------------------ per-minute summary of the per-second records (0.14.0)
    static final String MIN_HEADER = "minute_unix,minute_local,seconds,hr_mean,hr_min,hr_max,beat_intervals,skin_c_mean,cell_c_mean,steps_end,activity_max,sleep_state_mode,spo2_percent_max,b82_status_max,pulse_lock_lost_pct,optical_quality_mean,accel_step_max_g"
            + ",hr_lead7_mean,lock_held_s,cadence_b59";      // 0.140.0: three columns at the very end (nothing else moves)

    /** One minute of per-second records. Pure apart from the formatter; tested on the logged R18 fixture. */
    static final class Minutes {
        private final SimpleDateFormat lf = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US);
        long minute = -1;
        int n, hrN, hrMin, hrMax, rr, act, spo2, stat, lost, opt, skinN, steps;
        double hrSum, skinSum, cellSum, acc;
        int[] st = new int[4];
        double leadSum; int leadN, cadN; double[] cad = new double[64];      // 0.140.0: hr_lead7_mean, cadence_b59

        void reset(long m) { minute = m; n = 0; hrN = 0; hrMin = 999; hrMax = 0; rr = 0; act = 0; spo2 = 0; stat = 0; lost = 0; opt = 0; skinN = 0; steps = 0; hrSum = 0; skinSum = 0; cellSum = 0; acc = 0; st = new int[4];
            leadSum = 0; leadN = 0; cadN = 0; }

        /** 0.140.0: the heart rate (byte 22) of the record 7 s after one of this minute's seconds (the strap heart rate re-timed by its measured 7-s lag). */
        void lead(int hr) { leadSum += hr; leadN++; }

        /** 0.140.0: a second whose step counter (u16 at 57) rose: its step interval byte 59 (x 0.00502 s) as steps a minute, 60 / (b59 x 0.00502); 0 is skipped.
         *  Review 140 (L1): 255 and above too (u16 at 59 as R18Codec's step_interval; = byte 59 while byte 60 is 0): 255 piles up on rising seconds (INFERRED a cap, >= 1.28 s). */
        void cadence(byte[] f) {
            int b = R18Codec.u16(f, 59);
            if (b <= 0 || b >= 255) return;
            if (cadN == cad.length) cad = Arrays.copyOf(cad, cadN * 2);
            cad[cadN++] = 60.0 / (b * 0.00502);
        }

        /** 0.140.0: the median of the first n values (the mean of the middle two for an even n). */
        static double median(double[] v, int n) {
            double[] c = Arrays.copyOf(v, n); Arrays.sort(c);
            return n % 2 == 1 ? c[n / 2] : (c[n / 2 - 1] + c[n / 2]) / 2.0;
        }

        void add(byte[] f) {
            int hr = R18Codec.hr(f);
            if (hr > 0) { hrSum += hr; hrN++; hrMin = Math.min(hrMin, hr); hrMax = Math.max(hrMax, hr); }
            rr += Math.min(R18Codec.u8(f, 23), 4);
            if ((byte) R18Codec.u8(f, 108) == -128) lost++;
            opt += R18Codec.u8(f, 40);
            if (R18Codec.skinOk(f)) { skinSum += R18Codec.skinC(f); skinN++; }
            cellSum += R18Codec.i16(f, 69) / 10.0;
            steps = R18Codec.steps(f);
            act = Math.max(act, R18Codec.u8(f, 63));
            st[R18Codec.state(f)]++;
            int b82 = R18Codec.u8(f, 82);
            if (b82 >= 80 && b82 <= 100) spo2 = Math.max(spo2, b82); else if (b82 > 0) stat = Math.max(stat, b82);   // 80-100 = a percentage; anything else is a status code
            acc = Math.max(acc, R18Codec.f32(f, 41));
            n++;
        }

        String row() {
            if (n == 0) return "";
            int mode = 0;
            for (int i = 1; i < 4; i++) if (st[i] > st[mode]) mode = i;
            Locale L = Locale.US;
            return minute * 60L + "," + lf.format(new Date(minute * 60000L)) + "," + n + ","
                    + (hrN > 0 ? String.format(L, "%.1f", hrSum / hrN) : "") + "," + (hrN > 0 ? hrMin : "") + "," + (hrN > 0 ? hrMax : "") + "," + rr + ","
                    + (skinN > 0 ? String.format(L, "%.2f", skinSum / skinN) : "") + "," + String.format(L, "%.1f", cellSum / n) + "," + steps + "," + act + "," + mode + "," + (spo2 > 0 ? spo2 : "") + "," + (stat > 0 ? stat : "") + ","
                    + String.format(L, "%.0f", 100.0 * lost / n) + "," + String.format(L, "%.0f", opt / (double) n) + "," + String.format(L, "%.4f", acc)
                    + "," + (leadN > 0 ? String.format(L, "%.1f", leadSum / leadN) : "") + "," + (n - lost) + "," + (cadN > 0 ? String.format(L, "%.1f", median(cad, cadN)) : "") + "\n";      // 0.140.0
        }
    }

    /** 0.140.0: the minutes pass over records in time order (one Minutes per minute). A minute's row is written once a record 7 s or more past its end has come, or at end(),
     *  because its hr_lead7_mean takes the heart rates of the 7 s after it; rows stay in time order and the first 17 columns are as before. Pure apart from Minutes' formatter. */
    static final class MinutePass {
        private final Appendable out;
        private Minutes m = new Minutes(), pend;
        private final long[] sec = new long[16];                  // the seconds of the newest records by ts & 15: was there a record 7 s before this one?
        private long prevTs = Long.MIN_VALUE;
        private int prevSteps = -1;
        long rows = 0;

        MinutePass(Appendable out) { this.out = out; Arrays.fill(sec, Long.MIN_VALUE); }

        /** One per-second record (R18Codec.isR18), oldest first; true when it starts a new minute. */
        boolean rec(byte[] f) throws java.io.IOException {
            long ts = R18Codec.ts(f), min = ts / 60L;
            if (pend != null && ts - 7L >= (pend.minute + 1L) * 60L) { emit(pend); pend = null; }
            boolean next = min != m.minute;
            if (next) {
                if (pend != null) emit(pend);
                Minutes t = pend != null ? pend : new Minutes();
                pend = m; m = t; m.reset(min);
            }
            int hr = R18Codec.hr(f);
            if (hr > 0 && sec[(int) ((ts - 7L) & 15L)] == ts - 7L) {
                long tm = (ts - 7L) / 60L;
                if (tm == m.minute) m.lead(hr); else if (pend != null && tm == pend.minute) pend.lead(hr);
            }
            int st = R18Codec.steps(f);
            boolean rose = prevSteps >= 0 && ts > prevTs && ts - prevTs <= 2L && st > prevSteps;
            m.add(f);
            if (rose) m.cadence(f);
            prevSteps = st; prevTs = ts; sec[(int) (ts & 15L)] = ts;
            return next;
        }

        void end() throws java.io.IOException { if (pend != null) emit(pend); pend = null; emit(m); m = new Minutes(); }

        private void emit(Minutes x) throws java.io.IOException { String r = x.row(); if (!r.isEmpty()) { out.append(r); rows++; } }
    }

    static String r18Minutes(SQLiteDatabase db, long since) {
        StringBuilder out = new StringBuilder();
        try { r18Minutes(db, since, out, null, null); } catch (java.io.IOException e) { throw new RuntimeException(e); }
        return out.toString();
    }

    // 0.151.1 DATAFIX begin
    private static List<TodayModel.NightStat> storedNights1511(Context app, long since) { try { return since <= 0L ? null : DayLog.nightStats(app); } catch (Throwable t) { return null; } }

    /** The records from the first day's 04:00 to since, to the day pass only (never to the minutes or the record count). */
    static void feedDayStart1511(SQLiteDatabase db, long since, DayLoad dl) {
        long d0 = DayLoad.exportDay0(since);
        if (since <= 0L || d0 >= since) return;
        Cursor q = db.rawQuery("SELECT rec FROM r18 WHERE ts >= ? AND ts < ? ORDER BY ts", new String[] { String.valueOf(d0), String.valueOf(since) });
        try {
            while (q.moveToNext()) {
                byte[] f = q.getBlob(0);
                if (f == null || !R18Codec.isR18(f)) continue;
                dl.add(R18Codec.ts(f), R18Codec.hr(f), R18Codec.steps(f), R18Codec.u8(f, 63), R18Codec.f32(f, 41));
            }
        } finally { q.close(); }
    }
    // 0.151.1 DATAFIX end
    /** 0.123.0: the minutes written row by row into out (nothing held); dl (null = none) gets every record for mg_day_load.csv in the same pass. {minute rows, records}. */
    static long[] r18Minutes(SQLiteDatabase db, long since, Appendable out, DayLoad dl, Progress pg) throws java.io.IOException {
        out.append(MIN_HEADER).append('\n');
        MinutePass mp = new MinutePass(out);      // 0.140.0
        long recs = 0;
        long[] lohi = pg == null ? null : r18Span(db);
        if (lohi != null && since > lohi[0]) lohi[0] = since;
        if (dl != null) feedDayStart1511(db, since, dl);      // 0.151.1 DATAFIX
        Cursor q = db.rawQuery("SELECT rec FROM r18 WHERE ts >= ? ORDER BY ts", new String[] {String.valueOf(Math.max(0L, since))});
        try {
            while (q.moveToNext()) {
                byte[] f = q.getBlob(0);
                if (f == null || !R18Codec.isR18(f)) continue;
                long ts = R18Codec.ts(f);
                if (mp.rec(f) && pg != null && (mp.rows & 0x3FF) == 0) pg.pct(pctOf(ts, lohi));
                recs++;
                if (dl != null) dl.add(ts, R18Codec.hr(f), R18Codec.steps(f), R18Codec.u8(f, 63), R18Codec.f32(f, 41));
            }
        } finally { q.close(); }
        mp.end();
        return new long[] {mp.rows, recs};
    }


    /** 0.120.0 (SL11c): sinceSec = the export window (0 = all). A night that ends before it is counted but not staged (filterSince drops its row; sleep stager V3,
     *  now the main estimate, takes a second or so a night on a phone); nights in the window are staged as the Rest page stages them (H10 beats, phone light).
     *  0.123.0 (EXPORTFIX): a cluster whose window ends before sinceSec is not even analysed (its night ends before it too); a night whose row is in the export_night
     *  cache with the same records, H10 files, phone light, night rule, row version and time zone is not analysed or staged again (46 nights took most of an All-data
     *  export: about 2 s each on a phone). */
    private static String nights(Context app, SQLiteDatabase db, StringBuilder info, long sinceSec) { return nights(app, db, info, sinceSec, NO_PROGRESS); }

    /** 0.123.0: bump when a nights row changes for the same inputs (the cache then works every night out again once). */
    static final int NIGHT_ROW_VER = 1;

    static boolean nightTable(SQLiteDatabase db) {
        try { db.execSQL("CREATE TABLE IF NOT EXISTS export_night (bed INTEGER PRIMARY KEY, n_rec INTEGER, bed_ts INTEGER, end_ts INTEGER, sig TEXT, row TEXT, rec TEXT)"); } catch (Throwable t) { return false; }
        try { db.rawQuery("SELECT rec FROM export_night LIMIT 0", null).close(); } catch (Throwable t) {      // 0.123.0 (INT123 merge): a table made without rec gets it
            try { db.execSQL("ALTER TABLE export_night ADD COLUMN rec TEXT"); } catch (Throwable t2) { return false; }
        }
        return true;
    }

    /** 0.123.0 (INT123 merge): a cached recovery triple 'score,rule,cover' is usable when present and made under the recovery rule in use (v1 / v2: the Research switch). */
    static boolean recCached(String rec) {
        if (rec == null) return false;
        String[] p = rec.split(",", -1);
        return p.length == 3 && p[1].equals(RingRules.recoveryRule());
    }

    /** REV123: the recovery triple 'score,rule,cover' (score "" when not worked out). */
    static String recText(double[] rc, double coverPct) { return (rc == null ? "" : Rows.num(rc[0], 0)) + "," + RingRules.recoveryRule() + "," + Rows.num(coverPct, 1); }

    /** REV123: the triple of a STORED night (its DayLog.nightStats stat against the stored nights before it, as the Recovery ring and Trends read it); null when the night is not stored. */
    static String recStored(TodayModel.NightStat s, List<TodayModel.NightStat> base) { return s == null ? null : recText(TodayModel.recoveryNow(s, base), s.cover); }

    /** Pure: the key of a cached night row besides its records: row version, night rule, time zone, the H10 files V3 would read (H10Hrv.beatsBetween's choice) and the
     *  phone light readings in bed - 10 min .. end + 10 min. */
    static String nightSig(File[] fs, long luxN, long bedTs, long endTs, String tz) {
        long from = bedTs - 600L, to = endTs + 600L, sig = 17L;
        List<File> h = new ArrayList<>();
        if (fs != null) for (File f : fs) { String n = f.getName(); long st = H10Hrv.stamp(n); if (n.startsWith("h10_rr_") && n.endsWith(".csv") && f.lastModified() / 1000L >= from && (st == 0 || st <= to)) h.add(f); }
        Collections.sort(h);
        for (File f : h) sig = NightHrvCheck.sigStep(sig, f.getName(), f.length(), f.lastModified());
        return NIGHT_ROW_VER + "|" + DayLog.NIGHT_RULE + "|" + tz + "|" + sig + "|" + luxN;
    }

    private static long luxCount(SQLiteDatabase db, long bedTs, long endTs) {
        Cursor q = db.rawQuery("SELECT COUNT(*) FROM events WHERE kind = 'phone' AND ms BETWEEN ? AND ?", new String[] {String.valueOf((bedTs - 600L) * 1000L), String.valueOf((endTs + 600L) * 1000L)});
        try { return q.moveToFirst() ? q.getLong(0) : 0L; } finally { q.close(); }
    }

    private static String nights(Context app, SQLiteDatabase db, StringBuilder info, long sinceSec, Progress pg) { return nights(app, db, info, sinceSec, pg, null); }

    /** 0.123.0 (RINGBUILD; INT123 merge): recCols (may be null) gets bed_unix -> "recovery,rule,beat_cover_pct" for each exported night (Rows.REC_COLS), worked out with the
     *  night or read from the export_night cache with its row. */
    private static String nights(Context app, SQLiteDatabase db, StringBuilder info, long sinceSec, Progress pg, java.util.Map<String, String> recCols) {
        List<TodayModel.NightStat> recBase = null;
        if (recCols != null) { try { RingRules.read(app); recBase = DayLog.nightStats(app); } catch (Throwable ignored) { recBase = null; } }      // 0.123.0 (RINGBUILD): the stored nights (cached) as the recovery baseline
        final boolean wantRec = recCols != null && recBase != null;
        final java.util.Map<Long, TodayModel.NightStat> storedBy = new java.util.HashMap<>();      // REV123: bed (cluster start) -> stored stat
        if (wantRec) for (TodayModel.NightStat s : recBase) storedBy.put(s.bed, s);
        Cursor q = db.rawQuery("SELECT ts FROM r18 WHERE state = 2 ORDER BY ts", null);
        long[] st = new long[4096]; int ns = 0;
        try { while (q.moveToNext()) { if (ns == st.length) st = Arrays.copyOf(st, 2 * ns); st[ns++] = q.getLong(0); } } finally { q.close(); }
        st = Arrays.copyOf(st, ns);
        List<long[]> cl = SleepNight.clusters(st, DayLog.gapStates(db));      // 0.105.1
        st = null;
        StringBuilder b = new StringBuilder(Rows.NIGHTS_HEADER).append('\n');
        SimpleDateFormat day = new SimpleDateFormat("yyyy-MM-dd", Locale.US), mm = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US);
        int rows = 0, cached = 0, worked = 0;
        boolean cache = nightTable(db);
        File dir = app.getExternalFilesDir(null);
        File[] fs = dir == null ? null : dir.listFiles();
        String tz = java.util.TimeZone.getDefault().getID();
        for (int ci = 0; ci < cl.size(); ci++) {
            long[] cc = cl.get(ci);
            pg.pct(100 * ci / Math.max(1, cl.size()));
            if (sinceSec > 0 && cc[1] + 600L < sinceSec) { rows++; continue; }   // 0.123.0: the window ends before the period, so does the night: not analysed
            if (cache) {
                try {
                    Cursor cq = db.rawQuery("SELECT n_rec, bed_ts, end_ts, sig, row, rec FROM export_night WHERE bed = ?", new String[] {String.valueOf(cc[0])});
                    String row = null;
                    try {
                        if (cq.moveToFirst()) {
                            long nRec = cq.getLong(0), bt = cq.getLong(1), et = cq.getLong(2);
                            Cursor nq = db.rawQuery("SELECT COUNT(*) FROM r18 WHERE ts BETWEEN ? AND ?", new String[] {String.valueOf(cc[0] - 7200L), String.valueOf(cc[1] + 600L)});
                            long now;
                            try { now = nq.moveToFirst() ? nq.getLong(0) : -1L; } finally { nq.close(); }
                            String rec = cq.isNull(5) ? null : cq.getString(5);      // 0.123.0 (INT123 merge): RINGBUILD's recovery triple kept with the row
                            if (now == nRec && nightSig(fs, luxCount(db, bt, et), bt, et, tz).equals(cq.getString(3)) && (!wantRec || recCached(rec))) {
                                row = sinceSec > 0 && et < sinceSec ? "" : cq.getString(4);
                                if (wantRec && !row.isEmpty()) { String fresh = recStored(storedBy.get(cc[0]), recBase); recCols.put(String.valueOf(bt), fresh != null ? fresh : rec); }      // REV123: a stored night's score is worked out again (an earlier night may have changed)
                            }
                        }
                    } finally { cq.close(); }
                    if (row != null) { if (!row.isEmpty()) b.append(row).append('\n'); rows++; cached++; continue; }
                } catch (Throwable ignored) { }
            }
            List<byte[]> recs = recsBetween(db, cc[0] - 7200L, cc[1] + 600L);
            SleepNight.Night n = SleepNight.analyse(recs);
            if (n == null) continue;
            if (sinceSec > 0 && n.endTs < sinceSec) { rows++; continue; }          // 0.120.0: outside the window, its row is dropped below: not staged
            int nRec = recs.size();
            recs = null;
            List<byte[]> nr = recsBetween(db, n.bedTs - 600L, n.endTs + 600L);
            HealthModel.Data d = new HealthModel.Data();
            List<double[]> h10 = null; long[] luxT = null; double[] lux = null;
            if (HealthModel.V3_MAIN) {                                             // 0.120.0 (SL11c): the Rest page's V3 inputs, so the file matches the screen
                Object[] lx = HealthModel.phoneLux(db, n.bedTs - 600L, n.endTs + 600L); luxT = (long[]) lx[0]; lux = (double[]) lx[1];
                try { h10 = H10Hrv.beatsBetween(app, n.bedTs - 600L, n.endTs + 600L); } catch (Throwable ignored) { }
            }
            Stager2Night.remember(app);      // 0.149.0 S: the context for STAGER2's model file (strap-only nights are staged by STAGER2, as on the screens)
            HealthModel.stagesForExport(nr, n.bedTs, n.endTs, d, h10, luxT, lux, n);      // 0.121.0: the p60 rule on n (asleep, efficiency, WASO, woke), stages follow it
            nr = null;
            Spo2.Summary sp = n.spo2;                                              // 0.122.0: the night's own (Spo2's rule over the p60 asleep seconds)
            String recTxt = null;
            if (wantRec) {                                                         // 0.123.0 (RINGBUILD): THE recovery of this night against the stored nights before it
                try { recTxt = recStored(storedBy.get(cc[0]), recBase);      // REV123: a stored night as the screens read it; else its own stat keyed by the cluster start (never its own baseline)
                      if (recTxt == null) { TodayModel.NightStat own = TodayModel.statOf(n, sp); own.bed = cc[0]; recTxt = recText(TodayModel.recoveryNow(own, recBase), n.beatCoverPct); }
                      recCols.put(String.valueOf(n.bedTs), recTxt); } catch (Throwable ignored) { }
            }
            int solid = 0;
            for (boolean s : d.binSure) if (s) solid++;
            StringBuilder r = new StringBuilder(260);
            r.append(day.format(new Date(n.endTs * 1000L))).append(',').append(mm.format(new Date(n.bedTs * 1000L))).append(',')
                    .append(mm.format(new Date(n.endTs * 1000L))).append(',').append(n.bedTs).append(',').append(n.endTs).append(',')
                    .append(Rows.num(n.tstH, 2)).append(',').append(Rows.num(n.tibH, 2)).append(',').append(Rows.num(n.effPct, 0)).append(',')
                    .append(Rows.num(n.hrLow5, 1)).append(',').append(Rows.num(n.hrMean, 1)).append(',').append(Rows.num(n.rmssd, 1)).append(',')
                    .append(Rows.num(n.skinMedian, 2)).append(',').append(Rows.num(n.brMedian, 1)).append(',').append(n.restless.size()).append(',')
                    .append(sp == null ? "" : String.valueOf(sp.windows)).append(',').append(sp == null || sp.median < 0 ? "" : String.valueOf(sp.median)).append(',')
                    .append(sp == null || sp.min < 0 ? "" : String.valueOf(sp.min)).append(',').append(sp == null || sp.max < 0 ? "" : String.valueOf(sp.max)).append(',')
                    .append(Math.round(d.stageSecs[HealthModel.WAKE] / 60.0)).append(',').append(Math.round(d.stageSecs[HealthModel.LIGHT] / 60.0)).append(',')
                    .append(Math.round(d.stageSecs[HealthModel.DEEP] / 60.0)).append(',').append(Math.round(d.stageSecs[HealthModel.REM] / 60.0)).append(',')
                    .append(solid).append(',').append(d.binSure.length).append(',').append(Rows.num(nRec / 3600.0, 2)).append(",app,")
                    .append(Rows.num(n.wasoMin, 0)).append(',').append(n.woke5 < 0 ? "" : String.valueOf(n.woke5)).append(',').append(Rows.num(n.stagerWakeMin, 1)).append(',')
                    .append(Rows.num(n.hrLow5Old, 1));      // 0.122.0: OLD_RHR_COL
            b.append(r).append('\n');
            rows++; worked++;
            if (cache) {
                try {
                    ContentValues v = new ContentValues();
                    v.put("bed", cc[0]); v.put("n_rec", nRec); v.put("bed_ts", n.bedTs); v.put("end_ts", n.endTs);
                    v.put("sig", nightSig(fs, luxCount(db, n.bedTs, n.endTs), n.bedTs, n.endTs, tz)); v.put("row", r.toString());
                    if (recTxt != null) v.put("rec", recTxt); else v.putNull("rec");      // 0.123.0 (INT123 merge)
                    db.insertWithOnConflict("export_night", null, v, SQLiteDatabase.CONFLICT_REPLACE);
                } catch (Throwable ignored) { }
            }
        }
        info.append("nights,").append(rows).append('\n');
        if (cached > 0) info.append("nights_from_cache,").append(cached).append('\n');      // 0.123.0 (only when the cache served a night: a first export reads as before)
        return b.toString();
    }

    private static List<byte[]> recsBetween(SQLiteDatabase db, long from, long to) {
        List<byte[]> recs = new ArrayList<>();
        Cursor r = db.rawQuery("SELECT rec FROM r18 WHERE ts BETWEEN ? AND ? ORDER BY ts", new String[] {String.valueOf(from), String.valueOf(to)});
        try { while (r.moveToNext()) recs.add(r.getBlob(0)); } finally { r.close(); }
        return recs;
    }

    private static void scanBins(Context app, SQLiteDatabase db, final long since, final long now, ExportSink sink, StringBuilder info, final Progress pg) throws Exception {
        File dir = app.getExternalFilesDir(null);
        if (dir == null) return;
        File[] fs = listed(dir);      // 0.129.0: and this run's unpacked copies of packed files
        if (fs == null) return;
        List<File> bins = new ArrayList<>();
        long total = 0;
        for (File f : fs) {
            String n = f.getName();
            if (!n.startsWith("historical_bin_") || !n.endsWith(".bin")) continue;
            long stamp = 0;
            try { stamp = Long.parseLong(n.substring("historical_bin_".length(), n.length() - 4)); } catch (Exception ignored) { }
            if (since > 0 && stamp > 0 && stamp < since) continue;
            bins.add(f);
            total += f.length();
        }
        Collections.sort(bins, new Comparator<File>() {
            @Override public int compare(File a, File b) { return a.getName().compareTo(b.getName()); }
        });
        // 0.123.0: rows kept as ASCII bytes (half the memory of Strings) and written straight into the export, not built into one text
        final TreeMap<Long, byte[]> v16 = new TreeMap<>();
        final TreeMap<Long, byte[]> v26 = new TreeMap<>();
        final TreeMap<Long, byte[]> v16raw = new TreeMap<>();   // newest 4,000 stored-ECG frames, for the real-frame fixture
        int binErr = 0; long binBytes = 0;
        for (File f : bins) {
            binBytes += f.length();
            try {                                                   // 0.52.1: read in pieces (R18Codec.scanFile); one bad or huge file no longer ends the export
            R18Codec.scanFile(f, new R18Codec.Visitor() {
                @Override public void frame(byte[] fr) {
                    if (R18Codec.u8(fr, 8) != 47) return;
                    long ts = R18Codec.ts(fr);
                    if (ts < 1700000000L || ts > now + 86400L || (since > 0 && ts < since)) return;
                    if (Rows.isV16(fr)) {
                        if (!v16.containsKey(ts)) v16.put(ts, Rows.v16(fr).getBytes(StandardCharsets.ISO_8859_1));
                        if (!v16raw.containsKey(ts)) { v16raw.put(ts, fr.clone()); if (v16raw.size() > 4000) v16raw.remove(v16raw.firstKey()); }
                    } else if (Rows.isV26(fr)) {
                        long key = ts * 65536L + Rows.u16(fr, 21);
                        if (!v26.containsKey(key)) v26.put(key, Rows.v26(fr).getBytes(StandardCharsets.ISO_8859_1));
                    }
                }
            }, 4 << 20, WANT_16_26);
            } catch (Throwable t) { binErr++; info.append("error_history_file,").append(Rows.q(f.getName() + ": " + t)).append('\n'); }
            pg.pct(total <= 0 ? 0 : (int) (90L * binBytes / total));
        }
        info.append("history_bytes_read,").append(binBytes).append('\n'); if (binErr > 0) info.append("history_files_failed,").append(binErr).append('\n');
        info.append("history_files_read,").append(bins.size()).append('\n');
        ExportSink.Part p = sink.part("mg_ecg_status.csv");
        try { p.write(Rows.V16_HEADER); p.write("\n"); for (byte[] s : v16.values()) { p.write(new String(s, StandardCharsets.ISO_8859_1)); p.write("\n"); } } finally { p.close(); }
        info.append("v16_rows,").append(v16.size()).append('\n');
        v16.clear();
        try {
            String[] fxo = Fixture.build(v16raw);
            if (fxo[0] != null) { sink.put("mg_r16_fixture.json", fxo[0]); sink.put("mg_r16_fixture_hex.txt", fxo[1]); }
            info.append("r16_fixture,").append(Rows.q(fxo[2])).append('\n');
        } catch (Throwable t) { sink.abort(); info.append("error_r16_fixture,").append(Rows.q(String.valueOf(t))).append('\n'); }

        // 0.53.3: the pulse packets are joined with the per-second heart rate WITHOUT holding every second in memory. Until 0.53.2 a HashMap with one entry per second between the first and the last packet
        // (1.7 million seconds on 12 Nov, about 160 MB) filled the 192 MB heap: OutOfMemoryError in this step, no pulse-packet file in the export (export_info error_bins, decode log 165).
        v16raw.clear();
        if (!v26.isEmpty()) {
            long lo = v26.firstKey() / 65536L, hi = v26.lastKey() / 65536L;
            Cursor q = null;
            try {
                if (db != null) q = db.rawQuery("SELECT ts, hr, substr(rec,107,2), substr(rec,109,2) FROM r18 WHERE ts BETWEEN ? AND ? ORDER BY ts", new String[] {String.valueOf(lo), String.valueOf(hi)});
                final Cursor qf = q; final boolean[] has = { q != null && q.moveToNext() };
                joinV26(v26, new SecondSource() {
                    @Override public boolean next() { has[0] = qf != null && qf.moveToNext(); return has[0]; }
                    @Override public boolean valid() { return has[0]; }
                    @Override public long ts() { return qf.getLong(0); }
                    @Override public long hr() { return qf.getLong(1); }
                    @Override public long det() { byte[] d1 = qf.getBlob(2); return d1 != null && d1.length >= 2 ? ((d1[0] & 0xff) | ((d1[1] & 0xff) << 8)) : -1; }
                    @Override public long p8() { byte[] d2 = qf.getBlob(3); return d2 != null && d2.length >= 2 ? d2[0] : -999; }
                    @Override public long p9() { byte[] d2 = qf.getBlob(3); return d2 != null && d2.length >= 2 ? d2[1] : -999; }
                }, sink);
            } finally { if (q != null) q.close(); }
        }
        pg.pct(100);
        info.append("v26_rows,").append(v26.size()).append('\n');
    }

    /** 0.123.0: the history frames the export reads: record type 47, layout 16 (1,584 B, stored ECG) or 26 (88 B, pulse packet); the visitor's own tests decide as before. */
    static final R18Codec.Select WANT_16_26 = new R18Codec.Select() {
        @Override public boolean want(byte[] d, int off, int len) { return len > 9 && (d[off + 8] & 0xff) == 47 && ((len == 1584 && d[off + 9] == 16) || (len == 88 && d[off + 9] == 26)); }
    };

    /** One per-second record source in time order (the r18 table). Pure interface so that the join can be tested without a database. */
    interface SecondSource { boolean next(); boolean valid(); long ts(); long hr(); long det(); long p8(); long p9(); }

    // 0.147.0 SXCOLS begin
    /** 0.147.0 (AUDIT-DECODE S21): ',b106,b107' from r18_det106 (= byte 106 + 256 x byte 107 of the record): two separate bytes, slot B and slot A (each 8 x the green photocurrent, uA;
     *  OPTICAL 4); ',,' when the record had no such bytes (det < 0). Pure. */
    static String b106107(long det) { return det < 0 ? ",," : "," + (det & 0xFF) + "," + ((det >> 8) & 0xFF); }
    // 0.147.0 SXCOLS end
    static final int V26_PART_ROWS = 20000;

    /** Joins the packet rows (key = ts x 65536 + counter, ascending) with the per-second source (ascending ts, positioned on its first row) and puts the CSV into [files]: one file mg_v26.csv, or mg_v26_p1.csv, mg_v26_p2.csv ...
     *  of 20,000 rows each, so no single string needs a big contiguous allocation. */
    static void joinV26(java.util.TreeMap<Long, String> v26, SecondSource src, Map<String, String> files) {
        int total = v26.size(), nparts = (total + V26_PART_ROWS - 1) / V26_PART_ROWS, rows = 0, part = 0;
        StringBuilder b = new StringBuilder(Rows.V26_HEADER).append('\n');
        for (Map.Entry<Long, String> e : v26.entrySet()) {
            long ts = e.getKey() / 65536L;
            while (src.valid() && src.ts() < ts) src.next();
            b.append(e.getValue());
            // was: if (src.valid() && src.ts() == ts) b.append(',').append(src.hr()).append(',').append(src.det()).append(',').append(src.p8()).append(',').append(src.p9()).append('\n');      // 0.147.0 SXCOLS (was)
            if (src.valid() && src.ts() == ts) b.append(',').append(src.hr()).append(',').append(src.det()).append(',').append(src.p8()).append(',').append(src.p9()).append(b106107(src.det())).append('\n');      // 0.147.0 SXCOLS: SXCOLS
            // was: else b.append(",,,,\n");      // 0.147.0 SXCOLS (was)
            else b.append(",,,,,,\n");      // 0.147.0 SXCOLS: SXCOLS: two more empty columns
            rows++;
            if (rows % V26_PART_ROWS == 0 || rows == total) { part++; files.put(nparts == 1 ? "mg_v26.csv" : "mg_v26_p" + part + ".csv", b.toString()); b = new StringBuilder(Rows.V26_HEADER).append('\n'); }
        }
    }

    /** 0.123.0: the same join written straight into the export (same file names and parts, same rows). */
    static void joinV26(java.util.TreeMap<Long, byte[]> v26, SecondSource src, ExportSink sink) throws Exception {
        int total = v26.size(), nparts = (total + V26_PART_ROWS - 1) / V26_PART_ROWS, rows = 0, part = 0;
        ExportSink.Part p = null;
        StringBuilder b = new StringBuilder(200);
        try {
            for (Map.Entry<Long, byte[]> e : v26.entrySet()) {
                if (p == null) { part++; p = sink.part(nparts == 1 ? "mg_v26.csv" : "mg_v26_p" + part + ".csv"); p.write(Rows.V26_HEADER); p.write("\n"); }
                long ts = e.getKey() / 65536L;
                while (src.valid() && src.ts() < ts) src.next();
                b.setLength(0);
                b.append(new String(e.getValue(), StandardCharsets.ISO_8859_1));
                // was: if (src.valid() && src.ts() == ts) b.append(',').append(src.hr()).append(',').append(src.det()).append(',').append(src.p8()).append(',').append(src.p9()).append('\n');      // 0.147.0 SXCOLS (was)
                if (src.valid() && src.ts() == ts) b.append(',').append(src.hr()).append(',').append(src.det()).append(',').append(src.p8()).append(',').append(src.p9()).append(b106107(src.det())).append('\n');      // 0.147.0 SXCOLS: SXCOLS
                // was: else b.append(",,,,\n");      // 0.147.0 SXCOLS (was)
                else b.append(",,,,,,\n");      // 0.147.0 SXCOLS: SXCOLS: two more empty columns
                p.write(b.toString());
                rows++;
                if (rows % V26_PART_ROWS == 0 || rows == total) { p.close(); p = null; }
            }
        } finally { if (p != null) p.close(); }
    }

    private static void events(Context app, long since, ExportSink sink, StringBuilder info, Progress pg) throws Exception {
        File dir = app.getExternalFilesDir(null);
        if (dir == null) return;
        File[] fs = listed(dir);      // 0.129.0: and this run's unpacked copies of packed files
        if (fs == null) return;
        List<File> logs = new ArrayList<>();
        for (File f : fs) {
            String n = f.getName();
            if (!n.startsWith("labrador_log_") || !n.endsWith(".txt")) continue;
            if (since > 0 && f.lastModified() < since * 1000L) continue;
            logs.add(f);
        }
        Collections.sort(logs, new Comparator<File>() {
            @Override public int compare(File a, File b) { return a.getName().compareTo(b.getName()); }
        });
        int rows = 0, k = 0, dbRows = 0;
        java.util.Set<String> seen = new java.util.HashSet<>();                 // 0.140.0: the keys of the log rows written, so daylog.db adds only what the log lacks
        Map<Integer, String> names = new HashMap<>();
        ExportSink.Part p = sink.part("mg_strap_events.csv");                   // 0.123.0: each row written as it is found
        try {
            p.write(Rows.EVENT_HEADER); p.write("\n");
            for (File f : logs) {
                BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8), 1 << 16);
                try {
                    String line;
                    while ((line = r.readLine()) != null) {
                        if (line.indexOf("EVENT id=") < 0 && line.indexOf("RECORDING_COMPLETE raw=") < 0) continue;
                        String row = Rows.eventRow(line, since * 1000L);
                        if (row == null) continue;
                        p.write(row); p.write("\n");
                        rows++;
                        Rows.noteEvent(row, seen, names);                       // 0.140.0
                    }
                } finally { r.close(); }
                pg.pct(100 * ++k / Math.max(1, logs.size()));
            }
            dbRows = dbEvents(app, since, p, seen, names);                      // 0.140.0: then the stored events no log row holds (log packed, cut or never written)
        } finally { p.close(); }
        info.append("log_files_read,").append(logs.size()).append('\n').append("event_rows,").append(rows).append('\n').append("event_rows_db,").append(dbRows).append('\n');
    }

    /** 0.140.0: the rows of daylog.db table strap_events stored from phone time since (seconds; 0 = all) that no log row of this export holds (Rows.dbSeen), strap time order,
     *  as Rows.dbEventRow. The table is read as it is (nothing created or changed); no table yet = no rows. */
    private static int dbEvents(Context app, long since, ExportSink.Part p, java.util.Set<String> seen, Map<Integer, String> names) throws java.io.IOException {
        int n = 0;
        Cursor q;
        try { q = DayLog.db(app).rawQuery("SELECT ts, id, ms, inner, dec FROM strap_events WHERE ms >= ? ORDER BY ts, id", new String[] {String.valueOf(Math.max(0L, since) * 1000L)}); }
        catch (RuntimeException e) { return 0; }
        try {
            while (q.moveToNext()) {
                long ts = q.getLong(0), ms = q.getLong(2); int id = q.getInt(1); String in = q.getString(3), dec = q.getString(4);
                if (Rows.dbSeen(seen, id, ts, in, dec)) continue;
                String nm = names.get(id);
                p.write(Rows.dbEventRow(ms, ts, id, nm != null ? nm : StrapEvents.name(id), in, dec)); p.write("\n");      // review 140 M6: the strap's own clock for a phone-time row
                n++;
            }
        } finally { q.close(); }
        return n;
    }

    // ------------------------------------------------------------------ writing into Download/MGsummary
    private static Uri writeDownload(Context c, String name, String text) throws Exception {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        if (Build.VERSION.SDK_INT >= 29) {
            ContentResolver cr = c.getContentResolver();
            String rel = "Download/" + FOLDER + "/";
            try {
                cr.delete(MediaStore.Downloads.EXTERNAL_CONTENT_URI, MediaStore.MediaColumns.RELATIVE_PATH + "=? AND " + MediaStore.MediaColumns.DISPLAY_NAME + "=?", new String[] {rel, name});
            } catch (Throwable ignore) { }
            ContentValues v = new ContentValues();
            v.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
            v.put(MediaStore.MediaColumns.MIME_TYPE, "text/csv");
            v.put(MediaStore.MediaColumns.RELATIVE_PATH, rel);
            v.put(MediaStore.MediaColumns.IS_PENDING, 1);
            Uri u = cr.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
            if (u == null) throw new Exception("could not create " + name);
            OutputStream os = cr.openOutputStream(u);
            if (os == null) throw new Exception("could not open " + name);
            try { os.write(bytes); } finally { os.close(); }
            ContentValues done = new ContentValues();
            done.put(MediaStore.MediaColumns.IS_PENDING, 0);
            cr.update(u, done, null, null);
            return u;
        }
        File dir = c.getExternalFilesDir(null);
        if (dir == null) throw new Exception("no storage folder");
        java.io.FileOutputStream os = new java.io.FileOutputStream(new File(dir, name));
        try { os.write(bytes); } finally { os.close(); }
        return null;
    }
}
