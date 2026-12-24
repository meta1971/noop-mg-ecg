package com.noop.mgecg;

// FILE VERSION 0.147.0 (19 Dec 2026): (FIXD NIGHT) NEW. Night golden (audit_tests G5 / FIXLIST AUDIT-TESTS 'night golden'): every field of SleepNight.Night, before and after the
// p60 rule (applyStagerWake with a fixed synthetic stager result), the p60 stages (staged), the chart series and the night texts, on four fixed synthetic nights; plus clusters / naps
// on the four nights' timeline. The expected dump night_golden.txt was written by the 166f58f (0.146.1) classes (clone audit_tests at 166f58f) and pinned by SHA-256 below,
// so a night value can change only on purpose (new dump, new SHA, a night-rule bump named in the build note). Synthetic records only: no health data, no serial.

// FILE VERSION 0.149.0 (21 Dec 2026): (O, R) renewed on purpose: night_golden.txt + GOLDEN_SHA with the two onset-frame fields of SleepNight.Night (firstSleepFrameTs, onsetCreditS) and rule.NIGHT_RULE 17 / rule.REST_RULE 7; no other line moves.      // (after the 0.147.0 header block: Build147Test checks the file starts with it)
// FILE VERSION 0.150.0 (22 Dec 2026): (M1) renewed on purpose: night_golden.txt + GOLDEN_SHA with rule.NIGHT_RULE 18 / rule.REST_RULE 8; no other line moves (M1 moves no stage of the synthetic nights).
// FILE VERSION 0.151.1 (23 Dec 2026): (TRUTH) renewed on purpose: night_golden.txt + GOLDEN_SHA with the shown skin range from 90 min after bed; no other value moves.
import java.io.File;
import java.io.PrintWriter;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.TimeZone;

/**
 * NIGHT GOLDEN. Four seeded synthetic nights (java.util.Random and StrictMath only, so the records are the same on every JVM):
 * N1 a full night with a settle, a restless wake, a quiet UP stretch that night rule 16 credits, a 40-s hole (gap bridge), gate-fail and pulse-lock-lost seconds,
 *    a skin warm-up, SpO2 windows and wrist gravity with breathing;
 * N2 a log that starts and ends asleep (partialStart / partialEnd), a 70-min hole (partial, coverage under 90 %), a 40-min wake, gravity missing in part of the night;
 * N3 a short night with no beat intervals (resting rate from the strap's 1-s rate, RHR_B22), skin unavailable and no gravity (no breathing);
 * N4 a split night: 3 h asleep, 2 h awake, 3 h asleep.
 * Each record is a 124-byte R18 record (layout as R18Codec). Run with -Dnightgolden.write=1 to write the dump instead of checking it (do that only for a declared night change).
 */
public final class NightGoldenTest {
    private NightGoldenTest() {}

    static final String FILE = "app/src/test/java/com/noop/mgecg/night_golden.txt";
    /** SHA-256 of night_golden.txt as written by the 166f58f classes (0.146.1, night rule 16). Renew only together with the file, on purpose. */
    // was: static final String GOLDEN_SHA = "2bdd67827b16f7fac23d4f729e13a7888c3f7e1804787a1d5e6c6b192ca13e95";      // 0.149.0 O (was)
    // was: static final String GOLDEN_SHA = "6d83874f26d85c75d00ae5be385953f8b3d5bdd5e2419fc6cb27deeecf5b6b39";      // 0.150.0 M1: renewed on purpose (night rule 18): line 1 rule.NIGHT_RULE 17 -> 18 and line 2 rule.REST_RULE 7 -> 8; every other line the same (the synthetic nights' fixed stager gives no sleep-start credit, so M1 moves no stage)      // 0.151.1 TRUTH (was)
    static final String GOLDEN_SHA = "e048c3eeb18690dec4cf5d14596ee088c6a097dbfa7da2e7a6b2e1e192a4c109";      // 0.151.1 TRUTH: renewed on purpose: only skinMin / skinMax (counted from 90 min after bed, shown only, never stored) and the skin range in describe(); every other line the same, the skin median too; no night rule bump
    // was: static final String GOLDEN_SHA = "44bf816be4280a63a91df470be95eb242a6ac7678b7bda32fe352ec3779fc8d6";      // 0.149.0 O, R: renewed on purpose (night rule 17): line 1 rule.NIGHT_RULE 16 -> 17 and line 2 rule.REST_RULE 6 -> 7 (R) and two new keys per dump, firstSleepFrameTs and onsetCreditS (O: 0 in the frame dumps; in the p60 dumps the frame's first sleep and 0, as the fixed synthetic stager has no posteriors); every other line the same      // 0.150.0 M1 (was)

