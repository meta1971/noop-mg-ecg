package com.noop.mgecg;

// FILE VERSION 0.151.0 (23 Dec 2026): (HRHOLD) a grade D heart rate is grey and says it may be wrong. (SAFELINE, QTRULE, QTNOTE) the words of SafeWords151.
// FILE VERSION 0.149.0 (21 Dec 2026): (P) DOCREPORT D1 / D3 / D4: the rhythm box prints the two labelled checks (the strap's own result, MG Heart's own beat-timing check) at the normal text size; the footer names the real app version with the analysis method tag (was EcgReport.BUILD alone, 0.117.0); the ST at J + 60 row gives way to 'ST segment: not shown' with why.
// FILE VERSION 0.150.0 (22 Dec 2026): (T) (agent NORMSECG P3-10) the QTcF row names its source (Luo 2004, Vandenberk 2016; was an unsourced '22,000 healthy people'). Text only.
// FILE VERSION 0.148.0 (21 Dec 2026): (J) FIX ROUND S1 (REVIEW148C SHOULD-1): the one-page PDF checks the early beats as the report does (EcgReport.checkEarly148): the same rhythm word, the count less the beats ruled out, and the types in the row.
// FILE VERSION 0.122.0 (7 Dec 2026, B122E): the one-page RMSSD goes through EcgReport.hrvShown (as the report). Nothing else.
// FILE VERSION 0.119.0 (6 Dec 2026): (S2, review N3) the scale words as SCALE_TAG says them: the limits box gives PdfLayout.scaleStanding (the firmware's own constant, measured to about
//   ±5 % on saved test runs, a check with a known voltage still to come; was "which has not yet been verified with a calibrator"), the R row PdfLayout.scaleShort (was "not verified with
//   a calibrator"). Words only.
// FILE VERSION 0.117.0 (6 Dec 2026): B3 print fixes (plan117 F7, F8): the time in local time with its zone (PdfLayout.whenLocal; was UTC); the strip drawn by PdfLayout.drawRow: a 1 mV x 200 ms pulse
// in its own 10 mm zone before the trace (was drawn on the first 0.2 s of the trace), the trace clamped at the row edge with a red tick (was silent), drawn upright when the lead came in inverted;
// the strip caption says the band as measured (0.84 to 35.9 Hz at -3 dB, was "0.67 to 40 Hz"), the strap's high-pass undone and the lead; an irregular reading prints its most uneven 10 s
// (PdfLayout.stripStart), a regular one the same window as before; the rhythm box is the rhythm in plain words (RhythmStatement: headline, confidence, what it rests on); the footer carries the lead,
// "Print at 100 %", PdfLayout.PRINT_NOTE and PdfLayout.scaleLine (SCALE_TAG wording). No number of the analysis changes.
// FILE VERSION 0.110.1 (4 Dec 2026, F1): the noise line is named and compared as in the report (OwnRange.NOISE_NAME / noiseSay: his own usual of his earlier ecg-noise tags), not "usual 14 to 20 uV".
// FILE VERSION 0.109.0 (3 Dec 2026, X7): the QT bar and the QT / QTc rows use the report's QT gate (EcgReport.qtReliable).
// FILE VERSION 0.101.0 (29 Nov 2026): NEW. The one-page reading report (A4 landscape, clinical-printout style): a 10 s strip on 25 mm/s paper, the averaged beat over your own usual beat, a measurement table whose last column says how far each
// number can be trusted, the quality statement, the beat-timing screen, the comparison with your own history and the H10, a limits box and the version line. Drawn on ProPdf.Pen, so the phone (ProPdfAndroid) and the off-phone test (an SVG pen) run the same code.
// Pure Java: no Android types. The strap serial is never printed.

import java.io.File;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;

final class OnePage {
    private OnePage() {}
    private static final int INK = ProPdf.INK, BLUE = ProPdf.BLUE, RED = ProPdf.RED, GREEN = ProPdf.GREEN, GREY = ProPdf.GREY, LIGHT = ProPdf.LIGHT, ORANGE = ProPdf.ORANGE, TEAL = 0x1F9D8F, W = ProPdf.W;
    private static final double MM = ProPdf.MM, M = 32;

    static final class Data {
        // was: String when = "", device = "WHOOP MG, wrist to finger (one lead)", build = EcgReport.BUILD, scale = "";      // 0.149.0 P (was)
        String when = "", device = "WHOOP MG, wrist to finger (one lead)", build = appVersion149().substring("MG Heart ".length()), scale = "";      // 0.149.0 P: P2: the app's version name, the analysis method tag beside it
        boolean scaleVerified;
        int seconds, usableSeconds, early, beatsUsed;
        String earlyHow148;      // 0.148.0 J: FIX ROUND S1 (REVIEW148C SHOULD-1): the row's 'how far to trust it' when the early beats were checked on the trace (null = not checked)
        char grade = 'D'; String gradeWord = "", reliability = "", noiseLine = "", rhythmWord = "", rhythmCaption = "";
        double hr = Double.NaN, rmssd = Double.NaN;
        boolean hrDoubt151;      // 0.151.0 HRHOLD: a grade D heart rate: grey, with SafeWords151.HR_DOUBT
        double[] mv = new double[0]; byte[] quality = new byte[0]; int[] beats = new int[0]; double winStartS;       // strip window actually drawn
        EcgIntervals.Result q; EcgSegments.Result seg;
        double[] todayGrid; OwnBeat.Hist hist; String usualSay = "", qtSay = "";
        H10Validation.Row h10;
        // 0.117.0 (B3)
        String position;                  // the wear tag (or the lead_role note); null = not recorded
        boolean inverted;                 // the analyser read the lead inverted: the strip is drawn upright
        boolean irregularWindow;          // the strip is the most uneven stretch (an irregular rhythm)
        double poleUndoneHz;              // the strap corner the strip undid (EcgIntervals.STRAP_HP_FC_HZ); 0 = as recorded
        RhythmStatement.Statement rhythm;
    }

