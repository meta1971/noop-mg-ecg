package com.noop.mgecg;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;

/**
 * RING DRAWING, FROZEN: LaneRingLayout.render turns a ring model into drawing operations. This freezes the operations of three hand-built models (the Rest ring, a day-axis ring with
 * ticks, dots and striped blocks, a 36-hour clock ring) at three sizes, with and without labels, as a hash of every operation. A change to the ring engine that is meant to leave the
 * existing rings alone (the daily sphere of 0.125.0 added split spheres, hairlines, spokes and tick words) must keep every hash; a deliberate change ships a new ringops.txt.
 * Text widths use a fixed fake measure, so the numbers do not depend on a font. Refresh:  java -Drepo=. -Dringops.write=1 -cp ... com.noop.mgecg.RingOpsTest
 */
public final class RingOpsTest {
    private RingOpsTest() {}

    static final String FILE = "app/src/test/java/com/noop/mgecg/ringops.txt";
    static final TimeZone UTC = TimeZone.getTimeZone("UTC");
    static final long T0 = 1_790_035_200L;

    static final LaneRingLayout.Measure MS = new LaneRingLayout.Measure() {
        @Override public float width(String s, float size, int weight, float ls) { return s.length() * size * 0.52f + ls * size * s.length(); }
        @Override public float sp(float v) { return v * 2.6f; }
    };

    static LaneRingLayout.Model rest() {
        List<StageRingLayout.Block> bl = new ArrayList<>();
        long bed = T0 + 22 * 3600L, t = bed;
        int[] st = { StageRingLayout.LIGHT, StageRingLayout.DEEP, StageRingLayout.LIGHT, StageRingLayout.REM, StageRingLayout.LIGHT, StageRingLayout.WAKE, StageRingLayout.LIGHT, StageRingLayout.DEEP, StageRingLayout.REM, StageRingLayout.LIGHT };
        float[] cf = { 1f, 1f, 0.5f, 1f, 1f, 0.3f, 1f, 1f, 0.7f, 1f };
        for (int i = 0; i < st.length; i++) { long e = t + (1500L + 420L * i); bl.add(new StageRingLayout.Block(t, e, st[i], cf[i])); t = e; }
        return LaneRingLayout.rest("7 h 12", "ASLEEP", "of 8 h", 0.9f, 0xFF915DC5, bl, bed, t, UTC);
    }

    static LaneRingLayout.Model days() {
        LaneRingLayout.Model m = new LaneRingLayout.Model();
        m.name = "Days"; m.a0 = 0; m.a1 = 14; m.clock = false; m.steps = false; m.tz = UTC; m.t0 = "24 Nov"; m.t1 = "now";
        m.lanes = new LaneRingLayout.Lane[] { new LaneRingLayout.Lane("Sleep", "S", LaneRingLayout.SLP), new LaneRingLayout.Lane("Load", "L", LaneRingLayout.SAND), new LaneRingLayout.Lane("Body", "B", LaneRingLayout.CALM), new LaneRingLayout.Lane("Stress", "T", LaneRingLayout.HOT) };
        for (int j = 0; j < 14; j++) {
            if (j > 0) m.ticks.add(new LaneRingLayout.Tk(j, String.valueOf(24 + j), j - 13));
            for (int k = 0; k < 4; k++) {
                if ((j * 3 + k) % 5 == 4) continue;
                m.blocks.add(new LaneRingLayout.Blk(j + 0.04, j + 0.96, k, (j + k) % 3 != 0, 0.30f + 0.12f * ((j + k) % 6), 0, k == 2 && j % 4 == 1 ? 0.22f : 1f));
            }
            m.dots.add(new LaneRingLayout.Dot(j + 0.5, j % 2 == 0 ? LaneRingLayout.CALM : LaneRingLayout.HOT));
        }
        m.big = "23"; m.label = "FATIGUE"; m.sub = "low"; m.frac = 0.23f; m.col = 0xFF009F7A; m.chip = new String[] { "a", "b", "c", "d" };
        return m;
    }

