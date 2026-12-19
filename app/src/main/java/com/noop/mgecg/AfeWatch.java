package com.noop.mgecg;

// FILE VERSION 0.146.1 (19 Dec 2026): (AFEWATCH) NEW. Is the strap's sensor chip (MAX86176, the 'AFE') still taking the settings the strap asks for? Pure Java (no Android), tested off the phone.
//
// WHY (A970, 19 Dec): strap A's chip stopped taking its settings in the night of 18-19 Dec (and on 5-6 Dec, A657); the strap then runs no SpO2 window at all and keeps its LED current fixed,
// and only Restart strap clears it. Nothing in the app noticed (AfeApply runs only on analysed readings). Two checks, after every pull, on that pull's records:
//   SUB4  every change of the strap's own optical setting word (R18 byte 75, the low nibble of byte 76, bytes 77-80) is met by event 123 sub 4 ('AFE configuration changed') within 3 s
//         when the chip takes it: strap A history with events, 1,347 of 1,349 changes (longest unmatched run 2, 7 Dec after the restart); 19 Dec 37 / 37 before 04:01, then 0 / 6.
//         MATCH_S = 3, RUN_FLAG = 3 unmatched changes in a row = NOT APPLYING (would have flagged 19 Dec 07:32:24). An unmatched change stays PENDING in the state and is checked again
//         against the next pull's events (a late event clears it, review R2); a change counts toward the flag only from the next pull on (review D2) and not while it is in the last
//         HOLD_S = 10 s of a pull.
//   R20   AfeApply.check on the pull's raw optical frames joined to their R18 records (NOT_APPLYING = 3 or more bad frames in a row), only with an unmatched change pending (review R1:
//         a healthy strap asking a step outside 5-11 never flags), no green-off frame, frames before the judged time left out (review D1): 19 Dec 06:16:48-07:38:17 552 / 552 bad.
// A matched change after a flag clears it (the chip took a setting again). Restart strap (AfeHealthPrefs restart_ms, MainActivity passes it) re-arms the watch once: flag and pending
// changes dropped, changes in the first 60 s after it not judged (review B3). Records already judged (index <= the last one, re-sent by a pull) are skipped (review B2); a lower index with
// a time more than 600 s later = a new index run (the index continued across the 6 Dec reboot; this only guards an index reset). Records older than judgeFromTs (MainActivity: 2 days
// before the pull's newest record, the reach of its event query) are not judged (review N5). The bytes 76 bits 4-7 are rail flags (A961), not settings: ignored.
// Lines (key-line token AFE_WATCH): 'not_applying' when a flag starts, 'ok_again' when it clears, 'rearmed' after a Restart strap that met a flag, 'unmatched' for a pull with an
// unmatched change and no flag. Out.refresh: still flagged with a new unmatched change (MainActivity saves the banner again). Sends nothing, writes nothing.

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

final class AfeWatch {
    private AfeWatch() {}

    static final String TOKEN = "AFE_WATCH", PREFS = "afe_watch";
    static final int MATCH_S = 3, RUN_FLAG = 3, HOLD_S = 10, PENDING_MAX = 16;
    static final long REARM_S = 60L, NEW_RUN_S = 600L;

    /** Between pulls: the last record judged (index, word, time), the flag (strap s it started, phone ms it was raised), the pending unmatched changes (strap s, oldest first), the newest
     *  Restart strap already applied (phone ms) and the strap second before which changes are not judged. */
    static final class State {
        long lastIdx = -1L, lastWord = -1L, lastTs = 0L;
        boolean flagged = false;
        long flagTs = 0L, flagMs = 0L, restartSeenMs = 0L, ignoreBefore = 0L;
        final List<Long> pending = new ArrayList<Long>();

        String encode() {
            StringBuilder p = new StringBuilder();
            for (int i = 0; i < pending.size(); i++) { if (i > 0) p.append(':'); p.append(pending.get(i)); }
            return "2," + lastIdx + "," + lastWord + "," + lastTs + "," + (flagged ? 1 : 0) + "," + flagTs + "," + flagMs + "," + restartSeenMs + "," + ignoreBefore + "," + p;
        }

        static State decode(String s) {
            State st = new State();
            if (s == null || s.isEmpty()) return st;
            try {
                String[] p = s.split(",", -1);
                if (p.length != 10 || !"2".equals(p[0])) return st;
                st.lastIdx = Long.parseLong(p[1]); st.lastWord = Long.parseLong(p[2]); st.lastTs = Long.parseLong(p[3]); st.flagged = "1".equals(p[4]);
                st.flagTs = Long.parseLong(p[5]); st.flagMs = Long.parseLong(p[6]); st.restartSeenMs = Long.parseLong(p[7]); st.ignoreBefore = Long.parseLong(p[8]);
                if (!p[9].isEmpty()) for (String x : p[9].split(":")) st.pending.add(Long.parseLong(x));
            } catch (RuntimeException e) { return new State(); }
            return st;
        }
    }

