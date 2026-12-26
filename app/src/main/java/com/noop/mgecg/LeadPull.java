package com.noop.mgecg;

// FILE VERSION 0.147.0 (19 Dec 2026): (CRASHLOG) onCreate installs CrashLog (AUDIT-STABLE S3; FIX-A NEEDS, applied at the merge): a copy whose process is started by this provider records an uncaught crash too.
// FILE VERSION 0.147.0 (19 Dec 2026): (E1) the provider also serves a copy's export-everything part (servable(): a Full pull name, as before, or ExportAll.isZipName); registerServed() for it. Nothing else changed (bundle, H10 part and their levels untouched).
import android.content.ContentProvider;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.os.Binder;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import android.provider.MediaStore;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.zip.Deflater;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

// FILE VERSION 0.136.0 (12 Dec 2026, H10): copy A's bundle zip also holds H10/: the Polar H10 rows of the run window (H10Slice: frame arrival in [shared start - 30 s, run end + 15 s], copied
//  byte for byte from copy A's h10_ecg files, split files joined) as H10/h10_ecg_slice_<shared start ms>.csv, and H10/h10_run.txt (source files, row counts, window, the H10Clock fits: fs on the H10
//  and the phone clock, frame lateness median / p90 / max); with no H10 rows only h10_run.txt, saying so. The run's end = the latest of this copy's own stop (after()) and the other copies' newest
//  status time (LeadLink.peer), else the run's cap. run_bundle.txt gains one 'H10: ...' line (no reader of that file in the app; free text). The copies' pull zips are copied exactly as before
//  (unchanged bytes); copies B and C make their bundle exactly as before. Log line LEAD_BUNDLE_H10. NOT RUN ON A DEVICE.
//  Review 136H: the clock fit takes the frames of the slice window +- 10 min (H10Slice, F1; the slice itself is unchanged); the slice buffer is sized up front and written out without a copy (F6).
//  Integration fix M1 (13 Dec, integration run v8: one copy's failed pull lost the whole run's zip and the scorer's picker took the next run): once every pull is in (saved or failed) and A's and C's
//  are saved, the one zip is made with the saved copies only (LeadCue.bundleLetters, Collect.zipL) and run_bundle.txt says "<L>: pull failed, not in this zip" in each left-out copy's place; log
//  LEAD_BUNDLE part=<L> left_out=pull_failed and left_out=<L> on the LEAD_BUNDLE line. Every pull saved: exactly as before (same entries, order and lines). A or C failed, or a pull not in yet: no zip
//  (as before). One zip per shared start (BUNDLED): a pull that turns up after the zip was begun cannot make a second zip of the same name. NOT RUN ON A DEVICE.
// FILE VERSION 0.108.0 (2 Dec 2026): NEW. One tap for the Full pulls of a lead run.
//  after()    every copy of a run (LeadRun.end) makes its OWN Full pull of the run's reading by itself, through the same path as the Send / Full pull button (SendFlow.findReport / pseudoReport, ReadingPull.make,
//             send_state "sent"; same zip, same name, same Download folder). It waits, as SendFlow.autoSend does, until the reading's preparation is over (at most 7 minutes), and never starts while a reading runs
//             in this copy, a shared start is armed here or the 5 s countdown runs (NewLookActivity.leadPullHold), or another send runs (ReadingPull.busy). Note lead_pull_zip (the zip's name, or failed_<why>).
//             A copy that is not the home copy then tells the home copy "pulled" with the zip's file name (LeadLink.sendPulled).
//  collect()  the home copy (or the coordinator that does not record) shows "Full pulls: A ✓ C …" on the ECG page's pill (and as a toast when it is in front) until every copy of the run has pulled, failed,
//             or 25 minutes have passed; then, when every pull is in and BUNDLE is on, it copies the pull zips UNCHANGED into one Download zip MG_run_<run>_<yyyyMMdd_HHmm>.zip (A/<zip>, C/<zip>, run_bundle.txt).
//  the provider (this class, authority <applicationId>.leadpull, manifest <provider>): how the home copy reads another copy's zip. The copies hold no storage permission and the zip lives in the other copy's own
//             MediaStore Downloads entry, so the home copy cannot open it. This provider serves, read-only, ONLY a pull zip this copy registered in the last 60 minutes (name pattern MG_full_pull_<digits>.zip),
//             ONLY to one of the three copies (calling package checked), and it is guarded by the SAME signature permission as the lead link (com.noop.mgecg.permission.LEAD_LINK), so only an app signed with
//             this app's key gets in at all. No URI grant is needed (the reader holds the permission); a grant flag on a broadcast is not reliably honoured by Android, so none is used.
// Switches: AUTO (the per-copy pulls and the line), BUNDLE (the one zip). Every helper is wrapped: nothing here may crash a reading. Log lines (lead_link_log.txt and the app log): LEAD_PULL_WAIT, LEAD_PULL_START,
// LEAD_PULL_SAVED, LEAD_PULLS, LEAD_BUNDLE, LEAD_PULL_SERVED, LEAD_PULL_SERVE_REFUSED. NOT RUN ON A DEVICE.
public class LeadPull extends ContentProvider {
    public LeadPull() { }

