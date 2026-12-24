package com.noop.mgecg;

// FILE VERSION 0.153.0 (24 Dec 2026): (BODYTEACH) what he wears comes first and everything he wears sending goes on by itself; teaching has its own test (BodyTeach1530Test).
// FILE VERSION 0.153.0 (24 Dec 2026): (BODYFIX) Use it works at once; the licence text; the page's clock.
// FILE VERSION 0.153.0 (24 Dec 2026): (BODYVIEW) the page 'My body, live' without a phone: the steps (BodyFlow), the plain figure (BodyStick), the export files (BodyTests), the page's text, the entries. All data made up.
//   With -Dbody.out=<folder> every panel is also written there as JSON, to be looked at in a browser.

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

public final class BodyView1520Test {
    private BodyView1520Test() { }
    static final String SRC = "app/src/main/java/com/noop/mgecg/";

    /** Writes down what the flow asks for. */
    static final class Log implements BodyFlow.Out {
        final List<String> l = new ArrayList<>(); boolean voice;
        @Override public void ctrl(String op, long s) { l.add("ctrl " + op + " " + s); }
        @Override public void calib(long now, boolean fresh) { l.add("calib " + now + (fresh ? " fresh" : "")); }
        @Override public boolean say(String w) { l.add("say " + w); return voice; }
        @Override public void beep(boolean end) { l.add(end ? "beep2" : "beep"); }
        @Override public void picture(String w) { l.add("picture " + w); }
        @Override public void tuned(String t) { l.add("tuned " + t); }
        @Override public void wear(String w) { l.add("wear " + w); }
        @Override public void worn(String w) { l.add("worn " + w); }
        @Override public void ask(String title, String old) { l.add("ask " + title + "|" + old); }
        int n(String s) { int n = 0; for (String x : l) if (x.startsWith(s)) n++; return n; }
        int i(String s) { for (int i = 0; i < l.size(); i++) if (l.get(i).startsWith(s)) return i; return -1; }
    }
    /** Two made-up tests. */
    static final class Desk implements BodyDesk {
        int snaps, marks, cancels; boolean offer = true; final List<long[]> at = new ArrayList<>();
        String worn = ""; @Override public void wear(String w) { worn = w; }
        @Override public List<Item> items() { List<Item> l = new ArrayList<>(); l.add(new Item("hang", "Hold a pose: these also feed the tuner", "Arms hanging", "55 seconds, 4 holds")); l.add(new Item("door", "The same movement again and again", "Open and close a door", "1 min, 5 times, done once")); l.add(new Item("cupboard", "The same movement again and again", "Open and close a cupboard", "1 min, 5 times")); return l; }
        @Override public Plan plan(String id, int reps) {
            if (!id.equals("door")) return null; Plan p = new Plan(); p.id = id; p.name = "Open and close a door"; p.before = "Stand at a closed door. Arms hanging."; p.needs = "B"; p.reps = reps == 10 ? 10 : 5; p.other = p.reps == 10 ? 5 : 10; p.about = "1 min, " + p.reps + " times";
            long t = 0; p.cues.add(new Cue(t, SAY, 0, p.before, p.before)); t += 6000; for (int i = 1; i <= p.reps; i++) { p.cues.add(new Cue(t, SAY, i, i == 1 ? "Open the door, close it, arm down." : "Again.", "Right hand: open the door, close it, arm down.")); t += 5000; p.cues.add(new Cue(t, GO, i, "", "Go")); t += 6000; } p.cues.add(new Cue(t, DONE, 0, "Finished.", "Finished")); p.totalMs = t; return p;
        }
        @Override public void snap(long t, double[] a, double[] m, boolean[] h, String page) { snaps++; }
        @Override public void mark(int type, int rep, long now) { marks++; at.add(new long[] { type, rep, now }); }
        @Override public void cancel() { cancels++; }
        final List<Long> setups = new ArrayList<>(); @Override public void setup(long id) { setups.add(id); }
        @Override public Result finish(long now) { Result r = new Result(); r.head = "All 5 found, and they are much alike."; r.nums.add(new String[] { "5 of 5", "found" }); r.nums.add(new String[] { "6\u00b0", "they differ by" }); r.nums.add(new String[] { "4\u00b0", "back to the start within" }); r.compare.add("First run of this test."); return r; }
        @Override public Tune tune() { Tune t = new Tune(); t.offer = offer; t.head = offer ? "A small correction would help" : "Nothing to change"; t.text = "Right wrist: turn it by 8\u00b0. On poses kept aside the error should go from 9\u00b0 to 3\u00b0."; if (offer) { t.rows.add(new String[] { "Error on poses kept aside", "now", "expected" }); t.rows.add(new String[] { "right wrist", "9\u00b0", "3\u00b0" }); } t.changed = true; return t; }
        @Override public String use() { return "line1"; }
        @Override public String back() { return ""; }
    }
    static void out(String name, String json) throws Exception { String d = System.getProperty("body.out"); if (d != null) Files.write(new File(d, name + ".json").toPath(), json.getBytes(StandardCharsets.UTF_8)); }

