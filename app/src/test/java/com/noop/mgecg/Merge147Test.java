package com.noop.mgecg;

// FILE VERSION 0.147.0 (19 Dec 2026): (MERGE) NEW. The NEEDS items applied when fixC, fixB, fixA and fixD were merged into b147 (one method per item): FIX-C's HealthActivity trust
//   wiring (settled rule with motion, left-out footnote, effort note), FIX-B's ReadingsData markLab147, CrossChecks event 118 placeholders, Labels / MainActivity result-5 label and the
//   one verdict-time figure, NewLookActivity's latched verdict, OwnRange's PDF history through LabMark, EcgOpinion's QTc sentence, TrendText's lab note; FIX-A's LeadPull CrashLog line
//   and ChargeLog state names. Synthetic data only (temporary report files with made-up times and values).

// FILE VERSION 0.148.0 (21 Dec 2026): (C) renewed on purpose: the strap's display labels are the IFU-aligned words of StrapWords.label (0.148.0 C); label147 / display147 / category() and their own checks unchanged. The source checks (code()) read each file with its 0.148.0 lines out (UpdateCheckTest.un148): they pin the 0.147.0 lines; 0.148.0's own suites pin the new ones.      // (after the earlier headers: an older suite checks the file starts with its own)
// FILE VERSION 0.149.0 (21 Dec 2026): (Q) renewed on purpose: EcgOpinion.QTC_CHEST147's words (the strap / chest-strap QT gap depends on how the T end is measured; was 'the strap reads 15 to 26 ms longer').      // (after the earlier headers: an older suite checks the file starts with its own)
import java.io.File;
import java.io.FileOutputStream;
import java.util.Map;

public final class Merge147Test {
    private Merge147Test() {}

    static final String SRC = "app/src/main/java/com/noop/mgecg/";

    /** The file without its comment-only lines (was-lines, FILE VERSION headers). */
    // was: static String code(String f) throws Exception { return T.text(SRC + f).replaceAll("(?m)^\\s*//.*$", ""); }      // 0.148.0 C (was)
    static String code(String f) throws Exception { return UpdateCheckTest.un148(T.text(SRC + f)).replaceAll("(?m)^\\s*//.*$", ""); }      // 0.148.0 C

    public static void main(String[] a) throws Exception {
        T.suite("Merge147Test");
        trust();
        readings();
        crossChecks();
        labels();
        mainActivity();
        newLook();
        ownRange();
        opinion();
        trendText();
        fixA();
        owedVerdict();
        System.exit(T.done());
    }

    /** FIX-C NEEDS 1-5: HealthActivity uses the Data forms of the settled rule (motion and C1 known), the left-out footnote, the effort note. */
    static void trust() throws Exception {
        HealthModel.Data d = new HealthModel.Data(); d.nowTs = 1_797_000_000L; d.nowSinceLock = 20; d.nowDyn60 = 0.01; d.nowLockRun = -1;
        T.eq("Data form: lost 20 s with a still wrist = normal, named", "  \u00b7  pulse lock lost 20 s, wrist still", HealthModel.trustTag(d));
        T.eq("the one-argument (D1-call) form knows no motion: estimate", "  \u00b7  estimate", HealthModel.trustTag(20));
        d.nowDyn60 = 0.2;
        T.eq("Data form: lost 20 s while moving = estimate", "  \u00b7  estimate", HealthModel.trustTag(d));
        d.nowSinceLock = 45; d.nowDyn60 = 0.01;
        T.ok("grey: lost 45 s with a still wrist is not grey (level 0); the time-only form would grey it", !HealthModel.greyHr(d, false, 0L) && HealthModel.greyHr(45, false, 0L, d.nowTs));
        d.nowDyn60 = 0.2;
        T.ok("grey: lost 45 s while moving is grey", HealthModel.greyHr(d, false, 0L));
        T.eq("live tag only when the record is within 60 s of the live sample", "", HealthModel.liveTrustTag(d, (d.nowTs + 61) * 1000L));
        d.nowSinceLock = 0; d.nowLockRun = 3; d.nowDyn60 = 0.2;
        T.eq("C1: just re-locked while moving", "  \u00b7  estimate, pulse lock just regained", HealthModel.trustTag(d));
        String ha = code("HealthActivity.java");
        T.ok("HealthActivity: the three calls take Data, no D1 call on a code line", ha.contains("HealthModel.trustTag(d);") && ha.contains("HealthModel.liveTrustTag(d, s.ms)") && ha.contains("return HealthModel.greyHr(d, live, live ? s.ms : 0L);")
                && !ha.contains("trustTag(d.nowSinceLock") && !ha.contains("liveTrustTag(d.nowSinceLock") && !ha.contains("greyHr(d.nowSinceLock"));
        int n = 0, k = -1; while ((k = ha.indexOf("HealthModel.leftOutNote(d.hr24LeftOutS)", k + 1)) >= 0) n++;
        T.eq("S4: the left-out note at the three places (Heart page 24 h, its rows, Today's card)", 3, n);
        T.eq("S4 note words", "10 min of estimates left out|2.5 h of estimates left out|", HealthModel.leftOutNote(600) + "|" + HealthModel.leftOutNote(9000) + "|" + HealthModel.leftOutNote(0));
        String eff = ""; for (String l : ha.split("\n")) if (l.contains("note(c, \"Effort = 21 x (1 - e^(-load / 150))")) { int t = l.indexOf("      // 0.147.0 "); eff = t > 0 ? l.substring(0, t) : l; }
        T.ok("S3: the effort note no longer says 'as on the Activity screen' and names its own rule", !eff.isEmpty() && !eff.contains("as on the Activity screen") && eff.contains("zoned at its heart rate minus 24 (this effort rule's walking correction; in practice the pulse lock is lost while walking"));
    }

