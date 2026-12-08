package com.noop.mgecg;

// FILE VERSION 0.123.0 (8 Dec 2026, EXPORTFIX): a Full pull / Send is shown from its start: state 'saving' (the button reads 'Saving... N s' and refreshes every second)
//   until the zip is complete, then 'sent' (the button turns to its 'again' label at once) or 'failed' (back to the idle label; the toast says why). Until 0.122.0 the button
//   kept its idle label during the pull and changed only when the screen was drawn again, so the zip showed in Download before the app showed the pull.
// FILE VERSION 0.109.0 (3 Dec 2026, X7): rebuildReport() lays the R18 per-second records on the strip (StrapDecode.attachR18) before the report is written again.
// FILE VERSION 0.99.0 (28 Nov 2026): begin() also schedules the cuff-reading nudge (EcgReminder); attach() takes its own idle and "again" labels (Today's Full pull button); the Send button everywhere else is unchanged.
// FILE VERSION 0.43.3 (6 Nov 2026): "ready" now needs a real report: on 6 Nov 22:43 the app analysed only 3 stored seconds right after Stop, wrote a 3-second fragment report (hidden from the list) and refresh said "ok" at 6 s, so Send went out without a report; now the report is rebuilt from the strap's history files (rebuildReport) when only a fragment exists. 0.43.0 (6 Nov 2026): ONE "Send" per reading (decode log 50.6 item 1a).
// After Stop the app prepares the complete pull by itself: a strap pull at 12 s (and at 70 s), then every 2 s it checks that the strap's end events (118 and 119) of THIS reading are
// stored, rewrites the report with them (EcgReport.refreshLastWhy, every try noted as refresh_try<n>) and marks the reading ready. The button reads "Preparing... N s", then "Send";
// a tap before it is ready waits and sends when ready. Send saves MG_full_pull_<start>.zip exactly as the old Full pull did (ReadingPull). Works for readings WITHOUT a strap verdict.
// State lives in send_state.csv (startSec,status,epochMs,flag; status prep / ready / sent) so every screen, also the report screen in its own process, shows the same button.

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.widget.TextView;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

final class SendFlow {
    private SendFlow() {}

    static final String STATE = "send_state.csv";
    static final long PREP_CAP_S = 300L, STALE_MS = 420000L;
    private static final Handler H = new Handler(Looper.getMainLooper());

    static final class St { int kind; long stopMs; boolean noEvents; }      // kind 0 none, 1 preparing, 2 ready, 3 sent, 4 saving (0.123.0; stopMs = when the save began)
    /** 0.123.0: a 'saving' state older than this (the app was closed during the pull) no longer counts. */
    static final long SAVE_STALE_MS = 600000L;

    // ------------------------------------------------------------------ state file
    static synchronized void put(File dir, long startSec, String status, String flag) {
        if (dir == null) return;
        try (FileWriter w = new FileWriter(new File(dir, STATE), true)) { w.write(startSec + "," + status + "," + System.currentTimeMillis() + "," + (flag == null ? "" : flag) + "\n"); } catch (Exception ignored) { }
    }

    private static List<String[]> lines(File dir) {
        List<String[]> out = new ArrayList<>();
        if (dir == null) return out;
        File f = new File(dir, STATE); if (!f.exists() || f.length() > 3000000) return out;
        try (BufferedReader br = new BufferedReader(new FileReader(f))) { String ln; while ((ln = br.readLine()) != null) { String[] c = ln.split(",", -1); if (c.length >= 3) out.add(c); } } catch (Exception ignored) { }
        return out;
    }

