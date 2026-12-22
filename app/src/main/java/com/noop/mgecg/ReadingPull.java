package com.noop.mgecg;

// FILE VERSION 0.148.0 (21 Dec 2026): (L) newZip148 / finishZip148: package entries to the Full pull's own zip save (Download/MGpull, pending until complete) for the Readings page's Send runs and Share this reading (RunsZip). The pull itself is unchanged.
// FILE VERSION 0.146.0 (18 Dec 2026): (B9PULL) the Full pull of one reading also carries the ECG test battery's own files of that reading's session (BatteryRunner.pullMembers: battery_truth_ / battery_frames_ / battery_score_<session>.csv, battery_bank.csv, battery_run.csv, each up to 4 MB) and the guided tests' files (test_<id>_<start>.csv, _score.txt) written from 2 h before the reading to a day after it (up to 2 MB each), with one manifest line. Read only; no other file changes.
// FILE VERSION 0.146.0 (18 Dec 2026): (C1, B9EXPORT) every Full pull (one reading, the lead-run pull through LeadPull, and Send all new) also carries events_db.csv: this copy's own strap events from daylog.db for the reading (60 s before its start to 900 s after it, every id; the columns of the export's mg_strap_events.csv), so 118 / 119 reach the pull in copies B and C too; build() adds the ECG test battery's battery_*.csv files of the reading (TestFiles.pullMembers). Nothing is sent to the strap; no file, column or folder renamed.
// FILE VERSION 0.129.0 (10 Dec 2026, review fix S 6): the unknown_frames_ files of the reading's days are read from their zip too when packed (the day window no
//   longer has to match KeepRules.keepFramesDay).
// FILE VERSION 0.129.0 (10 Dec 2026): (SAFEKEEP) the app logs the nightly archive packed are read from their zip too (same write-time window, name order with the folder's),
//   so events.txt and app_log_excerpt.txt of an old reading are as before; its stored frames come through ReadingFrames, which reads packed history files.
// FILE VERSION 0.123.0 (8 Dec 2026, EXPORTFIX): make() deletes its pending zip when the write fails (makeBatch already did); the zip stays pending (IS_PENDING = 1) until complete, as before.

// FILE VERSION 0.116.0 (6 Dec 2026): ecg_500hz_live.csv and ecg_500hz_stored_r16.csv get a LAST column 'counts' (the strap's own signed R16 number, no scale; old parsers keep working);
//   the README says which scale the microvolts use and that counts is the strap's number. build() adds the sensor-chip check of this pull's console (AfeHealth: README line, and the
//   afe_health note when the reading has none yet) and the R16 integrity note r16_integrity of this pull (CrossChecks.integrity: live and stored copies, CRC, counter gaps, short
//   frames, R17 rebuilt from R16). Nothing is sent to the strap; no file, column or folder renamed.
// FILE VERSION 0.113.0 (5 Dec 2026): the Full pull (make, also the lead-run pull through LeadPull) carries the app's saved ANR traces and main-thread stall files of the
//   last 7 days (anr_trace_*.txt, stall_*.txt from the app's private anr folder, AnrTrace.pullMembers) under their own names, and manifest.txt gets one line about them
//   ("none saved" when there are none). build() and makeBatch (Send all new) are unchanged.
// FILE VERSION 0.112.0 (5 Dec 2026): the Full pull also carries opcode_probe_reading.txt (InReadingProbe.FILE), the newest in-reading opcode probe, under the same size rule as opcode_probe.txt (under 200000 bytes), and its README line.
// FILE VERSION 0.108.0 (2 Dec 2026): per_second_r18.csv gets b38,b39,b10_flags and optical_50hz_r20.csv gets r20_b10,r20_rate_hz at the END of each row (census 2 Dec: R18 bytes 38/39 documented 0 but carry
//   HR-like values; R20 byte 10 = 129 with byte 23 = 25 Hz in 1,892 rows); manifest.txt and README.txt start with "made_by=MG Heart <versionName> copy=<A|B|C> kind=<kind>" (ExportMark). No column, file or folder renamed.
// FILE VERSION 0.108.0 (2 Dec 2026): a callable entry for the automatic Full pull of a lead run (LeadPull): make(a, html, onSaved, done) is the SAME pull (same files, same zip, same name, same Download folder,
// same toasts); it only also tells the caller the saved zip's content Uri, file name and size, or the failure (Done, on the worker thread), and returns false when it did not start (no reading, a send already
// running). busy() says whether a send runs. make(a, html) and make(a, html, onSaved) behave exactly as before.
// 0.86.0 (24 Nov 2026): the two 500 Hz ECG files carry the sample clock (sampleClock) instead of the strap's frame stamp (decode log 430).
// 0.51.0 (10 Nov 2026): the Full pull also carries ecg_psd_<start>.csv, console_new.txt, console_templates.csv, afe_regs.csv and strap_config.csv.

// FILE VERSION 0.43.0 (6 Nov 2026): events.txt is collected OUTSIDE the 1.5 MB cap (the cap now limits only app_log_excerpt.txt; before, readings over about 2.5 min lost the end events 118 / 119 / 124 stop); make() takes a callback and says "Saved: ready to upload"; makeBatch() writes ONE zip with a folder per reading (Home: Send all new). 0.25.0 (29 Oct 2026): "Full pull" of ONE reading: a small zip with everything the app holds for that reading (live raw frames, the stored 500 Hz, 100 Hz, per-second, 50 Hz optical, 100 Hz motion and pulse records, events, log lines, H10 files, the report), with readable CSV copies. Research only.

import android.app.Activity;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.net.Uri;
import android.provider.MediaStore;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FilterOutputStream;
import java.io.FileReader;
import java.io.OutputStream;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

final class ReadingPull {
    private ReadingPull() {}
    static final String FOLDER = "MGpull" + CopyB.SFX;
    private static volatile boolean busy;
    private static double uvNow() { return ProAnalysis.uv(); }      // 0.54.0: the one scale setting (0.06358 by default; was 0.0621 before 0.53.0)

