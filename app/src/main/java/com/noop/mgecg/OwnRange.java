package com.noop.mgecg;

import java.io.File;
import java.io.FileInputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// FILE VERSION 0.147.0 (19 Dec 2026): (FINAL BAT, main session, 20 Dec) Hist.load also leaves out (and counts in labOut) a report whose reading carries the note 'bat_design' (ECG design battery session), reading the notes once.
// FILE VERSION 0.147.0 (19 Dec 2026): (M1) the history path (Hist.load: the PDF page and the report's older card) leaves out the readings LabMark leaves out (lab / rig blocks, subject D, earlier owners, test signal from ecg-hrv / ecg-hrvn), counts them (Hist.labOut) and says so under the card, so the PDF's usual range matches the report card's.
// FILE VERSION 0.117.0 (6 Dec 2026): (B1) the report's usual-range card and the noise line under the grade come from Baseline (cardFor, noiseSay(now, Baseline.Band, unit)): the middle 80 %
// (10th to 90th percentile) of COMPARABLE earlier readings (same strap copy, lead, posture, grade A or B, not in a sensor-chip fault, same method; the same time of day when that holds 8;
// 30 days, else 90; newest 60), the middle half drawn darker, readings left out for the sensor chip counted. The 0.110.1 Hist path (load, band, card, noiseBand, noiseSay) stays for OnePage.
// FILE VERSION 0.116.0 (6 Dec 2026): the R wave usual keeps only earlier readings measured in the same band as this one (meta ecg-rm: 'wide' = the 0.116.0 0.5-150 Hz beat,
// '40Hz' = the 40 Hz table beat; a report without the tag is 40Hz), so old 40 Hz R values are never mixed with the new wide R (Hist.rvm, keepR; EcgReport calls it).
// FILE VERSION 0.110.1 (4 Dec 2026, F1): one name and one usual for the noise between beats (EcgReport.noiseQrsBandUv, tag ecg-noise): NOISE_NAME, noiseBand() and noiseSay() serve the
// line under the grade (EcgReport.noiseLine), the PDF (OnePage) and this card alike, so the report no longer prints a fixed "usual 14 to 20 uV" beside his own usual. card() takes a loaded Hist.
// FILE VERSION 0.94.0 (26 Nov 2026): noise (8 to 25 Hz, uV) and R wave (mV) join heart rate, HRV and QT: new reports carry the meta tags ecg-noise and ecg-r, the card shows a bar for each from 8 earlier readings that carry them, and qtSplit() gives the ECG card on the phone the QT of a reading and of the ones before it from the stored ECG history.
// FILE VERSION 0.91.0 (25 Nov 2026): "your numbers against your usual". The range is built only from the person's own earlier readings (grade A or B), never from a population table.
// Pure: no Android classes. HR and HRV come from the meta tags of the saved reports (ecg-hr, ecg-hrv, ecg-grade), QT from ReadingRules' stored list.
final class OwnRange {
    private OwnRange() { }

    static final int MIN = ReadingRules.BAND_MIN, MAX = ReadingRules.BAND_MAX, FILES = 120;
    /** 1.2816 = the point that leaves 10% of a bell-shaped spread on each side, so the band holds the middle 80% of readings. */
    static final double Z = 1.2816;

    /** A metric's own range: n readings behind it, median, robust spread, band edges. */
    static final class Band {
        int n; double med, sd, lo, hi;
        List<Double> pts = new ArrayList<>();
    }

