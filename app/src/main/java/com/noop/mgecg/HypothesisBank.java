package com.noop.mgecg;
// FILE VERSION 0.146.0 (18 Dec 2026): (BATTERY) NEW, pure Java (no Android). The ECG battery's hypothesis bank: candidate rules per open decode item, seeded from the 0.146.0 brief
//   (ECGV numbers), each candidate dropped at its first mismatch with a reading, an item SETTLED only when one candidate is left and two readings agree with it. State is the
//   append-only battery_bank.csv (one row per test), so a session resumes after any interruption by replaying the rows over the seeds. Bisection picks the next parameter.
//   FIX146 (review B3): a reading adds SUPPORT to a candidate only when it decides something about THAT candidate: it singles it out (every other live candidate predicted a
//   different, non-ambiguous value) or it is the only candidate live. A reading where the live candidates agree (or the candidate shares its value with a rival) drops the
//   mismatching ones but supports none, so one step reading can never settle an item (the reviewer's reproduction: r1 all 35, r2 floor / round, r3 the window end -> OPEN, one
//   reading for the survivor; the next agreeing reading settles it). Each T row carries its flag in the note (I = may support, U = not); replay() honours it (rows without a flag
//   are judged again from the replayed state). DELTA (review D3): narrow() (AFRULE) follows the same rule: a family gains support only when the reading drops every other live
//   family (or it is the only one live), with the same I / U note on its N rows, honoured by replay().
// FILE VERSION 0.147.0 (19 Dec 2026): (L2) seeded() adds the items of the ECGLAB / ECGH10B designs (l2Items: SEARCHB, HRVWIN, HRBYTE, D119, HRVP); the 0.146.0 items are unchanged.

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Items (labels: the candidate sets are INFERRED from ECGV / ecgopen; every rule stays OPEN until the readings settle it):
 *   N1END   n1 window end E in (30,278, 30,299] strap ms, a beat q counted iff q < E; beats on the 8-ms grid (118 A / B multiples of 8: OBSERVED), so four classes (lo, hi]
 *           with edges 30280 / 30288 / 30296 (the last counted tick 30272 / 30280 / 30288 / 30296).
 *   RES6    result 6 = at least K intervals in window W off the window median by more than t: t in [9.9, 11.9) %, K 3-5, W [B, 30289) or [B, B + 30000]. The t classes [lo, hi) have
 *           edges at 10.4 and 11.2 %: at a 1000 ms base the deviations a design can place exactly on the 8-ms grid are multiples of 0.8 % (96, 104, 112 ms).
 *   NRULE   N = floor(30000 / median) on 8-ms beats or round(30000 / median) on 2-ms beats, over [B, 30289) or [B, B + 30000).
 *   DET     detector threshold T in (0.36, 0.49] x R, classes (lo, hi] of 0.01: a beat of ratio r is counted iff r >= T.
 *   REFR    refractory R in [100, 400) ms, classes [lo, hi) of 20 ms: a second peak d ms after a beat is counted iff d > R.
 *   HRVF    RMSSD filter f in [0.20, 0.40) x median, classes [lo, hi) of 0.02: a pair with |dRR| = x median is kept iff x <= f.
 *   AFRULE  result 4 iff stat >= theta, stat = CV, SD1 / mean RR or SD1 / SD2 (version space: each family keeps the interval of theta still possible).
 *   G7T     G7 readings: B = the first beat after T, T in [6,501, 6,608), classes [lo, hi) on the 8-ms grid.
 * The open / closed side of each class is chosen so that a design placed exactly on a class edge decides both neighbours (bisection without an ambiguous class).
 *   ID119_N / ID119_N1 / ID119_F13 / ID119_F17 / ID119_Q / ID118_8MS   the identities (one candidate HOLDS each; a failing reading drops it).
 */
