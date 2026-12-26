package com.noop.mgecg;

// FILE VERSION 0.147.0 (19 Dec 2026): (FINAL NIT-1, REVIEW-CODE-2, 20 Dec) transfer: copyEntries tracks the entry being written; a break between entries (in the next header) no longer lists the last complete entry as 'partial', and TRANSFER BROKEN names 'at' the open entry or 'after' the last whole one (broken()); Index.wrote keeps the md5 pointing at the first path written (a B / C duplicate no longer re-points it).
// FILE VERSION 0.147.0 (19 Dec 2026): (FINAL F4, REVIEW-FREEZE-2, 20 Dec) onReply takes a reply only from copy B or C (replyLetter); any other letter is dropped as EXPORT_ALL_LATE, so it never becomes a zip folder name.
// FILE VERSION 0.147.0 (19 Dec 2026): (FIX-A) uiLine / lastUri / lastName read their prefs through pref() ("" on a missing or wrong-typed value; SMOKE-1). The E1 done / failed lines go to this copy's app log too (logApp: LeadLink.log + MainActivity.appLog; AUDIT-STABLE S3); a crash handler at the receiver and the export service (LeadLinkReceiver, ExportService). REVIEW fixes: a published zip is never deleted (F1, NIT-9); a packed entry is checked and a folder file opened before its entry (F2, RISK-2: no corrupt or empty entry; a read failing mid-entry says PARTIAL); A's reply entry exists before the request (RISK-1); a request window must be sane (NIT-10); the no_service why names Battery > Unrestricted and the screen line says it (RISK-5); a part is copied only if it fits beside the reserve (RISK-8); the index and the screen name the B / C part folders (F3); every written B / C entry has its row, a broken transfer leaves a partial row (NIT-8); seconds in the name (NIT-11); running() for the button and ExportService (BUG-1).
// FILE VERSION 0.147.0 (19 Dec 2026): (E1) NEW. EXPORT EVERYTHING (all straps + H10), copy A: You > Your data > 'Export everything (all straps + H10)', window last 24 h (default) / since
//   the last export (7 days at most) / last 7 days. ONE zip in Download/MGexport: A/ (send/ = its 24-h Send set zip unchanged, raw/ historical bins, logs/ labrador logs and bins and
//   lead_link_log, frames/ unknown_frames, live/ realtime_ecg_bin and live_imu, notes/ reading_notes / reading_tags / bp_captures, lead/ lead packets), H10/ (h10_* files touching the
//   window) and H10/readings/ (the reports / strips of readings whose time IN THE NAME lies in the window: a rebuilt report keeps its old name, audit M4), B/ and C/ (the SAME families from
//   each copy, asked for over the EXISTING lead link: the receiver LeadLinkReceiver under the signature permission LEAD_LINK, the provider LeadPull serving the copy's zip), 00_INDEX.txt
//   last (per-copy state, app version, Send set, files with bytes, md5, source and record / phone-time spans, H10 spans, duplicates, what was left out). md5 de-duplication inside the zip
//   (a file whose bytes were written already gets an '=' row). COPIES ONLY: nothing is moved or deleted (audit F7); the one delete is a half-written export zip of this feature after a
//   failure (NoDeleteGuardTest). No strap command, no table, no network permission. Stability (audit_stable E1): every file streamed (its length fixed when the plan is made), md5 on the streamed
//   bytes, free space checked first, one deflate level per zip set once before the first entry (audit M6), the 180-s wait on elapsedRealtime, a two-step reply (ack, then ready / failed):
//   a copy that does not ack in 180 s is 'no answer', an acked copy gets 15 min, and the zip always finishes. Copy H (the H10-only copy) is not reachable from A: listed, not asked.

import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.provider.MediaStore;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.zip.Deflater;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

final class ExportAll {
    private ExportAll() {}

    /** FIX-A (AUDIT-STABLE S3): an E1 line in the lead-link log AND this copy's app log (labrador_log via MainActivity.appLog when a link screen or the headless logger runs; Android's log
     *  always), so a B / C part that failed shows in that copy's own 24h export (key-line token EXPORT_ALL). */
    static void logApp(Context c, String s) { LeadLink.log(c, s); MainActivity.appLog(s); }
    static final String ACTION_REQ = "com.noop.mgecg.action.EXPORT_ALL", ACTION_REPLY = "com.noop.mgecg.action.EXPORT_ALL_REPLY", PREFS = "export_all";
    static final String X_CHOICE = "exall_choice", X_REQ = "exall_req", X_T0 = "exall_t0_s", X_T1 = "exall_t1_s", X_DAYS = "exall_days";
    static final int PROTO = 1, MAX_DAYS = 7;
    static final long ACK_WAIT_MS = 180000L, DONE_WAIT_MS = 900000L, POLL_MS = 2000L, EST_EXTRA = 50L << 20;
    static final String[] CHOICES = { "Last 24 hours", "Since last export", "Last 7 days" }, TAGS = { "24h", "since", "7d" };
    static final String NOT_INSTALLED = "not installed", SENT = "sent", ACCEPTED = "accepted", BUSY = "busy", REFUSED = "refused", FAILED = "failed", READY = "ready", NO_ANSWER = "no answer";

    // ================================================================== pure parts (tested off the phone)

    /** {t0 s, t1 s, days for the Send set, capped 0 / 1}: 0 last 24 h; 1 since the last good export (lastOkT1s; none -> 24 h), at most 7 days; 2 last 7 days. */
    static long[] window(int choice, long nowMs, long lastOkT1s) {
        long t1 = nowMs / 1000L, t0; int capped = 0;
        if (choice == 2) t0 = t1 - MAX_DAYS * 86400L;
        else if (choice == 1 && lastOkT1s > 0L && lastOkT1s < t1) { t0 = lastOkT1s; if (t1 - t0 > MAX_DAYS * 86400L) { t0 = t1 - MAX_DAYS * 86400L; capped = 1; } }
        else t0 = t1 - 86400L;
        long days = Math.max(1L, Math.min(MAX_DAYS, (t1 - t0 + 86399L) / 86400L));
        return new long[] { t0, t1, days, capped };
    }

    /** A stream file (bins, logs, frames, live, H10) belongs to the window when it was written at or after t0 and its name stamp (if any) is not after t1. */
    static boolean touches(long mtimeMs, long stamp, long t0s, long t1s) { return mtimeMs >= t0s * 1000L && (stamp <= 0L || stamp <= t1s); }
    /** A reading's files belong to the window by the time in the NAME (audit M4: 252 reports were rewritten on 19 Dec; by write time they would all come). */
    static boolean readingInWindow(long stamp, long t0s, long t1s) { return stamp > 0L && stamp >= t0s && stamp <= t1s; }