    /** The newest state of the reading that started within 30 s of startSec (kind 0 when the app never prepared it: then Send works at once). */
    static St status(File dir, long startSec) {
        St s = new St();
        boolean sent = false;
        for (String[] c : lines(dir)) {
            long k; try { k = Long.parseLong(c[0]); } catch (NumberFormatException e) { continue; }
            if (Math.abs(k - startSec) > 30) continue;
            long ms = 0; try { ms = Long.parseLong(c[2]); } catch (NumberFormatException ignored) { }
            String st = c[1];
            if (st.equals("prep")) { s.kind = 1; s.stopMs = ms; s.noEvents = false; }
            else if (st.equals("ready")) { s.kind = 2; s.noEvents = c.length > 3 && c[3].trim().equals("noev"); }
            else if (st.equals("sent")) { s.kind = 3; sent = true; }
            else if (st.equals("saving")) { s.kind = 4; s.stopMs = ms; }                     // 0.123.0
            else if (st.equals("failed")) s.kind = sent ? 3 : 2;
        }
        if (s.kind == 1 && System.currentTimeMillis() - s.stopMs > STALE_MS) s.kind = 2;      // a preparation that never finished (app killed) must not block Send
        if (s.kind == 4 && System.currentTimeMillis() - s.stopMs > SAVE_STALE_MS) s.kind = sent ? 3 : 2;      // 0.123.0: a save the app never finished
        return s;
    }

    /** Readings this app prepared and nobody has sent yet, newest first, at most 8 (phone start seconds). */
    static List<Long> unsent(File dir) {
        List<String[]> ls = lines(dir);
        List<Long> preps = new ArrayList<>(); List<Long> sents = new ArrayList<>();
        for (String[] c : ls) { long k; try { k = Long.parseLong(c[0]); } catch (NumberFormatException e) { continue; } if (c[1].equals("prep") && !preps.contains(k)) preps.add(k); else if (c[1].equals("sent")) sents.add(k); }
        List<Long> out = new ArrayList<>();
        for (long p : preps) { boolean sent = false; for (long s : sents) if (Math.abs(s - p) <= 30) { sent = true; break; } if (!sent) out.add(p); }
        Collections.sort(out, Collections.reverseOrder());
        return out.size() > 8 ? new ArrayList<>(out.subList(0, 8)) : out;
    }

    // ------------------------------------------------------------------ files of a reading
    /** The report file of the reading that started within 30 s of startSec (phone and strap start differ by about 2 s), or null. */
    static File findReport(File dir, long startSec) {
        if (dir == null) return null;
        File best = null; long bd = Long.MAX_VALUE;
        for (File f : NewLookActivity.listReportFiles(dir)) { long u = ProReportMaker.unixOf(f); long d = Math.abs(u - startSec); if (d <= 30 && d < bd) { bd = d; best = f; } }
        return best;
    }

    /** No report yet (or none will come): a report-named file that does not exist, built from the live raw file, so the pull still holds everything else. Null when nothing was recorded. */
    static File pseudoReport(File dir, long startSec) {
        try {
            File bin = ProReportMaker.findBin(dir, startSec); if (bin == null) return null;
            String n = bin.getName(); long u = Long.parseLong(n.substring(17, n.length() - 4));
            return new File(dir, "ecg_report_" + u + ".html");
        } catch (Throwable t) { return null; }
    }

    /** The app's own stored analysis can run before the strap has written the reading to its history (3 of 93 seconds on 6 Nov 22:43). Rebuilds the report from the history files, as the stored analysis would have. Returns a note. */
    static String rebuildReport(File dir, long startSec, long durS) {
        try {
            double lo = startSec - 15, hi = startSec + durS + 30;
            ReadingFrames.Sets S = ReadingFrames.collect(dir, lo, hi);
            java.util.TreeMap<Double, byte[]> by = new java.util.TreeMap<>();
            for (byte[] f : S.r16) { double u = ProAnalysis.u32(f, 15) + ProAnalysis.u16(f, 19) / 32768.0; if (u >= lo && u <= hi) by.put(u, f); }
            if (by.size() < 20) return "rebuild_few_records_" + by.size();
            List<byte[]> mine = new ArrayList<>(by.values());
            EcgReport.reportDir = dir;
            EcgR16Analyzer.Result r = EcgR16Analyzer.analyse(mine);
            EcgR16Analyzer.Strip strip = EcgR16Analyzer.strip(mine);
            try { StrapDecode.attachR18(strip, S.r18); } catch (Throwable ignored) { }      // 0.109.0 (X7-8): optical pulse rate and wrist movement for the strap card
            boolean ok = EcgReport.saveReportFile(r, strip);
            r.sqiReading = null;      // 0.109.0 round 4 (X7e-2, R1 S2): the report is written; lastResult / EcgReport.lastRes no longer hold the whole-reading SQI data
            return ok ? "rebuild_ok_" + mine.size() : "rebuild_not_written_" + mine.size();
        } catch (Throwable t) { return "rebuild_error_" + t.getClass().getSimpleName(); }
    }

