package com.noop.mgecg;

// FILE VERSION 0.151.0 (23 Dec 2026): (SAFELINE) 'none marked early'.
// FILE VERSION 0.97.0 (28 Nov 2026): NEW. The landscape strip of a SAVED reading (mockup board 18): the strip across the screen with the gap before each beat, the strap's quality ribbon under it, drag to move
// along the reading, tap for the gap under the finger, and the numbers of the reading on the right. It reads the stored samples like the Strip and Rhythm screens and changes nothing. The live graph is untouched
// (LiveFullActivity keeps the live landscape view).

import android.app.Activity;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;
import java.util.Locale;

public class StripLandActivity extends Activity {
    private static final int BG = HealthViews.BG, INK = HealthViews.INK, MUT = HealthViews.MUT, GOLD = HealthViews.GOLD, TEAL = HealthViews.TEAL, CARD = HealthViews.CARD;
    private LinearLayout left, right;
    private TextView status;
    private String path;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        try { getWindow().setStatusBarColor(BG); getWindow().setNavigationBarColor(BG); } catch (Throwable ignored) { }
        path = getIntent() == null ? null : getIntent().getStringExtra("path");
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.HORIZONTAL);
        root.setBackgroundColor(BG);
        root.setPadding(dp(12), dp(10), dp(12), dp(10));
        left = new LinearLayout(this); left.setOrientation(LinearLayout.VERTICAL);
        right = new LinearLayout(this); right.setOrientation(LinearLayout.VERTICAL);
        root.addView(left, new LinearLayout.LayoutParams(0, -1, 1f));
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(dp(210), -1); rp.leftMargin = dp(12);
        root.addView(right, rp);
        setContentView(root);

        LinearLayout bar = new LinearLayout(this); bar.setOrientation(LinearLayout.HORIZONTAL); bar.setGravity(Gravity.CENTER_VERTICAL);
        TextView back = text("‹", 26, INK, 600); back.setGravity(Gravity.CENTER); back.setBackground(round(CARD, 20));
        back.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { finish(); } });
        bar.addView(back, new LinearLayout.LayoutParams(dp(40), dp(40)));
        left.addView(bar, new LinearLayout.LayoutParams(-1, -2));
        status = text(path == null ? "No reading was given." : "Reading the stored samples…", 13, MUT, 400);
        status.setPadding(dp(4), dp(14), 0, 0);
        left.addView(status);
        if (path == null) return;
        EcgBoard.load(this, new File(path), true, new EcgBoard.Done() { @Override public void got(EcgBoard.Lite l) { if (!isFinishing()) fill(l, bar); } });
    }

    private void fill(EcgBoard.Lite l, LinearLayout bar) {
        left.removeView(status);
        if (!l.ok() || l.s == null) { status = text(l.err == null ? "Nothing to draw." : l.err, 13, MUT, 400); status.setPadding(dp(4), dp(14), 0, 0); left.addView(status); return; }
        String when = l.unix <= 0 ? "" : new java.text.SimpleDateFormat("EEE d MMM  HH:mm", Locale.UK).format(new java.util.Date(l.unix * 1000L));
        bar.addView(chip(when.isEmpty() ? "Saved reading" : when, GOLD), margin(dp(10)));
        if (!"-".equals(l.grade)) bar.addView(chip("Grade " + l.grade, TEAL), margin(dp(8)));
        bar.addView(chip("500 Hz raw", TEAL), margin(dp(8)));
        TextView sc = chip("Scale provisional", GOLD); bar.addView(sc, margin(dp(8)));

        int n = l.s.mv.length; float[] mv = new float[n];
        for (int i = 0; i < n; i++) mv[i] = (float) l.s.mv[i];
        EcgBoard.StripView sv = new EcgBoard.StripView(this, true, 2, 0f);
        sv.setData(mv, l.s.quality, l.s.beats, 0, l.winStart);
        LinearLayout card = new LinearLayout(this); card.setOrientation(LinearLayout.VERTICAL); card.setBackground(round(CARD, 18)); card.setPadding(dp(8), dp(6), dp(8), dp(6));
        card.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-1, 0, 1f); cp.topMargin = dp(10);
        left.addView(card, cp);
        TextView lg = text("Gold: clean, measured.  Grey: not measured.  Teal ribbon: the strap's quality good.  Pink: poor.   Drag to move along the reading, tap for a gap.", 11, MUT, 400);
        lg.setPadding(dp(4), dp(8), 0, 0);
        left.addView(lg);

        LinearLayout hc = new LinearLayout(this); hc.setOrientation(LinearLayout.VERTICAL); hc.setBackground(round(CARD, 18)); hc.setPadding(dp(16), dp(14), dp(16), dp(14));
        hc.addView(text("HEART RATE", 11, MUT, 600));
        LinearLayout big = new LinearLayout(this); big.setOrientation(LinearLayout.HORIZONTAL); big.setGravity(Gravity.BOTTOM);
        big.addView(text("-".equals(l.hr) ? "—" : l.hr, 46, INK, 200));
        TextView u = text("bpm", 13, MUT, 400); u.setPadding(dp(6), 0, 0, dp(8)); big.addView(u);
        hc.addView(big);
        hc.addView(row("R–R", l.g != null && l.g.n >= 3 ? EcgBoard.fmtMs(l.g.med) + " ms" : "–"));
        hc.addView(row("Clean", EcgBoard.fmtMs(l.cleanS) + " of " + EcgBoard.fmtMs(l.totalS) + " s"));
        hc.addView(row("HRV", "-".equals(l.hrv) ? "–" : l.hrv + " ms"));
        // was: hc.addView(row("Beats", l.g == null ? "–" : (l.g.beats + (l.g.earlyCount == 0 ? ", none early" : ", " + l.g.earlyCount + " early"))));      // 0.151.0 SAFELINE (was)
        hc.addView(row("Beats", l.g == null ? "–" : (l.g.beats + (l.g.earlyCount == 0 ? ", none marked early" : ", " + l.g.earlyCount + " early"))));      // 0.151.0 SAFELINE
        if (!Double.isNaN(l.qtMs)) { TextView qv = row("QT (experimental)", EcgBoard.fmtMs(l.qtMs) + " ms"); qv.setTextColor(GOLD); hc.addView(qv); }
        right.addView(hc, new LinearLayout.LayoutParams(-1, -2));
        TextView open = text("Open report", 15, 0xFF05131E, 600); open.setGravity(Gravity.CENTER); open.setBackground(round(GOLD, 24));
        final String pp = path;
        open.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { startActivity(new android.content.Intent(StripLandActivity.this, ReportActivity.class).putExtra("path", pp)); } });
        LinearLayout.LayoutParams op = new LinearLayout.LayoutParams(-1, dp(48)); op.topMargin = dp(12);
        right.addView(open, op);
        TextView note = text("Saved reading, not live. Numbers are the report's own; the scale of the mV axis is provisional. Not a diagnosis.", 10.5f, MUT, 400);
        note.setPadding(dp(4), dp(10), 0, 0);
        right.addView(note);
    }

    private TextView row(String k, String v) {
        TextView t = text(k + "   " + v, 13, INK, 400);
        t.setPadding(0, dp(7), 0, 0);
        return t;
    }

    private LinearLayout.LayoutParams margin(int l) { LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2); p.leftMargin = l; return p; }

    private TextView chip(String s, int color) {
        TextView t = text(s, 11.5f, color, 400);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(12), dp(7), dp(12), dp(7));
        GradientDrawable g = new GradientDrawable();
        g.setColor(HealthViews.alpha(color, 0.10f)); g.setCornerRadius(dp(16)); g.setStroke(dp(1), HealthViews.alpha(color, 0.35f));
        t.setBackground(g);
        return t;
    }

    private TextView text(String s, float sp, int color, int weight) {
        TextView t = new TextView(this);
        t.setText(s); t.setTextSize(sp); t.setTextColor(color); t.setTypeface(HealthViews.font(this, weight)); t.setIncludeFontPadding(false);
        return t;
    }

    private GradientDrawable round(int color, float r) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color); g.setCornerRadius(dp(r));
        return g;
    }

    private int dp(float v) { return Math.round(HealthViews.dp(this, v)); }
}
