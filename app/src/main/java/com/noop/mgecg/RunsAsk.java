package com.noop.mgecg;

// FILE VERSION 0.154.0 (24 Dec 2026): (PADS) the gel-pad session comes first and counts its six runs; its runs are kept.
// FILE VERSION 0.151.1 (23 Dec 2026): (ASK) the app asks for the run that is missing. The list of open questions (what is wanted, how many, how many are held, why, MISSING / OPTIONAL / ENOUGH), counted from what
//   the app already holds: finished lead runs (every strap's packet in, enough clean beats), the 4-device evening's own ticks and the cell-step readings with their rung. His own tick wins both ways: a tick
//   counts as done, an undo starts the count again from that moment. Also the rule for the one line on Today. No Android classes; tested off the phone (RunsAsk1511Test).

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;

final class RunsAsk {
    private RunsAsk() { }

    static final int MISSING = 0, OPTIONAL = 1, ENOUGH = 2;
    static final String HEAD = "THE RUN THAT IS MISSING", NOTHING_HEAD = "RUNS", NOTHING = "Nothing is missing. You have enough of every run.", LOOKING = "Looking at your runs…";
    static final String ENOUGH_LINE = "You have enough of these. Run it if you like.", UNSURE_LINE = "Tried before and not reliable. " + ENOUGH_LINE;
    static final String BUTTON = "Open it in Runs to do", SWITCH = "Ask for a missing run on Today", KEY = "ask_runs";
    static final long EVENING_MS = LeadEvening.TONIGHT_MS, PAIR_WINDOW_MS = 6L * 3600000L;

    // ------------------------------------------------------------------ the questions
    // was: /** The cards of Runs to do in the order they are asked, as places in RunsToDo.CARDS: step test, 4-device evening, then right ankle and breath-hold (optional). */      // 0.155.0 RVFIX (was)
    /** The cards of Runs to do in the order they are asked, as places in RunsToDo.CARDS: the gel-pad evening, step test, then right ankle and breath-hold (optional). */      // 0.155.0 RVFIX
    // was: static final int[] ORDER = { 1, 3, 0, 2 };      // 0.154.0 PADS (was)
    static final int[] ORDER = { 3, 1, 0, 2 };      // 0.154.0 PADS
    static boolean optional(String id) { return "ankle".equals(id) || "breath".equals(id); }
    static int place(int card) { for (int i = 0; i < ORDER.length; i++) if (ORDER[i] == card) return i + 1; return 0; }
    static int cardIndex(String id) { for (int i = 0; i < RunsToDo.CARDS.length; i++) if (RunsToDo.CARDS[i].id.equals(id)) return i; return -1; }

    /** Runs he has enough of. L7 and L8 were tried and did not repeat well. L10, L11 and L12 are never asked for: no word on them. */
    static final String[] HELD = { "L1", "L2", "L3", "LS", "L9", "L7", "L8" };
    static boolean enough(String code) { for (String s : HELD) if (s.equals(code)) return true; return false; }
    static String enoughLine(String code) { return !enough(code) ? "" : "L7".equals(code) || "L8".equals(code) ? UNSURE_LINE : ENOUGH_LINE; }

    static final class Item {
        String id = "", name = "", runs = "", why = ""; int state, want, held; boolean ticked;
        String count() { return ticked && held < want ? "marked done by you" : held + " of " + want + " done"; }
    }

    // ------------------------------------------------------------------ the step test's rungs
    /** Strap and rung of the six runs that are wanted, then the optional dry one. */
    static final String[] RUNGS = { "A100", "A200", "A300", "A400", "B100", "C100", "ADRY" }; static final int RUNGS_WANTED = 6;
    static String rungName(String id) { return "ADRY".equals(id) ? "A 100 dry" : id.substring(0, 1) + " " + id.substring(1); }
    static String rungLong(String id) { return "strap " + id.substring(0, 1) + " at " + ("ADRY".equals(id) ? "100 ohm, dry" : id.substring(1) + " ohm"); }

    /** The step test's run sheet is of 21 Dec 2026: older cell steps were other tests. */
    static final long KIT1_SINCE_S = 1797811200L;
    /** The last switch comes at 6:00: a shorter record can not hold all six edges. */
    static final int FULL_S = 365;
    static final String N_SECONDS = "kit1_s", N_RUNG = "kit1_rung", RUNG_NONE = "none";