final class HypothesisBank {
    static final String FILE = "battery_bank.csv";
    static final String HEADER = "ms,reading,item,cand,kind,pred,obs,stat,note";
    /** Prediction value meaning 'this candidate does not decide on this reading'. */
    static final int AMBIGUOUS = -1;

    static final class Cand {
        final String id; final double lo, hi;      // the parameter range it stands for (NaN when not numeric)
        final String[] tags;                        // RES6: {t lo, t hi, K, W}; NRULE: {fn, grid, window}
        boolean alive = true; int support; String droppedBy = "";
        double vlo, vhi;                            // version space (AFRULE): theta still possible in (vlo, vhi]
        Cand(String id, double lo, double hi, String... tags) { this.id = id; this.lo = lo; this.hi = hi; this.tags = tags; vlo = lo; vhi = hi; }
        String tag(int i) { return i < tags.length ? tags[i] : ""; }
    }

    static final class Item {
        final String id, title, unit; final List<Cand> cands = new ArrayList<>(); int readings; final boolean numeric, versionSpace;
        Item(String id, String title, String unit, boolean numeric, boolean vs) { this.id = id; this.title = title; this.unit = unit; this.numeric = numeric; this.versionSpace = vs; }
        Cand cand(String c) { for (Cand x : cands) if (x.id.equals(c)) return x; return null; }
        List<Cand> alive() { List<Cand> l = new ArrayList<>(); for (Cand c : cands) if (c.alive) l.add(c); return l; }
        /** One candidate left and two readings agree with it. */
        boolean settled() { List<Cand> a = alive(); return a.size() == 1 && a.get(0).support >= 2; }
        boolean refuted() { return alive().isEmpty(); }
        String state() {
            List<Cand> a = alive();
            if (a.isEmpty()) return "REFUTED (no candidate left)";
            if (settled()) { Cand c = a.get(0); return "SETTLED " + c.id + (versionSpace ? String.format(Locale.US, " theta in (%.4f, %.4f]", c.vlo, c.vhi) : "") + " (" + c.support + " readings)"; }
            return "OPEN " + a.size() + " of " + cands.size() + " left" + (a.size() == 1 ? " (" + a.get(0).id + ", " + a.get(0).support + " reading agrees, 2 needed)" : "");
        }
    }

    final Map<String, Item> items = new LinkedHashMap<>();
    private final List<String> rows = new ArrayList<>();
    private long clock = -1;      // fixed time for tests; -1 = System.currentTimeMillis()

