package com.noop.mgecg;

// FILE VERSION 0.147.0 (19 Dec 2026): (FIX-B) NEW. The FIX-B items of the 0.147.0 fix round, one method per item: M1 the one exclusion rule (LabMark) in Baseline, the Trends series, the pooled card and the Readings page; M3 the event 118 end state and placeholders; S1 / S2 / S4 / S9 / C2 / C3 the strap-window count and texts; S6 / S8 / QTC / PR / T6 / T7 / T8 / T12 / TN / TS / TV the text items; W6 the Wellbeing mood card hidden; S7 / PR / TV / C11 the pooled QT and PR rows, window words, per cent; review (REVIEW-CODE-1: BUG-3 Restart, RISK-3 strap HRV on a real record map, RISK-4, NITs 2 4 5 6 7 12 14 15); S3 / K7 / M2 / S10 / S12 the strap HRV pick, early-beat note, not-released words, live latched verdict and end rule. Synthetic data only (no health data, no serial).

// FILE VERSION 0.148.0 (21 Dec 2026): (C) renewed on purpose: the strap's display labels are the IFU-aligned words of StrapWords.label (0.148.0 C); label147 / display147 / category() and their own checks unchanged.      // (after the earlier headers: an older suite checks the file starts with its own)
// FILE VERSION 0.149.0 (21 Dec 2026): (Q) renewed on purpose: the QTc range's chest-strap sentence (the gap depends on how the T end is measured; was 'the strap reads 15 to 26 ms longer').      // (after the earlier headers: an older suite checks the file starts with its own)
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;

public final class Fix147BTest {
    private Fix147BTest() {}

    static final String SRC = "app/src/main/java/com/noop/mgecg/";

    public static void main(String[] a) throws Exception {
        T.suite("Fix147BTest");
        m1();
        m3();
        s3();
        s1();
        texts();
        w6();
        small();
        review();
        final147();      // FINAL (REVIEW-CODE-2 NIT-5 / NIT-9, SMOKE-2 S-1)
        System.exit(T.done());
    }

    /** FINAL round in FIX-B's files (REVIEW-CODE-2 NIT-5 / NIT-9, SMOKE-2 S-1). */
    static void final147() throws Exception {
        s1final();
        bat147();
        // NIT-5: a record missing right after the verdict no longer ends the after-verdict search
        int F = 0xFFFF; int[] res = { 0, 0, 0, 1, 1, 1, 1 };
        int[] gap = StrapDecode.hrvPick(res, new int[] { 1, 1, 1, 2, -1, 2, 2 }, new int[] { F, F, F, F, F, 37, 38 });
        T.ok("NIT-5: verdict record 65535, the next record missing (-1), then state 2 with 37 -> 37, first after the verdict (2 records later)", gap[0] == 37 && gap[1] == StrapDecode.HRV_AFTER && gap[2] == 5 && gap[4] == 2);
        int[] st0 = StrapDecode.hrvPick(res, new int[] { 1, 1, 1, 2, 0, 2, 2 }, new int[] { F, F, F, F, F, 37, 38 });
        T.ok("NIT-5: a real state 0 there still ends it (an abort; values after it are never taken)", st0[0] == -1 && st0[1] == StrapDecode.HRV_LEFT);
        int[] r2 = StrapDecode.hrvPick(new int[] { 0, 0, 0, 2, 2, 2, 2 }, new int[] { 1, 1, 1, 2, -1, -1, 2 }, new int[] { F, F, F, F, F, F, 44 });
        T.ok("NIT-5: result 2: the later value is named across missing records too (not used)", r2[0] == -1 && r2[1] == StrapDecode.HRV_RES2 && r2[3] == 44);
        java.util.List<byte[]> recs = new java.util.ArrayList<>(); int n = 50, v = -1;
        for (int k = 0; k < n; k++) {
            int prog = k < 10 ? 0 : Math.min(100, (k - 10) * 100 / 30), rs = prog == 100 ? 1 : 0, st = rs != 0 ? 2 : 1;
            if (rs != 0 && v < 0) v = k;
            if (v >= 0 && k == v + 1) continue;                                                                    // the record after the verdict never arrived
            recs.add(r16(1000 + k, 3, rs, st, prog == 0 && k >= 10 ? 0 : prog, v >= 0 && k >= v + 2 ? 29 : 0xFFFF));
        }
        EcgR16Analyzer.Strip s = new EcgR16Analyzer.Strip(); s.rawUv = new double[n * 500]; s.mv = new double[n * 500];
        StrapDecode.mapRecords(s, recs, 1000, n);
        int[] pk = StrapDecode.hrvPick(s);
        T.eq("NIT-5: resAcross147: a missing record carries the result before it (no new verdict after a gap); the strip keeps the bytes as they came", "[0, 1, 1, 1, 0]|" + s.recRes[v + 1],
                java.util.Arrays.toString(StrapDecode.resAcross147(new int[] { 0, 1, 0, 1, 0 }, new int[] { 1, 2, -1, 2, 0 })) + "|0");
        // NIT-9 (REVIEW-CODE-2): Explain wording on the shown lines
        String ex = T.text(SRC + "Explain.java").replaceAll("(?m)^\\s*//.*$", "");      // code lines (headers and was-lines out)
        T.ok("NIT-9: Explain says 'a loose strap' and 'moved towards' on its shown lines (no 'a loose band', no 'moved toward the')", ex.contains("drops out with cold skin, a loose strap or hard arm movement") && !ex.contains("a loose band") && ex.contains("moved towards the average zone") && !ex.contains("moved toward the"));
        String wat = null; for (String[] r : Explain.heartNow(167)) if (Explain.WATCH.equals(r[0])) wat = r[1];
        T.ok("NIT-9: the heart-now WATCH row as shown", wat != null && wat.startsWith("The optical signal drops out with cold skin, a loose strap or hard arm movement."));
        T.ok("NIT-5: through mapRecords: the missing record is passed over, the strap HRV is the 29 sent 2 records after the verdict (was 'stopped before one came')", s.strapRmssd == 29 && pk != null && pk[1] == StrapDecode.HRV_AFTER && pk[4] == 2);
    }

    /** FINAL BAT (main session; audit_tests 5.6): a reading with the note 'bat_design' (an EcgDesigns battery session: synthetic input) is out of the usual ranges, Trends, the pooled
     *  card and the Readings page's usual shelf (LAB), like LabMark's other rules. Synthetic data only. */
    static void bat147() throws Exception {
        java.util.Map<String, String> n = new java.util.HashMap<>(); n.put("bat_design", "D07"); n.put("bat_session", "8");
        java.util.Map<String, String> m = new java.util.HashMap<>(); m.put("hr", "64"); m.put("hrv", "30"); m.put("hrvn", "40"); m.put("grade", "A");
        long ts = 1797500000L;                                                                                      // 17 Dec: outside every LabMark block
        Baseline.Reading b = Baseline.fromStored(ts, java.util.TimeZone.getTimeZone("UTC"), n, m, new java.util.HashMap<String, Double>(), "A", 0.06358);
        Baseline.Reading p = Baseline.fromStored(ts, java.util.TimeZone.getTimeZone("UTC"), new java.util.HashMap<String, String>(), m, new java.util.HashMap<String, Double>(), "A", 0.06358);
        T.ok("BAT: a battery-session reading (note bat_design) is out (excl = '" + b.excl + "'); the same reading without the note counts", LabMark.BAT_WHY.equals(b.excl) && b.labOut() && "".equals(p.excl) && !p.labOut());
        java.util.Map<String, String> e = new java.util.HashMap<>(); e.put("bat_design", "");
        T.ok("BAT: whyNotes: the note with an empty design (a battery step without a design) counts too; no note / null -> ''", LabMark.BAT_WHY.equals(LabMark.whyNotes(e)) && "".equals(LabMark.whyNotes(new java.util.HashMap<String, String>())) && "".equals(LabMark.whyNotes(null)));
        // FINAL R1 (REVIEW-FINAL): design BODY (sessions 4 / 7: his own heartbeat, no rig) is not synthetic and stays in; the resistor kit and the designs stay out
        java.util.Map<String, String> body = new java.util.HashMap<>(); body.put("bat_design", "BODY"); body.put("bat_session", "4");
        java.util.Map<String, String> body2 = new java.util.HashMap<>(); body2.put("bat_design", " BODY "); body2.put("bat_session", "7");
        java.util.Map<String, String> cs = new java.util.HashMap<>(); cs.put("bat_design", "CS1_cellsteps");
        Baseline.Reading bb = Baseline.fromStored(ts, java.util.TimeZone.getTimeZone("UTC"), body, m, new java.util.HashMap<String, Double>(), "A", 0.06358);
        T.ok("R1: bat_design BODY (own heartbeat, sessions 4 / 7) -> whyNotes '' and fromStored excl '' (it counts)", "".equals(LabMark.whyNotes(body)) && "".equals(LabMark.whyNotes(body2)) && "".equals(bb.excl) && !bb.labOut());
        T.ok("R1: CS1_cellsteps (resistor kit) and D07 still out as synthetic", LabMark.BAT_WHY.equals(LabMark.whyNotes(cs)) && LabMark.BAT_WHY.equals(LabMark.whyNotes(n)));
        T.ok("R1: BODY is the design EcgBattery's cue-only (own heartbeat) steps carry", T.text(SRC + "EcgBattery.java").contains("Step st = step(s, \"BODY\", title, \"\");") && T.text(SRC + "EcgDesigns.java").contains("Design body = make(\"BODY\", \"Body reading\", \"Own heartbeat, no rig"));
        java.util.Map<String, String> lab = new java.util.HashMap<>(n);
        Baseline.Reading lb = Baseline.fromStored(1795725420L + 600L, java.util.TimeZone.getTimeZone("UTC"), lab, m, new java.util.HashMap<String, Double>(), "A", 0.06358);
        T.ok("BAT: a time-block reason comes first (the block's name)", "26 Nov lab block".equals(lb.excl));
        ReadingsIndex.Item it = new ReadingsIndex.Item(); it.kind = ReadingsIndex.ORDINARY; it.ts = ts; ReadingsIndex.markLab147(it, b);
        T.ok("BAT: the Readings page puts it on the Lab shelf with the badge LAB and the reason", it.kind == ReadingsIndex.LAB && "LAB".equals(it.code) && LabMark.BAT_WHY.equals(it.labWhy));
        java.io.File dir = new java.io.File(System.getProperty("java.io.tmpdir"), "fix147b_bat_" + System.nanoTime()); dir.mkdirs();
        try {
            for (int i = 0; i < 4; i++) Merge147Test.report(dir, ts + i * 3600L, "A", 60 + i, 20 + i, 40);
            Merge147Test.report(dir, ts + 10 * 3600L, "A", 88, 3.5, 40);
            ReadingNotes.put(dir, ts + 10 * 3600L + 4L, "bat_design", "D07");                                       // the note within 30 s of the report time
            OwnRange.Hist h = OwnRange.load(dir, "");
            T.eq("BAT: the history path (PDF / older card) leaves the battery-session report out and counts it", "4/1", h.files + "/" + h.labOut);
            T.ok("BAT: ... its heart rate is not in the list", !h.hr.contains(88.0));
        } finally { java.io.File[] fs = dir.listFiles(); if (fs != null) for (java.io.File f : fs) f.delete(); dir.delete(); }
        String ps = T.text(SRC + "PooledSegments.java");
        T.ok("BAT: the pooled card leaves out a reading with the note (labOut147 reads it with the run note)", ps.contains("bat = !LabMark.whyNotes(n).isEmpty();") && ps.contains("return bat || labOut147(run, BaselineStore.appCopy(), s.startUnix, s.beats);"));
        T.ok("BAT: the note is the one BatteryScore writes", T.text(SRC + "BatteryScore.java").contains("N.put(\"bat_design\", d == null ? \"\" : d.id);") && LabMark.BAT_NOTE.equals("bat_design"));
    }