    /** Balanced, quoted, nothing that ends a script. */
    static boolean json(String s) {
        int dep = 0; boolean q = false; for (int i = 0; i < s.length(); i++) { char c = s.charAt(i); if (q) { if (c == '\\') i++; else if (c == '"') q = false; else if (c < 32) return false; } else if (c == '"') q = true; else if (c == '{' || c == '[') dep++; else if (c == '}' || c == ']') { if (--dep < 0) return false; } }
        return dep == 0 && !q && !s.contains("<") && !s.contains(",,") && !s.contains("[,") && !s.contains(",]") && !s.contains("{,") && !s.contains(",}");
    }
    static void feed(BodyFlow f, String letters, long now) { for (int i = 0; i < letters.length(); i++) f.frame(letters.substring(i, i + 1), now); }

    public static void main(String[] args) throws Exception {
        T.suite("BodyView1520Test"); flow(); run(); missing(); stick(); files(); page(); wiring(); System.exit(T.done());
    }

    static void flow() throws Exception {
        Log o = new Log(); BodyFlow f = new BodyFlow(o, new Desk(), new BodyTeach1530Test.Fake()); f.wears("ABCH"); long t = 1_000_000_000L;
        T.ok("before START nothing is sent, not by the clock, an answer or a tap", true); f.tick(t, "stand"); f.state("A", "streaming", "", t); f.frame("A", t); f.tap("tests", t); f.tap("tune", t); f.tap("run", t); f.tap("standing", t); f.tap("go", t);
        T.eq("no control before START", 0, o.n("ctrl")); T.eq("still on the first step", BodyFlow.PUTON, f.at); T.ok("a frame before START does not count", !f.live(0, t)); String p = f.panel(t); T.ok("first panel", json(p) && p.contains("START") && p.contains("Show me the demo") && p.contains("What are you wearing?")); out("1_puton", p);
        f.tap("demo", t); T.eq("the demo without straps", BodyFlow.DEMO, f.at); T.ok("the demo is drawn and called made up", o.l.contains("picture demo") && f.panel(t).contains("made-up")); T.eq("the demo sends nothing", 0, o.n("ctrl")); out("9_demo", f.panel(t)); f.tap("undemo", t); T.eq("back", BodyFlow.PUTON, f.at);
        f.tap("start", t); T.eq("one START with its time", "ctrl start " + t, o.l.get(o.i("ctrl"))); f.tap("start", t + 5); T.eq("a second tap sends no second START", 1, o.n("ctrl start"));
        f.state("A", "ready", "30 min left", t + 100); f.state("B", "refused", "A pull is running: try again in a minute.", t + 100); f.state("H", "no_strap", "The chest belt is not recording. Open the day logger, POLAR H10, and tap START H10 RECORDING.", t + 100); feed(f, "A", t + 900);
        T.eq("A", "on", f.dot(0, t + 1000)); T.eq("B says why", "A pull is running: try again in a minute.", f.words(1, t + 1000)); T.eq("B", "off", f.dot(1, t + 1000)); T.eq("C still waits", "wait", f.dot(2, t + 1000)); T.eq("C gave no answer", "off", f.dot(2, t + 13000)); T.ok("and is named", f.words(2, t + 13000).contains("Open MG Heart C once"));
        f.state("B", "stopped", "No live session runs here. Tap START.", t + 1200); T.eq("the first reason stays", "A pull is running: try again in a minute.", f.words(1, t + 1300)); out("2_wait", f.panel(t + 1300));
        feed(f, "A", t + 12500); p = f.panel(t + 13000); T.ok("goes on with one", p.contains("Go on with 1") && p.contains("Ask again") && json(p));
        f.tap("again_ask", t + 13000); T.eq("asking again uses a new number (a copy that said no takes the old one no more)", 1, o.n("ctrl start " + (t + 13000))); T.ok("B is asked again", f.words(1, t + 13001).startsWith("asked"));
        t += 13000; feed(f, "ABCH", t + 100); T.eq("all four", 4, f.liveCount(t + 200)); f.tick(t + 200, "stand: not started"); T.eq("set up", BodyFlow.STAND, f.at); out("3_stand", f.panel(t + 200));
        f.tap("standing", t + 300); T.eq("the words first", 1, o.n("say Stand still.")); f.tick(t + 1000, "stand: not started"); T.eq("not yet: the voice speaks", 0, o.n("calib")); p = f.panel(t + 1000); T.ok("counts down", p.contains("\"count\":\"3\"")); f.tick(t + 300 + BodyFlow.SPEAK_MS, "stand: not started"); T.eq("then the solver starts", 1, o.n("calib")); T.ok("the beep comes with it", o.i("beep") >= 0);
        T.ok("the pictures are not shown before he has stood and walked", !f.shows());
        f.tick(t + 4000, "stand: keep still for 3 seconds"); T.ok("the solver's words are shown", f.panel(t + 4000).contains("Keep still for 3 seconds")); f.tick(t + 8000, "walk: 10 more seconds, arms loose"); f.tick(t + 9000, "walk: 7 more seconds, arms loose"); T.eq("the walk is said once", 1, o.n("say Now walk")); feed(f, "ABCH", t + 9000); p = f.panel(t + 9000); T.ok("walk", p.contains("Walk about, arms loose") && p.contains("7 more seconds, arms loose") && p.contains("\"count\":\"7\"")); out("4_walk", p);
        f.tick(t + 80000, "walk: 6 more seconds, arms loose"); T.ok("too long: said", f.panel(t + 80000).contains("begin again")); feed(f, "ABCH", t + 81000); f.tick(t + 81000, "ready"); T.eq("live", BodyFlow.LIVE, f.at); T.ok("shown", f.shows() && o.l.contains("picture live")); p = f.panel(t + 81000); T.ok("says that it is behind him", p.contains("2 seconds behind you")); out("5_live", p);
        T.ok("a walked set-up says nothing of last time", !p.contains("last time")); f.delayS = 3.4; T.ok("the real delay when it is longer", f.panel(t + 81000).contains("About 3 seconds behind you")); f.delayS = 2.4; T.ok("2 up to 2.5", f.panel(t + 81000).contains("About 2 seconds")); f.delayS = 2;
        f.tick(t + 81010, "ready: The left ankle strap was turned since the last set-up. Learned again from your walk."); T.ok("what a later walk has shown", f.panel(t + 81010).contains("The left ankle strap was turned")); f.tick(t + 81020, "ready"); T.ok("and gone again", !f.panel(t + 81020).contains("was turned"));
        f.memory = true; p = f.panel(t + 81020); T.ok("from last time: said, with a way out", p.contains("Set up from last time") && json(p)); out("5b_live_memory", p); f.tap("setup", t + 81025); T.ok("the way out of the remembered one", f.panel(t + 81025).contains("Set up from new")); f.tap("fresh", t + 81030); T.eq("stand again", BodyFlow.STAND, f.at); T.ok("a walk is announced", f.panel(t + 81030).contains("Then walk about for 10 seconds")); f.tap("standing", t + 81040); f.tick(t + 81040 + BodyFlow.SPEAK_MS, "ready"); T.eq("without what it remembers", 1, o.n("calib " + (t + 81040 + BodyFlow.SPEAK_MS) + " fresh"));
        f.tap("setup", t + 84600); f.tap("standing", t + 84610); f.tick(t + 84610 + BodyFlow.SPEAK_MS, "x"); T.eq("begin again keeps it", 1, o.n("calib " + (t + 84610 + BodyFlow.SPEAK_MS) + " fresh")); f.memory = false; f.tick(t + 88200, "ready"); T.eq("live again", BodyFlow.LIVE, f.at); f.tap("setup", t + 88200); f.tap("standing", t + 88200); f.tick(t + 88200 + BodyFlow.SPEAK_MS, "x"); T.ok("the usual set-up uses it", o.l.contains("calib " + (t + 88200 + BodyFlow.SPEAK_MS))); f.memory = true; f.tick(t + 92000, "ready"); T.eq("the voice says it", 1, o.n("say Ready. Set up from last time.")); f.memory = false;
        int b = o.n("ctrl beat"); for (long x = t + 92000; x < t + 152000; x += 120) f.tick(x, "ready"); T.ok("a beat every 10 s", o.n("ctrl beat") - b >= 5 && o.n("ctrl beat") - b <= 7);
        T.ok("nothing sends: it is not called live", f.panel(t + 141000).contains("Not live now")); f.state("A", "stopped", "An ECG reading comes first: the live body has stopped. Start it again after the reading.", t + 141000); T.ok("and the reason is shown", f.panel(t + 141000).contains("An ECG reading comes first"));
        f.tap("tune", t + 141000); p = f.panel(t + 141000); T.ok("the tuner: before and after, use, keep, back to the start", p.contains("Use it") && p.contains("Keep the old") && p.contains("Back to the start") && p.contains("\"9\u00b0\",\"3\u00b0\"") && json(p)); out("8_tune", p);
        f.tap("keep", t + 141000); T.eq("kept", BodyFlow.LIVE, f.at); T.eq("nothing tuned", 0, o.n("tuned")); f.tap("tune", t + 141000); f.tap("use", t + 141000); T.ok("used at once: live, no new set-up", o.l.contains("tuned line1") && f.at == BodyFlow.LIVE && f.shows() && f.panel(t + 141000).contains("in use now")); f.tap("tune", t + 141000); f.tap("first", t + 141000); T.ok("back to the start", o.l.contains("tuned "));
        f.tap("stop", t + 142000); T.eq("STOP", 1, o.n("ctrl stop")); T.ok("off", !f.on() && f.at == BodyFlow.PUTON && f.panel(t + 142000).contains("Stopped")); f.tap("stop", t + 142000); T.eq("only once", 1, o.n("ctrl stop")); int n = o.l.size(); f.tick(t + 200000, "ready"); T.eq("nothing after STOP", n, o.l.size());
        f.tap("start", t + 300000); feed(f, "A", t + 300100); f.tick(t + 300000 + BodyFlow.MIN * 60000L + 1, "ready"); T.ok("30 minutes end it", !f.on() && o.n("ctrl stop") == 2 && f.panel(t).contains("30 minutes"));
        f.scale = 1.3f; T.ok("large text is passed on", f.panel(t).startsWith("{\"scale\":1.29") || f.panel(t).startsWith("{\"scale\":1.3")); T.eq("a letter that is none", -1, BodyFlow.index("AB")); f.state(null, "ready", null, t); f.frame("Z", t); f.tap(null, t);
        T.eq("solver words", "walk", BodyFlow.word("walk: keep walking")); T.eq("rest", "Keep walking", BodyFlow.rest("walk: keep walking")); T.eq("bare", "", BodyFlow.rest("stand"));
    }

