package com.noop.mgecg;

// FILE VERSION 0.151.0 (23 Dec 2026): (TAGAFTER) a tag can be set or changed after the reading (setLater).
// FILE VERSION 0.25.2 (30 Oct 2026): the position or activity tag the person picks before Start (lying, sitting, standing, after exercise), kept in reading_tags.csv (strap-independent: phone time, unix seconds). Pure Java.

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;

final class ReadingTag {
    private ReadingTag() {}
    // 0.151.0 TAGAFTER begin
    /** The end of a line written after the reading ("start,tag,set"): it belongs to exactly that reading, wins over the tag picked before Start, and the last one counts. */
    static final String SET = ",set";
    static final String NO_TAG = "No tag";
    static boolean isSet(String v) { return v != null && v.endsWith(SET); }
    static String plain(String v) { return isSet(v) ? v.substring(0, v.length() - SET.length()).trim() : v; }

    /** Sets or changes the tag of a saved reading (worker thread). The strap position in the old tag ("@ Ankle L") stays. False when it could not be written. */
    static boolean setLater(File dir, long startSec, String tag) {
        if (dir == null || startSec <= 0) return false;
        String old = forReading(dir, startSec); int at = old.indexOf("@ ");
        String t = (tag == null || tag.trim().isEmpty() ? NO_TAG : tag.replace(',', ' ').trim()) + (at >= 0 ? " " + old.substring(at) : "");
        try (FileWriter w = new FileWriter(new File(dir, "reading_tags.csv"), true)) { w.write(startSec + "," + t + SET + "\n"); return true; } catch (Exception e) { return false; }
    }
    // 0.151.0 TAGAFTER end

    /** Appends "unix_seconds,tag" (also an empty tag, so an earlier tag does not carry over to the next reading). */
    static void note(File dir, String tag) {
        if (dir == null) return;
        try (FileWriter w = new FileWriter(new File(dir, "reading_tags.csv"), true)) { w.write((System.currentTimeMillis() / 1000L) + "," + (tag == null ? "" : tag.replace(',', ' ')) + "\n"); } catch (Exception ignored) { }
    }

    /** The tag noted from 90 s before to 30 s after the reading's first frame; empty when none. */
    static String forReading(File dir, double t0) {
        if (dir == null) return "";
        File f = new File(dir, "reading_tags.csv"); if (!f.exists() || f.length() > 2000000) return "";
        String best = ""; double bestD = 1e9;
        try (BufferedReader br = new BufferedReader(new FileReader(f))) {
            String ln; while ((ln = br.readLine()) != null) { int c = ln.indexOf(','); if (c < 1) continue; double t; try { t = Double.parseDouble(ln.substring(0, c)); } catch (NumberFormatException e) { continue; }
                String sv = ln.substring(c + 1).trim(); if (isSet(sv)) { if (Math.abs(t - t0) <= 2) { bestD = -1; best = plain(sv); } continue; }      // 0.151.0 TAGAFTER: set on the reading itself, the last one wins
                double d = t - t0; if (d >= -90 && d <= 30 && Math.abs(d) < bestD) { bestD = Math.abs(d); best = ln.substring(c + 1).trim(); } }
        } catch (Exception ignored) { }
        return best;
    }
}
