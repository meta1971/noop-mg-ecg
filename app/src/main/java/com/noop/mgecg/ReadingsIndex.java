package com.noop.mgecg;

// FILE VERSION 0.148.0 (21 Dec 2026): (L) Item.lx: the Readings library's fields of a row (ReadingsLib.Ex: duration, the strap's verdict, early beats, his test mark, LabMark's reason, the app's suggestion, the lead run's packets, H10); stamp() adds their words to the search text. Every other rule unchanged.
// FILE VERSION 0.147.0 (19 Dec 2026): (M1) an ordinary reading that LabMark keeps out of his usual (lab / rig blocks, subject D on strap B, straps B / C before 21 Nov; stamp() on this app's copy, markLab147() with the reading's Baseline numbers for the test-signal rule too) goes to the Lab shelf with the badge LAB; the reason joins the search text.
// FILE VERSION 0.147.0 (19 Dec 2026): (B1, X1) kindOf: run notes H / I / X are Lab runs (badge LAB H / I / X).
// FILE VERSION 0.123.0 (7 Dec 2026, READUX): NEW. The pure logic of the Readings page (ReadingsActivity): one row per saved reading (Item), the three shelves (Ordinary / Lead runs /
//   Lab) with their grade bars, the time-of-day x tag grid, the search, the chips and the day groups. ONE filter state (Filter): a shelf tap and a type tab set its kind, a grid tap
//   sets its times and tags exactly as the time and tag chips do. No Android classes (tested off the phone); ReadingsData fills the items from the app's own files.
//   Times of day, on the phone's local clock: Morning 04:00-10:59, Day 11:00-16:59, Evening 17:00-21:59, Night 22:00-03:59 (a reading at 01:00 is Night of its own calendar day).
//   Nothing here measures or judges: every number is the one the report or the reading notes already hold.

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;
import java.util.TreeSet;

final class ReadingsIndex {
    private ReadingsIndex() {}

    // ------------------------------------------------------------------ kinds (the shelves and the type tabs)
    static final int ALL = -1, ORDINARY = 0, LEAD = 1, LAB = 2;
    static final String[] KIND = { "Ordinary", "Lead runs", "Lab" };

    /** LEAD when the reading notes name a lead run (lead_run, every copy of a run writes it) or this copy holds a packet of a run at that time; LAB for a guided Lab run (note run = A to G)
     *  or a Lab S run (run = "S" + mode); else ORDINARY. A lead run wins over a run note. */
    static int kindOf(String leadRun, String run) {
        if (!s(leadRun).isEmpty()) return LEAD;
        String r = s(run);
        // was: if (r.length() == 1 && "ABCDEFG".indexOf(r.charAt(0)) >= 0) return LAB;      // 0.147.0 B1 (was)
        if (r.length() == 1 && "ABCDEFGHIX".indexOf(r.charAt(0)) >= 0) return LAB;      // 0.147.0 B1: the guided ECG runs H / I / X are Lab runs (badge LAB H / I / X)
        if (r.length() >= 1 && r.charAt(0) == 'S') return LAB;
        return ORDINARY;
    }

    /** The row's type badge: "ECG" (ordinary), the run code ("L7", "LS", "L6V2"), "LAB A" (guided run A), "LAB S" (Lab S). */
    static String codeOf(String leadRun, String run) {
        int k = kindOf(leadRun, run);
        if (k == LEAD) return s(leadRun);
        if (k == LAB) { String r = s(run); return r.charAt(0) == 'S' ? "LAB S" : "LAB " + r; }
        return "ECG";
    }

    // ------------------------------------------------------------------ times of day
    static final int MORNING = 0, DAY = 1, EVENING = 2, NIGHT = 3;
    static final String[] SLOT = { "Morning", "Day", "Evening", "Night" };
    static final String SLOT_RULE = "Morning 04–11, Day 11–17, Evening 17–22, Night 22–04, on your phone's clock.";

    /** Local clock hour 0-23 to the slot: 4-10 Morning, 11-16 Day, 17-21 Evening, 22-3 Night. */
    static int slotOfHour(int h) { return h >= 4 && h < 11 ? MORNING : h >= 11 && h < 17 ? DAY : h >= 17 && h < 22 ? EVENING : NIGHT; }

