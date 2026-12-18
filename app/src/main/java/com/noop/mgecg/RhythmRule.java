package com.noop.mgecg;

// FILE VERSION 0.145.0 (17 Dec 2026): (ECG) OVERNIGHT 5 (P1b; agents beatbench and corpus): E1 EARLY_SHORT 0.82 -> 0.80 and EARLY_CHAIN (the pause after an early beat does not block the next early beat: bigeminy / trigeminy chains) for the early flags and count; the E2 uneven check still drops the union of the 0.82 flags (EARLY_SHORT_UNEVEN, kept by name) and the 0.80 flags. His 578 readings (386 heart): 0 words worse, 1 false 'Early beats' fixed (29 Nov 03:47), 8 / 8 analysable true early beats kept, 9 false flags removed (2 / 2 with H10 cover confirmed false), HR / RMSSD / AF state unchanged 578 / 578. PhysioNet held-out halves: V beats caught +36 % (MIT MLII 994 -> 1,351 of 2,723), PPV .853 -> .886, false early 4.02 -> 3.85 per 1,000 N, S caught 168 -> 167 (MIT) and 75 -> 68 of 235 (Icentia); sinus 'Regular' counts unchanged on MIT / AFDB / Icentia (noise bench at R / noise ratio 11.5: 37 -> 38); OVERNIGHT 6 (review145c NIT 1): this header line reworded; words differ from base in 12 of 2,288 windows (5 better, 6 worse, all from the 0.80 cut).
// FILE VERSION 0.122.0 (7 Dec 2026, B122E, audit AUD-ECG 5): strapNote words: the strap's result 6 is WHOOP's "Inconclusive" (StrapVerdict), not "irregular" (constant STRAP_INCONCLUSIVE,
//   STRAP_IRREGULAR kept as its old name). strapNote has no caller in the app at 0.122.0 (words only).
// FILE VERSION 0.109.0 (3 Dec 2026, builder B1): NEW, pure Java (no Android). The rhythm word and the early-beat count of a reading, X11 R1 (+ R1d):
//   E1 early beat (replaces AfScreen.earlyBeats for Result.early), E2 uneven count, R1 word order (early beats and uneven gaps are judged AHEAD of the timing model),
//   R1d (post hoc): no early-beat count when the word is "AF-like pattern"; a shape-blocked reading says "Early beats" only when the gaps are not uneven,
//   E: the optional strap-disagreement note. Exact rules and constants: X11/method.txt sections B, C, D, E (registered 3 Dec 21:13 UTC, X11/registered.txt).
// Scores (X11/rhythm_eval.csv, 213 units; correct / wrong / not judged):
//   0.108.2 DEV 104/7/5 of 116, TEST 83/4/10 of 97;  R1 DEV 110/2/4, TEST 86/3/8 (CONFIRMED);  R1 + R1d DEV 109/2/5, TEST 85/3/9 (INFERRED).
//   Early beats TP/FP/FN: 0.108.2 DEV 47/22/19, TEST 12/15/2;  E1 DEV 56/4/10, TEST 14/9/0;  E1 + R1d FP DEV 1, TEST 2.
//   Reproduced exactly by this class (B1/build/test/HarnessB1.java).
// Do NOT add X1 I2 ("never Regular when the strap says 4 or 6"): on his heart the strap's 6 comes from strap extra beats (X11 I5, crossref R6 / U1).

/**
 * Early beats, uneven gaps and the rhythm word, on the analyser's beat intervals.
 *
 * Input arrays are the analyser's intervals in ms (Result.rrMs = rrRuns flattened), bad-shape flags (Result.rrBad), interval end times in s (Result.rrTimeS)
 * and run bounds (see NnFilter.bounds / NnFilter.boundsFromTimes: bounds[r] .. bounds[r+1]-1 = run r). Null bounds = one run. All methods are safe on null,
 * empty and short input.
 *
 * E1 (X11/method.txt B): interval i of a run (0 <= i <= n-2) ends on an early beat iff, with L = median of rr[i-4..i-1] and rr[i+2..i+5] (inside the run,
 *   >= 2 values, else skip), rr[i] < 0.82 L and rr[i+1] > 1.08 L and (i is the run's first interval or rr[i-1] <= 1.08 L). Bad-shape intervals are used.
 * E2 (C): per run, drop bad intervals and both intervals (i, i+1) of every early beat; on the rest v (in order), v[j] is uneven iff |v[j] - m| > 0.10 m,
 *   m = median of up to 2 remaining neighbours each side. Runs with fewer than 5 remaining contribute nothing. uneven = C >= 5 and C / K >= 0.12.
 * R1 (D), in order: 1 not a heart record -> Not judged; 2 AF-like (afState AF_LIKE or timing model strong) -> AF-like pattern;
 *   3 shape-blocked: E >= 3 (R1d: and not uneven) -> Early beats, else blockedUneven -> Inconclusive, else Not judged; 4 fewer than 10 intervals -> Not judged;
 *   5 E >= 2: uneven -> Inconclusive, else Early beats; 6 uneven -> Inconclusive; 7 afState IRREGULAR or timing model IRREGULAR -> Inconclusive;
 *   8 timing model REGULAR -> Regular, else Not judged. One early beat (E = 1) leaves "Regular"; the Early beats tile shows 1.
 * Sources: X11/rhfeat.py early_flags / irregular_share / features, X11/rh_eval.py new_stmt, X11/r1d.py stmt_d, X11/rh_final.py (Python reference).
 */
