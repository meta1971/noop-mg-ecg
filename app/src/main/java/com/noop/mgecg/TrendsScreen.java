package com.noop.mgecg;
// FILE VERSION 0.151.0 (23 Dec 2026): (LIGHT) one line: 'See it in light' under the title (LightGate). Nothing else changes.
// FILE VERSION 0.151.0 (23 Dec 2026): (GUESS) the sealed guess line under the night cards (GuessPage.link).
// FILE VERSION 0.148.0 (21 Dec 2026): (K) FIX ROUND ring text (coordinator's decision): 'Two or more at once is the stronger sign.' under the big Trends ring's count line (TrendChange.RING_TWO); display only, the ring's rule unchanged.
// FILE VERSION 0.148.0 (21 Dec 2026): (K) WHAT CHANGED at the top, noise-aware and in plain words (TrendChange: the last 7 days' mean vs the 30 days before, and the last 30 vs the 60 before, in units of each measure's own wobble; |z| >= 2 named, ranked, with common causes; the rest 'steady'); the range chips under it; each card a 7-night line, a long-term line, 'what it is' and 'how much to trust it'; the detail a HOW MUCH TO TRUST THIS card; a ring note; 'Early beats' explained. Display only.
// FILE VERSION 0.148.0 (21 Dec 2026): (E) a 'HOW YOU FELT (MORNINGS)' card under the Recovery card (MorningFeel.trendLines: dots 1-5 per rated morning with that night's recovery; read off the main thread).
// FILE VERSION 0.148.0 (21 Dec 2026): (D) an 'HRV BALANCE (7 NIGHTS) · RESEARCH' card above HRV STEADINESS (HrvBalance.line / NOTE: 7-night mean ln night RMSSD against mean +- 0.5 SD of the nights in the 30 days before). Text only.
// FILE VERSION 0.147.0 (19 Dec 2026): (C11) 'in %' for the sleep pulse scatter text (FIX-B). (M1) the ECG card notes add TrendText.labLine (the lab / test readings left out; merge of FIX-B's NEEDS).
// FILE VERSION 0.145.0 (17 Dec 2026): (NIGHTZ) OVERNIGHT 2 (agent nightz): an 'HRV STEADINESS (7 NIGHTS) · RESEARCH' card above NIGHTS (HrvSteady.line / NOTE: 100 x SD / mean of ln night RMSSD, 5 or more nights in the last 7 days, against his own usual band). Text only.
// FILE VERSION 0.130.0 (11 Dec 2026): (TRENDSSTALL) show() no longer calls TrendSeries.rhythm on the main thread: the Sleep pulse scatter is read on its own thread ("trends-rhythm") and added to the night series before a second render (7 Dec 20:29: 12.6 s main-thread stall in ensureTable, A748.3).
// FILE VERSION 0.129.0 (10 Dec 2026): (MEANING 0.129.0, builder M) the Trends ring page (show(a, d, true)) gets 'WHAT THE NUMBERS MEAN' under the ring card (RingMeaning.trends, refilled with the ring's model on each redraw); nothing else changes.
// FILE VERSION 0.122.0 (7 Dec 2026): (B122-R) usualOf passes the series' decimals: inside / outside judged at the printed precision (UsualRule).
// FILE VERSION 0.117.0 (6 Dec 2026): (B1) ECG cards on Baseline's usual (ecgUsual, used by cardUsual so the Trends ring follows): the newest reading against the middle 80 % of its
//   comparable earlier readings (same strap, lead, posture, grade A or B, sensor chip working, same method; the same time of day when that holds 8 in 30 days, else 90; then every time
//   of day), drawn as a light band with the middle half darker; the card says "Your usual (evening readings): 61 to 69 bpm, the middle 80 % of 14 comparable readings in 30 days. Darker
//   band: the middle half, 63 to 67 bpm.", how many readings the strap's sensor chip left out, and the series' method-step note (TrendSeries.stepNote, now printed). Nights unchanged.
// FILE VERSION 0.110.0 (4 Dec 2026): cardUsual() holds the card's choice of usual (the same time of day when the judge chose it, else every reading) and oldAfter() the card's "latest N days ago" rule, so the cards and the new Trends ring on Today (TrendsRing) use one rule; the cards are unchanged.
//   show(a, d, true) (the Trends ring's tap) opens the screen with the big Trends ring on top (TrendsRing.BigView: the measures named round it, tap a dot for its line, the measures outside your usual listed, a legend).
// FILE VERSION 0.108.0 (2 Dec 2026): personal trends. Every card is built round YOUR usual as the owner defined it: the middle half (25th to 75th percentile) of your own values in the 30 days before the newest one (TrendStats.usual), shaded,
// with its middle dashed; the values as dots and your 7-day average as the line; the headline "today 62 bpm · usual 58–64 · up 3 on your usual" with the up / down word green (the better way), amber (the other way) or grey (no better
// direction, or still inside your band) and the pill from the same band; tap for the detail (which uses the same band). Two more ECG measures (QT, Clean beats; TrendSeries), the ECG measures in the order heart rate, HRV, QTc, QT,
// QRS, R height, clean beats. New section BLOOD PRESSURE AND YOUR ECG (BpTrend, loaded off the main thread with the ECG readings). A card that fails to build says "Could not draw" instead. Display only.
// FILE VERSION 0.101.0 (29 Nov 2026, later): under the ECG trends three cards (EcgCards): YOUR USUAL BEAT, YOUR QT-RR LINE and CHECKED AGAINST THE H10.
// FILE VERSION 0.101.0 (29 Nov 2026): the detail chart draws the daily values as a thin line with dots and the 7-day average as the bold line, labels the dashed line 'Your usual: value', puts three more date ticks on the axis and has a one-line legend (daily value, 7-day average, your usual). Same numbers and the same judgement as before.
// FILE VERSION 0.94.0 (26 Nov 2026): a WHAT CHANGED THIS WEEK sentence on top (TrendText.week, the changed figures coloured), and on the ECG graphs the strap position of each reading (wrist = gold circle, ankle = violet diamond, today ringed) with a legend. 0.72.0 below.

// FILE VERSION 0.72.0 (20 Nov 2026): ECG DAY BY DAY card (EcgSeg grid, EcgDayGrid) above the ECG cards. 0.49.0 (9 Nov 2026): the Trends screen, rebuilt. Personal first: every card compares the newest value with YOUR usual (the robust median and spread of your own earlier values), says in words whether it is in your usual range, higher or lower, and
// whether your own line is rising, falling or steady; the ECG measures are judged against your usual for the same time of day. Nights and ECG readings sit side by side. Tap a card for the full graph.
// Different devices give different absolute numbers; what carries over is your own trend, so nothing here is compared with a population or another device.

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import static com.noop.mgecg.HealthViews.*;

final class TrendsScreen {
    private TrendsScreen() {}

    static final double[] RANGE_D = { 7, 30, 90 };
    static final String[] RANGE_L = { "7 days", "30 days", "90 days" };
    private static int range = 1;

    // ------------------------------------------------------------------ words (TrendText holds the wording, pure Java)
    static String fmt(TrendSeries.Series s, double x) { return TrendText.fmt(s, x); }
    static String fmtU(TrendSeries.Series s, double x) { return TrendText.fmtU(s, x); }
    static String signed(TrendSeries.Series s, double x) { return TrendText.signed(s, x); }
    static int favour(TrendSeries.Series s, double sign) { return TrendText.favour(s, sign); }
    static String trendText(TrendSeries.Series s, TrendStats.Result r, double winDays) { return TrendText.trendText(s, r, winDays); }
    static String summary(List<TrendSeries.Series> all, List<TrendSeries.Judged> js, double winDays) { return TrendText.summary(all, js, winDays); }

    /** {text, colour} of the status chip. */
    static Object[] chip(TrendSeries.Series s, TrendStats.Result r) {
        Object[] c = TrendText.chip(s, r); int kind = (Integer) c[1];
        return new Object[] { c[0], kind == TrendText.LEARNING ? MUT : kind == TrendText.USUAL ? TEAL : kind == TrendText.BETTER ? GREEN : kind == TrendText.WARN ? ROSE : GOLD };
    }

    // ------------------------------------------------------------------ 0.108.0: the usual band of the cards
    static final int GREY = 0xFFB4BDCA;

    static int kindColour(int kind) { return kind == TrendText.LEARNING ? MUT : kind == TrendText.USUAL ? TEAL : kind == TrendText.BETTER ? GREEN : kind == TrendText.WARN ? ROSE : kind == TrendText.NEUTRAL ? GREY : GOLD; }