    // 0.151.1 TRUTH begin
    /** The lines of night_golden.txt that 0.151.1 moved: {line starts with, text now, text before}: the highest skin temperature shown (from 90 min after bed) and the skin range in describe(). */
    static final String[][] MOVED_1511 = {
        { "N1.frame.skinMax = ", "34.47", "34.56" },
        { "N1.frame.describe = ", " C asleep after the warm-up (7 min) (33.8-34.5 from 90 min after bed", " C asleep after the warm-up (7 min) (33.8-34.6" },
        { "N1.p60.skinMax = ", "34.47", "34.56" },
        { "N1.p60.describe = ", " C asleep after the warm-up (7 min) (33.8-34.5 from 90 min after bed", " C asleep after the warm-up (7 min) (33.8-34.6" },
        { "N2.frame.describe = ", " C asleep after the warm-up (45 min) (34.0-34.6 from 90 min after bed", " C asleep after the warm-up (45 min) (34.0-34.6" },
        { "N2.p60.describe = ", " C asleep after the warm-up (45 min) (34.0-34.6 from 90 min after bed", " C asleep after the warm-up (45 min) (34.0-34.6" },
        { "N3.frame.describe = ", " C asleep after the warm-up", " C asleep after the warm-up (n/a-n/a)" },
        { "N4.frame.skinMax = ", "34.56", "34.57" },
        { "N4.frame.describe = ", " C asleep after the warm-up (7 min) (33.8-34.6 from 90 min after bed", " C asleep after the warm-up (7 min) (33.8-34.6" },
        { "N4.p60.skinMax = ", "34.56", "34.57" },
        { "N4.p60.describe = ", " C asleep after the warm-up (7 min) (33.8-34.6 from 90 min after bed", " C asleep after the warm-up (7 min) (33.8-34.6" },
    };
    /** night_golden.txt as it was before 0.151.1: every moved line put back; a line that does not hold its new text exactly once throws. The older builds' pins read the file through this. */
    static String before1511(String t) {
        String[] ls = t.split("\n", -1);
        for (String[] m : MOVED_1511) { int n = 0; for (int i = 0; i < ls.length; i++) if (ls[i].startsWith(m[0])) { int k = ls[i].indexOf(m[1]); if (k < 0 || ls[i].indexOf(m[1], k + 1) >= 0) throw new IllegalStateException(m[0]); ls[i] = ls[i].substring(0, k) + m[2] + ls[i].substring(k + m[1].length()); n++; } if (n != 1) throw new IllegalStateException(m[0] + n); }
        return String.join("\n", ls);
    }
    // 0.151.1 TRUTH end
    static final long NAN_BITS = 0x7FC00000L;

    // ------------------------------------------------------------------ one second's record
    static final class Sec {
        long ts; int state, hr, act; boolean move, gateFail, lockLost, spo2, noSkin, noGrav; int b82; double skinC; double gx, gy, gz;
        List<Integer> rr = new ArrayList<>();
    }

    static void put16(byte[] f, int o, int v) { f[o] = (byte) v; f[o + 1] = (byte) (v >> 8); }
    static void put32(byte[] f, int o, long v) { for (int k = 0; k < 4; k++) f[o + k] = (byte) (v >>> (8 * k)); }
    static void putF(byte[] f, int o, double v, boolean nan) { put32(f, o, nan ? NAN_BITS : (Float.floatToIntBits((float) v) & 0xffffffffL)); }

