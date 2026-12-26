package com.noop.mgecg;
// FILE VERSION 0.153.0 (24 Dec 2026): (BELT) PolarH10 counts its STARTs (starts, startMs) and says whether an H10 was ever used (known). No Bluetooth line changed.
// FILE VERSION 0.153.0 (24 Dec 2026): (BODYLINK) PolarH10 onHr / onAcc: one line each hands the H10's heart rate / movement frame to BodyLink while a live 3D body session is on. No Bluetooth line changed.
// FILE VERSION 0.151.1 (23 Dec 2026): (DATAFIX) the H10 movement file's closing line says how many seconds were lost (jumps of the H10's clock); 'trying the saved H10' when no scan found it.
// FILE VERSION 0.151.0 (23 Dec 2026): (H10MEMFIX) the H10 MEMORY BACKUP button also says what happened to a recording the belt could not hand over (recNote; read only). No Bluetooth line changed.
// FILE VERSION 0.145.0 (17 Dec 2026): (COPYH) copy H: the strap logger button is hidden and toggleLogger() says 'This copy records the Polar H10 only.' (copyhaudit fix); the POLAR H10 section (START / STOP, accelerometer, memory backup) is untouched. A no-op in A, B and C.

// 0.137.0 ACC begin (file header). The 0.137.0 change is insertions only: every line tagged '0.137.0 ACC' after '//' and every block between the begin / end lines (H10AccTest strips them and gets 0.135.0's file back byte for byte).
// FILE VERSION 0.137.0 (13 Dec 2026): POLAR H10 ACCELEROMETER beside the ECG, the owner's request of 13 Dec 15:09. Setting 'H10 accelerometer' in this screen's H10 section (prefs h10 / acc, default ON,
//   read at START; OFF = the 0.135.0 recorder exactly: every inserted line in an old path is gated by accSession or does nothing without an ACC file). After every accepted ECG start the recorder asks
//   the H10's ACC settings (01 02), starts ACC (02 02 ...) at the lowest offered rate at or above 25 Hz, 16 bit, the largest range up to 8 G (H10Acc decides; 25 Hz / 16 bit / 8 G without a readable reply),
//   one control-point write at a time (each waits for the previous write's callback, at most 2 s), and writes x, y, z in mG to h10_acc_<s>.csv beside the open h10_ecg_<s>.csv (same second; opened
//   with the first ACC frame after the ECG file opened, closed whenever the ECG file closes: 30-min roll, readings-only gate, reconnect, STOP, failure). STOP sends 03 02 after the ECG stop's write.
//   A refused, failed, unanswered or silent ACC is one log line: the ECG goes on as before (no failStop, no reconnect; the watchdog and the wake lock look at ECG frames only).
// 0.137.0 ACC end
// 0.139.0 H10REC begin (file header). The 0.139.0 change is insertions only: every line tagged '0.139.0 H10REC' after '//' and every block between the begin / end lines (H10RecTest strips them and gets 0.138.0's file back byte for byte).
// FILE VERSION 0.139.0 (14 Dec 2026): H10 MEMORY BACKUP, the owner's go-ahead of 14 Dec 10:56 (a BLE change under the freeze, shipped alone). Setting 'H10 memory backup (fills gaps when the
//   phone is away)' in this screen's H10 section (prefs h10 / rec, default ON, read at START; OFF or a preview = the 0.138.0 recorder exactly: every inserted line in an old path is gated by
//   recSession). After the ECG start is accepted on a link (and the accelerometer has settled) the recorder hands the link to H10Rec, which uses the H10's file-transfer service (0xFEEE,
//   H10Psftp) to keep ONE R-R recording (heart rate every 1 s when R-R is refused) in the H10's own memory, which goes on while the phone is out of range: status, fetch of an old
//   exercise first, start; after a reconnect with 60 s or more without live data a fetch (appended to h10_rr_rec_<exercise start s>.csv); at STOP, before the link closes: stop, fetch,
//   write, read back, remove from the H10 (at most 120 s; then finishStop as before). Its frames go out one at a time when no control-point write is open; its callbacks and
//   notifications are routed to it before the ECG paths. A refused, failed or missing H10 memory is an 'H10MEM' log line: the ECG, the accelerometer, the watchdog and the wake lock
//   never see it (no failStop, no reconnect, none of their fields written).
// 0.139.0 H10REC end
// 0.140.0 H10RETRY begin (file header). The 0.140.0 change is insertions only: every line tagged '0.140.0 H10RETRY' after '//' and every block between the begin / end lines (H10RetryTest strips them and gets 0.139.0's file back byte for byte).
// FILE VERSION 0.140.0 (15 Dec 2026): H10 LOGGER RESILIENCE, the owner's request of 14 Dec 10:56. failStop on a session that has recorded (START pressed, at least one ECG frame received
//   (frames > 0), STOP not pressed; review 140 M4: not for 'could not write the ECG file', which stops as before) no longer ends the session: it logs 'RETRY <why>: the session is kept ...', drops the link as onLost drops it (ECG / ACC files closed; the accelerometer and the H10 memory told
//   through closeGatt, as after a lost link) and reconnects after 5, 10, 20, 40 s, then every 60 s (H10Retry; 5 s again once 60 s of ECG data followed an accepted start). The new link switches the
//   notifications on and starts the ECG, the accelerometer and R-R as at START; the watchdog, the wake lock and the 0.139.0 H10 memory carry on as after a lost link. A failure before the
//   session's first ECG frame still stops with its message, as before. 14 Dec: 'could not switch on notifications (status 133)' at 08:38:35 and 14:44:09 ended the logger until START.
// 0.140.0 H10RETRY end
// FILE VERSION 0.125.0 (8 Dec 2026): the H10 recorder holds a PARTIAL wake lock (with a 10-minute timeout, renewed every 4 minutes by its 2 s watchdog) while a recording is wanted, and gives it
//   back at STOP / failure, so the watchdog and the reconnect keep ticking in deep sleep (31 Oct 22:22: 4 h lost with no log line). WakeHold decides; log lines WAKELOCK taken / renewed / released / error.
//   The one deliberate change to this BLE layer since 0.113.0; the benefit is INFERRED, not measured.
// FILE VERSION 0.113.0 (5 Dec 2026): no database call on the main thread: the status line (every 1 s) and the 24 h summary (every 60 s) are worked out on the
//   daylog-bg thread and posted back, a tick being skipped while the previous one is still running (no pile-up); marker, note, cuff and H10 marker inserts
//   take the tap's time and run on daylog-bg (DayLog.addEventAsync); EXPORT CSV runs on its own thread (a whole-table read) and shows the same toast when done.

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothGatt;
import android.bluetooth.BluetoothGattCallback;
import android.bluetooth.BluetoothGattCharacteristic;
import android.bluetooth.BluetoothGattDescriptor;
import android.bluetooth.BluetoothGattService;
import android.bluetooth.BluetoothProfile;
import android.bluetooth.le.BluetoothLeScanner;
import android.bluetooth.le.ScanCallback;
import android.bluetooth.le.ScanResult;
import android.bluetooth.le.ScanSettings;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Canvas;
import android.net.Uri;
import android.provider.Settings;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.InputType;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/** Control and context screen for the all-day logger: on/off, pull interval, markers, cuff readings, export. */
public class DayLogActivity extends Activity {
    private static final int BG = Color.parseColor("#0B1220");
    private static final int FG = Color.parseColor("#E6EEF8");
    private static final int ACCENT = Color.parseColor("#22E6D6");
    private TextView status, out;
    private long lastSummaryMs = 0L;
    private volatile boolean statusBusy = false, summaryBusy = false;      // 0.113.0: a status / summary job is running
    private static volatile boolean exportBusy = false;                    // 0.113.0: the export is running (review: per process, not per screen)

    /** review: the export thread holds only the application context (it runs for minutes; the screen may be closed meanwhile); the result is a toast. */
    private static void exportJob(final Context app) {
        new Thread(new Runnable() { @Override public void run() {
            String r;
            try { r = DayLog.exportCsv(app); } catch (Throwable t) { r = "export failed: " + t; }
            final String rr = r;
            new Handler(Looper.getMainLooper()).post(new Runnable() { @Override public void run() {
                exportBusy = false;
                try { Toast.makeText(app, rr, Toast.LENGTH_LONG).show(); } catch (Throwable ignored) { }
            } });
        } }, "daylog-export").start();
    }
    private boolean showSleep = false;
    private SleepChartView chart;
    private LinearLayout chartNav;
    private int chartBack = 0;
    private Button toggle;
    private TextView h10Status;
    private Button h10Toggle;
    private Button h10Mode;
    private Button h10Preview;
    private Button h10Acc;      // 0.137.0 ACC: the 'H10 accelerometer' setting
    private Button h10Rec;      // 0.139.0 H10REC: the 'H10 memory backup' setting
    private H10TraceView h10Trace;
    private boolean pendingPreview = false;
    private EditText sys, dia, pulse, note;
    private final Handler h = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        @Override public void run() { refresh(); h.postDelayed(this, 1000L); }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(BG);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(14);
        col.setPadding(pad, pad, pad, pad);
        sv.addView(col);

        status = text("", 13, false);
        col.addView(status);

        toggle = btn("", new View.OnClickListener() { @Override public void onClick(View v) { toggleLogger(); } });
        col.addView(toggle);
        if (BuildConfig.COPY_H) toggle.setVisibility(View.GONE);      // 0.145.0 COPYH