    /** FINAL S-1 (SMOKE-2): an event-118 window with N = 0 and a real E is not 'placeholders'; its C / D / E reach the trust check (the pattern SMOKE-2 found on one held reading:
     *  result 4, a complete window with N = 0 and C / E just under 0.85, our heart rate well under the strap's; all numbers here are made up). */
    static void s1final() throws Exception {
        StrapBeatCheck.Ev118 n0 = StrapBeatCheck.parse118(1797000000L, ev118(0, 30, 7400, 6624, 590, 900, 700, 0, 29, 28, 2));
        T.ok("S-1: a complete window, N = 0, real E: not ampOk (no window count) but ampReal147 (real amplitudes)", n0.done() && !n0.sentinelE() && n0.n == 0 && !n0.ampOk() && n0.ampReal147());
        StrapBeatCheck.Ev118 st = StrapBeatCheck.parse118(1797000000L, ev118(1, 22, 0xFFFFFFFFL, 6624, 58, 176, 0x8000, 0, 0, 0, 0)), fl = StrapBeatCheck.parse118(1797000000L, ev118(0, 0, 0xFFFFFFFFL, 0xFFFFFFFFL, 0x7FFF, 0x8000, 0x7FFF, 0, 0, 0, 3));
        StrapBeatCheck.Ev118 p7 = StrapBeatCheck.parse118(1L, ev118(0, 30, 7400, 6624, 0x7FFF, 0x8000, 0x7FFF, 31, 30, 29, 2)), e0 = StrapBeatCheck.parse118(1L, ev118(0, 30, 7400, 6624, 0, 0, 0, 0, 29, 28, 2));
        T.ok("S-1: placeholders / stopped / failed / E 0 stay without amplitudes", !st.ampReal147() && !fl.ampReal147() && !p7.ampReal147() && !e0.ampReal147());
        StrapBeatCheck.Result r = new StrapBeatCheck.Result(); r.e118 = n0; r.strapResult = 4; r.strapRmssd = 48;
        String amp = rowStarting(StrapBeatCheck.rows(r), "Strap amplitude E / C / D");
        T.ok("S-1: the amplitude row shows E / C / D and C / E with 'not used for the window count: N = 0', not 'placeholders' (" + amp + ")", amp != null && amp.startsWith("700 / 590 / 900 uV") && amp.contains("C / E = 0.84") && amp.contains("C / E under 0.85")
                && amp.endsWith("; not used for the window count: N = 0 (no early beat-gap median)") && !amp.contains("placeholders"));
        r.e118 = p7; String a7 = rowStarting(StrapBeatCheck.rows(r), "Strap amplitude E / C / D");
        T.eq("S-1: 'placeholders' only when E is 7FFF / 8000 / FFFF", "none: the strap sent placeholders, not amplitudes", a7);
        r.e118 = e0; T.eq("S-1: a complete window with E 0: 'none' with the E sent, not 'placeholders'", "none: no amplitude in this window (E 0)", rowStarting(StrapBeatCheck.rows(r), "Strap amplitude E / C / D"));
        T.ok("S-1: nNote147 / noAmp147 edges", "".equals(StrapBeatCheck.nNote147(StrapBeatCheck.parse118(1L, ev118(0, 30, 7400, 6624, 850, 950, 900, 31, 30, 29, 2)))) && "".equals(StrapBeatCheck.nNote147(null)) && "none".equals(StrapBeatCheck.noAmp147(null))
                && StrapBeatCheck.noAmp147(st).contains("placeholders") && StrapBeatCheck.noAmp147(fl).contains("placeholders"));
        // the trust check: C / D / E reach trustIn whatever N, so C / E 0.847 marks the strap's fields less reliable again (it read 'can be used')
        EcgR16Analyzer.Strip s = new EcgR16Analyzer.Strip(); s.strapResult = 4; s.strapHr = 112; s.strapRmssd = 48; s.leadOnC = 100; s.rawUv = new double[60 * 500];
        StrapBeatCheck.Result c = new StrapBeatCheck.Result(); c.e118 = n0;
        StrapTrust.In in = StrapDecode.trustIn(s, c, null);
        T.ok("S-1: trustIn takes C / D / E from the N = 0 window with a real E", in.has118 && in.e == 700 && in.c == 590 && in.d == 900 && in.n == 0);
        in.ourHr = 88.0; in.ourHrWindow = true;
        StrapTrust.Verdict v = StrapTrust.evaluate(in);
        T.ok("S-1: that pattern: C / E 0.843 under 0.85 -> the trust card reads less reliable, not 'No sign ... can be used' (" + v.headline + ")", v.ceExtra && Math.abs(v.ce - 590.0 / 700.0) < 1e-9 && v.level == StrapTrust.TRUST_LOW
                && !v.headline.startsWith("No sign that the strap's beat count went wrong") && v.headline.contains("its smallest beat far below its average"));
        StrapBeatCheck.Result c2 = new StrapBeatCheck.Result(); c2.e118 = p7; StrapTrust.In i2 = StrapDecode.trustIn(s, c2, null);
        T.ok("S-1: a placeholder E still gives trustIn no C / D / E", i2.e <= 0 || !i2.realE());
        String sd = T.text(SRC + "StrapDecode.java");
        T.ok("S-1: StrapDecode trustIn / eRows / the extra-word rule use the real-E test (whatever N)", sd.contains("if (e.ampReal147()) { in.c = e.c; in.d = e.d; in.e = e.e; } } }") && sd.contains("if (e == null || !e.ampReal147()) return o;") && sd.contains("!(e.ampReal147() && e.c >= 0 && e.c / (double) e.e < StrapTrust.CE_EXTRA)"));
    }

    // ------------------------------------------------------------------ review REVIEW-CODE-1 (FIX-B items)
    /** One synthetic 1584-byte R16 record without samples: sequence, quality, result, state, progress, HRV bytes. */
    static byte[] r16(long seq, int q, int res, int st, int prog, int hrv) {
        byte[] f = new byte[1584]; for (int i = 0; i < 4; i++) f[11 + i] = (byte) (seq >> (8 * i));
        f[21] = (byte) q; f[23] = (byte) res; f[24] = (byte) st; f[25] = (byte) prog; f[29] = (byte) hrv; f[30] = (byte) (hrv >> 8); return f;
    }

