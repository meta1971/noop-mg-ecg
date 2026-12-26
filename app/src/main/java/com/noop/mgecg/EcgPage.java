package com.noop.mgecg;

// FILE VERSION 0.154.0 (24 Dec 2026): (PADS) a lying gel-pad run starts without the cuff question.
// FILE VERSION 0.151.0 (23 Dec 2026): (TESTLIST) labRun(): the Scale lab's Wire check or Cell steps started from 'Runs to do' on this page's own scale-lab sheet.
// FILE VERSION 0.151.0 (23 Dec 2026): (SAFELINE) one line under a result that gives no answer (the result card, the latest reading).
// FILE VERSION 0.148.0 (21 Dec 2026): (C) the result card adds the cool-down hint (StrapWords.COOL_DOWN) after three failed tries in 15 minutes.
// FILE VERSION 0.147.0 (19 Dec 2026): (TS) the stand-test card carries 'If you feel dizzy or faint when you stand, sit or lie down at once.'. (T6) the no-verdict line gives the one verdict-time figure (StrapVerdict.VERDICT_TIME: any lead-off sample restarts the count).
// FILE VERSION 0.147.0 (19 Dec 2026): (S10) the live status line keeps the strap's verdict latched at its verdict record (Live500.verdictCode / verdictHr / verdictMask) after a later contact break (38 of 562 sessions lost contact after the verdict; the line went back to 'analysing'). (S12) the 'Ends when enough' rule does not wait 30 s for an HRV after an unreadable verdict (result 2: its verdict record always holds 65535, 93 of 93).
// FILE VERSION 0.147.0 (19 Dec 2026): (N6) after each reading's sensor-chip check: a reading taken while AfeWatch is flagged gets the afe_health note AFE_NOT_APPLYING source=afe_watch (afeWatchNote147), so Baseline / Trends skip it. (C2) the live screen's no-contact start cue (LiveCue via cue147): 'No contact yet - rest two fingertips on the clasp' after a first 5 s under 5 % lead-on, 'This reading will probably fail' and a Restart button (the page's own stop, then start) after a first 10 s under 5 %; one cue on the status line and the live card. Text / UI only. (C3) the same one cue carries the SNR cue ('Probably unreadable: relax your hand and rest your forearm', LiveSnr < 12 at 20 s) merged with the early cue: only one shows. (B1, X1) GUIDED ECG on the guided-run framework: the Lab lists runs H / I / X (breath hold out / in, exercise with its type picked first) through startRun (cuff before / after and the get-ready kept); GuidedRun gives the cues and the tap-ended steps (the 'Breathing again' / 'Stopped' button on the live card), the run's marks set the phases, the cue slot shows the phase cue first (LiveCue); at the end the notes (guided_ecg, BH_ / EX_ START / END, EX_TYPE, gecg_<phase>) and the per-phase card under the result (GuidedEcg; H10 beats on copy A); no auto-send after it. No strap command beyond the reading. (T2) the live card's 'HRV SO FAR' is 'STRAP HRV' with HRV_RULE as its description (the strap's rolling value, not a running total).
// FILE VERSION 0.146.0 (18 Dec 2026): (GLUE) for MainActivity's 0.146.0 strap glue only: the page that is built is kept in a static (current); showWait(text) puts MainActivity's reading-wait message ('SpO2 catch running, 84 s ...') on the cue pill and takes it away again, a tap on the pill cancels that wait (MainActivity.readingWaitCancel) before its old test-cancel; batteryStart() starts a battery reading on this page's own scale-lab sheet (BatteryRunner.Host). Readings, commands, notes and files are unchanged.
// FILE VERSION 0.144.0 (17 Dec 2026): (HRTEXT) the strap's check on the status line and the done card passes the ECG's own heart rate (Labels.ecgHr(Live500.medianRrS())) to Labels.strapCheck / StrapVerdict.describe, which add one sentence when the strap's heart-rate byte is more than 5 bpm away; the heart-rate ring's 'strap 70' reads 'strap 70, off' then. Text only.
// FILE VERSION 0.144.0 (17 Dec 2026): (EARLYCUE) the early cue (EarlyCue, fed in Live500) takes the coach's place on the status line and the live tip card while it is on: 'Likely unreadable.' in rose, with a short what-to-do line (cueText; research mode adds the check value). It never covers the urgent hints (no data, no contact, resetting, buzz, moving): only NOISY or a calmer hint, or none. finishReading() writes the cue's summary line to the app log (EARLY_CUE p5=... at=... shown=... cleared=... iv=...). Nothing is stored: no note key, no column, no export.
// FILE VERSION 0.136.0 (12 Dec 2026, part L): leadStart("LB") asks where strap B is taped (TriGo.lbWhere) and starts LBV1 .. LBV6 through the same cuff question and TRI-GO; the strap position picker gains
//   Chest V1, Chest V3 and Thigh L (the positions the Bridge runs set; the pos note is a free name: no format change). Nothing else changes.
// FILE VERSION 0.127.0 (9 Dec 2026): simCueBig(big, small) for the Scale lab's held-level run: the read number and its countdown in large type over one small line. Nothing else changes.
// FILE VERSION 0.123.0 (7 Dec 2026, LEADUX): the Lead runs card under the page's title (LeadPage.card; hidden while a reading runs), openLeadPage() (copy A: the Lead runs page; B and C: the old sheet),
// speak() (the page's spoken cues through this page's speech engine). Readings, the pill and everything else are unchanged.
// FILE VERSION 0.122.0 (7 Dec 2026): (REV122) the heart-rate ring fills against the app's one maximum (HrProfile.maxHr), not the old 'today' maxhr (167).
// FILE VERSION 0.122.0 (7 Dec 2026, B122E, audit AUD-ECG 8): the live S-dip line says its R is raw (not moved for the time of day; the 0.176 R - 194 line was fitted on raw R). Words only.
// FILE VERSION 0.119.0 (6 Dec 2026): Lab sheet rows carry the badge of what they need (needLine, RunNeeds: guided tests A to G, T, every lead run, S); the lead runs are listed hands only first; leadStart("L12") asks for the chest pair (L12a V1 + V4, L12b V2 + V5, L12c V3 + V6) as L6 asks for its site. Nothing else changes.
// FILE VERSION 0.117.0 (6 Dec 2026): screens only (plan117 F4, F5, F6, F9). Live coach: CoachRules steps once a second in update() from values the page already reads (Live500 counters lastN / lastFrN / lastRailN, LiveBands, LiveMotion, RingGuard, the missed-beat gate) and gives the live tip card and the classic status line (replaces LiveScreenLogic.tip). Done: card 'Making your report', then Open report and Share PDF (ReadingPdf.make(a, report, true)) once the report file exists (2 s check of 36 names, and NewLookActivity.reportReady). Research mode only: Lab row, NEXT TEST, the 3-lead and 6-lead pill, Send (zip) and its note, the band breakdown, raw failure names (Simple: 'Part of this page did not load; the rest works.'). Strap check in plain words in Simple (Labels.strapCheck), poor-contact line (Labels.poorContact, Live500.offSec). Noise: 'Signal noise 27 µV (good up to 27 µV)', µV everywhere on this page. Latest card: the report's summary colour and first heart sentence (MeaningBridge.latest). Ring sheets: 'What this number means' (MetricMeaning rows). After a reading the research-notes thread ends with BaselineStore.refresh. 48 dp targets, role Button, ring content descriptions. AFE banner path from AfeHealth.FIX. Notes, files, stop rules, commands and every measurement unchanged.
// FILE VERSION 0.116.0 (6 Dec 2026): notes only, plus one banner. After a reading (research-notes thread): afe_health (AfeHealth on the console capture of yesterday and today,
//   8 s and 160 s after the stop; state kept for the Home banner by AfeHealthPrefs) and, when the strap's sensor chip is not taking its settings, a plain banner on this page
//   until the next reading starts; startup_tau_s / startup_step_counts / startup_resid (EcgR16Analyzer.startupDecay on the reading's R16, read only); pro_pole_hz / pro_inverted (ProAnalysis.tags); the R17 notes now come from
//   the exact firmware chain (CrossChecks: r17_exact_pct, r17_res_rms, r17_bad_n, r17_first_bad); one R16 integrity note r16_integrity at the end; uv_per_count with 8 decimals.
//   Never blocks a reading, never sends anything to the strap. The beat-bank card adds 'n older readings being re-made' while BeatBank v2 re-makes the bank (BeatBank.Summary).
// FILE VERSION 0.112.0 (5 Dec 2026): finishReading() adds the notes opcode_probe_reading (yes | no) and opcode_probe_reading_steps (InReadingProbe.writeNotes), one try of its own; no other change.
// FILE VERSION 0.109.0 (3 Dec 2026, X7): note contact_weak_s (X12 I6; the 'Contact weak' status line is in place but HELD off, Live500.WEAK_CONTACT_LINE). finishReading() takes the live counters and the strap verdict from Live500.snapFor(startMs) (the reading's own session, also after a reset in the middle of the page; note live_counts_from), notes strap_reason_mask and live_counts_rule, and the status card explains a result-2 verdict in words (StrapDecode.verdictWhy). The screen and the stop rules keep the 0.108 clean count (Live500.cleanBeats); the notes get every clean beat (cleanBeatsAll).
// FILE VERSION 0.108.1 (3 Dec 2026): update() returns when this tick stopped the reading (a contact-timed lead run, auto-stop or lift-stop) instead of writing "STOP \u00b7 m:ss" back over the engine's START ECG: on 3 Dec 00:04 both copies stopped the strap at 124 s but the page kept running, a STOP tap then STARTED a new reading and the two were saved as one. stopStep(): a STOP press while the strap is no longer recording ends the page (NewLookActivity.staleStop) instead of starting a reading.

// FILE VERSION 0.108.0 (2 Dec 2026): lead-run parts only. leadStop(seconds) now says whether it stopped (same toast, same stop reason 4); leadStopSay(text) is the same stop with LeadRun's own words (contact-timed
// run: "2:00 of contact recorded", the cap, no contact in the first minute). The lift-stop is not armed while a contact-timed lead run records (LeadRun.holdsLift): such a run waits for contact up to its cap.
// A reading that starts takes the "Full pulls" pill off the page (NewLookActivity.leadPullPillOff). The TRI-GO run rows say how long a run lasts and that the pulls are automatic (LeadCue.sheetLine).
// An ordinary reading (no lead run) is unchanged.
// 0.108.0 review: the graph keep-in-view scroll never pushes a visible cue pill (Lab S, guided or lead run) off the top of the page; the cue wins when there is no room for both (the graph's bottom then stays
// behind the bar, as in 0.106.0). A reading without a cue is not affected.
// FILE VERSION 0.107.0 (2 Dec 2026): a hand press on START while this copy is armed for a shared start does not start a reading (NewLookActivity.triManualPress: a toast, TRI_GO_MANUAL_IGNORED; the TRI-GO fire clicks the
// button from code and is not affected); the countdown pill and the cue pill take several lines (lead-run status of the other copies); a tap on the pill of a copy that watches a run opens its result; while a reading
// runs the pinned START / STOP bar has 10 dp above it instead of 30 dp, and the live ECG card (the 500 Hz card, or the 6 s strip of the live screen) is kept fully above the bar: on entering the reading and once a
// second the page scrolls by itself so the card's bottom is at least 8 dp above the bar, unless the page was touched in the last 6 s.
// 0.93.0 (26 Nov 2026): the live reading screen of mockup 07 (progress ring with the strap's verdict and first-HRV ticks, one tip card, heart rate / clean beats / strap HRV cards, the last 6 s strip) shows while a reading runs; the old status card, rings and 500 Hz graph card are kept and still update, hidden. Switch: Reading setup > Live screen while reading. Display only: START / STOP, commands, frames and files are untouched.
// 0.71.3 (20 Nov 2026): the posture tag is remembered for 45 minutes only (reading_tag_ms); an older tag is cleared at Start and the 0.39.0 auto-apply of the last tag no longer applies it (324.3)
// 0.69.0 (17 Nov 2026): Lab S runs force the live raw stream (command 126, pref ecg_liveraw_mode = 1) for the whole run and put the setting back afterwards (decode log 262: a run with it off gave no raw file); the QUICK TICKS runs (LabQuick) use it too.
// 0.61.0 (15 Nov 2026): BEFORE YOU START card in the ready state (strap link and whether calls can ring; the arm is a reminder, not a measurement; nothing blocks the start), a one-line verdict after a reading from the end rule (ReadingEnd: 60 s of best-quality seconds, 64 clean beats) with buzz and movement counts, a Take another reading pill, and phone-buzz / arm-movement bands on the replay (reading notes ring_episodes and motion_moving_times_s). Acquisition code is unchanged.
// 0.51.0 (10 Nov 2026): silent research notes after each reading (console catalogue, spectrum block, R17 / R16 and event 118 cross-checks, strap settings scan stats) and the Lab S scale lab (SimLabSheet), behind You > Settings > Research.

// FILE VERSION 0.104.0 (1 Dec 2026, review fixes): an ordinary reading clears a left-over lead run (LeadRun.clear in onRunning); a lead run's fixed end has its own stop reason 4 (note stop=lead, "Stopped at the end of the lead run"; 0 to 3 unchanged); after a lead run the home copy opens the result card first and "Cuff reading now?" comes from its dismiss (LeadRun.end); a guided run armed for a tap on START is stamped again when the cuff question has been answered.
// FILE VERSION 0.104.0 (1 Dec 2026): multi-lead: the pill "3-lead and 6-lead run" above START (LeadSheet.attach), leadStop() (LeadRun's fixed 2-minute end), leadBuzz(), LeadRun.begin / tick / end; a lead run has no auto-stop and no cuff minute (cuffExtra returns 0 while LeadRun.active()); its cuff question comes once in the tapped copy through leadStart > cuffThen > BpCapture.before, before triGo fixes the shared start time. Cuff: a cuff reading is offered BEFORE an ECG (a tap on START, a Lab test, the TRI-GO row and the lead runs, all on one rule: nothing logged in the last 10 minutes; BpCapture.before) and AFTER it (finishReading; BpCapture.after), with the notes bp_before / bp_after. Not for Lab S runs; not in a copy whose start came from another copy's TRI-GO. Switch cuff_offer (Settings); off = as 0.103.0.
// FILE VERSION 0.99.0 (28 Nov 2026): a free reading runs a minute longer while a cuff reading is owed for it (a cuff reading takes about a minute); the live title says so for the first 2.5 minutes. cuff_extra = false in labrador_ecg_control switches it off.
// FILE VERSION 0.98.0 (28 Nov 2026): the Lab's lead rows L4, L5 and L6 (chest site V1 to V6) and a cuff-reading check before every lead run (decode log 508). Earlier notes follow.
// FILE VERSION 0.43.4 (6 Nov 2026): the reading page rebuilt from the screenshot of the "Hi, Ame" page (HealthActivity): greeting + big title + LIVE chip, ONE status card like "Synced 17 min ago / Sync now" with a green pill, the same three rings
// (DailyViews.RingsView) with thin figures and caps labels, one plain sentence, caps-titled cards, a blue "More about this" link, the glow behind, the floating bottom bar. The rings are real measures, no countdown:
//   AT REST   the last reading: heart rate, HRV, grade.   RUNNING   live heart rate, noise in the QRS band, the strap's own check (its 0 to 100 %).   DONE   heart rate, strap HRV, noise.
// The status card is the latest reading with Send (rest), the signal light (running) or the strap verdict with Send (done). Lab: runs A-F as a checklist with ticks from reading_notes (LabTests), one tap starts a test.
// Every step is guarded: a failure is written to the page footer and the rest of the page still works (decode log 116.5).

import android.app.AlertDialog;
import android.app.Dialog;
import android.content.SharedPreferences;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;
import java.util.List;
import java.util.Locale;

final class EcgPage {
    static final String VERSION = "0.51.1-pro";
    /** 0.50.0: the notes, the Full pull manifest and build.gradle now give one version (the installed versionName; VERSION is the fallback). */
    private String appVer() { try { String v = a.getPackageManager().getPackageInfo(a.getPackageName(), 0).versionName; return v == null || v.isEmpty() ? VERSION : v; } catch (Throwable t) { return VERSION; } }
    static final int REST = 0, RUN = 1, DONE = 2;
    private static final int BLUE = HealthViews.BLUE, INK = HealthViews.INK, MUT = HealthViews.MUT, GREEN = HealthViews.GREEN, GOLD = HealthViews.GOLD, ROSE = HealthViews.ROSE, VIOLET = HealthViews.VIOLET, DARK = 0xFF05131E;

    private final NewLookActivity a;
    private final SharedPreferences pr;
    private final Handler h = new Handler(Looper.getMainLooper());
    private final GuidedRun guide = new GuidedRun();

    // views
    private LinearLayout colRef, bar, headerRow, statusCard, waveHost, detailsBody, resultDetails, liveCard, avgCard, nextCard, setupCard, cuePill, whyRow, holder;
    private TextView greetView, titleView, linkChip, stTitle, stSub, stPill, planView, noteView, sendNote, detailsHeader, resultBody, whyHint, strapLine, bandsView, avgText, nextText, nextPlain, setupVal, labVal, cueView, footer, nextBtn, targetBtn, countPill;
    private DailyViews.RingsView rings;
    // 0.93.0: the live reading screen (mockup 07)
    private LinearLayout live2StripCard; private long scrollTouchMs; private boolean armedTap;      // 0.107.0: the 6 s strip card of the live screen (kept above the bar), the last touch on the page's scroll, this touch on START is ignored (armed)
    private LinearLayout live2, live2TipCard; private LiveRingView live2Ring; private LiveStripView live2Strip; private TextView live2Link, live2Pill2, live2Legend, live2Hr, live2Beats, live2Hrv, live2TipIcon, live2TipT, live2TipB, ringHint;
    private double live2Lap; private long live2Sess = -1L, live2LinkMs; private int live2LinkLevel = -1, live2TipKind = -1; private String live2LegKey = "";
    private final float[] rFrac = new float[3];
    private final int[] rCol = { ROSE, BLUE, VIOLET };
    private final String[] rBig = { "--", "--", "--" }, rLab = { "HEART RATE", "STRAP HRV", "NOISE" }, rCap = { "", "", "" };
    private File latestFile; private long latestStart;
    private AvgBeatView avgView;
    private ProgressLine cueLine;
    private Button start;
    private LinearLayout waveCardRef;
    private LinearLayout bankCard; private TextView bankText, bankNote; private ProgressLine bankLine; private BankView bankView; private volatile boolean bankBusy; private static volatile BeatBank.Pooled bankPooled; private static volatile String bankSig = "";      // 0.45.0 (d): the personal beat bank card
    private LinearLayout preCard; private TextView preVerdict, preStrap, prePhone, preArm, verdictView, retakePill, replayMarksNote;      // 0.61.0: the pre-flight card, the verdict line and the retake pill, the note under the replay marks
    private LinearLayout replayCard; private ReplayView replayView; private volatile boolean replayLoading; private long replayFor = -1L;      // 0.44.0: replay of the finished reading
    private LinearLayout setupBody;
    private LinearLayout afeCard; private TextView afeText; private volatile long afeFor = -1L;      // 0.116.0 (N1): the sensor-chip banner of the reading that started at afeFor (seconds); -1 = none
    static final String AFE_BANNER = "The strap's sensor chip did not take its settings for this reading. Restart the strap (" + AfeHealth.FIX + "), then take the reading again.";      // 0.117.0: Restart strap sits at the top of Research and tests
    private final TextView[] rowValues = new TextView[9];
    // 0.117.0 (F6): the recording coach (CoachRules) behind the live tip card and the classic status line; one step a second from update()
    private final CoachRules coach = new CoachRules(); private int coachKind = CoachRules.NONE;
    // 0.117.0 (F5): the Done card: "Making your report", then Open report and Share PDF once the report file exists
    private LinearLayout doneCard, doneBtns; private TextView doneTitle, doneBody; private volatile File doneReport; private long doneFor = -1L;
    private LinearLayout labRow;      // 0.117.0 (F4): the Lab row of READING SETUP (Research mode only)
    static final String FAIL_SIMPLE = "Part of this page did not load; the rest works.";
    private ScrollView scrollRef;
    private boolean guidedThisRun, detailsOpen, readyCancelled;
    // 0.46.0: noise-adaptive display smoothing: the clean view (heavier smoothing between the beats, display only) switches on by itself after 6 s above 40 uV of 8-25 Hz noise and off again after 12 s below 30 uV; the recording is not changed
    private int noisyRun, calmRun, autoCleanSec, longNoisy; private boolean autoCleanOn, noisyPrompted;
    private static volatile double[] liveTpl; private static volatile int liveTplN; private static volatile String liveTplSig = "";      // 0.46.0: the personal median beat for the live detector's veto
    // 0.45.0 (n): STOP has no hold. A tap starts a 3 s "Stopping, tap to cancel" bar; tapping the bar cancels. Guided, timed and auto stops click the button directly.
    private LinearLayout stopBar; private TextView stopBarText; private ProgressLine stopLine; private boolean stopPending; private long stopT0, stopTapMs; private Runnable stopTick;
    private static final long STOP_DELAY_MS = 3000L;
    // 0.45.0 (b), (c): a free reading with auto-stop on ends when the fingers have been off for LIFT_STOP_S seconds once LIFT_MIN_CLEAN clean beats are in (and 60 s have passed); the auto-stop also waits for CLEAN_MIN clean beats (the two-half rhythm test needs 128); CLEAN_TARGET is the counter's goal (the beat bank).
    private static final int LIFT_STOP_S = 3, LIFT_MIN_CLEAN = 64, CLEAN_MIN = 128, CLEAN_TARGET = 300;
    private int cueCount, mode = REST, runStopSec, readyLeft;
    private android.speech.tts.TextToSpeech tts; private volatile boolean ttsOk;

    // state
    private boolean running, autoStopped;
    private long startMs, lastRestMs; private String cueLog = "", lastHr = "", nextId = "";
    private String endRuleUsed = "";
    private long cueUntil, standCueMs; private String lastCue = "";      // 0.54.0: standCueMs = when the "Stand up now" cue of run G fired
    private LiveMeasure.Out lastOut; private double[] lastBands;
    // was: private int stopReason;           // 0 by hand, 1 auto-stop, 2 guided run, 3 fingers lifted (0.45.0), 4 the fixed end of a lead run (0.104.0)      // 0.147.0 C2 (was)
    private int stopReason;           // 0 by hand, 1 auto-stop, 2 guided run, 3 fingers lifted (0.45.0), 4 the fixed end of a lead run (0.104.0), 5 Restart (0.147.0 C2)      // 0.147.0 C2
    private String failures = "";
    private double lastDur;

    EcgPage(NewLookActivity act) { a = act; pr = act.getSharedPreferences("labrador_ecg_control", android.content.Context.MODE_PRIVATE); }

