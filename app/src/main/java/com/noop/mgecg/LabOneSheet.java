package com.noop.mgecg;

// FILE VERSION 0.119.0 (6 Dec 2026): every row carries the badge of what it needs (RunNeeds.lab from its title: the meter run and its numbers need the meter and the cable; the strap board is results only). Nothing else changes.
// FILE VERSION 0.114.0 (5 Dec 2026): the result card offers "Apply measured K" only for a K inside the band measured on held runs (0.059-0.068, K_BAND_LO / K_BAND_HI);
//   outside it the card says why in one line and offers no Apply (applyK refuses it too). "Apply, mark verified" is gone: a meter run on moving levels cannot verify the scale. Everything else unchanged.
// 0.105.0 (1 Dec 2026): the board shows the three straps: this copy's own run and the last record each other copy sent over the private channel (LabLink), 'not measured yet' where none is held; 'Send again' sends this copy's record once more.
// 0.105.0 (1 Dec 2026, review): "Apply measured K" offers ONE value, the K worked out with the strap corner the app holds (the K of a fitted root is no longer offered);
// "Apply measured corner" applies the strap corner from the meter (two slow blocks) and is disabled, with the reason on the card, unless its uncertainty is under 15 %;
// K is worked out again when the app's corner changed since the run.
// FILE VERSION 0.105.0 (1 Dec 2026): NEW. The Scale lab's METER RUN on the phone: its rows in the chooser, the sound file, the dialog before Start (the volume box must be ticked),
// the four meter numbers after the run (prefs sim_cal_dc_hi1 / lo1 / hi2 / lo2, editable later), the result card with "Apply measured K" and "Apply measured corner"
// (each asks once; nothing is applied by itself), and the board "Straps A / B / C". The plan and every number come from LabOne (pure Java). Read-only toward the strap.

import android.app.AlertDialog;
import android.app.Dialog;
import android.content.ContentValues;
import android.content.SharedPreferences;
import android.net.Uri;
import android.provider.MediaStore;
import android.text.InputType;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.OutputStream;
import java.util.List;
import java.util.Locale;
import java.util.Map;

final class LabOneSheet {
    static final String[] DC_KEYS = { "sim_cal_dc_hi1", "sim_cal_dc_lo1", "sim_cal_dc_hi2", "sim_cal_dc_lo2" };
    /** 0.114.0: a meter-run K is offered for Apply only inside this band (microvolts per count), the band measured on held runs 5 Dec. */
    static final double K_BAND_LO = 0.059, K_BAND_HI = 0.068;
    static final String K_OUT_OF_BAND = "This K is outside the band measured on held runs (0.059-0.068). The meter reads moving 0.1 / 0.05 Hz levels low on this rig (5 Dec: 15-17 %), so it is not applied.";
    static boolean kInBand(double K) { return K >= K_BAND_LO && K <= K_BAND_HI; }
    static final String STORE = "labq_ONE", WIRING = "Wiring: old phone, cable tip to the clip on the strap's clasp (bare metal), cable sleeve to the foil on the LEFT index fingertip, strap snug on the left wrist. Meter on DC 200 mV, its two probes on the two lead ends (clip lead and foil lead), left there for the whole run.";

    private final EcgPage p; private final NewLookActivity a; private final SimLabSheet sim;
    LabOneSheet(EcgPage page, NewLookActivity act, SimLabSheet s) { p = page; a = act; sim = s; LabLink.ensure(act); }

    private SharedPreferences ctl() { return a.getSharedPreferences("labrador_ecg_control", android.content.Context.MODE_PRIVATE); }
    private static double parse(String s) { try { return Double.parseDouble(s.trim().replace(',', '.')); } catch (Throwable e) { return Double.NaN; } }
    private static String mmss(long ms) { return (ms / 60000) + ":" + String.format(Locale.UK, "%02d", (int) (ms / 1000 % 60)); }
    private String stamp(long ts) { return ts > 0 ? new java.text.SimpleDateFormat("d MMM HH:mm", Locale.UK).format(new java.util.Date(ts)) : ""; }
    private double appFc() { try { EcgScenario.ensure(); } catch (Throwable ignored) { } double f = EcgIntervals.STRAP_HP_FC_HZ; return f > 0 ? f : SlowTone.FC; }
    private double[] meter() { double[] m = new double[4]; for (int i = 0; i < 4; i++) m[i] = parse(ctl().getString(DC_KEYS[i], "")); return m; }
    private Map<String, String> last() { return LabQuick.decodeStore(ctl().getString(STORE, "")); }

