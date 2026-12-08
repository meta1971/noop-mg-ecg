package com.noop.mgecg;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

// FILE VERSION 0.123.0 (7 Dec 2026, LEADUX): NEW. The live contact check of the Lead runs page and its spoken cues. Pure Java (tested off the phone).
//  Msg      the small LEAD_LIVE message (LeadLink.ACTION_LIVE): a copy whose strap records in a lead run tells the home copy once a second what the live ECG it already reads shows: frames arriving, lead-on
//           (Live500.everOn and no lead-off run), seconds of lead-off, clean beats, seconds recorded with contact, its version. parse() refuses anything malformed. A copy older than MIN_VER does not send it:
//           its row says "version too old" (and still shows what its 2 s LEAD_STATUS says).
//  Row      one row per strap: waiting / starting / contact ✓ / poor / done / did not start / version too old / not installed (step(): the state machine, no Android).
//  posture  the posture row of a strap: its verdict of seconds 16 to 26 of the run (PostureCheck; this copy's own, the others' over LEAD_LIVE).
//  Voice    the spoken cues: the countdown into the shared start ("ten seconds", "three", "two", "one", "starting"; nothing more once the start is cancelled), "contact on B", "contact lost on B",
//           "one minute" (every strap of the run has a minute with contact), "done, keep still" (a strap has its 2 minutes while another still records), "run complete" (every strap has stopped).
// The strap is never asked for anything: live contact exists only while a strap records (its ECG frames carry the lead-on bit), so before the shared start the rows say waiting.
final class LeadLive {
    private LeadLive() { }

    /** The first version that sends LEAD_LIVE. */
    static final String MIN_VER = "0.123.0";
    static final long FRESH_MS = 3000L, START_GRACE_MS = 8000L;
    static final int WAITING = 0, STARTING = 1, CONTACT = 2, POOR = 3, DONE = 4, DROPPED = 5, OLD = 6, OFF = 7;

    // ------------------------------------------------------------------ the message
    static final class Msg { String letter = "", run = "", ver = ""; long triAt, tMs, rxMs; boolean live, leadOn; int openS, beats, contactS = -1; double[] g; int pState = PostureCheck.PENDING; double pTilt = Double.NaN, pRef = Double.NaN; double[] pG; }

    /** The posture verdict a message carries (p_state -1 = pending; out of range = pending; the 10-s mean kept only when sane). */
    static void posture(Msg m, int state, double tilt, double ref, double gx, double gy, double gz) {
        if (m == null) return;
        m.pState = state >= PostureCheck.OK && state <= PostureCheck.SAME_ANKLE ? state : PostureCheck.PENDING;
        m.pTilt = tilt >= 0 && tilt <= 180 ? tilt : Double.NaN; m.pRef = ref >= 0 && ref <= 180 ? ref : Double.NaN;
        double[] g = { gx, gy, gz }; double n = Math.sqrt(gx * gx + gy * gy + gz * gz);
        m.pG = n >= 0.3 && n <= 2.0 ? g : null;
    }

    /** A received LEAD_LIVE, checked: null when the letter is not A / B / C or is this copy's own, no shared start, an unknown run, a flag not 0 / 1, a count out of range or a strange version text. */
    static Msg parse(String self, String letter, String run, long triAt, int live, int leadOn, int openS, int beats, int contactS, String ver, long tMs, long now) { return parse(self, letter, run, triAt, live, leadOn, openS, beats, contactS, ver, tMs, now, Double.NaN, Double.NaN, Double.NaN); }

