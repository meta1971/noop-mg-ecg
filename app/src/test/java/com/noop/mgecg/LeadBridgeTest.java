package com.noop.mgecg;
// FILE VERSION 0.150.0 (22 Dec 2026): (X4) the SixLead.java pin is checked with its 0.150.0 lines out (UpdateCheckTest.un150): the P-wave placement check of 0.150.0 lives in SixLead; every other line of SixLead.java stays the reviewed 0.135.0 bytes.

import java.security.MessageDigest;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 0.136.0 (part L): the Bridge result card (LeadBridge). The six limb leads come from A + C only (SixLead.join of those two, II = I + III), B is shown raw at its own beat mark (not Wilson), B's beats are
 * paired with A's (SixLead.matchClocks), the lines name the clean beats and the posture of every strap, the H10 line and the lbscore.py line; a missing strap is named. SixLead.java and HandLeads.java are
 * byte for byte those of the reviewed 0.135.0 tree (their energy-centre chest alignment is not used for the Bridge: Wilson is lbscore.py's).
 */
public final class LeadBridgeTest {
    private LeadBridgeTest() {}

    static final String SIXLEAD_SHA = "cb4027d14c752c7b027cd792a922ed512831f15f02226d891bcc959b73711400";
    static final String HANDLEADS_SHA = "74a44c6831298cdff047100fcc834f2d530bf8fd79311ef8bb5d2f260b5ee354";

    static String sha(String rel) throws Exception {
        byte[] d = MessageDigest.getInstance("SHA-256").digest(java.nio.file.Files.readAllBytes(T.repo(rel).toPath()));
        StringBuilder h = new StringBuilder(); for (byte b : d) h.append(String.format("%02x", b & 255)); return h.toString();
    }

    /** A packet of a Bridge run: an R of amp uV at the beat mark (pre = 200) with a T wave, 120 beats 0.8 s apart, its strap clock started at strapStart. */
    static LeadPacket pk(String run, String letter, double amp, double strapStart, long triAt) {
        LeadPacket p = new LeadPacket(); p.run = run; p.letter = letter; p.role = TriGo.role(run, letter); p.triAt = triAt; p.startMs = triAt + 400L; p.strapStart = strapStart; p.uvPerCount = 0.0636; p.fs = 500;
        p.pre = 200; p.avgUv = new float[576];
        for (int i = 0; i < 576; i++) { double dr = (i - 200) / 8.0, dt = (i - 350) / 30.0; p.avgUv[i] = (float) (20.0 + amp * Math.exp(-0.5 * dr * dr) + 0.3 * Math.abs(amp) * Math.exp(-0.5 * dt * dt)); }
        p.beatS = new double[120]; for (int k = 0; k < 120; k++) p.beatS[k] = 1.0 + 0.8 * k;
        p.rSign = amp > 0 ? 1 : -1; p.hr = 75; p.cleanBeats = 118; p.noiseUv = 18; p.leadOnShare = 0.99;
        return p;
    }

    public static void main(String[] args) throws Exception {
        T.suite("LeadBridgeTest");

        // was: T.eq("SixLead.java byte for byte as 0.135.0", SIXLEAD_SHA, sha("app/src/main/java/com/noop/mgecg/SixLead.java"));      // 0.150.0 X4 (was)
        T.eq("SixLead.java byte for byte as 0.135.0 with its 0.150.0 lines out", SIXLEAD_SHA, UpdateCheckTest.sha(UpdateCheckTest.un150(T.text("app/src/main/java/com/noop/mgecg/SixLead.java")).getBytes(java.nio.charset.StandardCharsets.UTF_8)));      // 0.150.0 X4: renewed on purpose (the P-wave check lives in SixLead)
        T.eq("HandLeads.java byte for byte as 0.135.0", HANDLEADS_SHA, sha("app/src/main/java/com/noop/mgecg/HandLeads.java"));

        long tri = 1765574400000L;
        LeadPacket a = pk("LBV1", "A", 600, 1000.0, tri), b = pk("LBV1", "B", -800, 999.98, tri), c = pk("LBV1", "C", -350, 1000.0123, tri);
        LeadBridge.Result r = LeadBridge.of(new LeadPacket[] { c, b, a });      // any order
        T.ok("limb join made", r.limb != null);
        T.ok("limb join ok", r.ok());
        T.eq("site", "V1", r.site);
        T.eq("B's panel name", "V1-RA raw", r.bName);
        T.eq("panels", "[I, II, III, aVR, aVL, aVF, V1-RA raw]", r.leads.keySet().toString());
        T.eq("kind I", "measured", r.kind.get("I"));
        T.eq("kind III", "measured", r.kind.get("III"));
        T.eq("kind II", "derived", r.kind.get("II"));
        T.eq("kind aVF", "derived", r.kind.get("aVF"));
        T.eq("kind B", "raw", r.kind.get("V1-RA raw"));
        float[] i1 = r.leads.get("I"), i2 = r.leads.get("II"), i3 = r.leads.get("III"), vb = r.leads.get("V1-RA raw");
        double worst = 0; for (int k = 0; k < i1.length; k++) worst = Math.max(worst, Math.abs(i2[k] - (i1[k] + i3[k])));
        T.ok("II = I + III on every sample (" + worst + ")", worst < 0.01);
        T.near("R of I as joined", 600, r.limb.rI, 1.0);
        T.ok("R of III negative (his lead III)", r.limb.rIII < -300);
        T.eq("B laid on the limb time base", i1.length, vb.length);
        T.near("B raw at the beat mark: -800 uV after the baseline", -800, vb[r.pre], 1.5);
        T.eq("SixLead saw only A and C (B never in its join)", 2, r.limb.packetLead.length);
        T.eq("A and B share every beat", 120, r.bShared);
        T.near("clock of B against A (-20 ms strap start difference)", -20.0, r.bOffsetMs, 0.01);
        List<String> ln = LeadBridge.lines(r, new String[] { "posture passed (UARM_L)", null, LeadBridge.postureWord(PostureCheck.TILT, PostureCheck.THIGH_L) }, LeadBridge.h10Line("H10 recording; 2 min; last frame 0.4 s ago", "H10 off"), " (scale tag)");      // review L: a real status (copy A's note at the run's start), not the stub-era fixture
        T.ok("line 1: limb leads from A and C only", ln.get(0).startsWith("Limb leads from strap A (lead I, left upper arm) and strap C (lead III, on the left thigh) only"));
        boolean bLine = false, aLine = false, bPost = false, cLine = false, h10 = false, score = false, axis = false;
        for (String s : ln) {
            if (s.startsWith("Strap B  ·  V1 minus RA, raw (not Wilson: lbscore.py makes the Wilson lead)  ·  118 clean beats  ·  beats seen by A and B 120 of 120  ·  clock of B against A -20.0 ms")) bLine = true;
            if (s.equals("Strap A  ·  lead I, left upper arm  ·  118 clean beats  ·  posture passed (UARM_L)")) aLine = true;
            if (s.equals("Strap B  ·  V1 minus RA, chest  ·  118 clean beats  ·  posture not known in this copy")) bPost = true;
            if (s.equals("Strap C  ·  lead III, on the left thigh  ·  118 clean beats  ·  posture failed (THIGH_L)")) cLine = true;
            if (s.equals("H10 at the run's start: recording; 2 min; last frame 0.4 s ago")) h10 = true;
            if (s.equals(LeadBridge.LBSCORE_LINE) && s.endsWith(LeadBridge.TERMUX)) score = true;
            if (s.startsWith("Axis in the frontal plane")) axis = true;
        }
        T.ok("B line: raw, not Wilson, beats, clock", bLine);
        T.ok("A line with posture", aLine);
        T.ok("B line without posture", bPost);
        T.ok("C line with a failed posture", cLine);
        T.ok("H10 line: copy A's note at the run's start, no doubled H10", h10);
        T.ok("lbscore.py line", score);
        T.ok("the limb lines of the six-lead card (axis)", axis);
        T.ok("headline: ratio and axis", LeadBridge.headline(r).contains("axis"));
        String log = LeadBridge.log("LBV1|" + tri, r, "H10 recording, 2 min, last frame 0.4 s ago");
        T.ok("log line", log.startsWith("LEAD_BRIDGE ok=1 key=LBV1|" + tri + " site=V1 a_clean=118 b_clean=118 c_clean=118 b_shared=120 b_of=120 b_off_ms=-20.0") && log.endsWith("h10=H10_recording__2_min__last_frame_0.4_s_ago"));
        // review L (lows L2, L3): the H10 line
        T.eq("h10Line: the note at the run's start first", "H10 at the run's start: off", LeadBridge.h10Line("H10 off", "H10 recording, 9 min, last frame 0.2 s ago"));
        T.eq("h10Line: no note -> the status now", "H10 now: recording, 2 min, last frame 0.4 s ago", LeadBridge.h10Line("", "H10 recording, 2 min, last frame 0.4 s ago"));
        T.eq("h10Line: no note, null -> the status now", "H10 now: off (the H10 is run by copy A)", LeadBridge.h10Line(null, "H10 off (the H10 is run by copy A)"));
        T.eq("h10Line: neither", "", LeadBridge.h10Line(null, " "));
        List<String> ln0 = LeadBridge.lines(r, null, "", "");
        T.ok("lines: no H10 known", ln0.contains("H10  ·  status not known"));
        T.ok("lines: a bare status is shown once, not 'H10  ·  H10 off'", LeadBridge.lines(r, null, "H10 off", "").contains("H10 off") && !LeadBridge.lines(r, null, "H10 off", "").contains("H10  ·  H10 off"));
        // review L (low L4): B / C posture from the home copy's note after a restart
        T.eq("postureFromStraps B (notes turn ',' into ';')", "posture failed (OTHER)", LeadBridge.postureFromStraps("A:passed;B:failed;C:not_checked", "B", PostureCheck.OTHER));
        T.eq("postureFromStraps C", "posture not checked (THIGH_L)", LeadBridge.postureFromStraps("A:passed;B:failed;C:not_checked", "C", PostureCheck.THIGH_L));
        T.eq("postureFromStraps with commas", "posture passed (UARM_L)", LeadBridge.postureFromStraps("A:passed,C:failed", "A", PostureCheck.UARM_L));
        T.eq("postureFromStraps: no entry", "", LeadBridge.postureFromStraps("A:passed;C:failed", "B", PostureCheck.OTHER));
        T.eq("postureFromStraps: null note", "", LeadBridge.postureFromStraps(null, "B", PostureCheck.OTHER));

        // a missing strap
        LeadBridge.Result r2 = LeadBridge.of(new LeadPacket[] { a, b });
        T.ok("without C: no limb join", r2.limb == null && !r2.ok());
        boolean noC = false; for (String s : r2.problems) if (s.startsWith("No packet from strap C")) noC = true;
        T.ok("without C: says so", noC);
        T.eq("without C: B's raw beat alone, on its own mark", "[V1-RA raw]", r2.leads.keySet().toString());
        T.eq("without C: pre = B's", 200, r2.pre);
        LeadBridge.Result r3 = LeadBridge.of(new LeadPacket[] { a, c });
        boolean noB = false; for (String s : r3.problems) if (s.startsWith("No packet from strap B")) noB = true;
        T.ok("without B: limb join made, B named", r3.ok() && noB && !r3.leads.containsKey("V1-RA raw"));
        T.ok("of(null) is empty, never throws", LeadBridge.of(null).leads.isEmpty());

        // posture words
        T.eq("posture word passed", "posture passed (THIGH_L)", LeadBridge.postureWord(PostureCheck.OK, PostureCheck.THIGH_L));
        T.eq("posture word pending", "posture not known in this copy (UARM_L)", LeadBridge.postureWord(PostureCheck.PENDING, PostureCheck.UARM_L));
        T.eq("posture word no data", "posture not checked (OTHER)", LeadBridge.postureWord(PostureCheck.NO_DATA, PostureCheck.OTHER));
        Map<String, String> notes = new HashMap<>(); notes.put("posture_check", "passed"); notes.put("posture_site", "UARM_L");
        T.eq("posture from notes", "posture passed (UARM_L)", LeadBridge.postureFromNotes(notes));
        T.eq("posture from empty notes", "", LeadBridge.postureFromNotes(new HashMap<String, String>()));
        StringBuilder lng = new StringBuilder(); for (int k = 0; k < 200; k++) lng.append('x');
        T.eq("h10 tag long", 60, LeadBridge.h10Tag(lng.toString()).length());

        System.exit(T.done());
    }
}
