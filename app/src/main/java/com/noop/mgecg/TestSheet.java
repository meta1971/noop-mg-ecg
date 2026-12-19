package com.noop.mgecg;

// FILE VERSION 0.146.0 (18 Dec 2026): (GTEST) NEW, item B9: the guided-test sheet (same glass bottom-sheet look as the Lab sheets, GuidedRun's 'cue line + next in m:ss' style).
//   The list of tests (time needed, what each decodes, what to have ready, the last result card), Start (asks first, with the set-up text), Stop, the live cue line, the
//   'Plugged in' / 'Unplugged' button of a tap step, the metronome (beep + flashing dot) for G4, the 'SpO2 now' card of A6 and the result card. While open it ticks the
//   frame once a second; closed, the test goes on through Hooks.scheduleAt alarms and the pulls. Copy H: open() does nothing (no strap tests in copy H).

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Locale;

final class TestSheet {
    private final Activity a; private final GuidedTest.Hooks h;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private Dialog dlg; private LinearLayout runBox, list; private TextView nowT, nextT, progT, nowCardT, tapB, stopB; private View dot; private GradientDrawable dotG;
    private ToneGenerator tone; private long lastTickMs, nextBeatMs; private int beat, shownPhase = -1; private String shownId = ""; private boolean open;

    private TestSheet(Activity a, GuidedTest.Hooks h) { this.a = a; this.h = h; }

    /** Opens the sheet. Copy H: nothing (strap tests never run there). */
    static void open(Activity a, GuidedTest.Hooks h) {
        if (BuildConfig.COPY_H) return;
        if (a == null || h == null || a.isFinishing()) return;
        new TestSheet(a, h).show();
    }

    /** One line for the research row that opens the sheet: the running test and its step, or how many tests there are. */
    static String summary(GuidedTest.Hooks h) {
        if (BuildConfig.COPY_H || h == null) return "";
        GuidedTest.Run r = GuidedTest.current(h);
        if (GuidedTest.active(r)) { String[] l = GuidedTest.live(r, h.nowMs()); return "Running: " + l[2]; }
        return GuidedTests.ALL.length + " tests: charge, wear bench, fit with walking, metronome walk, rolls vs taps, wrist cycles, nap SpO2, slot rule";
    }

