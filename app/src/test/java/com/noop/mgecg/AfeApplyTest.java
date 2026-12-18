package com.noop.mgecg;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** 0.144.0 AFEAPPLY: optical settings asked (R18 gain word) against used (R20 header), on SYNTHETIC records only. Off the repository (17 Dec, the data pack's 628 readings) the
 *  class flagged the same 22 readings as agent deepdecode's script (A 24 Oct 4, 5 Dec 13, 6 Dec 5); n / bad / longest run equal on 618 of 626 (the 8 others: the previous-second
 *  tolerance taken by record index, and two duplicate record indices). */
public final class AfeApplyTest {
    private AfeApplyTest() {}

    static final String SRC = "app/src/main/java/com/noop/mgecg/";
    static final long T0 = 1797000000L, I0 = 500000L;

    static void put32(byte[] f, int o, long v) { for (int k = 0; k < 4; k++) f[o + k] = (byte) (v >>> (8 * k)); }
    static void put16(byte[] f, int o, int v) { f[o] = (byte) v; f[o + 1] = (byte) (v >>> 8); }

    /** R18: LED step (byte 76 low nibble), offsets A / B (byte 75 bits 4-5 / 6-7). */
    static byte[] r18(int k, int step, int oa, int ob) {
        byte[] f = new byte[124]; f[8] = 47; f[9] = 18; put32(f, 11, I0 + k); put32(f, 15, T0 + k);
        f[75] = (byte) (((oa & 3) << 4) | ((ob & 3) << 6)); f[76] = (byte) (step & 0x0F); return f;
    }
    /** R20: applied green current (0.01 mA) @28, offsets @38 / @45 (0.01 uA), 50 green samples, blocks 3 / 4 sampling. */
    static byte[] r20(int k, int curr, int oa, int ob) {
        byte[] f = new byte[2140]; f[8] = 47; f[9] = 20; put32(f, 11, I0 + k); put32(f, 15, T0 + k);
        put16(f, 28, curr); put16(f, 38, oa); put16(f, 45, ob); f[26] = 50; f[1292] = 50; f[1714] = 50; return f;
    }
    /** n seconds asking step 11 (33.5 mA), offsets 2 / 1; bad seconds use 11.5 mA, offsets 0 / 1 (the 5 Dec kind). */
    static List<byte[]> reading(int n, int... badAt) {
        List<byte[]> r = new ArrayList<>();
        for (int k = 0; k < n; k++) {
            boolean bad = false; for (int b : badAt) bad |= b == k;
            r.add(r18(k, 11, 2, 1));
            r.add(bad ? r20(k, 1150, 0, 800) : r20(k, 3350, 1600, 800));
        }
        return r;
    }

