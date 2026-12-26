package com.noop.mgecg;

// FILE VERSION 0.154.0 (24 Dec 2026): (PADS) the words for a clasp wired to a gel pad, and the Lewis lead.
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

// FILE VERSION 0.150.0 (22 Dec 2026): (X2) one QRS axis number on the card: the axis line and the headline show SixWave's frontal QRS axis (net area from the global QRS onset to its end, the literature's area method: agent MULTILEAD D1, within 0.8 degrees SD on 24 held L1 runs) through axisCard, the same number as the waves line; axisPqDeg only when the waves have no QRS axis. LEAD_JOIN keeps both (axis = axisPqDeg as before, qrs_axis_w = SixWave's).
// FILE VERSION 0.136.0 (12 Dec 2026, part L): the Bridge runs LBV1 .. LBV6 (TriGo): MENU gets "LB" (after L12; the sheet's Start asks the chest site, EcgPage.leadStart), menuTitle / menuWhy for "LB" and
//   each LBV<k>; hand() reads the Bridge roles' fingers as RIGHT / LEFT; touchOn / backOn name the finger (13 Dec placement: "RIGHT index fingertip" on A, "RIGHT thumb" on B, "RIGHT middle fingertip" on A at
//   V2, "LEFT index + middle fingertips" on C). Every older role, run and line reads as before.
// FILE VERSION 0.119.0 (6 Dec 2026): hands-only runs L9 to L12. MENU grouped by what a run needs (RunNeeds: hands only first, then wire + foil), with L9, L10, L11 and L12 (the chest pairs); menuTitle, menuWhy for them;
// the clasp words of the new roles: hand() "BOTH" (a RIGHT and a LEFT fingertip on one clasp, L9 C) and "SKIN" (the clasp rests on bare skin of a body part, L10 B / C, L11), touchOn / backOn / lostCue / fingersLine
// say them ("RIGHT and LEFT fingertips on C's clasp", "C's clasp on bare right calf skin"); leadName for the new leads (aVF, the floor, the chest against the right or left arm). Every older role and run reads as before.
// FILE VERSION 0.114.0 (5 Dec 2026): runs L7 (closure, no wires) and L8 (gain match, three straps on lead I). MENU, menuTitle, menuWhy for both; sameLines / sameHeadline / sameLog (the L8 card, from SixLead.Same).
// Review fix (0.114.0): the beat-to-beat line says "only N beats paired" when both packets carry single-beat R but too few beats pair; "sent by a version before 0.108.0" only when a packet has none.
// FILE VERSION 0.108.0 (2 Dec 2026): result lines of the beat check ("Beats seen by both straps 104  ·  only A 3  ·  only C 2", it replaces "Beats found in every strap" when the check ran), where the averaged beats
// come from, the rhythm of the beats every strap saw (rate, RMSSD, share of intervals more than 15 % from the median); resultLines(ps, r, corrected) labels the R and axis lines of a gain-corrected result;
// headline() (the main ratio and the axis, shown big); LEAD_JOIN gains fields at its end (both, only, some, avg_from, avg_beats, rhythm_hr, rmssd_ms, irreg_pct, gaps). cue() is not changed.
// FILE VERSION 0.107.0 (2 Dec 2026): straps() lists only the straps of the run (no "not used" rows); the fingertip words of a run (hand, touchOn, backOn, lostCue, fingersLine: "Fingertips on now: RIGHT on A's clasp,
// LEFT on C's clasp", the toe wire of A in L4 / L5 / L6 as "A: toe foil on"); Peer (the newest status another copy sent over LEAD_STATUS) and its lines before the start (preLine: "C ready ✓", "C connecting…",
// "C did not answer: ...") and during the run (peerLine: "C · lead III · contact ✓ · 61 beats", "C · NO CONTACT 3 s · LEFT fingertip back on C's clasp", "C · no news for 8 s"). Pure Java.
// FILE VERSION 0.104.0 (1 Dec 2026): NEW. The words of the lead-run screens: what each strap does in a run (for the run sheet) and the lines of the result card (from the packets and SixLead.Result).
// Pure Java (tested off the phone). Plain wording; nothing here is a diagnosis.
final class LeadText {
    private LeadText() { }

    /** The sentence of the 10 s check, "" when all is well. contactOk = the fingers are on; live = +1 / -1 / 0 (not known yet); expected = +1 / -1 / 0 (no expectation). */
    static String check(String letter, String role, boolean contactOk, int live, int expected) {
        String lead = leadName(role);
        if (!contactOk) return "Strap " + letter + ": no contact for " + lead + ": " + where(role);
        if (live == 0) return expected == 0 ? "" : "Strap " + letter + ": no steady beats yet for " + lead + ": keep still, check the contact";
        // was: if (expected != 0 && live != expected) return "Strap " + letter + ": R points the wrong way for " + lead + ": check which hand touches the clasp";      // 0.155.0 PADWORDS (was)
        if (expected != 0 && live != expected) return "Strap " + letter + ": R points the wrong way for " + lead + (LeadPads.pad(role).isEmpty() ? ": check which hand touches the clasp" : ": check its lead and pad");      // 0.155.0 PADWORDS
        return "";
    }

    /** "lead III", "minus lead III", "the chest lead": the lead a role text names. */
    static String leadName(String role) {
        String h = handLead(role); if (!h.isEmpty()) return h;      // 0.119.0: the leads of the new roles ("" for every older role)
        String l = SixLead.leadOf(role);
        if (l.isEmpty()) return "this lead";
        if (l.startsWith("V")) return "the chest lead";
        return l.startsWith("-") ? "minus lead " + l.substring(1) : "lead " + l;
    }