    /** A ready flow. */
    static BodyFlow ready(Log o, Desk d, long t, String letters) { BodyFlow f = new BodyFlow(o, d, new BodyTeach1530Test.Fake()); f.wears("ABCH"); f.tap("start", t); feed(f, letters, t); f.tap("go", t); if (letters.length() < 4) f.at = BodyFlow.STAND; f.tap("standing", t); f.tick(t + 4000, "stand"); feed(f, letters, t + 4100); f.tick(t + 4100, "ready"); return f; }

    static void run() throws Exception {
        Log o = new Log(); Desk d = new Desk(); long t = 5_000_000L; BodyFlow f = ready(o, d, t, "ABCH"); t += 5000; f.tap("tests", t); String p = f.panel(t); T.ok("the list", json(p) && p.contains("t:door") && p.contains("\"cap\"")); out("6_tests", p); f.tap("t:none", t); T.eq("an unknown test", BodyFlow.TESTS, f.at);
        f.tap("t:door", t); p = f.panel(t); T.ok("before it begins: the time and the other number", p.contains("1 min, 5 times") && p.contains("10 times instead")); out("6b_ready", p); f.tap("other", t); T.eq("ten", 10, f.plan.reps); f.tap("other", t); T.eq("five", 5, f.plan.reps);
        o.l.clear(); f.tap("run", t); T.eq("running", BodyFlow.RUN, f.at); long x = t; for (; x < t + 90000 && f.at == BodyFlow.RUN; x += 120) { feed(f, "ABCH", x); f.tick(x, "ready"); if (x - t == 8400) { p = f.panel(x); out("7_run", p); T.ok("counts to the beep", p.contains("\"count\":\"3\"") && p.contains("Number 1 of 5")); } if (x - t == 12000) { p = f.panel(x); out("7b_go", p); T.ok("go", p.contains("\"go\":true") && p.contains("\"cue\":\"Go\"") && !p.contains("\"count\"")); } }
        T.eq("result", BodyFlow.RESULT, f.at); T.eq("five beeps noted", 5, d.marks); T.eq("five beeps and the end", 5, o.n("beep") - o.n("beep2")); T.ok("the tail of the picture is waited for", x - t >= f.plan.totalMs + BodyFlow.TAIL_MS); p = f.panel(x); T.ok("result panel", json(p) && p.contains("Again") && p.contains("What changed") && p.contains("they differ by")); out("7c_result", p);
        f.tap("changed", x); T.ok("what changed", f.panel(x).contains("First run")); f.tap("again", x); T.eq("again", BodyFlow.READY, f.at); f.tap("run", x); f.tick(x + 7000, "ready"); f.tap("endrun", x + 7000); T.eq("ended by him", 1, d.cancels); T.eq("ready again", BodyFlow.READY, f.at);
        // a slow voice: the quiet before the beep stays 3 s
        d.at.clear(); o.voice = true; long s = x + 20000; f.tap("run", s); feed(f, "ABCH", s); for (x = s; x < s + 40000 && d.at.isEmpty(); x += 40) { f.tick(x, "ready"); if (x == s + 9000) f.spoke(x); if (x == s + 17000) f.spoke(x); }
        T.ok("the second words wait for the first", o.l.lastIndexOf("say Open the door, close it, arm down.") > o.l.lastIndexOf("say Stand at a closed door. Arms hanging.")); T.near("3 s of quiet after a slow voice", 20000, d.at.isEmpty() ? 0 : d.at.get(0)[2] - s, 130);
        f.tap("stop", x); T.eq("STOP in a test ends both", 2, d.cancels); T.ok("off", !f.on());
        // the phone was busy for 12 s: only the newest cue sounds, every beep is noted
        o.voice = false; f = ready(o, d, t, "ABCH"); f.tap("t:door", t); f.tap("run", t); f.tick(t, "ready"); o.l.clear(); f.tick(t + 17500, "ready"); T.eq("no burst of words", 1, o.n("say") + o.n("beep"));
        // no strap that the test needs
        f = ready(o, d, t, "AC"); feed(f, "AC", t + 5000); f.tap("t:door", t + 5000); p = f.panel(t + 5000); T.ok("needs B: said, and Begin is off", p.contains("It needs B right wrist") && p.contains("\"text\":\"Begin\",\"off\":true"));
    }

