package com.noop.mgecg;

// FILE VERSION 0.147.0 (19 Dec 2026): (M1) labLine: the card says how many lab / test readings the one exclusion rule left out of the series (TrendSeries.Series.labOut), beside the sensor-chip line.
// FILE VERSION 0.117.0 (6 Dec 2026): (B1) ECG cards on Baseline's usual (TrendStats.Usual.baseline): the headline quotes the middle 80 % (p10 to p90) of comparable earlier readings, the
// pill says "Just above your usual" when the newest reading is outside it by no more than its own error and "Above your usual" for a clear change; usualLine() and afeLine() are the
// card's two lines ("Your usual (evening readings): 61 to 69 bpm, the middle 80 % of 14 comparable readings in 30 days. Darker band: the middle half, 63 to 67 bpm." and the readings left
// out for the strap's sensor chip).
// FILE VERSION 0.122.0 (7 Dec 2026): (B122-R) three tiers of the one usual (UsualRule) for night cards and 'what changed': 'Within your usual', 'A little higher / lower than usual'
//   (NEUTRAL, grey words, not counted), 'Clearly higher / lower than usual' (more than one band width: coloured, counted). ECG cards on Baseline keep their words.
// FILE VERSION 0.108.0 (2 Dec 2026): headline(): the card line "today 62 bpm · usual 58–64 · up 3 on your usual" (Part list; the up / down words carry the kind the screen colours: green the better way, amber the other way, grey where the measure has no better direction or the value sits inside your usual band); usualChip(): the card's status pill from the same usual (TrendStats.usual), NEUTRAL = moved, no better direction.
// FILE VERSION 0.94.0 (26 Nov 2026): week(): the one sentence "what changed this week" (Part list, so the screen can colour the changed figures).
// FILE VERSION 0.49.0 (9 Nov 2026): the words of the Trends screen (status chips, trend lines, the pattern summary), pure Java so they can be tested off the phone.

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

final class TrendText {
    private TrendText() {}

    static final int LEARNING = 0, USUAL = 1, BETTER = 2, WATCH = 3, WARN = 4, NEUTRAL = 5;

    /** 0.108.0: false = the up / down word is grey while the value is still inside your usual band (a move inside your own middle half is not a change); true = coloured by direction whenever it moved. */
    static final boolean TINT_INSIDE = false;

    /** 0.108.0: Part kind of the up / down word: 1 the better way (green), 2 the other way (amber), 3 grey (no better direction, inside the band, or no usual yet). */
    static int moveKind(TrendSeries.Series s, TrendStats.Usual u) {
        if (u == null || !u.enough || s.good == 0 || Double.isNaN(u.delta)) return 3;
        if ((u.side == 0 || (!u.baseline && !u.clear)) && !TINT_INSIDE) return 3;      // 0.122.0: 'a little' outside is not coloured either (UsualRule tiers)
        int f = favour(s, u.delta); return f > 0 ? 1 : f < 0 ? 2 : 3;
    }

    /** 0.108.0: "today 62 bpm · usual 58–64 · up 3 on your usual"; when = "today", "last night", "Sat" ... */
    static List<Part> headline(TrendSeries.Series s, TrendStats.Usual u, String when) {
        List<Part> out = new ArrayList<>();
        if (u == null || Double.isNaN(u.last)) { out.add(new Part("No values yet.", 0)); return out; }
        out.add(new Part(when + " " + fmtU(s, u.last), 0));
        if (!u.enough && u.baseline) { out.add(new Part(u.newMethod ? "  ·  learning your usual: measured a new way (" + u.n + " of " + u.need + " readings so far)" : "  ·  learning your usual (" + u.n + " of " + u.need + " comparable readings)", 0)); return out; }
        if (!u.enough) { out.add(new Part("  ·  learning your usual (" + u.n + " of " + TrendStats.USUAL_MIN + " values in the " + (int) TrendStats.USUAL_DAYS + " days before)", 0)); return out; }
        out.add(new Part("  ·  usual " + (u.baseline ? fmt(s, u.p10) + "–" + fmt(s, u.p90) : fmt(s, u.p25) + "–" + fmt(s, u.p75)) + "  ·  ", 0));
        String d = fmt(s, Math.abs(u.delta)); boolean zero; try { zero = Double.parseDouble(d) == 0.0; } catch (NumberFormatException e) { zero = false; }
        if (zero) { out.add(new Part("at your usual", 0)); return out; }
        out.add(new Part((u.delta > 0 ? "up " : "down ") + d, moveKind(s, u)));
        out.add(new Part(" on your usual", 0));
        return out;
    }