    static byte[] rec(Sec s, long idx) {
        byte[] f = new byte[124];
        f[0] = (byte) 0xAA; f[1] = 1; f[8] = 47; f[9] = 18;
        f[10] = (byte) 0x80;                                     // optical at 25 Hz (raw not active)
        put32(f, 11, idx); put32(f, 15, s.ts); put16(f, 19, (int) (idx * 997 % 32768));
        f[22] = (byte) s.hr;
        int c = Math.min(4, s.rr.size()); f[23] = (byte) c;
        for (int k = 0; k < c; k++) put16(f, 24 + 2 * k, s.rr.get(k));
        f[33] = (byte) (s.gateFail ? 0x20 : 0x00);
        f[35] = (byte) ((s.state & 3) << 5);
        f[40] = (byte) (s.move ? 90 : 255);
        putF(f, 41, s.move ? 0.21 : 0.006 + 0.001 * ((idx * 7) % 5), false);      // dyn_g (accel step, g)
        putF(f, 45, s.gx, s.noGrav); putF(f, 49, s.gy, s.noGrav); putF(f, 53, s.gz, s.noGrav);
        put16(f, 57, (int) (idx / 3)); put16(f, 59, s.act > 0 ? 110 : 0);
        f[63] = (byte) s.act;
        put16(f, 69, 300 + (int) (idx % 7)); put16(f, 71, 245 + (int) (idx % 3));
        put16(f, 73, s.noSkin ? -5000 : (int) Math.round(s.skinC * 100.0));
        put16(f, 75, 0x0A12);
        f[77] = 0x01; f[78] = (byte) (s.spo2 ? 0x0B : 0x0C); f[79] = 0x02; f[80] = (byte) (s.spo2 ? 0x07 : 0x0C);
        f[81] = (byte) ((s.state & 3) << 4);
        f[82] = (byte) (s.spo2 ? s.b82 : 0);
        f[105] = (byte) (s.lockLost ? 3 : 0); f[106] = 40; f[107] = 60;
        f[108] = (byte) (s.lockLost ? 0x80 : 25); f[109] = 12;
        put32(f, 113, Float.floatToIntBits(0.5f) & 0xffffffffL);
        return f;
    }

    // ------------------------------------------------------------------ a night from segments
    /** {fromOffset s, toOffset s (exclusive), band state, heart rate at the start, heart rate at the end, walking seconds at the start of the segment, moving (1) or still (0)}. */
    static final class Plan {
        final long base; final long seed; final List<int[]> seg = new ArrayList<>(); final List<int[]> holes = new ArrayList<>();
        int skinMode = 0;              // 0 = warm-up then steady, 1 = unavailable all night
        boolean noRr, gravMissingFromMid, noGrav, spo2 = true; double brHz = 0.25;
        Plan(long base, long seed) { this.base = base; this.seed = seed; }
        Plan add(int from, int to, int state, int hr0, int hr1, int walk, int move) { seg.add(new int[] { from, to, state, hr0, hr1, walk, move }); return this; }
        Plan hole(int from, int to) { holes.add(new int[] { from, to }); return this; }
    }

    static List<byte[]> build(Plan p) {
        Random rnd = new Random(p.seed);
        List<byte[]> out = new ArrayList<>();
        int end = p.seg.get(p.seg.size() - 1)[1];
        double beatT = 0.0;                                       // next beat time (s from base)
        int firstSleep = -1;
        for (int[] s : p.seg) if (s[2] == 2) { firstSleep = s[0]; break; }
        long idx = 4000;
        int bedOn = p.seg.get(0)[0];
        int si = 0;
        for (int o = p.seg.get(0)[0]; o < end; o++) {
            while (o >= p.seg.get(si)[1]) si++;
            int[] g = p.seg.get(si);
            double frac = (o - g[0]) / (double) Math.max(1, g[1] - g[0]);
            double hrT = g[3] + (g[4] - g[3]) * frac;
            Sec s = new Sec();
            s.ts = p.base + o; s.state = g[2];
            boolean walk = o - g[0] < g[5];
            s.act = walk ? 1 : 0; s.move = walk || g[6] == 1;
            s.hr = (int) Math.round(hrT + rnd.nextGaussian() * 0.8 + (s.move ? 6 : 0));
            s.gateFail = rnd.nextDouble() < 0.03 || (s.move && rnd.nextDouble() < 0.5);
            s.lockLost = rnd.nextDouble() < 0.015;
            // beats: R-R with breathing (RSA) and a little noise, the beats of this second in the record (at most 4)
            double t1 = o + 1.0;
            if (beatT < o) beatT = o + rnd.nextDouble() * 0.5;
            while (beatT < t1) {
                double rrMs = 60000.0 / hrT * (1.0 + 0.045 * StrictMath.sin(2.0 * StrictMath.PI * p.brHz * beatT)) + rnd.nextGaussian() * 6.0;
                if (!p.noRr) s.rr.add((int) Math.round(rrMs));
                beatT += rrMs / 1000.0;
            }
            // skin: warm-up from the first record, then steady with a slow drift
            double age = o - bedOn;
            s.skinC = 34.2 - 3.4 * StrictMath.exp(-age / 900.0) + 0.3 * StrictMath.sin(age / 7000.0) + rnd.nextGaussian() * 0.02;
            s.noSkin = p.skinMode == 1 || rnd.nextDouble() < 0.002;
            // wrist gravity: a posture per hour, breathing on it while still
            int posture = (int) ((o / 3600) % 3);
            double br = s.move ? 0.0 : 0.004 * StrictMath.sin(2.0 * StrictMath.PI * p.brHz * o);
            double[] base = posture == 0 ? new double[] { 0.12, -0.25, 0.95 } : posture == 1 ? new double[] { 0.85, 0.30, 0.40 } : new double[] { -0.40, 0.80, 0.38 };
            s.gx = base[0] + br + rnd.nextGaussian() * 0.0008; s.gy = base[1] - 0.6 * br + rnd.nextGaussian() * 0.0008; s.gz = base[2] + 0.3 * br + rnd.nextGaussian() * 0.0008;
            s.noGrav = p.noGrav || (p.gravMissingFromMid && o > (firstSleep + end) / 2);
            // SpO2 windows: 75 s every 40 min of sleep
            if (p.spo2 && s.state == 2 && firstSleep >= 0) { int k = (o - firstSleep) % 2400; s.spo2 = k < 75; s.b82 = 92 + (int) ((o * 13) % 6) + (k < 4 ? 30 : 0); }
            boolean inHole = false;
            for (int[] h : p.holes) if (o >= h[0] && o < h[1]) inHole = true;
            idx++;
            if (!inHole) out.add(rec(s, idx));
        }
        return out;
    }

