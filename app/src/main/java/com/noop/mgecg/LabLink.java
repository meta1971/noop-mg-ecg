package com.noop.mgecg;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.file.Files;

// FILE VERSION 0.105.0 (1 Dec 2026): NEW. LabShare over the private channel of 0.104.0 (LeadLink): after a meter run a copy sends its LabRecord (113 bytes) to every other installed copy as an EXPLICIT
// broadcast to that copy's LeadLinkReceiver, with the action ACTION below and under the SAME signature permission LeadLink.PERM. No new permission, no new receiver, no manifest change: the receiver has no
// intent filter (it is addressed by component), so a second action needs nothing in the manifest; LeadLinkReceiver hands every intent to LeadLink.receive and to LabLink.receive, each takes only its own action.
// A received record is checked (LabRecord.fromBytes: exact length, magic, version, letter A-C, finite numbers inside their ranges), never taken for this copy's own letter, and kept as lab_board/strap_<letter>.bin
// in this app's private files when it is as new as or newer than the one held (the file name comes from a fixed list). Nothing is applied from a received record: the board only shows it.
// NOT RUN ON A DEVICE: sending, receiving, delivery to a copy that is not running.
final class LabLink implements LabShare {
    static final String ACTION = "com.noop.mgecg.action.LAB_RESULT";
    static final String X_RECORD = "lab_record";
    static final String DIR = "lab_board";

    private final Context app;
    private LabLink(Context c) { app = c; }

    /** Makes this class the LabShare of the app (once). */
    static void ensure(Context c) {
        try { if (c != null && !(LabShare.Hub.get() instanceof LabLink)) LabShare.Hub.set(new LabLink(c.getApplicationContext() != null ? c.getApplicationContext() : c)); } catch (Throwable ignored) { }
    }

    private static File dir(Context c) { return new File(c.getFilesDir(), DIR); }
    private static boolean installed(Context c, String pkg) { try { c.getPackageManager().getPackageInfo(pkg, 0); return true; } catch (Throwable e) { return false; } }

    // ------------------------------------------------------------------ LabShare
    /** Sends on a short thread of its own: the caller is never held up. */
    @Override public void publish(final String copy, final String line) {
        try { new Thread(new Runnable() { @Override public void run() { sendLine(app, line); } }, "lab-link").start(); } catch (Throwable ignored) { }
    }
    @Override public String received(String copy) { LabRecord r = read(dir(app), copy); return r == null ? null : r.toLine(); }

    // ------------------------------------------------------------------ sending
    /** Result of a send, for "Send again": the letters it went to ("B,C"), "" when no other copy is installed, null when this copy has no meter run to send. Sent is not received. */
    static String sendLine(Context c, String line) {
        try {
            LabRecord r = LabRecord.fromLine(LeadLink.letter(c), line);
            if (r == null) return null;
            byte[] b = r.toBytes(); if (b.length != LabRecord.BYTES) return null;
            StringBuilder to = new StringBuilder(); String self = c.getPackageName();
            for (String pkg : TriGo.PKGS) {
                if (pkg.equals(self) || !installed(c, pkg)) continue;
                try {
                    Intent it = new Intent(ACTION).setComponent(new ComponentName(pkg, LeadLink.RECEIVER)).addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES).putExtra(X_RECORD, b);
                    c.sendBroadcast(it, LeadLink.PERM);
                    if (to.length() > 0) to.append(',');
                    to.append(TriGo.suffix(pkg));
                } catch (Throwable e) { LeadLink.log(c, "LAB_RESULT_SEND_FAILED to=" + TriGo.suffix(pkg) + " " + e); }
            }
            LeadLink.log(c, "LAB_RESULT_SENT to=" + (to.length() == 0 ? "none" : to) + " from=" + r.letter + " ts=" + r.ts + " bytes=" + b.length);
            return to.toString();
        } catch (Throwable e) { LeadLink.log(c, "LAB_RESULT_SEND_FAILED " + e); return ""; }
    }

    // ------------------------------------------------------------------ receiving
    /** The receiver's work for this action: check, store, log. */
    static void receive(Context c, Intent in) {
        if (in == null || !ACTION.equals(in.getAction())) return;
        byte[] b = in.getByteArrayExtra(X_RECORD);
        LabRecord r = LabRecord.fromBytes(b);
        if (r == null) { LeadLink.log(c, "LAB_RESULT_RX_REFUSED malformed bytes=" + (b == null ? -1 : b.length)); return; }
        if (r.letter.equals(LeadLink.letter(c))) { LeadLink.log(c, "LAB_RESULT_RX_REFUSED own_letter=" + r.letter); return; }      // a copy never takes its own letter from outside
        int s = put(dir(c), r);
        LeadLink.log(c, "LAB_RESULT_RX from=" + r.letter + " ts=" + r.ts + " bytes=" + b.length + (s == 1 ? " stored" : s == 0 ? " older_than_held" : " not_stored"));
    }

    // ------------------------------------------------------------------ the store (java.io only; tested off the phone)
    /** 1 stored, 0 not stored because the record held for that letter is newer, -1 refused or not written. Whole file or nothing (a temporary file is renamed). */
    static synchronized int put(File dir, LabRecord r) {
        try {
            if (dir == null || r == null || !r.valid()) return -1;
            String name = LabRecord.fileName(r.letter); if (name == null) return -1;
            byte[] b = r.toBytes(); if (LabRecord.fromBytes(b) == null) return -1;
            if (!LabRecord.newer(r, read(dir, r.letter))) return 0;
            if (!dir.isDirectory() && !dir.mkdirs()) return -1;
            File tmp = new File(dir, name + ".tmp"), f = new File(dir, name);
            try (FileOutputStream o = new FileOutputStream(tmp)) { o.write(b); }
            if (f.exists() && !f.delete()) { tmp.delete(); return -1; }
            if (!tmp.renameTo(f)) { tmp.delete(); return -1; }
            return 1;
        } catch (Throwable t) { return -1; }
    }
    /** The record held for a letter, or null (none, unreadable, or a file whose content is not a record of THAT letter). */
    static LabRecord read(File dir, String letter) {
        try {
            String name = LabRecord.fileName(letter); if (dir == null || name == null) return null;
            File f = new File(dir, name); if (!f.isFile() || f.length() != LabRecord.BYTES) return null;
            LabRecord r = LabRecord.fromBytes(Files.readAllBytes(f.toPath()));
            return r != null && r.letter.equals(letter) ? r : null;
        } catch (Throwable t) { return null; }
    }
}
