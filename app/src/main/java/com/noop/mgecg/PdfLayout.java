package com.noop.mgecg;

// FILE VERSION 0.119.0 (6 Dec 2026): (S2, review N3) one wording of where the microvolt scale stands, for every printed page: scaleStanding (long) and scaleShort (a table cell) say what
//   SCALE_TAG says: the strap firmware's own constant 1,000,000 / (2^17 x 120) = 0.06358 µV per count (FIRMWARE_UV), measured to about ±5 % on saved test runs, a check with a known
//   voltage still to come (OnePage said 'not yet verified with a calibrator', ProPdf 'the design value, not checked with a calibrator' and 'scale unverified'). Words only.
// FILE VERSION 0.117.0 (6 Dec 2026): B3 on U3's class: leadShort (the lead in a few words for every page), PRINT_100 (the short print line for every page), the strip band now includes the
// 0.05 Hz pole StrapPole leaves in place of the strap's own (sine-measured 0.836 to 35.94 Hz on the 0.116.0 chain: printed "0.84 to 35.9 Hz"), strapPoleText (undone or not), pulseLabel ("1 mV", drawn beside the pulse, never on the trace).
// FILE VERSION 0.117.0 (6 Dec 2026, U3): NEW, pure Java (no Android). ECG paper geometry for the printed pages (OnePage, ProPdf, the Doctor page): millimetres <-> points at 25 mm/s and 10 mm/mV,
// the 1 mm / 5 mm grid, a 1 mV x 200 ms calibration pulse in its own lead-in zone (never on top of the trace), strip pagination of a continuous stretch (30 s) on A4 or Letter, the strip window
// (the cleanest stretch, or for an AF-like / irregular reading the stretch around the most uneven beats), the -3 dB band of the zero-phase strip filter as it should be printed,
// the local date and time with its zone, the lead name and the print-at-100 % note. drawRow() draws one row through ProPdf.Pen, so the phone and the off-phone test run the same code.
// Research use only; nothing here reads or writes a file or a setting.

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

final class PdfLayout {
    private PdfLayout() {}

    // ------------------------------------------------------------------ units
    static final double PT_PER_MM = 72.0 / 25.4;
    static final double MM_PER_S = 25.0, MM_PER_MV = 10.0;
    static final double MINOR_MM = 1.0, MAJOR_MM = 5.0;
    static final double MINOR_W = 0.25, MAJOR_W = 0.6;               // stroke widths in points (as ProPdf.paper)
    static final int MINOR_RGB = 0xFADADA, MAJOR_RGB = 0xF0A8A8, TRACE_RGB = 0x111111, CLIP_RGB = 0xC0392B;
    /** Calibration pulse: 1 mV for 200 ms = 10 mm tall, 5 mm wide, with 2.5 mm of flat line before and after it: a 10 mm zone, so the trace starts on a 5 mm line of the same paper. */
    static final double CAL_MV = 1.0, CAL_S = 0.2, CAL_FLAT_MM = 2.5;
    static final double CAL_ZONE_MM = CAL_FLAT_MM + CAL_S * MM_PER_S + CAL_FLAT_MM;      // 10 mm left of every row
    static final String PRINT_NOTE = "Print at actual size (100 %, not 'fit to page'): the 1 mV pulse is then 10 mm tall and one large square is 0.2 s and 0.5 mV.";
    /** 0.117.0 (B3): the short line every printed page carries. */
    static final String PRINT_100 = "Print at 100 % (actual size, not 'fit to page')";
    static final String PULSE_LABEL = "1 mV";

    static double mm(double mm) { return mm * PT_PER_MM; }
    static double toMm(double pt) { return pt / PT_PER_MM; }
    /** Points per sample along the time axis at 25 mm/s. */
    static double ptPerSample(int fs) { return MM_PER_S * PT_PER_MM / fs; }
    static double ptPerSecond() { return MM_PER_S * PT_PER_MM; }
    static double ptPerMv() { return MM_PER_MV * PT_PER_MM; }

