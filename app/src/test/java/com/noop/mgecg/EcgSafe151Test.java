package com.noop.mgecg;

// FILE VERSION 0.151.0 (23 Dec 2026): (HRFIX, KEEPAF, ACTIVE, SAFELINE, HRHOLD, QTRULE, QTNOTE, TAGAFTER) heart-rate guards and safety words on made-up strips; no recording of a person is used.

import java.io.File;
import java.io.FileWriter;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public final class EcgSafe151Test {
    private EcgSafe151Test() { }
    static final long T0 = 1700000000L;

    /** Beats at the given gaps (ms, repeated) with P, QRS and T; half = height of a second QRS halfway (0 = none). uV at 500 a second. */
    static double[] strip(int secs, double[] gaps, double half, double noise) {
        double[] x = new double[secs * 500]; Random r = new Random(5); double t = 0.4;
        for (int k = 0; t < secs; k++) {
            double g = gaps[k % gaps.length] / 1000.0, tt = Math.min(0.26, 0.45 * g);
            bump(x, t - 0.15, 0.02, 90); bump(x, t - 0.026, 0.008, -90); bump(x, t, 0.010, 1000); bump(x, t + 0.028, 0.009, -200); bump(x, t + tt, 0.04, 220);
            if (half > 0) { bump(x, t + g / 2, 0.010, 1000 * half); bump(x, t + g / 2 + 0.028, 0.009, -200 * half); }
            t += g;
        }
        for (int i = 0; i < x.length; i++) x[i] += noise * r.nextGaussian();
        return x;
    }
    static void bump(double[] x, double c, double s, double a) { for (int i = Math.max(0, (int) ((c - 5 * s) * 500)); i <= Math.min(x.length - 1, (int) ((c + 5 * s) * 500)); i++) { double u = (i / 500.0 - c) / s; x[i] += a * Math.exp(-u * u / 2); } }

    static List<byte[]> frames(double[] uv) {
        List<byte[]> out = new ArrayList<>(); double lsb = ScaleSetting.uv();
        for (int s = 0; s < uv.length / 500; s++) {
            byte[] f = new byte[1584]; f[0] = (byte) 0xAA; f[1] = 1; f[8] = 47; f[9] = 16; le(f, 11, 100000 + s); le(f, 15, T0 + s); f[21] = 3; f[32] = (byte) 0xF4; f[33] = 1;
            for (int k = 0; k < 500; k++) { int raw = (int) Math.max(-126976, Math.min(126976, Math.round(uv[s * 500 + k] / lsb))) & 0x3FFFF, o = 34 + 3 * k; f[o] = (byte) (0x80 | raw >>> 16 & 3); f[o + 1] = (byte) (raw >>> 8); f[o + 2] = (byte) raw; }
            out.add(f);
        }
        return out;
    }
    static void le(byte[] f, int o, long v) { for (int i = 0; i < 4; i++) f[o + i] = (byte) (v >>> 8 * i); }
    static EcgR16Analyzer.Result run(double[] x) { return EcgR16Analyzer.analyse(frames(x)); }
    static double[] fill(int n, double v) { double[] a = new double[n]; Arrays.fill(a, v); return a; }
    static String word(EcgR16Analyzer.Result r) { return EcgReport.rhythmTile(r)[0]; }
    static RhythmStatement.Statement say(EcgR16Analyzer.Result r, int code, int hr) {
        RhythmStatement.Input in = DoctorPage.rhythmInput(r, null); in.strapCode = code; in.strapMask = 0; in.strapHr = hr; return RhythmStatement.of(in);
    }

    public static void main(String[] a) throws Exception {
        T.suite("EcgSafe151Test");
        rate(); guards(); keepAf(); active(); words(); tags(); source();
        System.exit(T.done());
    }

    static void rate() {
        double[] g = fill(30, 800); T.near("mean of even gaps", 75, EcgReport.meanRate(g), 1e-9);
        g[7] = 1600; g[15] = 2400 > 2000 ? 1650 : 2400; g[22] = 2350;
        T.near("two and three times the neighbours are left out", 75, EcgReport.meanRate(g), 1e-9);
        T.ok("under ten gaps: no rate", Double.isNaN(EcgReport.meanRate(fill(9, 800))));
        double[] af = { 620, 910, 540, 760, 1010, 480, 700, 850, 590, 930, 660, 520, 880 }; double s = 0; for (double v : af) s += v;
        T.near("uneven gaps that are no multiples all count", 60000.0 / (s / af.length), EcgReport.meanRate(af), 1e-9);
    }

    static void guards() {
        double[] rr = { 850, 862, 845, 870, 855, 840 };
        EcgR16Analyzer.Result r = run(strip(90, rr, 0, 6));
        T.eq("rest: Regular", "Regular", word(r)); T.ok("rest: no guard", r.hrGuard == null && r.afKept151 == null); T.near("rest: 70 bpm", 70.3, EcgReport.reportHr(r), 0.6);
        T.eq("rest: no ecg-guard tag", "", HrGuards.meta(r));
        String html = EcgReport.html(r, EcgR16Analyzer.strip(frames(strip(90, rr, 0, 6))), null);
        T.ok("report: the 'cannot see' lines once, no safety line under Regular", html.split(java.util.regex.Pattern.quote(SafeWords151.CANNOT_SEE), -1).length == 2 && !html.contains(SafeWords151.NOT_CLEAR));
        T.ok("report: ecg-ver 0.151.0", html.contains("<meta name=\"ecg-ver\" content=\"0.151.0\">") && !html.contains("ecg-guard"));

        HrGuards.activity = null;
        double[] fast = { 440, 444, 438, 446, 441 };
        r = run(strip(90, fast, 0, 6)); double hid = r.bandHr151 == null ? 0 : r.bandHr151;
        T.eq("fast and even at rest: Not judged", "Not judged", word(r)); T.eq("the reason", HrGuards.T_REST, r.hrGuard); T.eq("amber, not green", "var(--amber)", EcgReport.rhythmTile(r)[2]);
        T.ok("no rate, HRV or QT", Double.isNaN(EcgReport.reportHr(r)) && !EcgReport.hrvShown(r) && !EcgReport.qtReliable(r.qt)); T.near("the hidden rate is kept for the statement", 136, hid, 2);
        T.ok("the tag", HrGuards.meta(r).contains("content=\"rest/13"));
        RhythmStatement.Statement st = say(r, 1, 80);
        T.ok("the strap's 'regular' does not make it Regular", st.kind == RhythmStatement.NOT_JUDGED && !st.headline.startsWith("Regular") && st.detail.equals(HrGuards.T_REST) && "grey".equals(st.colour()));
        T.ok("the strap's own possible AFib stays", say(r, 4, 120).kind == RhythmStatement.AF_LIKE);
        html = EcgReport.html(r, EcgR16Analyzer.strip(frames(strip(90, fast, 0, 6))), null);
        T.ok("report: reason, safety line, tag, no green rhythm", html.contains(HrGuards.T_REST) && html.contains(SafeWords151.NOT_CLEAR) && html.contains("name=\"ecg-guard\" content=\"rest/") && html.contains("name=\"ecg-hr\" content=\"-\"") && html.contains("name=\"ecg-early\" content=\"-\""));
        T.ok("report: the hidden rate is nowhere", !html.contains(">" + Math.round(hid) + "<") && !html.contains(Math.round(hid) + " bpm") && !html.contains(Math.round(hid) + " per minute"));
        String card = SafeWords151.card(r); T.ok("result card: words, no number", card.contains(HrGuards.T_REST) && card.contains(SafeWords151.NOT_CLEAR) && !card.contains("bpm"));
        RhythmStatement.Input in = ProReportMaker.inputFor(html, null, 1, 0, 80); st = RhythmStatement.of(in);
        T.ok("read back from the saved report: still not judged", st.kind == RhythmStatement.NOT_JUDGED && HrGuards.T_REST.equals(in.guard151) && ProReportMaker.safe151(st).startsWith(SafeWords151.PDF_GUARD));
        OnePage.Data d = OnePage.from(r, EcgR16Analyzer.strip(frames(strip(90, fast, 0, 6))), null, ScaleSetting.uv(), null);
        T.ok("no averaged beat for 'your usual beat'", html.contains("name=\"ecg-beat\" content=\"-\""));
        Ui150Test.TextPen pen = new Ui150Test.TextPen(); OnePage.render(pen, d); int gaps = 0; for (String s : pen.texts) if (s.matches("4[34]\\d")) gaps++;
        T.ok("one-page: the strip prints no gaps and no averaged beat", gaps == 0 && pen.all().contains("the gaps between beats are not shown") && pen.all().contains("No averaged beat on this reading."));
        String lj = LightData.ecg(r, EcgR16Analyzer.stripQuiet(frames(strip(90, fast, 0, 6))), st, "Not judged", "-", "-", T0, java.util.TimeZone.getTimeZone("UTC"));
        T.ok("light ECG page: no rows, no gaps, the reason", lj.contains("\"ok\":false") && lj.contains("Rhythm not judged") && lj.contains(HrGuards.T_REST) && lj.contains(SafeWords151.NOT_CLEAR) && !lj.contains("\"mid\""));
        ProPdf.Info pi = new ProPdf.Info(); pi.safe151 = ProReportMaker.safe151(st); ProAnalysis.Result pr = Ui150Test.proResult(); pr.hrv.hr = 136.4; pr.hrvNote = "The heart rate changed by 20 bpm";
        pen = new Ui150Test.TextPen(); ProPdf.pageAnswers(pen, pr, null, pi); T.ok("Pro PDF page 1: the warning, no rate", pen.all().contains("do not use its intervals") && pen.all().contains(HrGuards.T_REST.substring(0, 40)) && !pen.all().contains("136") && !pen.all().contains("bpm") && !pen.all().contains("SDNN"));
        pr.hrv.rmssd = 77.7; pr.hrv.removed = 3; pr.nrmssdMedian = 0.777; pr.meanFull = new double[650]; pr.meanLp40 = new double[650]; pr.sd = new double[650]; H10Compare.Result hc = new H10Compare.Result(); hc.nPaired = 50; hc.rmssdMg = 77.7; hc.hrMg = 136.4;
        pen = new Ui150Test.TextPen(); ProPdf.pageAnswers(pen, pr, hc, pi); ProPdf.pageSummary(pen, pr, pi); ProPdf.pageEval(pen, pr, pi);
        T.ok("Pro PDF, pages 1, 2 and the study page: no variability, no H10 pairing", !pen.all().contains("77.7") && !pen.all().contains("0.777") && !pen.all().contains("136") && !pen.all().contains("interval(s)") && pen.all().contains("RMSSD not shown") && pen.all().contains("comparison with an H10 is left out"));
        pr.hrv.removed = 0;
        pi.safe151 = ""; pen = new Ui150Test.TextPen(); ProPdf.pageAnswers(pen, pr, null, pi); T.ok("Pro PDF page 1 of any other reading is as before", pen.all().contains("136.4 bpm") && !pen.all().contains("do not use its intervals"));
        T.ok("one-page: no rate", Double.isNaN(d.hr) && Double.isNaN(d.rmssd) && d.rhythm.kind == RhythmStatement.NOT_JUDGED);

        HrGuards.activity = new HrGuards.Active() { @Override public boolean before(long t) { T.eq("asked with the reading's start", T0, t); return true; } };
        r = run(strip(90, fast, 0, 6)); T.eq("fast and even after exercise: Regular", "Regular", word(r)); T.near("and its rate", 136, EcgReport.reportHr(r), 2);
        HrGuards.activity = new HrGuards.Active() { @Override public boolean before(long t) { throw new IllegalStateException(); } };
        r = run(strip(90, fast, 0, 6)); T.eq("a failing activity check counts as at rest", "Not judged", word(r));
        // the checks themselves fail (an Error out of the last one): the reading stands as in 0.150.0, whole
        HrGuards.activity = new HrGuards.Active() { @Override public boolean before(long t) { throw new NoClassDefFoundError(); } };
        r = run(strip(90, fast, 0, 6)); html = EcgReport.html(r, EcgR16Analyzer.strip(frames(strip(90, fast, 0, 6))), null);
        T.ok("guards failed: nothing half hidden", r.hrGuard == null && r.afKept151 == null && r.bandHr151 == null && "Regular".equals(word(r)) && !Double.isNaN(r.rmssd) && !html.contains("ecg-guard") && !HrGuards.noNumber(r.qt)); T.near("guards failed: the rate as before", 136, EcgReport.reportHr(r), 2);
        { r = run(strip(90, fast, 0, 6)); double h0 = r.hr; boolean q0 = r.qt != null && r.qt.seg != null && r.qt.seg.qtOk; int u0 = r.qt == null ? 0 : r.qt.beatsUsed; if (r.qt != null) r.qt.beatsUsed = 1; boolean threw = false;
          try { HrGuards.apply(r, java.util.Collections.singletonList((byte[]) null)); } catch (Throwable e) { threw = true; }
          T.ok("a throw in the checks leaves the result untouched, the QT too", threw && r.hrGuard == null && r.hr == h0 && (r.qt == null || r.qt.seg == null || r.qt.seg.qtOk == q0)); if (r.qt != null) r.qt.beatsUsed = u0; }
        HrGuards.activity = null;

        r = run(strip(90, new double[] { 1000, 1010, 995, 1005 }, 0.65, 6));
        T.ok("something as sharp halfway: never an ordinary rate of 60", !(word(r).equals("Regular") && Math.abs(EcgReport.reportHr(r) - 60) < 5));
        double[] two = new double[30000]; for (int k = 0; k < 58; k++) { double h = k % 2 == 0 ? 1000 : 800; bump(two, 0.5 + k, 0.010, h); bump(two, 1.0 + k, 0.010, 530); }      // beats of 1000 and 800 uV, 530 uV halfway
        double[] half = HrGuards.samples(frames(two));
        T.ok("half(): over the limit with it, near nothing without", HrGuards.half(half) > HrGuards.HALF_MAX && HrGuards.half(HrGuards.samples(frames(strip(60, new double[] { 1000 }, 0, 4)))) < 0.2);
        r = run(two); T.eq("half: the reason", HrGuards.T_HALF, r.hrGuard); T.eq("half: Not judged", "Not judged", word(r));
        EcgR16Analyzer.Result none = new EcgR16Analyzer.Result(); none.recordsIn = 58; none.secondStates = new byte[58]; none.hr = Double.NaN; none.rmssd = Double.NaN; String[] own = EcgReport.rhythmTile(none);
        HrGuards.apply(none, frames(two)); T.ok("half: nothing counted, so no word about a halved rate: the reading's own reason stays", none.hrGuard == null && Arrays.equals(own, EcgReport.rhythmTile(none)) && "Not judged".equals(own[0]));
        double[] slow = HrGuards.samples(frames(strip(60, new double[] { 1714 }, 0.45, 4)));
        T.ok("SLOWHALF: gaps over 1.48 s are seen with the longer limit only", HrGuards.half(slow) == 0 && HrGuards.half(slow, HrGuards.SLOW_GAP_MAX) > HrGuards.SLOW_HALF_MAX);
        r = run(strip(90, new double[] { 1714, 1720, 1708 }, 0.42, 4)); T.ok("SLOWHALF: 35 is not shown for 70", !(EcgReport.reportHr(r) < 40));
        r = run(strip(90, new double[] { 1500, 1515, 1490 }, 0, 4)); T.ok("a plain slow heart of 40 stays", r.hrGuard == null && Math.abs(EcgReport.reportHr(r) - 40) < 1.5);
        T.ok("fastPart: a flat even strip is not fast", !HrGuards.fastPart(half, 0));
        double[] vf = new double[30000]; for (int i = 0; i < vf.length; i++) vf[i] = 600 * Math.sin(2 * Math.PI * 4.2 * i / 500);
        T.ok("fastPart: 250 a minute without a quiet stretch is", HrGuards.fastPart(vf, 13));
    }

    static EcgR16Analyzer.Result made(int af) {
        EcgR16Analyzer.Result r = new EcgR16Analyzer.Result();
        r.usableSeconds = 60; r.recordsIn = 60; r.secondStates = new byte[60]; r.intervals = 120; r.beatsChecked = 120; r.hr = 165; r.rmssd = 90; r.afState = af;
        r.rrMs = fill(120, 364); r.rrBad = new boolean[120]; r.rrTimeS = new double[120]; for (int i = 0; i < 120; i++) r.rrTimeS[i] = i * 0.364;
        return r;
    }

    static void keepAf() {
        EcgR16Analyzer.Result r = made(AfScreen.AF_LIKE); String[] was = EcgReport.rhythmTile(r); double hr = EcgReport.reportHr(r);
        T.ok("made: AF-like", was[0].startsWith("AF-like"));
        RhythmStatement.Statement s0 = say(r, 0, -1);
        HrGuards.keepAf(r, HrGuards.T_PART, was); r.bandHr151 = hr;
        String[] now = EcgReport.rhythmTile(r);
        T.ok("KEEPAF: word and colour stay, the guard's words are added", now[0].equals(was[0]) && now[2].equals(was[2]) && now[1].equals(was[1] + " " + HrGuards.T_PART));
        T.ok("KEEPAF: no rate, no HRV", Double.isNaN(EcgReport.reportHr(r)) && !EcgReport.hrvShown(r));
        RhythmStatement.Statement s1 = say(r, 0, -1);
        T.ok("KEEPAF: the statement keeps its kind and colour (165 bpm: amber) and gains the words", s1.kind == s0.kind && s1.colour().equals(s0.colour()) && s1.neutral149 && s1.detail.endsWith(HrGuards.T_PART));
        T.ok("KEEPAF: the found sentence still says AF", EcgReport.foundSentence(r, EcgReport.grade(r), true).contains("atrial fibrillation"));
        T.ok("KEEPAF: the result card", SafeWords151.card(r).contains("AF-like pattern") && !SafeWords151.card(r).contains(SafeWords151.NOT_CLEAR));
        r = made(AfScreen.NOT_AF_LIKE); HrGuards.hide(r, HrGuards.T_PART);
        T.ok("any other word goes, and nothing becomes AF-like", "Not judged".equals(EcgReport.rhythmTile(r)[0]) && "Not judged".equals(EcgReport.rhythmTile0108(r)[0]) && r.afState != AfScreen.AF_LIKE && say(r, 1, 80).kind == RhythmStatement.NOT_JUDGED);
    }

    static void active() {
        int n = 600; long t = T0; long[] ts = new long[n]; int[] st = new int[n], ac = new int[n], hr = new int[n]; float[] dy = new float[n];
        for (int i = 0; i < n; i++) { ts[i] = t - n + i; st[i] = 65400; hr[i] = 140; dy[i] = 0.01f; }
        T.ok("still, steady 140: not active", !ActiveRule151.moved(ts, st, ac, dy, n) && !ActiveRule151.falling(t, ts, hr, n));
        T.ok("nothing recorded: not active", !ActiveRule151.moved(ts, st, ac, dy, 0) && !ActiveRule151.falling(t, ts, hr, 0));
        for (int i = 0; i < n; i++) st[i] = (65400 + Math.min(i, 150) * 2) & 0xffff;
        T.ok("300 steps over the counter's wrap: active", ActiveRule151.moved(ts, st, ac, dy, n));
        for (int i = 0; i < n; i++) st[i] = i < 300 ? 100 : 40000; T.ok("a jump of the counter is no walk", !ActiveRule151.moved(ts, st, ac, dy, n));
        Arrays.fill(st, 5); for (int i = 0; i < 40; i++) ac[i] = 2; T.ok("40 s running: active", ActiveRule151.moved(ts, st, ac, dy, n)); Arrays.fill(ac, 0);
        for (int i = 0; i < 260; i++) dy[i] = 0.2f; T.ok("four minutes of arm work: active", ActiveRule151.moved(ts, st, ac, dy, n)); Arrays.fill(dy, Float.NaN); T.ok("movement not known: not active", !ActiveRule151.moved(ts, st, ac, dy, n));
        for (int i = 0; i < n; i++) hr[i] = i < 240 ? 160 : 160 - (i - 240) / 10; T.ok("160 coming down to 125 step by step: active", ActiveRule151.falling(t, ts, hr, n));
        for (int i = 0; i < n; i++) hr[i] = i < 400 ? 170 : 125; T.ok("a sudden drop is not exercise", !ActiveRule151.falling(t, ts, hr, n));
        for (int i = 0; i < n; i++) hr[i] = 90 - i / 25; T.ok("90 to 66 is no exercise either", !ActiveRule151.falling(t, ts, hr, n));
        T.ok("the tag", ActiveRule151.said("After exercise @ Ankle L") && !ActiveRule151.said("Table") && !ActiveRule151.said("") && !ActiveRule151.said(null));
        Map<Long, Map<String, String>> nt = new HashMap<>(); Map<String, String> m = new HashMap<>(); m.put("run", "X"); nt.put(t - 500, m);
        T.ok("a guided exercise run before", ActiveRule151.exerciseRun(t, nt) && ActiveRule151.exerciseRun(t - 500, nt) && !ActiveRule151.exerciseRun(t + 3600, nt) && !ActiveRule151.exerciseRun(t, null));
        m.put("run", "H"); T.ok("a breath-hold run is not", !ActiveRule151.exerciseRun(t, nt));
    }

    static void words() {
        T.eq("under Not judged", SafeWords151.NOT_CLEAR, SafeWords151.under("Not judged")); T.eq("under Inconclusive", "This is not an all-clear.", SafeWords151.under("Inconclusive"));
        for (String w : new String[] { "Regular", "Early beats", "AF-like pattern", "-", "", null }) T.eq("none under " + w, "", SafeWords151.under(w));
        T.ok("strap results 0, 2, 6 only", SafeWords151.underStrap(0).length() > 0 && SafeWords151.underStrap(2).length() > 0 && SafeWords151.underStrap(6).length() > 0 && SafeWords151.underStrap(1).isEmpty() && SafeWords151.underStrap(4).isEmpty());
        T.eq("a list row", "Not judged (not an all-clear)", SafeWords151.row("Not judged")); T.eq("a list row, Regular", "Regular", SafeWords151.row("Regular")); T.eq("a list row, none", null, SafeWords151.row(null));
        T.eq("Today's row", "Last ECG \u00b7 Inconclusive (not an all-clear) \u203a", HealthActivity.lastEcgLine("-", "Inconclusive", 0, 0)); T.ok("the ECG bar", EcgBar.text(EcgBar.READY, 0, null, "Not judged", java.util.TimeZone.getTimeZone("UTC")).endsWith("Not judged (not an all-clear)"));
        for (String s : new String[] { SafeWords151.NOT_CLEAR, SafeWords151.CANNOT_SEE, SafeWords151.HR_DOUBT, SafeWords151.QT_MISSING, SafeWords151.QT_ADVICE, SafeWords151.QT_NOTE, HrGuards.T_HALF, HrGuards.T_PART, HrGuards.T_REST })
            T.ok("no long dash: " + s, s.indexOf('\u2014') < 0 && s.indexOf('\u2013') < 0);
        // HRHOLD: grade D, not judged: grey with a doubt; no HRV; other words or grades: nothing
        EcgR16Analyzer.Result r = made(AfScreen.INCONCLUSIVE); r.noiseFraction = 0.4; r.hr = 71; r.rmssd = 293; r.rrMs = fill(120, 845);
        T.ok("made: D and Not judged", EcgReport.grade(r).letter == 'D' && "Not judged".equals(word(r)));
        T.near("HRHOLD: the rate", 71, SafeWords151.doubtHr(r), 0.1);
        String t = EcgReport.summaryTiles(r, false); T.ok("HRHOLD: the tile is grey with the words", t.contains("color:var(--muted)\">71<small>bpm") && t.contains(SafeWords151.HR_DOUBT) && !t.contains("293") && t.contains(SafeWords151.NOT_CLEAR));
        String c = SafeWords151.card(r); T.ok("HRHOLD: result card", c.contains(SafeWords151.GREY) && c.contains("about 71 bpm") && !c.contains("293"));
        r.noiseFraction = 0; T.ok("another grade: no doubt line", Double.isNaN(SafeWords151.doubtHr(r))); T.ok("no HRV on Not judged at any grade", !SafeWords151.card(r).contains("293"));
        r.noiseFraction = 0.4; r.intervals = 6; T.ok("too few gaps: none", Double.isNaN(SafeWords151.doubtHr(r)));
        // QTRULE
        T.ok("no QT: the words", EcgReport.qtTile(null).contains("It " + SafeWords151.QT_MISSING) && EcgReport.qtCard(null, null).contains(SafeWords151.QT_MISSING) && EcgReport.qtCard(null, null).contains(SafeWords151.QT_ADVICE));
        EcgR16Analyzer.Result q = run(strip(42, new double[] { 1150, 1160, 1140 }, 0, 4));
        T.ok("QTRULE: made with 25 to 39 beats", q.qt != null && q.qt.seg != null && q.qt.beatsUsed >= 15 && q.qt.beatsUsed < EcgIntervals.MIN_BEATS);
        T.ok("QTRULE: the beat table gives no QT either", !EcgReport.qtReliable(q.qt) && !q.qt.seg.qtOk);
        q = run(strip(120, new double[] { 900, 910, 890 }, 0, 4)); T.ok("QTRULE: a long clean reading keeps its QT, with the noise note", EcgReport.qtReliable(q.qt) && !HrGuards.noNumber(q.qt));
        ReadingSummary.Reading x = new ReadingSummary.Reading(); x.grade = 'A'; x.cleanPct = 95; x.hr = 70; x.qrsMs = 90; x.qtcMs = 410; x.rhythm = ReadingSummary.NOT_JUDGED;
        T.ok("the summary card is never green without a rhythm", ReadingSummary.build(x, null).colour != ReadingSummary.GREEN);
        x.guard151 = HrGuards.T_REST; T.ok("and amber with the reason when a guard fired", ReadingSummary.build(x, null).colour == ReadingSummary.AMBER && ReadingSummary.build(x, null).sentences.contains(HrGuards.T_REST));
    }

    static void tags() throws Exception {
        File d = Files.createTempDirectory("tag151").toFile(); File f = new File(d, "reading_tags.csv");
        try (FileWriter w = new FileWriter(f)) { w.write((T0 - 5) + ",Table @ Ankle L\n" + (T0 + 70) + ",\n"); }
        T.eq("the tag before Start", "Table @ Ankle L", ReadingTag.forReading(d, T0));
        T.ok("set later", ReadingTag.setLater(d, T0, "After exercise")); T.eq("it wins, the position stays", "After exercise @ Ankle L", ReadingTag.forReading(d, T0));
        T.eq("the next reading keeps its own", "", ReadingTag.forReading(d, T0 + 72)); T.eq("a reading a few seconds on is another one", "Table @ Ankle L", ReadingTag.forReading(d, T0 + 10));
        T.eq("a start with a fraction", "After exercise @ Ankle L", ReadingTag.forReading(d, T0 + 0.6));
        T.eq("the store reads the same", "After exercise @ Ankle L", BaselineStore.tagNear(BaselineStore.loadTags(d), T0)); T.eq("and the neighbour", "", BaselineStore.tagNear(BaselineStore.loadTags(d), T0 + 72));
        ReadingTag.setLater(d, T0, "Lying"); T.eq("changed again: the last one", "Lying @ Ankle L", ReadingTag.forReading(d, T0)); T.eq("store: the last one", "Lying @ Ankle L", BaselineStore.tagNear(BaselineStore.loadTags(d), T0));
        ReadingTag.setLater(d, T0, ReadingTag.NO_TAG); T.ok("taken off: seated again, no chip", Baseline.SEATED.equals(Baseline.postureClass(ReadingTag.forReading(d, T0))) && TagChips151.chipOf(ReadingTag.forReading(d, T0)) == -1);
        T.ok("chips", TagChips151.chipOf("After exercise @ Wrist") == 0 && TagChips151.chipOf("Couch") == 1 && TagChips151.chipOf("Table") == 1 && TagChips151.chipOf("Lying") == 2 && TagChips151.chipOf("Standing") == 3 && TagChips151.chipOf("") == -1 && TagChips151.chipOf("@ Ankle L") == -1);
        T.ok("a lit chip again takes the tag off", ReadingTag.NO_TAG.equals(TagChips151.next(0, 0)) && "Table".equals(TagChips151.next(0, 1)));
        for (String s : TagChips151.STORE) T.ok("a known tag: " + s, Arrays.asList(ReadingsIndex.TAGS).contains(s));

        // the usual follows, without a report being read again
        BaselineStore.forget(); f.delete(); java.util.TimeZone utc = java.util.TimeZone.getTimeZone("UTC");
        String html = "<html><head><meta name=\"ecg-grade\" content=\"A\"><meta name=\"ecg-hr\" content=\"70\"><meta name=\"ecg-hrv\" content=\"30\"><meta name=\"ecg-ver\" content=\"0.151.0\"></head><body>Your reading 80 of 90 seconds were clean</body></html>";
        for (int i = 0; i < 3; i++) Files.write(new File(d, "ecg_report_" + (T0 + i * 3600) + ".html").toPath(), html.getBytes("UTF-8"));
        List<Baseline.Reading> l = BaselineStore.sync(d, "A", ScaleSetting.uv(), utc, -1L);
        T.ok("store: three seated", l.size() == 3 && Baseline.SEATED.equals(l.get(1).posture));
        ReadingTag.setLater(d, T0 + 3600, "After exercise");
        l = BaselineStore.sync(d, "A", ScaleSetting.uv(), utc, -1L);
        T.ok("store: the tagged one moved out of the seated usual", l.size() == 3 && Baseline.AFTER_EXERCISE.equals(l.get(1).posture) && Baseline.SEATED.equals(l.get(0).posture) && Baseline.SEATED.equals(l.get(2).posture));
        BaselineStore.forget(); l = BaselineStore.sync(d, "A", ScaleSetting.uv(), utc, -1L); T.eq("and it is kept in the file", Baseline.AFTER_EXERCISE, l.get(1).posture);
        f.delete(); l = BaselineStore.sync(d, "A", ScaleSetting.uv(), utc, -1L); T.eq("a lost tags file changes nothing", Baseline.AFTER_EXERCISE, l.get(1).posture);
        BaselineStore.forget(); File[] all = d.listFiles(); if (all != null) for (File x : all) x.delete(); d.delete();
    }

    static void source() throws Exception {
        String s = "app/src/main/java/com/noop/mgecg/";
        for (String f : new String[] { "EcgReport.java", "OnePage.java", "DoctorPage.java", "EcgOpinion.java", "SafeWords151.java", "HrGuards.java", "RhythmActivity.java", "ReadingSummary.java" }) {
            StringBuilder b = new StringBuilder(); for (String l : T.text(s + f).split("\n")) if (!l.trim().startsWith("//") && !l.trim().startsWith("*")) b.append(l).append('\n');
            String t = b.toString().toLowerCase(java.util.Locale.UK); T.ok("never 'no early beats': " + f, !t.contains("no early beats") && !t.contains("no beats arrived"));
        }
        String g = T.text(s + "ActivityBefore151.java"); T.ok("ACTIVE: never on the main thread, reads only", g.contains("if (BaselineStore.onMainThread()) return false;") && !g.contains("execSQL") && !g.contains("insert") && !g.contains("= DayLog.db(") && g.contains("SQLiteDatabase.OPEN_READONLY"));
        T.ok("ACTIVE: installed where the analysis runs", T.text(s + "MainActivity.java").contains("ActivityBefore151.install(this);") && T.text(s + "NewLookActivity.java").contains("ActivityBefore151.install(this);") && T.text(s + "ReportActivity.java").contains("ActivityBefore151.install(this);"));
        T.ok("TAGAFTER: chips on the reading's page and in Readings", T.text(s + "ReportActivity.java").contains("TagChips151.row(this,") && T.text(s + "ReadingsActivity.java").contains("TagChips151.row(this,"));
        T.ok("ACTIVE: and where the first screen opens", T.text(s + "HealthActivity.java").contains("ActivityBefore151.install(this);"));
        for (String f : new String[] { "EcgBoard.java", "RhythmActivity.java", "StripActivity.java" }) T.ok(f + ": the beat marks of a stopped reading give no rate", T.text(s + f).contains("\"ecg-guard\""));
        T.ok("'Last ECG' is the newest reading, with or without a rate", !UpdateCheckTest.un151(T.text(s + "HealthActivity.java")).equals(T.text(s + "HealthActivity.java")) && !T.text(s + "HealthActivity.java").matches("(?s).*\\n +for \\(HealthModel.Reading q : d.readings\\) if \\(!\"-\".equals\\(q.hr\\)\\).*"));
        T.ok("no row says 'none early'", !T.text(s + "StripLandActivity.java").matches("(?s).*\\n +hc[^\\n]*none early.*"));
        T.ok("the guard runs at the end of every analysis", T.text(s + "EcgR16Analyzer.java").contains("HrGuards.apply(res, all);"));
        T.ok("guards failed: one log line", T.text("app/src/main/java/com/noop/mgecg/EcgR16Analyzer.java").contains("catch (Throwable e) { HrGuards.failed(e, all.size()); }") && T.text("app/src/main/java/com/noop/mgecg/HrGuards.java").split("MainActivity.appLog\\(", -1).length == 2);
    }
}
