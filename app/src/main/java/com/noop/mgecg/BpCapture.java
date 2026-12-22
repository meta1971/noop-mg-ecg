package com.noop.mgecg;

// FILE VERSION 0.149.0 (21 Dec 2026): (P) P5 (BPPAT item 6): the export's pulse arrival is the FOOT of the pulse rise (ProDetect.Pat.footMedianMs / footSdMs, the Pro PDF's first figure, after its polarity fix) in new columns pat_foot_ms / pat_foot_sd_ms, so old peak values (pulse_arrival_median_ms, from the inverted light) are never mixed with them. Research only, not a blood-pressure value.
// FILE VERSION 0.104.0 (1 Dec 2026, review fixes): after() does not ask, and the sheet does not tag a reading "after", later than 20 minutes after the ECG's start (BpLog.afterDue); the report's cuff line is refreshed off the main thread.
// FILE VERSION 0.104.0 (1 Dec 2026): a cuff reading is offered before and after every ECG (before(), after(); switch cuff_offer in labrador_ecg_control, default on). A reading typed through these two questions carries two more columns at the END of its row in bp_captures.csv: ecg_start_unix (the phone-clock start second of the ECG; 0 = the ECG never started) and phase (before / after).
// Rows without the two columns are read and written as before (parse(), line()); the export gains the same two columns at its end.
// FILE VERSION 0.98.0 (28 Nov 2026): show() takes a callback and a preset note (the Today / ECG-tab card and the 12-lead session use it); saveQuick() puts a cuff reading typed on the live ECG screen into this log too. 0.26.0 (31 Oct 2026): blood pressure RESEARCH capture. You enter a cuff reading; the app stores it with the time, and the
// export pairs each one with what the strap recorded around it (per-second heart rate, optical beat intervals, skin temperature, motion)
// and, when an ECG reading covers that moment, the ECG figures and the pulse arrival time. Kept apart from every health figure in the app.
// Research only: no blood pressure is estimated or shown from the strap.

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.net.Uri;
import android.provider.MediaStore;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.OutputStream;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

final class BpCapture {
    private BpCapture() {}
    static final String FILE = "bp_captures.csv";

    static final class Cap { long ms; int sys, dia, pulse; String note = ""; long ecgSec; String phase = ""; }      // 0.104.0: ecgSec / phase = the ECG this reading was asked for ("" = not asked for one)

    /** 0.104.0: one row of bp_captures.csv: ms,sys,dia,pulse,note and, for a reading asked for before or after an ECG, ,ecg_start_unix,phase at the end. Null when the line is not a reading. A row without the two columns reads exactly as it did before 0.104.0. */
    static Cap parse(String ln) {
        if (ln == null) return null;
        String[] c = ln.split(",", -1); if (c.length < 4) return null;
        try {
            Cap k = new Cap(); k.ms = Long.parseLong(c[0]); k.sys = Integer.parseInt(c[1]); k.dia = Integer.parseInt(c[2]); k.pulse = Integer.parseInt(c[3]);
            int end = c.length;
            if (c.length >= 7 && BpLog.isPhase(c[c.length - 1].trim())) { try { k.ecgSec = Long.parseLong(c[c.length - 2].trim()); k.phase = c[c.length - 1].trim(); end = c.length - 2; } catch (NumberFormatException ignored) { } }
            StringBuilder n = new StringBuilder(); for (int i = 4; i < end; i++) { if (i > 4) n.append(','); n.append(c[i]); }
            k.note = n.toString();
            return k;
        } catch (NumberFormatException e) { return null; }
    }

    static String line(Cap k) {
        String s = k.ms + "," + k.sys + "," + k.dia + "," + k.pulse + "," + (k.note == null ? "" : k.note.replace(',', ';').replace('\n', ' '));
        return BpLog.isPhase(k.phase) ? s + "," + k.ecgSec + "," + k.phase : s;
    }