        col.addView(label("POLAR H10 CHEST STRAP (raw ECG, same phone clock as the MG)"));
        h10Preview = btn("", new View.OnClickListener() { @Override public void onClick(View v) { togglePreview(); } });
        col.addView(h10Preview);
        h10Trace = new H10TraceView(this);
        col.addView(h10Trace, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(190)));
        h10Toggle = btn("", new View.OnClickListener() { @Override public void onClick(View v) { toggleH10(); } });
        col.addView(h10Toggle);
        h10Mode = btn("", new View.OnClickListener() { @Override public void onClick(View v) { PolarH10.setReadingsOnly(DayLogActivity.this, !PolarH10.readingsOnlyPref(DayLogActivity.this)); refresh(); } });
        col.addView(h10Mode);
        h10Acc = btn("", new View.OnClickListener() { @Override public void onClick(View v) { PolarH10.setAcc(DayLogActivity.this, !PolarH10.accPref(DayLogActivity.this)); refresh(); } });      // 0.137.0 ACC
        col.addView(h10Acc);      // 0.137.0 ACC
        h10Rec = btn("", new View.OnClickListener() { @Override public void onClick(View v) { PolarH10.setRec(DayLogActivity.this, !PolarH10.recPref(DayLogActivity.this)); refresh(); } });      // 0.139.0 H10REC
        col.addView(h10Rec);      // 0.139.0 H10REC
        col.addView(btn("OVERNIGHT: BATTERY SETTINGS", new View.OnClickListener() { @Override public void onClick(View v) {
            toast("Tap Battery, then choose Unrestricted");
            try { startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()))); } catch (Throwable t) { toast("Open Settings > Apps > this app > Battery"); }
        } }));
        h10Status = text("", 12, false);
        col.addView(h10Status);
        String[][] h10m = {{"REST START", "rest_start"}, {"REST END", "rest_end"}, {"SQUATS START", "squats_start"}, {"SQUATS DONE", "squats_done"},
                {"WALK START", "walk_start"}, {"WALK END", "walk_end"}, {"STAIRS START", "stairs_start"}, {"STAIRS DONE", "stairs_done"},
                {"FINGER ON MG", "finger_on_mg"}, {"FINGER OFF MG", "finger_off_mg"}};
        for (int hi = 0; hi < h10m.length; hi += 2) {
            LinearLayout hr = row();
            for (int hj = hi; hj < hi + 2 && hj < h10m.length; hj++) {
                final String hname = h10m[hj][0], hkind = h10m[hj][1];
                hr.addView(weight(btn(hname, new View.OnClickListener() {
                    @Override public void onClick(View v) { toast(PolarH10.wanted && PolarH10.recordToFile ? PolarH10.mark(hkind) : "Start the H10 recording first"); }
                })));
            }
            col.addView(hr);
        }

        col.addView(label("PULL THE STRAP'S HISTORY EVERY"));
        LinearLayout iv = row();
        for (final int m : new int[] {15, 30, 60}) {
            iv.addView(weight(btn(m + " min", new View.OnClickListener() {
                @Override public void onClick(View v) { DayLog.setIntervalMin(DayLogActivity.this, m); refresh(); }
            })));
        }
        col.addView(iv);

        LinearLayout r2 = row();
        r2.addView(weight(btn("PULL NOW", new View.OnClickListener() {
            @Override public void onClick(View v) { MainActivity.requestPull(); toast("Asked the main app to pull; it must be open and connected"); }
        })));
        r2.addView(weight(btn("EXPORT CSV", new View.OnClickListener() {
            @Override public void onClick(View v) {      // 0.113.0: off the main thread (it writes every stored second); a tap while it runs is ignored
                if (exportBusy) return;                                       // review: static, so a reopened screen cannot start a second export into the same minute's files
                exportBusy = true;
                final Context app = getApplicationContext();
                exportJob(app);
            }
        })));
        col.addView(r2);
        col.addView(btn("BATTERY SETTINGS (choose this app, then Don't optimise)", new View.OnClickListener() {
            @Override public void onClick(View v) { startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)); }
        }));

        col.addView(label("MARKERS (time-stamped, for correlating later)"));
        String[][] marks = {{"CAFFEINE", "caffeine"}, {"MEAL", "meal"}, {"WORKOUT START", "workout_start"}, {"WORKOUT END", "workout_end"},
                {"STRESS", "stress"}, {"SYMPTOM", "symptom"}, {"GOING TO BED", "bed"}, {"WOKE UP", "woke"}};
        for (int i = 0; i < marks.length; i += 2) {
            LinearLayout r = row();
            for (int j = i; j < i + 2 && j < marks.length; j++) {
                final String name = marks[j][0], kind = marks[j][1];
                r.addView(weight(btn(name, new View.OnClickListener() {
                    @Override public void onClick(View v) { DayLog.addEventAsync(DayLogActivity.this, "marker", kind); toast(name + " saved"); DayLogService.refresh(DayLogActivity.this); }      // 0.113.0: insert on daylog-bg
                })));
            }
            col.addView(r);
        }

        col.addView(btn("SECOND OPINION: ALADIN IN TERMUX", new View.OnClickListener() { @Override public void onClick(View v) { startActivity(new Intent(DayLogActivity.this, AladinActivity.class)); } }));

        col.addView(label("CUFF READING"));
        LinearLayout bp = row();
        sys = num("sys"); dia = num("dia"); pulse = num("pulse");
        bp.addView(weight(sys)); bp.addView(weight(dia)); bp.addView(weight(pulse));
        col.addView(bp);
        col.addView(btn("SAVE CUFF READING", new View.OnClickListener() { @Override public void onClick(View v) { saveBp(); } }));

        col.addView(label("NOTE"));
        note = new EditText(this);
        note.setTextColor(FG); note.setHintTextColor(Color.GRAY); note.setHint("free text");
        col.addView(note);
        col.addView(btn("SAVE NOTE", new View.OnClickListener() {
            @Override public void onClick(View v) {
                String t = note.getText().toString().trim();
                if (t.length() == 0) return;
                DayLog.addEventAsync(DayLogActivity.this, "note", t); note.setText(""); toast("note saved");      // 0.113.0: insert on daylog-bg
            }
        }));

        col.addView(label("SUMMARY"));
        LinearLayout r3 = row();
        r3.addView(weight(btn("SLEEP REPORT", new View.OnClickListener() {
            @Override public void onClick(View v) {
                showSleep = true;
                hideChart();
                out.setText("working...");
                new Thread(new Runnable() {
                    @Override public void run() {
                        final String t = DayLog.sleepReport(DayLogActivity.this, 7);
                        runOnUiThread(new Runnable() { @Override public void run() { out.setText(t); } });
                    }
                }).start();
            }
        })));
        r3.addView(weight(btn("24 H SUMMARY", new View.OnClickListener() {
            @Override public void onClick(View v) { showSleep = false; lastSummaryMs = 0L; hideChart(); refresh(); }
        })));
        col.addView(r3);
        col.addView(btn("SLEEP CHART", new View.OnClickListener() {
            @Override public void onClick(View v) { showSleep = true; chartBack = 0; showChart(); }
        }));
        out = text("", 12, false);
        col.addView(out);
        chartNav = row();
        chartNav.addView(weight(btn("\u25C0 OLDER NIGHT", new View.OnClickListener() {
            @Override public void onClick(View v) { chartBack++; showChart(); }
        })));
        chartNav.addView(weight(btn("NEWER NIGHT \u25B6", new View.OnClickListener() {
            @Override public void onClick(View v) { if (chartBack > 0) chartBack--; showChart(); }
        })));
        chartNav.setVisibility(View.GONE);
        col.addView(chartNav);
        chart = new SleepChartView(this);
        chart.setVisibility(View.GONE);
        col.addView(chart, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // 0.5.8: a bottom way home too, since the page is long
        Button homeBottom = btn("\u2190 HOME", new View.OnClickListener() { @Override public void onClick(View v) { goHome(); } });
        LinearLayout.LayoutParams hbp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hbp.topMargin = dp(16);
        col.addView(homeBottom, hbp);

        // 0.5.8: a bar that stays on screen while the page scrolls, so the way home is always one tap away
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        LinearLayout bar = row();
        bar.setGravity(android.view.Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(8), dp(6), dp(8), dp(6));
        bar.setBackgroundColor(Color.parseColor("#131A26"));
        Button homeTop = btn("\u2190 HOME", new View.OnClickListener() { @Override public void onClick(View v) { goHome(); } });
        bar.addView(homeTop, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        TextView barTitle = text("MG DAY LOGGER", 16, true);
        barTitle.setPadding(dp(14), 0, 0, 0);
        bar.addView(barTitle, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        root.addView(bar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);
    }

    /** Back to the app's Home screen. From the main app this just closes this page; from the notification or the
     *  second launcher icon the main app is started (or brought forward) first. */
    private void goHome() {
        if (isTaskRoot() || MainActivity.instance == null) {
            Intent i = new Intent(this, MainActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(i);
        }
        finish();
    }

    @Override public void onBackPressed() {
        if (isTaskRoot() || MainActivity.instance == null) goHome(); else super.onBackPressed();
    }

    @Override protected void onResume() { super.onResume(); h.post(tick); }
    @Override protected void onPause() { super.onPause(); h.removeCallbacks(tick); }

    private void toggleLogger() {
        if (BuildConfig.COPY_H) { toast(CopyB.H10_ONLY); return; }      // 0.145.0 COPYH
        boolean on = !DayLog.enabled(this);
        DayLog.setEnabled(this, on);
        if (on) {
            if (Build.VERSION.SDK_INT >= 33) requestPermissions(new String[] {"android.permission.POST_NOTIFICATIONS"}, 31);
            DayLogService.start(this);
            if (MainActivity.instance == null) {
                Intent i = new Intent(this, MainActivity.class);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
                startActivity(i);
                toast("Logger on. The main app opens so it can connect to the strap.");
            } else {
                toast("Logger on. The main app is already running and will connect to the strap.");
            }
        } else {
            DayLogService.stop(this);
            toast("Logger off");
        }
        refresh();
    }

    private void toggleH10() {
        if (PolarH10.wanted && !PolarH10.recordToFile) { PolarH10.beginRecording(); toast("Recording started"); refresh(); return; }
        if (PolarH10.wanted) { PolarH10.stop(); toast("H10 recording stopped. The files are saved."); refresh(); return; }
        String[] miss = PolarH10.missingPermissions(this);
        if (miss.length > 0) { pendingPreview = false; requestPermissions(miss, 51); return; }
        PolarH10.start(this);
        refresh();
    }

    private void togglePreview() {
        if (PolarH10.wanted && PolarH10.recordToFile) { toast("Already recording. Stop it first."); return; }
        if (PolarH10.wanted) { PolarH10.stop(); toast("Preview stopped. Nothing was saved."); refresh(); return; }
        String[] miss = PolarH10.missingPermissions(this);
        if (miss.length > 0) { pendingPreview = true; requestPermissions(miss, 51); return; }
        PolarH10.startPreview(this);
        refresh();
    }

    @Override public void onRequestPermissionsResult(int code, String[] perms, int[] res) {
        super.onRequestPermissionsResult(code, perms, res);
        if (code != 51) return;
        boolean essential = true;
        for (int i = 0; i < perms.length; i++) if (res[i] != android.content.pm.PackageManager.PERMISSION_GRANTED && !perms[i].equals("android.permission.POST_NOTIFICATIONS")) essential = false;
        if (essential) { if (pendingPreview) PolarH10.startPreview(this); else PolarH10.start(this); refresh(); }
        else toast("Bluetooth permission is needed to find the H10");
    }

    private void saveBp() {
        try {
            int s = Integer.parseInt(sys.getText().toString().trim());
            int d = Integer.parseInt(dia.getText().toString().trim());
            int p = Integer.parseInt(pulse.getText().toString().trim());
            if (s < 60 || s > 260 || d < 30 || d > 160 || p < 30 || p > 220 || d >= s) { toast("Those numbers do not look right"); return; }
            DayLog.addEventAsync(this, "bp", s + "/" + d + " pulse " + p);      // 0.113.0: insert on daylog-bg
            sys.setText(""); dia.setText(""); pulse.setText("");
            toast("cuff reading saved");
        } catch (NumberFormatException e) { toast("Enter all three numbers"); }
    }

    private void refresh() {
        toggle.setText(DayLog.enabled(this) ? "LOGGER IS ON (tap to turn off)" : "LOGGER IS OFF (tap to turn on)");
        if (!statusBusy) {                                                    // 0.113.0: statusLine reads the day log: on daylog-bg, posted back; skipped while one runs
            statusBusy = true;
            final Context app = getApplicationContext();
            DayLog.bg(new Runnable() { @Override public void run() {
                String t = null;
                try { t = DayLog.statusLine(app) + "\npull interval " + DayLog.intervalMin(app) + " min"; }
                finally { final String tt = t; h.post(new Runnable() { @Override public void run() { statusBusy = false; if (tt != null && !isFinishing()) status.setText(tt); } }); }
            } });
        }
        boolean prev = PolarH10.wanted && !PolarH10.recordToFile;
        h10Toggle.setText(PolarH10.wanted ? (prev ? "START RECORDING (preview is on)" : "H10 IS RECORDING (tap to stop)") : "START H10 RECORDING");
        h10Mode.setText(PolarH10.readingsOnlyPref(this) ? "H10 ECG FILES: ONLY DURING READINGS, R-R all day (tap for always)" : "H10 ECG FILES: ALWAYS, about 390 MB a day (tap for readings only)");
        h10Acc.setText(PolarH10.accPref(this) ? "H10 ACCELEROMETER: ON, x/y/z at 25 Hz beside the ECG files, about 4 MB an hour (tap for off; from the next START)" : "H10 ACCELEROMETER: OFF (tap for on; from the next START)");      // 0.137.0 ACC
        h10Rec.setText(PolarH10.recPref(this) ? "H10 MEMORY BACKUP: ON (fills gaps when the phone is away): the H10 records R-R to its own memory, fetched after a gap of 60 s or more and at STOP (tap for off; from the next START)" : "H10 MEMORY BACKUP: OFF (fills gaps when the phone is away; tap for on; from the next START)");      // 0.139.0 H10REC
        { String n151 = PolarH10.recNote(this); if (!n151.isEmpty()) h10Rec.append("\n\n" + n151); }      // 0.151.0 H10MEMFIX: what happened to a recording the belt could not hand over, in plain words
        h10Preview.setText(prev ? "STOP PREVIEW" : (PolarH10.wanted ? "(recording)" : "H10 LIVE PREVIEW (nothing is saved)"));
        h10Preview.setEnabled(!(PolarH10.wanted && PolarH10.recordToFile));
        String hs = PolarH10.status();
        h10Status.setText(hs + (PolarH10.wanted || hs.startsWith("STOPPED") ? "\n" + PolarH10.logTail(6) : ""));
        long now = System.currentTimeMillis();
        if (!showSleep && now - lastSummaryMs > 60000L && !summaryBusy) {   // the summary reads a day of records, so not every 5 s
            lastSummaryMs = now;                                               // 0.113.0: worked out on daylog-bg and posted back; skipped while one runs
            summaryBusy = true;
            final Context app = getApplicationContext();
            DayLog.bg(new Runnable() { @Override public void run() {
                String t = null;
                try { t = DayLog.summary(app); }
                finally { final String tt = t; h.post(new Runnable() { @Override public void run() { summaryBusy = false; if (tt != null && !showSleep && !isFinishing()) out.setText(tt); } }); }
            } });
        }
    }

    private void hideChart() { chart.setVisibility(View.GONE); chartNav.setVisibility(View.GONE); }

    /** Loads the chosen night off the main thread and shows its chart, with that night's report text above it. */
    private void showChart() {
        if (chart.getVisibility() != View.VISIBLE) out.setText("working...");
        final int back = chartBack;
        new Thread(new Runnable() {
            @Override public void run() {
                final SleepNight.Series s = DayLog.sleepSeries(DayLogActivity.this, back);
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        if (s == null) {
                            if (back > 0) { chartBack = back - 1; toast("No older night in the log"); }
                            else {
                                chart.setVisibility(View.GONE);
                                chartNav.setVisibility(View.GONE);
                                out.setText("No complete night in the log yet (it needs about 3 hours of SLEEP state). Pull the strap's history in the morning.");
                            }
                            return;
                        }
                        chartNav.setVisibility(View.VISIBLE);
                        out.setText("Night " + (s.index + 1) + " of " + s.count + " (touch the chart to read a minute)\n" + s.report);
                        chart.setData(s);
                        chart.setVisibility(View.VISIBLE);
                    }
                });
            }
        }).start();
    }

    // ------------------------------------------------------------------ small view helpers
    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density + 0.5f); }
    private TextView text(String s, int sp, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s); t.setTextSize(sp); t.setTextColor(bold ? ACCENT : FG);
        if (bold) t.setTypeface(null, android.graphics.Typeface.BOLD);
        return t;
    }
    private TextView label(String s) { TextView t = text(s, 12, true); t.setPadding(0, dp(12), 0, dp(2)); return t; }
    private Button btn(String s, View.OnClickListener l) { Button b = new Button(this); b.setText(s); b.setAllCaps(false); b.setOnClickListener(l); return b; }
    private LinearLayout row() { LinearLayout r = new LinearLayout(this); r.setOrientation(LinearLayout.HORIZONTAL); return r; }
    private View weight(View v) { v.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)); return v; }
    private EditText num(String hint) {
        EditText e = new EditText(this);
        e.setHint(hint); e.setHintTextColor(Color.GRAY); e.setTextColor(FG); e.setInputType(InputType.TYPE_CLASS_NUMBER);
        return e;
    }
    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }
}