    /** One cell-step reading of strap A in this copy: seconds of the live record (-1 = not noted), its rung id ("" = not known). */
    static final class Step { long ms; int seconds = -1, edges = -1; String rung = ""; boolean full() { return seconds > 0 ? seconds >= FULL_S && (edges < 0 || edges >= 4) : edges >= 4; } }

    /** The cell-step readings among the reading notes, oldest first. */
    static List<Step> steps(Map<Long, Map<String, String>> notes) {
        List<Step> l = new ArrayList<>(); if (notes == null) return l;
        for (Map.Entry<Long, Map<String, String>> e : notes.entrySet()) {
            Map<String, String> m = e.getValue(); if (m == null || e.getKey() < KIT1_SINCE_S || !m.containsKey(N_SECONDS) && !m.containsKey(N_RUNG) && !m.containsKey("cellstep_inputs")) continue;
            Step s = new Step(); s.ms = e.getKey() * 1000L; s.edges = edges(m.get("cellstep_edges"));
            try { if (m.containsKey(N_SECONDS)) s.seconds = Integer.parseInt(m.get(N_SECONDS).trim()); } catch (Throwable ignored) { }
            String r = m.get(N_RUNG); s.rung = r != null && (RUNG_NONE.equals(r) || known(r)) ? r : rungOf(m.get("cellstep_inputs")); l.add(s);
        }
        java.util.Collections.sort(l, new java.util.Comparator<Step>() { @Override public int compare(Step a, Step b) { return Long.compare(a.ms, b.ms); } });
        return l;
    }
    static boolean known(String rung) { for (String s : RUNGS) if (s.equals(rung)) return true; return false; }
    /** "on 3/3 off 2/3 clean 5 ..." = 5 edges found; -1 = no such note. */
    static int edges(String note) {
        if (note == null) return -1;
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("on (\\d)/3 off (\\d)/3").matcher(note); return m.find() ? Integer.parseInt(m.group(1)) + Integer.parseInt(m.group(2)) : -1;
    }
    /** The rung from the meter numbers of an analysed run ("... R2 101.20 ohm; offset 0.80 ohm"): within 8 % of 100, 200, 300 or 400 ohm (the old rail rung of about 440 is none of them), else "". */
    static String rungOf(String inputs) {
        if (inputs == null) return "";
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("R2 ([0-9.]+) ohm; offset (-?[0-9.]+) ohm").matcher(inputs); if (!m.find()) return "";
        try { double r = Double.parseDouble(m.group(1)) - Double.parseDouble(m.group(2)); for (int k = 100; k <= 400; k += 100) if (Math.abs(r - k) <= 0.08 * k) return "A" + k; } catch (Throwable ignored) { }
        return "";
    }

    // ------------------------------------------------------------------ the lead runs
    /** One finished lead run: its code, the step id of the button that started it ("" = none), its shared start. EVE = a whole evening that was seen complete. */
    static final class Run { final String code, step; final long ms; Run(String code, String step, long ms) { this.code = code; this.step = step == null ? "" : step; this.ms = ms; } }
    static final String EVE = "EVE";

    /** The finished runs among the packets: every strap of the run delivered, each with the app's own minimum of clean beats. recs = the run log (which button started a run). */
    static List<Run> finished(List<LeadPacket> all, List<RunCheck.Rec> recs) {
        Map<String, List<LeadPacket>> by = new java.util.LinkedHashMap<>(); List<Run> o = new ArrayList<>();
        // was: if (all != null) for (LeadPacket p : all) { if (p == null || p.triAt <= 0L || !TriGo.isRun(p.run)) continue; List<LeadPacket> l = by.get(p.key()); if (l == null) { l = new ArrayList<>(); by.put(p.key(), l); } l.add(p); }      // 0.155.0 CHEST3 (was)
        if (all != null) for (LeadPacket p : all) { if (p == null || p.triAt <= 0L || !TriGo.isRun(p.run) || LeadClip.part(p.run)) continue; List<LeadPacket> l = by.get(p.key()); if (l == null) { l = new ArrayList<>(); by.put(p.key(), l); } l.add(p); }      // 0.155.0 CHEST3
        o.addAll(LeadClip.finished(all, recs));      // a guided recording: one run, six chest places or more with all three straps      // 0.155.0 CHEST3
        for (Map.Entry<String, List<LeadPacket>> e : by.entrySet()) {
            List<LeadPacket> l = e.getValue(); String run = l.get(0).run; boolean ok = LeadStore.waiting(run, l).isEmpty();
            for (LeadPacket p : l) if (!HandLeads.isFloor(p.role) && p.cleanBeats < ReadingEnd.CLEAN_BEATS) ok = false;
            RunCheck.Rec r = recs == null ? null : RunCheck.find(recs, e.getKey());
            if (ok) o.add(new Run(run, r == null ? "" : r.step, l.get(0).triAt));
        }
        return o;
    }