    // ------------------------------------------------------------------ helpers (the same looks as HealthActivity)
    int dp(int v) { return a.dp(v); }
    /** Ring fraction of a heart rate: against the max heart rate of the Today page (default 167). */
    private float hrFrac(String hr) { try { int mx = HrProfile.maxHr(a); return Math.max(0f, Math.min(1f, Integer.parseInt(hr.trim()) / (float) Math.max(100, mx))); } catch (Throwable e) { return 0f; } }
    private static float clamp01(double v) { return Double.isNaN(v) ? 0f : (float) Math.max(0.0, Math.min(1.0, v)); }
    TextView t(String s, float sp, int color, int weight) {
        TextView x = new TextView(a); x.setText(s); x.setTextSize(sp); x.setTextColor(color); x.setTypeface(HealthViews.font(a, weight)); x.setIncludeFontPadding(false); return x;
    }
    TextView caps(String s) { TextView x = t(s, 11, MUT, 400); x.setLetterSpacing(0.16f); return x; }
    LinearLayout glass(int pad) {
        LinearLayout c = new LinearLayout(a); c.setOrientation(LinearLayout.VERTICAL); c.setBackground(HealthViews.glass(a, 22)); c.setPadding(dp(pad), dp(pad), dp(pad), dp(pad)); return c;
    }
    LinearLayout hrow() { LinearLayout r = new LinearLayout(a); r.setOrientation(LinearLayout.HORIZONTAL); r.setGravity(Gravity.CENTER_VERTICAL); return r; }
    private View spacer() { View v = new View(a); v.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f)); return v; }
    TextView chip(String s) {
        TextView x = t(s, 12, INK, 400); x.setGravity(Gravity.CENTER); x.setPadding(dp(13), dp(9), dp(13), dp(9));
        GradientDrawable g = new GradientDrawable(); g.setColor(0x0DFFFFFF); g.setCornerRadius(HealthViews.dp(a, 17)); g.setStroke(Math.max(1, dp(1)), 0x0FFFFFFF); x.setBackground(g); return x;
    }
    TextView pill(String s, int bg, int fg) {
        TextView x = t(s, 14, fg, 600); x.setGravity(Gravity.CENTER);
        GradientDrawable g = new GradientDrawable(); g.setColor(bg); g.setCornerRadius(HealthViews.dp(a, 22)); x.setBackground(g); return x;
    }
    LinearLayout.LayoutParams lp(int w, int hgt, int top) { LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, hgt); p.topMargin = dp(top); return p; }
    File dir() { return a.getExternalFilesDir(null); }
    private String pref(String k, String d) { return pr.getString(k, d); }

    // ------------------------------------------------------------------ 0.51.0: scale lab (Lab S) and the silent research notes
    private SimLabSheet sim; private boolean simRun, simAutoBefore = true; private int simLiveRawBefore = -1;      // 0.69.0: Lab S needs the live raw stream (command 126) for the WHOLE run: mode 1 is forced for the run and restored at its end
    static volatile EcgPage current; private boolean waitShown;      // 0.146.0 GLUE: the page built last (MainActivity's wait message, the battery's reading start); its wait message is on the cue pill
    boolean isRunning() { return running; }
    /** 0.104.0: the start of the reading on this page (LeadRun acts only for the reading it belongs to). */
    long readingStartMs() { return startMs; }
    /** A free reading for the scale lab: Auto-stop off for the run (restored at its end), no guided run, then START. */
    void startSimReading() {
        try {
            if (running) return;
            a.cancelAutoCountdown();      // 0.107.0 review fix: first, so a cancelled lead-run start puts its settings back BEFORE this run reads and forces live raw
            // was: simAutoBefore = pr.getBoolean("auto_stop", true); simRun = true;      // 0.155.0 LABUNDO (was)
            if (simRun) simUndo155(false); else { simLeft155 = false; simLeftover155(); } simAutoBefore = pr.getBoolean("auto_stop", true); simRun = true; pr.edit().putBoolean("sim_auto_before", simAutoBefore).apply();      // 0.155.0 LABUNDO
            // was: int lrNow = pr.getInt("ecg_liveraw_mode", 1); simLiveRawBefore = lrNow != 1 ? lrNow : -1;      // 0.155.0 LABUNDO (was)
            int lrNow = pr.getInt("ecg_liveraw_mode", 1); simLiveRawBefore = lrNow != 1 ? lrNow : -1; if (simLiveRawBefore >= 0) pr.edit().putInt("sim_lr_before", simLiveRawBefore).apply();      // 0.155.0 LABUNDO
            if (lrNow != 1) { pr.edit().putInt("ecg_liveraw_mode", 1).apply(); a.toast("Live raw 500 Hz set to On at start for this run; it goes back afterwards."); }
            pr.edit().putBoolean("auto_stop", false).putString("run_id", "").apply();
            readyCancelled = true; readyLeft = 0;
            // was: if (start != null && start.getText().toString().startsWith("START")) start.performClick(); else { simRun = false; pr.edit().putBoolean("auto_stop", simAutoBefore).apply(); simLiveRawRestore(); if (sim != null) sim.active = false; a.toast("The reading could not start."); }      // 0.155.0 LABUNDO (was)
            if (start != null && start.getText().toString().startsWith("START")) { start.performClick(); if (sim != null && sim.mode != BatteryRunner.MODE) h.postDelayed(simCheck155, 1500L); } else { simRun = false; pr.edit().putBoolean("auto_stop", simAutoBefore).remove("sim_auto_before").apply(); simLiveRawRestore(); if (sim != null) sim.active = false; a.toast("The reading could not start."); }      // 0.155.0 LABUNDO
        } catch (Throwable e) { fail("scale lab start", e); }
    }
    // was: private void simLiveRawRestore() { if (simLiveRawBefore >= 0) { pr.edit().putInt("ecg_liveraw_mode", simLiveRawBefore).apply(); simLiveRawBefore = -1; } }      // 0.155.0 LABUNDO (was)
    private void simLiveRawRestore() { if (simLiveRawBefore >= 0) { pr.edit().putInt("ecg_liveraw_mode", simLiveRawBefore).remove("sim_lr_before").apply(); simLiveRawBefore = -1; } }      // 0.155.0 LABUNDO
    // 0.155.0 LABUNDO begin
    /** A Lab start that never became a reading (strap not linked, the wait cancelled) is undone: before, the next reading of this copy was taken for the wire check and stopped at 25 s, and
     *  Auto-stop stayed off. sheet false = a new Lab start follows at once: its sheet stays active. */
    private void simUndo155(boolean sheet) { simRun = false; pr.edit().putBoolean("auto_stop", simAutoBefore).remove("sim_auto_before").apply(); simLiveRawRestore(); if (sheet && sim != null) sim.active = false; }
    private final Runnable simCheck155 = new Runnable() { @Override public void run() {
        try {
            if (!simRun || running || start == null || start.getText().toString().startsWith("STOP")) return;
            if (MainActivity.readingWaiting155()) { h.postDelayed(this, 1500L); return; }
            simUndo155(true); a.toast("The run did not start: the strap is not linked, or the start was cancelled.");
        } catch (Throwable e) { fail("scale lab check", e); }
    } };
    private boolean simLeft155;
    /** The app was closed during a Lab run: its forced settings go back once, when no reading runs. */
    private void simLeftover155() {
        if (simLeft155 || simRun) return; simLeft155 = true;
        if (pr.contains("sim_auto_before")) pr.edit().putBoolean("auto_stop", pr.getBoolean("sim_auto_before", true)).remove("sim_auto_before").apply();
        if (pr.contains("sim_lr_before")) pr.edit().putInt("ecg_liveraw_mode", pr.getInt("sim_lr_before", 1)).remove("sim_lr_before").apply();
    }
    // 0.155.0 LABUNDO end
    // 0.146.0 GLUE begin
    /** 0.146.0 (reading-waits-for-catch): MainActivity's wait message on the cue pill; null takes it away again (only when it is still ours). Main thread. */
    static void showWait(String text) {
        EcgPage p = current; if (p == null) return;
        try {
            if (text != null) { p.waitShown = true; p.simCue(text); }
            else if (p.waitShown) { p.waitShown = false; if (!p.running && p.readyLeft <= 0 && p.cuePill != null) p.cuePill.setVisibility(View.GONE); }
        } catch (Throwable ignored) { }
    }
    /** 0.146.0 (BatteryRunner.Host.startSimReading): one battery reading on THIS page's own scale-lab sheet (the instance update() ticks), made as the Lab S row makes it. */
    boolean batteryStart(EcgBattery.Step st, EcgDesigns.Design d, long planMs, boolean thisPhonePlays) {
        try { if (running) return false; if (sim == null) sim = new SimLabSheet(this, a); return sim.startBattery(st, d, planMs, thisPhonePlays); } catch (Throwable e) { fail("battery start", e); return false; }
    }
    // 0.146.0 GLUE end
    // 0.151.0 TESTLIST begin
    void labRun(char m) { try { if (running) return; initTts(); if (sim == null) sim = new SimLabSheet(this, a); sim.run151(m); } catch (Throwable e) { fail("scale lab run", e); } }
    // 0.151.0 TESTLIST end
    void simCue(String s) { try { if (cueView == null) return; cuePill.setVisibility(View.VISIBLE); fitLines(cueView, s, 15f, cueLines); cueView.setText(s); } catch (Throwable ignored) { } }
    /** 0.127.0: the held-level run's cue: the first line (READ 5 in 3 s) about twice the size of the second. */
    void simCueBig(String big, String small) {
        try {
            if (cueView == null) return; cuePill.setVisibility(View.VISIBLE); cueView.setMaxLines(6); cueView.setTextSize(15f);
            android.text.SpannableString sp = new android.text.SpannableString(big + "\n" + small); sp.setSpan(new android.text.style.RelativeSizeSpan(2.0f), 0, big.length(), 0); sp.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD), 0, big.length(), 0);
            cueView.setText(sp);
        } catch (Throwable ignored) { }
    }
    private int cueLines = 2;      // 0.107.0: the cue's own line count for one-line cues (leadBuzz raises it to 3)
    /** 0.107.0: a pill with several lines (a lead run's other copies) gets room for them and a slightly smaller type; a one-line text keeps the pill's own look. */
    private void fitLines(TextView v, String s, float sp, int one) {
        int n = 1; if (s != null) for (int i = 0; i < s.length(); i++) if (s.charAt(i) == '\n') n++;
        if (n <= 1) { v.setMaxLines(one); v.setTextSize(sp); }
        else if (n == 2) { v.setMaxLines(Math.max(one, 4)); v.setTextSize(sp); }      // two lines (the 5 s countdown, a two-strap run): the pill's own type, room for a wrapped line
        else { v.setMaxLines(Math.min(10, n * 2)); v.setTextSize(sp - 1.5f); }
    }

    /** After a reading, off the main thread: console catalogue notes, strap settings scan stats, the spectrum block, R17 / R16 and event 118 cross-checks. Notes only. */
    private void startResearchNotes(final long startSec, final File d, final double dur) {
        final android.content.Context ctx = a.getApplicationContext(); final long endMs = System.currentTimeMillis();
        Thread th = new Thread(new Runnable() { @Override public void run() {
            try {
                try { Thread.sleep(8000L); } catch (InterruptedException ignored) { }
                try { for (java.util.Map.Entry<String, String> e : ConsoleCatalog.endReading(d, startSec, System.currentTimeMillis()).entrySet()) ReadingNotes.put(d, startSec, e.getKey(), e.getValue()); } catch (Throwable ignored) { }
                afeCheck(ctx, d, startSec);      // 0.116.0 (N1): first look, so the banner comes while the result is on the screen
                try { long[] cs = StrapConfigScan.fileStats(d); if (cs != null) { ReadingNotes.put(d, startSec, "strap_cfg_keys", String.valueOf(cs[0])); ReadingNotes.put(d, startSec, "strap_cfg_flags", String.valueOf(cs[1])); ReadingNotes.put(d, startSec, "strap_cfg_scan_s", String.valueOf(cs[2])); } } catch (Throwable ignored) { }
                double[] meanFull = null; List<byte[]> f16keep = null; byte[] binKeep = null;
                try {
                    File bin = ProReportMaker.findBin(d, startSec);
                    if (bin != null && bin.length() < 80L * 1024 * 1024) {
                        byte[] b = java.nio.file.Files.readAllBytes(bin.toPath()); binKeep = b;
                        try {
                            f16keep = SpectrumBlock.r16(b); SpectrumBlock.Out so = SpectrumBlock.reading(f16keep);
                            for (java.util.Map.Entry<String, String> e : so.notes.entrySet()) ReadingNotes.put(d, startSec, e.getKey(), e.getValue());
                            if (so.psd != null) try (java.io.FileWriter w = new java.io.FileWriter(new File(d, "ecg_psd_" + startSec + ".csv"), false)) { w.write(SpectrumBlock.csv(so)); }
                        } catch (Throwable e) { ReadingNotes.put(d, startSec, "psd_skipped", "error_" + e.getClass().getSimpleName()); }
                        try { for (java.util.Map.Entry<String, String> e : CrossChecks.r17(b).entrySet()) ReadingNotes.put(d, startSec, e.getKey(), e.getValue()); } catch (Throwable ignored) { }      // 0.116.0: exact firmware chain (StrapR17), index alignment
                        try { for (java.util.Map.Entry<String, String> e : CrossChecks.startupNotes(f16keep).entrySet()) ReadingNotes.put(d, startSec, e.getKey(), e.getValue()); } catch (Throwable ignored) { }      // 0.116.0 (N4)
                        try { int[] pf = PackWatch.inFrames(ProAnalysis.frames(b)); ReadingNotes.put(d, startSec, "pack_live_frames", pf[0] + "/" + pf[1]); } catch (Throwable ignored) { }      // 0.53.6
                        try { ProAnalysis.Result pa = ProAnalysis.analyse(b); if (pa != null) { meanFull = pa.meanFull; for (java.util.Map.Entry<String, String> e : ProAnalysis.tags(pa).entrySet()) ReadingNotes.put(d, startSec, e.getKey(), e.getValue()); } } catch (Throwable ignored) { }      // 0.116.0 (N6, builder P): pro_pole_hz, pro_inverted
                    } else ReadingNotes.put(d, startSec, "psd_skipped", "no_live_raw_file");
                } catch (Throwable ignored) { }
                for (int i = 0; i < 40; i++) {                                     // event 118 comes about 5 s after the reading, stored by the next pull
                    List<StrapEvents.Raw> ev = StrapEvents.raw(ctx, 118, startSec - 20, startSec + (long) dur + 150, 5);
                    byte[] own118 = ev.isEmpty() ? null : CrossChecks.own118(ev, startSec + (long) dur);      // 0.74.0: the reading's own event, not the last one in the window
                    if (own118 != null) {
                        for (java.util.Map.Entry<String, String> e : CrossChecks.ev118(own118, meanFull).entrySet()) ReadingNotes.put(d, startSec, e.getKey(), e.getValue());
                        try { if (f16keep != null) for (java.util.Map.Entry<String, String> e : CrossChecks.ev118Window(own118, f16keep).entrySet()) ReadingNotes.put(d, startSec, e.getKey(), e.getValue()); } catch (Throwable ignored) { }      // 0.51.1
                        break;
                    }
                    try { Thread.sleep(5000L); } catch (InterruptedException ignored) { }
                }
                long wait = endMs + 160000L - System.currentTimeMillis(); if (wait > 0) try { Thread.sleep(wait); } catch (InterruptedException ignored) { }
                try { for (java.util.Map.Entry<String, String> e : ConsoleCatalog.endReading(d, startSec, System.currentTimeMillis()).entrySet()) ReadingNotes.put(d, startSec, e.getKey(), e.getValue()); } catch (Throwable ignored) { }      // the console window closes 150 s after the stop
                afeCheck(ctx, d, startSec);      // 0.116.0 (N1): the whole console window of this reading
                try {      // 0.116.0 (N5): one R16 integrity note (live copy, the stored copy the history pull has brought by now, CRC, counter gaps, short frames, R17 rebuilt from R16)
                    if (binKeep != null) {
                        List<byte[]> l16 = new java.util.ArrayList<>(), l17 = new java.util.ArrayList<>();
                        for (byte[] f : ProAnalysis.frames(binKeep)) { if (!ProAnalysis.crcOk(f)) continue; if (f.length == 1584) l16.add(f); else if (f.length == 240) l17.add(f); }
                        List<byte[]> st16 = null;
                        if (!l16.isEmpty()) { double t0 = ProAnalysis.u32(l16.get(0), 15), t1 = ProAnalysis.u32(l16.get(l16.size() - 1), 15); st16 = ReadingFrames.collect(d, t0, t1).r16; }
                        String iv = CrossChecks.integrity(binKeep, l16, l17, st16);
                        if (iv != null) ReadingNotes.put(d, startSec, CrossChecks.INTEGRITY_KEY, iv);
                    }
                } catch (Throwable ignored) { }
                try { BaselineStore.refresh(ctx, d, startSec); } catch (Throwable ignored) { }      // 0.117.0 (F1, B1): "your usual" re-reads this reading's notes (afe_health, pro_pole_hz); worker thread
            } catch (Throwable ignored) { }
        } }, "research-notes");
        th.setPriority(Thread.MIN_PRIORITY); th.start();
    }

    /** 0.116.0 (N1): the sensor-chip check (AfeHealth) on the console capture of yesterday and today; worker thread only. Writes the afe_health note, keeps the state for the
     *  Home banner (AfeHealthPrefs) and shows this page's banner when the chip is not taking its settings. Reads files only: never blocks a reading, never sends anything. */
    private void afeCheck(final android.content.Context ctx, File d, final long startSec) {
        try {
            AfeHealth.Result ah = AfeHealth.analyseHex(AfeHealth.readHexFiles(d, 6000000L, AfeHealth.days(System.currentTimeMillis())));
            ReadingNotes.put(d, startSec, AfeHealth.NOTE_KEY, ah.note());
            try { AfeHealthPrefs.save(ctx, ah); } catch (Throwable ignored) { }
            final boolean bad = ah.state == AfeHealth.State.AFE_NOT_APPLYING;
            h.post(new Runnable() { @Override public void run() { try {
                if (running || startMs / 1000L != startSec) return;      // a newer reading owns the page
                afeFor = bad ? startSec : -1L; showAfe();
            } catch (Throwable ignored) { } } });
        } catch (Throwable ignored) { }
        try { afeWatchNote147(ctx, d, startSec); } catch (Throwable ignored) { }      // 0.147.0 N6: taken while AfeWatch is flagged -> afe_health AFE_NOT_APPLYING (out of Baseline / Trends)
    }
    // 0.147.0 N6 begin
    /** 0.147.0 N6: a reading taken while AfeWatch is flagged (prefs afe_watch; no Restart strap after the flag) gets the afe_health note 'AFE_NOT_APPLYING source=afe_watch ...' after the
     *  console check's own note (the newest note wins), unless that one already says AFE_NOT_APPLYING. Baseline / Trends then leave the reading out. Worker thread; notes only. */
    static void afeWatchNote147(android.content.Context ctx, File d, long startSec) {
        String cur = ReadingNotes.forReading(d, startSec).get(AfeHealth.NOTE_KEY);
        if (cur != null && cur.startsWith(AfeWatch.NOTE_PREFIX)) return;
        AfeWatch.State st = AfeWatch.State.decode(ctx.getSharedPreferences(AfeWatch.PREFS, android.content.Context.MODE_PRIVATE).getString("state", ""));
        String n = AfeWatch.readingNote(st, ctx.getSharedPreferences(AfeHealthPrefs.P, android.content.Context.MODE_PRIVATE).getLong("restart_ms", 0L), startSec);
        if (n != null) ReadingNotes.put(d, startSec, AfeHealth.NOTE_KEY, n);
    }
    // 0.147.0 N6 end
    private void showAfe() {
        if (afeCard == null) return;
        boolean on = !running && afeFor > 0 && afeFor == startMs / 1000L;
        if (on) afeText.setText(AFE_BANNER);
        afeCard.setVisibility(on ? View.VISIBLE : View.GONE);
    }

    void fail(String step, Throwable e) {
        failures += (failures.isEmpty() ? "" : "; ") + step + ": " + e.getClass().getSimpleName();
        try { pr.edit().putString("page_fail", failures).apply(); } catch (Throwable ignored) { }
        if (footer != null) { footer.setText(failText()); footer.setVisibility(View.VISIBLE); }
    }
    /** 0.117.0 (F4): the raw step and exception names only in Research mode. */
    private String failText() { return UxKit.research(a) ? "Page note: " + failures + " (the rest works)" : FAIL_SIMPLE; }

    /** MainActivity's font pass must not flatten the weights of this page. */
    boolean skipFont(View v) { return v == colRef || v == bar; }

    // ------------------------------------------------------------------ build
    /** Called once from NewLookActivity.styleEcgColumn. The old rows are hidden; the live graph and the START / STOP button are reused. */
    void build(FrameLayout container, LinearLayout col, View top, TextView status, TextView verdict, LinearLayout waveCard, LinearLayout stats, Button startBtn) {
        current = this;      // 0.146.0 GLUE
        start = startBtn; waveCardRef = waveCard; colRef = col;
        if (!MainActivity.readingRunning() && !MainActivity.readingWaiting155()) simLeftover155();      // 0.155.0 LABUNDO
        // 0.45.0 (n): while a reading runs a tap on STOP does not stop at once: it starts a 3 s "Stopping, tap to cancel" bar (a thumb brushing the button while scrolling stopped the 22:00 reading on 5 Nov; the 1 s hold of 0.42.3 is gone). Timed, guided and auto stops click the button directly.
        start.setOnTouchListener(new View.OnTouchListener() { @Override public boolean onTouch(final View v, MotionEvent e) {
            if (!start.getText().toString().startsWith("STOP")) {      // 0.104.0: a tap on START asks for a cuff reading first when none was logged in the last 10 minutes; otherwise (and with the switch off) the tap is the plain click it always was. Timed and shared starts click the button directly and are never asked.
                int a0 = e.getActionMasked();
                if (a0 == MotionEvent.ACTION_DOWN) armedTap = a.triArmedNow();      // 0.107.0: armed for a shared start: a hand press starts nothing (the shared start clicks the button from code, not through this listener)
                if (armedTap) {
                    if (a0 == MotionEvent.ACTION_DOWN) { v.setPressed(true); return true; }
                    if (a0 == MotionEvent.ACTION_UP || a0 == MotionEvent.ACTION_CANCEL) {
                        v.setPressed(false); armedTap = false;
                        if (a0 == MotionEvent.ACTION_UP && e.getX() >= 0 && e.getX() <= v.getWidth() && e.getY() >= 0 && e.getY() <= v.getHeight()) a.triManualPress();
                    }
                    return true;
                }
                if (a0 == MotionEvent.ACTION_DOWN) cuffTap = cuffDue();
                if (!cuffTap) return false;
                if (a0 == MotionEvent.ACTION_DOWN) { v.setPressed(true); return true; }
                if (a0 == MotionEvent.ACTION_UP || a0 == MotionEvent.ACTION_CANCEL) {
                    v.setPressed(false); cuffTap = false;
                    boolean in0 = e.getX() >= 0 && e.getX() <= v.getWidth() && e.getY() >= 0 && e.getY() <= v.getHeight();
                    if (a0 == MotionEvent.ACTION_UP && in0) {
                        final String armed = pr.getLong("run_armed_ms", 0L) + 90000L >= System.currentTimeMillis() ? pref("run_id", "") : "";      // 0.104.0: a guided run armed for this tap (the Stand test with the countdown off)
                        BpCapture.before(a, new Runnable() { @Override public void run() {
                            if (start == null || start.getText().toString().startsWith("STOP")) return;
                            if (!armed.isEmpty()) pr.edit().putString("run_id", armed).putLong("run_armed_ms", System.currentTimeMillis()).apply();      // 0.104.0: the cuff dialog must not use up the arming window
                            start.performClick();
                        } });
                    }
                }
                return true;
            }
            int act = e.getActionMasked();
            if (act == MotionEvent.ACTION_DOWN) { v.setPressed(true); return true; }
            if (act == MotionEvent.ACTION_UP || act == MotionEvent.ACTION_CANCEL) {
                v.setPressed(false);
                boolean inside = e.getX() >= 0 && e.getX() <= v.getWidth() && e.getY() >= 0 && e.getY() <= v.getHeight();      // a drag that ends outside the button is a scroll, not a tap
                if (act == MotionEvent.ACTION_UP && inside && !stopPending) beginStop();
            }
            return true;
        } });
        try {      // 0.107.0: the screen reader's click on START is guarded the same way
            start.setAccessibilityDelegate(new View.AccessibilityDelegate() { @Override public boolean performAccessibilityAction(View host, int action, android.os.Bundle args) {
                try { if (action == android.view.accessibility.AccessibilityNodeInfo.ACTION_CLICK && !start.getText().toString().startsWith("STOP") && a.triArmedNow()) { a.triManualPress(); return true; } } catch (Throwable ignored) { }
                return super.performAccessibilityAction(host, action, args);
            } });
        } catch (Throwable ignored) { }
        try { if (col.getParent() instanceof ScrollView) scrollRef = (ScrollView) col.getParent(); } catch (Throwable ignored) { }
        try { if (scrollRef != null) scrollRef.setOnTouchListener(new View.OnTouchListener() { @Override public boolean onTouch(View v, MotionEvent e) { scrollTouchMs = android.os.SystemClock.uptimeMillis(); return false; } }); } catch (Throwable ignored) { }      // 0.107.0: the page keeps the graph in view only when the user has not scrolled lately
        applyDisplayPrefs();
        try { if (pr.getLong("run_armed_ms", 0L) + 90000L < System.currentTimeMillis()) pr.edit().putString("run_id", "").apply(); } catch (Throwable ignored) { }      // a test selected in 0.42.x must never start a normal reading
        // the START / STOP button goes into a pinned bar that floats on a fade, like the bottom bar of the Home pages
        try {
            if (startBtn.getParent() != null) ((ViewGroup) startBtn.getParent()).removeView(startBtn);
            start.setAllCaps(false); start.setTextSize(17); start.setTypeface(HealthViews.font(a, 600)); start.setTextColor(DARK);
            bar = new LinearLayout(a); bar.setOrientation(LinearLayout.VERTICAL); bar.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[] { 0x0007090C, 0xF007090C, 0xFF07090C })); bar.setPadding(dp(18), dp(30), dp(18), dp(18));
            stopBar = new LinearLayout(a); stopBar.setOrientation(LinearLayout.VERTICAL); stopBar.setBackground(HealthViews.glass(a, 18)); stopBar.setPadding(dp(16), dp(10), dp(16), dp(10)); stopBar.setVisibility(View.GONE);
            stopBarText = t("Stopping, tap to cancel", 15, INK, 500); stopBarText.setGravity(Gravity.CENTER); stopBar.addView(stopBarText, new LinearLayout.LayoutParams(-1, -2));
            stopLine = new ProgressLine(a, GOLD, 0x33FFFFFF); LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, dp(3)); slp.topMargin = dp(8); stopBar.addView(stopLine, slp);
            stopBar.setOnClickListener(v -> cancelStop(true));
            LinearLayout.LayoutParams sbp = new LinearLayout.LayoutParams(-1, -2); sbp.bottomMargin = dp(10); bar.addView(stopBar, sbp);
            bar.addView(startBtn, new LinearLayout.LayoutParams(-1, dp(58)));
            container.addView(bar, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
        } catch (Throwable e) { fail("pinned bar", e); }
        // the glow of the Home pages behind the page; every old row hidden; the live graph taken out to be reused
        try { container.addView(new HealthActivity.GlowBg(a), 0, new FrameLayout.LayoutParams(-1, -1)); } catch (Throwable e) { fail("glow", e); }
        try {
            if (waveCard.getParent() instanceof ViewGroup) ((ViewGroup) waveCard.getParent()).removeView(waveCard);
            for (int i = 0; i < col.getChildCount(); i++) col.getChildAt(i).setVisibility(View.GONE);
            col.setPadding(dp(18), dp(40), dp(18), dp(130));
        } catch (Throwable e) { fail("old rows", e); }
        holder = new LinearLayout(a); holder.setOrientation(LinearLayout.VERTICAL); holder.setVisibility(View.GONE);
        col.addView(holder, new LinearLayout.LayoutParams(-1, -2));
        a.readingTag = pref("reading_tag", a.readingTag); a.positionTag = pref("position_tag", a.positionTag);
        if (!a.readingTag.isEmpty() && System.currentTimeMillis() - pr.getLong("reading_tag_ms", 0L) > NewLookActivity.TAG_FRESH_MS) { a.readingTag = ""; pr.edit().putString("reading_tag", "").apply(); }      // 0.71.3: an old posture tag is not shown as if it applied now
        try { buildHeader(col); } catch (Throwable e) { fail("header", e); }
        try { leadCard = LeadPage.card(a, this); if (leadCard != null) col.addView(leadCard, lp(-1, -2, 14)); } catch (Throwable e) { fail("lead runs card", e); }      // 0.123.0 (LEADUX): the Lead runs card at the top
        try { buildStatus(col); } catch (Throwable e) { fail("status card", e); }
        try { buildRings(col); } catch (Throwable e) { fail("rings", e); }
        try { buildLive2(col); } catch (Throwable e) { fail("live screen", e); }      // 0.93.0
        try { buildRunning(col, waveCard); } catch (Throwable e) { fail("live trace", e); }
        try { buildDetails(col); } catch (Throwable e) { fail("details", e); }
        try { buildCards(col); } catch (Throwable e) { fail("next test and setup", e); }
        try { leadPill = LeadSheet.attach(this, a, bar, start, col); if (leadPill != null && !UxKit.research(a)) leadPill.setVisibility(View.GONE); } catch (Throwable e) { fail("lead run pill", e); }      // 0.104.0; 0.117.0: shown in Research mode only (applyMode)
        try {
            footer = t("", 11, GOLD, 400); footer.setGravity(Gravity.CENTER); footer.setVisibility(View.GONE);
            col.addView(footer, lp(-1, -2, 12));
            String old = pr.getString("page_fail", ""); if (!failures.isEmpty()) { footer.setText(failText()); footer.setVisibility(View.VISIBLE); }
            else if (!old.isEmpty()) pr.edit().remove("page_fail").apply();
        } catch (Throwable e) { /* cosmetic */ }
        applyMode(REST);
    }

    /** Called at the end of NewLookActivity.styleEcgColumn: the old Markers, Packets and Research rows move under "More about this"; the old "preparing" line is dropped. */
    void finishLayout(View... extras) {
        try {
            for (View v : extras) {
                if (v == null) continue;
                ViewGroup.LayoutParams old = v.getLayoutParams();
                if (v.getParent() instanceof ViewGroup) ((ViewGroup) v.getParent()).removeView(v);
                boolean drop = v instanceof TextView && ((TextView) v).getText().toString().startsWith("Preparing your report");
                if (drop || detailsBody == null) { holder.addView(v); continue; }
                if (old instanceof LinearLayout.LayoutParams) detailsBody.addView(v, old); else detailsBody.addView(v, lp(-1, -2, 6));
            }
        } catch (Throwable e) { fail("details rows", e); }
    }

    private void buildHeader(LinearLayout col) {
        headerRow = hrow(); headerRow.setGravity(Gravity.TOP);
        TextView back = t("\u2039", 28, INK, 300); back.setGravity(Gravity.CENTER); back.setBackground(HealthViews.glass(a, 20)); back.setContentDescription("Back");
        back.setOnClickListener(v -> { if (!running) a.onBackPressed(); else a.toast("A reading is running. Tap STOP to end it."); });
        HealthActivity.asButton(back);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(dp(48), dp(48)); bp.rightMargin = dp(12); headerRow.addView(back, bp);      // 0.117.0 (F9): 48 dp (was 40)
        LinearLayout l = new LinearLayout(a); l.setOrientation(LinearLayout.VERTICAL);
        greetView = t("", 13, MUT, 400); titleView = t("", 28, INK, 400); titleView.setPadding(0, dp(6), 0, 0);
        l.addView(greetView); l.addView(titleView);
        headerRow.addView(l, new LinearLayout.LayoutParams(0, -2, 1f));
        linkChip = chip(""); headerRow.addView(linkChip);
        col.addView(headerRow, new LinearLayout.LayoutParams(-1, -2));
        updateLink();
    }

    private void updateLink() {
        try {
            if (linkChip == null) return;
            LinkState.Info li = MainActivity.linkState(a);
            linkChip.setText("\u25CF  " + li.chip); linkChip.setTextColor(li.level == LinkState.GOOD ? GREEN : li.level == LinkState.WARN ? GOLD : ROSE);
        } catch (Throwable ignored) { }
        refreshPreflight();
    }

    /** 0.61.0: the card above READING SETUP. It states only what the phone can know before the start: the strap link and whether calls can ring. The arm and strap fit are a reminder, not a measurement. */
    private void refreshPreflight() {
        try {
            if (preCard == null) return;
            boolean rest = mode == REST;
            preCard.setVisibility(rest ? View.VISIBLE : View.GONE);
            if (!rest) return;
            LinkState.Info li = MainActivity.linkState(a);
            preStrap.setText("\u25CF  " + (li.level == LinkState.GOOD ? "Strap linked" : li.title + (li.level == LinkState.BAD ? ": a reading cannot start" : "")));
            preStrap.setTextColor(li.level == LinkState.GOOD ? GREEN : li.level == LinkState.WARN ? GOLD : ROSE);
            int f = 1;
            try { android.app.NotificationManager nm = (android.app.NotificationManager) a.getSystemService(android.content.Context.NOTIFICATION_SERVICE); if (nm != null) f = nm.getCurrentInterruptionFilter(); } catch (Throwable ignored) { }
            boolean wanted = QuietPhone.wanted(pr), granted = QuietPhone.granted(a);
            boolean quiet; int col; String txt;
            if (f == 3 || f == 4) { quiet = true; col = GREEN; txt = "Do Not Disturb is on: calls will not ring."; }
            else if (f == 2) { quiet = false; col = GOLD; txt = "Do Not Disturb is on for priority only: calls from allowed contacts can still ring."; }
            else if (wanted && granted) { quiet = true; col = GREEN; txt = "Quiet mode will switch Do Not Disturb on when the reading starts."; }
            else if (wanted) { quiet = false; col = GOLD; txt = "Quiet mode is on but has no access, so calls will ring."; }
            else { quiet = false; col = GOLD; txt = "Calls and notifications can ring. A ring near the strap can add steps to the trace; turn on Do Not Disturb first."; }
            prePhone.setText("\u25CF  " + txt); prePhone.setTextColor(col);
            preArm.setText("Not measured before the start: forearm on a table, fingers flat on the clasp, strap snug.");
            boolean ready = li.level == LinkState.GOOD && quiet;
            preVerdict.setText(li.level == LinkState.BAD ? "Not ready" : ready ? "Ready" : "Check first");
            preVerdict.setTextColor(li.level == LinkState.BAD ? ROSE : ready ? GREEN : GOLD);
        } catch (Throwable e) { fail("pre-flight", e); }
    }

    /** The "Synced 17 min ago / Sync now" card of the Home page, reused for the three states. */
    private void buildStatus(LinearLayout col) {
        statusCard = glass(12);
        LinearLayout r = hrow();
        LinearLayout left = new LinearLayout(a); left.setOrientation(LinearLayout.VERTICAL);
        stTitle = t("", 14, INK, 600); stTitle.setLineSpacing(0, 1.15f); stSub = t("", 11, MUT, 400); stSub.setLineSpacing(0, 1.15f);
        left.addView(stTitle); left.addView(stSub, lp(-2, -2, 2));
        r.addView(left, new LinearLayout.LayoutParams(0, -2, 1f));
        stPill = HeartGraph.pill(a, "Send", 0x1A2EE6A8, 0xFF2EE6A8); tap48(stPill);
        LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(-2, -2); pp.leftMargin = dp(10); r.addView(stPill, pp);
        statusCard.addView(r, new LinearLayout.LayoutParams(-1, -2));
        sendNote = t("", 11, MUT, 400); sendNote.setLineSpacing(0, 1.2f); sendNote.setVisibility(View.GONE); statusCard.addView(sendNote, lp(-1, -2, 8));
        col.addView(statusCard, lp(-1, -2, 14));
        doneCard = glass(14); doneCard.setVisibility(View.GONE);      // 0.117.0 (F5): the report of the reading that just ended, one tap away
        doneTitle = t(Labels.PREPARING_T, 15, INK, 600); doneCard.addView(doneTitle);
        doneBody = t(Labels.PREPARING_B, 12, MUT, 400); doneBody.setLineSpacing(0, 1.2f); doneCard.addView(doneBody, lp(-1, -2, 4));
        doneBtns = hrow(); doneBtns.setVisibility(View.GONE);
        TextView openB = HeartGraph.pill(a, "Open report", 0x1A2FA8F0, BLUE); tap48(openB);
        openB.setOnClickListener(v -> { try { File f = doneReport; if (f != null) a.openReport(f); } catch (Throwable e) { fail("open report", e); } });
        TextView shareB = HeartGraph.pill(a, "Share PDF", 0x1A2EE6A8, 0xFF2EE6A8); tap48(shareB);
        shareB.setOnClickListener(v -> { try { File f = doneReport; if (f != null) ReadingPdf.make(a, f, true); } catch (Throwable e) { fail("share PDF", e); } });
        LinearLayout.LayoutParams ob = new LinearLayout.LayoutParams(0, -2, 1f); ob.rightMargin = dp(8); doneBtns.addView(openB, ob);
        doneBtns.addView(shareB, new LinearLayout.LayoutParams(0, -2, 1f));
        doneCard.addView(doneBtns, lp(-1, -2, 10));
        col.addView(doneCard, lp(-1, -2, 10));
        afeCard = glass(14); afeCard.setVisibility(View.GONE);      // 0.116.0 (N1): the sensor-chip banner after a reading (plain words; never blocks anything)
        afeCard.addView(caps("STRAP SENSOR CHIP"));
        afeText = t(AFE_BANNER, 14, ROSE, 400); afeText.setLineSpacing(0, 1.25f); afeCard.addView(afeText, lp(-1, -2, 8));
        col.addView(afeCard, lp(-1, -2, 10));
        // the 5 s auto-start countdown, shown inside the page
        countPill = pill("", BLUE, DARK); countPill.setTextSize(14); countPill.setMaxLines(2); countPill.setPadding(dp(18), dp(10), dp(18), dp(10)); countPill.setVisibility(View.GONE);
        countPill.setOnClickListener(v -> { if (a.triPillTap()) return; a.cancelAutoCountdown(); a.toast("Not starting by itself. Press START ECG when you are ready."); });      // 0.107.0: a copy watching a run opens the result
        col.addView(countPill, lp(-1, -2, 10));
        // the cue pill of a guided test: one slim line
        cuePill = new LinearLayout(a); cuePill.setOrientation(LinearLayout.VERTICAL); cuePill.setVisibility(View.GONE);
        cueView = pill("", BLUE, DARK); cueView.setTextSize(15); cueView.setMaxLines(2); cueView.setPadding(dp(18), dp(10), dp(18), dp(10)); cueView.setMinHeight(dp(56));
        cueView.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_ASSERTIVE);
        cuePill.addView(cueView, new LinearLayout.LayoutParams(-1, -2));
        cueLine = new ProgressLine(a, BLUE, 0x22FFFFFF); cuePill.addView(cueLine, lp(-1, dp(3), 6));
        // was: cuePill.setOnClickListener(v -> { if (!running && readyLeft > 0) { readyCancelled = true; pr.edit().putString("run_id", "").apply(); cuePill.setVisibility(View.GONE); a.toast("Test cancelled"); } });      // 0.146.0 GLUE (was)
        cuePill.setOnClickListener(v -> { if (MainActivity.readingWaitCancel()) { a.toast("Reading start cancelled"); return; } if (!running && readyLeft > 0) { readyCancelled = true; pr.edit().putString("run_id", "").apply(); cuePill.setVisibility(View.GONE); a.toast("Test cancelled"); } });      // 0.146.0 GLUE: a tap first cancels a reading start that waits for a strap capture
        col.addView(cuePill, lp(-1, -2, 10));
    }

    /** The three rings of the Home page: the same view, real measures. */
    private void buildRings(LinearLayout col) {
        rings = new DailyViews.RingsView(a, rFrac, rCol, rBig, rLab, rCap);
        final android.view.GestureDetector ringTap = new android.view.GestureDetector(a, new android.view.GestureDetector.SimpleOnGestureListener() {      // 0.53.7: tap a ring for its graphs (RingDetail)
            @Override public boolean onSingleTapUp(MotionEvent e) { return true; }
        });
        rings.setClickable(true);
        rings.setOnTouchListener(new View.OnTouchListener() {
            @Override public boolean onTouch(View v, MotionEvent e) {
                if (ringTap.onTouchEvent(e) && e.getAction() == MotionEvent.ACTION_UP) openRingDetail(Math.max(0, Math.min(2, (int) (e.getX() / (v.getWidth() / 3f)))));
                return false;
            }
        });
        col.addView(rings, lp(-1, dp(196), 12));
        ringHint = t("Tap Heart rate, HRV or the third ring for graphs by time of day.", 11, MUT, 400); ringHint.setGravity(Gravity.CENTER_HORIZONTAL);
        col.addView(ringHint, lp(-1, -2, 0));
        planView = t("", 14, INK, 400); planView.setLineSpacing(0, 1.25f);
        col.addView(planView, lp(-2, -2, 8));
        verdictView = t("", 14, INK, 400); verdictView.setLineSpacing(0, 1.25f); verdictView.setVisibility(View.GONE); col.addView(verdictView, lp(-2, -2, 8));      // 0.61.0: one line after a reading, and a way back to the ready screen
        retakePill = HeartGraph.pill(a, "Take another reading", 0x1A2FA8F0, BLUE); retakePill.setVisibility(View.GONE); tap48(retakePill);
        retakePill.setOnClickListener(v -> { try { if (!running) { detailsOpen = false; applyMode(REST); } } catch (Throwable e) { fail("retake", e); } });
        col.addView(retakePill, lp(-2, -2, 10));
        noteView = t("Research only: not a diagnosis. The strap's own check and your report show how reliable each reading was.", 11, MUT, 400); noteView.setLineSpacing(0, 1.2f);
        col.addView(noteView, lp(-2, -2, 6));
    }

    /** 0.53.7: the sheet behind a ring: 0 heart rate by time of day, 1 HRV by time of day, 2 reading quality. The numbers are read off the main thread; not while a reading runs. */
    private void openRingDetail(final int ring) {
        try {
            if (running) { a.toast("Details open after the reading ends."); return; }
            final String[] titles = { "Heart rate through the day", "HRV through the day", "Reading quality" };
            final LinearLayout box = new LinearLayout(a); box.setOrientation(LinearLayout.VERTICAL);
            box.addView(t(ring == 1 ? "Reading your beat intervals (the first time can take up to a minute)..." : "Reading the last 14 days...", 13, MUT, 400));
            final Dialog d = sheet(titles[ring], box); d.show();
            Thread th = new Thread(new Runnable() { @Override public void run() {
                try {
                    final RingDetail.Data data = RingDetail.load(a, a.loadReports(), a.getExternalFilesDir(null));
                    a.runOnUiThread(new Runnable() { @Override public void run() {
                        try { if (!d.isShowing()) return; box.removeAllViews(); box.addView(ring == 0 ? RingDetail.hrView(a, data) : ring == 1 ? RingDetail.hrvView(a, data) : RingDetail.qualityView(a, data)); } catch (Throwable e) { fail("ring detail", e); }
                        try { if (d.isShowing()) addMeaning(box, ring); } catch (Throwable ignored) { }      // 0.117.0 (F3): what the number means (MetricMeaning), folded
                    } });
                } catch (Throwable e) { final Throwable ee = e; try { a.runOnUiThread(new Runnable() { @Override public void run() { fail("ring detail", ee); } }); } catch (Throwable ignored) { } }
            } });
            th.setDaemon(true); th.start();
        } catch (Throwable e) { fail("ring detail", e); }
    }

    /** 0.117.0 (F9): a pill or chip used as a button: 48 dp tall at least, centred, spoken as a button. */
    private void tap48(TextView v) { try { v.setMinHeight(dp(48)); v.setGravity(Gravity.CENTER); HealthActivity.asButton(v); } catch (Throwable ignored) { } }

    /** 0.117.0 (F5): the saved report of the reading that started at startSec (its name carries the live file's start, a second or two later), or null. Checks 36 names, no listing. */
    static File reportFor(File dir, long startSec) {
        if (dir == null || startSec <= 0) return null;
        for (long u = startSec - 5; u <= startSec + 30; u++) { File f = new File(dir, "ecg_report_" + u + ".html"); if (f.isFile() && f.length() > 0) return f; }
        return null;
    }
    /** 0.117.0 (F5): NewLookActivity saw a new report file: when it is this reading's, the Done card offers it. */
    void reportReady(File f) {
        try {
            if (f == null || mode != DONE || running) return;
            long u = ProReportMaker.unixOf(f), st = startMs / 1000L;
            if (u >= st - 5 && u <= st + 30) { doneReport = f; showDone(); }
        } catch (Throwable ignored) { }
    }
    private void showDone() {
        if (doneCard == null) return;
        boolean on = mode == DONE && !running;
        doneCard.setVisibility(on ? View.VISIBLE : View.GONE);
        if (!on) return;
        File f = doneReport;
        doneTitle.setText(f != null ? "Your report is ready" : Labels.PREPARING_T);
        doneBody.setVisibility(f != null ? View.GONE : View.VISIBLE);
        doneBtns.setVisibility(f != null ? View.VISIBLE : View.GONE);
    }

    private void setRing(int i, float f, int col, String big, String lab, String cap) { rFrac[i] = f; rCol[i] = col; rBig[i] = big; rLab[i] = lab; rCap[i] = cap; }
    private void drawRings() {
        if (rings == null) return;
        rings.invalidate();
        try { rings.setContentDescription(ringsSay(rLab, rBig) + " Tap a ring for graphs by time of day."); } catch (Throwable ignored) { }      // 0.117.0 (F9)
    }
    /** 0.117.0 (F9, TalkBack): "Heart rate 66 bpm. HRV 14 ms. Reading quality A, excellent." from the three rings as shown. Pure. */
    static String ringsSay(String[] lab, String[] big) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < 3 && i < lab.length && i < big.length; i++) {
            String v = big[i] == null || big[i].isEmpty() || "--".equals(big[i]) || "\u2014".equals(big[i]) ? null : big[i];
            String l = lab[i] == null ? "" : lab[i];
            String say;
            if (l.equals("HEART RATE")) say = "Heart rate " + (v == null ? "not measured" : v + " bpm");
            else if (l.equals("HRV") || l.equals("STRAP HRV")) say = (l.equals("HRV") ? "HRV " : "Strap HRV ") + (v == null ? "not measured" : v + " ms");
            else if (l.equals("GRADE")) say = "Reading quality " + (v == null ? "not graded" : v + ", " + gradeWord(v));
            else if (l.equals("NOISE")) say = "Signal noise " + (v == null ? "not measured" : v + " microvolts");
            else if (l.equals("STRAP CHECK")) say = "The strap's rhythm check " + (v == null ? "" : v.replace("%", " percent"));
            else say = l.toLowerCase(Locale.UK) + " " + (v == null ? "" : v);
            b.append(b.length() > 0 ? " " : "").append(say.trim()).append('.');
        }
        return b.toString();
    }
    static String gradeWord(String g) { char c = g == null || g.isEmpty() ? '?' : Character.toUpperCase(g.charAt(0)); return c == 'A' ? "excellent" : c == 'B' ? "good" : c == 'C' ? "fair" : c == 'D' ? "poor" : "not graded"; }

    private void buildRunning(LinearLayout col, LinearLayout waveCard) {
        waveHost = glass(12);
        LinearLayout wh = hrow(); wh.addView(caps("LIVE ECG"), new LinearLayout.LayoutParams(0, -2, 1f));
        TextView full = t("tap the graph for full screen", 10.5f, MUT, 400); wh.addView(full, new LinearLayout.LayoutParams(-2, -2));
        waveHost.addView(wh, new LinearLayout.LayoutParams(-1, -2));
        waveCard.setBackground(null); waveCard.setPadding(0, 0, 0, 0);
        waveHost.addView(waveCard, lp(-1, -2, 8));
        waveHost.setVisibility(View.GONE);
        col.addView(waveHost, lp(-1, -2, 12));
        // 0.44.0: after the reading the same place holds the replay of the whole recording
        replayCard = glass(12);
        replayCard.addView(caps("REPLAY"), new LinearLayout.LayoutParams(-2, -2));
        replayView = new ReplayView(a); replayCard.addView(replayView, lp(-1, dp(230), 8));
        TextView rn = t("Drag to move, pinch to zoom, double-tap to fit the whole reading. Amber and grey shading is the strap's own quality for that second; triangles are the beats found.", 11, MUT, 400); rn.setLineSpacing(0, 1.2f);
        replayCard.addView(rn, lp(-1, -2, 6));
        replayMarksNote = t("Amber bands: the strap felt the phone buzz. Violet bands: the arm moved. Timing is from the start of the reading, good to about 3 s.", 11, MUT, 400); replayMarksNote.setLineSpacing(0, 1.2f); replayMarksNote.setVisibility(View.GONE);      // 0.61.0
        replayCard.addView(replayMarksNote, lp(-1, -2, 4));
        replayCard.setVisibility(View.GONE);
        col.addView(replayCard, lp(-1, -2, 12));
        // 0.45.0 (d): the personal beat bank: the 40 cleanest beats of every reading, pooled on the phone; the detail view unlocks at 1,000 beats
        bankCard = glass(12);
        bankCard.addView(caps("YOUR BEAT BANK"), new LinearLayout.LayoutParams(-2, -2));
        bankText = t("", 14, INK, 400); bankText.setLineSpacing(0, 1.2f); bankCard.addView(bankText, lp(-1, -2, 6));
        bankLine = new ProgressLine(a, GREEN, 0x22FFFFFF); bankCard.addView(bankLine, lp(-1, dp(3), 8));
        bankView = new BankView(a, INK, 0x33FFFFFF, MUT); bankView.setVisibility(View.GONE); bankCard.addView(bankView, lp(-1, dp(170), 10));
        bankNote = t("", 11, MUT, 400); bankNote.setLineSpacing(0, 1.2f); bankCard.addView(bankNote, lp(-1, -2, 6));
        bankCard.setVisibility(View.GONE);
        col.addView(bankCard, lp(-1, -2, 12));
    }

    private static final String[] WHY = { "Tension", "Vibration", "Cold hands", "Charger near", "Not sure" };
    private void buildDetails(LinearLayout col) {
        detailsHeader = t("\u25be  More about this", 14, BLUE, 400); detailsHeader.setPadding(0, dp(14), 0, dp(6));
        detailsHeader.setOnClickListener(v -> { detailsOpen = !detailsOpen; applyDetails(); });
        detailsHeader.setVisibility(View.GONE);
        col.addView(detailsHeader, new LinearLayout.LayoutParams(-2, -2));
        detailsBody = new LinearLayout(a); detailsBody.setOrientation(LinearLayout.VERTICAL); detailsBody.setVisibility(View.GONE);
        col.addView(detailsBody, lp(-1, -2, 0));
        // after a reading: every result line, the why-noisy tap
        resultDetails = glass(16);
        resultDetails.addView(caps("THIS READING"), new LinearLayout.LayoutParams(-2, -2));
        resultBody = t("", 13, INK, 400); resultBody.setLineSpacing(0, 1.25f); resultDetails.addView(resultBody, lp(-1, -2, 8));
        whyHint = t("What made it noisy? One tap labels this reading.", 12, GOLD, 400); resultDetails.addView(whyHint, lp(-1, -2, 12));
        whyRow = new LinearLayout(a); whyRow.setOrientation(LinearLayout.HORIZONTAL);
        for (final String w : WHY) {
            final TextView b = chip(w); b.setTextSize(11); b.setPadding(dp(4), dp(9), dp(4), dp(9)); tap48(b);      // 0.117.0 (F9): 48 dp
            b.setOnClickListener(v -> { ReadingNotes.put(dir(), startMs / 1000L, "why", w); for (int i = 0; i < whyRow.getChildCount(); i++) { TextView o = (TextView) whyRow.getChildAt(i); o.setTextColor(o.getText().toString().equals(w) ? BLUE : INK); } a.toast("Noted: " + w); });
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1f); p.rightMargin = dp(4); whyRow.addView(b, p);
        }
        resultDetails.addView(whyRow, lp(-1, -2, 6));
        addExplain(resultDetails, Explain.resultCard());
        resultDetails.setVisibility(View.GONE);
        detailsBody.addView(resultDetails, lp(-1, -2, 8));
        // while running: the strap's own check, noise bands, the 3 / 4 / 5 target
        liveCard = glass(16);
        liveCard.addView(caps("SIGNAL"), new LinearLayout.LayoutParams(-2, -2));
        strapLine = t("", 13, INK, 400); strapLine.setLineSpacing(0, 1.2f); liveCard.addView(strapLine, lp(-1, -2, 8));
        bandsView = t("", 12, MUT, 400); bandsView.setLineSpacing(0, 1.2f); liveCard.addView(bandsView, lp(-1, -2, 6));
        targetBtn = chip(""); targetBtn.setTextSize(12);
        targetBtn.setOnClickListener(v -> { double tg = a.autoTargetValue(); double nt = tg < 3.5 ? 4.0 : tg < 4.5 ? 5.0 : 3.0; pr.edit().putFloat("auto_target", (float) nt).putBoolean("auto_stop", true).apply(); refreshSummary(); if (rowValues[4] != null) rowValues[4].setText((nt < 3.5 ? AUTO[1] : nt < 4.5 ? AUTO[2] : AUTO[3]) + "  \u25be"); updateTarget(Double.NaN); });
        liveCard.addView(targetBtn, lp(-1, -2, 10));
        addExplain(liveCard, Explain.noiseBands());
        liveCard.setVisibility(View.GONE);
        detailsBody.addView(liveCard, lp(-1, -2, 8));
        // the averaged beat
        avgCard = glass(12);
        avgCard.addView(caps("AVERAGED BEAT"), new LinearLayout.LayoutParams(-2, -2));
        avgView = new AvgBeatView(a); avgCard.addView(avgView, lp(-1, dp(190), 8));
        avgText = t("", 12, MUT, 400); avgText.setGravity(Gravity.CENTER); avgText.setLineSpacing(0, 1.2f); avgCard.addView(avgText, lp(-1, -2, 6));
        addExplain(avgCard, Explain.avgBeatLive());
        avgCard.setVisibility(View.GONE);
        detailsBody.addView(avgCard, lp(-1, -2, 8));
    }

    private void applyDetails() {
        boolean on = mode != REST;
        if (detailsHeader != null) { detailsHeader.setVisibility(on ? View.VISIBLE : View.GONE); detailsHeader.setText((detailsOpen ? "\u25b4  Hide" : "\u25be  More about this")); }
        if (detailsBody != null) detailsBody.setVisibility(on && detailsOpen ? View.VISIBLE : View.GONE);
    }

    /** 0.117.0 (F3): the MetricMeaning rows of a ring (HR, RMSSD or STRAP_HRV, GRADE) under its sheet, behind a "What this number means" fold. */
    private void addMeaning(LinearLayout box, int ring) {
        String id = ring == 0 ? MetricMeaning.HR : ring == 1 ? ("STRAP HRV".equals(rLab[1]) ? MetricMeaning.STRAP_HRV : MetricMeaning.RMSSD) : MetricMeaning.GRADE;
        String v = rBig[ring]; boolean have = v != null && !v.isEmpty() && !"--".equals(v);
        String yours = !have ? "" : ring == 0 ? "Your " + (mode == DONE ? "reading" : "last reading") + ": " + v + " bpm" : ring == 1 ? "Your " + (mode == DONE ? "reading" : "last reading") + ": " + v + " ms" : ("GRADE".equals(rLab[2]) ? "Your last reading: grade " + v + " (" + gradeWord(v) + ")" : "");
        String[][] rows = MetricMeaning.get(id).rows(yours);
        final TextView head = t("What this number means  \u25be", 13, BLUE, 400); head.setPadding(0, dp(14), 0, dp(4)); head.setMinHeight(dp(48)); head.setGravity(Gravity.CENTER_VERTICAL); HealthActivity.asButton(head);
        final TextView body = t(Explain.asText(rows), 12, MUT, 400); body.setLineSpacing(0, 1.2f); body.setVisibility(View.GONE);
        head.setOnClickListener(v2 -> { boolean open = body.getVisibility() != View.VISIBLE; body.setVisibility(open ? View.VISIBLE : View.GONE); head.setText("What this number means  " + (open ? "\u25b4" : "\u25be")); });
        box.addView(head, new LinearLayout.LayoutParams(-1, -2)); box.addView(body, new LinearLayout.LayoutParams(-1, -2));
    }

    /** A tap-to-open "How is this calculated?" line under a card (decode log 117: the plain-language rows of Explain). */
    private void addExplain(LinearLayout card, String[][] rows) {
        final TextView head = t("How is this calculated?  \u25be", 12, MUT, 400); head.setPadding(0, dp(12), 0, dp(4)); head.setMinHeight(dp(48)); head.setGravity(Gravity.CENTER_VERTICAL); HealthActivity.asButton(head);      // 0.117.0 (F9)
        final TextView body = t(Explain.asText(rows), 12, MUT, 400); body.setLineSpacing(0, 1.2f); body.setVisibility(View.GONE);
        head.setOnClickListener(v -> { boolean open = body.getVisibility() != View.VISIBLE; body.setVisibility(open ? View.VISIBLE : View.GONE); head.setText("How is this calculated?  " + (open ? "\u25b4" : "\u25be")); });
        head.setContentDescription("How is this calculated? Double tap to show or hide the explanation.");
        card.addView(head, new LinearLayout.LayoutParams(-1, -2)); card.addView(body, new LinearLayout.LayoutParams(-1, -2));
    }

    /** Two caps-titled cards like ACTIVITY TODAY: the next test (one tap) and the setup with the Lab. */
    private void buildCards(LinearLayout col) {
        nextCard = glass(16);
        nextCard.addView(caps("NEXT TEST"), new LinearLayout.LayoutParams(-2, -2));
        LinearLayout nr = hrow();
        LinearLayout nl = new LinearLayout(a); nl.setOrientation(LinearLayout.VERTICAL);
        nextText = t("", 14, INK, 400); nextPlain = t("", 12, MUT, 400); nextPlain.setLineSpacing(0, 1.2f);
        nl.addView(nextText); nl.addView(nextPlain, lp(-2, -2, 3));
        nr.addView(nl, new LinearLayout.LayoutParams(0, -2, 1f));
        nextBtn = HeartGraph.pill(a, "Start", 0x1A2FA8F0, BLUE); tap48(nextBtn);
        nextBtn.setOnClickListener(v -> { if (!nextId.isEmpty()) startRun(nextId); });
        LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(-2, -2); np.leftMargin = dp(10); nr.addView(nextBtn, np);
        nextCard.addView(nr, lp(-1, -2, 8));
        nextCard.setVisibility(View.GONE);
        col.addView(nextCard, lp(-1, -2, 12));
        preCard = glass(16);      // 0.61.0: what is measurable before the start, in words (nothing here blocks the start)
        LinearLayout ph = hrow();
        ph.addView(caps("BEFORE YOU START"), new LinearLayout.LayoutParams(0, -2, 1f));
        preVerdict = t("", 12, MUT, 600); ph.addView(preVerdict);
        preCard.addView(ph, new LinearLayout.LayoutParams(-1, -2));
        preStrap = t("", 13, INK, 400); preStrap.setLineSpacing(0, 1.2f); preCard.addView(preStrap, lp(-2, -2, 10));
        prePhone = t("", 13, INK, 400); prePhone.setLineSpacing(0, 1.2f); preCard.addView(prePhone, lp(-2, -2, 8));
        preArm = t("", 12, MUT, 400); preArm.setLineSpacing(0, 1.2f); preCard.addView(preArm, lp(-2, -2, 8));
        col.addView(preCard, lp(-1, -2, 12));
        setupCard = glass(16);
        setupCard.addView(caps("READING SETUP"), new LinearLayout.LayoutParams(-2, -2));
        LinearLayout r1 = hrow(); r1.setPadding(0, dp(12), 0, dp(4)); r1.setMinimumHeight(dp(48));
        r1.addView(t("Posture, position, place", 14, INK, 400), new LinearLayout.LayoutParams(0, -2, 1f));
        setupVal = t("", 12, MUT, 400); setupVal.setGravity(Gravity.END); r1.addView(setupVal);
        r1.setOnClickListener(v -> { if (!running) openSetup(); });
        setupCard.addView(r1, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout r2 = hrow(); r2.setPadding(0, dp(10), 0, dp(2)); labRow = r2; r2.setMinimumHeight(dp(48));
        r2.addView(t("Lab: tests A to F", 14, INK, 400), new LinearLayout.LayoutParams(0, -2, 1f));
        labVal = t("", 12, MUT, 400); labVal.setGravity(Gravity.END); r2.addView(labVal);
        r2.setOnClickListener(v -> { if (!running) openLab(); });
        setupCard.addView(r2, new LinearLayout.LayoutParams(-1, -2));
        col.addView(setupCard, lp(-1, -2, 12));
        buildSetupRows(); refreshSummary();
    }

    // ------------------------------------------------------------------ the three states of the page
    private void applyMode(int m) {
        mode = m;
        try {
            boolean rest = m == REST, run = m == RUN, done = m == DONE;
            final boolean res = UxKit.research(a);      // 0.117.0 (F4): Lab row, NEXT TEST, the lead-run pill and Send (zip) are research items
            if (waveHost != null) waveHost.setVisibility(run ? View.VISIBLE : View.GONE);
            if (waveCardRef != null) waveCardRef.setVisibility(View.VISIBLE);
            if (bankCard != null) { bankCard.setVisibility(run ? View.GONE : View.VISIBLE); if (!run) refreshBank(); }
            if (replayCard != null) { replayCard.setVisibility(done ? View.VISIBLE : View.GONE); if (done) startReplayLoad(); else if (replayView != null) { replayView.setData(null, ""); replayFor = -1L; } }
            if (resultDetails != null) resultDetails.setVisibility(done ? View.VISIBLE : View.GONE);
            if (liveCard != null) liveCard.setVisibility(run ? View.VISIBLE : View.GONE);
            if (avgCard != null) avgCard.setVisibility(run || (done && lastOut != null) ? View.VISIBLE : View.GONE);
            if (setupCard != null) setupCard.setVisibility(run ? View.GONE : View.VISIBLE);
            if (leadPill != null) leadPill.setVisibility(run || !res ? View.GONE : View.VISIBLE);
            if (leadCard != null) leadCard.setVisibility(run ? View.GONE : View.VISIBLE);      // 0.123.0 (LEADUX): the card's own content hides itself when no other copy is installed (Simple mode)
            if (labRow != null) labRow.setVisibility(res ? View.VISIBLE : View.GONE);
            if (done && doneFor != startMs / 1000L) { doneFor = startMs / 1000L; doneReport = null; }
            try { if (done && doneReport == null) doneReport = reportFor(dir(), startMs / 1000L); showDone(); } catch (Throwable ignored) { }
            if (planView != null) planView.setVisibility(run ? View.GONE : View.VISIBLE);
            if (noteView != null) noteView.setVisibility(run ? View.GONE : View.VISIBLE);
            if (sendNote != null) sendNote.setVisibility(done && res ? View.VISIBLE : View.GONE);
            if (cuePill != null && !run && readyLeft <= 0) cuePill.setVisibility(View.GONE);
            if (verdictView != null) verdictView.setVisibility(done ? View.VISIBLE : View.GONE);
            if (retakePill != null) retakePill.setVisibility(done ? View.VISIBLE : View.GONE);
            try { showAfe(); } catch (Throwable ignored) { }      // 0.116.0 (N1)
            applyDetails();
            if (!run) refreshNext(); else if (nextCard != null) nextCard.setVisibility(View.GONE);
            applyLive2(run);      // 0.93.0
            try { if (bar != null) bar.setPadding(dp(18), run ? dp(10) : dp(30), dp(18), dp(18)); } catch (Throwable ignored) { }      // 0.107.0: less fade above STOP while a reading runs
            if (run) { h.removeCallbacks(keepGraphLater); h.postDelayed(keepGraphLater, 600L); } else h.removeCallbacks(keepGraphLater);
            String name = a.getSharedPreferences("today", android.content.Context.MODE_PRIVATE).getString("name", "Ame");
            if (rest) {
                greetView.setText("Hi, " + name); titleView.setText("Ready for an ECG");
                planView.setText("Two fingers on the clasp, forearm on a table. Press START ECG when you are ready. A free reading runs about 2\u00bd minutes.");
                refreshLatest();
            } else if (run) {
                greetView.setText("ECG  \u00b7  0:00"); GuidedRun.Def d = GuidedRun.byId(guidedThisRun ? pref("run_id", "") : ""); titleView.setText(guidedThisRun && !d.id.isEmpty() ? d.title : "Reading");
                stPill.setVisibility(View.GONE); stSub.setVisibility(View.VISIBLE);
            } else {
                greetView.setText("Reading done"); titleView.setText(String.format(Locale.UK, "%d:%02d recorded", (long) lastDur / 60, (long) lastDur % 60));
                planView.setText(res ? "Send collects everything by itself." : "");      // 0.117.0 (F5): the report is one tap away on the card above (was "Your report is in All reports")
                planView.setVisibility(res ? View.VISIBLE : View.GONE);
                try { if (verdictView != null) verdictView.setText(UxLogic.readingVerdict(Live500.q3Sec(), Live500.cleanBeats(), ReadingEnd.Q3_SEC, ReadingEnd.CLEAN_BEATS, RingGuard.episodes(), LiveMotion.movingSeconds())); } catch (Throwable ignored) { }      // 0.61.0
            }
            updateLink();
            if (rest && scrollRef != null) scrollRef.post(new Runnable() { @Override public void run() { try { scrollRef.scrollTo(0, 0); } catch (Throwable ignored) { } } });
        } catch (Throwable e) { fail("page state", e); }
    }

    // ------------------------------------------------------------------ 0.107.0: the live ECG card stays above the pinned START / STOP bar
    private final Runnable keepGraphLater = new Runnable() { @Override public void run() { keepGraph(); } };
    /** The card that holds the live ECG now: the 500 Hz card (classic) or the 6 s strip card (live screen); null when neither shows. */
    private View graphCard() {
        if (waveHost != null && waveHost.getVisibility() == View.VISIBLE) return waveHost;
        if (live2 != null && live2.getVisibility() == View.VISIBLE && live2StripCard != null && live2StripCard.getVisibility() == View.VISIBLE) return live2StripCard;
        return null;
    }
    /** While a reading runs and the page was not touched in the last 6 s: scrolls so the graph card's bottom is at least 8 dp above the bar's real top (never so far that the card's top leaves the screen). */
    private void keepGraph() {
        try {
            if (!running || mode != RUN || scrollRef == null || bar == null || bar.getHeight() <= 0) return;
            if (android.os.SystemClock.uptimeMillis() - scrollTouchMs < 6000L) return;
            View g = graphCard(); if (g == null || g.getHeight() <= 0 || !g.isAttachedToWindow()) return;
            int[] sl = new int[2], bl = new int[2], gl = new int[2];
            scrollRef.getLocationInWindow(sl); bar.getLocationInWindow(bl); g.getLocationInWindow(gl);
            int limit = Math.min(scrollRef.getHeight(), bl[1] - sl[1]) - dp(8);      // the bar's top inside the scroll view, minus the margin
            int top = gl[1] - sl[1], bottom = top + g.getHeight(), dy = 0;
            if (bottom > limit) dy = bottom - limit;
            if (top - dy < dp(8)) dy = top - dp(8);      // a card taller than the room keeps its top in view; a card above the screen comes back
            if (cuePill != null && cuePill.getVisibility() == View.VISIBLE && cuePill.getHeight() > 0) {      // 0.108.0 review: the cue of a Lab S, guided or lead run (its instructions) is never pushed off the top; with too little room the graph's bottom stays behind the bar, as in 0.106.0
                int[] cl = new int[2]; cuePill.getLocationInWindow(cl);
                int cueTop = cl[1] - sl[1];
                if (cueTop - dy < dp(8)) dy = cueTop - dp(8);
            }
            if (Math.abs(dy) < dp(4)) return;
            int target = Math.max(0, scrollRef.getScrollY() + dy);
            if (target != scrollRef.getScrollY()) scrollRef.smoothScrollTo(0, target);
        } catch (Throwable ignored) { }
    }

    /** Called each time the ECG screen is opened: a page left on the last result goes back to rest (the status card then carries the latest reading with its Send). */
    void onOpen() { try { if (!running) { detailsOpen = false; applyMode(REST); } } catch (Throwable e) { fail("open", e); } }

    /** The 5 s auto-start countdown, shown inside the page; null hides it. A tap cancels it. */
    void setCountdown(String s) {
        try { if (countPill == null) return; if (s == null || running) { countPill.setVisibility(View.GONE); return; } fitLines(countPill, s, 14f, 2); countPill.setText(s); countPill.setVisibility(View.VISIBLE); } catch (Throwable e) { fail("countdown", e); }      // 0.107.0: 3 to 4 lines (the straps, the fingertips, the other copies)
    }

    // ------------------------------------------------------------------ setup sheet and Lab sheet
    /** A small bottom sheet in the same glass look. The content is taken back out when the sheet closes, so it can be shown again. */
    Dialog sheet(String title, final View content) {
        final Dialog d = new Dialog(a);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout box = glass(18); box.setBackground(HealthViews.glass(a, 26));
        LinearLayout head = hrow();
        head.addView(t(title, 22, INK, 400), new LinearLayout.LayoutParams(0, -2, 1f));
        TextView done = t("Done", 15, BLUE, 600); done.setPadding(dp(12), dp(8), dp(4), dp(8)); done.setOnClickListener(v -> d.dismiss()); head.addView(done);
        box.addView(head, new LinearLayout.LayoutParams(-1, -2));
        final ScrollView sv = new ScrollView(a); sv.setVerticalScrollBarEnabled(false); sv.addView(content, new FrameLayout.LayoutParams(-1, -2));
        box.addView(sv, lp(-1, -2, 10));
        d.setContentView(box);
        d.setOnDismissListener(x -> { try { sv.removeAllViews(); refreshSummary(); refreshNext(); } catch (Throwable ignored) { } });
        Window w = d.getWindow();
        if (w != null) { w.setBackgroundDrawable(new ColorDrawable(0)); w.setLayout(-1, -2); w.setGravity(Gravity.BOTTOM); }
        return d;
    }

    /** The thin progress line under the cue pill. */
    private static final class ProgressLine extends View {
        private float frac; private final int fg, track;
        ProgressLine(android.content.Context c, int fg, int track) { super(c); this.fg = fg; this.track = track; }
        void set(float f) { frac = Math.max(0f, Math.min(1f, f)); invalidate(); }
        @Override protected void onDraw(android.graphics.Canvas cv) {
            android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
            float hh = getHeight(), w = getWidth();
            p.setColor(track); cv.drawRoundRect(0, 0, w, hh, hh / 2f, hh / 2f, p);
            p.setColor(fg); cv.drawRoundRect(0, 0, w * frac, hh, hh / 2f, hh / 2f, p);
        }
    }

    /** 0.45.0 (d): the pooled mean beat of the beat bank, 400 ms before to 750 ms after the R apex, in the glass look. */
    private static final class BankView extends View {
        private double[] mean; private final int fg, grid, mut;
        BankView(android.content.Context c, int fg, int grid, int mut) { super(c); this.fg = fg; this.grid = grid; this.mut = mut; }
        void set(double[] m) { mean = m; invalidate(); }
        @Override protected void onDraw(android.graphics.Canvas cv) {
            if (mean == null) return;
            float w = getWidth(), hh = getHeight(); int i0 = Math.max(0, ProAnalysis.PRE - 200), i1 = Math.min(mean.length - 1, ProAnalysis.PRE + 375);
            double mn = 1e18, mx = -1e18; for (int i = i0; i <= i1; i++) { mn = Math.min(mn, mean[i]); mx = Math.max(mx, mean[i]); }
            double span = Math.max(300.0, mx - mn); double lo = mn - 0.08 * span, hi = mx + 0.08 * span;
            android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG); p.setStyle(android.graphics.Paint.Style.STROKE);
            p.setColor(grid); p.setStrokeWidth(1f); float yz = (float) (hh - (0 - lo) / (hi - lo) * hh); cv.drawLine(0, yz, w, yz, p);
            float xr = (float) ((ProAnalysis.PRE - i0) / (double) (i1 - i0) * w); cv.drawLine(xr, 0, xr, hh, p);
            p.setColor(fg); p.setStrokeWidth(3f); android.graphics.Path path = new android.graphics.Path();
            for (int i = i0; i <= i1; i++) { float x = (float) ((i - i0) / (double) (i1 - i0) * w), y = (float) (hh - (mean[i] - lo) / (hi - lo) * hh); if (i == i0) path.moveTo(x, y); else path.lineTo(x, y); }
            cv.drawPath(path, p);
            p.setStyle(android.graphics.Paint.Style.FILL); p.setColor(mut); p.setTextSize(24f); cv.drawText("R apex", Math.min(w - 90f, xr + 8f), 26f, p);
        }
    }

    /** 0.45.0 (d): fills the bank from the readings on the phone that have no bank file yet (two per call, newest first, background thread), then pools. Never while a reading runs. */
    private void refreshBank() {
        if (bankBusy || running) return;
        bankBusy = true;
        Thread th = new Thread(new Runnable() { @Override public void run() {
            try {
                File d = dir(); int did = BeatBank.catchUp(d, 2);
                final BeatBank.Summary sm = BeatBank.summary(d); BeatBank.Pooled P = null;
                { String tsig = sm.readings + ":" + sm.beats; if (!tsig.equals(liveTplSig)) { int[] nn = new int[1]; liveTpl = BeatBank.template(d, nn); liveTplN = liveTpl == null ? 0 : nn[0]; liveTplSig = tsig; } }
                if (sm.beats >= BeatBank.UNLOCK) { String sig = sm.readings + ":" + sm.beats; if (bankPooled == null || !sig.equals(bankSig)) { P = BeatBank.pool(d); bankPooled = P; bankSig = sig; } else P = bankPooled; }
                final BeatBank.Pooled PP = P; final boolean more = did > 0 && !BeatBank.pending(d).isEmpty();
                a.runOnUiThread(new Runnable() { @Override public void run() { try { showBank(sm, PP); if (more && !running) h.postDelayed(new Runnable() { @Override public void run() { refreshBank(); } }, 4000L); } catch (Throwable e) { fail("bank card", e); } } });
            } catch (Throwable e) { final Throwable ee = e; try { a.runOnUiThread(new Runnable() { @Override public void run() { fail("bank", ee); } }); } catch (Throwable ignored) { } }
            finally { bankBusy = false; }
        } }, "beat-bank");
        th.setPriority(Thread.MIN_PRIORITY); th.start();
    }

    private void showBank(BeatBank.Summary sm, BeatBank.Pooled P) {
        if (bankText == null) return;
        bankText.setText(String.format(Locale.UK, "%,d of %,d beats  \u00b7  %d readings", sm.beats, BeatBank.UNLOCK, sm.readings)
                + (sm.oldReadings + sm.otherReadings > 0 ? String.format(Locale.UK, "  \u00b7  %d older readings being re-made (left out if their live raw file is gone)", sm.oldReadings + sm.otherReadings) : ""));      // 0.116.0 (P R3): the bank is re-made once with the 0.116.0 analysis (polarity, strap pole undone) or a new corner
        bankLine.set(sm.beats / (float) BeatBank.UNLOCK);
        if (P != null && P.unlocked && P.mean != null && P.iv != null) {
            ProAnalysis.Iv v = P.iv;
            bankView.set(P.mean); bankView.setVisibility(View.VISIBLE);
            bankNote.setText(String.format(Locale.UK, "Your own average beat from %,d matching beats. QRS %.0f ms (4 %% slope rule on a 40 Hz low-pass), R wave %.0f / %.0f / %.0f ms wide at 50 / 25 / 10 %% of its height. R %.0f uV, Q %.0f uV, S %.0f uV, T %.0f uV%s. The two random halves agree in the QRS (%.2f) and not in the quiet stretch (%.2f). Nothing above 100 Hz is claimed (decode log 134.1). Kept on this phone; Send does not include it.",
                P.kept, v.qrs, v.rW50, v.rW25, v.rW10, v.rAmp, Double.isNaN(P.qTrough) ? Double.NaN : P.qTrough, v.sAmp, v.tAmp, v.qtValid ? String.format(Locale.UK, ", QT %.0f ms", v.qt) : "", P.splitQrs, P.splitCtl));
        } else {
            bankView.setVisibility(View.GONE);
            bankNote.setText(sm.beats >= BeatBank.UNLOCK && P != null && P.kept > 0 ? String.format(Locale.UK, "%,d beats pooled, but the split-half test did not pass (%.2f in the QRS, %.2f in the quiet stretch): no detail view yet.", P.kept, P.splitQrs, P.splitCtl)
                : "The 40 cleanest beats of each reading are kept on this phone and pooled. At 1,000 beats your own average beat appears here. Send does not include them.");
        }
        try { CharSequence bn = bankNote.getText(); if (bn.toString().contains(" uV")) bankNote.setText(bn + ScaleSetting.tag()); } catch (Throwable ignored) { }
    }

    /** 0.104.0: the fixed end of a lead run (LeadRun's timer): its own stop reason 4 (note stop=lead); 0 to 3 mean what they always did. */
    boolean leadStop(int seconds) { return leadStopSay("Lead run: " + TriGo.lenText(seconds) + " recorded, stopped."); }      // 0.108.0: true when it stopped the reading
    /** 0.108.0: the same stop (reason 4) with LeadRun's own toast. True when it stopped the reading (false: not running, already stopping). */
    boolean leadStopSay(String toast) {
        try { if (!running || autoStopped || start == null || !start.getText().toString().startsWith("STOP")) return false; autoStopped = true; stopReason = 4; a.toast(toast); start.performClick(); return true; } catch (Throwable e) { fail("lead stop", e); return false; }
    }
    /** 0.104.0: the lead-run check found something: the cue pill may take three lines and the phone gives one long buzz. */
    void leadBuzz() { try { cueLines = 3; if (cueView != null && cueView.getMaxLines() < 3) cueView.setMaxLines(3); if (start != null) start.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS); } catch (Throwable ignored) { } }
    private View leadPill;      // 0.104.0: "3-lead and 6-lead run", above START (LeadSheet)
    private View leadCard;      // 0.123.0 (LEADUX): the Lead runs card under the page's title (LeadPage.card)
    /** 0.123.0 (LEADUX): the Lead runs page (copy A; copies B and C get the old sheet, which says runs start from A). */
    void openLeadPage() { try { if (running) { a.toast("A reading is running. Tap STOP to end it."); return; } initTts(); if (CopyB.B) LeadSheet.openMenu(this, a); else LeadPage.open(this, a); } catch (Throwable e) { fail("lead runs page", e); } }
    /** 0.123.0 (LEADUX): one spoken cue of the Lead runs page through this page's speech engine, on the alarm stream like the guided runs' cues. flush = cut what is being said (the countdown). Main thread. */
    void speak(String text, boolean flush) {
        try {
            initTts();
            if (tts == null || !ttsOk || text == null || text.isEmpty()) return;
            android.os.Bundle b = new android.os.Bundle(); b.putInt(android.speech.tts.TextToSpeech.Engine.KEY_PARAM_STREAM, android.media.AudioManager.STREAM_ALARM);
            tts.speak(text, flush ? android.speech.tts.TextToSpeech.QUEUE_FLUSH : android.speech.tts.TextToSpeech.QUEUE_ADD, b, "lead");
        } catch (Throwable ignored) { }
    }

    /** 0.45.0 (b): true while a lift of the fingers would end the reading (free reading, auto-stop on, at least 60 s and LIFT_MIN_CLEAN clean beats in). */
    boolean liftStopArmed() {
        try { return running && !autoStopped && pr.getBoolean("auto_stop", true) && !guide.active() && !LeadRun.holdsLift() && System.currentTimeMillis() - Live500.startMs > 60000L && Live500.cleanBeats() >= LIFT_MIN_CLEAN; } catch (Throwable e) { return false; }      // 0.108.0: not during a contact-timed lead run
    }

    // ------------------------------------------------------------------ 0.45.0 (n): STOP with a 3 s cancel bar
    private void beginStop() {
        try {
            if (stopPending || !running || start == null || !start.getText().toString().startsWith("STOP")) return;
            stopPending = true; stopT0 = android.os.SystemClock.elapsedRealtime(); stopTapMs = System.currentTimeMillis();
            if (stopBar != null) stopBar.setVisibility(View.VISIBLE);
            try { start.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); } catch (Throwable ignored) { }
            stopTick = new Runnable() { @Override public void run() { stopStep(); } };
            stopStep();
        } catch (Throwable e) { stopPending = false; fail("stop bar", e); }
    }

    private void stopStep() {
        if (!stopPending) return;
        if (!running || start == null || !start.getText().toString().startsWith("STOP")) { cancelStop(false); return; }      // the reading ended another way
        long el = android.os.SystemClock.elapsedRealtime() - stopT0;
        if (el >= STOP_DELAY_MS) {
            stopPending = false; hideStopBar(); stopReason = 0;
            try { if (MainActivity.instance != null && !MainActivity.readingRunning()) { a.staleStop("hand"); return; } } catch (Throwable ignored) { }      // 0.108.1: the strap already stopped: end the page, never start a new reading
            start.performClick();
            return;
        }
        int left = (int) ((STOP_DELAY_MS - el + 999L) / 1000L);
        if (stopBarText != null) { stopBarText.setText("Stopping in " + left + " s, tap to cancel"); stopBar.setContentDescription("Stopping the reading in " + left + " seconds. Tap to cancel."); }
        if (stopLine != null) stopLine.set(el / (float) STOP_DELAY_MS);
        h.postDelayed(stopTick, 100L);
    }

    private void cancelStop(boolean toast) {
        boolean was = stopPending;
        stopPending = false; stopTapMs = 0L;
        try { if (stopTick != null) h.removeCallbacks(stopTick); } catch (Throwable ignored) { }
        hideStopBar();
        if (was && toast) a.toast("Not stopping. The reading continues.");
    }

    private void hideStopBar() { try { if (stopBar != null) stopBar.setVisibility(View.GONE); if (stopLine != null) stopLine.set(0f); } catch (Throwable ignored) { } }

    private void applyDisplayPrefs() {
        try { Live500.pro = pref("pro_display", "1").equals("1"); Live500View.windowMs = pr.getInt("graph_window", 6000); Live500View.sweep = pr.getBoolean("graph_sweep", false); Live500View.paper = pr.getBoolean("graph_paper", false); Live500View.qualityColours = pr.getBoolean("ecg_quality_colours", true); Live500.setClean(pr.getBoolean("ecg_clean_view", false)); Live500.setTemplate(liveTpl, liveTplN); } catch (Throwable e) { fail("display options", e); }
    }

    private static final String[] POSTURE = { "No tag", "Table", "Couch", "Lying", "Standing", "After exercise" };
    private static final String[] POSITION = { "Wrist", "Chest V1", "Chest V2", "Chest V3", "Chest V4", "Chest V5", "Chest V6", "Bicep L", "Bicep R", "Ankle R", "Ankle L", "Thigh L", "H10 in hands" };      // 0.75.0: Ankle R and Ankle L (strap B on the ankle, addendum 354); 0.136.0: Chest V1, Chest V3, Thigh L (the Bridge runs; the picker stores the name, never an index)
    private static final String[] WHERE = { "Not set", "Home", "Work", "Truck", "Outside", "Other" };
    private static final String[] AUTO = { "Off", "3 uV", "4 uV", "5 uV" };
    private static final String[] LIVE_OPTS = { "New: ring, cards, 6 s strip", "Classic: rings and the 500 Hz graph" };      // 0.93.0
    private static final String[] ENDS = { "Report quality (the Auto-stop level)", "Enough data (60 s good signal, strap HRV)" };      // 0.54.0

    private void buildSetupRows() {
        setupBody = new LinearLayout(a); setupBody.setOrientation(LinearLayout.VERTICAL);
        addRow(0, "Posture", POSTURE, () -> { String s = a.readingTag; return s.isEmpty() ? POSTURE[0] : s; }, i -> {
            String s = i == 0 ? "" : POSTURE[i]; a.readingTag = s;
            SharedPreferences.Editor e = pr.edit().putString("reading_tag", s).putLong("reading_tag_ms", s.isEmpty() ? 0L : System.currentTimeMillis()); if (!s.isEmpty()) e.putString("reading_tag_last", s); e.apply(); });
        addRow(1, "Strap position", POSITION, () -> a.positionTag.isEmpty() ? POSITION[0] : a.positionTag, i -> { a.positionTag = i == 0 ? "" : POSITION[i]; pr.edit().putString("position_tag", a.positionTag).apply(); });
        addRow(2, "Where", WHERE, () -> pref("where_tag", "").isEmpty() ? WHERE[0] : pref("where_tag", ""), i -> pr.edit().putString("where_tag", i == 0 ? "" : WHERE[i]).apply());
        addRow(4, "Auto-stop", AUTO, () -> { if (!pr.getBoolean("auto_stop", true)) return AUTO[0]; double tg = a.autoTargetValue(); return tg < 3.5 ? AUTO[1] : tg < 4.5 ? AUTO[2] : AUTO[3]; }, i -> {
            SharedPreferences.Editor e = pr.edit(); if (i == 0) e.putBoolean("auto_stop", false); else e.putBoolean("auto_stop", true).putFloat("auto_target", i == 1 ? 3f : i == 2 ? 4f : 5f); e.apply(); });
        addRow(6, "Live screen while reading", LIVE_OPTS, () -> LIVE_OPTS[pr.getBoolean("live_v2", true) ? 0 : 1], i -> pr.edit().putBoolean("live_v2", i == 0).apply());      // 0.93.0
        addRow(5, "Ends when (Auto-stop on)", ENDS, () -> ENDS["enough".equals(pref("end_rule", "quality")) ? 1 : 0], i -> pr.edit().putString("end_rule", i == 1 ? "enough" : "quality").apply());
    }

    private void openSetup() {
        try {
            if (setupBody.getParent() instanceof ViewGroup) ((ViewGroup) setupBody.getParent()).removeView(setupBody);
            sheet("Reading setup", setupBody).show();
        } catch (Throwable e) { fail("setup sheet", e); }
    }

    interface Get { String get(); }
    interface Pick { void pick(int i); }
    private void addRow(final int slot, final String label, final String[] options, final Get get, final Pick pick) {
        LinearLayout r = hrow(); r.setBackground(HealthViews.glass(a, 16)); r.setPadding(dp(16), dp(14), dp(16), dp(14));
        r.addView(t(label, 13, MUT, 400), new LinearLayout.LayoutParams(0, -2, 1f));
        final TextView val = t(get.get() + "  \u25be", 14, INK, 400); val.setGravity(Gravity.END); r.addView(val, new LinearLayout.LayoutParams(0, -2, 1.4f));
        rowValues[slot] = val; r.setContentDescription(label + ", " + get.get() + ", double tap to change");
        r.setOnClickListener(v -> {
            if (running) return;
            new AlertDialog.Builder(a).setTitle(label).setItems(options, (d, which) -> { try { pick.pick(which); } catch (Throwable e) { fail("row " + label, e); } val.setText(get.get() + "  \u25be"); r.setContentDescription(label + ", " + get.get() + ", double tap to change"); refreshSummary(); }).show();
        });
        setupBody.addView(r, lp(-1, -2, 8));
    }

    void refreshSummary() {
        if (setupVal == null) return;
        String s = a.readingTag.isEmpty() ? "No tag" : a.readingTag, p = a.positionTag.isEmpty() ? "Wrist" : a.positionTag, w = pref("where_tag", "");
        setupVal.setText(s + "  \u00b7  " + p + (w.isEmpty() ? "" : "  \u00b7  " + w) + (!pr.getBoolean("auto_stop", true) ? "  \u00b7  no auto-stop" : "") + "  \u25be");
    }

    private String ticks(int n) { StringBuilder s = new StringBuilder(); for (int i = 0; i < 2; i++) s.append(i < n ? "\u25cf " : "\u25cb "); return s.toString() + " " + n + " / 2"; }

    private void openLab() {
        try {
            LabTests.Result r = LabTests.done(dir()); int hour = LabTests.hourNow();
            LinearLayout box = new LinearLayout(a); box.setOrientation(LinearLayout.VERTICAL);
            TextView intro = t("Each test is 45 s. It stops by itself and sends itself. The phone buzzes, beeps and speaks at each step. Sit with forearms on a table, left wrist with the MG facing up, two right-hand fingers on the clasp.", 12, MUT, 400); intro.setLineSpacing(0, 1.2f);
            box.addView(intro, new LinearLayout.LayoutParams(-1, -2));
            final Dialog[] dd = new Dialog[1];
            for (int i = 0; i < 6; i++) {
                final String id = LabTests.IDS[i];
                LinearLayout row = hrow(); row.setBackground(HealthViews.glass(a, 16)); row.setPadding(dp(16), dp(12), dp(12), dp(12));
                LinearLayout mid = new LinearLayout(a); mid.setOrientation(LinearLayout.VERTICAL);
                String tk = i == 4 ? (r.eMorning ? "\u25cf" : "\u25cb") + " morning   " + (r.eEvening ? "\u25cf" : "\u25cb") + " evening" : ticks(r.n[i]);
                mid.addView(t(id + "   " + LabTests.name(id), 15, INK, 400), new LinearLayout.LayoutParams(-2, -2));
                needLine(mid, RunNeeds.of(id));      // 0.119.0
                mid.addView(t(tk, 12, (i == 4 ? r.n[4] : r.n[i]) >= 2 ? GREEN : GOLD, 600), lp(-2, -2, 4));
                TextView pl = t(LabTests.plain(id), 12, MUT, 400); pl.setLineSpacing(0, 1.2f); mid.addView(pl, lp(-2, -2, 3));
                row.addView(mid, new LinearLayout.LayoutParams(0, -2, 1f));
                TextView go = pill("Start", BLUE, DARK); go.setPadding(dp(18), 0, dp(18), 0);
                boolean can = i != 4 || LabTests.canStartE(r, hour);
                if (!can) { go.setAlpha(0.35f); go.setOnClickListener(v -> a.toast("Test E runs 08:00-10:00 and 19:00-21:00")); }
                else go.setOnClickListener(v -> { if (dd[0] != null) dd[0].dismiss(); startRun(id); });
                LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(-2, dp(42)); gp.leftMargin = dp(10);
                row.addView(go, gp);
                box.addView(row, lp(-1, -2, 8));
            }
            {                                                                               // 0.54.0 idea 4: the morning lying-to-standing test (your own, not a lab run)
                LinearLayout row = hrow(); row.setBackground(HealthViews.glass(a, 16)); row.setPadding(dp(16), dp(12), dp(12), dp(12));
                LinearLayout mid = new LinearLayout(a); mid.setOrientation(LinearLayout.VERTICAL);
                mid.addView(t("G   Lying to standing (3 min)", 15, INK, 400), new LinearLayout.LayoutParams(-2, -2));
                needLine(mid, RunNeeds.of("G"));      // 0.119.0
                // was: TextView pl = t("Lie flat 90 s, stand at the cue, stand still 90 s. Heart-rate rise at 15 s, the 30:15 ratio and the HRV change. Stays on the phone; also offered by the morning reminder.", 12, MUT, 400); pl.setLineSpacing(0, 1.2f); mid.addView(pl, lp(-2, -2, 3));      // 0.147.0 TS (was)
                TextView pl = t("Lie flat 90 s, stand at the cue, stand still 90 s. Heart-rate rise at 15 s, the 30:15 ratio and the HRV change. Stays on the phone; also offered by the morning reminder. If you feel dizzy or faint when you stand, sit or lie down at once.", 12, MUT, 400); pl.setLineSpacing(0, 1.2f); mid.addView(pl, lp(-2, -2, 3));      // 0.147.0 TS
                row.addView(mid, new LinearLayout.LayoutParams(0, -2, 1f));
                TextView go = pill("Start", BLUE, DARK); go.setPadding(dp(18), 0, dp(18), 0);
                go.setOnClickListener(v -> { if (dd[0] != null) dd[0].dismiss(); startRun("G"); });
                LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(-2, dp(42)); gp.leftMargin = dp(10); row.addView(go, gp);
                box.addView(row, lp(-1, -2, 8));
            }
            {                                                                               // 0.78.0 TRI-GO: one tap starts the reading in all installed copies at one shared time
                LinearLayout row = hrow(); row.setBackground(HealthViews.glass(a, 16)); row.setPadding(dp(16), dp(12), dp(12), dp(12));
                LinearLayout mid = new LinearLayout(a); mid.setOrientation(LinearLayout.VERTICAL);
                mid.addView(t("T   TRI-GO: start all three", 15, INK, 400), new LinearLayout.LayoutParams(-2, -2));
                needLine(mid, RunNeeds.of("T"));      // 0.119.0
                TextView pl = t("Starts the reading in copies A, B and C at one shared time, 30 s after the tap, so both hands can be on the clasps. The other copies open one after the other and this one comes back. Each copy needs its strap connected.", 12, MUT, 400); pl.setLineSpacing(0, 1.2f); mid.addView(pl, lp(-2, -2, 3));
                row.addView(mid, new LinearLayout.LayoutParams(0, -2, 1f));
                TextView go = pill("Start", BLUE, DARK); go.setPadding(dp(18), 0, dp(18), 0);
                go.setOnClickListener(v -> { if (dd[0] != null) dd[0].dismiss(); BpCapture.before(a, () -> a.triGo()); });      // 0.104.0: the cuff question comes before the shared start time is fixed
                LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(-2, dp(42)); gp.leftMargin = dp(10); row.addView(go, gp);
                box.addView(row, lp(-1, -2, 8));
            }
            // 0.147.0 B1 begin
            for (final String gid : new String[] { "H", "I", "X" }) {      // B1 / X1 on the guided-run framework (runs H / I / X, badge LAB H / I / X, out of every usual)
                final GuidedRun.Def gd = GuidedRun.byId(gid);
                LinearLayout row = hrow(); row.setBackground(HealthViews.glass(a, 16)); row.setPadding(dp(16), dp(12), dp(12), dp(12));
                LinearLayout mid = new LinearLayout(a); mid.setOrientation(LinearLayout.VERTICAL);
                mid.addView(t(gid + "   " + gd.title.substring(3) + ("X".equals(gid) ? " (3 min)" : " (2 min)"), 15, INK, 400), new LinearLayout.LayoutParams(-2, -2));
                TextView pl = t(gd.setup + " " + gd.safety, 12, MUT, 400); pl.setLineSpacing(0, 1.2f); mid.addView(pl, lp(-2, -2, 3));
                row.addView(mid, new LinearLayout.LayoutParams(0, -2, 1f));
                TextView go = pill("Start", BLUE, DARK); go.setPadding(dp(18), 0, dp(18), 0);
                go.setOnClickListener(v -> { if (dd[0] != null) dd[0].dismiss(); if ("X".equals(gid)) gecgType147(); else startRun(gid); });
                LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(-2, dp(42)); gp.leftMargin = dp(10); row.addView(go, gp);
                box.addView(row, lp(-1, -2, 8));
            }
            // 0.147.0 B1 end
            for (final String lrun : RunNeeds.grouped(TriGo.RUNS)) {                        // 0.88.0: lead runs = TRI-GO with a tag and a wearing text; the copies write lead_run / lead_role into their notes; 0.119.0: hands only first
                LinearLayout row = hrow(); row.setBackground(HealthViews.glass(a, 16)); row.setPadding(dp(16), dp(12), dp(12), dp(12));
                LinearLayout mid = new LinearLayout(a); mid.setOrientation(LinearLayout.VERTICAL);
                mid.addView(t(TriGo.runTitle(lrun), 15, INK, 400), new LinearLayout.LayoutParams(-2, -2));
                needLine(mid, RunNeeds.of(lrun));      // 0.119.0
                // was: TextView pl = t(TriGo.runHow(lrun) + " Starts all copies together 30 s after the tap." + LeadCue.sheetLine(LeadRun.CONTACT_TIMED, LeadPull.AUTO, TriGo.STOP_S, LeadRun.capS(TriGo.STOP_S)), 12, MUT, 400); pl.setLineSpacing(0, 1.2f); mid.addView(pl, lp(-2, -2, 3));      // 0.108.0: the run's length and the automatic pulls (LeadCue.sheetLine)      // 0.155.0 CHEST3 (was)
                TextView pl = t(TriGo.runHow(lrun) + " Starts all copies together 30 s after the tap." + LeadCue.sheetLine(LeadRun.CONTACT_TIMED, LeadPull.AUTO, LeadClip.stopS(lrun), LeadRun.capS(LeadClip.stopS(lrun))), 12, MUT, 400); pl.setLineSpacing(0, 1.2f); mid.addView(pl, lp(-2, -2, 3));      // 0.108.0: the run's length and the automatic pulls (LeadCue.sheetLine)      // 0.155.0 CHEST3
                row.addView(mid, new LinearLayout.LayoutParams(0, -2, 1f));
                TextView go = pill("Start", BLUE, DARK); go.setPadding(dp(18), 0, dp(18), 0);
                go.setOnClickListener(v -> { if (dd[0] != null) dd[0].dismiss(); leadStart(lrun); });
                LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(-2, dp(42)); gp.leftMargin = dp(10); row.addView(go, gp);
                box.addView(row, lp(-1, -2, 8));
            }
            if (pr.getBoolean("research_lab_s", false)) {      // 0.51.0: behind You > Settings > Research
                LinearLayout row = hrow(); row.setBackground(HealthViews.glass(a, 16)); row.setPadding(dp(16), dp(12), dp(12), dp(12));
                LinearLayout mid = new LinearLayout(a); mid.setOrientation(LinearLayout.VERTICAL);
                mid.addView(t("S   Simulator and scale lab", 15, INK, 400), new LinearLayout.LayoutParams(-2, -2));
                needLine(mid, RunNeeds.of("S"));      // 0.119.0
                TextView pl = t("Phone-audio runs straight to the strap (wiring check, meter calibration, tones, ECG scenarios, AF replay) and the divider runs (MG_simulator_test_v3.pdf).", 12, MUT, 400); pl.setLineSpacing(0, 1.2f); mid.addView(pl, lp(-2, -2, 3));
                row.addView(mid, new LinearLayout.LayoutParams(0, -2, 1f));
                TextView go = pill("Open", BLUE, DARK); go.setPadding(dp(18), 0, dp(18), 0);
                go.setOnClickListener(v -> { if (dd[0] != null) dd[0].dismiss(); if (sim == null) sim = new SimLabSheet(this, a); sim.openChooser(); });
                LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(-2, dp(42)); gp.leftMargin = dp(10); row.addView(go, gp);
                box.addView(row, lp(-1, -2, 8));
            }
            TextView cue = chip("Test the cue (buzz, beep, voice)"); cue.setOnClickListener(v -> testCue());
            box.addView(cue, lp(-1, -2, 14));
            dd[0] = sheet("Lab", box); dd[0].show();
        } catch (Throwable e) { fail("lab sheet", e); }
    }

    /** 0.119.0: the badge of what a run needs under its title (nothing for an unknown code). */
    void needLine(LinearLayout mid, RunNeeds.Need n) {
        if (n == null || !n.shown()) return;
        TextView x = t(n.line(), 12, n.kind == RunNeeds.HANDS ? HealthViews.TEAL : n.kind == RunNeeds.WIRE ? GOLD : HealthViews.ROSE, 600); x.setLineSpacing(0, 1.2f); mid.addView(x, lp(-2, -2, 3));
    }

    /** 0.98.0: a lead run from the Lab. L6 asks for the chest site first (V1 to V6); every run asks for a cuff reading first when there is none from the last 20 minutes. 0.119.0: L12 asks for the chest pair. */
    void leadStart(final String lrun) {
        // was: if (LeadPads.chest(lrun)) { a.triGo(lrun); return; }      // wired up and lying down: no cuff question      // 0.154.0 PADS      // 0.155.0 RVFIX (was)
        if (LeadPads.is(lrun)) { a.triGo(lrun); return; }      // wired up (and, after the wire check, lying down): no cuff question      // 0.154.0 PADS      // 0.155.0 RVFIX
        if ("LB".equals(lrun)) {      // 0.136.0: the Bridge, lying down: where B is taped (LBV1 .. LBV6); "LB" alone is never a run
            final String[] items = new String[TriGo.LB_RUNS.length];
            for (int i = 0; i < items.length; i++) items[i] = TriGo.lbWhere("V" + (i + 1));
            new android.app.AlertDialog.Builder(a).setTitle("Where is strap B taped?").setItems(items, (dlg, which) -> cuffThen(() -> a.triGo(TriGo.LB_RUNS[which]))).setNegativeButton("Cancel", null).show();
            return;
        }
        if ("L12".equals(lrun)) {
            final String[] items = new String[TriGo.PAIRS.length];
            for (int i = 0; i < items.length; i++) items[i] = TriGo.pairText(TriGo.PAIRS[i]) + ": strap C (left index) at " + TriGo.pairC(TriGo.PAIRS[i]) + ", strap B (right index) at " + TriGo.pairB(TriGo.PAIRS[i]);
            new android.app.AlertDialog.Builder(a).setTitle("Which chest pair?").setItems(items, (dlg, which) -> cuffThen(() -> a.triGo(TriGo.PAIRS[which]))).setNegativeButton("Cancel", null).show();
            return;
        }
        if ("L6".equals(lrun)) {
            final String[] items = new String[6];
            for (int i = 0; i < 6; i++) items[i] = TriGo.siteWhere("V" + (i + 1));
            new android.app.AlertDialog.Builder(a).setTitle("Where is the chest strap?").setItems(items, (dlg, which) -> cuffThen(() -> a.triGo("L6V" + (which + 1)))).setNegativeButton("Cancel", null).show();
            return;
        }
        cuffThen(() -> a.triGo(lrun));
    }

    /** 0.98.0: runs go() at once when a cuff reading was typed in the last 20 minutes; otherwise offers to type one first. */
    private void cuffThen(final Runnable go) {
        if (BpCapture.offerOn(a)) { BpCapture.before(a, go); return; }      // 0.104.0: the lead runs ask on the same rule as every other ECG (10 minutes); with the switch off, the 0.98.0 question below
        try {
            java.util.List<BpCapture.Cap> caps = BpCapture.load(a.getExternalFilesDir(null));
            long now = System.currentTimeMillis();
            if (!caps.isEmpty() && now - caps.get(caps.size() - 1).ms < BpLog.SITTING_MS) { go.run(); return; }
            new android.app.AlertDialog.Builder(a).setTitle("Cuff reading first?")
                    .setMessage("No cuff reading in the last 20 minutes. Sit for 5 minutes, take one, type it in, then start the run.")
                    .setPositiveButton("Add cuff reading", (x, y) -> BpCapture.show(a, null, "before a lead run"))
                    .setNeutralButton("Start run", (x, y) -> go.run())
                    .setNegativeButton("Cancel", null).show();
        } catch (Throwable e) { go.run(); }
    }

    /** ONE tap: arms the test (posture Table, strap position Wrist, the place stays as it was), cancels the 5 s auto-start and runs its own 5 s get-ready pill, then presses START. */
    void startRun(final String id) {
        if (running) return;
        BpCapture.before(a, new Runnable() { @Override public void run() { startRunNow(id); } });      // 0.104.0: the cuff question first (straight on when the switch is off or a cuff reading is fresh)
    }
    private boolean cuffTap, cuffRecv;      // 0.104.0: this touch on START is being asked; this reading's start came from another copy's TRI-GO (no question after it)
    private boolean cuffDue() { try { return BpLog.beforeDue(BpCapture.offerOn(a), System.currentTimeMillis(), BpCapture.askedMs, BpCapture.load(dir())); } catch (Throwable e) { return false; } }
    private void startRunNow(final String id) {
        try {
            if (running) return;
            GuidedRun.Def d = GuidedRun.byId(id); if (d.id.isEmpty()) return;
            a.cancelAutoCountdown();      // 0.107.0 review fix: first, so a cancelled lead-run start puts its settings back BEFORE this run clears the position tag
            String tg = "G".equals(id) ? "Lying" : "Table";      // 0.54.0: run G is the lying-to-standing test
            pr.edit().putString("run_id", id).putLong("run_armed_ms", System.currentTimeMillis()).putString("reading_tag", tg).putString("reading_tag_last", tg).putLong("reading_tag_ms", System.currentTimeMillis()).putString("position_tag", "").apply();
            a.readingTag = tg; a.positionTag = ""; refreshSummary();
            readyCancelled = false; readyLeft = 5; initTts();
            cuePill.setVisibility(View.VISIBLE); cueView.setText("Get ready: 5 s  \u00b7  " + d.title + "  (tap to cancel)"); cueLine.set(0f);
            h.removeCallbacks(readyTick); h.post(readyTick);
        } catch (Throwable e) { fail("start run", e); }
    }
    private final Runnable readyTick = new Runnable() { @Override public void run() {
        try {
            if (running) return;
            if (readyCancelled) { readyLeft = 0; return; }
            GuidedRun.Def d = GuidedRun.byId(pref("run_id", ""));
            if (readyLeft <= 0) { readyLeft = 0; if (start != null && start.getText().toString().startsWith("START")) start.performClick(); else if (cuePill != null) cuePill.setVisibility(View.GONE); return; }
            if (cueView != null) cueView.setText("Get ready: " + readyLeft + " s  \u00b7  " + d.title + "  (tap to cancel)");
            readyLeft--; h.postDelayed(this, 1000L);
        } catch (Throwable e) { fail("get ready", e); }
    } };

    // ------------------------------------------------------------------ latest reading, next test
    private static float gradeFrac(String g) { switch (g == null || g.isEmpty() ? '?' : g.charAt(0)) { case 'A': return 1f; case 'B': return 0.75f; case 'C': return 0.5f; case 'D': return 0.25f; default: return 0f; } }
    private static double num(String s) { try { return Double.parseDouble(s.trim()); } catch (Throwable e) { return Double.NaN; } }

    void refreshLatest() {
        try {
            if (statusCard == null) return;
            List<NewLookActivity.Rep> reps = a.loadReports();
            stTitle.setTextColor(INK);
            if (reps.isEmpty()) {
                latestFile = null; lastHr = "";
                stTitle.setText("No reading yet"); stSub.setText("Press START ECG to take your first one."); stPill.setVisibility(View.GONE); statusCard.setOnClickListener(null);
                setRing(0, 0f, ROSE, "--", "HEART RATE", "last reading"); setRing(1, 0f, BLUE, "--", "HRV", "RMSSD, ms"); setRing(2, 0f, VIOLET, "--", "GRADE", "report quality"); drawRings();
                return;
            }
            final NewLookActivity.Rep r = reps.get(0);
            latestFile = r.file; latestStart = ProReportMaker.unixOf(r.file);
            lastHr = "-".equals(r.hr) ? "" : r.hr;
            if (mode != REST) return;
            // was: stTitle.setText("Latest reading  \u00b7  " + r.dateText); stSub.setText(r.summary());      // 0.151.0 SAFELINE (was)
            final String nc = SafeWords151.under(r.rhythm); final String sum = r.summary() + (nc.isEmpty() ? "" : "\n" + nc); stTitle.setText("Latest reading  \u00b7  " + r.dateText); stSub.setText(sum);      // 0.151.0 SAFELINE
            try {      // 0.117.0 (F2 / F3): the report's own summary colour and first heart sentence (reports from 0.117.0 on)
                String[] lm = MeaningBridge.latest(NewLookActivity.readHead(r.file, 12000));
                if (lm != null && lm.length >= 2 && lm[1] != null && !lm[1].isEmpty()) {
                    int dc = "green".equals(lm[0]) ? GREEN : "amber".equals(lm[0]) ? GOLD : "red".equals(lm[0]) ? ROSE : MUT;
                    // was: android.text.SpannableStringBuilder sb = new android.text.SpannableStringBuilder(r.summary()).append("\n");      // 0.151.0 SAFELINE (was)
                    android.text.SpannableStringBuilder sb = new android.text.SpannableStringBuilder(sum).append("\n");      // 0.151.0 SAFELINE
                    int s0 = sb.length(); sb.append("\u25cf  "); sb.setSpan(new android.text.style.ForegroundColorSpan(dc), s0, sb.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    sb.append(lm[1]); stSub.setText(sb);
                }
            } catch (Throwable ignored) { }
            if (UxKit.research(a)) { stPill.setVisibility(View.VISIBLE); SendFlow.attach(a, stPill, latestStart, r.file); } else stPill.setVisibility(View.GONE);      // 0.117.0 (F5): Send (zip) is a research item
            statusCard.setOnClickListener(v -> a.openReport(r.file));
            double hrv = num(r.hrv);
            setRing(0, hrFrac(lastHr), ROSE, lastHr.isEmpty() ? "--" : lastHr, "HEART RATE", "last reading");
            setRing(1, clamp01(hrv / 100.0), BLUE, "-".equals(r.hrv) ? "--" : r.hrv, "HRV", "RMSSD, ms");
            setRing(2, gradeFrac(r.grade), r.gradeColor(), "?".equals(r.grade) ? "--" : r.grade, "GRADE", "report quality");
            drawRings();
        } catch (Throwable e) { fail("latest reading", e); }
    }

    void refreshNext() {
        try {
            LabTests.Result res = LabTests.done(dir());
            nextId = LabTests.next(res, LabTests.hourNow());
            if (labVal != null) labVal.setText(String.format(Locale.UK, "A %d  B %d  C %d  D %d  of 2  \u203a", res.n[0], res.n[1], res.n[2], res.n[3]));
            if (nextCard == null) return;
            if (nextId.isEmpty() || running || mode == RUN || !UxKit.research(a)) { nextCard.setVisibility(View.GONE); return; }      // 0.117.0 (F4): the Lab's next test is a research item
            nextText.setText(nextId + "   " + LabTests.name(nextId)); nextPlain.setText(LabTests.plain(nextId)); nextCard.setVisibility(View.VISIBLE);
        } catch (Throwable e) { fail("next test", e); }
    }

    /** Called every 500 ms by NewLookActivity while the screen is at rest. */
    void tickRest() {
        if (running) return;
        long now = System.currentTimeMillis(); if (now - lastRestMs < 30000L) return; lastRestMs = now;
        refreshNext(); updateLink();
    }

    // ------------------------------------------------------------------ running state
    /** Called by NewLookActivity when START / STOP flips. */
    void onRunning(boolean nowRunning) {
        if (nowRunning == running) return;
        boolean was = running; running = nowRunning;
        try {
            if (nowRunning && !was) {
                startMs = Live500.sessionMs > 0 && System.currentTimeMillis() - Live500.sessionMs < 8000 ? Live500.sessionMs : System.currentTimeMillis();
                try { a.leadPullPillOff(); } catch (Throwable ignored) { }      // 0.108.0: the "Full pulls" pill of an earlier run leaves the page
                try { cueLines = 2; if (cueView != null) { cueView.setMaxLines(2); cueView.setTextSize(15); } } catch (Throwable ignored) { }      // 0.107.0: a new reading's cue starts with the pill's own look (a lead run widens it again)
                afeFor = -1L;      // 0.116.0 (N1): a new reading: its own check decides the banner
                coach.reset(); coachKind = CoachRules.NONE;      // 0.117.0 (F6)
                cancelStop(false); noisyRun = 0; calmRun = 0; autoCleanSec = 0; longNoisy = 0; noisyPrompted = false; autoCleanOn = false; autoStopped = false; stopReason = 0; standCueMs = 0L; cueLog = ""; lastOut = null; lastBands = null; LiveMeasure.clear(); readyCancelled = true; readyLeft = 0; detailsOpen = false;
                applyDisplayPrefs();
                if (rings != null) rings.setPulse(0);                                        // 0.44.0: the heart-rate number pulses at each detected R
                if (avgView != null) avgView.set(null);
                String rid = pref("run_id", ""); if (!rid.isEmpty() && pr.getLong("run_armed_ms", 0L) + 90000L < System.currentTimeMillis()) { rid = ""; pr.edit().putString("run_id", "").apply(); }
                GuidedRun.Def d = GuidedRun.byId(rid);
                guidedThisRun = !d.id.isEmpty(); runStopSec = d.stopSec; MainActivity.imuPlannedSec = d.stopSec;
                if (!d.id.isEmpty()) { cueCount = 0; initTts(); guide.start(d, startMs, sink); cuePill.setVisibility(View.VISIBLE); cueView.setText("Keep still and relaxed"); cueLine.set(0f); } else { guide.cancel(); cuePill.setVisibility(View.GONE); }
                setRing(0, 0f, ROSE, "--", "HEART RATE", "live"); setRing(1, 0f, BLUE, "--", "NOISE", "\u00b5V, good up to 27"); setRing(2, 0f, VIOLET, "0%", "STRAP CHECK", "its own analysis"); drawRings();
                stTitle.setText("Settling"); stTitle.setTextColor(INK); stSub.setText("The strap needs about 12 s.");
                if (scrollRef != null) scrollRef.post(new Runnable() { @Override public void run() { try { scrollRef.scrollTo(0, 0); } catch (Throwable ignored) { } } });
                ReadingNotes.put(dir(), startMs / 1000L, "app", appVer());
                try {                                                                          // 0.53.6: the battery pack (PackWatch): a warning, never a gate, and a note with every reading
                    // 0.135.0 (STABILITY): PackWatch.lastRecord reads the day log (it waited for the database on the main thread at every reading start): it runs on the
                    // daylog-bg thread and the note, the toast and the status line come back to the main thread as before (the status line only while this reading runs)
                    final android.content.Context pkApp = a.getApplicationContext(); final java.io.File pkDir = dir(); final long pkStart = startMs;
                    DayLog.bg(new Runnable() { @Override public void run() {
                        final long[] pk = PackWatch.lastRecord(pkApp);
                        h.post(new Runnable() { @Override public void run() {
                            try {
                                ReadingNotes.put(pkDir, pkStart / 1000L, "pack_last_record", pk == null ? "unknown" : pk[0] + "@" + pk[1] + "s");
                                String pw = PackWatch.warning(pk); if (pw != null) { a.toast(pw); if (stSub != null && running && startMs == pkStart) stSub.setText(pw); }
                            } catch (Throwable ignored) { }
                        } });
                    } });
                } catch (Throwable ignored) { }
                try { String lr = a.takeLeadRun(); if (!lr.isEmpty()) {                          // 0.88.0: lead runs L1 / L2 / L3 (TRI-GO with a tag)
                    String letter = TriGo.suffix(a.getPackageName());
                    ReadingNotes.put(dir(), startMs / 1000L, "lead_run", lr); ReadingNotes.put(dir(), startMs / 1000L, "lead_copy", letter); ReadingNotes.put(dir(), startMs / 1000L, "lead_role", TriGo.role(lr, letter)); if (!TriGo.site(lr).isEmpty()) ReadingNotes.put(dir(), startMs / 1000L, "lead_site", TriGo.site(lr)); LeadRun.begin(a, this, lr, startMs); } else LeadRun.clear(); } catch (Throwable ignored) { }      // 0.104.0: an ordinary reading never inherits a lead run (one whose page was destroyed before its end)
                ReadingNotes.put(dir(), startMs / 1000L, "strap_hp_fc_hz", EcgScenario.note());      // 0.79.0: the strap model the headline QT of this reading uses
                ReadingNotes.put(dir(), startMs / 1000L, "uv_per_count", String.format(Locale.US, "%.8f", ScaleSetting.uv()));      // 0.53.0: the scale every microvolt note of this reading uses (earlier readings: 0.0621); 0.116.0: 8 decimals (%.5f printed 0.06358 for 0.0635783 too)
                try { ConsoleCatalog.begin(dir(), startMs / 1000L); } catch (Throwable ignored) { }      // 0.51.0: new console templates are counted per reading
                try {                                                                          // 0.104.0: the cuff reading of the last 10 minutes is this ECG's "before" reading (not for Lab S runs)
                    cuffRecv = a.takeTriRecv();
                    if (!simRun && BpCapture.offerOn(a)) { BpCapture.Cap cb = BpCapture.claimBefore(dir(), startMs); if (cb != null) ReadingNotes.put(dir(), startMs / 1000L, "bp_before", BpLog.noteVal(cb)); }
                } catch (Throwable ignored) { }
                if (simRun && sim != null) ReadingNotes.put(dir(), startMs / 1000L, "run", "S" + sim.mode);
                ReadingNotes.put(dir(), startMs / 1000L, "where", pref("where_tag", ""));
                ReadingNotes.put(dir(), startMs / 1000L, "pos", a.positionTag);
                ReadingNotes.put(dir(), startMs / 1000L, "tag", a.readingTag);
                if (!(simRun && sim != null)) ReadingNotes.put(dir(), startMs / 1000L, "run", d.id);
                ReadingNotes.put(dir(), startMs / 1000L, "pro", Live500.pro ? "1" : "0");
                try { gecgStart147(); } catch (Throwable e) { fail("guided ecg start", e); }      // 0.147.0 B1: an armed guided ECG (breath hold / exercise) runs its cues in this reading
                applyMode(RUN);
            } else if (!nowRunning && was) {
                guide.cancel(); if (rings != null) rings.setPulse(-1); finishReading(); cancelStop(false);
                if (autoCleanOn) { autoCleanOn = false; try { Live500.setClean(pr.getBoolean("ecg_clean_view", false)); } catch (Throwable ignored) { } }
            }
        } catch (Throwable e) { fail("running change", e); }
        if (start != null && !nowRunning) start.setContentDescription("Start ECG reading");
    }

    // ------------------------------------------------------------------ per-second update (from NewLookActivity.contactTick)
    // 0.99.0: the extra minute for a cuff reading. The cuff log is read at most every 10 s (not every tick); cuff_extra in labrador_ecg_control (default on) switches it off.
    private long cuffCapsAt; private java.util.List<BpCapture.Cap> cuffCaps;
    private long cuffExtra(long now) {
        try {
            if (!pr.getBoolean("cuff_extra", true) || guide.active() || LeadRun.active() || Live500.startMs <= 0L) return 0L;
            if (cuffCaps == null || now - cuffCapsAt > 10000L) { cuffCaps = BpCapture.load(a.getExternalFilesDir(null)); cuffCapsAt = now; }
            return BpLog.extraMs(true, Live500.startMs, now, cuffCaps);
        } catch (Throwable e) { return 0L; }
    }

    void update(boolean isRunning, boolean live) {
        try {
            if (isRunning != running) onRunning(isRunning);
            // was: if (!isRunning) return;      // 0.155.0 LABUNDO (was)
            if (!isRunning) { simLeftover155(); return; }      // 0.155.0 LABUNDO
            long now = System.currentTimeMillis(); long el = now - Live500.startMs;
            if (simRun && sim != null && sim.active) { try { if (sim.tick(el, startMs) && start != null && start.getText().toString().startsWith("STOP")) { stopReason = 2; start.performClick(); return; } } catch (Throwable e) { fail("scale lab tick", e); } }
            double[] b = LiveBands.rms(); lastBands = b;
            double est = Live500.meanBeatNoiseEstimate(), nz = Live500.recentNoise(3);
            // the signal light is the status card; the strap's own check is its second line
            String txt; int colr; double n825 = b[1];
            if (!Double.isNaN(n825)) {
                // 0.46.0: noise above 40 uV for a whole minute: say what to do (a prompt only; nothing is stopped)
                if (n825 > 40) longNoisy++; else if (n825 < 30) longNoisy = 0;
                if (longNoisy >= 60 && !noisyPrompted && !guide.active()) { noisyPrompted = true; try { a.toast("Still noisy after a minute: let go, shake out your hand, rest the whole forearm for a minute, then press STOP and start again"); } catch (Throwable ignored) { } }
                boolean userClean = pr.getBoolean("ecg_clean_view", false);
                if (!autoCleanOn && !userClean) { if (n825 > 40) { if (++noisyRun >= 6) { autoCleanOn = true; calmRun = 0; Live500.setClean(true); } } else noisyRun = 0; }
                else if (autoCleanOn) { autoCleanSec++; if (n825 < 30) { if (++calmRun >= 12) { autoCleanOn = false; noisyRun = 0; calmRun = 0; Live500.setClean(userClean); } } else calmRun = 0; }
            }
            // 0.117.0 (F6): ONE coach (CoachRules: enter / stay levels, onset and release times, 3 s minimum show) for the classic status line and the live tip card
            try { coachKind = coach.step(coachSnap(now, el, n825, nz)); } catch (Throwable e) { fail("coach", e); }
            String[] ct = coachText(coachKind); txt = "\u25cf  " + ct[0]; colr = coachColour(coachKind);
            final boolean resU = UxKit.research(a);
            { String[] cq = cueText(coachKind, Live500.CUE.showing(), resU, Live500.CUE.decidedMedian); if (cq != null) { txt = "\u25cf  " + cq[0]; colr = ROSE; } }      // 0.144.0 EARLYCUE: the early cue over NOISY or calmer hints
            // was: { String[] c7 = cue147(coachKind, resU); if (c7 != null) { txt = "\u25cf  " + c7[0]; colr = cueColour147(c7); } }      // 0.147.0 C2: ONE start cue (no contact / likely fail / unreadable) over the early cue's words      // 0.155.0 PADWORDS (was)
            { String[] c7 = LeadPads.is(LeadRun.runNow()) ? null : cue147(coachKind, resU); if (c7 != null) { txt = "\u25cf  " + c7[0]; colr = cueColour147(c7); } }      // 0.147.0 C2: ONE start cue (no contact / likely fail / unreadable) over the early cue's words      // 0.155.0 PADWORDS
            int pg = Live500.lastProgress, cd = Live500.lastCode; String strap = "";
            // was: if (cd != 0 && pg == 100) strap = resU ? "Strap's own check (research): " + StrapVerdict.describe(cd, Live500.lastAvgHr, Live500.lastMask) : Labels.strapCheck(cd, Live500.lastAvgHr, Live500.lastMask);      // 0.144.0 HRTEXT (was)
            if (cd != 0 && pg == 100) strap = resU ? "Strap's own check (research): " + StrapVerdict.describe(cd, Live500.lastAvgHr, Live500.lastMask, Labels.ecgHr(Live500.medianRrS())) : Labels.strapCheck(cd, Live500.lastAvgHr, Live500.lastMask, Labels.ecgHr(Live500.medianRrS()));      // 0.144.0 HRTEXT: the ECG's heart rate beside the strap's byte
            else if (pg <= 100) strap = (resU ? "Strap's own check: analysing " : "The strap's rhythm check: ") + pg + " %" + (resU && Live500.lastMask != 0 ? " (" + StrapVerdict.reasons(Live500.lastMask) + ")" : "");
            { int[] lv147 = liveVerdict147(pg, cd, Live500.lastAvgHr, Live500.lastMask, Live500.verdictMs, Live500.verdictCode, Live500.verdictHr, Live500.verdictMask);      // 0.147.0 S10: the verdict as latched at its record
              if (lv147 != null && !(cd != 0 && pg == 100)) strap = resU ? "Strap's own check (research): " + StrapVerdict.describe(lv147[0], lv147[1], lv147[2], Labels.ecgHr(Live500.medianRrS())) : Labels.strapCheck(lv147[0], lv147[1], lv147[2], Labels.ecgHr(Live500.medianRrS())); }      // 0.147.0 S10: kept after a later contact break (the 0.144.0 line above shows the frame's own at progress 100)
            stTitle.setText(txt); stTitle.setTextColor(colr); stSub.setText(strap); strapLine.setText(strap);
            if (!Double.isNaN(b[1])) {
                String bt = noiseLine(b[1]) + (UxKit.research(a) ? String.format(Locale.UK, "\nBetween beats by band: 8-25 Hz %.0f  \u00b7  25-48 Hz %.0f  \u00b7  50 Hz %.0f  \u00b7  drift %.0f \u00b5V", b[1], b[2], b[3], b[0]) : "");      // 0.117.0: "Signal noise 27 µV (good up to 27 µV)"; the bands in Research mode
                String hint = LiveBands.hint(b, lastOut != null && !Double.isNaN(lastOut.rUv) ? lastOut.rUv : Double.NaN);
                if (hint == null && b[1] > 40) hint = "Broadband noise (muscle or vibration): relax the hand, rest the forearm, keep still";
                bandsView.setText(bt + (hint != null && b[1] > 27 ? "\n" + hint : "") + (autoCleanOn ? "\nDisplay smoothing raised while the signal is noisy (the recording is not changed)" : "") + (longNoisy >= 60 ? "\nStill noisy: let go, shake out your hand, rest the whole forearm for a minute, then stop and start again" : "") + (LiveMotion.fresh(now) ? (LiveMotion.moving() ? "\nMotion sensor: your arm is moving: hold still (a step in the trace is likely)" : "\nMotion sensor: still") : "") + (RingGuard.active(now) ? "\nPhone vibration detected (a ring or buzz): a step in the trace is likely, and the seconds are marked. Turn the phone to Do Not Disturb." : ""));
            } else bandsView.setText("Noise by band appears after about 10 s of beats");
            updateTarget(est);
            // the three rings: live heart rate, noise in the QRS band, the strap's own check (0 to 100 %)
            double rrS = Live500.medianRrS();
            String hrNow = Double.isNaN(rrS) ? "--" : String.valueOf(Math.round(60.0 / rrS));
            double nv = !Double.isNaN(n825) ? n825 : nz;
            int ncol = Double.isNaN(nv) ? MUT : nv <= 27 ? GREEN : nv <= 40 ? GOLD : ROSE;
            setRing(0, hrFrac(hrNow), ROSE, hrNow, "HEART RATE", "live");
            setRing(1, Double.isNaN(nv) ? 0f : clamp01(1.0 - nv / 60.0), ncol, Double.isNaN(nv) ? "--" : String.format(Locale.UK, "%.0f", nv), "NOISE", Double.isNaN(nv) || nv <= 27 ? "\u00b5V, good up to 27" : nv <= 40 ? "\u00b5V, a little high" : "\u00b5V: relax the hand");      // 0.81.0 (decode log 418.6); 0.117.0: no population "usual" (his own is on Trends)
            setRing(2, clamp01(Math.min(100, pg) / 100.0), VIOLET, Math.min(100, pg) + "%", "STRAP CHECK", cd != 0 && pg == 100 ? "result " + cd : "its own analysis");
            drawRings();
            greetView.setText(String.format(Locale.UK, "ECG  \u00b7  %d:%02d", el / 60000, (el / 1000) % 60) + (cuffExtra(now) > 0L && el < 150000L ? "  \u00b7  cuff reading now? it takes a minute" : ""));      // 0.99.0
            try { live2Update(el, live, n825, nz, rrS); } catch (Throwable e) { fail("live screen", e); }      // 0.93.0
            keepGraph();      // 0.107.0: the live ECG card above the STOP bar
            // averaged beat
            LiveMeasure.request();
            LiveMeasure.Out o = LiveMeasure.last();
            if (o != null && o != lastOut) { lastOut = o; avgView.set(o); avgCard.setVisibility(View.VISIBLE); avgText.setText(avgLine(o)); }
            if (guide.active() && runStopSec > 0 && cueLine != null) cueLine.set(el / (runStopSec * 1000f));
            // auto-stop (not during a guided run)
            LeadRun.tick(a, this, now, live);      // 0.104.0: a lead run has one fixed length (its own timer), no cuff minute and no auto-stop; the lift-stop below is unchanged
            boolean auto = pr.getBoolean("auto_stop", true) && !guide.active() && !LeadRun.active();
            int clean = Live500.cleanBeats();
            boolean enough = "enough".equals(pref("end_rule", "quality"));      // 0.54.0 idea 1: end when the data is banked
            long cuffX = cuffExtra(now);      // 0.99.0: a cuff reading takes about a minute: while one is owed the clock below runs a minute behind, so the reading runs a minute longer
            long elA = Math.max(0L, el - cuffX);
            // was: int endDec = enough ? ReadingEnd.decide(elA, Live500.q3Sec(), clean, Live500.verdictMs, Live500.hrvMs, now) : 0;      // 0.147.0 S12 (was)
            int endDec = enough ? ReadingEnd.decide(elA, Live500.q3Sec(), clean, Live500.verdictMs, hrvMsForEnd147(), now) : 0;      // 0.147.0 S12: no HRV wait after a result 2
            boolean quality = enough ? endDec == 1 : (!Double.isNaN(est) && est <= a.autoTargetValue() && clean >= CLEAN_MIN);
            boolean timeUp = enough ? endDec == 2 : elA > NewLookActivity.AUTO_MAX_MS;
            if (auto && !autoStopped && (enough ? (quality || timeUp) : elA > NewLookActivity.AUTO_MIN_MS && (quality || timeUp))) {
                autoStopped = true; stopReason = 1; endRuleUsed = enough ? (quality ? "enough" : "cap") : "quality";
                // was: a.toast(enough ? (quality ? String.format(Locale.UK, "Stopped: enough data (%d s good signal, %d clean beats)", Live500.q3Sec(), clean) : "Stopped at 5 minutes (" + ReadingEnd.waiting(Live500.q3Sec(), clean, Live500.verdictMs, Live500.hrvMs, now) + ")") : quality ? String.format(Locale.UK, "Stopped: report quality %.1f uV, %d clean beats", est, clean) : "Stopped at 5 minutes (report quality " + (Double.isNaN(est) ? "-" : String.format(Locale.UK, "%.1f", est)) + " uV, " + clean + " clean beats)");      // 0.147.0 S12 (was)
                a.toast(enough ? (quality ? String.format(Locale.UK, "Stopped: enough data (%d s good signal, %d clean beats)", Live500.q3Sec(), clean) : "Stopped at 5 minutes (" + ReadingEnd.waiting(Live500.q3Sec(), clean, Live500.verdictMs, hrvMsForEnd147(), now) + ")") : quality ? String.format(Locale.UK, "Stopped: report quality %.1f uV, %d clean beats", est, clean) : "Stopped at 5 minutes (report quality " + (Double.isNaN(est) ? "-" : String.format(Locale.UK, "%.1f", est)) + " uV, " + clean + " clean beats)");      // 0.147.0 S12
                if (start != null && start.getText().toString().startsWith("STOP")) start.performClick();
            }
            else if (!autoStopped && live && liftStopArmed() && Live500.openRun >= LIFT_STOP_S) {      // 0.45.0 (b): the fingers came off late in a reading: stop now instead of recording the lift
                autoStopped = true; stopReason = 3;
                a.toast(String.format(Locale.UK, "Stopped: fingers lifted (%d clean beats)", clean));
                if (start != null && start.getText().toString().startsWith("STOP")) start.performClick();
            }
            if (start == null || !start.getText().toString().startsWith("STOP")) return;      // 0.108.1: this tick stopped the reading (lead run, auto-stop, lift-stop; the engine set START ECG): never write STOP back
            if (start != null && running) { start.setText(String.format(Locale.UK, "STOP  \u00b7  %d:%02d", el / 60000, (el / 1000) % 60)); start.setContentDescription(String.format(Locale.UK, "Stop the reading. Tap once; it stops after 3 seconds unless you tap Stopping to cancel. %d minutes %d seconds so far.", el / 60000, (el / 1000) % 60)); }
            try {                                                                      // a spoken summary of the live graph for a screen reader
                String say = txt.replace("\u25cf  ", "");
                String desc = "Live ECG trace, 500 hertz. Tap for full screen. " + (Double.isNaN(rrS) ? "" : String.format(Locale.UK, "Heart rate %.0f beats a minute. ", 60.0 / rrS)) + say + ".";
                if (waveCardRef != null) for (int i = 0; i < waveCardRef.getChildCount(); i++) { View vv = waveCardRef.getChildAt(i); if (vv instanceof Live500View) vv.setContentDescription(desc); }
            } catch (Throwable ignored) { }
        } catch (Throwable e) { fail("update", e); }
    }

    // ------------------------------------------------------------------ 0.93.0: the live reading screen (mockup 07). Display only: it reads values the page already has.
    private GradientDrawable liveBg(int color) {
        GradientDrawable g = new GradientDrawable(); g.setColor((color & 0x00FFFFFF) | 0x1A000000); g.setCornerRadius(HealthViews.dp(a, 14)); g.setStroke(Math.max(1, dp(1)), (color & 0x00FFFFFF) | 0x66000000); return g;
    }

    private TextView livePill(String s, int color) {
        TextView x = t(s, 12, color, 500); x.setGravity(Gravity.CENTER); x.setSingleLine(true); x.setEllipsize(android.text.TextUtils.TruncateAt.END); x.setPadding(dp(12), 0, dp(12), 0);
        x.setBackground(liveBg(color)); return x;
    }

    private TextView statCard(LinearLayout row, String caption, boolean first) {
        LinearLayout c = new LinearLayout(a); c.setOrientation(LinearLayout.VERTICAL); c.setBackground(HealthViews.glass(a, 18)); c.setPadding(dp(12), dp(12), dp(12), dp(10));
        TextView cap = t(caption, 11, MUT, 500); cap.setLetterSpacing(0.06f); c.addView(cap);
        TextView val = t("--", 26, INK, 600); c.addView(val, lp(-2, -2, 2));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1f); if (!first) p.leftMargin = dp(8);
        row.addView(c, p); return val;
    }

    private void setStat(TextView v, String val, String unit) {
        if (v == null) return;
        android.text.SpannableStringBuilder sb = new android.text.SpannableStringBuilder(val);
        if (unit != null && !unit.isEmpty() && !"--".equals(val)) {
            int s0 = sb.length(); sb.append(" ").append(unit);
            sb.setSpan(new android.text.style.RelativeSizeSpan(0.5f), s0, sb.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            sb.setSpan(new android.text.style.ForegroundColorSpan(MUT), s0, sb.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        v.setText(sb);
    }

    /** A small round dot or a thin bar for the legend line. */
    private static final class MarkSpan extends android.text.style.ReplacementSpan {
        final int color, w, h, gap; final boolean dot;
        MarkSpan(int color, boolean dot, int w, int h, int gap) { this.color = color; this.dot = dot; this.w = w; this.h = h; this.gap = gap; }
        @Override public int getSize(android.graphics.Paint p, CharSequence t, int s, int e, android.graphics.Paint.FontMetricsInt fm) { return w + gap; }
        @Override public void draw(android.graphics.Canvas c, CharSequence t, int s, int e, float x, int top, int y, int bottom, android.graphics.Paint p) {
            int old = p.getColor(); p.setColor(color); float cy = (top + bottom) / 2f;
            if (dot) c.drawCircle(x + w / 2f, cy, w / 2f, p); else c.drawRect(x, cy - h / 2f, x + w, cy + h / 2f, p);
            p.setColor(old);
        }
    }

    private void legendMark(android.text.SpannableStringBuilder sb, int color, boolean dot, String label) {
        if (sb.length() > 0) sb.append("     ");
        int s0 = sb.length(); sb.append("​");
        sb.setSpan(new MarkSpan(color, dot, dp(dot ? 10 : 3), dp(dot ? 10 : 12), dp(6)), s0, sb.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        sb.append(label);
    }

    private void buildLive2(LinearLayout col) {
        live2 = new LinearLayout(a); live2.setOrientation(LinearLayout.VERTICAL); live2.setVisibility(View.GONE);
        LinearLayout pills = hrow(); pills.setGravity(Gravity.CENTER);
        live2Link = livePill("●  Strap linked", HealthViews.TEAL); live2Pill2 = livePill("Live ECG", BLUE);
        pills.addView(live2Link, new LinearLayout.LayoutParams(-2, dp(30)));
        LinearLayout.LayoutParams p2 = new LinearLayout.LayoutParams(-2, dp(30)); p2.leftMargin = dp(8); pills.addView(live2Pill2, p2);
        live2.addView(pills, lp(-1, -2, 4));
        live2Ring = new LiveRingView(a);
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-2, -2); rp.gravity = Gravity.CENTER_HORIZONTAL; rp.topMargin = dp(14); live2.addView(live2Ring, rp);
        live2Legend = t("", 12, MUT, 400); live2Legend.setGravity(Gravity.CENTER); live2Legend.setLineSpacing(0, 1.3f);
        live2.addView(live2Legend, lp(-1, -2, 12));
        LinearLayout stats = new LinearLayout(a); stats.setOrientation(LinearLayout.HORIZONTAL);
        // was: live2Hr = statCard(stats, "HEART RATE", true); live2Beats = statCard(stats, "CLEAN BEATS", false); live2Hrv = statCard(stats, "HRV SO FAR", false);      // 0.147.0 T2 (was)
        live2Hr = statCard(stats, "HEART RATE", true); live2Beats = statCard(stats, "CLEAN BEATS", false); live2Hrv = statCard(stats, "STRAP HRV", false);      // 0.147.0 T2: the strap's own value (last 31 kept intervals), not a running total
        // was: live2Hrv.setContentDescription("Heart rate variability so far, from the strap's own figure");      // 0.147.0 T2 (was)
        live2Hrv.setContentDescription("The strap's own heart rate variability: " + StrapBeatCheck.HRV_RULE);      // 0.147.0 T2
        live2.addView(stats, lp(-1, -2, 14));
        live2TipCard = glass(14);
        LinearLayout tr = hrow(); tr.setGravity(Gravity.TOP);
        live2TipIcon = t("!", 14, GOLD, 600); live2TipIcon.setGravity(Gravity.CENTER); tr.addView(live2TipIcon, new LinearLayout.LayoutParams(dp(26), dp(26)));
        LinearLayout tx = new LinearLayout(a); tx.setOrientation(LinearLayout.VERTICAL);
        live2TipT = t("", 15, INK, 500); live2TipB = t("", 12, MUT, 400); live2TipB.setLineSpacing(0, 1.2f);
        tx.addView(live2TipT); tx.addView(live2TipB, lp(-1, -2, 2));
        LinearLayout.LayoutParams txp = new LinearLayout.LayoutParams(0, -2, 1f); txp.leftMargin = dp(12); tr.addView(tx, txp);
        live2TipCard.addView(tr, new LinearLayout.LayoutParams(-1, -2));
        live2Restart = new Button(a); live2Restart.setText("Restart"); live2Restart.setAllCaps(false); live2Restart.setVisibility(View.GONE); live2Restart.setContentDescription("Restart the reading: stop it and start a new one");      // 0.147.0 C2
        live2Restart.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { restart147(); } }); live2TipCard.addView(live2Restart, lp(-1, -2, 8));      // 0.147.0 C2: the page's own stop, then start
        gecgTap = new Button(a); gecgTap.setAllCaps(false); gecgTap.setVisibility(View.GONE); gecgTap.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { gecgTap147(); } }); live2TipCard.addView(gecgTap, lp(-1, -2, 8));      // 0.147.0 B1: 'Breathing again' / 'Stopped'
        live2TipCard.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        live2.addView(live2TipCard, lp(-1, -2, 12));
        LinearLayout sc = glass(12); live2Strip = new LiveStripView(a); sc.addView(live2Strip, new LinearLayout.LayoutParams(-1, -2)); live2StripCard = sc;
        live2.addView(sc, lp(-1, -2, 12));
        TextView classic = t("Classic live view", 11, MUT, 400); classic.setGravity(Gravity.CENTER); classic.setPadding(dp(14), dp(12), dp(14), dp(12));
        classic.setContentDescription("Switch to the classic live view with the rings and the 500 Hz graph");
        classic.setOnClickListener(v -> { try { pr.edit().putBoolean("live_v2", false).apply(); applyMode(mode); a.toast("Classic live view. Switch back in Reading setup, Live screen while reading."); } catch (Throwable e) { fail("classic view", e); } });
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-2, -2); cp.gravity = Gravity.CENTER_HORIZONTAL; cp.topMargin = dp(4); live2.addView(classic, cp);
        col.addView(live2, lp(-1, -2, 4));
    }

    /** Shows the new screen while a reading runs (setting "live_v2", on by default) and hides the old header, status card and rings and the 500 Hz graph card; every other state is as before. */
    private void applyLive2(boolean run) {
        // was: boolean v2 = run && live2 != null && pr.getBoolean("live_v2", true);      // 0.147.0 B1 (was)
        boolean v2 = run && live2 != null && (pr.getBoolean("live_v2", true) || gecg != null);      // 0.147.0 B1 (review RISK-4): a guided ECG run (breath hold / exercise) always uses the v2 card, where its tap button is
        if (live2 != null) live2.setVisibility(v2 ? View.VISIBLE : View.GONE);
        int vis = v2 ? View.GONE : View.VISIBLE;
        if (headerRow != null) headerRow.setVisibility(vis);
        if (statusCard != null) statusCard.setVisibility(vis);
        if (rings != null) rings.setVisibility(vis);
        if (ringHint != null) ringHint.setVisibility(vis);
        if (v2 && waveHost != null) waveHost.setVisibility(View.GONE);
        if (v2) {
            live2Lap = 0; live2LinkMs = 0L; live2LinkLevel = -1; live2TipKind = -1; live2LegKey = ""; live2Sess = -1L;
            GuidedRun.Def d = GuidedRun.byId(guidedThisRun ? pref("run_id", "") : "");
            live2Pill2.setText(guidedThisRun && !d.id.isEmpty() ? d.title : "Live ECG");
        }
    }

    // 0.155.0 CONTACTOHM begin
    /** The rough contact line under the live hint, looked at every 5 seconds while there is contact; nothing for a good contact. True when it changed. It never stops or delays a reading. */
    private String live2Co155 = ""; private long live2CoMs155 = 0L;
    private boolean contact155(long now, boolean show) {
        if (show && Math.abs(now - live2CoMs155) < 5000L) return false;
        live2CoMs155 = now; double[] z = Live500.recentIQ155(); int k = show ? ContactOhm.kind(z[0], z[1], BaselineStore.appCopy()) : ContactOhm.UNKNOWN;
        String s = k == ContactOhm.ABOUT || k == ContactOhm.DRY || k == ContactOhm.WEAK ? ContactOhm.line(z, BaselineStore.appCopy()) : ""; boolean ch = !s.equals(live2Co155); live2Co155 = s; return ch;
    }
    // 0.155.0 CONTACTOHM end
    private void live2Update(long el, boolean live, double n825, double nz, double rrS) {
        if (live2 == null || live2.getVisibility() != View.VISIBLE) return;
        long now = System.currentTimeMillis();
        if (live2Sess != Live500.sessionMs) { live2Sess = Live500.sessionMs; live2Lap = 0; live2LegKey = ""; live2TipKind = -1; }
        boolean contact = live && Live500.everOn && Live500.openRun < 1;               // the same test as the old signal light
        double verdictS = LiveScreenLogic.since(Live500.sessionMs, Live500.verdictMs), hrvS = LiveScreenLogic.since(Live500.sessionMs, Live500.hrvMs);
        LiveScreenLogic.Ring r = LiveScreenLogic.ring(el / 1000.0, live2Lap, contact, verdictS, hrvS);
        live2Lap = r.lapS; live2Ring.set(r);
        String key = (Double.isNaN(verdictS) ? "-" : LiveScreenLogic.mmss(verdictS)) + "/" + (Double.isNaN(hrvS) ? "-" : LiveScreenLogic.mmss(hrvS));
        if (!key.equals(live2LegKey)) {
            live2LegKey = key;
            android.text.SpannableStringBuilder sb = new android.text.SpannableStringBuilder();
            legendMark(sb, MUT, true, "settling"); legendMark(sb, BLUE, true, "measuring");
            if (!Double.isNaN(verdictS)) legendMark(sb, GOLD, false, LiveScreenLogic.verdictLabel(verdictS));
            if (!Double.isNaN(hrvS)) legendMark(sb, HealthViews.TEAL, false, LiveScreenLogic.hrvLabel(hrvS));
            live2Legend.setText(sb);
        }
        setStat(live2Hr, LiveScreenLogic.hr(rrS), "bpm");
        setStat(live2Beats, String.valueOf(Live500.cleanBeats()), "");
        setStat(live2Hrv, LiveScreenLogic.hrv(Live500.hrvMs, Live500.hrvVal), "ms");
        int kind = coachKind;      // 0.117.0 (F6): the coach's hint (stepped once a second in update()), in place of LiveScreenLogic.tip
        String[] cq = cueText(kind, Live500.CUE.showing(), UxKit.research(a), Live500.CUE.decidedMedian); if (cq != null) kind = CUE_KIND;      // 0.144.0 EARLYCUE: the cue takes the card (a key of its own, so the card is redrawn when it comes and goes; coachColour gives rose, the icon '!')
        // was: { String[] c7 = cue147(coachKind, UxKit.research(a)); if (c7 != null) { cq = new String[] { c7[0], c7[1] }; kind = Integer.parseInt(c7[2]); } }      // 0.147.0 C2: the one start cue takes the card (its own key per cue)      // 0.155.0 PADWORDS (was)
        { String[] c7 = LeadPads.is(LeadRun.runNow()) ? null : cue147(coachKind, UxKit.research(a)); if (c7 != null) { cq = new String[] { c7[0], c7[1] }; kind = Integer.parseInt(c7[2]); } }      // 0.147.0 C2: the one start cue takes the card (its own key per cue)      // 0.155.0 PADWORDS
        if (live2Restart != null) { boolean rs = restartShown147(running, guide.active(), LeadRun.active(), Live500.CONTACT.restartState(), coachKind); int vis = rs ? View.VISIBLE : View.GONE; if (live2Restart.getVisibility() != vis) live2Restart.setVisibility(vis); }      // 0.147.0 C2: Restart only while the reading will probably fail with no contact, never in a guided or lead run (review BUG-3)
        // was: if (kind != live2TipKind) {      // 0.155.0 CONTACTOHM (was)
        boolean new155 = contact155(now, cq == null && contact); if (kind != live2TipKind || new155) {      // 0.155.0 CONTACTOHM
            live2TipKind = kind;
            // was: int c = coachColour(kind);      // 0.147.0 B1 (was)
            int c = kind == (int) LiveCue.KEY_GUIDED ? BLUE : coachColour(kind);      // 0.147.0 B1 (review NIT 2): a guided phase cue is not a warning
            live2TipIcon.setText(kind == CoachRules.GOOD || kind == CoachRules.ENOUGH ? "✓" : kind == CoachRules.SETTLING || kind == CoachRules.NONE ? "…" : "!"); live2TipIcon.setTextColor(c);
            GradientDrawable g = new GradientDrawable(); g.setShape(GradientDrawable.OVAL); g.setColor((c & 0x00FFFFFF) | 0x1A000000); g.setStroke(Math.max(1, dp(1)), (c & 0x00FFFFFF) | 0x66000000); live2TipIcon.setBackground(g);
            // was: String[] ct = coachText(kind); live2TipT.setText(ct[0]); live2TipB.setText(ct[1]); live2TipB.setVisibility(ct[1].isEmpty() ? View.GONE : View.VISIBLE);      // 0.144.0 EARLYCUE (was)
            // was: String[] ct = cq != null ? cq : coachText(kind); live2TipT.setText(ct[0]); live2TipB.setText(ct[1]); live2TipB.setVisibility(ct[1].isEmpty() ? View.GONE : View.VISIBLE);      // 0.144.0 EARLYCUE      // 0.155.0 CONTACTOHM (was)
            String[] ct = cq != null ? cq : coachText(kind); if (cq == null && !live2Co155.isEmpty()) ct = new String[] { ct[0], ct[1].isEmpty() ? live2Co155 : ct[1] + "\n" + live2Co155 }; live2TipT.setText(ct[0]); live2TipB.setText(ct[1]); live2TipB.setVisibility(ct[1].isEmpty() ? View.GONE : View.VISIBLE);      // 0.144.0 EARLYCUE      // 0.155.0 CONTACTOHM
        }
        if (now - live2LinkMs > 2000L) {
            live2LinkMs = now;
            try {
                LinkState.Info li = MainActivity.linkState(a);
                int c = li.level == LinkState.GOOD ? HealthViews.TEAL : li.level == LinkState.WARN ? GOLD : ROSE;
                live2Link.setText("●  " + li.chip); live2Link.setTextColor(c);
                if (li.level != live2LinkLevel) { live2LinkLevel = li.level; live2Link.setBackground(liveBg(c)); }
            } catch (Throwable ignored) { }
        }
    }

    // ------------------------------------------------------------------ 0.117.0 (F6): the coach's inputs, words and colours
    /** One second of the reading for CoachRules, from values the page already reads (Live500, LiveBands, LiveMotion, RingGuard); counters only, nothing is changed. */
    static CoachRules.Snap coachSnap(long now, long el, double n825, double nz) {      // static: the off-phone replay (B2 CoachReplay) builds the same snap
        CoachRules.Snap s = new CoachRules.Snap();
        s.tS = el / 1000.0; s.live = Live500.isLive(now); s.everOn = Live500.everOn; s.openRun = Live500.openRun;
        s.samplesN = Live500.lastN; s.fastRecN = Live500.lastFrN; s.railN = Live500.lastRailN;
        s.noiseUv = n825; s.beatNoiseUv = nz;
        s.moving = LiveMotion.fresh(now) && LiveMotion.moving(); s.buzz = RingGuard.active(now);
        s.beats = Live500.beatsSeen(); s.cleanBeats = Live500.cleanBeats(); s.q3Sec = Live500.q3Sec(); s.strapHr = Live500.lastAvgHr;
        return s;
    }
    /** {title, body}: CoachRules.TEXT split at the first ". "; NONE (no hint, at most 6 s) keeps the card in words. Pure. */
    static String[] coachText(int kind) {
        String t = CoachRules.text(kind);
        if (t == null) return new String[] { "Recording", "Keep still and relaxed." };
        int i = t.indexOf(". ");
        return i < 0 ? new String[] { t, "" } : new String[] { t.substring(0, i + 1), t.substring(i + 2) };
    }
    static int coachColour(int kind) {
        switch (kind) {
            case CoachRules.GOOD: case CoachRules.ENOUGH: return GREEN;
            case CoachRules.SETTLING: case CoachRules.NONE: return MUT;
            case CoachRules.FAIR: case CoachRules.MOVING: case CoachRules.BUZZ: case CoachRules.RESETTING: return GOLD;
            default: return ROSE;
        }
    }
    // 0.147.0 B1 begin
    private GuidedEcg gecg; private Button gecgTap; private boolean gecgRan147;
    static final String GECG_TYPE = "gecg_type";
    /** 0.147.0 X1: the exercise type is picked before Start (kept in prefs, written to the note EX_TYPE, never in 'run'), then the guided run X starts (cuff offer and get-ready as every run). */
    private void gecgType147() {
        if (running) return;
        new AlertDialog.Builder(a).setTitle("Exercise type").setItems(GuidedEcg.EX_TYPES, (d2, w2) -> { pr.edit().putString(GECG_TYPE, GuidedEcg.EX_TYPES[w2]).apply(); startRun("X"); }).show();
    }
    /** At the reading's start: a guided run H / I / X takes this reading: its analysis object and the recorder of its live frames. */
    private void gecgStart147() {
        gecg = null; gecgRan147 = false; Live500.GREC.end(); LiveCue.guidedOff();
        int kind = guidedThisRun ? GuidedEcg.kindOf(pref("run_id", "")) : 0;
        if (kind == 0) return;
        gecg = new GuidedEcg(kind, pref(GECG_TYPE, "")); gecg.start(startMs); Live500.GREC.begin();
    }
    /** A cue of the guided run: its phase mark (BH_ / EX_ START / END, phone ms) and the one cue slot with the safety line (LiveCue, audit F4). */
    private void gecgCue147(String text, String mark) {
        if (gecg == null) return;
        long now = System.currentTimeMillis(); gecg.mark(mark, now); LiveCue.guidedCue(text, gecg.safety(), now);
    }
    private void gecgTapShow147(String label, boolean on) {
        if (gecgTap == null) return;
        gecgTap.setText(label); gecgTap.setVisibility(on ? View.VISIBLE : View.GONE);
    }
    private void gecgTap147() {
        try { if (guide.tap()) { alertUser("Noted", 1); if (gecgTap != null) gecgTap.setVisibility(View.GONE); } } catch (Throwable e) { fail("guided ecg tap", e); }
    }
    /** At the end: the notes (guided_ecg, BH_ / EX_ START / END in phone ms, EX_TYPE), then on a worker thread the per-phase card (H10 beats on copy A when it recorded) under the result. */
    private void gecgFinish147(final long startSec, final File d, final long endMs) {
        final GuidedEcg g = gecg; gecg = null; gecgRan147 = true; Live500.GREC.end(); LiveCue.guidedOff(); if (gecgTap != null) gecgTap.setVisibility(View.GONE);
        final android.content.Context app = a.getApplicationContext(); final int res = Live500.GREC.lastResult, hrb = Live500.GREC.lastHr; final long t0 = g.t0Ms;      // review NIT 5: the run's own start, not the page's startMs (a newer reading may own it by then)
        Thread th = new Thread(new Runnable() { @Override public void run() {
            try {
                final String lr = ReadingNotes.forReading(d, startSec).get("lead_run"); final boolean l1 = lr != null && lr.startsWith("L1");      // review NIT 4: the notes file is read and appended here, off the UI thread
                for (String[] kv : g.notes(l1)) ReadingNotes.put(d, startSec, kv[0], kv[1]);
                double[][] h10 = null;
                if (!BuildConfig.COPY_B && !BuildConfig.COPY_C) {
                    java.util.List<double[]> hb = H10Hrv.beatsBetween(app, startSec - 5, endMs / 1000L + 5);
                    if (hb.size() >= 5) { h10 = new double[hb.size()][]; for (int i = 0; i < h10.length; i++) h10[i] = new double[] { hb.get(i)[0] - startSec - (t0 % 1000L) / 1000.0, hb.get(i)[1] }; }
                }
                java.util.List<GuidedEcg.Phase> ps = g.analyse(Live500.GREC, h10, endMs);
                String role = ReadingNotes.forReading(d, startSec).get("lead_role"); String lead = gecgLead147(role, ExportMark.copyLetter(app));
                double other = Double.NaN;
                final String text = g.card(ps, res, hrb, lead, null, other);
                for (GuidedEcg.Phase ph : ps) ReadingNotes.put(d, startSec, "gecg_" + ph.name.toLowerCase(Locale.US), String.format(Locale.US, "hr=%s rr=%s-%s rmssd=%s src=%s r=%s cv=%s t=%s snr=%s beats=%d loss=%d/%.1fs h10hr=%s",
                        GuidedEcg.f0(ph.hr), GuidedEcg.f0(ph.rrMin), GuidedEcg.f0(ph.rrMax), GuidedEcg.f0(ph.rmssd), ph.src.replace(' ', '_'), GuidedEcg.f0(ph.rAmp), Double.isNaN(ph.rCv) ? "-" : String.format(Locale.US, "%.3f", ph.rCv),
                        GuidedEcg.f0(ph.tAmp), Double.isNaN(ph.snr) ? "-" : String.format(Locale.US, "%.1f", ph.snr), ph.beats, ph.lossN, ph.lossS, GuidedEcg.f0(ph.h10Hr)));
                h.post(new Runnable() { @Override public void run() { try { if (resultBody != null && startMs / 1000L == startSec && t0 / 1000L == startSec) resultBody.setText(resultBody.getText() + "\n\n" + text); } catch (Throwable ignored) { } } });
            } catch (Throwable e) { try { MainActivity.appLog("GUIDED_ECG error " + e); } catch (Throwable ignored) { } }
        } }, "guided-ecg"); th.setPriority(Thread.MIN_PRIORITY); th.start();
    }
    /** The strap's lead from the reading's lead_role note (a lead run), else this copy's usual place (A wrist lead I, B wrist -I, C ankle lead III). */
    static String gecgLead147(String role, String copy) {
        if (role != null && !role.isEmpty()) { String r = role.split(";")[0].trim(); if (r.startsWith("-I ") || r.equals("-I")) return "-I"; if (r.startsWith("III")) return "III"; if (r.startsWith("II ") || r.equals("II")) return "II"; if (r.startsWith("I ") || r.equals("I")) return "I"; }
        return "C".equals(copy) ? "III" : "B".equals(copy) ? "-I" : "I";
    }
    // 0.147.0 B1 end
    // 0.147.0 C2 begin
    private Button live2Restart;
    /** 0.147.0 C2 / C3: the ONE start cue for the status line and the live card (LiveCue.one: likely fail, no contact yet, then the unreadable cue merged with the early cue), or null. */
    /** Review NIT 2: the guided phase cue ('Breathe normally', 'Sit still') in blue; the start cues (no contact, probably fail, unreadable) in the warning colour. */
    static int cueColour147(String[] c7) { try { return c7 != null && c7.length > 2 && Long.parseLong(c7[2]) == LiveCue.KEY_GUIDED ? BLUE : ROSE; } catch (NumberFormatException e) { return ROSE; } }
    static String[] cue147(int coachKind, boolean research) {
        return LiveCue.now(coachKind, research);
    }
    /** 0.147.0 C2 (audit S8): Restart = the page's own STOP (the start button), then a wait of RESTART_WAIT_MS for the stopped reading's stored-ECG pull to begin and the page to settle,
     *  then START (only if the page shows START and no reading runs). One restart at a time: taps while one is pending, and for 2 s after, are ignored. Nothing else is sent. */
    static final long RESTART_WAIT_MS = 10000L;
    static final int STOP_RESTART = 5;
    /** The reading note 'stop' and the result words for a stop reason (review BUG-3: 5 = Restart). Pure. */
    static String stopNote147(int r) { return r == 1 ? "auto" : r == 2 ? "run" : r == 3 ? "lift" : r == 4 ? "lead" : r == STOP_RESTART ? "restart" : "hand"; }
    static String stopWords147(int r) { return r == 1 ? "by auto-stop" : r == 2 ? "by the guided run" : r == 3 ? "when your fingers lifted" : r == 4 ? "at the end of the lead run" : r == STOP_RESTART ? "by Restart (no contact)" : "by you"; }
    /** Restart is offered only while the reading will probably fail with no contact, the coach shows no contact, and no guided run or lead run is active (review BUG-3 (2), NIT 3). Pure. */
    static boolean restartShown147(boolean running, boolean guided, boolean leadRun, int contactState, int coachKind) { return running && !guided && !leadRun && contactState == LiveCue.LIKELY_FAIL && coachKind == CoachRules.NO_CONTACT; }
    private long restartAt147 = 0L;
    private void restart147() {
        try {
            long now = android.os.SystemClock.elapsedRealtime();
            if (restartAt147 > 0L && now - restartAt147 < RESTART_WAIT_MS + 2000L) return;      // debounce
            if (guide.active() || LeadRun.active()) return;      // review BUG-3: never inside a guided run or a lead run (the Restart button is hidden there too)
            if (start == null || !start.getText().toString().startsWith("STOP")) return;
            restartAt147 = now; stopReason = STOP_RESTART; start.performClick();      // review BUG-3: its own stop reason (was 2, the guided-run stop: stored 'stop=run', auto-send in runs A-F)
            if (live2Restart != null) { live2Restart.setEnabled(false); live2Restart.setText("Restarting in 10 s"); }
            h.postDelayed(new Runnable() { @Override public void run() { try {
                if (live2Restart != null) { live2Restart.setEnabled(true); live2Restart.setText("Restart"); }
                if (start == null || running) return;
                if (MainActivity.readingRunning()) { if (android.os.SystemClock.elapsedRealtime() - restartAt147 < RESTART_WAIT_MS + 8000L) h.postDelayed(this, 500L); return; }
                if (start.getText().toString().startsWith("START")) start.performClick();
            } catch (Throwable ignored) { } } }, RESTART_WAIT_MS);
        } catch (Throwable e) { fail("restart", e); }
    }
    // 0.147.0 C2 end
    // 0.144.0 EARLYCUE begin
    /** The live tip card's key while the early cue holds it (not a CoachRules kind). */
    static final int CUE_KIND = 100;
    static final String CUE_TITLE = "Likely unreadable.", CUE_BODY = "Muscle noise is too high for the strap's check. Let the hand go loose, or stop and start again.";
    /** {title, body} while the early cue is on and the coach shows NOISY or a calmer hint (or none); null otherwise, so the coach's own words stand (no data, no contact,
     *  resetting, buzz and moving always win). Research mode adds the check value ' (check 0.41)'. Pure. */
    static String[] cueText(int coachKind, boolean cue, boolean research, double check) {
        if (!cue || !(coachKind == CoachRules.NONE || coachKind >= CoachRules.NOISY)) return null;
        return new String[] { CUE_TITLE, CUE_BODY + (research && !Double.isNaN(check) ? String.format(Locale.UK, " (check %.2f)", check) : "") };
    }
    // 0.144.0 EARLYCUE end
    /** "Signal noise 27 µV (good up to 27 µV)": the 8-25 Hz noise between the beats against the page's own good level. Pure. */
    /** 0.147.0 S10: {code, heart rate, reason mask} of the strap's verdict for the live line: the one latched at its verdict record once there is one (a later contact break sets progress 255 / code 0), else the frame's own at progress 100; null = no verdict yet. Pure. */      // 0.147.0 S10
    static int[] liveVerdict147(int pg, int cd, int hr, int mask, long verdictMs, int vCode, int vHr, int vMask) { return verdictMs > 0 && vCode != 0 ? new int[] { vCode, vHr, vMask } : cd != 0 && pg == 100 ? new int[] { cd, hr, mask } : null; }      // 0.147.0 S10
    /** 0.147.0 S12: the HRV time the end rule sees: after an unreadable verdict (result 2: 65535 in its verdict record, 93 of 93) it does not wait for an HRV. */      // 0.147.0 S12
    static long hrvMsForEnd147() { return hrvForEnd147(Live500.verdictCode, Live500.verdictMs, Live500.hrvMs); }      // 0.147.0 S12
    static long hrvForEnd147(int verdictCode, long verdictMs, long hrvMs) { return verdictCode == 2 && verdictMs > 0 && hrvMs <= 0 ? verdictMs : hrvMs; }      // 0.147.0 S12: pure
    static String noiseLine(double uv) { return "Signal noise " + Labels.uv(uv) + " (good up to " + Labels.uv(CoachRules.BAND_GOOD) + ")"; }

    private void updateTarget(double est) {
        if (targetBtn == null) return;
        double tg = a.autoTargetValue(); boolean auto = pr.getBoolean("auto_stop", true);
        // was: if (auto && "enough".equals(pref("end_rule", "quality"))) { targetBtn.setText("Ends when enough: " + ReadingEnd.waiting(Live500.q3Sec(), Live500.cleanBeats(), Live500.verdictMs, Live500.hrvMs, System.currentTimeMillis()) + "  \u00b7  at most 5 min  (tap: Reading setup > Ends when)"); return; }      // 0.147.0 S12 (was)
        if (auto && "enough".equals(pref("end_rule", "quality"))) { targetBtn.setText("Ends when enough: " + ReadingEnd.waiting(Live500.q3Sec(), Live500.cleanBeats(), Live500.verdictMs, hrvMsForEnd147(), System.currentTimeMillis()) + "  \u00b7  at most 5 min  (tap: Reading setup > Ends when)"); return; }      // 0.147.0 S12
        String e = Double.isNaN(est) ? "settling" : String.format(Locale.UK, "%.1f \u00b5V", est);
        int cb = Live500.cleanBeats();
        targetBtn.setText(auto ? "Report quality " + e + "  \u2192  " + String.format(Locale.UK, "%.0f", tg) + " \u00b5V  \u00b7  clean beats " + cb + " of " + CLEAN_TARGET + "  (tap: 3, 4, 5)" : "Auto-stop off  \u00b7  quality " + e + "  \u00b7  clean beats " + cb + " of " + CLEAN_TARGET + "  (tap: 3, 4, 5 turns it on)");
    }

    private String avgLine(LiveMeasure.Out o) {
        StringBuilder s = new StringBuilder();
        if (!Double.isNaN(o.qrsMs)) s.append(String.format(Locale.UK, "QRS %.0f ms", o.qrsMs)).append(o.qrsOk ? "" : " (settling)");
        if (!Double.isNaN(o.postDipUv)) s.append(s.length() > 0 ? "  \u00b7  " : "").append(String.format(Locale.UK, "S/ST dip %.0f uV at +%.0f ms", o.postDipUv, o.postDipMs));
        if (!Double.isNaN(o.sDipUv)) s.append(String.format(Locale.UK, "  \u00b7  at +%.0f ms %.0f uV", o.sDipMs, o.sDipUv));
        if (!Double.isNaN(o.expectedSDipUv)) s.append(String.format(Locale.UK, "\nR %.0f uV raw (not moved for the time of day)  \u00b7  the +14 to +28 ms dip this raw R predicts: %.0f uV (decode log 109.1)", o.rUv, o.expectedSDipUv));
        if (!Double.isNaN(o.qtMs)) s.append(String.format(Locale.UK, "  \u00b7  QT %.0f ms", o.qtMs));
        String r0 = s.toString();
        return r0.contains(" uV") ? r0 + ScaleSetting.tag() : r0;
    }

    // ------------------------------------------------------------------ guided run sink
    private final GuidedRun.Sink sink = new GuidedRun.Sink() {
        @Override public void cue(String text, String mark, int sec) {
            if (text != null && text.startsWith("Stand up")) standCueMs = System.currentTimeMillis();
            lastCue = text; cueUntil = System.currentTimeMillis() + 4000L; cueLog += (cueLog.isEmpty() ? "" : ";") + sec + ":" + text;
            if (cueView != null) { cuePill.setVisibility(View.VISIBLE); cueView.setText("NOW  " + text); }
            alertUser(text, 1 + (cueCount++ % 2));      // buzz (own vibrator), beep on the alarm stream and a spoken cue
            if (mark != null) clickMark(mark);
            ReadingNotes.put(dir(), startMs / 1000L, "cue", sec + ":" + text);
            try { gecgCue147(text, mark); } catch (Throwable ignored) { }      // 0.147.0 B1: the guided ECG's phase marks and the one cue slot
        }
        @Override public void tapStep(String label, boolean on) { gecgTapShow147(label, on); }      // 0.147.0 B1: 'Breathing again' / 'Stopped'
        @Override public void tick(String status) { if (cueView == null) return; cuePill.setVisibility(View.VISIBLE); if (System.currentTimeMillis() > cueUntil) cueView.setText(status); }
        @Override public void stop() { stopReason = 2; if (start != null && start.getText().toString().startsWith("STOP")) { start.performClick(); } }
    };

    /** Vibration with the phone's vibrator, a beep on the ALARM stream and the cue spoken (also on the alarm stream). Each channel is tried on its own. */
    private void initTts() {
        if (tts != null) return;
        try { tts = new android.speech.tts.TextToSpeech(a.getApplicationContext(), new android.speech.tts.TextToSpeech.OnInitListener() { @Override public void onInit(int s) { ttsOk = s == android.speech.tts.TextToSpeech.SUCCESS; } }); } catch (Throwable e) { tts = null; }
    }
    private void alertUser(String text, int pulses) {
        boolean vib = false;
        try {
            android.os.Vibrator v = (android.os.Vibrator) a.getSystemService(android.content.Context.VIBRATOR_SERVICE);
            if (v != null && v.hasVibrator()) {
                long[] p = pulses >= 2 ? new long[] { 0, 350, 200, 350 } : new long[] { 0, 600 };
                v.vibrate(android.os.VibrationEffect.createWaveform(p, -1), new android.media.AudioAttributes.Builder().setUsage(android.media.AudioAttributes.USAGE_ALARM).setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION).build());
                vib = true;
            }
        } catch (Throwable ignored) { }
        if (!vib) { try { if (start != null) start.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS); } catch (Throwable ignored) { } }
        try { final android.media.ToneGenerator tg = new android.media.ToneGenerator(android.media.AudioManager.STREAM_ALARM, 100); tg.startTone(pulses >= 2 ? android.media.ToneGenerator.TONE_PROP_BEEP2 : android.media.ToneGenerator.TONE_PROP_BEEP, 400); h.postDelayed(tg::release, 900); } catch (Throwable ignored) { }
        try { if (tts != null && ttsOk) { android.os.Bundle b = new android.os.Bundle(); b.putInt(android.speech.tts.TextToSpeech.Engine.KEY_PARAM_STREAM, android.media.AudioManager.STREAM_ALARM); tts.speak(text, android.speech.tts.TextToSpeech.QUEUE_FLUSH, b, "cue"); } } catch (Throwable ignored) { }
    }
    /** The Lab's "Test the cue" row: buzz and beep at once, the voice about 1.5 s later (the speech engine starts on first use). */
    private void testCue() {
        initTts(); alertUser("Test. Clench your left fist now.", 1);
        h.postDelayed(new Runnable() { @Override public void run() { try { if (tts != null && ttsOk) { android.os.Bundle b = new android.os.Bundle(); b.putInt(android.speech.tts.TextToSpeech.Engine.KEY_PARAM_STREAM, android.media.AudioManager.STREAM_ALARM); tts.speak("Test. Clench your left fist now.", android.speech.tts.TextToSpeech.QUEUE_FLUSH, b, "cue"); } } catch (Throwable ignored) { } } }, 1500L);
        a.toast("Cue test: you should feel a buzz, hear a beep and a voice. If not, check the phone's vibration, alarm volume and Do Not Disturb.");
    }

    private void clickMark(String label) {
        try {
            if (a.markViews == null) return;
            for (View v : a.markViews) { Button b = findButton(v, label); if (b != null) { b.performClick(); return; } }
        } catch (Throwable ignored) { }
    }
    private static Button findButton(View v, String label) {
        if (v instanceof Button && label.equals(((Button) v).getText().toString())) return (Button) v;
        if (v instanceof ViewGroup) { ViewGroup g = (ViewGroup) v; for (int i = 0; i < g.getChildCount(); i++) { Button b = findButton(g.getChildAt(i), label); if (b != null) return b; } }
        return null;
    }

    // ------------------------------------------------------------------ the end of a reading
    private void finishReading() {
        long endMs = System.currentTimeMillis(); final long startSec = startMs / 1000L; File d = dir();
        double dur = (endMs - startMs) / 1000.0; lastDur = dur;
        // was: final boolean cuffAsk = !simRun && !cuffRecv;      // 0.104.0: read before simRun is cleared below      // 0.154.0 PADS (was)
        // was: final boolean cuffAsk = !simRun && !cuffRecv && !LeadPads.chest(LeadRun.runNow());      // 0.104.0: read before simRun is cleared below      // 0.154.0 PADS      // 0.155.0 RVFIX (was)
        final boolean cuffAsk = !simRun && !cuffRecv && !LeadPads.is(LeadRun.runNow());      // 0.104.0: read before simRun is cleared below      // 0.154.0 PADS      // 0.155.0 RVFIX
        // FIRST: the one-button pull. Own guard, before anything that could throw (the 20:30 reading of 6 Nov never got its refresh notes).
        try { SendFlow.begin(a.getApplicationContext(), d, startSec, endMs, (long) dur, new Runnable() { @Override public void run() { pullSoon(); } }, new Runnable() { @Override public void run() { a.toast("Report updated with the strap's own beat counts."); } }); }
        catch (Throwable e) { fail("send prepare", e); }
        boolean leadAsks = false;      // 0.104.0: after a lead run the home copy opens the six-lead result first; "Cuff reading now?" then comes from its dismiss (LeadRun.end), not on top of it
        try { leadAsks = LeadRun.end(a, d, startSec, cuffAsk && BpCapture.offerOn(a) ? new Runnable() { @Override public void run() { BpCapture.after(a, startSec); } } : null); } catch (Throwable e) { fail("lead packet", e); }      // 0.104.0: the packet of a lead run (built off the main thread from the live raw file)
        LiveMeasure.Out o = null; double[] b = null; int vc = 0;
        final Live500.Snap ls = Live500.snapFor(startMs);      // 0.109.0 (X7-6): this reading's own counters and verdict, also after a reset in the middle of the page
        try { MainActivity.appLog(Live500.CUE.logLine()); } catch (Throwable ignored) { }      // 0.144.0 EARLYCUE: the reading's cue summary (app log only; nothing stored)
        try { InReadingProbe.writeNotes(d, startSec, startMs); } catch (Throwable ignored) { }      // 0.112.0: opcode_probe_reading yes | no and its steps, so this reading can be compared with unarmed ones
        try {
            o = LiveMeasure.last(); if (o == null) { try { o = LiveMeasure.compute(Live500.windowsCopy(), Live500.medianRrS()); } catch (Throwable ignored) { } }
            lastOut = o; b = lastBands != null ? lastBands : LiveBands.rms();
            ReadingNotes.put(d, startSec, "dur_s", String.format(Locale.US, "%.0f", dur));
            // was: ReadingNotes.put(d, startSec, "stop", stopReason == 1 ? "auto" : stopReason == 2 ? "run" : stopReason == 3 ? "lift" : stopReason == 4 ? "lead" : "hand");      // 0.147.0 C2 (was)
            ReadingNotes.put(d, startSec, "stop", stopNote147(stopReason));      // 0.147.0 C2: + 'restart' (review BUG-3)
            ReadingNotes.put(d, startSec, "clean_beats_live", String.valueOf(ls.clean));
            ReadingNotes.put(d, startSec, "live_counts_rule", Live500.RETRO_FIRST ? "from_first_beat_v0.109" : "after_level_v0.108");      // 0.109.0 (X7-4): beats_live / clean_beats_live now count the first 7 / 8 beats too
            if (ls.previous) ReadingNotes.put(d, startSec, "live_counts_from", "session_before_reset");
            ReadingNotes.put(d, startSec, "q3_s_live", String.valueOf(Live500.q3Sec()));      // 0.54.0: the strap's best-quality seconds banked
            if (stopReason == 1 && !endRuleUsed.isEmpty()) ReadingNotes.put(d, startSec, "end_rule", endRuleUsed);
            boolean imuTest = pr.getBoolean("imu_live_test", false); int imuFr = LiveMotion.frames();
            if (imuTest) ReadingNotes.put(d, startSec, "imu_live_test", "1");
            if (imuTest || imuFr > 0) { ReadingNotes.put(d, startSec, "imu_frames_live", String.valueOf(imuFr)); ReadingNotes.put(d, startSec, "motion_moving_s", String.valueOf(LiveMotion.movingSeconds())); ReadingNotes.put(d, startSec, "motion_moving_times_s", LiveMotion.movingTimesCsv()); }      // 0.50.0: also without the test switch (a stale stream shows here)
            if (imuFr > 0 && MainActivity.imuBeforeCmd) ReadingNotes.put(d, startSec, "imu_stream_before_cmd", "1");
            if (RingGuard.frames() > 0) {      // 0.57.0: the buzz guard (decode log 206): frames seen, flagged seconds, the longest run, the line frequency of the last hit, the episodes (3 or more flagged seconds, gaps of 3 s or less) and every flagged second, from the reading start
                ReadingNotes.put(d, startSec, "ring_guard_frames", String.valueOf(RingGuard.frames())); ReadingNotes.put(d, startSec, "ring_flagged_s", String.valueOf(RingGuard.flaggedSeconds()));
                ReadingNotes.put(d, startSec, "ring_longest_run_s", String.valueOf(RingGuard.longestRunSeconds())); ReadingNotes.put(d, startSec, "ring_line_hz_last", String.valueOf(RingGuard.lineHz()));
                ReadingNotes.put(d, startSec, "ring_episodes", RingGuard.episodesCsv()); ReadingNotes.put(d, startSec, "ring_flag_times_s", RingGuard.timesCsv()); ReadingNotes.put(d, startSec, "ring_rule", RingGuard.RULE);
            }
            String qpr = QuietPhone.lastResult(); if (qpr.length() > 0 && !qpr.startsWith("off")) ReadingNotes.put(d, startSec, "quiet_phone", qpr);
            if (imuTest && MainActivity.imuRev > 0) ReadingNotes.put(d, startSec, "raw_start", "rev" + MainActivity.imuRev + "_ms" + MainActivity.imuRawMs + "_resp" + MainActivity.imuRawResp + "_frames" + imuFr);      // 0.46.0 TEST: the live IMU request was on for this reading; 0.46.1: frames seen and seconds above the movement thresholds
            ReadingNotes.put(d, startSec, "live_template_beats", String.valueOf(Live500.tplBeats));      // 0.46.0: beats behind the live template veto (0 = none)
            ReadingNotes.put(d, startSec, "peaks_raw_live", String.valueOf(ls.peaks));      // 0.46.0: raw detector peaks (accepted beats are beats_live); a large gap means a noisy reading
            if (autoCleanSec > 0) ReadingNotes.put(d, startSec, "autoclean_s", String.valueOf(autoCleanSec));
            if (stopReason == 0 && stopTapMs > 0L) ReadingNotes.put(d, startSec, "stop_tap_s", String.format(Locale.US, "%.1f", (stopTapMs - startMs) / 1000.0));      // 0.45.0 (n): the tap; the reading ends 3 s later
            String[] bn = { "noise_0p5_5", "noise_8_25", "noise_25_48", "noise_mains", "noise_52_100" };
            for (int i = 0; i < 5; i++) if (!Double.isNaN(b[i])) ReadingNotes.put(d, startSec, bn[i], String.format(Locale.US, "%.1f", b[i]));
            double z = Live500.medianZ(); if (!Double.isNaN(z)) ReadingNotes.put(d, startSec, "contact_z", String.format(Locale.US, "%.1f", z));
            { int[] wc = Live500.weakContact(); if (wc[0] > 0) ReadingNotes.put(d, startSec, "contact_weak_s", wc[1] + "/" + wc[0]); }      // 0.109.0 (X7-11, X12 I6): seconds with lead-off I >= 110 / full-contact seconds
            double[] ziq = Live500.medianIQ(); if (!Double.isNaN(ziq[0])) { ReadingNotes.put(d, startSec, "contact_i", String.format(Locale.US, "%.1f", ziq[0])); ReadingNotes.put(d, startSec, "contact_q", String.format(Locale.US, "%.1f", ziq[1])); }      // 0.80.0
            ReadingNotes.put(d, startSec, "beats_live", String.valueOf(ls.beats));
            vc = ls.verdictCode; if (vc != 0) { ReadingNotes.put(d, startSec, "result", String.valueOf(vc)); ReadingNotes.put(d, startSec, "strap_hr", String.valueOf(ls.verdictHr)); ReadingNotes.put(d, startSec, "verdict_s", String.format(Locale.US, "%.0f", (ls.verdictMs - ls.sessionMs) / 1000.0)); if (ls.verdictMask != 0) ReadingNotes.put(d, startSec, "strap_reason_mask", String.valueOf(ls.verdictMask)); }
            if (ls.hrvMs != 0) { ReadingNotes.put(d, startSec, "hrv_first_s", String.format(Locale.US, "%.0f", (ls.hrvMs - ls.sessionMs) / 1000.0)); ReadingNotes.put(d, startSec, "hrv_first_ms", String.valueOf(ls.hrvVal)); }
            if (o != null && o.avg != null) {
                ReadingNotes.put(d, startSec, "live_R_uV", String.format(Locale.US, "%.0f", o.rUv)); if (!Double.isNaN(o.qrsMs)) ReadingNotes.put(d, startSec, "live_QRS_ms", String.format(Locale.US, "%.0f", o.qrsMs));
                if (!Double.isNaN(o.postDipUv)) ReadingNotes.put(d, startSec, "live_dip_uV", String.format(Locale.US, "%.0f", o.postDipUv)); if (!Double.isNaN(o.qtMs)) ReadingNotes.put(d, startSec, "live_QT_ms", String.format(Locale.US, "%.0f", o.qtMs));
            }
        } catch (Throwable e) { fail("reading notes", e); }
        // the status card: the strap verdict and Send; the rings: heart rate, strap HRV, noise; every other line under "More about this"
        try {
            if (b == null) b = new double[] { Double.NaN, Double.NaN, Double.NaN, Double.NaN, Double.NaN };
            final boolean resF = UxKit.research(a);      // 0.117.0 (F4): the strap's check in plain words in Simple mode (Labels.strapCheck), the 0.116.0 line in Research
            // was: String verdict = vc != 0 ? (resF ? "Strap verdict: " + StrapVerdict.describe(vc, ls.verdictHr, ls.verdictMask) : Labels.strapCheck(vc, ls.verdictHr, ls.verdictMask)) : (dur < 42 ? "No strap verdict yet: the reading was " + String.format(Locale.UK, "%.0f", dur) + " s (the strap needs about 41 s from Start, 37 s of it in unbroken contact)" : "No strap verdict (contact was broken before it finished, or it was stopped too early)");      // 0.144.0 HRTEXT (was)
            String verdict = vc != 0 ? (resF ? "Strap verdict: " + StrapVerdict.describe(vc, ls.verdictHr, ls.verdictMask, Labels.ecgHr(Live500.medianRrS())) : Labels.strapCheck(vc, ls.verdictHr, ls.verdictMask, Labels.ecgHr(Live500.medianRrS()))) : (dur < 42 ? "No strap verdict yet: the reading was " + String.format(Locale.UK, "%.0f", dur) + " s (the strap needs about 41 s from Start, 37 s of it in unbroken contact)" : "No strap verdict (contact was broken before it finished, or it was stopped too early)");      // 0.144.0 HRTEXT
            verdict = verdict.replace("(the strap needs about 41 s from Start, 37 s of it in unbroken contact)", "(the strap needs " + StrapVerdict.VERDICT_TIME + ")");      // 0.147.0 T6: one verdict-time figure (the 0.144.0 line above stays as reviewed)
            double rr = Live500.medianRrS();
            String hrTxt = Double.isNaN(rr) ? "--" : String.valueOf(Math.round(60.0 / rr));
            if (!Double.isNaN(rr)) lastHr = hrTxt;
            StringBuilder t = new StringBuilder();
            if (!Double.isNaN(rr)) { t.append(String.format(Locale.UK, "HR %.0f", 60.0 / rr)); if (vc != 0) t.append(String.format(Locale.UK, " (strap %d)", ls.verdictHr)); }
            if (ls.hrvMs != 0) t.append(String.format(Locale.UK, "  \u00b7  strap HRV %d ms (from %.0f s)", ls.hrvVal, (ls.hrvMs - ls.sessionMs) / 1000.0));
            if (resF) { String why = StrapDecode.verdictWhy(vc, ls.verdictMask); if (!why.isEmpty()) t.append(t.length() > 0 ? "\n" : "").append(why); }      // 0.109.0 (X7-7a): result 2 explained in words (Simple mode: Labels.strapCheck says it)
            { String pc = Labels.poorContact(Live500.offSec, (int) Math.round(dur)); if (pc != null) t.append(t.length() > 0 ? "\n" : "").append(pc); }      // 0.117.0: fingers off for 10 % or more of the reading
            if ((vc == 2 || vc == 0) && StrapWords.coolDownNow(a, startSec, true)) t.append(t.length() > 0 ? "\n" : "").append(StrapWords.COOL_DOWN);      // 0.148.0 C: W11 cool-down after three failed tries in 15 min (from the saved history, read only)
            { String nc = SafeWords151.underStrap(vc); if (!nc.isEmpty()) t.append(t.length() > 0 ? "\n" : "").append(nc); }      // 0.151.0 SAFELINE
            if (Live500.WEAK_CONTACT_LINE && Live500.contactWeak()) { int[] wc = Live500.weakContact(); t.append(t.length() > 0 ? "\n" : "").append(String.format(Locale.UK, "Contact weak in %d of %d s: press the fingertip flat on the sensor and keep it still (the strap's own quality drops in half of such seconds).", wc[1], wc[0])); }      // 0.109.0 (X7-11, X12 I6)
            { String co = Labels.poorContact(Live500.offSec, (int) Math.round(dur)) != null ? "" : ContactOhm.line(Live500.medianIQ(), BaselineStore.appCopy()); if (!co.isEmpty()) t.append(t.length() > 0 ? "\n" : "").append(co); }      // 0.155.0 CONTACTOHM
            String line1 = t.toString();
            stTitle.setText(verdict); stTitle.setTextColor(INK); stSub.setText(line1); stSub.setVisibility(line1.isEmpty() ? View.GONE : View.VISIBLE);
            boolean haveNoise = !Double.isNaN(b[1]);
            String lvl = !haveNoise ? "" : b[1] <= 27 ? "good" : b[1] <= 40 ? "fair" : "noisy";
            // was: setRing(0, hrFrac(hrTxt), ROSE, hrTxt, "HEART RATE", vc != 0 ? "strap " + ls.verdictHr : "median beat gap");      // 0.144.0 HRTEXT (was)
            setRing(0, hrFrac(hrTxt), ROSE, hrTxt, "HEART RATE", vc != 0 ? "strap " + ls.verdictHr + (Labels.strapHrOff(ls.verdictHr, Labels.ecgHr(rr)) ? ", off" : "") : "median beat gap");      // 0.144.0 HRTEXT: "strap 70, off" when the byte is more than 5 bpm from the ECG
            setRing(1, ls.hrvMs != 0 ? clamp01(ls.hrvVal / 100.0) : 0f, BLUE, ls.hrvMs != 0 ? String.valueOf(ls.hrvVal) : "--", "STRAP HRV", ls.hrvMs != 0 ? String.format(Locale.UK, "ms, from %.0f s", (ls.hrvMs - ls.sessionMs) / 1000.0) : "not released");
            setRing(2, haveNoise ? clamp01(1.0 - b[1] / 60.0) : 0f, !haveNoise ? MUT : b[1] <= 27 ? GREEN : b[1] <= 40 ? GOLD : ROSE, haveNoise ? String.format(Locale.UK, "%.0f", b[1]) : "--", "NOISE", haveNoise ? "\u00b5V, " + lvl : "\u00b5V");
            drawRings();
            if (o != null && o.avg != null) { t.append(t.length() > 0 ? "\n" : "").append(String.format(Locale.UK, "R %.0f uV", o.rUv)); if (!Double.isNaN(o.qrsMs)) t.append(String.format(Locale.UK, "  \u00b7  QRS %.0f ms", o.qrsMs)); if (!Double.isNaN(o.postDipUv)) t.append(String.format(Locale.UK, "  \u00b7  S/ST dip %.0f uV", o.postDipUv)); if (!Double.isNaN(o.qtMs)) t.append(String.format(Locale.UK, "  \u00b7  QT %.0f ms", o.qtMs)); t.append(ScaleSetting.tag()); }
            if (haveNoise) t.append("\n").append(noiseLine(b[1])).append(": ").append(lvl);      // 0.117.0: no population "usual 15-27" (his own usual is on Trends > Signal noise)
            // was: t.append("\nStopped ").append(stopReason == 1 ? "by auto-stop" : stopReason == 2 ? "by the guided run" : stopReason == 3 ? "when your fingers lifted" : stopReason == 4 ? "at the end of the lead run" : "by you").append(String.format(Locale.UK, " after %.0f s.", dur));      // 0.147.0 C2 (was)
            t.append("\nStopped ").append(stopWords147(stopReason)).append(String.format(Locale.UK, " after %.0f s.", dur));      // 0.147.0 C2: + 'by Restart' (review BUG-3)
            resultBody.setText(t.toString());
            boolean noisy = haveNoise && b[1] > 27;
            whyHint.setVisibility(noisy ? View.VISIBLE : View.GONE); whyRow.setVisibility(noisy ? View.VISIBLE : View.GONE);
            for (int i = 0; i < whyRow.getChildCount(); i++) ((TextView) whyRow.getChildAt(i)).setTextColor(INK);
            if (avgView != null && o != null) { avgView.set(o); avgText.setText(avgLine(o)); }
            statusCard.setOnClickListener(null);
            if (resF) { stPill.setVisibility(View.VISIBLE); SendFlow.attach(a, stPill, startSec, null); } else stPill.setVisibility(View.GONE);      // 0.117.0 (F5): Send (zip) in Research mode; Open report / Share PDF are on the card below
            startNoteTick(startSec);
        } catch (Throwable e) { fail("result", e); }
        try { startResearchNotes(startSec, d, dur); } catch (Throwable e) { fail("research notes", e); }      // 0.51.0: items 2, 3, 5 of the build brief (notes only)
        if (simRun) {
            // was: simRun = false; pr.edit().putBoolean("auto_stop", simAutoBefore).apply(); simLiveRawRestore();      // 0.155.0 LABUNDO (was)
            simRun = false; pr.edit().putBoolean("auto_stop", simAutoBefore).remove("sim_auto_before").apply(); simLiveRawRestore();      // 0.155.0 LABUNDO
            try { if (cuePill != null) cuePill.setVisibility(View.GONE); if (sim != null) sim.finished(startSec, d); } catch (Throwable e) { fail("scale lab end", e); }
        }
        if (guidedThisRun && "G".equals(pref("run_id", ""))) { try { standResult(startSec, d); } catch (Throwable e) { fail("stand test", e); } }      // 0.54.0 idea 4
        if (gecg != null) { try { gecgFinish147(startSec, d, endMs); } catch (Throwable e) { fail("guided ecg", e); } }      // 0.147.0 B1: notes and the per-phase card
        if (guidedThisRun) {
            guidedThisRun = false; boolean wasStand = "G".equals(pref("run_id", "")); pr.edit().putString("run_id", "").apply();      // a guided run is one-shot; it kept stopping every later reading at 45 s (23:10 reading of 5 Nov)
            // was: if (stopReason == 2 && !wasStand) { try { SendFlow.autoSend(a, startSec); a.toast("Done: sending"); } catch (Throwable e) { fail("auto send", e); } }      // 0.147.0 B1 (was)
            if (stopReason == 2 && !wasStand && !gecgRan147) { try { SendFlow.autoSend(a, startSec); a.toast("Done: sending"); } catch (Throwable e) { fail("auto send", e); } }      // 0.147.0 B1: no auto-send after a guided ECG (its card stays on the screen, as the stand test's)
        }
        applyMode(DONE);
        if (cuffAsk && !leadAsks) BpCapture.after(a, startSec);      // 0.104.0: the result is on the screen: "Cuff reading now?" (every stop reason; nothing when the switch is off; after a lead run from the dismiss of its result card)
    }

    /** 0.54.0 idea 4: the lying-to-standing numbers from the reading's accepted beats and the cue time. Notes + the result card; nothing is sent. No clinical limits are quoted. */
    private void standResult(long startSec, File d) {
        double[] bt = Live500.acceptedBeatSec(startMs);
        if (standCueMs <= 0L) { ReadingNotes.put(d, startSec, "stand_test", "not scored: the stand cue did not run"); return; }
        double cueS = (standCueMs - startMs) / 1000.0;
        StandTest.Result r = StandTest.analyse(bt, bt.length, cueS);
        ReadingNotes.put(d, startSec, "stand_cue_s", String.format(Locale.US, "%.1f", cueS));
        ReadingNotes.put(d, startSec, "stand_test", r.text().replace(',', ';'));
        if (r.ok) {
            ReadingNotes.put(d, startSec, "stand_hr_lie", String.format(Locale.US, "%.1f", r.hrLie)); ReadingNotes.put(d, startSec, "stand_hr15", String.format(Locale.US, "%.1f", r.hr15));
            ReadingNotes.put(d, startSec, "stand_rise15", String.format(Locale.US, "%.1f", r.rise15)); ReadingNotes.put(d, startSec, "stand_peak_hr", String.format(Locale.US, "%.1f", r.hrPeak));
            if (!Double.isNaN(r.ratio3015)) ReadingNotes.put(d, startSec, "stand_ratio3015", String.format(Locale.US, "%.3f", r.ratio3015));
            if (!Double.isNaN(r.hrLate)) ReadingNotes.put(d, startSec, "stand_hr_late", String.format(Locale.US, "%.1f", r.hrLate));
            if (!Double.isNaN(r.rmssdLie)) ReadingNotes.put(d, startSec, "stand_rmssd_lie", String.format(Locale.US, "%.1f", r.rmssdLie));
            if (!Double.isNaN(r.rmssdStand)) ReadingNotes.put(d, startSec, "stand_rmssd_stand", String.format(Locale.US, "%.1f", r.rmssdStand));
        }
        ReadingNotes.put(d, startSec, "stand_beats", r.beatsLie + "+" + r.beatsStand);
        StringBuilder sb = new StringBuilder(resultBody.getText()).append("\n\nSTAND TEST\n").append(r.text()).append(".");
        String hist = standHistory(d, startSec);
        if (!hist.isEmpty()) sb.append("\n\nEarlier stand tests (same strap, same posture)\n").append(hist);
        sb.append("\nA trend for you at the same hour; no limits are quoted. Standing is taken to start 2 s after the cue.");
        resultBody.setText(sb.toString());
    }

    private static String standHistory(File d, long excludeStart) {
        try {
            java.util.Map<Long, java.util.Map<String, String>> all = ReadingNotes.all(d);
            java.util.List<Long> ks = new java.util.ArrayList<Long>(); for (Long k : all.keySet()) if (k != excludeStart && all.get(k).containsKey("stand_hr15")) ks.add(k);
            java.util.Collections.sort(ks, java.util.Collections.reverseOrder());
            StringBuilder sb = new StringBuilder(); java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("EEE d MMM HH:mm", Locale.UK);
            for (int i = 0; i < Math.min(5, ks.size()); i++) {
                java.util.Map<String, String> m = all.get(ks.get(i));
                if (sb.length() > 0) sb.append('\n');
                sb.append(f.format(new java.util.Date(ks.get(i) * 1000L))).append("  lying ").append(m.get("stand_hr_lie")).append(", rise at 15 s ").append(m.get("stand_rise15")).append(m.containsKey("stand_ratio3015") ? ", 30:15 " + m.get("stand_ratio3015") : "");
            }
            return sb.toString();
        } catch (Throwable t) { return ""; }
    }

    /** The one status line under the card: what the app is doing, or what is in the zip. Stops by itself when the page leaves the result. */
    private void startNoteTick(final long startSec) {
        final Runnable[] r = new Runnable[1];
        r[0] = new Runnable() { @Override public void run() {
            try {
                if (sendNote == null || mode != DONE || startMs / 1000L != startSec) return;
                if (doneReport == null) { File f = reportFor(dir(), startSec); if (f != null) { doneReport = f; showDone(); } }      // 0.117.0 (F5): Open report / Share PDF as soon as the file exists
                SendFlow.St s = SendFlow.status(dir(), startSec);
                sendNote.setText(s.kind == 1 ? "Send is getting the strap's end events and the report ready (about 1 to 3 min). You can tap it now: it sends when ready." : s.kind == 3 ? "Saved: ready to upload." : s.noEvents ? "Ready. The strap sent no end events for this reading (events 118 / 119); the zip has everything else." : "Ready. The zip has the end events, the report with them and your notes.");
                h.postDelayed(r[0], 2000L);
            } catch (Throwable ignored) { }
        } };
        h.post(r[0]);
    }

    /** 0.44.0: loads the live raw bin of the finished reading (off the main thread) into the replay card. */
    private void startReplayLoad() {
        try {
            final long sec = startMs / 1000L;
            if (replayView == null || replayLoading || replayFor == sec) return;
            replayLoading = true; replayView.setData(null, "Loading the reading\u2026");
            final File d = dir();
            new Thread(new Runnable() { @Override public void run() {
                ReplayData rd = null;
                try { try { Thread.sleep(800L); } catch (InterruptedException ignored) { } rd = ReplayData.load(ProReportMaker.findBin(d, sec)); } catch (Throwable ignored) { }
                final ReplayData fr = rd;
                List<UxLogic.Span> mk = null;      // 0.61.0: buzz episodes and moving seconds from this reading's notes
                try { java.util.Map<String, String> nt = ReadingNotes.forReading(d, sec); if (rd != null && nt != null) mk = UxLogic.marks(nt.get("ring_episodes"), nt.get("motion_moving_times_s"), rd.durS); } catch (Throwable ignored) { }
                final List<UxLogic.Span> fmk = mk;
                h.post(new Runnable() { @Override public void run() {
                    replayLoading = false;
                    if (mode == DONE && startMs / 1000L == sec && replayView != null) { replayView.setData(fr, fr == null ? "No 500 Hz data found for this reading" : null); replayView.setMarks(fmk); if (replayMarksNote != null) replayMarksNote.setVisibility(fmk != null && !fmk.isEmpty() ? View.VISIBLE : View.GONE); replayFor = sec; }
                } });
            } }).start();
        } catch (Throwable e) { replayLoading = false; fail("replay", e); }
    }

    private void pullSoon() { try { if (!MainActivity.linkRunning()) MainActivity.startLinkHost(a); MainActivity.requestPull(); } catch (Throwable ignored) { } }
}
