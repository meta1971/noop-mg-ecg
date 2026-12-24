package com.noop.mgecg;

// FILE VERSION 0.153.0 (24 Dec 2026): (BODYREC) NEW. 'RECORD MY MOVEMENTS': a recording with the phone in his pocket, no page open. Copy A keeps the plan (which devices, until when) and asks each chosen copy by
//   BODY_CTRL 'rec' (the existing receiver and signature permission); each copy starts its own existing timed raw motion capture (MainActivity.rawCaptureStart), stops it at the agreed end or on 'rec_stop'
//   (rawCaptureStop) and answers with BODY_REC. No frames are broadcast, there are no beats; one strap's trouble never touches the others. No strap command in this file.
//   Both sides keep what they need in prefs (body_rec), so a killed app goes on: the capture itself is kept by RawCapture and MainActivity, its early end by check() at the next logger alarm, message or tick.
//   A capture he started in Settings is used and never stopped. The belt: switched on when chosen and off at the end only when this recording switched it on (as BodyLink's rule; the two hand it to each other).
//   A live 3D session during it uses the running capture. NOT RUN ON A DEVICE.

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

import java.util.Calendar;
import java.util.Map;
import java.util.TimeZone;
import java.util.TreeMap;

final class BodyRec {
    private BodyRec() { }

    static final String REPLY = "com.noop.mgecg.action.BODY_REC", PREFS = "body_rec", WEAR_PREFS = "body_tune", WEAR = "wear";
    private static final long TICK_MS = 15000L;

    private static Context app; private static Handler H;
    private static Handler h() { if (H == null) H = new Handler(Looper.getMainLooper()); return H; }
    private static void at(Context c) { Context a = c.getApplicationContext(); app = a != null ? a : c; h(); }
    private static SharedPreferences p() { return app.getSharedPreferences(PREFS, Context.MODE_PRIVATE); }
    private static String letter() { return LeadLink.letter(app); }
    static boolean copyA() { return !CopyB.B && !CopyB.H; }
    private static void log(String s) { LeadLink.log(app, "BODY_REC " + s); }
    private static boolean nightNow(long now) { Calendar k = Calendar.getInstance(); k.setTimeInMillis(now); return BodyLinkRule.night(k.get(Calendar.HOUR_OF_DAY)); }
    private static boolean readingNow(long now) { return BodyLinkRule.reading(MainActivity.busy151(now)); }

    // ================================================================== one copy's own capture
    private static long waitSid; private static int waits; private static long waitUntil; private static int waitMin;      // a start that waits for the last stop

    /** True when the intent was one of ours. Main thread. */
    static boolean receive(Context c, Intent in) {
        if (c == null || in == null || BuildConfig.COPY_H) return false; at(c); long now = System.currentTimeMillis();
        if (REPLY.equals(in.getAction())) { if (copyA()) onReply(in, now); return true; }
        String op = in.getStringExtra("op"); if (op == null || !BodyLink.CTRL.equals(in.getAction()) || !op.startsWith("rec")) return false;
        long s = in.getLongExtra("session", 0L);
        if ("rec".equals(op)) devStart(s, now, in.getIntExtra("min", 30), in.getLongExtra("until", 0L));
        else if ("rec_stop".equals(op)) { if (waitSid > 0L && s >= waitSid) { waitSid = 0L; H.removeCallbacks(WAIT); devRefuse(s, "stopped", BodyRecRule.W_BY_HAND); } else if (p().getLong("d_sid", 0L) > 0L && s >= p().getLong("d_sid", 0L)) devEnd(BodyRecRule.W_BY_HAND); else answer(s, "stopped", BodyRecRule.W_BY_HAND); }
        else if ("rec_ask".equals(op)) { check(app); devSay(); }
        return true;
    }

    private static void devRefuse(long s, String state, String why) { p().edit().putLong("d_ended", s).putString("d_state", state).putString("d_why", why).apply(); log("start session=" + s + " " + state + " why=" + why); answer(s, state, why); }