    // ------------------------------------------------------------------ rows in the chooser
    void rows(LinearLayout box, final Dialog[] d) {
        TextView h = p.t("METER RUN: GAIN, CORNER AND LADDER IN ONE", 11, 0xFF6EC3FF, 600); h.setLetterSpacing(0.12f); box.addView(h, p.lp(-1, -2, 14));
        TextView i = p.t("One reading of " + mmss(LabQuick.planMs(LabQuick.ONE)) + " with the DC meter across the two lead ends. Two slow blocks swing the meter (you note its highest and lowest reading in each), then tones from 0.2 to 10 Hz give S and P of the chain (old phone and strap together) and four 10 Hz levels the ladder. K is worked out with the strap corner the app holds. The old phone's media volume must be at MAXIMUM. Nothing is applied until you press an Apply button on the result.", 12, HealthViews.MUT, 400);
        i.setLineSpacing(0, 1.2f); box.addView(i, p.lp(-1, -2, 4));
        row(box, "M0   Save the meter-run sound", "Once: " + LabQuick.file(LabQuick.ONE) + " (about 27 MB) goes to Download/sim. Copy it to the old phone.", stepText("ONEWAV"), "Save", () -> { d[0].dismiss(); export(); });
        row(box, "M1   " + LabQuick.title(LabQuick.ONE) + "  \u00b7  " + mmss(LabQuick.planMs(LabQuick.ONE)), "Meter on DC 200 mV across the lead ends. Tap Start, PLAY within 8 s, note four meter readings, type them after the run.", lastText(), "Start", () -> { d[0].dismiss(); start(); });
        row(box, "M2   Meter numbers", "The four readings of the last meter run (highest and lowest in each slow block, mV). Change them here and K is worked out again, no new run.", meterText(), "Type", () -> { d[0].dismiss(); meterForm(false, null); });
        row(box, "Straps A / B / C: gain, corner, ladder", "This copy's measured numbers and the last ones each other copy sent. Shown only: nothing is applied from another copy.", boardShort(), "Open", () -> { d[0].dismiss(); board(); });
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
    private String stepText(String key) { String v = ctl().getString("labs_last_" + key, ""); return v.isEmpty() ? "Not done yet." : "Last: " + v + "  (" + stamp(ctl().getLong("labs_ts_" + key, 0L)) + ")"; }
    private String lastText() {
        Map<String, String> k = last(); if (k.isEmpty()) return "Not done yet.";
        long ts = 0; try { ts = Long.parseLong(k.get("ts")); } catch (Throwable ignored) { }
        String b = LabOne.board(ctl().getString(STORE, ""), ProAnalysis.uv()); return "Last (" + stamp(ts) + "):\n" + (b.isEmpty() ? "no result (" + String.valueOf(k.get("line")) + ")" : b);
    }
    private String meterText() {
        double[] m = meter(); if (Double.isNaN(m[0]) && Double.isNaN(m[2])) return "None typed.";
        return String.format(Locale.UK, "Block 1: %s to %s mV  \u00b7  block 2: %s to %s mV  (%s)", ctl().getString(DC_KEYS[1], ""), ctl().getString(DC_KEYS[0], ""), ctl().getString(DC_KEYS[3], ""), ctl().getString(DC_KEYS[2], ""), stamp(ctl().getLong("sim_cal_dc_ts", 0L)));
    }
    /** The line of a strap for the board: this copy's own stored run, or the last record that copy sent (null when none). */
    private String lineOf(String c, boolean own) { String line = own ? ctl().getString(STORE, "") : null; if (!own) { try { line = LabShare.Hub.get().received(c); } catch (Throwable ignored) { } } return line; }
    private String boardShort() {
        StringBuilder sb = new StringBuilder(); String me = LabShare.Hub.me();
        for (String c : new String[] { "A", "B", "C" }) { boolean own = c.equals(me); LabRecord r = LabRecord.fromLine(c, lineOf(c, own)); sb.append(sb.length() > 0 ? "\n" : "").append(c).append(own ? " (this copy): " : ": ").append(r == null ? "not measured yet" : r.marks()); }
        return sb.toString();
    }

    // ------------------------------------------------------------------ the sound file
    void export() {
        a.toast("Saving the meter-run sound (a few seconds)...");
        new Thread(new Runnable() { @Override public void run() {
            String msg;
            try {
                final char m = LabQuick.ONE; String name = LabQuick.file(m); long n = (long) Math.round(LabParts.seconds(m) * SimDirect.SR);
                ContentValues cv = new ContentValues(); cv.put(MediaStore.MediaColumns.DISPLAY_NAME, name); cv.put(MediaStore.MediaColumns.MIME_TYPE, "audio/wav"); cv.put(MediaStore.MediaColumns.RELATIVE_PATH, "Download/sim/"); cv.put(MediaStore.MediaColumns.IS_PENDING, 1);
                Uri u = a.getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
                try (OutputStream o = a.getContentResolver().openOutputStream(u)) {
                    o.write(LabParts.wavHeader(n)); java.util.Random rng = new java.util.Random(7); int chunk = SimDirect.SR / 2; byte[] buf = new byte[2 * chunk];
                    for (long i = 0; i < n; i += chunk) { int k = (int) Math.min(chunk, n - i); LabParts.pcm(m, buf, k, i, rng); o.write(buf, 0, 2 * k); }
                }
                ContentValues done = new ContentValues(); done.put(MediaStore.MediaColumns.IS_PENDING, 0); a.getContentResolver().update(u, done, null, null);
                ctl().edit().putString("labs_last_ONEWAV", name + " in Download/sim").putLong("labs_ts_ONEWAV", System.currentTimeMillis()).apply();
                msg = "Saved " + name + " in Download/sim (" + mmss((long) (LabParts.seconds(m) * 1000)) + "). Copy it to the old phone.";
            } catch (Throwable e) { msg = "The sound could not be saved: " + e.getClass().getSimpleName(); }
            final String fm = msg; a.runOnUiThread(() -> a.toast(fm));
        } }, "sim-one-wav").start();
    }

    // ------------------------------------------------------------------ before Start
    void start() {
        if (p.isRunning()) { a.toast("A reading is running."); return; }
        final String gs = sim.gateFor(LabQuick.ONE);
        AlertDialog.Builder b = new AlertDialog.Builder(a).setTitle(LabQuick.title(LabQuick.ONE));
        LinearLayout box = new LinearLayout(b.getContext()); box.setOrientation(LinearLayout.VERTICAL); int pad = p.dp(22); box.setPadding(pad, p.dp(8), pad, 0);
        TextView msg = new TextView(b.getContext()); msg.setTextSize(14);
        msg.setText(WIRING + "\n\n1. Old phone: effects off, " + LabQuick.file(LabQuick.ONE) + " ready at 0:00, paused. Have paper and a pen ready.\n2. Tap Start below, then within 8 seconds press PLAY on the old phone and take your hands off.\n3. SLOW BLOCK 1 (0:21 to 0:53 on this phone, one swing every 10 s): note the meter's HIGHEST and LOWEST reading, with the sign, only while this phone says NOW.\n4. SLOW BLOCK 2 (1:03 to 1:35, one swing every 20 s): the same two readings, again only while it says NOW. Readings outside those seconds belong to another tone and spoil K.\n5. Then keep still until the app stops by itself (" + mmss(LabQuick.planMs(LabQuick.ONE)) + " in all). The four numbers are asked for after the run."
            + (gs.isEmpty() ? "\n\nThe rig gate has not passed in the last 4 hours: this run is stored as NOT COUNTED (its numbers are shown, no box ticks). Run the gate first if you want it to count." : ""));
        box.addView(msg);
        final CheckBox cb = new CheckBox(b.getContext()); cb.setText("Old phone media volume is at MAXIMUM"); cb.setTextSize(15); box.addView(cb);
        b.setView(box).setPositiveButton("Start", (x, y) -> { if (cb.isChecked()) sim.startOne(gs.isEmpty() ? "UNGATED" : gs); }).setNegativeButton("Cancel", null);
        if (gs.isEmpty()) b.setNeutralButton("Run the gate", (x, y) -> sim.startGate());
        final AlertDialog dlg = b.create(); dlg.show();
        try { dlg.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(false); cb.setOnCheckedChangeListener((v, on) -> { try { dlg.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(on); } catch (Throwable ignored) { } }); } catch (Throwable ignored) { }
    }

    // ------------------------------------------------------------------ the four meter numbers
    /** After a run: the form with empty fields, then the analysis. */
    void afterRun(long startSec, final Runnable analyse) {
        ctl().edit().putLong("labq_ONE_start", startSec).apply();
        meterForm(true, analyse);
    }
    private EditText num(LinearLayout box, String label, String def) {
        LinearLayout r = p.hrow(); r.addView(p.t(label, 14, HealthViews.INK, 400), new LinearLayout.LayoutParams(0, -2, 1f));
        EditText e = new EditText(a); e.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL | InputType.TYPE_NUMBER_FLAG_SIGNED); e.setText(def); e.setTextColor(HealthViews.INK); e.setMinWidth(p.dp(110));
        r.addView(e); box.addView(r, p.lp(-1, -2, 6)); return e;
    }
    /** afterRun = true: empty fields, "Analyse" runs then; false: the stored numbers, and K of the stored run is worked out again. */
    void meterForm(final boolean afterRun, final Runnable then) {
        LinearLayout box = new LinearLayout(a); box.setOrientation(LinearLayout.VERTICAL);
        box.addView(p.t("Meter: highest and lowest reading (mV) in the first slow block, and the same for the second block. DC 200 mV range, with the sign (a reading below zero is typed with a minus). Leave a block empty if you missed it; leave all four empty to analyse without the meter (CORNER and LADDER do not need it).", 12, HealthViews.MUT, 400));
        final EditText[] f = new EditText[4]; String[] lab = { "Block 1 (0.10 Hz): highest", "Block 1 (0.10 Hz): lowest", "Block 2 (0.05 Hz): highest", "Block 2 (0.05 Hz): lowest" };
        for (int i = 0; i < 4; i++) f[i] = num(box, lab[i], afterRun ? "" : ctl().getString(DC_KEYS[i], ""));
        final Dialog[] d = new Dialog[1]; final boolean[] went = { false };
        TextView go = p.pill(afterRun ? "Analyse" : "Save", HealthViews.BLUE, 0xFF05131E); go.setPadding(p.dp(18), p.dp(12), p.dp(18), p.dp(12));
        go.setOnClickListener(v -> {
            String[] s = new String[4]; double[] m = new double[4];
            for (int i = 0; i < 4; i++) { s[i] = f[i].getText().toString().trim().replace(',', '.'); m[i] = s[i].isEmpty() ? Double.NaN : parse(s[i]); if (!s[i].isEmpty() && (Double.isNaN(m[i]) || Math.abs(m[i]) > 200)) { a.toast("\"" + s[i] + "\" is not a reading of the 200 mV range."); return; } }
            for (int b = 0; b < 2; b++) {
                if (Double.isNaN(m[2 * b]) != Double.isNaN(m[2 * b + 1])) { a.toast("Block " + (b + 1) + " needs both its highest and its lowest reading, or neither."); return; }
                if (!Double.isNaN(m[2 * b]) && !(m[2 * b] > m[2 * b + 1])) { a.toast("Block " + (b + 1) + ": the highest reading must be above the lowest."); return; }
            }
            SharedPreferences.Editor e = ctl().edit(); for (int i = 0; i < 4; i++) e.putString(DC_KEYS[i], s[i]); e.putLong("sim_cal_dc_ts", System.currentTimeMillis()).apply();
            went[0] = true; d[0].dismiss();
            if (afterRun) { if (then != null) then.run(); } else remeter(m);
        });
        box.addView(go, p.lp(-1, -2, 14));
        d[0] = p.sheet(afterRun ? "Meter run: the four meter numbers" : "Meter numbers", box);
        if (afterRun) d[0].setOnDismissListener(x -> { if (!went[0]) { went[0] = true; SharedPreferences.Editor e = ctl().edit(); for (String k : DC_KEYS) e.putString(k, ""); e.apply(); a.toast("No meter numbers: analysing without them. Type them later under M2."); if (then != null) then.run(); } });      // closed without typing: the run is still analysed
        d[0].show();
    }
    /** New numbers on the stored run: K again from the stored strap amplitudes; the stored line, the reading's notes and the other copies follow. */
    private void remeter(double[] m) {
        String old = ctl().getString(STORE, ""); if (LabQuick.decodeStore(old).get("one_a1") == null) { a.toast("Saved. No meter run is stored yet: the numbers are used by the next analysis."); return; }
        try {
            String line = LabOne.remeter(old, m, appFc()); ctl().edit().putString(STORE, line).apply(); stored();
            Map<String, String> k = LabQuick.decodeStore(line); long ss = ctl().getLong("labq_ONE_start", 0L);
            if (ss > 0) for (String key : new String[] { "one_K", "one_fapp", "one_Kref", "one_Kr1", "one_Kr2", "one_spread", "one_kn", "one_kst", "one_sens", "one_f2", "one_f2u", "one_rho", "one_meter", "one_st" }) if (k.get(key) != null) ReadingNotes.put(p.dir(), ss, "labq_" + key, k.get(key));
            card("GAIN, with the new meter numbers: " + LabOne.storedGainLine(line, m, appFc(), ProAnalysis.uv()) + "\n\nThe strap side is that of the stored run; S, P and LADDER are unchanged:\n" + LabOne.board(line, ProAnalysis.uv()));
        } catch (Throwable e) { a.toast("K could not be worked out: " + e.getClass().getSimpleName()); }
    }

