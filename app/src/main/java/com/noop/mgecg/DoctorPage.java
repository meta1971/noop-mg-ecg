package com.noop.mgecg;

// FILE VERSION 0.151.0 (23 Dec 2026): (HRFIX) the statement knows when HrGuards stopped the reading. (HRHOLD, SAFELINE, QTRULE) the words of SafeWords151 under the heart rate, the rhythm and the QTcF.
// FILE VERSION 0.149.0 (21 Dec 2026): (P) DOCREPORT D1 / D3: under the measurement cells, RHYTHM: TWO SEPARATE CHECKS (the strap's own result with its words, heart rate and code; MG Heart's own beat-timing check; the summary; what each rests on; what was not tested); the footer names the app version and the analysis method tag.
// FILE VERSION 0.150.0 (22 Dec 2026): (T) (agent NORMSECG P3-10) the QTcF line says what has and has not been compared (this strap not against a same-time 12-lead; the method on public 12-lead records). Text only.
// FILE VERSION 0.148.0 (21 Dec 2026): (J) FIX ROUND S1 (REVIEW148C SHOULD-1): the doctor page's rhythm statement checks the early beats as the report does (EcgReport.checkEarly148), so its rhythm word matches the report's; FIX ROUND F5: it passes r.hr for the over-count sentence.
// FILE VERSION 0.117.0 (6 Dec 2026): B3 print fixes (plan117 F7, F8). One 10 s continuous strip (two rows of 5 s: an A4 portrait page holds 7.6 s at 25 mm/s; the most uneven stretch when the
// rhythm is irregular) and the first and last clean 6 s strips; a 1 mV x 200 ms pulse in its own 10 mm zone at the start of every row (never on the trace); the trace pen lifted over gaps and
// clamped at the row edge with a red tick; the time in local time with its zone (PdfLayout.whenLocal); the lead (PdfLayout.leadShort / leadLabel) and "Print at 100 %" on the page; the band
// as measured (PdfLayout.stripBandText, the strap's high-pass undone), the scale line (PdfLayout.scaleLine), the rhythm in plain words (RhythmStatement). section() gains the wear position
// and the statement (7 arguments); the 5-argument form is kept. No number of the analysis changes.
// FILE VERSION 0.109.0 (3 Dec 2026, X7): the QTcF box uses the report's QT gate (EcgReport.qtReliable); a rejected QT reads "not reliable".
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

// FILE VERSION 0.91.0 (25 Nov 2026): the one-page printout for a doctor, built into every report as a hidden section (class "dp") that ReportActivity shows alone when "Doctor page" is pressed.
// Three clean 6 second strips on ECG paper scale (25 mm/s, 10 mm/mV), the heart rate, the timing screen's wording and the QTcF as an experimental number. No QRS width (it is not shown per reading anywhere in the app),
// no strap serial, no name: the Name and Date of birth lines are left blank for the person to fill in by hand.
final class DoctorPage {
    private DoctorPage() { }

    static final int FS = 500, SEC = 6, WIN = SEC * FS;
    /** 0.117.0: the continuous strip: 10 s, drawn as two rows of 5 s one after the other. */
    static final int LONG_S = 10, LONG = LONG_S * FS, ROW_S = 5;
    /** Paper geometry in mm: the pulse zone before each row, the row height (0 mV 20 mm from its top: +2 to -1 mV; beyond that the trace is clamped with a red tick), the white gap between
     *  the two rows of the 10 s strip. 30 mm rows keep the 10 s strip and the two 6 s strips on one A4 portrait page (40 mm rows ran 2 lines onto a second page in a Chromium print). */
    static final double ZONE_MM = PdfLayout.CAL_ZONE_MM, ROW_MM = 30, BASE_MM = 20, GAP_MM = 5;