    // ------------------------------------------------------------------ seeds (BRIEF 0.146.0, ECGV)
    static HypothesisBank seeded() {
        HypothesisBank b = new HypothesisBank();
        Item e = b.add(new Item("N1END", "n1 window end", "strap ms", true, false));
        double[] edges = { 30278, 30280, 30288, 30296, 30299 };
        for (int i = 0; i + 1 < edges.length; i++) e.cands.add(new Cand(String.format(Locale.US, "E_%d-%d", (int) edges[i], (int) edges[i + 1]), edges[i], edges[i + 1]));
        Item r = b.add(new Item("RES6", "result 6 rule (threshold, count, window)", "% / count / window", false, false));
        double[] te = { 9.9, 10.4, 11.2, 11.9 };
        for (int ti = 0; ti + 1 < te.length; ti++) { double tl = te[ti], th = te[ti + 1]; for (int k = 3; k <= 5; k++) for (String w : new String[] { "W30289", "WB30" })
            r.cands.add(new Cand(String.format(Locale.US, "t%.1f-%.1f_K%d_%s", tl, th, k, w), tl, th, String.format(Locale.US, "%.1f", tl), String.format(Locale.US, "%.1f", th), String.valueOf(k), w)); }
        Item n = b.add(new Item("NRULE", "N rule", "beats", false, false));
        for (String fn : new String[] { "floor8", "round2" }) for (String w : new String[] { "W30289", "WB30" }) n.cands.add(new Cand(fn + "_" + w, Double.NaN, Double.NaN, fn.substring(0, fn.length() - 1), fn.substring(fn.length() - 1), w));
        Item d = b.add(new Item("DET", "detector threshold", "x R", true, false)); bins(d, 0.36, 0.49, 0.01, "T_%.2f-%.2f");
        Item f = b.add(new Item("REFR", "refractory period", "ms", true, false)); bins(f, 100, 400, 20, "R_%.0f-%.0f");
        Item h = b.add(new Item("HRVF", "RMSSD pair filter", "x median", true, false)); bins(h, 0.20, 0.40, 0.02, "f_%.2f-%.2f");
        Item a = b.add(new Item("AFRULE", "AF rule (statistic, then threshold)", "statistic", false, true));
        a.cands.add(new Cand("CV", 0.0, 0.5)); a.cands.add(new Cand("SD1N", 0.0, 0.6)); a.cands.add(new Cand("RATIO", 0.0, 5.0));
        Item g = b.add(new Item("G7T", "G7 start threshold T", "strap ms", true, false));
        double[] ge = new double[15]; ge[0] = 6501; for (int i = 1; i < 15; i++) ge[i] = 6496 + 8 * i;      // 6501, 6504, 6512, ..., 6608
        for (int i = 0; i + 1 < ge.length; i++) g.cands.add(new Cand(String.format(Locale.US, "T_%d-%d", (int) ge[i], (int) ge[i + 1]), ge[i], ge[i + 1]));
        String[][] ids = { { "ID119_N", "119 u32@1 = 118 N" }, { "ID119_N1", "119 u32@5 = max(118 n1 - 1, 0)" }, { "ID119_F13", "119 f32@13 = 100 u32@5 / N" }, { "ID119_F17", "119 f32@17 = 100 u32@9 / N" },
                           { "ID119_Q", "119 q0..q3 = quality counts of the 30 frames after the first frame with samples" }, { "ID118_8MS", "118 A and B multiples of 8 ms" } };
        for (String[] x : ids) { Item it = b.add(new Item(x[0], x[1], "", false, false)); it.cands.add(new Cand("HOLDS", Double.NaN, Double.NaN)); }
        l2Items(b);      // 0.147.0 L2: the items the ECGLAB / ECGH10B designs test
        return b;
    }
    private Item add(Item it) { items.put(it.id, it); return it; }
    // 0.147.0 L2 begin
    /** 0.147.0 L2: items of the ECGLAB D4 / ECGH10B designs (EcgDesigns.l2()) not in the 0.146.0 seeds: SEARCHB (A - B = 1.12 RR or RR + 103 ms), HRVWIN (the HRV byte's window of
     *  kept pairs), HRBYTE (the heart-rate byte's rule and window), D119 (what event 119's drop count counts), HRVP (the RR-RATIO family of the HRV filter, ECGH10B, OBSERVED-favoured:
     *  an RR dropped iff |RR - last kept RR| > p x last kept RR, p in [0.25, 0.33) in bins of 0.01), the rival of HRVF (the PAIR family, ECGLAB: a pair kept iff |dRR| <= f x median);
     *  the HRV-filter designs list both, so a reading can split them. DET, REFR, HRVF, RES6, NRULE, G7T and AFRULE are the 0.146.0 items. All OPEN. */
    static void l2Items(HypothesisBank b) {
        Item sb = b.add(new Item("SEARCHB", "search-back: A - B after a small 2nd beat", "ms", false, false)); sb.cands.add(new Cand("RR112", Double.NaN, Double.NaN)); sb.cands.add(new Cand("RRP103", Double.NaN, Double.NaN));
        Item hw = b.add(new Item("HRVWIN", "HRV byte window (kept pairs)", "pairs", false, false)); for (int p : new int[] { 29, 30, 31 }) hw.cands.add(new Cand("P" + p, p, p));
        Item hb = b.add(new Item("HRBYTE", "heart-rate byte rule", "bpm", false, false)); for (String c : new String[] { "ROUND_MEAN_B29", "ROUND_MEAN_N1", "FLOOR_MEAN_B29" }) hb.cands.add(new Cand(c, Double.NaN, Double.NaN));
        Item d1 = b.add(new Item("D119", "event 119 drop count", "count", false, false)); for (String c : new String[] { "OFF_RR", "OFF_PAIR", "SHORT_ONLY" }) d1.cands.add(new Cand(c, Double.NaN, Double.NaN));
        Item hp = b.add(new Item("HRVP", "HRV filter, RR-ratio family (ECGH10B): an RR dropped iff |RR - last kept RR| > p x last kept RR", "ratio", true, false)); bins(hp, 0.25, 0.33, 0.01, "p_%.2f-%.2f");      // audit L2: the rival of HRVF's pair family
    }
    // 0.147.0 L2 end
    private static void bins(Item it, double lo, double hi, double step, String fmt) {
        int n = (int) Math.round((hi - lo) / step); for (int i = 0; i < n; i++) { double a = lo + i * step, z = lo + (i + 1) * step; it.cands.add(new Cand(String.format(Locale.US, fmt, a, z), a, z)); }
    }