final class RhythmRule {
    private RhythmRule() { }

    // ---- E1
    /** Early beat: short interval below EARLY_SHORT x L, then a pause above EARLY_PAUSE x L; L = centred median of up to EARLY_REF_SIDE each side (>= EARLY_MIN_REF). */
    // was: static final double EARLY_SHORT = 0.82, EARLY_PAUSE = 1.08;      // 0.145.0 ECG (was)
    static final double EARLY_SHORT = 0.80, EARLY_PAUSE = 1.08;      // 0.145.0 ECG: P1b: 0.82 -> 0.80 (MIT-BIH / Icentia11k, fitted on odd records, tested on even and back)
    /** P1b: the E2 uneven check still drops the beats this older cut flags (with the 0.80 flags, the union), so no interval between 0.80 and 0.82 of L counts as uneven. */      // 0.145.0 ECG
    static final double EARLY_SHORT_UNEVEN = 0.82;      // 0.145.0 ECG
    /** P1b: an interval that is the pause after an early beat (flag at i - 2) does not block the next early beat (bigeminy / trigeminy chains). false = as 0.109.0. */      // 0.145.0 ECG
    static final boolean EARLY_CHAIN = true;      // 0.145.0 ECG
    static final int EARLY_REF_SIDE = 4, EARLY_MIN_REF = 2;
    // ---- E2
    static final double UNEVEN_FRAC = 0.10;
    static final int UNEVEN_SIDE = 2, UNEVEN_MIN_RUN = 5, UNEVEN_MIN_COUNT = 5;
    static final double UNEVEN_MIN_SHARE = 0.12;
    // ---- R1
    static final int MIN_INTERVALS = 10, EARLY_WORD_MIN = 2, BLOCKED_EARLY_MIN = 3;
    /** R1d patches on (X11 I2d / I3d: SHIP). */
    static final boolean R1D = true;
    // ---- E strap note
    static final int STRAP_INCONCLUSIVE = 6, STRAP_IRREGULAR = STRAP_INCONCLUSIVE;      // 0.122.0: code 6 is WHOOP's "Inconclusive" (StrapVerdict.category); the old name kept
    static final double STRAP_HR_EXCESS_BPM = 2.0;

    /** Word codes. */
    static final int NOT_JUDGED = 0, AF_LIKE = 1, EARLY_BEATS = 2, INCONCLUSIVE = 3, REGULAR = 4;

    /** The timing features of one reading. */
    static final class Timing {
        public boolean[] early = new boolean[0];   // per interval: it ends on an early beat (E1)
        public int earlyCount;                     // E
        public int unevenCount;                    // C
        public int unevenOf;                       // K (intervals left after dropping bad and early-beat intervals, runs with >= 5 only)
        public double unevenShare = Double.NaN;    // C / K
        public boolean uneven;                     // C >= 5 and C / K >= 0.12

        public String toLog() {
            return String.format(java.util.Locale.US, "R1 early=%d uneven=%d/%d (%.3f) %b", earlyCount, unevenCount, unevenOf, unevenShare, uneven);
        }
    }

    /** The word and how it was reached. */
    static final class Decision {
        public int word = NOT_JUDGED;
        public int step;                    // 1..8 of X11/method.txt D
        public boolean showEarlyCount = true;   // R1d: false when the word is AF-like (the tile shows a dash)
        /** Caption for the steps that are new in 0.109.0 (3 with Early beats, 5, 6); null = keep the report's existing caption for that step. */
        public String caption;
        /** Colour var for the new captions ("var(--amber)"), null otherwise. */
        public String colour;
    }

    // ------------------------------------------------------------------ E1 / E2

