package com.noop.mgecg;

// FILE VERSION 0.153.0 (24 Dec 2026): (BODYLINK) NEW. THE FRAMES FOR THE LIVE 3D BODY. The page (BodyActivity, copy A, its own process) sends BODY_CTRL start / beat / stop to copies A, B and C (LeadLinkReceiver, the
//   signature permission); each copy starts the existing timed raw motion capture (MainActivity.rawCaptureStart, 30 min, all its refusals) and, only while a session is on, passes every live motion frame on,
//   untouched, as a BODY_LIVE broadcast to copy A. Copy A also passes on the H10's movement frames and heart rate.
//   (BELT) WEAR: 'start' names what he wears (extra wear, "ABC" when left out); a device not worn is not asked, not started, not passed on and not mentioned. THE BELT: a START with H worn (or belt_on) starts the H10 through
//   H10Control when it is not on; the session's end (or belt_off) stops it only while it is still that same recording (PolarH10.starts). A belt he or a reading started is never stopped from here, and ours is not
//   switched off while a reading or a lead run uses it (H10AUTO finds it on and leaves it alone): it goes off after. Which START is ours lives in memory only: if the app dies the recording dies with it.
//   NO STRAP COMMAND IS IN THIS FILE: it calls rawCaptureStart and rawCaptureStop and nothing else that sends. With no session the frame path does one volatile read (on).
//   No beat for 30 s: nothing is sent; for 2 min: the session ends and its capture is stopped. A reading or an armed lead run ends it at once (the reading wins). Never at night, never from an old
//   broadcast, never in copy H. A capture he started himself in Settings is used while it runs and is never stopped from here. Nothing is stored but two numbers (prefs body_link) and log lines.
//   NOT RUN ON A DEVICE: the broadcast's own cost and delay (the counts are logged as BODY_LINK end).

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;

import java.util.Calendar;
import java.util.concurrent.atomic.AtomicInteger;

final class BodyLink {
    private BodyLink() { }

    static final String LIVE = "com.noop.mgecg.action.BODY_LIVE", CTRL = "com.noop.mgecg.action.BODY_CTRL", PREFS = "body_link";
    static final int QUEUE = 20;
    private static final long TICK_MS = 5000L;

    /** The one thing the frame path reads when no session is on. */
    static volatile boolean on;

    // the frame path (Bluetooth threads)
    private static volatile Handler tx; private static volatile long until, strapMs, chestMs; private static volatile boolean strapSeen, chestSeen;
    private static final AtomicInteger waiting = new AtomicInteger(), sent = new AtomicInteger(), dropped = new AtomicInteger();
    private static volatile long sendNs, sendMaxNs; private static long hrMs;      // the sending thread only

    // the main thread only
    private static Context app; private static HandlerThread thread; private static Handler H; private static Runnable starting;
    private static long sid, openMs, beatMs; private static boolean strap; private static String strapState = "", strapWhy = "", chestState = "", chestWhy = "", wear = "ABCH", ended = BodyLinkRule.W_NONE; private static long endedSid;

    private static volatile boolean strapWorn, beltWorn;
    // the belt, main thread: beltNo = the number of the START made here (0 = none is ours); lentNo = the recording a reading or lead run started that this session uses
    private static int beltNo, lentNo, beltWaits; private static long beltSid, beltAt, beltDataAt; private static boolean beltTried;

    private static Handler h() { if (H == null) H = new Handler(Looper.getMainLooper()); return H; }
    private static SharedPreferences p() { return app.getSharedPreferences(PREFS, Context.MODE_PRIVATE); }
    private static String letter() { return LeadLink.letter(app); }
    private static boolean copyA() { return !CopyB.B && !CopyB.H; }

    // ------------------------------------------------------------------ the frame path: never blocks, never throws
    /** One live R21 frame, exactly as it came (Bluetooth thread). */
    static void r21(byte[] f) {
        try {
            long now = System.currentTimeMillis(); if (!on || !strapWorn || now >= until) return;
            strapMs = now; if (!strapSeen) { strapSeen = true; h2().post(SEEN); }
            put("", "R21", f, 0L, 0, now);
        } catch (Throwable ignored) { }
    }