    /** 0.119.0: "lead aVF", "no lead (the floor)", "the chest lead" for the roles of L9, L10 and L12 that SixLead.leadOf does not know; "" for every other role. */
    static String handLead(String role) {
        if (role == null) return "";
        int k = role.indexOf(':'); String head = (k < 0 ? role : role.substring(0, k)).trim();
        if (head.equals("Lewis")) return "the Lewis lead";      // 0.154.0 PADS
        if (head.equals("aVF")) return "lead aVF";
        if (!LeadClip.placeOfRole(role).isEmpty()) return "the chest pad";      // 0.155.0 CHEST3
        if (head.equals("floor")) return "no lead (the floor)";
        if (head.endsWith(" minus RA") || (head.endsWith(" minus LA") && head.matches("V[1-6](, V[1-6])*( or V[1-6])? minus LA"))) return "the chest lead";
        return "";
    }

    /** The wearing part of a role text ("I: left wrist, right fingertip on the clasp" -> "left wrist, right fingertip on the clasp"). */
    static String where(String role) { int k = role == null ? -1 : role.indexOf(": "); return k < 0 ? (role == null ? "" : role) : role.substring(k + 2); }

    /** True when the copy with this role records a lead in the run (its role is neither empty nor "not used"). */
    static boolean used(String role) { return role != null && !role.isEmpty() && !"not used".equals(role); }

    /** The cue line of a running lead run. */
    static String cue(String run, String letter, String role, long leftMs, String problem) {
        long s = Math.max(0L, (leftMs + 999L) / 1000L);
        if (!used(role)) return String.format(Locale.UK, "%s  \u00b7  strap %s is not used in this run  \u00b7  stops by itself in %d:%02d", TriGo.base(run), letter, s / 60, s % 60);
        String base = String.format(Locale.UK, "%s  ·  strap %s records %s  ·  stops by itself in %d:%02d", TriGo.base(run), letter, leadName(role), s / 60, s % 60);
        return problem == null || problem.isEmpty() ? base : problem;
    }

    /** The runs of the main-screen sheet, in its order. "12" stands for the chest runs (the 12-lead screen). */
    static final String[] MENU = { "L1", "L7", "L8", "L3", "LS", "L9", "L10", "L11", "L12", "LB", "L5", "12" };      // 0.136.0: LB (the Bridge, lying down) after L12      // 0.114.0: L7, L8 after L5; 0.119.0: grouped by RunNeeds (hands only first, then the wired L5 and 12-lead), L9 to L12 added

    static String menuTitle(String code) {
        if (LeadPads.is(code)) return LeadPads.title(code);      // 0.154.0 PADS
        if ("LB".equals(code)) return "Bridge lying down: 3 straps + H10 (chest V1 to V6)";      // 0.136.0
        if (!TriGo.lbSite(code).isEmpty()) return "Bridge lying down, chest " + TriGo.lbSite(code) + " (3 straps + H10)";
        if ("L1".equals(code)) return "Six leads: wrist + ankle";
        if ("L5".equals(code)) return "Six leads + closure test (three straps)";
        if ("L3".equals(code)) return "Twin test: two straps on one lead";
        if ("LS".equals(code)) return "Swap test";
        if ("L7".equals(code)) return "Closure, no wires: three straps";      // 0.114.0
        if ("L8".equals(code)) return "Gain match: three straps on one lead";
        if ("12".equals(code)) return "Chest leads: the 12-lead session";
        if ("L9".equals(code)) return "Goldberger aVF, no wires: both hands on one clasp";      // 0.119.0
        if ("L10".equals(code)) return "Floor: leg to leg, no fingers";
        if ("L11".equals(code)) return "Hands-free lead I: forearms, no fingertips";
        if ("L12".equals(code)) return "Chest leads, no wire: two sites a run";
        return TriGo.runTitle(code);
    }

    static String menuWhy(String code) {
        if (LeadPads.is(code)) return LeadPads.why(code);      // 0.154.0 PADS
        if ("LB".equals(code) || !TriGo.lbSite(code).isEmpty()) return LB_WHY;      // 0.136.0
        if ("L1".equals(code)) return "Two straps measure leads I and III; II, aVR, aVL and aVF are worked out from them.";
        if ("L5".equals(code)) return "Three straps measure I, II and III together, so I + III can be set against II and the straps against each other.";
        if ("L3".equals(code)) return "Both straps measure lead I at once (one of them upside down): shows how well two straps agree.";
        if ("LS".equals(code)) return "Run L1 again with strap B on the ankle in place of C: shows what belongs to the strap and what to the place.";
        if ("12".equals(code)) return "Seven runs with a chest strap at V1 to V6, with cuff readings before and after.";
        if ("L7".equals(code)) return "Three straps, no wires: leads I, II and III together, the closure test and the straps' gains.";      // 0.114.0
        if ("L8".equals(code)) return "Three straps on the same lead: strap B and C gains against A, beat by beat.";
        if ("L9".equals(code)) return "A RIGHT and a LEFT fingertip on strap C's clasp put it halfway between the arms: C records aVF itself, set against I / 2 + III from A and B, with the right hand's share of the clasp.";      // 0.119.0
        if ("L10".equals(code)) return "Straps B and C read leg against leg, where almost no ECG is left: the noise of a strap with no hand. Against strap A it shows how much of a reading's noise is the hand and fingertip.";
        if ("L11".equals(code)) return "Arms folded on the table, each clasp resting on the other forearm: lead I with no fingertip pressing. Gains as L8, noise against your newest L8.";
        if ("L12".equals(code)) return "Two chest straps held by a fingertip each, strap A on lead I; with lead III from your newest L1 / L7 / L9 run of the day the Wilson chest leads follow. Three runs cover V1 to V6.";
        return "";
    }

