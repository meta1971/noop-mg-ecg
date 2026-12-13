package com.noop.mgecg;

import java.security.MessageDigest;
import java.util.List;

/** 0.136.0 (part L): the snapshot of every word and picture the lead-run helpers give for the runs that existed before the LB runs. LbRunTest asserts its SHA-256 against the value taken from the
 *  reviewed 0.135.0 tree (b135) BEFORE the LB runs were added, so an LB change that touches an old run's text, role, strap, site, posture, checklist, need or picture fails. Not a test by itself (no main). */
final class LbSnap {
    private LbSnap() { }

    /** The old run codes (0.135.0): TriGo.RUNS, the chest sites of L6, the chest pairs of L12, the menu-only codes and a few unknown codes. */
    static final String[] OLD = { "L1", "L2", "L3", "L4", "L5", "L7", "L8", "L6", "LS", "L9", "L10", "L11", "L12",
            "L6V1", "L6V2", "L6V3", "L6V4", "L6V5", "L6V6", "L12a", "L12b", "L12c", "12", "12H", "", "X", "L13", "LT" };

    static String all() {
        StringBuilder sb = new StringBuilder();
        String[] L = { "A", "B", "C" };
        for (String r : OLD) {
            sb.append("#").append(r).append('\n');
            sb.append(TriGo.runTitle(r)).append('|').append(TriGo.runHow(r)).append('|').append(TriGo.straps(r)).append('|').append(TriGo.base(r)).append('|').append(TriGo.site(r)).append('|').append(TriGo.pair(r))
              .append('|').append(TriGo.isRun(r)).append('|').append(TriGo.isHandRun(r)).append('|').append(TriGo.sameLead(r)).append('\n');
            for (String l : L) {
                String ro = TriGo.role(r, l);
                sb.append(l).append(':').append(ro).append('|').append(TriGo.positionFor(ro)).append('|').append(TriGo.uses(r, l)).append('|').append(LeadText.leadName(ro)).append('|').append(LeadText.hand(ro))
                  .append('|').append(LeadText.touchOn(ro, l)).append('|').append(LeadText.backOn(ro, l)).append('|').append(LeadText.lostCue(l, ro)).append('|').append(LeadText.where(ro)).append('|').append(LeadPlace.siteOf(ro))
                  .append('|').append(SixLead.leadOf(ro)).append('|').append(SixLead.expectedSignForRole(ro)).append('|').append(PostureCheck.siteOf(r, l)).append('\n');
            }
            sb.append(LeadText.menuTitle(r)).append('|').append(LeadText.menuWhy(r)).append('|').append(LeadText.straps(r)).append('|').append(LeadText.fingersLine(r, TriGo.straps(r))).append('\n');
            RunNeeds.Need n = RunNeeds.of(r);
            sb.append(n.kind).append('|').append(n.line()).append('|').append(RunNeeds.pillLine(r)).append('\n');
            LeadPlace.Plan p = LeadPlace.of(r);
            sb.append(p.posture).append('|').append(LeadPlace.postureText(p)).append('|').append(LeadPlace.clothText(p)).append('|').append(p.notes).append('\n');
            for (String[] row : LeadPlace.rows(r)) sb.append(String.join(";", row)).append('\n');
            sb.append(LeadPlace.checklist(r)).append('\n');
            sb.append(LeadNext.title(r)).append('|').append(LeadNext.keyOf(r)).append('|').append(LeadNext.shortCode(r)).append('|').append(LeadNext.hands(r)).append('\n');
            ops(sb, LeadDraw.body(r, 120, 228)); ops(sb, LeadDraw.clasp(r, 228, 228));
        }
        for (int i = 0; i < OLD.length; i++) for (int j = 0; j < OLD.length; j++) if (i != j) { sb.append(LeadPlace.moves(OLD[i], OLD[j])).append(LeadPlace.movesSpoken(OLD[i], OLD[j])).append('\n'); }
        for (String k : TriGo.RUNS) sb.append(k).append(',');
        for (String k : LeadNext.HANDS) sb.append(k).append(',');
        for (String k : LeadNext.WIRE) sb.append(k).append(',');
        sb.append('\n');
        // PostureCheck, the old site keys: words of every state and a set of verdicts on fixed seconds
        String[] sites = { PostureCheck.ANKLE_L, PostureCheck.WRIST_L, PostureCheck.WRIST_R, PostureCheck.OTHER };
        for (String s : sites) {
            for (int st = -1; st <= 5; st++) sb.append(PostureCheck.msgFor("C", s, st, 12.0, 20.0)).append('|').append(PostureCheck.msgFor("A", s, st, Double.NaN, Double.NaN)).append('\n');
            for (double[] g : new double[][] { { 0, 0, 1 }, { 0, 0, -1 }, { 0.3, 0.1, 0.95 }, { 0.7, 0, 0.7 }, { 1, 0, 0 } }) for (double jig : new double[] { 0.0, 0.004, 0.03 }) {
                PostureCheck.Sec[] w = new PostureCheck.Sec[10];
                for (int i = 0; i < 10; i++) w[i] = new PostureCheck.Sec(g[0] + (i % 2 == 0 ? jig : -jig), g[1], g[2], i == 9 ? jig * 3 : jig);
                PostureCheck.Verdict v = PostureCheck.check("C", s, w, null), vr = PostureCheck.check("C", s, w, new double[] { 0, 0.5, 0.86 });
                sb.append(v.state).append(',').append(v.msg).append(',').append(String.format(java.util.Locale.US, "%.3f,%.3f,%.4f", v.tilt, v.wobble, v.stepP90)).append(';').append(vr.state).append(',').append(vr.msg).append('\n');
            }
        }
        sb.append(PostureCheck.ANKLE_TILT_MAX).append(PostureCheck.ANKLE_WOBBLE_MAX).append(PostureCheck.WRIST_WOBBLE_MAX).append(PostureCheck.ANKLE_STEP_P90_MAX).append(PostureCheck.WRIST_STEP_P90_MAX)
          .append(PostureCheck.SAME_ANKLE_MAX).append(PostureCheck.REF_ANKLE_MAX).append(PostureCheck.REF_WRIST_MAX).append(PostureCheck.G_MIN).append(PostureCheck.G_MAX).append('\n');
        return sb.toString();
    }

    private static void ops(StringBuilder sb, List<LeadDraw.Op> ops) {
        for (LeadDraw.Op o : ops) {
            sb.append(o.kind).append(',').append(o.fill).append(',').append(o.dash).append(',').append(o.color).append(',').append(o.edge).append(',').append(o.text).append(',').append(o.weight).append(',').append(o.align);
            sb.append(String.format(java.util.Locale.US, ",%.3f,%.3f,%.3f,%.3f,%.3f,%.3f,%.3f,%.3f", o.x, o.y, o.w, o.h, o.r, o.stroke, o.edgeW, o.size));
            if (o.pts != null) for (float f : o.pts) sb.append(String.format(java.util.Locale.US, ",%.3f", f));
            sb.append('\n');
        }
    }

    static String sha(String s) throws Exception {
        byte[] d = MessageDigest.getInstance("SHA-256").digest(s.getBytes("UTF-8"));
        StringBuilder h = new StringBuilder(); for (byte b : d) h.append(String.format("%02x", b & 255)); return h.toString();
    }

    /** Prints the snapshot's hash (used once on b135 to fix the constant in LbRunTest). */
    static void print() throws Exception { String a = all(); System.out.println(sha(a) + " " + a.length()); }
}