    /** The same with the strap's gravity vector (g; NaN = none sent): kept only when every part is finite, at most 4 g, and its length 0.3 to 2 g (else the message is kept without it). */
    static Msg parse(String self, String letter, String run, long triAt, int live, int leadOn, int openS, int beats, int contactS, String ver, long tMs, long now, double gx, double gy, double gz) {
        if (letter == null || letter.length() != 1 || "ABC".indexOf(letter) < 0 || letter.equals(self)) return null;
        if (triAt <= 0L || run == null || !TriGo.isRun(run)) return null;
        if ((live != 0 && live != 1) || (leadOn != 0 && leadOn != 1)) return null;
        if (openS < 0 || openS > 3600 || beats < 0 || beats > 100000 || contactS < -1 || contactS > 3600) return null;
        if (ver == null || ver.length() > 40 || !ver.matches("[0-9A-Za-z._-]*")) return null;
        Msg m = new Msg(); m.letter = letter; m.run = run; m.triAt = triAt; m.live = live == 1; m.leadOn = leadOn == 1 && live == 1; m.openS = openS; m.beats = beats; m.contactS = contactS; m.ver = ver; m.tMs = tMs; m.rxMs = now;
        double[] g = { gx, gy, gz }; double n = Math.sqrt(gx * gx + gy * gy + gz * gz); boolean fin = true; for (double v : g) if (Double.isNaN(v) || Double.isInfinite(v) || Math.abs(v) > 4.0) fin = false;
        if (fin && n >= 0.3 && n <= 2.0) m.g = g;
        return m;
    }

    /** 1 when ver is min or newer, 0 when older, -1 when not known (null, empty or not a version). "0.123.0-pro-B" reads as 0.123.0. */
    static int atLeast(String ver, String min) {
        int[] a = nums(ver), b = nums(min);
        if (a == null || b == null) return -1;
        for (int i = 0; i < 3; i++) if (a[i] != b[i]) return a[i] > b[i] ? 1 : 0;
        return 1;
    }
    private static int[] nums(String v) {
        if (v == null) return null;
        String s = FollowerCard.shortVer(v);
        String[] p = s.split("\\.");
        if (p.length < 2) return null;
        int[] out = new int[3];
        try { for (int i = 0; i < 3 && i < p.length; i++) out[i] = Integer.parseInt(p[i]); } catch (NumberFormatException e) { return null; }
        return out;
    }

    // ------------------------------------------------------------------ before a run: each copy's state (connected, version, battery)
    /** { word, detail, "1" when ready else "0" } of one copy. self = this copy. pong = FollowerCard.lineState of its last answer (0 answered, 1 asking, 2 not answering; ignored for self).
     *  link = LinkState code, batt / battAgeS = the newest strap battery level and its age (-1 = not known; older than 3 hours is not shown), busy = FollowerLink's busy word. Pure. */
    static String[] ready(String letter, boolean self, boolean installed, String ver, String link, int batt, long battAgeS, int pong, String busy) {
        String app = TriGo.appName(letter);
        if (!installed) return new String[] { "Not installed", app + " is not on this phone", "0" };
        String v = FollowerCard.shortVer(ver), bt = batt >= 0 && battAgeS >= 0L && battAgeS < 3L * 3600L ? batt + " %" : "";
        String det = v + (bt.isEmpty() ? "" : (v.isEmpty() ? "" : " · ") + bt);
        boolean old = !self && atLeast(ver, MIN_VER) == 0;
        if (old) det = v + " · update for the live check";
        if (!self && pong == 2) return new String[] { "Not answering", "open " + app + " once", "0" };
        if (!self && pong == 1) return new String[] { "Asking…", det, "0" };
        if ("reading".equals(busy)) return new String[] { "In a reading", det, "0" };
        if ("lead_run".equals(busy)) return new String[] { "In a run", det, "0" };
        boolean up = FollowerCard.linkUp(link);
        if (self) return new String[] { up ? "Linked" : "Not linked", up ? det : FollowerCard.linkWord(link), up ? "1" : "0" };
        if (up) return new String[] { "Ready ✓", det, old ? "0" : "1" };
        String w = FollowerCard.linkWord(link);
        return new String[] { w.isEmpty() ? "Not linked" : Character.toUpperCase(w.charAt(0)) + w.substring(1), det, "0" };
    }