    /** What one pull gave. */
    static final class Out {
        int changes, matched, unmatched, lateMatched;
        boolean startFlag, cleared, refresh;
        String why = "";
        long sinceTs;
        AfeApply.Result r20;
        final List<String> lines = new ArrayList<String>();
    }

    static boolean isR18(byte[] f) { return f != null && f.length == 124 && (f[8] & 0xFF) == 47 && (f[9] & 0xFF) == 18; }
    static long u32(byte[] f, int o) { return (f[o] & 0xFFL) | ((f[o + 1] & 0xFFL) << 8) | ((f[o + 2] & 0xFFL) << 16) | ((f[o + 3] & 0xFFL) << 24); }

    /** The optical setting word of an R18 record: byte 75, the low nibble of byte 76, bytes 77-80 (40 bits; byte 76 bits 4-7 left out). */
    static long word(byte[] r) {
        return ((r[75] & 0xFFL) << 36) | ((r[76] & 0x0FL) << 32) | ((r[77] & 0xFFL) << 24) | ((r[78] & 0xFFL) << 16) | ((r[79] & 0xFFL) << 8) | (r[80] & 0xFFL);
    }

    /** Event 123 inner body with sub-id 4 (u16 @1 = 4): the chip's optical configuration changed. */
    static boolean isSub4(byte[] inner) { return inner != null && inner.length >= 3 && ((inner[1] & 0xFF) | ((inner[2] & 0xFF) << 8)) == 4; }

    /** True when a sub-4 time lies within MATCH_S of ts (sub4 sorted). */
    static boolean matched(long[] sub4, long ts) {
        int i = Arrays.binarySearch(sub4, ts - MATCH_S);
        if (i < 0) i = -i - 1;
        return i < sub4.length && sub4[i] <= ts + MATCH_S;
    }

    /** The oldest strap second the next event query must reach: the oldest pending change, else -1. */
    static long oldestPending(State st) { return st.pending.isEmpty() ? -1L : st.pending.get(0); }

    /** Restart strap at phone ms restartMs (0 = never): applied once; drops the flag and the pending changes, no judging until restart + REARM_S. A line only when a flag was dropped. */
    static String rearm(State st, long restartMs) {
        if (restartMs <= 0L || restartMs <= st.restartSeenMs) return null;
        st.restartSeenMs = restartMs;
        st.ignoreBefore = Math.max(st.ignoreBefore, restartMs / 1000L + REARM_S);
        st.pending.clear();
        if (!st.flagged) return null;
        long was = st.flagTs;
        st.flagged = false; st.flagTs = 0L; st.flagMs = 0L;
        return TOKEN + " rearmed after Restart strap at " + clock(restartMs / 1000L) + " (the flag since " + clock(was) + " is dropped; changes from " + clock(st.ignoreBefore) + " are judged)";
    }

