package com.noop.mgecg;

// FILE VERSION 0.101.0 (29 Nov 2026): NEW. Adds the five 0.101.0 meta tags (ecg-ver, ecg-uv, ecg-qt, ecg-rr, ecg-beat) to reports saved by earlier builds, from the raw .bin that sits beside each report, so the usual-beat card, the QT-RR line
// and the PDF page can use the whole history. It ONLY inserts those tags into the head: the body, the old tags and every number the report already shows are left exactly as they were (so nothing is re-scaled twice and nothing the
// strap added at the time is lost). The scale written is the one in use now, because the beat is measured from the raw counts now. The write goes to a temp file, is checked to be the old file plus the inserted block, then renamed over.
// Pure Java on purpose: tested off the phone.

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

final class ReportRebuild {
    private ReportRebuild() {}
    private static final Charset UTF8 = Charset.forName("UTF-8");

    interface Progress { void step(int done, int total, String what); boolean cancelled(); }

    static final class Outcome { int total, added, already, noRaw, unusable, failed; boolean cancelled; }

    /** True when the report was made before the tags existed (it has the old head tags but no ecg-beat). Reads only the first 12000 bytes. */
    static boolean needs(File report) {
        try {
            String head = OwnBeat.readHead(report, 12000); if (head == null) return false;
            return head.contains("name=\"ecg-grade\"") && !head.contains("name=\"ecg-beat\"");
        } catch (Throwable t) { return false; }
    }

    /** The reports in dir that need the tags, oldest first. */
    static List<File> pending(File dir) {
        List<File> out = new ArrayList<File>(); File[] fs = dir == null ? null : dir.listFiles(); if (fs == null) return out;
        for (File f : fs) { String n = f.getName(); if (n.startsWith("ecg_report_") && n.endsWith(".html") && needs(f)) out.add(f); }
        java.util.Collections.sort(out, new java.util.Comparator<File>() { @Override public int compare(File a, File b) { return a.getName().compareTo(b.getName()); } });
        return out;
    }

    /** Pure: html with the five tags inserted after the last ecg- meta tag of the head (or before </head>). Null when it already has ecg-beat or has no head. */
    static String insertTags(String html, String ver, String uv, String qt, String rr, String beat) { return insertTags(html, ver, uv, qt, rr, beat, null); }

    /** 0.109.0 (X7b-3): qtm = the QT / T method tag (ecg-qtm), or null for the five 0.101.0 tags only. */
    static String insertTags(String html, String ver, String uv, String qt, String rr, String beat, String qtm) {
        if (html == null) return null;
        int he = html.indexOf("</head>"); if (he < 0 || he > 20000) return null;
        String head = html.substring(0, he); if (head.contains("name=\"ecg-beat\"")) return null;
        int at = -1, from = 0;
        while (true) { int m = head.indexOf("<meta name=\"ecg-", from); if (m < 0) break; int e = head.indexOf('>', m); if (e < 0) break; at = e + 1; from = e + 1; }
        if (at < 0) at = he;
        String blk = "<meta name=\"ecg-ver\" content=\"" + ver + "\"><meta name=\"ecg-uv\" content=\"" + uv + "\"><meta name=\"ecg-qt\" content=\"" + qt + "\">"
                + (qtm == null ? "" : "<meta name=\"ecg-qtm\" content=\"" + qtm + "\">")      // 0.109.0 round 3 (X7d, R2 S1): ver, uv, qt, qtm, rr, beat = saveReportFile's order, so withoutTags() cuts the whole block
                + "<meta name=\"ecg-rr\" content=\"" + rr + "\"><meta name=\"ecg-beat\" content=\"" + beat + "\">";
        return html.substring(0, at) + blk + html.substring(at);
    }

    /** Pure: the old text again (the inserted block cut out). For the test and for anyone who wants the original back. */
    static String withoutTags(String html) {
        int a = html.indexOf("<meta name=\"ecg-ver\""); if (a < 0) return html;
        int b = html.indexOf("<meta name=\"ecg-beat\"", a); if (b < 0) return html; int e = html.indexOf('>', b); if (e < 0) return html;
        return html.substring(0, a) + html.substring(e + 1);
    }

