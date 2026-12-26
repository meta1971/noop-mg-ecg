package com.noop.mgecg;

// FILE VERSION 0.151.0 (23 Dec 2026): (H10AUTO, RUNCHECK) three calls and nothing else: a run armed in copy A may start the H10 (LeadH10Auto, from the switch it keeps for him; the switch itself is still off for the run in every copy), the reading's begin and tick keep a run-to-run record and the breath-hold cue (RunCheckLog). Timing, checks, packet and stop rules are unchanged.
// FILE VERSION 0.146.0 (18 Dec 2026): (LEADFIX) firedWithin(now, ms): true for ms after the TRI-GO / lead-run start fired here (LeadRun.fired comes right before the START press, before begin()), so MainActivity's reading-wait guard sees the press as the shared start and never makes it wait. Nothing else changes.
// FILE VERSION 0.136.0 (12 Dec 2026, H10): begin() in copy A (the copy that runs the Polar H10) notes the H10's state at the run's start: lead_h10_recording (yes | no), lead_h10_status
// (H10Control.status, one line; its commas become ';' as in every note), lead_h10_file (the h10_ecg file being written, or none); worked out and written on a thread of its own (lead-h10),
// log line LEAD_H10. Nothing else changes: the run still turns 'H10 with each reading' off for its 2 minutes (forceSettings), and an H10 started from the H10 card keeps recording through it.
// FILE VERSION 0.123.0 (7 Dec 2026, LEADUX): tick() also sends the home copy this copy's live contact once a second (LeadLink.sendLive: frames arriving, lead-on, lead-off seconds, clean beats, contact
// seconds, the strap's gravity vector; the values the run already reads); runNow / triAtNow / contactSecs for the Lead runs page; the strap's posture at the start of the run in the reading's notes
// (POSTURE's check on seconds 16 to 26 of the run: posture_* notes, LEAD_POSTURE; the home copy also lead_posture_straps). The run, its timing, its stop rules, its packet and its pulls are unchanged.
// FILE VERSION 0.119.0 (6 Dec 2026): a strap with no lead (run L10 B and C, role "floor: ...") builds the floor packet (LeadBeat.buildFloor: no beats needed, its noise blocks and trace); the hands-only runs L9 to L12
// note their noise bands (lead_noise_05_5_uv, lead_noise_8_25_uv, lead_noise_50_uv: medians over the 10 s blocks with contact) and lead_packet_kind (floor | beats). Every other run is as 0.118.0.
// FILE VERSION 0.108.1 (3 Dec 2026): contact time stops counting once the run has asked to stop (3 Dec 00:04: 124.6 and 133.8 s were noted for a 120 s run because the page ran on after the strap stopped).

import android.os.Handler;
import android.os.Looper;

import java.io.File;
import java.lang.ref.WeakReference;
import java.nio.file.Files;
import java.util.List;
import java.util.Locale;

// FILE VERSION 0.108.0 (2 Dec 2026): CONTACT_TIMED (switch, true): a lead run stops when THIS copy has recorded the run length (stopS, 120 s) WITH contact (a tick counts while live frames arrive, Live500.everOn and
// Live500.openRun == 0; at most COUNT_STEP_MS a tick), not stopS after the fire; the hard cap is fire + CAP_S (240 s; the run's own timer), and with no contact at all NO_CONTACT_MS (60 s) after the fire it
// stops and says so. The cue: "1:12 of contact recorded · 0:48 to go" (LeadCue). The status sent to the home copy carries contact_s; the home copy's lines of the other straps add "1:12 of 2:00 contact".
// The lift-stop does not end a contact-timed run (holdsLift). Notes lead_timing (contact | clock), lead_cap_s, lead_contact_total_s, lead_stop_why (contact_done | cap | no_contact | hand; "fixed" when
// CONTACT_TIMED is false); log lines LEAD_TIMING and LEAD_RUN_STOP. The home copy that stops while another strap still records waits for it (NewLookActivity.leadWait, the watch pill) before the result card
// opens; "Cuff reading now?" then follows the card as before. LeadPull: every copy of the run makes its own Full pull when the run ends; the home copy collects the pulls (LeadPull.collect).
// With CONTACT_TIMED false everything is as 0.107.0 (stop stopS after the fire, the same toast), plus the notes and the pulls.
// FILE VERSION 0.107.0 (2 Dec 2026): notes lead_armed, lead_arm_ms, lead_straps and (home copy) lead_launch at begin(); own contact in every copy (tick: Live500.openRun >= 2 = lost: cue "Contact lost on A: RIGHT
// fingertip back on A's clasp", one buzz per loss when this copy is in front, LEAD_CONTACT copy= state=lost|back el_s= on a change; notes lead_contact_s (fire to first contact, -1 never) and lead_contact_losses at end());
// a copy that is not the home copy sends its status to the home copy every 2 s (recording | contact_lost) and done after its packet; the home copy's cue carries one line per other strap of the run (peerLines, a buzz
// once per lost contact of another strap); the packet goes only to the run's straps and the home copy (LeadLink.send with home). forceSettings / restoreSettings: the run's own settings for its 2 minutes (live raw
// on, near-live tail on, 500 Hz view on, H10 off, strap position from the role), the user's values kept as lead_saved_* and put back at the end, when the start is dropped or cancelled, or at app start when older
// than 10 minutes (LEAD_SETTINGS forced= / restored). buzz(): a short own-vibrator buzz.
// FILE VERSION 0.104.0 (1 Dec 2026): NEW. One lead run in one copy, from the shared TRI-GO start to the packet:
//  arm()    the shared start time, the run length (extra tri_stop_s) and the home copy are known (the tapped copy, or a copy launched along the chain);
//  fired()  this copy pressed START (TRI_GO_FIRE);
//  begin()  the reading runs: notes, the stop time (fire time + run length, exact on its own timer; no cuff minute and no auto-stop for a lead run, the lift-stop is as before);
//  tick()   once a second from the ECG page: the cue line, and about 10 s after the fire time the check of contact and of the R polarity against SixLead.expectedSign (a cue and LEAD_CHECK lines; the run is never stopped by it);
//  end()    the reading stopped: the packet is built from the reading's own live raw file (LeadBeat), stored, sent to the other copies (LeadLink), and the home copy opens the result card.
// 0.104.0 (review fixes): the run belongs to ONE reading (State, pure): clear() when an ordinary reading starts, tick() and the stop timer act only for the page whose reading start is the run's, detach() from
// NewLookActivity.onDestroy cancels the timers; the page is held weakly. A lead run stops with its own stop reason (EcgPage.leadStop). In the home copy the result card opens first and "Cuff reading now?" comes
// from its dismiss (or after AFTER_WAIT_MS when no card opened).
// The main-thread state is small and static: one reading runs at a time in a copy. NOT RUN ON A DEVICE.
final class LeadRun {
    private LeadRun() { }