    /** What must outlive the 60 newest packets: the runs started from this list, and a complete evening. One line each. */
    static String keep(String old, List<Run> runs, long eveningAt) {
        List<Run> l = kept(old); java.util.LinkedHashMap<String, Run> m = new java.util.LinkedHashMap<>();
        // was: if (runs != null) for (Run r : runs) if (r.step.startsWith("td_")) l.add(r);      // 0.154.0 PADS (was)
        if (runs != null) for (Run r : runs) if (r.step.startsWith("td_") || r.step.startsWith("pd_") || LeadPads.is(r.code)) l.add(r);      // 0.154.0 PADS
        if (eveningAt > 0L) l.add(new Run(EVE, "", eveningAt));
        for (Run r : l) m.put(r.code + ";" + r.step + ";" + r.ms, r);
        List<String> k = new ArrayList<>(m.keySet()); StringBuilder sb = new StringBuilder(); for (int i = Math.max(0, k.size() - 80); i < k.size(); i++) sb.append(sb.length() == 0 ? "" : "\n").append(k.get(i));
        return sb.toString();
    }
    static List<Run> kept(String text) {
        List<Run> l = new ArrayList<>(); if (text == null) return l;
        for (String s : text.split("\n")) { String[] p = s.split(";", -1); try { if (p.length == 3 && Long.parseLong(p[2]) > 0L) l.add(new Run(p[0], p[1], Long.parseLong(p[2]))); } catch (Throwable ignored) { } }
        return l;
    }

    /** The moment the evening was complete after from: two LBV3 runs within 6 hours and an L1 in the 6 hours before the second. 0 = never. */
    static long eveningDone(List<Run> runs, long from) {
        long best = 0L;
        for (Run y : runs) {
            if (y.ms <= from) continue;
            if (EVE.equals(y.code)) { best = Math.max(best, y.ms); continue; }
            if (!"LBV3".equals(y.code)) continue;
            for (Run x : runs) if ("LBV3".equals(x.code) && x.ms > from && x.ms < y.ms && y.ms - x.ms <= EVENING_MS)
                for (Run r : runs) if ("L1".equals(r.code) && plain(r) && r.ms > from && r.ms < y.ms && y.ms - r.ms <= EVENING_MS) best = Math.max(best, y.ms);
        }
        return best;
    }
    /** An L1 of the ankle or breath-hold pairs is no reference for the evening (run 1 of the ankle pair is an ordinary one). */
    private static boolean plain(Run r) { return RunsToDo.tagOf(r.step).isEmpty(); }

    /** 0 to 3 runs of the evening. ticks = when he ticked R1, R2 and R4 on its own screen (0 = not). An evening that was left unfinished starts again after 6 hours: its runs belong together. */
    static int evening(List<Run> runs, long[] ticks, long from, long now) {
        if (eveningDone(runs, from) > 0L) return 3;
        int v3 = 0; boolean own = false, any = false;
        for (Run r : runs) { if (r.ms <= from || now - r.ms > EVENING_MS) continue; if ("LBV3".equals(r.code)) v3++; else if ("L1".equals(r.code) && plain(r)) { any = true; if ("r1".equals(r.step)) own = true; } }
        boolean t1 = tick(ticks, 0, from), t2 = tick(ticks, 1, from), t4 = tick(ticks, 2, from);
        v3 = Math.min(2, Math.max(v3, (t2 ? 1 : 0) + (t4 ? 1 : 0)));
        return (own || t1 || any && v3 > 0 ? 1 : 0) + v3;
    }
    private static boolean tick(long[] t, int i, long from) { return t != null && t.length > i && t[i] > from; }

    /** 0, 1 or 2 runs of a pair: 2 when run 2 came within 6 hours after run 1 (as the page's own pair line), 1 while run 1 still waits for it. */
    static int pair(List<Run> runs, String one, String two, long from, long now) {
        int n = 0;
        for (Run a : runs) { if (!one.equals(a.step) || a.ms <= from) continue; if (now - a.ms <= PAIR_WINDOW_MS) n = Math.max(n, 1); for (Run b : runs) if (two.equals(b.step) && b.ms > a.ms && b.ms - a.ms <= PAIR_WINDOW_MS) return 2; }
        return n;
    }