    private static void devStart(long s, long now, int min, long until) {
        long sid = p().getLong("d_sid", 0L);
        if (s == sid && sid > 0L || s == waitSid && s > 0L) { devSay(); return; }
        if (BodyLinkRule.late(s, p().getLong("d_ended", 0L), now)) { answer(s, "refused", BodyLinkRule.W_LATE); return; }
        if (readingNow(now)) { devRefuse(s, "refused", RawCapture.refusalText(RawCapture.READING)); return; }
        if (nightNow(now)) { devRefuse(s, "refused", BodyLinkRule.W_NIGHT); return; }
        waitSid = s; waitMin = min; waitUntil = until; waits = 0; H.removeCallbacks(WAIT); devOpen();
    }
    private static final Runnable WAIT = new Runnable() { @Override public void run() { try { if (waitSid > 0L) devOpen(); } catch (Throwable t) { log("start failed " + t); } } };

    private static void devOpen() {
        long now = System.currentTimeMillis(), s = waitSid;
        if (readingNow(now)) { waitSid = 0L; devRefuse(s, "refused", RawCapture.refusalText(RawCapture.READING)); return; }
        if (waits < 20 && BodyLink.givesWay()) { waits++; H.postDelayed(WAIT, 1000L); if (waits == 1) answer(s, "wait", ""); return; }      // the live body's own 30-minute capture ends first
        long w = BodyLinkRule.waitStart(RawCapture.stopSent(app), RawCapture.stopMs(app), now);
        if (w > 0L) { H.postDelayed(WAIT, w); answer(s, "wait", ""); return; }
        waitSid = 0L;
        long end = Math.min(waitUntil > now ? waitUntil : now + waitMin * 60000L, BodyRecRule.evening(now, TimeZone.getDefault()));
        if (end - now < BodyRecRule.SHORTEST_MS) { devRefuse(s, "refused", BodyRecRule.W_NEAR); return; }
        int min = BodyRecRule.length(end - now), r = MainActivity.rawCaptureStart(app, min);
        boolean ok = r == RawCapture.OK, runs = ok || r == RawCapture.ALREADY && RawCapture.running(app, now);
        if (!runs) { devRefuse(s, r == RawCapture.NOT_CONNECTED ? "no_strap" : "refused", RawCapture.refusalText(r)); return; }
        long st = RawCapture.startMs(app), own = ok || st == p().getLong("d_own", 0L) ? st : 0L;
        end = Math.min(end, now + RawCapture.remainingMs(app, now));
        p().edit().putLong("d_sid", s).putLong("d_own", own).putLong("d_until", end).putLong("d_open", now).commit();
        log("start session=" + s + " capture=" + (ok ? "started" : own > 0L ? "goes on" : "his own") + " min=" + min + " left_min=" + (end - now) / 60000L);
        arm(end - now); devSay();
    }

    private static final Runnable CHECK = new Runnable() { @Override public void run() { try { check(app); } catch (Throwable ignored) { } } };
    private static void arm(long ms) { H.removeCallbacks(CHECK); H.postDelayed(CHECK, Math.max(1000L, ms)); }

    /** From the logger alarm (any thread). */
    static void alarm(Context c) { try { if (BuildConfig.COPY_H) return; at(c); H.post(CHECK); } catch (Throwable ignored) { } }

    /** The agreed end, also when the app was killed in between; and copy A's plan. Main thread. */
    static void check(Context c) {
        at(c); long now = System.currentTimeMillis(), sid = p().getLong("d_sid", 0L);
        if (sid > 0L) {
            long until = p().getLong("d_until", 0L), own = p().getLong("d_own", 0L);
            boolean runs = RawCapture.running(app, now) && (own <= 0L || RawCapture.startMs(app) == own);
            if (now >= until) devEnd(BodyRecRule.W_OVER); else if (!runs) devEnd(BodyRecRule.W_ELSE); else arm(until - now);
        } else if (p().getLong("d_stop", 0L) > 0L) devStopOwn();
        if (copyA()) planTick(now);
    }