    /** One H10 movement frame, exactly as it came, with its sensor time. */
    static void acc(byte[] f, long tns) {
        try {
            long now = System.currentTimeMillis(); if (!on || !beltWorn || now >= until) return;
            chestMs = now; if (!chestSeen) { chestSeen = true; h2().post(SEEN); }
            put("H", "ACC", f, tns, 0, now);
        } catch (Throwable ignored) { }
    }

    /** The H10's heart rate. */
    static void hr(int bpm) {
        try { long now = System.currentTimeMillis(); if (on && beltWorn && now < until && bpm > 0) put("H", "HR", null, 0L, bpm, now); } catch (Throwable ignored) { }
    }

    private static Handler h2() { return H; }      // made before 'on' is set

    private static void put(final String letter, final String kind, byte[] f, final long tns, final int bpm, final long rx) {
        Handler t = tx; if (t == null) return;
        if (waiting.get() >= QUEUE) { dropped.incrementAndGet(); return; }      // a phone that cannot keep up loses frames, it never queues them
        final byte[] copy = f == null ? null : f.clone();
        waiting.incrementAndGet();
        boolean ok = false;
        try { ok = t.post(new Runnable() { @Override public void run() { waiting.decrementAndGet(); send(letter, kind, copy, tns, bpm, rx); } }); } finally { if (!ok) waiting.decrementAndGet(); }
    }

    /** The sending thread. The strap's own heart rate goes with its motion frames (LiveHr keeps the newest), so the strap's heart-rate path needs no hook. */
    private static void send(String letter, String kind, byte[] f, long tns, int bpm, long rx) {
        try {
            if (!on) return;
            long t0 = System.nanoTime(); Context c = app; String l = letter.isEmpty() ? letter() : letter;
            Intent it = live(l, kind, rx);
            if (f != null) it.putExtra("f", f);
            if ("ACC".equals(kind)) it.putExtra("tns", tns);
            if ("HR".equals(kind)) it.putExtra("hr", bpm);
            c.sendBroadcast(it, LeadLink.PERM); sent.incrementAndGet();
            if ("R21".equals(kind)) {
                LiveHr.Sample s = LiveHr.latest();
                if (s != null && s.ms != hrMs && s.hr > 0 && rx - s.ms < 5000L) { hrMs = s.ms; c.sendBroadcast(live(l, "HR", s.ms).putExtra("hr", s.hr), LeadLink.PERM); }
            }
            long ns = System.nanoTime() - t0; sendNs += ns; if (ns > sendMaxNs) sendMaxNs = ns;
        } catch (Throwable ignored) { }
    }

    /** To copy A only, to a receiver that runs now (it never wakes anything), in the foreground queue. */
    private static Intent live(String letter, String kind, long rx) {
        return new Intent(LIVE).setPackage(TriGo.PKGS[0]).addFlags(Intent.FLAG_RECEIVER_REGISTERED_ONLY | Intent.FLAG_RECEIVER_FOREGROUND).putExtra("letter", letter).putExtra("kind", kind).putExtra("rx_ms", rx);
    }

    // ------------------------------------------------------------------ the control (main thread)
    /** LeadLinkReceiver hands every intent over; only BODY_CTRL is taken. */
    static void receive(Context c, Intent in) {
        if (BodyRec.receive(c, in)) return;      // the recording's own messages
        if (c == null || in == null || !CTRL.equals(in.getAction()) || BuildConfig.COPY_H) return;
        Context a = c.getApplicationContext(); app = a != null ? a : c;
        String op = in.getStringExtra("op"); long s = in.getLongExtra("session", 0L), now = System.currentTimeMillis(); String w = in.getStringExtra("wear");
        if ("note".equals(op)) { String t = in.getStringExtra("text"); if (t != null && copyA()) MainActivity.appLog("CAPTURE_NOTE " + t.replace('\n', ' ').replace('\r', ' ')); return; }      // the times of a teaching or a test: a CAPTURE_ line goes out with the key lines of every export
        if (w != null && !w.isEmpty() && !w.contains(letter()) && !(copyA() && w.contains("H"))) { if (on && s >= sid) end(BodyLinkRule.W_STOP); return; }      // not worn: not asked, no answer
        if ("start".equals(op)) start(s, now, w == null || w.isEmpty() ? BodyRecRule.FIRST : w); else if ("beat".equals(op)) beat(s, now); else if ("stop".equals(op)) stop(s);
        else if (!copyA()) return;
        else if ("belt_on".equals(op)) beltOn(s, now); else if ("belt_off".equals(op)) { if (!on || s >= sid) { beltWaits = 0; h().removeCallbacks(BELT); lentNo = 0; beltDone(); if (on) look(); else state("H", "stopped", BodyLinkRule.W_STOP); } }
    }