    // ------------------------------------------------------------------ everything together
    /** What is known: finished runs, cell steps, the evening's ticks, his own marks (card id or rung id -> { ticked at (0 = no), count again from }), how many readings of each run are held. */
    static final class In {
        List<Run> runs = new ArrayList<>(); List<Step> steps = new ArrayList<>(); long[] evening = new long[3]; Map<String, long[]> marks = new HashMap<>(); Map<String, Integer> held = new HashMap<>();
        long on(String id) { long[] m = marks.get(id); return m == null ? 0L : m[0]; } long from(String id) { long[] m = marks.get(id); return m == null ? 0L : m[1]; }
    }

    /** A full run of this rung is held, or he ticked it (both after the card's own undo). */
    static boolean rungHeld(In in, String id) { return in.on(id) > in.from("step") || rungSeen(in, id); }
    static boolean rungSeen(In in, String id) { long from = Math.max(in.from(id), in.from("step")); for (Step s : in.steps) if (s.full() && id.equals(s.rung) && s.ms > from) return true; return false; }
    static String nextRung(In in) { for (int i = 0; i < RUNGS_WANTED; i++) if (!rungHeld(in, RUNGS[i])) return RUNGS[i]; return ""; }

    static int heldOf(In in, String card, long now) {
        long from = in.from(card); int n = 0;
        if ("step".equals(card)) { for (int i = 0; i < RUNGS_WANTED; i++) if (rungHeld(in, RUNGS[i])) n++; return n; }
        // was: if ("evening".equals(card)) return evening(in.runs, in.evening, from, now);      // 0.154.0 PADS (was)
        // was: if ("evening".equals(card)) return LeadPads.held(in.runs, from, now);      // 0.154.0 PADS      // 0.155.0 CHEST3 (was)
        if ("evening".equals(card)) return LeadPads.guided(in.runs, from) ? LeadPads.WANT : LeadPads.held(in.runs, from, now);      // 0.154.0 PADS      // 0.155.0 CHEST3
        if ("ankle".equals(card)) return pair(in.runs, RunsToDo.RA1, RunsToDo.RA2, from, now);
        return pair(in.runs, RunsToDo.BOUT, RunsToDo.BIN, from, now);
    }
    // was: static int wantOf(String card) { return "step".equals(card) ? RUNGS_WANTED : "evening".equals(card) ? 3 : 2; }      // 0.154.0 PADS (was)
    static int wantOf(String card) { return "step".equals(card) ? RUNGS_WANTED : "evening".equals(card) ? LeadPads.WANT : 2; }      // 0.154.0 PADS

    /** The four cards in the order they are asked, then the runs he has enough of. */
    static List<Item> items(In in, long now) {
        List<Item> l = new ArrayList<>();
        for (int c : ORDER) {
            // was: RunsToDo.Card k = RunsToDo.CARDS[c]; Item i = new Item(); i.id = k.id; i.name = k.title; i.want = wantOf(k.id); i.held = Math.min(i.want, heldOf(in, k.id, now)); i.ticked = in.on(k.id) > 0L;      // 0.155.0 CHEST3 (was)
            RunsToDo.Card k = RunsToDo.CARDS[c]; Item i = new Item(); i.id = k.id; i.name = k.title; i.want = wantOf(k.id); i.held = Math.min(i.want, heldOf(in, k.id, now)); i.ticked = in.on(k.id) > 0L; if ("evening".equals(k.id)) { int[] hw = LeadPads.heldWant(in.runs, in.from(k.id), now); i.held = hw[0]; i.want = hw[1]; }      // 0.155.0 CHEST3
            i.state = i.ticked || i.held >= i.want ? ENOUGH : optional(k.id) ? OPTIONAL : MISSING;
            if ("step".equals(k.id)) { String r = nextRung(in); i.runs = "cell steps"; i.why = "A known voltage gives the true size of the ECG on each strap." + (r.isEmpty() ? "" : " Next: " + rungLong(r) + "."); }
            // was: else if ("evening".equals(k.id)) { i.runs = "L1, LBV3, LBV3"; i.why = "All three straps and the H10 on one heartbeat, lying down. It starts with its own L1."; }      // 0.154.0 PADS (was)
            // was: else if ("evening".equals(k.id)) { i.runs = "L1, PDL1, PDV1, PDLW, PDV1, PDV2"; i.why = "The P wave at V1 and the Lewis lead, the S dip at V2, with gel pads. It starts with its own L1."; }      // 0.154.0 PADS      // 0.155.0 WORDS (was)
            else if ("evening".equals(k.id)) { i.runs = i.want == 1 ? "PDT, PDX" : "L1, PDL1, PDV1, PDLW, PDV1, PDV2"; i.why = "All 12 leads, the P wave in the Lewis lead and the S dip at V2, with gel pads, lying down."; }      // 0.154.0 PADS      // 0.155.0 WORDS
            else if ("ankle".equals(k.id)) { i.runs = "L1, L1"; i.why = "Both ankles read the same lead. Only the size, side by side, is open."; }
            else { i.runs = "L1, L1"; i.why = "What it does to your heart rate is known. Only the axis is open."; }
            l.add(i);
        }
        for (String c : HELD) { Item i = new Item(); i.id = c; i.name = LeadNext.title(c); i.runs = c; i.state = ENOUGH; Integer n = in.held.get(c); i.held = n == null ? 0 : n; i.want = 0; i.why = enoughLine(c); l.add(i); }
        return l;
    }
    /** The run that is missing: an evening that has begun goes on first (its runs belong together), then the order of the list. */
    static Item next(List<Item> l) { Item e = of(l, "evening"); if (e != null && e.state == MISSING && e.held > 0) return e; for (Item i : l) if (i.state == MISSING) return i; return null; }
    static Item of(List<Item> l, String id) { for (Item i : l) if (i.id.equals(id)) return i; return null; }