    // ------------------------------------------------------------------ building the data
    static String plain(String s) { return s == null ? "" : s.replace("&ndash;", "-").replace("&micro;", "µ").replace("&plusmn;", "±").replaceAll("<[^>]+>", "").replace("&middot;", "|").replace("&times;", "x").replace("&amp;", "&"); }

    // 0.149.0 P begin
    /** 0.149.0 (P2, DOCREPORT D3): 'MG Heart <the app's version name> (analysis method <EcgReport.BUILD>)'. EcgReport.BUILD stays the analysis-method tag (Baseline keys on it). */
    static String appVersion149() { return "MG Heart " + BuildConfig.VERSION_NAME + " (analysis method " + EcgReport.BUILD + ")"; }
    // 0.149.0 P end
    static Data from(EcgR16Analyzer.Result res, EcgR16Analyzer.Strip strip, File dir, double nowScale) {
        return from(res, strip, dir, nowScale, position(dir, strip != null ? strip.startUnix : 0));
    }

    /** 0.117.0: the reading's wear position from its notes: the lead_role note of a lead run when there is one ("minus I: right wrist; ..."), else the position tag ("Wrist", "Ankle L"); null = none. */
    static String position(File dir, long startUnix) {
        if (dir == null || startUnix <= 0) return null;
        try {
            Map<String, String> nt = ReadingNotes.forReading(dir, startUnix);
            String role = nt.get("lead_role"), pos = nt.get("pos");
            if (role != null && !role.trim().isEmpty()) return role.trim();
            return pos == null || pos.trim().isEmpty() ? null : pos.trim();
        } catch (Throwable t) { return null; }
    }

    static Data from(EcgR16Analyzer.Result res, EcgR16Analyzer.Strip strip, File dir, double nowScale, String position) {
        Data d = new Data();
        EcgReport.checkEarly148(res, strip);      // 0.148.0 J: FIX ROUND S1 (REVIEW148C SHOULD-1): the early beats checked as in the report, before the rhythm word is made
        d.position = position; d.inverted = res.inverted; d.poleUndoneHz = EcgIntervals.STRAP_HP_FC_HZ; d.device = "WHOOP MG, " + PdfLayout.leadShort(position);
        d.rhythm = RhythmStatement.of(DoctorPage.rhythmInput(res, strip));
        d.hrDoubt151 = EcgReport.grade(res).letter == 'D';      // 0.151.0 HRHOLD
        EcgReport.Grade g = EcgReport.grade(res); d.grade = g.letter; d.gradeWord = g.word; d.reliability = plain(EcgReport.reliabilityLine(g, res));
        d.seconds = res.secondStates.length > 0 ? res.secondStates.length : res.recordsIn; d.usableSeconds = res.usableSeconds; d.early = res.early; d.hr = EcgReport.reportHr(res); d.rmssd = EcgReport.hrvShown(res) ? res.rmssd : Double.NaN;      /* 0.122.0 (B122E): the report's HRV gate */
        d.early = EcgReport.earlyCount148(res); if (res.early148 != null && res.early148.flagged > 0) d.earlyHow148 = "counted by timing, then c" + EcgReport.earlyCaption148(res.early148).substring(1);      // 0.148.0 J: FIX ROUND S1 (REVIEW148C SHOULD-1): the report's count and types
        String[] rt = EcgReport.rhythmTile(res); d.rhythmWord = plain(rt[0]); d.rhythmCaption = plain(rt[1]);
        double nz = EcgReport.noiseQrsBandUv(strip);
        if (!Double.isNaN(nz)) {      // 0.110.1 (F1): the report's name and his own usual of the same quantity (OwnRange), not the fixed "usual 14 to 20 uV"
            OwnRange.Hist oh = OwnRange.load(dir, strip != null && strip.startUnix > 0 ? "ecg_report_" + strip.startUnix + ".html" : "");
            d.noiseLine = OwnRange.NOISE_NAME + ": " + OwnRange.noiseSay(nz, OwnRange.noiseBand(oh), oh.nz.size(), "µV") + ".";
        }
        d.q = res.qt; d.seg = res.qt != null ? res.qt.seg : null; d.beatsUsed = res.qt != null ? res.qt.beatsUsed : 0;
        d.scale = String.format(Locale.UK, "%.5f", nowScale); d.scaleVerified = ScaleSetting.verified();
        if (strip != null) {
            d.mv = strip.mv; d.quality = strip.quality; d.beats = strip.beats;
            if (res.inverted && strip.mv != null) { d.mv = new double[strip.mv.length]; for (int i = 0; i < d.mv.length; i++) d.mv[i] = -strip.mv[i]; }      // 0.117.0: drawn upright, as the Doctor page and the Pro strip
            d.irregularWindow = d.rhythm.irregular();
            d.winStartS = d.irregularWindow ? PdfLayout.stripStart(strip.mv, strip.quality, strip.beats, 500, 10, true) / 500.0 : bestWindow(strip.quality, strip.mv, strip.beats, 500, 10);      // 0.117.0: an irregular rhythm prints its most uneven 10 s
            if (strip.startUnix > 0) d.when = PdfLayout.whenLocal(strip.startUnix, TimeZone.getDefault());      // 0.117.0: local time and zone (ProPdf.whenText was UTC)
        }
        boolean usable = g.letter != 'D';
        String[] own = EcgReport.ownTags(res, usable); OwnBeat.Beat tb = OwnBeat.parse(own[2]); d.todayGrid = tb == null ? null : OwnBeat.toGrid(tb, 1.0);
        long unix = strip != null && strip.startUnix > 0 ? strip.startUnix : Long.MAX_VALUE;
        d.hist = OwnBeat.history(dir, unix, nowScale);
        if (d.hist.usual != null && d.todayGrid != null) d.usualSay = OwnBeat.say(OwnBeat.compare(d.todayGrid, d.hist.usual, d.hist.n));
        else d.usualSay = "Your usual beat needs " + OwnBeat.MIN_BASE + " earlier good readings that carry the beat tag, and fewer were found. Health > Your data > Add beat data to earlier readings fills them in from the raw files.";
        try {
            double qt = Double.parseDouble(own[0]), rr = Double.parseDouble(own[1]); PersonalQt.Fit f = PersonalQt.fit(d.hist.qt, d.hist.rr);
            if (f.enough) { double pred = PersonalQt.qtAt(f, rr); d.qtSay = String.format(Locale.UK, "Your own QT-RR line (%d readings) gives %.0f ms at today's R-R of %.0f ms; today %.0f ms (%+.0f).", f.n, pred, rr, qt, qt - pred); }
            else d.qtSay = PersonalQt.say(f);
        } catch (Exception e) { d.qtSay = ""; }
        if (dir != null && strip != null && strip.startUnix > 0) { for (H10Validation.Row r : H10Validation.readCache(dir)) if (Math.abs(r.unix - strip.startUnix) <= 30 && r.nPaired >= 20) d.h10 = r; }
        return d;
    }

