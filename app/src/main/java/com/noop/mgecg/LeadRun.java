package com.noop.mgecg;

import android.os.Handler;
import android.os.Looper;

import java.io.File;
import java.lang.ref.WeakReference;
import java.nio.file.Files;
import java.util.List;
import java.util.Locale;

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
    // the running lead reading
    private static String run = "", letter = "", role = "", home = "", problem = "";
    private static long triAt, startMs, stopAtMs; private static int stopS; private static int checks;
    private static Runnable stopper, afterWait;
    private static WeakReference<EcgPage> pageRef = new WeakReference<>(null);

    static void arm(long at, int stopSeconds, String homePkg) { armAt = at; armStopS = TriGo.stopS(stopSeconds); armHome = homePkg == null ? "" : homePkg; firedMs = 0L; }
    static int armedStopS() { return armStopS; }
    static void fired(long now) { firedMs = now; }
    static boolean active() { return st.active(); }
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
            stopAtMs = fire + stopS * 1000L; firedMs = fire; st.begin(lr, readingStartMs, stopAtMs); pageRef = new WeakReference<>(page);
            File d = page.dir(); long ss = startMs / 1000L;
            ReadingNotes.put(d, ss, "lead_stop_s", String.valueOf(stopS)); ReadingNotes.put(d, ss, "lead_tri_at", String.valueOf(triAt)); ReadingNotes.put(d, ss, "lead_home", TriGo.suffix(home));
            if (stopper != null) ui().removeCallbacks(stopper);
            stopper = new Runnable() { @Override public void run() { try { EcgPage pg = pageRef.get(); if (pg != null && st.stopDue(pg.readingStartMs(), System.currentTimeMillis(), true)) pg.leadStop(stopS); } catch (Throwable ignored) { } } };      // only the page of this run's own reading, held weakly
            ui().postDelayed(stopper, Math.max(1000L, stopAtMs - now));
            LeadLink.log(a, "LEAD_RUN_BEGIN run=" + run + " copy=" + letter + " lead=" + SixLead.leadOf(role) + " tri_at=" + triAt + " fire_ms=" + fire + " stop_s=" + stopS + " home=" + TriGo.suffix(home));
            page.simCue(LeadText.cue(run, letter, role, stopAtMs - now, ""));
        } catch (Throwable e) { clear(); }
    }

    /** Once a second while the reading runs (EcgPage.update). live = live raw frames are arriving. */
    static void tick(NewLookActivity a, EcgPage page, long now, boolean live) {
        if (!active()) return;
        if (!st.owns(page.readingStartMs())) { clear(); return; }      // a run left over from an earlier reading (its page was destroyed before end()): this reading is an ordinary one
        try {
            long el = now - firedMs;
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
            page.simCue(LeadText.cue(run, letter, role, stopAtMs - now, problem));
            if (st.stopDue(page.readingStartMs(), now, false)) page.leadStop(stopS);      // the timer did not run: stop from the tick
        } catch (Throwable ignored) { }
    }

    /** The reading stopped (EcgPage.finishReading). Builds, stores and sends the packet off the main thread; the home copy then opens the result card.
     *  after = the page's "Cuff reading now?" (null = none owed). Returns true when this call took it over: it then runs once, from the dismiss of the result card, at once when there is no packet, or after
     *  AFTER_WAIT_MS when no card has opened by then (the card is then not opened on top of it). False = not a lead run of this reading, or not the home copy: the page asks at once, as for every other reading. */
    static boolean end(final NewLookActivity a, final File d, final long startSec, final Runnable after) {
        if (!active()) return false;
        if (startMs / 1000L != startSec) { clear(); return false; }      // a run left over from an earlier reading
        final String fRun = run, fLetter = letter, fRole = role, fHome = home; final long fTri = triAt, fStart = startMs;
        clear();
        final android.content.Context app = a.getApplicationContext();
        if (!LeadText.used(fRole)) { LeadLink.log(app, "LEAD_PACKET_SKIPPED run=" + fRun + " copy=" + fLetter + " role=not_used"); ReadingNotes.put(d, startSec, "lead_packet", "0"); return false; }      // this strap has no lead in the run: nothing to send
        final boolean isHome = fHome.isEmpty() || fHome.equals(app.getPackageName());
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
                    p = LeadBeat.build(fr, fRun, fLetter, fRole, fTri, fStart);
                }
                if (p == null) { LeadLink.log(app, "LEAD_PACKET_BUILT ok=0 run=" + fRun + " copy=" + fLetter + " why=" + LeadBeat.why); ReadingNotes.put(d, startSec, "lead_packet", "0"); ReadingNotes.put(d, startSec, "lead_packet_why", LeadBeat.why); toast(a, "Lead run: no packet from this strap (" + LeadBeat.why + ")."); ui().post(ask); return; }
                boolean kept = LeadLink.keep(app, p);
                LeadLink.log(app, "LEAD_PACKET_BUILT ok=1 " + LeadBeat.line(p) + " stored=" + kept);
                ReadingNotes.put(d, startSec, "lead_sign", p.rSign > 0 ? "+1" : p.rSign < 0 ? "-1" : "0"); ReadingNotes.put(d, startSec, "lead_packet", "1"); ReadingNotes.put(d, startSec, "lead_key", p.key().replace('|', '_'));
                int exp = SixLead.expectedSign(fRun, fLetter);
                if (exp != 0 && p.rSign != 0 && exp != p.rSign) LeadLink.log(app, "LEAD_CHECK final run=" + fRun + " copy=" + fLetter + " r_sign=" + p.rSign + " r_sign_expected=" + exp + " ok=0");
                LeadLink.send(app, p);
                final String key = p.key();
                ui().post(new Runnable() { @Override public void run() {
                    try {
                        Runnable r = LeadLink.onChange; if (r != null) r.run();
                        if (!isHome || a.isFinishing() || a.isDestroyed()) return;
                        if (after != null && asked[0]) { a.toast("Lead run result is ready: tap \u201c3-lead and 6-lead run\u201d, then Result."); return; }      // the cuff question is already up: the card must not open on top of it
                        if (!LeadSheet.openResult(a, key, ask)) { ask.run(); return; }
                        if (afterWait == ask) { ui().removeCallbacks(ask); afterWait = null; }      // the card is up: the question now waits for its dismiss, not for the clock
                    } catch (Throwable ignored) { ask.run(); }
                } });
            } catch (Throwable t) { LeadLink.log(app, "LEAD_PACKET_BUILT ok=0 run=" + fRun + " copy=" + fLetter + " why=error " + t); ui().post(ask); }
        } }, "lead-packet").start();
        return !asked[0];
    }

    private static void toast(final NewLookActivity a, final String s) { ui().post(new Runnable() { @Override public void run() { try { if (!a.isFinishing() && !a.isDestroyed()) a.toast(s); } catch (Throwable ignored) { } } }); }
}