    /** The automatic Full pull of each copy of a lead run, and the home copy's "Full pulls" line. false = as 0.107.0 (a pull by hand in each copy). */
    static final boolean AUTO = true;
    /** The home copy puts the copies' pull zips into one Download zip (needs AUTO). */
    static final boolean BUNDLE = true;

    static final String PATH = "pull", SUFFIX = ".leadpull", PREFS = "lead_pull", KEY = "p_";
    static final long POLL_MS = 2000L, PREP_WAIT_MS = 420000L, HOLD_MAX_MS = 1200000L, SERVE_MS = 3600000L, COLLECT_MS = 1500000L;
    private static Handler uiH;
    private static Handler ui() { if (uiH == null) uiH = new Handler(Looper.getMainLooper()); return uiH; }

    static String authority(String pkg) { return pkg + SUFFIX; }
    /** content://com.noop.mgecg.c.leadpull/pull/MG_full_pull_1764712345.zip */
    static Uri shareUri(String letter, String name) { return new Uri.Builder().scheme("content").authority(authority(TriGo.pkgOf(letter))).appendPath(PATH).appendPath(name).build(); }

    private static String clean(String s) { if (s == null) return ""; String t = s.replaceAll("[^A-Za-z0-9_.:-]", "_"); return t.length() > 80 ? t.substring(0, 80) : t; }

    // ------------------------------------------------------------------ the own pull of one copy
    /** The home copy's own pull of a shared start (the collector reads it). */
    static final class Own { int state = LeadCue.WAIT; String name = "", why = ""; Uri uri; long bytes; long endMs; }      // 0.136.0 (H10): endMs = when this copy's reading of the run stopped (after())
    // was: private static final Map<Long, Own> OWN = new HashMap<>();      // 0.155.0 PULLKEEP (was)
    private static final Map<Long, Own> OWN = new java.util.LinkedHashMap<Long, Own>() { @Override protected boolean removeEldestEntry(Map.Entry<Long, Own> x) { return size() > 32; } };      // 0.155.0 PULLKEEP
    // was: private static Own own(long triAt) { synchronized (OWN) { Own o = OWN.get(triAt); if (o == null) { if (OWN.size() > 8) OWN.clear(); o = new Own(); OWN.put(triAt, o); } return o; } }      // 0.155.0 PULLKEEP (was)
    private static Own own(long triAt) { synchronized (OWN) { Own o = OWN.get(triAt); if (o == null) { o = new Own(); OWN.put(triAt, o); } return o; } }      // 0.155.0 PULLKEEP

    /** LeadRun.end, in every copy whose strap records in the run: this copy's Full pull of the run's reading, made by itself (see the file note). Never throws. */
    static void after(final NewLookActivity a, final File dir, final long startSec, final String run, final String letter, final String homePkg, final long triAt) {
        if (!AUTO || a == null || dir == null) return;
        try {
            final Context app = a.getApplicationContext();
            final boolean home = homePkg == null || homePkg.isEmpty() || homePkg.equals(app.getPackageName());
            if (home && triAt > 0L) { Own o = own(triAt); synchronized (OWN) { o.state = LeadCue.WAIT; o.endMs = System.currentTimeMillis(); } }      // review B: written under the same lock as Job.result; 0.136.0 (H10): the stop time for the H10 slice
            LeadLink.log(app, "LEAD_PULL_WAIT run=" + run + " copy=" + letter + " start_s=" + startSec + " tri_at=" + triAt + " home=" + (home ? letter : TriGo.suffix(homePkg)));
            ui().postDelayed(new Job(a, app, dir, startSec, run, letter, homePkg, triAt, home), POLL_MS);
        } catch (Throwable ignored) { }
    }