    /** E1 flags (bounds = runs). */
    static boolean[] earlyFlags(double[] rr, int[] bounds) {
        return earlyFlags(rr, bounds, EARLY_SHORT, EARLY_PAUSE);
    }

    static boolean[] earlyFlags(double[] rr, int[] bounds, double shortFrac, double pauseFrac) {
        int n = rr == null ? 0 : rr.length;
        boolean[] f = new boolean[n];
        if (n < 2) return f;
        double[] buf = new double[2 * EARLY_REF_SIDE];
        int[] b = NnFilter.safeBounds(bounds, n);
        for (int r = 0; r + 1 < b.length; r++) {
            int from = b[r], to = b[r + 1];
            for (int i = from; i < to - 1; i++) {
                int c = 0;
                for (int q = Math.max(from, i - EARLY_REF_SIDE); q < i; q++) buf[c++] = rr[q];
                for (int q = i + 2; q < Math.min(to, i + 2 + EARLY_REF_SIDE); q++) buf[c++] = rr[q];
                if (c < EARLY_MIN_REF) continue;
                double L = NnFilter.median(buf, c);
                // was: if (rr[i] < shortFrac * L && rr[i + 1] > pauseFrac * L && (i == from || rr[i - 1] <= pauseFrac * L)) f[i] = true;      // 0.145.0 ECG (was)
                if (rr[i] < shortFrac * L && rr[i + 1] > pauseFrac * L && (i == from || rr[i - 1] <= pauseFrac * L || (EARLY_CHAIN && i - 2 >= from && f[i - 2]))) f[i] = true;      // 0.145.0 ECG: P1b: EARLY_CHAIN
            }
        }
        return f;
    }

    /** E: number of early beats. */
    static int earlyCount(double[] rr, int[] bounds) {
        int e = 0;
        for (boolean x : earlyFlags(rr, bounds)) if (x) e++;
        return e;
    }

    /** Times (s, Result.rrTimeS clock = end of interval i) of the flagged early beats. */
    static double[] earlyTimes(boolean[] early, double[] rrTimeS) {
        if (early == null || rrTimeS == null) return new double[0];
        int c = 0, n = Math.min(early.length, rrTimeS.length);
        for (int i = 0; i < n; i++) if (early[i]) c++;
        double[] t = new double[c];
        c = 0;
        for (int i = 0; i < n; i++) if (early[i]) t[c++] = rrTimeS[i];
        return t;
    }

    /** E1 + E2 on one reading. */
    static Timing timing(double[] rr, boolean[] bad, int[] bounds) {
        return timing(rr, bad, bounds, EARLY_SHORT, EARLY_PAUSE);
    }

    static Timing timing(double[] rr, boolean[] bad, int[] bounds, double shortFrac, double pauseFrac) {
        Timing t = new Timing();
        int n = rr == null ? 0 : rr.length;
        t.early = earlyFlags(rr, bounds, shortFrac, pauseFrac);
        for (boolean x : t.early) if (x) t.earlyCount++;
        boolean[] dropE = earlyFlags(rr, bounds, EARLY_SHORT_UNEVEN, pauseFrac);      // 0.145.0 ECG: P1b: the uneven check drops the union of the 0.82 and the early flags
        for (int q = 0; q < dropE.length && q < t.early.length; q++) dropE[q] |= t.early[q];      // 0.145.0 ECG
        if (n == 0) return t;
        int[] b = NnFilter.safeBounds(bounds, n);
        double[] v = new double[n];
        double[] buf = new double[2 * UNEVEN_SIDE];
        int C = 0, K = 0;
        for (int r = 0; r + 1 < b.length; r++) {
            int from = b[r], to = b[r + 1], m = 0;
            for (int i = from; i < to; i++) {
                // was: boolean drop = (bad != null && i < bad.length && bad[i]) || t.early[i] || (i > from && t.early[i - 1]);      // 0.145.0 ECG (was)
                boolean drop = (bad != null && i < bad.length && bad[i]) || dropE[i] || (i > from && dropE[i - 1]);      // 0.145.0 ECG
                if (!drop) v[m++] = rr[i];
            }
            if (m < UNEVEN_MIN_RUN) continue;
            for (int j = 0; j < m; j++) {
                int c = 0;
                for (int q = Math.max(0, j - UNEVEN_SIDE); q < j; q++) buf[c++] = v[q];
                for (int q = j + 1; q < Math.min(m, j + 1 + UNEVEN_SIDE); q++) buf[c++] = v[q];
                double med = NnFilter.median(buf, c);
                if (Math.abs(v[j] - med) > UNEVEN_FRAC * med) C++;
            }
            K += m;
        }
        t.unevenCount = C; t.unevenOf = K;
        t.unevenShare = K == 0 ? Double.NaN : C / (double) K;
        t.uneven = K > 0 && C >= UNEVEN_MIN_COUNT && t.unevenShare >= UNEVEN_MIN_SHARE;
        return t;
    }

