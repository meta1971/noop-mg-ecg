package com.noop.mgecg;

// FILE VERSION 0.151.1 (23 Dec 2026): (WATCHFIX) the live check cut its oldest 5-minute window at the 6-hour edge and saved it over the complete one, so good windows were lost about 6 hours later (strap A, 16-23 Dec: 642 usable windows, 90 kept), and records that arrived more than 6 hours late were never checked (night of 21-22 Dec). Now whole windows only, from the last checked record (6 to 48 hours back); an irregular run found late still raises its note (24 hours, was 12); the stored windows are rebuilt once from the per-second records (8 days at once, the rest with Trends). The window rule, its limits and the 15-minute rule are unchanged.
// FILE VERSION 0.148.0 (21 Dec 2026): (G) IRREGULAR WATCH (agent IRW2 options 1-4): every gate kept; the rest heart-rate cap 130 -> 150; awake checks on by default (pref default only); the stale strap-B clean-share text updated (98.6 %); a second, slower 7-day confirmation (>= 2 irregular 25-min periods, the later starting >= 2 h after the earlier ends (FIX ROUND S9), at most one a day and only on a new period (FIX ROUND S2)) from the stored windows, on the status line and in the log (IRW_CONFIRM).
// FILE VERSION 0.130.0 (11 Dec 2026): (TRENDSSTALL) rhythm_win is created once per open database (ensureTable keeps the connection it last ran on), and sleepScatterNights reads every night's windows in one query (scatterOf is the pure rule); sleepScatter is its one-night form, same numbers (A748.3, A749.3).
// FILE VERSION 0.128.0 (10 Dec 2026): the 'Irregular pulse pattern' notification opens the Heart Watch page (extra NavRules.EXTRA_RING) instead of the ECG tab; it no longer sets
//   HealthActivity.pendingTab when it is POSTED (that moved the next Health screen resume to the ECG tab even when the note was never tapped). Request code 4402 and FLAG_IMMUTABLE unchanged.
//   lastAlertEnd(c): the end of the last irregular run, read from the existing pref (no new key), for the Heart Watch page's ECG button (review fix).
// FILE VERSION 0.123.0 (8 Dec 2026): (EXPORTFIX) csv(d, since, out) writes the rhythm windows straight into the export (csv(d, since) unchanged); the backfill asks MIN(ts) and MAX(ts)
//   as two sub-queries (together in one select they are a full table scan).
// FILE VERSION 0.122.0 (7 Dec 2026): (REV122) statusLine says when most rest windows were not judged (too few clean intervals: no alert then does not mean a regular rhythm);
//   the screen text names strap B's 20 % clean share and fixes the 'such seconds' sentence.
// FILE VERSION 0.122.0 (7 Dec 2026, B122E, audit AUD-ECG 1 + AUD-NIGHT 11): the rest gate's heart-rate ceiling is 130 (was 100): on the public AF database the 100 cap kept only 61 % of
//   AF windows (fast AF at rest, median 115-118 bpm, was never flagged); stillness, movement and activity gates already define rest. The pulse-signal gate is the share of the window's beat
//   intervals that come from gate-ok seconds (byte 33 high nibble 0 and pulse lock kept, b108 != -128; SL10's gate), at least GOK_MIN (was a median b108 of 20 or more, which 98-100 % of
//   locked still seconds pass, so it did nothing). b108 is still stored in rhythm_win.snr. The one-time rhythm_win backfill runs again once (key backfilled122). flags unchanged.
// FILE VERSION 0.56.0 (14 Nov 2026): a window is irregular only when the robust statistic rob (median |successive difference| / 0.6745 / mean interval) is at least 0.09 as well as nr above 0.12; a window with a high nr and a low rob (isolated early beats) is flagged with bit 16 (ectopy pattern) and is NOT irregular. Nothing else changed. flags: 1 rest, 2 irregular, 4 usable, 8 asleep, 16 ectopy pattern.
// FILE VERSION 0.50.1 (10 Nov 2026): the one-time rhythm_win backfill no longer starts after a history ingest (it slowed the opening screen); it starts when the Trends screen is opened, and waits 40 ms between 6-hour blocks.
// FILE VERSION 0.50.0 (10 Nov 2026): the rule and the alert keep the 0.30.0 behaviour and gain what the held data showed (decode log 141): a window also needs a clean pulse signal (median pulse SNR 20 or more), little movement, no activity flag, lock lost in at most 10 % of seconds and an interval median that matches the heart rate (double-counted beats); an alert whose windows ended during sleep waits until the strap says awake (or 9 hours); every window is stored in daylog.db table rhythm_win (Trends row, export mg_rhythm_screen.csv).
// FILE VERSION 0.30.0 (31 Oct 2026): irregular rhythm watch (rest gate = the strap's own STILL flag). Runs after every history ingest of the day logger. Research only, not a medical device.
// Rule (settled on the public AF database and on 24 h of this strap, see the screen text): per-second records whose pulse lock is lost or whose byte 33 high nibble
// is not 0 are dropped; beat intervals (R18 bytes 23-31, milliseconds) outside 300-2000 ms or more than 40 % from the median of the previous 11 are dropped;
// a 5-minute window with at least 100 intervals, heart rate 130 or less (100 before 0.122.0) and the strap's sleep state (byte 81 bits 4-5) STILL, sleep or up in at least 80 % of its seconds is "irregular" when RMSSD / mean interval is above 0.12;
// the alert needs 3 irregular windows in a row (15 minutes), and at most one alert per 6 hours. The alert says: take an ECG.

import android.app.Activity;
import android.app.Dialog;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import static com.noop.mgecg.HealthViews.*;

final class IrregularWatch {
    private IrregularWatch() {}

    // was: static final int WIN_S = 300, MIN_INTERVALS = 100, NEED = 3, MAX_REST_HR = 130;      // 0.122.0: was 100 (AFDB: 61 % of AF windows kept at 100, 94 % at 130)      // 0.148.0 G (was)
    static final int WIN_S = 300, MIN_INTERVALS = 100, NEED = 3, MAX_REST_HR = 150;      // 0.148.0 G: 130 -> 150 (IRW2: public AF windows 90.7 % flagged at 130, 99.1 % without the cap; both MIMIC PPG misses were fast AF at 129-147 bpm stopped by 130); every other gate kept
    static final double THR = 0.12, FILTER = 0.40, MIN_STILL = 0.80;
    private static final String PREFS = "irrwatch", CH = "irregular_watch";

