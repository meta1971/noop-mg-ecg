package com.noop.mgecg;

// FILE VERSION 0.151.1 (23 Dec 2026): (ASK) the new-file check of 0.151.0 reads its files without the 0.151.1 edits, renewed on purpose.
// FILE VERSION 0.151.0 (23 Dec 2026): (TESTLIST, H10AUTO, RUNCHECK, COMPARE, TILTWORD, FINDALL) the pure parts of the lead-run and step-test work, and source guards for the words and doors it depends on. Synthetic data only.

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.TimeZone;

public final class Runs151Test {
    private Runs151Test() {}
    static final String SRC = "app/src/main/java/com/noop/mgecg/";
    static String src(String f) throws Exception { return T.text(SRC + f); }

    static RunCheck.Rec rec(String run, long at, double[] a, double[] c, double tilt, int h10) { RunCheck.Rec r = new RunCheck.Rec(); r.run = run; r.triAt = at; r.h10 = h10; if (a != null) { r.g.put("A", a); r.tilt.put("A", Double.NaN); } if (c != null) { r.g.put("C", c); r.tilt.put("C", tilt); } return r; }
    static double[] tiltX(double deg) { double x = Math.toRadians(deg); return new double[] { Math.sin(x), 0, Math.cos(x) }; }
    static LeadPacket packet(String run, String letter, long at, double k) {
        LeadPacket p = new LeadPacket(); p.run = run; p.letter = letter; p.role = TriGo.role(run, letter); p.triAt = at; p.startMs = at + 200; p.strapStart = at / 1000.0; p.uvPerCount = 0.06; p.hr = 60; p.leadOnShare = 1; p.noiseUv = 5;
        p.beatS = new double[60]; for (int i = 0; i < 60; i++) p.beatS[i] = 1 + i * 1.0 + 0.03 * Math.sin(i * 1.7); p.cleanBeats = 60;
        double r = "A".equals(letter) ? 800 : -300 * k; p.rSign = r > 0 ? 1 : -1; p.avgUv = new float[576];
        for (int i = 0; i < 576; i++) { double t = (i - 200) / 500.0; p.avgUv[i] = (float) (r * Math.exp(-t * t / (2 * 0.012 * 0.012)) + 0.15 * r * Math.exp(-(t - 0.28) * (t - 0.28) / (2 * 0.04 * 0.04))); }
        return p;
    }