    static final long N1 = 1793563200L;      // 2026-11-01 20:00 UTC
    static final long N2 = N1 + 86400L, N3 = N1 + 2 * 86400L, N4 = N1 + 3 * 86400L;

    static Plan n1() {
        return new Plan(N1, 1101L)
            .add(0, 10800, 0, 74, 72, 300, 0)                // 20:00-23:00 awake, 5 min walking at the start
            .add(10800, 11460, 1, 66, 62, 0, 0)              // 23:00 still (the strap's settle wait)
            .add(11460, 21600, 2, 56, 51, 0, 0)              // asleep
            .add(21600, 21900, 0, 70, 68, 20, 1)             // 02:00 a restless 5 min awake
            .add(21900, 25200, 2, 53, 52, 0, 0)
            .add(25200, 26400, 3, 53, 53, 6, 0)              // 03:00 UP 20 min, quiet, 6 walking s: credited by rule 16
            .add(26400, 37800, 2, 52, 57, 0, 0)              // to 06:30
            .add(37800, 45000, 0, 76, 78, 600, 0)            // awake
            .hole(30000, 30040);                              // a 40-s hole asleep (gap bridge)
    }

    static Plan n2() {
        Plan p = new Plan(N2, 2202L)
            .add(12600, 25200, 2, 58, 54, 0, 0)              // the log starts at 23:30 asleep
            .add(25200, 27600, 0, 68, 66, 0, 0)              // 03:00 40 min awake (state 0, still)
            .add(27600, 37800, 2, 55, 59, 0, 0)              // asleep until the log ends at 06:30
            .hole(16200, 20400);                              // 70 min not logged
        p.gravMissingFromMid = true; p.brHz = 0.21;
        return p;
    }

    static Plan n3() {
        Plan p = new Plan(N3, 3303L)
            .add(0, 9000, 0, 80, 77, 120, 0)
            .add(9000, 9700, 1, 70, 66, 0, 0)
            .add(9700, 24100, 2, 62, 58, 0, 0)               // 4 h asleep
            .add(24100, 27000, 0, 79, 80, 200, 0);
        p.noRr = true; p.skinMode = 1; p.noGrav = true; p.spo2 = false;
        return p;
    }

    static Plan n4() {
        Plan p = new Plan(N4, 4404L)
            .add(0, 7200, 0, 72, 70, 0, 0)
            .add(7200, 7800, 1, 64, 62, 0, 0)
            .add(7800, 18600, 2, 55, 52, 0, 0)               // 22:10-01:10 asleep
            .add(18600, 25800, 0, 71, 70, 400, 0)            // 2 h awake
            .add(25800, 26400, 1, 63, 61, 0, 0)
            .add(26400, 37200, 2, 54, 57, 0, 0)              // 03:20-06:20 asleep
            .add(37200, 41400, 0, 75, 77, 300, 0);
        p.brHz = 0.29;
        return p;
    }