    /** The live IMU files' prefix: COPIED here, never deleted (NoDeleteGuardTest keeps a literal startsWith of it out of the code, so no pruner can come back unseen). */
    static final String LIVE_IMU = "live_imu_";
    /** The folder of a file of this app in the export (the same table in every copy: audit M1), or null when it is not exported. */
    static String familyOf(String n) {
        if (n == null || n.isEmpty()) return null;
        if (n.startsWith("historical_bin_") && n.endsWith(".bin")) return "raw";
        if ((n.startsWith("labrador_log_") || n.startsWith("labrador_analysis_") || n.startsWith("labrador_snapshot_")) && n.endsWith(".txt")) return "logs";
        if (n.startsWith("labrador_bin_") && n.endsWith(".bin")) return "logs";
        if (n.equals("lead_link_log.txt")) return "logs";
        if (n.startsWith("unknown_frames_") && n.endsWith(".hex")) return "frames";
        if ((n.startsWith("realtime_ecg_bin_") || n.startsWith(LIVE_IMU)) && n.endsWith(".bin")) return "live";
        if (n.equals("reading_notes.csv") || n.equals("reading_tags.csv") || n.equals("bp_captures.csv")) return "notes";
        if (n.startsWith("lead_packet") && n.endsWith(".bin")) return "lead";
        if ((n.startsWith("h10_ecg_") || n.startsWith("h10_acc_") || n.startsWith("h10_rr_") || n.startsWith("h10_events_")) && n.endsWith(".csv")) return "h10";
        if (n.startsWith("h10_log_") && n.endsWith(".txt")) return "h10";
        if (n.equals("h10_validation.csv")) return "h10";
        if ((n.startsWith("ecg_report_") && n.endsWith(".html")) || (n.startsWith("ecg_strip_") && n.endsWith(".png")) || (n.startsWith("ecg_psd_") && n.endsWith(".csv")) || (n.startsWith("console_new_") && n.endsWith(".txt"))) return "readings";
        return null;
    }
    /** Whole small files: always taken whole, whatever their write time. */
    static boolean whole(String n) { String f = familyOf(n); return "notes".equals(f) || "lead_link_log.txt".equals(n); }
    /** Readings are chosen by the name's time, the rest by write time. */
    static boolean byName(String n) { return "readings".equals(familyOf(n)); }

    /** The zip a copy B / C makes for request reqMs: MG_exall_<B|C>_<13 digits>.zip. Strict (audit_stable M1): the provider serves only these besides the Full pulls. */
    static boolean isZipName(String n) { return n != null && n.matches("MG_exall_[BC]_[0-9]{13}\\.zip"); }
    static String zipName(String letter, long reqMs) { return "MG_exall_" + letter + "_" + String.format(Locale.US, "%013d", reqMs) + ".zip"; }
    /** An entry name from a copy's zip, kept under its letter; null for anything that could leave the folder. */
    static String safeEntry(String n) { return n == null || n.isEmpty() || n.contains("..") || n.contains("\\") || n.startsWith("/") || n.contains(":") ? null : n; }
    /** The final states of a copy (no more waiting). */
    static boolean finalState(String s) { return READY.equals(s) || BUSY.equals(s) || REFUSED.equals(s) || FAILED.equals(s) || NOT_INSTALLED.equals(s) || NO_ANSWER.equals(s); }
    /** After the wait: a copy that never acked is 'no answer in 180 s'; one that acked but never finished is 'no answer (accepted at +N s, not ready in 15 min)'. */
    static String afterWait(String state, long ackAtMs, long reqMs) {
        if (finalState(state)) return state;
        if (ACCEPTED.equals(state)) return NO_ANSWER + " (accepted at +" + Math.max(0L, (ackAtMs - reqMs) / 1000L) + " s, not ready in " + DONE_WAIT_MS / 60000L + " min)";
        return NO_ANSWER + " in " + ACK_WAIT_MS / 1000L + " s";
    }
    /** True while A should still wait for this copy (elapsed = ms since the requests went out). */
    static boolean stillWaiting(String state, long elapsedMs) {
        if (finalState(state)) return false;
        if (ACCEPTED.equals(state)) return elapsedMs < DONE_WAIT_MS;
        return elapsedMs < ACK_WAIT_MS;
    }

    /** One file of the plan: where it goes, its name, its length fixed now (a growing file is copied up to it), and its source (a folder file or a packed entry). */
    static final class Item {
        final String folder, name; final long bytes, mtimeMs; final File file; final ArchiveRead.Entry packed;
        Item(String folder, String name, long bytes, long mtimeMs, File file, ArchiveRead.Entry packed) { this.folder = folder; this.name = name; this.bytes = bytes; this.mtimeMs = mtimeMs; this.file = file; this.packed = packed; }
        String source() { return packed != null ? "archive " + packed.zip.getName() : "folder"; }
    }

    /** The plan of one copy's files in [t0, t1] from its app folder (and its lead_packets folder, may be null), a name in the folder winning over a packed one; folder file order by name. */
    static List<Item> plan(File dir, File leadDir, File filesDir, List<ArchiveRead.Entry> packed, long t0s, long t1s) {
        LinkedHashMap<String, Item> m = new LinkedHashMap<String, Item>();
        File[] fs = dir == null ? null : dir.listFiles();
        if (fs != null) { java.util.Arrays.sort(fs); for (File f : fs) { if (!f.isFile()) continue; Item it = take(f.getName(), f.length(), f.lastModified(), f, null, t0s, t1s); if (it != null) m.put(it.folder + "/" + it.name, it); } }
        if (filesDir != null) { File ll = new File(filesDir, "lead_link_log.txt"); if (ll.isFile()) m.put("logs/lead_link_log.txt", new Item("logs", ll.getName(), ll.length(), ll.lastModified(), ll, null)); }
        File[] ps = leadDir == null ? null : leadDir.listFiles();
        if (ps != null) { java.util.Arrays.sort(ps); for (File f : ps) if (f.isFile() && f.getName().endsWith(".bin") && f.lastModified() >= t0s * 1000L) m.put("lead/" + f.getName(), new Item("lead", f.getName(), f.length(), f.lastModified(), f, null)); }
        if (packed != null) for (ArchiveRead.Entry e : packed) { Item it = take(e.name, e.bytes, e.mtimeMs, null, e, t0s, t1s); if (it != null && !m.containsKey(it.folder + "/" + it.name)) m.put(it.folder + "/" + it.name, it); }
        return new ArrayList<Item>(m.values());
    }
    static Item take(String name, long bytes, long mtimeMs, File f, ArchiveRead.Entry e, long t0s, long t1s) {
        String fam = familyOf(name);
        if (fam == null || "lead".equals(fam)) return null;
        long st = KeepRules.stamp(name);
        boolean in = whole(name) || (byName(name) ? readingInWindow(st, t0s, t1s) : touches(mtimeMs, st, t0s, t1s));
        return in ? new Item(fam, name, bytes, mtimeMs, f, e) : null;
    }
    /** For the packed entries: the same rule (ArchiveRead.find's Want). */
    static boolean wantPacked(String name, long stamp, long mtimeMs, long t0s, long t1s) {
        String fam = familyOf(name);
        if (fam == null || "lead".equals(fam) || whole(name)) return false;
        return byName(name) ? readingInWindow(stamp, t0s, t1s) : touches(mtimeMs, stamp, t0s, t1s);
    }
    /** Copy A's path for a family: A/<folder>/, except h10 -> H10/ and readings -> H10/readings/ (SPEC); B / C keep their folders under their letter. */
    static String pathOf(String letter, Item it) {
        if ("A".equals(letter) && "h10".equals(it.folder)) return "H10/" + it.name;
        if ("A".equals(letter) && "readings".equals(it.folder)) return "H10/readings/" + it.name;
        return it.folder + "/" + it.name;
    }