    static String headlineText(TrendSeries.Series s, TrendStats.Usual u, String when) { StringBuilder b = new StringBuilder(); for (Part p : headline(s, u, when)) b.append(p.text); return b.toString(); }

    /** 0.108.0: {text, kind} of the card pill from the usual band: Learning your usual / In your usual range / Above (Below) your usual, kind BETTER, WATCH or NEUTRAL by the measure's better direction. */
    static Object[] usualChip(TrendSeries.Series s, TrendStats.Usual u) {
        if (u == null || !u.enough) return new Object[] { "Learning your usual", LEARNING };
        if (u.side == 0) return new Object[] { u.baseline ? "In your usual range" : "Within your usual", USUAL };
        if (!u.baseline && !u.clear) return new Object[] { u.side > 0 ? "A little higher than usual" : "A little lower than usual", NEUTRAL };      // 0.122.0 (B122-R): no colour alert
        if (!u.baseline) { int f0 = s.good == 0 ? 0 : favour(s, u.side); return new Object[] { u.side > 0 ? "Clearly higher than usual" : "Clearly lower than usual", f0 > 0 ? BETTER : f0 < 0 ? WATCH : NEUTRAL }; }
        int f = s.good == 0 ? 0 : favour(s, u.side);
        String w = u.baseline && !u.clear ? (u.side > 0 ? "Just above your usual" : "Just below your usual") : (u.side > 0 ? "Above your usual" : "Below your usual");      // 0.117.0 (B1): within the reading's own error
        return new Object[] { w, f > 0 ? BETTER : f < 0 ? WATCH : NEUTRAL };
    }

    /** 0.117.0 (B1): the time of day a Baseline usual came from, for the card ("evening readings"), or "". */
    static String bucketWords(int b) { return b == 0 ? "morning readings" : b == 1 ? "afternoon readings" : b == 2 ? "evening readings" : ""; }

    /** 0.117.0 (B1): "Your usual (evening readings): 61 to 69 bpm, the middle 80 % of 14 comparable readings in 30 days. Darker band: the middle half, 63 to 67 bpm." */
    static String usualLine(TrendSeries.Series s, TrendStats.Usual u) {
        if (u == null || !u.baseline) return "";
        String b = bucketWords(u.bucket), ctx = b.isEmpty() ? "" : " (" + b + ")";
        if (!u.enough) return u.newMethod ? "Your usual" + ctx + " is being learned again: this measure is made a new way, " + u.n + " of " + u.need + " readings so far."
                : "Your usual" + ctx + " shows after " + u.need + " comparable readings (same strap, lead, posture and time of day); " + u.n + " so far.";
        return "Your usual" + ctx + ": " + fmt(s, u.p10) + " to " + fmt(s, u.p90) + (s.unit.isEmpty() ? "" : " " + s.unit) + ", the middle 80 % of " + u.n + " comparable readings in "
                + (int) Math.round(u.windowDays) + " days. Darker band: the middle half, " + fmt(s, u.p25) + " to " + fmt(s, u.p75) + (s.unit.isEmpty() ? "" : " " + s.unit) + ".";
    }

    /** 0.117.0 (B1): "3 readings from 5 Dec 13:08 to 6 Dec 14:02 are left out: the strap's sensor chip was not taking its settings." or "". */
    static String afeLine(TrendSeries.Series s) {
        if (s == null || s.afeOut <= 0) return "";
        java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("d MMM HH:mm", Locale.UK);
        String a = f.format(new java.util.Date(s.afeFrom * 1000L)), b = f.format(new java.util.Date(s.afeTo * 1000L));
        String when = s.afeOut == 1 ? " from " + a + " is" : a.equals(b) ? " from " + a + " are" : " from " + a + " to " + b + " are";
        return s.afeOut + (s.afeOut == 1 ? " reading" : " readings") + when + " left out: the strap's sensor chip was not taking its settings.";
    }