    static final long CHECK_MS = 10000L, RECHECK_MS = 20000L, AFTER_WAIT_MS = 10000L;
    /** 0.108.0: true = a run lasts until this copy has stopS seconds WITH contact (at most CAP_S after the fire; NO_CONTACT_MS without any contact stops it); false = the 0.107.0 fixed length (stopS after the fire). */
    static final boolean CONTACT_TIMED = true;
    static final int CAP_S = 240;
    static final long NO_CONTACT_MS = 60000L, COUNT_STEP_MS = 1500L;
    /** The hard cap of a run of this length: CAP_S, or twice the length when that is longer. */
    // was: static int capS(int stopSeconds) { return Math.max(CAP_S, 2 * stopSeconds); }      // 0.155.0 CHEST3 (was)
    static int capS(int stopSeconds) { return LeadClip.capS(stopSeconds, Math.max(CAP_S, 2 * stopSeconds)); }      // 0.155.0 CHEST3
    private static Handler uiH;      // made at first use: the pure part below loads without Android (tested off the phone)
    private static Handler ui() { if (uiH == null) uiH = new Handler(Looper.getMainLooper()); return uiH; }

    /** The pure part: which reading the lead run belongs to. No Android classes (tested off the phone). */
    static final class State {
        String run = ""; long startMs, stopAtMs;
        boolean active() { return !run.isEmpty(); }
        void begin(String lr, long readingStartMs, long stopAt) { run = lr == null ? "" : lr; startMs = readingStartMs; stopAtMs = stopAt; }
        void clear() { run = ""; startMs = 0L; stopAtMs = 0L; }
        /** True only for the page whose running reading is the run's own (a later reading has another start). */
        boolean owns(long pageStartMs) { return active() && pageStartMs == startMs; }
        /** The fixed end: from the run's own timer (timer = true), or from the tick once the timer is 1.5 s overdue. Never for another reading. */
        boolean stopDue(long pageStartMs, long now, boolean timer) { return owns(pageStartMs) && (timer || now >= stopAtMs + 1500L); }
    }
    static final State st = new State();

    // armed by the TRI-GO chain, before the reading
    private static long armAt, firedMs; private static int armStopS = TriGo.STOP_S; private static String armHome = "";
    private static long armedMs; private static String launched = "";      // 0.107.0: when this copy was armed (phone ms); in the home copy the letters it launched
    // the running lead reading
    private static String run = "", letter = "", role = "", home = "", problem = "";
    private static long triAt, startMs, stopAtMs; private static int stopS; private static int checks;
    private static Runnable stopper, afterWait;
    // 0.107.0: own contact, the status sent to the home copy, the other straps' lost contacts already buzzed for
    private static long firstContactMs, lastStatusMs; private static boolean lostNow, noneBuzzed; private static int losses;
    private static final java.util.Set<String> peerLost = new java.util.HashSet<>();
    private static WeakReference<EcgPage> pageRef = new WeakReference<>(null);
    // 0.108.0: the time recorded with contact, the last tick that counted, why this copy stopped its run ("" = not by LeadRun)
    private static long contactMs, lastCountMs; private static String stopWhy = "";

    static void arm(long at, int stopSeconds, String homePkg) { armAt = at; armStopS = TriGo.stopS(stopSeconds); armHome = homePkg == null ? "" : homePkg; firedMs = 0L; armedMs = System.currentTimeMillis(); launched = ""; }
    /** 0.107.0: the home copy notes which copies it launched (letters, "C"). */
    static void launched(String letters) { launched = letters == null ? "" : letters; }
    /** 0.107.0: the armed start was dropped or cancelled before it fired. */
    static void disarm() { if (firedMs == 0L) armAt = 0L; }
    /** 0.107.0: a shared start is armed in this copy and has not fired yet. */
    static boolean armPending(long now) { return armAt > 0L && firedMs == 0L && !TriGo.expired(armAt, now); }
    static int armedStopS() { return armStopS; }
    static void fired(long now) { firedMs = now; }
    static boolean firedWithin(long now, long ms) { return firedMs > 0L && now - firedMs >= 0L && now - firedMs < ms; }      // 0.146.0 LEADFIX: the shared start fired here within ms (the START press it makes runs right after LeadRun.fired)
    static boolean active() { return st.active(); }
    /** 0.123.0 (LEADUX): for the Lead runs page of the home copy (read only): the run that records here, its shared start and its seconds with contact (-1 when no run records). */
    static String runNow() { return st.active() ? run : ""; }
    static long triAtNow() { return st.active() ? triAt : 0L; }
    static int contactSecs() { return st.active() ? (int) (contactMs / 1000L) : -1; }