    // ------------------------------------------------------------------ analysis (worker thread) and the result card
    /** The lead-in counts of earlier stored runs with a -54 dBFS lead-in (the largest): the volume reference. NaN when none. */
    private double refLead() {
        double best = Double.NaN;
        for (String id : new String[] { "G1", "G2", "G3", "L1", "L2", "FRQ2", "AMP", "ONE" }) {
            Map<String, String> k = LabQuick.decodeStore(ctl().getString("labq_" + id, "")); if (k.isEmpty() || "LOW".equals(k.get("one_vol"))) continue;
            double v = LabOne.num(k, "lead_counts"); if (v > 0 && (Double.isNaN(best) || v > best)) best = v;
        }
        return best;
    }
    SimDirect.Result analyse(List<byte[]> fr, String gatedAtStart) {
        boolean gated = "PASS".equals(gatedAtStart) || "CHECK".equals(gatedAtStart);
        return LabOne.analyse(fr, meter(), ProAnalysis.uv(), appFc(), refLead(), gated).Z;
    }
    /** Called after the result line is in prefs: hand it to the other copies (LabLink sends it on a thread of its own). */
    void stored() { try { LabShare.Hub.get().publish(LabShare.Hub.me(), ctl().getString(STORE, "")); } catch (Throwable ignored) { } }

