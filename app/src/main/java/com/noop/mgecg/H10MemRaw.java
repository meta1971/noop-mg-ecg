package com.noop.mgecg;

// FILE VERSION 0.151.0 (23 Dec 2026): (H10MEMFIX) a recording in the H10's memory that cannot be fetched whole: its raw bytes on the phone, and the rule for when it may be removed.
// WHY: the H10 ended a recording at a link loss; it is listed at 60 bytes, but its fetch goes on and on (after about 60 bytes only FF FF 03 = 65535 ms). The app stopped that
// fetch, kept the recording on the belt and, rightly, started no new one over it: no memory backup since then.
// THE FILE: h10_mem_raw_<name>.bin, <name> = the exercise's folder on the H10 (MGH<unix s>): the reply's bytes exactly as they came, no header. Only ever appended to: a later fetch that
// brought more of the same adds the rest, one that brought other bytes gets the next name (_2 .. _9). Not packed by the nightly archive, never deleted by the app.
// Pure Java, no Android; H10Rec calls it.

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.Arrays;

final class H10MemRaw {
    private H10MemRaw() {}

    static final String PREFIX = "h10_mem_raw_", SUFFIX = ".bin";

    /** "/MGH1797000000/SAMPLES.BPB" -> "MGH1797000000": the last folder, only letters, digits, - and _; "unknown" when there is none. */
    static String exerciseName(String path) {
        if (path == null) return "unknown";
        int b = path.lastIndexOf('/'), a = b > 0 ? path.lastIndexOf('/', b - 1) : -1;
        String n = b > 0 ? path.substring(a + 1, b).replaceAll("[^A-Za-z0-9_-]", "") : "";
        return n.isEmpty() ? "unknown" : n.length() > 40 ? n.substring(0, 40) : n;
    }
    static String fileName(String name, int k) { return PREFIX + name + (k <= 1 ? "" : "_" + k) + SUFFIX; }

    static final class Saved { boolean ok, had; String file = "", why = ""; }

    /** Puts the bytes on the phone and reads them back: ok only when a file holds exactly these bytes, or begins with them (an earlier fetch brought more). Never throws. */
    static Saved save(File dir, String name, byte[] b) {
        Saved r = new Saved();
        if (b == null || b.length == 0) { r.why = "nothing came"; return r; }
        if (dir == null) { r.why = "no folder"; return r; }
        try {
            for (int k = 1; k <= 9; k++) {
                File f = new File(dir, fileName(name, k));
                byte[] had = f.exists() ? read(f) : new byte[0];
                if (starts(had, b)) { r.ok = true; r.had = true; r.file = f.getName(); return r; }
                if (!starts(b, had)) continue;                       // other bytes: the next name
                FileOutputStream o = new FileOutputStream(f, true);
                try { o.write(b, had.length, b.length - had.length); o.flush(); try { o.getFD().sync(); } catch (Throwable ignored) { } } finally { o.close(); }
                r.file = f.getName();
                r.ok = f.length() == b.length && Arrays.equals(read(f), b);
                if (!r.ok) r.why = "read back " + f.getName() + ": " + f.length() + " bytes for " + b.length;
                return r;
            }
            r.why = "no free file name";
        } catch (Throwable t) { r.ok = false; r.why = "could not write: " + t; }
        return r;
    }
    private static boolean starts(byte[] a, byte[] p) { if (a.length < p.length) return false; for (int i = 0; i < p.length; i++) if (a[i] != p[i]) return false; return true; }
    private static byte[] read(File f) throws java.io.IOException {
        ByteArrayOutputStream o = new ByteArrayOutputStream(); FileInputStream in = new FileInputStream(f);
        try { byte[] b = new byte[8192]; int n; while ((n = in.read(b)) > 0) o.write(b, 0, n); } finally { in.close(); }
        return o.toByteArray();
    }

