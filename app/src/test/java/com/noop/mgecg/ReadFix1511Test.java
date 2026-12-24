package com.noop.mgecg;

// FILE VERSION 0.151.1 (23 Dec 2026): (READFIX) NEW. The late tail, the refill from saved reports, contact in FASTPART, the missed-beat words, the grade word, a stored block longer than its page. Made-up strips only; no recording of a person is used.

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;

public final class ReadFix1511Test {
    private ReadFix1511Test() { }

    public static void main(String[] a) throws Exception {
        T.suite("ReadFix1511Test");
        tail(); refill(); contact(); missed(); grade(); block(); source();
        System.exit(T.done());
    }

    static void tail() throws Exception {
        T.ok("22 Dec 13:13:11: 120 records, then 2: the first stays", EcgTail1511.late(118, 120, 2, false));
        T.ok("the longer second analysis replaces the shorter first", !EcgTail1511.late(55, 60, 122, false));
        T.ok("as long: replaces", !EcgTail1511.late(118, 120, 120, false));
        T.ok("a bit over half: replaces, under half: does not", !EcgTail1511.late(118, 120, 60, false) && EcgTail1511.late(118, 120, 59, false));
        T.ok("held result without a clean second: anything replaces it", !EcgTail1511.late(0, 120, 2, false) && !EcgTail1511.late(0, 0, 0, false));
        T.ok("a short first reading is replaced by a longer short one", !EcgTail1511.late(5, 8, 15, false) && EcgTail1511.late(5, 8, 3, false));
        T.ok("AF-like or irregular in the second is never thrown away", !EcgTail1511.late(500, 600, 200, true));
        T.ok("an old row without its length: its clean seconds count", EcgTail1511.late(43, 0, 3, false) && !EcgTail1511.late(43, 0, 50, false));
        EcgR16Analyzer.Result r = new EcgR16Analyzer.Result(); r.afState = AfScreen.IRREGULAR;
        T.ok("read from the result", !EcgTail1511.late(new int[] { 500, 600 }, 200, r)); r.afState = AfScreen.NOT_AF_LIKE; T.ok("a plain one is a tail", EcgTail1511.late(new int[] { 500, 600 }, 200, r));
        final StringBuffer b = new StringBuffer(); final java.util.concurrent.CountDownLatch in = new java.util.concurrent.CountDownLatch(1);
        Thread x = new Thread(EcgTail1511.inOrder(() -> { in.countDown(); try { Thread.sleep(150); } catch (InterruptedException ignored) { } b.append("reading "); })), y = new Thread(EcgTail1511.inOrder(() -> b.append("tail")));
        x.start(); in.await(); y.start(); x.join(); y.join(); T.eq("the tail waits for its reading", "reading tail", b.toString());
    }

    static String page(double[] x) { EcgR16Analyzer.Result r = EcgSafe151Test.run(x); return EcgReport.html(r, EcgR16Analyzer.stripQuiet(EcgSafe151Test.frames(x)), new EcgReport.Meta()); }
    static double[] even(int s) { return EcgSafe151Test.strip(s, new double[] { 900, 910, 890 }, 0, 4); }