    private static boolean nightNow(long now) { Calendar k = Calendar.getInstance(); k.setTimeInMillis(now); return BodyLinkRule.night(k.get(Calendar.HOUR_OF_DAY)); }
    private static boolean readingNow(long now) { return BodyLinkRule.reading(MainActivity.busy151(now)); }

    private static void start(final long s, long now, final String w) {
        if (on && s == sid) { beatMs = now; until = now + BodyLinkRule.HOLD_MS; say(); return; }      // the same tap twice
        if (starting != null) return;      // one start waits already
        if (BodyLinkRule.late(s, p().getLong("ended", 0L), now)) { no(w, "refused", BodyLinkRule.W_LATE); return; }
        if (readingNow(now)) { refuse(s, w, RawCapture.refusalText(RawCapture.READING)); return; }
        if (nightNow(now)) { refuse(s, w, BodyLinkRule.W_NIGHT); return; }
        long ms = !w.contains(letter()) ? 0L : BodyLinkRule.waitStart(RawCapture.stopSent(app), RawCapture.stopMs(app), now);
        if (ms > 0L) { starting = new Runnable() { @Override public void run() { starting = null; try { open(s, w); } catch (Throwable t) { log("start failed " + t); } } }; h().postDelayed(starting, ms); return; }
        open(s, w);
    }

    /** An answer for what is worn here. */
    private static void no(String w, String state, String why) { if (w.contains(letter())) state(letter(), state, why); if (copyA() && w.contains("H")) state("H", state, why); }

    private static void refuse(long s, String w, String why) {
        p().edit().putLong("ended", s).apply();
        log("start refused session=" + s + " why=" + why); no(w, "refused", why);
    }

    private static void open(long s, String w) {
        long now = System.currentTimeMillis(); boolean mine = w.contains(letter()), belt = copyA() && w.contains("H");
        if (readingNow(now)) { refuse(s, w, RawCapture.refusalText(RawCapture.READING)); return; }
        int r = mine ? MainActivity.rawCaptureStart(app, BodyLinkRule.MINUTES) : -1;
        boolean runs = r == RawCapture.OK || r == RawCapture.ALREADY && RawCapture.running(app, now);
        if (r == RawCapture.OK) p().edit().putLong("own", RawCapture.startMs(app)).commit();
        if (!runs && !belt) {
            if (r == RawCapture.NOT_CONNECTED) { p().edit().putLong("ended", s).apply(); log("start session=" + s + " no_strap"); state(letter(), "no_strap", RawCapture.refusalText(r)); } else refuse(s, w, RawCapture.refusalText(r));
            return;
        }
        begin(s, now, runs, w);
        if (belt) { lentNo = PolarH10.wanted && (PolarH10.starts == NewLookActivity.h10ReadingNo || LeadH10Auto.holds()) ? PolarH10.starts : 0; beltStart(s); chest(now); }
        if (mine && !runs) { strapState = r == RawCapture.NOT_CONNECTED ? "no_strap" : "refused"; strapWhy = RawCapture.refusalText(r); }      // copy A: the chest belt may still send
        log("start session=" + s + " wear=" + w + (mine ? " capture=" + (r == RawCapture.OK ? "started" : runs ? "was running" : "refused " + r) + " state=" + strapState : "") + (belt ? " H=" + chestState + " belt=" + (beltOurs() ? "started here" : lentNo > 0 ? "of a reading" : PolarH10.wanted ? "was on" : "off") : ""));
        say();
    }