    /** 0.136.0: why the Bridge runs (leadmatrix/recommendation.md, the decided 4-device combination). */
    static final String LB_WHY = "Lying on your back, no wires: strap A on the drawn-in left upper arm gives lead I, strap C taped on top of the left thigh lead III and strap B, taped at a chest site, the chest against the right arm, all on one heartbeat; each clasp sits on its pod, under a fingertip. The H10 (its module at the back, or off) gives the rhythm. "
            + "The phone shows the six limb leads from A and C; lbscore.py makes the Wilson chest lead. V3 with the limb leads on every beat is the best wire-free run; V1-V6 come with the wired layout.";      // 13 Dec

    /** One line per strap of a run: "Strap A  ·  lead I  ·  left wrist, right fingertip on the clasp". 0.107.0: only the straps the run uses (a strap that is not used gets no row). */
    static List<String> straps(String run) {
        List<String> out = new ArrayList<>();
        for (String l : new String[] { "A", "B", "C" }) {
            String r = TriGo.role(run, l);
            if (!used(r)) continue;
            out.add("Strap " + l + "  ·  " + leadName(r) + "  ·  " + where(r));
        }
        return out;
    }

    // ------------------------------------------------------------------ 0.107.0: fingertips, contact, the other copies' status
    /** What touches this strap's clasp in its role: "RIGHT", "LEFT" (a fingertip), "TOE" (the wire to the toe foil, A in L4 / L5 / L6), "" (not known). */
    static String hand(String role) {
        if (role == null) return "";
        if (!LeadPads.pad(role).isEmpty()) return "PAD";      // 0.154.0 PADS
        if (role.contains("right and left fingertips")) return "BOTH";      // 0.119.0: L9 C
        if (role.contains("clasp on bare ")) return "SKIN";                 // 0.119.0: L10 B / C, L11
        if (role.contains("right INDEX") || role.contains("right THUMB") || role.contains("right MIDDLE")) return "RIGHT";      // 0.136.0 (13 Dec placement): the Bridge roles of A and B
        if (role.contains("LEFT INDEX + MIDDLE")) return "LEFT";      // C
        if (role.contains("right fingertip")) return "RIGHT";
        if (role.contains("left fingertip")) return "LEFT";
        if (role.contains("toe")) return "TOE";
        return "";
    }
    /** "RIGHT fingertip on C's clasp", "toe foil on, its wire on A's clasp". */
    static String touchOn(String role, String letter) {
        String h = hand(role);
        if ("PAD".equals(h)) return letter + "'s lead on the pad on " + LeadPads.pad(role);      // 0.154.0 PADS
        if ("BOTH".equals(h)) return "RIGHT and LEFT fingertips on " + letter + "'s clasp";      // 0.119.0
        if ("SKIN".equals(h)) return letter + "'s clasp on bare " + skinPart(role) + " skin";
        if ("TOE".equals(h)) return "toe foil on, its wire on " + letter + "'s clasp";
        String bf = bridgeFinger(role); if (!bf.isEmpty()) return bf + " on " + letter + "'s clasp";      // 0.136.0 (13 Dec placement)
        return (h.isEmpty() ? "fingertip" : h + " fingertip") + " on " + letter + "'s clasp";
    }
    /** "LEFT fingertip back on C's clasp", "toe foil back on, its wire on A's clasp". */
    static String backOn(String role, String letter) {
        String h = hand(role);
        if ("PAD".equals(h)) return "check " + letter + "'s lead, foil and pad (" + LeadPads.pad(role) + ")";      // 0.154.0 PADS
        if ("BOTH".equals(h)) return "RIGHT and LEFT fingertips back on " + letter + "'s clasp";      // 0.119.0
        if ("SKIN".equals(h)) return letter + "'s clasp back on bare " + skinPart(role) + " skin";
        if ("TOE".equals(h)) return "toe foil back on, its wire on " + letter + "'s clasp";
        String bf = bridgeFinger(role); if (!bf.isEmpty()) return bf + " back on " + letter + "'s clasp";      // 0.136.0 (13 Dec placement)
        return (h.isEmpty() ? "fingertip" : h + " fingertip") + " back on " + letter + "'s clasp";
    }
    /** 0.136.0 (13 Dec placement): the finger of a Bridge role ("RIGHT thumb", "RIGHT index fingertip", "RIGHT middle fingertip", "LEFT index + middle fingertips"); "" for every other role. */
    static String bridgeFinger(String role) {
        if (role == null) return "";
        if (role.contains("right THUMB")) return "RIGHT thumb";
        if (role.contains("right INDEX")) return "RIGHT index fingertip";
        if (role.contains("right MIDDLE")) return "RIGHT middle fingertip";
        if (role.contains("LEFT INDEX + MIDDLE")) return "LEFT index + middle fingertips";
        return "";
    }
    /** The cue of this copy when its own contact is lost: "Contact lost on A: RIGHT fingertip back on A's clasp". */
    /** 0.119.0: the body part a clasp rests on ("clasp on bare left shin skin" -> "left shin"); "" when the role names none. */
    static String skinPart(String role) {
        if (role == null) return "";
        int k = role.indexOf("clasp on bare "); if (k < 0) return "";
        String r = role.substring(k + 14); int e = r.indexOf(" skin"); return (e < 0 ? r : r.substring(0, e)).trim();
    }
    static String lostCue(String letter, String role) { return "Contact lost on " + letter + ": " + backOn(role, letter); }
    /** The line of the last 10 s before a shared start: "Fingertips on now: RIGHT on A's clasp, LEFT on C's clasp" (+ "  ·  A: toe foil on" for the toe wire); "" when the run has no fingertip words. */
    static String fingersLine(String run, String letters) {
        if (run == null || run.isEmpty() || letters == null) return "";
        StringBuilder f = new StringBuilder(), toe = new StringBuilder();
        for (int i = 0; i < letters.length(); i++) {
            String l = String.valueOf(letters.charAt(i)), ro = TriGo.role(run, l), h = hand(ro);
            if ("PAD".equals(h)) { toe.append(toe.length() > 0 ? ", " : "").append(l).append(": lead on its pad"); continue; }      // 0.154.0 PADS
            if ("TOE".equals(h)) toe.append(toe.length() > 0 ? ", " : "").append(l).append(": toe foil on");
            else if ("SKIN".equals(h)) toe.append(toe.length() > 0 ? ", " : "").append(l).append(": clasp on bare ").append(skinPart(ro));      // 0.119.0
            else if ("BOTH".equals(h)) f.append(f.length() > 0 ? ", " : "").append("RIGHT + LEFT on ").append(l).append("'s clasp");
            else if (!h.isEmpty()) f.append(f.length() > 0 ? ", " : "").append(h).append(" on ").append(l).append("'s clasp");
        }
        if (f.length() == 0 && toe.length() == 0) return "";
        if (f.length() == 0) return "Now: " + toe;
        return "Fingertips on now: " + f + (toe.length() > 0 ? "  ·  " + toe : "");
    }