    // ------------------------------------------------------------------ paper sizes
    enum Paper {
        A4_PORTRAIT(210.0, 297.0), A4_LANDSCAPE(297.0, 210.0), LETTER_PORTRAIT(215.9, 279.4), LETTER_LANDSCAPE(279.4, 215.9);
        final double wMm, hMm;
        Paper(double w, double h) { wMm = w; hMm = h; }
        double wPt() { return mm(wMm); }
        double hPt() { return mm(hMm); }
        /** The whole-point page size PdfDocument.PageInfo.Builder takes (A4 landscape 842 x 595, Letter landscape 792 x 612). */
        int wInt() { return (int) Math.round(wPt()); }
        int hInt() { return (int) Math.round(hPt()); }
    }

    /** The factor a printer's 'fit to page' applies when a page drawn for {@code drawn} is printed on {@code printed} (1 = actual size; A4 landscape on Letter landscape 0.941 = 23.5 mm/s). */
    static double fitScale(Paper drawn, Paper printed) { return Math.min(1.0, Math.min(printed.wMm / drawn.wMm, printed.hMm / drawn.hMm)); }

    // ------------------------------------------------------------------ grid
    static final class Grid {
        double x0, y0, wPt, hPt;
        double[] xs = new double[0], ys = new double[0];             // line positions in points
        boolean[] xMajor = new boolean[0], yMajor = new boolean[0];
    }

    /** 1 mm lines with every 5th one major, from (x0, y0) for wMm x hMm. Lines sit on whole millimetres from the origin, so a 5 mm square is 0.2 s and 0.5 mV. */
    static Grid grid(double x0, double y0, double wMm, double hMm) {
        Grid g = new Grid(); g.x0 = x0; g.y0 = y0; g.wPt = mm(wMm); g.hPt = mm(hMm);
        int nx = (int) Math.floor(wMm / MINOR_MM + 1e-9) + 1, ny = (int) Math.floor(hMm / MINOR_MM + 1e-9) + 1;
        g.xs = new double[nx]; g.xMajor = new boolean[nx]; g.ys = new double[ny]; g.yMajor = new boolean[ny];
        for (int i = 0; i < nx; i++) { g.xs[i] = x0 + mm(i * MINOR_MM); g.xMajor[i] = i % 5 == 0; }
        for (int j = 0; j < ny; j++) { g.ys[j] = y0 + mm(j * MINOR_MM); g.yMajor[j] = j % 5 == 0; }
        return g;
    }

    // ------------------------------------------------------------------ calibration pulse
    /** {xs, ys} of the pulse polyline starting at x0 on the baseline: 2.5 mm flat, up 10 mm, 5 mm across, down, 2.5 mm flat (ends at x0 + 10 mm, where the trace starts). */
    static double[][] calPulse(double x0, double baselineY) {
        double f = mm(CAL_FLAT_MM), w = mm(CAL_S * MM_PER_S), h = mm(CAL_MV * MM_PER_MV);
        return new double[][] {
            { x0, x0 + f, x0 + f, x0 + f + w, x0 + f + w, x0 + f + w + f },
            { baselineY, baselineY, baselineY - h, baselineY - h, baselineY, baselineY } };
    }

    // ------------------------------------------------------------------ strip pagination
    static final class Opt {
        double marginMm = 8;              // all four sides; most printers cannot print the outer 4 to 6 mm
        double headerMm = 30;             // first page: title, the numbers, the lead and filter line
        double headerNextMm = 18;         // later pages
        double footerMm = 10;             // safety line, scale, page number
        double rowMv = 4.0;               // height of each row in mV (40 mm at 10 mm/mV)
        double baselineMvFromTop = 2.5;   // where 0 mV sits, from the row's top (room for a 2.5 mV R wave, 1.5 mV below)
        double gapMm = 7;                 // between rows: the row's time label and the beat gaps
        double maxSecPerRow = 10;         // a clinical rhythm strip row
        boolean wholeSeconds = true;      // rows of whole seconds
    }

    static final class Row {
        int page, indexOnPage;
        double t0, t1;                    // seconds of the strip, t0 inclusive
        double calX;                      // where the calibration pulse starts
        double x0, y0;                    // top-left of the trace area (paper grid starts here)
        double wPt, hPt, baselineY;
    }

    static final class Plan {
        Paper paper; double totalS, secPerRow; int rowsFirstPage, rowsPerPage, pages;
        List<Row> rows = new ArrayList<Row>();
        String error;                     // null when the plan is usable
        boolean ok() { return error == null; }
    }