    // ------------------------------------------------------------------ R1 word

    /**
     * The rhythm word (R1 + R1d as shipped).
     * @param notHeart        Result.notHeart != null
     * @param afLike          final afState == AfScreen.AF_LIKE || (rhythm != null && rhythm.strong)
     * @param screenIrregular afState == AfScreen.IRREGULAR || (rhythm != null && rhythm.verdict == EcgRhythm.Verdict.IRREGULAR)
     * @param timingRegular   rhythm != null && rhythm.verdict == EcgRhythm.Verdict.REGULAR
     * @param shapeBlocked    Result.shapeBlocked
     * @param blockedUneven   Result.blockedUneven
     * @param intervals       Result.intervals
     * @param t               timing(...) of the same reading (null = no intervals)
     */
    static Decision decide(boolean notHeart, boolean afLike, boolean screenIrregular, boolean timingRegular,
                           boolean shapeBlocked, boolean blockedUneven, int intervals, Timing t) {
        return decide(notHeart, afLike, screenIrregular, timingRegular, shapeBlocked, blockedUneven, intervals, t, R1D);
    }

    /** r1d false = R1 exactly as registered (for tests). */
    static Decision decide(boolean notHeart, boolean afLike, boolean screenIrregular, boolean timingRegular,
                           boolean shapeBlocked, boolean blockedUneven, int intervals, Timing t, boolean r1d) {
        Decision d = new Decision();
        int E = t == null ? 0 : t.earlyCount;
        boolean uneven = t != null && t.uneven;
        if (notHeart) { d.word = NOT_JUDGED; d.step = 1; return d; }
        if (afLike) { d.word = AF_LIKE; d.step = 2; d.showEarlyCount = !r1d; return d; }
        if (shapeBlocked) {
            d.step = 3;
            if (E >= BLOCKED_EARLY_MIN && !(r1d && uneven)) {
                d.word = EARLY_BEATS; d.colour = "var(--amber)";
                d.caption = earlyWord(E) + " (beats that came sooner than expected, followed by a pause). Some beats had an odd shape, so the rest of the rhythm was not judged. This is not a diagnosis.";
            } else d.word = blockedUneven ? INCONCLUSIVE : NOT_JUDGED;
            return d;
        }
        if (intervals < MIN_INTERVALS) { d.word = NOT_JUDGED; d.step = 4; return d; }
        if (E >= EARLY_WORD_MIN) {
            d.step = 5; d.colour = "var(--amber)";
            if (uneven) {
                d.word = INCONCLUSIVE;
                d.caption = earlyWord(E) + " (beats that came sooner than expected, followed by a pause), and " + unevenPhrase(t)
                        + ". Frequent early beats, movement, poor contact or an irregular rhythm can cause this. This is not a diagnosis.";
            } else {
                d.word = EARLY_BEATS;
                d.caption = "Regular rhythm with " + earlyWord(E).toLowerCase(java.util.Locale.UK)
                        + " (beats that came sooner than expected, followed by a pause). Occasional early beats are common. This is not a diagnosis.";
            }
            return d;
        }
        if (uneven) {
            d.word = INCONCLUSIVE; d.step = 6; d.colour = "var(--amber)";
            d.caption = capital(unevenPhrase(t)) + ". Movement, poor contact, early beats or an irregular rhythm can cause this. This is not a diagnosis.";
            return d;
        }
        if (screenIrregular) { d.word = INCONCLUSIVE; d.step = 7; return d; }
        d.step = 8;
        d.word = timingRegular ? REGULAR : NOT_JUDGED;
        return d;
    }

    /** The word as shown on the report tile. */
    static String wordText(int word) {
        switch (word) {
            case AF_LIKE: return "AF-like pattern";
            case EARLY_BEATS: return "Early beats";
            case INCONCLUSIVE: return "Inconclusive";
            case REGULAR: return "Regular";
            default: return "Not judged";
        }
    }

    private static String earlyWord(int e) {
        return e + (e == 1 ? " early beat" : " early beats");
    }

    private static String unevenPhrase(Timing t) {
        return t.unevenCount + " of " + t.unevenOf + " beat gaps differed by more than 10 % from their neighbours";
    }

