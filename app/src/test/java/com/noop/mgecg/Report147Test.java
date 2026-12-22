package com.noop.mgecg;

// FILE VERSION 0.147.0 (19 Dec 2026): (T2, V1) NEW. T2: the report's PR lines carry '(the wrist lead reads PR short; a chest strap reads the same)' and the strap HRV line 'agrees with a chest
//   strap within about 1 ms on clean readings'. V1: a SYNTHETIC reading whose R16 progress resets before the verdict: progressReset true (and false without the reset, after the verdict,
//   on missing records), the 118 / 119 rows labelled 'first 30-s window' and the verdict / HRV rows 'last 30 s before the verdict' (never both in one line), the mixing rows named, our beats
//   counted only over the 118 window (the first 30 records from the first quality > 0 record when B is unknown), the strap card text. Synthetic data only.
// FILE VERSION 0.149.0 (21 Dec 2026): (Q) renewed on purpose (the coordinator's Q3 text sweep): the QT note's new words; the 0.147.0 QT row is looked for with the 0.149.0 lines out.

import java.util.List;

public final class Report147Test {
    private Report147Test() {}

    static final String SRC = "app/src/main/java/com/noop/mgecg/";

    /** Progress 0, then rising 3.4 a record to 100 at the verdict record, records 0-4 quality 0. With reset: the progress falls to 0 at record 20 and climbs again. */
    static int[][] reading(boolean reset, int records) {
        int[] prog = new int[records], res = new int[records], cnt = new int[records], q = new int[records];
        int start = 11, p = 0, verdict = -1;
        for (int k = 0; k < records; k++) {
            cnt[k] = 500; q[k] = k < 5 ? 0 : 3;
            if (k >= start && verdict < 0) { p = Math.min(100, p + 4); if (reset && k == 20) p = 0; prog[k] = p; if (p == 100) verdict = k; }
            else if (verdict >= 0) prog[k] = 100;
            res[k] = verdict >= 0 ? 1 : 0;
        }
        return new int[][] { prog, res, cnt, q, { verdict } };
    }

    public static void main(String[] a) throws Exception {
        T.suite("Report147Test");
        t2();
        v1();
        System.exit(T.done());
    }