    // ------------------------------------------------------------------ one row per strap
    /** What the page knows of one strap at one moment. */
    static final class In {
        boolean installed = true;
        String ver = "";              // the installed version ("" = not known)
        boolean self;                 // this copy's own strap: the own* values below, read from Live500
        boolean ownRec, ownLive, ownLeadOn; int ownOpenS, ownBeats, ownContactS = -1; PostureCheck.Verdict ownP;      // ownP: this strap's posture verdict (LeadRun), null = not made yet
        Msg live;                     // the newest LEAD_LIVE of this shared start (null = none)
        LeadText.Peer status;         // the newest LEAD_STATUS of this shared start (null = none)
        int statusContactS = -1;      // LeadLink.contactS
        boolean ownDone;              // this copy's own part has stopped (its reading ended)
    }

    /** The row's state, its words, and what it has seen (for the cues). */
    static final class Row {
        int state = WAITING; String text = ""; boolean everContact; int contactS = -1, beats = -1;
        Row copy() { Row r = new Row(); r.state = state; r.text = text; r.everContact = everContact; r.contactS = contactS; r.beats = beats; return r; }
    }

    /** "contact ✓", "poor", ... the short word of a state (the page colours it). */
    static String word(int state) {
        switch (state) {
            case CONTACT: return "contact ✓";
            case POOR: return "poor";
            case DONE: return "done ✓";
            case DROPPED: return "did not start";
            case OLD: return "version too old";
            case OFF: return "not installed";
            case STARTING: return "starting…";
            default: return "waiting";
        }
    }

    /** The row's words without its leading state word (the page shows the word big, then this): "contact ✓ · 14 beats" -> "14 beats". */
    static String detail(Row r) {
        if (r == null) return "";
        String w = word(r.state), t = r.text == null ? "" : r.text;
        if (t.equals(w)) return "";
        if (t.startsWith(w + " · ")) return t.substring(w.length() + 3);
        if (r.state == POOR && t.startsWith("poor · ")) return t.substring(7);
        return t;
    }

    /** The next row of a strap. triAt = the shared start (0 = none armed yet), role = the strap's role in the run, targetS = the run length with contact. Pure. */
    static Row step(Row prev, In in, String letter, String role, long now, long triAt, int targetS) {
        Row r = prev == null ? new Row() : prev.copy();
        if (!in.installed) { r.state = OFF; r.text = TriGo.appName(letter) + " is not installed"; return r; }
        boolean old = !in.self && atLeast(in.ver, MIN_VER) == 0;
        if (triAt <= 0L || now < triAt) { r.state = old ? OLD : WAITING; r.text = old ? "version too old (" + FollowerCard.shortVer(in.ver) + "): update it for the live check" : "waiting for the start"; return r; }
        long el = now - triAt;
        LeadText.Peer st = in.status;
        if (in.self) {
            if (in.ownDone) { r.state = DONE; r.text = "done ✓" + contactPart(r.contactS, targetS); return r; }
            if (!in.ownRec) { r.state = el < START_GRACE_MS ? STARTING : POOR; r.text = el < START_GRACE_MS ? "starting…" : "not recording"; return r; }
            r.contactS = Math.max(r.contactS, in.ownContactS); r.beats = in.ownBeats;
            return live(r, in.ownLive, in.ownLeadOn, in.ownOpenS, in.ownBeats, letter, role, el, targetS);
        }
        if (st != null && "done".equals(st.state)) { r.state = DONE; if (in.statusContactS >= 0) r.contactS = Math.max(r.contactS, in.statusContactS); r.text = "done ✓" + (st.packet == 0 ? ", no packet from it" : contactPart(r.contactS, targetS)); return r; }
        if (st != null && "dropped".equals(st.state)) { r.state = DROPPED; r.text = "did not start: open " + TriGo.appName(letter); return r; }
        Msg m = in.live;
        if (m != null && now - m.rxMs <= FRESH_MS) {
            if (m.contactS >= 0) r.contactS = Math.max(r.contactS, m.contactS);
            r.beats = m.beats;
            return live(r, m.live, m.leadOn, m.openS, m.beats, letter, role, el, targetS);
        }
        if (old) {      // an older copy: no live message, its 2 s status only
            r.state = OLD;
            String s = "version too old (" + FollowerCard.shortVer(in.ver) + ") for the live check";
            if (st != null && now - st.rxMs <= LeadText.STALE_MS) s += st.contact == 1 ? " · status: contact, " + st.clean + " beats" : " · status: no contact";
            r.text = s; return r;
        }
        if (m != null) { r.state = POOR; r.text = "no news for " + Math.max(0L, (now - m.rxMs) / 1000L) + " s"; return r; }
        if (el < START_GRACE_MS) { r.state = STARTING; r.text = "starting…"; return r; }
        if (st != null && now - st.rxMs <= LeadText.STALE_MS) {      // a new copy whose live message is missing: its status still says how it is doing
            if (st.contact == 1) { r.state = CONTACT; r.everContact = true; r.text = "contact ✓ · " + st.clean + " beats" + contactPart(in.statusContactS, targetS); }
            else { r.state = POOR; r.text = "poor · " + LeadText.touchOn(role, letter); }
            return r;
        }
        r.state = POOR; r.text = "no news for " + Math.max(0L, el / 1000L) + " s";
        return r;
    }