    /** 0.104.0: the "before" reading typed at the question gets the start second of the ECG that then started (its row is rewritten through a temporary file; every other row stays as it is). */
    static boolean tagBefore(File dir, long capMs, long ecgSec) {
        File f = new File(dir, FILE); if (!f.exists()) return false;
        try {
            List<String> rows = new ArrayList<>(); boolean hit = false;
            try (BufferedReader br = new BufferedReader(new FileReader(f))) { String ln; while ((ln = br.readLine()) != null) { Cap k = hit ? null : parse(ln); if (k != null && k.ms == capMs && "before".equals(k.phase) && k.ecgSec == 0L) { k.ecgSec = ecgSec; ln = line(k); hit = true; } rows.add(ln); } }
            if (!hit) return false;
            File tmp = new File(dir, FILE + ".tmp");
            try (FileWriter w = new FileWriter(tmp, false)) { for (String s : rows) w.write(s + "\n"); }
            return tmp.renameTo(f);
        } catch (Exception e) { return false; }
    }

    /** 0.104.0: called when a reading starts: the cuff reading of the last 10 minutes is its "before" reading (returned for the note bp_before); the one typed at the question is tagged with this ECG. Null when there is none. */
    static Cap claimBefore(File dir, long startMs) {
        Cap b = BpLog.beforeOf(load(dir), startMs);
        long pend = pendBeforeMs; pendBeforeMs = 0L;
        if (b != null && b.ms == pend && "before".equals(b.phase) && b.ecgSec == 0L && tagBefore(dir, b.ms, startMs / 1000L)) b.ecgSec = startMs / 1000L;
        return b;
    }

    static List<Cap> load(File dir) {
        List<Cap> out = new ArrayList<>(); File f = new File(dir, FILE); if (!f.exists()) return out;
        try (BufferedReader br = new BufferedReader(new FileReader(f))) { String ln; while ((ln = br.readLine()) != null) { Cap k = parse(ln); if (k != null) out.add(k); } } catch (Exception ignored) { }
        return out;
    }

    static boolean save(File dir, Cap k) {
        try (FileWriter w = new FileWriter(new File(dir, FILE), true)) { w.write(line(k) + "\n"); return true; } catch (Exception e) { return false; }
    }

    private static double med(List<Double> v) { if (v.isEmpty()) return Double.NaN; double[] a = new double[v.size()]; for (int i = 0; i < a.length; i++) a[i] = v.get(i); return ProDsp.median(a); }
    private static String f(double v, int d) { return Double.isNaN(v) ? "" : String.format(Locale.UK, "%." + d + "f", v); }