    /**
     * Band from earlier values, oldest first. {@code logScale}: the band is made on ln(values) (HRV is skewed). {@code floor}: smallest spread allowed,
     * the resolution of the stored number (the values are whole numbers, so a run of identical readings must not give a zero-width band).
     * Null with fewer than MIN values.
     */
    static Band band(List<Double> vals, boolean logScale, double floor) {
        List<Double> v = new ArrayList<>();
        if (vals != null) for (Double d : vals) if (d != null && !Double.isNaN(d) && d > 0) v.add(logScale ? Math.log(d) : d);
        double[] bd = ReadingRules.band(v);
        if (bd == null) return null;
        Band b = new Band();
        b.n = (int) bd[0];
        double sd = Math.max(bd[2], logScale ? Math.log1p(floor / Math.max(1.0, Math.exp(bd[1]))) : floor);
        b.sd = sd;
        double lo = bd[1] - Z * sd, hi = bd[1] + Z * sd;
        b.med = logScale ? Math.exp(bd[1]) : bd[1];
        b.lo = logScale ? Math.exp(lo) : lo;
        b.hi = logScale ? Math.exp(hi) : hi;
        List<Double> last = new ArrayList<>(v.subList(Math.max(0, v.size() - MAX), v.size()));
        for (double d : last) b.pts.add(logScale ? Math.exp(d) : d);
        return b;
    }

    // ------------------------------------------------------------------ history from the saved reports

    /** HR (bpm) and HRV (ms) of earlier grade A/B readings, oldest first, from the report files in {@code dir}; {@code excludeName} (this reading's own file) is skipped. */
    static final class Hist { List<Double> hr = new ArrayList<>(), hrv = new ArrayList<>(), nz = new ArrayList<>(), rv = new ArrayList<>(); int files;
        // was: List<String> rvm = new ArrayList<>(); }      // 0.116.0: the R method (ecg-rm) of each rv value, same order      // 0.147.0 M1 (was)
        List<String> rvm = new ArrayList<>(); int labOut; }      // 0.147.0 M1: rvm = the R method (ecg-rm) of each rv value (0.116.0); labOut = earlier readings LabMark leaves out

    /** 0.116.0 (audit item 3, N6): keep only the R values measured with {@code method} (EcgIntervals.R_METHOD_WIDE / R_METHOD_40); null or "-" keeps none of them
     *  (no R row then). A report without ecg-rm (before 0.116.0) wrote the 40 Hz table R. Pure. */
    static void keepR(Hist h, String method) {
        if (h == null) return;
        List<Double> v = new ArrayList<>(); List<String> m = new ArrayList<>();
        for (int i = 0; i < h.rv.size(); i++) {
            String rm = i < h.rvm.size() ? h.rvm.get(i) : EcgIntervals.R_METHOD_40;
            if (method != null && method.equals(rm)) { v.add(h.rv.get(i)); m.add(rm); }
        }
        h.rv = v; h.rvm = m;
    }

    static Hist load(File dir, String excludeName) {
        Hist h = new Hist();
        if (dir == null) return h;
        File[] all = dir.listFiles();
        if (all == null) return h;
        List<File> fs = new ArrayList<>();
        for (File f : all) {
            String n = f.getName();
            if (n.startsWith("ecg_report_") && n.endsWith(".html") && !n.equals(excludeName)) fs.add(f);
        }
        Collections.sort(fs, (a, b) -> Long.compare(unix(a.getName()), unix(b.getName())));
        Map<Long, Map<String, String>> notes147 = ReadingNotes.all(dir); Long[] nk147 = notes147.keySet().toArray(new Long[0]);      // 0.147.0 FINALBAT: the reading notes (bat_design) of the reports below, read once
        for (File f : fs.subList(Math.max(0, fs.size() - FILES), fs.size())) {
            String head = head(f, 16000);
            if (head == null || fragment(head)) continue;
            String gr = meta(head, "ecg-grade");
            if (gr == null || !(gr.equals("A") || gr.equals("B"))) continue;
            { Double hv147 = num(meta(head, "ecg-hrv")), hn147 = num(meta(head, "ecg-hrvn")); if (!LabMark.why(BaselineStore.appCopy(), unix(f.getName()), hv147 == null ? Double.NaN : hv147, hn147 == null ? Double.NaN : hn147).isEmpty() || !LabMark.whyNotes(BaselineStore.notesNear(notes147, nk147, unix(f.getName()))).isEmpty()) { h.labOut++; continue; } }      // 0.147.0 M1: the one exclusion rule (lab / rig blocks, subject D, earlier owners, test signal) as on the report card (FIX-B NEEDS)
            h.files++;
            Double hr = num(meta(head, "ecg-hr")), hrv = num(meta(head, "ecg-hrv"));
            if (hr != null) h.hr.add(hr);
            if (hrv != null) h.hrv.add(hrv);
            Double nz = num(meta(head, "ecg-noise")), rr = num(meta(head, "ecg-r"));      // 0.94.0: only readings made with 0.94.0 or later carry them
            if (nz != null) h.nz.add(nz);
            if (rr != null) { String rm = meta(head, "ecg-rm"); h.rv.add(rr / 1000.0); h.rvm.add(rm == null || rm.equals("-") ? EcgIntervals.R_METHOD_40 : rm); }      // 0.116.0: with its R method
        }
        return h;
    }