    /** Lays out totalS seconds of one continuous strip on the paper: rows of up to maxSecPerRow seconds, as many rows per page as fit, contiguous in time. */
    static Plan paginate(Paper paper, double totalS, Opt o) {
        if (o == null) o = new Opt();
        Plan pl = new Plan(); pl.paper = paper; pl.totalS = totalS;
        if (!(totalS > 0)) { pl.error = "nothing to draw"; return pl; }
        double usableWmm = paper.wMm - 2 * o.marginMm - CAL_ZONE_MM;
        double spr = Math.min(o.maxSecPerRow, usableWmm / MM_PER_S);
        if (o.wholeSeconds) spr = Math.floor(spr + 1e-9);
        if (spr < 1) { pl.error = "the page is too narrow for 1 s at 25 mm/s"; return pl; }
        double rowHmm = o.rowMv * MM_PER_MV;
        int first = (int) Math.floor((paper.hMm - 2 * o.marginMm - o.headerMm - o.footerMm + o.gapMm) / (rowHmm + o.gapMm) + 1e-9);
        int next = (int) Math.floor((paper.hMm - 2 * o.marginMm - o.headerNextMm - o.footerMm + o.gapMm) / (rowHmm + o.gapMm) + 1e-9);
        if (first < 1 || next < 1) { pl.error = "the page is too short for one " + o.rowMv + " mV row"; return pl; }
        pl.secPerRow = spr; pl.rowsFirstPage = first; pl.rowsPerPage = next;
        int nRows = (int) Math.ceil(totalS / spr - 1e-9);
        int page = 0, onPage = 0;
        for (int k = 0; k < nRows; k++) {
            int cap = page == 0 ? first : next;
            if (onPage >= cap) { page++; onPage = 0; }
            Row r = new Row(); r.page = page; r.indexOnPage = onPage;
            r.t0 = k * spr; r.t1 = Math.min(totalS, (k + 1) * spr);
            double top = o.marginMm + (page == 0 ? o.headerMm : o.headerNextMm) + onPage * (rowHmm + o.gapMm);
            r.calX = mm(o.marginMm); r.x0 = mm(o.marginMm + CAL_ZONE_MM); r.y0 = mm(top);
            r.wPt = mm((r.t1 - r.t0) * MM_PER_S); r.hPt = mm(rowHmm); r.baselineY = r.y0 + mm(o.baselineMvFromTop * MM_PER_MV);
            pl.rows.add(r); onPage++;
        }
        pl.pages = page + 1;
        return pl;
    }

    /** A single row at a fixed place on an existing page (OnePage, ProPdf): pulse zone from calX, trace from calX + 10 mm, secs long, rowMv tall, 0 mV baselineMvFromTop below the top. */
    static Row rowAt(double calX, double y0, double secs, double rowMv, double baselineMvFromTop) {
        Row r = new Row(); r.t0 = 0; r.t1 = secs; r.calX = calX; r.x0 = calX + mm(CAL_ZONE_MM); r.y0 = y0;
        r.wPt = mm(secs * MM_PER_S); r.hPt = mm(rowMv * MM_PER_MV); r.baselineY = y0 + mm(baselineMvFromTop * MM_PER_MV);
        return r;
    }