    private static void devEnd(String why) {
        long s = p().getLong("d_sid", 0L), own = p().getLong("d_own", 0L);
        p().edit().putLong("d_sid", 0L).putLong("d_own", 0L).putLong("d_ended", s).putString("d_state", "stopped").putString("d_why", why).putLong("d_stop", own).commit();
        log("end session=" + s + " why=" + why); answer(s, "stopped", why); devStopOwn();
    }
    private static final Runnable STOP = new Runnable() { @Override public void run() { try { devStopOwn(); } catch (Throwable ignored) { } } };
    /** Our capture is stopped by the existing Stop; in a reading that is refused and tried again. A live body that uses it takes it over. */
    private static void devStopOwn() {
        long now = System.currentTimeMillis(), own = p().getLong("d_stop", 0L); H.removeCallbacks(STOP); if (own <= 0L) return;
        if (RawCapture.startMs(app) != own || !RawCapture.running(app, now) || BodyLink.takes(own)) { p().edit().putLong("d_stop", 0L).apply(); return; }
        long w = BodyLinkRule.waitStop(own, now); if (w > 0L) { H.postDelayed(STOP, w); return; }
        int r = MainActivity.rawCaptureStop(app); if (r == RawCapture.READING) { H.postDelayed(STOP, 15000L); return; }
        p().edit().putLong("d_stop", 0L).apply(); log("capture stopped r=" + r);
    }

    /** The answer to anyone who asks: what this copy's recording does now. */
    private static void devSay() {
        long now = System.currentTimeMillis(), s = p().getLong("d_sid", 0L);
        if (waitSid > 0L) { answer(waitSid, "wait", ""); return; }
        if (s <= 0L) { answer(p().getLong("d_ended", 0L), p().getString("d_state", "stopped"), p().getString("d_why", "")); return; }
        String st = readingNow(now) ? "paused" : LiveMotion.fresh(now) || now - p().getLong("d_open", 0L) < 10000L ? "recording" : "silent";
        answer(s, st, "");
    }
    private static void answer(long s, String state, String why) {
        long now = System.currentTimeMillis(); LiveHr.Sample x = LiveHr.latest(); boolean worn = x != null && x.hr > 0 && now - x.ms < 15000L && now >= x.ms;
        try {
            app.sendBroadcast(new Intent(REPLY).setComponent(new ComponentName(TriGo.PKGS[0], LeadLink.RECEIVER)).addFlags(Intent.FLAG_RECEIVER_FOREGROUND).putExtra("letter", letter()).putExtra("session", s).putExtra("state", state).putExtra("why", why)
                    .putExtra("until", p().getLong("d_until", 0L)).putExtra("wrist", worn ? "worn" : linked() ? "on" : "off"), LeadLink.PERM);
        } catch (Throwable ignored) { }
    }

    private static boolean linked() { try { return MainActivity.linkState(app).level == LinkState.GOOD; } catch (Throwable t) { return false; } }

    // ================================================================== copy A: the plan
    /** What the copies last said about their strap: "worn" / "on" / "off", for the ticks of the dialog. */
    static final Map<String, String> wrist = new TreeMap<String, String>();
    private static int beltNo, lentNo, beltWaits;      // memory only: the belt's recording ends with the process

    static boolean active(long now) { return p().getLong("p_until", 0L) > now; }
    static long until() { return p().getLong("p_until", 0L); }
    static String wear() { return p().getString("p_wear", ""); }
    static void init(Context c) { at(c); }
    /** What he wore last (shared with the live body's page, another process: read fresh). */
    @SuppressWarnings("deprecation") private static SharedPreferences shared() { return app.getSharedPreferences(WEAR_PREFS, Context.MODE_MULTI_PROCESS); }
    static String remembered() { return BodyRecRule.clean(shared().getString(WEAR, BodyRecRule.FIRST)); }
    private static void remember(String w) { SharedPreferences s = shared(); if (!w.equals(s.getString(WEAR, ""))) s.edit().putString(WEAR, w).commit(); }