    /** The zip's index rows and the md5 de-duplication: written md5 -> first path. */
    static final class Index {
        final List<String> rows = new ArrayList<String>(), leftOut = new ArrayList<String>(), dups = new ArrayList<String>();
        final Map<String, String> byMd5 = new HashMap<String, String>(); long bytes, newest; int files;
        /** The newest strap second named by a bin span (audit S6: a copy is only as fresh as its last pull; no strap command is sent). */
        void strap(String span) { try { if (span != null && span.startsWith("strap_ts ")) { String b = span.substring(9, span.indexOf(' ', 9)); newest = Math.max(newest, Long.parseLong(b.substring(b.indexOf("..") + 2))); } } catch (Throwable ignored) { } }
        /** A written entry. */
        void wrote(String path, long n, String md5, String source, String span) { if (!byMd5.containsKey(md5)) byMd5.put(md5, path); rows.add(path + "," + n + "," + md5 + "," + source + "," + (span == null ? "" : span.replace(',', ';'))); bytes += n; files++; }      // FINAL NIT-1: the md5 keeps pointing at the first path written
        /** The path written first with these bytes, or null. */
        String seen(String md5) { return byMd5.get(md5); }
        void dup(String path, String first) { dups.add(path + " = " + first); }
        void left(String path, String why) { leftOut.add(path + ": " + why); }
    }

    /** md5 as lower-case hex. */
    static String hex(byte[] d) { StringBuilder s = new StringBuilder(); for (byte b : d) s.append(String.format("%02x", b & 0xFF)); return s.toString(); }
    /** Streams at most max bytes of in to out (out may be null: hashing only); md5 of what was streamed. {bytes, md5 hex}. */
    static Object[] stream(InputStream in, OutputStream out, long max) throws IOException {
        MessageDigest md; try { md = MessageDigest.getInstance("MD5"); } catch (Exception e) { throw new IOException("no md5"); }
        byte[] b = new byte[65536]; long n = 0; int k;
        while (n < max && (k = in.read(b, 0, (int) Math.min(b.length, max - n))) > 0) { md.update(b, 0, k); if (out != null) out.write(b, 0, k); n += k; }
        return new Object[] { n, hex(md.digest()) };
    }

    /** Strap seconds of the first / last R18 record, the R18 seconds (a repeated strap second counted once) and the CRC-valid frames of a history or live bin. "" when it cannot be read. */
    static String binSpan(File f) {
        try {
            final long[] s = { Long.MAX_VALUE, Long.MIN_VALUE, 0, 0 }; final java.util.HashSet<String> uniq = new java.util.HashSet<String>();
            R18Codec.scanFile(f, new R18Codec.Visitor() { @Override public void frame(byte[] fr) {
                s[3]++;
                if (R18Codec.isR18(fr)) { long ts = R18Codec.ts(fr); if (uniq.add(String.valueOf(ts))) { s[2]++; s[0] = Math.min(s[0], ts); s[1] = Math.max(s[1], ts); } }
            } });
            return s[2] > 0 ? "strap_ts " + s[0] + ".." + s[1] + " r18 " + s[2] + " unique seconds; frames " + s[3] : "frames " + s[3];
        } catch (Throwable t) { return ""; }
    }
    /** First / last phone ms (the first 13-digit token of a row: column 0 of the H10 csv and logs and the frame hex, column 2 of the link log) of a text file: "phone_ms a..b";
     *  "" when none. Reads the first 20 lines and the last 64 KB only. */
    static String phoneSpan(File f) {
        try {
            String first = null, last = null;
            try (java.io.BufferedReader r = new java.io.BufferedReader(new java.io.InputStreamReader(new FileInputStream(f)))) { String l; int k = 0; while ((l = r.readLine()) != null && k++ < 20) { if (num(l) > 0) { first = l; break; } } }
            try (java.io.RandomAccessFile ra = new java.io.RandomAccessFile(f, "r")) { long len = ra.length(), from = Math.max(0L, len - 65536L); ra.seek(from); byte[] b = new byte[(int) (len - from)]; ra.readFully(b);
                String[] ls = new String(b, "UTF-8").split("\n"); for (int i = ls.length - 1; i >= 0; i--) if (num(ls[i]) > 0) { last = ls[i]; break; } }
            return first != null && last != null ? "phone_ms " + num(first) + ".." + num(last) : "";
        } catch (Throwable t) { return ""; }
    }
    static long num(String l) { if (l == null) return -1L; for (String p : l.split("[,\\t ]")) { String q = p.trim(); if (q.length() == 13 && q.charAt(0) == '1' && q.matches("[0-9]{13}")) return Long.parseLong(q); } return -1L; }

    // ================================================================== the zip of one copy (A's own part, or a B / C zip)

