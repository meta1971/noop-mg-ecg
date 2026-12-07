package com.noop.mgecg;

// FILE VERSION 0.121.0 (7 Dec 2026): (HRV2) NEW. The phone side of NightHrvCheck (no rule of its own): the 'Night HRV check' card in You > Research and tests (Research mode),
//   the last 14 nights from the day log with the H10 beats of the app folder (H10Hrv.beatsBetween), one cache line per night in files/night_hrv_check.txt (a night is worked out
//   again when its records, its H10 files or NightHrvCheck.RULE change), and the four columns at the end of Export summary's mg_nights.csv. Every database and file read runs
//   on a worker thread ('night-hrv' for the card, the export's own thread for the file); the main thread only builds the card and sets its text.
// 0.122.0 (7 Dec 2026): (B122S) You is drawn again at each 60 s refresh, so the result goes to the card drawn now (it went to the card drawn when the button was pressed,
//   no longer on screen) and a card drawn during a check says 'Working…'; a tap on the selectable text no longer scrolls the page to it, and a tapped text loses its
//   focus before the result is set (a focused selectable text scrolls the page to its first line when its text changes).

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.TimeZone;

final class NightHrvCard {
    private NightHrvCard() {}

    static final String CACHE = "night_hrv_check.txt";
    static final int CACHE_MAX = 60;
    private static volatile boolean busy;
    private static volatile String lastText;
    private static volatile java.lang.ref.WeakReference<TextView> shownOut;      // 0.122.0 (B122S): the card's text as drawn now
    static final String WORKING = "Working… the first time up to a minute; after that only new or changed nights are worked out.";
    /** Nights worked out (not taken from the cache) since the process started: for the tests. */
    static volatile int computed;

    // ------------------------------------------------------------------ the card (main thread: views only)