    /** One CSV row per capture with what the strap recorded 2 minutes either side, and the ECG reading that covers it if there is one. Pure Java. */
    static String buildCsv(File dir, List<Cap> caps) throws Exception {
        // was: StringBuilder sb = new StringBuilder("capture_time_utc,unix_s,cuff_systolic,cuff_diastolic,cuff_pulse,note,strap_seconds,strap_hr_median,optical_interval_n,optical_rmssd_ms,skin_c_median,accel_step_median_g,activity_seconds,ecg_reading,ecg_seconds_in_window,ecg_hr,ecg_rmssd_ms,pulse_arrival_median_ms,pulse_arrival_sd_ms,green_perfusion_pct,ir_near_far_ratio,ecg_start_unix,phase\n");      // 0.149.0 P (was)
        StringBuilder sb = new StringBuilder("capture_time_utc,unix_s,cuff_systolic,cuff_diastolic,cuff_pulse,note,strap_seconds,strap_hr_median,optical_interval_n,optical_rmssd_ms,skin_c_median,accel_step_median_g,activity_seconds,ecg_reading,ecg_seconds_in_window,ecg_hr,ecg_rmssd_ms,pat_foot_ms,pat_foot_sd_ms,green_perfusion_pct,ir_near_far_ratio,ecg_start_unix,phase\n");      // 0.149.0 P: P5: the foot of the pulse rise, new column names
        SimpleDateFormat iso = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.UK); iso.setTimeZone(java.util.TimeZone.getTimeZone("UTC"));
        for (Cap k : caps) {
            double t = k.ms / 1000.0; ReadingFrames.Sets S = ReadingFrames.collect(dir, t - 120, t + 120);
            List<Double> hr = new ArrayList<>(), sk = new ArrayList<>(), ac = new ArrayList<>(), iv = new ArrayList<>(); int act = 0, n = 0;
            for (byte[] r : S.r18) { long u = ProAnalysis.u32(r, 15); if (u < t - 120 || u > t + 120) continue; n++; int h = r[22] & 0xFF; if (h > 25) hr.add((double) h); int sv = (short) ((r[73] & 0xFF) | ((r[74] & 0xFF) << 8)); if (sv > -5000) sk.add(sv / 100.0); ac.add((double) Float.intBitsToFloat((int) ProAnalysis.u32(r, 41))); if ((r[63] & 0xFF) > 0) act++; int c = r[23] & 0xFF; for (int j = 0; j < c && j < 4; j++) { int ms = ProAnalysis.u16(r, 24 + 2 * j); if (ms > 300 && ms < 2000) iv.add((double) ms); } }
            double rm = Double.NaN; if (iv.size() > 10) { double s2 = 0; int m = 0; for (int i = 1; i < iv.size(); i++) { double d = iv.get(i) - iv.get(i - 1); if (Math.abs(d) < 200) { s2 += d * d; m++; } } if (m > 5) rm = Math.sqrt(s2 / m); }
            String ecgName = ""; int ecgSec = 0; double eHr = Double.NaN, eRm = Double.NaN, pat = Double.NaN, patSd = Double.NaN, pi = Double.NaN, irr = Double.NaN;
            File[] fs = dir.listFiles();
            if (fs != null) for (File b : fs) {
                String nm = b.getName(); if (!nm.startsWith("realtime_ecg_bin_") || !nm.endsWith(".bin") || b.length() < 60000) continue; long st; try { st = Long.parseLong(nm.substring(17, 27)); } catch (Exception e) { continue; }
                if (st > t + 60 || st < t - 900) continue;
                ProAnalysis.Result r = ProAnalysis.analyse(Files.readAllBytes(b.toPath())); if (r == null || r.t0 + r.seconds < t - 60) continue;
                ecgName = nm; ecgSec = (int) Math.max(0, Math.min(r.t0 + r.seconds, t + 120) - Math.max(r.t0, t - 120)); eHr = r.hrv.hr; eRm = r.hrv.rmssd;
                // was: ReadingFrames.Sets E = ReadingFrames.collect(dir, r.t0, r.t0 + r.seconds); ProDetect.Pat P = ProDetect.pat(r, E.r20); pat = P.medianMs; patSd = P.sdMs; ProDetect.Opt O = ProDetect.optics(E.r20, r.t0, r.t0 + r.seconds); pi = O.greenPi; irr = O.irRatio; break;      // 0.149.0 P (was)
                ReadingFrames.Sets E = ReadingFrames.collect(dir, r.t0, r.t0 + r.seconds); ProDetect.Pat P = ProDetect.pat(r, E.r20); pat = P.footMedianMs; patSd = P.footSdMs; ProDetect.Opt O = ProDetect.optics(E.r20, r.t0, r.t0 + r.seconds); pi = O.greenPi; irr = O.irRatio; break;      // 0.149.0 P: P5: one foot definition with the Pro PDF
            }
            sb.append(iso.format(new Date(k.ms))).append(',').append(k.ms / 1000L).append(',').append(k.sys).append(',').append(k.dia).append(',').append(k.pulse).append(',').append(k.note.replace(',', ';')).append(',').append(n).append(',').append(f(med(hr), 0)).append(',').append(iv.size()).append(',').append(f(rm, 1)).append(',').append(f(med(sk), 2)).append(',').append(f(med(ac), 3)).append(',').append(act).append(',').append(ecgName).append(',').append(ecgSec).append(',').append(f(eHr, 1)).append(',').append(f(eRm, 1)).append(',').append(f(pat, 0)).append(',').append(f(patSd, 1)).append(',').append(f(pi, 2)).append(',').append(f(irr, 2)).append(',').append(BpLog.isPhase(k.phase) ? String.valueOf(k.ecgSec) : "").append(',').append(BpLog.isPhase(k.phase) ? k.phase : "").append('\n');
        }
        return sb.toString();
    }

    static void show(final Activity a) { show(a, null, ""); }

    /** 0.98.0: a cuff reading typed on the live ECG screen goes into this log as well (same ranges as the capture screen); false when the numbers look mistyped. */
    static boolean saveQuick(File dir, long ms, double sys, double dia, double pulse, String note) {
        if (dir == null || sys < 60 || sys > 260 || dia < 30 || dia > 160 || dia >= sys) return false;
        Cap k = new Cap(); k.ms = ms; k.sys = (int) Math.round(sys); k.dia = (int) Math.round(dia); k.pulse = pulse > 0 ? (int) Math.round(pulse) : 0; k.note = note == null ? "" : note;
        return save(dir, k);
    }

    static void show(final Activity a, final Runnable after, final String presetNote) { show(a, after, presetNote, "", 0L, null); }

    // ------------------------------------------------------------------ 0.104.0: a cuff reading offered before and after every ECG
    interface Saved { void saved(Cap k); }
    static volatile long askedMs;            // when "Start without" was last chosen (BpLog.ASK_AGAIN_MS)
    static volatile long pendBeforeMs;       // the time of the "before" reading typed at the question, until its ECG starts (claimBefore)

    static boolean offerOn(android.content.Context c) { try { return c.getSharedPreferences("labrador_ecg_control", android.content.Context.MODE_PRIVATE).getBoolean("cuff_offer", true); } catch (Throwable e) { return false; } }

    /** At a tap that starts an ECG: runs go at once when the switch is off or a cuff reading was logged in the last 10 minutes; otherwise asks first. "Enter cuff reading" opens the capture sheet and go runs when the reading is saved; "Start without" runs go. Closing either without a choice starts nothing. */
    static void before(final Activity a, final Runnable go) {
        boolean due = false;
        try { due = !a.isFinishing() && BpLog.beforeDue(offerOn(a), System.currentTimeMillis(), askedMs, load(a.getExternalFilesDir(null))); } catch (Throwable ignored) { }
        if (due) {
            try {
                new AlertDialog.Builder(a).setTitle("Cuff reading first?").setMessage("Take a cuff reading now so it can be matched to this ECG.")
                    .setPositiveButton("Enter cuff reading", new android.content.DialogInterface.OnClickListener() { @Override public void onClick(android.content.DialogInterface x, int w) {
                        final boolean[] done = { false };
                        show(a, new Runnable() { @Override public void run() { if (!done[0]) Toast.makeText(a, "No cuff reading saved: the ECG was not started.", Toast.LENGTH_SHORT).show(); } }, "before the ECG", "before", 0L,
                            new Saved() { @Override public void saved(Cap k) { done[0] = true; pendBeforeMs = k.ms; go.run(); } });
                    } })
                    .setNegativeButton("Start without", new android.content.DialogInterface.OnClickListener() { @Override public void onClick(android.content.DialogInterface x, int w) { askedMs = System.currentTimeMillis(); go.run(); } })
                    .show();
                return;
            } catch (Throwable ignored) { }
        }
        go.run();
    }

    /** When a reading has ended and its result is on the screen: "Cuff reading now?". The reading typed here is tagged with the ECG (start second, phase after) and goes into its notes (bp_after) and its report. */
    static void after(final Activity a, final long ecgStartSec) {
        try {
            if (a.isFinishing() || !offerOn(a)) return;
            if (!BpLog.afterDue(System.currentTimeMillis(), ecgStartSec)) return;      // 0.104.0: a reading finalised long after it was taken (the page was left while it ran) does not ask
            final File dir = a.getExternalFilesDir(null);
            final String at = new SimpleDateFormat("HH:mm", Locale.UK).format(new Date(ecgStartSec * 1000L));
            new AlertDialog.Builder(a).setTitle("Cuff reading now?").setMessage("Take a cuff reading now so it can be matched to this ECG.")
                .setPositiveButton("Enter cuff reading", new android.content.DialogInterface.OnClickListener() { @Override public void onClick(android.content.DialogInterface x, int w) {
                    show(a, null, "after the " + at + " ECG", "after", ecgStartSec, new Saved() { @Override public void saved(Cap k) {
                        ReadingNotes.put(dir, ecgStartSec, "bp_after", BpLog.noteVal(k));
                        try { new Thread(new Runnable() { @Override public void run() { try { EcgReport.refreshCuff(dir, ecgStartSec); } catch (Throwable ignored) { } } }, "cuff-report").start(); } catch (Throwable ignored) { }      // 0.104.0: the report is read and written off the main thread
                    } });
                } })
                .setNegativeButton("Skip", null).show();
        } catch (Throwable ignored) { }
    }

    /** phase "" = the capture sheet as it always was. phase before / after (0.104.0): the reading is saved with the ECG start second and the phase, onSaved runs and the sheet closes. */
    static void show(final Activity a, final Runnable after, final String presetNote, final String phase, final long ecgSec, final Saved onSaved) {
        final boolean asked = BpLog.isPhase(phase);
        final File dir = a.getExternalFilesDir(null);
        LinearLayout col = new LinearLayout(a); col.setOrientation(LinearLayout.VERTICAL); int pad = (int) (16 * a.getResources().getDisplayMetrics().density); col.setPadding(pad, pad / 2, pad, 0);
        TextView how = new TextView(a); how.setTextSize(12); how.setText("Research capture, kept apart from every health figure. For the most useful pairing take the cuff reading while an ECG reading runs (fingers on the clasp, 2 minutes or more), cuff on the other arm, seated, after 5 minutes of rest, then type it in here within a minute. The export adds what the strap recorded 2 minutes either side and the ECG figures, including the pulse arrival time.");
        final EditText sys = num(a, "Systolic (mmHg)"), dia = num(a, "Diastolic (mmHg)"), pul = num(a, "Cuff pulse (bpm), optional"); final EditText note = new EditText(a); note.setHint("Note: arm, posture, anything unusual"); if (presetNote != null && !presetNote.isEmpty()) note.setText(presetNote);
        final TextView list = new TextView(a); list.setTextSize(12); list.setPadding(0, pad / 2, 0, pad / 2);
        col.addView(how); col.addView(sys); col.addView(dia); col.addView(pul); col.addView(note); col.addView(list);
        final Runnable refresh = new Runnable() { @Override public void run() { List<Cap> c = load(dir); StringBuilder sb = new StringBuilder(c.size() + " captures saved"); SimpleDateFormat df = new SimpleDateFormat("d MMM HH:mm", Locale.UK); for (int i = Math.max(0, c.size() - 5); i < c.size(); i++) sb.append("\n").append(df.format(new Date(c.get(i).ms))).append("  ").append(c.get(i).sys).append("/").append(c.get(i).dia).append(c.get(i).pulse > 0 ? "  pulse " + c.get(i).pulse : ""); list.setText(sb.toString()); } };
        refresh.run();
        ScrollView sv = new ScrollView(a); sv.addView(col);
        final AlertDialog dlg = new AlertDialog.Builder(a).setTitle("Blood pressure research capture").setView(sv).setPositiveButton("Save", null).setNeutralButton("Export", null).setNegativeButton("Close", null).create();
        dlg.show();
        dlg.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() { @Override public void onDismiss(android.content.DialogInterface x) { if (after != null) { try { after.run(); } catch (Throwable ignored) { } } } });
        dlg.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) {
            int s, d, p = 0; try { s = Integer.parseInt(sys.getText().toString().trim()); d = Integer.parseInt(dia.getText().toString().trim()); } catch (Exception e) { Toast.makeText(a, "Type the systolic and diastolic numbers.", Toast.LENGTH_SHORT).show(); return; }
            try { p = Integer.parseInt(pul.getText().toString().trim()); } catch (Exception ignored) { }
            if (s < 60 || s > 260 || d < 30 || d > 160 || d >= s) { Toast.makeText(a, "Those numbers look mistyped (systolic 60 to 260, diastolic 30 to 160, below systolic).", Toast.LENGTH_LONG).show(); return; }
            Cap k = new Cap(); k.ms = System.currentTimeMillis(); k.sys = s; k.dia = d; k.pulse = p; k.note = note.getText().toString().trim();
            if (asked && "after".equals(phase) && !BpLog.afterDue(k.ms, ecgSec)) {      // 0.104.0: the question was left open too long: saved as a plain cuff reading, not as this ECG's "after"
                Toast.makeText(a, save(dir, k) ? "Saved (too long after that ECG to be matched to it)." : "Could not save.", Toast.LENGTH_LONG).show();
                try { dlg.dismiss(); } catch (Throwable ignored) { }
                return;
            }
            if (asked) {      // 0.104.0: one reading for this ECG, then the sheet closes
                k.phase = phase; k.ecgSec = ecgSec;
                if (!save(dir, k)) { Toast.makeText(a, "Could not save.", Toast.LENGTH_SHORT).show(); return; }
                Toast.makeText(a, "Saved.", Toast.LENGTH_SHORT).show();
                if (onSaved != null) { try { onSaved.saved(k); } catch (Throwable ignored) { } }
                try { dlg.dismiss(); } catch (Throwable ignored) { }
                return;
            }
            Toast.makeText(a, save(dir, k) ? "Saved." : "Could not save.", Toast.LENGTH_SHORT).show(); sys.setText(""); dia.setText(""); pul.setText(""); note.setText(presetNote == null ? "" : presetNote); refresh.run(); if (after != null) { try { after.run(); } catch (Throwable ignored) { } } } });
        dlg.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { export(a, dir); } });
    }

    private static EditText num(Activity a, String hint) { EditText e = new EditText(a); e.setHint(hint); e.setInputType(InputType.TYPE_CLASS_NUMBER); return e; }

    static void export(final Activity a, final File dir) {
        Toast.makeText(a, "Pairing each capture with the strap's records (can take a minute)...", Toast.LENGTH_LONG).show();
        new Thread(new Runnable() { @Override public void run() {
            String msg;
            try {
                List<Cap> caps = load(dir); if (caps.isEmpty()) msg = "No captures saved yet.";
                else {
                    byte[] csv = buildCsv(dir, caps).getBytes("UTF-8"); String name = "MG_bp_captures_" + new SimpleDateFormat("yyyyMMdd_HHmm", Locale.UK).format(new Date()) + ".csv";
                    ContentResolver cr = a.getContentResolver(); ContentValues cv = new ContentValues(); cv.put(MediaStore.MediaColumns.DISPLAY_NAME, name); cv.put(MediaStore.MediaColumns.MIME_TYPE, "text/csv"); cv.put(MediaStore.MediaColumns.RELATIVE_PATH, "Download/" + ReadingPull.FOLDER + "/"); cv.put(MediaStore.MediaColumns.IS_PENDING, 1);
                    Uri uri = cr.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
                    if (uri == null) msg = "Could not save the export.";
                    else { try (OutputStream os = cr.openOutputStream(uri)) { os.write(csv); } ContentValues done = new ContentValues(); done.put(MediaStore.MediaColumns.IS_PENDING, 0); cr.update(uri, done, null, null); msg = "Saved Download/" + ReadingPull.FOLDER + "/" + name + " (" + caps.size() + " captures)"; }
                }
            } catch (Throwable t) { msg = "Export failed: " + t; }
            final String m = msg; a.runOnUiThread(new Runnable() { @Override public void run() { Toast.makeText(a, m, Toast.LENGTH_LONG).show(); } });
        } }, "bp-export").start();
    }
}
