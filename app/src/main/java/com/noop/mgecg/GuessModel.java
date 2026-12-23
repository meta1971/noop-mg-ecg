package com.noop.mgecg;

// FILE VERSION 0.151.0 (23 Dec 2026): (GUESS) NEW. THE SEALED GUESS, the pure part: the ranges, the append-only text file, when to seal, when to open, the marks and the words. No Android here.
//   A range = the 10th to the 90th percentile (linear, HRV in ln) of the last WINDOW whole nights before the evening; fewer than MIN_NIGHTS earlier nights = no guess. HRV in whole ms, time asleep in quarter
//   hours. Gate (23 Dec 2026, 80 nights of one wearer, 66 guessed, each from earlier nights only, scored on the figures as shown): a number ships only when both halves of the nights land
//   72 to 88 % inside AND the range is at least 10 % narrower than 'any earlier night'. HRV 79 / 88 %, width ratio 0.87; time asleep 76 / 76 %, ratio 0.86 (up to 14 Dec the strap's own sleep hours stand in
//   for the app's, which run shorter). Sleeping heart rate and skin temperature did not pass, breathing has too few stored nights: they are NOT guessed.
//   File: one line per fact, tab-separated, 'end' closes a whole line (a cut-off line is not read): S = sealed guess, O = opened (the values shown that morning), M = no mark (why). The first S of an
//   evening counts and nothing is rewritten; a guess sealed after he was in bed never counts. An O comes twice only when he went back to sleep and that sleep ended before noon: the later one counts, also when the strap's records came in after noon.

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;
import java.util.TreeMap;

final class GuessModel {
    private GuessModel() {}

    static final int HRV = 0, SLEEP = 1, N = 2, NONE = -1;
    static final String[] KEY = { "hrv", "sleep" }, NAME = { "HRV", "Time asleep" };
    static final int WINDOW = 21, MIN_NIGHTS = 14, MAX_AGE_D = 90, SEAL_H = 18, SEAL_TO_H = 3, STEP_MIN = 15, CARD_FROM_H = 4, CARD_TO_H = 12;
    static final long FINAL_WAKE_S = 1200L, PARTIAL_WAIT_S = 3L * 3600L;
    static final double MIN_TST_H = 3.0;
    static final String HEAD = "# MG sealed guess, format 1. S evening sealed_ms ranges | O evening opened_ms bed end values | M evening ms why. Only ever added to.";

    /** One night: bed / end in unix seconds, HRV in ms, hours asleep (NaN = not known). */
    static final class Night {
        final long bed, end; final double hrv, tstH; final boolean partial;
        Night(long bed, long end, double hrv, double tstH, boolean partial) { this.bed = bed; this.end = end > bed ? end : bed + (long) ((tstH > 0 ? tstH : 0) * 3600.0); this.hrv = hrv; this.tstH = tstH; this.partial = partial; }
        /** The night's value as shown (whole ms, whole minutes), NONE when not known. */
        int shown(int k) { double v = k == HRV ? hrv : tstH * 60.0; return v > 0 && !Double.isInfinite(v) ? (int) Math.round(v) : NONE; }
        boolean whole() { return !partial && tstH >= MIN_TST_H; }
    }
    static final class Seal { String eve; long ms; int[] lo = { NONE, NONE }, hi = { NONE, NONE }; }
    static final class Open { String eve; long ms, bed, end; int[] v = { NONE, NONE }; String why; }
    static final class Book {
        final TreeMap<String, Seal> seals = new TreeMap<>(); final TreeMap<String, Open> opens = new TreeMap<>();
        /** The seal of this evening when it was made before bed and that night was opened; else null. */
        Seal valid(String eve) { Seal s = seals.get(eve); Open o = opens.get(eve); return s != null && o != null && o.why == null && s.ms / 1000L < o.bed ? s : null; }
    }