    // 0.123.0 (LEADUX, posture; POSTURE's posture_check.txt, its fallback path: inside the run). Each copy checks its own strap on seconds 16 to 26 of its reading (the IMU frames of the reading
    // begin about 15.6 s after its ECG start, MainActivity), writes the verdict into its reading's notes (posture_site, posture_state, posture_check passed | failed | not_checked, posture_g = the 10-s mean, posture_g_s = every
    // second's vector "s:gx,gy,gz;...", posture_n, posture_tilt_deg, posture_wobble_deg, posture_step_p90_g, posture_ref_deg, posture_window 16-26 s; posture_trunk_deg is not measured: OPEN), logs
    // LEAD_POSTURE, says a failed strap in a toast, and sends the verdict with LEAD_LIVE. The first run of a code whose strap passes keeps its 10-s mean as that strap's reference (soft check later).
    static final String REF_PREFS = "lead_page";
    private static PostureCheck.Window pw = new PostureCheck.Window(); private static int pwFrames;
    /** This copy's posture verdict of the run that records (null = not made yet). */
    static PostureCheck.Verdict postureVerdict() { return st.active() ? pw.verdict : null; }
    private static String refKey(String r, String l) { return "posture_ref_" + TriGo.base(r) + "_" + l; }
    private static double[] postureRef(android.content.Context c, String r, String l) { try { return PostureCheck.parse(c.getSharedPreferences(REF_PREFS, android.content.Context.MODE_PRIVATE).getString(refKey(r, l), null)); } catch (Throwable e) { return null; } }
    private static void notePosture(NewLookActivity a, final File d, final long ss, final PostureCheck.Verdict v) {
        final String chk = PostureCheck.checkWord(v.state), perSec = pw.perSec.length() == 0 ? "none" : pw.perSec.toString();
        final String[][] kv = {
            { "posture_site", v.site }, { "posture_state", PostureCheck.stateName(v.state) }, { "posture_check", chk }, { "posture_window", "16-26 s" }, { "posture_n", String.valueOf(v.n) },
            { "posture_g", PostureCheck.note(v.g) }, { "posture_g_s", perSec }, { "posture_tilt_deg", f1(v.tilt) }, { "posture_wobble_deg", f1(v.wobble) },
            { "posture_step_p90_g", Double.isNaN(v.stepP90) ? "-" : String.format(Locale.US, "%.4f", v.stepP90) }, { "posture_ref_deg", f1(v.refDeg) } };
        LeadLink.log(a, "LEAD_POSTURE run=" + run + " copy=" + letter + " site=" + v.site + " state=" + PostureCheck.stateName(v.state) + " check=" + chk + " n=" + v.n + " g=" + PostureCheck.note(v.g) + " tilt=" + f1(v.tilt) + " wobble=" + f1(v.wobble) + " ref=" + f1(v.refDeg));
        try { if (v.state == PostureCheck.OK && v.g != null && postureRef(a, run, letter) == null) a.getSharedPreferences(REF_PREFS, android.content.Context.MODE_PRIVATE).edit().putString(refKey(run, letter), PostureCheck.note(v.g)).apply(); } catch (Throwable ignored) { }
        if (PostureCheck.hard(v.state) && v.state != PostureCheck.NO_DATA) { try { a.toast(v.msg); } catch (Throwable ignored) { } }
        new Thread(new Runnable() { @Override public void run() { try { for (String[] e : kv) ReadingNotes.put(d, ss, e[0], e[1]); } catch (Throwable ignored) { } } }, "lead-posture").start();
    }
    /** Home copy at the end: "A:passed,B:failed,C:not_checked" (own verdict and the others' from LEAD_LIVE); "" in another copy. */
    private static String fHomePostures(NewLookActivity a) {
        if (!isHome(a) || triAt <= 0L) return "";
        StringBuilder sb = new StringBuilder();
        for (String l : TriGo.LETTERS) {
            if (!TriGo.uses(run, l)) continue;
            int s = PostureCheck.PENDING;
            if (l.equals(letter)) s = pw.verdict == null ? PostureCheck.PENDING : pw.verdict.state;
            else { LeadLive.Msg m = LeadLink.live(l, triAt); if (m != null) s = m.pState; }
            sb.append(sb.length() == 0 ? "" : ",").append(l).append(':').append(PostureCheck.checkWord(s));
        }
        return sb.toString();
    }
    private static String f1(double x) { return Double.isNaN(x) ? "-" : String.format(Locale.US, "%.1f", x); }
    /** A reading starts without a pending lead run (EcgPage.onRunning), or the run is over: nothing of an earlier lead run may reach this reading. */
    static void clear() { st.clear(); run = ""; problem = ""; if (stopper != null) { ui().removeCallbacks(stopper); stopper = null; } pageRef = new WeakReference<>(null); }
    /** NewLookActivity.onDestroy: the timers are cancelled and the page is let go. The run itself is cleared by the next reading (clear) or by end(). */
    static void detach() { if (stopper != null) { ui().removeCallbacks(stopper); stopper = null; } if (afterWait != null) { ui().removeCallbacks(afterWait); afterWait = null; } pageRef = new WeakReference<>(null); }
    static String problem() { return problem; }

    /** The reading of a lead run has started (EcgPage.onRunning, after lead_run / lead_copy / lead_role were noted). */
    static void begin(final NewLookActivity a, final EcgPage page, String lr, long readingStartMs) {
        try {
            LeadLink.attach(a);
            run = lr; letter = TriGo.suffix(a.getPackageName()); role = TriGo.role(lr, letter); startMs = readingStartMs; problem = ""; checks = 0;
            long now = System.currentTimeMillis();
            long fire = firedMs > 0L && now - firedMs < 90000L ? firedMs : now;
            triAt = armAt > 0L && Math.abs(fire - armAt) < TriGo.GIVE_UP_MS + 5000L ? armAt : 0L; home = armHome; stopS = armStopS;
            stopAtMs = fire + (CONTACT_TIMED ? capS(stopS) : stopS) * 1000L; firedMs = fire; st.begin(lr, readingStartMs, stopAtMs); pageRef = new WeakReference<>(page);      // 0.108.0: contact-timed: the run's own timer is the hard cap
            contactMs = 0L; lastCountMs = now; stopWhy = "";
            File d = page.dir(); long ss = startMs / 1000L;
            ReadingNotes.put(d, ss, "lead_stop_s", String.valueOf(stopS)); ReadingNotes.put(d, ss, "lead_tri_at", String.valueOf(triAt)); ReadingNotes.put(d, ss, "lead_home", TriGo.suffix(home));
            firstContactMs = 0L; lastStatusMs = 0L; lostNow = false; noneBuzzed = false; losses = 0; peerLost.clear();      // 0.107.0
            pw = new PostureCheck.Window(); try { pwFrames = LiveMotion.frames(); } catch (Throwable ignored) { }      // 0.123.0 (LEADUX): a new posture window
            try { ReadingNotes.put(d, ss, "lead_timing", CONTACT_TIMED ? "contact" : "clock"); if (CONTACT_TIMED) ReadingNotes.put(d, ss, "lead_cap_s", String.valueOf(capS(stopS))); } catch (Throwable ignored) { }      // 0.108.0
            try {
                ReadingNotes.put(d, ss, "lead_armed", armAt > 0L ? "1" : "0"); ReadingNotes.put(d, ss, "lead_arm_ms", String.valueOf(armedMs)); ReadingNotes.put(d, ss, "lead_straps", TriGo.straps(lr));
                if (isHome(a)) ReadingNotes.put(d, ss, "lead_launch", launched.isEmpty() ? "none" : launched);
            } catch (Throwable ignored) { }
            RunCheckLog.begin(a, d, ss, lr, triAt, letter, isHome(a));      // 0.151.0 RUNCHECK
            if (!CopyB.B) {      // 0.136.0 (H10): the Polar H10's state at the run's start, in copy A; off the main thread (it may list the files folder once)
                try {
                    final android.content.Context hc = a.getApplicationContext(); final String hRun = lr;
                    new Thread(new Runnable() { @Override public void run() {
                        try {
                            boolean rec = H10Control.recording(hc); String hs = H10Control.status(hc), hf = H10Control.file(hc);
                            ReadingNotes.put(d, ss, "lead_h10_recording", rec ? "yes" : "no"); ReadingNotes.put(d, ss, "lead_h10_status", hs); ReadingNotes.put(d, ss, "lead_h10_file", hf.isEmpty() ? "none" : hf);
                            LeadLink.log(hc, "LEAD_H10 run=" + hRun + " recording=" + (rec ? "yes" : "no") + " file=" + (hf.isEmpty() ? "none" : hf) + " status=\"" + hs + "\"");
                        } catch (Throwable ignored) { }
                    } }, "lead-h10").start();
                } catch (Throwable ignored) { }
            }
            if (stopper != null) ui().removeCallbacks(stopper);
            stopper = new Runnable() { @Override public void run() { try { EcgPage pg = pageRef.get(); if (pg != null && st.stopDue(pg.readingStartMs(), System.currentTimeMillis(), true)) stopFor(pg, CONTACT_TIMED ? "cap" : "fixed", true); } catch (Throwable ignored) { } } };      // only the page of this run's own reading, held weakly; 0.108.0: contact-timed, this is the hard cap
            ui().postDelayed(stopper, Math.max(1000L, stopAtMs - now));
            LeadLink.log(a, "LEAD_RUN_BEGIN run=" + run + " copy=" + letter + " lead=" + SixLead.leadOf(role) + " tri_at=" + triAt + " fire_ms=" + fire + " stop_s=" + stopS + " home=" + TriGo.suffix(home));
            LeadLink.log(a, "LEAD_TIMING mode=" + (CONTACT_TIMED ? "contact" : "clock") + " run=" + run + " copy=" + letter + " target_s=" + stopS + (CONTACT_TIMED ? " cap_s=" + capS(stopS) + " no_contact_s=" + NO_CONTACT_MS / 1000L : ""));      // 0.108.0
            page.simCue(CONTACT_TIMED ? LeadCue.cue(run, letter, role, "", 0L, stopS * 1000L, stopAtMs - now, false) : LeadText.cue(run, letter, role, stopAtMs - now, ""));
        } catch (Throwable e) { clear(); }
    }