    static void missing() {
        Log o = new Log(); BodyFlow f = ready(o, new Desk(), 1000000L, "AC"); long n = 1005000L; feed(f, "AC", n);
        T.ok("two missing are named", f.missing(n).contains("B and the H10")); T.eq("their parts are drawn as worked out", "forearm_R chest", f.gap(n)); feed(f, "H", n); T.eq("one missing", "B does not send now: the right forearm can not be measured.", f.missing(n)); feed(f, "B", n); T.eq("none", "", f.missing(n) + f.gap(n)); T.eq("silent for 4 s = not live", 4, 4 - f.liveCount(n + 4000)); T.eq("silent", "silent for 5 s", f.words(0, n + 5000));
    }

    static String joints(String... kv) { StringBuilder b = new StringBuilder("{\"joints\":{"); for (int i = 0; i < kv.length; i += 2) b.append(i > 0 ? "," : "").append("\"").append(kv[i]).append("\":[").append(kv[i + 1]).append("]"); return b.append("},\"root\":[0,0.9,0]}").toString(); }
    static void stick() {
        double[][] p = BodyStick.points(BodyActivity.STAND); T.ok("the drawing stands", p != null); double low = 9, high = 0; for (double[] a : p) { low = Math.min(low, a[1]); high = Math.max(high, a[1]); } T.near("on the floor", 0, low, 1e-9); T.ok("a man's height to the middle of the head", high > 1.5 && high < 1.75);
        T.ok("the left hand is on his left, hanging", p[8][0] > 0.1 && p[8][1] < p[0][1] + 0.05); String fwd = "0.70710678,-0.70710678,0,0"; p = BodyStick.points(joints("chest", "1,0,0,0", "forearm_R", fwd)); T.ok("a level right forearm points forward", p[9][2] - p[7][2] > 0.36 && Math.abs(p[9][1] - p[7][1]) < 0.01 && p[9][0] < 0);
        p = BodyStick.points(joints("chest", "0.70710678,0.70710678,0,0", "pelvis", "0.70710678,0.70710678,0,0", "thigh_L", "0.70710678,0.70710678,0,0", "shin_L", "0.70710678,0.70710678,0,0", "thigh_R", "0.70710678,0.70710678,0,0", "shin_R", "0.70710678,0.70710678,0,0")); T.ok("lying: flat", Math.abs(p[3][1] - p[14][1]) < 0.3 && p[3][2] - p[14][2] > 1.2);
        T.eq("no chest, no figure", null, BodyStick.points(joints("shin_L", "1,0,0,0"))); T.eq("a broken number", null, BodyStick.nums("{\"root\":[1,NaN,2]}", "root", 3)); T.eq("nothing", null, BodyStick.points(null)); T.near("faces forward", 0, BodyStick.heading(BodyActivity.STAND), 1e-9);
    }

