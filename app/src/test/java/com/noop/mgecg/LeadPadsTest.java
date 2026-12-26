package com.noop.mgecg;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/** 0.154.0: the gel-pad session: codes, exact electrode roles, the sum the chest lead needs, steps, cues, wire check, counting, P / S / U of averaged beats (LeadPads). */
public final class LeadPadsTest {
    static final long H = 3600000L, T0 = 1790100000000L;
    static RunsAsk.Run r(String c, String s, long ms) { return new RunsAsk.Run(c, s, ms); }
    static float[] beat(double p, double rr, double s, double t, double u) {
        float[] v = new float[576]; for (int i = 0; i < v.length; i++) { double ms = (i - 200) * 2; v[i] = (float) (12 + p * g(ms, -140, 22) + rr * g(ms, 0, 9) + s * g(ms, 26, 8) + t * g(ms, 270, 38) + u * g(ms, 455, 26)); } return v;
    }
    static double g(double x, double m, double sd) { double z = (x - m) / sd; return Math.exp(-z * z / 2); }
    public static void main(String[] a) throws Exception {
        T.suite("LeadPadsTest");
        for (String c : LeadPads.CODES) {
            T.ok(c + " is a run", TriGo.isRun(c) && LeadPads.is(c)); T.eq(c + " keeps its own name", c, TriGo.base(c)); T.eq(c + " straps", "PDL1".equals(c) ? "AC" : "ABC", TriGo.straps(c)); T.eq(c + " chest card", !"PDL1".equals(c) && !"PDT".equals(c), TriGo.isBridgeRun(c)); T.eq(c + " no fingertip site", "", TriGo.lbSite(c));
            T.ok(c + " words", !TriGo.runTitle(c).isEmpty() && !TriGo.runHow(c).isEmpty() && !LeadText.menuTitle(c).isEmpty() && !LeadText.menuWhy(c).isEmpty() && LeadPlace.checklist(c).size() > 4 && RunNeeds.of(c).shown());
            for (String l : TriGo.LETTERS) if (TriGo.uses(c, l)) T.ok(c + l + " has a site and a touch", LeadPlace.siteOf(TriGo.role(c, l)) != LeadPlace.NONE && !LeadText.hand(TriGo.role(c, l)).isEmpty());
        }
        for (String bad : new String[] { "PD", "PDV0", "PDV7", "PDL2", "pdv1", "", null }) T.ok("not a run: " + bad, !LeadPads.is(bad) && !TriGo.isRun(bad));
        T.ok("the older runs keep theirs", TriGo.isBridgeRun("LBV1") && !LeadPads.is("LBV1") && !LeadPads.is("L1") && "LB".equals(TriGo.base("LBV1")));
        // ---- electrodes: A = LA - RA, C = LL - LA, B = V - RA, as V = B - (2 A + C) / 3 needs
        for (String c : new String[] { "PDV1", "PDV2", "PDV3", "PDV4", "PDV5", "PDV6" }) {
            T.eq(c + " A", "I: left wrist, clasp wired to a gel pad on the back of the right forearm", TriGo.role(c, "A")); T.eq(c + " C pad", "the back of the left forearm", LeadPads.pad(TriGo.role(c, "C"))); T.eq(c + " B pad", "the inside of the right upper arm", LeadPads.pad(TriGo.role(c, "B")));
            T.ok(c + " B", TriGo.role(c, "B").startsWith(c.substring(2) + " minus RA: pod taped at " + c.substring(2))); T.eq(c + " places", "Wrist|Chest " + c.substring(2) + "|Thigh L", TriGo.positionFor(TriGo.role(c, "A")) + "|" + TriGo.positionFor(TriGo.role(c, "B")) + "|" + TriGo.positionFor(TriGo.role(c, "C")));
            T.eq(c + " leads", "I||III", SixLead.leadOf(TriGo.role(c, "A")) + "|" + SixLead.leadOf(TriGo.role(c, "B")) + "|" + SixLead.leadOf(TriGo.role(c, "C"))); T.eq(c + " chest", c.substring(2), LeadPlace.of(c).get("B").chest);
        }
        { double la = 311, ra = -402, ll = 688, v = 905, A = la - ra, B = v - ra, C = ll - la; T.near("the sum gives the true chest lead", v - (la + ra + ll) / 3, B - (2 * A + C) / 3, 1e-9); }
        T.ok("Lewis: pod at V1, pad above it", TriGo.role("PDLW", "B").equals("Lewis: pod taped at V1, clasp wired to a gel pad on the top of the breastbone, right side") && LeadText.leadName(TriGo.role("PDLW", "B")).equals("the Lewis lead") && LeadPlace.of("PDLW").get("B").chest.equals("V1") && LeadPads.rawName("PDLW").equals("Lewis"));
        T.ok("wire check: only C is wired", TriGo.role("PDL1", "A").equals(TriGo.role("L1", "A")) && LeadText.hand(TriGo.role("PDL1", "C")).equals("PAD") && LeadPlace.of("PDL1").posture == LeadPlace.KNEE && PostureCheck.siteOf("PDL1", "C").equals(PostureCheck.ANKLE_L));
        T.ok("lying runs", LeadPlace.of("PDV1").posture == LeadPlace.SUPINE && PostureCheck.siteOf("PDV1", "A").equals(PostureCheck.WRIST_L) && PostureCheck.siteOf("PDV1", "C").equals(PostureCheck.THIGH_L));
        for (String c : LeadPads.CODES) if (LeadPads.chest(c)) for (String l : TriGo.LETTERS) { String ro = TriGo.role(c, l); T.ok(c + l + " no fingertip in its words", !(LeadText.touchOn(ro, l) + LeadText.backOn(ro, l) + LeadText.lostCue(l, ro)).contains("fingertip")); }
        T.eq("before the start", "Now: A: lead on its pad, B: lead on its pad, C: lead on its pad", LeadText.fingersLine("PDV1", "ABC")); T.eq("wire check", "Fingertips on now: RIGHT on A's clasp  ·  C: lead on its pad", LeadText.fingersLine("PDL1", "AC"));
        // ---- steps
        StringBuilder o = new StringBuilder(); int k = 0; for (LeadPads.Step s : LeadPads.STEPS) { if (s.run.isEmpty()) continue; k++; T.eq("numbered in order", String.valueOf(k), LeadPads.number(s)); o.append(s.run).append(' '); T.ok(s.id + " runs", TriGo.isRun(s.run) && LeadPads.runStep(s.id)); }
        T.eq("the thirteen runs", "L1 PDL1 PDV1 PDLW PDV1 PDV2 PDV3 PDV4 PDV5 PDV6 PDV2 PDV2 PDV2 ", o.toString());
        // ---- cues
        o = new StringBuilder(); for (int s = 0; s <= 120; s++) { String x = LeadPads.say("PDV2", "", s - 1, s); if (!x.isEmpty()) o.append(s).append(x); } T.eq("fists", "8Left fist.10Relax.12Right fist.14Relax. Keep still.", o.toString());
        o = new StringBuilder(); for (int s = 0; s <= 120; s++) { String x = LeadPads.say("PDV2", LeadPads.S_HOLD, s - 1, s); if (!x.isEmpty()) o.append(s).append(' '); } T.eq("fists, then the breath", "8 10 12 14 40 45 65 ", o.toString());
        T.ok("none in the seated runs", LeadPads.say("PDL1", "", 7, 8).isEmpty() && LeadPads.say("L1", "", 7, 8).isEmpty() && LeadPads.line("PDL1", "", 9).isEmpty()); T.ok("on the screen", LeadPads.line("PDV1", "", 9).startsWith("LEFT FIST") && LeadPads.line("PDV1", "", 13).startsWith("RIGHT FIST") && LeadPads.line("PDV2", LeadPads.S_HOLD, 50).startsWith("HOLD"));
        // ---- wire check
        T.ok("wire", LeadPads.wire(-30, -28).endsWith("Good, go on.") && LeadPads.wire(-30, -24).contains("Close enough") && LeadPads.wireBad(-30, -20) && LeadPads.wire(178, -179).contains("3° apart") && LeadPads.wire(Double.NaN, 3).isEmpty() && !LeadPads.wireBad(Double.NaN, 3));
        T.eq("a missing strap", "A ✓ 112 beats,  B missing,  C only 40 clean beats. Check that strap's tape, lead and pad before the next run.", LeadPads.straps(112, -1, 40)); T.ok("all there", LeadPads.straps(100, 99, 98).endsWith(". Go on."));
        // ---- done and counting
        List<RunsAsk.Run> l = new ArrayList<>(Arrays.asList(r("L1", "pd_l1", T0), r("PDL1", "pd_w", T0 + 1000), r("PDV1", "pd_v1", T0 + 2000), r("PDLW", "pd_lw", T0 + 3000), r("PDV1", "pd_v1b", T0 + 4000)));
        T.eq("five", 5, LeadPads.held(l, 0, T0 + H)); T.eq("gone after six hours", 0, LeadPads.held(l, 0, T0 + 8 * H)); l.add(r("PDV2", "pd_v2", T0 + 5000)); T.eq("whole, also weeks later", 6, LeadPads.held(l, 0, T0 + 900 * H)); T.eq("undone", 0, LeadPads.held(l, T0 + H, T0 + 2 * H)); T.eq("an ordinary L1 does not count", 0, LeadPads.held(Arrays.asList(r("L1", "", T0)), 0, T0 + H)); T.eq("the same run twice in the list is one", 1, LeadPads.held(Arrays.asList(r("PDV1", "", T0), r("PDV1", "", T0)), 0, T0 + H));
        Map<String, Long> m = LeadPads.ran(l, T0 + H); T.eq("steps ticked by their runs", 6, m.size()); T.ok("a wrong run does not tick", LeadPads.ran(Arrays.asList(r("L1", "pd_v1", T0)), T0).isEmpty());
        T.ok("tick, undo, run again", LeadPads.stepDone(0, 5L, 10) && !LeadPads.stepDone(-7, 5L, 10) && LeadPads.stepDone(-7, 9L, 10) && LeadPads.stepDone(T0, null, T0 + H) && !LeadPads.stepDone(T0, null, T0 + 7 * H) && !LeadPads.stepDone(0, null, 10));
        boolean[] dn = new boolean[LeadPads.STEPS.length]; T.ok("nothing done", LeadPads.next(LeadPads.fill(dn)) == 0); dn[4] = true; T.ok("ready and lying down follow a finished run 3; runs 1 and 2 do not", LeadPads.fill(dn)[0] && dn[3] && !dn[1] && !dn[2] && LeadPads.next(dn) == 1); for (int i = 0; i < dn.length; i++) dn[i] = true; T.eq("the end", "All runs done. Send them.", LeadPads.progress(dn));
        T.ok("its own tick", LeadPads.cardKey("evening").equals("pads") && LeadPads.cardKey("step").equals("step")); T.eq("runs 11 to 13 are named in the notes", "V2 again|V2 breath held out|V2 sitting up|", RunsToDo.tagOf(LeadPads.S_V2B) + "|" + RunsToDo.tagOf(LeadPads.S_HOLD) + "|" + RunsToDo.tagOf(LeadPads.S_SIT) + "|" + RunsToDo.tagOf(LeadPads.S_V2));
        String kept = RunsAsk.keep("", l, 0); T.eq("kept past the packet folder", 6, LeadPads.held(RunsAsk.kept(kept), 0, T0 + 900 * H));
        // ---- P, S, U
        LeadPads.Waves w = LeadPads.waves(beat(80, 1000, -300, 200, 0), 200, 62); T.ok("P 80, S -300", w != null && Math.abs(w.p - 80) < 12 && Math.abs(w.s + 300) < 45 && Math.abs(w.r - 1000) < 40); T.ok("no U made up", w.u == 0); w = LeadPads.waves(beat(80, 1000, 0, 200, 25), 200, 62); T.ok("no S made up", w.s > -30); T.ok("U of 25 found", w.u > 12 && w.u < 32 && LeadPads.waveLine("V2", w, "").contains("possible"));
        T.ok("flat, short, null", LeadPads.waves(new float[576], 200, 62) == null && LeadPads.waves(new float[100], 50, 62) == null && LeadPads.waves(null, 200, 62) == null && LeadPads.waveLine("I", null, "").isEmpty());
        for (double small : new double[] { 0, 84, 181, 250 }) for (double st : new double[] { 0, 100, 200 }) { float[] v = new float[576]; for (int i = 0; i < v.length; i++) { double ms = (i - 200) * 2; v[i] = (float) (small * g(ms, -26, 8) - 1200 * g(ms, 0, 10) + st * (ms > 20 && ms < 330 ? Math.min(1, (ms - 20) / 30) : 0) + 200 * g(ms, 270, 38)); }
            LeadPads.Waves q = LeadPads.waves(v, 200, 62); T.ok("deep S with r " + small + ", ST " + st + ": " + (q == null ? "null" : "" + q.s), q != null && Math.abs(q.s + 1200) < 90); }
        T.ok("no U word at a fast rate", LeadPads.waveLine("I", LeadPads.waves(beat(80, 1000, 0, 200, 25), 200, 85), "").contains("not judged"));
        for (LeadPads.Step s : LeadPads.STEPS) if (s.id.matches("pd_v[456]")) T.ok(s.id + " says LEFT or the mark, wet, tape, belt", String.join(" ", s.text).matches(".*(LEFT|V4 mark).*Wet it, tape it, wait 1 minute.*slide the belt down.*"));
        // ---- the result of a run
        LeadPacket[] ps = new LeadPacket[3]; for (int i = 0; i < 3; i++) { LeadPacket p = new LeadPacket(); p.run = "PDV2"; p.letter = "ABC".substring(i, i + 1); p.role = TriGo.role("PDV2", p.letter); p.fs = 500; p.pre = 200; p.triAt = T0; p.startMs = T0; p.cleanBeats = 100; p.hr = 62; p.avgUv = i == 0 ? beat(80, 1000, 0, 200, 0) : i == 1 ? beat(60, 400, -900, 260, 20) : beat(90, 150, -650, 130, 0); p.beatS = new double[100]; for (int q = 0; q < 100; q++) p.beatS[q] = 1 + q * 0.93 + 0.02 * Math.sin(q * 1.7); ps[i] = p; }
        LeadBridge.Result res = LeadBridge.of(ps); List<String> li = LeadBridge.lines(res, null, "", ""); String all = String.join("\n", li); T.ok("limb leads and strap B", res.limb != null && res.leads.containsKey("II") && res.leads.containsKey("V2-RA raw")); T.ok("V2 line with its S dip", all.contains("V2-RA raw  ·  P ") && all.contains("S dip -")); T.ok("no script line, no old place", !all.contains("lbscore") && !all.contains("upper arm)") && all.contains("lead I, left wrist"));
        T.ok("a missing packet is said", String.join("\n", LeadBridge.lines(LeadBridge.of(new LeadPacket[] { ps[0], ps[2] }), null, "", "")).contains("NO PACKET"));
        if (a.length > 0) for (String f : java.nio.file.Files.readAllLines(java.nio.file.Paths.get(a[0]))) { String[] q = f.split(" "); float[] v = new float[q.length - 1]; for (int i = 0; i < v.length; i++) v[i] = Float.parseFloat(q[i + 1]); System.out.println(LeadPads.waveLine(q[0], LeadPads.waves(v, 200, 62), "")); }
        System.exit(T.done());
    }
}