    /** Once a second while the reading runs (EcgPage.update). live = live raw frames are arriving. */
    static void tick(NewLookActivity a, EcgPage page, long now, boolean live) {
        if (!active()) return;
        if (!st.owns(page.readingStartMs())) { clear(); return; }      // a run left over from an earlier reading (its page was destroyed before end()): this reading is an ordinary one
        try {
            long el = now - firedMs;
            boolean cNow = false;                                                      // 0.108.0: the time WITH contact, counted once a tick (at most COUNT_STEP_MS: a late tick never counts more)
            try { cNow = live && Live500.everOn && Live500.openRun == 0; if (cNow && lastCountMs > 0L && stopWhy.isEmpty()) contactMs += Math.min(Math.max(0L, now - lastCountMs), COUNT_STEP_MS); lastCountMs = now; } catch (Throwable ignored) { }
            if (LeadText.used(role) && ((checks == 0 && el >= CHECK_MS) || (checks == 1 && el >= RECHECK_MS && !problem.isEmpty()))) {
                checks++;
                boolean contact = live && Live500.everOn && Live500.openRun < 1;
                int pol = Live500.rPolarity(), exp = SixLead.expectedSign(run, letter);
                String was = problem; problem = LeadText.check(letter, role, contact, pol, exp);
                LeadLink.log(a, "LEAD_CHECK n=" + checks + " run=" + run + " copy=" + letter + " lead=" + SixLead.leadOf(role) + " contact=" + (contact ? 1 : 0) + " r_sign_live=" + pol + " r_sign_expected=" + exp + " ok=" + (problem.isEmpty() ? 1 : 0) + (problem.isEmpty() ? "" : " cue=\"" + problem + "\""));
                ReadingNotes.put(page.dir(), startMs / 1000L, "lead_check" + checks, (contact ? "contact" : "no_contact") + " live" + pol + " expected" + exp);
                if (!problem.isEmpty()) { a.toast(problem); try { page.leadBuzz(); } catch (Throwable ignored) { } }
                else if (!was.isEmpty()) a.toast("Strap " + letter + ": " + LeadText.leadName(role) + " looks right now.");
            }
            String cue = LeadText.cue(run, letter, role, stopAtMs - now, problem);
            String top = problem;                                                      // 0.108.0: the first line of a contact-timed cue ("" = the run's head)
            try {                                                                      // 0.107.0: own contact, the status to the home copy, the other straps in the home copy
                int own = contactTick(a, now, live, el);
                if (own == 1) { cue = LeadText.lostCue(letter, role); top = cue; }
                else if (own == 2) { cue = "No contact on " + letter + " yet: " + LeadText.touchOn(role, letter); top = cue; }
                if (CONTACT_TIMED) cue = LeadCue.cue(run, letter, role, top, contactMs, stopS * 1000L, stopAtMs - now, cNow);      // 0.108.0: "1:12 of contact recorded · 0:48 to go"
                double[] grav = null; try { grav = LiveMotion.gravity(now); } catch (Throwable ignored) { }
                try {      // 0.123.0 (LEADUX): the posture check on seconds 16 to 26 of the run, from the IMU frames this reading already receives (PostureCheck); nothing is sent to the strap
                    int fr = LiveMotion.frames(); double[] nf = fr != pwFrames && grav != null ? grav : null; pwFrames = fr;
                    PostureCheck.Verdict pv = pw.tick(now - startMs, nf, letter, PostureCheck.siteOf(run, letter), postureRef(a, run, letter));      // seconds of this copy's reading (its IMU frames start about 15.6 s after its ECG start)
                    if (pv != null) notePosture(a, page.dir(), startMs / 1000L, pv);
                } catch (Throwable ignored) { }
                if (!isHome(a)) { try { LeadLink.sendLive(a, home, run, triAt, live, live && Live500.everOn && Live500.openRun == 0, live ? Live500.openRun : 0, Live500.cleanBeats(), (int) (contactMs / 1000L), grav, pw.verdict); } catch (Throwable ignored) { } }      // 0.123.0 (LEADUX): the live contact, gravity and posture verdict for the home copy's Lead runs page, once a second
                if (isHome(a)) { if (triAt > 0L) { String pl = peerLines(a, run, letter, triAt, firedMs, now, launched, a.inFront()); if (!pl.isEmpty()) cue = cue + "\n" + pl; } }
                else if (now - lastStatusMs >= STATUS_MS) {
                    lastStatusMs = now;
                    boolean contact = live && Live500.everOn && Live500.openRun < 1;
                    LeadLink.sendStatus(a, home, run, triAt, lostNow ? "contact_lost" : "recording", contact ? 1 : 0, live ? Live500.openRun : 0, Live500.cleanBeats(), (int) Math.max(0L, el / 1000L), -1, (int) (contactMs / 1000L));      // 0.108.0: + contact_s
                }
            } catch (Throwable ignored) { }
            cue = RunCheckLog.tick(a, page, now, el, cue);      // 0.151.0 RUNCHECK: the breath-hold line above the cue, only in a run started for it
            page.simCue(cue);
            if (CONTACT_TIMED) {                                                       // 0.108.0: the run's length WITH contact is in, or a first minute without any contact
                try {
                    if (contactMs >= stopS * 1000L) stopFor(page, "contact_done", live);
                    else if (contactMs <= 0L && el >= NO_CONTACT_MS) stopFor(page, "no_contact", live);
                } catch (Throwable ignored) { }
            }
            if (st.stopDue(page.readingStartMs(), now, false)) stopFor(page, CONTACT_TIMED ? "cap" : "fixed", live);      // the timer did not run: stop from the tick
        } catch (Throwable ignored) { }
    }