/**
 * Polar H10 data frames, decoded with no Android classes so they can be tested on a desktop.
 * ECG comes over Polar's "PMD" service: control point FB005C81, data FB005C82 (both under service FB005C80).
 * Heart rate and beat-to-beat (RR) intervals come over the standard heart-rate service 0x180D / 0x2A37.
 * Research use only.
 */
final class PolarPmd {
    private PolarPmd() { }

    /** Request measurement start: ECG (type 0), sample rate 130 Hz (setting 0), resolution 14 bit (setting 1). */
    public static final byte[] START_ECG = {0x02, 0x00, 0x00, 0x01, (byte) 0x82, 0x00, 0x01, 0x01, 0x0E, 0x00};
    /** Request measurement stop: ECG. */
    public static final byte[] STOP_ECG = {0x03, 0x00};
    /** The sensor's clock counts nanoseconds since 2000-01-01 00:00 UTC. */
    public static final long POLAR_EPOCH_UNIX_S = 946684800L;
    public static final double FS = 130.0;

    public static final class Ecg { public long tsNs; public int[] uv; }
    public static final class Hr { public int bpm; public double[] rrMs; }

    /** One ECG notification: type byte 0, 8-byte time of the LAST sample, frame type 0, then 3-byte signed samples in microvolts. */
    public static Ecg parseEcg(byte[] v) {
        if (v == null || v.length < 13) return null;
        if ((v[0] & 0xFF) != 0x00) return null;
        int frameType = v[9] & 0xFF;
        if (frameType != 0x00) return null;          // compressed (bit 7) or other frame types are not handled
        int n = (v.length - 10) / 3;
        Ecg e = new Ecg();
        e.tsNs = le64(v, 1);
        e.uv = new int[n];
        for (int i = 0; i < n; i++) {
            int o = 10 + 3 * i;
            int s = (v[o] & 0xFF) | ((v[o + 1] & 0xFF) << 8) | ((v[o + 2] & 0xFF) << 16);
            if ((s & 0x800000) != 0) s |= 0xFF000000;
            e.uv[i] = s;
        }
        return e;
    }

    /** Time of sample i (0 = oldest) in a frame of n samples whose last sample is at tsNs. */
    public static long sampleNs(long tsLastNs, int n, int i) {
        return tsLastNs - Math.round((n - 1 - i) * 1e9 / FS);
    }

    /** Control-point reply: {op code, measurement type, status, more}. Status 0 = success. */
    public static int[] parseCp(byte[] v) {
        if (v == null || v.length < 4 || (v[0] & 0xFF) != 0xF0) return null;
        return new int[] {v[1] & 0xFF, v[2] & 0xFF, v[3] & 0xFF, v.length > 4 ? v[4] & 0xFF : 0};
    }

    /** Standard Heart Rate Measurement: flags, heart rate (8 or 16 bit), optional energy, RR values in 1/1024 s. */
    public static Hr parseHr(byte[] v) {
        if (v == null || v.length < 2) return null;
        int flags = v[0] & 0xFF, i, bpm;
        if ((flags & 0x01) != 0) {
            if (v.length < 3) return null;
            bpm = (v[1] & 0xFF) | ((v[2] & 0xFF) << 8); i = 3;
        } else { bpm = v[1] & 0xFF; i = 2; }
        if ((flags & 0x08) != 0) i += 2;
        List<Double> rr = new ArrayList<Double>();
        if ((flags & 0x10) != 0) {
            while (i + 1 < v.length) {
                rr.add(((v[i] & 0xFF) | ((v[i + 1] & 0xFF) << 8)) * 1000.0 / 1024.0);
                i += 2;
            }
        }
        Hr h = new Hr(); h.bpm = bpm; h.rrMs = new double[rr.size()];
        for (int k = 0; k < h.rrMs.length; k++) h.rrMs[k] = rr.get(k);
        return h;
    }

    public static long le64(byte[] v, int o) {
        long r = 0;
        for (int k = 7; k >= 0; k--) r = (r << 8) | (v[o + k] & 0xFF);
        return r;
    }

    public static String hex(byte[] v, int max) {
        if (v == null) return "null";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < v.length && i < max; i++) sb.append(String.format("%02X ", v[i] & 0xFF));
        if (v.length > max) sb.append("...(").append(v.length).append(" bytes)");
        return sb.toString().trim();
    }

    /** Plain-words reason for a control-point status code (Polar's numbering, as I remember it; the number is always shown too). */
    public static String statusText(int s) {
        switch (s) {
            case 0: return "ok";
            case 1: return "invalid op code";
            case 2: return "invalid measurement type";
            case 3: return "not supported (H10 firmware older than 3.0.35?)";
            case 4: return "invalid length";
            case 5: return "invalid parameter";
            case 6: return "invalid state (is another app streaming ECG?)";
            case 7: return "invalid resolution";
            case 8: return "invalid sample rate";
            default: return "see code";
        }
    }
}

/**
 * Records a Polar H10 chest strap's raw ECG (130 Hz, microvolts), heart rate and beat-to-beat intervals to CSV files
 * in the app's files folder, on the same phone clock as the MG logs. Research use only.
 *
 * Files (all in the same folder as the MG logs):
 *   h10_ecg_<unix s>.csv     phone_ms,sample_time_ns,uV     one per unbroken stretch (a new file starts after a reconnect)
 *   h10_rr_<session>.csv     phone_ms,bpm,rr_ms             the strap's own beat-to-beat intervals
 *   h10_acc_<unix s>.csv     phone_ms,sample_time_ns,x_mg,y_mg,z_mg   the accelerometer, beside the ECG file of the same second (setting 'H10 accelerometer')      // 0.137.0 ACC
 *   h10_events_<session>.csv phone_ms,label                 the MARK buttons
 *   h10_log_<session>.txt    what the Bluetooth link did, for fault-finding
 */
@SuppressLint("MissingPermission")
final class PolarH10 {
    private PolarH10() { }

    static final UUID PMD_SERVICE = UUID.fromString("FB005C80-02E7-F387-1CAD-8ACD2D8DF0C8");
    static final UUID PMD_CP = UUID.fromString("FB005C81-02E7-F387-1CAD-8ACD2D8DF0C8");
    static final UUID PMD_DATA = UUID.fromString("FB005C82-02E7-F387-1CAD-8ACD2D8DF0C8");
    static final UUID HR_SERVICE = UUID.fromString("0000180D-0000-1000-8000-00805F9B34FB");
    static final UUID HR_MEAS = UUID.fromString("00002A37-0000-1000-8000-00805F9B34FB");
    static final UUID CCCD = UUID.fromString("00002902-0000-1000-8000-00805F9B34FB");
    private static final String PREFS = "h10";

    private static final Handler H = new Handler(Looper.getMainLooper());
    private static final ArrayDeque<Runnable> steps = new ArrayDeque<Runnable>();
    private static final ArrayDeque<String> tail = new ArrayDeque<String>();

    static volatile boolean wanted = false;          // START pressed and STOP not yet pressed
    static volatile int starts = 0; static volatile long startMs = 0L;      // 0.153.0 BELT: the number and the phone time of the newest START, so that whoever stops a recording can tell whether it is still the one it started
    static volatile boolean readingsOnly = false;     // 0.30.0: R-R all day, ECG samples written only while the ECG screen is open (and 45 s after)
    static volatile long ecgUntilMs = 0L;
    static void keepEcgFor(long ms) { ecgUntilMs = System.currentTimeMillis() + ms; }
    static boolean readingsOnlyPref(Context c) { return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("readings_only", false); }
    static void setReadingsOnly(Context c, boolean v) { c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("readings_only", v).apply(); readingsOnly = v; }
    static volatile boolean recordToFile = true;     // false = live preview only: the trace is shown, nothing is written
    private static final int RING = 130 * 12;        // the last 12 s of ECG, for the live trace
    private static final int[] ring = new int[RING];
    private static long ringCount = 0L;
    private static String state = "idle";
    private static Context app;
    private static BluetoothGatt gatt;
    private static BluetoothGattCharacteristic cpChar;
    private static ScanCallback scanCb;
    private static boolean scanning = false, recording = false, everConnected = false;
    private static int attempts = 0;
    private static boolean linkUp = false;      // 0.5.14: true from the moment the phone's Bluetooth reports the H10 link up until the link is closed
    private static String addr;
    private static long sessionStamp = 0L, samples = 0L, frames = 0L, segStartMs = 0L, lastFrameMs = 0L;
    private static int lastHr = 0, lastP2p = 0, unknownLogged = 0;
    private static long cpOkMs = 0L, lastKickMs = 0L;   // watchdog: when the ECG stream last started, and when it was last restarted
    private static boolean kickPending = false;          // a watchdog restart is in flight: ignore its reply instead of treating a refusal as fatal
    private static String ecgPath = "";
    private static BufferedWriter ecgW, rrW, evW, logW;
    // 0.137.0 ACC begin: the accelerometer's state (H10Acc decides the steps; all of it is used only while accSession is true)
    static volatile boolean accOn = true;                  // the setting 'H10 accelerometer' (prefs h10 / acc, default ON)
    static boolean accPref(Context c) { return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("acc", true); }
    static boolean known(Context c) { return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("addr", null) != null; }      // 0.153.0 BELT: an H10 was used before
    static void setAcc(Context c, boolean v) { c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("acc", v).apply(); accOn = v; }
    private static boolean accSession = false;             // the setting as it was at START (a tap during a recording counts from the next START): false = the old recorder exactly
    private static int accStep = H10Acc.IDLE, accTries = 0, accBadLogged = 0;
    private static int[] accCfg = H10Acc.choose(null);     // {Hz, bit, G} asked for on this link
    private static boolean cpOpen = false;                 // a control-point write has not called back yet (set by writeCp, cleared in onCharacteristicWrite): the ACC writes wait for it
    private static boolean accWriteOpen = false, accStopPending = false, accRestart = false, accDead = false;
    private static long accSamples = 0L, accFrames = 0L, accUnwritten = 0L, accLastMs = 0L;
    private static long accPrevNs = 0L, accLostNs = 0L; private static int accGaps = 0;      // 0.151.1 DATAFIX: the last sample's H10 time, the time and the number of gaps in this file
    private static String accWhy = "", accPath = "";
    private static BufferedWriter accW;
    // 0.137.0 ACC end

    // ------------------------------------------------------------------ public controls (call from the UI thread)