    static void files() throws Exception {
        File d = Files.createTempDirectory("bv").toFile(); for (String n : new String[] { "body_tests_20260301.jsonl", "body_tests_20260302.jsonl", "body_tunes.jsonl", "body_tests_x.jsonl", "ecg_1.zip" }) Files.write(new File(d, n).toPath(), "{\"v\":1}\n{\"v\":1}\n".getBytes(StandardCharsets.UTF_8));
        T.eq("only the tests' files", 2, BodyTests.files(d, 0).size()); T.eq("from a day on", "[body_tests_20260302.jsonl]", names(BodyTests.files(d, new java.text.SimpleDateFormat("yyyyMMdd").parse("20260302").getTime() / 1000L + 3600))); T.eq("no folder", 0, BodyTests.files(null, 0).size());
        java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream(); ExportSink s = new ExportSink("MG_x", bo, null, 6); BodyTests.put(s, new File(d, "body_tests_20260301.jsonl")); s.finish("i.txt", "index"); java.util.zip.ZipInputStream z = new java.util.zip.ZipInputStream(new java.io.ByteArrayInputStream(bo.toByteArray())); T.eq("in the zip", "MG_x_body_tests_20260301.jsonl", z.getNextEntry().getName()); T.ok("with a line in the index", ExportCatalog.what("body_tests_20260301.jsonl").startsWith("Movement tests")); T.eq("another file has none", "", ExportCatalog.what("body_x")); for (File f : d.listFiles()) f.delete(); d.delete();
    }
    static String names(List<File> l) { List<String> n = new ArrayList<>(); for (File f : l) n.add(f.getName()); return n.toString(); }

