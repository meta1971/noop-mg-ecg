package com.noop.mgecg;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;

/**
 * 0.136.0 (part L): the Bridge runs LBV1 .. LBV6 and the 4-device evening. Codes, titles, roles (exact), straps, positions, the fingertip words, the plan (sites, SUPINE, the checklist's lying-down items),
 * the posture keys UARM_L / THIGH_L (and the old keys unchanged), the moves, the needs, the evening's next run, the procedure's steps and arithmetic, the pictures; and the snapshot of every word and picture
 * of the OLD runs (LbSnap) against its hash taken on the reviewed 0.135.0 tree before the LB runs were added.
 */
public final class LbRunTest {
    private LbRunTest() {}

    /** LbSnap.all() of b135 (0.135.0), 336283 characters, taken before any part-L edit. */
    static final String OLD_SNAP_SHA = "9985c12dcc36d3d201e9c88cf14840ea5618441c91788021905d95a44463d970";

    static PostureCheck.Sec[] still(double x, double y, double z) { PostureCheck.Sec[] w = new PostureCheck.Sec[10]; for (int i = 0; i < 10; i++) w[i] = new PostureCheck.Sec(x, y, z, 0.002); return w; }

    static String src(String name) throws Exception { return new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(System.getProperty("repo", "."), "app/src/main/java/com/noop/mgecg/" + name)), "UTF-8"); }

    static LeadPacket pk(String run, String letter, long triAt) { LeadPacket p = new LeadPacket(); p.run = run; p.letter = letter; p.role = TriGo.role(run, letter); p.triAt = triAt; p.startMs = triAt + 300L; return p; }

    public static void main(String[] args) throws Exception {
        T.suite("LbRunTest");

        // 1. codes
        T.eq("straps(LBV2)", "ABC", TriGo.straps("LBV2"));
        for (int k = 1; k <= 6; k++) {
            String r = "LBV" + k;
            T.eq("straps(" + r + ")", "ABC", TriGo.straps(r));
            T.ok(r + " is a run", TriGo.isRun(r));
            T.ok(r + " is a Bridge run", TriGo.isBridgeRun(r));
            T.eq("base(" + r + ")", "LB", TriGo.base(r));
            T.eq("lbSite(" + r + ")", "V" + k, TriGo.lbSite(r));
            T.eq("site(" + r + ") stays empty (not L6)", "", TriGo.site(r));
            T.ok(r + " is not a hands-only L9..L12 run, not a same-lead run", !TriGo.isHandRun(r) && !TriGo.sameLead(r));
            T.eq("runTitle(" + r + ")", "LB   Bridge lying down, chest V" + k + " (3 straps + H10)", TriGo.runTitle(r));
            T.eq("menuTitle(" + r + ")", "Bridge lying down, chest V" + k + " (3 straps + H10)", LeadText.menuTitle(r));
            T.ok("runHow(" + r + ") lies down and names the H10, the press and the site", TriGo.runHow(r).startsWith("Lie on your back") && TriGo.runHow(r).contains("H10") && TriGo.runHow(r).contains("press all fingertips firmly for 2 s") && TriGo.runHow(r).contains(TriGo.lbWhere("V" + k)));
        }
        for (String bad : new String[] { "LB", "LBV0", "LBV7", "LBV", "LBV12", "lbv1", null }) { T.ok("not a run: " + bad, !TriGo.isRun(bad)); T.eq("no LB site: " + bad, "", TriGo.lbSite(bad)); }
        T.eq("straps(LB) empty (menu code only)", "", TriGo.straps("LB"));
        T.ok("LB codes are not in TriGo.RUNS (the Lab list keeps its runs)", !Arrays.asList(TriGo.RUNS).contains("LB") && !Arrays.asList(TriGo.RUNS).contains("LBV1"));
        T.ok("LeadText.MENU has LB after L12", Arrays.asList(LeadText.MENU).indexOf("LB") == Arrays.asList(LeadText.MENU).indexOf("L12") + 1);

        // 2. roles, exact (13 Dec placement, decided: the drawn-in bridge, clasp on the pod; updated on purpose)
        for (int k = 1; k <= 6; k++) {
            String r = "LBV" + k;
            T.eq("role A " + r, k == 2 ? "I: left upper arm, band slid up to just below the armpit fold, pod turned toward your breastbone; right MIDDLE on the clasp" : "I: left upper arm, band level with your nipple, pod turned toward your breastbone; right INDEX on the clasp", TriGo.role(r, "A"));
            T.eq("role B " + r, "V" + k + " minus RA: pod taped at V" + k + ", clasp up (towel with a hole for the clasp); right THUMB on the clasp", TriGo.role(r, "B"));
            T.eq("role C " + r, "III: band closed, pod skin side DOWN, taped on the bare front of the left thigh where your left fingertips land, clasp up; LEFT INDEX + MIDDLE on the clasp", TriGo.role(r, "C"));
            T.eq("position B " + r, "Chest V" + k, TriGo.positionFor(TriGo.role(r, "B")));
        }
        T.eq("position A: Bicep L (EcgPage.POSITION)", "Bicep L", TriGo.positionFor(TriGo.role("LBV1", "A")));
        T.eq("position C: Thigh L", "Thigh L", TriGo.positionFor(TriGo.role("LBV1", "C")));
        T.eq("lead of A (SixLead.leadOf)", "I", SixLead.leadOf(TriGo.role("LBV3", "A")));
        T.eq("lead of C (SixLead.leadOf)", "III", SixLead.leadOf(TriGo.role("LBV3", "C")));
        T.eq("lead of B unknown to SixLead (left out of its join)", "", SixLead.leadOf(TriGo.role("LBV3", "B")));
        T.eq("leadName B", "the chest lead", LeadText.leadName(TriGo.role("LBV2", "B")));
        T.eq("leadName A", "lead I", LeadText.leadName(TriGo.role("LBV2", "A")));
        T.eq("leadName C", "lead III", LeadText.leadName(TriGo.role("LBV2", "C")));
        T.eq("hand A", "RIGHT", LeadText.hand(TriGo.role("LBV1", "A")));
        T.eq("hand B", "RIGHT", LeadText.hand(TriGo.role("LBV1", "B")));
        T.eq("hand C", "LEFT", LeadText.hand(TriGo.role("LBV1", "C")));
        T.eq("hand A at V2 (middle finger)", "RIGHT", LeadText.hand(TriGo.role("LBV2", "A")));
        T.eq("touchOn A (index)", "RIGHT index fingertip on A's clasp", LeadText.touchOn(TriGo.role("LBV3", "A"), "A"));
        T.eq("touchOn B (thumb)", "RIGHT thumb on B's clasp", LeadText.touchOn(TriGo.role("LBV3", "B"), "B"));
        T.eq("touchOn C (index + middle)", "LEFT index + middle fingertips on C's clasp", LeadText.touchOn(TriGo.role("LBV3", "C"), "C"));
        T.eq("backOn B", "RIGHT thumb back on B's clasp", LeadText.backOn(TriGo.role("LBV3", "B"), "B"));
        T.eq("backOn A at V2 (middle finger)", "RIGHT middle fingertip back on A's clasp", LeadText.backOn(TriGo.role("LBV2", "A"), "A"));
        T.eq("fingersLine LBV1", "Fingertips on now: RIGHT on A's clasp, RIGHT on B's clasp, LEFT on C's clasp", LeadText.fingersLine("LBV1", "ABC"));
        T.eq("touchOn(null) as before", "fingertip on A's clasp", LeadText.touchOn(null, "A"));
        T.eq("LeadText.straps(LBV2) rows", 3, LeadText.straps("LBV2").size());

        // 3. the plan
        LeadPlace.Plan p = LeadPlace.of("LBV3");
        T.eq("posture SUPINE", LeadPlace.SUPINE, p.posture);
        T.eq("site A", LeadPlace.LUA, p.get("A").site);
        T.eq("site B", LeadPlace.CHEST, p.get("B").site);
        T.eq("chest of B", "V3", p.get("B").chest);
        T.eq("site C", LeadPlace.LTH, p.get("C").site);
        T.eq("posture text", "on your back, one pillow, left arm drawn in", LeadPlace.postureText(p));
        List<String[]> rows = LeadPlace.rows("LBV3");
        T.eq("rows", "A;lead I;left upper arm;RIGHT index fingertip|B;chest;chest at V3;RIGHT thumb|C;lead III;front of the left thigh;LEFT index + middle fingertips", String.join(";", rows.get(0)) + "|" + String.join(";", rows.get(1)) + "|" + String.join(";", rows.get(2)));
        T.eq("rows LBV2: A by the right middle finger", "RIGHT middle fingertip", LeadPlace.rows("LBV2").get(0)[3]);
        List<String> ck = LeadPlace.checklist("LBV3");
        T.ok("checklist: on the back", ck.contains("On your back on a bed, one pillow under the head, legs straight; shorts on"));
        T.ok("checklist: the H10 module at the back", ck.contains("H10: its belt turned so the module sits at the BACK just left of the spine (or taken off); copy A records it"));
        T.ok("checklist: A level with the nipple, pod toward the breastbone", ck.contains("Strap A on the left upper arm, band level with your nipple, pod turned toward your breastbone"));
        T.ok("checklist: C skin side down on top of the thigh", ck.contains("Strap C off the ankle, band closed: pod skin side DOWN, taped on the bare front of the left thigh where your left fingertips land, clasp up (checked at seconds 16 to 26)"));
        T.ok("checklist: B at V3, wet / clip / tape, clasp through the towel", ck.contains("Strap B taped at " + TriGo.lbWhere("V3") + ": skin wet, hair clipped, plaster or micropore over the pod; clasp up through a dry towel with a hole for the clasp"));
        T.ok("checklist: the 4-minute wait", ck.contains("Before the first LB run: wait 4 minutes after taping"));
        T.ok("checklist: the left arm drawn in", ck.contains("Left upper arm drawn in on a cloth, elbow on your lower ribs; LEFT index + middle fingertips on C's clasp"));
        T.ok("checklist: the right elbow, thumb on B, index on A", ck.contains("Right elbow on a towel; RIGHT thumb on B's clasp, RIGHT index on A's clasp (slide A's band until its clasp is under your index)"));
        T.ok("checklist: no other skin", ck.contains("No other skin on any clasp or pod"));
        List<String> ck2 = LeadPlace.checklist("LBV2");
        T.ok("checklist LBV2: A's band up, the right middle finger, skip if it strains", ck2.contains("Strap A on the left upper arm, band slid up to just below the armpit fold, pod turned toward your breastbone") && ck2.contains("Right elbow on a towel; RIGHT thumb on B's clasp, RIGHT middle finger on A's clasp; skip this run if it strains"));
        T.ok("checklist LBV3 / LBV2: no wired-layout line; LBV1 / LBV4..6 start with it", !ck.get(0).startsWith(TriGo.LB_WIRED) && !ck2.get(0).startsWith(TriGo.LB_WIRED) && LeadPlace.checklist("LBV1").get(0).startsWith(TriGo.LB_WIRED) && LeadPlace.checklist("LBV4").get(0).startsWith(TriGo.LB_WIRED) && LeadPlace.checklist("LBV6").get(0).startsWith(TriGo.LB_WIRED));
        T.ok("checklist: the 2 s press", ck.contains("In the first 10 s press all fingertips firmly for 2 s (the clock marker), then relax"));
        T.ok("checklist: keep still (the common last item)", "Keep still from the start to second 26; quiet breathing, no breath hold, no talking".equals(ck.get(ck.size() - 1)));
        boolean chair = false; for (String s : ck) if (s.contains("chair")) chair = true;
        T.ok("checklist: no chair when lying down", !chair);
        boolean belt5 = false; for (String s : LeadPlace.checklist("LBV5")) if (s.startsWith("Strap B taped") && s.contains("B goes just above the belt")) belt5 = true;
        T.ok("checklist LBV5: B just above the belt", belt5);
        boolean belt6 = TriGo.runHow("LBV6").contains("B goes just above the belt"), belt2 = TriGo.runHow("LBV2").contains("just above the belt");
        T.ok("runHow LBV6 says above the belt, LBV2 does not", belt6 && !belt2);
        T.eq("moves L1 -> LBV3", "[Strap A: from the left wrist to the left upper arm, Strap B: on the chest at V3, Strap C: from the left ankle to the front of the left thigh]", LeadPlace.moves("L1", "LBV3").toString());
        T.eq("moves LBV3 -> LBV2: B moves (A's band slides on the same arm)", "[Strap B: from the chest at V3 to the chest at V2]", LeadPlace.moves("LBV3", "LBV2").toString());
        T.eq("moves LBV2 -> LBV3: B back", "[Strap B: from the chest at V2 to the chest at V3]", LeadPlace.moves("LBV2", "LBV3").toString());
        T.eq("spoken move", "Next, LB. Strap B to the chest at V2.", LeadPlace.movesSpoken("LBV3", "LBV2"));
        T.ok("runHow LBV3: the decided posture, the H10 at the back, no wired line", TriGo.runHow("LBV3").contains(TriGo.LB_POSTURE) && TriGo.runHow("LBV3").contains("module sits at the BACK just left of the spine") && !TriGo.runHow("LBV3").contains(TriGo.LB_WIRED));
        T.ok("runHow LBV2: the R3 words", TriGo.runHow("LBV2").contains(TriGo.LB_V2));
        T.ok("runHow LBV1 / LBV4: the wired layout first", TriGo.runHow("LBV1").contains(TriGo.LB_WIRED) && TriGo.runHow("LBV4").contains(TriGo.LB_WIRED));
        T.eq("decided posture words", "On your back, one pillow. Left upper arm drawn in on a cloth, elbow on your lower ribs; left index + middle on C's clasp. Right elbow on a towel; right thumb on B's clasp, right index on A's clasp (slide A's band until its clasp is under your index). No other skin on any clasp or pod.", TriGo.LB_POSTURE);
        T.eq("decided R3 words", "Move only B to V2; slide A's band up to just below the armpit fold; right MIDDLE finger on A; skip if it strains.", TriGo.LB_V2);
        T.ok("V3 site words (halfway V2 / V4, the 4th and 5th spaces, the count from the 2nd rib)", TriGo.lbWhere("V3").startsWith("V3: halfway between V2 (the 4th intercostal space = the gap below the 4th rib, at the left edge of the breastbone) and V4 (the 5th space, in line with the middle of the collarbone)") && TriGo.lbWhere("V3").endsWith("the gap just below the 2nd rib (the bump at the top of the breastbone) is the 2nd space; count two more gaps"));
        T.ok("V2 / V4 / V5 site words", TriGo.lbWhere("V2").startsWith("V2: the 4th intercostal space (the gap below the 4th rib) at the LEFT edge of the breastbone") && TriGo.lbWhere("V4").startsWith("V4: the 5th intercostal space") && TriGo.lbWhere("V5").startsWith("V5: the same horizontal level as V4"));
        T.eq("wired layout words", "V1, V4-V6: wired layout, when the croc leads and gel tabs arrive", TriGo.LB_WIRED);
        T.ok("wire-free sites: V3 and V2 only", TriGo.lbWireFree("V3") && TriGo.lbWireFree("V2") && !TriGo.lbWireFree("V1") && !TriGo.lbWireFree("V4") && !TriGo.lbWireFree("V6"));

        // 4. posture keys
        T.eq("posture site A", PostureCheck.UARM_L, PostureCheck.siteOf("LBV1", "A"));
        T.eq("posture site B (chest = OTHER)", PostureCheck.OTHER, PostureCheck.siteOf("LBV1", "B"));
        T.eq("posture site C", PostureCheck.THIGH_L, PostureCheck.siteOf("LBV1", "C"));
        // 13 Dec, re-derived on purpose: C's pod skin side DOWN, taped on top of the thigh = outer face up = g = +z under the INFERRED frame (as the held ankle reads); either sign passes (H1)
        PostureCheck.Verdict v = PostureCheck.check("C", PostureCheck.THIGH_L, still(0.02, -0.03, 0.99), null);
        T.eq("THIGH_L pod skin side down on top of the thigh (g = +z) passes", PostureCheck.OK, v.state);
        T.ok("THIGH_L flat on top: tilt small", v.tilt < 5);
        v = PostureCheck.check("C", PostureCheck.THIGH_L, still(0.17, 0, 0.985), null);
        T.eq("THIGH_L on top of a thigh sloping 10 degrees passes", PostureCheck.OK, v.state);
        v = PostureCheck.check("C", PostureCheck.THIGH_L, still(0.02, -0.03, -0.99), null);
        T.eq("THIGH_L the other way up (g = -z, the frame's sign is INFERRED) passes", PostureCheck.OK, v.state);
        for (double[] g : new double[][] { { 0.277, 0.214, 0.937 }, { 0.197, -0.025, 0.980 }, { 0.188, -0.238, 0.953 }, { 0.302, 0.233, 0.925 } })      // review L (H1): C's four held L1 ankle reads (+z), either sign
            for (double sg : new double[] { 1, -1 }) T.eq("THIGH_L real held vector " + Arrays.toString(g) + " x " + sg + " passes (flat either way up)", PostureCheck.OK, PostureCheck.check("C", PostureCheck.THIGH_L, still(sg * g[0], sg * g[1], sg * g[2]), null).state);
        v = PostureCheck.check("C", PostureCheck.THIGH_L, still(1, 0, 0), null);
        T.eq("THIGH_L on its edge fails as TILT", PostureCheck.TILT, v.state);
        T.eq("THIGH_L tilt words (13 Dec)", "Thigh strap C is tilted (90°): pod skin side down, taped flat on the front of the thigh, clasp up", v.msg);
        v = PostureCheck.check("C", PostureCheck.THIGH_L, still(0.5, 0, 0.866), null);
        T.eq("THIGH_L on top, tilted 30 degrees, fails", PostureCheck.TILT, v.state);
        v = PostureCheck.check("C", PostureCheck.THIGH_L, still(0.5, 0, -0.866), null);
        T.eq("THIGH_L the other way up, tilted 30 degrees, fails", PostureCheck.TILT, v.state);
        PostureCheck.Sec[] wob = still(0, 0, 1); wob[3] = new PostureCheck.Sec(0.08, 0, 0.997, 0.002);
        T.eq("THIGH_L uses the ankle's wobble limit (4.6 deg moves)", PostureCheck.MOVING, PostureCheck.check("C", PostureCheck.THIGH_L, wob, null).state);
        T.eq("UARM_L the same wobble passes (wrist limit 6 deg)", PostureCheck.OK, PostureCheck.check("A", PostureCheck.UARM_L, wob, null).state);
        T.eq("UARM_L has no tilt gate", PostureCheck.OK, PostureCheck.check("A", PostureCheck.UARM_L, still(1, 0, 0), null).state);
        T.eq("UARM_L moving words", "Upper-arm strap A moves: rest the drawn-in left arm on the cloth and keep it still", PostureCheck.msgFor("A", PostureCheck.UARM_L, PostureCheck.MOVING, Double.NaN, Double.NaN));
        T.eq("THIGH_L OK words", "still, pod flat on the thigh (tilt 4°)", PostureCheck.msgFor("C", PostureCheck.THIGH_L, PostureCheck.OK, 4.2, Double.NaN));
        T.eq("old keys unchanged: ankle tilt words", "Ankle strap C is tilted (30°): rest the shin level across the right knee, strap face up", PostureCheck.msgFor("C", PostureCheck.ANKLE_L, PostureCheck.TILT, 30, Double.NaN));
        T.eq("old keys unchanged: ankle +z passes", PostureCheck.OK, PostureCheck.check("C", PostureCheck.ANKLE_L, still(0, 0, 1), null).state);
        T.eq("old keys unchanged: ankle -z tilts", PostureCheck.TILT, PostureCheck.check("C", PostureCheck.ANKLE_L, still(0, 0, -1), null).state);
        T.eq("old keys unchanged: the four names", "ANKLE_L,WRIST_L,WRIST_R,OTHER", PostureCheck.ANKLE_L + "," + PostureCheck.WRIST_L + "," + PostureCheck.WRIST_R + "," + PostureCheck.OTHER);
        T.ok("old thresholds unchanged", PostureCheck.ANKLE_TILT_MAX == 25 && PostureCheck.ANKLE_WOBBLE_MAX == 3.0 && PostureCheck.WRIST_WOBBLE_MAX == 6.0 && PostureCheck.ANKLE_STEP_P90_MAX == 0.030 && PostureCheck.WRIST_STEP_P90_MAX == 0.060 && PostureCheck.REF_ANKLE_MAX == 15 && PostureCheck.REF_WRIST_MAX == 30);

        // 5. needs, the next run
        T.eq("need kind LBV1", RunNeeds.HANDS, RunNeeds.of("LBV1").kind);
        T.eq("need kind LB (menu)", RunNeeds.HANDS, RunNeeds.of("LB").kind);
        T.ok("need names the H10 and the tape", RunNeeds.of("LBV3").need.contains("Polar H10") && RunNeeds.of("LBV3").need.contains("plaster or micropore") && RunNeeds.of("LBV3").need.contains("V3"));
        T.eq("pill line", "LB V2  ·  Hands only", RunNeeds.pillLine("LBV2"));
        T.eq("keyOf LBV2", "LBV2", LeadNext.keyOf("LBV2"));
        for (String k : LeadNext.HANDS) T.ok("HANDS has no LB code: " + k, !TriGo.isBridgeRun(k));
        T.eq("chips", "LBV1,LBV2,LBV3,LBV4,LBV5,LBV6", String.join(",", LeadNext.LB));
        // 13 Dec order (decided; updated on purpose): R2 LBV3, R3 LBV2 (may be skipped), R4 LBV3 again; nothing optional without the wires
        T.eq("evening runs", "LBV3,LBV2,LBV3", String.join(",", LeadNext.LB_EVENING));
        T.eq("nothing optional (wired layout later)", 0, LeadNext.LB_MORE.length);
        T.eq("next of none", "LBV3", LeadNext.lbNext(new ArrayList<String>()));
        T.eq("next after LBV3", "LBV2", LeadNext.lbNext(Arrays.asList("LBV3")));
        T.eq("next after LBV3, LBV2: the repeat", "LBV3", LeadNext.lbNext(Arrays.asList("LBV3", "LBV2")));
        T.eq("next after the repeat: done", "", LeadNext.lbNext(Arrays.asList("LBV3", "LBV2", "LBV3")));
        T.eq("R3 skipped: LBV3 twice is R2 and R4", "", LeadNext.lbNext(Arrays.asList("LBV3", "LBV3")));
        T.eq("R3 skipped: 3 steps done", 3, LeadNext.lbDone(Arrays.asList("LBV3", "LBV3")));
        T.eq("a run out of order is skipped over", "LBV2", LeadNext.lbNext(Arrays.asList("LBV2", "LBV3")));
        T.eq("an old-order LBV1 does not count", "LBV3", LeadNext.lbNext(Arrays.asList("LBV1")));
        T.eq("hint 0", "Next tonight: LBV3 (R2), strap B taped at V3", LeadNext.lbHint(new ArrayList<String>()));
        T.eq("hint 1", "Next tonight: LBV2 (R3): move only strap B to V2, A's band up to just below the armpit fold (skip it if it strains)", LeadNext.lbHint(Arrays.asList("LBV3")));
        T.eq("hint 2", "Next tonight: LBV3 again (R4), within 30 minutes of R2: strap B back to V3, A's band back level with your nipple", LeadNext.lbHint(Arrays.asList("LBV3", "LBV2")));
        T.eq("hint 3: done", "Tonight's LB runs are done: bundle and send (4-device evening, step 7)", LeadNext.lbHint(Arrays.asList("LBV3", "LBV2", "LBV3")));
        T.eq("hint after a skipped R3: done", "Tonight's LB runs are done: bundle and send (4-device evening, step 7)", LeadNext.lbHint(Arrays.asList("LBV3", "LBV3")));
        long now = 1765574400000L;      // 12 Dec 2025 21:20 UTC (any fixed time)
        List<LeadPacket> all = new ArrayList<>();
        all.add(pk("LBV2", "A", now - 600000L)); all.add(pk("LBV2", "C", now - 600000L)); all.add(pk("LBV1", "A", now - 1500000L)); all.add(pk("L1", "A", now - 2400000L)); all.add(pk("LBV1", "A", now - 30L * 3600000L));
        T.eq("tonight: time order, one entry a run, 6 h window", "[LBV1, LBV2]", LeadNext.lbTonight(all, now).toString());
        Map<String, LeadNext.Summary> sums = LeadNext.summarise(all);
        T.ok("the pick is never an LB run", !TriGo.isBridgeRun(LeadNext.pick(sums, now, TimeZone.getTimeZone("UTC")).code));
        for (String k : LeadNext.set(sums, now, TimeZone.getTimeZone("UTC"))) T.ok("the set has no LB run: " + k, !TriGo.isBridgeRun(k));

        // 6. the procedure
        T.eq("procedure steps in order", "[h10, r1, setup, r2, r3, r4, send, more]", LeadEvening.order().toString());
        T.eq("step runs (13 Dec order)", "|L1||LBV3|LBV2|LBV3||", LeadEvening.STEPS[0].run + "|" + LeadEvening.STEPS[1].run + "|" + LeadEvening.STEPS[2].run + "|" + LeadEvening.STEPS[3].run + "|" + LeadEvening.STEPS[4].run + "|" + LeadEvening.STEPS[5].run + "|" + LeadEvening.STEPS[6].run + "|" + LeadEvening.STEPS[7].run);
        T.ok("only the last step is optional", LeadEvening.STEPS[7].optional && !LeadEvening.STEPS[6].optional && !LeadEvening.STEPS[0].optional);
        T.eq("optional runs: none (wired layout later)", "", String.join(",", LeadEvening.MORE_RUNS));
        T.ok("step 1 text: belt and module for R1, turned to the back before the Bridge", LeadEvening.STEPS[0].text.contains("Belt just under the nipples; module at the front edge of the LEFT armpit") && LeadEvening.STEPS[0].text.contains("before the Bridge set-up its belt is turned so the module sits at the back"));
        T.ok("step 3 text: H10 module to the back, A level with the nipple, C skin side down on top of the thigh, B at V3, 4 minutes", LeadEvening.STEPS[2].text.contains("turn its belt so the module sits at the BACK just left of the spine (or take it off)") && LeadEvening.STEPS[2].text.contains("band level with your nipple, pod turned toward your breastbone") && LeadEvening.STEPS[2].text.contains("pod skin side DOWN, taped on the bare front of the left thigh where your left fingertips land, clasp up") && LeadEvening.STEPS[2].text.contains("Strap B at " + TriGo.lbWhere("V3")) && LeadEvening.STEPS[2].text.contains("Wait 4 minutes"));
        T.ok("step 4 text: the decided posture", LeadEvening.STEPS[3].text.startsWith(TriGo.LB_POSTURE));
        T.ok("step 5 text: the decided R3 words, skip allowed", LeadEvening.STEPS[4].text.startsWith(TriGo.LB_V2) && LeadEvening.STEPS[4].text.contains("Skipped: tick Done and go on to R4") && LeadEvening.STEPS[4].title.contains("skip it if it strains"));
        T.ok("step 6 text: back to V3 within 30 minutes of R2", LeadEvening.STEPS[5].text.contains("within 30 minutes of R2") && LeadEvening.STEPS[5].text.startsWith("Move strap B back to V3"));
        T.ok("step 8 text: the wired layout", LeadEvening.STEPS[7].text.startsWith(TriGo.LB_WIRED));
        T.ok("WHY: V3, V2, V3", LeadEvening.WHY.contains("at V3, V2 (skip it if it strains) and V3 again"));
        T.eq("LB_WHY (13 Dec)", "Lying on your back, no wires: strap A on the drawn-in left upper arm gives lead I, strap C taped on top of the left thigh lead III and strap B, taped at a chest site, the chest against the right arm, all on one heartbeat; each clasp sits on its pod, under a fingertip. The H10 (its module at the back, or off) gives the rhythm. The phone shows the six limb leads from A and C; lbscore.py makes the Wilson chest lead. V3 with the limb leads on every beat is the best wire-free run; V1-V6 come with the wired layout.", LeadText.LB_WHY);
        // 13 Dec: the retired words appear in no Bridge text
        List<String> lbTexts = new ArrayList<>(Arrays.asList(LeadText.LB_WHY, LeadEvening.WHY, LeadEvening.MORE_SITES, TriGo.runHow("LB"), RunNeeds.of("LBV3").need, PostureCheck.msgFor("C", PostureCheck.THIGH_L, PostureCheck.TILT, 30, Double.NaN), PostureCheck.msgFor("C", PostureCheck.THIGH_L, PostureCheck.OK, 3, Double.NaN), PostureCheck.msgFor("A", PostureCheck.UARM_L, PostureCheck.MOVING, Double.NaN, Double.NaN)));
        for (LeadEvening.Step st : LeadEvening.STEPS) if (!"h10".equals(st.id) && !"r1".equals(st.id)) lbTexts.add(st.text);
        for (String r : TriGo.LB_RUNS) { lbTexts.add(TriGo.runHow(r)); lbTexts.addAll(LeadPlace.checklist(r)); lbTexts.addAll(LeadText.straps(r)); for (String l : TriGo.LETTERS) { lbTexts.add(TriGo.role(r, l)); lbTexts.add(LeadText.touchOn(TriGo.role(r, l), l)); } for (String[] rw : LeadPlace.rows(r)) lbTexts.add(String.join(";", rw)); }
        for (String h : new String[] { "", "LBV3", "LBV3,LBV2" }) lbTexts.add(LeadNext.lbHint(h.isEmpty() ? new ArrayList<String>() : Arrays.asList(h.split(","))));
        String retired = "";
        for (String t : lbTexts) for (String bad : new String[] { "thumb on A", "RIGHT thumb on A's", "index fingertip on B", "index on B", "clasp on top", "skin side up", "under the thigh", "under the bare", "mid-biceps", "front edge of the LEFT armpit", "stays untouched", "LBV1 with the H10" }) if (t.contains(bad)) retired += bad + " in [" + t.substring(0, Math.min(60, t.length())) + "]; ";
        T.eq("no retired placement words in any Bridge text", "", retired);
        // integration fix M6 (13 Dec), updated on purpose: the NEWEST lbscore*.py under Downloads (lbscore12.py, 'lbscore (1).py'; find's first hit could be an old copy), under a Termux wake lock
        T.eq("Termux line", "termux-wake-lock; cd ~/storage/downloads; python3 -I \"$(find -L . -name 'lbscore*.py' -printf '%T@ %p\\n' | sort -nr | head -1 | cut -d' ' -f2-)\"; termux-wake-unlock", LeadBridge.TERMUX);
        T.ok("Termux line: not find's first hit", !LeadBridge.TERMUX.contains("lbscore.py | head -1") && LeadBridge.LBSCORE_LINE.endsWith(LeadBridge.TERMUX));
        T.eq("wait not started", "4:00 to wait after taping", LeadEvening.waitText(0L, now));
        T.eq("wait 30 s in", "3:30 left", LeadEvening.waitText(now - 30000L, now));
        T.eq("wait over", "4 minutes are up: lie still and go to step 4", LeadEvening.waitText(now - 240000L, now));
        T.ok("waitOver", LeadEvening.waitOver(now - 240000L, now) && !LeadEvening.waitOver(now - 239000L, now) && !LeadEvening.waitOver(0L, now));
        // review L (low L1), updated on purpose: the 30 minutes are checked against R4's start (a Start tapped now begins R4 TriGo.LEAD_MS later), the time left is the time left to TAP, rounded down
        T.eq("start delay of a run", 30000L, TriGo.LEAD_MS);
        T.eq("since R2 not started", "R2 has not been started from this screen yet.", LeadEvening.sinceR2(0L, 0L, now));
        T.eq("since R2 12 min", "R2 started 12 min ago: tap Start within 17 min (R4 starts 30 s after the tap, within 30 minutes of R2).", LeadEvening.sinceR2(now - 12L * 60000L, 0L, now));
        T.eq("since R2 29:00: under a minute to tap", "R2 started 29 min ago: tap Start within under a minute (R4 starts 30 s after the tap, within 30 minutes of R2).", LeadEvening.sinceR2(now - 29L * 60000L, 0L, now));
        T.ok("since R2 29:45: a Start now begins R4 at 30:15, late", LeadEvening.sinceR2(now - 29L * 60000L - 45000L, 0L, now).startsWith("R2 started 29 min ago: a Start now begins R4 past the 30-minute limit") && LeadEvening.repeatLate(now - 29L * 60000L - 45000L, now + TriGo.LEAD_MS));
        T.ok("since R2 29:30 exactly: R4 at 30:00 is still within", !LeadEvening.repeatLate(now - 29L * 60000L - 30000L, now + TriGo.LEAD_MS) && LeadEvening.sinceR2(now - 29L * 60000L - 30000L, 0L, now).contains("tap Start within under a minute"));
        T.ok("since R2 34 min: late", LeadEvening.sinceR2(now - 34L * 60000L, 0L, now).startsWith("R2 started 34 min ago: a Start now begins R4 past the 30-minute limit") && LeadEvening.repeatLate(now - 34L * 60000L, now) && !LeadEvening.repeatLate(now - 29L * 60000L, now));
        T.eq("R4 started 27 min after R2 (its actual shared start)", "R4 started 27 min after R2: within the 30-minute limit.", LeadEvening.sinceR2(now - 40L * 60000L, now - 13L * 60000L, now));
        T.ok("R4 started 31 min after R2: past", LeadEvening.sinceR2(now - 40L * 60000L, now - 9L * 60000L, now).startsWith("R4 started 31 min after R2: past the 30-minute limit"));
        T.ok("an R4 time older than R2 (R2 run again) is not R4", LeadEvening.sinceR2(now - 5L * 60000L, now - 50L * 60000L, now).startsWith("R2 started 5 min ago: tap Start within 24 min"));
        T.eq("R2 armed, its start 30 s ahead", "R2 starts in under a minute.", LeadEvening.sinceR2(now + 25000L, 0L, now));
        T.eq("startKey r2", LeadEvening.K_R2, LeadEvening.startKey("r2"));
        T.eq("startKey r4", LeadEvening.K_R4, LeadEvening.startKey("r4"));
        T.eq("startKey r3 / r1 / null: none", "||", LeadEvening.startKey("r3") + "|" + LeadEvening.startKey("r1") + "|" + LeadEvening.startKey(null));
        // review L (M-c): a stored tick / time counts for 6 hours from when it was set
        T.ok("fresh: just set", LeadEvening.fresh(now, now));
        T.ok("fresh: 5 h 59 min", LeadEvening.fresh(now - 6L * 3600000L + 60000L, now));
        T.ok("not fresh: 6 h", !LeadEvening.fresh(now - 6L * 3600000L, now));
        T.ok("not fresh: next evening (24 h)", !LeadEvening.fresh(now - 24L * 3600000L, now));
        T.ok("not fresh: never set (0)", !LeadEvening.fresh(0L, now));
        T.ok("fresh: an armed R2 30 s ahead", LeadEvening.fresh(now + TriGo.LEAD_MS, now));
        T.ok("not fresh: 2 min in the future (clock moved)", !LeadEvening.fresh(now + 120000L, now));
        T.ok("step 1 text: every copy needs 0.136.0", LeadEvening.STEPS[0].text.startsWith("All three copies (A, B and C) need MG Heart 0.136.0 for the LB runs"));
        T.ok("LB note: needs 0.136.0 in every copy", LeadSheet.LB_NEW_RUN_NOTE.startsWith("Runs LBV1 to LBV6 need MG Heart 0.136.0 in every copy (A, B and C).") && LeadSheet.LB_NEW_RUN_NOTE.endsWith("Update every copy to 0.136.0 and run it again."));
        boolean[] dn = new boolean[LeadEvening.STEPS.length];
        T.eq("progress none", "Next: step 1 of 7, H10 on", LeadEvening.progressLine(dn));
        dn[0] = true; dn[1] = true;
        T.eq("progress two", "Next: step 3 of 7, Bridge set-up", LeadEvening.progressLine(dn));
        Arrays.fill(dn, true); dn[7] = false;
        T.eq("progress all", "All 7 steps done (step 8 is optional)", LeadEvening.progressLine(dn));
        TimeZone utc = TimeZone.getTimeZone("UTC");
        T.eq("tonight's zips", "[MG_run_L1_20251212_2040.zip, MG_run_LBV1_20251212_2055.zip, MG_run_LBV2_20251212_2110.zip]", LeadEvening.zipNames(all, now, utc).toString());
        T.eq("tonight's line", "Tonight: L1 20:40  ·  LBV1 20:55  ·  LBV2 21:10", LeadEvening.tonightLine(all, now, utc));
        T.eq("tonight none", "No run of tonight in this copy yet.", LeadEvening.tonightLine(new ArrayList<LeadPacket>(), now, utc));

        // 6b. review L: the procedure's buttons take their run from STEPS (no run code written in LeadEveningPage), and B / C get only the one line
        String pg = new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(System.getProperty("repo", "."), "app/src/main/java/com/noop/mgecg/LeadEveningPage.java")), "UTF-8");
        T.ok("LeadEveningPage writes no run code of its own", !pg.contains("\"L1\"") && !pg.contains("\"LBV1\"") && !pg.contains("\"LBV2\""));
        T.eq("LeadEveningPage: 4 runButton(.., s.run, s.id) + 1 for MORE_RUNS", 5, pg.split("runButton\\(").length - 2);
        T.ok("LeadEveningPage.open: copy B / C returns with ONLY_A first", pg.indexOf("if (CopyB.B) { new AlertDialog.Builder(a).setTitle(LeadEvening.TITLE).setMessage(LeadEvening.ONLY_A)") > 0 && pg.indexOf("if (CopyB.B)") < pg.indexOf("new Screen(p, a)"));
        // review L (M-b, the two checks listed but not applied by the reviewer): EcgPage's 'LB' intercept and LeadSheet's copy-B guards
        String ep = src("EcgPage.java"), sh = src("LeadSheet.java"), lpg = src("LeadPage.java");
        int ls = ep.indexOf("void leadStart(final String lrun) {"), lbI = ls < 0 ? -1 : ep.indexOf("if (\"LB\".equals(lrun)) {", ls), l12 = ls < 0 ? -1 : ep.indexOf("if (\"L12\".equals(lrun))", ls), plain = ls < 0 ? -1 : ep.indexOf("cuffThen(() -> a.triGo(lrun));", ls);
        T.ok("EcgPage.leadStart: 'LB' alone asks the chest site and returns before the plain TRI-GO", ls > 0 && lbI > ls && l12 > lbI && plain > l12 && ep.substring(lbI, l12).contains("a.triGo(TriGo.LB_RUNS[which])") && ep.substring(lbI, l12).contains("return;"));
        T.ok("LeadSheet: NEXT TONIGHT (back to the procedure) only in copy A", sh.contains("if (!l.lbHint.isEmpty() && !CopyB.B) {"));
        T.ok("LeadSheet: the LB card of copy B / C has no Start (it says copy A starts it)", sh.contains("if (\"LB\".equals(code) && CopyB.B) {") && sh.indexOf("if (\"LB\".equals(code) && CopyB.B) {") < sh.indexOf("TextView go = button(a, \"Start\", true);"));
        T.ok("LeadSheet: the procedure row has its Open button only in copy A", sh.contains("if (!CopyB.B) {\n                    TextView go = button(a, \"Open\", true); go.setContentDescription(\"Open the \" + LeadEvening.TITLE);"));
        T.ok("LeadSheet: both waiting cards of an LB run carry the 0.136.0 note", sh.contains("else if (TriGo.isBridgeRun(kr)) c.addView(t(a, LB_NEW_RUN_NOTE,") && sh.contains("else if (TriGo.isBridgeRun(run)) c.addView(t(a, LB_NEW_RUN_NOTE,"));
        T.ok("LeadSheet: the LB card says How to lie", sh.contains("final String howWord = \"LB\".equals(code) ? \"How to lie\" : \"How to sit\";"));
        // review L (lows): R2 / R4 stamped only when the start is armed; the result card's way back is honoured for 15 s only; the screen leaves with its activity
        T.ok("LeadEveningPage stamps no R2 / R4 at the tap", !pg.contains("putLong(LeadEvening.K_R2") && !pg.contains("putLong(LeadEvening.K_R4") && pg.contains("LeadPage.startFromProcedure(p, a, code, stepId);"));
        int arm = lpg.indexOf("f.triAt = at; f.run = r; f.phase = ARMED;"), st = lpg.indexOf("if (!f.procStep.isEmpty()) LeadEveningPage.armed(a, f.procStep, at);");
        T.ok("LeadPage: the procedure's step time = the flight's armed shared start", arm > 0 && st > arm && st - arm < 300);
        T.ok("LeadPage.startFromProcedure: the step id goes on the new flight only", lpg.contains("if (f == null || f.phase != TAPPED || !code.equals(f.code)) return false;\n            f.procStep = stepId == null ? \"\" : stepId;"));
        T.ok("LeadPage: the procedure's way back is a time, cleared at the next open", lpg.contains("long w = eveningWantedMs, now = System.currentTimeMillis(); eveningWantedMs = 0L;") && lpg.contains("now - w > EVENING_WANTED_MS) return;") && LeadPage.EVENING_WANTED_MS == 15000L && !lpg.contains("eveningWanted = true") && sh.contains("LeadPage.wantEvening(); LeadPage.fromResult(a);"));
        T.ok("LeadEveningPage: dismissed when its activity finishes", pg.contains("if ((a.isFinishing() || a.isDestroyed()) && d.isShowing()) try { d.dismiss(); } catch (Throwable ignored) { }"));
        T.ok("LeadEveningPage: nothing read while it has no window focus", pg.contains("if (!seen) { n = 0;") && pg.contains("seen = w != null && w.getDecorView().hasWindowFocus();"));
        T.ok("LeadEveningPage: ticks and times through fresh()", pg.contains("LeadEvening.fresh(p.getLong(LeadEvening.K_DONE_MS + id, 0L), now)") && pg.contains("freshMs(pr, LeadEvening.K_WAIT, now)") && pg.contains("freshMs(pr, LeadEvening.K_R2, now), r4 = freshMs(pr, LeadEvening.K_R4, now)") && pg.contains("boolean was = ticked(pr, s.id, System.currentTimeMillis());"));
        T.ok("LeadEveningPage: the R4 line turns rose against R4's actual start once armed, else a tap now + LEAD_MS (review 136F)", pg.contains("LeadEvening.repeatLate(r2, r4 > r2 ? r4 : now + TriGo.LEAD_MS) ? ROSE : GOLD"));
        T.ok("LeadEveningPage: the H10 line is the status (no doubled H10)", pg.contains("h10Line.setText(h10.isEmpty() ? \"H10: …\" : h10);") && !pg.contains("\"H10: \" + "));

        // 7. the pictures
        // 13 Dec (updated on purpose): A on the drawn-in left upper arm, B at V3, C on top of the left thigh, the H10 module at the back (dashed) in both pictures
        List<LeadDraw.Op> body = LeadDraw.body("LBV3", 120, 228), clasp = LeadDraw.clasp("LBV3", 228, 228);
        boolean backB = false, backC = false, solidH10 = false; int dots = 0, dashB = 0, dashC = 0; float[] ax = null, bx = null, cx = null;
        for (LeadDraw.Op o : body) {
            if (o.kind == LeadDraw.TEXT && "H10 at the back".equals(o.text)) backB = true;
            if (o.kind == LeadDraw.PATH && o.color == LeadDraw.H10) { if (o.dash) dashB++; else solidH10 = true; }
            if (o.kind == LeadDraw.RRECT && o.color == LeadDraw.H10) solidH10 = true;
            if (o.kind == LeadDraw.CIRCLE && (o.color == LeadDraw.colour("A") || o.color == LeadDraw.colour("B") || o.color == LeadDraw.colour("C"))) { dots++; float[] xy = { o.x, o.y }; if (o.color == LeadDraw.colour("A")) ax = xy; else if (o.color == LeadDraw.colour("B")) bx = xy; else cx = xy; }
        }
        boolean beltWord = false;      // the close-up's L marks share the H10 colour, so there the old module box is checked by its word
        for (LeadDraw.Op o : clasp) { if (o.kind == LeadDraw.TEXT && "H10 module at the back".equals(o.text)) backC = true; if (o.kind == LeadDraw.TEXT && "H10 belt".equals(o.text)) beltWord = true; if (o.kind == LeadDraw.PATH && o.color == LeadDraw.H10 && o.dash) dashC++; }
        T.ok("body map: the H10 module at the back, dashed (belt and module)", backB && dashB == 2);
        T.ok("close-up: the H10 module at the back, its belt dashed", backC && dashC == 1);
        T.ok("no H10 module drawn at the front any more (body map: no solid H10 mark; close-up: no 'H10 belt' box)", !solidH10 && !beltWord);
        T.ok("body map: three strap dots", dots == 3);
        T.ok("body map: A on the figure's left (viewer's right) of B, at about B's height; C lower, on the thigh", ax != null && bx != null && cx != null && ax[0] > bx[0] && Math.abs(ax[1] - bx[1]) < 10 * 228f / 190f && cx[1] > ax[1] + 30);
        boolean bed = false, armLbl = false, thLbl = false; for (LeadDraw.Op o : body) if (o.kind == LeadDraw.TEXT && "on your back, one pillow, left arm drawn in".equals(o.text)) bed = true;
        for (LeadDraw.Op o : clasp) { if (o.kind == LeadDraw.TEXT && "left upper arm, drawn in".equals(o.text)) armLbl = true; if (o.kind == LeadDraw.TEXT && "front of the left thigh, C's pod on top".equals(o.text)) thLbl = true; }
        T.ok("body map: the lying caption", bed);
        T.ok("close-up: the drawn-in arm and C on top of the thigh", armLbl && thLbl);

        // 8. the old runs: every word and picture as in 0.135.0
        T.eq("old run snapshot (LbSnap) as in 0.135.0", OLD_SNAP_SHA, LbSnap.sha(LbSnap.all()));

        System.exit(T.done());
    }
}
