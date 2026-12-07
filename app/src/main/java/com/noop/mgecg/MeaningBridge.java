package com.noop.mgecg;

// FILE VERSION 0.122.0 (7 Dec 2026, B122E): the summary's RMSSD goes through EcgReport.hrvShown (regular rhythm, not the AF regime, 30 NN pairs over 30 s; was !inconclusive).
// FILE VERSION 0.117.0 (6 Dec 2026, U1): NEW. The glue between the analyser's result and the meaning layer, so the screens need one call each.
// FILE VERSION 0.117.0 (6 Dec 2026): (B1) your usual is Baseline's (comparable earlier readings: same strap copy, lead, posture, grade A or B, not in a sensor-chip fault, same method,
//   same time of day when that holds 8): target() makes this reading a Baseline.Reading from the very tags the report writes (so the report and the store read it the same way),
//   usual() gives ReadingSummary one Own per number (band, Baseline.judge call, the 2 newest comparable earlier values for the "2 of your last 3" rule). metaTags() adds ecg-sum1
//   (the first heart sentence, escaped); latest(head) gives a list screen the colour and that sentence back; the card's legend says what each colour now means.
//   No Android calls; nothing is sent anywhere.
// FILE VERSION 0.117.0 (6 Dec 2026): (review) heart rate gets its 2 newest comparable earlier values too (it confirms like QRS and QTc); the legend names heart rate, QRS and QTc for red and PR as amber at most.

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;

final class MeaningBridge {
    private MeaningBridge() {}

    /** The reading as the report shows it. {@code noiseUv}: EcgReport.noiseQrsBandUv(strip) (NaN = none). {@code female}: from the "healthspan" preference "male" (Rockport). */
    static ReadingSummary.Reading fromResult(EcgR16Analyzer.Result r, EcgReport.Grade g, double noiseUv, boolean female) {
        ReadingSummary.Reading x = new ReadingSummary.Reading();
        if (r == null || g == null) return x;
        x.female = female;
        x.grade = g.letter; x.cleanPct = (int) Math.round(g.fraction * 100);
        String[] rt = EcgReport.rhythmTile(r);
        x.rhythm = ReadingSummary.rhythmOf(rt == null ? null : rt[0]);
        x.rhythmBeats = r.rhythm != null ? r.rhythm.intervals : -1;
        x.early = r.early;
        x.hr = EcgReport.reportHr(r);
        x.rmssd = EcgReport.hrvShown(r) ? r.rmssd : Double.NaN;      // 0.122.0 (B122E): the report's HRV gate (regular rhythm, 30 NN pairs over 30 s)
        x.noiseUv = noiseUv;
        EcgIntervals.Result q = r.qt;
        if (q != null && q.avg != null && EcgReport.finite(q.rAmpUv)) x.rMv = Math.abs(q.rAmpUv) / 1000.0;      // the figure of the average-beat card and the ecg-r tag
        EcgSegments.Result s = q == null ? null : q.seg;
        if (s != null && s.valid) {
            if (s.prOk) x.prMs = s.prMs;
            if (s.qrsOk) x.qrsMs = s.qrsMs;
        }
        if (EcgReport.qtReliable(q)) x.qtcMs = q.qtcFMs;      // the QT card's corrected value, the one the tile, the doctor page and the Trends QTc line use
        else if (EcgReport.qtVetoed(q)) x.intervalsWhy = "the averaged beat was not steady enough: " + EcgReport.qtVetoWhyText(s).replace("+/-", "±").replace(" (it needs", ", it needs").replace(" or less)", " or less").replace("x)", "x");
        return x;
    }