    private static int s24(byte[] f, int o) { int r = (f[o] & 0xFF) | ((f[o + 1] & 0xFF) << 8) | ((f[o + 2] & 0xFF) << 16); return (r & 0x800000) != 0 ? r - 0x1000000 : r; }
    private static float f32(byte[] f, int o) { return Float.intBitsToFloat((int) ProAnalysis.u32(f, o)); }
    private static short s16(byte[] f, int o) { return (short) ((f[o] & 0xFF) | ((f[o + 1] & 0xFF) << 8)); }
    private static double ft(byte[] f) { return ProAnalysis.u32(f, 15) + ProAnalysis.u16(f, 19) / 32768.0; }
    /** 0.86.0 (decode log 430): start time of every layout-16 frame on the sample clock. The strap stamps a frame on a 10 ms tick, and about 1 frame in 100 is stamped one tick late or early
     *  while the counter and the samples stay continuous; a first frame with fewer than 500 samples holds the END of its second. Inside a run of consecutive counters the time is
     *  anchor + samples so far / 500, the anchor being the median of (stamp - samples so far / 500) over the run. A frame outside any run keeps its own stamp. */
    static double[] sampleClock(List<byte[]> fr) {
        int m = fr.size(); double[] out = new double[m]; int i = 0;
        while (i < m) {
            int j = i; while (j + 1 < m && ProAnalysis.u32(fr.get(j + 1), 11) == ProAnalysis.u32(fr.get(j), 11) + 1) j++;
            int len = j - i + 1; double[] off = new double[len]; long[] cum = new long[len]; long c = 0; boolean seen = false;
            for (int k = 0; k < len; k++) {
                byte[] f = fr.get(i + k); int n = Math.min(500, ProAnalysis.u16(f, 32)); double st = ft(f);
                if (!seen && n > 0 && n < 500) st += (500 - n) / 500.0;      // short first frame: its samples end the second
                if (n > 0) seen = true;
                cum[k] = c; off[k] = st - c / 500.0; c += n;
            }
            double[] so = off.clone(); Arrays.sort(so); double anchor = len % 2 == 1 ? so[len / 2] : (so[len / 2 - 1] + so[len / 2]) / 2.0;
            for (int k = 0; k < len; k++) out[i + k] = anchor + cum[k] / 500.0;
            i = j + 1;
        }
        return out;
    }
    private static String hex(byte[] f) { StringBuilder sb = new StringBuilder(f.length * 2); for (byte b : f) sb.append(String.format("%02X", b & 0xFF)); return sb.toString(); }

    /** Builds every file of the pull (name to bytes). Pure Java: also used by the off-phone test. */
    static LinkedHashMap<String, byte[]> build(File dir, File html, String build) throws Exception { return build(dir, html, build, ExportMark.copyLetter(), "full_pull"); }