    // ------------------------------------------------------------------ drawing one row
    /**
     * One row on ECG paper: the grid under the pulse zone and the full row width at secPerRow (a short last row still shows its paper), the calibration pulse, the trace of mv[startSample + t0*fs ...],
     * NaN = a gap (pen lifted), a trace beyond the row clamped to its edge with a short red tick on that edge, and the row's start time under it.
     * @return the number of samples clamped (0 = nothing left the row)
     */
    static int drawRow(ProPdf.Pen p, Row r, double secPerRow, double[] mv, int fs, int startSample, String label) {
        double wMm = CAL_ZONE_MM + secPerRow * MM_PER_S, hMm = toMm(r.hPt);
        Grid g = grid(r.calX, r.y0, wMm, hMm);
        p.rect(r.calX, r.y0, g.wPt, g.hPt, 0xFFFCFC, -1, 0);
        for (int i = 0; i < g.xs.length; i++) p.line(g.xs[i], r.y0, g.xs[i], r.y0 + g.hPt, g.xMajor[i] ? MAJOR_W : MINOR_W, g.xMajor[i] ? MAJOR_RGB : MINOR_RGB);
        for (int j = 0; j < g.ys.length; j++) p.line(r.calX, g.ys[j], r.calX + g.wPt, g.ys[j], g.yMajor[j] ? MAJOR_W : MINOR_W, g.yMajor[j] ? MAJOR_RGB : MINOR_RGB);
        double[][] c = calPulse(r.calX, r.baselineY);
        p.poly(c[0], c[1], c[0].length, 0.9, TRACE_RGB);
        int a = startSample + (int) Math.round(r.t0 * fs), b = startSample + (int) Math.round(r.t1 * fs);
        a = Math.max(0, a); b = Math.min(mv == null ? 0 : mv.length, b);
        int clamped = 0;
        if (b - a > 1) {
            double sx = ptPerSample(fs), sy = ptPerMv(), top = r.y0, bot = r.y0 + r.hPt;
            double[] xs = new double[b - a], ys = new double[b - a]; int n = 0;
            for (int i = a; i < b; i++) {
                if (Double.isNaN(mv[i])) { if (n > 1) p.poly(xs, ys, n, 0.8, TRACE_RGB); n = 0; continue; }
                double x = r.x0 + (i - a) * sx, y = r.baselineY - mv[i] * sy;
                if (y < top || y > bot) { clamped++; double e = y < top ? top : bot; p.line(x, e, x, y < top ? e + 2.5 : e - 2.5, 0.8, CLIP_RGB); y = e; }
                xs[n] = x; ys[n] = y; n++;
            }
            if (n > 1) p.poly(xs, ys, n, 0.8, TRACE_RGB);
        }
        if (label != null && label.length() > 0) p.text(label, r.x0, r.y0 + r.hPt + 8, 6.5, 0x6B7886, false, 0);
        return clamped;
    }

    /** 0.117.0 (B3): "1 mV" above the calibration pulse of the row, inside the 10 mm zone (centred on the pulse, so it never reaches the trace). */
    static void pulseLabel(ProPdf.Pen p, Row r) {
        double cx = r.calX + mm(CAL_FLAT_MM + CAL_S * MM_PER_S / 2), top = r.baselineY - mm(CAL_MV * MM_PER_MV);
        p.text(PULSE_LABEL, cx, Math.max(r.y0 + 6, top - 1.8), 5.2, 0x6B7886, false, 1);
    }

    // ------------------------------------------------------------------ which stretch to print
    static final double MAX_NAN_SHARE = 0.05;
    static final double RR_MIN_S = 0.30, RR_MAX_S = 2.0;