    static void review() throws Exception {
        // RISK-3: through StrapDecode.mapRecords on a record map whose HRV changes after the verdict: the row labelled 'last 30 s before the verdict' shows the verdict's value
        java.util.List<byte[]> recs = new java.util.ArrayList<>(); int n = 70, v = -1;
        for (int k = 0; k < n; k++) {
            int prog = k < 10 ? 0 : Math.min(100, (k - 10) * 100 / 30), res = prog == 100 ? 1 : 0, st = res != 0 ? (k < 66 ? 2 : 0) : 1;
            if (res != 0 && v < 0) v = k;
            int hrv = v >= 0 && k == v ? 23 : v >= 0 && k > v && k < 52 ? 23 : v >= 0 && k >= 52 && k < 66 ? 41 : v >= 0 && k >= 66 ? 55 : 0xFFFF;      // 23 at the verdict, 41 later in state 2, 55 in state 0 after the stop
            recs.add(r16(1000 + k, 3, res, st, prog == 0 && k >= 10 ? 0 : prog, hrv));
        }
        EcgR16Analyzer.Strip s = new EcgR16Analyzer.Strip(); s.strapRmssd = 55; s.rawUv = new double[n * 500]; s.mv = new double[n * 500];      // what the analyser's own loop latches: the LAST value
        StrapDecode.mapRecords(s, recs, 1000, n);
        T.eq("RISK-3: mapRecords replaces the last value of the reading (55, state 0) by the verdict's (23)", 23, s.strapRmssd);
        s.strapResult = 1;
        StrapBeatCheck.Result c = StrapBeatCheck.compute(null, s, false);
        String row = rowStarting(StrapBeatCheck.rows(c), "Strap HRV (bytes 29-30, RMSSD), last 30 s before the verdict");
        T.ok("RISK-3: the row labelled 'last 30 s before the verdict' shows 23 ms, in its verdict record (Report147Test :56 / :87 now pin an honest label)", row != null && row.startsWith("23 ms") && row.contains("the value in its verdict record"));
        // RISK-4
        T.ok("RISK-4: a guided ECG run always uses the v2 card (its tap button lives there)", T.text(SRC + "EcgPage.java").contains("boolean v2 = run && live2 != null && (pr.getBoolean(\"live_v2\", true) || gecg != null);"));
        // NIT 2
        T.eq("NIT 2: the guided phase cue is blue, not the warning colour", HealthViews.BLUE, EcgPage.cueColour147(new String[] { "Breathe normally", "", Long.toString(LiveCue.KEY_GUIDED) }));
        T.eq("NIT 2: a start cue keeps the warning colour", HealthViews.ROSE, EcgPage.cueColour147(new String[] { LiveCue.FAIL_TITLE, "", "101" }));
        // NIT 4 / 5
        String ep = T.text(SRC + "EcgPage.java"); int g0 = ep.indexOf("private void gecgFinish147("), g1 = ep.indexOf("static String gecgLead147(");
        String gf = ep.substring(g0, g1), head = gf.substring(0, gf.indexOf("Thread th = new Thread("));
        T.ok("NIT 4: gecgFinish147 reads and appends the notes only in its worker", !head.contains("ReadingNotes.") && gf.contains("ReadingNotes.forReading(d, startSec).get(\"lead_run\")"));
        T.ok("NIT 5: the worker uses the run's own start (g.t0Ms), not the page's startMs", head.contains("final long t0 = g.t0Ms;") && gf.contains("(t0 % 1000L) / 1000.0") && !gf.contains("(startMs % 1000L)"));
        // NIT 6
        StrapTrust.In in = new StrapTrust.In(); in.has118 = true; in.a = 7400; in.b = 6624; in.n1 = 30; in.ourBeatsAfterB = 10; in.beatsBA147 = 3;
        T.ok("NIT 6: both cards name the same beat (B + 34 with A = B + 3)", StrapTrust.hrvText(in, StrapTrust.evaluate(in)).contains("it needed 34") && StrapDecode.hrvNeed147(3) == 34 && StrapDecode.hrvNeed147(-1) == 32);
        // NIT 7
        T.ok("NIT 7: the report row is 'Strap's own check covers'", T.text(SRC + "EcgReport.java").contains("b.append(row(\"Strap's own check covers\""));
        // NIT 12
        GuidedEcg.Recorder rec = new GuidedEcg.Recorder();
        rec.feed(new int[] { 1, 2 }, new byte[] { (byte) 0x80, (byte) 0x80 }, 2, 1000L, 0, 0);
        T.eq("NIT 12: nothing is kept before begin() (no arrays at class load)", 0, rec.size());
        rec.begin(); rec.feed(new int[] { 1, 2 }, new byte[] { (byte) 0x80, (byte) 0x80 }, 2, 1000L, 0, 0);
        T.eq("NIT 12: begin() allocates and the samples are kept", 2, rec.size());
        T.ok("NIT 12: the arrays start empty", T.text(SRC + "GuidedEcg.java").contains("private int[] cnt = new int[0];"));
        // NIT 14
        T.ok("NIT 14: StrapBeatCheck's 118 window ends at n1EndMs(c) (29611 after a late lead-on)", T.text(SRC + "StrapBeatCheck.java").contains("StrapDecode.streamAt(StrapDecode.n1EndMs(r.win.c), r.win.c)") && !T.text(SRC + "StrapBeatCheck.java").contains("StrapDecode.streamAt(StrapDecode.N1_END_MS, r.win.c)"));
        // NIT 15
        double[] rrs = { 1000, 1010, Double.NaN, 1500, 1490 };
        T.near("NIT 15: RMSSD over consecutive valid pairs only (10 and 10 ms, not across the dropped interval)", 10.0, GuidedEcg.rmssdPairs(rrs), 1e-9);
        T.ok("NIT 15: no valid pair -> NaN", Double.isNaN(GuidedEcg.rmssdPairs(new double[] { 1000, Double.NaN, 900 })));
        // SMOKE-1 F2: an extra detection splits one interval (316 + 689) and must not blow up the RMSSD
        double[] split = new double[30]; for (int i = 0; i < 30; i++) split[i] = 1000 + (i % 2 == 0 ? 10 : -10); split[12] = 316; split[13] = 689;
        double[] kept = GuidedEcg.keptRr(split);
        T.ok("SMOKE-1 F2: intervals outside +-20 % of the phase median are left out (316 and 689), and their neighbours (a short + long pair, as the report's NN path)", Double.isNaN(kept[12]) && Double.isNaN(kept[13]) && Double.isNaN(kept[11]) && Double.isNaN(kept[14]) && kept[10] == split[10] && kept[15] == split[15]);
        double[] slow = new double[30]; for (int i = 0; i < 30; i++) slow[i] = 900 + 6 * i;      // a steady slowing (breath hold) stays in
        T.eq("SMOKE-1 F2: a steady change of rate is kept (local median)", 30, GuidedEcg.finite(GuidedEcg.keptRr(slow)).length);
        T.near("SMOKE-1 F2: RMSSD over the consecutive kept pairs stays 20 ms (it would be about 210 ms with the split kept)", 20.0, GuidedEcg.rmssdPairs(kept), 1e-9);
        T.ok("SMOKE-1 F2: ... the old in-range rule kept the split and gave over 100 ms", GuidedEcg.rmssdPairs(split) > 100);
        // measure(): a 60-s synthetic phase at 60 bpm with one extra spike between two beats -> HR 60, RMSSD small; under 10 kept intervals -> '-'
        int fs = 500, n2 = 60 * fs; int[] cc = new int[n2]; byte[] tg = new byte[n2]; int[] fr = new int[n2];
        java.util.Arrays.fill(tg, (byte) 0x80);
        for (int bt = 0; bt < 59; bt++) { int k0 = 250 + bt * fs + (bt % 2 == 0 ? 3 : -3); for (int q = -6; q <= 6; q++) cc[k0 + q] += (int) (14000 * (1 - Math.abs(q) / 7.0)); }
        { int k0 = 250 + 20 * fs + 160; for (int q = -6; q <= 6; q++) cc[k0 + q] += (int) (14000 * (1 - Math.abs(q) / 7.0)); }      // an extra detection 320 ms after beat 20
        GuidedEcg.Phase ph = new GuidedEcg.Phase(); GuidedEcg.measure(ph, cc, tg, fr);
        T.ok("SMOKE-1 F2: measure(): HR from the median interval (about 60 bpm) and RMSSD about 24 ms (the planted alternation) despite the extra detection (" + Math.round(ph.hr) + " bpm, " + Math.round(ph.rmssd) + " ms, " + ph.kept + " kept)", ph.kept >= 50 && Math.abs(ph.hr - 60) < 1.5 && Math.abs(ph.rmssd - 24) < 4);      // the beats alternate +-6 ms: RMSSD 24 ms
        GuidedEcg.Phase sh = new GuidedEcg.Phase(); GuidedEcg.measure(sh, java.util.Arrays.copyOf(cc, 9 * fs + 300), java.util.Arrays.copyOf(tg, 9 * fs + 300), java.util.Arrays.copyOf(fr, 9 * fs + 300));
        T.ok("SMOKE-1 F2: under 10 kept intervals the phase shows '-' (NaN), not a number (" + sh.kept + " kept)", sh.kept < GuidedEcg.MIN_KEPT && Double.isNaN(sh.hr) && Double.isNaN(sh.rmssd));
        // SMOKE-1 M1: Restart goes once contact is back
        LiveCue.Contact ct = new LiveCue.Contact(); byte[] off = new byte[500], on = new byte[500]; java.util.Arrays.fill(on, (byte) 0x80);
        for (int i = 0; i < 11; i++) ct.feed(off, 500, 0);
        T.ok("SMOKE-1 M1: no contact in the first 10 s -> LIKELY_FAIL and Restart state on", ct.state() == LiveCue.LIKELY_FAIL && ct.restartState() == LiveCue.LIKELY_FAIL);
        ct.feed(on, 500, 0);
        T.ok("SMOKE-1 M1: one frame of good contact -> Restart state off (the fail call itself stays for the cue rules)", ct.state() == LiveCue.LIKELY_FAIL && ct.restartState() == LiveCue.OK);
        T.ok("SMOKE-1 M1: EcgPage passes the Restart state", T.text(SRC + "EcgPage.java").contains("restartShown147(running, guide.active(), LeadRun.active(), Live500.CONTACT.restartState(), coachKind)"));
    }

    // ------------------------------------------------------------------ S7, PR (pooled rows), TV, C11
    static void small() throws Exception {
        String p = T.text(SRC + "PooledSegments.java");
        // was: T.ok("S7: the pooled QT row carries the wrist lead's QT note", p.contains("+ \"; \" + EcgReport.QT_WRIST_NOTE });      // 0.147.0 S7") && EcgReport.QT_WRIST_NOTE.contains("15-25 ms longer than a chest strap"));      // 0.149.0 Q (was)
        T.ok("S7: the pooled QT row carries the wrist lead's QT note", p.contains("+ \"; \" + EcgReport.QT_WRIST_NOTE });      // 0.147.0 S7") && EcgReport.QT_WRIST_NOTE.contains("depends on how the end of the T wave is measured"));      // 0.149.0 Q: renewed on purpose (Q3 text sweep): the QT note's new words
        T.ok("PR: the pooled PR lower bound says the lead reads PR short", p.contains("(lower bound: this lead reads PR short, and a chest strap reads it just as short)"));
        StrapTrust.In in = new StrapTrust.In(); in.ourHrWindow = true; in.ourHr = 64;
        T.ok("TV: 'ours over the strap's first 30-s window'", StrapTrust.oursText(in).startsWith("ours over the strap's first 30-s window"));
        T.ok("C11: per cent / in %", T.text(SRC + "EcgReport.java").contains("\" per cent of the reading was clean") && T.text(SRC + "TrendsScreen.java").contains("difference, in %, over"));
    }

    // ------------------------------------------------------------------ W6
    static void w6() throws Exception {
        String w = T.text(SRC + "WellbeingActivity.java");
        T.ok("W6: the mood / energy card is not shown (built, not added)", !WellbeingActivity.SHOW_MOOD147 && w.contains("moodCard = card(); fillMood(); if (SHOW_MOOD147) col.addView(moodCard, lp(12));"));
        T.ok("W6: the stored mind_log is kept (still read, never removed)", w.contains("p.getString(\"mind_log\", \"\")") && !w.contains("remove(\"mind_log\")"));
    }

    // ------------------------------------------------------------------ text items: S6, S8, QTC, PR, T6, T7, T8, T12, TN, TS, TV
    static String code(String f) throws Exception { StringBuilder b = new StringBuilder(); for (String l : T.text(SRC + f).split("\n")) { String x = l.trim(); if (x.startsWith("//") || x.startsWith("*") || x.startsWith("/*")) continue; int k = l.indexOf("      // "); b.append(k >= 0 ? l.substring(0, k) : l).append('\n'); } return b.toString(); }

