package com.noop.mgecg;
// FILE VERSION 0.146.0 (18 Dec 2026): (BATTERY) NEW. The ECG research battery's sheet (opened from the Scale lab chooser, copy A only): the seven sessions with their progress,
//   Start / Resume / Stop, the play mode (this phone through a wired / USB-C output, else the WAVs saved to Download/sim for the rig phone) and the items settled / open in the
//   hypothesis bank. The sheet only starts and stops BatteryRunner; every reading is an ordinary reading.
//   FIX146 (review R2): Start / Resume with 'this phone plays' and no wired / USB-C output is refused (BatteryRunner.NO_AUDIO) with a dialog that offers the rig-phone mode.

import android.app.Dialog;
import android.content.SharedPreferences;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;
import java.util.Locale;

final class BatterySheet {
    static final String PREF_PLAY = "bat_play_mode", PLAY_THIS = "this_phone", PLAY_RIG = "rig_phone";

    private final EcgPage p; private final NewLookActivity a; private final SimLabSheet sim;

    BatterySheet(EcgPage page, NewLookActivity act, SimLabSheet s) { p = page; a = act; sim = s; }

    private SharedPreferences ctl() { return a.getSharedPreferences("labrador_ecg_control", android.content.Context.MODE_PRIVATE); }
    private boolean thisPhone() { return PLAY_THIS.equals(ctl().getString(PREF_PLAY, PLAY_THIS)); }

    /** One line for the chooser row. */
    static String statusLine() {
        if (!BatteryRunner.allowed()) return "";
        if (BatteryRunner.host == null) return "Needs the battery link of the app (not in this build yet).";
        BatteryRunner r = BatteryRunner.get(); HypothesisBank b = r.loadBank();
        int open = r.openSession();
        return (r.busy() ? r.status() : open > 0 ? "Session " + open + " unfinished: Resume in the sheet." : "No session running.") + "  " + b.settledCount() + " of " + b.items.size() + " items settled.";
    }

    void open() {
        if (BuildConfig.COPY_H || !BatteryRunner.allowed()) return;
        final BatteryRunner r = BatteryRunner.get();
        LinearLayout box = new LinearLayout(a); box.setOrientation(LinearLayout.VERTICAL);
        final Dialog[] d = new Dialog[1];
        TextView in = p.t("Known heartbeats (designs with every beat time known) are played into the strap through the rig wiring, or read from your own body, one ordinary reading each. After each reading the app waits for the strap's 118 / 119, scores the reading against the design and drops every candidate rule the strap contradicts. A rule counts as settled only when one candidate is left and two readings agree with it. Nothing is written to the strap.", 12, HealthViews.MUT, 400);
        in.setLineSpacing(0, 1.2f); box.addView(in, new LinearLayout.LayoutParams(-1, -2));
        TextView st = p.t(BatteryRunner.host == null ? "This build has no battery link yet (the app side comes with the next part of 0.146.0): the sessions are listed, Start stays off." : r.status(), 12, 0xFFF2B84B, 600);
        st.setLineSpacing(0, 1.2f); box.addView(st, p.lp(-1, -2, 10));
        if (r.busy() || r.state == BatteryRunner.PAUSED) {
            row(box, r.state == BatteryRunner.PAUSED ? "Paused" : "Running", r.busy() ? "Stop ends the session after this reading's scoring; Resume carries on with the unfinished step." : "Resume carries on with the unfinished step; End closes the session.", r.busy() ? "Stop" : "End",
                () -> { if (r.busy()) r.stop("stopped in the sheet"); else r.end("ended in the sheet"); d[0].dismiss(); a.toast(r.status()); });
        }
        // play mode
        boolean tp = thisPhone(), wired = sim.wiredOut();
        TextView ph = p.t("PLAY MODE", 11, 0xFF6EC3FF, 600); ph.setLetterSpacing(0.12f); box.addView(ph, p.lp(-1, -2, 16));
        String pm = tp ? "This phone plays each design itself through its wired or USB-C audio output (exact play stamps, sessions 2 and the placed bisections need it)." + (wired ? "" : " No wired or USB output is listed right now: Start and Resume are refused until it is connected (or switch to the rig phone).")
                       : "The rig phone plays: save a session's sounds once (Download/sim), copy them to the rig phone, and press PLAY on it when the cue names the file (within 4 s of the start). Session 2 and the placed bisections are skipped.";
        row(box, tp ? "This phone plays" : "Rig phone plays saved files", pm, "Switch", () -> { ctl().edit().putString(PREF_PLAY, tp ? PLAY_RIG : PLAY_THIS).apply(); d[0].dismiss(); open(); });
        // sessions
        TextView sh = p.t("SESSIONS", 11, 0xFF6EC3FF, 600); sh.setLetterSpacing(0.12f); box.addView(sh, p.lp(-1, -2, 16));
        int open = r.openSession();
        for (final EcgBattery.Session s : EcgBattery.sessions()) {
            int[] pr = r.progress(s.number);
            String line = String.format(Locale.UK, "%d of %d done  \u00b7  about %.0f min%s  \u00b7  closes: %s", pr[0], pr[1], EcgBattery.minutes(s), s.backToBack ? "" : " of readings, one per tap", s.closes);
            final boolean resume = open == s.number;
            row(box, s.number + "   " + s.title, s.setup + "\n" + line, resume ? "Resume" : "Start", () -> {
                if (BatteryRunner.host == null) { a.toast("No battery link in this build yet."); return; }
                String why = resume ? r.resume() : r.start(s.number, thisPhone());
                if (BatteryRunner.NO_AUDIO.equals(why)) { noAudio(d[0], s.number, resume); return; }      // FIX146 (R2)
                if (why != null) { a.toast(why); return; }
                d[0].dismiss(); a.toast("Battery session " + s.number + (resume ? " resumed." : " started."));
            });
            if (!thisPhone() && !BatteryRunner.wavSteps(s).isEmpty()) {
                TextView sv = p.chip("Save session " + s.number + "'s sounds for the rig phone (" + BatteryRunner.wavSteps(s).size() + " WAV files)"); sv.setOnClickListener(v -> sim.saveBatteryWavs(s.number, null));
                box.addView(sv, p.lp(-1, -2, 4));
            }
        }
        // the bank
        TextView bh = p.t("ITEMS (HYPOTHESIS BANK)", 11, 0xFF6EC3FF, 600); bh.setLetterSpacing(0.12f); box.addView(bh, p.lp(-1, -2, 16));
        HypothesisBank b = r.loadBank();
        for (HypothesisBank.Item it : b.items.values()) {
            TextView t = p.t((it.settled() ? "\u25cf " : it.refuted() ? "\u2715 " : "\u25cb ") + it.title + ": " + it.state(), 12, it.settled() ? HealthViews.INK : HealthViews.MUT, 400);
            t.setLineSpacing(0, 1.15f); box.addView(t, p.lp(-1, -2, 4));
        }
        TextView note = p.t("Labels: every candidate set is INFERRED from the held data (ECGV, 18 Dec); a rule is OBSERVED only once settled here. Files: battery_run.csv, battery_bank.csv and battery_truth_ / battery_frames_ / battery_score_<session>.csv in the app folder; the notes bat_* go with each reading's Full pull.", 11, HealthViews.MUT, 400);
        note.setLineSpacing(0, 1.2f); box.addView(note, p.lp(-1, -2, 12));
        d[0] = p.sheet("ECG research battery", box); d[0].show();
    }