    private static final class Job implements Runnable {
        final NewLookActivity a; final Context app; final File dir; final long startSec, triAt, t0 = System.currentTimeMillis(); final String run, letter, homePkg; final boolean home; int refused; boolean over;
        Job(NewLookActivity a, Context app, File dir, long startSec, String run, String letter, String homePkg, long triAt, boolean home) { this.a = a; this.app = app; this.dir = dir; this.startSec = startSec; this.run = run; this.letter = letter; this.homePkg = homePkg; this.triAt = triAt; this.home = home; }
        @Override public void run() {
            try {
                long now = System.currentTimeMillis();
                boolean prep = SendFlow.status(dir, startSec).kind == 1 && now - t0 < PREP_WAIT_MS;      // as SendFlow.autoSend: the strap's end events and the report first
                boolean hold = false; try { hold = a.leadPullHold(); } catch (Throwable ignored) { }
                if (prep || hold || ReadingPull.busy()) {
                    if (now - t0 > HOLD_MAX_MS) { result(false, null, null, 0L, hold ? "reading_running" : prep ? "not_ready" : "send_busy"); return; }
                    ui().postDelayed(this, POLL_MS); return;
                }
                File h = SendFlow.findReport(dir, startSec); if (h == null) h = SendFlow.pseudoReport(dir, startSec);      // exactly as SendFlow.doSend
                if (h == null) { result(false, null, null, 0L, "nothing_stored"); return; }
                LeadLink.log(app, "LEAD_PULL_START run=" + run + " copy=" + letter + " start_s=" + startSec + " waited_s=" + (now - t0) / 1000L + " report=" + h.getName() + (h.exists() ? "" : "_pseudo"));
                boolean started = ReadingPull.make(a, h, new Runnable() { @Override public void run() { SendFlow.put(dir, startSec, "sent", ""); } }, new ReadingPull.Done() {
                    @Override public void done(boolean ok, Uri uri, String name, long bytes, String msg) { result(ok, uri, name, bytes, ok ? "" : msg); }
                });
                if (!started) { if (++refused < 30) ui().postDelayed(this, POLL_MS); else result(false, null, null, 0L, "send_busy"); }
            } catch (Throwable t) { result(false, null, null, 0L, "error_" + t.getClass().getSimpleName()); }
        }
        /** Once: note, log, register the zip for the provider, tell the home copy (or the home copy's own collector). Any thread. */
        synchronized void result(boolean ok, Uri uri, String name, long bytes, String why) {
            if (over) return; over = true;
            String w = clean(why);
            try { ReadingNotes.put(dir, startSec, "lead_pull_zip", ok ? name : "failed_" + w); } catch (Throwable ignored) { }
            if (ok) register(app, name, uri);
            LeadLink.log(app, "LEAD_PULL_SAVED ok=" + (ok ? 1 : 0) + " copy=" + letter + " name=" + (ok ? name : "-") + " bytes=" + bytes + " run=" + run + " tri_at=" + triAt + (ok ? "" : " why=" + w));
            if (home) { if (triAt > 0L) { Own o = own(triAt); synchronized (OWN) { o.name = ok ? name : ""; o.uri = ok ? uri : null; o.bytes = bytes; o.why = w; o.state = ok ? LeadCue.OK : LeadCue.FAILED; } } }
            else LeadLink.sendPulled(app, homePkg, run, triAt, ok, ok ? name : "", bytes, w);
        }
    }