    // ------------------------------------------------------------------ tags (EcgPage.POSTURE as stored in reading_tags.csv / the note "tag")
    static final String NO_TAG = "No tag";
    static final String[] TAGS = { "Table", "Couch", "Lying", "Standing", "After exercise" };

    /** The stored tag as the grid and the chips use it: blank or "No tag" = NO_TAG, anything else as stored (an older tag keeps its own row). */
    static String tagOf(String stored) { String t = s(stored); return t.isEmpty() || t.equalsIgnoreCase(NO_TAG) ? NO_TAG : t; }

    // ------------------------------------------------------------------ one reading
    static final class Item {
        long ts;                        // unix seconds of the reading start (the report file's name)
        File file;                      // ecg_report_<ts>.html
        int kind = ORDINARY;
        String code = "ECG", run = "", tag = NO_TAG, grade = "-", rhythm = "", where = "", pos = "", sum = "-", sum1 = "";
        double bpm = Double.NaN, qtcF = Double.NaN, rMv = Double.NaN;      // the report's heart rate; QTc Fridericia (ms) and R (mV, at the scale in use now) as Baseline holds them
        String cuffBefore = "", cuffAfter = "";                              // "124/78" from the notes bp_before / bp_after
        String leadKey = "", leadRole = "";                                  // this copy's packet of the run (opens its result card), "" when none
        String labWhy = "";      // 0.147.0 M1: why LabMark put this reading on the Lab shelf ("" = it did not)
        final ReadingsLib.Ex lx = new ReadingsLib.Ex();      // 0.148.0 L: the library's fields (ReadingsLib.fill, before stamp())
        // set by stamp()
        int slot = NIGHT; long localDay; String hhmm = "", hay = "";

        boolean ab() { String g = s(grade).toUpperCase(Locale.UK); return g.startsWith("A") || g.startsWith("B"); }
        boolean cuff() { return !cuffBefore.isEmpty() || !cuffAfter.isEmpty(); }
        /** A report from before 0.117.0 has no summary colour (meta ecg-sum): a hollow dot, as in the readings table. */
        boolean hollow() { return sum == null || !(sum.equals("green") || sum.equals("amber") || sum.equals("red") || sum.equals("grey")); }
        char gradeLetter() { String g = s(grade).toUpperCase(Locale.UK); return g.isEmpty() || g.equals("-") ? '-' : g.charAt(0); }
    }

    // 0.147.0 M1 begin
    static final String LAB_CODE = "LAB";
    /** This app's strap copy (CopyB; copy H has no strap and counts as A). */
    static String appCopy() { return CopyB.C ? "C" : CopyB.B ? "B" : "A"; }
    /** An ordinary reading with a LabMark reason goes to the Lab shelf, badge LAB. why "" = no change. */
    static Item lab147(Item it, String why) {
        if (it == null || why == null || why.isEmpty() || it.kind != ORDINARY) return it;
        it.kind = LAB; it.code = LAB_CODE; it.labWhy = why; return it;
    }
    /** The whole LabMark rule (time blocks, strap rules and the test signal from the report's HRV) through the reading's Baseline reading (Reading.excl); call before stamp(). */
    static Item markLab147(Item it, Baseline.Reading br) { return br == null ? it : lab147(it, br.excl); }
    // 0.147.0 M1 end
    /** Local day, clock, slot and the search text of an item (call once, after its fields are set). */
    static Item stamp(Item it, TimeZone tz) {
        if (tz == null) tz = TimeZone.getDefault();
        lab147(it, LabMark.whyTime(appCopy(), it.ts));      // 0.147.0 M1: the time and strap rules need no report numbers
        long ms = it.ts * 1000L;
        it.localDay = Math.floorDiv(ms + tz.getOffset(ms), 86400000L);
        Calendar c = Calendar.getInstance(tz, Locale.UK); c.setTimeInMillis(ms);
        int h = c.get(Calendar.HOUR_OF_DAY);
        it.slot = slotOfHour(h);
        it.hhmm = String.format(Locale.UK, "%02d:%02d", h, c.get(Calendar.MINUTE));
        StringBuilder b = new StringBuilder();
        add(b, it.code); add(b, it.kind == LEAD ? "lead run" : it.kind == LAB ? "lab" : "ordinary"); add(b, it.run); add(b, it.tag); add(b, it.where); add(b, it.pos);
        add(b, it.rhythm); add(b, it.sum1); add(b, it.gradeLetter() == '-' ? "" : "grade " + it.gradeLetter());
        add(b, it.labWhy);      // 0.147.0 M1
        add(b, ReadingsLib.hay(it));      // 0.148.0 L: real / test / suggested, the strap's verdict, strap, early beats, session, H10, the suggestion
        if (it.cuff()) add(b, "cuff " + it.cuffBefore + " " + it.cuffAfter);
        add(b, SLOT[it.slot]); add(b, it.hhmm);
        add(b, fmt("EEE d MMM yyyy", ms, tz)); add(b, fmt("EEEE d MMMM yyyy", ms, tz)); add(b, fmt("dd/MM/yyyy", ms, tz)); add(b, fmt("yyyy-MM-dd", ms, tz));
        it.hay = b.toString().toLowerCase(Locale.UK);
        return it;
    }