    static void refill() {
        String h = page(even(90)); Map<String, Object> m = EcgRefill1511.fields(h);
        T.ok("a page as the app writes it is read", m != null);
        if (m != null) {
            T.eq("heart rate", 67.0, m.get("hr")); T.eq("word", "Regular", m.get("word")); T.eq("whole length", 90, m.get("records")); T.ok("clean seconds", (Integer) m.get("usableS") >= 80 && (Integer) m.get("usableS") <= 90);
            T.ok("no AF claim either way", Boolean.FALSE.equals(m.get("afLike")) && Boolean.FALSE.equals(m.get("screenRun")) && m.get("afState").equals(AfScreen.INCONCLUSIVE));
            T.ok("gap count and QT are left out", !m.containsKey("intervals") && !m.containsKey("qtMs"));
            T.eq("the list says where it is from", " &middot; Regular (from the saved report)", EcgRefill1511.note((String) m.get("word")));
        }
        T.eq("other rows: nothing added", "", EcgRefill1511.note("")); T.eq("no answer keeps its safety words", " &middot; Not judged (not an all-clear) (from the saved report)", EcgRefill1511.note("Not judged"));
        String af = h.replace("name=\"ecg-rhythm\" content=\"Regular\"", "name=\"ecg-rhythm\" content=\"AF-like pattern\""); m = EcgRefill1511.fields(af);
        T.ok("an AF-like report fills an AF-like row", m != null && Boolean.TRUE.equals(m.get("afLike")) && m.get("afState").equals(AfScreen.AF_LIKE));
        T.ok("no heart rate: nothing", EcgRefill1511.fields(h.replaceFirst("name=\"ecg-hr\" content=\"\\d+\"", "name=\"ecg-hr\" content=\"-\"")) == null);
        T.ok("a guard hid the rate: nothing", EcgRefill1511.fields(h.replaceFirst("<title>", "<meta name=\"ecg-guard\" content=\"part/163\"><title>")) == null);
        T.ok("a tail's own page: nothing", EcgRefill1511.fields("<meta name=\"ecg-hr\" content=\"60\"><meta name=\"ecg-rhythm\" content=\"Regular\"></head>2 of 3 seconds were clean") == null);
        T.ok("no clean seconds on the page: nothing", EcgRefill1511.fields("<meta name=\"ecg-hr\" content=\"60\"><meta name=\"ecg-rhythm\" content=\"Regular\"></head>") == null && EcgRefill1511.fields(null) == null);
        T.ok("only rows with an empty analysis", EcgRefill1511.empty(true, 0) && !EcgRefill1511.empty(true, 43) && !EcgRefill1511.empty(false, 0));
        long[] st = { 1000, 1015, 5000 };
        T.ok("the nearest row within 20 s", EcgRefill1511.rowOf(st, 1003) == 0 && EcgRefill1511.rowOf(st, 1012) == 1 && EcgRefill1511.rowOf(st, 5020) == 2 && EcgRefill1511.rowOf(st, 5021) == -1);
    }

    /** 250 a minute without a quiet stretch. */
    static double[] fast(int secs) { double[] x = new double[secs * 500]; Random r = new Random(3); for (int i = 0; i < x.length; i++) x[i] = 600 * Math.sin(2 * Math.PI * 4.17 * i / 500.0) + 10 * r.nextGaussian(); return x; }
    static List<byte[]> lift(List<byte[]> f, int from, int to) { for (int s = from; s < to; s++) for (int k = 0; k < 500; k++) f.get(s)[34 + 3 * k] &= 0x7F; return f; }

    static void contact() {
        double[] x = fast(60); List<byte[]> f = EcgSafe151Test.frames(x); double[] s = HrGuards.samples(f);
        T.ok("full contact: still caught, and as without the contact check", HrGuards.fastPart(s, 13, Contact1511.off(f)) && HrGuards.fastPart(s, 13));
        T.eq("full contact: the reading says so", HrGuards.T_PART, EcgR16Analyzer.analyse(EcgSafe151Test.frames(x)).hrGuard);
        lift(f, 0, 60); T.ok("no contact at all: not called fast", !HrGuards.fastPart(s, 13, Contact1511.off(f)));
        EcgR16Analyzer.Result r = EcgR16Analyzer.analyse(f); T.ok("its own words stay", r.hrGuard == null && r.usableSeconds == 0 && "Not judged".equals(EcgReport.rhythmTile(r)[0]) && !EcgReport.rhythmTile(r)[1].contains("fast"));
        f = lift(EcgSafe151Test.frames(x), 0, 40); T.ok("contact only in the last 20 s: these are checked", HrGuards.fastPart(s, 13, Contact1511.off(f)));
        f = lift(EcgSafe151Test.frames(x), 0, 60); for (int q = 30; q < 34; q++) for (int k = 0; k < 500; k++) f.get(q)[34 + 3 * k] |= 0x80;
        T.ok("a piece with contact for half of it is checked", HrGuards.fastPart(s, 13, Contact1511.off(f)));
        boolean[] o = new boolean[4000]; Arrays.fill(o, 0, 2000, true); T.ok("half is not 'most'", !Contact1511.none(o, 0, 800)); o[2000] = true; T.ok("more than half is", Contact1511.none(o, 0, 800)); T.ok("no list = contact", !Contact1511.none(null, 0, 800));
    }