    Item item(String id) { return items.get(id); }
    void fixClock(long ms) { clock = ms; }
    private long now() { return clock >= 0 ? clock : System.currentTimeMillis(); }

    // ------------------------------------------------------------------ tests
    /** Predicts one candidate's outcome for the reading at hand: a value, or AMBIGUOUS. */
    interface Predictor { int predict(Cand c); }

    /** Tests every live candidate of an item against the observed value; a mismatch drops the candidate (first mismatch, never revived). Returns the candidates dropped. */
    int test(String reading, String itemId, Predictor p, int obs) {
        Item it = items.get(itemId); if (it == null || it.versionSpace) return 0;
        List<Cand> live = it.alive(); int[] pred = new int[live.size()];
        for (int i = 0; i < pred.length; i++) { int pr; try { pr = p.predict(live.get(i)); } catch (Throwable t) { pr = AMBIGUOUS; } pred[i] = pr; }
        int dropped = 0; boolean decided = false;
        for (int i = 0; i < pred.length; i++) {
            Cand c = live.get(i); int pr = pred[i];
            if (pr == AMBIGUOUS) continue;
            boolean inf = singles(pred, i, live.size());
            decided = true; row(reading, it.id, c.id, "T", pr, obs, Double.NaN, inf ? NOTE_INFORMATIVE : NOTE_UNINFORMATIVE);
            if (pr == obs) { if (inf) c.support++; } else { c.alive = false; c.droppedBy = reading; dropped++; }
        }
        if (decided) it.readings++;
        return dropped;
    }

    /** FIX146: the note of a T row: I = the reading singles this candidate out (it supports it when it agrees), U = it does not (no support). */
    static final String NOTE_INFORMATIVE = "I", NOTE_UNINFORMATIVE = "U";

    /** FIX146: the reading (predictions of every live candidate, AMBIGUOUS included) decides candidate i: it is the only one live, or its value is not ambiguous and every other live
     *  candidate predicted a different, non-ambiguous value. liveCount larger than the array = live candidates without a prediction (ambiguous). */
    static boolean singles(int[] predictions, int i, int liveCount) {
        if (liveCount == 1) return true;
        if (liveCount > predictions.length || predictions[i] == AMBIGUOUS) return false;
        for (int j = 0; j < predictions.length; j++) if (j != i && (predictions[j] == AMBIGUOUS || predictions[j] == predictions[i])) return false;
        return true;
    }
    /** FIX146: true when the reading singles out at least one live candidate (the readings that can add support at all). */
    static boolean informative(int[] predictions, int liveCount) { for (int i = 0; i < predictions.length; i++) if (singles(predictions, i, liveCount)) return true; return liveCount == 1; }