    private static Row live(Row r, boolean live, boolean leadOn, int openS, int beats, String letter, String role, long el, int targetS) {
        if (!live) { r.state = el < START_GRACE_MS ? STARTING : POOR; r.text = el < START_GRACE_MS ? "starting…" : "no live ECG from " + letter + " (strap connected?)"; return r; }
        if (leadOn && openS == 0) { r.state = CONTACT; r.everContact = true; r.text = "contact ✓ · " + beats + " beats" + contactPart(r.contactS, targetS); return r; }
        if (openS >= 2 || (!r.everContact && el >= 3000L)) { r.state = POOR; r.text = "poor · " + (r.everContact ? LeadText.backOn(role, letter) : LeadText.touchOn(role, letter)); return r; }
        return r;      // one second off: keep the last state (no flicker)
    }

    private static String contactPart(int contactS, int targetS) { return contactS < 0 ? "" : " · " + LeadCue.peerContact(contactS, targetS); }

    // ------------------------------------------------------------------ the posture row (PostureCheck, seconds 16 to 26 of the run)
    /** The posture row of a strap: null = hidden (not a strap of the run). Else { word, detail, colour state } with colour state 0 good, 1 waiting, 2 soft, 3 failed. el = ms since the shared start
     *  (negative or 0 = not started); state = its verdict (PostureCheck, PENDING while not made); old = a copy older than MIN_VER (it sends no verdict). Pure. */
    static String[] postureRow(String run, String letter, long el, int state, double tilt, double ref, boolean old) {
        String site = PostureCheck.siteOf(run, letter);
        if (site.isEmpty()) return null;
        if (state == PostureCheck.PENDING) {
            if (old && el > PostureCheck.LATE_MS) return new String[] { "posture", "not checked: " + TriGo.appName(letter) + " is older than " + MIN_VER, "1" };
            if (el <= 0L) return new String[] { "posture", "checked at seconds 16 to 26 of the run: keep still then", "1" };
            if (el < PostureCheck.FROM_MS) return new String[] { "posture", "checked in " + Math.max(1L, (PostureCheck.FROM_MS - el + 999L) / 1000L) + " s: keep still", "1" };
            return new String[] { "checking…", "seconds 16 to 26: keep still", "1" };
        }
        String msg = PostureCheck.msgFor(letter, site, state, tilt, ref);
        if (state == PostureCheck.OK) return new String[] { "posture ✓", msg, "0" };
        if (state == PostureCheck.NO_DATA) return new String[] { "posture", "not checked: no motion data from " + letter, "1" };
        return new String[] { "posture", msg, PostureCheck.hard(state) ? "3" : "2" };
    }