    /**
     * Start sample of the winS-second stretch to print.
     * Regular reading: the most clean (quality 3) samples, gaps penalised, a bonus for beats up to 1.4 per second (OnePage.bestWindow's score, any length).
     * AF-like or irregular reading: among stretches with at most 5 % gaps, the one holding the most beat-to-beat change (sum of |RR(k) - RR(k-1)| / median RR over the beats inside),
     * centred on that change when several stretches hold it all; with no such stretch the regular rule. Ties go to the earliest. Steps of 0.2 s.
     */
    static int stripStart(double[] mv, byte[] quality, int[] beats, int fs, double winS, boolean irregular) {
        int n = mv == null ? 0 : mv.length, win = (int) Math.round(winS * fs);
        if (n <= win || win <= 0) return 0;
        int[] nanP = new int[n + 1], goodP = new int[n + 1];
        for (int i = 0; i < n; i++) {
            boolean nan = Double.isNaN(mv[i]);
            nanP[i + 1] = nanP[i] + (nan ? 1 : 0);
            goodP[i + 1] = goodP[i] + (!nan && quality != null && i < quality.length && quality[i] == 3 ? 1 : 0);
        }
        int[] bt = beats == null ? new int[0] : beats.clone(); Arrays.sort(bt);
        int step = Math.max(1, fs / 5);
        double cap = 1.4 * winS;
        int bestReg = 0; double sReg = -1e300;
        for (int s0 = 0; s0 + win <= n; s0 += step) {
            double sc = (goodP[s0 + win] - goodP[s0]) / 5.0 - 4.0 * (nanP[s0 + win] - nanP[s0]) / 5.0 + 0.5 * Math.min(countIn(bt, s0, s0 + win), cap);
            if (sc > sReg + 1e-9) { sReg = sc; bestReg = s0; }
        }
        if (!irregular) return bestReg;
        double[] irr = beatIrregularity(bt, fs);        // per beat: the change of the gap across it
        double[] irrP = new double[bt.length + 1];
        for (int k = 0; k < bt.length; k++) irrP[k + 1] = irrP[k] + irr[k];
        double best = 0; List<int[]> cands = new ArrayList<int[]>();
        double[] scores = new double[(n - win) / step + 1]; int m = 0;
        for (int s0 = 0; s0 + win <= n; s0 += step, m++) {
            scores[m] = Double.NaN;
            if (nanP[s0 + win] - nanP[s0] > MAX_NAN_SHARE * win) continue;
            int lo = lowerBound(bt, s0), hi = lowerBound(bt, s0 + win);       // beats in [s0, s0 + win)
            if (hi - lo < 3) continue;
            double sc = irrP[hi - 1] - irrP[lo + 1];                            // beats whose both neighbours are inside
            scores[m] = sc; if (sc > best) best = sc;
        }
        if (best <= 0) return bestReg;
        int pick = -1; double pickD = 1e300;
        m = 0;
        for (int s0 = 0; s0 + win <= n; s0 += step, m++) {
            if (Double.isNaN(scores[m]) || scores[m] < best * (1 - 1e-9) - 1e-12) continue;
            int lo = lowerBound(bt, s0), hi = lowerBound(bt, s0 + win);
            double wsum = 0, tsum = 0;
            for (int k = lo + 1; k < hi - 1; k++) { wsum += irr[k]; tsum += irr[k] * bt[k]; }
            double d = wsum > 0 ? Math.abs(tsum / wsum - (s0 + win / 2.0)) : 1e300;
            if (d < pickD - 1e-9) { pickD = d; pick = s0; }
        }
        return pick >= 0 ? pick : bestReg;
    }

    /** Per beat k (1..n-2): |RR(k) - RR(k-1)| / median RR, where RR(k) = beat k+1 - beat k, both 0.3 to 2 s; 0 elsewhere. */
    static double[] beatIrregularity(int[] beatsSorted, int fs) {
        int nb = beatsSorted == null ? 0 : beatsSorted.length; double[] out = new double[nb];
        if (nb < 3) return out;
        double[] rr = new double[nb - 1]; boolean[] ok = new boolean[nb - 1]; double[] good = new double[nb - 1]; int g = 0;
        for (int k = 0; k + 1 < nb; k++) { rr[k] = (beatsSorted[k + 1] - beatsSorted[k]) / (double) fs; ok[k] = rr[k] >= RR_MIN_S && rr[k] <= RR_MAX_S; if (ok[k]) good[g++] = rr[k]; }
        if (g == 0) return out;
        double[] gg = Arrays.copyOf(good, g); Arrays.sort(gg);
        double med = g % 2 == 1 ? gg[g / 2] : 0.5 * (gg[g / 2 - 1] + gg[g / 2]);
        for (int k = 1; k + 1 < nb; k++) if (ok[k - 1] && ok[k]) out[k] = Math.abs(rr[k] - rr[k - 1]) / med;
        return out;
    }

    private static int countIn(int[] sorted, int a, int b) { return lowerBound(sorted, b) - lowerBound(sorted, a); }
    private static int lowerBound(int[] a, int v) { int lo = 0, hi = a.length; while (lo < hi) { int mid = (lo + hi) >>> 1; if (a[mid] < v) lo = mid + 1; else hi = mid; } return lo; }

    // ------------------------------------------------------------------ filter band to print
    /** |H| of one biquad (b0, b1, b2, a1, a2 normalised by a0) at f Hz. */
    static double biquadMag(double b0, double b1, double b2, double a1, double a2, double f, double fs) {
        double w = 2 * Math.PI * f / fs, c1 = Math.cos(w), s1 = Math.sin(w), c2 = Math.cos(2 * w), s2 = Math.sin(2 * w);
        double nr = b0 + b1 * c1 + b2 * c2, ni = -(b1 * s1 + b2 * s2), dr = 1 + a1 * c1 + a2 * c2, di = -(a1 * s1 + a2 * s2);
        return Math.sqrt((nr * nr + ni * ni) / (dr * dr + di * di));
    }