    /**
     * This reading as Baseline sees it, from the same tag values the report writes in its head (meta: grade, hr, hrv, noise, r, rm, qt, qtm, rr, ver, uv; text: qrs, qtc, pr, beats)
     * and the reading's notes and posture tag, so a reading judged now and the same reading read back from the store (BaselineStore) are one reading. Own uncertainties: QT / QTc from
     * the beat count (Baseline.fromStored), PR, QRS and QTc at least the reading's own 95 % half-width. Never null.
     */
    static Baseline.Reading target(EcgR16Analyzer.Result r, ReadingSummary.Reading x, long ts, TimeZone tz, Map<String, String> notes, String posture, String appCopy,
                                   Map<String, String> meta) {
        Map<String, String> n = new HashMap<String, String>(notes == null ? new HashMap<String, String>() : notes);
        if (posture != null && !posture.isEmpty()) n.put("tag", posture);
        Map<String, Double> text = new HashMap<String, Double>();
        put(text, "qrs", x.qrsMs); put(text, "qtc", x.qtcMs); put(text, "pr", x.prMs);
        EcgIntervals.Result q = r == null ? null : r.qt;
        if (q != null && q.beatsUsed > 0) text.put("beats", (double) q.beatsUsed);
        Baseline.Reading t = Baseline.fromStored(ts, tz, n, meta, text, appCopy, -1.0);      // -1: the numbers stay at the scale of the reading (the scale in use now)
        EcgSegments.Result s = q == null ? null : q.seg;
        if (s != null && s.valid) {
            if (!Double.isNaN(x.prMs) && EcgReport.finite(s.prHwMs)) t.putU(Baseline.PR, Math.max(Baseline.PR.uAbs, s.prHwMs));
            if (!Double.isNaN(x.qrsMs) && EcgReport.finite(s.qrsHwMs)) t.putU(Baseline.QRS, Math.max(Baseline.QRS.uAbs, s.qrsHwMs));
            if (!Double.isNaN(x.qtcMs) && EcgReport.finite(s.qtcFHwMs)) t.putU(Baseline.QTC, Math.max(t.unc(Baseline.QTC), s.qtcFHwMs));
        }
        return t;
    }

    private static void put(Map<String, Double> m, String k, double v) { if (!Double.isNaN(v) && !Double.isInfinite(v)) m.put(k, v); }

    /** Your usual of each summary number against the earlier readings (any order; this reading itself and later ones are skipped by Baseline). */
    static ReadingSummary.Usual usual(List<Baseline.Reading> hist, Baseline.Reading t) {
        ReadingSummary.Usual u = new ReadingSummary.Usual();
        Baseline.Options o = new Baseline.Options(); o.trends = false;
        u.hr = own(hist, t, Baseline.HR, o, 1.0, true); u.rmssd = own(hist, t, Baseline.HRV, o, 1.0, false); u.noise = own(hist, t, Baseline.NOISE, o, 1.0, false);
        u.r = own(hist, t, Baseline.R, o, 0.001, false);
        u.pr = own(hist, t, Baseline.PR, o, 1.0, true); u.qrs = own(hist, t, Baseline.QRS, o, 1.0, true); u.qtc = own(hist, t, Baseline.QTC, o, 1.0, true);
        return u;
    }

    static ReadingSummary.Own own(List<Baseline.Reading> hist, Baseline.Reading t, Baseline.Metric m, Baseline.Options o, double scale, boolean withRecent) {
        Baseline.Band b = Baseline.band(hist, t, m, o);
        ReadingSummary.Own w = ReadingSummary.Own.of(b, Baseline.judge(b, t), scale);
        w.need = o.minN;
        if (withRecent) {
            List<Baseline.Reading> rec = Baseline.recent(hist, t, m, o, 2);
            w.recent = new double[rec.size()];
            for (int i = 0; i < rec.size(); i++) w.recent[i] = Baseline.recentValue(rec.get(i), t, m, o) * scale;
        }
        return w;
    }