    /** Start (s) of the 10 s stretch with the most quality-3 samples and no gaps; ties go to the earliest. */
    static double bestWindow(byte[] q, double[] mv, int[] beats, int fs, int winS) {
        int n = mv == null ? 0 : mv.length, win = winS * fs; if (n <= win) return 0;
        double best = -1; int bi = 0;
        for (int s0 = 0; s0 + win <= n; s0 += fs) {
            int good = 0, nan = 0; for (int i = s0; i < s0 + win; i += 5) { if (Double.isNaN(mv[i])) nan++; else if (q != null && i < q.length && q[i] == 3) good++; }
            int nb = 0; if (beats != null) for (int b : beats) if (b >= s0 && b < s0 + win) nb++;
            double score = good * 1.0 - nan * 4.0 + Math.min(nb, 14) * 0.5;
            if (score > best + 1e-9) { best = score; bi = s0; }
        }
        return bi / (double) fs;
    }

    // ------------------------------------------------------------------ drawing
    static void render(ProPdf.Pen p, Data d) {
        p.newPage();
        int gc = d.grade == 'A' ? GREEN : d.grade == 'B' ? 0x5B9A3C : d.grade == 'C' ? ORANGE : RED;
        p.rect(0, 0, W, 5, BLUE, -1, 0);
        p.text("ECG reading report", M, 38, 20, INK, true, 0);
        p.text((d.when.length() > 0 ? d.when + "  |  " : "") + d.seconds + " s recorded  |  " + d.device + "  |  500 Hz", M, 54, 8.5, GREY, false, 0);
        p.rect(W - M - 150, 20, 150, 36, gc, -1, 0); p.text("Grade " + d.grade, W - M - 75, 41, 15, 0xFFFFFF, true, 1); p.text(d.gradeWord, W - M - 75, 52, 7.5, 0xFFFFFF, false, 1);
        strip(p, d); beatPanel(p, d); table(p, d); boxes(p, d); limits(p, d); footer(p, d);
    }

    /** 0.117.0: the strip row on the page: pulse zone from the margin, 10 s of trace, 3 mV tall, 0 mV 19 mm below its top. */
    static PdfLayout.Row stripRow() { return PdfLayout.rowAt(M, 84, 10, 3.0, 1.9); }