    /** FIX146 (R2): no wired / USB-C output for 'this phone plays': say so and offer the rig phone (its WAVs in Download/sim), never a silent run. */
    private void noAudio(final Dialog sheet, final int session, final boolean resume) {
        new android.app.AlertDialog.Builder(a).setTitle("No wired or USB-C audio output")
            .setMessage(BatteryRunner.NO_AUDIO + (resume ? "" : "\n\nRig phone: save this session's sounds, copy them to the rig phone, and press PLAY there when the cue names the file."))
            .setPositiveButton(resume ? "Resume with the rig phone" : "Switch to the rig phone", (x, y) -> {
                ctl().edit().putString(PREF_PLAY, PLAY_RIG).apply();
                if (resume) { String w = BatteryRunner.get().resume(true); a.toast(w == null ? "Battery session " + session + " resumed (rig phone plays)." : w); if (w == null && sheet != null) sheet.dismiss(); }
                else { if (sheet != null) sheet.dismiss(); open(); }
            })
            .setNegativeButton("Cancel", null).show();
    }

    private void row(LinearLayout box, String title, String plain, String button, final Runnable go) {
        LinearLayout r = p.hrow(); r.setBackground(HealthViews.glass(a, 16)); r.setPadding(p.dp(16), p.dp(12), p.dp(12), p.dp(12));
        LinearLayout mid = new LinearLayout(a); mid.setOrientation(LinearLayout.VERTICAL);
        mid.addView(p.t(title, 15, HealthViews.INK, 400)); TextView pl = p.t(plain, 12, HealthViews.MUT, 400); pl.setLineSpacing(0, 1.2f); mid.addView(pl, p.lp(-2, -2, 3));
        r.addView(mid, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView b = p.pill(button, HealthViews.BLUE, 0xFF05131E); b.setPadding(p.dp(18), 0, p.dp(18), 0); b.setOnClickListener(v -> go.run());
        LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(-2, p.dp(42)); gp.leftMargin = p.dp(10); r.addView(b, gp);
        box.addView(r, p.lp(-1, -2, 8));
    }

    /** The open items in one line each (for a toast or a note). */
    static String openItems(HypothesisBank b) { StringBuilder sb = new StringBuilder(); List<String> o = b.open(); for (String s : o) sb.append(s).append(' '); return sb.toString().trim(); }
}