    static void texts() throws Exception {
        // S6 R height: not 'mostly contact'
        for (String fn : new String[] { "MetricMeaning.java", "Explain.java", "ReadingSummary.java", "EcgReport.java" }) {
            String c = code(fn);
            T.ok("S6: " + fn + ": no 'mostly contact' / 'follows contact' / 'depends on the lead and on contact'", !c.contains("mostly contact") && !c.contains("mostly about contact") && !c.contains("follows contact") && !c.contains("depends on the lead and on contact"));
        }
        T.ok("S6: MetricMeaning R: hours awake, contact flat, cause not settled", MetricMeaning.get(MetricMeaning.R).strap.contains("30 uV for each hour awake") && MetricMeaning.get(MetricMeaning.R).strap.contains("not settled"));
        T.ok("S6 / T8: no 'up to a third' scale words left in code", !code("MetricMeaning.java").contains("up to a third") && !code("EcgReport.java").contains("up to a third"));
        T.ok("T8: EcgReport: one microvolt statement (0.0636 held runs, nominal to about 5 %)", code("EcgReport.java").contains("nominal to about 5 %"));
        // S8
        Baseline.Band b = new Baseline.Band(); b.m = Baseline.R; b.copy = "A"; b.lead = Baseline.LEAD_I_WRIST; b.posture = "seated"; b.perHour = 31;
        T.ok("S8: the moved-by-the-hour words say the clock stands in for hours awake", Baseline.who(b).contains("the clock stands in for hours awake"));
        // QTC
        // was: T.ok("QTC: the QTc range text checks the +8.3 ms offset against the chest-strap comparison", MetricMeaning.get(MetricMeaning.QTC).range.contains("15 to 26 ms longer than a chest strap") && MetricMeaning.get(MetricMeaning.QTC).range.contains("adds 8.3 ms") && MetricMeaning.get(MetricMeaning.QTC).leadOffset == 8.3);      // 0.149.0 Q (was)
        // was: T.ok("QTC: the QTc range text checks the +8.3 ms offset against the chest-strap comparison (0.149.0 Q: the gap depends on the method)", MetricMeaning.get(MetricMeaning.QTC).range.contains("depends on how the end of the T wave is measured") && !MetricMeaning.get(MetricMeaning.QTC).range.contains("15 to 26") && MetricMeaning.get(MetricMeaning.QTC).range.contains("adds 8.3 ms") && MetricMeaning.get(MetricMeaning.QTC).leadOffset == 8.3);      // 0.149.0 Q: renewed on purpose (agent ECGDELIN G)      // 0.155.0 PINS (was)
        T.ok("QTC: the QTc range text checks the +5 ms offset against the chest-strap comparison (0.149.0 Q: the gap depends on the method)", MetricMeaning.get(MetricMeaning.QTC).range.contains("depends on how the end of the T wave is measured") && !MetricMeaning.get(MetricMeaning.QTC).range.contains("15 to 26") && MetricMeaning.get(MetricMeaning.QTC).range.contains("adds 5 ms") && MetricMeaning.get(MetricMeaning.QTC).leadOffset == 5);      // 0.149.0 Q: renewed on purpose (agent ECGDELIN G)      // 0.155.0 PINS: renewed on purpose (SEGFIX / WEIGHTBEAT)
        // PR: a short PR on the wrist lead alone is a note, not amber
        // was: ReadingSummary.Reading r = new ReadingSummary.Reading(); r.grade = 'A'; r.rhythm = ReadingSummary.REGULAR; r.hr = 64; r.prMs = 100;      // 0.155.0 PINS (was)
        ReadingSummary.Reading r = new ReadingSummary.Reading(); r.grade = 'A'; r.rhythm = ReadingSummary.REGULAR; r.hr = 64; r.prMs = 85;      // 0.155.0 PINS: renewed on purpose (SEGFIX / WEIGHTBEAT)
        ReadingSummary.Result w = ReadingSummary.build(r, new ReadingSummary.Usual());
        ReadingSummary.Line pw = null; for (ReadingSummary.Line l : w.lines) if (MetricMeaning.PR.equals(l.id)) pw = l;
        // was: T.ok("PR: wrist lead, PR 100 (+10 = 110, under 120): not amber, the note instead", pw != null && pw.colour != ReadingSummary.AMBER && pw.clause.contains("the wrist lead reads PR short") && !pw.single);      // 0.155.0 PINS (was)
        T.ok("PR: wrist lead, PR 85 (+28 = 113, under 120): not amber, the note instead", pw != null && pw.colour != ReadingSummary.AMBER && pw.clause.contains("the wrist lead reads PR short") && !pw.single);      // 0.155.0 PINS: renewed on purpose (SEGFIX / WEIGHTBEAT)
        // was: r.wristLead147 = false;      // 0.155.0 PINS (was)
        r.wristLead147 = false; r.leadI155 = false;      // 0.155.0 PINS: renewed on purpose (SEGFIX / WEIGHTBEAT)
        ReadingSummary.Line pa = null; for (ReadingSummary.Line l : ReadingSummary.build(r, new ReadingSummary.Usual()).lines) if (MetricMeaning.PR.equals(l.id)) pa = l;
        T.ok("PR: another lead (ankle) keeps the amber edge", pa != null && pa.colour == ReadingSummary.AMBER && !pa.clause.contains("the wrist lead reads PR short"));
        r.wristLead147 = true; r.prMs = 150;
        ReadingSummary.Line pn = null; for (ReadingSummary.Line l : ReadingSummary.build(r, new ReadingSummary.Usual()).lines) if (MetricMeaning.PR.equals(l.id)) pn = l;
        T.ok("PR: a PR in range gets no note", pn != null && !pn.clause.contains("the wrist lead reads PR short"));
        T.ok("PR: EcgReport sets wristLead147 from the reading's lead class", T.text(SRC + "EcgReport.java").contains("mn.x.wristLead147 = mn.target == null || Baseline.LEAD_I_WRIST.equals(mn.target.lead);"));
        // T6 verdict time: one figure
        T.ok("T6: one verdict-time figure, any lead-off sample restarts the count", StrapVerdict.VERDICT_TIME.contains("about 40 s from first contact") && StrapVerdict.VERDICT_TIME.contains("any lead-off sample"));
        String rc = java.util.Arrays.deepToString(Explain.resultCard());
        T.ok("T6: Explain result card uses it; no '37 s' / '0.3 s' left", rc.contains(StrapVerdict.VERDICT_TIME) && !rc.contains("37 s") && !rc.contains("0.3 s"));
        T.ok("T6: EcgPage's no-verdict line is rewritten to the one figure", T.text(SRC + "EcgPage.java").contains("verdict = verdict.replace(\"(the strap needs about 41 s from Start, 37 s of it in unbroken contact)\", \"(the strap needs \" + StrapVerdict.VERDICT_TIME + \")\");"));
        // T7
        T.ok("T7: noise card says unreadable (SNR under 12, 40 of 40), not inconclusive; mains harmless", T.text(SRC + "Explain.java").contains("the strap says unreadable: every reading below a signal-to-noise of 12 did (40 of 40)") && !code("Explain.java").contains("graded inconclusive by the strap"));
        // T12
        T.ok("T12: Heart Watch: no 'only the ECG can tell'; cannot diagnose AF either", !code("AlertEngine.java").contains("Only the ECG can tell") && T.text(SRC + "AlertEngine.java").contains("it cannot diagnose atrial fibrillation either"));
        // TN naming
        T.eq("TN: one result-5 display label (SMOKE-1: 'High heart rate (readable)')", "High heart rate (readable)", StrapVerdict.display147(StrapVerdict.category(5, 120)));
        // was: T.ok("TN: result 5 at 151-200 bpm reads the same; result 4 there keeps its own words; HR byte over 200 stays Unreadable", StrapVerdict.label147(5, 170).equals(StrapVerdict.HIGH_READABLE) && StrapVerdict.label147(4, 170).equals("High heart rate") && StrapVerdict.label147(5, 210).equals("Unreadable") && StrapVerdict.describe(5, 170, 0).startsWith(StrapVerdict.HIGH_READABLE));      // 0.148.0 C (was)
        T.ok("TN: result 5 at 151-200 bpm reads the same; result 4 there keeps its own words; HR byte over 200 stays Unreadable", StrapVerdict.label147(5, 170).equals(StrapVerdict.HIGH_READABLE) && StrapVerdict.label147(4, 170).equals("High heart rate") && StrapVerdict.label147(5, 210).equals("Unreadable") && StrapVerdict.describe(5, 170, 0).startsWith(StrapWords.label(5, 170)));      // 0.148.0 C
        // was: T.ok("TN: exercise card: result 4 at a high rate is 'Irregular at a high rate (research label, not a diagnosis)', never 'AFib with high heart rate'; a breath-hold card keeps the strap's label", GuidedEcg.strapResult(4, 120, true).startsWith("Irregular at a high rate (research label, not a diagnosis)") && !GuidedEcg.strapResult(4, 120, true).contains("AFib") && GuidedEcg.strapResult(4, 120, false).startsWith("AFib with high heart rate") && GuidedEcg.strapResult(5, 170, true).startsWith(StrapVerdict.HIGH_READABLE));      // 0.148.0 C (was)
        T.ok("TN: exercise card: result 4 at a high rate is 'Irregular at a high rate (research label, not a diagnosis)', never 'AFib with high heart rate'; a breath-hold card keeps the strap's label", GuidedEcg.strapResult(4, 120, true).startsWith("Irregular at a high rate (research label, not a diagnosis)") && !GuidedEcg.strapResult(4, 120, true).contains("AFib") && GuidedEcg.strapResult(4, 120, false).startsWith("Possible AFib, high heart rate") && GuidedEcg.strapResult(5, 170, true).startsWith(StrapWords.label(5, 170)));      // 0.148.0 C
        T.ok("TN: the report html also relabels a result 5 at 151-200 bpm", EcgReport.naming147("High heart rate (result code 5, heart rate 170 bpm)").equals(StrapVerdict.HIGH_READABLE + " (result code 5, heart rate 170 bpm)"));
        T.eq("TN: category() keys unchanged", "High heart rate, no AFib detected", StrapVerdict.category(5, 120));
        // was: T.ok("TN: describe() shows the display label", StrapVerdict.describe(5, 120, 0).startsWith(StrapVerdict.HIGH_READABLE));      // 0.148.0 C (was)
        T.ok("TN: describe() shows the display label (0.148.0 C: StrapWords.label)", StrapVerdict.describe(5, 120, 0).startsWith(StrapWords.label(5, 120)));      // 0.148.0 C
        T.ok("TN: StrapBeatCheck result 5 name", StrapBeatCheck.resultName(5).equals("5 high heart rate (readable)"));
        T.ok("TN: naming147 renames the pinned row label and result 5 in the finished html", EcgReport.naming147("<td>Band's own check</td><td>High heart rate, no AFib detected</td>").equals("<td>Strap's own check</td><td>" + StrapVerdict.HIGH_READABLE + "</td>"));
        T.ok("TN: EcgReport.html passes its html through naming147", T.text(SRC + "EcgReport.java").contains("try { return naming147(htmlImpl(r, strip, meta)); }"));
        String rsCode = code("RhythmStatement.java");
        java.util.regex.Matcher mm = java.util.regex.Pattern.compile("\"[^\"]*\\b[Bb]and\\b[^\"]*\"").matcher(rsCode); int bands = 0; while (mm.find()) bands++;
        T.eq("TN: RhythmStatement: no shown sentence calls the device 'band'", 0, bands);
        T.eq("TN: one strap-HRV name", "Strap HRV", MetricMeaning.get(MetricMeaning.STRAP_HRV).label);
        T.ok("TN: EcgReport / ReadingSummary: no 'The band had a signal', 'band\'s own check saw'", !code("EcgReport.java").contains("The band had a signal") && !code("ReadingSummary.java").contains("the band's own check"));
        // TS safety lines
        String stand = GuidedRun.SAFETY_STAND;
        T.eq("TS: the stand-test safety words", "If you feel dizzy or faint when you stand, sit or lie down at once.", stand);
        T.ok("TS: run G carries it with every status", GuidedRun.byId("G").safety.equals(stand));
        T.ok("TS: the stand card (EcgPage) and the morning reminder + note (EcgReminder) carry it", T.text(SRC + "EcgPage.java").contains("also offered by the morning reminder. " + stand) && T.text(SRC + "EcgReminder.java").contains("stand still 90 s. " + stand) && T.text(SRC + "EcgReminder.java").contains("Evening reminders stay plain readings. " + stand));
        T.ok("TS: SETUP no longer 'firmly'", !GuidedRun.SETUP.contains("firmly") && GuidedRun.SETUP.contains("steady, even contact"));
        // TV
        T.ok("TV: the 118 / 119 hint says 'first 30 s'; the verdict-check heuristics are named older", T.text(SRC + "EcgReport.java").contains("What the strap reported about its first 30 s (events 118 and 119)") && T.text(SRC + "EcgReport.java").contains("Older heuristics that separated the strap's results on 51 earlier readings"));
    }