    static boolean eventsStored(android.content.Context app, long startSec, long durS) {
        try {
            long from = startSec - 20, to = startSec + durS + 150;
            return !StrapEvents.raw(app, 118, from, to, 1).isEmpty() && !StrapEvents.raw(app, 119, from, to, 1).isEmpty();
        } catch (Throwable t) { return false; }
    }

    // ------------------------------------------------------------------ the preparation after Stop
    /** Called once from EcgPage.finishReading, first thing. pull = ask the strap link for a pull (run on the main thread); onRefreshed = the toast. */
    static void begin(final android.content.Context app, final File dir, final long startSec, final long stopMs, final long durS, final Runnable pull, final Runnable onRefreshed) {
        put(dir, startSec, "prep", "");
        ReadingNotes.put(dir, startSec, "prepare", "start");
        try { EcgReminder.scheduleCuffNudge(app, startSec * 1000L, stopMs); } catch (Throwable ignored) { }      // 0.99.0: three minutes after a reading ends, ask for a cuff reading if none is logged
        new Thread(new Runnable() { @Override public void run() {
            try { prepare(app, dir, startSec, stopMs, durS, pull, onRefreshed); }
            catch (Throwable t) { ReadingNotes.put(dir, startSec, "prepare", "error_" + t.getClass().getSimpleName()); put(dir, startSec, "ready", "noev"); }
        } }, "send-prep").start();
    }

    private static void prepare(android.content.Context app, File dir, long startSec, long stopMs, long durS, Runnable pull, Runnable onRefreshed) throws Exception {
        boolean pulled12 = false, pulled70 = false, noted90 = false, readyMarked = false; int tryNo = 0, rbNo = 0; long nextTry = 0, nextRb = 30; String lastWhy = ""; boolean ev = false;
        while (true) {
            long el = (System.currentTimeMillis() - stopMs) / 1000L;
            if (!pulled12 && el >= 12) { pulled12 = true; if (pull != null) H.post(pull); }
            if (!pulled70 && el >= 70) { pulled70 = true; if (pull != null) H.post(pull); }
            boolean evNow = eventsStored(app, startSec, durS);
            if (evNow && !ev) { ev = true; ReadingNotes.put(dir, startSec, "events_118_119_stored_s", String.valueOf(el)); if (readyMarked) put(dir, startSec, "ready", ""); }
            if (ev && el >= nextTry) {
                String why = EcgReport.refreshLastWhy(startSec);
                if (!why.equals(lastWhy)) { ReadingNotes.put(dir, startSec, "refresh_try" + (++tryNo), why); lastWhy = why; }
                if ("ok".equals(why)) {
                    if (findReport(dir, startSec) != null) {
                        ReadingNotes.put(dir, startSec, "prepare", "ready_" + el + "s"); put(dir, startSec, "ready", "");
                        if (onRefreshed != null) H.post(onRefreshed);
                        return;
                    }
                    ReadingNotes.put(dir, startSec, "refresh_try" + (++tryNo), "ok_but_fragment_report");      // a few stored seconds only: not a report of this reading; keep waiting, rebuild below
                    lastWhy = "ok";
                }
                nextTry = el + (why.startsWith("no_report") || why.startsWith("other_reading") ? 2 : 10);
            }
            if (el >= nextRb && rbNo < 3 && findReport(dir, startSec) == null) {
                String rb = rebuildReport(dir, startSec, durS); ReadingNotes.put(dir, startSec, "report_rebuild" + (++rbNo), rb); nextRb = el + 40;
                if (rb.startsWith("rebuild_ok") && findReport(dir, startSec) != null && !ev) { ReadingNotes.put(dir, startSec, "prepare", "ready_report_rebuilt_" + el + "s"); put(dir, startSec, "ready", "noev"); readyMarked = true; }
                if (rb.startsWith("rebuild_ok")) nextTry = 0;      // events are there: refresh once more at the next tick so the strap card is in
            }
            if (el >= 90 && !noted90) {
                noted90 = true;
                if (!ev) ReadingNotes.put(dir, startSec, "prepare", "no_end_events_90s");
                if (!ev && findReport(dir, startSec) != null) { put(dir, startSec, "ready", "noev"); readyMarked = true; }      // a reading the strap sent no end events for (under 30 s, or none arrived): Send is allowed, the card says so
            }
            if (el >= PREP_CAP_S) {
                ReadingNotes.put(dir, startSec, "prepare", "timeout_events_" + (ev ? "yes" : "no") + "_" + lastWhy);
                put(dir, startSec, "ready", ev ? "" : "noev");
                return;
            }
            Thread.sleep(2000L);
        }
    }