    /** Version space (AFRULE): each live family with its statistic; positive = the strap said 4. A family whose interval empties is dropped. */
    int narrow(String reading, String itemId, Map<String, Double> stats, boolean positive) {
        Item it = items.get(itemId); if (it == null || !it.versionSpace) return 0;
        List<Cand> live = it.alive(); boolean[] drops = new boolean[live.size()], tested = new boolean[live.size()];
        for (int i = 0; i < drops.length; i++) { Double s = stats.get(live.get(i).id); if (s == null || Double.isNaN(s)) continue; tested[i] = true; drops[i] = wouldEmpty(live.get(i), s, positive); }
        int dropped = 0; boolean any = false;
        for (int i = 0; i < drops.length; i++) {
            if (!tested[i]) continue;
            Cand c = live.get(i); double s = stats.get(c.id);
            boolean inf = singledByNarrow(drops, tested, i);      // DELTA (D3): support only when this reading drops every other live family (or it is the only one)
            any = true; row(reading, it.id, c.id, "N", AMBIGUOUS, positive ? 1 : 0, s, inf ? NOTE_INFORMATIVE : NOTE_UNINFORMATIVE);
            applyNarrow(c, s, positive, reading, inf); if (!c.alive) dropped++;
        }
        if (any) it.readings++;
        return dropped;
    }
    /** DELTA (D3): the narrowing would empty family c's interval. */
    private static boolean wouldEmpty(Cand c, double s, boolean positive) { double lo = positive ? c.vlo : Math.max(c.vlo, s), hi = positive ? Math.min(c.vhi, s) : c.vhi; return lo >= hi; }
    /** DELTA (D3): family i survives this reading and every other family live before it was tested and dropped by it (or there is no other). */
    static boolean singledByNarrow(boolean[] drops, boolean[] tested, int i) {
        if (!tested[i] || drops[i]) return false;
        for (int j = 0; j < drops.length; j++) if (j != i && !(tested[j] && drops[j])) return false;
        return true;
    }
    private static void applyNarrow(Cand c, double s, boolean positive, String reading, boolean support) {
        if (positive) c.vhi = Math.min(c.vhi, s); else c.vlo = Math.max(c.vlo, s);      // AF iff stat >= theta: a positive puts theta at or under s, a negative above s
        if (c.vlo >= c.vhi) { c.alive = false; c.droppedBy = reading; } else if (support) c.support++;
    }

    /** A note row (a reading skipped for an item and why), kept in the file for the record. */
    void note(String reading, String itemId, String why) { row(reading, itemId, "", "X", AMBIGUOUS, AMBIGUOUS, Double.NaN, why); }

    private void row(String reading, String item, String cand, String kind, int pred, int obs, double stat, String note) {
        rows.add(now() + "," + clean(reading) + "," + item + "," + clean(cand) + "," + kind + "," + pred + "," + obs + "," + (Double.isNaN(stat) ? "" : String.format(Locale.US, "%.6f", stat)) + "," + clean(note));
    }
    private static String clean(String s) { return s == null ? "" : s.replace(',', ';').replace('\n', ' '); }

    /** The rows written since the last drain (the caller appends them to battery_bank.csv). */
    List<String> drain() { List<String> l = new ArrayList<>(rows); rows.clear(); return l; }