    void show(SimDirect.Result R) {
        StringBuilder s = new StringBuilder(); for (String l : R.card) s.append(l).append("\n\n");
        card(s.toString().trim() + "\n\nThe numbers are in the reading's notes; send the Full pull as usual.");
    }
    /** The app's corner changed since the stored run was worked out: K again with the corner the app holds now. Returns the sentence for the card, "" when nothing changed. */
    private String refresh() {
        try {
            String old = ctl().getString(STORE, ""); Map<String, String> k = LabQuick.decodeStore(old); double was = LabOne.num(k, "one_fapp"), now = appFc();
            if (k.get("one_a1") == null || !(was > 0) || Math.abs(was - now) < 0.0005) return "";
            double[] m = LabOne.storedMeter(old); String line = LabOne.remeter(old, m, now); ctl().edit().putString(STORE, line).apply(); stored();
            return String.format(Locale.UK, "The app's strap corner is now %.3f Hz (it was %.3f Hz when this run was worked out). GAIN again: ", now, was) + LabOne.storedGainLine(line, m, now, ProAnalysis.uv());
        } catch (Throwable e) { return ""; }
    }
    /** The card with the two Apply buttons; the values come from the stored line, so the same card serves after a change of the meter numbers. Nothing is applied here: each button opens a question first. */
    private void card(final String text0) {
        String again = refresh(); final Map<String, String> k = last(); final double K = LabOne.num(k, "one_K"), fa = LabOne.num(k, "one_fapp");
        final LabOne.Corner2 C = LabOne.storedCorner2(ctl().getString(STORE, "")); final String why = LabOne.cornerApplyReason(C);
        final boolean kOut = K > 0 && !kInBand(K);      // 0.114.0: outside the held-run band: one line, no Apply
        final String text = (again.isEmpty() ? "" : again + "\n\n") + text0 + (why.isEmpty() || text0.contains(why) || again.contains(why) ? "" : "\n\n" + why) + (kOut ? "\n\n" + K_OUT_OF_BAND : "");
        AlertDialog.Builder b = new AlertDialog.Builder(a).setTitle("Meter run: gain, corner, ladder").setMessage(text).setPositiveButton("OK", null);
        if (K > 0 && !kOut) b.setNeutralButton("Apply measured K", (x, y) -> applyK(K, fa, text0));
        b.setNegativeButton("Apply measured corner", (x, y) -> { if (why.isEmpty()) applyCorner(C, text0); else { a.toast(why); card(text0); } });
        final AlertDialog dlg = b.create(); dlg.show();
        if (!why.isEmpty()) try { dlg.getButton(AlertDialog.BUTTON_NEGATIVE).setEnabled(false); } catch (Throwable ignored) { }      // disabled; the reason is the last paragraph of the card
    }
    private void applyK(final double K, final double fa, final String back) {
        if (!(K > 0.02 && K < 0.2)) { a.toast(String.format(Locale.UK, "The measured K (%.5f) is outside 0.02 to 0.2 \u00b5V per count: not applied.", K)); card(back); return; }
        if (!kInBand(K)) { a.toast(K_OUT_OF_BAND); card(back); return; }      // 0.114.0: the card offers no Apply then; this is the second lock
        final double now = ScaleSetting.uv();
        new AlertDialog.Builder(a).setTitle("Apply the measured K?")
            .setMessage(String.format(Locale.UK, "K %.5f \u00b5V per count, worked out with the strap corner the app holds (%.3f Hz). The app now uses %.5f (%+.1f %%). K moves with that corner: if the corner is wrong, so is K.", K, fa > 0 ? fa : 0.40, now, now > 0 ? 100.0 * (K / now - 1.0) : Double.NaN))
            .setPositiveButton("Apply as provisional", (x, y) -> setK(K, false, back))      // 0.114.0: no "Apply, mark verified": a meter run on moving levels cannot verify the scale
            .setNegativeButton("Cancel", (x, y) -> card(back)).show();
    }
    private void setK(double v, boolean verified, String back) {
        if (!(v > 0.02 && v < 0.2)) { card(back); return; }
        double before = ScaleSetting.uv(); ScaleSetting.set(a, v, verified);
        ctl().edit().putString("labq_ONE_applied_K", String.format(Locale.US, "%.5f;%.5f;%d;%d", v, before, verified ? 1 : 0, System.currentTimeMillis())).apply();
        a.toast(String.format(Locale.UK, "Scale set to %.5f \u00b5V per count (%s). It was %.5f. You > Settings can change it back.", v, verified ? "verified" : "provisional", before));
        card(back);
    }
    private void applyCorner(final LabOne.Corner2 C, final String back) {
        if (C == null || !C.applicable()) { card(back); return; }
        final double fc = Math.rint(C.fc * 1000) / 1000.0;
        new AlertDialog.Builder(a).setTitle("Apply the measured corner?")
            .setMessage(String.format(Locale.UK, "This sets the CUSTOM corner of the strap high-pass models to %.3f Hz (now: %s). It is the strap corner from the meter (two slow blocks), uncertain by %.0f %%. The headline model stays %s until you step it in You > Settings; K is worked out with the headline corner, so it does not change by this.", fc, EcgScenario.customShort(), C.unc, EcgScenario.headlineShort()))
            .setPositiveButton("Apply", (x, y) -> {
                boolean ok = false; try { EcgScenario.ensure(); ok = EcgScenario.setCustom(a, fc); } catch (Throwable ignored) { }
                if (ok) ctl().edit().putString("labq_ONE_applied_fc", String.format(Locale.US, "%.3f;%d", fc, System.currentTimeMillis())).apply();
                a.toast(ok ? String.format(Locale.UK, "Custom corner set to %.3f Hz.", fc) : "The corner is outside 0.005 to 3 Hz: not applied."); card(back);
            })
            .setNegativeButton("Cancel", (x, y) -> card(back)).show();
    }