    // ------------------------------------------------------------------ the Send button (any screen)
    private static final class Binding {
        Activity a; TextView b; long startSec; File html; boolean looping, waiting; long tapMs; String idle = "Send", again = "Send again";      // 0.99.0: the labels can differ (Today's Full pull)
        final Runnable loop = new Runnable() { @Override public void run() {
            looping = false;
            try { if (b == null || !b.isAttachedToWindow() || a == null || a.isFinishing()) return; refresh(); } catch (Throwable ignored) { }
        } };
        void refresh() {
            File dir = a.getExternalFilesDir(null);
            St s = status(dir, startSec);
            if (waiting) {
                if (s.kind != 1) { waiting = false; go(); }
                else b.setText("Sending when ready\u2026");
            } else if (s.kind == 1) b.setText("Preparing\u2026 " + Math.max(0, (System.currentTimeMillis() - s.stopMs) / 1000L) + " s");
            else if (s.kind == 4) b.setText("Saving\u2026 " + Math.max(0, (System.currentTimeMillis() - s.stopMs) / 1000L) + " s");      // 0.123.0
            else b.setText(s.kind == 3 ? again : idle);
            if (waiting || s.kind == 1 || s.kind == 4) { if (!looping) { looping = true; b.postDelayed(loop, 1000L); } }
        }
        void go() { doSend(a, startSec, html); refresh(); }
    }

    /** Makes b the Send button of the reading that started at startSec (html = its report file when known). Safe to call again to point it at another reading. */
    static void attach(final Activity a, final TextView b, long startSec, File html) { attach(a, b, startSec, html, "Send", "Send again"); }

    /** 0.99.0: the same button with its own idle and "sent already" labels (Today's "Full pull" / "Pull again"). */
    static void attach(final Activity a, final TextView b, long startSec, File html, String idleLabel, String againLabel) {
        Binding bd = b.getTag() instanceof Binding ? (Binding) b.getTag() : null;
        if (bd == null) {
            final Binding nb = new Binding(); nb.a = a; nb.b = b; b.setTag(nb); bd = nb;
            b.setOnClickListener(new android.view.View.OnClickListener() { @Override public void onClick(android.view.View v) {
                St s = status(a.getExternalFilesDir(null), nb.startSec);
                if (s.kind == 1) { nb.waiting = true; Toast.makeText(a, "It will send as soon as it is ready.", Toast.LENGTH_SHORT).show(); nb.refresh(); }
                else if (s.kind == 4) Toast.makeText(a, "It is being saved.", Toast.LENGTH_SHORT).show();      // 0.123.0
                else nb.go();
            } });
            b.setOnLongClickListener(new android.view.View.OnLongClickListener() { @Override public boolean onLongClick(android.view.View v) { share(a, nb.startSec, nb.html); return true; } });
        }
        bd.a = a; bd.startSec = startSec; bd.html = html; bd.waiting = false; bd.idle = idleLabel; bd.again = againLabel;
        try { bd.refresh(); } catch (Throwable ignored) { }
    }