    /** RBJ cookbook biquads, as EcgWhoopSpec.Biquad builds them: {b0, b1, b2, a1, a2} normalised. kind 0 high-pass, 1 low-pass, 2 notch. */
    static double[] rbj(int kind, double fs, double f0, double q) {
        double w = 2 * Math.PI * f0 / fs, c = Math.cos(w), al = Math.sin(w) / (2 * q), a0 = 1 + al;
        double b0, b1, b2;
        if (kind == 0) { b0 = (1 + c) / 2; b1 = -(1 + c); b2 = (1 + c) / 2; }
        else if (kind == 1) { b0 = (1 - c) / 2; b1 = 1 - c; b2 = (1 - c) / 2; }
        else { b0 = 1; b1 = -2 * c; b2 = 1; }
        return new double[] { b0 / a0, b1 / a0, b2 / a0, -2 * c / a0, (1 - al) / a0 };
    }

    /** The stored-strip filter (EcgWhoopSpec.improvedFilter): high-pass 0.67 Hz Q 0.7071, notch 50 Hz Q 30, low-pass 40 Hz Butterworth-4, run forward and backward at 500 Hz. */
    static double[][] stripChain() {
        return new double[][] { rbj(0, 500, 0.67, Math.sqrt(0.5)), rbj(2, 500, 50.0, 30.0), rbj(1, 500, 40.0, 0.5411961), rbj(1, 500, 40.0, 1.3065630) };
    }

    /** Gain of a chain at f; zeroPhase = run forward and backward (the gain squared). */
    static double chainGain(double[][] chain, double f, double fs, boolean zeroPhase) {
        double g = 1; for (double[] b : chain) g *= biquadMag(b[0], b[1], b[2], b[3], b[4], f, fs);
        return zeroPhase ? g * g : g;
    }

    /** The -3 dB edges {low, high} in Hz of a band-pass chain, by bisection inside (fLo0, fMid) and (fMid, fHi0). */
    static double[] minus3dB(double[][] chain, double fs, boolean zeroPhase, double fLo0, double fMid, double fHi0) {
        double t = Math.sqrt(0.5) * chainGain(chain, fMid, fs, zeroPhase);
        double a = fLo0, b = fMid;
        for (int i = 0; i < 200; i++) { double m = 0.5 * (a + b); if (chainGain(chain, m, fs, zeroPhase) < t) a = m; else b = m; }
        double lo = 0.5 * (a + b);
        a = fMid; b = fHi0;
        for (int i = 0; i < 200; i++) { double m = 0.5 * (a + b); if (chainGain(chain, m, fs, zeroPhase) > t) a = m; else b = m; }
        return new double[] { lo, 0.5 * (a + b) };
    }

    /** |H| of the first-order high-pass (1 - z^-1) / (1 - p z^-1), p = exp(-2 pi fc / fs), at f Hz: the pole StrapPole leaves in place of the strap's own (strap pole x StrapPole.shift). */
    static double firstOrderHpMag(double fc, double f, double fs) {
        double p = Math.exp(-2 * Math.PI * fc / fs), w = 2 * Math.PI * f / fs;
        double nr = 1 - Math.cos(w), ni = Math.sin(w), dr = 1 - p * Math.cos(w), di = p * Math.sin(w);
        return Math.sqrt((nr * nr + ni * ni) / (dr * dr + di * di));
    }

    /** 0.117.0 (B3): gain of the printed strip from the skin: the 0.05 Hz pole left by StrapPole (one pass) times improvedFilter (two passes). */
    static double stripGain(double f) { return firstOrderHpMag(StrapPole.NEW_FC_HZ, f, 500) * chainGain(stripChain(), f, 500, true); }

    /** The band of the printed strip at -3 dB of its 10 Hz gain: 0.836 to 35.94 Hz (improvedFilter's design corners 0.67 and 40 Hz are each -6 dB after the two passes;
     *  0.117.0 (B3): with the 0.05 Hz pole StrapPole leaves, as the 0.116.0 strip is drawn; checked against sines through StrapPole.shift and improvedFilter within 0.01 Hz). */
    static double[] stripBandHz() {
        double t = Math.sqrt(0.5) * stripGain(10.0), a = 0.01, b = 10.0;
        for (int i = 0; i < 200; i++) { double m = 0.5 * (a + b); if (stripGain(m) < t) a = m; else b = m; }
        double lo = 0.5 * (a + b); a = 10.0; b = 45.0;
        for (int i = 0; i < 200; i++) { double m = 0.5 * (a + b); if (stripGain(m) > t) a = m; else b = m; }
        return new double[] { lo, 0.5 * (a + b) };
    }

