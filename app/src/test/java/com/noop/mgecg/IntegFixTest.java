package com.noop.mgecg;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.attribute.FileTime;
import java.util.Map;

/**
 * 0.136.0 integration fixes of 13 Dec (integration harness, variant v8 = one copy's pull failed).
 * M1: LeadPull's one zip. Every pull saved: all copies, exactly as before. Every pull final (saved or failed) with A's and C's saved: the saved copies only, and run_bundle.txt names each copy left out
 *     ("<L>: pull failed, not in this zip"). A's or C's pull failed, or a pull not in yet: no zip. One zip per shared start (a pull that turns up later cannot make a second one).
 *     The decision is LeadCue.bundleLetters (pure, tested here); LeadPull's use of it is pinned in its source.
 * M6: LeadBridge.TERMUX runs the NEWEST lbscore*.py under Downloads (lbscore12.py; a second Android download of it is 'lbscore12 (1).py'), under a Termux wake lock; the line itself is run through sh
 *     with stand-in python3 / termux-wake-lock / termux-wake-unlock.
 */
public final class IntegFixTest {
    private IntegFixTest() {}

    static final int W = LeadCue.WAIT, OK = LeadCue.OK, F = LeadCue.FAILED;

    public static void main(String[] args) throws Exception {
        T.suite("IntegFixTest");

        // ---------------------------------------------------------------- M1: which copies go into the one zip
        // every pull saved: unchanged (all letters, the same string, two copies or more)
        T.eq("ABC all saved -> ABC (as before)", "ABC", LeadCue.bundleLetters("ABC", new int[] { OK, OK, OK }));
        T.eq("AC all saved (L1) -> AC (as before)", "AC", LeadCue.bundleLetters("AC", new int[] { OK, OK }));
        T.eq("AB all saved -> AB (as before: every pull saved, two copies)", "AB", LeadCue.bundleLetters("AB", new int[] { OK, OK }));
        T.eq("BC all saved -> BC (as before)", "BC", LeadCue.bundleLetters("BC", new int[] { OK, OK }));
        T.eq("A alone saved -> no zip (one copy, as before)", "", LeadCue.bundleLetters("A", new int[] { OK }));
        String abc = "ABC";
        T.ok("all saved returns the letters themselves (zipL.equals(letters): no copy left out, no extra line)", LeadCue.bundleLetters(abc, new int[] { OK, OK, OK }) == abc);
        // B failed, A and C saved: the zip with A and C
        T.eq("B failed, A + C saved -> AC", "AC", LeadCue.bundleLetters("ABC", new int[] { OK, F, OK }));
        // A or C failed: no zip
        T.eq("A failed -> no zip", "", LeadCue.bundleLetters("ABC", new int[] { F, OK, OK }));
        T.eq("C failed -> no zip", "", LeadCue.bundleLetters("ABC", new int[] { OK, OK, F }));
        T.eq("A and B failed -> no zip", "", LeadCue.bundleLetters("ABC", new int[] { F, F, OK }));
        T.eq("all failed -> no zip", "", LeadCue.bundleLetters("ABC", new int[] { F, F, F }));
        T.eq("L1: C failed -> no zip", "", LeadCue.bundleLetters("AC", new int[] { OK, F }));
        T.eq("L1: A failed -> no zip", "", LeadCue.bundleLetters("AC", new int[] { F, OK }));
        T.eq("AB, B failed -> no zip (C not in the run)", "", LeadCue.bundleLetters("AB", new int[] { OK, F }));
        T.eq("BC, B failed -> no zip (A not in the run)", "", LeadCue.bundleLetters("BC", new int[] { F, OK }));
        // a pull not in yet: wait
        T.eq("B still pending, A + C saved -> wait", "", LeadCue.bundleLetters("ABC", new int[] { OK, W, OK }));
        T.eq("A still pending -> wait", "", LeadCue.bundleLetters("ABC", new int[] { W, OK, OK }));
        T.eq("C still pending, B failed -> wait", "", LeadCue.bundleLetters("ABC", new int[] { OK, F, W }));
        T.eq("nothing in yet -> wait", "", LeadCue.bundleLetters("ABC", new int[] { W, W, W }));
        T.eq("a state missing counts as pending", "", LeadCue.bundleLetters("ABC", new int[] { OK, F }));
        T.eq("an unknown state counts as pending", "", LeadCue.bundleLetters("ABC", new int[] { OK, 7, OK }));
        T.eq("no states -> wait", "", LeadCue.bundleLetters("ABC", null));
        T.eq("no letters -> no zip", "", LeadCue.bundleLetters("", new int[0]));
        T.eq("null letters -> no zip", "", LeadCue.bundleLetters(null, new int[] { OK }));
        // the order of the poll: B fails first, then the zip waits for C, then A + C
        int[] st = { OK, F, W };
        T.eq("poll 1: A saved, B failed, C pending -> wait", "", LeadCue.bundleLetters("ABC", st));
        st[2] = OK;
        T.eq("poll 2: C saved -> AC", "AC", LeadCue.bundleLetters("ABC", st));
        // the left-out line and letters
        T.eq("run_bundle.txt line of a left-out copy", "B: pull failed, not in this zip", LeadCue.leftOutLine("B"));
        T.eq("left out of ABC by AC", "B", LeadCue.leftOut("ABC", "AC"));
        T.eq("nothing left out when all are in", "", LeadCue.leftOut("ABC", "ABC"));
        T.eq("left out, null part", "ABC", LeadCue.leftOut("ABC", null));
        T.eq("left out, null all", "", LeadCue.leftOut(null, "AC"));

        // ---------------------------------------------------------------- M1: LeadPull uses it (source pins; LeadPull needs Android to run)
        String lp = T.text("app/src/main/java/com/noop/mgecg/LeadPull.java");
        String code = lp.replaceAll("(?m)^\\s*//.*$", "");
        T.ok("Collect: the zip decision is LeadCue.bundleLetters (needs BUNDLE)", code.contains("String inZip = BUNDLE ? LeadCue.bundleLetters(letters, st) : \"\";"));
        T.ok("Collect: the one-zip line shows whenever a zip is made", code.contains("if (!inZip.isEmpty()) line += \"\\n\" + (bundleText.isEmpty() ? \"Putting them into one zip…\" : bundleText);"));
        T.ok("Collect: the old all-saved-only conditions are gone", !code.contains("allOk && n >= 2"));
        int dec = code.indexOf("if (!inZip.isEmpty()) {"), beg = code.indexOf("if (!bundling) { bundling = true; zipL = inZip;", dec), add = code.indexOf("BUNDLED.add(triAt); bundle(this); }", beg);
        T.ok("Collect: once only (bundling), zipL fixed and the shared start marked before bundle() starts", dec > 0 && beg > dec && add > beg && code.indexOf("return;", add) > add);
        T.ok("Collect: zipL is declared empty and set in one place only (the bundle start)", code.contains(", zipL = \"\";") && count(code, "zipL = ") == 2 && count(code, "zipL = inZip;") == 1);
        T.eq("bundle() is called in one place only", 1, count(code, "bundle(this);"));
        int col = code.indexOf("static void collect(NewLookActivity a,"), guard = code.indexOf("if (BUNDLED.contains(triAt)) return;", col), old = code.indexOf("Collect old = RUNNING.get(triAt);", col);
        T.ok("collect(): a shared start whose zip was begun gets no second collector (no second zip of the same name)", col > 0 && guard > col && old > guard);
        T.ok("BUNDLED is bounded (newest 16)", code.contains("if (BUNDLED.size() >= 16) { java.util.Iterator<Long> it = BUNDLED.iterator(); it.next(); it.remove(); }"));
        int bd = code.indexOf("private static void bundle(final Collect k)"), loop = code.indexOf("for (int i = 0; i < k.letters.length(); i++) {", bd), skip = code.indexOf("if (k.zipL.indexOf(l) < 0) { idx.append(LeadCue.leftOutLine(l)).append('\\n');", loop),
                own = code.indexOf("if (l.equals(k.me)) {", loop), put = code.indexOf("z.putNextEntry(new ZipEntry(l + \"/\" + zn));", loop);
        T.ok("bundle(): a left-out copy gets its line in its letter's place, before any zip read or entry of that letter", bd > 0 && loop > bd && skip > loop && own > skip && put > own);
        T.ok("bundle(): the left-out branch ends with continue (no entry, no read)", code.substring(skip, own).contains("continue; }"));
        T.ok("bundle(): the copies' zips are still copied unchanged", code.contains("int r; while ((r = in.read(buf)) > 0) { z.write(buf, 0, r); n += r; }"));
        T.ok("bundle(): the index line of a copy in the zip is unchanged", code.contains("idx.append(l).append(\": \").append(l).append('/').append(zn).append(\"  \").append(n).append(\" bytes\").append(said > 0L && said != n ? \"  (the copy said \" + said + \")\" : \"\").append('\\n');"));
        T.ok("bundle(): the LEAD_BUNDLE line names left-out copies only when there are some", code.contains("\" letters=\" + k.zipL + (k.zipL.equals(k.letters) ? \"\" : \" left_out=\" + LeadCue.leftOut(k.letters, k.zipL))"));
        T.ok("h10Part still takes every copy of the run for the run end", code.contains("int nl = k.letters.length();"));

        // ---------------------------------------------------------------- M6: the Termux line runs the newest lbscore*.py
        String t = LeadBridge.TERMUX;
        T.eq("Termux line (coordinator's exact string, 13 Dec)", "termux-wake-lock; cd ~/storage/downloads; python3 -I \"$(find -L . -name 'lbscore*.py' -printf '%T@ %p\\n' | sort -nr | head -1 | cut -d' ' -f2-)\"; termux-wake-unlock", t);
        T.ok("Termux line: wake lock first, unlock last", t.startsWith("termux-wake-lock; cd ~/storage/downloads; python3 -I \"$(") && t.endsWith(")\"; termux-wake-unlock"));
        T.ok("Termux line: any lbscore*.py, newest by modification time", t.contains("-name 'lbscore*.py' -printf '%T@ %p\\n' | sort -nr | head -1 | cut -d' ' -f2-"));
        T.ok("Termux line: not find's first hit", !t.contains("lbscore.py | head -1") && !t.contains("py | head -1"));
        T.ok("the result card's lbscore line ends with it", LeadBridge.LBSCORE_LINE.endsWith(t));
        String page = T.text("app/src/main/java/com/noop/mgecg/LeadEveningPage.java");
        T.ok("the procedure's step 7 shows and copies LeadBridge.TERMUX (no copy of the line of its own)", count(page, "LeadBridge.TERMUX") == 2 && !page.contains("name lbscore") && !page.contains("name 'lbscore"));
        String s7 = LeadEvening.STEPS[LeadEvening.indexOf("send")].text;
        T.ok("step 7's words name the scorer as lbscore12.py / any lbscore*.py and lead into the line", s7.endsWith("Then, with the scorer in Downloads (lbscore12.py; any lbscore*.py, the newest is run), in Termux:") && !s7.contains("with lbscore.py in Downloads"));
        shell(t);

        System.exit(T.done());
    }

