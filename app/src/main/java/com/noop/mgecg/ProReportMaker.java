package com.noop.mgecg;

// FILE VERSION 0.151.0 (23 Dec 2026): (H10AUTO) make: a lead run whose H10 was started by the run itself gets no extra H10 page (note lead_h10_auto), as when the switch was off for a run. One line.
// FILE VERSION 0.151.0 (23 Dec 2026): (SAFELINE) page 1 carries the safety line, or the warning of HrGuards (ecg-guard in the report head).
// FILE VERSION 0.149.0 (21 Dec 2026): (P) DOCREPORT D1: page 1 of the Pro PDF gets the two labelled rhythm checks (RhythmStatement.twoChecks149 of the same statement).
// FILE VERSION 0.148.0 (21 Dec 2026): (B) FIX ROUND S6 (REVIEW148C SHOULD-6): the history fallback of statementFor (reports without the ecg-strap meta) takes byte 27 first (StrapVerdict.categoryHr148), as the live screen, log and history do.
// FILE VERSION 0.129.0 (10 Dec 2026): (SAFEKEEP, review fix S 6) findH10 / findH10All also find H10 ECG files the nightly archive packed (H10Validation.packedH10*: unpacked, checked, into the cache).
// FILE VERSION 0.117.0 (6 Dec 2026): B3 (plan117 F5 PDF part, F7, F8): make(a, html, share): share = after saving, hand the PDF to the share sheet (ACTION_SEND, application/pdf, the content Uri with a read
// grant and ClipData) instead of opening it; make(a, html) = share false. The report's time in local time with its zone (PdfLayout.whenLocal; was UTC), the lead from the reading's notes
// (PdfLayout.leadShort) and the rhythm in plain words (RhythmStatement, page 1's first bullet) go into ProPdf.Info. In Simple mode (UxKit.research false) a failure says only
// "The PDF could not be made; the report itself is safe."; Research mode keeps the reason. statementFor / inputFor: the statement of a saved report from its metas, the strap's verdict
// (meta ecg-strap, else the ECG history entry, else the Pro analysis's own) and the history's clean seconds and beat gaps (RhythmActivity uses them for old reports). No number changes.
// FILE VERSION 0.116.0 (6 Dec 2026): the first page's note opens with the method line of the analysis (ProAnalysis.methodNote): 'Strap high-pass x.xxx Hz undone' (or 'not undone') and, when the lead was turned over, 'Lead read inverted (strap polarity)'.
// FILE VERSION 0.23.0 (28 Oct 2026): makes the professional ECG report (PDF) for one saved reading, from the reading's own live raw frames, and saves it in Download/MGreports.

import android.app.Activity;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Intent;
import android.net.Uri;
import android.provider.MediaStore;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.util.Locale;
import java.util.TimeZone;

final class ProReportMaker {
    private ProReportMaker() {}
    static final String FOLDER = "MGreports" + CopyB.SFX;
    private static volatile boolean busy;