    /** 0.108.0: as build(dir, html, build), with the copy letter (A, B or C) and the kind written into the made_by first line of manifest.txt and README.txt. */
    static LinkedHashMap<String, byte[]> build(File dir, File html, String build, String copy, String kind) throws Exception {
        LinkedHashMap<String, byte[]> out = new LinkedHashMap<>();
        String mark = "";
        try { mark = ExportMark.line(build, copy, kind) + "\n"; } catch (Throwable ignored) { }
        long unix = ProReportMaker.unixOf(html); File bin = ProReportMaker.findBin(dir, unix);
        List<byte[]> live16 = new ArrayList<>(), live17 = new ArrayList<>(); byte[] binBytes = null;
        if (bin != null && bin.length() < 80L * 1024 * 1024) { byte[] b = Files.readAllBytes(bin.toPath()); binBytes = b; for (byte[] f : ProAnalysis.frames(b)) { if (!ProAnalysis.crcOk(f)) continue; if (f.length == 1584) live16.add(f); else if (f.length == 240) live17.add(f); } out.put("live_raw_" + bin.getName().substring(17), b); }
        double t0 = live16.isEmpty() ? unix : ProAnalysis.u32(live16.get(0), 15), t1 = live16.isEmpty() ? unix + 120 : ProAnalysis.u32(live16.get(live16.size() - 1), 15);
        ReadingFrames.Sets S = ReadingFrames.collect(dir, t0, t1);
        StringBuilder man = new StringBuilder(mark);
        String tagTxt = ReadingTag.forReading(dir, t0);
        man.append("Full pull of one ECG reading (WHOOP MG, MG Heart app ").append(build).append(")\nreading start (strap time, unix): ").append((long) t0).append("\nreading end: ").append((long) t1).append("\nposition or activity tag: ").append(tagTxt.isEmpty() ? "none" : tagTxt).append("\nlive frames: R16 ").append(live16.size()).append(", R17 ").append(live17.size()).append("\nstored in the history files (").append(S.files).append(" files scanned): R16 ").append(S.r16.size()).append(", R17 ").append(S.r17.size()).append(", R18 ").append(S.r18.size()).append(", R20 ").append(S.r20.size()).append(", R21 ").append(S.r21.size()).append(", R26 ").append(S.r26.size()).append("\nThe strap serial is masked in the text files. unknown_frames_*.hex holds RAW device-info frames that can contain the strap serial and token: never post that file publicly. Research use only.\n");
        out.put("manifest.txt", man.toString().getBytes("UTF-8"));
        try {
            String notes = ReadingNotes.linesFor(dir, (long) t0);
            try {                                                                                  // 0.44.0: slow-transient counter (decode log 50.6 item 1 C)
                if (!live16.isEmpty()) {
                    long st = (long) t0; int a = notes.indexOf('\n'); if (a > 0 && a + 1 < notes.length()) { int c = notes.indexOf(',', a + 1); if (c > a + 1) { try { st = Long.parseLong(notes.substring(a + 1, c)); } catch (NumberFormatException ignored) { } } }
                    if (!notes.endsWith("\n")) notes += "\n";
                    notes += SlowTransients.noteLines(st, SlowTransients.analyse(live16));
                }
            } catch (Throwable ignored) { }
            out.put("reading_notes.txt", notes.getBytes("UTF-8"));
        } catch (Throwable ignored) { }      // 0.42.3: where, run, cue times, noise bands, verdict timing
        out.put("README.txt", (mark + README).replace("0.06358 uV per count", String.format(java.util.Locale.US, "%.5f", ScaleSetting.uv()) + " uV per count" + ScaleSetting.tag()).getBytes("UTF-8"));
        // ECG 500 Hz live
        StringBuilder sb = new StringBuilder("unix_time_s,sample,microvolts,lead_on,fast_recovery,rail,quality,counts\n");      // 0.116.0: counts = the strap's own number, LAST column
        double[] clk16 = sampleClock(live16); int fi16 = 0;
        for (byte[] f : live16) { double t = clk16[fi16++]; int n = ProAnalysis.u16(f, 32); int q = f[21] & 0xFF; for (int k = 0; k < n && k < 500; k++) { int b0 = f[34 + 3 * k] & 0xFF; int r = ((b0 & 3) << 16) | ((f[35 + 3 * k] & 0xFF) << 8) | (f[36 + 3 * k] & 0xFF); if ((r & 0x20000) != 0) r -= 0x40000; sb.append(String.format(Locale.UK, "%.4f,%d,%.2f,%d,%d,%d,%d,%d\n", t + k / 500.0, k, r * uvNow(), (b0 & 0x80) != 0 ? 1 : 0, (b0 & 0x40) != 0 ? 1 : 0, Math.abs(r) >= 126900 ? 1 : 0, q, r)); } }
        out.put("ecg_500hz_live.csv", sb.toString().getBytes("UTF-8"));
        // R17 100 Hz filtered live
        sb = new StringBuilder("unix_time_s,sample,microvolts_filtered\n");
        for (byte[] f : live17) { double t = ft(f); int n = ProAnalysis.u16(f, 32); for (int k = 0; k < n && k < 100; k++) sb.append(String.format(Locale.UK, "%.4f,%d,%d\n", t + k / 100.0, k, s16(f, 34 + 2 * k))); }
        out.put("ecg_100hz_filtered_live.csv", sb.toString().getBytes("UTF-8"));
        // per-second records
        sb = new StringBuilder("unix_time_s,heart_rate,interval_count,interval1_ms,interval2_ms,interval3_ms,interval4_ms,accel_step_g,gravity_x,gravity_y,gravity_z,steps_counter,optical_quality,skin_c,activity_class,sleep_state,byte33,byte36,b38,b39,b10_flags\n");      // 0.108.0: the last three columns are new (raw u8 of frame bytes 38, 39, 10; byte 0 = 0xAA)
        for (byte[] f : S.r18) { int n = f[23] & 0xFF; sb.append(String.format(Locale.UK, "%d,%d,%d,%d,%d,%d,%d,%.5f,%.4f,%.4f,%.4f,%d,%d,%.2f,%d,%d,%d,%d,%d,%d,%d\n", ProAnalysis.u32(f, 15), f[22] & 0xFF, n, n > 0 ? ProAnalysis.u16(f, 24) : 0, n > 1 ? ProAnalysis.u16(f, 26) : 0, n > 2 ? ProAnalysis.u16(f, 28) : 0, n > 3 ? ProAnalysis.u16(f, 30) : 0, f32(f, 41), f32(f, 45), f32(f, 49), f32(f, 53), ProAnalysis.u16(f, 57), f[40] & 0xFF, ProAnalysis.u16(f, 73) / 100.0, f[63] & 0xFF, (f[81] >> 4) & 3, f[33] & 0xFF, f[36] & 0xFF, R18Codec.hrAlt2(f), R18Codec.hrAlt3(f), R18Codec.u8(f, 10))); }
        out.put("per_second_r18.csv", sb.toString().getBytes("UTF-8"));
        // optical 50 Hz: five blocks, two slots
        sb = new StringBuilder("unix_time_s,block,slot,sample,value,led_driver_byte,led_current_mA,r20_b10,r20_rate_hz\n");      // 0.108.0: r20_b10 (raw u8 of byte 10) and r20_rate_hz (u16 LE at bytes 23-24) appended
        for (byte[] f : S.r20) { double t = ft(f); int b10 = f[10] & 0xFF, rate = ProAnalysis.u16(f, 23); for (int blk = 0; blk < 5; blk++) { int o = 26 + 422 * blk; int n = f[o] & 0xFF; if (n < 1 || n > 50) continue; int cur = ProAnalysis.u16(f, o + 2); for (int slot = 0; slot < 2; slot++) for (int k = 0; k < n; k++) sb.append(String.format(Locale.UK, "%.4f,%d,%s,%d,%d,%d,%.2f,%d,%d\n", t + k / 50.0, blk, slot == 0 ? "A" : "B", k, s24(f, o + 21 + 200 * slot + 4 * k), f[o + 1] & 0xFF, cur * 0.01, b10, rate)); } }
        out.put("optical_50hz_r20.csv", sb.toString().getBytes("UTF-8"));
        // motion 100 Hz
        sb = new StringBuilder("unix_time_s,sample,accel_x_g,accel_y_g,accel_z_g,gyro_x_dps,gyro_y_dps,gyro_z_dps\n");
        for (byte[] f : S.r21) { double t = ft(f); for (int k = 0; k < 100; k++) sb.append(String.format(Locale.UK, "%.4f,%d,%.5f,%.5f,%.5f,%.3f,%.3f,%.3f\n", t + k / 100.0, k, s16(f, 28 + 2 * k) / 4096.0, s16(f, 228 + 2 * k) / 4096.0, s16(f, 428 + 2 * k) / 4096.0, s16(f, 640 + 2 * k) / 16.384, s16(f, 840 + 2 * k) / 16.384, s16(f, 1040 + 2 * k) / 16.384)); }
        out.put("motion_100hz_r21.csv", sb.toString().getBytes("UTF-8"));
        // stored 500 Hz copy (gap filler) and pulse packets, raw
        sb = new StringBuilder("unix_time_s,layout,hex\n"); for (byte[] f : S.r26) sb.append(String.format(Locale.UK, "%.4f,26,%s\n", ft(f), hex(f))); out.put("pulse_packets_r26_hex.csv", sb.toString().getBytes("UTF-8"));
        sb = new StringBuilder("unix_time_s,sample,microvolts,counts\n"); double[] clkS = sampleClock(S.r16); int fiS = 0; for (byte[] f : S.r16) { double t = clkS[fiS++]; int n = ProAnalysis.u16(f, 32); for (int k = 0; k < n && k < 500; k++) { int r = ((f[34 + 3 * k] & 3) << 16) | ((f[35 + 3 * k] & 0xFF) << 8) | (f[36 + 3 * k] & 0xFF); if ((r & 0x20000) != 0) r -= 0x40000; sb.append(String.format(Locale.UK, "%.4f,%d,%.2f,%d\n", t + k / 500.0, k, r * uvNow(), r)); } }      // 0.116.0: counts LAST
        out.put("ecg_500hz_stored_r16.csv", sb.toString().getBytes("UTF-8"));
        // log lines and events from the app logs
        StringBuilder ev = new StringBuilder(), lg = new StringBuilder();
        File[] fs = dir.listFiles(); if (fs != null) { Arrays.sort(fs);
            final double w0 = t0, w1 = t1; java.util.TreeMap<String, Object> logs = new java.util.TreeMap<>();      // 0.129.0 (SAFEKEEP): the folder's logs and the packed ones, name order as before
            for (File f : fs) { String n = f.getName(); if (!n.startsWith("labrador_log_") || !n.endsWith(".txt")) continue; long mt = f.lastModified() / 1000; if (mt < t0 - 60 || mt - 86400 > t1) continue; logs.put(n, f); }
            for (ArchiveRead.Entry e : ArchiveRead.find(dir, new ArchiveRead.Want() { @Override public boolean take(String n, long st, long mtMs) { long mt = mtMs / 1000; return n.startsWith("labrador_log_") && n.endsWith(".txt") && !(mt < w0 - 60 || mt - 86400 > w1); } }, null, null))
                if (!logs.containsKey(e.name)) logs.put(e.name, e);
            for (Object lf : logs.values()) {
            try (BufferedReader br = lf instanceof File ? new BufferedReader(new FileReader((File) lf)) : ArchiveRead.lines((ArchiveRead.Entry) lf)) { String ln; while ((ln = br.readLine()) != null) { String[] c = ln.split("\t", 4); if (c.length < 3) continue; long ms; try { ms = Long.parseLong(c[1]); } catch (NumberFormatException e) { continue; } double s = ms / 1000.0; if (s < t0 - 15 || s > t1 + 90) continue; ln = ln.replaceAll("5AM[0-9]{6}", "5AM******"); if (c[2].startsWith("EVENT ")) ev.append(ln).append('\n'); if (c[2].startsWith("RX_GENERIC") || c[2].startsWith("RSSI")) continue; if (lg.length() <= 1500000) lg.append(ln).append('\n'); } } catch (Exception ignored) { } } }
        out.put("events.txt", ev.toString().getBytes("UTF-8")); out.put("app_log_excerpt.txt", lg.toString().getBytes("UTF-8"));
        // the report, strip, H10 and unknown-frame captures
        if (html != null && html.exists() && html.length() < 5000000) out.put(html.getName(), Files.readAllBytes(html.toPath()));
        String stamp = html == null ? "" : html.getName().replaceAll("[^0-9]", ""); File png = new File(dir, "ecg_strip_" + stamp + ".png"); if (png.exists() && png.length() < 5000000) out.put(png.getName(), Files.readAllBytes(png.toPath()));
        for (File hf : ProReportMaker.findH10All(dir, t0, (int) (t1 - t0) + 1)) if (hf.length() < 40000000) out.put(hf.getName(), Files.readAllBytes(hf.toPath()));      // 0.34.1: every H10 file that overlaps the reading
        try {                                                                                      // 0.51.0: spectrum of this reading, console catalogue, AFE register lines, strap settings scan
            File[] rf = dir.listFiles();
            if (rf != null) for (File f : rf) {
                String n = f.getName(); long s = -1;
                if (n.startsWith("ecg_psd_") && n.endsWith(".csv")) s = parseLong(n.substring(8, n.length() - 4));
                else if (n.startsWith("console_new_") && n.endsWith(".txt")) s = parseLong(n.substring(12, n.length() - 4));
                if (s > 0 && Math.abs(s - unix) <= 30 && f.length() < 200000) out.put(n.startsWith("console_new_") ? "console_new.txt" : n, Files.readAllBytes(f.toPath()));
            }
            File cf = new File(dir, StrapConfigScan.FILE); if (cf.exists() && cf.length() < 200000) out.put(cf.getName(), Files.readAllBytes(cf.toPath()));
            File op = new File(dir, OpcodeReadProbe.FILE); if (op.exists() && op.length() < 200000) out.put(op.getName(), Files.readAllBytes(op.toPath()));
            File ip = new File(dir, InReadingProbe.FILE); if (ip.exists() && ip.length() < 200000) out.put(ip.getName(), Files.readAllBytes(ip.toPath()));      // 0.112.0
            File ct = new File(dir, ConsoleCatalog.FILE); if (ct.exists() && ct.length() < 150000) out.put(ct.getName(), Files.readAllBytes(ct.toPath()));
            File ar = new File(dir, ConsoleCatalog.REGS); if (ar.exists() && ar.length() < 200000) out.put(ar.getName(), Files.readAllBytes(ar.toPath()));
        } catch (Throwable ignored) { }
        StringBuilder con = new StringBuilder(); int lastC = -1;
        java.text.SimpleDateFormat dayF = new java.text.SimpleDateFormat("yyyyMMdd", Locale.UK); String day0 = dayF.format(new java.util.Date((long) (t0 * 1000))), day1 = dayF.format(new java.util.Date((long) (t1 * 1000 + 600000)));      // 0.25.3: the capture files of the reading's day only
        java.util.TreeMap<String, Object> frm = new java.util.TreeMap<>();      // 0.129.0 (review S 6): the folder's day files, and packed ones (ArchiveRead) for the same days, name order
        if (fs != null) for (File f : fs) { String n = f.getName(); if (n.startsWith("unknown_frames_") && n.endsWith(".hex") && f.length() < 6000000 && (n.contains(day0) || n.contains(day1))) frm.put(n, f); }
        final String fd0 = day0, fd1 = day1;
        if (fs != null) for (ArchiveRead.Entry e : ArchiveRead.find(dir, new ArchiveRead.Want() { @Override public boolean take(String n, long st, long mt) { return n.startsWith("unknown_frames_") && n.endsWith(".hex") && (n.contains(fd0) || n.contains(fd1)); } }, null, null))
            if (!frm.containsKey(e.name) && e.bytes < 6000000) frm.put(e.name, e);
        for (java.util.Map.Entry<String, Object> fe : frm.entrySet()) { String n = fe.getKey(); {
            byte[] raw; try { raw = fe.getValue() instanceof File ? Files.readAllBytes(((File) fe.getValue()).toPath()) : ArchiveRead.read((ArchiveRead.Entry) fe.getValue()); } catch (Exception x) { continue; }
            out.put(n, raw);
            try (BufferedReader br = new BufferedReader(new java.io.InputStreamReader(new java.io.ByteArrayInputStream(raw)))) { String ln; while ((ln = br.readLine()) != null) { String[] c = ln.split(" "); if (c.length < 4 || c[3].length() != 152) continue; byte[] b = new byte[76]; for (int i = 0; i < 76; i++) b[i] = (byte) Integer.parseInt(c[3].substring(2 * i, 2 * i + 2), 16); if ((b[8] & 0xFF) != 50) continue;
                int cc = b[9] & 0xFF; if (lastC >= 0 && ((cc - lastC) & 0xFF) != 1) con.append("\n[frames missing]\n"); lastC = cc; int e = 21; while (e < 71 && b[e] != 0) e++; con.append(new String(b, 21, e - 21, "ISO-8859-1")); } } catch (Exception ignored) { } } }
        if (con.length() > 0) out.put("firmware_console.txt", con.toString().replaceAll("([0-9A-Fa-f]{2}:){5}[0-9A-Fa-f]{2}", "XX:XX:XX:XX:XX:XX").replaceAll("5AM[0-9]{6}", "5AM******").replaceAll("(?<![0-9A-Fa-f])[0-9A-Fa-f]{12}(?![0-9A-Fa-f])", "XXXXXXXXXXXX").getBytes("UTF-8"));      // 0.51.0: also the colon-less Bluetooth address of the "NFC COMMS: BT addr" line
        long stNote = (long) t0;      // 0.116.0: the start second the reading's notes use (first data line of reading_notes.txt), for the lines added below
        try { byte[] rn = out.get("reading_notes.txt"); if (rn != null) { String ns = new String(rn, "UTF-8"); int a1 = ns.indexOf('\n'), c1 = a1 < 0 ? -1 : ns.indexOf(',', a1 + 1); if (c1 > a1 + 1) stNote = Long.parseLong(ns.substring(a1 + 1, c1)); } } catch (Throwable ignored) { }
        try {      // 0.116.0 (N1): the strap's sensor chip from this pull's console (AfeHealth): README line, and the afe_health note when the reading has none yet. Read only.
            AfeHealth.Result ah = AfeHealth.analyse(con.toString());
            byte[] rd = out.get("README.txt");
            if (rd != null) out.put("README.txt", (new String(rd, "UTF-8") + AfeHealth.README_DOC + ah.readmeLine(copy) + "\n").getBytes("UTF-8"));
            byte[] rn = out.get("reading_notes.txt");
            if (rn != null) { String ns = new String(rn, "UTF-8"); if (!ns.contains("," + AfeHealth.NOTE_KEY + ",")) out.put("reading_notes.txt", (ns + (ns.endsWith("\n") ? "" : "\n") + stNote + "," + AfeHealth.NOTE_KEY + "," + ah.note().replace(',', ';') + "\n").getBytes("UTF-8")); }
        } catch (Throwable ignored) { }
        try {      // 0.116.0 (N5): R16 integrity of this pull (live and stored copies, CRC, counter gaps, short frames, R17 rebuilt from R16); the newest line of a key wins
            String iv = CrossChecks.integrity(binBytes, live16, live17, S.r16);
            byte[] rn = out.get("reading_notes.txt");
            if (rn != null && iv != null) { String ns = new String(rn, "UTF-8"); out.put("reading_notes.txt", (ns + (ns.endsWith("\n") ? "" : "\n") + stNote + "," + CrossChecks.INTEGRITY_KEY + "," + iv.replace(',', ';') + "\n").getBytes("UTF-8")); }
        } catch (Throwable ignored) { }
        // 0.146.0 B9EXPORT begin
        // FIX146 (review R3): the battery files go in once, from the B9PULL block below (BatteryRunner.pullMembers: this reading's own session files); the date-window battery_*.csv
        // (TestFiles.pullMembers) put unrelated files into the next day's pulls and a second manifest line, so it is no longer added here.
        // 0.146.0 B9EXPORT end
        // 0.146.0 B9PULL begin
        try {      // the battery session's own files of this reading (BatteryRunner, P3) and the guided tests' files around it (GuidedTest, P4); names already in the pull are kept
            int nb = 0, nt = 0;
            for (Map.Entry<String, byte[]> e : BatteryRunner.pullMembers(dir, (long) t0).entrySet()) if (!out.containsKey(e.getKey())) { out.put(e.getKey(), e.getValue()); nb++; }
            File[] tf = dir.listFiles();
            if (tf != null) { Arrays.sort(tf); for (File f : tf) { String n = f.getName(); long mt = f.lastModified() / 1000L; if (TestFiles.isTest(n) && !out.containsKey(n) && f.length() < 2000000L && mt >= t0 - 7200 && mt - 86400 <= t1) { out.put(n, Files.readAllBytes(f.toPath())); nt++; } } }
            if (nb + nt > 0) { byte[] mf = out.get("manifest.txt"); if (mf != null) out.put("manifest.txt", (new String(mf, "UTF-8") + "research files (0.146.0): " + nb + " of the ECG test battery's session, " + nt + " of the guided tests\n").getBytes("UTF-8")); }
            if (nb > 0) { byte[] rd = out.get("README.txt"); if (rd != null) out.put("README.txt", (new String(rd, "UTF-8") + TestFiles.PULL_README).getBytes("UTF-8")); }      // FIX146: the README line once, with the session's files
        } catch (Throwable ignored) { }
        // 0.146.0 B9PULL end
        return out;
    }