    // ------------------------------------------------------------------ the one filter state
    static final class Filter {
        int kind = ALL;
        final TreeSet<Integer> slots = new TreeSet<Integer>();
        final TreeSet<String> tags = new TreeSet<String>();
        boolean ab, cuff;
        String query = "";

        boolean any() { return kind != ALL || !slots.isEmpty() || !tags.isEmpty() || ab || cuff || !s(query).isEmpty(); }
        void clear() { kind = ALL; slots.clear(); tags.clear(); ab = false; cuff = false; query = ""; }
        /** A shelf: the same shelf again goes back to every type. A type tab sets the kind as it is (All included). */
        void shelf(int k) { kind = kind == k ? ALL : k; }
        void toggleSlot(int sl) { if (!slots.remove(sl)) slots.add(sl); }
        void toggleTag(String t) { if (!tags.remove(t)) tags.add(t); }
        /** A grid cell: exactly that time of day and that tag (the chips show it); the same cell again clears both. */
        void cell(int sl, String t) { boolean same = isCell(sl, t); slots.clear(); tags.clear(); if (!same) { slots.add(sl); tags.add(t); } }
        boolean isCell(int sl, String t) { return slots.size() == 1 && tags.size() == 1 && slots.first() == sl && tags.first().equals(t); }
    }

    /** Every filter but (when whenHow is false) the times and the tags: the grid counts what the other filters leave, so a tap on a cell never empties the grid.
     *  phrase: the search is read as one phrase (see phrase()). */
    static boolean matches(Item it, Filter f, boolean whenHow, boolean phrase) {
        if (f.kind != ALL && it.kind != f.kind) return false;
        if (f.ab && !it.ab()) return false;
        if (f.cuff && !it.cuff()) return false;
        if (whenHow && !f.slots.isEmpty() && !f.slots.contains(it.slot)) return false;
        if (whenHow && !f.tags.isEmpty() && !f.tags.contains(it.tag)) return false;
        return hit(it.hay, f.query, phrase);
    }

    static List<Item> apply(List<Item> all, Filter f) {
        List<Item> out = new ArrayList<Item>();
        boolean ph = phrase(all, f.query);
        if (all != null) for (Item it : all) if (matches(it, f, true, ph)) out.add(it);
        return out;
    }

    // ------------------------------------------------------------------ search
    /** The search, in one of two ways for the whole list: when any reading holds the query as written (from the start of a word), only those that hold it ("16 dec" finds 16 Dec,
     *  not 4 Dec at 16:59; "grade a" finds grade A only); else a reading must hold every word of it, in any order ("dec 6", "lying cuff"). Lower case; empty = every reading. */
    static boolean phrase(List<Item> all, String query) {
        String q = norm(query); if (q.isEmpty() || all == null) return false;
        for (Item it : all) if (it.hay != null && wordHit(it.hay, q)) return true;
        return false;
    }

    static boolean hit(String hay, String query, boolean phrase) {
        String q = norm(query);
        if (q.isEmpty()) return true;
        if (hay == null) return false;
        if (phrase) return wordHit(hay, q);
        for (String w : q.split(" ")) if (!w.isEmpty() && !wordHit(hay, w)) return false;
        return true;
    }