    /** The reading's saved report is ecg_report_<unix>.html; the live raw frames are realtime_ecg_bin_<unix>.bin saved within a few seconds of it. 0.23.2: the LARGEST file within 30 s (a one-frame stub written just before the session start event used to win as the nearest name). */
    static File findBin(File dir, long unix) {
        File best = null; long bl = -1;
        File[] fs = dir.listFiles(); if (fs == null) return null;
        for (File f : fs) {
            String n = f.getName(); if (!n.startsWith("realtime_ecg_bin_") || !n.endsWith(".bin")) continue;
            try { long s = Long.parseLong(n.substring(17, n.length() - 4)); long d = Math.abs(s - unix); if (d <= 30 && f.length() > bl) { bl = f.length(); best = f; } } catch (NumberFormatException ignored) { }
        }
        return best;
    }
    /** An H10 recording that was running when the reading started (file name = its start in unix seconds). */
    static File findH10(File dir, double readingStart, double readingSeconds) {
        File best = null; long bs = -1; File[] fs = dir.listFiles(); if (fs == null) return null;
        for (File f : fs) {
            String n = f.getName(); if (!n.startsWith("h10_ecg_") || !n.endsWith(".csv")) continue;
            try { long s = Long.parseLong(n.substring(8, n.length() - 4)); if (s <= readingStart + 5 && s >= readingStart - 1800 && s > bs) { bs = s; best = f; } } catch (NumberFormatException ignored) { }
        }
        if (best == null) best = H10Validation.packedH10(dir, readingStart, readingStart - 1800, readingStart + 5, true);      // 0.129.0: one the nightly archive packed
        return best;
    }
    /** 0.34.1: every H10 ECG file that overlaps the reading: the one running at its start and any that began (after a reconnect) before it ended, oldest first. */
    static java.util.List<File> findH10All(File dir, double readingStart, double readingSeconds) {
        java.util.List<File> out = new java.util.ArrayList<File>(); File first = null; long fs0 = -1; File[] all = dir.listFiles(); if (all == null) return out;
        for (File f : all) {
            String n = f.getName(); if (!n.startsWith("h10_ecg_") || !n.endsWith(".csv")) continue;
            try { long st = Long.parseLong(n.substring(8, n.length() - 4)); if (st <= readingStart + 5 && st >= readingStart - 1800 && st > fs0) { fs0 = st; first = f; } else if (st > readingStart + 5 && st <= readingStart + readingSeconds + 5) out.add(f); } catch (NumberFormatException ignored) { }
        }
        if (first == null) first = H10Validation.packedH10(dir, readingStart, readingStart - 1800, readingStart + 5, true);      // 0.129.0: packed by the nightly archive
        if (first != null) out.add(first);
        for (File p : H10Validation.packedH10All(dir, readingStart, readingStart + 5.0001, readingStart + readingSeconds + 5)) out.add(p);
        java.util.Collections.sort(out, new java.util.Comparator<File>() { @Override public int compare(File a, File b) { return a.getName().compareTo(b.getName()); } });
        return out;
    }
    static long unixOf(File html) { String d = html.getName().replaceAll("[^0-9]", ""); try { return Long.parseLong(d.length() > 10 ? d.substring(0, 10) : d); } catch (Exception e) { return 0L; } }

    static void make(final Activity a, final File html) { make(a, html, false); }

    /** The simple-mode failure line (plan117 section 4). */
    static final String FAIL_SIMPLE = "The PDF could not be made; the report itself is safe.";

    /** UxKit.research(a), false on any error (B2's switch; Simple shows plain failure words). */
    static boolean research(Activity a) { try { return UxKit.research(a); } catch (Throwable t) { return false; } }

