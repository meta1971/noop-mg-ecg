package com.noop.mgecg;

// FILE VERSION 0.129.0 (10 Dec 2026, XREF review): the dip is 'at night (23:00-07:00)' (a clock window, not sleep); 'under the strap' / 'strap moved' (not 'wrist'); the pulse
//   arrival's timing says what is inferred and not measured (offset under 20 ms, ECG filter delay); one line: the Pro ECG report times the pulse PEAK, this page its FOOT;
//   lead runs and reports taken off the list are left out (XrefData).
// FILE VERSION 0.129.0 (10 Dec 2026, XREF): NEW (builder X). The page each 'More from your data' row opens (mock-up XrefB, approved 10 Dec): a full-screen dialog as the Energy and
//   Healthspan pages: the number with its estimate label and one plain sentence, three small facts, the last 7 nights (days for settling, readings for the pulse arrival) with
//   'your usual' as a grey band once 7 values exist in the 30 days before (else 'needs 7 nights'), the arousal page's surges each hour and the night strip, the bursts of the day,
//   the readings with the cuff he typed, what it is and is not, and how it is worked out (the rule lines of XrefMetrics). Display only: it reads XrefData.held(), nothing else.

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.RectF;
import android.text.SpannableString;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

import static com.noop.mgecg.HealthViews.*;

final class XrefDetail {
    private XrefDetail() {}

    static final int ORANGE = 0xFFE76624, GREEN = 0xFF00A888, BAND = 0xFF2F3A47, ASLEEP = 0xFF1F4A6B, SETTLING = 0xFF2F3A47, TICK = 0xFFC9D1DC;
    static final String[] WHAT = {
            "How much lower your heart runs at night (23:00–07:00) than when you sit still by day.",
            "Heart-rate jumps per hour asleep that came with a move or a weaker pulse.",
            "How far your heart rate rises and falls with each breath at night.",
            "Seconds for your heart rate to get back within 5 bpm of its start after a burst of movement.",
            "Time from your heart's electrical beat (ECG) to the pulse under the strap. Ordinary ECG readings only." };
    static final String[] NOT = {
            "a blood-pressure dip or a heart test.",
            "a count of wakings or a sleep-apnoea test.",
            "your HRV score; breathing pace changes it.",
            "a fitness score or a treadmill test.",
            "a blood-pressure estimate; the cuff is." };
    static final String[] HOW = { XrefMetrics.HOW_DIP, XrefMetrics.HOW_AROUSAL, XrefMetrics.HOW_RSA, XrefMetrics.HOW_SETTLE, XrefMetrics.HOW_PAT };
    static final String[] MIN = { XrefMetrics.MIN_DIP, XrefMetrics.MIN_AROUSAL, XrefMetrics.MIN_RSA, XrefMetrics.MIN_SETTLE, XrefMetrics.MIN_PAT };
    static final String[] BIG_UNIT = { "% lower at night", "per hour asleep", "bpm per breath", "s to settle", "ms to the strap" };
    static final String PAT_OPEN = "Timing within about 20 ms; fine for your own trend. The ECG and the pulse light run on the strap's one record clock (both put on its sample clock here). "
            + "The strap's own offset between the two is inferred, not measured: under one light sample (20 ms) and the same in every reading. A few ms of filter delay in the strap's ECG "
            + "may make the number a little short.";
    static final String PAT_PEAK = "The Pro ECG report's pulse arrival time is timed to the pulse's PEAK; this page times its FOOT (where it starts), so this number is the smaller of the two.";

    // ------------------------------------------------------------------ open dialogs (UI thread only), closed by dismissAll
    private static final List<WeakReference<Dialog>> OPEN = new ArrayList<>();
    static void dismissAll(Activity a) {
        for (Iterator<WeakReference<Dialog>> it = OPEN.iterator(); it.hasNext(); ) {
            Dialog d = it.next().get(); if (d == null) { it.remove(); continue; }
            if (a != null && d.getOwnerActivity() != a) continue;
            try { if (d.isShowing()) d.dismiss(); } catch (Throwable ignored) { }
            it.remove();
        }
    }

