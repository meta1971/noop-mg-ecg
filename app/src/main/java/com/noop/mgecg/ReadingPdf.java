package com.noop.mgecg;

// FILE VERSION 0.101.0 (29 Nov 2026): NEW. Makes the one-page reading report (OnePage) from the raw file beside a saved report, writes it to Download/MGreports and offers to open it. Android glue only; the page itself is OnePage (tested off the phone).

import android.app.Activity;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Intent;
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

    static void make(final Activity a, final File report) {
        if (report == null) { Toast.makeText(a, "No reading selected.", Toast.LENGTH_SHORT).show(); return; }
        if (busy) { Toast.makeText(a, "A page is already being made.", Toast.LENGTH_SHORT).show(); return; }
        busy = true; Toast.makeText(a, "Making the one-page report (a few seconds)...", Toast.LENGTH_SHORT).show();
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
            final String m = msg; final Uri u = open;
            a.runOnUiThread(new Runnable() { @Override public void run() {
                busy = false; Toast.makeText(a, m, Toast.LENGTH_LONG).show();
                if (u != null) { try { Intent v = new Intent(Intent.ACTION_VIEW).setDataAndType(u, "application/pdf").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK); a.startActivity(Intent.createChooser(v, "Open the page")); } catch (Throwable ignored) { } }
            } });
        } }, "reading-pdf").start();
    }

    private static Uri save(Activity a, String name, ProPdfAndroid pen) throws Exception {
        ContentResolver cr = a.getContentResolver(); ContentValues v = new ContentValues();
        v.put(MediaStore.MediaColumns.DISPLAY_NAME, name); v.put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf"); v.put(MediaStore.MediaColumns.RELATIVE_PATH, "Download/" + ProReportMaker.FOLDER + "/"); v.put(MediaStore.MediaColumns.IS_PENDING, 1);
        Uri uri = cr.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v); if (uri == null) return null;
        try (OutputStream os = cr.openOutputStream(uri)) { pen.write(os); }
        ContentValues done = new ContentValues(); done.put(MediaStore.MediaColumns.IS_PENDING, 0); cr.update(uri, done, null, null);
        return uri;
    }
}