    /** 0.117.0: share = true hands the saved PDF to the share sheet ("Share the ECG report") instead of opening it. */
    static void make(final Activity a, final File html, final boolean share) {
        if (html == null) { Toast.makeText(a, "No reading selected.", Toast.LENGTH_SHORT).show(); return; }
        if (busy) { Toast.makeText(a, "A report is already being made.", Toast.LENGTH_SHORT).show(); return; }
        busy = true;
        final boolean research = research(a);
        Toast.makeText(a, "Making the professional report (about 15 seconds)...", Toast.LENGTH_LONG).show();
        new Thread(new Runnable() { @Override public void run() {
            String msg; Uri open = null; boolean failed = true;
            try {
                File dir = html.getParentFile(); File bin = findBin(dir, unixOf(html));
                if (bin == null) msg = "No live raw frames were saved for this reading (readings before 0.17.0, or with live raw switched off, cannot be analysed at 500 Hz).";
                else if (bin.length() > 60L * 1024 * 1024) msg = "The frame file of this reading is too large to analyse here.";
                else {
                    byte[] binBytes = Files.readAllBytes(bin.toPath()); java.util.Set<Long> rej = null;
                    try { java.util.List<byte[]> fr0 = ProAnalysis.frames(binBytes); if (!fr0.isEmpty()) { long a0 = ProAnalysis.u32(fr0.get(0), 15), a1 = ProAnalysis.u32(fr0.get(fr0.size() - 1), 15); rej = ProDetect.motionRejects(ReadingFrames.collect(dir, a0, a1).r21); } } catch (Throwable ignored) { rej = null; }      // 0.26.1: wrist-movement seconds
                    ProAnalysis.Result r = ProAnalysis.analyse(binBytes, rej);
                    if (r == null) msg = "The report cannot be made: " + ProAnalysis.why + ". It needs 20 seconds of frames, a stretch of 8 clean seconds and at least 30 clean beats.";
                    else {
                        try { r.tag = ReadingTag.forReading(dir, r.t0); ReadingFrames.Sets stored = ReadingFrames.collect(dir, r.t0 - 600, r.t0 + r.seconds); r.pat = ProDetect.pat(r, stored.r20); r.ex = ProDetect.exercise(r, stored.r18); r.opt = ProDetect.optics(stored.r20, r.t0, r.t0 + r.seconds); r.bcg = ProDetect.bcg(r, stored.r21); r.gates = ProDetect.gates(stored.r18, r.t0, r.t0 + r.seconds); } catch (Throwable ignored) { r.pat = null; }
                        H10Compare.Result h = null; File hf = findH10(dir, r.t0, r.seconds);
                        if (hf != null && LeadH10Auto.noPage(dir, unixOf(html))) hf = null;      // 0.151.0 H10AUTO
                        if (hf != null) { try { h = H10Compare.compare(r, H10Compare.read(hf)); } catch (Throwable ignored) { h = null; } }
                        ProPdf.Info info = new ProPdf.Info(); info.when = PdfLayout.whenLocal((long) r.t0, TimeZone.getDefault()); info.fileName = html.getName();      // 0.117.0: local time and zone
                        try { info.lead = PdfLayout.leadShort(OnePage.position(dir, unixOf(html))); } catch (Throwable ignored) { }
                        try { info.rhythm = RhythmStatement.oneLine(statementFor(a, html, r.strapCode, r.strapMask, r.strapHr)); } catch (Throwable ignored) { info.rhythm = ""; }
                        try { info.safe151 = safe151(statementFor(a, html, r.strapCode, r.strapMask, r.strapHr)); } catch (Throwable ignored) { info.safe151 = ""; }      // 0.151.0 SAFELINE
                        try { info.checks149 = RhythmStatement.twoChecks149(statementFor(a, html, r.strapCode, r.strapMask, r.strapHr)); } catch (Throwable ignored) { info.checks149 = null; }      // 0.149.0 P: P1 (DOCREPORT D1): the two labelled checks for page 1
                        try { info.hold155 = ProPdf.hold155(statementFor(a, html, r.strapCode, r.strapMask, r.strapHr), r); } catch (Throwable ignored) { info.hold155 = ""; }      // 0.155.0 PDFHOLD
                        info.note = ProAnalysis.methodNote(r) + " Source files: " + bin.getName() + (hf != null ? ", " + hf.getName() : "") + ". App build " + a.getPackageManager().getPackageInfo(a.getPackageName(), 0).versionName + ".";
                        ProPdfAndroid pen = new ProPdfAndroid(); ProPdf.render(pen, r, h, info);
                        String name = "MG_ECG_report_" + new java.text.SimpleDateFormat("yyyyMMdd_HHmm", Locale.UK).format(new java.util.Date((long) (r.t0 * 1000))) + ".pdf";
                        open = save(a, name, pen); failed = open == null;
                        msg = open != null ? "Saved in Download/" + FOLDER + ": " + name + (h != null && h.nPaired >= 20 ? " (with the H10 check)" : "") : "Could not save the report.";
                    }
                }
            } catch (Throwable t) { msg = "The report failed: " + t; }
            final String m = failed && !research ? FAIL_SIMPLE : msg; final Uri u = open;
            a.runOnUiThread(new Runnable() { @Override public void run() {
                busy = false; Toast.makeText(a, m, Toast.LENGTH_LONG).show();
                if (u != null) handOver(a, u, share, "Share the ECG report", "Open the report");
            } });
        } }, "pro-report").start();
    }