    /** The newest status another copy sent (LeadLink, action LEAD_STATUS). Plain fields; rxMs = when it arrived here, firstRxMs = when the first status of this shared start arrived from that copy. */
    static final class Peer {
        String letter = "", run = "", state = ""; long triAt, tMs, rxMs, firstRxMs; int contact, openS, clean, elS, packet = -1;
    }
    static final String[] STATES = { "armed", "ready", "recording", "contact_lost", "done", "dropped" };
    static boolean isState(String s) { for (String k : STATES) if (k.equals(s)) return true; return false; }
    /** A status older than this during a run is stale (the copies send one every 2 s). */
    static final long STALE_MS = 6000L;

    /** The line of another copy in the countdown pill (home copy). late = it has not answered by TriGo.answerDeadline. */
    static String preLine(String letter, Peer p, boolean late) {
        if (p != null && "dropped".equals(p.state)) return letter + " dropped the start: open " + TriGo.appName(letter) + ", then cancel and start again";
        if (p != null && ("ready".equals(p.state) || "recording".equals(p.state) || "contact_lost".equals(p.state))) return letter + " ready ✓";
        if (p != null) return letter + " connecting…";
        return late ? letter + " did not answer: open " + TriGo.appName(letter) + ", then cancel and start again" : letter + " connecting…";
    }

    /** The line of another copy while the run records (home copy): its lead, contact and clean beats, a lost contact with what to do, or how long it has been silent. elMs = time since the shared start. */
    static String peerLine(String letter, String role, Peer p, long now, long elMs) {
        if (p == null) return elMs < STALE_MS ? letter + " · starting…" : letter + " · no news for " + Math.max(0L, elMs / 1000L) + " s";
        if ("done".equals(p.state)) return p.packet == 0 ? letter + " · stopped, no packet from it" : letter + " · done ✓ packet sent";
        if ("dropped".equals(p.state)) return letter + " · did not start: open " + TriGo.appName(letter);
        if ("armed".equals(p.state) || "ready".equals(p.state)) return elMs < 8000L ? letter + " · starting…" : letter + " · has not started yet (no news for " + Math.max(0L, (now - p.rxMs) / 1000L) + " s)";
        long age = now - p.rxMs;
        if (age > STALE_MS) return letter + " · no news for " + age / 1000L + " s";
        if ("contact_lost".equals(p.state)) return letter + " · NO CONTACT " + Math.max(2, p.openS) + " s · " + backOn(role, letter);
        if (p.contact == 1) return letter + " · " + leadName(role) + " · contact ✓ · " + p.clean + " beats";
        return letter + " · " + leadName(role) + " · no contact yet · " + touchOn(role, letter);
    }
    /** True when this status says the copy has no contact now: lost for 2 s or more, or none yet 3 s into the run (and the status is not stale). */
    static boolean peerLost(Peer p, long now) {
        if (p == null || now - p.rxMs > STALE_MS) return false;
        return ("contact_lost".equals(p.state) && p.openS >= 2) || ("recording".equals(p.state) && p.contact == 0 && p.openS >= 2 && p.elS >= 3);
    }

    static String lengthLine(int stopS) { return "All copies start together 30 s after the tap and stop by themselves once each has recorded " + TriGo.lenText(stopS) + " with contact (at most 4 minutes)."; }      // 0.108.0 merge: contact-timed runs (LeadRun.CONTACT_TIMED)