    /** The session is on (the capture runs, or copy A has only the chest belt). */
    private static void begin(long s, long now, boolean runs, String w) {
        if (thread != null) thread.quitSafely();
        h(); sid = s; openMs = now; beatMs = now; strap = runs; strapMs = now; chestMs = now; strapSeen = false; chestSeen = false;
        waiting.set(0); sent.set(0); dropped.set(0); sendNs = 0L; sendMaxNs = 0L;
        wear = w; strapWorn = w.contains(letter()); beltWorn = copyA() && w.contains("H"); lentNo = 0; beltTried = false; beltDataAt = 0L; p().edit().putString("wear", w).apply();
        strapState = strapWorn ? "ready" : ""; strapWhy = runs ? BodyLinkRule.left(RawCapture.remainingMs(app, now)) : "";
        chestState = ""; chestWhy = ""; if (beltWorn) chest(now); else beltDone();
        thread = new HandlerThread("body-link"); thread.start(); tx = new Handler(thread.getLooper());
        until = now + BodyLinkRule.HOLD_MS; on = true;
        H.removeCallbacks(TICK); H.postDelayed(TICK, TICK_MS);
    }

    /** What the chest belt does now, for its STATE. */
    private static void chest(long now) {
        long age = PolarH10.wanted ? PolarH10.lastDataAgeMs() : -1L; if (age < 0L) { beltDataAt = 0L; chestSeen = false; } else if (beltDataAt == 0L) beltDataAt = now;
        if (!PolarH10.wanted) {
            String st = beltTried ? PolarH10.status() : ""; int nl = st.indexOf('\n'); if (nl >= 0) st = st.substring(0, nl);
            if (beltWaits > 0) { chestState = "ready"; chestWhy = BodyLinkRule.W_H10_LOOK; }
            else if (!beltTried && !H10Control.essentialMissing(app).isEmpty()) { chestState = "refused"; chestWhy = BodyLinkRule.W_H10_PERM; }
            else { chestState = "no_strap"; chestWhy = st.startsWith("STOPPED: ") ? st.substring(9) : BodyLinkRule.W_H10_OFF; }
        }
        else if (age < 0L) { chestState = "ready"; chestWhy = BodyLinkRule.W_H10_LOOK; }
        else if (chestSeen && now - chestMs < BodyLinkRule.SILENT_MS) { chestState = "streaming"; chestWhy = ""; }
        else if (now - Math.max(chestMs, beltDataAt) < BodyLinkRule.SILENT_MS) { if (!"no_strap".equals(chestState)) { chestState = "ready"; chestWhy = ""; } }
        else { chestState = "no_strap"; chestWhy = PolarH10.accPref(app) ? BodyLinkRule.W_H10_SILENT : BodyLinkRule.W_H10_ACC; chestSeen = false; }
    }

    // ------------------------------------------------------------------ the belt (copy A, main thread)
    /** True while the H10 records because the live body started it. */
    static boolean beltOurs() { return beltNo != 0 && PolarH10.wanted && PolarH10.starts == beltNo; }
    /** He wants it on for himself: from now on it is his recording. */
    static void beltKeep() { if (beltOurs()) log("belt kept on by hand"); beltNo = 0; if (H != null) H.removeCallbacks(BELT_OFF); BodyRec.beltHis(); }
    /** He stops it himself: the session does not switch it on again. */
    static void beltByHand() { beltNo = 0; lentNo = 0; beltWaits = 0; if (H != null) { H.removeCallbacks(BELT); H.removeCallbacks(BELT_OFF); } BodyRec.beltHis(); }
    /** A recording ends that had switched the belt on: off now, after a reading that uses it, or with the live session that is on. */
    static void beltTake(Context c) { if (app == null) { Context a = c.getApplicationContext(); app = a != null ? a : c; } if (!PolarH10.wanted) return; beltNo = PolarH10.starts; beltSid = 0L; if (!on || !beltWorn) beltDone(); }

    private static void beltOn(long s, long now) {
        if (!(on && s == sid) && BodyLinkRule.late(s, p().getLong("ended", 0L), now)) { state("H", "refused", BodyLinkRule.W_LATE); return; }
        if (readingNow(now)) { state("H", "refused", RawCapture.refusalText(RawCapture.READING)); return; }
        if (nightNow(now)) { state("H", "refused", BodyLinkRule.W_NIGHT); return; }
        if (on && !beltWorn) { beltWorn = true; if (wear.indexOf('H') < 0) wear += "H"; p().edit().putString("wear", wear).apply(); }
        beltStart(s); chest(now); state("H", chestState, chestWhy);
    }