    public static void main(String[] args) throws Exception {
        T.suite("Runs151Test");
        long t0 = 1_800_000_000_000L;
        // ---- the list
        T.eq("four cards in his order", "[ankle, step, breath, evening]", ids());
        T.eq("first open card", 0, RunsToDo.nextOpen(new boolean[4])); T.eq("the next opens when one is done", 1, RunsToDo.nextOpen(new boolean[] { true, false, false, false })); T.eq("all done", -1, RunsToDo.nextOpen(new boolean[] { true, true, true, true }));
        T.eq("progress", "1 of 4 done. Next: Step test, KIT 1", RunsToDo.progress(new boolean[] { true, false, false, false }));
        for (RunsToDo.Card c : RunsToDo.CARDS) { String all = c.title + c.why + c.time + c.need + Arrays.toString(c.steps); T.ok(c.id + ": no long dash, no 'failed'", all.indexOf('\u2014') < 0 && all.indexOf('\u2013') < 0 && !all.contains("failed")); }
        T.eq("an ordinary first run has no tag", "", RunsToDo.tagOf(RunsToDo.RA1)); T.eq("right ankle", "right ankle", RunsToDo.tagOf(RunsToDo.RA2)); T.eq("a procedure step of the evening has none", "", RunsToDo.tagOf("r2"));
        T.ok("tap first, then the fingers: the 30 s are the app's own", TriGo.LEAD_MS == 30000L && Arrays.toString(RunsToDo.card("ankle").steps).contains("Tap Start run 1 first") && Arrays.toString(RunsToDo.card("breath").steps).contains("Tap Start first"));
        T.eq("pair: 4 min", "Run 1 started 4 min ago. Start run 2 before 10 minutes are up.", RunsToDo.pairLine(t0, 0, t0 + 4 * 60000L));
        T.ok("pair: a start now would come after 10 minutes", RunsToDo.pairLine(t0, 0, t0 + 10 * 60000L - 20000L).contains("Repeat run 1 first"));
        T.eq("pair done", "Run 2 came 9 min after run 1: good.", RunsToDo.pairLine(t0, t0 + 9 * 60000L + 5000, t0 + 20 * 60000L)); T.eq("nothing before run 1", "", RunsToDo.pairLine(0, 0, t0));
        // the words name real buttons and places
        T.ok("Scale lab rows", src("SimLabSheet.java").contains("\"3   Wire check\"") && src("SimLabSheet.java").contains("\"B   Cell steps\"") && src("SimDirect.java").contains("\"GOOD: the strap sees a steady contact."));
        T.ok("the Lab row and S", src("EcgPage.java").contains("t(\"Lab: tests A to F\"") && src("EcgPage.java").contains("\"S   Simulator and scale lab\"") && src("EcgPage.java").contains("caps(\"READING SETUP\")") && src("EcgPage.java").contains("t(\"Posture, position, place\""));
        T.ok("the form has Done", src("EcgPage.java").contains("TextView done = t(\"Done\"")); T.ok("Full pull on Today", src("HealthActivity.java").contains("HeartGraph.pill(this, \"Full pull\""));
        T.ok("ECG tab > Start ECG reading, All readings, Send day", src("HealthActivity.java").contains("pillButton(\"Start ECG reading\"") && src("HealthActivity.java").contains("rowCard(\"All readings  \\u203a\"") && src("ReadingsActivity.java").contains("\"Send day \\u203a\""));
        T.ok("the switch for row S and its card's bar", src("HealthActivity.java").contains("toggleRow(\"Scale lab (S) in the ECG Lab\", ctl, \"research_lab_s\"") && src("HealthActivity.java").contains("explainerCard(\"RESEARCH\"") && src("HealthActivity.java").contains("        } }, \"Open\");\n        gR.body.addView(rf"));
        T.ok("L1 is what the cards say", TriGo.role("L1", "A").contains("left wrist, right fingertip") && TriGo.role("L1", "C").contains("left ankle, left fingertip") && "AC".equals(TriGo.straps("L1")));
        T.ok("the page starts runs only through the procedure door", src("RunsToDoPage.java").contains("LeadPage.startFromProcedure(p, a, code, step)") && !src("RunsToDoPage.java").contains("triGo") && !src("RunsToDoPage.java").contains("requestS"));
        T.ok("copies B, C and H are told where it runs", src("RunsToDoPage.java").contains("if (CopyB.B || CopyB.H) { new AlertDialog.Builder(a)"));
        // ---- breath-hold cues
        T.eq("0:10", "Breathe normally. Hold in 35 s.", RunsToDo.breathLine(RunsToDo.BOUT, 10)); T.eq("0:42", "Get ready: a normal breath OUT, then hold. 3 s.", RunsToDo.breathLine(RunsToDo.BOUT, 42));
        T.ok("0:45 holds", RunsToDo.breathLine(RunsToDo.BIN, 45).startsWith("HOLD after breathing IN. 20 s left.")); T.eq("1:05", "Breathe normally to the end.", RunsToDo.breathLine(RunsToDo.BIN, 65)); T.eq("no other run gets a cue", "", RunsToDo.breathLine(RunsToDo.RA2, 50) + RunsToDo.breathLine("", 50));
        int n = 0; StringBuilder said = new StringBuilder(); for (int s = 0; s < 120; s++) { String x = RunsToDo.breathSay(RunsToDo.BOUT, s - 1, s); if (!x.isEmpty()) { n++; said.append(s).append(' '); } }
        T.eq("said at 40, 45, 65, once each", "40 45 65 ", said.toString()); T.eq("a late tick still says it", "Breathe normally.", RunsToDo.breathSay(RunsToDo.BOUT, 63, 66)); T.eq("a very late one is dropped", "", RunsToDo.breathSay(RunsToDo.BOUT, 60, 80));
        // ---- the big timer
        T.eq("0:00", "ON in 1:00", CellCue.big(0)); T.eq("0:55", "ON in 0:05", CellCue.big(55)); T.eq("1:00", "SWITCH ON NOW", CellCue.big(60)); T.eq("1:03", "OFF in 0:57", CellCue.big(63)); T.eq("6:00", "SWITCH OFF NOW", CellCue.big(360)); T.eq("6:05", "Ends in 1:00", CellCue.big(365));
        T.ok("the state between switches", CellCue.small(30).contains("should be OFF") && CellCue.small(90).contains("should be ON") && CellCue.small(130).contains("should be OFF") && CellCue.small(400).contains("should be OFF") && CellCue.small(60).startsWith("1:00 of 7:05"));
        StringBuilder ev = new StringBuilder(); for (int s = 0; s <= 425; s++) { String[] e = CellCue.event(s - 1, s); if (e != null) ev.append(s).append(':').append(e[0]).append(e[1].contains(" on ") ? "+" : "-").append(' '); }
        T.eq("a cue 5 s before and at each switch", "55:1+ 60:2+ 115:1- 120:2- 175:1+ 180:2+ 235:1- 240:2- 295:1+ 300:2+ 355:1- 360:2- ", ev.toString());
        T.ok("a stalled tick never says an old switch", CellCue.event(50, 70) == null); T.ok("same length as the run", src("SimLabSheet.java").contains("start('B', 425_000L); });") && CellCue.END_S == 425);
        T.ok("one clock: the tick's own seconds", src("SimLabSheet.java").contains("CellCue.tick(p, a, s, readingStartMs);") && !src("CellCue.java").contains("currentTimeMillis"));
        // ---- H10AUTO
        H10AutoRule.State st = new H10AutoRule.State(t0); long cap = 240000L;
        T.eq("kept while armed", "", H10AutoRule.step(st, t0 - 20000, true, false, false, cap)); T.eq("a cancelled start stops it", "cancelled", H10AutoRule.step(new H10AutoRule.State(t0), t0 - 20000, false, true, false, cap));
        T.eq("not recording at the start: the search ends", "not_found", H10AutoRule.step(new H10AutoRule.State(t0), t0 + 100, false, false, false, cap));
        T.eq("recording at the start", "", H10AutoRule.step(st, t0 + 100, false, true, false, cap)); T.eq("a dropout in the run keeps it", "", H10AutoRule.step(st, t0 + 60000, false, false, true, cap));
        T.eq("the tail", "", H10AutoRule.step(st, t0 + 75000, false, true, false, cap)); T.eq("then stop", "run_end", H10AutoRule.step(st, t0 + 80000, false, true, false, cap));
        T.eq("a run that never began", "run_end", H10AutoRule.step(chk(t0), t0 + 21000, false, true, false, cap)); T.eq("never past the cap", "cap", H10AutoRule.step(chk(t0), t0 + cap + 31000, false, true, true, cap));
        T.eq("recording", "H10 recording", H10AutoRule.line(true, true, true, true, 20000)); T.eq("still looking", "H10 connecting", H10AutoRule.line(true, true, false, true, 20000)); T.eq("not found", "H10 not found, the run goes on without it", H10AutoRule.line(true, true, false, true, 5000)); T.eq("switch off: silent", "", H10AutoRule.line(false, false, false, true, 5000));
        String lr = src("LeadRun.java"), h = src("LeadH10Auto.java");
        T.ok("the switch is still off in every copy for the run", lr.contains("putBoolean(\"h10_with_reading\", false).putLong(SAVED_MS, now);")); T.ok("copy A only, through H10Control", h.contains("if (CopyB.B || CopyB.H || a == null || triAt <= 0L) return;") && !h.contains("PolarH10.start") && !h.contains("PolarH10.stop"));
        T.ok("an H10 already on is left alone", h.contains("runWanted && !PolarH10.wanted && H10Control.essentialMissing(app).isEmpty()")); T.ok("no extra PDF page", src("ProReportMaker.java").contains("LeadH10Auto.noPage(dir, unixOf(html))) hf = null;"));
        // ---- RUNCHECK
        RunCheck.Rec a = rec("L1", t0, tiltX(0), tiltX(5), 5, 1), b = rec("L1", t0 + 25 * 60000L, tiltX(3), tiltX(17), 17, 1);
        T.eq("the line", "25 min after L1. Turned since then: wrist 3 degrees, ankle 12 degrees.", RunCheck.line(a, b)); T.ok("small turns: no repeat offered", !RunCheck.offer(a, b));
        RunCheck.Rec c = rec("L1", t0 + 40 * 60000L, tiltX(3), tiltX(31), 31, 0); c.missing = "";
        T.ok("ankle over 15 degrees and the H10 gone: offered", RunCheck.offer(a, c) && RunCheck.line(a, c).endsWith(" H10 missing.")); T.eq("its tilt", " Ankle was tilted 31 degrees: compare with care.", RunCheck.tiltText(c)); T.eq("no tilt within the limit", "", RunCheck.tiltText(b));
        RunCheck.Rec m = rec("L1", t0 + 41 * 60000L, tiltX(0), null, Double.NaN, -1); m.missing = "C"; T.ok("a missing strap", RunCheck.line(b, m).contains("Strap C missing.") && RunCheck.offer(b, m) && !RunCheck.line(b, m).contains("H10"));
        RunCheck.Rec ra = rec("L1", t0 + 32 * 60000L, tiltX(3), tiltX(60), 60, 1); ra.tag = "right ankle"; ra.step = RunsToDo.RA2; T.ok("the other ankle is not compared", Double.isNaN(RunCheck.turn(b, ra, "C")) && RunCheck.line(b, ra).equals("7 min after L1. Turned since then: wrist 0 degrees."));
        RunCheck.Rec old = rec("L1", t0 + 30L * 3600000L, tiltX(80), tiltX(80), 80, 0); T.ok("yesterday's run: the time only, no repeat", RunCheck.line(a, old).startsWith("30 h after L1. H10") && !RunCheck.offer(a, old)); T.ok("no earlier run", RunCheck.line(null, a).startsWith("First run kept here") && !RunCheck.offer(null, a));
        T.eq("before the start", "Last run: L1 (right ankle), 5 min ago.", RunCheck.beforeLine(ra, ra.triAt + 5 * 60000L + 100));
        String txt = ""; for (RunCheck.Rec r : new RunCheck.Rec[] { a, b, ra }) txt = RunCheck.add(txt, r); List<RunCheck.Rec> back = RunCheck.decodeAll(txt);
        T.ok("stored and read back", back.size() == 3 && back.get(2).tag.equals("right ankle") && back.get(2).step.equals(RunsToDo.RA2) && RunCheck.line(back.get(0), back.get(1)).equals(RunCheck.line(a, b))); T.eq("the run before", b.key(), RunCheck.before(back, ra.triAt).key()); T.eq("last start of a step", ra.triAt, RunCheck.lastStep(back, RunsToDo.RA2));
        T.eq("the same run is kept once", 3, RunCheck.decodeAll(RunCheck.add(txt, b)).size()); String big = ""; for (int i = 0; i < 70; i++) big = RunCheck.add(big, rec("L1", t0 + i * 1000L, null, null, 0, -1)); T.eq("newest 60", 60, RunCheck.decodeAll(big).size()); T.eq("rubbish is skipped", 0, RunCheck.decodeAll("x\n;;;;;\n12;L99;;;1;\n").size());
        // ---- COMPARE
        List<LeadPacket> all = new ArrayList<>(); for (int i = 0; i < 12; i++) { all.add(packet("L1", "A", t0 + i * 3600000L, 1 + 0.05 * (i % 4))); all.add(packet("L1", "C", t0 + i * 3600000L, 1 + 0.05 * (i % 4))); }
        all.add(packet("L1", "A", t0 - 3600000L, 1)); all.add(packet("L8", "A", t0 - 7200000L, 1)); all.add(packet("L8", "C", t0 - 7200000L, 1));
        List<RunCheck.Rec> rs = new ArrayList<>(); rs.add(rec("L1", t0 + 10 * 3600000L, tiltX(0), tiltX(5), 5, 1)); rs.add(rec("L1", t0 + 11 * 3600000L, tiltX(4), tiltX(25), 25, 0));
        List<LeadCompare.Col> l = LeadCompare.list(all, rs, TimeZone.getTimeZone("UTC")); T.eq("runs of two straps with a six-lead join, newest first", 12, l.size()); T.eq("newest", t0 + 11 * 3600000L, l.get(0).atMs);
        List<LeadCompare.Col> two = new ArrayList<>(Arrays.asList(l.get(1), l.get(0))); for (LeadCompare.Col x : two) LeadCompare.fill(x);
        T.ok("both joined, the axis is the card's", LeadCompare.joined(two.get(0)) && two.get(0).axis == LeadText.axisCard(two.get(0).r));
        List<String[]> t = LeadCompare.table(two); T.eq("beats per strap", "A 60\nC 60", cell(t, "Clean beats", 1)); T.eq("size of I", String.format(java.util.Locale.UK, "%.2f mV", two.get(0).r.rI / 1000), cell(t, "Size of I", 1)); T.eq("tilt", "25°", cell(t, "Ankle tilt", 2)); T.eq("ankle turned", "20°", cell(t, "Ankle turned", 2)); T.eq("wrist turned", "4°", cell(t, "Wrist turned", 2)); T.eq("H10", "no", cell(t, "H10", 2));
        String band = LeadCompare.bandLine(two, all, rs); LeadHistory.Band hb = LeadHistory.band(LeadHistory.earlier(all, "L1", "", two.get(0).atMs, 20, null), "L1");
        T.eq("the band sentence is his own band: 2 SD of a difference", LeadCompare.bandText(hb.sd[0], hb.n[0], "L1"), band); T.ok("and it is there with 10 earlier runs", hb.n[0] >= 8 && band.contains("within what your L1 repeats give"));
        T.eq("a known figure", "Axis differences under 23° are within what your L1 repeats give (17 earlier runs).", LeadCompare.bandText(8.1, 17, "L1")); T.eq("no band under 8 runs", "", LeadCompare.bandText(8.1, 7, "L1")); T.eq("no band, no sentence", "", LeadCompare.bandLine(two, all.subList(18, 24), rs));
        T.ok("empty data", LeadCompare.list(null, rs, TimeZone.getDefault()).isEmpty() && LeadCompare.list(new ArrayList<LeadPacket>(), rs, TimeZone.getDefault()).isEmpty());
        // ---- review: tagged runs are no ordinary repeats, and run 3 of the ankle pair has strap C on lead II
        RunCheck.Rec tg = rec("L1", t0 + 5 * 3600000L, null, null, 0, -1); tg.tag = "right ankle"; tg.step = RunsToDo.RA2;
        T.eq("a tagged run leaves his history", 25, RunCheck.plain(all, Arrays.asList(tg)).size()); T.ok("null list", RunCheck.plain(null, rs).isEmpty());
        String keep = RunCheck.add("", tg); for (int i = 0; i < 70; i++) keep = RunCheck.add(keep, rec("L1", t0 + 6 * 3600000L + i * 1000L, null, null, 0, -1));
        T.ok("60 kept, the tag outlives plain runs", RunCheck.decodeAll(keep).size() == 60 && RunCheck.find(RunCheck.decodeAll(keep), tg.key()) != null);
        LeadPacket c3 = packet("L1", "C", t0, 1), a3 = packet("L1", "A", t0, 1);
        T.ok("run 2 keeps lead III, strap A keeps lead I", !RunsToDo.trueLead(c3, RunsToDo.RA2) && !RunsToDo.trueLead(a3, RunsToDo.RA3) && "III".equals(SixLead.leadOf(c3.role)));
        T.ok("run 3: strap C is lead II", RunsToDo.trueLead(c3, RunsToDo.RA3) && "II".equals(SixLead.leadOf(c3.role)));
        // the same body in run 1 (I and III) and run 3 (I and II): the same axis, once C's lead is right
        for (int i = 0; i < 576; i++) c3.avgUv[i] += a3.avgUv[i]; c3.rSign = 1; SixLead.Result r1 = SixLead.join(new LeadPacket[] { packet("L1", "A", t0, 1), packet("L1", "C", t0, 1) }), r3 = SixLead.join(new LeadPacket[] { a3, c3 });
        T.ok("run 3 gives run 1's axis", r1.ok && r3.ok && Math.abs(LeadText.axisCard(r1) - LeadText.axisCard(r3)) < 3); T.ok("and II is the measured lead", "measured".equals(r3.kind.get("II")) && "derived".equals(r3.kind.get("III")));
        List<RunCheck.Rec> r3s = new ArrayList<>(); RunCheck.Rec q3 = rec("L1", t0, null, null, 0, -1); q3.step = RunsToDo.RA3; q3.tag = RunsToDo.tagOf(q3.step); r3s.add(q3);
        List<LeadPacket> raw3 = new ArrayList<>(); LeadPacket c4 = packet("L1", "C", t0, 1); c4.avgUv = c3.avgUv.clone(); c4.rSign = 1; raw3.add(packet("L1", "A", t0, 1)); raw3.add(c4); LeadHistory.joined(raw3);
        LeadCompare.Col k3 = LeadCompare.list(raw3, r3s, TimeZone.getTimeZone("UTC")).get(0); LeadCompare.fill(k3); T.ok("Compare: the same, whatever was cached before", Math.abs(k3.axis - LeadText.axisCard(r1)) < 3);
        T.ok("the card's history and band leave tagged runs out", src("LeadSheet.java").contains("LeadHistory.earlier(hist, l.have.get(0).run, key, LeadGains.runMs(arr), LeadHistory.BAND_RUNS"));
        T.ok("a closed cuff question does not block the next Start", src("LeadPage.java").contains("if (f != null && f.phase == TAPPED && a != null && a.leadTriAt() <= 0L) fl = null;"));
        // ---- TILTWORD
        T.eq("his words", "Recorded fine. Ankle was tilted 31 degrees: compare with care.", RunsToDo.tiltDone(PostureCheck.ANKLE_L, 31.2));
        T.ok("only when every strap recorded well", RunsToDo.recordedWell(new int[] { LeadLive.DONE, LeadLive.DONE }, new int[] { 120, 110 }, 120) && !RunsToDo.recordedWell(new int[] { LeadLive.DONE, LeadLive.DONE }, new int[] { 120, 60 }, 120) && !RunsToDo.recordedWell(new int[] { LeadLive.DONE, LeadLive.DROPPED }, new int[] { 120, 120 }, 120));
        T.ok("the Bridge card", RunsToDo.postureShown("posture failed (THIGH_L)").equals("strap moved or tilted: compare with care (THIGH_L)") && RunsToDo.postureShown("posture passed (UARM_L)").equals("posture passed (UARM_L)") && RunsToDo.postureShown(null) == null);
        T.ok("the stored words stay", "failed".equals(PostureCheck.checkWord(PostureCheck.TILT)) && lr.contains("{ \"posture_check\", chk }")); String lp = src("LeadPage.java").replaceAll("(?m)^\\s*// was: .*$", "").replaceAll("(?m)^// .*$", "").replaceAll("(?m)\\s+// .*$", "");
        T.ok("the page and the voice never say failed", !lp.contains("check failed") && !lp.contains("posture failed"));
        // ---- FINDALL
        String[][] q = { { "h10", "Record the H10 with each ECG reading (adds a PDF page)" }, { "countdown", "Start a reading by itself after a 5 s countdown (from Today, widget, reminder)" }, { "cuff", "Offer a cuff reading before and after a reading" }, { "blood pressure", "Offer a cuff reading before and after a reading" }, { "polar", "Record the H10 with each ECG reading (adds a PDF page)" }, { "autostop", "Auto-stop" }, { "auto stop", "Auto-stop" }, { "auto-stop", "Ends when (Auto-stop on)" }, { "vibration", "Phone-buzz guard" }, { "SLEEP goal", "Sleep goal" } };
        for (String[] x : q) T.ok("FIND '" + x[0] + "'", FindRows.hit(x[0], x[1], "")); T.ok("no false hit, no empty hit", !FindRows.hit("cuff", "Sleep goal", "") && !FindRows.hit(" ", "Sleep goal", "")); T.ok("the note counts", FindRows.hit("calls", "Silence the phone during readings", "Calls from everyone are silenced")); T.ok("a name before a note", FindRows.rank("sleep", "Sleep goal") == 0 && FindRows.rank("calls", "Silence the phone during readings") == 1);
        String ha = src("HealthActivity.java"); for (String s : FindRows.MORE) T.ok("a row of the page: " + s, ha.contains("(\"" + s + "\"")); for (String s : FindRows.ON_ECG) T.ok("a row of the reading setup: " + s, src("EcgPage.java").contains(", \"" + s + "\", "));
        // the files this part added, by name (the older suites know a new file by its 0.151.0 header)
        // was: for (String f : new String[] { "RunsToDo", "RunsToDoPage", "RunUi", "CellCue", "RunCheck", "RunCheckLog", "H10AutoRule", "LeadH10Auto", "LeadCompare", "LeadComparePage", "FindRows" }) { String x = src(f + ".java"); T.ok(f + ": new, its header first, no strap command, no delete", x.startsWith("package com.noop.mgecg;\n\n// FILE VERSION 0.151.0 (23 Dec 2026): (") && !x.contains("Protocol.") && !x.contains(".delete(") && !x.contains("writeCharacteristic")); }      // 0.151.1 ASK (was)
        for (String f : new String[] { "RunsToDo", "RunsToDoPage", "RunUi", "CellCue", "RunCheck", "RunCheckLog", "H10AutoRule", "LeadH10Auto", "LeadCompare", "LeadComparePage", "FindRows" }) { String x = UpdateCheckTest.un1511(src(f + ".java")); T.ok(f + ": new, its header first, no strap command, no delete", x.startsWith("package com.noop.mgecg;\n\n// FILE VERSION 0.151.0 (23 Dec 2026): (") && !x.contains("Protocol.") && !x.contains(".delete(") && !x.contains("writeCharacteristic")); }      // 0.151.1 ASK: RunsToDo and RunsToDoPage are edited in 0.151.1; RunsAsk1511Test looks at the new lines
        { String tt = ""; for (int i = 0; i <= RunCheck.KEEP; i++) { RunCheck.Rec x = new RunCheck.Rec(); x.run = "L1"; x.triAt = 1000L * (i + 1); x.tag = i < RunCheck.KEEP ? "right ankle" : ""; tt = RunCheck.add(tt, x); }
          List<RunCheck.Rec> ll = RunCheck.decodeAll(tt); T.ok("60 tagged runs kept: a new plain run is still stored", ll.size() == RunCheck.KEEP && ll.get(ll.size() - 1).tag.isEmpty()); }
        System.exit(T.done());
    }
    static H10AutoRule.State chk(long t) { H10AutoRule.State s = new H10AutoRule.State(t); s.checked = true; return s; }
    static String ids() { List<String> l = new ArrayList<>(); for (RunsToDo.Card c : RunsToDo.CARDS) l.add(c.id); return l.toString(); }
    static String cell(List<String[]> t, String row, int k) { for (String[] r : t) if (r[0].equals(row)) return r[k]; return null; }
}