    // ------------------------------------------------------------------ S1, S2, S4, S9, C2, C3
    static void s1() throws Exception {
        // a synthetic head: QRS-like spikes every 857 ms (R up, lead I), contact from the first sample (c = 1); B set 20 ms AFTER our first fiducial in the window
        int fs = 500, n = 70 * fs; double[] x = new double[n]; byte[] hf = new byte[n]; java.util.List<Integer> apex = new java.util.ArrayList<>();
        for (double tt = 0.4; tt < 69.5; tt += 0.857) { int k = (int) Math.round(tt * fs); apex.add(k); for (int i = -10; i <= 10; i++) if (k + i >= 0 && k + i < n) x[k + i] += 1000.0 * (1 - Math.abs(i) / 11.0); for (int i = 11; i <= 25; i++) if (k + i < n) x[k + i] -= 150.0 * Math.sin(Math.PI * (i - 11) / 14.0); }
        EcgR16Analyzer.Strip s = new EcgR16Analyzer.Strip(); s.headUv = x; s.headFlag = hf; s.leadOnC = 1;
        java.util.List<Integer> pk = EcgR16Analyzer.peaks(java.util.Arrays.copyOfRange(x, fs, n));
        int kB = -1; for (int k : apex) if (k > 3 * fs) { kB = k; break; }
        int kFound = -1; for (int p : pk) if (Math.abs(p + fs - kB) <= 15) kFound = p + fs;
        T.ok("S1: the synthetic beats are found by our detector (" + pk.size() + ")", pk.size() > 60 && kFound > 0);
        double fid = StrapDecode.strapMs(kFound, 1) + StrapDecode.FID_UP_MS;
        long B = Math.round(fid + 20);      // the strap's B 20 ms after our fiducial (held: 32 of 224 sat 15-27 ms before)
        StrapBeatCheck.Ev118 e = StrapBeatCheck.parse118(1L, ev118(0, 30, B + 857, B, 850, 950, 900, 35, 32, 31, 2));
        StrapDecode.Win w = StrapDecode.window(s, e, false);
        int expect = 0; for (int p : pk) { double f2 = StrapDecode.strapMs(p + fs, 1) + StrapDecode.FID_UP_MS; if (f2 >= B - 30 && f2 < StrapDecode.N1_END_MS) expect++; }
        T.ok("S1: window ok", w.ok);
        T.eq("S1: beat B (our fiducial 20 ms before B) is counted: n1 = beats from B - 30 ms to 30.3 s", expect, w.n1);
        T.ok("S1: with the old 4-ms slack it would have been lost (one fewer)", expect - 1 == countFrom(pk, fs, B - 4));
        T.eq("S1: slack constant 30 ms (R-up), 64 ms (R-down) unchanged", 30.0, StrapDecode.B_SLACK_MS); T.eq("S1: R-down slack", 64.0, StrapDecode.B_SLACK_INV_MS);
        // S2: 'Heart rate its way' numbers
        String hr = rowStarting(StrapDecode.clockRows(e, w), "Heart rate its way");
        T.ok("S2: held numbers (191 of 227, 1 of 43), not 'exact 50 of 51'", hr != null && hr.contains("191 of 227") && hr.contains("1 of 43") && !hr.contains("50 of 51") && hr.contains("last 30 s before its verdict"));
        // S4: E typical (median)
        String er = StrapDecode.eRows(e, w).get(0)[1];
        T.ok("S4: E is the TYPICAL height (median in the settled decode), not the MEAN; ours named as a mean", er.contains("TYPICAL") && er.contains("median") && !er.contains("the MEAN") && er.contains("the mean of"));
        StrapTrust.In di = new StrapTrust.In(); di.has118 = true; di.b = 6624; di.a = 7400; di.e = 900; di.c = 850; di.d = 950;
        StringBuilder tb = new StringBuilder(); for (String[] r : StrapTrust.evaluate(di).rows) tb.append(r[1]);
        T.ok("S4: StrapTrust says typical (median), not average", tb.toString().contains("smallest / typical (median) / largest") && !tb.toString().contains("average / largest"));
        // S9: result-2 reasons
        String v0 = StrapDecode.verdictWhy(2, 1); StringBuilder rr = new StringBuilder(); for (String[] r : StrapDecode.reasonRows(2, 15)) rr.append(r[1]); for (String[] r : StrapTrust.reasonRows(15)) rr.append(r[1]);
        T.ok("S9: bit 0 advice no longer 'press more firmly'", !v0.contains("firmly") && v0.contains("before evening"));
        T.ok("S9: bit 0 threshold about 176 uV, likely; bits 1-3 'not settled; best guess'; no 126", rr.toString().contains("about 176 uV") && rr.toString().contains("Likely set") && rr.toString().contains("Not settled; best guess") && rr.toString().contains("not settled; best guess") && !rr.toString().contains("126"));
        // C2 / C3
        T.ok("C2: 'your heart' (not 'his')", StrapBeatCheck.resultName(3).contains("your heart") && !T.text(SRC + "StrapDecode.java").replaceAll("(?m)^\\s*//.*$", "").contains("On his heart"));
        StrapBeatCheck.Result r = new StrapBeatCheck.Result(); r.strapResult = 1; r.e118 = e;
        T.ok("C3: N rule says likely", rowStarting(StrapBeatCheck.rows(r), "Strap beats N / n1 / n2").contains("N likely 30000"));
        T.ok("C3: A = likely the end of the first accepted interval", rowStarting(StrapDecode.clockRows(e, w), "First accepted interval ends (A)").contains("A = likely the end"));
    }
    static int countFrom(java.util.List<Integer> pk, int fs, double fromMs) { int c = 0; for (int p : pk) { double f2 = StrapDecode.strapMs(p + fs, 1) + StrapDecode.FID_UP_MS; if (f2 >= fromMs && f2 < StrapDecode.N1_END_MS) c++; } return c; }

