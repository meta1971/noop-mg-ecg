package com.noop.mgecg;

// FILE VERSION 0.127.0 (9 Dec 2026, review fixes L2): the live lead-in lock gets the samples' display times and Live500.delaySeconds() (read only) so it works on the
//   strap's clock (HoldRun.LiveOnset); hold_start / lad_start are written at the run's first tick (a killed run never makes H2 or L2 score the reading before it);
//   both meter forms save every field as it is typed (a recreated screen keeps them) and the held-level form warns about a sign or volts slip before Analyse
//   (HoldRun.formWarnings); the held-level score uses this copy's strap pole band (HoldRun.pole from the notes); the ladder form keeps its numbers when closed and
//   reopens under 'L2   R2 ladder meter numbers', checks each section within 10 % of 47 / 56 / 220 ohm after the OFFSET and the jumper 0-5 ohm (LadderFit.checkInputs);
//   the WAV saved-message names the file MediaStore really wrote (e.g. LabQ_HOLD (1).wav).
// FILE VERSION 0.127.0 (9 Dec 2026): NEW. The Scale lab's WEEKEND RUNS block (rows at the top of the chooser): H0 save LabQ_HOLD.wav, H1 the held-level run (the old phone
//   plays, the DC meter across T-S; a big countdown per read, the 14 meter numbers asked for BEFORE the analysis and kept even when the form is closed), H2 the meter
//   numbers again (the last run scored anew from its raw file), L the R2 ladder (cell rig, jumpers out at 2:12 and 4:12; its own run code SZ and ladder_* notes, never a
//   cell step), X the off-skin gate (record only), and the strap corners card. The analyses are pure Java (HoldRun, LadderFit, OffSkinGate, StrapCorners); this class is
//   the dialogs, the cue and the threads, in the pattern of LabOneSheet. Read-only toward the strap: the only strap commands are those of an ordinary reading.

import android.app.AlertDialog;
import android.app.Dialog;
import android.content.ContentValues;
import android.content.SharedPreferences;
import android.net.Uri;
import android.provider.MediaStore;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;
import java.io.OutputStream;
import java.util.List;
import java.util.Locale;
import java.util.Map;

final class ScaleRunsSheet {
    static final String WIRING_HOLD = "Wiring: strap snug on the LEFT wrist. Cable tip T clipped on the clasp contact (bare metal), cable sleeve S on the foil on the LEFT index fingertip. Cable plugged into the OLD phone. DT832 on V DC 200m, its probes on T and S (clip leads), left there for the whole run.";
    static final String M_KEY = "hold_m", LAD_STORE = "labq_LADDER", OFF_STORE = "labq_OFFSKIN";

    private final EcgPage p; private final NewLookActivity a; private final SimLabSheet sim;
    private HoldRun.LiveOnset live; private int lastFeed = -1; private boolean startKept;
    ScaleRunsSheet(EcgPage page, NewLookActivity act, SimLabSheet s) { p = page; a = act; sim = s; }

    static boolean is(char m) { return m == HoldRun.MODE || m == LadderFit.MODE || m == OffSkinGate.MODE; }
    private SharedPreferences ctl() { return a.getSharedPreferences("labrador_ecg_control", android.content.Context.MODE_PRIVATE); }
    private static double parse(String s) { try { return Double.parseDouble(s.trim().replace(',', '.')); } catch (Throwable e) { return Double.NaN; } }
    private static String mmss(long ms) { return (ms / 60000) + ":" + String.format(Locale.UK, "%02d", (int) (ms / 1000 % 60)); }
    private String stamp(long ts) { return ts > 0 ? new java.text.SimpleDateFormat("d MMM HH:mm", Locale.UK).format(new java.util.Date(ts)) : ""; }