    static String norm(String query) { return s(query).toLowerCase(Locale.UK).replaceAll("\\s+", " "); }

    static boolean wordHit(String hay, String w) {
        int i = hay.indexOf(w);
        while (i >= 0) { if (i == 0 || !Character.isLetterOrDigit(hay.charAt(i - 1))) return true; i = hay.indexOf(w, i + 1); }
        return false;
    }

    // ------------------------------------------------------------------ the grid: time of day x tag
    /** The grid's rows: the five tags of the app always (so a gap shows), then any other stored tag (older builds), then No tag when a reading has none. */
    static List<String> gridRows(List<Item> all) {
        List<String> out = new ArrayList<String>(); for (String t : TAGS) out.add(t);
        TreeSet<String> other = new TreeSet<String>(); boolean none = false;
        if (all != null) for (Item it : all) { if (NO_TAG.equals(it.tag)) none = true; else if (!out.contains(it.tag)) other.add(it.tag); }
        out.addAll(other); if (none) out.add(NO_TAG);
        return out;
    }

    /** Counts [row][slot] of the readings the filter keeps when its times and tags are left out. */
    static int[][] grid(List<Item> all, Filter f, List<String> rows) {
        int[][] g = new int[rows.size()][4]; boolean ph = phrase(all, f.query);
        if (all != null) for (Item it : all) { if (!matches(it, f, false, ph)) continue; int r = rows.indexOf(it.tag); if (r >= 0) g[r][it.slot]++; }
        return g;
    }

    static int max(int[][] g) { int m = 0; for (int[] r : g) for (int v : r) m = Math.max(m, v); return m; }

    // ------------------------------------------------------------------ shelves
    static final class Shelf {
        int kind, n, a, b, c, d, none;
        /** Share of the shelf's readings graded A or B (0 when it holds none). */
        double abShare() { return n == 0 ? 0 : (a + b) / (double) n; }
        String abText() { return n == 0 ? "none yet" : "A–B " + Math.round(100.0 * abShare()) + " %"; }
    }

    static Shelf[] shelves(List<Item> all) {
        Shelf[] s = new Shelf[3]; for (int k = 0; k < 3; k++) { s[k] = new Shelf(); s[k].kind = k; }
        if (all != null) for (Item it : all) {
            Shelf x = s[it.kind]; x.n++;
            switch (it.gradeLetter()) { case 'A': x.a++; break; case 'B': x.b++; break; case 'C': x.c++; break; case 'D': x.d++; break; default: x.none++; }
        }
        return s;
    }

    /** {all, ordinary, lead runs, lab} for the type tabs. */
    static int[] kindCounts(List<Item> all) {
        int[] n = new int[4];
        if (all != null) for (Item it : all) { n[0]++; n[1 + it.kind]++; }
        return n;
    }

    // ------------------------------------------------------------------ rows grouped by day
    static final class Day { long localDay; String label = ""; final List<Item> items = new ArrayList<Item>(); }

    /** Items (newest first, as given) by local calendar day, newest day first. */
    static List<Day> byDay(List<Item> shown, long nowMs, TimeZone tz) {
        if (tz == null) tz = TimeZone.getDefault();
        long today = Math.floorDiv(nowMs + tz.getOffset(nowMs), 86400000L);
        Map<Long, Day> m = new LinkedHashMap<Long, Day>();
        if (shown != null) for (Item it : shown) {
            Day d = m.get(it.localDay);
            if (d == null) { d = new Day(); d.localDay = it.localDay; d.label = dayLabel(it.ts, it.localDay, today, nowMs, tz); m.put(it.localDay, d); }
            d.items.add(it);
        }
        return new ArrayList<Day>(m.values());
    }

    /** "Today · Sun 7 Dec", "Yesterday · Sat 6 Dec", "Fri 5 Dec"; another year adds it ("Tue 30 Dec 2025"). */
    static String dayLabel(long tsSec, long day, long today, long nowMs, TimeZone tz) {
        long ms = tsSec * 1000L;
        String yNow = fmt("yyyy", nowMs, tz), y = fmt("yyyy", ms, tz);
        String base = fmt("EEE d MMM", ms, tz) + (y.equals(yNow) ? "" : " " + y);
        return day == today ? "Today · " + base : day == today - 1 ? "Yesterday · " + base : base;
    }