    private static long parseLong(String s) { try { return Long.parseLong(s); } catch (NumberFormatException e) { return -1; } }

    // 0.146.0 C1 begin
    /** 0.146.0 (C1): events_db.csv = this copy's own strap events from daylog.db (table strap_events, every id) for one reading: strap time from EV_BEFORE_S before its start to
     *  EV_AFTER_S after it (to EV_TAIL_S after its end when the reading is longer); the columns of the export's mg_strap_events.csv (SummaryExport.Rows.EVENT_HEADER, rows by
     *  Rows.dbEventRow, src db). Why (SPEC C1, OBSERVED): every copy stores 118 / 119 in the table, but the log-based events.txt of copies B and C held none. Read only. */
    static final long EV_BEFORE_S = 60L, EV_AFTER_S = 900L, EV_TAIL_S = 60L;
    static final int EV_MAX_ROWS = 20000;

    /** Pure: {from, to} strap seconds of the events window from manifest.txt ('reading start (strap time, unix): ' and 'reading end: '), or null when the start is not there. */
    static long[] eventWindow(String manifest) {
        if (manifest == null) return null;
        long t0 = numAfter(manifest, "reading start (strap time, unix): "), t1 = numAfter(manifest, "\nreading end: ");
        if (t0 <= 0L) return null;
        return new long[] { t0 - EV_BEFORE_S, Math.max(t0 + EV_AFTER_S, t1 > 0L ? t1 + EV_TAIL_S : 0L) };
    }
    private static long numAfter(String s, String key) {
        int a = s.indexOf(key); if (a < 0) return -1L; a += key.length(); int b = a;
        while (b < s.length() && Character.isDigit(s.charAt(b))) b++;
        return b > a ? parseLong(s.substring(a, b)) : -1L;
    }