    static double[] gaps(int n, int... twice) { double[] g = new double[n]; Random q = new Random(9); for (int i = 0; i < n; i++) g[i] = 900 + 12 * q.nextGaussian(); for (int i : twice) g[i] *= 2; return g; }
    static void missed() {
        T.eq("one long gap", MissedBeat1511.ONE, MissedBeat1511.note(gaps(100, 60), null, false)); T.eq("three", "3" + MissedBeat1511.FEW, MissedBeat1511.note(gaps(100, 20, 50, 80), null, false));
        T.eq("none", "", MissedBeat1511.note(gaps(100), null, false)); T.eq("four are not a few", "", MissedBeat1511.note(gaps(100, 20, 40, 60, 80), null, false));
        boolean[] bad = new boolean[100]; bad[60] = true; T.eq("beside an odd-shaped beat: not said", "", MissedBeat1511.note(gaps(100, 60), bad, false));
        Random q = new Random(4); double[] af = new double[120]; for (int i = 0; i < af.length; i++) af[i] = Math.max(350, 800 * (1 + 0.24 * q.nextGaussian())); af[60] = 1600;
        T.eq("a truly irregular series with a long gap: not explained away", "", MissedBeat1511.note(af, null, true));
        // through the analyser: a beat left out of an even strip
        double[] x = even(110); int at = (int) (0.4 * 500) ; double t = 0.4; double[] g = { 0.9, 0.91, 0.89 }; int k = 0; while (t < 80) t += g[k++ % 3];
        for (int i = (int) ((t - 0.2) * 500); i < (int) ((t + 0.45) * 500); i++) x[i] = x[i % 5 + at + 250];
        EcgR16Analyzer.Result r = EcgSafe151Test.run(x); String[] w = EcgReport.rhythmTile(r);
        T.eq("the long gap is in the reading", 1, MissedBeat1511.doubles(r.rrMs, r.rrBad, new double[2 * r.rrMs.length]));
        T.eq("a beat left out: the sentence is given for it", MissedBeat1511.ONE, MissedBeat1511.note(r));
        String[] in = { "Inconclusive", "Old words.", "var(--amber)" }, out = MissedBeat1511.words(r, in);
        T.ok("word and colour stay, the sentence comes first", out[0].equals(in[0]) && out[2].equals(in[2]) && out[1].equals(MissedBeat1511.ONE + " Old words."));
        for (String s : new String[] { "AF-like pattern", "Regular", "Not judged", "Early beats" }) { String[] y = { s, "z", null }; T.ok(s + ": untouched", MissedBeat1511.words(r, y) == y); }
        T.ok("the reading's own word is one of the four or carries the sentence", !"Inconclusive".equals(w[0]) || w[1].startsWith(MissedBeat1511.ONE));
        T.ok("card", MissedBeat1511.card(r, "Inconclusive").contains(MissedBeat1511.ONE) && MissedBeat1511.card(r, "Regular").isEmpty());
        for (String s : new String[] { MissedBeat1511.ONE, MissedBeat1511.FEW }) T.ok("no long dash", s.indexOf('\u2013') < 0 && s.indexOf('\u2014') < 0);
    }

