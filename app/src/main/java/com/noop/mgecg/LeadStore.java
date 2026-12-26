package com.noop.mgecg;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

// FILE VERSION 0.108.0 (2 Dec 2026): a packet file may be up to 600000 bytes (version 2 carries the beat windows; LeadLink still sends at most 262144); the strap gains of closure runs in strap_gains.txt in the same
// folder (one LeadGains line per closure run, the newest KEEP_GAINS kept; written whole through a temporary file): gains(), putGains(), latestGains(); keyOf() groups a list read once.
// FILE VERSION 0.104.0 (1 Dec 2026): NEW. The lead packets a copy holds (its own and the ones the other copies sent), one file each in lead_packets/ of the app's private files:
// <run>_<tri_at>_<letter>.bin, the newest KEEP (60) kept. Pure Java (java.io only; tested off the phone). A file is only ever written from a packet that LeadPacket.fromBytes accepted and valid() passed.
final class LeadStore {
    private LeadStore() { }

    static final String DIR = "lead_packets";
    // was: static final int KEEP = 60;      // 0.155.0 CHEST3 (was)
    static final int KEEP = 120;      // 0.155.0 CHEST3
    static final long MAX_FILE = 600000L;      // 0.108.0 (was 300000)

    private static String safe(String s) { return s == null ? "" : s.replaceAll("[^A-Za-z0-9]", ""); }

    /** File name of a packet: its key (run, shared start) and its copy letter. */
    static String name(LeadPacket p) { return safe(p.run) + "_" + p.triAt + "_" + safe(p.letter) + ".bin"; }

    /** A packet this app will store: a known run code, a copy letter A, B or C, a median beat with its apex inside it, beat times present. */
    static boolean valid(LeadPacket p) {
        if (p == null || !TriGo.isRun(p.run) || p.letter == null || p.letter.length() != 1 || "ABC".indexOf(p.letter) < 0) return false;
        if (p.avgUv == null || p.avgUv.length < 100 || p.pre <= 0 || p.pre >= p.avgUv.length || p.beatS == null || p.fs != 500) return false;
        return p.triAt >= 0L && p.startMs > 0L;
    }

    /** Writes the packet (whole file or nothing: a temporary file is renamed), then prunes. False when it was refused or could not be written. */
    static boolean put(File dir, LeadPacket p) {
        try {
            if (dir == null || !valid(p)) return false;
            byte[] b = p.toBytes();
            if (b.length == 0 || LeadPacket.fromBytes(b) == null) return false;
            if (!dir.isDirectory() && !dir.mkdirs()) return false;
            File tmp = new File(dir, name(p) + ".tmp"), f = new File(dir, name(p));
            try (FileOutputStream o = new FileOutputStream(tmp)) { o.write(b); }
            if (f.exists() && !f.delete()) { tmp.delete(); return false; }
            if (!tmp.renameTo(f)) { tmp.delete(); return false; }
            prune(dir);
            return true;
        } catch (Throwable t) { return false; }
    }

    private static File[] bins(File dir) {
        File[] fs = dir == null ? null : dir.listFiles();
        if (fs == null) return new File[0];
        List<File> l = new ArrayList<>();
        for (File f : fs) if (f.isFile() && f.getName().endsWith(".bin")) l.add(f);
        return l.toArray(new File[0]);
    }

    /** Keeps the newest KEEP packet files (by the time they were written, the name breaking ties). */
    static void prune(File dir) {
        File[] fs = bins(dir);
        if (fs.length <= KEEP) return;
        Arrays.sort(fs, new Comparator<File>() { @Override public int compare(File a, File b) { int c = Long.compare(b.lastModified(), a.lastModified()); return c != 0 ? c : b.getName().compareTo(a.getName()); } });
        for (int i = KEEP; i < fs.length; i++) fs[i].delete();
    }

    private static LeadPacket read(File f) {
        try { if (f.length() > MAX_FILE) return null; LeadPacket p = LeadPacket.fromBytes(Files.readAllBytes(f.toPath())); return valid(p) ? p : null; } catch (Throwable t) { return null; }
    }

    /** Every stored packet, the newest reading first. */
    static List<LeadPacket> all(File dir) {
        List<LeadPacket> out = new ArrayList<>();
        for (File f : bins(dir)) { LeadPacket p = read(f); if (p != null) out.add(p); }
        Collections.sort(out, new Comparator<LeadPacket>() { @Override public int compare(LeadPacket a, LeadPacket b) { int c = Long.compare(b.startMs, a.startMs); return c != 0 ? c : a.letter.compareTo(b.letter); } });
        return out;
    }

    /** The packets of one run (same key), in the order A, B, C. */
    static List<LeadPacket> forKey(File dir, String key) {
        List<LeadPacket> out = new ArrayList<>();
        if (key == null) return out;
        for (LeadPacket p : all(dir)) if (key.equals(p.key())) out.add(p);
        Collections.sort(out, new Comparator<LeadPacket>() { @Override public int compare(LeadPacket a, LeadPacket b) { return a.letter.compareTo(b.letter); } });
        return out;
    }

    /** The packet of one copy in one run, or null. */
    static LeadPacket one(File dir, String key, String letter) {
        for (LeadPacket p : forKey(dir, key)) if (p.letter.equals(letter)) return p;
        return null;
    }

