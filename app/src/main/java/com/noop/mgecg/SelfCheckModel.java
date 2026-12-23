package com.noop.mgecg;

// FILE VERSION 0.151.0 (23 Dec 2026): (MGLAB) NEW. The self-check's numbers and words: what each answer counts as, the counts, the comparison with another version, when the run must wait,
// the trace for drawing. Pure Java, no Android.

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;

final class SelfCheckModel {
    private SelfCheckModel() {}

    static final String ASSET = "af200.mgpack", REF_ASSET = "af200_ref.tsv";
    static final String ASSET_SHA256 = "6fda8838cc6e328d9b2a0cc18e646b54f9e19b12c554bd766147d1a5b576efb4";
    static final int ASSET_BYTES = 4190384;
    static final String AF = "AF", AF_WORD = "AF-like pattern";

    /** What one answer counts as. NONE = not run yet. */
    static final int NONE = 0, FOUND = 1, OPEN = 2, MISSED = 3, FALSE_ALARM = 4, QUIET = 5;

    static boolean open(String word) { return word.startsWith("ERR ") || word.equals("Inconclusive") || word.equals("Not judged"); }

    /** Any word that is neither AF-like nor left open counts against the app on a recording with AF, also a word this class does not know. */
    static int kind(String label, MglRun.Ans a) {
        if (a == null) return NONE;
        boolean af = AF.equals(label), said = AF_WORD.equals(a.word);
        if (said) return af ? FOUND : FALSE_ALARM;
        return open(a.word) ? OPEN : af ? MISSED : QUIET;
    }

    static int[] kinds(MglPack p, Map<String, MglRun.Ans> m) {
        int[] k = new int[p.recs.size()];
        for (int i = 0; i < k.length; i++) k[i] = kind(p.recs.get(i).label, m.get(p.recs.get(i).id));
        return k;
    }

    static final class Counts {
        int done, all, af, notAf, found, afOpen, missed, falseAlarm, notOpen, quiet, failed;
        boolean complete() { return all > 0 && done == all; }
    }

    static Counts count(MglPack p, Map<String, MglRun.Ans> m) {
        Counts c = new Counts();
        for (MglPack.Rec r : p.recs) {
            boolean af = AF.equals(r.label); c.all++; if (af) c.af++; else c.notAf++;
            MglRun.Ans a = m.get(r.id); int k = kind(r.label, a);
            if (k == NONE) continue;
            c.done++; if (a.word.startsWith("ERR ")) c.failed++;
            if (k == FOUND) c.found++; else if (k == MISSED) c.missed++; else if (k == FALSE_ALARM) c.falseAlarm++; else if (k == QUIET) c.quiet++;
            else if (af) c.afOpen++; else c.notOpen++;
        }
        return c;
    }

    static String kindText(int k) {
        switch (k) {
            case FOUND: return "The app called it AF-like. The doctors' label says AF too.";
            case OPEN: return "The app left it open: it gave no answer about AF.";
            case MISSED: return "Missed: the doctors' label says AF, and the app gave another word.";
            case FALSE_ALARM: return "False alarm: the app called it AF-like, and the doctors' label says no AF.";
            case QUIET: return "The app did not call it AF-like. The doctors' label says no AF too.";
            default: return "Not run yet.";
        }
    }

    static String word(MglRun.Ans a) { return a == null ? "Not run yet" : a.word.startsWith("ERR ") ? "Could not be run" : a.word; }
    static String rate(MglRun.Ans a) { return a == null || Double.isNaN(a.hr) ? "no rate" : Math.round(a.hr) + " bpm"; }
    static String label(String l) { return AF.equals(l) ? "AF (atrial fibrillation)" : "No AF"; }

    // ---- the comparison

    static final class Change { final int index; final MglRun.Ans was, now; Change(int i, MglRun.Ans w, MglRun.Ans n) { index = i; was = w; now = n; } }

    /** The answers that differ: another word, or a rate at least half a beat away. */
    static List<Change> changes(MglPack p, Map<String, MglRun.Ans> before, Map<String, MglRun.Ans> now) {
        List<Change> l = new ArrayList<>();
        for (int i = 0; i < p.recs.size(); i++) {
            MglRun.Ans a = before.get(p.recs.get(i).id), b = now.get(p.recs.get(i).id);
            if (a == null || b == null || !MglRun.same(b, a.word, a.hr)) l.add(new Change(i, a, b));
        }
        return l;
    }
    static String changeLine(MglPack p, Change c) {
        MglPack.Rec r = p.recs.get(c.index); String w = word(c.was), n = word(c.now);
        return r.id + ", doctors: " + (AF.equals(r.label) ? "AF" : "no AF") + "\n" + (w.equals(n) ? n + ": " + rate(c.was) + " before, " + rate(c.now) + " now" : "Before: " + w + ", " + rate(c.was) + ". Now: " + n + ", " + rate(c.now));
    }
    static String compareHead(int n, int all, String version) {
        return n == 0 ? "Same answers as version " + version : n + " of " + all + (n == 1 ? " answer differs" : " answers differ") + " from version " + version;
    }