    static void t2() throws Exception {
        String er = T.text(SRC + "EcgReport.java");
        T.ok("T2: the parameter table's PR interval row carries it", er.contains("\"typical error 10 ms, but about one in four values is off by more than 20 ms \" + PR_WRIST_NOTE + \". \" + P_LEAD_TIP));      // 0.147.0 T2"));
        T.ok("T2: the times table's PR row carries it", er.contains("b.append(bt(\"PR\", s.prOk ? f0(s.prMs) + \" &plusmn;\" + f0(s.prHwMs) : no, \"typical error 10 ms \" + PR_WRIST_NOTE));      // 0.147.0 T2"));
        T.eq("T2: the PR words (audit text)", "(PR probably reads short on the wrist lead; a chest strap reads it short too)", EcgReport.PR_WRIST_NOTE);
        // was: T.ok("T2: the QT note on both QT rows", er.contains("qtBasis + \"; \" + QT_WRIST_NOTE));      // 0.147.0 T2") && er.contains("\"typical error 12 ms; \" + QT_WRIST_NOTE));      // 0.147.0 T2") && EcgReport.QT_WRIST_NOTE.equals("the wrist lead reads QT about 15-25 ms longer than a chest strap"));      // 0.149.0 Q (was)
        T.ok("T2: the QT note on both QT rows", er.contains("qtBasis + \"; \" + QT_WRIST_NOTE));      // 0.147.0 T2") && UpdateCheckTest.un149(er).contains("\"typical error 12 ms; \" + QT_WRIST_NOTE));      // 0.147.0 T2") && er.contains("\"median error about 11 ms, about 1 in 10 readings more than 50 ms off; \" + QT_WRIST_NOTE));      // 0.149.0 Q") && EcgReport.QT_WRIST_NOTE.startsWith("the gap to a chest strap's QT depends on how the end of the T wave is measured"));      // 0.149.0 Q: renewed on purpose (Q3 text sweep): the QT note's new words
        T.ok("T2: the strap-HRV caption is HRV_RULE", er.contains("b.append(\"<p class=\\\"cap\\\">The strap's HRV is \" + StrapBeatCheck.HRV_RULE + \".</p>\");"));
        T.ok("T2: HRV_RULE words", StrapBeatCheck.HRV_RULE.startsWith("the RMSSD of the last 31 beat intervals the strap kept, rounded; a new value every 15 beats; the first after about 31 beats;") && StrapBeatCheck.HRV_RULE.endsWith("within about 1 ms on clean readings"));
        for (String fn : new String[] { "EcgReport.java", "StrapDecode.java", "StrapTrust.java", "MetricMeaning.java", "MainActivity.java", "EcgPage.java", "StrapBeatCheck.java" }) {
            StringBuilder code = new StringBuilder(); for (String l : T.text(SRC + fn).split("\n")) { String x = l.trim(); if (x.startsWith("//") || x.startsWith("*") || x.startsWith("/*")) continue; code.append(l).append('\n'); }
            String c = code.toString();
            T.ok("T2: " + fn + ": no superseded strap-HRV rule text in code", !c.contains("31 adjacent-pair") && !c.contains("B + 32 + D119") && !c.contains("31st adjacent pair") && !c.contains("31st ADJACENT PAIR") && !c.contains("HRV SO FAR") && !c.contains("about the last 45 s"));
        }
        T.ok("T2: MetricMeaning's PR range tells the same story", T.text(SRC + "MetricMeaning.java").contains("PR probably reads short on the wrist lead (a chest strap reads it short too): lead I through this strap"));
        StrapTrust.In tin = new StrapTrust.In(); tin.hrvByte = 37;
        T.ok("T2: StrapTrust's released line uses HRV_RULE", StrapTrust.hrvText(tin, new StrapTrust.Verdict()).startsWith("37 ms: the RMSSD of the last 31 beat intervals the strap kept"));
        T.ok("T2: StrapDecode's released row uses HRV_RULE", StrapDecode.hrvRows(42, null, null, null, 60).get(0)[1].startsWith("42 ms (the RMSSD of the last 31"));
        StrapBeatCheck.Result r = new StrapBeatCheck.Result(); r.strapRmssd = 41;
        String hrv = row(StrapBeatCheck.rows(r), "Strap HRV (bytes 29-30, RMSSD), last 30 s before the verdict");
        T.eq("T2: the strap HRV line", "41 ms; agrees with a chest strap within about 1 ms on clean readings", hrv);
        r.strapRmssd = -1;
        T.eq("T2: no note when the strap released no HRV", "not released (65535; why: see below)", row(StrapBeatCheck.rows(r), "Strap HRV (bytes 29-30, RMSSD), last 30 s before the verdict"));
    }

    static String row(List<String[]> rows, String label) { for (String[] r : rows) if (r[0].equals(label)) return r[1]; return null; }