    // 0.151.0 HRFIX begin
    /** HrGuards stopped this reading: no gaps between beats on the strip and no averaged beat, they would give the hidden rate away. */
    static boolean guarded151(Data d) { return d.rhythm != null && d.rhythm.in149 != null && d.rhythm.in149.guard151 != null; }
    // 0.151.0 HRFIX end
    private static void strip(ProPdf.Pen p, Data d) {
        PdfLayout.Row r = stripRow(); double y = r.y0, secs = 10;
        String cap = "ECG STRIP  |  " + PdfLayout.stripCaption(d.winStartS, d.winStartS + secs, PdfLayout.stripBandText() + PdfLayout.strapPoleText(d.poleUndoneHz), PdfLayout.leadLabel(d.position, d.inverted));
        ProPdf.para(p, cap, M, 66, W - 2 * M, 7, 8.5, GREY, true);
        int a = (int) Math.round(d.winStartS * 500), b = Math.min(d.mv.length, a + 5000);
        if (b - a < 100) { PdfLayout.drawRow(p, r, secs, new double[0], 500, 0, null); PdfLayout.pulseLabel(p, r); p.text("Not enough clean signal for a strip.", r.x0 + 10, y + 40, 10, GREY, false, 0); return; }
        PdfLayout.drawRow(p, r, secs, d.mv, 500, a, null); PdfLayout.pulseLabel(p, r);
        double sx = PdfLayout.ptPerSample(500), sy = PdfLayout.ptPerMv(), base = r.baselineY, top = r.y0 + 1;
        int last = -1;
        for (int pk : d.beats) {
            if (pk < a || pk >= b || Double.isNaN(d.mv[pk])) continue;
            double px = r.x0 + (pk - a) * sx; p.dot(px, Math.min(r.y0 + r.hPt - 2, Math.max(top + 2, base - d.mv[pk] * sy - 5)), 1.5, RED, -1);
            // was: if (last >= 0) p.text(String.valueOf(Math.round((pk - last) * 2.0)), (px + (r.x0 + (last - a) * sx)) / 2, y + 8, 6.3, BLUE, false, 1);      // 0.151.0 HRFIX (was)
            if (last >= 0 && !guarded151(d)) p.text(String.valueOf(Math.round((pk - last) * 2.0)), (px + (r.x0 + (last - a) * sx)) / 2, y + 8, 6.3, BLUE, false, 1);      // 0.151.0 HRFIX
            last = pk;
        }
        double bx = r.x0 + r.wPt + 6; double cx = (bx + W - M) / 2;
        // was: p.text(Double.isNaN(d.hr) ? "-" : String.valueOf(Math.round(d.hr)), cx, y + 34, 24, INK, true, 1); p.text("bpm", cx, y + 46, 8, GREY, false, 1);      // 0.151.0 HRHOLD (was)
        p.text(Double.isNaN(d.hr) ? "-" : String.valueOf(Math.round(d.hr)), cx, y + 34, 24, d.hrDoubt151 ? GREY : INK, true, 1); p.text(d.hrDoubt151 && !Double.isNaN(d.hr) ? "bpm, may be wrong" : "bpm", cx, y + 46, d.hrDoubt151 ? 6.5 : 8, GREY, false, 1);      // 0.151.0 HRHOLD
        p.text(Double.isNaN(d.rmssd) ? "-" : String.valueOf(Math.round(d.rmssd)), cx, y + 68, 14, INK, true, 1); p.text("ms RMSSD", cx, y + 79, 6.8, GREY, false, 1);
        // was: p.text(String.format(Locale.UK, "%.0f-%.0f s of the recording%s; numbers over the trace are the gaps between beats in ms; the pulse at the start is 1 mV for 200 ms.", d.winStartS, d.winStartS + 10,      // 0.151.0 HRFIX (was)
        p.text(String.format(Locale.UK, "%.0f-%.0f s of the recording%s; " + (guarded151(d) ? "the gaps between beats are not shown" : "numbers over the trace are the gaps between beats in ms") + "; the pulse at the start is 1 mV for 200 ms.", d.winStartS, d.winStartS + 10,      // 0.151.0 HRFIX
                d.irregularWindow ? ", the most uneven stretch of the reading" : ""), M, y + r.hPt + 9, 6.5, GREY, false, 0);
    }

    private static int peakAt(double[] a, int from, int to, boolean max) { int k = Math.max(0, from); for (int i = Math.max(0, from); i <= to && i < a.length; i++) if (max ? a[i] > a[k] : a[i] < a[k]) k = i; return k; }