    static void grade() {
        EcgR16Analyzer.Result r = EcgSafe151Test.run(even(90)); EcgReport.Grade g = EcgReport.grade(r); T.ok("clean: A, Excellent", g.letter == 'A' && g.word.equals("Excellent"));
        r.shapeBlocked = true; EcgReport.Grade n = EcgReport.grade(r); T.ok("signal not clean enough: the letter stays, the word does not say Excellent", n.letter == 'A' && n.word.equals("Mostly clean") && n.fraction == g.fraction);
    }

    static long[] run(long from, int n) { long[] t = new long[n]; for (int i = 0; i < n; i++) t[i] = from + i; return t; }
    static void block() {
        long s = 1700000000L; long[] a = new long[257]; a[0] = s; a[1] = s + 1; System.arraycopy(run(s + 4, 255), 0, a, 2, 255);
        long[] b = StoredBlock1511.block(a, s); T.ok("a start, 3 s apart, then 255 s: one block", b[0] == 257 && b[1] == s + 258);
        T.ok("257 s stored, an 18 s page: offered", StoredBlock1511.offer(257, 18)); T.ok("no page: offered from 30 s", StoredBlock1511.offer(30, 0) && !StoredBlock1511.offer(29, 0));
        T.ok("little more than the page: not offered", !StoredBlock1511.offer(40, 18) && !StoredBlock1511.offer(200, 122));
        long[] c = Arrays.copyOf(run(s, 20), 40); System.arraycopy(run(s + 60, 20), 0, c, 20, 20); T.eq("a hole ends it", 20L, StoredBlock1511.block(c, s)[0]);
        T.eq("a block that begins later is another reading", 0L, StoredBlock1511.block(run(s + 11, 100), s)[0]); T.eq("seconds before the start do not count", 95L, StoredBlock1511.block(run(s - 5, 100), s)[0]);
        T.eq("page length", 18, StoredBlock1511.seconds("x 11 of 18 seconds were clean")); T.eq("none", 0, StoredBlock1511.seconds("x"));
        java.util.TreeMap<Long, StoredReading.Sess> m = new java.util.TreeMap<>(); for (int i = 0; i < 20; i++) { StoredReading.Sess q = new StoredReading.Sess(); q.start = s + 1000L * i; q.stop = q.start + (i % 2 == 0 ? 5 : 120); m.put(q.start, q); }
        java.util.Set<Long> w = StoredBlock1511.newest(m); T.ok("the newest six short ones", w.size() == 6 && w.contains(s + 18000) && w.contains(s + 8000) && !w.contains(s + 6000) && !w.contains(s + 19000));
    }

    static void source() throws Exception {
        String s = "app/src/main/java/com/noop/mgecg/", m = T.text(s + "MainActivity.java");
        int run = m.indexOf("private void runStoredEcgAnalysis(final long startUnix"), held = m.indexOf("EcgTail1511.held(this, startUnix)", run), an = m.indexOf("r0 = EcgR16Analyzer.analyse(mine)", run), late = m.indexOf("if (r != null && EcgTail1511.late(held1511, mine.size(), r))", run),
                save = m.indexOf("try { saveEcgHistoryEntry(r, startUnix, stopUnix); }", run), card = m.indexOf("SafeWords151.card(r)", run);
        T.ok("the tail is known before the row, the card and the report are written", run > 0 && run < held && held < an && an < late && late < save && save < card);
        T.ok("a tail saves the strap's verdict only and ends there", m.contains("saveEcgHistoryEntry(null, startUnix, stopUnix); return; }"));
        String f = T.text(s + "EcgRefill1511.java"); T.ok("the refill never removes a row", !f.contains(".remove(") && !f.contains("delete"));
        T.ok("both guards for the refill: once, and only empty rows under the lock", f.contains("putBoolean(DONE, true)") && f.indexOf("synchronized (lock)") < f.lastIndexOf("!empty("));
    }
}
