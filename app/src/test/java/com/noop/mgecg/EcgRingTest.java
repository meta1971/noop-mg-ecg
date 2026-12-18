package com.noop.mgecg;

/** 0.144.0 ECGRING: the reading's own ECG round the ring on the ECG card (EcgRing), on a SYNTHETIC beat list: spacing follows each beat-to-beat gap, unmeasured gaps grey (median spacing),
 *  early beats white, at most 40 beats a turn, the averaged beat upright with R = 1, nothing drawn for an empty reading (the beat disc stays); the card hook (source). */
public final class EcgRingTest {
    private EcgRingTest() {}

    static final String SRC = "app/src/main/java/com/noop/mgecg/";

    public static void main(String[] args) throws Exception {
        T.suite("EcgRingTest");
        double[] g = { 800, 1000, 800, 1000, 800, 1000, 800, 1000 };      // 9 beats
        EcgRing.Layout L = EcgRing.layout(g, new boolean[g.length], EcgRing.MAX_PER_TURN);
        T.ok("9 beats: a layout", L != null && L.n == 9 && !L.truncated);
        T.near("one turn = the gaps + the closing gap (median 900): 8,100 ms", 8100.0, L.totalMs, 1e-9);
        T.near("beat 0 at 12 o'clock", 0.0, L.t[0], 1e-12);
        T.near("beat 1 at 800 / 8100 of the turn", 800.0 / 8100, L.t[1], 1e-12);
        T.near("beat 2 at 1800 / 8100", 1800.0 / 8100, L.t[2], 1e-12);
        boolean prop = true; for (int k = 0; k + 1 < L.n; k++) prop &= Math.abs((L.t[k + 1] - L.t[k]) * L.totalMs - g[k]) < 1e-6;
        T.ok("spacing on the ring proportional to each R-R (longer gap = wider spacing)", prop);
        T.ok("the turn's closing gap is not a measured gap: grey", L.grey[L.n - 1] && !L.grey[0] && !L.grey[3]);

        double[] gn = { 900, Double.NaN, 900, 1100, 700, 900 };
        EcgRing.Layout Ln = EcgRing.layout(gn, new boolean[gn.length], EcgRing.MAX_PER_TURN);
        T.ok("an unmeasured gap is grey", Ln.grey[1] && !Ln.grey[0] && !Ln.grey[2]);
        T.near("... and spaced at the reading's median gap (900)", 900.0, Ln.gap[1], 1e-9);

        boolean[] e = new boolean[g.length]; e[3] = true;      // the gap ending at beat 4 is early
        EcgRing.Layout Le = EcgRing.layout(g, e, EcgRing.MAX_PER_TURN);
        T.ok("early: the beat after the early gap (beat 4) is marked", Le.early[4] && !Le.early[3] && !Le.early[5]);

        double[] many = new double[120]; for (int i = 0; i < many.length; i++) many[i] = 850 + 60 * Math.sin(i / 3.0);
        EcgRing.Layout Lm = EcgRing.layout(many, new boolean[many.length], EcgRing.MAX_PER_TURN);
        T.ok("121 beats: the first 40 on one turn (legible spikes)", Lm.n == 40 && Lm.truncated && Lm.beatsInReading == 121);
        T.ok("... the 40th gap is the reading's own (not grey)", !Lm.grey[39]);
        T.ok("caption says so", EcgRing.caption(Lm, false).endsWith(" The ring shows the first 40 of 121 beats."));
        T.eq("caption (plain words; 0.144.0 REVIEWFIX: it is the average beat drawn at each beat's own time)", "Your average beat from this reading, drawn round the ring at each beat's own time, clockwise from the top. Wider spacing is a longer gap. Grey was not measured.", EcgRing.caption(L, false));
        T.ok("caption: early beats", EcgRing.caption(L, true).contains(" A white spike is an early beat."));

        // empty / too short / nothing measured: no ring (the card keeps the beat disc or nothing)
        T.eq("no gaps: no ring", null, EcgRing.layout(new double[0], new boolean[0], 40));
        T.eq("null: no ring", null, EcgRing.layout(null, null, 40));
        T.eq("4 beats: no ring", null, EcgRing.layout(new double[] { 900, 900, 900 }, new boolean[3], 40));
        T.eq("no measured gap: no ring", null, EcgRing.layout(new double[] { Double.NaN, Double.NaN, Double.NaN, Double.NaN, Double.NaN }, new boolean[5], 40));
        T.eq("view(): no ring for an empty reading (no Android needed)", null, EcgRing.view(null, new double[0], new boolean[0], new float[375]));
        T.eq("view(): no ring without an averaged beat", null, EcgRing.view(null, g, new boolean[g.length], new float[0]));

        // the shape: the averaged beat, level off, R = +1 upright (also for a downward R)
        float[] avg = new float[375]; for (int i = 0; i < avg.length; i++) avg[i] = 0.05f; avg[125] = 1.25f; avg[130] = -0.3f; avg[200] = 0.35f;
        float[] v = EcgRing.shape(avg, 125);
        T.near("shape: R = 1", 1.0, v[125], 1e-6); T.near("shape: level 0", 0.0, v[10], 1e-6); T.near("shape: S below 0", -0.35 / 1.2, v[130], 1e-6);
        float[] inv = avg.clone(); for (int i = 0; i < inv.length; i++) inv[i] = -inv[i];
        T.near("shape: a downward R is turned upright", 1.0, EcgRing.shape(inv, 125)[125], 1e-6);
        T.eq("shape: flat beat -> none", null, EcgRing.shape(new float[375], 125));

        // the trace: R spikes point inward at each beat's place; colours per segment
        Object[] tr = EcgRing.traceXY(Ln, v, 125, 100f, 100f, 50f, 0.18f); float[] xy = (float[]) tr[0]; int[] cc = (int[]) tr[1];
        T.ok("points: every 2-ms sample of each beat window, baseline between (" + cc.length + ")", cc.length > Ln.n * 300 && cc.length < Ln.n * 400);
        double minR = 1e9; int at = -1;
        for (int i = 0; i < cc.length; i++) { double r = Math.hypot(xy[2 * i] - 100, xy[2 * i + 1] - 100); if (r < minR) { minR = r; at = i; } }
        T.near("innermost point = R spike: radius R x (1 - 0.18), the apex itself drawn", 50 * 0.82, minR, 1e-3);
        boolean apexAtBeat = false;
        for (int k = 0; k < Ln.n; k++) { double ang = Math.atan2(xy[2 * at] - 100, -(xy[2 * at + 1] - 100)); double u = (ang / (2 * Math.PI) + 1) % 1; if (Math.abs(u - Ln.t[k]) < 0.004) apexAtBeat = true; }
        T.ok("the spike sits at a beat's place on the turn", apexAtBeat);
        boolean greyThere = false, goldThere = false;
        for (int i = 0; i < cc.length; i++) { double ang = Math.atan2(xy[2 * i] - 100, -(xy[2 * i + 1] - 100)); double u = (ang / (2 * Math.PI) + 1) % 1; if (u > Ln.t[1] + 0.02 && u < Ln.t[2] - 0.02) { if (cc[i] == EcgRing.GREY) greyThere = true; if (cc[i] == EcgRing.GOLD) goldThere = true; } }
        T.ok("the unmeasured gap's stretch is drawn grey (no gold there)", greyThere && !goldThere);
        Object[] te = EcgRing.traceXY(Le, v, 125, 100f, 100f, 50f, 0.18f); int nw = 0; for (int c : (int[]) te[1]) if (c == EcgRing.WHITE) nw++;
        T.ok("the early beat's spike is white (+-60 ms only: " + nw + " points)", nw == 61);
        boolean inside = true; for (int i = 0; i < cc.length; i++) { double r = Math.hypot(xy[2 * i] - 100, xy[2 * i + 1] - 100); inside &= r >= 50 * 0.80 && r <= 50 * 1.07; }
        T.ok("every point near the limb (inward spike 18 %, the S dip outward)", inside);

        // hook and FREEZE (source)
        String ha = T.text(SRC + "HealthActivity.java"), er = T.text(SRC + "EcgRing.java");
        T.ok("ECG card: the ring first, the beat disc as the fallback", ha.contains("if (ecgRing != null) discBox.addView(ecgRing, new LinearLayout.LayoutParams(-1, -1)); else if (l.seqMs.length >= 5) discBox.addView(new EcgBoard.BeatDiscView("));
        T.ok("ECG card: the ring's own caption, the old one kept for the disc", ha.contains("dynCap.setText(ecgRing != null ? EcgRing.caption(") && ha.contains("\"One dot is one beat, the first at the centre."));
        T.ok("ECG card: the heart-rate / beats / clean / timing lines untouched (no ECGRING tag on them)", !lineWith(ha, "beatsTv.setText(l.g.beats").contains("0.144.0") && !lineWith(ha, "cleanTv.setText(EcgBoard.fmtMs(l.cleanS)").contains("0.144.0"));
        int od = er.indexOf("protected void onDraw("), oe = er.indexOf("// ---- end of drawing");
        T.ok("EcgRing: no allocation in onDraw", od > 0 && oe > od && !er.substring(od, oe).contains("new "));
        String code = er.replaceAll("(?m)^\\s*//.*$", "");
        for (String bad : new String[] { "Gatt", "execSQL", "insert", "SharedPreferences", "putString", "ReadingNotes", "java.io", "Protocol." })
            T.ok("EcgRing.java holds no '" + bad + "' (display only)", !code.contains(bad));
        T.ok("EcgRing reuses the other rings' sphere and line widths", er.contains("SphereRing.layers(") && er.contains("SphereRing.LINE_CORE_DP") && er.contains("SphereRing.AMP_TODAY"));
        System.exit(T.done());
    }

    static String lineWith(String s, String sub) { int i = s.indexOf(sub); if (i < 0) return ""; int a = s.lastIndexOf('\n', i) + 1, b = s.indexOf('\n', i); return s.substring(a, b < 0 ? s.length() : b); }
}