    // ------------------------------------------------------------------ the page
    static void show(final Activity a, final int m) {
        try {
            final Dialog dlg = new Dialog(a, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
            dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);
            dlg.setOwnerActivity(a);
            for (Iterator<WeakReference<Dialog>> it = OPEN.iterator(); it.hasNext(); ) if (it.next().get() == null) it.remove();
            OPEN.add(new WeakReference<>(dlg));
            LinearLayout col = new LinearLayout(a); col.setOrientation(LinearLayout.VERTICAL); col.setBackgroundColor(BG);
            int pad = XrefCard.dpi(a, 18); col.setPadding(pad, XrefCard.dpi(a, 34), pad, XrefCard.dpi(a, 40));
            TextView back = XrefCard.tv(a, "‹  More from your data", 15, BLUE, 400); back.setPadding(0, XrefCard.dpi(a, 4), XrefCard.dpi(a, 24), XrefCard.dpi(a, 12));
            back.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { dlg.dismiss(); } }); HealthActivity.asButton(back);
            col.addView(back);
            fillPage(a, col, m, XrefData.held());
            TextView close = XrefCard.tv(a, "Back to the Recovery page", 14, INK, 600); close.setGravity(Gravity.CENTER); close.setMinHeight(XrefCard.dpi(a, 48));
            android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable(); g.setColor(0x1AFFFFFF); g.setCornerRadius(dp(a, 21)); close.setBackground(g);
            close.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { dlg.dismiss(); } }); HealthActivity.asButton(close);
            col.addView(close, XrefCard.lp(a, -1, -2, 16));
            ScrollView sv = new ScrollView(a); sv.setFillViewport(true); sv.setVerticalScrollBarEnabled(false); sv.setBackgroundColor(BG); sv.addView(col);
            dlg.setContentView(sv);
            dlg.show();
        } catch (Throwable ignored) { }
    }

    private static LinearLayout card(Context a, String caps) {
        LinearLayout l = new LinearLayout(a); l.setOrientation(LinearLayout.VERTICAL); l.setBackground(glass(a, 22));
        int p = XrefCard.dpi(a, 16); l.setPadding(p, p, p, XrefCard.dpi(a, 18));
        if (caps != null) { TextView t = XrefCard.tv(a, caps, 11, MUT, 400); t.setLetterSpacing(0.16f); l.addView(t); }
        return l;
    }
    private static TextView para(Context a, String s, float sp, int col) { TextView t = XrefCard.tv(a, s, sp, col, 400); t.setLineSpacing(0, 1.25f); return t; }

    static void fillPage(Context a, LinearLayout col, int m, XrefData.Snap s) {
        TimeZone tz = s == null ? TimeZone.getDefault() : s.tz;
        Page p = page(m, s, tz);
        col.addView(XrefCard.tv(a, p.over, 13, MUT, 400), XrefCard.lp(a, -2, -2, 0));
        col.addView(XrefCard.tv(a, XrefCard.NAME[m], 28, INK, 400), XrefCard.lp(a, -2, -2, 6));

        // the number
        LinearLayout h = card(a, null);
        LinearLayout top = new LinearLayout(a); top.setOrientation(LinearLayout.HORIZONTAL); top.setGravity(Gravity.BOTTOM);
        top.addView(XrefCard.tv(a, p.big, p.bigWords ? 20 : 46, INK, p.bigWords ? 400 : 300));
        if (!p.bigWords) { TextView u = XrefCard.tv(a, "  " + BIG_UNIT[m], 15, MUT, 400); u.setPadding(0, 0, 0, XrefCard.dpi(a, 8)); top.addView(u); }
        top.addView(new View(a), new LinearLayout.LayoutParams(0, 1, 1f));
        LinearLayout pillBox = new LinearLayout(a); pillBox.setGravity(Gravity.TOP); pillBox.addView(XrefCard.estimatePill(a, "estimate"));
        top.addView(pillBox, new LinearLayout.LayoutParams(-2, -1));
        h.addView(top);
        h.addView(para(a, p.sentence, 14.5f, INK), XrefCard.lp(a, -1, -2, 10));
        if (p.facts.size() > 0) {
            View d = new View(a); d.setBackgroundColor(XrefCard.LINE); h.addView(d, XrefCard.lp(a, -1, Math.max(1, XrefCard.dpi(a, 1)), 14));
            LinearLayout fr = new LinearLayout(a); fr.setOrientation(LinearLayout.HORIZONTAL);
            for (String[] f : p.facts) {
                LinearLayout c = new LinearLayout(a); c.setOrientation(LinearLayout.VERTICAL);
                TextView k = XrefCard.tv(a, f[0], 10.5f, MUT, 500); k.setLetterSpacing(0.12f); c.addView(k);
                c.addView(XrefCard.tv(a, f[1], 17, INK, 600), XrefCard.lp(a, -2, -2, 5));
                fr.addView(c, new LinearLayout.LayoutParams(0, -2, 1f));
            }
            h.addView(fr, XrefCard.lp(a, -1, -2, 12));
        }
        col.addView(h, XrefCard.lp(a, -1, -2, 14));

        // the trend and 'your usual'
        LinearLayout tc = card(a, p.trendCaps);
        tc.addView(new Spark(a, p.trendV, p.trendL, p.band, m == XrefCard.SETTLE || m == XrefCard.PAT ? 0 : 1, BLUE), XrefCard.lp(a, -1, XrefCard.dpi(a, 112), 12));
        tc.addView(para(a, p.usualText, 12, MUT), XrefCard.lp(a, -1, -2, 8));
        if (m == XrefCard.PAT && p.cuffV != null) {
            TextView ct = XrefCard.tv(a, "CUFF TOP (mmHg), the same readings", 10.5f, MUT, 500); ct.setLetterSpacing(0.12f); tc.addView(ct, XrefCard.lp(a, -2, -2, 14));
            tc.addView(new Spark(a, p.cuffV, p.trendL, null, 0, 0xFFC9D1DC), XrefCard.lp(a, -1, XrefCard.dpi(a, 90), 6));
        }
        col.addView(tc, XrefCard.lp(a, -1, -2, 12));

        // the arousal night
        if (m == XrefCard.AROUSAL && p.ar != null && p.ar.hAll.length > 0) {
            LinearLayout hb = card(a, "SURGES EACH HOUR");
            hb.addView(new HourBars(a, p.ar, p.hourLab), XrefCard.lp(a, -1, XrefCard.dpi(a, 150), 12));
            hb.addView(legend(a, new int[] { BLUE, ORANGE, GREEN }, new String[] { "Move + weaker pulse", "One of them", "Neither" }), XrefCard.lp(a, -1, -2, 10));
            hb.addView(para(a, p.hourNote, 12, MUT), XrefCard.lp(a, -1, -2, 8));
            col.addView(hb, XrefCard.lp(a, -1, -2, 12));
            if (p.tl != null && p.tl.length() > 0) {
                LinearLayout tl = card(a, "THE NIGHT, " + p.tlRange);
                tl.addView(new Strip(a, p.tl, p.tl0, p.ar, tz), XrefCard.lp(a, -1, XrefCard.dpi(a, 92), 12));
                tl.addView(legend(a, new int[] { ASLEEP, SETTLING, TICK, BLUE }, new String[] { "Asleep (strap)", "Settling", "Strap moved (over 0.05 g)", "Surge" }), XrefCard.lp(a, -1, -2, 10));
                if (p.awakeNote.length() > 0) tl.addView(para(a, p.awakeNote, 12, MUT), XrefCard.lp(a, -1, -2, 8));
                col.addView(tl, XrefCard.lp(a, -1, -2, 12));
            }
        }

        // lists: the bursts of the day, the readings
        if (p.listCaps != null && p.list.size() > 0) {
            LinearLayout lc = card(a, p.listCaps);
            for (String[] r : p.list) {
                LinearLayout row = new LinearLayout(a); row.setOrientation(LinearLayout.HORIZONTAL);
                row.addView(XrefCard.tv(a, r[0], 13, INK, 400), new LinearLayout.LayoutParams(0, -2, 1f));
                row.addView(XrefCard.tv(a, r[1], 13, r[1].startsWith("not") || r[1].startsWith("no ") ? MUT : INK, 600));
                lc.addView(row, XrefCard.lp(a, -1, -2, 10));
                if (r.length > 2 && r[2].length() > 0) lc.addView(XrefCard.tv(a, r[2], 11.5f, MUT, 400), XrefCard.lp(a, -1, -2, 3));
            }
            col.addView(lc, XrefCard.lp(a, -1, -2, 12));
        }

        // what it is, how it is worked out
        LinearLayout wc = card(a, "WHAT IT IS");
        wc.addView(para(a, WHAT[m], 14, INK), XrefCard.lp(a, -1, -2, 8));
        SpannableString ns = new SpannableString("Not " + NOT[m]); ns.setSpan(new StyleSpan(android.graphics.Typeface.BOLD), 0, 3, 0);
        TextView nt = para(a, "", 13, INK); nt.setText(ns); wc.addView(nt, XrefCard.lp(a, -1, -2, 8));
        if (p.note.length() > 0) wc.addView(para(a, p.note, 12.5f, MUT), XrefCard.lp(a, -1, -2, 8));
        col.addView(wc, XrefCard.lp(a, -1, -2, 12));
        LinearLayout hc = card(a, "HOW IT IS WORKED OUT");
        hc.addView(para(a, HOW[m], 12.5f, INK), XrefCard.lp(a, -1, -2, 8));
        hc.addView(para(a, MIN[m] + " Less than that shows 'not enough data', never a number.", 12, MUT), XrefCard.lp(a, -1, -2, 8));
        if (p.extraHow.length() > 0) hc.addView(para(a, p.extraHow, 12, MUT), XrefCard.lp(a, -1, -2, 8));
        col.addView(hc, XrefCard.lp(a, -1, -2, 12));
        TextView foot = para(a, p.foot, 11.5f, MUT); foot.setGravity(Gravity.CENTER);
        col.addView(foot, XrefCard.lp(a, -1, -2, 16));
    }

    private static View legend(Context a, int[] col, String[] txt) {
        StringBuilder b = new StringBuilder(); List<int[]> spans = new ArrayList<>();
        for (int i = 0; i < txt.length; i++) { if (i > 0) b.append("    "); spans.add(new int[] { b.length(), col[i] }); b.append("■ ").append(txt[i]); }
        SpannableString ss = new SpannableString(b.toString()); for (int[] sp : spans) ss.setSpan(new ForegroundColorSpan(sp[1]), sp[0], sp[0] + 1, 0);
        TextView t = XrefCard.tv(a, "", 11.5f, MUT, 400); t.setText(ss); t.setLineSpacing(0, 1.3f); return t;
    }

    // ------------------------------------------------------------------ what each page says (pure: tested off the phone)
    static final class Page {
        String note = "", over = "", big = "—", sentence = "", trendCaps = "LAST 7 NIGHTS", usualText = "", hourNote = "", awakeNote = "", tlRange = "", listCaps, extraHow = "", foot = "";
        boolean bigWords; final List<String[]> facts = new ArrayList<>(), list = new ArrayList<>();
        double[] trendV = new double[0], cuffV; String[] trendL = new String[0], hourLab = new String[0]; double[] band; XrefMetrics.Arousal ar; String tl; long tl0;
    }

    static Page page(int m, XrefData.Snap s, TimeZone tz) {
        Page p = new Page();
        p.foot = "From the MG strap's own records on this phone" + (m == XrefCard.PAT ? " (its ECG and pulse-light records of each reading)" : " (heart rate, beat intervals, movement, pulse strength, sleep state)") + ". Estimate, not a medical measure.";
        if (s == null) { p.big = XrefCard.WORKING; p.bigWords = true; p.sentence = "Working out your numbers… Come back in a minute."; return p; }
        if (m == XrefCard.PAT) return patPage(p, s, tz);
        XrefData.Unit u = m == XrefCard.SETTLE ? s.lastSettle() : s.lastNight();
        if (u == null) { p.big = XrefCard.NOT_ENOUGH; p.bigWords = true; p.sentence = (s.why.isEmpty() ? "No finished night in the strap's records on this phone yet." : s.why) + " " + MIN[m]; return p; }
        p.over = m == XrefCard.SETTLE ? XrefCard.dayLabel(u.key) + " · 07:00–21:00" : "Night of " + XrefCard.dayLabel(u.key) + " · from your " + XrefCard.nightLabel(u.key) + " data";
        // the trend: the 7 units up to this one, and 'your usual' from the units in the 30 days before it
        List<XrefData.Unit> all = s.units; int at = all.indexOf(u);
        int from = Math.max(0, at - 6); int n = at - from + 1;
        p.trendV = new double[n]; p.trendL = new String[n];
        for (int i = 0; i < n; i++) { XrefData.Unit x = all.get(from + i); p.trendV[i] = value(m, x); p.trendL[i] = XrefCard.dayNum(x.key); }
        long[] st = new long[all.size()]; double[] vv = new double[all.size()];
        for (int i = 0; i < all.size(); i++) { st[i] = all.get(i).d0; vv[i] = value(m, all.get(i)); }
        double[] band = XrefMetrics.usual(st, vv, u.d0, 30);
        int have = 0; for (int i = 0; i < all.size(); i++) if (st[i] < u.d0 && st[i] >= u.d0 - 30 * 86400L && !Double.isNaN(vv[i])) have++;
        String unitW = m == XrefCard.DIP ? " %" : m == XrefCard.AROUSAL ? " /h" : m == XrefCard.RSA ? " bpm" : " s";
        String things = m == XrefCard.SETTLE ? "days" : "nights";
        p.trendCaps = m == XrefCard.SETTLE ? "LAST 7 DAYS" : "LAST 7 NIGHTS";
        if (band != null) { p.band = band; p.usualText = "Grey band: your usual, the middle half of your " + (int) band[3] + " " + things + " in the 30 days before: " + fmt(m, band[0]) + "–" + fmt(m, band[2]) + unitW + ". Blue: each " + (m == XrefCard.SETTLE ? "day" : "night") + "; the last dot is the one above."; }
        else p.usualText = "Your usual: needs 7 " + things + " (" + have + " so far). Blue: each " + (m == XrefCard.SETTLE ? "day" : "night") + "; the last dot is the one above.";
        if (m == XrefCard.DIP) dipPage(p, u);
        else if (m == XrefCard.AROUSAL) arousalPage(p, u, tz);
        else if (m == XrefCard.RSA) rsaPage(p, u);
        else settlePage(p, u, tz);
        return p;
    }

    static double value(int m, XrefData.Unit x) {
        if (m == XrefCard.DIP) return x.dip != null && x.dip.enough ? x.dip.value : Double.NaN;
        if (m == XrefCard.AROUSAL) return x.ar != null && x.ar.enough ? x.ar.perHour : Double.NaN;
        if (m == XrefCard.RSA) return x.rsa != null && x.rsa.enough ? x.rsa.value : Double.NaN;
        return x.se != null && x.se.enough ? x.se.value : Double.NaN;
    }

    static String fmt(int m, double v) { return m == XrefCard.SETTLE || m == XrefCard.PAT ? XrefCard.fmt0(v) : XrefCard.fmt1(v); }
    private static String bpm(double v) { return Double.isNaN(v) ? "—" : String.format(Locale.UK, "%.1f", v); }
    static String hm(double hours) { long mins = Math.round(hours * 60); return mins / 60 + " h " + String.format(Locale.UK, "%02d", mins % 60); }

    private static void dipPage(Page p, XrefData.Unit u) {
        XrefMetrics.Dip d = u.dip;
        if (d == null || !d.enough) { p.big = XrefCard.NOT_ENOUGH; p.bigWords = true; p.sentence = "Not enough data that night or day: " + (d == null ? 0 : d.nWin) + " usable 5-minute stretches at night, " + (d == null ? 0 : d.nStill) + " still minutes by day. " + XrefMetrics.MIN_DIP; return; }
        p.big = XrefCard.fmt1(d.value);
        p.sentence = "Night " + bpm(d.night) + " · day " + bpm(d.day) + " bpm. Your heart ran " + XrefCard.fmt1(Math.abs(d.value)) + " % " + (d.value >= 0 ? "lower" : "higher") + " at night (23:00–07:00) than in still, awake minutes the day before.";
        p.facts.add(new String[] { "NIGHT", bpm(d.night) + " bpm" }); p.facts.add(new String[] { "STILL DAY", bpm(d.day) + " bpm" }); p.facts.add(new String[] { "STILL MINUTES", String.valueOf(d.nStill) });
        p.extraHow = "That night: " + d.nWin + " five-minute stretches with pulse lock; that day: " + d.nStill + " still, awake minutes.";
    }

    private static void arousalPage(Page p, XrefData.Unit u, TimeZone tz) {
        XrefMetrics.Arousal a = u.ar; p.ar = a;
        if (a == null) { p.big = XrefCard.NOT_ENOUGH; p.bigWords = true; p.sentence = XrefMetrics.MIN_AROUSAL; return; }
        if (!a.enough) { p.big = XrefCard.NOT_ENOUGH; p.bigWords = true; p.sentence = "Only " + hm(a.hoursAsleep) + " asleep with the strap's heart rate that night. " + XrefMetrics.MIN_AROUSAL; }
        else {
            p.big = XrefCard.fmt1(a.perHour);
            p.sentence = a.surges + " heart-rate surge" + (a.surges == 1 ? "" : "s") + " in " + hm(a.hoursAsleep) + " asleep; " + (a.with == a.surges ? (a.surges == 1 ? "it came" : "all " + a.surges + " came") : a.with + " came") + " with a move or a weaker pulse (" + a.both + " with both).";
        }
        long three = clockAt(u.n1, tz, 3);
        int after = 0; long first = 0; for (XrefMetrics.Surge x : a.list) { if (x.t >= three) after++; if (first == 0) first = x.t; }
        p.facts.add(new String[] { "TYPICAL JUMP", Double.isNaN(a.riseMed) ? "—" : "+" + Math.round(a.riseMed) + " bpm" });
        p.facts.add(new String[] { "AFTER 03:00", after + " of " + a.surges });
        p.facts.add(new String[] { "FIRST ONE", first == 0 ? "—" : XrefCard.clock(first, tz) });
        int H = a.hAll.length; p.hourLab = new String[H];
        for (int i = 0; i < H; i++) p.hourLab[i] = XrefCard.clock(a.a0 + 3600L * i, tz).substring(0, 2);
        p.hourNote = H == 0 ? "" : "Asleep " + a.hAsleepMin[0] + " min in the " + p.hourLab[0] + ":00 hour, " + a.hAsleepMin[H - 1] + " min in the " + p.hourLab[H - 1] + ":00 hour." + (H != 8 ? " " + H + " hours: the clocks changed that night." : "");
        p.tl = u.tl; p.tl0 = u.tl0; p.tlRange = XrefCard.clock(u.tl0, tz) + "–" + XrefCard.clock(u.n1, tz);
        p.awakeNote = awakeNote(u.tl, u.tl0, u.n0, tz);
        p.extraHow = "Chance check: at sleeping moments taken every 30 s, " + (Double.isNaN(a.chancePct) ? "—" : Math.round(a.chancePct) + " %") + " have a move or a weaker pulse in the same window; your surges: " + a.with + " of " + a.surges
                + ". The strap's own heart rate is smoothed, so it finds fewer and later surges than a chest strap would (on 9–10 Dec: 24 against the chest strap's 29, 15 the same).";
    }

    /** "Awake 01:47–02:02." from the minute strip (stretches of 5+ minutes not asleep between the first and last asleep minute after n0). Pure. */
    static String awakeNote(String tl, long tl0, long n0, TimeZone tz) {
        if (tl == null || tl.isEmpty()) return "";
        int first = -1, last = -1;
        for (int i = 0; i < tl.length(); i++) { char c = tl.charAt(i); if ((c == '2' || c == 'C') && tl0 + 60L * i >= n0 - 3600L) { if (first < 0) first = i; last = i; } }
        if (first < 0) return "The strap did not call you asleep in this stretch.";
        StringBuilder b = new StringBuilder("Asleep (strap) from " + XrefCard.clock(tl0 + 60L * first, tz) + " to " + XrefCard.clock(tl0 + 60L * (last + 1), tz) + ".");
        List<String> aw = new ArrayList<>();
        for (int i = first; i <= last; ) {
            char c = tl.charAt(i); if (c == '2' || c == 'C') { i++; continue; }
            int j = i; while (j <= last && tl.charAt(j) != '2' && tl.charAt(j) != 'C') j++;
            if (j - i >= 5) aw.add(XrefCard.clock(tl0 + 60L * i, tz) + "–" + XrefCard.clock(tl0 + 60L * j, tz));
            i = j;
        }
        if (!aw.isEmpty()) { b.append(" Not asleep ").append(aw.get(0)); for (int k = 1; k < Math.min(4, aw.size()); k++) b.append(", ").append(aw.get(k)); if (aw.size() > 4) b.append(" and ").append(aw.size() - 4).append(" more"); b.append('.'); }
        return b.toString();
    }

    /** The second at hour h:00 on the local day of sec (h = 3 for 'after 03:00' of a night ending at sec). Pure. */
    static long clockAt(long sec, TimeZone tz, int h) {
        Calendar c = new GregorianCalendar(tz, Locale.UK); c.setTimeInMillis(sec * 1000L); c.set(Calendar.HOUR_OF_DAY, h); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis() / 1000L;
    }

    private static void rsaPage(Page p, XrefData.Unit u) {
        XrefMetrics.Rsa r = u.rsa;
        if (r == null || !r.enough) { p.big = XrefCard.NOT_ENOUGH; p.bigWords = true; p.sentence = "Only " + (r == null ? 0 : r.windows) + " still, asleep 5-minute stretches with beat intervals that night. " + XrefMetrics.MIN_RSA; return; }
        p.big = XrefCard.fmt1(r.value);
        p.sentence = "Per breath, asleep and still: the median of " + r.windows + " five-minute stretches, at about " + bpm(r.breathsPerMin) + " breaths a minute.";
        p.facts.add(new String[] { "BREATHS", bpm(r.breathsPerMin) + " /min" }); p.facts.add(new String[] { "STRETCHES", String.valueOf(r.windows) });
        p.facts.add(new String[] { "MIDDLE HALF", XrefCard.fmt1(r.q25) + "–" + XrefCard.fmt1(r.q75) });
        p.extraHow = "From the strap's own beat intervals (optical); on 9–10 Dec the chest strap's ECG gave 1.1 bpm where the strap gave 1.3.";
    }

    private static void settlePage(Page p, XrefData.Unit u, TimeZone tz) {
        XrefMetrics.Settle se = u.se;
        if (se == null || !se.enough) { p.big = XrefCard.NOT_ENOUGH; p.bigWords = true; p.sentence = (se == null ? 0 : se.timed) + " timed burst" + (se != null && se.timed == 1 ? "" : "s") + " that day. " + XrefMetrics.MIN_SETTLE; }
        else { p.big = XrefCard.fmt0(se.value); p.sentence = se.timed + " burst" + (se.timed == 1 ? "" : "s") + " timed" + (se.bursts > se.timed ? " (" + (se.bursts - se.timed) + " more did not settle within 3 minutes)" : "") + "; the middle half took " + XrefCard.fmt0(se.q25) + "–" + XrefCard.fmt0(se.q75) + " s."; }
        if (se == null) return;
        int longest = 0; for (XrefMetrics.Burst b : se.list) longest = Math.max(longest, b.dur);
        p.facts.add(new String[] { "BURSTS", String.valueOf(se.bursts) }); p.facts.add(new String[] { "TIMED", String.valueOf(se.timed) }); p.facts.add(new String[] { "LONGEST BURST", longest + " s" });
        p.listCaps = "THE BURSTS";
        for (XrefMetrics.Burst b : se.list)
            p.list.add(new String[] { XrefCard.clock(b.t, tz) + "  ·  " + b.dur + " s moving", Double.isNaN(b.lat) ? "not within 3 min" : XrefCard.fmt0(b.lat) + " s", "heart rate " + Math.round(b.base) + " before, up to " + Math.round(b.peak) + " bpm" });
    }

    private static Page patPage(Page p, XrefData.Snap s, TimeZone tz) {
        XrefData.Reading r = s.lastPat();
        p.trendCaps = "LAST 7 READINGS"; p.listCaps = "THE READINGS";
        List<XrefData.Reading> rs = s.readings; int n = Math.min(XrefData.READINGS_SHOWN, rs.size()), from = rs.size() - n;
        if (r == null) {
            p.big = XrefCard.AFTER_ECG; p.bigWords = true; p.over = "ECG readings only";
            String why = rs.isEmpty() ? "No ECG reading on this phone yet." : rs.get(rs.size() - 1).why;
            p.sentence = "The pulse arrival is measured in each ECG reading, from the strap's ECG and its pulse-light record of that reading. " + (why.isEmpty() ? XrefMetrics.MIN_PAT : why);
        } else {
            p.over = "ECG reading, " + XrefCard.when(r.unix, tz);
            p.big = XrefCard.fmt0(r.pat.value);
            p.sentence = "Median of " + r.pat.beats + " still beats; the middle half " + XrefCard.fmt0(r.pat.q25) + "–" + XrefCard.fmt0(r.pat.q75) + " ms." + (r.sys > 0 ? " Cuff you typed: " + r.sys + "/" + r.dia + "." : " No cuff reading typed for it.") + " Timing within about 20 ms; fine for your own trend.";
            p.facts.add(new String[] { "CUFF YOU TYPED", r.sys > 0 ? r.sys + "/" + r.dia : "none" }); p.facts.add(new String[] { "STILL BEATS", String.valueOf(r.pat.beats) }); p.facts.add(new String[] { "ECG BEATS", String.valueOf(r.pat.rPeaks) });
        }
        p.trendV = new double[n]; p.trendL = new String[n]; boolean anyCuff = false; double[] cuff = new double[n];
        for (int i = 0; i < n; i++) {
            XrefData.Reading x = rs.get(from + i);
            p.trendV[i] = x.pat != null && x.pat.enough ? x.pat.value : Double.NaN; p.trendL[i] = dayOf(x.unix, tz);
            cuff[i] = x.sys > 0 ? x.sys : Double.NaN; if (x.sys > 0) anyCuff = true;
        }
        if (anyCuff) p.cuffV = cuff;
        long[] st = new long[rs.size()]; double[] vv = new double[rs.size()]; for (int i = 0; i < rs.size(); i++) { st[i] = rs.get(i).unix; vv[i] = rs.get(i).pat != null && rs.get(i).pat.enough ? rs.get(i).pat.value : Double.NaN; }
        long cut = r == null ? Long.MAX_VALUE / 4 : r.unix;
        double[] band = XrefMetrics.usual(st, vv, cut, 30);
        int have = 0; for (int i = 0; i < st.length; i++) if (st[i] < cut && st[i] >= cut - 30 * 86400L && !Double.isNaN(vv[i])) have++;
        if (band != null) { p.band = band; p.usualText = "Grey band: your usual, the middle half of your " + (int) band[3] + " readings in the 30 days before: " + XrefCard.fmt0(band[0]) + "–" + XrefCard.fmt0(band[2]) + " ms. Blue: each reading."; }
        else p.usualText = "Your usual: needs 7 readings (" + have + " so far). Blue: each reading" + (anyCuff ? "; grey below: the cuff's top number you typed for it." : ".");
        for (int i = rs.size() - 1; i >= from; i--) {
            XrefData.Reading x = rs.get(i);
            String v = x.pat != null && x.pat.enough ? XrefCard.fmt0(x.pat.value) + " ms" : x.why.equals(XrefData.NO_R20) ? "no pulse-light record yet" : "not enough data";
            String sub = (x.pat != null && x.pat.beats > 0 ? x.pat.beats + " still beats" + (x.pat.enough ? ", middle half " + XrefCard.fmt0(x.pat.q25) + "–" + XrefCard.fmt0(x.pat.q75) + " ms" : "") : x.why) + (x.sys > 0 ? " · cuff " + x.sys + "/" + x.dia : "");
            p.list.add(new String[] { XrefCard.when(x.unix, tz), v, sub });
        }
        p.note = PAT_PEAK;
        p.extraHow = PAT_OPEN + " Only ordinary readings count: lead runs (another body place or posture), Lab runs and reports taken off the list are left out. Cuff: the one you typed before or after that ECG (from 10 minutes before its start to 20 minutes after).";
        return p;
    }

    private static String dayOf(long sec, TimeZone tz) { Calendar c = new GregorianCalendar(tz, Locale.UK); c.setTimeInMillis(sec * 1000L); return String.valueOf(c.get(Calendar.DAY_OF_MONTH)); }

    // ------------------------------------------------------------------ views
    /** The trend: one dot per value (NaN = a gap), joined; the grey band = 'your usual' (p25-p75) with its median dashed; the last value written above its dot. */
    static final class Spark extends View {
        private final double[] v; private final String[] lab; private final double[] band; private final int dec, color;
        Spark(Context c, double[] v, String[] lab, double[] band, int dec, int color) { super(c); this.v = v; this.lab = lab; this.band = band; this.dec = dec; this.color = color; }
        @Override protected void onDraw(Canvas cv) {
            try {
                Context c = getContext(); float dn = dp(c, 1), w = getWidth(), h = getHeight(), top = 18 * dn, bot = h - 18 * dn, l = 8 * dn, r = w - 8 * dn;
                int n = v.length; if (n == 0) return;
                double lo = Double.NaN, hi = Double.NaN;
                for (double x : v) if (!Double.isNaN(x)) { lo = Double.isNaN(lo) ? x : Math.min(lo, x); hi = Double.isNaN(hi) ? x : Math.max(hi, x); }
                if (band != null) { lo = Double.isNaN(lo) ? band[0] : Math.min(lo, band[0]); hi = Double.isNaN(hi) ? band[2] : Math.max(hi, band[2]); }
                Paint lp = paint(MUT); lp.setTextSize(10 * dn); lp.setTypeface(font(c, 400)); lp.setTextAlign(Paint.Align.CENTER);
                float slot = n == 1 ? 0 : (r - l) / (n - 1);
                if (Double.isNaN(lo)) { lp.setTextAlign(Paint.Align.LEFT); cv.drawText("No values yet.", l, (top + bot) / 2, lp); return; }
                if (hi - lo < 1e-9) { lo -= 1; hi += 1; } double pad = (hi - lo) * 0.12; lo -= pad; hi += pad;
                final double flo = lo, fhi = hi; final float ftop = top, fbot = bot;
                if (band != null) {
                    Paint b = new Paint(Paint.ANTI_ALIAS_FLAG); b.setColor(alpha(BAND, 0.9f));
                    cv.drawRoundRect(new RectF(l - 4 * dn, y(band[2], flo, fhi, ftop, fbot), r + 4 * dn, y(band[0], flo, fhi, ftop, fbot)), 3 * dn, 3 * dn, b);
                    Paint d = new Paint(Paint.ANTI_ALIAS_FLAG); d.setStyle(Paint.Style.STROKE); d.setColor(0x66FFFFFF); d.setStrokeWidth(dn); d.setPathEffect(new DashPathEffect(new float[] { 4 * dn, 4 * dn }, 0));
                    float my = y(band[1], flo, fhi, ftop, fbot); cv.drawLine(l - 4 * dn, my, r + 4 * dn, my, d);
                }
                Paint ln = new Paint(Paint.ANTI_ALIAS_FLAG); ln.setColor(color); ln.setStrokeWidth(1.8f * dn); ln.setStyle(Paint.Style.STROKE);
                Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG); dot.setColor(color);
                for (int i = 0; i + 1 < n; i++) if (!Double.isNaN(v[i]) && !Double.isNaN(v[i + 1])) cv.drawLine(l + slot * i, y(v[i], flo, fhi, ftop, fbot), l + slot * (i + 1), y(v[i + 1], flo, fhi, ftop, fbot), ln);
                for (int i = 0; i < n; i++) {
                    float x = n == 1 ? (l + r) / 2 : l + slot * i;
                    if (!Double.isNaN(v[i])) cv.drawCircle(x, y(v[i], flo, fhi, ftop, fbot), (i == n - 1 ? 4.5f : 3f) * dn, dot);
                    else { Paint g = paint(0x55FFFFFF); cv.drawCircle(x, bot, 1.5f * dn, g); }
                    if (lab != null && i < lab.length && lab[i] != null) { lp.setColor(i == n - 1 ? INK : MUT); cv.drawText(lab[i], x, h - 4 * dn, lp); }
                }
                int last = n - 1;
                if (!Double.isNaN(v[last])) {
                    Paint vp = paint(INK); vp.setTextSize(11 * dn); vp.setTypeface(font(c, 600)); vp.setTextAlign(n == 1 ? Paint.Align.CENTER : Paint.Align.RIGHT);
                    float x = n == 1 ? (l + r) / 2 : l + slot * last;
                    cv.drawText(dec == 0 ? XrefCard.fmt0(v[last]) : XrefCard.fmt1(v[last]), x, y(v[last], flo, fhi, ftop, fbot) - 8 * dn, vp);
                }
            } catch (Throwable ignored) { }
        }
        private static float y(double val, double lo, double hi, float top, float bot) { return (float) (bot - (bot - top) * (val - lo) / (hi - lo)); }
    }

    /** Surges each hour: stacked bars, move + weaker pulse (blue), one of them (orange), neither (green); the count above, the clock hour under. */
    static final class HourBars extends View {
        private final XrefMetrics.Arousal a; private final String[] lab;
        HourBars(Context c, XrefMetrics.Arousal a, String[] lab) { super(c); this.a = a; this.lab = lab; }
        @Override protected void onDraw(Canvas cv) {
            try {
                Context c = getContext(); float dn = dp(c, 1), w = getWidth(), h = getHeight(), top = 16 * dn, bot = h - 18 * dn, l = 22 * dn;
                int n = a.hAll.length; if (n == 0) return; int mx = 4; for (int v : a.hAll) mx = Math.max(mx, v); mx = (mx + 3) / 4 * 4;
                Paint gl = paint(0x14FFFFFF); gl.setStrokeWidth(dn);
                Paint tx = paint(MUT); tx.setTextSize(9.5f * dn); tx.setTypeface(font(c, 400));
                for (int k = 0; k <= 4; k++) { float y = bot - (bot - top) * k / 4f; cv.drawLine(l, y, w, y, gl); tx.setTextAlign(Paint.Align.RIGHT); cv.drawText(String.valueOf(mx * k / 4), l - 5 * dn, y + 3 * dn, tx); }
                float slot = (w - l) / n, bw = slot * 0.56f; Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
                Paint val = paint(INK); val.setTextSize(11 * dn); val.setTypeface(font(c, 600)); val.setTextAlign(Paint.Align.CENTER);
                for (int i = 0; i < n; i++) {
                    float cx = l + slot * i + slot / 2, y = bot;
                    int[] parts = { a.hBoth[i], a.hOne[i], a.hNone[i] }; int[] cols = { BLUE, ORANGE, GREEN };
                    for (int k = 0; k < 3; k++) { if (parts[k] <= 0) continue; float hh = (bot - top) * parts[k] / mx; p.setColor(cols[k]); cv.drawRoundRect(new RectF(cx - bw / 2, y - hh, cx + bw / 2, y), 2 * dn, 2 * dn, p); y -= hh; }
                    val.setColor(a.hAll[i] == 0 ? MUT : INK); cv.drawText(String.valueOf(a.hAll[i]), cx, y - 4 * dn, val);
                    tx.setTextAlign(Paint.Align.CENTER); if (lab != null && i < lab.length) cv.drawText(lab[i], cx, h - 4 * dn, tx);
                }
            } catch (Throwable ignored) { }
        }
    }

    /** The night strip: surges (dots), asleep / settling band, strap moves (ticks), the clock every 2 hours. tl = XrefMetrics.timeline, one character a minute from tl0. */
    static final class Strip extends View {
        private final String tl; private final long tl0; private final XrefMetrics.Arousal a; private final TimeZone tz;
        Strip(Context c, String tl, long tl0, XrefMetrics.Arousal a, TimeZone tz) { super(c); this.tl = tl; this.tl0 = tl0; this.a = a; this.tz = tz; }
        @Override protected void onDraw(Canvas cv) {
            try {
                Context c = getContext(); float dn = dp(c, 1), w = getWidth(), h = getHeight(); int n = tl.length(); if (n == 0) return;
                float px = w / n, ySurge = 10 * dn, yBand0 = 22 * dn, yBand1 = 44 * dn, yMove0 = 52 * dn, yMove1 = 66 * dn;
                Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
                for (int i = 0; i < n; i++) {
                    char ch = tl.charAt(i); float x = i * px;
                    if (ch == '2' || ch == 'C') { p.setColor(ASLEEP); cv.drawRect(x, yBand0, x + px + 0.5f, yBand1, p); }
                    else if (ch == '1' || ch == 'B') { p.setColor(SETTLING); cv.drawRect(x, yBand0, x + px + 0.5f, yBand1, p); }
                    else { p.setColor(0x0DFFFFFF); cv.drawRect(x, yBand0, x + px + 0.5f, yBand1, p); }
                    if (ch == 'A' || ch == 'B' || ch == 'C') { p.setColor(TICK); cv.drawRect(x + px * 0.2f, yMove0, x + px * 0.2f + Math.max(dn, px * 0.6f), yMove1, p); }
                }
                if (a != null) { p.setColor(BLUE); for (XrefMetrics.Surge s : a.list) { float x = (s.t - tl0) / 60f * px; if (x >= 0 && x <= w) cv.drawCircle(x, ySurge, 2.6f * dn, p); } }
                Paint tx = paint(MUT); tx.setTextSize(9.5f * dn); tx.setTypeface(font(c, 400)); tx.setTextAlign(Paint.Align.CENTER);
                Calendar k = new GregorianCalendar(tz, Locale.UK); k.setTimeInMillis(tl0 * 1000L); k.set(Calendar.MINUTE, 0); k.set(Calendar.SECOND, 0); k.set(Calendar.MILLISECOND, 0);
                for (int g = 0; g < 14; g++) {
                    long t = k.getTimeInMillis() / 1000L; float x = (t - tl0) / 60f * px;
                    if (x >= 0 && x <= w && k.get(Calendar.HOUR_OF_DAY) % 2 == 0) cv.drawText(String.format(Locale.UK, "%02d", k.get(Calendar.HOUR_OF_DAY)), Math.max(8 * dn, Math.min(w - 8 * dn, x)), h - 4 * dn, tx);
                    k.add(Calendar.HOUR_OF_DAY, 1);
                }
            } catch (Throwable ignored) { }
        }
    }
}