    private static long midnightMs(long ms) { Calendar c = Calendar.getInstance(); c.setTimeInMillis(ms); c.set(Calendar.HOUR_OF_DAY, 0); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0); return c.getTimeInMillis(); }

    /** Only values before this make the usual: the newest night itself for nights; for ECG readings the start of the newest reading's calendar day, so the other readings of that day are left out. */
    static double cutDay(TrendSeries.Series s) {
        double last = s.day[s.size() - 1]; if (!s.ecg) return last;
        return midnightMs((long) (last * 86400000.0)) / 86400000.0;
    }

    static TrendStats.Usual usualOf(TrendSeries.Series s) {
        if (s == null || s.size() == 0) return new TrendStats.Usual();
        return TrendStats.usual(s.day, s.v, cutDay(s), TrendStats.USUAL_DAYS, s.dec, s.minSpread);      // 0.122.0 (B122-R): inside / outside at the printed precision, clear = > 1 band width (UsualRule)
    }

    /** 0.110.0: the usual a card is built round: ECG measures the usual of the same time of day when the judge chose it (TrendSeries.judge) and that time of day has enough values, otherwise every reading. One rule for the cards and the Trends ring. */
    static final class CardUsual { TrendSeries.Series used; TrendStats.Usual u; String ctx = ""; }

    /** 0.117.0 (B1): Baseline's usual of an ECG series' newest reading against its comparable earlier readings (byTime false = every time of day). Null without Baseline readings. */
    static TrendStats.Usual ecgUsual(TrendSeries.Series s, boolean byTime) {
        if (s == null || !s.ecg || s.bm == null || s.size() == 0 || s.br.length != s.size() || s.br[s.size() - 1] == null) return null;
        List<Baseline.Reading> h = new ArrayList<>(); for (Baseline.Reading r : s.br) if (r != null) h.add(r);
        Baseline.Reading t = s.br[s.size() - 1]; Baseline.Options o = new Baseline.Options(); o.byTimeOfDay = byTime; o.trends = false;
        Baseline.Band b = Baseline.band(h, t, s.bm, o);
        return TrendStats.ofBand(b, Baseline.judge(b, t), s.v[s.size() - 1], s.day[s.size() - 1]);
    }

    static CardUsual cardUsual(TrendSeries.Series s, TrendSeries.Judged j) {
        TrendStats.Usual bu = null; try { bu = ecgUsual(s, true); } catch (Throwable ignored) { }
        if (bu != null) { CardUsual c = new CardUsual(); c.used = s; c.u = bu; c.ctx = TrendText.bucketWords(bu.bucket); return c; }      // 0.117.0 (B1)
        CardUsual c = new CardUsual(); c.used = j.used; c.ctx = j.ctx; c.u = usualOf(j.used);
        if (!c.u.enough && j.used != s) { TrendStats.Usual u2 = usualOf(s); if (u2.enough) { c.u = u2; c.used = s; c.ctx = ""; } }
        return c;
    }

    static CardUsual cardUsual(TrendSeries.Series s) { return cardUsual(s, TrendSeries.judge(s, TrendStats.USUAL_DAYS)); }      // the judge's choice of readings does not depend on the window

    /** 0.117.0 (B1): the lines under an ECG card's headline: Baseline's usual in words, the readings left out for the sensor chip, the method step (each "" when none). */
    static String notesOf(TrendSeries.Series s, TrendStats.Usual u) {
        StringBuilder b = new StringBuilder();
        String ul = TrendText.usualLine(s, u); if (!ul.isEmpty()) b.append(ul);
        String af = TrendText.afeLine(s); if (!af.isEmpty()) b.append(b.length() > 0 ? " " : "").append(af);
        String lb147 = TrendText.labLine(s); if (!lb147.isEmpty()) b.append(b.length() > 0 ? " " : "").append(lb147);      // 0.147.0 M1: the lab / test readings left out (FIX-B NEEDS TrendText note)
        if (s != null && s.stepNote != null && !s.stepNote.isEmpty()) b.append(b.length() > 0 ? " " : "").append(s.stepNote).append('.');
        return b.toString();
    }

    /** 0.110.0: the card says "latest N days ago" past this age (days) of the newest value: nights 3, ECG readings 10. */
    static double oldAfter(TrendSeries.Series s) { return s.ecg ? 10 : 3; }

    /** "today" / "yesterday" / "Sat" / "29 Nov" for an ECG reading; "last night" / "Sat night" / "29 Nov" for a night (its bed time). */
    static String when(TrendSeries.Series s, double day) {
        long ms = (long) (day * 86400000.0), today0 = midnightMs(System.currentTimeMillis());
        if (s.ecg) {
            if (ms >= today0) return "today"; if (ms >= today0 - 86400000L) return "yesterday";
            return ms >= today0 - 6L * 86400000L ? new SimpleDateFormat("EEE", Locale.UK).format(new Date(ms)) : new SimpleDateFormat("d MMM", Locale.UK).format(new Date(ms));
        }
        if (ms >= today0 - 12L * 3600000L) return "last night";
        return ms >= today0 - 6L * 86400000L ? new SimpleDateFormat("EEE", Locale.UK).format(new Date(ms)) + " night" : new SimpleDateFormat("d MMM", Locale.UK).format(new Date(ms));
    }

    /** The headline with its up / down word coloured: green the better way, amber the other way, grey no better direction or inside the band. */
    static CharSequence headline(TrendSeries.Series s, TrendStats.Usual u, String when) {
        android.text.SpannableStringBuilder b = new android.text.SpannableStringBuilder();
        for (TrendText.Part pt : TrendText.headline(s, u, when)) {
            int st = b.length(); b.append(pt.text);
            if (pt.kind != 0 && pt.text.length() > 0) {
                b.setSpan(new android.text.style.ForegroundColorSpan(pt.kind == 1 ? GREEN : pt.kind == 2 ? GOLD : GREY), st, b.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                b.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD), st, b.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
        }
        return b;
    }

    /** WHAT THIS MEANS of the detail: Explain's text, and words here for the measures Explain does not know. */
    static String explain(String name) {
        String e = ""; try { e = Explain.trend(name); } catch (Throwable ignored) { }
        if (e != null && !e.isEmpty()) return e;
        if ("QT".equals(name)) return "The QT interval of your average beat, as the report's QT card shows it (a QT the report marks not reliable is left out). QT lengthens as the heart slows, so read it beside your heart rate, or use QTc, which takes the heart rate out.";
        if ("Clean beats".equals(name)) return "How many clean beats went into each reading's average beat. More clean beats make the averaged measures (QT, QRS, R height) steadier; a low count usually means a short or noisy reading. Every reading counts here, whatever its grade.";
        // was: if ("Sleep pulse scatter".equals(name)) return "How uneven the optical pulse intervals were while you slept (the median normalised successive difference, in percent, over the night's usable windows). It has no better direction: only a change in your own line is worth a look.";      // 0.147.0 C11 (was)
        if ("Sleep pulse scatter".equals(name)) return "How uneven the optical pulse intervals were while you slept (the median normalised successive difference, in %, over the night's usable windows). It has no better direction: only a change in your own line is worth a look.";      // 0.147.0 C11
        if ("Early beats".equals(name)) return "Beats that came sooner than expected (the report's early-beat count) per minute of each graded reading. A few are common in healthy people, and a 2-minute reading holds only a handful, so one reading says little: read many readings at the same time of day.";      // 0.148.0 K
        return "Your own values over time against your own usual.";
    }

    private static View failedCard(Context c, String name) {
        LinearLayout l = card(c); l.addView(HeartGraph.label(c, name.toUpperCase(Locale.UK), 11, MUT, 400));
        l.addView(HeartGraph.label(c, "Could not draw this card.", 12, MUT, 400), HeartGraph.lp(c, -1, -2, 6)); return l;
    }

    // ------------------------------------------------------------------ screen
    static void show(final Activity a, final HealthModel.Data d) { show(a, d, false); }

    /** 0.110.0: ring = true (the Trends ring on Today was tapped): the screen starts with the big Trends ring. */
    static void show(final Activity a, final HealthModel.Data d, boolean ring) {
        final Dialog dlg = new Dialog(a, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);
        ScrollView sv = new ScrollView(a); sv.setBackgroundColor(BG); sv.setVerticalScrollBarEnabled(false);
        final LinearLayout col = new LinearLayout(a); col.setOrientation(LinearLayout.VERTICAL);
        int pad = Math.round(dp(a, 16)); col.setPadding(pad, Math.round(dp(a, 30)), pad, Math.round(dp(a, 28)));
        sv.addView(col);

        LinearLayout top = new LinearLayout(a); top.setOrientation(LinearLayout.HORIZONTAL); top.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout tt = new LinearLayout(a); tt.setOrientation(LinearLayout.VERTICAL);
        tt.addView(HeartGraph.label(a, "Trends", 28, INK, 300));
        tt.addView(HeartGraph.label(a, "Your numbers against your own usual", 13, MUT, 400));
        top.addView(tt, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView close = HeartGraph.pill(a, "Close", 0x1AFFFFFF, INK);
        close.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { dlg.dismiss(); } });
        top.addView(close); col.addView(top);
        try { View lv = LightGate.button(a, d, "trends"); if (lv != null) col.addView(lv, HeartGraph.lp(a, -1, Math.round(dp(a, 48)), 4)); } catch (Throwable ignored) { }      // 0.151.0 LIGHT: 'See it in light'
        final TrendsRing.BigView[] ringV = { null }; final TextView[] ringTxt = { null };
        final LinearLayout[] meanV = { null };      // MEANING 0.129.0: the 'what the numbers mean' card under the ring card
        if (ring) {      // 0.110.0: the Trends ring at full width, its measures named round it
            try {
                LinearLayout rc = card(a);
                int ow = Math.min(a.getResources().getDisplayMetrics().widthPixels - Math.round(dp(a, 72)), Math.round(dp(a, 340)));
                TrendsRing.BigView bv = new TrendsRing.BigView(a);
                LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(ow, ow); bp.gravity = Gravity.CENTER_HORIZONTAL; rc.addView(bv, bp);
                final TextView pk = HeartGraph.label(a, "Tap a dot for its numbers.", 12.5f, MUT, 400); pk.setLineSpacing(0, 1.2f); rc.addView(pk, HeartGraph.lp(a, -1, -2, 6));
                bv.setPick(new TrendsRing.Pick() { @Override public void onPick(String t) { pk.setText(t); pk.setTextColor(INK); } });
                TextView ot = HeartGraph.label(a, "", 13, INK, 400); ot.setLineSpacing(0, 1.25f); rc.addView(ot, HeartGraph.lp(a, -1, -2, 8));
                rc.addView(HeartGraph.label(a, TrendChange.RING_TWO, 12.5f, INK, 500), HeartGraph.lp(a, -1, -2, 4));      // 0.148.0 K: FIX ROUND ring text (coordinator): under the ring's count line; display only, the rule unchanged
                TextView lg = HeartGraph.label(a, TrendsRing.LEGEND, 11, MUT, 400); lg.setLineSpacing(0, 1.25f); rc.addView(lg, HeartGraph.lp(a, -1, -2, 8));
                TextView rn148 = HeartGraph.label(a, TrendChange.RING_NOTE, 11, MUT, 400); rn148.setLineSpacing(0, 1.25f); rc.addView(rn148, HeartGraph.lp(a, -1, -2, 6));      // 0.148.0 K: chance outside vs the 7-night averages
                col.addView(rc, HeartGraph.lp(a, -1, -2, 16)); ringV[0] = bv; ringTxt[0] = ot;
                try { meanV[0] = RingMeaningView.box(a); col.addView(meanV[0], HeartGraph.lp(a, -1, -2, 12)); } catch (Throwable e) { meanV[0] = null; }      // MEANING 0.129.0
            } catch (Throwable e) { ringV[0] = null; ringTxt[0] = null; }
        }

        final LinearLayout seg = new LinearLayout(a); seg.setOrientation(LinearLayout.HORIZONTAL); seg.setBackground(glass(a, 16)); seg.setPadding(Math.round(dp(a, 4)), Math.round(dp(a, 4)), Math.round(dp(a, 4)), Math.round(dp(a, 4)));
        // was: col.addView(seg, HeartGraph.lp(a, -1, -2, 16));      // 0.148.0 K (was)

        final LinearLayout weekCard = card(a); final TextView weekBody = HeartGraph.label(a, "", 16, INK, 400); weekBody.setLineSpacing(0, 1.3f);
        // was: weekCard.addView(HeartGraph.label(a, "WHAT CHANGED THIS WEEK", 11, MUT, 400)); weekCard.addView(weekBody, HeartGraph.lp(a, -1, -2, 8));      // 0.148.0 K (was)
        weekCard.addView(HeartGraph.label(a, "WHAT CHANGED", 11, MUT, 400)); weekCard.addView(weekBody, HeartGraph.lp(a, -1, -2, 8)); weekBody.setVisibility(View.GONE);      // 0.148.0 K: the noise-aware section (kBox148) replaces the 3-day sentence
        final LinearLayout kBox148 = new LinearLayout(a); kBox148.setOrientation(LinearLayout.VERTICAL); weekCard.addView(kBox148, HeartGraph.lp(a, -1, -2, 6));      // 0.148.0 K
        // was: weekCard.addView(HeartGraph.label(a, "The last three days against your usual. Higher or lower is not good or bad on its own.", 11.5f, MUT, 400), HeartGraph.lp(a, -1, -2, 6));      // 0.148.0 K (was)
        weekCard.addView(HeartGraph.label(a, TrendChange.NOTE, 11.5f, MUT, 400), HeartGraph.lp(a, -1, -2, 8));      // 0.148.0 K
        col.addView(weekCard, HeartGraph.lp(a, -1, -2, 14));
        col.addView(seg, HeartGraph.lp(a, -1, -2, 16));      // 0.148.0 K: the range chips under WHAT CHANGED (they set the cards' windows; WHAT CHANGED keeps its own 7 / 30 / 60 days)
        final LinearLayout sumCard = card(a); final TextView sumHead = HeartGraph.label(a, "YOUR PATTERN", 11, MUT, 400); final TextView sumBody = HeartGraph.label(a, "", 14, INK, 400); sumBody.setLineSpacing(0, 1.3f);
        sumCard.addView(sumHead); sumCard.addView(sumBody, HeartGraph.lp(a, -1, -2, 8)); col.addView(sumCard, HeartGraph.lp(a, -1, -2, 14));

        try { LinearLayout hb = new LinearLayout(a); hb.setOrientation(LinearLayout.VERTICAL); hb.setBackground(HealthViews.glass(a, 22)); int bp = Math.round(16 * a.getResources().getDisplayMetrics().density); hb.setPadding(bp, bp, bp, bp);      // 0.148.0 D
              hb.addView(HeartGraph.label(a, "HRV BALANCE (7 NIGHTS) \u00b7 RESEARCH", 11, MUT, 400)); long bnow = Math.max(d.nowTs, System.currentTimeMillis() / 1000L);      // 0.148.0 D
              TextView bl = HeartGraph.label(a, HrvBalance.line(HrvBalance.of(Trends.allNights(d), bnow)), 13, INK, 400); bl.setLineSpacing(0, 1.25f); hb.addView(bl, HeartGraph.lp(a, -1, -2, 8));      // 0.148.0 D
              TextView bn = HeartGraph.label(a, HrvBalance.NOTE, 11.5f, MUT, 400); bn.setLineSpacing(0, 1.2f); hb.addView(bn, HeartGraph.lp(a, -1, -2, 6)); col.addView(hb, HeartGraph.lp(a, -1, -2, 14)); } catch (Throwable ignored) { }      // 0.148.0 D
        try { LinearLayout hs = new LinearLayout(a); hs.setOrientation(LinearLayout.VERTICAL); hs.setBackground(HealthViews.glass(a, 22)); int hp = Math.round(16 * a.getResources().getDisplayMetrics().density); hs.setPadding(hp, hp, hp, hp);      // 0.145.0 NIGHTZ
              hs.addView(HeartGraph.label(a, "HRV STEADINESS (7 NIGHTS) \u00b7 RESEARCH", 11, MUT, 400)); long hnow = Math.max(d.nowTs, System.currentTimeMillis() / 1000L);      // 0.145.0 NIGHTZ
              TextView hl = HeartGraph.label(a, HrvSteady.line(Trends.allNights(d), hnow), 13, INK, 400); hl.setLineSpacing(0, 1.25f); hs.addView(hl, HeartGraph.lp(a, -1, -2, 8));      // 0.145.0 NIGHTZ
              TextView hn = HeartGraph.label(a, HrvSteady.NOTE, 11.5f, MUT, 400); hn.setLineSpacing(0, 1.2f); hs.addView(hn, HeartGraph.lp(a, -1, -2, 6)); col.addView(hs, HeartGraph.lp(a, -1, -2, 14)); } catch (Throwable ignored) { }      // 0.145.0 NIGHTZ
        col.addView(HeartGraph.label(a, "NIGHTS", 11, MUT, 400), HeartGraph.lp(a, -1, -2, 20));
        final LinearLayout nightsBox = new LinearLayout(a); nightsBox.setOrientation(LinearLayout.VERTICAL); col.addView(nightsBox, HeartGraph.lp(a, -1, -2, 8));
        col.addView(HeartGraph.label(a, "ECG READINGS", 11, MUT, 400), HeartGraph.lp(a, -1, -2, 20));
        final TextView ecgStatus = HeartGraph.label(a, "Reading your ECG readings\u2026", 13, MUT, 400); col.addView(ecgStatus, HeartGraph.lp(a, -1, -2, 8));
        final LinearLayout dayBox = new LinearLayout(a); dayBox.setOrientation(LinearLayout.VERTICAL); col.addView(dayBox, HeartGraph.lp(a, -1, -2, 4));
        final LinearLayout ecgBox = new LinearLayout(a); ecgBox.setOrientation(LinearLayout.VERTICAL); col.addView(ecgBox, HeartGraph.lp(a, -1, -2, 4));
        col.addView(HeartGraph.label(a, "BLOOD PRESSURE AND YOUR ECG", 11, MUT, 400), HeartGraph.lp(a, -1, -2, 20));      // 0.108.0
        final LinearLayout bpBox = new LinearLayout(a); bpBox.setOrientation(LinearLayout.VERTICAL); col.addView(bpBox, HeartGraph.lp(a, -1, -2, 8));
        final BpTrend.Model[] bpHolder = new BpTrend.Model[1]; final boolean[] bpErr = { false };

        LinearLayout foot = card(a);
        foot.addView(HeartGraph.label(a, "WHY YOUR OWN LINE", 11, MUT, 400));
        TextView ft = HeartGraph.label(a, "Different devices give different absolute numbers for the same night or the same reading, so a number is never compared with a population or another device here. Each card compares you with your own usual: the middle half of your own values in the 30 days before the newest one (the shaded band; the dashed line is its middle). Dots are single values, the line is your 7-day average. What carries over is the direction of your own line. ECG measures are compared with your usual from comparable earlier readings: the middle 80 % of your readings with the same strap, lead, posture and time of day (the light band; the middle half is darker), and a reading is a clear change only when it sits outside that by more than its own measurement error. Estimates from this strap's own records, not a medical record.", 11.5f, MUT, 400);
        ft.setLineSpacing(0, 1.25f); foot.addView(ft, HeartGraph.lp(a, -1, -2, 6)); col.addView(foot, HeartGraph.lp(a, -1, -2, 20));

        final List<TrendSeries.Series> night = TrendSeries.nights(d);
        final List<TrendSeries.Series>[] ecgHolder = new List[] { null };
        final List<String>[] feel148 = new List[] { null };      // 0.148.0 E: the morning feel lines (read off the main thread below)
        final Runnable[] render = new Runnable[1];
        render[0] = new Runnable() { @Override public void run() {
            seg.removeAllViews();
            for (int i = 0; i < RANGE_L.length; i++) {
                final int ri = i; TextView t = HeartGraph.label(a, RANGE_L[i], 13, i == range ? 0xFF05131E : INK, i == range ? 600 : 400); t.setGravity(Gravity.CENTER);
                GradientDrawable g = new GradientDrawable(); g.setCornerRadius(dp(a, 12)); g.setColor(i == range ? BLUE : 0x00000000); t.setBackground(g); t.setPadding(0, Math.round(dp(a, 9)), 0, Math.round(dp(a, 9)));
                t.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { range = ri; render[0].run(); } });
                seg.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
            }
            double win = RANGE_D[range];
            List<TrendSeries.Series> all = new ArrayList<>(night); if (ecgHolder[0] != null) all.addAll(ecgHolder[0]);
            List<TrendSeries.Judged> js = new ArrayList<>(); for (TrendSeries.Series s : all) js.add(TrendSeries.judge(s, win));
            if (ringV[0] != null) {      // 0.110.0: the ring from this screen's own measures (Today's ring until the ECG readings are read)
                try {
                    TrendsRing.Model rm = ecgHolder[0] == null && TrendsRing.peek() != null ? TrendsRing.peek() : TrendsRing.build(all, System.currentTimeMillis() / 86400000.0, ecgHolder[0] == null);
                    ringV[0].set(rm); ringTxt[0].setText(TrendsRing.outsideLine(rm));
                    try { if (meanV[0] != null) RingMeaningView.fill(meanV[0], RingMeaning.trends(rm)); } catch (Throwable e) { }      // MEANING 0.129.0
                } catch (Throwable ignored) { }
            }
            try {
                android.text.SpannableStringBuilder wb = new android.text.SpannableStringBuilder();
                for (TrendText.Part pt : TrendText.week(all, js)) {
                    int st = wb.length(); wb.append(pt.text);
                    if (pt.kind != 0 && pt.text.length() > 0) {
                        int col2 = pt.kind == 1 ? GREEN : pt.kind == 2 ? GOLD : TEAL;
                        wb.setSpan(new android.text.style.ForegroundColorSpan(col2), st, wb.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                        wb.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD), st, wb.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    }
                }
                weekBody.setText(wb);
            } catch (Throwable ignored) { weekBody.setText(TrendText.weekText(all, js)); }
            try { fillChanged148(a, kBox148, all); } catch (Throwable e) { kBox148.removeAllViews(); kBox148.addView(HeartGraph.label(a, "Could not work out what changed.", 12, MUT, 400)); }      // 0.148.0 K
            sumBody.setText(summary(all, js, win));
            nightsBox.removeAllViews(); ecgBox.removeAllViews();
            boolean anyN = false, anyE = false;
            for (int i = 0; i < all.size(); i++) {
                TrendSeries.Series s = all.get(i); final TrendSeries.Judged j = js.get(i); if (j.r.n == 0) continue;
                final TrendSeries.Series sf = s; View c;
                try { c = card(a, sf, j, win); } catch (Throwable e) { c = failedCard(a, s.name); }      // 0.108.0
                LinearLayout box = s.ecg ? ecgBox : nightsBox; box.addView(c, HeartGraph.lp(a, -1, -2, 10)); if (s.ecg) anyE = true; else anyN = true;
                if (!s.ecg && "Recovery".equals(s.name) && feel148[0] != null && !feel148[0].isEmpty()) { try { nightsBox.addView(feelCard148(a, feel148[0]), HeartGraph.lp(a, -1, -2, 10)); } catch (Throwable ignored) { } }      // 0.148.0 E: the morning feel beside recovery
            }
            if (!anyN) { TextView t = HeartGraph.label(a, "No nights in this period yet.", 13, MUT, 400); nightsBox.addView(t); }
            try { View gl = GuessPage.link(a); if (gl != null) nightsBox.addView(gl, HeartGraph.lp(a, -1, -2, 10)); } catch (Throwable ignored) { }      // 0.151.0 GUESS: the way back to the sealed guess page
            if (ecgHolder[0] != null) { ecgStatus.setVisibility(anyE ? View.GONE : View.VISIBLE); if (!anyE) ecgStatus.setText("No graded ECG readings in this period yet. Take one (Table tag, Auto-stop) to start your ECG trends."); }
            try {      // 0.108.0: BLOOD PRESSURE AND YOUR ECG (null model = still loading)
                if (bpErr[0]) { bpBox.removeAllViews(); bpBox.addView(HeartGraph.label(a, "Could not draw the blood pressure section.", 12, MUT, 400)); }
                else BpTrend.fill(a, bpBox, bpHolder[0], win);
            } catch (Throwable e) { bpBox.removeAllViews(); bpBox.addView(HeartGraph.label(a, "Could not draw the blood pressure section.", 12, MUT, 400)); }
        } };
        dlg.setContentView(sv);
        dlg.getWindow().setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT);
        dlg.show(); render[0].run();
        new Thread(new Runnable() { @Override public void run() {      // 0.130.0: the Sleep pulse scatter (0.50.0) is read here, off the main thread (it opens daylog.db; on 7 Dec 20:29 the main thread waited 12.6 s for the database, A748.3)
            TrendSeries.Series rs = null;
            try { rs = TrendSeries.rhythm(a, d); } catch (Throwable ignored) { }
            final TrendSeries.Series rsf = rs;
            if (rsf == null || rsf.size() < 1) return;
            a.runOnUiThread(new Runnable() { @Override public void run() {
                try { night.add(rsf); } catch (Throwable ignored) { }
                try { if (dlg.isShowing()) render[0].run(); } catch (Throwable ignored) { }
            } });
        } }, "trends-rhythm").start();
        new Thread(new Runnable() { @Override public void run() {      // 0.148.0 E: the morning feel ratings (events kind 'feel', read only) and the recovery points they sit beside
            try { Object[] fr = MorningFeel.rows(a, System.currentTimeMillis() - 90L * 86400000L); TrendSeries.Series rec = null; for (TrendSeries.Series s0 : night) if ("Recovery".equals(s0.name)) rec = s0;      // 0.148.0 E
                  final List<String> ls = MorningFeel.trendLines((long[]) fr[0], (int[]) fr[1], rec == null ? null : rec.ts, rec == null ? null : rec.v, java.util.TimeZone.getDefault(), 14); if (ls.isEmpty()) return;      // 0.148.0 E
                  a.runOnUiThread(new Runnable() { @Override public void run() { feel148[0] = ls; try { if (dlg.isShowing()) render[0].run(); } catch (Throwable ignored) { } } }); } catch (Throwable ignored) { }      // 0.148.0 E
        } }, "trends-feel").start();      // 0.148.0 E
        final List<TrendSeries.EcgPoint>[] lastPts = new List[1];      // 0.101.0: the readings the three own-data cards (EcgCards) are drawn from
        new Thread(new Runnable() { @Override public void run() {
            List<TrendSeries.Series> e = null; EcgSeg.Grid gr = null;
            try { List<TrendSeries.EcgPoint> pts = TrendSeries.loadEcg(a, d, 400); lastPts[0] = pts; e = TrendSeries.ecg(pts); List<EcgSeg.Pt> sp = new ArrayList<>(); for (TrendSeries.EcgPoint p : pts) sp.add(p.s); gr = EcgSeg.grid(sp, 21, System.currentTimeMillis() / 1000L, java.util.TimeZone.getDefault()); } catch (Throwable ignored) { }
            final List<TrendSeries.Series> ee = e == null ? new ArrayList<TrendSeries.Series>() : e; final EcgSeg.Grid gg = gr;
            final List<TrendSeries.EcgPoint> fpts = lastPts[0];
            BpTrend.Model bm = null; boolean be = false;      // 0.108.0: the cuff log matched to the same readings (reads bp_captures.csv; nothing is written)
            try { bm = BpTrend.build(BpCapture.load(a.getExternalFilesDir(null)), fpts); } catch (Throwable t) { be = true; }
            final BpTrend.Model fbm = bm; final boolean fbe = be;
            a.runOnUiThread(new Runnable() { @Override public void run() {
                ecgHolder[0] = ee; bpHolder[0] = fbm; bpErr[0] = fbe;
                try { if (gg != null) dayCard(a, dayBox, gg); } catch (Throwable ignored) { }
                try { if (fpts != null && !fpts.isEmpty()) EcgCards.add(a, dayBox, fpts); } catch (Throwable ignored) { }
                try { if (dlg.isShowing()) render[0].run(); } catch (Throwable ignored) { }
            } });
        } }, "trends-ecg").start();
    }

    // 0.148.0 E begin
    /** 0.148.0 (E): HOW YOU FELT (MORNINGS) under the Recovery card: one line per rated morning (dots 1-5, the word, that night's recovery). Your own rating, not a measurement. */
    private static View feelCard148(Activity a, List<String> lines) {
        LinearLayout c = card(a); c.addView(HeartGraph.label(a, "HOW YOU FELT (MORNINGS) \u00b7 BESIDE RECOVERY", 11, MUT, 400));
        StringBuilder b = new StringBuilder(); for (String l : lines) b.append(b.length() > 0 ? "\n" : "").append(l);
        TextView t = HeartGraph.label(a, b.toString(), 13, INK, 400); t.setLineSpacing(0, 1.3f); c.addView(t, HeartGraph.lp(a, -1, -2, 8));
        c.addView(HeartGraph.label(a, "Your own 1-5 tap on the Today page, newest first. It is not used in any score.", 11.5f, MUT, 400), HeartGraph.lp(a, -1, -2, 6));
        return c;
    }
    // 0.148.0 E end
    // 0.148.0 K begin
    /** 0.148.0 (K): WHAT CHANGED: the short-term (7 days vs the 30 before) and long-term (30 days vs the 60 before) changes beyond each measure's own wobble, largest first, each with its common causes; then the steady and the not-known measures. */
    private static void fillChanged148(Activity a, LinearLayout box, List<TrendSeries.Series> all) {
        box.removeAllViews(); double now = System.currentTimeMillis() / 86400000.0;
        for (int pass = 0; pass < 2; pass++) {
            boolean lt = pass == 1; List<TrendChange.Change> cs = TrendChange.all(all, now, lt), ch = TrendChange.changed(cs);
            box.addView(HeartGraph.label(a, lt ? "LONG TERM \u00b7 THE LAST 30 DAYS AGAINST THE 60 BEFORE" : "SHORT TERM \u00b7 THE LAST 7 NIGHTS (AND 7 DAYS OF READINGS) AGAINST THE 30 DAYS BEFORE", 10.5f, MUT, 400), HeartGraph.lp(a, -1, -2, lt ? 16 : 4));
            if (ch.isEmpty()) { TextView t = HeartGraph.label(a, cs.isEmpty() ? "No measures with values yet." : lt ? "No slow drift beyond the normal wobble." : "Nothing moved beyond its normal wobble.", 15, INK, 400); box.addView(t, HeartGraph.lp(a, -1, -2, 6)); }
            for (TrendChange.Change c : ch) {
                int f = c.good == 0 ? 0 : (c.good * c.dir > 0 ? 1 : -1), col = f > 0 ? GREEN : f < 0 ? GOLD : GREY;
                android.text.SpannableStringBuilder b = new android.text.SpannableStringBuilder(); String ln = TrendChange.line(c); String w = TrendChange.dirWord(c); int at = ln.indexOf(w);
                b.append(ln); if (at >= 0) { b.setSpan(new android.text.style.ForegroundColorSpan(col), at, at + w.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE); b.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD), at, at + w.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE); }
                TextView t = HeartGraph.label(a, "", 14, INK, 400); t.setText(b); t.setLineSpacing(0, 1.25f); box.addView(t, HeartGraph.lp(a, -1, -2, 8));
                String cz = TrendChange.causes(c.name, c.dir); if (!cz.isEmpty()) { TextView z = HeartGraph.label(a, cz, 12, MUT, 400); z.setLineSpacing(0, 1.2f); box.addView(z, HeartGraph.lp(a, -1, -2, 2)); }
            }
            String st = TrendChange.steadyLine(cs); if (!st.isEmpty()) { TextView t = HeartGraph.label(a, st, 12.5f, MUT, 400); t.setLineSpacing(0, 1.2f); box.addView(t, HeartGraph.lp(a, -1, -2, 8)); }
            String un = TrendChange.unknownLine(cs); if (!un.isEmpty()) { TextView t = HeartGraph.label(a, un, 11.5f, MUT, 400); t.setLineSpacing(0, 1.2f); box.addView(t, HeartGraph.lp(a, -1, -2, 4)); }
        }
    }

    /** 0.148.0 (K): under a card's trend line: the 7-night (or 7-day) line, the long-term line, what it is, how much to trust it. */
    private static void addKLines148(Activity a, LinearLayout c, TrendSeries.Series s) {
        double now = System.currentTimeMillis() / 86400000.0; TrendChange.Change k7 = TrendChange.of(s, now, false), k30 = TrendChange.of(s, now, true);
        int f = k7.good == 0 ? 0 : (k7.good * k7.dir > 0 ? 1 : -1); int col = k7.changed() ? (f > 0 ? GREEN : f < 0 ? GOLD : GREY) : INK;
        TextView t7 = HeartGraph.label(a, TrendChange.cardShort(k7), 12.5f, col, 400); t7.setLineSpacing(0, 1.2f); c.addView(t7, HeartGraph.lp(a, -1, -2, 8));
        TextView tl = HeartGraph.label(a, TrendChange.cardLong(k30), 11.5f, k30.changed() ? INK : MUT, 400); tl.setLineSpacing(0, 1.2f); c.addView(tl, HeartGraph.lp(a, -1, -2, 2));
        String wh = TrendChange.what(s.name); String[] tr = TrendChange.trust(s.name);
        if (!wh.isEmpty()) { TextView w = HeartGraph.label(a, "What it is: " + wh, 11.5f, MUT, 400); w.setLineSpacing(0, 1.2f); c.addView(w, HeartGraph.lp(a, -1, -2, 6)); }
        if (!tr[0].isEmpty()) { TextView w = HeartGraph.label(a, "How much to trust it: " + tr[0].toLowerCase(Locale.UK) + " (tap for why).", 11.5f, MUT, 400); w.setLineSpacing(0, 1.2f); c.addView(w, HeartGraph.lp(a, -1, -2, 2)); }
    }

    /** 0.148.0 (K): the detail's HOW MUCH TO TRUST THIS card (the measured trust words, then the live wobble numbers); null when there is nothing to say. */
    private static View trustCard148(Activity a, TrendSeries.Series s) {
        String[] tr = TrendChange.trust(s.name); String nb = TrendChange.noiseLine(s, System.currentTimeMillis() / 86400000.0);
        if (tr[0].isEmpty() && nb.isEmpty()) return null;
        LinearLayout c = card(a); c.addView(HeartGraph.label(a, "HOW MUCH TO TRUST THIS", 11, MUT, 400));
        String body = (tr[0].isEmpty() ? "" : tr[0] + ". " + tr[1]) + (nb.isEmpty() ? "" : (tr[0].isEmpty() ? "" : "\n\n") + nb);
        TextView t = HeartGraph.label(a, body, 14, INK, 400); t.setLineSpacing(0, 1.28f); c.addView(t, HeartGraph.lp(a, -1, -2, 6));
        return c;
    }
    // 0.148.0 K end
    /** 0.72.0: the ECG DAY BY DAY card: the watch line, the grid (21 days) and the legend. */
    private static void dayCard(Activity a, LinearLayout box, EcgSeg.Grid g) {
        box.removeAllViews(); boolean any = false; for (int m : EcgSeg.ROWS) if (EcgSeg.hasRow(g, m)) { any = true; break; }
        if (!any) return;
        LinearLayout c = card(a); c.addView(HeartGraph.label(a, "ECG DAY BY DAY", 11, MUT, 400));
        TextView w = HeartGraph.label(a, EcgSeg.watch(g), 13, INK, 400); w.setLineSpacing(0, 1.3f); c.addView(w, HeartGraph.lp(a, -1, -2, 8));
        EcgDayGrid grid = new EcgDayGrid(a); final TextView pk = HeartGraph.label(a, "Tap a square for its numbers.", 12, MUT, 400);
        grid.set(g, new EcgDayGrid.Pick() { @Override public void onPick(String t) { pk.setText(t); } });
        c.addView(grid, HeartGraph.lp(a, -1, -2, 10)); c.addView(pk, HeartGraph.lp(a, -1, -2, 6));
        TextView lg = HeartGraph.label(a, Explain.dayGrid(), 12, MUT, 400); lg.setLineSpacing(0, 1.25f); c.addView(lg, HeartGraph.lp(a, -1, -2, 8));
        box.addView(c, HeartGraph.lp(a, -1, -2, 10));
    }

    private static LinearLayout card(Context c) {
        LinearLayout l = new LinearLayout(c); l.setOrientation(LinearLayout.VERTICAL); l.setBackground(glass(c, 20)); int p = Math.round(dp(c, 16)); l.setPadding(p, Math.round(dp(c, 14)), p, Math.round(dp(c, 14))); return l;
    }

    /**
     * 0.108.0: one metric card built round YOUR usual: name, pill (from the usual band) and a chevron; the newest value large; the headline "today 62 bpm · usual 58–64 · up 3 on your usual"; the values as dots with your
     * 7-day average line over the shaded usual band (middle half of the 30 days before, middle dashed); one line on the trend. Tap for the detail. ECG measures use the usual of the same time of day when the judge chose it
     * (TrendSeries.judge) and that time of day has enough values in the 30 days, otherwise every reading.
     */
    private static View card(final Activity a, final TrendSeries.Series s, final TrendSeries.Judged j, double win) {
        CardUsual cu = cardUsual(s, j); TrendSeries.Series us = cu.used; String ctx = cu.ctx; TrendStats.Usual u = cu.u;      // 0.110.0: one rule with the Trends ring
        TrendStats.Result r = us == j.used ? j.r : TrendStats.analyse(s.day, s.v, win, 60.0, s.minSpread, s.slopeUnit, !s.ecg);      // review C: the trend line and count follow the readings the card now shows
        final int bk = u.baseline ? u.bucket : us != s && s.ecg && s.size() > 0 ? s.bucket[s.size() - 1] : -1;      // the detail opens on the same time of day as the card
        Object[] ch = TrendText.usualChip(s, u); final int cc = kindColour((Integer) ch[1]);
        LinearLayout c = card(a); c.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { try { detail(a, s, bk); } catch (Throwable ignored) { } } });
        LinearLayout row1 = new LinearLayout(a); row1.setOrientation(LinearLayout.HORIZONTAL); row1.setGravity(Gravity.CENTER_VERTICAL);
        row1.addView(HeartGraph.label(a, s.name.toUpperCase(Locale.UK), 11, MUT, 400), new LinearLayout.LayoutParams(0, -2, 1f));
        TextView pill = HeartGraph.pill(a, (String) ch[0], alpha(cc, 0.16f), cc); pill.setTextSize(10.5f); pill.setPadding(Math.round(dp(a, 10)), Math.round(dp(a, 4)), Math.round(dp(a, 10)), Math.round(dp(a, 4))); row1.addView(pill);
        TextView chev = HeartGraph.label(a, "  \u203A", 16, MUT, 300); row1.addView(chev); c.addView(row1);
        LinearLayout row2 = new LinearLayout(a); row2.setOrientation(LinearLayout.HORIZONTAL); row2.setGravity(Gravity.BOTTOM);
        row2.addView(HeartGraph.label(a, fmt(s, u.last), 30, INK, 300));
        TextView un = HeartGraph.label(a, " " + s.unit, 12, MUT, 400); un.setPadding(0, 0, 0, Math.round(dp(a, 5))); row2.addView(un);
        c.addView(row2, HeartGraph.lp(a, -1, -2, 0));
        TextView hl = HeartGraph.label(a, "", 14, INK, 400); hl.setText(headline(s, u, when(s, u.lastDay))); hl.setLineSpacing(0, 1.2f); c.addView(hl, HeartGraph.lp(a, -1, -2, 2));
        String notes = notesOf(s, u);      // 0.117.0 (B1): what the usual is made of, the sensor-chip readings left out, the method step
        if (!notes.isEmpty()) { TextView nt = HeartGraph.label(a, notes, 11.5f, MUT, 400); nt.setLineSpacing(0, 1.2f); c.addView(nt, HeartGraph.lp(a, -1, -2, 4)); }
        Spark sp = new Spark(a); sp.set(us, u, win, s.color, u.enough && u.side != 0 ? cc : s.color); c.addView(sp, HeartGraph.lp(a, -1, Math.round(dp(a, 64)), 8));
        String tx = trendText(s, r, win); if (!ctx.isEmpty() && !u.baseline) tx += "  \u00b7  usual of your " + ctx;
        double ageD = System.currentTimeMillis() / 86400000.0 - u.lastDay; if (ageD > oldAfter(s)) tx += "  \u00b7  latest " + (int) ageD + " days ago";
        TextView tr = HeartGraph.label(a, tx, 11, r.trend == 0 ? MUT : (favour(s, r.slopePerWeek) > 0 ? GREEN : favour(s, r.slopePerWeek) < 0 ? GOLD : GREY), 400); tr.setLineSpacing(0, 1.2f); c.addView(tr, HeartGraph.lp(a, -1, -2, 6));
        try { addKLines148(a, c, s); } catch (Throwable ignored) { }      // 0.148.0 K: the 7-night and long-term lines, what it is, how much to trust it
        return c;
    }

    // ------------------------------------------------------------------ sparkline
    /** 0.108.0: the values of the window as dots, your 7-day average as the line, the usual band shaded with its middle dashed, the newest value ringed. ECG: wrist = gold dot, ankle = violet diamond (0.94.0). */
    static final class Spark extends View {
        private TrendSeries.Series s; private TrendStats.Usual u; private double win; private int color, dotColor;
        Spark(Context c) { super(c); }
        void set(TrendSeries.Series s, TrendStats.Usual u, double win, int color, int dot) { this.s = s; this.u = u; this.win = win; this.color = color; this.dotColor = dot; invalidate(); }
        @Override protected void onDraw(Canvas cv) { try { paintIt(cv); } catch (Throwable ignored) { } }
        private void paintIt(Canvas cv) {
            if (s == null || u == null || s.size() == 0 || Double.isNaN(u.lastDay)) return; Context c = getContext(); float w = getWidth(), h = getHeight(), padY = dp(c, 7), padX = dp(c, 4);
            double tEnd = u.lastDay, t0 = tEnd - win, w0 = TrendStats.windowStart(tEnd, win, !s.ecg); int n = 0; for (int i = 0; i < s.size(); i++) if (s.day[i] >= w0 && s.day[i] <= tEnd) n++;      // 0.122.0 (F8): whole days (7 days = 7 nights)
            if (n == 0) return; float[] xs = new float[n], ys = new float[n]; double[] dA = new double[n], vA = new double[n]; int[] pi = new int[n]; int k = 0;
            double lo = 1e300, hi = -1e300; for (int i = 0; i < s.size(); i++) if (s.day[i] >= w0 && s.day[i] <= tEnd) { lo = Math.min(lo, s.v[i]); hi = Math.max(hi, s.v[i]); }
            if (u.enough) { lo = Math.min(lo, u.p25); hi = Math.max(hi, u.p75); }
            if (u.enough && u.baseline) { lo = Math.min(lo, u.p10); hi = Math.max(hi, u.p90); }      // 0.117.0 (B1)
            double span = Math.max(hi - lo, 1e-6), padv = span * 0.12; lo -= padv; hi += padv; span = hi - lo;
            for (int i = 0; i < s.size(); i++) if (s.day[i] >= w0 && s.day[i] <= tEnd) { xs[k] = (float) (padX + (w - 2 * padX) * (s.day[i] - t0) / win); ys[k] = (float) (padY + (h - 2 * padY) * (1 - (s.v[i] - lo) / span)); dA[k] = s.day[i]; vA[k] = s.v[i]; pi[k] = i; k++; }
            if (u.enough && u.baseline) {      // 0.117.0 (B1): your usual = the middle 80 % (light); the middle half is drawn darker below
                float o1 = (float) (padY + (h - 2 * padY) * (1 - (u.p90 - lo) / span)), o2 = (float) (padY + (h - 2 * padY) * (1 - (u.p10 - lo) / span)); if (o2 - o1 < dp(c, 2)) { float m = (o1 + o2) / 2f; o1 = m - dp(c, 1); o2 = m + dp(c, 1); }
                cv.drawRoundRect(new RectF(0, o1, w, o2), dp(c, 5), dp(c, 5), paint(alpha(color, 0.09f)));
            }
            if (u.enough) {
                float y1 = (float) (padY + (h - 2 * padY) * (1 - (u.p75 - lo) / span)), y2 = (float) (padY + (h - 2 * padY) * (1 - (u.p25 - lo) / span)); if (y2 - y1 < dp(c, 2)) { float m = (y1 + y2) / 2f; y1 = m - dp(c, 1); y2 = m + dp(c, 1); }
                cv.drawRoundRect(new RectF(0, y1, w, y2), dp(c, 5), dp(c, 5), paint(alpha(color, 0.14f)));
                Paint mid = paint(alpha(color, 0.45f)); mid.setStrokeWidth(dp(c, 1)); mid.setPathEffect(new android.graphics.DashPathEffect(new float[] { dp(c, 3), dp(c, 4) }, 0)); float ym = (float) (padY + (h - 2 * padY) * (1 - (u.med - lo) / span)); cv.drawLine(0, ym, w, ym, mid);
            }
            float rd = dp(c, n > 60 ? 1.5f : n > 25 ? 1.9f : 2.5f);
            for (int i = 0; i < n; i++) {
                int ps = s.ecg && pi[i] < s.pos.length ? s.pos[pi[i]] : -1;
                if (ps == 1) { Path dm = new Path(); float q = rd * 1.4f; dm.moveTo(xs[i], ys[i] - q); dm.lineTo(xs[i] + q, ys[i]); dm.lineTo(xs[i], ys[i] + q); dm.lineTo(xs[i] - q, ys[i]); dm.close(); cv.drawPath(dm, paint(alpha(0xFF8E93E8, 0.85f))); }
                else cv.drawCircle(xs[i], ys[i], rd, paint(ps == 0 ? alpha(GOLD, 0.85f) : alpha(color, 0.55f)));
            }
            double[][] av = TrendStats.trailing(dA, vA, n, 7.0, !s.ecg); int na = av[0].length;
            if (na >= 2) {
                float[] ax = new float[na], ay = new float[na]; for (int q = 0; q < na; q++) { ax[q] = (float) (padX + (w - 2 * padX) * (av[0][q] - t0) / win); ay[q] = (float) (padY + (h - 2 * padY) * (1 - (av[1][q] - lo) / span)); }
                Path ap = new Path(); Trends.smoothPath(ap, ax, ay, na);
                Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG); glow.setStyle(Paint.Style.STROKE); glow.setStrokeCap(Paint.Cap.ROUND); glow.setStrokeJoin(Paint.Join.ROUND); glow.setStrokeWidth(dp(c, 6f)); glow.setColor(alpha(color, 0.14f)); cv.drawPath(ap, glow);
                Paint ln = new Paint(Paint.ANTI_ALIAS_FLAG); ln.setStyle(Paint.Style.STROKE); ln.setStrokeCap(Paint.Cap.ROUND); ln.setStrokeJoin(Paint.Join.ROUND); ln.setStrokeWidth(dp(c, 2.2f)); ln.setColor(color); cv.drawPath(ap, ln);
            }
            cv.drawCircle(xs[n - 1], ys[n - 1], dp(c, 7), paint(alpha(dotColor, 0.22f))); cv.drawCircle(xs[n - 1], ys[n - 1], dp(c, 3.6f), paint(dotColor));
        }
    }

    // ------------------------------------------------------------------ detail
    private static int dBucket = -1;       // -1 all times of day

    static void detail(final Activity a, final TrendSeries.Series s0) { detail(a, s0, -1); }

    /** 0.108.0: bucket0 = the time of day the card's usual came from (-1 all times). */
    static void detail(final Activity a, final TrendSeries.Series s0, int bucket0) {
        final Dialog dlg = new Dialog(a, android.R.style.Theme_Black_NoTitleBar_Fullscreen); dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);
        ScrollView sv = new ScrollView(a); sv.setBackgroundColor(BG); sv.setVerticalScrollBarEnabled(false);
        final LinearLayout col = new LinearLayout(a); col.setOrientation(LinearLayout.VERTICAL); int pad = Math.round(dp(a, 16)); col.setPadding(pad, Math.round(dp(a, 30)), pad, Math.round(dp(a, 28))); sv.addView(col);
        LinearLayout top = new LinearLayout(a); top.setOrientation(LinearLayout.HORIZONTAL); top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(HeartGraph.label(a, s0.name, 26, INK, 300), new LinearLayout.LayoutParams(0, -2, 1f));
        TextView close = HeartGraph.pill(a, "Back", 0x1AFFFFFF, INK); close.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { dlg.dismiss(); } }); top.addView(close); col.addView(top);
        final LinearLayout chips = new LinearLayout(a); chips.setOrientation(LinearLayout.HORIZONTAL); HorizontalScrollView hs = new HorizontalScrollView(a); hs.setHorizontalScrollBarEnabled(false); hs.addView(chips); col.addView(hs, HeartGraph.lp(a, -1, -2, 12));
        final TextView headline = HeartGraph.label(a, "", 14, INK, 400); headline.setLineSpacing(0, 1.3f); col.addView(headline, HeartGraph.lp(a, -1, -2, 12));
        final TextView sub = HeartGraph.label(a, "", 11, MUT, 400); sub.setLineSpacing(0, 1.25f); col.addView(sub, HeartGraph.lp(a, -1, -2, 4));      // 0.108.0: what the usual is made of
        final TextView read = HeartGraph.label(a, "Touch the graph to read a point.", 11, MUT, 400); col.addView(read, HeartGraph.lp(a, -1, -2, 8));
        final DetailChart chart = new DetailChart(a); col.addView(chart, HeartGraph.lp(a, -1, Math.round(dp(a, 250)), 4));
        {   // 0.101.0: legend of the three line styles
            android.text.SpannableStringBuilder l0 = new android.text.SpannableStringBuilder();
            String[] w0 = { "\u25CF", s0.ecg ? " reading    " : " night    ", "\u25AC", " 7-day average    ", "\u25A0", " your usual (middle half)    ", "- -", " its middle" }; int[] c0 = { alpha(s0.color, 0.8f), MUT, s0.color, MUT, alpha(s0.color, 0.35f), MUT, alpha(s0.color, 0.8f), MUT };      // 0.108.0
            for (int q = 0; q < w0.length; q++) { int st = l0.length(); l0.append(w0[q]); l0.setSpan(new android.text.style.ForegroundColorSpan(c0[q]), st, l0.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE); }
            TextView lt0 = HeartGraph.label(a, "", 11, MUT, 400); lt0.setText(l0); col.addView(lt0, HeartGraph.lp(a, -1, -2, 6));
        }
        if (s0.ecg) {
            android.text.SpannableStringBuilder lg = new android.text.SpannableStringBuilder();
            String[] w = { "\u25CF", " wrist     ", "\u25C6", " ankle     ", "\u25CB", " today" };
            int[] cl = { GOLD, MUT, 0xFF8E93E8, MUT, INK, MUT };
            for (int q = 0; q < w.length; q++) { int st = lg.length(); lg.append(w[q]); lg.setSpan(new android.text.style.ForegroundColorSpan(cl[q]), st, lg.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE); }
            TextView lt = HeartGraph.label(a, "", 11, MUT, 400); lt.setText(lg); col.addView(lt, HeartGraph.lp(a, -1, -2, 6));
        }
        final LinearLayout tiles = new LinearLayout(a); tiles.setOrientation(LinearLayout.VERTICAL); col.addView(tiles, HeartGraph.lp(a, -1, -2, 14));
        LinearLayout about = card(a); about.addView(HeartGraph.label(a, "WHAT THIS MEANS", 11, MUT, 400));
        TextView at = HeartGraph.label(a, explain(s0.name) + "\n\nOnly your own line matters here: another device or method will read higher or lower for the same you, but it should rise and fall with it.", 14, INK, 400); at.setLineSpacing(0, 1.28f); about.addView(at, HeartGraph.lp(a, -1, -2, 6)); col.addView(about, HeartGraph.lp(a, -1, -2, 14));
        try { View tc148 = trustCard148(a, s0); if (tc148 != null) col.addView(tc148, HeartGraph.lp(a, -1, -2, 14)); } catch (Throwable ignored) { }      // 0.148.0 K: HOW MUCH TO TRUST THIS
        dBucket = s0.ecg && bucket0 >= 0 && bucket0 <= 2 ? bucket0 : -1;
        final Runnable[] redraw = new Runnable[1];
        redraw[0] = new Runnable() { @Override public void run() {
            chips.removeAllViews();
            for (int i = 0; i < RANGE_L.length; i++) { final int ri = i; TextView t = HeartGraph.pill(a, RANGE_L[i], i == range ? BLUE : 0x1AFFFFFF, i == range ? 0xFF05131E : INK); t.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { range = ri; redraw[0].run(); } }); LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(-2, -2); l.rightMargin = Math.round(dp(a, 8)); chips.addView(t, l); }
            if (s0.ecg) {
                String[] nm = { "All times", "Morning", "Afternoon", "Evening" };
                for (int i = 0; i < nm.length; i++) { final int bi = i - 1; boolean on = dBucket == bi; TextView t = HeartGraph.pill(a, nm[i], on ? s0.color : 0x1AFFFFFF, on ? 0xFF05131E : INK); t.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { dBucket = bi; redraw[0].run(); } }); LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(-2, -2); l.rightMargin = Math.round(dp(a, 8)); if (i == 0) l.leftMargin = Math.round(dp(a, 6)); chips.addView(t, l); }
            }
            try {      // 0.108.0: a failure leaves a line, never a crash
            TrendSeries.Series s = s0.ecg && dBucket >= 0 ? s0.onlyBucket(dBucket) : s0; double win = RANGE_D[range];
            TrendStats.Result r = TrendStats.analyse(s.day, s.v, win, 60.0, s.minSpread, s.slopeUnit, !s.ecg);
            TrendStats.Usual u = usualOf(s);      // 0.108.0: the same usual as the card
            { TrendStats.Usual bu = null; try { bu = ecgUsual(s, dBucket >= 0); } catch (Throwable ignored) { } if (bu != null) u = bu; }      // 0.117.0 (B1): ECG on Baseline's usual (All times = every time of day)
            String ctx = s0.ecg && dBucket >= 0 ? " of your " + TrendSeries.BUCKET[dBucket] + " readings" : "";
            if (r.n == 0 || Double.isNaN(u.last)) { headline.setText("No values in this period yet."); sub.setText(""); } else {
                headline.setText(headline(s, u, when(s, u.lastDay)));
                if (u.baseline) sub.setText(notesOf(s0, u) + (u.enough ? (s.good == 0 ? " Higher or lower is not better or worse for this measure." : " Points outside it are green the better way, amber the other way.") : ""));
                else sub.setText(u.enough ? "Your usual" + ctx + ": the middle half of your " + u.n + " values in the " + (int) TrendStats.USUAL_DAYS + " days before, " + fmt(s, u.p25) + " to " + fmt(s, u.p75) + " " + s.unit + " (middle " + fmt(s, u.med) + ")." + (s.good == 0 ? " Higher or lower is not better or worse for this measure." : " Points outside it are green the better way, amber the other way.")
                        : "Your usual" + ctx + " is still being learned: it needs " + TrendStats.USUAL_MIN + " values in the " + (int) TrendStats.USUAL_DAYS + " days before the newest (" + u.n + " so far).");
            }
            chart.set(s, r, u, win, new Readout() { @Override public void show(String t) { read.setText(t); } });
            read.setText("Touch the graph to read a point.");
            tiles.removeAllViews();
            LinearLayout r1 = new LinearLayout(a), r2 = new LinearLayout(a); r1.setOrientation(LinearLayout.HORIZONTAL); r2.setOrientation(LinearLayout.HORIZONTAL);
            r1.addView(tile(a, "YOUR USUAL", u.enough ? (u.baseline ? fmt(s, u.p10) + "\u2013" + fmt(s, u.p90) : fmt(s, u.p25) + "\u2013" + fmt(s, u.p75)) : "\u2014", u.enough ? "middle " + fmtU(s, u.med) : "learning"), new LinearLayout.LayoutParams(0, -2, 1f)); r1.addView(tile(a, "CHANGE", u.enough ? signed(s, u.delta) : "\u2014", "newest vs middle"), new LinearLayout.LayoutParams(0, -2, 1f)); r1.addView(tile(a, "TREND", r.trend != 0 ? (r.trend > 0 ? "\u2191 " : "\u2193 ") + String.format(Locale.UK, "%.1f", Math.abs(r.slopePerWeek)) : r.n >= 6 ? "Steady" : "\u2014", r.trend != 0 ? s.unit + " a week" : "over " + (int) win + " days"), new LinearLayout.LayoutParams(0, -2, 1f));
            r2.addView(tile(a, "LOWEST", fmtU(s, r.min), "in " + (int) win + " days"), new LinearLayout.LayoutParams(0, -2, 1f)); r2.addView(tile(a, "HIGHEST", fmtU(s, r.max), "in " + (int) win + " days"), new LinearLayout.LayoutParams(0, -2, 1f)); r2.addView(tile(a, s.ecg ? "READINGS" : "NIGHTS", String.valueOf(r.n), "in this period"), new LinearLayout.LayoutParams(0, -2, 1f));
            tiles.addView(r1); tiles.addView(r2, HeartGraph.lp(a, -1, -2, 8));
            } catch (Throwable e) { headline.setText("Could not draw this view."); }
        } };
        dlg.setContentView(sv); dlg.getWindow().setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT); dlg.show(); redraw[0].run();
    }

    private static View tile(Context c, String cap, String val, String note) {
        LinearLayout t = new LinearLayout(c); t.setOrientation(LinearLayout.VERTICAL); t.setBackground(glass(c, 16)); int p = Math.round(dp(c, 12)); t.setPadding(p, p, p, p);
        t.addView(HeartGraph.label(c, cap, 10, MUT, 400)); t.addView(HeartGraph.label(c, val, 18, INK, 300), HeartGraph.lp(c, -1, -2, 4)); t.addView(HeartGraph.label(c, note, 11, MUT, 400), HeartGraph.lp(c, -1, -2, 2));
        LinearLayout w = new LinearLayout(c); w.setPadding(Math.round(dp(c, 3)), 0, Math.round(dp(c, 3)), 0); w.addView(t, new LinearLayout.LayoutParams(-1, -2)); return w;
    }

    interface Readout { void show(String s); }

    static final class DetailChart extends View {
        private TrendSeries.Series s; private TrendStats.Result r; private TrendStats.Usual u = new TrendStats.Usual(); private double win; private Readout ro; private float touchX = -1f;
        DetailChart(Context c) { super(c); }
        void set(TrendSeries.Series s, TrendStats.Result r, TrendStats.Usual u, double win, Readout ro) { this.s = s; this.r = r; this.u = u == null ? new TrendStats.Usual() : u; this.win = win; this.ro = ro; touchX = -1f; invalidate(); }
        private float xOf(double day, double t0, float w) { return (float) (dp(getContext(), 8) + (w - dp(getContext(), 16)) * (day - t0) / win); }
        @Override public boolean onTouchEvent(MotionEvent e) {
            if (s == null || r == null || r.n == 0) return true; int a = e.getActionMasked();
            try {
            if (a == MotionEvent.ACTION_DOWN || a == MotionEvent.ACTION_MOVE) {
                getParent().requestDisallowInterceptTouchEvent(true); double t0 = r.lastDay - win, w0 = TrendStats.windowStart(r.lastDay, win, !s.ecg); float w = getWidth(); int best = -1; float bd = 1e9f;
                for (int i = 0; i < s.size(); i++) { if (s.day[i] < w0 || s.day[i] > r.lastDay) continue; float dd = Math.abs(xOf(s.day[i], t0, w) - e.getX()); if (dd < bd) { bd = dd; best = i; } }
                if (best >= 0) { touchX = xOf(s.day[best], t0, w); SimpleDateFormat f = new SimpleDateFormat(s.ecg ? "EEE d MMM, HH:mm" : "EEE d MMM", Locale.UK); String z = u.enough ? "   (" + (s.v[best] >= u.med ? "+" : "\u2212") + fmt(s, Math.abs(s.v[best] - u.med)) + " vs your usual middle)" : "";
                    if (ro != null) ro.show(f.format(new Date(s.ts[best] * 1000L)) + "  \u00b7  " + fmtU(s, s.v[best]) + (s.ecg && s.bucket[best] >= 0 ? "  \u00b7  " + TrendSeries.BUCKET[s.bucket[best]] : "") + z); invalidate(); }
            }
            } catch (Throwable ignored) { }
            return true;
        }
        @Override protected void onDraw(Canvas cv) { try { paintIt(cv); } catch (Throwable ignored) { } }
        private void paintIt(Canvas cv) {
            if (s == null || r == null || r.n == 0) return; Context c = getContext(); float w = getWidth(), h = getHeight(), ch = h - dp(c, 22), top = dp(c, 8); double t0 = r.lastDay - win, w0 = TrendStats.windowStart(r.lastDay, win, !s.ecg);      // 0.122.0 (F8)
            double lo = r.min, hi = r.max; if (u.enough) { lo = Math.min(lo, u.p25); hi = Math.max(hi, u.p75); } double sp = Math.max(hi - lo, 1e-6); lo -= sp * 0.15; hi += sp * 0.15; sp = hi - lo; final double flo = lo, fsp = sp;
            Paint g = paint(0x14FFFFFF); g.setStrokeWidth(dp(c, 1)); Paint tx = paint(MUT); tx.setTextSize(dp(c, 10)); tx.setTypeface(font(c, 400)); tx.setTextAlign(Paint.Align.RIGHT);
            for (int k = 0; k < 5; k++) { float y = top + (ch - top) * k / 4f; cv.drawLine(0, y, w, y, g); cv.drawText(String.format(Locale.UK, "%." + Math.max(0, s.dec) + "f", lo + sp * (4 - k) / 4.0), w - dp(c, 2), y - dp(c, 3), tx); }
            if (u.enough) { float y1 = (float) (top + (ch - top) * (1 - (u.p75 - flo) / fsp)), y2 = (float) (top + (ch - top) * (1 - (u.p25 - flo) / fsp)); if (y2 - y1 < dp(c, 2)) { float m = (y1 + y2) / 2f; y1 = m - dp(c, 1); y2 = m + dp(c, 1); } cv.drawRoundRect(new RectF(0, y1, w, y2), dp(c, 8), dp(c, 8), paint(alpha(s.color, 0.14f)));      // 0.108.0: the middle half of the 30 days before
                Paint mid = paint(alpha(s.color, 0.4f)); mid.setStrokeWidth(dp(c, 1)); mid.setPathEffect(new android.graphics.DashPathEffect(new float[] { dp(c, 4), dp(c, 5) }, 0)); float ym = (float) (top + (ch - top) * (1 - (u.med - flo) / fsp)); cv.drawLine(0, ym, w, ym, mid);
                Paint cmp = paint(MUT); cmp.setTextSize(dp(c, 10)); cmp.setTypeface(font(c, 400)); cmp.setTextAlign(Paint.Align.LEFT); cv.drawText("Your usual " + fmt(s, u.p25) + "\u2013" + fmtU(s, u.p75), dp(c, 6), y1 - dp(c, 4), cmp); }
            int n = 0; for (int i = 0; i < s.size(); i++) if (s.day[i] >= w0 && s.day[i] <= r.lastDay) n++;
            float[] xs = new float[n], ys = new float[n]; int k2 = 0; for (int i = 0; i < s.size(); i++) if (s.day[i] >= w0 && s.day[i] <= r.lastDay) { xs[k2] = xOf(s.day[i], t0, w); ys[k2] = (float) (top + (ch - top) * (1 - (s.v[i] - flo) / fsp)); k2++; }
            if (n >= 6 && !Double.isNaN(r.slopePerWeek)) {          // the Theil-Sen line through the window
                double sl = r.slopePerWeek / 7.0; double[] ic = new double[n]; k2 = 0; for (int i = 0; i < s.size(); i++) if (s.day[i] >= w0 && s.day[i] <= r.lastDay) ic[k2++] = s.v[i] - sl * (s.day[i] - t0);
                double b0 = TrendStats.median(ic, n); float ya = (float) (top + (ch - top) * (1 - (b0 - flo) / fsp)), yb = (float) (top + (ch - top) * (1 - (b0 + sl * win - flo) / fsp));
                Paint tl = paint(alpha(INK, 0.5f)); tl.setStrokeWidth(dp(c, 1.4f)); tl.setPathEffect(new android.graphics.DashPathEffect(new float[] { dp(c, 7), dp(c, 5) }, 0)); cv.drawLine(xOf(t0, t0, w), ya, xOf(t0 + win, t0, w), yb, tl);
            }
            // 0.101.0: a thin straight line through the daily values, and the 7-day average as the bold line (trailing mean, one point per day)
            Path dl = new Path(); for (int q = 0; q < n; q++) { if (q == 0) dl.moveTo(xs[q], ys[q]); else dl.lineTo(xs[q], ys[q]); }
            Paint dly = new Paint(Paint.ANTI_ALIAS_FLAG); dly.setStyle(Paint.Style.STROKE); dly.setStrokeWidth(dp(c, 1f)); dly.setColor(alpha(s.color, 0.38f)); cv.drawPath(dl, dly);
            double[] dA = new double[n], vA = new double[n]; k2 = 0; for (int i = 0; i < s.size(); i++) if (s.day[i] >= w0 && s.day[i] <= r.lastDay) { dA[k2] = s.day[i]; vA[k2] = s.v[i]; k2++; }
            double[][] av = TrendStats.trailing(dA, vA, n, 7.0, !s.ecg); int na = av[0].length;
            if (na >= 2) {
                float[] ax = new float[na], ay = new float[na]; for (int q = 0; q < na; q++) { ax[q] = xOf(av[0][q], t0, w); ay[q] = (float) (top + (ch - top) * (1 - (av[1][q] - flo) / fsp)); }
                Path ap = new Path(); Trends.smoothPath(ap, ax, ay, na);
                Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG); glow.setStyle(Paint.Style.STROKE); glow.setStrokeCap(Paint.Cap.ROUND); glow.setStrokeJoin(Paint.Join.ROUND); glow.setStrokeWidth(dp(c, 8f)); glow.setColor(alpha(s.color, 0.16f)); cv.drawPath(ap, glow);
                Paint bold = new Paint(Paint.ANTI_ALIAS_FLAG); bold.setStyle(Paint.Style.STROKE); bold.setStrokeCap(Paint.Cap.ROUND); bold.setStrokeJoin(Paint.Join.ROUND); bold.setStrokeWidth(dp(c, 3.2f)); bold.setColor(s.color); cv.drawPath(ap, bold);
            }
            java.util.Calendar cal = java.util.Calendar.getInstance(); cal.set(java.util.Calendar.HOUR_OF_DAY, 0); cal.set(java.util.Calendar.MINUTE, 0); cal.set(java.util.Calendar.SECOND, 0); long today0 = cal.getTimeInMillis() / 1000L;
            k2 = 0; for (int i = 0; i < s.size(); i++) if (s.day[i] >= w0 && s.day[i] <= r.lastDay) {
                boolean out = u.enough && (s.v[i] < u.p25 || s.v[i] > u.p75); int dc = !out || s.good == 0 ? s.color : ((s.good * (s.v[i] - u.med) > 0) ? GREEN : GOLD);      // 0.108.0: outside your usual: green the better way, amber the other way
                float rd = dp(c, n > 45 ? 2.4f : 4.2f); int ps = s.ecg && i < s.pos.length ? s.pos[i] : -1;
                if (ps == 1) { Path dm = new Path(); float q = rd * 1.35f; dm.moveTo(xs[k2], ys[k2] - q); dm.lineTo(xs[k2] + q, ys[k2]); dm.lineTo(xs[k2], ys[k2] + q); dm.lineTo(xs[k2] - q, ys[k2]); dm.close(); cv.drawPath(dm, paint(0xFF8E93E8)); }
                else cv.drawCircle(xs[k2], ys[k2], rd, paint(ps == 0 ? GOLD : dc));
                if (ps >= 0 && out) { Paint rg = paint(dc); rg.setStyle(Paint.Style.STROKE); rg.setStrokeWidth(dp(c, 1.4f)); cv.drawCircle(xs[k2], ys[k2], rd * 1.9f, rg); }      // outside your usual: a ring in the colour it had before
                if (s.ecg && s.ts[i] >= today0) { Paint rg = paint(INK); rg.setStyle(Paint.Style.STROKE); rg.setStrokeWidth(dp(c, 1.6f)); cv.drawCircle(xs[k2], ys[k2], rd * 1.6f + dp(c, 2), rg); }      // today
                k2++; }
            if (n > 0) { cv.drawCircle(xs[n - 1], ys[n - 1], dp(c, 8), paint(alpha(s.color, 0.2f))); }
            tx.setTextAlign(Paint.Align.LEFT); SimpleDateFormat f = new SimpleDateFormat("d MMM", Locale.UK); cv.drawText(f.format(new Date((long) (t0 * 86400000.0))), 0, h - dp(c, 5), tx); tx.setTextAlign(Paint.Align.RIGHT); cv.drawText(f.format(new Date((long) (r.lastDay * 86400000.0))), w, h - dp(c, 5), tx);
            tx.setTextAlign(Paint.Align.CENTER); for (int q = 1; q <= 3; q++) { double dq = t0 + win * q / 4.0; cv.drawText(f.format(new Date((long) (dq * 86400000.0))), xOf(dq, t0, w), h - dp(c, 5), tx); }      // 0.101.0: date ticks along the axis
            if (touchX >= 0f) { Paint cur = paint(0x99FFFFFF); cur.setStrokeWidth(dp(c, 1)); cv.drawLine(touchX, top, touchX, ch, cur); }
        }
    }
}