    static LaneRingLayout.Model clock36() {
        LaneRingLayout.Model m = new LaneRingLayout.Model();
        m.name = "Clock"; m.a0 = T0 + 4 * 3600L - 86400L; m.a1 = T0 + 15 * 3600L; m.clock = true; m.tz = UTC; m.t0 = "04:00"; m.t1 = "now";
        m.lanes = new LaneRingLayout.Lane[] { new LaneRingLayout.Lane("A", "A", LaneRingLayout.SLP), new LaneRingLayout.Lane("B", "B", LaneRingLayout.CALM), new LaneRingLayout.Lane("C", "C", LaneRingLayout.SAND), new LaneRingLayout.Lane("D", "D", LaneRingLayout.HOT) };
        for (long t = (long) m.a0; t < (long) m.a1; t += 1800L) {
            int h = (int) ((t - (long) m.a0) / 1800L);
            for (int k = 0; k < 4; k++) if ((h + k) % 3 != 0) m.blocks.add(new LaneRingLayout.Blk(t, Math.min(t + 1800L, m.a1), k, (h + k) % 4 != 1, 0.25f + 0.1f * ((h + 2 * k) % 7)));
        }
        m.big = "67"; m.label = "RECOVERY"; m.sub = "recovered"; m.frac = 0.67f; m.col = 0xFF009F7A; m.chip = new String[] { "a", "b", "c", "d" };
        return m;
    }

    /** One line per operation: every field the engine sets, rounded to 3 decimals. */
    static String dump(List<LaneRingLayout.Op> ops) {
        StringBuilder b = new StringBuilder();
        for (LaneRingLayout.Op o : ops)
            b.append(o.kind).append('|').append(o.col).append('|').append(o.weight).append('|').append(o.align).append('|')
                    .append(r(o.x0)).append('|').append(r(o.y0)).append('|').append(r(o.x1)).append('|').append(r(o.y1)).append('|').append(r(o.r)).append('|').append(r(o.d0)).append('|').append(r(o.d1)).append('|')
                    .append(r(o.w)).append('|').append(r(o.on)).append('|').append(r(o.off)).append('|').append(r(o.size)).append('|').append(r(o.ls)).append('|').append(r(o.frac)).append('|').append(o.text).append('|').append(o.words).append('\n');
        return b.toString();
    }

    static String r(float v) { return String.format(java.util.Locale.ROOT, "%.3f", v); }

    static String sha(String s) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        byte[] d = md.digest(s.getBytes(StandardCharsets.UTF_8));
        StringBuilder b = new StringBuilder(); for (int i = 0; i < 8; i++) b.append(String.format("%02x", d[i] & 0xff));
        return b.toString();
    }

    static Map<String, String> all() throws Exception {
        Map<String, String> out = new LinkedHashMap<>();
        LaneRingLayout.Model[] ms = { rest(), days(), clock36() };
        String[] nm = { "rest", "days", "clock36" };
        int[] px = { 288, 180, 100 };
        for (int i = 0; i < ms.length; i++)
            for (int p : px)
                for (int lb = 0; lb < 2; lb++) {
                    List<LaneRingLayout.Op> ops = LaneRingLayout.render(ms[i], p, 2.6f, lb == 1, MS, 0xFFE8EDF3, 0xFF8A93A0, 0xFF6F7886);
                    out.put(nm[i] + "." + p + "." + (lb == 1 ? "labels" : "plain"), ops.size() + " " + sha(dump(ops)));
                }
        return out;
    }

    public static void main(String[] a) throws Exception {
        T.suite("RingOpsTest");
        File f = new File(System.getProperty("repo", "."), FILE);
        Map<String, String> got = all();
        if (System.getProperty("ringops.write") != null) {
            StringBuilder b = new StringBuilder();
            for (Map.Entry<String, String> e : got.entrySet()) b.append(e.getKey()).append(' ').append(e.getValue()).append('\n');
            Files.write(f.toPath(), b.toString().getBytes(StandardCharsets.UTF_8));
            System.out.println("wrote " + got.size() + " lines to " + f);
            return;
        }
        T.ok("ringops.txt exists", f.isFile());
        if (f.isFile()) {
            Map<String, String> want = new LinkedHashMap<>();
            for (String ln : new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8).split("\n")) { int i = ln.indexOf(' '); if (i > 0) want.put(ln.substring(0, i), ln.substring(i + 1)); }
            T.eq("same number of scenarios", want.size(), got.size());
            for (Map.Entry<String, String> e : want.entrySet()) T.eq("ring ops " + e.getKey(), e.getValue(), got.get(e.getKey()));
        }
        System.exit(T.done());
    }
}