    /** FIX-B NEEDS ReadingsData: markLab147 between the Baseline reading and stamp(). */
    static void readings() throws Exception {
        String rd = code("ReadingsData.java");
        int br = rd.indexOf("Baseline.Reading br = bs.get(ts);"), mk = rd.indexOf("ReadingsIndex.markLab147(it, br);"), st = rd.indexOf("out.add(ReadingsIndex.stamp(it, tz));");
        T.ok("ReadingsData: markLab147 after the Baseline reading, before stamp()", br > 0 && mk > br && st > mk);
        ReadingsIndex.Item it = new ReadingsIndex.Item(); Baseline.Reading r = new Baseline.Reading(); r.excl = "test signal (HRV 1 ms over 40 beat pairs)";
        ReadingsIndex.markLab147(it, r);
        T.ok("a test-signal reading goes to the Lab shelf, badge LAB", it.kind == ReadingsIndex.LAB && "LAB".equals(it.code) && it.labWhy.startsWith("test signal"));
        ReadingsIndex.Item it2 = new ReadingsIndex.Item(); ReadingsIndex.markLab147(it2, new Baseline.Reading()); ReadingsIndex.markLab147(it2, null);
        T.ok("no reason / no Baseline reading: stays ordinary", it2.kind == ReadingsIndex.ORDINARY);
    }

    static byte[] inner118(int len, int e, int end) { byte[] b = new byte[len]; b[0] = 2; b[17] = (byte) (e & 0xFF); b[18] = (byte) ((e >> 8) & 0xFF); if (len >= 40) b[39] = (byte) end; return b; }

    /** FIX-B NEEDS CrossChecks (M3): no event 118 fill value in the notes; our own p2p kept. */
    static void crossChecks() throws Exception {
        double[] mf = new double[ProAnalysis.PRE + 60]; mf[ProAnalysis.PRE] = 600; mf[ProAnalysis.PRE + 10] = -200;      // a beat: R 600, S -200 -> p2p 800
        Map<String, String> ok = CrossChecks.ev118(inner118(40, 700, 2), mf);
        T.ok("complete window, real E: ev118_E, our p2p, E_pred, residual", "700".equals(ok.get("ev118_E")) && "800".equals(ok.get("our_p2p_uV")) && ok.containsKey("E_pred") && ok.containsKey("E_resid_pct") && !ok.containsKey("ev118_skipped"));
        Map<String, String> st = CrossChecks.ev118(inner118(40, 0x8000, 0), mf);
        T.ok("stopped window (b39 0, E 0x8000): no ev118_E, no residual, our p2p kept", "stopped".equals(st.get("ev118_skipped")) && !st.containsKey("ev118_E") && !st.containsKey("E_resid_pct") && "800".equals(st.get("our_p2p_uV")));
        T.eq("failed window (b39 3)", "failed", CrossChecks.ev118(inner118(40, 0x7FFF, 3), mf).get("ev118_skipped"));
        for (int e : new int[] { 0x7FFF, 0x8000, 0xFFFF }) T.eq("complete window with placeholder E " + Integer.toHexString(e), "placeholder_E", CrossChecks.ev118(inner118(40, e, 2), mf).get("ev118_skipped"));
        T.eq("an older 31-byte payload counts as complete (as StrapBeatCheck.Ev118.done)", "700", CrossChecks.ev118(inner118(31, 700, 0), mf).get("ev118_E"));
        String cc = code("CrossChecks.java");
        T.ok("ev118Window: C / D and the E / C / D ratios only from a real complete window", cc.contains("if (real147) { m.put(\"ev118_C\", String.valueOf(C)); m.put(\"ev118_D\", String.valueOf(D)); }") && cc.contains("if (real147) { m.put(\"ev118_E_over_mean\"")
                && cc.contains("if (real147) { m.put(\"ev118_C_over_min\"") && !cc.contains("m.put(\"ev118_C\", String.valueOf(C)); m.put(\"ev118_D\", String.valueOf(D)); m.put(\"ev118_n1\""));
    }