    /** Is a raw copy of this recording with at least n bytes on the phone? */
    static boolean held(File dir, String name, int n) {
        if (dir == null || n <= 0) return false;
        for (int k = 1; k <= 9; k++) if (new File(dir, fileName(name, k)).length() >= n) return true;
        return false;
    }
    /** The bytes in a saved key "<name>|long|<bytes>" of this recording, else -1. */
    static int longBytes(String key, String name) {
        String p = name + "|long|";
        if (key == null || !key.startsWith(p)) return -1;
        try { return Integer.parseInt(key.substring(p.length())); } catch (NumberFormatException e) { return -1; }
    }

    /** How a fetch failed: "long" (more than the listed size; H10Rec makes it "more" when what came past it is not filler), "stall" (the H10 stopped answering), "unreadable" (a whole reply that is no exercise), "refused <n>" (the H10's own
     *  error), "link" (a lost frame, a write that failed: says nothing about the recording). "format" (a whole reply this app does not read) is the caller's. */
    static String kind(int err, String why) {
        if (why != null && why.startsWith("reply longer than the file")) return "long";
        if (err == 108) return "stall";
        if (err == 203) return "unreadable";
        if (err == 200 || err == 303) return "link";
        return "refused " + err;
    }
    /** Does this failure speak against the recording itself? */
    static boolean fault(String kind) { return kind != null && !"link".equals(kind); }
    static String key(String name, String kind, int bytes) { return name + "|" + kind + "|" + bytes; }

    /** Do these bytes, which ran past the listed size, end in the H10's filler (FF FF 03 over and over, over at least half of what came past the size, 24 bytes or more)? Then the recording had
     *  ended before and nothing more was to come. Anything else past the size could be beats behind a wrong size: "more", never removed. */
    static boolean filler(byte[] b, long listed) {
        if (b == null || listed < 0L || b.length <= listed) return false;
        int n = 1, e = b.length - 1; while (n < b.length && (n < 3 || b[e - n] == b[e - n + 3])) n++;
        int ff = 0, three = 0; for (int i = 0; i < 3 && i < b.length; i++) { if (b[e - i] == (byte) 0xFF) ff++; else if (b[e - i] == 3) three++; }
        return ff == 2 && three == 1 && n >= Math.max(24L, (b.length - listed + 1) / 2);
    }

    /** May the recording be removed from the H10? It is this app's own and the only one, the H10 has said that it is not recording, every byte that came is on the phone (read back), and
     *  nothing of it is left behind: its fetch ran past its listed size into filler, or it failed in the same way after the same bytes on the connection before too AND all its listed bytes
     *  came. A recording of which only a part came (a stall or the H10's own error half way) stays on the belt, however often that happens. */
    static boolean mayClear(boolean ours, boolean ended, boolean rawOk, int bytes, long listed, String kind, String prevKey, String key) {
        if (!ours || !ended || !rawOk || bytes <= 0 || !fault(kind)) return false;
        if ("long".equals(kind)) return true;
        if ("more".equals(kind) || !key.equals(prevKey)) return false;
        return listed >= 0L ? bytes >= listed : "format".equals(kind) || "unreadable".equals(kind);
    }

    // ------------------------------------------------------------------ plain words for the H10 card
    private static String rec(String when) { return when == null || when.isEmpty() ? "an old recording" : "the recording of " + when; }
    static final String CLEARED = "Put right: ";
    static boolean cleared(String note) { return note != null && note.startsWith(CLEARED); }
    static String noteCleared(String when, int bytes) { return CLEARED + rec(when) + " in the belt could not be read whole. The " + bytes + " bytes that came are saved on the phone and the belt was cleared, so it can record again."; }
    static String noteKept(String when, int bytes) {
        return "The belt could not hand over " + rec(when) + ". " + (bytes > 0 ? "The " + bytes + " bytes that came are saved on the phone. " : "") + "It is still in the belt and is tried again at the next connection. Until then there is no memory backup; the live recording is not affected.";
    }
    static String noteRefused(String when, int bytes) {
        return "The belt did not delete " + rec(when) + " (the " + bytes + " bytes that came are saved on the phone). It is tried again at the next connection. Until then there is no memory backup; the live recording is not affected.";
    }
}
