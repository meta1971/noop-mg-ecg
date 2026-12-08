package com.noop.mgecg;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/** Tiny test harness (no JUnit, no Gradle): each test class has a main(); T.done() is its exit code. Run from the repository root. */
final class T {
    private static String suite = "?";
    private static int pass, fail;

    private T() {}

    static void suite(String name) { suite = name; pass = 0; fail = 0; }

    static void ok(String what, boolean cond) {
        if (cond) pass++; else { fail++; System.out.println("FAIL " + suite + ": " + what); }
    }

    static void eq(String what, Object want, Object got) {
        boolean c = want == null ? got == null : want.equals(got);
        if (c) pass++; else { fail++; System.out.println("FAIL " + suite + ": " + what + " want [" + want + "] got [" + got + "]"); }
    }

    static void near(String what, double want, double got, double tol) {
        boolean c = Math.abs(want - got) <= tol;
        if (c) pass++; else { fail++; System.out.println("FAIL " + suite + ": " + what + " want " + want + " +-" + tol + " got " + got); }
    }

    /** Prints the result line and returns the process exit code (0 = all passed, and at least one check ran). */
    static int done() {
        boolean good = fail == 0 && pass > 0;
        System.out.println((good ? "PASS " : "FAIL ") + suite + " " + pass + "/" + (pass + fail));
        return good ? 0 : 1;
    }

    static File repo(String rel) { return new File(System.getProperty("repo", "."), rel); }

    static String text(String rel) throws Exception {
        return new String(Files.readAllBytes(repo(rel).toPath()), StandardCharsets.UTF_8);
    }

    static List<String> lines(String rel) throws Exception {
        List<String> out = new ArrayList<>();
        for (String s : text(rel).split("\r?\n")) out.add(s);
        return out;
    }
}
