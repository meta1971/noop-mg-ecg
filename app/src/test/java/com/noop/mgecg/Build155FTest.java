package com.noop.mgecg;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** 0.155.0 (RVFIX, WORDS): the findings of the reviews: which readings feed an averaged beat, the P wave's place and way up, the QT rule fitted on the phone, the limit checks, the ankle copy, the safety lines.
 *  All numbers are invented. */
public final class Build155FTest {
    static final String SRC = "app/src/main/java/com/noop/mgecg/";
    /** A strap's beats with one bump of h uV at t ms before the spike. */
    static LightLeads.Beats bump(final double t, final double h, int usual) {
        LeadPacket p = Build155LTest.pack("L1", "A", "I", 1L, new Build155LTest.F() { @Override public double at(double x) { return Build155LTest.g(x, t, 10, h) + Build155LTest.g(x, 0, 9, 700); } }, 8, null, 60); LightLeads.Beats b = LightLeads.beatsOf("Wrist", p, 0, false); b.usual = usual; return b;
    }
    static String head(LightLeads.Beats b) { return LightLeads.pHead(Collections.singletonList(b)); }
    static ReadingsIndex.Item item(String word) { ReadingsIndex.Item it = new ReadingsIndex.Item(); it.grade = "A"; it.rhythm = word; return it; }
    static Baseline.Reading reading(double rr, double qt, String lead) { Baseline.Reading r = new Baseline.Reading(); r.lead = lead; r.put(Baseline.QT, qt); r.put(Baseline.QTC, qt / Math.cbrt(rr)); return r; }