    /** FIX-B NEEDS Labels (TN, T6) + FIX-A M6: one result-5 label, one verdict-time figure. */
    static void labels() throws Exception {
        T.eq("code 0: the one verdict-time figure", "The strap's rhythm check did not finish: it needs " + StrapVerdict.VERDICT_TIME + ".", Labels.strapCheck(0, 70, 0));
        // was: T.ok("result 5 at 100-150 and 151-200 bpm: High heart rate (readable)", Labels.strapCheck(5, 120, 0).startsWith("High heart rate (readable) (the strap's own check, heart rate 120 bpm)") && Labels.strapCheck(5, 170, 0).startsWith("High heart rate (readable) ("));      // 0.148.0 C (was)
        T.ok("result 5: 'High heart rate, AFib not detected' at 100-150, 'AFib not checked (rate too high)' at 151-200 (0.148.0 C)", Labels.strapCheck(5, 120, 0).startsWith("High heart rate, AFib not detected (the strap's own check, heart rate 120 bpm)") && Labels.strapCheck(5, 170, 0).startsWith("High heart rate, AFib not checked (rate too high) ("));      // 0.148.0 C
        // was: T.ok("result 4 keeps the strap's label; result 1 unchanged", Labels.strapCheck(4, 120, 0).startsWith("AFib with high heart rate (") && Labels.strapCheck(1, 64, 0).startsWith("Sinus rhythm ("));      // 0.148.0 C (was)
        T.ok("result 4 at 100-150: 'Possible AFib, high heart rate' (0.148.0 C: the IFU hedge); result 1 unchanged", Labels.strapCheck(4, 120, 0).startsWith("Possible AFib, high heart rate (") && Labels.strapCheck(1, 64, 0).startsWith("Sinus rhythm ("));      // 0.148.0 C
        String lb = code("Labels.java");
        T.ok("result-code list: '5 high heart rate (readable)'; strapCheck through label147", lb.contains("4 possible AFib, 5 high heart rate (readable), 6 inconclusive.") && lb.contains("return StrapVerdict.label147(code, hr) + \" (the strap's own check")
                && !lb.contains("return StrapVerdict.category(code, hr) + \" (the strap's own check"));
        T.ok("Explain's result card, EcgPage's no-verdict line and Labels share VERDICT_TIME", T.text(SRC + "Explain.java").contains("it needs \" + StrapVerdict.VERDICT_TIME + \".\"}") && T.text(SRC + "EcgPage.java").contains("\"(the strap needs \" + StrapVerdict.VERDICT_TIME + \")\""));
    }

    /** FIX-B NEEDS MainActivity: the live verdict line shows the one result-5 label; strapCategory keys unchanged; 'strap' for the device. */
    static void mainActivity() throws Exception {
        String ma = code("MainActivity.java");
        T.ok("shown147: result 5 at 100-200 bpm = HIGH_READABLE, shown and coloured from it", ma.contains("String shown147 = ecgStrapResult == 5 && hrForScreen >= 100 && hrForScreen <= 200 ? StrapVerdict.HIGH_READABLE : cat;")
                && ma.contains("String color = shown147.contains(\"AFib\") ? \"#FF5555\" :") && ma.contains(".append(shown147).append(\"</font></b><br><small>code \")"));
        T.ok("strapCategory keys unchanged (session file 'category', the STRAP_VERDICT log)", MainActivity.strapCategory(5, 120).equals("High heart rate (no AFib)") && ma.contains("strapCategory(ecgStrapResult, hrShown));"));
        T.ok("'Strap-reported', no 'Band-reported' on a code line", ma.contains("Strap-reported, not a diagnosis.") && !ma.contains("Band-reported"));
    }

