package com.noop.mgecg;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;

// FILE VERSION 0.136.0 (12 Dec 2026, part L): the Bridge runs LBV1 .. LBV6 are never picked or put in a set (they need tape, a bed and the H10: the 4-device evening runs them, LeadEvening); keyOf keeps each
//   LB code as its own candidate (like the chest pairs); LB (the page's chips), LB_EVENING (R2 LBV1, R3 LBV2, R4 LBV1 again) and LB_MORE (LBV3 .. LBV6, optional), lbTonight (the LB runs of the last 6 hours in
//   time order), lbNext and lbHint (the next run of the evening and its one-line hint). The pick, the set and every older line are unchanged.
//   13 Dec (placement decided): LB_EVENING = R2 LBV3, R3 LBV2 (skip it if it strains), R4 LBV3 again; lbDone counts R4 when R3 was skipped; LB_MORE is empty (V1 and V4 to V6 wait for the wired layout).
// FILE VERSION 0.123.0 (7 Dec 2026, LEADUX): NEW. The most useful next lead run, from the packets this copy holds (LeadStore): most data for the least effort.
//  1. a run never done in this copy (hands-only runs before the runs that need a wire and a foil), in ORDER;
//  2. then a run whose newest result had a problem: a strap's packet never arrived, too few clean beats on a strap (under ReadingEnd.CLEAN_BEATS, the app's own end rule), the contact quality flag
//     (LeadHistory: R spread more than twice the strap's usual), or the closure warning (L5 / L7: I + III against II leaves more than CLOSURE_WARN_PCT % of II, the same line as SixLead's problem sentence);
//  3. then the run done longest ago.
// Hands-only runs come before wired ones in every tier (least effort). The chest pairs L12a .. L12c need a limb run (L1, L7 or L9) of the same day (their card takes lead III from it): before one is held
// they are not offered. A set ("Do a set") is the hands-only runs in the same order. The why is one line. Pure Java (tested off the phone); the joins come from LeadHistory's cache.
final class LeadNext {
    private LeadNext() { }

    /** The runs offered, most useful first inside each group (the order of the page's chips). L6 stands for its chest sites L6V1 .. L6V6. */
    static final String[] HANDS = { "L7", "L8", "L9", "L1", "LS", "L2", "L3", "L11", "L10", "L12a", "L12b", "L12c" };
    static final String[] WIRE = { "L5", "L4", "L6" };
    static final int FEW_BEATS = ReadingEnd.CLEAN_BEATS;      // 64
    static final double CLOSURE_WARN_PCT = 50.0;              // SixLead.join: "I + III does not add up to II (residual N % of II)" above 50 %
    static final int NEVER = 1, PROBLEM = 2, OLDEST = 3;

    /** The candidate code of a run code: the pair itself for L12a .. L12c, L6 for L6V1 .. L6V6, else the code. */
    static String keyOf(String run) { if (run == null) return ""; if (!TriGo.pair(run).isEmpty() || TriGo.isBridgeRun(run)) return run; return TriGo.base(run); }      // 0.136.0: each LB code is its own candidate
    static boolean hands(String key) { for (String k : HANDS) if (k.equals(key)) return true; return false; }

    /** The newest run of one candidate in this copy. */
    static final class Summary { String key = "", run = "", problem = ""; long atMs; int packets; }

    /** The newest run of every candidate among the packets (any order). tz / now: which runs are of today (limbToday). Worker thread (joins). */
    static Map<String, Summary> summarise(List<LeadPacket> all) {
        Map<String, List<LeadPacket>> byRun = new LinkedHashMap<>();
        if (all != null) for (LeadPacket p : all) { if (p == null || !TriGo.isRun(p.run)) continue; List<LeadPacket> l = byRun.get(p.key()); if (l == null) { l = new ArrayList<>(); byRun.put(p.key(), l); } l.add(p); }
        Map<String, List<LeadPacket>> newest = new LinkedHashMap<>(); Map<String, Long> at = new LinkedHashMap<>();
        for (List<LeadPacket> ks : byRun.values()) {
            String k = keyOf(ks.get(0).run); long ms = LeadGains.runMs(ks.toArray(new LeadPacket[0]));
            Long was = at.get(k);
            if (was == null || ms > was) { at.put(k, ms); newest.put(k, ks); }
        }
        Map<String, Summary> out = new LinkedHashMap<>();
        for (Map.Entry<String, List<LeadPacket>> e : newest.entrySet()) {
            Summary s = new Summary(); s.key = e.getKey(); List<LeadPacket> ks = e.getValue();
            s.run = ks.get(0).run; s.atMs = at.get(e.getKey()); s.packets = ks.size();
            s.problem = problem(ks, all);
            out.put(s.key, s);
        }
        return out;
    }

