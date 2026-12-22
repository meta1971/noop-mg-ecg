package com.noop.mgecg;

// FILE VERSION 0.150.0 (22 Dec 2026): (X1, X2, X3, X4, X5, VERSION) NEW. The guards of the six-lead items of 0.150.0 (agent B150SIX): (1) STRIP-BACK: every file the items touch, with its 0.150.0 lines out
//   (UpdateCheckTest.un150), equals git c524abf byte for byte (SHA-256); FILE VERSION 0.150.0 headers; every 0.150.0 tag in them is X1-X5 (VERSION in the test chain); the 0.150.0 lines send nothing to a strap,
//   use no network, write nothing; (2) X1 the shown QRS edges at 0.06, every other measure on the 0.12 edges (QT, T end, axes, angle, P wave identical to 0.12; PR ends at the shown onset), the card's typical errors (PTB-XL); a wider QRS than at 0.12 on a synthetic join; (3) X2 one QRS axis number (axisCard = SixWave's) in the
//   axis line, the headline and the history, the log keeps axisPqDeg; (4) X3 T axis / angle in the history rows and his own spread band (fewer than 8 runs, median +- 2 SD, outside, at most 20 runs);
//   (5) X4 the P-wave check (beyond +-90 degrees by more than its SD; good / fair only) and the lead III R-sign note above +30 degrees, the old line kept at or below +30, on a failed join and for lead I;
//   (6) X5 the angle's reference words by the sex set in the app. Synthetic data only.

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class Six150Test {
    private Six150Test() {}

    static final String SRC = "app/src/main/java/com/noop/mgecg/", TSRC = "app/src/test/java/com/noop/mgecg/";
    /** {file, SHA-256 at git c524abf (0.149.0)}: with UpdateCheckTest.un150 applied the file must equal it. */
    static final String[][] BASE_149 = {
        { SRC + "SixWave.java", "837f78f2d3c4433fa2ee615d004a3d40ba7f908058a40746aa926927004d2bd1" },
        { SRC + "LeadText.java", "55e92789dd12c00cee1875c371e8e90de05754651150c0071ccd99a3b0295ce5" },
        { SRC + "LeadHistory.java", "a5ff7e689c0a61f429f37014b9fd9d4d515f06a94584934d8f7396b650ae9bab" },
        { SRC + "LeadSheet.java", "27f9e264b1013e41f10529fb09052eedac8c56f21e3cdd05ae5b72aa93bfaa92" },
        { SRC + "SixLead.java", "cb4027d14c752c7b027cd792a922ed512831f15f02226d891bcc959b73711400" },
        { TSRC + "UpdateCheckTest.java", "5ca2f536e5a44b94a0316f0ad8a13e53d21bdfa716a87e63b5ade14f669e88c5" },
        { TSRC + "Pin166Test.java", "2094d2b3e7ff7256e9f1806f8f554b041b3f999bd5d3361dc8b0956391709c53" },
        { TSRC + "LeadBridgeTest.java", "e9f6a5f02db0d6de532f434f0d3faae228143cacdf6be6468f7e8e7546c7bfdc" },
    };
    static final String[] DENY = { "writeCharacteristic", "sendPuffinPayload", "sendZeroArg", "sendCommand", "send(0x", "execSQL", "insert(", "StrapRestart", "BluetoothGatt", "BluetoothAdapter", "android.permission",
            "SendGate.", "Protocol.", "putBlob", ".update(", "0x8E", "0x8F", "0x90", "(byte) 0x53", "java.net", "HttpURLConnection", "Socket", "openConnection", "FileOutputStream", ".edit()", "putInt(", "putBoolean(", "LeadStore.put" };

    static String sha(String s) throws Exception { return UpdateCheckTest.sha(s.getBytes(StandardCharsets.UTF_8)); }
    /** The code of every 0.150.0 line (tagged lines and block lines; not was-lines, not headers), comment-only lines dropped. */
    static String tagged(String t) {
        StringBuilder b = new StringBuilder(); boolean in = false;
        for (String l : t.split("\n", -1)) {
            if (l.startsWith("// FILE VERSION 0.150.0")) continue;
            if (l.matches("\\s*// 0\\.150\\.0 [A-Z0-9]+ begin\\s*")) { in = true; continue; }
            if (l.matches("\\s*// 0\\.150\\.0 [A-Z0-9]+ end\\s*")) { in = false; continue; }
            if (l.matches(".*      // 0\\.150\\.0 [A-Z0-9]+ \\(was\\)$")) continue;
            if (in || l.contains("// 0.150.0 ")) { String c = l; int k = c.indexOf("      // 0.150.0 "); if (k >= 0) c = c.substring(0, k); String s = c.trim(); if (s.startsWith("//") || s.startsWith("*") || s.startsWith("/*")) continue; b.append(c).append('\n'); }
        }
        return b.toString();
    }

    /** A packet of run L1: R (sigma 16 ms) of rAmp at the apex (pre 200), T (sigma 60 ms) of tAmp 300 ms after it, P (sigma 20 ms) of pAmp 200 ms before it; 120 beats 0.8 s apart. */
    static LeadPacket pk(String letter, double rAmp, double tAmp, double pAmp, double strapStart, long triAt) {
        LeadPacket p = new LeadPacket(); p.run = "L1"; p.letter = letter; p.role = TriGo.role("L1", letter); p.triAt = triAt; p.startMs = triAt + 400L; p.strapStart = strapStart; p.uvPerCount = 0.0636; p.fs = 500;
        p.pre = 200; p.avgUv = new float[576];
        for (int i = 0; i < 576; i++) { double dr = (i - 200) / 8.0, dt = (i - 350) / 30.0, dp = (i - 100) / 10.0; p.avgUv[i] = (float) (rAmp * Math.exp(-0.5 * dr * dr) + tAmp * Math.exp(-0.5 * dt * dt) + pAmp * Math.exp(-0.5 * dp * dp)); }
        p.beatS = new double[120]; for (int k = 0; k < 120; k++) p.beatS[k] = 1.0 + 0.8 * k;
        p.rSign = rAmp > 0 ? 1 : -1; p.hr = 75; p.cleanBeats = 118; p.noiseUv = 18; p.leadOnShare = 0.99;
        return p;
    }
    /** Two straps (A = lead I, C = lead III) for frontal QRS, T and P axes (degrees): each lead = amplitude x cos(axis - lead direction). */
    static LeadPacket[] run(double q, double t, double pw, long triAt) {
        double r = Math.toRadians(1.0);
        return new LeadPacket[] { pk("A", 1000 * Math.cos(q * r), 300 * Math.cos(t * r), 100 * Math.cos(pw * r), 1000.0, triAt),
                pk("C", 1000 * Math.cos((q - 120) * r), 300 * Math.cos((t - 120) * r), 100 * Math.cos((pw - 120) * r), 1000.0123, triAt) };
    }
    static boolean has(List<String> l, String s) { for (String x : l) if (x.contains(s)) return true; return false; }

    public static void main(String[] a) throws Exception {
        T.suite("Six150Test");
        // (1) strip-back, headers, tags, deny-list
        for (String[] f : BASE_149) T.eq(f[0] + " without its 0.150.0 lines = git c524abf (SHA-256)", f[1], sha(UpdateCheckTest.un150(T.text(f[0]))));
        for (String[] f : BASE_149) T.ok(f[0] + ": FILE VERSION 0.150.0 header", ("\n" + T.text(f[0])).contains("\n// FILE VERSION 0.150.0 (22 Dec 2026): ("));
        { java.util.regex.Pattern p = java.util.regex.Pattern.compile("// 0\\.150\\.0 ([A-Z0-9]+)"); StringBuilder bad = new StringBuilder();
          for (String[] f : BASE_149) { boolean test = f[0].startsWith(TSRC); java.util.regex.Matcher m = p.matcher(T.text(f[0])); while (m.find()) { String g = m.group(1); if (!(g.matches("X[1-5]") || (test && g.equals("VERSION")) || Build150Test.merged(f[0], g))) bad.append(' ').append(f[0]).append(':').append(g); } }      // INTEGRATE150: + the merge map's other items in a shared file
          T.eq("every 0.150.0 tag of these files is X1-X5 (VERSION only in the test chain; another item's where the 0.150.0 merge map names it)", "", bad.toString()); }
        for (String[] f : BASE_149) if (f[0].startsWith(SRC)) { String code = tagged(T.text(f[0])); for (String d : DENY) T.ok(f[0] + ": no 0.150.0 line holds '" + d + "'", !code.contains(d)); }
        T.ok("Six150Test is new and starts with its FILE VERSION 0.150.0 header", T.text(TSRC + "Six150Test.java").startsWith("package com.noop.mgecg;\n\n// FILE VERSION 0.150.0 (22 Dec 2026): "));
        T.eq("un149 calls un150 first", "a", UpdateCheckTest.un149("a\nb      // 0.150.0 X1"));
        T.eq("un150 restores a was-line", "x\n    old();\ny", UpdateCheckTest.un150("x\n    // was: old();      // 0.150.0 X2 (was)\n    neu();      // 0.150.0 X2\ny"));
        T.eq("the live R-sign rule is unchanged: lead III expected downward for this user", -1, SixLead.expectedSignForRole(TriGo.role("L1", "C")));
        T.eq("lead I expected upward", 1, SixLead.expectedSignForRole(TriGo.role("L1", "A")));

        // (2) X1
        T.ok("X1: KQ_ON = KQ_OFF = 0.06 (the shown QRS edges), KQ_REST = 0.12 (everything else)", SixWave.KQ_ON == 0.06 && SixWave.KQ_OFF == 0.06 && SixWave.KQ_REST == 0.12);
        T.eq("X1: the card's typical errors from PTB-XL (QT, QRS, angle, T axis, QRS axis, P axis, PR)", "16 11 12 10 8 11 13",
                String.format(Locale.US, "%.0f %.0f %.0f %.0f %.0f %.0f %.0f", SixWave.TYP_QT_MS, SixWave.TYP_QRS_MS, SixWave.TYP_ANGLE_DEG, SixWave.TYP_TAXIS_DEG, SixWave.TYP_QRSAXIS_DEG, SixWave.TYP_PAXIS_DEG, SixWave.TYP_PR_MS));
        long tri = 1766000000000L;
        LeadPacket[] his = run(10, 45, 60, tri);
        SixLead.Result rh = SixLead.join(his);
        T.ok("synthetic L1 join with waves", rh.ok && rh.waves != null && rh.waves.ok);
        double q06 = rh.waves.qrsMs, on06 = rh.waves.qrsOnMs;
        SixWave.KQ_ON = 0.12; SixWave.KQ_OFF = 0.12;
        SixLead.Result r12 = SixLead.join(his);
        SixWave.KQ_ON = 0.06; SixWave.KQ_OFF = 0.06;
        T.ok("X1: the QRS at 0.06 is wider than at 0.12 (" + q06 + " vs " + r12.waves.qrsMs + " ms) and starts no later", q06 > r12.waves.qrsMs && on06 <= r12.waves.qrsOnMs);
        T.ok("X1: the leads and the log axis do not depend on KQ", r12.axisPqDeg == rh.axisPqDeg && r12.rI == rh.rI);
        SixWave.Waves w6 = rh.waves, w12 = r12.waves;
        T.ok("X1: QT, QTc, T end and the single-lead QTs keep the 0.12 onset (as validated; ECGRDVQ)", w6.qtMs == w12.qtMs && w6.qtcFMs == w12.qtcFMs && w6.tEndMs == w12.tEndMs && java.util.Arrays.equals(w6.leadQtMs, w12.leadQtMs) && w6.qtMaxSingleMs == w12.qtMaxSingleMs);
        T.ok("X1: the axes and the angle keep the 0.12 edges", w6.qrsAxisDeg == w12.qrsAxisDeg && w6.tAxisDeg == w12.tAxisDeg && w6.pAxisDeg == w12.pAxisDeg && w6.angleDeg == w12.angleDeg && w6.qrsAxisSd == w12.qrsAxisSd);
        T.ok("X1: the P wave keeps its onset / end; PR ends at the shown QRS onset", w6.pOnMs == w12.pOnMs && w6.pDurMs == w12.pDurMs && Math.abs(w6.prMs - (w12.prMs - (w12.qrsOnMs - w6.qrsOnMs))) < 1e-9 && w6.qrsOnMs < w12.qrsOnMs && !Double.isNaN(w6.prMs));
        T.ok("X1: the single-lead QRS uses the shown edges", w6.leadQrsMs[0] > w12.leadQrsMs[0] && w6.leadOnMs[0] <= w12.leadOnMs[0]);

        // (3) X2
        T.near("X2: axisCard = SixWave's QRS axis", rh.waves.qrsAxisDeg, LeadText.axisCard(rh), 0.0);
        T.near("X2: the synthetic axis is about +10 degrees", 10, LeadText.axisCard(rh), 6);
        List<String> lines = LeadText.resultLines(his, rh);
        long ax = Math.round(rh.waves.qrsAxisDeg);
        T.ok("X2: the axis line shows SixWave's number (" + ax + ")", lines.contains("Axis in the frontal plane  ·  about " + ax + " degrees (approximate)"));
        T.ok("X2: the waves line shows the same number", has(lines, "  ·  QRS " + ax + "°"));
        T.ok("X2: the headline shows it", LeadText.headline(rh).endsWith("axis about " + ax + "°"));
        T.ok("X2: LEAD_JOIN keeps axisPqDeg in axis= and SixWave's in qrs_axis_w=", LeadText.joinLog("k", his, rh).contains(String.format(Locale.US, " axis=%.1f ", rh.axisPqDeg)) && LeadText.joinLog("k", his, rh).contains(String.format(Locale.US, " qrs_axis_w=%.1f ", rh.waves.qrsAxisDeg)));
        SixLead.Result nw = new SixLead.Result(); nw.axisPqDeg = 7.0; nw.axisDeg = -20.0;
        T.near("X2: without waves the card falls back to axisShown (axisPqDeg)", 7.0, LeadText.axisCard(nw), 0.0);
        nw.waves = new SixWave.Waves();
        T.near("X2: waves without a QRS axis: axisShown", 7.0, LeadText.axisCard(nw), 0.0);
        T.ok("X2: null result", Double.isNaN(LeadText.axisCard(null)));

        // (4) X3
        LeadPacket[] old = run(20, 50, 60, tri - 3600000L);
        List<LeadPacket> all = new ArrayList<>(); for (LeadPacket p : old) all.add(p); for (LeadPacket p : his) all.add(p);
        List<LeadHistory.Row> rows = LeadHistory.earlier(all, "L1", his[0].key(), LeadGains.runMs(his), LeadHistory.MAX_ROWS, null);
        T.eq("X3: one earlier run", 1, rows.size());
        LeadHistory.Row w0 = rows.get(0);
        T.ok("X3: the row carries SixWave's T axis and angle", w0.r != null && w0.r.waves != null && w0.tAxis == w0.r.waves.tAxisDeg && w0.angle == w0.r.waves.angleDeg && !Double.isNaN(w0.tAxis));
        T.near("X3 (X2): the row's axis is the card's", LeadText.axisCard(w0.r), w0.axis, 0.0);
        String head = LeadHistory.rowHead(w0);
        T.ok("X3: the row names the T axis and the QRS-T angle: " + head, head.contains(String.format(Locale.UK, "  ·  T axis %d°", Math.round(w0.tAxis))) && head.contains(String.format(Locale.UK, "  ·  QRS-T %d°", Math.round(w0.angle))));
        List<LeadHistory.Row> few = new ArrayList<>();
        for (int i = 0; i < 7; i++) { LeadHistory.Row w = new LeadHistory.Row(); w.r = new SixLead.Result(); w.axis = i; w.tAxis = 40; w.angle = 40 - i; few.add(w); }
        T.eq("X3: fewer than 8 runs: how many more", "Your own spread band (axis, T axis, QRS-T angle) needs 8 earlier L1 runs with these numbers; 7 so far.", LeadHistory.bandLine(LeadHistory.band(few, "L1"), rh));
        T.eq("X3: no earlier run: no line", "", LeadHistory.bandLine(LeadHistory.band(new ArrayList<LeadHistory.Row>(), "L1"), rh));
        List<LeadHistory.Row> ten = new ArrayList<>();
        for (int i = 0; i < 10; i++) { LeadHistory.Row w = new LeadHistory.Row(); w.r = new SixLead.Result(); w.axis = 2 * i; w.tAxis = 40 + (i % 2); w.angle = 30 + i; ten.add(w); }
        LeadHistory.Band b = LeadHistory.band(ten, "L1");
        double sd = 0; for (int i = 0; i < 10; i++) sd += (2 * i - 9.0) * (2 * i - 9.0); sd = Math.sqrt(sd / 9);
        T.ok("X3: the band = median +- 2 SD (n - 1) of the runs", b.n[0] == 10 && b.med[0] == 9.0 && Math.abs(b.sd[0] - sd) < 1e-9 && Math.abs(b.lo(0) - (9 - 2 * sd)) < 1e-9);
        SixLead.Result far = new SixLead.Result(); far.leads = new java.util.LinkedHashMap<String, float[]>(); far.leads.put("II", new float[1]); far.waves = new SixWave.Waves();
        far.waves.qrsAxisDeg = 60; far.waves.tAxisDeg = 40.5; far.waves.angleDeg = 34;
        String bl = LeadHistory.bandLine(b, far);
        T.ok("X3: the line: " + bl, bl.startsWith("Your usual on L1 (your 10 newest earlier runs; band = middle value ± 2 SD of your own runs): axis 9° (") && bl.contains("This run: axis 60°, T axis 41°, QRS-T angle 34°: outside your band for axis (a bigger change"));
        far.waves.qrsAxisDeg = 9;
        T.ok("X3: inside the band", LeadHistory.bandLine(b, far).endsWith(": inside your band."));
        List<LeadHistory.Row> many = new ArrayList<>(); for (int i = 0; i < 25; i++) { LeadHistory.Row w = new LeadHistory.Row(); w.r = new SixLead.Result(); w.axis = i; w.tAxis = 40; w.angle = 40; many.add(w); }
        T.eq("X3: at most BAND_RUNS (20) runs, the newest first", 20, LeadHistory.band(many, "L1").n[0]);
        T.ok("X3: LeadSheet builds the band for six-lead runs and shows it before the rows", T.text(SRC + "LeadSheet.java").contains("l.band150 = LeadHistory.bandLine(LeadHistory.band(LeadHistory.earlier(l.all, l.have.get(0).run, key, LeadGains.runMs(arr), LeadHistory.BAND_RUNS, null), l.have.get(0).run), l.r);")
                && T.text(SRC + "LeadSheet.java").contains("if (!l.band150.isEmpty()) col.addView(t(a, l.band150, 12.5f, INK, 400), lp(a, -1, -2, 4));"));

        // (5) X4
        T.ok("X4: his kind of run (QRS +10, P +60): no R-sign line, no P line", !has(rh.problems, "shows its R") && !has(rh.problems, "lead III's R points upward") && !has(rh.problems, "The P wave's frontal axis"));
        LeadPacket[] up = run(60, 60, 60, tri + 1000L);
        SixLead.Result ru = SixLead.join(up);
        T.ok("X4: QRS axis +60 (lead III R up): the card axis is above +30", ru.ok && LeadText.axisCard(ru) > 30);
        T.ok("X4: no false warning above +30: the R-sign line is a note", has(ru.problems, "Copy C (III): lead III's R points upward. The app expects it downward for you, but upward is normal with a frontal axis above +30° (this run: about ")
                && !has(ru.problems, "where downward is expected for this lead") && !has(ru.problems, "The P wave's frontal axis"));
        LeadPacket[] swap = run(170, 150, 120, tri + 2000L);      // the arms swapped: lead I upside down (axes 10 / 30 / 60 seen as 170 / 150 / 120)
        SixLead.Result rs = SixLead.join(swap);
        T.ok("X4: arms swapped: the P-wave line (P axis about +120)", has(rs.problems, "The P wave's frontal axis is ") && has(rs.problems, "the P points down in lead I, a sign of swapped arm straps or a clasp touched by the wrong hand"));
        T.ok("X4: lead I's general R-sign line stays as it was", has(rs.problems, "Copy A (I) shows its R downward where upward is expected for this lead"));
        SixWave.Waves pw = new SixWave.Waves(); pw.ok = true; pw.pAxisConf = "good";
        pw.pAxisDeg = 60; pw.pAxisSd = 3; T.eq("X4: P +60: nothing", "", SixLead.pCheck(pw));
        pw.pAxisDeg = 10; T.eq("X4: P +10 (normal in men 50-59: +3..+81): nothing", "", SixLead.pCheck(pw));
        pw.pAxisDeg = -20; T.eq("X4: P -20: nothing (the 'below +30' limit is not used)", "", SixLead.pCheck(pw));
        pw.pAxisDeg = 95; pw.pAxisSd = 8; T.eq("X4: P +95 with SD 8: inside +-90 + SD, nothing", "", SixLead.pCheck(pw));
        pw.pAxisDeg = 105; pw.pAxisSd = 8; T.ok("X4: P +105 with SD 8: the line", SixLead.pCheck(pw).startsWith("The P wave's frontal axis is 105°: the P points down in lead I"));
        pw.pAxisDeg = -110; pw.pAxisConf = "fair"; T.ok("X4: P -110 (fair): the line", SixLead.pCheck(pw).startsWith("The P wave's frontal axis is -110°"));
        pw.pAxisConf = "low"; T.eq("X4: a low-confidence P axis: nothing", "", SixLead.pCheck(pw));
        pw.pAxisConf = "good"; pw.pAxisDeg = Double.NaN; T.eq("X4: no P axis (irregular rhythm / no P): nothing", "", SixLead.pCheck(pw));
        T.eq("X4: no waves: nothing", "", SixLead.pCheck(null));
        SixLead.Result m = new SixLead.Result(); m.ok = true; m.leads = new java.util.LinkedHashMap<String, float[]>(); m.leads.put("II", new float[1]); m.waves = new SixWave.Waves(); m.waves.qrsAxisDeg = 25;
        m.problems = new ArrayList<String>(); m.problems.add("first"); m.problems.add("Copy C (III) shows its R upward where downward is expected for this lead: check which strap is where and which hand touches the clasp."); m.rSignIii150.add(1);
        SixLead.placement150(m);
        T.eq("X4: card axis +25 (at or below +30): the old line is kept as it was", "Copy C (III) shows its R upward where downward is expected for this lead: check which strap is where and which hand touches the clasp.", m.problems.get(1));
        m.waves.qrsAxisDeg = 45; SixLead.placement150(m);
        T.ok("X4: card axis +45: reworded in place", m.problems.size() == 2 && m.problems.get(1).startsWith("Copy C (III): lead III's R points upward.") && m.problems.get(1).contains("(this run: about 45°)"));
        SixLead.Result bad = new SixLead.Result(); bad.ok = false; bad.problems = new ArrayList<String>(); bad.problems.add("x shows its R upward where downward is expected for this lead"); bad.rSignIii150.add(0);
        SixLead.placement150(bad); T.eq("X4: a failed join keeps its lines", "x shows its R upward where downward is expected for this lead", bad.problems.get(0));
        T.ok("X4: join calls placement150 after joinInto, inside a catch", T.text(SRC + "SixLead.java").contains("        try { placement150(r); } catch (Throwable ignored) { }      // 0.150.0 X4"));

        // (6) X5
        T.ok("X5: men (INTEGRATE150: T P2-6 wording)", SixWave.angleRef(1).contains("men under 73° in 95 of 100 (sex as set in the app)") && !SixWave.angleRef(1).contains("women under 67°"));      // INTEGRATE150: the PTB-XL clause says "men and women alike"; was: !contains("women")
        T.ok("X5: women (INTEGRATE150: T P2-6 wording)", SixWave.angleRef(2).contains("women under 67° in 95 of 100 (sex as set in the app)"));
        T.ok("X5: not known: both", SixWave.angleRef(0).contains("under 73° (men) or 67° (women) in 95 of 100"));
        T.ok("X5: ARIC, 100 or more abnormal, frontal, not a diagnosis", SixWave.angleRef(1).startsWith("usual in a general population aged 45 to 64 (ARIC study): ") && SixWave.angleRef(1).contains("100° or more is abnormal on a 12-lead ECG") && SixWave.angleRef(1).contains("frontal angle") && SixWave.angleRef(1).endsWith("not a diagnosis."));
        int was = SixWave.SEX;
        SixWave.SEX = 2; T.ok("X5: the card's angle line follows SixWave.SEX", has(SixWave.lines(his, rh), "QRS-T angle (frontal)  ·  ") && has(SixWave.lines(his, rh), "women under 67°"));      // INTEGRATE150: T P2-6 wording (was "women: under 67°")
        SixWave.SEX = 1; T.ok("X5: men on the card", has(SixWave.lines(his, rh), "men under 73°") && !has(SixWave.lines(his, rh), "45-60°"));
        SixWave.SEX = was;
        T.ok("X5: LeadSheet.load reads the sex from HrProfile before any card line", T.text(SRC + "LeadSheet.java").contains("        try { if (app != null) SixWave.SEX = HrProfile.male(app) ? 1 : 2; } catch (Throwable ignored) { }      // 0.150.0 X5"));
        System.exit(T.done());
    }
}