    /** Runtime permissions still missing for Bluetooth scanning/connecting on this Android version. */
    public static String[] missingPermissions(Context c) {
        List<String> need = new ArrayList<String>();
        if (Build.VERSION.SDK_INT >= 31) {
            if (c.checkSelfPermission(Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED) need.add(Manifest.permission.BLUETOOTH_SCAN);
            if (c.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) need.add(Manifest.permission.BLUETOOTH_CONNECT);
        } else if (c.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            need.add(Manifest.permission.ACCESS_FINE_LOCATION);
        }
        if (Build.VERSION.SDK_INT >= 33 && c.checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) need.add("android.permission.POST_NOTIFICATIONS");
        return need.toArray(new String[0]);
    }

    public static synchronized void start(Context c) { start(c, true); }

    /** Streams the ECG and shows the live trace, but saves nothing: to check the strap's contact before a recording. */
    public static synchronized void startPreview(Context c) { start(c, false); }

    /** Turns a running preview into a recording: files open at the next data frame. */
    public static synchronized void beginRecording() {
        recordToFile = true; log("preview -> recording");
        wakeTick();
        if (recording) set("RECORDING ECG");
        if (recOn && !recSession) { recSession = true; recSessionStart(); }      // 0.139.0 H10REC: a preview turned into a recording uses the H10 memory too (setting on)
    }

    /** The newest samples (microvolts), oldest first; returns how many were copied. */
    public static synchronized int recent(int[] out) {
        int n = (int) Math.min(Math.min(ringCount, (long) RING), (long) out.length);
        long first = ringCount - n;
        for (int i = 0; i < n; i++) out[i] = ring[(int) ((first + i) % RING)];
        return n;
    }

    public static int hrNow() { return lastHr; }

    public static synchronized void start(Context c, boolean record) {
        if (wanted) return;
        if (recSession && recNeedFinish) { recNeedFinish = false; finishStop(); }      // 0.139.0 H10REC: START during its STOP sequence: the old session closes first, as STOP would have closed it
        app = c.getApplicationContext();
        readingsOnly = readingsOnlyPref(app);
        accOn = accPref(app); accSession = accOn; accStep = H10Acc.IDLE; accSamples = 0L; accFrames = 0L; accUnwritten = 0L; accLastMs = 0L; accBadLogged = 0; accDead = false; accWhy = "";      // 0.137.0 ACC
        recordToFile = record; ringCount = 0L;
        wanted = true; everConnected = false; attempts = 0; samples = 0L; frames = 0L; lastHr = 0; lastP2p = 0; unknownLogged = 0; recording = false;
        sessionStamp = System.currentTimeMillis() / 1000L; cpOkMs = 0L; lastKickMs = 0L; kickPending = false;
        tail.clear();
        starts++; startMs = System.currentTimeMillis();      // 0.153.0 BELT
        addr = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("addr", null);
        openLog();
        log("START pressed (" + (recordToFile ? "recording" : "preview only") + "), Android " + Build.VERSION.SDK_INT + ", saved address " + addr);
        if (accSession) log("ACC on (setting 'H10 accelerometer'): asked for after each accepted ECG start, written beside the ECG files");      // 0.137.0 ACC
        recOn = recPref(app); recSession = recOn && record; recSessionStart();      // 0.139.0 H10REC: the setting at START; a preview never uses the H10 memory
        wakeFailed = false; wakeTick();
        DayLogService.start(app);
        try { if (!btReceiverOn) { app.registerReceiver(btReceiver, new android.content.IntentFilter(android.bluetooth.BluetoothAdapter.ACTION_STATE_CHANGED)); btReceiverOn = true; } } catch (Throwable ignored) { }
        H.postDelayed(notifyTick, 15000L);
        H.postDelayed(watchdog, 2000L);
        set("starting: looking for your H10 (strap on skin, electrodes wet)");
        if (addr != null) connectAuto(); else scan();
    }

    public static synchronized void stop() {
        if (!wanted && !scanning && gatt == null) { return; }
        log("STOP pressed");
        wanted = false;
        wakeTick();
        H.removeCallbacks(connectTimeout); H.removeCallbacks(autoTimeout);      // 0.154.0 H10STOP: the old connection's limits must not end the next START
        H.removeCallbacks(notifyTick); H.removeCallbacks(scanTimeout); H.removeCallbacks(reconnect); H.removeCallbacks(watchdog);
        stopScan();
        if (gatt != null && cpChar != null && recording) {
            try { writeCp(PolarPmd.STOP_ECG); log("TX stop ECG"); } catch (Throwable t) { log("stop write failed " + t); }
            if (accSession) accStopAfterEcg();      // 0.137.0 ACC: STOP ACC (03 02) once the ECG stop's write has called back
            set("stopping");
            if (recSession && recAtStop()) return;      // 0.139.0 H10REC: the H10 memory's STOP sequence runs first and ends in finishStop (at most 120 s); else as before
            H.postDelayed(new Runnable() { @Override public void run() { finishStop(); } }, 600L);
        } else {
            if (recSession) recUnreachable();      // 0.139.0 H10REC: no working link: the H10's recording runs on; the next START fetches it (log line only)
            finishStop();
        }
    }

    public static synchronized String mark(String label) {
        long now = System.currentTimeMillis();
        String clean = label.replace(',', ' ').replace('\n', ' ');
        try {
            if (evW == null) {
                evW = new BufferedWriter(new FileWriter(new File(app.getExternalFilesDir(null), "h10_events_" + sessionStamp + ".csv"), true));
                evW.write("phone_ms,label\n");
            }
            evW.write(now + "," + clean + "\n"); evW.flush();
        } catch (Throwable t) { log("mark write failed " + t); }
        try { DayLog.addEventAsync(app, "marker", "h10 " + clean); } catch (Throwable ignored) { }      // 0.113.0: on daylog-bg (mark() is a tap on the main thread, inside this class's lock)
        log("MARK " + clean);
        return clean + " saved";
    }

    public static synchronized String status() {
        long now = System.currentTimeMillis();
        StringBuilder sb = new StringBuilder();
        sb.append(state);
        if (recSession && rec.stopActive) return sb.append('\n').append(rec.statusLine(now)).toString();      // 0.139.0 H10REC: during its STOP sequence 'stopping' and the H10 memory line only (the ECG is stopped: no 'NO DATA' line)
        if (recording) {
            if (recordToFile) sb.append(String.format(Locale.UK, "\nrecorded %d s (%d samples) in this file", samples / 130L, samples));
            else sb.append("\npreview only: nothing is being saved");
            sb.append(lastFrameMs > 0 ? String.format(Locale.UK, "\nlast data %.1f s ago", (now - lastFrameMs) / 1000.0) : "\nwaiting for the first data");
            if (lastHr > 0) sb.append("\nstrap heart rate ").append(lastHr).append(" bpm");
            long age = lastDataAgeMs();
            if (age > 4000L) sb.append("\nNO DATA for ").append(age / 1000L).append(" s: the app will restart the stream, then reconnect");
            else {
                int[] qb = new int[130 * 6]; int qn = recent(qb); float[] qq = TraceMath.quality(qb, qn);
                switch ((int) qq[2]) {
                    case TraceMath.GOOD: sb.append("\nsignal GOOD (").append(Math.round(qq[0])).append(" uV)"); break;
                    case TraceMath.OK: sb.append("\nsignal OK (").append(Math.round(qq[0])).append(" uV)"); break;
                    case TraceMath.NOISY: sb.append("\nsignal NOISY: stay still, press the strap on"); break;
                    case TraceMath.WEAK: sb.append("\nsignal WEAK (").append(Math.round(qq[0])).append(" uV): wet the electrodes, tighten the strap"); break;
                    default: sb.append("\nchecking the signal ...");
                }
            }
            if (accSession) sb.append('\n').append(H10Acc.statusLine(accStep, accCfg[0], accSamples, accW != null, accWhy));      // 0.137.0 ACC (before the 'file' line, which H10Control.fileOf reads)
            if (recordToFile) sb.append("\nfile ").append(ecgPath);
        }
        if (recSession && rec.show()) sb.append('\n').append(rec.statusLine(now));      // 0.139.0 H10REC: 'H10 memory: ...' (also after STOP: what was fetched)
        return sb.toString();
    }

    public static synchronized String logTail(int n) {
        StringBuilder sb = new StringBuilder();
        String[] all = tail.toArray(new String[0]);
        for (int i = Math.max(0, all.length - n); i < all.length; i++) sb.append(all[i]).append('\n');
        return sb.toString();
    }

    // ------------------------------------------------------------------ scanning and connecting

    /** 0.5.17: once the H10 has been recording, never end it because Bluetooth went away or is still starting: wait 5 s and try again. */
    private static boolean retryLater(String why) {
        if (!(wanted && everConnected)) return false;
        log("RETRY " + why);
        set(why + ", trying again");
        H.removeCallbacks(reconnect);
        H.postDelayed(reconnect, 5000L);
        return true;
    }

    private static final Runnable scanTimeout = new Runnable() {
        @Override public void run() {
            synchronized (PolarH10.class) {
                if (!scanning) return;
                stopScan();
                log("SCAN timeout");
                if (addr != null && wanted) { log("SCAN timeout, trying the saved address"); connectAuto(); return; }
                if (everConnected && wanted) { set("H10 not in range, still looking"); H.postDelayed(reconnect, 4000L); return; }
                failStop("H10 not found. Put the strap on with wet electrodes, close Polar Flow and any other app using it, and switch Location ON in the phone settings (Android needs it for Bluetooth scanning).");
            }
        }
    };

    private static final Runnable reconnect = new Runnable() {
        @Override public void run() {
            synchronized (PolarH10.class) {
                if (!wanted) return;
                attempts++;
                log("RECONNECT attempt " + attempts);
                BluetoothAdapter ad = BluetoothAdapter.getDefaultAdapter();
                if (addr != null && ad != null && attempts <= 3) {
                    try { connect(ad.getRemoteDevice(addr)); return; } catch (Throwable t) { log("direct connect failed " + t); }
                }
                scan();
            }
        }
    };

    private static final Runnable notifyTick = new Runnable() {
        @Override public void run() {
            if (!wanted) return;
            DayLogService.refresh(app);
            H.postDelayed(this, 15000L);
        }
    };

    /** Every 2 s: if the stream has gone quiet, first restart it, then drop and reconnect. Never ends the recording by itself. */
    private static final Runnable watchdog = new Runnable() {
        @Override public void run() {
            synchronized (PolarH10.class) {
                if (!wanted) return;
                wakeTick();
                try {
                    if (recording && gatt != null && cpChar != null) {
                        long now = System.currentTimeMillis();
                        long ref = Math.max(lastFrameMs, cpOkMs);
                        long silence = ref > 0 ? now - ref : 0L;
                        int act = H10Watchdog.decide(silence, lastKickMs == 0L ? -1L : now - lastKickMs);
                        if (act == H10Watchdog.KICK) {
                            lastKickMs = now; kickPending = true;
                            log("WATCHDOG no data for " + (silence / 1000) + " s: restarting the ECG stream");
                            set("no data for " + (silence / 1000) + " s, restarting the stream");
                            writeCp(PolarPmd.START_ECG);
                        } else if (act == H10Watchdog.RECONNECT) {
                            lastKickMs = 0L; kickPending = false;
                            log("WATCHDOG still no data after " + (silence / 1000) + " s: reconnecting");
                            onLost(-1);
                        }
                    }
                } catch (Throwable t) { log("watchdog error " + t); }
                H.postDelayed(this, 2000L);
            }
        }
    };

    /** Seconds since the last ECG data (or -1 when nothing is flowing). */
    public static synchronized long lastDataAgeMs() { return (recording && lastFrameMs > 0) ? System.currentTimeMillis() - lastFrameMs : -1L; }

    /** One short line for the notification. */
    public static synchronized String shortStatus() {
        if (!wanted) return "off";
        if (!recording) return state;
        long age = lastDataAgeMs();
        String t = recordToFile ? ("recording " + (samples / 130L) + " s") : "preview";
        if (age > 5000L) t = "NO DATA " + (age / 1000L) + " s";
        if (lastHr > 0) t += ", HR " + lastHr;
        return t;
    }

    private static void scan() {
        BluetoothAdapter ad = BluetoothAdapter.getDefaultAdapter();
        if (ad == null) { failStop("Bluetooth is not available on this phone"); return; }
        // 0.5.18: with Android's "Bluetooth scanning" on, switching Bluetooth OFF leaves the BLE stack running (isEnabled() is false but scanning and GATT still work).
        // The MG side already relies on that. Treat it as usable instead of "switched off" (this stopped the H10 recorder at START and after every dropped link).
        boolean bleOnly = false;
        try { bleOnly = android.provider.Settings.Global.getInt(app.getContentResolver(), "ble_scan_always_enabled", 0) == 1; } catch (Throwable ignored) { }
        if (!ad.isEnabled() && bleOnly) log("BLE-ONLY mode: the Bluetooth switch is off but Android keeps the BLE stack running; scanning anyway");
        if (!ad.isEnabled() && !bleOnly) {
            // 0.5.14: Android's Bluetooth stack can switch itself off after a dropped H10 link (seen 4 times overnight on 18-19 Oct 2026). Do not end the
            // recording: wait and look again every 5 s, and carry on in a new file when Bluetooth is back. A START pressed with Bluetooth already off still stops with the message.
            if (wanted && everConnected) { set("Bluetooth is switched off, waiting for it to come back"); log("BT_OFF waiting"); H.removeCallbacks(reconnect); H.postDelayed(reconnect, 5000L); return; }
            failStop("Bluetooth is switched off. Turn it on (or switch on Bluetooth scanning in the phone's Location settings), then tap START again"); return;
        }
        BluetoothLeScanner sc = ad.getBluetoothLeScanner();
        if (sc == null) {
            BtRecovery.bad(app, "h10", new BtRecovery.Sink() { @Override public void log(String m) { PolarH10.log(m); } });   // 0.7.3: switches Bluetooth on after 30 s
            if (retryLater("Bluetooth scanner not ready")) return;
            failStop("Bluetooth scanner not available"); return;
        }
        BtRecovery.ok("h10");
        stopScan();
        scanCb = new ScanCallback() {
            @Override public void onScanResult(int type, ScanResult r) {
                String n = null;
                try { if (r.getScanRecord() != null) n = r.getScanRecord().getDeviceName(); } catch (Throwable ignored) { }
                try { if (n == null) n = r.getDevice().getName(); } catch (Throwable ignored) { }
                if (n != null && n.startsWith("Polar H10")) {
                    synchronized (PolarH10.class) {
                        if (!scanning) return;
                        stopScan();
                        log("SCAN found " + n + " " + r.getDevice().getAddress() + " rssi " + r.getRssi());
                        seen1511 = true;      // 0.151.1 DATAFIX
                        connect(r.getDevice());
                    }
                }
            }
            @Override public void onScanFailed(int code) {
                synchronized (PolarH10.class) { log("SCAN failed " + code); scanning = false; if (retryLater("Scan failed (code " + code + ")")) return; failStop("Scan failed (code " + code + "). Is Location switched ON?"); }
            }
        };
        try {
            sc.startScan(null, new ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build(), scanCb);
            scanning = true; log("SCAN started");
            H.postDelayed(scanTimeout, 25000L);
        } catch (Throwable t) { if (retryLater("Could not start scanning")) return; failStop("Could not start scanning: " + t); }
    }

    private static void stopScan() {
        H.removeCallbacks(scanTimeout);
        if (!scanning) return;
        scanning = false;
        try {
            BluetoothAdapter ad = BluetoothAdapter.getDefaultAdapter();
            if (ad != null && ad.getBluetoothLeScanner() != null && scanCb != null) ad.getBluetoothLeScanner().stopScan(scanCb);
        } catch (Throwable ignored) { }
    }

    private static boolean seen1511 = false;      // 0.151.1 DATAFIX: a scan has just seen this H10 (else the saved address is tried)
    private static void connect(BluetoothDevice d) {
        addr = d.getAddress();
        try { app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("addr", addr).apply(); } catch (Throwable ignored) { }   // 0.5.19: remembered, so START and reconnects need no scan
        closeGatt();
        // was: set("found H10, connecting");      // 0.151.1 DATAFIX (was)
        set(seen1511 ? "found H10, connecting" : "trying the saved H10"); seen1511 = false;      // 0.151.1 DATAFIX
        log("CONNECT " + addr);
        try { gatt = d.connectGatt(app, false, CB, BluetoothDevice.TRANSPORT_LE); }
        catch (Throwable t) { if (retryLater("connect failed: " + t)) return; failStop("connect failed: " + t); return; }
        if (gatt == null) {   // 0.5.17: Android returns nothing when Bluetooth is off or restarting
            log("CONNECT returned nothing (Bluetooth off or restarting)");
            BtRecovery.bad(app, "h10", new BtRecovery.Sink() { @Override public void log(String m) { PolarH10.log(m); } });   // 0.7.3
            if (retryLater("Bluetooth not ready")) return;
            failStop("connect failed: Bluetooth gave no connection"); return;
        }
        H.removeCallbacks(connectTimeout);
        H.postDelayed(connectTimeout, 30000L);
    }

    /** 0.5.14: a connect that never gets any answer (seen 00:24-00:44 UTC on 19 Oct 2026, 20 minutes stuck on "found H10, connecting") is dropped after 30 s and retried. */
    private static final Runnable connectTimeout = new Runnable() {
        @Override public void run() {
            synchronized (PolarH10.class) {
                if (!wanted || gatt == null || linkUp) return;
                log("CONNECT timeout: no answer from the phone's Bluetooth after 30 s");
                closeGatt();
                H.removeCallbacks(reconnect);
                H.postDelayed(reconnect, 5000L);
            }
        }
    };

    /** 0.5.19: connect to the saved H10 address with autoConnect, so Android connects as soon as the strap answers. Needs no scan, so it also works in BLE-only mode. */
    private static void connectAuto() {
        BluetoothAdapter ad = BluetoothAdapter.getDefaultAdapter();
        if (ad == null || addr == null) { scan(); return; }
        try {
            closeGatt();
            set("waiting for your H10 (put the strap on with wet electrodes)");
            log("CONNECT_AUTO " + addr);
            gatt = ad.getRemoteDevice(addr).connectGatt(app, true, CB, BluetoothDevice.TRANSPORT_LE);
        } catch (Throwable t) { log("CONNECT_AUTO failed " + t); gatt = null; }
        H.removeCallbacks(autoTimeout);
        H.postDelayed(autoTimeout, 60000L);
    }

    private static final Runnable autoTimeout = new Runnable() {
        @Override public void run() {
            synchronized (PolarH10.class) {
                if (!wanted || linkUp) return;
                log("CONNECT_AUTO timeout after 60 s");
                closeGatt();
                H.removeCallbacks(reconnect);
                H.postDelayed(reconnect, 3000L);
            }
        }
    };

    private static void closeGatt() {
        steps.clear(); cpChar = null; linkUp = false;
        if (accSession) accLinkGone();      // 0.137.0 ACC: every ACC step starts again on the next link
        if (recSession) recLinkGone();      // 0.139.0 H10REC: the H10 memory's running step ends; it is checked again on the next link
        if (gatt != null) { try { gatt.disconnect(); } catch (Throwable ignored) { } try { gatt.close(); } catch (Throwable ignored) { } gatt = null; }
    }

    // ------------------------------------------------------------------ the Bluetooth callbacks

    private static final BluetoothGattCallback CB = new BluetoothGattCallback() {
        @Override public void onConnectionStateChange(BluetoothGatt g, int status, int newState) {
            synchronized (PolarH10.class) {
                log("STATE status=" + status + " newState=" + newState);
                if (g != gatt) return;
                if (newState == BluetoothProfile.STATE_CONNECTED && status == BluetoothGatt.GATT_SUCCESS) {
                    linkUp = true;
                    BtRecovery.ok("h10");
                    set("connected, setting up");
                    H.postDelayed(new Runnable() { @Override public void run() {
                        synchronized (PolarH10.class) {
                            if (gatt == null) return;
                            boolean ok = false;
                            try { ok = gatt.requestMtu(232); } catch (Throwable ignored) { }
                            log("MTU request " + ok);
                            if (!ok) gatt.discoverServices();
                        }
                    } }, 400L);
                } else if (newState == BluetoothProfile.STATE_DISCONNECTED || status != BluetoothGatt.GATT_SUCCESS) {
                    onLost(status);
                }
            }
        }

        @Override public void onMtuChanged(BluetoothGatt g, int mtu, int status) {
            synchronized (PolarH10.class) {
                log("MTU " + mtu + " status " + status);
                if (recSession && g == gatt && status == BluetoothGatt.GATT_SUCCESS) recMtu = mtu;      // 0.139.0 H10REC: the file service's frames are ATT MTU - 3 bytes
                if (g == gatt) g.discoverServices();
            }
        }

        @Override public void onServicesDiscovered(BluetoothGatt g, int status) {
            synchronized (PolarH10.class) {
                if (g != gatt) return;
                log("SERVICES status " + status);
                BluetoothGattService pmd = g.getService(PMD_SERVICE);
                if (pmd == null) { failStop("This strap has no ECG service (not an H10, or firmware older than 3.0.35). Update it in the Polar Flow app."); return; }
                final BluetoothGattCharacteristic cp = pmd.getCharacteristic(PMD_CP), data = pmd.getCharacteristic(PMD_DATA);
                BluetoothGattService hrs = g.getService(HR_SERVICE);
                final BluetoothGattCharacteristic hr = hrs == null ? null : hrs.getCharacteristic(HR_MEAS);
                if (cp == null || data == null) { failStop("ECG characteristics missing"); return; }
                cpChar = cp;
                steps.clear();
                steps.add(new Runnable() { @Override public void run() { enable(cp, true); } });
                steps.add(new Runnable() { @Override public void run() { enable(data, false); } });
                if (hr != null) steps.add(new Runnable() { @Override public void run() { enable(hr, false); } });
                steps.add(new Runnable() { @Override public void run() {
                    set("starting ECG");
                    log("TX start ECG " + PolarPmd.hex(PolarPmd.START_ECG, 20));
                    if (!writeCp(PolarPmd.START_ECG)) failStop("could not send the ECG start command");
                } });
                nextStep();
            }
        }

        @Override public void onDescriptorWrite(BluetoothGatt g, BluetoothGattDescriptor d, int status) {
            synchronized (PolarH10.class) {
                log("CCCD " + d.getCharacteristic().getUuid().toString().substring(4, 8) + " status " + status);
                if (g != gatt) return;
                if (recSession && recOwns(d.getCharacteristic().getUuid())) { recSwitched(d.getCharacteristic().getUuid(), status); return; }      // 0.139.0 H10REC: its own switches never reach failStop / nextStep
                if (status != BluetoothGatt.GATT_SUCCESS) { failStop("could not switch on notifications (status " + status + ")"); return; }
                nextStep();
            }
        }

        @Override public void onCharacteristicWrite(BluetoothGatt g, BluetoothGattCharacteristic c, int status) {
            synchronized (PolarH10.class) {
                log("WRITE " + c.getUuid().toString().substring(4, 8) + " status " + status);
                if (recSession && g == gatt && H10Psftp.MTU.equals(c.getUuid())) { recWritten(status); return; }      // 0.139.0 H10REC: its frames never reach the ECG start's failStop
                if (status != BluetoothGatt.GATT_SUCCESS && wanted && g == gatt && !recording) failStop("ECG start was refused by the strap (write status " + status + ")");
                if (accSession && g == gatt && PMD_CP.equals(c.getUuid())) accWritten(status);      // 0.137.0 ACC: the control point is free again
            }
        }

        @SuppressWarnings("deprecation")
        @Override public void onCharacteristicChanged(BluetoothGatt g, BluetoothGattCharacteristic c) {
            if (Build.VERSION.SDK_INT < 33) route(c.getUuid(), c.getValue());
        }

        @Override public void onCharacteristicChanged(BluetoothGatt g, BluetoothGattCharacteristic c, byte[] value) {
            route(c.getUuid(), value);
        }
    };

    private static void route(UUID u, byte[] v) {
        synchronized (PolarH10.class) {
            if (recSession && (H10Psftp.MTU.equals(u) || H10Psftp.D2H.equals(u))) { recNotify(u, v); return; }      // 0.139.0 H10REC: the file service's notifications (also during its STOP sequence)
            if (!wanted) return;
            if (PMD_DATA.equals(u)) onData(v);
            else if (PMD_CP.equals(u)) onCp(v);
            else if (HR_MEAS.equals(u)) onHr(v);
        }
    }

    private static void nextStep() {
        Runnable r = steps.poll();
        if (r != null) r.run();
    }

    private static void enable(BluetoothGattCharacteristic c, boolean indicate) {
        try {
            gatt.setCharacteristicNotification(c, true);
            BluetoothGattDescriptor d = c.getDescriptor(CCCD);
            d.setValue(indicate ? BluetoothGattDescriptor.ENABLE_INDICATION_VALUE : BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE);
            if (!gatt.writeDescriptor(d)) failStop("could not write the notification switch");
        } catch (Throwable t) { failStop("notification setup failed: " + t); }
    }

    private static boolean writeCp(byte[] cmd) {
        if (gatt == null || cpChar == null) return false;
        try {
            cpChar.setWriteType(BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT);
            cpChar.setValue(cmd);
            cpOpen = true;      // 0.137.0 ACC: read only by the ACC steps (accPump)
            return gatt.writeCharacteristic(cpChar);
        } catch (Throwable t) { log("writeCp failed " + t); return false; }
    }

    // ------------------------------------------------------------------ incoming data

    private static void onCp(byte[] v) {
        log("CP " + PolarPmd.hex(v, 24));
        int[] r = PolarPmd.parseCp(v);
        if (r == null) return;
        if (accSession && r[1] == H10Acc.TYPE) { onAccCp(v, r); return; }      // 0.137.0 ACC: replies for ACC (type 2) never reach the ECG branch
        if (r[0] == 2 && r[1] == 0) {
            if (kickPending) {                                   // reply to the watchdog's restart: log it, never stop the recording over it
                kickPending = false; log("watchdog restart reply: code " + r[2] + (r[2] == 0 ? " (stream restarted)" : " (" + PolarPmd.statusText(r[2]) + ")"));
                if (r[2] == 0) cpOkMs = System.currentTimeMillis();
                if (r[2] == 0 && accSession) accAfterKick();      // 0.137.0 ACC: ACC too, when it has sent nothing for 8 s
                return;
            }
            if (r[2] == 0) { recording = true; attempts = 0; everConnected = true; cpOkMs = System.currentTimeMillis(); set(recordToFile ? "RECORDING ECG" : "PREVIEW (live trace only, nothing saved)"); }
            else failStop("ECG start refused, code " + r[2] + ": " + PolarPmd.statusText(r[2]));
            if (r[2] == 0 && accSession) accBegin();      // 0.137.0 ACC: the ECG runs: ask the ACC settings (once per link)
        }
    }

    private static void onHr(byte[] v) {
        PolarPmd.Hr h = PolarPmd.parseHr(v);
        if (h == null) return;
        lastHr = h.bpm;
        if (BodyLink.on) BodyLink.hr(h.bpm);      // 0.153.0 BODYLINK
        if (h.rrMs.length == 0) return;
        try {
            if (rrW == null) {
                rrW = new BufferedWriter(new FileWriter(new File(app.getExternalFilesDir(null), "h10_rr_" + sessionStamp + ".csv"), true));
                rrW.write("phone_ms,bpm,rr_ms\n");
            }
            long now = System.currentTimeMillis();
            for (double rr : h.rrMs) rrW.write(now + "," + h.bpm + "," + String.format(Locale.US, "%.1f", rr) + "\n");
            rrW.flush();
        } catch (Throwable t) { log("rr write failed " + t); }
    }

    private static void onData(byte[] v) {
        if (accSession && v != null && v.length > 0 && (v[0] & 0xFF) == H10Acc.TYPE) { onAcc(v); return; }      // 0.137.0 ACC: type 2 frames go to the ACC file, never the ECG path
        PolarPmd.Ecg e = PolarPmd.parseEcg(v);
        if (e == null) {
            if (unknownLogged++ < 3) log("DATA not an ECG frame: " + PolarPmd.hex(v, 24));
            return;
        }
        long now = System.currentTimeMillis();
        if (!recording) { recording = true; attempts = 0; everConnected = true; set(recordToFile ? "RECORDING ECG" : "PREVIEW (live trace only, nothing saved)"); }
        int n = e.uv.length, lo = Integer.MAX_VALUE, hi = Integer.MIN_VALUE;
        for (int i = 0; i < n; i++) {
            ring[(int) (ringCount % RING)] = e.uv[i]; ringCount++;
            if (e.uv[i] < lo) lo = e.uv[i];
            if (e.uv[i] > hi) hi = e.uv[i];
        }
        frames++; lastFrameMs = now; lastP2p = hi - lo; lastKickMs = 0L; kickPending = false;
        if (frames == 1) log("first ECG frame: " + n + " samples, sensor time " + e.tsNs + " ns, first values " + e.uv[0] + " " + (n > 1 ? e.uv[1] : 0) + " " + (n > 2 ? e.uv[2] : 0));
        if (!recordToFile) return;
        if (readingsOnly && now > ecgUntilMs) { if (ecgW != null) closeEcgFile(); return; }
        try {
            if (ecgW != null && now - segStartMs > 30L * 60L * 1000L) { log("rolling to a new ECG file (30 min)"); closeEcgFile(); }
            if (ecgW == null) {
                File f = new File(app.getExternalFilesDir(null), "h10_ecg_" + (now / 1000L) + ".csv");
                ecgPath = f.getName();
                ecgW = new BufferedWriter(new FileWriter(f, true));
                ecgW.write("phone_ms,sample_time_ns,uV\n");
                samples = 0L; segStartMs = now;
                log("ECG file " + f.getAbsolutePath());
            }
            StringBuilder sb = new StringBuilder(n * 28);
            for (int i = 0; i < n; i++) sb.append(now).append(',').append(PolarPmd.sampleNs(e.tsNs, n, i)).append(',').append(e.uv[i]).append('\n');
            ecgW.write(sb.toString()); ecgW.flush();
            samples += n;
        } catch (Throwable t) { failStop("could not write the ECG file: " + t); }
    }

    // 0.137.0 ACC begin: the accelerometer's steps. All run inside the class lock (callbacks, the Handler runnables below, stop()); none of them stops, restarts or reconnects
    // the ECG, changes recording / lastFrameMs / cpOkMs / kickPending, or calls failStop / onLost / closeGatt / closeEcgFile: a refused, failed or silent ACC is a log line.
    private static final Runnable accTimeout = new Runnable() { @Override public void run() { synchronized (PolarH10.class) { accOverdue(); } } };
    private static final Runnable accRetry = new Runnable() { @Override public void run() { synchronized (PolarH10.class) { accPump(); } } };

    /** The ECG start was accepted: ask the H10's ACC settings (once per link). */
    private static void accBegin() {
        if (!accSession || accStep != H10Acc.IDLE) return;
        accStep = H10Acc.ASK; accTries = 0;
        accPump();
    }

    /** Sends the ACC write that is due (stop, settings request, start) once the previous control-point write has called back (else again in 0.5 s; after 2 s it is tried anyway;
     *  a write Android does not take is tried again every 0.5 s, 10 times, then ACC is given up for this link). */
    private static void accPump() {
        H.removeCallbacks(accRetry);
        if (!accSession || gatt == null || cpChar == null) return;
        boolean stop = accStopPending;
        if (!stop && (!wanted || (accStep != H10Acc.ASK && accStep != H10Acc.START))) return;
        if (cpOpen && accTries < 4) { accTries++; H.postDelayed(accRetry, 500L); return; }
        byte[] cmd = stop ? H10Acc.STOP : accStep == H10Acc.ASK ? H10Acc.GET_SETTINGS : H10Acc.start(accCfg[0], accCfg[1], accCfg[2]);
        if (!writeCp(cmd)) {
            cpOpen = false;
            if (++accTries <= 14) { H.postDelayed(accRetry, 500L); return; }
            if (stop) { accStopPending = false; log("ACC stop not sent (Bluetooth busy): the H10 ends ACC when the link closes"); }
            else accGiveUp((accStep == H10Acc.ASK ? "settings request" : "start") + " not sent (Bluetooth busy)");
            return;
        }
        accTries = 0; accWriteOpen = true;
        if (stop) {
            accStopPending = false; accStep = H10Acc.STOPPED;
            log("TX stop ACC " + PolarPmd.hex(cmd, 20) + " (" + accFrames + " ACC frames since START, " + accUnwritten + " samples not written: no ECG file open)");
            return;
        }
        if (accStep == H10Acc.ASK) { accStep = H10Acc.ASKED; log("TX ACC settings request " + PolarPmd.hex(cmd, 20)); }
        else { accStep = H10Acc.SENT; log("TX start ACC " + H10Acc.cfgText(accCfg) + ": " + PolarPmd.hex(cmd, 20)); }
        H.removeCallbacks(accTimeout); H.postDelayed(accTimeout, H10Acc.REPLY_MS);
    }

    /** A control-point write called back: the control point is free; a failed ACC write ends ACC for this link (one log line); the next ACC write, if one is due, goes out. */
    private static void accWritten(int status) {
        cpOpen = false;
        if (accWriteOpen) {
            accWriteOpen = false;
            if (status != BluetoothGatt.GATT_SUCCESS && accStep != H10Acc.STOPPED) { accGiveUp("write status " + status); return; }
        }
        accPump();
    }

    /** A control-point reply for ACC: settings (op 1) -> the start; start (op 2) -> on, or one line and given up. A stop reply (op 3) only has onCp's CP line. */
    private static void onAccCp(byte[] v, int[] r) {
        int was = accStep;
        if (r[0] == 1 && was == H10Acc.ASKED) {
            H.removeCallbacks(accTimeout);
            H10Acc.Settings s = H10Acc.parseSettings(v);
            accCfg = H10Acc.choose(s);
            if (s != null && s.ok()) log("ACC settings: " + H10Acc.describe(s) + "; chosen " + H10Acc.cfgText(accCfg));
            else log("ACC settings refused, code " + r[2] + " (" + PolarPmd.statusText(r[2]) + "): trying " + H10Acc.cfgText(accCfg));
            accStep = H10Acc.afterReply(was, 1, r[2], accRestart);
            accTries = 0; accPump();
        } else if (r[0] == 2 && was == H10Acc.SENT) {
            H.removeCallbacks(accTimeout);
            accStep = H10Acc.afterReply(was, 2, r[2], accRestart);
            if (r[2] == 0) log("ACC started" + (accRestart ? " again" : "") + ": " + H10Acc.cfgText(accCfg) + ", written to h10_acc_<s>.csv beside each ECG file");
            else if (accRestart) log("ACC restart refused, code " + r[2] + " (" + PolarPmd.statusText(r[2]) + "): left as it was");
            else accGiveUp("start refused, code " + r[2] + ": " + PolarPmd.statusText(r[2]));
            accRestart = false;
        }
    }

    /** No reply in REPLY_MS: a settings request -> the start with 25 Hz / 16 bit / 8 G; a start -> UNSURE (its frames are written if they come). */
    private static void accOverdue() {
        int was = accStep;
        if (was == H10Acc.ASKED) { accCfg = H10Acc.choose(null); log("ACC settings: no reply in " + (H10Acc.REPLY_MS / 1000L) + " s: trying " + H10Acc.cfgText(accCfg)); }
        else if (was == H10Acc.SENT) log("ACC start: no reply in " + (H10Acc.REPLY_MS / 1000L) + " s: its frames are written if they come");
        else return;
        cpOpen = false; accWriteOpen = false; accRestart = false;
        accStep = H10Acc.afterTimeout(was);
        accTries = 0; accPump();
    }

    /** After the watchdog restarted the ECG stream (reply ok): start ACC again when it was running and has sent nothing for 8 s. */
    private static void accAfterKick() {
        if (!accSession) return;
        long since = accLastMs > 0L ? System.currentTimeMillis() - accLastMs : -1L;
        if (!H10Acc.restartAfterKick(accStep, since)) return;
        log("ACC sent nothing for " + (since < 0L ? "this whole link" : (since / 1000L) + " s") + " when the ECG stream was restarted: starting ACC again");
        accRestart = true; accStep = H10Acc.START; accTries = 0;
        accPump();
    }

    /** STOP: 03 02 after the ECG stop's write has called back (finishStop closes the link 600 ms after STOP in any case, and the H10 ends ACC with the link). */
    private static void accStopAfterEcg() {
        if (!accSession) return;
        H.removeCallbacks(accTimeout);
        if (!H10Acc.stopNeeded(accStep)) { if (accStep != H10Acc.FAILED) accStep = H10Acc.STOPPED; return; }
        accStopPending = true; accTries = 0;
        accPump();
    }

    private static void accGiveUp(String why) {
        H.removeCallbacks(accTimeout); H.removeCallbacks(accRetry);
        accStep = H10Acc.FAILED; accWhy = why; accRestart = false;
        log("ACC not running: " + why + ". The ECG recording carries on without it");
    }

    /** The link is closed (reconnect, STOP, failure): every ACC step starts again on the next link. The ACC file is closed with the ECG file (closeEcgFile). */
    private static void accLinkGone() {
        H.removeCallbacks(accTimeout); H.removeCallbacks(accRetry);
        if (accStopPending) log("ACC stop not sent before the link closed: the H10 ends ACC with the link");
        accStep = H10Acc.IDLE; accTries = 0; cpOpen = false; accWriteOpen = false; accStopPending = false; accRestart = false;
    }

    /** One ACC data frame: x, y, z to h10_acc_<s>.csv beside the open ECG file (opened with the first ACC frame after the ECG file opened); nothing when no ECG file is open
     *  (preview, readings-only gate, before the first ECG frame: counted). Never touches the ECG state, the watchdog or the wake lock; a write error stops ACC writing only. */
    private static void onAcc(byte[] v) {
        H10Acc.Frame f = H10Acc.parse(v);
        if (f.why != H10Acc.OK) { if (accBadLogged++ < 3) log("ACC frame skipped (" + H10Acc.whyText(f.why) + "): " + PolarPmd.hex(v, 24)); return; }
        long now = System.currentTimeMillis();
        accFrames++; accLastMs = now;
        if (BodyLink.on) BodyLink.acc(v, f.tsNs);      // 0.153.0 BODYLINK
        if (accFrames == 1) log("first ACC frame: " + f.n + " samples, " + f.bits + " bit, sensor time " + f.tsNs + " ns, first x y z " + f.x[0] + " " + f.y[0] + " " + f.z[0] + " mG");
        if (accDead || !recordToFile || ecgW == null) { accUnwritten += f.n; return; }
        try {
            if (accW == null) {
                String nm = H10Acc.pairName(ecgPath);
                File af = new File(app.getExternalFilesDir(null), nm != null ? nm : H10Acc.PREFIX + (now / 1000L) + H10Acc.SUFFIX);
                boolean fresh = !af.exists() || af.length() == 0L;
                accPath = af.getName();
                accW = new BufferedWriter(new FileWriter(af, true));
                if (fresh) accW.write(H10Acc.HEADER + "\n");
                accSamples = 0L;
                accPrevNs = 0L; accGaps = 0; accLostNs = 0L;      // 0.151.1 DATAFIX
                log("ACC file " + af.getAbsolutePath());
            }
            { long gap = H10Acc.lostNs(accSamples > 0L ? accPrevNs : 0L, f, accCfg[0]); if (gap > 0L) { accGaps++; accLostNs += gap; } accPrevNs = f.tsNs; }      // 0.151.1 DATAFIX
            accW.write(H10Acc.rows(now, f, accCfg[0])); accW.flush();
            accSamples += f.n;
        } catch (Throwable t) {
            accDead = true; closeAccFile();
            log("ACC file write failed (" + t + "): no more ACC is written in this session; the ECG carries on");
        }
    }

    private static void closeAccFile() {
        // was: try { if (accW != null) { accW.close(); log("ACC file closed, " + accSamples + " samples"); } } catch (Throwable ignored) { }      // 0.151.1 DATAFIX (was)
        try { if (accW != null) { accW.close(); log("ACC file closed, " + accSamples + " samples" + H10Acc.lostText(accGaps, accLostNs)); } } catch (Throwable ignored) { }      // 0.151.1 DATAFIX
        accW = null;
    }

    // 0.137.0 ACC end
    // 0.139.0 H10REC begin: the H10 memory backup's glue (H10Rec decides every step, H10Psftp holds the bytes). All of it runs inside the class lock (callbacks, the two Handler runnables below,
    // start(), stop(), finishStop()). It writes only the rec* fields and the H10's file service (its own two notification switches and its request characteristic); it never stops, restarts
    // or reconnects the ECG, never writes an ECG / ACC / link / watchdog / wake-lock field, never calls failStop, onLost, closeGatt, closeEcgFile, set, writeCp or wakeTick: a refused,
    // failed or missing H10 memory is an 'H10MEM' log line. One exception, on purpose: when its STOP sequence is over it calls finishStop, as stop() did 600 ms after STOP before, and only
    // while no new START came (!wanted) and the duty is still its own (recNeedFinish).
    static volatile boolean recOn = true;                  // the setting 'H10 memory backup' (prefs h10 / rec, default ON)
    static boolean recPref(Context c) { return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("rec", true); }
    static String recNote(Context c) { try { String n = c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(H10Rec.K_NOTE, ""); return n == null ? "" : n; } catch (Throwable t) { return ""; } }      // 0.151.0 H10MEMFIX
    static void setRec(Context c, boolean v) { c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("rec", v).apply(); recOn = v; }
    private static boolean recSession = false;             // the setting at START and a recording (not a preview): false = the 0.138.0 recorder exactly
    private static boolean recBegun = false;               // H10Rec.begin was called on this link
    private static boolean recNeedFinish = false;          // the STOP sequence holds the duty to call finishStop
    private static long recUpMs = 0L;                      // when the tick first saw the ECG up on this link (0 = not yet)
    private static long recGapFrom = 0L;                   // the last ECG frame before the previous link closed (0 = none: first link)
    private static int recMtu = 23;                        // this link's ATT MTU (onMtuChanged)
    private static final H10Rec rec = new H10Rec(new H10Rec.Port() {
        @Override public boolean notifyOn(UUID ch) {
            BluetoothGattCharacteristic c = recChar(ch);
            if (c == null || !recLinkFree()) return false;
            try {
                BluetoothGattDescriptor d = c.getDescriptor(CCCD);
                if (d == null || !gatt.setCharacteristicNotification(c, true)) return false;
                boolean ind = (c.getProperties() & BluetoothGattCharacteristic.PROPERTY_NOTIFY) == 0 && (c.getProperties() & BluetoothGattCharacteristic.PROPERTY_INDICATE) != 0;      // as the SDK: notify when offered, else indicate
                d.setValue(ind ? BluetoothGattDescriptor.ENABLE_INDICATION_VALUE : BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE);
                return gatt.writeDescriptor(d);
            } catch (Throwable t) { log("H10MEM notification switch not sent: " + t); return false; }
        }
        @Override public boolean write(byte[] frame, boolean withResponse) {
            BluetoothGattCharacteristic c = recChar(H10Psftp.MTU);
            if (c == null || !recLinkFree()) return false;
            try {
                boolean quiet = !withResponse && (c.getProperties() & BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE) != 0;      // as the SDK: without response when the characteristic allows it
                c.setWriteType(quiet ? BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE : BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT);
                c.setValue(frame);
                return gatt.writeCharacteristic(c);
            } catch (Throwable t) { log("H10MEM frame not sent: " + t); return false; }
        }
        @Override public void log(String s) { PolarH10.log(s); }
        @Override public File dir() { return app.getExternalFilesDir(null); }
        @Override public String get(String k) { try { return app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(k, ""); } catch (Throwable t) { return ""; } }
        @Override public void put(String k, String v) { try { app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(k, v).apply(); } catch (Throwable ignored) { } }
        @Override public void stopDone() { H.post(recFinish); }
    }, null);

    /** Once a second while a recording session with the setting runs (and during the STOP sequence): begin on a ready link, then H10Rec's timeouts and retries. */
    private static final Runnable recTick = new Runnable() { @Override public void run() { synchronized (PolarH10.class) { recTickNow(); } } };
    /** The end of the STOP sequence (or its safety limit): finishStop as stop() did before, unless a new START came or someone else already finished. */
    private static final Runnable recFinish = new Runnable() { @Override public void run() { synchronized (PolarH10.class) {
        if (wanted || !recNeedFinish) return;
        recNeedFinish = false;
        log("H10MEM closing the link (STOP)");
        finishStop();
    } } };

    /** START, or a preview turned into a recording: the H10 memory starts again from nothing; only a recording with the setting on uses it. */
    private static void recSessionStart() {
        H.removeCallbacks(recTick); H.removeCallbacks(recFinish);
        recBegun = false; recNeedFinish = false; recUpMs = 0L; recGapFrom = 0L;
        try { rec.reset(); if (recSession) rec.start(System.currentTimeMillis()); } catch (Throwable t) { log("H10MEM internal error " + t); }
        if (recSession) H.postDelayed(recTick, 1000L);
    }

    private static void recTickNow() {
        if (!recSession) return;
        long now = System.currentTimeMillis();
        try {
            if (wanted && recording && gatt != null && linkUp && !recBegun) {
                if (recUpMs == 0L) recUpMs = now;
                boolean accBusy = accSession && (accStep == H10Acc.ASK || accStep == H10Acc.ASKED || accStep == H10Acc.START || accStep == H10Acc.SENT);
                if (H10Rec.ready(recUpMs, now, accBusy)) {
                    recBegun = true;
                    long gap = recGapFrom > 0L ? Math.max(0L, recUpMs - recGapFrom) : -1L;
                    boolean bonded = false;
                    try { bonded = gatt.getDevice().getBondState() == BluetoothDevice.BOND_BONDED; } catch (Throwable ignored) { }
                    rec.begin(now, recChar(H10Psftp.MTU) != null, recMtu, gap, bonded);
                }
            }
            rec.tick(now);
        } catch (Throwable t) { log("H10MEM internal error " + t); }
        if (recSession && (wanted || rec.stopActive)) { H.removeCallbacks(recTick); H.postDelayed(recTick, 1000L); }
    }

    /** The file service's characteristic u on this link (null: no link, no service). */
    private static BluetoothGattCharacteristic recChar(UUID u) {
        if (gatt == null) return null;
        try { BluetoothGattService s = gatt.getService(H10Psftp.SERVICE); return s == null ? null : s.getCharacteristic(u); } catch (Throwable t) { return null; }
    }

    /** May the H10 memory write now? The link is up; while recording: the ECG has started, ACC is not mid-setup and has no control-point write open, and the ECG is not silent
     *  for more than 5 s (the watchdog's turn). During the STOP sequence (!wanted) the ECG is stopped: only an open ACC write waits. Read only. */
    private static boolean recLinkFree() {
        if (gatt == null || !linkUp) return false;
        if (accSession && (cpOpen || accStopPending)) return false;
        if (!wanted) return true;
        if (!recording) return false;
        if (accSession && (accStep == H10Acc.ASK || accStep == H10Acc.ASKED || accStep == H10Acc.START || accStep == H10Acc.SENT)) return false;
        long ref = Math.max(lastFrameMs, cpOkMs);
        return ref <= 0L || System.currentTimeMillis() - ref <= 5000L;
    }

    private static boolean recOwns(UUID u) { return H10Psftp.MTU.equals(u) || H10Psftp.D2H.equals(u); }

    private static void recSwitched(UUID u, int status) { try { rec.onNotifySwitch(u, status, System.currentTimeMillis()); } catch (Throwable t) { log("H10MEM internal error " + t); } }

    private static void recWritten(int status) { try { rec.onWritten(status, System.currentTimeMillis()); } catch (Throwable t) { log("H10MEM internal error " + t); } }

    private static void recNotify(UUID u, byte[] v) { try { rec.onNotify(u, v, System.currentTimeMillis()); } catch (Throwable t) { log("H10MEM internal error " + t); } }

    /** STOP with the link up: true when the H10 memory's STOP sequence runs first (it ends in finishStop through recFinish; a safety post does it 15 s after its limit at the latest). */
    private static boolean recAtStop() {
        boolean take = false;
        try { take = gatt != null && linkUp && rec.atStop(System.currentTimeMillis()); } catch (Throwable t) { log("H10MEM internal error " + t); }
        if (!take) return false;
        recNeedFinish = true;
        H.removeCallbacks(recTick); H.postDelayed(recTick, 1000L);
        H.postDelayed(recFinish, H10Rec.STOP_MS + 15000L);
        return true;
    }

    /** STOP with no working link (log line only). */
    private static void recUnreachable() { try { rec.unreachableAtStop(); } catch (Throwable t) { log("H10MEM internal error " + t); } }

    /** The link is closed: H10Rec ends its running step; the gap to the next link counts from this link's last ECG frame. A STOP sequence cut off here closes as before. */
    private static void recLinkGone() {
        if (recUpMs > 0L && lastFrameMs > 0L) recGapFrom = lastFrameMs;
        recUpMs = 0L; recBegun = false; recMtu = 23;
        boolean cut = false;
        try { cut = rec.linkGone(System.currentTimeMillis()); } catch (Throwable t) { log("H10MEM internal error " + t); }
        if (cut && recNeedFinish) H.post(recFinish);
    }

    /** finishStop runs (from the STOP sequence or any other path): the STOP duty is over; the tick stops. */
    private static void recFinishing() {
        recNeedFinish = false;
        H.removeCallbacks(recFinish); H.removeCallbacks(recTick);
        try { rec.recorderStopped(); } catch (Throwable t) { log("H10MEM internal error " + t); }
    }
    // 0.139.0 H10REC end
    // ------------------------------------------------------------------ losing and ending

    private static void onLost(int status) {
        closeGatt();
        closeEcgFile();
        recording = false;
        if (!wanted) return;
        if (!everConnected && attempts >= 2) { failStop("could not connect to the H10 (status " + status + "). If Android said it could not pair (incorrect PIN), forget the H10: Settings > Connected devices > Bluetooth > Polar H10 > Forget, then try again. Otherwise close Polar Flow / other apps using it."); return; }
        set("connection lost (status " + status + "), reconnecting");
        log("LOST status " + status);
        H.removeCallbacks(reconnect);
        // 0.5.14: after status 133 (generic GATT error) wait a little longer each time, up to 30 s, instead of hammering the Bluetooth stack every 3 s
        H.postDelayed(reconnect, status == 133 ? Math.min(30000L, 3000L + 4000L * attempts) : 3000L);
    }

    // ------------------------------------------------------------------ 0.125.0: CPU wake lock while a recording is wanted (WakeHold decides; the one deliberate change to this BLE layer)
    private static android.os.PowerManager.WakeLock wakeLock;
    private static long wakeAtMs = -1L;                 // elapsedRealtime when the lock was last taken or renewed; -1 = not held
    private static boolean wakeFailed = false;           // taking the lock threw (e.g. permission missing): log once, carry on without it

    /** Takes, renews or gives back the PARTIAL wake lock as WakeHold says. Always with a timeout, so a crash cannot leak it. Never throws. */
    private static void wakeTick() {
        synchronized (PolarH10.class) {
            try {
                boolean want = wanted && recordToFile;
                if (want && wakeFailed) return;
                long ref = Math.max(lastFrameMs, sessionStamp * 1000L), silent = ref > 0L ? Math.max(0L, System.currentTimeMillis() - ref) : 0L;
                int act = WakeHold.decide(want, wakeAtMs, android.os.SystemClock.elapsedRealtime(), silent);
                if (act == WakeHold.NONE) return;
                if (act == WakeHold.RELEASE) {
                    if (wakeLock != null && wakeLock.isHeld()) wakeLock.release();
                    wakeAtMs = -1L; log(want ? "WAKELOCK released: no data for " + (silent / 60000L) + " min, taken again when data returns" : "WAKELOCK released");
                    return;
                }
                if (app == null) return;
                if (wakeLock == null) {
                    android.os.PowerManager pm = (android.os.PowerManager) app.getSystemService(Context.POWER_SERVICE);
                    if (pm == null) { wakeFailed = true; log("WAKELOCK error: no PowerManager"); return; }
                    wakeLock = pm.newWakeLock(android.os.PowerManager.PARTIAL_WAKE_LOCK, "mgecg:h10");
                    wakeLock.setReferenceCounted(false);
                }
                wakeLock.acquire(WakeHold.LOCK_MS);
                wakeAtMs = android.os.SystemClock.elapsedRealtime();
                log(act == WakeHold.ACQUIRE ? "WAKELOCK taken (timeout " + (WakeHold.LOCK_MS / 1000) + " s, renewed every " + (WakeHold.RENEW_MS / 1000) + " s, released after " + (WakeHold.SILENT_MAX_MS / 3600000L) + " h without data) doze=" + doze(app) + " batteryExempt=" + KeepAlive.batteryExempt(app) : "WAKELOCK renewed");
            } catch (Throwable t) {
                wakeFailed = true; wakeAtMs = -1L;
                log("WAKELOCK error " + t);
                try { if (wakeLock != null && wakeLock.isHeld()) wakeLock.release(); } catch (Throwable ignored) { }
            }
        }
    }

    private static boolean doze(Context c) { try { return ((android.os.PowerManager) c.getSystemService(Context.POWER_SERVICE)).isDeviceIdleMode(); } catch (Throwable t) { return false; } }

    // ------------------------------------------------------------------ 0.32.0: liveness check and Bluetooth state log
    private static boolean btReceiverOn = false;
    private static long aliveLogMs = 0L;
    private static final android.content.BroadcastReceiver btReceiver = new android.content.BroadcastReceiver() {
        @Override public void onReceive(Context c, android.content.Intent i) {
            try {
                int s = i.getIntExtra(android.bluetooth.BluetoothAdapter.EXTRA_STATE, -1), p = i.getIntExtra(android.bluetooth.BluetoothAdapter.EXTRA_PREVIOUS_STATE, -1);
                log("BLUETOOTH adapter state " + p + " -> " + s + " (10 off, 11 turning on, 12 on, 13 turning off, 14 BLE turning on, 15 BLE on, 16 BLE turning off)");
                if (s == android.bluetooth.BluetoothAdapter.STATE_ON) {
                    H.post(new Runnable() { @Override public void run() { synchronized (PolarH10.class) { if (wanted) { log("BLUETOOTH is back on: reconnecting"); onLost(-3); } } } });
                }
            } catch (Throwable ignored) { }
        }
    };

    /** Called after every strap history pull (and by the user): when the H10 has been silent for 60 s or more while recording, drop the link and reconnect. Logs every check, with Doze state. */
    public static void ensureAlive(final String why) {
        H.post(new Runnable() { @Override public void run() {
            synchronized (PolarH10.class) {
                if (!wanted) return;
                try {
                    long now = System.currentTimeMillis(), since = lastFrameMs > 0 ? now - lastFrameMs : -1L; boolean idle = false;
                    try { idle = ((android.os.PowerManager) app.getSystemService(Context.POWER_SERVICE)).isDeviceIdleMode(); } catch (Throwable ignored) { }
                    String st = "ALIVE-CHECK (" + why + ") recording=" + recording + " last data " + (since < 0 ? "none yet" : (since / 1000) + " s ago") + " doze=" + idle;
                    if (recording && gatt != null && since > 60000L) { log(st + ": silent, reconnecting"); lastKickMs = 0L; kickPending = false; onLost(-2); }
                    else if (now - aliveLogMs >= 600000L) { aliveLogMs = now; log(st); }           // 0.36.0: an ok check is logged at most every 10 minutes
                } catch (Throwable t) { log("alive check error " + t); }
            }
        } });
    }

    private static void failStop(String msg) {
        if (H10Retry.keep(wanted, frames > 0L, msg)) { retrySetup(msg); return; }      // 0.140.0 H10RETRY: a session that has received ECG is not ended by a failed link step: link dropped, reconnect with backoff (review 140 M4: first frame, not storage)
        log("FAIL " + msg);
        H.removeCallbacks(connectTimeout); H.removeCallbacks(autoTimeout);      // 0.154.0 H10STOP
        wanted = false;
        H.removeCallbacks(notifyTick); H.removeCallbacks(scanTimeout); H.removeCallbacks(reconnect); H.removeCallbacks(watchdog);
        stopScan();
        finishStop();
        set("STOPPED: " + msg);
    }

    // 0.140.0 H10RETRY begin: failStop's other road, for a session that has recorded (H10Retry.keep). The session stays (wanted, the wake lock, the watchdog, the H10 memory's session);
    // the link goes as onLost drops it (closeGatt also tells the accelerometer and the H10 memory, closeEcgFile closes the ECG / ACC files) and reconnect runs after the backoff.
    private static int retryFails = 0;
    private static long retryLastMs = 0L;
    private static void retrySetup(String msg) {
        retryFails = H10Retry.nextFails(retryFails, retryLastMs, H10Retry.okAfterData(cpOkMs, lastFrameMs), sessionStamp * 1000L);      // review 140 M4: reset only after 60 s of ECG data
        retryLastMs = System.currentTimeMillis();
        long d = H10Retry.delayMs(retryFails);
        log(H10Retry.line(msg, retryFails, d, accSession, recSession));
        stopScan();
        H.removeCallbacks(connectTimeout); H.removeCallbacks(autoTimeout);
        closeGatt();
        closeEcgFile();
        recording = false;
        set(H10Retry.status(msg, d));
        H.removeCallbacks(reconnect);
        H.postDelayed(reconnect, d);
    }

    // 0.140.0 H10RETRY end
    private static void finishStop() {
        synchronized (PolarH10.class) {
            wanted = false; recording = false;
            wakeTick();
            if (recSession) recFinishing();      // 0.139.0 H10REC: its STOP duty ends here (whoever called finishStop)
            try { if (btReceiverOn && app != null) { app.unregisterReceiver(btReceiver); } } catch (Throwable ignored) { } btReceiverOn = false;
            closeGatt();
            closeEcgFile();
            try { if (rrW != null) { rrW.close(); } } catch (Throwable ignored) { } rrW = null;
            try { if (evW != null) { evW.close(); } } catch (Throwable ignored) { } evW = null;
            if (app != null) { try { if (!DayLog.enabled(app)) DayLogService.stop(app); } catch (Throwable ignored) { } }
            if (!state.startsWith("STOPPED")) state = "stopped";
            log("STOPPED");
            try { if (logW != null) { logW.flush(); } } catch (Throwable ignored) { }
        }
    }

    private static void closeEcgFile() {
        try { if (ecgW != null) { ecgW.close(); log("ECG file closed, " + samples + " samples"); } } catch (Throwable ignored) { }
        ecgW = null;
        closeAccFile();      // 0.137.0 ACC: the ACC file closes with its ECG file (nothing to do when none is open)
    }

    // ------------------------------------------------------------------ small helpers

    private static void set(String s) { state = s; log("STATUS " + s); }

    private static void openLog() {
        try {
            if (logW != null) { try { logW.close(); } catch (Throwable ignored) { } }
            logW = new BufferedWriter(new FileWriter(new File(app.getExternalFilesDir(null), "h10_log_" + sessionStamp + ".txt"), true));
        } catch (Throwable ignored) { logW = null; }
    }

    private static void log(String s) {
        String line = String.format(Locale.UK, "%tT.%<tL ", System.currentTimeMillis()) + s;
        tail.addLast(line); while (tail.size() > 60) tail.removeFirst();
        try { if (logW != null) { logW.write(System.currentTimeMillis() + "\t" + s + "\n"); logW.flush(); } } catch (Throwable ignored) { }
    }
}


/** Signal-quality maths for the live H10 trace. Pure Java so it can be tested off the phone. */
final class TraceMath {
    private TraceMath() { }
    static final int WAIT = 0, WEAK = 1, NOISY = 2, OK = 3, GOOD = 4;

