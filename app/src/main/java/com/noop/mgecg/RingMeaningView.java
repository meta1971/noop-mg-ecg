package com.noop.mgecg;

// FILE VERSION 0.129.0 (10 Dec 2026, review): the value stays on ONE line in its 78 dp column at any font size: it starts at valueSp and shrinks in 0.5 sp steps down to 9 sp until
//   it fits (fitSp, measured with the value's own paint at the phone's font scale; '6 h 15' and '12 / 10 / 3' wrapped from about 1.3 x font before), then ends with '...' if even 9 sp is too wide.
// FILE VERSION 0.129.0 (10 Dec 2026): NEW (builder M). The 'WHAT THE NUMBERS MEAN' card (mock2/plan.html) drawn from RingMeaning's rows with the app's own card look (glass 22, 16 dp padding,
//   the caps heading of caps(), Outfit at the app's weights, MUT / INK and UxKit.muted for the high-contrast setting): a heading, then one row per number, each under a hairline: on the
//   left the value in its colour and a small line under it, on the right the bold label (with the lane's swatch where the number is a chip's) and what it means; last 'THE RING'.
//   Drawing only: the words and numbers are RingMeaning's.

import android.content.Context;
import android.graphics.Paint;
import android.text.TextUtils;
import android.util.TypedValue;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

import static com.noop.mgecg.HealthViews.*;

final class RingMeaningView {
    private RingMeaningView() {}

    static final int TEXT = 0xFFC3CAD3, RULE = 0xFF1B2028;

    private static int px(Context c, float v) { return Math.round(dp(c, v)); }

    /** The value's size: 17 sp as the mock-up, smaller for a long value ('12 / 10 / 3', '15 h 00') so it stays on one line in its column. */
    static float valueSp(String v) { int n = v == null ? 0 : v.length(); return n <= 6 ? 17f : n <= 8 ? 14.5f : 13f; }

    static final float MIN_SP = 9f, MAX_SP = 17f, COL_DP = 78f;

    /** Measures a text's width in px at a size in sp. */
    interface Measure { float width(String s, float sp); }

    /** The size the value is drawn at: from startSp (clamped to 9-17 sp) down in 0.5 sp steps until it fits widthPx on one line; never under 9 sp. Pure. */
    static float fitSp(String v, float startSp, float widthPx, Measure m) {
        float sp = Math.max(MIN_SP, Math.min(MAX_SP, startSp));
        if (v == null || m == null) return sp;
        while (sp > MIN_SP && m.width(v, sp) > widthPx) sp -= 0.5f;
        return Math.max(MIN_SP, sp);
    }

    private static TextView tv(Context c, String s, float sp, int color, int weight) {
        TextView t = new TextView(c);
        t.setText(s); t.setTextSize(sp); t.setTextColor(UxKit.muted(c, color)); t.setTypeface(font(c, weight)); t.setIncludeFontPadding(false);
        return t;
    }

    /** An empty card (hidden until fill gives it rows). */
    static LinearLayout box(Context c) {
        LinearLayout b = new LinearLayout(c);
        b.setOrientation(LinearLayout.VERTICAL);
        b.setBackground(glass(c, 22));
        int p = px(c, 16); b.setPadding(p, p, p, px(c, 10));
        b.setVisibility(View.GONE);
        return b;
    }

    /** The card with these rows. */
    static LinearLayout card(Context c, List<RingMeaning.Row> rows) { LinearLayout b = box(c); fill(b, rows); return b; }

    /** (Re)fills a card made by box(): the heading and one row each; hidden when there is nothing to say. */
    static void fill(LinearLayout b, List<RingMeaning.Row> rows) {
        Context c = b.getContext();
        b.removeAllViews();
        if (rows == null || rows.isEmpty()) { b.setVisibility(View.GONE); return; }
        TextView h = tv(c, RingMeaning.TITLE, 11, MUT, 400); h.setLetterSpacing(0.16f);
        b.addView(h);
        for (RingMeaning.Row r : rows) {
            View rule = new View(c); rule.setBackgroundColor(RULE);
            LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, Math.max(1, px(c, 1))); rp.topMargin = px(c, 10); b.addView(rule, rp);
            b.addView(row(c, r), new LinearLayout.LayoutParams(-1, -2));
        }
        b.setVisibility(View.VISIBLE);
    }

    private static View row(Context c, RingMeaning.Row r) {
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL); row.setGravity(Gravity.TOP);
        row.setPadding(0, px(c, 10), 0, 0);
        LinearLayout left = new LinearLayout(c); left.setOrientation(LinearLayout.VERTICAL);
        if (r.ring) { TextView k = tv(c, RingMeaning.RING, 11, MUT, 400); k.setLetterSpacing(0.10f); k.setPadding(0, px(c, 2), 0, 0); left.addView(k); }
        else {
            final TextView val = tv(c, r.value, valueSp(r.value), r.col != 0 ? r.col : INK, 600);
            val.setMaxLines(1); val.setSingleLine(true); val.setEllipsize(TextUtils.TruncateAt.END);
            final android.util.DisplayMetrics dm = c.getResources().getDisplayMetrics();
            val.setTextSize(fitSp(r.value, valueSp(r.value), px(c, COL_DP), new Measure() {
                @Override public float width(String s, float sp) { Paint p = new Paint(val.getPaint()); p.setTextSize(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, sp, dm)); return p.measureText(s); }
            }));
            left.addView(val, new LinearLayout.LayoutParams(-1, -2));
            if (r.sub.length() > 0) { TextView s = tv(c, r.sub, 10.5f, MUT, 400); s.setLineSpacing(0, 1.15f); LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-2, -2); sp.topMargin = px(c, 3); left.addView(s, sp); }
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(px(c, COL_DP), -2); lp.rightMargin = px(c, 12);
        row.addView(left, lp);
        SpannableStringBuilder sb = new SpannableStringBuilder();
        if (r.dot && r.col != 0) { sb.append("● "); sb.setSpan(new ForegroundColorSpan(r.col), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE); }
        if (!r.ring && r.label.length() > 0) {
            int s0 = sb.length(); sb.append(r.label);
            sb.setSpan(new ForegroundColorSpan(UxKit.muted(c, INK)), s0, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            sb.setSpan(new StyleSpan(android.graphics.Typeface.BOLD), s0, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            sb.append(": ");
        }
        sb.append(r.text);
        TextView t = tv(c, "", 12.5f, TEXT, 300); t.setText(sb); t.setLineSpacing(0, 1.25f);
        row.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
        left.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS); t.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        row.setContentDescription(r.spoken());      // TalkBack reads the row once: value, sub, label, meaning
        return row;
    }
}