    /** A fixed stager result over the night's own window (30-s epochs from bedTs): WAKE at 0.75 in a few blocks after first sleep, the rest cycling LIGHT / DEEP / REM. */
    static SleepStagerV3.Result stager(SleepNight.Night n, long seed) {
        SleepStagerV3.Result r = new SleepStagerV3.Result();
        int ep = (int) ((n.endTs - n.bedTs) / SleepStagerV3.EPOCH) + 1;
        r.firstEpoch = n.bedTs; r.label = new int[ep]; r.conf = new double[ep]; r.withTrees = true;
        Random rnd = new Random(seed);
        int sleepEp = (int) ((n.firstSleepTs - n.bedTs) / SleepStagerV3.EPOCH);
        for (int k = 0; k < ep; k++) {
            int cyc = ((k - sleepEp) / 30) % 3;
            r.label[k] = k < sleepEp ? SleepStagerV3.WAKE : cyc == 0 ? SleepStagerV3.LIGHT : cyc == 1 ? SleepStagerV3.DEEP : SleepStagerV3.REM;
            r.conf[k] = 0.45 + 0.4 * rnd.nextDouble();
        }
        for (int b = 0; b < 4; b++) {                                         // four sure-wake blocks of 6-14 epochs inside the night
            int at = sleepEp + 40 + (ep - sleepEp - 80) * (b + 1) / 5, len = 6 + 2 * b;
            for (int k = at; k < Math.min(ep, at + len); k++) { r.label[k] = SleepStagerV3.WAKE; r.conf[k] = b == 3 ? 0.55 : 0.75; }      // the last block under SURE: not taken out
        }
        return r;
    }

    // ------------------------------------------------------------------ the dump
    static final StringBuilder OUT = new StringBuilder();

    static void line(String k, Object v) { OUT.append(k).append(" = ").append(v).append('\n'); }

    static String num(double v) { return Double.toString(v); }

    static String sha16(String s) throws Exception { return UpdateCheckTest.sha(s.getBytes(StandardCharsets.UTF_8)).substring(0, 16); }

    static List<Field> fields(Class<?> c) {
        List<Field> fs = new ArrayList<>();
        for (Field f : c.getDeclaredFields()) if (!Modifier.isStatic(f.getModifiers()) && !f.isSynthetic()) { f.setAccessible(true); fs.add(f); }
        fs.sort(new Comparator<Field>() { @Override public int compare(Field a, Field b) { return a.getName().compareTo(b.getName()); } });
        return fs;
    }

    /** Text of a value: numbers in full (Double.toString), arrays and lists element by element; long ones (over 64 entries) as length + SHA-256 (16 hex) of the full text. */
    static String text(Object v) throws Exception {
        if (v == null) return "null";
        if (v instanceof Double) return num((Double) v);
        if (v instanceof Float) return Float.toString((Float) v);
        if (v instanceof Number || v instanceof Boolean || v instanceof Character) return v.toString();
        if (v instanceof String) return "\"" + v + "\"";
        if (v.getClass().isArray()) {
            int n = java.lang.reflect.Array.getLength(v);
            StringBuilder b = new StringBuilder("[");
            for (int i = 0; i < n; i++) { if (i > 0) b.append(", "); b.append(text(java.lang.reflect.Array.get(v, i))); }
            b.append(']');
            return n > 64 ? "len " + n + " sha " + sha16(b.toString()) : b.toString();
        }
        if (v instanceof List) {
            List<?> l = (List<?>) v; StringBuilder b = new StringBuilder("[");
            for (int i = 0; i < l.size(); i++) { if (i > 0) b.append(", "); b.append(text(l.get(i))); }
            b.append(']');
            return l.size() > 64 ? "len " + l.size() + " sha " + sha16(b.toString()) : b.toString();
        }
        if (v.getClass().getName().startsWith("com.noop.mgecg.")) {
            StringBuilder b = new StringBuilder("{");
            boolean first = true;
            for (Field f : fields(v.getClass())) { if (!first) b.append(", "); first = false; b.append(f.getName()).append('=').append(text(f.get(v))); }
            return b.append('}').toString();
        }
        return v.toString();
    }