    /** The reading stopped (EcgPage.finishReading). Builds, stores and sends the packet off the main thread; the home copy then opens the result card.
     *  after = the page's "Cuff reading now?" (null = none owed). Returns true when this call took it over: it then runs once, from the dismiss of the result card, at once when there is no packet, or after
     *  AFTER_WAIT_MS when no card has opened by then (the card is then not opened on top of it). False = not a lead run of this reading, or not the home copy: the page asks at once, as for every other reading. */
    static boolean end(final NewLookActivity a, final File d, final long startSec, final Runnable after) {
        if (!active()) { restoreIfIdle(a); return false; }
        if (startMs / 1000L != startSec) { clear(); restoreIfIdle(a); return false; }      // a run left over from an earlier reading
        final String fRun = run, fLetter = letter, fRole = role, fHome = home; final long fTri = triAt, fStart = startMs, fFired = firedMs;
        final String fLaunched = launched; final long fContact = contactMs; final String fWhy = stopWhy.isEmpty() ? "hand" : stopWhy;      // 0.108.0
        final String[] fPlan = RunCheckLog.places(a, d, startSec, fRun, fTri);      // 0.155.0 CHEST3
        try {                                                                          // 0.107.0: the contact of this strap in the run, and its own settings back
            ReadingNotes.put(d, startSec, "lead_contact_s", firstContactMs > 0L ? String.format(Locale.US, "%.1f", Math.max(0L, firstContactMs - firedMs) / 1000.0) : "-1");
            ReadingNotes.put(d, startSec, "lead_contact_losses", String.valueOf(losses));
            final boolean pNone = !pw.done; final String pAll = fHomePostures(a);      // 0.123.0 (LEADUX): the run ended before its posture window closed; the home copy notes every strap's check
            if (pNone || !pAll.isEmpty()) new Thread(new Runnable() { @Override public void run() { try { if (pNone) { ReadingNotes.put(d, startSec, "posture_check", "not_checked"); ReadingNotes.put(d, startSec, "posture_window", "16-26 s"); } if (!pAll.isEmpty()) ReadingNotes.put(d, startSec, "lead_posture_straps", pAll); } catch (Throwable ignored) { } } }, "lead-posture").start();
        } catch (Throwable ignored) { }
        try {                                                                          // 0.108.0: how much was recorded with contact, and why the run ended
            ReadingNotes.put(d, startSec, "lead_contact_total_s", String.format(Locale.US, "%.1f", fContact / 1000.0));
            ReadingNotes.put(d, startSec, "lead_stop_why", fWhy);
            LeadLink.log(a, "LEAD_RUN_STOP run=" + fRun + " copy=" + fLetter + " why=" + fWhy + " contact_s=" + String.format(Locale.US, "%.1f", fContact / 1000.0) + " el_s=" + elS(fFired) + " timing=" + (CONTACT_TIMED ? "contact" : "clock"));
        } catch (Throwable ignored) { }
        try { restoreSettings(a, a, "end"); } catch (Throwable ignored) { }
        clear();
        final android.content.Context app = a.getApplicationContext();
        if (!LeadText.used(fRole)) { LeadLink.log(app, "LEAD_PACKET_SKIPPED run=" + fRun + " copy=" + fLetter + " role=not_used"); ReadingNotes.put(d, startSec, "lead_packet", "0"); return false; }      // this strap has no lead in the run: nothing to send
        final boolean isHome = fHome.isEmpty() || fHome.equals(app.getPackageName());
        try { LeadPull.after(a, d, startSec, fRun, fLetter, fHome, fTri); } catch (Throwable ignored) { }      // 0.108.0: this copy's own Full pull, made by itself once the reading is prepared
        if (isHome) { try { LeadPull.collect(a, fRun, fTri, LeadPull.expected(fRun, fLetter, true, fLaunched, fTri), fLaunched); } catch (Throwable ignored) { } }      // 0.108.0: "Full pulls: A ✓ C …" and the one zip
        final boolean[] asked = { after == null || !isHome };      // true once "Cuff reading now?" has been shown (or is not this call's to show)
        final Runnable ask = new Runnable() { @Override public void run() {
            if (afterWait == this) { ui().removeCallbacks(this); afterWait = null; }
            if (asked[0]) return; asked[0] = true;
            try { if (!a.isFinishing() && !a.isDestroyed()) after.run(); } catch (Throwable ignored) { }
        } };
        if (!asked[0]) { if (afterWait != null) ui().removeCallbacks(afterWait); afterWait = ask; ui().postDelayed(ask, AFTER_WAIT_MS); }
        new Thread(new Runnable() { @Override public void run() {
            try {
                LeadPacket p = null;
                for (int attempt = 0; attempt < 3 && p == null; attempt++) {
                    try { Thread.sleep(attempt == 0 ? 2500L : 3000L); } catch (InterruptedException ignored) { }
                    File bin = ProReportMaker.findBin(d, startSec);
                    if (bin == null || bin.length() > 80L * 1024 * 1024) { LeadBeat.why = bin == null ? "no live raw file" : "live raw file too large"; continue; }
                    List<byte[]> fr = LeadBeat.frames(Files.readAllBytes(bin.toPath()));
                    // was: p = HandLeads.isFloor(fRole) ? LeadBeat.buildFloor(fr, fRun, fLetter, fRole, fTri, fStart) : LeadBeat.build(fr, fRun, fLetter, fRole, fTri, fStart);      // 0.119.0: the floor packet of L10 B / C      // 0.155.0 CHEST3 (was)
                    if (LeadClip.guided(fRun)) { List<LeadPacket> l155 = LeadClip.build(fr, fRun, fLetter, fTri, fStart, fPlan); for (int i = 1; i < l155.size(); i++) { LeadPacket q = l155.get(i); LeadLink.log(app, "LEAD_PACKET_BUILT ok=1 " + LeadBeat.line(q) + " stored=" + LeadLink.keep(app, q)); LeadLink.send(app, q, fHome.isEmpty() ? null : fHome); } p = l155.isEmpty() ? null : l155.get(0); } else if (LeadClip.TEST.equals(fRun)) p = LeadClip.buildTest(fr, fLetter, fTri, fStart); else p = HandLeads.isFloor(fRole) ? LeadBeat.buildFloor(fr, fRun, fLetter, fRole, fTri, fStart) : LeadBeat.build(fr, fRun, fLetter, fRole, fTri, fStart);      // 0.119.0: the floor packet of L10 B / C      // 0.155.0 CHEST3
                }
                if (p == null) { LeadLink.log(app, "LEAD_PACKET_BUILT ok=0 run=" + fRun + " copy=" + fLetter + " why=" + LeadBeat.why); ReadingNotes.put(d, startSec, "lead_packet", "0"); ReadingNotes.put(d, startSec, "lead_packet_why", LeadBeat.why); toast(a, "Lead run: no packet from this strap (" + LeadBeat.why + ")."); LeadLink.sendStatus(app, fHome, fRun, fTri, "done", 0, 0, 0, elS(fFired), 0); ui().post(ask); return; }
                boolean kept = LeadLink.keep(app, p);
                LeadLink.log(app, "LEAD_PACKET_BUILT ok=1 " + LeadBeat.line(p) + " stored=" + kept);
                ReadingNotes.put(d, startSec, "lead_sign", p.rSign > 0 ? "+1" : p.rSign < 0 ? "-1" : "0"); ReadingNotes.put(d, startSec, "lead_packet", "1"); ReadingNotes.put(d, startSec, "lead_key", p.key().replace('|', '_'));
                if (TriGo.isHandRun(fRun)) {      // 0.119.0: the noise bands of the hands-only runs
                    try {
                        double[] nb = HandLeads.bands(p);
                        ReadingNotes.put(d, startSec, "lead_packet_kind", HandLeads.isFloor(fRole) ? "floor" : "beats");
                        ReadingNotes.put(d, startSec, "lead_noise_05_5_uv", String.format(Locale.US, "%.2f", nb[0])); ReadingNotes.put(d, startSec, "lead_noise_8_25_uv", String.format(Locale.US, "%.2f", nb[1])); ReadingNotes.put(d, startSec, "lead_noise_50_uv", String.format(Locale.US, "%.2f", nb[2]));
                        LeadLink.log(app, String.format(Locale.US, "LEAD_NOISE run=%s copy=%s kind=%s lo=%.2f mid=%.2f hum=%.2f blocks=%.0f trace_s=%d bytes=%d", fRun, fLetter, HandLeads.isFloor(fRole) ? "floor" : "beats", nb[0], nb[1], nb[2], nb[3], p.trSecT == null ? 0 : p.trSecT.length, p.toBytes().length));
                    } catch (Throwable ignored) { }
                }
                int exp = SixLead.expectedSign(fRun, fLetter);
                if (exp != 0 && p.rSign != 0 && exp != p.rSign) LeadLink.log(app, "LEAD_CHECK final run=" + fRun + " copy=" + fLetter + " r_sign=" + p.rSign + " r_sign_expected=" + exp + " ok=0");
                LeadLink.send(app, p, fHome.isEmpty() ? null : fHome);      // 0.107.0: only the run's straps and the home copy
                LeadLink.sendStatus(app, fHome, fRun, fTri, "done", 0, 0, p.cleanBeats, elS(fFired), 1);      // 0.107.0: nothing when this copy is the home copy
                final String key = p.key();
                ui().post(new Runnable() { @Override public void run() {
                    try {
                        Runnable r = LeadLink.onChange; if (r != null) r.run();
                        if (!isHome || a.isFinishing() || a.isDestroyed()) return;
                        if (after != null && asked[0]) { a.toast(LeadPage.RESULT_WHERE); return; }      // the cuff question is already up: the card must not open on top of it
                        if (held(a, app, fRun, fLetter, fTri, asked, ask)) return;      // 0.108.0 review B: a new reading, countdown or shared start is on here: no card, no wait
                        final Runnable open = new Runnable() { @Override public void run() {
                            try {
                                if (after != null && asked[0]) { a.toast(LeadPage.RESULT_WHERE); return; }
                                if (held(a, app, fRun, fLetter, fTri, asked, ask)) return;      // 0.108.0 review B: the same at the end of a wait for the later stop
                                if (!LeadSheet.openResult(a, key, ask)) { ask.run(); return; }
                                if (afterWait == ask) { ui().removeCallbacks(ask); afterWait = null; }      // the card is up: the question now waits for its dismiss, not for the clock
                            } catch (Throwable ignored) { ask.run(); }
                        } };
                        String waitFor = "";
                        try { if (CONTACT_TIMED) waitFor = stillRecording(fRun, fLetter, fTri, fLaunched); } catch (Throwable ignored) { }
                        if (!waitFor.isEmpty()) {                                      // 0.108.0: another strap of the run still records (it got contact later): the card opens at its stop
                            if (afterWait == ask) { ui().removeCallbacks(ask); afterWait = null; }      // the question follows the card, which now waits for the later stop
                            LeadLink.log(app, "LEAD_WAIT run=" + fRun + " copy=" + fLetter + " for=" + waitFor + " tri_at=" + fTri);
                            a.leadWait(fRun, fTri, fLaunched, waitFor, fContact, open);
                            return;
                        }
                        open.run();
                    } catch (Throwable ignored) { ask.run(); }
                } });
            } catch (Throwable t) { LeadLink.log(app, "LEAD_PACKET_BUILT ok=0 run=" + fRun + " copy=" + fLetter + " why=error " + t); LeadLink.sendStatus(app, fHome, fRun, fTri, "done", 0, 0, 0, elS(fFired), 0); ui().post(ask); }
        } }, "lead-packet").start();
        return !asked[0];
    }