    /** HealthActivity hook (You > Research and tests, Research mode): adds the card to parent. Never throws. */
    static void add(Context a, LinearLayout parent) {
        try {
            float k = a.getResources().getDisplayMetrics().density;
            LinearLayout card = new LinearLayout(a);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackground(HealthViews.glass(a, 22));
            int pad = Math.round(14 * k); card.setPadding(pad, pad, pad, pad);
            TextView title = text(a, "NIGHT HRV CHECK", 11, HealthViews.MUT, 400); title.setLetterSpacing(0.16f); card.addView(title);
            card.addView(text(a, "Your nightly HRV (RMSSD) as the app works it out now and by the proposed HRV1 rule, against a Polar H10 worn all night. Last 14 nights.", 11.5f, HealthViews.MUT, 400));
            final TextView out = text(a, busy ? WORKING : lastText != null ? lastText : NightHrvCheck.HOW, 12, HealthViews.INK, 400);
            out.setLineSpacing(0, 1.2f); out.setTextIsSelectable(true);
            out.setRevealOnFocusHint(false);      // 0.122.0 (B122S): a tap (focus) does not scroll the page to the text
            shownOut = new java.lang.ref.WeakReference<TextView>(out);
            final TextView go = text(a, "Check the last 14 nights", 14, HealthViews.INK, 600);
            go.setGravity(Gravity.CENTER); go.setMinHeight(Math.round(48 * k));
            GradientDrawable g = new GradientDrawable(); g.setColor(0x1AFFFFFF); g.setCornerRadius(21 * k); go.setBackground(g);
            try { HealthActivity.asButton(go); } catch (Throwable ignored) { }
            final Context app = a.getApplicationContext();
            final Handler h = new Handler(Looper.getMainLooper());
            go.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) {
                if (busy) return;
                busy = true;
                out.setText(WORKING);
                new Thread(new Runnable() { @Override public void run() {
                    String s;
                    try { s = NightHrvCheck.cardText(lastNights(app, NightHrvCheck.NIGHTS), TimeZone.getDefault()); }
                    catch (Throwable t) { s = "Could not check: " + t; }
                    lastText = s;
                    final String fs = s;
                    busy = false;
                    h.post(new Runnable() { @Override public void run() { show(out, fs); } });
                } }, "night-hrv").start();
            } });
            LinearLayout.LayoutParams lg = new LinearLayout.LayoutParams(-1, -2); lg.topMargin = Math.round(10 * k); card.addView(go, lg);
            LinearLayout.LayoutParams lo = new LinearLayout.LayoutParams(-1, -2); lo.topMargin = Math.round(10 * k); card.addView(out, lo);
            LinearLayout.LayoutParams lc = new LinearLayout.LayoutParams(-1, -2); lc.topMargin = Math.round(10 * k);
            parent.addView(card, lc);
        } catch (Throwable ignored) { }
    }

    /** 0.122.0 (B122S): the result goes to the card drawn now (the one the button belonged to when no newer card is on screen); a focused text loses its focus first (touch mode only, so no other row takes it). */
    private static void show(TextView pressed, String s) {
        TextView t = shownOut == null ? null : shownOut.get();
        if (t == null || !t.isAttachedToWindow()) t = pressed;
        try { if (t.isFocused() && t.isInTouchMode()) t.clearFocus(); } catch (Throwable ignored) { }
        t.setText(s);
    }

    private static TextView text(Context c, String s, float sp, int color, int weight) {
        TextView t = new TextView(c);
        t.setText(s); t.setTextSize(sp); t.setTextColor(UxKit.muted(c, color)); t.setTypeface(HealthViews.font(c, weight)); t.setIncludeFontPadding(false);
        t.setPadding(0, Math.round(4 * c.getResources().getDisplayMetrics().density), 0, 0);
        return t;
    }

    // ------------------------------------------------------------------ the nights (worker thread)

    /** The last max night-sized sleep clusters of the day log (SleepNight.clusters with the gap states, as the export), newest first. Call off the main thread. */
    static List<NightHrvCheck.Night> lastNights(Context c, int max) {
        List<NightHrvCheck.Night> out = new ArrayList<>();
        SQLiteDatabase db = DayLog.db(c);
        long newest = one(db, "SELECT MAX(ts) FROM r18", null);
        if (newest <= 0) return out;
        List<Long> tl = new ArrayList<>();
        Cursor q = db.rawQuery("SELECT ts FROM r18 WHERE state = 2 AND ts >= ? ORDER BY ts", new String[] {String.valueOf(newest - (max + 3) * 86400L)});
        try { while (q.moveToNext()) tl.add(q.getLong(0)); } finally { q.close(); }
        long[] st = new long[tl.size()];
        for (int i = 0; i < st.length; i++) st[i] = tl.get(i);
        List<long[]> cl = new ArrayList<>();
        for (long[] cc : SleepNight.clusters(st, DayLog.gapStates(db))) if (SleepNight.nightSized(cc)) cl.add(cc);
        for (int i = cl.size() - 1; i >= 0 && out.size() < max; i--) {
            long[] cc = cl.get(i);
            long[] key = {cc[0], cc[1], cc[2], one(db, "SELECT COUNT(*) FROM r18 WHERE ts BETWEEN ? AND ?", new String[] {String.valueOf(cc[0] - 7200L), String.valueOf(cc[1] + 600L)})};
            long[] k = new long[8];
            List<String> cache = readCache(c);
            NightHrvCheck.Night hit = null;
            for (String ln : cache) {                                                // the same cluster with the same records: bed and end are known, check the H10 files only
                NightHrvCheck.Night n = NightHrvCheck.parse(ln, k);
                if (n != null && k[0] == key[0] && k[1] == key[1] && k[2] == key[2] && k[3] == key[3]) { if (k[7] == h10Sig(c, n.bedTs, n.endTs)) hit = n; break; }
            }
            if (hit != null) { out.add(hit); continue; }
            List<byte[]> recs = recsBetween(db, cc[0] - 7200L, cc[1] + 600L);
            SleepNight.Night sn = SleepNight.analyse(recs);
            if (sn == null) continue;
            int bed = -1, end = -1;
            for (int j = 0; j < recs.size(); j++) { long t = R18Codec.ts(recs.get(j)); if (t == sn.bedTs) bed = j; if (t == sn.endTs) end = j; }
            if (bed < 0 || end < bed) continue;
            long sig = h10Sig(c, sn.bedTs, sn.endTs);
            NightHrvCheck.Night n = null;
            for (String ln : cache) {                                                // the export may have worked this night out already (same bed, end, records, H10 files)
                NightHrvCheck.Night m = NightHrvCheck.parse(ln, k);
                if (m != null && k[4] == sn.bedTs && k[5] == sn.endTs && k[6] == end - bed + 1 && k[7] == sig) { n = m; break; }
            }
            if (n == null) { n = NightHrvCheck.compute(recs, bed, end, h10(c, sn.bedTs, sn.endTs)); computed++; }
            put(c, NightHrvCheck.line(key, sig, n));
            out.add(n);
        }
        return out;
    }

    /** One night by its bed and end seconds (Export summary's bed_unix / wake_unix): from the cache when its records and H10 files are unchanged. Call off the main thread. */
    static NightHrvCheck.Night forNight(Context c, SQLiteDatabase db, long bedTs, long endTs) {
        long cnt = one(db, "SELECT COUNT(*) FROM r18 WHERE ts BETWEEN ? AND ?", new String[] {String.valueOf(bedTs), String.valueOf(endTs)});
        if (cnt <= 0) return null;
        long sig = h10Sig(c, bedTs, endTs);
        long[] k = new long[8], keep = null;
        for (String ln : readCache(c)) {
            NightHrvCheck.Night n = NightHrvCheck.parse(ln, k);
            if (n == null || k[4] != bedTs || k[5] != endTs) continue;
            if (k[6] == cnt && k[7] == sig) return n;
            keep = new long[] {k[0], k[1], k[2], k[3]};                       // same night, other records or H10 files: work it out again, keep its cluster key
        }
        List<byte[]> recs = recsBetween(db, bedTs, endTs);
        if (recs.isEmpty()) return null;
        NightHrvCheck.Night n = NightHrvCheck.compute(recs, 0, recs.size() - 1, h10(c, bedTs, endTs));
        computed++;
        put(c, NightHrvCheck.line(keep, sig, n));
        return n;
    }

    /** Export summary hook: mg_nights.csv with rmssd_app, rmssd_hrv1, rmssd_h10, h10_cover at the end of each row (NightHrvCheck.withColumns). On any failure the file as it was. */
    static String exportColumns(final Context app, final SQLiteDatabase db, String csv) {
        try {
            if (db == null) return csv;
            return NightHrvCheck.withColumns(csv, new NightHrvCheck.Source() { @Override public NightHrvCheck.Night night(long bedTs, long endTs) {
                try { return forNight(app, db, bedTs, endTs); } catch (Throwable t) { return null; }
            } });
        } catch (Throwable t) { return csv; }
    }

    // ------------------------------------------------------------------ helpers

    private static List<double[]> h10(Context c, long bedTs, long endTs) {
        try { return H10Hrv.beatsBetween(c, bedTs - NightHrvCheck.H10_MARGIN_S, endTs + NightHrvCheck.H10_MARGIN_S); } catch (Throwable t) { return new ArrayList<double[]>(); }
    }

    /** Signature of the h10_rr_*.csv files H10Hrv.beatsBetween reads for this night (names, sizes, write times, in name order). */
    static long h10Sig(Context c, long bedTs, long endTs) {
        long from = bedTs - NightHrvCheck.H10_MARGIN_S, to = endTs + NightHrvCheck.H10_MARGIN_S, sig = 17L;
        try {
            File dir = c.getExternalFilesDir(null); File[] all = dir == null ? null : dir.listFiles();
            if (all == null) return sig;
            List<File> fs = new ArrayList<>();
            for (File f : all) if (NightHrvCheck.h10FileIn(f.getName(), f.lastModified() / 1000L, from, to)) fs.add(f);
            Collections.sort(fs);
            for (File f : fs) sig = NightHrvCheck.sigStep(sig, f.getName(), f.length(), f.lastModified());
        } catch (Throwable ignored) { }
        return sig;
    }

    private static long one(SQLiteDatabase db, String sql, String[] args) {
        Cursor q = db.rawQuery(sql, args);
        try { return q.moveToFirst() && !q.isNull(0) ? q.getLong(0) : 0L; } finally { q.close(); }
    }

    private static List<byte[]> recsBetween(SQLiteDatabase db, long from, long to) {
        List<byte[]> recs = new ArrayList<>();
        Cursor r = db.rawQuery("SELECT rec FROM r18 WHERE ts BETWEEN ? AND ? ORDER BY ts", new String[] {String.valueOf(from), String.valueOf(to)});
        try { while (r.moveToNext()) recs.add(r.getBlob(0)); } finally { r.close(); }
        return recs;
    }

    private static File cacheFile(Context c) { return new File(c.getFilesDir(), CACHE); }

    static synchronized List<String> readCache(Context c) {
        List<String> out = new ArrayList<>();
        File f = cacheFile(c);
        if (!f.exists()) return out;
        try (BufferedReader br = new BufferedReader(new FileReader(f))) { String ln; while ((ln = br.readLine()) != null) if (!ln.isEmpty()) out.add(ln); } catch (Throwable ignored) { }
        return out;
    }

    /** Stores one night's line in place of any line for the same bed second; keeps the newest CACHE_MAX nights. */
    static synchronized void put(Context c, String line) {
        try {
            long[] k = new long[8], k2 = new long[8];
            if (NightHrvCheck.parse(line, k) == null) return;
            List<String> keep = new ArrayList<>();
            for (String ln : readCache(c)) if (NightHrvCheck.parse(ln, k2) != null && k2[4] != k[4]) keep.add(ln);
            keep.add(line);
            Collections.sort(keep, new java.util.Comparator<String>() { @Override public int compare(String x, String y) {
                long[] a = new long[8], b = new long[8]; NightHrvCheck.parse(x, a); NightHrvCheck.parse(y, b); return Long.compare(a[4], b[4]);
            } });
            while (keep.size() > CACHE_MAX) keep.remove(0);
            File f = cacheFile(c), tmp = new File(f.getPath() + ".tmp");
            try (FileWriter w = new FileWriter(tmp)) { for (String ln : keep) w.write(ln + "\n"); }
            if (!tmp.renameTo(f)) { f.delete(); tmp.renameTo(f); }
        } catch (Throwable ignored) { }
    }
}