    /** Every field of the night, one line each; the mark with its counts per code too. vit (the inputs) as its arrays' hashes. */
    static void night(String k, SleepNight.Night n) throws Exception {
        if (n == null) { line(k, "null"); return; }
        for (Field f : fields(SleepNight.Night.class)) {
            Object v = f.get(n);
            if (f.getName().equals("mark")) {
                byte[] m = (byte[]) v; int[] c = new int[4]; for (byte x : m) if (x >= 0 && x < 4) c[x]++;
                line(k + ".mark.counts", Arrays.toString(c));
            }
            line(k + "." + f.getName(), text(v));
        }
    }

    static void series(String k, SleepNight.Series s) throws Exception {
        if (s == null) { line(k, "null"); return; }
        line(k + ".t0", s.t0); line(k + ".n", s.n);
        line(k + ".hr", text(s.hr)); line(k + ".rmssd", text(s.rmssd)); line(k + ".br", text(s.br)); line(k + ".skin", text(s.skin)); line(k + ".state", text(s.state)); line(k + ".brWrist", text(s.brWrist));
        int nb = 0; for (float x : s.br) if (!Float.isNaN(x)) nb++;
        int nr = 0; for (float x : s.rmssd) if (!Float.isNaN(x)) nr++;
        line(k + ".minutesWithBr", nb); line(k + ".minutesWithRmssd", nr);
    }