    // ------------------------------------------------------------------ 0.107.0
    // was: static final long STATUS_MS = 2000L, RESTORE_AFTER_MS = 600000L;      // 0.155.0 CHEST3 (was)
    static final long STATUS_MS = 2000L, RESTORE_AFTER_MS = 900000L;      // 0.155.0 CHEST3
    static final String PREFS = "labrador_ecg_control", SAVED_MS = "lead_saved_ms";
    private static int elS(long fired) { return fired > 0L ? (int) Math.max(0L, (System.currentTimeMillis() - fired) / 1000L) : 0; }
    private static boolean isHome(android.content.Context c) { return home.isEmpty() || home.equals(c.getPackageName()); }

    // ------------------------------------------------------------------ 0.108.0
    /** Review B: true when the result card must not open now because something new is on in this copy (a reading runs, the 5 s countdown runs or a shared start is armed: NewLookActivity.leadPullHold).
     *  The card stays closed (a toast says where the result is) and the run's "Cuff reading now?" is not put on top of the new reading either (its pending timer is cancelled; the new reading asks its own).
     *  Logs LEAD_RESULT_HELD. Main thread. */
    private static boolean held(NewLookActivity a, android.content.Context app, String lr, String self, long tri, boolean[] asked, Runnable ask) {
        boolean busy = false;
        try { busy = a.leadPullHold(); } catch (Throwable ignored) { }
        if (!busy) return false;
        boolean dropped = !asked[0];
        asked[0] = true;
        if (afterWait == ask) { ui().removeCallbacks(ask); afterWait = null; }
        try { LeadLink.log(app, "LEAD_RESULT_HELD run=" + lr + " copy=" + self + " tri_at=" + tri + " why=busy cuff=" + (dropped ? "dropped" : "none")); } catch (Throwable ignored) { }
        try { a.toast(LeadPage.RESULT_WHERE); } catch (Throwable ignored) { }
        return true;
    }
    /** True while a contact-timed run records here: the page's lift-stop must not end it (the run waits for contact up to its cap). */
    static boolean holdsLift() { return CONTACT_TIMED && st.active(); }
    /** How long after the shared start a copy of a run may record: the cap when contact-timed, the run length otherwise (the watching copy's limit). */
    static long watchMs() { return (CONTACT_TIMED ? capS(armStopS) : armStopS) * 1000L; }
    /** The run's own stop: the page stops the reading (stop reason 4, note stop=lead) and why is kept for lead_stop_why; nothing when the page did not stop it (already stopping). */
    private static void stopFor(EcgPage pg, String why, boolean live) {
        if (pg == null || !stopWhy.isEmpty()) return;
        String text = "fixed".equals(why) ? "" : LeadCue.stopText(why, letter, role, contactMs, stopS * 1000L, capS(stopS), live);
        stopWhy = why;      // set first: the STOP press can run end() before leadStop returns
        boolean acted = false;
        try { acted = "fixed".equals(why) ? pg.leadStop(stopS) : pg.leadStopSay(text); } finally { if (!acted) stopWhy = ""; }
    }
    /** The other straps of the run (launched by this home copy) whose newest status says they still record: "C", "BC" or "". */
    static String stillRecording(String lr, String self, long tri, String launchedLetters) {
        StringBuilder sb = new StringBuilder();
        if (tri <= 0L || launchedLetters == null) return "";
        String others = TriGo.without(TriGo.straps(lr), self);
        for (int i = 0; i < others.length(); i++) {
            String l = String.valueOf(others.charAt(i));
            if (!launchedLetters.contains(l)) continue;
            LeadText.Peer p = LeadLink.peer(l, tri);
            if (p != null && ("recording".equals(p.state) || "contact_lost".equals(p.state))) sb.append(l);
        }
        return sb.toString();
    }