    private static void beatPanel(ProPdf.Pen p, Data d) {
        double x = M, y = 194, w = 372, h = 196;
        p.text("YOUR AVERAGED BEAT  (millivolts against milliseconds from the R peak)", x, y, 7.5, GREY, true, 0);
        // was: if (d.q == null || d.q.avg == null) { p.text("No averaged beat on this reading.", x + 6, y + 30, 9, GREY, false, 0); return; }      // 0.151.0 HRFIX (was)
        if (d.q == null || d.q.avg == null || guarded151(d)) { p.text("No averaged beat on this reading.", x + 6, y + 30, 9, GREY, false, 0); return; }      // 0.151.0 HRFIX
        double[] avg = d.q.avg; int PRE = EcgIntervals.PRE; double step = 1000.0 / EcgIntervals.FS;
        double lo = 1e18, hi = -1e18; for (double v : avg) if (!Double.isNaN(v)) { lo = Math.min(lo, v); hi = Math.max(hi, v); }
        if (d.hist != null && d.hist.usual != null) for (double v : d.hist.usual) if (!Double.isNaN(v)) { lo = Math.min(lo, v); hi = Math.max(hi, v); }
        double ylo = Math.floor((lo / 1000.0 - 0.35) / 0.25) * 0.25, yhi = Math.ceil((hi / 1000.0 + 0.15) / 0.25) * 0.25;
        ProPdf.Ax ax = new ProPdf.Ax(x + 30, y + 8, w - 36, h - 36, -280, 600, ylo, yhi);
        p.rect(ax.x0, ax.y0, ax.w, ax.h, 0xFFFCFC, -1, 0);
        for (double t = -280; t <= 600 + 1e-6; t += 40) { boolean big = Math.abs(t / 200 - Math.rint(t / 200)) < 1e-9; p.line(ax.X(t), ax.y0, ax.X(t), ax.y0 + ax.h, big ? 0.6 : 0.25, big ? ProPdf.PINK2 : ProPdf.PINK1); }
        for (double v = Math.ceil(ylo / 0.1) * 0.1; v <= yhi + 1e-9; v += 0.1) { boolean big = Math.abs(v / 0.5 - Math.rint(v / 0.5)) < 1e-6; p.line(ax.x0, ax.Y(v), ax.x0 + ax.w, ax.Y(v), big ? 0.6 : 0.25, big ? ProPdf.PINK2 : ProPdf.PINK1); }
        p.line(ax.x0, ax.Y(0), ax.x0 + ax.w, ax.Y(0), 0.5, 0xA0AAB5);
        for (double t = -200; t <= 600; t += 200) p.text(String.format(Locale.UK, "%.0f", t), ax.X(t), ax.y0 + ax.h + 9, 6.5, GREY, false, 1);
        for (double v = Math.ceil(ylo / 0.5) * 0.5; v <= yhi + 1e-9; v += 0.5) p.text(String.format(Locale.UK, "%.1f", v), ax.x0 - 3, ax.Y(v) + 2.3, 6.5, GREY, false, 2);
        p.text("ms from the R peak", ax.x0 + ax.w / 2, ax.y0 + ax.h + 19, 6.8, INK, false, 1);
        // your usual beat: middle half as a band, median as a line
        double[] gt = new double[OwnBeat.GN]; for (int i = 0; i < gt.length; i++) gt[i] = OwnBeat.G0 + i * OwnBeat.GSTEP;
        boolean haveUsual = d.hist != null && d.hist.usual != null;
        if (haveUsual && d.hist.q1 != null) {
            double[] bx = new double[2 * gt.length], by = new double[2 * gt.length]; int m = 0; boolean ok = true;
            for (int i = 0; i < gt.length; i++) { if (gt[i] < -280 || Double.isNaN(d.hist.q3[i])) { continue; } bx[m] = ax.X(gt[i]); by[m] = ax.Y(d.hist.q3[i] / 1000.0); m++; }
            int up = m; for (int i = gt.length - 1; i >= 0; i--) { if (gt[i] < -280 || Double.isNaN(d.hist.q1[i])) continue; bx[m] = ax.X(gt[i]); by[m] = ax.Y(d.hist.q1[i] / 1000.0); m++; }
            if (up > 2 && m - up > 2) p.fill(bx, by, m, TEAL, 70);
            double[] lx = new double[gt.length], ly = new double[gt.length]; int k = 0; for (int i = 0; i < gt.length; i++) { if (gt[i] < -280 || Double.isNaN(d.hist.usual[i])) continue; lx[k] = ax.X(gt[i]); ly[k] = ax.Y(d.hist.usual[i] / 1000.0); k++; }
            if (k > 2) p.poly(lx, ly, k, 1.6, TEAL);
        }
        double[] tx = new double[avg.length], ty = new double[avg.length]; int k = 0;
        for (int i = 0; i < avg.length; i++) { double ms = (i - PRE) * step; if (ms < -280 || ms > 600 || Double.isNaN(avg[i])) continue; tx[k] = ax.X(ms); ty[k] = Math.max(ax.y0, Math.min(ax.y0 + ax.h, ax.Y(avg[i] / 1000.0))); k++; }
        if (k > 2) p.poly(tx, ty, k, 1.3, INK);
        // wave letters
        String[] L = { "P", "Q", "R", "S", "T" }; int[][] win = { { PRE - 85, PRE - 40 }, { PRE - 45, PRE - 6 }, { PRE - 10, PRE + 10 }, { PRE + 4, PRE + 30 }, { PRE + 75, PRE + 225 } }; boolean[] mx = { true, false, true, false, true }; double[] dy = { -4, 9, -4, 9, -4 };
        for (int j = 0; j < 5; j++) { int i = peakAt(avg, win[j][0], win[j][1], mx[j]); if (i >= avg.length || Double.isNaN(avg[i])) continue; p.text(L[j], ax.X((i - PRE) * step), ax.Y(avg[i] / 1000.0) + dy[j], 8.5, j == 2 ? RED : j == 4 ? BLUE : j == 0 ? GREEN : INK, true, 1); }
        // QT and PR bars
        double yb = ylo + 0.08 * (yhi - ylo);
        if (EcgReport.qtReliable(d.q)) bar(p, ax, d.q.qrsOnsetMs, d.q.tEndMs, yb, "QT " + Math.round(d.q.qtMs) + " ms", BLUE);
        if (d.seg != null && d.seg.valid && d.seg.prOk) bar(p, ax, d.seg.pOnMs, d.seg.qrsOnMs, ylo + 0.17 * (yhi - ylo), "PR " + Math.round(d.seg.prMs) + " ms", GREEN);
        p.text("black: this reading (" + d.beatsUsed + " beats)" + (haveUsual ? "  |  teal: your usual, median of " + d.hist.n + ", middle half shaded" : "") + "  |  squares: 40 ms and 0.1 mV (enlarged)", x, y + h - 1, 6.3, GREY, false, 0);
    }