    // ------------------------------------------------------------------ the board
    void board() {
        LinearLayout box = new LinearLayout(a); box.setOrientation(LinearLayout.VERTICAL); final String me = LabShare.Hub.me(); double uv = ProAnalysis.uv();
        box.addView(p.t("One line per strap from its last meter run. \u25cf measured and checked, \u25d0 measured with a caveat (read its card), \u25cb not measured. Gain is worked out with the strap corner that copy's app holds; S and P describe the old phone and the strap together. Numbers of other copies are shown only; nothing is applied from them.", 12, HealthViews.MUT, 400));
        for (String c : new String[] { "A", "B", "C" }) {
            boolean own = c.equals(me); String line = lineOf(c, own);
            String b = line == null ? "" : LabOne.board(line, own ? uv : 0 /* another strap's K is not compared with THIS copy's scale */); long ts = 0; try { ts = Long.parseLong(LabQuick.decodeStore(line).get("ts")); } catch (Throwable ignored) { }
            TextView h = p.t("STRAP " + c + (own ? "  (THIS COPY)" : "") + (ts > 0 ? "  \u00b7  " + stamp(ts) : ""), 11, 0xFF6EC3FF, 600); h.setLetterSpacing(0.12f); box.addView(h, p.lp(-1, -2, 14));
            TextView t = p.t(!b.isEmpty() ? b : own ? "Not measured yet: run M1." : "Not measured yet (nothing received from copy " + c + "). After a meter run in copy " + c + ", or Send again on its board, its numbers show here.", 13, HealthViews.INK, 400);
            t.setLineSpacing(0, 1.25f); box.addView(t, p.lp(-1, -2, 4));
        }
        TextView again = p.pill("Send again", HealthViews.BLUE, 0xFF05131E); again.setPadding(p.dp(18), p.dp(12), p.dp(18), p.dp(12));
        again.setOnClickListener(v -> sendAgain());
        box.addView(again, p.lp(-1, -2, 16));
        box.addView(p.t("Send again: this copy's last meter run goes to the other installed copies once more (it is sent by itself after every run and every change of the meter numbers).", 12, HealthViews.MUT, 400), p.lp(-1, -2, 6));
        p.sheet("Straps A / B / C", box).show();
    }
    /** The board's "Send again": off the main thread, then one toast that says where it went. Sent is not received: the other copy's board shows it. */
    private void sendAgain() {
        final String line = ctl().getString(STORE, ""); final android.content.Context app = a.getApplicationContext();
        new Thread(new Runnable() { @Override public void run() {
            final String to = LabLink.sendLine(app, line);
            final String msg = to == null ? "Nothing to send: no meter run is stored in this copy." : to.isEmpty() ? "No other copy of the app is installed." : "Sent to copy " + to.replace(",", " and ") + ". Open the board there to see it.";
            try { a.runOnUiThread(() -> { try { if (!a.isFinishing() && !a.isDestroyed()) a.toast(msg); } catch (Throwable ignored) { } }); } catch (Throwable ignored) { }
        } }, "lab-send-again").start();
    }
}
