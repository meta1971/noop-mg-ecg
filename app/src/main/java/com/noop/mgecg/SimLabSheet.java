package com.noop.mgecg;
// FILE VERSION 0.151.1 (23 Dec 2026): (ASK) after the cell steps the form first asks which rung it was, one tap (RunsAskUi.stepForm); the length of the live record goes into the reading's notes. The run, the numbers and the analysis are unchanged.
// FILE VERSION 0.151.0 (23 Dec 2026): (TESTLIST) 'B   Cell steps' shows a big timer to the next switch with a buzz, a beep and a voice 5 s before it and at it, on the run's own clock (CellCue); run151() is the door of 'Runs to do' to Wire check and Cell steps. Switch times, length and analysis are unchanged.
// FILE VERSION 0.146.0 (18 Dec 2026): (BATTERY) the ECG research battery: its row at the top of the chooser (copy A only; B / C / H none), battery readings (mode BatteryRunner.MODE 'K': startBattery, tick, finished hand over to BatteryRunner), the design played through playDirect from EcgDesigns (48 kHz, lead trim), C5: AudioTrack.getTimestamp polled every 100 ms while playDirect plays a reading (exact play stamps and the strap-clock mapping for BatteryScore), and the WAV fallback for battery readings when this phone has no wired / USB output (saved to Download/sim, the cue says play it on the rig phone). The D-G runs keep their behaviour.
// FILE VERSION 0.127.0 (9 Dec 2026, review fixes L2): 'Use this K' is offered only when SimLadder.useBlock(result) allows it: never on a rail rung reading (note
//   cellstep_rung; evidence for the gain only); the weekend runs' tick gets the reading's start (ScaleRunsSheet keeps it at the first tick).
// FILE VERSION 0.127.0 (9 Dec 2026): the WEEKEND RUNS block at the top of the chooser (ScaleRunsSheet: the held-level run H0-H2 with HoldRun, the R2 ladder L with LadderFit,
//   the off-skin gate X, the strap corners card); modes 'Y', 'Z', 'X' go to ScaleRunsSheet in tick() and finished(); startScale() is its door. 'B   Cell steps' adds the RAIL
//   RUNG reading when R2 - OFFSET is 400 ohm or more (RailRung, in SimLadder.analyseB). Nothing else changes.
// FILE VERSION 0.119.0 (6 Dec 2026): every row carries the badge of what it needs (RunNeeds.lab from its own title: the audio cable and foil, the meter, the divider or the cell; the save rows only save files for those). Nothing else changes.
// FILE VERSION 0.116.0 (6 Dec 2026): 'B   Cell steps' asks CELL (mV, 2000m range), R1 (ohm, or the kohm the 200k range shows), R2 read in place and the probe OFFSET (ohm);
//   the seven meter readings are optional (a cross-check of V only). The run is scored by CellStepFit (port of MG_cell124 v1.2) and stored as cellstep_* reading notes.
//   The card offers 'Use this K' only for GAIN 120 / GAIN 160 with n >= 5 clean edges and the 95 % range within +-2 % (and no unresolved +3 % level step, no meter-check
//   flag: CellStepFit.useBlock); it asks once and then goes through ScaleSetting.set
//   (its 0.02-0.2 guard), as provisional. Nothing changes the scale by itself. Cue and row text say switch ON / OFF.
// 0.105.0 (1 Dec 2026): the METER RUN (LabQuick.ONE, LabOne, LabOneSheet): its rows under the quick block, its cue, the meter form before the analysis, its own result card; startOne() and gateFor() are the two doors LabOneSheet uses.
// 0.100.0 (29 Nov 2026): Response runs row (LabQuick.FRQ2 and AMP) under THE BOXES; the sound export saves ten WAV files (LabQ_FRQ2.wav and LabQ_AMP.wav are new); the quick tick box text is not written for the two response runs.
// 0.71.2 (19 Nov 2026): QUICK TICKS cut to ONE ROUTE of four short runs that need no meter number: 1 rig gate, 2 L1, 3 G3, 4 C2 (about 3 minutes of reading in all). The route shows the next run, every run opens a numbered list of what to do before Start, and each result has a Next run button. GAIN is parked (it needs an AC millivolt meter; the DT832 has none, as far as known) and the old text that sent the owner to V~ 200 mV is corrected everywhere. The old tests stay under ALL TESTS.
// 0.69.0 (17 Nov 2026): QUICK TICKS at the top of the chooser (LabQuick): the rig gate, then the micro-tests G1-G3 gain, C1-C3 corner, L1-L2 ladder, each alone, each ticking a box (decode log 258.4, 263).
// 0.64.0 (16 Nov 2026): the Scale lab chooser starts with STEP BY STEP (seven short steps, LabParts): save the sounds, meter number, wire check, scale, level ladder, low tones (high-pass corner bound), high tones; the old phone plays, this phone records.

// FILE VERSION 0.52.2 (11 Nov 2026): the direct runs come FIRST in the sheet, W wiring check added, wiring text. FILE VERSION 0.52.1 (11 Nov 2026): direct runs M, D, E, F, G added (SimDirect: this phone's audio straight to the pods, no divider; rows in the chooser, a branch in tick() and finished(), and the block "direct runs" near the end). FILE VERSION 0.51.0 (10 Nov 2026): Lab "S: Scale and corner" (build brief 0.51.0 item 4): the sheets, the audio ladder and the run control. The analysis is SimLadder.

import android.app.Dialog;
import android.content.ContentValues;
import android.content.SharedPreferences;
import android.media.AudioAttributes;
import android.media.AudioDeviceInfo;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import android.net.Uri;
import android.provider.MediaStore;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;
import java.io.OutputStream;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * One run per tap. Mode A plays the ladder v3 through this phone's wired / USB-C output (or the old phone plays the exported WAV), mode B shows the clip
 * clock plan, mode C records 180 s with no source. Each mode starts a FREE reading with Auto-stop off for the run (restored afterwards), stops it at the
 * planned end, asks for the meter numbers, analyses the live raw file and writes sim_* / floor_* notes. From 0.53.0 the app scale is 0.06358.
 * Read-only toward the strap: the only strap commands are the ones of an ordinary reading.
 */
final class SimLabSheet {
    static final int SR = 48000;
    static final String WAV_NAME = "sim_ladder_v3.wav";

    private final EcgPage p; private final NewLookActivity a;
    char mode; boolean active, internalAudio, oldPhone;
    private long planMs; private volatile AudioTrack track; private volatile boolean stopAudio; private int volBefore = -1;
    private double playStrapS = Double.NaN, playRelS = Double.NaN; private long startMs;

    SimLabSheet(EcgPage page, NewLookActivity act) { p = page; a = act; }

    // ------------------------------------------------------------------ chooser
    void openChooser() {
        LinearLayout box = new LinearLayout(a); box.setOrientation(LinearLayout.VERTICAL);
        TextView in = p.t("Known voltages through the divider give the scale (uV per count), the high-pass corner, linearity and the floor. Wiring: MG_simulator_test_v3.pdf (Part 2A, 2B, 3). One run per tap; the results are measurements of this wiring and are not applied.", 12, HealthViews.MUT, 400);
        in.setLineSpacing(0, 1.2f); box.addView(in, new LinearLayout.LayoutParams(-1, -2));
        final Dialog[] d = new Dialog[1];
        if (BatteryRunner.allowed()) batteryRow(box, d);      // 0.146.0 BATTERY: the ECG research battery at the top (copy A only; B / C / H: no row)
        scale().rows(box, d);    // 0.127.0: the weekend runs (held-level run, R2 ladder, off-skin gate, strap corners)
        quickBlock(box, d);      // 0.69.0
        one().rows(box, d);      // 0.105.0: the meter run and the per-strap board
        // 0.64.0: STEP BY STEP, short parts, one action and one number each
        TextView gh = p.t("STEP BY STEP (START HERE)", 11, 0xFF6EC3FF, 600); gh.setLetterSpacing(0.12f); box.addView(gh, p.lp(-1, -2, 14));
        TextView gi = p.t("Seven short steps, one action and one number each. The old phone plays the sounds, this phone records. Do them in order; each step shows its last result. Nothing is applied to the app.", 12, HealthViews.MUT, 400);
        gi.setLineSpacing(0, 1.2f); box.addView(gi, p.lp(-1, -2, 4));
        guideRow(box, "1   Save the sounds", "One tap. Five short sound files go to Download/sim. Copy them to the old phone as on 8 Nov.", doneText("1"), "Save", () -> { d[0].dismiss(); exportParts(); });
        guideRow(box, "2   Meter number", "PARKED, not needed for the quick ticks. Only with a meter that has an AC millivolt range (the DT832 has none, as far as known). Cable on the METER, not on the strap; read the steady value at 0:08-0:18 and type it here.", doneText("2") + (Double.isNaN(vfsPkMv()) ? "" : "  \u00b7  " + calText()), "Type", () -> { d[0].dismiss(); typeMeter(); });
        guideRow(box, "3   Wire check", "Strap on the left wrist, cable on the strap contacts and the foil, old phone silent. 25 s, no sound. You want GOOD.", doneText("W"), "Start", () -> { d[0].dismiss(); startWiring(); });
        guideRow(box, "4   Scale", "One 10 Hz tone, 45 s. Start here, then PLAY LabS_4_scale.wav on the old phone within the first 8 s. Result: uV per count.", doneText("S"), "Start", () -> { d[0].dismiss(); startPart('S'); });
        guideRow(box, "5   Level ladder", "Four levels of the same tone. PLAY LabS_5_levels.wav. Result: uV per count at each level and the straightness.", doneText("L"), "Start", () -> { d[0].dismiss(); startPart('L'); });
        guideRow(box, "6   Low tones (high-pass corner)", "5, 2, 1 and 0.5 Hz. PLAY LabS_6_low.wav. Result: an upper bound for the high-pass corner.", doneText("H"), "Start", () -> { d[0].dismiss(); startPart('H'); });
        guideRow(box, "7   High tones", "20 to 200 Hz. PLAY LabS_7_high.wav. Result: the response above 10 Hz.", doneText("U"), "Start", () -> { d[0].dismiss(); startPart('U'); });
        // 0.90.0: RHYTHM REPLAY (LabRhythm): known rhythms played by the OLD phone, truth beat times in LabR_truth.csv
        TextView rh = p.t("RHYTHM REPLAY (OLD PHONE PLAYS)", 11, 0xFF6EC3FF, 600); rh.setLetterSpacing(0.12f); box.addView(rh, p.lp(-1, -2, 18));
        TextView ri = p.t("Known heartbeats, with every beat time and size known, played into the strap. Same wiring as the steps above (cable tip to one clasp contact, sleeve to the foil on the LEFT index fingertip, strap on the left wrist). Tap Save once, copy the sounds to the old phone, then Start a run and press PLAY on the old phone within 8 s. Nothing is applied to the app.", 12, HealthViews.MUT, 400);
        ri.setLineSpacing(0, 1.2f); box.addView(ri, p.lp(-1, -2, 4));
        guideRow(box, "R0   Save R1 to R5 and the truth file", "About 45 MB: five sound files and LabR_truth.csv in Download/sim.", doneText("R0"), "Save", () -> { d[0].dismiss(); exportRhythm(false); });
        guideRow(box, "R0   Save E, F, G for the old phone", "About 100 MB: the three older scenario tracks as sound files, plus the AF reference.", doneText("R9"), "Save", () -> { d[0].dismiss(); exportRhythm(true); });
        for (final char rm : LabRhythm.EXPORT) guideRow(box, LabRhythm.id(rm) + "   " + LabRhythm.title(rm), LabRhythm.what(rm), doneText("R" + LabRhythm.number(rm)), "Start", () -> { d[0].dismiss(); startRhythm(rm); });
        // 0.52.1: DIRECT runs (SimDirect): this phone's audio straight to the pods, no divider, no DC; nothing over -48 dBFS reaches the strap
        TextView dh = p.t("LONGER RUNS (THE OLD ONES, NEED THIS PHONE'S OWN AUDIO OUTPUT)", 11, 0xFF6EC3FF, 600); dh.setLetterSpacing(0.12f); box.addView(dh, p.lp(-1, -2, 18));
        TextView di = p.t("This phone's audio straight to the two pods: small signals made digitally (1 mV = -60 dBFS), no resistors, no DC. Wiring: cable tip to the clasp contact (bare metal, CLIPPED on, not taped), cable sleeve to foil on the LEFT index fingertip (the strap arm, so your own heartbeat is not added), strap snug on the left wrist. Run W first, calibrate once with the meter (M), then D to G. " + calText(), 12, HealthViews.MUT, 400);
        di.setLineSpacing(0, 1.2f); box.addView(di, p.lp(-1, -2, 4));
        row(box, "W   Wiring check", "25 s with the wiring in place and no signal: does the strap see a closed contact? Run this before D to G.", () -> { d[0].dismiss(); startWiring(); });
        row(box, "M   Meter calibration", "PARKED. Only with a meter that has an AC millivolt range (the DT832 has none, as far as known). Cable on the METER, NOT on the strap. 1 kHz and 100 Hz at -20 dBFS, 1 kHz at -30 dBFS. 50 s.", () -> { d[0].dismiss(); startCal(); });
        row(box, "D   Direct tones", "Scale (uV per count), linearity and frequency response from 10 Hz levels and 0.5-200 Hz tones. 2.5 min.", () -> { d[0].dismiss(); startDirect('D'); });
        row(box, "E   ECG scenarios A", "Known beats: regular rhythm, muscle and electrode noise at set levels, set jitter. 6.5 min.", () -> { d[0].dismiss(); startDirect('E'); });
        row(box, "F   ECG scenarios B", "Amplitude ladder, rate ramp and step, premature beats, pauses, hum, wander. 7.5 min.", () -> { d[0].dismiss(); startDirect('F'); });
        row(box, "G   AF replay", "A real atrial-fibrillation record, 2 minutes: the strap's and the app's verdict against a known rhythm. 2.5 min.", () -> { d[0].dismiss(); startDirect('G'); });
        TextView vh = p.t("DIVIDER RUNS", 11, 0xFF6EC3FF, 600); vh.setLetterSpacing(0.12f); box.addView(vh, p.lp(-1, -2, 18));
        row(box, "A   Audio ladder", "DC steps, 10 Hz levels, tones 0.5-40 Hz. 3 min. Needs a phone output that passes DC (Part 2A).", () -> { d[0].dismiss(); startA(); });
        row(box, "B   Cell steps", "Cell, switch, R1 and R2 on the strap (strap on the left wrist, clip on the clasp, foil on the left fingertip). Switch ON at 1:00, 3:00, 5:00, OFF at 2:00, 4:00, 6:00, STOP 7:00. Before or after: CELL on the 2000m range, R1, R2 in place and the probe OFFSET. Result: K from the edge heights, ts, gain 120 or 160. R2 of 400 ohm or more (about 440) is the RAIL RUNG: the card also reads the rail (gain 160) or the gain-120 height without a rail (gain 120).", () -> { d[0].dismiss(); start('B', 425_000L); });
        row(box, "C   Floor only", "180 s with no source (Part 3).", () -> { d[0].dismiss(); start('C', 180_000L); });
        TextView ex = p.chip("Export the ladder WAV to Download/sim (for the old phone)"); ex.setOnClickListener(v -> exportWav());
        box.addView(ex, p.lp(-1, -2, 14));
        d[0] = p.sheet("Scale lab", box); d[0].show();
    }

