package com.noop.mgecg;

// FILE VERSION 0.151.1 (23 Dec 2026): (READFIX) the result card says when one long gap made the reading Inconclusive.
// FILE VERSION 0.151.0 (23 Dec 2026): (SAFELINE) the safety words of an ECG reading in one place: 'not an all-clear' under Not judged and Inconclusive, what the app cannot see, the grey heart rate of a noisy reading (HRHOLD), the QT words (QTRULE, QTNOTE).

import java.util.Locale;

/** Words only; no Android and no analysis. Every text here is shown to the person as it stands. */
final class SafeWords151 {
    private SafeWords151() { }

    static final String NOT_CLEAR = "This is not an all-clear.";
    static final String CANNOT_SEE = "This app cannot see every heart problem, for example heart block. If you feel unwell, faint, short of breath or have chest pain, get medical help now, whatever the app says.";
    static final String HR_DOUBT = "may be wrong: the reading was noisy";
    static final String QT_MISSING = "could not be measured. This does not mean it is normal.";
    static final String QT_ADVICE = "Take a 2-minute reading, sitting still. If that fails too, take 3 minutes.";
    static final String QT_NOTE = "Changes under about 30 ms can be measurement noise. An estimate: another method can read 20 to 40 ms different.";
    static final String PDF_GUARD = "Do not use the heart rate, HRV and intervals on these pages: ";
    static final String GREY = "#8B95A5";

    /** A rhythm word that gives no answer: Not judged, Inconclusive (and the 'Irregular' of old reports). No word at all is no answer either, but no word is shown then. */
    static boolean open(String word) {
        String w = word == null ? "" : word.trim().toLowerCase(Locale.UK);
        return w.startsWith("not judged") || w.startsWith("inconclusive") || w.startsWith("irregular");
    }
    /** The line under such a word, "" under any other. */
    static String under(String word) { return open(word) ? NOT_CLEAR : ""; }
    /** The word in a one-line row (lists, bars, the widget): with its safety words when it gives no answer. */
    static String row(String word) { return open(word) ? word.trim() + " (not an all-clear)" : word; }
    /** The strap's own result on the result card: none, unreadable or inconclusive. */
    static String underStrap(int code) { return code == 0 || code == 2 || code == 6 ? NOT_CLEAR : ""; }

    /** The report's html line under a word; "" when none. */
    static String html(String word) { String u = under(word); return u.isEmpty() ? "" : "<p class=\"cap\"><b>" + u + "</b></p>"; }
    /** The same inside a compact tile (EcgReport.withNote). */
    static String tileNote(String word) { String u = under(word); return u.isEmpty() ? "" : note(u); }
    static String note(String text) { return "<div style=\"font-size:12px;line-height:1.3;color:var(--muted);margin-top:4px\">" + text + "</div>"; }

    static String cannotSeeCard() { return "<section class=\"card\"><p class=\"cap\">" + CANNOT_SEE + "</p></section>"; }

    /** HRHOLD: the heart rate of a grade D reading whose rhythm was not judged, to be shown grey with HR_DOUBT; NaN = none (another word or grade, no heart, or a guard hid it). */
    static double doubtHr(EcgR16Analyzer.Result r) {
        if (r == null || r.notHeart != null || r.hrGuard != null || r.intervals < 10 || EcgReport.grade(r).letter != 'D') return Double.NaN;
        return "Not judged".equals(EcgReport.rhythmTile(r)[0]) ? EcgReport.reportHr(r) : Double.NaN;
    }

    /** The stored-reading result on the ECG screen: the analyser's text, or the guard's words alone, with the safety line. */
    static String card(EcgR16Analyzer.Result r) {
        String word = OnePage.plain(EcgReport.rhythmTile(r)[0]);
        if (r.hrGuard != null) {
            StringBuilder b = new StringBuilder("<b>Stored 500 Hz ECG (from the strap's memory)</b><br>");
            b.append(r.afKept151 != null ? "<b><font color='#FF5555'>" + word + "</font></b> <small>(research screen)</small><br>" : "<b><font color='#FFB020'>Rhythm: " + word + "</font></b><br>");
            b.append(r.hrGuard).append("<br><small>Heart rate, HRV and QT are not shown.</small>");
            if (r.afKept151 == null) b.append("<br><b>").append(NOT_CLEAR).append("</b>");
            return b.toString();
        }
        String t = r.toHtml();
        t += MissedBeat1511.card(r, word);      // 0.151.1 READFIX
        double d = doubtHr(r);
        if (!Double.isNaN(d)) t += "<br><font color='" + GREY + "'>Heart rate about " + Math.round(d) + " bpm, " + HR_DOUBT + ".</font>";
        return open(word) ? t + "<br><b>" + NOT_CLEAR + "</b>" : t;
    }
}