    static void texts(String k, SleepNight.Night n) {
        java.text.SimpleDateFormat day = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT), hm = new java.text.SimpleDateFormat("HH:mm", Locale.ROOT);      // digits only (no month or day names that differ between JDKs)
        day.setTimeZone(TimeZone.getTimeZone("UTC")); hm.setTimeZone(TimeZone.getTimeZone("UTC"));
        line(k + ".describe", "\"" + SleepNight.describe(n, day, hm).replace("\n", "\\n") + "\"");
        line(k + ".wakeLine", "\"" + SleepNight.wakeLine(n) + "\"");
        line(k + ".partialNote", "\"" + SleepNight.partialNote(n) + "\"");
        line(k + ".brText", "\"" + SleepNight.brText(n) + "\"");
        line(k + ".brFine", SleepNight.brFine(n));
        line(k + ".settleText", "\"" + SleepNight.settleText(n) + "\"");
        line(k + ".brSplit", "\"" + SleepNight.brSplit(n) + "\"");
        line(k + ".brLabel", "\"" + SleepNight.brLabel(n) + "\"");
        line(k + ".brShare", num(SleepNight.brShare(n)));
        line(k + ".brAsleepWindows", SleepNight.brAsleepWindows(n));
    }

    static void one(String k, Plan p, boolean stager) throws Exception {
        List<byte[]> recs = build(p);
        long first = R18Codec.ts(recs.get(0)), last = R18Codec.ts(recs.get(recs.size() - 1));
        line(k + ".records", recs.size());
        line(k + ".recordsSha", sha16(recsText(recs)));
        SleepNight.Night n = SleepNight.analyse(recs, first, last);
        night(k + ".frame", n);
        if (n == null) return;
        texts(k + ".frame", n);
        series(k + ".series", SleepNight.series(recs, n));
        SleepNight.Night plain = SleepNight.analyse(recs);
        line(k + ".noLogEnds.partialStart", plain.partialStart); line(k + ".noLogEnds.partialEnd", plain.partialEnd); line(k + ".noLogEnds.tstH", num(plain.tstH));
        if (!stager) return;
        SleepStagerV3.Result r = stager(n, p.seed);
        line(k + ".p60.usable", SleepNight.stagerUsable(n, r));
        line(k + ".p60.moved", SleepNight.applyStagerWake(n, r));
        night(k + ".p60", n);
        texts(k + ".p60", n);
        SleepNight.Staged st = SleepNight.staged(n, r);
        if (st == null) { line(k + ".staged", "null"); }
        else {
            line(k + ".staged.secs", text(st.secs)); line(k + ".staged.binStage", text(st.binStage)); line(k + ".staged.binSure", text(st.binSure));
            line(k + ".staged.segs", text(st.r.segs)); line(k + ".staged.blocks", text(st.r.blocks)); line(k + ".staged.stageSecs", text(st.r.stageSecs)); line(k + ".staged.pctOfSleep", text(st.r.pctOfSleep));
        }
        line(k + ".p60.again", SleepNight.applyStagerWake(n, r));            // idempotent
        line(k + ".p60.againTstH", num(n.tstH));
        line(k + ".frameAgain.moved", SleepNight.applyStagerWake(n, null));  // back to the frame
        line(k + ".frameAgain.tstH", num(n.tstH)); line(k + ".frameAgain.wasoMin", num(n.wasoMin)); line(k + ".frameAgain.hrLow5", num(n.hrLow5));
    }

    static String recsText(List<byte[]> recs) { StringBuilder b = new StringBuilder(recs.size() * 250); for (byte[] f : recs) b.append(R18Codec.csv(f)).append('\n'); return b.toString(); }

    /** clusters / naps / gap kinds on the four nights' timeline (one list of records, as the day log holds them) plus a nap the afternoon after N1. */
    static void timeline() throws Exception {
        List<byte[]> all = new ArrayList<>();
        all.addAll(build(n1()));
        Plan nap = new Plan(N1 + 18 * 3600L, 5505L).add(0, 1200, 0, 75, 74, 0, 0).add(1200, 1500, 1, 66, 64, 0, 0).add(1500, 4200, 2, 58, 57, 0, 0).add(4200, 5400, 0, 74, 75, 100, 0);
        nap.spo2 = false;
        all.addAll(build(nap));                                               // 2 Nov 14:00-15:30: a 45-min nap
        all.addAll(build(n2())); all.addAll(build(n3())); all.addAll(build(n4()));
        int ns = 0; long[] sl = new long[all.size()];
        for (byte[] f : all) if (R18Codec.state(f) == 2) sl[ns++] = R18Codec.ts(f);
        long[] sleepTs = Arrays.copyOf(sl, ns);
        SleepNight.GapStates g = SleepNight.gapsOf(all);
        line("timeline.records", all.size()); line("timeline.sleepSeconds", ns);
        List<long[]> cl = SleepNight.clusters(sleepTs, g), cl0 = SleepNight.clusters(sleepTs);
        line("timeline.clusters", text(cl)); line("timeline.clustersNoGaps", text(cl0));
        for (long[] c : cl) line("timeline.nightSized." + c[0], SleepNight.nightSized(c));
        long newest = R18Codec.ts(all.get(all.size() - 1));
        line("timeline.napsAfterN1", text(SleepNight.naps(sleepTs, cl.get(0)[1], newest)));
        line("timeline.napsAfterLast", text(SleepNight.naps(sleepTs, cl.get(cl.size() - 1)[1], newest)));
        for (int i = 0; i + 1 < cl.size(); i++) line("timeline.bridge." + i, SleepNight.bridgeKind(cl.get(i)[1], cl.get(i + 1)[0], g) + " up " + SleepNight.upBridge(cl.get(i)[1], cl.get(i + 1)[0], g));
        // N4's two halves across the 2-h wake
        long[] h = null; for (long[] c : cl) if (c[0] >= N4) { h = c; break; }
        line("timeline.n4cluster", text(h));
        line("timeline.mainCluster.n1", text(main(build(n1())))); line("timeline.mainCluster.n4", text(main(build(n4()))));
    }

    static long[] main(List<byte[]> recs) { long[] ts = new long[recs.size()]; int[] st = new int[ts.length]; for (int i = 0; i < ts.length; i++) { ts[i] = R18Codec.ts(recs.get(i)); st[i] = R18Codec.state(recs.get(i)); } return SleepNight.mainCluster(ts, st); }

    static String dump() throws Exception {
        OUT.setLength(0);
        line("rule.NIGHT_RULE", DayLog.NIGHT_RULE); line("rule.REST_RULE", RhythmData.REST_RULE);
        one("N1", n1(), true);
        one("N2", n2(), true);
        one("N3", n3(), false);
        one("N4", n4(), true);
        timeline();
        return OUT.toString();
    }

    public static void main(String[] args) throws Exception {
        T.suite("NightGoldenTest");
        String got = dump();
        if (System.getProperty("nightgolden.write") != null) {
            File f = T.repo(FILE);
            try (PrintWriter w = new PrintWriter(f, "UTF-8")) { w.print(got); }
            System.out.println("wrote " + got.split("\n").length + " lines to " + f.getPath() + " sha " + UpdateCheckTest.sha(got.getBytes(StandardCharsets.UTF_8)));
            System.exit(0);
        }
        String want = T.text(FILE);
        T.eq("night_golden.txt is the 166f58f dump (SHA-256 pinned; renew both only for a declared night change)", GOLDEN_SHA, UpdateCheckTest.sha(want.getBytes(StandardCharsets.UTF_8)));
        String[] w = want.split("\n", -1), g = got.split("\n", -1);
        int bad = 0;
        for (int i = 0; i < Math.max(w.length, g.length); i++) {
            String a = i < w.length ? w[i] : "(none)", b = i < g.length ? g[i] : "(none)";
            if (!a.equals(b)) { if (bad++ < 40) T.ok("night golden line " + (i + 1) + "\n   want " + a + "\n   got  " + b, false); }
        }
        T.ok("night golden: every line the same (" + w.length + " lines, " + bad + " differ)", bad == 0);
        T.eq("night golden: the dump's SHA-256 = the pinned one", GOLDEN_SHA, UpdateCheckTest.sha(got.getBytes(StandardCharsets.UTF_8)));
        // the fixtures do what they say (so the golden covers these paths)
        List<String> keys = new ArrayList<>(); for (String s : g) keys.add(s);
        int sleepSecs = 0; long bed = (long) val(keys, "N1.frame.bedTs"), end = (long) val(keys, "N1.frame.endTs");
        for (byte[] f : build(n1())) { long t = R18Codec.ts(f); if (t >= bed && t <= end && R18Codec.state(f) == 2) sleepSecs++; }
        T.eq("N1: rule 16 credits the quiet 20-min UP stretch (asleepFrameS - bridgedS - SLEEP seconds = 1,200)", 1200L, (long) (val(keys, "N1.frame.asleepFrameS") - val(keys, "N1.frame.bridgedS")) - sleepSecs);
        T.ok("N1 bridged a hole (bridgedS > 0)", val(keys, "N1.frame.bridgedS") > 0);
        T.ok("N1 resting rate from beat intervals (RHR_RR)", val(keys, "N1.frame.hrLow5Src") == SleepNight.RHR_RR);
        T.ok("N1 breathing found (brWindows > 0) and SpO2 windows (windows > 0)", val(keys, "N1.frame.brWindows") > 0 && val(keys, "N1.frame.windows") > 0);
        T.ok("N1 skin values (skinN >= 600)", val(keys, "N1.frame.skinN") >= 600);
        T.ok("N1 p60 took seconds out", val(keys, "N1.p60.moved") > 0);
        T.ok("N2 partial start, partial end and partial coverage", has(keys, "N2.frame.partialStart = true") && has(keys, "N2.frame.partialEnd = true") && has(keys, "N2.frame.partial = true"));
        T.ok("N3 resting rate from the 1-s rate (RHR_B22), no skin, no breathing", val(keys, "N3.frame.hrLow5Src") == SleepNight.RHR_B22 && has(keys, "N3.frame.skinMedian = NaN") && has(keys, "N3.frame.brMedian = NaN"));
        T.ok("the timeline lists the afternoon nap after N1 (2 Nov 14:25, 45 min)", has(keys, "timeline.napsAfterN1 = [[" + (N1 + 18 * 3600L + 1500) + ", " + (N1 + 18 * 3600L + 4199) + ", 2700]"));
        T.ok("N4: the two 3-h halves across the 2-h wake are one night", has(keys, "timeline.n4cluster = [" + (N4 + 7800) + ", " + (N4 + 37199) + ", 21600]"));
        T.ok("N1: breathing from beats and from wrist movement both counted", val(keys, "N1.frame.brOpticalWindows") > 0 && val(keys, "N1.frame.brWristWindows") > 0);
        T.ok("N2: the hole and the wake leave coverage under 90 % and two 5-min wakes", val(keys, "N2.frame.coveragePct") < SleepNight.PARTIAL_COVER_PCT && val(keys, "N2.frame.woke5") == 2);
        System.exit(T.done());
    }

    static boolean has(List<String> keys, String prefix) { for (String s : keys) if (s.startsWith(prefix)) return true; return false; }
    static double val(List<String> keys, String k) { for (String s : keys) if (s.startsWith(k + " = ")) { try { return Double.parseDouble(s.substring(k.length() + 3)); } catch (NumberFormatException e) { return Double.NaN; } } return Double.NaN; }
}