    // ------------------------------------------------------------------ S3, K7, M2, S10, S12
    static void s3() throws Exception {
        //            records:   0  1  2  3  4  5  6  7
        int[] res1 = { 0, 0, 0, 1, 1, 1, 1, 1 }, st = { 1, 1, 1, 2, 2, 2, 2, 0 };
        int F = 0xFFFF;
        int[] at = StrapDecode.hrvPick(res1, st, new int[] { F, F, 12, 14, 14, 15, 15, 30 });
        T.ok("S3: a value in the verdict record -> that one (not the last of the reading)", at[0] == 14 && at[1] == StrapDecode.HRV_AT && at[2] == 3);
        int[] af = StrapDecode.hrvPick(res1, st, new int[] { F, F, F, F, F, 16, 18, 30 });
        T.ok("S3: none in the verdict record -> the first after it while state stays 2 (2 records later)", af[0] == 16 && af[1] == StrapDecode.HRV_AFTER && af[4] == 2);
        int[] ab = StrapDecode.hrvPick(res1, new int[] { 1, 1, 1, 2, 2, 0, 0, 0 }, new int[] { F, F, F, F, F, 20, 17, 19 });
        T.ok("S3: values that reappear in state 0 after an abort are never taken", ab[0] == -1 && ab[1] == StrapDecode.HRV_LEFT);
        int[] r2 = StrapDecode.hrvPick(new int[] { 0, 0, 0, 2, 2, 2, 2, 2 }, st, new int[] { F, F, F, F, F, 21, 21, F });
        T.ok("S3: result 2 -> not released; the later value is named, not used", r2[0] == -1 && r2[1] == StrapDecode.HRV_RES2 && r2[3] == 21);
        int[] nv = StrapDecode.hrvPick(new int[8], new int[] { 1, 1, 1, 1, 0, 0, 0, 0 }, new int[] { F, F, 13, 15, 22, 22, F, F });
        T.ok("S3: no verdict -> the last value in state 1 / 2, never state 0", nv[0] == 15 && nv[1] == StrapDecode.HRV_NOVERDICT);
        T.ok("S3: nothing at all -> none", StrapDecode.hrvPick(new int[8], new int[8], new int[] { F, F, F, F, F, F, F, F })[1] == StrapDecode.HRV_NONE);
        String w2 = StrapDecode.hrvSource(r2);
        StrapBeatCheck.Result r = new StrapBeatCheck.Result(); r.strapResult = 2; r.strapRmssd = -1; r.hrvSrc = w2;
        String row = rowStarting(StrapBeatCheck.rows(r), "Strap HRV (bytes 29-30, RMSSD)");
        StrapTrust.In in = new StrapTrust.In(); in.result = 2; in.hrvByte = -1;
        String tr = StrapTrust.hrvText(in, StrapTrust.evaluate(in));
        T.ok("S3: result 2: the strap HRV row and the trust line tell one story (not released; the later 21 ms not used)", row.startsWith("not released with its unreadable verdict") && row.contains("21 ms afterwards, which is not used") && tr.startsWith("not released (65535)") && tr.contains("93 of 93") && tr.contains("not used"));
        r.strapResult = 1; r.strapRmssd = 16; r.hrvSrc = StrapDecode.hrvSource(af);
        T.ok("S3: result 1: the row names its source (first value after the verdict, 2 s later)", rowStarting(StrapBeatCheck.rows(r), "Strap HRV (bytes 29-30, RMSSD)").startsWith("16 ms; agrees with a chest strap") && rowStarting(StrapBeatCheck.rows(r), "Strap HRV").contains("first value after the verdict (2 s later"));
        // M2: no stale counts, no 'earlier record'
        String rr = StrapDecode.reasonRows(2, 1).toString(); StringBuilder rs = new StringBuilder(); for (String[] x : StrapDecode.reasonRows(2, 1)) rs.append(x[1]); for (String[] x : StrapDecode.reasonRows(2, 0)) rs.append(x[1]); for (String[] x : StrapTrust.reasonRows(1)) rs.append(x[1]); for (String[] x : StrapTrust.reasonRows(0)) rs.append(x[1]);
        T.ok("M2: no '29 of 29', '16 of 29', '181 of 181' or 'earlier record' left", !rs.toString().contains("29 of 29") && !rs.toString().contains("16 of 29") && !rs.toString().contains("181 of 181") && !rs.toString().contains("earlier record") && rs.toString().contains("is not used here"));
        StrapBeatCheck.Ev118 stp = StrapBeatCheck.parse118(1L, ev118(1, 22, 0xFFFFFFFFL, 6624, 58, 176, 0x8000, 0, 0, 0, 0));
        T.ok("M2: not released because the strap's window stopped first", StrapDecode.hrvRows(-1, stp, null, null, 60).get(0)[1].contains("stopped after 22 s"));
        T.ok("M2: hrvRows: A + 31 rule, no B + 32 + D119", StrapDecode.hrvRows(-1, StrapBeatCheck.parse118(1L, ev118(0, 30, 7400, 6624, 850, 950, 900, 31, 30, 29, 2)), null, null, 60).get(0)[1].contains("about 31 kept beat intervals after A"));
        // K7
        EcgR16Analyzer.Strip s = new EcgR16Analyzer.Strip(); s.rawUv = new double[60 * 500];
        StrapDecode.HRV_PICK.put(s, new int[] { 40, StrapDecode.HRV_AT, 40, -1, 0 });
        EcgR16Analyzer.Result a = new EcgR16Analyzer.Result(); a.rrMs = new double[60]; a.rrTimeS = new double[60]; for (int i = 0; i < 60; i++) { a.rrMs[i] = 1000; a.rrTimeS[i] = i + 1; }
        a.timing = new RhythmRule.Timing(); a.timing.early = new boolean[60]; a.timing.early[30] = true;      // an early beat at 31 s; the window ends 40.3 s, 33 intervals back = 7.3 s
        T.ok("K7: an early beat inside the strap's last 31 kept intervals -> note", StrapDecode.earlyInHrvWindow(s, a));
        a.timing.early[30] = false; a.timing.early[3] = true;      // at 4 s: before the window
        T.ok("K7: an early beat before its window -> no note", !StrapDecode.earlyInHrvWindow(s, a));
        a.timing.early[3] = false; a.timing.early[45] = true;      // at 46 s: after the frame
        T.ok("K7: an early beat after the record of the value -> no note", !StrapDecode.earlyInHrvWindow(s, a));
        StrapBeatCheck.Result k = new StrapBeatCheck.Result(); k.strapResult = 1; k.strapRmssd = 50; k.hrvEarly = true;
        T.ok("K7: the strap HRV row says 'may be raised by an early beat' (INFERRED wording)", rowStarting(StrapBeatCheck.rows(k), "Strap HRV").contains("may be raised by an early beat inside its window"));
        // S10: the live line keeps the latched verdict after a contact break
        int[] lv = EcgPage.liveVerdict147(100, 1, 64, 0, 0L, 0, 0, 0);
        T.ok("S10: progress 100 / code 1 before the latch -> shown", lv != null && lv[0] == 1 && lv[1] == 64);
        lv = EcgPage.liveVerdict147(255, 0, 0, 0, 1234L, 1, 64, 0);
        T.ok("S10: frames 100/1 then 255/0 (contact broke): the latched verdict stays", lv != null && lv[0] == 1 && lv[1] == 64);
        T.ok("S10: no verdict yet -> nothing", EcgPage.liveVerdict147(60, 0, 0, 0, 0L, 0, 0, 0) == null);
        T.ok("S10: EcgPage's status line uses it after the 0.144.0 line", T.text(SRC + "EcgPage.java").contains("{ int[] lv147 = liveVerdict147(pg, cd, Live500.lastAvgHr, Live500.lastMask, Live500.verdictMs, Live500.verdictCode, Live500.verdictHr, Live500.verdictMask);") && T.text(SRC + "EcgPage.java").contains("if (lv147 != null && !(cd != 0 && pg == 100)) strap = "));
        // S12: a result-2 reading does not wait 30 s for an HRV
        long v = 100000L;
        T.eq("S12: after a result 2 the end rule sees the verdict time as the HRV time", v, EcgPage.hrvForEnd147(2, v, 0L));
        T.eq("S12: result 1 still waits for its HRV", 0L, EcgPage.hrvForEnd147(1, v, 0L));
        T.eq("S12: an HRV that came stays", 130000L, EcgPage.hrvForEnd147(2, v, 130000L));
        T.eq("S12: ReadingEnd stops at once after a result 2 with enough data", 1, ReadingEnd.decide(70000L, 60, 70, v, EcgPage.hrvForEnd147(2, v, 0L), v + 1000L));
        T.eq("S12: ... and a result 1 keeps waiting", 0, ReadingEnd.decide(70000L, 60, 70, v, EcgPage.hrvForEnd147(1, v, 0L), v + 1000L));
    }

    // ------------------------------------------------------------------ M3
    /** A 40-byte event 118 inner: marker 2, b1, b2, b3, b4 0, A, B, C, D, E, N, n1, n2, ..., b39. */
    static byte[] ev118(int b1, int b3, long A, long B, int C, int D, int E, long N, long n1, long n2, int b39) {
        byte[] x = new byte[40]; x[0] = 2; x[1] = (byte) b1; x[2] = (byte) (b39 == 3 ? 255 : 100 * b3 / 30); x[3] = (byte) b3;
        put32(x, 5, A); put32(x, 9, B); put16(x, 13, C); put16(x, 15, D); put16(x, 17, E); put32(x, 19, N); put32(x, 23, n1); put32(x, 27, n2); x[39] = (byte) b39; return x;
    }
    static void put32(byte[] x, int o, long v) { for (int i = 0; i < 4; i++) x[o + i] = (byte) (v >> (8 * i)); }
    static void put16(byte[] x, int o, int v) { x[o] = (byte) v; x[o + 1] = (byte) (v >> 8); }
    static String rowStarting(List<String[]> rows, String label) { for (String[] r : rows) if (r[0].startsWith(label)) return r[1]; return null; }