    static int count(String s, String what) { int n = 0, i = 0; while ((i = s.indexOf(what, i)) >= 0) { n++; i += what.length(); } return n; }

    /** Runs the Termux line through sh: HOME/storage/downloads is a link (as in Termux) to a folder with scorer copies of different ages and names (lbscore.py, lbscore12.py, 'lbscore12 (1).py' in a
     *  folder with a space) and newer files that are not the scorer (old_lbscore.py, lbscore12.py.txt): the newest lbscore*.py is run, from Downloads. */
    static void shell(String line) throws Exception {
        if (!new File("/bin/sh").canExecute()) { System.out.println("IntegFixTest: no /bin/sh, the Termux line was not run"); return; }
        File tmp = Files.createTempDirectory("mg_m6").toFile();
        try {
            File real = new File(tmp, "Download real"), home = new File(tmp, "home"), bin = new File(tmp, "bin"), log = new File(tmp, "log.txt");
            String[][] copies = { { "a old", "lbscore.py", "2026-12-01T10:00:00Z" }, { "MGpull/z new copy", "lbscore12 (1).py", "2026-12-13T09:00:00Z" }, { "m middle", "lbscore12.py", "2026-12-05T10:00:00Z" },
                    { "n", "old_lbscore.py", "2026-12-13T10:00:00Z" }, { "n", "lbscore12.py.txt", "2026-12-13T11:00:00Z" } };
            for (String[] c : copies) {
                File d = new File(real, c[0]); d.mkdirs(); File f = new File(d, c[1]);
                Files.write(f.toPath(), ("# " + c[0] + "\n").getBytes(StandardCharsets.UTF_8));
                Files.setLastModifiedTime(f.toPath(), FileTime.from(java.time.Instant.parse(c[2])));
            }
            new File(home, "storage").mkdirs();
            Files.createSymbolicLink(new File(home, "storage/downloads").toPath(), real.toPath());
            bin.mkdirs();
            stub(new File(bin, "python3"), "printf 'py %s\\n' \"$*\" >> \"$MG_LOG\"; [ -f \"$2\" ] && echo 'the file is there from this folder' >> \"$MG_LOG\"");
            stub(new File(bin, "termux-wake-lock"), "echo lock >> \"$MG_LOG\"");
            stub(new File(bin, "termux-wake-unlock"), "echo unlock >> \"$MG_LOG\"");
            ProcessBuilder pb = new ProcessBuilder("/bin/sh", "-c", line);
            Map<String, String> env = pb.environment();
            env.put("HOME", home.getAbsolutePath()); env.put("PATH", bin.getAbsolutePath() + File.pathSeparator + env.get("PATH")); env.put("MG_LOG", log.getAbsolutePath());
            pb.redirectErrorStream(true);
            Process p = pb.start();
            String out = new String(readAll(p.getInputStream()), StandardCharsets.UTF_8);
            int rc = p.waitFor();
            String got = log.isFile() ? new String(Files.readAllBytes(log.toPath()), StandardCharsets.UTF_8) : "";
            String want = "lock\npy -I ./MGpull/z new copy/lbscore12 (1).py\nthe file is there from this folder\nunlock\n";
            T.eq("Termux line run through sh: lock, the newest lbscore*.py from Downloads (a name and a folder with a space, through the link), unlock" + (out.isEmpty() ? "" : " [sh said: " + out.trim() + "]"), want, got);
            T.eq("Termux line: exit code of the last command (unlock)", 0, rc);
        } finally { rm(tmp); }
    }
    static void stub(File f, String body) throws Exception { Files.write(f.toPath(), ("#!/bin/sh\n" + body + "\n").getBytes(StandardCharsets.UTF_8)); f.setExecutable(true); }
    static byte[] readAll(java.io.InputStream in) throws Exception { java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream(); byte[] b = new byte[4096]; int r; while ((r = in.read(b)) > 0) bo.write(b, 0, r); return bo.toByteArray(); }
    static void rm(File f) { if (Files.isSymbolicLink(f.toPath())) { f.delete(); return; } File[] k = f.listFiles(); if (k != null) for (File c : k) rm(c); f.delete(); }
}