    /** Own contact once a second: 0 = fine, 1 = lost (2 s or more of lead-off frames after contact had been made), 2 = no contact yet (2 s or more and never on). LEAD_CONTACT on lost / back; one buzz per loss in front. */
    private static int contactTick(NewLookActivity a, long now, boolean live, long el) {
        if (firstContactMs == 0L && Live500.everOn) firstContactMs = now;
        int open = live ? Live500.openRun : 0;
        boolean off = live && open >= 2;
        if (off && Live500.everOn && !lostNow) {
            lostNow = true; losses++;
            LeadLink.log(a, "LEAD_CONTACT copy=" + letter + " state=lost el_s=" + Math.max(0L, el / 1000L) + " open_s=" + open + " run=" + run);
            if (a.inFront()) buzz(a, 1);
        } else if (lostNow && live && open == 0) {
            lostNow = false;
            LeadLink.log(a, "LEAD_CONTACT copy=" + letter + " state=back el_s=" + Math.max(0L, el / 1000L) + " run=" + run);
        }
        if (lostNow) return 1;
        if (off && !Live500.everOn && el >= 3000L) { if (!noneBuzzed) { noneBuzzed = true; if (a.inFront()) buzz(a, 1); } return 2; }      // no contact yet 3 s after the start (not counted as a loss; lead_contact_s says when it came)
        return 0;
    }

    /** The lines of the other straps of a run in the home copy (one per strap, LeadText.peerLine), with one buzz when another strap's contact is lost (once per loss). launchedLetters = the copies this copy launched
     *  (null = not known): a strap of the run outside it is not installed here. Also used by the copy that only watches a run (NewLookActivity, TRI_GO_OBSERVE). */
    static String peerLines(NewLookActivity a, String lr, String self, long tri, long fireMs, long now, String launchedLetters, boolean buzzOk) {
        StringBuilder sb = new StringBuilder();
        String others = TriGo.without(TriGo.straps(lr), self);
        for (int i = 0; i < others.length(); i++) {
            String l = String.valueOf(others.charAt(i));
            LeadText.Peer p = LeadLink.peer(l, tri);
            String line;
            if (p == null && launchedLetters != null && !launchedLetters.contains(l)) line = l + " \u00b7 " + TriGo.appName(l) + " is not installed";
            else line = LeadText.peerLine(l, TriGo.role(lr, l), p, now, now - fireMs);
            try { if (CONTACT_TIMED && p != null && ("recording".equals(p.state) || "contact_lost".equals(p.state)) && now - p.rxMs <= LeadText.STALE_MS) { int cs = LeadLink.contactS(l, tri); if (cs >= 0) line += "  \u00b7  " + LeadCue.peerContact(cs, armStopS); } } catch (Throwable ignored) { }      // 0.108.0
            if (LeadText.peerLost(p, now)) { if (peerLost.add(l) && buzzOk) buzz(a, 1); }      // once per loss
            else if (p != null && now - p.rxMs <= LeadText.STALE_MS) peerLost.remove(l);      // a fresh status with contact: the next loss buzzes again
            sb.append(sb.length() > 0 ? "\n" : "").append(line);
        }
        return sb.toString();
    }
    /** A copy that starts watching a run forgets the lost contacts of an earlier one. */
    static void peersReset() { peerLost.clear(); }

