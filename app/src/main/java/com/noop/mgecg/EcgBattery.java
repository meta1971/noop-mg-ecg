package com.noop.mgecg;
// FILE VERSION 0.146.0 (18 Dec 2026): (BATTERY) NEW, pure Java (no Android). The ECG research battery's seven sessions as data (ecgapp 18 Dec): ordered steps, design ids, setup and
//   cue texts, straps, play needs; each back-to-back session 25 minutes or less (readings + the 30 s gaps). Session 1 rig, one strap; 2 self-adjusting bisections (N window, result 6,
//   detector threshold, refractory, HRV filter, AF rule); 3 timed finger lifts; 4 body + H10; 5 two / three straps; 6 resistor kit; 7 time-of-day readings. Nothing runs here.
// FILE VERSION 0.147.0 (19 Dec 2026): (L2) session 8: the twelve ECGLAB / ECGH10B designs (EcgDesigns.l2()), one per reading on the rig. Sessions 1-7 unchanged.

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

final class EcgBattery {
    private EcgBattery() {}

    /** Reading clock second at which this phone starts the audio (so o ~ O_NOM when the stream starts with the reading). */
    static final double AUDIO_AT_S = 2.0;
    /** Seconds of reading after the audio ends, the gap from one reading's stop to the next start (the 118 / 119 come 4-14 s after the stop), the longest wait for them. */
    static final double TAIL_S = 3.0, GAP_S = 30.0, EVENTS_WAIT_S = 20.0;
    static final int MAX_MIN = 25;
    /** Design id of a self-adjusting step: the runner asks the hypothesis bank for the item and the parameter. */
    static final String BISECT = "BISECT";

    static final class Cue { final double atS; final String text; Cue(double at, String t) { atS = at; text = t; } }

    static final class Step {
        int session, index; String designId = "", title = "", instructions = ""; final List<Cue> cues = new ArrayList<>();
        int straps = 1; double playS = Double.NaN;      // seconds of the design played (NaN = the design's own)
        double readS = Double.NaN;                      // cue-only steps: the reading length
        int atHour = -1, day = 0;                       // session 7: due hour and day
        boolean audio = true, thisPhoneOnly;
        String key() { return session + "." + index; }
    }

    static final class Session {
        int number; String title = "", setup = "", closes = ""; boolean backToBack = true; final List<Step> steps = new ArrayList<>();
    }

    private static List<Session> ALL;

