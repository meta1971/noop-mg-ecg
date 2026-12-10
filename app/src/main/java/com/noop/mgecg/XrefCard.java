package com.noop.mgecg;

// FILE VERSION 0.129.0 (10 Dec 2026, XREF review): pulse arrival 'at the strap' (not 'at the wrist': a copy may sit elsewhere).
// FILE VERSION 0.129.0 (10 Dec 2026, XREF): builder X's XrefCard (replaces builder M's stub; the same entry, addTo(Activity, ViewGroup)). The MORE FROM YOUR DATA card under
//   'What the numbers mean' on the Recovery sphere page (mock-up plan.html, approved 10 Dec): five rows, each opening its own page (XrefDetail): NIGHT / DAY DIP (%), AROUSAL INDEX
//   (/ h asleep), BREATHING SWING (bpm), SETTLING AFTER WORK (s), PULSE ARRIVAL (ms, with the cuff he typed for that reading). Display only: the numbers come from XrefData on its own
//   worker thread (never the main thread); the card draws what is held at once and fills in when a load ends. Every number is labelled an estimate; too little data says so.

import android.app.Activity;
import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.lang.ref.WeakReference;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.GregorianCalendar;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

import static com.noop.mgecg.HealthViews.*;

final class XrefCard {
    private XrefCard() {}

    static final int DIP = 0, AROUSAL = 1, RSA = 2, SETTLE = 3, PAT = 4;
    static final String[] TITLE = { "NIGHT / DAY DIP", "AROUSAL INDEX", "BREATHING SWING", "SETTLING AFTER WORK", "PULSE ARRIVAL" };
    static final String[] NAME = { "Night / day dip", "Arousal index", "Breathing swing", "Settling after work", "Pulse arrival" };
    static final String[] ROW = {
            "How far your heart rate falls at night below your still daytime rate.",
            "Heart-rate surges in sleep that come with a move or a weaker pulse.",
            "How much your heart rate rises and falls with each breath asleep.",
            "Seconds for your heart rate to settle after a burst of work.",
            "ECG beat to pulse at the strap, in each ECG reading, next to your cuff." };
    static final String[] UNIT = { "%", "/ h", "bpm", "s", "ms" };
    static final String NOT_ENOUGH = "not enough data", AFTER_ECG = "after your next ECG reading", WORKING = "…";
    static final int EST_BG = 0xFF122436, EST_FG = 0xFF7CC8F6, LINE = 0x14FFFFFF;

    // ------------------------------------------------------------------ the entry builder M's 'What the numbers mean' card calls
    private static final List<WeakReference<LinearLayout>> LIVE = new ArrayList<>();      // the cards on screen (locked: the "xref" thread reads it)