    // ------------------------------------------------------------------ words on the page
    /** "71 saved · 27 Nov to 7 Dec" (years when they differ), "1 saved · 7 Dec", "No saved readings yet". */
    static String savedLine(long[] tsSec, TimeZone tz) {
        if (tz == null) tz = TimeZone.getDefault();
        int n = tsSec == null ? 0 : tsSec.length; if (n == 0) return "No saved readings yet";
        long lo = Long.MAX_VALUE, hi = Long.MIN_VALUE; for (long t : tsSec) { lo = Math.min(lo, t); hi = Math.max(hi, t); }
        String yl = fmt("yyyy", lo * 1000L, tz), yh = fmt("yyyy", hi * 1000L, tz);
        String a = fmt("d MMM", lo * 1000L, tz) + (yl.equals(yh) ? "" : " " + yl), b = fmt("d MMM", hi * 1000L, tz) + (yl.equals(yh) ? "" : " " + yh);
        return n + " saved · " + (fmt("yyyy-MM-dd", lo * 1000L, tz).equals(fmt("yyyy-MM-dd", hi * 1000L, tz)) ? b : a + " to " + b);
    }

    static String savedLine(List<Item> all, TimeZone tz) {
        long[] t = new long[all == null ? 0 : all.size()]; for (int i = 0; i < t.length; i++) t[i] = all.get(i).ts;
        return savedLine(t, tz);
    }

    /** "16 of 71 shown". */
    static String shownLine(int shown, int total) { return shown + " of " + total + " shown"; }

    /** The row's second line: "QTcF 352 · R 0.78 mV · cuff 124/78 → 121/76" (each part only when stored); "" when the report holds none of them. */
    static String numbersLine(Item it) {
        StringBuilder b = new StringBuilder();
        if (!Double.isNaN(it.qtcF) && it.qtcF > 0) part(b, "QTcF " + Math.round(it.qtcF));
        if (!Double.isNaN(it.rMv) && it.rMv > 0) part(b, String.format(Locale.UK, "R %.2f mV", it.rMv));
        if (!it.cuffBefore.isEmpty() && !it.cuffAfter.isEmpty()) part(b, "cuff " + it.cuffBefore + " → " + it.cuffAfter);
        else if (!it.cuffBefore.isEmpty()) part(b, "cuff " + it.cuffBefore + " before");
        else if (!it.cuffAfter.isEmpty()) part(b, "cuff after " + it.cuffAfter);
        return b.toString();
    }

    /** "124/78" from a bp_before / bp_after note (sys/dia/pulse@unix), "" when it does not parse (BpLog.parseNote's rule). */
    static String cuffPair(String note) {
        try {
            if (note == null) return "";
            int at = note.indexOf('@'); if (at < 0) return "";
            String[] p = note.substring(0, at).trim().split("/"); if (p.length < 2) return "";
            long sys = Long.parseLong(p[0].trim()), dia = Long.parseLong(p[1].trim());
            return sys > 0 && dia > 0 ? sys + "/" + dia : "";
        } catch (Exception e) { return ""; }
    }

    /** "WHEN AND HOW · ORDINARY" (caps are drawn by the page). */
    static String gridTitle(int kind) { return "When and how · " + (kind == ALL ? "all types" : KIND[kind].toLowerCase(Locale.UK)); }

    // ------------------------------------------------------------------ small
    private static void part(StringBuilder b, String p) { if (b.length() > 0) b.append(" · "); b.append(p); }
    private static void add(StringBuilder b, String p) { if (p != null && !p.trim().isEmpty()) { if (b.length() > 0) b.append(" | "); b.append(p.trim()); } }
    static String s(String v) { return v == null ? "" : v.trim(); }
    static String fmt(String pat, long ms, TimeZone tz) { SimpleDateFormat f = new SimpleDateFormat(pat, Locale.UK); f.setTimeZone(tz); return f.format(new Date(ms)); }
}