    /** Print and screen rules for the page. EcgReport.CSS appends this. */
    static final String CSS =
            ".dp{display:none}"
            + "body.doc{background:#fff;color:#111}body.doc main{max-width:none;padding:0;display:block}body.doc main>*{display:none!important}body.doc main>.dp{display:block!important}"
            + ".dp{font-family:'Outfit',-apple-system,Roboto,'Segoe UI',system-ui,sans-serif;color:#111;background:#fff;padding:14px 12px;line-height:1.4}"
            + ".dp h2{font-size:20px;font-weight:600;margin:0}.dp .dpm{font-size:12px;color:#444;margin:2px 0 8px}.dp .dpn{display:flex;gap:18px;margin:8px 0 10px;font-size:13px}.dp .dpn span{flex:1;border-bottom:1px solid #111;padding-bottom:12px}"
            + ".dp .dps{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:6px 14px;margin:6px 0 8px;font-size:13px}.dp .dps div{border-top:1px solid #bbb;padding-top:4px}.dp .dps b{font-size:16px;font-weight:600}"
            + ".dp .dpl{font-size:11px;color:#444;margin:8px 0 2px}.dp svg{display:block;background:#fff}.dp svg.st6{border:1px solid #d99;width:160mm;max-width:100%;height:auto}.dp svg.st10{border:1px solid #d99;width:135mm;max-width:100%;height:auto}"
            + ".dp ul{margin:6px 0 0;padding-left:18px;font-size:11px;color:#333;line-height:1.45}.dp .dpf{font-size:11px;color:#333;margin-top:8px;border-top:1px solid #bbb;padding-top:6px}"
            + "@media print{.dp{padding:0}body.doc .dp svg{break-inside:avoid}body.doc .dp svg.st6{width:160mm;max-width:none;height:30mm}body.doc .dp svg.st10{width:135mm;max-width:none;height:65mm}@page{size:A4;margin:10mm}}";

    /** First samples of up to three non-overlapping, fully clean 6 second windows with at least 4 marked beats and no rail hit or recovery window within 3 s of either end: the first, the middle one and the last. */
    static int[] windows(EcgR16Analyzer.Strip s) {
        List<Integer> ok = clean(s, WIN, 4);
        if (ok.isEmpty()) return new int[0];
        int first = ok.get(0), last = ok.get(ok.size() - 1), mid = first;
        double target = (first + last) / 2.0;
        for (int st : ok) if (Math.abs(st - target) < Math.abs(mid - target)) mid = st;
        List<Integer> pick = new ArrayList<>();
        pick.add(first);
        if (mid >= first + WIN) pick.add(mid);
        if (last >= pick.get(pick.size() - 1) + WIN) pick.add(last);
        int[] out = new int[pick.size()];
        for (int i = 0; i < out.length; i++) out[i] = pick.get(i);
        return out;
    }

    /** Starts (1 s steps) of fully clean windows of win samples (quality 3, no gap, at least minBeats marked beats, no rail hit or recovery window within 3 s of either end). */
    static List<Integer> clean(EcgR16Analyzer.Strip s, int win, int minBeats) {
        List<Integer> ok = new ArrayList<>();
        if (s == null || s.mv == null || s.quality == null || s.mv.length < win) return ok;
        for (int st = 0; st + win <= s.mv.length; st += FS) {
            boolean clean = true;
            for (int i = st; i < st + win; i += 5) if (i >= s.quality.length || Double.isNaN(s.mv[i]) || s.quality[i] != 3) { clean = false; break; }
            if (!clean) continue;
            if (nearFlag(s, st - MARGIN, st + win + MARGIN)) continue;      // not next to a rail hit or recovery window: the baseline there is still settling or lifting
            int nb = 0;
            for (int bi : s.beats) if (bi >= st && bi < st + win) nb++;
            if (nb >= minBeats) ok.add(st);
        }
        return ok;
    }

    static final int MARGIN = 3 * FS;

    private static boolean nearFlag(EcgR16Analyzer.Strip s, int a, int b) {
        if (s.flags == null || s.flags.length == 0) return false;
        for (int i = Math.max(0, a); i < Math.min(s.flags.length, b); i += 5) if (s.flags[i] != 0) return true;
        return false;
    }