    /** Writes the plan into z under prefix (A: "A/" with H10/ paths; B / C: ""): folder files streamed up to their planned length, packed ones checked (size, CRC32); md5 de-dup. */
    static void writePlan(ZipOutputStream z, String letter, String prefix, List<Item> plan, Index ix) throws IOException {
        Map<Long, Integer> sizes = new HashMap<Long, Integer>(); for (Item it : plan) { Integer k = sizes.get(it.bytes); sizes.put(it.bytes, k == null ? 1 : k + 1); }
        for (Item it : plan) {
            String path = ("A".equals(letter) && (it.folder.equals("h10") || it.folder.equals("readings")) ? "" : prefix) + pathOf(letter, it);
            boolean open = false; InputStream fin = null;
            try {
                boolean checked = false;
                if (sizes.get(it.bytes) > 1 || ix.seen("size:" + it.bytes) != null) {      // only a size seen twice needs its md5 first
                    String pre = md5Of(it); checked = pre != null;
                    if (pre != null && ix.seen(pre) != null) { ix.dup(path, ix.seen(pre)); continue; }
                }
                if (it.packed != null && !checked) ArchiveRead.copy(it.packed, new NullOut());      // FIX-A (REVIEW F2): size + CRC checked before anything is written (a failure leaves no entry)
                if (it.packed == null) fin = new FileInputStream(it.file);      // FIX-A (REVIEW RISK-2): a file gone since the plan leaves no empty entry
                z.putNextEntry(new ZipEntry(path)); open = true;
                Object[] r;
                if (it.packed != null) { MessageDigest md = MessageDigest.getInstance("MD5"); long n = ArchiveRead.copy(it.packed, new java.security.DigestOutputStream(new NoClose(z), md)); r = new Object[] { n, hex(md.digest()) }; }
                else r = stream(fin, z, it.bytes);
                z.closeEntry(); open = false;
                String span = spanOf(it);
                ix.wrote(path, (Long) r[0], (String) r[1], it.source(), span); ix.byMd5.put("size:" + it.bytes, path); ix.strap(span);
            } catch (Throwable t) { try { if (open) z.closeEntry(); } catch (Throwable ignored) { } ix.left(path, (open ? "PARTIAL (the entry holds what was read) " : "LEFT OUT ") + clean(String.valueOf(t.getMessage())));
            } finally { if (fin != null) try { fin.close(); } catch (Throwable ignored) { } }
        }
    }
    /** The index span of a written file: strap seconds for bins, phone ms for logs / frames / H10 files; a packed file says 'packed' (not unpacked twice). */
    static String spanOf(Item it) {
        boolean bin = "raw".equals(it.folder) || "live".equals(it.folder) || it.name.startsWith("labrador_bin_");
        boolean txt = it.name.startsWith("labrador_log_") || it.name.startsWith("unknown_frames_") || "h10".equals(it.folder);
        if (!bin && !txt) return "";
        if (it.file == null) return "packed";
        return bin ? (it.name.startsWith("labrador_bin_") ? "" : binSpan(it.file)) : phoneSpan(it.file);
    }
    private static String md5Of(Item it) { try { if (it.packed != null) { MessageDigest md = MessageDigest.getInstance("MD5"); ArchiveRead.copy(it.packed, new java.security.DigestOutputStream(new NullOut(), md)); return hex(md.digest()); } try (InputStream in = new FileInputStream(it.file)) { return (String) stream(in, null, it.bytes)[1]; } } catch (Throwable t) { return null; } }
    /** An output that ignores close() (the zip stays open between entries). */
    static final class NoClose extends java.io.FilterOutputStream { NoClose(OutputStream o) { super(o); } @Override public void write(byte[] b, int o, int n) throws IOException { out.write(b, o, n); } @Override public void close() { } }
    static final class NullOut extends OutputStream { @Override public void write(int b) { } @Override public void write(byte[] b, int o, int n) { } }

    static String clean(String s) { String x = s == null ? "" : s.replaceAll("[^A-Za-z0-9 ._:/=+-]", "_"); return x.length() > 80 ? x.substring(0, 80) : x; }

    /** The plan of this copy for [t0, t1] (folder + packed), on the worker thread. */
    static List<Item> planOf(Context c, final long t0s, final long t1s) {
        File dir = c.getExternalFilesDir(null);
        List<ArchiveRead.Entry> packed = new ArrayList<ArchiveRead.Entry>();
        try { String[] ds = ArchiveRead.daySpan(t0s, t1s, java.util.TimeZone.getDefault()); packed = ArchiveRead.find(dir, new ArchiveRead.Want() { @Override public boolean take(String name, long stamp, long mtimeMs) { return wantPacked(name, stamp, mtimeMs, t0s, t1s); } }, ds[0], ds[1]); } catch (Throwable ignored) { }
        return plan(dir, new File(c.getFilesDir(), "lead_packets"), c.getFilesDir(), packed, t0s, t1s);
    }
    static long planBytes(List<Item> p) { long s = 0; for (Item it : p) s += Math.max(0L, it.bytes); return s; }

    /** A pending Download entry (IS_PENDING 1) for name in Download/<folder>/; null below Android 10. */
    static Uri pending(Context c, String folder, String name) {
        if (android.os.Build.VERSION.SDK_INT < 29) return null;
        ContentValues v = new ContentValues();
        v.put(MediaStore.MediaColumns.DISPLAY_NAME, name); v.put(MediaStore.MediaColumns.MIME_TYPE, "application/zip"); v.put(MediaStore.MediaColumns.RELATIVE_PATH, "Download/" + folder + "/"); v.put(MediaStore.MediaColumns.IS_PENDING, 1);
        return c.getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
    }
    static void publish(Context c, Uri u) { ContentValues v = new ContentValues(); v.put(MediaStore.MediaColumns.IS_PENDING, 0); c.getContentResolver().update(u, v, null, null); }
    /** The ONE delete of this feature: a half-written export zip of its own after a failure (or left pending by a killed run). Nothing else is ever removed (audit F7). */
    static void dropPending(Context c, Uri u) { try { if (u != null) c.getContentResolver().delete(u, null, null); } catch (Throwable ignored) { } }

    // ================================================================== B / C: the request and the copy's zip

    /** The receiver's dispatch (LeadLinkReceiver, one line): a request from copy A (in B / C) or a copy's reply (in A). Other actions are ignored. */
    static void receive(Context c, Intent in) {
        if (in == null) return;
        String a = in.getAction();
        if (ACTION_REQ.equals(a)) onRequest(c, in);
        else if (ACTION_REPLY.equals(a)) onReply(c, in);
    }
    private static final java.util.Set<Long> SEEN = java.util.Collections.synchronizedSet(new java.util.HashSet<Long>());
    static void onRequest(Context c, Intent in) {
        String me = ExportMark.copyLetter(c); long req = in.getLongExtra("req", 0L);
        long t0r = in.getLongExtra("t0_s", 0L), t1r = in.getLongExtra("t1_s", 0L);
        String why = BuildConfig.COPY_H ? "copy H" : "A".equals(me) ? "copy A asks, it does not serve" : !"A".equals(in.getStringExtra("from")) ? "not from A" : in.getIntExtra("proto", 0) != PROTO ? "protocol" : req <= 0L ? "no request id"
                : !windowOk(t0r, t1r) ? "window" : !SEEN.add(req) ? "repeat" : "";      // FIX-A (REVIEW NIT-10): a window of 0 would mean since 1970
        LeadLink.log(c, "EXPORT_ALL_RX req=" + req + (why.isEmpty() ? "" : " refused=" + clean(why)));
        if (!why.isEmpty()) { if (!"repeat".equals(why)) reply(c, req, REFUSED, "", 0L, "", 0, why, 0L); return; }
        String busy = ""; try { busy = FollowerLink.busyWhy(c); } catch (Throwable ignored) { }
        if (busy != null && !busy.isEmpty()) { reply(c, req, BUSY, "", 0L, "", 0, busy, 0L); return; }
        reply(c, req, ACCEPTED, "", 0L, "", 0, "", 0L);      // the ack: within seconds (audit_stable S2)
        try {
            Intent s = new Intent(c, ExportService.class).putExtra(X_REQ, req).putExtra(X_T0, in.getLongExtra("t0_s", 0L)).putExtra(X_T1, in.getLongExtra("t1_s", 0L)).putExtra(X_DAYS, in.getIntExtra("days", 1));
            if (android.os.Build.VERSION.SDK_INT >= 26) c.startForegroundService(s); else c.startService(s);
        } catch (Throwable t) { reply(c, req, FAILED, "", 0L, "", 0, serviceWhy(me), 0L); logApp(c, "EXPORT_ALL_SERVE_FAILED req=" + req + " why=no_service " + t.getClass().getSimpleName()); }      // FIX-A (REVIEW RISK-5): the why in plain words
    }