    static void page() throws Exception {
        String h = T.text("app/src/main/assets/body/body3d.html"), low = h.toLowerCase(java.util.Locale.UK);
        T.ok("nothing is loaded: no fetch, no request, no file box, no link", !h.contains("fetch(") && !h.contains("XMLHttpRequest") && !h.contains("WebSocket") && !low.contains("type=\"file\"") && !low.contains("<a ") && !low.contains("<link") && !low.contains("<iframe") && !low.contains("src=\"") && !h.contains("import("));
        T.eq("the only address is the name of a drawing standard", 1, h.split("https?://", -1).length - 1); T.ok("three.js is named with its licence and the licence's text", h.contains("three.js authors, MIT") && h.contains("Permission is hereby granted, free of charge") && h.contains("THE SOFTWARE IS PROVIDED \"AS IS\"")); T.ok("the page's clock goes back when old frames are cut off", h.contains("we-(Li.dropped-cut)/Li.fps")); T.ok("none of his recordings", !h.contains("pressups.json") && !h.contains("night.json") && !h.contains("My press-ups")); T.ok("one demo", h.contains("Garden door") && !h.contains("Sit and stand") && h.contains("Demo movement, not your data"));
        T.ok("measured and worked out", h.contains("Measured") && h.contains("Worked out")); for (String f : new String[] { "frames(a,gap)", "panel(m)", "stand()", "demo()", "live()" }) T.ok("the page has " + f, h.contains(f)); T.ok("the font comes from the light pages", h.contains("url(font.woff)")); T.ok("no long dash in his words", !h.contains("\u2014"));
    }