    private static void bar(ProPdf.Pen p, ProPdf.Ax ax, double t0, double t1, double yv, String txt, int rgb) {
        if (Double.isNaN(t0) || Double.isNaN(t1) || t1 <= t0) return; double a = ax.X(t0), b = ax.X(t1), yy = ax.Y(yv);
        p.line(a, yy, b, yy, 1, rgb); p.line(a, yy - 3, a, yy + 3, 1, rgb); p.line(b, yy - 3, b, yy + 3, 1, rgb); p.text(txt, (a + b) / 2, yy - 4, 7.5, rgb, true, 1);
    }

    private static String f0(double v) { return Double.isNaN(v) ? "-" : String.format(Locale.UK, "%.0f", v); }
    private static String sg(double v) { return Double.isNaN(v) ? "-" : String.format(Locale.UK, "%+.0f", v); }

    /** The rows of the measurement table: {measure, value, how far to trust it}. Public for the test. */
    static String[][] rows(Data d) {
        java.util.ArrayList<String[]> r = new java.util.ArrayList<String[]>(); EcgIntervals.Result q = d.q; EcgSegments.Result s = d.seg; boolean sv = s != null && s.valid;
        String h10 = d.h10 == null ? "no H10 on this reading; in one earlier 79 s check every beat matched a chest-strap beat within 6 ms (79 of 79)"
                : String.format(Locale.UK, "this reading vs the H10: %d of %d beats found, extra %d, gap error %.1f ms (SD)", d.h10.nPaired, d.h10.nH10Clean, d.h10.extra(), d.h10.rrSdMs);
        // was: r.add(new String[] { "Heart rate", Double.isNaN(d.hr) ? "-" : f0(d.hr) + " bpm", h10 });      // 0.151.0 HRHOLD (was)
        r.add(new String[] { "Heart rate", Double.isNaN(d.hr) ? "-" : f0(d.hr) + " bpm", d.hrDoubt151 && !Double.isNaN(d.hr) ? SafeWords151.HR_DOUBT : h10 });      // 0.151.0 HRHOLD
        r.add(new String[] { "RMSSD (beat-to-beat)", Double.isNaN(d.rmssd) ? "-" : f0(d.rmssd) + " ms", "varies with rest, breathing and time of day; use your own range" });
        // was: r.add(new String[] { "Early beats", String.valueOf(d.early), "counted by the timing and shape screen; not checked" });      // 0.148.0 J (was)
        r.add(new String[] { "Early beats", String.valueOf(d.early), d.earlyHow148 != null ? d.earlyHow148 : "counted by the timing and shape screen; not checked" });      // 0.148.0 J: FIX ROUND S1 (REVIEW148C SHOULD-1): the types when checked
        // was: r.add(new String[] { "PR interval", sv && s.prOk ? f0(s.prMs) + " ±" + f0(s.prHwMs) + " ms" : "not reliable", "typical error 10 ms vs annotated ECGs; about 1 in 4 is off by over 20 ms" });      // 0.155.0 SEGFIX (was)
        r.add(new String[] { "PR interval", sv && s.prOk ? f0(s.prMs) + " ±" + f0(s.prHwMs) + " ms" : "not reliable", sv && s.prOk && LeadEstimate.leadIFrom(d.position, CopyB.C) ? "wrist + ankle: about " + Math.round(LeadEstimate.pr(s.prMs)) + " ms (estimate); typical error 10 ms, 1 in 4 off by over 20 ms" : "typical error 10 ms vs annotated ECGs; about 1 in 4 is off by over 20 ms" });      // 0.155.0 SEGFIX
        // was: r.add(new String[] { "QRS duration", sv && s.qrsOk ? f0(s.qrsMs) + " ±" + f0(s.qrsHwMs) + " ms" : "not reliable", "checked vs 104 annotated ECGs: typical error 8 ms" });      // 0.155.0 SEGFIX (was)
        r.add(new String[] { "QRS duration", sv && s.qrsOk ? f0(s.qrsMs) + " ±" + f0(s.qrsHwMs) + " ms" : "not reliable", sv && s.qrsOk && LeadEstimate.leadIFrom(d.position, CopyB.C) ? "wrist + ankle: about " + Math.round(LeadEstimate.qrs(s.qrsMs)) + " ms (estimate); typical error 8 ms" : "checked vs 104 annotated ECGs: typical error 8 ms" });      // 0.155.0 SEGFIX
        boolean qok = EcgReport.qtReliable(q);      // 0.109.0 (X7-3): the report's QT gate (status OK and accepted by the averaged-beat table)
        // was: r.add(new String[] { "QT interval", qok ? f0(q.qtMs) + " ±" + f0(q.halfWidthMs()) + " ms" : "not reliable", "checked vs 104 annotated ECGs: typical error 12 ms; ± is the spread of 300 resamples" });      // 0.149.0 Q (was)
        // was: r.add(new String[] { "QT interval", qok ? f0(q.qtMs) + " ±" + f0(q.halfWidthMs()) + " ms" : "not reliable", "checked vs 104 annotated ECGs: median error about 11 ms, about 1 in 10 readings more than 50 ms off; ± is the spread of 300 resamples" });      // 0.149.0 Q: text only (coordinator's Q3 sweep): the QT gap depends on how the T end is measured; a median error, not a typical one (ECGDELIN C / G)      // 0.151.0 QTRULE (was)
        r.add(new String[] { "QT interval", qok ? f0(q.qtMs) + " ±" + f0(q.halfWidthMs()) + " ms" : "not reliable", qok ? "checked vs 104 annotated ECGs: median error about 11 ms, about 1 in 10 readings more than 50 ms off; ± is the spread of 300 resamples" : SafeWords151.QT_MISSING + " " + SafeWords151.QT_ADVICE });      // 0.149.0 Q: text only (coordinator's Q3 sweep): the QT gap depends on how the T end is measured; a median error, not a typical one (ECGDELIN C / G)      // 0.151.0 QTRULE
        // was: r.add(new String[] { "QTc Fridericia", qok ? f0(q.qtcFMs) + " ms" : "-", "best across heart rates (22,000 healthy people); 51 healthy adults here: median 400, middle half 390 to 412" });      // 0.150.0 T (was)
        r.add(new String[] { "QTc Fridericia", qok ? f0(q.qtcFMs) + " ms" : "-", "Fridericia corrects for heart rate better than Bazett (Luo 2004, 10,303 normal ECGs; Vandenberk 2016); 51 healthy adults here: median 400, middle half 390 to 412" });      // 0.150.0 T: P3-10
        r.add(new String[] { "R wave height", sv ? String.format(Locale.UK, "%.2f mV", s.rUv / 1000.0) : "-", d.scaleVerified ? "not checked; depends on the lead and on contact" : "not checked; also rests on the strap's own scale (" + d.scale + " µV/count, " + PdfLayout.scaleShort(false) + ")" });      // 0.119.0 (S2)
        r.add(new String[] { "T wave", sv && !Double.isNaN(s.tAmpUv) ? sg(s.tAmpUv) + " µV" : "-", "height not checked; peak time: typical error 8 ms" });
        // was: r.add(new String[] { "ST at J + 60 ms", sv ? sg(s.st60Uv) + " µV" : "-", "measurement only; in one person it varied with an SD of about 16 µV" });      // 0.149.0 P (was)
        r.add(new String[] { "ST segment", "not shown", "One wrist lead, filtered from 0.84 Hz, cannot be used to judge ST. A heart attack or poor blood supply to the heart cannot be seen on this page." });      // 0.149.0 P: P3 (DOCREPORT D4): no ST number on the page
        return r.toArray(new String[0][]);
    }