    /** B / C (ExportService worker): its Send set and the same families as A for [t0, t1], one zip MG_exall_<L>_<req>.zip served to A for 60 minutes; the reply 'ready' or 'failed'. */
    static void serve(Context c, long req, long t0s, long t1s, int days) {
        String me = ExportMark.copyLetter(c), name = zipName(me, req); Uri out = null;
        try {
            List<Item> p = planOf(c, t0s, t1s);
            long need = planBytes(p) * 35L / 100L + EST_EXTRA, free = SafeKeep.free(c);
            if (free >= 0 && free - need < KeepRules.RESERVE) throw new IllegalStateException("no_space free=" + (free >> 20) + "MB");
            SummaryExport.Options o = new SummaryExport.Options(); o.days = Math.max(1, Math.min(MAX_DAYS, days)); o.raw = false; o.analysis = false;
            SummaryExport.Result r = null; String sendWhy = "";
            if (ExportJob.snapshot().running) sendWhy = "an export was being made in this copy";
            else try { r = ExportJob.runNow(c, o, null); if (r != null && r.uris.isEmpty()) sendWhy = clean(r.note); } catch (Throwable t) { sendWhy = clean(String.valueOf(t)); }
            out = pending(c, EcgExport.FOLDER, name);
            if (out == null) throw new IllegalStateException("android_below_10_or_no_entry");
            Index ix = new Index();
            try (OutputStream os = c.getContentResolver().openOutputStream(out); ZipOutputStream z = new ZipOutputStream(os)) {
                z.setLevel(Deflater.BEST_SPEED);      // once, before the first entry (audit M6)
                sendSet(c, z, "", r, ix);
                writePlan(z, me, "", p, ix);
                history(c, z, "readings/ecg_history.json", ix);
                z.putNextEntry(new ZipEntry("00_INDEX_" + me + ".txt"));
                z.write(indexOf(c, me, t0s, t1s, ix, sendWhy, r).getBytes("UTF-8")); z.closeEntry();
            }
            Uri done = out; out = null;      // FIX-A (REVIEW F1 / NIT-9): nothing after this point may delete the published zip
            publish(c, done);
            LeadPull.registerServed(c, name, done);
            long bytes = 0L; String md5 = "";
            try (InputStream in = c.getContentResolver().openInputStream(done)) { Object[] h = stream(in, null, Long.MAX_VALUE); bytes = (Long) h[0]; md5 = (String) h[1]; }
            reply(c, req, READY, name, bytes, md5, ix.files, "", ix.newest);
            logApp(c, "EXPORT_ALL_SERVE_DONE req=" + req + " name=" + name + " files=" + ix.files + " bytes=" + bytes);
        } catch (Throwable t) {
            dropPending(c, out);
            reply(c, req, FAILED, "", 0L, "", 0, clean(String.valueOf(t)), 0L);
            logApp(c, "EXPORT_ALL_SERVE_FAILED req=" + req + " why=" + clean(String.valueOf(t)));      // audit_stable S3: in this copy's own log (FIX-A: and its app log)
        }
    }
    /** The copy's Send set zip, unchanged, as send/<name>. */
    static void sendSet(Context c, ZipOutputStream z, String prefix, SummaryExport.Result r, Index ix) {
        if (r == null || r.uris.isEmpty()) { ix.left(prefix + "send/", "the Send set was not made"); return; }
        String nm = "send.zip"; try { String id = ExportJob.snapshot().id; if (id != null && !id.isEmpty()) nm = id + ".zip"; } catch (Throwable ignored) { }
        String path = prefix + "send/" + nm;
        try (InputStream in = c.getContentResolver().openInputStream(r.uris.get(0))) {
            if (in == null) throw new IOException("no input");
            z.putNextEntry(new ZipEntry(path)); Object[] h = stream(in, z, Long.MAX_VALUE); z.closeEntry();
            ix.wrote(path, (Long) h[0], (String) h[1], "send set", "");
        } catch (Throwable t) { try { z.closeEntry(); } catch (Throwable ignored) { } ix.left(path, "LEFT OUT " + clean(String.valueOf(t.getMessage()))); }
    }
    /** The readings history (prefs labrador_ecg_control / ecg_history_json, as text), as EcgExport writes it: readings/ecg_history.json (copy A: H10/readings/). */
    static void history(Context c, ZipOutputStream z, String path, Index ix) {
        try {
            byte[] b = c.getSharedPreferences("labrador_ecg_control", Context.MODE_PRIVATE).getString("ecg_history_json", "[]").getBytes("UTF-8");
            MessageDigest md = MessageDigest.getInstance("MD5"); md.update(b); String h = hex(md.digest());
            if (ix.seen(h) != null) { ix.dup(path, ix.seen(h)); return; }
            z.putNextEntry(new ZipEntry(path)); z.write(b); z.closeEntry(); ix.wrote(path, b.length, h, "settings", "");
        } catch (Throwable t) { try { z.closeEntry(); } catch (Throwable ignored) { } ix.left(path, "LEFT OUT " + clean(String.valueOf(t.getMessage()))); }
    }
    static void reply(Context c, long req, String state, String name, long bytes, String md5, int files, String why, long newest) {
        try {
            Intent it = new Intent(ACTION_REPLY).setComponent(new ComponentName(TriGo.PKGS[0], LeadLink.RECEIVER)).addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES);
            it.putExtra("letter", ExportMark.copyLetter(c)).putExtra("req", req).putExtra("state", state).putExtra("name", name).putExtra("bytes", bytes).putExtra("md5", md5).putExtra("files", files)
              .putExtra("ver", BuildConfig.VERSION_NAME).putExtra("why", clean(why)).putExtra("newest_s", newest).putExtra("t_ms", System.currentTimeMillis());
            c.sendBroadcast(it, LeadLink.PERM);
            LeadLink.log(c, "EXPORT_ALL_REPLY_SENT req=" + req + " state=" + state + (why == null || why.isEmpty() ? "" : " why=" + clean(why)));
        } catch (Throwable t) { try { logApp(c, "EXPORT_ALL_REPLY_FAILED " + clean(String.valueOf(t))); } catch (Throwable ignored) { } }
    }

    // ================================================================== A: replies, the whole job

    /** A copy's newest reply for A's running request. */
    static final class Reply { String state = SENT, name = "", md5 = "", ver = "", why = ""; long bytes, ackAtMs, newest; int files; }
    private static final Map<String, Reply> REPLIES = new HashMap<String, Reply>();
    private static volatile long REQ = 0L;
    /** FINAL (REVIEW-FREEZE-2 F4): a reply counts only from copy B or C (its letter becomes a zip folder name); anything else is dropped as late. Pure. */
    static boolean replyLetter(String l) { return "B".equals(l) || "C".equals(l); }
    static void onReply(Context c, Intent in) {
        long req = in.getLongExtra("req", 0L); String l = in.getStringExtra("letter");
        if (req != REQ || !replyLetter(l)) { LeadLink.log(c, "EXPORT_ALL_LATE req=" + req + " letter=" + l); return; }      // FINAL F4: only 'B' / 'C' (was: any letter not null)
        synchronized (REPLIES) {
            Reply r = REPLIES.get(l); if (r == null) { r = new Reply(); REPLIES.put(l, r); }
            String st = in.getStringExtra("state"); if (st == null) return;
            if (finalState(r.state) && !READY.equals(st)) return;
            r.state = st; if (ACCEPTED.equals(st)) r.ackAtMs = System.currentTimeMillis();
            r.name = nz(in.getStringExtra("name")); r.md5 = nz(in.getStringExtra("md5")); r.ver = nz(in.getStringExtra("ver")); r.why = nz(in.getStringExtra("why"));
            r.bytes = in.getLongExtra("bytes", 0L); r.files = in.getIntExtra("files", 0); r.newest = in.getLongExtra("newest_s", 0L);
        }
        LeadLink.log(c, "EXPORT_ALL_REPLY_RX letter=" + l + " state=" + in.getStringExtra("state"));
    }
    static String nz(String s) { return s == null ? "" : s; }
    private static final java.util.concurrent.atomic.AtomicBoolean RUNNING = new java.util.concurrent.atomic.AtomicBoolean(false);
    /** FIX-A (REVIEW BUG-1): is an export of everything running in this process (the button and ExportService refuse a second one)? */
    static boolean running() { return RUNNING.get(); }
    /** FIX-A (REVIEW NIT-10): a request window A can mean: both set, t1 after t0, at most MAX_DAYS (+ 1 h). Pure. */
    static boolean windowOk(long t0, long t1) { return t0 > 0L && t1 > t0 && t1 - t0 <= MAX_DAYS * 86400L + 3600L; }
    /** FIX-A (REVIEW RISK-5): Android 12+ starts B / C's service from the request only when that copy is battery-unrestricted; the why says so. Pure. */
    static String serviceWhy(String letter) { return "no_service: set MG Heart " + letter + " Battery to Unrestricted"; }
    /** FIX-A (REVIEW RISK-8): does a part of bytes fit and leave the reserve? free < 0 = unknown (as SafeKeep.free). Pure. */
    static boolean fits(long free, long bytes) { return free < 0L || free - Math.max(0L, bytes) >= KeepRules.RESERVE; }
    /** FIX-A (REVIEW F3): where a copy's part zip stays (its own Download folder: EcgExport.FOLDER of that copy). */
    static String partFolder(String letter) { return "Download/MGexport" + ("A".equals(letter) ? "" : letter) + "/"; }

    /** Copy A (ExportService worker): the whole export for choice 0 / 1 / 2. Returns the result line (also in prefs export_all last_line). */
    static String runA(final Context c, int choice) {
        if (!RUNNING.compareAndSet(false, true)) return "An export of everything is already being made.";
        SharedPreferences sp = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE); Uri out = null; String line;
        try {
            String left = sp.getString("pending_uri", ""); if (!left.isEmpty()) { dropPending(c, Uri.parse(left)); sp.edit().remove("pending_uri").apply(); }      // a killed run's half zip
            String busy = ""; try { busy = FollowerLink.busyWhy(c); } catch (Throwable ignored) { }
            if (busy != null && !busy.isEmpty()) throw new IllegalStateException("busy: " + busy);
            if (ExportJob.snapshot().running) throw new IllegalStateException("an export is being made: try again when it is saved");
            long[] w = window(choice, System.currentTimeMillis(), sp.getLong("last_ok_t1_s", 0L)); final long t0 = w[0], t1 = w[1];
            List<Item> p = planOf(c, t0, t1);
            long need = planBytes(p) * 35L / 100L + EST_EXTRA, free = SafeKeep.free(c);
            if (free >= 0 && free - need < KeepRules.RESERVE) throw new IllegalStateException("not enough free space (" + (free >> 20) + " MB free, about " + (need >> 20) + " MB needed)");
            // the requests go out first (the 180-s clock starts here)
            long reqMs = System.currentTimeMillis(); REQ = reqMs; long reqEl = android.os.SystemClock.elapsedRealtime();
            synchronized (REPLIES) { REPLIES.clear(); }
            for (int i = 1; i < TriGo.PKGS.length; i++) {
                String pkg = TriGo.PKGS[i], l = TriGo.suffix(pkg); Reply r = new Reply();
                boolean inst = false; try { c.getPackageManager().getPackageInfo(pkg, 0); inst = true; } catch (Throwable ignored) { }
                if (!inst) r.state = NOT_INSTALLED;
                synchronized (REPLIES) { REPLIES.put(l, r); }      // FIX-A (REVIEW RISK-1): the entry exists before the request goes out, so a quick busy / refused reply is kept
                if (inst) {
                    try {
                        Intent it = new Intent(ACTION_REQ).setComponent(new ComponentName(pkg, LeadLink.RECEIVER)).addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES)
                                .putExtra("from", "A").putExtra("proto", PROTO).putExtra("req", reqMs).putExtra("t0_s", t0).putExtra("t1_s", t1).putExtra("days", (int) w[2]).putExtra("ver", BuildConfig.VERSION_NAME);
                        c.sendBroadcast(it, LeadLink.PERM); LeadLink.log(c, "EXPORT_ALL_SENT to=" + l + " req=" + reqMs);
                    } catch (Throwable t) { synchronized (REPLIES) { r.state = FAILED; r.why = clean(String.valueOf(t)); } }
                }
            }
            SummaryExport.Options o = new SummaryExport.Options(); o.days = (int) w[2]; o.raw = false; o.analysis = false;
            SummaryExport.Result send = null; String sendWhy = "";
            try { send = ExportJob.runNow(c, o, null); if (send != null && send.uris.isEmpty()) sendWhy = clean(send.note); } catch (Throwable t) { sendWhy = clean(String.valueOf(t)); }
            String name = "MG_everything_" + new java.text.SimpleDateFormat("yyyyMMdd_HHmmss", Locale.UK).format(new java.util.Date()) + "_" + TAGS[Math.max(0, Math.min(2, choice))] + ".zip";
            out = pending(c, EcgExport.FOLDER, name);
            if (out == null) throw new IllegalStateException("android_below_10_or_no_entry");
            sp.edit().putString("pending_uri", out.toString()).apply();
            // was: Index ix = new Index(); StringBuilder copies = new StringBuilder(), noService = new StringBuilder();      // 0.155.0 SINCEKEEP (was)
            Index ix = new Index(); StringBuilder miss155 = new StringBuilder(); StringBuilder copies = new StringBuilder(), noService = new StringBuilder();      // 0.155.0 SINCEKEEP
            try (OutputStream os = c.getContentResolver().openOutputStream(out); ZipOutputStream z = new ZipOutputStream(os)) {
                z.setLevel(Deflater.BEST_SPEED);      // once, before the first entry (audit M6)
                sendSet(c, z, "A/", send, ix);
                writePlan(z, "A", "A/", p, ix);
                history(c, z, "H10/readings/ecg_history.json", ix);
                copies.append("A: this copy, ").append(BuildConfig.VERSION_NAME).append(", Send set ").append(send == null || send.uris.isEmpty() ? "not made " + sendWhy : "made").append(", newest strap record ").append(ix.newest > 0 ? whenUtc(ix.newest) : "none in the bins of the window").append('\n');
                // wait for B / C: ack within 180 s, then ready within 15 min (elapsedRealtime)
                while (true) {
                    long el = android.os.SystemClock.elapsedRealtime() - reqEl; boolean wait = false;
                    synchronized (REPLIES) { for (Reply r : REPLIES.values()) if (stillWaiting(r.state, el)) wait = true; }
                    if (!wait) break;
                    try { Thread.sleep(POLL_MS); } catch (InterruptedException ie) { break; }
                }
                java.util.TreeMap<String, Reply> fin; synchronized (REPLIES) { fin = new java.util.TreeMap<String, Reply>(REPLIES); }
                for (Map.Entry<String, Reply> e : fin.entrySet()) {
                    // was: String l = e.getKey(); Reply r = e.getValue(); String st = afterWait(r.state, r.ackAtMs, reqMs);      // 0.155.0 SINCEKEEP (was)
                    String l = e.getKey(), got155 = ""; Reply r = e.getValue(); String st = afterWait(r.state, r.ackAtMs, reqMs);      // 0.155.0 SINCEKEEP
                    copies.append(l).append(": ").append(st).append(r.why.isEmpty() ? "" : " (" + r.why + ")").append(r.ver.isEmpty() ? "" : ", " + r.ver).append(r.newest > 0 ? ", newest strap record " + whenUtc(r.newest) : "");
                    if (READY.equals(st)) { copies.append(", ").append(r.name).append(", ").append(r.files).append(" files, ").append(r.bytes).append(" bytes, md5 ").append(r.md5).append(", ");
                        long fr = SafeKeep.free(c);
                        // was: copies.append(fits(fr, r.bytes) ? transfer(c, z, l, r, ix) : "left out: not enough free space for its " + (r.bytes >> 20) + " MB part");      // FIX-A (REVIEW RISK-8)      // 0.155.0 SINCEKEEP (was)
                        got155 = fits(fr, r.bytes) ? transfer(c, z, l, r, ix) : "left out: not enough free space for its " + (r.bytes >> 20) + " MB part"; copies.append(got155);      // FIX-A (REVIEW RISK-8)      // 0.155.0 SINCEKEEP
                        copies.append("; its part zip stays in copy ").append(l).append("'s ").append(partFolder(l)).append(" (copy ").append(l).append(" keeps it: nothing is removed)"); }      // FIX-A (REVIEW F3)
                    if (!NOT_INSTALLED.equals(st) && !(READY.equals(st) && got155.endsWith("md5 checked"))) miss155.append(miss155.length() == 0 ? "" : ", ").append(l);      // 0.155.0 SINCEKEEP
                    if (FAILED.equals(st) && r.why.startsWith("no_service")) noService.append(noService.length() == 0 ? "" : " ").append("Copy ").append(l).append(": set MG Heart ").append(l).append(" > Battery > Unrestricted, then export again.");      // FIX-A (REVIEW RISK-5)
                    copies.append('\n');
                    LeadLink.log(c, "EXPORT_ALL_COPY part=" + l + " state=" + clean(st));
                }
                copies.append("H: copy H (H10 only) is not reachable from copy A over the lead link: export it in copy H itself.\n");
                copies.append("NOT IN THIS ZIP: the Full pulls and lead-run bundles (Download/MGpull), copy H, and anything older than the window.\n");
                z.putNextEntry(new ZipEntry("00_INDEX.txt"));
                z.write(masterIndex(c, choice, w, ix, copies.toString(), sendWhy).getBytes("UTF-8")); z.closeEntry();
            }
            Uri done = out; out = null;      // FIX-A (REVIEW F1 / NIT-9): nothing after this point (nor the next run's stale-pending clean-up) may delete the published zip
            sp.edit().remove("pending_uri").commit();
            publish(c, done);
            // was: line = "Saved " + name + " in Download/" + EcgExport.FOLDER + ": " + ix.files + " files, " + (ix.bytes >> 10) + " KB before zipping." + (noService.length() == 0 ? "" : " " + noService);      // 0.155.0 SINCEKEEP (was)
            line = "Saved " + name + " in Download/" + EcgExport.FOLDER + ": " + ix.files + " files, " + (ix.bytes >> 10) + " KB before zipping." + (miss155.length() == 0 ? "" : " Copy " + miss155 + " is missing from it. The next 'Since last export' starts from the same time again, so nothing is lost.") + (noService.length() == 0 ? "" : " " + noService);      // 0.155.0 SINCEKEEP
            // was: sp.edit().putLong("last_ok_t1_s", t1).putString("last_name", name).putString("last_uri", done.toString()).putString("last_line", line).apply();      // 0.155.0 SINCEKEEP (was)
            if (miss155.length() == 0) sp.edit().putLong("last_ok_t1_s", t1).apply(); sp.edit().putString("last_name", name).putString("last_uri", done.toString()).putString("last_line", line).apply();      // 0.155.0 SINCEKEEP
            logApp(c, "EXPORT_ALL_DONE name=" + name + " files=" + ix.files);
        } catch (Throwable t) {
            dropPending(c, out); sp.edit().remove("pending_uri").apply();
            line = "Export of everything failed: " + clean(String.valueOf(t.getMessage()));
            sp.edit().putString("last_line", line).apply();
            try { logApp(c, "EXPORT_ALL_FAILED why=" + clean(String.valueOf(t))); } catch (Throwable ignored) { }
        } finally { RUNNING.set(false); REQ = 0L; }
        return line;
    }

    /** One copy's zip from its provider into the master zip under its letter; md5 of the whole stream and of each entry. The result for its index line. */
    static String transfer(Context c, ZipOutputStream z, String letter, Reply r, Index ix) {
        ContentResolver cr = c.getContentResolver(); String[] at = { "", "" };      // FINAL NIT-1: {the entry being written, the last entry written whole}
        try (InputStream raw = cr.openInputStream(LeadPull.shareUri(letter, r.name))) {
            if (raw == null) return "not_served_by_" + letter;
            MessageDigest whole = MessageDigest.getInstance("MD5"); final long[] cnt = { 0 };
            java.security.DigestInputStream din = new java.security.DigestInputStream(new java.io.FilterInputStream(raw) {
                @Override public int read(byte[] b, int o, int n) throws IOException { int k = super.read(b, o, n); if (k > 0) cnt[0] += k; return k; }
                @Override public int read() throws IOException { int k = super.read(); if (k >= 0) cnt[0]++; return k; } }, whole);
            ZipInputStream zi = new ZipInputStream(din); int n = copyEntries(zi, z, letter, ix, at);
            byte[] rest = new byte[65536]; while (din.read(rest) > 0) { }
            String md5 = hex(whole.digest());
            return n + " entries" + (r.md5.isEmpty() || (md5.equals(r.md5) && cnt[0] == r.bytes) ? ", md5 checked" : ", MD5 MISMATCH (copy said " + r.md5 + " " + r.bytes + " bytes, got " + md5 + " " + cnt[0] + ")");
        } catch (SecurityException se) { return "refused_by_" + letter;
        } catch (java.io.FileNotFoundException fe) { return "not_served_by_" + letter;
        } catch (Throwable t) { return broken(z, ix, at, t); }      // FIX-A (REVIEW NIT-8); FINAL NIT-1: a 'partial' row only for an entry left open
    }
    /** FINAL (REVIEW-CODE-2 NIT-1): one copy's zip entries into the master zip under its letter. at[0] = the entry being written ("" between entries), at[1] = the last one written whole.
     *  Every written entry has its FILES row (FIX-A NIT-8); one with the bytes of an earlier entry is also listed as a duplicate, and the md5 keeps pointing at the first. */
    static int copyEntries(ZipInputStream zi, ZipOutputStream z, String letter, Index ix, String[] at) throws IOException {
        ZipEntry e; int n = 0;
        while ((e = zi.getNextEntry()) != null) {
            String nm = safeEntry(e.getName()); if (nm == null || e.isDirectory()) { ix.left(letter + "/" + e.getName(), "refused entry name"); continue; }
            String path = letter + "/" + nm;
            z.putNextEntry(new ZipEntry(path)); at[0] = path; Object[] h = stream(zi, z, Long.MAX_VALUE); z.closeEntry(); at[0] = ""; at[1] = path; n++;
            String first = ix.seen((String) h[1]);
            if (first != null) ix.dup(path + " (written)", first);
            ix.wrote(path, (Long) h[0], (String) h[1], "copy " + letter, "");
        }
        return n;
    }
    /** FINAL NIT-1: a transfer broke: an entry left open is closed and listed 'partial: transfer broken'; a break between entries (in the next entry's header) lists nothing, as
     *  every entry so far was written whole; the result names where it broke ('at' the open entry, 'after' the last whole one, or 'at start'). */
    static String broken(ZipOutputStream z, Index ix, String[] at, Throwable t) {
        boolean open = !at[0].isEmpty();
        if (open) { try { z.closeEntry(); } catch (Throwable ignored) { } ix.left(at[0], "partial: transfer broken"); }
        return "TRANSFER BROKEN " + (open ? "at " + at[0] : !at[1].isEmpty() ? "after " + at[1] : "at start") + " (" + clean(String.valueOf(t.getMessage())) + ")";
    }

    /** You > Your data: the last result line, the last zip's address and name (prefs export_all). */
    /** FIX-A (SMOKE-1): a String pref of this file's prefs, "" when missing or of another type (the You screen reads these outside a try). */
    static String pref(Context c, String key) { try { String v = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(key, ""); return v == null ? "" : v; } catch (RuntimeException e) { return ""; } }
    static String uiLine(Context c) { String l = pref(c, "last_line"); return l.isEmpty() ? "One zip with every copy's files (A, B, C and the H10) for the period you pick: their Send sets, raw history, logs, frames, live files, notes and lead files. Nothing is moved or deleted: copies B and C also keep their own part zips in Download/MGexportB and Download/MGexportC." : "Last: " + l; }
    static String lastUri(Context c) { return pref(c, "last_uri"); }
    static String lastName(Context c) { return pref(c, "last_name"); }
    /** The name without .zip (the notification's Send adds it). */
    static String bare(String name) { return name != null && name.endsWith(".zip") ? name.substring(0, name.length() - 4) : (name == null ? "" : name); }

    static String when(long s) { java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss zzz", Locale.UK); return f.format(new java.util.Date(s * 1000L)); }
    static String whenUtc(long s) { java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss 'UTC'", Locale.UK); f.setTimeZone(java.util.TimeZone.getTimeZone("UTC")); return f.format(new java.util.Date(s * 1000L)); }

    /** A B / C zip's own index. */
    static String indexOf(Context c, String letter, long t0s, long t1s, Index ix, String sendWhy, SummaryExport.Result r) {
        StringBuilder b = new StringBuilder(ExportMark.line(BuildConfig.VERSION_NAME, letter, "export_everything_part")).append('\n');
        b.append("window ").append(whenUtc(t0s)).append(" .. ").append(whenUtc(t1s)).append('\n');
        b.append("Send set: ").append(r == null || r.uris.isEmpty() ? "not made " + sendWhy : "made").append('\n');
        b.append("newest strap record: ").append(ix.newest > 0 ? whenUtc(ix.newest) : "none in the bins of the window").append(" (no strap command is sent: a copy is as fresh as its last pull)\n");
        return b.append(body(ix)).toString();
    }
    /** The master index: copies, files (path, bytes, md5, source, span), duplicates, left out. */
    static String masterIndex(Context c, int choice, long[] w, Index ix, String copies, String sendWhy) {
        StringBuilder b = new StringBuilder(ExportMark.line(BuildConfig.VERSION_NAME, "A", "export_everything_" + TAGS[Math.max(0, Math.min(2, choice))])).append('\n');
        b.append("window: ").append(CHOICES[Math.max(0, Math.min(2, choice))]).append(w[3] == 1 ? " (capped at 7 days)" : "").append(", ").append(when(w[0])).append(" .. ").append(when(w[1])).append(" (").append(whenUtc(w[0])).append(" .. ").append(whenUtc(w[1])).append(")\n");
        b.append("made: ").append(when(System.currentTimeMillis() / 1000L)).append(", phone ").append(android.os.Build.MODEL).append('\n');
        b.append("H10: ").append(h10Status(c)).append('\n');
        b.append("\nCOPIES\n").append(copies);
        return b.append('\n').append(body(ix)).toString();
    }
    static String h10Status(Context c) { try { return String.valueOf(H10Control.status(c)).replace('\n', ' '); } catch (Throwable t) { return "see the H10/ files and their phone_ms spans"; } }
    static String body(Index ix) {
        StringBuilder b = new StringBuilder("FILES (path,bytes,md5,source,span)\n");
        for (String r : ix.rows) b.append(r).append('\n');
        b.append("\nDUPLICATES (same bytes as the first path; not written again)\n"); for (String d : ix.dups) b.append(d).append('\n');
        b.append("\nLEFT OUT\n"); for (String l : ix.leftOut) b.append(l).append('\n');
        b.append("\n").append(ix.files).append(" files, ").append(ix.bytes).append(" bytes before zipping\n");
        return b.toString();
    }
}
