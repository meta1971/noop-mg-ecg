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
// FILE VERSION 0.147.0 (19 Dec 2026): (FINAL WRIST30, SMOKE-2 optional guard, 20 Dec) wristStep(..., recTs, ...): a wrist on / off event is judged only when the pull's records reach 30 s after it and hold a second within 5 s of that (keptRecording / recSeconds); a wrist-off at the last second a strap recorded is never judged (line wrist_not_judged). Without a record list the HOLD_S rule alone, as before.
// FILE VERSION 0.147.0 (19 Dec 2026): (FINAL BUG-1, REVIEW-CODE-2, 20 Dec) shortFlag: SHORT_FLAG_S = 2 x Spo2Catch.PERIOD + 300 s = 2,700 s (= WIN_GAP_MAX_S) and 'at most', so a window flag (onset = its first missed slot, earliest clear = the next slot that ran, 2,400 s or more later) that clears gives its readings back (RISK-6 untag); was '< 2,400 s', which a window flag never met.
// FILE VERSION 0.147.0 (19 Dec 2026): (N6) readingNote / toTag: a reading taken while the watch is flagged (from the onset, no Restart strap after the flag) gets the afe_health note 'AFE_NOT_APPLYING source=afe_watch ...', so Baseline and Trends leave it out (EcgPage after a reading; MainActivity for the readings between the onset and the flag). (R4) the missed-window path (windowStep / windowVerdict): besides the sub-4 path, 2 predicted SpO2 windows in a row (Spo2Catch's plan slots) missed in strap state 2 raise the flag why=windows (~40 min; the sub-4 path flagged 19 Dec 3.5 h after the onset when no setting changed); a window the strap ran clears it; windows with a timed raw capture or a state change are not judged. (AFEWIN) missed-window path (AUDIT-BODY M4): a window under one of the app's busy spans (timed captures incl. SLOT_TEST and a catch from T - 20, the raw capture, ECG readings) or with records at 50 a second is not judged; judged only once the records reach t + 630 and values up to t + 630 count as ran (FAULTRISK: a healthy window starts within 600 s). Wrist path (S2): a wrist event 9 / 10 with no event 123 sub 4 within 5 s, outside the strap's sessions (113-114, 115-116) and the busy spans and after the last Restart strap, raises the flag why=wrist; a healthy one clears it. blocksCatch (AUDIT-STABLE S5). Win keeps the newest wrist event ('2,...'; '1,...' still read). (REVIEW-CODE BUG-2 / RISK-6) a miss run starts again after a gap of more than 2,700 s between judged windows (no run across nights); a window or a healthy wrist event before the onset never clears a flag; shortFlag / toUntag: a flag cleared within 2,400 s of its onset gives afe_watch's tags back (Out.clearedTs). (SMOKE-1 F1) the window path judges 'ran' on the window words (R18Codec.spo2Window, 10 s in t - 10 .. t + 630; or 2 s before a capture that began at t + 3 or later), no longer on byte 82 (replay of all held nights: A 1,137 ran / 20 missed, all in episode 1; B 59 / 0; C 108 / 0); a capture or ECG reading begun before t + 3 skips the window for good (window_skipped; raw frames near a waiting window are kept in 'win', '3,...'); a miss run continues only over the next slots of the same plan (one skipped slot allowed).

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
        long clearedTs;      // 0.147.0 AFEWIN (REVIEW-CODE RISK-6): the strap second the flag cleared at (0 = not cleared)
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
        o.clearedTs = ts;      // 0.147.0 AFEWIN (RISK-6)
        o.lines.add(TOKEN + " ok_again ts=" + ts + " (" + clock(ts) + ") the sensor chip took a setting again (" + how + "); not applying since " + st.flagTs + " (" + clock(st.flagTs) + ")");
        st.flagged = false; st.flagTs = 0L; st.flagMs = 0L;
    }

    /** Strap seconds as local day and time (the strap clock is set to UTC seconds at every pull). */
    static String clock(long ts) {
        if (ts <= 0L) return "-";
        java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("dd MMM HH:mm:ss", Locale.UK);
        return f.format(new java.util.Date(ts * 1000L));
    }

    // 0.147.0 R4 begin
    /** 0.147.0 R4: the missed-window path. WIN_FLAG = 2 predicted SpO2 windows in a row missed in strap state 2 (~40 min) raise the flag (why=windows). */
    static final int WIN_FLAG = 2, WIN_S = 30, WIN_EARLY_S = 10, WIN_LATE_S = 50, WIN_COVER_PCT = 90;
    /** FIX-A (AUDIT-BODY M4; FAULTRISK: a predicted window is healthy when a window STARTS within 600 s of it): the strap may run it up to 600 s late, so a window is judged only once the
     *  records reach t + 630 and SpO2 values anywhere in t - 10 .. t + 630 count as ran. BUSY_BEFORE_S: an app capture / ECG span starting up to 20 s before t (a catch starts at t - 20). */
    static final int WIN_HEALTHY_S = 600, BUSY_BEFORE_S = 20;
    /** FIX-A (REVIEW-CODE BUG-2): 2 x Spo2Catch's 1,200-s period + 300: one capture-skipped window still counts as 'in a row', a new night (or a long gap) starts the run again. */
    static final long WIN_GAP_MAX_S = 2700L;
    /** FIX-A (SMOKE-1 F1a; FAULTRISK's healthy marker): the strap ran a window when its window words show, R18Codec.spo2Window (byte 78 and byte 80 low nibbles 1-11; outside a window
     *  bytes 78-80 read 12 / 2 / 12): WORDS_MIN seconds of them in t - 10 .. t + 630, whatever the SpO2 byte (byte 82) read (A: 94 of 120 old 'missed' windows had the words and an
     *  invalid byte 82; fault episodes 1 and 2: 0 seconds of words in 40,201 SLEEP records). With an app capture or a 50-a-second record starting at c >= t + 3 (a catch starts at t + 4),
     *  WORDS_BEFORE_CAP seconds before c also count (held windows A / B / C: the words start at t + 0 / + 1 in 1,507 of 1,531, at - 1 / + 2 in 21, at + 600 in 3; 3 Dec 14:27: they stayed on through a 90-s capture). */
    static final int WORDS_MIN = 10, WORDS_BEFORE_CAP = 2, CAP_LATE_S = 3, CAPS_MAX = 32;
    /** FIX-A (SMOKE-1 F1c): a miss continues the run only when the previous miss is a slot of the same plan (the current SLEEP run) with at most one slot between (one not judged). */
    static final long SLOT_MATCH_S = 5L;
    /** Between pulls (prefs afe_watch, key 'win'): the newest window judged (strap s), the run of missed windows and its first window; FIX-A (S2): the newest wrist event judged;
     *  FIX-A (SMOKE-1 F1b / F1c): the newest missed window and, for windows not yet judged, the start of a raw capture seen near them ('t:c' pairs; raw frames come only with the pull
     *  that held the capture). '3,...'; '2,...' and '1,...' still read. */
    static final class Win {
        long lastT = 0L, firstMissT = 0L, lastWrist = 0L, lastMissT = 0L; int miss = 0;
        java.util.TreeMap<Long, Long> caps = new java.util.TreeMap<Long, Long>();
        String encode() {
            StringBuilder c = new StringBuilder();
            for (java.util.Map.Entry<Long, Long> e : caps.entrySet()) { if (c.length() > 0) c.append(';'); c.append(e.getKey()).append(':').append(e.getValue()); }
            return "3," + lastT + "," + miss + "," + firstMissT + "," + lastWrist + "," + lastMissT + "," + c;
        }
        static Win decode(String s) {
            Win w = new Win();
            try { String[] p = s == null ? new String[0] : s.split(",", -1);
                if ((p.length == 4 && "1".equals(p[0])) || (p.length == 5 && "2".equals(p[0])) || (p.length == 7 && "3".equals(p[0]))) {
                    w.lastT = Long.parseLong(p[1]); w.miss = Integer.parseInt(p[2]); w.firstMissT = Long.parseLong(p[3]); if (p.length >= 5) w.lastWrist = Long.parseLong(p[4]);
                    if (p.length == 7) { w.lastMissT = Long.parseLong(p[5]); if (!p[6].isEmpty()) for (String x : p[6].split(";")) { String[] q = x.split(":"); if (q.length == 2) w.caps.put(Long.parseLong(q[0]), Long.parseLong(q[1])); } }
                    else if (w.miss > 0) w.lastMissT = w.lastT;      // an older state: its newest judged window was the run's newest miss
                } }
            catch (RuntimeException e) { return new Win(); }
            return w;
        }
    }
    /** FIX-A (M4): does an app span (strap s {from, to}: a timed capture incl. SLOT_TEST and a catch from t - 20, the raw capture, an ECG reading) overlap [a, b]? */
    static boolean busy(List<long[]> spans, long a, long b) { if (spans != null) for (long[] s : spans) if (s != null && s.length >= 2 && s[0] <= b && s[1] >= a) return true; return false; }
    /** FIX-A (SMOKE-1 F1b): the start (strap s) of an app capture / ECG reading at window t: the earliest of the app's busy spans over t - 20 .. t + 30 (marked from its send - 5), a
     *  remembered raw capture (capKnown, 0 = none), raw frames in t - 30 .. t + 50 and the first 50-a-second record (byte 10 bit 7 clear) in t - 10 .. t + 30; 0 = none. */
    static long capStart(java.util.TreeMap<Long, byte[]> byTs, long[] r20Ts, long t, List<long[]> busy, long capKnown) {
        long c = capKnown > 0L ? capKnown : Long.MAX_VALUE;
        if (busy != null) for (long[] s : busy) if (s != null && s.length >= 2 && s[0] <= t + WIN_S && s[1] >= t - BUSY_BEFORE_S) c = Math.min(c, s[0] + 5L);
        long r = firstR20(r20Ts, t - WIN_S, t + WIN_LATE_S); if (r > 0L) c = Math.min(c, r);
        for (long s = t - WIN_EARLY_S; s <= t + WIN_S && s < c; s++) { byte[] f = byTs.get(s); if (f != null && (f[10] & 0x80) == 0) { c = s; break; } }
        return c == Long.MAX_VALUE ? 0L : c;
    }
    static long firstR20(long[] r20Ts, long a, long b) {
        if (r20Ts == null) return 0L;
        int i = Arrays.binarySearch(r20Ts, a); if (i < 0) i = -i - 1;
        return i < r20Ts.length && r20Ts[i] <= b ? r20Ts[i] : 0L;
    }
    /** One window at strap second t: 1 = the strap ran it (its window words, see WORDS_MIN), 0 = missed (no words; the records cover 90 % or more of t .. t + 30 and every record from
     *  t - 10 to t + 50 is in state 2), -1 = not judged. byTs: R18 by strap second; r20Ts: sorted. */
    static int windowVerdict(java.util.TreeMap<Long, byte[]> byTs, long[] r20Ts, long t) { return windowVerdict(byTs, r20Ts, t, null, 0L); }
    static int windowVerdict(java.util.TreeMap<Long, byte[]> byTs, long[] r20Ts, long t, List<long[]> busy) { return windowVerdict(byTs, r20Ts, t, busy, 0L); }
    /** FIX-A (SMOKE-1 F1): also not judged when an app capture / ECG reading (busy spans, raw frames, a remembered capture, 50-a-second records) began before t + 3: the strap may skip
     *  the window by design. A capture from t + 3 on (a catch at t + 4) does not excuse a window with no words before it (19 Dec 04:16:44: no words, the catch 4 s later). */
    static int windowVerdict(java.util.TreeMap<Long, byte[]> byTs, long[] r20Ts, long t, List<long[]> busy, long capKnown) {
        long c = capStart(byTs, r20Ts, t, busy, capKnown);
        int words = 0, pre = 0, cover = 0;
        for (long s = t - WIN_EARLY_S; s <= t + WIN_HEALTHY_S + WIN_S; s++) { byte[] r = byTs.get(s); if (r != null && R18Codec.spo2Window(r)) { words++; if (c > 0L && s < c) pre++; } }
        if (words >= WORDS_MIN || (c > 0L && pre >= WORDS_BEFORE_CAP)) return 1;
        if (c > 0L && c < t + CAP_LATE_S) return -1;      // the app's capture / an ECG reading / a raw stream began before the window was due: not a miss
        for (long s = t - WIN_EARLY_S; s <= t + WIN_LATE_S; s++) {
            byte[] r = byTs.get(s);
            if (r == null) continue;
            if (((r[81] & 0xFF) >> 4 & 3) != 2) return -1;      // the strap left SLEEP: the window resets, not a miss
            if (s >= t && s <= t + WIN_S) cover++;
        }
        return cover * 100 >= WIN_COVER_PCT * (WIN_S + 1) ? 0 : -1;
    }
    /** The predicted windows (Spo2Catch plan slots of the current SLEEP run) after w.lastT whose whole span is in this pull's records: two missed in a row raise the flag (why=windows);
     *  a window the strap ran clears the run and, while flagged, the flag (ok_again). Updates st and w; lines in o (AFE_WATCH). */
    static void windowStep(State st, Win w, long[] slots, List<byte[]> frames, long nowMs, Out o) { windowStep(st, w, slots, frames, nowMs, o, null); }
    /** FIX-A (M4): with the app's busy spans (strap s). FIX-A (SMOKE-1 F1b): a window's verdict is final (judged or not, w.lastT moves on: window_skipped); raw frames near a window
     *  not yet judged are remembered in w.caps until it is. F1c: a miss continues the run only after a miss in the previous slot (or the one before it) of the same plan. */
    static void windowStep(State st, Win w, long[] slots, List<byte[]> frames, long nowMs, Out o, List<long[]> busy) {
        if (slots == null || slots.length == 0) return;
        if (w.lastT < st.ignoreBefore) { w.miss = 0; w.firstMissT = 0L; w.lastMissT = 0L; }      // after Restart strap the run starts again
        java.util.TreeMap<Long, byte[]> byTs = new java.util.TreeMap<Long, byte[]>(); List<Long> r20 = new ArrayList<Long>(); long newest = 0L;
        if (frames != null) for (byte[] f : frames) {
            if (isR18(f)) { long ts = u32(f, 15); if (!byTs.containsKey(ts)) byTs.put(ts, f); newest = Math.max(newest, ts); }
            else if (f != null && f.length == 2140 && (f[8] & 0xFF) == 47 && (f[9] & 0xFF) == 20) r20.add(u32(f, 15));
        }
        long[] r20Ts = new long[r20.size()]; for (int i = 0; i < r20Ts.length; i++) r20Ts[i] = r20.get(i); Arrays.sort(r20Ts);
        for (long t : slots) {      // FIX-A (SMOKE-1 F1b): remember a raw capture near a window not yet judged
            if (t <= w.lastT) continue;
            long r = firstR20(r20Ts, t - WIN_S, t + WIN_LATE_S);
            if (r > 0L) { Long k = w.caps.get(t); if (k == null || r < k) w.caps.put(t, r); }
        }
        for (long t : slots) {
            if (t <= w.lastT || t + WIN_HEALTHY_S + WIN_S > newest || t < st.ignoreBefore) continue;      // FIX-A (M4): pending until the records reach t + 630
            Long ck = w.caps.get(t);
            int v = windowVerdict(byTs, r20Ts, t, busy, ck == null ? 0L : ck);
            long prevT = w.lastT; w.lastT = t;
            if (v < 0) { o.lines.add(TOKEN + " window_skipped t=" + t + " (" + clock(t) + ") (a capture, an ECG reading, a state change or records missing at the window: not judged)"); continue; }
            if (w.miss > 0 && prevT > 0L && t - prevT > WIN_GAP_MAX_S) { w.miss = 0; w.firstMissT = 0L; }      // FIX-A (REVIEW-CODE BUG-2): a miss run never chains across nights
            if (v == 1) {
                if (st.flagged && t > st.flagTs) clear(st, o, t, "an SpO2 window ran");      // FIX-A (BUG-2): a window before the onset does not clear a flag
                w.miss = 0; w.firstMissT = 0L; w.lastMissT = 0L;
            } else {
                if (w.miss > 0 && !nextSlot(slots, w.lastMissT, t)) { w.miss = 0; w.firstMissT = 0L; }      // FIX-A (SMOKE-1 F1c): no run across SLEEP runs or past a judged window
                if (w.miss == 0) w.firstMissT = t;
                w.miss++; w.lastMissT = t;
                o.lines.add(TOKEN + " window_missed t=" + t + " (" + clock(t) + ") run=" + w.miss + " (predicted SpO2 window in SLEEP, no window words)");
                if (!st.flagged && w.miss >= WIN_FLAG) {
                    raise(st, o, "windows", w.firstMissT, nowMs);
                    o.lines.add(TOKEN + " not_applying why=windows missed=" + w.miss + " first=" + w.firstMissT + " (" + clock(w.firstMissT) + ") last=" + t + " (" + clock(t) + ") (the strap ran no SpO2 window at "
                        + w.miss + " predicted times in a row in SLEEP; Restart strap clears it)");
                }
            }
        }
        while (!w.caps.isEmpty() && (w.caps.firstKey() <= w.lastT || w.caps.size() > CAPS_MAX)) w.caps.pollFirstEntry();
    }
    /** FIX-A (SMOKE-1 F1c): is prevMissT a slot of this plan (within 5 s) with at most one slot between it and t? Pure. */
    static boolean nextSlot(long[] slots, long prevMissT, long t) {
        if (slots == null || prevMissT <= 0L || prevMissT >= t) return false;
        int between = 0; boolean found = false;
        for (long s : slots) {
            if (Math.abs(s - prevMissT) <= SLOT_MATCH_S) found = true;
            else if (s > prevMissT + SLOT_MATCH_S && s < t) between++;
        }
        return found && between <= 1;
    }
    // 0.147.0 R4 end
    // 0.147.0 AFEWIN begin
    /** 0.147.0 (AUDIT-BODY S2; FAULTRISK: a wrist event 9 / 10 is healthy when event 123 sub 4 comes within 5 s, all 25 unhealthy ones were inside fault episodes or ECG readings): the wrist path,
     *  for an episode in which no setting changes and no window is due (19 Dec ep3: its only marker was a wrist-off with no sub 4). */
    static final int WRIST_MATCH_S = 5;
    /** The strap-second spans of the strap's own sessions from events {ts, id}: 113 -> 114 (ECG session) and 115 -> 116 (data source on / off: ECG, raw or motion), 5 s either side; an
     *  open one runs to openTo. Pure. */
    static List<long[]> sessions(List<long[]> ev, long openTo) {
        List<long[]> out = new ArrayList<long[]>(); if (ev == null) return out;
        List<long[]> s = new ArrayList<long[]>(ev); java.util.Collections.sort(s, new java.util.Comparator<long[]>() { @Override public int compare(long[] a, long[] b) { return Long.compare(a[0], b[0]); } });
        long ecg = -1L, src = -1L;
        for (long[] e : s) {
            if (e[1] == 113 && ecg < 0) ecg = e[0]; else if (e[1] == 114 && ecg >= 0) { out.add(new long[] { ecg - 5L, e[0] + 5L }); ecg = -1L; }
            else if (e[1] == 115 && src < 0) src = e[0]; else if (e[1] == 116 && src >= 0) { out.add(new long[] { src - 5L, e[0] + 5L }); src = -1L; }
        }
        if (ecg >= 0) out.add(new long[] { ecg - 5L, openTo }); if (src >= 0) out.add(new long[] { src - 5L, openTo });
        return out;
    }
    /** One pull's wrist events (strap s, any order): each after w.lastWrist, from the judged time on (Restart strap re-arms: before st.ignoreBefore not judged) and older than the pull's last
     *  HOLD_S s (its sub 4 may come with the next pull): healthy (a sub 4 within 5 s) clears a flag (ok_again); unhealthy outside every session raises it (why=wrist); inside a session
     *  (ECG reading, raw or motion stream, an app capture) not judged. Updates st and w; lines in o. */
    static void wristStep(State st, Win w, List<Long> wristTs, List<Long> sub4Ts, List<long[]> sessions, long newestTs, long nowMs, long judgeFromTs, Out o) {
        wristStep(st, w, wristTs, sub4Ts, sessions, null, newestTs, nowMs, judgeFromTs, o);
    }
    /** FINAL (SMOKE-2 optional guard): a wrist event is judged only when the strap kept recording after it: this pull's records (recTs, the R18 strap seconds, any order) reach
     *  ts + WRIST_AFTER_S and hold a second in [ts + WRIST_AFTER_S - WRIST_AFTER_TOL_S, ts + WRIST_AFTER_S + WRIST_AFTER_TOL_S]. A wrist-off at the last second a strap recorded (held:
     *  23 Nov, the last R18 second of strap B and of strap C) is then never judged, even when the strap records again hours later (it would have raised a 15-h false flag on a strap that
     *  kept recording). recTs null = no record list: the HOLD_S rule alone (as before). */
    static final int WRIST_AFTER_S = 30, WRIST_AFTER_TOL_S = 5;
    static boolean keptRecording(long[] recSorted, long ts) {
        if (recSorted == null) return true;
        int i = Arrays.binarySearch(recSorted, ts + WRIST_AFTER_S - WRIST_AFTER_TOL_S); if (i < 0) i = -i - 1;
        return i < recSorted.length && recSorted[i] <= ts + WRIST_AFTER_S + WRIST_AFTER_TOL_S;
    }
    /** FINAL: the R18 strap seconds of a pull's frames, sorted (for wristStep's guard). */
    static long[] recSeconds(List<byte[]> frames) {
        java.util.TreeSet<Long> t = new java.util.TreeSet<Long>(); if (frames != null) for (byte[] f : frames) if (isR18(f)) t.add(u32(f, 15));
        long[] o = new long[t.size()]; int k = 0; for (long v : t) o[k++] = v; return o;
    }
    static void wristStep(State st, Win w, List<Long> wristTs, List<Long> sub4Ts, List<long[]> sessions, long[] recTs, long newestTs, long nowMs, long judgeFromTs, Out o) {
        if (wristTs == null || wristTs.isEmpty()) return;
        long[] rs = recTs == null ? null : recTs.clone(); if (rs != null) Arrays.sort(rs);
        long[] s4 = new long[sub4Ts == null ? 0 : sub4Ts.size()]; for (int i = 0; i < s4.length; i++) s4[i] = sub4Ts.get(i); Arrays.sort(s4);
        List<Long> ws = new ArrayList<Long>(wristTs); java.util.Collections.sort(ws);
        long from = Math.max(st.ignoreBefore, judgeFromTs);
        for (long ts : ws) {
            if (ts <= w.lastWrist) continue;
            if (ts > newestTs - HOLD_S) break;      // wait for the next pull
            if (rs != null && ts > newestTs - WRIST_AFTER_S) break;      // FINAL (SMOKE-2): wait until 30 s of records may follow it
            w.lastWrist = ts;
            if (!keptRecording(rs, ts)) { o.lines.add(TOKEN + " wrist_not_judged ts=" + ts + " (" + clock(ts) + ") (no record about " + WRIST_AFTER_S + " s after it: the strap stopped recording there)"); continue; }      // FINAL (SMOKE-2): never judged
            if (ts < from || busy(sessions, ts - WRIST_MATCH_S, ts + WRIST_MATCH_S)) continue;
            int i = Arrays.binarySearch(s4, ts - WRIST_MATCH_S); if (i < 0) i = -i - 1;
            boolean ok = i < s4.length && s4[i] <= ts + WRIST_MATCH_S;
            if (ok) { if (st.flagged && ts > st.flagTs) clear(st, o, ts, "a wrist event with its event 123 sub 4"); continue; }
            if (!st.flagged) {
                raise(st, o, "wrist", ts, nowMs);
                o.lines.add(TOKEN + " not_applying why=wrist ts=" + ts + " (" + clock(ts) + ") (a wrist on / off event with no event 123 sub 4 within " + WRIST_MATCH_S + " s, outside an ECG reading or a raw stream; Restart strap clears it)");
            }
        }
    }
    /** 0.147.0 (REVIEW-CODE RISK-6): a flag that cleared (no Restart) within 2 x 1,200 s + 300 s of its onset was short or false: the readings afe_watch tagged from its onset get their
     *  afe_health back (a newer note 'OK source=afe_watch_cleared ...'; the newest note wins in Baseline / Trends).
     *  FINAL (REVIEW-CODE-2 BUG-1): 2,700 s (= WIN_GAP_MAX_S) and 'at most': a window flag's onset is its FIRST missed slot T and the earliest clear is the next slot that ran, T + 2 x 1,200 s
     *  plus pause seconds (Spo2Catch slots are 1,200 records apart), so the old '< 2,400' never fired for the case RISK-6 was written for; a sub-4 / wrist flag cleared within 45 min too. */
    static final long SHORT_FLAG_S = 2L * Spo2Catch.PERIOD + 300L;
    static boolean shortFlag(long flagTs, long clearedTs) { return flagTs > 0L && clearedTs > 0L && clearedTs - flagTs <= SHORT_FLAG_S; }
    static final String UNTAG_PREFIX = "OK source=afe_watch_cleared";
    /** The readings (start s) from flagTs to untilSec whose newest afe_health note is afe_watch's own AFE_NOT_APPLYING (a reading the console check flagged keeps its note). */
    static List<Long> toUntag(java.util.Map<Long, java.util.Map<String, String>> notes, long flagTs, long untilSec) {
        List<Long> out = new ArrayList<Long>();
        if (notes == null || flagTs <= 0L) return out;
        for (java.util.Map.Entry<Long, java.util.Map<String, String>> e : new java.util.TreeMap<Long, java.util.Map<String, String>>(notes).entrySet()) {
            long ts = e.getKey(); if (ts < flagTs || ts > untilSec) continue;
            String a = e.getValue() == null ? null : e.getValue().get("afe_health");
            if (a != null && a.startsWith(NOTE_PREFIX + " source=afe_watch")) out.add(ts);
        }
        return out;
    }
    /** 0.147.0 (AUDIT-STABLE S5): no SpO2 catch or report capture while the watch is flagged (19 Dec fault night: 11 catches force-stopped, 2 captures holding pulls 120 s each). Pure. */
    static boolean blocksCatch(State st) { return st != null && st.flagged; }
    // 0.147.0 AFEWIN end
    // 0.147.0 N6 begin
    /** 0.147.0 N6: the start of every afe_health note that keeps a reading out of Baseline (Reading.afeFault) and Trends (EcgPoint.good). */
    static final String NOTE_PREFIX = "AFE_NOT_APPLYING";
    /** 0.147.0 N6: the afe_health reading note for a reading that started at readingStartSec (strap / unix seconds) while the watch is flagged: from the flag's onset (flagTs) on, unless
     *  Restart strap was sent after the flag was raised (restartMs > flagMs; the next pull re-arms the watch). null otherwise. No commas (a reading-note value). */
    static String readingNote(State st, long restartMs, long readingStartSec) {
        if (st == null || !st.flagged || st.flagTs <= 0L || readingStartSec < st.flagTs) return null;
        if (restartMs > 0L && restartMs > st.flagMs) return null;
        return NOTE_PREFIX + " source=afe_watch since=" + st.flagTs + " (" + clock(st.flagTs) + ")";
    }
    /** 0.147.0 N6: when a flag starts, the readings (start seconds = the keys of the notes file) from its onset to nowSec that have no AFE_NOT_APPLYING note yet, oldest first. */
    static List<Long> toTag(java.util.Map<Long, java.util.Map<String, String>> notes, long flagTs, long nowSec) {
        List<Long> out = new ArrayList<Long>();
        if (notes == null || flagTs <= 0L) return out;
        for (java.util.Map.Entry<Long, java.util.Map<String, String>> e : new java.util.TreeMap<Long, java.util.Map<String, String>>(notes).entrySet()) {
            long ts = e.getKey(); if (ts < flagTs || ts > nowSec) continue;
            String a = e.getValue() == null ? null : e.getValue().get("afe_health");
            if (a == null || !a.startsWith(NOTE_PREFIX)) out.add(ts);
        }
        return out;
    }
    // 0.147.0 N6 end
    /** The Home banner (AfeHealthPrefs): which strap, since when, what clears it. */
    static String banner(String copyLetter, long sinceTs) {
        String s = copyLetter == null || copyLetter.isEmpty() ? "" : " " + copyLetter;
        return "Strap" + s + " sensor chip: not taking its settings since " + clock(sinceTs) + " (no SpO2 windows while it lasts). Restart strap clears it: You > Research and tests > Restart strap.";
    }
}