    private static long unix(String n) {
        try { return Long.parseLong(n.substring("ecg_report_".length(), n.length() - ".html".length())); } catch (Exception e) { return 0L; }
    }

    private static Double num(String s) {
        if (s == null) return null;
        try { double d = Double.parseDouble(s.trim()); return d > 0 ? d : null; } catch (Exception e) { return null; }
    }

    static String meta(String head, String name) {
        Matcher m = Pattern.compile("<meta name=\"" + Pattern.quote(name) + "\" content=\"([^\"]*)\"").matcher(head);
        return m.find() ? m.group(1) : null;
    }

    /** The late tail of a reading ("0 of 3 seconds") is not a reading. Same rule as HealthModel.fragmentSeconds. */
    static boolean fragment(String head) {
        Matcher m = Pattern.compile("(\\d+) of (\\d+) seconds").matcher(head);
        if (!m.find()) return false;
        try { return Integer.parseInt(m.group(2)) < 20; } catch (Exception e) { return false; }
    }

    private static String head(File f, int max) {
        try {
            FileInputStream in = new FileInputStream(f);
            try {
                byte[] b = new byte[max];
                int n = in.read(b);
                return n <= 0 ? null : new String(b, 0, n, "UTF-8");
            } finally { in.close(); }
        } catch (Exception e) { return null; }
    }

    // ------------------------------------------------------------------ 0.110.1 (F1): the noise between beats, one name and one usual

    /** The name of EcgReport.noiseQrsBandUv (meta tag ecg-noise) everywhere the report shows it. */
    static final String NOISE_NAME = "Noise between beats, 8 to 25 Hz";

    /** His usual of that same quantity: the ecg-noise tags of his earlier grade A / B reports, the band of the card below; null with fewer than MIN of them. */
    static Band noiseBand(Hist h) { return h == null ? null : band(h.nz, false, 0.5); }

    /** "20 uV, above your usual 5 to 9 uV (median 7, from 40 earlier readings)", or without a usual "20 uV (your usual shows after 8 earlier readings of grade A or B; so far 3)". */
    static String noiseSay(double now, Band b, int have, String unit) {
        String v = String.format(Locale.US, "%.0f", now) + " " + unit;
        if (b == null) return v + " (your usual shows after " + MIN + " earlier readings of grade A or B; so far " + have + ")";
        return v + ", " + where(now, b, unit, 0) + String.format(Locale.US, " (median %.0f, from %d earlier readings)", b.med, b.n);
    }

    // ------------------------------------------------------------------ the card

    private static final int H = 58, L = 6, R = 6;