    /**
     * 0.117.0: the strips to print: {start of the 10 s strip or -1, start of the first 6 s strip or -1, start of the last 6 s strip or -1}.
     * The 10 s strip: when irregular, the most uneven 10 s with at most 5 % gaps (PdfLayout.stripStart); otherwise the clean 10 s window nearest the middle of the clean ones
     * (as windows(), at least 7 beats), else the cleanest 10 s (PdfLayout.stripStart) when it has at most 5 % gaps. The 6 s strips: the first and the last clean windows that do not overlap it.
     */
    static int[] picks(EcgR16Analyzer.Strip s, boolean irregular) {
        int[] out = { -1, -1, -1 };
        if (s == null || s.mv == null || s.mv.length < WIN) return out;
        int l = -1;
        if (s.mv.length >= LONG) {
            if (irregular) l = PdfLayout.stripStart(s.mv, s.quality, s.beats, FS, LONG_S, true);
            else {
                List<Integer> ok10 = clean(s, LONG, 7);
                if (!ok10.isEmpty()) {
                    double target = (ok10.get(0) + ok10.get(ok10.size() - 1)) / 2.0; l = ok10.get(0);
                    for (int st : ok10) if (Math.abs(st - target) < Math.abs(l - target)) l = st;
                } else l = PdfLayout.stripStart(s.mv, s.quality, s.beats, FS, LONG_S, false);
            }
            if (l >= 0 && nanShare(s.mv, l, LONG) > PdfLayout.MAX_NAN_SHARE) l = -1;
        }
        out[0] = l;
        List<Integer> ok = clean(s, WIN, 4);
        for (int st : ok) if (l < 0 || st + WIN <= l || st >= l + LONG) { out[1] = st; break; }
        for (int k = ok.size() - 1; k >= 0; k--) { int st = ok.get(k); if ((l < 0 || st + WIN <= l || st >= l + LONG) && (out[1] < 0 || st >= out[1] + WIN)) { out[2] = st; break; } }
        return out;
    }

    static double nanShare(double[] mv, int a, int n) {
        int nan = 0, m = 0;
        for (int i = a; i < a + n; i++) { m++; if (i < 0 || i >= mv.length || Double.isNaN(mv[i])) nan++; }
        return m == 0 ? 1 : nan / (double) m;
    }

    /**
     * 0.117.0: rows of ECG paper as one SVG in millimetres: each row starts with a 10 mm zone holding the 1 mV x 200 ms pulse (2.5 mm flat, 10 mm up, 5 mm across, down, 2.5 mm flat),
     * then rowS seconds of trace from sample st (pen lifted at a gap, clamped at the row edge with a short red tick), rows one after the other in time.
     */
    static String strip(EcgR16Analyzer.Strip s, int st, int rowS, int rows, boolean inverted, int id, String cls, String aria) {
        double w = ZONE_MM + rowS * 25.0, h = rows * ROW_MM + (rows - 1) * GAP_MM;
        StringBuilder b = new StringBuilder(16000 * rows);
        b.append("<svg class=\"").append(cls).append("\" viewBox=\"0 0 ").append(fmt(w)).append(' ').append(fmt(h)).append("\" width=\"").append(fmt(w)).append("mm\" height=\"").append(fmt(h))
                .append("mm\" role=\"img\" aria-label=\"").append(aria).append("\">")
                .append("<defs><pattern id=\"dm").append(id).append("\" width=\"1\" height=\"1\" patternUnits=\"userSpaceOnUse\"><path d=\"M1 0H0V1\" fill=\"none\" stroke=\"#f3d3d3\" stroke-width=\"0.12\"/></pattern>")
                .append("<pattern id=\"dM").append(id).append("\" width=\"5\" height=\"5\" patternUnits=\"userSpaceOnUse\"><path d=\"M5 0H0V5\" fill=\"none\" stroke=\"#e39a9a\" stroke-width=\"0.2\"/></pattern></defs>");
        double sign = inverted ? -1.0 : 1.0;
        for (int row = 0; row < rows; row++) {
            double top = row * (ROW_MM + GAP_MM), base = top + BASE_MM, bot = top + ROW_MM;
            b.append("<rect y=\"").append(fmt(top)).append("\" width=\"").append(fmt(w)).append("\" height=\"").append(fmt(ROW_MM)).append("\" fill=\"url(#dm").append(id).append(")\"/>")
                    .append("<rect y=\"").append(fmt(top)).append("\" width=\"").append(fmt(w)).append("\" height=\"").append(fmt(ROW_MM)).append("\" fill=\"url(#dM").append(id).append(")\"/>");
            b.append("<path class=\"cal\" fill=\"none\" stroke=\"#111\" stroke-width=\"0.3\" d=\"M0 ").append(fmt(base)).append("h2.5v-10h5v10h2.5\"/>")
                    .append("<text x=\"5\" y=\"").append(fmt(base - 11)).append("\" font-size=\"2.2\" text-anchor=\"middle\" fill=\"#555\">").append(PdfLayout.PULSE_LABEL).append("</text>");
            int a = st + row * rowS * FS, e = Math.min(s.mv.length, a + rowS * FS);
            StringBuilder pts = new StringBuilder(); StringBuilder ticks = new StringBuilder(); int n = 0;
            for (int k = a; k < e; k += 3) {
                double v = s.mv[k];
                if (Double.isNaN(v)) { if (n > 1) b.append("<polyline class=\"tr\" fill=\"none\" stroke=\"#111\" stroke-width=\"0.28\" stroke-linejoin=\"round\" points=\"").append(pts).append("\"/>"); pts.setLength(0); n = 0; continue; }
                double x = ZONE_MM + (k - a) * 0.05, y = base - sign * v * 10.0;
                if (y < top + 0.3 || y > bot - 0.3) { double ey = y < top + 0.3 ? top + 0.3 : bot - 0.3; ticks.append("<path fill=\"none\" stroke=\"#c0392b\" stroke-width=\"0.3\" d=\"M").append(fmt(x)).append(' ').append(fmt(ey)).append("v").append(y < top + 0.3 ? "1.2" : "-1.2").append("\"/>"); y = ey; }
                pts.append(String.format(Locale.US, "%.2f,%.2f ", x, y)); n++;
            }
            if (n > 1) b.append("<polyline class=\"tr\" fill=\"none\" stroke=\"#111\" stroke-width=\"0.28\" stroke-linejoin=\"round\" points=\"").append(pts).append("\"/>");
            b.append(ticks);
        }
        b.append("</svg>");
        return b.toString();
    }