    /** x minus a centred 1-second moving average (removes baseline wander for display and measurement). */
    static float[] detrend(int[] x, int n) {
        float[] out = new float[n];
        if (n == 0) return out;
        long[] ps = new long[n + 1];
        for (int i = 0; i < n; i++) ps[i + 1] = ps[i] + x[i];
        int h = 65;
        for (int i = 0; i < n; i++) {
            int a = Math.max(0, i - h), b = Math.min(n, i + h + 1);
            out[i] = x[i] - (float) (ps[b] - ps[a]) / (b - a);
        }
        return out;
    }

    private static float pct(float[] sorted, double p) { return sorted[Math.min(sorted.length - 1, Math.max(0, (int) Math.round(p * (sorted.length - 1))))]; }

    /** Returns {amplitude uV (99th minus 1st percentile of the detrended signal), noise ratio (median successive step / amplitude), quality code}. */
    static float[] quality(int[] x, int n) {
        if (n < 260) return new float[] {0f, 0f, WAIT};
        float[] d = detrend(x, n);
        float[] s = d.clone(); java.util.Arrays.sort(s);
        float amp = pct(s, 0.99) - pct(s, 0.01);
        float[] st = new float[n - 1];
        for (int i = 1; i < n; i++) st[i - 1] = Math.abs(d[i] - d[i - 1]);
        java.util.Arrays.sort(st);
        float noise = st[st.length / 2] / Math.max(amp, 1f);
        float q;
        if (amp < 300f) q = WEAK;
        else if (noise >= 0.12f) q = NOISY;           // provisional cut-offs: to be tuned on real H10 recordings
        else if (amp >= 600f && noise < 0.075f) q = GOOD;
        else q = OK;
        return new float[] {amp, noise, q};
    }
}

/** A live, scrolling ECG strip for the Polar H10 (last 6 s) with a plain-words signal-quality line. */
class H10TraceView extends View {
    private static final int SHOW = 130 * 6;
    private final Paint bg = new Paint(), minor = new Paint(), major = new Paint(), trace = new Paint(), txt = new Paint();
    private final Path path = new Path();
    private final int[] buf = new int[SHOW];
    private final Runnable tick = new Runnable() {
        @Override public void run() { invalidate(); if (isAttachedToWindow()) postDelayed(this, 200L); }
    };