    /** One range bar: grey dots = earlier readings, tinted band = the usual range, tick = median, big dot = this reading. */
    static String bar(String label, String unit, double now, Band b, int decimals) {
        double lo = Math.min(now, Math.min(b.lo, minOf(b.pts))), hi = Math.max(now, Math.max(b.hi, maxOf(b.pts)));
        double pad = Math.max((hi - lo) * 0.08, 0.5);
        lo -= pad; hi += pad;
        final int w = EcgReport.W;
        double px = w - L - R;
        StringBuilder s = new StringBuilder(EcgReport.svgOpen(H, label + ": this reading against your usual range"));
        double yBand = 36;
        s.append("<line x1=\"").append(L).append("\" y1=\"").append(EcgReport.f(yBand)).append("\" x2=\"").append(w - R).append("\" y2=\"").append(EcgReport.f(yBand)).append("\" class=\"gl\"/>");
        double x1 = L + (b.lo - lo) / (hi - lo) * px, x2 = L + (b.hi - lo) / (hi - lo) * px;
        s.append("<rect x=\"").append(EcgReport.f(x1)).append("\" y=\"").append(EcgReport.f(yBand - 9)).append("\" width=\"").append(EcgReport.f(Math.max(2, x2 - x1))).append("\" height=\"18\" rx=\"9\" style=\"fill:var(--blue);fill-opacity:.22\"/>");
        for (double p : b.pts) s.append("<circle cx=\"").append(EcgReport.f(L + (p - lo) / (hi - lo) * px)).append("\" cy=\"").append(EcgReport.f(yBand)).append("\" r=\"2.2\" style=\"fill:var(--grey)\"/>");
        double xm = L + (b.med - lo) / (hi - lo) * px;
        s.append("<line x1=\"").append(EcgReport.f(xm)).append("\" y1=\"").append(EcgReport.f(yBand - 12)).append("\" x2=\"").append(EcgReport.f(xm)).append("\" y2=\"").append(EcgReport.f(yBand + 12)).append("\" style=\"stroke:var(--blue);stroke-width:2\"/>");
        double xn = L + (now - lo) / (hi - lo) * px;
        boolean inside = now >= b.lo && now <= b.hi;
        s.append("<circle cx=\"").append(EcgReport.f(xn)).append("\" cy=\"").append(EcgReport.f(yBand)).append("\" r=\"7\" style=\"fill:").append(inside ? "var(--teal)" : "var(--violet)").append(";stroke:var(--bg);stroke-width:2\"/>");
        String fmt = "%." + decimals + "f";
        String t = String.format(Locale.US, fmt, now);
        s.append(EcgReport.text(Math.max(14, Math.min(w - 14, xn)), 14, t, "wave", "middle"));
        s.append(EcgReport.text(Math.max(L, x1), 56, String.format(Locale.US, fmt, b.lo), "axis", "middle"));
        s.append(EcgReport.text(Math.min(w - R, x2), 56, String.format(Locale.US, fmt, b.hi), "axis", "middle"));
        s.append("</svg>");
        return s.toString();
    }

    private static double minOf(List<Double> v) { double m = Double.POSITIVE_INFINITY; for (double d : v) if (d < m) m = d; return m; }
    private static double maxOf(List<Double> v) { double m = Double.NEGATIVE_INFINITY; for (double d : v) if (d > m) m = d; return m; }

    private static String where(double now, Band b, String unit, int decimals) {
        String fmt = "%." + decimals + "f";
        if (now < b.lo) return String.format(Locale.US, "below your usual " + fmt + " to " + fmt + " " + unit, b.lo, b.hi);
        if (now > b.hi) return String.format(Locale.US, "above your usual " + fmt + " to " + fmt + " " + unit, b.lo, b.hi);
        return String.format(Locale.US, "inside your usual " + fmt + " to " + fmt + " " + unit, b.lo, b.hi);
    }

    /**
     * The card for the report. NaN = this reading has no value for that metric. {@code pastQt}: QT of earlier readings (oldest first) or null when never loaded.
     * Never invents a range: with fewer than MIN earlier readings of a metric it says how many there are.
     */
    static String card(double hrNow, double hrvNow, double qtNow, File dir, String excludeName, List<Double> pastQt) { return card(hrNow, hrvNow, qtNow, Double.NaN, Double.NaN, dir, excludeName, pastQt); }

    /** 0.94.0: with noise (uV, 8 to 25 Hz) and R wave (mV) of this reading; NaN = none. */
    static String card(double hrNow, double hrvNow, double qtNow, double nzNow, double rNow, File dir, String excludeName, List<Double> pastQt) {
        return card(hrNow, hrvNow, qtNow, nzNow, rNow, load(dir, excludeName), pastQt);
    }