    /** Rebuilds the state from battery_bank.csv lines (header and unknown lines skipped): the seeds, then every row in order. */
    static HypothesisBank replay(List<String> lines) {
        HypothesisBank b = seeded();
        if (lines == null) return b;
        java.util.Set<String> counted = new java.util.HashSet<>();
        List<String[]> rowsIn = new ArrayList<>();
        for (String ln : lines) {
            if (ln == null || ln.isEmpty() || ln.startsWith("ms,") || ln.startsWith("#")) continue;
            String[] c = ln.split(",", -1); if (c.length < 9) continue;
            rowsIn.add(c);
        }
        for (int i = 0; i < rowsIn.size(); i++) {
            String[] c = rowsIn.get(i);
            Item it = b.items.get(c[2]); if (it == null) continue;
            Cand cd = it.cand(c[3]); String kind = c[4];
            try {
                if (kind.equals("T")) {
                    // the T rows of one test (same reading and item, in a row): the support flag is taken BEFORE any of them drops a candidate, as test() does
                    int j = i; while (j + 1 < rowsIn.size() && rowsIn.get(j + 1)[4].equals("T") && rowsIn.get(j + 1)[1].equals(c[1]) && rowsIn.get(j + 1)[2].equals(c[2])) j++;
                    boolean[] inf = groupFlags(it, rowsIn, i, j);
                    boolean any = false;
                    for (int k = i; k <= j; k++) {
                        String[] g = rowsIn.get(k); Cand gc = it.cand(g[3]); if (gc == null || !gc.alive) continue;
                        int pr, ob; try { pr = Integer.parseInt(g[5]); ob = Integer.parseInt(g[6]); } catch (NumberFormatException e) { continue; }
                        if (pr == AMBIGUOUS) continue;
                        any = true;
                        if (pr == ob) { if (inf[k - i]) gc.support++; } else { gc.alive = false; gc.droppedBy = g[1]; }
                    }
                    if (any && counted.add(c[1] + "|" + c[2])) it.readings++;
                    i = j;
                    continue;
                }
                if (kind.equals("N")) {
                    // DELTA (D3): the N rows of one reading (same reading and item, in a row): flags from their notes, or judged again from the replayed state as narrow() does
                    int j = i; while (j + 1 < rowsIn.size() && rowsIn.get(j + 1)[4].equals("N") && rowsIn.get(j + 1)[1].equals(c[1]) && rowsIn.get(j + 1)[2].equals(c[2])) j++;
                    boolean[] inf = groupFlagsN(it, rowsIn, i, j);
                    boolean any = false;
                    for (int k = i; k <= j; k++) {
                        String[] g = rowsIn.get(k); Cand gc = it.cand(g[3]); if (gc == null || !gc.alive) continue;
                        double st; try { st = Double.parseDouble(g[7]); } catch (NumberFormatException e) { continue; }
                        any = true; applyNarrow(gc, st, "1".equals(g[6]), g[1], inf[k - i]);
                    }
                    if (any && counted.add(c[1] + "|" + c[2])) it.readings++;
                    i = j;
                    continue;
                }
                continue;
            } catch (NumberFormatException ignored) { }
        }
        return b;
    }

    /** DELTA (D3): the support flag of each N row [i, j] of one reading: its I / U note, else judged from the replayed state (the live families, which of them these rows empty). */
    private static boolean[] groupFlagsN(Item it, List<String[]> rowsIn, int i, int j) {
        boolean[] f = new boolean[j - i + 1];
        List<Cand> live = it.alive(); boolean[] drops = new boolean[live.size()], tested = new boolean[live.size()]; int[] rowOf = new int[live.size()]; java.util.Arrays.fill(rowOf, -1);
        for (int k = i; k <= j; k++) {
            String[] g = rowsIn.get(k); int li = live.indexOf(it.cand(g[3])); if (li < 0) continue;
            try { double st = Double.parseDouble(g[7]); tested[li] = true; drops[li] = wouldEmpty(live.get(li), st, "1".equals(g[6])); rowOf[li] = k - i; } catch (NumberFormatException ignored) { }
        }
        for (int li = 0; li < live.size(); li++) if (rowOf[li] >= 0) f[rowOf[li]] = singledByNarrow(drops, tested, li);
        for (int k = i; k <= j; k++) { String n = rowsIn.get(k)[8]; if (NOTE_INFORMATIVE.equals(n)) f[k - i] = true; else if (NOTE_UNINFORMATIVE.equals(n)) f[k - i] = false; }
        return f;
    }