    static void v1() throws Exception {
        int[][] w = reading(true, 70), n = reading(false, 70);
        T.ok("V1: the synthetic readings reach a verdict (" + w[4][0] + " / " + n[4][0] + ")", w[4][0] > 0 && n[4][0] > 0 && w[4][0] > n[4][0]);
        T.ok("V1: progress falls before the verdict -> reset", StrapBeatCheck.progressReset(w[0], w[1], w[2]));
        T.ok("V1: progress rising to the verdict -> no reset", !StrapBeatCheck.progressReset(n[0], n[1], n[2]));
        int[] after = n[0].clone(); after[n[4][0] + 3] = 255; after[n[4][0] + 4] = 0;
        T.ok("V1: progress 255 / 0 after the verdict (contact lost after it) -> no reset", !StrapBeatCheck.progressReset(after, n[1], n[2]));
        int[] st0 = n[0].clone(); st0[18] = 255;
        T.ok("V1: progress 255 (state 0) before the verdict counts as a fall", StrapBeatCheck.progressReset(st0, n[1], n[2]));
        int[] gap = n[0].clone(), gc = n[2].clone(); gap[18] = 0; gc[18] = 0;
        T.ok("V1: a record not held (no samples, progress 0) is skipped, not a fall", !StrapBeatCheck.progressReset(gap, n[1], gc));
        T.ok("V1: no verdict -> no reset", !StrapBeatCheck.progressReset(w[0], new int[70], w[2]));
        T.ok("V1: nulls -> no reset", !StrapBeatCheck.progressReset(null, null, null) && !StrapBeatCheck.progressReset((EcgR16Analyzer.Strip) null));
        T.eq("V1: first window = records 5..34 (first quality > 0), as strip samples", "[2500, 17500]", java.util.Arrays.toString(StrapBeatCheck.firstWindow(w[3], 35000)));
        T.eq("V1: first window cut at the strip end", "[2500, 10000]", java.util.Arrays.toString(StrapBeatCheck.firstWindow(w[3], 10000)));
        T.ok("V1: no quality > 0 record -> no window", StrapBeatCheck.firstWindow(new int[10], 5000) == null);

        // the rows
        StrapBeatCheck.Result r = new StrapBeatCheck.Result(); r.progReset = true; r.strapResult = 1; r.strapRmssd = 38;
        r.e118 = new StrapBeatCheck.Ev118(); r.e118.n = 31; r.e118.n1 = 30; r.e118.n2 = 29; r.e118.e = 900; r.e118.c = 850; r.e118.d = 950;
        r.e119 = new StrapBeatCheck.Ev119(); r.e119.q3 = 70.0;
        List<String[]> rows = StrapBeatCheck.rows(r);
        T.ok("V1: the first row says why there are two windows", rows.get(0)[0].equals("Two windows") && rows.get(0)[1].startsWith("The strap's progress reset during this reading, so events 118 / 119 describe its first 30-s window"));
        T.ok("V1: verdict row labelled 'last 30 s before the verdict'", row(rows, "Strap result (byte 23), last 30 s before the verdict") != null);
        T.ok("V1: 118 rows labelled 'first 30-s window'", row(rows, "Strap beats N / n1 / n2, first 30-s window") != null && row(rows, "Strap amplitude E / C / D, first 30-s window") != null);
        T.ok("V1: 119 row labelled 'first 30-s window'", row(rows, "Event 119 quality 3 share, first 30-s window") != null);
        T.ok("V1: HRV bytes labelled 'last 30 s before the verdict'", row(rows, "Strap HRV (bytes 29-30, RMSSD), last 30 s before the verdict") != null);
        boolean mixed = false;
        for (String[] x : rows) if (!x[0].equals("Two windows")) { String l = x[0]; mixed |= l.contains(StrapBeatCheck.FIRST_WIN) && l.contains(StrapBeatCheck.LAST_WIN); }
        T.ok("V1: never both windows in one row", !mixed);
        StrapBeatCheck.Result plain = new StrapBeatCheck.Result(); plain.strapResult = 1; plain.e118 = r.e118; plain.e119 = r.e119;
        List<String[]> pr = StrapBeatCheck.rows(plain);
        T.ok("V1 (audit): without a reset the rows carry their windows too, but no 'Two windows' row", row(pr, "Strap result (byte 23), last 30 s before the verdict") != null && row(pr, "Strap beats N / n1 / n2, first 30-s window") != null && row(pr, "Two windows") == null);
        T.ok("V1: the mixing trust / decode rows are named only after a reset", StrapBeatCheck.mixesWindows(r, "Strap heart rate vs your pulse") && StrapBeatCheck.mixesWindows(r, "Your pulse at the wrist (optical)")
                && StrapBeatCheck.mixesWindows(r, "Heart rate its way") && !StrapBeatCheck.mixesWindows(r, "Beat count") && !StrapBeatCheck.mixesWindows(plain, "Strap heart rate vs your pulse"));

        // our beats only over the 118 window: 60 records, one beat a record; reset + 118 without B -> the first 30 records from the first quality > 0 record
        EcgR16Analyzer.Strip s = strip(w);
        StrapBeatCheck.Result m = new StrapBeatCheck.Result(); m.progReset = true; m.e118 = new StrapBeatCheck.Ev118(); m.e118.noBeats = true;
        StrapBeatCheck.measure(m, s);
        T.eq("V1: reset, B unknown: our beats over the 118 window only (records 5..34: 30 beats)", 30, m.beats);
        T.ok("V1: ... and the row says which window", m.windowFirst30 && row(StrapBeatCheck.rows(m), "Ours, 0.5-100 Hz, -40..+30 ms").contains("the strap's first 30-s window"));
        StrapBeatCheck.Result m2 = new StrapBeatCheck.Result(); m2.e118 = m.e118;
        StrapBeatCheck.measure(m2, s);
        T.eq("V1 (audit S5): no reset either: the 118 window only (30 beats)", 30, m2.beats);
        String sb = T.text(SRC + "StrapBeatCheck.java");
        T.ok("V1 (audit S5; review NIT 14): with B the window is [max(B, 6100), n1EndMs(c)) ms on the lead-on clock (30289, or 29611 after a lead-on shift of 4 s or more)", sb.contains("StrapDecode.streamAt(Math.max(r.e118.b, StrapDecode.E_START_MS), r.win.c)") && sb.contains("StrapDecode.streamAt(StrapDecode.n1EndMs(r.win.c), r.win.c)") && StrapDecode.E_START_MS == 6100.0 && StrapDecode.N1_END_MS == 30289.0);
        StrapBeatCheck.Result m3 = new StrapBeatCheck.Result(); m3.progReset = true;
        StrapBeatCheck.measure(m3, s);
        T.eq("V1: no event 118: nothing to compare, the whole reading as before", 60, m3.beats);
        StrapBeatCheck.Result c = StrapBeatCheck.compute(null, s, false);
        T.ok("V1: compute() sets progReset from the strip's records", c.progReset && !StrapBeatCheck.compute(null, strip(n), false).progReset);

        // the strap card
        String card = EcgReport.strapCard(s);
        T.ok("V1: strap card: the 'Two windows' row and the window labels", card.contains("Two windows") && card.contains("Strap result (byte 23), last 30 s before the verdict"));
        String er = T.text(SRC + "EcgReport.java");
        T.ok("V1: report: the trust and decode rows pass mixesWindows; the Band's own check gets its window row", er.contains("&& !StrapBeatCheck.mixesWindows(c, rw[0])) b.append(row(esc(rw[0]), esc(rw[1])));") && er.contains("for (String[] rw : ex) if (!StrapBeatCheck.mixesWindows(c, rw[0])) b.append(")
                && er.contains("b.append(row(\"Strap's own check covers\", esc(StrapBeatCheck.progressReset(strip) ? StrapBeatCheck.LAST_WIN + \": \" + StrapBeatCheck.TWO_WINDOWS : StrapBeatCheck.VERDICT_WINDOW)));"));
    }

    /** A 60-record strip: a QRS-like spike in the middle of every record, the records' progress / result / count / quality from rd. */
    static EcgR16Analyzer.Strip strip(int[][] rd) {
        int recs = 60, fs = 500; EcgR16Analyzer.Strip s = new EcgR16Analyzer.Strip();
        double[] x = new double[recs * fs]; int[] beats = new int[recs];
        for (int k = 0; k < recs; k++) { int b = k * fs + 250; beats[k] = b; for (int i = -6; i <= 6; i++) x[b + i] = 800.0 * (1 - Math.abs(i) / 7.0); x[b + 10] = -200; }
        s.rawUv = x; s.beats = beats; s.mv = new double[x.length]; s.strapResult = 1; s.strapRmssd = 40; s.strapHr = 60;
        s.recProg = java.util.Arrays.copyOf(rd[0], recs); s.recRes = java.util.Arrays.copyOf(rd[1], recs); s.recCount = java.util.Arrays.copyOf(rd[2], recs); s.recQ = java.util.Arrays.copyOf(rd[3], recs);
        return s;
    }
}