    /** One pull: its frames (R18 and R20, any order, duplicates allowed), the strap seconds of the event-123 sub-4 events around its span and its pending changes, the phone time, and the
     *  oldest strap second to judge. Updates st. */
    static Out step(State st, List<byte[]> frames, List<Long> sub4Ts, long nowMs, long judgeFromTs) {
        Out o = new Out();
        long[] s4 = new long[sub4Ts == null ? 0 : sub4Ts.size()];
        for (int i = 0; i < s4.length; i++) s4[i] = sub4Ts.get(i);
        Arrays.sort(s4);
        // pending changes of earlier pulls: a late sub 4 drops it and every older one (the run starts after it)
        int lastHit = -1;
        for (int i = 0; i < st.pending.size(); i++) if (matched(s4, st.pending.get(i))) lastHit = i;
        if (lastHit >= 0) {
            o.lateMatched = lastHit + 1;
            long hitTs = st.pending.get(lastHit);
            for (int i = 0; i <= lastHit; i++) st.pending.remove(0);
            if (st.flagged) clear(st, o, hitTs, "a late event 123 sub 4");
        }
        long from = Math.max(st.ignoreBefore, judgeFromTs), newest = 0L, before = st.lastTs;      // before: the last record of earlier pulls (review D2)
        // R18 records by index, each once (the first copy kept)
        java.util.TreeMap<Long, byte[]> recs = new java.util.TreeMap<Long, byte[]>();
        if (frames != null) for (byte[] f : frames) if (isR18(f) && !recs.containsKey(u32(f, 11))) recs.put(u32(f, 11), f);
        for (java.util.Map.Entry<Long, byte[]> e : recs.entrySet()) {
            long idx = e.getKey(); byte[] r = e.getValue(); long w = word(r), ts = u32(r, 15);
            newest = Math.max(newest, ts);
            if (st.lastIdx >= 0 && idx <= st.lastIdx) {
                if (ts <= st.lastTs + NEW_RUN_S) continue;      // already judged (re-sent by a pull)
                st.lastIdx = -1L;                                // a lower index much later: a new index run, no previous record
            }
            if (st.lastIdx >= 0 && idx == st.lastIdx + 1 && w != st.lastWord && ts >= from) {
                o.changes++;
                if (matched(s4, ts)) {
                    o.matched++;
                    st.pending.clear();
                    if (st.flagged) clear(st, o, ts, "a matched change");
                } else {
                    o.unmatched++;
                    if (st.pending.size() >= PENDING_MAX) st.pending.remove(1);      // keep the first of the run
                    st.pending.add(ts);
                    if (st.flagged) o.refresh = true;
                }
            }
            st.lastIdx = idx; st.lastWord = w; st.lastTs = ts;
        }
        // the flag: RUN_FLAG pending changes from EARLIER pulls (checked against this pull's events too, review D2) and older than the pull's last HOLD_S seconds
        int judged = 0; for (long t : st.pending) if (t <= before && t <= newest - HOLD_S) judged++;
        if (!st.flagged && judged >= RUN_FLAG) {
            raise(st, o, "sub4", st.pending.get(0), nowMs);
            o.lines.add(TOKEN + " not_applying why=sub4 run=" + judged + " first=" + st.pending.get(0) + " (" + clock(st.pending.get(0)) + ") last=" + st.pending.get(judged - 1) + " ("
                + clock(st.pending.get(judged - 1)) + ") (the strap's optical settings changed " + judged + " times in a row with no event 123 sub 4 within " + MATCH_S + " s; Restart strap clears it)");
        }
        // R20 used vs R18 asked (AfeApply, 3 or more bad frames in a row), only with an unmatched change pending
        List<byte[]> fresh = new ArrayList<byte[]>();      // review D1: only frames from the judged time on (not the pre-restart ones)
        if (frames != null) for (byte[] f : frames) if (f != null && f.length >= 19 && u32(f, 15) >= from) fresh.add(f);
        try { o.r20 = AfeApply.check(fresh); } catch (RuntimeException ex) { o.r20 = null; }
        if (o.r20 != null && o.r20.verdict == AfeApply.NOT_APPLYING && o.r20.greenOff == 0 && !st.flagged && !st.pending.isEmpty()) {      // green-off frames (a step-12 request, 24 Oct) are not a fault
            raise(st, o, "r20", st.pending.get(0), nowMs);
            o.lines.add(TOKEN + " not_applying why=r20 frames=" + o.r20.n + " bad=" + o.r20.bad + " run=" + o.r20.longestRun + " since=" + st.pending.get(0) + " (" + clock(st.pending.get(0))
                + ") newest=" + o.r20.newestTs + " " + o.r20.pair() + " (asked / used; Restart strap clears it)");
        }
        if (!o.startFlag && !st.flagged && o.unmatched > 0)
            o.lines.add(TOKEN + " unmatched changes=" + o.changes + " matched=" + o.matched + " pending=" + st.pending.size() + " (a flag needs " + RUN_FLAG + " in a row)");
        return o;
    }

    private static void raise(State st, Out o, String why, long since, long nowMs) {
        st.flagged = true; st.flagTs = since; st.flagMs = nowMs; o.startFlag = true; o.why = why; o.sinceTs = since;
    }

    private static void clear(State st, Out o, long ts, String how) {
        o.cleared = true;
        o.lines.add(TOKEN + " ok_again ts=" + ts + " (" + clock(ts) + ") the sensor chip took a setting again (" + how + "); not applying since " + st.flagTs + " (" + clock(st.flagTs) + ")");
        st.flagged = false; st.flagTs = 0L; st.flagMs = 0L;
    }

    /** Strap seconds as local day and time (the strap clock is set to UTC seconds at every pull). */
    static String clock(long ts) {
        if (ts <= 0L) return "-";
        java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("dd MMM HH:mm:ss", Locale.UK);
        return f.format(new java.util.Date(ts * 1000L));
    }

    /** The Home banner (AfeHealthPrefs): which strap, since when, what clears it. */
    static String banner(String copyLetter, long sinceTs) {
        String s = copyLetter == null || copyLetter.isEmpty() ? "" : " " + copyLetter;
        return "Strap" + s + " sensor chip: not taking its settings since " + clock(sinceTs) + " (no SpO2 windows while it lasts). Restart strap clears it: You > Research and tests > Restart strap.";
    }
}