    // ------------------------------------------------------------------ rows in the chooser
    void rows(LinearLayout box, final Dialog[] d) {
        TextView h = p.t("WEEKEND RUNS: GAIN 120 OR 160, STRAP CORNER, LADDER", 11, 0xFFF2B84B, 600); h.setLetterSpacing(0.12f); box.addView(h, p.lp(-1, -2, 14));
        TextView i = p.t("The held-level run (old phone plays, DC meter across T-S) tells gain 120 from gain 160 on each strap. The cell step ('B   Cell steps' below) pins K to about 1 % and the strap's pole; R2 of about 440 ohm there is the rail rung. The ladder adds two more steps in one reading. Nothing is applied to the app.", 12, HealthViews.MUT, 400);
        i.setLineSpacing(0, 1.2f); box.addView(i, p.lp(-1, -2, 4));
        row(box, "H0   Save the held-level sound", "Once: " + HoldRun.FILE + " (" + mmss((long) (HoldRun.seconds() * 1000)) + ", about 14 MB) goes to Download/sim. Copy it to the old phone.", step("HOLDWAV"), "Save", () -> { d[0].dismiss(); exportHold(); });
        row(box, "H1   Held-level run (meter on T-S)  ·  " + mmss(HoldRun.planMs()), "Old phone plays " + HoldRun.FILE + " at the countdown; the meter is read at 12 cues (big READ n countdown), Z0 before Start and Z1 at the end. The 14 numbers are typed BEFORE the analysis. Result: GAIN 120, GAIN 160 or NO VERDICT, and the step and creep tests.", holdLast(), "Start", () -> { d[0].dismiss(); startHold(); });
        row(box, "H2   Held-level meter numbers", "The 14 numbers of the last held-level run. Change them and that run is scored again from its raw file.", holdMeterText(), "Type", () -> { d[0].dismiss(); meterForm(false); });
        row(box, "L   R2 ladder (47 + 56 + 220 ohm)  ·  " + mmss(LadderFit.PLAN_MS), "Cell rig as for the cell steps, R2 = the chain with jumper J1 across 56 + 220 and J2 across 220. Switch ON 1:00, 3:00, 5:00, OFF 2:00, 4:00, 6:00; PULL J1 at 2:12 and J2 at 4:12 (the cue says when). Rungs 47, 103, 323 ohm: K per rung, the ladder ratios and the +3 % step: HELD, TRANSIENT or NO STEP.", lastLine(LAD_STORE), "Start", () -> { d[0].dismiss(); startLadder(); });
        row(box, "L2   R2 ladder meter numbers", "The meter numbers of the last ladder run (CELL, R1, the three sections, OFFSET, jumper). Kept when the form is closed; type or fix them here and that run is analysed from its raw file.", ladMeterText(), "Type", () -> { d[0].dismiss(); long ls = ctl().getLong("lad_start", 0L); if (ls <= 0) a.toast("No ladder run is stored yet."); else ladderForm(ls, p.dir()); });
        row(box, "X   Off-skin gate (optional, 3 min)", "Strap OFF the wrist, a 1 Mohm resistor from the clasp contact to foil taped on the back pad. Does a reading start, and what do lead on, the rail and fast recovery show? Record only.", lastLine(OFF_STORE), "Start", () -> { d[0].dismiss(); startOff(); });
        row(box, "Strap corners (this copy's strap)", "The strap's own high-pass: start-up time constants (only the unsaturated ones), every cell step and ladder ts in this copy's notes, corner = 1 / (2 pi ts).", "", "Open", () -> { d[0].dismiss(); corners(); });
    }
    private void row(LinearLayout box, String title, String plain, String status, String button, final Runnable go) {
        LinearLayout r = p.hrow(); r.setBackground(HealthViews.glass(a, 16)); r.setPadding(p.dp(16), p.dp(12), p.dp(12), p.dp(12));
        LinearLayout mid = new LinearLayout(a); mid.setOrientation(LinearLayout.VERTICAL);
        mid.addView(p.t(title, 15, HealthViews.INK, 400)); p.needLine(mid, RunNeeds.lab(title)); TextView pl = p.t(plain, 12, HealthViews.MUT, 400); pl.setLineSpacing(0, 1.2f); mid.addView(pl, p.lp(-2, -2, 3));
        if (status != null && !status.isEmpty()) { TextView st = p.t(status, 12, 0xFF6EC3FF, 400); st.setLineSpacing(0, 1.2f); mid.addView(st, p.lp(-2, -2, 4)); }
        r.addView(mid, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView b = p.pill(button, HealthViews.BLUE, 0xFF05131E); b.setPadding(p.dp(18), 0, p.dp(18), 0); b.setOnClickListener(v -> go.run());
        LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(-2, p.dp(42)); gp.leftMargin = p.dp(10); r.addView(b, gp);
        box.addView(r, p.lp(-1, -2, 8));
    }
    private String step(String key) { String v = ctl().getString("labs_last_" + key, ""); return v.isEmpty() ? "Not done yet." : "Last: " + v + "  (" + stamp(ctl().getLong("labs_ts_" + key, 0L)) + ")"; }
    private String lastLine(String store) { Map<String, String> m = LabQuick.decodeStore(ctl().getString(store, "")); if (m.isEmpty()) return "Not done yet."; long ts = 0; try { ts = Long.parseLong(m.get("ts")); } catch (Throwable ignored) { } return "Last: " + m.get("line") + "  (" + stamp(ts) + ")"; }
    private String holdLast() { Map<String, String> m = LabQuick.decodeStore(ctl().getString(HoldRun.STORE, "")); if (m.isEmpty()) return "Not done yet."; long ts = 0; try { ts = Long.parseLong(m.get("ts")); } catch (Throwable ignored) { } return "Last: " + m.get("line") + "  (" + stamp(ts) + ")"; }
    private double[] storedMeter() { double[] m = new double[HoldRun.N_METER]; for (int k = 0; k < m.length; k++) { String s = ctl().getString(M_KEY + k, ""); m[k] = s.isEmpty() ? Double.NaN : parse(s); } return m; }
    private String ladMeterText() { int n = 0; for (String k : LAD_KEYS) if (!ctl().getString(k, "").trim().isEmpty()) n++; long ls = ctl().getLong("lad_start", 0L); return ls <= 0 ? "No ladder run yet." : n + " of 7 typed (run of " + stamp(ls * 1000L) + ")."; }
    static final String[] LAD_KEYS = { "sim_cs_cell", "sim_cs_r1", "sim_lad_s1", "sim_lad_s2", "sim_lad_s3", "sim_cs_off", "sim_lad_j" };
    /** Saves the field under key on every change (m4: a recreated screen or a closed form keeps what was typed). */
    private void autosave(final EditText e, final String key, final Runnable after) {
        e.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int c, int af) { }
            @Override public void onTextChanged(CharSequence s, int st, int b, int c) { }
            @Override public void afterTextChanged(Editable s) { try { ctl().edit().putString(key, s.toString().trim()).apply(); if (after != null) after.run(); } catch (Throwable ignored) { } }
        });
    }
    private String holdMeterText() { int n = 0; for (double v : storedMeter()) if (!Double.isNaN(v)) n++; return n == 0 ? "None typed." : n + " of 14 typed (" + stamp(ctl().getLong("hold_m_ts", 0L)) + ")."; }
    private void store(String key, Map<String, String> notes, String line) {
        StringBuilder sb = new StringBuilder("ts=" + System.currentTimeMillis() + ";line=" + line.replace(';', ',').replace('=', ' '));
        for (Map.Entry<String, String> e : notes.entrySet()) sb.append(';').append(e.getKey()).append('=').append(e.getValue().replace(';', ' ').replace('=', ' '));
        ctl().edit().putString(key, sb.toString()).apply();
    }
    private EditText num(LinearLayout box, String label, String def) {
        LinearLayout r = p.hrow(); TextView l = p.t(label, 13, HealthViews.INK, 400); r.addView(l, new LinearLayout.LayoutParams(0, -2, 1f));
        EditText e = new EditText(a); e.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL | InputType.TYPE_NUMBER_FLAG_SIGNED); e.setText(def); e.setTextColor(HealthViews.INK); e.setMinWidth(p.dp(100));
        r.addView(e); box.addView(r, p.lp(-1, -2, 6)); return e;
    }

    // ------------------------------------------------------------------ during the reading (once a second)
    boolean tick(char mode, long elMs, long planMs, long readingStartMs) {
        int s = (int) (elMs / 1000);
        if (!startKept && readingStartMs > 0) { startKept = true; ctl().edit().putLong(mode == HoldRun.MODE ? "hold_start" : mode == LadderFit.MODE ? "lad_start" : "off_start", readingStartMs / 1000L).apply(); }      // m4: at the run's start, not only at its end
        if (mode == HoldRun.MODE) {
            double el = elMs / 1000.0;
            if (live != null && s != lastFeed) { lastFeed = s; try { float[] v = new float[1000]; double[] tt = new double[1000]; long now = System.currentTimeMillis(); int n = Live500.snapshot(now, 1500, v, tt); live.feed(el, v, tt, n, now, Live500.delaySeconds()); } catch (Throwable ignored) { } }      // M3: samples back on the strap's clock
            String[] c = HoldRun.cue(el, live == null ? Double.NaN : live.zero(), live != null && live.locked()); p.simCueBig(c[0], c[1]);
        } else if (mode == LadderFit.MODE) p.simCue(LadderFit.cue(s));
        else p.simCue(OffSkinGate.cue(s));
        return elMs >= planMs;
    }

    void finished(char m, final long startSec, final File dir) {
        if (m == HoldRun.MODE) { ctl().edit().putLong("hold_start", startSec).apply(); meterForm(true); }
        else if (m == LadderFit.MODE) { ctl().edit().putLong("lad_start", startSec).apply(); ladderForm(startSec, dir); }
        else analyseOff(startSec, dir);
    }

    // ------------------------------------------------------------------ the held-level run
    void exportHold() {
        a.toast("Saving " + HoldRun.FILE + " (a few seconds)...");
        new Thread(new Runnable() { @Override public void run() {
            String msg;
            try {
                long n = HoldRun.samples();
                ContentValues cv = new ContentValues(); cv.put(MediaStore.MediaColumns.DISPLAY_NAME, HoldRun.FILE); cv.put(MediaStore.MediaColumns.MIME_TYPE, "audio/wav"); cv.put(MediaStore.MediaColumns.RELATIVE_PATH, "Download/sim/"); cv.put(MediaStore.MediaColumns.IS_PENDING, 1);
                Uri u = a.getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
                try (OutputStream o = a.getContentResolver().openOutputStream(u)) {
                    o.write(LabParts.wavHeader(n)); java.util.Random rng = new java.util.Random(7); int chunk = HoldRun.SR / 2; byte[] buf = new byte[2 * chunk];
                    for (long i = 0; i < n; i += chunk) { int k = (int) Math.min(chunk, n - i); HoldRun.pcm(buf, k, i, rng); o.write(buf, 0, 2 * k); }
                }
                ContentValues done = new ContentValues(); done.put(MediaStore.MediaColumns.IS_PENDING, 0); a.getContentResolver().update(u, done, null, null);
                String name = HoldRun.FILE;      // m6: MediaStore renames a second copy (LabQ_HOLD (1).wav): name the file it really wrote
                try (android.database.Cursor q = a.getContentResolver().query(u, new String[] { MediaStore.MediaColumns.DISPLAY_NAME }, null, null, null)) { if (q != null && q.moveToFirst() && q.getString(0) != null) name = q.getString(0); } catch (Throwable ignored) { }
                ctl().edit().putString("labs_last_HOLDWAV", name + " in Download/sim").putLong("labs_ts_HOLDWAV", System.currentTimeMillis()).apply();
                msg = "Saved " + name + " in Download/sim." + (name.equals(HoldRun.FILE) ? "" : " (An older " + HoldRun.FILE + " is there too: both hold the same sound.)") + " Copy " + name + " to the old phone.";
            } catch (Throwable e) { msg = "The sound could not be saved: " + e.getClass().getSimpleName(); }
            final String fm = msg; a.runOnUiThread(() -> a.toast(fm));
        } }, "sim-hold-wav").start();
    }

    void startHold() {
        if (p.isRunning()) { a.toast("A reading is running."); return; }
        AlertDialog.Builder b = new AlertDialog.Builder(a).setTitle("H1   Held-level run");
        LinearLayout box = new LinearLayout(b.getContext()); box.setOrientation(LinearLayout.VERTICAL); int pad = p.dp(22); box.setPadding(pad, p.dp(8), pad, 0);
        TextView msg = new TextView(b.getContext()); msg.setTextSize(14);
        msg.setText(WIRING_HOLD + "\n\n1. Old phone: effects off, media volume MAXIMUM, " + HoldRun.FILE + " ready at 0:00, paused. Paper and pen ready.\n2. Read the meter NOW, old phone silent: that is Z0 (type it below).\n3. Tap Start. The cue counts down: press PLAY on the old phone when it says PLAY, then hands off.\n4. At each READ n NOW write down the meter's number with its sign (12 reads; two 3 s apart in each +-15 mV hold), and Z1 at the end.\n5. Keep still until the reading stops by itself (" + mmss(HoldRun.planMs()) + "). The 14 numbers are asked for before anything is analysed.\n\nOnly the OLD phone (its output blocks DC). If the meter ever shows more than 30 mV, stop the old phone.");
        box.addView(msg);
        LinearLayout zr = new LinearLayout(b.getContext()); zr.setOrientation(LinearLayout.HORIZONTAL); TextView zl = new TextView(b.getContext()); zl.setText("Z0 (mV, old phone silent)"); zl.setTextSize(14); zr.addView(zl, new LinearLayout.LayoutParams(0, -2, 1f));
        final EditText z0 = new EditText(b.getContext()); z0.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL | InputType.TYPE_NUMBER_FLAG_SIGNED); z0.setMinWidth(p.dp(90)); zr.addView(z0); box.addView(zr);
        final CheckBox cb = new CheckBox(b.getContext()); cb.setText("Old phone media volume is at MAXIMUM"); cb.setTextSize(15); box.addView(cb);
        b.setView(box).setPositiveButton("Start", (x, y) -> {
            if (!cb.isChecked()) return;
            SharedPreferences.Editor e = ctl().edit(); for (int k = 0; k < HoldRun.N_METER; k++) e.putString(M_KEY + k, ""); e.putString(M_KEY + 0, z0.getText().toString().trim()).putLong("hold_start", 0L).apply();      // a new run: the old numbers and the old run's start are cleared, Z0 kept at once
            live = new HoldRun.LiveOnset(); lastFeed = -1; startKept = false; sim.startScale(HoldRun.MODE, HoldRun.planMs());
        }).setNegativeButton("Cancel", null);
        final AlertDialog dlg = b.create(); dlg.show();
        try { dlg.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(false); cb.setOnCheckedChangeListener((v, on) -> { try { dlg.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(on); } catch (Throwable ignored) { } }); } catch (Throwable ignored) { }
    }

    /** The 14 numbers. afterRun: Z0 as typed before Start, the rest empty, then the analysis; else the stored numbers and the last run scored again. Every field is saved
     *  as it is typed (m4); slips (a sign, volts instead of mV, a number far from its level) are shown above the button and Analyse asks once more before it goes on (M1). */
    void meterForm(final boolean afterRun) {
        LinearLayout box = new LinearLayout(a); box.setOrientation(LinearLayout.VERTICAL);
        box.addView(p.t("DC 200 mV range, in mV, with the sign (a reading below zero with a minus). Leave a field empty if you missed it. Each number is kept as you type it.", 12, HealthViews.MUT, 400));
        final double[] old = storedMeter(); final EditText[] f = new EditText[HoldRun.N_METER];
        for (int k = 0; k < HoldRun.N_METER; k++) f[k] = num(box, HoldRun.meterLabel(k), Double.isNaN(old[k]) ? "" : ctl().getString(M_KEY + k, ""));
        final TextView warn = p.t("", 12, 0xFFFF6B6B, 400); warn.setLineSpacing(0, 1.2f); box.addView(warn, p.lp(-1, -2, 10));
        final Dialog[] d = new Dialog[1]; final boolean[] went = { false }, asked = { false };
        final TextView go = p.pill(afterRun ? "Analyse" : "Save and score again", HealthViews.BLUE, 0xFF05131E); go.setPadding(p.dp(18), p.dp(12), p.dp(18), p.dp(12));
        final Runnable check = () -> { List<String> w = warnings(f); warn.setText(w.isEmpty() ? "" : "Check before you analyse:\n" + android.text.TextUtils.join("\n", w)); asked[0] = false; go.setText(afterRun ? "Analyse" : "Save and score again"); };
        for (int k = 0; k < HoldRun.N_METER; k++) autosave(f[k], M_KEY + k, () -> { ctl().edit().putLong("hold_m_ts", System.currentTimeMillis()).apply(); check.run(); });
        check.run();
        go.setOnClickListener(v -> {
            for (EditText e : f) { String s = e.getText().toString().trim(); if (!s.isEmpty() && (Double.isNaN(parse(s)) || Math.abs(parse(s)) > 200)) { a.toast("\"" + s + "\" is not a reading of the 200 mV range."); return; } }
            if (!warnings(f).isEmpty() && !asked[0]) { asked[0] = true; go.setText("Analyse as typed"); a.toast("Check the numbers listed in red. Tap \"Analyse as typed\" to go on: a slip gives NO VERDICT and is named."); return; }
            went[0] = true; keep(f); d[0].dismiss(); analyseHold();
        });
        box.addView(go, p.lp(-1, -2, 14));
        d[0] = p.sheet(afterRun ? "Held-level run: the meter numbers" : "Held-level meter numbers", box);
        d[0].setOnDismissListener(x -> { if (!went[0]) { went[0] = true; keep(f); if (afterRun) { a.toast("Numbers kept. Analysing now; change them later under H2."); analyseHold(); } } });
        d[0].show();
    }
    private double[] values(EditText[] f) { double[] m = new double[f.length]; for (int k = 0; k < f.length; k++) { double v = parse(f[k].getText().toString()); m[k] = Math.abs(v) <= 200 ? v : Double.NaN; } return m; }
    private List<String> warnings(EditText[] f) { double[] m = values(f); List<String> w = HoldRun.formWarnings(m); w.addAll(HoldRun.zeroWarnings(m)); return w; }
    private void keep(EditText[] f) {
        SharedPreferences.Editor e = ctl().edit(); StringBuilder raw = new StringBuilder();
        for (int k = 0; k < f.length; k++) { String s = f[k].getText().toString().trim().replace(',', '.'); if (!s.isEmpty() && (Double.isNaN(parse(s)) || Math.abs(parse(s)) > 200)) s = ""; e.putString(M_KEY + k, s); raw.append(k > 0 ? " " : "").append(s.isEmpty() ? "-" : s); }
        e.putLong("hold_m_ts", System.currentTimeMillis()).apply();
        long ss = ctl().getLong("hold_start", 0L); if (ss > 0) ReadingNotes.put(p.dir(), ss, "hold_meter_typed", raw.toString());      // in the reading's notes before any analysis
    }

    private void analyseHold() {
        final long startSec = ctl().getLong("hold_start", 0L); final File dir = p.dir(); final double[] meter = storedMeter();
        if (startSec <= 0) { a.toast("Saved. No held-level run is stored yet."); return; }
        a.toast("Analysing the held-level run (a few seconds)...");
        new Thread(new Runnable() { @Override public void run() {
            HoldRun.Out O = null; String err = null;
            try {
                File bin = null; for (int i = 0; i < 10 && bin == null; i++) { bin = ProReportMaker.findBin(dir, startSec); if (bin == null) Thread.sleep(500); }
                if (bin == null) err = "No live raw file was found for this run (the live raw stream is forced on for Lab S runs; if it still failed, the strap link dropped: repeat the run). The meter numbers are kept.";
                else {
                    List<byte[]> fr = SpectrumBlock.r16(java.nio.file.Files.readAllBytes(bin.toPath()));
                    final java.text.SimpleDateFormat df = new java.text.SimpleDateFormat("d MMM HH:mm", Locale.UK);
                    HoldRun.Pole pole = HoldRun.pole(LabShare.Hub.me(), ReadingNotes.all(dir), t -> df.format(new java.util.Date(t * 1000L)));      // M2: this copy's strap pole band (B / C: their cell step once there is one)
                    O = HoldRun.analyse(HoldRun.fromRec(LabQuick.decode(fr)), meter, Double.NaN, pole);
                    for (Map.Entry<String, String> e : O.notes.entrySet()) ReadingNotes.put(dir, startSec, e.getKey(), e.getValue());
                    store(HoldRun.STORE, O.notes, HoldRun.shortLine(O.notes));
                }
            } catch (Throwable e) { err = "Analysis failed: " + e.getClass().getSimpleName() + ". The meter numbers are kept."; }
            final HoldRun.Out fo = O; final String fe = err;
            a.runOnUiThread(() -> { try { StringBuilder s = new StringBuilder(); if (fe != null) s.append(fe); else for (String l : fo.card) s.append(l).append("\n\n");
                new AlertDialog.Builder(a).setTitle("Held-level run").setMessage(s.toString().trim() + (fe == null ? "\n\nThe numbers are in this reading's notes (hold_*); the Full pull carries them." : "")).setPositiveButton("OK", null).show(); } catch (Throwable ignored) { } });
        } }, "sim-hold-analyse").start();
    }

    // ------------------------------------------------------------------ the R2 ladder
    void startLadder() {
        if (p.isRunning()) { a.toast("A reading is running."); return; }
        new AlertDialog.Builder(a).setTitle("L   R2 ladder")
            .setMessage("The cell rig of 'B   Cell steps' (strap on the LEFT wrist, T clip on the clasp, tape under the clasp, foil on the LEFT fingertip with tap water, R1 hands-off), with R2 = the chain 47 + 56 + 220 ohm: jumper J1 across 56 + 220, jumper J2 across 220.\n\nBefore Start, with the cell OUT of the circuit and the jumpers OUT: CELL (2000m range), R1 (200k range), section 1 (47) and section 2 (56) on the 200 range, section 3 (220) on the 2000 range, the probe OFFSET (200 range, probes touching) and one jumper on its own (200 range). Then put both jumpers IN. No meter readings during the run.\n\nSwitch ON at 1:00, 3:00, 5:00 and OFF at 2:00, 4:00, 6:00. PULL J1 at 2:12 and J2 at 4:12 (switch OFF then, the cue says when). The reading stops by itself at " + mmss(LadderFit.PLAN_MS) + ". It is stored as a ladder (SZ), never as a cell step.")
            .setPositiveButton("Start", (x, y) -> { ctl().edit().putLong("lad_start", 0L).apply(); startKept = false; sim.startScale(LadderFit.MODE, LadderFit.PLAN_MS); }).setNegativeButton("Cancel", null).show();
    }
    /** The ladder's meter numbers (m4: saved as typed, kept when closed, reopened under 'L2   R2 ladder meter numbers'); Analyse only when LadderFit.checkInputs passes (M4). */
    void ladderForm(final long startSec, final File dir) {
        LinearLayout box = new LinearLayout(a); box.setOrientation(LinearLayout.VERTICAL);
        box.addView(p.t("Type every number exactly as the meter shows it (the app takes the OFFSET off each section and off the jumper). CELL on the 2000m range (mV). R1 on the 200k range: ohm, or the kohm it shows (100.3 is read as 100,300 ohm). Sections metered with the jumpers OUT: 1 (47) and 2 (56) on the 200 range, 3 (220) on the 2000 range. OFFSET = the 200 range with the probes touching. Jumper: one jumper on its own on the 200 range; leave it empty if not measured.", 12, HealthViews.MUT, 400));
        final SharedPreferences sp = ctl();
        final EditText cell = num(box, "CELL (mV)", sp.getString("sim_cs_cell", "")), r1 = num(box, "R1 (ohm or kohm)", sp.getString("sim_cs_r1", "")),
            s1 = num(box, "Section 1, 47 ohm (200 range)", sp.getString("sim_lad_s1", "")), s2 = num(box, "Section 2, 56 ohm (200 range)", sp.getString("sim_lad_s2", "")), s3 = num(box, "Section 3, 220 ohm (2000 range)", sp.getString("sim_lad_s3", "")),
            off = num(box, "OFFSET (ohm, probes touching)", sp.getString("sim_cs_off", "")), jp = num(box, "Jumper (ohm, as shown; empty = not measured)", sp.getString("sim_lad_j", ""));
        EditText[] all = { cell, r1, s1, s2, s3, off, jp }; for (int k = 0; k < all.length; k++) autosave(all[k], LAD_KEYS[k], null);
        final Dialog[] d = new Dialog[1]; final boolean[] went = { false };
        TextView go = p.pill("Analyse", HealthViews.BLUE, 0xFF05131E); go.setPadding(p.dp(18), p.dp(12), p.dp(18), p.dp(12));
        go.setOnClickListener(v -> {
            final double c = parse(cell.getText().toString()), R1 = CellStepFit.r1Ohm(parse(r1.getText().toString())), o = parse(off.getText().toString()), j = jp.getText().toString().trim().isEmpty() ? 0 : parse(jp.getText().toString());
            final double[] sec = { parse(s1.getText().toString()), parse(s2.getText().toString()), parse(s3.getText().toString()) };
            String bad = LadderFit.checkInputs(c, R1, sec, o, j); if (bad != null) { a.toast(bad); return; }
            went[0] = true; d[0].dismiss(); analyseLadder(startSec, dir, c, R1, sec, o, j);
        });
        box.addView(go, p.lp(-1, -2, 14));
        d[0] = p.sheet("R2 ladder: meter numbers", box);
        d[0].setOnDismissListener(x -> { if (!went[0]) a.toast("Numbers kept. Analyse later under 'L2   R2 ladder meter numbers' > Type."); });
        d[0].show();
    }
    private void analyseLadder(final long startSec, final File dir, final double cell, final double r1, final double[] sec, final double off, final double jumper) {
        a.toast("Analysing the ladder (about 10 s)...");
        new Thread(new Runnable() { @Override public void run() {
            List<String> card = null; String err = null;
            try {
                File bin = null; for (int i = 0; i < 10 && bin == null; i++) { bin = ProReportMaker.findBin(dir, startSec); if (bin == null) Thread.sleep(500); }
                if (bin == null) err = "No live raw file was found for this run.";
                else {
                    CellStepFit.Pull P = SimLadder.cellPull(SpectrumBlock.r16(java.nio.file.Files.readAllBytes(bin.toPath())));
                    if (P == null) err = "Under 1 s of 500 Hz ECG in this run: nothing to score.";
                    else {
                        double[] r2 = LadderFit.rungsR2(sec, off, jumper), V = LadderFit.rungsV(cell, r1, r2);
                        LadderFit.Res r = LadderFit.analyse(P.y, V, LadderFit.L3); card = LadderFit.card(r, r2, cell, r1);
                        Map<String, String> n = LadderFit.notes(r, r2, cell, r1, sec, off, jumper); for (Map.Entry<String, String> e : n.entrySet()) ReadingNotes.put(dir, startSec, e.getKey(), e.getValue());
                        store(LAD_STORE, new java.util.LinkedHashMap<String, String>(), "K_lin " + LadderFit.f(r.Klin, 5) + ", step " + r.verdictWord);
                    }
                }
            } catch (Throwable e) { err = "Analysis failed: " + e.getClass().getSimpleName(); }
            final List<String> fc = card; final String fe = err;
            a.runOnUiThread(() -> { try { StringBuilder s = new StringBuilder(); if (fe != null) s.append(fe); else for (String l : fc) s.append(l).append("\n\n");
                new AlertDialog.Builder(a).setTitle("R2 ladder").setMessage(s.toString().trim() + (fe == null ? "\n\nThe numbers are in this reading's notes (ladder_*); the Full pull carries them." : "")).setPositiveButton("OK", null).show(); } catch (Throwable ignored) { } });
        } }, "sim-ladder-analyse").start();
    }

    // ------------------------------------------------------------------ the off-skin gate
    void startOff() {
        if (p.isRunning()) { a.toast("A reading is running."); return; }
        new AlertDialog.Builder(a).setTitle("X   Off-skin gate")
            .setMessage("1. Strap OFF the wrist, on a dry towel, pod up.\n2. Foil taped flat on the back pad (the electrode under the pod).\n3. A 1 Mohm resistor from the clasp contact (clip) to that foil. Nothing else touches the strap; hands off.\n4. Tap Start. 3 minutes. The card says whether a reading started, the share of lead on, the rail and fast recovery. Record only: if the strap refuses to start, that is the result.")
            .setPositiveButton("Start", (x, y) -> { startKept = false; sim.startScale(OffSkinGate.MODE, OffSkinGate.PLAN_MS); }).setNegativeButton("Cancel", null).show();
    }
    private void analyseOff(final long startSec, final File dir) {
        new Thread(new Runnable() { @Override public void run() {
            OffSkinGate.Out o = null; String err = null;
            try {
                File bin = null; for (int i = 0; i < 10 && bin == null; i++) { bin = ProReportMaker.findBin(dir, startSec); if (bin == null) Thread.sleep(500); }
                o = OffSkinGate.analyse(bin == null ? null : LabQuick.decode(SpectrumBlock.r16(java.nio.file.Files.readAllBytes(bin.toPath()))));
                for (Map.Entry<String, String> e : o.notes.entrySet()) ReadingNotes.put(dir, startSec, e.getKey(), e.getValue());
                store(OFF_STORE, new java.util.LinkedHashMap<String, String>(), o.word);
            } catch (Throwable e) { err = "Analysis failed: " + e.getClass().getSimpleName(); }
            final OffSkinGate.Out fo = o; final String fe = err;
            a.runOnUiThread(() -> { try { StringBuilder s = new StringBuilder(); if (fe != null) s.append(fe); else for (String l : fo.card) s.append(l).append("\n\n");
                new AlertDialog.Builder(a).setTitle("Off-skin gate").setMessage(s.toString().trim()).setPositiveButton("OK", null).show(); } catch (Throwable ignored) { } });
        } }, "sim-offskin-analyse").start();
    }

    // ------------------------------------------------------------------ the strap corners card
    void corners() {
        final File dir = p.dir();
        new Thread(new Runnable() { @Override public void run() {
            String txt;
            try {
                final java.text.SimpleDateFormat df = new java.text.SimpleDateFormat("d MMM HH:mm", Locale.UK);
                StrapCorners.Out o = StrapCorners.compute(ReadingNotes.all(dir), LabShare.Hub.me(), t -> df.format(new java.util.Date(t * 1000L)));
                StringBuilder s = new StringBuilder(); for (String l : o.lines) s.append(l).append("\n\n"); txt = s.toString().trim();
            } catch (Throwable e) { txt = "The notes could not be read: " + e.getClass().getSimpleName(); }
            final String ft = txt;
            a.runOnUiThread(() -> { try { new AlertDialog.Builder(a).setTitle("Strap corners: strap " + LabShare.Hub.me()).setMessage(ft).setPositiveButton("OK", null).show(); } catch (Throwable ignored) { } });
        } }, "sim-corners").start();
    }
}