    // 0.147.0 M1 begin
    /** "4 lab or test readings are left out (lab and rig sessions, test signals, readings that were not yours)." or "" (FIX-B NEEDS, as afeLine: TrendSeries.Series.labOut). */
    static String labLine(TrendSeries.Series s) {
        if (s == null || s.labOut <= 0) return "";
        return s.labOut + (s.labOut == 1 ? " lab or test reading is" : " lab or test readings are") + " left out (lab and rig sessions, guided runs, test signals, readings that were not yours).";
    }
    // 0.147.0 M1 end
    static String fmt(TrendSeries.Series s, double x) { return Double.isNaN(x) ? "\u2014" : String.format(Locale.UK, "%." + s.dec + "f", x); }
    static String fmtU(TrendSeries.Series s, double x) { return Double.isNaN(x) ? "\u2014" : fmt(s, x) + (s.unit.isEmpty() ? "" : " " + s.unit); }
    static String signed(TrendSeries.Series s, double x) { return (x > 0 ? "+" : x < 0 ? "\u2212" : "") + fmtU(s, Math.abs(x)); }

    /** +1 when the movement is the better direction for this metric, -1 when the worse one, 0 when the metric has no better direction. */
    static int favour(TrendSeries.Series s, double sign) { return s.good == 0 ? 0 : (s.good * sign > 0 ? 1 : -1); }

    /** {text, kind}. */
    static Object[] chip(TrendSeries.Series s, TrendStats.Result r) {
        if (!r.enough) return new Object[] { "Learning your usual", LEARNING };
        if (r.status == 0) return new Object[] { "Within your usual", USUAL };
        if (Math.abs(r.status) == 1) return new Object[] { r.status > 0 ? "A little higher than usual" : "A little lower than usual", NEUTRAL };      // 0.122.0 (B122-R): shown, not an alert
        int f = favour(s, r.z);
        String t = r.status > 0 ? "Clearly higher than usual" : "Clearly lower than usual";
        int kind = f > 0 ? BETTER : f < 0 ? WARN : WATCH;
        return new Object[] { t, kind };
    }

    static String trendText(TrendSeries.Series s, TrendStats.Result r, double winDays) {
        String per = r.n + (s.ecg ? (r.n == 1 ? " reading" : " readings") : (r.n == 1 ? " night" : " nights"));
        if (r.trend != 0) return (r.trend > 0 ? "Rising " : "Falling ") + String.format(Locale.UK, "%." + Math.min(2, s.dec + 1) + "f", Math.abs(r.slopePerWeek)) + (s.unit.isEmpty() ? "" : " " + s.unit) + " a week  \u00b7  " + per;
        if (r.n >= 6) return "Steady over " + (int) winDays + " days  \u00b7  " + per;
        return per + " in " + (int) winDays + " days";
    }

    /** A piece of the week sentence: kind 0 plain, 1 moved the better way, 2 moved the other way (worth watching), 3 moved, this measure has no better direction. */
    static final class Part { final String text; final int kind; Part(String text, int kind) { this.text = text; this.kind = kind; } }

    private static String lowerFirst(String n) { return n.length() > 1 && Character.isLowerCase(n.charAt(1)) ? Character.toLowerCase(n.charAt(0)) + n.substring(1) : n; }

    /**
     * "Resting heart rate is 3 bpm lower than your usual and HRV is 9 ms higher. Your QTc is where it usually sits." Up to three measures that sit outside your usual (the furthest first), then up to two that sit inside it.
     * Only measures with a usual (5 earlier values) are named; the figure is the last three days against that usual (TrendStats recent, delta).
     */
    static List<Part> week(List<TrendSeries.Series> all, List<TrendSeries.Judged> js) {
        List<Part> out = new ArrayList<>();
        List<int[]> moved = new ArrayList<>(); List<Integer> same = new ArrayList<>();
        for (int i = 0; i < all.size(); i++) {
            TrendStats.Result r = js.get(i).r;
            if (r.n == 0 || !r.enough) continue;
            if (Math.abs(r.status) == 2) moved.add(new int[] { i }); else same.add(i);      // 0.122.0: what changed counts only 'clearly' (UsualRule tiers)
        }
        if (moved.isEmpty() && same.isEmpty()) { out.add(new Part("Not enough history yet to say what changed. Each measure needs 5 earlier values to have a usual.", 0)); return out; }
        java.util.Collections.sort(moved, new java.util.Comparator<int[]>() {
            @Override public int compare(int[] a, int[] b) { return Double.compare(Math.abs(js.get(b[0]).r.z), Math.abs(js.get(a[0]).r.z)); }
        });
        int m = Math.min(3, moved.size());
        for (int k = 0; k < m; k++) {
            TrendSeries.Series s = all.get(moved.get(k)[0]); TrendStats.Result r = js.get(moved.get(k)[0]).r;
            int f = favour(s, r.delta);
            out.add(new Part((k == 0 ? s.name : lowerFirst(s.name)) + " is ", 0));
            out.add(new Part("clearly " + (r.delta > 0 ? "higher" : "lower") + " (" + fmtU(s, Math.abs(r.delta)) + ")", f > 0 ? 1 : f < 0 ? 2 : 3));
            out.add(new Part(k == 0 ? " than usual" : "", 0));
            out.add(new Part(k < m - 2 ? ", " : k == m - 2 ? " and " : ".", 0));
        }
        if (moved.size() > m) out.add(new Part(" " + (moved.size() - m) + " more " + (moved.size() - m == 1 ? "measure is" : "measures are") + " clearly outside your usual too.", 0));
        if (!same.isEmpty()) {
            int q = Math.min(2, same.size());
            StringBuilder b = new StringBuilder(moved.isEmpty() ? "" : " ");
            b.append("Your ");
            for (int k = 0; k < q; k++) { String nm = all.get(same.get(k)).name; b.append(k == 0 ? lowerFirst(nm) : lowerFirst(nm)); if (k < q - 2) b.append(", "); else if (k == q - 2) b.append(" and "); }
            b.append(q == 1 ? " is within or a little off your usual." : " are within or a little off your usual.");
            if (same.size() > q) b.append(" ").append(same.size() - q).append(" more ").append(same.size() - q == 1 ? "is" : "are").append(" too.");
            out.add(new Part(b.toString(), 0));
        }
        return out;
    }

