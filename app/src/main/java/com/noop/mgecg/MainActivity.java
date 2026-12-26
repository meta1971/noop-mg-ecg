package com.noop.mgecg;

// FILE VERSION 0.153.0 (24 Dec 2026): (BODYLINK) handleRealtimeEcgFrame: one line hands a live motion frame to BodyLink while a live 3D body session is on (one volatile read when none is). No command, no stored byte changed.
// FILE VERSION 0.151.1 (23 Dec 2026): (DATAFIX) a day-logger pull that dies with the link or stalls is not recorded as done (PullRetry): the next ordinary tick tries again, 5 minutes after its start at the earliest. No command changes.
// FILE VERSION 0.151.1 (23 Dec 2026): (READFIX) the last records of a reading, analysed again after Stop, no longer replace its result in the history, on the result card and in the QT memory (EcgTail1511); a 10-minute part is saved under its own start; emptied rows are filled once from their saved reports (EcgRefill1511).
// FILE VERSION 0.151.1 (23 Dec 2026): (STARTRACE) a STOP within about 2 s of START no longer lets the late start steps through (StartSteps): the timed steps of one ECG start do nothing after STOP, screen closed, link lost, the pull watchdog or a newer START; the timed steps of a stop do nothing after a newer START. Same commands, order and times in a normal start and stop.
// FILE VERSION 0.151.0 (23 Dec 2026): (HRFIX) the stored-reading result and the history say when HrGuards stopped a reading. (SAFELINE) SafeWords151.card.
// FILE VERSION 0.151.0 (23 Dec 2026): (MGLAB) busy151: what the self-check waits for (flags read only; no command, no BLE change).
// FILE VERSION 0.149.0 (21 Dec 2026): (W) onCreate notes a cold start from the launcher icon (ACTION_MAIN + CATEGORY_LAUNCHER, no saved state, not from Recents, not the link host, not a call for the old screens) for Today's opening screen (HealthActivity.Opening.noteLaunch: one line, in memory only; nothing stored, no strap, link or ECG change).
// FILE VERSION 0.149.0 (21 Dec 2026): (X) X2a: GATT_DISCONNECTED carries the drop's status (disconnectLine149; a key line); X2b: PROCESS_EXIT lines for every exit not logged yet (ProcExit.takePending149), also those the service or the 15-min alarm read first.
// FILE VERSION 0.148.0 (21 Dec 2026): (H) the stored analysis logs R6_EARLY (research only, never shown) when a MAX30001-style rebuild finds >= 2 extra beats in 6.1-30.3 s (R6Early).
// FILE VERSION 0.148.0 (21 Dec 2026): (F) the stored analysis sets Result.hrMove2m148 from the day log's r18 heart rate in the 2 minutes before the reading (read only), for the report's QT-lag note.
// FILE VERSION 0.148.0 (21 Dec 2026): (C) the strap verdict's words per WHOOP's IFU rev 7 (StrapWords): IFU-aligned labels on the live screen and in the history list (keys unchanged), red only for possible AFib, the mapping line without 'line for line', result 6's note + the IFU retake rule, result 2 with only the noise bit, the cool-down hint after three failed tries in 15 min, the 'talk to your doctor' line only on the strap's possible AFib; the research log line ECG_STRAP_OVERCOUNT.
// FILE VERSION 0.148.0 (21 Dec 2026): (B) the strap verdict's HR band from R17 byte 27 (the strap's 30-s average) on the live screen, the STRAP_VERDICT log line and new history rows; byte 28 shown as 'live'; saved history rows shown re-derived from code + byte 27 (historyCategory148), never rewritten.
// FILE VERSION 0.147.0 (19 Dec 2026): (TN) MERGE of FIX-B's NEEDS: the live strap-verdict line shows result 5 at 100-200 bpm as 'High heart rate (readable)' (StrapVerdict.HIGH_READABLE; not red), strapCategory() strings unchanged (keys); 'Strap-reported' (was 'Band-reported').
// FILE VERSION 0.147.0 (19 Dec 2026): (D1) decodeCheck146 keeps this copy's ev63_u9 K (DecodeCheck.K63) in prefs decode_check, key decode.ev63_k, and logs DECODE_EV63_K when it is learnt. (N6) afeWatch1461: when a flag starts, afeTag147 writes the afe_health note on the readings since its onset. (R4) pullWork146 keeps the plan's R18 records (lastPlanFrames147); afeWatch1461 runs AfeWatch.windowStep on them (winStep147, prefs afe_watch key 'win'): 2 predicted SpO2 windows missed in a row in SLEEP raise the flag too. (T2) the official-mode log line names the strap HRV field as the RMSSD of its last 31 kept beat intervals (was 'about the last 45 s'). (EVTXT) log names 115 / 116 DATA_SOURCE_ON_115? / DATA_SOURCE_OFF_116? (also raw and motion starts: EVENTS 9), 120 WEAR_DETECT_REPORT_120 (S22). (DC20) decodeCheck146 also fetches events 110 / 117 (7 days back) / 118 / 119 / 124 and checks dr34_free on DataRange.latest (read only; nothing sent). (CAP124) a timed capture ends on live event 124 act 2 stream 5 (raw stream off; on124_147, CATCH_EV124), no longer on event 108 (the ECG session marker, which came only with pulls) (S18). (AFEWIN) busy spans (prefs afe_watch 'busy') marked at every timed capture, raw-capture send and ECG reading; winStep147 runs the wrist path (events 9 / 10, 123 sub 4, 113-116) and the window path with the spans; jobStart146 skips a catch / report capture while AfeWatch is flagged (AUDIT-STABLE S5). (PULLDROP) a pull marked running ends with its link (GATT_DISCONNECTED: PULL_LINK_LOST, generation + 1, the usual pull end) and the day-log tick ends one while disconnected (pullStallCheck147): no ack loop runs into the next link (AUDIT-STABLE M4: 11 / 11 stalls had a disconnect inside, 557 blind 0x17 acks in a week); saved bins and the counter check unchanged. (RSSI) the 1-Hz RSSI read stays; its app-log line only on a move of more than 5 dB, once a minute or a failed read (AUDIT-STABLE S6; live HR frame lines unchanged). (TEXTS) the legacy verdict note says 'the strap's own analysis' (AUDIT-TEXT S7). (REVIEW-CODE BUG-2 / RISK-6 / RISK-9) winStep147 seeds a fresh window state from this pull's first record; a short or false flag gives its readings back (afeUntag147, 'afe_health OK source=afe_watch_cleared'); lastPlanFrames147 released after the watch. (RISK-7) the DECODE_EV63_K / DECODE_K_CHANGED line carries event 112's full capacity when one is held. (FINAL F1, REVIEW-FREEZE-2) on124_147 leaves a MOTION capture to its own closer, so its IMU mode still goes off (106 [01 00], then 82) as in 0.146.1; nothing new is sent. (FINAL BUG-1, REVIEW-CODE-2) the untag line says 'within' AfeWatch.SHORT_FLAG_S (2,700 s, at most). (FINAL NIT-6, REVIEW-CODE-2) decodeCheck146 checks dr34_free once per data-range answer (DecodeCheck.dataRangeOnce), not the same kept answer on every pull. (FINAL WRIST30, SMOKE-2) wrist147 passes this pull's R18 seconds, so a wrist event is judged only when the strap kept recording about 30 s after it.
// FILE VERSION 0.146.1 (19 Dec 2026): (NO62, AFEWATCH) NO62: windowProbe146 starts no WIN / NIGHT17 / STATE plan (they read opcode 62; nothing sent, no line); SendGate refuses 62 everywhere. AFEWATCH: after every pull afeWatch1461 runs AfeWatch on the pull's records and the event-123 sub-4 rows of its span: AFE_WATCH lines and the Home banner (AfeHealthPrefs.saveWatch) when strap's sensor chip stops taking its settings (A970).
// FILE VERSION 0.146.0 (18 Dec 2026): (SENDGATE, D1, CATCH, PROBE62, A2, RWAIT, LEN81, NIGHTCON, B8, GLUE, RAWPAUSE) L-BLE. F1: ONE send gate: every direct write of the command characteristic (17 sites) passes SendGate.allowsFrame first (a refused frame: SENDGATE line, not written, the queued op ends), isForbiddenOpcode ends in the SendGate allow-list (14 / 15 / 33 / 48 / 61 / 103 / 119 / 120 and every custom frame type refused; 29 / 147 / 151 / 152 only on their guarded paths, decided when the frame is queued), the five 119 buttons are no longer added. D1: the raw capture sends 81 [02][u32 LE ms] (at most 600 s a send, again every 590 s while it runs) and checks its stop (82 reply result 1, else once more). The SpO2 window jobs after every pull (A1 catch, A5 slot test, B4 report capture: one exact alarm 7102), the window probes (A3 T-60 / T+10, NIGHT17; B6 PACK; B8 STATE at live wrist / charger / battery events), A4 awake test, A2 15-min night pulls and no pull next to a planned catch, B7 decode self-check, B1 night console, the timed captures' hold of other paths' 81 / 82 / 106, the reading start waiting (shown, cancellable) for a capture that ends within 122 s, the reading's 81 length worked out when it is sent, GuidedTest.Hooks and BatteryRunner.Host, statics for HealthActivity (spo2CatchSetEnabled / Status / AwakeTest / A4Passed, guidedHooks, slotTestArm, requestWindowProbe). No new strap write opcode; copy H: every entry returns first. FIX146 (reviews 146 + SMOKE146): guided scoring on a worker; window jobs and their probes stand aside while a guided window test runs; the TRI-GO / lead-run press never waits and no capture starts during a shared-start countdown; a re-sent raw 81 that started a timer gets 106 again; a reading pauses the raw capture (its own 82) and resumes it after; the guided pull interval expires (planned end + 30 min) and is cleared at start without a run; A4 counted over consecutive pulls; a late capture closer never re-arms holds; a live event 120 / WRIST_ON recomputes the report job only (stale / missing plan recomputed); READING_R20_CUT; the TX lines after the gate; one wake lock per request kind.
// FILE VERSION 0.145.0 (17 Dec 2026): (COPYH) copy H (MG Heart H10, BuildConfig.COPY_H) never scans for, connects to, pairs with or pulls from a WHOOP strap: one guard line returns at once at each entry (connectBondedResearchStrap, scan, runPassiveAdvertScan, startLinkHost, requestPull, requestPullUser) and right before each connectGatt / startScan / createBond call. COPY_H is a compile-time false in copies A, B and C, so their code is unchanged (Build145Test: the file without the 0.145.0 lines = the file before this build, and every 0.145.0 line here is such a guard).
// FILE VERSION 0.142.0 (16 Dec 2026): (AUTOTEST) one line at the end of the startup-diag thread (initRawLogFile): SelfTest.autoRunIfDue(this), the self-test run once per update; tagged '// 0.142.0 AUTOTEST' (UpdateCheckTest.un142 strips it: the 0.141.0 file byte for byte). No strap, BLE or storage change.
// 0.140.0 RAWCAP begin (file header). The 0.140.0 change is insertions only: every line tagged '0.140.0 RAWCAP' after '//' and every block between the begin / end lines (RawCaptureTest strips them and gets 0.137.0's file back byte for byte).
// FILE VERSION 0.140.0 (15 Dec 2026): TIMED RAW MOTION CAPTURE, the owner's word 14 Dec 22:32 (a strap capture change). rawCaptureStart / rawCaptureStop (You > Settings > Research and tests):
//   START = START_RAW_DATA 81 [01], then 600 ms later TOGGLE_IMU_MODE 106 [01 01] (the 0.46.0 'Live motion capture (test)' bodies and order, its revision-1 path); STOP = 106 [01 00], then 400 ms
//   later STOP_RAW_DATA 82 [01] (the stale-stream guard's bodies and order). Start time and length in prefs raw_capture (RawCapture); the stop goes out at the timer's end, on the user's Stop, or
//   at the first check after a (re)connect (20 s after GATT_CONNECTED) or a 15-minute logger alarm once past its time (CAPTURE_CLEANUP). START is never sent again on a reconnect. While a
//   capture runs, sendPuffinPayload holds every other 81 / 82 / 106 (the ECG reading's motion request and its stop, the stale-stream guard): a second START is not idempotent and a stop would
//   end the capture. Log lines CAPTURE_START / CAPTURE_STOP / CAPTURE_CLEANUP / CAPTURE_CONTINUES / CAPTURE_HOLD, with the flash backlog (newest event 29, newest data range) at start and stop.
//   Review 140: H1 the capture's live frames go to live_imu_*.bin when no reading runs; H2 no stop pair inside an ECG reading (waits in 15-s steps; Stop refused); M1 the pair is repeated
//   once after the next connection (CAPTURE_STOP_REPEAT) before the capture is cleared; M2 START only with the day logger on.
// 0.140.0 RAWCAP end
// FILE VERSION 0.130.0 (11 Dec 2026): (keep ALL data) pruneLiveImu removed: live_imu_*.bin files (3 MB each, live IMU frames with no ECG capture open) are no longer deleted past the newest 5. Capture, BLE and stored formats untouched.
// FILE VERSION 0.122.0 (7 Dec 2026): (REV122) the legacy lines follow the report's HRV gate (EcgReport.hrvShown: Regular / Early beats, not the AF regime, 30 NN pairs over 30 s):
//   the history entry stores hrvShown and its line says 'HRV not shown' when false (older entries without the flag print as before), the STORED 500 Hz log line and the
//   strip PNG header print RMSSD only when hrvShown. The stored rmssd value is kept. Nothing else changed.
// FILE VERSION 0.116.0 (6 Dec 2026): the ECG history entry stores the R method of the reading (rMethod: 'wide' = 0.5-150 Hz averaged beat, '40Hz' = the 40 Hz table beat) and where the
// headline R came from (rAmpFrom: 'table' / 'beats'), beside qtMethod. Nothing else changed.
// FILE VERSION 0.112.0 (5 Dec 2026): InReadingProbe (read-only GETs 11 / 26 / 62 / 84 / 147 / 152 during ONE reading, armed by the research switch research_opcode_inreading, default off, switches itself off at the strap's reply to the START): inReadingReply() + inReadingIo() next to requestOpcodeProbe(); hooks: onCharacteristicChanged (replies), logRaw (the app's own TX lines, only while the probe runs), GATT disconnect (disarm), isForbiddenOpcode (147 / 152 only inside this probe's own send, as for OpcodeReadProbe); the idle probes refuse to start while it runs. The capture path, start sequence, stop rules, saving and pulls are untouched.
// FILE VERSION 0.111.0 (4 Dec 2026): OpcodeReadProbe (read-only GET probe: 62 AFE parameters, 147 / 152 / 84 / 141 / 1 / 67 with documented bodies, 2 / 76 / 80 / 40 / 42 / 44 / 98 as expected-unsupported checks); requestOpcodeProbe(); isForbiddenOpcode lets 147 and 152 through only while that probe runs (146 and everything else >= 146 stays blocked).
// FILE VERSION 0.109.0 (3 Dec 2026, X7): the session rhythm text counts early beats with RhythmRule (X11 E1). captureStoredEcgRecord() hands R18 (124 B) to bankR18(): a preallocated 1,800-record ring, no allocation, never throws; runStoredEcgAnalysis copies this reading's R18 out on the analysis thread (EcgAux.attach -> StrapDecode.attachR18). The ECG history keeps qtMs / qtcF only for a QT the report's gate accepts (EcgReport.qtReliable), so a rejected QT no longer enters the between-reading spread (ReadingRules).
// FILE VERSION 0.108.1 (3 Dec 2026): ecgStopSent + stopLeftOn(): when the page still says STOP after the pull watchdog cleared the reading flag without stopping the strap, the page's stale-stop runs the full stop (0x7C, toggles off, Do Not Disturb back) instead of only ending the page.

// FILE VERSION 0.108.0 (2 Dec 2026): noteDataRange hands the whole command-34 reply to DataRange (Strap data > STORAGE, addendum 592); readingRunning() getter for FollowerLink. Nothing sent differs.

// FILE VERSION 0.107.0 (2 Dec 2026): safety gate (coverage audit 587.3). isForbiddenOpcode also blocks 29 REBOOT_STRAP, 83 VERIFY_FIRMWARE_IMAGE, 99 and any value below 0; refuseOpcode() is called first in send, sendWithCallback, sendNamed, sendPuffinPayload, sendZeroArg, sendManualCommand, sendPullAckGenerationChecked, sendClockGuess and the console custom-frame and clock-guess boxes (log line SEND_REFUSED op=<n> path=<method>, a toast in the console boxes). Allowed opcodes send exactly what and when they did.
// 0.103.0 (1 Dec 2026): the AF-screen card names the half size from AfScreen.MIN_WINDOW (40, was 64) and the 'not run' hint says about 30 to 60 s of steady hold.
// 0.100.0 (29 Nov 2026): GraphSettings.load at start (the live graph's gain, low-pass and baseline stabiliser).
// 0.98.0 (28 Nov 2026): a cuff reading typed on the live ECG screen also goes into the cuff log (BpCapture.saveQuick).
// 0.71.3 (20 Nov 2026): stored-result line and history say "rhythm not judged (signal not clean enough)" when the shape gate (ShapeGate) withheld the rhythm word.
// 0.51.0 (10 Nov 2026): requestStrapConfigScan() (read-only 115-118 / 121 / 128) and the reply hook for it.

import android.Manifest;
import android.app.Activity;
import android.bluetooth.*;
import android.bluetooth.le.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.os.*;
import android.view.*;
import android.widget.*;

import java.util.*;
import java.util.UUID;

public class MainActivity extends NewLookActivity {

    private static final int REQ = 42;

    private BluetoothAdapter adapter;
    private BluetoothGatt gatt;
    private BluetoothGattCharacteristic cmdWrite;

    /*
     * Protocol sequence counter.
     *
     * Keep this separate from the Labrador command fields.
     * Protocol.labrador() currently receives:
     *
     *     type, opcode, argument, sequence
     */
    private int seq = 1;

    private BluetoothLeScanner scanner;
    private BluetoothDevice pendingDevice;

    private TextView log;

    /*
     * New, polished ECG screen - built as an overlay on top of the
     * existing debug UI (root), toggled by a single button, rather
     * than restructuring the app's existing Activity/BLE architecture.
     * Nothing about the proven connection/send logic changes; this is
     * a presentation layer wired directly to it.
     */
    private FrameLayout ecgScreenContainer;
    private EcgWaveformView ecgWaveformView;
    private Live500View live500View;                 // 0.17.0: the 500 Hz live graph beside the 100 Hz one
    private TextView graphSourceLabel;
    private volatile boolean graphLive;
    private int graphSourceLogged;
    private TextView ecgStatusText;
    private TextView ecgHrText;
    private TextView ecgElapsedText;
    private Button ecgStartStopButton;
    private boolean ecgScreenActive = false;
    private boolean ecgSessionRunning = false;
    private boolean ecgStopSent = true;      // 0.108.1: the strap was sent its ECG stop since the last start (false only between a start and its stop)
    private final StartSteps ecgSteps = new StartSteps(s -> logRaw(s));      // 0.151.1 STARTRACE: each timed ECG start / stop step belongs to its own start / stop
    /** 0.108.1: the page still says STOP but the engine's reading flag is off. If the flag was cleared WITHOUT the strap being stopped (the pull watchdog, MainActivity ~11244 / ~11248), run the full stop now (0x7C and toggles off, Do Not Disturb back, START ECG) and return true. False = the strap was already sent its stop, or not connected: the caller only ends the page. */
    static boolean stopLeftOn(String why) {
        try {
            MainActivity m = instance;
            if (m == null || m.ecgSessionRunning || m.ecgStopSent) return false;
            if (m.gatt == null || m.cmdWrite == null) { m.logRaw("ECG_STALE_STRAP_STOP why=" + why + " not connected: page ends, strap not reached"); return false; }
            m.logRaw("ECG_STALE_STRAP_STOP why=" + why + " (reading flag cleared without a strap stop): full stop sent now");
            m.stopEcgScreenSession();
            return true;
        } catch (Throwable e) { return false; }
    }
    /** 0.113.0: one line in the app log (labrador_log_*.txt of the screen that owns the strap link, when one runs) from any class or thread, and in Android's log. */
    static void appLog(String s) {
        try { android.util.Log.i("MG_APP", s); } catch (Throwable ignored) { }
        try { MainActivity m = instance != null ? instance : headless; if (m != null) m.logRaw(s); } catch (Throwable ignored) { }
    }
    /** 0.108.0: read-only, for FollowerLink (a settings sync from copy A waits while a reading runs). */
    // 0.149.0 X begin
    /** 0.149.0 (X2a, STABLE21 P1): the disconnect line with the GATT status the drop came with, and its usual meaning (full logs 14 / 16 Dec: every non-133 drop was 8). Pure. */
    static String disconnectLine149(int status) {
        String w;
        switch (status) {
            case 0: w = "a requested disconnect"; break;
            case 8: w = "supervision timeout: the link went quiet"; break;
            case 19: w = "ended by the strap"; break;
            case 22: w = "ended by this phone"; break;
            case 34: w = "link-layer response timeout"; break;
            case 62: w = "the connection could not be set up"; break;
            case 133: w = "GATT_ERROR (Android's general failure)"; break;
            default: w = null;
        }
        return "GATT_DISCONNECTED status=" + status + (w == null ? "" : " (" + w + ")");
    }
    /** 0.149.0 (X2b): a screen's or the headless link's log file is open in this process, so appLog lines are written to the app log. */
    static boolean logReady149() { try { MainActivity m = instance != null ? instance : headless; return m != null && m.rawLogFile != null; } catch (Throwable e) { return false; } }
    // 0.149.0 X end
    static boolean readingRunning() { try { MainActivity m = instance != null ? instance : headless; return m != null && m.ecgSessionRunning; } catch (Throwable e) { return false; } }
    private boolean imuGuardDone = false;                                           // 0.50.0: the stale-stream guard runs once per connection
    static volatile int imuPlannedSec = 0;                                      // 0.50.0: planned reading length (0 = free reading), set by the ECG page
    static volatile boolean imuCmdSent = false, imuBeforeCmd = false;           // 0.50.0: live IMU frames seen before the app's own ON command
    static volatile int imuRev = 0, imuRawMs = 0, imuRawResp = -1;              // 0.50.0: START_RAW_DATA revision used, its duration, the strap's result byte
    private long ecgSessionStartMs = 0L;
    private final java.util.List<Integer> ecgLiveBeatIntervalsMs =
            new java.util.ArrayList<>();
    private int ecgLastPeakSampleIndex = -1;
    private long ecgLastR17Seq = -1;   // UI-handler thread only
    // Quality-3 live R17 samples, kept per contiguous segment so the rhythm
    // analysis can time the beats offline (see EcgR17Beats). UI-handler thread only.
    private final java.util.List<Integer> ecgQ3Cur = new java.util.ArrayList<>();
    private final java.util.List<int[]> ecgQ3Segments = new java.util.ArrayList<>();
    // 0.1.8 instrumentation (UI thread except where noted)
    private final java.util.List<byte[]> ecgSessionR17Frames = new java.util.ArrayList<>();   // BLE thread adds, guarded by itself
    private final java.util.List<Object[]> ecgMarks = new java.util.ArrayList<>();            // {Long unixMs, String label}
    private final java.util.List<double[]> ecgCuffs = new java.util.ArrayList<>();            // {unixMs, systolic, diastolic, pulse}
    private int lastBatteryPct = -1;
    private long lastBatteryAtMs = 0, lastBatteryLoggedMs = 0;
    // 0.3.0: on-screen battery readout and a one-shot battery command pair per connection
    private TextView batteryText;
    private boolean batteryCmdsSent = false;
    /** 0.7.4: the build string is read from the installed package at run time (was a hard-coded "0.5.9-ble-only"). */
    private String buildTag() {
        try {
            String v = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
            return v != null ? v : "unknown";
        } catch (Throwable t) { return "unknown"; }
    }
    private int ecgSampleCounter = 0;
    private final Handler ecgUiHandler = new Handler(Looper.getMainLooper());
    private Runnable ecgElapsedTicker;
    private TextView statusBar;
    private TextView field113Display;
    private final ArrayDeque<Float> field113History = new ArrayDeque<>();
    private TextView byte180Display;
    private final ArrayDeque<Integer> byte180History = new ArrayDeque<>();

    /*
     * Always-visible readout for the most recent GET_FF_VALUE_REPLY -
     * same pattern as field113Display/byte180Display, for the same
     * reason: during a live test (like the staged R22 disable probe)
     * the log scrolls too fast to reliably spot one specific line
     * before deciding whether to proceed. This makes that decision
     * possible by just glancing at a fixed spot on screen instead of
     * hunting through a fast-scrolling log.
     */
    private TextView lastFfValueDisplay;

    private Button scanBtn;
    private EditText customInput;
    private EditText clockInput;
    private EditText experimentIntervalInput;
    private CheckBox autoPullCheckbox;
    private ScrollView scrollView;

    private final UUID svc =
            UUID.fromString(Protocol.SERVICE);

    private final UUID cmd =
            UUID.fromString(Protocol.CMD_WRITE);

    private final UUID cmdN =
            UUID.fromString(Protocol.CMD_NOTIFY);

    private final UUID dataN =
            UUID.fromString(Protocol.DATA_NOTIFY);

    private final UUID eventN =
            UUID.fromString(Protocol.EVENT_NOTIFY);

    private final UUID extraN =
            UUID.fromString(Protocol.EXTRA_NOTIFY);

    /*
     * ------------------------------------------------------------------
     * Standard Bluetooth SIG services discovered via the full GATT
     * enumeration - Heart Rate and Device Information. Unlike the
     * fd4b custom protocol, these are publicly documented and
     * require no command guessing.
     * ------------------------------------------------------------------
     */
    private final UUID hrService =
            UUID.fromString("0000180D-0000-1000-8000-00805f9b34fb");

    private final UUID hrMeasurement =
            UUID.fromString("00002A37-0000-1000-8000-00805f9b34fb");

    private final UUID disService =
            UUID.fromString("0000180A-0000-1000-8000-00805f9b34fb");

    private final UUID manufacturerNameChar =
            UUID.fromString("00002A29-0000-1000-8000-00805f9b34fb");

    private final UUID modelNumberChar =
            UUID.fromString("00002A24-0000-1000-8000-00805f9b34fb");

    private final UUID serialNumberChar =
            UUID.fromString("00002A25-0000-1000-8000-00805f9b34fb");

    // 0.74.0: these two were swapped before (2A26 was called Hardware Revision). Bluetooth SIG: 2A26 = Firmware Revision String, 2A27 = Hardware Revision String.
    // Strap B (addendum 350): 2A26 reads 50.35.3.0 = the firmware version of its history-start frames, 2A27 reads WS50_r00 = the board. Log lines from older builds carry the swapped labels.
    private final UUID hardwareRevisionChar =
            UUID.fromString("00002A27-0000-1000-8000-00805f9b34fb");

    private final UUID firmwareRevisionChar =
            UUID.fromString("00002A26-0000-1000-8000-00805f9b34fb");

    /*
     * Generic Attribute Service / Service Changed - never subscribed
     * before now. Standard BLE mechanism for the peripheral to
     * announce that its own GATT database changed. If contact/wear
     * state ever triggers any structural change in what the strap
     * exposes, this is the one thing that would announce it, and
     * we've been deaf to it the whole investigation.
     */
    private final UUID gattService =
            UUID.fromString("00001801-0000-1000-8000-00805f9b34fb");

    private final UUID serviceChangedChar =
            UUID.fromString("00002A05-0000-1000-8000-00805f9b34fb");

    /*
     * Battery Service / Battery Level - we've subscribed to its
     * NOTIFY before, but never explicitly READ it. Low probability
     * of reacting to touch, but free to check and completes the
     * picture of every standard characteristic actually watched.
     */
    private final UUID battService =
            UUID.fromString("0000180F-0000-1000-8000-00805f9b34fb");

    private final UUID battLevelChar =
            UUID.fromString("00002A19-0000-1000-8000-00805f9b34fb");

    /*
     * ------------------------------------------------------------------
     * Two standard DIS characteristics never queried before this
     * point - System ID and PnP ID. PnP ID in particular carries a
     * structured Vendor ID/Product ID/Product Version, which is a
     * much more likely candidate for what NOOP's own "DIS attestation"
     * check (issue #891 - "the strap has not attested itself an MG
     * over DIS") actually inspects, versus the loosely-formatted
     * Model Number text string ("MG") we've been reading and trusting
     * all session.
     * ------------------------------------------------------------------
     */
    private final UUID systemIdChar =
            UUID.fromString("00002A23-0000-1000-8000-00805f9b34fb");

    private final UUID pnpIdChar =
            UUID.fromString("00002A50-0000-1000-8000-00805f9b34fb");

    /*
     * Serialize BLE operations.
     */
    private final ArrayDeque<Runnable> opQueue =
            new ArrayDeque<>();

    private boolean opInFlight = false;

    private final Handler mainH =
            new Handler(Looper.getMainLooper());

    private Runnable timeoutRunnable;

    /*
     * Callback for whatever operation is currently in flight on the
     * write characteristic, invoked from the real onCharacteristicWrite()
     * ack - not a timer. Lets one send() explicitly chain off another
     * send()'s confirmed completion, rather than relying on the shared
     * queue's serialization being the only thing enforcing order.
     */
    private Runnable pendingWriteCallback;

    /*
     * Continuous RSSI monitoring flag - true for the whole life of a
     * connection, false once disconnected, so the polling loop in
     * onReadRemoteRssi() knows when to stop rescheduling itself.
     */
    private boolean rssiMonitoringActive = false;

    /*
     * Guards against Android's BLE stack firing
     * onConnectionStateChange(CONNECTED) twice in a row for the same
     * connection - a real, confirmed bug (2 of 3 real logs checked
     * showed it, ~10ms apart each time). Reset on every disconnect.
     */
    private boolean alreadyHandledThisConnection = false;

    /*
     * Waits for the REAL application-layer confirmation of a specific
     * SET_CONFIG flag - the strap's own echo of that exact flag name
     * on channel 0003 - not just the BLE-layer write ack. Added after
     * finding those two are genuinely different moments: the write ack
     * fires in ~30ms (just "the bytes went out"), while the real echo
     * confirming the strap processed it can arrive tens of ms later -
     * late enough that chaining off the write ack alone still let
     * TOGGLE_LABRADOR_FILTERED_ON fire before the gate's real
     * confirmation had come back.
     */
    private String pendingEcgGateConfirmationFlagName;
    private Runnable pendingEcgGateConfirmationCallback;

    /*
     * Labrador capture state.
     */
    private boolean labradorActive = false;
    private boolean recordingComplete = false;
    private int labradorPacketCount = 0;

    /*
     * Count all notifications independently.
     */
    private int rxCount = 0;

    /*
     * ------------------------------------------------------------------
     * Controlled 3x-START experiment state
     * ------------------------------------------------------------------
     */
    private boolean experimentActive = false;
    private int experimentStartsSent = 0;
    private int experimentCompletionsSeen = 0;
    private boolean autoPullAfterExperiment = false;

    /*
     * ------------------------------------------------------------------
     * Config-value sweep state (GET_DEVICE_CONFIG_VALUE key sweep)
     * ------------------------------------------------------------------
     */
    private boolean sweepActive = false;
    private int sweepKey = 0;

    /*
     * ------------------------------------------------------------------
     * Real historical-data pull state (SET_CLOCK -> GET_CLOCK ->
     * GET_DATA_RANGE -> SEND_HISTORICAL_DATA -> repeated ACK), reverse
     * engineered from a real NOOP-app BLE HCI snoop capture against
     * this same strap. Completely separate mechanism from Labrador
     * START/STOP - this is what the real app actually uses to
     * retrieve data over DATA_NOTIFY (0005).
     * ------------------------------------------------------------------
     */
    // 0.147.0 RSSI begin
    /** 0.147.0 (AUDIT-STABLE S6): the last RSSI written to the app log and when (binder thread only). */
    private volatile int lastRssiLogged147 = Integer.MIN_VALUE; private volatile long lastRssiLogMs147 = 0L;
    /** 0.147.0 (S6): write an RSSI line? A failed read always; else a move of more than 5 dB since the last line, or 60 s since it. Pure. */
    static boolean rssiLogDue147(int rssi, int status, int lastLogged, long lastMs, long nowMs) { return status != 0 || lastLogged == Integer.MIN_VALUE || Math.abs(rssi - lastLogged) > 5 || nowMs - lastMs >= 60000L; }
    // 0.147.0 RSSI end
    private boolean pullAckActive = false;
    private int pullAckCounter = 0;
    private int pullGeneration = 0;

    private java.io.File historicalBinaryFile;
    private final List<byte[]> historicalFragments = new ArrayList<>();

    /*
     * Tallies hist_version byte values seen among historical records
     * that don't match any of our known lengths (124/88/188/1584) -
     * built to surface R24/R25/R26/PIP-R26 if they're already
     * arriving in pulls and being silently lumped into "unknown
     * length" noise. Reset at the start of each pull, reported at the
     * end.
     */
    private final java.util.Map<Integer, Integer>
            unknownRecordHistVersionTally = new java.util.HashMap<>();
    private int historicalTotalBytes = 0;

    /*
     * The real 8-byte progress cursor, confirmed from judes.club's
     * primary-source writeup: every status frame embeds this, and it
     * must be echoed back verbatim as the 0x17 ack payload or the
     * offload stalls after one chunk. We extract it from the firmware's
     * own "Trim: 0xBBBBBBBB:OOOOOOOO" debug-text line (already decoded
     * by dumpAsciiRuns()) rather than parsing raw status-frame bytes,
     * since the text is already proven reliable this session. null
     * until the first Trim line is seen.
     */
    private byte[] lastKnownCursor = null;

    /*
     * Tracks the most recent STATUS31 frame's own fields, separately
     * from lastKnownCursor (which is sourced from parsed console
     * text, not this frame). Lets us log both side by side whenever
     * a CURSOR_ACK fires, and lets a dedicated test build the ACK
     * arg directly from THIS frame's fields instead - testing the
     * hypothesis (from external analysis of a real capture) that the
     * historical-transfer cursor may need to echo STATUS31's own
     * counter/oscillating/tail values, not whatever source currently
     * feeds lastKnownCursor.
     */
    private Integer lastStatus31Counter = null;
    private Integer lastStatus31Oscillating = null;
    private byte[] lastStatus31Tail = null;

    /*
     * ------------------------------------------------------------------
     * Waveform-88 ECG-control tracking - persists across app launches
     * (SharedPreferences) so a no-ECG control pull and an ECG-then-pull
     * run, done in separate sessions on separate days, can still be
     * compared. ecgEverRunThisConnection resets on every fresh GATT
     * connection; ecgRanBeforeCurrentPull is a snapshot of it taken the
     * moment a pull starts, since that's the meaningful "was this a
     * control or not" boundary - not whatever happens to be true by
     * the time the pull finishes.
     * ------------------------------------------------------------------
     */
    private boolean ecgEverRunThisConnection = false;
    private boolean ecgRanBeforeCurrentPull = false;
    private int waveform88SeenThisPull = 0;

    /*
     * ------------------------------------------------------------------
     * Waveform-88 block reconstruction - a "block" is the 10 sub-
     * records (subId 0-9) that make up one continuous waveform chunk.
     * A subId reappearing with byte-identical content is a genuine
     * retransmission and is ignored; reappearing with DIFFERENT
     * content means a new block has started reusing subId numbers,
     * so whatever's collected so far gets archived first. Reset at
     * the start of every pull.
     * ------------------------------------------------------------------
     */
    private final Map<Integer, int[]> currentWaveformBlock = new TreeMap<>();
    private final List<Map<Integer, int[]>> completedWaveformBlocks =
            new ArrayList<>();
    private java.io.File waveformOutputFile;

    /*
     * ------------------------------------------------------------------
     * Waveform-188 tracking - simpler than the 88-byte case since we
     * don't yet have a confirmed "block size" for this shape (the one
     * real capture showed a repeated batch of 5 sub-ids followed by a
     * long unbroken climb, not a clean 0-9 wraparound). So rather than
     * guess a grouping, every distinct (non-duplicate) frame is kept
     * in arrival order and written out flat; dedup is by exact raw
     * byte match, not by sub-id, since sub-id alone isn't guaranteed
     * unique across a long pull for this shape.
     * ------------------------------------------------------------------
     */
    private static class Waveform188Record {
        final int subId;
        final int[] samples;
        Waveform188Record(int subId, int[] samples) {
            this.subId = subId;
            this.samples = samples;
        }
    }

    private final Set<String> seenWaveform188RawHex = new LinkedHashSet<>();
    private final List<Waveform188Record> waveform188Records =
            new ArrayList<>();

    /*
     * ------------------------------------------------------------------
     * Pull auto-stop, idle-based rather than a fixed cycle count. The
     * old fixed 200-cycle cutoff could stop a transfer that was still
     * genuinely active - exactly what nearly happened here, since the
     * type=0x31 status frames only start appearing once the real
     * burst is already finished, and are worth watching past the
     * point a fixed count would have cut off. pullIdleCycles resets
     * on ANY relevant activity (a history burst frame or a 0x31
     * status frame); IDLE_CYCLE_LIMIT is the real stop condition.
     * SAFETY_CYCLE_LIMIT is a generous runaway guard only, not a
     * target - it should essentially never be hit in practice.
     * ------------------------------------------------------------------
     */
    private static final int IDLE_CYCLE_LIMIT = 600;      // ~3.5min at 350ms/cycle
    private static final int SAFETY_CYCLE_LIMIT = 6000;  // ~35min, runaway guard only
    private int pullIdleCycles = 0;   // cycles since the last NEW HIST_BURST
                                        // frame specifically - NOT reset by
                                        // status-31 pings (see decodeStatusFrame31)
    private boolean historyDrainedThisPull = false;

    /*
     * ------------------------------------------------------------------
     * Real ECG generation - confirmed from NOOP's own public GitHub
     * (ryanbr/noop, PR #1727), cross-validated three ways on real MG
     * hardware: an isolation test, a 10-cycle reliability run, and the
     * strap's own firmware console log ("MAX86176: Set ECG ON") firing
     * once per real start. cmd=0x7C (124) is mainControlECGDataGeneration:
     *
     *   arg=0  REFUSED outright (FAILURE ack)
     *   arg=1  SUCCESS ack, but actually STOPS generation
     *   arg=2  SUCCESS ack, actually STARTS generation
     *
     * Prerequisite: TOGGLE_LABRADOR_FILTERED (cmd=0x8B=139) must be ON
     * first, or the real data stream stays silent even with arg=2 -
     * confirmed by an isolation test with three negative controls.
     *
     * Real data arrives as type=43 (0x2B) REALTIME_RAW_DATA
     * notifications - a completely different envelope type from
     * anything filtered for earlier this session.
     * ------------------------------------------------------------------
     */
    private java.io.File realtimeEcgBinaryFile;
    private final List<byte[]> realtimeEcgFragments = new ArrayList<>();
    private int realtimeEcgTotalBytes = 0;

    /*
     * Explicit tracking for the firmware's own "MAX86176: Set ECG ON"
     * console line, so its presence/absence is a clear, reported
     * fact rather than something that could silently scroll by
     * unnoticed in a long log.
     */
    private boolean maxEcgOnSeen = false;

    /*
     * Tracks real COMMAND_RESPONSE outcomes for the three ECG commands
     * this attempt, so the final verdict can be reported using the
     * exact same categories the real NOOP app's own Whoop5EcgProbe
     * uses (NoReplies / DataRequestRefused / AcceptedButSilent /
     * etc.) instead of us re-deriving an ad-hoc summary each time.
     * Keyed by cmd (139/124/125) -> result code (0-3, or -1 unmapped).
     */
    private final Map<Integer, Integer> ecgCommandResponsesThisAttempt =
            new HashMap<>();

    /*
     * Heartbeat so a long silent window during an armed ECG session
     * is visibly confirmed as "still listening, nothing arrived" -
     * distinguishable from the app/log having stopped. Uses the same
     * generation-guard pattern as the pull-ack loop, for the same
     * reason: immune to any stray duplicate callback.
     */
    private boolean ecgListenActive = false;
    private int ecgListenGeneration = 0;
    private long ecgListenStartedAtMs = 0;

    /*
     * ------------------------------------------------------------------
     * Persistent raw log file
     * ------------------------------------------------------------------
     */
    private java.io.File rawLogFile;

    /*
     * ------------------------------------------------------------------
     * Binary + structural-analysis capture (merged in from the CBOR
     * decoder branch)
     * ------------------------------------------------------------------
     */
    private java.io.File binaryFile;
    private java.io.File analysisFile;
    private final List<byte[]> labradorFragments = new ArrayList<>();

    private void prepareCaptureFiles() {

        java.io.File dir = getExternalFilesDir(null);

        if (dir == null) {
            line("ERROR: external files directory unavailable");
            return;
        }

        long stamp = System.currentTimeMillis() / 1000L;

        binaryFile = new java.io.File(
                dir, "labrador_bin_" + stamp + ".bin");

        analysisFile = new java.io.File(
                dir, "labrador_analysis_" + stamp + ".txt");

        line("LABRADOR BINARY FILE:");
        line(binaryFile.getAbsolutePath());

        line("LABRADOR ANALYSIS FILE:");
        line(analysisFile.getAbsolutePath());
    }

    private void saveBinaryFragment(byte[] data) {

        if (binaryFile == null) {
            prepareCaptureFiles();
        }

        try (java.io.FileOutputStream fos =
                     new java.io.FileOutputStream(binaryFile, true)) {

            fos.write(data);

        } catch (Exception e) {
            line("BINARY SAVE ERROR: " + e);
        }
    }

    private void writeAnalysis(String text) {

        if (analysisFile == null) {
            prepareCaptureFiles();
        }

        try (java.io.FileWriter fw =
                     new java.io.FileWriter(analysisFile, true)) {

            fw.write(text);
            fw.write("\n");

        } catch (Exception e) {
            line("ANALYSIS SAVE ERROR: " + e);
        }
    }

    private void initRawLogFile() {

        long epochNow = System.currentTimeMillis() / 1000L;

        rawLogFile = new java.io.File(
                getExternalFilesDir(null),
                "labrador_log_" + epochNow + ".txt");

        logRaw("LOG_FILE_OPENED path=" +
                rawLogFile.getAbsolutePath());
        new Thread(new Runnable() { @Override public void run() {      // 0.67.0: these lines need system calls and file reads; they do not have to hold up the first screen
            try {                                                      // 0.19.0: why did the previous process end, and is the logger set up to survive
                // was: for (String x : ProcExit.check(MainActivity.this)) logRaw("PROCESS_EXIT " + x);      // 0.149.0 X (was)
                ProcExit.check(MainActivity.this); for (String x : ProcExit.takePending149(MainActivity.this)) logRaw("PROCESS_EXIT " + x);      // 0.149.0 X: X2b (STABLE21 P2): every exit not logged yet, also those the service / alarm found first (check logs them itself when a log is open)
                android.content.SharedPreferences ld = getSharedPreferences("linkdiag", MODE_PRIVATE);
                logRaw("LOGGER_HEALTH batteryExempt=" + KeepAlive.batteryExempt(MainActivity.this) + " overlay=" + (Build.VERSION.SDK_INT < 23 || android.provider.Settings.canDrawOverlays(MainActivity.this))
                        + " taskRemoved=" + ld.getInt("n_task_removed", 0) + " svcRestart=" + ld.getInt("n_svc_restart", 0) + " alarmRuns=" + ld.getInt("n_alarm", 0) + " alarmRestarts=" + ld.getInt("n_alarm_restart", 0));
                String crash = CrashLog.last(MainActivity.this);
                if (!crash.isEmpty()) logRaw("LAST_CRASH " + crash.replace('\n', '|'));
            } catch (Throwable ignored) { }
            SelfTest.autoRunIfDue(MainActivity.this);      // 0.142.0 AUTOTEST: once per update, 60 s after the start, on its own daemon thread
        } }, "startup-diag").start();
    }

    /*
     * Structured, always-persisted, never-truncated log.
     *
     * Separate from line(), which is the on-screen scrolling
     * view and IS capped/trimmed. This file is not.
     */
    private void logRaw(String s) {

        if (InReadingProbe.watching) InReadingProbe.noteAppTx(s);      // 0.112.0: only while an in-reading probe runs (one volatile read otherwise): the app's own TX lines start its 1 s quiet time

        if (rawLogFile == null) {
            return;
        }

        if (dayLogQuiet && s != null && (s.startsWith("R18_DECODE") || s.startsWith("HIST_BURST")
                || s.startsWith("RX_GENERIC") || s.startsWith("PUFFIN_METADATA") || s.startsWith("WAVEFORM88")
                || s.startsWith("STATUS31") || s.startsWith("CURSOR_CAPTURED") || s.startsWith("HISTORY_END"))) {
            return;
        }

        long ms = System.currentTimeMillis();

        String stamped =
                new java.text.SimpleDateFormat(
                        "yyyy-MM-dd HH:mm:ss.SSS",
                        Locale.US)
                        .format(new Date(ms)) +
                "\t" + ms + "\t" + s;

        try (java.io.FileWriter fw =
                     new java.io.FileWriter(rawLogFile, true)) {

            fw.write(stamped + "\n");

        } catch (Exception e) {

            line("FILE LOG WRITE ERROR: " + e);
        }
    }

    /*
     * ------------------------------------------------------------------
     * BLE operation queue
     * ------------------------------------------------------------------
     */

    private void enqueue(Runnable op) {
        opQueue.add(op);
        drainQueue();
    }

    private void drainQueue() {
        if (opInFlight || opQueue.isEmpty()) {
            return;
        }

        opInFlight = true;

        timeoutRunnable = () -> {
            line("TIMEOUT - no BLE callback, unsticking queue");
            timeoutRunnable = null;
            opInFlight = false;
            drainQueue();
        };

        mainH.postDelayed(timeoutRunnable, 4000);

        Runnable next = opQueue.poll();

        try {
            next.run();
        } catch (Exception e) {
            line("BLE operation exception: " + e);
            opDone();
        }
    }

    private void opDone() {
        if (timeoutRunnable != null) {
            mainH.removeCallbacks(timeoutRunnable);
            timeoutRunnable = null;
        }

        opInFlight = false;
        drainQueue();
    }

    /*
     * ------------------------------------------------------------------
     * Bond receiver
     * ------------------------------------------------------------------
     */

    private final BroadcastReceiver bondReceiver =
            new BroadcastReceiver() {

        @Override
        public void onReceive(Context ctx, Intent i) {

            if (!BluetoothDevice.ACTION_BOND_STATE_CHANGED
                    .equals(i.getAction())) {
                return;
            }

            BluetoothDevice d =
                    i.getParcelableExtra(
                            BluetoothDevice.EXTRA_DEVICE);

            int state =
                    i.getIntExtra(
                            BluetoothDevice.EXTRA_BOND_STATE,
                            -1);

            String label;

            if (state == BluetoothDevice.BOND_BONDED) {
                label = "BONDED";
            } else if (state == BluetoothDevice.BOND_BONDING) {
                label = "BONDING";
            } else if (state == BluetoothDevice.BOND_NONE) {
                label = "BOND_NONE";
            } else {
                label = String.valueOf(state);
            }

            line("BOND STATE " + label +
                    " (" +
                    (d != null ? d.getAddress() : "?") +
                    ")");

            logRaw("BOND_STATE " + label +
                    " addr=" + (d != null ? d.getAddress() : "?"));

            if (state == BluetoothDevice.BOND_BONDED
                    && pendingDevice != null
                    && d != null
                    && d.getAddress().equals(
                    pendingDevice.getAddress())
                    && gatt == null) {

                BluetoothDevice toConnect = pendingDevice;
                pendingDevice = null;

                line("CONNECTING (post-bond) " +
                        toConnect.getAddress());

                logRaw("CONNECTING_POST_BOND addr=" +
                        toConnect.getAddress());

                updateStatus("● CONNECTING " + toConnect.getName());

                if (BuildConfig.COPY_H) return;      // 0.145.0 COPYH
                gatt = toConnect.connectGatt(
                        MainActivity.this,
                        false,
                        cb,
                        BluetoothDevice.TRANSPORT_LE);

            } else if (state == BluetoothDevice.BOND_NONE
                    && pendingDevice != null) {

                line("BONDING FAILED/CANCELLED - " +
                        "not connecting");

                logRaw("BONDING_FAILED_OR_CANCELLED addr=" +
                        (d != null ? d.getAddress() : "?"));

                pendingDevice = null;
            }
        }
    };

    /*
     * ------------------------------------------------------------------
     * GATT callback
     * ------------------------------------------------------------------
     */

    private final BluetoothGattCallback cb =
            new BluetoothGattCallback() {

        @Override
        public void onConnectionStateChange(
                BluetoothGatt g,
                int status,
                int state) {

            line("GATT state=" +
                    state +
                    " status=" +
                    status);

            logRaw("GATT_STATE_CHANGE state=" + state +
                    " status=" + status);

            if (state ==
                    BluetoothProfile.STATE_CONNECTED) {

                /*
                 * CORRECTED: a real, reproducible bug caught by
                 * cross-checking a real captured log - Android's own
                 * BLE stack fires onConnectionStateChange(CONNECTED)
                 * TWICE in a row (~10ms apart) on some connection
                 * attempts, confirmed in 2 of 3 real logs checked.
                 * Without this guard, discoverServices() (and
                 * everything downstream of it - CLIENT_HELLO, R22,
                 * every subscription) would fire twice per actual
                 * connection, risking duplicate sends and general
                 * protocol confusion nothing in this investigation
                 * has ever specifically accounted for.
                 */
                if (alreadyHandledThisConnection) {

                    line("(duplicate GATT_CONNECTED callback - " +
                            "ignoring, already handled)");
                    logRaw("GATT_CONNECTED_DUPLICATE_IGNORED");

                    return;
                }

                alreadyHandledThisConnection = true;

                line("GATT CONNECTED");
                logRaw("GATT_CONNECTED");
                try { double rs = StrapRestart.reconnected(System.currentTimeMillis()); if (rs >= 0) logRaw(String.format(Locale.UK, "STRAP_RESTART reconnected after_s=%.1f reply=%d", rs, StrapRestart.replyCode())); } catch (Throwable ignored) { }      // 0.115.0
                liveRxCount = 0;
                clockRetried = false;
                imuGuardDone = false;
                mainH.postDelayed(() -> rawCapCheck("reconnect"), 20000L);      // 0.140.0 RAWCAP: a capture left on is stopped once past its time; START is never sent again
                lastStrapRxMs = System.currentTimeMillis();   // 0.7.3: link watchdog
                BtRecovery.ok("strap");
                updateStatus("● CONNECTED");
                try { DayLog.setLastAddr(MainActivity.this, g.getDevice().getAddress()); } catch (Throwable ignored) { }
                dayLogBackoffMs = 60000L;
                if (easyConnectPending) logRaw("EASY_CONNECT_OK mode=" + (passiveConnectPending ? "passive" : "direct"));
                easyConnectPending = false;
                passiveConnectPending = false;
                easyConnectFails = 0;
                dayLogReconnectAttempts = 0;
                g.discoverServices();

            } else if (state ==
                    BluetoothProfile.STATE_DISCONNECTED) {

                line("GATT DISCONNECTED");
                // was: logRaw("GATT_DISCONNECTED");      // 0.149.0 X (was)
                logRaw(disconnectLine149(status));      // 0.149.0 X: X2a (STABLE21 P1): the drop's GATT status on the disconnect line (a key line since 0.149.0)
                ecgSteps.end("link lost");      // 0.151.1 STARTRACE
                if (pullAckActive) pullFailed1511("link lost");      // 0.151.1 DATAFIX
                if (pullAckActive) { pullAckActive = false; pullGeneration++; logRaw("PULL_LINK_LOST the running pull ended with the link (" + historicalFragments.size() + " frames saved; chunks not acked stay on the strap for the next pull)"); mainH.post(() -> { try { recordPullOutcomeAndSummarize(); } catch (Throwable t) { logRaw("PULL_LINK_LOST summary failed " + t); } }); }      // 0.147.0 PULLDROP (AUDIT-STABLE M4): 11 / 11 PULL_WATCHDOG stalls had a disconnect inside; the old loop blind-acked 0x17 on the next link (557 writes in 4 pulls)
                try {      // 0.115.0: the strap acting on a restart; with the day logger off nothing else reconnects, so one reconnect at +30 s
                    double ds = StrapRestart.dropped(System.currentTimeMillis());
                    if (ds >= 0) {
                        logRaw(String.format(Locale.UK, "STRAP_RESTART link_dropped after_s=%.1f reply=%d", ds, StrapRestart.replyCode()));
                        if (!DayLog.enabled(MainActivity.this)) mainH.postDelayed(() -> { if (gatt == null && !isDestroyed() && (instance == MainActivity.this || headless == MainActivity.this)) connectBondedResearchStrap("strap_restart", false); }, 30000L);
                    }
                } catch (Throwable ignored) { }
                try { inReadingDisarm("disconnected"); } catch (Throwable ignored) { }      // 0.112.0: the in-reading probe switch goes off and a running probe ends
                try { WindowProbe.onDisconnected(); } catch (Throwable ignored) { }      // 0.146.0 PROBE62: a running window probe ends
                updateStatus("○ DISCONNECTED");

                boolean directEasyFailed = easyConnectPending && !passiveConnectPending;
                if (easyConnectPending) {
                    easyConnectFails++;
                    logRaw("EASY_CONNECT_FAILED status=" + status + " mode=" + (passiveConnectPending ? "passive" : "direct") +
                            " fails=" + easyConnectFails);
                }
                easyConnectPending = false;
                passiveConnectPending = false;
                if (directEasyFailed) {
                    // 0.5.8: a direct connect right after a drop can fail (status 133); NOOP then lets Android connect
                    // when the strap answers (autoConnect=true). Do the same once, with no scan and no Location.
                    mainH.postDelayed(() -> { if (gatt == null) connectBondedResearchStrap("auto_after_fail", true); }, 1500);
                }

                rssiMonitoringActive = false;
                alreadyHandledThisConnection = false;

                try {
                    g.close();
                } catch (Exception ignored) {
                }

                if (timeoutRunnable != null) {
                    mainH.removeCallbacks(
                            timeoutRunnable);
                    timeoutRunnable = null;
                }

                gatt = null;
                cmdWrite = null;

                opQueue.clear();
                opInFlight = false;

                labradorActive = false;
                recordingComplete = false;

                experimentActive = false;

                ecgEverRunThisConnection = false;
            }
        }

        @Override
        public void onServicesDiscovered(
                BluetoothGatt g,
                int status) {

            line("services discovered status=" +
                    status);

            rssiMonitoringActive = true;
            g.readRemoteRssi();
            logRaw("BUILD " + buildTag());
            batteryCmdsSent = false;
            schedulePeriodicBatteryRead(g);
            // 0.3.0: ask the strap itself for battery level and extended battery info once per
            // connection, 10 s after discovery, never during a recording or a history pull.
            mainH.postDelayed(() -> {
                if (batteryCmdsSent || gatt == null || cmdWrite == null
                        || ecgSessionRunning || pullAckActive) {
                    return;
                }
                batteryCmdsSent = true;
                sendPuffinPayload(26, new byte[0], "GET_BATTERY_LEVEL");
            }, 10000);

            /*
             * Request the 2M PHY explicitly. Real finding from NOOP's
             * own upstream (PR #537): the app never called
             * setPreferredPhy() at all, so every connection ran on
             * the older 1M PHY by default despite 2M (roughly double
             * the symbol rate) being available since Bluetooth 5.
             * Checked our own code - same gap, confirmed. This is
             * about throughput, not acknowledgment - a slower PHY
             * would still work, just more slowly - so it's unlikely
             * to explain the ECG silence directly, but it's a real,
             * low-risk improvement worth having regardless,
             * especially given the v16 timing hypothesis where a
             * faster offload burst could matter.
             */
            g.setPreferredPhy(
                    BluetoothDevice.PHY_LE_2M_MASK,
                    BluetoothDevice.PHY_LE_2M_MASK,
                    BluetoothDevice.PHY_OPTION_NO_PREFERRED);

            dumpAllServices(g);

            mainH.postDelayed(() -> {
                if (gatt != null && rssiMonitoringActive) {
                    schedulePeriodicGattReEnum(gatt);
                }
            }, 30000);

            subscribeHeartRateIfPresent(g);
            subscribeServiceChangedIfPresent(g);
            readDeviceInfoIfPresent(g);

            BluetoothGattService s =
                    g.getService(svc);

            if (s == null) {
                line("ERROR: fd4b service not found");
                return;
            }

            cmdWrite =
                    s.getCharacteristic(cmd);

            line("fd4b service found");

            /*
             * ORDER FIXED - per a real community finding (b-nnett/
             * goose issue #60): the confirmed-working order is
             * CLIENT_HELLO first, THEN subscribe to notifications.
             * We had this backwards (subscribing to all four
             * characteristics before ever sending the hello) since
             * the very start of this investigation. Unlikely to be
             * the whole explanation for our silence given we do get
             * real responses for plenty of other opcodes already -
             * but it's a genuine correctness issue worth fixing
             * regardless, and matches the confirmed real order
             * rather than something we assumed.
             */
            if (cmdWrite != null) {

                enqueue(() -> {

                    if (gateRefuses(Protocol.clientHello(), "CLIENT_HELLO")) { opDone(); return; }      // 0.146.0 SENDGATE: F1, the one gate before the write (FIX146: decided before the TX lines; a refusal logs SENDGATE only) (onServicesDiscovered)
                    line("TX CLIENT_HELLO " +
                            "(confirmed write) - sent BEFORE " +
                            "subscribing, per #60's confirmed order");

                    cmdWrite.setWriteType(
                            BluetoothGattCharacteristic
                                    .WRITE_TYPE_DEFAULT);

                    cmdWrite.setValue(
                            Protocol.clientHello());

                    if (!g.writeCharacteristic(
                            cmdWrite)) {

                        line("writeCharacteristic() " +
                                "rejected " +
                                "(CLIENT_HELLO)");

                        opDone();
                    }
                });
            }

            subscribe(
                    g,
                    s.getCharacteristic(cmdN));

            subscribe(
                    g,
                    s.getCharacteristic(eventN));

            subscribe(
                    g,
                    s.getCharacteristic(dataN));

            subscribe(
                    g,
                    s.getCharacteristic(extraN));
        }

        @Override
        public void onReadRemoteRssi(
                BluetoothGatt g,
                int rssi,
                int status) {
            if (status == BluetoothGatt.GATT_SUCCESS) lastRssiOkMs = System.currentTimeMillis();   // 0.5.9

            /*
             * Continuous RSSI monitoring - a physically distinct
             * channel from everything else we've watched all
             * investigation (frame content). Body tissue near the
             * antenna/clasp can measurably affect RF coupling, so
             * this is checked as its own dimension, logged
             * continuously so it can be correlated against the
             * MARK_TOUCH_START/END timestamps independent of
             * whatever the strap chooses to send us.
             */
            // was: logRaw("RSSI value=" + rssi + " status=" + status);      // 0.147.0 RSSI (was)
            { long nowR = System.currentTimeMillis(); if (rssiLogDue147(rssi, status, lastRssiLogged147, lastRssiLogMs147, nowR)) { logRaw("RSSI value=" + rssi + " status=" + status); lastRssiLogged147 = rssi; lastRssiLogMs147 = nowR; } }      // 0.147.0 RSSI: RSSI (AUDIT-STABLE S6): the line only when it moved more than 5 dB, once a minute, or on a failed read (29-46k lines a day at 1 Hz); the 1-s read itself is unchanged

            if (rssiMonitoringActive) {

                mainH.postDelayed(() -> {
                    if (gatt != null && rssiMonitoringActive) {
                        gatt.readRemoteRssi();
                    }
                }, 1000);
            }
        }

        @Override
        public void onMtuChanged(
                BluetoothGatt g,
                int mtu,
                int status) {

            /*
             * Never logged before this point despite clearly being
             * negotiated already (we've reliably seen 244-byte
             * notification payloads, which can't fit in the default
             * 23-byte MTU) - most likely peer-initiated, since we've
             * never called requestMtu() ourselves. Added purely for
             * visibility; not expected to be touch-differential since
             * this normally negotiates once, early in the connection.
             */
            lastMtu = mtu;
            line("MTU changed to " + mtu + " status=" + status);
            logRaw("MTU_CHANGED mtu=" + mtu + " status=" + status);
        }

        @Override
        public void onPhyUpdate(
                BluetoothGatt g,
                int txPhy,
                int rxPhy,
                int status) {

            /*
             * Passive - we never request a PHY change ourselves, this
             * only fires if something (peer-initiated or a stack
             * default) changes it. A subsystem powering on internally
             * and needing more throughput is exactly the kind of
             * thing that could trigger this, and it's a channel
             * nothing else we've built could have caught.
             */
            line("*** PHY UPDATE: txPhy=" + txPhy + " rxPhy=" + rxPhy +
                    " status=" + status + " ***");
            logRaw("PHY_UPDATE txPhy=" + txPhy + " rxPhy=" + rxPhy +
                    " status=" + status);
        }

        @Override
        public void onPhyRead(
                BluetoothGatt g,
                int txPhy,
                int rxPhy,
                int status) {

            logRaw("PHY_READ txPhy=" + txPhy + " rxPhy=" + rxPhy +
                    " status=" + status);
        }

        @Override
        public void onCharacteristicWrite(
                BluetoothGatt g,
                BluetoothGattCharacteristic c,
                int status) {

            line("WRITE " +
                    shortUuid(c.getUuid()) +
                    " status=" +
                    status);

            Runnable cb = pendingWriteCallback;
            pendingWriteCallback = null;

            opDone();

            if (cb != null) {
                cb.run();
            }
        }

        @Override
        public void onDescriptorWrite(
                BluetoothGatt g,
                BluetoothGattDescriptor d,
                int status) {

            line("CCCD " +
                    shortUuid(
                            d.getCharacteristic()
                                    .getUuid()) +
                    " status=" +
                    status);

            opDone();
        }

        /*
         * Device Information reads - modern signature (API 33+)
         * supplies value directly.
         */
        @Override
        public void onCharacteristicRead(
                BluetoothGatt g,
                BluetoothGattCharacteristic c,
                byte[] value,
                int status) {

            handleCharacteristicRead(c, value, status);
        }

        /*
         * Older Android read callback.
         */
        @Override
        public void onCharacteristicRead(
                BluetoothGatt g,
                BluetoothGattCharacteristic c,
                int status) {

            handleCharacteristicRead(c, c.getValue(), status);
        }

        /*
         * Android versions which supply value directly.
         */
        @Override
        public void onCharacteristicChanged(
                BluetoothGatt g,
                BluetoothGattCharacteristic c,
                byte[] value) {

            handleRx(c, value);
        }

        /*
         * Older Android callback.
         */
        @Override
        public void onCharacteristicChanged(
                BluetoothGatt g,
                BluetoothGattCharacteristic c) {

            byte[] value = c.getValue();

            handleRx(c, value);
        }
    };

    /*
     * ------------------------------------------------------------------
     * RX decoder / capture
     * ------------------------------------------------------------------
     */

    /*
     * ------------------------------------------------------------------
     * FRAME REASSEMBLY on 0005 (26 Sep). A frame larger than one BLE
     * notification (MTU 247 -> 244-byte payloads) arrives in pieces, and
     * only the first piece starts with the AA 01 header. Our router
     * only acted on header-bearing notifications, so every R16 record
     * (1584 bytes = 6 x 244 + 120) lost its last 1340 bytes - the whole
     * sample area. Verified offline: rebuilding the 26 R16 records from
     * the logged pieces of the 26 Sep pull gave 26/26 valid CRC32.
     *
     * A new frame is only recognised if its CRC16 header checks out, so
     * a continuation piece that happens to start with AA 01 can't be
     * mistaken for one. Limited to 0005 (the history/data channel) so
     * the 0007 Labrador path keeps its own handling.
     * ------------------------------------------------------------------
     */
    private java.io.ByteArrayOutputStream reasmBuf = null;
    private int reasmExpected = 0;
    private int reasmFragments = 0;

    private boolean frameHeaderCrcOk(byte[] v) {
        if (v.length < 8) return false;
        int h = Protocol.crc16Modbus(v, 0, 6);
        return (v[6] & 0xff) == (h & 0xff) &&
                (v[7] & 0xff) == ((h >>> 8) & 0xff);
    }

    /** A complete frame, or null while a larger one is still arriving. */
    private byte[] reassembleData0005(byte[] value) {

        boolean headerHere = value.length >= 8 &&
                (value[0] & 0xff) == 0xAA && (value[1] & 0xff) == 0x01 &&
                frameHeaderCrcOk(value);

        if (reasmBuf != null) {
            if (headerHere) {
                logRaw("REASM_ABANDONED expected=" + reasmExpected +
                        " got=" + reasmBuf.size() +
                        " fragments=" + reasmFragments);
                reasmBuf = null;
                // fall through: treat this piece as a new frame
            } else {
                reasmBuf.write(value, 0, value.length);
                reasmFragments++;
                if (reasmBuf.size() < reasmExpected) {
                    return null;
                }
                byte[] all = reasmBuf.toByteArray();
                reasmBuf = null;
                if (all.length > reasmExpected) {
                    logRaw("REASM_OVERFLOW extra=" +
                            (all.length - reasmExpected));
                }
                return java.util.Arrays.copyOf(all, reasmExpected);
            }
        }

        if (headerHere) {
            int total = ((value[2] & 0xff) | ((value[3] & 0xff) << 8)) + 8;
            if (total > value.length && total <= 8192) {
                reasmBuf = new java.io.ByteArrayOutputStream(total);
                reasmBuf.write(value, 0, value.length);
                reasmExpected = total;
                reasmFragments = 1;
                return null;
            }
        }
        return value;
    }

    private void handleRx(
            BluetoothGattCharacteristic c,
            byte[] value) {

        if (value == null) {
            return;
        }
        lastStrapRxMs = System.currentTimeMillis();   // 0.7.3: link watchdog
        if (battLevelChar.equals(c.getUuid()) && value.length > 0) {
            noteBattery(value[0] & 0xff, "notify");
        }
        if ("0005".equals(shortUuid(c.getUuid()))) {
            byte[] full = reassembleData0005(value);
            if (full == null) {
                return; // piece of a larger frame, held until complete
            }
            value = full;
        }
        handleRxFrame(c, value);
    }

    private void handleRxFrame(
            BluetoothGattCharacteristic c,
            byte[] value) {

        if (value == null) {
            return;
        }

        rxCount++;

        String uuid = shortUuid(c.getUuid());
        FrameMonitor.note(System.currentTimeMillis(), uuid, value);                    // 0.20.0: the Live frames screen

        /*
         * Always preserve the raw packet first.
         */
        boolean quietScreen = pullAckActive && "0005".equals(uuid);
        if (!quietScreen) {
            line("");
            line("========== RX #" + rxCount + " ==========");
            line("CHANNEL " + uuid);
            line("LENGTH  " + value.length);
            line("RAW     " + Protocol.hex(value));
        }

        /*
         * Every RX event now also persists here unconditionally - not
         * just the ones with dedicated handlers below. This was the
         * same class of gap the bonding sequence had: something only
         * ever went to the on-screen line() view and silently never
         * reached the file a real capture gets analyzed from. Found
         * this time via the ECG gate value test, whose actual RX
         * reaction (a Labrador identity broadcast) only showed up in
         * a SAVE LOG snapshot, never in this file.
         */
        /*
         * COMPACT LOGGING during pulls (26 Sep): the first working offload
         * wrote 31 MB in 3.5 min, 98% of it three hex copies of every
         * history frame - which the historical bin already holds byte for
         * byte. During a pull, 0005 frames get one short line here.
         */
        if (uuid != null && uuid.contains("0005")) liveRxCount++;          // 0.19.0: live frames since this link came up (the fast dead-link limit)
        if (quietScreen) {
            logRaw("RX_GENERIC channel=" + uuid +
                    " len=" + value.length +
                    (value.length > 9 ? " type=" + (value[8] & 0xff) +
                            " b9=" + (value[9] & 0xff) : ""));
        } else {
            logRaw("RX_GENERIC channel=" + uuid +
                    " len=" + value.length +
                    " raw=" + Protocol.hex(value));
        }

        logEventFrame(uuid, value);

        checkPendingEcgGateConfirmation(value);

        /*
         * Existing generic protocol summary.
         */
        if (!quietScreen) {
            try {
                line("FRAME   " +
                        Protocol.frameSummary(value));
            } catch (Exception e) {
                line("FRAME   summary-error: " + e);
            }
        }

        /*
         * Decode the normal AA 01 envelope where possible.
         */
        decodeEnvelope(value);

        /*
         * Timestamp candidates.
         */
        scanForTimestamps(value);

        /*
         * MAX86176 console confirmation - deliberately checked on
         * EVERY incoming frame regardless of envelope type, not just
         * type=0x32 like before. We've already found three separate
         * envelope types this session (0x31, 0x24-echoes, the waveform
         * shapes) that our code had zero awareness of until we went
         * looking - gating the one check that actually answers
         * "did the scanner really start" behind a specific assumed
         * type risked exactly the same blind spot. This runs
         * unconditionally now so a real confirmation can't be missed
         * just because it arrived somewhere we didn't expect.
         */
        checkForEcgConsoleConfirmation(value);

        /*
         * Special handling for Labrador 0007 traffic.
         */
        if ("0007".equals(uuid)) {
            handleLabradorFragment(value);
        }

        /*
         * Standard Bluetooth SIG Heart Rate Measurement.
         */
        if (hrMeasurement.equals(c.getUuid())) {
            parseHeartRate(value);
        }

        /*
         * Real historical-data burst (type=0x2F cmd=0x80) and its
         * accompanying human-readable firmware debug log
         * (type=0x32 cmd=0x02) - both identified from a real NOOP
         * app BLE snoop capture. These can arrive on any subscribed
         * channel, not just 0007, so this check is channel-agnostic
         * and reads the envelope's type/cmd bytes directly.
         */
        if (value.length >= 11 && (value[0] & 0xff) == 0xAA) {

            int envType = value[8] & 0xff;
            int envCmd = value[10] & 0xff;
            censusNote(envType, value);                                                          // 0.16.0 TEST
            if (envType == 0x24) { try { StrapConfigScan.onReply(envCmd, value); } catch (Throwable ignored) { } }      // 0.51.0: read-only settings scan (no-op when none runs)
            if (envType == 0x24) { try { AfeReadProbe.onReply(envCmd, value); } catch (Throwable ignored) { } }         // 0.106.0: read-only AFE GET probe (no-op when none runs)
            if (envType == 0x24) { try { OpcodeReadProbe.onReply(envCmd, value); } catch (Throwable ignored) { } }       // 0.111.0: read-only opcode probe (no-op when none runs)
            if (envType == 0x24) { try { inReadingReply(envCmd, value); } catch (Throwable ignored) { } }                 // 0.112.0: in-reading opcode probe (no-op unless armed or running)
            if (envType == 0x24) { try { strapReply146(envCmd, value); } catch (Throwable ignored) { } }      // 0.146.0 PROBE62: the window probe's replies, the 81 / 82 replies of the timed captures and the raw capture (D1)

            if (envType == 0x2F) {
                /*
                 * FIXED (26 Sep): every type-47 record, whatever byte 10
                 * holds. The old filter required byte10 == 0x80; on the
                 * R16/R17 family byte 10 is "common sensor flags" and our
                 * own live R17 frames carry 0x00 there in 1737 of 2104
                 * cases - so R16 records would have been dropped on
                 * arrival even if a pull had ever reached them.
                 */
                handleHistoricalBurstFrame(uuid, value);
            } else if (envType == 0x38) {
                handlePuffinMetadata(value);
            } else if (envType == 0x34) {
                // 52 HISTORICAL_IMU_DATA_STREAM - a 5/MG history body
                // type (NOOP WhoopBleClient.isOffloadFrame). Saved so it
                // is inside the bin before any chunk containing it is acked.
                saveHistoricalFragment(value);
                pullIdleCycles = 0;
                bumpHistCensus(52);
                logRaw("HIST_IMU_FRAME len=" + value.length +
                        " raw=" + Protocol.hex(value));
            } else if (envType == 0x32 && envCmd == 0x02) {
                dumpAsciiRuns(value);
                extractCursorFromDebugText(value);
            } else if (envType == 40) {
                LiveHr.onRealtimeFrame(getApplicationContext(), value);   // 0.11.1: the strap's live heart rate and beat intervals
            } else if (envType == 43) {
                handleRealtimeEcgFrame(uuid, value);
            } else if (envType == 0x31) {
                /*
                 * FIXED (26 Sep): these "STATUS31" frames are the strap's
                 * history chunk markers - METADATA, packet type 49 on
                 * this firmware (NOOP maps 49 and 56 both to METADATA).
                 * byte10: 1 HISTORY_START, 2 HISTORY_END, 3 COMPLETE.
                 * Seen on the 26 Sep pull: one START at the beginning,
                 * then the same END (trim 11577, end_data
                 * 39 2D 00 00 10 00 00 00) repeated, unacked.
                 */
                if (envCmd == 0x02) {
                    decodeStatusFrame31(value);
                }
                if (envCmd >= 1 && envCmd <= 3) {
                    handlePuffinMetadata(value);
                }
            } else if (envType == 0x24 &&
                    envCmd >= 115 && envCmd <= 118) {
                handleKeyWalkReply(envCmd, value);
            } else if (envType == 0x24 &&
                    (envCmd == 119 || envCmd == 121)) {

                /*
                 * CORRECTED - previously just said "see ASCII/hex
                 * above", far less rigorous than the GET_FF_VALUE
                 * decoder despite being the SAME structure (per
                 * #890: [0x01] + 32-byte NUL-padded key + value) and
                 * being the exact namespace enable_raw_data_w_ecg
                 * itself lives in. Now applies the same result-code
                 * check (the #2193 bug pattern - a FAILURE reply can
                 * echo the key with zero padding, indistinguishable
                 * from a real empty value if the result code is
                 * never checked) and multi-byte value reading (the
                 * #907 bug pattern - values are not always single-
                 * byte) that GET_FF_VALUE already has.
                 */
                int dcResultCode = value.length > 12 ?
                        (value[12] & 0xff) : -1;
                boolean dcResultIsSuccess = dcResultCode == 1;

                String dcKeyEchoed = "";
                String dcValueStr = "";

                if (dcResultIsSuccess && value.length >= 13 + 1 + 32 &&
                        value[13] == 0x01) {

                    StringBuilder kb = new StringBuilder();

                    for (int i = 0; i < 32; i++) {
                        int b = value[14 + i] & 0xff;
                        if (b == 0) break;
                        kb.append((char) b);
                    }

                    dcKeyEchoed = kb.toString();

                    StringBuilder vb = new StringBuilder();

                    for (int i = 0; i < 32 &&
                            14 + 32 + i < value.length; i++) {
                        int b = value[14 + 32 + i] & 0xff;
                        if (b == 0) break;
                        vb.append((char) b);
                    }

                    dcValueStr = vb.toString();

                    line("*** GET_DEVICE_CONFIG_VALUE REPLY (cmd=" +
                            envCmd + "): key=\"" + dcKeyEchoed +
                            "\" storedValue=\"" + dcValueStr +
                            "\" - REAL STORED STATE ***");

                    logRaw("DEVICE_CONFIG_VALUE_REPLY cmd=" + envCmd +
                            " key=" + dcKeyEchoed +
                            " storedValue=" + dcValueStr +
                            " raw=" + Protocol.hex(value));
                    if (envCmd == 121 && !dcKeyEchoed.isEmpty()) deviceSettings.put(dcKeyEchoed, dcValueStr.isEmpty() ? "(empty)" : dcValueStr);      // 0.27.1

                } else if (!dcResultIsSuccess &&
                        value.length >= 13 + 1 + 32 && value[13] == 0x01) {

                    StringBuilder kb = new StringBuilder();

                    for (int i = 0; i < 32; i++) {
                        int b = value[14 + i] & 0xff;
                        if (b == 0) break;
                        kb.append((char) b);
                    }

                    dcKeyEchoed = kb.toString();

                    line("*** GET_DEVICE_CONFIG_VALUE REPLY (cmd=" +
                            envCmd + "): key=\"" + dcKeyEchoed +
                            "\" resultCode=" + dcResultCode + " - NOT " +
                            "SUCCESS, this is a REFUSED/FAILED read, " +
                            "NOT a real stored value ***");

                    if (envCmd == 121 && !dcKeyEchoed.isEmpty()) deviceSettings.put(dcKeyEchoed, "refused (result " + dcResultCode + ")");      // 0.27.1
                    logRaw("DEVICE_CONFIG_VALUE_REFUSED cmd=" + envCmd +
                            " key=" + dcKeyEchoed +
                            " resultCode=" + dcResultCode +
                            " raw=" + Protocol.hex(value));

                } else {

                    line("*** DEVICE_CONFIG_VALUE REPLY (cmd=" +
                            envCmd + ") resultCode=" + dcResultCode +
                            " - unrecognized shape, see hex above ***");

                    logRaw("DEVICE_CONFIG_VALUE_REPLY cmd=" + envCmd +
                            " resultCode=" + dcResultCode +
                            " raw=" + Protocol.hex(value));
                }

            } else if (envType == 0x24 && envCmd == 128) {

                /*
                 * GET_FF_VALUE reply - the real, authoritative
                 * read-back for the SET_FF_VALUE/SET_CONFIG (120)
                 * namespace. Payload after the header is expected to
                 * mirror the SET_FF_VALUE echo shape: [0x01][32-byte
                 * NUL-padded key][value]. Decoded explicitly so
                 * the actual stored value is visible directly, not
                 * left as raw hex to parse by hand.
                 *
                 * CORRECTED: values are NOT always single-byte - a
                 * real bug found in #907 ("max_collection_backlog
                 * reads '0.0'" - a 3-character value truncated by a
                 * single-byte reader). Now reads the FULL NUL-
                 * terminated ASCII string after the key field, same
                 * as the key itself, capped at 32 bytes as a sane
                 * bound.
                 */
                String keyEchoed = "";
                String storedValueStr = "";
                int storedValueSingleByte = -1;

                /*
                 * CORRECTED per a real bug found and fixed in #2193:
                 * a FAILURE reply echoes the requested key back with
                 * zero padding, which - if the result code is never
                 * checked - is indistinguishable from a genuine
                 * stored value of empty/zero. Check the result code
                 * (value[12], same position as every other
                 * COMMAND_RESPONSE we decode) FIRST; only trust the
                 * echoed value when it reads SUCCESS(1).
                 */
                int resultCode = value.length > 12 ?
                        (value[12] & 0xff) : -1;
                boolean resultIsSuccess = resultCode == 1;

                if (resultIsSuccess && value.length >= 13 + 1 + 32 + 1 &&
                        value[13] == 0x01) {

                    StringBuilder kb = new StringBuilder();

                    for (int i = 0; i < 32; i++) {
                        int b = value[14 + i] & 0xff;
                        if (b == 0) break;
                        kb.append((char) b);
                    }

                    keyEchoed = kb.toString();

                    StringBuilder vb = new StringBuilder();

                    for (int i = 0; i < 32 &&
                            14 + 32 + i < value.length; i++) {
                        int b = value[14 + 32 + i] & 0xff;
                        if (b == 0) break;
                        vb.append((char) b);
                    }

                    storedValueStr = vb.toString();
                    storedValueSingleByte = value[14 + 32] & 0xff;

                } else if (!resultIsSuccess && value.length >= 13 + 1 + 32 &&
                        value[13] == 0x01) {

                    /*
                     * A FAILURE (or other non-success) reply that
                     * still echoes the key - exactly the shape #2193
                     * warns about. Extract the key for context, but
                     * NEVER claim a stored value from this reply.
                     */
                    StringBuilder kb = new StringBuilder();

                    for (int i = 0; i < 32; i++) {
                        int b = value[14 + i] & 0xff;
                        if (b == 0) break;
                        kb.append((char) b);
                    }

                    keyEchoed = kb.toString();

                    line("*** GET_FF_VALUE REPLY: key=\"" + keyEchoed +
                            "\" resultCode=" + resultCode + " - NOT " +
                            "SUCCESS, this is a REFUSED/FAILED read, " +
                            "NOT a real stored value of empty/zero " +
                            "(the exact #2193 bug pattern) ***");

                    logRaw("GET_FF_VALUE_REFUSED key=" + keyEchoed +
                            " resultCode=" + resultCode +
                            " raw=" + Protocol.hex(value));

                    return;
                }

                line("*** GET_FF_VALUE REPLY: key=\"" + keyEchoed +
                        "\" storedValue=\"" + storedValueStr +
                        "\" (firstByte=" + storedValueSingleByte +
                        " 0x" + String.format("%02X", storedValueSingleByte) +
                        ") - THIS IS THE REAL STORED STATE, not an " +
                        "echo of what we wrote ***");

                logRaw("GET_FF_VALUE_REPLY key=" + keyEchoed +
                        " storedValue=" + storedValueStr +
                        " raw=" + Protocol.hex(value));

                updateLastFfValueDisplay(keyEchoed, storedValueStr);

            } else if (envType == 0x24 &&
                    (envCmd == 117 || envCmd == 118 || envCmd == 115 ||
                            envCmd == 116)) {

                /*
                 * Real key-walk reply, confirmed from #917 with
                 * actual byte examples - two namespaces, same shape:
                 * 117/118 = feature-flag keys, 115/116 = device-config
                 * keys. START(117/115) reply: [revision][count LE
                 * u16, or byte+pad - width genuinely ambiguous per
                 * the PR itself]. SEND_NEXT(118/116) reply:
                 * [const=0x01][index][validKey][key name ASCII if
                 * valid, zero-padded otherwise].
                 */
                String namespace = (envCmd == 117 || envCmd == 118)
                        ? "FEATURE_FLAG" : "DEVICE_CONFIG";

                if (envCmd == 117 || envCmd == 115) {

                    /*
                     * CORRECTED per a real bug found and fixed in
                     * #898/#907: a FAILURE(0) or PENDING(2) reply was
                     * being misread as "successfully enumerated, zero
                     * keys" because revision/count were printed
                     * without checking the result code first. Only
                     * SUCCESS(1) opens a real walk - anything else is
                     * the verb declining, not an empty list.
                     */
                    int resultCode = value.length > 12 ?
                            (value[12] & 0xff) : -1;

                    if (resultCode != 1) {

                        line("*** START_" + namespace + "_KEY_EXCHANGE " +
                                "REPLY: resultCode=" + resultCode +
                                " - NOT SUCCESS, this is the verb " +
                                "declining/pending, NOT a real " +
                                "revision/count - walk should not " +
                                "proceed on this ***");
                        logRaw("START_KEY_EXCHANGE_DECLINED namespace=" +
                                namespace + " resultCode=" + resultCode +
                                " raw=" + Protocol.hex(value));

                    } else {

                    int revision = value.length > 13 ?
                            (value[13] & 0xff) : -1;
                    int countByte = value.length > 14 ?
                            (value[14] & 0xff) : -1;
                    int countU16 = value.length > 15 ?
                            countByte | ((value[15] & 0xff) << 8) :
                            countByte;

                    line("*** START_" + namespace + "_KEY_EXCHANGE " +
                            "REPLY: revision=" + revision +
                            " count(byte)=" + countByte +
                            " count(u16)=" + countU16 +
                            " - width genuinely ambiguous, both " +
                            "printed ***");
                    logRaw("START_KEY_EXCHANGE_REPLY namespace=" +
                            namespace + " revision=" + revision +
                            " countByte=" + countByte +
                            " countU16=" + countU16 +
                            " raw=" + Protocol.hex(value));

                    }

                } else {

                    int index = value.length > 14 ?
                            (value[14] & 0xff) : -1;
                    boolean validKey = value.length > 15 &&
                            value[15] != 0;

                    String keyName = "";

                    if (validKey) {
                        StringBuilder kb = new StringBuilder();
                        for (int i = 16; i < value.length - 4 &&
                                i < 16 + 32; i++) {
                            int b = value[i] & 0xff;
                            if (b == 0) break;
                            kb.append((char) b);
                        }
                        keyName = kb.toString();
                    }

                    boolean isEndMarker = index == 0xFF;

                    line("*** SEND_NEXT_" + namespace + " REPLY: " +
                            "index=" + index + " validKey=" + validKey +
                            " key=\"" + keyName + "\"" +
                            (isEndMarker ? " (0xFF END MARKER)" : "") +
                            " ***");

                    logRaw("SEND_NEXT_REPLY namespace=" + namespace +
                            " index=" + index + " validKey=" + validKey +
                            " key=" + keyName +
                            " raw=" + Protocol.hex(value));

                    if (validKey && !keyName.isEmpty()) {
                        line("    >>> REAL KEY DISCOVERED: \"" +
                                keyName + "\" <<<");
                    }
                }

            } else if (envType == 0x24 &&
                    (envCmd == 139 || envCmd == 124 || envCmd == 125 ||
                            envCmd == 123)) {

                /*
                 * A REAL COMMAND_RESPONSE for one of the four opcodes
                 * the project's own EcgResearchAllowList groups as
                 * PROBE_OPCODES = {123, 124, 125, 139} - SELECT_WRIST
                 * included, per real PR discussion (#1969) noting its
                 * right/left mapping is unverified and "one value the
                 * measured firmware refuses" - meaning it gets a real,
                 * differentiated response unlike our three ECG toggles.
                 * Tracking it the same way to find out which value is
                 * actually accepted on this unit.
                 */
                String cmdName = envCmd == 139
                        ? "TOGGLE_REALTIME_FILTERED_ECG"
                        : envCmd == 124
                        ? "MAIN_CONTROL_ECG_DATA_GENERATION"
                        : envCmd == 125
                        ? "TOGGLE_SAVE_RAW_ECG"
                        : "SELECT_WRIST";

                int resultCode = value.length > 12 ? (value[12] & 0xff) : -1;

                String resultLabel;
                switch (resultCode) {
                    case 0: resultLabel = "FAILURE(0)"; break;
                    case 1: resultLabel = "SUCCESS(1)"; break;
                    case 2: resultLabel = "PENDING(2)"; break;
                    case 3: resultLabel = "UNSUPPORTED(3)"; break;
                    default: resultLabel = "unmapped(" + resultCode + ")";
                }

                line("*** REAL COMMAND_RESPONSE for " + cmdName +
                        " (cmd=" + envCmd + "): " + resultLabel + " ***");

                logRaw("ECG_COMMAND_RESPONSE cmd=" + envCmd +
                        " name=" + cmdName +
                        " result=" + resultLabel);

                recordEcgCommandResponse(envCmd, resultCode);

            } else if (envType == 0x24 && (envCmd == 126 || envCmd == 127)) {
                int rc = value.length > 12 ? (value[12] & 0xff) : -1;                 // 0.16.0 TEST gates: raw live (126), filtered save (127)
                logRaw("ECG_TEST_GATE_RESPONSE cmd=" + envCmd + " result=" + rc + " raw=" + Protocol.hex(value));
                getSharedPreferences("liveraw", MODE_PRIVATE).edit().putInt("r" + envCmd, rc).putLong("r" + envCmd + "_ms", System.currentTimeMillis()).apply();
            } else if (envType == 0x24 && envCmd == 120) {

                /*
                 * SET_FF_VALUE echo (cmd=120/0x78) - the confirmed-
                 * working mechanism we've used constantly since early
                 * in this investigation for R22 flags, the ECG gate,
                 * and the enable_sig12 calibration test. Never had
                 * its own named branch before now, so it was falling
                 * through to the generic "may be a real hit" catch
                 * below - alarming, but not a new finding each time;
                 * just this echo, unlabeled.
                 */
                int resultCode = value.length > 12 ? (value[12] & 0xff) : -1;

                logRaw("SET_FF_VALUE_ECHO cmd=120 resultByte=" +
                        resultCode + " raw=" + Protocol.hex(value));

            } else if (envType == 0x24) {

                /*
                 * A COMMAND_RESPONSE (type 0x24) for an opcode not in
                 * any of our named sets above - exactly what a hit
                 * from the neighboring-opcode sweep would look like.
                 * Flagged explicitly and distinctly so it can't blend
                 * into the raw log unnoticed.
                 */
                int resultCode = value.length > 12 ? (value[12] & 0xff) : -1;

                line("*** GENERIC COMMAND_RESPONSE for UNMAPPED cmd=" +
                        envCmd + " (0x" + String.format("%02X", envCmd) +
                        "): result byte=" + resultCode + " - THIS MAY " +
                        "BE A REAL HIT, INVESTIGATE ***");

                logRaw("GENERIC_COMMAND_RESPONSE cmd=" + envCmd +
                        " resultByte=" + resultCode +
                        " raw=" + Protocol.hex(value));

                if (envCmd == 145 && resultCode == 1) {
                    mainH.post(this::cleanupLeftoverEcgSessionIfGuarded);
                }
                if (envCmd == StrapRestart.OPCODE) { StrapRestart.reply(resultCode); logRaw("STRAP_RESTART reply code=" + resultCode); }      // 0.115.0
                if (envCmd == 81) imuRawResp = resultCode;                                                // 0.50.0: the strap's answer to START_RAW_DATA (0 on 9 Nov with revision 1)
                if (envCmd == 34 && resultCode == 1 && value.length == 84) noteDataRange(value);          // 0.16.0: flash ring pointers
                if (envCmd == 11 && resultCode == 1) noteClockCheck(value);                              // 0.16.0: how far the strap clock is from the phone after a set

            } else if (envType != 0x2F && envType != 0x32 &&
                    envType != 43 && envType != 0x31 &&
                    envType != 0x24) {

                /*
                 * A genuinely unrecognized envelope type - dump its
                 * printable ASCII too (not just hex), the same way
                 * type=0x32 already gets, since console-style debug
                 * text could plausibly ride on a type we haven't
                 * catalogued yet.
                 */
                dumpAsciiRuns(value);
            }
        }

        /*
         * Recording-complete event.
         */
        if ("0004".equals(uuid)) {
            if (isRecordingComplete(value)) {
                recordingComplete = true;

                // 0x1D is a free-running strap timer (about every 600.6 s, also when no session is running), not an
                // ECG completion signal: 8 messages over 49 h fit one period to within 0.8 s. Only the old EXPERIMENT path
                // still treats it as a completion; everywhere else it is logged and nothing else happens.
                if (experimentActive) {
                    line("");
                    line("*** RECORDING COMPLETE DETECTED ***");

                    runFullCborAnalysisOnCompletion();
                } else {
                    logRaw("STRAP_TIMER_MESSAGE_0x1D (periodic, about every 600.6 s; not an ECG completion)");
                }

                logRaw("RECORDING_COMPLETE raw=" +
                        Protocol.hex(value) +
                        " experimentActive=" + experimentActive +
                        " startsSent=" + experimentStartsSent +
                        " completionsSeenBefore=" +
                        experimentCompletionsSeen);
                // context for decoding the payload: what the session looked like when it fired
                logRaw("ECG_COMPLETE_CONTEXT sessionRunning=" + ecgSessionRunning
                        + " elapsedS=" + (ecgSessionRunning ? (System.currentTimeMillis() - ecgSessionStartMs) / 1000 : -1)
                        + " strapState=" + ecgStrapState + " strapResult=" + ecgStrapResult
                        + " strapHr=" + ecgStrapHr + " strapHrv=" + ecgStrapHrv
                        + " interruptions=" + ecgRuleInterruptions + " marks=" + ecgMarks.size()
                        + " batteryPct=" + lastBatteryPct);

                /*
                 * UNCONDITIONAL AUTO-PULL - found by rechecking our
                 * own project's memory notes: an earlier session
                 * documented this exact event (type=48 cmd=0x1D on
                 * fd4b0004) as the confirmed ECG completion signal,
                 * with data retrieved via a type-47 pull immediately
                 * after. The only existing auto-pull path required
                 * experimentActive (the old EXPERIMENT 3x button
                 * specifically) - every other test this session,
                 * including all of today's, never sets that flag, so
                 * every RECORDING_COMPLETE this session has fired
                 * with no pull ever following it. This fires an
                 * immediate pull on ANY recording-complete event,
                 * regardless of which test triggered it - the first
                 * time this session that's actually happened.
                 */
                if (!experimentActive) {

                    // REMOVED (26 Sep): this sent sendCustom(0x2F, 0x01,
                    // 0x00) - a frame whose type byte is 0x2F, the
                    // HISTORICAL_DATA *record* type, not a command. It
                    // came from a misread earlier in the project and did
                    // nothing useful; it fired mid-offload on 26 Sep.
                    // Pulls are started by REAL HISTORICAL PULL only.
                    logRaw("RECORDING_COMPLETE_SEEN (no auto-pull)");
                }

                if (experimentActive) {

                    experimentCompletionsSeen++;

                    line("*** EXPERIMENT: completion #" +
                            experimentCompletionsSeen +
                            " of 3 seen ***");

                    if (experimentCompletionsSeen >= 3) {

                        line("*** EXPERIMENT: all 3 " +
                                "completions seen ***");

                        logRaw("EXPERIMENT_ALL_COMPLETIONS_SEEN");

                        if (autoPullAfterExperiment) {

                            line("*** EXPERIMENT: auto-firing " +
                                    "PULL now ***");

                            logRaw("EXPERIMENT_AUTO_PULL_FIRING");

                            sendCustom(0x2F, 0x01, 0x00);

                        } else {

                            line("(auto-pull not enabled - " +
                                    "use PULL button manually)");
                        }

                        experimentActive = false;
                    }
                }
            }
        }

        line("========== END RX ==========");
    }

    /*
     * Decode the common AA 01 packet header without assuming
     * that every byte has already been understood.
     */
    private void decodeEnvelope(byte[] v) {

        if (v.length < 11) {
            return;
        }

        if ((v[0] & 0xff) != 0xAA) {
            return;
        }

        line(String.format(
                "HEADER  AA 01  len/field=%02X %02X",
                v[2] & 0xff,
                v[3] & 0xff));

        line(String.format(
                "FIELDS  type=0x%02X seq=0x%02X " +
                        "cmd=0x%02X",
                v[8] & 0xff,
                v[9] & 0xff,
                v[10] & 0xff));
    }

    /*
     * Labrador packets are currently delivered on 0007.
     *
     * Do not interpret their payload as ECG yet.
     */
    private void handleLabradorFragment(
            byte[] value) {

        labradorPacketCount++;

        /*
         * Always persist the full raw packet, unconditionally -
         * not just during a controlled experiment.
         */
        logRaw("RX_0007_FULL len=" + value.length +
                " active=" + labradorActive +
                " raw=" + Protocol.hex(value));

        line("");
        line("LABRADOR 0007 FRAGMENT #" +
                labradorPacketCount +
                (labradorActive ? " [ACTIVE]" : " [BACKGROUND]"));

        line("LABRADOR LENGTH=" +
                value.length);

        /*
         * First 32 bytes.
         */
        int first = Math.min(
                32,
                value.length);

        byte[] head =
                Arrays.copyOfRange(
                        value,
                        0,
                        first);

        line("HEAD    " +
                Protocol.hex(head));

        /*
         * Last 32 bytes.
         */
        int start =
                Math.max(
                        0,
                        value.length - 32);

        byte[] tail =
                Arrays.copyOfRange(
                        value,
                        start,
                        value.length);

        line("TAIL    " +
                Protocol.hex(tail));

        /*
         * Printable ASCII runs.
         */
        dumpAsciiRuns(value);

        /*
         * Common integer interpretations.
         */
        dumpIntegerCandidates(value);

        /*
         * Persist the raw bytes (separate .bin file, exact
         * concatenated payload, no text formatting in the way) and
         * buffer a copy for a full CBOR pass once the recording
         * completes.
         */
        saveBinaryFragment(value);

        byte[] copy = new byte[value.length];
        System.arraycopy(value, 0, copy, 0, value.length);
        labradorFragments.add(copy);

        /*
         * CBOR structural candidate scan on this fragment alone.
         */
        analysePotentialCbor(value);

        line("LABRADOR FRAGMENT END");
    }

    /*
     * Print printable ASCII sequences of length >= 4.
     */
    private void dumpAsciiRuns(byte[] v) {

        StringBuilder run =
                new StringBuilder();

        int start = -1;

        for (int i = 0; i < v.length; i++) {

            int b = v[i] & 0xff;

            boolean printable =
                    b >= 0x20 && b <= 0x7e;

            if (printable) {

                if (run.length() == 0) {
                    start = i;
                }

                run.append((char) b);

            } else {

                if (run.length() >= 4) {

                    line(String.format(
                            "ASCII   @%d \"%s\"",
                            start,
                            run.toString()));
                }

                run.setLength(0);
                start = -1;
            }
        }

        if (run.length() >= 4) {

            line(String.format(
                    "ASCII   @%d \"%s\"",
                    start,
                    run.toString()));
        }
    }

    /*
     * Explicit check for the firmware's own "MAX86176: Set ECG ON"
     * console line - the strap's real analog-front-end confirmation
     * that generation actually started, confirmed from NOOP's own
     * PR #1727. Kept separate from the generic dumpAsciiRuns() print
     * so its presence or absence is a clear, tracked fact rather than
     * something that could scroll by unnoticed in a long log.
     */
    private void checkForEcgConsoleConfirmation(byte[] v) {

        String text = new String(
                v, java.nio.charset.StandardCharsets.US_ASCII);

        if (text.contains("MAX86176") && text.contains("ECG ON")) {

            maxEcgOnSeen = true;

            line("*** CONFIRMED: firmware console logged " +
                    "\"MAX86176: Set ECG ON\" ***");

            logRaw("MAX86176_SET_ECG_ON_CONFIRMED");
        }
    }

    private void recordEcgCommandResponse(int cmd, int resultCode) {
        ecgCommandResponsesThisAttempt.put(cmd, resultCode);
    }

    /*
     * Reports the final verdict for this ECG attempt using the same
     * categories NOOP's own Whoop5EcgProbe.kt defines - so "what
     * actually happened" is named precisely instead of re-derived
     * ad hoc each time. Call this once, right after ECG STOP.
     */
    private void reportEcgAttemptVerdict() {

        line("");
        line("=== ECG ATTEMPT VERDICT (NOOP Whoop5EcgProbe categories) ===");

        if (ecgCommandResponsesThisAttempt.isEmpty()) {

            line("*** VERDICT: NoReplies - no COMMAND_RESPONSE arrived " +
                    "at all for any of the 3 ECG commands. The strap " +
                    "answered nothing at the application layer - only " +
                    "the low-level BLE write ack was ever confirmed. ***");

            logRaw("ECG_VERDICT=NoReplies");
            return;
        }

        boolean anyFailure = false;
        boolean anyUnsupported = false;
        StringBuilder detail = new StringBuilder();

        for (Map.Entry<Integer, Integer> e : ecgCommandResponsesThisAttempt.entrySet()) {

            int cmd = e.getKey();
            int result = e.getValue();

            String cmdName = cmd == 139 ? "TOGGLE_REALTIME_FILTERED_ECG"
                    : cmd == 124 ? "MAIN_CONTROL_ECG_DATA_GENERATION"
                    : "TOGGLE_SAVE_RAW_ECG";

            detail.append(cmdName).append("=").append(result).append(" ");

            if (result == 0) anyFailure = true;
            if (result == 3) anyUnsupported = true;
        }

        line("Responses seen: " + detail);

        /*
         * FIXED - real, decoded type=43 data is unambiguous success on
         * its own, regardless of maxEcgOnSeen (a console-text match
         * that has never fired for this client) or the toggle result
         * codes. Found after the frame-padding fix produced 190 real
         * type=43 frames in one session, which this function still
         * reported as "Inconclusive" because it only ever checked
         * maxEcgOnSeen, not realtimeEcgFragments directly. Checked
         * first, ahead of anyFailure/anyUnsupported, since a genuine
         * data stream settles the question outright regardless of
         * what any individual toggle's result code was.
         */
        if (realtimeEcgFragments != null && !realtimeEcgFragments.isEmpty()) {

            int totalBytes = 0;
            for (byte[] frag : realtimeEcgFragments) {
                totalBytes += frag.length;
            }

            line("*** VERDICT: RealDataReceived - " +
                    realtimeEcgFragments.size() + " real type=43 " +
                    "frames (" + totalBytes + " bytes) actually " +
                    "arrived and were decoded. This is genuine, " +
                    "confirmed ECG data, not an inference from a " +
                    "toggle's result code. ***");

            logRaw("ECG_VERDICT=RealDataReceived detail=" + detail +
                    " frameCount=" + realtimeEcgFragments.size() +
                    " totalBytes=" + totalBytes);

            return;
        }

        if (anyUnsupported) {

            line("*** VERDICT: OpcodeUnsupported - the firmware does " +
                    "not implement one of these opcodes at all. ***");

            logRaw("ECG_VERDICT=OpcodeUnsupported detail=" + detail);

        } else if (anyFailure) {

            line("*** VERDICT: a command was REFUSED (FAILURE). If " +
                    "that command asks for realtime ECG data, this is " +
                    "DataRequestRefused - the firmware knows the opcode " +
                    "and refused to run it. If not, this is just " +
                    "CommandRefused and says nothing about the block " +
                    "question. ***");

            logRaw("ECG_VERDICT=Refused detail=" + detail);

        } else if (!maxEcgOnSeen &&
                (realtimeEcgFragments == null || realtimeEcgFragments.isEmpty())) {

            line("*** VERDICT: AcceptedButSilent - every command that " +
                    "replied returned SUCCESS, yet no ECG packet arrived. " +
                    "This does not identify a cause - data banked to " +
                    "flash rather than streamed, an entitlement gate, or " +
                    "an electrode circuit that never closed would all " +
                    "look exactly like this. ***");

            logRaw("ECG_VERDICT=AcceptedButSilent detail=" + detail);

        } else {

            line("*** VERDICT: Inconclusive - mixed/unexpected result " +
                    "codes. See detail above. ***");

            logRaw("ECG_VERDICT=Inconclusive detail=" + detail);
        }
    }

    /*
     * Fires a real, waiting callback the moment the strap's own echo
     * of a specific SET_CONFIG flag name actually arrives, rather than
     * the BLE-layer write ack, which fires earlier and doesn't mean
     * the strap has actually processed the value yet. See the field
     * declaration comment above for the full context.
     *
     * CORRECTED - a real, serious bug found by precisely checking a
     * captured log: this only ever checked whether the flag NAME
     * appeared in the echo text, never the result code. Verified
     * against every session where the exact echo can be reconstructed
     * (going back to September 11th): enable_raw_data_w_ecg's
     * SET_CONFIG write consistently gets resultByte=0 (FAILURE),
     * while every other R22 flag in the same burst gets resultByte=1
     * (SUCCESS) - a real, distinct refusal, not a matching pattern.
     * Every prior "ECG_GATE_REAL_ECHO_CONFIRMED" was a name match on
     * a write that had actually been refused. Now checks the result
     * code (byte 12, same position as every other COMMAND_RESPONSE)
     * and reports plainly when the gate was refused rather than
     * silently proceeding as if it had succeeded.
     */
    private void checkPendingEcgGateConfirmation(byte[] v) {

        if (pendingEcgGateConfirmationCallback == null
                || pendingEcgGateConfirmationFlagName == null) {
            return;
        }

        String text = new String(
                v, java.nio.charset.StandardCharsets.US_ASCII);

        if (text.contains(pendingEcgGateConfirmationFlagName)) {

            int gateResultCode = v.length > 12 ? (v[12] & 0xff) : -1;

            if (gateResultCode != 1) {

                line("*** ECG GATE WRITE REFUSED for \"" +
                        pendingEcgGateConfirmationFlagName +
                        "\" - resultCode=" + gateResultCode +
                        " (NOT SUCCESS). This is a REAL, DISTINCT " +
                        "refusal - every other R22 flag in this same " +
                        "burst gets resultByte=1. Every prior attempt " +
                        "proceeded to START anyway because this check " +
                        "only looked for the flag name, never the " +
                        "result code - now fixed. Proceeding to START " +
                        "regardless, so this can still be compared " +
                        "against a genuinely-accepted run if one is " +
                        "ever seen ***");

                logRaw("ECG_GATE_WRITE_REFUSED flag=" +
                        pendingEcgGateConfirmationFlagName +
                        " resultCode=" + gateResultCode);

            } else {

                line("*** REAL ECG GATE CONFIRMATION ECHO RECEIVED for " +
                        "\"" + pendingEcgGateConfirmationFlagName +
                        "\" - resultCode=1 (SUCCESS), genuinely " +
                        "accepted this time ***");

                logRaw("ECG_GATE_REAL_ECHO_CONFIRMED flag=" +
                        pendingEcgGateConfirmationFlagName +
                        " resultCode=1");
            }

            Runnable cb = pendingEcgGateConfirmationCallback;

            pendingEcgGateConfirmationCallback = null;
            pendingEcgGateConfirmationFlagName = null;

            cb.run();
        }
    }

    /*
     * Extracts the real progress cursor from a "Trim: 0xBBBBBBBB:OOOOOOOO"
     * debug-text line (confirmed format from the firmware's own console
     * output, seen repeatedly this session in "History burst success"
     * messages). Packs the two 4-byte values as an 8-byte little-endian
     * cursor, matching this protocol's general byte-order convention,
     * and stores it for the next 0x17 ack to echo back verbatim.
     */
    private static final java.util.regex.Pattern TRIM_PATTERN =
            java.util.regex.Pattern.compile(
                    "Trim:\\s*0x([0-9A-Fa-f]{8}):([0-9A-Fa-f]{8})");

    private void extractCursorFromDebugText(byte[] v) {

        String text = new String(
                v, java.nio.charset.StandardCharsets.US_ASCII);

        java.util.regex.Matcher m = TRIM_PATTERN.matcher(text);

        if (!m.find()) {
            return;
        }

        long blockIndex = Long.parseLong(m.group(1), 16);
        long byteOffset = Long.parseLong(m.group(2), 16);

        byte[] cursor = new byte[8];

        cursor[0] = (byte) (blockIndex & 0xFF);
        cursor[1] = (byte) ((blockIndex >> 8) & 0xFF);
        cursor[2] = (byte) ((blockIndex >> 16) & 0xFF);
        cursor[3] = (byte) ((blockIndex >> 24) & 0xFF);
        cursor[4] = (byte) (byteOffset & 0xFF);
        cursor[5] = (byte) ((byteOffset >> 8) & 0xFF);
        cursor[6] = (byte) ((byteOffset >> 16) & 0xFF);
        cursor[7] = (byte) ((byteOffset >> 24) & 0xFF);

        lastKnownCursor = cursor;

        line("*** REAL CURSOR CAPTURED: block=0x" +
                String.format("%08X", blockIndex) +
                " offset=0x" + String.format("%08X", byteOffset) +
                " - next 0x17 ack will echo it ***");

        logRaw("CURSOR_CAPTURED block=" + blockIndex +
                " offset=" + byteOffset +
                " raw=" + Protocol.hex(cursor));
    }

    /*
     * Show selected little-endian integer candidates.
     *
     * This is deliberately diagnostic only.
     */
    private void dumpIntegerCandidates(
            byte[] v) {

        int count =
                Math.min(
                        v.length - 3,
                        64);

        if (count <= 0) {
            return;
        }

        for (int i = 0; i <= count; i += 4) {

            long x =
                    Protocol.u32le(v, i);

            line(String.format(
                    "U32LE   @%d = %d (0x%08X)",
                    i,
                    x,
                    x));
        }
    }

    /*
     * ------------------------------------------------------------------
     * CBOR structural decoder (merged in from the parallel
     * ChatGPT-assisted branch - this is what actually found a real
     * CBOR map at byte offset 37 inside the Maverick/WG50 identity
     * burst on 0007, containing a 108-element array not yet mapped
     * to a meaning)
     * ------------------------------------------------------------------
     */

    private void analysePotentialCbor(byte[] fragment) {

        /*
         * Search for likely CBOR map/array markers. We deliberately
         * don't assume the fragment starts on a CBOR boundary.
         */
        for (int i = 0; i < fragment.length; i++) {

            int x = fragment[i] & 0xff;

            if (x == 0xA7 || x == 0xA2 || x == 0xA1 || x == 0x98) {

                String s = String.format(
                        Locale.US,
                        "CBOR-CANDIDATE @%d = 0x%02X",
                        i, x);

                line(s);
                writeAnalysis(s);
            }
        }

        /*
         * Known-area check: every identity burst we've seen so far
         * has a CBOR map header (0xA7 = map, 7 pairs) sitting at a
         * consistent offset of 37.
         */
        if (fragment.length > 37) {

            String s = String.format(
                    Locale.US,
                    "KNOWN-AREA CHECK @37: 0x%02X",
                    fragment[37] & 0xff);

            line(s);
            writeAnalysis(s);

            if ((fragment[37] & 0xff) == 0xA7) {

                line("KNOWN CBOR MAP FOUND AT OFFSET 37");
                writeAnalysis("KNOWN CBOR MAP FOUND AT OFFSET 37");
            }
        }
    }

    private static class CborParser {

        byte[] data;
        int pos;

        List<String> lines = new ArrayList<>();

        CborParser(byte[] data) {
            this(data, 0);
        }

        CborParser(byte[] data, int startOffset) {
            this.data = data;
            this.pos = startOffset;
        }

        void parseTopLevel() {

            add("CBOR parse begins at offset " + pos);

            try {
                parseItem(0);
            } catch (Exception e) {
                add("CBOR parser stopped: " + e.getMessage());
            }

            add("CBOR parser final offset=" + pos + "/" + data.length);

            if (pos < data.length) {
                add("TRAILING BYTES @" + pos + ": " +
                        Protocol.hex(slice(pos, data.length)));
            }
        }

        private void parseItem(int level) {

            if (pos >= data.length)
                throw new RuntimeException("EOF");

            int offset = pos;
            int initial = data[pos++] & 0xff;
            int major = initial >>> 5;
            int ai = initial & 0x1f;
            String indent = indent(level);

            if (initial == 0xF6) {
                add(indent + "@" + offset + " NULL (F6)");
                return;
            }

            if (ai == 31) {
                add(indent + "@" + offset + " INDEFINITE/UNSUPPORTED");
                return;
            }

            long n = readAdditional(ai);

            switch (major) {

                case 0:
                    add(indent + "@" + offset + " UINT " + n);
                    break;

                case 1:
                    add(indent + "@" + offset + " NINT " + (-1L - n));
                    break;

                case 2:
                    add(indent + "@" + offset + " BYTES len=" + n);
                    skip(n);
                    break;

                case 3:
                    if (n > Integer.MAX_VALUE ||
                            pos + (int) n > data.length) {
                        throw new RuntimeException("bad text length");
                    }
                    String s = new String(
                            data, pos, (int) n,
                            java.nio.charset.StandardCharsets.UTF_8);
                    pos += (int) n;
                    add(indent + "@" + offset + " TEXT \"" + s + "\"");
                    break;

                case 4:
                    add(indent + "@" + offset + " ARRAY len=" + n);
                    if (n > 10000)
                        throw new RuntimeException("array too large");
                    for (int i = 0; i < n; i++) {
                        add(indent + "  [" + i + "]");
                        parseItem(level + 1);
                    }
                    break;

                case 5:
                    add(indent + "@" + offset + " MAP pairs=" + n);
                    if (n > 10000)
                        throw new RuntimeException("map too large");
                    for (int i = 0; i < n; i++) {
                        add(indent + "  KEY");
                        parseItem(level + 1);
                        add(indent + "  VALUE");
                        parseItem(level + 1);
                    }
                    break;

                case 6:
                    add(indent + "@" + offset + " TAG " + n);
                    parseItem(level + 1);
                    break;

                case 7:
                    add(indent + "@" + offset + " SIMPLE/FLOAT ai=" + ai);
                    break;

                default:
                    add(indent + "@" + offset + " UNKNOWN");
            }
        }

        private long readAdditional(int ai) {

            if (ai < 24) return ai;

            if (ai == 24) {
                ensure(1);
                return data[pos++] & 0xffL;
            }

            if (ai == 25) {
                ensure(2);
                long v = ((data[pos] & 0xffL) << 8) | (data[pos + 1] & 0xffL);
                pos += 2;
                return v;
            }

            if (ai == 26) {
                ensure(4);
                long v = ((data[pos] & 0xffL) << 24)
                        | ((data[pos + 1] & 0xffL) << 16)
                        | ((data[pos + 2] & 0xffL) << 8)
                        | (data[pos + 3] & 0xffL);
                pos += 4;
                return v;
            }

            if (ai == 27) {
                ensure(8);
                long v = 0;
                for (int i = 0; i < 8; i++) {
                    v = (v << 8) | (data[pos + i] & 0xffL);
                }
                pos += 8;
                return v;
            }

            throw new RuntimeException("unsupported additional info " + ai);
        }

        private void skip(long n) {
            if (n < 0 || n > Integer.MAX_VALUE)
                throw new RuntimeException("invalid length");
            ensure((int) n);
            pos += (int) n;
        }

        private void ensure(int n) {
            if (n < 0 || pos + n > data.length) {
                throw new RuntimeException(
                        "EOF at " + pos + " need " + n);
            }
        }

        private byte[] slice(int a, int b) {
            if (a < 0) a = 0;
            if (b > data.length) b = data.length;
            if (b < a) b = a;
            byte[] x = new byte[b - a];
            System.arraycopy(data, a, x, 0, x.length);
            return x;
        }

        private String indent(int level) {
            StringBuilder s = new StringBuilder();
            for (int i = 0; i < level; i++) s.append("  ");
            return s.toString();
        }

        private void add(String s) {
            lines.add(s);
        }
    }

    private static class F6Analysis {
        int count = 0;
        List<Integer> runs = new ArrayList<>();
    }

    private F6Analysis analyseF6(byte[] b) {

        F6Analysis result = new F6Analysis();
        int run = 0;

        for (byte x : b) {
            if ((x & 0xff) == 0xF6) {
                result.count++;
                run++;
            } else {
                if (run > 0) {
                    result.runs.add(run);
                    run = 0;
                }
            }
        }

        if (run > 0) result.runs.add(run);

        return result;
    }

    private byte[] combineLabradorFragments() {

        int total = 0;
        for (byte[] f : labradorFragments) total += f.length;

        byte[] out = new byte[total];
        int pos = 0;

        for (byte[] f : labradorFragments) {
            System.arraycopy(f, 0, out, pos, f.length);
            pos += f.length;
        }

        return out;
    }

    /*
     * Finds the first 0xA7 (CBOR map, 7 pairs) byte in the buffer.
     *
     * Every identity burst captured so far has one at offset 37
     * within its first fragment, but this scans rather than
     * hardcoding 37, since fragment sizes/order could vary.
     */
    private int findFirstCborMapOffset(byte[] b) {

        for (int i = 0; i < b.length; i++) {
            if ((b[i] & 0xff) == 0xA7) {
                return i;
            }
        }

        return -1;
    }

    private void runFullCborAnalysisOnCompletion() {

        if (labradorFragments.isEmpty()) {
            line("NO 0007 DATA CAPTURED TO ANALYSE");
            return;
        }

        byte[] combined = combineLabradorFragments();

        line("");
        line("========== LABRADOR REASSEMBLED ==========");
        line("FRAGMENTS=" + labradorFragments.size());
        line("TOTAL BYTES=" + combined.length);

        writeAnalysis("");
        writeAnalysis("========== LABRADOR REASSEMBLED ==========");
        writeAnalysis("FRAGMENTS=" + labradorFragments.size());
        writeAnalysis("TOTAL BYTES=" + combined.length);

        line("========== STRUCTURAL CBOR ANALYSIS ==========");
        writeAnalysis("========== STRUCTURAL CBOR ANALYSIS ==========");

        int mapOffset = findFirstCborMapOffset(combined);

        if (mapOffset < 0) {

            line("NO CBOR MAP MARKER (0xA7) FOUND IN REASSEMBLED DATA");
            writeAnalysis(
                    "NO CBOR MAP MARKER (0xA7) FOUND IN REASSEMBLED DATA");

        } else {

            line("Starting structural parse at confirmed map offset " +
                    mapOffset);
            writeAnalysis(
                    "Starting structural parse at confirmed map offset " +
                            mapOffset);

            CborParser parser = new CborParser(combined, mapOffset);
            parser.parseTopLevel();

            for (String s : parser.lines) {
                line(s);
                writeAnalysis(s);
            }
        }

        F6Analysis f6 = analyseF6(combined);

        line("F6 COUNT=" + f6.count);
        line("F6 RUNS=" + f6.runs);
        writeAnalysis("F6 COUNT=" + f6.count);
        writeAnalysis("F6 RUNS=" + f6.runs);

        labradorFragments.clear();
    }

    /*
     * ------------------------------------------------------------------
     * Full GATT enumeration - dumps every service/characteristic the
     * strap exposes, not just the fd4b one we've been filtering to.
     * Runs automatically on every connect.
     * ------------------------------------------------------------------
     */

    /*
     * Periodic full GATT re-enumeration, every 30s for the life of
     * the connection - a backstop for Service Changed, since some
     * peripherals don't reliably send that indication even when
     * their structure genuinely changes. Piggybacks on the same
     * rssiMonitoringActive lifetime as the other periodic checks.
     */
    /*
     * 22 Oct: dumpAllServices only READS the services Android already holds (BluetoothGatt.getServices()), so this never
     * cost radio time. What it cost was log space: every connect started another 30 s chain without ending the old one, so
     * a night with 5 reconnects logged the whole tree about every 16 s (2,135 times, 64,200 lines). Now there is one chain
     * (a generation number retires the old ones) and the tree is written only when it differs from the last one written.
     */
    private int gattReEnumGen = 0;
    private int lastGattEnumSignature = Integer.MIN_VALUE;

    private void schedulePeriodicGattReEnum(BluetoothGatt g) {
        gattReEnumGen++;
        lastGattEnumSignature = Integer.MIN_VALUE;          // a new connection: write the tree once
        schedulePeriodicGattReEnum(g, gattReEnumGen);
    }

    private void schedulePeriodicGattReEnum(BluetoothGatt g, final int gen) {

        if (!rssiMonitoringActive || gen != gattReEnumGen) {
            return;
        }

        int sig = 17;
        try {
            for (BluetoothGattService sv : g.getServices()) {
                sig = sig * 31 + sv.getUuid().hashCode();
                sig = sig * 31 + sv.getCharacteristics().size();
            }
        } catch (RuntimeException ignored) { }
        if (sig != lastGattEnumSignature) {
            lastGattEnumSignature = sig;
            line("--- GATT enumeration (first on this connection, or the service tree changed) ---");
            logRaw("PERIODIC_GATT_REENUM_BEGIN");
            dumpAllServices(g);
            logRaw("PERIODIC_GATT_REENUM_END");
        }

        mainH.postDelayed(() -> {
            if (gatt != null && rssiMonitoringActive && gen == gattReEnumGen) {
                schedulePeriodicGattReEnum(gatt, gen);
            }
        }, 30000);
    }

    private void dumpAllServices(BluetoothGatt g) {

        line("");
        line("========== FULL GATT ENUMERATION ==========");
        logRaw("GATT_ENUM_BEGIN");

        List<BluetoothGattService> services = g.getServices();

        line("TOTAL SERVICES=" + services.size());
        logRaw("GATT_ENUM total_services=" + services.size());

        for (BluetoothGattService s : services) {

            line("SERVICE " + s.getUuid());
            logRaw("GATT_ENUM SERVICE=" + s.getUuid());

            for (BluetoothGattCharacteristic c : s.getCharacteristics()) {

                String propsStr = describeProps(c.getProperties());

                line("  CHAR " + c.getUuid() + " props=" + propsStr);
                logRaw("GATT_ENUM   CHAR=" + c.getUuid() +
                        " props=" + propsStr);

                for (BluetoothGattDescriptor d : c.getDescriptors()) {

                    line("    DESC " + d.getUuid());
                    logRaw("GATT_ENUM     DESC=" + d.getUuid());
                }
            }
        }

        line("========== END GATT ENUMERATION ==========");
        logRaw("GATT_ENUM_END");
    }

    private String describeProps(int props) {

        StringBuilder sb = new StringBuilder();

        if ((props & BluetoothGattCharacteristic.PROPERTY_READ) != 0)
            sb.append("READ ");
        if ((props & BluetoothGattCharacteristic.PROPERTY_WRITE) != 0)
            sb.append("WRITE ");
        if ((props & BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE) != 0)
            sb.append("WRITE_NR ");
        if ((props & BluetoothGattCharacteristic.PROPERTY_NOTIFY) != 0)
            sb.append("NOTIFY ");
        if ((props & BluetoothGattCharacteristic.PROPERTY_INDICATE) != 0)
            sb.append("INDICATE ");
        if ((props & BluetoothGattCharacteristic.PROPERTY_BROADCAST) != 0)
            sb.append("BROADCAST ");
        if ((props & BluetoothGattCharacteristic.PROPERTY_SIGNED_WRITE) != 0)
            sb.append("SIGNED_WRITE ");
        if ((props & BluetoothGattCharacteristic.PROPERTY_EXTENDED_PROPS) != 0)
            sb.append("EXTENDED ");

        String out = sb.toString().trim();

        return out.isEmpty() ? "(none)" : out;
    }

    private void manualGattDump() {

        if (gatt == null) {
            line("NOT CONNECTED - cannot dump GATT");
            return;
        }

        dumpAllServices(gatt);
    }

    /*
     * ------------------------------------------------------------------
     * Config-value sweep - targets cmd=0x79 (GET_DEVICE_CONFIG_VALUE),
     * a real opcode name found in NOOP's own decompiled source, sitting
     * just below the confirmed-working 0x7B-0x8B cluster. Sweeps a
     * small key range (0x00-0x1F) rather than blindly trying all 256
     * possible cmd bytes against the real device.
     * ------------------------------------------------------------------
     */

    private void startCmdSweep() {

        if (gatt == null || cmdWrite == null) {
            line("NOT CONNECTED - cannot sweep");
            return;
        }

        sweepActive = true;
        sweepKey = 0;

        line("");
        line("*** CONFIG-VALUE SWEEP BEGIN: cmd=0x79 " +
                "(GET_DEVICE_CONFIG_VALUE), key 0x00-0x1F ***");
        logRaw("SWEEP_BEGIN cmd=0x79");

        runSweepStep();
    }

    private void stopCmdSweep() {

        sweepActive = false;

        line("*** SWEEP STOPPED at key=0x" +
                String.format("%02X", sweepKey) + " ***");
        logRaw("SWEEP_STOPPED at=" + sweepKey);
    }

    private void runSweepStep() {

        if (!sweepActive) {
            return;
        }

        if (sweepKey > 0x1F) {
            sweepActive = false;
            line("*** CONFIG-VALUE SWEEP COMPLETE ***");
            logRaw("SWEEP_COMPLETE");
            return;
        }

        int thisKey = sweepKey;

        line("SWEEP: GET_DEVICE_CONFIG_VALUE key=0x" +
                String.format("%02X", thisKey) +
                " (" + thisKey + "/31)");

        sendCustom(0x23, 0x79, thisKey);

        sweepKey++;

        mainH.postDelayed(this::runSweepStep, 1000);
    }

    /*
     * ------------------------------------------------------------------
     * SET/GET_DEVICE_CONFIG_VALUE - confirmed byte-exact from a real
     * NOOP debug-menu exchange against this same strap (session
     * 2026-09-07 09:06). cmd=119 (0x77) SET, cmd=121 (0x79) GET -
     * the same 0x79 we guessed correctly by opcode back in the
     * earlier config-value sweep, but with the WRONG argument shape:
     * it's not a single numeric key byte, it's a string key in a
     * fixed 32-byte null-padded field, which is why that sweep got
     * zero replies despite guessing the right opcode.
     *
     * Confirmed layout:
     *   byte 0        = 0x01 (prefix)
     *   bytes 1-32     = ASCII key, null-padded to 32 bytes
     *   byte 33 (SET only) = value byte
     *
     * GET_DEVICE_CONFIG_VALUE total = 33 bytes (no value byte)
     * SET_DEVICE_CONFIG_VALUE total = 34 bytes
     * ------------------------------------------------------------------
     */

    private static final int DEVICE_CONFIG_KEY_FIELD_LEN = 32;

    private byte[] buildDeviceConfigArg(String key, Integer valueByteOrNull) {

        byte[] keyBytes = key.getBytes(java.nio.charset.StandardCharsets.US_ASCII);

        if (keyBytes.length > DEVICE_CONFIG_KEY_FIELD_LEN) {
            throw new IllegalArgumentException(
                    "key too long for 32-byte field: " + key);
        }

        int totalLen = 1 + DEVICE_CONFIG_KEY_FIELD_LEN +
                (valueByteOrNull != null ? 1 : 0);

        byte[] out = new byte[totalLen];

        out[0] = 0x01;

        System.arraycopy(keyBytes, 0, out, 1, keyBytes.length);

        /*
         * Remaining bytes in the 32-byte field are already 0x00 -
         * Java zero-initialises new byte arrays.
         */

        if (valueByteOrNull != null) {
            out[totalLen - 1] = (byte) (int) valueByteOrNull;
        }

        return out;
    }

    private void getDeviceConfigValue(String key) {

        if (gatt == null || cmdWrite == null) {
            line("NOT CONNECTED");
            return;
        }

        byte[] arg = buildDeviceConfigArg(key, null);
        final int thisSeq = seq++;

        enqueue(() -> {

            byte[] f = Protocol.puffinFrame(0x23, 121, arg, thisSeq);

            if (gateRefuses(f, "GET_DEVICE_CONFIG_VALUE")) { opDone(); return; }      // 0.146.0 SENDGATE: F1, the one gate before the write (FIX146: decided before the TX lines; a refusal logs SENDGATE only) (getDeviceConfigValue)
            logRaw("TX GET_DEVICE_CONFIG_VALUE key=" + key +
                    " seq=0x" + String.format("%02X", thisSeq & 0xff) +
                    " raw=" + Protocol.hex(f));

            line("");
            line("TX GET_DEVICE_CONFIG_VALUE key=\"" + key + "\"");
            line("TX LEN =" + f.length);
            line("TX RAW =" + Protocol.hex(f));

            cmdWrite.setWriteType(
                    BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT);
            cmdWrite.setValue(f);

            if (!gatt.writeCharacteristic(cmdWrite)) {
                line("writeCharacteristic() rejected " +
                        "(GET_DEVICE_CONFIG_VALUE)");
                opDone();
            }
        });
    }

    /*
     * ------------------------------------------------------------------
     * GET_FF_VALUE (cmd=128/0x80) - the REAL, authoritative read-back
     * verb for the SET_FF_VALUE/SET_CONFIG (cmd=120) namespace we've
     * actually been writing enable_raw_data_w_ecg through. Found
     * directly in the real NOOP source (R22Disable.kt): a completely
     * different opcode from GET_DEVICE_CONFIG_VALUE (121), which
     * belongs to the SEPARATE SET_DEVICE_CONFIG_VALUE (119) namespace
     * we abandoned earlier. Their own code explicitly does not trust
     * a SET_FF_VALUE echo as proof of a real stored change - only a
     * 128 read-back counts as state. We've never sent this opcode at
     * all until now. Request body mirrors GET_DEVICE_CONFIG_VALUE's
     * own shape (0x01 + 32-byte NUL-padded key), by symmetry with the
     * sibling namespace's GET verb - not independently confirmed, but
     * the most reasonable inference available.
     * ------------------------------------------------------------------
     */
    private void getFeatureFlagValue(String key) {

        if (gatt == null || cmdWrite == null) {
            line("NOT CONNECTED");
            return;
        }

        byte[] arg = buildDeviceConfigArg(key, null);
        final int thisSeq = seq++;

        enqueue(() -> {

            byte[] f = Protocol.puffinFrame(0x23, 128, arg, thisSeq);

            if (gateRefuses(f, "GET_FF_VALUE")) { opDone(); return; }      // 0.146.0 SENDGATE: F1, the one gate before the write (FIX146: decided before the TX lines; a refusal logs SENDGATE only) (getFeatureFlagValue)
            logRaw("TX GET_FF_VALUE key=" + key +
                    " seq=0x" + String.format("%02X", thisSeq & 0xff) +
                    " raw=" + Protocol.hex(f));

            line("");
            line("TX GET_FF_VALUE key=\"" + key + "\" (the REAL " +
                    "read-back verb, cmd=128 - never sent before now)");
            line("TX LEN =" + f.length);
            line("TX RAW =" + Protocol.hex(f));

            cmdWrite.setWriteType(
                    BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT);
            cmdWrite.setValue(f);

            if (!gatt.writeCharacteristic(cmdWrite)) {
                line("writeCharacteristic() rejected (GET_FF_VALUE)");
                opDone();
            }
        });
    }

    /*
     * ------------------------------------------------------------------
     * CALIBRATION TEST for GET_FF_VALUE(128), using the one key the
     * real community has ALREADY confirmed gets a genuine read-back:
     * "enable_sig12" is documented in the real source (R22Disable.kt)
     * as moving from '2' (0x32) to '1' (0x31), CONFIRMED BY A REAL
     * GET_FF_VALUE(128) READ BEFORE AND AFTER (#423, #103) - the only
     * key with hardware proof this mechanism works at all.
     *
     * Our own two attempts to read enable_raw_data_w_ecg via
     * GET_FF_VALUE(128) got zero reply both times. This test
     * disambiguates why: if enable_sig12 ALSO comes back silent here,
     * our inferred request format itself must be wrong. If it comes
     * back with a real value, the format is right and the silence on
     * the ECG gate specifically is the real, meaningful finding.
     * ------------------------------------------------------------------
     */
    private void runFeatureFlagCalibrationTest() {

        if (gatt == null || cmdWrite == null) {
            line("NOT CONNECTED - cannot run calibration test");
            return;
        }

        line("");
        line("*** CALIBRATION TEST: enable_sig12 via SET_FF_VALUE then " +
                "GET_FF_VALUE(128) - this exact key/mechanism combo is " +
                "documented as working on real hardware (#423/#103). " +
                "If THIS comes back silent too, our GET_FF_VALUE request " +
                "format is wrong, not the ECG gate's storage ***");
        logRaw("FF_CALIBRATION_TEST_BEGIN key=enable_sig12");

        /*
         * Value comes from r22ValueFor() - confirmed '1' by #522, a
         * later, more specific live-workout capture that corrected a
         * transcription error in the original #103 capture (which
         * had read this one flag as '2').
         */
        sendR22Flag("enable_sig12", r22ValueFor("enable_sig12"));

        mainH.postDelayed(() -> {

            line("--- now reading it back via GET_FF_VALUE(128) ---");
            getFeatureFlagValue("enable_sig12");

            mainH.postDelayed(() ->
                    logRaw("FF_CALIBRATION_TEST_DONE - compare the " +
                            "GET_FF_VALUE_REPLY line above (or its " +
                            "absence) against this known-working case"),
                    3000);

        }, 1500);
    }

    /*
     * ------------------------------------------------------------------
     * STAGED R22 DISABLE PROBE - matches the real, careful methodology
     * from a merged PR (#932): '0' has NEVER been observed as a
     * confirmed real off-value in the FEATURE-FLAG namespace
     * specifically (120/128) - the assumption it works there is
     * borrowed by convention from the DEVICE-CONFIG namespace
     * (119/121), where it IS confirmed (the Broadcast-HR flag). Our
     * own "clean-slate" test has been blindly writing '0' to all 16
     * flags this entire investigation with no verification it does
     * anything at all - the same category of silent-no-op bug #932
     * found and fixed in the real app's own disable feature.
     *
     * This probes ONE flag first (enable_sig12 - the same probe key
     * #932 used, for the same reason: it's the one flag with a
     * confirmed hardware demonstration that a write to it moves
     * stored state at all), reads it back, and only proceeds to the
     * other 15 if that one genuinely changed. If GET_FF_VALUE stays
     * silent (as it has for us every time), this at minimum stops us
     * from ever again claiming "R22 cleared" without having checked.
     * ------------------------------------------------------------------
     */
    private void runStagedR22DisableProbe() {

        if (gatt == null || cmdWrite == null) {
            line("NOT CONNECTED - cannot run staged disable probe");
            return;
        }

        line("");
        line("*** STAGED R22 DISABLE PROBE - '0' has never been " +
                "confirmed to work in the feature-flag namespace. " +
                "Probing enable_sig12 alone first; only clearing the " +
                "other 15 if the read-back confirms it actually " +
                "changed ***");
        logRaw("STAGED_R22_DISABLE_BEGIN probeKey=enable_sig12");

        /*
         * Reset the always-visible readout to a clear "pending" state
         * before this probe's own reply (if any) can arrive - so a
         * stale reply left over from an earlier run/session can never
         * be mistaken for confirmation of THIS probe.
         */
        runOnUiThread(() -> {
            if (lastFfValueDisplay != null) {
                lastFfValueDisplay.setText(
                        "GET_FF_VALUE: (waiting for this probe's " +
                                "reply...)");
            }
        });

        // FIXED 27 Sep: this probe wrote '0', away from the official app's
        // '1' - a persistent change to the strap. It now writes the official
        // value, so running it can only restore, never alter, the setting.
        line("--- PROBE: writing the official '1' to enable_sig12, then reading back ---");
        sendR22Flag("enable_sig12", '1');

        mainH.postDelayed(() -> {

            line("--- reading it back via GET_FF_VALUE(128) - this " +
                    "is the only thing that can confirm the probe, " +
                    "not the write's own ack ***");
            getFeatureFlagValue("enable_sig12");

            /*
             * We can't programmatically branch on the reply here
             * (it's asynchronous and may never arrive), so this pauses
             * long enough for a human to read the GET_FF_VALUE_REPLY
             * line (or its absence) before deciding whether to
             * proceed - matching #932's "gate" stage conceptually,
             * just decided by the person running it rather than
             * automatically.
             */
            mainH.postDelayed(() -> {

                line("*** PROBE STAGE DONE - check the line above: " +
                        "did GET_FF_VALUE_REPLY show enable_sig12 " +
                        "storedValue=0 (i.e. 0x30)? If yes, tap " +
                        "CONFIRM PROBE PASSED - CLEAR REMAINING 15 " +
                        "below. If silent or unchanged, the probe " +
                        "failed - do not claim R22 was cleared ***");
                logRaw("STAGED_R22_DISABLE_PROBE_STAGE_DONE - " +
                        "awaiting manual confirmation before clearing " +
                        "remaining flags");

            }, 3000);

        }, 1500);
    }

    /*
     * Second stage, run only if the probe above was manually confirmed
     * to have actually changed the stored value - clears the
     * remaining 15 flags. Deliberately a separate, manually-triggered
     * step rather than automatic, so a silent/failed probe can never
     * lead to a false "R22 cleared" claim.
     */
    private void confirmProbePassedClearRemaining() {

        if (gatt == null || cmdWrite == null) {
            line("NOT CONNECTED - cannot clear remaining flags");
            return;
        }

        line("");
        line("*** PROBE CONFIRMED PASSED - clearing remaining 15 " +
                "R22 flags now ***");
        logRaw("STAGED_R22_DISABLE_CLEARING_REMAINING");

        int stepIndex = 0;

        for (int i = 0; i < R22_FLAGS.length; i++) {

            String flag = R22_FLAGS[i];

            if (flag.equals("enable_sig12")) {
                continue;
            }

            int thisStep = stepIndex++;
            long delayMs = 300L * (thisStep + 1);

            mainH.postDelayed(() -> {
                line("--- clearing: \"" + flag + "\" ---");
                sendR22Flag(flag, '0');
            }, delayMs);
        }

        long afterMs = 300L * (stepIndex + 2);

        mainH.postDelayed(() ->
                logRaw("STAGED_R22_DISABLE_COMPLETE"), afterMs);
    }

    /*
     * ------------------------------------------------------------------
     * DEVICE-CONFIG EXCHANGE DURING ACTIVE HISTORICAL PULL - found in a
     * real export from the actual NOOP app: its own successful
     * SET_DEVICE_CONFIG_VALUE(119)/GET_DEVICE_CONFIG_VALUE(121)
     * exchange for enable_raw_data_w_ecg happened ~90s into the
     * connection, DURING an active historical-data offload (chunks
     * being acked back-to-back at that exact moment) - not sent in
     * isolation right after connecting, which is how every one of our
     * own attempts has done it. The request bytes are byte-for-byte
     * identical to ours, so this timing/context difference is the
     * one thing left to test directly: maybe this command only gets
     * answered while the strap's backfill state machine is actively
     * streaming, not when it's idle.
     * ------------------------------------------------------------------
     */
    /*
     * ------------------------------------------------------------------
     * R24/R25/R26/PIP-R26 CONFIG-KEY PROBE - active probe for the
     * three real, confirmed firmware flag names that have never been
     * decoded by anyone: enable_write_r24_packets,
     * enable_write_r25_packets, disable_pip_r26_packets. Uses the
     * exact same SET(119)/GET(121) mechanism proven working on
     * enable_raw_data_w_ecg earlier in this investigation.
     *
     * The two "enable_*" flags are SET to 1 then read back - if
     * either is a real, recognized key, the strap should echo the
     * value rather than staying silent (matching the confirmed
     * behavior of every other real flag name tried this whole
     * project). "disable_pip_r26_packets" is deliberately NOT written
     * here - it's a disable flag, so writing it risks turning R26 off
     * if it's already streaming by default. It's read-only probed
     * first, to see its current state, before ever considering a
     * write.
     * ------------------------------------------------------------------
     */
    /*
     * ------------------------------------------------------------------
     * R24/R25/R26 PROBE VIA THE CONFIRMED-WORKING MECHANISM - the
     * earlier probe used setDeviceConfigValue (opcode 119/121), which
     * gave silence for all three names. That's genuinely informative
     * but not conclusive: 119/121 has never itself been confirmed to
     * echo ANY real flag on this firmware. sendR22Flag (opcode 0x78/
     * 120, the actual SET_CONFIG mechanism) is the one with a real
     * track record - it's what enable_raw_data_w_ecg and every other
     * confirmed-real flag on this project actually echoes through.
     * Trying these three names through the mechanism proven to work,
     * not just the one that seemed most obviously named for it.
     * ------------------------------------------------------------------
     */
    /*
     * ------------------------------------------------------------------
     * STRAP KEY LIST - asks the strap to enumerate its OWN key names.
     * Read-only: no value is ever written from this path.
     *
     * Spec from ryanbr/noop FeatureFlagProbe.kt (#761/#872), itself
     * built from a decompiled official client's response types plus a
     * hands-on WHOOP 4.0 dump, and run on a WHOOP MG (WS50_r03), which
     * announced 16 feature flags and served indices 1-10 then 13-18.
     * That walk is almost certainly where enable_write_r24/r25_packets
     * were first seen.
     *
     *   117 / 115 request body [0x01] -> record [rev][count u16 LE]
     *   118 / 116 request body [0x01], repeated (the strap keeps its own
     *             cursor) -> record [rev][index][validKey][ASCII key\0]
     *   index 0xFF = the strap's own end marker
     *
     * Record = frame bytes 13..len-4 (byte 12 is the result code), same
     * offsets every other COMMAND_RESPONSE decoder here uses.
     *
     * Our old walks never reached the strap: every 115-118 frame sent
     * before the pad4 fix was unpadded and silently dropped. This is the
     * first walk this unit will actually receive.
     * ------------------------------------------------------------------
     */
    private boolean keyWalkActive = false;
    private int keyWalkStartCmd = 117;
    private int keyWalkNextCmd = 118;
    private String keyWalkLabel = "FEATURE-FLAG";
    private int keyWalkSteps = 0;
    private int keyWalkAnnounced = -1;
    private int keyWalkLastIndex = -1;
    private int keyWalkEmptyRun = 0;
    private final java.util.List<String> keyWalkKeys =
            new java.util.ArrayList<>();
    private Runnable keyWalkTimeout;
    private static final int KEY_WALK_MAX_STEPS = 128;
    private static final int KEY_WALK_OVERSHOOT = 4;
    private static final int KEY_WALK_MAX_EMPTY = 8;

    private void runStrapKeyList(boolean featureFlags) {

        if (gatt == null || cmdWrite == null) {
            line("NOT CONNECTED - cannot run this probe");
            return;
        }
        if (keyWalkActive) {
            line("A key walk is already running - wait for it to finish");
            return;
        }

        keyWalkStartCmd = featureFlags ? 117 : 115;
        keyWalkNextCmd = featureFlags ? 118 : 116;
        keyWalkLabel = featureFlags ? "FEATURE-FLAG" : "DEVICE-CONFIG";
        keyWalkSteps = 0;
        keyWalkAnnounced = -1;
        keyWalkLastIndex = -1;
        keyWalkEmptyRun = 0;
        keyWalkKeys.clear();
        keyWalkActive = true;

        line("");
        line("*** STRAP " + keyWalkLabel + " KEY LIST (" +
                keyWalkStartCmd + "/" + keyWalkNextCmd +
                ", read-only) - asking the strap to name its own keys ***");
        logRaw("KEY_LIST_BEGIN namespace=" + keyWalkLabel);

        sendPuffinPayload(keyWalkStartCmd, new byte[]{0x01},
                "KEY_LIST_START(" + keyWalkStartCmd + ")");
        armKeyWalkTimeout(keyWalkStartCmd);
    }

    private void armKeyWalkTimeout(int awaitingCmd) {
        if (keyWalkTimeout != null) mainH.removeCallbacks(keyWalkTimeout);
        keyWalkTimeout = () -> finishKeyWalk(
                "no reply to opcode " + awaitingCmd + " within 8s");
        mainH.postDelayed(keyWalkTimeout, 8000);
    }

    private boolean keyWalkFrameCrcOk(byte[] v) {
        if (v.length < 16) return false;
        int h = Protocol.crc16Modbus(v, 0, 6);
        if ((v[6] & 0xff) != (h & 0xff) ||
                (v[7] & 0xff) != ((h >>> 8) & 0xff)) return false;
        java.util.zip.CRC32 c = new java.util.zip.CRC32();
        c.update(v, 8, v.length - 12);
        long crc = c.getValue();
        int p = v.length - 4;
        long got = (v[p] & 0xffL) | ((v[p + 1] & 0xffL) << 8) |
                ((v[p + 2] & 0xffL) << 16) | ((v[p + 3] & 0xffL) << 24);
        return crc == got;
    }

    private void handleKeyWalkReply(int cmd, byte[] v) {

        logRaw("KEY_LIST_REPLY cmd=" + cmd + " raw=" + Protocol.hex(v));

        if (!keyWalkActive ||
                (cmd != keyWalkStartCmd && cmd != keyWalkNextCmd)) {
            return;
        }
        if (!keyWalkFrameCrcOk(v)) {
            line("KEY LIST: reply for cmd " + cmd +
                    " failed CRC - rejected, not decoded");
            finishKeyWalk("CRC failure on a reply (our rejection)");
            return;
        }

        int result = v[12] & 0xff;
        int recLen = v.length - 4 - 13;
        if (recLen < 2) {
            finishKeyWalk("reply record too short to decode");
            return;
        }

        if (cmd == keyWalkStartCmd) {
            int rev = v[13] & 0xff;
            int count = recLen >= 3 ?
                    ((v[14] & 0xff) | ((v[15] & 0xff) << 8)) : -1;
            line("KEY LIST START -> revision=" + rev + " announced=" +
                    count + " result=" + result);
            logRaw("KEY_LIST_START_REPLY namespace=" + keyWalkLabel +
                    " revision=" + rev + " announced=" + count +
                    " result=" + result);
            if (result == 3) {
                finishKeyWalk("strap answered UNSUPPORTED(3) to " +
                        keyWalkStartCmd);
                return;
            }
            keyWalkAnnounced = count;
            sendPuffinPayload(keyWalkNextCmd, new byte[]{0x01},
                    "KEY_LIST_NEXT(" + keyWalkNextCmd + ")");
            armKeyWalkTimeout(keyWalkNextCmd);
            return;
        }

        // cmd == keyWalkNextCmd
        keyWalkSteps++;
        int index = v[14] & 0xff;
        boolean validKey = recLen >= 3 && (v[15] & 0xff) != 0;
        String key = null;
        if (recLen >= 4) {
            StringBuilder kb = new StringBuilder();
            for (int i = 16; i < v.length - 4; i++) {
                int b = v[i] & 0xff;
                if (b == 0) break;
                if (b < 32 || b > 126) { kb.setLength(0); break; }
                kb.append((char) b);
                if (kb.length() > 32) { kb.setLength(0); break; }
            }
            if (kb.length() > 0) key = kb.toString();
        }

        line("  [" + keyWalkSteps + "] index=" + index +
                " validKey=" + validKey +
                (key != null ? " key=\"" + key + "\"" : "") +
                " result=" + result);

        if (result == 3) {
            finishKeyWalk("strap answered UNSUPPORTED(3) to " +
                    keyWalkNextCmd);
            return;
        }
        if (index == 0xFF) {
            finishKeyWalk("strap's own end marker (index 0xFF)");
            return;
        }
        if (!validKey) {
            keyWalkEmptyRun++;
            if (index == keyWalkLastIndex) {
                finishKeyWalk("validKey=0 repeated at index " + index +
                        " - cursor parked");
                return;
            }
            if (keyWalkEmptyRun >= KEY_WALK_MAX_EMPTY) {
                finishKeyWalk(KEY_WALK_MAX_EMPTY +
                        " consecutive empty slots (client-side cap)");
                return;
            }
        } else {
            keyWalkEmptyRun = 0;
            if (key != null && !keyWalkKeys.contains(key)) {
                keyWalkKeys.add(key);
            }
        }
        keyWalkLastIndex = index;

        if (keyWalkSteps >= KEY_WALK_MAX_STEPS) {
            finishKeyWalk("safety cap of " + KEY_WALK_MAX_STEPS +
                    " replies (client-side)");
            return;
        }
        if (keyWalkAnnounced > 0 && keyWalkAnnounced <= KEY_WALK_MAX_STEPS
                && keyWalkSteps >= keyWalkAnnounced + KEY_WALK_OVERSHOOT) {
            finishKeyWalk("announced " + keyWalkAnnounced + " + " +
                    KEY_WALK_OVERSHOOT + " overshoot reached " +
                    "(client-side - strap sent no end marker)");
            return;
        }

        mainH.postDelayed(() -> {
            if (!keyWalkActive) return;
            sendPuffinPayload(keyWalkNextCmd, new byte[]{0x01},
                    "KEY_LIST_NEXT(" + keyWalkNextCmd + ")");
            armKeyWalkTimeout(keyWalkNextCmd);
        }, 150);
    }

    private void finishKeyWalk(String reason) {

        if (!keyWalkActive) return;
        keyWalkActive = false;
        if (keyWalkTimeout != null) mainH.removeCallbacks(keyWalkTimeout);

        line("");
        line("*** " + keyWalkLabel + " KEY LIST FINISHED - " +
                keyWalkKeys.size() + " name(s), announced " +
                keyWalkAnnounced + " - stopped: " + reason + " ***");

        StringBuilder all = new StringBuilder();
        for (int i = 0; i < keyWalkKeys.size(); i++) {
            String k = keyWalkKeys.get(i);
            String lk = k.toLowerCase(java.util.Locale.US);
            boolean flag = lk.contains("r24") || lk.contains("r25") ||
                    lk.contains("r26") || lk.contains("pip") ||
                    lk.contains("ecg") || lk.contains("labrador") ||
                    lk.contains("write");
            line(String.format(java.util.Locale.US, "  %2d. %s%s",
                    i + 1, k, flag ? "   <-- OF INTEREST" : ""));
            if (all.length() > 0) all.append(",");
            all.append(k);
        }

        logRaw("KEY_LIST_SUMMARY namespace=" + keyWalkLabel +
                " announced=" + keyWalkAnnounced +
                " steps=" + keyWalkSteps +
                " named=" + keyWalkKeys.size() +
                " stop=\"" + reason + "\" keys=" + all);
    }

    /*
     * The strap's complete device-config key list on 50.40.1.0, as it
     * reported it itself via the 115/116 walk (26 Sep): 7 keys, ended
     * on its own 0xFF marker. READ-ONLY: GET_DEVICE_CONFIG_VALUE (121)
     * for each, nothing written. Device-config values persist on the
     * strap, and several of these (cont_collection_mode,
     * max_collection_backlog) could plausibly change how it collects
     * or stores data - so current values are documented first, before
     * any write is ever considered.
     */
    private static final String[] DEVICE_CONFIG_KEYS_50_40_1_0 = {
            "sigproc_wear_detect",
            "enable_rfid",
            "max_collection_backlog",
            "cont_collection_mode",
            "whoop_live_hr_in_adv_ind_pkt",
            "whoop_live_2_hrm_devices",
            "enable_raw_data_w_ecg",
    };

    /*
     * ------------------------------------------------------------------
     * PASSIVE ADVERTISEMENT SCAN - read-only, never connects, never
     * writes. Logs every advertisement from this strap for 20s, decoded
     * into its AD structures (manufacturer data, service data, UUIDs,
     * name). Distinct payloads are logged once each with a timestamp,
     * so a field that changes like a live heart rate would show up as a
     * sequence of new payloads.
     *
     * Motivation: the strap's own device-config list includes
     * whoop_live_hr_in_adv_ind_pkt (stored '0' = unset; the firmware's
     * default for unset is not documented for this key). Whether heart
     * rate is already in the advertisement can be answered by looking,
     * without writing the key. This app had never logged the raw
     * advertisement before.
     *
     * A connected strap may stop advertising - run this BEFORE
     * SCAN/CONNECT for a clean read.
     * ------------------------------------------------------------------
     */
    static final String KNOWN_STRAP_ADDR = "F2:CF:4E:DD:32:47";
    static final String RESEARCH_STRAP_SERIAL = "5AM0360496";
    private final java.util.Set<String> ignoredStrapsThisScan =
            new java.util.HashSet<>();

    /*
     * 0.70.0 (addendum 265): the strap this copy of the app talks to is read at run time (StrapLock). Copy A: the two constants above unless the
     * owner chose another strap. Copy B (CopyB.B): only the strap the owner picked; none until then, and copy A's strap is never offered.
     * Empty = no strap chosen. Copy B masks the identifiers in the strap-lock log lines (idLog); the older lines still print the address.
     */
    private String strapAddr() { return StrapLock.addr(this, KNOWN_STRAP_ADDR); }
    private String strapSerial() { return StrapLock.serial(this, RESEARCH_STRAP_SERIAL); }
    private boolean addrIsStrap(String addr) { String a = strapAddr(); return a.length() > 0 && addr != null && a.equalsIgnoreCase(addr); }
    private boolean nameIsStrap(String name) { String x = strapSerial(); return x.length() > 0 && name != null && name.contains(x); }
    private static String idLog(String id) { return CopyB.B ? StrapLock.mask(id) : id; }
    private boolean noStrapChosen() { return strapAddr().length() == 0 && strapSerial().length() == 0; }

    /** True only for the dedicated research MG (address or serial in name). */
    private boolean isResearchStrap(ScanResult r) {
        BluetoothDevice d = r.getDevice();
        if (addrIsStrap(d.getAddress())) return true;
        String name = null;
        try { name = d.getName(); } catch (SecurityException ignored) { }
        if (name == null && r.getScanRecord() != null) {
            name = r.getScanRecord().getDeviceName();
        }
        return nameIsStrap(name);
    }

    /*
     * 0.5.6 EASY-CONNECT (the route NOOP uses, WhoopBleClient "Easy-connect: attaching directly ... no scan
     * needed"). Connecting to a strap the phone is already bonded with needs no scan, and on Android 11 and
     * lower only a scan needs Location, so with this the strap connects with Location off and the day logger
     * can reconnect while the screen is off. A scan is still used for a first-time pairing.
     */
    private boolean easyConnectPending = false;      // a direct/passive connect is in flight and not yet connected
    private boolean passiveConnectPending = false;   // connectGatt(autoConnect=true): the OS connects when the strap is in range
    private int easyConnectFails = 0;                 // easy-connects that ended before GATT_CONNECTED; 2 in a row -> the button scans
    private int dayLogReconnectAttempts = 0;

    /*
     * 0.5.7 BLUETOOTH OFF (NOOP's "Turn on Bluetooth" step, ConnectionHelp.kt, plus its radio-off/radio-on handling,
     * WhoopBleClient.onBluetoothRadioOff/On). Nothing can reach the strap with the radio off, so SCAN / CONNECT and
     * Take an ECG now ask Android to turn Bluetooth on (one Allow tap) and connect as soon as it is on. Switching
     * Bluetooth off closes the link properly, and switching it back on reconnects by itself.
     */
    private static final int REQ_ENABLE_BT = 43;
    private volatile long lastRssiOkMs = 0L;

    /*
     * 0.7.3 LINK WATCHDOG. On the night of 20-21 Oct 2026 the phone's Bluetooth stack failed at about 23:10 and the strap link went dead without any
     * callback: the logger kept sending commands for 6.5 hours and got no reply (14 pulls), while the periodic service listing printed "6 services"
     * from a cached copy. A working link delivers something at least every 10 minutes (the strap's own timer message about every 600 s, plus the
     * battery read). 15 minutes of nothing means the link is dead: close it and reconnect. If the stack itself is unusable, the connect fails
     * (EASY_CONNECT_NO_GATT) and BtRecovery switches Bluetooth on after 30 s.
     */
    private static final long STRAP_SILENT_MS = 15L * 60000L;
    /** 0.19.0: once live frames (one a second) have been flowing on this link, two minutes of silence mean the link is dead. On 26 Oct the strap dropped the link at 23:26:08, the phone got no callback and the 15 minute limit let 15 minutes pass. */
    private static final long STRAP_SILENT_LIVE_MS = 150000L;
    private volatile int liveRxCount = 0;
    private long silentLimitMs() { return liveRxCount >= 30 ? STRAP_SILENT_LIVE_MS : STRAP_SILENT_MS; }
    private volatile long lastStrapRxMs = 0L;
    private int linkWatchdogRecoveries = 0;

    private void teardownDeadLink(String why) {
        pendingDevice = null;
        logRaw("LINK_WATCHDOG_TEARDOWN why=" + why);
        liveRxCount = 0;
        if (pullAckActive) {                 // 0.19.0: the old pull must not go on sending blind acks on the new link (it did for 3 minutes on 26 Oct)
            pullAckActive = false;
            pullGeneration++;
            logRaw("LINK_WATCHDOG aborted the running pull");
        }
        try { DayLog.setLastPullMs(this, 0L); } catch (Throwable ignored) { }       // so the first logger tick after the reconnect pulls what the strap kept
        easyConnectPending = false;
        passiveConnectPending = false;
        rssiMonitoringActive = false;
        alreadyHandledThisConnection = false;
        try { if (gatt != null) gatt.close(); } catch (Exception ignored) { }
        if (timeoutRunnable != null) {
            mainH.removeCallbacks(timeoutRunnable);
            timeoutRunnable = null;
        }
        gatt = null;
        ecgSteps.end("link lost");      // 0.151.1 STARTRACE
        cmdWrite = null;
        opQueue.clear();
        opInFlight = false;
        labradorActive = false;
        recordingComplete = false;
        experimentActive = false;
        ecgEverRunThisConnection = false;
    }

    /*
     * 0.5.9 BLE-ONLY MODE. With Android's "Bluetooth scanning" on, switching Bluetooth off leaves the BLE stack running
     * (Android reports the radio as OFF to apps but keeps GATT available), which is why NOOP with "Keep connected in the
     * background" keeps streaming with Bluetooth off. So: do not drop the link when the switch goes off, try the
     * saved-address connect before asking to turn Bluetooth on, and only ask if connectGatt finds no stack at all.
     */
    private boolean bleOnlyAvailable() {
        try {
            return android.provider.Settings.Global.getInt(getContentResolver(), "ble_scan_always_enabled", 0) == 1;
        } catch (Throwable t) {
            return false;
        }
    }
    private boolean connectAfterBtOn = false;     // a tap asked for Bluetooth: connect when it comes on
    private boolean reconnectAfterBtOn = false;   // we were connected when the radio went off
    private boolean btPromptedForLogger = false;  // the logger asks at most once per app start

    private void requestBluetoothOn(String why) {
        connectAfterBtOn = true;
        logRaw("BT_OFF_REQUEST_ENABLE why=" + why);
        line("BLUETOOTH IS OFF - asking Android to turn it on (tap Allow). The strap connects as soon as it is on.");
        updateStatus("○ BLUETOOTH OFF");
        try {
            startActivityForResult(new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE), REQ_ENABLE_BT);
        } catch (SecurityException se) {
            logRaw("BT_REQUEST_ENABLE_SECURITY_EXCEPTION msg=" + se.getMessage());
            connectAfterBtOn = false;
            requestPerms();
        } catch (Throwable t) {
            logRaw("BT_REQUEST_ENABLE_FAILED " + t);
            connectAfterBtOn = false;
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQ_ENABLE_BT) return;
        boolean ok = resultCode == RESULT_OK;
        logRaw("BT_REQUEST_ENABLE_RESULT " + (ok ? "allowed" : "declined"));
        if (!ok) {
            connectAfterBtOn = false;
            line("Bluetooth left off - not connecting");
            updateStatus("○ BLUETOOTH OFF");
        }
    }

    /** Bluetooth was switched off: Android may never report the disconnect, which would leave a dead link that looks
     *  connected (NOOP #314), so it is cleared here the same way the GATT disconnect clears it. */
    private void teardownLinkForRadioOff() {
        pendingDevice = null;
        if (gatt == null) return;
        reconnectAfterBtOn = cmdWrite != null || passiveConnectPending || easyConnectPending;
        logRaw("BT_RADIO_OFF_TEARDOWN reconnectWhenOn=" + reconnectAfterBtOn);
        line("Bluetooth turned off - link closed");
        easyConnectPending = false;
        passiveConnectPending = false;
        rssiMonitoringActive = false;
        alreadyHandledThisConnection = false;
        try { gatt.close(); } catch (Exception ignored) { }
        if (timeoutRunnable != null) {
            mainH.removeCallbacks(timeoutRunnable);
            timeoutRunnable = null;
        }
        gatt = null;
        ecgSteps.end("link lost");      // 0.151.1 STARTRACE
        cmdWrite = null;
        opQueue.clear();
        opInFlight = false;
        labradorActive = false;
        recordingComplete = false;
        experimentActive = false;
        ecgEverRunThisConnection = false;
    }

    private final BroadcastReceiver btStateReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context ctx, Intent i) {
            if (!BluetoothAdapter.ACTION_STATE_CHANGED.equals(i.getAction())) return;
            int st = i.getIntExtra(BluetoothAdapter.EXTRA_STATE, -1);
            if (st == BluetoothAdapter.STATE_TURNING_OFF || st == BluetoothAdapter.STATE_OFF) {
                if (st == BluetoothAdapter.STATE_TURNING_OFF) {
                    logRaw("BT_STATE TURNING_OFF bleOnly=" + bleOnlyAvailable());
                } else {
                    boolean linkUp = gatt != null && cmdWrite != null;
                    logRaw("BT_STATE OFF bleOnly=" + bleOnlyAvailable() + " linkUp=" + linkUp);
                    if (!linkUp) {
                        stopScanning();
                        teardownLinkForRadioOff();
                        updateStatus("○ BLUETOOTH OFF");
                    } else {
                        // 0.5.9: do not drop a working link on the switch alone. Ask the strap for an RSSI reading;
                        // an answer proves the BLE stack is still serving this link (BLE-only mode). No answer in
                        // 3 s means the link is orphaned (NOOP #314) and is torn down as before.
                        final long probeAt = System.currentTimeMillis();
                        try { gatt.readRemoteRssi(); } catch (Throwable ignored) { }
                        mainH.postDelayed(() -> {
                            if (adapter != null && adapter.isEnabled()) return;
                            boolean alive = gatt != null && cmdWrite != null && lastRssiOkMs >= probeAt;
                            logRaw("BT_OFF_LINK_CHECK alive=" + alive + " bleOnly=" + bleOnlyAvailable());
                            if (alive) {
                                line("Bluetooth switch is off but the strap link is still up (BLE-only mode) - keeping it");
                            } else {
                                stopScanning();
                                teardownLinkForRadioOff();
                                updateStatus("○ BLUETOOTH OFF");
                            }
                        }, 3000);
                    }
                }
            } else if (st == BluetoothAdapter.STATE_ON) {
                boolean logger = DayLog.enabled(MainActivity.this);
                logRaw("BT_STATE ON connectAfterTap=" + connectAfterBtOn + " wasConnected=" + reconnectAfterBtOn + " logger=" + logger);
                updateStatus("○ DISCONNECTED");
                if (connectAfterBtOn) {
                    connectAfterBtOn = false;
                    reconnectAfterBtOn = false;
                    mainH.postDelayed(() -> scan(), 1500);   // the tap that asked: connect directly
                } else if (reconnectAfterBtOn || logger) {
                    reconnectAfterBtOn = false;
                    dayLogReconnectAttempts = 0;
                    dayLogBackoffMs = 60000L;
                    // NOOP reconnects with autoConnect=true here: the OS completes it as soon as the strap answers
                    mainH.postDelayed(() -> { if (gatt == null) connectBondedResearchStrap("bt_on", true); }, 1500);
                }
            }
        }
    };

    /** True only for the dedicated research MG, from a BluetoothDevice the OS already knows. */
    private boolean isResearchDevice(BluetoothDevice d) {
        if (d == null) return false;
        if (addrIsStrap(d.getAddress())) return true;
        String name = null;
        try { name = d.getName(); } catch (SecurityException ignored) { }
        return nameIsStrap(name);
    }

    /**
     * Connects to the research MG without scanning: first a link the OS already holds, then the bonded
     * device. passive = connectGatt(autoConnect=true), which waits (no timeout) until the strap is reachable.
     * Returns false if the research MG is not bonded to this phone (a scan is then needed once).
     */
    private boolean connectBondedResearchStrap(String why, boolean passive) {
        if (BuildConfig.COPY_H) return false;      // 0.145.0 COPYH: copy H never connects to a strap
        if (gatt != null || pendingDevice != null) return true;
        if (adapter == null) return false;
        if (noStrapChosen()) { logRaw("EASY_CONNECT_NO_STRAP_CHOSEN why=" + why); return false; }      // 0.70.0: copy B before the owner picks a strap
        if (!adapter.isEnabled()) logRaw("EASY_CONNECT_SWITCH_OFF why=" + why + " bleOnly=" + bleOnlyAvailable() + " (trying the BLE-only stack)");
        if (Build.VERSION.SDK_INT >= 31 &&
                checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)
                        != PackageManager.PERMISSION_GRANTED) {
            requestPerms();
            return false;
        }
        BluetoothDevice d = null;
        String route = null;
        try {
            BluetoothManager bm = (BluetoothManager) getSystemService(Context.BLUETOOTH_SERVICE);
            if (bm != null) {
                for (BluetoothDevice c : bm.getConnectedDevices(BluetoothProfile.GATT)) {
                    if (isResearchDevice(c)) { d = c; route = "os_connected"; break; }
                }
            }
        } catch (Throwable ignored) { }
        if (d == null) {
            try {
                java.util.Set<BluetoothDevice> bonded = adapter.getBondedDevices();
                if (bonded != null) {
                    for (BluetoothDevice b : bonded) {
                        if (isResearchDevice(b)) { d = b; route = "bonded"; break; }
                    }
                }
            } catch (Throwable ignored) { }
        }
        if (d == null) {
            // 0.5.8: NOOP's own route (WhoopBleClient.reconnectToAddress): the strap's saved address, no bond and no scan.
            // NOOP notes the 5.0/MG never bonds with Android, so a bonded-only route (0.5.6) had nothing to use.
            try {
                d = adapter.getRemoteDevice(strapAddr());
                route = "saved_address";
            } catch (Throwable t) {
                logRaw("EASY_CONNECT_UNAVAILABLE why=" + why + " getRemoteDevice failed: " + t);
                return false;
            }
        }
        stopScanning();
        String nm = null;
        try { nm = d.getName(); } catch (SecurityException ignored) { }
        line("EASY-CONNECT: attaching directly to " + nm + " " + d.getAddress() + " (no scan, Location not needed)" +
                (passive ? " - waiting until the strap is in range" : ""));
        logRaw("EASY_CONNECT route=" + route + " addr=" + d.getAddress() + " mode=" + (passive ? "passive" : "direct") + " why=" + why);
        updateStatus(passive ? "● CONNECTING - waiting for the strap " + nm : "● CONNECTING " + nm);
        easyConnectPending = true;
        passiveConnectPending = passive;
        try {
            if (BuildConfig.COPY_H) return false;      // 0.145.0 COPYH
            gatt = d.connectGatt(MainActivity.this, passive, cb, BluetoothDevice.TRANSPORT_LE);
        } catch (SecurityException se) {
            logRaw("EASY_CONNECT_THREW_SECURITY_EXCEPTION msg=" + se.getMessage());
            gatt = null;
        }
        if (gatt == null) {
            logRaw("EASY_CONNECT_NO_GATT why=" + why + " switchOn=" + adapter.isEnabled() + " (no Bluetooth stack available)");
            easyConnectPending = false;
            passiveConnectPending = false;
            BtRecovery.bad(MainActivity.this, "strap", new BtRecovery.Sink() { @Override public void log(String m) { logRaw(m); } });   // 0.7.3: switches Bluetooth on after 30 s
            return false;
        }
        return true;
    }

    private ScanCallback advertScanCallback;
    private final java.util.Set<String> advertPayloadsSeen =
            new java.util.HashSet<>();
    private int advertTotal = 0;

    private boolean isOurStrap(ScanResult r) {
        BluetoothDevice d = r.getDevice();
        String addr = d.getAddress();
        if (addrIsStrap(addr)) return true;
        if (gatt != null && gatt.getDevice() != null &&
                addr.equalsIgnoreCase(gatt.getDevice().getAddress()))
            return true;
        String name = null;
        try { name = d.getName(); } catch (SecurityException ignored) { }
        if (name == null && r.getScanRecord() != null)
            name = r.getScanRecord().getDeviceName();
        return name != null && name.toUpperCase(java.util.Locale.US)
                .contains("WHOOP");
    }

    private String decodeAdStructures(byte[] raw) {
        StringBuilder out = new StringBuilder();
        int i = 0;
        while (i < raw.length) {
            int len = raw[i] & 0xff;
            if (len == 0 || i + len >= raw.length + 1) break;
            if (i + 1 + len > raw.length) break;
            int type = raw[i + 1] & 0xff;
            byte[] data = java.util.Arrays.copyOfRange(raw, i + 2, i + 1 + len);
            String what;
            switch (type) {
                case 0x01: what = "FLAGS"; break;
                case 0x02: case 0x03: what = "UUID16_LIST"; break;
                case 0x06: case 0x07: what = "UUID128_LIST"; break;
                case 0x08: case 0x09: what = "NAME"; break;
                case 0x0A: what = "TX_POWER"; break;
                case 0x16: what = "SERVICE_DATA_16"; break;
                case 0x21: what = "SERVICE_DATA_128"; break;
                case 0xFF: what = "MANUFACTURER"; break;
                default: what = String.format("TYPE_0x%02X", type);
            }
            out.append(" [").append(what).append(" ");
            if (type == 0x08 || type == 0x09) {
                out.append('"').append(new String(data,
                        java.nio.charset.StandardCharsets.US_ASCII))
                        .append('"');
            } else if (type == 0xFF && data.length >= 2) {
                int company = (data[0] & 0xff) | ((data[1] & 0xff) << 8);
                out.append(String.format("company=0x%04X data=", company))
                        .append(Protocol.hex(java.util.Arrays.copyOfRange(
                                data, 2, data.length)));
            } else if (type == 0x16 && data.length >= 2) {
                int uuid = (data[0] & 0xff) | ((data[1] & 0xff) << 8);
                out.append(String.format("uuid=0x%04X data=", uuid))
                        .append(Protocol.hex(java.util.Arrays.copyOfRange(
                                data, 2, data.length)));
            } else {
                out.append(Protocol.hex(data));
            }
            out.append("]");
            i += 1 + len;
        }
        return out.toString();
    }

    private void logAdvertisement(ScanResult r, String source) {
        ScanRecord rec = r.getScanRecord();
        if (rec == null || rec.getBytes() == null) return;
        byte[] raw = rec.getBytes();
        int end = raw.length;
        while (end > 0 && raw[end - 1] == 0) end--;
        byte[] trimmed = java.util.Arrays.copyOf(raw, end);
        String hex = Protocol.hex(trimmed);
        advertTotal++;
        if (!advertPayloadsSeen.add(hex)) return;
        String decoded = decodeAdStructures(trimmed);
        line("ADVERT #" + advertPayloadsSeen.size() + " (new payload, " +
                advertTotal + " adverts so far) rssi=" + r.getRssi() +
                decoded);
        logRaw("ADVERT source=" + source +
                " distinct=" + advertPayloadsSeen.size() +
                " total=" + advertTotal +
                " rssi=" + r.getRssi() +
                " decoded=" + decoded +
                " raw=" + hex);
    }

    private void runPassiveAdvertScan() {
        if (BuildConfig.COPY_H) return;      // 0.145.0 COPYH

        if (adapter == null) {
            line("Bluetooth adapter unavailable");
            return;
        }
        if (Build.VERSION.SDK_INT >= 31 &&
                checkSelfPermission(Manifest.permission.BLUETOOTH_SCAN)
                        != PackageManager.PERMISSION_GRANTED) {
            requestPerms();
            return;
        }
        final BluetoothLeScanner ls = adapter.getBluetoothLeScanner();
        if (ls == null) {
            line("BLE scanner unavailable - is Bluetooth on?");
            return;
        }
        if (advertScanCallback != null) {
            line("Advert scan already running");
            return;
        }

        advertPayloadsSeen.clear();
        advertTotal = 0;

        line("");
        line("*** PASSIVE ADVERT SCAN - 20s, read-only, no connect ***");
        if (gatt != null) {
            line("NOTE: currently connected - a connected strap may not " +
                    "advertise. If nothing appears, disconnect and rerun.");
        }
        logRaw("ADVERT_SCAN_BEGIN connected=" + (gatt != null));

        advertScanCallback = new ScanCallback() {
            @Override
            public void onScanResult(int type, ScanResult r) {
                if (isResearchStrap(r)) {
                    mainH.post(() -> logAdvertisement(r, "PASSIVE_SCAN"));
                }
            }
        };

        ScanSettings ss = new ScanSettings.Builder()
                .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
                .build();
        if (BuildConfig.COPY_H) return;      // 0.145.0 COPYH
        ls.startScan(new ArrayList<>(), ss, advertScanCallback);

        mainH.postDelayed(() -> {
            try { ls.stopScan(advertScanCallback); } catch (Exception ignored) { }
            advertScanCallback = null;
            line("*** ADVERT SCAN FINISHED - " + advertTotal +
                    " adverts from this strap, " + advertPayloadsSeen.size() +
                    " distinct payload(s). Several distinct payloads = " +
                    "something in the advertisement is changing. ***");
            logRaw("ADVERT_SCAN_SUMMARY total=" + advertTotal +
                    " distinct=" + advertPayloadsSeen.size());
        }, 20000);
    }

    /*
     * ------------------------------------------------------------------
     * SLEEP (27 Sep). Every R18 record received during a pull (1/s: heart
     * rate @22, accelerometer floats @45/49/53, unix @15) is kept in memory;
     * when the pull finishes, SleepAnalyzer runs on the latest night
     * (20:00-12:00 local) in the background, and the result is saved so the
     * SLEEP screen shows it after a restart. Rules and validation: see
     * SleepAnalyzer. Records dated outside 2023-2031 (e.g. the old 2067
     * clock bug) are ignored.
     * ------------------------------------------------------------------
     */
    private long[] sleepUnix = new long[4096];
    private int[] sleepHr = new int[4096];
    private float[] sleepMag = new float[4096];
    private int sleepN = 0;
    private FrameLayout sleepScreenContainer;
    private TextView sleepResultText;

    private void captureSleepSample(byte[] value, int hr, float ax, float ay, float az) {
        if (value.length < 19) return;
        long unix = u32leAt(value, 15);
        if (unix < 1672531200L || unix > 1924992000L) return;
        synchronized (this) {
            if (sleepN == sleepUnix.length) {
                int cap = sleepUnix.length * 2;
                sleepUnix = java.util.Arrays.copyOf(sleepUnix, cap);
                sleepHr = java.util.Arrays.copyOf(sleepHr, cap);
                sleepMag = java.util.Arrays.copyOf(sleepMag, cap);
            }
            sleepUnix[sleepN] = unix;
            sleepHr[sleepN] = hr;
            sleepMag[sleepN] = (float) Math.sqrt(ax * ax + ay * ay + az * az);
            sleepN++;
        }
    }

    private void runSleepAnalysisAfterPull() {
        final long[] u; final int[] h; final float[] m; final int n;
        synchronized (this) {
            n = sleepN;
            if (n < 600) {
                logRaw("SLEEP_ANALYSIS skipped r18Seconds=" + n);
                return;
            }
            u = java.util.Arrays.copyOf(sleepUnix, n);
            h = java.util.Arrays.copyOf(sleepHr, n);
            m = java.util.Arrays.copyOf(sleepMag, n);
        }
        new Thread(() -> {
            SleepAnalyzer.Result r = SleepAnalyzer.analyzeLatestNight(
                    u, h, m, n, java.util.TimeZone.getDefault());
            logRaw(r.toLog());
            final String html = r.toHtml();
            if (r.ok) {
                getSharedPreferences("labrador_ecg_control", MODE_PRIVATE).edit()
                        .putString("sleep_last_html", html).apply();
            }
            runOnUiThread(() -> {
                line(r.ok ? "*** SLEEP: " + r.clock(r.onsetMin) + " -> " +
                        r.clock(r.wakeMin) + ", asleep ~" + (r.asleepMin / 60) + "h" +
                        String.format(Locale.UK, "%02d", r.asleepMin % 60) +
                        " - open the SLEEP screen for detail ***"
                        : "(sleep: " + r.reason + ")");
                if (sleepResultText != null && r.ok) {
                    sleepResultText.setText(android.text.Html.fromHtml(
                            html, android.text.Html.FROM_HTML_MODE_LEGACY));
                }
            });
        }, "sleep-analysis").start();
    }

    /*
     * ------------------------------------------------------------------
     * ECG HISTORY (28 Sep). One entry per ECG-screen session, keyed by its
     * start time: saved at STOP with the strap's own verdict (category, code,
     * live/average HR, RMSSD, reason flags) so nothing is lost if the phone
     * disconnects, then updated in place when the stored 500 Hz analysis
     * finishes. Kept on the phone (SharedPreferences, JSON), newest 200.
     * ------------------------------------------------------------------
     */
    private static final String ECG_HISTORY_KEY = "ecg_history_json";
    private FrameLayout ecgHistoryContainer;
    private TextView ecgHistoryText;

    /** 0.71.3: hands the stored QT / QTcF of the saved readings (oldest first) to ReadingRules for the between-reading spread. */
    private static void refreshQtBand(org.json.JSONArray arr) {
        try {
            java.util.List<Double> q = new java.util.ArrayList<>(), c = new java.util.ArrayList<>();
            for (int i = 0; i < arr.length(); i++) {
                org.json.JSONObject o = arr.optJSONObject(i), s = o == null ? null : o.optJSONObject("stored");
                if (s != null && s.optDouble("qtMs", 0.0) > 0.0) { q.add(s.optDouble("qtMs")); c.add(s.optDouble("qtcF", Double.NaN)); }
            }
            ReadingRules.setPast(q, c);
        } catch (Throwable ignored) { }
    }

    // was: private synchronized void saveEcgHistoryEntry(EcgR16Analyzer.Result stored) {      // 0.151.1 READFIX (was)
    private synchronized void saveEcgHistoryEntry(EcgR16Analyzer.Result stored) { saveEcgHistoryEntry(stored, ecgSessionStartUnix, ecgSessionStopUnix); }      // 0.151.1 READFIX
    private synchronized void saveEcgHistoryEntry(EcgR16Analyzer.Result stored, long ecgSessionStartUnix, long ecgSessionStopUnix) {      // 0.151.1 READFIX
        try {
            SharedPreferences prefs = getSharedPreferences("labrador_ecg_control", MODE_PRIVATE);
            org.json.JSONArray arr = new org.json.JSONArray(prefs.getString(ECG_HISTORY_KEY, "[]"));
            org.json.JSONObject e = null;
            int at = -1;
            for (int i = 0; i < arr.length(); i++) {
                if (arr.getJSONObject(i).optLong("start") == ecgSessionStartUnix) {
                    e = arr.getJSONObject(i); at = i; break;
                }
            }
            if (e == null) e = new org.json.JSONObject();
            e.put("start", ecgSessionStartUnix);
            e.put("stop", ecgSessionStopUnix);
            if (ecgStrapResult != 0 || !e.has("code")) {
                // was: int hrShown = ecgStrapLiveHr > 0 ? ecgStrapLiveHr : ecgStrapHr;      // 0.148.0 B (was)
                int hrShown = StrapVerdict.categoryHr148(ecgStrapHr, ecgStrapLiveHr);      // 0.148.0 B: the category from byte 27 (the strap's 30-s average), as WHOOP maps it; byte 28 only when 27 is 0 (ECGCHK W1: 4 of 275 saved rows mislabelled)
                e.put("code", ecgStrapResult);
                e.put("category", ecgStrapResult == 0 ? "No verdict" :
                        strapCategory(ecgStrapResult, hrShown));
                e.put("liveHr", ecgStrapLiveHr);
                e.put("avgHr", ecgStrapHr);
                e.put("strapHrv", ecgStrapHrv);
                e.put("mask", ecgStrapMask);
                e.put("interruptions", ecgRuleInterruptions);
            }
            if (stored != null) {
                org.json.JSONObject r = new org.json.JSONObject();
                r.put("usableS", stored.usableSeconds);
                r.put("records", stored.recordsIn);      // 0.151.1 READFIX: how long the analysed record was (EcgTail1511)
                r.put("intervals", stored.intervals);
                r.put("inconclusive", stored.inconclusive);
                r.put("noise", stored.noiseFraction);
                if (!Double.isNaN(stored.hr)) r.put("hr", stored.hr);
                if (!Double.isNaN(stored.rmssd)) r.put("rmssd", stored.rmssd);
                try { r.put("hrvShown", EcgReport.hrvShown(stored)); } catch (Throwable ignored) { }      // 0.122.0 (REV122): the report's HRV gate, for the history line
                r.put("early", stored.early);
                r.put("screenRun", stored.screenRun);
                r.put("afLike", stored.afLike);
                r.put("afState", stored.afState);
                try { r.put("afWord", EcgReport.rhythmTile(stored)[0].startsWith("AF-like")); } catch (Throwable ignored) { }      // 0.155.0 HISTAF
                if (stored.shapeBlocked) r.put("shapeBlocked", true);
                if (stored.blockedUneven) r.put("blockedUneven", true);              // 0.84.0
                if (stored.notHeart != null) r.put("notHeart", stored.notHeart);      // 0.80.0
                if (stored.hrGuard != null) r.put("hrGuard", stored.hrGuard);      // 0.151.0 HRFIX
                if (stored.sqi != null && stored.sqi.valid) {      // 0.109.0 (X7b-4, B2 5a): X12 signal quality of the reading (notes / history only)
                    r.put("sqi", stored.sqi.sqi); r.put("sqi_hr_trust", stored.sqi.hrTrust); r.put("sqi_rmssd_trust", stored.sqi.rmssdTrust);
                    if (stored.sqi.qtTrust != null) r.put("sqi_qt_trust", stored.sqi.qtTrust);
                    r.put("sqi_reasons", String.join("|", stored.sqi.reasons)); r.put("sqi_repeat", stored.sqi.repeat);
                    r.put("sqi_used", stored.sqi.nUsed); r.put("sqi_rr", stored.sqi.nRr); r.put("sqi_searchback_inserted", stored.sqi.insertedCount);
                    r.put("sqi_inverted", stored.sqi.inverted); if (stored.searchBackRuns) r.put("searchBackRuns", true);
                }
                if (!Double.isNaN(stored.startTauS)) { r.put("startTauS", stored.startTauS); r.put("startStepCounts", stored.startStepCounts); }      // 0.83.0
                if (EcgReport.qtReliable(stored.qt) && stored.qt.qtMs > 0) {      // 0.109.0 (X7-3): only a QT the averaged-beat table accepted enters the between-reading spread. 0.80.0: the between-reading table keeps the AS-RECORDED QT so readings before and after 0.79.0 compare; the model value is stored beside it
                    boolean asRec = !Double.isNaN(stored.qt.qtAsRecordedMs) && stored.qt.qtAsRecordedMs > 0;
                    double qtT = asRec ? stored.qt.qtAsRecordedMs : stored.qt.qtMs;
                    r.put("qtMs", qtT); r.put("qtcF", stored.qt.qtcFMs * qtT / stored.qt.qtMs);
                    r.put("qtModelMs", stored.qt.qtMs); r.put("strapHpFcHz", stored.qt.headlineFcHz);
                    r.put("qtMethod", stored.qt.qtMethod); r.put("tMethod", stored.qt.tMethod);      // 0.109.0 (X7b-3): W1-PC.PA-1 or 0108 ("qtMs" stays the as-recorded 0.108.2 value)
                }      // 0.71.3: for the between-reading spread (ReadingRules)
                if (stored.qt != null && stored.qt.rMethod != null) { r.put("rMethod", stored.qt.rMethod); r.put("rAmpFrom", stored.rAmpFrom); }      // 0.116.0 (audit item 3, N6): the band of the table R ('wide' / '40Hz') and where the headline R came from ('table' / 'beats')
                e.put("stored", r);
            }
            if (at >= 0) arr.put(at, e); else arr.put(e);
            while (arr.length() > 200) arr.remove(0);
            prefs.edit().putString(ECG_HISTORY_KEY, arr.toString()).apply();
            refreshQtBand(arr);
            logRaw("ECG_HISTORY_SAVED start=" + ecgSessionStartUnix +
                    (stored != null ? " withStoredAnalysis" : " strapVerdictOnly"));
            runOnUiThread(this::refreshEcgHistoryText);
        } catch (Exception ex) {
            logRaw("ECG_HISTORY_SAVE_ERROR " + ex);
        }
    }

    private String ecgHistoryHtml() {
        org.json.JSONArray arr;
        try {
            arr = new org.json.JSONArray(getSharedPreferences("labrador_ecg_control", MODE_PRIVATE)
                    .getString(ECG_HISTORY_KEY, "[]"));
        } catch (Exception ex) {
            return "History could not be read.";
        }
        refreshQtBand(arr);
        if (arr.length() == 0) return "No ECG sessions saved yet.";
        java.text.SimpleDateFormat df = new java.text.SimpleDateFormat("EEE d MMM, HH:mm", Locale.UK);
        StringBuilder b = new StringBuilder();
        for (int i = arr.length() - 1; i >= 0; i--) {
            org.json.JSONObject e = arr.optJSONObject(i);
            if (e == null) continue;
            long st = e.optLong("start"), sp = e.optLong("stop");
            // was: String cat = e.optString("category", "No verdict");      // 0.148.0 B (was)
            String cat = historyCategory148(e.optString("category", "No verdict"), e.has("avgHr") && e.has("liveHr"), e.optInt("code"), e.optInt("avgHr"));      // 0.148.0 B: shown from the stored code + byte 27 when both bytes are stored; the stored row is not rewritten
            // was: String color = cat.contains("AFib") ? "#FF5555" : cat.equals("Sinus rhythm") ? "#39FF6A" :      // 0.148.0 C (was)
            String color = historyRed148(cat) ? "#FF5555" : cat.equals("Sinus rhythm") ? "#39FF6A" :      // 0.148.0 C: FIX ROUND F2 (SMOKE148, REVIEW148C S3): red only for the strap's possible-AFib keys, never for 'AFib not detected' (code 5)
                    cat.equals("Inconclusive") || cat.equals("Unreadable") || cat.equals("No verdict")
                            ? "#FFC947" : "#7FA7FF";
            b.append("<b>").append(df.format(new java.util.Date(st * 1000L))).append("</b>");
            if (sp > st) b.append(" &middot; ").append((sp - st) / 60).append(" min ")
                    .append(String.format(Locale.UK, "%02d", (sp - st) % 60)).append(" s");
            // was: b.append("<br>Strap: <font color='").append(color).append("'><b>").append(cat)      // 0.148.0 C (was)
            b.append("<br>Strap: <font color='").append(color).append("'><b>").append(StrapWords.displayKey(cat))      // 0.148.0 C: the stored key in the display words
                    .append("</b></font>");
            // was: int hr = e.optInt("liveHr") > 0 ? e.optInt("liveHr") : e.optInt("avgHr");      // 0.148.0 B (was)
            int hr = StrapVerdict.categoryHr148(e.optInt("avgHr"), e.optInt("liveHr"));      // 0.148.0 B: the 30-s average first
            if (hr > 0 && !cat.equals("Unreadable") && !cat.equals("Inconclusive"))
                b.append(" &middot; ").append(hr).append(" bpm");
            int hv = e.optInt("strapHrv", -1);
            if (hv > 0 && hv != 0xFFFF) b.append(" &middot; HRV ").append(hv).append(" ms");
            org.json.JSONObject r = e.optJSONObject("stored");
            if (r == null) {
                b.append("<br><small>Stored 500 Hz: not analysed</small>");
            // was: } else if (r.has("hrGuard") && r.optInt("afState") != AfScreen.AF_LIKE) {      // 0.151.0 HRFIX      // 0.155.0 HISTAF (was)
            } else if (r.has("hrGuard") && r.optInt("afState") != AfScreen.AF_LIKE && !r.optBoolean("afWord")) {      // 0.151.0 HRFIX      // 0.155.0 HISTAF
                b.append("<br><small>Stored 500 Hz: rhythm not judged, heart rate not shown. ").append(r.optString("hrGuard")).append(" ").append(SafeWords151.NOT_CLEAR).append("</small>");      // 0.151.0 HRFIX
            // was: } else if (r.optInt("afState") == AfScreen.AF_LIKE) {      // 0.155.0 HISTAF (was)
            } else if (r.optInt("afState") == AfScreen.AF_LIKE || r.optBoolean("afWord")) {      // 0.155.0 HISTAF
                b.append("<br><small>Stored 500 Hz: <font color='#FF5555'>AF-like pattern</font> (research screen)</small>");
            } else if (r.optInt("afState") == AfScreen.IRREGULAR) {
                b.append("<br><small>Stored 500 Hz: <font color='#FFB020'>irregular rhythm, cause unclear</font></small>");
            } else if (r.optBoolean("inconclusive")) {
                b.append("<br><small>Stored 500 Hz: inconclusive (").append(r.optInt("usableS"))
                        .append(" s usable)</small>");
            } else if (r.has("hr")) {
                b.append(r.optBoolean("hrvShown", true) ? String.format(Locale.UK, "<br><small>Stored 500 Hz: HR %.0f &middot; HRV %.0f ms",
                        r.optDouble("hr"), r.optDouble("rmssd")) : String.format(Locale.UK, "<br><small>Stored 500 Hz: HR %.0f &middot; HRV not shown", r.optDouble("hr")));      // 0.122.0 (REV122): the report's HRV gate
                if (r.optBoolean("shapeBlocked")) b.append(r.optBoolean("blockedUneven") ? " &middot; rhythm inconclusive (uneven gaps, odd-shaped beats)" : " &middot; rhythm not judged (signal not clean enough)");
                b.append(EcgRefill1511.note(r.optString("word")));      // 0.151.1 READFIX
                if (r.has("notHeart")) b.append(" &middot; not a heartbeat record");
                else if (r.optBoolean("screenRun")) b.append(r.optBoolean("afLike")
                        ? " &middot; <font color='#FF5555'>AF-like pattern</font>"
                        : " &middot; no AF-like pattern");
                b.append("</small>");
            } else {
                b.append("<br><small>Stored 500 Hz: not enough usable data</small>");
            }
            b.append("<br><br>");
        }
        // was: b.append("<small>Strap verdict = the band's own analysis (official mapping, via " +      // 0.147.0 TEXTS (was)
        b.append("<small>Strap verdict = the strap's own analysis (official mapping, via " +      // 0.147.0 TEXTS: TEXTS (AUDIT-TEXT S7): 'strap' for the device, 'band' only for a usual range
                "OpenStrap). Not a diagnosis.</small>");
        return b.toString();
    }

    private void refreshEcgHistoryText() {
        if (ecgHistoryText != null) ecgHistoryText.setText(android.text.Html.fromHtml(
                ecgHistoryHtml(), android.text.Html.FROM_HTML_MODE_LEGACY));
    }

    private FrameLayout buildEcgHistoryScreen() {
        FrameLayout container = new FrameLayout(this);
        container.setBackgroundColor(0xFF0A0E14);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(28, 40, 28, 28);
        LinearLayout topRow = new LinearLayout(this);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);
        Button backBtn = new Button(this);
        backBtn.setText("< BACK");
        backBtn.setTextSize(13);
        backBtn.setBackgroundColor(0xFF1A2230);
        backBtn.setTextColor(0xFFB8C4D9);
        backBtn.setOnClickListener(v -> ecgHistoryContainer.setVisibility(View.GONE));
        topRow.addView(backBtn, new LinearLayout.LayoutParams(-2, -2));
        TextView heading = new TextView(this);
        heading.setText("  ECG history");
        heading.setTextSize(22);
        heading.setTextColor(0xFFEAF2FF);
        heading.setTypeface(null, android.graphics.Typeface.BOLD);
        topRow.addView(heading, new LinearLayout.LayoutParams(0, -2, 1f));
        col.addView(topRow, new LinearLayout.LayoutParams(-1, -2));
        ecgHistoryText = new TextView(this);
        ecgHistoryText.setTextSize(15);
        ecgHistoryText.setTextColor(0xFFEAF2FF);
        ecgHistoryText.setLineSpacing(6, 1f);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = 28;
        col.addView(ecgHistoryText, lp);
        refreshEcgHistoryText();
        ScrollView scroller = new ScrollView(this);
        scroller.addView(col);
        container.addView(scroller, new FrameLayout.LayoutParams(-1, -1));
        return container;
    }

    private FrameLayout buildSleepScreen() {
        FrameLayout container = new FrameLayout(this);
        container.setBackgroundColor(0xFF0A0E14);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(28, 40, 28, 28);

        LinearLayout topRow = new LinearLayout(this);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);
        Button backBtn = new Button(this);
        backBtn.setText("< BACK");
        backBtn.setTextSize(13);
        backBtn.setBackgroundColor(0xFF1A2230);
        backBtn.setTextColor(0xFFB8C4D9);
        backBtn.setOnClickListener(v -> sleepScreenContainer.setVisibility(View.GONE));
        topRow.addView(backBtn, new LinearLayout.LayoutParams(-2, -2));
        TextView heading = new TextView(this);
        heading.setText("  Sleep");
        heading.setTextSize(22);
        heading.setTextColor(0xFFEAF2FF);
        heading.setTypeface(null, android.graphics.Typeface.BOLD);
        topRow.addView(heading, new LinearLayout.LayoutParams(0, -2, 1f));
        col.addView(topRow, new LinearLayout.LayoutParams(-1, -2));

        TextView how = new TextView(this);
        how.setText("Wear the strap overnight, then run REAL HISTORICAL PULL in the " +
                "morning. The latest night is analysed automatically when the pull " +
                "finishes.");
        how.setTextSize(13);
        how.setTextColor(0xFF8FA1BD);
        LinearLayout.LayoutParams howLp = new LinearLayout.LayoutParams(-1, -2);
        howLp.topMargin = 16;
        col.addView(how, howLp);

        sleepResultText = new TextView(this);
        sleepResultText.setTextSize(15);
        sleepResultText.setTextColor(0xFFEAF2FF);
        sleepResultText.setLineSpacing(6, 1f);
        String saved = getSharedPreferences("labrador_ecg_control", MODE_PRIVATE)
                .getString("sleep_last_html", null);
        sleepResultText.setText(saved == null ? "No night analysed yet." :
                android.text.Html.fromHtml(saved, android.text.Html.FROM_HTML_MODE_LEGACY));
        LinearLayout.LayoutParams resLp = new LinearLayout.LayoutParams(-1, -2);
        resLp.topMargin = 28;
        col.addView(sleepResultText, resLp);

        ScrollView scroller = new ScrollView(this);
        scroller.addView(col);
        container.addView(scroller, new FrameLayout.LayoutParams(-1, -1));
        return container;
    }

    private void readAllDeviceConfigValues() {

        if (gatt == null || cmdWrite == null) {
            line("NOT CONNECTED - cannot run this probe");
            return;
        }

        line("");
        line("*** READ ALL " + DEVICE_CONFIG_KEYS_50_40_1_0.length +
                " DEVICE-CONFIG VALUES (121, read-only - nothing " +
                "written) ***");
        logRaw("READ_ALL_DEVICE_CONFIG_BEGIN keys=" +
                DEVICE_CONFIG_KEYS_50_40_1_0.length);

        for (int i = 0; i < DEVICE_CONFIG_KEYS_50_40_1_0.length; i++) {
            final String key = DEVICE_CONFIG_KEYS_50_40_1_0[i];
            mainH.postDelayed(() -> getDeviceConfigValue(key),
                    700L * i);
        }
    }

    private void runR24R25R26ViaConfirmedMechanism() {

        if (gatt == null || cmdWrite == null) {
            line("NOT CONNECTED - cannot run this probe");
            return;
        }

        line("");
        line("*** R24/R25/R26 PROBE VIA SET_CONFIG (0x78/120) - the " +
                "actual confirmed-working mechanism, not the 119/121 " +
                "namespace already tried and found silent ***");
        logRaw("R24_R25_R26_VIA_SET_CONFIG_BEGIN");

        /*
         * CORRECTED (2026-09-26) after checking our own logs:
         * disable_pip_r26_packets is ALREADY a confirmed-real feature
         * flag on this strap - SET_CONFIG(120) returned SUCCESS twice
         * on 20 Sep, and it is one of the 16 flags the official app
         * itself writes on every connect (value '2', from HCI
         * captures #103/#522). It is therefore NEVER written here:
         * '0' has unknown meaning and could move the strap away from
         * the official app's own setting. Read-only baseline for all
         * three via GET_FF_VALUE(128) first - NOOP's own code treats
         * only a 128 read-back as proof of stored state, not a 120
         * echo - then write R24/R25 only, then read those back.
         */
        getFeatureFlagValue("enable_write_r24_packets");
        mainH.postDelayed(() ->
                getFeatureFlagValue("enable_write_r25_packets"), 700);
        mainH.postDelayed(() ->
                getFeatureFlagValue("disable_pip_r26_packets"), 1400);

        mainH.postDelayed(() ->
                sendR22Flag("enable_write_r24_packets", '1'), 2400);
        mainH.postDelayed(() ->
                sendR22Flag("enable_write_r25_packets", '1'), 3100);

        mainH.postDelayed(() ->
                getFeatureFlagValue("enable_write_r24_packets"), 4100);
        mainH.postDelayed(() ->
                getFeatureFlagValue("enable_write_r25_packets"), 4800);
    }

    private void runR24R25R26ConfigProbe() {

        if (gatt == null || cmdWrite == null) {
            line("NOT CONNECTED - cannot run this probe");
            return;
        }

        line("");
        line("*** R24/R25/R26 CONFIG-KEY PROBE - three flag names " +
                "never decoded by anyone, using the same SET/GET " +
                "mechanism proven on enable_raw_data_w_ecg ***");
        logRaw("R24_R25_R26_CONFIG_PROBE_BEGIN");

        setDeviceConfigValue("enable_write_r24_packets", 0x31);
        mainH.postDelayed(() ->
                getDeviceConfigValue("enable_write_r24_packets"), 800);

        mainH.postDelayed(() ->
                setDeviceConfigValue("enable_write_r25_packets", 0x31),
                1800);
        mainH.postDelayed(() ->
                getDeviceConfigValue("enable_write_r25_packets"), 2600);

        // read-only - never written, per the comment above
        mainH.postDelayed(() ->
                getDeviceConfigValue("disable_pip_r26_packets"), 3600);
    }

    private void runDeviceConfigDuringActivePull() {

        if (gatt == null || cmdWrite == null) {
            line("NOT CONNECTED - cannot run this test");
            return;
        }

        line("");
        line("*** DEVICE-CONFIG EXCHANGE DURING ACTIVE PULL - starting " +
                "historical pull, then interleaving the SET/GET " +
                "DEVICE_CONFIG_VALUE exchange for enable_raw_data_w_ecg " +
                "while it's actively streaming (matches how the real " +
                "app's own successful exchange happened) ***");
        logRaw("DEVICE_CONFIG_DURING_PULL_BEGIN");

        sendR22UnlockPartial();

        mainH.postDelayed(this::startRealHistoricalPull, 1500);

        mainH.postDelayed(() -> {

            line("--- pull should be actively streaming now - sending " +
                    "the device-config exchange interleaved ---");
            logRaw("DEVICE_CONFIG_DURING_PULL_SENDING_NOW");

            setDeviceConfigValue("enable_raw_data_w_ecg", 0x31);

            mainH.postDelayed(() ->
                    getDeviceConfigValue("enable_raw_data_w_ecg"), 800);

        }, 3500);
    }

    /*
     * ------------------------------------------------------------------
     * DISABLE_ALARM (cmd=69/0x45) and TOGGLE_REALTIME_HR (cmd=3/0x03) -
     * found directly in the real source (Enums.kt). Both are sent by
     * the real app very early in every connection, right after
     * CLIENT_HELLO acks - before SET_CLOCK, before DIS resolves,
     * before anything else. We have never sent either. Found while
     * tracing three separate real, confirmed-successful exports of
     * the actual app's SET_DEVICE_CONFIG_VALUE(119)/
     * GET_DEVICE_CONFIG_VALUE(121) exchange for enable_raw_data_w_ecg
     * on this exact strap - the one thing all three shared that we've
     * never replicated ourselves. The "during an active historical
     * pull" hypothesis this replaces was directly falsified by one of
     * those same exports (Backfill was explicitly skipped that
     * session, and the gate still succeeded).
     * ------------------------------------------------------------------
     */
    private void sendDisableAlarm() {

        if (gatt == null || cmdWrite == null) {
            line("NOT CONNECTED");
            return;
        }

        byte[] arg = {0x01}; // NOOP: send(.disableAlarm, payload: [0x01])
        final int thisSeq = seq++;

        enqueue(() -> {

            byte[] f = Protocol.puffinFrame(0x23, 69, arg, thisSeq);

            if (gateRefuses(f, "DISABLE_ALARM")) { opDone(); return; }      // 0.146.0 SENDGATE: F1, the one gate before the write (FIX146: decided before the TX lines; a refusal logs SENDGATE only) (sendDisableAlarm)
            logRaw("TX DISABLE_ALARM raw=" + Protocol.hex(f));
            line("TX DISABLE_ALARM (cmd=69, never sent before now)");

            cmdWrite.setWriteType(
                    BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT);
            cmdWrite.setValue(f);

            if (!gatt.writeCharacteristic(cmdWrite)) {
                line("writeCharacteristic() rejected (DISABLE_ALARM)");
                opDone();
            }
        });
    }

    private void sendToggleRealtimeHr(int val) {

        if (gatt == null || cmdWrite == null) {
            line("NOT CONNECTED");
            return;
        }

        final int thisSeq = seq++;

        enqueue(() -> {

            byte[] f = Protocol.puffinFrame(0x23, 3, new byte[]{(byte) val}, thisSeq);

            if (gateRefuses(f, "TOGGLE_REALTIME_HR")) { opDone(); return; }      // 0.146.0 SENDGATE: F1, the one gate before the write (FIX146: decided before the TX lines; a refusal logs SENDGATE only) (sendToggleRealtimeHr)
            logRaw("TX TOGGLE_REALTIME_HR val=" + val +
                    " raw=" + Protocol.hex(f));
            line("TX TOGGLE_REALTIME_HR val=" + val +
                    " (cmd=3, never sent before now)");

            cmdWrite.setWriteType(
                    BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT);
            cmdWrite.setValue(f);

            if (!gatt.writeCharacteristic(cmdWrite)) {
                line("writeCharacteristic() rejected " +
                        "(TOGGLE_REALTIME_HR)");
                opDone();
            }
        });
    }

    /*
     * Replicates the real app's exact early-connection sequence
     * (DISABLE_ALARM -> TOGGLE_REALTIME_HR(1)) before attempting the
     * device-config exchange - testing whether this specific,
     * previously-unreplicated precondition is what unlocks the reply.
     */
    private void runRealAppSequenceReplication() {

        if (gatt == null || cmdWrite == null) {
            line("NOT CONNECTED - cannot run this test");
            return;
        }

        line("");
        line("*** REPLICATING REAL APP'S EARLY SEQUENCE: " +
                "DISABLE_ALARM -> TOGGLE_REALTIME_HR(1) -> then the " +
                "device-config exchange for enable_raw_data_w_ecg ***");
        logRaw("REAL_APP_SEQUENCE_REPLICATION_BEGIN");

        sendDisableAlarm();

        mainH.postDelayed(() -> sendToggleRealtimeHr(1), 500);

        mainH.postDelayed(() -> {

            line("--- now sending the device-config exchange ---");
            setDeviceConfigValue("enable_raw_data_w_ecg", 0x31);

            mainH.postDelayed(() ->
                    getDeviceConfigValue("enable_raw_data_w_ecg"), 800);

        }, 2000);
    }

    /*
     * ------------------------------------------------------------------
     * KEY-WALK SWEEPS WITH THE REAL APP'S EARLY-CONNECTION PRECONDITION
     * - a genuine, previously-untried combination. DISABLE_ALARM +
     * TOGGLE_REALTIME_HR (found tracing the real app's confirmed-
     * successful enable_raw_data_w_ecg exchanges) has only ever been
     * tested against that ONE named-key exchange (119/121). The
     * key-walk enumeration mechanisms (115/116, 117/118) were built
     * afterward, from a completely separate thread of this
     * investigation (#917), and have never been tried WITH this same
     * precondition - two real, separately-confirmed pieces that
     * simply never got combined until now.
     * ------------------------------------------------------------------
     */
    private void runKeyWalksWithRealAppPrecondition() {

        if (gatt == null || cmdWrite == null) {
            line("NOT CONNECTED - cannot run this test");
            return;
        }

        line("");
        line("*** KEY-WALK SWEEPS WITH REAL APP PRECONDITION: " +
                "DISABLE_ALARM -> TOGGLE_REALTIME_HR(1) -> THEN both " +
                "115/116 and 117/118 walks - never combined before now ***");
        logRaw("KEY_WALK_WITH_PRECONDITION_BEGIN");

        sendDisableAlarm();

        mainH.postDelayed(() -> sendToggleRealtimeHr(1), 500);

        mainH.postDelayed(() -> {

            line("--- precondition sent - now walking DEVICE-CONFIG " +
                    "keys (115/116) ---");

            sendStartDeviceConfigKeyExchange();

            int steps = 25;

            for (int i = 0; i < steps; i++) {

                int stepNum = i;
                long delayMs = 800L * (i + 1);

                mainH.postDelayed(() -> {
                    line("--- SEND_NEXT_DEVICE_CONFIG step " + stepNum +
                            " (with precondition) ---");
                    sendNextDeviceConfig();
                }, delayMs);
            }

            long afterDeviceConfigMs = 800L * (steps + 1) + 1000;

            mainH.postDelayed(() -> {

                line("--- device-config walk done - now walking " +
                        "FEATURE-FLAG keys (117/118) ---");

                sendStartFfKeyExchange();

                for (int i = 0; i < steps; i++) {

                    int stepNum = i;
                    long delayMs = 800L * (i + 1);

                    mainH.postDelayed(() -> {
                        line("--- SEND_NEXT_FF step " + stepNum +
                                " (with precondition) ---");
                        sendNextFf();
                    }, delayMs);
                }

                long afterFfMs = 800L * (steps + 1) + 500;

                mainH.postDelayed(() ->
                        logRaw("KEY_WALK_WITH_PRECONDITION_COMPLETE"),
                        afterFfMs);

            }, afterDeviceConfigMs);

        }, 2000);
    }

    private void setDeviceConfigValue(String key, int valueByte) {

        if (gatt == null || cmdWrite == null) {
            line("NOT CONNECTED");
            return;
        }

        byte[] arg = buildDeviceConfigArg(key, valueByte);
        final int thisSeq = seq++;

        enqueue(() -> {

            byte[] f = Protocol.puffinFrame(0x23, 119, arg, thisSeq);

            if (gateRefuses(f, "SET_DEVICE_CONFIG_VALUE")) { opDone(); return; }      // 0.146.0 SENDGATE: F1, the one gate before the write (FIX146: decided before the TX lines; a refusal logs SENDGATE only) (setDeviceConfigValue)
            logRaw("TX SET_DEVICE_CONFIG_VALUE key=" + key +
                    " value=0x" + String.format("%02X", valueByte) +
                    " seq=0x" + String.format("%02X", thisSeq & 0xff) +
                    " raw=" + Protocol.hex(f));

            line("");
            line("TX SET_DEVICE_CONFIG_VALUE key=\"" + key +
                    "\" value=0x" + String.format("%02X", valueByte));
            line("TX LEN =" + f.length);
            line("TX RAW =" + Protocol.hex(f));

            cmdWrite.setWriteType(
                    BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT);
            cmdWrite.setValue(f);

            if (!gatt.writeCharacteristic(cmdWrite)) {
                line("writeCharacteristic() rejected " +
                        "(SET_DEVICE_CONFIG_VALUE)");
                opDone();
            }
        });
    }

    /*
     * One-tap: set the confirmed ECG raw-data gate, read it back for
     * confirmation, then START using the validated real sequence.
     *
     * FIXED: this previously sent arg=1, which we've since confirmed
     * (PR #1727, cross-validated multiple ways) actually STOPS/no-ops
     * generation rather than starting it - meaning this button was
     * self-defeating since that correction. Now sends the confirmed
     * real start (TOGGLE_LABRADOR_FILTERED=1, real-ack-chained into
     * mainControlECGDataGeneration=2), matching ECG START (real).
     */
    /*
     * ------------------------------------------------------------------
     * Tests whether the ECG gate's value convention is really ASCII
     * digit (0x31 = '1'), as we've assumed by analogy with the R22
     * SET_CONFIG flags - or whether that assumption was never actually
     * valid for THIS command. enable_raw_data_w_ecg goes through
     * SET/GET_DEVICE_CONFIG_VALUE (cmd 119/121), a different command
     * from the R22 flags (cmd 120/0x78) where ASCII-digit was
     * independently confirmed by the community writeup. We carried
     * that convention over here without ever checking it - this sends
     * BOTH raw 0x01 and ASCII 0x31, with a GET read-back after each,
     * so the two responses can be compared directly instead of
     * continuing to assume one of them is right.
     * ------------------------------------------------------------------
     */
    private void testEcgGateValueConvention() {

        if (gatt == null || cmdWrite == null) {
            line("NOT CONNECTED - cannot test ECG gate value");
            return;
        }

        line("");
        line("*** TESTING ECG GATE VALUE CONVENTION: raw 0x01 vs " +
                "ASCII 0x31 ('1') ***");
        logRaw("ECG_GATE_VALUE_TEST_BEGIN");

        line("--- sending raw 0x01 ---");
        setDeviceConfigValue("enable_raw_data_w_ecg", 0x01);
        getDeviceConfigValue("enable_raw_data_w_ecg");

        mainH.postDelayed(() -> {

            line("--- sending ASCII 0x31 ('1') ---");
            setDeviceConfigValue("enable_raw_data_w_ecg", 0x31);
            getDeviceConfigValue("enable_raw_data_w_ecg");

            logRaw("ECG_GATE_VALUE_TEST_BOTH_SENT - compare the two " +
                    "DEVICE_CONFIG_VALUE_REPLY lines above/below");

        }, 1500);
    }

    private void enableEcgGateThenStart() {

        if (gatt == null || cmdWrite == null) {
            line("NOT CONNECTED - cannot enable ECG gate");
            return;
        }

        line("");
        line("*** ENABLE ECG GATE, THEN START (real sequence, gate now " +
                "set via the CONFIRMED-WORKING SET_CONFIG mechanism, " +
                "not the old never-once-echoed one) ***");
        logRaw("ECG_GATE_SEQUENCE_BEGIN");

        sendR22Flag("enable_raw_data_w_ecg", '1');

        /*
         * Small buffer so the strap has processed the config write
         * before we START - the real app's own exchange showed the
         * write ack and read-back both landing well under this.
         */
        mainH.postDelayed(() -> {

            realtimeEcgFragments.clear();
            ecgCommandResponsesThisAttempt.clear();
            realtimeEcgTotalBytes = 0;
            realtimeEcgBinaryFile = null;
            maxEcgOnSeen = false;

            labradorActive = true;
            recordingComplete = false;
            labradorPacketCount = 0;

            ecgEverRunThisConnection = true;

            line("");
            line("*** STARTING (ECG gate on, real start sequence) ***");

            sendWithCallback(0x8B, 1,
                    "TOGGLE_REALTIME_FILTERED_ECG_ON (gate-then-start)", () ->
                    sendWithCallback(0x7D, 1,
                            "TOGGLE_SAVE_RAW_ECG_ON (gate-then-start)", () ->
                    send(0x7C, 2,
                            "MAIN_CONTROL_ECG_DATA_GENERATION_START " +
                                    "(gate-then-start)")));

            ecgListenActive = true;
            ecgListenGeneration++;
            ecgListenStartedAtMs = System.currentTimeMillis();

            final int myGen = ecgListenGeneration;

            mainH.postDelayed(() -> runEcgListenHeartbeat(myGen), 5000);

        }, 800);
    }

    /*
     * ------------------------------------------------------------------
     * FULL COMBINED ECG ATTEMPT - chains three things this session has
     * separately validated as real and correct, but never tried
     * together in the same connection:
     *
     *   1. R22 unlock (confirmed to genuinely change what data the
     *      strap sends - validated at scale: accelerometer magnitude
     *      0.98-1.00 and plausible HR across 180 real frames)
     *   2. The enable_raw_data_w_ecg gate (confirmed byte-exact real
     *      exchange, separate narrower mechanism from R22)
     *   3. The confirmed real ECG start sequence (TOGGLE_LABRADOR_
     *      FILTERED=1 real-ack-chained into mainControlECGDataGener-
     *      ation=2 - correct per NOOP PR #1727, sent correctly per
     *      multiple verified raw-wire captures this session)
     *
     * Every ECG attempt so far ran without R22 unlocked first. Every
     * R22 test was for historical/motion data, never combined with an
     * ECG attempt. This is the first test of whether ECG specifically
     * sits behind the same broader R22 gate - a real, motivated,
     * previously-untested combination, not a new guess.
     * ------------------------------------------------------------------
     */

    /*
     * ------------------------------------------------------------------
     * ULTIMATE ECG ATTEMPT - four genuinely untried ideas combined,
     * none of which are repeats of anything tried so far:
     *
     *   1. Explicitly stops SpO2/PPG streaming first. MAX86176 is one
     *      physical chip doing both PPG and ECG - if it's implicitly
     *      left in PPG mode from earlier in the session, a mode
     *      switch to ECG might silently fail with no PPG-off step
     *      first. Never tried.
     *   2. A real settling delay after START, before prompting for
     *      contact - analog front ends often need genuine warm-up
     *      time. Every prior attempt touched at or before START.
     *   3. Periodic re-sends of START (arg=2) every 5s through the
     *      hold, in case a one-time enable isn't enough and the
     *      hardware needs periodic refresh to stay powered.
     *   4. Probes arg=3 once, after the normal 0/1/2 are already
     *      known - not expected to do anything useful, but any
     *      distinct ACK/response from an undocumented value is more
     *      information than silence.
     * ------------------------------------------------------------------
     */
    private void runUltimateEcgAttempt() {

        if (gatt == null || cmdWrite == null) {
            line("NOT CONNECTED - cannot run ultimate attempt");
            return;
        }

        line("");
        line("*** ULTIMATE ECG ATTEMPT: SPO2 OFF -> R22+GATE -> START -> " +
                "WAIT FOR WARM-UP -> TOUCH -> PERIODIC RE-KICK - " +
                "STRAP MUST BE WORN ***");
        logRaw("ULTIMATE_ECG_ATTEMPT_BEGIN");

        line("--- step 1: explicit SPO2/PPG stream OFF (mode reset) ---");
        sendCustom(0x3F, 0x3F, 0x00);

        mainH.postDelayed(() -> {

            sendGetAdvertisingName();

            for (int i = 0; i < R22_FLAGS.length; i++) {

                String flag = R22_FLAGS[i];
                long delayMs = 80L * (i + 1);

                mainH.postDelayed(
                    () -> sendR22Flag(flag, r22ValueFor(flag)), delayMs);
            }

            long afterR22Ms = 80L * (R22_FLAGS.length + 2);

            mainH.postDelayed(() -> {

                line("--- step 2: setting ECG gate, waiting for its " +
                        "real echo ---");

                pendingEcgGateConfirmationFlagName = "enable_raw_data_w_ecg";
                pendingEcgGateConfirmationCallback = () -> {

                    line("--- step 3: gate confirmed - sending real " +
                            "START now, but NOT prompting for contact " +
                            "yet - waiting 5s for AFE warm-up first ---");

                    realtimeEcgFragments.clear();
                    ecgCommandResponsesThisAttempt.clear();
                    realtimeEcgTotalBytes = 0;
                    realtimeEcgBinaryFile = null;
                    maxEcgOnSeen = false;

                    labradorActive = true;
                    recordingComplete = false;
                    labradorPacketCount = 0;

                    ecgEverRunThisConnection = true;

                    sendWithCallback(0x8B, 1,
                            "TOGGLE_REALTIME_FILTERED_ECG_ON (ultimate)", () ->
                            sendWithCallback(0x7D, 1,
                                    "TOGGLE_SAVE_RAW_ECG_ON (ultimate)", () ->
                            send(0x7C, 2,
                                    "MAIN_CONTROL_ECG_DATA_GENERATION_START " +
                                            "(ultimate, kick 1)")));

                    ecgListenActive = true;
                    ecgListenGeneration++;
                    ecgListenStartedAtMs = System.currentTimeMillis();

                    final int myGen = ecgListenGeneration;

                    mainH.postDelayed(
                            () -> runEcgListenHeartbeat(myGen), 5000);

                    mainH.postDelayed(() -> {

                        line("");
                        line("*** WARM-UP WAIT DONE - TOUCH THE CLASP " +
                                "NOW ***");

                    }, 5000);

                    /*
                     * Periodic re-kick every 5s through a 40s hold -
                     * step 3 of the idea list.
                     */
                    for (int k = 1; k <= 8; k++) {

                        long kickDelay = 5000L * k;
                        int kickNum = k + 1;

                        mainH.postDelayed(() -> {

                            if (ecgListenActive) {

                                line("--- periodic re-kick #" + kickNum +
                                        " (arg=2) ---");

                                send(0x7C, 2,
                                        "MAIN_CONTROL_ECG_DATA_GENERATION_START " +
                                                "(ultimate, kick " +
                                                kickNum + ")");
                            }

                        }, kickDelay);
                    }
                };

                sendR22Flag("enable_raw_data_w_ecg", '1');

                mainH.postDelayed(() -> {

                    if (pendingEcgGateConfirmationCallback != null) {

                        line("*** gate echo TIMED OUT after 3s - " +
                                "proceeding anyway ***");

                        logRaw("ECG_GATE_ECHO_TIMEOUT flag=" +
                                "enable_raw_data_w_ecg");

                        Runnable cb = pendingEcgGateConfirmationCallback;

                        pendingEcgGateConfirmationCallback = null;
                        pendingEcgGateConfirmationFlagName = null;

                        cb.run();
                    }

                }, 3000);

            }, afterR22Ms);

        }, 500);
    }

    /*
     * Sends the one probe value nobody's tried - arg=3 on cmd 0x7C,
     * once, well after a normal stop, purely to see if an
     * undocumented argument produces a distinct ACK/response instead
     * of silence. Not expected to do anything useful by itself.
     */
    /*
     * ------------------------------------------------------------------
     * Precise touch markers - a real gap in every prior contact test.
     * These just log a clearly-tagged timestamp the instant they're
     * tapped, so any RX event (or any change in one) can be checked
     * against the EXACT moment contact started/stopped, rather than
     * estimated from wall-clock guesses. No BLE traffic sent.
     * ------------------------------------------------------------------
     */
    private void markTouchStart() {
        line("");
        line("*** MARK: TOUCH START ***");
        logRaw("MARK_TOUCH_START");
    }

    private void markTouchEnd() {
        line("");
        line("*** MARK: TOUCH END ***");
        logRaw("MARK_TOUCH_END");
    }

    private void probeUndocumentedEcgArg() {

        if (gatt == null || cmdWrite == null) {
            line("NOT CONNECTED - cannot probe");
            return;
        }

        line("");
        line("*** PROBING UNDOCUMENTED cmd=0x7C arg=3 (not 0/1/2) - " +
                "watching for ANY distinct response ***");
        logRaw("ECG_ARG_PROBE_BEGIN arg=3");

        send(0x7C, 3, "MAIN_CONTROL_ECG_DATA_GENERATION_PROBE_ARG3");
    }

    /*
     * ------------------------------------------------------------------
     * ENTER_HIGH_FREQ_SYNC (cmd=96) - explicitly named by the real
     * project's own maintainer as one of only TWO remaining real
     * avenues on the v16 flash-ECG-record mystery (issue #1100's own
     * closure comment: "the remaining open avenues are hardware-/
     * protocol-gated - a device that actually populates ECG, and
     * confirming the ENTER_HIGH_FREQ_SYNC opcode (#592)"). #1100
     * itself declined to send this specific opcode due to unresolved
     * numbering uncertainty between two competing RE sources (96/97/98
     * vs 85/86/87, tracked in #592). That numbering has since settled
     * on 96/97/98 (confirmed by #592's own PR trail - a real, shipped
     * battery-voltage feature built directly on "command 98" as
     * GET_EXTENDED_BATTERY_INFO), which removes the exact uncertainty
     * that made #1100 avoid sending 96 to a real strap.
     *
     * Rationale for trying this: a 30-second ECG at 500Hz is tens of
     * KB - #1100's own reasoning is that this is plausibly why the
     * ordinary offload (v16/v18) never carries it, and
     * ENTER_HIGH_FREQ_SYNC would be the natural transport for a
     * large flash-resident record like that. Read-only in spirit
     * (per #592's own framing) but genuinely untested on THIS unit -
     * sent once, watched closely, not repeated blindly.
     * ------------------------------------------------------------------
     */
    private void probeEnterHighFreqSync() {

        if (gatt == null || cmdWrite == null) {
            line("NOT CONNECTED - cannot probe");
            return;
        }

        line("");
        line("*** PROBING ENTER_HIGH_FREQ_SYNC (cmd=96) - explicitly " +
                "named by the real project's own maintainer as one of " +
                "only two remaining real avenues on the v16 flash-ECG " +
                "mystery. Never sent before now - watching closely for " +
                "ANY response or behavior change ***");
        logRaw("ENTER_HIGH_FREQ_SYNC_PROBE_BEGIN cmd=96");

        line("*** ENTER_HIGH_FREQ_SYNC NOT SENT - now that frames are correctly padded the strap would ACT on it; it is on NOOP's forbidden list (can park the strap in high-frequency mode) ***");

        mainH.postDelayed(() ->
                logRaw("ENTER_HIGH_FREQ_SYNC_PROBE_DONE - check above " +
                        "for any COMMAND_RESPONSE or unexpected " +
                        "notification"), 3000);
    }

    /*
     * ------------------------------------------------------------------
     * EXIT_HIGH_FREQ_SYNC (cmd=97) - a safety-relevant gap: we added
     * ENTER(96) without its exit counterpart, despite #1100's own
     * explicit warning ("particularly given the existing note about
     * straps found parked in high-frequency mode"). If ENTER ever
     * does something real on this unit, this is how to cleanly back
     * out rather than leaving the strap in an unknown state.
     * ------------------------------------------------------------------
     */
    private void probeExitHighFreqSync() {

        if (gatt == null || cmdWrite == null) {
            line("NOT CONNECTED - cannot probe");
            return;
        }

        line("");
        line("*** SENDING EXIT_HIGH_FREQ_SYNC (cmd=97) - the safety " +
                "counterpart to ENTER(96). Use this after ENTER if you " +
                "want to back out cleanly ***");
        logRaw("EXIT_HIGH_FREQ_SYNC_PROBE_BEGIN cmd=97");

        sendPuffinPayload(97, new byte[0], "EXIT_HIGH_FREQ_SYNC_PROBE (empty body)");

        mainH.postDelayed(() ->
                logRaw("EXIT_HIGH_FREQ_SYNC_PROBE_DONE"), 3000);
    }

    /*
     * ------------------------------------------------------------------
     * GET_BODY_LOCATION_AND_STATUS (cmd=84/0x54) - a real, confirmed
     * read-only probe (issue #690, merged) we learned about but never
     * actually implemented. Response format from the real decompiled
     * parser: [revision][location][confidence][status], 4 bytes.
     * Location enum: 0=UNKNOWN, 1=WRIST, 2=BICEP, 3=CALF,
     * 4=SIDE_TORSO, 5=GLUTE, 7=ANKLE, 128=NOT_CONCLUSIVE,
     * 160=UNKNOWN_GARMENT. Genuinely relevant to us: this is a
     * completely separate, real wear/location-detection mechanism
     * from anything we've tried on the ECG side - if it reports
     * something other than WRIST, or a low confidence, that would be
     * a real, independent signal about physical contact state we've
     * never had before.
     * ------------------------------------------------------------------
     */
    private void probeBodyLocationAndStatus() {

        if (gatt == null || cmdWrite == null) {
            line("NOT CONNECTED - cannot probe");
            return;
        }

        line("");
        line("*** PROBING GET_BODY_LOCATION_AND_STATUS (cmd=84) - a " +
                "real, confirmed read-only wear/location probe (#690), " +
                "never implemented before now ***");
        logRaw("BODY_LOCATION_PROBE_BEGIN cmd=84");

        sendPuffinPayload(84, new byte[]{0x01}, "GET_BODY_LOCATION_AND_STATUS_PROBE (revision body)");

        mainH.postDelayed(() ->
                logRaw("BODY_LOCATION_PROBE_DONE - check above for the " +
                        "COMMAND_RESPONSE; decode revision/location/" +
                        "confidence/status from its raw hex"), 3000);
    }

    /*
     * ------------------------------------------------------------------
     * GET_EXTENDED_BATTERY_INFO (cmd=98/0x62) - directly adjacent to
     * the ENTER_HIGH_FREQ_SYNC family above, same resolved numbering
     * uncertainty (#592), never actually sent by us despite being
     * discussed. Read-only, low-risk. Not expected to relate to ECG
     * directly, but completes the family we just started probing and
     * costs one round-trip.
     * ------------------------------------------------------------------
     */
    private void probeExtendedBatteryInfo() {

        if (gatt == null || cmdWrite == null) {
            line("NOT CONNECTED - cannot probe");
            return;
        }

        line("");
        line("*** PROBING GET_EXTENDED_BATTERY_INFO (cmd=98) - same " +
                "resolved-numbering family as cmd=96, never actually " +
                "sent before now ***");
        logRaw("EXTENDED_BATTERY_INFO_PROBE_BEGIN cmd=98");

        sendPuffinPayload(98, new byte[]{0x01}, "GET_EXTENDED_BATTERY_INFO_PROBE (revision body)");

        mainH.postDelayed(() ->
                logRaw("EXTENDED_BATTERY_INFO_PROBE_DONE"), 3000);
    }

    /*
     * ------------------------------------------------------------------
     * Tests a specific sequence suggested externally (not from any
     * verified source - no citation for this exact procedure exists
     * in the real NOOP source, the hardware teardown, or any community
     * thread we've found): R22+gate flags -> arg=3 probe -> a 1.5s
     * wait -> ONE non-repeated START -> a long listen window BEFORE
     * any historical pull. Genuinely untried in this exact shape
     * (single kick with a preceding probe+wait, no history pull
     * beforehand), so worth a clean test even though the claimed
     * mechanism behind it isn't something we can verify.
     * ------------------------------------------------------------------
     */
    /*
     * ------------------------------------------------------------------
     * Tests both SELECT_WRIST argument values (0 and 1) and reports
     * which one actually gets accepted, per real PR discussion
     * (#1969) noting the right/left mapping is unverified and one
     * value is refused on real MG firmware. We've only ever sent
     * arg=0 once, standalone, never checked whether it's the
     * accepted or refused value, and never combined it with an ECG
     * attempt despite the project's own allow-list grouping
     * SELECT_WRIST as one of the four ECG probe opcodes.
     * ------------------------------------------------------------------
     */
    private void testBothWristValues() {

        if (gatt == null || cmdWrite == null) {
            line("NOT CONNECTED - cannot test wrist values");
            return;
        }

        line("");
        line("*** TESTING BOTH SELECT_WRIST VALUES (0 and 1) - " +
                "watching for COMMAND_RESPONSE to see which is " +
                "accepted vs refused ***");
        logRaw("WRIST_VALUE_TEST_BEGIN");

        ecgCommandResponsesThisAttempt.remove(123);

        send(0x7B, 0, "SELECT_WRIST_TEST_ARG0");

        mainH.postDelayed(() -> {

            Integer resultFor0 = ecgCommandResponsesThisAttempt.get(123);

            line("--- arg=0 result: " +
                    (resultFor0 == null ? "no COMMAND_RESPONSE" :
                            resultFor0) + " ---");

            logRaw("WRIST_VALUE_ARG0_RESULT=" +
                    (resultFor0 == null ? "NoReply" : resultFor0));

            ecgCommandResponsesThisAttempt.remove(123);

            send(0x7B, 1, "SELECT_WRIST_TEST_ARG1");

            mainH.postDelayed(() -> {

                Integer resultFor1 = ecgCommandResponsesThisAttempt.get(123);

                line("--- arg=1 result: " +
                        (resultFor1 == null ? "no COMMAND_RESPONSE" :
                                resultFor1) + " ---");

                logRaw("WRIST_VALUE_ARG1_RESULT=" +
                        (resultFor1 == null ? "NoReply" : resultFor1));

                line("=== WRIST VALUE TEST DONE - IMPORTANT: per real " +
                        "PR discussion (#907), SELECT_WRIST's convention " +
                        "is INVERTED from normal expectation - " +
                        "SUCCESS means a NO-OP (value already set), " +
                        "FAILURE means it actually CHANGED something. " +
                        "Read the two results above with that in mind, " +
                        "not as pass/fail ===");

            }, 2000);

        }, 2000);
    }

    private void runSuggestedSequenceTest() {

        if (gatt == null || cmdWrite == null) {
            line("NOT CONNECTED - cannot run suggested sequence");
            return;
        }

        line("");
        line("*** TESTING EXTERNALLY-SUGGESTED SEQUENCE: flags -> " +
                "gate -> arg=3 probe -> wait 1.5s -> ONE start (no " +
                "repeats) -> long listen, NO pull until type=43 seen - " +
                "WEAR + TOUCH CLASP ***");
        logRaw("SUGGESTED_SEQUENCE_TEST_BEGIN");

        for (int i = 0; i < R22_FLAGS.length; i++) {

            String flag = R22_FLAGS[i];
            long delayMs = 80L * (i + 1);

            mainH.postDelayed(
                    () -> sendR22Flag(flag, r22ValueFor(flag)), delayMs);
        }

        long afterR22Ms = 80L * (R22_FLAGS.length + 2);

        mainH.postDelayed(() -> {

            pendingEcgGateConfirmationFlagName = "enable_raw_data_w_ecg";
            pendingEcgGateConfirmationCallback = () -> {

                line("--- gate confirmed - sending arg=3 probe, then " +
                        "waiting 1.5s before the single real start ---");

                send(0x7C, 3,
                        "MAIN_CONTROL_ECG_DATA_GENERATION_PROBE_ARG3 " +
                                "(suggested sequence)");

                mainH.postDelayed(() -> {

                    realtimeEcgFragments.clear();
                    ecgCommandResponsesThisAttempt.clear();
                    realtimeEcgTotalBytes = 0;
                    realtimeEcgBinaryFile = null;
                    maxEcgOnSeen = false;

                    labradorActive = true;
                    recordingComplete = false;
                    labradorPacketCount = 0;

                    ecgEverRunThisConnection = true;

                    line("--- sending the ONE real start now - no " +
                            "repeats, per the suggested sequence ---");

                    sendWithCallback(0x8B, 1,
                            "TOGGLE_REALTIME_FILTERED_ECG_ON (suggested)",
                            () -> sendWithCallback(0x7D, 1,
                            "TOGGLE_SAVE_RAW_ECG_ON (suggested)", () ->
                            send(0x7C, 2,
                                    "MAIN_CONTROL_ECG_DATA_GENERATION_START " +
                                            "(suggested, single, no repeat)")));

                    ecgListenActive = true;
                    ecgListenGeneration++;
                    ecgListenStartedAtMs = System.currentTimeMillis();

                    final int myGen = ecgListenGeneration;

                    mainH.postDelayed(
                            () -> runEcgListenHeartbeat(myGen), 5000);

                }, 1500);
            };

            sendR22Flag("enable_raw_data_w_ecg", '1');

            mainH.postDelayed(() -> {

                if (pendingEcgGateConfirmationCallback != null) {

                    line("*** gate echo TIMED OUT - proceeding anyway ***");
                    logRaw("ECG_GATE_ECHO_TIMEOUT flag=enable_raw_data_w_ecg");

                    Runnable cb = pendingEcgGateConfirmationCallback;
                    pendingEcgGateConfirmationCallback = null;
                    pendingEcgGateConfirmationFlagName = null;
                    cb.run();
                }

            }, 3000);

        }, afterR22Ms);
    }

    /*
     * ------------------------------------------------------------------
     * CONTACT-FIRST ECG ATTEMPT - tests whether contact needs to be
     * established and settled BEFORE the command sequence, not at or
     * after it as every prior attempt has done. Motivated by the
     * MAX86176's own datasheet: it features "ultra-low power DC
     * lead-on detection during standby mode" - a real, chip-level
     * autonomous contact-detection feature that operates before the
     * full ECG acquisition pipeline ever spins up. If the firmware's
     * higher-level "start generation" command only means something
     * once the chip has already latched a lead-on state itself,
     * touching at/after START (every attempt so far) could be too
     * late relative to whatever the chip needs to have already
     * settled internally.
     *
     * Sequence: prompt for contact now, wait 5s for it to settle,
     * THEN run the normal R22+gate+start sequence while contact
     * continues throughout - not tested in this order before.
     * ------------------------------------------------------------------
     */
    private void runContactFirstEcgAttempt() {

        if (gatt == null || cmdWrite == null) {
            line("NOT CONNECTED - cannot run contact-first attempt");
            return;
        }

        line("");
        line("*** CONTACT-FIRST ECG ATTEMPT - TOUCH THE CLASP NOW, " +
                "BEFORE ANYTHING IS SENT - hold steady, waiting 5s for " +
                "it to settle before the command sequence starts ***");
        logRaw("CONTACT_FIRST_ATTEMPT_BEGIN");

        mainH.postDelayed(() -> {

            line("*** contact settle wait done - now running the " +
                    "normal R22+gate+start sequence - KEEP TOUCHING ***");
            logRaw("CONTACT_FIRST_SEQUENCE_NOW_SENDING");

            for (int i = 0; i < R22_FLAGS.length; i++) {

                String flag = R22_FLAGS[i];
                long delayMs = 80L * (i + 1);

                mainH.postDelayed(
                    () -> sendR22Flag(flag, r22ValueFor(flag)), delayMs);
            }

            long afterR22Ms = 80L * (R22_FLAGS.length + 2);

            mainH.postDelayed(() -> {

                pendingEcgGateConfirmationFlagName = "enable_raw_data_w_ecg";
                pendingEcgGateConfirmationCallback =
                        this::fireRealEcgStartAfterGateConfirmed;

                sendR22Flag("enable_raw_data_w_ecg", '1');

                mainH.postDelayed(() -> {

                    if (pendingEcgGateConfirmationCallback != null) {

                        line("*** gate echo TIMED OUT - proceeding " +
                                "anyway ***");
                        logRaw("ECG_GATE_ECHO_TIMEOUT flag=" +
                                "enable_raw_data_w_ecg");

                        Runnable cb = pendingEcgGateConfirmationCallback;
                        pendingEcgGateConfirmationCallback = null;
                        pendingEcgGateConfirmationFlagName = null;
                        cb.run();
                    }

                }, 3000);

            }, afterR22Ms);

        }, 5000);
    }

    /*
     * ------------------------------------------------------------------
     * CLEAN-SLATE ECG ATTEMPT - explicitly clears all ten R22 flags
     * first (mirroring the real R22Disable mechanism: write '0' via
     * SET_FF_VALUE, same opcode ECG uses), then runs ONLY the gate +
     * 3-toggle sequence with nothing else active this session, with
     * deliberately unhurried 2s pacing between each of the three
     * toggles rather than near-instant timing. Isolates whether R22
     * being active, or rushed timing between steps, could be masking
     * something - every prior combined attempt enabled R22 first and
     * moved through the three toggles within milliseconds of each
     * other.
     * ------------------------------------------------------------------
     */
    /*
     * ------------------------------------------------------------------
     * REAL DOCUMENTED SEQUENCE ORDER - genuinely never tried before now.
     * Every one of our combined ECG attempts (FULL_COMBINED,
     * CONTACT_FIRST, CLEAN_SLATE, ULTIMATE, SUGGESTED_SEQUENCE) sends
     * the gate + three toggles, but NONE of them send SELECT_WRIST
     * first - despite issue #1100's own real, documented, confirmed
     * turn-on sequence explicitly listing it as step one, before
     * anything else:
     *
     *   select wrist (123) -> filtered (139=1) -> raw-save (125=1)
     *       -> data-generation (124=2, start)
     *
     * We've tested SELECT_WRIST only in isolation (testBothWristValues)
     * and the three toggles only without it. This sends the exact
     * documented order, for the first time, with confirmed-good
     * contact quality methodology (touch held throughout, corrected
     * R22 values, proper gate-refusal reporting already in place).
     * ------------------------------------------------------------------
     */
    /*
     * ------------------------------------------------------------------
     * REAL APP EXACT FLOW - PURE ECG, NO R22 - the single most
     * important new test from decompiling the real app's actual ECG
     * code path (ts1.a, the real LabradorServiceImpl). Traced through
     * bs1.g -> zr1.d -> ts1.a in full: the real ECG-reading flow is
     * SELECT_WRIST -> two ENABLE toggles (matching 139/125) -> THEN,
     * as a SEPARATE, LATER USER ACTION (a different button tap in the
     * real app's own UI, not fired in the same burst) -> the single
     * START/STOP/RESTART command (124).
     *
     * CRITICALLY: R22_FLAGS never appear ANYWHERE in this real,
     * decompiled code path. Every combined attempt we've ever run
     * sent R22 first, based on third-party community assumptions -
     * this is the first test that deliberately sends NONE, matching
     * exactly what the real app's own ECG-specific code does.
     *
     * Split into two explicit stages (not one burst) to genuinely
     * match the real app's two-stage UX - tap PREP, confirm/wait,
     * THEN separately tap START - rather than assuming a fixed delay
     * is equivalent to a real, separate user action.
     * ------------------------------------------------------------------
     */
    private void runRealAppExactFlowPrep() {

        if (gatt == null || cmdWrite == null) {
            line("NOT CONNECTED - cannot run this test");
            return;
        }

        line("");
        line("*** REAL APP EXACT FLOW - STAGE 1: PREP (SELECT_WRIST + " +
                "2 enable toggles, deliberately NO R22 flags - matches " +
                "the real decompiled LabradorServiceImpl exactly). " +
                "TOUCH NOW AND HOLD ***");
        logRaw("REAL_APP_EXACT_FLOW_PREP_BEGIN");

        send(0x7B, WRIST_ARG, "SELECT_WRIST (real app exact flow, stage 1)");

        mainH.postDelayed(() ->
                send(0x8B, 1,
                        "TOGGLE_REALTIME_FILTERED_ECG_ON (real app " +
                                "exact flow, stage 1 - matches f0/l0 " +
                                "ENABLE toggle)"), 500);

        mainH.postDelayed(() ->
                send(0x7D, 1,
                        "TOGGLE_SAVE_RAW_ECG_ON (real app exact flow, " +
                                "stage 1 - matches f0/l0 ENABLE toggle)"),
                1000);

        mainH.postDelayed(() ->
                logRaw("REAL_APP_EXACT_FLOW_PREP_DONE - now tap STAGE " +
                        "2: START as a genuinely separate action, " +
                        "matching the real app's own two-stage UX"),
                1500);
    }

    private void runRealAppExactFlowStart() {

        if (gatt == null || cmdWrite == null) {
            line("NOT CONNECTED - cannot run this test");
            return;
        }

        line("");
        line("*** REAL APP EXACT FLOW - STAGE 2: START (the single " +
                "u(v) command from ts1.a, sent as a genuinely separate " +
                "action from prep) - KEEP TOUCHING ***");
        logRaw("REAL_APP_EXACT_FLOW_START_BEGIN");

        realtimeEcgFragments.clear();
        ecgCommandResponsesThisAttempt.clear();
        realtimeEcgTotalBytes = 0;
        realtimeEcgBinaryFile = null;
        maxEcgOnSeen = false;

        labradorActive = true;
        recordingComplete = false;
        labradorPacketCount = 0;

        ecgEverRunThisConnection = true;

        send(0x7C, 2,
                "MAIN_CONTROL_ECG_DATA_GENERATION_START (real app " +
                        "exact flow, stage 2 - matches u(v.START))");

        ecgListenActive = true;
        ecgListenGeneration++;
        ecgListenStartedAtMs = System.currentTimeMillis();

        final int myGen = ecgListenGeneration;

        mainH.postDelayed(() -> runEcgListenHeartbeat(myGen), 5000);
    }

    /*
     * ------------------------------------------------------------------
     * REAL APP EXACT FLOW WITH RETRY - a genuinely important discovery
     * from an independent iOS decompile (Goose project's own research,
     * of the real official WHOOP app): a confirmed real string,
     * "failure_after_three_attempts", from LabradorReadingStrapInteractor
     * .swift - the real app's own ECG state machine explicitly expects
     * it may need UP TO THREE ATTEMPTS before succeeding, and only
     * reports failure after all three fail.
     *
     * We have NEVER retried our own combined attempt - every test this
     * entire investigation has been a single shot. If a single failed
     * attempt is normal, even on working hardware, then our own single-
     * shot tests may have been stopping exactly where the real app
     * would have silently tried again. This runs PREP+START up to
     * three times, stopping early only if real data actually arrives.
     * ------------------------------------------------------------------
     */
    /*
     * ------------------------------------------------------------------
     * TWO-COMMAND TURN-ON (139 THEN 124, DELIBERATELY NO 125) - the
     * exact, precise sequence stated in NOOP's own upstream PR #1765
     * as what actually produced 315 REAL, confirmed type=43
     * REALTIME_RAW_DATA records on a WHOOP MG (same hardware
     * revision, WS50_r00, as this unit): "the packet the MG streams
     * once the #1727 turn-on order (139 = 1 then 124 = 2) has opened
     * the stream."
     *
     * Every combined attempt we have ever built - Ultimate,
     * ContactFirst, CleanSlate, FullCombined, RealAppExactFlow, the
     * retry variant, the documented-sequence variant - has always
     * included 125 (TOGGLE_SAVE_RAW_ECG) as part of the sequence.
     * Checked directly against our own code before writing this:
     * confirmed, no exceptions. This is the first test that
     * deliberately omits it, matching precisely what the one person
     * in the whole thread who got real data actually sent.
     * ------------------------------------------------------------------
     */
    /*
     * ------------------------------------------------------------------
     * REAL SEQUENCE WITH ABORT_HISTORICAL (opcode 20) - the single most
     * important new finding of the entire investigation. Found in a
     * completely independent, previously-unknown project (OpenStrap/
     * edge, lib/ble/ble_engine.dart), citing the real official
     * Android app's own compiled logic: the true START sequence is
     * NOT just "toggles then 124" - it's:
     *
     *   PREPARE: 123 (SELECT_WRIST) -> 139=1 (FILTERED ON) ->
     *            125=1 (RAW_SAVE ON)
     *   START:   20 (ABORT_HISTORICAL_TRANSMITS, UNCONDITIONAL,
     *            single zero byte body) -> 124=2 (GENERATION START)
     *   CLEANUP: 124=1 (STOP) -> 139=0 (FILTERED OFF) ->
     *            125=0 (RAW_SAVE OFF)
     *
     * We have NEVER, not once, sent opcode 20 as part of any ECG
     * attempt this entire investigation - every test has gone
     * straight from the toggles to 124 START. If the firmware
     * genuinely refuses to arm ECG generation while it believes a
     * historical transmission might still be pending - even when
     * none actually is - this single missing command would explain
     * silence on 124 specifically while everything else (R22,
     * historical pulls) keeps working normally.
     *
     * Also implements the full three-step CLEANUP (124 STOP, THEN
     * 139 OFF, THEN 125 OFF) - we've only ever sent 124=1 alone
     * before, never followed by turning the two toggles back off.
     * ------------------------------------------------------------------
     */
    private void runRealSequenceWithAbortHistorical() {

        if (gatt == null || cmdWrite == null) {
            line("NOT CONNECTED - cannot run this test");
            return;
        }
        ecgSteps.begin();      // 0.151.1 STARTRACE: every timed step below belongs to this start; STOP, screen closed, link lost, the watchdog or a newer START ends it

        line("");
        line("*** REAL SEQUENCE WITH ABORT_HISTORICAL (opcode 20) - " +
                "found in an independent project citing the real " +
                "official app's own compiled logic. Never tried " +
                "before now. TOUCH NOW AND HOLD ***");
        logRaw("REAL_SEQUENCE_WITH_ABORT_HISTORICAL_BEGIN");

        line("--- PREPARE: SELECT_WRIST -> FILTERED ON -> RAW_SAVE ON ---");

        send(0x7B, ecgSeqVariant == 3 ? 1 : WRIST_ARG, "SELECT_WRIST" + (ecgSeqVariant == 3 ? " arg 1 [TEST]" : "") + " (real sequence, prepare)");

        // was: mainH.postDelayed(() ->      // 0.151.1 STARTRACE (was)
        mainH.postDelayed(ecgSteps.step("FILTERED_ON 0x8B", () ->      // 0.151.1 STARTRACE
                send(0x8B, ecgSeqVariant == 1 ? 0 : 1,
                        "TOGGLE_LABRADOR_FILTERED_" + (ecgSeqVariant == 1 ? "OFF [TEST]" : "ON") + " (real sequence, " +
                                // was: "prepare)"), 500);      // 0.151.1 STARTRACE (was)
                                "prepare)")), 500);      // 0.151.1 STARTRACE

        // was: mainH.postDelayed(() ->      // 0.151.1 STARTRACE (was)
        mainH.postDelayed(ecgSteps.step("RAW_SAVE_ON 0x7D", () ->      // 0.151.1 STARTRACE
                send(0x7D, ecgSeqVariant == 2 ? 0 : 1,
                        "TOGGLE_LABRADOR_RAW_SAVE_" + (ecgSeqVariant == 2 ? "OFF [TEST]" : "ON") + " (real sequence, " +
                                // was: "prepare)"), 1000);      // 0.151.1 STARTRACE (was)
                                "prepare)")), 1000);      // 0.151.1 STARTRACE

        final SharedPreferences testGates = getSharedPreferences("labrador_ecg_control", MODE_PRIVATE);          // 0.16.0 TEST gates, off unless switched on in You > Settings
        liveRawN = 0;
        lastLiveRawCtr = -1L;
        liveRawGaps = 0; liveRawMissing = 0;
        final int lrMode = testGates.getInt("ecg_liveraw_mode", 1);
        if (lrMode != 0 || testGates.getBoolean("ecg_savefiltered", false) || testGates.getBoolean("ecg_tail", true)) {   // NOOP's working live IMU capture also asks for the high connection priority; the near-live pull moves about 5 KB a second
            try { if (gatt != null && Build.VERSION.SDK_INT >= 21) { gatt.requestConnectionPriority(BluetoothGatt.CONNECTION_PRIORITY_HIGH); logRaw("CONN_PRIORITY high (live raw test)"); } } catch (Throwable ignored) { }
        }          // 0 off, 1 on at start, 2 staged: on at +16 s, off at +41 s of this call
        // was: if (lrMode == 1) mainH.postDelayed(() -> send(0x7E, 1, "TOGGLE_RAW_ECG_LIVE_ON [TEST 126, at start]"), 1150);      // 0.151.1 STARTRACE (was)
        if (lrMode == 1) mainH.postDelayed(ecgSteps.step("LIVE_RAW_ON 0x7E", () -> send(0x7E, 1, "TOGGLE_RAW_ECG_LIVE_ON [TEST 126, at start]")), 1150);      // 0.151.1 STARTRACE
        if (lrMode == 2) {
            // was: mainH.postDelayed(() -> { if (ecgSessionRunning) { logCensus("before126"); logRaw("LIVE_RAW_STAGE on"); send(0x7E, 1, "TOGGLE_RAW_ECG_LIVE_ON [TEST 126, staged]"); } }, 16000);      // 0.151.1 STARTRACE (was)
            mainH.postDelayed(ecgSteps.step("LIVE_RAW_ON 0x7E staged", () -> { if (ecgSessionRunning) { logCensus("before126"); logRaw("LIVE_RAW_STAGE on"); send(0x7E, 1, "TOGGLE_RAW_ECG_LIVE_ON [TEST 126, staged]"); } }), 16000);      // 0.151.1 STARTRACE
            // was: mainH.postDelayed(() -> { if (ecgSessionRunning) { logCensus("with126"); logRaw("LIVE_RAW_STAGE off"); send(0x7E, 0, "TOGGLE_RAW_ECG_LIVE_OFF [TEST 126, staged]"); } }, 41000);      // 0.151.1 STARTRACE (was)
            mainH.postDelayed(ecgSteps.step("LIVE_RAW_OFF 0x7E staged", () -> { if (ecgSessionRunning) { logCensus("with126"); logRaw("LIVE_RAW_STAGE off"); send(0x7E, 0, "TOGGLE_RAW_ECG_LIVE_OFF [TEST 126, staged]"); } }), 41000);      // 0.151.1 STARTRACE
        }
        // was: if (testGates.getBoolean("ecg_savefiltered", false)) mainH.postDelayed(() -> send(0x7F, 1, "TOGGLE_FILTERED_ECG_SAVE_ON [TEST 127]"), 1300);      // 0.151.1 STARTRACE (was)
        if (testGates.getBoolean("ecg_savefiltered", false)) mainH.postDelayed(ecgSteps.step("FILTERED_SAVE_ON 0x7F", () -> send(0x7F, 1, "TOGGLE_FILTERED_ECG_SAVE_ON [TEST 127]")), 1300);      // 0.151.1 STARTRACE
        LiveMotion.reset(); RingGuard.reset(System.currentTimeMillis()); imuCmdSent = false; imuBeforeCmd = false; imuRev = 0; imuRawMs = 0; imuRawResp = -1;      // 0.50.0: per reading, so imu_frames_live counts this reading only
        if (QuietPhone.imuWanted(testGates)) {      // 0.57.0: also for the buzz guard (ring_guard, default on). 0.46.0 TEST, off unless switched on in You > Settings: ask the strap for its live accelerometer and gyro stream (NOOP's order that works on hardware, decode log 102: START_RAW_DATA 81 [01], then TOGGLE_IMU_MODE 106 [01 01]) once the ECG has settled; the frames are saved raw for decoding
            FrameMonitor.imuCapture = true; FrameMonitor.captureReset(); LiveMotion.reset();
            // 0.50.0: START_RAW_DATA revision 2 = [02][u32 LE duration ms] (planned length + 30 s, at most 600000; free reading 330000). Revision 1 has no duration and, per OpenStrap, runs 24 h (INFERRED; the 9 Nov stale stream). If no live IMU frame arrives 4 s after the ON command, revision 1 is tried once.
            // was: final int rawMs = Math.max(1000, Math.min(600000, (imuPlannedSec > 0 ? imuPlannedSec + 30 : 330) * 1000));      // 0.146.0 LEN81 (was)
            // was: mainH.postDelayed(() -> { if (ecgSessionRunning) { imuRev = 2; imuRawMs = rawMs; logRaw("IMU_LIVE_TEST start (81 rev 2, ms=" + rawMs + ", then 106)"); sendPuffinPayload(81, new byte[] { 2, (byte) rawMs, (byte) (rawMs >> 8), (byte) (rawMs >> 16), (byte) (rawMs >> 24) }, "START_RAW_DATA [TEST IMU rev2 " + rawMs + " ms]"); } }, 15000);      // 0.146.0 LEN81 (was)
            // was: mainH.postDelayed(() -> { if (ecgSessionRunning) { final int rawMs = Math.max(1000, Math.min(600000, (imuPlannedSec > 0 ? imuPlannedSec + 30 : 330) * 1000)); imuRev = 2; imuRawMs = rawMs; logRaw("IMU_LIVE_TEST start (81 rev 2, ms=" + rawMs + ", then 106)"); sendPuffinPayload(81, new byte[] { 2, (byte) rawMs, (byte) (rawMs >> 8), (byte) (rawMs >> 16), (byte) (rawMs >> 24) }, "START_RAW_DATA [TEST IMU rev2 " + rawMs + " ms]"); } }, 15000);      // 0.146.0 LEN81: the length worked out when the 81 is sent (EcgPage sets imuPlannedSec when the reading has started: CMDV NEW 4)      // 0.151.1 STARTRACE (was)
            mainH.postDelayed(ecgSteps.step("IMU 81", () -> { if (ecgSessionRunning) { final int rawMs = Math.max(1000, Math.min(600000, (imuPlannedSec > 0 ? imuPlannedSec + 30 : 330) * 1000)); imuRev = 2; imuRawMs = rawMs; logRaw("IMU_LIVE_TEST start (81 rev 2, ms=" + rawMs + ", then 106)"); sendPuffinPayload(81, new byte[] { 2, (byte) rawMs, (byte) (rawMs >> 8), (byte) (rawMs >> 16), (byte) (rawMs >> 24) }, "START_RAW_DATA [TEST IMU rev2 " + rawMs + " ms]"); } }), 15000);      // 0.151.1 STARTRACE (0.146.0 LEN81: the length worked out when the 81 is sent (EcgPage sets imuPlannedSec when the reading has started: CMDV NEW 4))
            // was: mainH.postDelayed(() -> { if (ecgSessionRunning) { imuCmdSent = true; sendPuffinPayload(106, new byte[] { 1, 1 }, "TOGGLE_IMU_MODE_ON [TEST IMU]"); } }, 15600);      // 0.151.1 STARTRACE (was)
            mainH.postDelayed(ecgSteps.step("IMU 106", () -> { if (ecgSessionRunning) { imuCmdSent = true; sendPuffinPayload(106, new byte[] { 1, 1 }, "TOGGLE_IMU_MODE_ON [TEST IMU]"); } }), 15600);      // 0.151.1 STARTRACE
            // was: mainH.postDelayed(() -> { if (ecgSessionRunning && LiveMotion.frames() == 0) { imuRev = 1; logRaw("IMU_LIVE_TEST rev 2 gave no live frames; revision 1 fallback"); sendPuffinPayload(81, new byte[] { 1 }, "START_RAW_DATA [TEST IMU rev1 fallback]"); mainH.postDelayed(() -> { if (ecgSessionRunning) sendPuffinPayload(106, new byte[] { 1, 1 }, "TOGGLE_IMU_MODE_ON [TEST IMU rev1]"); }, 600); } }, 19800);      // 0.151.1 STARTRACE (was)
            mainH.postDelayed(ecgSteps.step("IMU 81 rev 1", () -> { if (ecgSessionRunning && LiveMotion.frames() == 0) { imuRev = 1; logRaw("IMU_LIVE_TEST rev 2 gave no live frames; revision 1 fallback"); sendPuffinPayload(81, new byte[] { 1 }, "START_RAW_DATA [TEST IMU rev1 fallback]"); mainH.postDelayed(ecgSteps.step("IMU 106 rev 1", () -> { if (ecgSessionRunning) sendPuffinPayload(106, new byte[] { 1, 1 }, "TOGGLE_IMU_MODE_ON [TEST IMU rev1]"); }), 600); } }), 19800);      // 0.151.1 STARTRACE
        }

        // was: mainH.postDelayed(() -> {      // 0.151.1 STARTRACE (was)
        mainH.postDelayed(ecgSteps.step("ABORT_HISTORICAL 0x14", () -> {      // 0.151.1 STARTRACE

            line("--- START: ABORT_HISTORICAL_TRANSMITS (opcode 20, " +
                    "NEVER SENT BEFORE) -> GENERATION START ---");

            realtimeEcgFragments.clear();
            ecgCommandResponsesThisAttempt.clear();
            realtimeEcgTotalBytes = 0;
            realtimeEcgBinaryFile = null;
            maxEcgOnSeen = false;

            labradorActive = true;
            recordingComplete = false;
            labradorPacketCount = 0;

            ecgEverRunThisConnection = true;

            sendPuffinPayload(0x14, new byte[]{0x00},
                    "ABORT_HISTORICAL_TRANSMITS (real sequence, " +
                            "gen5 exact shape [35][seq][20][00])");

            // was: mainH.postDelayed(() ->      // 0.151.1 STARTRACE (was)
            mainH.postDelayed(ecgSteps.step("ECG_START 0x7C", () ->      // 0.151.1 STARTRACE
                    send(0x7C, 2,
                            "MAIN_CONTROL_ECG_DATA_GENERATION_START " +
                                    "(real sequence, after abort-" +
                                    // was: "historical)"), 500);      // 0.151.1 STARTRACE (was)
                                    "historical)")), 500);      // 0.151.1 STARTRACE

            ecgListenActive = true;
            ecgListenGeneration++;
            ecgListenStartedAtMs = System.currentTimeMillis();

            final int myGen = ecgListenGeneration;

            mainH.postDelayed(() -> runEcgListenHeartbeat(myGen), 5000);

            // v0.4.0 test option 4: 124=3 is what another client calls RESTART. Sent once, 45 s after the start (after the
            // verdict), so the log shows what the strap does with it. Only when that test was picked for this run.
            if (ecgSeqVariant == 4) {
                // was: mainH.postDelayed(() -> {      // 0.151.1 STARTRACE (was)
                mainH.postDelayed(ecgSteps.step("RESTART_TEST 0x7C arg 3", () -> {      // 0.151.1 STARTRACE
                    if (ecgSeqVariant == 4 && ecgSessionRunning) {
                        logRaw("ECG_RESTART_TEST sending 124 arg 3 at about 45 s");
                        send(0x7C, 3, "MAIN_CONTROL_ECG_DATA_GENERATION arg 3 [TEST at 45 s]");
                    }
                // was: }, 45000);      // 0.151.1 STARTRACE (was)
                }), 45000);      // 0.151.1 STARTRACE
            }

        // was: }, 1500);      // 0.151.1 STARTRACE (was)
        }), 1500);      // 0.151.1 STARTRACE
    }

    private void runTwoCommandTurnOn() {

        if (gatt == null || cmdWrite == null) {
            line("NOT CONNECTED - cannot run this test");
            return;
        }

        line("");
        line("*** TWO-COMMAND TURN-ON (139 then 124, DELIBERATELY NO " +
                "125) - the exact sequence #1765 states produced 315 " +
                "real type=43 records on a matching WS50_r00 unit. " +
                "TOUCH NOW AND HOLD ***");
        logRaw("TWO_COMMAND_TURNON_BEGIN");

        realtimeEcgFragments.clear();
        ecgCommandResponsesThisAttempt.clear();
        realtimeEcgTotalBytes = 0;
        realtimeEcgBinaryFile = null;
        maxEcgOnSeen = false;

        labradorActive = true;
        recordingComplete = false;
        labradorPacketCount = 0;

        ecgEverRunThisConnection = true;

        sendWithCallback(0x8B, 1,
                "TOGGLE_REALTIME_FILTERED_ECG_ON (two-command turn-on, " +
                        "no 125)", () ->
                send(0x7C, 2,
                        "MAIN_CONTROL_ECG_DATA_GENERATION_START " +
                                "(two-command turn-on, no 125)"));

        ecgListenActive = true;
        ecgListenGeneration++;
        ecgListenStartedAtMs = System.currentTimeMillis();

        final int myGen = ecgListenGeneration;

        mainH.postDelayed(() -> runEcgListenHeartbeat(myGen), 5000);
    }

    private void runRealAppExactFlowWithRetry() {

        if (gatt == null || cmdWrite == null) {
            line("NOT CONNECTED - cannot run this test");
            return;
        }

        line("");
        line("*** REAL APP EXACT FLOW WITH RETRY - confirmed from a " +
                "real string in the official app's own decompiled " +
                "source (\"failure_after_three_attempts\") - the real " +
                "app expects up to 3 attempts before giving up. We've " +
                "only ever tried once. TOUCH NOW AND HOLD THROUGH ALL " +
                "THREE ATTEMPTS ***");
        logRaw("REAL_APP_EXACT_FLOW_RETRY_BEGIN");

        attemptRealAppExactFlowOnce(1);
    }

    private void attemptRealAppExactFlowOnce(int attemptNumber) {

        if (gatt == null || cmdWrite == null) {
            return;
        }

        line("");
        line("=== ATTEMPT " + attemptNumber + " of 3 ===");
        logRaw("REAL_APP_EXACT_FLOW_ATTEMPT_" + attemptNumber + "_BEGIN");

        send(0x7B, WRIST_ARG, "SELECT_WRIST (retry attempt " + attemptNumber + ")");

        mainH.postDelayed(() ->
                send(0x8B, 1,
                        "TOGGLE_REALTIME_FILTERED_ECG_ON (retry attempt " +
                                attemptNumber + ")"), 500);

        mainH.postDelayed(() ->
                send(0x7D, 1,
                        "TOGGLE_SAVE_RAW_ECG_ON (retry attempt " +
                                attemptNumber + ")"), 1000);

        mainH.postDelayed(() -> {

            realtimeEcgFragments.clear();
            ecgCommandResponsesThisAttempt.clear();
            realtimeEcgTotalBytes = 0;
            realtimeEcgBinaryFile = null;
            maxEcgOnSeen = false;

            labradorActive = true;
            recordingComplete = false;
            labradorPacketCount = 0;

            ecgEverRunThisConnection = true;

            send(0x7C, 2,
                    "MAIN_CONTROL_ECG_DATA_GENERATION_START (retry " +
                            "attempt " + attemptNumber + ")");

            ecgListenActive = true;
            ecgListenGeneration++;
            ecgListenStartedAtMs = System.currentTimeMillis();

            final int myGen = ecgListenGeneration;

            mainH.postDelayed(() -> runEcgListenHeartbeat(myGen), 5000);

        }, 1500);

        /*
         * After a real listen window, stop this attempt and decide
         * whether to retry. Only retries if NOTHING arrived - any
         * real COMMAND_RESPONSE or type=43 data means this attempt is
         * worth stopping on and reporting, not masking with a retry.
         *
         * CORRECTED to 90s - superseding the earlier 120s estimate
         * (from OpenStrap/edge, a general-purpose engine, not
         * confirmed working). This 90s figure comes from NOOP's own
         * actual, SHIPPED, working live-ECG capture screen
         * (EcgCaptureView.maxDuration, merged into ayiskakov/noop as
         * part of the mg-ecg-live PR that produces real records) -
         * the most authoritative source available, since it's live,
         * working code rather than a general estimate.
         */
        mainH.postDelayed(() -> {

            boolean gotAnyResponse = !ecgCommandResponsesThisAttempt.isEmpty();
            boolean gotAnyData = realtimeEcgFragments != null &&
                    !realtimeEcgFragments.isEmpty();

            send(0x7C, 1,
                    "MAIN_CONTROL_ECG_DATA_GENERATION_STOP (retry " +
                            "attempt " + attemptNumber + ")");

            line("--- attempt " + attemptNumber + " done: gotResponse=" +
                    gotAnyResponse + " gotData=" + gotAnyData + " ---");

            logRaw("REAL_APP_EXACT_FLOW_ATTEMPT_" + attemptNumber +
                    "_DONE gotResponse=" + gotAnyResponse +
                    " gotData=" + gotAnyData);

            if (gotAnyResponse || gotAnyData) {

                line("*** ATTEMPT " + attemptNumber + " GOT SOMETHING - " +
                        "STOPPING HERE, not retrying further ***");
                logRaw("REAL_APP_EXACT_FLOW_RETRY_STOPPED_EARLY_ON_" +
                        "ATTEMPT_" + attemptNumber);

                reportEcgAttemptVerdict();

            } else if (attemptNumber < 3) {

                line("--- nothing this attempt - retrying (matches " +
                        "the real app's own confirmed up-to-3-attempts " +
                        "behavior) ---");

                mainH.postDelayed(
                        () -> attemptRealAppExactFlowOnce(attemptNumber + 1),
                        2000);

            } else {

                line("*** ALL 3 ATTEMPTS EXHAUSTED, NOTHING RECEIVED - " +
                        "matches the real app's own " +
                        "\"failure_after_three_attempts\" outcome ***");
                logRaw("REAL_APP_EXACT_FLOW_RETRY_ALL_3_EXHAUSTED");

                reportEcgAttemptVerdict();
            }

        }, 90000);
    }

    private void runRealDocumentedSequenceOrder() {

        if (gatt == null || cmdWrite == null) {
            line("NOT CONNECTED - cannot run this test");
            return;
        }

        line("");
        line("*** REAL DOCUMENTED SEQUENCE ORDER (#1100) - SELECT_WRIST " +
                "FIRST, then filtered->raw-save->data-generation. Never " +
                "tried in this order before now. TOUCH NOW AND HOLD " +
                "THROUGH THE WHOLE SEQUENCE ***");
        logRaw("REAL_DOCUMENTED_SEQUENCE_BEGIN");

        line("--- step 1: SELECT_WRIST (never before sent as part of " +
                "an actual combined attempt) ---");
        send(0x7B, WRIST_ARG, "SELECT_WRIST (documented sequence, step 1)");

        mainH.postDelayed(() -> {

            line("--- step 2: R22 unlock (corrected values) ---");

            for (int i = 0; i < R22_FLAGS.length; i++) {

                String flag = R22_FLAGS[i];
                long delayMs = 80L * (i + 1);

                mainH.postDelayed(
                        () -> sendR22Flag(flag, r22ValueFor(flag)),
                        delayMs);
            }

            long afterR22Ms = 80L * (R22_FLAGS.length + 2);

            mainH.postDelayed(() -> {

                line("--- step 3: ECG gate ---");

                pendingEcgGateConfirmationFlagName =
                        "enable_raw_data_w_ecg";
                pendingEcgGateConfirmationCallback = () -> {

                    ecgEverRunThisConnection = true;

                    realtimeEcgFragments.clear();
                    ecgCommandResponsesThisAttempt.clear();
                    realtimeEcgTotalBytes = 0;
                    realtimeEcgBinaryFile = null;
                    maxEcgOnSeen = false;

                    labradorActive = true;
                    recordingComplete = false;
                    labradorPacketCount = 0;

                    line("--- step 4: the three toggles, in the " +
                            "documented order - SELECT_WRIST was " +
                            "already sent as step 1 ---");

                    sendWithCallback(0x8B, 1,
                            "TOGGLE_REALTIME_FILTERED_ECG_ON " +
                                    "(documented sequence)", () ->
                            sendWithCallback(0x7D, 1,
                                    "TOGGLE_SAVE_RAW_ECG_ON " +
                                            "(documented sequence)", () ->
                            send(0x7C, 2,
                                    "MAIN_CONTROL_ECG_DATA_GENERATION_START " +
                                            "(documented sequence)")));

                    ecgListenActive = true;
                    ecgListenGeneration++;
                    ecgListenStartedAtMs = System.currentTimeMillis();

                    final int myGen = ecgListenGeneration;

                    mainH.postDelayed(
                            () -> runEcgListenHeartbeat(myGen), 5000);
                };

                sendR22Flag("enable_raw_data_w_ecg", '1');

                mainH.postDelayed(() -> {

                    if (pendingEcgGateConfirmationCallback != null) {

                        line("*** gate echo TIMED OUT - proceeding " +
                                "anyway ***");
                        logRaw("ECG_GATE_ECHO_TIMEOUT flag=" +
                                "enable_raw_data_w_ecg");

                        Runnable cb = pendingEcgGateConfirmationCallback;
                        pendingEcgGateConfirmationCallback = null;
                        pendingEcgGateConfirmationFlagName = null;
                        cb.run();
                    }

                }, 3000);

            }, afterR22Ms);

        }, 1000);
    }

    private void runCleanSlateEcgAttempt() {

        if (gatt == null || cmdWrite == null) {
            line("NOT CONNECTED - cannot run clean-slate attempt");
            return;
        }

        line("");
        line("*** CLEAN-SLATE ECG ATTEMPT - clearing all R22 flags " +
                "first, then ONLY gate+3-toggle, slowly paced. TOUCH " +
                "NOW AND HOLD THROUGH THE WHOLE SEQUENCE ***");
        logRaw("CLEAN_SLATE_ATTEMPT_BEGIN");

        for (int i = 0; i < R22_FLAGS.length; i++) {

            String flag = R22_FLAGS[i];
            long delayMs = 300L * (i + 1);

            mainH.postDelayed(() -> {
                line("--- clearing: \"" + flag + "\" ---");
                sendR22Flag(flag, '0');
            }, delayMs);
        }

        long afterClearMs = 300L * (R22_FLAGS.length + 2);

        mainH.postDelayed(() -> {

            line("*** R22 flags cleared - now sending ONLY the ECG " +
                    "gate + 3-toggle sequence, slowly paced ***");
            logRaw("CLEAN_SLATE_SEQUENCE_NOW_SENDING");

            pendingEcgGateConfirmationFlagName = "enable_raw_data_w_ecg";
            pendingEcgGateConfirmationCallback = () -> {

                /*
                 * FIXED: this callback never set
                 * ecgEverRunThisConnection, unlike every other
                 * combined attempt - found by checking this exact
                 * session's own control-summary output, which showed
                 * "this_pull_ecg_first=false" despite ECG commands
                 * having genuinely fired earlier in the same
                 * connection. Any pull following a clean-slate run
                 * was being silently miscategorized.
                 */
                ecgEverRunThisConnection = true;

                mainH.postDelayed(() -> send(0x8B, 1,
                        "TOGGLE_REALTIME_FILTERED_ECG_ON " +
                                "(clean-slate)"), 2000);

                mainH.postDelayed(() -> send(0x7D, 1,
                        "TOGGLE_SAVE_RAW_ECG_ON (clean-slate)"), 4000);

                mainH.postDelayed(() -> send(0x7C, 2,
                        "MAIN_CONTROL_ECG_DATA_GENERATION_START " +
                                "(clean-slate)"), 6000);
            };

            sendR22Flag("enable_raw_data_w_ecg", '1');

            mainH.postDelayed(() -> {

                if (pendingEcgGateConfirmationCallback != null) {

                    line("*** gate echo TIMED OUT - proceeding " +
                            "anyway ***");
                    logRaw("ECG_GATE_ECHO_TIMEOUT flag=" +
                            "enable_raw_data_w_ecg");

                    Runnable cb = pendingEcgGateConfirmationCallback;
                    pendingEcgGateConfirmationCallback = null;
                    pendingEcgGateConfirmationFlagName = null;
                    cb.run();
                }

            }, 3000);

        }, afterClearMs);
    }

    private void runFullCombinedEcgAttempt() {

        if (gatt == null || cmdWrite == null) {
            line("NOT CONNECTED - cannot run combined attempt");
            return;
        }

        line("");
        line("*** FULL COMBINED ECG ATTEMPT: R22 UNLOCK -> ECG GATE -> " +
                "REAL ECG START - STRAP MUST BE WORN ***");
        logRaw("FULL_COMBINED_ECG_ATTEMPT_BEGIN");

        sendGetAdvertisingName();

        for (int i = 0; i < R22_FLAGS.length; i++) {

            String flag = R22_FLAGS[i];
            long delayMs = 80L * (i + 1);

            mainH.postDelayed(
                    () -> sendR22Flag(flag, r22ValueFor(flag)), delayMs);
        }

        long afterR22Ms = 80L * (R22_FLAGS.length + 2);

        mainH.postDelayed(() -> {

            line("*** R22 unlock burst done - now setting ECG gate " +
                    "via the confirmed-working mechanism - ECG start " +
                    "now waits for the REAL application-layer echo " +
                    "confirming this exact flag, not just the BLE " +
                    "write ack (which fires too early to mean anything) ***");

            pendingEcgGateConfirmationFlagName = "enable_raw_data_w_ecg";
            pendingEcgGateConfirmationCallback =
                    this::fireRealEcgStartAfterGateConfirmed;

            sendR22Flag("enable_raw_data_w_ecg", '1');

            /*
             * Safety fallback only - if the real echo somehow never
             * arrives within 3s, proceed anyway rather than hang
             * forever, but log plainly that this was a timeout, not
             * a real confirmation.
             */
            mainH.postDelayed(() -> {

                if (pendingEcgGateConfirmationCallback != null) {

                    line("*** ECG gate echo TIMED OUT after 3s - " +
                            "proceeding anyway, but this was NOT a " +
                            "real confirmation ***");

                    logRaw("ECG_GATE_ECHO_TIMEOUT flag=enable_raw_data_w_ecg");

                    Runnable cb = pendingEcgGateConfirmationCallback;

                    pendingEcgGateConfirmationCallback = null;
                    pendingEcgGateConfirmationFlagName = null;

                    cb.run();
                }

            }, 3000);

        }, afterR22Ms);
    }

    /*
     * Split out so it can be reached either from the timed R22-burst
     * callback above (via the gate write's real ack) or, in future,
     * any other path that needs the same real ECG start sequence
     * once the gate is confirmed sent.
     *
     * UPDATED: now sends THREE toggles, not two. Decompiling the real
     * NOOP app (v11.6.0) found its actual ECG-start path calls three
     * named commands in this order - TOGGLE_REALTIME_FILTERED_ECG_CMD
     * (0x8B), TOGGLE_SAVE_RAW_ECG_CMD (0x7D), then
     * MAIN_CONTROL_ECG_DATA_GENERATION_CMD (0x7C) - verified by
     * disassembling the actual bytecode of each method
     * (Whoop5Ecg.toggleRealtimeFilteredEcgFrame/toggleSaveRawEcgFrame/
     * mainControlEcgDataGenerationFrame) and reading the literal
     * opcode constant each one loads, cross-checked against the two
     * opcodes we already knew were correct (0x8B and 0x7C both
     * decoded exactly right, giving real confidence in the same
     * method finding 0x7D for the one we didn't know). We already had
     * 0x7D in our own UI as an unrelated "RAW SAVE ON" button,
     * completely disconnected from any ECG sequence, this whole
     * session - every prior attempt sent 2 of these 3 real commands.
     */
    private void fireRealEcgStartAfterGateConfirmed() {

            /*
             * Real-time bond re-verification, mirroring the actual
             * NOOP app's ecgGatesAllow() gate found in its real
             * source (BLEManager.swift) - it explicitly re-checks
             * state.encryptedBond immediately before allowing ANY ECG
             * command through, rather than trusting a historical
             * connect-time check. We've never done this - only ever
             * checked bond state once, at connect. Doesn't hurt to
             * verify it's still genuinely bonded right now, in case
             * something silently degraded since connect.
             */
            if (gatt != null && gatt.getDevice() != null) {

                int currentBondState = gatt.getDevice().getBondState();

                line("*** PRE-ECG BOND CHECK (mirroring the real app's " +
                        "ecgGatesAllow gate): bondState=" +
                        currentBondState + " (10=NONE,11=BONDING,12=BONDED) " +
                        "***");

                logRaw("PRE_ECG_BOND_CHECK bondState=" + currentBondState);

                if (currentBondState != BluetoothDevice.BOND_BONDED) {

                    line("*** WARNING: bond state is NOT BONDED right now " +
                            "- proceeding anyway to see what happens, but " +
                            "this would be refused by the real app's own " +
                            "gate ***");

                    logRaw("PRE_ECG_BOND_CHECK_FAILED bondState=" +
                            currentBondState);
                }
            }

            realtimeEcgFragments.clear();
            ecgCommandResponsesThisAttempt.clear();
            realtimeEcgTotalBytes = 0;
            realtimeEcgBinaryFile = null;
            maxEcgOnSeen = false;

            labradorActive = true;
            recordingComplete = false;
            labradorPacketCount = 0;

            ecgEverRunThisConnection = true;

            line("");
            line("*** NOW SENDING REAL ECG START (3 toggles, including " +
                    "the previously-missing TOGGLE_SAVE_RAW_ECG=0x7D) - " +
                    "TOUCH THE CLASP NOW IF NOT ALREADY TOUCHING ***");

            sendWithCallback(0x8B, 1,
                    "TOGGLE_REALTIME_FILTERED_ECG_ON (combined attempt)", () ->
                    sendWithCallback(0x7D, 1,
                            "TOGGLE_SAVE_RAW_ECG_ON (combined attempt)", () ->
                    send(0x7C, 2,
                            "MAIN_CONTROL_ECG_DATA_GENERATION_START " +
                                    "(combined attempt)")));

            ecgListenActive = true;
            ecgListenGeneration++;
            ecgListenStartedAtMs = System.currentTimeMillis();

            final int myGen = ecgListenGeneration;

            mainH.postDelayed(() -> runEcgListenHeartbeat(myGen), 5000);
    }

    /*
     * ------------------------------------------------------------------
     * BANK-TO-FLASH TEST - directly tests NOOP's own current, still-
     * open leading hypothesis (issue #891b): "the 5/MG banks Labrador
     * ECG to flash rather than streaming it [live]... has anyone seen
     * an unrecognised record type in a 5/MG offload? Nobody can
     * answer that today."
     *
     * Everything up to now assumed real-time delivery via type=43. If
     * that hypothesis is right instead, the samples would never
     * appear there at all - they'd surface later, in the SAME
     * historical-offload mechanism already validated for R22 motion/
     * HR data, as a record shape we've never specifically looked for.
     *
     * Sequence: real ECG start (touch clasp), hold, real ECG stop,
     * then immediately the real historical pull - watching every
     * returned record for anything that doesn't match the familiar
     * R22 shape (flagged automatically by decodeR22HistoricalFields()/
     * flagIfUnrecognizedRecordShape() above).
     * ------------------------------------------------------------------
     */
    private void runBankToFlashTest() {

        if (gatt == null || cmdWrite == null) {
            line("NOT CONNECTED - cannot run bank-to-flash test");
            return;
        }

        line("");
        line("*** BANK-TO-FLASH TEST: REAL ECG START -> HOLD -> STOP -> " +
                "REAL HISTORICAL PULL - STRAP MUST BE WORN, TOUCH CLASP " +
                "NOW ***");
        logRaw("BANK_TO_FLASH_TEST_BEGIN");

        realtimeEcgFragments.clear();
        ecgCommandResponsesThisAttempt.clear();
        realtimeEcgTotalBytes = 0;
        realtimeEcgBinaryFile = null;
        maxEcgOnSeen = false;

        labradorActive = true;
        recordingComplete = false;
        labradorPacketCount = 0;

        ecgEverRunThisConnection = true;

        sendWithCallback(0x8B, 1,
                "TOGGLE_REALTIME_FILTERED_ECG_ON (bank-to-flash test)", () ->
                sendWithCallback(0x7D, 1,
                        "TOGGLE_SAVE_RAW_ECG_ON (bank-to-flash test)", () ->
                send(0x7C, 2,
                        "MAIN_CONTROL_ECG_DATA_GENERATION_START " +
                                "(bank-to-flash test)")));

        ecgListenActive = true;
        ecgListenGeneration++;
        ecgListenStartedAtMs = System.currentTimeMillis();

        final int myGen = ecgListenGeneration;

        mainH.postDelayed(() -> runEcgListenHeartbeat(myGen), 5000);

        /*
         * 35s hold (matches the real app's Heart Screener window with
         * a small margin), then stop, then immediately pull - no
         * pause in between, since if generation genuinely writes to
         * flash mid-session, the freshest possible pull gives it the
         * best chance of showing up before anything else overwrites
         * or ages it out.
         */
        mainH.postDelayed(() -> {

            ecgListenActive = false;
            ecgListenGeneration++;

            line("");
            line("*** BANK-TO-FLASH TEST: stopping ECG, then pulling " +
                    "history immediately ***");
            logRaw("BANK_TO_FLASH_TEST_STOP_THEN_PULL");

            send(0x7C, 1,
                    "MAIN_CONTROL_ECG_DATA_GENERATION_STOP " +
                            "(bank-to-flash test)");

            reportEcgAttemptVerdict();

            mainH.postDelayed(this::startRealHistoricalPull, 1000);

        }, 35000);
    }

    /*
     * ------------------------------------------------------------------
     * Real historical-data pull - reverse engineered from a real NOOP
     * app BLE HCI snoop capture against this same strap. The real app
     * never touches LABRADOR_START/PULL at all for retrieval; instead:
     *
     *   0x0A  SET_CLOCK             (4-byte epoch arg)
     *   0x0B  GET_CLOCK             (zero-byte arg)
     *   0x22  GET_DATA_RANGE        (zero-byte arg)
     *   0x16  SEND_HISTORICAL_DATA  (zero-byte arg) - triggers the burst
     *   0x17  CONTINUE/ACK          (1-byte incrementing counter,
     *                                sent repeatedly ~350ms apart while
     *                                the burst is in progress)
     *
     * The burst payload itself arrives as type=0x2F cmd=0x80
     * notifications on DATA_NOTIFY (fd4b0005) - the channel that has
     * never once fired in any of our own earlier attempts.
     * ------------------------------------------------------------------
     */

    /*
     * Sends a genuinely zero-length-argument frame via
     * Protocol.labradorBytes(), for the three real commands that use
     * no argument at all (0x0B, 0x22, 0x16) - confirmed byte-for-byte
     * from the real snoop capture. This is distinct from send()/
     * sendCustom(), which always emit a 1-byte argument.
     */
    /*
     * Wrist argument for SELECT_WRIST(123). docs/PROTOCOL_ECG.md (from the
     * real app's own compiled handler): payload 01 01 = RIGHT, 01 02 = LEFT;
     * every other argument FAILS - including the 0 we sent in every test
     * before this fix. Change to 1 if the strap is worn on the right wrist.
     */
    private static final int WRIST_ARG = 2;

    /*
     * Opcodes that must never be sent. Harmless in every earlier build ONLY
     * because unpadded frames were silently discarded; with pad4 fixed the
     * strap will now EXECUTE what it receives. 25 FORCE_TRIM, 32
     * POWER_CYCLE_STRAP, 36/37/38 firmware load, 45 ENTER_BLE_DFU (NOOP
     * docs/PROTOCOL.md destructive list), 96 ENTER_HIGH_FREQ_SYNC and 140
     * SET_ADVERTISING_NAME (NOOP EcgResearchAllowList FORBIDDEN census),
     * plus the undocumented opcodes our neighbour sweeps used to probe.
     * 0.107.0 (coverage audit 587.3): also 29 REBOOT_STRAP, 83
     * VERIFY_FIRMWARE_IMAGE and 99, and any value below 0 (a typed "-1"
     * would go out as the byte 0xFF). Every send path that builds a frame
     * from an opcode asks refuseOpcode() first.
     */
    private static boolean isForbiddenOpcode(int op) {
        if (op < 0) return true;
        if (StrapRestart.passesGuard(op)) return false;          // 0.115.0: 29 only, only around the one user-confirmed restart send (requestStrapRestart)
        if (op == 25 || op == 29 || op == 32 || op == 36 || op == 37 || op == 38
                || op == 45 || op == 83 || op == 96 || op == 99 || op == 140) return true;
        if (op >= 129 && op <= 138) return true;
        if (op >= 142 && op <= 144) return true;
        if (OpcodeReadProbe.passesGuard(op)) return false;       // 0.111.0: 147 and 152 (read-only GETs) only while the opcode probe runs
        if (InReadingProbe.passesGuard(op)) return false;        // 0.112.0: the same two, only inside the in-reading probe's own send
        if (WindowProbe.passesGuard(op)) return false;      // 0.146.0 SENDGATE: 151 / 152 only inside the window probe's own send (A3 / B6)
        // was: return op >= 146;      // 0.146.0 SENDGATE (was)
        return !SendGate.allows(op, guardedPath(op));      // 0.146.0 SENDGATE: F1 the allow-list (CMDV call sites of 0.145.0): every other opcode is refused
    }

    /**
     * 0.107.0: the one choke point. True (and a log line "SEND_REFUSED op=<n> path=<method>") when the opcode is on the
     * blocked list; the caller then returns without building or queueing a frame (no sequence number is used). Allowed
     * opcodes pass straight through: what they send and when is unchanged.
     */
    private boolean refuseOpcode(int op, String path) {
        if (!isForbiddenOpcode(op)) return false;
        logRefused(op, path);
        try { line("*** REFUSED opcode " + op + " (" + path + "): it is on the blocked list and is never sent ***"); } catch (Throwable ignored) { }
        return true;
    }

    /** 0.107.0: the log line alone (sendNamed and sendPuffinPayload keep their own on-screen BLOCKED line and TX_BLOCKED_FORBIDDEN_OPCODE). */
    private void logRefused(int op, String path) {
        try { logRaw("SEND_REFUSED op=" + op + " path=" + path); } catch (Throwable ignored) { }
        try { logRaw(SendGate.refuseLine(op, path)); } catch (Throwable ignored) { }      // 0.146.0 SENDGATE: the key line of every refusal
    }

    /** 0.107.0: the same refusal for the console boxes, with a toast (UI thread). */
    private boolean refuseOpcodeUi(int op, String path) {
        if (!refuseOpcode(op, path)) return false;
        try { Toast.makeText(this, "Opcode " + op + " is blocked: not sent.", Toast.LENGTH_LONG).show(); } catch (Throwable ignored) { }
        return true;
    }

    /*
     * Send a command with an exact payload using the NOOP-exact builder
     * (no injected length byte, pad4). For bodyless commands, revision-only
     * bodies, and single-byte bodies like TOGGLE_REALTIME_HR.
     */
    private void sendPuffinPayload(int cmd, byte[] payload, String name) {

        if (isForbiddenOpcode(cmd)) {      // 0.107.0: checked first, before the link check
            logRefused(cmd, "sendPuffinPayload");
            line("*** BLOCKED opcode " + cmd + " (" + name + ") - forbidden now that frames are delivered ***");
            logRaw("TX_BLOCKED_FORBIDDEN_OPCODE cmd=" + cmd + " name=" + name);
            return;
        }
        // was: if (RawCapture.holds(cmd, name, RawCapture.running(this, System.currentTimeMillis()))) { logRaw("CAPTURE_HOLD " + name + " not sent: the timed raw motion capture runs (a second start is not idempotent, a stop would end it)"); return; }      // 0.140.0 RAWCAP      // 0.146.0 RAWPAUSE (was)
        if (RawCapture.holds(cmd, name, RawCapture.running(this, System.currentTimeMillis()) && !rawPaused146)) { logRaw("CAPTURE_HOLD " + name + " not sent: the timed raw motion capture runs (a second start is not idempotent, a stop would end it)"); return; }      // 0.146.0 RAWPAUSE: not while the capture is paused for a reading (FIX146 BLE R2: the reading's own 81 / 82 / 106 pass)
        if (capHolds146(cmd, name)) return;      // 0.146.0 CATCH: another path's 81 / 82 / 106 waits while a timed capture (catch, report capture, awake or guided test) runs; its own commands carry its label
        if (gatt == null || cmdWrite == null) {
            line("NOT CONNECTED");
            return;
        }

        final boolean guarded146 = guardedPath(cmd);      // 0.146.0 SENDGATE: 29 / 147 / 151 / 152 pass only inside their guarded call: decided now, not when the queue writes the frame
        final int thisSeq = seq++;

        enqueue(() -> {

            byte[] f = Protocol.puffinFrame(0x23, cmd, payload, thisSeq);

            if (gateRefuses(f, name, guarded146)) { opDone(); return; }      // 0.146.0 SENDGATE: F1, the one gate before the write (FIX146: decided before the TX lines; a refusal logs SENDGATE only) (sendPuffinPayload)
            logRaw("TX name=" + name +
                    " cmd=0x" + String.format("%02X", cmd) +
                    " (puffin exact)" +
                    " seq=0x" + String.format("%02X", thisSeq & 0xff) +
                    " raw=" + Protocol.hex(f));

            line("");
            line("TX " + name);
            line("TX RAW =" + Protocol.hex(f));

            cmdWrite.setWriteType(
                    BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT);
            cmdWrite.setValue(f);

            if (!gatt.writeCharacteristic(cmdWrite)) {
                line("writeCharacteristic() rejected (" + name + ")");
                opDone();
            }
        });
    }

    private void sendZeroArg(int cmd, String name) {

        if (refuseOpcode(cmd, "sendZeroArg")) return;      // 0.107.0

        if (gatt == null || cmdWrite == null) {
            line("NOT CONNECTED");
            return;
        }

        final int thisSeq = seq++;

        enqueue(() -> {

            byte[] f = Protocol.labradorBytes(
                    0x23, cmd, new byte[0], thisSeq);

            if (gateRefuses(f, name)) { opDone(); return; }      // 0.146.0 SENDGATE: F1, the one gate before the write (FIX146: decided before the TX lines; a refusal logs SENDGATE only) (sendZeroArg)
            logRaw("TX name=" + name +
                    " cmd=0x" + String.format("%02X", cmd) +
                    " (zero-arg)" +
                    " seq=0x" + String.format("%02X",
                            thisSeq & 0xff) +
                    " raw=" + Protocol.hex(f));

            line("");
            line("TX " + name + " (zero-arg)");
            line("TX CMD =0x" + String.format("%02X", cmd));
            line("TX SEQ =0x" + String.format("%02X",
                    thisSeq & 0xff));
            line("TX LEN =" + f.length);
            line("TX RAW =" + Protocol.hex(f));

            cmdWrite.setWriteType(
                    BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT);
            cmdWrite.setValue(f);

            if (!gatt.writeCharacteristic(cmdWrite)) {
                line("writeCharacteristic() rejected (" + name + ")");
                opDone();
            }
        });
    }

    private void prepareHistoricalCaptureFile() {

        java.io.File dir = getExternalFilesDir(null);

        if (dir == null) {
            line("ERROR: external files directory unavailable");
            return;
        }

        long stamp = System.currentTimeMillis() / 1000L;

        historicalBinaryFile = new java.io.File(
                dir, "historical_bin_" + stamp + ".bin");

        line("HISTORICAL BINARY FILE:");
        line(historicalBinaryFile.getAbsolutePath());
    }

    private void saveHistoricalFragment(byte[] data) {

        if (historicalBinaryFile == null) {
            prepareHistoricalCaptureFile();
        }

        try (java.io.FileOutputStream fos =
                     new java.io.FileOutputStream(
                             historicalBinaryFile, true)) {

            fos.write(data);

        } catch (Exception e) {
            historicalSaveFailedThisPull = true;
            line("HISTORICAL SAVE ERROR: " + e +
                    " - chunk acks are now held for this pull");
        }
    }

    /*
     * ------------------------------------------------------------------
     * REAL HISTORY OFFLOAD ACK (26 Sep) - root cause of every pull we have
     * ever run re-sending the same ~25-60 oldest records (e.g. index
     * 26082858..26082888 in seven separate pulls on 10-11 Sep; today
     * 27275379..27275404, each record three times over): we never
     * acknowledged a chunk the way the strap needs, so it never trimmed.
     *
     * Our old ack echoed a "cursor" rebuilt from a "Trim: 0x..:0x.." line
     * in the console text - and when none was seen (as today), a single
     * counter byte, blind, every 350 ms. The strap answered SUCCESS but
     * had nothing to trim against.
     *
     * What NOOP does (WhoopBleClient.ackHistoricalChunk + Backfiller +
     * Framing.decodeMetadataWhoop5, "matches the verified Mac offload"):
     *   - 5/MG closes each ~50-record chunk with PUFFIN_METADATA, packet
     *     type 56 at frame[8] (NOT 49 - NOOP itself once had our exact
     *     "strap never trims" symptom from matching the wrong type, #78)
     *   - meta_type @10: 1 HISTORY_START, 2 HISTORY_END, 3 HISTORY_COMPLETE
     *   - HISTORY_END: unix @11 (u32), trim_cursor @21 (u32),
     *     end_data = frame[21:29] verbatim
     *   - ack EVERY HISTORY_END with HISTORICAL_DATA_RESULT (23),
     *     payload [0x01] + end_data, written with response
     *   - the strap deletes the chunk once the ack lands, so the chunk
     *     must be durably stored first
     * Our router dropped type 56 entirely (it only passed type 47 with
     * byte10 == 0x80), so no HISTORY_END was ever even looked at.
     * ------------------------------------------------------------------
     */
    private boolean realEndAckMode = false;
    private boolean puffinMetadataSeenThisPull = false;
    private boolean historicalSaveFailedThisPull = false;
    private boolean loggedBlindAckFallback = false;
    private long pullStartMs = 0L;
    // 0.26.0 pull watchdog: a pull whose loop stopped, or a flag left on, used to block every later pull (the "no history pulled for a while" stall)
    private volatile long lastPullStepMs = 0L, lastHistRxMs = 0L, pendingEcgSinceMs = 0L, ecgRunningSinceMs = 0L, lastPullBlockLogMs = 0L, pendingRetryMs = 0L;
    private int pullWatchdogResets = 0, pendingRetries = 0;
    private int historyEndsAcked = 0;
    private int historyStartsSeen = 0;
    private int historyAutoContinues = 0;
    private int knownAuxR20ThisPull = 0, knownAuxR21ThisPull = 0;      // v20 / v21 records seen this pull (known types)
    private int endsAckedSinceKick = 0;
    // NOOP BACKFILL_IDLE_TIMEOUT_MS = 60 s; loop ticks every 350 ms
    private static final int HISTORY_IDLE_REKICK_CYCLES = 172;
    private long lastAckedTrim = -1L;
    private String lastAckedEndHex = "";
    private long lastAckedEndMs = 0L;
    private static final int MAX_HISTORY_AUTO_CONTINUES = 30;
    /** Normal pulls stop re-requesting after 30 continuations; while an ECG reading runs in near-live mode there is no cap. */
    private int maxAutoContinues() { return ecgTailActive() ? Integer.MAX_VALUE : MAX_HISTORY_AUTO_CONTINUES; }
    private static final long BLIND_ACK_FALLBACK_AFTER_MS = 15000L;
    private final java.util.Map<Integer, Integer> histTypeCensus =
            new java.util.TreeMap<>();

    private void bumpHistCensus(int key) {
        Integer c = histTypeCensus.get(key);
        histTypeCensus.put(key, c == null ? 1 : c + 1);
    }

    /**
     * R17 sequence-gap guard. The u32 LE at frame offset 11 steps by one per
     * record; when it doesn't, a notification was dropped and 100 samples are
     * missing from ecgSampleCounter, so a beat interval spanning the gap would
     * come out about 1 s short and still pass the 300-2000 ms filter. Drop the
     * interval instead. Runs on ecgUiHandler like every other live-ECG state
     * change. A clean run logs no ECG_SEQ_GAP lines.
     */
    private void noteR17Sequence(long seq) {
        if (!ecgSessionRunning) return;
        if (ecgLastR17Seq >= 0 && seq != ((ecgLastR17Seq + 1) & 0xFFFFFFFFL)) {
            ecgLastPeakSampleIndex = -1;
            closeEcgQ3Segment();   // never let the offline beat timing span a gap
            logRaw("ECG_SEQ_GAP prev=" + ecgLastR17Seq + " seq=" + seq);
        }
        ecgLastR17Seq = seq;
    }

    /** Ends the current quality-3 segment (if any) and keeps it for the offline beat timing. */
    private void closeEcgQ3Segment() {
        if (ecgQ3Cur.isEmpty()) return;
        int[] seg = new int[ecgQ3Cur.size()];
        for (int i = 0; i < seg.length; i++) seg[i] = ecgQ3Cur.get(i);
        ecgQ3Segments.add(seg);
        ecgQ3Cur.clear();
    }

    private static long u32leAt(byte[] v, int off) {
        return (v[off] & 0xffL) | ((v[off + 1] & 0xffL) << 8) |
                ((v[off + 2] & 0xffL) << 16) | ((v[off + 3] & 0xffL) << 24);
    }

    /** fsync the history bin so a chunk is on disk before we let the strap delete it. */
    private boolean syncHistoricalFileToDisk() {
        if (historicalBinaryFile == null) {
            return true; // nothing stored yet - an empty END is still acked (NOOP)
        }
        try (java.io.FileOutputStream fos =
                     new java.io.FileOutputStream(historicalBinaryFile, true)) {
            fos.getFD().sync();
            return true;
        } catch (Exception e) {
            line("HISTORICAL SYNC ERROR: " + e);
            return false;
        }
    }

    private void handlePuffinMetadata(byte[] v) {

        boolean crcOk = keyWalkFrameCrcOk(v);
        int metaType = v.length > 10 ? (v[10] & 0xff) : -1;
        puffinMetadataSeenThisPull = true;
        pullIdleCycles = 0;
        bumpHistCensus(v[8] & 0xff);

        // keep the chunk markers in the bin for offline analysis
        saveHistoricalFragment(v);

        logRaw("PUFFIN_METADATA meta_type=" + metaType + " crcOk=" +
                crcOk + " len=" + v.length + " raw=" + Protocol.hex(v));

        if (!crcOk) {
            line("HISTORY metadata frame failed CRC - ignored, never acked");
            return;
        }

        if (metaType == 1) {
            historyStartsSeen++;
            line("HISTORY_START (#" + historyStartsSeen + ")");
            return;
        }

        if (metaType == 2) {

            if (v.length < 33) {
                line("HISTORY_END too short to carry end_data (" +
                        v.length + " bytes) - not acked");
                return;
            }
            long unix = u32leAt(v, 11);
            long trim = u32leAt(v, 21);
            byte[] endData = java.util.Arrays.copyOfRange(v, 21, 29);

            logRaw("HISTORY_END unix=" + unix + " trim=" + trim +
                    " end_data=" + Protocol.hex(endData));

            if (!pullAckActive) {
                line("HISTORY_END outside an active pull - not acked");
                return;
            }
            if (historicalSaveFailedThisPull) {
                line("*** A history save failed earlier this pull - NOT " +
                        "acking, so the strap keeps this chunk ***");
                logRaw("HISTORY_END_ACK_HELD reason=earlier_save_failure");
                return;
            }
            if (!syncHistoricalFileToDisk()) {
                line("*** DISK SYNC FAILED - NOT acking, so the strap " +
                        "keeps this chunk ***");
                logRaw("HISTORY_END_ACK_HELD reason=sync_failed");
                return;
            }

            String endHex = Protocol.hex(endData);
            long nowMs = System.currentTimeMillis();
            if (endHex.equals(lastAckedEndHex) &&
                    nowMs - lastAckedEndMs < 1500) {
                logRaw("HISTORY_END_DUPLICATE_SKIPPED trim=" + trim);
                return;
            }
            lastAckedEndHex = endHex;
            lastAckedEndMs = nowMs;

            realEndAckMode = true;

            byte[] payload = new byte[9];
            payload[0] = 0x01;
            System.arraycopy(endData, 0, payload, 1, 8);

            sendPuffinPayload(23, payload,
                    "HISTORICAL_DATA_RESULT (HISTORY_END ack, trim=" +
                            trim + ")");

            historyEndsAcked++;
            endsAckedSinceKick++;
            lastAckedTrim = trim;

            if (historyEndsAcked == 1 || historyEndsAcked % 10 == 0) {
                line("HISTORY_END acked #" + historyEndsAcked +
                        " trim=" + trim + " - " +
                        historicalFragments.size() + " records saved so far");
            }
            if (trim == 0xFFFFFFFFL) {
                line("trim=0xFFFFFFFF - strap reports no further flash " +
                        "cursor (caught up, or nothing banked)");
            }
            return;
        }

        if (metaType == 3) {

            line("HISTORY_COMPLETE - " + historyEndsAcked +
                    " chunk(s) acked this pull");
            logRaw("HISTORY_COMPLETE endsAcked=" + historyEndsAcked +
                    " lastTrim=" + lastAckedTrim +
                    " frames=" + historicalFragments.size());

            if (!pullAckActive) {
                return;
            }

            // NOOP #364 auto-continue: the strap hands over a bounded
            // amount per SEND_HISTORICAL; re-request while the trim is
            // still advancing, capped.
            boolean progressed = endsAckedSinceKick > 0 &&
                    lastAckedTrim != 0xFFFFFFFFL;
            if (progressed &&
                    historyAutoContinues < maxAutoContinues()) {
                historyAutoContinues++;
                endsAckedSinceKick = 0;
                line("Auto-continuing offload (" + historyAutoContinues +
                        "/" + MAX_HISTORY_AUTO_CONTINUES + ")");
                logRaw("HISTORY_AUTO_CONTINUE n=" + historyAutoContinues);
                mainH.postDelayed(() -> {
                    if (pullAckActive) {
                        sendZeroArg(0x16, "SEND_HISTORICAL_DATA (auto-continue)");
                    }
                }, 800);
                return;
            }

            if (ecgTailActive()) {
                // Nothing new this instant but the reading is still running: keep the pull open and ask again.
                endsAckedSinceKick = 0;
                logRaw("ECG_TAIL_REKICK (HISTORY_COMPLETE with nothing new while the reading runs)");
                mainH.postDelayed(() -> {
                    // also after the reading has stopped: one more request lets the normal logic drain and finish the pull
                    if (pullAckActive) {
                        sendZeroArg(0x16, "SEND_HISTORICAL_DATA (tail)");
                    }
                }, 1200);
                return;
            }

            pullAckActive = false;
            pullGeneration++;
            historyDrainedThisPull = true;
            line("*** HISTORY OFFLOAD FINISHED - strap's own " +
                    "HISTORY_COMPLETE, " + historyEndsAcked +
                    " chunk(s) acked, " + historicalFragments.size() +
                    " frames saved ***");
            logRaw("HISTORY_DRAINED_BY_COMPLETE frames=" +
                    historicalFragments.size() + " bytes=" +
                    historicalTotalBytes + " endsAcked=" + historyEndsAcked);
            if (dayLogQuiet) {
                dayLogQuiet = false;
                logRaw("DAYLOG_PULL_DONE frames=" + historicalFragments.size() + " bytes=" + historicalTotalBytes);
            }
            recordPullOutcomeAndSummarize();
            saveReconstructedWaveform();
            saveReconstructedWaveform188();
        }
    }

    private void handleHistoricalBurstFrame(
            String uuid,
            byte[] value) {

        if (value.length > 9) {
            bumpHistCensus(value[9] & 0xff);
        }
        captureStoredEcgRecord(value);
        historicalFragments.add(value);
        historicalTotalBytes += value.length;
        lastHistRxMs = System.currentTimeMillis();   // 0.26.0: watchdog progress
        saveHistoricalFragment(value);

        pullIdleCycles = 0;

        if (pullAckActive) {
            logRaw("HIST_BURST len=" + value.length +
                    (value.length > 18 ? " ver=" + (value[9] & 0xff) +
                            " idx=" + u32leAt(value, 11) +
                            " unix=" + u32leAt(value, 15) : ""));
        } else {
            logRaw("HIST_BURST len=" + value.length +
                    " raw=" + Protocol.hex(value));
        }

        /*
         * R17 OPTICAL/LABRADOR FILTERED CHECK - a record type we've
         * NEVER once specifically looked for, found via an
         * independent project's own real Rust protocol source
         * (Goose). Their "packet_k" (their payload[1]) aligns
         * exactly with our own confirmed hist_version@9 (#845) -
         * meaning packet_k=17 corresponds to OUR absolute offset 9,
         * with flags@21, sample_count@32, samples@34+. Checked
         * directly on the layout-version byte, BEFORE length-based
         * dispatch, so a record of this type is never missed even if
         * its total length doesn't match one of our four known
         * shapes (124/88/188/1584).
         */
        if (value.length > 9 && (value[9] & 0xff) == 17) {

            int flags = value.length > 22 ?
                    ((value[21] & 0xff) | ((value[22] & 0xff) << 8)) : -1;
            boolean flagBit9 = (flags & (1 << 9)) != 0;
            boolean flagBit11 = (flags & (1 << 11)) != 0;

            int sampleCount = value.length > 33 ?
                    ((value[32] & 0xff) | ((value[33] & 0xff) << 8)) : -1;

            line("*** R17 OPTICAL/LABRADOR FILTERED RECORD DETECTED - " +
                    "a type we've NEVER specifically looked for before " +
                    "now (found via an independent project's real " +
                    "Rust source) - flags=0x" +
                    String.format("%04X", flags) +
                    " bit9=" + flagBit9 + " bit11=" + flagBit11 +
                    " sampleCount=" + sampleCount + " ***");

            logRaw("R17_OPTICAL_LABRADOR_FILTERED len=" + value.length +
                    " flags=0x" + String.format("%04X", flags) +
                    " bit9=" + flagBit9 + " bit11=" + flagBit11 +
                    " sampleCount=" + sampleCount +
                    " raw=" + Protocol.hex(value));
        }

        /*
         * Route by actual frame length rather than applying the R22
         * decoder to everything - it was previously being run against
         * the 88-byte waveform-candidate frames too and producing
         * garbage (mag=Infinity, hr=0), since those simply aren't the
         * R22 shape at all.
         */
        if (value.length == 124) {

            decodeR22HistoricalFields(value);

        } else if (value.length == 88) {

            waveform88SeenThisPull++;
            decodeWaveform88(value);

        } else if (value.length == 188) {

            decodeWaveform188(value);

        } else if (value.length == 1584) {

            /*
             * "Layout v16" flash-banked ECG record. REBUILT to match
             * a far more precise, rigorously re-derived scheme from
             * a real primary-source report (ryanbr/noop#891,
             * ayiskakov, WS50_r00/50.39.1.0 - the closest hardware
             * match to this unit of anyone in the whole thread):
             * validated across 128 real frames, with an explicit
             * negative control against the #194 framing-artifact
             * problem, continuity checks across record boundaries,
             * and a correction posted for an earlier version of the
             * same analysis (a second tag class, not zero-fill).
             *
             * @11 record_index (u32 LE, monotonic, lockstep with
             *     v18/v20/v21/v26)
             * @15 unix (u32 LE, strap RTC seconds, one record/sec)
             * @32 word_count (u16 LE, number of 3-byte FIFO words)
             * @34 FIFO body, word_count x 3 bytes:
             *     byte0: tag - bits7-6 = 4-way class field
             *            (0x80=ECG, 0x00=a second, non-ECG channel,
             *            0x40/0xC0 rare/unexplained), bits1-0 =
             *            sample bits 17-16
             *     byte1: sample bits 15-8 (big-endian)
             *     byte2: sample bits 7-0
             *     sample = sign-extend the resulting 18-bit value
             *
             * Per that report's own hardware, this record has NEVER
             * once appeared in this unit's own captures across the
             * entire investigation (checked directly - every
             * historical pull to date has produced only 88/124/188-
             * byte records) - possibly a firmware difference
             * (50.39.1.0 vs this unit's 50.40.1.0), or possibly a
             * timing issue: that report's own data shows the
             * recording runs a full 64 seconds, well past our
             * typical listen windows, so a pull that happens too
             * soon after a combined attempt may simply precede the
             * record's completion.
             */
            int nonZero = 0;
            for (byte b : value) {
                if (b != 0) {
                    nonZero++;
                }
            }

            line("*** V16 FLASH ECG RECORD (len=1584) SEEN - " +
                    nonZero + "/" + value.length + " non-zero bytes " +
                    "- THIS HAS NEVER APPEARED IN ANY PAST CAPTURE ON " +
                    "THIS UNIT, INVESTIGATE IMMEDIATELY ***");

            if (value.length >= 36) {

                long recordIndex = (value[11] & 0xffL) |
                        ((value[12] & 0xffL) << 8) |
                        ((value[13] & 0xffL) << 16) |
                        ((value[14] & 0xffL) << 24);

                long unixTs = (value[15] & 0xffL) |
                        ((value[16] & 0xffL) << 8) |
                        ((value[17] & 0xffL) << 16) |
                        ((value[18] & 0xffL) << 24);

                int wordCount = (value[32] & 0xff) |
                        ((value[33] & 0xff) << 8);

                java.util.Date recordDate =
                        new java.util.Date(unixTs * 1000L);

                line(String.format(Locale.US,
                        "V16 STRUCTURE: recordIndex=%d unixTs=%d " +
                                "(%s) wordCount=%d",
                        recordIndex, unixTs, recordDate.toString(),
                        wordCount));

                /*
                 * Decode the FIFO body - word_count x 3-byte words,
                 * classified by the tag byte's top two bits. Only
                 * class 0x80 is confirmed ECG; others are tracked
                 * separately, never mixed into the ECG sample series
                 * (the exact mistake the primary source's own
                 * correction warned against).
                 */
                int fifoStart = 34;
                int ecgSamples = 0;
                int otherClassSamples = 0;  // count of samples with flag7 (contact/lead-state) set
                int fifoBytesAvailable =
                        Math.max(0, value.length - fifoStart);
                int wordsAvailable = Math.min(
                        wordCount, fifoBytesAvailable / 3);

                StringBuilder ecgPreview = new StringBuilder();

                for (int w = 0; w < wordsAvailable; w++) {

                    int base = fifoStart + w * 3;
                    int tag = value[base] & 0xff;
                    int b1 = value[base + 1] & 0xff;
                    int b2 = value[base + 2] & 0xff;

                    /*
                     * CORRECTED against docs/PROTOCOL_ECG.md: bits 7/6
                     * are two INDEPENDENT flags, not a combined 4-way
                     * "class" selector as this decoder previously
                     * assumed. flag7 comes from a SLOWER contact/lead-
                     * state stream (do not treat as a per-sample
                     * channel selector); flag6 is supplied per sample,
                     * meaning unresolved. Every sample is real ECG
                     * waveform data regardless of either flag's value -
                     * neither flag routes a sample to a "different
                     * channel". Bits 2-5 remain uninterpreted reserved
                     * bits.
                     */
                    boolean flag6 = ((tag >> 6) & 1) != 0;
                    boolean flag7 = ((tag >> 7) & 1) != 0;
                    int sampleHighBits = tag & 0x03;

                    int raw18 = (sampleHighBits << 16) |
                            (b1 << 8) | b2;

                    // sign two's-complement 18-bit: values >= 131072
                    // subtract 262144 (docs/PROTOCOL_ECG.md)
                    int sample = (raw18 >= 131072) ?
                            (raw18 - 262144) : raw18;

                    ecgSamples++;

                    if (flag7) {
                        otherClassSamples++;   // contact/lead-state set
                    }

                    if (ecgPreview.length() < 200) {
                        ecgPreview.append(sample).append(",");
                    }
                }

                line("V16 FIFO DECODE: " + wordsAvailable +
                        " total samples, flag7(contact/lead-state)Set=" +
                        otherClassSamples);

                if (ecgSamples > 0) {

                    line("*** V16 ECG SAMPLES DECODED - first values: " +
                            ecgPreview + " ***");

                    logRaw("V16_ECG_SAMPLES_DECODED recordIndex=" +
                            recordIndex + " unixTs=" + unixTs +
                            " ecgSamples=" + ecgSamples +
                            " preview=" + ecgPreview);
                }

                logRaw("V16_STRUCTURE recordIndex=" + recordIndex +
                        " unixTs=" + unixTs + " wordCount=" + wordCount +
                        " ecgSamples=" + ecgSamples +
                        " otherClassSamples=" + otherClassSamples);
            }

            int v16Words = (value[32] & 0xff) | ((value[33] & 0xff) << 8);
            if (v16Words > 0 || !pullAckActive) {
                // an R16 that actually carries ECG samples: keep the full hex
                logRaw("V16_FLASH_ECG_RECORD len=1584 words=" + v16Words +
                        " nonZeroBytes=" + nonZero +
                        " raw=" + Protocol.hex(value));
            } else {
                logRaw("V16_FLASH_ECG_RECORD len=1584 words=0 (empty) " +
                        "nonZeroBytes=" + nonZero);
            }

        } else {

            /*
             * ENHANCED (2026-09-26) - matching what NOOP's own
             * upstream #927 fix added ("count the packet types a
             * history offload drops, instead of dropping them
             * silently"). R24, R25, R26 and PIP-R26 have never been
             * decoded anywhere by anyone - the firmware's own config-
             * key names (enable_write_r24_packets,
             * enable_write_r25_packets, disable_pip_r26_packets)
             * are known to exist, but no capture of what they
             * actually contain has ever been reported. If any of
             * these are already arriving in our own historical pulls,
             * the length-only catch-all below would have been
             * silently swallowing them into one undifferentiated
             * bucket - this pulls out the actual hist_version byte
             * (@9, the same field that identifies every other known
             * record type) and tallies it separately, so a genuinely
             * new record type stands out immediately rather than
             * blending into "unknown length=N" noise.
             */
            int unknownHistVersion = value.length > 9 ?
                    (value[9] & 0xff) : -1;

            /*
             * v20 (2140 B optical) and v21 (1244 B motion) are KNOWN records: EcgAux decodes them for the ECG strip and
             * AuxSummary keeps per-second numbers in the all-day database; the raw frame is saved to the history file
             * either way. This branch was a tripwire for never-seen types, and logging the full hex of every one of them
             * (about 6.8 KB a second of ECG) only buried the genuinely unknown ones. Count them and move on.
             */
            if ((unknownHistVersion == 20 && value.length == 2140) || (unknownHistVersion == 21 && value.length == 1244)) {
                if (unknownHistVersion == 20) knownAuxR20ThisPull++; else knownAuxR21ThisPull++;
                return;
            }

            Integer priorCount =
                    unknownRecordHistVersionTally.get(unknownHistVersion);
            int newCount = (priorCount == null ? 0 : priorCount) + 1;
            unknownRecordHistVersionTally.put(unknownHistVersion, newCount);

            String r24r25r26Flag = "";
            if (unknownHistVersion == 24) {
                r24r25r26Flag = " *** THIS IS R24 - NEVER DECODED " +
                        "BEFORE, BY ANYONE, ANYWHERE - SAVE THIS BIN " +
                        "FILE IMMEDIATELY ***";
            } else if (unknownHistVersion == 25) {
                r24r25r26Flag = " *** THIS IS R25 - NEVER DECODED " +
                        "BEFORE, BY ANYONE, ANYWHERE - SAVE THIS BIN " +
                        "FILE IMMEDIATELY ***";
            } else if (unknownHistVersion == 26) {
                r24r25r26Flag = " *** THIS IS R26/PIP-R26 - NEVER " +
                        "DECODED BEFORE, BY ANYONE, ANYWHERE - SAVE " +
                        "THIS BIN FILE IMMEDIATELY ***";
            }

            line("*** UNKNOWN HISTORICAL RECORD LENGTH=" + value.length +
                    " hist_version=" + unknownHistVersion +
                    " (seen " + newCount + "x this pull) - neither " +
                    "the known R22 (124), waveform-88 (88), nor " +
                    "waveform-188 (188) shape ***" + r24r25r26Flag);

            logRaw("UNRECOGNIZED_RECORD_SHAPE len=" + value.length +
                    " hist_version=" + unknownHistVersion +
                    " tallyThisVersion=" + newCount +
                    " raw=" + Protocol.hex(value));
        }

        /*
         * Bursts can run to 1000+ frames in under 30s (confirmed in
         * the real capture) - logging every single one to the
         * on-screen view would flood the UI. Every frame is still
         * saved to the .bin file and the persistent raw log
         * regardless; only the on-screen summary is throttled.
         */
        if (historicalFragments.size() % 20 == 1) {

            line("HIST BURST #" + historicalFragments.size() +
                    " ch=" + uuid +
                    " len=" + value.length +
                    " totalBytes=" + historicalTotalBytes);
        }
    }

    /*
     * Confirmed live decode for the R22-unlocked 124-byte historical
     * record. judes.club's primary source names accelerometer x/y/z
     * as float32 LE at bytes 37/41/45 and heart rate at byte 14, for
     * their reference "112-byte variant" frame. Validated directly
     * against 8 real captured frames from this exact strap: those
     * offsets +8 (accel at 45/49/53, HR at byte 22) gave a combined
     * accelerometer magnitude of 0.98-1.00 (true gravity) on every
     * single frame, and a heart rate of a stable, plausible 64-65 bpm
     * - the uncorrected offsets gave nonsense (an astronomically
     * out-of-range x-axis, a flat constant "1" for HR). The +8 shift
     * is consistent with the difference between their 112-byte
     * reference frame and our confirmed 124-byte one.
     *
     * Deliberately does NOT throttle like the raw hex summary above -
     * these are compact, meaningful one-liners worth seeing every
     * frame, unlike a full hex dump.
     */
    /*
     * Self-contained float32 LE reader using only java.lang.Float -
     * deliberately not relying on Protocol.java for this, since no
     * float-reading method there has been confirmed to exist.
     */
    private float readFloatLE(byte[] v, int offset) {

        int bits = (v[offset] & 0xff)
                | ((v[offset + 1] & 0xff) << 8)
                | ((v[offset + 2] & 0xff) << 16)
                | ((v[offset + 3] & 0xff) << 24);

        return Float.intBitsToFloat(bits);
    }

    /*
     * Flags any historical record that doesn't match the familiar
     * R22 motion+HR shape, rather than silently treating everything
     * as the same known type. Directly motivated by NOOP's own
     * current leading hypothesis (issue #891b, still open as of this
     * session): the 5/MG may bank Labrador ECG samples to internal
     * flash rather than streaming them live via type=43, in which
     * case they'd surface here, in the historical offload, as a
     * record type we've never specifically looked for. A plausible
     * accel magnitude near 1.0g is a reasonable "looks like the
     * known shape" check; anything outside that band gets called
     * out explicitly instead of blending into the routine log.
     */
    private void flagIfUnrecognizedRecordShape(
            byte[] value, double accelMag, int heartRate) {

        boolean magPlausible = accelMag > 0.5 && accelMag < 2.0;
        boolean hrPlausible = heartRate >= 30 && heartRate <= 220;

        if (!magPlausible || !hrPlausible) {

            line("*** POSSIBLE UNRECOGNIZED RECORD - doesn't match " +
                    "known R22 shape (mag=" +
                    String.format("%.3f", accelMag) +
                    " hr=" + heartRate +
                    ") - worth manual review, per NOOP issue #891b's " +
                    "banked-to-flash hypothesis ***");

            logRaw("UNRECOGNIZED_RECORD_SHAPE len=" + value.length +
                    " mag=" + String.format("%.4f", accelMag) +
                    " hr=" + heartRate +
                    " raw=" + Protocol.hex(value));
        }
    }

    private void decodeR22HistoricalFields(byte[] value) {

        if (value.length < 54) {

            line("*** POSSIBLE UNRECOGNIZED RECORD - too short (" +
                    value.length + " bytes) for the known R22 shape " +
                    "(needs >=54) - worth manual review ***");

            logRaw("UNRECOGNIZED_RECORD_SHAPE_SHORT len=" + value.length +
                    " raw=" + Protocol.hex(value));

            return;
        }

        float accelX = readFloatLE(value, 45);
        float accelY = readFloatLE(value, 49);
        float accelZ = readFloatLE(value, 53);

        double mag = Math.sqrt(
                accelX * accelX + accelY * accelY + accelZ * accelZ);

        int heartRate = value[22] & 0xff;
        captureSleepSample(value, heartRate, accelX, accelY, accelZ);

        /*
         * CONFIRMED MEANING - this was "unidentified field113", now
         * resolved by a real, rigorous census (issue #845, ~18,650
         * real v18 records, cross-validated against shuffle/circular-
         * shift controls): a graded SIGNAL-QUALITY metric. Floors at
         * -5.2869 when quality is GOOD; moves toward 0 as quality
         * degrades, taking P(failed beat detection) from 18.3% (at
         * the floor) to 78.0% (worst end). This is genuinely useful
         * for us: during a touch/contact test, this field staying
         * near its floor is real, confirmed evidence of good signal
         * quality - not just "some mystery number that happens to
         * move".
         */
        Float field113 = null;

        if (value.length >= 117) {
            field113 = readFloatLE(value, 113);
            updateField113Display(field113);
        }

        /*
         * CONFIRMED companion field (issue #845) - a saturating 0-255
         * confidence score for the HR/RR detection pipeline. 255 =
         * maximum confidence; falls as quality degrades. Correlated
         * r=-0.80 with field113 (both track the SAME underlying
         * quality, from two independent bytes) - having both lets us
         * cross-check one against the other rather than trusting a
         * single number.
         */
        int hrConfidence = value.length > 40 ? (value[40] & 0xff) : -1;

        /*
         * CONFIRMED companion field (issue #845) - bit 0 is a real-
         * time motion-artifact flag (byte-identical to @81 bit0 in
         * the real census, 18,650/18,650 agreement). Set = motion is
         * currently degrading beat detection.
         */
        int hrQualityFlags = value.length > 33 ? (value[33] & 0xff) : -1;
        boolean motionArtifact = (hrQualityFlags & 0x01) != 0;

        line(String.format(
                "R22 DECODE: accel x=%.3f y=%.3f z=%.3f |v|=%.3f  " +
                        "HR=%d bpm  quality(field113)=%s  " +
                        "hrConfidence=%d/255  motionArtifact=%b",
                accelX, accelY, accelZ, mag, heartRate,
                field113 == null ? "n/a" : String.format("%.3f", field113),
                hrConfidence, motionArtifact));

        logRaw(String.format(
                "R18_DECODE accel_x=%.4f accel_y=%.4f accel_z=%.4f " +
                        "mag=%.4f hr=%d quality_field113=%s " +
                        "hr_confidence=%d motion_artifact=%b",
                accelX, accelY, accelZ, mag, heartRate,
                field113 == null ? "n/a" : String.format("%.4f", field113),
                hrConfidence, motionArtifact));

        flagIfUnrecognizedRecordShape(value, mag, heartRate);
    }

    /*
     * ------------------------------------------------------------------
     * Dedicated decoder for the 88-byte historical record shape first
     * flagged this session as structurally distinct from R22 (same
     * envelope type=0x2F cmd=0x80, only the length and internal layout
     * differ). Boundaries below were derived directly against a real
     * captured frame using the declared-length field and the CRC32
     * trailer position, not assumed:
     *
     *   bytes  0- 7  frame header (AA 01 [declLen LE] 00 01 [crc16])
     *   byte   8     type  (0x2F)
     *   byte   9     seq
     *   byte  10     cmd   (0x80)
     *   byte  11     sub-record id - seen cycling 0x00-0x09
     *   bytes 12-16  5 bytes, undecoded (candidate: timestamp/counter)
     *   bytes 17-20  4 bytes, constant 8A 6A 47 01 on every frame
     *                captured so far (candidate: session/recording id)
     *   bytes 21-22  2 bytes, constant 02 00 on every frame captured
     *                so far (candidate: channel/stream id)
     *   bytes 23-26  4-byte little-endian counter - NOT monotonic with
     *                the sub-record id in the one capture seen so far
     *                (candidate: per-channel flash offset, unconfirmed)
     *   bytes 27-82  56 bytes = 28 x int16 little-endian values
     *                (candidate: raw ADC/waveform samples, unconfirmed)
     *   byte  83     1 trailing byte, undecoded
     *   bytes 84-87  CRC32 trailer - the standard frame trailer this
     *                whole protocol uses, same as everywhere else
     *
     * A parallel analysis pass floated "30 samples" for this frame,
     * which double-counts: it miscounted where the real CRC32 trailer
     * starts and folded 4 of those trailer bytes into what it called
     * payload, inflating 28 real samples into 30. The count here is
     * anchored to the same declared-length field this app already
     * uses everywhere else to find frame boundaries, so it should be
     * trusted over that "30" figure.
     * ------------------------------------------------------------------
     */
    private void decodeWaveform88(byte[] v) {

        if (v.length != 88) {
            line("*** decodeWaveform88 called with len=" + v.length +
                    " (expected 88) - skipping ***");
            return;
        }

        int subId = v[11] & 0xff;

        byte[] field5 = Arrays.copyOfRange(v, 12, 17);
        byte[] sessionTag = Arrays.copyOfRange(v, 17, 21);
        byte[] channelTag = Arrays.copyOfRange(v, 21, 23);

        long offsetCounter = (v[23] & 0xffL)
                | ((v[24] & 0xffL) << 8)
                | ((v[25] & 0xffL) << 16)
                | ((v[26] & 0xffL) << 24);

        /*
         * 29 Sep 2026: a record holds 24 samples (offsets 27-74), then a
         * 4 x int16 trailer (75-82, not samples: two of the four are constant)
         * and one zero byte at 83. Reading 28 samples put the trailer into the
         * waveform as a fake spike every 28th sample.
         */
        int[] samples = new int[24];

        for (int i = 0; i < 24; i++) {

            int lo = v[27 + i * 2] & 0xff;
            int hi = v[28 + i * 2];              // signed on purpose

            samples[i] = (hi << 8) | lo;
        }

        int[] trailer = new int[4];
        for (int i = 0; i < 4; i++) {
            trailer[i] = (short) ((v[75 + i * 2] & 0xff) | (v[76 + i * 2] << 8));
        }
        final long seq32 = u32leAt(v, 11);

        int trailingByte = v[83] & 0xff;

        int min = samples[0];
        int max = samples[0];
        long sum = 0;

        for (int s : samples) {
            if (s < min) min = s;
            if (s > max) max = s;
            sum += s;
        }

        double mean = sum / 24.0;

        line(String.format(Locale.US,
                "WAVEFORM-88 subId=%d offset=%d min=%d max=%d pp=%d " +
                        "mean=%.1f trailByte=0x%02X",
                subId, offsetCounter, min, max, max - min, mean,
                trailingByte));

        StringBuilder sampleStr = new StringBuilder();

        for (int i = 0; i < samples.length; i++) {
            if (i > 0) {
                sampleStr.append(',');
            }
            sampleStr.append(samples[i]);
        }

        logRaw("WAVEFORM88 subId=" + subId +
                " field5=" + Protocol.hex(field5) +
                " session=" + Protocol.hex(sessionTag) +
                " channel=" + Protocol.hex(channelTag) +
                " offset=" + offsetCounter +
                " trailByte=0x" + String.format("%02X", trailingByte) +
                " trailer=" + trailer[0] + "," + trailer[1] + "," + trailer[2] + "," + trailer[3] +
                " samples=" + sampleStr.toString());

        // keyed by the full sequence number (not its low byte) so blocks stay in
        // time order across the 255 -> 0 wrap
        recordWaveformSample((int) seq32, samples);
    }

    /*
     * ------------------------------------------------------------------
     * Dedicated decoder for the 188-byte historical record shape,
     * same envelope (type=0x2F cmd=0x80) as R22 and waveform-88, only
     * the length and internal layout differ again.
     *
     * These boundaries are no longer a single-sample guess - they're
     * derived from a per-byte variance scan across 81 genuinely
     * distinct real records collected over many sessions: every byte
     * from 12-25 stays low-cardinality (structural) across all 81,
     * while every byte from 26-175 is high-cardinality (real signal)
     * without exception. An earlier pass got this wrong twice - once
     * assuming samples started at byte 12 (based on the 88-byte
     * shape's layout, which doesn't transfer), then again assuming
     * byte 27-182/86 samples (based on a single record, which turned
     * out to include contaminated header bytes at the front). This
     * boundary is the first one checked against a large sample rather
     * than one or two records.
     *
     *   bytes  0- 7   frame header (AA 01 [declLen LE] 00 01 [crc16])
     *   byte   8      type  (0x2F)
     *   byte   9      seq   (shared BLE-layer counter, not type-specific)
     *   byte  10      cmd   (0x80)
     *   byte  11      sub-id - climbs across a pull, not bounded 0-9
     *   bytes 12-25   14 bytes, low-cardinality across all 81 distinct
     *                 records seen - structural/header, undecoded
     *                 beyond that
     *   bytes 26-175  150 bytes = 75 x int16 LE - THE REAL SAMPLES,
     *                 confirmed high-cardinality across every one of
     *                 the 81 distinct records
     *   bytes 176-178 3 bytes, real but small-range (0-15ish) values
     *                 that vary per record - clearly NOT samples (far
     *                 too narrow a range vs. the sample region), some
     *                 kind of separate counter/flag field, meaning
     *                 undecoded
     *   byte  179     constant 0 across all 81 records
     *   byte  180     variable but on its own distinct small scale -
     *                 undecoded
     *   bytes 181-183 constant 0 across all 81 records
     *   bytes 184-187 CRC32 trailer (confirmed high-cardinality, as a
     *                 real checksum over varying content should be)
     *
     * The candidate 3-way segment split from before still holds up
     * against this corrected boundary (25 samples each) - each third
     * keeps a consistent relative ordering and drifts smoothly across
     * records, still consistent with a multi-channel signal - but it
     * remains a candidate grouping, not a confirmed channel layout.
     * ------------------------------------------------------------------
     */
    private void decodeWaveform188(byte[] v) {

        if (v.length != 188) {
            line("*** decodeWaveform188 called with len=" + v.length +
                    " (expected 188) - skipping ***");
            return;
        }

        String rawHex = Protocol.hex(v);

        if (!seenWaveform188RawHex.add(rawHex)) {
            // exact duplicate retransmission - already recorded
            return;
        }

        int subId = v[11] & 0xff;

        int[] samples = new int[75];

        for (int i = 0; i < 75; i++) {

            int lo = v[26 + i * 2] & 0xff;
            int hi = v[27 + i * 2];              // signed on purpose

            samples[i] = (hi << 8) | lo;
        }

        byte[] smallField = Arrays.copyOfRange(v, 176, 179);
        int byte180 = v[180] & 0xff;

        updateByte180Display(byte180);

        int min = samples[0];
        int max = samples[0];
        long sum = 0;

        for (int s : samples) {
            if (s < min) min = s;
            if (s > max) max = s;
            sum += s;
        }

        double mean = sum / 75.0;

        // candidate 3-way split (25 each) - still a candidate grouping,
        // now checked against the corrected boundary
        int third = 25;
        double[] segMeans = new double[3];

        for (int seg = 0; seg < 3; seg++) {

            int start = seg * third;
            int end = (seg == 2) ? samples.length : start + third;

            long segSum = 0;
            for (int i = start; i < end; i++) {
                segSum += samples[i];
            }

            segMeans[seg] = segSum / (double) (end - start);
        }

        line(String.format(Locale.US,
                "WAVEFORM-188 subId=%d min=%d max=%d pp=%d mean=%.1f " +
                        "candidateSegMeans(3x25)=[%.1f, %.1f, %.1f] " +
                        "smallField=%s byte180=%d",
                subId, min, max, max - min, mean,
                segMeans[0], segMeans[1], segMeans[2],
                Protocol.hex(smallField), byte180));

        StringBuilder sampleStr = new StringBuilder();

        for (int i = 0; i < samples.length; i++) {
            if (i > 0) {
                sampleStr.append(',');
            }
            sampleStr.append(samples[i]);
        }

        logRaw("WAVEFORM188 subId=" + subId +
                " smallField=" + Protocol.hex(smallField) +
                " byte180=" + byte180 +
                " samples=" + sampleStr.toString());

        waveform188Records.add(new Waveform188Record(subId, samples));
    }

    private void saveReconstructedWaveform188() {

        if (waveform188Records.isEmpty()) {

            line("(no waveform-188 records captured this pull - " +
                    "nothing to reconstruct)");

            return;
        }

        // 0.39.0: off by default (nothing reads these files); Settings switch "Write reconstructed_waveform files (old pulse-packet rebuild)"
        if (!getSharedPreferences("labrador_ecg_control", MODE_PRIVATE).getBoolean("write_reconstructed", false)) return;

        java.io.File dir = getExternalFilesDir(null);

        if (dir == null) {
            line("ERROR: external files directory unavailable for " +
                    "waveform-188 reconstruction");
            return;
        }

        long stamp = System.currentTimeMillis() / 1000L;

        java.io.File out = new java.io.File(
                dir, "reconstructed_waveform188_" + stamp + ".csv");

        try (java.io.FileWriter fw = new java.io.FileWriter(out)) {

            /*
             * Explicit disclaimer line, so this file can never be
             * mistaken for R22, ADC, or ECG data by any tool or
             * person reading it later - a real confusion that
             * happened once already (an external tool relabeled this
             * exact data "R22 Channel 1 raw ADC"). This is the
             * waveform-188 historical record's confirmed real,
             * high-cardinality signal region (byte offset 26-175,
             * 75 x int16 LE per record) - genuine, non-garbage
             * signal, but its physiological meaning (if any) remains
             * UNIDENTIFIED. Not confirmed as accelerometer, PPG, or
             * ECG. Not the 124-byte R22 record's field113 either.
             */
            fw.write("# WAVEFORM-188 - confirmed real signal, " +
                    "UNIDENTIFIED meaning. NOT R22. NOT ADC. NOT " +
                    "confirmed ECG. Do not relabel without checking " +
                    "this file's own source comments first.\n");

            fw.write("recordIndex,subId,sampleIndexInRecord,flatIndex," +
                    "value\n");

            int flatIndex = 0;

            for (int r = 0; r < waveform188Records.size(); r++) {

                Waveform188Record rec = waveform188Records.get(r);

                for (int s = 0; s < rec.samples.length; s++) {

                    fw.write(r + "," + rec.subId + "," + s + "," +
                            flatIndex + "," + rec.samples[s] + "\n");

                    flatIndex++;
                }
            }

            line("*** RECONSTRUCTED WAVEFORM-188 SAVED: " +
                    waveform188Records.size() + " record(s), " +
                    flatIndex + " total samples ***");

            line(out.getAbsolutePath());

            logRaw("WAVEFORM188_RECONSTRUCTED records=" +
                    waveform188Records.size() +
                    " samples=" + flatIndex +
                    " path=" + out.getAbsolutePath());

        } catch (Exception e) {

            line("WAVEFORM188 RECONSTRUCTION SAVE ERROR: " + e);
        }
    }

    /*
     * ------------------------------------------------------------------
     * Dedicated decoder for the type=0x31 cmd=0x02 status frame first
     * seen this session - arrives only AFTER the real historical burst
     * has finished, not interleaved with it, so it looks like a
     * trailing status/heartbeat rather than a mid-transfer flow
     * control cursor. 36 bytes total; byte 11 (within a fixed 21-byte
     * payload starting at byte 11) climbs slowly across the 5 samples
     * captured so far (15,17,20,22,25); bytes 15-16 also move but do
     * NOT progress monotonically (16056, 29163, 13107, 29491, 13107 -
     * oscillating/repeating, not a second counter); everything from
     * byte 17 onward has been a constant 15-byte tail in every sample
     * seen. No ASCII content anywhere in this frame, so it's not
     * something extractCursorFromDebugText() would ever match (that
     * looks for "Trim:" text inside type=0x32 frames specifically).
     * Only 5 real samples exist so far (one capture, cut short by a
     * manual stop) - not enough to say what byte 11 or the
     * oscillating field actually track. This just logs every field
     * cleanly so a longer capture has something to compare against.
     * ------------------------------------------------------------------
     */
    private void decodeStatusFrame31(byte[] v) {

        /*
         * Deliberately does NOT reset pullIdleCycles here anymore.
         * A larger capture showed these arrive roughly every ~4s
         * continuously throughout a pull, independent of whether new
         * history is still coming in - they kept firing even during
         * long stretches with no new HIST_BURST frames. Counting them
         * as "history still active" would mean the idle/drained
         * detector could never fire as long as these pings continue,
         * which defeats its purpose. Idle time is now tracked purely
         * against real HIST_BURST activity - see handleHistoricalBurstFrame.
         */

        if (v.length != 36) {

            line("*** type=0x31 cmd=0x02 frame with unexpected " +
                    "length=" + v.length + " (expected 36) - " +
                    "dumping raw only ***");

            logRaw("STATUS31_UNEXPECTED_LENGTH len=" + v.length +
                    " raw=" + Protocol.hex(v));

            return;
        }

        int counter = v[11] & 0xff;

        int oscillating = (v[15] & 0xff) | ((v[16] & 0xff) << 8);

        byte[] tail = Arrays.copyOfRange(v, 17, 32);

        lastStatus31Counter = counter;
        lastStatus31Oscillating = oscillating;
        lastStatus31Tail = tail;

        line(String.format(Locale.US,
                "STATUS-31 counter=%d oscillating16=%d (0x%04X) " +
                        "tail=%s",
                counter, oscillating, oscillating, Protocol.hex(tail)));

        logRaw("STATUS31 counter=" + counter +
                " oscillating16=" + oscillating +
                " tail=" + Protocol.hex(tail) +
                " raw=" + Protocol.hex(v));
    }

    /*
     * Builds a CURSOR_ACK arg directly from the most recent STATUS31
     * frame's own fields (counter + oscillating16, little-endian, per
     * the same 8-byte cursor shape the real ack uses) instead of
     * lastKnownCursor's console-text-derived value. Tests the
     * hypothesis directly rather than just logging a correlation.
     */
    private void sendCursorAckFromStatus31Fields() {

        if (lastStatus31Counter == null) {
            line("NO STATUS31 FRAME SEEN YET - cannot build ack from " +
                    "its fields");
            return;
        }

        byte[] arg = new byte[9];
        arg[0] = 0x01;
        arg[1] = (byte) (lastStatus31Counter & 0xFF);
        arg[2] = (byte) (lastStatus31Oscillating & 0xFF);
        arg[3] = (byte) ((lastStatus31Oscillating >> 8) & 0xFF);
        System.arraycopy(lastStatus31Tail, 0, arg, 4, 5);

        line("*** CURSOR_ACK BUILT FROM STATUS31's OWN FIELDS - " +
                "counter=" + lastStatus31Counter + " oscillating16=" +
                lastStatus31Oscillating + " (testing external " +
                "hypothesis that this, not the console-text cursor, " +
                "is what advances the transfer) ***");
        logRaw("CURSOR_ACK_FROM_STATUS31_FIELDS counter=" +
                lastStatus31Counter + " oscillating16=" +
                lastStatus31Oscillating);

        sendPullAckGenerationChecked(0x17, arg,
                "CURSOR_ACK (built from STATUS31's own fields, " +
                        "experimental)",
                pullGeneration);
    }

    /*
     * ------------------------------------------------------------------
     * Waveform-88 block reconstruction - see field-declaration comment
     * above for the archiving rules.
     * ------------------------------------------------------------------
     */
    private void recordWaveformSample(int subId, int[] samples) {

        int[] existing = currentWaveformBlock.get(subId);

        if (existing != null && Arrays.equals(existing, samples)) {
            // exact duplicate retransmission - already have it
            return;
        }

        if (existing != null) {
            // subId reused with DIFFERENT content mid-block - a new
            // block has started; archive whatever we have first.
            archiveCurrentWaveformBlock();
        }

        currentWaveformBlock.put(subId, samples);

        if (currentWaveformBlock.size() == 10) {
            archiveCurrentWaveformBlock();
        }
    }

    private void archiveCurrentWaveformBlock() {

        if (currentWaveformBlock.isEmpty()) {
            return;
        }

        completedWaveformBlocks.add(new TreeMap<>(currentWaveformBlock));
        currentWaveformBlock.clear();
    }

    /*
     * Writes every completed (and any still-partial, now archived)
     * waveform block to a CSV, ordered by block then subId then
     * sample index - stitching the 24-sample sub-records into one
     * flat, continuous series per block, ready to plot.
     */
    private void saveReconstructedWaveform() {

        archiveCurrentWaveformBlock();

        if (completedWaveformBlocks.isEmpty()) {

            line("(no waveform-88 records captured this pull - " +
                    "nothing to reconstruct)");

            return;
        }

        // 0.39.0: off by default (nothing reads these files)
        if (!getSharedPreferences("labrador_ecg_control", MODE_PRIVATE).getBoolean("write_reconstructed", false)) return;

        java.io.File dir = getExternalFilesDir(null);

        if (dir == null) {
            line("ERROR: external files directory unavailable for " +
                    "waveform reconstruction");
            return;
        }

        long stamp = System.currentTimeMillis() / 1000L;

        waveformOutputFile = new java.io.File(
                dir, "reconstructed_waveform_" + stamp + ".csv");

        try (java.io.FileWriter fw =
                     new java.io.FileWriter(waveformOutputFile)) {

            fw.write("block,subId,sampleIndexInBlock,flatIndex,value\n");

            int flatIndex = 0;

            for (int b = 0; b < completedWaveformBlocks.size(); b++) {

                Map<Integer, int[]> block = completedWaveformBlocks.get(b);

                for (Map.Entry<Integer, int[]> e : block.entrySet()) {

                    int subId = e.getKey();
                    int[] samples = e.getValue();

                    for (int s = 0; s < samples.length; s++) {

                        fw.write(b + "," + subId + "," + s + "," +
                                flatIndex + "," + samples[s] + "\n");

                        flatIndex++;
                    }
                }
            }

            line("*** RECONSTRUCTED WAVEFORM SAVED: " +
                    completedWaveformBlocks.size() + " block(s), " +
                    flatIndex + " total samples ***");

            line(waveformOutputFile.getAbsolutePath());

            for (int b = 0; b < completedWaveformBlocks.size(); b++) {

                line("  block " + b + ": " +
                        completedWaveformBlocks.get(b).size() +
                        "/10 sub-records present");
            }

            logRaw("WAVEFORM_RECONSTRUCTED blocks=" +
                    completedWaveformBlocks.size() +
                    " samples=" + flatIndex +
                    " path=" + waveformOutputFile.getAbsolutePath());

        } catch (Exception e) {

            line("WAVEFORM RECONSTRUCTION SAVE ERROR: " + e);
        }
    }

    /*
     * ------------------------------------------------------------------
     * Waveform-88 / ECG control-comparison summary - persisted via
     * SharedPreferences so runs done on different days/launches still
     * accumulate into one running tally. Called once a pull finishes,
     * however it finishes (full completion or manual stop).
     * ------------------------------------------------------------------
     */
    private void recordPullOutcomeAndSummarize() {

        runSleepAnalysisAfterPull();
        runStoredEcgAnalysisIfPending();
        try { afterPull146(); } catch (Throwable t) { logRaw("CATCH_ERROR " + t); }      // 0.146.0 CATCH: A1 / A3 / A4 / A5 / B4 / B7 and GuidedTest.afterPull after every pull end

        // every pull end path comes through here: release keep-screen-on
        // unless the ECG screen still needs it
        runOnUiThread(() -> {
            if (!ecgScreenActive) {
                getWindow().clearFlags(android.view.WindowManager
                        .LayoutParams.FLAG_KEEP_SCREEN_ON);
            }
        });

        if (!histTypeCensus.isEmpty()) {
            line("*** THIS PULL, by hist_version / type: " + histTypeCensus +
                    "  (18=R18 124B, 22=R22 188B, 26=R26 88B, 16=R16 ECG " +
                    "1584B, 52=IMU stream, 49/56=chunk metadata) - HISTORY_END " +
                    "acks sent: " + historyEndsAcked + " ***");
            logRaw("HIST_CENSUS " + histTypeCensus +
                    " endsAcked=" + historyEndsAcked +
                    " starts=" + historyStartsSeen +
                    " autoContinues=" + historyAutoContinues +
                    " lastTrim=" + lastAckedTrim);
        }

        if (knownAuxR20ThisPull > 0 || knownAuxR21ThisPull > 0) {
            logRaw("KNOWN_AUX_RECORDS_THIS_PULL v20=" + knownAuxR20ThisPull + " v21=" + knownAuxR21ThisPull
                    + " (optical and motion banked beside the stored ECG; saved in the history file, not dumped here)");
        }

        if (!unknownRecordHistVersionTally.isEmpty()) {

            StringBuilder tallyStr = new StringBuilder();
            for (java.util.Map.Entry<Integer, Integer> e :
                    unknownRecordHistVersionTally.entrySet()) {
                if (tallyStr.length() > 0) tallyStr.append(", ");
                tallyStr.append("hist_version=").append(e.getKey())
                        .append(" x").append(e.getValue());
            }

            line("");
            line("*** UNRECOGNIZED RECORD TYPES THIS PULL: " +
                    tallyStr + " - check the log for any flagged as " +
                    "R24/R25/R26 above ***");

            logRaw("UNKNOWN_RECORD_TALLY_THIS_PULL " + tallyStr);
        }

        SharedPreferences prefs =
                getSharedPreferences(
                        "labrador_ecg_control", MODE_PRIVATE);

        String totalKey = ecgRanBeforeCurrentPull
                ? "pulls_with_ecg_total"
                : "pulls_no_ecg_total";

        String sawKey = ecgRanBeforeCurrentPull
                ? "pulls_with_ecg_saw_waveform88"
                : "pulls_no_ecg_saw_waveform88";

        int total = prefs.getInt(totalKey, 0) + 1;
        int saw = prefs.getInt(sawKey, 0) +
                (waveform88SeenThisPull > 0 ? 1 : 0);

        prefs.edit()
                .putInt(totalKey, total)
                .putInt(sawKey, saw)
                .apply();

        int noEcgTotal = prefs.getInt("pulls_no_ecg_total", 0);
        int noEcgSaw = prefs.getInt("pulls_no_ecg_saw_waveform88", 0);
        int withEcgTotal = prefs.getInt("pulls_with_ecg_total", 0);
        int withEcgSaw = prefs.getInt("pulls_with_ecg_saw_waveform88", 0);

        line("");
        line("*** WAVEFORM-88 / ECG CONTROL SUMMARY " +
                "(persists across app launches) ***");

        line("this pull: ECG ran first = " + ecgRanBeforeCurrentPull +
                " | waveform-88 frames seen = " + waveform88SeenThisPull +
                " | history drained = " + historyDrainedThisPull);

        line("ALL-TIME  no-ECG-first pulls:   " + noEcgSaw + "/" +
                noEcgTotal + " saw waveform-88");

        line("ALL-TIME  ECG-first pulls:      " + withEcgSaw + "/" +
                withEcgTotal + " saw waveform-88");

        logRaw("WAVEFORM88_CONTROL_SUMMARY " +
                "this_pull_ecg_first=" + ecgRanBeforeCurrentPull +
                " this_pull_seen=" + waveform88SeenThisPull +
                " history_drained=" + historyDrainedThisPull +
                " all_no_ecg=" + noEcgSaw + "/" + noEcgTotal +
                " all_with_ecg=" + withEcgSaw + "/" + withEcgTotal);
    }

    private void startRealHistoricalPull() { startRealHistoricalPull(false); }

    /** [skipClock] true = the near-live tail during an ECG reading: no SET_CLOCK (a clock step mid-reading coincided with a
     *  jittery strap timeline on 21 Oct 20:31) and no GET_CLOCK. Everything else is the normal pull. */
    private void startRealHistoricalPull(final boolean skipClock) {

        if (gatt == null || cmdWrite == null) {
            line("NOT CONNECTED - cannot pull");
            return;
        }

        if (pullAckActive) {
            line("PULL ALREADY IN PROGRESS - ignoring duplicate " +
                    "start (tap STOP PULL ACK LOOP first if you " +
                    "want to restart)");
            return;
        }

        historicalFragments.clear();
        historicalTotalBytes = 0;
        historicalBinaryFile = null;
        lastKnownCursor = null;

        currentWaveformBlock.clear();
        completedWaveformBlocks.clear();
        waveformOutputFile = null;
        seenWaveform188RawHex.clear();
        waveform188Records.clear();
        pullIdleCycles = 0;
        historyDrainedThisPull = false;
        field113History.clear();
        byte180History.clear();

        ecgRanBeforeCurrentPull = ecgEverRunThisConnection;
        waveform88SeenThisPull = 0;
        unknownRecordHistVersionTally.clear();
        knownAuxR20ThisPull = 0; knownAuxR21ThisPull = 0;

        realEndAckMode = false;
        puffinMetadataSeenThisPull = false;
        historicalSaveFailedThisPull = false;
        loggedBlindAckFallback = false;
        pullStartMs = System.currentTimeMillis();
        historyEndsAcked = 0;
        historyStartsSeen = 0;
        historyAutoContinues = 0;
        endsAckedSinceKick = 0;
        lastAckedTrim = -1L;
        lastAckedEndHex = "";
        lastAckedEndMs = 0L;
        histTypeCensus.clear();
        reasmBuf = null;
        synchronized (this) { sleepN = 0; }
        if (!pendingEcgStoredAnalysis) {
            synchronized (pulledR16) { pulledR16.clear(); pulledAux.clear(); }
        }

        line("");
        line("*** REAL HISTORICAL PULL: SET_CLOCK -> GET_CLOCK -> " +
                "GET_DATA_RANGE -> SEND_HISTORICAL_DATA (ECG ran " +
                "first this connection = " + ecgRanBeforeCurrentPull +
                ") ***");
        logRaw("REAL_PULL_BEGIN");

        // keep the phone awake while history drains (can take a while)
        runOnUiThread(() -> getWindow().addFlags(
                android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON));

        // 0.50.0 stale-stream guard (decode log 140.3, 141.5): once per connection, with no reading running and the live IMU test switch OFF, tell the strap to stop any raw / IMU stream an earlier test left on (106 [01 00], then 82 [01]).
        try {
            if (!imuGuardDone && !ecgSessionRunning && !QuietPhone.imuWanted(getSharedPreferences("labrador_ecg_control", MODE_PRIVATE))) {
                imuGuardDone = true;
                sendPuffinPayload(106, new byte[] { 1, 0 }, "TOGGLE_IMU_MODE_OFF [GUARD]");
                mainH.postDelayed(() -> { try { if (!ecgSessionRunning) sendPuffinPayload(82, new byte[] { 1 }, "STOP_RAW_DATA [GUARD]"); } catch (Throwable ignored) { } }, 400);
            }
        } catch (Throwable ignored) { }
        if (!skipClock) {
            sendRealSetClock();
            sendZeroArg(0x0B, "GET_CLOCK");
        }
        sendZeroArg(0x22, "GET_DATA_RANGE");
        sendZeroArg(0x16, "SEND_HISTORICAL_DATA");

        pullAckActive = true;
        lastPullStepMs = lastHistRxMs = System.currentTimeMillis();   // 0.26.0
        pullAckCounter = 0;
        pullGeneration++;

        final int myGeneration = pullGeneration;

        mainH.postDelayed(
                () -> runPullAckStep(myGeneration), 350);
    }

    private void stopPullAckLoop() {

        if (!pullAckActive) {
            // FIXED 27 Sep: pressing STOP after a pull had already finished
            // re-ran the summary (census, sleep analysis) a second time.
            line("(no pull running - nothing to stop)");
            return;
        }
        pullAckActive = false;
        pullGeneration++;

        line("*** PULL ACK LOOP STOPPED (manual - history NOT " +
                "confirmed drained) - " + historicalFragments.size() +
                " burst frames, " + historicalTotalBytes +
                " bytes captured ***");

        logRaw("PULL_ACK_STOPPED frames=" + historicalFragments.size() +
                " bytes=" + historicalTotalBytes);

        recordPullOutcomeAndSummarize();
        saveReconstructedWaveform();
        saveReconstructedWaveform188();
    }

    /*
     * generation guards against ANY stray duplicate callback ever
     * running concurrently with a newer (or stopped) pull, no
     * matter what causes the duplicate - a double-tap, a Doze/
     * battery-optimisation quirk, or anything else. Once
     * pullGeneration no longer matches what this specific chain
     * was stamped with, it silently stops - it cannot un-stop
     * itself or race with a fresher chain.
     *
     * Corrected per judes.club's primary-source writeup: the real
     * ack echoes the strap's own 8-byte progress cursor verbatim,
     * with a fixed b3=0x01 marker - not a blind local counter in a
     * 1-byte arg, which is what this sent before. Falls back to the
     * old counter-based send ONLY if no real cursor has been
     * captured yet (e.g. right at the very start, before any debug-
     * text status line has arrived), so the loop still does
     * something reasonable before real cursor data exists.
     */
    /*
     * Fixes a real bug: the generation guard in runPullAckStep() only
     * checked pullAckActive/pullGeneration at SCHEDULING time, not at
     * the moment a queued write actually reaches the front of the
     * shared BLE queue. If writes take longer than the 350ms gap
     * between acks (easy to happen while a large burst is also
     * arriving and being logged), a backlog of already-queued sends
     * builds up - and nothing stopped that backlog from draining out
     * one by one even after STOP was pressed, since enqueue()/
     * drainQueue() has no knowledge of pull-loop state at all.
     *
     * This re-checks the SAME guard condition again, right at actual
     * execution time inside the enqueued closure - if the pull was
     * stopped (or a newer pull started) while this was sitting in
     * the backlog, it's skipped rather than sent, and opDone() is
     * still called so the rest of the queue keeps draining normally.
     */
    private void sendPullAckGenerationChecked(
            int cmd,
            byte[] b3AndPayload,
            String name,
            int myGeneration) {

        if (refuseOpcode(cmd, "sendPullAckGenerationChecked")) return;      // 0.107.0

        if (gatt == null || cmdWrite == null) {
            return;
        }

        final int thisSeq = seq++;

        enqueue(() -> {

            if (!pullAckActive || myGeneration != pullGeneration) {

                line("(skipping stale queued " + name +
                        " - pull was stopped/restarted before " +
                        "this reached the front of the queue)");

                opDone();
                return;
            }

            byte[] f = buildManualFrame(
                    0x23, thisSeq, cmd, b3AndPayload);

            if (gateRefuses(f, name)) { opDone(); return; }      // 0.146.0 SENDGATE: F1, the one gate before the write (FIX146: decided before the TX lines; a refusal logs SENDGATE only) (sendPullAckGenerationChecked)
            logRaw("TX (manual) name=" + name +
                    " cmd=0x" + String.format("%02X", cmd) +
                    " seq=0x" + String.format("%02X",
                            thisSeq & 0xff) +
                    " raw=" + Protocol.hex(f));

            line("");
            line("TX " + name + " (manual frame)");
            line("TX CMD =0x" + String.format("%02X", cmd));
            line("TX SEQ =0x" + String.format("%02X",
                    thisSeq & 0xff));
            line("TX LEN =" + f.length);
            line("TX RAW =" + Protocol.hex(f));

            cmdWrite.setWriteType(
                    BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT);
            cmdWrite.setValue(f);

            if (!gatt.writeCharacteristic(cmdWrite)) {
                line("writeCharacteristic() rejected (" + name + ")");
                opDone();
            }
        });
    }

    private void runPullAckStep(int myGeneration) {

        if (!pullAckActive || myGeneration != pullGeneration) {
            return;
        }
        lastPullStepMs = System.currentTimeMillis();   // 0.26.0: watchdog heartbeat

        boolean allowBlindAck = !realEndAckMode &&
                !puffinMetadataSeenThisPull &&
                System.currentTimeMillis() - pullStartMs >
                        BLIND_ACK_FALLBACK_AFTER_MS;

        if (!allowBlindAck) {

            // Real HISTORY_END acks drive the offload (or we are still in
            // the first 15 s waiting for the strap's own metadata). No
            // blind acks - they are the likely reason the strap kept
            // restarting the same chunk. The loop keeps running only to
            // detect when the strap goes quiet.

        } else if (lastKnownCursor != null) {

            if (!loggedBlindAckFallback) {
                loggedBlindAckFallback = true;
                line("(no HISTORY_END metadata in 15s - falling back to " +
                        "the legacy blind ack)");
                logRaw("BLIND_ACK_FALLBACK engaged");
            }

            byte[] b3AndCursor = new byte[9];
            b3AndCursor[0] = 0x01;
            System.arraycopy(lastKnownCursor, 0, b3AndCursor, 1, 8);

            logRaw("CURSOR_ACK_CORRELATION sendingCursor=" +
                    Protocol.hex(lastKnownCursor) +
                    " lastStatus31Counter=" + lastStatus31Counter +
                    " lastStatus31Oscillating=" +
                    lastStatus31Oscillating);

            sendPullAckGenerationChecked(0x17, b3AndCursor,
                    "CURSOR_ACK (real, echoing captured Trim value)",
                    myGeneration);

        } else {

            if (!loggedBlindAckFallback) {
                loggedBlindAckFallback = true;
                line("(no HISTORY_END metadata in 15s - falling back to " +
                        "the legacy blind ack)");
                logRaw("BLIND_ACK_FALLBACK engaged");
            }

            line("(no real cursor captured yet - falling back to " +
                    "counter-based ack for this cycle)");

            byte[] counterArg = { (byte) (pullAckCounter & 0xFF) };

            sendPullAckGenerationChecked(0x17, counterArg,
                    "FALLBACK_COUNTER_ACK", myGeneration);
        }

        pullAckCounter++;
        pullIdleCycles++;

        /*
         * Idle watchdog re-kick (NOOP: 60 s idle, then re-send
         * SEND_HISTORICAL_DATA if the trim advanced this pass, capped).
         * On 26 Sep the strap paused after 81 acked chunks with no
         * HISTORY_COMPLETE - NOOP treats that as normal and re-kicks.
         */
        if (realEndAckMode && pullIdleCycles == HISTORY_IDLE_REKICK_CYCLES) {
            if (endsAckedSinceKick > 0 && lastAckedTrim != 0xFFFFFFFFL &&
                    historyAutoContinues < maxAutoContinues()) {
                historyAutoContinues++;
                line("Strap quiet for 60 s after " + endsAckedSinceKick +
                        " acked chunk(s) - re-requesting history (" +
                        historyAutoContinues + "/" +
                        MAX_HISTORY_AUTO_CONTINUES + ")");
                logRaw("HISTORY_IDLE_REKICK n=" + historyAutoContinues +
                        " endsSinceKick=" + endsAckedSinceKick +
                        " lastTrim=" + lastAckedTrim);
                endsAckedSinceKick = 0;
                pullIdleCycles = 0;
                sendZeroArg(0x16, "SEND_HISTORICAL_DATA (idle re-kick)");
            } else {
                logRaw("HISTORY_IDLE_NO_REKICK endsSinceKick=" +
                        endsAckedSinceKick + " autoContinues=" +
                        historyAutoContinues);
            }
        }

        /*
         * No fixed cycle cap anymore - see the field-declaration
         * comment above for why. Idle stop is the real condition;
         * the safety limit is a runaway guard only.
         */
        if (pullIdleCycles >= IDLE_CYCLE_LIMIT) {

            pullAckActive = false;
            historyDrainedThisPull = true;

            line("*** HISTORY DRAINED - no new burst frames for " +
                    IDLE_CYCLE_LIMIT + " cycles (~" +
                    (IDLE_CYCLE_LIMIT * 350 / 1000) + "s), even if " +
                    "status-31 pings kept arriving in that window - " +
                    historicalFragments.size() + " burst frames, " +
                    historicalTotalBytes + " bytes captured ***");

            logRaw("HISTORY_DRAINED frames=" +
                    historicalFragments.size() +
                    " bytes=" + historicalTotalBytes);

            recordPullOutcomeAndSummarize();
            saveReconstructedWaveform();
            saveReconstructedWaveform188();

            return;
        }

        if (pullAckCounter > SAFETY_CYCLE_LIMIT) {

            pullAckActive = false;

            line("*** PULL ACK LOOP SAFETY-STOPPED at " +
                    SAFETY_CYCLE_LIMIT + " cycles (runaway guard, " +
                    "not a real limit - history NOT confirmed drained) " +
                    "- " + historicalFragments.size() +
                    " burst frames, " + historicalTotalBytes +
                    " bytes captured ***");

            logRaw("PULL_ACK_SAFETY_STOP frames=" +
                    historicalFragments.size() +
                    " bytes=" + historicalTotalBytes);

            recordPullOutcomeAndSummarize();
            saveReconstructedWaveform();
            saveReconstructedWaveform188();

            return;
        }

        mainH.postDelayed(
                () -> runPullAckStep(myGeneration), 350);
    }

    /*
     * ------------------------------------------------------------------
     * WHOOP 5/MG "R22" deep-data unlock - confirmed byte-exact from
     * judes.club's primary-source writeup ("Cracking the WHOOP 5.0
     * over Bluetooth"), the same source NOOP's own docs cite. Real
     * confirmed sequence: GET_HELLO, GET_ADVERTISING_NAME, then 15x
     * SET_CONFIG writes (one per flag). No cmd=0x73 step exists in
     * this primary source - an earlier guess at one has been removed.
     *
     * GET_HELLO, GET_ADVERTISING_NAME, and SET_CONFIG all use a FIXED
     * b3=0x01 marker byte (not length-based) - see buildManualFrame()
     * above. Our existing CLIENT_HELLO handshake already produces the
     * same 0x91 identity replies GET_HELLO would, so it isn't
     * duplicated here.
     *
     * SET_CONFIG (cmd=0x78) body: flag name as ASCII, NUL-padded to
     * 32 bytes, then a 1-byte ASCII value ('1'/'2'), then 7 zero
     * bytes - 40 bytes total, sent as b3(0x01) + that 40-byte body.
     *
     * CRITICAL: confirmed on-wrist gated - the strap must be
     * genuinely worn, not just BLE-connected, for the r22 stream to
     * flow at all.
     *
     * We have ~10 of the real 15 flag names (the primary source
     * lists these and says "a handful more" beyond them) - sent
     * with all we have rather than waiting for full certainty.
     * ------------------------------------------------------------------
     */

    private static final int R22_FLAG_NAME_FIELD_LEN = 32;

    /*
     * CORRECTED against a real, complete 16-key enumeration (#761,
     * vishk23, real WHOOP 5 MG WS50_r03, via START_FF_KEY_EXCHANGE
     * 117 + SEND_NEXT_FF 118). We had only 10 of these 16 - missing
     * v4, disable_pip_r26_packets, wear_detect_bias, ir_hw_switching,
     * dorset_inhibit_wpt, and enable_sig12 entirely. This is now the
     * complete, confirmed list - no more, no less, per that real
     * hardware enumeration (which the strap's own count=16 confirms
     * is exhaustive, not a guess).
     */
    private static final String[] R22_FLAGS = {
        "enable_r22_packets",
        "enable_r22_v2_packets",
        "enable_r22_v3_packets",
        "enable_r22_v4_packets",
        "enable_r22_v5_packets",
        "enable_r22_v6_packets",
        "enable_r22_v8_packets",
        "make_hrfm_visible",
        "disable_pip_r26_packets",
        "wear_detect_bias",
        "hr_ch_switching",
        "ir_hw_switching",
        "enable_passive_strap_fit_gen5",
        "enable_sig11_during_sleep",
        "dorset_inhibit_wpt",
        "enable_sig12",
    };

    /*
     * CORRECTED per-flag values, confirmed from real HCI captures of
     * the ACTUAL OFFICIAL WHOOP APP itself - not a guess, not an
     * enumeration, the real app's own captured traffic. Two captures:
     * #103 (digitalerdude, history sync) established the baseline,
     * and #522 (a later, more specific live-workout capture) caught
     * and corrected a transcription error in #103's own read of
     * enable_sig12. We had been sending '1' for every flag this
     * entire investigation; the real app sends '2' for thirteen of
     * them, and '1' for three: enable_r22_v4_packets,
     * enable_passive_strap_fit_gen5, and enable_sig12 (corrected by
     * #522 from an earlier, wrong '2' - the more specific capture
     * wins over the first one where they conflict).
     */
    private char r22ValueFor(String flag) {
        if (flag.equals("enable_r22_v4_packets") ||
                flag.equals("enable_passive_strap_fit_gen5") ||
                flag.equals("enable_sig12")) {
            return '1';
        }
        return '2';
    }

    /*
     * ------------------------------------------------------------------
     * Speculative ECG-specific flag names - none of these are confirmed
     * to exist. They're built by pattern-matching the naming convention
     * of the confirmed real R22_FLAGS above (enable_<feature>_packets,
     * make_<feature>_visible, <feature>_ch_switching, enable_sig<N>_
     * during_<state>), substituting ecg/afib/heart_screener wherever
     * r22/hrfm/hr appeared. Sent via the same real SET_CONFIG mechanism
     * (cmd=0x78) already confirmed to work for the real R22 flags, with
     * a GET_DEVICE_CONFIG_VALUE read-back after each so a genuine
     * difference (versus every other guess coming back identical/
     * refused) would actually be visible in the log.
     * ------------------------------------------------------------------
     */
    private static final String[] ECG_FLAG_GUESSES = {
        "enable_ecg_packets",
        "enable_ecg_v1_packets",
        "enable_ecg_v2_packets",
        "enable_ecg_raw_data",
        "enable_ecg_stream",
        "enable_realtime_ecg",
        "enable_ecg_recording",
        "make_ecg_visible",
        "ecg_ch_switching",
        "enable_heart_screener",
        "heart_screener_enable",
        "enable_afib_detection",
        "afib_detection_enable",
        "enable_lead_on_detection",
        "enable_clasp_contact",
        "enable_two_lead_ecg",
        "enable_sig12_during_ecg",
    };

    /*
     * ------------------------------------------------------------------
     * Sweeps the safe, non-destructive opcodes immediately neighboring
     * the known ECG cluster (123/124/125/139), on the hypothesis that
     * firmware 50.40.1.0 may have remapped or dropped these opcodes
     * from its dispatcher entirely rather than keeping them mapped and
     * gating the feature behind them - which would produce exactly our
     * symptom (zero COMMAND_RESPONSE, not a SUCCESS-then-silence) where
     * every other reported case in #891 gets a real SUCCESS ack.
     * Opcode remapping between firmware generations on this platform
     * is independently confirmed real (docs/PROTOCOL.md: SET_CLOCK/
     * GET_CLOCK/GET_HELLO sit at different numbers on MAVERICK vs the
     * 4.0). Deliberately excludes the confirmed-destructive opcodes
     * (25 FORCE_TRIM, 32 POWER_CYCLE_STRAP, 36/37/38 firmware, 45
     * ENTER_BLE_DFU, 99, 142/143/144) and everything already tested
     * (119/120/121/123/124/125/139).
     * ------------------------------------------------------------------
     */
    private static final int[] NEIGHBORING_OPCODES_TO_SWEEP = {
        122, 126, 127, 128, 129, 130, 131, 132, 133,
        134, 135, 136, 137, 138, 140, 141,
    };

    /*
     * ------------------------------------------------------------------
     * Extends the neighboring-opcode sweep into the high-140s/150s -
     * motivated directly by confirming cmd=145 is GET_HELLO's reply
     * (the CLIENT_HELLO ack we've seen since the start of this whole
     * investigation) and by the #891 thread's own docs/PROTOCOL.md
     * excerpt: this exact MAVERICK/5-MG firmware family remaps
     * SET_CLOCK->146, GET_CLOCK->147, GET_HELLO->145 - a confirmed,
     * real example of this firmware clustering remapped commands
     * right above where the first sweep stopped (141). If ECG moved
     * anywhere, this is a far more motivated place to look than
     * blind guessing.
     *
     * Genuinely less-charted territory than the first sweep - we only
     * know 142/143/144 are destructive, nothing confirms 148+ is
     * safe the way 122-141 mostly was. Kept to the gentle arg=1
     * convention throughout, same as every known-safe toggle, and
     * capped at 160 rather than sweeping further blind.
     * ------------------------------------------------------------------
     */
    private static final int[] HIGH_RANGE_OPCODES_TO_SWEEP = {
        148, 149, 150, 151, 152, 153, 154, 155,
        156, 157, 158, 159, 160,
    };

    private void sweepHighRangeOpcodes() {

        if (gatt == null || cmdWrite == null) {
            line("NOT CONNECTED - cannot sweep high-range opcodes");
            return;
        }

        line("");
        line("*** SWEEPING " + HIGH_RANGE_OPCODES_TO_SWEEP.length +
                " OPCODES IN THE 148-160 RANGE - motivated by confirmed " +
                "clock-family remapping to 145/146/147 on this exact " +
                "firmware family. Less-charted than the first sweep - " +
                "watching closely ***");
        logRaw("HIGH_RANGE_OPCODE_SWEEP_BEGIN count=" +
                HIGH_RANGE_OPCODES_TO_SWEEP.length);

        for (int i = 0; i < HIGH_RANGE_OPCODES_TO_SWEEP.length; i++) {

            int cmd = HIGH_RANGE_OPCODES_TO_SWEEP[i];
            long delayMs = 600L * i;

            mainH.postDelayed(() -> {

                line("--- probing cmd=" + cmd + " (0x" +
                        String.format("%02X", cmd) + ") ---");

                send(cmd, 1, "HIGH_RANGE_OPCODE_PROBE_" + cmd);

            }, delayMs);
        }

        long afterMs = 600L * HIGH_RANGE_OPCODES_TO_SWEEP.length + 500;

        mainH.postDelayed(() ->
                logRaw("HIGH_RANGE_OPCODE_SWEEP_COMPLETE"), afterMs);
    }

    /*
     * ------------------------------------------------------------------
     * FEATURE-FLAG KEY-WALK ENUMERATION - opcodes 117/118, found via a
     * real merged PR (#917, "Separate the two enumeration terminators:
     * don't stop a key walk on validKey=0") and confirmed by a real,
     * complete enumeration on firmware 50.41.1.0 that found four
     * previously-unknown flag names (enable_r22_v9_packets,
     * enable_frizzle_burst_mode, ir_1x_enable, enable_rocky2) - keys
     * that could never have been found by guessing, only by walking.
     *
     * This is DISTINCT from the SET/GET_DEVICE_CONFIG_VALUE(119/121)
     * pair we already use for named-key read/write - 117/118 walk
     * EVERY valid key sequentially, without needing to know its name
     * in advance. Exact byte format is NOT confirmed from any source
     * we've read - only the opcode numbers and the "SEND_NEXT walk,
     * validKey terminator" concept are real. Implemented as a
     * reasonable first attempt (incrementing index argument, by
     * symmetry with how most other opcodes take a small integer arg)
     * - the actual reply format, if any, will reveal itself via the
     * generic COMMAND_RESPONSE catch already in place, the same way
     * we've reverse-engineered other things from real bytes rather
     * than guessing the decode up front.
     * ------------------------------------------------------------------
     */
    /*
     * ------------------------------------------------------------------
     * FEATURE-FLAG KEY-WALK - CORRECTED to match the real, confirmed
     * protocol from a merged PR (#917), not inference. Real examples
     * from that PR:
     *   START_FF_KEY_EXCHANGE(117) -> revision=1 count=2 raw=01 02 00
     *   SEND_NEXT_FF(118) -> index=0 validKey=true
     *       key="enable_r22_packets" raw=01 00 01 65 6e 61 62...
     *   SEND_NEXT_FF(118) -> index=255 validKey=false
     *       raw=01 ff 00 00 00 00 00  (end/empty marker)
     *
     * Two real corrections from our first attempt: 117 is called ONCE
     * to start the exchange, not repeated - and 118 is called
     * repeatedly with NO index argument at all, since the strap
     * tracks its own cursor internally between calls. Reply shape:
     * [const=0x01][index][validKey][key name ASCII if valid].
     *
     * Also newly confirmed: 115/116 is a SEPARATE, parallel walk pair
     * for the device-config namespace (the 119/121 family) - a whole
     * second enumerable space we didn't know existed until this PR.
     * ------------------------------------------------------------------
     */
    private void sendStartFfKeyExchange() {

        if (gatt == null || cmdWrite == null) {
            line("NOT CONNECTED");
            return;
        }

        final int thisSeq = seq++;

        enqueue(() -> {

            byte[] f = Protocol.labrador(0x23, 117, 1, thisSeq);

            if (gateRefuses(f, "START_FF_KEY_EXCHANGE")) { opDone(); return; }      // 0.146.0 SENDGATE: F1, the one gate before the write (FIX146: decided before the TX lines; a refusal logs SENDGATE only) (sendStartFfKeyExchange)
            logRaw("TX START_FF_KEY_EXCHANGE raw=" + Protocol.hex(f));
            line("TX START_FF_KEY_EXCHANGE (cmd=117, starts the walk - " +
                    "call once, then SEND_NEXT repeatedly)");

            cmdWrite.setWriteType(
                    BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT);
            cmdWrite.setValue(f);

            if (!gatt.writeCharacteristic(cmdWrite)) {
                line("writeCharacteristic() rejected " +
                        "(START_FF_KEY_EXCHANGE)");
                opDone();
            }
        });
    }

    private void sendNextFf() {

        if (gatt == null || cmdWrite == null) {
            line("NOT CONNECTED");
            return;
        }

        final int thisSeq = seq++;

        enqueue(() -> {

            byte[] f = Protocol.labrador(0x23, 118, 1, thisSeq);

            if (gateRefuses(f, "SEND_NEXT_FF")) { opDone(); return; }      // 0.146.0 SENDGATE: F1, the one gate before the write (FIX146: decided before the TX lines; a refusal logs SENDGATE only) (sendNextFf)
            logRaw("TX SEND_NEXT_FF raw=" + Protocol.hex(f));
            line("TX SEND_NEXT_FF (cmd=118, no index - strap tracks " +
                    "its own cursor)");

            cmdWrite.setWriteType(
                    BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT);
            cmdWrite.setValue(f);

            if (!gatt.writeCharacteristic(cmdWrite)) {
                line("writeCharacteristic() rejected (SEND_NEXT_FF)");
                opDone();
            }
        });
    }

    /*
     * Parallel walk for the DEVICE-CONFIG namespace (115/116) -
     * confirmed as a separate, real pair from the same #917 PR
     * ("namespace-parameterised... deviceConfigNamespace = 115/116").
     * Same reply shape as 117/118, different opcode pair.
     */
    private void sendStartDeviceConfigKeyExchange() {

        if (gatt == null || cmdWrite == null) {
            line("NOT CONNECTED");
            return;
        }

        final int thisSeq = seq++;

        enqueue(() -> {

            byte[] f = Protocol.labrador(0x23, 115, 1, thisSeq);

            if (gateRefuses(f, "START_DEVICE_CONFIG_KEY_EXCHANGE")) { opDone(); return; }      // 0.146.0 SENDGATE: F1, the one gate before the write (FIX146: decided before the TX lines; a refusal logs SENDGATE only) (sendStartDeviceConfigKeyExchange)
            logRaw("TX START_DEVICE_CONFIG_KEY_EXCHANGE raw=" +
                    Protocol.hex(f));
            line("TX START_DEVICE_CONFIG_KEY_EXCHANGE (cmd=115, " +
                    "starts the device-config namespace walk)");

            cmdWrite.setWriteType(
                    BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT);
            cmdWrite.setValue(f);

            if (!gatt.writeCharacteristic(cmdWrite)) {
                line("writeCharacteristic() rejected " +
                        "(START_DEVICE_CONFIG_KEY_EXCHANGE)");
                opDone();
            }
        });
    }

    private void sendNextDeviceConfig() {

        if (gatt == null || cmdWrite == null) {
            line("NOT CONNECTED");
            return;
        }

        final int thisSeq = seq++;

        enqueue(() -> {

            byte[] f = Protocol.labrador(0x23, 116, 1, thisSeq);

            if (gateRefuses(f, "SEND_NEXT_DEVICE_CONFIG")) { opDone(); return; }      // 0.146.0 SENDGATE: F1, the one gate before the write (FIX146: decided before the TX lines; a refusal logs SENDGATE only) (sendNextDeviceConfig)
            logRaw("TX SEND_NEXT_DEVICE_CONFIG raw=" + Protocol.hex(f));
            line("TX SEND_NEXT_DEVICE_CONFIG (cmd=116, no index)");

            cmdWrite.setWriteType(
                    BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT);
            cmdWrite.setValue(f);

            if (!gatt.writeCharacteristic(cmdWrite)) {
                line("writeCharacteristic() rejected " +
                        "(SEND_NEXT_DEVICE_CONFIG)");
                opDone();
            }
        });
    }

    private void sweepDeviceConfigKeyWalk() {

        if (gatt == null || cmdWrite == null) {
            line("NOT CONNECTED - cannot walk device-config keys");
            return;
        }

        line("");
        line("*** DEVICE-CONFIG KEY-WALK (cmd=115 once, then cmd=116 " +
                "repeatedly) - the second, parallel namespace from " +
                "#917. This is the same family enable_raw_data_w_ecg " +
                "lives in (119/121) ***");
        logRaw("DEVICE_CONFIG_KEY_WALK_BEGIN");

        sendStartDeviceConfigKeyExchange();

        int steps = 25;

        for (int i = 0; i < steps; i++) {

            int stepNum = i;
            long delayMs = 800L * (i + 1);

            mainH.postDelayed(() -> {
                line("--- SEND_NEXT_DEVICE_CONFIG step " + stepNum +
                        " ---");
                sendNextDeviceConfig();
            }, delayMs);
        }

        long afterMs = 800L * (steps + 1) + 500;

        mainH.postDelayed(() ->
                logRaw("DEVICE_CONFIG_KEY_WALK_COMPLETE"), afterMs);
    }

    private void sweepFeatureFlagKeyWalk() {

        if (gatt == null || cmdWrite == null) {
            line("NOT CONNECTED - cannot walk feature-flag keys");
            return;
        }

        line("");
        line("*** FEATURE-FLAG KEY-WALK (cmd=117 once, then cmd=118 " +
                "repeatedly) - real protocol confirmed from #917, not " +
                "inferred. Watching for real key names in the replies ***");
        logRaw("FEATURE_FLAG_KEY_WALK_BEGIN");

        sendStartFfKeyExchange();

        int steps = 25;

        for (int i = 0; i < steps; i++) {

            int stepNum = i;
            long delayMs = 800L * (i + 1);

            mainH.postDelayed(() -> {
                line("--- SEND_NEXT_FF step " + stepNum + " ---");
                sendNextFf();
            }, delayMs);
        }

        long afterMs = 800L * (steps + 1) + 500;

        mainH.postDelayed(() ->
                logRaw("FEATURE_FLAG_KEY_WALK_COMPLETE"), afterMs);
    }

    private void sweepNeighboringOpcodes() {

        if (gatt == null || cmdWrite == null) {
            line("NOT CONNECTED - cannot sweep neighboring opcodes");
            return;
        }

        line("");
        line("*** SWEEPING " + NEIGHBORING_OPCODES_TO_SWEEP.length +
                " SAFE NEIGHBORING OPCODES (destructive ones excluded) " +
                "- watching for ANY COMMAND_RESPONSE, in case the real " +
                "ECG opcodes moved on this firmware ***");
        logRaw("NEIGHBORING_OPCODE_SWEEP_BEGIN count=" +
                NEIGHBORING_OPCODES_TO_SWEEP.length);

        for (int i = 0; i < NEIGHBORING_OPCODES_TO_SWEEP.length; i++) {

            int cmd = NEIGHBORING_OPCODES_TO_SWEEP[i];
            long delayMs = 500L * i;

            mainH.postDelayed(() -> {

                line("--- probing cmd=" + cmd + " (0x" +
                        String.format("%02X", cmd) + ") ---");

                send(cmd, 1, "NEIGHBORING_OPCODE_PROBE_" + cmd);

            }, delayMs);
        }

        long afterMs = 500L * NEIGHBORING_OPCODES_TO_SWEEP.length + 500;

        mainH.postDelayed(() ->
                logRaw("NEIGHBORING_OPCODE_SWEEP_COMPLETE"), afterMs);
    }

    private void sweepEcgFlagGuesses() {

        if (gatt == null || cmdWrite == null) {
            line("NOT CONNECTED - cannot sweep ECG flag guesses");
            return;
        }

        line("");
        line("*** SWEEPING " + ECG_FLAG_GUESSES.length + " SPECULATIVE " +
                "ECG FLAG NAMES via the CONFIRMED-WORKING SET_CONFIG " +
                "mechanism (cmd 0x78) - the original version of this " +
                "sweep used SET_DEVICE_CONFIG_VALUE (cmd 0x77/0x79), " +
                "which we later proved never replies to ANYTHING, even " +
                "confirmed-real keys, making every prior run of this " +
                "sweep uninformative regardless of the guesses' " +
                "validity. Watching channel 0003 for a real echo this " +
                "time ***");
        logRaw("ECG_FLAG_GUESS_SWEEP_BEGIN count=" + ECG_FLAG_GUESSES.length);

        for (int i = 0; i < ECG_FLAG_GUESSES.length; i++) {

            String flag = ECG_FLAG_GUESSES[i];
            long delayMs = 400L * i;

            mainH.postDelayed(() -> {

                line("--- guess: \"" + flag + "\" ---");
                sendR22Flag(flag, '1');

            }, delayMs);
        }

        long afterMs = 400L * ECG_FLAG_GUESSES.length + 500;

        mainH.postDelayed(() ->
                logRaw("ECG_FLAG_GUESS_SWEEP_COMPLETE"), afterMs);
    }

    private byte[] buildR22FlagBody(String flagName, char asciiValue) {

        byte[] nameBytes = flagName.getBytes(
                java.nio.charset.StandardCharsets.US_ASCII);

        if (nameBytes.length > R22_FLAG_NAME_FIELD_LEN) {
            throw new IllegalArgumentException(
                    "flag name too long for 32-byte field: " + flagName);
        }

        byte[] body = new byte[40];

        System.arraycopy(nameBytes, 0, body, 0, nameBytes.length);
        /* remaining name-field bytes are already 0x00 */

        body[32] = (byte) asciiValue;
        /* body[33..39] are already 0x00 - the 7 trailing zero bytes */

        return body;
    }

    private void sendR22Flag(String flagName, char asciiValue) {

        sendR22Flag(flagName, asciiValue, null);
    }

    private void sendR22Flag(
            String flagName, char asciiValue, Runnable onWriteComplete) {

        byte[] body = buildR22FlagBody(flagName, asciiValue);

        byte[] b3AndBody = new byte[1 + body.length];
        b3AndBody[0] = 0x01;
        System.arraycopy(body, 0, b3AndBody, 1, body.length);

        sendManualCommand(0x78, b3AndBody,
                "SET_CONFIG flag=\"" + flagName + "\" value='" +
                        asciiValue + "'",
                onWriteComplete);
    }

    private void sendGetAdvertisingName() {
        sendManualCommand(0x8D, new byte[]{0x01}, "GET_ADVERTISING_NAME");
    }

    /*
     * ------------------------------------------------------------------
     * Tests whether enable_raw_data_w_ecg was sent through the wrong
     * command this whole time. It's been sent via SET_DEVICE_CONFIG_
     * VALUE (cmd 0x77) - a different, largely unresponsive command -
     * based on an assumption made before the real R22 flag mechanism
     * (SET_CONFIG, cmd 0x78) was ever confirmed. It shares the exact
     * naming convention of the 10 confirmed-real R22 flags
     * (enable_r22_packets, enable_passive_strap_fit_gen5, ...), all of
     * which get an immediate, confirmed echo reply through cmd 0x78 -
     * something 0x77 has never once produced for this key. This sends
     * it through the mechanism that actually works, at both '1' and
     * '2' (mirroring the confirmed start/restart split found for the
     * ECG generation command itself), watching specifically for the
     * same kind of echo the real flags get.
     * ------------------------------------------------------------------
     */
    private void testEcgGateViaRealFlagMechanism() {

        if (gatt == null || cmdWrite == null) {
            line("NOT CONNECTED - cannot test");
            return;
        }

        line("");
        line("*** TESTING enable_raw_data_w_ecg VIA THE REAL SET_CONFIG " +
                "MECHANISM (cmd 0x78), not SET_DEVICE_CONFIG_VALUE " +
                "(cmd 0x77) - watch channel 0003 for an echo ***");
        logRaw("ECG_GATE_VIA_REAL_FLAG_MECHANISM_BEGIN");

        sendR22Flag("enable_raw_data_w_ecg", '1');

        mainH.postDelayed(() ->
                sendR22Flag("enable_raw_data_w_ecg", '2'), 800);

        mainH.postDelayed(() ->
                logRaw("ECG_GATE_VIA_REAL_FLAG_MECHANISM_BOTH_SENT"), 1600);
    }

    /*
     * One-tap: GET_ADVERTISING_NAME, then the ~10 confirmed R22 flags,
     * ~80ms apart (matching the real app's timing), each write-with-
     * response. Not the full real 15-flag burst - the remaining
     * names weren't recoverable - but a substantially more complete
     * attempt than the single-flag version tried earlier.
     */
    private void sendR22UnlockPartial() {

        if (gatt == null || cmdWrite == null) {
            line("NOT CONNECTED - cannot send R22 unlock");
            return;
        }

        line("");
        line("*** OFFICIAL FLAG BURST: GET_ADVERTISING_NAME -> all " +
                R22_FLAGS.length + " feature flags at the official " +
                "app's own values - STRAP MUST BE WORN ***");
        logRaw("R22_UNLOCK_BEGIN flags=" + R22_FLAGS.length);

        sendGetAdvertisingName();

        for (int i = 0; i < R22_FLAGS.length; i++) {

            String flag = R22_FLAGS[i];
            long delayMs = 80L * (i + 1);

            mainH.postDelayed(
                    () -> sendR22Flag(flag, r22ValueFor(flag)), delayMs);
        }

        /*
         * Read-back (26 Sep): the strap's own 117/118 walk confirmed
         * these 16 names ARE its complete feature-flag list on
         * 50.40.1.0, in this exact order - so this burst is the whole
         * namespace, and restores every flag to the official app's
         * value. disable_pip_r26_packets had persisted at '0' (our
         * own pre-correction write on 20 Sep) instead of the official
         * '2'; read it back after the burst to confirm the restore.
         */
        long afterBurstMs = 80L * (R22_FLAGS.length + 2) + 400;
        mainH.postDelayed(
                () -> getFeatureFlagValue("disable_pip_r26_packets"),
                afterBurstMs);
    }

    /*
     * ------------------------------------------------------------------
     * Real ECG start/stop - see field-declaration comment above for the
     * full confirmed background (NOOP PR #1727).
     * ------------------------------------------------------------------
     */

    private void prepareRealtimeEcgCaptureFile() {

        java.io.File dir = getExternalFilesDir(null);

        if (dir == null) {
            line("ERROR: external files directory unavailable");
            return;
        }

        long stamp = System.currentTimeMillis() / 1000L;

        realtimeEcgBinaryFile = new java.io.File(
                dir, "realtime_ecg_bin_" + stamp + ".bin");

        line("REALTIME ECG BINARY FILE:");
        line(realtimeEcgBinaryFile.getAbsolutePath());
    }

    private java.io.File liveImuFile;                                   // 0.53.0: live IMU frames that arrive with no ECG capture open no longer start an ECG-named file
    private void saveLiveImuFragment(byte[] data) {
        try {
            java.io.File dir = getExternalFilesDir(null); if (dir == null) return;
            if (liveImuFile == null || liveImuFile.length() > 3L * 1024 * 1024) { liveImuFile = new java.io.File(dir, "live_imu_" + (System.currentTimeMillis() / 1000L) + ".bin"); }      // 0.130.0: no pruning, every live IMU file stays (keep ALL data)
            try (java.io.FileOutputStream fos = new java.io.FileOutputStream(liveImuFile, true)) { fos.write(data); }
        } catch (Exception ignored) { }
    }
    private void saveRealtimeEcgFragment(byte[] data) {

        if (realtimeEcgBinaryFile == null) {
            prepareRealtimeEcgCaptureFile();
        }

        try (java.io.FileOutputStream fos =
                     new java.io.FileOutputStream(
                             realtimeEcgBinaryFile, true)) {

            fos.write(data);

        } catch (Exception e) {
            line("REALTIME ECG SAVE ERROR: " + e);
        }
    }

    /*
     * ------------------------------------------------------------------
     * Real type=43 REALTIME_RAW_DATA decoder - layout confirmed via
     * NOOP's own upstream repo (PR #1765), verified there across 315
     * real records on a WHOOP MG (same hw revision, WS50_r00, as this
     * unit): 240 bytes total.
     *
     *   bytes  0- 7   frame header (byte 8 is the inner record's type)
     * CORRECTED against docs/PROTOCOL_ECG.md, sourced directly from the
     * real official app's own compiled handlers (ayiskakov/noop) - the
     * most authoritative layout we have, superseding the earlier,
     * upstream-community-derived guess this decoder used before:
     *
     *   @8      packet type (43 live / 47 historical)
     *   @9      layout selector (16 raw / 17 filtered)
     *   @10     common sensor flags, meaning unresolved
     *   @11-14  shared record sequence, u32 LE
     *   @15-18  timestamp main word, u32 LE
     *   @19-20  additional timestamp word, u16 LE
     *   @21     quality code (0-3, vocabulary unresolved)
     *   @22     state/presence bits: bit0=entered from state!=1,
     *           bit1=state==1, bit2=state2 follows state1, bit3=presence
     *   @23     classifier result code
     *   @24     classifier state code
     *   @25     progress (percentage-like; 255 = strap's "no session")
     *   @26     4 independent booleans, bits 0-3, names unresolved
     *   @27     HR-related classifier value
     *   @28     additional HR value for R17 (zero placeholder on R16)
     *   @29-30  HRV-related value, u16 LE, units unresolved
     *   @31     zero placeholder, not a stress value
     *   @32-33  declared waveform sample count, u16 LE
     *   @34-233 100 x i16 LE sample slots - THE ACTUAL WAVEFORM
     *   @234-235 two zero alignment bytes - NEVER a sample (this
     *            decoder previously read 101 slots here, mistakenly
     *            treating the alignment pair as a real sample - fixed)
     *   @236-239 CRC32 trailer over [8,236)
     *
     * We have never actually received a type=43 frame this whole
     * investigation, so this remains unverified against our own real
     * data - wired in now so the moment one arrives, it's decoded
     * properly instead of just hex-dumped.
     * ------------------------------------------------------------------
     */
    private void decodeRealtimeEcg240(byte[] v) {

        if (v.length != 240) {

            line("*** type=43 frame len=" + v.length +
                    " (expected 240 per docs/PROTOCOL_ECG.md) - " +
                    "structure below assumes 240, treat with caution ***");

            logRaw("REALTIME_ECG_UNEXPECTED_LENGTH len=" + v.length +
                    " raw=" + Protocol.hex(v));

            return;
        }

        final long r17Seq = u32leAt(v, 11);
        ecgUiHandler.post(() -> noteR17Sequence(r17Seq));
        if (ecgSessionRunning) {
            synchronized (ecgSessionR17Frames) {
                if (ecgSessionR17Frames.size() < 4000) ecgSessionR17Frames.add(v.clone());
            }
        }

        int quality = v[21] & 0xff;
        int stateBits = v[22] & 0xff;
        boolean presence = (stateBits & 0x08) != 0;
        boolean stateIsOne = (stateBits & 0x02) != 0;
        boolean state2FollowsState1 = (stateBits & 0x04) != 0;
        int classifierState = v[24] & 0xff;
        int progressRaw = v[25] & 0xff;
        Integer progress = (progressRaw == 255) ? null : progressRaw;
        int declaredCount = (v[32] & 0xff) | ((v[33] & 0xff) << 8);
        int usableCount = Math.min(declaredCount, 100);

        /*
         * Real, frame-level "establishing" status for the ECG screen -
         * from a real, confirmed finding (ayiskakov, ryanbr/noop#891,
         * 23 Sep): the classifier state turns to 2 on exactly the
         * record where progress reaches 100, every time, in every
         * recording checked. That's a more direct, reliable
         * "recording established" signal than progress alone, since
         * it's a discrete state flip rather than a number to
         * interpret. No-ops if the ECG screen isn't open.
         *
         * Posted to the main thread for the same reason as the
         * sample feed above - a plain TextView update often appears
         * to tolerate a background thread, but it isn't guaranteed,
         * and this makes it genuinely correct rather than "happens
         * to work".
         */
        if (ecgUiHandler != null) {
            final boolean presForRules = presence;
            final int progForRules = progressRaw;
            final int stateForRules = classifierState;
            final boolean analysingBit = (stateBits & 0x02) != 0;
            ecgUiHandler.post(() -> feedEcgSessionRules(
                    presForRules, progForRules, stateForRules, analysingBit));
        }

        if (presence && ecgUiHandler != null) {
            final int qualityForUi = quality;
            final Integer progressForUi = progress;
            final int classifierStateForUi = classifierState;
            final int declaredCountForUi = declaredCount;
            ecgUiHandler.post(() -> feedEcgFrameStatus(
                    qualityForUi, progressForUi, classifierStateForUi,
                    declaredCountForUi));
            final int strapResult = v[23] & 0xff;
            final int strapMask = v[26] & 0xff;
            final int strapHr = v[27] & 0xff;
            final int strapHrv = (v[29] & 0xff) | ((v[30] & 0xff) << 8);
            final int strapLiveHr = v[28] & 0xff;
            ecgUiHandler.post(() -> feedEcgStrapVerdict(
                    classifierStateForUi, strapResult, strapMask, strapHr, strapHrv,
                    strapLiveHr));
        }

        int[] samples = new int[usableCount];

        for (int i = 0; i < usableCount; i++) {

            int lo = v[34 + i * 2] & 0xff;
            int hi = v[35 + i * 2];              // signed on purpose

            samples[i] = (hi << 8) | lo;
        }

        /*
         * FIXED - real threading bug found by direct on-screen
         * observation: connectGatt() here is never given a Handler,
         * so Android runs onCharacteristicChanged (and everything it
         * calls, including this whole decode function) on a
         * background binder thread, not the main thread. Simple
         * TextView updates often appear to work anyway - which is why
         * the status line correctly showed "Recording established" -
         * but ValueAnimator (used for the idle-sweep animation) must
         * be touched only from the thread that created it. Canceling
         * it from a background thread was silently failing, so
         * liveMode never flipped and the idle sweep kept running
         * forever even with real data genuinely arriving underneath
         * it. Batches the whole frame's samples into one post to the
         * main thread, rather than one post per sample.
         */
        if (ecgUiHandler != null) {
            final boolean allZeroForUi = EcgWhoopSpec.r17AllZero(v);
            ecgUiHandler.post(() -> feedEcgLeadOff(allZeroForUi));
        }

        if (presence && ecgUiHandler != null) {
            final int[] samplesForUi = samples;
            ecgUiHandler.post(() -> {
                for (int s : samplesForUi) {
                    feedEcgLiveSample(s);
                }
            });
        }

        line(String.format(Locale.US,
                "*** REAL ECG WAVEFORM FRAME - quality=%d presence=%b " +
                        "stateIsOne=%b state2FollowsState1=%b " +
                        "progress=%s declaredCount=%d (capacity 100) ***",
                quality, presence, stateIsOne, state2FollowsState1,
                progress == null ? "none(255=no session)" :
                        String.valueOf(progress),
                declaredCount));

        if (usableCount > 0) {

            int min = samples[0];
            int max = samples[0];
            long sum = 0;

            for (int s : samples) {
                if (s < min) min = s;
                if (s > max) max = s;
                sum += s;
            }

            double mean = sum / (double) usableCount;

            line(String.format(Locale.US,
                    "*** %d samples decoded: min=%d max=%d pp=%d " +
                            "mean=%.1f ***",
                    usableCount, min, max, max - min, mean));
        }

        StringBuilder sampleStr = new StringBuilder();

        for (int i = 0; i < samples.length; i++) {
            if (i > 0) {
                sampleStr.append(',');
            }
            sampleStr.append(samples[i]);
        }

        logRaw("REALTIME_ECG_DECODED quality=" + quality +
                " presence=" + presence +
                " progress=" + (progress == null ? "none" : progress) +
                " declaredCount=" + declaredCount +
                " samples=" + sampleStr.toString());
    }

    private void handleRealtimeEcgFrame(
            String uuid,
            byte[] value) {

        if (value.length >= 1584 && value.length > 9 && (value[9] & 0xff) == 16) { handleLiveRawR16(value); return; }     // 0.16.0 TEST: live raw 500 Hz (command 126)
        if (BodyLink.on && value.length == 1244 && (value[9] & 0xff) == 21 && !ecgSessionRunning) BodyLink.r21(value);      // 0.153.0 BODYLINK: the live 3D body gets a copy while a session is on; what follows is unchanged
        if (value.length == 1244 && (value[9] & 0xff) == 21 && !ecgSessionRunning && RawCapture.active(this)) { LiveMotion.feed(value, System.currentTimeMillis()); saveLiveImuFragment(value); return; }      // 0.140.0 RAWCAP: (review 140 H1) the capture's frames go to live_imu_*.bin when no reading runs, never into the last reading's realtime_ecg_bin
        if (value.length == 1244 && (value[9] & 0xff) == 21) { if (!imuCmdSent) imuBeforeCmd = true; LiveMotion.feed(value, System.currentTimeMillis()); RingGuard.feed(value, System.currentTimeMillis()); if (realtimeEcgBinaryFile != null) saveRealtimeEcgFragment(value); else saveLiveImuFragment(value); return; }      // 0.46.1: live IMU (R21), only arrives when the test switch asked for it; kept in the live-frame file, not fed to the ECG fragment path
        realtimeEcgFragments.add(value);
        realtimeEcgTotalBytes += value.length;
        saveRealtimeEcgFragment(value);

        logRaw("REALTIME_ECG len=" + value.length +
                " raw=" + Protocol.hex(value));

        line("*** REALTIME_RAW_DATA (type=43) #" +
                realtimeEcgFragments.size() +
                " ch=" + uuid +
                " len=" + value.length +
                " totalBytes=" + realtimeEcgTotalBytes + " ***");

        decodeRealtimeEcg240(value);
    }

    /** 0.16.0: the GET_CLOCK reply after a SET_CLOCK: strap minus phone, including the one-way Bluetooth delay (some tens of milliseconds). */
    private boolean clockRetried;       // 0.19.1: one retry per connection

    private void noteClockCheck(byte[] v) {
        try {
            double d = ClockSet.strapMinusPhone(v, System.currentTimeMillis());
            if (Double.isNaN(d) || Math.abs(d) > 3600) return;
            getSharedPreferences("clockchk", MODE_PRIVATE).edit().putFloat("diff_s", (float) d).putLong("at_ms", System.currentTimeMillis()).apply();
            logRaw(String.format(java.util.Locale.UK, "CLOCK_CHECK strapMinusPhoneS=%.3f", d));
            // 0.19.1: the first set on a freshly reconnected link landed 0.5 s late (05:56 on 27 Oct: -0.61 s, against -0.08 to -0.11 s all evening). Set it once more, now that the link is warm.
            if (Math.abs(d) > 0.3 && !clockRetried && !ecgSessionRunning && gatt != null && cmdWrite != null
                    && getSharedPreferences("labrador_ecg_control", MODE_PRIVATE).getBoolean("clock_subsec", true)) {
                clockRetried = true;
                logRaw("CLOCK_RETRY after a check of " + String.format(java.util.Locale.UK, "%.3f", d) + " s");
                mainH.postDelayed(() -> { try { if (gatt != null && cmdWrite != null && !ecgSessionRunning) { sendRealSetClock(); sendZeroArg(0x0B, "GET_CLOCK"); } } catch (Throwable ignored) { } }, 1500L);
            }
        } catch (Throwable ignored) { }
    }

    /**
     * 0.16.0: GET_DATA_RANGE response (84 bytes on fw 50.40.1.0). From the vendor app's parser and our frames: u32 at 22 = write pointer in flash pages, 26 = read (trim)
     * pointer, 34 = ring size in pages (131,072); pages behind = write - read, or (ring - read) + write when the write pointer has wrapped. u32 at 14 and 18 are the same
     * two pointers a moment earlier (14 runs 3 to 30 pages ahead of 22; 18 equals 26 in all 22 logged responses).
     */
    private void noteDataRange(byte[] v) {
        try {
            try { DataRange.note(this, v); } catch (Throwable ignored) { }      // 0.108.0: the whole 84 B reply (four time pairs, addendum 592) for Strap data > STORAGE
            long w = u32leAt(v, 22) & 0xFFFFFFFFL, r = u32leAt(v, 26) & 0xFFFFFFFFL, ring = u32leAt(v, 34) & 0xFFFFFFFFL;
            if (ring < 1024 || ring > 4000000L) return;
            long behind = w >= r ? w - r : (ring - r) + w;
            getSharedPreferences("backlog", MODE_PRIVATE).edit().putLong("write", w).putLong("read", r).putLong("ring", ring).putLong("behind", behind).putLong("at_ms", System.currentTimeMillis()).apply();
            logRaw("DATA_RANGE write=" + w + " read=" + r + " ring=" + ring + " behindPages=" + behind);
        } catch (Throwable ignored) { }
    }

    private int liveRawN, liveRawGaps, liveRawMissing;
    private long lastLiveRawCtr = -1L;
    private volatile int lastMtu;
    private final java.util.TreeMap<String, Integer> frameCensus = new java.util.TreeMap<String, Integer>();

    /** 0.16.0 TEST: counts every frame shape seen while a reading runs (type, layout for 43 and 47, command for 36, length), so a stream we did not expect shows up. */
    private void censusNote(int type, byte[] v) {
        if (!ecgSessionRunning) return;
        String k = "t" + type + ((type == 43 || type == 47) && v.length > 9 ? "/L" + (v[9] & 0xff) : "") + (type == 36 && v.length > 10 ? "/c" + (v[10] & 0xff) : "") + "/" + v.length;
        synchronized (frameCensus) { Integer n = frameCensus.get(k); frameCensus.put(k, n == null ? 1 : n + 1); }
    }

    /** Writes the census to the log and keeps the last one for the Strap data page. */
    private void logCensus(String tag) {
        StringBuilder s = new StringBuilder();
        synchronized (frameCensus) { for (java.util.Map.Entry<String, Integer> e : frameCensus.entrySet()) s.append(e.getKey()).append('=').append(e.getValue()).append(' '); }
        long el = ecgSessionStartMs == 0 ? -1 : (System.currentTimeMillis() - ecgSessionStartMs) / 1000;
        String btState = "?";
        try { android.bluetooth.BluetoothAdapter ad = android.bluetooth.BluetoothAdapter.getDefaultAdapter(); if (ad != null) btState = ad.isEnabled() ? "ON" : (bleOnlyAvailable() ? "BLE-ONLY (switch off)" : "OFF"); } catch (Throwable ignored) { }
        String bond = "?";
        try { if (gatt != null) bond = gatt.getDevice().getBondState() == BluetoothDevice.BOND_BONDED ? "bonded" : "not bonded"; } catch (Throwable ignored) { }
        logRaw("FRAME_CENSUS " + tag + " elapsedS=" + el + " bluetooth=" + btState + " link=" + bond + " mtu=" + lastMtu + " smooth=" + Live500.modeLabel() + " beats=" + Live500.beatsSeen() + " liveRaw=" + liveRawN + " gaps=" + liveRawGaps + " missing=" + liveRawMissing + " : " + s.toString().trim());
        getSharedPreferences("liveraw", MODE_PRIVATE).edit().putString("census", tag + " (" + el + " s, phone Bluetooth " + btState + ", " + bond + "): " + s.toString().trim()).apply();
    }

    /**
     * 0.16.0 TEST. A live raw 500 Hz record (type 43, layout 16, 1,584 bytes) that arrives when command 126 (send raw ECG live) is on.
     * Counted, CRC-checked, timed against the phone clock (the lag includes the 0.5 to 1 s clock offset) and kept in the live-frame file;
     * the first three are logged in full as a fixture. Nothing else is done with it yet.
     */
    /** 0.17.0: which graph the ECG screen shows. [framesNow] = live raw frames are arriving. Preference ecg_view500 (default on) picks the 500 Hz graph. */
    private void updateGraphSource(boolean framesNow) {
        graphLive = framesNow;
        if (live500View == null || ecgWaveformView == null) return;
        boolean show500 = framesNow && getSharedPreferences("labrador_ecg_control", MODE_PRIVATE).getBoolean("ecg_view500", true);
        int srcNow = show500 ? 500 : 100;
        if (srcNow != graphSourceLogged) { graphSourceLogged = srcNow; logRaw("GRAPH_SOURCE " + srcNow + " framesNow=" + framesNow + " smooth=" + Live500.modeLabel() + " beats=" + Live500.beatsSeen() + " delayS=" + String.format(java.util.Locale.UK, "%.2f", Live500.delaySeconds())); }
        live500View.setVisibility(show500 ? View.VISIBLE : View.GONE);
        ecgWaveformView.setVisibility(show500 ? View.GONE : View.VISIBLE);
        if (graphSourceLabel != null) {
            graphSourceLabel.setVisibility(framesNow ? View.VISIBLE : View.GONE);
            graphSourceLabel.setText(show500 ? "500 Hz raw graph. Tap here for the 100 Hz filtered graph." : "100 Hz filtered graph. Tap here for the 500 Hz raw graph.");
        }
    }

    private void handleLiveRawR16(byte[] v) {
        saveRealtimeEcgFragment(v);
        boolean crc = false;
        try {
            java.util.zip.CRC32 c = new java.util.zip.CRC32();
            c.update(v, 8, v.length - 12);
            crc = c.getValue() == (u32leAt(v, v.length - 4) & 0xFFFFFFFFL);
        } catch (Throwable ignored) { }
        long ctr = u32leAt(v, 11) & 0xFFFFFFFFL, ts = u32leAt(v, 15) & 0xFFFFFFFFL;
        int n = (v[32] & 0xff) | ((v[33] & 0xff) << 8);
        long nowMs = System.currentTimeMillis();
        double lag = nowMs / 1000.0 - (ts + (((v[19] & 0xff) | ((v[20] & 0xff) << 8)) / 32768.0));
        liveRawN++;
        if (crc && Live500.feedFrame(v, nowMs) > 0 && (Live500.frames() == 1 || !graphLive)) mainH.post(() -> updateGraphSource(true));       // 0.17.0: frames are arriving (also again after a pause): show the 500 Hz graph
        if (lastLiveRawCtr >= 0 && ctr != lastLiveRawCtr + 1) { liveRawGaps++; if (ctr > lastLiveRawCtr && ctr - lastLiveRawCtr < 1000) liveRawMissing += (int) (ctr - lastLiveRawCtr - 1); }
        lastLiveRawCtr = ctr;
        SharedPreferences lr = getSharedPreferences("liveraw", MODE_PRIVATE);
        String k = crc ? "n_ok" : "n_bad";
        lr.edit().putInt(k, lr.getInt(k, 0) + 1).putLong("last_ms", nowMs).putFloat("lag_s", (float) lag).putLong("last_ctr", ctr).putInt("last_n", n).putInt("gaps", liveRawGaps).putInt("missing", liveRawMissing).apply();
        if (liveRawN <= 3 || liveRawN % 20 == 0) {
            logRaw("LIVE_RAW_R16 #" + liveRawN + " len=" + v.length + " ctr=" + ctr + " ts=" + ts + " n=" + n + " q=" + (v[21] & 0xff)
                    + " st=" + (v[24] & 0xff) + " prog=" + (v[25] & 0xff) + " crc=" + (crc ? "ok" : "BAD")
                    + " lagS=" + String.format(java.util.Locale.UK, "%.2f", lag) + (liveRawN <= 3 ? " raw=" + Protocol.hex(v) : ""));
        }
    }

    private void startRealEcg() {

        if (gatt == null || cmdWrite == null) {
            line("NOT CONNECTED - cannot start ECG");
            return;
        }

        realtimeEcgFragments.clear();
        ecgCommandResponsesThisAttempt.clear();
        realtimeEcgTotalBytes = 0;
        realtimeEcgBinaryFile = null;
        maxEcgOnSeen = false;

        ecgEverRunThisConnection = true;

        line("");
        line("*** REAL ECG START: TOGGLE_REALTIME_FILTERED_ECG(139)=1 -> " +
                "TOGGLE_SAVE_RAW_ECG(125)=1 -> " +
                "mainControlECGDataGeneration(124)=2, chained off " +
                "the real write ack (not a timer) ***");
        logRaw("REAL_ECG_START_BEGIN");

        sendWithCallback(0x8B, 1, "TOGGLE_REALTIME_FILTERED_ECG_ON", () ->
                sendWithCallback(0x7D, 1, "TOGGLE_SAVE_RAW_ECG_ON", () ->
                send(0x7C, 2, "MAIN_CONTROL_ECG_DATA_GENERATION_START")));

        ecgListenActive = true;
        ecgListenGeneration++;
        ecgListenStartedAtMs = System.currentTimeMillis();

        final int myGen = ecgListenGeneration;

        mainH.postDelayed(() -> runEcgListenHeartbeat(myGen), 5000);
    }

    private void stopRealEcg() {

        if (gatt == null || cmdWrite == null) {
            line("NOT CONNECTED - cannot stop ECG");
            return;
        }

        ecgListenActive = false;
        ecgListenGeneration++;

        line("");
        line("*** REAL ECG STOP: mainControlECGDataGeneration(124)=1 " +
                "(arg=0 is refused on real hardware) ***");
        line("*** SUMMARY: MAX86176 Set ECG ON " +
                (maxEcgOnSeen ? "SEEN" : "NOT SEEN") +
                " - type=43 frames: " + realtimeEcgFragments.size() +
                " (" + realtimeEcgTotalBytes + " bytes) ***");
        logRaw("REAL_ECG_STOP maxEcgOnSeen=" + maxEcgOnSeen +
                " type43Frames=" + realtimeEcgFragments.size() +
                " type43Bytes=" + realtimeEcgTotalBytes);

        reportEcgAttemptVerdict();

        // FIXED 27 Sep: full official cleanup (124 01 01, 139 01 00,
        // 125 01 00). This STOP used to send only 124, leaving filtered mode
        // and raw-save ON on the strap.
        ecgSteps.stop("research STOP");      // 0.151.1 STARTRACE
        send(0x7C, 1, "MAIN_CONTROL_ECG_DATA_GENERATION_STOP");
        // was: mainH.postDelayed(() -> send(0x8B, 0, "TOGGLE_LABRADOR_FILTERED_OFF"), 400);      // 0.151.1 STARTRACE (was)
        mainH.postDelayed(ecgSteps.stopStep("FILTERED_OFF 0x8B", () -> send(0x8B, 0, "TOGGLE_LABRADOR_FILTERED_OFF")), 400);      // 0.151.1 STARTRACE
        // was: mainH.postDelayed(() -> send(0x7D, 0, "TOGGLE_LABRADOR_RAW_SAVE_OFF"), 800);      // 0.151.1 STARTRACE (was)
        mainH.postDelayed(ecgSteps.stopStep("RAW_SAVE_OFF 0x7D", () -> send(0x7D, 0, "TOGGLE_LABRADOR_RAW_SAVE_OFF")), 800);      // 0.151.1 STARTRACE
    }

    /*
     * Purely diagnostic - confirms the app is still alive and
     * listening during a long silent window, so "nothing arrived"
     * and "the app/log stopped working" are never ambiguous. Uses
     * the same generation-guard pattern as the pull-ack loop.
     */
    private void runEcgListenHeartbeat(int myGen) {

        if (!ecgListenActive || myGen != ecgListenGeneration) {
            return;
        }

        long elapsedS = (System.currentTimeMillis() -
                ecgListenStartedAtMs) / 1000L;

        line("(still listening for type=43... " + elapsedS +
                "s since start, " + realtimeEcgFragments.size() +
                " frames so far, MAX86176 line " +
                (maxEcgOnSeen ? "seen" : "not seen yet") + ")");

        mainH.postDelayed(() -> runEcgListenHeartbeat(myGen), 5000);
    }

    /*
     * Recording-complete packet currently observed:
     *
     * characteristic 0004
     * type 0x30
     * command 0x1D
     */
    private boolean isRecordingComplete(
            byte[] value) {

        if (value.length < 11) {
            return false;
        }

        if ((value[0] & 0xff) != 0xAA) {
            return false;
        }

        int type =
                value[8] & 0xff;

        int command =
                value[10] & 0xff;

        return type == 0x30 &&
                command == 0x1D;
    }

    /*
     * ------------------------------------------------------------------
     * Controlled 3x-START experiment
     * ------------------------------------------------------------------
     */

    private void runLabradorExperiment() {

        if (gatt == null || cmdWrite == null) {
            line("NOT CONNECTED - cannot run experiment");
            return;
        }

        long intervalMs;

        try {
            intervalMs = Long.parseLong(
                    experimentIntervalInput.getText()
                            .toString().trim()) * 1000L;
        } catch (Exception e) {
            intervalMs = 40000L;
            line("bad interval, defaulting to 40s");
        }

        final long finalIntervalMs = intervalMs;

        experimentActive = true;
        experimentStartsSent = 0;
        experimentCompletionsSeen = 0;

        line("");
        line("*** EXPERIMENT BEGIN: 3x REAL ECG START, " +
                (intervalMs / 1000) + "s apart ***");

        logRaw("EXPERIMENT_BEGIN interval_ms=" + intervalMs +
                " auto_pull=" + autoPullAfterExperiment);

        fireNextExperimentStart(finalIntervalMs);

        /*
         * Safety timeout - if we never see 3 completions,
         * stop waiting rather than hang the experiment state
         * forever.
         *
         * Widened again, from 240s to 1200s (20 min): observed
         * completion delays have trended upward across sessions
         * (14s, 21s, 32s, 33s, 62s, 182s, 364s) rather than
         * settling, so a modestly larger fixed ceiling keeps
         * getting narrowly missed. Going much wider instead of
         * guessing at "safe enough" again.
         */
        mainH.postDelayed(() -> {

            if (experimentActive &&
                    experimentCompletionsSeen < 3) {

                line("*** EXPERIMENT TIMEOUT: only saw " +
                        experimentCompletionsSeen +
                        "/3 completions, giving up " +
                        "on auto-pull ***");

                logRaw("EXPERIMENT_TIMEOUT completions_seen=" +
                        experimentCompletionsSeen);

                experimentActive = false;
            }

        }, finalIntervalMs * 3 + 1200000L);
    }

    private void fireNextExperimentStart(long intervalMs) {

        if (experimentStartsSent >= 3) {

            line("*** ALL 3 EXPERIMENT STARTS SENT - " +
                    "waiting for completions ***");

            logRaw("EXPERIMENT_ALL_STARTS_SENT");

            return;
        }

        experimentStartsSent++;

        int n = experimentStartsSent;

        line("");
        line("*** EXPERIMENT: firing REAL ECG START #" + n + " of 3 ***");

        logRaw("EXPERIMENT_START_FIRING n=" + n);

        /*
         * Corrected to the validated real start sequence (NOOP PR
         * #1727): FILTER ON, then a beat later, arg=2 - not the old
         * arg=1 send, which is now confirmed to just stop/no-op
         * generation rather than start it. Deliberately does NOT
         * clear realtimeEcgFragments between cycles, so repeated
         * starts accumulate into one capture - useful for testing
         * whether each cycle independently produces real data.
         */
        ecgEverRunThisConnection = true;

        send(0x8B, 1, "EXPERIMENT_FILTERED_ON_" + n);

        mainH.postDelayed(() ->
                send(0x7C, 2,
                        "EXPERIMENT_ECG_GENERATION_START_" + n),
                600);

        if (experimentStartsSent < 3) {

            mainH.postDelayed(
                    () -> fireNextExperimentStart(intervalMs),
                    intervalMs);
        }
    }

    /*
     * ------------------------------------------------------------------
     * Manual frame builder - for commands where the byte right after
     * cmd (called "b3" in the primary judes.club writeup) is a FIXED
     * marker value, not an auto-computed payload length. Our existing
     * Protocol.labrador()/labradorBytes() helpers always compute that
     * byte as the given argument's length, which is correct for the
     * commands we validated earlier (GET/SET_DEVICE_CONFIG_VALUE,
     * GET_CLOCK, GET_DATA_RANGE, SEND_HISTORICAL_DATA) but wrong for
     * GET_HELLO/GET_ADVERTISING_NAME/SET_CONFIG/the 0x17 cursor ack,
     * which all use a fixed b3=0x01 regardless of what follows.
     *
     * CRC16-Modbus here is a direct port of the validated Swift
     * reference (poly 0x8005 reflected, init 0xFFFF, refin/refout,
     * xorout 0). CRC32 uses java.util.zip.CRC32, which is the
     * standard zlib/IEEE 802.3 CRC32 the same source confirms this
     * protocol's trailer uses.
     * ------------------------------------------------------------------
     */

    private int crc16Modbus(byte[] bytes) {

        int crc = 0xFFFF;

        for (byte bb : bytes) {

            crc ^= (bb & 0xFF);

            for (int i = 0; i < 8; i++) {

                if ((crc & 1) != 0) {
                    crc = (crc >>> 1) ^ 0xA001;
                } else {
                    crc = crc >>> 1;
                }
            }
        }

        return crc & 0xFFFF;
    }

    private byte[] buildManualFrame(
            int type,
            int seq,
            int cmd,
            byte[] b3AndPayload) {

        // pad4 (26 Sep): the strap silently drops any command whose inner
        // record isn't a multiple of 4 bytes. Aligned frames are unchanged.
        int innerLen = (3 + b3AndPayload.length + 3) & ~3;

        byte[] inner = new byte[innerLen];
        inner[0] = (byte) type;
        inner[1] = (byte) seq;
        inner[2] = (byte) cmd;
        System.arraycopy(
                b3AndPayload, 0, inner, 3, b3AndPayload.length);

        java.util.zip.CRC32 crc32 = new java.util.zip.CRC32();
        crc32.update(inner);
        long crc32Val = crc32.getValue();

        int declLen = innerLen + 4;

        byte[] headerPre = new byte[6];
        headerPre[0] = (byte) 0xAA;
        headerPre[1] = 0x01;
        headerPre[2] = (byte) (declLen & 0xFF);
        headerPre[3] = (byte) ((declLen >> 8) & 0xFF);
        headerPre[4] = 0x00;
        headerPre[5] = 0x01;

        int crc16 = crc16Modbus(headerPre);

        byte[] frame = new byte[8 + innerLen + 4];
        System.arraycopy(headerPre, 0, frame, 0, 6);
        frame[6] = (byte) (crc16 & 0xFF);
        frame[7] = (byte) ((crc16 >> 8) & 0xFF);
        System.arraycopy(inner, 0, frame, 8, innerLen);
        frame[8 + innerLen]     = (byte) (crc32Val & 0xFF);
        frame[8 + innerLen + 1] = (byte) ((crc32Val >> 8) & 0xFF);
        frame[8 + innerLen + 2] = (byte) ((crc32Val >> 16) & 0xFF);
        frame[8 + innerLen + 3] = (byte) ((crc32Val >> 24) & 0xFF);

        return frame;
    }

    private void sendManualCommand(
            int cmd,
            byte[] b3AndPayload,
            String name) {

        sendManualCommand(cmd, b3AndPayload, name, null);
    }

    /*
     * Same as sendManualCommand(), but onWriteComplete fires from the
     * REAL GATT write-ack for this specific frame, not a fixed-delay
     * guess. Added after finding a real timing bug: the combined ECG
     * attempt used independently-scheduled postDelayed() calls for
     * "send the gate" and "start ECG", which assumed a fixed queue-
     * drain speed. A real capture showed the gate's actual write went
     * out only ~30ms before TOGGLE_LABRADOR_FILTERED_ON fired - nowhere
     * near the intended 800ms buffer - because the BLE queue was still
     * busy with earlier R22 flag sends and the two delays weren't
     * chained to each other, just to the same start time. Chaining
     * off the real ack removes that guesswork entirely.
     */
    private void sendManualCommand(
            int cmd,
            byte[] b3AndPayload,
            String name,
            Runnable onWriteComplete) {

        if (refuseOpcode(cmd, "sendManualCommand")) return;      // 0.107.0

        if (gatt == null || cmdWrite == null) {
            line("NOT CONNECTED");
            return;
        }

        final int thisSeq = seq++;

        enqueue(() -> {

            byte[] f = buildManualFrame(
                    0x23, thisSeq, cmd, b3AndPayload);

            if (gateRefuses(f, name)) { opDone(); return; }      // 0.146.0 SENDGATE: F1, the one gate before the write (FIX146: decided before the TX lines; a refusal logs SENDGATE only) (sendManualCommand)
            logRaw("TX (manual) name=" + name +
                    " cmd=0x" + String.format("%02X", cmd) +
                    " seq=0x" + String.format("%02X",
                            thisSeq & 0xff) +
                    " raw=" + Protocol.hex(f));

            line("");
            line("TX " + name + " (manual frame)");
            line("TX CMD =0x" + String.format("%02X", cmd));
            line("TX SEQ =0x" + String.format("%02X",
                    thisSeq & 0xff));
            line("TX LEN =" + f.length);
            line("TX RAW =" + Protocol.hex(f));

            cmdWrite.setWriteType(
                    BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT);
            cmdWrite.setValue(f);

            pendingWriteCallback = onWriteComplete;

            if (!gatt.writeCharacteristic(cmdWrite)) {
                line("writeCharacteristic() rejected (" + name + ")");
                pendingWriteCallback = null;
                opDone();
            }
        });
    }

    /*
     * ------------------------------------------------------------------
     * Protocol transmission
     * ------------------------------------------------------------------
     */

    private void send(
            int opcode,
            int arg,
            String name) {

        if (refuseOpcode(opcode, "send")) return;      // 0.107.0

        sendWithCallback(opcode, arg, name, null);
    }

    /*
     * Same as send(), but onWriteComplete fires from the REAL GATT
     * write-ack (onCharacteristicWrite()) for this specific frame, not
     * a timer - lets one command explicitly chain off another's
     * confirmed completion.
     */
    private void sendWithCallback(
            int opcode,
            int arg,
            String name,
            Runnable onWriteComplete) {

        if (refuseOpcode(opcode, "sendWithCallback")) return;      // 0.107.0: before the raw-save guard flag and the fragment clear below

        /*
         * RAW-SAVE GUARD (27 Sep). Raw-save (125 = 0x7D) is switched ON in 12
         * places in this app (the ECG screen and many older experiments) but
         * was switched OFF in only two - the red-section STOP never did. That
         * is the likely cause of the empty R16 banked every second on 24 Sep.
         * Any raw-save ON now sets the guard and any OFF clears it; after the
         * strap answers GET_HELLO on the next connect, a set guard triggers
         * the official cleanup (cleanupLeftoverEcgSessionIfGuarded).
         */
        if (opcode == 0x7D && (arg == 0 || arg == 1)) {
            getSharedPreferences("labrador_ecg_control", MODE_PRIVATE).edit()
                    .putBoolean("ecg_session_guard", arg == 1).apply();
        }

        if (opcode == 0x7C && arg == 2) {
            labradorFragments.clear();
            line("(cleared any stale 0007 fragments before this START)");
        }

        sendNamed(
                0x23,
                opcode,
                arg,
                name,
                onWriteComplete);
    }

    private void sendNamed(
            int type,
            int opcode,
            int arg,
            String name) {

        sendNamed(type, opcode, arg, name, null);
    }

    private void sendNamed(
            int type,
            int opcode,
            int arg,
            String name,
            Runnable onWriteComplete) {

        if (isForbiddenOpcode(opcode)) {      // 0.107.0: checked first, before the link check (sendCustom and the console reach this directly)
            logRefused(opcode, "sendNamed");
            line("*** BLOCKED opcode " + opcode + " (" + name + ") - " +
                    "forbidden now that frames are correctly padded and " +
                    "the strap will actually execute them ***");
            logRaw("TX_BLOCKED_FORBIDDEN_OPCODE cmd=" + opcode +
                    " name=" + name);
            return;
        }

        if (gatt == null ||
                cmdWrite == null) {

            line("NOT CONNECTED");
            return;
        }

        final int thisSeq = seq++;

        enqueue(() -> {

            /*
             * IMPORTANT:
             *
             * This matches the existing Protocol.java API:
             *
             *     labrador(type, opcode, arg, sequence)
             */
            byte[] f =
                    Protocol.labrador(
                            type,
                            opcode,
                            arg,
                            thisSeq);

            if (gateRefuses(f, name)) { opDone(); return; }      // 0.146.0 SENDGATE: F1, the one gate before the write (FIX146: decided before the TX lines; a refusal logs SENDGATE only) (sendNamed)
            logRaw("TX name=" + name +
                    " type=0x" + String.format("%02X", type) +
                    " cmd=0x" + String.format("%02X", opcode) +
                    " arg=0x" + String.format("%02X", arg) +
                    " seq=0x" + String.format("%02X",
                            thisSeq & 0xff) +
                    " raw=" + Protocol.hex(f));

            line("");
            line("TX " + name);
            line("TX TYPE=0x" +
                    String.format("%02X", type));

            line("TX CMD =0x" +
                    String.format("%02X", opcode));

            line("TX ARG =0x" +
                    String.format("%02X", arg));

            line("TX SEQ =0x" +
                    String.format("%02X",
                            thisSeq & 0xff));

            line("TX LEN =" +
                    f.length);

            line("TX RAW =" +
                    Protocol.hex(f));

            cmdWrite.setWriteType(
                    BluetoothGattCharacteristic
                            .WRITE_TYPE_DEFAULT);

            cmdWrite.setValue(f);

            /*
             * Set right before the actual write call, not earlier -
             * this operation may sit queued for a while before its
             * turn comes up, and we only want the callback tied to
             * THIS specific write's real ack.
             */
            pendingWriteCallback = onWriteComplete;

            if (!gatt.writeCharacteristic(
                    cmdWrite)) {

                line("writeCharacteristic() " +
                        "rejected (" +
                        name +
                        ")");

                pendingWriteCallback = null;

                opDone();
            }
        });
    }

    private void sendCustom(
            int type,
            int opcode,
            int arg) {

        sendNamed(
                type,
                opcode,
                arg,
                String.format(
                        "CUSTOM type=0x%02X " +
                                "cmd=0x%02X " +
                                "arg=0x%02X",
                        type,
                        opcode,
                        arg));
    }

    /*
     * Corrected SET_CLOCK - confirmed from NOOP's own protocol docs to
     * be an 8-byte payload ([seconds u32 LE][subseconds u32 LE]), not
     * the 4-byte epoch-only guess above. Per that same doc: "a wrong-
     * length payload is ack'd but not latched, leaving the RTC lost
     * and breaking history" - meaning every SET_CLOCK this session
     * before this fix likely silently failed to actually take effect
     * despite appearing to succeed.
     */
    private void sendRealSetClock() {

        if (gatt == null || cmdWrite == null) {
            line("NOT CONNECTED");
            return;
        }

        final int thisSeq = seq++;
        final boolean subOn = getSharedPreferences("labrador_ecg_control", MODE_PRIVATE).getBoolean("clock_subsec", true);

        enqueue(() -> {

            // 0.16.0: the time is read when the frame is built, and the sub-second part (1/32768 s, as the strap reports it) is sent like the official app does
            final long nowMsSet = System.currentTimeMillis();
            final long epochNow = nowMsSet / 1000L;
            byte[] body = ClockSet.body(nowMsSet, subOn);

            /*
             * FIXED (26 Sep) - this used labradorBytes, which inserts the
             * payload length (0x08) ahead of the payload. The strap reads
             * the 4 bytes after the opcode as seconds, so it got
             * [08 s0 s1 s2] = ((now << 8) | 8) mod 2^32 - a date in 2067.
             * Proven from the drained history: 9 strap clock jumps land on
             * our logged SET_CLOCK sends to the second (e.g. 25 Sep
             * 19:26:28 UTC -> strap 2067-03-07 18:59:20). NOOP's frame:
             * [23][seq][0A] + [secs u32 LE][00 00 00 00], padded to 4.
             */
            byte[] f = Protocol.puffinFrame(0x23, 0x0A, body, thisSeq);

            if (gateRefuses(f, "SET_CLOCK")) { opDone(); return; }      // 0.146.0 SENDGATE: F1, the one gate before the write (FIX146: decided before the TX lines; a refusal logs SENDGATE only) (sendRealSetClock)
            logRaw("TX SET_CLOCK (corrected 8-byte) sub=" + (subOn ? "on" : "off") + " ms=" + (nowMsSet % 1000L) + " epoch=" + epochNow +
                    " seq=0x" + String.format("%02X", thisSeq & 0xff) +
                    " raw=" + Protocol.hex(f));

            mainH.postDelayed(new Runnable() { @Override public void run() { try { EcgReminder.armStrap(MainActivity.this); } catch (Throwable ignored) { } } }, 5000L);      // 0.88.0: the strap-held alarm is (re)sent after the clock of each connection

            line("");
            line("TX SET_CLOCK (corrected 8-byte)");
            line("TX EPOCH=" + epochNow +
                    " (" + new Date(epochNow * 1000L) + ")");
            line("TX LEN  =" + f.length);
            line("TX RAW  =" + Protocol.hex(f));

            cmdWrite.setWriteType(
                    BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT);
            cmdWrite.setValue(f);

            if (!gatt.writeCharacteristic(cmdWrite)) {
                line("writeCharacteristic() rejected (SET_CLOCK)");
                opDone();
            }
        });
    }

    /*
     * Send a 4-byte-argument frame carrying the current Unix
     * time, for experimenting with a possible SET_CLOCK opcode.
     *
     * Uses Protocol.labradorU32() rather than sendNamed(), since
     * sendNamed()/Protocol.labrador() only support a single arg
     * byte.
     *
     * type/cmd are unconfirmed - this is deliberately a fast,
     * no-rebuild way to try different cmd guesses.
     */
    private void sendClockGuess(int type, int cmd) {

        if (refuseOpcode(cmd, "sendClockGuess")) return;      // 0.107.0

        if (gatt == null || cmdWrite == null) {
            line("NOT CONNECTED");
            return;
        }

        final int thisSeq = seq++;
        final long epochNow = System.currentTimeMillis() / 1000L;

        enqueue(() -> {

            // FIXED (26 Sep): labradorU32 inserted a length byte (0x04)
            // ahead of the seconds -> strap clock set to (now<<8)|4.
            // Same NOOP form as SET_CLOCK now: [secs u32 LE][4 x 00].
            byte[] clockBody = {
                    (byte) (epochNow & 0xFF), (byte) ((epochNow >> 8) & 0xFF),
                    (byte) ((epochNow >> 16) & 0xFF), (byte) ((epochNow >> 24) & 0xFF),
                    0, 0, 0, 0 };
            byte[] f = Protocol.puffinFrame(type, cmd, clockBody, thisSeq);

            if (gateRefuses(f, "SET_CLOCK GUESS")) { opDone(); return; }      // 0.146.0 SENDGATE: F1, the one gate before the write (FIX146: decided before the TX lines; a refusal logs SENDGATE only) (sendClockGuess)
            logRaw("TX SET_CLOCK_GUESS type=0x" +
                    String.format("%02X", type) +
                    " cmd=0x" + String.format("%02X", cmd) +
                    " epoch=" + epochNow +
                    " seq=0x" + String.format("%02X",
                            thisSeq & 0xff) +
                    " raw=" + Protocol.hex(f));

            line("");
            line("TX SET_CLOCK GUESS");
            line("TX TYPE =0x" + String.format("%02X", type));
            line("TX CMD  =0x" + String.format("%02X", cmd));
            line("TX ARG4 =0x" + String.format("%08X", epochNow));
            line("TX EPOCH=" + epochNow +
                    " (" + new Date(epochNow * 1000L) + ")");
            line("TX SEQ  =0x" +
                    String.format("%02X", thisSeq & 0xff));
            line("TX LEN  =" + f.length);
            line("TX RAW  =" + Protocol.hex(f));

            cmdWrite.setWriteType(
                    BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT);
            cmdWrite.setValue(f);

            if (!gatt.writeCharacteristic(cmdWrite)) {
                line("writeCharacteristic() rejected (SET_CLOCK GUESS)");
                opDone();
            }
        });
    }

    /*
     * ------------------------------------------------------------------
     * Notification subscriptions
     * ------------------------------------------------------------------
     */

    private void subscribe(
            BluetoothGatt g,
            BluetoothGattCharacteristic c) {

        if (c == null) {
            return;
        }

        if (Build.VERSION.SDK_INT >= 31 &&
                checkSelfPermission(
                        Manifest.permission
                                .BLUETOOTH_CONNECT)
                        != PackageManager.PERMISSION_GRANTED) {

            return;
        }

        enqueue(() -> {

            line("subscribe " +
                    shortUuid(c.getUuid()));

            g.setCharacteristicNotification(
                    c,
                    true);

            BluetoothGattDescriptor d =
                    c.getDescriptor(
                            UUID.fromString(
                                    "00002902-0000-1000-8000-00805f9b34fb"));

            if (d != null) {

                d.setValue(
                        BluetoothGattDescriptor
                                .ENABLE_NOTIFICATION_VALUE);

                if (!g.writeDescriptor(d)) {

                    line("writeDescriptor() " +
                            "rejected " +
                            shortUuid(c.getUuid()));

                    opDone();
                }

            } else {

                line("NO CCCD for " +
                        shortUuid(c.getUuid()));

                opDone();
            }
        });
    }

    /*
     * ------------------------------------------------------------------
     * Standard Bluetooth SIG services - Heart Rate and Device
     * Information. These require no command guessing: Heart Rate
     * is a plain subscribe (reuses the existing subscribe() method
     * above), Device Information is a set of plain reads.
     * ------------------------------------------------------------------
     */

    private void subscribeHeartRateIfPresent(BluetoothGatt g) {

        BluetoothGattService hr = g.getService(hrService);

        if (hr == null) {
            return;
        }

        BluetoothGattCharacteristic c =
                hr.getCharacteristic(hrMeasurement);

        if (c == null) {
            return;
        }

        line("Heart Rate Service found - subscribing");
        subscribe(g, c);
    }

    private void subscribeServiceChangedIfPresent(BluetoothGatt g) {

        BluetoothGattService gatt1801 = g.getService(gattService);

        if (gatt1801 == null) {
            return;
        }

        BluetoothGattCharacteristic c =
                gatt1801.getCharacteristic(serviceChangedChar);

        if (c == null) {
            return;
        }

        line("Generic Attribute Service Changed found - subscribing " +
                "(never watched before this point)");
        subscribe(g, c);
    }

    private void readBatteryLevelIfPresent(BluetoothGatt g) {

        BluetoothGattService batt = g.getService(battService);

        if (batt == null) {
            return;
        }

        BluetoothGattCharacteristic c =
                batt.getCharacteristic(battLevelChar);

        if (c == null) {
            return;
        }

        line("Battery Service found - reading level explicitly " +
                "(never read before this point, only subscribed)");
        queueRead(g, c);
    }

    /*
     * Re-reads battery level every 20s for the life of the connection,
     * not just once at connect - low probability of reacting to touch,
     * but a single reading can't show a differential at all. Piggybacks
     * on the same rssiMonitoringActive flag rather than adding a second
     * one, since both should run for exactly the same lifetime.
     */
    private void schedulePeriodicBatteryRead(BluetoothGatt g) {

        if (!rssiMonitoringActive) {
            return;
        }

        readBatteryLevelIfPresent(g);

        mainH.postDelayed(() -> {
            if (gatt != null && rssiMonitoringActive) {
                schedulePeriodicBatteryRead(gatt);
            }
        }, 20000);
    }

    private void readDeviceInfoIfPresent(BluetoothGatt g) {

        BluetoothGattService dis = g.getService(disService);

        if (dis == null) {
            return;
        }

        line("Device Information Service found - reading");

        queueRead(g, dis.getCharacteristic(manufacturerNameChar));
        queueRead(g, dis.getCharacteristic(modelNumberChar));
        queueRead(g, dis.getCharacteristic(serialNumberChar));
        queueRead(g, dis.getCharacteristic(hardwareRevisionChar));
        queueRead(g, dis.getCharacteristic(firmwareRevisionChar));
        queueRead(g, dis.getCharacteristic(systemIdChar));
        queueRead(g, dis.getCharacteristic(pnpIdChar));
    }

    private void queueRead(
            BluetoothGatt g,
            BluetoothGattCharacteristic c) {

        if (c == null) {
            return;
        }

        if (Build.VERSION.SDK_INT >= 31 &&
                checkSelfPermission(
                        Manifest.permission
                                .BLUETOOTH_CONNECT)
                        != PackageManager.PERMISSION_GRANTED) {

            return;
        }

        enqueue(() -> {

            if (!g.readCharacteristic(c)) {

                line("readCharacteristic() rejected (" +
                        c.getUuid() + ")");

                opDone();
            }
        });
    }

    private String deviceInfoLabel(UUID u) {

        if (manufacturerNameChar.equals(u)) return "Manufacturer Name";
        if (modelNumberChar.equals(u)) return "Model Number";
        if (serialNumberChar.equals(u)) return "Serial Number";
        if (hardwareRevisionChar.equals(u)) return "Hardware Revision";
        if (firmwareRevisionChar.equals(u)) return "Firmware Revision";
        if (systemIdChar.equals(u)) return "System ID";
        if (pnpIdChar.equals(u)) return "PnP ID";

        return null;
    }

    /*
     * System ID and PnP ID are structured binary fields, not text -
     * decoding them as UTF-8 (like the other five DIS strings) would
     * just produce garbage. PnP ID especially is worth decoding
     * properly: Vendor ID Source(1) + Vendor ID(2 LE) +
     * Product ID(2 LE) + Product Version(2 LE), 7 bytes total - a
     * real candidate for the machine-readable "variant" NOOP's own
     * DIS-attestation check (issue #891) inspects.
     */
    private void logStructuredDeviceInfo(
            UUID uuid,
            String label,
            byte[] value) {

        line(label + ": (" + Protocol.hex(value) + ")");
        logRaw("DEVICE_INFO " + label + "_hex=" + Protocol.hex(value));

        if (pnpIdChar.equals(uuid) && value.length >= 7) {

            int vendorIdSource = value[0] & 0xff;
            int vendorId = (value[1] & 0xff) | ((value[2] & 0xff) << 8);
            int productId = (value[3] & 0xff) | ((value[4] & 0xff) << 8);
            int productVersion = (value[5] & 0xff) |
                    ((value[6] & 0xff) << 8);

            String detail = String.format(
                    "  vendorIdSource=0x%02X vendorId=0x%04X " +
                            "productId=0x%04X productVersion=0x%04X",
                    vendorIdSource, vendorId, productId, productVersion);

            line(detail);
            logRaw("DEVICE_INFO PnP_ID" + detail);
        }
    }

    private void handleCharacteristicRead(
            BluetoothGattCharacteristic c,
            byte[] value,
            int status) {

        if (status == BluetoothGatt.GATT_SUCCESS) lastStrapRxMs = System.currentTimeMillis();   // 0.7.3: link watchdog

        if (battLevelChar.equals(c.getUuid()) && status == BluetoothGatt.GATT_SUCCESS
                && value != null && value.length > 0) {
            noteBattery(value[0] & 0xff, "read");
        }

        String label = deviceInfoLabel(c.getUuid());

        if (label != null) {

            if (status == BluetoothGatt.GATT_SUCCESS && value != null) {

                if (systemIdChar.equals(c.getUuid()) ||
                        pnpIdChar.equals(c.getUuid())) {

                    logStructuredDeviceInfo(c.getUuid(), label, value);

                } else {

                    String text = new String(
                            value,
                            java.nio.charset.StandardCharsets.UTF_8);

                    line(label + ": \"" + text + "\" (" +
                            Protocol.hex(value) + ")");

                    logRaw("DEVICE_INFO " + label + "=" + text);
                    try { StrapData.noteDeviceInfo(this, label, text); } catch (Throwable ignored) { }      // 0.74.0: the Strap data page shows firmware, board and model
                }

            } else {

                line(label + ": read failed status=" + status);
            }
        }

        opDone();
    }

    /*
     * Standard Bluetooth SIG Heart Rate Measurement format:
     * byte 0 = flags (bit 0 selects 8-bit vs 16-bit HR value),
     * byte 1 (+2) = the heart rate value itself.
     */
    private void parseHeartRate(byte[] value) {

        if (value.length < 2) {
            return;
        }

        int flags = value[0] & 0xff;
        boolean is16Bit = (flags & 0x01) != 0;

        int hr;

        if (is16Bit && value.length >= 3) {
            hr = (value[1] & 0xff) | ((value[2] & 0xff) << 8);
        } else {
            hr = value[1] & 0xff;
        }

        line("HEART RATE: " + hr + " bpm");
        logRaw("HEART_RATE bpm=" + hr + " raw=" + Protocol.hex(value));
        LiveHr.onNotification(getApplicationContext(), value);   // 0.11.0: kept all day for the Heart tab and graph
    }

    /*
     * ------------------------------------------------------------------
     * Timestamp scan
     * ------------------------------------------------------------------
     */

    private void scanForTimestamps(
            byte[] value) {

        long now =
                System.currentTimeMillis() / 1000L;

        long lo =
                now - 7L * 86400L;

        long hi =
                now + 7L * 86400L;

        for (int i = 0;
             i + 4 <= value.length;
             i++) {

            long v =
                    Protocol.u32le(
                            value,
                            i);

            if (v > lo && v < hi) {

                line(String.format(
                        "TS-CANDIDATE @%d: %d (%s)",
                        i,
                        v,
                        new Date(v * 1000L)));
            }
        }
    }

    /*
     * ------------------------------------------------------------------
     * UI
     * ------------------------------------------------------------------
     */

    @Override
    protected void onCreate(Bundle b) {
        StartupClock.mark(StartupClock.MAIN_CREATE);  // 0.67.0
        CrashLog.install(this);                       // 0.19.0
        AnrTrace.startWatchdog(this);                 // 0.113.0: main-thread stall watchdog (once per process, main process only)
        ScaleSetting.load(this);                      // 0.54.0: the ECG scale (one versioned setting)
        EcgScenario.load(this);                       // 0.79.0: the strap model of the headline QT
        GraphSettings.load(this);                     // 0.100.0: live graph gain, low-pass, stabiliser

        super.onCreate(b);
        try { if (headless == null || !headless.ecgSessionRunning) QuietPhone.end(this); } catch (Throwable ignored) { }      // 0.57.0: if the app was killed in the middle of a quiet-phone reading, put the notification filter back

        // 0.15.0: an invisible launch whose only job is to own the strap link (see LinkHostActivity)
        final boolean hostOnly = getIntent() != null && getIntent().getBooleanExtra("host_only", false);
        HealthActivity.Opening.noteLaunch(getIntent(), b == null, hostOnly);      // 0.149.0 W: a launcher cold start, noted in memory for Today's opening screen (read-only; the hand-off below is unchanged)
        if (hostOnly && headless != null && headless != this) { passThrough = true; finish(); return; }     // a link is already held
        DayLogService.ensure(this);        // 0.15.1: the logger service must be running or Android ends the app on a swipe

        // 0.13.4: reopening the app after a swipe-away must NOT drop a strap link that the closed screen is still holding (that cost about
        // 20 s of OFFLINE every time). With the logger on and a held link, this launch only hands the screen to the heart app and ends; the
        // held link keeps running. Old screens (ECG start, saved report, "stay") still take over the link as before.
        {
            android.content.Intent pi = getIntent();
            boolean wantsOldNow = pi != null && (pi.getBooleanExtra("stay", false) || pi.getBooleanExtra("start_ecg", false) || pi.getStringExtra("open_report") != null);
            if (b == null && !wantsOldNow && headless != null && headless != this && DayLog.enabled(this)) {
                passThrough = true;
                noteLink("kept", true);
                startActivity(new android.content.Intent(this, HealthActivity.class));
                overridePendingTransition(0, 0);
                requestReconnect(this);          // if the held link is down, try now instead of waiting for the next tick
                finish();
                return;
            }
        }

        final MainActivity kept = headless;    // 0.5.12: a screen closed by a swipe-away may still hold the strap link
        if (kept != null && kept != this) { headless = null; kept.retireHeadless("a new screen opened"); noteLink("rebuilt", true); }
        else if (b == null) noteLink("fresh", true);          // nothing held a link: the process was new (killed, or first start)
        instance = this;
        glueInit146();      // 0.146.0 GLUE: the B2 key-line sink, BatteryRunner's host (copy A), the guided test's pull interval
        mainH.postDelayed(() -> EcgRefill1511.start(this, this), 45000L);      // 0.151.1 READFIX: once, in the background
        mainH.postDelayed(dayLogTick, DayLog.enabled(this) ? 3000L : 20000L);   // 0.13.4: reconnect within seconds, not 20 s

        adapter =
                ((BluetoothManager)
                        getSystemService(
                                BLUETOOTH_SERVICE))
                        .getAdapter();

        {                                                                       // 0.67.0: a plain launch only hands the screen to HealthActivity: build the old layers, but do not lay them out or draw them
            android.content.Intent hi = getIntent();
            boolean wantsOldHere = hi != null && (hi.getBooleanExtra("stay", false) || hi.getBooleanExtra("start_ecg", false) || hi.getStringExtra("open_report") != null);
            NewLookActivity.handoffLaunch = b == null && !wantsOldHere && !hostOnly;
        }
        buildUi();
        StartupClock.mark(StartupClock.MAIN_UI);      // 0.67.0
        requestPerms();

        initRawLogFile();

        /*
         * 0.9.3: this class owns the strap connection and the day logger, so it must start first (it is the launcher again).
         * On a fresh start it hands the screen to the new heart-first app at once and stays underneath, connected. The old
         * screens are one tap away ("Older screens"), and a saved report or "Start an ECG reading" asks for them with extras.
         */
        {
            android.content.Intent li = getIntent();
            boolean wantsOld = li != null && (li.getBooleanExtra("stay", false) || li.getBooleanExtra("start_ecg", false) || li.getStringExtra("open_report") != null);
            if (b == null && !wantsOld && !hostOnly) {
                startActivity(new android.content.Intent(this, HealthActivity.class));
                overridePendingTransition(0, 0);
            }
        }
        if (hostOnly) {
            noteLink("host", true);
            logRaw("LINK_HOST started: invisible, owns the strap link, ends itself in 8 s");
            try {
                getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE | android.view.WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE);
                getWindow().getDecorView().setAlpha(0f);
            } catch (Throwable ignored) { }
            overridePendingTransition(0, 0);
            mainH.postDelayed(new Runnable() { @Override public void run() { finish(); } }, 8000L);
        }

        line("Raw log file: " +
                rawLogFile.getAbsolutePath());

        registerReceiver(
                bondReceiver,
                new IntentFilter(
                        BluetoothDevice
                                .ACTION_BOND_STATE_CHANGED));
        registerReceiver(btStateReceiver, new IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED));   // 0.5.7
    }

    /*
     * ------------------------------------------------------------------
     * NEW ECG SCREEN - a real, polished capture view: a live-sweeping
     * waveform, a live HR readout from a lightweight real-time beat
     * detector, elapsed time, and a single clear start/stop control.
     * Wired directly to the exact, proven sequence confirmed working
     * on hardware: prepare (SELECT_WRIST -> 139 -> 125) -> START
     * (ABORT_HISTORICAL(20) -> 124=2), and a clean three-step stop
     * (124=1 -> 139=0 -> 125=0) - nothing here is a new, untested
     * command sequence, only new presentation around it.
     * ------------------------------------------------------------------
     */
    private FrameLayout buildEcgScreen() {

        FrameLayout container = new FrameLayout(this);
        container.setBackgroundColor(0xFF0A0E14);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(28, 40, 28, 28);

        LinearLayout topRow = new LinearLayout(this);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);

        Button backBtn = new Button(this);
        backBtn.setText("< BACK");
        backBtn.setTextSize(13);
        backBtn.setBackgroundColor(0xFF1A2230);
        backBtn.setTextColor(0xFFB8C4D9);
        backBtn.setOnClickListener(v -> showEcgScreen(false));
        topRow.addView(backBtn,
                new LinearLayout.LayoutParams(-2, -2));

        TextView heading = new TextView(this);
        heading.setText("  ECG");
        heading.setTextSize(22);
        heading.setTextColor(0xFFEAF2FF);
        heading.setTypeface(null, android.graphics.Typeface.BOLD);
        LinearLayout.LayoutParams headingLp =
                new LinearLayout.LayoutParams(0, -2, 1f);
        headingLp.gravity = Gravity.CENTER_VERTICAL;
        topRow.addView(heading, headingLp);

        ecgOfficialMode = getSharedPreferences("labrador_ecg_control", MODE_PRIVATE)
                .getBoolean("ecg_mode_official", false);
        ecgModeButton = new Button(this);
        ecgModeButton.setTextSize(12);
        ecgModeButton.setBackgroundColor(0xFF1A2230);
        ecgModeButton.setTextColor(0xFFB8C4D9);
        updateEcgModeButton();
        ecgModeButton.setOnClickListener(v -> {
            if (ecgSessionRunning) {
                ecgStatusText.setText("Stop the current recording to change mode");
                return;
            }
            ecgOfficialMode = !ecgOfficialMode;
            getSharedPreferences("labrador_ecg_control", MODE_PRIVATE).edit()
                    .putBoolean("ecg_mode_official", ecgOfficialMode).apply();
            updateEcgModeButton();
        });
        // 0.3.5: LONG-PRESS the mode button to pick a one-run sequence test (asked for in ryanbr/noop#891): 139 OFF = stored
        // R16 but no live R17 expected, 125 OFF = live R17 but nothing stored expected. It resets to FULL after that run.
        // Deliberately no new view, so the new look's child indexes are untouched.
        ecgModeButton.setOnLongClickListener(v -> {
            if (ecgSessionRunning) {
                ecgStatusText.setText("Stop the current recording to change the test sequence");
                return true;
            }
            ecgSeqVariant = (ecgSeqVariant + 1) % 5;
            updateEcgModeButton();
            ecgStatusText.setText(ecgSeqVariant == 0
                    ? "Normal sequence (139 on, 125 on, 124 start)"
                    : ecgSeqVariant == 1
                    ? "TEST for the next run only: 139 OFF (expect stored R16 but no live R17). Use RESEARCH mode."
                    : ecgSeqVariant == 2
                    ? "TEST for the next run only: 125 OFF (expect live R17 but nothing stored). Use RESEARCH mode."
                    : ecgSeqVariant == 3
                    ? "TEST for the next run only: wrist select 1 instead of 2 (does the trace or verdict change?). Use RESEARCH mode."
                    : "TEST for the next run only: 124=3 is sent 45 s after the start (what does the strap do?). Use RESEARCH mode.");
            return true;
        });
        topRow.addView(ecgModeButton,
                new LinearLayout.LayoutParams(-2, -2));

        // 0.3.0: battery readout, child 3 of the top row so the new look's indexes 0..2 still match
        batteryText = new TextView(this);
        batteryText.setTextSize(12);
        batteryText.setPadding(12, 0, 4, 0);
        LinearLayout.LayoutParams battLp = new LinearLayout.LayoutParams(-2, -2);
        battLp.gravity = Gravity.CENTER_VERTICAL;
        topRow.addView(batteryText, battLp);
        refreshBatteryText();

        col.addView(topRow,
                new LinearLayout.LayoutParams(-1, -2));

        Space sp1 = new Space(this);
        col.addView(sp1, new LinearLayout.LayoutParams(-1, 24));

        // status / instruction line
        ecgStatusText = new TextView(this);
        ecgStatusText.setText(
                "Two fingers on the metal clasp, then tap Start");
        ecgStatusText.setTextSize(14);
        ecgStatusText.setTextColor(0xFF8FA1BD);
        col.addView(ecgStatusText,
                new LinearLayout.LayoutParams(-1, -2));

        ecgStrapVerdictText = new TextView(this);
        ecgStrapVerdictText.setTextSize(13);
        ecgStrapVerdictText.setTextColor(0xFFB8C4D9);
        LinearLayout.LayoutParams strapLp = new LinearLayout.LayoutParams(-1, -2);
        strapLp.topMargin = 8;
        col.addView(ecgStrapVerdictText, strapLp);

        Space sp2 = new Space(this);
        col.addView(sp2, new LinearLayout.LayoutParams(-1, 18));

        // the live waveform, in a nicely framed card
        LinearLayout waveformCard = new LinearLayout(this);
        waveformCard.setOrientation(LinearLayout.VERTICAL);
        waveformCard.setBackgroundColor(0xFF0A0E14);
        waveformCard.setPadding(4, 4, 4, 4);

        ecgWaveformView = new EcgWaveformView(this);
        final int graphH = Math.max(520, (int) (getResources().getDisplayMetrics().density * 300f));      // 0.47.0: 300 dp (it was 520 px, about 130 dp on this phone)
        waveformCard.addView(ecgWaveformView,
                new LinearLayout.LayoutParams(-1, graphH));

        // 0.17.0: the 500 Hz live graph (frames from command 126) sits in the same card; it is shown while live raw frames arrive
        live500View = new Live500View(this);
        live500View.setVisibility(View.GONE);
        live500View.setStaleCallback(() -> updateGraphSource(false));
        waveformCard.addView(live500View, new LinearLayout.LayoutParams(-1, graphH));
        graphSourceLabel = new TextView(this);
        graphSourceLabel.setTextSize(12);
        graphSourceLabel.setTextColor(0xFF8FA1BD);
        graphSourceLabel.setPadding(8, 10, 8, 6);
        graphSourceLabel.setVisibility(View.GONE);
        graphSourceLabel.setOnClickListener(x -> {
            SharedPreferences cc = getSharedPreferences("labrador_ecg_control", MODE_PRIVATE);
            cc.edit().putBoolean("ecg_view500", !cc.getBoolean("ecg_view500", true)).apply();
            updateGraphSource(Live500.isLive(System.currentTimeMillis()));
        });
        waveformCard.addView(graphSourceLabel, new LinearLayout.LayoutParams(-1, -2));

        col.addView(waveformCard,
                new LinearLayout.LayoutParams(-1, -2));

        Space sp3 = new Space(this);
        col.addView(sp3, new LinearLayout.LayoutParams(-1, 24));

        // live HR + elapsed time row
        LinearLayout statsRow = new LinearLayout(this);
        statsRow.setOrientation(LinearLayout.HORIZONTAL);

        LinearLayout hrBlock = new LinearLayout(this);
        hrBlock.setOrientation(LinearLayout.VERTICAL);
        hrBlock.setGravity(Gravity.CENTER_HORIZONTAL);

        ecgHrText = new TextView(this);
        ecgHrText.setText("--");
        ecgHrText.setTextSize(42);
        ecgHrText.setTextColor(0xFF39FF6A);
        ecgHrText.setTypeface(null, android.graphics.Typeface.BOLD);
        ecgHrText.setGravity(Gravity.CENTER);
        hrBlock.addView(ecgHrText,
                new LinearLayout.LayoutParams(-2, -2));

        TextView hrLabel = new TextView(this);
        hrLabel.setText("BPM (live estimate)");
        hrLabel.setTextSize(11);
        hrLabel.setTextColor(0xFF5A6B85);
        hrLabel.setGravity(Gravity.CENTER);
        hrBlock.addView(hrLabel,
                new LinearLayout.LayoutParams(-2, -2));

        statsRow.addView(hrBlock,
                new LinearLayout.LayoutParams(0, -2, 1f));

        LinearLayout timeBlock = new LinearLayout(this);
        timeBlock.setOrientation(LinearLayout.VERTICAL);
        timeBlock.setGravity(Gravity.CENTER_HORIZONTAL);

        ecgElapsedText = new TextView(this);
        ecgElapsedText.setText("0:00");
        ecgElapsedText.setTextSize(42);
        ecgElapsedText.setTextColor(0xFFEAF2FF);
        ecgElapsedText.setTypeface(null, android.graphics.Typeface.BOLD);
        ecgElapsedText.setGravity(Gravity.CENTER);
        timeBlock.addView(ecgElapsedText,
                new LinearLayout.LayoutParams(-2, -2));

        TextView timeLabel = new TextView(this);
        timeLabel.setText("ELAPSED");
        timeLabel.setTextSize(11);
        timeLabel.setTextColor(0xFF5A6B85);
        timeLabel.setGravity(Gravity.CENTER);
        timeBlock.addView(timeLabel,
                new LinearLayout.LayoutParams(-2, -2));

        statsRow.addView(timeBlock,
                new LinearLayout.LayoutParams(0, -2, 1f));

        col.addView(statsRow,
                new LinearLayout.LayoutParams(-1, -2));

        Space sp4 = new Space(this);
        col.addView(sp4, new LinearLayout.LayoutParams(-1, 32));

        // the single start/stop control
        ecgStartStopButton = new Button(this);
        ecgStartStopButton.setText("START ECG");
        ecgStartStopButton.setTextSize(17);
        ecgStartStopButton.setTypeface(null, android.graphics.Typeface.BOLD);
        ecgStartStopButton.setBackgroundColor(0xFF39FF6A);
        ecgStartStopButton.setTextColor(0xFF0A0E14);
        ecgStartStopButton.setPadding(0, 36, 0, 36);
        ecgStartStopButton.setOnClickListener(v -> onEcgStartStopTapped());
        col.addView(ecgStartStopButton,
                new LinearLayout.LayoutParams(-1, -2));

        Space sp5 = new Space(this);
        col.addView(sp5, new LinearLayout.LayoutParams(-1, 14));

        // 0.1.8: tap while recording to label what you are doing; each tap is logged and drawn on the saved image
        TextView markLabel = new TextView(this);
        markLabel.setText("MARK WHAT YOU ARE DOING (tap during a recording)");
        markLabel.setTextSize(11);
        markLabel.setTextColor(0xFF5A6B85);
        col.addView(markLabel, new LinearLayout.LayoutParams(-1, -2));
        col.addView(markRow("LIFT", "BACK", "LIGHT", "FIRM"), new LinearLayout.LayoutParams(-1, -2));
        // 0.3.0: row 2 and the new strap row share one child, so the new look's child indexes are unchanged
        LinearLayout markRow2Box = new LinearLayout(this);
        markRow2Box.setOrientation(LinearLayout.VERTICAL);
        markRow2Box.addView(markRow("BR ON", "BR OFF", "SHAKE", "STILL"), new LinearLayout.LayoutParams(-1, -2));
        markRow2Box.addView(markRow("LOOSEN", "TIGHTEN", "STRAP OFF", "STRAP ON"), new LinearLayout.LayoutParams(-1, -2));
        col.addView(markRow2Box, new LinearLayout.LayoutParams(-1, -2));
        Button cuffButton = new Button(this);
        cuffButton.setText("CUFF READING...");
        cuffButton.setTextSize(13);
        cuffButton.setTextColor(0xFFFFD27F);
        cuffButton.setBackgroundColor(0xFF2A2210);
        cuffButton.setOnClickListener(v -> showCuffDialog());
        LinearLayout.LayoutParams cuffLp = new LinearLayout.LayoutParams(-1, -2);
        cuffLp.topMargin = 8;
        col.addView(cuffButton, cuffLp);
        Space sp5b = new Space(this);
        col.addView(sp5b, new LinearLayout.LayoutParams(-1, 14));

        /*
         * Rhythm-regularity result - shown only after a session ends
         * with enough clean beats. A real Poincaré-plot analysis
         * (SD1/SD2), the same general technique behind Apple Watch's
         * own published AFib-detection method, computed here as an
         * honest, descriptive, non-diagnostic personal-project result
         * rather than a validated clinical classification.
         */
        ecgRhythmResultText = new TextView(this);
        ecgRhythmResultText.setText("");
        ecgRhythmResultText.setTextSize(13);
        ecgRhythmResultText.setTextColor(0xFFB8C4D9);
        ecgRhythmResultText.setGravity(Gravity.CENTER);
        ecgRhythmResultText.setLineSpacing(6, 1f);
        LinearLayout.LayoutParams rhythmLp =
                new LinearLayout.LayoutParams(-1, -2);
        rhythmLp.topMargin = 20;
        rhythmLp.bottomMargin = 20;
        col.addView(ecgRhythmResultText, rhythmLp);

        ecgStoredResultText = new TextView(this);
        ecgStoredResultText.setTextSize(13);
        ecgStoredResultText.setTextColor(0xFFB8C4D9);
        ecgStoredResultText.setGravity(Gravity.CENTER);
        ecgStoredResultText.setLineSpacing(6, 1f);
        LinearLayout.LayoutParams storedLp = new LinearLayout.LayoutParams(-1, -2);
        storedLp.bottomMargin = 20;
        col.addView(ecgStoredResultText, storedLp);

        TextView disclaimer = new TextView(this);
        disclaimer.setText(
                "Research instrumentation, not a medical device. Not " +
                        "a diagnosis. Does not detect any heart " +
                        "condition.");
        disclaimer.setTextSize(11);
        disclaimer.setTextColor(0xFF4A5568);
        disclaimer.setGravity(Gravity.CENTER);
        col.addView(disclaimer,
                new LinearLayout.LayoutParams(-1, -2));

        ScrollView scroller = new ScrollView(this);
        scroller.addView(col);
        container.addView(scroller,
                new FrameLayout.LayoutParams(-1, -1));

        return container;
    }

    /** Shows or hides the new ECG screen over the existing debug UI. */
    private void showEcgScreen(boolean show) {
        ecgScreenActive = show;
        ecgScreenContainer.setVisibility(
                show ? View.VISIBLE : View.GONE);
        if (!show && ecgSessionRunning) {
            // leaving mid-session doesn't stop the strap, just the
            // screen - the underlying send/listen logic is unaffected,
            // matching how every other test button in this app behaves
        }

        /*
         * Keep the screen awake for the duration of the ECG screen -
         * a real, confirmed cause of session fragmentation (this
         * project's own last session: contact lost reaching to
         * unlock the phone mid-hold). Only applied while this screen
         * is the one showing, and cleared the moment it's left, so
         * the rest of the app is unaffected.
         */
        if (show) {
            getWindow().addFlags(
                    android.view.WindowManager.LayoutParams
                            .FLAG_KEEP_SCREEN_ON);
        } else {
            getWindow().clearFlags(
                    android.view.WindowManager.LayoutParams
                            .FLAG_KEEP_SCREEN_ON);
        }
    }

    private void onEcgStartStopTapped() {

        if (gatt == null || cmdWrite == null) {
            ecgStatusText.setText(
                    "Not connected - tap SCAN/CONNECT first, then " +
                            "come back here");
            return;
        }

        if (!ecgSessionRunning && readingWaits146()) return;      // 0.146.0 RWAIT: a timed capture that ends within 122 s: the start waits (shown, cancellable)
        if (!ecgSessionRunning) rawPauseForReading146();      // 0.146.0 RAWPAUSE: FIX146 (BLE R2): a running raw capture is paused (its own 82) before the reading, resumed after it
        if (!ecgSessionRunning) {
            startEcgScreenSession();
        } else {
            stopEcgScreenSession();
        }
    }

    // ------------------------------------------------------------------ all-day logger (v0.5.0)
    // The strap keeps one summary record per second in its own flash. While the logger is on, this tick (once a minute)
    // reconnects to the last strap if the link dropped, pulls the history every N minutes when nothing else is running,
    // decodes any finished capture file into the day-log database, and samples the phone's light and pressure.

    static MainActivity instance;
    /** 0.5.12: the closed screen that is still running the logger and holding the strap link (see onDestroy), or null. */
    static MainActivity headless;
    private long dayLogLastReconnectMs = 0L;
    private long dayLogBackoffMs = 60000L;
    private int dayLogTickCount = 0;
    private long dayLogStuckSinceMs = 0L;
    /** True while a logger-started pull runs: the per-record log lines (about 1 MB per hour of data) are skipped. */
    private volatile boolean dayLogQuiet = false;

    private final Runnable dayLogTick = new Runnable() {
        @Override public void run() {
            if (headless == MainActivity.this && !DayLog.enabled(MainActivity.this)) {   // 0.5.12: logger switched off while the screen is closed
                headless = null;
                retireHeadless("logger turned off");
                return;
            }
            if (headless == MainActivity.this && ecgSessionRunning) stopEcgBecauseScreenClosed();      // 0.22.1
            tick146();      // 0.146.0 NIGHTCON: B1 the console kept while the day logger is on; B2 the day's unknown-frame count
            try { dayLogTickBody(); } catch (Throwable t) { logRaw("DAYLOG_TICK_ERROR " + t); }
            mainH.postDelayed(this, 60000L);
        }
    };

    /** 0.5.12: ends the logger loop and strap link of a closed screen that was kept running. */
    private void retireHeadless(String why) {
        logRaw("HEADLESS_RETIRE " + why);
        mainH.removeCallbacks(dayLogTick);
        try { unregisterReceiver(bondReceiver); } catch (Exception ignored) { }
        try { unregisterReceiver(btStateReceiver); } catch (Exception ignored) { }
        try { if (gatt != null) gatt.close(); } catch (Exception ignored) { }
        gatt = null;
        cmdWrite = null;
    }

    /** 0.20.0: for the Today screen: null when no pull is running, otherwise a short progress text. */
    static String pullStatus() {
        MainActivity m = instance != null ? instance : headless;
        if (m == null || !m.pullAckActive) return null;
        long s = Math.max(0L, (System.currentTimeMillis() - m.pullStartMs) / 1000L);
        return s + " s" + (m.historyEndsAcked > 0 ? ", " + m.historyEndsAcked + " chunks" : "");
    }

    // 0.27.1: read the strap's eight named device settings, READ-ONLY (GET_DEVICE_CONFIG_VALUE 121: revision 1 + the key, NUL-padded to 32 bytes).
    // Key list and meanings from NOOP docs/PROTOCOL_CONFIGURATION.md; cont_collection_mode = 1 would store optical and motion data continuously.
    static final String[] DEVICE_KEYS = {"sigproc_wear_detect", "enable_rfid", "max_collection_backlog", "cont_collection_mode",
            "whoop_live_hr_in_adv_ind_pkt", "whoop_live_2_hrm_devices", "enable_raw_data_w_ecg", "dorset_detection_period_min"};
    static final java.util.Map<String, String> deviceSettings = new java.util.concurrent.ConcurrentHashMap<>();
    static volatile long deviceSettingsAskedMs;

    void readDeviceSettings() {
        if (gatt == null || cmdWrite == null) { logRaw("DEVICE_SETTINGS_READ not connected"); return; }
        deviceSettings.clear(); deviceSettingsAskedMs = System.currentTimeMillis();
        logRaw("DEVICE_SETTINGS_READ_BEGIN keys=" + DEVICE_KEYS.length + " (read-only, command 121)");
        for (int i = 0; i < DEVICE_KEYS.length; i++) {
            final String key = DEVICE_KEYS[i];
            mainH.postDelayed(() -> {
                byte[] p = new byte[33]; p[0] = 0x01; byte[] k = key.getBytes(java.nio.charset.StandardCharsets.US_ASCII);
                System.arraycopy(k, 0, p, 1, Math.min(31, k.length));
                sendPuffinPayload(121, p, "GET_DEVICE_CONFIG_VALUE(" + key + ")");
            }, 700L * i);
        }
    }

    /** 0.51.0 (build brief item 1): read-only scan of the strap's own setting names and values. 0 = started, 1 = not connected, 2 = a reading runs, 3 = a scan runs. */
    static int requestStrapConfigScan() {
        final MainActivity m = instance != null ? instance : headless;
        if (m == null || m.gatt == null || m.cmdWrite == null) return 1;
        if (m.ecgSessionRunning) return 2;
        if (StrapConfigScan.active() || InReadingProbe.active()) return 3;
        final java.io.File dir = m.getExternalFilesDir(null);
        m.mainH.post(new Runnable() { @Override public void run() {
            StrapConfigScan.start(dir, new StrapConfigScan.Io() {
                @Override public void send(int cmd, byte[] body, String name) { if (cmd == 115 || cmd == 116 || cmd == 117 || cmd == 118 || cmd == 121 || cmd == 128) m.sendPuffinPayload(cmd, body, name); }      // nothing else is ever sent from here
                @Override public void later(Runnable r, long ms) { m.mainH.postDelayed(r, ms); }
                @Override public void cancel(Runnable r) { m.mainH.removeCallbacks(r); }
            });
        } });
        return 0;
    }

    static boolean requestDeviceSettings() {
        final MainActivity m = instance != null ? instance : headless;
        if (m == null || m.gatt == null || m.cmdWrite == null) return false;
        m.mainH.post(new Runnable() { @Override public void run() { m.readDeviceSettings(); } });
        return true;
    }

    /** 0.106.0: read-only AFE probe (GET opcodes 26 / 40 / 42 / 44). 0 = started, 1 = not connected, 2 = a reading runs, 3 = a probe runs. */
    static int requestAfeRead() {
        final MainActivity m = instance != null ? instance : headless;
        if (m == null || m.gatt == null || m.cmdWrite == null) return 1;
        if (m.ecgSessionRunning) return 2;
        // was: if (AfeReadProbe.active() || OpcodeReadProbe.active() || InReadingProbe.active()) return 3;      // 0.146.0 PROBE62 (was)
        if (AfeReadProbe.active() || OpcodeReadProbe.active() || InReadingProbe.active() || WindowProbe.active()) return 3;      // 0.146.0 PROBE62: one read probe at a time
        final java.io.File dir = m.getExternalFilesDir(null);
        m.mainH.post(new Runnable() { @Override public void run() {
            AfeReadProbe.start(dir, new AfeReadProbe.Io() {
                @Override public void send(int cmd, byte[] body, String name) { if (cmd == 26 || cmd == 34 || cmd == 40 || cmd == 42 || cmd == 44 || cmd == 84 || cmd == 98) m.sendPuffinPayload(cmd, body, name); }      // read-only GET opcodes only
                @Override public void later(Runnable r, long ms) { m.mainH.postDelayed(r, ms); }
                @Override public void cancel(Runnable r) { m.mainH.removeCallbacks(r); }
            });
        } });
        return 0;
    }

    /** 0.111.0: read-only opcode probe (OpcodeReadProbe: GETs 1, 2, 11, 26, 40, 42, 44, 62, 67, 76, 80, 84, 98, 141, 147, 152 with documented bodies; nothing is written). 0 = started, 1 = not connected, 2 = a reading runs, 3 = a probe runs. */
    static int requestOpcodeProbe() {
        final MainActivity m = instance != null ? instance : headless;
        if (m == null || m.gatt == null || m.cmdWrite == null) return 1;
        if (m.ecgSessionRunning) return 2;
        // was: if (AfeReadProbe.active() || OpcodeReadProbe.active() || InReadingProbe.active()) return 3;      // 0.146.0 PROBE62 (was)
        if (AfeReadProbe.active() || OpcodeReadProbe.active() || InReadingProbe.active() || WindowProbe.active()) return 3;      // 0.146.0 PROBE62: one read probe at a time
        final java.io.File dir = m.getExternalFilesDir(null);
        m.mainH.post(new Runnable() { @Override public void run() {
            OpcodeReadProbe.start(dir, new OpcodeReadProbe.Io() {
                @Override public void send(int cmd, byte[] body, String name) { if (m.ecgSessionRunning) throw new IllegalStateException("a reading started"); if (OpcodeReadProbe.allows(cmd)) m.sendPuffinPayload(cmd, body, name); }      // read-only GET opcodes only; stops at once when a reading starts
                @Override public void later(Runnable r, long ms) { m.mainH.postDelayed(r, ms); }
                @Override public void cancel(Runnable r) { m.mainH.removeCallbacks(r); }
            });
        } });
        return 0;
    }

    /** 0.115.0: why a restart may not be sent now (0 = it may): 1 no link, 2 a reading or a lead run (running or armed), 3 a probe or settings scan, 4 a history or stored-ECG pull, 5 a restart in flight. */
    private int restartBlockedWhy(long now) {
        if (gatt == null || cmdWrite == null) return 1;
        if (ecgSessionRunning || LeadRun.active() || LeadRun.armPending(now)) return 2;
        // was: if (AfeReadProbe.active() || OpcodeReadProbe.active() || InReadingProbe.active() || StrapConfigScan.active()) return 3;      // 0.146.0 PROBE62 (was)
        if (AfeReadProbe.active() || OpcodeReadProbe.active() || InReadingProbe.active() || StrapConfigScan.active() || WindowProbe.active()) return 3;      // 0.146.0 PROBE62
        if (pullAckActive || pendingEcgStoredAnalysis) return 4;
        return StrapRestart.inFlight(now) ? 5 : 0;
    }

    // 0.151.0 MGLAB begin
    /** What this copy is doing with the strap that the self-check must not run beside, in plain words, "" = nothing. Reads flags only, sends nothing; any thread. */
    static String busy151(long now) {
        if (LeadRun.active() || LeadRun.armPending(now)) return "a lead run is running";
        MainActivity m = instance != null ? instance : headless;
        if (m != null) {
            if (m.ecgSessionRunning) return "an ECG reading is running";
            if (m.pullAckActive || (m.pendingEcgStoredAnalysis && m.gatt != null)) return "the strap's data is coming in";
        }
        if (AfeReadProbe.active() || OpcodeReadProbe.active() || InReadingProbe.active() || StrapConfigScan.active() || WindowProbe.active()) return "a strap check is running";
        return "";
    }
    // 0.151.0 MGLAB end
    /**
     * 0.115.0: one user-confirmed strap restart (Health > You > Research and tests > RESEARCH > "Restart strap"): REBOOT_STRAP 29 with an
     * empty body, the NOOP app's Restart frame (StrapRestart). Returns 0 = queued, else restartBlockedWhy's code; the queued send checks again
     * on the main thread. Opcode 29 passes the guard only inside this one call.
     */
    static int requestStrapRestart() {
        final MainActivity m = instance != null ? instance : headless;
        if (m == null) return 1;
        final long now = System.currentTimeMillis();
        int why = m.restartBlockedWhy(now);
        if (why != 0) return why;
        StrapRestart.lastDone = false; StrapRestart.lastSummary = "";
        m.mainH.post(new Runnable() { @Override public void run() {
            int w = m.restartBlockedWhy(System.currentTimeMillis());      // re-checked on the main thread just before the send (a pull, probe or run may have started)
            if (w != 0) { m.logRaw("STRAP_RESTART refused at send why=" + w); StrapRestart.lastSummary = "Not sent: the link, a reading or lead run, a pull or a probe changed just before the send (code " + w + ")."; StrapRestart.lastDone = true; return; }
            m.logRaw("STRAP_RESTART request opcode=29 body=empty write=withResponse");
            StrapRestart.begin(System.currentTimeMillis());
            try { StrapRestart.sendingNow(true); m.sendPuffinPayload(StrapRestart.OPCODE, new byte[0], "REBOOT_STRAP (restart, user-confirmed)"); }
            finally { StrapRestart.sendingNow(false); }
            m.logRaw("STRAP_RESTART sent");
            m.mainH.postDelayed(new Runnable() { @Override public void run() {
                if (StrapRestart.noDisconnect(System.currentTimeMillis())) m.logRaw("STRAP_RESTART no_disconnect_12s reply=" + StrapRestart.replyCode());
            } }, StrapRestart.NO_DISCONNECT_MS + 200L);
            m.mainH.postDelayed(new Runnable() { @Override public void run() {
                if (StrapRestart.notSettled(System.currentTimeMillis())) m.logRaw("STRAP_RESTART not_settled_60s");
            } }, StrapRestart.SETTLE_MS + 200L);
        } });
        return 0;
    }

    /** 0.112.0: the research switch (Health > You > Research and tests > RESEARCH): read opcodes during the NEXT reading. Default off; the strap's reply to that reading's START switches it off (one reading), a dropped link too. */
    static final String IN_READING_KEY = "research_opcode_inreading";
    private long inReadingHandledFor = -1L;

    /**
     * 0.112.0: the in-reading opcode probe's entry from onCharacteristicChanged (COMMAND_RESPONSE frames only). While a probe runs, every reply goes to it. Otherwise: nothing happens unless the strap's SUCCESS reply to a 124 arrives while a reading is
     * running (and its STOP has not begun), the switch is ON and this reading has not been handled yet; then the switch goes OFF and the probe starts on the main thread (it sends nothing before +12 s). Unarmed: two field tests and one volatile read.
     */
    private void inReadingReply(int cmd, byte[] f) {
        if (InReadingProbe.active()) { InReadingProbe.onReply(cmd, f); return; }
        if (cmd != 124 || f == null || f.length < 13 || (f[12] & 0xFF) != 1) return;
        if (!ecgSessionRunning || ecgStopSent) return;
        final SharedPreferences p = getSharedPreferences("labrador_ecg_control", MODE_PRIVATE);
        if (!p.getBoolean(IN_READING_KEY, false)) return;
        final long readingMs = ecgSessionStartMs;
        if (inReadingHandledFor == readingMs) return;
        if (System.currentTimeMillis() - readingMs > 15000L) return;      // the START reply comes about 2 s after the sequence began; a later 124 reply is the app's own restart in a reading that was already running when the switch was set: stays armed for the NEXT reading
        inReadingHandledFor = readingMs;
        p.edit().putBoolean(IN_READING_KEY, false).apply();
        final long ackMs = System.currentTimeMillis();
        final java.io.File dir = getExternalFilesDir(null);
        final String ver = buildTag();
        mainH.post(new Runnable() { @Override public void run() {
            try {
                String why = null;
                if (AfeReadProbe.active() || OpcodeReadProbe.active()) why = "another read-only probe is running";
                else if (InReadingProbe.start(dir, inReadingIo(), ackMs, ver) == null) why = InReadingProbe.lastRefusal;
                logRaw(why == null ? "INREAD_PROBE_START ackMs=" + ackMs + " (read-only GETs from +12 s)" : "INREAD_PROBE_REFUSED " + why + " (the switch was switched off)");
            } catch (Throwable t) { logRaw("INREAD_PROBE_ERROR " + t); }
        } });
    }

    /** 0.112.0: the strap link dropped: a running in-reading probe ends and the switch goes off. */
    private void inReadingDisarm(String why) {
        InReadingProbe.onDisconnected();
        SharedPreferences p = getSharedPreferences("labrador_ecg_control", MODE_PRIVATE);
        if (p.getBoolean(IN_READING_KEY, false)) { p.edit().putBoolean(IN_READING_KEY, false).apply(); logRaw("INREAD_PROBE_DISARMED why=" + why); }
    }

    /** 0.112.0: the in-reading probe's window on the app: the same send wrapper and write queue as every other probe (sendPuffinPayload), GET opcodes 11 / 26 / 62 / 84 / 147 / 152 only, refused when the reading is not running (except the AFTER set). */
    private InReadingProbe.Io inReadingIo() {
        final MainActivity m = this;
        return new InReadingProbe.Io() {
            @Override public void send(int cmd, byte[] body, String name) {
                if (!InReadingProbe.permitted(cmd, body)) throw new IllegalStateException("opcode " + cmd + " is not on the in-reading probe's list");
                if (m.gatt == null || m.cmdWrite == null) throw new IllegalStateException("not connected");
                if (InReadingProbe.afterPhase() ? m.ecgSessionRunning : !(m.ecgSessionRunning && !m.ecgStopSent)) throw new IllegalStateException("the reading state changed");
                m.sendPuffinPayload(cmd, body, name);
            }
            @Override public void later(Runnable r, long ms) { m.mainH.postDelayed(r, ms); }
            @Override public void cancel(Runnable r) { m.mainH.removeCallbacks(r); }
            @Override public long now() { return System.currentTimeMillis(); }
            @Override public boolean connected() { return m.gatt != null && m.cmdWrite != null; }
            @Override public boolean readingRunning() { return m.ecgSessionRunning && !m.ecgStopSent; }
            @Override public long readingStartMs() { return m.ecgSessionStartMs; }
            @Override public boolean appBusy() { return m.opInFlight || !m.opQueue.isEmpty() || (InReadingProbe.afterPhase() && (m.pullAckActive || m.pendingEcgStoredAnalysis)); }
            @Override public long[] scheduledAppSends() {
                try {
                    long s = m.ecgSessionStartMs;
                    if (s <= 0L) return new long[0];
                    SharedPreferences g = m.getSharedPreferences("labrador_ecg_control", MODE_PRIVATE);
                    java.util.ArrayList<Long> l = new java.util.ArrayList<Long>();
                    if (QuietPhone.imuWanted(g)) { l.add(s + 15000L); l.add(s + 15600L); if (LiveMotion.frames() == 0) { l.add(s + 19800L); l.add(s + 20400L); } }      // 81 and 106 of runRealSequenceWithAbortHistorical, and the revision 1 fallback pair
                    if (g.getInt("ecg_liveraw_mode", 1) == 2) { l.add(s + 16000L); l.add(s + 41000L); }                                                               // the staged 126 on / off
                    long[] out = new long[l.size()];
                    for (int i = 0; i < out.length; i++) out[i] = l.get(i);
                    return out;
                } catch (Throwable t) { return new long[0]; }
            }
        };
    }

    /**
     * 0.43.8: buzz the MG. OpenStrap/protocol lib/src/commands.dart, cmdBuzzGen5Maverick (marked byte-verified there): RUN_HAPTIC_PATTERN_MAVERICK = opcode 19, 12-byte payload
     * [0x01, 47, 152, 0 x 8, overallLoop]; 47 and 152 are the two waveform effects the strap plays for its own notify buzz and wake alarm; overallLoop 1 = one short buzz.
     * (0.43.6 / 0.43.7 sent guessed forms: RUN_ALARM revision 1 does nothing on the 5.0 / MG family, 79 is the WHOOP 4 opcode, and opcode 19 with a 2-byte payload is not this command.)
     * Returns false when the strap link is not ready. The strap's reply and events 60 / 100 are in the log (TX name=BUZZ_...).
     */
    static boolean buzzStrap(final int overallLoop) {
        final MainActivity m = instance != null ? instance : headless;
        if (m == null || m.gatt == null || m.cmdWrite == null) return false;
        final int loop = Math.max(0, Math.min(255, overallLoop));
        m.mainH.post(new Runnable() { @Override public void run() {
            try { m.sendPuffinPayload(19, new byte[] { 0x01, 47, (byte) 152, 0, 0, 0, 0, 0, 0, 0, 0, (byte) loop }, "BUZZ_RUN_HAPTIC_PATTERN_MAVERICK(19) loop " + loop); } catch (Throwable ignored) { }
        } });
        return true;
    }

    /**
     * 0.88.0 EXPERIMENTAL (decode log 436): the strap's OWN alarm, which fires with no phone near. OpenStrap protocol lib/src/commands.dart (commit fbadb5b, 13 Nov 2026), gen5 forms:
     * SET_ALARM_TIME = opcode 66, 21-byte payload [0x04][slot 1..6][unix seconds u32 LE][sub-seconds u16 LE, 1/32768 s][12-byte haptic pattern][alarm type 0]; the pattern is the strap's own wake buzz
     * [47, 152, 0 x 6][loop control u16 = 0][overall loop 7][duration 30 s]. GET_ALARM_TIME = 67 [0x04][slot]. DISABLE_ALARM = 69 [0x02][slot]. OpenStrap marks these as NOT verified for waking a gen5 strap.
     * Slot 1 only. The strap answers in the log (events 56 STRAP_DRIVEN_ALARM_SET, 57 executed, 59 auto-disable, 60 HAPTICS_FIRED). Returns false when the strap link is not ready.
     */
    static boolean strapAlarmSet(final long atMs) {
        final MainActivity m = instance != null ? instance : headless;
        if (m == null || m.gatt == null || m.cmdWrite == null || atMs <= 0L) return false;
        final long sec = atMs / 1000L; final byte[] p = EcgReminder.strapAlarmBody(atMs, 1);
        m.mainH.post(new Runnable() { @Override public void run() {
            try { m.sendPuffinPayload(66, p, "SET_ALARM_TIME_GEN5(66) slot 1 at " + sec); m.sendPuffinPayload(67, new byte[] { 0x04, 0x01 }, "GET_ALARM_TIME_GEN5(67) slot 1"); } catch (Throwable ignored) { }
        } });
        return true;
    }
    static boolean strapAlarmClear() {
        final MainActivity m = instance != null ? instance : headless;
        if (m == null || m.gatt == null || m.cmdWrite == null) return false;
        m.mainH.post(new Runnable() { @Override public void run() {
            try { m.sendPuffinPayload(69, new byte[] { 0x02, 0x01 }, "DISABLE_ALARM_GEN5(69) slot 1"); m.sendPuffinPayload(67, new byte[] { 0x04, 0x01 }, "GET_ALARM_TIME_GEN5(67) slot 1"); } catch (Throwable ignored) { }
        } });
        return true;
    }

    static String deviceSettingsText() {
        StringBuilder s = new StringBuilder();
        for (String k : DEVICE_KEYS) { String v = deviceSettings.get(k); s.append(k).append(" = ").append(v == null ? "no reply" : v).append('\n'); }
        s.append("\nRead only, nothing was changed. cont_collection_mode: 0 = off, 1 = store optical and motion data continuously. enable_raw_data_w_ecg: 0 or 1 = on, 2 = off.");
        return s.toString();
    }

    static void requestPull() {
        if (BuildConfig.COPY_H) return;      // 0.145.0 COPYH
        final MainActivity m = instance != null ? instance : headless;
        if (m != null) m.mainH.post(new Runnable() { @Override public void run() { m.dayLogPullNowUser(false); } });      // 0.26.0: clears a stalled pull first
    }

    /** 0.42.2: the same pull for a button the person pressed (Sync now, Pull now): it says what happened, so a pull that could not start is not silent. */
    static void requestPullUser() {
        if (BuildConfig.COPY_H) return;      // 0.145.0 COPYH
        final MainActivity m = instance != null ? instance : headless;
        if (m != null) m.mainH.post(new Runnable() { @Override public void run() { m.dayLogPullNowUser(true); } });
    }

    /** 0.14.1: what happened at each open and swipe-away, kept in preferences so it survives the process being killed (shown on Strap data). */
    private void noteLink(String kind, boolean opened) {
        try {
            android.content.SharedPreferences p = getSharedPreferences("linkdiag", MODE_PRIVATE);
            android.content.SharedPreferences.Editor ed = p.edit().putInt("n_" + kind, p.getInt("n_" + kind, 0) + 1);
            if (opened) ed.putString("last_kind", kind).putLong("last_ms", System.currentTimeMillis());
            ed.apply();
        } catch (Throwable ignored) { }
    }

    /** 0.13.4: true for a launch that only handed the screen on and ended; it must not become the held link in onDestroy. */
    private boolean passThrough = false;

    private static long lastHostStartMs = 0L;

    /** 0.15.0: start the invisible link owner if nothing holds the link (at most once every 15 s). Needs a visible app or the overlay permission. */
    static void startLinkHost(Context c) {
        if (BuildConfig.COPY_H) return;      // 0.145.0 COPYH: copy H holds no strap link
        long now = System.currentTimeMillis();
        synchronized (MainActivity.class) {
            if (linkRunning() || now - lastHostStartMs < 15000L) return;
            lastHostStartMs = now;
        }
        try {
            Intent i = new Intent(c, LinkHostActivity.class).putExtra("host_only", true)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION | Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS);
            c.startActivity(i);
        } catch (Throwable ignored) { }
    }

    /** 0.13.4: a MainActivity (open screen, or a closed one kept alive by the logger) owns the strap link. */
    static boolean linkRunning() { return instance != null || headless != null; }

    /** 0.13.3: what the strap link is doing right now, for the screens (chip on every tab, the Strap data page). */
    static LinkState.Info linkState(Context c) {
        boolean on = DayLog.enabled(c);
        MainActivity m = instance != null ? instance : headless;
        if (m == null) return LinkState.describe(on, false, false, false, false, -1L, 0, -1L, false, false, 0L);
        return m.linkStateInner(on);
    }

    private LinkState.Info linkStateInner(boolean on) {
        long now = System.currentTimeMillis();
        boolean ready = gatt != null && cmdWrite != null;
        boolean connecting = gatt != null && cmdWrite == null && !passiveConnectPending;
        boolean btOff = adapter != null && !adapter.isEnabled();
        LiveHr.Sample s = LiveHr.latest();
        return LinkState.describe(on, true, ready, connecting, passiveConnectPending, lastStrapRxMs > 0L ? now - lastStrapRxMs : -1L,
                s == null ? 0 : s.hr, s == null ? -1L : now - s.ms, btOff, bleOnlyAvailable(), dayLogBackoffMs);
    }

    /** 0.13.3: "Reconnect now" from the link dialog. Starts the screen that owns the link if it is not running. */
    static void requestReconnect(Context c) {
        final MainActivity m = instance != null ? instance : headless;
        if (m == null) { startLinkHost(c); return; }
        m.mainH.post(new Runnable() {
            @Override public void run() {
                try {
                    if (m.gatt == null) {
                        m.dayLogReconnectAttempts = 0;
                        m.dayLogBackoffMs = 60000L;
                        m.dayLogLastReconnectMs = 0L;
                        m.connectBondedResearchStrap("ui_tap", false);
                    }
                } catch (Throwable t) { m.logRaw("RECONNECT_TAP_ERROR " + t); }
            }
        });
    }

    /** 0.70.0: the owner chose another strap (StrapLock): drop the old link if there is one and connect to the new strap. */
    static void requestStrapChanged(Context c) {
        final MainActivity m = instance != null ? instance : headless;
        if (m == null) { startLinkHost(c); return; }
        m.mainH.post(new Runnable() {
            @Override public void run() {
                try {
                    m.logRaw("STRAP_CHANGED (the owner chose a strap)");
                    if (m.gatt != null) m.teardownDeadLink("strap_changed");
                    m.dayLogLastReconnectMs = 0L;
                    m.dayLogBackoffMs = 60000L;
                    m.dayLogReconnectAttempts = 0;
                    m.connectBondedResearchStrap("strap_changed", false);
                } catch (Throwable t) { m.logRaw("STRAP_CHANGED_ERROR " + t); }
            }
        });
    }

    private BluetoothGatt realtimeGatt;
    private long realtimeArmedMs = 0L;

    private void dayLogTickBody() {
        if (!DayLog.enabled(this)) return;
        dayLogTickCount++;
        long now = System.currentTimeMillis();
        boolean connected = gatt != null && cmdWrite != null;
        // 0.7.3: a link that looks up but has delivered nothing for 15 minutes is dead (see STRAP_SILENT_MS): close it and reconnect
        if (connected && !passiveConnectPending && lastStrapRxMs > 0L && now - lastStrapRxMs > silentLimitMs()) {
            linkWatchdogRecoveries++;
            logRaw("LINK_WATCHDOG silent_s=" + ((now - lastStrapRxMs) / 1000L) + " recoveries=" + linkWatchdogRecoveries + " (closing the link and reconnecting)");
            line("No data from the strap for " + ((now - lastStrapRxMs) / 60000L) + " min - link closed, reconnecting");
            teardownDeadLink("silent");
            lastStrapRxMs = 0L;
            connected = false;
            dayLogLastReconnectMs = 0L;
            dayLogBackoffMs = 60000L;
            dayLogReconnectAttempts = 0;
            mainH.postDelayed(() -> { if (gatt == null) connectBondedResearchStrap("link_watchdog", false); }, 1500L);
        }
        // a link that exists but never became ready (no command channel) for 3 minutes is dropped so the retry can run
        if (gatt != null && cmdWrite == null && !passiveConnectPending) {   // 0.5.6: a passive wait is not stuck
            if (dayLogStuckSinceMs == 0L) dayLogStuckSinceMs = now;
            else if (now - dayLogStuckSinceMs > 180000L) {
                logRaw("DAYLOG_WATCHDOG dropping a link that never became ready");
                try { gatt.disconnect(); } catch (Throwable ignored) { }
                dayLogStuckSinceMs = 0L;
            }
        } else dayLogStuckSinceMs = 0L;
        if (dayLogQuiet && !pullAckActive) dayLogQuiet = false;
        if (!connected && adapter != null && !adapter.isEnabled() && !bleOnlyAvailable() && !btPromptedForLogger
                && !connectAfterBtOn && hasWindowFocus()) {
            btPromptedForLogger = true;   // 0.5.7: logger on, Bluetooth off, app on screen: ask once
            requestBluetoothOn("daylog");
        }
        if (!connected) {
            pullStallCheck147(now);      // 0.147.0 PULLDROP (AUDIT-STABLE M4): the stall check runs while disconnected too
            if (gatt == null && now - dayLogLastReconnectMs >= dayLogBackoffMs) {
                String addr = DayLog.lastAddr(this);
                if (adapter != null) {
                    final boolean switchOn = adapter.isEnabled();
                    dayLogLastReconnectMs = now;
                    dayLogBackoffMs = Math.min(dayLogBackoffMs * 2, 300000L);
                    // 0.5.6: NOOP's route. Reconnect to the bonded MG with no scan (no Location needed, works with the
                    // screen off): two direct attempts (a direct connect right after a drop can fail with status 133),
                    // then a passive connectGatt(autoConnect=true) that the OS completes whenever the strap is in range.
                    // A scan is used only if the MG is not bonded to this phone.
                    dayLogReconnectAttempts++;
                    boolean passive = dayLogReconnectAttempts >= 3;
                    logRaw("DAYLOG_RECONNECT attempt=" + dayLogReconnectAttempts + " mode=" + (passive ? "passive" : "direct") +
                            " addr=" + addr + " next_backoff_ms=" + dayLogBackoffMs);
                    try {
                        if (!connectBondedResearchStrap("daylog", passive) && scanner == null && switchOn) scan();
                    } catch (Throwable t) {
                        logRaw("DAYLOG_RECONNECT_FAILED " + t);
                    }
                }
            }
        } else {
            // 0.11.1: turn the strap's real-time heart rate on once per link, and again after 10 minutes if nothing live has arrived
            if ((gatt != realtimeGatt || (now - realtimeArmedMs > 600000L && now - LiveHr.lastLiveMs() > 120000L))
                    && !pullAckActive && !ecgSessionRunning && !pendingEcgStoredAnalysis) {
                realtimeGatt = gatt;
                realtimeArmedMs = now;
                logRaw("LIVE_HR_ARM TOGGLE_REALTIME_HR(1)");
                sendToggleRealtimeHr(1);
            }
            pullWatchdog(now, false);   // 0.26.0
            // was: long dueMs = DayLog.intervalMin(this) * 60000L;      // 0.146.0 A2 (was)
            long dueMs = pullDueMs146();      // 0.146.0 A2: SleepPull: 15 min while the newest pulled R18 state is 1 / 2 / 3, a guided test's interval, else DayLog.intervalMin
            // was: if (now - DayLog.lastPullMs(this) >= dueMs) dayLogPullNow();      // 0.146.0 A2 (was)
            // was: if (now - DayLog.lastPullMs(this) >= dueMs && !pullAvoid146()) dayLogPullNow();      // 0.146.0 A2: never within 120 s of a planned catch and its probes      // 0.151.1 DATAFIX (was)
            if (now - DayLog.lastPullMs(this) >= dueMs && pullRetry1511.mayStart(now, dueMs) && !pullAvoid146()) dayLogPullNow();      // 0.146.0 A2: never within 120 s of a planned catch and its probes      // 0.151.1 DATAFIX
        }
        DayLog.scanNewFiles(this);
        Daily.tick(this);   // 0.12.0: morning summary and strap-battery alert (own thread, at most every 10 minutes)
        if (dayLogTickCount % 5 == 0) DayLog.sampleSensors(this);
        DayLogService.refresh(this);
    }

    /** 0.26.0: "Pull now" from the notification: clear stale flags first (never during a reading with live frames). */
    void dayLogPullNowUser(boolean say) {
        if (gatt == null || cmdWrite == null) { if (say) android.widget.Toast.makeText(this, "The strap link is not up yet, so nothing was pulled. Try again in a few seconds.", android.widget.Toast.LENGTH_LONG).show(); return; }
        logRaw("DAYLOG_PULL_REQUESTED pull=" + pullAckActive + " ecg=" + ecgSessionRunning + " pendingStored=" + pendingEcgStoredAnalysis);
        pullWatchdog(System.currentTimeMillis(), true);
        String why = pullAckActive ? "a pull is already running" : ecgSessionRunning ? "a reading is still marked as running" : pendingEcgStoredAnalysis ? "the last reading's stored ECG is still being fetched" : null;      // 0.42.2: logs showed pulls blocked for 30 min by these flags (30 Oct 21:54, 1 Nov 11:22)
        dayLogPullNow();
        if (say) android.widget.Toast.makeText(this, why == null ? "Pull started" : "Pull not started: " + why + ". It is checked again each time you tap.", android.widget.Toast.LENGTH_LONG).show();
    }

    // 0.147.0 PULLDROP begin
    /** 0.147.0 (AUDIT-STABLE M4): with no link, a pull still marked running is ended at once (PULL_WATCHDOG ... link=none), so no ack loop runs on into the next link; the record counter
     *  check and the saved bins are untouched (recordPullOutcomeAndSummarize, as every pull end). Main thread (day-log tick). */
    private void pullStallCheck147(long now) {
        try {
            if (!pullAckActive || gatt != null) return;
            pullFailed1511("no link");      // 0.151.1 DATAFIX
            pullWatchdogResets++; pullAckActive = false; pullGeneration++;
            logRaw("PULL_WATCHDOG stalled pull ended: link=none history_age_s=" + (now - Math.max(lastHistRxMs, pullStartMs)) / 1000L + " resets=" + pullWatchdogResets);
            try { recordPullOutcomeAndSummarize(); } catch (Throwable t) { logRaw("PULL_WATCHDOG summary failed " + t); }
        } catch (Throwable t) { logRaw("PULL_WATCHDOG error " + t); }
    }
    // 0.147.0 PULLDROP end
    /** 0.26.0: ends a pull that stopped moving and clears flags left on, each with a log line; then the normal schedule can pull again. */
    private void pullWatchdog(long now, boolean userAsked) {
        try {
            boolean liveEcg = Live500.isLive(now);
            if (pendingEcgStoredAnalysis) { if (pendingEcgSinceMs == 0L) pendingEcgSinceMs = now; } else { pendingEcgSinceMs = 0L; pendingRetries = 0; }
            if (ecgSessionRunning) { if (ecgRunningSinceMs == 0L) ecgRunningSinceMs = now; } else ecgRunningSinceMs = 0L;
            if (pullAckActive) {
                long stepAge = lastPullStepMs > 0L ? now - lastPullStepMs : 0L, rxAge = now - Math.max(lastHistRxMs, pullStartMs);
                if (stepAge > 60000L || rxAge > 240000L || (userAsked && rxAge > 90000L)) {
                    pullWatchdogResets++;
                    logRaw("PULL_WATCHDOG stalled pull ended: loop_step_age_s=" + stepAge / 1000L + " history_age_s=" + rxAge / 1000L + " user=" + userAsked + " resets=" + pullWatchdogResets);
                    line("Pull stalled (" + rxAge / 1000L + " s without history) - ended so a new one can start");
                    pullFailed1511("stalled");      // 0.151.1 DATAFIX
                    pullAckActive = false; pullGeneration++;
                    try { recordPullOutcomeAndSummarize(); } catch (Throwable t) { logRaw("PULL_WATCHDOG summary failed " + t); }
                }
            }
            if (userAsked && ecgSessionRunning && Live500.sinceLastFrameMs(now) > 20000L && now - ecgSessionStartMs > 20000L) {      // 0.42.2: you asked for a pull and no live ECG frame has come for 20 s: the reading is over, the flag is stale
                logRaw("PULL_WATCHDOG user asked: clearing an ECG-session flag with no live ECG frame for " + Math.min(Live500.sinceLastFrameMs(now), 99999999L) / 1000L + " s");
                ecgSessionRunning = false; ecgRunningSinceMs = 0L;
                ecgSteps.end("pull watchdog");      // 0.151.1 STARTRACE
            }
            if (ecgSessionRunning && !liveEcg && ecgRunningSinceMs > 0L && now - ecgRunningSinceMs > 12L * 60000L) {
                logRaw("PULL_WATCHDOG clearing an ECG-session flag left on for " + (now - ecgRunningSinceMs) / 1000L + " s with no live ECG frames");
                ecgSessionRunning = false; ecgRunningSinceMs = 0L;
                ecgSteps.end("pull watchdog");      // 0.151.1 STARTRACE
            }
            if (pendingEcgStoredAnalysis && !pullAckActive && !ecgSessionRunning && pendingEcgSinceMs > 0L && (userAsked || now - pendingEcgSinceMs > 120000L) && now - pendingRetryMs > 120000L) {
                if (pendingRetries < 3 && !liveEcg) {
                    pendingRetries++; pendingRetryMs = now;
                    logRaw("PULL_WATCHDOG stored-ECG analysis still pending after " + (now - pendingEcgSinceMs) / 1000L + " s with no pull running: starting the pull (try " + pendingRetries + ")");
                    startRealHistoricalPull();
                } else if (pendingRetries >= 3) {
                    logRaw("PULL_WATCHDOG stored-ECG analysis given up after " + pendingRetries + " tries: the flag is cleared so the day logger can pull again");
                    pendingEcgStoredAnalysis = false; pendingEcgSinceMs = 0L; pendingRetries = 0;
                }
            }
        } catch (Throwable t) { logRaw("PULL_WATCHDOG error " + t); }
    }

    // 0.151.1 DATAFIX begin
    private final PullRetry pullRetry1511 = new PullRetry();
    /** Called before a failed pull is ended: when it was the day logger's, 'last pull' goes back to the last one that was not cut off. */
    private void pullFailed1511(String why) {
        try {
            long prev = pullRetry1511.failed(pullGeneration);
            if (prev < 0L) return;
            DayLog.setLastPullMs(this, prev);
            logRaw("DAYLOG_PULL_FAILED " + why + ": last pull time put back, tried again at a later tick");
        } catch (Throwable ignored) { }
    }
    // 0.151.1 DATAFIX end
    void dayLogPullNow() {
        if (gatt == null || cmdWrite == null) return;
        if (pullAckActive || ecgSessionRunning || pendingEcgStoredAnalysis) {
            long now = System.currentTimeMillis();
            if (now - lastPullBlockLogMs > 600000L) { lastPullBlockLogMs = now; logRaw("DAYLOG_PULL_BLOCKED pull=" + pullAckActive + " ecg=" + ecgSessionRunning + " pendingStored=" + pendingEcgStoredAnalysis + " since_last_pull_s=" + (now - DayLog.lastPullMs(this)) / 1000L); }
            return;
        }
        // was: DayLog.setLastPullMs(this, System.currentTimeMillis());      // 0.151.1 DATAFIX (was)
        final long prev1511 = DayLog.lastPullMs(this), start1511 = System.currentTimeMillis(); DayLog.setLastPullMs(this, start1511);      // 0.151.1 DATAFIX
        logRaw("DAYLOG_PULL");
        dayLogQuiet = true;
        startRealHistoricalPull();
        if (pullAckActive) pullRetry1511.started(prev1511, start1511, pullGeneration);      // 0.151.1 DATAFIX
    }

    /** Battery level from the standard Battery Service. It was polled every 20 s but the value was dropped. */
    private void noteBattery(int pct, String src) {
        long now = System.currentTimeMillis();
        boolean changed = pct != lastBatteryPct;
        lastBatteryPct = pct;
        lastBatteryAtMs = now;
        DayLog.addBattery(this, pct);
        refreshBatteryText();
        if (changed || now - lastBatteryLoggedMs >= 300000L) {
            lastBatteryLoggedMs = now;
            logRaw("BATTERY_LEVEL pct=" + pct + " src=" + src);
        }
    }

    /*
     * 0.3.0: refresh the on-screen battery label. Called from noteBattery on any thread.
     */
    private void refreshBatteryText() {
        final int pct = lastBatteryPct;
        mainH.post(() -> {
            if (batteryText == null) return;
            if (pct < 0) {
                batteryText.setText("Batt --");
                batteryText.setTextColor(0xFF8FA1BD);
            } else {
                batteryText.setText("Batt " + pct + "%");
                batteryText.setTextColor(pct < 10 ? 0xFFFF5555 : pct < 20 ? 0xFFFFC857 : 0xFF8FA1BD);
            }
        });
    }

    /*
     * 0.3.0: names for strap event ids (frame type 0x30, id at byte 10). The names come from
     * an older APK enum published in the whoop-vault project and are NOT validated on the MG;
     * the numeric id and the raw payload are the facts, the name is only a hint.
     */
    private static String eventName(int id) {
        switch (id) {
            case 1: return "ERROR";
            case 2: return "CONSOLE_OUTPUT";
            case 3: return "BATTERY_LEVEL";
            case 4: return "SYSTEM_CONTROL";
            case 7: return "CHARGING_ON";
            case 8: return "CHARGING_OFF";
            case 9: return "WRIST_ON";
            case 10: return "WRIST_OFF";
            case 11: return "BLE_CONNECTION_UP";
            case 12: return "BLE_CONNECTION_DOWN";
            case 13: return "RTC_LOST";
            case 14: return "DOUBLE_TAP";
            case 15: return "BOOT";
            case 16: return "SET_RTC";
            case 17: return "TEMPERATURE_LEVEL";
            case 23: return "BLE_BONDED";
            case 26: return "TRIM_ALL_DATA";
            case 27: return "TRIM_ALL_DATA_ENDED";
            case 28: return "FLASH_INIT_COMPLETE";
            case 29: return "STRAP_CONDITION_REPORT";
            case 30: return "BOOT_REPORT";
            case 32: return "CAPTOUCH_AUTOTHRESHOLD_ACTION";
            case 33: return "BLE_REALTIME_HR_ON";
            case 34: return "BLE_REALTIME_HR_OFF";
            case 35: return "ACCELEROMETER_RESET";
            case 36: return "AFE_RESET";
            case 40: return "CH1_SATURATION_DETECTED";
            case 41: return "CH2_SATURATION_DETECTED";
            case 42: return "ACCELEROMETER_SATURATION_DETECTED";
            case 43: return "BLE_SYSTEM_RESET";
            case 44: return "BLE_SYSTEM_ON";
            case 45: return "BLE_SYSTEM_INITIALIZED";
            case 46: return "RAW_DATA_COLLECTION_ON";
            case 47: return "RAW_DATA_COLLECTION_OFF";
            // 0.106.0: confirmed/filled from the official app 5.479.1 event enum (lv0/a)
            case 18: return "PAIRING_MODE";
            case 19: return "SERIAL_HEAD_CONNECTED";
            case 20: return "SERIAL_HEAD_REMOVED";
            case 24: return "BLE_HR_PROFILE_ENABLED";
            case 25: return "BLE_HR_PROFILE_DISABLED";
            case 31: return "EXIT_VIRGIN_MODE";
            case 37: return "SHIP_MODE_ENABLED";
            case 38: return "SHIP_MODE_DISABLED";
            case 39: return "SHIP_MODE_BOOT";
            case 56: return "STRAP_DRIVEN_ALARM_SET";
            case 57: return "STRAP_DRIVEN_ALARM_EXECUTED";
            case 58: return "APP_DRIVEN_ALARM_EXECUTED";
            case 59: return "STRAP_DRIVEN_ALARM_DISABLED";
            case 21: return "BATTERY_PACK_CONNECTED";      // 0.106.0: confirmed (was ..._21 guess)
            case 22: return "BATTERY_PACK_REMOVED";
            case 100: return "HAPTICS_TERMINATED";         // 0.106.0: confirmed (was HAPTICS_ENDED? guess)
            case 109: return "BATTERY_PACK_INFO";          // 0.106.0: confirmed (was BATTERY_PACK_IDENTITY guess)
            case 117: return "CHARGER_STATE_117";
            case 60: return "HAPTICS_FIRED";
            case 63: return "EXTENDED_BATTERY_INFORMATION";
            case 96: return "HIGH_FREQ_SYNC_PROMPT";
            case 97: return "HIGH_FREQ_SYNC_ENABLED";
            case 98: return "HIGH_FREQ_SYNC_DISABLED";
            case 108: return "SESSION_PARAM_108? (50 at start, 25 at stop)";
            case 110: return "TEN_MINUTE_REPORT_110";
            case 113: return "ECG_SESSION_START?";
            case 114: return "ECG_SESSION_STOP?";
            // was: case 115: return "ECG_RECORD_START?";      // 0.147.0 EVTXT (was)
            case 115: return "DATA_SOURCE_ON_115?";      // 0.147.0 EVTXT: EVTXT (S22): also with START_RAW_DATA 29 / 29 and IMU on 15 / 15, not only ECG (EVENTS 9); data source INFERRED, hence the ?
            // was: case 116: return "ECG_RECORD_STOP?";      // 0.147.0 EVTXT (was)
            case 116: return "DATA_SOURCE_OFF_116?";      // 0.147.0 EVTXT: EVTXT (S22): as 115; also after BOOT
            case 118: return "ECG_END_RESULT_A?";
            case 119: return "ECG_END_RESULT_B?";
            // was: case 120: return "TWO_HOUR_REPORT_120";      // 0.147.0 EVTXT (was)
            case 120: return "WEAR_DETECT_REPORT_120";      // 0.147.0 EVTXT: EVTXT (S22): the wear-detect report, at each wear-state change and every 2 h in sleep (CONSOLE 4, EVENTS 5)
            case 123: return "GENERIC_FIRMWARE_EVENT";
            case 124: return "ECG_STATE_124? (float at end)";
            default: return "UNKNOWN";
        }
    }

    /*
     * 0.3.0: one EVENT line per strap event frame, live or inside a history pull. The pull path
     * only kept a counter before, so event ids and payloads were lost. Frame layout as used by
     * isRecordingComplete: type at byte 8, seq at byte 9, event id at byte 10, payload from
     * byte 11 up to the 4-byte CRC. ts/sub are the strap clock (see the fix below).
     */
    private void logEventFrame(String uuid, byte[] v) {
        try {
            if (v == null || v.length < 15 || (v[0] & 0xff) != 0xAA || (v[8] & 0xff) != 0x30) {
                return;
            }
            int id = v[10] & 0xff;
            int end = v.length - 4;
            byte[] payload = end > 11 ? java.util.Arrays.copyOfRange(v, 11, end) : new byte[0];
            if (id == 114 && payload.length >= 7) {
                final long stopTs = Protocol.u32le(payload, 1);
                mainH.post(() -> onStrapEcgSessionStopEvent(stopTs));
            }
            if (id == 14 && !pullAckActive) mainH.post(() -> EcgReminder.onStrapTap(MainActivity.this));      // 0.43.7: a live double-tap on the strap ends the alarm buzz
            StringBuilder sb = new StringBuilder("EVENT id=").append(id)
                    .append(" name=").append(eventName(id))
                    .append(" seq=").append(v[9] & 0xff)
                    .append(" ch=").append(uuid)
                    .append(" src=").append(pullAckActive ? "pull" : "live")
                    .append(" frameLen=").append(v.length)
                    .append(" payloadLen=").append(payload.length);
            if (payload.length >= 7) {
                // 0.3.1: checked against live events, strap time = u32 at payload byte 1,
                // sub-second = u16 at byte 5 in 1/32768 s (byte 0 is always 0)
                long ts = Protocol.u32le(payload, 1);
                double sub = ((payload[5] & 0xff) | ((payload[6] & 0xff) << 8)) / 32768.0;
                long nowMs = System.currentTimeMillis();
                boolean plausible = ts > 1700000000L && ts < nowMs / 1000L + 86400L;
                sb.append(" ts=").append(ts)
                        .append(String.format(Locale.US, " sub=%.3f", sub))
                        .append(plausible ? " tsPlausible=1" : " tsPlausible=0");
                if (!pullAckActive && plausible) {
                    sb.append(String.format(Locale.US, " phoneMinusStrapS=%.1f", nowMs / 1000.0 - (ts + sub)));
                }
            }
            sb.append(" payload=").append(Protocol.hex(payload));
            logRaw(sb.toString());
            StrapEvents.store(this, id, payload);   // 0.13.0: kept in daylog.db, 118 / 119 decoded on arrival
            try { onStrapEvent146(id, payload); } catch (Throwable ignored) { }      // 0.146.0 B8: live events: 108 ends a timed capture, STATE reads at wrist / charger / battery-low, B4 re-anchor at 120 / WRIST_ON
        } catch (Throwable t) {
            logRaw("EVENT_LOG_ERROR " + t);
        }
    }

    private LinearLayout markRow(String... labels) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        for (final String label : labels) {
            Button b = new Button(this);
            b.setText(label);
            b.setTextSize(12);
            b.setTextColor(0xFFB8C4D9);
            b.setBackgroundColor(0xFF1B2433);
            b.setOnClickListener(v -> addEcgMark(label));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
            lp.setMargins(2, 2, 2, 2);
            row.addView(b, lp);
        }
        return row;
    }

    private void addEcgMark(String label) {
        long now = System.currentTimeMillis();
        synchronized (ecgMarks) { ecgMarks.add(new Object[]{now, label}); }
        long el = ecgSessionRunning ? (now - ecgSessionStartMs) / 1000 : -1;
        logRaw("ECG_MARK label=" + label.replace(' ', '_') + " unixMs=" + now + " elapsedS=" + el
                + " running=" + ecgSessionRunning + " quality=" + ecgLatestQualityForGate
                + " battery=" + lastBatteryPct);
        line("MARK " + label + (el >= 0 ? String.format(Locale.UK, " at %d:%02d", el / 60, el % 60) : " (not recording)"));
        Toast.makeText(this, label, Toast.LENGTH_SHORT).show();
    }

    private void showCuffDialog() {
        final EditText sys = new EditText(this), dia = new EditText(this), pulse = new EditText(this);
        sys.setHint("systolic (top number)");
        dia.setHint("diastolic (bottom number)");
        pulse.setHint("pulse (optional)");
        for (EditText e : new EditText[]{sys, dia, pulse}) e.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(40, 20, 40, 0);
        l.addView(sys);
        l.addView(dia);
        l.addView(pulse);
        new android.app.AlertDialog.Builder(this)
                .setTitle("Cuff reading, taken now")
                .setView(l)
                .setPositiveButton("Save", (d, w) -> {
                    try {
                        double sy = Double.parseDouble(sys.getText().toString().trim());
                        double di = Double.parseDouble(dia.getText().toString().trim());
                        String ps = pulse.getText().toString().trim();
                        double pu = ps.isEmpty() ? -1 : Double.parseDouble(ps);
                        long now = System.currentTimeMillis();
                        synchronized (ecgCuffs) { ecgCuffs.add(new double[]{now, sy, di, pu}); }
                        try { BpCapture.saveQuick(getExternalFilesDir(null), now, sy, di, pu, ecgSessionRunning ? "live ECG screen, reading running" : "live ECG screen"); } catch (Throwable ignored) { }      // 0.98.0: also into the cuff log that the Today card reads
                        logRaw(String.format(Locale.US, "ECG_CUFF sys=%.0f dia=%.0f pulse=%.0f unixMs=%d running=%b",
                                sy, di, pu, now, ecgSessionRunning));
                        line(String.format(Locale.UK, "CUFF %.0f/%.0f%s", sy, di, pu >= 0 ? String.format(Locale.UK, " pulse %.0f", pu) : ""));
                        if (ecgSessionRunning) addEcgMark(String.format(Locale.UK, "CUFF %.0f/%.0f", sy, di));
                    } catch (NumberFormatException ex) {
                        Toast.makeText(this, "Enter the numbers as digits", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void startEcgScreenSession() {

        ecgSessionRunning = true; ecgStopSent = false;      // 0.108.1
        try { long s147 = strapNowFloor(this); markBusy147(s147 - 10L, s147 + 620L); } catch (Throwable ignored) { }      // 0.147.0 AFEWIN: an ECG reading (at most ~600 s) for the missed-window and wrist paths
        synchronized (frameCensus) { frameCensus.clear(); }
        resetEcgSessionRules();
        try { logRaw("QUIET_PHONE begin " + QuietPhone.begin(this, getSharedPreferences("labrador_ecg_control", MODE_PRIVATE))); } catch (Throwable ignored) { }      // 0.57.0: optional Do Not Disturb (Alarms only) for the reading
        ecgOfficialStopScheduled = false;
        ecgZeroFrameRun = 0;
        ecgLeadOffShown = false;
        ecgStrapLiveHr = 0;
        ecgSessionStartUnix = System.currentTimeMillis() / 1000L;
        pendingEcgStoredAnalysis = false;
        synchronized (pulledR16) { pulledR16.clear(); pulledAux.clear(); pulledSeq.clear(); }
        if (ecgStoredResultText != null) ecgStoredResultText.setText("");
        getSharedPreferences("labrador_ecg_control", MODE_PRIVATE).edit()
                .putBoolean("ecg_session_guard", true).apply();
        ecgSessionEstablishedThisRun = false;
        ecgWaveformView.reset();
        Live500.reset();
        Live500.setMode(getSharedPreferences("labrador_ecg_control", MODE_PRIVATE).getInt("ecg_smooth500", 2));       // 0.18.0: 0 not smoothed, 1 light, 2 smoothed (default)
        Live500.setClean(getSharedPreferences("labrador_ecg_control", MODE_PRIVATE).getBoolean("ecg_clean_view", false));       // 0.44.0: clean view (slow Gaussian 20 ms)
        Live500View.qualityColours = getSharedPreferences("labrador_ecg_control", MODE_PRIVATE).getBoolean("ecg_quality_colours", true);       // 0.44.0
        updateGraphSource(false);
        ecgLiveBeatIntervalsMs.clear();
        ecgFullSessionIntervalsMs.clear();
        ecgFrameArrivalLog.clear();
        ecgStrapState = 0; ecgStrapResult = 0; ecgStrapMask = 0;
        ecgStrapHr = 0; ecgStrapHrv = -1;
        if (ecgStrapVerdictText != null) ecgStrapVerdictText.setText("");
        ecgRhythmResultText.setText("");
        ecgLastPeakSampleIndex = -1;
        ecgLastR17Seq = -1;
        ecgQ3Cur.clear();
        ecgQ3Segments.clear();
        ecgCurrentQualityRunFrames = 0;
        ecgSampleCounter = 0;
        ecgHrText.setText("--");
        ecgElapsedText.setTextColor(0xFFEAF2FF);
        ecgSessionStartMs = System.currentTimeMillis();

        ecgStartStopButton.setText("STOP");
        ecgStartStopButton.setBackgroundColor(0xFFFF5555);
        ecgStartStopButton.setTextColor(0xFFFFFFFF);
        ecgStatusText.setText(ecgOfficialMode
                ? "Official 30 s reading - keep fingers on the clasp"
                : "Research recording (up to 10 min) - keep fingers on the clasp");
        logRaw("ECG_SESSION_MODE " + (ecgOfficialMode ? "official" : "research"));
        logRaw("ECG_SEQ_VARIANT " + (ecgSeqVariant == 0 ? "full (139 on, 125 on)" : ecgSeqVariant == 1 ? "139 OFF test" : "125 OFF test"));
        logRaw("ECG_SESSION_BATTERY phase=start pct=" + lastBatteryPct
                + " ageS=" + (lastBatteryAtMs == 0 ? -1 : (System.currentTimeMillis() - lastBatteryAtMs) / 1000));
        synchronized (ecgSessionR17Frames) { ecgSessionR17Frames.clear(); }
        synchronized (ecgMarks) { ecgMarks.clear(); }

        // exactly the confirmed-working sequence, unchanged
        runRealSequenceWithAbortHistorical();

        SharedPreferences ecgCtl = getSharedPreferences("labrador_ecg_control", MODE_PRIVATE);
        ecgTailMode = ecgCtl.getBoolean("ecg_tail", true);
        ecgAutoRestart = ecgCtl.getBoolean("ecg_autorestart", true);
        ecgSegmentNo = 1;
        ecgLastAutoRestartMs = 0L;
        // was: if (ecgTailActive()) mainH.postDelayed(() -> startEcgTailPull(), 8000);      // 0.151.1 STARTRACE (was)
        if (ecgTailActive()) mainH.postDelayed(ecgSteps.step("TAIL_PULL", () -> startEcgTailPull()), 8000);      // 0.151.1 STARTRACE

        /*
         * 10-minute auto-stop awareness - a real, confirmed strap
         * behavior (ayiskakov, ryanbr/noop#891, 23 Sep): "the strap
         * stops a session itself at 10 minutes... the console logged
         * SENSORS: ECG active timeout." Not something this app
         * controls or can prevent - just makes it visible rather than
         * looking like an unexplained stop if it happens. Amber past
         * 9:00, and a plain note once past 10:00 rather than letting a
         * silent stop look like a bug.
         */
        ecgElapsedTicker = () -> {
            if (!ecgSessionRunning) {
                return;
            }
            long elapsedS = (System.currentTimeMillis() - ecgSessionStartMs) / 1000;
            ecgElapsedText.setText(
                    String.format(Locale.US, "%d:%02d",
                            elapsedS / 60, elapsedS % 60));

            if (elapsedS >= 600) {
                ecgElapsedText.setTextColor(0xFFFF5555);
                if (elapsedS == 600) {
                    ecgStatusText.setText(
                            "Past 10:00 - the strap itself stops " +
                                    "sessions here, so this may end " +
                                    "on its own shortly");
                }
            } else if (elapsedS >= 540) {
                ecgElapsedText.setTextColor(0xFFFFC947);
            }

            ecgUiHandler.postDelayed(ecgElapsedTicker, 250);
        };
        ecgUiHandler.post(ecgElapsedTicker);
    }

    /**
     * 0.22.1: the screen was closed (swipe-away, Back) while a reading ran. Nothing is watching it, the 10 minute auto-restart would keep it going for hours (27 Oct: 07:35 to 10:11)
     * and no report can come out of it, so it is stopped cleanly: generation stop, then the toggles off. No analysis (the screen that would show it is gone).
     */
    // 0.140.0 RAWCAP begin: the timed raw motion capture (RawCapture keeps the state and decides; the bodies are the 0.46.0 test's and the stale-stream guard's).
    // Review 140: H2 no stop pair inside an ECG reading (the timed stop waits in 15-s steps, the user's Stop is refused); M1 the capture stays marked after the stop pair (RESEND)
    // and the pair goes out once more at the first check after the next connection, then it is cleared; M2 START only with the day logger on.
    private final Runnable rawCapTimer = new Runnable() { @Override public void run() { rawCapCheck("timer"); } };
    private final Runnable rawCapAfterReading = new Runnable() { @Override public void run() { rawCapCheck("after_reading"); } };
    private final Runnable rawCapResend = new Runnable() { @Override public void run() { rawCapCheck("resend"); } };

    /** RawCapture.OK when started, else LOGGER_OFF / NOT_CONNECTED / READING / ALREADY / PULLING. Main thread. */
    static int rawCaptureStart(Context c, int minutes) {
        final MainActivity m = instance != null ? instance : headless;
        long now = System.currentTimeMillis();
        int r = RawCapture.startRefusal(DayLog.enabled(c), m != null && m.gatt != null && m.cmdWrite != null, !RawCapture.startable(RawCapture.state(c, now)), m != null && m.ecgSessionRunning, m != null && m.pullAckActive);
        if (r == RawCapture.OK && m.capRunning(now)) r = RawCapture.ALREADY;      // 0.146.0 CATCH: not while a timed capture runs
        if (r != RawCapture.OK) return r;
        int min = RawCapture.duration(minutes);
        RawCapture.begin(m, now, min);
        m.mainH.removeCallbacks(m.rawCapResend);
        m.rawCapLog("CAPTURE_START", "user", now, min);
        // was: m.sendPuffinPayload(81, new byte[] { 1 }, "START_RAW_DATA " + RawCapture.LABEL);      // 0.146.0 D1 (was)
        m.rawCap81("start");      // 0.146.0 D1: 81 [02][u32 LE ms] (at most 600 s, again every 590 s while it runs) instead of [01] (the strap's 24-h default)
        m.mainH.postDelayed(() -> m.sendPuffinPayload(106, new byte[] { 1, 1 }, "TOGGLE_IMU_MODE_ON " + RawCapture.LABEL), 600);
        m.mainH.removeCallbacks(m.rawCapTimer);
        m.mainH.postDelayed(m.rawCapTimer, RawCapture.remainingMs(m, now) + 1000L);
        return RawCapture.OK;
    }

    /** RawCapture.OK (stopped now, or with no link: at the first check after the next connection), READING (not inside an ECG reading) or NONE. Main thread. */
    static int rawCaptureStop(Context c) {
        if (RawCapture.startable(RawCapture.state(c, System.currentTimeMillis()))) return RawCapture.NONE;
        final MainActivity m = instance != null ? instance : headless;
        if (m != null && m.ecgSessionRunning) return RawCapture.READING;      // review 140 H2
        if (m != null && m.gatt != null && m.cmdWrite != null) { m.rawCapEnd("CAPTURE_STOP", "user"); return RawCapture.OK; }
        RawCapture.stopWhenLinked(c, System.currentTimeMillis());
        appLog("CAPTURE_STOP why=user: the strap is not connected; the stop goes out at the first check after the next connection (CAPTURE_CLEANUP)");
        return RawCapture.OK;
    }

    /** The 15-minute logger alarm (any thread): the check on the screen that holds the strap link, when one does. */
    static void rawCaptureAlarm(Context c) {
        try {
            if (RawCapture.state(c, System.currentTimeMillis()) == RawCapture.IDLE) return;
            final MainActivity m = instance != null ? instance : headless;
            if (m != null) m.mainH.post(() -> m.rawCapCheck("alarm"));
        } catch (Throwable ignored) { }
    }

    /** Timer, alarm, (re)connect, after a reading. In its time: the timer re-armed, nothing sent. Past its time: the stop pair (CAPTURE_STOP / CAPTURE_CLEANUP), or wait for the
     *  link / the end of a running ECG reading. Stop pair sent (RESEND): once more at the first check after the next connection (CAPTURE_STOP_REPEAT), then cleared. */
    private void rawCapCheck(String why) {
        try {
            long now = System.currentTimeMillis();
            int st = RawCapture.state(this, now);
            if (st == RawCapture.IDLE) return;
            if (st == RawCapture.RUNNING) {
                long rem = RawCapture.remainingMs(this, now);
                mainH.removeCallbacks(rawCapTimer);
                mainH.postDelayed(rawCapTimer, rem + 1000L);
                if ("reconnect".equals(why)) logRaw("CAPTURE_CONTINUES after the reconnect: " + (rem / 60000L) + " min left; START not sent again");
                if ("reconnect".equals(why) && rawResendAtMs146 == 0L) rawCap81("reconnect");      // 0.146.0 D1: no re-send armed (the app was restarted): the revision-2 send again (a running timer only answers result 0)
                return;
            }
            if (st == RawCapture.RESEND) {
                if (!"reconnect".equals(why) && !"resend".equals(why)) return;
                if (gatt == null || cmdWrite == null) return;
                if (ecgSessionRunning) { mainH.removeCallbacks(rawCapResend); mainH.postDelayed(rawCapResend, 15000L); if (!"resend".equals(why)) logRaw("CAPTURE_STOP_WAITS why=" + why + ": an ECG reading runs; the repeated stop goes out after it"); return; }
                rawCapRepeat(why);
                return;
            }
            if (gatt == null || cmdWrite == null) { logRaw("CAPTURE_STOP_WAITS why=" + why + ": past its time and the strap is not connected; the stop goes out at the first check after the next connection"); return; }
            if (ecgSessionRunning) { mainH.removeCallbacks(rawCapAfterReading); mainH.postDelayed(rawCapAfterReading, 15000L); if (!"after_reading".equals(why)) logRaw("CAPTURE_STOP_WAITS why=" + why + ": an ECG reading runs; the stop goes out after it"); return; }      // review 140 H2
            rawCapEnd("reconnect".equals(why) || "alarm".equals(why) ? "CAPTURE_CLEANUP" : "CAPTURE_STOP", why);
        } catch (Throwable ignored) { }
    }

    /** The stop: marked as sent (RESEND: the hold is off, the capture stays marked), the line, then the stop pair. */
    private void rawCapEnd(String kind, String why) {
        long start = RawCapture.startMs(this);
        int min = RawCapture.minutes(this);
        mainH.removeCallbacks(rawCapTimer); mainH.removeCallbacks(rawCapAfterReading);
        RawCapture.stopSentNow(this, System.currentTimeMillis());
        rawCapLog(kind, why + "; the stop pair is sent once more after the next connection", start, min);
        rawCapStopPair();
    }

    /** Review 140 M1: the stop pair once more, after the next connection; then the capture is cleared. */
    private void rawCapRepeat(String why) {
        long start = RawCapture.startMs(this);
        int min = RawCapture.minutes(this);
        mainH.removeCallbacks(rawCapResend);
        RawCapture.clear(this);
        rawCapLog("CAPTURE_STOP_REPEAT", why + ": the stop pair once more after the connection, capture cleared", start, min);
        rawCapStopPair();
    }

    /** 106 [01 00], 400 ms later 82 [01] (never inside an ECG reading). */
    private void rawCapStopPair() {
        sendPuffinPayload(106, new byte[] { 1, 0 }, "TOGGLE_IMU_MODE_OFF " + RawCapture.LABEL);
        mainH.postDelayed(() -> { if (!ecgSessionRunning) sendPuffinPayload(82, new byte[] { 1 }, "STOP_RAW_DATA " + RawCapture.LABEL); }, 400);
        mainH.postDelayed(() -> { if (!ecgSessionRunning) rawStop82Sent146(); }, 399);      // 0.146.0 D1: the 82 is checked (its reply must say result 1, else it goes once more: CAPTURE_STOP_VERIFY)
        rawResendStop146();      // 0.146.0 D1: no more revision-2 re-sends
    }

    /** The CAPTURE_ line with the flash backlog, written off the main thread (one database read: the newest event 29). */
    private void rawCapLog(final String kind, final String why, final long start, final int min) {
        final long now = System.currentTimeMillis();
        final android.content.SharedPreferences b = getSharedPreferences("backlog", MODE_PRIVATE);
        DayLog.bg(() -> {
            String ev = null;
            try { ev = StrapEvents.lastDec(MainActivity.this, 29); } catch (Throwable ignored) { }
            logRaw(RawCapture.line(kind, why, start, min, now, RawCapture.backlog(ev, b.getLong("write", -1L), b.getLong("read", -1L), b.getLong("behind", -1L), b.getLong("at_ms", 0L))));
        });
    }
    // 0.140.0 RAWCAP end
    // 0.146.0 GLUE begin
    // 0.146.0 (L-BLE): the strap glue of F1 (one send gate), D1 (capture revision 2, a checked stop), A1-A6 / B4 / B6 / B8 (SpO2 window jobs, window probes), A2 (night pulls), B7 (decode
    // self-check), B1 (night console), the reading-waits-for-catch guard, GuidedTest.Hooks (P4) and BatteryRunner.Host (P3). Every strap command goes through sendPuffinPayload (the
    // allow-list, the holds, the one write queue). The decisions are pure (Spo2Glue, Spo2Catch, SleepPull, WindowProbe, RawCapture: tested off the phone). Copy H: every entry returns first.

    // ---------------------------------------------------------------- F1: one send gate
    /** 0.146.0 (F1): the send comes from a guarded path (29 the restart, 147 / 151 / 152 inside a read probe's own send). Asked when the frame is queued: the guards are on only then. */
    static boolean guardedPath(int op) { return StrapRestart.passesGuard(op) || OpcodeReadProbe.passesGuard(op) || InReadingProbe.passesGuard(op) || WindowProbe.passesGuard(op); }

    /** 0.146.0 (F1): the gate in front of every direct write of the command characteristic. True = refused: the SENDGATE line, nothing written (the caller ends its queued op). */
    private boolean gateRefuses(byte[] f, String name, boolean guarded) {
        if (SendGate.allowsFrame(f, guarded)) return false;
        String l = SendGate.refuseLine(f, name);
        logRaw(l);
        try { line("*** " + l + " (not on the 0.146.0 allow-list: never written) ***"); } catch (Throwable ignored) { }
        return true;
    }

    private boolean gateRefuses(byte[] f, String name) { return gateRefuses(f, name, guardedPath(SendGate.opOf(f))); }

    // ---------------------------------------------------------------- shared helpers
    private static MainActivity link146() { return instance != null ? instance : headless; }
    private static android.os.Handler ui146() { return new android.os.Handler(android.os.Looper.getMainLooper()); }
    static final String CATCH_PREFS = "spo2_catch";
    private static android.content.SharedPreferences cp146(Context c) { return c.getApplicationContext().getSharedPreferences(CATCH_PREFS, Context.MODE_PRIVATE); }

    /** 0.146.0: the strap clock now (unix s) = phone clock + the last CLOCK_CHECK (prefs clockchk); NaN before any check. */
    static double strapNowS(Context c) {
        try {
            android.content.SharedPreferences p = c.getSharedPreferences("clockchk", Context.MODE_PRIVATE);
            if (p.getLong("at_ms", 0L) <= 0L) return Double.NaN;
            return System.currentTimeMillis() / 1000.0 + p.getFloat("diff_s", 0f);
        } catch (Throwable t) { return Double.NaN; }
    }

    /** For planning: strap minus phone in s (0 before any check: every pull sets the strap clock from the phone). */
    static double strapMinusPhone(Context c) { double s = strapNowS(c); return Double.isNaN(s) ? 0.0 : s - System.currentTimeMillis() / 1000.0; }

    private static long strapNowFloor(Context c) { return (long) Math.floor(System.currentTimeMillis() / 1000.0 + strapMinusPhone(c)); }

    /** Appends one line to a file of the app folder (the header first when the file is new). Append only. */
    private void appendFile146(String file, String header, String line) {
        try {
            java.io.File d = getExternalFilesDir(null);
            if (d == null) return;
            java.io.File f = new java.io.File(d, file);
            boolean fresh = !f.exists() || f.length() == 0L;
            try (java.io.FileWriter w = new java.io.FileWriter(f, true)) { if (fresh && header != null) w.write(header + "\n"); w.write(line + "\n"); }
        } catch (Throwable ignored) { }
    }

    /** 0.146.0 (SPEC section 0): why no strap command may go out now ("" = free): a reading (or one waiting to start), a pull, the stored-ECG fetch, a raw capture, a timed capture
     *  (unless skipCap: the window probe during a catch), a probe or scan (the window probe unless skipWindowProbe), a restart in flight. The link is checked by the callers. */
    private String busyWhy146(boolean skipCap, boolean skipWindowProbe) {
        long now = System.currentTimeMillis();
        if (ecgSessionRunning) return "a reading runs";
        if (readingWaitUntilMs > 0L) return "a reading waits to start";
        if (LeadRun.armPending(now) || triArmedNow()) return "a shared start is armed";      // FIX146 (BLE B1): no capture / catch / probe starts during a TRI-GO / lead-run countdown
        if (pullAckActive) return "a pull runs";
        if (pendingEcgStoredAnalysis) return "the stored ECG is being fetched";
        if (RawCapture.running(this, now)) return "the raw motion capture runs";
        if (!skipCap && capRunning(now)) return "a timed capture runs (" + capLabel + ")";
        if (AfeReadProbe.active() || OpcodeReadProbe.active() || InReadingProbe.active() || StrapConfigScan.active()) return "a read probe runs";
        if (!skipWindowProbe && WindowProbe.active()) return "a window probe runs";
        if (StrapRestart.inFlight(now)) return "a strap restart is in flight";
        return "";
    }

    private boolean linked146() { return gatt != null && cmdWrite != null; }

    // ---------------------------------------------------------------- timed captures (81 revision 2, the strap's own timer)
    static final int CAP_CATCH = 1, CAP_SLOT = 2, CAP_EV120 = 3, CAP_A4 = 4, CAP_GTEST = 5, OWN_RAWCAP = 9;
    private volatile String capLabel = "";
    private volatile long capStartMs, capUntilMs;
    private volatile boolean capMotion, cap108;
    private volatile int capOwner;
    private volatile int last81Owner; private volatile long last81Ms;
    private volatile int capMs146, capSeq146, capCloseFor146; private volatile String last81Why146 = "";      // FIX146: the timer asked (R9), the capture's number and the closer's (R7), why the raw 81 went (R1)
    static volatile String catchLast146 = "";
    private final Runnable capCloser = new Runnable() { @Override public void run() { capClose("timer"); } };

    boolean capRunning(long now) { return capStartMs > 0L && now < capUntilMs; }
    long capLeftMs(long now) { return capRunning(now) ? capUntilMs - now : 0L; }

    /** One timed capture: 81 [02][u32 LE ms] (a motion capture adds 106 [01 01] 600 ms later), its closing check after closeAfterMs. "" = sent, else why not. Main thread. */
    private String capStart(int owner, boolean motion, int ms, final String label, long closeAfterMs) {
        if (BuildConfig.COPY_H) return "copy H uses no strap";
        if (!linked146()) return "not connected";
        String busy = busyWhy146(false, true);
        if (!busy.isEmpty()) return busy;
        long now = System.currentTimeMillis();
        capOwner = owner; capMotion = motion; capLabel = label; cap108 = false; capStartMs = now; capUntilMs = now + closeAfterMs + 2000L;
        capMs146 = ms; capSeq146++;
        last81Owner = owner; last81Ms = now;
        sendPuffinPayload(81, Spo2Catch.body(ms), "START_RAW_DATA rev2 " + ms + " ms " + label);
        { long s147 = strapNowFloor(this); markBusy147(s147 - 5L, s147 + ms / 1000L + 15L); }      // 0.147.0 AFEWIN (AUDIT-BODY M4): this capture's span (a catch starts at its window - 20 s) for the missed-window and wrist paths
        if (motion) mainH.postDelayed(() -> { if (capRunning(System.currentTimeMillis()) && label.equals(capLabel)) sendPuffinPayload(106, new byte[] { 1, 1 }, "TOGGLE_IMU_MODE_ON " + label); }, 600);
        mainH.removeCallbacks(capCloser);
        capCloseFor146 = capSeq146; mainH.postDelayed(capCloser, closeAfterMs);
        return "";
    }

    private void capClear() { capStartMs = 0L; capUntilMs = 0L; capLabel = ""; capMotion = false; mainH.removeCallbacks(capCloser); }

    /** The closing check: the strap's live event 108 (optical back to 25 Hz) ended it by itself; else 82 [01] (a motion capture: 106 [01 00] first), labelled (CATCH_STOP_FORCED for a
     *  catch). Inside a reading the stop waits in 15-s steps (as the raw capture's, review 140 H2). why "user" = the guided test's Stop: always sent. Main thread. */
    private void capClose(String why) {
        try {
            if (capStartMs <= 0L) return;
            final String label = capLabel; int owner = capOwner; long now = System.currentTimeMillis();
            if (!"user".equals(why) && (capCloseFor146 != capSeq146 || Spo2Glue.closerStale(now, capUntilMs))) {      // FIX146 (BLE R7): a late closer never re-arms the holds inside a later reading
                boolean imuOff = Spo2Glue.staleImuOff(capMotion, ecgSessionRunning, linked146());      // DELTA (D2): a motion capture's IMU mode still goes off (never inside a reading)
                logRaw("CAPTURE_CLOSE_STALE " + label + " why=" + why + " late_s=" + Math.max(0L, now - capUntilMs) / 1000L + ": past its hold end, the strap's own timer ended it (holds not re-armed" + (imuOff ? "; 106 [01 00] only, IMU mode off)" : ", nothing sent)"));
                if (imuOff) sendPuffinPayload(106, new byte[] { 1, 0 }, "TOGGLE_IMU_MODE_OFF " + label);
                capClear(); return;
            }
            // was: if (cap108 && !"user".equals(why)) { logRaw("CAPTURE_TIMED_END " + label + " ended by the strap (live event 108, rate 25) after " + (now - capStartMs) / 1000L + " s"); capClear(); return; }      // 0.147.0 CAP124 (was)
            if (cap108 && !"user".equals(why)) { logRaw("CAPTURE_TIMED_END " + label + " ended by the strap (live event 124: raw stream off) after " + (now - capStartMs) / 1000L + " s"); capClear(); return; }      // 0.147.0 CAP124: CAP124 (S18): the capture end is event 124 act 2 stream 5 (cap108 keeps its name: set by on124_147 now)
            if (!linked146()) { logRaw("CAPTURE_TIMED_END " + label + " why=" + why + ": not connected, the strap's own timer ends it"); capClear(); return; }
            if (ecgSessionRunning) { capUntilMs = Math.max(capUntilMs, now + 20000L); mainH.removeCallbacks(capCloser); capCloseFor146 = capSeq146; mainH.postDelayed(capCloser, 15000L); return; }
            // was: String l = owner == CAP_CATCH ? Spo2Catch.T_STOP_FORCED + " " + label + " why=" + why + " (no live event 108 by start + 120 s)" : "CAPTURE_TIMED_STOP " + label + " why=" + why;      // 0.147.0 CAP124 (was)
            String l = owner == CAP_CATCH ? Spo2Catch.T_STOP_FORCED + " " + label + " why=" + why + " (no live event 124 'raw stream off' by start + 120 s)" : "CAPTURE_TIMED_STOP " + label + " why=" + why;      // 0.147.0 CAP124: CAP124 (S18)
            logRaw(l);
            if (owner == CAP_CATCH) { catchLast146 = l; appendFile146(Spo2Catch.FILE, Spo2Catch.CSV_HEADER, Spo2Catch.csvRow(now, strapNowFloor(this), "STOP_FORCED", cp146(this).getInt("mode", 0) & 1, lastPlan146, -1L, 0, why)); }
            if (capMotion) {
                sendPuffinPayload(106, new byte[] { 1, 0 }, "TOGGLE_IMU_MODE_OFF " + label);
                capUntilMs = now + 1500L; mainH.removeCallbacks(capCloser);
                mainH.postDelayed(() -> { if (!ecgSessionRunning) sendPuffinPayload(82, new byte[] { 1 }, "STOP_RAW_DATA " + label); capClear(); }, 400);
            } else { sendPuffinPayload(82, new byte[] { 1 }, "STOP_RAW_DATA " + label); capClear(); }
        } catch (Throwable ignored) { }
    }

    /** sendPuffinPayload: another path's 81 / 82 / 106 waits while a timed capture runs (its own commands carry its label). */
    private boolean capHolds146(int cmd, String name) {
        String lab = capLabel;
        if (!Spo2Glue.holds(cmd, name, lab, capRunning(System.currentTimeMillis()))) return false;
        logRaw(Spo2Catch.T_HOLD + " " + name + " not sent: the timed capture " + lab + " runs (a second START is not idempotent, a stop would end it)");
        return true;
    }

    // ---------------------------------------------------------------- replies and live events (RX thread)
    /** Every command reply (type 0x24): the window probe, the 81 / 82 replies of the timed captures and of the raw capture (D1). */
    private void strapReply146(int cmd, byte[] f) {
        try { WindowProbe.onReply(cmd, f); } catch (Throwable ignored) { }
        if (cmd == 81) { final long[] r = Spo2Glue.reply81(f); if (r != null) mainH.post(() -> on81Reply146(r)); }
        else if (cmd == 82) { final int r = Spo2Glue.reply82(f); mainH.post(() -> on82Reply146(r)); }
    }

    private void on81Reply146(long[] r) {
        long now = System.currentTimeMillis();
        int owner = now - last81Ms <= 5000L ? last81Owner : 0;
        if (owner == 0) return;
        last81Owner = 0;
        if (owner == OWN_RAWCAP) {
            logRaw("CAPTURE_81_REPLY result=" + r[0] + " rev=" + r[1] + " ms=" + r[2]);
            final String w81 = last81Why146;
            if (Spo2Glue.imuAfter81(w81, r[0]) && !rawPaused146) mainH.postDelayed(() -> {      // FIX146 (BLE R1): a re-sent 81 that started a new timer gets 106 [01 01] again (raw motion), as every start pairs them
                if (rawPaused146 || RawCapture.state(this, System.currentTimeMillis()) != RawCapture.RUNNING) return;
                sendPuffinPayload(106, new byte[] { 1, 1 }, "TOGGLE_IMU_MODE_ON " + RawCapture.LABEL + " (after the " + w81 + " 81)");
                logRaw("CAPTURE_IMU_AGAIN why=" + w81 + ": 106 [01 01] after the 81 the strap took (result 1)");
            }, 600);
            rawCapResendAfterReply146((int) r[0], r[2]);
            return;
        }
        logRaw("CATCH_81_REPLY owner=" + owner + " result=" + r[0] + " rev=" + r[1] + " ms=" + r[2] + (owner == CAP_A4 ? " (A4: result 1 with ms = the timer the strap took)" : ""));
        if (owner == CAP_A4) cp146(this).edit().putLong("a4_reply_ms", r[0] == 1 ? r[2] : -r[2]).apply();
    }

    /** Live strap events (not those of a pull): event 108 rate 25 ends a timed capture early; B8 window-probe STATE reads at wrist / charger / battery-low events; B4 re-anchors at
     *  event 120 and WRIST_ON. */
    private void onStrapEvent146(int id, byte[] payload) {
        if (BuildConfig.COPY_H || pullAckActive) return;
        if (id == 108) { final int rate = Spo2Glue.ev108Rate(payload); if (rate > 0) mainH.post(() -> on108_146(rate)); }
        if (id == 124 && StrapEvents.rawStreamOff(StrapEvents.inner(payload))) mainH.post(() -> on124_147());      // 0.147.0 CAP124 (S18): event 124 act 2 stream 5 (raw stream off, live 50 / 50 in 7 days of A) ends a timed capture
        final String tr = WindowProbe.stateTrigger(id, payload);
        if (tr != null) for (final long d : WindowProbe.STATE_DELAYS_MS) mainH.postDelayed(() -> windowProbe146(WindowProbe.STATE, tr + "+" + d / 1000L, false), d);
        if (id == 120 || id == 9) mainH.postDelayed(() -> DayLog.bg(() -> replanEv120_146()), 3000L);
    }

    private void on108_146(int rate) {
        long now = System.currentTimeMillis();
        logRaw("CATCH_EV108 rate=" + rate + " live" + (capRunning(now) ? " capture=" + capLabel + " at_s=" + (now - capStartMs) / 1000L : ""));
        // was: if (rate == 25 && capRunning(now) && now - capStartMs > 30000L) { cap108 = true; capClose("event108"); }      // 0.147.0 CAP124 (was)
        // event 108 = the ECG session (50 at its start with 113, 25 at its stop with 114, 152 / 152 each), never a raw capture (0 / 29): it no longer closes one      // 0.147.0 CAP124: CAP124 (S18): logged only; the capture end is event 124 act 2 stream 5 (on124_147)
    }

    // 0.147.0 CAP124 begin
    /** 0.147.0 (AUDIT-DECODE S18): the strap's raw stream went off (live event 124 act 2 stream 5: at STOP_RAW_DATA or when the asked time ran out, EVENTS 2, 31 / 31): a timed capture
     *  running over 30 s ended by itself, so no 82 is sent (CAPTURE_TIMED_END). Event 108 came only with pulls (30 / 30 in 7 days of A) and marks the ECG session, so it never did this. Main thread.
     *  FINAL (REVIEW-FREEZE-2 F1): not for a MOTION capture (the guided tests' long captures): its own closer still sends 106 [01 00] (IMU mode off) and then 82, as in 0.146.1. */
    private void on124_147() {
        long now = System.currentTimeMillis();
        logRaw("CATCH_EV124 raw stream off live" + (capRunning(now) ? " capture=" + capLabel + " at_s=" + (now - capStartMs) / 1000L : ""));
        if (capRunning(now) && now - capStartMs > 30000L && !capMotion) { cap108 = true; capClose("event124"); }      // FINAL (REVIEW-FREEZE-2 F1): a MOTION capture keeps the closer (106 [01 00] then 82, as 0.146.1)
    }
    // 0.147.0 CAP124 end
    // ---------------------------------------------------------------- D1: the raw capture's revision-2 sends and checked stop
    private volatile long rawResendAtMs146;
    private final Runnable rawCapResend81 = new Runnable() { @Override public void run() { rawCap81("resend"); } };
    private volatile boolean rawStopWait; private volatile int rawStopTry, rawStopResult = -1;
    private final Runnable rawStopCheck = new Runnable() { @Override public void run() { rawStopVerify146(); } };

    /** D1: 81 [02][u32 LE ms] for what is left (+ 30 s, at most 600 s); while one send cannot cover it, again in 590 s (and 1 s after a running timer's end, see the reply). Main thread. */
    void rawCap81(String why) {
        try {
            long now = System.currentTimeMillis();
            mainH.removeCallbacks(rawCapResend81); rawResendAtMs146 = 0L;
            if (rawPaused146 && !"resume".equals(why)) return;      // FIX146 (BLE R2): paused for a reading: no 81 until the reading ended
            if (RawCapture.state(this, now) != RawCapture.RUNNING) return;
            long rem = RawCapture.remainingMs(this, now);
            if (!linked146()) { rawResendAtMs146 = now + 30000L; mainH.postDelayed(rawCapResend81, 30000L); return; }
            int ms = RawCapture.chunkMs(rem);
            last81Owner = OWN_RAWCAP; last81Ms = now; last81Why146 = why;
            sendPuffinPayload(81, RawCapture.body81(ms), "START_RAW_DATA rev2 " + ms + " ms " + RawCapture.LABEL);
            { long s147 = strapNowFloor(this); markBusy147(s147 - 5L, s147 + ms / 1000L + 15L); }      // 0.147.0 AFEWIN: the raw capture's span
            if (!"start".equals(why)) logRaw("CAPTURE_RESEND why=" + why + " rev2 ms=" + ms + " left_min=" + rem / 60000L);
            if (RawCapture.needsResend(rem)) { rawResendAtMs146 = now + RawCapture.RESEND_EVERY_MS; mainH.postDelayed(rawCapResend81, RawCapture.RESEND_EVERY_MS); }
        } catch (Throwable ignored) { }
    }

    private void rawCapResendAfterReply146(int result, long ms) {
        if (rawPaused146) return;      // FIX146: paused for a reading
        long next = RawCapture.nextResendMs(result, ms), now = System.currentTimeMillis();
        if (next >= RawCapture.RESEND_EVERY_MS || RawCapture.state(this, now) != RawCapture.RUNNING) return;
        mainH.removeCallbacks(rawCapResend81); rawResendAtMs146 = now + next; mainH.postDelayed(rawCapResend81, next);
        logRaw("CAPTURE_RESEND_FOLLOWUP the strap's timer still runs " + ms + " ms (a re-send does not restart it): sent again 1 s after it ends");
    }

    /** D1: no more re-sends (the stop pair goes out). */
    private void rawResendStop146() { mainH.removeCallbacks(rawCapResend81); rawResendAtMs146 = 0L; }

    /** D1: the raw capture's 82 goes out now (rawCapStopPair): its reply is awaited 3 s. */
    private void rawStop82Sent146() { rawStopWait = true; rawStopTry = 1; rawStopResult = -1; mainH.removeCallbacks(rawStopCheck); mainH.postDelayed(rawStopCheck, RawCapture.STOP_VERIFY_MS + 400L); }

    private void on82Reply146(int r) { if (rawStopWait && rawStopResult < 0) rawStopResult = r; }

    private void rawStopVerify146() {
        if (!rawStopWait) return;
        int r = rawStopResult;
        boolean again = r != 1 && rawStopTry == 1 && linked146() && !ecgSessionRunning;
        logRaw(RawCapture.stopVerifyLine(rawStopTry, r, again));
        if (again) { rawStopTry = 2; rawStopResult = -1; sendPuffinPayload(82, new byte[] { 1 }, "STOP_RAW_DATA " + RawCapture.LABEL + " (stop check, once more)"); mainH.postDelayed(rawStopCheck, RawCapture.STOP_VERIFY_MS); }
        else rawStopWait = false;
    }

    // ---------------------------------------------------------------- FIX146 (BLE R2): the raw capture paused for a reading, resumed after it
    private volatile boolean rawPaused146; private volatile long rawReadingEndMs146;
    private final Runnable rawPauseCheck146 = new Runnable() { @Override public void run() { rawResumeStep146(); } };

    /** onEcgStartStopTapped, right before a reading starts: a running raw capture is paused first with its own 82 [01] (CAPTURE_PAUSED_FOR_READING), so none of its 600-s timers can
     *  end inside the reading (a timer end cuts the reading's R20); the reading's own 81 / 82 / 106 then pass. Its revision-2 chain goes again after the reading (CAPTURE_RESUMED). */
    private void rawPauseForReading146() {
        try {
            if (BuildConfig.COPY_H) return;
            long now = System.currentTimeMillis();
            if (!Spo2Glue.pauseForReading(RawCapture.state(this, now) == RawCapture.RUNNING, rawPaused146) || !linked146()) return;
            rawResendStop146();
            rawPaused146 = true; rawReadingEndMs146 = 0L;
            sendPuffinPayload(82, new byte[] { 1 }, "STOP_RAW_DATA " + RawCapture.LABEL + " (paused for a reading)");
            logRaw("CAPTURE_PAUSED_FOR_READING left_min=" + RawCapture.remainingMs(this, now) / 60000L + ": the capture's own 82 first; its revision-2 chain goes again after the reading while its planned end is ahead");
            mainH.removeCallbacks(rawPauseCheck146); mainH.postDelayed(rawPauseCheck146, 15000L);
        } catch (Throwable ignored) { }
    }

    private void rawResumeStep146() {
        try {
            mainH.removeCallbacks(rawPauseCheck146);
            long now = System.currentTimeMillis();
            boolean reading = ecgSessionRunning || readingWaitUntilMs > 0L || pullAckActive || LeadRun.armPending(now) || triArmedNow();      // DELTA (D1): also the reading's stored-ECG pull (stop + 3 s) and a shared-start countdown
            if (reading) rawReadingEndMs146 = 0L; else if (rawReadingEndMs146 == 0L) rawReadingEndMs146 = now;
            int a = Spo2Glue.resumeAction(rawPaused146, reading, rawReadingEndMs146, now, RawCapture.state(this, now) == RawCapture.RUNNING);
            if (a == Spo2Glue.RESUME_WAIT) { mainH.postDelayed(rawPauseCheck146, 5000L); return; }
            rawPaused146 = false;
            if (a != Spo2Glue.RESUME_NOW) { logRaw("CAPTURE_RESUMED none: the capture's planned end passed during the reading (its stop pair follows)"); return; }
            if (!linked146()) { logRaw("CAPTURE_RESUMED deferred: not connected; the reconnect check sends the chain again"); return; }
            logRaw("CAPTURE_RESUMED after the reading: " + RawCapture.remainingMs(this, now) / 60000L + " min left (81 revision 2, then 106 [01 01])");
            rawCap81("resume");
            mainH.postDelayed(() -> { if (!rawPaused146 && RawCapture.state(this, System.currentTimeMillis()) == RawCapture.RUNNING) sendPuffinPayload(106, new byte[] { 1, 1 }, "TOGGLE_IMU_MODE_ON " + RawCapture.LABEL + " (resumed)"); }, 600);
        } catch (Throwable ignored) { }
    }

    // ---------------------------------------------------------------- A1 / A3 / A4 / A5 / B4 / B7: after every pull
    static volatile Spo2Catch.Plan lastPlan146;
    static volatile java.util.List<byte[]> lastPlanFrames147;      // 0.147.0 R4: the R18 records the newest plan used (AfeWatch.windowStep judges its windows on them)
    static volatile java.util.List<byte[]> lastPull146 = new java.util.ArrayList<byte[]>();
    static volatile int lastState146 = -1;
    static volatile int gtPullEvery146 = 0;
    static volatile long gtPullUntil146 = 0L;      // FIX146: the guided interval's expiry (phone ms): the test's planned end + 30 min

    /** FIX146 (BLE R3 / TREE R1): a guided run is active (its pull interval may stand). */
    private boolean gtRunActive146() { try { return GuidedTest.active(GuidedTest.current(guidedHooks(this))); } catch (Throwable t) { return false; } }

    /** FIX146: the guided pull interval back to the normal plan (GTEST_PULL_EVERY cleared). */
    private static void clearPullEvery146(Context c, String why) {
        int was = gtPullEvery146;
        gtPullEvery146 = 0; gtPullUntil146 = 0L;
        try { c.getApplicationContext().getSharedPreferences("guided_test", Context.MODE_PRIVATE).edit().putInt("pull_every", 0).putLong("pull_every_until", 0L).apply(); } catch (Throwable ignored) { }
        appLog("GTEST_PULL_EVERY cleared (was " + was + ") why=" + why.replace(' ', '_') + ": the logger's normal pulls again");
    }
    private long pullAvoidLogMs146; private int unk146 = -1;

    /** recordPullOutcomeAndSummarize (every pull end): this pull's frames; 3 s later (its events are stored by then), on the database thread, the window plan, the jobs and their alarm,
     *  the A4 / A5 scorers, the night's 17 GETs, the decode self-check; then GuidedTest.afterPull on the main thread. */
    private void afterPull146() {
        if (BuildConfig.COPY_H) return;
        java.util.List<byte[]> s;
        try { s = new java.util.ArrayList<byte[]>(historicalFragments); } catch (Throwable t) { try { s = new java.util.ArrayList<byte[]>(historicalFragments); } catch (Throwable t2) { s = new java.util.ArrayList<byte[]>(); } }
        final java.util.List<byte[]> snap = s;
        lastPull146 = snap;
        mainH.postDelayed(() -> DayLog.bg(() -> pullWork146(snap)), 3000L);
    }

    /** The R18 records the plan needs: the last 14 h of DayLog r18 (only when the newest state is SLEEP: an entry can be hours old) and this pull's. */
    private java.util.List<byte[]> planFrames146(Context c, java.util.List<byte[]> snap, long nowS, boolean withDb) {
        java.util.List<byte[]> fr = new java.util.ArrayList<byte[]>();
        if (withDb) { try { fr.addAll(DayLog.r18Source(c).between(nowS - 14L * 3600L, nowS + 600L)); } catch (Throwable ignored) { } }
        if (snap != null) for (byte[] f : snap) if (Spo2Glue.isR18(f)) fr.add(f);
        return fr;
    }

    private void pullWork146(java.util.List<byte[]> snap) {
        try {
            Context c = getApplicationContext();
            long nowMs = System.currentTimeMillis(), nowS = strapNowFloor(c);
            int snapSt = Spo2Glue.newestState(snap), st = snapSt >= 0 ? snapSt : lastState146;
            // was: Spo2Catch.Plan p = Spo2Catch.plan(planFrames146(c, snap, nowS, st == 2), nowS + 30L);      // 0.147.0 R4 (was)
            java.util.List<byte[]> pf147 = planFrames146(c, snap, nowS, st == 2); Spo2Catch.Plan p = Spo2Catch.plan(pf147, nowS + 30L); lastPlanFrames147 = pf147;      // 0.147.0 R4: the plan's records kept for the missed-window path
            lastPlan146 = p;
            if (p.lastState >= 0) { lastState146 = p.lastState; cp146(c).edit().putInt("last_state", p.lastState).apply(); }
            logRaw(Spo2Catch.line(p));
            appendFile146(Spo2Catch.FILE, Spo2Catch.CSV_HEADER, Spo2Catch.csvRow(nowMs, nowS, "PLAN", cp146(c).getInt("mode", 0) & 1, p, -1L, 0, p.ok ? "" : p.why));
            a4Score146(c, snap, nowMs);
            slotScore146(c, snap, nowS);
            night17_146(c, p, snap, nowMs);
            planJobs146(c, p, nowS, nowMs);
            decodeCheck146(c, snap, nowMs);
            afeWatch1461(c, snap);      // 0.146.1 AFEWATCH: is the sensor chip still taking its settings (A970)
            lastPlanFrames147 = null;      // 0.147.0 AFEWIN (REVIEW-CODE RISK-9): the 14 h of R18 (about 7-8 MB) are not kept until the next pull
            spo2Calc146(snap);      // 0.146.0 SPO2CALC: A7 rows of this pull's red / infrared seconds (catches, A4, slot test, guided captures) for the Rest card and the export
        } catch (Throwable t) { logRaw("CATCH_ERROR after the pull: " + t); }
        mainH.post(() -> { try { GuidedTest.afterPull(guidedHooks(MainActivity.this)); } catch (Throwable t) { logRaw("GTEST_ERROR afterPull " + t); } });
    }

    /** The plan from the stored records alone (the switch turned on, the slot test armed): the jobs again. Database thread. */
    private void replanFromStore146() {
        try {
            Context c = getApplicationContext(); long nowMs = System.currentTimeMillis(), nowS = strapNowFloor(c);
            Spo2Catch.Plan p = Spo2Catch.plan(planFrames146(c, null, nowS, true), nowS + 30L);
            lastPlan146 = p;
            planJobs146(c, p, nowS, nowMs);
        } catch (Throwable t) { logRaw("CATCH_ERROR replan: " + t); }
    }

    /** The jobs for the next window (A1 catch or A5 slot test) and the next report capture (B4), then their one alarm. */
    private void planJobs146(Context c, Spo2Catch.Plan p, long nowS, long nowMs) { planJobs146(c, p, nowS, nowMs, false); }

    /** ev120Only (FIX146, BLE R8): the report job again, the window job kept as it is (a live event 120 / WRIST_ON never rewrites it). A guided window test running its steps: no
     *  window or report job (B2 / R4). A window already dispatched is not planned twice (job_win_done). */
    private void planJobs146(Context c, Spo2Catch.Plan p, long nowS, long nowMs, boolean ev120Only) {
        android.content.SharedPreferences sp = cp146(c);
        String night = Spo2Glue.nightKey(nowMs, java.util.TimeZone.getDefault());
        if (!night.equals(sp.getString("night", ""))) sp.edit().putString("night", night).putInt("n_tonight", 0).apply();
        boolean on = sp.getBoolean("enabled", true), a4 = sp.getLong("a4_pass_ms", 0L) > 0L;
        int mode = sp.getInt("mode", 0);
        String gt = gtestWindow146(c);
        StringBuilder why = new StringBuilder(), whyE = new StringBuilder();
        Spo2Glue.Job w;
        if (ev120Only) {
            w = Spo2Glue.Job.decode(sp.getString("job_win", "")); why.append(sp.getString("why_win", ""));
            if (w != null && Math.abs(w.windowS - sp.getLong("job_win_done", -1L)) <= 3L) { why.setLength(0); why.append("window " + w.windowS + " already dispatched"); w = null; }      // DELTA (N1): a job_win read just before its dispatch is never written back
        }
        else if (gt != null) { w = null; why.append("a guided window test runs (" + gt + ")"); }
        else {
            w = Spo2Glue.windowJob(p, on, a4, mode, sp.getInt("n_tonight", 0), sp.getBoolean("slot_armed", false), nowS, why);
            if (w != null && Math.abs(w.windowS - sp.getLong("job_win_done", -1L)) <= 3L) { why.setLength(0); why.append("window " + w.windowS + " already dispatched"); w = null; }
        }
        Spo2Glue.Job e = gt != null ? null : (mode & 4) != 0 ? null : Spo2Glue.ev120Job(ev120Anchor146(c), nowS, p, on, a4, whyE);
        if (gt != null) whyE.append("a guided window test runs (" + gt + ")");
        String ow = sp.getString("job_win", ""), oe = sp.getString("job_ev120", ""), nw = w == null ? "" : w.encode(), ne = e == null ? "" : e.encode();
        sp.edit().putString("job_win", nw).putString("job_ev120", ne).putString("why_win", why.toString()).putString("why_ev120", whyE.toString()).apply();
        if (!ow.equals(nw) || !oe.equals(ne)) logRaw("CATCH_JOBS window=" + (w == null ? "none(" + why.toString().replace(' ', '_') + ")" : w.toString().replace(' ', '_')) + " ev120=" + (e == null ? "none(" + whyE.toString().replace(' ', '_') + ")" : e.toString().replace(' ', '_')));
        armJobs146(c);
    }

    /** One SPO2_CATCH alarm for the earlier job (LoggerAlarm 7102); none when no job. */
    private void armJobs146(Context c) {
        android.content.SharedPreferences sp = cp146(c);
        Spo2Glue.Job first = Spo2Glue.earliest(Spo2Glue.Job.decode(sp.getString("job_win", "")), Spo2Glue.Job.decode(sp.getString("job_ev120", "")));
        if (first == null) { LoggerAlarm.cancelCatch(c); sp.edit().putLong("alarm_ms", 0L).apply(); return; }
        long atMs = Math.max(System.currentTimeMillis() + 1000L, Math.round((Spo2Glue.alarmS(first) - strapMinusPhone(c)) * 1000.0));
        boolean set = LoggerAlarm.scheduleCatch(c, atMs);
        sp.edit().putLong("alarm_ms", set ? atMs : 0L).apply();
    }

    /** B4: the newest event 120 or WRIST_ON second stored (strap s), 0 without one. */
    private static double ev120Anchor146(Context c) {
        double a = 0;
        try { StrapEvents.Raw r = StrapEvents.newest(c, 120); if (r != null) a = Math.max(a, r.ts); } catch (Throwable ignored) { }
        try { StrapEvents.Raw r = StrapEvents.newest(c, 9); if (r != null) a = Math.max(a, r.ts); } catch (Throwable ignored) { }
        return a;
    }

    /** B4: a live event 120 or WRIST_ON moved the anchor: the report job again. Database thread. */
    private void replanEv120_146() {
        try {
            Context c = getApplicationContext(); long nowMs = System.currentTimeMillis(), nowS = strapNowFloor(c);
            Spo2Catch.Plan p = lastPlan146;
            if (p == null || nowS + 30L - p.now > PLAN_STALE_S146) {      // FIX146 (BLE R8): a missing or stale plan is recomputed from the newest stored records, never used as it is
                p = Spo2Catch.plan(planFrames146(c, null, nowS, true), nowS + 30L);
                logRaw("CATCH_EV120 replan: the window plan was " + (lastPlan146 == null ? "missing" : "stale") + ", recomputed from the newest stored records (" + Spo2Catch.line(p) + ")");
                lastPlan146 = p;
            }
            planJobs146(c, p, nowS, nowMs, true);
        } catch (Throwable ignored) { }
    }
    static final long PLAN_STALE_S146 = 2400L;

    /** B2 / R4: the id of a guided window test (A5 / A6 / A6B / A6C) running its steps, else null. */
    private String gtestWindow146(Context c) {
        try { GuidedTest.Run r = GuidedTest.current(guidedHooks(c)); return GuidedTest.windowTestRunning(r) ? r.id : null; } catch (Throwable t) { return null; }
    }

    /** The SPO2_CATCH alarm (LoggerAlarmReceiver, main thread): a wake lock for the job's 3 minutes, then the due jobs on the screen that holds the strap link. */
    static void spo2CatchAlarm(Context app) {
        if (BuildConfig.COPY_H) return;
        final MainActivity m = link146();
        if (m == null) { appLog(Spo2Catch.T_SKIP + " alarm: no screen holds the strap link"); catchLast146 = "alarm with no strap link"; return; }
        wakeFor146(app, 220000L);
        m.mainH.post(() -> m.runDueJobs146());
    }

    private static android.os.PowerManager.WakeLock wake146, wakeGt146;
    private static void wakeFor146(Context c, long ms) { wakeFor146(c, ms, false); }
    /** FIX146 (BLE N1): one wake lock per request kind (catch alarm 220 s, guided tick 60 s): a short tick never cuts a running catch's hold time. */
    private static void wakeFor146(Context c, long ms, boolean gtest) {
        try {
            synchronized (MainActivity.class) {
                android.os.PowerManager.WakeLock w = gtest ? wakeGt146 : wake146;
                if (w == null) {
                    android.os.PowerManager pm = (android.os.PowerManager) c.getSystemService(Context.POWER_SERVICE);
                    if (pm == null) return;
                    w = pm.newWakeLock(android.os.PowerManager.PARTIAL_WAKE_LOCK, gtest ? "mgecg:gtest" : "mgecg:spo2catch"); w.setReferenceCounted(false);
                    if (gtest) wakeGt146 = w; else wake146 = w;
                }
                w.acquire(ms);
            }
        } catch (Throwable ignored) { }
    }

    /** The jobs whose alarm time has come: each one's timeline (probes T - 60 / T + 10 for a catch, the start), then the alarm of the job left. Main thread. */
    private void runDueJobs146() {
        Context c = this; android.content.SharedPreferences sp = cp146(c);
        long nowS = strapNowFloor(c); double d = strapMinusPhone(c);
        Spo2Glue.Job w = Spo2Glue.Job.decode(sp.getString("job_win", "")), e = Spo2Glue.Job.decode(sp.getString("job_ev120", ""));
        boolean any = false;
        if (w != null && Spo2Glue.alarmS(w) <= nowS + 5L) { sp.edit().putString("job_win", "").putLong("job_win_done", w.windowS).apply(); timeline146(w, d); any = true; }
        if (e != null && Spo2Glue.alarmS(e) <= nowS + 5L) { sp.edit().putString("job_ev120", "").apply(); timeline146(e, d); any = true; }
        if (!any) logRaw("CATCH_ALARM early: nothing due yet (the alarm is set again)");
        armJobs146(c);
    }

    private void timeline146(final Spo2Glue.Job j, double d) {
        long now = System.currentTimeMillis();
        if (j.kind == Spo2Glue.J_CATCH) {
            long tMs = Math.round((j.windowS - d) * 1000.0);
            long a = tMs - Spo2Glue.PROBE_BEFORE_S * 1000L - now, b = tMs + Spo2Glue.PROBE_AFTER_S * 1000L - now;
            if (a > -15000L) mainH.postDelayed(() -> catchProbe146("T-60", false, j.windowS), Math.max(0L, a));
            if (b > -15000L) mainH.postDelayed(() -> catchProbe146("T+10", true, j.windowS), Math.max(0L, b));
        }
        mainH.postDelayed(() -> jobStart146(j), Math.max(0L, Math.round((j.startS - d) * 1000.0) - now));
    }

    /** A catch's WIN probe, skipped while a guided window test runs its steps (FIX146 B2 / R4: the test probes its own windows). */
    private void catchProbe146(String trigger, boolean duringCap, long windowS) {
        String gt = gtestWindow146(this);
        if (gt != null) { logRaw(Spo2Catch.T_SKIP + " PROBE window=" + windowS + " trigger=" + trigger + " reason=gtest id=" + gt); return; }
        windowProbe146(WindowProbe.WIN, trigger, duringCap);
    }

    private boolean planHas146(long t) {
        Spo2Catch.Plan p = lastPlan146;
        if (p == null || !p.ok) return false;
        for (long s : p.slots) if (Math.abs(s - t) <= 3L) return true;
        return false;
    }

    /** A job's start: the checks again (late, switch, A4, the night's cap, the window still planned, busy), then the timed capture; CATCH_START / SLOT_TEST / CATCH_EV120 or CATCH_SKIP. */
    private void jobStart146(Spo2Glue.Job j) {
        Context c = this; android.content.SharedPreferences sp = cp146(c);
        long nowMs = System.currentTimeMillis(), nowS = strapNowFloor(c);
        int mode = sp.getInt("mode", 0);
        String why = "";
        if (!Spo2Glue.startable(j, nowS)) why = "late by " + (nowS - j.startS) + " s";
        else if (!sp.getBoolean("enabled", true)) why = "catches off";
        else if (sp.getLong("a4_pass_ms", 0L) <= 0L) why = "A4 not passed";
        else if (j.kind == Spo2Glue.J_CATCH && sp.getInt("n_tonight", 0) >= Spo2Catch.MAX_PER_NIGHT) why = Spo2Catch.MAX_PER_NIGHT + " catches tonight";
        else if (j.kind != Spo2Glue.J_EV120 && !planHas146(j.windowS)) why = "the window is no longer planned";
        else if ((j.kind == Spo2Glue.J_CATCH || j.kind == Spo2Glue.J_EV120) && afeFlagged147(c)) why = "the sensor chip is not taking its settings (AfeWatch flag): no catch until Restart strap";      // 0.147.0 AFEWIN (AUDIT-STABLE S5)
        String gt = why.isEmpty() ? gtestWindow146(c) : null;
        if (gt != null) why = "gtest";      // FIX146 (B2 / R4): a guided window test runs its steps: its own captures, not the app's
        if (why.isEmpty()) {
            int owner = j.kind == Spo2Glue.J_CATCH ? CAP_CATCH : j.kind == Spo2Glue.J_SLOT ? CAP_SLOT : CAP_EV120;
            long close = j.kind == Spo2Glue.J_CATCH ? Spo2Glue.CATCH_CHECK_S * 1000L : j.ms + Spo2Glue.CLOSE_AFTER_MS;
            why = capStart(owner, false, j.ms, j.label, close);
        }
        String l;
        if (why.isEmpty()) {
            if (j.kind == Spo2Glue.J_CATCH) sp.edit().putInt("n_tonight", sp.getInt("n_tonight", 0) + 1).apply();
            if (j.kind == Spo2Glue.J_SLOT) sp.edit().putBoolean("slot_armed", false).putLong("slot_t", j.windowS).putLong("slot_sent_ms", nowMs).putString("slot_result", "").apply();
            String tok = j.kind == Spo2Glue.J_CATCH ? Spo2Catch.T_START : j.kind == Spo2Glue.J_SLOT ? Spo2Catch.T_SLOT_TEST : Spo2Catch.T_EV120;
            l = tok + " " + j.toString().replace(' ', '_') + " sent_strap_s=" + nowS + (j.kind == Spo2Glue.J_CATCH ? " n_tonight=" + sp.getInt("n_tonight", 0) : "");
        } else l = gt != null ? Spo2Glue.gtestSkipLine(j.kind, j.windowS, gt) : Spo2Catch.T_SKIP + " " + Spo2Glue.kindName(j.kind) + " window=" + j.windowS + " why=" + why.replace(' ', '_');
        logRaw(l); catchLast146 = l;
        appendFile146(Spo2Catch.FILE, Spo2Catch.CSV_HEADER, Spo2Catch.csvRow(nowMs, nowS, why.isEmpty() ? Spo2Glue.kindName(j.kind) : "SKIP", mode & 1, lastPlan146, j.startS, j.ms, why.isEmpty() ? "window=" + j.windowS : why));
    }

    /** A4: the awake test's score from each pull until it is decided (the 60-s test: 40 raw optical frames within 70 s of the send; the long test: how long the frames lasted). */
    private void a4Score146(Context c, java.util.List<byte[]> snap, long nowMs) {
        android.content.SharedPreferences sp = cp146(c);
        long send = sp.getLong("a4_send_s", -1L), sendMs = sp.getLong("a4_send_ms", 0L); int req = sp.getInt("a4_req_ms", 0);
        if (send <= 0L || sp.getBoolean("a4_scored", false)) return;
        String acc = Spo2Glue.a4Accumulate(sp.getString("a4_idx", ""), snap, send);      // FIX146 (BLE R5): the frames of one capture can split across pulls: counted over all of them
        int n = Spo2Catch.a4Count(snap, send), best = Spo2Glue.a4Distinct(acc);
        boolean covered = sp.getBoolean("a4_covered", false) || Spo2Glue.a4Covered(snap, send);
        long last = Spo2Glue.r20LastTs(snap, send, send + req / 1000L + 120L), span = Math.max(sp.getLong("a4_span_s", -1L), last > 0L ? last - send : -1L);
        android.content.SharedPreferences.Editor ed = sp.edit().putInt("a4_frames", best).putLong("a4_span_s", span).putString("a4_idx", acc).putBoolean("a4_covered", covered);
        String l = null;
        if (req <= Spo2Catch.A4_MS && best >= Spo2Catch.A4_MIN_FRAMES) { ed.putBoolean("a4_scored", true); if (sp.getLong("a4_pass_ms", 0L) <= 0L) ed.putLong("a4_pass_ms", nowMs); l = Spo2Catch.T_A4 + " pass frames=" + best + " (over the pulls; an 81 with no reading made the strap store raw optical data)"; }
        else if (req <= Spo2Catch.A4_MS && covered) { ed.putBoolean("a4_scored", true); l = Spo2Catch.T_A4 + " not passed frames=" + best + " (the pulls cover the whole 70 s; 40 needed)"; }
        else if (req > Spo2Catch.A4_MS && Spo2Glue.covers(snap, send + req / 1000L + 60L)) { ed.putBoolean("a4_scored", true); l = Spo2Catch.T_A4 + " long ms=" + req + " raw_optical_until_s=" + span + " frames_first_70s=" + best + (span > 0L && span < 700L ? " (the strap ended it near 600 s: a cap)" : ""); }
        else if (nowMs - sendMs > 3L * 3600000L) { ed.putBoolean("a4_scored", true); l = Spo2Catch.T_A4 + " not passed frames=" + best + " (3 h of pulls)"; }
        else if (n > 0) l = Spo2Catch.T_A4 + " counting frames=" + best + " span_s=" + span;
        ed.apply();
        if (l != null) { logRaw(l); catchLast146 = l; }
    }

    /** A5 scorer: once the records reach past the slot test's window, did the window show (b82 seconds) while the capture spanned it. */
    private void slotScore146(Context c, java.util.List<byte[]> snap, long nowS) {
        android.content.SharedPreferences sp = cp146(c);
        long t = sp.getLong("slot_t", 0L);
        if (t <= 0L || !sp.getString("slot_result", "").isEmpty()) return;
        java.util.List<byte[]> fr = new java.util.ArrayList<byte[]>();
        try { fr.addAll(DayLog.r18Source(c).between(t - 5L, t + 41L)); } catch (Throwable ignored) { }
        if (snap != null) for (byte[] f : snap) if (Spo2Glue.isR18(f)) fr.add(f);
        if (!Spo2Glue.covers(fr, t + 40L)) { if (nowS - t > 6L * 3600L) sp.edit().putString("slot_result", "no records of the window").apply(); return; }
        int n = Spo2Glue.windowSeconds(fr, t);
        String r = n > 0 ? "window shown under the capture (" + n + " s)" : "window skipped under the capture (0 s)";
        sp.edit().putString("slot_result", r).apply();
        String l = Spo2Catch.T_SLOT_TEST + " result window=" + t + " seconds=" + n + " " + r.replace(' ', '_'); logRaw(l); catchLast146 = l;
    }

    /** A3 NIGHT17: once a night, at the first pull with no SLEEP after a night with SLEEP. */
    private void night17_146(Context c, Spo2Catch.Plan p, java.util.List<byte[]> snap, long nowMs) {
        final android.content.SharedPreferences sp = cp146(c);
        final String night = Spo2Glue.nightKey(nowMs, java.util.TimeZone.getDefault());
        if (p != null && p.lastState == 2) { if (!night.equals(sp.getString("sleep_night", ""))) sp.edit().putString("sleep_night", night).apply(); return; }
        if (!night.equals(sp.getString("sleep_night", "")) || night.equals(sp.getString("night17", "")) || Spo2Glue.r18Span(snap) == null || Spo2Glue.hasState(snap, 2)) return;
        mainH.post(() -> { if (windowProbe146(WindowProbe.NIGHT17, "NIGHT", false).isEmpty()) sp.edit().putString("night17", night).apply(); });
    }

    static final String DECODE_PREFS147 = "decode_check";      // 0.147.0 D1: prefs of the decode self-check (key decode.ev63_k)
    /** B7: the decode identities on this pull's frames and the events of its span (DECODE_MISMATCH lines, decode_check.csv). Database thread. */
    private void decodeCheck146(Context c, java.util.List<byte[]> snap, long nowMs) {
        long[] span = Spo2Glue.r18Span(snap);
        if (span == null) return;
        java.util.List<DecodeCheck.Ev> ev = new java.util.ArrayList<DecodeCheck.Ev>();
        // was: for (int id : new int[] { 3, 11, 12, 29, 63, 120, 123 }) for (StrapEvents.Raw r : StrapEvents.raw(c, id, span[0] - (id == 3 ? DecodeCheck.EV3_MAX_AGE_S : 0L), span[1], 5000)) ev.add(new DecodeCheck.Ev(id, r.ts, r.in));      // 0.147.0 DC20 (was)
        for (int id : new int[] { 3, 11, 12, 29, 63, 120, 123, 110, 117, 118, 119, 124 }) for (StrapEvents.Raw r : StrapEvents.raw(c, id, span[0] - (id == 3 ? DecodeCheck.EV3_MAX_AGE_S : id == 117 ? 7L * 86400L : 0L), span[1], 5000)) ev.add(new DecodeCheck.Ev(id, r.ts, r.in));      // 0.147.0 DC20: DC20 (AUDIT-DECODE S2): also 110 / 117 / 118 / 119 / 124 for the 0.147.0 identities (117 from 7 days back: ev110_b3_117 needs the latest one before each 110); R16 / R20 frames are in snap already
        // was: java.util.List<DecodeCheck.Result> rs = DecodeCheck.run(snap, ev);      // 0.147.0 D1 (was)
        android.content.SharedPreferences dp = c.getSharedPreferences(DECODE_PREFS147, Context.MODE_PRIVATE);      // 0.147.0 D1: this copy's own prefs (A / B / C are separate apps)
        final String k63Key = DecodeCheck.k63Key(strapSerial());      // 0.147.0 D1 (S9): one K per strap: the pref key carries a hash of the serial (never the serial), so a strap swap learns afresh
        DecodeCheck.K63 k63 = DecodeCheck.K63.decode(dp.getString(k63Key, "")); String[] learnt = new String[1];      // 0.147.0 D1
        java.util.List<DecodeCheck.Result> rs = DecodeCheck.run(snap, ev, k63, learnt);      // 0.147.0 D1: ev63_u9 with K learnt per strap (pref decode.ev63_k), not strap A's 196 / 100
        try { DataRange.Info dr = DataRange.latest; DecodeCheck.dataRangeOnce(rs, dr == null ? null : dr.raw); } catch (Throwable ignored) { }      // 0.147.0 DC20: dr34_free on the newest data-range answer this process kept (read only); FINAL NIT-6: each answer once
        if (learnt[0] != null) { try { StrapEvents.Raw e112 = StrapEvents.newest(c, 112); if (e112 != null) learnt[0] += DecodeCheck.k112(k63.k, e112.in); } catch (Throwable ignored) { } }      // 0.147.0 DC20 (REVIEW-CODE RISK-7): a learnt / changed K beside event 112's full capacity
        dp.edit().putString(k63Key, k63.encode()).apply(); if (learnt[0] != null) logRaw(learnt[0]);      // 0.147.0 D1
        for (String l : DecodeCheck.lines(rs)) logRaw(l);
        for (DecodeCheck.Result r : rs) if (r.n > 0) appendFile146(DecodeCheck.FILE, DecodeCheck.CSV_HEADER, DecodeCheck.csvRow(nowMs, r));
    }

    // 0.146.1 AFEWATCH begin
    /** 0.146.1 (A970): AfeWatch on this pull's records and the event-123 sub-4 rows of its span (state between pulls in prefs afe_watch); AFE_WATCH lines; a flag sets the Home banner
     *  (AfeHealthPrefs, hidden after Restart strap), a cleared flag sets the state back to OK. Database thread; sends nothing. */
    private void afeWatch1461(Context c, java.util.List<byte[]> snap) {
        try {
            long[] span = Spo2Glue.r18Span(snap);
            if (span == null) return;
            android.content.SharedPreferences sp = c.getSharedPreferences(AfeWatch.PREFS, android.content.Context.MODE_PRIVATE);
            AfeWatch.State st = AfeWatch.State.decode(sp.getString("state", ""));
            String re = AfeWatch.rearm(st, c.getSharedPreferences(AfeHealthPrefs.P, android.content.Context.MODE_PRIVATE).getLong("restart_ms", 0L));      // review B3: Restart strap re-arms
            if (re != null) logRaw(re);
            long judgeFrom = span[1] - 2L * 86400L, pend = AfeWatch.oldestPending(st);      // review N5: 2 days at most; review R2: back to the oldest pending change
            long from = Math.max(judgeFrom, pend > 0L ? Math.min(span[0], pend) : span[0]) - AfeWatch.MATCH_S - 2L;
            java.util.List<Long> s4 = new java.util.ArrayList<Long>();
            for (StrapEvents.Raw r : StrapEvents.raw(c, 123, from, span[1] + AfeWatch.MATCH_S + 2L, 20000)) if (AfeWatch.isSub4(r.in)) s4.add(r.ts);
            final long flagTs147 = st.flagged ? st.flagTs : 0L;      // 0.147.0 AFEWIN (REVIEW-CODE RISK-6): the flag before this pull
            AfeWatch.Out o = AfeWatch.step(st, snap, s4, System.currentTimeMillis(), judgeFrom);
            try { winStep147(sp, st, snap, o); } catch (Throwable t) { logRaw(AfeWatch.TOKEN + " window error " + t); }      // 0.147.0 R4: 2 predicted SpO2 windows missed in a row in SLEEP also flag
            sp.edit().putString("state", st.encode()).apply();
            for (String l : o.lines) logRaw(l);
            if (o.startFlag || o.cleared || (st.flagged && o.refresh))      // review B1: the state after the whole pull; fresh evidence refreshes the banner
                AfeHealthPrefs.saveWatch(c, st.flagged, st.flagged ? AfeWatch.banner(ExportMark.copyLetter(c), st.flagTs) : "");
            if (o.startFlag && st.flagged) afeTag147(c, st);      // 0.147.0 N6: the readings since the onset get the afe_health note (out of Baseline / Trends)
            if (o.cleared && !st.flagged && AfeWatch.shortFlag(flagTs147 > 0L ? flagTs147 : o.sinceTs, o.clearedTs)) afeUntag147(c, flagTs147 > 0L ? flagTs147 : o.sinceTs, o.clearedTs);      // 0.147.0 AFEWIN (RISK-6): a short / false flag gives its readings back
        } catch (Throwable t) { logRaw(AfeWatch.TOKEN + " error " + t); }
    }

    // 0.146.1 AFEWATCH end
    // 0.147.0 R4 begin
    /** 0.147.0 R4: AfeWatch's missed-window path on the newest plan (Spo2Catch slots of the current SLEEP run) and the records it used plus this pull's raw optical frames; state in prefs
     *  afe_watch key 'win'. Database thread; sends nothing. */
    private void winStep147(android.content.SharedPreferences sp, AfeWatch.State st, java.util.List<byte[]> snap, AfeWatch.Out o) {
        AfeWatch.Win w = AfeWatch.Win.decode(sp.getString("win", ""));
        java.util.List<long[]> busy = busySpans147(sp);      // FIX-A AFEWIN (AUDIT-BODY M4): the app's own captures and ECG readings (strap s)
        try { wrist147(st, w, snap, busy, o); } catch (Throwable t) { logRaw(AfeWatch.TOKEN + " wrist error " + t); }      // FIX-A AFEWIN (AUDIT-BODY S2): the wrist path
        Spo2Catch.Plan p = lastPlan146; java.util.List<byte[]> pf = lastPlanFrames147;
        if (p != null && p.ok && pf != null) {
            if (w.lastT == 0L) { long[] sp0 = Spo2Glue.r18Span(snap); if (sp0 != null) w.lastT = sp0[0]; }      // FIX-A (REVIEW-CODE BUG-2): on first use judge only this pull's own windows (their capture frames are in fr)
            java.util.List<byte[]> fr = new java.util.ArrayList<byte[]>(pf);
            if (snap != null) for (byte[] f : snap) if (f != null && f.length == 2140) fr.add(f);
            AfeWatch.windowStep(st, w, p.slots, fr, System.currentTimeMillis(), o, busy);
        }
        sp.edit().putString("win", w.encode()).apply();
    }
    /** FIX-A AFEWIN (AUDIT-BODY S2): this pull's wrist events 9 / 10, the event-123 sub-4 times and the strap's sessions (113-114 ECG, 115-116 data source) around them, plus the app's busy
     *  spans: AfeWatch.wristStep. Database thread; reads strap_events only. */
    private void wrist147(AfeWatch.State st, AfeWatch.Win w, java.util.List<byte[]> snap, java.util.List<long[]> busy, AfeWatch.Out o) {
        long[] span = Spo2Glue.r18Span(snap);
        if (span == null) return;
        Context c = getApplicationContext();
        long from = Math.max(span[0] - 120L, w.lastWrist + 1L), judgeFrom = span[1] - 2L * 86400L;
        java.util.List<Long> wr = new java.util.ArrayList<Long>(), s4 = new java.util.ArrayList<Long>(); java.util.List<long[]> sev = new java.util.ArrayList<long[]>();
        for (int id : new int[] { 9, 10 }) for (StrapEvents.Raw r : StrapEvents.raw(c, id, from, span[1], 2000)) wr.add(r.ts);
        if (wr.isEmpty()) return;
        for (StrapEvents.Raw r : StrapEvents.raw(c, 123, from - AfeWatch.WRIST_MATCH_S - 2L, span[1] + AfeWatch.WRIST_MATCH_S + 2L, 20000)) if (AfeWatch.isSub4(r.in)) s4.add(r.ts);
        for (int id : new int[] { 113, 114, 115, 116 }) for (StrapEvents.Raw r : StrapEvents.raw(c, id, from - 3600L, span[1], 2000)) sev.add(new long[] { r.ts, id });
        java.util.List<long[]> ses = AfeWatch.sessions(sev, span[1] + 600L); if (busy != null) ses.addAll(busy);
        AfeWatch.wristStep(st, w, wr, s4, ses, AfeWatch.recSeconds(snap), span[1], System.currentTimeMillis(), judgeFrom, o);      // FINAL (SMOKE-2): judged only when the strap kept recording about 30 s after it
    }
    // 0.147.0 R4 end
    // 0.147.0 AFEWIN begin
    /** 0.147.0 (AUDIT-BODY M4): the app's own busy spans in strap seconds (prefs afe_watch key 'busy', 'from:to;...', 2 days, at most 64): every timed capture (catch from its T - 20 start,
     *  SLOT_TEST, report capture, A4, guided), the raw capture's sends and each ECG reading. A predicted SpO2 window under one is not a miss (the strap skips it by design), nor is a wrist
     *  event inside one. Prefs only; sends nothing. */
    private void markBusy147(long fromS, long toS) {
        try {
            android.content.SharedPreferences sp = getApplicationContext().getSharedPreferences(AfeWatch.PREFS, Context.MODE_PRIVATE);
            java.util.List<long[]> l = busySpans147(sp); l.add(new long[] { fromS, toS });
            long cut = strapNowFloor(this) - 2L * 86400L; java.util.List<String> keep = new java.util.ArrayList<String>();
            for (long[] s : l) if (s[1] >= cut) keep.add(s[0] + ":" + s[1]);
            sp.edit().putString("busy", android.text.TextUtils.join(";", keep.subList(Math.max(0, keep.size() - 64), keep.size()))).apply();
        } catch (Throwable ignored) { }
    }
    private static java.util.List<long[]> busySpans147(android.content.SharedPreferences sp) {
        java.util.List<long[]> l = new java.util.ArrayList<long[]>();
        try { String s = sp.getString("busy", ""); if (s != null && !s.isEmpty()) for (String x : s.split(";")) { String[] p = x.split(":"); if (p.length == 2) l.add(new long[] { Long.parseLong(p[0]), Long.parseLong(p[1]) }); } }
        catch (Throwable ignored) { }
        return l;
    }
    /** 0.147.0 (REVIEW-CODE RISK-6): a flag that cleared within AfeWatch.SHORT_FLAG_S of its onset (FINAL BUG-1: 2,700 s, at most): the readings afe_watch tagged from flagTs to clearedTs get
     *  'afe_health OK source=afe_watch_cleared' (the newest note wins), so a short or false flag does not keep them out of Baseline / Trends for good. Database thread; reading notes only. */
    private void afeUntag147(Context c, long flagTs, long clearedTs) {
        try {
            java.io.File dir = c.getExternalFilesDir(null); if (dir == null || flagTs <= 0L) return;
            int k = 0; for (long ts : AfeWatch.toUntag(ReadingNotes.all(dir), flagTs, Math.max(clearedTs, System.currentTimeMillis() / 1000L))) { ReadingNotes.put(dir, ts, AfeHealth.NOTE_KEY, AfeWatch.UNTAG_PREFIX + " since=" + flagTs + " cleared=" + clearedTs); k++; }
            if (k > 0) logRaw(AfeWatch.TOKEN + " untagged " + k + " reading(s): the flag since " + flagTs + " cleared at " + clearedTs + " (within " + AfeWatch.SHORT_FLAG_S + " s: short or false)");
        } catch (Throwable t) { logRaw(AfeWatch.TOKEN + " untag error " + t); }
    }
    /** 0.147.0 (AUDIT-STABLE S5): is the sensor-chip watch flagged (no SpO2 catch or report capture until Restart strap re-arms it)? */
    private static boolean afeFlagged147(Context c) {
        try { return AfeWatch.blocksCatch(AfeWatch.State.decode(c.getSharedPreferences(AfeWatch.PREFS, Context.MODE_PRIVATE).getString("state", ""))); } catch (Throwable t) { return false; }
    }
    // 0.147.0 AFEWIN end
    // 0.147.0 N6 begin
    /** 0.147.0 N6: when AfeWatch raises a flag, the readings from its onset (st.flagTs) to now without an AFE_NOT_APPLYING note get the afe_health note 'AFE_NOT_APPLYING source=afe_watch',
     *  so Baseline / Trends leave them out (the sub-4 path flags up to hours after the onset). Database thread; reading notes only, sends nothing. */
    private void afeTag147(Context c, AfeWatch.State st) {
        try {
            java.io.File dir = c.getExternalFilesDir(null); String n = AfeWatch.readingNote(st, 0L, st.flagTs);
            if (dir == null || n == null) return;
            int k = 0; for (long ts : AfeWatch.toTag(ReadingNotes.all(dir), st.flagTs, System.currentTimeMillis() / 1000L)) { ReadingNotes.put(dir, ts, AfeHealth.NOTE_KEY, n); k++; }
            if (k > 0) logRaw(AfeWatch.TOKEN + " tagged " + k + " reading(s) since " + st.flagTs + " with afe_health AFE_NOT_APPLYING (left out of Baseline / Trends)");
        } catch (Throwable t) { logRaw(AfeWatch.TOKEN + " tag error " + t); }
    }
    // 0.147.0 N6 end
    /** 0.146.0 (A7, wave 3): the phone's SpO2 from this pull's R20 red / infrared seconds (Spo2Calc, 'formula not yet checked'), appended to spo2_calc.csv (TestFiles exports it as
     *  mg_spo2_calc.csv; HealthActivity's Rest SpO2 card reads it beside the strap's byte 82) with one SPO2_CALC key line. Nothing without such seconds. Database thread; append only. */
    private void spo2Calc146(java.util.List<byte[]> snap) {
        try {
            Spo2Calc.Result res = Spo2Calc.compute(snap);
            if (res.secs.isEmpty()) return;
            java.util.List<String> rows = Spo2Calc.csvRows(res);
            if (!rows.isEmpty()) appendFile146(SPO2CALC_FILE146, Spo2Calc.CSV_HEADER, android.text.TextUtils.join("\n", rows));
            logRaw(Spo2Calc.keyLine(res, Spo2Calc.agree(res, snap), Spo2Calc.strapNow(snap)));
        } catch (Throwable t) { logRaw("SPO2_CALC error " + t); }
    }
    static final String SPO2CALC_FILE146 = "spo2_calc.csv";

    // ---------------------------------------------------------------- A3 / B6 / B8: window probes
    private String windowProbe146(String plan, String trigger, boolean duringCap) {
        if (BuildConfig.COPY_H) return "copy H uses no strap";
        if (WindowProbe.off1461(plan)) return WindowProbe.OFF1461;      // 0.146.1 NO62: the WIN / NIGHT17 / STATE plans read opcode 62 (A970): not started, no line
        String b = !linked146() ? "not connected" : busyWhy146(duringCap, false);
        String r = b.isEmpty() ? WindowProbe.start(windowIo146(duringCap), plan, trigger) : b;
        if (!r.isEmpty()) logRaw(WindowProbe.TOKEN + " plan=" + plan + " trigger=" + WindowProbe.clean(trigger) + " not_started=" + WindowProbe.clean(r));
        return r;
    }

    /** The window probe's window on the app (as requestOpcodeProbe's): read-only GETs through sendPuffinPayload, refused when the link is down or a reading started. */
    private WindowProbe.Io windowIo146(final boolean duringCap) {
        final MainActivity m = this;
        return new WindowProbe.Io() {
            @Override public void send(int cmd, byte[] body, String name) {
                if (!WindowProbe.permitted(cmd, body)) throw new IllegalStateException("not a window-probe GET");
                if (!m.linked146()) throw new IllegalStateException("not connected");
                if (m.ecgSessionRunning) throw new IllegalStateException("a reading started");
                m.sendPuffinPayload(cmd, body, name);
            }
            @Override public void later(Runnable r, long ms) { m.mainH.postDelayed(r, ms); }
            @Override public void cancel(Runnable r) { m.mainH.removeCallbacks(r); }
            @Override public long now() { return System.currentTimeMillis(); }
            @Override public long strapS() { double s = strapNowS(m); return Double.isNaN(s) ? -1L : (long) Math.floor(s); }
            @Override public boolean busy() { return !m.linked146() || !m.busyWhy146(duringCap, true).isEmpty(); }
            @Override public void append(String file, String header, String line) { m.appendFile146(file, header, line); }
            @Override public void log(String line) { m.logRaw(line); }
        };
    }

    /** B6 / any plan from a research row: "" when it started (copy H, no link, busy, unknown: the reason). */
    static String requestWindowProbe(final String plan) {
        if (BuildConfig.COPY_H) return "copy H uses no strap";
        final MainActivity m = link146();
        if (m == null || !m.linked146()) return "the strap is not connected";
        String b = m.busyWhy146(false, false);
        if (!b.isEmpty()) return b;
        m.mainH.post(() -> m.windowProbe146(plan, "USER", false));
        return "";
    }

    // ---------------------------------------------------------------- A2: the logger's pulls
    /** A2: the next logger pull: a guided test's interval (n > 0; -1 = none), else SleepPull (15 min while the newest pulled R18 state is 1 / 2 / 3, else DayLog.intervalMin). */
    private long pullDueMs146() {
        int g = gtPullEvery146;
        if (g != 0 && Spo2Glue.pullEvery(g, gtPullUntil146, System.currentTimeMillis(), gtRunActive146()) == 0) { clearPullEvery146(this, "expired or no guided run active"); g = 0; }      // FIX146 (BLE R3 / TREE R1): pulls never stop indefinitely
        if (g < 0) return Long.MAX_VALUE / 4L;
        if (g > 0) return g * 60000L;
        return SleepPull.dueMs(DayLog.intervalMin(this), lastState146, false);
    }

    /** A2: no logger pull within 120 s of a planned window's probes and catch, while catches can run. */
    private boolean pullAvoid146() {
        Spo2Catch.Plan p = lastPlan146;
        if (p == null || !p.ok || gtPullEvery146 != 0) return false;
        android.content.SharedPreferences sp = cp146(this);
        if (!sp.getBoolean("enabled", true) || sp.getLong("a4_pass_ms", 0L) <= 0L) return false;
        boolean near = SleepPull.nearCatch(p, strapNowFloor(this));
        long now = System.currentTimeMillis();
        if (near && now - pullAvoidLogMs146 > 600000L) { pullAvoidLogMs146 = now; logRaw("DAYLOG_PULL_WAITS a planned SpO2 window (no pull within 120 s of its probes and catch)"); }
        return near;
    }

    /** B1 and B2 at each day-log tick: the console is kept while the day logger is on; the day's unknown-frame count in prefs (frame_monitor, unknown_frames_<yyyyMMdd>). */
    private void tick146() {
        try {
            FrameMonitor.keepConsole = DayLog.enabled(this);
            int u = FrameMonitor.unknownToday();
            String ud = FrameMonitor.unknownDay();      // wave 3: the names SummaryExport reads (UNKNOWN_PREFS "frame_monitor", UNKNOWN_KEY "unknown_frames_"); no row before the first unknown frame
            if (u != unk146 && !ud.isEmpty()) { unk146 = u; getSharedPreferences(SummaryExport.UNKNOWN_PREFS, MODE_PRIVATE).edit().putInt(SummaryExport.UNKNOWN_KEY + ud, u).apply(); }
        } catch (Throwable ignored) { }
    }

    /** onCreate: the B2 key-line sink, the battery runner's host (copy A), the guided test's pull interval and the last pulled state. */
    private void glueInit146() {
        if (BuildConfig.COPY_H) return;
        try {
            FrameMonitor.keyLog = new FrameMonitor.KeyLog() { @Override public void line(String s) { appLog(s); } };
            Context app = getApplicationContext();
            if (BatteryRunner.allowed() && BatteryRunner.host == null) BatteryRunner.setHost(new BatHost146(app));
            gtPullEvery146 = app.getSharedPreferences("guided_test", MODE_PRIVATE).getInt("pull_every", 0);
            gtPullUntil146 = app.getSharedPreferences("guided_test", MODE_PRIVATE).getLong("pull_every_until", 0L);
            GuidedTest.Run gr = GuidedTest.current(guidedHooks(app));
            if (gtPullEvery146 != 0 && Spo2Glue.pullEvery(gtPullEvery146, gtPullUntil146, System.currentTimeMillis(), GuidedTest.active(gr)) == 0) clearPullEvery146(app, "process start with no active guided run (or past its expiry)");      // FIX146 (BLE R3 / TREE R1)
            if (GuidedTest.active(gr)) mainH.postDelayed(() -> { try { GuidedTest.tick(guidedHooks(app)); } catch (Throwable t) { appLog("GTEST_ERROR restart tick " + t); } }, 5000L);      // FIX146: the run's alarm set again after a restart
            if (lastState146 < 0) lastState146 = cp146(app).getInt("last_state", -1);
        } catch (Throwable ignored) { }
    }

    // ---------------------------------------------------------------- the reading-waits-for-catch guard
    private volatile long readingWaitUntilMs; private long readingWaitBeganMs; private boolean readingWaitBypass;
    private final Runnable readingWaitTick = new Runnable() { @Override public void run() { readingWaitStep146(); } };

    /** onEcgStartStopTapped: true = this start does not run now: it waits (shown, cancellable) for a timed capture that ends within 122 s, or this tap cancelled such a wait. A long
     *  capture or a lead run's shared start: the reading starts and the capture's hold keeps the reading's 81 / 82 / 106 out (as in 0.145.0). */
    private boolean readingWaits146() {
        if (BuildConfig.COPY_H) return false;
        if (readingWaitBypass) { readingWaitBypass = false; return false; }
        long now = System.currentTimeMillis();
        if (readingWaitUntilMs > 0L) { readingWaitCancel146("tap on START"); return true; }
        long left = capLeftMs(now);
        boolean lead = LeadRun.active() || LeadRun.armPending(now) || LeadRun.firedWithin(now, 5000L);      // FIX146 (BLE B1): the TRI-GO / lead-run press comes right after LeadRun.fired, before begin()
        int act = Spo2Glue.readingAction(left, lead);
        if (act == Spo2Glue.START_NOW) return false;
        if (act == Spo2Glue.START_HELD) {
            logRaw("READING_DURING_CAPTURE " + capLabel + " left_s=" + left / 1000L + (lead ? " (shared start)" : "") + ": the reading starts; the capture's hold keeps the reading's 81 / 82 / 106 out");
            long rdMs = (lead ? Math.max(30, LeadRun.armedStopS()) : 330) * 1000L, cut = Spo2Glue.r20CutAtS(now, capStartMs + capMs146 + 400L, rdMs);      // FIX146 (BLE R9)
            if (cut > 0L) logRaw(Spo2Glue.r20CutLine(capLabel, cut, rdMs / 1000L, strapNowS(this)));
            return false;
        }
        readingWaitUntilMs = now + left; readingWaitBeganMs = now;
        logRaw("READING_WAITS " + capLabel + " left_s=" + left / 1000L);
        try { Toast.makeText(this, Spo2Glue.waitText(capLabel, left), Toast.LENGTH_LONG).show(); } catch (Throwable ignored) { }
        readingWaitStep146();
        return true;
    }

    private void readingWaitStep146() {
        mainH.removeCallbacks(readingWaitTick);
        if (readingWaitUntilMs <= 0L) return;
        long now = System.currentTimeMillis(), left = capLeftMs(now);
        if (left > 0L && now - readingWaitBeganMs < Spo2Glue.WAIT_MAX_MS + 10000L) {
            String t = Spo2Glue.waitText(capLabel, left);
            EcgPage.showWait(t);
            try { if (ecgStatusText != null) ecgStatusText.setText(t); } catch (Throwable ignored) { }
            mainH.postDelayed(readingWaitTick, 1000L);
            return;
        }
        readingWaitUntilMs = 0L; EcgPage.showWait(null);
        logRaw("READING_WAIT_END " + (left > 0L ? "waited " + (now - readingWaitBeganMs) / 1000L + " s: the reading starts" : "the capture ended: the reading starts"));
        readingWaitBypass = true;
        onEcgStartStopTapped();
        readingWaitBypass = false;
    }

    private void readingWaitCancel146(String why) {
        readingWaitUntilMs = 0L; mainH.removeCallbacks(readingWaitTick); EcgPage.showWait(null);
        logRaw("READING_WAIT_CANCELLED why=" + why.replace(' ', '_'));
        if (why.startsWith("tap on START")) { try { Toast.makeText(this, "Reading start cancelled", Toast.LENGTH_SHORT).show(); } catch (Throwable ignored) { } }
    }

    // 0.155.0 LABUNDO begin
    /** A tapped reading start still waits for a catch (EcgPage: a Lab start is undone only when nothing waits). */
    static boolean readingWaiting155() { MainActivity m = link146(); return m != null && m.readingWaitUntilMs > 0L; }
    // 0.155.0 LABUNDO end
    /** EcgPage's cue pill: cancels a waiting reading start; true when there was one. Main thread. */
    static boolean readingWaitCancel() {
        MainActivity m = link146();
        if (m == null || m.readingWaitUntilMs <= 0L) return false;
        m.readingWaitCancel146("tap on the message");
        return true;
    }

    // ---------------------------------------------------------------- statics for HealthActivity (wave 3)
    /** A1: catches on / off and the start rule: mode 0 = T + 4; 1 = alternate T + 4 / T - 20; + 4 = no two-hour report captures (B4). Off cancels the pending jobs and their alarm. */
    static void spo2CatchSetEnabled(Context c, boolean on, int mode) {
        if (BuildConfig.COPY_H || c == null) return;
        android.content.SharedPreferences sp = cp146(c);
        sp.edit().putBoolean("enabled", on).putInt("mode", Math.max(0, mode)).apply();
        appLog(Spo2Catch.T_PLAN + " switch=" + (on ? "on" : "off") + " mode=" + mode);
        if (!on) { sp.edit().putString("job_win", "").putString("job_ev120", "").apply(); LoggerAlarm.cancelCatch(c); return; }
        final MainActivity m = link146();
        if (m != null) DayLog.bg(() -> m.replanFromStore146());
    }

    /** The research row's status: switch and mode, A4, tonight's count, the next jobs, the slot test, the last CATCH_ line. */
    static String spo2CatchStatus(Context c) {
        if (BuildConfig.COPY_H) return "Copy H uses no strap: no SpO2 window catches.";
        if (c == null) return "";
        android.content.SharedPreferences sp = cp146(c);
        java.util.TimeZone tz = java.util.TimeZone.getDefault();
        int n = Spo2Glue.nightKey(System.currentTimeMillis(), tz).equals(sp.getString("night", "")) ? sp.getInt("n_tonight", 0) : 0;
        Spo2Glue.Job w = Spo2Glue.Job.decode(sp.getString("job_win", "")), e = Spo2Glue.Job.decode(sp.getString("job_ev120", ""));
        String s = Spo2Glue.status(sp.getBoolean("enabled", true), sp.getInt("mode", 0), sp.getLong("a4_pass_ms", 0L), sp.getInt("a4_frames", -1), sp.getLong("a4_send_ms", 0L), sp.getInt("a4_req_ms", 0), n, w, e,
                sp.getBoolean("slot_armed", false), sp.getString("slot_result", ""), catchLast146, tz);
        if (w == null && !sp.getString("why_win", "").isEmpty()) s += "\nNo window job: " + sp.getString("why_win", "");
        long span = sp.getLong("a4_span_s", -1L), rep = sp.getLong("a4_reply_ms", 0L);
        if (sp.getInt("a4_req_ms", 0) > Spo2Catch.A4_MS && span > 0L) s += "\nA4 long test: raw optical frames until " + span + " s after the send";
        if (rep != 0L) s += "\nA4 strap reply: " + (rep > 0L ? "timer taken, " + rep + " ms" : "refused, " + (-rep) + " ms left");
        if (!LoggerAlarm.exactAllowed(c)) s += "\nExact alarms are not allowed for this app: window jobs may come late (a late catch is skipped).";
        return s;
    }

    /** A4: one timed raw optical capture with no reading: 60,000 ms (first tap), 1,800,000 ms (second tap: does the strap cap a timer at 600 s?); a pull 20 s after its end scores it. */
    static void spo2CatchAwakeTest(Context c, int ms) {
        if (BuildConfig.COPY_H || c == null) return;
        final int len = Math.max(1000, Math.min(1800000, ms));
        final MainActivity m = link146();
        if (m == null) { catchLast146 = Spo2Catch.T_A4 + " not sent: no screen holds the strap link"; return; }
        m.mainH.post(() -> m.a4Start146(len));
    }

    private void a4Start146(int ms) {
        long now = System.currentTimeMillis();
        String r = capStart(CAP_A4, false, ms, Spo2Glue.A4_LABEL, ms + Spo2Glue.CLOSE_AFTER_MS);
        String l;
        if (r.isEmpty()) {
            double sn = strapNowS(this);
            cp146(this).edit().putLong("a4_send_s", Double.isNaN(sn) ? now / 1000L : (long) Math.floor(sn)).putLong("a4_send_ms", now).putInt("a4_req_ms", ms).putInt("a4_frames", -1)
                    .putLong("a4_span_s", -1L).putLong("a4_reply_ms", 0L).putBoolean("a4_scored", false).putString("a4_idx", "").putBoolean("a4_covered", false).apply();
            l = Spo2Catch.T_A4 + " sent ms=" + ms + " strap_s=" + (Double.isNaN(sn) ? "unknown" : String.valueOf((long) Math.floor(sn))) + " (no reading; the pull after it scores it)";
            mainH.postDelayed(() -> { if (!pullAckActive && !ecgSessionRunning && !pendingEcgStoredAnalysis) { logRaw(Spo2Catch.T_A4 + " pull for the score"); dayLogPullNow(); } }, ms + 20000L);
        } else l = Spo2Catch.T_A4 + " not sent: " + r;
        logRaw(l); catchLast146 = l;
    }

    /** A4 passed (catches may run). */
    static boolean spo2CatchA4Passed(Context c) { return c != null && !BuildConfig.COPY_H && cp146(c).getLong("a4_pass_ms", 0L) > 0L; }

    /** A5: arms the slot-rule test once: the next window k >= 1 gets a 30-min capture started 300 s before it (SLOT_TEST), instead of its catch; the pull after it scores it. */
    static void slotTestArm(Context c) {
        if (BuildConfig.COPY_H || c == null) return;
        cp146(c).edit().putBoolean("slot_armed", true).putLong("slot_t", 0L).putString("slot_result", "").apply();
        appLog(Spo2Catch.T_SLOT_TEST + " armed (the next window k >= 1 of a night; needs the A4 pass)");
        final MainActivity m = link146();
        if (m != null) DayLog.bg(() -> m.replanFromStore146());
    }

    // ---------------------------------------------------------------- GuidedTest.Hooks (P4)
    private static volatile GuidedTest.Hooks gtHooks146;

    /** The guided tests' app side, one per process. Strap actions go to the screen that holds the strap link and refuse when none does (copy H: always). */
    static GuidedTest.Hooks guidedHooks(Context c) {
        GuidedTest.Hooks h = gtHooks146;
        if (h == null) synchronized (MainActivity.class) {
            if (gtHooks146 == null) {
                GuidedTest.setWorker(java.util.concurrent.Executors.newSingleThreadExecutor(r -> { Thread t = new Thread(r, "gtest-score"); t.setDaemon(true); return t; }));      // FIX146 (B1 / R6): the scorer's history and database reads off the main thread
                gtHooks146 = new GtHooks146(c.getApplicationContext());
            }
            h = gtHooks146;
        }
        return h;
    }

    /** The GTEST_TICK alarm (LoggerAlarmReceiver, main thread): GuidedTest.tick. */
    static void gtestAlarm(final Context app) {
        if (BuildConfig.COPY_H) return;
        wakeFor146(app, 60000L, true);
        ui146().post(() -> { try { GuidedTest.tick(guidedHooks(app)); } catch (Throwable t) { appLog("GTEST_ERROR tick " + t); } });
    }

    static final class GtHooks146 implements GuidedTest.Hooks {
        final Context app;
        GtHooks146(Context a) { app = a; }
        @Override public long nowMs() { return System.currentTimeMillis(); }
        @Override public double nowStrapS() { return MainActivity.strapNowS(app); }
        @Override public int capture(int kind, long ms, String label) {
            if (BuildConfig.COPY_H) return 1;
            MainActivity m = link146();
            if (m == null) return 1;
            String r = m.capStart(CAP_GTEST, kind == GuidedTest.MOTION, (int) Math.max(1000L, Math.min(Integer.MAX_VALUE, ms)), label, ms + Spo2Glue.CLOSE_AFTER_MS);
            if (r.isEmpty()) return 0;
            m.logRaw("GTEST_CAPTURE refused " + label + " why=" + r.replace(' ', '_'));
            return r.equals("not connected") ? 1 : 2;
        }
        @Override public int stopCapture(String label) {
            MainActivity m = link146();
            if (BuildConfig.COPY_H || m == null) return 1;
            long now = System.currentTimeMillis();
            if (!m.capRunning(now) || (label != null && !m.capLabel.contains(label) && !label.contains(m.capLabel))) return 3;
            m.capClose("user");
            return 0;
        }
        @Override public int probe(String kind) {
            if (BuildConfig.COPY_H) return 1;
            MainActivity m = link146();
            if (m == null || !m.linked146()) return 1;
            if (WindowProbe.off1461(kind)) return 3;      // 0.146.1 NO62: an off plan is refused (review N1), not 'busy'
            if (GuidedTest.P_WIN.equals(kind) || GuidedTest.P_STATE.equals(kind) || GuidedTest.P_PACK.equals(kind)) return m.windowProbe146(kind, "GTEST", false).isEmpty() ? 0 : 2;
            if (!m.busyWhy146(false, false).isEmpty()) return 2;
            if (GuidedTest.P_BATT.equals(kind)) { m.sendPuffinPayload(26, new byte[0], "GET_BATTERY_LEVEL [GTEST]"); return 0; }
            if (GuidedTest.P_R84.equals(kind)) { m.sendPuffinPayload(84, new byte[] { 1 }, "GET_BODY_LOCATION_AND_STATUS [GTEST]"); return 0; }
            return 3;
        }
        @Override public int pullNow(final String why) {
            if (BuildConfig.COPY_H) return 1;
            final MainActivity m = link146();
            if (m == null || !m.linked146()) return 1;
            if (m.pullAckActive || m.ecgSessionRunning || m.pendingEcgStoredAnalysis) return 2;
            m.mainH.post(() -> { m.logRaw("GTEST_PULL why=" + (why == null ? "" : why.replace(' ', '_'))); m.dayLogPullNow(); });
            return 0;
        }
        @Override public void setPullEveryMin(int n) {
            long until = n == 0 ? 0L : GuidedTest.pullEveryUntilMs(GuidedTest.current(this));      // FIX146 (BLE R3 / TREE R1): the override expires at the test's planned end + 30 min
            gtPullEvery146 = n; gtPullUntil146 = until;
            try { app.getSharedPreferences("guided_test", Context.MODE_PRIVATE).edit().putInt("pull_every", n).putLong("pull_every_until", until).apply(); } catch (Throwable ignored) { }
        }
        @Override public void scheduleAt(double strapS, String why) {
            if (BuildConfig.COPY_H) return;
            long at = Math.max(System.currentTimeMillis() + 1000L, Math.round((strapS - strapMinusPhone(app)) * 1000.0));
            if (!LoggerAlarm.scheduleGtest(app, at)) appLog("GTEST_ALARM not set (" + (why == null ? "" : why.replace(' ', '_')) + ")");
        }
        @Override public void mark(final String text) {
            final MainActivity m = link146();
            if (m != null) m.mainH.post(() -> m.addEcgMark(text)); else appLog("ECG_MARK label=" + (text == null ? "" : text.replace(' ', '_')) + " (no link screen)");
        }
        @Override public void cue(String text, boolean vibrate, boolean beep) { cueNotify146(app, text, vibrate || beep); }
        @Override public void log(String keyLine) { appLog(keyLine); }
        @Override public int stateNow() { return lastState146; }
        @Override public java.util.List<byte[]> lastPullFrames() { java.util.List<byte[]> l = lastPull146; return l == null ? new java.util.ArrayList<byte[]>() : l; }
        @Override public java.util.List<byte[]> framesBetween(double fromS, double toS) {
            java.util.List<byte[]> out = new java.util.ArrayList<byte[]>();
            try {
                ReadingFrames.Sets s = ReadingFrames.collect(app.getExternalFilesDir(null), fromS, toS);
                for (java.util.List<byte[]> l : java.util.Arrays.asList(s.r18, s.r20, s.r21)) for (byte[] f : l) { long t = Spo2Glue.u32(f, 15); if (t >= fromS && t <= toS) out.add(f); }
            } catch (Throwable ignored) { }
            return out;
        }
        @Override public java.util.List<TestScore.Ev> eventsBetween(double fromS, double toS) {
            java.util.List<TestScore.Ev> out = new java.util.ArrayList<TestScore.Ev>();
            for (int id : new int[] { 3, 7, 8, 9, 10, 14, 108, 117, 118, 119, 120 }) for (StrapEvents.Raw r : StrapEvents.raw(app, id, (long) Math.floor(fromS), (long) Math.ceil(toS), 2000)) out.add(new TestScore.Ev(id, r.ts, r.in));
            return out;
        }
        @Override public double[] spo2Plan() {
            Spo2Catch.Plan p = lastPlan146;
            if (p == null || !p.ok) return new double[0];
            double[] d = new double[p.slots.length];
            for (int i = 0; i < d.length; i++) d[i] = p.slots[i];
            return d;
        }
        @Override public java.io.File dir() { return app.getExternalFilesDir(null); }
        @Override public void save(String key, String value) { app.getSharedPreferences("guided_test", Context.MODE_PRIVATE).edit().putString(key, value).apply(); }
        @Override public String load(String key) { return app.getSharedPreferences("guided_test", Context.MODE_PRIVATE).getString(key, null); }
    }

    /** A guided test's cue when its sheet is not in front: a notification (alert = sound and vibration; night steps quiet). */
    private static void cueNotify146(Context c, String text, boolean alert) {
        try {
            android.app.NotificationManager nm = (android.app.NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null || text == null || text.isEmpty()) return;
            String ch = alert ? "guided_test_alert" : "guided_test_quiet";
            if (nm.getNotificationChannel(ch) == null) {
                android.app.NotificationChannel nc = new android.app.NotificationChannel(ch, alert ? "Guided test cues" : "Guided test cues (quiet)", alert ? android.app.NotificationManager.IMPORTANCE_HIGH : android.app.NotificationManager.IMPORTANCE_LOW);
                if (!alert) { nc.setSound(null, null); nc.enableVibration(false); }
                nm.createNotificationChannel(nc);
            }
            Intent open = new Intent(c, HealthActivity.class).setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            android.app.PendingIntent pi = android.app.PendingIntent.getActivity(c, 7104, open, android.app.PendingIntent.FLAG_IMMUTABLE | android.app.PendingIntent.FLAG_UPDATE_CURRENT);
            int nl = text.indexOf('\n');
            android.app.Notification n = new android.app.Notification.Builder(c, ch).setSmallIcon(android.R.drawable.ic_menu_info_details).setContentTitle("Guided test")
                    .setContentText(nl > 0 ? text.substring(0, nl) : text).setStyle(new android.app.Notification.BigTextStyle().bigText(text)).setContentIntent(pi).setAutoCancel(true).build();
            nm.notify(7104, n);
        } catch (Throwable ignored) { }
    }

    // ---------------------------------------------------------------- BatteryRunner.Host (P3, copy A)
    static final class BatHost146 implements BatteryRunner.Host {
        final Context app;
        BatHost146(Context a) { app = a; }
        @Override public boolean startSimReading(EcgBattery.Step step, EcgDesigns.Design d, long planMs, boolean thisPhonePlays) {
            if (BuildConfig.COPY_H || !BatteryRunner.allowed()) return false;
            EcgPage p = EcgPage.current;
            if (p == null) return false;
            if (step != null && step.straps > 1) appLog("BATTERY_HOST straps=" + step.straps + ": this strap only (no shared start from the battery)");
            return p.batteryStart(step, d, planMs, thisPhonePlays);
        }
        @Override public boolean readingRunning() { EcgPage p = EcgPage.current; return (p != null && p.isRunning()) || MainActivity.readingRunning(); }
        @Override public void armInReadingProbe() { app.getSharedPreferences("labrador_ecg_control", Context.MODE_PRIVATE).edit().putBoolean(IN_READING_KEY, true).apply(); }
        @Override public void resetConsoleCaps() { FrameMonitor.resetConsoleCaps(); }
        @Override public double strapNowS() { return MainActivity.strapNowS(app); }
        @Override public java.util.List<StrapEvents.Raw> events(int id, long fromSec, long toSec) { return StrapEvents.raw(app, id, fromSec, toSec, 20); }
        @Override public void requestPull() { final MainActivity m = link146(); if (m != null) m.mainH.post(() -> m.dayLogPullNow()); }
        @Override public boolean strapBusy() { MainActivity m = link146(); return m != null && !m.busyWhy146(false, false).replace("a reading runs", "").isEmpty(); }
        @Override public int batteryPct() { MainActivity m = link146(); return m == null ? -1 : m.lastBatteryPct; }
        @Override public java.io.File dir() { return app.getExternalFilesDir(null); }
        @Override public void later(Runnable r, long ms) { ui146().postDelayed(r, ms); }
        @Override public void cue(String text) { EcgPage p = EcgPage.current; if (p != null) p.simCue(text); }
        @Override public void logLine(String line) { appLog(line); }
        @Override public boolean audioOut() { return SimLabSheet.wiredOut(app); }      // FIX146 (review R2)
    }
    // 0.146.0 GLUE end
    /** 0.46.0 TEST: undo the live IMU request after an ECG stop (106 [00 00], then STOP_RAW_DATA 82, which the official WHOOP Labs code sends, decode log 1121), and stop the raw capture. No-op unless the test switch is on. */
    private void imuTestStop() {
        try {
            if (!QuietPhone.imuWanted(getSharedPreferences("labrador_ecg_control", MODE_PRIVATE))) return;
            // was: mainH.postDelayed(() -> sendPuffinPayload(106, new byte[] { 1, 0 }, "TOGGLE_IMU_MODE_OFF [TEST IMU]"), 1800);      // 0.46.1: [revision 01][argument 0]; 0.46.0 sent [00 00] and the strap answered "Invalid rev (0)", so the stream ran on for minutes      // 0.151.1 STARTRACE (was)
            mainH.postDelayed(ecgSteps.stopStep("IMU_OFF 106", () -> sendPuffinPayload(106, new byte[] { 1, 0 }, "TOGGLE_IMU_MODE_OFF [TEST IMU]")), 1800);      // 0.151.1 STARTRACE (0.46.1: [revision 01][argument 0]; 0.46.0 sent [00 00] and the strap answered "Invalid rev (0)", so the stream ran on for minutes)
            // was: mainH.postDelayed(() -> sendPuffinPayload(82, new byte[] { 1 }, "STOP_RAW_DATA [TEST IMU]"), 2200);      // 0.151.1 STARTRACE (was)
            mainH.postDelayed(ecgSteps.stopStep("IMU_OFF 82", () -> sendPuffinPayload(82, new byte[] { 1 }, "STOP_RAW_DATA [TEST IMU]")), 2200);      // 0.151.1 STARTRACE
            // was: mainH.postDelayed(() -> FrameMonitor.imuCapture = false, 6000);      // 0.151.1 STARTRACE (was)
            mainH.postDelayed(ecgSteps.stopStep("IMU_CAPTURE_END", () -> FrameMonitor.imuCapture = false), 6000);      // 0.151.1 STARTRACE
        } catch (Throwable ignored) { }
    }

    private void stopEcgBecauseScreenClosed() {
        if (!ecgSessionRunning) return;
        ecgSessionRunning = false; ecgStopSent = true;      // 0.108.1
        ecgSteps.stop("screen closed");      // 0.151.1 STARTRACE
        try { QuietPhone.end(this); } catch (Throwable ignored) { }
        try { if (ecgElapsedTicker != null) ecgUiHandler.removeCallbacks(ecgElapsedTicker); } catch (Throwable ignored) { }
        logRaw("ECG_STOP_SCREEN_CLOSED elapsedS=" + (System.currentTimeMillis() - ecgSessionStartMs) / 1000 + " (no screen; auto-restart would have kept it running)");
        send(0x7C, 1, "ECG_STOP (screen closed)"); imuTestStop();
        // was: mainH.postDelayed(() -> send(0x8B, 0, "TOGGLE_LABRADOR_FILTERED_OFF (screen closed)"), 400);      // 0.151.1 STARTRACE (was)
        mainH.postDelayed(ecgSteps.stopStep("FILTERED_OFF 0x8B", () -> send(0x8B, 0, "TOGGLE_LABRADOR_FILTERED_OFF (screen closed)")), 400);      // 0.151.1 STARTRACE
        // was: mainH.postDelayed(() -> send(0x7D, 0, "TOGGLE_LABRADOR_RAW_SAVE_OFF (screen closed)"), 800);      // 0.151.1 STARTRACE (was)
        mainH.postDelayed(ecgSteps.stopStep("RAW_SAVE_OFF 0x7D", () -> send(0x7D, 0, "TOGGLE_LABRADOR_RAW_SAVE_OFF (screen closed)")), 800);      // 0.151.1 STARTRACE
        // was: mainH.postDelayed(() -> send(0x7E, 0, "TOGGLE_RAW_ECG_LIVE_OFF (screen closed)"), 1200);      // 0.151.1 STARTRACE (was)
        mainH.postDelayed(ecgSteps.stopStep("LIVE_RAW_OFF 0x7E", () -> send(0x7E, 0, "TOGGLE_RAW_ECG_LIVE_OFF (screen closed)")), 1200);      // 0.151.1 STARTRACE
        // was: mainH.postDelayed(() -> send(0x7F, 0, "TOGGLE_FILTERED_ECG_SAVE_OFF (screen closed)"), 1600);      // 0.151.1 STARTRACE (was)
        mainH.postDelayed(ecgSteps.stopStep("FILTERED_SAVE_OFF 0x7F", () -> send(0x7F, 0, "TOGGLE_FILTERED_ECG_SAVE_OFF (screen closed)")), 1600);      // 0.151.1 STARTRACE
    }

    private void stopEcgScreenSession() {

        ecgSessionRunning = false; ecgStopSent = true;      // 0.108.1
        ecgSteps.stop("STOP");      // 0.151.1 STARTRACE
        try { String qe = QuietPhone.end(this); if (!qe.isEmpty()) logRaw("QUIET_PHONE end " + qe); } catch (Throwable ignored) { }
        logCensus("stop");
        logRaw("ECG_SESSION_BATTERY phase=stop pct=" + lastBatteryPct
                + " ageS=" + (lastBatteryAtMs == 0 ? -1 : (System.currentTimeMillis() - lastBatteryAtMs) / 1000)
                + " elapsedS=" + (System.currentTimeMillis() - ecgSessionStartMs) / 1000);
        if (ecgElapsedTicker != null) {
            ecgUiHandler.removeCallbacks(ecgElapsedTicker);
        }

        // clean three-step stop, matching the confirmed sequence:
        // generation stop, then both toggles off
        send(0x7C, 1, "MAIN_CONTROL_ECG_DATA_GENERATION_STOP (ECG screen)"); imuTestStop();
        // was: mainH.postDelayed(() ->      // 0.151.1 STARTRACE (was)
        mainH.postDelayed(ecgSteps.stopStep("FILTERED_OFF 0x8B", () ->      // 0.151.1 STARTRACE
                // was: send(0x8B, 0, "TOGGLE_LABRADOR_FILTERED_OFF (ECG screen)"),      // 0.151.1 STARTRACE (was)
                send(0x8B, 0, "TOGGLE_LABRADOR_FILTERED_OFF (ECG screen)")),      // 0.151.1 STARTRACE
                400);
        // was: mainH.postDelayed(() ->      // 0.151.1 STARTRACE (was)
        mainH.postDelayed(ecgSteps.stopStep("RAW_SAVE_OFF 0x7D", () ->      // 0.151.1 STARTRACE
                // was: send(0x7D, 0, "TOGGLE_LABRADOR_RAW_SAVE_OFF (ECG screen)"),      // 0.151.1 STARTRACE (was)
                send(0x7D, 0, "TOGGLE_LABRADOR_RAW_SAVE_OFF (ECG screen)")),      // 0.151.1 STARTRACE
                800);
        {                                                                                  // 0.16.0: leave the test gates off, as the documentation asks
            final SharedPreferences tg = getSharedPreferences("labrador_ecg_control", MODE_PRIVATE);
            // was: if (tg.getInt("ecg_liveraw_mode", 1) != 0) mainH.postDelayed(() -> send(0x7E, 0, "TOGGLE_RAW_ECG_LIVE_OFF [TEST 126] (ECG screen)"), 1200);      // 0.151.1 STARTRACE (was)
            if (tg.getInt("ecg_liveraw_mode", 1) != 0) mainH.postDelayed(ecgSteps.stopStep("LIVE_RAW_OFF 0x7E", () -> send(0x7E, 0, "TOGGLE_RAW_ECG_LIVE_OFF [TEST 126] (ECG screen)")), 1200);      // 0.151.1 STARTRACE
            // was: if (tg.getInt("ecg_liveraw_mode", 1) != 0 || tg.getBoolean("ecg_savefiltered", false) || tg.getBoolean("ecg_tail", true)) mainH.postDelayed(() -> { try { if (gatt != null) { gatt.requestConnectionPriority(BluetoothGatt.CONNECTION_PRIORITY_BALANCED); logRaw("CONN_PRIORITY balanced"); } } catch (Throwable ignored) { } }, 14000);      // 0.151.1 STARTRACE (was)
            if (tg.getInt("ecg_liveraw_mode", 1) != 0 || tg.getBoolean("ecg_savefiltered", false) || tg.getBoolean("ecg_tail", true)) mainH.postDelayed(ecgSteps.stopStep("CONN_PRIORITY balanced", () -> { try { if (gatt != null) { gatt.requestConnectionPriority(BluetoothGatt.CONNECTION_PRIORITY_BALANCED); logRaw("CONN_PRIORITY balanced"); } } catch (Throwable ignored) { } }), 14000);      // 0.151.1 STARTRACE
            // was: if (tg.getBoolean("ecg_savefiltered", false)) mainH.postDelayed(() -> send(0x7F, 0, "TOGGLE_FILTERED_ECG_SAVE_OFF [TEST 127] (ECG screen)"), 1600);      // 0.151.1 STARTRACE (was)
            if (tg.getBoolean("ecg_savefiltered", false)) mainH.postDelayed(ecgSteps.stopStep("FILTERED_SAVE_OFF 0x7F", () -> send(0x7F, 0, "TOGGLE_FILTERED_ECG_SAVE_OFF [TEST 127] (ECG screen)")), 1600);      // 0.151.1 STARTRACE
        }

        ecgStartStopButton.setText("START ECG");
        ecgStartStopButton.setBackgroundColor(0xFF39FF6A);
        ecgStartStopButton.setTextColor(0xFF0A0E14);

        int total = ecgWaveformView.getTotalSamplesReceived();
        if (total > 0) {
            ecgStatusText.setText(
                    total + " real samples captured this session");
        } else {
            ecgStatusText.setText(
                    "No live data arrived - check contact and try again");
        }

        runRhythmRegularityAnalysis();
        measureR17SampleRate();

        getSharedPreferences("labrador_ecg_control", MODE_PRIVATE).edit()
                .putBoolean("ecg_session_guard", false).apply();
        ecgSessionStopUnix = System.currentTimeMillis() / 1000L;
        if (ecgSeqVariant != 0) {
            logRaw("ECG_SEQ_VARIANT reset to full after the test run");
            ecgSeqVariant = 0;
            updateEcgModeButton();
        }
        saveEcgHistoryEntry(null);
        scheduleStoredEcgPull();
    }

    /*
     * ------------------------------------------------------------------
     * DIRECT R17 RATE MEASUREMENT - the exact method used to first
     * confirm this rate on this project's own captured data: isolates
     * the longest run of CONSECUTIVE frames each with the full
     * declaredCount==100, then divides the samples in that run
     * (excluding the last frame's own count, since the measured span
     * only covers up to that frame's arrival, not its full duration)
     * by the real wall-clock span between the run's first and last
     * frame. This is a genuine measurement, not the widely-cited but
     * explicitly unmeasured 100 Hz assumption (docs/PROTOCOL_ECG.md
     * and ayiskakov's own ryanbr/noop#891 both state outright that
     * this rate "is not measured").
     * ------------------------------------------------------------------
     */
    private void measureR17SampleRate() {

        if (ecgFrameArrivalLog.size() < 10) {
            return;
        }

        java.util.List<long[]> bestRun = new java.util.ArrayList<>();
        java.util.List<long[]> currentRun = new java.util.ArrayList<>();

        for (long[] entry : ecgFrameArrivalLog) {
            if (entry[1] == 100) {
                currentRun.add(entry);
            } else {
                if (currentRun.size() > bestRun.size()) {
                    bestRun = currentRun;
                }
                currentRun = new java.util.ArrayList<>();
            }
        }
        if (currentRun.size() > bestRun.size()) {
            bestRun = currentRun;
        }

        if (bestRun.size() < 5) {
            logRaw("R17_RATE_MEASUREMENT insufficient consecutive " +
                    "full-count frames this session (best run=" +
                    bestRun.size() + ")");
            return;
        }

        long spanMs = bestRun.get(bestRun.size() - 1)[0] -
                bestRun.get(0)[0];
        long samplesExclLast = 100L * (bestRun.size() - 1);
        double measuredHz = samplesExclLast / (spanMs / 1000.0);

        line("");
        line(String.format(Locale.US,
                "*** R17 RATE MEASURED THIS SESSION: %.2f Hz " +
                        "(%d consecutive full frames, %.1fs span) - " +
                        "a genuine measurement, not the previously " +
                        "unmeasured 100 Hz assumption ***",
                measuredHz, bestRun.size(), spanMs / 1000.0));

        logRaw(String.format(Locale.US,
                "R17_RATE_MEASURED hz=%.3f frames=%d spanMs=%d",
                measuredHz, bestRun.size(), spanMs));
    }

    /*
     * ------------------------------------------------------------------
     * Rhythm-regularity analysis - a real, well-established statistical
     * method (Poincare-plot SD1/SD2, plus pRR-style successive-
     * difference counting), the same general category of technique
     * behind Apple Watch's own published AFib-detection approach. This
     * is NOT a clinical implementation and makes NO diagnostic claim -
     * it describes, in plain language, how regular or irregular this
     * session's beat timing was, exactly the same restraint NOOP's own
     * RhythmScreen uses ("NOT an ECG... cannot diagnose, detect, or
     * rule out any heart condition"). Runs only on quality-3,
     * confirmed-clean beats (ecgFullSessionIntervalsMs), never on the
     * noisier quality-1/2 data that produced misleading numbers
     * earlier tonight.
     * ------------------------------------------------------------------
     */
    private void runRhythmRegularityAnalysis() {

        /*
         * Beat timing (29 Sep): the live detector thresholds raw |x| and gave
         * RMSSD 29 ms on a capture whose stored 500 Hz record says 6.9 ms.
         * R17 is the same signal as R16 decimated to 100 Hz, so time the
         * beats offline from the buffered quality-3 samples instead (zero-phase
         * band-pass + sub-sample peak, see EcgR17Beats), and fall back to the
         * live intervals only if that yields too few.
         */
        closeEcgQ3Segment();
        final java.util.List<Integer> offlineRr = EcgR17Beats.rrMs(ecgQ3Segments);
        final java.util.List<Integer> rawRr =
                offlineRr.size() >= 15 ? offlineRr : ecgFullSessionIntervalsMs;
        logRaw("RHYTHM_RR_SOURCE " + (rawRr == offlineRr ? "offline" : "live")
                + " segments=" + ecgQ3Segments.size() + " offlineRr=" + offlineRr.size()
                + " liveRr=" + ecgFullSessionIntervalsMs.size());

        if (rawRr.size() < 15) {
            ecgRhythmResultText.setText(
                    rawRr.isEmpty() ?
                            "" :
                            "Not enough clean (quality 3/3) beats this " +
                                    "session for a rhythm read-out (" +
                                    rawRr.size() + " collected, 15+ needed)");
            return;
        }

        /*
         * ARTIFACT HANDLING (26 Sep). A 7-minute session gave SD1 = 163.8 ms
         * while only 6.8% of successive differences exceeded 50 ms - only
         * possible if a few huge jumps (a missed or doubled beat) dominate
         * SD1. Standard HRV practice sets those aside first (ayiskakov's
         * pipeline uses Malik filtering and never joins a difference across
         * a rejected interval).
         *
         * But in a genuinely irregular rhythm, many REAL intervals differ
         * from their neighbours by >20% - filtering them would bias the
         * result toward "Regular" exactly when it shouldn't. So: if more
         * than 15% would be set aside, no label is given at all.
         */
        int nRaw = rawRr.size();
        // 0.1.7: the AF screen runs on the repaired and premature-beat-cleaned series, not on the
        // neighbour-filtered one below (that filter removes exactly the irregularity an AF screen
        // needs to see). The filtered series is still used for the descriptive numbers.
        final double[] rawD = new double[nRaw];
        for (int i = 0; i < nRaw; i++) rawD[i] = rawRr.get(i);
        final AfScreen.Outcome oc = AfScreen.screen(java.util.Collections.singletonList(rawD));
        boolean[] keep = new boolean[nRaw];
        int excluded = 0;
        for (int i = 0; i < nRaw; i++) {
            java.util.List<Integer> nb = new java.util.ArrayList<>();
            for (int j = i - 2; j <= i + 2; j++) {
                if (j != i && j >= 0 && j < nRaw) nb.add(rawRr.get(j));
            }
            java.util.Collections.sort(nb);
            double med = nb.isEmpty() ? rawRr.get(i) :
                    (nb.size() % 2 == 1 ? nb.get(nb.size() / 2) :
                            (nb.get(nb.size() / 2 - 1) + nb.get(nb.size() / 2)) / 2.0);
            keep[i] = Math.abs(rawRr.get(i) - med) <= 0.20 * med;
            if (!keep[i]) excluded++;
        }
        double excludedFrac = excluded / (double) nRaw;

        java.util.List<Integer> rr = new java.util.ArrayList<>();
        for (int i = 0; i < nRaw; i++) if (keep[i]) rr.add(rawRr.get(i));

        java.util.List<Double> diffList = new java.util.ArrayList<>();
        for (int i = 0; i < nRaw - 1; i++) {
            if (keep[i] && keep[i + 1]) {
                diffList.add((double) (rawRr.get(i + 1) - rawRr.get(i)));
            }
        }

        if (excludedFrac > 0.15 || rr.size() < 15 || diffList.size() < 10) {
            String msg;
            if (oc.state == AfScreen.AF_LIKE) {
                msg = String.format(Locale.US,
                        "<b><font color='#FF5555'>AF screen (research): AF-like pattern</font></b><br>" +
                                "<small>Last %d cleaned beats%s: nRMSSD %.3f, entropy %.2f. %d merged, %d split, " +
                                "%d premature beat(s) removed first. %d of %d intervals (%.0f%%) differ by more " +
                                "than 20%% from their neighbours. Frequent premature beats, poor contact or " +
                                "movement can also look like this. Not a diagnosis.</small>",
                        oc.window, oc.window == AfScreen.WINDOW ? " (both halves agree)" : "",
                        oc.dash[0], oc.dash[1], oc.merged, oc.split, oc.premature,
                        excluded, nRaw, 100 * excludedFrac);
            } else if (oc.state == AfScreen.IRREGULAR) {
                msg = String.format(Locale.US,
                        "<b><font color='#FFB020'>Irregular rhythm, cause unclear</font></b><br>" +
                                "<small>%d of %d beat intervals (%.0f%%) differ by more than 20%% from their " +
                                "neighbours. Frequent premature beats, mis-detected beats or an irregular rhythm " +
                                "can each do this and the screen cannot tell them apart here. Not reassuring and " +
                                "not a diagnosis. Hold still with firm, steady finger contact and try again.</small>",
                        excluded, nRaw, 100 * excludedFrac);
            } else {
                msg = String.format(Locale.US,
                        "<b>Inconclusive</b><br>%d of %d beat intervals " +
                                "(%.0f%%) differ by more than 20%% from their " +
                                "neighbours. With this data that can't be " +
                                "separated into detector errors versus a " +
                                "genuinely irregular rhythm, so no label is " +
                                "given. A longer, stiller hold usually helps.",
                        excluded, nRaw, 100 * excludedFrac);
            }
            ecgRhythmResultText.setText(android.text.Html.fromHtml(
                    msg, android.text.Html.FROM_HTML_MODE_LEGACY));
            logRaw("RHYTHM_ANALYSIS inconclusive beats=" + nRaw +
                    " excluded=" + excluded + String.format(Locale.US,
                    " excludedFrac=%.3f", excludedFrac) + " " + oc.toLog());
            return;
        }

        int n = rr.size();

        // successive differences, only between adjacent kept intervals
        double[] diffs = new double[diffList.size()];
        for (int i = 0; i < diffs.length; i++) diffs[i] = diffList.get(i);

        double meanRr = 0;
        for (int v : rr) meanRr += v;
        meanRr /= n;

        double varRr = 0;
        for (int v : rr) varRr += (v - meanRr) * (v - meanRr);
        varRr /= (n - 1);

        double meanDiff = 0;
        for (double d : diffs) meanDiff += d;
        meanDiff /= diffs.length;

        double varDiff = 0;
        for (double d : diffs) varDiff += (d - meanDiff) * (d - meanDiff);
        varDiff /= (diffs.length - 1);

        // Standard Poincare-plot formulas:
        // SD1 = short-term (beat-to-beat) variability
        // SD2 = longer-term variability
        double sd1 = Math.sqrt(0.5 * varDiff);
        double sd2Sq = (2 * varRr) - (0.5 * varDiff);
        double sd2 = sd2Sq > 0 ? Math.sqrt(sd2Sq) : 0;

        double sd1Sd2Ratio = (sd2 > 1) ? (sd1 / sd2) : 0;

        // pRR50-style: share of successive differences over 50ms -
        // a simple, widely-used irregularity indicator on its own
        int over50 = 0;
        for (double d : diffs) {
            if (Math.abs(d) > 50) over50++;
        }
        double pOver50 = 100.0 * over50 / diffs.length;

        /*
         * PUBLISHED AF SCREEN (27 Sep) - replaces this project's earlier
         * home-made Poincare/entropy labels and thresholds. See AfScreen for
         * the method (Dash et al. 2009), thresholds and what was checked. It
         * needs a 128-beat window: on 20-37 beat windows this project's normal
         * sessions tripped the entropy threshold almost every time, and one
         * bad interval pushed nRMSSD past 0.1. SD1/SD2/pNN50 stay as
         * descriptive numbers only. (The earlier comment claiming Shannon
         * binning was "Apple's published AFib method" was wrong and is gone.)
         */
        String dashHtml;
        String dashLog;
        if (oc.dash != null && (oc.state == AfScreen.AF_LIKE || oc.state == AfScreen.NOT_AF_LIKE
                || oc.state == AfScreen.IRREGULAR)) {
            double[] d = oc.dash;
            String head = oc.state == AfScreen.AF_LIKE
                    ? "<font color='#FF5555'>AF screen (research): AF-like pattern</font>"
                    : oc.state == AfScreen.IRREGULAR
                    ? "<font color='#FFB020'>Irregular rhythm, cause unclear</font>"
                    : "<font color='#39FF6A'>AF screen (research): no AF-like pattern</font>";
            dashHtml = String.format(Locale.US,
                    "<b>%s</b><br>" +
                            "<small>Dash et al. 2009 on the last %d cleaned beats%s (%d merged, %d split, " +
                            "%d premature beat(s) removed first). An AF-like pattern needs all three:<br>" +
                            "&nbsp;nRMSSD %.3f (AF-like above 0.100) %s<br>" +
                            "&nbsp;Shannon entropy %.2f (AF-like above 0.70) %s<br>" +
                            "&nbsp;turning points %d (random-like %.0f &plusmn; %.0f) %s</small>",
                    head, oc.window, oc.window == AfScreen.WINDOW ? ", both " + AfScreen.MIN_WINDOW + "-beat halves checked" : "",
                    oc.merged, oc.split, oc.premature,
                    d[0], d[0] > 0.1 ? "&#10003;" : "&#10007;",
                    d[1], d[1] > 0.7 ? "&#10003;" : "&#10007;",
                    (int) d[2], d[3], 1.96 * d[4], d[5] > 0.5 ? "&#10003;" : "&#10007;");
            dashLog = String.format(Locale.US,
                    " dash_nrmssd=%.4f dash_she=%.3f dash_tp=%d dash_tpRandom=%b dash_afLike=%b ",
                    d[0], d[1], (int) d[2], d[5] > 0.5, oc.state == AfScreen.AF_LIKE) + oc.toLog();
        } else {
            dashHtml = String.format(Locale.US,
                    "<b>AF screen (research): not run</b><br><small>%s. It needs %d clean beats (about 30 to 60 s " +
                            "of steady hold, depending on your heart rate); this session had %d.</small>",
                    oc.why.isEmpty() ? "not enough clean beats" : oc.why, AfScreen.MIN_WINDOW, oc.cleaned);
            dashLog = " dash=not_run beats=" + n + " " + oc.toLog();
        }

        int early;      // 0.109.0 (X7-14, X11 E1): the report's early-beat rule on this one list
        if (EcgR16Analyzer.USE_X11_RULES) { double[] rawArr = new double[rawRr.size()]; for (int i = 0; i < rawArr.length; i++) rawArr[i] = rawRr.get(i); early = RhythmRule.earlyCount(rawArr, null); }
        else early = AfScreen.earlyBeats(rawRr);

        String result = String.format(Locale.US,
                "%s<br><br>" +
                        "<b>Beats:</b> %d clean, %d set aside as likely detector errors, " +
                        "%d early beat(s)<br>" +
                        "<small>Descriptive only: SD1 %.0f ms, SD2 %.0f ms, %.0f%% of " +
                        "beat-to-beat changes over 50 ms</small><br><br>" +
                        "%s<br><br>" +
                        "<small>Not a diagnosis. An AF-like pattern can also come from poor " +
                        "contact, movement or frequent early beats, and a clean result does " +
                        "not rule AF out.</small>",
                dashHtml, n, excluded, early, sd1, sd2, pOver50,
                describeStrapVerdictHtml());

        ecgRhythmResultText.setText(
                android.text.Html.fromHtml(
                        result, android.text.Html.FROM_HTML_MODE_LEGACY));

        logRaw("RHYTHM_ANALYSIS beats=" + n + " excluded=" + excluded +
                " early=" + early +
                " sd1=" + String.format(Locale.US, "%.1f", sd1) +
                " sd2=" + String.format(Locale.US, "%.1f", sd2) +
                " pOver50=" + String.format(Locale.US, "%.1f", pOver50) +
                dashLog +
                " strapResult=" + ecgStrapResult + " strapHr=" + ecgStrapHr +
                " strapHrv=" + ecgStrapHrv + " strapMask=" + ecgStrapMask);
    }

    /**
     * True once classifierState has hit 2 this session - per
     * ayiskakov's confirmed finding (ryanbr/noop#891, 23 Sep), this
     * flips on exactly the record where progress reaches 100, every
     * time, and never flips back. Used so the status line doesn't
     * flicker between "establishing" and "established" if progress
     * itself briefly dips.
     */
    private boolean ecgSessionEstablishedThisRun = false;

    /*
     * Latest quality code (0-3), updated once per frame by
     * feedEcgFrameStatus - used to gate the live BPM readout below,
     * since a real, confirmed finding (ayiskakov, ryanbr/noop#891,
     * 23 Sep) showed clean complexes appear only in quality-3 records;
     * quality-0/1 stretches produce beat trains unrelated to the
     * strap's own optical HR (mains interference, open-circuit
     * artifacts). The waveform itself still always shows the real,
     * raw data regardless of quality - only the derived BPM number is
     * gated, so the number shown is never misleadingly confident.
     */
    private int ecgLatestQualityForGate = 0;

    /*
     * Full-session record of beat-to-beat intervals, quality-gated
     * (only recorded while quality==3, same principle as the live BPM
     * gate) - kept separately from the short rolling window used for
     * the live BPM number, since a genuine rhythm-regularity analysis
     * needs the whole session's beats, not just the last few.
     */
    private final java.util.List<Integer> ecgFullSessionIntervalsMs =
            new java.util.ArrayList<>();
    private TextView ecgRhythmResultText;

    /**
     * Updates the ECG screen's status line from real, frame-level
     * fields (quality, progress, classifierState) - called once per
     * decoded type=43 frame while presence is confirmed, not once per
     * sample. No-ops if the ECG screen isn't open or no session is
     * running, so it never overwrites the idle "tap Start" prompt or
     * the post-session summary.
     */
    /*
     * Tracks how many consecutive frames the current quality run has
     * held, and resets the beat-interval tracker at every quality
     * transition - fixing a real gap found by independent offline
     * verification: an interval was previously gated only by the
     * quality at its SECOND peak, so a peak detected during a noisy
     * stretch could still be paired with a later, clean-quality peak
     * and counted as a "quality-3" interval, when only one of its two
     * endpoints genuinely was. Requiring 3 full seconds of sustained
     * quality=3 before counting anything from a run matches
     * ayiskakov's own stated, proven threshold exactly
     * (ryanbr/noop#891: "quality-3 runs of at least 3 s").
     */
    private int ecgCurrentQualityRunFrames = 0;
    private static final int ECG_MIN_QUALITY3_RUN_FRAMES = 3;

    /*
     * Real, per-frame arrival log for this session - (arrival
     * timestamp ms, declaredCount) pairs, used to directly MEASURE
     * the live R17 rate rather than continuing to assume the
     * long-cited but explicitly unmeasured 100 Hz figure
     * (docs/PROTOCOL_ECG.md and ayiskakov's own ryanbr/noop#891 both
     * state outright: "not measured"). Reset each session; the rate
     * is computed at stop from the longest run of consecutive,
     * fully-declared (declaredCount==100) frames, isolating genuine
     * steady-state throughput from the settling/gap periods that
     * would otherwise dilute a simple whole-session average.
     */
    private final java.util.List<long[]> ecgFrameArrivalLog =
            new java.util.ArrayList<>();

    /*
     * ------------------------------------------------------------------
     * STRAP'S OWN ECG VERDICT (decoded 27 Sep from 24 stored sessions;
     * the same fields are carried live in R17):
     *   @24 state   1 analysing -> 2 verdict ready -> 0 after stop
     *   @23 result  0 until the verdict, then one code:
     *       1 = readable: @27 = heart rate (within 1 bpm of our own
     *           measurement in 9/9 sessions), @29-30 = RMSSD in ms
     *       2 = unreadable: no heart rate; @26 = non-zero reason flags
     *           (6/6 sessions). Bit values CONFIRMED 28 Sep from WHOOP's own
     *           enum in the official app: 1 low amplitude, 2 significant
     *           noise, 4 unstable signal, 8 not enough data (EcgWhoopSpec)
     *       6 = Inconclusive (WHOOP's own classifier: code 6 -> Inconclusive
     *           regardless of HR). @27 is 5-14 bpm above the true rate here,
     *           so it is NOT a heart rate in this case; @29-30 still matches
     *           our RMSSD
     *       any other code: never seen in our data - logged prominently
     *   @29-30 0xFFFF = no value yet
     * ------------------------------------------------------------------
     */
    private TextView ecgStrapVerdictText;

    /*
     * Session mode. RESEARCH (default): keep recording after the verdict,
     * up to the strap's own 10-minute limit. OFFICIAL: behave like WHOOP's
     * app - stop 2 s after the verdict (state 2) or when the official rules
     * call the reading failed. Stored per device.
     */
    private boolean ecgOfficialMode = false;
    private boolean ecgOfficialStopScheduled = false;
    /** 0 = normal (139 on, 125 on), 1 = 139 off, 2 = 125 off. One run only; reset when that run stops. */
    private int ecgSeqVariant = 0;
    private Button ecgModeButton;

    /*
     * Live lead-off: with fingers off the clasp the strap keeps sending R17
     * frames but zeroes every sample (28 Sep: frames 213-214 after the finger
     * lift; the stored R16 shows the same second as contact-bit loss and an
     * electrode-impedance jump). Two consecutive all-zero frames = lead off;
     * a single zero frame also occurs once at start-up and is ignored.
     */
    private int ecgZeroFrameRun = 0;
    private boolean ecgLeadOffShown = false;

    private void feedEcgLeadOff(boolean allZeroFrame) {
        if (ecgScreenContainer == null || !ecgSessionRunning) return;
        ecgZeroFrameRun = allZeroFrame ? ecgZeroFrameRun + 1 : 0;
        boolean off = ecgZeroFrameRun >= 2;
        if (off == ecgLeadOffShown) return;
        ecgLeadOffShown = off;
        ecgWaveformView.setContactLost(off);
        logRaw("LEAD_OFF_R17 " + (off ? "start" : "end") +
                " elapsedMs=" + (System.currentTimeMillis() - ecgSessionStartMs));
        ecgStatusText.setText(off
                ? "Fingers off the clasp - contact lost"
                : "Contact back - keep fingers on the clasp");
    }

    private void updateEcgModeButton() {
        if (ecgModeButton == null) return;
        ecgModeButton.setText((ecgOfficialMode ? "MODE: OFFICIAL 30 s" : "MODE: RESEARCH")
                + (ecgSeqVariant == 1 ? "  [TEST: 139 OFF]" : ecgSeqVariant == 2 ? "  [TEST: 125 OFF]"
                : ecgSeqVariant == 3 ? "  [TEST: WRIST 1]" : ecgSeqVariant == 4 ? "  [TEST: 124=3 AT 45 s]" : ""));
    }

    private int ecgStrapState = 0, ecgStrapResult = 0, ecgStrapMask = 0;
    private int ecgStrapHr = 0, ecgStrapHrv = -1, ecgStrapLiveHr = 0;
    private long cool148Start = -1; private boolean cool148;      // 0.148.0 C: the cool-down check, once per reading

    /*
     * The strap's result -> category table: the official app's fixed
     * mapping, as ported by OpenStrap edge 0.10.0 (lib/ecg/ecg_models.dart,
     * their docs/mg/05 sec. 5). The category comes from the band's own
     * (HeartKey) analysis; nothing on the phone classifies here.
     * Consistent with this project's data: code 1 HR matched our own within
     * 1 bpm in 9/9 sessions; code 6 (inconclusive) was exactly where the
     * average-HR byte ran 5-14 bpm high.
     * Bytes: @27 average HR (used for the saved category), @28 live HR
     * (used for the on-screen branch) - in our R17 data @28 matched the true
     * rate even in code-6 sessions.
     */
    // 0.148.0 B begin
    /** A saved history row's shown category: re-derived from its stored result code and byte 27 (avgHr) when both HR bytes are stored and byte 27 is above 0;
     *  otherwise the stored text. The stored row itself is never rewritten. Rows saved before 0.148.0 took the band from byte 28 (live HR), so 4 of 275 copy-A rows
     *  read Unreadable where WHOOP's mapping (code + byte 27) gives Sinus / High HR / Sinus / Low HR (ECGCHK W1: 26 Nov, 28 Nov x 2, 3 Dec). */
    static String historyCategory148(String stored, boolean bothHr, int code, int avgHr) {
        if (!bothHr || code <= 0 || avgHr <= 0) return stored;
        return strapCategory(code, avgHr);
    }
    // 0.148.0 B end
    // 0.148.0 C begin
    /** FIX ROUND F2 (SMOKE148, REVIEW148C S3): the history list paints a stored key red only for the strap's possible-AFib keys (code 4 at 51-150 bpm), never 'AFib not detected' (code 5). */
    static boolean historyRed148(String cat) { return "Possible AFib".equals(cat) || "AFib with high heart rate".equals(cat); }
    // 0.148.0 C end
    static String strapCategory(int result, int hr) {
        switch (result) {
            case 0: case 2: return "Unreadable";
            case 1: return (hr >= 51 && hr <= 99) ? "Sinus rhythm" : "Unreadable";
            case 3: return hr <= 50 ? "Low heart rate" : "Unreadable";
            case 4:
                if (hr >= 51 && hr <= 99) return "Possible AFib";
                if (hr >= 100 && hr <= 150) return "AFib with high heart rate";
                if (hr >= 151 && hr <= 200) return "High heart rate";
                return "Unreadable";
            case 5:
                if (hr >= 100 && hr <= 150) return "High heart rate (no AFib)";
                if (hr >= 151 && hr <= 200) return "High heart rate";
                return "Unreadable";
            case 6: return "Inconclusive";
            default: return "Unreadable";
        }
    }

    private void feedEcgStrapVerdict(int state, int result, int mask, int hr, int hrv, int liveHr) {
        if (ecgScreenContainer == null || !ecgSessionRunning) return;
        boolean changed = state != ecgStrapState || result != ecgStrapResult;
        ecgStrapState = state;
        if (liveHr > 0) ecgStrapLiveHr = liveHr;
        if (result != 0) {
            ecgStrapResult = result;
            ecgStrapMask = mask;
            if (hr > 0) ecgStrapHr = hr;
        }
        if (hrv != 0xFFFF && hrv > 0) ecgStrapHrv = hrv;
        if (ecgOfficialMode && state == 2 && result != 0) {
            scheduleOfficialStop("verdict code " + result);
        }
        if (changed && result != 0) {
            logRaw("STRAP_VERDICT state=" + state + " result=" + result +
                    // was: " category=\"" + strapCategory(result, liveHr > 0 ? liveHr : hr) + "\"" +      // 0.148.0 B (was)
                    " category=\"" + strapCategory(result, StrapVerdict.categoryHr148(hr, liveHr)) + "\"" +      // 0.148.0 B: byte 27 first
                    " hr27avg=" + hr + " hr28live=" + liveHr + " hrv=" + hrv + " mask26=" + mask +
                    (result < 0 || result > 6 ?
                            " *** CODE OUTSIDE THE KNOWN TABLE ***" : ""));
        }
        if (ecgStrapVerdictText != null) {
            ecgStrapVerdictText.setText(android.text.Html.fromHtml(
                    describeStrapVerdictHtml(), android.text.Html.FROM_HTML_MODE_LEGACY));
        }
    }

    private void scheduleOfficialStop(String why) {
        if (ecgOfficialStopScheduled) return;
        ecgOfficialStopScheduled = true;
        // The strap's HRV field is still 0xffff on the verdict frame and fills in 9-17 s later on 50.40.1.0 (2-9 s on
        // other firmware reports), so stopping 2 s after the verdict never captured it. Wait until it is valid, at most 20 s.
        logRaw("ECG_OFFICIAL_MODE_STOP reason=\"" + why + "\" after the HRV field fills (max 20 s)");
        final long verdictAtMs = System.currentTimeMillis();
        Runnable stopWhenReady = new Runnable() {
            @Override public void run() {
                if (!ecgSessionRunning) return;
                long waited = System.currentTimeMillis() - verdictAtMs;
                if (ecgStrapHrv > 0 || waited >= 20000L) {
                    logRaw("ECG_OFFICIAL_MODE_STOP now: strapHrv=" + ecgStrapHrv + " waitedMs=" + waited);
                    stopEcgScreenSession();
                } else {
                    ecgUiHandler.postDelayed(this, 1000);
                }
            }
        };
        ecgUiHandler.postDelayed(stopWhenReady, 2000);
    }

    private String describeStrapVerdictHtml() {
        String session = describeEcgSessionRulesHtml();
        if (ecgStrapResult == 0) {
            return (ecgStrapState == 1 ? "<small>Strap: analysing&hellip;</small>" : "") +
                    (session.isEmpty() ? "" : "<br>" + session);
        }
        // was: int hrForScreen = ecgStrapLiveHr > 0 ? ecgStrapLiveHr : ecgStrapHr;      // 0.148.0 B (was)
        int hrForScreen = StrapVerdict.categoryHr148(ecgStrapHr, ecgStrapLiveHr);      // 0.148.0 B: byte 27 (30-s average) first, byte 28 (live) shown beside it
        String cat = strapCategory(ecgStrapResult, hrForScreen);
        // was: String shown147 = ecgStrapResult == 5 && hrForScreen >= 100 && hrForScreen <= 200 ? StrapVerdict.HIGH_READABLE : cat;      // 0.147.0 TN: the one result-5 label on screen (display only; strapCategory() strings stay keys in the session file and the log)      // 0.148.0 C (was)
        String shown147 = StrapWords.label(ecgStrapResult, hrForScreen);      // 0.148.0 C: the IFU-aligned label (W2-W4, W6); strapCategory() strings stay keys
        // was: String color = cat.contains("AFib") ? "#FF5555" :      // 0.147.0 TN (was)
        // was: String color = shown147.contains("AFib") ? "#FF5555" :      // 0.147.0 TN: result 5 is a readable high heart rate, not red (its old key text named AFib)      // 0.148.0 C (was)
        String color = StrapWords.saysPossibleAf(ecgStrapResult, hrForScreen) ? "#FF5555" :      // 0.148.0 C: red only when the strap says possible AFib (the new labels name AFib in 'not detected' / 'not checked')
                cat.equals("Sinus rhythm") ? "#39FF6A" :
                cat.equals("Inconclusive") || cat.equals("Unreadable") ? "#FFC947" : "#7FA7FF";
        StringBuilder b = new StringBuilder();
        b.append("<b>Strap verdict: <font color='").append(color).append("'>")
                // was: .append(cat).append("</font></b><br><small>code ").append(ecgStrapResult);      // 0.147.0 TN (was)
                .append(shown147).append("</font></b><br><small>code ").append(ecgStrapResult);      // 0.147.0 TN
        // was: if (hrForScreen > 0) b.append(", heart rate ").append(hrForScreen).append(" bpm");      // 0.148.0 B (was)
        if (hrForScreen > 0) b.append(", heart rate ").append(hrForScreen).append(" bpm").append(ecgStrapHr > 0 ? " (30-s average)" : "");      // 0.148.0 B
        if (ecgStrapHr > 0 && ecgStrapLiveHr > 0 && ecgStrapLiveHr != ecgStrapHr) b.append(", live ").append(ecgStrapLiveHr).append(" bpm");      // 0.148.0 B: byte 28 only as 'live'
        // was: if (ecgStrapHrv > 0) b.append(", strap HRV field (RMSSD over about the last 45 s) ").append(ecgStrapHrv).append(" ms");      // 0.147.0 T2 (was)
        if (ecgStrapHrv > 0) b.append(", strap HRV field (RMSSD of its last 31 kept beat intervals) ").append(ecgStrapHrv).append(" ms");      // 0.147.0 T2: the superseded window text replaced (ECGH10B 1)
        if (ecgStrapMask != 0) {
            b.append(" &middot; reasons: ").append(android.text.TextUtils.join(", ",
                    EcgWhoopSpec.reasons(ecgStrapMask)));
        }
        // was: b.append("<br>The strap's own analysis (official mapping; matches WHOOP's " +      // 0.148.0 C (was)
                // was: "app line for line). Band-reported, not a diagnosis.</small>");      // 0.147.0 TN (was)
                // was: "app line for line). Strap-reported, not a diagnosis.</small>");      // 0.147.0 TN: 'strap' for the device (AUDIT-TEXT naming)      // 0.148.0 C (was)
        b.append("<br>The strap's own analysis, " + StrapWords.MAPPING + ". Strap-reported, not a diagnosis.</small>");      // 0.148.0 C: W8, the line-for-line claim dropped
        if (StrapWords.saysPossibleAf(ecgStrapResult, hrForScreen)) b.append("<br><small>").append(StrapWords.DOCTOR_AF).append("</small>");      // 0.148.0 C: W10, only when the strap itself says possible AFib
        if (ecgStrapResult == 6) {
            // was: b.append("<br><small>The official app offers one retry after a first " +      // 0.148.0 C (was)
                    // was: "inconclusive reading.</small>");      // 0.148.0 C (was)
            b.append("<br><small>").append(StrapWords.R6_NOTE).append(". ").append(StrapWords.RETAKE).append(".</small>");      // 0.148.0 C: W6 / W7 (the IFU rule replaces the unsourced one-retry line)
        }
        if (ecgStrapResult == 2) {
            if (StrapWords.noiseOnly(2, ecgStrapMask)) b.append("<br><small>The strap rejected it for noise; the trace itself may still be readable: see the app's own analysis.</small>"); else      // 0.148.0 C: HYPNOS 1, result 2 with only the noise bit (36 of 36 such traces classifiable)
            b.append("<br><small>On this strap this verdict, including 'significant noise', also appeared on clean " +
                    "recordings (11 of 17 runs), so it does not on its own mean the trace was noisy.</small>");
        }
        if (ecgStrapResult == 2) { if (cool148Start != ecgSessionStartUnix) { cool148 = StrapWords.coolDownNow(this, ecgSessionStartUnix, true); cool148Start = ecgSessionStartUnix; } if (cool148) b.append("<br><small>").append(StrapWords.COOL_DOWN).append("</small>"); }      // 0.148.0 C: W11 cool-down (read once per reading from the saved history)
        if (!session.isEmpty()) b.append("<br>").append(session);
        return b.toString();
    }

    /*
     * ------------------------------------------------------------------
     * OFFICIAL SESSION RULES (from OpenStrap edge 0.10.0 ecg_policy.dart,
     * their port of the official app): WAITING until presence with
     * 0 < progress < 255; ACTIVE; contact lost when presence drops,
     * progress returns to 0 or decreases (one interruption each); 3
     * interruptions or progress 255 = failed reading; verdict (state 2) =
     * done. RESTART (opcode 20, then 124 with 01 03) when active with
     * presence, progress rising and below 100, and the "analysing" bit
     * (@22 bit 1, set exactly when state = 1 in our 3,341 frames) clear.
     * That condition never occurred in our recorded sessions, so restart is
     * a safety net: at most 2 per session, >= 10 s apart. In RESEARCH mode
     * recording is NOT stopped on a "failed" outcome, so it can be compared
     * with the official behaviour; in OFFICIAL mode it is (like WHOOP's app).
     * ------------------------------------------------------------------
     */
    private static final String[] ECG_PHASES = {"waiting for contact", "recording",
            "contact lost", "verdict received", "failed"};
    private int ecgRulePhase = 0, ecgRuleInterruptions = 0, ecgRulePrev = -1;
    private int ecgRuleRestarts = 0;
    private long ecgRuleLastRestartMs = 0;
    private String ecgRuleFailReason = "";

    private void resetEcgSessionRules() {
        ecgRulePhase = 0; ecgRuleInterruptions = 0; ecgRulePrev = -1;
        ecgRuleRestarts = 0; ecgRuleLastRestartMs = 0; ecgRuleFailReason = "";
    }

    private String describeEcgSessionRulesHtml() {
        if (!ecgSessionRunning && ecgRulePhase == 0) return "";
        String p = ECG_PHASES[ecgRulePhase];
        String extra = ecgRulePhase == 4 ? " (" + ecgRuleFailReason + ")" : "";
        return String.format(Locale.UK,
                "<small>Official session rules: %s%s &middot; interruptions %d/3%s</small>",
                p, extra, ecgRuleInterruptions,
                ecgRuleRestarts > 0 ? " &middot; restarts sent " + ecgRuleRestarts : "");
    }

    private void feedEcgSessionRules(boolean presence, int progress, int state,
                                     boolean analysingBit) {
        if (!ecgSessionRunning || ecgRulePhase >= 3) return;
        int before = ecgRulePhase, beforeInt = ecgRuleInterruptions;
        boolean acceptable = presence && progress > 0 && progress != 255;
        switch (ecgRulePhase) {
            case 0:
                if (acceptable) { ecgRulePhase = 1; ecgRulePrev = progress; }
                break;
            case 1: {
                boolean lost = !presence || progress == 0 ||
                        (ecgRulePrev >= 0 && progress < ecgRulePrev);
                if (lost) {
                    ecgRuleInterruptions++;
                    ecgRulePhase = 2;
                    ecgRulePrev = -1;
                    if (ecgRuleInterruptions >= 3) {
                        ecgRulePhase = 4; ecgRuleFailReason = "3 interruptions";
                    }
                } else if (state == 2) {
                    ecgRulePhase = 3;
                } else if (progress == 255) {
                    ecgRulePhase = 4; ecgRuleFailReason = "progress 255";
                } else {
                    if (presence && progress > 0 && progress >= ecgRulePrev &&
                            progress < 100 && !analysingBit) {
                        maybeSendEcgRestart();
                    }
                    ecgRulePrev = progress;
                }
                break;
            }
            case 2:
                if (progress == 255) {
                    ecgRulePhase = 4; ecgRuleFailReason = "progress 255";
                } else if (acceptable) {
                    ecgRulePhase = 1; ecgRulePrev = progress;
                }
                break;
            default:
                break;
        }
        if (ecgOfficialMode && ecgRulePhase == 4) {
            scheduleOfficialStop("failed: " + ecgRuleFailReason);
        }
        if (ecgRulePhase != before || ecgRuleInterruptions != beforeInt) {
            logRaw("ECG_SESSION_RULES phase=" + ECG_PHASES[ecgRulePhase] +
                    " interruptions=" + ecgRuleInterruptions +
                    (ecgRulePhase == 4 ? " failReason=" + ecgRuleFailReason : ""));
            if (ecgStrapVerdictText != null) {
                ecgStrapVerdictText.setText(android.text.Html.fromHtml(
                        describeStrapVerdictHtml(), android.text.Html.FROM_HTML_MODE_LEGACY));
            }
        }
    }

    /*
     * ------------------------------------------------------------------
     * STORED 500 Hz ANALYSIS AFTER EACH SESSION. On STOP (after cleanup) a
     * history pull starts automatically; R16 records dated within the
     * session are kept in memory and analysed with EcgR16Analyzer when the
     * pull finishes. On this project's data the stored ECG set aside 0.5%
     * of beats where the live 100 Hz stream set aside 25%, and its RMSSD
     * agreed with the strap's own in 13/13 readable sessions.
     * The MG is research-only, so a pull taking its history is intended.
     * ------------------------------------------------------------------
     */
    private boolean pendingEcgStoredAnalysis = false;
    private long ecgSessionStartUnix = 0, ecgSessionStopUnix = 0;

    /*
     * ------------------------------------------------------------------
     * NEAR-LIVE 500 Hz AND AUTO-RESTART (0.8.1). On 20 Oct the history offload ran during a reading and delivered the stored
     * 500 Hz seconds 3.0-4.6 s after they were recorded, until the app's own cap of 30 continuations ended it. In tail mode
     * the same offload is started 8 s into a reading WITHOUT SET_CLOCK, has no continuation cap while the reading runs, and
     * is asked again whenever the strap says it has nothing new. If it ends early nothing is lost: the stop starts the
     * normal pull as before. The strap ends every session at about 601 s; with auto-restart the app sends the start again
     * (a manual stop and start cost 3 seconds of stored ECG on 21 Oct) and each ~10-minute segment is analysed as its own
     * reading, 15 s after it ends. Both are switchable (labrador_ecg_control: ecg_tail, ecg_autorestart, default on).
     * ------------------------------------------------------------------
     */
    private boolean ecgTailMode = true, ecgAutoRestart = true;
    private int ecgSegmentNo = 1;
    private long ecgLastAutoRestartMs = 0L;
    private final java.util.Set<Long> pulledSeq = new java.util.HashSet<>();   // stored-record index already kept, guarded by pulledR16

    private boolean ecgTailActive() { return ecgTailMode && ecgSessionRunning && !ecgOfficialMode; }

    private void startEcgTailPull() {
        if (!ecgTailActive() || gatt == null || cmdWrite == null) return;
        if (pullAckActive) {
            logRaw("ECG_TAIL skipped: a pull is already running");
            return;
        }
        synchronized (pulledR16) { pulledR16.clear(); pulledAux.clear(); pulledSeq.clear(); }
        pendingEcgStoredAnalysis = true;
        logRaw("ECG_TAIL_BEGIN startUnix=" + ecgSessionStartUnix);
        line("*** Near-live 500 Hz: fetching the stored ECG while the reading runs (no SET_CLOCK) ***");
        startRealHistoricalPull(true);
    }

    /** The strap announced the end of a session. Only the ~601 s cap is acted on, and only for the session this app started. */
    private void onStrapEcgSessionStopEvent(long ts) {
        if (!ecgSessionRunning || !ecgAutoRestart || ecgOfficialMode) return;
        final long nowMs = System.currentTimeMillis();
        if (ts < ecgSessionStartUnix - 5 || ts > nowMs / 1000L + 5) return;      // an old stop replayed from a history pull
        long elapsedS = (nowMs - ecgSessionStartMs) / 1000L;
        if (nowMs - ecgLastAutoRestartMs < 20000L) return;                       // the same event arrives live and in the tail
        if (elapsedS < 560L) {
            logRaw("ECG_STRAP_STOP_EARLY elapsedS=" + elapsedS + " (not the 10-minute cap: no auto-restart)");
            return;
        }
        ecgLastAutoRestartMs = nowMs;
        final long segStart = ecgSessionStartUnix, segStop = ts;
        final java.util.List<byte[]> r17;
        synchronized (ecgSessionR17Frames) { r17 = new java.util.ArrayList<>(ecgSessionR17Frames); ecgSessionR17Frames.clear(); }
        ecgSegmentNo++;
        ecgSessionStartUnix = ts + 1;
        ecgSessionStartMs = nowMs;
        logRaw("ECG_AUTO_RESTART segment=" + ecgSegmentNo + " elapsedS=" + elapsedS + " stopEventTs=" + ts);
        line("*** The strap ended the reading at its cap - restarting automatically (segment " + ecgSegmentNo + ") ***");
        if (ecgStatusText != null) ecgStatusText.setText("Auto-restarted at the 10-minute cap (segment " + ecgSegmentNo + "). Keep fingers on the clasp.");
        // analyse the finished segment once its last stored seconds have arrived (about 4 s behind)
        mainH.postDelayed(() -> runStoredEcgAnalysis(segStart, segStop, false, r17), 15000);
        // Restart with the FULL prepare sequence at once. On 22 Oct 21:49 the short restart (0x7C arg 2 alone) brought no live frame back and the
        // fallback 4.5 s later cost 6 s of stored ECG in all; the sequence below is the confirmed-working start without the history abort,
        // so the near-live pull keeps running.
        final long mark = nowMs;
        ecgSteps.begin();      // 0.151.1 STARTRACE: the restart at the cap is a start of its own
        // was: mainH.postDelayed(() -> { if (ecgSessionRunning) send(0x7B, WRIST_ARG, "SELECT_WRIST (auto-restart)"); }, 200);      // 0.151.1 STARTRACE (was)
        mainH.postDelayed(ecgSteps.step("SELECT_WRIST 0x7B auto-restart", () -> { if (ecgSessionRunning) send(0x7B, WRIST_ARG, "SELECT_WRIST (auto-restart)"); }), 200);      // 0.151.1 STARTRACE
        // was: mainH.postDelayed(() -> { if (ecgSessionRunning) send(0x8B, 1, "TOGGLE_LABRADOR_FILTERED_ON (auto-restart)"); }, 600);      // 0.151.1 STARTRACE (was)
        mainH.postDelayed(ecgSteps.step("FILTERED_ON 0x8B auto-restart", () -> { if (ecgSessionRunning) send(0x8B, 1, "TOGGLE_LABRADOR_FILTERED_ON (auto-restart)"); }), 600);      // 0.151.1 STARTRACE
        // was: mainH.postDelayed(() -> { if (ecgSessionRunning) send(0x7D, 1, "TOGGLE_LABRADOR_RAW_SAVE_ON (auto-restart)"); }, 1000);      // 0.151.1 STARTRACE (was)
        mainH.postDelayed(ecgSteps.step("RAW_SAVE_ON 0x7D auto-restart", () -> { if (ecgSessionRunning) send(0x7D, 1, "TOGGLE_LABRADOR_RAW_SAVE_ON (auto-restart)"); }), 1000);      // 0.151.1 STARTRACE
        // was: mainH.postDelayed(() -> { if (ecgSessionRunning) send(0x7C, 2, "MAIN_CONTROL_ECG_DATA_GENERATION (auto-restart)"); }, 1400);      // 0.151.1 STARTRACE (was)
        mainH.postDelayed(ecgSteps.step("ECG_START 0x7C auto-restart", () -> { if (ecgSessionRunning) send(0x7C, 2, "MAIN_CONTROL_ECG_DATA_GENERATION (auto-restart)"); }), 1400);      // 0.151.1 STARTRACE
        mainH.postDelayed(() -> {
            if (!ecgSessionRunning) return;
            long last = ecgFrameArrivalLog.isEmpty() ? 0L : ecgFrameArrivalLog.get(ecgFrameArrivalLog.size() - 1)[0];
            logRaw(last > mark ? "ECG_AUTO_RESTART_OK frameAfterMs=" + (last - mark) : "ECG_AUTO_RESTART_NO_FRAME (no live frame 6 s after the restart)");
        }, 6000);
    }
    private final java.util.List<byte[]> pulledR16 = new java.util.ArrayList<>();
    private final java.util.List<byte[]> pulledAux = new java.util.ArrayList<>();   // R20 + R21, guarded by pulledR16
    private TextView ecgStoredResultText;

    private void scheduleStoredEcgPull() {
        if (ecgStoredResultText != null) {
            ecgStoredResultText.setText(android.text.Html.fromHtml(
                    "<small>Fetching the stored 500 Hz ECG from the strap&hellip;</small>",
                    android.text.Html.FROM_HTML_MODE_LEGACY));
        }
        // was: mainH.postDelayed(() -> {      // 0.151.1 STARTRACE (was)
        mainH.postDelayed(ecgSteps.stopStep("STORED_ECG_PULL", () -> {      // 0.151.1 STARTRACE: a pull for the old reading must not start inside a new START
            if (gatt == null || cmdWrite == null) {
                if (ecgStoredResultText != null) ecgStoredResultText.setText(
                        "Not connected - run REAL HISTORICAL PULL later to analyse the stored ECG.");
                return;
            }
            if (pullAckActive) {
                logRaw("STORED_ECG_PULL skipped: a pull is already running");
                pendingEcgStoredAnalysis = true;
                return;
            }
            pendingEcgStoredAnalysis = true;
            logRaw("STORED_ECG_PULL_BEGIN sessionStart=" + ecgSessionStartUnix +
                    " sessionStop=" + ecgSessionStopUnix);
            startRealHistoricalPull();
        // was: }, 3000);      // 0.151.1 STARTRACE (was)
        }), 3000);      // 0.151.1 STARTRACE
    }

    /** 0.109.0 (X7-8): R18 per-second records (optical heart rate and intervals, wrist accel step) of this reading for the strap card (StrapDecode.attachR18). A preallocated
     *  ring (R18_CAP records, 30 min): no allocation while the pull runs, oldest overwritten, nothing sent, saved or reordered; any failure is swallowed here. */
    private static final int R18_CAP = 1800;
    private final byte[][] r18Ring = new byte[R18_CAP][124];
    private int r18Head = 0, r18Count = 0;      // guarded by r18Ring
    private void bankR18(byte[] value) {
        try {
            if (!R18Codec.isR18(value) || R18Codec.ts(value) < ecgSessionStartUnix - 60) return;
            synchronized (r18Ring) { System.arraycopy(value, 0, r18Ring[r18Head], 0, 124); r18Head = (r18Head + 1) % R18_CAP; if (r18Count < R18_CAP) r18Count++; }
        } catch (Throwable ignored) { }
    }
    /** Copies of the banked R18 records with time stamps in [lo, hi] (analysis thread). */
    private java.util.List<byte[]> r18Between(long lo, long hi) {
        java.util.List<byte[]> out = new java.util.ArrayList<>();
        try { synchronized (r18Ring) { for (int k = 0; k < r18Count; k++) { byte[] f = r18Ring[(r18Head - 1 - k + R18_CAP) % R18_CAP]; long t = R18Codec.ts(f); if (t >= lo && t <= hi) out.add(f.clone()); } } } catch (Throwable ignored) { }
        return out;
    }

    // 0.148.0 F begin
    /** The strap's per-second heart rate (day-log table r18, read only) in the 2 minutes before a reading, as EcgOpinion.hrMove148 (largest minus smallest 30-s block mean); NaN when
     *  the day log does not hold them yet. Analysis thread only. */
    private double qtLagMove148(long startUnix) { return EcgReport.qtLagMove148(this, startUnix); }      // FIX ROUND S5: one reader, shared with the report rewrite (EcgReport.qtLagAgain148)
    // 0.148.0 F end
    private void captureStoredEcgRecord(byte[] value) {
        if (!pendingEcgStoredAnalysis || value.length < 12) return;
        int ver = value[9] & 0xff;
        if (value.length == 1584 && ver == 16) {
            synchronized (pulledR16) { if (pulledSeq.add(u32leAt(value, 11))) pulledR16.add(value.clone()); }
        } else if ((value.length == 2140 && ver == 20) || (value.length == 1244 && ver == 21)) {
            // optical pulse (R20) and motion (R21), banked once a second beside the ECG
            synchronized (pulledR16) { pulledAux.add(value.clone()); }
        } else if (value.length == 124) {
            bankR18(value);      // 0.109.0 (X7-8): bounded, preallocated, never throws
        }
    }

    /*
     * Saves the whole stored ECG as a PNG next to the logs: 20 s per row
     * (longer rows past 5 min so the picture stays at 15 rows or fewer),
     * 0.5 mV grid, red trace where the strap reported quality 3, grey where it
     * did not, blue ticks at detected R peaks. Under each ECG row, when the
     * strap banked them: the optical pulse (R20, two channels, 50 Hz) and wrist
     * motion (R21, 100 Hz), all on the same strap clock. Drawn from
     * EcgR16Analyzer.strip() and EcgAux.attach(), which are pure Java and
     * tested against real captures. Runs on the r16-analysis thread. Research
     * capture, not a diagnosis.
     */
    private void saveEcgStripPng(EcgR16Analyzer.Strip s, EcgR16Analyzer.Result r, String timing) {
        final int fs = EcgR16Analyzer.FS;
        final int n = s.mv.length;
        if (n < 10 * fs) return;
        java.io.File dir = getExternalFilesDir(null);
        if (dir == null) return;
        final int nPulse = s.pulseShow.length;              // the (up to two) best heartbeat-locked optical channels
        final boolean hasPulse = nPulse > 0;
        final boolean hasMotion = s.motionMg.length > 0;
        final double totalSec = n / (double) fs;
        int rowSec = 20;
        while (totalSec / rowSec > 15) rowSec += 10;
        final int rows = (int) Math.ceil(totalSec / rowSec);
        final int W = 1600, left = 64, right = 16, ecgH = 150, pulseH = 40, motionH = 30, gap = 26;
        final int rowH = ecgH + nPulse * pulseH + (hasMotion ? motionH : 0);
        // cuff readings entered within 20 minutes either side of the recording, for the header
        final StringBuilder cuffB = new StringBuilder();
        synchronized (ecgCuffs) {
            for (double[] cf : ecgCuffs) {
                double dt = cf[0] / 1000.0 - s.startUnix;
                if (dt < -1200 || dt > totalSec + 1200) continue;
                if (cuffB.length() > 0) cuffB.append("   ");
                cuffB.append(String.format(Locale.UK, "%.0f/%.0f%s at %+.0f s", cf[1], cf[2],
                        cf[3] >= 0 ? String.format(Locale.UK, " (pulse %.0f)", cf[3]) : "", dt));
            }
        }
        final String cuffText = cuffB.length() == 0 ? "" : "Cuff (phone clock, s from first sample): " + cuffB;
        final java.util.List<Object[]> marksCopy;
        synchronized (ecgMarks) { marksCopy = new java.util.ArrayList<>(ecgMarks); }
        final int head = ((timing == null || timing.isEmpty()) ? 140 : 164) + (cuffText.isEmpty() ? 0 : 22);
        final int plotW = W - left - right;
        final int H = head + rows * (rowH + gap) + 8;
        final double ampMv = Double.isNaN(r.rAmpUv) ? 1.0 : r.rAmpUv / 1000.0;
        final double top = Math.max(1.6, 1.5 * ampMv);
        final double bot = -Math.max(1.2, 0.8 * top);
        final boolean flipStrip = r.inverted;      // 0.74.0: a recording whose R waves point down is drawn flipped; the stored files stay as recorded
        final double spc = rowSec * (double) fs / plotW;          // ECG samples per pixel column

        android.graphics.Bitmap bmp = android.graphics.Bitmap.createBitmap(
                W, H, android.graphics.Bitmap.Config.ARGB_8888);
        android.graphics.Canvas c = new android.graphics.Canvas(bmp);
        c.drawColor(0xFFFFFFFF);
        android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);

        p.setColor(0xFF111111);
        p.setTextSize(28f);
        c.drawText("WHOOP MG single-lead ECG - complete stored recording", 16, 36, p);
        p.setTextSize(20f);
        c.drawText(String.format(Locale.UK,
                "%.0f s at 500 Hz, 0.67-40 Hz zero-phase, %.4f uV/count  |  HR %s bpm, RMSSD %s ms, %d R peaks",
                totalSec, ScaleSetting.uv(),
                Double.isNaN(r.hr) ? "-" : String.format(Locale.UK, "%.1f", r.hr),
                !EcgReport.hrvShown(r) ? "-" : String.format(Locale.UK, "%.1f", r.rmssd),      // 0.122.0 (REV122): the report's HRV gate
                s.beats.length) + (flipStrip ? "  |  drawn flipped (came in upside down)" : ""), 16, 68, p);
        p.setColor(0xFF555555);
        p.setTextSize(16f);
        c.drawText("Red = strap quality 3, grey = below 3, blue ticks = R peaks"
                + (hasPulse ? ", teal = optical pulse (@ = R20 byte offset, each row scaled)" : "")
                + (hasMotion ? ", black = wrist motion" : ""), 16, 94, p);
        c.drawText("Research capture: not a medical device, not a diagnosis.", 16, 116, p);
        if (timing != null && !timing.isEmpty()) {
            p.setColor(0xFF1F6F8B);
            p.setTextSize(15f);
            c.drawText(timing, 16, 140, p);
        }
        if (!cuffText.isEmpty()) {
            p.setColor(0xFF8A5A00);
            p.setTextSize(15f);
            c.drawText(cuffText, 16, head - 24, p);
        }

        for (int row = 0; row < rows; row++) {
            final int s0 = row * rowSec * fs;
            final int s1 = Math.min(n, s0 + rowSec * fs);
            final float y0 = head + row * (rowH + gap);
            // grid: 0.5 mV horizontal lines, 1 s vertical lines
            p.setStrokeWidth(1f);
            p.setColor(0xFFF1D3D3);
            for (double gv = Math.ceil(bot * 2) / 2.0; gv <= top; gv += 0.5) {
                float yy = (float) (y0 + (top - gv) / (top - bot) * ecgH);
                c.drawLine(left, yy, left + plotW, yy, p);
            }
            for (int sec = 0; sec <= rowSec; sec++) {
                float xx = left + (float) sec * plotW / rowSec;
                c.drawLine(xx, y0, xx, y0 + rowH, p);
            }
            float yz = (float) (y0 + top / (top - bot) * ecgH);
            p.setColor(0xFFDDA0A0);
            c.drawLine(left, yz, left + plotW, yz, p);
            p.setColor(0xFF555555);
            p.setTextSize(15f);
            c.drawText(String.format(Locale.UK, "%d s", row * rowSec), 4, y0 + 14, p);
            c.drawText("0 mV", 4, yz + 5, p);

            // ECG trace: one min-max bar per pixel column, joined to the previous column
            p.setStrokeWidth(1.3f);
            float px = Float.NaN, py = Float.NaN;
            for (int col = 0; col < plotW; col++) {
                int a = s0 + (int) (col * spc);
                int b = Math.min(s1, s0 + (int) ((col + 1) * spc));
                if (a >= s1) break;
                double mn = Double.MAX_VALUE, mx = -Double.MAX_VALUE;
                double firstV = Double.NaN, lastV = Double.NaN;
                for (int i = a; i < Math.max(b, a + 1) && i < s1; i++) {
                    double v = flipStrip ? -s.mv[i] : s.mv[i];
                    if (Double.isNaN(v)) continue;
                    if (Double.isNaN(firstV)) firstV = v;
                    lastV = v;
                    if (v < mn) mn = v;
                    if (v > mx) mx = v;
                }
                if (Double.isNaN(firstV)) { px = Float.NaN; continue; }
                p.setColor(s.quality[a] == 3 ? 0xFFC0392B : 0xFF9A9A9A);
                float x = left + col;
                float yMax = (float) (y0 + (top - Math.min(top, Math.max(bot, mx))) / (top - bot) * ecgH);
                float yMin = (float) (y0 + (top - Math.min(top, Math.max(bot, mn))) / (top - bot) * ecgH);
                float yFirst = (float) (y0 + (top - Math.min(top, Math.max(bot, firstV))) / (top - bot) * ecgH);
                float yLast = (float) (y0 + (top - Math.min(top, Math.max(bot, lastV))) / (top - bot) * ecgH);
                if (!Float.isNaN(px)) c.drawLine(px, py, x, yFirst, p);
                c.drawLine(x, yMax, x, yMin + 1f, p);
                px = x;
                py = yLast;
            }
            p.setColor(0xFF1F3A93);
            p.setStrokeWidth(2f);
            for (int bi : s.beats) {
                if (bi < s0 || bi >= s1) continue;
                float xx = left + (float) ((bi - s0) / spc);
                c.drawLine(xx, y0, xx, y0 + 14f, p);
            }
            // marks you tapped during the recording (phone clock against the first stored sample, so +-1 s)
            for (Object[] mk : marksCopy) {
                double ts = ((Long) mk[0]) / 1000.0 - s.startUnix;
                if (ts < row * rowSec || ts >= (row + 1) * rowSec) continue;
                float xx = left + (float) ((ts - row * rowSec) * plotW / rowSec);
                p.setColor(0xFF2E8B57);
                p.setStrokeWidth(1.5f);
                c.drawLine(xx, y0, xx, y0 + ecgH, p);
                p.setTextSize(13f);
                c.drawText((String) mk[1], xx + 3, y0 + 30, p);
            }

            float yStrip = y0 + ecgH;
            if (hasPulse) {
                final int ps0 = row * rowSec * EcgAux.PULSE_FS;
                for (int ch = 0; ch < nPulse; ch++) {
                    final int ci = s.pulseShow[ch];
                    final double[] y = s.pulse[ci];
                    final int ps1 = Math.min(y.length, ps0 + rowSec * EcgAux.PULSE_FS);
                    final float mid = yStrip + pulseH / 2f;
                    // scaled per row (99th percentile of this row) so the shape stays readable
                    // while the pulse amplitude itself grows or shrinks over the recording
                    java.util.ArrayList<Double> ab = new java.util.ArrayList<>();
                    for (int i = ps0; i < ps1; i++) if (!Double.isNaN(y[i])) ab.add(Math.abs(y[i]));
                    java.util.Collections.sort(ab);
                    final double amp = ab.isEmpty() ? 1.0 : Math.max(1e-6, 1.3 * ab.get((int) (0.99 * (ab.size() - 1))));
                    p.setColor(0xFFE3EEF2);
                    p.setStrokeWidth(1f);
                    c.drawLine(left, mid, left + plotW, mid, p);
                    p.setColor(0xFF555555);
                    p.setTextSize(13f);
                    c.drawText("@" + EcgAux.PULSE_OFFS[ci], 4, mid + 4, p);
                    p.setColor(0xFF1F6F8B);
                    p.setStrokeWidth(1.4f);
                    float qx = Float.NaN, qy = Float.NaN;
                    for (int i = ps0; i < ps1; i++) {
                        double v = y[i];
                        if (Double.isNaN(v)) { qx = Float.NaN; continue; }
                        float x = left + (float) ((i - ps0) * (double) plotW / (rowSec * EcgAux.PULSE_FS));
                        float yy = (float) (mid - Math.max(-1.0, Math.min(1.0, v / amp)) * (pulseH / 2f - 2f));
                        if (!Float.isNaN(qx)) c.drawLine(qx, qy, x, yy, p);
                        qx = x;
                        qy = yy;
                    }
                    yStrip += pulseH;
                }
            }
            if (hasMotion) {
                final int ms0 = row * rowSec * EcgAux.MOTION_FS;
                final int ms1 = Math.min(s.motionMg.length, ms0 + rowSec * EcgAux.MOTION_FS);
                p.setColor(0xFFEEEEEE);
                p.setStrokeWidth(1f);
                c.drawLine(left, yStrip + motionH - 2, left + plotW, yStrip + motionH - 2, p);
                p.setColor(0xFF555555);
                p.setTextSize(12f);
                c.drawText("mot", 4, yStrip + motionH - 4, p);
                p.setColor(0xFF444444);
                p.setStrokeWidth(1f);
                for (int i = ms0; i < ms1; i++) {
                    double v = s.motionMg[i];
                    if (Double.isNaN(v)) continue;
                    float x = left + (float) ((i - ms0) * (double) plotW / (rowSec * EcgAux.MOTION_FS));
                    float h = (float) (Math.min(30.0, v) / 30.0 * (motionH - 4));
                    c.drawLine(x, yStrip + motionH - 2, x, yStrip + motionH - 2 - h, p);
                }
            }
        }

        java.io.File out = new java.io.File(dir, "ecg_strip_" + s.startUnix + ".png");
        try (java.io.FileOutputStream fo = new java.io.FileOutputStream(out)) {
            bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, fo);
        } catch (java.io.IOException e) {
            logRaw("ECG_STRIP_PNG_FAILED " + e);
            bmp.recycle();
            return;
        }
        bmp.recycle();
        final String path = out.getAbsolutePath();
        logRaw("ECG_STRIP_PNG path=" + path + " rows=" + rows + " rowSec=" + rowSec
                + " beats=" + s.beats.length + " pulse=" + hasPulse + " motion=" + hasMotion);
        runOnUiThread(() -> line("*** ECG image saved: " + path + " ***"));
    }

    private void runStoredEcgAnalysisIfPending() {
        if (!pendingEcgStoredAnalysis) return;
        if (ecgSessionRunning) return;      // a near-live pull that ended early: the stop starts a normal one and analysis follows
        pendingEcgStoredAnalysis = false;
        runStoredEcgAnalysis(ecgSessionStartUnix, ecgSessionStopUnix, true, null);
    }

    /**
     * Analyse the stored records dated [startUnix-15, stopUnix+30]. [clearAll] true = the final analysis of a reading (empties the
     * buffers); false = one auto-restart segment (removes only its own records). [r17] is that segment's live frames, or null for
     * the current buffer.
     */
    private void runStoredEcgAnalysis(final long startUnix, final long stopUnix, final boolean clearAll, final java.util.List<byte[]> r17) {
        final java.util.List<byte[]> mine = new java.util.ArrayList<>();
        final java.util.List<byte[]> mineAux = new java.util.ArrayList<>();
        synchronized (pulledR16) {
            for (byte[] f : pulledR16) {
                long t = u32leAt(f, 15);
                if (t >= startUnix - 15 && t <= stopUnix + 30) mine.add(f);
            }
            for (byte[] f : pulledAux) {
                long t = u32leAt(f, 15);
                if (t >= startUnix - 15 && t <= stopUnix + 30) mineAux.add(f);
            }
            if (clearAll) {
                pulledR16.clear();
                pulledAux.clear();
                pulledSeq.clear();
            } else {
                pulledR16.removeAll(mine);
                pulledAux.removeAll(mineAux);
            }
        }
        mineAux.addAll(r18Between(startUnix - 15, stopUnix + 30));      // 0.109.0 (X7-8): R18 for the strap card (analysis thread only)
        logRaw("STORED_ECG_ANALYSIS start=" + startUnix + " stop=" + stopUnix + " records=" + mine.size() + " aux=" + mineAux.size() + (clearAll ? " final" : " segment"));
        EcgReport.appCtx = getApplicationContext();                    // 0.39.0: strap beat-analysis block and settling switch
        ActivityBefore151.install(this);      // 0.151.0 ACTIVE
        // was: new Thread(() -> {      // 0.151.1 READFIX (was)
        new Thread(EcgTail1511.inOrder(() -> {      // 0.151.1 READFIX: one analysis after the other, so the tail cannot overtake its reading
            // 0.151.1 READFIX begin
            final int[] held1511 = EcgTail1511.held(this, startUnix); final EcgR16Analyzer.Result last1511 = EcgR16Analyzer.lastResult;      // the last 1 to 3 records, pulled after Stop, never replace the reading
            if (mine.size() < EcgTail1511.MIN_RECORDS && EcgTail1511.late(held1511, mine.size(), null)) { logRaw(EcgTail1511.logLine(startUnix, mine.size(), held1511)); saveEcgHistoryEntry(null, startUnix, stopUnix); return; }
            // 0.151.1 READFIX end
            EcgR16Analyzer.Result r0;      // 0.109.0 round 4 (X7e-1, R1 S1): nothing in this thread may end the app or lose the history entry
            try { r0 = EcgR16Analyzer.analyse(mine); } catch (Throwable t) { r0 = null; logRaw("R16_ANALYSIS_FAILED " + t); }
            final EcgR16Analyzer.Result r = r0;
            if (r != null) try { r.hrMove2m148 = qtLagMove148(startUnix); } catch (Throwable ignored) { }      // 0.148.0 F: the strap's HR move in the 2 min before (QT-lag note; read only)
            if (r != null && EcgTail1511.late(held1511, mine.size(), r)) { EcgR16Analyzer.lastResult = last1511; logRaw(EcgTail1511.logLine(startUnix, mine.size(), held1511)); saveEcgHistoryEntry(null, startUnix, stopUnix); return; }      // 0.151.1 READFIX
            // was: try { saveEcgHistoryEntry(r); }      // r null = the strap's verdict only (what is left)      // 0.151.1 READFIX (was)
            try { saveEcgHistoryEntry(r, startUnix, stopUnix); }      // r null = the strap's verdict only (what is left)      // 0.151.1 READFIX
            // was: catch (Throwable t) { logRaw("ECG_HISTORY_SAVE_FAILED " + t); try { saveEcgHistoryEntry(null); } catch (Throwable t2) { logRaw("ECG_HISTORY_SAVE_FAILED " + t2); } }      // 0.151.1 READFIX (was)
            catch (Throwable t) { logRaw("ECG_HISTORY_SAVE_FAILED " + t); try { saveEcgHistoryEntry(null, startUnix, stopUnix); } catch (Throwable t2) { logRaw("ECG_HISTORY_SAVE_FAILED " + t2); } }      // 0.151.1 READFIX
            if (r == null) {
                runOnUiThread(() -> { if (ecgStoredResultText != null) ecgStoredResultText.setText("Stored 500 Hz ECG: the analysis could not run on this phone. The strap's verdict is saved in the history."); });
                return;
            }
            try { logRaw(r.toLog()); } catch (Throwable t) { logRaw("R16_ANALYSIS_LOG_FAILED " + t); }
            try { String oc148 = StrapWords.overCountLine(ecgStrapResult, ecgStrapHr, r.hr); if (oc148 != null) logRaw(oc148); } catch (Throwable ignored) { }      // 0.148.0 C: HYPNOS 2, research log line only (strap code 4 / 5, its HR byte > 10 bpm above our ECG HR), never a verdict
            try {
                EcgR16Analyzer.Strip strip = EcgR16Analyzer.strip(mine);
                try { String r6 = R6Early.line(R6Early.of(strip, r.inverted), ecgStrapResult); if (r6 != null) logRaw(r6); } catch (Throwable ignored) { }      // 0.148.0 H: research log line only (DETMAX rebuild; never shown); FIX ROUND F1: against the window fiducials, the lead's polarity
                EcgAux.attach(strip, mineAux);
                String timing = EcgAux.timingText(strip);
                logRaw("ECG_AUX records=" + mineAux.size() + " pulse=" + (strip.pulse.length > 0)
                        + " motion=" + (strip.motionMg.length > 0)
                        + (timing.isEmpty() ? "" : " " + timing));
                for (int ci = 0; ci < strip.pulseStats.length; ci++) {
                    double[] st = strip.pulseStats[ci];
                    logRaw(String.format(Locale.US, "PULSE_LOCK @%d swing=%.2f control=%.2f rise_ms=%.0f+-%.1f foot_ms=%.0f+-%.1f peak_ms=%.0f beats=%.0f",
                            EcgAux.PULSE_OFFS[ci], st[0], st[1], st[2], st[3], st[4], st[5], st[6], st[7]));
                }
                java.util.List<byte[]> r17copy;
                if (r17 != null) r17copy = r17;
                else synchronized (ecgSessionR17Frames) { r17copy = new java.util.ArrayList<>(ecgSessionR17Frames); }
                logRaw(EcgR17Fit.fit(mine, r17copy).toLog());
                logRaw("R20_CONFIG " + EcgAux.configWords(mineAux));
                final boolean guarded155 = r.hrGuard != null;      // 0.155.0 GUARDLATE
                saveEcgStripPng(strip, r, timing);
                if (!guarded155 && r.hrGuard != null) saveEcgHistoryEntry(r, startUnix, stopUnix);      // the report took the rate and the rhythm word away after the check on the trace: the history row (same start) says the same      // 0.155.0 GUARDLATE
            } catch (Throwable t) {
                logRaw("ECG_STRIP_PNG_FAILED " + t);
            }
            String html0;
            try {
                // was: html0 = r.toHtml() + (r.recordsIn == 0 ?      // 0.151.0 SAFELINE (was)
                html0 = SafeWords151.card(r) + (r.recordsIn == 0 ?      // 0.151.0 SAFELINE
                        "<br><small>No stored ECG records were dated inside this session. " +
                                "If the strap clock was wrong, this will be empty.</small>" : "");
            } catch (Throwable t) {      // 0.109.0 round 4 (X7e-1): the entry is already saved; say so instead of ending the app
                logRaw("R16_ANALYSIS_HTML_FAILED " + t);
                html0 = "<b>Stored 500 Hz ECG (from the strap's memory)</b><br><small>The result could not be shown on this screen. It is saved in the history.</small>";
            }
            try { String oc148 = StrapWords.overCountSay(ecgStrapResult, ecgStrapHr, r.hr, OnePage.plain(EcgReport.rhythmTile(r)[0])); if (oc148 != null) html0 += "<br><small>" + oc148 + "</small>"; } catch (Throwable ignored) { }      // 0.148.0 C: FIX ROUND F5 (coordinator): the result card says what our ECG read when ECG_STRAP_OVERCOUNT fires
            final String html = html0;
            runOnUiThread(() -> {
                if (ecgStoredResultText != null) ecgStoredResultText.setText(
                        android.text.Html.fromHtml(html, android.text.Html.FROM_HTML_MODE_LEGACY));
                line("*** STORED 500 Hz ECG: " + (r.inconclusive ? "inconclusive" :
                        // was: (Double.isNaN(r.hr) ? "not enough data" :      // 0.155.0 SAMERATE (was)
                        (Double.isNaN(EcgReport.reportHr(r)) ? "not enough data" :      // 0.155.0 SAMERATE
                                // was: (EcgReport.hrvShown(r) ? String.format(Locale.UK, "HR %.0f, RMSSD %.0f ms", r.hr, r.rmssd) : String.format(Locale.UK, "HR %.0f, RMSSD not shown", r.hr)))) +      // 0.122.0 (REV122): the report's HRV gate      // 0.155.0 SAMERATE (was)
                                (EcgReport.hrvShown(r) ? String.format(Locale.UK, "HR %.0f, RMSSD %.0f ms", EcgReport.reportHr(r), r.rmssd) : String.format(Locale.UK, "HR %.0f, RMSSD not shown", EcgReport.reportHr(r))))) +      // 0.122.0 (REV122): the report's HRV gate      // 0.155.0 SAMERATE
                        (r.afState == AfScreen.AF_LIKE ? ", AF-LIKE pattern (research screen)"
                                : r.afState == AfScreen.IRREGULAR ? ", irregular rhythm, cause unclear"
                                : r.afState == AfScreen.NOT_AF_LIKE ? ", no AF-like pattern"
                                : r.shapeBlocked && r.blockedUneven ? ", rhythm inconclusive (uneven gaps, odd-shaped beats)"
                                : r.shapeBlocked ? ", rhythm not judged (signal not clean enough)" : "") +
                        " ***");
            });
        // was: }, "r16-analysis").start();      // 0.151.1 READFIX (was)
        }), "r16-analysis").start();      // 0.151.1 READFIX
    }

    /*
     * Connect-time cleanup (official behaviour, via OpenStrap): if the last
     * ECG session was not stopped cleanly (app killed, link lost), the strap
     * may still be generating / saving raw ECG - the cause of the empty R16
     * records banked every second on 24 Sep. After the strap answers
     * GET_HELLO, send the cleanup triplet once.
     */
    private void cleanupLeftoverEcgSessionIfGuarded() {
        SharedPreferences prefs = getSharedPreferences("labrador_ecg_control", MODE_PRIVATE);
        if (!prefs.getBoolean("ecg_session_guard", false) || ecgSessionRunning) return;
        prefs.edit().putBoolean("ecg_session_guard", false).apply();
        logRaw("ECG_LEFTOVER_CLEANUP sending 124 01 01, 139 01 00, 125 01 00, 126 01 00, 127 01 00");
        line("*** Last ECG session was not stopped cleanly - stopping ECG / raw-save on the strap ***");
        ecgSteps.stop("leftover cleanup");      // 0.151.1 STARTRACE
        send(0x7C, 1, "ECG_STOP (leftover cleanup)");
        // was: mainH.postDelayed(() -> send(0x8B, 0, "LABRADOR_FILTERED_OFF (leftover cleanup)"), 400);      // 0.151.1 STARTRACE (was)
        mainH.postDelayed(ecgSteps.stopStep("FILTERED_OFF 0x8B cleanup", () -> send(0x8B, 0, "LABRADOR_FILTERED_OFF (leftover cleanup)")), 400);      // 0.151.1 STARTRACE
        // was: mainH.postDelayed(() -> send(0x7D, 0, "LABRADOR_RAW_SAVE_OFF (leftover cleanup)"), 800);      // 0.151.1 STARTRACE (was)
        mainH.postDelayed(ecgSteps.stopStep("RAW_SAVE_OFF 0x7D cleanup", () -> send(0x7D, 0, "LABRADOR_RAW_SAVE_OFF (leftover cleanup)")), 800);      // 0.151.1 STARTRACE
        // was: mainH.postDelayed(() -> send(0x7E, 0, "RAW_ECG_LIVE_OFF (leftover cleanup)"), 1200);       // 0.17.0: 126 is on by default now, so the cleanup clears it and 127 too      // 0.151.1 STARTRACE (was)
        mainH.postDelayed(ecgSteps.stopStep("LIVE_RAW_OFF 0x7E cleanup", () -> send(0x7E, 0, "RAW_ECG_LIVE_OFF (leftover cleanup)")), 1200);       // 0.151.1 STARTRACE (0.17.0: 126 is on by default now, so the cleanup clears it and 127 too)
        // was: mainH.postDelayed(() -> send(0x7F, 0, "FILTERED_ECG_SAVE_OFF (leftover cleanup)"), 1600);      // 0.151.1 STARTRACE (was)
        mainH.postDelayed(ecgSteps.stopStep("FILTERED_SAVE_OFF 0x7F cleanup", () -> send(0x7F, 0, "FILTERED_ECG_SAVE_OFF (leftover cleanup)")), 1600);      // 0.151.1 STARTRACE
    }

    private void maybeSendEcgRestart() {
        long now = System.currentTimeMillis();
        if (ecgRuleRestarts >= 2 || now - ecgRuleLastRestartMs < 10000) return;
        ecgRuleRestarts++;
        ecgRuleLastRestartMs = now;
        logRaw("ECG_RESTART_SENT n=" + ecgRuleRestarts);
        line("*** Official restart condition met - sending RESTART (20, then 124 01 03) ***");
        sendPuffinPayload(0x14, new byte[]{0x00}, "ABORT_HISTORICAL_TRANSMITS (restart)");
        ecgSteps.join();      // 0.151.1 STARTRACE
        // was: mainH.postDelayed(() -> send(0x7C, 3, "MAIN_CONTROL_ECG_DATA_GENERATION_RESTART"), 400);      // 0.151.1 STARTRACE (was)
        mainH.postDelayed(ecgSteps.step("ECG_RESTART 0x7C arg 3", () -> send(0x7C, 3, "MAIN_CONTROL_ECG_DATA_GENERATION_RESTART")), 400);      // 0.151.1 STARTRACE
    }

    private void feedEcgFrameStatus(
            int quality, Integer progress, int classifierState,
            int declaredCount) {

        if (ecgScreenContainer == null || !ecgScreenActive
                || !ecgSessionRunning) {
            return;
        }

        ecgFrameArrivalLog.add(new long[]{
                System.currentTimeMillis(), declaredCount});

        if (quality != ecgLatestQualityForGate) {
            // a genuine quality transition - never let a beat interval
            // span across it, and restart this run's own duration count
            ecgLastPeakSampleIndex = -1;
            ecgCurrentQualityRunFrames = 0;
        }
        ecgCurrentQualityRunFrames++;

        ecgLatestQualityForGate = quality;

        if (classifierState == 2) {
            ecgSessionEstablishedThisRun = true;
        }

        if (ecgLeadOffShown) {
            ecgStatusText.setText("Fingers off the clasp - contact lost");
            return;
        }

        if (ecgSessionEstablishedThisRun) {
            ecgStatusText.setText(
                    "Recording established \u2713  (quality " +
                            quality + "/3)");
            return;
        }

        String progressStr = (progress == null) ?
                "starting" : (progress + "%");

        ecgStatusText.setText(
                "Establishing... " + progressStr +
                        "  (quality " + quality + "/3) - hold contact");
    }

    /*
     * A lightweight, real-time beat detector for the live HR readout
     * only - intentionally simple, favoring responsiveness on screen
     * over the rigor of the full offline analysis already done on
     * this project's captured data. Uses a rolling median/MAD-style
     * threshold, updated as samples arrive, with a 300ms refractory
     * period matching normal physiological limits.
     */
    private final java.util.List<Integer> ecgRecentAbsForThreshold =
            new java.util.ArrayList<>();

    private void feedEcgLiveSample(int rawSample) {

        if (ecgScreenContainer == null || !ecgScreenActive) {
            return;
        }

        ecgWaveformView.addSample(rawSample);
        ecgSampleCounter++;

        // same gate the live intervals use: quality 3, after the run has settled
        if (ecgSessionRunning && ecgLatestQualityForGate == 3
                && ecgCurrentQualityRunFrames >= ECG_MIN_QUALITY3_RUN_FRAMES) {
            ecgQ3Cur.add(rawSample);
        } else {
            closeEcgQ3Segment();
        }

        int absVal = Math.abs(rawSample);
        ecgRecentAbsForThreshold.add(absVal);
        if (ecgRecentAbsForThreshold.size() > 300) {
            ecgRecentAbsForThreshold.remove(0);
        }

        if (ecgRecentAbsForThreshold.size() < 40) {
            return;
        }

        java.util.List<Integer> sorted =
                new java.util.ArrayList<>(ecgRecentAbsForThreshold);
        java.util.Collections.sort(sorted);
        int median = sorted.get(sorted.size() / 2);
        int threshold = median * 4 + 300;

        int refractorySamples = 30; // 300ms at 100Hz

        if (absVal > threshold &&
                (ecgLastPeakSampleIndex < 0 ||
                        ecgSampleCounter - ecgLastPeakSampleIndex
                                >= refractorySamples)) {

            if (ecgLastPeakSampleIndex >= 0) {

                int deltaSamples =
                        ecgSampleCounter - ecgLastPeakSampleIndex;
                int intervalMs = deltaSamples * 10; // 100Hz

                if (intervalMs >= 300 && intervalMs <= 2000) {

                    ecgLiveBeatIntervalsMs.add(intervalMs);
                    if (ecgLiveBeatIntervalsMs.size() > 6) {
                        ecgLiveBeatIntervalsMs.remove(0);
                    }

                    if (ecgLatestQualityForGate == 3 &&
                            ecgCurrentQualityRunFrames >=
                                    ECG_MIN_QUALITY3_RUN_FRAMES) {
                        ecgFullSessionIntervalsMs.add(intervalMs);
                    }

                    if (ecgLiveBeatIntervalsMs.size() >= 3) {

                        if (ecgLatestQualityForGate == 3) {

                            long sum = 0;
                            for (int iv : ecgLiveBeatIntervalsMs) sum += iv;
                            double avgMs = sum /
                                    (double) ecgLiveBeatIntervalsMs.size();
                            int bpm = (int) Math.round(60000.0 / avgMs);
                            if (bpm >= 30 && bpm <= 220) {
                                ecgHrText.setText(String.valueOf(bpm));
                                ecgHrText.setTextColor(0xFF39FF6A);
                            }

                        } else {

                            /*
                             * Below quality 3, the strap's own signal
                             * isn't clean enough for a trustworthy
                             * rate yet (per ayiskakov's confirmed
                             * finding) - show that honestly rather
                             * than a number that may just be mains
                             * interference or contact artifact.
                             */
                            ecgHrText.setText("--");
                            ecgHrText.setTextColor(0xFF5A6B85);
                        }
                    }
                }
            }
            ecgLastPeakSampleIndex = ecgSampleCounter;
        }
    }

    private void buildUi() {

        LinearLayout root =
                new LinearLayout(this);

        root.setOrientation(
                LinearLayout.VERTICAL);

        root.setPadding(
                20,
                20,
                20,
                20);

        root.setBackgroundColor(0xFF121212);

        /*
         * ------------------------------------------------------------
         * Fixed header: title + connection-state status bar.
         * ------------------------------------------------------------
         */
        TextView title =
                new TextView(this);

        title.setText("LABRADOR MG ECG");
        title.setTextSize(20);
        title.setTextColor(0xFFFFFFFF);
        title.setTypeface(null, android.graphics.Typeface.BOLD);

        root.addView(
                title,
                new LinearLayout.LayoutParams(
                        -1,
                        -2));

        statusBar = new TextView(this);
        statusBar.setText("○ NOT CONNECTED");
        statusBar.setTextSize(14);
        statusBar.setTextColor(0xFFB0B0B0);
        statusBar.setPadding(0, 8, 0, 20);

        root.addView(
                statusBar,
                new LinearLayout.LayoutParams(
                        -1,
                        -2));

        /*
         * New, polished entry point to the ECG screen - placed first,
         * above every debug/probe control, since this is now the
         * actual product-facing feature, not just another test.
         */
        Button openEcgScreenBtn = new Button(this);
        openEcgScreenBtn.setText("\u2764  ECG");
        openEcgScreenBtn.setTextSize(18);
        openEcgScreenBtn.setTypeface(null, android.graphics.Typeface.BOLD);
        openEcgScreenBtn.setBackgroundColor(0xFF39FF6A);
        openEcgScreenBtn.setTextColor(0xFF0A0E14);
        openEcgScreenBtn.setPadding(0, 30, 0, 30);
        openEcgScreenBtn.setOnClickListener(v -> showEcgScreen(true));

        LinearLayout.LayoutParams ecgBtnLp =
                new LinearLayout.LayoutParams(-1, -2);
        ecgBtnLp.topMargin = 8;
        ecgBtnLp.bottomMargin = 12;
        root.addView(openEcgScreenBtn, ecgBtnLp);

        Button openSleepBtn = new Button(this);
        openSleepBtn.setText("\uD83C\uDF19  SLEEP");
        openSleepBtn.setTextSize(18);
        openSleepBtn.setTypeface(null, android.graphics.Typeface.BOLD);
        openSleepBtn.setBackgroundColor(0xFF7FA7FF);
        openSleepBtn.setTextColor(0xFF0A0E14);
        openSleepBtn.setPadding(0, 30, 0, 30);
        openSleepBtn.setOnClickListener(v -> sleepScreenContainer.setVisibility(View.VISIBLE));
        LinearLayout.LayoutParams sleepBtnLp = new LinearLayout.LayoutParams(-1, -2);
        sleepBtnLp.bottomMargin = 12;
        root.addView(openSleepBtn, sleepBtnLp);

        Button openHistoryBtn = new Button(this);
        openHistoryBtn.setText("\uD83D\uDCCB  ECG HISTORY");
        openHistoryBtn.setTextSize(18);
        openHistoryBtn.setTypeface(null, android.graphics.Typeface.BOLD);
        openHistoryBtn.setBackgroundColor(0xFFB388EB);
        openHistoryBtn.setTextColor(0xFF0A0E14);
        openHistoryBtn.setPadding(0, 30, 0, 30);
        openHistoryBtn.setOnClickListener(v -> {
            refreshEcgHistoryText();
            ecgHistoryContainer.setVisibility(View.VISIBLE);
        });
        LinearLayout.LayoutParams histBtnLp = new LinearLayout.LayoutParams(-1, -2);
        histBtnLp.bottomMargin = 24;
        root.addView(openHistoryBtn, histBtnLp);

        /*
         * Always-visible live readout for the unidentified R22 byte
         * 113-116 field - separate from the scrolling log, which
         * moves too fast during a burst to actually watch a value
         * change in real time against something you're doing.
         */
        field113Display = new TextView(this);
        field113Display.setText("field113: --");
        field113Display.setTextSize(16);
        field113Display.setTextColor(0xFF7FDBFF);
        field113Display.setTypeface(null, android.graphics.Typeface.BOLD);
        field113Display.setPadding(0, 0, 0, 16);

        root.addView(
                field113Display,
                new LinearLayout.LayoutParams(
                        -1,
                        -2));

        /*
         * Live readout for waveform-188's byte180 field - shown
         * alongside field113 since the two correlated (r=0.843) in a
         * first analysis pass. Watching both together during a
         * deliberate move/still test is the way to tell whether that
         * correlation is real or just shared time-drift.
         */
        byte180Display = new TextView(this);
        byte180Display.setText("byte180: --");
        byte180Display.setTextSize(16);
        byte180Display.setTextColor(0xFFFFB347);
        byte180Display.setTypeface(null, android.graphics.Typeface.BOLD);
        byte180Display.setPadding(0, 0, 0, 16);

        root.addView(
                byte180Display,
                new LinearLayout.LayoutParams(
                        -1,
                        -2));

        lastFfValueDisplay = new TextView(this);
        lastFfValueDisplay.setText("GET_FF_VALUE: (no reply yet)");
        lastFfValueDisplay.setTextSize(16);
        lastFfValueDisplay.setTextColor(0xFF7FFF7F);
        lastFfValueDisplay.setTypeface(null, android.graphics.Typeface.BOLD);
        lastFfValueDisplay.setPadding(0, 0, 0, 16);

        root.addView(
                lastFfValueDisplay,
                new LinearLayout.LayoutParams(
                        -1,
                        -2));

        /*
         * ------------------------------------------------------------
         * Primary action grid - fixed height, always visible, never
         * scrolls. Same callbacks as before, just arranged in a
         * compact 2-column layout instead of one long vertical list.
         * ------------------------------------------------------------
         */
        scanBtn = btn("SCAN / CONNECT", v -> scan());
        root.addView(
                scanBtn,
                new LinearLayout.LayoutParams(
                        -1,
                        -2));

        /*
         * Touch markers placed right at the top, outside the
         * scrollable grid below, so they're always one tap away
         * during a live contact test - no hunting through buttons
         * at the exact moment contact starts or stops.
         */
        LinearLayout markerRow = new LinearLayout(this);
        markerRow.setOrientation(LinearLayout.HORIZONTAL);

        Button touchStartBtn = btn("MARK TOUCH START", v -> markTouchStart());
        Button touchEndBtn = btn("MARK TOUCH END", v -> markTouchEnd());

        markerRow.addView(touchStartBtn,
                new LinearLayout.LayoutParams(0, -2, 1f));
        markerRow.addView(touchEndBtn,
                new LinearLayout.LayoutParams(0, -2, 1f));

        root.addView(markerRow,
                new LinearLayout.LayoutParams(-1, -2));

        LinearLayout row1 =
                new LinearLayout(this);
        row1.setOrientation(LinearLayout.HORIZONTAL);

        Button c1 =
                btn(
                        "SELECT WRIST",
                        v -> send(
                                0x7B,
                                0,
                                "SELECT_WRIST"));

        Button c4 =
                btn(
                        "FILTER ON",
                        v -> send(
                                0x8B,
                                1,
                                "FILTERED_ON"));

        row1.addView(
                c1,
                new LinearLayout.LayoutParams(0, -2, 1));
        row1.addView(
                c4,
                new LinearLayout.LayoutParams(0, -2, 1));

        root.addView(
                row1,
                new LinearLayout.LayoutParams(-1, -2));

        LinearLayout row2 =
                new LinearLayout(this);
        row2.setOrientation(LinearLayout.HORIZONTAL);

        Button c3 =
                btn(
                        "RAW SAVE ON",
                        v -> send(
                                0x7D,
                                1,
                                "RAW_SAVE_ON"));

        Button c2 =
                btn(
                        "ECG START (real)",
                        v -> {

                            labradorActive = true;
                            recordingComplete = false;
                            labradorPacketCount = 0;

                            startRealEcg();
                        });

        row2.addView(
                c3,
                new LinearLayout.LayoutParams(0, -2, 1));
        row2.addView(
                c2,
                new LinearLayout.LayoutParams(0, -2, 1));

        root.addView(
                row2,
                new LinearLayout.LayoutParams(-1, -2));

        LinearLayout row3 =
                new LinearLayout(this);
        row3.setOrientation(LinearLayout.HORIZONTAL);

        Button runExperimentBtn = btn(
                "EXPERIMENT 3x",
                v -> runLabradorExperiment());

        Button stop =
                btn(
                        "ECG STOP (real)",
                        v -> {

                            labradorActive = false;

                            stopRealEcg();
                        });

        row3.addView(
                runExperimentBtn,
                new LinearLayout.LayoutParams(0, -2, 1));
        row3.addView(
                stop,
                new LinearLayout.LayoutParams(0, -2, 1));

        root.addView(
                row3,
                new LinearLayout.LayoutParams(-1, -2));

        /*
         * ------------------------------------------------------------
         * Secondary / advanced controls - same buttons and inputs as
         * before, unchanged logic, just moved into their own smaller,
         * independently scrollable panel so they never crowd out the
         * log below. Every field assignment here matches exactly
         * what existed before this redesign.
         * ------------------------------------------------------------
         */
        LinearLayout controls =
                new LinearLayout(this);

        controls.setOrientation(
                LinearLayout.VERTICAL);

        addSectionHeader(controls, "ECG ATTEMPT SEQUENCES " +
                "(full runs - wear + touch)", 0xFFFF6B6B);

        /*
         * BANK-TO-FLASH TEST - now the single highest-priority test.
         * Directly derived from NOOP's own current, still-open
         * leading hypothesis (issue #891b): ECG may be banked to
         * flash rather than streamed live, meaning every prior
         * type=43-focused test this session may have been watching
         * the wrong channel entirely. Placed above even the combined
         * attempt, since this tests a fundamentally different theory
         * of where the data goes, not just a different way of asking
         * for it.
         */
        /*
         * Pruned (2026-09-26): BANK-TO-FLASH TEST and REAL DOCUMENTED
         * SEQUENCE ORDER were both genuine, well-motivated attempts
         * from earlier in the investigation, before the real, working
         * sequence was confirmed. Now that REAL SEQUENCE WITH
         * ABORT_HISTORICAL below is confirmed to produce real data on
         * hardware, these two no longer add anything the confirmed
         * sequence and its retry variant don't already cover - kept
         * out to reduce clutter, not because either was wrong.
         *
         * REAL SEQUENCE WITH ABORT_HISTORICAL - the single most
         * important new finding of the entire investigation. Found
         * in a completely independent, previously-unknown project
         * (OpenStrap/edge), citing the real official app's own
         * compiled logic directly. Opcode 20 has never been sent
         * before now. Placed at the absolute top.
         */
        Button abortHistoricalBtn = btn(
                "REAL SEQUENCE WITH ABORT_HISTORICAL (opcode 20, NEVER " +
                        "SENT BEFORE - from an independent project citing " +
                        "the real app's own logic) - TOUCH NOW",
                v -> runRealSequenceWithAbortHistorical());
        addToCurrentSection(abortHistoricalBtn);

        /*
         * Pruned (2026-09-26): TWO-COMMAND TURN-ON (139 then 124, no
         * 125) was a genuine, precisely-sourced test in its own
         * right, but the confirmed-working sequence above already
         * includes 125 and is proven on real hardware - this variant
         * no longer adds a distinct, needed test.
         *
         * REAL APP EXACT FLOW WITH RETRY - genuinely important
         * discovery from an independent iOS decompile (Goose
         * project's own research): a real, confirmed string,
         * "failure_after_three_attempts", from the actual official
         * app's own LabradorReadingStrapInteractor.swift. The real
         * app expects up to 3 attempts before giving up - we've only
         * ever tried once, every single test this whole
         * investigation. Placed at the very top given how directly
         * it's sourced and how significant a gap it fills.
         */
        Button realAppFlowRetryBtn = btn(
                "REAL APP EXACT FLOW WITH RETRY (up to 3 attempts, " +
                        "matching the real app's own confirmed " +
                        "\"failure_after_three_attempts\" behavior)",
                v -> runRealAppExactFlowWithRetry());
        addToCurrentSection(realAppFlowRetryBtn);

        /*
         * Pruned (2026-09-26): REAL APP EXACT FLOW (two-stage, no
         * retry), FULL COMBINED, CONTACT-FIRST, CLEAN-SLATE and
         * ULTIMATE were all genuine, well-motivated tests from earlier
         * in the investigation, before the real, working sequence and
         * its retry variant were confirmed on hardware. None adds a
         * distinct, still-needed test now - kept out to reduce
         * clutter, not because any was wrong. The underlying
         * functions are left in place, unused, in case any is ever
         * worth revisiting.
         */

        addSectionHeader(controls, "OPCODE & ARGUMENT PROBES " +
                "(quick, standalone)", 0xFFFFD166);

        /*
         * R24/R25/R26/PIP-R26 CONFIG-KEY PROBE - never decoded by
         * anyone, anywhere. Placed first in this section given how
         * genuinely unexplored this territory is.
         */
        Button r24r25r26Btn = btn(
                "PROBE R24/R25/R26/PIP-R26 CONFIG KEYS (never decoded " +
                        "by anyone - via the proven SET/GET(119/121) " +
                        "mechanism)",
                v -> runR24R25R26ConfigProbe());
        // was: addToCurrentSection(r24r25r26Btn);      // 0.146.0 SENDGATE (was)

        /*
         * Same three names, tried through the OTHER mechanism -
         * SET_CONFIG(0x78/120), the one actually confirmed to echo
         * real flags this whole investigation (enable_raw_data_w_ecg
         * and every real R22 flag). 119/121 giving silence doesn't
         * rule these names out; this checks the mechanism with an
         * actual track record.
         */
        Button r24r25r26ViaSetConfigBtn = btn(
                "PROBE R24/R25/R26 VIA FF NAMESPACE (read 128 -> write " +
                        "R24/R25 via 120 -> read back; R26 read-only)",
                v -> runR24R25R26ViaConfirmedMechanism());
        addToCurrentSection(r24r25r26ViaSetConfigBtn);

        Button probeArgBtn = btn(
                "PROBE UNDOCUMENTED cmd=0x7C arg=3",
                v -> probeUndocumentedEcgArg());
        addToCurrentSection(probeArgBtn);

        Button highFreqSyncBtn = btn(
                "PROBE ENTER_HIGH_FREQ_SYNC (cmd=96) - maintainer's own " +
                        "named next step for the v16 flash mystery (#1100)",
                v -> probeEnterHighFreqSync());
        addToCurrentSection(highFreqSyncBtn);

        Button exitHighFreqSyncBtn = btn(
                "EXIT_HIGH_FREQ_SYNC (cmd=97) - safety counterpart, use " +
                        "after ENTER to back out cleanly",
                v -> probeExitHighFreqSync());
        addToCurrentSection(exitHighFreqSyncBtn);

        Button bodyLocationBtn = btn(
                "PROBE GET_BODY_LOCATION_AND_STATUS (cmd=84) - real, " +
                        "confirmed wear/location probe, never implemented " +
                        "before now (#690)",
                v -> probeBodyLocationAndStatus());
        addToCurrentSection(bodyLocationBtn);

        Button extBatteryBtn = btn(
                "PROBE GET_EXTENDED_BATTERY_INFO (cmd=98) - same resolved " +
                        "family as cmd=96, never sent before now (#592)",
                v -> probeExtendedBatteryInfo());
        addToCurrentSection(extBatteryBtn);

        Button suggestedSeqBtn = btn(
                "TEST SUGGESTED SEQUENCE (flags->probe->wait->1 start) - " +
                        "WEAR+TOUCH",
                v -> runSuggestedSequenceTest());
        addToCurrentSection(suggestedSeqBtn);

        Button wristValueTestBtn = btn(
                "TEST BOTH SELECT_WRIST VALUES (0 vs 1)",
                v -> testBothWristValues());
        addToCurrentSection(wristValueTestBtn);

        Button neighboringOpcodeSweepBtn = btn(
                "SWEEP NEIGHBORING OPCODES (maybe ECG moved on this fw)",
                v -> sweepNeighboringOpcodes());
        addToCurrentSection(neighboringOpcodeSweepBtn);

        Button highRangeOpcodeSweepBtn = btn(
                "SWEEP HIGH-RANGE OPCODES 148-160 (confirmed remap zone)",
                v -> sweepHighRangeOpcodes());
        addToCurrentSection(highRangeOpcodeSweepBtn);

        addSectionHeader(controls, "R22 / HISTORICAL PULL", 0xFF06D6A0);

        /*
         * R22 unlock - still useful on its own for historical/motion
         * data specifically, confirmed three independent ways in
         * NOOP's own docs.
         */
        Button r22Btn = btn(
                "SEND OFFICIAL 16-FLAG BURST (restores all feature " +
                        "flags to the official app's values - WEAR STRAP)",
                v -> sendR22UnlockPartial());
        addToCurrentSection(r22Btn);

        /*
         * Real historical pull moved directly below R22 UNLOCK -
         * these two are now the actual recommended test sequence
         * (unlock, then pull), so keeping them adjacent means
         * reaching the second one never needs any scrolling.
         */
        // v0.5.3: a way into the all-day logger that does not depend on the launcher showing a second icon
        Button dayLogBtn = btn(
                "MG DAY LOG (all-day logger, sleep report, markers)",
                v -> startActivity(new android.content.Intent(this, DayLogActivity.class)));
        addToCurrentSection(dayLogBtn);

        Button realPullBtn = btn(
                "REAL HISTORICAL PULL (SET_CLOCK...SEND_HIST_DATA)",
                v -> startRealHistoricalPull());
        addToCurrentSection(realPullBtn);

        Button stopPullBtn = btn(
                "STOP PULL ACK LOOP",
                v -> stopPullAckLoop());
        addToCurrentSection(stopPullBtn);

        Button cursorFromStatus31Btn = btn(
                "SEND ONE CURSOR_ACK FROM STATUS31's OWN FIELDS " +
                        "(experimental)",
                v -> sendCursorAckFromStatus31Fields());
        addToCurrentSection(cursorFromStatus31Btn);

        addSectionHeader(controls, "ECG GATE DIAGNOSTICS", 0xFF7FDBFF);

        /*
         * ECG gate controls - earlier, less fruitful experimentation
         * than the R22/historical-pull pair above, so no longer
         * given top billing, but kept available.
         */
        Button ecgGateStartBtn = btn(
                "ENABLE ECG GATE + START",
                v -> enableEcgGateThenStart());
        // was: addToCurrentSection(ecgGateStartBtn);      // 0.146.0 SENDGATE (was)

        Button ecgGateSetGetBtn = btn(
                "SET ECG GATE (confirmed-working mechanism)",
                v -> sendR22Flag("enable_raw_data_w_ecg", '1'));
        addToCurrentSection(ecgGateSetGetBtn);

        Button ecgGateRealReadBackBtn = btn(
                "GET REAL STORED VALUE (GET_FF_VALUE 128, never sent " +
                        "before now)",
                v -> getFeatureFlagValue("enable_raw_data_w_ecg"));
        addToCurrentSection(ecgGateRealReadBackBtn);

        Button ffCalibrationBtn = btn(
                "CALIBRATE GET_FF_VALUE via enable_sig12 (known-working " +
                        "on real hardware, #423/#103)",
                v -> runFeatureFlagCalibrationTest());
        addToCurrentSection(ffCalibrationBtn);

        Button stagedDisableProbeBtn = btn(
                "PROBE enable_sig12 (writes the official '1', reads back)",
                v -> runStagedR22DisableProbe());
        addToCurrentSection(stagedDisableProbeBtn);

        Button confirmClearRemainingBtn = btn(
                "CONFIRM PROBE PASSED - CLEAR REMAINING 15 (only tap " +
                        "if GET_FF_VALUE above confirmed the change)",
                v -> confirmProbePassedClearRemaining());
        addToCurrentSection(confirmClearRemainingBtn);

        Button featureFlagWalkBtn = btn(
                "LIST STRAP'S FEATURE FLAGS (117/118, read-only - " +
                        "strap names its own keys)",
                v -> runStrapKeyList(true));
        addToCurrentSection(featureFlagWalkBtn);

        Button deviceConfigWalkBtn = btn(
                "LIST STRAP'S DEVICE-CONFIG KEYS (115/116, read-only)",
                v -> runStrapKeyList(false));
        addToCurrentSection(deviceConfigWalkBtn);

        Button readAllDeviceConfigBtn = btn(
                "READ ALL 7 DEVICE-CONFIG VALUES (121, read-only - " +
                        "nothing written)",
                v -> readAllDeviceConfigValues());
        addToCurrentSection(readAllDeviceConfigBtn);

        Button passiveAdvertBtn = btn(
                "PASSIVE ADVERT SCAN (20s, read-only, no connect - " +
                        "run BEFORE connecting)",
                v -> runPassiveAdvertScan());
        addToCurrentSection(passiveAdvertBtn);

        Button keyWalksWithPreconditionBtn = btn(
                "KEY-WALKS WITH REAL APP PRECONDITION (DISABLE_ALARM+" +
                        "HR first, then BOTH walks - never combined " +
                        "before now)",
                v -> runKeyWalksWithRealAppPrecondition());
        addToCurrentSection(keyWalksWithPreconditionBtn);

        Button deviceConfigDuringPullBtn = btn(
                "DEVICE_CONFIG EXCHANGE DURING ACTIVE PULL (matches " +
                        "real app's successful timing)",
                v -> runDeviceConfigDuringActivePull());
        // was: addToCurrentSection(deviceConfigDuringPullBtn);      // 0.146.0 SENDGATE (was)

        Button realAppSeqBtn = btn(
                "REPLICATE REAL APP SEQUENCE (DISABLE_ALARM + " +
                        "TOGGLE_REALTIME_HR first, then device-config)",
                v -> runRealAppSequenceReplication());
        // was: addToCurrentSection(realAppSeqBtn);      // 0.146.0 SENDGATE (was)

        Button ecgGateValueTestBtn = btn(
                "TEST ECG GATE VALUE: raw 0x01 vs ASCII '1'",
                v -> testEcgGateValueConvention());
        // was: addToCurrentSection(ecgGateValueTestBtn);      // 0.146.0 SENDGATE (was)

        Button ecgFlagGuessSweepBtn = btn(
                "SWEEP SPECULATIVE ECG FLAG NAMES (unconfirmed guesses)",
                v -> sweepEcgFlagGuesses());
        addToCurrentSection(ecgFlagGuessSweepBtn);

        Button ecgGateViaRealMechBtn = btn(
                "TEST enable_raw_data_w_ecg VIA REAL FLAG MECHANISM (0x78)",
                v -> testEcgGateViaRealFlagMechanism());
        addToCurrentSection(ecgGateViaRealMechBtn);

        addSectionHeader(controls, "MANUAL / GENERIC TOOLS", 0xFFB388EB);

        EditText configKeyInput = new EditText(this);
        configKeyInput.setHint("device config key, e.g. enable_raw_data_w_ecg");
        configKeyInput.setText("enable_raw_data_w_ecg");
        configKeyInput.setSingleLine(true);
        configKeyInput.setTextColor(0xFFFFFFFF);
        configKeyInput.setHintTextColor(0xFF888888);
        addToCurrentSection(configKeyInput);

        Button getConfigValueBtn = btn(
                "GET CONFIG VALUE (key above)",
                v -> {
                    String key = configKeyInput.getText()
                            .toString().trim();
                    if (key.isEmpty()) {
                        line("enter a key first");
                        return;
                    }
                    getDeviceConfigValue(key);
                });
        addToCurrentSection(getConfigValueBtn);

        /*
         * Sweep and GATT dump promoted to the top of this panel -
         * these are the highest-priority tools right now, worth
         * seeing immediately rather than after scrolling past
         * everything else.
         */
        Button gattDumpBtn = btn(
                "DUMP ALL GATT SERVICES",
                v -> manualGattDump());
        addToCurrentSection(gattDumpBtn);

        Button startSweepBtn = btn(
                "GET CONFIG VALUE SWEEP (0x79, key 0x00-0x1F)",
                v -> startCmdSweep());
        addToCurrentSection(startSweepBtn);

        Button stopSweepBtn = btn(
                "STOP SWEEP",
                v -> stopCmdSweep());
        addToCurrentSection(stopSweepBtn);

        Button c5 =
                btn(
                        "0x3F SPO2 STREAM ON",
                        v -> send(
                                0x3F,
                                1,
                                "SPO2_ON"));

        addToCurrentSection(c5);

        /*
         * Controlled 3x-START experiment controls.
         */
        experimentIntervalInput = new EditText(this);
        experimentIntervalInput.setHint(
                "seconds between STARTs, e.g. 40");
        experimentIntervalInput.setText("40");
        experimentIntervalInput.setSingleLine(true);
        experimentIntervalInput.setTextColor(0xFFFFFFFF);
        experimentIntervalInput.setHintTextColor(0xFF888888);
        addToCurrentSection(experimentIntervalInput);

        autoPullCheckbox = new CheckBox(this);
        autoPullCheckbox.setText(
                "Auto-PULL (0x2F 01 00) after 3rd completion");
        autoPullCheckbox.setTextColor(0xFFDDDDDD);
        autoPullCheckbox.setOnCheckedChangeListener(
                (btn2, checked) ->
                        autoPullAfterExperiment = checked);
        addToCurrentSection(autoPullCheckbox);

        /*
         * Pull is now explicit rather than automatic.
         *
         * This is important for reverse engineering:
         * we want a clean before/after boundary.
         */
        Button pull =
                btn(
                        "0x2F PULL 01 00",
                        v -> {

                            line("");
                            line("*** MANUAL PULL ***");

                            sendCustom(
                                    0x2F,
                                    0x01,
                                    0x00);
                        });

        addToCurrentSection(pull);

        customInput =
                new EditText(this);

        customInput.setHint(
                "type cmd arg hex, " +
                        "e.g. 2F 01 00");

        customInput.setSingleLine(true);
        customInput.setTextColor(0xFFFFFFFF);
        customInput.setHintTextColor(0xFF888888);

        addToCurrentSection(customInput);

        Button sendCustomBtn =
                btn(
                        "SEND CUSTOM FRAME",
                        v -> {

                            String text =
                                    customInput
                                            .getText()
                                            .toString()
                                            .trim();

                            String[] parts =
                                    text.split("\\s+");

                            if (parts.length != 3) {

                                line(
                                        "custom frame needs " +
                                        "exactly 3 hex bytes: " +
                                        "type cmd arg");

                                return;
                            }

                            try {

                                int t =
                                        Integer.parseInt(
                                                parts[0],
                                                16);

                                int cv =
                                        Integer.parseInt(
                                                parts[1],
                                                16);

                                int av =
                                        Integer.parseInt(
                                                parts[2],
                                                16);

                                if (refuseOpcodeUi(cv, "console_custom_frame")) return;      // 0.107.0

                                sendCustom(
                                        t,
                                        cv,
                                        av);

                            } catch (Exception e) {

                                line(
                                        "parse error: " +
                                        e.getMessage());
                            }
                        });

        addToCurrentSection(sendCustomBtn);

        /*
         * Fast-iteration SET_CLOCK guess: type + cmd only,
         * current Unix time is filled in automatically as the
         * 4-byte argument.
         */
        clockInput = new EditText(this);

        clockInput.setHint(
                "type cmd hex for clock guess, e.g. 23 2C");

        clockInput.setSingleLine(true);
        clockInput.setTextColor(0xFFFFFFFF);
        clockInput.setHintTextColor(0xFF888888);

        addToCurrentSection(clockInput);

        Button sendClockBtn =
                btn(
                        "SET_CLOCK NOW (fill time + send)",
                        v -> {

                            String text =
                                    clockInput
                                            .getText()
                                            .toString()
                                            .trim();

                            String[] parts =
                                    text.split("\\s+");

                            if (parts.length != 2) {

                                line(
                                        "clock guess needs " +
                                        "exactly 2 hex bytes: " +
                                        "type cmd");

                                return;
                            }

                            try {

                                int t =
                                        Integer.parseInt(
                                                parts[0],
                                                16);

                                int cv =
                                        Integer.parseInt(
                                                parts[1],
                                                16);

                                if (refuseOpcodeUi(cv, "console_clock_guess")) return;      // 0.107.0

                                sendClockGuess(t, cv);

                            } catch (Exception e) {

                                line(
                                        "parse error: " +
                                        e.getMessage());
                            }
                        });

        addToCurrentSection(sendClockBtn);

        ScrollView controlsScroll =
                new ScrollView(this);

        controlsScroll.addView(controls);

        root.addView(
                controlsScroll,
                new LinearLayout.LayoutParams(
                        -1,
                        0,
                        3));

        /*
         * ------------------------------------------------------------
         * Log section: label, CLEAR/SAVE/COPY row, then the log
         * itself. Weight rebalanced from 4 down to 2 (controls raised
         * from 1 to 3, above) - with ~18 buttons/inputs now
         * accumulated in the controls panel over this session, the
         * old 1:4 ratio rendered it too small to reach buttons like
         * REAL HISTORICAL PULL without an easy-to-miss scroll nested
         * inside it, which read as "buttons not visible". The log
         * remains reachable in full via SAVE LOG/COPY LOG regardless
         * of its on-screen height.
         * ------------------------------------------------------------
         */
        TextView logLabel =
                new TextView(this);

        logLabel.setText("LOG");
        logLabel.setTextSize(14);
        logLabel.setTextColor(0xFF888888);
        logLabel.setPadding(0, 20, 0, 6);

        root.addView(
                logLabel,
                new LinearLayout.LayoutParams(-1, -2));

        LinearLayout logButtonsRow =
                new LinearLayout(this);
        logButtonsRow.setOrientation(LinearLayout.HORIZONTAL);

        Button clearLogBtn =
                btn("CLEAR LOG", v -> clearLog());
        Button saveLogBtn =
                btn("SAVE LOG", v -> saveLogSnapshot());
        Button copyLogBtn =
                btn("COPY LOG", v -> copyLogToClipboard());

        logButtonsRow.addView(
                clearLogBtn,
                new LinearLayout.LayoutParams(0, -2, 1));
        logButtonsRow.addView(
                saveLogBtn,
                new LinearLayout.LayoutParams(0, -2, 1));
        logButtonsRow.addView(
                copyLogBtn,
                new LinearLayout.LayoutParams(0, -2, 1));

        root.addView(
                logButtonsRow,
                new LinearLayout.LayoutParams(-1, -2));

        log =
                new TextView(this);

        log.setTextIsSelectable(true);
        log.setTextSize(12);
        log.setTextColor(0xFFEFEFEF);
        log.setBackgroundColor(0xFF1A1A1A);
        log.setPadding(16, 16, 16, 16);

        scrollView =
                new ScrollView(this);

        scrollView.addView(log);

        root.addView(
                scrollView,
                new LinearLayout.LayoutParams(
                        -1,
                        0,
                        2));

        FrameLayout outer = new FrameLayout(this);
        outer.addView(root, new FrameLayout.LayoutParams(-1, -1));

        ecgScreenContainer = buildEcgScreen();
        ecgScreenContainer.setVisibility(View.GONE);
        outer.addView(ecgScreenContainer,
                new FrameLayout.LayoutParams(-1, -1));

        ecgHistoryContainer = buildEcgHistoryScreen();
        ecgHistoryContainer.setVisibility(View.GONE);
        outer.addView(ecgHistoryContainer,
                new FrameLayout.LayoutParams(-1, -1));

        sleepScreenContainer = buildSleepScreen();
        sleepScreenContainer.setVisibility(View.GONE);
        outer.addView(sleepScreenContainer,
                new FrameLayout.LayoutParams(-1, -1));

        setContentView(outer);
    }

    private Button btn(
            String text,
            View.OnClickListener listener) {

        Button b =
                new Button(this);

        b.setText(text);
        b.setTextColor(0xFFFFFFFF);
        b.setTextSize(15);
        b.setBackgroundColor(0xFF2A2A2A);
        b.setPadding(16, 28, 16, 28);
        b.setOnClickListener(listener);

        return b;
    }

    /*
     * Collapsible, color-coded section system - replaces the plain
     * text dividers. Each section header is now tappable: toggles a
     * dedicated body container's visibility, so a category can be
     * hidden entirely while working in another. Buttons/fields still
     * route through addToCurrentSection() exactly like they used to
     * add directly to the flat controls list - same order, same
     * parent chain, just wrapped one level deeper so it can collapse.
     */
    private LinearLayout currentSectionContainer;

    private void addSectionHeader(LinearLayout parent, String title,
            int accentColor) {

        LinearLayout headerRow = new LinearLayout(this);
        headerRow.setOrientation(LinearLayout.HORIZONTAL);
        headerRow.setPadding(8, 36, 8, 12);
        headerRow.setBackgroundColor(0xFF1A1A1A);

        TextView arrow = new TextView(this);
        arrow.setText("▼");
        arrow.setTextColor(accentColor);
        arrow.setTextSize(14);
        arrow.setPadding(0, 0, 16, 0);

        TextView header = new TextView(this);
        header.setText(title);
        header.setTextColor(accentColor);
        header.setTextSize(14);
        header.setTypeface(null, android.graphics.Typeface.BOLD);

        headerRow.addView(arrow);
        headerRow.addView(header);
        parent.addView(headerRow,
                new LinearLayout.LayoutParams(-1, -2));

        LinearLayout sectionBody = new LinearLayout(this);
        sectionBody.setOrientation(LinearLayout.VERTICAL);
        sectionBody.setBackgroundColor(0xFF141414);
        sectionBody.setPadding(4, 4, 4, 12);
        parent.addView(sectionBody,
                new LinearLayout.LayoutParams(-1, -2));

        headerRow.setOnClickListener(v -> {
            boolean nowVisible = sectionBody.getVisibility() != android.view.View.VISIBLE;
            sectionBody.setVisibility(
                    nowVisible ? android.view.View.VISIBLE
                            : android.view.View.GONE);
            arrow.setText(nowVisible ? "▼" : "▶");
        });

        currentSectionContainer = sectionBody;
    }

    /*
     * Drop-in replacement for the old controls.addView(v) calls -
     * routes into whichever section container is currently active
     * instead of the flat top-level list, so the collapse/expand
     * behavior applies automatically to every button and field
     * already written against that call shape. Every call site is
     * confirmed to come after the first addSectionHeader call, so
     * currentSectionContainer is always set by the time this runs.
     */
    private void addToCurrentSection(android.view.View v) {
        currentSectionContainer.addView(v);
    }

    /*
     * ------------------------------------------------------------------
     * Permissions
     * ------------------------------------------------------------------
     */

    private void requestPerms() {

        if (Build.VERSION.SDK_INT >= 31) {

            ArrayList<String> p =
                    new ArrayList<>();

            if (checkSelfPermission(
                    Manifest.permission
                            .BLUETOOTH_SCAN)
                    != PackageManager.PERMISSION_GRANTED) {

                p.add(
                        Manifest.permission
                                .BLUETOOTH_SCAN);
            }

            if (checkSelfPermission(
                    Manifest.permission
                            .BLUETOOTH_CONNECT)
                    != PackageManager.PERMISSION_GRANTED) {

                p.add(
                        Manifest.permission
                                .BLUETOOTH_CONNECT);
            }

            if (!p.isEmpty()) {

                requestPermissions(
                        p.toArray(
                                new String[0]),
                        REQ);
            }
        }
    }

    /*
     * ------------------------------------------------------------------
     * BLE scanning
     * ------------------------------------------------------------------
     */

    private void stopScanning() {

        if (scanner != null) {

            try {
                scanner.stopScan(sc);
            } catch (Exception ignored) {
            }

            scanner = null;

            line("SCAN STOP");
            logRaw("SCAN_STOP");
        }
    }

    private void scan() {
        if (BuildConfig.COPY_H) return;      // 0.145.0 COPYH
        if (noStrapChosen()) {      // 0.70.0: copy B before the owner picks a strap: nothing to scan for
            line("No strap chosen yet. On the Today page tap Choose strap.");
            logRaw("SCAN_NO_STRAP_CHOSEN");
            return;
        }

        if (Build.VERSION.SDK_INT >= 31 &&
                checkSelfPermission(
                        Manifest.permission
                                .BLUETOOTH_SCAN)
                        != PackageManager.PERMISSION_GRANTED) {

            requestPerms();
            return;
        }

        if (adapter != null && !adapter.isEnabled()) {
            // 0.5.9: with the switch off Android can still run the BLE-only stack; try the saved-address connect first
            logRaw("BT_SWITCH_OFF_BUTTON bleOnly=" + bleOnlyAvailable());
            if (connectBondedResearchStrap("button_switch_off", false)) return;
            requestBluetoothOn("button");   // no stack at all: ask Android to turn Bluetooth on
            return;
        }

        if (gatt != null && passiveConnectPending && cmdWrite == null) {
            // the logger's passive wait can be slow to complete; a tap means the strap is at hand, so connect directly now
            logRaw("EASY_CONNECT_PASSIVE_CANCELLED_FOR_BUTTON");
            try { gatt.close(); } catch (Throwable ignored) { }
            gatt = null;
            passiveConnectPending = false;
            easyConnectPending = false;
        }
        if (gatt != null) {
            line("ALREADY CONNECTED OR CONNECTING - nothing to do");
            return;
        }
        // 0.5.6: no scan when the phone is already bonded with the research MG (Location not needed)
        if (connectBondedResearchStrap("button", false)) return;
        if (Build.VERSION.SDK_INT <= 30) {
            boolean locOn = true;
            try {
                android.location.LocationManager lm =
                        (android.location.LocationManager) getSystemService(Context.LOCATION_SERVICE);
                if (lm != null && Build.VERSION.SDK_INT >= 28) locOn = lm.isLocationEnabled();
            } catch (Throwable ignored) { }
            if (!locOn) {
                line("NOTE: Location is off. On Android 11 and lower a scan finds nothing without it; " +
                        "turn it on for this first pairing only.");
                logRaw("SCAN_LOCATION_OFF");
            }
        }

        scanner =
                adapter.getBluetoothLeScanner();

        ignoredStrapsThisScan.clear();
        line("SCANNING 10s... (locked to research MG " +
                idLog(strapSerial()) + " / " + idLog(strapAddr()) + ")");
        logRaw("SCAN_START lockedTo=" + idLog(strapSerial()) + "/" +
                idLog(strapAddr()));
        updateStatus("● SCANNING...");

        ScanFilter f =
                new ScanFilter.Builder()
                        .setServiceUuid(
                                new android.os.ParcelUuid(
                                        svc))
                        .build();

        ScanSettings ss =
                new ScanSettings.Builder()
                        .setScanMode(
                                ScanSettings
                                        .SCAN_MODE_LOW_LATENCY)
                        .build();

        if (BuildConfig.COPY_H) return;      // 0.145.0 COPYH
        scanner.startScan(
                Collections.singletonList(f),
                ss,
                sc);

        new Handler(
                Looper.getMainLooper())
                .postDelayed(
                        this::stopScanning,
                        10000);
    }

    private final ScanCallback sc =
            new ScanCallback() {

        @Override
        public void onScanResult(
                int type,
                ScanResult r) {

            BluetoothDevice d =
                    r.getDevice();

            line(
                    "FOUND " +
                    d.getName() +
                    " " +
                    d.getAddress() +
                    " RSSI=" +
                    r.getRssi());

            logRaw("SCAN_FOUND name=" + d.getName() +
                    " addr=" + d.getAddress() +
                    " rssi=" + r.getRssi() +
                    " bondStateAtScan=" + d.getBondState());

            /*
             * RESEARCH-STRAP LOCK (26 Sep). A WHOOP 5.0 and this MG both
             * advertise the same fd4b0001 service, and this callback used
             * to connect to whichever answered first - the "APK connects
             * to the wrong pod" problem. Only the research MG is accepted
             * now, matched by address or by the serial in its advertised
             * name (so a changed address after a reset still matches).
             */
            if (!isResearchStrap(r)) {
                String who = d.getAddress();
                if (ignoredStrapsThisScan.add(who)) {
                    String nm = null;
                    try { nm = d.getName(); } catch (SecurityException ignored) { }
                    line("IGNORING " + nm + " " + who +
                            " - not the research MG (" + idLog(strapSerial()) + ")");
                    logRaw("SCAN_IGNORED_NOT_RESEARCH_STRAP name=" + nm +
                            " addr=" + who);
                }
                return;
            }

            logAdvertisement(r, "MAIN_SCAN");

            updateStatus("● FOUND " + d.getName());

            if (gatt == null &&
                    pendingDevice == null) {

                if (Build.VERSION.SDK_INT >= 31 &&
                        checkSelfPermission(
                                Manifest.permission
                                        .BLUETOOTH_CONNECT)
                                != PackageManager.PERMISSION_GRANTED) {

                    return;
                }

                stopScanning();

                if (d.getBondState() ==
                        BluetoothDevice.BOND_BONDED) {

                    line(
                            "ALREADY BONDED, " +
                            "CONNECTING " +
                            d.getAddress());

                    logRaw("ALREADY_BONDED_CONNECTING addr=" +
                            d.getAddress());

                    updateStatus("● CONNECTING " + d.getName());

                    if (BuildConfig.COPY_H) return;      // 0.145.0 COPYH
                    gatt =
                            d.connectGatt(
                                    MainActivity.this,
                                    false,
                                    cb,
                                    BluetoothDevice
                                            .TRANSPORT_LE);

                } else {

                    line(
                            "NOT BONDED - " +
                            "requesting bond " +
                            d.getAddress());

                    logRaw("NOT_BONDED_REQUESTING_BOND addr=" +
                            d.getAddress());

                    updateStatus("● BONDING " + d.getName());

                    pendingDevice = d;

                    /*
                     * Distinguishing three outcomes explicitly, per a
                     * real bug found and fixed in #1646: createBond()
                     * needs BLUETOOTH_CONNECT, and an uncaught/
                     * swallowed SecurityException was being
                     * misreported as "the stack declined to pair" -
                     * a confident claim about the strap for what was
                     * actually a local permission problem. These are
                     * genuinely different findings and share none of
                     * their meaning.
                     */
                    boolean started;

                    try {

                        if (BuildConfig.COPY_H) return;      // 0.145.0 COPYH
                        started = d.createBond();
                        logRaw("CREATE_BOND_CALLED result=" + started);

                    } catch (SecurityException se) {

                        line("createBond() THREW SecurityException - " +
                                "missing BLUETOOTH_CONNECT permission, " +
                                "a LOCAL problem, not the strap " +
                                "declining anything");
                        logRaw("CREATE_BOND_THREW_SECURITY_EXCEPTION " +
                                "msg=" + se.getMessage());

                        pendingDevice = null;
                        return;
                    }

                    if (!started) {

                        line(
                                "createBond() " +
                                "returned false");

                        logRaw("CREATE_BOND_RETURNED_FALSE");

                        pendingDevice = null;
                    }
                }
            }
        }
    };

    /*
     * ------------------------------------------------------------------
     * Logging
     * ------------------------------------------------------------------
     */

    private String shortUuid(UUID u) {

        return u.toString()
                .substring(4, 8);
    }

    /*
     * Fixed status-bar update - UI only, no BLE state changes here.
     * Called from existing BLE callbacks below to reflect connection
     * state; it does not alter what those callbacks decide to do.
     */
    private void updateStatus(String s) {

        runOnUiThread(() -> {
            if (statusBar != null) {
                statusBar.setText(s);
            }
        });
    }

    /*
     * Live readout for the unidentified R22 byte 113-116 field.
     * Keeps a short rolling history (last 20 values) purely to show
     * a trend arrow - up/down/flat compared to ~20 frames ago - since
     * a single instantaneous number doesn't show whether it's
     * drifting with whatever you're doing. No meaning is assumed
     * beyond "this is the raw decoded value and its recent direction".
     */
    private void updateField113Display(float value) {

        field113History.addLast(value);

        while (field113History.size() > 20) {
            field113History.removeFirst();
        }

        float oldest = field113History.peekFirst();
        float delta = value - oldest;

        String trend;

        if (Math.abs(delta) < 0.05f) {
            trend = "flat";
        } else if (delta > 0) {
            trend = "up";
        } else {
            trend = "down";
        }

        String text = String.format(Locale.US,
                "field113: %.3f  (%s over last %d)",
                value, trend, field113History.size());

        runOnUiThread(() -> {
            if (field113Display != null) {
                field113Display.setText(text);
            }
        });
    }

    /*
     * Live readout for waveform-188's byte180 - same rolling-trend
     * approach as field113. History window is smaller (10 vs 20)
     * since waveform-188 records arrive far less often per pull than
     * R22 frames do.
     */
    private void updateByte180Display(int value) {

        byte180History.addLast(value);

        while (byte180History.size() > 10) {
            byte180History.removeFirst();
        }

        int oldest = byte180History.peekFirst();
        int delta = value - oldest;

        String trend;

        if (Math.abs(delta) < 3) {
            trend = "flat";
        } else if (delta > 0) {
            trend = "up";
        } else {
            trend = "down";
        }

        String text = String.format(Locale.US,
                "byte180: %d  (%s over last %d)",
                value, trend, byte180History.size());

        runOnUiThread(() -> {
            if (byte180Display != null) {
                byte180Display.setText(text);
            }
        });
    }

    /*
     * Always-visible readout for the most recent GET_FF_VALUE_REPLY -
     * timestamped so it's obvious at a glance whether this is a fresh
     * reply or a stale one left over from before the current test
     * started (e.g. if a probe genuinely got no reply this time, this
     * display should NOT be quietly showing an old confirmation from
     * an earlier session).
     */
    private void updateLastFfValueDisplay(String key, String storedValue) {

        String timestamp = new java.text.SimpleDateFormat(
                "HH:mm:ss.SSS", Locale.US).format(new Date());

        String text = String.format(Locale.US,
                "GET_FF_VALUE: \"%s\" = \"%s\"  @ %s",
                key, storedValue, timestamp);

        runOnUiThread(() -> {
            if (lastFfValueDisplay != null) {
                lastFfValueDisplay.setText(text);
            }
        });
    }

    private void clearLog() {

        runOnUiThread(() -> {
            synchronized (pendingUiLines) {
                pendingUiLines.setLength(0);
            }
            screenText.setLength(0);
            if (log != null) {
                log.setText("");
            }
        });

        line("(log cleared on screen - saved files are untouched)");
    }

    private void saveLogSnapshot() {

        java.io.File dir = getExternalFilesDir(null);

        if (dir == null) {
            line("SAVE LOG ERROR: external files directory unavailable");
            return;
        }

        long stamp = System.currentTimeMillis() / 1000L;

        java.io.File snapshot = new java.io.File(
                dir, "labrador_snapshot_" + stamp + ".txt");

        String content = log == null ? "" : log.getText().toString();

        try (java.io.FileWriter fw = new java.io.FileWriter(snapshot)) {

            fw.write(content);

            line("LOG SNAPSHOT SAVED:");
            line(snapshot.getAbsolutePath());

            Toast.makeText(this,
                    "Log saved: " + snapshot.getName(),
                    Toast.LENGTH_SHORT).show();

        } catch (Exception e) {

            line("SAVE LOG ERROR: " + e);
        }
    }

    private void copyLogToClipboard() {

        String content = log == null ? "" : log.getText().toString();

        ClipboardManager cm =
                (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);

        ClipData clip = ClipData.newPlainText("labrador_log", content);

        if (cm != null) {
            cm.setPrimaryClip(clip);
        }

        line("(log copied to clipboard)");

        Toast.makeText(this,
                "Log copied to clipboard",
                Toast.LENGTH_SHORT).show();
    }

    /*
     * BATCHED SCREEN OUTPUT (26 Sep). Every line() used to copy the whole
     * on-screen text (up to 20,000 chars), re-render it and scroll, on the
     * UI thread, once per line. During the first working offload (~1,400
     * frames/min, several lines each) the UI thread fell ~8-13 minutes
     * behind: a 30 s main-thread timer ran at 18:48:07 then not until
     * 18:56:10. The app looked crashed, and the pull loop - which also
     * runs on the main thread - never got its turn. Lines are now
     * collected off-thread and the screen is updated at most every 250 ms.
     * The log file (logRaw) is unaffected.
     */
    private final StringBuilder pendingUiLines = new StringBuilder();
    private final StringBuilder screenText = new StringBuilder();
    private boolean uiFlushScheduled = false;

    private void line(String s) {

        String stamped = String.format("\n%tT  %s", new Date(), s);
        synchronized (pendingUiLines) {
            pendingUiLines.append(stamped);
            if (pendingUiLines.length() > 40000) {
                pendingUiLines.delete(0, pendingUiLines.length() - 20000);
            }
            if (uiFlushScheduled) {
                return;
            }
            uiFlushScheduled = true;
        }
        mainH.postDelayed(this::flushUiLines, 250);
    }

    private void flushUiLines() {

        String add;
        synchronized (pendingUiLines) {
            add = pendingUiLines.toString();
            pendingUiLines.setLength(0);
            uiFlushScheduled = false;
        }
        screenText.append(add);
        if (screenText.length() > 20000) {
            screenText.delete(0, screenText.length() - 16000);
        }
        if (log != null) {
            log.setText(screenText.toString());
        }
        if (scrollView != null) {
            scrollView.post(() -> scrollView.fullScroll(View.FOCUS_DOWN));
        }
    }

    /*
     * ------------------------------------------------------------------
     * Cleanup
     * ------------------------------------------------------------------
     */

    @Override
    protected void onDestroy() {

        noteLink("destroy", false);                           // 0.15.0: every destroy is counted, kept or not
        try { logRaw("MAIN_DESTROY pass=" + passThrough + " changing=" + isChangingConfigurations() + " gatt=" + (gatt != null) + " logger=" + DayLog.enabled(this)); } catch (Throwable ignored) { }
        if (passThrough) { super.onDestroy(); return; }     // 0.13.4: a hand-over launch owns nothing

        // 0.5.12: with the logger on and a strap link open, closing the screen (swipe-away or Back) no longer ends the
        // link. The foreground service keeps the process alive; this closed screen keeps running the logger loop and the
        // Bluetooth link without a window, and the next screen that opens retires it before reconnecting.
        // 0.13.4: also when the link happens to be down at that moment (gatt null): the closed screen keeps its reconnect loop running.
        if (!isChangingConfigurations() && DayLog.enabled(this)) {
            if (instance == this) instance = null;
            headless = this;
            if (ecgSessionRunning) stopEcgBecauseScreenClosed();       // 0.22.1: a reading must not run on with no screen
            noteLink("swipe_keep", false);
            logRaw("HEADLESS_KEEP the screen was closed; logger on, strap link kept");
            super.onDestroy();
            return;
        }

        if (instance == this) instance = null;
        if (headless == this) headless = null;
        mainH.removeCallbacks(dayLogTick);
        ecgSteps.end("screen closed");      // 0.151.1 STARTRACE

        try {
            unregisterReceiver(
                    bondReceiver);
        } catch (Exception ignored) {
        }
        try { unregisterReceiver(btStateReceiver); } catch (Exception ignored) { }   // 0.5.7

        try {
            if (gatt != null) {
                gatt.close();
            }
        } catch (Exception ignored) {
        }

        super.onDestroy();
    }
}
