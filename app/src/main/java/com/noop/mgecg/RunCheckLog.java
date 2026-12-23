package com.noop.mgecg;

// FILE VERSION 0.151.0 (23 Dec 2026): (RUNCHECK) the Android part of RunCheck: copy A keeps one record per lead run it starts (its own preferences 'lead_runlog', the newest 60) from what the run already
//   shows: its own posture verdict, the other copies' in LEAD_LIVE, the H10's state. It also carries the tag of a run started from 'Runs to do' into that reading's notes (lead_protocol) and gives the
//   breath-hold cues. Reads only; no command, no change of a run's timing, checks or packet. NOT RUN ON A DEVICE.

import android.content.Context;

import java.io.File;
import java.util.List;

final class RunCheckLog {
    private RunCheckLog() { }

    static final String PREFS = "lead_runlog", K = "log"; static final long LATE_MS = 40000L;
    private static RunCheck.Rec cur, prev; private static boolean done; private static String letter = "", lineNow = "", breathNow = ""; private static int lastS = -1;

    private static String text(Context c) { return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(K, ""); }
    static List<RunCheck.Rec> all(Context c) { try { return RunCheck.decodeAll(text(c)); } catch (Throwable e) { return RunCheck.decodeAll(""); } }

    /** The reading of a lead run has started here (LeadRun.begin, main thread). */
    static void begin(final NewLookActivity a, final File dir, final long startSec, String run, long triAt, String own, boolean isHome) {
        try {
            cur = null; prev = null; done = false; lineNow = ""; breathNow = ""; lastS = -1; letter = own;
            if (CopyB.B || CopyB.H || !isHome || triAt <= 0L) return;
            RunCheck.Rec r = new RunCheck.Rec(); r.run = run; r.triAt = triAt; r.step = LeadPage.procStepAt(triAt); r.tag = RunsToDo.tagOf(r.step);
            prev = RunCheck.before(all(a), triAt); cur = r;
            final String tag = r.tag; final boolean auto = LeadH10Auto.ours(triAt);
            if (!tag.isEmpty() || auto) new Thread(new Runnable() { @Override public void run() { try { if (!tag.isEmpty()) ReadingNotes.put(dir, startSec, "lead_protocol", tag.replace(',', ' ')); if (auto) ReadingNotes.put(dir, startSec, "lead_h10_auto", "1"); } catch (Throwable ignored) { } } }, "lead-protocol").start();
        } catch (Throwable ignored) { cur = null; }
    }

    /** Once a second while the run records (LeadRun.tick). el = ms since the shared start here. Returns the cue with the breath-hold line above it, else the cue as it is. */
    static String tick(NewLookActivity a, EcgPage page, long now, long el, String cue) {
        RunCheck.Rec r = cur; if (r == null) return cue;
        try {
            int s = (int) (el / 1000L);
            String say = RunsToDo.breathSay(r.step, lastS, s); lastS = s;
            breathNow = RunsToDo.breathLine(r.step, s);
            if (!say.isEmpty()) { LeadRun.buzz(a, 2); CellCue.beep(true); page.speak(say, true); }
            if (!done) gather(a, r, el);
        } catch (Throwable ignored) { }
        return breathNow.isEmpty() ? cue : breathNow + "\n" + cue;
    }

    private static void gather(NewLookActivity a, RunCheck.Rec r, long el) {
        boolean all = true; StringBuilder miss = new StringBuilder();
        for (String l : TriGo.LETTERS) {
            if (!TriGo.uses(r.run, l)) continue;
            double[] g = null; double tilt = Double.NaN; boolean verdict, heard = true;
            if (l.equals(letter)) { PostureCheck.Verdict v = LeadRun.postureVerdict(); verdict = v != null; if (v != null) { g = v.g; tilt = v.tilt; } }
            else { LeadLive.Msg m = LeadLink.live(l, r.triAt); LeadText.Peer p = LeadLink.peer(l, r.triAt); heard = m != null || p != null && ("recording".equals(p.state) || "contact_lost".equals(p.state) || "done".equals(p.state)); verdict = m != null && m.pState != PostureCheck.PENDING; if (verdict) { g = m.pG; tilt = m.pTilt; } }
            if (g != null) { r.g.put(l, g); r.tilt.put(l, tilt); }
            if (!verdict) all = false;
            if (!heard) miss.append(l);
        }
        if (!all && el < LATE_MS) return;
        done = true; r.missing = miss.toString(); r.h10 = H10Control.recording(a) ? 1 : LeadH10Auto.switchOn(a) || prev != null && prev.h10 == 1 ? 0 : -1;      // -1: no H10 was expected, nothing to say about it
        
        lineNow = RunCheck.line(prev, r) + (RunCheck.offer(prev, r) ? " You can repeat this run when it has ended." : "");
        a.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(K, RunCheck.add(text(a), r)).apply();
        LeadLink.log(a, "LEAD_RUNCHECK run=" + r.run + " tag=" + (r.tag.isEmpty() ? "none" : r.tag.replace(' ', '_')) + " missing=" + (r.missing.isEmpty() ? "none" : r.missing) + " h10=" + r.h10 + " line=\"" + lineNow + "\"");
        a.toast(lineNow);
    }

    /** The line under the contact line of the Lead runs page: before the start the run before it and the H10, during the run the breath cue, then the comparison. */
    static String pageLine(Context c, boolean armed, long triAt) {
        try {
            if (armed) { String b = RunCheck.beforeLine(prevFor(c, triAt), System.currentTimeMillis()), h = LeadH10Auto.line(c, System.currentTimeMillis()); return b.isEmpty() ? (h.isEmpty() ? "" : h + ".") : h.isEmpty() ? b : b + " " + h + "."; }
            if (cur == null || cur.triAt != triAt) return "";
            return breathNow.isEmpty() || !LeadRun.active() ? lineNow : breathNow;
        } catch (Throwable e) { return ""; }
    }
    private static long prevAt; private static RunCheck.Rec prevRec;
    private static RunCheck.Rec prevFor(Context c, long triAt) { if (prevAt != triAt) { prevRec = RunCheck.before(all(c), triAt); prevAt = triAt; } return prevRec; }

    /** Worker thread, the result card: strap C's true lead in run 3 of the ankle pair, then the packets of plain runs (his history and band). */
    static List<LeadPacket> history(Context c, List<LeadPacket> all) {
        if (c == null || CopyB.B) return all;
        List<RunCheck.Rec> l = all(c); if (all != null) for (LeadPacket p : all) { RunCheck.Rec r = p == null ? null : RunCheck.find(l, p.key()); if (r != null) RunsToDo.trueLead(p, r.step); }
        return RunCheck.plain(all, l);
    }

    /** { line, "1" = offer a repeat } of a stored run for its result card; null when no record of it is kept. */
    static String[] ofKey(Context c, String key) {
        List<RunCheck.Rec> l = all(c); RunCheck.Rec r = RunCheck.find(l, key); if (r == null) return null;
        RunCheck.Rec p = RunCheck.before(l, r.triAt);
        return new String[] { (r.tag.isEmpty() ? "" : "This was the " + r.tag + " run. ") + RunCheck.line(p, r) + RunCheck.tiltText(r), RunCheck.offer(p, r) ? "1" : "0", r.step };
    }
}