    /** The first problem of one run's packets, in plain words ("" = none): a missing strap, too few clean beats, the contact quality flag, the closure warning. */
    static String problem(List<LeadPacket> ks, List<LeadPacket> all) {
        if (ks == null || ks.isEmpty()) return "";
        String run = ks.get(0).run;
        String wait = LeadStore.waiting(run, ks);
        if (!wait.isEmpty()) return "no packet from strap " + wait.substring("Waiting for strap ".length());
        for (LeadPacket p : ks) if (!HandLeads.isFloor(p.role) && p.cleanBeats < FEW_BEATS) return "too few clean beats on " + p.letter + " (" + p.cleanBeats + ")";
        try {
            LeadHistory.Contact c = LeadHistory.contact(HandLeads.nonFloor(ks.toArray(new LeadPacket[0])), all);
            if (!c.flags.isEmpty()) { String f = c.flags.get(0); return "contact flag: " + (f.startsWith("Strap ") ? f.substring(0, 1).toLowerCase(Locale.UK) + f.substring(1) : f); }
        } catch (Throwable ignored) { }
        String b = TriGo.base(run);
        if (("L5".equals(b) || "L7".equals(b)) && ks.size() >= 3) {
            try { SixLead.Result r = LeadHistory.joined(ks); if (r != null && r.closure && r.closureRelPct > CLOSURE_WARN_PCT) return String.format(Locale.UK, "closure warning (I + III left %.0f %% of II)", r.closureRelPct); } catch (Throwable ignored) { }
        }
        return "";
    }

    /** True when the packets hold a limb run (L1, L7 or L9) started on the same local day as now. */
    static boolean limbToday(Map<String, Summary> s, long now, TimeZone tz) {
        if (s == null) return false;
        for (String k : new String[] { "L1", "L7", "L9" }) { Summary x = s.get(k); if (x != null && sameDay(x.atMs, now, tz)) return true; }
        return false;
    }
    static boolean sameDay(long a, long b, TimeZone tz) {
        SimpleDateFormat f = new SimpleDateFormat("yyyyMMdd", Locale.UK); f.setTimeZone(tz == null ? TimeZone.getDefault() : tz);
        return a > 0L && b > 0L && f.format(new Date(a)).equals(f.format(new Date(b)));
    }
    private static boolean isPair(String k) { return k.startsWith("L12"); }

    /** The pick: code (a candidate key), its tier and the one-line why. */
    static final class Pick { String code = "", why = ""; int tier; long lastMs; }

    /** The most useful next run. limb = a limb run of today is held (the chest pairs may be offered). */
    static Pick pick(Map<String, Summary> s, long now, TimeZone tz) {
        List<Pick> l = order(s, now, tz, limbToday(s, now, tz), null);
        return l.isEmpty() ? new Pick() : l.get(0);
    }

    /** Every candidate in the order of the rule (tier 1, 2, 3; hands-only before wire in each tier). only = HANDS to list the hands-only runs (a set), null for all. */
    static List<Pick> order(Map<String, Summary> s, long now, TimeZone tz, boolean limb, String[] only) {
        if (s == null) s = new LinkedHashMap<>();
        List<Pick> out = new ArrayList<>();
        String[][] groups = only != null ? new String[][] { only } : new String[][] { HANDS, WIRE };
        for (int tier = NEVER; tier <= OLDEST; tier++) {
            for (String[] g : groups) {
                List<Pick> t = new ArrayList<>();
                for (String k : g) {
                    if (isPair(k) && !limb) continue;
                    Summary x = s.get(k);
                    Pick p = new Pick(); p.code = k;
                    if (tier == NEVER && x == null) { p.tier = NEVER; p.why = "never done in this copy"; }
                    else if (tier == PROBLEM && x != null && !x.problem.isEmpty()) { p.tier = PROBLEM; p.lastMs = x.atMs; p.why = "last run " + day(x.atMs, tz) + ": " + x.problem; }
                    else if (tier == OLDEST && x != null && x.problem.isEmpty()) { p.tier = OLDEST; p.lastMs = x.atMs; p.why = "done longest ago (" + day(x.atMs, tz) + ")"; }
                    else continue;
                    t.add(p);
                }
                if (tier == OLDEST) java.util.Collections.sort(t, new java.util.Comparator<Pick>() { @Override public int compare(Pick a, Pick b) { return Long.compare(a.lastMs, b.lastMs); } });
                out.addAll(t);
            }
        }
        return out;
    }

    /** The runs of "Do a set": L1 first, the session's anchor (I + III; POSTURE protocol 7: every session starts with an L1), then the other hands-only runs in the order of the rule. A chest pair
     *  joins only after a limb run (held today, or earlier in the set: L1 always is). */
    static List<String> set(Map<String, Summary> s, long now, TimeZone tz) {
        boolean limb = limbToday(s, now, tz);
        List<String> out = new ArrayList<>(), pairs = new ArrayList<>();
        out.add("L1");
        for (Pick p : order(s, now, tz, true, HANDS)) { if (isPair(p.code)) pairs.add(p.code); else if (!"L1".equals(p.code)) out.add(p.code); }
        boolean limbInSet = false; for (String k : out) if ("L1".equals(k) || "L7".equals(k) || "L9".equals(k)) limbInSet = true;
        if (limb || limbInSet) out.addAll(pairs);
        return out;
    }

    /** "6 Dec" (today: the time, "21:40"). */
    static String day(long ms, TimeZone tz) {
        SimpleDateFormat f = new SimpleDateFormat("d MMM", Locale.UK); f.setTimeZone(tz == null ? TimeZone.getDefault() : tz);
        return f.format(new Date(ms));
    }

