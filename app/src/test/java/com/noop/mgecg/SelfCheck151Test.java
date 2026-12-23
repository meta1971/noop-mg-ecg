package com.noop.mgecg;

// FILE VERSION 0.151.0 (23 Dec 2026): (MGLAB) NEW. The self-check: the pack reader's refusals and the run (stop, resume, torn line, another version) on a tiny synthetic pack; the real pack's
// pin and labels; the reference file belongs to this version and this analyser (4 of the 200 recordings run here; all 200: MglRefTool); counts, words, comparison, waiting rules, grid, trace; the
// sources: own process, started only by a tap, nothing of his read or written.

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class SelfCheck151Test {
    private SelfCheck151Test() {}
    static final String SRC = "app/src/main/java/com/noop/mgecg/", H = "id,source_record,start_sample,fs,n,gain_per_mV,baseline,label,byte_offset,ref_word,ref_hr\n";

    static byte[] zip(Object... o) throws Exception { ByteArrayOutputStream b = new ByteArrayOutputStream(); try (java.util.zip.ZipOutputStream z = new java.util.zip.ZipOutputStream(b)) { for (int i = 0; i < o.length; i += 2) { z.putNextEntry(new java.util.zip.ZipEntry((String) o[i])); z.write((byte[]) o[i + 1]); z.closeEntry(); } } return b.toByteArray(); }
    static byte[] pk(String idx, byte[] sig) throws Exception {
        MessageDigest d = MessageDigest.getInstance("SHA-256"); byte[] i = idx.getBytes("UTF-8");
        return zip("pack.json", ("{\"format\": 1,\n\"ref_app\": \"0.1.0\",\n\"index.csv\": \"" + MglPack.hex(d.digest(i)) + "\", \"signals.i16\": \"" + MglPack.hex(d.digest(sig)) + "\"}").getBytes("UTF-8"), "index.csv", i, "signals.i16", sig);
    }
    static MglPack open(byte[] b) throws IOException { return MglPack.open(new ByteArrayInputStream(b), b.length); }
    static void bad(String what, String why, byte[] b) {
        String got; try { open(b); got = "accepted"; } catch (IOException e) { got = e.getMessage(); } catch (Throwable t) { got = "crash " + t; }
        T.ok("refused: " + what + " [" + got + "]", got != null && got.contains(why));
    }
    /** Synthetic beats at 200 a second, 1000 counts a mV: R wave, small T, one beat every rr seconds (jitter = uneven). */
    static byte[] beats(int fs, int secs, double rr, double jitter, long seed) {
        java.util.Random r = new java.util.Random(seed); double[] x = new double[fs * secs];
        for (double t = 0.5; t < secs; t += rr * (1 + jitter * (r.nextDouble() - 0.5))) for (int i = 0; i < x.length; i++) { double u = i / (double) fs - t; if (u > -0.3 && u < 0.6) x[i] += 1.0 * Math.exp(-u * u / (2 * 0.012 * 0.012)) + 0.2 * Math.exp(-(u - 0.28) * (u - 0.28) / (2 * 0.04 * 0.04)) + 0.1 * Math.exp(-(u + 0.16) * (u + 0.16) / (2 * 0.02 * 0.02)); }
        byte[] b = new byte[2 * x.length]; for (int i = 0; i < x.length; i++) { int v = (int) Math.round(1000 * x[i] + 5 * r.nextGaussian()); b[2 * i] = (byte) v; b[2 * i + 1] = (byte) (v >> 8); }
        return b;
    }
    static String bytes(File f) throws Exception { return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8); }

    public static void main(String[] args) throws Exception {
        T.suite("SelfCheck151Test");

        // 1 the reader
        byte[] s = new byte[2 * 10000]; String ok = "A1,r,0,200,10000,100,0,x,0,,\n";
        T.eq("a small pack opens", 1, open(pk(H + ok, s)).recs.size());
        byte[] good = pk(H + ok, s);
        bad("cut off", "", Arrays.copyOf(good, good.length / 2)); bad("not a zip", "not complete", new byte[] { 1, 2, 3 });
        bad("another path", "unexpected file", zip("pack.json", "{}".getBytes(), "../x", s)); bad("no signals", "not complete", zip("pack.json", "{}".getBytes(), "index.csv", H.getBytes()));
        bad("wrong hash", "damaged", zip("pack.json", "{\"format\": 1,}".getBytes(), "index.csv", (H + ok).getBytes(), "signals.i16", s));
        bad("gain 0", "scale", pk(H + "A1,r,0,200,10000,0,0,x,0,,\n", s)); bad("gain NaN", "scale", pk(H + "A1,r,0,200,10000,NaN,0,x,0,,\n", s)); bad("too long", "match", pk(H + "A1,r,0,200,99999,100,0,x,0,,\n", s));
        bad("offset", "match", pk(H + "A1,r,0,200,10000,100,0,x,2,,\n", s)); bad("letters", "number", pk(H + "A1,r,0,2x0,10000,100,0,x,0,,\n", s)); bad("name", "name", pk(H + "../a,r,0,200,10000,100,0,x,0,,\n", s));
        { String m = ""; try { MglPack.open(new ByteArrayInputStream(good), 10L << 30); } catch (IOException e) { m = e.getMessage(); } T.ok("refused by its size before reading", m.contains("64 MB")); }
        { String m = ""; try { MglPack.openPinned(good, good.length, SelfCheckModel.ASSET_SHA256); } catch (IOException e) { m = e.getMessage(); } T.ok("openPinned: another SHA-256 is refused", m.contains("damaged")); }

        // 2 the run on a synthetic pack: stop, torn line, resume, another head
        int n = 4, len = 200 * 30; ByteArrayOutputStream sig = new ByteArrayOutputStream(); StringBuilder idx = new StringBuilder(H);
        for (int i = 0; i < n; i++) { idx.append("T").append(i).append(",synth,0,200,").append(len).append(",1000,0,").append(i < 2 ? "AF" : "not AF").append(",").append(sig.size()).append(",Regular,75.00\n"); sig.write(beats(200, 30, 0.8, i < 2 ? 0.6 : 0, i)); }
        MglPack p = open(pk(idx.toString(), sig.toByteArray())); File dir = Files.createTempDirectory("mgl").toFile(), one = new File(dir, "one"), two = new File(dir, "two");
        T.near("microvolts from counts", 1000.0, max(p.uv(p.recs.get(2))), 60.0);
        T.eq("to 500 a second: 30 s", 15000, MglFrames.to500(p.uv(p.recs.get(0)), 200).length);
        T.ok("a whole run is complete", MglRun.run(p, "0.1.0 1 " + p.sha8 + " run 1", one, null)); Map<String, MglRun.Ans> whole = MglRun.read(one);
        T.eq("four answers", 4, whole.size()); T.ok("no recording failed", !bytes(one).contains("ERR "));
        T.near("an even beat every 0.8 s reads 75", 75.0, whole.get("T2").hr, 1.0); T.ok("the uneven ones are not Regular", !"Regular".equals(whole.get("T0").word));
        String head = "0.1.0 1 " + p.sha8 + " run 1"; final int[] c = { 0 };
        T.ok("stopped after two", !MglRun.run(p, head, two, new MglRun.Gate() { @Override public boolean go() { return c[0]++ < 2; } })); T.eq("two answers kept", 2, MglRun.read(two).size());
        try (FileOutputStream f = new FileOutputStream(two, true)) { f.write("T2\tRegu".getBytes()); }
        T.eq("a torn last line is not an answer", 2, MglRun.read(two).size());
        T.ok("resumed to the end", MglRun.run(p, head, two, null)); T.eq("stopped and resumed = run at once, byte for byte", bytes(one), bytes(two));
        final int[] c2 = { 0 }; MglRun.run(p, "0.2.0 2 " + p.sha8 + " run 1", two, new MglRun.Gate() { @Override public boolean go() { return c2[0]++ < 1; } });
        T.eq("another version starts afresh: no answer is carried over", 1, MglRun.read(two).size()); T.eq("its head", "0.2.0 2 " + p.sha8 + " run 1", MglRun.head(two)); T.eq("no head without a file", "", MglRun.head(new File(dir, "none")));

        // 3 the pack in the app
        byte[] a = Files.readAllBytes(T.repo(MglRefTool.ASSETS + SelfCheckModel.ASSET).toPath()); MglPack r = MglPack.openPinned(a, SelfCheckModel.ASSET_BYTES, SelfCheckModel.ASSET_SHA256);
        SelfCheckModel.Counts k0 = SelfCheckModel.count(r, SelfCheckModel.packRef(r));
        T.ok("200 recordings, 100 AF, 100 not AF, all with 0.150.0's answer", k0.all == 200 && k0.af == 100 && k0.notAf == 100 && k0.complete());
        T.eq("0.150.0: 87 AF-like, 9 open, 4 missed; 4 false alarms, 25 open, 71 quiet", "87 9 4 4 25 71", k0.found + " " + k0.afOpen + " " + k0.missed + " " + k0.falseAlarm + " " + k0.notOpen + " " + k0.quiet);
        T.eq("source line", "SHDB-AF 1.0.1, PhysioNet|10.13026/10mk-y852|ODC-By 1.0|60-second windows cut out, first lead only|0.150.0", r.field("source") + "|" + r.field("doi") + "|" + r.field("licence") + "|" + r.field("changes") + "|" + r.field("ref_app"));

        // 4 the reference file: this version, this pack, this analyser
        String rt = T.text(MglRefTool.ASSETS + SelfCheckModel.REF_ASSET), rh = rt.substring(2, rt.indexOf('\n')); Map<String, MglRun.Ans> ref = MglRun.parse(rt);
        java.util.regex.Matcher v = java.util.regex.Pattern.compile("'([0-9.]+)-pro'").matcher(T.text("app/build.gradle")); T.ok("version found", v.find());
        T.eq("af200_ref.tsv is of this version (else run MglRefTool)", v.group(1), SelfCheckModel.headVersion(rh)); T.ok("and of this pack, all 200", SelfCheckModel.samePack(rh, r.sha8) && SelfCheckModel.count(r, ref).complete());
        for (int i : new int[] { 1, 50, 120, 199 }) { MglPack.Rec q = r.recs.get(i); MglRun.Ans x = MglRun.answer(r, q), w = ref.get(q.id); T.ok(q.id + ": the analyser answers as af200_ref.tsv says (else the analyser changed: run MglRefTool), " + w.word + " / " + x.word, MglRun.same(x, w.word, w.hr)); }

        // 5 what an answer counts as
        T.eq("AF: AF-like / open / not judged / error / Regular / Early beats / unknown word", "1 2 2 2 3 3 3", kinds("AF"));
        T.eq("not AF: the same words", "4 2 2 2 5 5 5", kinds("not AF")); T.eq("no answer yet", SelfCheckModel.NONE, SelfCheckModel.kind("AF", null));
        Map<String, MglRun.Ans> m = new HashMap<>(); m.put("T0", new MglRun.Ans("T0", "ERR OutOfMemoryError", Double.NaN)); SelfCheckModel.Counts k = SelfCheckModel.count(p, m);
        T.ok("a failed recording is counted and left open, and the run is not complete", k.done == 1 && k.failed == 1 && k.afOpen == 1 && !k.complete()); T.eq("its word", "Could not be run", SelfCheckModel.word(m.get("T0")));

        // 6 the comparison
        Map<String, MglRun.Ans> now = new HashMap<>(whole); T.eq("same answers", 0, SelfCheckModel.changes(p, whole, now).size());
        now.put("T2", new MglRun.Ans("T2", "Regular", whole.get("T2").hr + 0.4)); T.eq("under half a beat is the same", 0, SelfCheckModel.changes(p, whole, now).size());
        now.put("T2", new MglRun.Ans("T2", "Regular", 90)); now.put("T3", new MglRun.Ans("T3", "AF-like pattern", Double.NaN)); List<SelfCheckModel.Change> l = SelfCheckModel.changes(p, whole, now); T.eq("two changes", 2, l.size());
        T.ok("the line says the word before and after", SelfCheckModel.changeLine(p, l.get(1)).equals("T3, doctors: no AF\nBefore: Regular, 75 bpm. Now: AF-like pattern, no rate"));
        now.remove("T1"); T.eq("a missing answer is a difference", 3, SelfCheckModel.changes(p, whole, now).size());
        T.eq("head line, same", "Same answers as version 0.150.0", SelfCheckModel.compareHead(0, 200, "0.150.0")); T.eq("head line, one", "1 of 200 answer differs from version 0.150.0", SelfCheckModel.compareHead(1, 200, "0.150.0")); T.eq("head line, more", "3 of 200 answers differ from version 0.150.0", SelfCheckModel.compareHead(3, 200, "0.150.0"));

        // 7 files, versions, runs
        T.eq("version of copy B", "0.151.0", SelfCheckModel.shortVersion("0.151.0-pro-B")); T.eq("no suffix", "ci", SelfCheckModel.shortVersion("ci"));
        String h1 = SelfCheckModel.headOf("0.151.0", 276, "abcd1234", 1);
        T.eq("first run", h1, SelfCheckModel.nextHead("", false, "0.151.0", 276, "abcd1234")); T.eq("an unfinished run goes on", h1, SelfCheckModel.nextHead(h1, false, "0.151.0", 276, "abcd1234"));
        T.eq("a finished one starts run 2", SelfCheckModel.headOf("0.151.0", 276, "abcd1234", 2), SelfCheckModel.nextHead(h1, true, "0.151.0", 276, "abcd1234")); T.ok("another pack does not go on", !h1.equals(SelfCheckModel.nextHead(h1, false, "0.151.0", 276, "ffff0000")));
        T.eq("older results, newest first", "[check_275.tsv, check_99.tsv]", Arrays.toString(SelfCheckModel.olderFirst(new String[] { "check_99.tsv", "check_276.tsv", "check_275.tsv", "check_277.tsv", "check_275.tsv.part", "x" }, 276)));
        T.eq("only its own names", -1, SelfCheckModel.codeOf("../check_1.tsv")); T.eq("no folder yet", 0, SelfCheckModel.olderFirst(null, 276).length);

        // 8 when it waits
        T.eq("free", "", SelfCheckModel.waitFor("", 80, 30, false)); T.eq("nothing known: free", "", SelfCheckModel.waitFor("", -1, Double.NaN, false));
        T.eq("a reading comes first", "Waiting: an ECG reading is running.", SelfCheckModel.waitFor("an ECG reading is running", 80, 30, false));
        T.ok("battery 19 waits, 20 runs", !SelfCheckModel.waitFor("", 19, 30, false).isEmpty() && SelfCheckModel.waitFor("", 20, 30, false).isEmpty());
        T.ok("40 C waits; once warm, it stays so down to 38", !SelfCheckModel.waitFor("", 80, 40, false).isEmpty() && SelfCheckModel.waitFor("", 80, 39, false).isEmpty() && !SelfCheckModel.waitFor("", 80, 39, true).isEmpty() && SelfCheckModel.waitFor("", 80, 37.9, true).isEmpty());
        T.ok("the word the watcher keeps the warm state by", SelfCheckModel.waitFor("", 80, 41, false).contains("warm"));

        // 9 grid and trace
        T.eq("tap: first mark", 0, SelfCheckModel.hit(5, 5, 300, 30, 100)); T.eq("tap: second row, third mark", 12, SelfCheckModel.hit(75, 45, 300, 30, 100)); T.eq("tap: last", 99, SelfCheckModel.hit(299, 299, 300, 30, 100));
        T.ok("tap outside", SelfCheckModel.hit(300, 5, 300, 30, 100) == -1 && SelfCheckModel.hit(5, 301, 300, 30, 100) == -1 && SelfCheckModel.hit(-1, 5, 300, 30, 100) == -1 && SelfCheckModel.hit(5, 5, 0, 30, 100) == -1);
        double[] d = new double[2000]; Arrays.fill(d, 5000); d[1000] = 6000; float[] y = SelfCheckModel.trace(d, 200);
        T.near("trace: a constant offset goes", 0, y[0], 0.01); T.near("trace: a peak stays", 1000, y[1000], 10); T.near("trace: one spike does not set the height", 200, SelfCheckModel.half(y), 1); T.near("trace: empty", 200, SelfCheckModel.half(new float[0]), 0);

        // 10 the sources
        String sv = NoDeleteGuardTest.codeOf(T.text(SRC + "SelfCheckService.java")), sc = NoDeleteGuardTest.codeOf(T.text(SRC + "SelfCheck.java")), ac = NoDeleteGuardTest.codeOf(T.text(SRC + "SelfCheckActivity.java")), all = sv + sc + ac + NoDeleteGuardTest.codeOf(T.text(SRC + "SelfCheckModel.java")) + NoDeleteGuardTest.codeOf(T.text(SRC + "MglRun.java"));
        String man = T.text("app/src/main/AndroidManifest.xml");
        T.ok("the run has its own process, not exported", java.util.regex.Pattern.compile("android:name=\"\\.SelfCheckService\"\\s+android:process=\":check\"\\s+android:exported=\"false\"").matcher(man).find());
        T.ok("the service sets up nothing of the app (no appCtx, no preferences, no database, no MainActivity)", !sv.contains("appCtx") && !sv.contains("SharedPreferences") && !sv.contains("DayLog") && !sv.contains("MainActivity"));
        T.ok("the analyser runs only in the service", !sc.contains("MglRun.run(") && !ac.contains("MglRun.run(") && !sc.contains(".analyse(") && !ac.contains(".analyse(") && sv.contains("MglRun.run("));
        T.ok("nothing is published to his readings, usual or trends", !all.contains("BaselineStore") && !all.contains("PooledSegments") && !all.contains("saveReportFile") && !all.contains("SQLite") && !all.contains("SharedPreferences"));
        int starts = 0; for (File f : T.repo(SRC).listFiles()) if (f.getName().endsWith(".java")) { String t = NoDeleteGuardTest.codeOf(bytes(f)); starts += t.split("SelfCheck\\.start\\(", -1).length - 1; if (!f.getName().equals("SelfCheck.java")) T.ok(f.getName() + " does not bind the service", !t.contains("SelfCheckService.class")); }
        T.eq("started in one place: his tap", 1, starts); T.ok("that place is a button", ac.contains("new View.OnClickListener() { @Override public void onClick(View x) { x.setEnabled(false); SelfCheck.start("));
        T.ok("both sentences are shown", ac.contains("SelfCheckModel.NOT_YOURS") && ac.contains("SelfCheckModel.COUNTS_NOTE"));
        java.util.regex.Matcher q = java.util.regex.Pattern.compile("\"([^\"]*)\"").matcher(all); String banned = "";
        while (q.find()) if (q.group(1).matches("(?i).*\\b(safe|passed|normal|healthy|accurate|accuracy)\\b.*") || q.group(1).contains("\u2014")) banned += "[" + q.group(1) + "]";
        T.eq("no comforting word and no long dash in any text", "", banned);
        String mb = T.text(SRC + "MainActivity.java"); mb = mb.substring(mb.indexOf("// 0.151.0 MGLAB begin"), mb.indexOf("// 0.151.0 MGLAB end"));
        mb = NoDeleteGuardTest.codeOf(mb);
        T.ok("busy151 asks for a reading, a lead run, a pull and a probe", mb.contains("LeadRun.active()") && mb.contains("m.ecgSessionRunning") && mb.contains("m.pullAckActive") && mb.contains("WindowProbe.active()"));
        T.ok("busy151 reads flags only: no send, no write, sets no field", !mb.contains("send") && !mb.contains("write") && !java.util.regex.Pattern.compile("m\\.[A-Za-z]+\\s*=[^=]").matcher(mb).find());
        System.exit(T.done());
    }
    static double max(double[] x) { double m = Double.NEGATIVE_INFINITY; for (double v : x) m = Math.max(m, v); return m; }
    static String kinds(String label) {
        StringBuilder b = new StringBuilder();
        for (String w : new String[] { "AF-like pattern", "Inconclusive", "Not judged", "ERR X", "Regular", "Early beats", "Something new" }) b.append(b.length() == 0 ? "" : " ").append(SelfCheckModel.kind(label, new MglRun.Ans("a", w, 70)));
        return b.toString();
    }
}