    /** "0.84 to 35.9 Hz at -3 dB (zero-phase; design corners 0.67 and 40 Hz), 50 Hz mains notch". */
    static String stripBandText() {
        double[] b = stripBandHz();
        return String.format(Locale.UK, "%.2f to %.1f Hz at -3 dB (zero-phase; design corners 0.67 and 40 Hz), 50 Hz mains notch", b[0], b[1]);
    }

    /** 0.117.0 (B3): ", the strap's 0.393 Hz high-pass undone" for the corner the strip undid (EcgIntervals.STRAP_HP_FC_HZ), or the words for a strip drawn as recorded. */
    static String strapPoleText(double fcUndone) {
        return fcUndone > 0 ? String.format(Locale.UK, ", the strap's %.3f Hz high-pass undone", fcUndone)
                : ", the strap's own high-pass (about 0.40 Hz) not undone, so the slow parts of the beat read low";
    }

    /** ProPdf's default strip (ProAnalysis OWN_SELECTION): the MCR trace (median-cascade baseline 0.2 s then 0.6 s, no high-pass filter), 50 Hz notch Q 35 and a zero-phase 40 Hz Butterworth-4 low-pass. */
    static String mcrBandText() {
        double hi = mcrLowPassHz();
        return String.format(Locale.UK, "baseline removed by a 0.2 s then 0.6 s median cascade (not a linear filter), low-pass %.1f Hz at -3 dB (zero-phase), 50 Hz mains notch", hi);
    }

    /** 0.117.0 (B3): the -3 dB edge of the Pro strip's zero-phase 40 Hz Butterworth-4 low-pass (36.0 Hz; sine-checked against ProDsp.butterLow through ProDsp.filtfilt). */
    static double mcrLowPassHz() {
        double[][] lp = { rbj(1, 500, 40.0, 0.5411961), rbj(1, 500, 40.0, 1.3065630) };
        return minus3dB(lp, 500, true, 0.01, 5.0, 45.0)[1];
    }

    // ------------------------------------------------------------------ header words
    /** Local date and time with the zone: "Sun 6 Dec 2026, 17:06 GMT (UTC+00:00)". ProPdf.whenText prints UTC, one hour off the clock in British summer time. */
    static String whenLocal(long unixS, TimeZone tz) {
        SimpleDateFormat f = new SimpleDateFormat("EEE d MMM yyyy, HH:mm zzz", Locale.UK); f.setTimeZone(tz);
        int off = tz.getOffset(unixS * 1000L) / 60000; String sign = off < 0 ? "-" : "+"; off = Math.abs(off);
        return f.format(new Date(unixS * 1000L)) + String.format(Locale.UK, " (UTC%s%02d:%02d)", sign, off / 60, off % 60);
    }

    /** The lead in words. position: the wear tag (as leadShort reads it; null / nothing recorded = not known); inverted: the analyser turned the trace upright (Result.inverted). */
    static String leadLabel(String position, boolean inverted) {
        String p = norm(position);
        String up = inverted ? "; it came in upside down and is drawn upright" : "";
        if (p.equals("left wrist")) return "Lead I (strap on the left wrist, right fingertip on the clasp)" + up;
        if (p.equals("wrist")) return "Lead I (strap on the wrist, the other hand's fingertip on the clasp)" + up;      // 0.117.0 (B3): the tag "Wrist" does not say which wrist
        if (p.equals("right wrist")) return "Lead I, reversed (strap on the right wrist, left fingertip on the clasp)" + up;
        if (p.length() > 0) return "One lead (strap on the " + p + ", fingertip on the clasp); not a standard limb lead" + up;
        return "One lead, wrist to fingertip (lead I when the strap is on the left wrist)" + up;
    }