    /** Starts the H10 for session s when it is not on. A recording that is just closing gets up to 2 s first (its last step would close the new one too). */
    private static void beltStart(long s) {
        h().removeCallbacks(BELT_OFF); H.removeCallbacks(BELT); beltSid = s; beltAt = System.currentTimeMillis();
        if (PolarH10.wanted) { beltWaits = 0; if (beltOurs() && !on) H.postDelayed(BELT_OFF, TICK_MS); return; }
        if (!H10Control.essentialMissing(app).isEmpty()) { beltWaits = 0; log("belt refused: permission"); return; }
        if (beltWaits < 3 && PolarH10.status().startsWith("stopping")) { beltWaits++; H.postDelayed(BELT, 1000L); return; }
        beltWaits = 0; beltTried = true; int was = PolarH10.starts; H10Control.start(app);
        if (PolarH10.wanted && PolarH10.starts != was) { beltNo = PolarH10.starts; log("belt started here session=" + s); if (!on) H.postDelayed(BELT_OFF, TICK_MS); }
    }
    private static final Runnable BELT = new Runnable() { @Override public void run() { try { beltStart(beltSid); look(); } catch (Throwable ignored) { } } };

    /** Our recording is no longer needed: off now, or once the reading or lead run that uses it is over. Anyone else's recording: nothing. */
    private static void beltDone() {
        h().removeCallbacks(BELT_OFF); if (beltNo == 0) return; if (!beltOurs()) { beltNo = 0; return; }
        long now = System.currentTimeMillis();
        if (readingNow(now) || PolarH10.ecgUntilMs > now || LeadH10Auto.uses(now)) { beltSid = 0L; H.postDelayed(BELT_OFF, TICK_MS); return; }
        beltNo = 0; H10Control.stop(app); log("belt stopped: this session had started it");
    }
    /** With no session on: a belt that waits for the page (belt_on before START) goes off when the page is gone, one that waits for a reading goes off after it. */
    private static final Runnable BELT_OFF = new Runnable() { @Override public void run() { try {
        if (on) return; long d = System.currentTimeMillis() - beltAt;
        if (beltSid > 0L && starting != null || beltSid > 0L && d >= 0L && d < BodyLinkRule.END_MS) { H.postDelayed(BELT_OFF, TICK_MS); return; }
        beltDone();
    } catch (Throwable ignored) { } } };

    private static void strapNow(long now) {
        if (!strap && !strapSeen) return;      // no capture of this session, and nothing comes
        if (strapSeen && now - strapMs < BodyLinkRule.SILENT_MS) { strapState = "streaming"; strapWhy = ""; }
        else if (now - strapMs >= BodyLinkRule.SILENT_MS) { strapState = "no_strap"; strapWhy = BodyLinkRule.W_SILENT; strapSeen = false; }
    }

    private static final Runnable SEEN = new Runnable() { @Override public void run() { try { look(); } catch (Throwable ignored) { } } };
    /** Both states looked at again; a STATE goes out only for one that changed. */
    private static void look() {
        if (!on) return;
        long now = System.currentTimeMillis(); String a = strapState, b = chestState;
        if (now < until) { if (strapWorn) strapNow(now); if (beltWorn) { if (lentNo != 0 && !PolarH10.wanted) { lentNo = 0; log("the reading's belt went off"); beltStart(sid); } chest(now); } }      // held back: the frames are not looked at, so they are not called missing either
        else { strapMs = now; chestMs = now; }
        if (!a.equals(strapState)) state(letter(), strapState, strapWhy);
        if (!b.equals(chestState)) state("H", chestState, chestWhy);
    }

    private static final Runnable TICK = new Runnable() { @Override public void run() { try { tick(); } catch (Throwable t) { log("tick failed " + t); if (on) end(BodyLinkRule.W_NONE); } } };
    private static void tick() {
        if (!on) return;
        long now = System.currentTimeMillis();
        String why = BodyLinkRule.end(openMs, beatMs, now, readingNow(now), nightNow(now), strap, RawCapture.running(app, now));
        if (!why.isEmpty()) { end(why); return; }
        look(); H.postDelayed(TICK, TICK_MS);
    }

