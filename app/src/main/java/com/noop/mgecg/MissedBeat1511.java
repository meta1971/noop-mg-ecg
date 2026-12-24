package com.noop.mgecg;

// FILE VERSION 0.151.1 (23 Dec 2026): (READFIX) words for a reading that is Inconclusive only because of one to three gaps about twice the usual one: a beat may have been missed, or the heart may have paused. No state, limit or AF result changes.

import java.util.Arrays;
import java.util.Collections;

final class MissedBeat1511 {
    private MissedBeat1511() { }

    static final double LO = 1.8, HI = 2.2;      // as AfScreen.repair splits a missed beat
    static final int MAX = 3, SIDE = 3;
    static final String ONE = "One gap was about twice the usual one: a beat may have been missed, or the heart may have paused. Hold still and repeat.";
    static final String FEW = " gaps were about twice the usual one: beats may have been missed, or the heart may have paused. Hold still and repeat.";

    /** The gaps close to twice the middle of the up to three before and after them; -1 when a gap touches an odd-shaped beat. */
    static int doubles(double[] rr, boolean[] bad, double[] fixed) {
        int c = 0, o = 0;
        for (int i = 0; i < rr.length; i++) {
            int a = Math.max(0, i - SIDE), b = Math.min(rr.length, i + SIDE + 1), k = 0; double[] nb = new double[b - a - 1];
            for (int j = a; j < b; j++) if (j != i) nb[k++] = rr[j];
            double med = k < 3 ? Double.NaN : EcgR16Analyzer.medianOf(nb);
            if (rr[i] >= LO * med && rr[i] <= HI * med) { if (bad != null && i < bad.length && bad[i]) return -1; c++; fixed[o++] = rr[i] / 2; fixed[o++] = rr[i] / 2; } else fixed[o++] = rr[i];
        }
        return c;
    }

    /** The sentence, "" when the uneven look does not come from such gaps alone: with them halved the same checks (AF screen, uneven gaps, early beats and, when it said irregular, the timing model) must find the rest regular. Pure. */
    static String note(double[] rr, boolean[] bad, boolean model) {
        if (rr == null || rr.length < 20) return "";
        double[] f = new double[2 * rr.length]; int c = doubles(rr, bad, f);
        if (c < 1 || c > MAX) return "";
        f = Arrays.copyOf(f, rr.length + c);
        RhythmRule.Timing t = RhythmRule.timing(f, null, null);
        if (t.uneven || t.earlyCount > 0) return "";
        if (f.length >= AfScreen.MIN_WINDOW && AfScreen.screen(Collections.singletonList(f)).state != AfScreen.NOT_AF_LIKE) return "";
        if (model && EcgRhythm.analyzeIntervals(f).verdict != EcgRhythm.Verdict.REGULAR) return "";
        return c == 1 ? ONE : c + FEW;
    }
    static String note(EcgR16Analyzer.Result r) {
        try { return r == null || r.notHeart != null || r.hrGuard != null || r.shapeBlocked ? "" : note(r.rrMs, r.rrBad, r.rhythm != null && r.rhythm.verdict == EcgRhythm.Verdict.IRREGULAR); } catch (RuntimeException e) { return ""; }
    }

    /** The rhythm tile with the sentence added under 'Inconclusive'; every other word, and the word and colour themselves, stay as they are. */
    static String[] words(EcgR16Analyzer.Result r, String[] tile) {
        if (tile == null || !"Inconclusive".equals(tile[0])) return tile;
        String n = note(r); return n.isEmpty() ? tile : new String[] { tile[0], n + " " + tile[1], tile[2] };
    }
    /** The same for the result card on the ECG screen. */
    static String card(EcgR16Analyzer.Result r, String word) { String n = "Inconclusive".equals(word) ? note(r) : ""; return n.isEmpty() ? "" : "<br><small>" + n + "</small>"; }
}