    /** FIX-B NEEDS NewLookActivity (S10): the latched verdict stays after a contact break. */
    static void newLook() throws Exception {
        String nl = code("NewLookActivity.java");
        T.ok("NewLookActivity uses EcgPage.liveVerdict147 with Live500's latch", nl.contains("int[] lv147 = EcgPage.liveVerdict147(pr, cd, Live500.lastAvgHr, Live500.lastMask, Live500.verdictMs, Live500.verdictCode, Live500.verdictHr, Live500.verdictMask);")
                && nl.contains("if (lv147 != null && !(cd != 0 && pr == 100))"));
        int[] v = EcgPage.liveVerdict147(255, 0, 0, 0, 5000L, 1, 64, 5);
        T.ok("after a contact break (progress 255, code 0) the latched verdict {1, 64, 5}", v != null && v[0] == 1 && v[1] == 64 && v[2] == 5);
        T.ok("no verdict yet: null", EcgPage.liveVerdict147(40, 0, 0, 0, 0L, 0, 0, 0) == null);
    }

    static void report(File dir, long ts, String grade, double hr, double hrv, Integer pairs) throws Exception {
        String h = "<html><head><meta name=\"ecg-grade\" content=\"" + grade + "\"><meta name=\"ecg-hr\" content=\"" + hr + "\"><meta name=\"ecg-hrv\" content=\"" + hrv + "\">"
                + (pairs == null ? "" : "<meta name=\"ecg-hrvn\" content=\"" + pairs + "\">") + "</head><body>synthetic</body></html>";
        FileOutputStream o = new FileOutputStream(new File(dir, "ecg_report_" + ts + ".html")); try { o.write(h.getBytes("UTF-8")); } finally { o.close(); }
    }

    /** FIX-B NEEDS OwnRange (M1): the PDF's history path leaves out what LabMark leaves out, and says how many. */
    static void ownRange() throws Exception {
        File dir = new File(System.getProperty("java.io.tmpdir"), "merge147_own_" + System.nanoTime()); dir.mkdirs();
        try {
            long base = 1797500000L;                                                       // 17 Dec, outside every block
            for (int i = 0; i < 6; i++) report(dir, base + i * 3600L, "A", 60 + i, 20 + i, 40);
            report(dir, 1795725420L + 600L, "A", 90, 5, 40);                                 // 26 Nov lab block
            report(dir, base + 30 * 3600L, "B", 75, 1.0, 45);                                // test signal: 1 ms over 45 pairs
            report(dir, base + 31 * 3600L, "B", 76, 1.0, 10);                                // 1 ms over 10 pairs: not a test signal (too few)
            report(dir, base + 32 * 3600L, "C", 77, 30, 40);                                 // grade C: never counted
            OwnRange.Hist h = OwnRange.load(dir, "");
            T.eq("history: 7 readings kept (6 + the 10-pair one), 2 left out by LabMark, grade C skipped", "7/7/2", h.files + "/" + h.hr.size() + "/" + h.labOut);
            T.ok("the lab-block and test-signal readings are not in the heart rate list", !h.hr.contains(90.0) && !h.hr.contains(75.0) && h.hr.contains(76.0));
            String card = OwnRange.card(65, 22, Double.NaN, Double.NaN, Double.NaN, h, null);
            T.ok("the card says 2 earlier readings are left out", card.contains("2 earlier readings are left out: lab, rig or test-signal readings, or readings that were not yours."));
            OwnRange.Hist h0 = new OwnRange.Hist();
            T.ok("no lab reading: no such line", !OwnRange.card(65, 22, Double.NaN, Double.NaN, Double.NaN, h0, null).contains("left out: lab"));
        } finally { File[] fs = dir.listFiles(); if (fs != null) for (File f : fs) f.delete(); dir.delete(); }
    }

    /** FIX-B NEEDS EcgOpinion (optional): the QTc chest-strap sentence. */
    static void opinion() throws Exception {
        // was: T.ok("QTC_CHEST147: 15 to 26 ms longer than a chest strap; may be the method", EcgOpinion.QTC_CHEST147.contains("15 to 26 ms longer than a chest strap (Polar H10)") && EcgOpinion.QTC_CHEST147.contains("may be the method"));      // 0.149.0 Q (was)
        T.ok("QTC_CHEST147 (0.149.0 Q): the strap / chest-strap QT gap depends on how the T end is measured, which is closer to a 12-lead is not known; may be the method", EcgOpinion.QTC_CHEST147.contains("(Polar H10)") && EcgOpinion.QTC_CHEST147.contains("depends on how the end of the T wave is measured") && EcgOpinion.QTC_CHEST147.contains("closer to a hospital 12-lead ECG is not known") && EcgOpinion.QTC_CHEST147.contains("may be the method") && !EcgOpinion.QTC_CHEST147.contains("15 to 26"));      // 0.149.0 Q: renewed on purpose (the 15-26 ms claim depended on the delineator, agent ECGDELIN G)
        T.ok("the QTc item appends it after the 'compared as' sentence", code("EcgOpinion.java").contains("base += QTC_CHEST147;"));
    }