    private void row(LinearLayout box, String title, String plain, final Runnable go) {
        LinearLayout r = p.hrow(); r.setBackground(HealthViews.glass(a, 16)); r.setPadding(p.dp(16), p.dp(12), p.dp(12), p.dp(12));
        LinearLayout mid = new LinearLayout(a); mid.setOrientation(LinearLayout.VERTICAL);
        mid.addView(p.t(title, 15, HealthViews.INK, 400)); p.needLine(mid, RunNeeds.lab(title)); TextView pl = p.t(plain, 12, HealthViews.MUT, 400); pl.setLineSpacing(0, 1.2f); mid.addView(pl, p.lp(-2, -2, 3));
        r.addView(mid, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView b = p.pill("Start", HealthViews.BLUE, 0xFF05131E); b.setPadding(p.dp(18), 0, p.dp(18), 0); b.setOnClickListener(v -> go.run());
        LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(-2, p.dp(42)); gp.leftMargin = p.dp(10); r.addView(b, gp);
        box.addView(r, p.lp(-1, -2, 8));
    }

    private void guideRow(LinearLayout box, String title, String plain, String status, String button, final Runnable go) {
        LinearLayout r = p.hrow(); r.setBackground(HealthViews.glass(a, 16)); r.setPadding(p.dp(16), p.dp(12), p.dp(12), p.dp(12));
        LinearLayout mid = new LinearLayout(a); mid.setOrientation(LinearLayout.VERTICAL);
        mid.addView(p.t(title, 15, HealthViews.INK, 400)); p.needLine(mid, RunNeeds.lab(title)); TextView pl = p.t(plain, 12, HealthViews.MUT, 400); pl.setLineSpacing(0, 1.2f); mid.addView(pl, p.lp(-2, -2, 3));
        if (status != null && !status.isEmpty()) { TextView st = p.t(status, 12, 0xFF6EC3FF, 400); st.setLineSpacing(0, 1.2f); mid.addView(st, p.lp(-2, -2, 4)); }
        r.addView(mid, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView b = p.pill(button, HealthViews.BLUE, 0xFF05131E); b.setPadding(p.dp(18), 0, p.dp(18), 0); b.setOnClickListener(v -> go.run());
        LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(-2, p.dp(42)); gp.leftMargin = p.dp(10); r.addView(b, gp);
        box.addView(r, p.lp(-1, -2, 8));
    }

    /** The last result of a guided step ("" when it was never run). */
    private String doneText(String key) {
        String v = ctl().getString("labs_last_" + key, ""); if (v.isEmpty()) return "Not done yet.";
        long ts = ctl().getLong("labs_ts_" + key, 0L);
        return "Last: " + v + (ts > 0 ? "  (" + new java.text.SimpleDateFormat("d MMM HH:mm", Locale.UK).format(new java.util.Date(ts)) + ")" : "");
    }
    private void rememberStep(String key, String text) { ctl().edit().putString("labs_last_" + key, text).putLong("labs_ts_" + key, System.currentTimeMillis()).apply(); }

    /** True when this phone has a wired or USB audio output. */
    private boolean hasWiredOut() {
        try {
            AudioManager am = (AudioManager) a.getSystemService(android.content.Context.AUDIO_SERVICE);
            for (AudioDeviceInfo i : am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)) { int t = i.getType(); if (t == AudioDeviceInfo.TYPE_WIRED_HEADSET || t == AudioDeviceInfo.TYPE_WIRED_HEADPHONES || t == AudioDeviceInfo.TYPE_USB_HEADSET || t == AudioDeviceInfo.TYPE_USB_DEVICE || t == AudioDeviceInfo.TYPE_USB_ACCESSORY || t == AudioDeviceInfo.TYPE_LINE_ANALOG) return true; }
        } catch (Throwable ignored) { }
        return false;
    }

    private void startA() {
        if (hasWiredOut()) { internalAudio = true; start('A', 183_000L); return; }
        new android.app.AlertDialog.Builder(a).setTitle("No wired or USB-C audio output")
            .setMessage("This phone lists no wired or USB audio output. Play the ladder on the old phone instead: export the WAV once, start this run, then press play on the old phone at about 10 s (the cue says when).")
            .setPositiveButton("Run with the old phone", (x, y) -> { internalAudio = false; start('A', 183_000L); })
            .setNeutralButton("Export WAV", (x, y) -> exportWav())
            .setNegativeButton("Cancel", null).show();
    }

    private void start(char m, long ms) {
        if (p.isRunning()) { a.toast("A reading is running."); return; }
        mode = m; planMs = ms; active = true; playStrapS = Double.NaN; playRelS = Double.NaN; stopAudio = false;
        p.startSimReading();
    }

    // ------------------------------------------------------------------ during the reading (once a second)
    /** Returns true when the planned end is reached (the page then stops the reading). */
    boolean tick(long elMs, long readingStartMs) {
        if (!active) return false;
        startMs = readingStartMs;
        int s = (int) (elMs / 1000);
        if (mode == BatteryRunner.MODE) return batTick(elMs);      // 0.146.0 BATTERY
        if (ScaleRunsSheet.is(mode)) return scale().tick(mode, elMs, planMs, readingStartMs);      // 0.127.0 (L2: the reading's start, kept at its first tick)
        if (mode == LabQuick.ONE) { p.simCue(LabOne.cue(s, planMs)); return elMs >= planMs; }      // 0.105.0
        if (LabQuick.is(mode) && !oldPhone) { p.simCue(LabQuick.cue(mode, s, planMs)); return elMs >= planMs; }      // 0.69.0: gate (silent), isolation 1, C3 lift test
        if (SimDirect.isDirect(mode)) {      // 0.52.1
            if (!oldPhone && track == null && !stopAudio && dtrack != null && elMs >= (long) (SimDirect.AUDIO_AT_S * 1000)) playDirect(dtrack, true);
            if (oldPhone && (LabParts.is(mode) || LabRhythm.plays(mode))) {      // 0.64.0 / 0.90.0: the old phone plays; the analysis finds the signal by itself
                int lf = (int) Math.max(0, (planMs - elMs) / 1000); final int win = LabRhythm.plays(mode) ? 4 : 8;
                p.simCue(s < 2 ? "Get ready. Press PLAY on the old phone within " + win + " s of Start, then hands off." : s < win + 1 ? "PRESS PLAY on the old phone now (" + (win - s) + " s left to press it), then hands off." : (LabParts.is(mode) ? LabParts.title(mode) : LabRhythm.title(mode)) + String.format(Locale.UK, "  \u00b7  keep still, %d:%02d left", lf / 60, lf % 60));
                return elMs >= planMs;
            }
            double ps = elMs / 1000.0 - SimDirect.AUDIO_AT_S; String seg = "";
            if (dtrack != null && ps >= 0) for (SimDirect.Seg sg : dtrack.segs) if (ps >= sg.start && ps < sg.end) { seg = sg.name; break; }
            int left = (int) Math.max(0, (planMs - elMs) / 1000);
            if (mode == 'W') { p.simCue("Wiring check, no signal  \u00b7  " + left + " s left. Keep still."); return elMs >= planMs; }
            p.simCue(ps < 0 ? "Signal starts in " + (int) Math.ceil(-ps) + " s. Keep still, no touching the wiring." : SimDirect.title(mode) + (seg.isEmpty() ? "" : "  \u00b7  " + seg) + String.format(Locale.UK, "  \u00b7  %d:%02d left", left / 60, left % 60));
            return elMs >= planMs;
        }
        if (mode == 'A') {
            if (internalAudio && track == null && elMs >= 10_000L) playLadder();
            double ps = elMs / 1000.0 - 10;
            p.simCue(ps < 0 ? (internalAudio ? "Ladder starts in " + (int) Math.ceil(-ps) + " s. Keep still, no touching the wiring." : "Press PLAY on the old phone in " + (int) Math.ceil(-ps) + " s")
                : ps < 168 ? String.format(Locale.UK, "Ladder %d:%02d of 2:48  ·  meter at 0:06, 0:15, 0:22, 0:40", (int) ps / 60, (int) ps % 60) : "Ladder done. Stopping by itself.");
        } else if (mode == 'B') {
            int[] at = { 60, 120, 180, 240, 300, 360, 420 }; String[] what = { "switch ON", "switch OFF", "switch ON", "switch OFF", "switch ON", "switch OFF", "STOP" };
            String next = "STOP"; int nt = 420; for (int i = 0; i < at.length; i++) if (s < at[i]) { next = what[i]; nt = at[i]; break; }
            p.simCue(String.format(Locale.UK, "%d:%02d  ·  next: %s at %d:%02d  ·  keep still (the R2 meter reading in each minute is optional)", s / 60, s % 60, next, nt / 60, nt % 60));
            CellCue.tick(p, a, s, readingStartMs);      // 0.151.0 TESTLIST: the big timer takes the line's place
        } else p.simCue(String.format(Locale.UK, "Floor: no source  ·  %d:%02d of 3:00", s / 60, s % 60));
        return elMs >= planMs;
    }

    private void playLadder() {
        try {
            AudioManager am = (AudioManager) a.getSystemService(android.content.Context.AUDIO_SERVICE);
            volBefore = am.getStreamVolume(AudioManager.STREAM_MUSIC); am.setStreamVolume(AudioManager.STREAM_MUSIC, am.getStreamMaxVolume(AudioManager.STREAM_MUSIC), 0);
            a.toast("Media volume set to maximum for the ladder");
            final int buf = Math.max(AudioTrack.getMinBufferSize(SR, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT), SR / 5 * 2);
            final AudioTrack t = new AudioTrack.Builder()
                .setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                .setAudioFormat(new AudioFormat.Builder().setSampleRate(SR).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                .setBufferSizeInBytes(buf).setTransferMode(AudioTrack.MODE_STREAM).build();
            track = t;
            new Thread(new Runnable() { @Override public void run() {
                try {
                    int n = (int) Math.round(SimLadder.LADDER_S * SR), chunk = SR / 10; short[] s = new short[chunk];
                    for (int i = 0; i < n && !stopAudio; i += chunk) {
                        int m = Math.min(chunk, n - i); for (int k = 0; k < m; k++) s[k] = (short) Math.round(Math.max(-1, Math.min(1, SimLadder.level((i + k) / (double) SR))) * 32767);
                        if (i == 0) { t.play(); long now = System.currentTimeMillis(); playRelS = (now - startMs) / 1000.0; double[] lf = FrameMonitor.lastLive16(); if (lf != null) playStrapS = lf[1] + (now - lf[0]) / 1000.0; }
                        t.write(s, 0, m);
                    }
                } catch (Throwable ignored) { }
                try { t.stop(); t.release(); } catch (Throwable ignored) { }
            } }, "sim-ladder").start();
        } catch (Throwable e) { a.toast("Audio could not start: " + e.getClass().getSimpleName()); }
    }

    private void stopAudio() {
        stopAudio = true; playGen++;
        try { if (volBefore >= 0) { AudioManager am = (AudioManager) a.getSystemService(android.content.Context.AUDIO_SERVICE); am.setStreamVolume(AudioManager.STREAM_MUSIC, volBefore, 0); } } catch (Throwable ignored) { }
        volBefore = -1; track = null;
    }

    // ------------------------------------------------------------------ after the reading
    void finished(final long startSec, final File dir) {
        if (!active) return; active = false; stopAudio();
        final char m = mode;
        if (m == BatteryRunner.MODE) { batFinished(startSec, dir); return; }      // 0.146.0 BATTERY
        if (ScaleRunsSheet.is(m)) { scale().finished(m, startSec, dir); return; }      // 0.127.0: the held-level run asks for its meter numbers first
        if (m == LabQuick.ONE) { one().afterRun(startSec, () -> analyseDirect(startSec, dir, m)); return; }      // 0.105.0: the four meter numbers first
        if (SimDirect.isDirect(m)) { analyseDirect(startSec, dir, m); return; }      // 0.52.1
        if (m == 'C') { analyse(startSec, dir, m, null); return; }
        LinearLayout box = new LinearLayout(a); box.setOrientation(LinearLayout.VERTICAL);
        final SharedPreferences sp = a.getSharedPreferences("labrador_ecg_control", android.content.Context.MODE_PRIVATE);
        final EditText[] f;
        if (m == 'A') {
            box.addView(p.t("Meter readings in mV (DC, 2000m range). The 0:40 reading is negative.", 12, HealthViews.MUT, 400));
            f = new EditText[] { num(box, "At 0:06", ""), num(box, "At 0:15", ""), num(box, "At 0:22", ""), num(box, "At 0:40", ""), num(box, "R1 (ohm)", sp.getString("sim_r1", "98600")), num(box, "R2 (ohm)", sp.getString("sim_r2", "250")) };
        } else {      // 0.116.0: the four numbers that give V; the meter readings are optional
            RunsAskUi.stepForm(a, box, startSec, dir);      // 0.151.1 ASK
            box.addView(p.t("CELL on the 2000m range (mV). R1 on the 200k range: ohm, or the kohm it shows (100.4 is read as 100,400 ohm). R2 read in place and OFFSET = the same range with the probes touching (ohm). V = CELL x (R2 - OFFSET) / (R1 + R2 - OFFSET); K comes from V and the edge heights.", 12, HealthViews.MUT, 400));
            f = new EditText[11];
            f[0] = num(box, "CELL (mV)", sp.getString("sim_cs_cell", "")); f[1] = num(box, "R1 (ohm or kohm)", sp.getString("sim_cs_r1", ""));
            f[2] = num(box, "R2 in place (ohm)", sp.getString("sim_cs_r2", "")); f[3] = num(box, "OFFSET (ohm)", sp.getString("sim_cs_off", ""));
            box.addView(p.t("Optional: the R2 meter (200m range) in each minute, mV. Only a cross-check of V (flagged over 0.3 mV); leave empty if not read.", 12, HealthViews.MUT, 400), p.lp(-1, -2, 12));
            String[] seg = { "0-1 min (OFF)", "1-2 (ON)", "2-3 (OFF)", "3-4 (ON)", "4-5 (OFF)", "5-6 (ON)", "6-7 (OFF)" };
            for (int i = 0; i < 7; i++) f[i + 4] = num(box, seg[i], "");
        }
        final Dialog[] d = new Dialog[1];
        TextView go = p.pill("Analyse", HealthViews.BLUE, 0xFF05131E); go.setPadding(p.dp(18), p.dp(12), p.dp(18), p.dp(12));
        go.setOnClickListener(v -> {
            double[] vals = new double[f.length]; for (int i = 0; i < f.length; i++) vals[i] = parse(f[i].getText().toString());
            if (m == 'A') sp.edit().putString("sim_r1", f[4].getText().toString().trim()).putString("sim_r2", f[5].getText().toString().trim()).apply();
            if (m == 'B') {      // 0.116.0: the four numbers are checked (units) before the analysis; the form stays open on a mistake
                String bad = CellStepFit.checkInputs(vals[0], CellStepFit.r1Ohm(vals[1]), vals[2], vals[3]); if (bad != null) { a.toast(bad); return; }
                for (int i = 4; i < 11; i++) { String t = f[i].getText().toString().trim(); if (!t.isEmpty() && (Double.isNaN(vals[i]) || Math.abs(vals[i]) > 200)) { a.toast("\"" + t + "\" is not a reading of the 200m range."); return; } }
                sp.edit().putString("sim_cs_cell", f[0].getText().toString().trim()).putString("sim_cs_r1", f[1].getText().toString().trim()).putString("sim_cs_r2", f[2].getText().toString().trim()).putString("sim_cs_off", f[3].getText().toString().trim()).apply();
            }
            d[0].dismiss(); analyse(startSec, dir, m, vals);
        });
        box.addView(go, p.lp(-1, -2, 14));
        d[0] = p.sheet(m == 'A' ? "Ladder: meter numbers" : "Cell steps: meter numbers", box); d[0].show();
    }

    private EditText num(LinearLayout box, String label, String def) {
        LinearLayout r = p.hrow(); r.addView(p.t(label, 14, HealthViews.INK, 400), new LinearLayout.LayoutParams(0, -2, 1f));
        EditText e = new EditText(a); e.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL | InputType.TYPE_NUMBER_FLAG_SIGNED); e.setText(def); e.setTextColor(HealthViews.INK); e.setMinWidth(p.dp(110));
        r.addView(e); box.addView(r, p.lp(-1, -2, 6)); return e;
    }
    private static double parse(String s) { try { return Double.parseDouble(s.trim().replace(',', '.')); } catch (Throwable e) { return Double.NaN; } }

    private void analyse(final long startSec, final File dir, final char m, final double[] v) {
        a.toast("Analysing the run (a few seconds)...");
        final double pr = playRelS, ps = playStrapS;
        new Thread(new Runnable() { @Override public void run() {
            SimLadder.Result R = null; String err = null;
            try {
                File bin = null; for (int i = 0; i < 10 && bin == null; i++) { bin = ProReportMaker.findBin(dir, startSec); if (bin == null) Thread.sleep(500); }
                if (bin == null) err = "No live raw file was found for this run.";
                else {
                    List<byte[]> fr = SpectrumBlock.r16(java.nio.file.Files.readAllBytes(bin.toPath()));
                    if (m == 'A') R = SimLadder.analyseA(fr, new double[] { v[0], v[1], v[2], v[3] }, v[4], v[5], ps);
                    else if (m == 'B') { double[] mt = new double[7]; System.arraycopy(v, 4, mt, 0, 7); R = SimLadder.analyseB(fr, v[0], CellStepFit.r1Ohm(v[1]), v[2], v[3], mt); }      // 0.116.0
                    else R = SimLadder.analyseC(fr);
                    if (m == 'A' && !Double.isNaN(pr)) R.notes.put("sim_play_rel_s", String.format(Locale.US, "%.2f", pr));
                    for (Map.Entry<String, String> e : R.notes.entrySet()) ReadingNotes.put(dir, startSec, e.getKey(), e.getValue());
                }
            } catch (Throwable e) { err = "Analysis failed: " + e.getClass().getSimpleName(); }
            final SimLadder.Result fr = R; final String fe = err;
            a.runOnUiThread(new Runnable() { @Override public void run() {
                try {
                    StringBuilder s = new StringBuilder(); if (fe != null) s.append(fe); else for (String l : fr.card) s.append(l).append("\n\n");
                    android.app.AlertDialog.Builder rb = new android.app.AlertDialog.Builder(a).setTitle(m == 'A' ? "Scale lab: ladder" : m == 'B' ? "Scale lab: cell steps" : "Scale lab: floor").setMessage(s.toString().trim() + (fe == null ? (m == 'B' ? "\n\nThe numbers are in this reading's notes (cellstep_*); the Full pull carries them." : "\n\nThe numbers are in this reading's notes (Send includes them).") : "")).setPositiveButton("OK", null);
                    if (m == 'B' && fe == null && fr.cell != null && SimLadder.useBlock(fr) == null) { final CellStepFit.Res cs = fr.cell; rb.setNeutralButton("Use this K", (x, y) -> useCellK(cs, dir, startSec)); }      // 0.116.0: offered only when the score allows it
                    rb.show();
                } catch (Throwable ignored) { }
            } });
        } }, "sim-analyse").start();
    }

    /** 0.116.0: 'Use this K' of a cell step. Asks once; then ScaleSetting.set (its 0.02-0.2 guard) as provisional. Nothing is applied without the confirmation. */
    private void useCellK(final CellStepFit.Res cs, final File dir, final long startSec) {
        String why = CellStepFit.useBlock(cs); if (why != null) { a.toast("Not offered: " + why + "."); return; }      // (a rail rung never gets here: SimLadder.useBlock blocks it at the card)
        final double K = cs.K, now = ScaleSetting.uv(), Kg = "GAIN 160".equals(cs.verdict) ? CellStepFit.K160 : CellStepFit.K120;
        new android.app.AlertDialog.Builder(a).setTitle("Use this K as the app scale?")
            .setMessage(String.format(Locale.UK, "Cell step: K %.5f \u00b5V per count (95 %% %.5f-%.5f, %d clean edges), verdict %s (that gain's K %.7f: measured %+.2f %%).\n\nThe app now uses %.5f; this changes it by %+.2f %%. Every microvolt figure the app shows moves with the scale. It is set as provisional (not marked verified). You > Settings can change it back.",
                K, cs.Kci[0], cs.Kci[1], cs.nClean, cs.verdict, Kg, 100 * (K / Kg - 1), now, now > 0 ? 100 * (K / now - 1) : Double.NaN))
            .setPositiveButton("Use this K", (x, y) -> {
                if (CellStepFit.useBlock(cs) != null || !(K > 0.02 && K < 0.2)) { a.toast("Not applied: K is outside the app's guard."); return; }      // second lock
                double before = ScaleSetting.uv(); ScaleSetting.set(a, K, false);
                ctl().edit().putString("sim_cellstep_applied_K", String.format(Locale.US, "%.6f;%.6f;%s;%d", K, before, cs.verdict.replace(' ', '_'), System.currentTimeMillis())).apply();
                ReadingNotes.put(dir, startSec, "cellstep_applied_K", String.format(Locale.US, "%.6f was %.6f", K, before));
                a.toast(String.format(Locale.UK, "Scale set to %.5f \u00b5V per count (provisional). It was %.5f. You > Settings can change it back.", ScaleSetting.uv(), before));
            })
            .setNegativeButton("Cancel", null).show();
    }

    // ------------------------------------------------------------------ 0.52.1: direct runs (SimDirect)
    private SimDirect.Track dtrack; private volatile int playGen;

    private SharedPreferences ctl() { return a.getSharedPreferences("labrador_ecg_control", android.content.Context.MODE_PRIVATE); }

    /** The phone's full-scale peak voltage in mV from the stored meter readings (100 Hz reading first, else 1 kHz); NaN when none. rms at -20 dBFS = 0.1 x peak / sqrt 2. */
    private double vfsPkMv() {
        double v100 = parse(ctl().getString("sim_cal_v100", "")), v1k = parse(ctl().getString("sim_cal_v1k", "")); double v = !Double.isNaN(v100) && v100 > 0 ? v100 : v1k;
        return Double.isNaN(v) || v <= 0 ? Double.NaN : v * Math.sqrt(2) / 0.1;
    }
    private String calText() {
        double v = vfsPkMv(); if (Double.isNaN(v)) return "No calibration stored yet.";
        long ts = ctl().getLong("sim_cal_ts", 0L); double v1k = parse(ctl().getString("sim_cal_v1k", "")), v30 = parse(ctl().getString("sim_cal_v1k30", ""));
        String chk = !Double.isNaN(v1k) && !Double.isNaN(v30) && v1k > 0 ? String.format(Locale.UK, "; -30 over -20 dBFS reads %.3f (0.316 expected)", v30 / v1k) : "";
        return String.format(Locale.UK, "Stored calibration: full scale %.0f mV peak, %s%s.", v, new java.text.SimpleDateFormat("d MMM HH:mm", Locale.UK).format(new java.util.Date(ts)), chk);
    }

    private void startDirect(final char m) {
        if (p.isRunning()) { a.toast("A reading is running."); return; }
        if (!hasWiredOut()) { a.toast("Plug the audio cable in first: the direct runs play through this phone's wired or USB-C output."); return; }
        playGen++; if (mode == 'M') stopAudio();      // ends the calibration tones at once if they are still playing
        new android.app.AlertDialog.Builder(a).setTitle(SimDirect.title(m) + ": direct connection")
            .setMessage("Cable from this phone straight to the two pods, NO divider. Sound effects off (DSEE, equaliser, normaliser, Dolby). The media volume goes to maximum for the run; the signal itself stays under -48 dBFS, a few millivolts at the strap. Keep still and do not touch the wiring. Play nothing else while the cable is on the strap." + (Double.isNaN(vfsPkMv()) ? "\n\nNo meter calibration is stored: the run still records everything, but the scale can only be given after run M." : ""))
            .setPositiveButton("Start", (x, y) -> { try { oldPhone = false; internalAudio = true; dtrack = SimDirect.track(m); start(m, (long) ((SimDirect.AUDIO_AT_S + dtrack.seconds) * 1000) + 1000L); } catch (Throwable e) { a.toast("The run could not start: " + e.getClass().getSimpleName()); } })
            .setNegativeButton("Cancel", null).show();
    }

    /** 0.64.0: a short part (S, L, H, U). The old phone plays by default; this phone plays only when it has a wired or USB output and the person chooses it. */
    private void startPart(final char m) {
        if (p.isRunning()) { a.toast("A reading is running."); return; }
        final long ms = (long) ((LabParts.seconds(m) + 12.0) * 1000);
        final boolean own = hasWiredOut();
        android.app.AlertDialog.Builder b = new android.app.AlertDialog.Builder(a).setTitle("Step " + LabParts.stepNo(m) + ": " + LabParts.title(m))
            .setMessage("Wiring as in the wire check (cable tip to one clasp contact, sleeve to the foil on the LEFT index fingertip, strap snug on the left wrist, nothing touching the wiring). Old phone: volume at maximum, effects off, LabS_" + LabParts.stepNo(m) + " file ready at 0:00.\n\nTap Start, then press PLAY on the old phone within the first 8 seconds. The reading takes " + (int) (ms / 60000) + ":" + String.format(Locale.UK, "%02d", (int) (ms / 1000 % 60)) + "." + (Double.isNaN(vfsPkMv()) ? "\n\nNo meter number is stored yet (step 2): the run still records everything, and the scale follows once the number is typed." : ""))
            .setPositiveButton("Start (old phone plays)", (x, y) -> { try { oldPhone = true; internalAudio = false; dtrack = SimDirect.track(m); start(m, ms); } catch (Throwable e) { a.toast("The run could not start: " + e.getClass().getSimpleName()); } })
            .setNegativeButton("Cancel", null);
        if (own) b.setNeutralButton("This phone plays", (x, y) -> { try { oldPhone = false; internalAudio = true; dtrack = SimDirect.track(m); start(m, (long) ((SimDirect.AUDIO_AT_S + dtrack.seconds) * 1000) + 1000L); } catch (Throwable e) { a.toast("The run could not start: " + e.getClass().getSimpleName()); } });
        b.show();
    }

    /** 0.64.0: type the one meter number (100 Hz at -20 dBFS); nothing is played by this phone. */
    private void typeMeter() {
        LinearLayout box = new LinearLayout(a); box.setOrientation(LinearLayout.VERTICAL);
        box.addView(p.t("Only with a meter that has an AC MILLIVOLT range (the DT832 has only 200 V and 750 V AC, as far as known: do not use those, they read nothing useful here). Cable from the old phone on the meter, NOT on the strap. Play LabS_2_meter.wav (volume at maximum). Read the steady value between 0:08 and 0:18, in millivolts rms. If it shows OL use the next higher AC range and type the value in mV.", 12, HealthViews.MUT, 400));
        final EditText f1 = num(box, "100 Hz at -20 dBFS (mV)", ctl().getString("sim_cal_v100", ""));
        final Dialog[] d = new Dialog[1];
        TextView go = p.pill("Save", HealthViews.BLUE, 0xFF05131E); go.setPadding(p.dp(18), p.dp(12), p.dp(18), p.dp(12));
        go.setOnClickListener(v -> {
            double a1 = parse(f1.getText().toString());
            if (Double.isNaN(a1) || a1 <= 0) { a.toast("Type the meter reading in mV."); return; }
            if (a1 < 3 || a1 > 700) { a.toast("That is outside 3 to 700 mV: check the range and the unit."); return; }
            ctl().edit().putString("sim_cal_v100", f1.getText().toString().trim()).putLong("sim_cal_ts", System.currentTimeMillis()).apply();
            rememberStep("2", f1.getText().toString().trim() + " mV rms at 100 Hz, full scale " + String.format(Locale.UK, "%.0f", a1 * Math.sqrt(2) / 0.1) + " mV peak");
            d[0].dismiss(); a.toast(calText());
        });
        box.addView(go, p.lp(-1, -2, 14));
        d[0] = p.sheet("Step 2: meter number", box); d[0].show();
    }

    /** 0.64.0: writes the five short sound files to Download/sim (16-bit mono 48 kHz, the same triangular dither as the in-app playback). */
    void exportParts() {
        a.toast("Saving the sounds (a few seconds)...");
        new Thread(new Runnable() { @Override public void run() {
            String msg; int ok = 0;
            try {
                char[] modes = { 'N', 'S', 'L', 'H', 'U' };
                for (char m : modes) {
                    String name = "LabS_" + LabParts.stepNo(m) + "_" + (m == 'N' ? "meter" : m == 'S' ? "scale" : m == 'L' ? "levels" : m == 'H' ? "low" : "high") + ".wav";
                    long n = (long) Math.round(LabParts.seconds(m) * SR);
                    ContentValues cv = new ContentValues(); cv.put(MediaStore.MediaColumns.DISPLAY_NAME, name); cv.put(MediaStore.MediaColumns.MIME_TYPE, "audio/wav"); cv.put(MediaStore.MediaColumns.RELATIVE_PATH, "Download/sim/"); cv.put(MediaStore.MediaColumns.IS_PENDING, 1);
                    Uri u = a.getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
                    try (OutputStream o = a.getContentResolver().openOutputStream(u)) {
                        o.write(LabParts.wavHeader(n)); java.util.Random rng = new java.util.Random(7); int chunk = SR / 2; byte[] buf = new byte[2 * chunk];
                        for (long i = 0; i < n; i += chunk) { int k = (int) Math.min(chunk, n - i); LabParts.pcm(m, buf, k, i, rng); o.write(buf, 0, 2 * k); }
                    }
                    ContentValues done = new ContentValues(); done.put(MediaStore.MediaColumns.IS_PENDING, 0); a.getContentResolver().update(u, done, null, null); ok++;
                }
                rememberStep("1", ok + " files in Download/sim");
                msg = "Saved " + ok + " files in Download/sim (LabS_2 to LabS_7). Copy them to the old phone.";
            } catch (Throwable e) { msg = "The sounds could not be saved (" + ok + " of 5 done): " + e.getClass().getSimpleName(); }
            final String fm = msg; a.runOnUiThread(() -> a.toast(fm));
        } }, "sim-parts-wav").start();
    }

    /** 0.90.0: a rhythm replay run (r s t u v, or E F G) played by the old phone. */
    private void startRhythm(final char m) {
        if (p.isRunning()) { a.toast("A reading is running."); return; }
        final SimDirect.Track t0 = SimDirect.track(m); final long ms = LabRhythm.planMs(t0);
        new android.app.AlertDialog.Builder(a).setTitle(LabRhythm.id(m) + ": " + LabRhythm.title(m))
            .setMessage("Wiring as in the wire check (cable tip to one clasp contact, sleeve to the foil on the LEFT index fingertip, strap snug on the left wrist, nothing touching the wiring). Old phone: volume at maximum, effects off, " + LabRhythm.file(m) + " ready at 0:00.\n\nTap Start, then press PLAY on the old phone within the first 4 seconds (the strap's own analysis runs about seconds 7 to 37, the rhythm must be running by then). The reading takes " + (int) (ms / 60000) + ":" + String.format(Locale.UK, "%02d", (int) ((ms / 1000) % 60)) + ". Keep still and do not touch the wiring." + (m == LabRhythm.OVERDRIVE ? "\n\nThis one is deliberately LOUDER than the other runs: bursts up to -28 dBFS (about 40 mV at 1 V full scale) to push the strap to its clip. Far below any electrode limit; the others stay under -48 dBFS." : ""))
            .setPositiveButton("Start (old phone plays)", (x, y) -> { try { oldPhone = true; internalAudio = false; dtrack = t0; start(m, ms); } catch (Throwable e) { a.toast("The run could not start: " + e.getClass().getSimpleName()); } })
            .setNegativeButton("Cancel", null).show();
    }

    private Uri newDownload(String name, String mime) {
        ContentValues cv = new ContentValues(); cv.put(MediaStore.MediaColumns.DISPLAY_NAME, name); cv.put(MediaStore.MediaColumns.MIME_TYPE, mime); cv.put(MediaStore.MediaColumns.RELATIVE_PATH, "Download/sim/"); cv.put(MediaStore.MediaColumns.IS_PENDING, 1);
        return a.getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
    }
    private void finishDownload(Uri u) { ContentValues done = new ContentValues(); done.put(MediaStore.MediaColumns.IS_PENDING, 0); a.getContentResolver().update(u, done, null, null); }
    private void writeText(String name, String text) throws java.io.IOException {
        Uri u = newDownload(name, "text/csv");
        try (OutputStream o = a.getContentResolver().openOutputStream(u)) { o.write(text.getBytes("UTF-8")); }
        finishDownload(u);
    }

    /** 0.90.0: R1 to R5 (all = false) or E, F, G (all = true) as 16-bit mono 48 kHz WAV files, each starting with 10 s of silence, plus the truth CSV (and the AF reference). */
    void exportRhythm(final boolean longOnes) {
        a.toast("Saving the sounds (about " + (longOnes ? "40" : "15") + " s)...");
        new Thread(new Runnable() { @Override public void run() {
            String msg; int ok = 0; String cur = "";
            try {
                char[] modes = longOnes ? new char[] { 'E', 'F', 'G' } : new char[] { 'r', 's', 't', 'u', 'v' };
                for (char m : modes) {
                    cur = LabRhythm.file(m); SimDirect.Track tr = SimDirect.track(m); long n = LabRhythm.samples(tr);
                    Uri u = newDownload(cur, "audio/wav");
                    try (OutputStream o = a.getContentResolver().openOutputStream(u)) {
                        o.write(LabParts.wavHeader(n)); java.util.Random rng = new java.util.Random(7); int chunk = SR / 2; byte[] buf = new byte[2 * chunk];
                        for (long i = 0; i < n; i += chunk) { int k = (int) Math.min(chunk, n - i); LabRhythm.pcm(tr, buf, k, i, rng); o.write(buf, 0, 2 * k); }
                    }
                    finishDownload(u); ok++;
                }
                writeText("LabR_truth.csv", LabRhythm.truthCsv());
                if (longOnes) writeText("LabR_8_G_ref.csv", LabRhythm.refCsv('G'));
                rememberStep(longOnes ? "R9" : "R0", ok + " sound files and LabR_truth.csv in Download/sim");
                msg = "Saved " + ok + " files and LabR_truth.csv in Download/sim. Copy the .wav files to the old phone.";
            } catch (Throwable e) { msg = "The sounds could not be saved (" + ok + " done, at " + cur + "): " + e.getClass().getSimpleName(); }
            final String fm = msg; a.runOnUiThread(() -> a.toast(fm));
        } }, "sim-rhythm-wav").start();
    }

    // 0.151.0 TESTLIST begin
    /** 'Runs to do': 'W' = Wire check, 'B' = Cell steps, started exactly as their rows start them. */
    void run151(char m) { if (m == 'W') startWiring(); else if (m == 'B') start('B', 425_000L); }
    // 0.151.0 TESTLIST end
    private void startWiring() {
        if (p.isRunning()) { a.toast("A reading is running."); return; }
        playGen++; if (mode == 'M') stopAudio();
        oldPhone = false; internalAudio = false; dtrack = null; start('W', 25_000L);
    }

    private void startCal() {
        if (p.isRunning()) { a.toast("A reading is running."); return; }
        if (!hasWiredOut()) { a.toast("Plug the audio cable in first."); return; }
        new android.app.AlertDialog.Builder(a).setTitle("Meter calibration")
            .setMessage("Only with a meter that has an AC millivolt range (the DT832 has none, as far as known). The cable must be on the METER, NOT on the strap: these tones are 100 times larger than the direct runs. Sound effects off; the media volume goes to maximum and must stay there for the runs that follow.\n\nRead the meter at 0:05-0:17 (1 kHz), 0:20-0:32 (100 Hz) and 0:35-0:47 (1 kHz, smaller).")
            .setPositiveButton("The strap is NOT connected: play", (x, y) -> calForm())
            .setNegativeButton("Cancel", null).show();
    }

    private void calForm() {
        stopAudio = false; mode = 'M'; final SimDirect.Track tr = SimDirect.track('M'); playDirect(tr, false);
        LinearLayout box = new LinearLayout(a); box.setOrientation(LinearLayout.VERTICAL);
        box.addView(p.t("Type the meter readings in mV (AC, rms) as the tones play. Leave a field empty if you missed it; play M again to repeat.", 12, HealthViews.MUT, 400));
        final EditText f1 = num(box, "1 kHz at -20 dBFS (0:05-0:17)", ""), f2 = num(box, "100 Hz at -20 dBFS (0:20-0:32)", ""), f3 = num(box, "1 kHz at -30 dBFS (0:35-0:47)", "");
        final Dialog[] d = new Dialog[1];
        TextView go = p.pill("Save", HealthViews.BLUE, 0xFF05131E); go.setPadding(p.dp(18), p.dp(12), p.dp(18), p.dp(12));
        go.setOnClickListener(v -> {
            double a1 = parse(f1.getText().toString()), a2 = parse(f2.getText().toString());
            if ((Double.isNaN(a1) || a1 <= 0) && (Double.isNaN(a2) || a2 <= 0)) { a.toast("Enter at least one of the -20 dBFS readings."); return; }
            ctl().edit().putString("sim_cal_v1k", f1.getText().toString().trim()).putString("sim_cal_v100", f2.getText().toString().trim()).putString("sim_cal_v1k30", f3.getText().toString().trim()).putLong("sim_cal_ts", System.currentTimeMillis()).apply();
            d[0].dismiss(); a.toast(calText());
        });
        box.addView(go, p.lp(-1, -2, 14));
        d[0] = p.sheet("Meter calibration: readings", box); d[0].setOnDismissListener(x -> { if (mode == 'M') stopAudio(); }); d[0].show();
    }

    /** Plays a SimDirect track as 32-bit float (so that -60 dBFS keeps its resolution). reading = true: the play-start time is noted against the reading and the strap clock. */
    private void playDirect(final SimDirect.Track tr, final boolean reading) {
        try {
            AudioManager am = (AudioManager) a.getSystemService(android.content.Context.AUDIO_SERVICE);
            volBefore = am.getStreamVolume(AudioManager.STREAM_MUSIC); am.setStreamVolume(AudioManager.STREAM_MUSIC, am.getStreamMaxVolume(AudioManager.STREAM_MUSIC), 0);
            a.toast("Media volume set to maximum for the run");
            final int buf = Math.max(AudioTrack.getMinBufferSize(SR, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_FLOAT), SR / 5 * 4);
            final AudioTrack t = new AudioTrack.Builder()
                .setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                .setAudioFormat(new AudioFormat.Builder().setSampleRate(SR).setEncoding(AudioFormat.ENCODING_PCM_FLOAT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                .setBufferSizeInBytes(buf).setTransferMode(AudioTrack.MODE_STREAM).build();
            track = t; final int gen = ++playGen;
            final EcgDesigns.Signal bat = tr.mode == BatteryRunner.MODE ? batSig : null; if (reading) stampReset();      // 0.146.0 C5
            new Thread(new Runnable() { @Override public void run() {
                try {
                    long n = (long) (tr.seconds * SR); int chunk = SR / 10; float[] s = new float[chunk]; java.util.Random rng = new java.util.Random(7);
                    for (long i = 0; i < n && !stopAudio && gen == playGen; i += chunk) {
                        // was: int m = (int) Math.min(chunk, n - i); SimDirect.fill(tr, s, m, i, rng);      // 0.146.0 BATTERY (was)
                        int m = (int) Math.min(chunk, n - i); if (bat != null) EcgDesigns.fill48(bat, s, m, i, rng); else SimDirect.fill(tr, s, m, i, rng);      // 0.146.0 BATTERY
                        if (i == 0) { t.play(); if (reading) { long now = System.currentTimeMillis(); playRelS = (now - startMs) / 1000.0; double[] lf = FrameMonitor.lastLive16(); if (lf != null) playStrapS = lf[1] + (now - lf[0]) / 1000.0; } }
                        t.write(s, 0, m, AudioTrack.WRITE_BLOCKING);
                        if (reading) stampPoll(t, bat, i + m);      // 0.146.0 C5
                    }
                } catch (Throwable ignored) { }
                try { t.stop(); t.release(); } catch (Throwable ignored) { }
                if (!reading) a.runOnUiThread(new Runnable() { @Override public void run() { if (mode == 'M' && gen == playGen) stopAudio(); } });      // calibration finished by itself: give the volume back
            } }, "sim-direct").start();
        } catch (Throwable e) { a.toast("Audio could not start: " + e.getClass().getSimpleName()); }
    }

    private void analyseDirect(final long startSec, final File dir, final char m) {
        a.toast("Analysing the run (a few seconds)...");
        final double pr = playRelS, vfs = vfsPkMv(); final boolean op = oldPhone; final SimDirect.Track tr = dtrack != null && dtrack.mode == m ? dtrack : null;
        new Thread(new Runnable() { @Override public void run() {
            SimDirect.Result R = null; String err = null;
            try {
                File bin = null; for (int i = 0; i < 10 && bin == null; i++) { bin = ProReportMaker.findBin(dir, startSec); if (bin == null) Thread.sleep(500); }
                if (bin == null) err = "No live raw file was found for this run. The live raw stream (You > Settings > Live raw 500 Hz) is forced on for Lab S runs; if it still failed, the strap link dropped: repeat the run.";
                else {
                    List<byte[]> fr = SpectrumBlock.r16(java.nio.file.Files.readAllBytes(bin.toPath()));
                    R = LabQuick.is(m) ? quickResult(m, fr, vfs) : m == 'W' ? SimDirect.wiring(fr) : m == 'D' ? SimDirect.analyseTones(fr, vfs) : LabParts.is(m) ? LabParts.analyse(m, SimDirect.counts(fr), vfs) : LabRhythm.plays(m) ? LabRhythm.analyse(tr != null ? tr : SimDirect.track(m), fr, vfs, pr, op) : SimDirect.analyseEcg(tr != null ? tr : SimDirect.track(m), fr, vfs, pr);
                    if (LabQuick.is(m)) storeQuick(m, R);      // 0.69.0: the stored result feeds the three boxes
                    if ((m == 'W' || LabParts.is(m)) && !LabQuick.is(m)) { String first = R.card.isEmpty() ? "" : R.card.get(0); rememberStep(String.valueOf(m), first.length() > 150 ? first.substring(0, 150) : first); }      // 0.64.0: shown under the step
                    if (LabRhythm.plays(m)) { String first = R.card.isEmpty() ? "" : R.card.get(0); rememberStep("R" + LabRhythm.number(m), (op ? "old phone: " : "this phone: ") + (first.length() > 130 ? first.substring(0, 130) : first)); }      // 0.90.0
                    if (!Double.isNaN(pr)) R.notes.put("sim_play_rel_s", String.format(Locale.US, "%.2f", pr));
                    R.notes.put("simd_cal_ts", String.valueOf(ctl().getLong("sim_cal_ts", 0L) / 1000L));
                    for (Map.Entry<String, String> e : R.notes.entrySet()) ReadingNotes.put(dir, startSec, e.getKey(), e.getValue());
                }
            } catch (Throwable e) { err = "Analysis failed: " + e.getClass().getSimpleName(); }
            final SimDirect.Result fr2 = R; final String fe = err;
            a.runOnUiThread(new Runnable() { @Override public void run() {
                try {
                    if (m == LabQuick.ONE && fe == null) { one().show(fr2); return; }      // 0.105.0: its own card with the two Apply buttons
                    StringBuilder s = new StringBuilder(); if (fe != null) s.append(fe); else for (String l : fr2.card) s.append(l).append("\n\n");
                    android.app.AlertDialog.Builder rb = new android.app.AlertDialog.Builder(a).setTitle("Direct run: " + SimDirect.title(m)).setMessage(s.toString().trim() + (fe == null ? "\n\nThe numbers are in the reading's notes; send the Full pull as usual." : "")).setPositiveButton("OK", null);
                    if (LabQuick.is(m)) { final char nx = routeNext(); rb.setMessage(s.toString().trim() + (fe == null ? "\n\n" + routeNextLine(nx) + "\nThe numbers are in the reading's notes; send the Full pull as usual." : "")); if (nx != 0) rb.setNeutralButton(nx == LabQuick.GATE ? "Gate (next)" : "Next run", (x, y) -> routeStart(nx)); }
                    rb.show();
                } catch (Throwable ignored) { }
            } });
        } }, "sim-direct-analyse").start();
    }

    // ------------------------------------------------------------------ 0.69.0: QUICK TICKS (LabQuick)
    private String gateAtStart = "UNGATED";
    // 0.105.0: the meter run (LabOneSheet)
    private LabOneSheet oneSheet;
    private LabOneSheet one() { if (oneSheet == null) oneSheet = new LabOneSheet(p, a, this); return oneSheet; }
    // 0.127.0: the weekend runs (ScaleRunsSheet)
    private ScaleRunsSheet scaleSheet;
    private ScaleRunsSheet scale() { if (scaleSheet == null) scaleSheet = new ScaleRunsSheet(p, a, this); return scaleSheet; }
    /** Starts a reading for ScaleRunsSheet (mode 'Y', 'Z' or 'X'); nothing is played by this phone. */
    void startScale(char m, long ms) { if (p.isRunning()) { a.toast("A reading is running."); return; } oldPhone = false; internalAudio = false; dtrack = null; start(m, ms); }
    /** "PASS" or "CHECK" when the rig gate passed in the last 4 hours, else "". */
    String gateFor(char m) { return gateStateFor(m); }
    void startGate() { startQuickGate(LabQuick.GATE); }
    /** Starts the meter run as an old-phone run; gated = "PASS", "CHECK" or "UNGATED". */
    void startOne(String gated) { if (p.isRunning()) { a.toast("A reading is running."); return; } try { oldPhone = true; internalAudio = false; dtrack = SimDirect.track(LabQuick.ONE); gateAtStart = gated; start(LabQuick.ONE, LabQuick.planMs(LabQuick.ONE)); } catch (Throwable e) { a.toast("The run could not start: " + e.getClass().getSimpleName()); } }
    private static final long GATE_FRESH_MS = 4L * 3600_000L;

    private SimDirect.Result quickResult(char m, List<byte[]> fr, double vfs) {
        double app = ProAnalysis.uv();
        if (m == LabQuick.ONE) return one().analyse(fr, gateAtStart);      // 0.105.0
        if (LabQuick.isGate(m)) return LabQuick.analyseGate(m, fr, app);
        if (m == LabQuick.C3) return LabQuick.analyseLift(fr, app);
        return LabQuick.analyseTest(m, fr, vfs, app);
    }

    /** Stores the result of one quick test (prefs labq_<ID>) and puts the three boxes under its card. */
    private void storeQuick(char m, SimDirect.Result R) {
        String gated = LabQuick.isGate(m) ? "GATE" : gateAtStart; R.notes.put("labq_gated", gated);
        String first = R.card.isEmpty() ? "" : R.card.get(0); if (first.length() > 120) first = first.substring(0, 120); R.notes.put("labq_line", first.replace(';', ',').replace('=', ' '));
        ctl().edit().putString("labq_" + LabQuick.id(m), LabQuick.encode(R.notes, System.currentTimeMillis(), gated)).apply();
        if (m == LabQuick.ONE) one().stored();      // 0.105.0: the board and the other copies
        if (!LabQuick.isGate(m) && m != LabQuick.FRQ2 && m != LabQuick.AMP && m != LabQuick.ONE) { LabQuick.Tick[] tk = LabQuick.ticks(quickStore(), ProAnalysis.uv()); R.card.add(tickText(tk)); }
    }
    private static String tickText(LabQuick.Tick[] tk) {
        StringBuilder sb = new StringBuilder("THE BOXES NOW:");
        for (LabQuick.Tick t : tk) sb.append("\n").append(t.state == 2 ? "\u25cf " : t.state == 1 ? "\u25d0 " : "\u25cb ").append(t.name).append(": ").append(t.line);
        return sb.toString();
    }
    private java.util.Map<String, java.util.Map<String, String>> quickStore() {
        java.util.Map<String, java.util.Map<String, String>> m = new java.util.LinkedHashMap<>();
        for (char c : LabQuick.TESTS) m.put(LabQuick.id(c), LabQuick.decodeStore(ctl().getString("labq_" + LabQuick.id(c), "")));
        return m;
    }
    private java.util.Map<String, String> gateStored(char variant) { return LabQuick.decodeStore(ctl().getString("labq_" + LabQuick.id(variant), "")); }
    private static boolean fresh(java.util.Map<String, String> g) { try { return System.currentTimeMillis() - Long.parseLong(g.get("ts")) < GATE_FRESH_MS; } catch (Throwable e) { return false; } }
    /** "PASS" or "CHECK" when the gate for this test passed in the last 4 hours (the plugged-in gate for the audio tests; any gate for the lift test), else "". */
    private String gateStateFor(char m) {
        java.util.Map<String, String> k = gateStored(LabQuick.GATE), pp = gateStored(LabQuick.ISO1);
        String sk = k.get("state"), sp = pp.get("state");
        if (fresh(k) && ("PASS".equals(sk) || "CHECK".equals(sk))) return sk;
        if (m == LabQuick.C3 && fresh(pp) && ("PASS".equals(sp) || "CHECK".equals(sp))) return sp;
        return "";
    }
    private String gateLine() {
        java.util.Map<String, String> k = gateStored(LabQuick.GATE); String st = k.get("state");
        if (st == null) return "Not run yet. Cable plugged into the old phone, no sound, 45 s. Every tone test needs it first.";
        long ts = 0; try { ts = Long.parseLong(k.get("ts")); } catch (Throwable ignored) { }
        String why = k.get("why"); return st + (ts > 0 ? " (" + new java.text.SimpleDateFormat("d MMM HH:mm", Locale.UK).format(new java.util.Date(ts)) + (fresh(k) ? "" : ", older than 4 h: run it again") + ")" : "") + (why != null && !why.isEmpty() && !"PASS".equals(st) ? ": " + why : "");
    }
    private String quickLast(char m) {
        java.util.Map<String, String> k = LabQuick.decodeStore(ctl().getString("labq_" + LabQuick.id(m), "")); if (k.isEmpty()) return "Not done yet.";
        long ts = 0; try { ts = Long.parseLong(k.get("ts")); } catch (Throwable ignored) { }
        String g = k.get("gated"); String line = k.get("line"); return "Last: " + (line == null ? "" : line) + (ts > 0 ? "  (" + new java.text.SimpleDateFormat("d MMM HH:mm", Locale.UK).format(new java.util.Date(ts)) + ")" : "") + (g != null && !LabQuick.gatedOk(k) ? "  [no passed gate: not counted]" : "");
    }
    private static String mmss(long ms) { return (ms / 60000) + ":" + String.format(Locale.UK, "%02d", (int) (ms / 1000 % 60)); }

    // ---- 0.71.2: the ROUTE: four short runs, no meter number
    private static final char[] ROUTE = { LabQuick.GATE, LabQuick.L1, LabQuick.G3, LabQuick.C2 };
    private boolean routeDone(char m) {
        if (m == LabQuick.GATE) return !gateStateFor(LabQuick.L1).isEmpty();
        java.util.Map<String, String> k = LabQuick.decodeStore(ctl().getString("labq_" + LabQuick.id(m), ""));
        int v = 0; try { v = Integer.parseInt(k.get("valid")); } catch (Throwable ignored) { }
        return !k.isEmpty() && LabQuick.gatedOk(k) && v > 0;
    }
    /** The run to do next (0 when the three tone runs are all done). The gate comes first when a tone run is left and the gate has not passed in the last 4 hours. */
    private char routeNext() {
        boolean left = false; for (int i = 1; i < ROUTE.length; i++) if (!routeDone(ROUTE[i])) left = true;
        if (!left) return 0;
        if (!routeDone(LabQuick.GATE)) return LabQuick.GATE;
        for (int i = 1; i < ROUTE.length; i++) if (!routeDone(ROUTE[i])) return ROUTE[i];
        return 0;
    }
    private void routeStart(char m) { if (m == LabQuick.GATE) startQuickGate(LabQuick.GATE); else startQuick(m); }
    private static String routeNextLine(char nx) {
        if (nx == 0) return "All four runs are done. The boxes below show what ticked. If CORNER stays open, run C1 and C3 under ALL TESTS.";
        for (int i = 0; i < ROUTE.length; i++) if (ROUTE[i] == nx) return "NEXT: run " + (i + 1) + " of 4, " + LabQuick.title(nx) + ", " + mmss(LabQuick.planMs(nx)) + ".";
        return "";
    }
    private static String routeWhat(char m) {
        return m == LabQuick.GATE ? "No sound. Cable plugged into the old phone, nothing playing. 45 s of keeping still; it must give an ordinary ECG."
            : m == LabQuick.L1 ? "Two quiet 10 Hz levels. File LabQ_L1.wav on the old phone."
            : m == LabQuick.G3 ? "10 Hz at a third, higher level. File LabQ_G3.wav. No meter number needed."
            : "1 Hz then 0.5 Hz. File LabQ_C2.wav.";
    }

    private void quickBlock(LinearLayout box, final Dialog[] d) {
        long tot = 0; for (char m : ROUTE) tot += LabQuick.planMs(m);
        TextView qh = p.t("QUICK TICKS: 4 SHORT RUNS, NO METER", 11, 0xFF6EC3FF, 600); qh.setLetterSpacing(0.12f); box.addView(qh, p.lp(-1, -2, 14));
        TextView qi = p.t("Do the four runs in order, " + mmss(tot) + " of reading in all; you can split them over days (the gate must have passed in the last 4 hours before a tone run). Before each run the app lists exactly what to do. After the last run the LADDER box and, if the gain at 0.5 Hz is 0.95 or more, the CORNER box tick. GAIN is parked: it needs an AC millivolt meter and the DT832 has none (as far as known). Nothing is applied to the app.", 12, HealthViews.MUT, 400);
        qi.setLineSpacing(0, 1.2f); box.addView(qi, p.lp(-1, -2, 4));
        guideRow(box, "0   Save the quick sounds", "Once: ten WAV files (LabQ_*, about 55 MB) go to Download/sim. Copy them to the old phone. LabQ_FRQ2 and LabQ_AMP are new in 0.100.0.", doneText("Q"), "Save", () -> { d[0].dismiss(); exportQuick(); });
        TextView nl = p.t(routeNextLine(routeNext()), 12, 0xFFF2B84B, 600); nl.setLineSpacing(0, 1.2f); box.addView(nl, p.lp(-1, -2, 10));
        for (int i = 0; i < ROUTE.length; i++) {
            final char m = ROUTE[i]; boolean dn = routeDone(m);
            String last = m == LabQuick.GATE ? gateLine() : quickLast(m);
            guideRow(box, (dn ? "\u25cf  " : "\u25cb  ") + (i + 1) + "   " + (m == LabQuick.GATE ? "Rig gate" : LabQuick.title(m)) + "  \u00b7  " + mmss(LabQuick.planMs(m)), routeWhat(m), last, "Start", () -> { d[0].dismiss(); routeStart(m); });
        }
        TextView ah = p.t("THE BOXES", 11, 0xFF6EC3FF, 600); ah.setLetterSpacing(0.12f); box.addView(ah, p.lp(-1, -2, 14));
        LabQuick.Tick[] tk = LabQuick.ticks(quickStore(), ProAnalysis.uv());
        tickRow(box, tk[2], "LADDER: linearity", new char[] { LabQuick.L1, LabQuick.G3, LabQuick.L2 }, d);
        tickRow(box, tk[1], "CORNER: high-pass", new char[] { LabQuick.C1, LabQuick.C2, LabQuick.C3 }, d);
        tickRow(box, tk[0], "GAIN: uV per count (parked)", new char[] { LabQuick.G1, LabQuick.G2, LabQuick.G3, LabQuick.L1, LabQuick.L2 }, d);
        String iso = LabQuick.isolationText(gateStored(LabQuick.GATE).get("state"), gateStored(LabQuick.ISO1).get("state"), gateStored(LabQuick.ISO3).get("state"));
        guideRow(box, "Response runs (new in 0.100.0)", "FRQ2: gain of eleven blocks, 0.2 to 5 Hz. AMP: does the +3 % at 4-5 Hz follow amplitude or frequency. Each about 2.5 minutes, scored on the phone; they tick no box.", "", "Open", () -> { d[0].dismiss(); testsSheet("Response runs", new char[] { LabQuick.FRQ2, LabQuick.AMP }); });
        guideRow(box, "Gate options", "Only if the gate fails: isolation 1 (cable not plugged in) and isolation 3 (with the lead-in tone).", iso, "Open", () -> { d[0].dismiss(); gateSheet(); });
    }

    private void tickRow(LinearLayout box, LabQuick.Tick t, String title, final char[] ids, final Dialog[] d) {
        guideRow(box, (t.state == 2 ? "\u25cf  " : t.state == 1 ? "\u25d0  " : "\u25cb  ") + title, t.line, t.state == 2 ? "Ticked" : t.state == 1 ? "Partly" : "Not done", "Tests", () -> { d[0].dismiss(); testsSheet(title, ids); });
    }

    private void testsSheet(String title, final char[] ids) {
        LinearLayout box = new LinearLayout(a); box.setOrientation(LinearLayout.VERTICAL);
        box.addView(p.t("Each test is a short reading of its own. Wiring as in the rig gate. Tests with a sound: old phone volume at maximum, effects off, the LabQ file ready at 0:00; tap Start, then PLAY on the old phone within the first 8 seconds.", 12, HealthViews.MUT, 400));
        final Dialog[] d2 = new Dialog[1];
        for (final char m : ids) {
            String what = m == LabQuick.G1 ? "10 Hz at -54 dBFS, 15 s. K in uV per count." : m == LabQuick.G2 ? "20 Hz at -54 dBFS, 15 s. K at a second frequency." : m == LabQuick.G3 ? "10 Hz at -48 dBFS, 15 s. K at a second level, and a third ladder level." : m == LabQuick.C1 ? "5 Hz then 2 Hz. Gain against the 10 Hz lead-in: a bound on the corner." : m == LabQuick.C2 ? "1 Hz then 0.5 Hz. Gain 0.95 or more at 0.5 Hz ticks the box." : m == LabQuick.L1 ? "-66 and -54 dBFS, 6 s each." : m == LabQuick.L2 ? "-60 and -48 dBFS, 6 s each." : m == LabQuick.FRQ2 ? "Eleven blocks, 0.2 to 5 Hz, about 2.5 minutes. Gain of every block against the reference blocks, and the 5 Hz half-against-full ladder. Louder than the other runs (up to 30 mV at 0.2 Hz, as LabQ_FRQ.wav): only in the rig wiring, volume at maximum. Keep the arm on the table, still." : m == LabQuick.AMP ? "Fifteen blocks, 1 to 8 Hz at several amplitudes, about 2.5 minutes. Shows whether the +3 % at 4-5 Hz follows amplitude, frequency or both. Up to 8.5 mV, louder than the other runs: only in the rig wiring, volume at maximum. Keep the arm on the table, still." : "No sound. Lift the finger off the foil three times as the cue says; the recovery after each is fitted.";
            guideRow(box, LabQuick.title(m) + "  \u00b7  " + mmss(LabQuick.planMs(m)), what + (LabQuick.audio(m) ? " File " + LabQuick.file(m) + "." : ""), quickLast(m), "Start", () -> { d2[0].dismiss(); startQuick(m); });
        }
        d2[0] = p.sheet(title, box); d2[0].show();
    }

    private void gateSheet() {
        LinearLayout box = new LinearLayout(a); box.setOrientation(LinearLayout.VERTICAL);
        String iso = LabQuick.isolationText(gateStored(LabQuick.GATE).get("state"), gateStored(LabQuick.ISO1).get("state"), gateStored(LabQuick.ISO3).get("state"));
        box.addView(p.t("The gate says whether the strap gives an ordinary ECG in the wiring the tone tests use: leads on in 95 % or more, 50 Hz pick-up 7 uV or less, at most one fast-recovery run, the strap's verdict 1 and its heart rate within 3 bpm of ours. " + iso, 12, HealthViews.MUT, 400));
        final Dialog[] d2 = new Dialog[1];
        guideRow(box, "Rig gate", "Cable tip on one clasp contact, sleeve on the foil on the LEFT index fingertip, strap snug on the left wrist, cable PLUGGED INTO the old phone, old phone silent. 45 s, keep still.", "Last: " + gateLine(), "Start", () -> { d2[0].dismiss(); startQuickGate(LabQuick.GATE); });
        guideRow(box, "Isolation 1: not plugged in", "Only if the gate failed. Same wiring, cable NOT plugged into the old phone. 45 s.", "", "Start", () -> { d2[0].dismiss(); startQuickGate(LabQuick.ISO1); });
        guideRow(box, "Isolation 3: with the tone", "After the gate passed. Plugged in, play LabQ_GATE_tone.wav (10 Hz) on the old phone: the ECG must survive the tone. About 1 minute.", "", "Start", () -> { d2[0].dismiss(); startQuickGate(LabQuick.ISO3); });
        d2[0] = p.sheet("Rig gate", box); d2[0].show();
    }

    private void startQuickGate(final char m) {
        if (p.isRunning()) { a.toast("A reading is running."); return; }
        String wire = m == LabQuick.ISO1 ? "Cable on the strap contacts and the foil, NOT plugged into the old phone." : m == LabQuick.ISO3 ? "Cable plugged into the old phone, volume at maximum, LabQ_GATE_tone.wav ready at 0:00." : "Cable plugged into the old phone, which stays silent (nothing playing).";
        new android.app.AlertDialog.Builder(a).setTitle(LabQuick.title(m))
            .setMessage("1. Strap snug on your LEFT wrist.\n2. Foil on your LEFT index fingertip; cable sleeve on the foil.\n3. Cable tip on one clasp contact (bare metal, CLIPPED on, not taped).\n4. " + wire + "\n5. Tap Start" + (m == LabQuick.ISO3 ? ", then within 8 seconds press PLAY on the old phone and take your hands off.\n6. " : ".\n6. ") + "Keep still, do not talk, do not touch the wiring. The reading takes " + mmss(LabQuick.planMs(m)) + ".")
            .setPositiveButton("Start", (x, y) -> { try { oldPhone = LabQuick.audio(m); internalAudio = false; dtrack = SimDirect.track(m); gateAtStart = "GATE"; start(m, LabQuick.planMs(m)); } catch (Throwable e) { a.toast("The run could not start: " + e.getClass().getSimpleName()); } })
            .setNegativeButton("Cancel", null).show();
    }

    private void startQuick(final char m) {
        if (p.isRunning()) { a.toast("A reading is running."); return; }
        final String gs = gateStateFor(m);
        if (gs.isEmpty()) {
            new android.app.AlertDialog.Builder(a).setTitle("The rig gate has not passed")
                .setMessage("A tone test only counts after a silent 45 s reading in this wiring has given an ordinary ECG (in the last 4 hours). Run the gate first, or run this test anyway: it is then stored as not counted and ticks nothing.")
                .setPositiveButton("Run the gate", (x, y) -> startQuickGate(LabQuick.GATE))
                .setNeutralButton("Run anyway (not counted)", (x, y) -> proceedQuick(m, "UNGATED"))
                .setNegativeButton("Cancel", null).show();
        } else proceedQuick(m, gs);
    }

    private void proceedQuick(final char m, final String gated) {
        final boolean snd = LabQuick.audio(m); final boolean needMeter = (m == LabQuick.G1 || m == LabQuick.G2 || m == LabQuick.G3) && Double.isNaN(vfsPkMv());
        String msg = snd ? "1. Strap snug on your LEFT wrist.\n2. Foil on your LEFT index fingertip; cable sleeve on the foil.\n3. Cable tip on one clasp contact (bare metal, CLIPPED on, not taped).\n4. Cable PLUGGED INTO the old phone. Old phone: volume at maximum, effects off, " + LabQuick.file(m) + " ready at 0:00, paused.\n5. Tap Start below.\n6. Within 8 seconds press PLAY on the old phone, then take your hands off.\n7. Keep still until the app says it is done. The reading takes " + mmss(LabQuick.planMs(m)) + "."
            : "No old phone.\n1. Strap snug on your LEFT wrist.\n2. Foil flat on a towel or table, cable sleeve clip on its tab. Rest your LEFT index fingertip on the foil.\n3. Cable tip on one clasp contact (CLIPPED on).\n4. Tap Start. Keep the fingertip on the foil, still.\n5. When the cue says LIFT, lift the finger clear of the foil for 10 s, then touch it again and keep still for 20 s. Three times.\n6. The reading takes " + mmss(LabQuick.planMs(m)) + ".";
        if (needMeter) msg += "\n\nNo meter number is needed: this run counts for the LADDER box. K in uV per count stays parked.";
        if (gated.equals("UNGATED")) msg += "\n\nThis run is NOT counted (no passed gate).";
        new android.app.AlertDialog.Builder(a).setTitle(LabQuick.title(m)).setMessage(msg)
            .setPositiveButton("Start", (x, y) -> { try { oldPhone = snd; internalAudio = false; dtrack = SimDirect.track(m); gateAtStart = gated; start(m, LabQuick.planMs(m)); } catch (Throwable e) { a.toast("The run could not start: " + e.getClass().getSimpleName()); } })
            .setNegativeButton("Cancel", null).show();
    }

    /** Writes the eight quick sound files to Download/sim (16-bit mono 48 kHz, as the other Lab S files). */
    void exportQuick() {
        a.toast("Saving the quick sounds (about 20 s)...");
        new Thread(new Runnable() { @Override public void run() {
            String msg; int ok = 0; char[] modes = { LabQuick.G1, LabQuick.G2, LabQuick.G3, LabQuick.C1, LabQuick.C2, LabQuick.L1, LabQuick.L2, LabQuick.ISO3, LabQuick.FRQ2, LabQuick.AMP };      // 0.100.0: FRQ2 and AMP
            try {
                for (char m : modes) {
                    String name = LabQuick.file(m); long n = (long) Math.round(LabParts.seconds(m) * SR);
                    ContentValues cv = new ContentValues(); cv.put(MediaStore.MediaColumns.DISPLAY_NAME, name); cv.put(MediaStore.MediaColumns.MIME_TYPE, "audio/wav"); cv.put(MediaStore.MediaColumns.RELATIVE_PATH, "Download/sim/"); cv.put(MediaStore.MediaColumns.IS_PENDING, 1);
                    Uri u = a.getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
                    try (OutputStream o = a.getContentResolver().openOutputStream(u)) {
                        o.write(LabParts.wavHeader(n)); java.util.Random rng = new java.util.Random(7); int chunk = SR / 2; byte[] buf = new byte[2 * chunk];
                        for (long i = 0; i < n; i += chunk) { int k = (int) Math.min(chunk, n - i); LabParts.pcm(m, buf, k, i, rng); o.write(buf, 0, 2 * k); }
                    }
                    ContentValues done = new ContentValues(); done.put(MediaStore.MediaColumns.IS_PENDING, 0); a.getContentResolver().update(u, done, null, null); ok++;
                }
                rememberStep("Q", ok + " files in Download/sim");
                msg = "Saved " + ok + " files in Download/sim (LabQ_G1 to LabQ_L2, LabQ_GATE_tone, LabQ_FRQ2 and LabQ_AMP). Copy them to the old phone.";
            } catch (Throwable e) { msg = "The sounds could not be saved (" + ok + " of 10 done): " + e.getClass().getSimpleName(); }
            final String fm = msg; a.runOnUiThread(() -> a.toast(fm));
        } }, "sim-quick-wav").start();
    }

    // ------------------------------------------------------------------ WAV for the old phone
    void exportWav() {
        new Thread(new Runnable() { @Override public void run() {
            String msg;
            try {
                byte[] w = SimLadder.wav(SR);
                ContentValues cv = new ContentValues(); cv.put(MediaStore.MediaColumns.DISPLAY_NAME, WAV_NAME); cv.put(MediaStore.MediaColumns.MIME_TYPE, "audio/wav"); cv.put(MediaStore.MediaColumns.RELATIVE_PATH, "Download/sim/"); cv.put(MediaStore.MediaColumns.IS_PENDING, 1);
                Uri u = a.getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
                try (OutputStream o = a.getContentResolver().openOutputStream(u)) { o.write(w); }
                ContentValues done = new ContentValues(); done.put(MediaStore.MediaColumns.IS_PENDING, 0); a.getContentResolver().update(u, done, null, null);
                msg = "Saved Download/sim/" + WAV_NAME + " (2:48, 48 kHz). Copy it to the old phone; play it at full volume.";
            } catch (Throwable e) { msg = "The WAV could not be saved: " + e.getClass().getSimpleName(); }
            final String fm = msg; a.runOnUiThread(() -> a.toast(fm));
        } }, "sim-wav").start();
    }
    // 0.146.0 BATTERY begin
    // ------------------------------------------------------------------ 0.146.0: the ECG research battery (BatteryRunner drives it; copy A only)
    private volatile EcgDesigns.Signal batSig; private SimDirect.Track batTrack; private boolean batPlays, batFallback; private String batWav = "";
    private volatile BatteryRunner.Stamps batStamps; private final List<double[]> stampRaw = new java.util.ArrayList<>(); private volatile boolean trimmed;

    /** The chooser row: what the battery is and where it stands. */
    private void batteryRow(LinearLayout box, final Dialog[] d) {
        if (BuildConfig.COPY_H || !BatteryRunner.allowed()) return;
        TextView bh = p.t("ECG RESEARCH BATTERY", 11, 0xFF6EC3FF, 600); bh.setLetterSpacing(0.12f); box.addView(bh, p.lp(-1, -2, 4));
        guideRow(box, "Open the battery", "Seven sessions of known heartbeats played into the strap (and body readings), each scored against the strap's own 118 / 119 and its per-second bytes; every reading narrows the open decode rules. Read-only toward the strap: ordinary readings only.", BatterySheet.statusLine(), "Open", () -> { d[0].dismiss(); new BatterySheet(p, a, this).open(); });
    }
    /** True when this phone lists a wired or USB audio output (the battery's play mode). */
    boolean wiredOut() { return hasWiredOut(); }
    /** FIX146 (review R2): the same check from a Context (BatteryRunner.Host.audioOut, no sheet needed). */
    static boolean wiredOut(android.content.Context c) {
        try {
            AudioManager am = (AudioManager) c.getSystemService(android.content.Context.AUDIO_SERVICE);
            for (AudioDeviceInfo i : am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)) { int t = i.getType(); if (t == AudioDeviceInfo.TYPE_WIRED_HEADSET || t == AudioDeviceInfo.TYPE_WIRED_HEADPHONES || t == AudioDeviceInfo.TYPE_USB_HEADSET || t == AudioDeviceInfo.TYPE_USB_DEVICE || t == AudioDeviceInfo.TYPE_USB_ACCESSORY || t == AudioDeviceInfo.TYPE_LINE_ANALOG) return true; }
        } catch (Throwable ignored) { }
        return false;
    }

    /** BatteryRunner.Host.startSimReading goes here: one free reading of planMs in battery mode. This phone plays the design when asked and it has a wired / USB output;
     *  asked but no output: the step's WAV is saved to Download/sim and the cue says play it on the rig phone (ECGV: hasWiredOut is the caller's check). false = not started. */
    boolean startBattery(EcgBattery.Step st, EcgDesigns.Design d, long planMs, boolean thisPhonePlays) {
        if (BuildConfig.COPY_H || !BatteryRunner.allowed() || p.isRunning() || d == null) return false;
        playGen++; if (mode == 'M') stopAudio();
        batSig = d.audio ? new EcgDesigns.Signal(d) : null; batFallback = false; batWav = st == null ? "" : BatteryRunner.wavName(st, d);
        batPlays = thisPhonePlays && batSig != null && hasWiredOut();
        if (thisPhonePlays && batSig != null && !batPlays) { batFallback = true; final String nm = batWav; final EcgDesigns.Signal sg = batSig; new Thread(() -> saveStepWav(nm, sg), "battery-wav-1").start(); }
        batTrack = new SimDirect.Track(); batTrack.mode = BatteryRunner.MODE; batTrack.seconds = batSig == null ? 0 : batSig.playSamples() / (double) SR;
        oldPhone = batSig != null && !batPlays; internalAudio = batPlays; dtrack = null; batStamps = null; trimmed = false;
        start(BatteryRunner.MODE, planMs);
        return active;
    }

    private boolean batTick(long elMs) {
        if (batPlays && track == null && !stopAudio && batSig != null && batTrack != null && elMs >= (long) (EcgBattery.AUDIO_AT_S * 1000)) playDirect(batTrack, true);
        boolean stop = BatteryRunner.get().onTick(elMs, startMs);
        if (batFallback && elMs < 8000) p.simCue("No wired or USB-C audio output on this phone: PLAY " + batWav + " (saved in Download/sim) on the rig phone now.");
        return stop;
    }

    private void batFinished(long startSec, File dir) {
        BatteryRunner.Stamps st = batStamps; EcgDesigns.Signal sg = batSig;
        if (st != null) { if (sg != null) st.off48 = sg.off48; fitStamps(st, startSec); }
        batSig = null; batTrack = null; batPlays = false;
        BatteryRunner.get().onReadingEnd(startSec, dir, st);
    }

    /** C5: the time stamps of the reading's playback start again. */
    private void stampReset() { synchronized (stampRaw) { stampRaw.clear(); } batStamps = new BatteryRunner.Stamps(); trimmed = false; }

    /** C5: one AudioTrack.getTimestamp (every write, about every 100 ms): frame position, its nanoTime and the wall clock at that nanoTime. The first one of a battery reading
     *  sets the lead trim (BatteryRunner.leadTrim) while the design's silence is still ahead. */
    private void stampPoll(AudioTrack t, EcgDesigns.Signal bat, long written) {
        try {
            android.media.AudioTimestamp ts = new android.media.AudioTimestamp();
            if (!t.getTimestamp(ts) || ts.framePosition <= 0) return;
            long nowNs = System.nanoTime(), wall = System.currentTimeMillis();
            double wallAt = wall - (nowNs - ts.nanoTime) / 1e6, frame0Wall = wallAt - ts.framePosition * 1000.0 / SR;
            double[] lf = FrameMonitor.lastLive16();
            synchronized (stampRaw) { if (stampRaw.size() < 4000) stampRaw.add(new double[] { ts.framePosition, ts.nanoTime, wallAt, lf == null ? Double.NaN : lf[0], lf == null ? Double.NaN : lf[1] }); }
            if (bat != null && !trimmed) { trimmed = true; double el0 = (frame0Wall - startMs) / 1000.0; long off = BatteryRunner.get().leadTrim(el0, bat.silenceLeftS(written)); if (off != 0) bat.off48 = off; }
        } catch (Throwable ignored) { }
    }

    /** C5: the stamps fitted (least squares nanoTime on frame position): nanoTime and reading second of audio sample 0, the sample clock in ppm, the strap clock at sample 0. */
    private void fitStamps(BatteryRunner.Stamps st, long startSec) {
        List<double[]> r; synchronized (stampRaw) { r = new java.util.ArrayList<>(stampRaw); }
        st.n = r.size(); if (r.isEmpty()) return;
        double sx = 0, sy = 0, sxx = 0, sxy = 0; for (double[] v : r) { sx += v[0]; sy += v[1]; sxx += v[0] * v[0]; sxy += v[0] * v[1]; }
        int n = r.size(); double den = n * sxx - sx * sx, b = n >= 3 && den != 0 ? (n * sxy - sx * sy) / den : 1e9 / SR, a = (sy - b * sx) / n;
        double[] off = new double[n]; for (int i = 0; i < n; i++) off[i] = r.get(i)[2] - r.get(i)[1] / 1e6;      // wall ms minus nano ms
        java.util.Arrays.sort(off); double w0 = off[n / 2], wall0 = w0 + a / 1e6;
        st.tsNs = Math.round(a); st.elAudio0S = (wall0 - startMs) / 1000.0; st.ppm = n >= 3 ? (1e9 / SR / b - 1) * 1e6 : Double.NaN;
        double[] last = r.get(n - 1); if (!Double.isNaN(last[3])) st.strapS = last[4] + (wall0 - last[3]) / 1000.0;
        for (int i = 0; i < n; i++) { double[] v = r.get(i); st.rows.append(startSec).append(",STAMP,").append(i).append(',').append(String.format(Locale.US, "%.0f", v[0])).append(',').append(String.format(Locale.US, "%.0f", v[1])).append(',').append(String.format(Locale.US, "%.3f", v[2])).append(",,\n"); }
    }

    /** Saves one step's WAV (16-bit mono 48 kHz, gen.to_wav's dither) to Download/sim; false on failure. Runs on the caller's thread. */
    boolean saveStepWav(String name, EcgDesigns.Signal sg) {
        try {
            long n = sg.playSamples(); Uri u = newDownload(name, "audio/wav");
            try (OutputStream o = a.getContentResolver().openOutputStream(u)) {
                o.write(LabParts.wavHeader(n)); java.util.Random rng = new java.util.Random(7); int chunk = SR / 2; byte[] buf = new byte[2 * chunk];
                for (long i = 0; i < n; i += chunk) { int k = (int) Math.min(chunk, n - i); EcgDesigns.pcm16(sg, buf, k, i, rng); o.write(buf, 0, 2 * k); }
            }
            finishDownload(u); return true;
        } catch (Throwable e) { return false; }
    }

    /** The rig phone's files of a session: one WAV per fixed step (Bat_S<k>_<nn>_<design>.wav) and Bat_S<k>_truth.csv, in Download/sim; then done on the UI thread. */
    void saveBatteryWavs(final int session, final Runnable done) {
        a.toast("Saving the battery sounds (about a minute)...");
        new Thread(new Runnable() { @Override public void run() {
            String msg; int ok = 0; List<EcgBattery.Step> steps = BatteryRunner.wavSteps(EcgBattery.session(session));
            try {
                StringBuilder truth = new StringBuilder("file,design,beat,track_s,file_s,amp\n");
                for (EcgBattery.Step st : steps) {
                    EcgDesigns.Design d = EcgDesigns.get(st.designId).copy(); d.playS = EcgBattery.playS(st, d); String name = BatteryRunner.wavName(st, d);
                    if (saveStepWav(name, new EcgDesigns.Signal(d))) ok++;
                    for (int i = 0; i < d.bt.length; i++) truth.append(name).append(',').append(d.id).append(',').append(i).append(',').append(String.format(Locale.US, "%.6f,%.6f,%.4f", d.bt[i], d.bt[i] + EcgDesigns.LEAD_S, d.amp(i))).append('\n');
                }
                writeText(String.format(Locale.US, "Bat_S%d_truth.csv", session), truth.toString());
                msg = "Saved " + ok + " of " + steps.size() + " battery sounds and the truth file in Download/sim. Copy them to the rig phone.";
            } catch (Throwable e) { msg = "The battery sounds could not be saved (" + ok + " done): " + e.getClass().getSimpleName(); }
            final String fm = msg; a.runOnUiThread(() -> { a.toast(fm); if (done != null) done.run(); });
        } }, "battery-wav").start();
    }
    // 0.146.0 BATTERY end
}