    H10TraceView(Context c) {
        super(c);
        bg.setColor(Color.parseColor("#06101C"));
        minor.setColor(Color.parseColor("#15283C")); minor.setStrokeWidth(1f);
        major.setColor(Color.parseColor("#22405C")); major.setStrokeWidth(1.5f);
        trace.setColor(Color.parseColor("#22E6D6")); trace.setStyle(Paint.Style.STROKE); trace.setStrokeWidth(3f); trace.setAntiAlias(true);
        txt.setAntiAlias(true); txt.setTextSize(34f);
    }

    @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); post(tick); }
    @Override protected void onDetachedFromWindow() { removeCallbacks(tick); super.onDetachedFromWindow(); }

    private void msg(Canvas c, String s) { txt.setColor(Color.parseColor("#9FB3C8")); c.drawText(s, 24f, getHeight() / 2f, txt); }

    @Override protected void onDraw(Canvas c) {
        int w = getWidth(), h = getHeight();
        c.drawRect(0, 0, w, h, bg);
        if (!PolarH10.wanted) { msg(c, "Live H10 trace: tap PREVIEW"); return; }
        int n = PolarH10.recent(buf);
        if (n < 130) { msg(c, "waiting for ECG data ..."); return; }
        long age = PolarH10.lastDataAgeMs();
        float[] d = TraceMath.detrend(buf, n);
        float[] q = TraceMath.quality(buf, n);
        float span = Math.max(1600f, q[0] * 1.7f);            // microvolts shown top to bottom
        float top = 8f, bottom = h - 46f, pxPerUv = (bottom - top) / span, mid = (top + bottom) / 2f;
        float dx = w / (float) SHOW;
        for (int i = 0; i <= 6 * 5; i++) { float x = i * (130f / 5f) * dx; c.drawLine(x, top, x, bottom, i % 5 == 0 ? major : minor); }
        for (float uv = -span / 2f; uv <= span / 2f; uv += 250f) { float y = mid - uv * pxPerUv; c.drawLine(0, y, w, y, Math.round(uv) % 500 == 0 ? major : minor); }
        path.reset();
        float x0 = (SHOW - n) * dx;
        for (int i = 0; i < n; i++) {
            float x = x0 + i * dx, y = Math.max(top, Math.min(bottom, mid - d[i] * pxPerUv));
            if (i == 0) path.moveTo(x, y); else path.lineTo(x, y);
        }
        c.drawPath(path, trace);
        String lab; int col;
        switch ((int) q[2]) {
            case TraceMath.GOOD: lab = "GOOD signal"; col = Color.parseColor("#30D158"); break;
            case TraceMath.OK: lab = "OK signal"; col = Color.parseColor("#C8E64A"); break;
            case TraceMath.NOISY: lab = "NOISY: stay still, press the strap on"; col = Color.parseColor("#FFB020"); break;
            case TraceMath.WEAK: lab = "WEAK: wet the electrodes, tighten the strap"; col = Color.parseColor("#FF5A5F"); break;
            default: lab = "..."; col = Color.WHITE;
        }
        txt.setColor(col);
        int hr = PolarH10.hrNow();
        c.drawText(lab + "  " + Math.round(q[0]) + " uV" + (hr > 0 ? "  HR " + hr : ""), 16f, h - 12f, txt);
        if (age > 3000L) { txt.setColor(Color.parseColor("#FF5A5F")); txt.setTextSize(46f); c.drawText("NO DATA " + (age / 1000L) + " s", 24f, 70f, txt); txt.setTextSize(34f); }
    }
}


/** The watchdog's decision, kept pure so it can be tested off the phone. */
final class H10Watchdog {
    private H10Watchdog() { }
    static final int NONE = 0, KICK = 1, RECONNECT = 2;
    /** silenceMs: time since the last ECG data (or since the stream started). sinceKickMs: time since the last restart attempt, or -1 if none. */
    static int decide(long silenceMs, long sinceKickMs) {
        if (silenceMs < 8000L) return NONE;
        if (sinceKickMs < 0L || sinceKickMs > 30000L) return KICK;                 // first stall: try restarting the stream
        if (sinceKickMs >= 9000L && silenceMs >= 17000L) return RECONNECT;         // the restart did not help: drop the link and reconnect
        return NONE;
    }
}
