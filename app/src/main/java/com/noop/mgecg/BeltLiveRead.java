package com.noop.mgecg;

// FILE VERSION 0.155.0 (25 Dec 2026): (BELTLIVE) NEW. The phone side of BeltLive: follows the csv files the H10 recorder is writing (BeltTail, read only), keeps the marked moments (BeltMoment) and works out what the
//   page shows. It runs from the logger service's existing one-minute tick, so moments are found with the page closed; an open page asks every 0.13 s, and with the buzz switched on it asks every 5 s. After a
//   restart of the app what was recorded since the last look (24 hours at most) is gone through once. No Bluetooth call, no strap command, no database, no file deleted. Copy A and H only (they run the belt).
//   With 'H10 ECG files: only during readings' an open page keeps the ECG files going as every ECG screen does (PolarH10.keepEcgFor); closed, there is no ECG to look at in that setting.
//   NOT RUN ON A DEVICE.

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.HandlerThread;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

final class BeltLiveRead {
    private BeltLiveRead() {}
    static final String PREFS = "belt_live";
    static final Object LOCK = new Object();                    // guards the engine
    static BeltLive eng = new BeltLive();
    private static Handler h; static volatile boolean page; private static boolean oldDone;
    private static int sess; private static long from, stampNow; private static BeltTail ecg, acc; private static long seenAt; private static boolean closed = true;
    private static double[] up; private static boolean upAsked; private static long learnAt;