    static void m3() throws Exception {
        StrapBeatCheck.Ev118 st = StrapBeatCheck.parse118(1797000000L, ev118(1, 22, 0xFFFFFFFFL, 6624, 58, 176, 0x8000, 0, 0, 0, 0));
        StrapBeatCheck.Ev118 fl = StrapBeatCheck.parse118(1797000000L, ev118(0, 0, 0xFFFFFFFFL, 0xFFFFFFFFL, 0x7FFF, 0x8000, 0x7FFF, 0, 0, 0, 3));
        StrapBeatCheck.Ev118 ok = StrapBeatCheck.parse118(1797000000L, ev118(0, 30, 7400, 6624, 850, 950, 900, 31, 30, 29, 2));
        T.ok("M3: parse118 keeps b1 / b3 / b39", st.b1 == 1 && st.secs == 22 && st.end == 0 && fl.end == 3 && ok.end == 2 && ok.secs == 30);
        T.ok("M3: stopped with B present: not noBeats, but not done and no amplitude", !st.noBeats && !st.done() && st.stopped() && st.sentinelE() && !st.ampOk());
        T.ok("M3: failed: not done, placeholder E", fl.failed() && !fl.done() && fl.sentinelE() && !fl.ampOk());
        T.ok("M3: complete with a real E: amplitudes may show", ok.done() && ok.ampOk());
        byte[] shortIn = java.util.Arrays.copyOf(ev118(0, 30, 7400, 6624, 850, 950, 900, 31, 30, 29, 2), 31);
        StrapBeatCheck.Ev118 old = StrapBeatCheck.parse118(1L, shortIn);
        T.ok("M3: an older 31-byte payload (no byte 39) counts as done", old.end == -1 && old.done() && old.ampOk());
        StrapBeatCheck.Ev118 ok7 = StrapBeatCheck.parse118(1L, ev118(0, 30, 7400, 6624, 0x7FFF, 0x8000, 0x7FFF, 31, 30, 29, 2));
        T.ok("M3: complete but E = 0x7FFF (no beats measured) -> no amplitude", ok7.done() && !ok7.ampOk());

        StrapBeatCheck.Result r = new StrapBeatCheck.Result(); r.strapResult = 0; r.e118 = st;
        List<String[]> rows = StrapBeatCheck.rows(r); StringBuilder all = new StringBuilder(); for (String[] x : rows) all.append(x[0]).append(": ").append(x[1]).append('\n');
        T.ok("M3: stopped: one row 'stopped after 22 s of its 30-s window'", rowStarting(rows, "Event 118").startsWith("stopped after 22 s of its 30-s window"));
        T.ok("M3: stopped: no 32768, no C / E, no N / n1 / n2 row", !all.toString().contains("32768") && !all.toString().contains("C / E") && rowStarting(rows, "Strap beats N / n1 / n2") == null);
        r.e118 = fl; rows = StrapBeatCheck.rows(r);
        T.ok("M3: failed: 'failed: no contact run'", rowStarting(rows, "Event 118").startsWith("failed: no contact run"));
        r.e118 = ok; rows = StrapBeatCheck.rows(r);
        T.ok("M3: complete: amplitude row with C / E (typical = median)", rowStarting(rows, "Strap amplitude E / C / D").startsWith("900 / 850 / 950 uV  (typical / smallest / largest beat") && rowStarting(rows, "Strap amplitude E / C / D").contains("C / E = 0.94"));
        r.e118 = ok7; rows = StrapBeatCheck.rows(r);
        T.ok("M3: complete with placeholder E: 'none: placeholders'", rowStarting(rows, "Strap amplitude E / C / D").startsWith("none") && !rowStarting(rows, "Strap amplitude E / C / D").contains("32767"));
        r.e118 = null; rows = StrapBeatCheck.rows(r);
        T.ok("M3: not received: says the strap sends it at every stop (no '30 s window' excuse)", rowStarting(rows, "Event 118").contains("sends it at every stop") && !rowStarting(rows, "Event 118").contains("shorter than"));
        T.ok("M3: StrapDecode.eRows: none for stopped / failed / placeholder, one for complete", StrapDecode.eRows(st, null).isEmpty() && StrapDecode.eRows(fl, null).isEmpty() && StrapDecode.eRows(ok7, null).isEmpty() && StrapDecode.eRows(ok, null).size() == 1);
        EcgR16Analyzer.Strip s1 = new EcgR16Analyzer.Strip(); s1.leadOnC = 1; StrapDecode.Win w = StrapDecode.window(s1, st, false);
        T.ok("M3: StrapDecode.window on a stopped window: not compared, says why", !w.ok && w.why.contains("stopped after 22 s"));

        // trust: the 30 / 30 false 'misplaced detection' headline is gone
        EcgR16Analyzer.Strip s = new EcgR16Analyzer.Strip(); s.strapResult = 0; s.strapHr = -1; s.strapRmssd = -1; s.leadOnC = 1;
        StrapBeatCheck.Result c = new StrapBeatCheck.Result(); c.e118 = st;
        StrapTrust.In in = StrapDecode.trustIn(s, c, null);
        T.ok("M3: trustIn: a stopped window is not a usable 118 (has118 false, end 0, 22 s)", !in.has118 && in.end118 == 0 && in.secs118 == 22 && in.e == -1);
        StrapTrust.Verdict v = StrapTrust.evaluate(in); StringBuilder vt = new StringBuilder(v.headline); for (String[] x : v.rows) vt.append(x[1]);
        T.ok("M3: trust: no ceExtra, no 'misplaced', no 'less reliable' on a stopped window", !v.ceExtra && !vt.toString().contains("misplaced") && !vt.toString().contains("less reliable"));
        T.ok("M3: trust HRV words: stopped after 22 s", StrapTrust.hrvText(in, v).contains("stopped after 22 s"));
        c.e118 = fl; in = StrapDecode.trustIn(s, c, null);
        T.ok("M3: trust HRV words: failed", StrapTrust.hrvText(in, StrapTrust.evaluate(in)).contains("failed"));
        StrapTrust.In di = new StrapTrust.In(); di.has118 = true; di.b = 6624; di.a = 7400; di.e = 0x8000; di.c = 58; di.d = 176;
        T.ok("M3: StrapTrust filled directly with a placeholder E: no C / E flag", !StrapTrust.evaluate(di).ceExtra && Double.isNaN(StrapTrust.evaluate(di).ce));
        di.e = 900; di.c = 700;
        T.ok("M3: a real E still flags C / E under 0.85", StrapTrust.evaluate(di).ceExtra);
        c.e118 = ok; in = StrapDecode.trustIn(s, c, null);
        T.ok("M3: trustIn from a complete window passes C / D / E", in.has118 && in.e == 900 && in.c == 850 && in.d == 950);

        // Baseline: no placeholder in the E usual
        Map<String, String> notes = new HashMap<>(); notes.put("ev118_E", "32768");
        Map<String, String> meta = new HashMap<>(); meta.put("ecg-grade", "A");
        T.ok("M3: Baseline ignores an ev118_E note of 32768 / 32767", Double.isNaN(Baseline.fromStored(1797000000L, TimeZone.getTimeZone("UTC"), notes, meta, new HashMap<String, Double>(), "A", 0.06358).val(Baseline.E)));
        notes.put("ev118_E", "702");
        T.eq("M3: ... and keeps a real E", 702.0, Baseline.fromStored(1797000000L, TimeZone.getTimeZone("UTC"), notes, meta, new HashMap<String, Double>(), "A", 0.06358).val(Baseline.E));
    }

    // ------------------------------------------------------------------ M1
    static Baseline.Reading rd(long ts, String copy, double hr, double hrv) {
        Baseline.Reading r = new Baseline.Reading(); r.ts = ts; r.localDay = Math.floorDiv(ts, 86400L); r.hour = 20.0; r.copy = copy; r.grade = "A";
        r.put(Baseline.HR, hr); r.put(Baseline.HRV, hrv); return r;
    }