    /** FIX146: the support flag of each T row [i, j] of one test: its I / U note, else (a row without one) judged from the replayed state as test() does: the predictions of the
     *  rows whose candidate is live, the item's live count (live candidates without a row were ambiguous). */
    private static boolean[] groupFlags(Item it, List<String[]> rowsIn, int i, int j) {
        boolean[] f = new boolean[j - i + 1];
        List<Integer> pr = new ArrayList<>(); List<Integer> at = new ArrayList<>();
        for (int k = i; k <= j; k++) { String[] g = rowsIn.get(k); Cand gc = it.cand(g[3]); if (gc == null || !gc.alive) continue; try { pr.add(Integer.parseInt(g[5])); at.add(k - i); } catch (NumberFormatException ignored) { } }
        int[] a = new int[pr.size()]; for (int k = 0; k < a.length; k++) a[k] = pr.get(k);
        int live = it.alive().size();
        for (int k = 0; k < a.length; k++) f[at.get(k)] = singles(a, k, live);
        for (int k = i; k <= j; k++) { String n = rowsIn.get(k)[8]; if (NOTE_INFORMATIVE.equals(n)) f[k - i] = true; else if (NOTE_UNINFORMATIVE.equals(n)) f[k - i] = false; }
        return f;
    }

    // ------------------------------------------------------------------ bisection
    /** Numeric items: the edge between the middle two live candidates (sorted by range): a design at this value splits them in halves (edges decide both neighbours); one candidate
     *  left but not yet confirmed twice: its lower or upper edge in turn. NaN when settled, refuted or not numeric. */
    double nextParam(String itemId) {
        Item it = items.get(itemId); if (it == null || !it.numeric) return Double.NaN;
        List<Cand> a = it.alive(); if (a.isEmpty()) return Double.NaN;
        java.util.Collections.sort(a, (x, y) -> Double.compare(x.lo, y.lo));
        if (a.size() == 1) return it.settled() ? Double.NaN : a.get(0).support % 2 == 0 ? a.get(0).lo : a.get(0).hi;      // one left, not yet twice confirmed: test at its edges (both decide it)
        return a.get(a.size() / 2).lo;
    }

    /** Version space: the middle of the live interval of a family (NaN when dead). */
    double midTheta(String itemId, String fam) { Item it = items.get(itemId); Cand c = it == null ? null : it.cand(fam); return c == null || !c.alive ? Double.NaN : 0.5 * (c.vlo + c.vhi); }

    /** How well a reading would split an item's live candidates: live count minus the largest group that would survive together (ambiguous ones survive with every group). 0 = useless. */
    static int splitScore(Item it, Predictor p) {
        List<Cand> a = it.alive(); Map<Integer, Integer> grp = new LinkedHashMap<>(); int amb = 0;
        for (Cand c : a) { int pr; try { pr = p.predict(c); } catch (Throwable t) { pr = AMBIGUOUS; } if (pr == AMBIGUOUS) amb++; else grp.put(pr, grp.containsKey(pr) ? grp.get(pr) + 1 : 1); }
        int big = 0; for (int v : grp.values()) big = Math.max(big, v);
        return grp.size() <= 1 ? 0 : a.size() - (big + amb);
    }

    /** Items not settled (refuted ones included: they stay open with no candidate). */
    List<String> open() { List<String> l = new ArrayList<>(); for (Item it : items.values()) if (!it.settled()) l.add(it.id); return l; }
    int settledCount() { int n = 0; for (Item it : items.values()) if (it.settled()) n++; return n; }

    /** One line per item: id, state. */
    String summary() { StringBuilder sb = new StringBuilder(); for (Item it : items.values()) sb.append(it.id).append(": ").append(it.state()).append(" [").append(it.readings).append(" readings]\n"); return sb.toString(); }
}