    /**
     * 0.117.0 (B3): the lead in a few words, for every printed page. position: the wear tag of the reading (EcgPage.POSITION: "Wrist", "Ankle L", "Bicep R", ...;
     * the lead_role note "I: left wrist; ..." / "minus I: right wrist; ..." and plain words such as "right wrist" are read too). Nothing recorded = the wrist, the app's default.
     * "Lead I (wrist)"; the right wrist "Lead I reversed (right wrist)"; anything else "One lead (left ankle), not a standard limb lead".
     */
    static String leadShort(String position) {
        String p = norm(position);
        if (p.isEmpty() || p.equals("wrist") || p.equals("left wrist")) return "Lead I (wrist)";
        if (p.equals("right wrist")) return "Lead I reversed (right wrist)";
        return "One lead (" + p + "), not a standard limb lead";
    }

    /** The place in plain words: "" (not recorded), "wrist" (side not recorded), "left wrist", "right wrist", "left ankle", "right upper arm", "chest, V4 place", ... */
    static String norm(String position) {
        String p = position == null ? "" : position.trim().toLowerCase(Locale.UK);
        int colon = p.indexOf(':'); if (colon >= 0 && colon < 12) p = p.substring(colon + 1).trim();      // the lead_role note: "minus i: right wrist; left fingertip on the clasp"
        int semi = p.indexOf(';'); if (semi >= 0) p = p.substring(0, semi).trim();
        if (p.startsWith("@")) p = p.substring(1).trim();
        if (p.equals("-")) return "";
        String side = p.endsWith(" l") ? "left " : p.endsWith(" r") ? "right " : "";
        String body = side.isEmpty() ? p : p.substring(0, p.length() - 2).trim();
        if (body.equals("bicep")) body = "upper arm";
        if (body.startsWith("chest v") && body.length() <= 8) return "chest, V" + body.substring(7) + " place";
        if (body.startsWith("h10")) return "H10 held in the hands";
        return side + body;
    }

    /** 0.119.0 (S2): the strap firmware's own scale, 1,000,000 µV / (2^17 counts x gain 120) = 0.0635783 µV per count (ScaleSetting.DEFAULT 0.06358 is this, rounded). */
    static final double FIRMWARE_UV = 1e6 / (131072.0 * 120.0);

    /**
     * 0.119.0 (S2, review N3): where the scale stands, in one wording for every printed page (follows "the strap's own scale, " or "The amplitude scale is "; no full stop).
     * Not verified, firmware value: "0.06358 µV per count (the strap firmware's own constant, 1,000,000 / (2^17 × 120)), measured to about ±5 % on saved test runs; a check with
     * a known voltage is still to come". Another value: set on this phone from a Scale lab run, with the same measurement and check. Verified: "..., verified with a known voltage".
     */
    static String scaleStanding(double uvPerCount, boolean verified) {
        boolean known = uvPerCount > 0 && !Double.isInfinite(uvPerCount);      // NaN is not > 0
        String n = known ? String.format(Locale.UK, "%.5f µV per count", uvPerCount) : "the strap's conversion";
        if (verified) return n + ", verified with a known voltage";
        String how = !known ? "" : Math.abs(uvPerCount - FIRMWARE_UV) < 0.000005 ? " (the strap firmware's own constant, 1,000,000 / (2^17 × 120))"
                : String.format(Locale.UK, ", set on this phone from a Scale lab run (the strap firmware's own constant is %.5f)", FIRMWARE_UV);
        return n + how + ", measured to about ±5 % on saved test runs; a check with a known voltage is still to come";
    }

    /** 0.119.0 (S2, review N3): the scale's standing in a table cell: ScaleSetting.SCALE_TAG ("scale measured ±5 %") or "scale verified with a known voltage". */
    static String scaleShort(boolean verified) { return verified ? "scale verified with a known voltage" : ScaleSetting.SCALE_TAG; }

    /** "Scale 0.06358 µV per count (scale measured ±5 %)" or "... (verified with a known voltage)". */
    static String scaleLine(double uvPerCount, boolean verified) {
        return String.format(Locale.UK, "Scale %.5f µV per count (%s)", uvPerCount, verified ? "verified with a known voltage" : ScaleSetting.SCALE_TAG);
    }

    /** The line under the strip title: speed, gain, band, lead. */
    static String stripCaption(double t0, double t1, String bandText, String lead) {
        return String.format(Locale.UK, "%.0f to %.0f s of the reading, continuous  |  25 mm/s, 10 mm/mV  |  %s  |  %s", t0, t1, bandText, lead);
    }
}