    public static void main(String[] a) throws Exception {
        T.suite("AfeApplyTest");
        T.eq("LED step table (0.01 mA)", "900,1150,1400,1750,2200,2750,3350", join(AfeApply.LED_STEP_CURRENT));
        T.eq("step 5 -> 9.00 mA, 11 -> 33.50 mA, 12 / 4 -> none", "900/3350/-1/-1", AfeApply.ledCurrent(5) + "/" + AfeApply.ledCurrent(11) + "/" + AfeApply.ledCurrent(12) + "/" + AfeApply.ledCurrent(4));

        AfeApply.Result ok = AfeApply.check(reading(40));
        T.eq("all matching: OK, 40 frames, 0 bad", "1/40/0/0", ok.verdict + "/" + ok.n + "/" + ok.bad + "/" + ok.longestRun);
        T.eq("all matching: the pair text (asked / used)", "green 33.5 / 33.5 mA, offset A 2/2, B 1/1", ok.pair());
        T.eq("row value yes", "yes", AfeApply.rowValue(ok));

        AfeApply.Result two = AfeApply.check(reading(40, 5, 20));
        T.eq("two isolated bad seconds: still OK (longest run 1)", "1/2/1", two.verdict + "/" + two.bad + "/" + two.longestRun);
        AfeApply.Result run2 = AfeApply.check(reading(40, 5, 6));
        T.eq("two bad in a row: OK (flag needs 3)", "1/2", run2.verdict + "/" + run2.longestRun);
        AfeApply.Result run3 = AfeApply.check(reading(40, 5, 6, 7));
        T.eq("three bad in a row: NOT_APPLYING", "2/3/3", run3.verdict + "/" + run3.bad + "/" + run3.longestRun);
        T.eq("NOT_APPLYING: the newest bad frame's pair", "green 33.5 / 11.5 mA, offset A 2/0, B 1/1", run3.pair());
        T.eq("row value NO", "NO", AfeApply.rowValue(run3));
        int[] all = new int[40]; for (int k = 0; k < 40; k++) all[k] = k;
        AfeApply.Result every = AfeApply.check(reading(40, all));
        T.eq("every frame bad (the 22 readings' kind)", "2/40/40", every.verdict + "/" + every.bad + "/" + every.longestRun);

        // one second late: the chip applies a change the next second (applied = the previous second's request) -> not bad
        List<byte[]> late = new ArrayList<>();
        for (int k = 0; k < 20; k++) { late.add(r18(k, k < 10 ? 11 : 9, 2, 1)); late.add(r20(k, k <= 10 ? 3350 : 2200, 1600, 800)); }
        AfeApply.Result lt = AfeApply.check(late);
        T.eq("a change applied one second late: no bad frame", "1/0", lt.verdict + "/" + lt.bad);
        List<byte[]> late2 = new ArrayList<>();
        for (int k = 0; k < 20; k++) { late2.add(r18(k, k < 10 ? 11 : 9, 2, 1)); late2.add(r20(k, k <= 12 ? 3350 : 2200, 1600, 800)); }
        T.eq("... three seconds late: 2 bad (seconds 11, 12)", 2, AfeApply.check(late2).bad);

        // asked step with no table value (12 = green off request) is bad; offsets alone count too
        List<byte[]> s12 = new ArrayList<>(); for (int k = 0; k < 5; k++) { s12.add(r18(k, 12, 0, 0)); byte[] f = r20(k, 1750, 0, 0); f[26] = 0; s12.add(f); }
        AfeApply.Result g = AfeApply.check(s12);
        T.eq("step 12 asked: every frame bad, green off counted", "2/5/5", g.verdict + "/" + g.bad + "/" + g.greenOff);
        T.eq("step 12: '?' for the asked current", "green ? / 17.5 mA, offset A 0/0, B 0/0", g.pair());
        List<byte[]> off = new ArrayList<>(); for (int k = 0; k < 6; k++) { off.add(r18(k, 11, 2, 1)); off.add(r20(k, 3350, 1600, k >= 2 ? 1600 : 800)); }
        T.eq("offset B used 2 where 1 was asked (4 s in a row): NOT_APPLYING", "2/4", AfeApply.check(off).verdict + "/" + AfeApply.check(off).bad);
        List<byte[]> notStep = new ArrayList<>(); for (int k = 0; k < 4; k++) { notStep.add(r18(k, 11, 2, 1)); notStep.add(r20(k, 3350, 1700, 800)); }
        AfeApply.Result ns = AfeApply.check(notStep);
        T.eq("an applied offset that is not a whole step: bad, shown '?'", "4/green 33.5 / 33.5 mA, offset A 2/?, B 1/1", ns.bad + "/" + ns.pair());

        // joins, order, odd input
        List<byte[]> mixed = reading(30, 10, 11, 12); Collections.reverse(mixed);
        T.eq("any order: the same result", "2/3/3", AfeApply.check(mixed).verdict + "/" + AfeApply.check(mixed).bad + "/" + AfeApply.check(mixed).longestRun);
        List<byte[]> noTwin = reading(10); for (int k = 0; k < 10; k++) noTwin.add(r20(100 + k, 1, 1, 1));
        T.eq("R20 frames without an R18 twin are skipped", "1/10/0", AfeApply.check(noTwin).verdict + "/" + AfeApply.check(noTwin).n + "/" + AfeApply.check(noTwin).bad);
        T.eq("2 joined frames: not enough", AfeApply.NOT_ENOUGH, AfeApply.check(reading(2)).verdict);
        T.eq("row value: not enough frames", "not enough frames", AfeApply.rowValue(AfeApply.check(reading(2))));
        T.eq("null: not enough", AfeApply.NOT_ENOUGH, AfeApply.check(null).verdict);
        List<byte[]> junk = new ArrayList<>(); junk.add(null); junk.add(new byte[3]); junk.add(new byte[2140]); junk.add(new byte[124]);
        boolean threw = false; try { AfeApply.check(junk); } catch (Throwable t) { threw = true; }
        T.ok("null / short / zero records: no throw", !threw);
        List<byte[]> other = reading(10); byte[] r21 = new byte[1244]; r21[9] = 21; put32(r21, 11, I0); other.add(r21);
        T.eq("other layouts ignored", 10, AfeApply.check(other).n);

        // in memory only; the row's words
        AfeApply.clearNewest();
        T.eq("nothing analysed yet: row value", "not checked yet", AfeApply.rowValue());
        T.ok("nothing analysed yet: note says so (nothing is stored)", AfeApply.rowNote().contains("nothing is stored") && AfeApply.rowNote().contains("no reading analysed since the app started"));
        AfeApply.note(T0, AfeApply.check(new ArrayList<byte[]>()));
        T.eq("a reading with no optical records does not replace the newest", "not checked yet", AfeApply.rowValue());
        AfeApply.note(T0, run3);
        T.eq("newest kept: NO", "NO", AfeApply.rowValue());
        T.ok("note: counts, run, pair (" + AfeApply.rowNote() + ")", AfeApply.rowNote().contains("3 of 40 s did not match (longest run 3 s); green 33.5 / 11.5 mA, offset A 2/0, B 1/1 (asked / used)."));
        AfeApply.note(T0 + 60, ok);
        T.ok("note when OK", AfeApply.rowValue().equals("yes") && AfeApply.rowNote().contains("0 of 40 s did not match; green 33.5 / 33.5 mA"));
        T.ok("note: green off", AfeApply.rowNote(g, T0).contains("Green LED off in 5 s"));
        AfeApply.clearNewest();

        // hooks and FREEZE (source)
        String aux = T.text(SRC + "EcgAux.java"), sd = T.text(SRC + "StrapData.java"), aa = T.text(SRC + "AfeApply.java");
        T.ok("EcgAux.attach0: one tagged try / catch line before the R18 laying", aux.contains("        try { AfeApply.note(s.startUnix, AfeApply.check(recs)); } catch (Throwable ignored) { }      // 0.144.0 AFEAPPLY") && aux.indexOf("AfeApply.check(recs)") < aux.indexOf("anyO = StrapDecode.attachR18(s, recs);"));
        T.eq("StrapData: the one row, after the sensor chip row", 1, count(sd, "\"Optical settings applied\""));
        String code = aa.replaceAll("(?m)^\\s*//.*$", "");
        for (String bad : new String[] { "android.", "Gatt", "writeCharacteristic", "execSQL", "insert", "SharedPreferences", "putString", "ReadingNotes", "java.io", "sendCommand", "Protocol.", "MainActivity" })
            T.ok("AfeApply.java holds no '" + bad + "' (pure, display only, nothing stored or sent)", !code.contains(bad));
        System.exit(T.done());
    }

    static String join(int[] v) { StringBuilder b = new StringBuilder(); for (int i = 0; i < v.length; i++) b.append(i > 0 ? "," : "").append(v[i]); return b.toString(); }
    static int count(String s, String sub) { int n = 0; for (int i = s.indexOf(sub); i >= 0; i = s.indexOf(sub, i + 1)) n++; return n; }
}