    /** 0.110.1 (F1): with the history already loaded (EcgReport loads it once for the noise line and this card). */
    static String card(double hrNow, double hrvNow, double qtNow, double nzNow, double rNow, Hist h, List<Double> pastQt) {
        if (h == null) h = new Hist();
        Band bh = band(h.hr, false, 1.0), bv = band(h.hrv, true, 1.0), bq = band(trimOwn(pastQt, qtNow), false, 1.0), bn = noiseBand(h), br = band(h.rv, false, 0.02);
        StringBuilder s = new StringBuilder("<section class=\"card\"><div class=\"k\">Your numbers vs your usual</div>");
        boolean any = false;
        StringBuilder rows = new StringBuilder();
        if (bn != null && !Double.isNaN(nzNow)) { any = true; rows.append(item(NOISE_NAME, "&micro;V", nzNow, bn, 0)); }
        if (bh != null && !Double.isNaN(hrNow)) { any = true; rows.append(item("Heart rate", "bpm", hrNow, bh, 0)); }
        if (bv != null && !Double.isNaN(hrvNow)) { any = true; rows.append(item("HRV (RMSSD)", "ms", hrvNow, bv, 0)); }
        if (bq != null && !Double.isNaN(qtNow)) { any = true; rows.append(item("QT", "ms", qtNow, bq, 0)); }
        if (br != null && !Double.isNaN(rNow)) { any = true; rows.append(item("R wave", "mV", rNow, br, 2)); }
        if (any) {
            s.append("<p class=\"hint\">Built only from your own earlier readings of grade A or B: the shaded band holds the middle 80% of them. Grey dots are those readings.</p>").append(rows);
            if ((bn != null && !Double.isNaN(nzNow)) || (br != null && !Double.isNaN(rNow)))
                s.append("<p class=\"cap\">R wave and noise are in &micro;V as the scale setting read them when each reading was made; the bars assume the scale did not change between these readings (the Trends screen re-bases for a change of scale).</p>");
            if ((bn == null && !Double.isNaN(nzNow)) || (br == null && !Double.isNaN(rNow)))
                s.append("<p class=\"cap\">Noise and R wave bars appear after ").append(MIN).append(" readings made with this version. So far: ").append(h.nz.size()).append(" for noise, ").append(h.rv.size()).append(" for R wave.</p>");
            s.append("<p class=\"cap\">Outside the band is not a warning. It only says this reading differs from your usual ones, and a single reading varies with posture, breathing and time of day.</p>");
        } else {
            s.append("<p class=\"cap\">Your usual range appears after ").append(MIN).append(" readings of grade A or B. So far: ")
                    .append(h.hr.size()).append(" for heart rate, ").append(h.hrv.size()).append(" for HRV, ").append(bq == null ? (pastQt == null ? 0 : pastQt.size()) : bq.n)
                    .append(" for QT, ").append(h.nz.size()).append(" for noise, ").append(h.rv.size()).append(" for R wave. No average of other people is used in its place.</p>");
        }
        if (h.labOut > 0) s.append("<p class=\"cap\">").append(h.labOut).append(h.labOut == 1 ? " earlier reading is" : " earlier readings are").append(" left out: lab, rig or test-signal readings, or readings that were not yours.</p>");      // 0.147.0 M1
        return s.append("</section>").toString();
    }

    private static String item(String label, String unit, double now, Band b, int dec) {
        return "<h3>" + label + "</h3>" + bar(label, unit, now, b, dec)
                + "<p class=\"cap\" style=\"margin-top:2px\">" + String.format(Locale.US, "%." + dec + "f", now) + " " + unit + " is " + where(now, b, unit, dec)
                + String.format(Locale.US, " (median %." + dec + "f, from %d readings).", b.med, b.n) + "</p>";
    }

    /** 0.94.0: the stored QT (ms, as recorded) of one reading and of the readings before it, oldest first. {@code starts}/{@code qts}: the stored ECG history (start unix second and qtMs of each entry, any order, qtMs 0 or NaN = none). */
    static final class QtSplit { double now = Double.NaN; List<Double> before = new ArrayList<>(); }