    static void wiring() throws Exception {
        String a = NoDeleteGuardTest.codeOf(T.text(SRC + "BodyActivity.java")), m = T.text("app/src/main/AndroidManifest.xml"); int i = m.indexOf("android:name=\".BodyActivity\"");
        T.ok("its own process, not exported", i > 0 && m.substring(i, i + 420).contains("android:process=\":body\"") && m.substring(i, i + 420).contains("android:exported=\"false\"")); T.ok("the frames come only under the lead link's permission", a.contains("registerReceiver(ear, f, LeadLink.PERM, work)") && a.contains("registerReceiver(ear, f, LeadLink.PERM, work, Context.RECEIVER_EXPORTED)"));
        T.ok("no strap command here: control goes out as a broadcast only", !a.contains("MainActivity") && !a.contains("rawCapture") && !a.contains("BluetoothGatt")); T.ok("leaving the page stops", a.contains("onStop()") && T.text(SRC + "BodyActivity.java").contains("because you left this page")); T.ok("STOP is a view of the app, not of the page", T.text(SRC + "BodyActivity.java").contains("text(\"STOP\""));
        T.ok("the web view opens nothing", a.contains("setBlockNetworkLoads(true)") && a.contains("setAllowFileAccess(false)")); String h = T.text(SRC + "HealthActivity.java"); T.eq("two ways in", 2, h.split("// 0\\.153\\.0 BODYVIEW", -1).length - 1); T.ok("copy A only", h.contains("if (BodyActivity.home()) col.addView(rowCard(\"My body, live 3D\"") && T.text(SRC + "BodyActivity.java").contains("if (!home()) return;"));
        T.ok("the voice never needs the network", a.contains("isNetworkConnectionRequired()"));
    }
}