    // ------------------------------------------------------------------ dates
    private static Calendar cal(long ms, TimeZone tz) { Calendar c = Calendar.getInstance(tz, Locale.UK); c.setTimeInMillis(ms); return c; }
    static int hour(long ms, TimeZone tz) { return cal(ms, tz).get(Calendar.HOUR_OF_DAY); }
    static String day(long ms, TimeZone tz) { SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd", Locale.UK); f.setTimeZone(tz); return f.format(new Date(ms)); }
    /** The evening a moment belongs to (its local date; before noon the day before). */
    static String evening(long ms, TimeZone tz) { Calendar c = cal(ms, tz); if (c.get(Calendar.HOUR_OF_DAY) < 12) c.add(Calendar.DAY_OF_MONTH, -1); return day(c.getTimeInMillis(), tz); }
    /** The evening to seal now, or null: 18:00 to 03:00 and not sealed yet. */
    static String sealDue(Book b, long nowMs, TimeZone tz) { int h = hour(nowMs, tz); if (h < SEAL_H && h >= SEAL_TO_H) return null; String e = evening(nowMs, tz); return b.seals.containsKey(e) ? null : e; }

    // ------------------------------------------------------------------ the ranges
    static double quantile(double[] sorted, double p) { double x = (sorted.length - 1) * p; int i = (int) x; return i + 1 < sorted.length ? sorted[i] + (x - i) * (sorted[i + 1] - sorted[i]) : sorted[i]; }
    /** {lo, hi} as shown from the earlier values (oldest first; ms or hours), or null with fewer than MIN_NIGHTS. */
    static int[] range(int k, double[] earlier) {
        int n = earlier.length; if (n < MIN_NIGHTS) return null;
        double[] a = Arrays.copyOfRange(earlier, Math.max(0, n - WINDOW), n); if (k == HRV) for (int i = 0; i < a.length; i++) a[i] = Math.log(a[i]);
        Arrays.sort(a); double lo = quantile(a, 0.1), hi = quantile(a, 0.9);
        if (k == HRV) return new int[] { (int) Math.round(Math.exp(lo)), (int) Math.round(Math.exp(hi)) };
        return new int[] { STEP_MIN * (int) Math.round(lo * 60.0 / STEP_MIN), STEP_MIN * (int) Math.round(hi * 60.0 / STEP_MIN) };
    }
    /** One night per evening (the longest), oldest first. */
    static List<Night> perEvening(List<Night> in, TimeZone tz) {
        TreeMap<String, Night> m = new TreeMap<>();
        for (Night n : in) { if (n == null || n.bed <= 0) continue; String e = evening(n.bed * 1000L, tz); Night o = m.get(e); if (o == null || n.tstH > o.tstH) m.put(e, n); }
        List<Night> out = new ArrayList<>(m.values());
        Collections.sort(out, new Comparator<Night>() { @Override public int compare(Night a, Night b) { return Long.compare(a.bed, b.bed); } });
        return out;
    }
    /** The guess for evening eve from the whole nights before it only; null when no number can be guessed. */
    static Seal guess(List<Night> nights, String eve, long nowMs, TimeZone tz) {
        Seal s = new Seal(); s.eve = eve; s.ms = nowMs; boolean any = false;
        for (int k = 0; k < N; k++) {
            List<Double> v = new ArrayList<>();
            for (Night n : perEvening(nights, tz)) if (n.whole() && evening(n.bed * 1000L, tz).compareTo(eve) < 0 && n.end * 1000L < nowMs && nowMs / 1000L - n.bed < MAX_AGE_D * 86400L && n.shown(k) > 0) v.add(k == HRV ? n.hrv : n.tstH);
            double[] a = new double[v.size()]; for (int i = 0; i < a.length; i++) a[i] = v.get(i);
            int[] r = range(k, a); if (r != null) { s.lo[k] = r[0]; s.hi[k] = r[1]; any = true; }
        }
        return any ? s : null;
    }
    static boolean hit(int lo, int hi, int v) { return v >= lo && v <= hi; }

    // ------------------------------------------------------------------ the file
    static String line(Seal s) { StringBuilder b = new StringBuilder("S\t" + s.eve + "\t" + s.ms + "\t"); int n = 0; for (int k = 0; k < N; k++) if (s.lo[k] >= 0) b.append(n++ > 0 ? "," : "").append(KEY[k]).append(':').append(s.lo[k]).append(':').append(s.hi[k]); return b + "\tend"; }
    static String line(Open o) {
        if (o.why != null) return "M\t" + o.eve + "\t" + o.ms + "\t" + o.why + "\tend";
        StringBuilder b = new StringBuilder("O\t" + o.eve + "\t" + o.ms + "\t" + o.bed + "\t" + o.end + "\t"); int n = 0;
        for (int k = 0; k < N; k++) if (o.v[k] >= 0) b.append(n++ > 0 ? "," : "").append(KEY[k]).append(':').append(o.v[k]);
        return b + "\tend";
    }
    static Book parse(String text) {
        Book b = new Book(); if (text == null) return b;
        for (String l : text.split("\n")) try {
            String[] f = l.trim().split("\t", -1); if (f.length < 5 || !"end".equals(f[f.length - 1]) || !f[1].matches("\\d{4}-\\d\\d-\\d\\d")) continue;
            if ("S".equals(f[0]) && f.length == 5) {
                Seal s = new Seal(); s.eve = f[1]; s.ms = Long.parseLong(f[2]);
                for (String p : f[3].split(",")) { String[] q = p.split(":"); for (int k = 0; k < N; k++) if (KEY[k].equals(q[0])) { s.lo[k] = Integer.parseInt(q[1]); s.hi[k] = Integer.parseInt(q[2]); } }
                if (!b.seals.containsKey(s.eve)) b.seals.put(s.eve, s);                       // the first one counts: a guess is never rewritten
            } else if ("O".equals(f[0]) && f.length == 7) {
                Open o = new Open(); o.eve = f[1]; o.ms = Long.parseLong(f[2]); o.bed = Long.parseLong(f[3]); o.end = Long.parseLong(f[4]);
                for (String p : f[5].split(",")) { String[] q = p.split(":"); for (int k = 0; k < N; k++) if (KEY[k].equals(q[0])) o.v[k] = Integer.parseInt(q[1]); }
                Open was = b.opens.get(o.eve); if (was == null || was.why == null && o.end > was.end) b.opens.put(o.eve, o);
            } else if ("M".equals(f[0]) && f.length == 5) { Open o = new Open(); o.eve = f[1]; o.ms = Long.parseLong(f[2]); o.why = f[3]; if (!b.opens.containsKey(o.eve)) b.opens.put(o.eve, o); }
        } catch (RuntimeException ignored) { }
        return b;
    }

    // ------------------------------------------------------------------ what to write now
    /** The night of the last sleep second has 20 minutes of records after it (the morning summary's rule). */
    static boolean awake(long newestTs, long lastSleepTs) { return lastSleepTs > 0 && newestTs - lastSleepTs >= FINAL_WAKE_S; }
    /** Is it worth reading the nights: a seal is due, or the last sleep's evening is not opened yet (or he went back to sleep since). */
    static boolean needNights(Book b, long nowMs, long newestTs, long lastSleepTs, TimeZone tz) {
        if (sealDue(b, nowMs, tz) != null) return true;
        if (b.seals.isEmpty() || !awake(newestTs, lastSleepTs)) return false;
        Open o = b.opens.get(evening(lastSleepTs * 1000L, tz));
        return o == null || o.why == null && lastSleepTs > o.end + FINAL_WAKE_S && hour(lastSleepTs * 1000L, tz) < 12;
    }
    /** The lines to add now (often none): openings first, then the seal of this evening. */
    static List<String> due(Book b, List<Night> raw, long nowMs, long newestTs, long lastSleepTs, TimeZone tz) {
        List<String> out = new ArrayList<>(); List<Night> ns = perEvening(raw, tz); long now = nowMs / 1000L;
        for (int i = 0; i < ns.size() && !b.seals.isEmpty(); i++) {
            Night n = ns.get(i); String e = evening(n.bed * 1000L, tz); int h = hour(n.bed * 1000L, tz); boolean last = i == ns.size() - 1;
            if (e.compareTo(b.seals.firstKey()) < 0 || h >= 6 && h < SEAL_H || last && !awake(newestTs, Math.max(n.end, lastSleepTs)) || !(n.tstH >= MIN_TST_H)) continue;
            Open was = b.opens.get(e);
            if (was != null && !(was.why == null && last && n.end > was.end + FINAL_WAKE_S && !n.partial && hour(n.end * 1000L, tz) < 12 && evening(n.end * 1000L, tz).equals(e))) continue;
            Open o = new Open(); o.eve = e; o.ms = nowMs; Seal s = b.seals.get(e);
            if (s == null) o.why = "none"; else if (s.ms / 1000L >= n.bed) o.why = "late";
            else if (n.partial) { if (last && now - n.end < PARTIAL_WAIT_S) continue; o.why = "partial"; }
            else { o.bed = n.bed; o.end = n.end; for (int k = 0; k < N; k++) o.v[k] = n.shown(k); }
            if (was != null && o.why != null) continue;                                       // opened once: a later M line would never be read, only written again at every look
            out.add(line(o));
        }
        String e = sealDue(b, nowMs, tz); Seal s = e == null ? null : guess(raw, e, nowMs, tz); if (s != null) out.add(line(s));
        return out;
    }

    // ------------------------------------------------------------------ marks and words
    /** {right, marked} of one opened guess. */
    private static int[] marks(Seal s, Open o) { int r = 0, t = 0; for (int k = 0; k < N; k++) if (s.lo[k] >= 0 && o.v[k] >= 0) { t++; if (hit(s.lo[k], s.hi[k], o.v[k])) r++; } return new int[] { r, t }; }
    /** "1 of 2" for the middle of the sphere, "" when nothing was marked. */
    static String count(Book b, String eve) { Seal s = b.valid(eve); if (s == null) return ""; int[] c = marks(s, b.opens.get(eve)); return c[1] == 0 ? "" : c[0] + " of " + c[1]; }
    /** {right, marked} over every opened guess (each number is one mark). */
    static int[] score(Book b) { int r = 0, t = 0; for (String e : b.seals.keySet()) { Seal s = b.valid(e); if (s != null) { int[] c = marks(s, b.opens.get(e)); r += c[0]; t += c[1]; } } return new int[] { r, t }; }
    /** "24 December" / "Wed 23 Dec" of an evening. */
    static String date(String eve, String pattern) { try { SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd", Locale.UK), g = new SimpleDateFormat(pattern, Locale.UK); f.setTimeZone(TimeZone.getTimeZone("UTC")); g.setTimeZone(TimeZone.getTimeZone("UTC")); return g.format(f.parse(eve)); } catch (Exception x) { return eve; } }
    static String clock(long ms, TimeZone tz) { SimpleDateFormat f = new SimpleDateFormat("HH:mm", Locale.UK); f.setTimeZone(tz); return f.format(new Date(ms)); }
    static String scoreLine(Book b) { int[] s = score(b); if (s[1] == 0) return ""; String first = null; for (String e : b.seals.keySet()) if (first == null && b.valid(e) != null) first = e; return "Right " + s[0] + " of " + s[1] + " since " + date(first, "d MMMM"); }
    static String val(int k, int v) { return k == HRV ? v + " ms" : (v / 60) + "h " + String.format(Locale.UK, "%02d", v % 60) + "m"; }
    static String span(int k, int lo, int hi) { return k == HRV ? lo + " to " + hi + " ms" : val(k, lo) + " to " + val(k, hi); }
    static String said(int k, int lo, int hi, int v) { return "I said " + span(k, lo, hi) + ". " + (v < 0 ? "There is no value for this night." : "It was " + val(k, v) + "."); }
    static String mark(int k, int lo, int hi, int v) { return v < 0 ? "Not marked" : hit(lo, hi, v) ? "Hit" : "Miss, by " + (k == HRV ? Math.max(lo - v, v - hi) + " ms" : dur(Math.max(lo - v, v - hi))) + (v < lo ? " under" : " over"); }
    static String dur(int min) { return min < 60 ? min + " min" : val(SLEEP, min); }
    static final String MISS_LINE = "A miss is not a warning. About one in five is meant to miss.";
    static final String NO_GUESS = "I made no guess last night.", NO_GUESS_SUB = "Nothing was sealed before you slept, and working it out afterwards does not count.";
    static final String PARTIAL = "Last night's guess stays unmarked.", PARTIAL_SUB = "Part of the night is missing from the log.";
    /** The evening the Today card is about, or null for no card: this morning's opened night, 04:00 to noon, until he has opened it. */
    static String cardFor(Book b, long nowMs, String seenEve, TimeZone tz) { int h = hour(nowMs, tz); if (h < CARD_FROM_H || h >= CARD_TO_H) return null; String e = evening(nowMs, tz); return b.opens.containsKey(e) && !e.equals(seenEve) ? e : null; }
    /** {headline, line under it} of an opened evening. */
    static String[] head(Book b, String eve) {
        Open o = b.opens.get(eve); Seal s = b.valid(eve);
        if (s == null) return o != null && "partial".equals(o.why) ? new String[] { PARTIAL, PARTIAL_SUB } : new String[] { NO_GUESS, NO_GUESS_SUB };
        int[] c = marks(s, o); int r = c[0], t = c[1];
        return new String[] { t == 0 ? "Nothing to mark last night." : t == 1 ? (r == 1 ? "A hit." : "A miss.") : r == t ? "Both right." : r == 0 ? "Two misses." : "One hit, one miss.", MISS_LINE };
    }
    static final String[] HOW = {
        "Each evening after 18:00 I look at your last 21 whole nights and set the most unusual few aside at each end. What is left is the range.",
        "It is written down with the time, before you sleep. After that it cannot be changed, and neither can the marks. If nothing was written before you slept, there is no guess that night.",
        "In the morning I compare it with the value your app shows then. If you go back to sleep and wake before noon, the longer night counts.",
        "With fewer than 14 whole nights I do not guess. A night of under 3 hours asleep gets no mark, and neither does one with part of its log missing.",
        "I guess only what passed a test on your own past nights: HRV and time asleep. Sleeping heart rate and skin temperature did not pass, so I leave them out. Breathing does not have enough nights for a fair test yet.",
        "Most of the time asleep test used the strap's own sleep hours, which run a little longer than the app's. The running score shows how it does on yours.",
    };
}