    static final class Win { long start; int n; double nr, rob; int hr; boolean rest, flag, ecto; double mot = 1, lost = 1, sleep, snr = -999, medm, gok; boolean act, gate; }      // 0.122.0: gok = gate-ok interval share
    /** 0.56.0: robust companion of nr = median |successive difference| / 0.6745 / mean interval. Isolated early beats raise nr but not rob; an irregular rhythm raises both. A window counts as irregular only when rob >= ROB_MIN (held data: largest rob in 1,816 clean rest windows 0.082; synthetic AF-like variability with a 8 % spread has median 0.113; decode log 202). */
    static final double ROB_MIN = 0.09;
    static final double MOT_MAX = 0.10, LOST_MAX = 0.10, MOT_G = 0.05, CONSIST = 0.2, SLEEP_SHARE = 0.80;
    /** 0.122.0: the window's beat intervals (300-2000 ms) that come from gate-ok seconds (byte 33 high nibble 0, b108 != -128: SL10's gate), as a share of all its intervals, at least this.
     *  Replaces SNR_MIN 20 (a median b108 that 98-100 % of locked still seconds pass: AUD-NIGHT 11). SL10: gate-fail intervals sit within 10 % of 60000 / HR in 55-70 % of cases, gate-ok in 81-97 %. */
    static final double GOK_MIN = 0.80;
    static final int MIN_RECS = 270;
    /** 0.50.0: false = only windows in which the strap says asleep (state 2 in 80 % of seconds) can be irregular (default; held data: no alert in 42 nights); true = also still windows while awake (Settings below; more alerts). Set from the stored choice before each evaluation. */
    static volatile boolean awakeToo = false;

    private static double median(double[] a, int from, int to) {          // [from, to)
        double[] b = Arrays.copyOfRange(a, from, to); Arrays.sort(b); int n = b.length;
        return n % 2 == 1 ? b[n / 2] : 0.5 * (b[n / 2 - 1] + b[n / 2]);
    }

    /** Pure function (tested off the phone against the Python reference): 5-minute windows from per-second R18 records in time order. */
    static List<Win> windows(List<byte[]> recs) {
        List<Win> out = new ArrayList<Win>();
        int cap = recs.size() * 4 + 4, m = 0, s = 0;
        long[] its = new long[cap]; double[] irr = new double[cap];
        long[] sts = new long[recs.size() + 1]; int[] shr = new int[recs.size() + 1]; long[] ats = new long[recs.size() + 1]; boolean[] ast = new boolean[recs.size() + 1]; int a = 0;
        boolean[] amot = new boolean[recs.size() + 1], alost = new boolean[recs.size() + 1], aact = new boolean[recs.size() + 1], asl = new boolean[recs.size() + 1]; int[] asnr = new int[recs.size() + 1];
        int[] aint = new int[recs.size() + 1]; boolean[] aok = new boolean[recs.size() + 1];      // 0.122.0: valid intervals per second and whether the second is gate-ok
        long first = Long.MAX_VALUE, last = 0;
        for (byte[] f : recs) {
            if (!R18Codec.isR18(f)) continue;
            long t = R18Codec.ts(f); if (t < first) first = t; if (t > last) last = t;
            ats[a] = t; ast[a] = R18Codec.state(f) >= 1;                                                // every second: still share of a window
            float dyn = R18Codec.f32(f, 41); amot[a] = dyn >= MOT_G; int sn = (byte) R18Codec.u8(f, 108); alost[a] = sn == -128; asnr[a] = sn; aact[a] = R18Codec.u8(f, 63) > 0; asl[a] = R18Codec.state(f) == 2;      // 0.50.0: window quality gates
            { int nv = 0, nn = Math.min(R18Codec.u8(f, 23), 4); for (int k = 0; k < nn; k++) { int v = R18Codec.u16(f, 24 + 2 * k); if (v >= 300 && v <= 2000) nv++; } aint[a] = nv; aok[a] = (R18Codec.u8(f, 33) & 0xF0) == 0 && sn != -128; }      // 0.122.0
            a++;
            if ((R18Codec.u8(f, 33) & 0xF0) != 0 || (byte) R18Codec.u8(f, 108) == -128) continue;     // pulse lock lost or byte 33 level above 0
            sts[s] = t; shr[s] = R18Codec.hr(f); s++;
            int n = Math.min(R18Codec.u8(f, 23), 4);
            for (int k = 0; k < n; k++) { int v = R18Codec.u16(f, 24 + 2 * k); if (v >= 300 && v <= 2000) { its[m] = t; irr[m] = v; m++; } }
        }
        if (m < MIN_INTERVALS) return out;
        boolean[] keep = new boolean[m];
        for (int j = 0; j < m; j++) {
            int lo = Math.max(0, j - 11);
            double ref = j - lo >= 5 ? median(irr, lo, j) : irr[j];
            keep[j] = Math.abs(irr[j] - ref) <= FILTER * ref;
        }
        for (long w = (first / WIN_S) * WIN_S; w + WIN_S <= last + 1; w += WIN_S) {
            double[] x = new double[MIN_INTERVALS * 4]; int c = 0;
            for (int j = 0; j < m; j++) if (keep[j] && its[j] >= w && its[j] < w + WIN_S) { if (c == x.length) x = Arrays.copyOf(x, c * 2); x[c++] = irr[j]; }
            if (c < MIN_INTERVALS) continue;
            double sum = 0, sq = 0; for (int i = 0; i < c; i++) sum += x[i]; double mean = sum / c;
            for (int i = 1; i < c; i++) { double d = x[i] - x[i - 1]; sq += d * d; }
            Win w1 = new Win(); w1.start = w; w1.n = c; w1.nr = Math.sqrt(sq / (c - 1)) / mean;
            double[] ad = new double[c - 1]; for (int i = 1; i < c; i++) ad[i - 1] = Math.abs(x[i] - x[i - 1]);
            w1.rob = median(ad, 0, c - 1) / 0.6745 / mean;
            List<Double> hrs = new ArrayList<Double>();
            for (int i = 0; i < s; i++) if (sts[i] >= w && sts[i] < w + WIN_S && shr[i] > 0) hrs.add((double) shr[i]);
            int tot = 0, still = 0, mo = 0, lo = 0, sl = 0, iAll = 0, iOk = 0; boolean ac = false; List<Double> sns = new ArrayList<Double>();
            for (int i = 0; i < a; i++) if (ats[i] >= w && ats[i] < w + WIN_S) { tot++; if (ast[i]) still++; if (amot[i]) mo++; if (alost[i]) lo++; else sns.add((double) asnr[i]); if (aact[i]) ac = true; if (asl[i]) sl++; iAll += aint[i]; if (aok[i]) iOk += aint[i]; }
            w1.gok = iAll > 0 ? iOk / (double) iAll : 0;      // 0.122.0
            double[] h = new double[hrs.size()]; for (int i = 0; i < h.length; i++) h[i] = hrs.get(i);
            w1.hr = h.length == 0 ? 0 : (int) Math.round(median(h, 0, h.length));
            w1.rest = tot >= 150 && still >= MIN_STILL * tot && w1.hr > 0 && w1.hr <= MAX_REST_HR;
            w1.mot = tot > 0 ? mo / (double) tot : 1; w1.lost = tot > 0 ? lo / (double) tot : 1; w1.sleep = tot > 0 ? sl / (double) tot : 0; w1.act = ac;
            if (!sns.isEmpty()) { double[] sa = new double[sns.size()]; for (int i = 0; i < sa.length; i++) sa[i] = sns.get(i); w1.snr = median(sa, 0, sa.length); }
            w1.medm = w1.hr > 0 ? median(x, 0, c) * w1.hr / 60000.0 : 0;
            w1.gate = w1.rest && tot >= MIN_RECS && w1.mot <= MOT_MAX && w1.lost <= LOST_MAX && !w1.act && w1.gok >= GOK_MIN && Math.abs(w1.medm - 1) < CONSIST;      // 0.122.0: gate-ok interval share (was median b108 >= 20)
            w1.ecto = w1.gate && w1.nr > THR && w1.rob < ROB_MIN;                                  // 0.56.0: high score from isolated early beats: not counted as irregular
            w1.flag = w1.gate && w1.nr > THR && w1.rob >= ROB_MIN && (awakeToo || w1.sleep >= SLEEP_SHARE);
            out.add(w1);
        }
        return out;
    }