    static synchronized List<Session> sessions() {
        if (ALL != null) return ALL;
        List<Session> l = new ArrayList<>();
        String rig = "Rig wiring (as the rhythm replay): strap snug on the LEFT wrist, cable tip clipped to one clasp contact, sleeve on the foil on the LEFT index fingertip. Hands off and still during each reading.";
        Session s1 = sess(1, "Rig, one strap: 15 fixed designs", rig + " The app plays each design itself (or you play the saved file on the rig phone when the cue says), then waits about 30 s and starts the next.",
            "narrows N grid / window, D119, detector, resets, AF rule, live HR (about 8 items)");
        String[][] d1 = { { "Q1_rr859", "46" }, { "Q2_rr845", "46" }, { "S1_step20p7", "46" }, { "S2_step17p5", "46" }, { "L1_short", "50" }, { "L2_long", "50" }, { "L3_EL", "50" }, { "L4_LE", "50" },
                          { "H1_sec_narrow", "" }, { "A1_ampsteps", "" }, { "P1_pauses", "" }, { "F1_cv20_sd1hi", "46" }, { "F2_cv20_iid", "46" }, { "F3_cv20_sd2hi", "46" }, { "T1_hrsteps", "" } };
        for (String[] d : d1) play(s1, d[0], d[1], null);
        l.add(s1);
        Session s2 = sess(2, "Rig, self-adjusting: 16 readings", rig + " This phone must play (USB-C or wired audio out): every reading's design is chosen from what the earlier readings left open.",
            "N rule / window, result 6, detector threshold, refractory, HRV filter, AF rule (bisection)");
        play(s2, "H2_sec_broad", "", null); play(s2, "F4_cvladder", "46", null);
        for (int i = 0; i < 14; i++) { Step st = step(s2, BISECT, "Bisection " + (i + 1), "The design is picked when the reading starts (the item with the most to gain)."); st.playS = 46; st.thisPhoneOnly = true; }
        l.add(s2);
        Session s3 = sess(3, "Rig + timed finger lifts: 14 readings", rig + " Some readings ask you to LIFT the fingertip off the foil and TOUCH again on the cue: do it at once, the strap's own contact bit is the record.",
            "lead-off timing, resets, mask bits 0-2, the 119 quality window shift");
        for (double lift : new double[] { 0.2, 0.5, 1, 2, 4 }) {
            double at = AUDIO_AT_S + EcgDesigns.LEAD_S + 12;
            play(s3, "R0_rr857", "50", String.format(Locale.US, "Lift %.1f s", lift)).cues.addAll(lift(at, lift));
        }
        for (double touch : new double[] { 2, 6, 12 }) {
            Step st = play(s3, "R0_rr857", "50", String.format(Locale.US, "Late touch %.0f s", touch));
            st.cues.add(new Cue(0, "Fingertip OFF the foil now; keep it off.")); st.cues.add(new Cue(touch, "TOUCH the foil now and keep still."));
            st.instructions = String.format(Locale.US, "Start with the fingertip OFF the foil. TOUCH it at %.0f s when the cue says (late lead-on: the start clock and the 119 quality window).", touch);
        }
        for (String z : new String[] { "Z1_snrp6", "Z2_snr0", "Z3_snrm6" }) play(s3, z, "50", null);
        for (String z : new String[] { "LA_amp015", "LA_amp010", "LA_amp007" }) play(s3, z, "50", null);
        l.add(s3);
        Session s4 = sess(4, "Body + H10: 7 readings", "No rig. The strap on the LEFT wrist as usual and the Polar H10 worn on the chest. One minute each, still, in the posture named.", "QRS axis (posture, breath)");
        String[][] p4 = { { "Lying on your back (supine)", "" }, { "Sitting upright", "" }, { "Standing", "" }, { "Lying on your LEFT side", "" }, { "Lying on your RIGHT side", "" },
                          { "Sitting, breath held IN for 15 s", "in" }, { "Sitting, breath held OUT for 15 s", "out" } };
        for (String[] p : p4) { Step st = cueOnly(s4, p[0], 60, 1); st.instructions = p[0] + ". Strap on the LEFT wrist, H10 on. Keep still for the whole minute.";
            if (!p[1].isEmpty()) { st.cues.add(new Cue(20, "Breathe " + p[1].toUpperCase(Locale.UK) + " fully and HOLD.")); st.cues.add(new Cue(35, "Breathe normally.")); } }
        l.add(s4);
        Session s5 = sess(5, "Two / three straps: 10 readings", "Twins rig: all straps on the LEFT forearm, every clasp on the cable tip through a splitter, the left fingertip on the foil. Run a silent rig gate first. Each reading starts on every strap at once.",
            "G7 / G8 start, D119 strap against strap, replicates");
        for (int i = 0; i < 6; i++) play(s5, "B1_150bpm", "46", null).straps = 3;
        for (String z : new String[] { "L3_EL", "L4_LE", "M1_morph", "Q1_rr859" }) play(s5, z, "", null).straps = 3;
        l.add(s5);
        Session s6 = sess(6, "Resistor kit + meter: 5 readings", "The divider kit of Scale lab run B (cell, switch, R1, R2) on the straps, the meter for the cell. Then the gain-step sounds through the rig wiring.", "K, the gain step threshold and its release");
        Step cs = cueOnly(s6, "Cell steps (three straps)", 425, 3); cs.designId = "CS1_cellsteps";
        int[] at = { 60, 120, 180, 240, 300, 360, 420 }; String[] what = { "switch ON", "switch OFF", "switch ON", "switch OFF", "switch ON", "switch OFF", "STOP soon" };
        for (int i = 0; i < at.length; i++) cs.cues.add(new Cue(at[i], what[i].toUpperCase(Locale.UK)));
        cs.instructions = "As Scale lab run B: switch ON at 1:00, 3:00, 5:00, OFF at 2:00, 4:00, 6:00; the reading stops at 7:05. Read CELL, R1, R2 and the probe OFFSET before or after.";
        for (String z : new String[] { "GB1_52k", "GB2_57k", "GB3_62k", "GR1_ramp" }) play(s6, z, "", null);
        l.add(s6);
        Session s7 = sess(7, "Time of day: 9 readings over 3 days", "Own heartbeat, no rig: two minutes sitting, strap on the LEFT wrist, at about 08:00, 13:00 and 20:00 on three days. One reading per tap.", "R amplitude by hour (QRS axis)");
        s7.backToBack = false;
        for (int day = 1; day <= 3; day++) for (int h : new int[] { 8, 13, 20 }) { Step st = cueOnly(s7, String.format(Locale.UK, "Day %d, %02d:00", day, h), 120, 1); st.atHour = h; st.day = day;
            st.instructions = String.format(Locale.UK, "Day %d at about %02d:00: sit, arm on the table, strap on the LEFT wrist, fingertip on the strap's sensor as for any reading. Two minutes, still.", day, h); }
        l.add(s7);
        // 0.147.0 L2 begin
        Session s8 = sess(8, "Rig, ECGLAB / ECGH10B designs: 12 readings", rig + " One design per reading; the other values of each ladder come from the same makers (EcgDesigns.l2*).",
            "detector threshold, search-back, refractory, HRV filter / window, result 6, N rule, T0 / Lp, D119, AF, HR byte, HRV drop rule p");
        for (String id : EcgDesigns.l2().keySet()) play(s8, id, "", null);
        l.add(s8);
        // 0.147.0 L2 end
        return ALL = Collections.unmodifiableList(l);
    }