    static boolean installed(String l) { try { app.getPackageManager().getPackageInfo(TriGo.PKGS["ABC".indexOf(l)], 0); return true; } catch (Throwable t) { return false; } }
    private static void send(String l, String op, long sid, int min, long until) {
        try {
            app.sendBroadcast(new Intent(BodyLink.CTRL).setComponent(new ComponentName(TriGo.PKGS["ABC".indexOf(l)], LeadLink.RECEIVER)).addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES | Intent.FLAG_RECEIVER_FOREGROUND)
                    .putExtra("op", op).putExtra("session", sid).putExtra("min", min).putExtra("until", until).putExtra("wear", l), LeadLink.PERM);
        } catch (Throwable t) { log("send " + op + " to " + l + " " + t); }
    }
    /** Every copy that is here is asked how its strap is. */
    static void ask() { for (String l : new String[] { "A", "B", "C" }) if (installed(l)) send(l, "rec_ask", 0L, 0, 0L); }

    static Map<String, BodyRecRule.Dev> devs() {
        Map<String, BodyRecRule.Dev> m = new TreeMap<String, BodyRecRule.Dev>(); String w = wear();
        for (int i = 0; i < w.length(); i++) { String l = w.substring(i, i + 1); m.put(l, "H".equals(l) ? belt() : new BodyRecRule.Dev(p().getString("st_" + l, ""), p().getString("why_" + l, ""), p().getLong("ask_" + l, 0L))); }
        return m;
    }

    /** START, or START again with another set while it runs: only what is new is started, only what is gone is stopped; the end stays. */
    static void start(String chosen, int min) {
        long now = System.currentTimeMillis(); String w = BodyRecRule.clean(chosen), was = active(now) ? wear() : ""; if (w.isEmpty()) { stopAll(); return; }
        long until = was.isEmpty() ? BodyRecRule.until(now, min, TimeZone.getDefault()) : until(); remember(w);
        p().edit().putString("p_wear", w).putLong("p_until", until).commit(); log("plan wear=" + w + " was=" + was + " left_min=" + (until - now) / 60000L);
        String gone = BodyRecRule.minus(was, w), fresh = BodyRecRule.minus(w, was);
        for (int i = 0; i < gone.length(); i++) one(gone.substring(i, i + 1), false, now); for (int i = 0; i < fresh.length(); i++) one(fresh.substring(i, i + 1), true, now);
        tick();
    }
    static void retry(String l) { long now = System.currentTimeMillis(); if (active(now) && wear().contains(l)) one(l, true, now); }
    static void stopAll() { long now = System.currentTimeMillis(); String w = wear(); p().edit().putString("p_wear", "").putLong("p_until", 0L).commit(); log("plan stopped by hand"); for (int i = 0; i < w.length(); i++) one(w.substring(i, i + 1), false, now); }

    private static void one(String l, boolean on, long now) {
        if ("H".equals(l)) { if (on) { beltWaits = 0; lentNo = PolarH10.wanted && (PolarH10.starts == NewLookActivity.h10ReadingNo || LeadH10Auto.holds()) ? PolarH10.starts : 0; beltStart(); } else beltEnd(); return; }
        if (!on) { send(l, "rec_stop", now, 0, 0L); return; }
        boolean here = installed(l); p().edit().putString("st_" + l, here ? "" : "refused").putString("why_" + l, here ? "" : BodyRecRule.W_NOT_HERE).putLong("ask_" + l, now).putLong("sid_" + l, now).commit();
        if (here) send(l, "rec", now, BodyRecRule.length(until() - now), until());
    }

    private static void onReply(Intent in, long now) {
        String l = in.getStringExtra("letter"), st = in.getStringExtra("state"), why = in.getStringExtra("why"); if (l == null || l.length() != 1 || "ABC".indexOf(l) < 0 || st == null) return;
        String wr = in.getStringExtra("wrist"); if (wr != null) wrist.put(l, wr);
        if (!active(now) || !wear().contains(l)) return; long s = in.getLongExtra("session", 0L), mine = p().getLong("sid_" + l, 0L);
        if (s != mine) { if (s > mine || BodyRecRule.runs(st) || p().getString("st_" + l, "").isEmpty() || BodyRecRule.failed(p().getString("st_" + l, ""))) return; why = BodyRecRule.W_ELSE; }      // an old answer; a copy that no longer knows our recording has stopped
        p().edit().putString("st_" + l, st).putString("why_" + l, why == null ? "" : why).putLong("ask_" + l, now).apply();
    }

    private static final Runnable TICK = new Runnable() { @Override public void run() { try { planTick(System.currentTimeMillis()); } catch (Throwable ignored) { } } };
    private static void tick() { H.removeCallbacks(TICK); H.postDelayed(TICK, TICK_MS); }
    private static void planTick(long now) {
        long u = until(); if (u <= 0L) return;
        if (now >= u) { log("plan over"); beltEnd(); p().edit().putString("p_wear", "").putLong("p_until", 0L).commit(); return; }
        if (wear().contains("H") && !PolarH10.wanted && beltWaits == 0 && (lentNo != 0 || beltNo == 0 && p().getBoolean("b_own", false))) { lentNo = 0; log("the belt went off: on again"); beltStart(); }      // a reading switched its own off, or the app was started again
        H.removeCallbacks(TICK); H.postDelayed(TICK, Math.min(TICK_MS, u - now + 50L));
    }

    // ------------------------------------------------------------------ the belt
    static boolean beltOurs() { return beltNo != 0 && PolarH10.wanted && PolarH10.starts == beltNo; }
    /** He keeps it on, or stops it, himself. */
    static void beltHis() { beltNo = 0; lentNo = 0; beltWaits = 0; if (H != null) H.removeCallbacks(BELT); if (app != null) p().edit().putBoolean("b_own", false).apply(); }
    private static final Runnable BELT = new Runnable() { @Override public void run() { try { if (active(System.currentTimeMillis()) && wear().contains("H")) beltStart(); } catch (Throwable ignored) { } } };
    private static void beltStart() {
        H.removeCallbacks(BELT);
        if (PolarH10.wanted) { beltWaits = 0; if (BodyLink.beltOurs()) { BodyLink.beltKeep(); own(); } return; }      // the live body's own recording is taken over
        if (!H10Control.essentialMissing(app).isEmpty()) { beltWaits = 0; return; }
        if (beltWaits < 3 && PolarH10.status().startsWith("stopping")) { beltWaits++; H.postDelayed(BELT, 1000L); return; }
        beltWaits = 0; int was = PolarH10.starts; H10Control.start(app); if (PolarH10.starts != was) { own(); log("belt started here"); }
    }
    private static void own() { beltNo = PolarH10.starts; p().edit().putBoolean("b_own", true).apply(); }
    private static void beltEnd() { H.removeCallbacks(BELT); beltWaits = 0; lentNo = 0; boolean o = beltOurs(); beltNo = 0; p().edit().putBoolean("b_own", false).apply(); if (o) BodyLink.beltTake(app); }      // off now, or after the live body / the reading that uses it
    private static BodyRecRule.Dev belt() {
        if (!PolarH10.wanted) { if (beltWaits > 0) return new BodyRecRule.Dev("ready", "", 0L); if (!H10Control.essentialMissing(app).isEmpty()) return new BodyRecRule.Dev("refused", BodyLinkRule.W_H10_PERM, 0L);
            String s = PolarH10.status(); int nl = s.indexOf('\n'); if (nl >= 0) s = s.substring(0, nl); return new BodyRecRule.Dev("stopped", s.startsWith("STOPPED: ") ? s.substring(9) : "off.", 0L); }
        long age = PolarH10.lastDataAgeMs(); if (age < 0L) return new BodyRecRule.Dev("ready", "", 0L);
        return new BodyRecRule.Dev(age > H10Control.FRESH_MS ? "silent" : "recording", "", 0L);
    }

    // ------------------------------------------------------------------ marks
    /** The devices that record now, for a mark. */
    static String recording(long now) { if (!active(now)) return ""; StringBuilder b = new StringBuilder(); for (Map.Entry<String, BodyRecRule.Dev> e : devs().entrySet()) if ("recording".equals(e.getValue().state)) b.append(e.getKey()); return b.toString(); }
    private static long lastId;
    static BodyMarks.Mark mark(String name, String kind, long ref, int agoMin) {
        long now = System.currentTimeMillis(), id = Math.max(now, lastId + 1L); lastId = id; String l = BodyMarks.line(id, now - agoMin * 60000L, name, kind, ref, agoMin, recording(now));
        if (!BodyMarks.add(app.getFilesDir(), now, l)) return null; MainActivity.appLog("CAPTURE_MARK " + l); return BodyMarks.parse(l);
    }
    static java.util.List<BodyMarks.Mark> marks() { return BodyMarks.standing(BodyMarks.read(app.getFilesDir(), System.currentTimeMillis())); }
}