    /** 0.117.0: open the saved PDF, or (share) offer it to other apps: ACTION_SEND, application/pdf, the content Uri in EXTRA_STREAM and ClipData, with a read grant. Never throws. */
    static void handOver(Activity a, Uri u, boolean share, String shareTitle, String openTitle) {
        try {
            if (share) {
                Intent s = new Intent(Intent.ACTION_SEND).setType("application/pdf").putExtra(Intent.EXTRA_STREAM, u).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                s.setClipData(android.content.ClipData.newRawUri("ECG PDF", u));
                Intent c = Intent.createChooser(s, shareTitle); c.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION); a.startActivity(c);
            } else {
                Intent v = new Intent(Intent.ACTION_VIEW).setDataAndType(u, "application/pdf").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
                a.startActivity(Intent.createChooser(v, openTitle));
            }
        } catch (Throwable ignored) { }
    }

    /**
     * 0.117.0: the rhythm statement of a saved report. The app's word, grade and heart rate from its metas (ecg-rhythm, ecg-grade, ecg-hr); the strap's verdict from the meta ecg-strap
     * ("code/mask/hr", 0.117.0 reports), else the ECG history entry that started within 20 s (code, mask, liveHr or avgHr, as the stored category), else the given values (-1 = none);
     * clean seconds and beat gaps from the history entry's stored analysis. Read on a worker thread.
     */
    static RhythmStatement.Statement statementFor(android.content.Context c, File report, int code, int mask, int hr) {
        String head = null;
        try (java.io.FileInputStream in = new java.io.FileInputStream(report)) { byte[] b = new byte[16000]; int n = in.read(b); head = n <= 0 ? null : new String(b, 0, n, "UTF-8"); } catch (Throwable ignored) { }
        int[] hist = { -1, -1, -1, -1, -1, -1 };      // code, mask, hr, usable s, total s, intervals
        try {
            long unix = unixOf(report);
            org.json.JSONArray arr = new org.json.JSONArray(c.getSharedPreferences("labrador_ecg_control", android.content.Context.MODE_PRIVATE).getString("ecg_history_json", "[]"));
            for (int i = arr.length() - 1; i >= 0; i--) {
                org.json.JSONObject o = arr.optJSONObject(i);
                if (o == null || unix <= 0 || Math.abs(o.optLong("start") - unix) > 20L) continue;
                // was: if (o.has("code")) { hist[0] = o.optInt("code", -1); hist[1] = o.optInt("mask", -1); int live = o.optInt("liveHr", 0), avg = o.optInt("avgHr", 0); hist[2] = live > 0 ? live : avg > 0 ? avg : -1; }      // 0.148.0 B (was)
                if (o.has("code")) { hist[0] = o.optInt("code", -1); hist[1] = o.optInt("mask", -1); int live = o.optInt("liveHr", 0), avg = o.optInt("avgHr", 0), h148 = StrapVerdict.categoryHr148(avg, live); hist[2] = h148 > 0 ? h148 : -1; }      // 0.148.0 B: FIX ROUND S6 (REVIEW148C SHOULD-6): byte 27 (the 30-s average) first, as every other verdict path
                if (o.has("stop") && o.optLong("stop") > o.optLong("start")) hist[4] = (int) (o.optLong("stop") - o.optLong("start"));
                org.json.JSONObject sd = o.optJSONObject("stored");
                if (sd != null) { hist[3] = sd.optInt("usableS", -1); hist[5] = sd.optInt("intervals", -1); }
                break;
            }
        } catch (Throwable ignored) { }
        return RhythmStatement.of(inputFor(head, hist, code, mask, hr));
    }

    // 0.151.0 SAFELINE begin
    /** Page 1's first line: the guard's warning (this PDF measures the beats itself), or 'not an all-clear' when the rhythm was not judged; "" otherwise. */
    static String safe151(RhythmStatement.Statement s) {
        if (s == null || s.in149 == null) return "";
        if (s.in149.guard151 != null) return SafeWords151.PDF_GUARD + s.in149.guard151;
        return SafeWords151.open(s.in149.appWord) || s.kind == RhythmStatement.NOT_JUDGED ? "Rhythm: " + (SafeWords151.open(s.in149.appWord) ? s.in149.appWord : "Not judged") + ". " + SafeWords151.NOT_CLEAR : "";
    }
    // 0.151.0 SAFELINE end
    /** Pure: the statement's input from a report head and the history values {code, mask, hr, usable s, total s, intervals} (-1 = none); code / mask / hr: the fallback verdict. */
    static RhythmStatement.Input inputFor(String head, int[] hist, int code, int mask, int hr) {
        RhythmStatement.Input in = new RhythmStatement.Input();
        String h = head == null ? "" : head;
        String w = OwnRange.meta(h, "ecg-rhythm"), g = OwnRange.meta(h, "ecg-grade"), hrm = OwnRange.meta(h, "ecg-hr"), st = OwnRange.meta(h, "ecg-strap");
        in.appWord = w == null || w.equals("-") ? null : w;
        in.grade = g != null && g.length() > 0 && "ABCD".indexOf(g.charAt(0)) >= 0 ? g.charAt(0) : '-';
        try { in.appHr = hrm == null ? Double.NaN : Double.parseDouble(hrm); } catch (NumberFormatException e) { in.appHr = Double.NaN; }
        HrGuards.into(in, OwnRange.meta(h, "ecg-guard"));      // 0.151.0 HRFIX
        int[] meta = parseStrap(st);
        if (meta != null) { in.strapCode = meta[0]; in.strapMask = meta[1]; in.strapHr = meta[2]; }
        else if (hist != null && hist[0] >= 0) { in.strapCode = hist[0]; in.strapMask = hist[1]; in.strapHr = hist[2]; }
        else { in.strapCode = code; in.strapMask = mask; in.strapHr = hr; }
        if (hist != null) { in.usableS = hist[3]; in.totalS = hist[4]; in.intervals = hist[5]; }
        return in;
    }

    /** "1/0/64" (meta ecg-strap: code / mask / hr; "-" parts = -1) -> {1, 0, 64}; null when absent or not three parts. */
    static int[] parseStrap(String v) {
        if (v == null) return null;
        String[] p = v.trim().split("\\s*[/,;]\\s*");
        if (p.length != 3) return null;
        int[] o = new int[3];
        for (int i = 0; i < 3; i++) { try { o[i] = Integer.parseInt(p[i].trim()); } catch (NumberFormatException e) { o[i] = -1; } }
        return o[0] < 0 ? null : o;
    }

    private static Uri save(Activity a, String name, ProPdfAndroid pen) throws Exception {
        ContentResolver cr = a.getContentResolver(); ContentValues v = new ContentValues();
        v.put(MediaStore.MediaColumns.DISPLAY_NAME, name); v.put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf"); v.put(MediaStore.MediaColumns.RELATIVE_PATH, "Download/" + FOLDER + "/"); v.put(MediaStore.MediaColumns.IS_PENDING, 1);
        Uri uri = cr.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v); if (uri == null) return null;
        try (OutputStream os = cr.openOutputStream(uri)) { pen.write(os); }
        ContentValues done = new ContentValues(); done.put(MediaStore.MediaColumns.IS_PENDING, 0); cr.update(uri, done, null, null);
        return uri;
    }

    /** 0.23.1: writes the bundled analysis code (Python reference and the Java port) to Download/MGreports/MG_ECG_analysis_code.zip. */
    static void saveCode(final Activity a) {
        new Thread(new Runnable() { @Override public void run() {
            String msg;
            try {
                ContentResolver cr = a.getContentResolver(); ContentValues v = new ContentValues();
                v.put(MediaStore.MediaColumns.DISPLAY_NAME, "MG_ECG_analysis_code.zip"); v.put(MediaStore.MediaColumns.MIME_TYPE, "application/zip"); v.put(MediaStore.MediaColumns.RELATIVE_PATH, "Download/" + FOLDER + "/"); v.put(MediaStore.MediaColumns.IS_PENDING, 1);
                Uri uri = cr.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
                if (uri == null) msg = "Could not save the analysis code.";
                else { try (OutputStream os = cr.openOutputStream(uri)) { os.write(AnalysisCodeData.bytes()); } ContentValues done = new ContentValues(); done.put(MediaStore.MediaColumns.IS_PENDING, 0); cr.update(uri, done, null, null); msg = "Saved in Download/" + FOLDER + ": MG_ECG_analysis_code.zip"; }
            } catch (Throwable t) { msg = "Could not save the analysis code: " + t; }
            final String m = msg; a.runOnUiThread(new Runnable() { @Override public void run() { Toast.makeText(a, m, Toast.LENGTH_LONG).show(); } });
        } }, "save-code").start();
    }
}