    /** The title of a candidate for the page ("Closure, no wires: three straps", "Chest V1 + V4, no wire"). */
    static String title(String key) {
        if (!TriGo.pair(key).isEmpty()) return "Chest " + TriGo.pairText(key) + ", no wire";
        if ("L2".equals(key)) return "Closure: two straps on the ankle";
        if ("L4".equals(key)) return "Six leads, wrist only";
        if ("L6".equals(key)) return "Seven leads: add a chest lead";
        return LeadText.menuTitle(key);
    }

    /** The line of the card and the page: "L7  ·  Closure, no wires: three straps  ·  never done in this copy". */
    static String line(Pick p) {
        if (p == null || p.code.isEmpty()) return "";
        String code = !TriGo.pair(p.code).isEmpty() ? "L12 " + TriGo.pairText(p.code) : p.code;
        return code + "  ·  " + title(p.code) + "  ·  " + p.why;
    }
    // ------------------------------------------------------------------ 0.136.0: the Bridge runs of the evening
    /** The chips of the Lead runs page (site order). */
    static final String[] LB = TriGo.LB_RUNS;
    /** The evening's runs after R1 (L1), 13 Dec: R2 LBV3, R3 LBV2 (B to V2, A's band up; skip it if it strains), R4 LBV3 again within 30 minutes of R2. */
    static final String[] LB_EVENING = { "LBV3", "LBV2", "LBV3" };
    /** Optional afterwards: none since 13 Dec (V1 and V4 to V6 wait for the wired layout). */
    static final String[] LB_MORE = { };
    static final long LB_WINDOW_MS = 6L * 3600L * 1000L;

    /** The LB runs started in the last 6 hours, oldest first, one entry per run (its packets of every copy count once). */
    static List<String> lbTonight(List<LeadPacket> all, long now) {
        Map<String, Long> at = new LinkedHashMap<>(); Map<String, String> run = new LinkedHashMap<>();
        if (all != null) for (LeadPacket p : all) {
            if (p == null || !TriGo.isBridgeRun(p.run)) continue;
            long ms = p.triAt > 0L ? p.triAt : p.startMs;
            if (ms <= 0L || ms > now + 60000L || now - ms > LB_WINDOW_MS) continue;
            Long was = at.get(p.key()); if (was == null || ms < was) at.put(p.key(), ms); run.put(p.key(), p.run);
        }
        List<Map.Entry<String, Long>> l = new ArrayList<>(at.entrySet());
        java.util.Collections.sort(l, new java.util.Comparator<Map.Entry<String, Long>>() { @Override public int compare(Map.Entry<String, Long> a, Map.Entry<String, Long> b) { return Long.compare(a.getValue(), b.getValue()); } });
        List<String> out = new ArrayList<>(); for (Map.Entry<String, Long> e : l) out.add(run.get(e.getKey()));
        return out;
    }

    /** How far the evening has gone: the number of LB_EVENING then LB_MORE steps matched, in order, by the runs of tonight (a run out of order is skipped over). 13 Dec: R3 may be skipped, so R2's run
     *  again right after R2 counts as R4 (R2 R4 = 3 steps done). */
    static int lbDone(List<String> tonight) {
        String[] seq = lbSeq(); int i = 0;
        if (tonight != null) for (String r : tonight) { if (i == 1 && seq.length > 2 && r.equals(seq[2])) i = 3; else if (i < seq.length && seq[i].equals(r)) i++; }
        return i;
    }
    private static String[] lbSeq() { String[] s = new String[LB_EVENING.length + LB_MORE.length]; System.arraycopy(LB_EVENING, 0, s, 0, LB_EVENING.length); System.arraycopy(LB_MORE, 0, s, LB_EVENING.length, LB_MORE.length); return s; }

    /** The next LB run of the evening ("" = all done): LBV3, LBV2 (or skipped), LBV3 again (the repeat). */
    static String lbNext(List<String> tonight) { String[] seq = lbSeq(); int i = lbDone(tonight); return i < seq.length ? seq[i] : ""; }

    /** The one-line hint of the next LB run. */
    static String lbHint(List<String> tonight) {
        int i = lbDone(tonight); String[] seq = lbSeq();
        if (i == 0) return "Next tonight: LBV3 (R2), strap B taped at V3";
        if (i == 1) return "Next tonight: LBV2 (R3): move only strap B to V2, A's band up to just below the armpit fold (skip it if it strains)";
        if (i == 2) return "Next tonight: LBV3 again (R4), within 30 minutes of R2: strap B back to V3, A's band back level with your nipple";
        if (i < seq.length) return "Optional, for the 12-lead: " + seq[i] + " (only strap B moves; the H10 stays as it is)";
        return "Tonight's LB runs are done: bundle and send (4-device evening, step 7)";
    }

    /** The short code shown on a chip or spoken ("L12 V1 + V4"). */
    static String shortCode(String key) { return !TriGo.pair(key).isEmpty() ? "L12 " + TriGo.pairText(key) : key; }
}