    private static Session sess(int n, String title, String setup, String closes) { Session s = new Session(); s.number = n; s.title = title; s.setup = setup; s.closes = closes; return s; }
    private static Step step(Session s, String design, String title, String instr) {
        Step st = new Step(); st.session = s.number; st.index = s.steps.size() + 1; st.designId = design; st.title = title; st.instructions = instr; s.steps.add(st); return st;
    }
    private static Step play(Session s, String design, String playS, String title) {
        EcgDesigns.Design d = EcgDesigns.get(design);
        Step st = step(s, design, title != null ? title : d.title, d.purpose);
        if (!playS.isEmpty()) st.playS = Double.parseDouble(playS);
        return st;
    }
    private static Step cueOnly(Session s, String title, double readS, int straps) { Step st = step(s, "BODY", title, ""); st.audio = false; st.readS = readS; st.straps = straps; return st; }
    private static List<Cue> lift(double at, double dur) {
        List<Cue> c = new ArrayList<>();
        c.add(new Cue(at - 3, "Get ready to LIFT the fingertip in 3 s")); c.add(new Cue(at, String.format(Locale.US, "LIFT now (%.1f s)", dur))); c.add(new Cue(at + dur, "TOUCH the foil again and keep still"));
        return c;
    }

    static Session session(int n) { for (Session s : sessions()) if (s.number == n) return s; return null; }

    /** Seconds of design played for a step (its own playS, else the design's). */
    static double playS(Step st, EcgDesigns.Design d) { double p = Double.isNaN(st.playS) ? d.playS : Math.min(st.playS, d.durS); return Math.max(0, p); }
    /** The reading length of a step (s): audio steps AUDIO_AT_S + LEAD_S + played seconds + TAIL_S; cue-only steps their own. BISECT steps count as 46 s of design. */
    static double readS(Step st) {
        if (!st.audio) return st.readS;
        if (BISECT.equals(st.designId)) return AUDIO_AT_S + EcgDesigns.LEAD_S + (Double.isNaN(st.playS) ? 46 : st.playS) + TAIL_S;
        return AUDIO_AT_S + EcgDesigns.LEAD_S + playS(st, EcgDesigns.get(st.designId)) + TAIL_S;
    }
    /** Minutes of a back-to-back session: every reading plus the gap after it (stop to next start); session 7: its readings only (one per tap). */
    static double minutes(Session s) { double t = 0; for (Step st : s.steps) t += readS(st) + (s.backToBack ? GAP_S : 0); return t / 60.0; }
}
