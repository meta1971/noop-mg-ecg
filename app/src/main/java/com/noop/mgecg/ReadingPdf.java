package com.noop.mgecg;

// FILE VERSION 0.148.0 (21 Dec 2026): (L) save148: a package entry to the page's own save (Download/MGreports, pending until complete) for the Readings page's Share this reading (RunsZip). The page itself is unchanged.
// FILE VERSION 0.117.0 (6 Dec 2026): B3 (plan117 F5 PDF part): make(a, report, share): share = after saving, the share sheet ("Share the ECG page": ACTION_SEND, application/pdf, the content Uri with a
// read grant and ClipData; ProReportMaker.handOver) instead of opening it; make(a, report) = share false. In Simple mode (UxKit.research false) a failure says only "The PDF could not be made; the report
// itself is safe."; Research mode keeps the reason. The page itself (OnePage) now reads the wear position from the reading's notes.
// FILE VERSION 0.101.0 (29 Nov 2026): NEW. Makes the one-page reading report (OnePage) from the raw file beside a saved report, writes it to Download/MGreports and offers to open it. Android glue only; the page itself is OnePage (tested off the phone).

import android.app.Activity;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.net.Uri;
import android.provider.MediaStore;
import android.widget.Toast;

import java.io.File;
import java.io.OutputStream;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

final class ReadingPdf {
    private ReadingPdf() {}
    private static volatile boolean busy;

    static void make(final Activity a, final File report) { make(a, report, false); }

    /** 0.117.0: share = true hands the saved page to the share sheet ("Share the ECG page") instead of opening it. */
    static void make(final Activity a, final File report, final boolean share) {
        if (report == null) { Toast.makeText(a, "No reading selected.", Toast.LENGTH_SHORT).show(); return; }
        if (busy) { Toast.makeText(a, "A page is already being made.", Toast.LENGTH_SHORT).show(); return; }
        busy = true; Toast.makeText(a, "Making the one-page report (a few seconds)...", Toast.LENGTH_SHORT).show();
        final boolean research = ProReportMaker.research(a);
        new Thread(new Runnable() { @Override public void run() {
            String msg; Uri open = null;
            try {
                File dir = report.getParentFile(); File bin = H10Validation.findBin(dir, H10Validation.unixOf(report));
                if (bin == null) msg = "The raw file of this reading is not on this phone, so the page cannot be made.";
                else {
                    List<byte[]> mine = new ArrayList<byte[]>();
                    for (byte[] f : ProAnalysis.frames(Files.readAllBytes(bin.toPath()))) if (f.length == 1584 && (f[9] & 0xFF) == 16 && ProAnalysis.crcOk(f)) mine.add(f);
                    if (mine.size() < 20) msg = "The raw file holds too few records (" + mine.size() + ") for a page.";
                    else {
                        EcgR16Analyzer.Result res = EcgR16Analyzer.analyse(mine); EcgR16Analyzer.Strip strip = EcgR16Analyzer.stripQuiet(mine);
                        if (res != null) res.sqiReading = null;      // 0.109.0 round 4 (X7e-2, R1 S2): not used for the page; lastResult no longer holds it
                        if (res == null || strip == null || strip.mv.length < 5000) msg = "Not enough clean signal for a page.";
                        else {
                            OnePage.Data d = OnePage.from(res, strip, dir, ScaleSetting.uv());
                            ProPdfAndroid pen = new ProPdfAndroid(); OnePage.render(pen, d);
                            String name = "MG_ECG_page_" + new java.text.SimpleDateFormat("yyyyMMdd_HHmm", Locale.UK).format(new java.util.Date(strip.startUnix * 1000L)) + ".pdf";
                            open = save(a, name, pen);
                            msg = open != null ? "Saved in Download/" + ProReportMaker.FOLDER + ": " + name : "Could not save the page.";
                        }
                    }
                }
            } catch (Throwable t) { msg = "The page failed: " + t.getClass().getSimpleName(); }
            final String m = open == null && !research ? ProReportMaker.FAIL_SIMPLE : msg; final Uri u = open;
            a.runOnUiThread(new Runnable() { @Override public void run() {
                busy = false; Toast.makeText(a, m, Toast.LENGTH_LONG).show();
                if (u != null) ProReportMaker.handOver(a, u, share, "Share the ECG page", "Open the page");
            } });
        } }, "reading-pdf").start();
    }

    static Uri save148(Activity a, String name, ProPdfAndroid pen) throws Exception { return save(a, name, pen); }      // 0.148.0 L: the Readings page's Share this reading saves its page the same way (Download/MGreports)
    private static Uri save(Activity a, String name, ProPdfAndroid pen) throws Exception {
        ContentResolver cr = a.getContentResolver(); ContentValues v = new ContentValues();
        v.put(MediaStore.MediaColumns.DISPLAY_NAME, name); v.put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf"); v.put(MediaStore.MediaColumns.RELATIVE_PATH, "Download/" + ProReportMaker.FOLDER + "/"); v.put(MediaStore.MediaColumns.IS_PENDING, 1);
        Uri uri = cr.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v); if (uri == null) return null;
        try (OutputStream os = cr.openOutputStream(uri)) { pen.write(os); }
        ContentValues done = new ContentValues(); done.put(MediaStore.MediaColumns.IS_PENDING, 0); cr.update(uri, done, null, null);
        return uri;
    }
}