    /** 0.109.0 round 4 (X7e-3, R1 S3): true = a back-filled report's ecg-qtm says 0108, because its body (QT, QTc, T, Tp-Te shown in the page) was measured by the old build;
     *  "-" (reading not usable) stays "-". false = today's method tag (X7d round 3), which put old-body values on the W1 trend line. */
    static final boolean BACKFILL_TAG_0108 = true;

    /** 0.109.0 round 4 (X7e-3): the ecg-qtm written into an old report. Pure. */
    static String backfillQtm(String today) {
        if (!BACKFILL_TAG_0108) return today;
        return today == null || today.equals("-") ? today : W1Port.METHOD_TAG_0108;
    }

    /** 0 added, 1 already had them, 2 raw file missing or too short, 3 reading not usable (tags written as "-", so it is not tried again), 4 failed. */
    static int one(File report, File dir) {
        try {
            if (!needs(report)) return 1;
            File bin = H10Validation.findBin(dir, H10Validation.unixOf(report)); if (bin == null) return 2;
            byte[] raw = Files.readAllBytes(bin.toPath()); List<byte[]> mine = new ArrayList<byte[]>();
            for (byte[] f : ProAnalysis.frames(raw)) if (f.length == 1584 && (f[9] & 0xFF) == 16 && ProAnalysis.crcOk(f)) mine.add(f);
            if (mine.size() < 5) return 2;
            EcgR16Analyzer.Result res = EcgR16Analyzer.analyse(mine); if (res == null) return 4;
            res.sqiReading = null;      // 0.109.0 round 4 (X7e-2, R1 S2): not used here; lastResult no longer holds it
            boolean usable = EcgReport.grade(res).letter != 'D';
            String[] t = EcgReport.ownTags(res, usable);
            String old = new String(Files.readAllBytes(report.toPath()), UTF8);
            String nw = insertTags(old, EcgReport.BUILD, String.format(Locale.US, "%.5f", ScaleSetting.uv()), t[0], t[1], t[2], backfillQtm(t[3])); if (nw == null) return 1;
            if (!withoutTags(nw).equals(old)) return 4;                       // the only change must be the block
            File tmp = new File(report.getParentFile(), report.getName() + ".tmp"); FileOutputStream o = new FileOutputStream(tmp);
            try { o.write(nw.getBytes(UTF8)); o.getFD().sync(); } finally { o.close(); }
            if (tmp.length() != nw.getBytes(UTF8).length || !tmp.renameTo(report)) { tmp.delete(); return 4; }
            return usable ? 0 : 3;
        } catch (Throwable t) { return 4; }
    }

    static Outcome run(File dir, Progress p) {
        Outcome o = new Outcome(); List<File> todo = pending(dir); o.total = todo.size(); int i = 0;
        for (File f : todo) {
            if (p != null && p.cancelled()) { o.cancelled = true; break; }
            int r = one(f, dir); i++;
            if (r == 0) o.added++; else if (r == 1) o.already++; else if (r == 2) o.noRaw++; else if (r == 3) o.unusable++; else o.failed++;
            if (p != null) p.step(i, o.total, f.getName());
        }
        return o;
    }

    static String say(Outcome o) {
        if (o.total == 0) return "Every saved reading already has the beat data.";
        StringBuilder b = new StringBuilder((o.cancelled ? "Stopped. " : "Done. ")).append(o.added).append(" of ").append(o.total).append(" readings now carry their beat, QT and gap data.");
        if (o.unusable > 0) b.append(' ').append(o.unusable).append(" were too poor to use and are marked so.");
        if (o.noRaw > 0) b.append(' ').append(o.noRaw).append(" have no raw file on this phone and stay as they were.");
        if (o.failed > 0) b.append(' ').append(o.failed).append(" could not be read and were left alone.");
        return b.append(" Nothing already in a report was changed.").toString();
    }
}