    private static String uv(double v) { return Double.isNaN(v) ? "-" : String.format(Locale.UK, "%+.0f uV", v); }

    /** "Strap B reads 3 % larger than A" from a gain ratio (b against a); "" when the ratio is not usable. */
    static String gainLine(String b, String a, double ratio) {
        if (Double.isNaN(ratio) || Double.isInfinite(ratio) || ratio <= 0.2 || ratio >= 5.0 || a == null || b == null || a.isEmpty() || b.isEmpty()) return "";
        double pct = (ratio - 1.0) * 100.0;
        if (Math.abs(pct) < 0.5) return "Strap " + b + " reads the same size as " + a;
        return String.format(Locale.UK, "Strap %s reads %.0f %% %s than %s", b, Math.abs(pct), pct > 0 ? "larger" : "smaller", a);
    }

    /** One line per packet: what the strap recorded. */
    static String packetLine(LeadPacket p) {
        return String.format(Locale.UK, "Strap %s  ·  %s  ·  %d clean beats  ·  %.0f a minute  ·  noise %.0f uV  ·  contact %.0f %%  ·  R points %s",
                p.letter, leadName(p.role), p.cleanBeats, p.hr, p.noiseUv, 100.0 * p.leadOnShare, p.rSign > 0 ? "up" : p.rSign < 0 ? "down" : "neither way");
    }

    private static String letterOf(LeadPacket[] ps, String[] lead, String want) {
        if (lead == null) return "";
        for (int i = 0; i < ps.length && i < lead.length; i++) if (ps[i] != null && want.equals(lead[i])) return ps[i].letter;
        return "";
    }

    // was: /** 0.104.0: the frontal axis shown to the user: SixLead.Result.axisPqDeg (baseline just before the QRS, -80..-60 ms); axisDeg (baseline -150..-100 ms, on this user's P wave) only when the first is missing. */      // 0.150.0 X2 (was)
    /** 0.104.0: the frontal axis of the LEAD_JOIN log (shown on the card until 0.150.0; the card now shows axisCard): SixLead.Result.axisPqDeg (baseline just before the QRS, -80..-60 ms); axisDeg (baseline -150..-100 ms, on this user's P wave) only when the first is missing. */      // 0.150.0 X2
    static double axisShown(SixLead.Result r) { return r == null ? Double.NaN : !Double.isNaN(r.axisPqDeg) ? r.axisPqDeg : r.axisDeg; }
    /** 0.150.0 X2: the QRS axis the card, the headline and the run history show: SixWave's (r.waves.qrsAxisDeg, the waves line's QRS number), else axisShown (the log's axis). */      // 0.150.0 X2
    static double axisCard(SixLead.Result r) { return r != null && r.waves != null && !Double.isNaN(r.waves.qrsAxisDeg) ? r.waves.qrsAxisDeg : axisShown(r); }      // 0.150.0 X2

    /** 0.104.0: true when the six limb leads come from only TWO limb packets (no closure: the third limb lead is worked out, the timing between the two measured leads is an assumption). */
    static boolean twoStrap(SixLead.Result r) { return r != null && r.leads != null && r.leads.containsKey("II") && !r.closure; }

    /** 0.104.0: the plain-words sentence of a two-strap result ("" for a three-strap closure result): which leads are approximate and why, and which run measures lead II directly. */
    static String twoStrapNote(SixLead.Result r) {
        if (!twoStrap(r)) return "";
        String d = "II";
        if (r.kind != null) for (String l : new String[] { "I", "II", "III" }) if ("derived".equals(r.kind.get(l))) d = l;
        return "Two straps only: lead " + d + ", aVR, aVL, aVF and the axis are approximate, because the two straps' clocks cannot fix the timing between leads. "
                + ("II".equals(d) ? "The three-strap closure run (L5) measures lead II directly." : "The three-strap closure run (L5) measures leads I, II and III directly.");
    }

    /** The measured lines of the result card (after the per-strap lines): R of I / II / III, axis, matched beats, clock offsets, closure and gains, twin figures. Empty when nothing was joined. */
    static List<String> resultLines(LeadPacket[] ps, SixLead.Result r) { return resultLines(ps, r, false); }