    /** The zip this copy saved, so the provider may serve it to another copy (60 minutes). Older entries are dropped. */
    private static void register(Context c, String name, Uri media) {
        try {
            // was: if (!LeadCue.pullName(name) || media == null) return;      // 0.147.0 E1 (was)
            if (!servable(name) || media == null) return;      // 0.147.0 E1: a Full pull or an export-everything part (audit M3)
            SharedPreferences pr = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE); SharedPreferences.Editor e = pr.edit(); long now = System.currentTimeMillis();
            for (Map.Entry<String, ?> en : pr.getAll().entrySet()) { long ms = msOf(String.valueOf(en.getValue())); if (now - ms > SERVE_MS) e.remove(en.getKey()); }
            e.putString(KEY + name, media.toString() + "|" + now).apply();
        } catch (Throwable ignored) { }
    }
    // 0.147.0 E1 begin
    /** The names this provider may serve: a Full pull (LeadCue.pullName, unchanged) or a copy's export-everything part MG_exall_<B|C>_<13 digits>.zip (ExportAll.isZipName). */
    static boolean servable(String name) { return LeadCue.pullName(name) || ExportAll.isZipName(name); }
    /** E1: copy B / C registers its export-everything part for copy A (60 minutes, as a pull). */
    static void registerServed(Context c, String name, Uri media) { register(c, name, media); }
    // 0.147.0 E1 end
    private static long msOf(String v) { int k = v == null ? -1 : v.lastIndexOf('|'); if (k < 0) return 0L; try { return Long.parseLong(v.substring(k + 1)); } catch (NumberFormatException e) { return 0L; } }

    // ------------------------------------------------------------------ the home copy: the line and the one zip
    /** The letters whose pulls the home copy waits for: itself when it records in the run (withMe), and each launched copy of the run that answered and did not drop the start. */
    static String expected(String run, String me, boolean withMe, String launched, long triAt) {
        StringBuilder sb = new StringBuilder();
        try {
            String straps = TriGo.straps(run);
            for (String l : TriGo.LETTERS) {
                if (!straps.isEmpty() && !straps.contains(l)) continue;
                if (l.equals(me)) { if (withMe) sb.append(l); continue; }
                if (launched == null || !launched.contains(l)) continue;
                LeadText.Peer p = LeadLink.peer(l, triAt);
                if ((p == null || "dropped".equals(p.state)) && LeadLink.pulled(l, triAt) == null) continue;      // never answered, or did not start: no pull will come
                sb.append(l);
            }
        } catch (Throwable ignored) { }
        return sb.toString();
    }

    private static final Map<Long, Collect> RUNNING = new HashMap<>();      // main thread only: one collector per shared start (an earlier run's one finishes by itself)
    private static final java.util.LinkedHashSet<Long> BUNDLED = new java.util.LinkedHashSet<>();      // integration M1, main thread only: the shared starts whose one zip was begun (one zip per shared start, newest 16)
    /** Starts (or restarts) the home copy's line for one shared start. letters = expected(); launched = the copies this copy launched (a pull that arrives from one of them later is added). Never throws. */
    static void collect(NewLookActivity a, String run, long triAt, String letters, String launched) {
        if (!AUTO || a == null || triAt <= 0L || letters == null || letters.isEmpty()) return;
        try {
            if (BUNDLED.contains(triAt)) return;      // integration M1: its one zip was begun already (a pull that turns up later cannot make a second zip of the same name)
            Collect old = RUNNING.get(triAt); if (old != null) { if (old.bundling) return; old.over = true; ui().removeCallbacks(old); }
            Collect k = new Collect(); k.ref = new WeakReference<>(a); k.app = a.getApplicationContext(); k.run = run; k.triAt = triAt; k.letters = TriGo.sorted(letters); k.launched = launched == null ? "" : launched; k.me = TriGo.suffix(k.app.getPackageName()); k.t0 = System.currentTimeMillis();
            for (java.util.Iterator<Map.Entry<Long, Collect>> it = RUNNING.entrySet().iterator(); it.hasNext(); ) if (it.next().getValue().over) it.remove();
            RUNNING.put(triAt, k);
            LeadLink.log(k.app, "LEAD_PULLS begin run=" + run + " tri_at=" + triAt + " wait_for=" + k.letters);
            ui().post(k);
        } catch (Throwable ignored) { }
    }

    private static final class Collect implements Runnable {
        WeakReference<NewLookActivity> ref; Context app; String run, letters, launched, me, last = "", lastHead = "", bundleText = "", zipL = ""; long triAt, t0; boolean bundling, bundleShown, over;      // zipL: the letters in the one zip, fixed when it is begun (integration M1)
        @Override public void run() {
            if (over || RUNNING.get(triAt) != this) return;
            try {
                long now = System.currentTimeMillis();
                String straps = TriGo.straps(run);
                for (int i = 0; i < launched.length(); i++) { String l = String.valueOf(launched.charAt(i)); if (!letters.contains(l) && (straps.isEmpty() || straps.contains(l)) && LeadLink.pulled(l, triAt) != null) letters = TriGo.sorted(letters + l); }
                int n = letters.length(); int[] st = new int[n]; boolean allFinal = true, anyFinal = false; StringBuilder failed = new StringBuilder(), logSt = new StringBuilder();
                boolean late = now - t0 > COLLECT_MS;
                for (int i = 0; i < n; i++) {
                    String l = String.valueOf(letters.charAt(i));
                    if (l.equals(me)) { synchronized (OWN) { Own o = OWN.get(triAt); st[i] = o == null ? LeadCue.WAIT : o.state; } }
                    else { LeadLink.Pull p = LeadLink.pulled(l, triAt); st[i] = p == null ? LeadCue.WAIT : p.ok ? LeadCue.OK : LeadCue.FAILED; }
                    if (st[i] == LeadCue.WAIT && late) st[i] = LeadCue.FAILED;      // no answer in 25 minutes
                    if (st[i] == LeadCue.WAIT) allFinal = false; else anyFinal = true;
                    if (st[i] == LeadCue.FAILED) failed.append(l);
                    logSt.append(' ').append(l).append('=').append(st[i] == LeadCue.OK ? "ok" : st[i] == LeadCue.FAILED ? "failed" : "wait");
                }
                String line = LeadCue.pullsLine(letters, st);
                if (failed.length() > 0) line += "\n" + LeadCue.byHand(failed.toString());
                String inZip = BUNDLE ? LeadCue.bundleLetters(letters, st) : "";      // integration M1: every pull saved (all letters, as before), or every pull final with A's and C's saved (the saved ones)
                if (!inZip.isEmpty()) line += "\n" + (bundleText.isEmpty() ? "Putting them into one zip…" : bundleText);
                if (!line.equals(last)) {
                    String head = line.split("\n", 2)[0];
                    boolean toast = (anyFinal && !head.equals(lastHead)) || (!bundleText.isEmpty() && !bundleShown);      // a toast for a changed tick or cross and for the one-zip line, not for "Putting them…"
                    if (!bundleText.isEmpty()) bundleShown = true;
                    if (!head.equals(lastHead)) LeadLink.log(app, "LEAD_PULLS run=" + run + " tri_at=" + triAt + logSt + (late ? " late=1" : ""));
                    last = line; lastHead = head; show(line, toast);
                }
                if (!inZip.isEmpty()) {      // bundled() ends it
                    if (!bundling) { bundling = true; zipL = inZip; if (BUNDLED.size() >= 16) { java.util.Iterator<Long> it = BUNDLED.iterator(); it.next(); it.remove(); } BUNDLED.add(triAt); bundle(this); }      // integration M1: one zip per shared start
                    return;
                }
                if (allFinal) { over = true; return; }
                ui().postDelayed(this, POLL_MS);
            } catch (Throwable t) { over = true; }
        }
        void show(String s, boolean toast) {
            try { NewLookActivity x = ref.get(); if (x == null || x.isFinishing() || x.isDestroyed()) return; x.leadPullLine(triAt, s); if (toast && x.inFront()) x.toast(s); } catch (Throwable ignored) { }
        }
        /** Main thread, once the one zip is written (or failed). */
        void bundled(boolean ok, String name, long bytes, String why) {
            bundleText = ok ? LeadCue.bundleLine(ReadingPull.FOLDER, name, bytes) : "One zip could not be made (" + why + "); the separate zips are in Download.";
            over = false; run(); over = true;
        }
    }

    /** The one zip: the copies' pull zips unchanged (A/MG_full_pull_….zip, C/…) and run_bundle.txt, written into this copy's Download folder (ReadingPull.FOLDER) through MediaStore. Off the main thread. */
    private static void bundle(final Collect k) {
        new Thread(new Runnable() { @Override public void run() {
            ContentResolver cr = k.app.getContentResolver(); Uri out = null; long total = 0L; boolean ok = false; String why = "";
            String name = LeadCue.bundleName(k.run, k.triAt, java.util.TimeZone.getDefault());
            try {
                if (android.os.Build.VERSION.SDK_INT < 29) throw new IllegalStateException("android_below_10");
                ContentValues v = new ContentValues();
                v.put(MediaStore.MediaColumns.DISPLAY_NAME, name); v.put(MediaStore.MediaColumns.MIME_TYPE, "application/zip"); v.put(MediaStore.MediaColumns.RELATIVE_PATH, "Download/" + ReadingPull.FOLDER + "/"); v.put(MediaStore.MediaColumns.IS_PENDING, 1);
                out = cr.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
                if (out == null) throw new IllegalStateException("no_download_entry");
                StringBuilder idx = new StringBuilder("One lead run: the Full pull zip of each copy, unchanged, one folder per copy.\nrun: ").append(k.run).append("\nshared start (phone clock, ms): ").append(k.triAt)
                        .append("\nbundled by copy ").append(k.me).append(" at ").append(new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.UK).format(new java.util.Date())).append("\n");
                OutputStream os = cr.openOutputStream(out);
                if (os == null) throw new IllegalStateException("no_output_stream");
                try (ZipOutputStream z = new ZipOutputStream(os)) {
                    z.setLevel(Deflater.NO_COMPRESSION);      // the pulls are zips already
                    byte[] buf = new byte[65536];
                    for (int i = 0; i < k.letters.length(); i++) {
                        String l = String.valueOf(k.letters.charAt(i)); Uri src; String zn; long said;
                        if (k.zipL.indexOf(l) < 0) { idx.append(LeadCue.leftOutLine(l)).append('\n'); LeadLink.log(k.app, "LEAD_BUNDLE part=" + l + " left_out=pull_failed"); continue; }      // integration M1: its pull failed; the line in its letter's place
                        if (l.equals(k.me)) { synchronized (OWN) { Own o = OWN.get(k.triAt); src = o == null ? null : o.uri; zn = o == null ? "" : o.name; said = o == null ? 0L : o.bytes; } if (src == null) throw new IllegalStateException("own_zip_missing"); }
                        else { LeadLink.Pull p = LeadLink.pulled(l, k.triAt); if (p == null || !p.ok || !LeadCue.pullName(p.name)) throw new IllegalStateException("zip_of_" + l + "_missing"); src = shareUri(l, p.name); zn = p.name; said = p.bytes; }
                        long n = 0L;
                        try (InputStream in = cr.openInputStream(src)) {
                            if (in == null) throw new IllegalStateException("cannot_open_" + l);
                            z.putNextEntry(new ZipEntry(l + "/" + zn));
                            int r; while ((r = in.read(buf)) > 0) { z.write(buf, 0, r); n += r; }
                            z.closeEntry();
                        } catch (SecurityException se) { throw new IllegalStateException("refused_by_" + l); } catch (FileNotFoundException fe) { throw new IllegalStateException("not_served_by_" + l); }
                        total += n;
                        idx.append(l).append(": ").append(l).append('/').append(zn).append("  ").append(n).append(" bytes").append(said > 0L && said != n ? "  (the copy said " + said + ")" : "").append('\n');
                        LeadLink.log(k.app, "LEAD_BUNDLE part=" + l + " name=" + zn + " bytes=" + n + " said=" + said);
                    }
                    if (!CopyB.B) { String hl = h10Part(z, k); if (!hl.isEmpty()) idx.append(hl).append('\n'); }      // 0.136.0 (H10): copy A's Polar H10 of the run window (H10/), after the copies' zips
                    z.putNextEntry(new ZipEntry("run_bundle.txt")); z.write(idx.toString().getBytes("UTF-8")); z.closeEntry();
                }
                ContentValues done = new ContentValues(); done.put(MediaStore.MediaColumns.IS_PENDING, 0); cr.update(out, done, null, null);
                ok = true;
            } catch (Throwable t) {
                why = t instanceof IllegalStateException && t.getMessage() != null ? t.getMessage() : t.getClass().getSimpleName();
                try { if (out != null) cr.delete(out, null, null); } catch (Throwable ignored) { }
            }
            LeadLink.log(k.app, "LEAD_BUNDLE ok=" + (ok ? 1 : 0) + " name=" + name + " letters=" + k.zipL + (k.zipL.equals(k.letters) ? "" : " left_out=" + LeadCue.leftOut(k.letters, k.zipL)) + " bytes=" + total + " run=" + k.run + " tri_at=" + k.triAt + (ok ? "" : " why=" + clean(why)));
            final boolean fOk = ok; final long fTotal = total; final String fWhy = clean(why), fName = name;
            ui().post(new Runnable() { @Override public void run() { try { k.bundled(fOk, fName, fTotal, fWhy); } catch (Throwable ignored) { } } });
        } }, "lead-bundle").start();
    }

    // ------------------------------------------------------------------ 0.136.0 (H10): copy A's Polar H10 of the run, beside the copies' zips
    /** Writes H10/h10_ecg_slice_<triAt>.csv (when there are rows) and H10/h10_run.txt into the bundle; returns the run_bundle.txt line. Only a zip write can throw (as for every other part). */
    private static String h10Part(ZipOutputStream z, Collect k) throws java.io.IOException {
        long own = 0L; synchronized (OWN) { Own o = OWN.get(k.triAt); if (o != null) own = o.endMs; }
        int nl = k.letters.length(); long[] pm = new long[nl]; String[] pw = new String[nl];
        for (int i = 0; i < nl; i++) {
            String l = String.valueOf(k.letters.charAt(i)); pw[i] = "copy " + l;
            if (l.equals(k.me)) continue;
            LeadText.Peer p = LeadLink.peer(l, k.triAt);
            if (p != null && ("recording".equals(p.state) || "contact_lost".equals(p.state) || "done".equals(p.state))) { pm[i] = p.tMs > 0L ? p.tMs : p.rxMs; pw[i] = "copy " + l + " " + p.state; }
        }
        long cap = 240000L; try { cap = LeadRun.watchMs(); } catch (Throwable ignored) { }
        Object[] e = H10Slice.runEnd(own, pm, pw, k.triAt, cap);
        long t1 = (Long) e[0]; String why = (String) e[1];
        String name = "h10_ecg_slice_" + k.triAt + ".csv", status = "?", text; java.io.ByteArrayOutputStream slice = null; long rows = 0L;
        try { status = H10Control.status(k.app); } catch (Throwable ignored) { }
        try {
            java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream(H10Slice.bytesHint(k.triAt, t1));      // review 136H (F6): sized for the window up front (no doubling); written out below without a copy
            H10Slice.Result r = H10Slice.sliceDir(k.app.getExternalFilesDir(null), k.triAt, t1, bo, true);
            H10Clock.Fit f = r.rows > 0L ? H10Clock.fit(r.phone, r.ns, r.n, r.lo, r.hi) : null;      // review 136H (F1): fitted over the slice window +- 10 min, lateness over the slice window
            text = H10Slice.runText(r, f, k.run, k.triAt, why, "H10/" + name, status, k.me);
            rows = r.rows; if (rows > 0L) slice = bo;
            LeadLink.log(k.app, "LEAD_BUNDLE_H10 rows=" + rows + " files=" + r.sources.size() + " lo=" + r.lo + " hi=" + r.hi + " end_from=" + why.replace(' ', '_')
                    + (f != null && f.ok ? String.format(Locale.US, " fs_h10=%.4f fs_phone=%.4f late_med_ms=%.1f late_max_ms=%.1f gaps=%d", f.fsH10, f.fsPhone, f.lateMedMs, f.lateMaxMs, f.gaps) : f == null ? "" : " fit=" + f.why.replace(' ', '_')) + " run=" + k.run + " tri_at=" + k.triAt);
        } catch (Throwable t) {
            text = "Polar H10 of one lead run: the slice could not be cut (" + t + ").\nrun: " + k.run + "\nshared start (phone clock, ms): " + k.triAt + "\nH10 when bundled: " + status + "\n";
            slice = null; rows = 0L;
            LeadLink.log(k.app, "LEAD_BUNDLE_H10 rows=0 why=error_" + t.getClass().getSimpleName() + " run=" + k.run + " tri_at=" + k.triAt);
        }
        // 0.143.0 H10ZIP: level switch removed (was a switch to the default deflate level here; on the phone, Android 11, it left H10/h10_ecg_slice_*.csv unreadable in every bundle of 16 Dec); entries written at the stream's stored level like the pulls (slice ~0.8 MB uncompressed)
        try {
            if (slice != null) { z.putNextEntry(new ZipEntry("H10/" + name)); slice.writeTo(z); z.closeEntry(); }
            z.putNextEntry(new ZipEntry("H10/h10_run.txt")); z.write(text.getBytes("UTF-8")); z.closeEntry();
        } finally { z.setLevel(Deflater.NO_COMPRESSION); }      // 0.143.0 H10ZIP: a no-op guard now (the stream stays at the stored level throughout)
        return slice != null ? "H10: H10/" + name + "  " + slice.size() + " bytes, " + rows + " rows (copy A's Polar H10, the run window; see H10/h10_run.txt)" : "H10: no H10 rows for this run (see H10/h10_run.txt)";
    }

    // ------------------------------------------------------------------ the provider: another copy reads a pull zip of this copy
    // was: @Override public boolean onCreate() { return true; }      // nothing at process start      // 0.147.0 CRASHLOG (was)
    @Override public boolean onCreate() { try { CrashLog.install(getContext()); } catch (Throwable ignored) { } return true; }      // 0.147.0 CRASHLOG (AUDIT-STABLE S3): a copy whose provider starts the process (E1 / lead pull) records an uncaught crash; nothing else at process start
    @Override public Cursor query(Uri uri, String[] projection, String selection, String[] selectionArgs, String sortOrder) { return null; }
    @Override public String getType(Uri uri) { return "application/zip"; }
    @Override public Uri insert(Uri uri, ContentValues values) { return null; }
    @Override public int delete(Uri uri, String selection, String[] selectionArgs) { return 0; }
    @Override public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) { return 0; }

    /** Read only; one registered pull zip; one of the three copies (the manifest's signature permission is checked by Android before this runs). */
    @Override public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        Context c = getContext(); String caller = null, name = null;
        try { caller = getCallingPackage(); } catch (Throwable ignored) { }
        try { List<String> seg = uri.getPathSegments(); if (seg != null && seg.size() == 2 && PATH.equals(seg.get(0))) name = seg.get(1); } catch (Throwable ignored) { }
        // was: String no = c == null ? "no_context" : !"r".equals(mode) ? "mode_" + mode : !TriGo.isCopy(caller) ? "caller" : !LeadCue.pullName(name) ? "name" : "";      // 0.147.0 E1 (was)
        String no = c == null ? "no_context" : !"r".equals(mode) ? "mode_" + mode : !TriGo.isCopy(caller) ? "caller" : !servable(name) ? "name" : "";      // 0.147.0 E1: a Full pull or an export-everything part (audit M3)
        String media = "";
        if (no.isEmpty()) {
            try {
                String v = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY + name, "");
                int k = v.lastIndexOf('|');
                if (k <= 0) no = "not_registered"; else if (System.currentTimeMillis() - msOf(v) > SERVE_MS) no = "expired"; else media = v.substring(0, k);
            } catch (Throwable t) { no = "prefs"; }
        }
        if (!no.isEmpty()) { if (c != null) LeadLink.log(c, "LEAD_PULL_SERVE_REFUSED to=" + TriGo.suffix(caller) + " name=" + clean(name) + " why=" + clean(no)); throw new FileNotFoundException("not served"); }
        long id = Binder.clearCallingIdentity();
        try {
            ParcelFileDescriptor pfd = c.getContentResolver().openFileDescriptor(Uri.parse(media), "r");
            if (pfd == null) throw new FileNotFoundException("gone");
            LeadLink.log(c, "LEAD_PULL_SERVED to=" + TriGo.suffix(caller) + " name=" + name + " bytes=" + pfd.getStatSize());
            return pfd;
        } catch (FileNotFoundException e) { LeadLink.log(c, "LEAD_PULL_SERVE_REFUSED to=" + TriGo.suffix(caller) + " name=" + name + " why=gone"); throw e; }
        catch (Throwable t) { LeadLink.log(c, "LEAD_PULL_SERVE_REFUSED to=" + TriGo.suffix(caller) + " name=" + name + " why=" + clean(t.getClass().getSimpleName())); throw new FileNotFoundException("not served"); }
        finally { Binder.restoreCallingIdentity(id); }
    }
}