    static void m1() throws Exception {
        // the table: every window edge, in and out
        for (int i = 0; i < LabMark.WINDOWS.length; i++) {
            long f = LabMark.WINDOWS[i][0], t = LabMark.WINDOWS[i][1];
            T.ok("M1: window " + LabMark.WINDOW_NAME[i] + ": one second before = out of it", LabMark.whyTime("A", f - 1).isEmpty());
            T.eq("M1: window " + LabMark.WINDOW_NAME[i] + ": first second = in", LabMark.WINDOW_NAME[i], LabMark.whyTime("A", f));
            T.eq("M1: window " + LabMark.WINDOW_NAME[i] + ": last second (hh:mm:59) = in, every copy", LabMark.WINDOW_NAME[i], LabMark.whyTime("C", t));
            T.ok("M1: window " + LabMark.WINDOW_NAME[i] + ": one second after = out of it", LabMark.whyTime("A", t + 1).isEmpty());
            T.eq("M1: window " + LabMark.WINDOW_NAME[i] + ": ends on a minute's last second", 59L, (t + 0) % 60);
        }
        T.eq("M1: twelve blocks (15 Nov, 22 Nov x3, 23 Nov, 24 Nov, 26 Nov, 28 Nov, 29 Nov, 3 Dec, 5 Dec, 12 Dec; the four other ECGCONTACT D0 rig blocks added by the main session)", 12, LabMark.WINDOWS.length);
        for (int i = 1; i < LabMark.WINDOWS.length; i++) T.ok("M1: windows in time order, not overlapping (" + i + ")", LabMark.WINDOWS[i][0] > LabMark.WINDOWS[i - 1][1]);
        T.eq("M1: 15 Nov 13:30:00 UTC", 1794749400L, LabMark.WINDOWS[0][0]); T.eq("M1: 23 Nov 21:05:59 UTC", 1795467959L, LabMark.WINDOWS[4][1]);
        T.eq("M1: 5 Dec 13:05:00 UTC", 1796475900L, LabMark.WINDOWS[10][0]); T.eq("M1: 12 Dec 15:30:59 UTC", 1797089459L, LabMark.WINDOWS[11][1]);
        T.eq("M1: a held reading in the 12 Dec block (15:24) is out", "12 Dec rig block", LabMark.whyTime("A", 1797089079L));
        T.eq("M1: a held reading in the 15 Nov block (13:36) is out", "15 Nov rig block", LabMark.whyTime("A", 1794749761L));
        T.eq("M1: 26 Nov 20:37:00 UTC", 1795725420L, LabMark.WINDOWS[6][0]); T.eq("M1: 3 Dec 15:58:59 UTC", 1796313539L, LabMark.WINDOWS[9][1]);
        T.ok("M1: 28 Nov 21:50 (a real heart reading) stays", LabMark.whyTime("A", 1795902605L).isEmpty());
        // subject D
        T.ok("M1: subject D: strap B 20:47:03 = his", LabMark.whyTime("B", 1797367623L).isEmpty());
        T.ok("M1: subject D: strap B 20:47:04 = out", !LabMark.whyTime("B", 1797367624L).isEmpty());
        T.ok("M1: subject D: strap B 20:51:58 = out, 20:51:59 = his", !LabMark.whyTime("B", 1797367918L).isEmpty() && LabMark.whyTime("B", 1797367919L).isEmpty());
        T.ok("M1: subject D rule is strap B only", LabMark.whyTime("A", 1797367700L).isEmpty() && LabMark.whyTime("C", 1797367700L).isEmpty());
        // earlier owners
        T.ok("M1: strap B / C one second before 21 Nov 00:00 UTC = earlier owner", LabMark.whyTime("B", 1795219199L).contains("earlier owner") && LabMark.whyTime("C", 1795219199L).contains("earlier owner"));
        T.ok("M1: strap B / C from 21 Nov 00:00 UTC = his", LabMark.whyTime("B", 1795219200L).isEmpty() && LabMark.whyTime("c", 1795219200L).isEmpty());
        T.ok("M1: strap A before 21 Nov = his", LabMark.whyTime("A", 1795000000L).isEmpty() && LabMark.whyTime("", 1795000000L).isEmpty());
        // test signal
        T.ok("M1: RMSSD 2 ms over 30 pairs = test signal", LabMark.testSignal(2.0, 30) && !LabMark.why("A", 1797000000L, 2.0, 30).isEmpty());
        T.ok("M1: RMSSD 3 ms over 30 pairs = his", !LabMark.testSignal(3.0, 30) && LabMark.why("A", 1797000000L, 3.0, 30).isEmpty());
        T.ok("M1: RMSSD 1 ms over 29 pairs = not called a test signal", !LabMark.testSignal(1.0, 29));
        T.ok("M1: unknown HRV or pairs = no test-signal call", !LabMark.testSignal(Double.NaN, 40) && !LabMark.testSignal(1.0, Double.NaN));
        double[] per = new double[50], hum = new double[50];
        for (int i = 0; i < 50; i++) { per[i] = 2.0 * Math.round(i * 857.3 / 2.0); hum[i] = i * 900.0 + 25.0 * Math.sin(i * 1.7); }
        double[] hp = LabMark.rmssdOf(per), hh = LabMark.rmssdOf(hum);
        T.ok("M1: rmssdOf: an exactly periodic signal on the 2-ms grid -> RMSSD <= 2 ms over >= 30 pairs (" + hp[0] + ", " + hp[1] + ")", LabMark.testSignal(hp[0], hp[1]));
        T.ok("M1: rmssdOf: a beat series with real variation -> not a test signal (" + Math.round(hh[0]) + " ms)", !LabMark.testSignal(hh[0], hh[1]) && hh[0] > 20);
        double[] gap = per.clone(); for (int i = 25; i < 50; i++) gap[i] += 3000;
        T.ok("M1: rmssdOf: a contact gap (one long interval) is left out, not counted as variation", LabMark.rmssdOf(gap)[0] <= 2.0);

        // Baseline: the band of a fixture without lab rows is unchanged when lab rows are added; the lab rows are counted
        Baseline.Reading t = rd(1797800000L, "A", 64, 14);
        List<Baseline.Reading> clean = new ArrayList<>(), mixed = new ArrayList<>();
        for (int i = 0; i < 12; i++) { Baseline.Reading r = rd(1797100000L + i * 50000L, "A", 60 + i, 10 + i); clean.add(r); mixed.add(r); }
        Baseline.Reading l1 = rd(1795726000L, "A", 120, 1); l1.excl = LabMark.why("A", l1.ts, 1, 40);
        Baseline.Reading l2 = rd(1797367700L, "B", 95, 30); l2.copy = "A";      // excl set below by the strap rule on strap B
        l2.excl = LabMark.why("B", l2.ts, 30, 40);
        Baseline.Reading l3 = rd(1797500000L, "A", 150, 1); l3.excl = LabMark.why("A", l3.ts, 1.0, 120);
        mixed.add(l1); mixed.add(l2); mixed.add(l3);
        Baseline.Options o = new Baseline.Options(); o.byTimeOfDay = false; o.maxWindowDays = 900; o.windowDays = 900;
        Baseline.Band b0 = Baseline.band(clean, t, Baseline.HR, o), b1 = Baseline.band(mixed, t, Baseline.HR, o);
        T.ok("M1: Baseline band without lab rows has a usual", b0.enough && b0.n == 12);
        T.ok("M1: Baseline band unchanged when the lab / test / subject-D rows are added (" + b0.p10 + "-" + b0.p90 + ")", b1.n == 12 && b1.p10 == b0.p10 && b1.p90 == b0.p90 && b1.med == b0.med);
        T.eq("M1: Baseline counts them apart (outExcl; subject D on B is a strap rule, here entered as copy A to reach the rule)", 3, b1.outExcl);
        T.eq("M1: recent() leaves them out too", 3, Baseline.recent(mixed, t, Baseline.HR, o, 3).size());
        T.ok("M1: recent() newest is a clean reading", Baseline.recent(mixed, t, Baseline.HR, o, 1).get(0).excl.isEmpty());
        T.ok("M1: only() keeps excl (the Trends series re-put the value)", l1.only(Baseline.HRV, 1).excl.equals(l1.excl) && l1.only(Baseline.HRV, 1).labOut());
        T.eq("M1: Baseline.VERSION bumped (every cached band and the store made again)", "B5", Baseline.VERSION);
        // fromStored: the rule from the report's own numbers and the strap copy
        Map<String, String> meta = new HashMap<>(); meta.put("ecg-grade", "A"); meta.put("ecg-hr", "70"); meta.put("ecg-hrv", "1"); meta.put("ecg-hrvn", "60");
        Map<String, String> notes = new HashMap<>();
        Baseline.Reading fs = Baseline.fromStored(1797000000L, TimeZone.getTimeZone("UTC"), notes, meta, new HashMap<String, Double>(), "A", 0.06358);
        T.ok("M1: fromStored: report HRV 1 ms over 60 pairs -> test signal", fs.excl.startsWith("test signal") && fs.labOut());
        meta.put("ecg-hrv", "14");
        T.ok("M1: fromStored: HRV 14 ms -> counts", Baseline.fromStored(1797000000L, TimeZone.getTimeZone("UTC"), notes, meta, new HashMap<String, Double>(), "A", 0.06358).excl.isEmpty());
        T.ok("M1: fromStored: in the 3 Dec block -> out", Baseline.fromStored(1796300000L, TimeZone.getTimeZone("UTC"), notes, meta, new HashMap<String, Double>(), "A", 0.06358).excl.equals("3 Dec lab block"));
        notes.put("app", "0.140.0-pro-B");
        T.ok("M1: fromStored: copy from the app note (B) before 21 Nov -> earlier owner", Baseline.fromStored(1795100000L, TimeZone.getTimeZone("UTC"), notes, meta, new HashMap<String, Double>(), "A", 0.06358).excl.contains("earlier owner"));
        meta.remove("ecg-hrvn"); meta.put("ecg-hrv", "1"); Map<String, Double> tx = new HashMap<>(); tx.put("beats", 80.0); notes.clear();
        T.ok("M1: fromStored: an older report without ecg-hrvn uses its beats - 1 as the pairs", Baseline.fromStored(1797000000L, TimeZone.getTimeZone("UTC"), notes, meta, tx, "A", 0.06358).excl.startsWith("test signal"));

        // Trends series: a LabMark reading leaves every series (noise and clean beats too) and is counted
        List<TrendSeries.EcgPoint> pts = new ArrayList<>();
        for (int i = 0; i < 4; i++) { TrendSeries.EcgPoint p = new TrendSeries.EcgPoint(); p.ts = 1797100000L + i * 3600L; p.grade = "A"; p.hr = 60 + i; p.rmssd = 12; p.noise = 15; p.beats = 50; p.base = rd(p.ts, "A", p.hr, 12); pts.add(p); }
        TrendSeries.EcgPoint lp = new TrendSeries.EcgPoint(); lp.ts = 1795727000L; lp.grade = "A"; lp.hr = 120; lp.rmssd = 1; lp.noise = 10; lp.beats = 90; lp.base = rd(lp.ts, "A", 120, 1); lp.base.excl = LabMark.whyTime("A", lp.ts);
        pts.add(0, lp);
        T.ok("M1: EcgPoint.good() false for a LabMark reading, true for his", !lp.good() && lp.labOut() && pts.get(1).good());
        TrendSeries.EcgPoint sim = new TrendSeries.EcgPoint(); sim.ts = 1797200000L; sim.grade = "A"; sim.base = rd(sim.ts, "A", 70, 30); sim.base.sim = true;
        T.ok("M1: EcgPoint: a Lab S run (base.sim) is out of the series too", !sim.good());
        TrendSeries.EcgPoint nob = new TrendSeries.EcgPoint(); nob.ts = 1795727000L; nob.grade = "A";
        T.ok("M1: EcgPoint without a Baseline reading: the time rule still applies", nob.labOut() && !nob.good());
        for (TrendSeries.Series s : TrendSeries.ecg(pts)) {
            if (s.name.equals("ECG heart rate")) T.ok("M1: Trends heart-rate series drops the lab reading (" + s.size() + ", left out " + s.labOut + ")", s.size() == 4 && s.labOut == 1);
            if (s.name.equals("Signal noise")) T.ok("M1: Trends noise series (any grade) drops it too", s.size() == 4 && s.labOut == 1);
            if (s.name.equals("Clean beats")) T.ok("M1: Trends clean-beats series drops it too", s.size() == 4 && s.labOut == 1);
        }

        // pooled card
        List<PooledSegments.Reading> pool = new ArrayList<>();
        for (int i = 0; i < 3; i++) { PooledSegments.Reading r = new PooledSegments.Reading(); r.unix = 1797100000L + i * 1000; r.res = 1; r.n = 40; r.rUv = 900; r.rrMs = 900; pool.add(r); }
        PooledSegments.Reading pl = new PooledSegments.Reading(); pl.unix = 1796300000L; pl.res = 1; pl.n = 40; pl.rUv = 900; pl.rrMs = 857; pool.add(pl);
        T.eq("M1: pooled summarize leaves out a stored line from a lab block", 3, PooledSegments.summarize(pool, "", 0, "A").readings);
        PooledSegments.Reading pb = new PooledSegments.Reading(); pb.unix = 1795100000L; pb.res = 1; pb.n = 40; pb.rUv = 900; pb.rrMs = 900; pool.add(pb);
        T.eq("M1: pooled summarize on strap B leaves out a line before 21 Nov", 3, PooledSegments.summarize(pool, "", 0, "B").readings);
        T.eq("M1: ... strap A keeps it", 4, PooledSegments.summarize(pool, "", 0, "A").readings);
        int[] pbeats = new int[50], hbeats = new int[50]; for (int i = 0; i < 50; i++) { pbeats[i] = (int) Math.round(i * 428.5); hbeats[i] = (int) Math.round(i * 450 + 12 * Math.sin(i * 1.7)); }
        T.ok("M1: pooled addReading skips a test signal (exactly periodic beats)", PooledSegments.labOut147("", "A", 1797100000L, pbeats));
        T.ok("M1: pooled addReading keeps his beats", !PooledSegments.labOut147("", "A", 1797100000L, hbeats));
        T.ok("M1: pooled addReading skips Lab S and guided runs (S1, A, H, X), keeps E / F still runs", PooledSegments.labOut147("S1", "A", 1797100000L, hbeats) && PooledSegments.labOut147("A", "A", 1797100000L, hbeats)
                && PooledSegments.labOut147("H", "A", 1797100000L, hbeats) && PooledSegments.labOut147("X", "A", 1797100000L, hbeats) && !PooledSegments.labOut147("E", "A", 1797100000L, hbeats));
        T.ok("M1: pooled addReading skips a reading in a LabMark block", PooledSegments.labOut147("", "A", 1795726000L, hbeats));

        // Readings page
        ReadingsIndex.Item it = new ReadingsIndex.Item(); it.ts = 1795726000L; it.kind = ReadingsIndex.ORDINARY; it.code = "ECG";
        ReadingsIndex.stamp(it, TimeZone.getTimeZone("UTC"));
        T.ok("M1: Readings page: an ordinary reading in a lab block -> Lab shelf, badge LAB, reason searchable", it.kind == ReadingsIndex.LAB && "LAB".equals(it.code) && it.hay.contains("26 nov lab block"));
        ReadingsIndex.Item ld = new ReadingsIndex.Item(); ld.ts = 1795726000L; ld.kind = ReadingsIndex.LEAD; ld.code = "L1";
        ReadingsIndex.stamp(ld, TimeZone.getTimeZone("UTC"));
        T.ok("M1: Readings page: a lead run keeps its shelf and code", ld.kind == ReadingsIndex.LEAD && ld.code.equals("L1"));
        ReadingsIndex.Item ts = new ReadingsIndex.Item(); ts.ts = 1797000000L; Baseline.Reading br = rd(ts.ts, "A", 70, 1); br.excl = LabMark.why("A", ts.ts, 1, 60);
        ReadingsIndex.markLab147(ts, br); ReadingsIndex.stamp(ts, TimeZone.getTimeZone("UTC"));
        T.ok("M1: Readings page: markLab147 with a test-signal Baseline reading -> LAB", ts.kind == ReadingsIndex.LAB && ts.hay.contains("test signal"));
        ReadingsIndex.Item ok = new ReadingsIndex.Item(); ok.ts = 1797000000L; ReadingsIndex.markLab147(ok, rd(ok.ts, "A", 70, 14)); ReadingsIndex.stamp(ok, TimeZone.getTimeZone("UTC"));
        T.ok("M1: Readings page: his reading stays ordinary", ok.kind == ReadingsIndex.ORDINARY && ok.code.equals("ECG"));
        T.ok("M1: LabMark is pure (no Android)", !T.text(SRC + "LabMark.java").contains("android."));
    }
}