    /** A short buzz of the phone's own vibrator (about 150 ms; pulses 2 = a double buzz). Never throws. */
    static void buzz(android.content.Context c, int pulses) {
        try {
            android.os.Vibrator v = (android.os.Vibrator) c.getSystemService(android.content.Context.VIBRATOR_SERVICE);
            if (v == null || !v.hasVibrator()) return;
            v.vibrate(android.os.VibrationEffect.createWaveform(pulses >= 2 ? new long[] { 0, 150, 120, 150 } : new long[] { 0, 150 }, -1));
        } catch (Throwable ignored) { }
    }

    /** The run's own settings in this copy for its 2 minutes: live raw on (ecg_liveraw_mode 1), near-live tail on, the 500 Hz view on, the H10 off, the strap position of its role (the chest: unchanged).
     *  The user's own values are kept once (lead_saved_*, lead_saved_ms); a second arm before they were put back keeps the first ones. */
    static void forceSettings(NewLookActivity a, String lr) {
        try {
            android.content.SharedPreferences pr = a.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE);
            String me = TriGo.suffix(a.getPackageName()), pos = TriGo.positionFor(TriGo.role(lr, me));
            long now = System.currentTimeMillis();
            android.content.SharedPreferences.Editor e = pr.edit();
            if (pr.getLong(SAVED_MS, 0L) <= 0L) e.putInt("lead_saved_liveraw", pr.getInt("ecg_liveraw_mode", 1)).putBoolean("lead_saved_tail", pr.getBoolean("ecg_tail", true)).putBoolean("lead_saved_view500", pr.getBoolean("ecg_view500", true))
                    .putBoolean("lead_saved_h10", pr.getBoolean("h10_with_reading", false)).putString("lead_saved_pos", pr.getString("position_tag", ""));
            StringBuilder ch = new StringBuilder();
            if (pr.getInt("ecg_liveraw_mode", 1) != 1) ch.append(",ecg_liveraw_mode");
            if (!pr.getBoolean("ecg_tail", true)) ch.append(",ecg_tail");
            if (!pr.getBoolean("ecg_view500", true)) ch.append(",ecg_view500");
            if (pr.getBoolean("h10_with_reading", false)) ch.append(",h10_with_reading");
            if (!pos.isEmpty() && !pos.equals(pr.getString("position_tag", ""))) ch.append(",position_tag");
            e.putInt("ecg_liveraw_mode", 1).putBoolean("ecg_tail", true).putBoolean("ecg_view500", true).putBoolean("h10_with_reading", false).putLong(SAVED_MS, now);
            if (!pos.isEmpty()) e.putString("position_tag", pos);
            e.apply();
            if (!pos.isEmpty()) a.positionTag = pos;
            a.leadSettingsChanged();
            LeadLink.log(a, "LEAD_SETTINGS forced=" + (ch.length() == 0 ? "none" : ch.substring(1)) + " run=" + lr + " copy=" + me + " pos=" + (pos.isEmpty() ? "unchanged" : pos.replace(' ', '_')));
            LeadH10Auto.armed(a, lr, armAt);      // 0.151.0 H10AUTO: copy A only, after the switch is kept; never delays the start
        } catch (Throwable ignored) { }
    }

    /** Puts the user's own values back (nothing when none are kept). a = the screen whose position tag follows (null = none). */
    static void restoreSettings(android.content.Context c, NewLookActivity a, String why) {
        LeadClip.want(null);      // a start that was cancelled or dropped, or a run that ended: its short plan goes with it      // 0.155.0 CHEST3
        try {
            android.content.SharedPreferences pr = c.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE);
            long saved = pr.getLong(SAVED_MS, 0L); if (saved <= 0L) return;
            String pos = pr.getString("lead_saved_pos", "");
            pr.edit().putInt("ecg_liveraw_mode", pr.getInt("lead_saved_liveraw", 1)).putBoolean("ecg_tail", pr.getBoolean("lead_saved_tail", true)).putBoolean("ecg_view500", pr.getBoolean("lead_saved_view500", true))
                    .putBoolean("h10_with_reading", pr.getBoolean("lead_saved_h10", false)).putString("position_tag", pos)
                    .remove("lead_saved_liveraw").remove("lead_saved_tail").remove("lead_saved_view500").remove("lead_saved_h10").remove("lead_saved_pos").remove(SAVED_MS).apply();
            if (a != null) { a.positionTag = pos; a.leadSettingsChanged(); }
            LeadLink.log(c, "LEAD_SETTINGS restored why=" + why + " held_s=" + Math.max(0L, (System.currentTimeMillis() - saved) / 1000L) + " copy=" + TriGo.suffix(c.getPackageName()));
        } catch (Throwable ignored) { }
    }
    /** App start: values kept for longer than RESTORE_AFTER_MS belong to a run that never ended here (crash, force stop): put them back. */
    static void restoreIfStale(NewLookActivity a) {
        try { long saved = a.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE).getLong(SAVED_MS, 0L); if (saved > 0L && System.currentTimeMillis() - saved > RESTORE_AFTER_MS) restoreSettings(a, a, "stale"); } catch (Throwable ignored) { }
    }
    /** A reading ended that was not the run's: the kept values go back unless a shared start is still waiting here. */
    private static void restoreIfIdle(NewLookActivity a) { try { if (!armPending(System.currentTimeMillis())) restoreSettings(a, a, "end"); } catch (Throwable ignored) { } }

    private static void toast(final NewLookActivity a, final String s) { ui().post(new Runnable() { @Override public void run() { try { if (!a.isFinishing() && !a.isDestroyed()) a.toast(s); } catch (Throwable ignored) { } } }); }
}