    /** 0.108.0: the same; corrected = r is the gain-corrected join (its R and axis lines say so). The beat check's lines replace "Beats found in every strap" when the check ran. */
    static List<String> resultLines(LeadPacket[] ps, SixLead.Result r, boolean corrected) {
        List<String> out = new ArrayList<>();
        if (ps == null || r == null || ps.length < 2) return out;
        boolean six = r.leads != null && r.leads.containsKey("II");
        String gc = corrected ? ", gain-corrected" : "";
        if (six) {
            out.add("R wave" + gc + "  ·  I " + uv(r.rI) + "  ·  II " + uv(r.rII) + "  ·  III " + uv(r.rIII));
            // was: double ax = axisShown(r);      // 0.104.0: the axis with the baseline just before the QRS (axisPqDeg); axisDeg's baseline window sits on the P wave and goes to the log only      // 0.150.0 X2 (was)
            double ax = axisCard(r);      // 0.150.0 X2: SixWave's QRS axis, the same number as the waves line (axisPqDeg only when the waves have none)
            // was: if (!Double.isNaN(ax)) out.add(String.format(Locale.UK, twoStrap(r) ? "Axis in the frontal plane" + gc + "  ·  about %.0f degrees (approximate)" : "Axis in the frontal plane" + gc + "  ·  %.0f degrees", ax));      // 0.150.0 X2 (was)
            if (!Double.isNaN(ax)) out.add(String.format(Locale.UK, twoStrap(r) ? "Axis in the frontal plane" + gc + "  ·  about %d degrees (approximate)" : "Axis in the frontal plane" + gc + "  ·  %d degrees", Math.round(ax)));      // 0.150.0 X2: rounded as the waves line rounds it (Math.round: no '-0', no half-up split)
            String two = twoStrapNote(r); if (!two.isEmpty()) out.add(two);
        } else if (!Double.isNaN(r.rI)) out.add("R wave" + gc + "  ·  I " + uv(r.rI));
        if (r.anchor >= 0 && r.anchor < ps.length && ps[r.anchor] != null) {
            String bl = beatLine(ps, r);      // 0.108.0
            if (bl.isEmpty()) out.add("Beats found in every strap  ·  " + r.matchedBeats);
            else { out.add(bl); String rl = rhythmLine(ps, r); if (!rl.isEmpty()) out.add(rl); }
            String al = avgLine(ps, r); if (!al.isEmpty()) out.add(al);
            String an = ps[r.anchor].letter;
            for (int k = 0; k < ps.length; k++) {
                if (k == r.anchor || ps[k] == null || r.offsetMs == null || k >= r.offsetMs.length || Double.isNaN(r.offsetMs[k])) continue;
                String sd = r.matchSdMs != null && k < r.matchSdMs.length && !Double.isNaN(r.matchSdMs[k]) ? String.format(Locale.UK, ", beat to beat within %.1f ms", r.matchSdMs[k]) : "";
                out.add(String.format(Locale.UK, "Clock of strap %s against %s  ·  %+.1f ms%s (the straps' clocks differ; this also holds the time between the two leads' peaks)", ps[k].letter, an, r.offsetMs[k], sd));
            }
        }
        if (r.closure) {
            out.add(String.format(Locale.UK, "Closure, I + III against II  ·  %.0f uV left over, %.0f %% of II", r.closureRmsUv, r.closureRelPct));
            String a = letterOf(ps, r.packetLead, "I"), b = letterOf(ps, r.packetLead, "II"), c = letterOf(ps, r.packetLead, "III");
            String g = gainLine(b, a, r.gainII_I); if (!g.isEmpty()) out.add(g);
            g = gainLine(c, a, r.gainIII_I); if (!g.isEmpty()) out.add(g);
        }
        if (r.twin) {
            String a = r.anchor >= 0 && r.anchor < ps.length && ps[r.anchor] != null ? ps[r.anchor].letter : "", b = "";
            for (int k = 0; k < ps.length; k++) if (k != r.anchor && ps[k] != null && r.packetLead != null && k < r.packetLead.length && "I".equals(r.packetLead[k])) b = ps[k].letter;
            if (!Double.isNaN(r.twinCorr)) out.add(String.format(Locale.UK, "Twin  ·  the two beats match %.3f (1 = the same shape)  ·  %.0f uV apart", r.twinCorr, r.twinRmsUv));
            String g = gainLine(b, a, r.twinGain); if (!g.isEmpty()) out.add(g);
        }
        out.addAll(SixWave.lines(ps, r));      // 0.119.0: the waves across the leads (axes, QRS-T angle, global QT, P / PR, signal to noise)
        return out;
    }

    // ------------------------------------------------------------------ 0.108.0: the beat check, the rhythm, the headline
    /** The packets taken into the join (their letters in packet order). */
    private static List<String> joinedLetters(LeadPacket[] ps, SixLead.Result r) {
        List<String> l = new ArrayList<>();
        if (ps == null || r == null || r.packetLead == null) return l;
        for (int k = 0; k < ps.length && k < r.packetLead.length; k++) if (ps[k] != null && !r.packetLead[k].isEmpty()) l.add(ps[k].letter);
        return l;
    }

    private static String every(int n) { return n == 2 ? "both straps" : n == 3 ? "all three straps" : "every strap"; }

    /** "Beats seen by both straps 104  ·  only A 3  ·  only C 2"; three straps: "Beats seen by all three straps 98  ·  by two 4  ·  only A 1  ·  only B 0  ·  only C 2". "" when the check did not run. */
    static String beatLine(LeadPacket[] ps, SixLead.Result r) {
        if (r == null || !r.beatCheck || r.seenOnly == null) return "";
        List<String> l = joinedLetters(ps, r);
        StringBuilder sb = new StringBuilder("Beats seen by " + every(l.size()) + " " + r.seenAll);
        if (l.size() > 2) sb.append("  ·  by two ").append(r.seenSome);
        for (int k = 0; k < ps.length && k < r.seenOnly.length && k < r.packetLead.length; k++) if (ps[k] != null && !r.packetLead[k].isEmpty()) sb.append("  ·  only ").append(ps[k].letter).append(' ').append(r.seenOnly[k]);
        return sb.toString();
    }