    /** The 0.91.0 form: one 6 s row (kept for callers and tests; now with its pulse zone). */
    static String strip(EcgR16Analyzer.Strip s, int st, boolean inverted, int id) { return strip(s, st, SEC, 1, inverted, id, "st6", "Six seconds of ECG on paper scale"); }

    private static String fmt(double v) { return v == Math.rint(v) ? String.valueOf((long) v) : String.format(Locale.US, "%.2f", v); }

    static String clock(int sample) {
        int sec = sample / FS;
        return String.format(Locale.US, "%d:%02d", sec / 60, sec % 60);
    }

    /** 0.117.0: the statement's input from the analysis and the strap's verdict (bytes 23, 26, 27) of the stored strip. */
    static RhythmStatement.Input rhythmInput(EcgR16Analyzer.Result r, EcgR16Analyzer.Strip s) {
        RhythmStatement.Input in = new RhythmStatement.Input();
        if (s != null) { in.strapCode = s.strapResult; in.strapMask = s.strapMask; in.strapHr = s.strapHr; }
        if (r != null) {
            EcgReport.checkEarly148(r, s);      // 0.148.0 J: FIX ROUND S1 (REVIEW148C SHOULD-1): the early beats checked as in the report, before the rhythm word
            in.ecgHr148 = r.hr;      // 0.148.0 C: FIX ROUND F5: the over-count sentence uses the log line's heart rate (r.hr)
            HrGuards.into(in, r);      // 0.151.0 HRFIX
            in.appWord = OnePage.plain(EcgReport.rhythmTile(r)[0]); in.grade = EcgReport.grade(r).letter; in.usableS = r.usableSeconds;
            in.totalS = Math.max(r.secondStates.length > 0 ? r.secondStates.length : r.recordsIn, r.usableSeconds); in.intervals = r.intervals; in.appHr = EcgReport.reportHr(r);
        }
        return in;
    }

    /** The hidden page section (0.91.0 form): no wear position known (the wrist), the statement made here. */
    static String section(EcgR16Analyzer.Result r, EcgR16Analyzer.Strip strip, EcgReport.Grade g, boolean usable, long startUnix) {
        return section(r, strip, g, usable, startUnix, null, null);
    }