    static QtSplit qtSplit(long startUnix, long[] starts, double[] qts) {
        QtSplit o = new QtSplit();
        if (starts == null || qts == null || startUnix <= 0) return o;
        int m = Math.min(starts.length, qts.length);
        List<long[]> idx = new ArrayList<>();
        for (int i = 0; i < m; i++) if (qts[i] > 0 && !Double.isNaN(qts[i]) && !Double.isInfinite(qts[i])) idx.add(new long[] { starts[i], i });
        Collections.sort(idx, (x, y) -> Long.compare(x[0], y[0]));
        for (long[] e : idx) {
            if (e[0] == startUnix) o.now = qts[(int) e[1]];
            else if (e[0] < startUnix) o.before.add(qts[(int) e[1]]);
        }
        return o;
    }

    /** The stored QT list may already hold this reading (a report written again): drop a last value equal to this reading's QT. */
    static List<Double> trimOwn(List<Double> past, double qtNow) {
        if (past == null) return null;
        List<Double> c = new ArrayList<>(past);
        if (!c.isEmpty() && !Double.isNaN(qtNow) && Math.abs(c.get(c.size() - 1) - qtNow) < 0.05) c.remove(c.size() - 1);
        return c;
    }

    // ------------------------------------------------------------------ 0.117.0 (B1): on Baseline's usual

    /** "inside your usual 5 to 9 µV" from a Baseline band (p10 to p90). */
    static String whereB(double now, Baseline.Band b, double scale, String unit, int dec) {
        String fmt = "%." + dec + "f", r = String.format(Locale.UK, fmt + " to " + fmt + " ", b.p10 * scale, b.p90 * scale) + unit;
        return (now < b.p10 * scale ? "below your usual " : now > b.p90 * scale ? "above your usual " : "inside your usual ") + r;
    }

    /** Which readings a Baseline band came from: ", evening readings in 30 days". */
    static String fromWords(Baseline.Band b) {
        String when = !Double.isNaN(b.perHour) ? "moved to this hour of the day" : b.bucket == 0 ? "morning readings" : b.bucket == 1 ? "afternoon readings" : b.bucket == 2 ? "evening readings" : "";
        return (when.isEmpty() ? "" : ", " + when) + " in " + (int) Math.round(b.windowDays) + " days";
    }

    /** The noise line under the grade on Baseline's usual: "15 µV, above your usual 5 to 9 µV (median 7, from 14 comparable readings in 30 days)". */
    static String noiseSay(double now, Baseline.Band b, String unit) {
        String v = String.format(Locale.UK, "%.0f", now) + " " + unit;
        if (b == null || !b.enough) return v + " (your usual shows after " + MIN + " comparable earlier readings; so far " + (b == null ? 0 : b.n) + ")";
        return v + ", " + whereB(now, b, 1.0, unit, 0) + String.format(Locale.UK, " (median %.0f, from %d comparable readings", b.med, b.n) + fromWords(b) + ")";
    }