    /** "Rhythm of the beats seen by both straps  ·  64 a minute  ·  RMSSD 38 ms  ·  3 % of 101 intervals more than 15 % from the median  ·  2 gaps left out"; "" without at least two intervals. */
    static String rhythmLine(LeadPacket[] ps, SixLead.Result r) {
        if (r == null || !r.beatCheck || r.rhythmIntervals < 2 || Double.isNaN(r.rhythmHr)) return "";
        StringBuilder sb = new StringBuilder(String.format(Locale.UK, "Rhythm of the beats seen by %s  ·  %.0f a minute", every(joinedLetters(ps, r).size()), r.rhythmHr));
        if (!Double.isNaN(r.rhythmRmssdMs)) sb.append(String.format(Locale.UK, "  ·  RMSSD %.0f ms", r.rhythmRmssdMs));
        sb.append(String.format(Locale.UK, "  ·  %.0f %% of %d intervals more than %.0f %% from the median", r.rhythmIrregPct, r.rhythmIntervals, 100.0 * SixLead.IRREG));
        if (r.rhythmGaps > 0) sb.append("  ·  ").append(r.rhythmGaps).append(r.rhythmGaps == 1 ? " gap" : " gaps").append(" left out (a beat no strap kept)");
        return sb.toString();
    }

    /** Where the averaged beats come from: "Averaged beats: the 104 beats seen by both straps" or "Averaged beats: each strap's own clean beats (why)". */
    static String avgLine(LeadPacket[] ps, SixLead.Result r) {
        if (r == null || !r.beatCheck) return "";
        if ("confirmed".equals(r.avgFrom)) return "Averaged beats: only the beats seen by " + every(joinedLetters(ps, r).size()) + " (" + r.avgBeats + " in each)";
        return "Averaged beats: each strap's own clean beats" + (r.avgWhy == null || r.avgWhy.isEmpty() ? "" : " (" + r.avgWhy + ")");
    }

    /** The big line of the card: the main ratio and the axis ("|III|/|I| 0.66  ·  axis about -10°"); "" when there is neither. */
    static String headline(SixLead.Result r) {
        if (r == null) return "";
        String ra = LeadHistory.ratioText(r);
        // was: double ax = r.leads != null && r.leads.containsKey("II") ? axisShown(r) : Double.NaN;      // 0.150.0 X2 (was)
        double ax = r.leads != null && r.leads.containsKey("II") ? axisCard(r) : Double.NaN;      // 0.150.0 X2
        String axs = Double.isNaN(ax) ? "" : String.format(Locale.UK, twoStrap(r) ? "axis about %d°" : "axis %d°", Math.round(ax));      // %d of the rounded value: no "-0"
        return ra.isEmpty() ? axs : axs.isEmpty() ? ra : ra + "  ·  " + axs;
    }

    /** The scale bar of the panels for a plotted range in uV: the largest of 10, 20, 50 ... 5000 that is at most half the range. */
    static float barUv(float range) { float[] c = { 5000, 2000, 1000, 500, 200, 100, 50, 20, 10 }; for (float v : c) if (v <= range / 2f) return v; return 10; }

    /** The LEAD_JOIN log line. 0.104.0: axis = the shown axis (axisPqDeg, baseline just before the QRS); axis_p_base = axisDeg (baseline on the P wave), kept as a second number. */
    static String joinLog(String key, int packets, SixLead.Result r) {
        return String.format(Locale.US, "LEAD_JOIN ok=%d key=%s packets=%d matched=%d axis=%.1f axis_p_base=%.1f two_strap=%d rI=%.0f rII=%.0f rIII=%.0f closure=%d closure_rel_pct=%.1f gain_II_I=%.3f gain_III_I=%.3f twin=%d problems=%d",
                r.ok ? 1 : 0, key, packets, r.matchedBeats, axisShown(r), r.axisDeg, twoStrap(r) ? 1 : 0, r.rI, r.rII, r.rIII, r.closure ? 1 : 0, r.closureRelPct, r.gainII_I, r.gainIII_I, r.twin ? 1 : 0, r.problems == null ? 0 : r.problems.size())
                + joinTail(null, r);
    }

    /** 0.108.0: the same line with the per-strap counts named by letter (only=A3,C2). */
    static String joinLog(String key, LeadPacket[] ps, SixLead.Result r) {
        String l = joinLog(key, ps == null ? 0 : ps.length, r);
        return l.substring(0, l.length() - joinTail(null, r).length()) + joinTail(ps, r);
    }

    /** 0.108.0: the fields added at the end of LEAD_JOIN: both (seen by every strap; -1 = no check), only (per strap, "A3,C2"), some (three straps: seen by more than one, not all), avg_from (confirmed / all),
     *  avg_beats, rhythm_hr, rmssd_ms, irreg_pct, gaps, gain_cond. */
    static String joinTail(LeadPacket[] ps, SixLead.Result r) {
        StringBuilder only = new StringBuilder();
        if (r.beatCheck && r.seenOnly != null && r.packetLead != null)
            for (int k = 0; k < r.seenOnly.length && k < r.packetLead.length; k++) if (!r.packetLead[k].isEmpty())
                only.append(only.length() == 0 ? "" : ",").append(ps != null && k < ps.length && ps[k] != null ? ps[k].letter : String.valueOf(k)).append(r.seenOnly[k]);
        return String.format(Locale.US, " both=%d only=%s some=%d avg_from=%s avg_beats=%d rhythm_hr=%.1f rmssd_ms=%.1f irreg_pct=%.1f gaps=%d gain_cond=%.4f",
                r.beatCheck ? r.seenAll : -1, only.length() == 0 ? "-" : only, r.beatCheck ? r.seenSome : -1, r.avgFrom, r.avgBeats, r.rhythmHr, r.rhythmRmssdMs, r.rhythmIrregPct, r.rhythmGaps, r.gainCond)
                + SixWave.logTail(r);      // 0.119.0
    }