    /** The week sentence as plain text. */
    static String weekText(List<TrendSeries.Series> all, List<TrendSeries.Judged> js) {
        StringBuilder b = new StringBuilder(); for (Part p : week(all, js)) b.append(p.text); return b.toString();
    }

    /** The pattern in a few sentences: what is better than your usual, what to watch, what is as usual. */
    static String summary(List<TrendSeries.Series> all, List<TrendSeries.Judged> js, double winDays) {
        List<String> good = new ArrayList<>(), watch = new ArrayList<>(), usual = new ArrayList<>(); int nn = 0, ne = 0, learning = 0;
        for (int i = 0; i < all.size(); i++) {
            TrendSeries.Series s = all.get(i); TrendStats.Result r = js.get(i).r; if (r.n == 0) continue;
            if (s.ecg) ne = Math.max(ne, js.get(i).nAll); else nn = Math.max(nn, js.get(i).nAll);
            if (!r.enough) { learning++; continue; }
            String nm = s.name;
            if (Math.abs(r.status) == 2) {      // 0.122.0: only 'clearly' outside is told as a change
                int f = favour(s, r.z); String how = "clearly " + (r.z > 0 ? "higher" : "lower") + " than usual (" + signed(s, r.delta) + " on its median)";
                if (f > 0) good.add(nm + " is " + how); else watch.add(nm + " is " + how);
            } else if (r.trend != 0) {
                int f = favour(s, r.slopePerWeek); String how = (r.trend > 0 ? "rising " : "falling ") + String.format(Locale.UK, "%.1f", Math.abs(r.slopePerWeek)) + " a week";
                if (f > 0) good.add(nm + " is " + how); else if (f < 0) watch.add(nm + " is " + how); else usual.add(nm + " (" + how + ")");
            } else usual.add(nm);
        }
        StringBuilder b = new StringBuilder();
        if (!good.isEmpty()) b.append("Better than your usual: ").append(join(good, 3)).append(". ");
        if (!watch.isEmpty()) b.append("Worth watching: ").append(join(watch, 3)).append(". ");
        if (good.isEmpty() && watch.isEmpty()) b.append(usual.isEmpty() ? "Not enough history to say what is usual for you yet. " : "Everything is within your usual range. ");
        else if (!usual.isEmpty()) b.append("As usual: ").append(join(usual, 4)).append(". ");
        if (learning > 0) b.append(learning).append(learning == 1 ? " measure is" : " measures are").append(" still learning your usual (it needs 5 earlier values). ");
        b.append("Based on ").append(nn).append(" nights and ").append(ne).append(" ECG readings in the last ").append((int) winDays).append(" days.");
        return b.toString();
    }

    private static String join(List<String> l, int max) {
        StringBuilder b = new StringBuilder(); int m = Math.min(max, l.size());
        for (int i = 0; i < m; i++) { if (i > 0) b.append(i == m - 1 ? " and " : ", "); b.append(l.get(i)); }
        if (l.size() > max) b.append(" and ").append(l.size() - max).append(" more"); return b.toString();
    }
}