    private static String capital(String s) {
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    // ------------------------------------------------------------------ E: strap-disagreement note (report only)

    /**
     * Optional caption when the strap's own verdict (R16 result byte) is 6 (Inconclusive: the strap could not classify the reading). X11/method.txt E, X11 I4.
     * @param strapResult  strap result code (6 = Inconclusive); anything else -> null
     * @param word         decide(...).word
     * @param strapHrByte  the strap's HR byte of its verdict record (bpm), NaN if none
     * @param ourHrBpm     our HR over the same window (windowHr), NaN if none
     * @param strapN1      the strap's beat count n1 of its 118 record, -1 if none
     * @param ourBeats     our beats in the same window (windowBeats), -1 if none
     * @return the sentence, or null when nothing should be shown
     */
    static String strapNote(int strapResult, int word, double strapHrByte, double ourHrBpm, int strapN1, int ourBeats) {
        if (strapResult != STRAP_INCONCLUSIVE) return null;
        if (word == EARLY_BEATS || word == INCONCLUSIVE) return "The strap's own check could not classify this reading either (its result: inconclusive).";
        if (word != REGULAR) return null;
        double ex = strapHrByte - ourHrBpm;
        if (!Double.isNaN(ex) && ex >= STRAP_HR_EXCESS_BPM)
            return "The strap could not classify this reading (its result: inconclusive); it counted about " + Math.round(ex) + " bpm more than the beats we found, which usually means it counted extra beats.";
        if (strapN1 >= 0 && ourBeats >= 0 && strapN1 > ourBeats) {
            int k = strapN1 - ourBeats;
            return "The strap could not classify this reading (its result: inconclusive); it counted " + k + (k == 1 ? " beat" : " beats") + " more than we found in the same 30 seconds, which usually means it counted extra beats.";
        }
        return null;
    }

    /** Beat times (s, Result.rrTimeS clock): the start of each run's first interval and the end of every interval. */
    static double[] beatTimes(double[] rrMs, double[] rrTimeS, int[] bounds) {
        int n = rrMs == null || rrTimeS == null ? 0 : Math.min(rrMs.length, rrTimeS.length);
        if (n == 0) return new double[0];
        int[] b = NnFilter.safeBounds(bounds, n);
        int runs = 0;
        for (int r = 0; r + 1 < b.length; r++) if (b[r + 1] > b[r]) runs++;
        double[] t = new double[n + runs];
        int c = 0;
        for (int r = 0; r + 1 < b.length; r++) {
            if (b[r + 1] <= b[r]) continue;
            t[c++] = rrTimeS[b[r]] - rrMs[b[r]] / 1000.0;
            for (int i = b[r]; i < b[r + 1]; i++) t[c++] = rrTimeS[i];
        }
        return t;
    }

    /** Our beats in [fromS - 0.02, toS) (X4 extract.py our_n1: toS = B + 30.289 s on the lead-on clock mapped to the record). */
    static int windowBeats(double[] beatS, double fromS, double toS) {
        if (beatS == null) return -1;
        int c = 0;
        for (double x : beatS) if (x >= fromS - 0.02 && x < toS) c++;
        return c;
    }

    /** Our HR over [fromS - 0.02, fromS + 29.5] = 60 / median gap between consecutive beats in it (X4 extract.py our_hr_B30; needs > 3 beats), NaN otherwise. */
    static double windowHr(double[] beatS, double fromS) {
        if (beatS == null) return Double.NaN;
        int c = 0;
        for (double x : beatS) if (x >= fromS - 0.02 && x <= fromS + 29.5) c++;
        if (c <= 3) return Double.NaN;
        double[] w = new double[c];
        c = 0;
        for (double x : beatS) if (x >= fromS - 0.02 && x <= fromS + 29.5) w[c++] = x;
        java.util.Arrays.sort(w);
        double[] d = new double[c - 1];
        for (int i = 1; i < c; i++) d[i - 1] = w[i] - w[i - 1];
        java.util.Arrays.sort(d);
        int m = d.length;
        double med = (m & 1) == 1 ? d[m / 2] : (d[m / 2 - 1] + d[m / 2]) / 2.0;
        return med > 0 ? 60.0 / med : Double.NaN;
    }

    /** Run bounds from adjacency flags (RhythmLogic.Gaps.adj: adj[k] = gap k starts where gap k-1 ended). */
    static int[] boundsFromAdj(boolean[] adj) {
        int n = adj == null ? 0 : adj.length;
        if (n == 0) return new int[] { 0 };
        int runs = 1;
        for (int k = 1; k < n; k++) if (!adj[k]) runs++;
        int[] b = new int[runs + 1];
        int r = 1;
        for (int k = 1; k < n; k++) if (!adj[k]) b[r++] = k;
        b[runs] = n;
        return b;
    }
}