    /** One range bar on a Baseline band: grey dots = the comparable readings, light band = p10 to p90, darker band = p25 to p75, tick = median, big dot = this reading. */
    static String barB(String label, double now, Baseline.Band b, double scale, int decimals) {
        List<Double> pts = new ArrayList<>(); for (double v : b.val) pts.add(v * scale);
        double p10 = b.p10 * scale, p25 = b.p25 * scale, p75 = b.p75 * scale, p90 = b.p90 * scale, med = b.med * scale;
        double lo = Math.min(now, Math.min(p10, pts.isEmpty() ? p10 : minOf(pts))), hi = Math.max(now, Math.max(p90, pts.isEmpty() ? p90 : maxOf(pts)));
        double pad = Math.max((hi - lo) * 0.08, decimals > 0 ? 0.02 : 0.5);
        lo -= pad; hi += pad;
        final int w = EcgReport.W; double px = w - L - R, yBand = 36;
        StringBuilder s = new StringBuilder(EcgReport.svgOpen(H, label + ": this reading against your usual range"));
        s.append("<line x1=\"").append(L).append("\" y1=\"").append(EcgReport.f(yBand)).append("\" x2=\"").append(w - R).append("\" y2=\"").append(EcgReport.f(yBand)).append("\" class=\"gl\"/>");
        double x1 = L + (p10 - lo) / (hi - lo) * px, x2 = L + (p90 - lo) / (hi - lo) * px, c1 = L + (p25 - lo) / (hi - lo) * px, c2 = L + (p75 - lo) / (hi - lo) * px;
        s.append("<rect x=\"").append(EcgReport.f(x1)).append("\" y=\"").append(EcgReport.f(yBand - 9)).append("\" width=\"").append(EcgReport.f(Math.max(2, x2 - x1))).append("\" height=\"18\" rx=\"9\" style=\"fill:var(--blue);fill-opacity:.16\"/>");
        s.append("<rect x=\"").append(EcgReport.f(c1)).append("\" y=\"").append(EcgReport.f(yBand - 9)).append("\" width=\"").append(EcgReport.f(Math.max(2, c2 - c1))).append("\" height=\"18\" rx=\"9\" style=\"fill:var(--blue);fill-opacity:.30\"/>");
        for (double p : pts) s.append("<circle cx=\"").append(EcgReport.f(L + (p - lo) / (hi - lo) * px)).append("\" cy=\"").append(EcgReport.f(yBand)).append("\" r=\"2.2\" style=\"fill:var(--grey)\"/>");
        double xm = L + (med - lo) / (hi - lo) * px;
        s.append("<line x1=\"").append(EcgReport.f(xm)).append("\" y1=\"").append(EcgReport.f(yBand - 12)).append("\" x2=\"").append(EcgReport.f(xm)).append("\" y2=\"").append(EcgReport.f(yBand + 12)).append("\" style=\"stroke:var(--blue);stroke-width:2\"/>");
        double xn = L + (now - lo) / (hi - lo) * px; boolean inside = now >= p10 && now <= p90;
        s.append("<circle cx=\"").append(EcgReport.f(xn)).append("\" cy=\"").append(EcgReport.f(yBand)).append("\" r=\"7\" style=\"fill:").append(inside ? "var(--teal)" : "var(--violet)").append(";stroke:var(--bg);stroke-width:2\"/>");
        String fmt = "%." + decimals + "f";
        s.append(EcgReport.text(Math.max(14, Math.min(w - 14, xn)), 14, String.format(Locale.UK, fmt, now), "wave", "middle"));
        s.append(EcgReport.text(Math.max(L, x1), 56, String.format(Locale.UK, fmt, p10), "axis", "middle"));
        s.append(EcgReport.text(Math.min(w - R, x2), 56, String.format(Locale.UK, fmt, p90), "axis", "middle"));
        return s.append("</svg>").toString();
    }

    private static String itemB(String label, String unit, double now, Baseline.Band b, double scale, int dec) {
        return "<h3>" + label + "</h3>" + barB(label, now, b, scale, dec)
                + "<p class=\"cap\" style=\"margin-top:2px\">" + String.format(Locale.UK, "%." + dec + "f", now) + " " + unit + " is " + whereB(now, b, scale, unit, dec)
                + String.format(Locale.UK, " (median %." + dec + "f, from %d comparable readings", b.med * scale, b.n) + fromWords(b) + ").</p>";
    }

    /** The comparable-readings note under the card: how many earlier readings were left out because the strap's sensor chip was not taking its settings (0 = none). */
    static int afeOut(Map<String, Baseline.Band> bands) {
        int n = 0; if (bands != null) for (Baseline.Band b : bands.values()) if (b != null) n = Math.max(n, b.outAfe); return n;
    }