    /** Adds the card to parent (the ring page's column) and starts a load when the held numbers are older than 10 minutes. Never throws. */
    static void addTo(Activity a, ViewGroup parent) {
        if (a == null || parent == null) return;
        try {
            LinearLayout card = new LinearLayout(a); card.setOrientation(LinearLayout.VERTICAL); card.setBackground(glass(a, 22));
            int p = dpi(a, 16); card.setPadding(p, p, p, p);
            fill(a, card, XrefData.held());
            if (parent instanceof LinearLayout) { LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2); lp.topMargin = dpi(a, 12); parent.addView(card, lp); }
            else parent.addView(card, new ViewGroup.LayoutParams(-1, -2));
            synchronized (LIVE) {
                for (Iterator<WeakReference<LinearLayout>> it = LIVE.iterator(); it.hasNext(); ) if (it.next().get() == null) it.remove();
                LIVE.add(new WeakReference<>(card));
            }
            XrefData.loadIfStale(a, LISTENER, false);
        } catch (Throwable ignored) { }
    }

    /** Closes any detail page owned by a (optional hook for the page's onDestroy; see X_hooks.diff). */
    static void dismissAll(Activity a) { XrefDetail.dismissAll(a); }

    private static final XrefData.Listener LISTENER = new XrefData.Listener() {
        @Override public void loaded(final XrefData.Snap s) {                    // "xref" thread: hand the new numbers to every card still on screen
            final List<LinearLayout> cards = new ArrayList<>();
            synchronized (LIVE) { for (WeakReference<LinearLayout> w : new ArrayList<>(LIVE)) { LinearLayout c = w.get(); if (c != null) cards.add(c); } }
            for (final LinearLayout c : cards) c.post(new Runnable() { @Override public void run() {
                try { Context x = c.getContext(); if (x instanceof Activity && ((Activity) x).isFinishing()) return; fill(x, c, s); } catch (Throwable ignored) { }
            } });
        }
    };

    // ------------------------------------------------------------------ the card
    static void fill(final Context a, LinearLayout card, XrefData.Snap s) {
        card.removeAllViews();
        LinearLayout head = new LinearLayout(a); head.setOrientation(LinearLayout.HORIZONTAL); head.setGravity(Gravity.CENTER_VERTICAL);
        TextView cap = tv(a, "MORE FROM YOUR DATA", 11, MUT, 400); cap.setLetterSpacing(0.16f);
        head.addView(cap, new LinearLayout.LayoutParams(0, -2, 1f));
        head.addView(estimatePill(a, "estimates"));
        card.addView(head);
        boolean loading = s == null || XrefData.busy();
        for (int m = 0; m < 5; m++) {
            View d = new View(a); d.setBackgroundColor(LINE); card.addView(d, lp(a, -1, Math.max(1, dpi(a, 1)), m == 0 ? 12 : 0));
            String[] v = rowValue(m, s, loading);
            card.addView(row(a, m, v[0], v[1], rowSub(m, s, s == null ? TimeZone.getDefault() : s.tz)));
        }
        View d = new View(a); d.setBackgroundColor(LINE); card.addView(d, lp(a, -1, Math.max(1, dpi(a, 1)), 0));
        TextView foot = tv(a, footer(s, loading), 12, MUT, 400); foot.setLineSpacing(0, 1.2f);
        card.addView(foot, lp(a, -1, -2, 12));
    }

    private static View row(final Context a, final int m, String value, String unit, String sub) {
        LinearLayout r = new LinearLayout(a); r.setOrientation(LinearLayout.HORIZONTAL); r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(0, dpi(a, 13), 0, dpi(a, 13)); r.setMinimumHeight(dpi(a, 48));
        LinearLayout l = new LinearLayout(a); l.setOrientation(LinearLayout.VERTICAL);
        TextView t = tv(a, TITLE[m], 11.5f, MUT, 500); t.setLetterSpacing(0.12f); l.addView(t);
        TextView ds = tv(a, ROW[m], 13.5f, INK, 400); ds.setLineSpacing(0, 1.15f); l.addView(ds, lp(a, -1, -2, 5));
        if (!sub.isEmpty()) l.addView(tv(a, sub, 11.5f, MUT, 400), lp(a, -1, -2, 4));
        r.addView(l, new LinearLayout.LayoutParams(0, -2, 1f));
        boolean words = unit.isEmpty();
        LinearLayout val = new LinearLayout(a); val.setOrientation(LinearLayout.HORIZONTAL); val.setGravity(Gravity.BOTTOM); val.setPadding(dpi(a, 10), 0, 0, 0);
        TextView big = tv(a, value, words ? 12 : 24, words ? MUT : INK, words ? 400 : 400);
        if (words) { big.setMaxWidth(dpi(a, 96)); big.setGravity(Gravity.END); }
        val.addView(big);
        if (!words) { TextView u = tv(a, " " + unit, 12.5f, MUT, 400); u.setPadding(0, 0, 0, dpi(a, 3)); val.addView(u); }
        r.addView(val);
        TextView chev = tv(a, "  ›", 18, MUT, 400); r.addView(chev);
        r.setContentDescription(NAME[m] + ", " + (words ? value : value + " " + unitWord(m)) + ", estimate. Opens its page.");
        r.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { if (a instanceof Activity) XrefDetail.show((Activity) a, m); } });
        HealthActivity.asButton(r);
        return r;
    }

    static String unitWord(int m) { return m == DIP ? "percent" : m == AROUSAL ? "per hour asleep" : m == RSA ? "beats per minute" : m == SETTLE ? "seconds" : "milliseconds"; }

    static TextView estimatePill(Context a, String s) {
        TextView t = tv(a, s, 12, EST_FG, 500);
        int h = dpi(a, 10), v = dpi(a, 4); t.setPadding(h, v, h, v);
        GradientDrawable g = new GradientDrawable(); g.setColor(EST_BG); g.setCornerRadius(dp(a, 12)); t.setBackground(g);
        return t;
    }

    // ------------------------------------------------------------------ the words and numbers of a row (pure: tested off the phone)
    /** {value, unit} of row m; unit "" = value is words ("not enough data", "after your next ECG reading", "…"). */
    static String[] rowValue(int m, XrefData.Snap s, boolean loading) {
        if (s == null) return new String[] { loading ? WORKING : "—", "" };
        if (m == PAT) {
            XrefData.Reading r = s.lastPat();
            if (r != null) return new String[] { fmt0(r.pat.value), UNIT[m] };
            return new String[] { loading && s.readings.isEmpty() ? WORKING : AFTER_ECG, "" };
        }
        XrefData.Unit u = m == SETTLE ? s.lastSettle() : s.lastNight();
        if (u == null) return new String[] { loading ? WORKING : NOT_ENOUGH, "" };
        double v = Double.NaN; boolean enough = false;
        if (m == DIP && u.dip != null) { v = u.dip.value; enough = u.dip.enough; }
        if (m == AROUSAL && u.ar != null) { v = u.ar.perHour; enough = u.ar.enough; }
        if (m == RSA && u.rsa != null) { v = u.rsa.value; enough = u.rsa.enough; }
        if (m == SETTLE && u.se != null) { v = u.se.value; enough = u.se.enough; }
        if (!enough || Double.isNaN(v)) return new String[] { NOT_ENOUGH, "" };
        return new String[] { m == SETTLE ? fmt0(v) : fmt1(v), UNIT[m] };
    }

    /** The small line under a row's words where its number is not from last night: settling's day, the pulse arrival's reading and cuff. "" otherwise. */
    static String rowSub(int m, XrefData.Snap s, TimeZone tz) {
        if (s == null) return "";
        if (m == SETTLE) { XrefData.Unit u = s.lastSettle(); return u == null || u.se == null ? "" : dayLabel(u.key) + " \u00b7 " + u.se.timed + " burst" + (u.se.timed == 1 ? "" : "s") + " timed"; }
        if (m == PAT) { XrefData.Reading r = s.lastPat(); return r == null ? "" : "ECG " + when(r.unix, tz) + " \u00b7 " + (r.sys > 0 ? "cuff " + r.sys + "/" + r.dia : "no cuff typed"); }
        return "";
    }

    static String footer(XrefData.Snap s, boolean loading) {
        StringBuilder b = new StringBuilder("Each row opens its own page: trend, your usual (after 7 nights), how it is worked out.");
        XrefData.Unit u = s == null ? null : s.lastNight();
        if (u != null) b.append(" Numbers from ").append(nightLabel(u.key)).append('.');
        if (s != null && !s.why.isEmpty()) b.append(' ').append(s.why);
        if (loading) b.append(" Working out the newest numbers…");
        b.append(" Estimates from the MG strap, not medical measures.");
        return b.toString();
    }

    static String fmt1(double v) { return Double.isNaN(v) ? "—" : String.format(Locale.UK, "%.1f", v).replace("-", "−"); }
    static String fmt0(double v) { return Double.isNaN(v) ? "—" : String.format(Locale.UK, "%.0f", v).replace("-", "−"); }

    /** "9–10 Dec" (or "30 Nov–1 Dec", "31 Dec–1 Jan") for the night after day key yyyy-MM-dd. */
    static String nightLabel(String key) {
        Calendar c = cal(key); if (c == null) return key;
        int d1 = c.get(Calendar.DAY_OF_MONTH), m1 = c.get(Calendar.MONTH); String mo1 = MON[m1];
        c.add(Calendar.DAY_OF_MONTH, 1);
        int d2 = c.get(Calendar.DAY_OF_MONTH), m2 = c.get(Calendar.MONTH);
        return m1 == m2 ? d1 + "–" + d2 + " " + MON[m2] : d1 + " " + mo1 + "–" + d2 + " " + MON[m2];
    }

    /** "Wed 9 Dec" for day key yyyy-MM-dd. */
    static String dayLabel(String key) { Calendar c = cal(key); return c == null ? key : DOW[c.get(Calendar.DAY_OF_WEEK) - 1] + " " + c.get(Calendar.DAY_OF_MONTH) + " " + MON[c.get(Calendar.MONTH)]; }

    /** "9" (day of month) for day key yyyy-MM-dd; the trend's ticks. */
    static String dayNum(String key) { Calendar c = cal(key); return c == null ? key : String.valueOf(c.get(Calendar.DAY_OF_MONTH)); }

    static final String[] MON = { "Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec" };
    static final String[] DOW = { "Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat" };

    private static Calendar cal(String key) {
        try { String[] p = key.split("-"); Calendar c = new GregorianCalendar(TimeZone.getTimeZone("UTC"), Locale.UK); c.clear(); c.set(Integer.parseInt(p[0]), Integer.parseInt(p[1]) - 1, Integer.parseInt(p[2]), 12, 0, 0); return c; }
        catch (Exception e) { return null; }
    }

    /** "21:44" on the local clock. */
    static String clock(long sec, TimeZone tz) { SimpleDateFormat f = new SimpleDateFormat("HH:mm", Locale.UK); f.setTimeZone(tz); return f.format(new Date(sec * 1000L)); }

    /** "Wed 9 Dec 21:44" on the local clock. */
    static String when(long sec, TimeZone tz) { SimpleDateFormat f = new SimpleDateFormat("EEE d MMM HH:mm", Locale.UK); f.setTimeZone(tz); return f.format(new Date(sec * 1000L)); }

    // ------------------------------------------------------------------ small view helpers (as HealthActivity's tv / lp)
    static int dpi(Context c, float v) { return Math.round(dp(c, v)); }
    static TextView tv(Context c, String s, float sp, int color, int weight) {
        TextView t = new TextView(c); t.setText(s); t.setTextSize(sp); t.setTextColor(UxKit.muted(c, color)); t.setTypeface(font(c, weight)); t.setIncludeFontPadding(false); return t;
    }
    static LinearLayout.LayoutParams lp(Context c, int w, int h, float topDp) { LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h); p.topMargin = dpi(c, topDp); return p; }
}
