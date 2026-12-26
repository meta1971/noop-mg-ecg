package com.noop.mgecg;

// FILE VERSION 0.154.0 (24 Dec 2026): (PADS) the fist marks of the lying gel-pad runs, spoken and on the screen.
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
            // was: cur = null; prev = null; done = false; lineNow = ""; breathNow = ""; lastS = -1; letter = own;      // 0.155.0 CHEST3 (was)
            cur = null; prev = null; done = false; clip = null; clipAt = 0L; last155 = -1; kept155 = 0; lineNow = ""; breathNow = ""; lastS = -1; letter = own;      // 0.155.0 CHEST3
            if (CopyB.B || CopyB.H || !isHome || triAt <= 0L) return;
            RunCheck.Rec r = new RunCheck.Rec(); r.run = run; r.triAt = triAt; r.step = LeadPage.procStepAt(triAt); r.tag = RunsToDo.tagOf(r.step);
            // was: prev = RunCheck.before(all(a), triAt); cur = r;      // 0.155.0 CHEST3 (was)
            prev = RunCheck.before(all(a), triAt); cur = r; if (LeadClip.guided(run)) { clip = new LeadClip.Live(LeadClip.plan(run), LeadClip.stopS(run), LeadClip.own(run)); clip.blind = !clip.own && LeadPadsPage.testBlind; kept155 = clip.plan.size(); clipAt = triAt; LeadPadsPage.keepPlan(a, triAt, clip.plan.toArray(new String[0])); LeadClipPage.open(a); }      // 0.155.0 CHEST3
            final String tag = r.tag; final boolean auto = LeadH10Auto.ours(triAt);
            if (!tag.isEmpty() || auto) new Thread(new Runnable() { @Override public void run() { try { if (!tag.isEmpty()) ReadingNotes.put(dir, startSec, "lead_protocol", tag.replace(',', ' ')); if (auto) ReadingNotes.put(dir, startSec, "lead_h10_auto", "1"); } catch (Throwable ignored) { } } }, "lead-protocol").start();
        } catch (Throwable ignored) { cur = null; }
    }

    /** Once a second while the run records (LeadRun.tick). el = ms since the shared start here. Returns the cue with the breath-hold line above it, else the cue as it is. */
    static String tick(NewLookActivity a, EcgPage page, long now, long el, String cue) {
        RunCheck.Rec r = cur; if (r == null) return cue;
        try {
            int s = (int) (el / 1000L);
            // was: String say = RunsToDo.breathSay(r.step, lastS, s); lastS = s;      // 0.154.0 PADS (was)
            String say = LeadPads.chest(r.run) ? LeadPads.say(r.run, r.step, lastS, s) : RunsToDo.breathSay(r.step, lastS, s); lastS = s;      // 0.154.0 PADS
            // was: breathNow = RunsToDo.breathLine(r.step, s);      // 0.154.0 PADS (was)
            breathNow = LeadPads.chest(r.run) ? LeadPads.line(r.run, r.step, s) : RunsToDo.breathLine(r.step, s);      // 0.154.0 PADS
            // was: if (!say.isEmpty()) { LeadRun.buzz(a, 2); CellCue.beep(true); page.speak(say, true); }      // 0.155.0 CHEST3 (was)
            int was155 = last155; last155 = s; if (LeadClip.TEST.equals(r.run)) { say = LeadClip.testSay(was155, s, Live500.isLive(now) && Live500.openRun == 0); breathNow = LeadClip.testLine(s); } if (clip != null) { say = clipSay(r, s); breathNow = clip.cue(); if (clip.plan.size() != kept155) { kept155 = clip.plan.size(); LeadPadsPage.keepPlan(a, r.triAt, clip.plan.toArray(new String[0])); } } if (!say.isEmpty()) { LeadRun.buzz(a, 2); CellCue.beep(true); page.speak(say, true); }      // 0.155.0 CHEST3
            if (!done) gather(a, r, el);
        } catch (Throwable ignored) { }
        // was: return breathNow.isEmpty() ? cue : breathNow + "\n" + cue;      // 0.155.0 CHEST3 (was)
        if ((clip != null || LeadClip.TEST.equals(r.run)) && !breathNow.isEmpty()) return breathNow; return breathNow.isEmpty() ? cue : breathNow + "\n" + cue;      // 0.155.0 CHEST3
    }

    // 0.155.0 CHEST3 begin
    /** The guided chest recording in copy A: where the clip is, fed once a second; kept until the next lead run begins. */
    private static volatile LeadClip.Live clip; private static volatile long clipAt; private static int last155 = -1, kept155;
    static LeadClip.Live clipNow() { return LeadRun.active() ? clip : null; }
    private static String clipSay(RunCheck.Rec r, int s) {
        long now = System.currentTimeMillis(); boolean mine = Live500.isLive(now) && Live500.everOn && Live500.openRun == 0; LeadLive.Msg b = LeadLink.live("B", r.triAt);
        String say = clip.step(s, clip.own ? b != null && now - b.rxMs < 3000L && b.leadOn && b.openS == 0 : mine);
        if (s >= LeadClip.CHECK_S && !clip.checked) {
            clip.checked = true; boolean[] ok = new boolean[3]; for (int i = 0; i < 3; i++) { LeadLive.Msg m = LeadLink.live(TriGo.LETTERS[i], r.triAt); ok[i] = TriGo.LETTERS[i].equals(letter) ? mine : m != null && now - m.rxMs < 4000L && m.live && m.leadOn; }
            String c = LeadClip.check(ok); say = say.isEmpty() ? c : c + " " + say;
        }
        if (s > LeadClip.CHECK_S + 10 && !clip.over) for (int i = 0; i < 3; i++) {      // a strap whose signal is gone (link lost): said once, whatever the clip does
            String l = TriGo.LETTERS[i]; LeadLive.Msg m = LeadLink.live(l, r.triAt); boolean there = l.equals(letter) ? Live500.isLive(now) : m != null && now - m.rxMs < 6000L && m.live;
            clip.gone[i] = there ? 0 : clip.gone[i] + 1; if (clip.gone[i] == 10) return "Strap " + l + " has stopped sending. Close this screen, press stop, look at strap " + l + " and start again.";
        }
        return say;
    }
    /** The places of the recording that has just ended as they were called (null = not a guided recording of this copy), also written into the reading's notes. */
    static String[] places(Context a, File dir, long startSec, String run, long triAt) {
        LeadClip.Live c = clip; if (c == null || !LeadClip.guided(run) || clipAt != triAt) return null; String[] p = c.plan.toArray(new String[0]); LeadClip.want(null);
        try { LeadPadsPage.keepPlan(a, triAt, p); ReadingNotes.put(dir, startSec, "clip_plan", LeadClip.join(p).replace(',', ' ')); } catch (Throwable ignored) { } return p;
    }
    // 0.155.0 CHEST3 end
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