    public static void main(String[] z) throws Exception {
        T.suite("Build155FTest");
        // ---- only Regular readings
        for (String w : new String[] { "AF-like", "AF-like pattern", "Inconclusive", "Not judged", "Early beats", "-", "", null }) T.ok("not from a reading called " + w, !LightBeats.takes(item(w))); T.ok("Regular feeds it", LightBeats.takes(item("Regular")));
        String head = "<meta name=\"ecg-grade\" content=\"A\"><meta name=\"ecg-rhythm\" content=\"%s\">"; T.eq("a lead run's report with another word gives no beat", "", LightBeats.shot("k", 1L, String.format(head, "Inconclusive")).beat);
        T.ok("the word is asked before the beat is taken, and the old cache is dropped", T.text(SRC + "LightBeats.java").contains("&& regular155(OwnRange.meta(head, \"ecg-rhythm\")) && rec(") && LightBeats.CACHE_V == 2);
        // ---- the P wave: its place and its way up
        LightLeads.Beats ok = bump(-130, 80, 1), late = bump(-84, 80, 1), down = bump(-130, -80, 1), free = bump(-130, -80, 0), low = bump(-130, 1, 1);
        T.ok("a bump at its place, upright: clear", ok.clear() && !ok.edge); T.ok("at the end of the stretch: not clear", late.edge && !late.clear() && late.many() > 5); T.ok("upside down in lead I: not clear", !down.edge && !down.clear()); T.ok("a lead without a known way up: clear", free.clear());
        T.eq("its headline", "A bump, but not a clear P wave", head(late)); T.eq("the same upside down", "A bump, but not a clear P wave", head(down)); T.ok("the line under it", LightLeads.pLine(down).contains("not where or not the way up")); T.eq("nothing there", "The P wave is too faint to be sure of here", head(low));
        T.ok("the bright label only when clear", LightLeads.pwave(Collections.singletonList(down), 1L, Build155LTest.UK, false).contains("\"sure\":0") && LightLeads.pwave(Collections.singletonList(ok), 1L, Build155LTest.UK, false).contains("\"sure\":1"));
        String run = LightLeads.pwave(Collections.singletonList(ok), 1L, Build155LTest.UK, true); T.ok("a lead run has no rhythm word: only a bump", run.contains("\"head\":\"A bump where the P wave usually is\"") && run.contains("does not judge the rhythm") && run.contains("\"run\":1") && T.text("app/src/main/assets/light/pwave.html").contains("D.run?'bump':'P wave'"));
        T.eq("a faint one stays faint", "The P wave is too faint to be sure of here", LightLeads.pHead(Collections.singletonList(low), true));
        List<LeadPacket> all = new ArrayList<>(); for (int i = 0; i < 5; i++) { final double h = i == 0 ? -100 : 0; long at = 1790000000000L - i * 86400000L; all.add(Build155LTest.pack("L1", "A", TriGo.role("L1", "A"), at, new Build155LTest.F() { @Override public double at(double t) { return Build155LTest.I(t); } }, 8, null, 90)); all.add(Build155LTest.pack("L1", "C", TriGo.role("L1", "C"), at, new Build155LTest.F() { @Override public double at(double t) { return Build155LTest.III(t) + Build155LTest.g(t, -150, 16, h); } }, 8, null, 90)); }
        List<LightLeads.Run> rs = LightLeads.runs(all, 9); T.eq("five runs", 5, rs.size()); T.ok("the ankle's bump is the other way up than in his other runs: not clear", LightLeads.beatsOf(rs.get(0)).get(1).clear() && !LightLeads.pBeats(rs, 0).get(1).clear()); T.ok("the others are", LightLeads.pBeats(rs, 1).get(1).clear()); T.eq("two others are too few to say", 0, LightLeads.pBeats(rs.subList(0, 3), 0).get(1).usual);
        // ---- the QT rule
        Random q = new Random(4); int n = 80; double[] rr = new double[n], qt = new double[n]; for (int i = 0; i < n; i++) { rr[i] = 0.75 + 0.4 * i / n; qt[i] = 410 * Math.pow(rr[i], 0.30) + 5 * q.nextGaussian(); } qt[7] += 70; qt[60] -= 80;
        LightQt.Rule r = LightQt.fit(rr, qt); T.ok("the rule behind the numbers comes back: " + r.text(), r.own && r.n == n && Math.abs(r.a - 410) < 3 && Math.abs(r.b - 0.30) < 0.03); T.ok("kept as text and read back", LightQt.of(r.text()).a == r.a && LightQt.of(r.text()).b == r.b && LightQt.of(r.text()).own && LightQt.of("x") == null && LightQt.of("400,0.9,1,50") == null);
        double[] same = new double[n]; java.util.Arrays.fill(same, 0.98); LightQt.Rule g = LightQt.fit(same, qt); T.ok("one rate only: the general shape at his middle", !g.own && g.b == 1 / 3.0 && g.n == n); T.ok("said so", LightQt.how(g).contains("general rule (Fridericia)") && LightQt.how(r).contains("your own readings") && !LightQt.how(r).contains("general"));
        LightQt.Rule f = LightQt.fit(new double[] { 1, 0.9, 1.1, 1, 1 }, new double[] { 420, 420 * Math.cbrt(0.9), 420 * Math.cbrt(1.1), 420, 420 }); T.ok("five readings: the general rule through them", !f.own && Math.abs(f.a - 420) < 0.01); LightQt.Rule e = LightQt.fit(new double[0], new double[0]); T.ok("none: a common value, and the page says it", !e.own && e.a == 400 && LightQt.how(e).contains("too few readings"));
        for (int i = 0; i < n; i++) qt[i] = 400 * Math.pow(rr[i], 0.9); T.eq("the power is held in its range", LightQt.B_HI, LightQt.fit(rr, qt).b); for (int i = 0; i < n; i++) qt[i] = 400; T.eq("and below", LightQt.B_LO, LightQt.fit(rr, qt).b);
        List<Baseline.Reading> l = new ArrayList<>(); for (int i = 0; i < n; i++) l.add(reading(rr[i], 400 * Math.pow(rr[i], 0.35), "I@wrist L")); for (int i = 0; i < 20; i++) l.add(reading(1, 480, "III@ankle L")); r = LightBodyRead.qtOf(l); T.ok("from QT and QTc, one lead only: " + r.text(), r.own && r.n == n && Math.abs(r.a - 400) < 0.5 && Math.abs(r.b - 0.35) < 0.002);
        String lb = T.text(SRC + "LightBody.java") + T.text(SRC + "LightQt.java") + T.text(SRC + "LightBodyRead.java"); T.ok("no fitted number in the code", !lb.matches("(?s).*(0\\.393|0\\.355|QT_A|QT_B).*")); T.ok("only readings the averages may use, never on the main thread", lb.contains("if (LightBeats.takes(it)) ok.put(") && T.text(SRC + "LightBody.java").indexOf("qtRule") < 0);
        // ---- limits that lead to advice
        MetricMeaning qc = MetricMeaning.get(MetricMeaning.QTC), qs = MetricMeaning.get(MetricMeaning.QRS); int less = 0; for (double v = 380; v < 480; v += 0.5) for (boolean i : new boolean[] { true, false }) if (qc.forHigh(v, i) < v + 8.3 - 1e-9) less++; for (double v = 60; v < 160; v++) if (qs.forHigh(v, true) < v + 10) less++; T.eq("no reading is held against a limit with less than 0.153 added", 0, less);
        T.ok("QTc 443 is above, the estimate shown would be 448", ReadingSummary.judge(qc, 443, null).adult == ReadingSummary.AD_EDGE_HI && ReadingSummary.judge(qc, 443, null).clause.contains("checked as 451 ms (8.3 ms added") && qc.forRange(443, true) == 448); T.ok("and QTc 441 is inside", ReadingSummary.judge(qc, 441, null).adult == ReadingSummary.AD_IN); T.ok("an ankle reading too", ReadingSummary.judge(qc, 443, null, false).adult == ReadingSummary.AD_EDGE_HI);
        String op = T.text(SRC + "EcgOpinion.java"); T.ok("the QTc item uses it", op.contains("qtc = mq.forHigh(qtcHead, r.leadI155)") && op.contains("if (qtc >= 500)") && op.contains("} else if (qtc >= lim) {") && op.contains("Math.round(qEst), mq.leadOffset)"));
        T.ok("the doctor words name the same step", qc.doctor.contains("has added 8.3 ms") && qs.range.contains("plus 10 ms above that") && qs.range.contains("90 to 98 ms"));
        // ---- the ankle copy
        Map<String, String> none = new HashMap<>(), wr = new HashMap<>(), role = new HashMap<>(); none.put("pos", " "); wr.put("pos", "Wrist"); role.put("lead_role", "III: left ankle; x");
        T.ok("copy C, nothing noted: not the wrist", !LeadEstimate.leadI("I@wrist L", none, true) && !LeadEstimate.leadI(null, null, true) && !LeadEstimate.leadIFrom("", true) && !LeadEstimate.leadIFrom(null, true)); T.ok("copy A as before", LeadEstimate.leadI("I@wrist L", none, false) && LeadEstimate.leadI(null, null, false) && LeadEstimate.leadIFrom(null, false)); T.ok("copy C with a note goes by it", LeadEstimate.leadI("I@wrist L", wr, true) && !LeadEstimate.leadI("III@ankle L", role, true) && LeadEstimate.leadIFrom("Wrist", true));
        T.ok("both reports ask it so", T.text(SRC + "EcgReport.java").contains("LeadEstimate.leadI(mn.target == null ? null : mn.target.lead, notes, CopyB.C)") && T.text(SRC + "OnePage.java").split("leadIFrom\\(d\\.position, CopyB\\.C\\)").length == 3);
        // ---- one contact line, safety words, small ones
        T.ok("no 'Contact: good' under 'poor contact'", T.text(SRC + "EcgPage.java").contains("Labels.poorContact(Live500.offSec, (int) Math.round(dur)) != null ? \"\" : ContactOhm.line("));
        EcgR16Analyzer.Result eb = early(); EcgOpinion.Result o = EcgOpinion.build(eb, EcgReport.grade(eb)); StringBuilder ask = new StringBuilder(); for (String s : o.ask) ask.append(s).append('\n'); T.eq("a reading with early beats", "Early beats", EcgReport.rhythmTile(eb)[0]); T.ok("goes to the doctor's list", ask.toString().contains("worth showing to a doctor")); 
        String rep = T.text(SRC + "EcgReport.java"); T.ok("and the report says repeat it, and when to speak to a doctor", rep.contains("which are common. A short reading can miss a rhythm that comes and goes, so repeat it. Speak to a doctor if it keeps happening, if you feel the early beats often or if you feel unwell."));
        T.eq("no beats, no average", 0, WeightBeat.of(new ArrayList<double[]>(), 200, 900).length); T.ok("one beat has no noise figure", Double.isNaN(WeightBeat.noise(Collections.singletonList(new double[575]), 200, 900)));
        T.ok("the wire check starts without the cuff question too", LeadPads.is("PDL1") && T.text(SRC + "EcgPage.java").contains("if (LeadPads.is(lrun)) { a.triGo(lrun); return; }"));
        T.ok("a page made while a file could not be read is not kept", T.text(SRC + "LightMore.java").contains("if (!s.stop() && !bad) keep(") && T.text(SRC + "LightMore.java").contains("if (!s.stop() && !bad[0]) keep("));
        System.exit(T.done());
    }
    /** An even heart of 60 with a few beats that come early. */
    static EcgR16Analyzer.Result early() {
        double[] x = new double[45000]; double t = 0.5; for (int k = 0; t < 89.4; k++) { boolean e = k % 20 == 13; beat(x, t); t += k % 20 == 12 ? 0.62 : e ? 1.38 : 1.0 + 0.012 * Math.sin(k); } return EcgSafe151Test.run(x);
    }
    static void beat(double[] x, double t) { EcgSafe151Test.bump(x, t - 0.15, 0.020, 90); EcgSafe151Test.bump(x, t, 0.010, 1000); EcgSafe151Test.bump(x, t + 0.026, 0.009, -160); EcgSafe151Test.bump(x, t + 0.27, 0.042, 250); }
}