    // ------------------------------------------------------------------ 0.114.0: the gain match card (run L8, SixLead.sameLead)
    private static String ratio3(double v) { return Double.isNaN(v) || Double.isInfinite(v) ? "-" : String.format(Locale.UK, "%.3f", v); }

    /** "B/A 1.000  ·  C/A 0.970" (least squares over the QRS); "" when there is no ratio. */
    static String sameHeadline(SixLead.Same s) {
        if (s == null || s.letters == null) return "";
        StringBuilder sb = new StringBuilder();
        for (int k = 0; k < s.letters.length; k++) if (k != s.anchor && s.letters[k] != null && !Double.isNaN(s.gainLs[k])) sb.append(sb.length() == 0 ? "" : "  ·  ").append(s.letters[k]).append('/').append(s.letters[s.anchor]).append(' ').append(ratio3(s.gainLs[k]));
        return sb.toString();
    }

    /** The lines of the gain match card: R per strap (sign-corrected; tag = ScaleSetting.tag(), appended to every microvolt line), the ratios against the anchor strap, their spread over beats, the agreement. */
    static List<String> sameLines(LeadPacket[] ps, SixLead.Same s, String tag) {
        List<String> out = new ArrayList<>();
        if (ps == null || s == null || s.anchor < 0) return out;
        String t = tag == null ? "" : tag, an = s.letters[s.anchor];
        for (int k = 0; k < s.letters.length; k++) if (s.letters[k] != null && !Double.isNaN(s.rUv[k]))
            out.add(String.format(Locale.UK, "Strap %s  ·  %s  ·  R %+.0f uV (sign-corrected, averaged beat)%s", s.letters[k], leadName(ps[k].role), s.rUv[k], t));
        for (int k = 0; k < s.letters.length; k++) {
            if (k == s.anchor || s.letters[k] == null || Double.isNaN(s.gainLs[k])) continue;
            StringBuilder sb = new StringBuilder(String.format(Locale.UK, "%s/%s  ·  %s least squares over the QRS  ·  %s ratio of R  ·  shape match %.3f", s.letters[k], an, ratio3(s.gainLs[k]), ratio3(s.gainR[k]), s.corr[k]));
            if (s.beatN[k] >= SixLead.MIN_BEATS) sb.append(String.format(Locale.UK, "  ·  beat to beat %s to %s (middle half of %d beats, single-beat R)", ratio3(s.beatLo[k]), ratio3(s.beatHi[k]), s.beatN[k]));
            else if (ps[k].rAmpUv == null || ps[s.anchor].rAmpUv == null) sb.append("  ·  beat to beat: not in the packets (sent by a version before 0.108.0)");
            else sb.append(String.format(Locale.UK, "  ·  beat to beat: only %d beats paired (%d needed)", s.beatN[k], SixLead.MIN_BEATS));      // review fix: a version-2 packet with too few paired beats is not an old packet
            out.add(sb.toString());
        }
        if (!Double.isNaN(s.maxDiffPct)) {
            String who = s.letters.length > 0 && s.diffA >= 0 && s.diffB >= 0 ? " (" + s.letters[s.diffA] + " against " + s.letters[s.diffB] + ")" : "";
            int n = 0; for (String l : s.letters) if (l != null) n++;
            out.add(String.format(Locale.UK, s.maxDiffPct <= SixLead.AGREE_PCT ? "The %s straps agree within 2 %%: largest difference %.1f %%%s." : "The %s straps do NOT agree within 2 %%: largest difference %.1f %%%s.", n == 2 ? "two" : n == 3 ? "three" : "", s.maxDiffPct, who).replace("The  straps", "The straps"));
        }
        if (s.r != null && s.r.anchor >= 0) {
            String bl = beatLine(ps, s.r); if (!bl.isEmpty()) { out.add(bl); String rl = rhythmLine(ps, s.r); if (!rl.isEmpty()) out.add(rl); }
            String al = avgLine(ps, s.r); if (!al.isEmpty()) out.add(al);
        }
        return out;
    }

    /** The LEAD_GAINMATCH log line. */
    static String sameLog(String key, SixLead.Same s) {
        StringBuilder sb = new StringBuilder("LEAD_GAINMATCH ok=" + (s != null && s.ok ? 1 : 0) + " key=" + key);
        if (s == null || s.anchor < 0) return sb.toString();
        sb.append(" anchor=").append(s.letters[s.anchor]);
        for (int k = 0; k < s.letters.length; k++) if (k != s.anchor && s.letters[k] != null)
            sb.append(String.format(Locale.US, " g%s_ls=%.4f g%s_r=%.4f corr%s=%.4f beats%s=%d lo%s=%.4f hi%s=%.4f", s.letters[k], s.gainLs[k], s.letters[k], s.gainR[k], s.letters[k], s.corr[k], s.letters[k], s.beatN[k], s.letters[k], s.beatLo[k], s.letters[k], s.beatHi[k]));
        sb.append(String.format(Locale.US, " max_diff_pct=%.2f agree2=%d problems=%d", s.maxDiffPct, !Double.isNaN(s.maxDiffPct) && s.maxDiffPct <= SixLead.AGREE_PCT ? 1 : 0, s.problems.size()));
        return sb.toString();
    }
}