    /** The hidden page section. Always returns a section: with no clean stretch it says so instead of drawing a strip. position: the wear tag (PdfLayout.leadShort); rs: the report's rhythm statement (null = made here). */
    static String section(EcgR16Analyzer.Result r, EcgR16Analyzer.Strip strip, EcgReport.Grade g, boolean usable, long startUnix, String position, RhythmStatement.Statement rs) {
        if (rs == null) rs = RhythmStatement.of(rhythmInput(r, strip));
        StringBuilder b = new StringBuilder(64000);
        String when = startUnix <= 0 ? "" : PdfLayout.whenLocal(startUnix, TimeZone.getDefault());
        b.append("<section class=\"dp\"><h2>ECG strips</h2><p class=\"dpm\">").append(EcgReport.esc(PdfLayout.leadShort(position))).append(", WHOOP MG, recorded at 500 samples a second")
                .append(when.isEmpty() ? "" : ". " + EcgReport.esc(when)).append(".<br>").append(EcgReport.esc(PdfLayout.PRINT_100)).append(": the 1 mV pulse is then 10 mm tall.</p>");
        b.append("<div class=\"dpn\"><span>Name:</span><span>Date of birth:</span></div>");
        double hr = EcgReport.reportHr(r);
        final double dbt = SafeWords151.doubtHr(r); final String word = OnePage.plain(EcgReport.rhythmTile(r)[0]);      // 0.151.0 HRHOLD
        EcgIntervals.Result q = r.qt;
        boolean qtOk = EcgReport.qtReliable(q) && !Double.isNaN(q.qtcFMs);      // 0.109.0 (X7-3): the report's QT gate
        int secs = r.secondStates.length > 0 ? r.secondStates.length : r.recordsIn;
        // was: b.append("<div class=\"dps\"><div>Heart rate<br><b>").append(usable && !Double.isNaN(hr) ? Math.round(hr) + " bpm" : "not measured").append("</b></div>")      // 0.151.0 HRHOLD (was)
        b.append("<div class=\"dps\"><div>Heart rate<br><b>").append(usable && !Double.isNaN(hr) ? Math.round(hr) + " bpm" : !Double.isNaN(dbt) ? "<span style=\"color:#777;font-weight:400\">about " + Math.round(dbt) + " bpm</span>" : r.hrGuard != null ? "not shown" : "not measured").append("</b>").append(!usable && !Double.isNaN(dbt) ? "<br>" + SafeWords151.HR_DOUBT : "").append("</div>")      // 0.151.0 HRHOLD
                // was: .append("<div>Rhythm, beat timing only<br><b>").append(EcgReport.esc(rs.headline)).append("</b><br>Confidence ").append(EcgReport.esc(rs.confidence)).append("</div>")      // 0.151.0 SAFELINE (was)
                .append("<div>Rhythm, beat timing only<br><b>").append(EcgReport.esc(rs.headline)).append("</b><br>Confidence ").append(EcgReport.esc(rs.confidence)).append(SafeWords151.open(word) || rs.kind == RhythmStatement.NOT_JUDGED ? "<br>" + SafeWords151.NOT_CLEAR : "").append("</div>")      // 0.151.0 SAFELINE
                .append("<div>Reading quality<br><b>").append(g.word).append("</b> (").append(r.usableSeconds).append(" of ").append(Math.max(secs, r.usableSeconds)).append(" s clean)</div>")
                // was: .append("<div>QTcF, Fridericia<br><b>").append(qtOk && usable ? String.format(Locale.US, "%.0f ms", q.qtcFMs) : EcgReport.qtVetoed(q) && usable ? "not reliable" : "not measured").append("</b> experimental</div></div>");      // 0.151.0 QTRULE (was)
                .append("<div>QTcF, Fridericia<br><b>").append(qtOk && usable ? String.format(Locale.US, "%.0f ms", q.qtcFMs) : EcgReport.qtVetoed(q) && usable ? "not reliable" : "not measured").append("</b> experimental").append(qtOk && usable ? "" : "<br>It " + SafeWords151.QT_MISSING).append("</div></div>");      // 0.151.0 QTRULE
        { String[] two = RhythmStatement.twoChecks149(rs.in149 != null ? rs : RhythmStatement.of(rhythmInput(r, strip)));      // 0.149.0 P: P1 (DOCREPORT D1): the two checks, each labelled
          b.append("<p class=\"dpl\"><b>RHYTHM: TWO SEPARATE CHECKS</b><br>").append(EcgReport.esc(two[0])).append(" ").append(EcgReport.esc(RhythmStatement.STRAP_NOTE149)).append("<br>").append(EcgReport.esc(two[1])).append(" ").append(EcgReport.esc(RhythmStatement.APP_NOTE149))      // 0.149.0 P
                  .append("<br>").append(EcgReport.esc(two[2])).append("<br><small>").append(EcgReport.esc(RhythmStatement.NOT_TESTED149)).append("</small></p>"); }      // 0.149.0 P
        int[] pk = usable ? picks(strip, rs.irregular()) : new int[] { -1, -1, -1 };
        if (pk[0] < 0 && pk[1] < 0) {
            b.append("<p class=\"dpl\">No clean stretch of 6 seconds or more was found in this reading, so no strip is shown.</p>");
        } else {
            int n = 0;
            if (pk[0] >= 0) {
                n++;
                b.append("<p class=\"dpl\">Strip ").append(n).append(": ").append(clock(pk[0])).append(" to ").append(clock(pk[0] + LONG)).append(" into the recording, 10 s continuous in two rows of 5 s")
                        .append(rs.irregular() ? ", the most uneven stretch of the reading" : "").append(". 25 mm/s, 10 mm/mV.</p>")
                        .append(strip(strip, pk[0], ROW_S, 2, r.inverted, n, "st10", "Ten seconds of ECG on paper scale, two rows of five seconds"));
            }
            for (int k = 1; k <= 2; k++) {
                if (pk[k] < 0) continue;
                n++;
                b.append("<p class=\"dpl\">Strip ").append(n).append(": ").append(clock(pk[k])).append(" to ").append(clock(pk[k] + WIN)).append(" into the recording. 25 mm/s, 10 mm/mV.</p>")
                        .append(strip(strip, pk[k], SEC, 1, r.inverted, n, "st6", "Six seconds of ECG on paper scale"));
            }
        }
        double fc = EcgIntervals.STRAP_HP_FC_HZ;
        b.append("<ul><li>Time axis is exact. ").append(EcgReport.esc(PdfLayout.scaleLine(ScaleSetting.uv(), ScaleSetting.verified()))).append(", so heights are close but not exact. Each row starts with a 1 mV pulse, 200 ms wide.</li>")
                .append("<li>Filtered ").append(EcgReport.esc(PdfLayout.stripBandText() + PdfLayout.strapPoleText(fc))).append(", which can change the ST segment and T wave; do not read ST from this strip.</li>")
                .append("<li>").append(EcgReport.esc(PdfLayout.leadLabel(position, r.inverted))).append(".</li>")
                // was: .append("<li>The QTcF is a research estimate from an averaged beat. It has not been compared with a 12-lead ECG.</li>")      // 0.150.0 T (was)
                .append("<li>The QTcF is a research estimate from an averaged beat. This strap's QTcF has not been compared with a 12-lead ECG taken at the same time; the method was checked on public 12-lead records.</li>")      // 0.150.0 T: P3-10
                .append("<li>").append(EcgReport.esc(PdfLayout.PRINT_NOTE)).append("</li></ul>");
        b.append("<p class=\"dpf\">Research instrument. Not a medical device and not a diagnosis. One lead from wrist to finger is not a 12-lead ECG and cannot detect or rule out any heart condition. ")
                // was: .append(EcgReport.esc(RhythmStatement.SAFETY_STD)).append("</p></section>");      // 0.149.0 P (was)
                .append(EcgReport.esc(RhythmStatement.SAFETY_STD)).append(" ").append(EcgReport.esc(OnePage.appVersion149())).append(".</p></section>");      // 0.149.0 P: P2 (DOCREPORT D3): the app version and the analysis method tag
        return b.toString();
    }
}