    /** FIX-B NEEDS TrendText (optional): the lab / test readings left out of a series. */
    static void trendText() throws Exception {
        TrendSeries.Series s = new TrendSeries.Series("ECG heart rate", "bpm", "ECG", 0, 0, 0, 1.0, 1.0, true);
        T.eq("no lab reading: no line", "", TrendText.labLine(s));
        s.labOut = 1; T.ok("one", TrendText.labLine(s).startsWith("1 lab or test reading is left out"));
        s.labOut = 4; T.ok("several", TrendText.labLine(s).startsWith("4 lab or test readings are left out"));
        T.eq("null series", "", TrendText.labLine(null));
        T.ok("TrendsScreen.notesOf adds it after the sensor-chip line", code("TrendsScreen.java").indexOf("TrendText.labLine(s)") > code("TrendsScreen.java").indexOf("TrendText.afeLine(s)"));
    }

    /** FIX-D 'still owed' (FIX-B): StrapVerdict.category at the heart-rate edges of codes 1 / 3 / 4 / 5, and label147 (result 5 readable iff the HR byte is 100-200). */
    static void owedVerdict() {
        int[] hrs = { 50, 51, 99, 100, 150, 151, 200, 201 };
        String[][] want = {
            { "Unreadable", "Sinus rhythm", "Sinus rhythm", "Unreadable", "Unreadable", "Unreadable", "Unreadable", "Unreadable" },                                                         // code 1
            { "Low heart rate", "Unreadable", "Unreadable", "Unreadable", "Unreadable", "Unreadable", "Unreadable", "Unreadable" },                                                        // code 3
            { "Unreadable", "Possible AFib", "Possible AFib", "AFib with high heart rate", "AFib with high heart rate", "High heart rate", "High heart rate", "Unreadable" },               // code 4
            { "Unreadable", "Unreadable", "Unreadable", "High heart rate, no AFib detected", "High heart rate, no AFib detected", "High heart rate", "High heart rate", "Unreadable" } };   // code 5
        int[] codes = { 1, 3, 4, 5 };
        for (int c = 0; c < 4; c++) for (int h = 0; h < hrs.length; h++) T.eq("category(" + codes[c] + ", " + hrs[h] + ")", want[c][h], StrapVerdict.category(codes[c], hrs[h]));
        T.eq("label147 result 5 at 99 / 100 / 150 / 151 / 200 / 201", "Unreadable|High heart rate (readable)|High heart rate (readable)|High heart rate (readable)|High heart rate (readable)|Unreadable",
                StrapVerdict.label147(5, 99) + "|" + StrapVerdict.label147(5, 100) + "|" + StrapVerdict.label147(5, 150) + "|" + StrapVerdict.label147(5, 151) + "|" + StrapVerdict.label147(5, 200) + "|" + StrapVerdict.label147(5, 201));
        T.eq("label147 keeps result 4's labels (151 bpm: the strap's 'High heart rate')", "AFib with high heart rate|High heart rate", StrapVerdict.label147(4, 120) + "|" + StrapVerdict.label147(4, 160));
        T.eq("category: 6 inconclusive, 2 and 0 unreadable", "Inconclusive|Unreadable|Unreadable", StrapVerdict.category(6, 70) + "|" + StrapVerdict.category(2, 70) + "|" + StrapVerdict.category(0, 70));
    }

    /** FIX-A NEEDS LeadPull (CRASHLOG) and ChargeLog (C3). */
    static void fixA() throws Exception {
        T.ok("LeadPull.onCreate installs CrashLog in a try and still returns true", code("LeadPull.java").contains("@Override public boolean onCreate() { try { CrashLog.install(getContext()); } catch (Throwable ignored) { } return true; }"));
        T.ok("LeadPull: still no URI grant", !code("LeadPull.java").contains("grantUriPermission"));
        String cl = code("ChargeLog.java");
        T.ok("ChargeLog: event 117 states as StrapEvents.chargeStateName", cl.contains("(0 off or paused, 2 constant current, 3 constant voltage, 4 done)") && !cl.contains("2 started, 3 later phase")
                && StrapEvents.chargeStateName(2).equals(" (constant current)") && StrapEvents.chargeStateName(3).equals(" (constant voltage)") && StrapEvents.chargeStateName(4).equals(" (done)"));
    }
}
