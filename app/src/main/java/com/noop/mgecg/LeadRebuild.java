package com.noop.mgecg;

// FILE VERSION 0.155.0 (25 Dec 2026): (CHEST3) NEW. A guided chest recording whose app was closed in the middle: its raw frames are in the reading's own file, only its packets were never made. find() looks in the reading notes for the newest one of
//   the last day; make() builds the packets exactly as the end of a run does (LeadClip.build), keeps them and sends them to the copy that started the run. Copy A offers it on the gel-pad page; copies B and C do it by themselves when their app
//   opens. It only reads the raw file; nothing is deleted or changed, no strap command. pick() is pure (Build155CTest). NOT RUN ON A DEVICE.

import android.content.Context;

import java.io.File;
import java.nio.file.Files;
import java.util.List;
import java.util.Map;

final class LeadRebuild {
    private LeadRebuild() { }

    static final String BUTTON = "Make the 12 leads from the stored recording", NOTHING = "Too little was recorded to make a place. The raw data are kept and go out with the export.";
    static final long DAY_S = 86400L, QUIET_MS = 60000L, MAX_BIN = 80L * 1024 * 1024;
    static final class Left { long startSec, triAt; String run = "", letter = "", home = ""; File bin; }

    /** The newest guided recording of the last day that has no packet note; null = none. */
    static Left pick(Map<Long, Map<String, String>> notes, long nowSec) {
        Left o = null; if (notes != null) for (Map.Entry<Long, Map<String, String>> e : notes.entrySet()) {
            Map<String, String> m = e.getValue(); long s = e.getKey(); if (m == null || s > nowSec || nowSec - s > DAY_S || o != null && s <= o.startSec) continue; String r = m.get("lead_run"), l = m.get("lead_copy");
            if (!LeadClip.ONE.equals(r) && !LeadClip.OWN.equals(r) || m.containsKey("lead_packet") || l == null || !l.matches("[ABC]")) continue;
            long t; try { t = Long.parseLong(String.valueOf(m.get("lead_tri_at"))); } catch (NumberFormatException x) { continue; } if (t <= 0L) continue;
            o = new Left(); o.startSec = s; o.triAt = t; o.run = r; o.letter = l; String h = m.get("lead_home"); o.home = h == null ? "" : h;
        }
        return o;
    }
    private static long seen = -1L; private static Left last;
    /** Worker thread. Only a file that nothing has written to for a minute; not while a run records here. */
    static synchronized Left find(Context c, long now) {
        if (LeadRun.active()) return null; File d = c.getExternalFilesDir(null), nf = d == null ? null : new File(d, "reading_notes.csv"); if (nf == null || !nf.isFile()) return null;
        if (nf.length() != seen) { last = pick(ReadingNotes.all(d), now / 1000L); seen = nf.length(); } Left x = last; if (x == null) return null;
        x.bin = ProReportMaker.findBin(d, x.startSec); return x.bin == null || x.bin.length() == 0L || x.bin.length() > MAX_BIN || now - x.bin.lastModified() < QUIET_MS ? null : x;
    }
    /** Worker thread. How many packets were made. */
    static int make(Context c, Left x) throws java.io.IOException {
        File d = c.getExternalFilesDir(null); String[] plan = "A".equals(x.letter) ? LeadPadsPage.plans(c).get(x.triAt) : null, pkg = { null }; for (String p : TriGo.PKGS) if (TriGo.suffix(p).equals(x.home)) pkg[0] = p;
        List<LeadPacket> l = LeadClip.build(LeadBeat.frames(Files.readAllBytes(x.bin.toPath())), x.run, x.letter, x.triAt, x.startSec * 1000L, plan == null ? LeadClip.places(x.run) : plan); int n = 0;
        for (LeadPacket p : l) { if (LeadLink.keep(c, p)) n++; LeadLink.send(c, p, pkg[0]); }
        ReadingNotes.put(d, x.startSec, "lead_packet", n > 0 ? "1" : "0"); ReadingNotes.put(d, x.startSec, "lead_rebuilt", String.valueOf(n)); LeadLink.log(c, "LEAD_REBUILT run=" + x.run + " copy=" + x.letter + " tri_at=" + x.triAt + " packets=" + n); return n;
    }
    static String line(Left x, java.util.TimeZone tz) { java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("HH:mm", java.util.Locale.UK); f.setTimeZone(tz); return "The recording of " + f.format(new java.util.Date(x.startSec * 1000L)) + " was cut off. Its raw data are kept: nothing is lost."; }
    /** Copies B and C, when their app opens: after 8 s, and once more a minute later (opened right after the stop, the file is not quiet yet). */
    static void auto(Context a) {
        if (!CopyB.B || CopyB.H) return; final Context c = a.getApplicationContext();
        new Thread(new Runnable() { @Override public void run() { try { for (int k = 0; k < 2; k++) { Thread.sleep(k == 0 ? 8000L : QUIET_MS); Left x = find(c, System.currentTimeMillis()); if (x != null) { make(c, x); break; } } } catch (Throwable ignored) { } } }, "lead-rebuild").start();
    }
}