    /** Pure: the file text, header + one row per stored event in the order given (the table's columns ts, id, ms, inner, dec). */
    static String eventsDbCsv(long[] ts, int[] id, long[] ms, String[] inner, String[] dec, int n) {
        StringBuilder b = new StringBuilder(SummaryExport.Rows.EVENT_HEADER).append('\n');
        for (int i = 0; i < n; i++) b.append(SummaryExport.Rows.dbEventRow(ms[i], ts[i], id[i], StrapEvents.name(id[i]), inner[i], dec[i])).append('\n');
        return b.toString();
    }

    /** Adds events_db.csv and its manifest and README lines to one reading's files (the window from its manifest). No table yet = a header-only file. Never throws. */
    static void addEventsDb(android.content.Context c, LinkedHashMap<String, byte[]> files) {
        try {
            byte[] mf = files.get("manifest.txt"); long[] w = mf == null ? null : eventWindow(new String(mf, "UTF-8"));
            if (w == null) return;
            long[] ts = new long[64], ms = new long[64]; int[] id = new int[64]; String[] in = new String[64], dec = new String[64]; int n = 0; String note;
            try {
                android.database.Cursor q = DayLog.db(c).rawQuery("SELECT ts, id, ms, inner, dec FROM strap_events WHERE ts BETWEEN ? AND ? ORDER BY ts, id LIMIT " + EV_MAX_ROWS, new String[] { String.valueOf(w[0]), String.valueOf(w[1]) });
                try {
                    while (q.moveToNext()) {
                        if (n == ts.length) { int m = n * 2; ts = Arrays.copyOf(ts, m); ms = Arrays.copyOf(ms, m); id = Arrays.copyOf(id, m); in = Arrays.copyOf(in, m); dec = Arrays.copyOf(dec, m); }
                        ts[n] = q.getLong(0); id[n] = q.getInt(1); ms[n] = q.getLong(2); in[n] = q.getString(3); dec[n] = q.getString(4); n++;
                    }
                } finally { q.close(); }
                note = n + " stored strap events";
            } catch (RuntimeException e) { n = 0; note = "no strap events table in daylog.db"; }
            files.put("events_db.csv", eventsDbCsv(ts, id, ms, in, dec, n).getBytes("UTF-8"));
            files.put("manifest.txt", (new String(mf, "UTF-8") + "events_db.csv: " + note + " (this copy's daylog.db, every event id, strap time " + w[0] + " to " + w[1] + ")\n").getBytes("UTF-8"));
            byte[] rd = files.get("README.txt");
            if (rd != null) files.put("README.txt", (new String(rd, "UTF-8") + EVENTS_DB_README).getBytes("UTF-8"));
        } catch (Throwable ignored) { }
    }

