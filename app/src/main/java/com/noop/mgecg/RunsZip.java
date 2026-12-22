package com.noop.mgecg;

// FILE VERSION 0.148.0 (21 Dec 2026): (L) NEW. The Readings page's two sharing actions (Android glue; the plan, names, manifest and README are ReadingsLib, tested off the phone).
//   SEND RUNS: ONE zip of the readings he picks (a day's 'Send day', or what the filters show: 'Send these'), at most ReadingsLib.SEND_MAX (a lead session never cut in half), in
//   Download/MGpull<copy>/MG_runs_<copy>_<date or range>_<n>.zip: 00_README.txt, 00_MANIFEST.csv, then one folder per reading in time order (the reading's Full pull files, ReadingPull.build
//   + events_db.csv, exactly as a Full pull makes them, minus unknown_frames_*.hex, the raw device-info frames that can hold the strap serial), a lead session's readings inside their session
//   folder with packets/ (every strap's packet of those runs this copy holds, as stored) and session.txt. It replaces the piecemeal Full pulls of a day. Streamed one reading at a time (as
//   Send all new); the zip stays pending (invisible) until complete; then the share sheet. SHARE THIS READING: the one-page PDF (the page ReadingPdf makes, Download/MGreports) and the
//   reading's own zip (the same layout with one reading) in one share sheet; the zip alone when the page cannot be made. Reads only; writes only the new zip and page through the Full pull's
//   and the page's own MediaStore saves (ReadingPull.newZip148 / finishZip148, ReadingPdf.save148). No strap command, no table, no network, no delete (a failed zip stays pending and the
//   system drops it).

import android.app.Activity;
import android.content.ClipData;
import android.content.ContentResolver;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;

import java.io.File;
import java.io.FilterOutputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TimeZone;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

final class RunsZip {
    private RunsZip() {}

    private static volatile boolean busy;
    /** True while a Send runs / Share this reading or a Full pull runs (one zip at a time). */
    static boolean busy() { return busy || ReadingPull.busy(); }

    private static final class CountOut extends FilterOutputStream {
        long n; CountOut(OutputStream o) { super(o); }
        @Override public void write(int b) throws java.io.IOException { out.write(b); n++; }
        @Override public void write(byte[] b, int off, int len) throws java.io.IOException { out.write(b, off, len); n += len; }
    }

    private static void put(ZipOutputStream z, String path, byte[] b) throws java.io.IOException { z.putNextEntry(new ZipEntry(path)); z.write(b); z.closeEntry(); }

    /** Writes the whole zip (README, MANIFEST, the folders) to os. Worker thread. Returns the readings written. */
    static int write(Activity a, OutputStream os, List<ReadingsIndex.Item> chosen, String ver, String copy, TimeZone tz) throws Exception {
        List<ReadingsIndex.Item> nf = new ArrayList<ReadingsIndex.Item>(chosen);
        java.util.Collections.sort(nf, new java.util.Comparator<ReadingsIndex.Item>() { @Override public int compare(ReadingsIndex.Item x, ReadingsIndex.Item y) { return Long.compare(y.ts, x.ts); } });
        Map<String, ReadingsLib.Session> sess = new HashMap<String, ReadingsLib.Session>();
        for (Object o : ReadingsLib.rows(nf)) if (o instanceof ReadingsLib.Session) sess.put(ReadingsLib.sessionFolder((ReadingsLib.Session) o, tz) + "/", (ReadingsLib.Session) o);
        Map<Long, ReadingsIndex.Item> by = new HashMap<Long, ReadingsIndex.Item>(); for (ReadingsIndex.Item it : chosen) by.put(it.ts, it);
        File pd = LeadLink.dir(a); Set<String> done = new HashSet<String>(); int n = 0;
        try (ZipOutputStream z = new ZipOutputStream(os)) {
            z.setLevel(6);
            put(z, ReadingsLib.README, ReadingsLib.readme(ExportMark.line(ver, copy, "runs"), chosen.size(), sess.size(), ReadingsLib.rangeText(chosen, tz)).getBytes("UTF-8"));
            put(z, ReadingsLib.MANIFEST, ReadingsLib.manifest(chosen, tz).getBytes("UTF-8"));
            for (String[] p : ReadingsLib.plan(chosen, tz)) {
                ReadingsIndex.Item it = by.get(Long.parseLong(p[0])); if (it == null) continue;
                if (it.file == null || !it.file.exists()) { put(z, p[1] + "NOT_FOUND.txt", "The report file of this reading is no longer on the phone.\n".getBytes("UTF-8")); continue; }
                LinkedHashMap<String, byte[]> files;
                try { files = ReadingPull.build(it.file.getParentFile(), it.file, ver, copy, "runs"); }
                catch (Throwable t) { put(z, p[1] + "NOT_COLLECTED.txt", ("This reading's files could not be collected (" + t.getClass().getSimpleName() + "); its Full pull may still work.\n").getBytes("UTF-8")); continue; }
                ReadingPull.addEventsDb(a, files);
                for (Map.Entry<String, byte[]> e : files.entrySet()) if (ReadingsLib.keepMember(e.getKey())) put(z, p[1] + e.getKey(), e.getValue());
                files.clear(); n++;
                if (!p[2].isEmpty() && done.add(p[2])) {
                    ReadingsLib.Session s = sess.get(p[2]);
                    if (s != null) {
                        put(z, p[2] + "session.txt", ReadingsLib.sessionText(s, tz).getBytes("UTF-8"));
                        for (ReadingsIndex.Item r : s.runs) for (ReadingsLib.Pkt k : r.lx.pkts) {
                            File f = new File(pd, ReadingsLib.pktFile(k));
                            if (f.isFile() && f.length() <= LeadStore.MAX_FILE) put(z, p[2] + "packets/" + f.getName(), Files.readAllBytes(f.toPath()));
                        }
                    }
                }
            }
        }
        return n;
    }