    /**
     * 0.117.0 (B1): the card for the report on Baseline's usual. bands: Baseline.band of this reading for "hr", "hrv", "qt", "noise", "r" (any may be missing). NaN = no value this reading.
     * Never invents a range: with fewer than 8 comparable earlier readings it says how many there are.
     */
    static String cardFor(double hrNow, double hrvNow, double qtNow, double nzNow, double rMvNow, Map<String, Baseline.Band> bands) {
        if (bands == null) bands = new java.util.HashMap<>();
        Baseline.Band bh = bands.get("hr"), bv = bands.get("hrv"), bq = bands.get("qt"), bn = bands.get("noise"), br = bands.get("r");
        StringBuilder s = new StringBuilder("<section class=\"card\"><div class=\"k\">Your numbers vs your usual</div>");
        StringBuilder rows = new StringBuilder(); boolean any = false;
        if (ok(bn, nzNow)) { any = true; rows.append(itemB(NOISE_NAME, "&micro;V", nzNow, bn, 1.0, 0)); }
        if (ok(bh, hrNow)) { any = true; rows.append(itemB("Heart rate", "bpm", hrNow, bh, 1.0, 0)); }
        if (ok(bv, hrvNow)) { any = true; rows.append(itemB("HRV (RMSSD)", "ms", hrvNow, bv, 1.0, 0)); }
        if (ok(bq, qtNow)) { any = true; rows.append(itemB("QT", "ms", qtNow, bq, 1.0, 0)); }
        if (ok(br, rMvNow)) { any = true; rows.append(itemB("R wave", "mV", rMvNow, br, 0.001, 2)); }
        int afe = afeOut(bands);
        if (any) {
            s.append("<p class=\"hint\">Built only from your own comparable earlier readings (the same strap, lead and posture, grade A or B, measured the same way, and the same time of day once that has ").append(MIN)
             .append("): the light band holds the middle 80 % of them, the darker band the middle half. Grey dots are those readings.</p>").append(rows);
            StringBuilder few = new StringBuilder();
            few(few, "noise", bn, nzNow); few(few, "heart rate", bh, hrNow); few(few, "HRV", bv, hrvNow); few(few, "QT", bq, qtNow); few(few, "R wave", br, rMvNow);
            if (few.length() > 0) s.append("<p class=\"cap\">Not yet compared (each needs ").append(MIN).append(" comparable earlier readings): ").append(few).append(".</p>");
            if (ok(bn, nzNow) || ok(br, rMvNow)) s.append("<p class=\"cap\">R wave and noise of earlier readings are re-based to the scale in use now (").append(ScaleSetting.SCALE_TAG).append(").</p>");
            s.append("<p class=\"cap\">Outside the band is not a warning. It only says this reading differs from your usual ones, and a single reading varies with posture, breathing and time of day.</p>");
        } else {
            s.append("<p class=\"cap\">Your usual range appears after ").append(MIN).append(" comparable earlier readings of grade A or B (the same strap, lead and posture). So far: ")
             .append(n(bh)).append(" for heart rate, ").append(n(bv)).append(" for HRV, ").append(n(bq)).append(" for QT, ").append(n(bn)).append(" for noise, ").append(n(br))
             .append(" for R wave. No average of other people is used in its place.</p>");
        }
        if (afe > 0) s.append("<p class=\"cap\">").append(afe).append(afe == 1 ? " earlier reading is" : " earlier readings are").append(" left out: the strap's sensor chip was not taking its settings.</p>");
        return s.append("</section>").toString();
    }

    private static boolean ok(Baseline.Band b, double now) { return b != null && b.enough && !Double.isNaN(now); }
    private static int n(Baseline.Band b) { return b == null ? 0 : b.n; }
    private static void few(StringBuilder s, String name, Baseline.Band b, double now) {
        if (b == null || b.enough || Double.isNaN(now)) return;
        if (s.length() > 0) s.append(", "); s.append(name).append(' ').append(b.n).append(b.newMethod ? " (measured a new way)" : "");
    }

    static String describe(Band b) { return b == null ? "null" : Arrays.toString(new double[] { b.n, b.med, b.sd, b.lo, b.hi }); }
}