    /** Head tags for the store and the list screens, "-" when not measured: ecg-pr, ecg-qrs, ecg-qtc (ms), ecg-sum (the card colour), ecg-sum1 (the first heart sentence, escaped). */
    static String metaTags(ReadingSummary.Reading x, ReadingSummary.Result s) {
        return tag("ecg-pr", x == null ? Double.NaN : x.prMs) + tag("ecg-qrs", x == null ? Double.NaN : x.qrsMs) + tag("ecg-qtc", x == null ? Double.NaN : x.qtcMs)
                + "<meta name=\"ecg-sum\" content=\"" + (s == null ? "-" : ReadingSummary.COLOUR[s.colour]) + "\">"
                + "<meta name=\"ecg-sum1\" content=\"" + (s == null ? "" : EcgReport.esc(s.firstHeart())) + "\">";
    }

    private static String tag(String name, double v) {
        return "<meta name=\"" + name + "\" content=\"" + (Double.isNaN(v) ? "-" : String.format(Locale.US, "%.0f", v)) + "\">";
    }

    /** From a report head: {"green" | "amber" | "red" | "grey" | "-", the first heart sentence unescaped or ""}. "-" for a report without the 0.117.0 tags. Pure. */
    static String[] latest(String head) {
        String c = head == null ? null : OwnRange.meta(head, "ecg-sum"), t = head == null ? null : OwnRange.meta(head, "ecg-sum1");
        if (c == null || !(c.equals("green") || c.equals("amber") || c.equals("red") || c.equals("grey"))) c = "-";
        return new String[] { c, t == null ? "" : unesc(t) };
    }

    static String unesc(String s) { return s.replace("&quot;", "\"").replace("&lt;", "<").replace("&gt;", ">").replace("&amp;", "&"); }

    static final String[] CSS_COLOUR = { "var(--grey)", "var(--green)", "var(--amber)", "var(--red)" };

    /** The legend under the card (0.117.0 texts). */
    static final String LEGEND = "Green: inside your usual, or within this strap's error of it. Amber: a clear change from your usual, or one reading outside the usual adult range (take it again). "
            + "Red: heart rate, QRS or QTc outside the usual adult range on 2 of your last 3 comparable readings, or beat timing like atrial fibrillation. PR is amber at most: on a wrist lead "
            + "the start of the P wave is hard to place. Grey: not judged. Your usual is the middle 80 % of your comparable "
            + "earlier readings (same strap, lead, posture and time of day). Adult ranges are those of a 12-lead ECG; this is one lead from wrist to finger.";

    /** The report card: the sentences, then the numbers as tap-to-open folds with their meaning. */
    static String cardHtml(ReadingSummary.Result s, boolean female) {
        if (s == null || s.sentences.isEmpty()) return "";
        StringBuilder b = new StringBuilder("<section class=\"card\"><div class=\"row2\"><div class=\"k\">What your numbers mean</div><span class=\"pill\">Not a diagnosis</span></div>");
        b.append("<p class=\"lead\">");
        for (int i = 0; i < s.sentences.size(); i++) b.append(i > 0 ? " " : "").append(EcgReport.esc(s.sentences.get(i)));
        b.append("</p>");
        for (ReadingSummary.Line l : s.lines) {
            if (l.text == null || l.text.isEmpty()) continue;
            MetricMeaning m = MetricMeaning.QTC.equals(l.id) ? MetricMeaning.qtcFor(female) : MetricMeaning.get(l.id);
            String head = Double.isNaN(l.value) ? m.label : m.label + " " + m.fmt(l.value);
            b.append("<details class=\"why\"><summary><span style=\"color:").append(CSS_COLOUR[l.colour]).append("\">&#9679;</span> ").append(EcgReport.esc(head)).append("</summary><div class=\"wb\">");
            for (String[] row : m.rows(l.text)) b.append("<p><b>").append(EcgReport.esc(row[0])).append("</b><br>").append(EcgReport.esc(row[1])).append("</p>");
            b.append("</div></details>");
        }
        b.append("<p class=\"cap\">").append(EcgReport.esc(LEGEND)).append("</p></section>");
        return b.toString();
    }
}