    private static void beat(long s, long now) {
        if (starting != null) return;
        if (on && s == sid) { beatMs = now; until = now + BodyLinkRule.HOLD_MS; say(); return; }
        if (on) return;      // an older page
        if (s == beltSid && beltOurs()) { beltAt = now; return; }      // the page still puts things on
        // the app was started again in the middle of a session: its capture still runs, so the frames go on; a beat never starts a capture
        if (s > p().getLong("ended", 0L) && s <= now && RawCapture.running(app, now) && !readingNow(now) && !nightNow(now) && p().getString("wear", BodyRecRule.FIRST).contains(letter())) { begin(s, now, true, p().getString("wear", BodyRecRule.FIRST)); log("session=" + s + " taken up again"); say(); return; }
        state(letter(), "stopped", s == endedSid ? ended : BodyLinkRule.W_NONE);      // a page that beats on hears why it ended
    }

    private static void stop(long s) {
        if (on && s < sid) return;      // an older page
        if (starting != null) { h().removeCallbacks(starting); starting = null; }
        if (on) { end(BodyLinkRule.W_STOP); return; }
        if (s > p().getLong("ended", 0L)) p().edit().putLong("ended", s).apply();
        state(letter(), "stopped", BodyLinkRule.W_STOP); stopOwn(); beltDone();
    }

    private static void end(String why) {
        on = false; until = 0L; H.removeCallbacks(TICK); tx = null; if (thread != null) thread.quitSafely(); thread = null;
        p().edit().putLong("ended", sid).apply(); int n = sent.get();
        log("end session=" + sid + " s=" + (System.currentTimeMillis() - openMs) / 1000L + " sent=" + n + " dropped=" + dropped.get() + " send_us_mean=" + (n == 0 ? 0 : sendNs / 1000L / n) + " max=" + sendMaxNs / 1000L + " why=" + why);
        endedSid = sid; ended = why; sid = 0L; strapState = ""; chestState = ""; beltWaits = 0; lentNo = 0; H.removeCallbacks(BELT);
        if (strapWorn) state(letter(), "stopped", why); if (beltWorn) state("H", "stopped", why);
        stopOwn(); beltDone();
    }

    /** A recording is about to start here: the session's own 30-minute capture ends first. True while it still runs. A capture that is not the session's is no hindrance. */
    static boolean givesWay() {
        if (app == null) return false; long own = p().getLong("own", 0L); if (own <= 0L || RawCapture.startMs(app) != own || !RawCapture.running(app, System.currentTimeMillis())) return false;
        if (on) end(BodyRecRule.W_REC); else stopOwn();
        return p().getLong("own", 0L) > 0L;
    }
    /** A recording ends whose capture this session uses: the session keeps it and stops it at its own end. */
    static boolean takes(long own) { if (!on || !strapWorn || !strap) return false; p().edit().putLong("own", own).commit(); return true; }

    private static final Runnable STOP = new Runnable() { @Override public void run() { try { stopOwn(); } catch (Throwable ignored) { } } };
    /** The capture this session started is stopped by the existing Stop; one he started himself is left alone. In a reading the Stop is refused: tried again every 15 s (its planned end stops it in any case). */
    private static void stopOwn() {
        long now = System.currentTimeMillis(), own = p().getLong("own", 0L);
        h().removeCallbacks(STOP);
        if (own <= 0L || on) return;
        if (RawCapture.startMs(app) != own || !RawCapture.running(app, now)) { p().edit().putLong("own", 0L).apply(); return; }
        long w = BodyLinkRule.waitStop(own, now);
        if (w > 0L) { H.postDelayed(STOP, w); return; }
        int r = MainActivity.rawCaptureStop(app);
        if (r == RawCapture.READING) { H.postDelayed(STOP, 15000L); return; }
        p().edit().putLong("own", 0L).apply(); log("capture stopped r=" + r);
    }

    private static void say() { state(letter(), strapState, strapWhy); state("H", chestState, chestWhy); }

    private static void state(String letter, String state, String why) {
        if (state.isEmpty()) return;
        try { app.sendBroadcast(live(letter, "STATE", System.currentTimeMillis()).putExtra("state", state).putExtra("why", why), LeadLink.PERM); } catch (Throwable ignored) { }
    }
    private static void log(String s) { LeadLink.log(app, "BODY_LINK " + s); }
}