    static final String EVENTS_DB_README = "events_db.csv (from app 0.146.0): the strap events this copy of the app stored in its database (daylog.db, table strap_events) for this reading, every event id, from 60 s before the reading start to 900 s after it (to 60 s after its end when longer), strap time; the columns of mg_strap_events.csv in the export (src db: log_ms = when the app stored it, payload rebuilt from the stored body, sub-second 0). events.txt comes from the app log and can miss events (copies B and C had no 118 / 119 there).\n";
    // 0.146.0 C1 end
    static final String README = "Columns and units (all times are strap time, unix seconds).\n"
        + "ecg_500hz_live.csv: the live 500 Hz ECG (layout 16), microvolts at 0.06358 uV per count (from app 0.53.0; earlier pulls used 0.0621); lead_on 1 = electrode contact, fast_recovery 1 = the strap's recovery flag, rail 1 = amplifier limit; quality = the strap's 0 to 3 per second.\n"
        + "ecg_100hz_filtered_live.csv: the strap's own filtered 100 Hz stream (layout 17), 1 uV per count.\n"
        + "ecg_500hz_stored_r16.csv: the stored copy of layout 16 delivered by the history pull (fills gaps in the live stream).\n"
        + "counts (from app 0.116.0, the LAST column of ecg_500hz_live.csv and ecg_500hz_stored_r16.csv): the strap's own number for the sample (the signed 18-bit R16 value exactly as the strap sent it; no scale applied). microvolts = counts x 0.06358 uV per count, the scale used for this pull (the strap firmware's own constant is 1e6 / (2^17 x 120) = 0.0635783 uV per count). Read counts directly: a script that divides the microvolts by another scale (for example the firmware's 0.0635783) is off by 1 count above about 18,500 counts.\n"
        + "Time column of the two 500 Hz files (from app 0.86.0): the sample clock, not the strap's frame stamp. The strap stamps each one-second frame on a 10 ms tick and about 1 frame in 100 lands a tick off while the samples are continuous; a first frame with fewer than 500 samples holds the end of its second. Earlier pulls show these as steps of 10 ms and as a 0.51 s gap after the first 245 samples: neither is in the data.\n"
        + "per_second_r18.csv: one row a second: heart rate, up to four beat intervals in ms (optical), accel_step_g, gravity vector, step counter, optical quality, skin temperature, activity class, sleep state, bytes 33 and 36 (flags, not decoded).\n"
        + "per_second_r18.csv b38, b39, b10_flags (from app 0.108.0, the last three columns): raw unsigned bytes 38, 39 and 10 of the record (byte 0 = 0xAA). b38 and b39 are under study: non-zero values look like a heart rate (census 2 Dec); zero in most rows. b10_flags: values 0, 2, 128, 130 in the census; bit 7 goes with the 25 Hz raw mode (INFERRED), bit 1 not yet explained.\n"
        + "optical_50hz_r20.csv: the raw optical record, 50 samples a second. block 0 = green LED (the pulse; perfusion about 5 %), 1 and 2 configured (127.5 and 53 mA) but empty in ECG sessions, 3 = LED current 0 (dark reading; it follows the green level, not room light), 4 = LED at 2 mA, INFERRED infrared, slot A near and slot B far photodiode (A/B about 10, the same ratio the firmware wear detector logs as opt_ir_m_ratio); slots A and B are the two photodiodes; value = signed 24-bit counts; led_current_mA from the block header.\n"
        + "optical_50hz_r20.csv r20_b10 and r20_rate_hz (from app 0.108.0, the last two columns): raw byte 10 of the record and its sample rate (u16 at bytes 23-24). Normally 1 and 50; 129 (bit 7) and 25 mark the 25 Hz raw mode (census 2 Dec, INFERRED). In 25 Hz rows unix_time_s still steps by 1/50 s per sample, so use sample / r20_rate_hz there.\n"
        + "motion_100hz_r21.csv: accelerometer in g (4096 counts per g) and gyroscope in degrees per second (16.384 counts per dps), 100 samples a second.\n"
        + "pulse_packets_r26_hex.csv: raw pulse information packets (layout 26) as hex.\n"
        + "events.txt and app_log_excerpt.txt: the strap events and the app log lines around the reading (bulk packet lines left out).\n"
        + "firmware_console.txt: the strap firmware's own log (type 50 frames joined; each frame carries 50 characters), addresses masked: command names, ECG start sequence, state changes, battery, history pulls.\n"
        + "unknown_frames_*.hex: raw copies of frames of kinds that are not decoded yet (console log type 50, the device-info channel); one frame per line: time ms, channel, length, hex.\n"
        + "ecg_psd_<start>.csv (0.51.0): Welch spectrum of the reading at 0.06358 uV per count (from app 0.53.0; earlier 0.0621), uV^2/Hz per 1 Hz bin (psd = after the mean beat is subtracted, psd_full = without); reading_notes psd_* hold the band densities in uV/rtHz.\n"
        + "console_templates.csv / console_new.txt / afe_regs.csv (0.51.0): firmware console lines as templates (numbers replaced by #), the templates first seen during this reading, and MAX86176 register lines (strap time, name, value).\n"
        + "strap_config.csv (0.51.0): the newest read-only scan of the strap's setting names and values (115 / 116 / 121, 117 / 118 / 128), raw replies in hex.\n"
        + "opcode_probe.txt (0.111.0): the newest read-only opcode probe (GETs 1, 2, 11, 26, 40, 42, 44, 62 x 132, 67, 76, 80, 84, 98, 141, 147, 152 with documented bodies): per step the opcode, label, result code and reply bytes; the 141 name is masked.\n"
        + "opcode_probe_reading.txt (0.112.0): the newest in-reading opcode probe (armed by the research switch, read-only GETs 11, 26, 62, 84, 147, 152 during ONE reading): header, one line per step (step, TRACK / GRID / AFTER, seconds since the strap's reply to the 124 START, phone epoch ms at send, opcode, label, result, reply bytes; for 62 channel, setting, value and ECHO MISMATCH), the app's own events, a footer; reading_notes opcode_probe_reading yes|no and opcode_probe_reading_steps.\n";