    // ------------------------------------------------------------------ views
    private int dp(float v) { return Math.round(HealthViews.dp(a, v)); }
    private TextView t(String s, float sp, int color, int weight) {
        TextView x = new TextView(a); x.setText(s); x.setTextSize(sp); x.setTextColor(color); x.setTypeface(HealthViews.font(a, weight)); x.setIncludeFontPadding(false); x.setLineSpacing(0, 1.2f); return x;
    }
    private LinearLayout.LayoutParams lp(int w, int hgt, int top) { LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, hgt); p.topMargin = dp(top); return p; }
    private TextView pill(String s, int bg, int fg) {
        TextView x = t(s, 14, fg, 600); x.setGravity(Gravity.CENTER); x.setPadding(dp(14), dp(9), dp(14), dp(9));
        GradientDrawable g = new GradientDrawable(); g.setColor(bg); g.setCornerRadius(dp(20)); x.setBackground(g); return x;
    }
    private TextView caps(String s) { TextView x = t(s, 11, 0xFF6EC3FF, 600); x.setLetterSpacing(0.12f); return x; }

    private void show() {
        LinearLayout box = new LinearLayout(a); box.setOrientation(LinearLayout.VERTICAL);
        box.addView(t("Each test puts the strap in a known situation and logs what it reports. Captures and reads only: nothing is written to the strap. Results say OBSERVED only for what the data shows, otherwise 'not enough data'. Two closing pulls (+2 and +10 min) come after each test; the result card follows. Copies A, B and C.", 12, HealthViews.MUT, 400), new LinearLayout.LayoutParams(-1, -2));
        runBox = new LinearLayout(a); runBox.setOrientation(LinearLayout.VERTICAL); runBox.setBackground(HealthViews.glass(a, 16)); runBox.setPadding(dp(16), dp(14), dp(16), dp(14));
        runBox.addView(caps("NOW"));
        nowT = t("", 17, HealthViews.INK, 400); runBox.addView(nowT, lp(-1, -2, 6));
        nextT = t("", 13, 0xFFF2B84B, 400); runBox.addView(nextT, lp(-1, -2, 6));
        progT = t("", 12, HealthViews.MUT, 400); runBox.addView(progT, lp(-1, -2, 6));
        dot = new View(a); dotG = new GradientDrawable(); dotG.setShape(GradientDrawable.OVAL); dotG.setColor(0x332FA8F0); dot.setBackground(dotG);
        LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(dp(64), dp(64)); dl.topMargin = dp(10); dl.gravity = Gravity.CENTER_HORIZONTAL; runBox.addView(dot, dl);
        nowCardT = t("", 13, HealthViews.TEAL, 400); runBox.addView(nowCardT, lp(-1, -2, 8));
        LinearLayout btns = new LinearLayout(a); btns.setOrientation(LinearLayout.HORIZONTAL); btns.setGravity(Gravity.CENTER_VERTICAL);
        tapB = pill("", 0xFF2FA8F0, 0xFF07090C); tapB.setOnClickListener(v -> { GuidedTest.tap(h); refresh(true); });
        stopB = pill("Stop test", 0x1AFFFFFF, HealthViews.INK); stopB.setOnClickListener(v -> askStop());
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(0, -2, 1f); bl.rightMargin = dp(8);
        btns.addView(tapB, bl); btns.addView(stopB, new LinearLayout.LayoutParams(0, -2, 1f));
        runBox.addView(btns, lp(-1, -2, 12));
        box.addView(runBox, lp(-1, -2, 12));
        box.addView(caps("TESTS"), lp(-1, -2, 18));
        list = new LinearLayout(a); list.setOrientation(LinearLayout.VERTICAL); box.addView(list, lp(-1, -2, 4));
        fillList();
        dlg = sheet("Guided tests", box);
        dlg.setOnDismissListener(x -> close());
        dlg.show();
        open = true;
        try { tone = new ToneGenerator(AudioManager.STREAM_MUSIC, 80); } catch (Throwable e) { tone = null; }
        refresh(true);
        ui.post(loop);
    }

    private Dialog sheet(String title, View content) {
        final Dialog d = new Dialog(a);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout box = new LinearLayout(a); box.setOrientation(LinearLayout.VERTICAL); box.setBackground(HealthViews.glass(a, 26)); box.setPadding(dp(18), dp(18), dp(18), dp(18));
        LinearLayout head = new LinearLayout(a); head.setOrientation(LinearLayout.HORIZONTAL); head.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(t(title, 22, HealthViews.INK, 400), new LinearLayout.LayoutParams(0, -2, 1f));
        TextView done = t("Done", 15, HealthViews.BLUE, 600); done.setPadding(dp(12), dp(8), dp(4), dp(8)); done.setOnClickListener(v -> d.dismiss()); head.addView(done);
        box.addView(head, new LinearLayout.LayoutParams(-1, -2));
        ScrollView sv = new ScrollView(a); sv.setVerticalScrollBarEnabled(false); sv.addView(content, new FrameLayout.LayoutParams(-1, -2));
        box.addView(sv, lp(-1, -2, 10));
        d.setContentView(box);
        Window w = d.getWindow();
        if (w != null) { w.setBackgroundDrawable(new ColorDrawable(0)); w.setLayout(-1, -2); w.setGravity(Gravity.BOTTOM); w.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); }
        return d;
    }

    private void fillList() {
        list.removeAllViews();
        GuidedTest.Run r = GuidedTest.current(h);
        boolean busy = GuidedTest.active(r);
        for (final GuidedTest.Def d : GuidedTests.ALL) {
            LinearLayout row = new LinearLayout(a); row.setOrientation(LinearLayout.HORIZONTAL); row.setBackground(HealthViews.glass(a, 16)); row.setPadding(dp(16), dp(12), dp(12), dp(12)); row.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout mid = new LinearLayout(a); mid.setOrientation(LinearLayout.VERTICAL);
            mid.addView(t(d.title, 15, HealthViews.INK, 400));
            mid.addView(t(String.format(Locale.UK, "About %d min \u00b7 %s", d.minutes, d.needs), 12, 0xFFF2B84B, 400), lp(-2, -2, 3));
            mid.addView(t("Decodes: " + d.decodes, 12, HealthViews.MUT, 400), lp(-2, -2, 3));
            String last = h.load(GuidedTest.CARD + d.id);
            if (last != null && !last.isEmpty()) mid.addView(t("Last result: " + last, 12, HealthViews.TEAL, 400), lp(-2, -2, 4));
            row.addView(mid, new LinearLayout.LayoutParams(0, -2, 1f));
            boolean mine = busy && r.id.equals(d.id);
            TextView go = pill(mine ? "Running" : "Start", busy ? 0x14FFFFFF : 0x262FA8F0, busy ? HealthViews.MUT : HealthViews.INK);
            go.setEnabled(!busy);
            go.setOnClickListener(v -> askStart(d));
            LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(-2, dp(42)); gp.leftMargin = dp(10); row.addView(go, gp);
            list.addView(row, lp(-1, -2, 8));
        }
    }

    private void askStart(final GuidedTest.Def d) {
        new AlertDialog.Builder(a).setTitle(d.title)
                .setMessage(d.setup + "\n\nAbout " + d.minutes + " min. Needs: " + d.needs + "\n\nThe app gives each step on this screen (and by a buzz when it is closed). Keep the strap linked and the day logger on.")
                .setPositiveButton("Start", (x, y) -> {
                    int rc = GuidedTest.start(h, d.id);
                    if (rc != GuidedTest.OK) toast(rc == GuidedTest.R_BUSY ? "Another test is running: stop it first." : rc == GuidedTest.R_COPY_H ? "This copy records the Polar H10 only." : "This test could not start (" + rc + ").");
                    refresh(true);
                })
                .setNegativeButton("Cancel", null).show();
    }

    private void askStop() {
        GuidedTest.Run r = GuidedTest.current(h);
        if (!GuidedTest.active(r)) return;
        boolean closing = r.phase == GuidedTest.CLOSING;
        new AlertDialog.Builder(a).setTitle("Stop the test?")
                .setMessage(closing ? "The steps are done; only the closing pulls and the result are left. Stopping now gives no result card." : "A capture this test started is stopped. The closing pulls still run and score what was recorded.")
                .setPositiveButton("Stop", (x, y) -> { GuidedTest.stop(h, "owner"); refresh(true); })
                .setNegativeButton("Keep going", null).show();
    }

    private void toast(String s) { try { Toast.makeText(a, s, Toast.LENGTH_LONG).show(); } catch (Throwable ignored) { } }

    // ------------------------------------------------------------------ the loop
    private final Runnable loop = new Runnable() {
        @Override public void run() {
            if (!open) return;
            if (a.isFinishing() || a.isDestroyed()) { close(); return; }      // FIX146 (review NIT 6): the Activity went without a dismiss: the loop and the tone stop
            long now = h.nowMs();
            if (now - lastTickMs >= 1000L) { lastTickMs = now; try { GuidedTest.tick(h); } catch (Throwable ignored) { } refresh(false); }
            GuidedTest.Run r = GuidedTest.current(h);
            int spm = GuidedTest.active(r) && r.phase == GuidedTest.RUNNING ? r.metro : 0;
            if (spm > 0) {
                long iv = 60000L / spm;
                if (nextBeatMs == 0 || now - nextBeatMs > iv) nextBeatMs = now;
                if (now >= nextBeatMs) {
                    beat++; nextBeatMs += iv;
                    dotG.setColor(beat % 2 == 0 ? 0xE65CE5A0 : 0x992FA8F0);
                    if (tone != null) try { tone.startTone(ToneGenerator.TONE_PROP_BEEP, 40); } catch (Throwable ignored) { }
                }
                dot.setVisibility(View.VISIBLE);
            } else { nextBeatMs = 0; dot.setVisibility(View.GONE); }
            ui.postDelayed(this, spm > 0 ? 25 : 250);
        }
    };

    private void refresh(boolean force) {
        if (!open && !force) return;
        GuidedTest.Run r = GuidedTest.current(h);
        boolean act = GuidedTest.active(r);
        if (r == null || (r.phase == GuidedTest.DONE && r.card.isEmpty())) { runBox.setVisibility(View.GONE); }
        else {
            runBox.setVisibility(View.VISIBLE);
            String[] l = GuidedTest.live(r, h.nowMs());
            nowT.setText(l[0]); nextT.setText(l[1]); nextT.setVisibility(l[1].isEmpty() ? View.GONE : View.VISIBLE); progT.setText(l[2]);
            nowCardT.setText(r.nowCard == null ? "" : r.nowCard); nowCardT.setVisibility(r.nowCard == null || r.nowCard.isEmpty() ? View.GONE : View.VISIBLE);
            String tl = GuidedTest.tapLabel(r);
            tapB.setText(tl == null ? "" : tl); tapB.setVisibility(tl == null ? View.GONE : View.VISIBLE);
            stopB.setVisibility(act ? View.VISIBLE : View.GONE);
        }
        int ph = r == null ? -1 : r.phase; String id = r == null ? "" : r.id;
        if (force || ph != shownPhase || !id.equals(shownId)) { shownPhase = ph; shownId = id; fillList(); }
    }

    private void close() {
        open = false; ui.removeCallbacks(loop);
        if (tone != null) { try { tone.release(); } catch (Throwable ignored) { } tone = null; }
    }
}
