package com.noop.mgecg;
// FILE VERSION 0.146.0 (18 Dec 2026): (BATTERY) NEW. EcgBattery: the seven sessions of ecgapp as data (steps, designs, texts), every back-to-back session 25 minutes or less,
//   every design id known, cues inside their readings, the straps and the due hours where ecgapp puts them.
// FILE VERSION 0.147.0 (19 Dec 2026): (L2) renewed on purpose: eight sessions (session 8 = the twelve ECGLAB / ECGH10B designs, 12 steps).

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class EcgBatteryTest {
    private EcgBatteryTest() {}

    public static void main(String[] a) throws Exception {
        T.suite("EcgBatteryTest");
        List<EcgBattery.Session> ss = EcgBattery.sessions();
        // was: T.eq("seven sessions", 7, ss.size());      // 0.147.0 L2 (was)
        T.eq("eight sessions (0.147.0 L2: session 8, the ECGLAB / ECGH10B designs; renewed on purpose)", 8, ss.size());      // 0.147.0 L2
        // was: int[] want = { 15, 16, 14, 7, 10, 5, 9 };      // 0.147.0 L2 (was)
        int[] want = { 15, 16, 14, 7, 10, 5, 9, 12 };      // 0.147.0 L2
        for (int i = 0; i < ss.size(); i++) {
            EcgBattery.Session s = ss.get(i);
            T.eq("session " + (i + 1) + ": number", i + 1, s.number);
            T.eq("session " + s.number + ": steps", want[i], s.steps.size());
            T.ok("session " + s.number + ": title, setup and what it closes", !s.title.isEmpty() && s.setup.length() > 40 && !s.closes.isEmpty());
            double m = EcgBattery.minutes(s);
            T.ok("session " + s.number + ": " + String.format("%.1f", m) + " min, 25 or less", m <= EcgBattery.MAX_MIN && m > 3);
            Set<String> keys = new HashSet<>();
            for (int k = 0; k < s.steps.size(); k++) {
                EcgBattery.Step st = s.steps.get(k);
                T.eq("session " + s.number + " step " + (k + 1) + ": index", k + 1, st.index);
                T.ok("step " + st.key() + ": unique key", keys.add(st.key()));
                T.ok("step " + st.key() + ": title and instructions", !st.title.isEmpty() && (st.instructions.length() > 20 || EcgBattery.BISECT.equals(st.designId)));
                boolean known = EcgBattery.BISECT.equals(st.designId) || EcgDesigns.get(st.designId) != null;
                T.ok("step " + st.key() + ": design " + st.designId + " exists", known);
                double rs = EcgBattery.readS(st);
                T.ok("step " + st.key() + ": reading 20 s to 8 min (" + Math.round(rs) + " s)", rs >= 20 && rs <= 480);
                for (EcgBattery.Cue c : st.cues) T.ok("step " + st.key() + ": cue at " + c.atS + " s inside the reading", c.atS >= 0 && c.atS < rs && !c.text.isEmpty());
                if (st.audio && !EcgBattery.BISECT.equals(st.designId)) {
                    EcgDesigns.Design d = EcgDesigns.get(st.designId);
                    T.ok("step " + st.key() + ": an audio step plays a design with sound", d.audio);
                    T.ok("step " + st.key() + ": plays the analysis window and the verdict (40 s or more of design, or the whole design)", EcgBattery.playS(st, d) >= Math.min(40, d.durS - 0.01));
                }
            }
        }
        EcgBattery.Session s1 = EcgBattery.session(1);
        T.eq("session 1 starts with Q1", "Q1_rr859", s1.steps.get(0).designId);
        T.eq("session 1: Q2 (RR 845, ECGV) right beside Q1", "Q2_rr845", s1.steps.get(1).designId);
        String[] s1d = { "S1_step20p7", "S2_step17p5", "L1_short", "L2_long", "L3_EL", "L4_LE", "H1_sec_narrow", "A1_ampsteps", "P1_pauses", "F1_cv20_sd1hi", "F2_cv20_iid", "F3_cv20_sd2hi", "T1_hrsteps" };
        for (int i = 0; i < s1d.length; i++) T.eq("session 1 step " + (i + 3), s1d[i], s1.steps.get(i + 2).designId);
        for (EcgBattery.Step st : s1.steps) T.eq("session 1: one strap", 1, st.straps);
        int bis = 0; for (EcgBattery.Step st : EcgBattery.session(2).steps) if (EcgBattery.BISECT.equals(st.designId)) { bis++; T.ok("session 2 bisection " + st.index + ": this phone only", st.thisPhoneOnly); }
        T.eq("session 2: 14 bisections after H2 and F4", 14, bis);
        T.ok("session 2: at most 16 readings", EcgBattery.session(2).steps.size() <= 16);
        int lifts = 0; for (EcgBattery.Step st : EcgBattery.session(3).steps) if (!st.cues.isEmpty()) lifts++;
        T.eq("session 3: 8 readings with timed lift / touch cues", 8, lifts);
        for (EcgBattery.Step st : EcgBattery.session(4).steps) T.ok("session 4 step " + st.index + ": body reading, nothing played", !st.audio && "BODY".equals(st.designId));
        for (EcgBattery.Step st : EcgBattery.session(5).steps) T.eq("session 5 step " + st.index + ": three straps", 3, st.straps);
        T.eq("session 5: six B1 readings (G7 / G8)", 6, count(EcgBattery.session(5), "B1_150bpm"));
        T.eq("session 6: the cell steps first, three straps", 3, EcgBattery.session(6).steps.get(0).straps);
        T.ok("session 6: the cell steps cue ON / OFF as run B", EcgBattery.session(6).steps.get(0).cues.size() == 7 && EcgBattery.session(6).steps.get(0).cues.get(0).atS == 60);
        T.ok("session 7: one reading per tap", !EcgBattery.session(7).backToBack);
        int h8 = 0, h13 = 0, h20 = 0; for (EcgBattery.Step st : EcgBattery.session(7).steps) { if (st.atHour == 8) h8++; if (st.atHour == 13) h13++; if (st.atHour == 20) h20++; T.ok("session 7 step " + st.index + ": two minutes", st.readS == 120); }
        T.ok("session 7: 08 / 13 / 20 h on three days", h8 == 3 && h13 == 3 && h20 == 3);
        T.ok("audio starts 2 s into the reading (o about O_NOM)", EcgBattery.AUDIO_AT_S == EcgDesigns.O_NOM);
        T.ok("the gap is 30 s", EcgBattery.GAP_S == 30);
        String src = T.text("app/src/main/java/com/noop/mgecg/EcgBattery.java");
        T.ok("FILE VERSION header", src.contains("// FILE VERSION 0.146.0 (18 Dec 2026): (BATTERY)"));
        System.exit(T.done());
    }

    static int count(EcgBattery.Session s, String id) { int n = 0; for (EcgBattery.Step st : s.steps) if (id.equals(st.designId)) n++; return n; }
}