    /** Newest saved zip (content Uri in this app's own Downloads entry), for the long-press share sheet. */
    static volatile Uri lastUri;

    static void make(final Activity a, final File html) { make(a, html, null); }

    private static final class CountOut extends FilterOutputStream {
        long n; CountOut(OutputStream o) { super(o); }
        @Override public void write(int b) throws java.io.IOException { out.write(b); n++; }
        @Override public void write(byte[] b, int off, int len) throws java.io.IOException { out.write(b, off, len); n += len; }
    }

    private static Uri newZipUri(ContentResolver cr, String name) {
        ContentValues v = new ContentValues();
        v.put(MediaStore.MediaColumns.DISPLAY_NAME, name); v.put(MediaStore.MediaColumns.MIME_TYPE, "application/zip"); v.put(MediaStore.MediaColumns.RELATIVE_PATH, "Download/" + FOLDER + "/"); v.put(MediaStore.MediaColumns.IS_PENDING, 1);
        return cr.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
    }
    private static void finishZipUri(ContentResolver cr, Uri uri) { ContentValues done = new ContentValues(); done.put(MediaStore.MediaColumns.IS_PENDING, 0); cr.update(uri, done, null, null); }
    static Uri newZip148(ContentResolver cr, String name) { return newZipUri(cr, name); }      // 0.148.0 L: the Readings page's Send runs / Share this reading save their zip the Full pull's way (same Download folder, pending until complete)
    static void finishZip148(ContentResolver cr, Uri uri) { finishZipUri(cr, uri); }      // 0.148.0 L

    static void make(final Activity a, final File html, final Runnable onSaved) { make(a, html, onSaved, null); }

    /** 0.108.0: the outcome of one pull for a caller that needs the file (LeadPull). Called once on the pull's worker thread, after onSaved. uri / name null and bytes 0 when ok is false. */
    interface Done { void done(boolean ok, Uri uri, String name, long bytes, String msg); }
    /** 0.108.0: true while a send runs (a second one would be refused). */
    static boolean busy() { return busy; }