    private static void table(ProPdf.Pen p, Data d) {
        double x = 416, w = 394, c1 = x + 98, c2 = x + 174, y = 194;
        p.text("MEASUREMENTS AND HOW FAR TO TRUST EACH", x, y, 7.5, GREY, true, 0);
        y += 5; p.rect(x, y, w, 13, LIGHT, -1, 0); p.text("Measure", x + 3, y + 9.5, 7.2, INK, true, 0); p.text("This reading", c1 + 3, y + 9.5, 7.2, INK, true, 0); p.text("Check", c2 + 3, y + 9.5, 7.2, INK, true, 0); y += 13;
        for (String[] r : rows(d)) {
            double y2 = ProPdf.para(p, r[2], c2 + 3, y + 8.5, x + w - c2 - 6, 6.3, 7.4, GREY, false);
            double rowH = Math.max(13.5, y2 - y - 1.9);
            p.text(r[0], x + 3, y + 9.5, 7.6, INK, false, 0); p.text(r[1], c1 + 3, y + 9.5, 8.2, INK, true, 0);
            y += rowH; p.line(x, y, x + w, y, 0.3, 0xD5DCE4);
        }
    }

    private static void boxes(ProPdf.Pen p, Data d) {
        double y = 398, h = 98, gap = 9, bw = (W - 2 * M - 2 * gap) / 3.0;
        box(p, M, y, bw, h, "READING QUALITY");
        double yy = ProPdf.para(p, d.reliability, M + 6, y + 22, bw - 12, 7.2, 8.6, INK, false);
        yy = ProPdf.para(p, d.usableSeconds + " of " + d.seconds + " seconds were clean enough to measure.", M + 6, yy + 1, bw - 12, 7.2, 8.6, INK, false);
        if (d.noiseLine.length() > 0) ProPdf.para(p, d.noiseLine, M + 6, yy + 1, bw - 12, 7.2, 8.6, GREY, false);
        double x2 = M + bw + gap; box(p, x2, y, bw, h, "RHYTHM IN PLAIN WORDS (beat timing only)");      // 0.117.0: RhythmStatement (was the timing screen's word and caption)
        if (d.rhythm != null) {
            String c = d.rhythm.colour(); int col = c.equals("red") ? RED : c.equals("green") ? GREEN : c.equals("amber") ? ORANGE : INK;
            double yr = ProPdf.para(p, d.rhythm.headline, x2 + 6, y + 24, bw - 12, 9.5, 11, col, true);
            yr = ProPdf.para(p, "Confidence " + d.rhythm.confidence + (d.rhythm.confidenceWhy.isEmpty() ? "" : " (" + d.rhythm.confidenceWhy + ")") + ".", x2 + 6, yr + 0.5, bw - 12, 6.8, 8.1, INK, false);
            // was: ProPdf.para(p, d.rhythm.sources, x2 + 6, yr + 1, bw - 12, 6.6, 7.9, GREY, false);      // 0.149.0 P (was)
            // was: { String[] two = RhythmStatement.twoChecks149(d.rhythm); yr = ProPdf.para(p, two[0], x2 + 6, yr + 1, bw - 12, 6.8, 8.1, INK, false); ProPdf.para(p, two[1], x2 + 6, yr + 0.5, bw - 12, 6.8, 8.1, INK, false); }      // 0.149.0 P: P1 (DOCREPORT D1): the two checks, each labelled, at the normal text size      // 0.151.0 SAFELINE (was)
            if (SafeWords151.open(d.rhythmWord) || d.rhythm.kind == RhythmStatement.NOT_JUDGED) yr = ProPdf.para(p, SafeWords151.NOT_CLEAR, x2 + 6, yr + 0.5, bw - 12, 6.8, 8.1, INK, true); { String[] two = RhythmStatement.twoChecks149(d.rhythm); yr = ProPdf.para(p, two[0], x2 + 6, yr + 1, bw - 12, 6.8, 8.1, INK, false); yr = ProPdf.para(p, two[1], x2 + 6, yr + 0.5, bw - 12, 6.8, 8.1, INK, false); if (d.rhythm.in149 != null && d.rhythm.in149.guard151 != null) ProPdf.para(p, d.rhythm.in149.guard151, x2 + 6, yr + 0.5, bw - 12, 6.8, 8.1, INK, false); }      // 0.149.0 P: P1 (DOCREPORT D1): the two checks, each labelled, at the normal text size      // 0.151.0 SAFELINE
        } else {
            p.text(d.rhythmWord, x2 + 6, y + 24, 11, INK, true, 0);
            ProPdf.para(p, d.rhythmCaption, x2 + 6, y + 36, bw - 12, 6.8, 8.1, INK, false);
        }
        double x3 = x2 + bw + gap; box(p, x3, y, bw, h, d.h10 != null ? "AGAINST YOUR HISTORY AND THE H10" : "AGAINST YOUR OWN HISTORY");
        String us = d.usualSay; int cut = us.indexOf(" A different electrode"); if (cut > 0) us = us.substring(0, cut);
        double y3 = ProPdf.para(p, us, x3 + 6, y + 22, bw - 12, 6.8, 8.1, INK, false);
        // was: if (d.qtSay.length() > 0) y3 = ProPdf.para(p, d.qtSay, x3 + 6, y3 + 1.5, bw - 12, 6.8, 8.1, INK, false);      // 0.151.0 QTNOTE (was)
        if (d.qtSay.length() > 0) y3 = ProPdf.para(p, d.qtSay + (d.qtSay.startsWith("Your own QT-RR line (") ? " " + SafeWords151.QT_NOTE : ""), x3 + 6, y3 + 1.5, bw - 12, 6.8, 8.1, INK, false);      // 0.151.0 QTNOTE
        if (d.h10 != null) ProPdf.para(p, String.format(Locale.UK, "H10 worn at the same time: %d of %d beats found, %d extra; clock offset %.1f s.", d.h10.nPaired, d.h10.nH10Clean, d.h10.extra(), d.h10.offsetS), x3 + 6, y3 + 1.5, bw - 12, 6.8, 8.1, INK, false);
    }