    /** Send runs: the chosen readings (capped) as ONE zip, then the share sheet. */
    static void send(final Activity a, List<ReadingsIndex.Item> chosen0) {
        final List<ReadingsIndex.Item> chosen = ReadingsLib.capped(chosen0);
        if (chosen.isEmpty()) { Toast.makeText(a, "Nothing to send.", Toast.LENGTH_SHORT).show(); return; }
        if (busy()) { Toast.makeText(a, "A send is already running.", Toast.LENGTH_SHORT).show(); return; }
        busy = true;
        final int cut = chosen0 == null ? 0 : chosen0.size() - chosen.size();
        Toast.makeText(a, "Collecting " + chosen.size() + " reading" + (chosen.size() == 1 ? "" : "s") + " into one zip (about " + 20 * chosen.size() + " seconds)\u2026", Toast.LENGTH_LONG).show();
        new Thread(new Runnable() { @Override public void run() {
            String msg; Uri uri = null; boolean ok = false; ContentResolver cr = a.getContentResolver();
            try {
                TimeZone tz = TimeZone.getDefault();
                String ver = a.getPackageManager().getPackageInfo(a.getPackageName(), 0).versionName, copy = ExportMark.copyLetter(a);
                String name = ReadingsLib.zipName(copy, chosen, tz);
                uri = ReadingPull.newZip148(cr, name);
                if (uri == null) msg = "Could not save the zip.";
                else {
                    CountOut co; int n;
                    try (OutputStream os = cr.openOutputStream(uri)) { co = new CountOut(os); n = write(a, co, chosen, ver, copy, tz); }
                    ReadingPull.finishZip148(cr, uri); ok = true;
                    msg = "Saved: Download/" + ReadingPull.FOLDER + "/" + name + " (" + n + " reading" + (n == 1 ? "" : "s") + ", " + String.format(Locale.UK, "%.1f", co.n / 1048576.0) + " MB)"
                        + (cut > 0 ? ". " + cut + " older reading" + (cut == 1 ? " was" : "s were") + " left for another zip (" + ReadingsLib.SEND_MAX + " at most)." : ".");
                }
            } catch (Throwable t) { msg = "The send failed: " + t.getClass().getSimpleName(); }
            busy = false; final String m = msg; final Uri u = ok ? uri : null;
            a.runOnUiThread(new Runnable() { @Override public void run() {
                Toast.makeText(a, m, Toast.LENGTH_LONG).show();
                if (u != null) hand(a, java.util.Collections.singletonList(u), "application/zip", "Send the runs");
            } });
        } }, "send-runs").start();
    }