    static void doSend(final Activity a, final long startSec, File html0) {
        final File dir = a.getExternalFilesDir(null);
        File h = html0 != null && html0.exists() ? html0 : findReport(dir, startSec);
        if (h == null) h = pseudoReport(dir, startSec);
        if (h == null) { Toast.makeText(a, "Nothing is stored for this reading.", Toast.LENGTH_LONG).show(); return; }
        put(dir, startSec, "saving", "");                                     // 0.123.0: shown at once ('Saving... N s'), before the zip can appear in Download
        boolean started = ReadingPull.make(a, h, null, new ReadingPull.Done() {
            @Override public void done(boolean ok, Uri uri, String name, long bytes, String msg) { put(dir, startSec, ok ? "sent" : "failed", ""); }
        });
        if (!started) put(dir, startSec, "failed", "");
    }

    /** Long press on Send: the Android share sheet for the newest saved zip of this reading (no new permission: the file is in this app's own Downloads entry). */
    static void share(Activity a, long startSec, File html0) {
        try {
            Uri u = ReadingPull.lastUri;
            if (u == null) { Toast.makeText(a, "Tap Send first, then long-press to share the saved file.", Toast.LENGTH_LONG).show(); return; }
            Intent i = new Intent(Intent.ACTION_SEND).setType("application/zip").putExtra(Intent.EXTRA_STREAM, u).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            a.startActivity(Intent.createChooser(i, "Send the zip"));
        } catch (Throwable t) { Toast.makeText(a, "Could not open the share sheet.", Toast.LENGTH_SHORT).show(); }
    }

    /** A finished guided test sends itself: waits (without a button, also if the screen is left) until the preparation is over, then saves the zip. */
    static void autoSend(final Activity a, final long startSec) {
        final long t0 = System.currentTimeMillis();
        new Runnable() { @Override public void run() {
            try {
                St s = status(a.getExternalFilesDir(null), startSec);
                if (s.kind == 1 && System.currentTimeMillis() - t0 < 420000L) { H.postDelayed(this, 1500L); return; }
                doSend(a, startSec, null);
            } catch (Throwable ignored) { }
        } }.run();
    }

    // ------------------------------------------------------------------ Home: Send all new
    static int newCount(File dir) { return unsent(dir).size(); }

    /** ONE zip with a folder per reading not yet sent (at most 8). Waits while one of them is still preparing. */
    static void sendAllNew(final Activity a, final TextView label) {
        final File dir = a.getExternalFilesDir(null);
        final List<Long> starts = unsent(dir);
        if (starts.isEmpty()) { Toast.makeText(a, "Nothing new to send.", Toast.LENGTH_SHORT).show(); return; }
        final long t0 = System.currentTimeMillis();
        new Runnable() { @Override public void run() {
            try {
                boolean prep = false; for (long s : starts) if (status(dir, s).kind == 1) { prep = true; break; }
                if (prep && System.currentTimeMillis() - t0 < 420000L) { if (label != null) label.setText("Waiting for the last reading\u2026"); H.postDelayed(this, 1500L); return; }
                final List<File> files = new ArrayList<>(); final List<Long> used = new ArrayList<>();
                for (long s : starts) { File h = findReport(dir, s); if (h == null) h = pseudoReport(dir, s); if (h != null) { files.add(h); used.add(s); } }
                if (files.isEmpty()) { Toast.makeText(a, "Nothing is stored for these readings.", Toast.LENGTH_LONG).show(); return; }
                ReadingPull.makeBatch(a, files, new Runnable() { @Override public void run() { for (long s : used) put(dir, s, "sent", ""); } });
            } catch (Throwable ignored) { }
        } }.run();
    }
}