    private static void box(ProPdf.Pen p, double x, double y, double w, double h, String title) {
        p.rect(x, y, w, h, 0xFFFFFF, 0xC9D2DC, 0.7); p.rect(x, y, w, 13, LIGHT, -1, 0); p.text(title, x + 6, y + 9.3, 7, GREY, true, 0);
    }

    private static void limits(ProPdf.Pen p, Data d) {
        double y = 504, h = 54;
        p.rect(M, y, W - 2 * M, h, 0xFFF8EC, 0xE0B070, 0.8); p.text("LIMITS OF THIS PAGE", M + 7, y + 10, 7.2, 0x9A5B00, true, 0);
        String t = "One lead from the wrist or finger is not a 12-lead ECG. It can show beat timing and the shape of one averaged beat, but it cannot show a heart attack, most rhythm problems that keep a steady beat (such as atrial flutter), or conduction and "
                + "axis findings. Intervals are measured by software and were checked against annotated databases, not read by a clinician. Absolute voltages rest on the strap's own scale, "
                + PdfLayout.scaleStanding(scaleOf(d), d.scaleVerified) + "." + " The averaged beat is the middle of many beats; one odd beat does not show in it. "      // 0.119.0 (S2)
                + "Research use only: this is not a diagnosis and not a medical device. If you have chest pain, fainting, a racing or irregular heartbeat or breathlessness, get medical help; a normal page does not rule anything out.";
        ProPdf.para(p, t, M + 7, y + 20, W - 2 * M - 14, 6.8, 8.1, INK, false);
    }

    /** 0.119.0 (S2): the scale the page was made with (Data.scale, "%.5f"), NaN when it does not parse. */
    private static double scaleOf(Data d) { try { return Double.parseDouble(d.scale); } catch (Exception e) { return Double.NaN; } }

    private static void footer(ProPdf.Pen p, Data d) {      // 0.117.0: the lead and the print size on the page; the scale in ScaleSetting's words
        p.text(PdfLayout.leadShort(d.position) + "  |  " + PdfLayout.PRINT_NOTE, M, 570, 6.5, INK, false, 0);
        double sc; try { sc = Double.parseDouble(d.scale); } catch (Exception e) { sc = Double.NaN; }
        p.text("MG Heart " + d.build + "  |  " + (Double.isNaN(sc) ? "scale " + d.scale + " µV per count" : PdfLayout.scaleLine(sc, d.scaleVerified)) + "  |  " + PdfLayout.PRINT_100 + "  |  one page, made on the phone from the raw record  |  strap serial not printed", M, 582, 6.5, GREY, false, 0);
    }
}