    /** 0.108.0: the same pull, telling done (null = nobody) what was saved. False = it did not start (no reading, or a send already running: done is not called). */
    static boolean make(final Activity a, final File html, final Runnable onSaved, final Done done) {
        if (html == null) { Toast.makeText(a, "No reading selected.", Toast.LENGTH_SHORT).show(); return false; }
        if (busy) { Toast.makeText(a, "A send is already running.", Toast.LENGTH_SHORT).show(); return false; }
        busy = true; Toast.makeText(a, "Collecting everything for this reading (about 20 seconds)...", Toast.LENGTH_LONG).show();
        new Thread(new Runnable() { @Override public void run() {
            String msg; boolean ok = false; Uri savedUri = null; String savedName = null; long savedBytes = 0L;      // 0.108.0: for done
            Uri uri = null; ContentResolver cr = a.getContentResolver();
            try {
                String ver = a.getPackageManager().getPackageInfo(a.getPackageName(), 0).versionName;
                LinkedHashMap<String, byte[]> files = build(html.getParentFile(), html, ver, ExportMark.copyLetter(a), "full_pull");
                try {                                                                              // 0.113.0: ANR traces and main-thread stalls of the last 7 days, and the manifest line
                    LinkedHashMap<String, byte[]> anr = AnrTrace.pullMembers(a, System.currentTimeMillis());
                    for (Map.Entry<String, byte[]> e : anr.entrySet()) if (!files.containsKey(e.getKey())) files.put(e.getKey(), e.getValue());
                    byte[] mf = files.get("manifest.txt");
                    if (mf != null) files.put("manifest.txt", (new String(mf, "UTF-8") + AnrTrace.manifestLine(anr) + "\n").getBytes("UTF-8"));
                } catch (Throwable ignored) { }
                addEventsDb(a, files);      // 0.146.0 C1: events_db.csv, this copy's stored strap events of the reading (never throws)
                ByteArrayOutputStream bo = new ByteArrayOutputStream();
                try (ZipOutputStream z = new ZipOutputStream(bo)) { z.setLevel(6); for (Map.Entry<String, byte[]> e : files.entrySet()) { z.putNextEntry(new ZipEntry(e.getKey())); z.write(e.getValue()); z.closeEntry(); } }
                String stamp = html.getName().replaceAll("[^0-9]", ""); String name = "MG_full_pull_" + (stamp.length() > 10 ? stamp.substring(0, 10) : stamp) + ".zip";
                uri = newZipUri(cr, name);
                if (uri == null) msg = "Could not save the zip.";
                else { try (OutputStream os = cr.openOutputStream(uri)) { os.write(bo.toByteArray()); } finishZipUri(cr, uri); lastUri = uri; ok = true; msg = "Saved: ready to upload. Download/" + FOLDER + "/" + name + " (" + String.format(Locale.UK, "%.1f", bo.size() / 1048576.0) + " MB)"; savedUri = uri; savedName = name; savedBytes = bo.size(); }
            } catch (Throwable t) { msg = "The send failed: " + t; try { if (uri != null && !ok) cr.delete(uri, null, null); } catch (Throwable ignored) { } }      // 0.123.0: no half-written pending zip left behind
            busy = false; final String m = msg;
            if (ok && onSaved != null) { try { onSaved.run(); } catch (Throwable ignored) { } }
            if (done != null) { try { done.done(ok, ok ? savedUri : null, ok ? savedName : null, ok ? savedBytes : 0L, msg); } catch (Throwable ignored) { } }      // 0.108.0
            a.runOnUiThread(new Runnable() { @Override public void run() { Toast.makeText(a, m, Toast.LENGTH_LONG).show(); } });
        } }, "full-pull").start();
        return true;
    }

    /** 0.43.0: ONE zip with a folder per reading (MG_<start>/...), streamed so only one reading is in memory at a time. Home "Send all new". */
    static void makeBatch(final Activity a, final List<File> htmls, final Runnable onSaved) {
        if (htmls == null || htmls.isEmpty()) { Toast.makeText(a, "Nothing new to send.", Toast.LENGTH_SHORT).show(); return; }
        if (busy) { Toast.makeText(a, "A send is already running.", Toast.LENGTH_SHORT).show(); return; }
        busy = true; Toast.makeText(a, "Collecting " + htmls.size() + " reading" + (htmls.size() == 1 ? "" : "s") + " (about " + 20 * htmls.size() + " seconds)...", Toast.LENGTH_LONG).show();
        new Thread(new Runnable() { @Override public void run() {
            String msg; boolean ok = false; ContentResolver cr = a.getContentResolver(); Uri uri = null;
            try {
                String ver = a.getPackageManager().getPackageInfo(a.getPackageName(), 0).versionName;
                String copy = ExportMark.copyLetter(a);
                String name = "MG_new_" + htmls.size() + "_readings_" + (System.currentTimeMillis() / 1000L) + ".zip";
                uri = newZipUri(cr, name);
                if (uri == null) msg = "Could not save the zip.";
                else {
                    CountOut co;
                    try (OutputStream os = cr.openOutputStream(uri)) {
                        co = new CountOut(os);
                        try (ZipOutputStream z = new ZipOutputStream(co)) {
                            z.setLevel(6);
                            for (File html : htmls) {
                                LinkedHashMap<String, byte[]> files = build(html.getParentFile(), html, ver, copy, "full_pull_batch");
                                addEventsDb(a, files);      // 0.146.0 C1
                                String stamp = html.getName().replaceAll("[^0-9]", ""); String pre = "MG_" + (stamp.length() > 10 ? stamp.substring(0, 10) : stamp) + "/";
                                for (Map.Entry<String, byte[]> e : files.entrySet()) { z.putNextEntry(new ZipEntry(pre + e.getKey())); z.write(e.getValue()); z.closeEntry(); }
                                files.clear();
                            }
                        }
                    }
                    finishZipUri(cr, uri); lastUri = uri; ok = true;
                    msg = "Saved: ready to upload. Download/" + FOLDER + "/" + name + " (" + htmls.size() + " readings, " + String.format(Locale.UK, "%.1f", co.n / 1048576.0) + " MB)";
                }
            } catch (Throwable t) { msg = "The send failed: " + t; try { if (uri != null) cr.delete(uri, null, null); } catch (Throwable ignored) { } }
            busy = false; final String m = msg;
            if (ok && onSaved != null) { try { onSaved.run(); } catch (Throwable ignored) { } }
            a.runOnUiThread(new Runnable() { @Override public void run() { Toast.makeText(a, m, Toast.LENGTH_LONG).show(); } });
        } }, "send-all").start();
    }
}