    /** Pure: end time (seconds) of the latest run of NEED consecutive irregular windows, with its mean score x1000 and mean heart rate; {0,0,0} when there is none. A missing window breaks a run. */
    static long[] alertRun(List<Win> ws) {
        int run = 0; long prev = -1, end = 0, runStart = 0, aStart = 0; double sumNr = 0, aNr = 0; int sumHr = 0, aHr = 0;
        for (Win w : ws) {
            if (w.flag) {
                if (run > 0 && w.start == prev + WIN_S) { run++; sumNr += w.nr; sumHr += w.hr; } else { run = 1; sumNr = w.nr; sumHr = w.hr; runStart = w.start; }
                if (run >= NEED) { end = w.start + WIN_S; aNr = sumNr / run; aHr = Math.round((float) sumHr / run); aStart = runStart; }
            } else run = 0;
            prev = w.start;
        }
        return new long[] { end, Math.round(aNr * 1000), aHr, aStart };
    }

    private static SharedPreferences sp(Context c) { return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE); }
    static boolean on(Context c) { return sp(c).getBoolean("on", true); }
    /** 0.128.0: the end (unix s) of the last irregular run that queued a note, 0 = none (the existing key lastAlertEnd, read only). */
    static long lastAlertEnd(Context c) { try { return sp(c).getLong("lastAlertEnd", 0L); } catch (Throwable e) { return 0L; } }
    static void setOn(Context c, boolean v) { sp(c).edit().putBoolean("on", v).apply(); }

    // 0.151.1 WATCHFIX begin
    static final long LOOK_S = 6L * 3600L, LOOK_MAX_S = 48L * 3600L, BLOCK_S = 6L * 3600L, REBUILD_S = 8L * 86400L;
    /** Pure: the start of the first window to check, on a whole 5 minutes: 6 hours back, or the newest record of the last check when that is older (its last 10 minutes again), at most 48 hours back; 48 hours when nothing was checked yet. */
    static long checkFrom(long now, long lastTs) {
        long f = now - LOOK_S;
        f = lastTs <= 0 ? now - LOOK_MAX_S : Math.max(Math.min(f, lastTs - 600L), now - LOOK_MAX_S);
        return (f / WIN_S) * WIN_S;
    }
    /** Pure: the windows that start in [from, to) (both on whole 5 minutes) from records that reach at least one window before from: the first one is never cut. */
    static List<Win> whole(List<byte[]> recs, long from, long to) {
        List<Win> out = new ArrayList<Win>();
        for (Win w : windows(recs)) if (w.start >= from && w.start < to) out.add(w);
        return out;
    }
    private static List<byte[]> read(SQLiteDatabase d, long from, long to) {
        List<byte[]> rs = new ArrayList<byte[]>();
        Cursor cu = d.rawQuery("SELECT rec FROM r18 WHERE ts >= ? AND ts < ? ORDER BY ts", new String[] { String.valueOf(from), String.valueOf(to) });
        try { while (cu.moveToNext()) { byte[] b = cu.getBlob(0); if (b != null) rs.add(b); } } finally { cu.close(); }
        return rs;
    }
    /** All whole windows that start in [from, to), read in 6-hour blocks with one window before and one after, so no window is cut at a block edge. */
    private static List<Win> range(SQLiteDatabase d, long from, long to) {
        List<Win> out = new ArrayList<Win>();
        for (long b = from; b < to; b += BLOCK_S) { long e = Math.min(b + BLOCK_S, to); out.addAll(whole(read(d, b - WIN_S, e + WIN_S), b, e)); }
        return out;
    }
    /** Once: the last 8 days of stored windows again from the per-second records (the 7-day check and the Heart Watch page read them). */
    private static void rebuild8(Context c, SharedPreferences p, SQLiteDatabase d, long now) {
        if (p.getBoolean("rebuilt1511", false)) return;
        long to = (now / WIN_S) * WIN_S, n = 0;
        for (long b = to - REBUILD_S; b < to; b += BLOCK_S) {
            List<Win> ws = range(d, b, Math.min(b + BLOCK_S, to)); store(c, ws); n += ws.size();
            try { Thread.sleep(40); } catch (InterruptedException ie) { return; }
        }
        p.edit().putBoolean("rebuilt1511", true).apply();
        try { MainActivity.appLog("IRW_REBUILD days=8 windows=" + n); } catch (Throwable ignored) { }
    }
    /** Pure: minutes the pulse could be judged in rows {start, flags} from lim on: {asleep, awake}. */
    static int[] judged(List<long[]> rows, long lim) {
        int sl = 0, aw = 0;
        for (long[] r : rows) if (r[0] >= lim && (r[1] & 4) != 0) { if ((r[1] & 8) != 0) sl += WIN_S / 60; else aw += WIN_S / 60; }
        return new int[] { sl, aw };
    }
    /** The status-line words: how long the pulse could really be judged in the last 24 hours. */
    static String judgedText(int[] j) {
        return ". Rhythm could be judged for " + hm(j[0]) + " asleep and " + hm(j[1]) + " awake. It cannot be judged while your arm moves, so an ECG reading is the only check of those hours";
    }
    private static String hm(int min) { return min < 60 ? min + " min" : (min / 60) + " h" + (min % 60 == 0 ? "" : " " + (min % 60) + " min"); }
    private static List<long[]> rows24(Context c) {
        List<long[]> o = new ArrayList<long[]>();
        for (String ln : sp(c).getString("wins", "").split("\n")) { String[] q = ln.split(","); if (q.length == 5) try { o.add(new long[] { Long.parseLong(q[0]), Long.parseLong(q[4]) }); } catch (Exception ignored) { } }
        return o;
    }
    // 0.151.1 WATCHFIX end
    /** Called from DayLog after each ingest (background thread). */
    static void evaluate(Context c0) {
        try {
            Context c = c0.getApplicationContext(); SharedPreferences p = sp(c);
            if (!p.getBoolean("on", true)) return;
            long now = System.currentTimeMillis() / 1000L;
            List<byte[]> recs = new ArrayList<byte[]>();
            SQLiteDatabase d = DayLog.db(c);
            // was: Cursor cu = d.rawQuery("SELECT rec FROM r18 WHERE ts >= ? ORDER BY ts", new String[] { String.valueOf(now - 6L * 3600L) });      // 0.151.1 WATCHFIX (was)
            // was: try { while (cu.moveToNext()) { byte[] b = cu.getBlob(0); if (b != null) recs.add(b); } } finally { cu.close(); }      // 0.151.1 WATCHFIX (was)
            // 0.151.1 WATCHFIX begin
            long newest = 0L; { Cursor cu = d.rawQuery("SELECT MAX(ts) FROM r18 WHERE ts <= ?", new String[] { String.valueOf(now + 600L) }); try { if (cu.moveToFirst() && !cu.isNull(0)) newest = cu.getLong(0); } finally { cu.close(); } }
            long from = checkFrom(now, p.getLong("lastTs1511", 0L)), to = (newest / WIN_S) * WIN_S + WIN_S;
            recs = read(d, newest - 600L, newest + 1L);      // deliver() needs only the newest 5 minutes
            // 0.151.1 WATCHFIX end
            // was: awakeToo = p.getBoolean("awakeToo", false);      // 0.148.0 G (was)
            awakeToo = p.getBoolean("awakeToo", true);      // 0.148.0 G: awake checks on by default (pref default only; IRW2: 0 extra flagged windows on A / B / C in 90 nights; FIX ROUND R-MUST1 (REVIEW148C MUST-1): on public data only 23.4 % of AF periods fell at 00-06 h, so a sleep-only check sees about a quarter and misses about three quarters; AF records alerted 51 / 64 sleep-only vs 64 / 67 with awake checks)
            // was: List<Win> ws = windows(recs);      // 0.151.1 WATCHFIX (was)
            List<Win> ws = newest > from ? range(d, from, to) : new ArrayList<Win>();      // 0.151.1 WATCHFIX
            // keep the last 48 hours of window results (start,nr x1000,n,hr,flags: 1 rest, 2 irregular, 4 usable = every quality gate passed, 8 asleep = strap state 2 in 80 % of the window)
            java.util.TreeMap<Long, String> keep = new java.util.TreeMap<Long, String>();
            for (String ln : p.getString("wins", "").split("\n")) { String[] q = ln.split(","); if (q.length == 5) { try { long st = Long.parseLong(q[0]); if (st > now - 48L * 3600L) keep.put(st, ln); } catch (Exception ignored) { } } }
            for (Win w : ws) keep.put(w.start, w.start + "," + Math.round(w.nr * 1000) + "," + w.n + "," + w.hr + "," + flagsOf(w));
            StringBuilder sb = new StringBuilder(); for (String ln : keep.values()) sb.append(ln).append('\n');
            p.edit().putString("wins", sb.toString()).putLong("lastEval", now).apply();
            store(c, ws);
            if (newest > 0) p.edit().putLong("lastTs1511", newest).apply();      // 0.151.1 WATCHFIX
            try { rebuild8(c, p, d, now); } catch (Throwable ignored) { }      // 0.151.1 WATCHFIX
            try { confirmStep148(c, p, d, now); } catch (Throwable ignored) { }      // 0.148.0 G: the 7-day WHOOP-style confirmation from the stored windows (read only)
            long[] ar = alertRun(ws); long alertEnd = ar[0]; double aNr = ar[1] / 1000.0; int aHr = (int) ar[2];
            long lastAlert = p.getLong("lastAlertEnd", 0L);
            // was: if (alertEnd > 0 && alertEnd > lastAlert + 6L * 3600L && alertEnd >= now - 12L * 3600L) {      // 0.151.1 WATCHFIX (was)
            if (alertEnd > 0 && alertEnd > lastAlert + 6L * 3600L && alertEnd >= now - 24L * 3600L) {      // 0.151.1 WATCHFIX: a run found late still counts
                String hist = p.getString("alerts", "");
                p.edit().putLong("lastAlertEnd", alertEnd).putLong("pendEnd", alertEnd).putLong("pendStart", ar[3]).putString("alerts", alertEnd + "," + ar[1] + "," + aHr + "\n" + hist).apply();
            }
            deliver(c, p, recs, now);
        } catch (Throwable ignored) { }
    }

    static int flagsOf(Win w) { return (w.rest ? 1 : 0) | (w.flag ? 2 : 0) | (w.gate ? 4 : 0) | (w.sleep >= SLEEP_SHARE ? 8 : 0) | (w.ecto ? 16 : 0); }

    /** 0.50.0: an alert queued while the strap says asleep waits until the newest five minutes of records show it awake (or 9 hours); awake alerts go at once. */
    private static void deliver(Context c, SharedPreferences p, List<byte[]> recs, long now) {
        long pe = p.getLong("pendEnd", 0L); if (pe <= 0L) return;
        long ps = p.getLong("pendStart", pe - 900L); boolean awake = false;
        long tmax = 0; for (byte[] f : recs) if (R18Codec.isR18(f)) tmax = Math.max(tmax, R18Codec.ts(f));
        if (tmax > 0) { int tot = 0, sl = 0; for (byte[] f : recs) if (R18Codec.isR18(f) && R18Codec.ts(f) > tmax - 300L) { tot++; if (R18Codec.state(f) == 2) sl++; } awake = tot >= 60 && sl < 0.5 * tot && now - tmax < 3600L; }
        if (awake || now - pe > 9L * 3600L) { p.edit().putLong("pendEnd", 0L).apply(); notifyUser(c, ps, pe); }
    }

    private static volatile SQLiteDatabase ensuredFor;      // 0.130.0: the connection object the table was last created on (DayLog.db is one object while open; a reopened database is a new one)

    private static void ensureTable(SQLiteDatabase d) {
        if (ensuredFor == d) return;      // 0.130.0: CREATE TABLE IF NOT EXISTS is a write that waits for the database lock (12.6 s on 7 Dec, A748.3); once per open database is enough
        d.execSQL("CREATE TABLE IF NOT EXISTS rhythm_win (start INTEGER PRIMARY KEY, n INTEGER, nr INTEGER, hr INTEGER, flags INTEGER, snr INTEGER, mot INTEGER, lost INTEGER, sleep INTEGER)");
        ensuredFor = d;
    }

    /** 0.50.0: every window, one row each (nr, motion, lost and sleep shares x1000; snr -999 = none): the Trends row and mg_rhythm_screen.csv read it. */
    static void store(Context c, List<Win> ws) {
        if (ws == null || ws.isEmpty()) return;
        try {
            SQLiteDatabase d = DayLog.db(c); ensureTable(d); d.beginTransaction();
            try { for (Win w : ws) d.execSQL("INSERT OR REPLACE INTO rhythm_win VALUES (?,?,?,?,?,?,?,?,?)", new Object[] { w.start, w.n, Math.round(w.nr * 1000), w.hr, flagsOf(w), Math.round(w.snr), Math.round(w.mot * 1000), Math.round(w.lost * 1000), Math.round(w.sleep * 1000) }); d.setTransactionSuccessful(); } finally { d.endTransaction(); }
        } catch (Throwable ignored) { }
    }

    private static volatile boolean backfilling = false;

    // was: static boolean backfillDone(Context c) { return sp(c).getBoolean("backfilled122", false); }      // 0.151.1 WATCHFIX (was)
    static boolean backfillDone(Context c) { return sp(c).getBoolean("backfilled1511", false); }      // 0.151.1 WATCHFIX: was backfilled122 (the stored windows had been cut)

    /** 0.50.0: one-time background fill of rhythm_win from the stored per-second records (last 100 days, 6-hour blocks, same rule as the live check). 0.122.0: key backfilled122, so it runs once more with the 130 ceiling and the gate-ok share. */
    static void startBackfill(final Context c) {
        if (backfilling) return; backfilling = true;
        Thread t = new Thread(new Runnable() { @Override public void run() {
            try {
                SQLiteDatabase d = DayLog.db(c); ensureTable(d); long lo = 0, hi = 0;
                awakeToo = sp(c).getBoolean("awakeToo", true);      // 0.151.1 WATCHFIX: the stored choice, also when no live check ran yet
                Cursor q = d.rawQuery("SELECT (SELECT MIN(ts) FROM r18), (SELECT MAX(ts) FROM r18)", null);
                try { if (q.moveToFirst() && !q.isNull(0)) { lo = q.getLong(0); hi = q.getLong(1); } } finally { q.close(); }
                long B = 6L * 3600L, from = Math.max(lo, hi - 100L * 86400L);
                for (long b = (from / B) * B; b <= hi && hi > 0; b += B) {
                    // was: List<byte[]> rs = new ArrayList<byte[]>();      // 0.151.1 WATCHFIX (was)
                    // was: Cursor cu = d.rawQuery("SELECT rec FROM r18 WHERE ts >= ? AND ts < ? ORDER BY ts", new String[] { String.valueOf(b), String.valueOf(b + B) });      // 0.151.1 WATCHFIX (was)
                    // was: try { while (cu.moveToNext()) { byte[] x = cu.getBlob(0); if (x != null) rs.add(x); } } finally { cu.close(); }      // 0.151.1 WATCHFIX (was)
                    // was: if (rs.size() >= MIN_RECS) store(c, windows(rs));      // 0.151.1 WATCHFIX (was)
                    store(c, range(d, b, Math.min(b + B, (hi / WIN_S) * WIN_S + WIN_S)));      // 0.151.1 WATCHFIX: whole windows at the block edges
                    try { Thread.sleep(40); } catch (InterruptedException ie) { return; }
                }
                // was: sp(c).edit().putBoolean("backfilled122", true).apply();      // 0.151.1 WATCHFIX (was)
                sp(c).edit().putBoolean("backfilled1511", true).apply();      // 0.151.1 WATCHFIX
            } catch (Throwable ignored) { } finally { backfilling = false; }
        } }, "rhythm-backfill");
        t.setPriority(Thread.MIN_PRIORITY); t.start();
    }

    /** Trends: the night's pulse scatter while asleep = median nr (x100, percent) over the usable asleep windows that start in [from, to); {value, usable windows, irregular windows}; value NaN under 6 windows. */
    static double[] sleepScatter(Context c, long from, long to) {
        return sleepScatterNights(c, new long[] { from }, new long[] { to })[0];
    }

    /** 0.130.0: sleepScatter for many nights from ONE read of rhythm_win (start, nr, flags between the first from and the last to); the same numbers as one call per night. */
    static double[][] sleepScatterNights(Context c, long[] from, long[] to) {
        int k = Math.min(from.length, to.length);
        double[][] out = new double[k][];
        if (k == 0) return out;
        long lo = Long.MAX_VALUE, hi = Long.MIN_VALUE; for (int i = 0; i < k; i++) { lo = Math.min(lo, from[i]); hi = Math.max(hi, to[i]); }
        long[] st = new long[0]; int[] nr = new int[0], fl = new int[0]; int n = 0;
        try {
            SQLiteDatabase d = DayLog.db(c); ensureTable(d);
            Cursor cu = d.rawQuery("SELECT start, nr, flags FROM rhythm_win WHERE start >= ? AND start < ? ORDER BY start", new String[] { String.valueOf(lo), String.valueOf(hi) });
            try {
                st = new long[Math.max(16, cu.getCount())]; nr = new int[st.length]; fl = new int[st.length];
                while (cu.moveToNext()) {
                    if (n == st.length) { st = java.util.Arrays.copyOf(st, n * 2); nr = java.util.Arrays.copyOf(nr, n * 2); fl = java.util.Arrays.copyOf(fl, n * 2); }
                    st[n] = cu.getLong(0); nr[n] = cu.getInt(1); fl[n] = cu.getInt(2); n++;
                }
            } finally { cu.close(); }
        } catch (Throwable ignored) { n = 0; }
        for (int i = 0; i < k; i++) out[i] = scatterOf(st, nr, fl, n, from[i], to[i]);
        return out;
    }

    /** 0.130.0 (pure): the rule of sleepScatter over rows already read (start ascending): usable asleep windows (flags & 12 == 12) with start in [from, to), value = median of nr / 10 when at least 6, else NaN; {value, usable windows, irregular windows (flags & 2)}. */
    static double[] scatterOf(long[] start, int[] nr, int[] flags, int n, long from, long to) {
        int a = 0, b = n; while (a < b) { int m = (a + b) >>> 1; if (start[m] < from) a = m + 1; else b = m; }      // first row with start >= from
        List<Double> v = new ArrayList<Double>(); int irr = 0;
        for (int i = a; i < n && start[i] < to; i++) { int f = flags[i]; if ((f & 12) != 12) continue; v.add(nr[i] / 10.0); if ((f & 2) != 0) irr++; }
        if (v.size() < 6) return new double[] { Double.NaN, v.size(), irr };
        double[] x = new double[v.size()]; for (int i = 0; i < x.length; i++) x[i] = v.get(i);
        return new double[] { median(x, 0, x.length), v.size(), irr };
    }

    /** Export: mg_rhythm_screen.csv (one row per stored window since the given unix second). */
    static String csv(SQLiteDatabase d, long since) {
        StringBuilder sb = new StringBuilder();
        try { csv(d, since, sb); } catch (java.io.IOException ignored) { }
        return sb.toString();
    }

    /** 0.123.0 (EXPORTFIX): the same rows written into out as they are read (the export streams its files). */
    static void csv(SQLiteDatabase d, long since, Appendable out) throws java.io.IOException {
        out.append("start_unix,n,nr_x1000,hr,flags,snr,mot_x1000,lost_x1000,sleep_x1000\n");
        StringBuilder sb = new StringBuilder(64);
        try {
            ensureTable(d);
            Cursor cu = d.rawQuery("SELECT start, n, nr, hr, flags, snr, mot, lost, sleep FROM rhythm_win WHERE start >= ? ORDER BY start", new String[] { String.valueOf(since) });
            try { while (cu.moveToNext()) { sb.setLength(0); for (int i = 0; i < 9; i++) { if (i > 0) sb.append(','); sb.append(cu.getLong(i)); } sb.append('\n'); out.append(sb); } } finally { cu.close(); }
        } catch (java.io.IOException e) { throw e; } catch (Throwable ignored) { }
    }

    private static void notifyUser(Context c, long startSec, long endSec) {
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(new NotificationChannel(CH, "Irregular rhythm watch", NotificationManager.IMPORTANCE_DEFAULT));
            Intent open = new Intent(c, HealthActivity.class).putExtra(NavRules.EXTRA_RING, NavRules.ringForNotice(NavRules.NOTE_IRREGULAR)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT | Intent.FLAG_ACTIVITY_SINGLE_TOP);      // 0.128.0: the Heart Watch page
            PendingIntent pi = PendingIntent.getActivity(c, NavRules.NOTE_IRREGULAR, open, PendingIntent.FLAG_UPDATE_CURRENT | 0x04000000);      // FLAG_IMMUTABLE; request code 4402 as before
            SimpleDateFormat hm = new SimpleDateFormat("HH:mm", Locale.UK); String at = hm.format(new Date(startSec * 1000L)) + "-" + hm.format(new Date(endSec * 1000L));
            Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(c, CH) : new Notification.Builder(c);
            b.setSmallIcon(android.R.drawable.ic_dialog_info)
             .setContentTitle("Irregular pulse pattern")
             .setContentText("At rest, " + at + ". Not a diagnosis. Take an ECG.")
             .setStyle(new Notification.BigTextStyle().bigText("Your pulse looked irregular at rest, " + at + " (15 minutes or more). Take an ECG reading to look at the rhythm. Research only, not a diagnosis; an irregular pulse is not always atrial fibrillation."))
             .setContentIntent(pi).setAutoCancel(true);
            nm.notify(4402, b.build());
        } catch (Throwable ignored) { }
    }

    /** Counts over the stored windows of the last 24 hours: {checked, at rest, irregular}, and the largest score x1000. */
    static int[] last24(Context c) {
        int chk = 0, rest = 0, irr = 0, mx = 0, use = 0; long lim = System.currentTimeMillis() / 1000L - 24L * 3600L;
        for (String ln : sp(c).getString("wins", "").split("\n")) { String[] q = ln.split(","); if (q.length != 5) continue; try { if (Long.parseLong(q[0]) < lim) continue; int f = Integer.parseInt(q[4]); chk++; if ((f & 1) != 0) { rest++; mx = Math.max(mx, Integer.parseInt(q[1])); } if ((f & 2) != 0) irr++; if ((f & 4) != 0) use++; } catch (Exception ignored) { } }
        return new int[] { chk, rest, irr, mx, use };
    }

    /** Last 48 hours of stored rest (STILL) windows grouped by local clock hour: {median RMSSD in ms, count} per hour (optical, relative: about 1.5 to 2 times an ECG value). RMSSD = score x mean interval, mean interval = 60000 / heart rate. */
    static double[][] hourly(Context c) {
        List<List<Double>> g = new ArrayList<List<Double>>(); for (int i = 0; i < 24; i++) g.add(new ArrayList<Double>());
        long lim = System.currentTimeMillis() / 1000L - 48L * 3600L; java.util.Calendar cal = java.util.Calendar.getInstance();
        for (String ln : sp(c).getString("wins", "").split("\n")) {
            String[] q = ln.split(","); if (q.length != 5) continue;
            try { long st = Long.parseLong(q[0]); if (st < lim) continue; if ((Integer.parseInt(q[4]) & 1) == 0) continue; double nr = Integer.parseInt(q[1]) / 1000.0; int hr = Integer.parseInt(q[3]); if (hr < 30) continue;
                cal.setTimeInMillis(st * 1000L); g.get(cal.get(java.util.Calendar.HOUR_OF_DAY)).add(nr * 60000.0 / hr); } catch (Exception ignored) { }
        }
        double[][] out = new double[24][2];
        for (int h = 0; h < 24; h++) { List<Double> v = g.get(h); out[h][1] = v.size(); if (v.isEmpty()) { out[h][0] = Double.NaN; continue; } java.util.Collections.sort(v); out[h][0] = v.size() % 2 == 1 ? v.get(v.size() / 2) : 0.5 * (v.get(v.size() / 2 - 1) + v.get(v.size() / 2)); }
        return out;
    }

    // 0.148.0 G begin
    /** 0.148.0 (G, IRW2 option 2): a second, slower check in the style of WHOOP's irregular heart rhythm notification (IHRN 1.1 IFU v10: 86.6 % sensitivity, 99.5 % specificity, n 447;
     *  LEAD): at least CONFIRM_MIN irregular 25-minute periods (CONFIRM_RUN consecutive irregular windows, as stored in rhythm_win), the later starting at least 2 hours after the earlier
     *  ends (IRW2 2.2; FIX ROUND S9, REVIEW148C SHOULD-9), within 7 days; at most one confirmation every 24 hours, and only on a period newer than the last confirmation (FIX ROUND S2, SHOULD-2). Read from the stored windows only (one query a check, no recompute). IRW2 on public ECG intervals: AF records 64 / 67, normal records 4 / 72
     *  (6 / 72 with the single 15-minute run); on his three straps 0 periods in 90 nights. Shown on the status line and logged (IRW_CONFIRM); the ring colour and the 15-minute alert unchanged. */
    static final int CONFIRM_RUN = 5, CONFIRM_MIN = 2;
    static final long CONFIRM_GAP_S = 2L * 3600L, CONFIRM_SPAN_S = 7L * 86400L, CONFIRM_EVERY_S = 86400L;
    /** Pure: the end times of non-overlapping 25-minute periods (CONFIRM_RUN consecutive irregular windows, flag bit 2, starts WIN_S apart) in rows sorted by start. */
    static long[] periods148(long[] start, int[] flags, int n) {
        java.util.List<Long> out = new ArrayList<Long>(); int run = 0; long prev = Long.MIN_VALUE;
        for (int i = 0; i < n; i++) {
            boolean irr = (flags[i] & 2) != 0;
            if (irr && run > 0 && start[i] == prev + WIN_S) run++; else run = irr ? 1 : 0;
            prev = start[i];
            if (run == CONFIRM_RUN) { out.add(start[i] + WIN_S); run = 0; }
        }
        long[] o = new long[out.size()]; for (int i = 0; i < o.length; i++) o[i] = out.get(i); return o;
    }
    /** Pure: {count of periods counted, end of the newest} when at least CONFIRM_MIN periods within CONFIRM_SPAN_S before now each start at least CONFIRM_GAP_S after the end of the
     *  one kept before (a period starts CONFIRM_RUN x WIN_S before its end, so ends at least 2 h 25 min apart; FIX ROUND S9, REVIEW148C SHOULD-9: was end to end 2 h); null otherwise. */
    static long[] confirm148(long[] ends, long now) {
        java.util.List<Long> kept = new ArrayList<Long>(); long lastKept = Long.MIN_VALUE;
        for (long e : ends) { if (e < now - CONFIRM_SPAN_S || e > now) continue; if (kept.isEmpty() || (e - CONFIRM_RUN * (long) WIN_S) - lastKept >= CONFIRM_GAP_S) { kept.add(e); lastKept = e; } }
        return kept.size() >= CONFIRM_MIN ? new long[] { kept.size(), kept.get(kept.size() - 1) } : null;
    }
    /** Pure (FIX ROUND S2, REVIEW148C SHOULD-2): a confirmation is due when one stands, 24 h have passed since the last, and its newest period ended after the last confirmed one. */
    static boolean confirmDue148(long[] cf, long now, long lastAt, long lastEnd) { return cf != null && now - lastAt >= CONFIRM_EVERY_S && cf[1] > lastEnd; }
    private static void confirmStep148(Context c, SharedPreferences p, SQLiteDatabase d, long now) {
        ensureTable(d);
        Cursor cu = d.rawQuery("SELECT start, flags FROM rhythm_win WHERE start >= ? ORDER BY start", new String[] { String.valueOf(now - CONFIRM_SPAN_S - WIN_S) });
        long[] st; int[] fl; int n = 0;
        try { st = new long[cu.getCount()]; fl = new int[st.length]; while (cu.moveToNext() && n < st.length) { st[n] = cu.getLong(0); fl[n] = cu.getInt(1); n++; } } finally { cu.close(); }
        long[] cf = confirm148(periods148(st, fl, n), now);
        if (!confirmDue148(cf, now, p.getLong("confirm148At", 0L), p.getLong("confirm148End", 0L))) return;      // FIX ROUND S2 (REVIEW148C SHOULD-2): a new period, not the same pair every day
        p.edit().putLong("confirm148At", now).putLong("confirm148End", cf[1]).putInt("confirm148N", (int) cf[0]).apply();
        try { MainActivity.appLog("IRW_CONFIRM periods=" + cf[0] + " newest_end=" + cf[1] + " rule=\"2 irregular 25-min periods in 7 days, the later starting >= 2 h after the earlier ends; a new period each time\""); } catch (Throwable ignored) { }
    }
    /** The status-line words of a confirmation within the last 7 days, or "". */
    static String confirmText148(Context c) {
        long at = sp(c).getLong("confirm148At", 0L), now = System.currentTimeMillis() / 1000L;
        if (at <= 0 || now - at > CONFIRM_SPAN_S) return "";
        return ". 7-day check: " + sp(c).getInt("confirm148N", CONFIRM_MIN) + " irregular 25-minute periods, each starting at least 2 hours after the one before ended (" + new SimpleDateFormat("EEE d MMM HH:mm", Locale.UK).format(new Date(at * 1000L)) + "): take an ECG when you can; research only, not a diagnosis";
    }
    // 0.148.0 G end
    static String statusLine(Context c) {
        if (!on(c)) return "Off";
        int[] k = last24(c);
        if (k[0] == 0) return "On. Waiting for the next history pull to check your pulse.";
        String conf148 = confirmText148(c);      // 0.148.0 G: the 7-day confirmation, when one stands
        // was: return "On. Last 24 hours: " + k[0] + " windows checked (" + k[1] + " at rest, " + k[4] + " with a clean signal), " + k[2] + " irregular"      // 0.148.0 G (was)
        return "On. Last 24 hours: " + k[0] + " windows checked (" + k[1] + " at rest, " + k[4] + " with a clean signal), " + k[2] + " irregular" + conf148      // 0.148.0 G
            + judgedText(judged(rows24(c), System.currentTimeMillis() / 1000L - 24L * 3600L))      // 0.151.1 WATCHFIX
            + (k[1] >= 3 && 2 * k[4] < k[1] ? ". Most rest windows did not have a clean enough pulse signal to be judged, so no alert does not mean the rhythm was regular" : "");      // 0.122.0 (REV122): the 80 % clean-interval test can leave most windows unjudged (held strap B: 20 % of its intervals from clean seconds)
    }

    static void show(final Activity a) {
        final Dialog dlg = new Dialog(a, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout root = new LinearLayout(a); root.setOrientation(LinearLayout.VERTICAL); root.setBackgroundColor(BG);
        int pad = Math.round(dp(a, 16)); root.setPadding(pad, Math.round(dp(a, 30)), pad, Math.round(dp(a, 14)));
        LinearLayout top = new LinearLayout(a); top.setOrientation(LinearLayout.HORIZONTAL); top.setGravity(Gravity.CENTER_VERTICAL);
        // was: top.addView(HeartGraph.label(a, "Irregular rhythm watch", 22, INK, 300));      // 0.155.0 SCREENS (was)
        top.addView(HeartGraph.label(a, "Irregular rhythm watch", 22, INK, 300), new LinearLayout.LayoutParams(0, -2, 1f));      // 0.155.0 SCREENS
        // was: top.addView(new View(a), new LinearLayout.LayoutParams(0, 1, 1f));      // 0.155.0 SCREENS (was)
        TextView close = HeartGraph.pill(a, "Close", 0x1AFFFFFF, INK); close.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { dlg.dismiss(); } }); top.addView(close);
        root.addView(top);
        final LinearLayout col = new LinearLayout(a); col.setOrientation(LinearLayout.VERTICAL);
        ScrollView sv = new ScrollView(a); sv.addView(col); root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
        final Context app = a.getApplicationContext();
        final TextView status = HeartGraph.label(a, "", 15, INK, 400); status.setLineSpacing(0, 1.2f);
        final TextView toggle = HeartGraph.pill(a, "", BLUE, 0xFF05131E);
        final TextView toggle2 = HeartGraph.pill(a, "", 0x1AFFFFFF, INK);
        // was: final Runnable fill = new Runnable() { @Override public void run() { status.setText(statusLine(app)); ((TextView) toggle).setText(on(app) ? "Turn the watch off" : "Turn the watch on"); toggle2.setText(sp(app).getBoolean("awakeToo", false) ? "Awake checks: on (more alerts)" : "Awake checks: off (sleep only)"); } };      // 0.148.0 G (was)
        final Runnable fill = new Runnable() { @Override public void run() { status.setText(statusLine(app)); ((TextView) toggle).setText(on(app) ? "Turn the watch off" : "Turn the watch on"); toggle2.setText(sp(app).getBoolean("awakeToo", true) ? "Awake checks: on (more alerts)" : "Awake checks: off (sleep only)"); } };      // 0.148.0 G: the default is on
        toggle.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { setOn(app, !on(app)); fill.run(); } });
        // was: toggle2.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { sp(app).edit().putBoolean("awakeToo", !sp(app).getBoolean("awakeToo", false)).apply(); fill.run(); } });      // 0.148.0 G (was)
        toggle2.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { sp(app).edit().putBoolean("awakeToo", !sp(app).getBoolean("awakeToo", true)).apply(); fill.run(); } });      // 0.148.0 G: the default is on
        LinearLayout card = new LinearLayout(a); card.setOrientation(LinearLayout.VERTICAL); card.setBackground(glass(a, 18)); int cp = Math.round(dp(a, 16)); card.setPadding(cp, cp, cp, cp);
        card.addView(status); card.addView(toggle, HeartGraph.lp(a, -2, -2, 12)); card.addView(toggle2, HeartGraph.lp(a, -2, -2, 8));
        col.addView(card, HeartGraph.lp(a, -1, -2, 14));
        StringBuilder al = new StringBuilder(); int cnt = 0;
        for (String ln : sp(app).getString("alerts", "").split("\n")) { String[] q = ln.split(","); if (q.length != 3 || cnt >= 8) continue; try { al.append(new SimpleDateFormat("EEE d MMM HH:mm", Locale.UK).format(new Date(Long.parseLong(q[0]) * 1000L))).append(": score ").append(String.format(Locale.UK, "%.2f", Integer.parseInt(q[1]) / 1000.0)).append(", heart rate ").append(q[2]).append('\n'); cnt++; } catch (Exception ignored) { } }
        TextView hist = HeartGraph.label(a, cnt == 0 ? "No alerts yet." : "Alerts (newest first)\n" + al, 13, MUT, 400); hist.setLineSpacing(0, 1.2f);
        col.addView(hist, HeartGraph.lp(a, -1, -2, 14));
        TextView how = HeartGraph.label(a,
            "HOW IT WORKS\n"
            // was: + "After each history pull from the strap the app takes the last 6 hours of per-second records. It drops seconds where the strap's pulse lock is lost or its signal level (byte 33) is not clean, and any beat interval more than 40 % away from the recent median.\n\n"      // 0.151.1 WATCHFIX (was)
            + "After each history pull from the strap the app takes the per-second records since its last check (at least the last 6 hours, at most 48). It drops seconds where the strap's pulse lock is lost or its signal level (byte 33) is not clean, and any beat interval more than 40 % away from the recent median.\n\n"      // 0.151.1 WATCHFIX
            // was: + "A 5-minute window with at least 100 intervals, heart rate 130 or less and the strap's own STILL flag in at least 80 % of its seconds counts as irregular when RMSSD divided by the mean interval is above 0.12 (about 0.02 on your normal days). Three irregular windows in a row (15 minutes) raise one notification, at most one every 6 hours. It says: take an ECG.\n\n"      // 0.148.0 G (was)
            + "A 5-minute window with at least 100 intervals, heart rate 150 or less and the strap's own STILL flag in at least 80 % of its seconds counts as irregular when RMSSD divided by the mean interval is above 0.12 (about 0.02 on your normal days). Three irregular windows in a row (15 minutes) raise one notification, at most one every 6 hours. It says: take an ECG.\n\n"      // 0.148.0 G: the cap is 150
            // was: + "SINCE 0.50.0\nBy default only windows in which the strap says you are asleep can count as irregular; the switch Awake checks adds still windows while awake (more alerts: in held strap data they gave several irregular-looking runs with no known cause). A window must also have a clean pulse signal (since 0.122.0: at least 80 % of its beat intervals from seconds where the strap kept its pulse lock and its signal level was clean), movement above 0.05 g in at most 10 % of its seconds, no walking or running flag, pulse lock lost in at most 10 % of seconds, and a median interval that matches the heart rate within 20 % (this removes windows where the strap counted beats twice). Held strap data (decode log 141) showed that irregular-looking windows with a weak pulse signal were artefacts. If the three windows end while the strap says you are asleep, the alert waits until you are awake (or 9 hours). Every window is stored for the Trends row Sleep pulse scatter and the export file mg_rhythm_screen.csv.\n\n"      // 0.148.0 G (was)
            + "SINCE 0.50.0\nThe switch Awake checks decides whether still windows while awake count too (since 0.148.0 it is on unless you turned it off: on your three straps it added no flagged window in 90 nights, and on public recordings only about a quarter of atrial fibrillation periods fell between midnight and 6 am, and a sleep-only check alerted on 51 of 64 recordings with atrial fibrillation against 64 of 67 with awake checks); off, only windows in which the strap says you are asleep can count as irregular. A window must also have a clean pulse signal (since 0.122.0: at least 80 % of its beat intervals from seconds where the strap kept its pulse lock and its signal level was clean), movement above 0.05 g in at most 10 % of its seconds, no walking or running flag, pulse lock lost in at most 10 % of seconds, and a median interval that matches the heart rate within 20 % (this removes windows where the strap counted beats twice). Held strap data (decode log 141) showed that irregular-looking windows with a weak pulse signal were artefacts. If the three windows end while the strap says you are asleep, the alert waits until you are awake (or 9 hours). Every window is stored for the Trends row Sleep pulse scatter and the export file mg_rhythm_screen.csv.\n\n"      // 0.148.0 G: awake checks on by default; FIX ROUND R-MUST1 (REVIEW148C MUST-1): the public-data sentence corrected (a quarter of AF periods fell at night; 51 / 64 vs 64 / 67)
            + "WHAT IS MEASURED\n"
            + "Public AF database, 25 recordings, 5-minute windows of ECG beat intervals through the same rule (0.122.0): atrial fibrillation windows flagged 94 to 97 % (987 windows; the heart-rate ceiling of 100 used before 0.122.0 kept only 61 to 69 %, because atrial fibrillation at rest often runs at 100 to 130); normal-rhythm windows of the same recordings flagged 4.7 to 4.9 % (1,670 windows); Normal Sinus Rhythm Database, 18 people over about a day each: 1.9 % of 4,602 windows. The two figures of each pair are two ways of reading the heart rate from the beats. So an alert means irregular, not necessarily atrial fibrillation.\n"
            // was: + "Clean pulse signal (0.122.0): the old test, median pulse level 20 or more, passed 98 to 100 % of the locked still seconds in your held records, so it removed almost nothing. The new test counts the beat intervals from seconds the strap marks clean. At night the seconds it does not mark clean held about 5 % of beat pairs over 23 earlier sleeps; in daytime checks against the strap's own ECG their intervals were off by a median 38 ms, against 6 ms for clean seconds. In the held records strap B gave only about 20 % of its beat intervals from clean seconds (61 still seconds), so on strap B most windows may not be judged: the line at the top says how many had a clean signal. Measured on the AF database with a fifth of the seconds marked unclean in short bursts, about 40 % of windows fail it; with a tenth, about 4 %.\n"      // 0.148.0 G (was)
            + "Clean pulse signal (0.122.0): the old test, median pulse level 20 or more, passed 98 to 100 % of the locked still seconds in your held records, so it removed almost nothing. The new test counts the beat intervals from seconds the strap marks clean. At night the seconds it does not mark clean held about 5 % of beat pairs over 23 earlier sleeps; in daytime checks against the strap's own ECG their intervals were off by a median 38 ms, against 6 ms for clean seconds. An early sample of strap B (61 still seconds) gave only about 20 % of its beat intervals from clean seconds; on its rest windows since 21 Nov the clean share is a median 98.6 % (strap A 99.6 %, C 99.4 %), so strap B is judged like the others: the line at the top says how many windows had a clean signal. Measured on the AF database with a fifth of the seconds marked unclean in short bursts, about 40 % of windows fail it; with a tenth, about 4 %.\n"      // 0.148.0 G: the stale strap-B figure updated (IRW2 2.4)
            + "Your strap, 10 days (20 to 31 Oct): 1,013 still windows of 1,320 with enough intervals: median 0.019, 99th percentile 0.081, none above 0.12, so no alert. The 307 windows where the strap was not still gave median 0.050, and the 6 windows above 0.12 under the older movement rule were all of that kind. Without the signal-level gate the same days give 156 windows above 0.12: the gates are what make it usable; together they drop about 23 % of windows.\n"
            + "Not measured: the strap has never recorded atrial fibrillation, so the sensitivity of the optical pulse is unknown. Pulse intervals arrive with each pull (every 30 minutes), so an alert can be up to about 45 minutes late.\n\n"
            + "Research only. Not a medical device. If you feel unwell, get help; do not wait for this.", 13, MUT, 400);
        how.setLineSpacing(0, 1.25f); col.addView(how, HeartGraph.lp(a, -1, -2, 16));
        fill.run();
        dlg.setContentView(root); dlg.show();
    }
}