    static synchronized Handler thread() { if (h == null) { HandlerThread t = new HandlerThread("belt-live", android.os.Process.THREAD_PRIORITY_BACKGROUND); t.start(); h = new Handler(t.getLooper()); } return h; }
    static SharedPreferences p(Context c) { return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE); }
    static boolean buzz(Context c) { return p(c).getBoolean("buzz", false); }
    static void setBuzz(Context c, boolean on) { p(c).edit().putBoolean("buzz", on).apply(); if (on) tick(c); }

    /** From the logger service's minute. Returns at once. */
    static void tick(Context c) {
        if (CopyB.B || page) return; final Context app = c.getApplicationContext(); final Handler t = thread(); t.removeCallbacksAndMessages(LOCK);
        t.postAtTime(new Runnable() { @Override public void run() {
            try { pump(app); if (!oldDone) { oldDone = true; final long since = p(app).getLong("seen", 0L), stop = sess != 0 ? from / 1000L - 1 : Long.MAX_VALUE; Thread b = new Thread(new Runnable() { @Override public void run() { try { before(app, stop, since); } catch (Throwable ignored) { } } }, "belt-live-before"); b.setPriority(Thread.MIN_PRIORITY); b.start(); } } catch (Throwable ignored) { }
            if (!page && buzz(app) && PolarH10.wanted) t.postAtTime(this, LOCK, android.os.SystemClock.uptimeMillis() + 5000L);
        } }, LOCK, android.os.SystemClock.uptimeMillis());
    }

    /** Takes in everything written since the last call. On the belt-live thread. */
    static void pump(Context app) throws java.io.IOException {
        File dir = app.getExternalFilesDir(null); if (dir == null) return; boolean on = PolarH10.wanted && PolarH10.recordToFile;
        if (on && PolarH10.starts != sess && PolarH10.startMs != from) {      // the recorder raises the number just before the time: both must be new
            if (sess != 0) { drain(app, dir, false); finish(); write(app); }
            synchronized (LOCK) { eng = new BeltLive(); eng.out = new Keep(app, 0L); } sess = PolarH10.starts; from = PolarH10.startMs; stampNow = from / 1000L - 1; ecg = acc = null; closed = false;
        }
        if (sess == 0 || !on && closed) return; drain(app, dir, on);      // stopped and gone through: no folder listing any more
        if (!on && !closed) finish();
        write(app);
        long now = System.currentTimeMillis(); if (oldDone && Math.abs(now - seenAt) > 60000L && ecg != null && ecg.lastPhone > 0) { seenAt = now; p(app).edit().putLong("seen", ecg.lastPhone - 300000L).apply(); }      // 5 minutes back: a moment still waiting for its last minute is found again after a restart
        if (Math.abs(now - learnAt) > 60000L) { learnAt = now; learn(app); }
    }
    private static void finish() { closed = true; synchronized (LOCK) { eng.cut(); } }

    private static long grownAt, grownTo;
    private static void drain(Context app, File dir, boolean on) throws java.io.IOException {
        for (int i = 0; i < 4000; i++) {
            if (ecg == null) { if (!next(dir, on)) return; }
            if (acc == null) { String q = ecg.f.getName().replace("h10_ecg_", "h10_acc_"); File a = new File(dir, q); if (a.isFile()) acc = new BeltTail(a, true); }
            if (!on) { ecg.ended = true; if (acc != null) acc.ended = true; } boolean more = false; synchronized (LOCK) { if (acc != null) more = acc.pump(eng, from); more |= ecg.pump(eng, from); }
            if (more) continue; long t = android.os.SystemClock.uptimeMillis(); if (ecg.pos != grownTo) { grownTo = ecg.pos; grownAt = t; } if (on && page && t - grownAt < 1000L) return;      // it grows: the recorder need not be asked
            String cur = on ? H10Control.fileOf(PolarH10.status()) : ""; if (on && cur.isEmpty() || cur.equals(ecg.f.getName())) return;
            if (!ecg.ended) { ecg.ended = true; if (acc != null) acc.ended = true; continue; }      // a newer file is being written: the end of this one is taken as it is
            File was = ecg.f; if (!next(dir, on) || ecg.f.equals(was)) return;
        }
    }
    /** The next ECG file of this session after the one at hand. */
    private static boolean next(File dir, boolean on) {
        if (on && ecg == null && H10Control.fileOf(PolarH10.status()).isEmpty()) return false; String[] l = dir.list(); if (l == null) return false; long b = Long.MAX_VALUE; String n = null;
        for (String f : l) { long s = H10Slice.stamp(f); if (s > stampNow && s < b) { b = s; n = f; } }
        if (n == null) return false; stampNow = b; ecg = new BeltTail(new File(dir, n), false); acc = null; return true;
    }

    /** What was recorded before this start of the app and never looked at: the last 24 hours at most, moments only, once. */
    private static void before(Context app, long stop, long since) throws Exception {
        File dir = app.getExternalFilesDir(null); long now = System.currentTimeMillis(), seen = Math.max(since, now - 86400000L); String[] l = dir == null ? null : dir.list(); if (l == null) return;
        List<Long> s = new ArrayList<Long>(); for (String f : l) { long q = H10Slice.stamp(f); if (q > 0 && q >= seen / 1000L - 1860 && q <= stop && new File(dir, f).lastModified() > seen) s.add(q); } Collections.sort(s); if (s.isEmpty()) return;
        BeltLive g = new BeltLive(); Keep k = new Keep(app, seen); k.src = g; g.out = k; long last = 0;
        for (long q : s) {
            String n = "h10_ecg_" + q + ".csv", an = "h10_acc_" + q + ".csv"; BeltTail e = new BeltTail(new File(dir, n), false), a = new File(dir, an).isFile() ? new BeltTail(new File(dir, an), true) : null; boolean more = true;
            while (more) { e.ended = true; if (a != null) a.ended = true; more = a != null && a.pump(g, seen - 120000L); more |= e.pump(g, seen - 120000L); Thread.sleep(3); }
            last = Math.max(last, e.lastPhone);
        }
        g.cut(); if (last > p(app).getLong("seen", 0L)) p(app).edit().putLong("seen", last).apply();
    }

    // ------------------------------------------------------------------ the moments
    private static final List<Object[]> ready = new ArrayList<Object[]>();      // cut out under the lock, written outside it (belt-live thread only)
    private static void write(Context app) {
        for (Object[] q : ready) try { BeltMoment m = (BeltMoment) q[0]; BeltLive.Event e = (BeltLive.Event) q[1]; if (!e.word.isEmpty()) m.word = e.word; keep(app, m, false); e.ms = m.whenMs; } catch (Throwable ignored) { }
        ready.clear();
    }
    private static final class Keep implements BeltLive.Out {
        final Context app; final long after; BeltLive src; Keep(Context app, long after) { this.app = app; this.after = after; }
        @Override public void hint(BeltLive.Event e) { if (after == 0L && buzz(app) && Math.abs(System.currentTimeMillis() - e.ms) < 90000L) shake(app); }
        @Override public void done(BeltLive.Event e) { if (e.ms <= after) return; try { BeltMoment m = BeltMoment.of(after == 0L ? eng : src, e); if (after != 0L) keep(app, m, true); else ready.add(new Object[] {m, e}); } catch (Throwable ignored) { } }
    }
    private static void shake(Context c) {
        try { android.os.Vibrator v = (android.os.Vibrator) c.getSystemService(Context.VIBRATOR_SERVICE); if (v != null && v.hasVibrator()) v.vibrate(android.os.VibrationEffect.createWaveform(new long[] {0, 250, 150, 250}, -1), new android.media.AudioAttributes.Builder().setUsage(android.media.AudioAttributes.USAGE_NOTIFICATION).build()); } catch (Throwable ignored) { }
    }
    /** Writes the moment beside the recorder's files. At most BeltMoment.A_DAY found ones in 24 hours; his own marks always. A moment kept already stays as it is. */
    private static void keep(Context app, BeltMoment m, boolean again) throws java.io.IOException {
        File dir = app.getExternalFilesDir(null); if (dir == null || m.v.length < 130) return; File f = new File(dir, BeltMoment.name(m.whenMs)); if (m.kind != BeltLive.MARK && (f.exists() || full(dir, m.whenMs / 1000L, again))) return;
        while (f.exists()) { m.whenMs += 1000L; f = new File(dir, BeltMoment.name(m.whenMs)); } write(f, m);
    }
    /** Kept already (the phone's time of a moment can differ by a second when it is read again), or 40 around that day. */
    private static boolean full(File dir, long s, boolean again) { int c = 0; String[] l = dir.list(); if (l != null) for (String n : l) { long d = Math.abs(BeltMoment.stamp(n) - s); if (again && d <= 3) return true; if (d < 43200L) c++; } return c >= BeltMoment.A_DAY; }
    private static void write(File f, BeltMoment m) throws java.io.IOException { File t = new File(f.getPath() + ".tmp"); FileOutputStream o = new FileOutputStream(t); try { o.write(m.save().getBytes(StandardCharsets.UTF_8)); } finally { o.close(); } if (!t.renameTo(f)) throw new java.io.IOException("not kept"); }

    /** The newest moments, newest first. */
    static List<BeltMoment> list(Context app, int most) {
        List<BeltMoment> o = new ArrayList<BeltMoment>(); File dir = app.getExternalFilesDir(null); String[] l = dir == null ? null : dir.list(); if (l == null) return o; List<Long> s = new ArrayList<Long>(); for (String n : l) { long q = BeltMoment.stamp(n); if (q > 0) s.add(q); } Collections.sort(s, Collections.reverseOrder());
        for (long q : s) { if (o.size() >= most) break; try { FileInputStream in = new FileInputStream(new File(dir, BeltMoment.name(q * 1000L))); try { BeltMoment m = BeltMoment.load(new String(ArchiveRead.readAll(in), StandardCharsets.UTF_8)); if (m != null) o.add(m); } finally { in.close(); } } catch (Exception ignored) { } }
        return o;
    }

    // ------------------------------------------------------------------ what the page shows
    /** The belt's fit (which way is up): learnt from walking in the last half hour, else the last learnt one, else a night's of the last 3 days. */
    private static void learn(Context app) {
        List<Object[]> l; synchronized (LOCK) { l = eng.accKept(); } ChestAcc c = BeltLive.chest(l, 1800); ChestAcc.Frame f = c == null ? null : c.learn();
        if (f != null && f.up != null && f.front != null) { up = f.up; p(app).edit().putString("up", String.format(Locale.US, "%.6f,%.6f,%.6f", up[0], up[1], up[2])).putLong("up_ms", System.currentTimeMillis()).apply(); return; }
        if (up != null || upAsked) return; upAsked = true;
        try { if (System.currentTimeMillis() - p(app).getLong("up_ms", 0L) < NightChest.KEEP_S * 1000L) { String[] q = p(app).getString("up", "").split(","); if (q.length == 3) { up = new double[] {Double.parseDouble(q[0]), Double.parseDouble(q[1]), Double.parseDouble(q[2])}; return; } } NightChest.Night n = NightChest.keptFor(NightChestCard.cached(app), System.currentTimeMillis() / 1000L); if (n != null) up = n.up; } catch (Throwable ignored) { }
    }
    static String lie(int k) { switch (k) { case ChestAcc.BACK: return "Lying, on your back"; case ChestAcc.FRONT: return "Lying, on your front"; case ChestAcc.LEFT: return "Lying, left side"; case ChestAcc.RIGHT: return "Lying, right side"; case ChestAcc.UPRIGHT: return "Upright"; default: return ""; } }

    private static double breath = Double.NaN; private static long breathAt;
    /** On the belt-live thread, about twice a second while the page is open. */
    static BeltLiveArt.Data data(Context app) {
        BeltLiveArt.Data d = new BeltLiveArt.Data(); long now = System.currentTimeMillis(), age = PolarH10.wanted ? PolarH10.lastDataAgeMs() : -1L; d.buzz = buzz(app); List<Object[]> c = null;
        synchronized (LOCK) {
            BeltLive g = eng; boolean on = PolarH10.wanted; d.state = g.count() > 0 && on ? g.state(age) : BeltLive.WAIT;
            if (!on) d.why = "The belt is off"; else if (!PolarH10.recordToFile) d.why = "Preview only, press RECORD";
            if (on && d.why.isEmpty() && age >= 0 && age <= 4000) d.hr = g.rate(); int[] q = g.last(60); d.early60 = q[1]; d.marked60 = q[2]; d.early = (int) g.allEarly; d.marked = (int) g.allEvents;
            if (g.count() > 0 && !Double.isNaN(g.startT)) d.since = new java.text.SimpleDateFormat("HH:mm", Locale.UK).format(new java.util.Date(g.wall(g.startT)));
            BeltLive.Event o = g.openRun(); d.fast = o != null && on; if (d.fast) d.fastRate = (int) Math.round(o.rate);
            double[] r = g.hrv(); if (r != null) { d.hrv = r[0]; d.hrvAge = (int) r[2]; d.blind = r[3] > 0; } int[] n = new int[1]; d.beat = g.average(60, n); d.beatN = n[0];
            double[] l = g.lean(); d.lie = l == null ? g.moving() ? "Moving" : "" : lie(ChestAcc.position(l, up == null ? null : ChestAcc.frameOf(up)));
            if (now - breathAt > 10000L) { breathAt = now; c = g.accKept(); }
            if (g.waiting() > 0) d.note = "A moment is being kept. It is here a minute after it ends.";
        }
        if (breathAt == now) breath = BeltLive.breath(BeltLive.chest(c, 302)); d.breath = age >= 0 && age <= 4000 ? breath : Double.NaN;
        return d;
    }
    /** His mark; null when the belt sends nothing. */
    static BeltLive.Event mark() { synchronized (LOCK) { long age = PolarH10.wanted ? PolarH10.lastDataAgeMs() : -1L; return closed || age < 0 || age > 4000L ? null : eng.mark(""); } }
    static void word(final Context app, final BeltLive.Event e, final String w) {
        synchronized (LOCK) { e.word = BeltMoment.clean(w); }
        thread().post(new Runnable() { @Override public void run() { try { File f = new File(app.getExternalFilesDir(null), BeltMoment.name(e.ms)); if (!f.isFile()) return; FileInputStream in = new FileInputStream(f); BeltMoment m; try { m = BeltMoment.load(new String(ArchiveRead.readAll(in), StandardCharsets.UTF_8)); } finally { in.close(); } if (m != null && m.kind == BeltLive.MARK) { m.word = e.word; write(f, m); } } catch (Exception ignored) { } } });
    }
}