    /** The packets of one copy (its own runs), the newest first, at most max. */
    static List<LeadPacket> ofLetter(File dir, String letter, int max) {
        List<LeadPacket> out = new ArrayList<>();
        for (LeadPacket p : all(dir)) if (p.letter.equals(letter) && out.size() < max) out.add(p);
        return out;
    }

    /** The key of the run whose packet from this copy started within 30 s of startMs, or "" (the readings list finds a run by its reading). */
    static String keyOfReading(File dir, String letter, long startMs) {
        for (LeadPacket p : all(dir)) if (p.letter.equals(letter) && Math.abs(p.startMs - startMs) <= 30000L) return p.key();
        return "";
    }

    /** 0.108.0: the packets of one run (same key) from a list read once (all()), in the order A, B, C. */
    static List<LeadPacket> keyOf(List<LeadPacket> all, String key) {
        List<LeadPacket> out = new ArrayList<>();
        if (key == null || all == null) return out;
        for (LeadPacket p : all) if (key.equals(p.key())) out.add(p);
        Collections.sort(out, new Comparator<LeadPacket>() { @Override public int compare(LeadPacket a, LeadPacket b) { return a.letter.compareTo(b.letter); } });
        return out;
    }

    // ------------------------------------------------------------------ 0.108.0: strap gains of closure runs
    static final String GAINS = "strap_gains.txt";
    static final int KEEP_GAINS = 30;
    private static final Object GAIN_LOCK = new Object();

    /** The stored strap gains, the newest run first (unreadable lines are skipped). */
    static List<LeadGains.Set> gains(File dir) {
        List<LeadGains.Set> out = new ArrayList<>();
        synchronized (GAIN_LOCK) {
            try {
                File f = new File(dir, GAINS);
                if (dir == null || !f.isFile() || f.length() > 200000L) return out;
                for (String line : new String(Files.readAllBytes(f.toPath()), java.nio.charset.StandardCharsets.UTF_8).split("\n")) { LeadGains.Set g = LeadGains.decode(line); if (g != null) out.add(g); }
            } catch (Throwable ignored) { }
        }
        Collections.sort(out, new Comparator<LeadGains.Set>() { @Override public int compare(LeadGains.Set a, LeadGains.Set b) { return Long.compare(b.runMs, a.runMs); } });
        return out;
    }

    /** The gains of the newest closure run, or null. */
    static LeadGains.Set latestGains(File dir) { List<LeadGains.Set> l = gains(dir); return l.isEmpty() ? null : l.get(0); }

    /** Stores g (a line with the same run key is replaced), keeps the newest KEEP_GAINS runs. True when the file changed (false: refused, the same gains already there, or not written). */
    static boolean putGains(File dir, LeadGains.Set g) {
        if (dir == null || g == null || g.key == null || g.key.isEmpty()) return false;
        synchronized (GAIN_LOCK) {
            try {
                List<LeadGains.Set> l = gains(dir);
                String line = LeadGains.encode(g);
                for (LeadGains.Set o : l) if (o.key.equals(g.key)) { LeadGains.Set same = LeadGains.decode(line); if (same != null && LeadGains.encode(o).equals(LeadGains.encode(withSaved(same, o.savedMs)))) return false; }
                List<LeadGains.Set> keep = new ArrayList<>();
                keep.add(g);
                for (LeadGains.Set o : l) if (!o.key.equals(g.key)) keep.add(o);
                Collections.sort(keep, new Comparator<LeadGains.Set>() { @Override public int compare(LeadGains.Set a, LeadGains.Set b) { return Long.compare(b.runMs, a.runMs); } });
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < keep.size() && i < KEEP_GAINS; i++) sb.append(LeadGains.encode(keep.get(i))).append('\n');
                if (!dir.isDirectory() && !dir.mkdirs()) return false;
                File tmp = new File(dir, GAINS + ".tmp"), f = new File(dir, GAINS);
                try (FileOutputStream o = new FileOutputStream(tmp)) { o.write(sb.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8)); }
                if (f.exists() && !f.delete()) { tmp.delete(); return false; }
                if (!tmp.renameTo(f)) { tmp.delete(); return false; }
                return true;
            } catch (Throwable t) { return false; }
        }
    }

    private static LeadGains.Set withSaved(LeadGains.Set g, long savedMs) { g.savedMs = savedMs; return g; }

    /** The copy letters that take part in a run (their role is neither empty nor "not used"), in the order A, B, C. */
    static List<String> wanted(String run) {
        List<String> out = new ArrayList<>();
        for (String l : new String[] { "A", "B", "C" }) { String r = TriGo.role(run, l); if (!r.isEmpty() && !"not used".equals(r)) out.add(l); }
        return out;
    }

    /** "Waiting for strap B / C": the copies of the run with no packet here yet; "" when all are in. */
    static String waiting(String run, List<LeadPacket> have) {
        StringBuilder sb = new StringBuilder();
        for (String l : wanted(run)) { boolean in = false; for (LeadPacket p : have) if (l.equals(p.letter)) in = true; if (!in) sb.append(sb.length() == 0 ? "" : " / ").append(l); }
        return sb.length() == 0 ? "" : "Waiting for strap " + sb;
    }
}