    /** Share this reading: its one-page PDF and its own zip (the Send runs layout, one reading) in one share sheet. */
    static void shareOne(final Activity a, final ReadingsIndex.Item it) {
        if (it == null || it.file == null) { Toast.makeText(a, "No reading selected.", Toast.LENGTH_SHORT).show(); return; }
        if (busy()) { Toast.makeText(a, "A send is already running.", Toast.LENGTH_SHORT).show(); return; }
        busy = true; Toast.makeText(a, "Making the page and the data zip of this reading (about 30 seconds)\u2026", Toast.LENGTH_LONG).show();
        new Thread(new Runnable() { @Override public void run() {
            String msg; final List<Uri> out = new ArrayList<Uri>(); ContentResolver cr = a.getContentResolver(); boolean page = false;
            try {
                try { Uri pdf = page(a, it.file); if (pdf != null) { out.add(pdf); page = true; } } catch (Throwable ignored) { }
                TimeZone tz = TimeZone.getDefault();
                String ver = a.getPackageManager().getPackageInfo(a.getPackageName(), 0).versionName, copy = ExportMark.copyLetter(a);
                List<ReadingsIndex.Item> one = java.util.Collections.singletonList(it);
                String name = "MG_reading_" + ReadingsLib.safe(copy) + "_" + ReadingsLib.fmt("yyyy-MM-dd_HHmm", it.ts * 1000L, tz) + "_" + it.ts + ".zip";
                Uri uri = ReadingPull.newZip148(cr, name);
                if (uri != null) { try (OutputStream os = cr.openOutputStream(uri)) { write(a, os, one, ver, copy, tz); } ReadingPull.finishZip148(cr, uri); out.add(uri); }
                msg = out.isEmpty() ? "Could not make the page or the zip." : page ? "The page and the data zip are ready." : "The data zip is ready (the page needs this reading's raw file, which is not on the phone).";
            } catch (Throwable t) { msg = "Sharing failed: " + t.getClass().getSimpleName(); }
            busy = false; final String m = msg;
            a.runOnUiThread(new Runnable() { @Override public void run() {
                Toast.makeText(a, m, Toast.LENGTH_LONG).show();
                if (!out.isEmpty()) hand(a, out, out.size() > 1 ? "*/*" : "application/zip", "Share this reading");
            } });
        } }, "share-reading").start();
    }

    /** The one-page report of a saved reading, made as ReadingPdf makes it, saved in Download/MGreports; null when the raw file is not here or the signal is too short. Worker thread. */
    static Uri page(Activity a, File report) throws Exception {
        File dir = report.getParentFile(); File bin = H10Validation.findBin(dir, H10Validation.unixOf(report));
        if (bin == null) return null;
        List<byte[]> mine = new ArrayList<byte[]>();
        for (byte[] f : ProAnalysis.frames(Files.readAllBytes(bin.toPath()))) if (f.length == 1584 && (f[9] & 0xFF) == 16 && ProAnalysis.crcOk(f)) mine.add(f);
        if (mine.size() < 20) return null;
        EcgR16Analyzer.Result res = EcgR16Analyzer.analyse(mine); EcgR16Analyzer.Strip strip = EcgR16Analyzer.stripQuiet(mine);
        if (res != null) res.sqiReading = null;
        if (res == null || strip == null || strip.mv.length < 5000) return null;
        OnePage.Data d = OnePage.from(res, strip, dir, ScaleSetting.uv());
        ProPdfAndroid pen = new ProPdfAndroid(); OnePage.render(pen, d);
        String name = "MG_ECG_page_" + new java.text.SimpleDateFormat("yyyyMMdd_HHmm", Locale.UK).format(new java.util.Date(strip.startUnix * 1000L)) + ".pdf";
        return ReadingPdf.save148(a, name, pen);
    }

    /** The share sheet for one or more saved files (read grant on each). */
    static void hand(Activity a, List<Uri> us, String type, String title) {
        try {
            Intent s;
            if (us.size() == 1) s = new Intent(Intent.ACTION_SEND).setType(type).putExtra(Intent.EXTRA_STREAM, us.get(0));
            else s = new Intent(Intent.ACTION_SEND_MULTIPLE).setType(type).putParcelableArrayListExtra(Intent.EXTRA_STREAM, new ArrayList<Uri>(us));
            ClipData cd = ClipData.newRawUri(title, us.get(0)); for (int i = 1; i < us.size(); i++) cd.addItem(new ClipData.Item(us.get(i)));
            s.setClipData(cd); s.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            Intent c = Intent.createChooser(s, title); c.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION); a.startActivity(c);
        } catch (Throwable t) { Toast.makeText(a, "Could not open the share sheet.", Toast.LENGTH_SHORT).show(); }
    }
}