    /** The cards that are done, in the order of RunsToDo.CARDS. */
    static boolean[] done(List<Item> l) { boolean[] d = new boolean[RunsToDo.CARDS.length]; for (int i = 0; i < d.length; i++) { Item x = of(l, RunsToDo.CARDS[i].id); d[i] = x != null && x.state == ENOUGH; } return d; }
    /** The card that opens by itself: the first one missing, else none (the optional ones wait for a tap). */
    static int nextOpen(List<Item> l) { Item n = next(l); return n == null ? -1 : cardIndex(n.id); }

    /** The line under 'Runs to do' and on top of its page. */
    static String progress(List<Item> l) {
        Item n = next(l); if (n != null) return "Missing: " + n.name + ". " + n.held + " of " + n.want + " done.";
        int o = 0; for (Item i : l) if (i.state == OPTIONAL) o++;
        return NOTHING + (o == 0 ? "" : o == 1 ? " One optional card is left." : " " + o + " optional cards are left.");
    }
    /** The result card's line after a run. */
    static String line(List<Item> l) { Item n = next(l); return n == null ? NOTHING : "Still missing: " + n.name + ", " + n.held + " of " + n.want + " done."; }

    /** A tap on Done (or on a rung): { ticked at, count again from }. Not done: ticked. Ticked by hand only: the tick goes. Seen by the app itself: the count starts again now. */
    static long[] tap(boolean shownDone, boolean seenByApp, long[] was, long now) {
        long from = was == null ? 0L : was[1];
        return !shownDone ? new long[] { now, from } : new long[] { 0L, seenByApp ? now : from };
    }

    // ------------------------------------------------------------------ Today
    static final int FROM_H = 9, TO_H = 21; static final long QUIET_MS = 60000L, SAME_SHOW_MS = 5L * 60000L; static final int MOST_CARDS = 2;
    /** True when Today may show the line now. lastEnd = the end of the last reading (0 = not known), shown = when the line was last put up, hide = quiet until, others = the other small cards on Today. */
    static boolean today(long now, TimeZone tz, boolean on, boolean reading, long lastEnd, long shown, long hide, int others) {
        if (!on || reading || others >= MOST_CARDS || now < hide) return false;
        if (lastEnd > 0L && now >= lastEnd && now - lastEnd < QUIET_MS) return false;
        Calendar c = Calendar.getInstance(tz); c.setTimeInMillis(now); int h = c.get(Calendar.HOUR_OF_DAY); if (h < FROM_H || h >= TO_H) return false;
        if (!LeadNext.sameDay(shown, now, tz)) return true;
        return now >= shown && now - shown < SAME_SHOW_MS;      // the same showing: a redraw of the page does not take it away
    }
    /** The start of the day that is days after today (1 = tomorrow). */
    static long dayStart(long now, TimeZone tz, int days) { Calendar c = Calendar.getInstance(tz); c.setTimeInMillis(now); c.set(Calendar.HOUR_OF_DAY, 0); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0); c.add(Calendar.DAY_OF_MONTH, days); return c.getTimeInMillis(); }
    static String todayLine(Item i) { return "One run is still missing: " + i.name + " (" + i.held + " of " + i.want + " done). Only when it suits you."; }
}