    /** The answers the pack itself carries: those of the version it was made with (pack.json ref_app). */
    static Map<String, MglRun.Ans> packRef(MglPack p) {
        Map<String, MglRun.Ans> m = new java.util.HashMap<>();
        for (MglPack.Rec r : p.recs) if (!r.refWord.isEmpty()) m.put(r.id, new MglRun.Ans(r.id, r.refWord, r.refHr));
        return m;
    }

    /** "0.151.0" of "0.151.0-pro-B". */
    static String shortVersion(String v) { int i = v == null ? -1 : v.indexOf('-'); return v == null ? "" : i < 0 ? v : v.substring(0, i); }

    // ---- result files: check_<versionCode>.tsv, head "<version> <versionCode> <pack> run <n>"

    static String fileName(int code) { return "check_" + code + ".tsv"; }
    static String headOf(String version, int code, String sha8, int run) { return version + " " + code + " " + sha8 + " run " + run; }
    static String headVersion(String head) { int i = head.indexOf(' '); return i < 0 ? "" : head.substring(0, i); }
    static boolean samePack(String head, String sha8) { String[] w = head.split(" "); return w.length == 5 && w[2].equals(sha8); }
    static int runNo(String head) { String[] w = head.split(" "); try { return w.length == 5 ? Integer.parseInt(w[4]) : 0; } catch (NumberFormatException e) { return 0; } }
    /** The head to run with: the unfinished run goes on (same version and pack), anything else starts a new run. */
    static String nextHead(String old, boolean complete, String version, int code, String sha8) {
        int n = runNo(old);
        return n > 0 && !complete && old.equals(headOf(version, code, sha8, n)) ? old : headOf(version, code, sha8, n + 1);
    }
    /** versionCode of a result file, -1 for any other name. */
    static int codeOf(String name) {
        if (name == null || !name.matches("check_[0-9]{1,8}\\.tsv")) return -1;
        return Integer.parseInt(name.substring(6, name.length() - 4));
    }
    /** The result files of older versions, newest first. */
    static String[] olderFirst(String[] names, int code) {
        List<Integer> l = new ArrayList<>();
        if (names != null) for (String n : names) { int c = codeOf(n); if (c >= 0 && c < code) l.add(c); }
        java.util.Collections.sort(l, java.util.Collections.reverseOrder());
        String[] o = new String[l.size()]; for (int i = 0; i < o.length; i++) o[i] = fileName(l.get(i));
        return o;
    }

    // ---- when it waits

    static final int LOW_BATTERY = 20; static final double HOT_C = 40.0, COOL_C = 38.0;
    static final long QUIET_AFTER_MS = 20_000L, STALL_MS = 180_000L;

    /** Why the run must wait, "" = it may run. busy = what is running in the app; battery percent and temperature: negative / NaN = not known. */
    static String waitFor(String busy, int batteryPct, double tempC, boolean wasHot) {
        if (busy != null && !busy.isEmpty()) return "Waiting: " + busy + ".";
        if (batteryPct >= 0 && batteryPct < LOW_BATTERY) return "Waiting: the phone's battery is under " + LOW_BATTERY + " %.";
        if (!Double.isNaN(tempC) && tempC >= (wasHot ? COOL_C : HOT_C)) return "Waiting: the phone is warm (" + String.format(Locale.US, "%.0f", tempC) + " °C).";
        return "";
    }

    // ---- the grid: rows of COLS marks

    static final int COLS = 10;
    /** Which mark a tap falls on, -1 = none. */
    static int hit(float x, float y, float w, float cell, int n) {
        if (w <= 0 || cell <= 0 || x < 0 || y < 0 || x >= w) return -1;
        int i = (int) (y / cell) * COLS + (int) (x / (w / COLS));
        return i < n ? i : -1;
    }

    // ---- the trace

    /** For drawing only: the slow drift (a one-second average) is taken out. Microvolts in and out. */
    static float[] trace(double[] uv, int fs) {
        int n = uv.length, h = Math.max(1, fs / 2); double[] c = new double[n + 1]; float[] y = new float[n];
        for (int i = 0; i < n; i++) c[i + 1] = c[i] + uv[i];
        for (int i = 0; i < n; i++) { int a = Math.max(0, i - h), b = Math.min(n, i + h + 1); y[i] = (float) (uv[i] - (c[b] - c[a]) / (b - a)); }
        return y;
    }
    /** Half the height of a row in microvolts: holds 99.8 % of the samples, 200 or more, so that a single spike does not flatten the beats. */
    static float half(float[] y) {
        if (y.length == 0) return 200f;
        float[] a = new float[y.length]; for (int i = 0; i < a.length; i++) a[i] = Math.abs(y[i]);
        Arrays.sort(a);
        return Math.max(200f, a[Math.min(a.length - 1, (int) (a.length * 0.998))] * 1.1f);
    }

    static final String NOT_YOURS = "Public recording, not yours";
    static final String COUNTS_NOTE = "The counts say nothing about your heart, and they are not the chance that your own reading is right.";
}