    /** The posture of a strap from what the page knows: { state, tilt, ref } (this copy's own verdict, or the newest LEAD_LIVE of the run). */
    static double[] postureOf(In in) {
        if (in == null) return new double[] { PostureCheck.PENDING, Double.NaN, Double.NaN };
        if (in.self) return in.ownP == null ? new double[] { PostureCheck.PENDING, Double.NaN, Double.NaN } : new double[] { in.ownP.state, in.ownP.tilt, in.ownP.refDeg };
        return in.live == null ? new double[] { PostureCheck.PENDING, Double.NaN, Double.NaN } : new double[] { in.live.pState, in.live.pTilt, in.live.pRef };
    }

    // ------------------------------------------------------------------ the spoken cues
    /** One run's cues; each is said once. Pure: tick() returns what to say now. */
    static final class Voice {
        final Set<String> said = new HashSet<>();
        final java.util.Map<String, Integer> last = new java.util.HashMap<>();
        boolean cancelled;

        /** Before and at the shared start: armed = the start is still armed (false once cancelled). */
        List<String> countdown(long now, long triAt, boolean armed) {
            List<String> out = new ArrayList<>();
            if (triAt <= 0L || cancelled) return out;
            if (!armed && now < triAt) { cancelled = true; String s = once("cancel", "start cancelled"); if (s != null) out.add(s); return out; }
            long left = triAt - now;
            if (left > 0L) {
                long s = (left + 999L) / 1000L;
                if (s <= 10L && s > 3L) add(out, "ten", "ten seconds");
                else if (s == 3L) add(out, "3", "three");
                else if (s == 2L) add(out, "2", "two");
                else if (s == 1L) add(out, "1", "one");
            } else if (left > -3000L) add(out, "go", "starting");
            else said.add("go");
            return out;
        }

        /** While the run records: letters = the run's straps, states / contactS = their rows. */
        List<String> run(String letters, int[] states, int[] contactS) {
            List<String> out = new ArrayList<>();
            if (cancelled || letters == null) return out;
            int n = letters.length(), done = 0, ended = 0, recording = 0, minC = Integer.MAX_VALUE, counted = 0;
            for (int i = 0; i < n; i++) {
                String l = String.valueOf(letters.charAt(i)); int st = states[i];
                Integer was = last.get(l); last.put(l, st);
                if (st == CONTACT && (was == null || was != CONTACT)) out.add(said.contains("c" + l) ? "contact back on " + l : "contact on " + l);
                if (st == CONTACT) said.add("c" + l);
                if (st == POOR && was != null && was == CONTACT) out.add("contact lost on " + l);
                if (st == DONE) done++;
                if (st == DONE || st == DROPPED || st == OFF) ended++; else recording++;
                if (st != DROPPED && st != OFF) { counted++; int c = st == DONE ? Math.max(60, contactS[i]) : contactS[i]; minC = Math.min(minC, c < 0 ? -1 : c); }
            }
            if (counted > 0 && minC >= 60 && recording > 0) add(out, "min", "one minute");
            if (done > 0 && recording > 0) add(out, "still", "done, keep still");
            if (n > 0 && ended == n && done > 0) add(out, "end", "run complete");
            return out;
        }

        /** The posture cues: states[i] = the verdict of letters[i] (PostureCheck, PENDING while not made, -2 = no check for that strap), hints[i] its words. A failed strap is said once
         *  (its hint); "posture good" once when every checked strap passed. */
        List<String> posture(String letters, int[] states, String[] hints) {
            List<String> out = new ArrayList<>();
            if (cancelled || letters == null) return out;
            boolean all = true, any = false;
            for (int i = 0; i < letters.length(); i++) {
                String l = String.valueOf(letters.charAt(i)); int s = states[i];
                if (s == -2) continue;
                if (s == PostureCheck.PENDING) { all = false; continue; }
                any = true;
                if (PostureCheck.hard(s) && s != PostureCheck.NO_DATA) { all = false; if (said.add("p" + l)) out.add(hints[i]); }
                else if (s == PostureCheck.NO_DATA) all = false;
            }
            if (all && any) add(out, "pgood", "posture good");
            return out;
        }

        private String once(String k, String s) { return said.add(k) ? s : null; }
        private void add(List<String> out, String k, String s) { if (said.add(k)) out.add(s); }
    }
}
