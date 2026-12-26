package com.noop.mgecg;

// FILE VERSION 0.153.0 (24 Dec 2026): (BELT) the H10 a reading started is stopped after it only while it is still that recording; the permission line names the Chest belt row on Today.
// FILE VERSION 0.151.0 (23 Dec 2026): (RECVFIX) a report path handed in from outside is opened only when it lies in this app's own folder.
// FILE VERSION 0.151.0 (23 Dec 2026): (H10AUTO) triGo: a run copy A only watches (L2) also follows the H10 switch (LeadH10Auto.armed). One line.
// FILE VERSION 0.151.0 (23 Dec 2026): (ACTIVE) ActivityBefore151 is set where the report context is.
// FILE VERSION 0.147.0 (19 Dec 2026): (S10) the live strap-check line keeps the strap's verdict as latched at its verdict record after a later contact break (EcgPage.liveVerdict147, as the ECG page); before a verdict it reads as before.
// FILE VERSION 0.145.0 (17 Dec 2026): (COPYH) copy H never launches another copy (triForward returns at once; copyhaudit fix). A no-op in A, B and C.
// FILE VERSION 0.144.0 (17 Dec 2026): (HRTEXT) the live strap-check line passes the ECG's own heart rate to StrapVerdict.describe (adds '; strap HR byte N vs ECG M bpm' when more than 5 bpm apart). Text only.
// FILE VERSION 0.129.0 (10 Dec 2026): (SAFEKEEP) holding a report in the old list takes it off the list: it moves into files/removed (SafeKeep.setAside), never deleted. Nothing else changed.
// FILE VERSION 0.123.0 (7 Dec 2026, READUX): Home's 'All reports' button (older screens) is 'All readings' and opens the Readings page (ReadingsActivity), which has every action the old list had (Send, delete, the lead run's result). Nothing else changes.
// FILE VERSION 0.123.0 (7 Dec 2026, LEADUX): the Lead runs page opens from the card on the ECG tab (pendingLeadPage, openLeadPageNow: the ECG page without the 5 s countdown, then the page); read-only
// views of the armed shared start and of a watched run for the page (leadTriAt, leadTriRun, leadObsRun, leadObsAt). TRI-GO itself is unchanged.
// FILE VERSION 0.119.0 (6 Dec 2026): the countdown pill of a lead run carries the run's badge of what it needs (RunNeeds.pillLine: "L9  ·  Hands only"). Nothing else changes.
// FILE VERSION 0.117.0 (6 Dec 2026): UxKit.initMode first in onCreate (Simple / Research decided once, before the ECG page writes its settings); checkNewReport tells the ECG page the new report file (Done card: Open report / Share PDF); the TRI-GO failure toast names the exception in Research mode only.
// FILE VERSION 0.108.1 (3 Dec 2026): staleStop(): when the button says STOP but the strap is no longer recording (MainActivity.readingRunning false for 3 s, or a STOP press then) the button goes back to START ECG and the page ends the reading; no reading is started. If the pull watchdog had cleared the flag without stopping the strap, MainActivity.stopLeftOn runs the full stop first.

// FILE VERSION 0.108.0 (2 Dec 2026): lead-run parts only. The watching copy's limit is LeadRun.watchMs() (a contact-timed run may record up to its 4-minute cap) and its top line says so (LeadCue.watchHead).
// leadWait(): the home copy whose own part of a contact-timed run stopped while another strap still records shows the same watch pill ("A stopped with 2:00 of contact · waiting for C"), then runs the
// result opener when every strap it waits for says done or dropped, at the cap + 15 s, or on a tap (LEAD_WAIT_END why=all_done | time | tap | cut | busy). The "Full pulls: A ✓ C …" line of LeadPull sits on the
// same pill when the page is idle (leadPullLine; a tap takes it away; a reading that starts takes it away, leadPullPillOff) and under the watch pill's lines. leadPullHold(): a reading runs, a shared start is
// armed or the 5 s countdown runs here (LeadPull never pulls then). The coordinator starts LeadPull.collect when it opens the result. Every other line, log line and behaviour is as 0.107.0.
// FILE VERSION 0.107.0 (2 Dec 2026): TRI-GO for lead runs launches, arms and starts only the run's straps (TriGo.chain with the run); a tapped copy that is not in the run (L2 tapped in A) coordinates: it launches the chain,
// shows the countdown and the other copies' status, does not press START (TRI_GO_OBSERVE), then opens the result card (TRI_GO_OBSERVE_END). The countdown pill names the straps, says which fingertip goes where in the
// last 10 s, buzzes at T-10 s and T0 in the copy in front, and in the home copy carries one status line per launched copy (LEAD_STATUS from LeadLink: ready / connecting / did not answer; TRI_GO_NO_ANSWER 8 s
// after a launch). A launched copy sends armed, ready and dropped to the home copy. A copy armed for a lead run takes the run's own settings (LeadRun.forceSettings) and gets them back when the start is dropped or
// cancelled (and at app start after 10 minutes). A hand press on START while a shared start is armed is ignored (TRI_GO_MANUAL_IGNORED). New log lines: TRI_GO_PLAN, TRI_GO_OBSERVE, TRI_GO_OBSERVE_END,
// TRI_GO_NO_ANSWER, TRI_GO_NOT_IN_RUN, TRI_GO_BUSY, TRI_GO_CANCELLED, TRI_GO_MANUAL_IGNORED; every older line keeps its name and fields.
// FILE VERSION 0.104.0 (1 Dec 2026, review fixes): onDestroy cancels a lead run's timers and lets the page go (LeadRun.detach); the Stand test's arming stamp (run_armed_ms) is set again inside the cuff question's callback (beginCountdown), so the cuff dialog cannot use up the arming window.
// FILE VERSION 0.104.0 (1 Dec 2026): multi-lead: tri_tap accepts every lead run (TriGo.isRun), the run length travels with the shared start (LeadRun.arm, extra TriGo.X_STOP), LeadRun.fired at TRI_GO_FIRE; a copy armed by another copy sets triRecv AND LeadRun.arm. Cuff: the cuff question (BpCapture.before) before the 5 s countdown of a reading opened from Today, the widget, the shortcut or the reminder, and before a lead run opened from the 12-lead session; never in a copy whose start came from another copy's TRI-GO (triRecv, takeTriRecv).
// FILE VERSION 0.98.0 (28 Nov 2026): launch extra tri_tap (the 12-lead session opens the ECG page and starts a lead run). Earlier notes follow.
// FILE VERSION 0.71.3 (20 Nov 2026): the posture tag is remembered for 45 minutes only (reading_tag_ms); an older tag is cleared at Start and the 0.39.0 auto-apply of the last tag no longer applies it (324.3); 0.42.0 (5 Nov 2026): Home shows this week and the streak, a Reminders button (own times for work days and days off), app shortcuts (Take an ECG, Pull now), the widget refresh. 0.41.0 (5 Nov 2026): the reading page is built by EcgPage (dropdown setup, pinned START / STOP, live noise, averaged beat, guided runs, result card); the posChips line that crashed the restyle since 0.39.0 is fixed; Pull now on Home. 0.39.0 (3 Nov): posture tag remembered (a reading is never saved untagged once a tag was used), position chip "H10 in hands". 0.2.1 (3 Oct): restyled ECG screen

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.print.PrintAttributes;
import android.print.PrintManager;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.content.Intent;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The new look, as a layer around the existing app. MainActivity extends this class instead of Activity and its
 * own code is not otherwise touched: it still builds the old debug UI and still owns every BLE and ECG
 * routine. When it calls setContentView(oldUi), this class keeps that UI underneath and puts the new screens on
 * top:
 *
 *   Home      connection status, "Take an ECG", the latest reading, all reports
 *   Reports   the saved reports, newest first
 *   Report    one plain-English report in a WebView, with Save as PDF
 *   (ECG)     the existing ECG screen, opened by pressing the old ECG button for you
 *   (Dev)     the old debug UI: long-press the title on Home; HOME button to come back
 *
 * Everything the new screens need from the old UI is found by the text on its buttons, so a button whose text
 * changes only makes that one action do nothing (a toast says so); nothing else breaks.
 * Reports are the HTML files EcgReport writes when a stored-ECG analysis finishes. Research only.
 */
public class NewLookActivity extends Activity {

    // The same palette and type as the opening screen (HealthViews), so the ECG pages look like the rest of the app.
    // PRIMARY is the main action colour (blue, like the Start button there); GREEN is only for "all good" status.
    static final int BG = HealthViews.BG, CARD = HealthViews.CARD, LINE = 0x1AFFFFFF, TEXT = HealthViews.INK,
            MUTED = HealthViews.MUT, PRIMARY = HealthViews.BLUE, GREEN = HealthViews.GREEN, AMBER = HealthViews.GOLD, RED = HealthViews.ROSE, INK = 0xFF05131E;

    static final int ST_HOME = 0, ST_REPORTS = 1, ST_REPORT = 2, ST_ECG = 3, ST_DEV = 4, ST_START = 5;

    private static final String ECG_BUTTON_PREFIX = "\u2764";           // the heart on the old ECG button
    private static final String SCAN_BUTTON_TEXT = "SCAN / CONNECT";
    private static final String ECG_SCREEN_MARKER = "MARK WHAT YOU ARE DOING";
    private static final String BACK_TEXT = "< BACK";

    private final Handler ui = new Handler(Looper.getMainLooper());

    View legacy;                       // the old UI, kept underneath
    int state = ST_HOME;
    private TextView dayLogStatus;   // 0.5.8: the all-day logger, one tap from Home
    private LinearLayout homeGlanceCard;     // 0.10.0: today on your feet, from the day log
    private TextView homeGlanceBody, homeWarn;
    private volatile boolean glanceLoading;
    private HealthViews.NavBar navBar;
    private View navScrim;

    private FrameLayout homeLayer, reportsLayer, reportLayer;
    private LinearLayout reportsList, homeLatestCard;
    private TextView homeConn, homeLatestTitle, homeLatestBody, reportTitle, banner, homeStreakTitle, homeStreakBody;
    private Button devPill, homeSendBtn, homeSendAll;      // 0.43.0: Send on the latest reading, Send all new

    private File bannerFile, openFile, latestFile;
    private long reportBaseline;
    private boolean reportBaselineSet;
    private boolean waitingConnect;
    private long waitStart, connectedSince;
    private View ecgContainerCache, statusViewCache;
    private int tickCount;
    private boolean ecgClosing;                                 // 0.27.3: the old ECG screen was closed by its own on-screen back arrow; the window is hidden before the next frame

    // restyled ECG screen
    private boolean ecgStyled;
    private Button ecgBackBtn, ecgStartBtn, markToggle, detailsToggle, packetsToggle;
    private TextView packetsView;                               // 0.22.2: the packets arriving, shown on the reading screen itself
    // 0.22.0: a reading started from the new tabs goes straight to the ECG screen (no old Home page in between), starts by itself after a countdown,
    // and Back returns to the ECG tab of the new app
    private boolean fromNew, counting, sawRunning, h10StartedHere;
    private int countLeft;
    private FrameLayout startLayer;
    private TextView startMsg, startSub, countdownCard;
    /** When the last reading from the new tabs ended (0 when none ran); HealthActivity shows "Preparing your report" for a few minutes after it. */
    static volatile long lastReadingEndMs;
    /** 0.131.0 (ECGBAR): when that reading began (the first moment this page saw it running); in memory only; the ECG bar matches its report (named by the reading's start) against it. */
    static volatile long lastReadingStartMs;
    private TextView ecgTips, ecgPrep, ecgStoredView;
    View[] markViews; private View[] detailViews; private EcgPage ecgPage;
    private int lastRunningState = -1;

    // ------------------------------------------------------------------ lifecycle

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        UxKit.initMode(this);                                          // 0.117.0 (F4): Simple / Research decided once, before the ECG page writes labrador_ecg_control
        ScaleSetting.load(this);                                       // 0.54.0
        EcgScenario.load(this);                                        // 0.79.0
        EcgReport.reportDir = getExternalFilesDir(null);
        EcgReport.appCtx = getApplicationContext();                    // 0.39.0
        ActivityBefore151.install(this);      // 0.151.0 ACTIVE
        try { EcgReminder.schedule(getApplicationContext()); EcgWidget.refreshAll(getApplicationContext()); publishShortcuts(); } catch (Throwable ignored) { }      // 0.42.0
        try { LeadLink.attach(this); LeadRun.restoreIfStale(this); } catch (Throwable ignored) { }      // 0.107.0: a lead run's settings still held 10 minutes after it was armed go back (crash, force stop)
        LeadRebuild.auto(this);      // copies B and C: their part of a guided recording that was cut off goes to copy A      // 0.155.0 CHEST3
        try {
            getWindow().setStatusBarColor(BG);
        } catch (Throwable ignored) {
            // cosmetic only
        }
    }

    /** MainActivity calls this once with its debug UI. Keep it, and layer the new screens on top. */
    @Override
    public void setContentView(View view) {
        legacy = view;
        ecgContainerCache = null;
        statusViewCache = null;

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(BG);
        root.addView(view, new FrameLayout.LayoutParams(-1, -1));

        homeLayer = buildHome();
        reportsLayer = buildReports();
        reportLayer = buildReport();
        root.addView(homeLayer, new FrameLayout.LayoutParams(-1, -1));
        root.addView(reportsLayer, new FrameLayout.LayoutParams(-1, -1));
        root.addView(reportLayer, new FrameLayout.LayoutParams(-1, -1));
        startLayer = buildStart();
        root.addView(startLayer, new FrameLayout.LayoutParams(-1, -1));
        startLayer.setVisibility(View.GONE);

        devPill = pillButton("HOME", CARD, TEXT);
        devPill.setTextSize(14);
        devPill.setVisibility(View.GONE);
        devPill.setOnClickListener(v -> showHome());
        FrameLayout.LayoutParams pl = new FrameLayout.LayoutParams(-2, dp(44), Gravity.BOTTOM | Gravity.END);
        pl.setMargins(0, 0, dp(12), dp(12));
        root.addView(devPill, pl);

        countdownCard = tv("", 16, INK, true);
        countdownCard.setGravity(Gravity.CENTER);
        countdownCard.setPadding(dp(16), dp(16), dp(16), dp(16));
        countdownCard.setBackground(round(PRIMARY, 20));
        countdownCard.setTextColor(0xFF05131E);
        countdownCard.setVisibility(View.GONE);
        countdownCard.setOnClickListener(v -> { counting = false; hideCountdown(); toast("Not starting by itself. Press Start when you are ready."); });
        FrameLayout.LayoutParams cdp = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
        cdp.setMargins(dp(16), 0, dp(16), dp(40));
        root.addView(countdownCard, cdp);

        banner = tv("Your report is ready  \u00b7  View", 15, INK, true);
        banner.setGravity(Gravity.CENTER);
        banner.setPadding(dp(16), dp(14), dp(16), dp(14));
        banner.setBackground(round(PRIMARY, 16));
        banner.setVisibility(View.GONE);
        banner.setOnClickListener(v -> {
            if (bannerFile != null) openReport(bannerFile);
        });
        FrameLayout.LayoutParams bl = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
        bl.setMargins(dp(16), 0, dp(16), dp(16));
        root.addView(banner, bl);

        // the same bottom bar as the opening screen, shown on Home and the reports list (hidden while recording or reading a report)
        navScrim = new View(this) {
            @Override protected void onDraw(android.graphics.Canvas cv) {
                android.graphics.Paint p = new android.graphics.Paint();
                p.setShader(new android.graphics.LinearGradient(0, 0, 0, getHeight(), 0x0007090C, 0xFF07090C, android.graphics.Shader.TileMode.CLAMP));
                cv.drawRect(0, 0, getWidth(), getHeight(), p);
            }
        };
        root.addView(navScrim, new FrameLayout.LayoutParams(-1, dp(130), Gravity.BOTTOM));
        navBar = new HealthViews.NavBar(this, 2, t ->
                startActivity(new android.content.Intent(this, HealthActivity.class).putExtra("tab", t)
                        .addFlags(android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP | android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP)));
        FrameLayout.LayoutParams nbp = new FrameLayout.LayoutParams(-1, dp(68), Gravity.BOTTOM);
        nbp.setMargins(dp(14), 0, dp(14), dp(18));
        root.addView(navBar, nbp);
        updateNav();
        root.getViewTreeObserver().addOnPreDrawListener(() -> {      // 0.27.3: any way the old ECG screen closes (on-screen arrow too) is caught before the frame that would show the old page
            if (state == ST_ECG && !ecgClosing && ecgContainerCache != null && ecgContainerCache.getVisibility() != View.VISIBLE) {
                ecgClosing = true;
                if (fromNew) {
                    View content = findViewById(android.R.id.content);
                    if (content != null) content.setAlpha(0f);
                    ui.post(() -> { try { onTick(); } catch (Throwable ignored) { } });
                } else showHome();
                return false;
            }
            return true;
        });
        super.setContentView(root);
        if (handoffLaunch) { handoffLaunch = false; hiddenRoot = root; root.setVisibility(View.GONE); }      // 0.67.0: built, but not measured or drawn until it is really opened
        android.content.Intent li0 = getIntent();
        if (li0 != null && li0.getBooleanExtra("start_ecg", false) || pendingEcg) { fromNew = true; showStarting("Getting your strap ready\u2026", ""); }
        else showHome();
        ui.removeCallbacks(tick);
        ui.postDelayed(tick, 500);
        handleLaunchExtras(getIntent());
    }

    /** HealthActivity can ask for a saved report to be opened or an ECG reading to be started. */
    private void handleLaunchExtras(android.content.Intent in) {
        if (in == null) return;
        if (in.getBooleanExtra(KeepAlive.EXTRA_RESUME, false)) {      // tapped the "day logger paused / no strap data" alert
            in.removeExtra(KeepAlive.EXTRA_RESUME);
            KeepAlive.cancel(this);
            ui.postDelayed(() -> connectOnly(), 1500);
        }
        if (in.getBooleanExtra("pull_now", false)) {      // 0.42.0: the "Pull now" app shortcut
            in.removeExtra("pull_now");
            ui.postDelayed(() -> PullNow.request(this), 1500);
        }
        final String tapRun = in.getStringExtra("tri_tap");      // 0.98.0: the 12-lead session asks this copy to open the ECG page and start a lead run (TRI-GO with a tag)
        if (tapRun != null) {
            in.removeExtra("tri_tap");
            if (TriGo.isRun(tapRun)) {      // 0.104.0: every lead run (L1 to L6, LS, L6V1 to L6V6)
                ui.postDelayed(() -> {
                    try {
                        if (!isConnected()) { toast("Connect this strap first."); return; }
                        if (state != ST_ECG) { boolean fn = fromNew; fromNew = false; try { openEcgScreen(); } finally { fromNew = fn; } }      // 0.104.0 (merge): no 5 s countdown here (the shared start replaces it), so its cuff question cannot come up as a second one
                        ui.postDelayed(() -> BpCapture.before(this, () -> triGo(tapRun)), 1500L);      // 0.104.0: the cuff question once, in the tapped copy, BEFORE triGo fixes the shared start time (now + 30 s) and launches the chain
                    } catch (Throwable e) { toast(UxKit.research(this) ? "Could not start the lead run: " + e : "The lead run could not start; the rest works."); }
                }, 900L);
            }
        }
        final String rp = in.getStringExtra("open_report");
        if (rp != null || in.getBooleanExtra("start_ecg", false)) { pendingReport = null; pendingEcg = false; }   // one path handles it, not two
        if (rp != null && !OwnFile.inside(new File(rp), getExternalFilesDir(null), getFilesDir())) { in.removeExtra("open_report"); toast("Could not read that report."); return; }      // 0.151.0 RECVFIX: this screen can be opened by other apps: only a report in this app's own folder is shown
        if (rp != null) {
            in.removeExtra("open_report");
            ui.postDelayed(() -> openReport(new File(rp)), 700);
        } else if (in.getBooleanExtra("start_ecg", false)) {
            in.removeExtra("start_ecg");
            final long triAt = in.getLongExtra(TriGo.X_AT, 0L);      // 0.78.0 TRI-GO: started by another copy
            final String triCh = in.getStringExtra(TriGo.X_CHAIN) == null ? "" : in.getStringExtra(TriGo.X_CHAIN), triHm = in.getStringExtra(TriGo.X_HOME) == null ? "" : in.getStringExtra(TriGo.X_HOME);
            final String triRn = in.getStringExtra(TriGo.X_RUN) == null ? "" : in.getStringExtra(TriGo.X_RUN);
            in.removeExtra(TriGo.X_AT); in.removeExtra(TriGo.X_CHAIN); in.removeExtra(TriGo.X_HOME); in.removeExtra(TriGo.X_RUN);
            if (triAt > 0L) {
                long tn = System.currentTimeMillis();
                final String me = TriGo.suffix(getPackageName());
                if (TriGo.acceptable(triAt, tn) && TriGo.isCopy(triHm) && TriGo.isRun(triRn) && !TriGo.uses(triRn, me)) {      // 0.107.0: not a strap of this run (a home copy of an older version launched every copy): pass the chain on, do not arm, do not start
                    in.removeExtra(TriGo.X_STOP);
                    triLog("TRI_GO_NOT_IN_RUN at_ms=" + triAt + " copy=" + me + " run=" + triRn + " rest=" + triCh);
                    ui.postDelayed(() -> triForward(triCh, triHm, triAt, triRn), TriGo.FORWARD_MS);
                    fromNew = false; if (state == ST_START) showHome();
                    return;
                }
                if (TriGo.acceptable(triAt, tn) && TriGo.isCopy(triHm)) {
                    triAtMs = triAt; triHome = triHm; counting = false; triLead = TriGo.isRun(triRn) ? triRn : ""; triRecv = true;
                    triObserve = false; triTapMs = 0L; triBuzz10 = false; triReadySent = false; triChainLetters = ""; triMissing = ""; triNoAnswer = ""; triLetters = triInstalledLetters(triLead); stopObserve();      // 0.107.0
                    pullLineAt = Math.max(pullLineAt, triAt); pullLineNow = null; pullPill = false;      // 0.108.0: an older run's "Full pulls" line leaves the pill
                    LeadRun.arm(triAt, in.getIntExtra(TriGo.X_STOP, TriGo.STOP_S), triHm); in.removeExtra(TriGo.X_STOP);      // 0.104.0: the run length travels with the shared start
                    triLog("TRI_GO_ARMED at_ms=" + triAt + " in_ms=" + (triAt - tn) + " copy=" + TriGo.suffix(getPackageName()) + " rest=" + triCh);
                    try { LeadLink.sendStatus(this, triHm, triLead, triAt, "armed", 0, 0, 0, 0, -1); } catch (Throwable ignored) { }      // 0.107.0: the home copy sees this copy answered
                    if (!triLead.isEmpty()) LeadRun.forceSettings(this, triLead);      // 0.107.0: the run's own settings for its 2 minutes, before the page and the reading start
                    ui.postDelayed(() -> triForward(triCh, triHm, triAt), TriGo.FORWARD_MS);
                } else triLog("TRI_GO_REFUSED at_ms=" + triAt + " now_ms=" + tn);
            }
            if (in.getBooleanExtra("stand_test", false)) { in.removeExtra("stand_test"); armStand(); }      // 0.54.0 idea 4: the morning reminder's Stand test action
            fromNew = true;
            showStarting("Getting your strap ready\u2026", "");
            ui.postDelayed(() -> takeEcg(), 250);
        }
    }

    // ------------------------------------------------------------------ 0.78.0 TRI-GO: one tap starts the reading in all installed copies (A, B, C) at one phone-clock time
    private long triAtMs;                                  // 0 = not armed; the shared start, phone clock (ms)
    private String triLead = "";                           // 0.88.0: the lead run of this shared start (TriGo.RUNS) or ""
    private String triHome = "";                           // the copy that was tapped (brought back to the front at the end of the chain)
    private final Runnable triRun = new Runnable() { @Override public void run() { triTick(); } };
    // 0.107.0: the straps of the shared start, the home copy's view of the copies it launched, the coordinator of a run it is not part of
    private boolean triObserve;                            // this copy was tapped for a run that does not use its strap: it launches, counts down and shows the result, it does not record
    private long triTapMs;                                 // home copy: when it was tapped (the answer deadline of each launched copy counts from it)
    private String triLetters = "", triChainLetters = "", triMissing = "", triNoAnswer = "";      // the copies that start (installed), the copies launched in chain order, the run's straps not installed, the copies logged as not answering
    private boolean triBuzz10, triReadySent;               // the T-10 s buzz is done; the "ready" status was sent (a launched copy)
    private String obsRun = "", obsLetters = "", obsLaunched = ""; private long obsAt, obsStopMs;
    private final Runnable obsTick = new Runnable() { @Override public void run() { try { observeTick(); } catch (Throwable ignored) { } } };
    static final long OBS_RESULT_MS = 15000L;              // the watching copy opens the result card this long after the run's stop time at the latest (sooner when every launched copy said done)

    /** App-log line through MainActivity.logRaw (private there, so by reflection; the plain Android log if that fails). */
    void triLog(String s) {
        try { java.lang.reflect.Method m = MainActivity.class.getDeclaredMethod("logRaw", String.class); m.setAccessible(true); m.invoke(this, s); }
        catch (Throwable e) { android.util.Log.i("TRI_GO", s); }
    }

    private boolean triInstalled(String pkg) {
        try { getPackageManager().getPackageInfo(pkg, 0); return true; } catch (Throwable e) { return false; }
    }

    /** The Lab's T row: this copy fixes the start time (now + 30 s), arms itself and launches the other installed copies in turn; the last one brings this copy back to the front. */
    void triGo() { triGo(""); }
    /** 0.88.0: the same shared start, tagged as a lead run (TriGo.RUNS); every copy writes lead_run and lead_role into the notes of its reading. */
    void triGo(String run) {
        try {
            triLead = TriGo.isRun(run) ? run : ""; triRecv = false;
            if (ecgStartBtn != null && ecgStartBtn.getText().toString().startsWith("STOP")) { toast("A reading is already running here."); return; }
            if (state != ST_ECG || ecgStartBtn == null) { toast("Open the ECG page first."); return; }
            final long now = System.currentTimeMillis(), at = now + TriGo.LEAD_MS;
            final String self = getPackageName(), me = TriGo.suffix(self);
            boolean[] inst = new boolean[TriGo.PKGS.length];
            for (int i = 0; i < inst.length; i++) inst[i] = TriGo.PKGS[i].equals(self) || triInstalled(TriGo.PKGS[i]);
            final String chain = TriGo.chain(self, inst, triLead);      // 0.107.0: only the copies the run uses (a plain TRI-GO: every installed copy)
            final boolean observe = !triLead.isEmpty() && !TriGo.uses(triLead, me);      // 0.107.0: tapped in a copy the run does not use: coordinate, do not record
            final String launch = TriGo.lettersOf(chain), straps = TriGo.straps(triLead);
            String missing = ""; for (int i = 0; i < inst.length; i++) if (!inst[i] && !straps.isEmpty() && straps.contains(TriGo.LETTERS[i])) missing += TriGo.LETTERS[i];
            if (observe && chain.isEmpty()) { toast("Run " + TriGo.base(triLead) + " needs strap " + TriGo.names(straps) + ", and no copy of it is installed here."); triLead = ""; return; }
            counting = false;                                          // the 5 s countdown must not also start it
            stopObserve();
            pullLineAt = at; pullLineNow = null; pullPill = false;     // 0.108.0: a new run: an older run's "Full pulls" line leaves the pill
            triAtMs = at; triHome = self;
            triObserve = observe; triTapMs = now; triBuzz10 = false; triReadySent = true; triChainLetters = launch; triMissing = missing; triNoAnswer = "";
            triLetters = TriGo.sorted((observe ? "" : me) + launch);
            // was: LeadRun.arm(at, TriGo.STOP_S, self);      // 0.104.0: one fixed length for every copy of a lead run      // 0.155.0 CHEST3 (was)
            LeadRun.arm(at, LeadClip.stopS(triLead), self);      // 0.104.0: one fixed length for every copy of a lead run      // 0.155.0 CHEST3
            LeadRun.launched(launch);                 // 0.107.0: note lead_launch of the home copy's reading
            triLog("TRI_GO_TAP at_ms=" + at + " copy=" + TriGo.suffix(self) + " chain=" + chain + " run=" + triLead);
            triLog("TRI_GO_PLAN at_ms=" + at + " run=" + (triLead.isEmpty() ? "-" : triLead) + " straps=" + (straps.isEmpty() ? "all" : straps) + " launch=" + (launch.isEmpty() ? "none" : launch) + " observe=" + (observe ? 1 : 0) + " missing=" + (missing.isEmpty() ? "none" : missing));
            if (!triLead.isEmpty() && !observe) LeadRun.forceSettings(this, triLead);      // 0.107.0: the run's own settings for its 2 minutes
            if (!triLead.isEmpty() && observe) LeadH10Auto.armed(this, triLead, at);      // 0.151.0 H10AUTO
            String r = TriGo.base(triLead);
            if (triLead.isEmpty()) toast(chain.isEmpty() ? "TRI-GO: no other copy is installed; this strap only." : "TRI-GO: opening the other copies; all start together at the time shown.");
            else if (observe) toast("Run " + r + ": opening " + TriGo.names(launch) + ". " + TriGo.names(triLetters) + " start together at the time shown; this copy (" + me + ") does not record and shows the result.");
            else toast("Run " + r + ": " + (launch.isEmpty() ? "only strap " + me + " records" : "opening " + TriGo.names(launch) + ". " + TriGo.names(triLetters) + " start together at the time shown")
                    + (missing.isEmpty() ? "." : ". " + TriGo.names(missing) + ": not installed on this phone."));
            ui.removeCallbacks(triRun); ui.post(triRun);
            if (!chain.isEmpty()) ui.postDelayed(() -> triForward(chain, self, at), TriGo.FIRST_LAUNCH_MS);
        } catch (Throwable e) { triAtMs = 0L; try { LeadRun.disarm(); LeadRun.restoreSettings(this, this, "failed"); } catch (Throwable ignored) { } toast(UxKit.research(this) ? "TRI-GO failed: " + e : "The shared start did not work; this strap can still start on its own."); }      // 0.107.0 review fix: settings forced before the failure go back
    }

    /** 0.107.0: the copies of a run that are installed here, A, B, C order (a plain TRI-GO: every installed copy). */
    private String triInstalledLetters(String run) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < TriGo.PKGS.length; i++) if (TriGo.uses(run, TriGo.LETTERS[i]) && (TriGo.PKGS[i].equals(getPackageName()) || triInstalled(TriGo.PKGS[i]))) sb.append(TriGo.LETTERS[i]);
        return sb.toString();
    }

    /** 0.107.0: true while a shared start is armed in this copy and its time has not come (a hand press on START is then ignored). */
    boolean triArmedNow() { return triAtMs > 0L && System.currentTimeMillis() < triAtMs; }

    /** 0.107.0: a hand press on START while armed: no reading, a toast and TRI_GO_MANUAL_IGNORED. */
    void triManualPress() {
        try {
            long now = System.currentTimeMillis(); String me = TriGo.suffix(getPackageName()), clock = TriGo.clock(triAtMs, java.util.TimeZone.getDefault());
            String with = TriGo.names(TriGo.without(triLetters, me));
            toast(triObserve ? "This copy does not record in run " + TriGo.base(triLead) + ": " + TriGo.names(triLetters) + " start by themselves at " + clock + ". No need to press START."
                    : "This copy starts by itself at " + clock + (with.isEmpty() ? "" : " together with " + with) + ". No need to press START.");
            triLog("TRI_GO_MANUAL_IGNORED at_ms=" + triAtMs + " now_ms=" + now + " left_ms=" + (triAtMs - now) + " copy=" + me + " run=" + (triLead.isEmpty() ? "-" : triLead));
        } catch (Throwable ignored) { }
    }

    /** 0.107.0: this screen is in front (a buzz is felt where the user looks). */
    boolean inFront() { return resumedNow && !isFinishing(); }

    /** 0.107.0: LeadRun changed the strap position: the setup line of the page follows. */
    void leadSettingsChanged() { try { if (ecgPage != null) ecgPage.refreshSummary(); } catch (Throwable ignored) { } }

    /** 0.107.0: the armed start ends without firing (dropped, a reading already running, cancelled): the home copy hears it, the run's settings go back. */
    private void triEnd(String why) {
        try { if (triAtMs > 0L && !triHome.equals(getPackageName())) LeadLink.sendStatus(this, triHome, triLead, triAtMs, "dropped", 0, 0, 0, 0, -1); } catch (Throwable ignored) { }
        try { LeadRun.disarm(); LeadRun.restoreSettings(this, this, why); } catch (Throwable ignored) { }
        triAtMs = 0L; hideCountdown();
    }

    /** 0.107.0: the countdown pill of this copy: the straps that start, the fingertips in the last 10 s, and in the home copy one line per launched copy (and the run's straps not installed). */
    private String triPill(long now) {
        String me = TriGo.suffix(getPackageName());
        String fingers = triLead.isEmpty() ? "" : LeadText.fingersLine(triLead, triLetters);
        StringBuilder st = new StringBuilder();
        if (triHome.equals(getPackageName())) {
            int n = triChainLetters.length(); long[] ans = new long[n]; LeadText.Peer[] ps = new LeadText.Peer[n];
            for (int k = 0; k < n; k++) { ps[k] = LeadLink.peer(String.valueOf(triChainLetters.charAt(k)), triAtMs); ans[k] = ps[k] == null ? 0L : ps[k].firstRxMs; }
            for (int k = 0; k < n; k++) {
                String l = String.valueOf(triChainLetters.charAt(k));
                boolean late = ps[k] == null && triTapMs > 0L && now >= TriGo.answerDeadline(triTapMs, ans, k);
                if (late && !triNoAnswer.contains(l)) { triNoAnswer += l; triLog("TRI_GO_NO_ANSWER copy=" + l + " at_ms=" + triAtMs + " run=" + (triLead.isEmpty() ? "-" : triLead) + " since_tap_ms=" + (now - triTapMs)); }
                st.append(st.length() > 0 ? "\n" : "").append(LeadText.preLine(l, ps[k], late));
            }
            for (int k = 0; k < triMissing.length(); k++) { String l = String.valueOf(triMissing.charAt(k)); st.append(st.length() > 0 ? "\n" : "").append(l).append(": ").append(TriGo.appName(l)).append(" is not installed on this phone"); }
            if (triObserve) st.append(st.length() > 0 ? "\n" : "").append(me).append(" does not record in ").append(TriGo.base(triLead)).append(": it shows the result here");
        }
        return TriGo.pill(triAtMs, now, java.util.TimeZone.getDefault(), triLetters, fingers, st.toString(), RunNeeds.pillLine(triLead));      // 0.119.0: the run's badge
    }

    // 0.107.0: the copy that coordinates a run it is not part of: the other copies' status once a second, then the result card
    private void startObserve(String run, long at, String letters, String launched) {
        obsRun = run; obsAt = at; obsLetters = letters; obsLaunched = launched; obsStopMs = at + LeadRun.watchMs();      // 0.108.0: a contact-timed run may record up to its cap
        obsOpen = null; obsWait = ""; obsOwnContactMs = 0L;      // 0.108.0: the coordinator; leadWait sets these for the waiting home copy
        LeadRun.peersReset(); LeadRun.disarm();
        ui.removeCallbacks(obsTick); ui.post(obsTick);
    }
    private void stopObserve() {
        if (obsOpen != null) { try { LeadLink.log(this, "LEAD_WAIT_END at_ms=" + obsAt + " run=" + obsRun + " why=cut"); } catch (Throwable ignored) { } obsOpen = null; }      // 0.108.0: the wait was given up (a new start, a guided run, the screen closed)
        obsRun = ""; ui.removeCallbacks(obsTick);
    }
    private void observeTick() {
        if (obsRun.isEmpty() || isFinishing() || isDestroyed()) return;
        long now = System.currentTimeMillis();
        String waitOn = obsWait.isEmpty() ? obsLaunched : obsWait;      // 0.108.0: the waiting home copy waits only for the straps that still recorded
        boolean allDone = !waitOn.isEmpty(); StringBuilder notDone = new StringBuilder();
        for (int i = 0; i < waitOn.length(); i++) { LeadText.Peer p = LeadLink.peer(String.valueOf(waitOn.charAt(i)), obsAt); if (p == null || !("done".equals(p.state) || "dropped".equals(p.state))) { allDone = false; notDone.append(waitOn.charAt(i)); } }
        if (allDone || now >= obsStopMs + OBS_RESULT_MS) { observeResult(allDone ? "all_done" : "time"); return; }
        long left = Math.max(0L, obsStopMs - now);
        String head;
        if (obsOpen != null) head = LeadCue.waitHead(TriGo.suffix(getPackageName()), obsOwnContactMs, notDone.toString());      // 0.108.0
        else if (LeadRun.CONTACT_TIMED) head = LeadCue.watchHead(obsRun, obsLetters, LeadRun.armedStopS(), left);      // 0.108.0
        else head = TriGo.base(obsRun) + " running: " + TriGo.names(obsLetters) + " record  \u00b7  " + (left > 0L ? String.format(java.util.Locale.UK, "stops by itself in %d:%02d", left / 60000L, (left / 1000L) % 60L) : "stopped, waiting for the packets") + "  (tap: result now)";
        String lines = LeadRun.peerLines(this, obsRun, TriGo.suffix(getPackageName()), obsAt, obsAt, now, obsLaunched, inFront());
        String pill = lines.isEmpty() ? head : head + "\n" + lines;
        if (pullLineNow != null && pullLineAt == obsAt) pill = pill + "\n" + pullLineNow;      // 0.108.0: "Full pulls: A ✓ C …"
        if (ecgPage != null && !counting && triAtMs == 0L) ecgPage.setCountdown(pill);      // 0.108.0 merge (REVIEW_B): never over the 5 s countdown or an armed start
        ui.postDelayed(obsTick, 1000L);
    }
    private void observeResult(String why) {
        String key = obsRun + "|" + obsAt, r = obsRun; long at = obsAt; String launched = obsLaunched;
        Runnable open = obsOpen; obsOpen = null;      // 0.108.0: set = the home copy waited for the later stop of another strap
        stopObserve(); hideCountdown();
        if (open != null) {
            boolean busy = ecgPage != null && ecgPage.isRunning();      // a new reading runs here: no card on top of it
            try { LeadLink.log(this, "LEAD_WAIT_END at_ms=" + at + " run=" + r + " why=" + (busy ? "busy" : why)); } catch (Throwable ignored) { }
            if (busy) toast(LeadPage.RESULT_WHERE);
            else { try { if (!isFinishing() && !isDestroyed()) open.run(); } catch (Throwable ignored) { } }
        } else {
            triLog("TRI_GO_OBSERVE_END at_ms=" + at + " run=" + r + " why=" + why);
            try { if (!isFinishing() && !isDestroyed()) LeadSheet.openResult(this, key); } catch (Throwable ignored) { }
            try { LeadPull.collect(this, r, at, LeadPull.expected(r, TriGo.suffix(getPackageName()), false, launched, at), launched); } catch (Throwable ignored) { }      // 0.108.0: the copies' pulls, then one zip
        }
        try { if (pullLineNow != null) leadPullLine(pullLineAt, pullLineNow); } catch (Throwable ignored) { }      // 0.108.0: the pulls line keeps the pill
    }
    /** 0.107.0: a tap on the countdown pill while this copy watches a run opens the result card at once (true); otherwise false (the tap cancels as before). 0.108.0: a tap on the "Full pulls" line takes it away (true). */
    boolean triPillTap() {
        if (!obsRun.isEmpty()) { observeResult("tap"); return true; }
        if (pullPill && triAtMs == 0L && !counting) { pullPill = false; hideCountdown(); return true; }
        return false;
    }

    // ------------------------------------------------------------------ 0.108.0: the home copy waits for the later stop; the "Full pulls" line; LeadPull's hold
    private Runnable obsOpen;                 // the waiting home copy's result opener (null = the coordinator, which opens the card itself)
    private String obsWait = ""; private long obsOwnContactMs;
    private String pullLineNow; private long pullLineAt; private boolean pullPill;
    /** LeadRun.end in the home copy: its own part stopped while the straps in waitFor still record. The watch pill shows them; open runs when they are done or dropped, at the cap + 15 s, or on a tap. */
    void leadWait(String run, long at, String launched, String waitFor, long ownContactMs, Runnable open) {
        startObserve(run, at, TriGo.straps(run), launched == null ? "" : launched);
        obsOpen = open; obsWait = waitFor == null ? "" : waitFor; obsOwnContactMs = ownContactMs;
    }
    /** LeadPull: the "Full pulls" line of the run with this shared start. It shows on the page's pill only while the pill is free (no countdown, no watch, no reading); the watch pill carries it itself. */
    void leadPullLine(long triAt, String s) {
        try {
            if (triAt < pullLineAt) return;      // an older run's line: a newer run has the pill
            pullLineAt = triAt; pullLineNow = s;
            if (s == null || triAtMs > 0L || !obsRun.isEmpty() || counting || ecgPage == null || ecgPage.isRunning()) return;
            pullPill = true; ecgPage.setCountdown(s);
        } catch (Throwable ignored) { }
    }
    /** A reading starts: the "Full pulls" line leaves the pill. */
    void leadPullPillOff() { try { if (!pullPill) return; pullPill = false; if (ecgPage != null && triAtMs == 0L && obsRun.isEmpty() && !counting) ecgPage.setCountdown(null); } catch (Throwable ignored) { } }
    /** True while LeadPull must not start a pull here: a reading runs, a shared start is armed, or the 5 s countdown runs. */
    boolean leadPullHold() {
        try { return counting || triAtMs > 0L || (ecgPage != null && ecgPage.isRunning()) || (ecgStartBtn != null && ecgStartBtn.getText().toString().startsWith("STOP")); } catch (Throwable e) { return true; }
    }

    /** 0.88.0: the lead run of the reading that is starting now ("" for an ordinary reading); read once by the ECG page when it writes the notes. A run tag older than the TRI-GO give-up time is dropped. */
    private long triRunFiredMs;
    private boolean triRecv;      // 0.104.0: the armed shared start came from another copy (this copy was not tapped)
    /** 0.104.0: true once for a reading whose start was fired by another copy's TRI-GO: the ECG page does not ask for a cuff reading after it (the copy that was tapped does). */
    boolean takeTriRecv() { boolean r = triRecv && System.currentTimeMillis() - triRunFiredMs < 90000L; triRecv = false; return r; }
    String takeLeadRun() { String r = triLead; triLead = ""; return r != null && TriGo.isRun(r) && System.currentTimeMillis() - triRunFiredMs < 90000L ? r : ""; }

    /** Launches the next copy of the chain with the shared start time (explicit intent, the widget's flags), or, when the chain is empty, brings the copy that was tapped back to the front. */
    private void triForward(String chain, String home, long at) { triForward(chain, home, at, triLead); }
    /** 0.107.0: the same with the run passed in (a copy that is not in the run passes the chain on without arming). */
    private void triForward(String chain, String home, long at, String run) {
        if (BuildConfig.COPY_H) return;      // 0.145.0 COPYH
        try {
            String next = TriGo.first(chain);
            android.content.Intent it = new android.content.Intent().setClassName(next.isEmpty() ? home : next, TriGo.ACTIVITY)
                    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK | android.content.Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
            if (next.isEmpty()) {
                if (!TriGo.isCopy(home) || home.equals(getPackageName())) return;
                triLog("TRI_GO_HOME to=" + TriGo.suffix(home));
            } else {
                it.putExtra("stay", true).putExtra("start_ecg", true).putExtra(TriGo.X_AT, at).putExtra(TriGo.X_CHAIN, TriGo.rest(chain)).putExtra(TriGo.X_HOME, home).putExtra(TriGo.X_RUN, run == null ? "" : run).putExtra(TriGo.X_STOP, LeadRun.armedStopS());
                triLog("TRI_GO_LAUNCH to=" + TriGo.suffix(next) + " at_ms=" + at);
            }
            startActivity(it);
        } catch (Throwable e) { triLog("TRI_GO_FORWARD_FAILED " + e); }
    }

    /** Waits for the reading page (the strap may still be connecting), shows the countdown pill, and at the start time presses START (at once and logged late if the page came up after it). */
    private void triTick() {
        if (triAtMs <= 0L) return;
        long now = System.currentTimeMillis();
        if (isFinishing() || isDestroyed() || TriGo.expired(triAtMs, now)) { triLog("TRI_GO_DROPPED at_ms=" + triAtMs + " state=" + state); triEnd("dropped"); return; }
        if (state != ST_ECG || ecgStartBtn == null) { ui.postDelayed(triRun, 300L); return; }
        if (ecgStartBtn.getText().toString().startsWith("STOP")) { triLog("TRI_GO_BUSY at_ms=" + triAtMs + " copy=" + TriGo.suffix(getPackageName()) + " run=" + (triLead.isEmpty() ? "-" : triLead)); triEnd("busy"); return; }      // 0.107.0: a reading already runs here: the start is given up (logged, the home copy told)
        if (!triReadySent) { try { if (isConnected()) { triReadySent = true; LeadLink.sendStatus(this, triHome, triLead, triAtMs, "ready", 0, 0, 0, 0, -1); } } catch (Throwable ignored) { } }      // 0.107.0: page up, strap connected
        long left = triAtMs - now;
        if (left <= 0L) {
            long at = triAtMs; triAtMs = 0L; counting = false; hideCountdown();
            if (inFront()) LeadRun.buzz(this, 2);      // 0.107.0: a double buzz at the start, where the user looks
            if (triObserve) {      // 0.107.0: this copy is not in the run: it does not press START; it shows the other copies and then the result
                triLog("TRI_GO_OBSERVE at_ms=" + at + " now_ms=" + now + " run=" + triLead + " straps=" + triLetters);
                String r = triLead; triLead = ""; triObserve = false;
                startObserve(r, at, triLetters, triChainLetters);
                return;
            }
            triLog("TRI_GO_FIRE at_ms=" + at + " now_ms=" + now + " late_ms=" + (now - at) + " run=" + triLead);
            triRunFiredMs = now; LeadRun.fired(now);
            ecgStartBtn.performClick();      // performClick goes to the click listener directly: EcgPage's touch guard (TRI_GO_MANUAL_IGNORED) sees only a hand on the screen
            try {      // 0.107.0 review fix: the press started no reading (strap not connected at the start time): the run's settings go back now, not after the next ordinary reading
                if (!ecgStartBtn.getText().toString().startsWith("STOP")) {
                    triLog("TRI_GO_NOT_STARTED at_ms=" + at + " copy=" + TriGo.suffix(getPackageName()) + " run=" + (triLead.isEmpty() ? "-" : triLead));
                    if (!triHome.equals(getPackageName())) LeadLink.sendStatus(this, triHome, triLead, at, "dropped", 0, 0, 0, 0, -1);
                    LeadRun.restoreSettings(this, this, "not_started");
                }
            } catch (Throwable ignored) { }
            return;
        }
        if (left <= TriGo.FINGERS_S * 1000L && !triBuzz10) { triBuzz10 = true; if (inFront()) LeadRun.buzz(this, 1); }      // 0.107.0: T-10 s
        if (ecgPage != null) { try { ecgPage.setCountdown(triPill(now)); } catch (Throwable e) { ecgPage.setCountdown(TriGo.pill(triAtMs, now, java.util.TimeZone.getDefault())); } }
        ui.postDelayed(triRun, TriGo.tickDelay(left));
    }

    /** 0.54.0: arms run G (lying to standing, 3 min) for the reading that starts after the strap is ready. The arming stamp is set 4 minutes ahead so the connect wait and the 5 s countdown do not expire it (a run is valid 90 s after its stamp); it is one-shot and cleared when the reading ends. */
    private long standArmMs;      // 0.104.0: when the Stand test action armed run G in this screen (0 = it did not); beginCountdown stamps it again when the cuff question has been answered
    private void armStand() {
        try {
            standArmMs = System.currentTimeMillis();
            getSharedPreferences("labrador_ecg_control", MODE_PRIVATE).edit().putString("run_id", "G").putLong("run_armed_ms", System.currentTimeMillis() + 240000L).putString("reading_tag", "Lying").putString("reading_tag_last", "Lying").putLong("reading_tag_ms", System.currentTimeMillis()).putString("position_tag", "").apply();
            readingTag = "Lying"; positionTag = "";
        } catch (Throwable ignored) { }
    }

    /** Set by HealthActivity just before it brings this (already running) screen forward; read in onResume, which always runs. */
    static volatile String pendingReport;
    static volatile boolean pendingEcg;

    private void consumePending() {
        final String rp = pendingReport;
        if (rp != null) {
            pendingReport = null;
            ui.postDelayed(() -> openReport(new File(rp)), 400);
        } else if (pendingEcg) {
            pendingEcg = false;
            fromNew = true;
            showStarting("Getting your strap ready\u2026", "");
            ui.postDelayed(() -> takeEcg(), 250);
        } else if (pendingLeadPage) {      // 0.123.0 (LEADUX): the Lead runs card of the ECG tab
            pendingLeadPage = false;
            ui.postDelayed(this::openLeadPageNow, 300);
        }
    }

    // ------------------------------------------------------------------ 0.123.0 (LEADUX): the Lead runs page in one tap from the ECG tab's card; read-only views of the shared start for the page
    /** Set by the Lead runs card of HealthActivity's ECG tab (copy A) just before it brings this screen forward; read in onResume (consumePending). */
    static volatile boolean pendingLeadPage;
    private boolean leadPageWanted;      // openEcgScreen opens the Lead runs page instead of the 5 s countdown
    /** Opens the ECG page (connecting first when needed, no 5 s countdown) and the Lead runs page on it. */
    void openLeadPageNow() {
        try {
            if (state == ST_ECG && ecgPage != null && ecgStartBtn != null) { ecgPage.openLeadPage(); return; }
            leadPageWanted = true; fromNew = true;      // Back from the ECG page returns to the ECG tab, as after a reading started there
            if (isConnected()) openEcgScreen();
            else { showStarting("Getting your strap ready\u2026", ""); ui.postDelayed(() -> takeEcg(), 250); }
        } catch (Throwable e) { leadPageWanted = false; toast(UxKit.research(this) ? "Could not open the lead runs: " + e : "The lead runs page could not open; the rest works."); }
    }
    /** The armed shared start of this copy (0 = none) and its run ("" = a plain TRI-GO or none). */
    long leadTriAt() { return triAtMs; }
    String leadTriRun() { return triLead == null ? "" : triLead; }
    /** The run this copy watches without recording (it was tapped for a run that does not use its strap), its shared start; "" / 0 when none. */
    String leadObsRun() { return obsRun == null ? "" : obsRun; }
    long leadObsAt() { return obsRun == null || obsRun.isEmpty() ? 0L : obsAt; }

    // 0.67.0: this screen sits under the heart app all day (it owns the strap link). While it is not on screen it must not scan the report files or count
    // the database; and on a hand-off launch (MainActivity only passes the screen to HealthActivity) its layers are not laid out or drawn at all.
    static volatile boolean handoffLaunch;               // set by MainActivity.onCreate for a plain launch that goes straight to HealthActivity
    private volatile boolean resumedNow;
    private boolean pausedOnce;
    private View hiddenRoot;

    private boolean onScreen() { return resumedNow && hiddenRoot == null; }

    @Override
    protected void onPause() {
        resumedNow = false;
        pausedOnce = true;
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        resumedNow = true;
        if (hiddenRoot != null && pausedOnce) { hiddenRoot.setVisibility(View.VISIBLE); hiddenRoot = null; tickCount = 0; }      // back on screen: show the layers, refresh the home at the next tick
        else if (hiddenRoot == null) tickCount = 0;
        View root = findViewById(android.R.id.content); if (root != null) root.setAlpha(1f);      // 0.27.2
        consumePending();
    }

    @Override
    protected void onNewIntent(android.content.Intent in) {
        super.onNewIntent(in);
        setIntent(in);
        handleLaunchExtras(in);
    }

    @Override
    protected void onDestroy() {
        counting = false;                                   // 0.22.1: a countdown must never start a reading on a screen that is gone
        maybeStopH10();
        ui.removeCallbacksAndMessages(null);
        try { LeadRun.detach(); } catch (Throwable ignored) { }      // 0.104.0: a lead run's timers must not outlive the screen, and the page is let go
        try { if (triAtMs > 0L) { triLog("TRI_GO_DROPPED at_ms=" + triAtMs + " state=" + state + " why=destroyed"); triEnd("dropped"); } stopObserve(); } catch (Throwable ignored) { }      // 0.107.0: an armed start that can no longer fire
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        switch (state) {
            case ST_REPORT:
                showReports();
                return;
            case ST_START:
                waitingConnect = false;
                leaveToNewApp();
                return;
            case ST_REPORTS:
            case ST_DEV:
                showHome();
                return;
            case ST_ECG: {
                View c = ecgContainer();
                View back = ecgBackBtn != null ? ecgBackBtn : (c == null ? null : findText(c, BACK_TEXT));
                View root = findViewById(android.R.id.content);      // 0.27.2: the old screen still flashed for a frame: hide the window first
                if (back != null) { if (root != null && fromNew) root.setAlpha(0f); back.performClick(); if (fromNew) leaveToNewApp(); else showHome(); }
                else showHome();
                return;
            }
            default:
                super.onBackPressed();
        }
    }

    // ------------------------------------------------------------------ polling

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            try {
                onTick();
            } catch (Throwable ignored) {
                // a bad tick must never stop the next one
            }
            ui.postDelayed(this, 500);
        }
    };

    /** The bottom bar belongs on Home and the reports list only. */
    private void updateNav() {
        if (navBar == null) return;
        int vis = (state == ST_HOME || state == ST_REPORTS) ? View.VISIBLE : View.GONE;
        if (navBar.getVisibility() != vis) { navBar.setVisibility(vis); if (navScrim != null) navScrim.setVisibility(vis); }
    }

    void onTick() {
        if (state == ST_ECG || state == ST_START) PolarH10.keepEcgFor(45000L);      // 0.30.0: lets the H10 write ECG samples only around readings when that option is on
        updateNav();
        updateConnection();
        if (state == ST_ECG) {
            View c = ecgContainer();
            if (c != null && c.getVisibility() != View.VISIBLE) { if (fromNew) leaveToNewApp(); else showHome(); }    // the old ECG screen was closed
            else updateEcgExtras();
        }
        if (onScreen() || state == ST_ECG || state == ST_START) checkNewReport();      // 0.67.0: not while hidden under the heart app
        if (onScreen() && state == ST_HOME && tickCount++ % 10 == 0) refreshHome();
    }

    private void updateConnection() {
        boolean conn = isConnected();
        long now = System.currentTimeMillis();
        if (conn) {
            if (connectedSince == 0) connectedSince = now;
        } else {
            connectedSince = 0;
        }
        if (waitingConnect) {
            if (conn && now - connectedSince > 3000) {
                waitingConnect = false;
                openEcgScreen();
            } else if (now - waitStart > 40000) {
                waitingConnect = false;
                toast("Could not connect. Check the band is on, nearby and not connected to another app.");
                if (fromNew && state == ST_START) leaveToNewApp();
            } else if (state == ST_START && startSub != null) {
                startSub.setText(conn ? "Connected. Opening the ECG\u2026" : "Connecting\u2026 " + ((now - waitStart) / 1000) + " s (up to 40 s)");
            }
        }
        if (homeConn == null) return;
        String s = statusText();
        if (waitingConnect || s.startsWith("\u25cf SCAN") || s.startsWith("\u25cf FOUND")
                || s.startsWith("\u25cf CONNECTING") || s.startsWith("\u25cf BONDING")) {
            setConn("\u25cf  Connecting\u2026", AMBER);
        } else if (conn) {
            setConn("\u25cf  Connected", GREEN);
        } else {
            setConn("\u25cb  Not connected", MUTED);
        }
    }

    private void setConn(String text, int color) {
        homeConn.setText(text);
        homeConn.setTextColor(color);
    }

    private void checkNewReport() {
        File dir = getExternalFilesDir(null);
        if (dir == null) return;
        long newest = 0;
        File nf = null;
        for (File f : listReportFiles(dir)) {
            if (f.lastModified() > newest) {
                newest = f.lastModified();
                nf = f;
            }
        }
        if (!reportBaselineSet) {
            reportBaseline = newest;
            reportBaselineSet = true;
            return;
        }
        if (nf != null && newest > reportBaseline) {
            reportBaseline = newest;
            bannerFile = nf;
            bannerPending = true;
            try { if (ecgPage != null) ecgPage.reportReady(nf); } catch (Throwable ignored) { }      // 0.117.0 (F5): the Done card offers Open report / Share PDF at once
            if (state != ST_REPORT && state != ST_ECG && state != ST_START && banner != null) banner.setVisibility(View.VISIBLE);      // 0.43.2: not over the reading page (it covered START / STOP and Send); Home shows it
        }
    }

    // ------------------------------------------------------------------ finding things in the old UI

    static View findText(View v, String prefix) {
        if (v instanceof TextView) {
            CharSequence cs = ((TextView) v).getText();
            if (cs != null && cs.toString().startsWith(prefix)) return v;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View r = findText(g.getChildAt(i), prefix);
                if (r != null) return r;
            }
        }
        return null;
    }

    /** The old ECG screen: the top-level child of the old UI that holds the marker label. */
    View ecgContainer() {
        if (ecgContainerCache != null) return ecgContainerCache;
        if (legacy == null) return null;
        View marker = findText(legacy, ECG_SCREEN_MARKER);
        if (marker == null) return null;
        View c = marker;
        while (c.getParent() instanceof View && c.getParent() != legacy) c = (View) c.getParent();
        if (c.getParent() == legacy) ecgContainerCache = c;
        return ecgContainerCache;
    }

    private String statusText() {
        if (legacy == null) return "";
        if (statusViewCache == null) {
            View v = findText(legacy, "\u25cb ");
            if (v == null) v = findText(legacy, "\u25cf ");
            statusViewCache = v;
        }
        if (statusViewCache instanceof TextView) {
            CharSequence cs = ((TextView) statusViewCache).getText();
            return cs == null ? "" : cs.toString();
        }
        return "";
    }

    boolean isConnected() {
        return statusText().startsWith("\u25cf CONNECTED");
    }

    private boolean pressOld(String prefix) {
        View b = legacy == null ? null : findText(legacy, prefix);
        if (b == null) return false;
        b.performClick();
        return true;
    }

    // ------------------------------------------------------------------ actions

    private void takeEcg() {
        if (isConnected()) {
            openEcgScreen();
            return;
        }
        waitingConnect = true;
        waitStart = System.currentTimeMillis();
        connectedSince = 0;
        setConn("\u25cf  Connecting\u2026", AMBER);
        if (!pressOld(SCAN_BUTTON_TEXT)) {
            waitingConnect = false;
            toast("Could not find the connect button. Long-press the title for the developer view.");
        }
    }

    private void openEcgScreen() {
        hideLayers();
        if (!pressOld(ECG_BUTTON_PREFIX)) {
            toast("Could not open the ECG screen. Long-press the title for the developer view.");
            showHome();
            return;
        }
        state = ST_ECG;
        ecgClosing = false;
        restyleEcgOnce();
        if (ecgPage != null) ecgPage.onOpen();      // 0.43.1
        fontAll(ecgContainer());
        updateEcgExtras();
        if (leadPageWanted) { leadPageWanted = false; ui.postDelayed(() -> { try { if (ecgPage != null && state == ST_ECG) ecgPage.openLeadPage(); } catch (Throwable ignored) { } }, 400L); }      // 0.123.0 (LEADUX): the Lead runs page, no 5 s countdown
        else if (fromNew) beginCountdown();
    }

    // ------------------------------------------------------------------ 0.22.0: starting, countdown, leaving

    private FrameLayout buildStart() {
        FrameLayout layer = new FrameLayout(this);
        layer.setBackgroundColor(BG);
        layer.setClickable(true);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER);
        col.setPadding(dp(28), dp(28), dp(28), dp(28));
        TextView t = tv("ECG", 34, INK, true);
        t.setGravity(Gravity.CENTER);
        col.addView(t, new LinearLayout.LayoutParams(-1, -2));
        startMsg = tv("Getting your strap ready\u2026", 18, INK, true);
        startMsg.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(-1, -2);
        mp.topMargin = dp(18);
        col.addView(startMsg, mp);
        startSub = tv("", 13, MUTED, false);
        startSub.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, -2);
        sp.topMargin = dp(8);
        col.addView(startSub, sp);
        Button cancel = pillButton("Cancel", CARD, TEXT);
        cancel.setOnClickListener(v -> { waitingConnect = false; leaveToNewApp(); });
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(dp(160), dp(48));
        cp.topMargin = dp(28);
        cp.gravity = Gravity.CENTER_HORIZONTAL;
        col.addView(cancel, cp);
        layer.addView(col, new FrameLayout.LayoutParams(-1, -1));
        return layer;
    }

    private void showStarting(String msg, String sub) {
        state = ST_START;
        hideLayers();
        startLayer.setVisibility(View.VISIBLE);
        startMsg.setText(msg);
        startSub.setText(sub);
        maybeStartH10();
    }

    /** 0.23.0: with the setting on ("Record the H10 with each ECG reading") the chest strap is started with the Start flow, so it is connected before the reading; it is left alone if it was already running. */
    private void maybeStartH10() {
        try {
            if (h10StartedHere || !getSharedPreferences("labrador_ecg_control", MODE_PRIVATE).getBoolean("h10_with_reading", false)) return;
            if (PolarH10.wanted) return;
            // was: if (PolarH10.missingPermissions(this).length > 0) { toast("H10: Bluetooth permission is missing. Open Day logger once and allow it."); return; }      // 0.153.0 BELT (was)
            if (PolarH10.missingPermissions(this).length > 0) { toast("H10: Bluetooth permission is missing. Tap START beside Chest belt (H10) on Today and allow it."); return; }      // 0.153.0 BELT
            PolarH10.start(this);
            h10StartedHere = true;
            h10ReadingNo = PolarH10.starts;      // 0.153.0 BELT
        } catch (Throwable ignored) { }
    }

    static volatile int h10ReadingNo;      // 0.153.0 BELT: the START number of the recording a reading started, 0 = none
    private void maybeStopH10() {
        if (!h10StartedHere) return;
        h10StartedHere = false;
        { int no = h10ReadingNo; h10ReadingNo = 0; if (PolarH10.starts != no) return; }      // 0.153.0 BELT: stopped by hand and started again since: that is no longer the recording this reading started
        try { PolarH10.stop(); } catch (Throwable ignored) { }
    }

    /** Five seconds to get the fingers on, then the same press of the Start button that you would make. Tap the card to cancel; the setting is in Settings. */
    private void beginCountdown() {
        if (triAtMs > 0L) { counting = false; sawRunning = false; ui.removeCallbacks(triRun); ui.post(triRun); return; }      // 0.78.0 TRI-GO: the shared start time replaces the 5 s countdown
        if (!getSharedPreferences("labrador_ecg_control", MODE_PRIVATE).getBoolean("ecg_autostart", true)) return;
        final boolean stand = standArmMs > 0L && System.currentTimeMillis() - standArmMs < 330000L; standArmMs = 0L;      // 0.104.0: the Stand test armed run G for this start (its 240 s + 90 s had not run out when the question came up)
        BpCapture.before(this, () -> {      // 0.104.0: the cuff question first; straight on when the switch is off or a cuff reading was logged in the last 10 minutes
            if (triAtMs > 0L || state != ST_ECG || isFinishing() || isDestroyed()) return;
            if (stand) { armStand(); standArmMs = 0L; }      // 0.104.0: the arming stamp is set again HERE, so the time the cuff dialog and the cuff sheet were open does not use up the arming window
            counting = true;
            countLeft = 5;
            sawRunning = false;
            ui.post(this::tickCountdown);
        });
    }

    /** 0.43.2: the 5 s countdown is a slim pill inside the reading page (EcgPage.setCountdown), no longer a card laid over the bottom of the screen, which covered START and the Send buttons. */
    private void hideCountdown() {
        if (countdownCard != null) countdownCard.setVisibility(View.GONE);
        if (ecgPage != null) ecgPage.setCountdown(null);
    }

    /** 0.43.0: the Lab starts a test with its own get-ready pill, so the 5 s auto-start must not also press START. */
    void cancelAutoCountdown() {
        counting = false;
        if (triAtMs > 0L) { triLog("TRI_GO_CANCELLED at_ms=" + triAtMs + " copy=" + TriGo.suffix(getPackageName()) + " run=" + (triLead.isEmpty() ? "-" : triLead)); triEnd("cancelled"); }      // 0.107.0: the home copy hears it, the run's settings go back
        triAtMs = 0L; triLead = ""; triRecv = false; triObserve = false;         // 0.78.0: a tap on the pill, or a guided run, also cancels a TRI-GO start in this copy
        stopObserve();
        hideCountdown();
    }

    private void tickCountdown() {
        if (!counting || state != ST_ECG || countdownCard == null) { counting = false; if (countdownCard != null) hideCountdown(); return; }
        if (ecgStartBtn != null && ecgStartBtn.getText().toString().startsWith("STOP")) { counting = false; hideCountdown(); return; }
        if (isFinishing() || isDestroyed()) { counting = false; return; }                 // 0.22.1
        if (countLeft <= 0) {
            counting = false;
            hideCountdown();
            if (ecgStartBtn != null && ecgStartBtn.isAttachedToWindow()) ecgStartBtn.performClick();
            return;
        }
        String ct = "Two fingers on the indents, forearm on a table.\nStarting in " + countLeft + "    (tap to cancel)";
        if (ecgPage != null) ecgPage.setCountdown(ct); else { countdownCard.setText(ct); countdownCard.setVisibility(View.VISIBLE); }
        countLeft--;
        ui.postDelayed(this::tickCountdown, 1000);
    }

    /** Back from a reading that was started in the new tabs returns to the ECG tab; the old screens stay underneath for "Older screens". */
    private void leaveToNewApp() {
        maybeStopH10();
        boolean ran = sawRunning;
        sawRunning = false;      // 0.131.0 (ECGBAR): the next reading, started on any path (Lead runs, TRI-GO, autostart off), stamps its own start
        fromNew = false;
        counting = false;
        waitingConnect = false;
        if (countdownCard != null) hideCountdown();
        if (ran) lastReadingEndMs = System.currentTimeMillis();
        showHome();
        HealthActivity.pendingTab = 2;
        startActivity(new android.content.Intent(this, HealthActivity.class).putExtra("tab", 2)
                .addFlags(android.content.Intent.FLAG_ACTIVITY_REORDER_TO_FRONT | android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP));
        overridePendingTransition(0, 0);      // 0.27.0: no slide that shows the screen underneath
    }

    private void connectOnly() {
        if (isConnected()) {
            toast("Already connected");
            return;
        }
        if (!pressOld(SCAN_BUTTON_TEXT)) toast("Could not find the connect button.");
    }

    void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_LONG).show();
    }


    // ------------------------------------------------------------------ restyled ECG screen

    /**
     * Restyles the old ECG screen in place (cards, big round Start/Stop, a tips card, markers and research text folded
     * away). It finds the pieces by their position in the old screen and checks each one's type and text first; if
     * anything does not match it leaves the old look untouched, so the recording itself can never be affected.
     */
    private static String fontCss;

    /** 0.15.2: the report is plain HTML; give the WebView the app's Outfit font (not stored in the saved file, which falls back to the system font). */
    private String withFont(String html) {
        try {
            if (fontCss == null) {
                java.io.File ff = OutfitData.file(this);
                byte[] b = new byte[(int) ff.length()];
                java.io.FileInputStream in = new java.io.FileInputStream(ff);
                try { int off = 0, k; while (off < b.length && (k = in.read(b, off, b.length - off)) > 0) off += k; } finally { in.close(); }
                fontCss = "<style>@font-face{font-family:'Outfit';font-weight:100 900;src:url(data:font/ttf;base64," + android.util.Base64.encodeToString(b, android.util.Base64.NO_WRAP) + ")}</style>";
            }
            int i = html.indexOf("</head>");
            return i < 0 ? html : html.substring(0, i) + fontCss + html.substring(i);
        } catch (Throwable t) { return html; }
    }

    /** 0.15.2: Outfit on every text of the old ECG screen (log lines in a monospace font keep theirs). */
    private void fontAll(View v) {
        if (v == null) return;
        try {
            if (ecgPage != null && ecgPage.skipFont(v)) return;      // 0.43.1: the reading page keeps its own Home-style weights
            if (v instanceof TextView) {
                TextView t = (TextView) v;
                Typeface cur = t.getTypeface();
                float sp = t.getTextSize() / getResources().getDisplayMetrics().scaledDensity;
                if (cur != Typeface.MONOSPACE) t.setTypeface(HealthViews.font(this, sp >= 30f ? 300 : cur != null && cur.isBold() ? 600 : 400));   // big figures light, like Today
                int col = t.getCurrentTextColor();
                if (col == 0xFF39FF6A) t.setTextColor(GREEN);                                                       // the old neon green
                else if (col == 0xFF8FA1BD || col == 0xFFB8C4D9 || col == 0xFF5A6B85) t.setTextColor(MUTED);
                else if (col == 0xFFEAF2FF) t.setTextColor(TEXT);
                else if (col == 0xFFFF5555 || col == 0xFFFF6B6B) t.setTextColor(RED);
                else if (v instanceof Button && col == 0xFFFFFFFF) t.setTextColor(INK);                            // dark text on the bright pill, as everywhere else
            }
            if (v instanceof ViewGroup) { ViewGroup g = (ViewGroup) v; for (int i = 0; i < g.getChildCount(); i++) fontAll(g.getChildAt(i)); }
        } catch (Throwable ignored) { }
    }

    private void restyleEcgOnce() {
        if (ecgStyled) return;
        try {
            View c = ecgContainer();
            if (!(c instanceof ViewGroup)) return;
            View sv = ((ViewGroup) c).getChildAt(0);
            if (!(sv instanceof ViewGroup) || !(((ViewGroup) sv).getChildAt(0) instanceof LinearLayout)) return;
            LinearLayout col = (LinearLayout) ((ViewGroup) sv).getChildAt(0);
            if (col.getChildCount() < 19 || !(col.getChildAt(0) instanceof LinearLayout) || !(col.getChildAt(2) instanceof TextView)
                    || !(col.getChildAt(3) instanceof TextView) || !(col.getChildAt(5) instanceof LinearLayout)
                    || !(col.getChildAt(7) instanceof LinearLayout) || !(col.getChildAt(9) instanceof Button)
                    || !(col.getChildAt(11) instanceof TextView) || !(col.getChildAt(16) instanceof TextView)
                    || !(col.getChildAt(17) instanceof TextView) || !(col.getChildAt(18) instanceof TextView)) return;
            if (!((TextView) col.getChildAt(11)).getText().toString().startsWith(ECG_SCREEN_MARKER)) return;
            String bt = ((Button) col.getChildAt(9)).getText().toString();
            if (!bt.startsWith("START") && !bt.startsWith("STOP")) return;
            styleEcgColumn(c, col);
            ecgStyled = true;
        } catch (Throwable ignored) {
            // keep the old look
        }
    }

    private void styleEcgColumn(View container, LinearLayout col) {
        ecgStyled = true;      // 0.41.0: set first: a failure half way must never make the next opening add the rows again
        container.setBackgroundColor(BG);
        col.setPadding(dp(18), dp(36), dp(18), dp(24));

        // keep references first: inserting views below shifts the positions
        LinearLayout top = (LinearLayout) col.getChildAt(0);
        TextView status = (TextView) col.getChildAt(2);
        TextView verdict = (TextView) col.getChildAt(3);
        LinearLayout waveCard = (LinearLayout) col.getChildAt(5);
        LinearLayout stats = (LinearLayout) col.getChildAt(7);
        ecgStartBtn = (Button) col.getChildAt(9);
        View markLabel = col.getChildAt(11), markRow1 = col.getChildAt(12), markRow2 = col.getChildAt(13), cuff = col.getChildAt(14);
        TextView rhythm = (TextView) col.getChildAt(16);
        ecgStoredView = (TextView) col.getChildAt(17);
        TextView disclaimer = (TextView) col.getChildAt(18);

        // top row: round back arrow, title, mode chip
        if (top.getChildCount() >= 3 && top.getChildAt(0) instanceof Button && top.getChildAt(1) instanceof TextView
                && top.getChildAt(2) instanceof Button) {
            ecgBackBtn = (Button) top.getChildAt(0);
            ecgBackBtn.setText("\u2039");
            ecgBackBtn.setAllCaps(false);
            ecgBackBtn.setTextSize(26);
            ecgBackBtn.setTextColor(TEXT);
            ecgBackBtn.setBackground(round(CARD, 22));
            ecgBackBtn.setMinWidth(0);
            ecgBackBtn.setMinimumWidth(0);
            ecgBackBtn.setMinHeight(0);
            ecgBackBtn.setMinimumHeight(0);
            ecgBackBtn.setPadding(0, 0, 0, 0);
            ecgBackBtn.setLayoutParams(new LinearLayout.LayoutParams(dp(44), dp(44)));
            TextView heading = (TextView) top.getChildAt(1);
            heading.setTextColor(TEXT);
            heading.setPadding(dp(8), 0, 0, 0);
            Button mode = (Button) top.getChildAt(2);
            mode.setAllCaps(false);
            mode.setTextSize(12);
            mode.setTextColor(MUTED);
            mode.setBackground(round(CARD, 16));
            mode.setMinWidth(0);
            mode.setMinimumWidth(0);
            mode.setMinHeight(dp(36));
            mode.setMinimumHeight(dp(36));
            mode.setPadding(dp(12), 0, dp(12), 0);
        }

        status.setTextSize(16);
        status.setTextColor(TEXT);
        status.setBackground(round(CARD, 16));
        status.setPadding(dp(16), dp(14), dp(16), dp(14));
        verdict.setTextSize(13);
        verdict.setTextColor(MUTED);

        waveCard.setBackground(round(CARD, 18));
        waveCard.setPadding(dp(8), dp(8), dp(8), dp(8));

        for (int i = 0; i < stats.getChildCount(); i++) {
            View blk = stats.getChildAt(i);
            blk.setBackground(round(CARD, 18));
            blk.setPadding(dp(8), dp(12), dp(8), dp(12));
            if (blk.getLayoutParams() instanceof LinearLayout.LayoutParams) {
                ((LinearLayout.LayoutParams) blk.getLayoutParams()).setMargins(dp(4), 0, dp(4), 0);
            }
        }

        ecgStartBtn.setAllCaps(false);
        ecgStartBtn.setTextSize(20);
        ecgStartBtn.setMinHeight(dp(68));
        ecgStartBtn.setMinimumHeight(dp(68));
        ecgStartBtn.setBackground(round(PRIMARY, 34));
        lastRunningState = -1;

        // 0.41.0: tips, tags, strap position, signal light, auto-stop and the 3 / 4 / 5 target are now built by EcgPage (dropdown setup, pinned START / STOP, live noise, averaged beat, guided runs, result card)
        ecgTips = null;
        ecgPage = new EcgPage(this);
        try { ecgPage.build((FrameLayout) container, col, top, status, verdict, waveCard, stats, ecgStartBtn); }
        catch (Throwable t) { toast(UxKit.research(this) ? "Reading page: " + t.getClass().getSimpleName() + " (the rest works)" : "Part of this page did not load; the rest works."); }

        // markers folded away (still work when opened)
        markViews = new View[]{markLabel, markRow1, markRow2, cuff};
        for (View v : markViews) v.setVisibility(View.GONE);
        markToggle = pillButton("Markers  \u25be", CARD, MUTED);
        markToggle.setTextSize(13);
        markToggle.setOnClickListener(v -> toggle(markToggle, markViews, "Markers"));
        LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(-1, dp(44));
        mp.topMargin = dp(12);
        col.addView(markToggle, col.indexOfChild(markLabel), mp);

        // 0.22.2: the packets arriving (counters per kind, the newest lines), on the reading screen; opens by itself when a reading starts
        packetsView = tv("", 10, TEXT, false);                      // 0.25.0: compact log, 10 sp monospace, tight lines
        packetsView.setTypeface(android.graphics.Typeface.MONOSPACE);
        packetsView.setLineSpacing(0, 0.92f);
        packetsView.setPadding(dp(10), dp(6), dp(10), dp(6));
        packetsView.setBackground(round(CARD, 16));
        packetsView.setVisibility(View.GONE);
        packetsView.setOnClickListener(v -> startActivity(new android.content.Intent(this, LiveFramesActivity.class)));
        packetsToggle = pillButton("Packets  \u25be", CARD, MUTED);
        packetsToggle.setTextSize(13);
        packetsToggle.setOnClickListener(v -> openPackets(packetsView.getVisibility() != View.VISIBLE));
        LinearLayout.LayoutParams ptp = new LinearLayout.LayoutParams(-1, dp(44));
        ptp.topMargin = dp(12);
        LinearLayout.LayoutParams pvp = new LinearLayout.LayoutParams(-1, -2);
        pvp.topMargin = dp(6);
        int pidx = col.indexOfChild(markToggle);
        col.addView(packetsView, pidx, pvp);
        col.addView(packetsToggle, pidx, ptp);

        // "preparing your report" line, and the research text folded away
        ecgPrep = tv("Preparing your report\u2026 this takes 1 to 3 minutes. A green banner appears when it is ready.", 14, AMBER, false);
        ecgPrep.setGravity(Gravity.CENTER);
        ecgPrep.setPadding(dp(8), dp(12), dp(8), dp(4));
        ecgPrep.setVisibility(View.GONE);
        col.addView(ecgPrep, col.indexOfChild(rhythm), new LinearLayout.LayoutParams(-1, -2));
        detailViews = new View[]{rhythm, ecgStoredView};
        for (View v : detailViews) v.setVisibility(View.GONE);
        detailsToggle = pillButton("Research details  \u25be", CARD, MUTED);
        detailsToggle.setTextSize(13);
        detailsToggle.setOnClickListener(v -> toggle(detailsToggle, detailViews, "Research details"));
        LinearLayout.LayoutParams dp2 = new LinearLayout.LayoutParams(-1, dp(44));
        dp2.topMargin = dp(8);
        col.addView(detailsToggle, col.indexOfChild(rhythm), dp2);

        disclaimer.setTextColor(MUTED);
        disclaimer.setTextSize(11);

        // 0.43.0: the old Markers, Packets and Research rows go under the page's one "Details" fold (the ECG screen shows START, the setup capsule, the Lab and the latest reading at rest)
        try { if (ecgPage != null) ecgPage.finishLayout(packetsToggle, packetsView, markToggle, markLabel, markRow1, markRow2, cuff, ecgPrep, detailsToggle, rhythm, ecgStoredView); } catch (Throwable ignored) { }
    }

    // 0.25.1: a short buzz and a note when the fingers come off the clasp during a reading, or when there is no contact after 14 s
    static final long TAG_FRESH_MS = 45L * 60000L;      // 0.71.3: GUESS, not measured
    private int lastWarnRun; private boolean warnedNoContact; String readingTag = ""; private Button[] tagChips;
    private TextView qualityView; private Button autoChip; private boolean autoStopped;
    static final double AUTO_TARGET_DEFAULT = 4.0; static final long AUTO_MIN_MS = 150000L, AUTO_MAX_MS = 300000L;      // 0.45.0 (j): a free reading runs 150 s at least (a rhythm verdict needs about 65 clean beats, the two-half test 128); was 60 s. Guided runs have no auto-stop      // 0.37.0: the target is a setting (3, 4 or 5 uV; default 4: from 38 reports it halves the sitting time and the ST / QT spread grows from +/-3 to +/-4 uV and +/-3 to +/-5 ms)
    private double autoTarget() { double t = getSharedPreferences("labrador_ecg_control", MODE_PRIVATE).getFloat("auto_target", (float) AUTO_TARGET_DEFAULT); return t < 2.5 ? 3.0 : t > 4.5 ? 5.0 : t > 3.5 ? 4.0 : 3.0; }
    private static String autoLabel(boolean on, double tgt) { return on ? String.format(java.util.Locale.UK, "Auto-stop ON: stops when report quality reaches %.0f uV (1 to 5 min). Tap the next button to change the target", tgt) : "Auto-stop OFF: you stop the reading"; }
    double autoTargetValue() { return autoTarget(); }
    private Button targetChip; String positionTag = ""; private Button[] posChips;
    /** 0.27.0: the signal light. Thresholds from 20 readings: live noise 13 to 52 uV (report noise per beat 19 to 63). */
    private void updateQuality(boolean running, boolean live) {
        if (ecgPage != null) { ecgPage.update(running, live); return; }      // 0.41.0
        if (qualityView == null) return;
        if (!running || !live) { qualityView.setVisibility(View.GONE); return; }
        qualityView.setVisibility(View.VISIBLE);
        String txt; int col;
        double nz = Live500.recentNoise(3), est = Live500.meanBeatNoiseEstimate(); long el = System.currentTimeMillis() - Live500.startMs;
        if (!Live500.everOn || Live500.openRun >= 1) { txt = "\u25cf  Contact: two fingertips resting lightly on the clasp"; col = 0xFFE5534B; }
        else if (Double.isNaN(nz)) { txt = "\u25cf  Settling (the strap needs about 12 s)"; col = 0xFFD4A72C; }
        else if (nz <= 25) { txt = "\u25cf  Signal good: stay as you are"; col = 0xFF3FB950; }
        else if (nz <= 38) { txt = "\u25cf  Signal fair: relax your hand, keep still"; col = 0xFFD4A72C; }
        else { txt = "\u25cf  Signal noisy: rest your forearm on the table, keep still"; col = 0xFFE5534B; }
        if (!Double.isNaN(est)) txt += String.format(java.util.Locale.UK, "\nReport quality so far %.1f uV (aim %.0f or lower)  \u00b7  %d clean s", est, autoTarget(), Live500.cleanSec);
        {   int pr = Live500.lastProgress, cd = Live500.lastCode;      // 0.27.1: the strap's own classifier, as it runs
            // was: if (cd != 0 && pr == 100) txt += "\nStrap's own check (research): " + StrapVerdict.describe(cd, Live500.lastAvgHr, Live500.lastMask);      // 0.144.0 HRTEXT (was)
            if (cd != 0 && pr == 100) txt += "\nStrap's own check (research): " + StrapVerdict.describe(cd, Live500.lastAvgHr, Live500.lastMask, Labels.ecgHr(Live500.medianRrS()));      // 0.144.0 HRTEXT
            else if (pr <= 100) txt += "\nStrap's own check: analysing " + pr + " %" + (Live500.lastMask != 0 ? " (" + StrapVerdict.reasons(Live500.lastMask) + ")" : "");
            int[] lv147 = EcgPage.liveVerdict147(pr, cd, Live500.lastAvgHr, Live500.lastMask, Live500.verdictMs, Live500.verdictCode, Live500.verdictHr, Live500.verdictMask);      // 0.147.0 S10: the verdict as latched at its record (FIX-B NEEDS, as EcgPage)
            if (lv147 != null && !(cd != 0 && pr == 100)) { int k147 = txt.lastIndexOf("\nStrap's own check: analysing "); if (pr <= 100 && k147 >= 0) txt = txt.substring(0, k147); txt += "\nStrap's own check (research): " + StrapVerdict.describe(lv147[0], lv147[1], lv147[2], Labels.ecgHr(Live500.medianRrS())); }      // 0.147.0 S10: kept after a later contact break (progress 255 / code 0) instead of 'analysing'
        }
        qualityView.setText(txt); qualityView.setTextColor(col);
        boolean auto = getSharedPreferences("labrador_ecg_control", MODE_PRIVATE).getBoolean("auto_stop", true);
        if (auto && !autoStopped && el > AUTO_MIN_MS && ((!Double.isNaN(est) && est <= autoTarget()) || el > AUTO_MAX_MS)) {
            autoStopped = true;
            try { Toast.makeText(this, el > AUTO_MAX_MS && (Double.isNaN(est) || est > autoTarget()) ? "Stopped at 5 minutes (report quality " + (Double.isNaN(est) ? "-" : String.format(java.util.Locale.UK, "%.1f", est)) + " uV)" : "Report quality reached: reading stopped", Toast.LENGTH_LONG).show(); ecgStartBtn.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS); } catch (Throwable ignored) { }
            if (ecgStartBtn != null && ecgStartBtn.getText().toString().startsWith("STOP")) ecgStartBtn.performClick();
        }
    }
    private void contactAlert(String m) { try { Toast.makeText(this, m, Toast.LENGTH_SHORT).show(); if (ecgStartBtn != null) ecgStartBtn.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS); } catch (Throwable ignored) { } }
    private final Runnable contactTick = new Runnable() {
        @Override public void run() {
            boolean running = ecgStartBtn != null && ecgStartBtn.getText().toString().startsWith("STOP");
            if (!running || isFinishing()) { warnedNoContact = false; lastWarnRun = 0; updateQuality(false, false); return; }
            boolean live = Live500.isLive(System.currentTimeMillis());          // 0.25.3: no alerts when live raw frames are not coming (live raw switched off)
            updateQuality(true, live);      // 0.27.0
            int run = live ? Live500.openRun : 0;
            // was: if (live && run >= 3 && lastWarnRun < 3 && !(ecgPage != null && ecgPage.liftStopArmed())) contactAlert("Fingers are off the clasp: put them back");      // 0.45.0 (b): when the reading is about to stop on the lift, the page says so      // 0.155.0 PADWORDS (was)
            if (!LeadPads.is(LeadRun.runNow()) && live && run >= 3 && lastWarnRun < 3 && !(ecgPage != null && ecgPage.liftStopArmed())) contactAlert("Fingers are off the clasp: put them back");      // 0.45.0 (b): when the reading is about to stop on the lift, the page says so      // 0.155.0 PADWORDS
            lastWarnRun = run;
            // was: if (live && !Live500.everOn && System.currentTimeMillis() - Live500.startMs > 14000L && !warnedNoContact) { warnedNoContact = true; contactAlert("No finger contact yet: put two fingers on the clasp"); }      // 0.155.0 PADWORDS (was)
            if (!LeadPads.is(LeadRun.runNow()) && live && !Live500.everOn && System.currentTimeMillis() - Live500.startMs > 14000L && !warnedNoContact) { warnedNoContact = true; contactAlert("No finger contact yet: put two fingers on the clasp"); }      // 0.155.0 PADWORDS
            ui.postDelayed(this, 1000L);
        }
    };

    private final Runnable packetsTick = new Runnable() {
        @Override public void run() {
            if (packetsView == null || state != ST_ECG || packetsView.getVisibility() != View.VISIBLE) return;
            refreshPackets();
            ui.postDelayed(this, 300L);
        }
    };

    /** 0.22.2: the live packet kinds (43 raw and filtered ECG, 40 heart rate, 48 events) with a green dot while they arrive, and the newest lines. Tap for the full Live frames screen. */
    private void openPackets(boolean open) {
        if (packetsView == null) return;
        packetsView.setVisibility(open ? View.VISIBLE : View.GONE);
        packetsToggle.setText("Packets" + (open ? "  \u25b4" : "  \u25be"));
        ui.removeCallbacks(packetsTick);
        if (open) { refreshPackets(); ui.postDelayed(packetsTick, 300L); }
    }

    private void refreshPackets() {
        long now = System.currentTimeMillis();
        android.text.SpannableStringBuilder t = new android.text.SpannableStringBuilder();
        if (PolarH10.wanted) { int hh = PolarH10.hrNow(); t.append("H10 chest strap: " + (hh > 0 ? hh + " bpm" : "connecting...") + (PolarH10.recordToFile ? "  (recording)" : "") + "\n"); }
        for (FrameMonitor.RowInfo i : FrameMonitor.rows(now)) {
            if (i.type != 43 && i.type != 40 && i.type != 48) continue;
            int start = t.length();
            t.append(String.format(java.util.Locale.UK, "%s %s  %.1f/s  %d\n", i.active ? "\u25CF" : "\u25CB", i.name, i.perSecond, i.total));
            t.setSpan(new android.text.style.ForegroundColorSpan(i.active ? 0xFF2EE6A8 : MUTED), start, start + 1, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            if (i.last != null && !i.last.isEmpty()) {
                int s2 = t.length();
                t.append("  " + i.last + "\n");
                t.setSpan(new android.text.style.ForegroundColorSpan(MUTED), s2, t.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
        }
        if (t.length() == 0) t.append("No packet yet. Frames arrive about once a second while the link is up.");
        else {
            t.append("Newest first:\n");
            for (String s : FrameMonitor.lines(false, 3)) t.append(s).append('\n');
        }
        t.append("Tap for the full list");
        packetsView.setText(t);
    }

    private void toggle(Button b, View[] views, String label) {
        boolean open = views[0].getVisibility() != View.VISIBLE;
        for (View v : views) v.setVisibility(open ? View.VISIBLE : View.GONE);
        b.setText(label + (open ? "  \u25b4" : "  \u25be"));
    }

    /** Keeps the restyled screen in step with the old one: tips only when idle, button colour, the report line. */
    private long staleSinceMs;
    /** 0.108.1: the strap is no longer recording while the button still says STOP: put the button back to START ECG (as the engine's own stop does) so the page ends this reading; never sends anything. */
    void staleStop(String why) { staleStop(why, true); }
    void staleStop(String why, boolean refresh) {
        try {
            staleSinceMs = 0L;
            if (ecgStartBtn == null || !ecgStartBtn.getText().toString().startsWith("STOP")) return;
            if (MainActivity.stopLeftOn(why)) { triLog("ECG_UI_STALE_STOP why=" + why + " (reading flag cleared without a strap stop: full stop sent)"); if (refresh) updateEcgExtras(); return; }
            triLog("ECG_UI_STALE_STOP why=" + why + " (the strap had stopped; the page ends the reading, nothing sent)");
            try { String qe = QuietPhone.end(this); if (!qe.isEmpty()) triLog("QUIET_PHONE end " + qe + " (stale stop)"); } catch (Throwable ignored) { }
            ecgStartBtn.setText("START ECG"); ecgStartBtn.setTextColor(0xFF0A0E14);      // as the engine's own stop
            if (refresh) updateEcgExtras();
        } catch (Throwable ignored) { }
    }
    private void updateEcgExtras() {
        if (state == ST_ECG) fontAll(ecgContainer());          // 0.15.2: late-added texts get the app font too
        if (!ecgStyled || ecgStartBtn == null) return;
        boolean running = ecgStartBtn.getText().toString().startsWith("STOP");
        try {                                                                                  // 0.108.1: the button says STOP but the strap stopped recording (any path): after 3 s the page ends the reading
            if (running && MainActivity.instance != null && !MainActivity.readingRunning()) { if (staleSinceMs == 0L) staleSinceMs = System.currentTimeMillis(); else if (System.currentTimeMillis() - staleSinceMs >= 3000L) { staleStop("watch", false); running = false; } }
            else staleSinceMs = 0L;
        } catch (Throwable ignored) { }
        if (running) { if (!sawRunning || lastRunningState == 0) lastReadingStartMs = System.currentTimeMillis(); sawRunning = true; }      // 0.131.0 (ECGBAR): the start time, in memory only; a stop-to-run flip on the same page (second START) stamps again
        if (!running && ecgPage != null) ecgPage.tickRest();      // 0.43.0: the Next test chip follows the clock
        int rs = running ? 1 : 0;
        if (rs != lastRunningState) {                       // the old code resets the colour whenever it flips the button
            int prevRs = lastRunningState;
            lastRunningState = rs;
            if (!running && prevRs == 1) { FrameMonitor.captureWindow(System.currentTimeMillis() + 150000L); ui.postDelayed(new Runnable() { @Override public void run() { maybeStopH10(); } }, 6000L); }       // 0.23.0: the H10 stops a few seconds after the reading
            ecgStartBtn.setBackground(round(running ? RED : PRIMARY, 34));
            boolean tagFresh = false;      // 0.71.3: a posture tag counts for TAG_FRESH_MS after it was set (324.3: it used to stay on every later reading)
            if (running) {
                android.content.SharedPreferences cp = getSharedPreferences("labrador_ecg_control", MODE_PRIVATE);
                long setMs = cp.getLong("reading_tag_ms", 0L), age = System.currentTimeMillis() - setMs;
                tagFresh = setMs > 0L && age >= 0L && age <= TAG_FRESH_MS;
                if (!readingTag.isEmpty() && !tagFresh) {
                    String old = readingTag; readingTag = ""; cp.edit().putString("reading_tag", "").apply();
                    if (ecgPage != null) ecgPage.refreshSummary();
                    toast("Posture tag \"" + old + "\" was set more than " + (TAG_FRESH_MS / 60000L) + " min ago, so it is cleared. Set it in Reading setup if it still applies.");
                }
            }
            if (running && readingTag.isEmpty()) {      // 0.39.0: never save a reading untagged when a tag was used before (0.71.3: only a tag set within TAG_FRESH_MS)
                String last = tagFresh ? getSharedPreferences("labrador_ecg_control", MODE_PRIVATE).getString("reading_tag_last", "") : "";
                if (!last.isEmpty()) { readingTag = last; if (ecgPage != null) ecgPage.refreshSummary(); toast("Tagged " + last + " (your last tag). Change it in Reading setup."); }
                else toast("Tip: set where you sit in Reading setup (Table, Couch, ...). Position changes the height of your R wave, so tagged readings compare fairly.");      // 0.27.2
            }
            if (running) { ReadingTag.note(getExternalFilesDir(null), readingTag + (positionTag.isEmpty() ? "" : (readingTag.isEmpty() ? "" : " ") + "@ " + positionTag)); FrameMonitor.captureReset(); FrameMonitor.captureWindow(System.currentTimeMillis() + 20 * 60 * 1000L); Live500.resetContact(); lastWarnRun = 0; warnedNoContact = false; autoStopped = false; ui.removeCallbacks(contactTick); ui.postDelayed(contactTick, 1000L); }
            if (ecgPage != null) ecgPage.onRunning(running);      // 0.41.0
            if (ecgTips != null) ecgTips.setVisibility(running ? View.GONE : View.VISIBLE);
            if (running && packetsView != null && packetsView.getVisibility() != View.VISIBLE
                    && getSharedPreferences("labrador_ecg_control", MODE_PRIVATE).getBoolean("ecg_packets_open", false)) openPackets(true);
        }
        if (ecgPrep != null && ecgStoredView != null) {
            boolean fetching = ecgStoredView.getText().toString().contains("Fetching the stored");
            ecgPrep.setVisibility(fetching ? View.VISIBLE : View.GONE);
        }
    }

    // ------------------------------------------------------------------ screen switching

    private void hideLayers() {
        if (startLayer != null) startLayer.setVisibility(View.GONE);
        homeLayer.setVisibility(View.GONE);
        reportsLayer.setVisibility(View.GONE);
        reportLayer.setVisibility(View.GONE);
        devPill.setVisibility(View.GONE);
        banner.setVisibility(View.GONE);
    }

    void showHome() {
        state = ST_HOME;
        hideLayers();
        homeLayer.setVisibility(View.VISIBLE);
        if (hiddenRoot == null) refreshHome();      // 0.67.0: a hand-off launch refreshes it when it is first shown
        updateConnection();
        if (bannerFile != null && bannerFile.exists() && bannerPending) banner.setVisibility(View.VISIBLE);
    }

    private boolean bannerPending = true;

    void showReports() {
        state = ST_REPORTS;
        hideLayers();
        bannerPending = false;
        fillReports();
        reportsLayer.setVisibility(View.VISIBLE);
    }

    /** 0.19.2: reports open in ReportActivity, which runs in its own process. This screen must never create a WebView: a WebView in the logger's process gets it killed
     *  whenever Google updates Android System WebView (27 Oct 00:06:47). */
    void openReport(File f) {
        if (f == null || !f.exists()) {
            toast("Could not read that report.");
            return;
        }
        bannerPending = false;
        startActivity(new Intent(this, ReportActivity.class).putExtra("path", f.getAbsolutePath()));
    }

    private void showDev() {
        state = ST_DEV;
        hideLayers();
        devPill.setVisibility(View.VISIBLE);
    }

    // ------------------------------------------------------------------ Home

    private FrameLayout buildHome() {
        FrameLayout layer = new FrameLayout(this);
        layer.setBackgroundColor(BG);
        layer.setClickable(true);

        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(24), dp(44), dp(24), dp(120));

        TextView title = tv("ECG", 34, TEXT, true);
        title.setOnLongClickListener(v -> {
            showDev();
            return true;
        });
        col.addView(title, new LinearLayout.LayoutParams(-2, -2));
        col.addView(tv("A single-lead reading from your WHOOP MG", 14, MUTED, false), new LinearLayout.LayoutParams(-2, -2));

        homeConn = tv("\u25cb  Not connected", 14, MUTED, true);
        homeConn.setPadding(dp(14), dp(8), dp(14), dp(8));
        homeConn.setBackground(round(CARD, 20));
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-2, -2);
        cp.topMargin = dp(16);
        col.addView(homeConn, cp);

        homeLatestCard = new LinearLayout(this);
        homeLatestCard.setOrientation(LinearLayout.VERTICAL);
        homeLatestCard.setPadding(dp(18), dp(16), dp(18), dp(16));
        homeLatestCard.setBackground(round(CARD, 18));
        homeLatestTitle = tv("LATEST READING", 11, MUTED, true);
        homeLatestBody = tv("", 17, TEXT, true);
        homeLatestCard.addView(homeLatestTitle, new LinearLayout.LayoutParams(-2, -2));
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-2, -2);
        bp.topMargin = dp(6);
        homeLatestCard.addView(homeLatestBody, bp);
        homeSendBtn = pillButton("Send", PRIMARY, INK);      // 0.43.0: ONE Send per reading
        homeSendBtn.setTextSize(16);
        homeSendBtn.setVisibility(View.GONE);
        LinearLayout.LayoutParams hsp = new LinearLayout.LayoutParams(-1, dp(48));
        hsp.topMargin = dp(12);
        homeLatestCard.addView(homeSendBtn, hsp);
        homeLatestCard.setOnClickListener(v -> {
            if (latestFile != null) openReport(latestFile);
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(28);
        col.addView(homeLatestCard, lp);

        homeSendAll = pillButton("", CARD, TEXT);      // 0.43.0: ONE zip with a folder per reading not sent yet (at most 8)
        homeSendAll.setVisibility(View.GONE);
        homeSendAll.setOnClickListener(v -> SendFlow.sendAllNew(this, homeSendAll));
        LinearLayout.LayoutParams sap = new LinearLayout.LayoutParams(-1, dp(52));
        sap.topMargin = dp(10);
        col.addView(homeSendAll, sap);

        LinearLayout streakCard = new LinearLayout(this);          // 0.42.0: this week and the streak
        streakCard.setOrientation(LinearLayout.VERTICAL);
        streakCard.setPadding(dp(18), dp(14), dp(18), dp(14));
        streakCard.setBackground(round(CARD, 18));
        homeStreakTitle = tv("THIS WEEK", 11, MUTED, true);
        homeStreakBody = tv("", 14, TEXT, true);
        streakCard.addView(homeStreakTitle, new LinearLayout.LayoutParams(-2, -2));
        LinearLayout.LayoutParams sbp = new LinearLayout.LayoutParams(-2, -2);
        sbp.topMargin = dp(6);
        streakCard.addView(homeStreakBody, sbp);
        final TextView streakHow = tv("How is this calculated?  \u25be", 12, MUTED, true);
        final TextView streakWhy = tv(Explain.asText(Explain.streakCard()), 12, MUTED, false);
        streakWhy.setVisibility(View.GONE);
        streakHow.setPadding(0, dp(8), 0, 0);
        streakHow.setOnClickListener(v -> { boolean open = streakWhy.getVisibility() != View.VISIBLE; streakWhy.setVisibility(open ? View.VISIBLE : View.GONE); streakHow.setText("How is this calculated?  " + (open ? "\u25b4" : "\u25be")); });
        streakCard.addView(streakHow, new LinearLayout.LayoutParams(-2, -2));
        streakCard.addView(streakWhy, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout.LayoutParams scp = new LinearLayout.LayoutParams(-1, -2);
        scp.topMargin = dp(12);
        col.addView(streakCard, scp);

        homeGlanceCard = new LinearLayout(this);
        homeGlanceCard.setOrientation(LinearLayout.VERTICAL);
        homeGlanceCard.setPadding(dp(18), dp(16), dp(18), dp(16));
        homeGlanceCard.setBackground(round(CARD, 18));
        homeGlanceCard.addView(tv("TODAY ON YOUR FEET  \u00b7  TAP FOR THE DAY", 11, MUTED, true), new LinearLayout.LayoutParams(-2, -2));
        homeGlanceBody = tv("\u2014", 17, TEXT, true);
        LinearLayout.LayoutParams gbp = new LinearLayout.LayoutParams(-2, -2);
        gbp.topMargin = dp(6);
        homeGlanceCard.addView(homeGlanceBody, gbp);
        homeGlanceCard.setOnClickListener(v -> startActivity(new android.content.Intent(this, ActivityActivity.class)));
        LinearLayout.LayoutParams gcp = new LinearLayout.LayoutParams(-1, -2);
        gcp.topMargin = dp(12);
        col.addView(homeGlanceCard, gcp);

        homeWarn = tv("", 13, AMBER, true);
        homeWarn.setPadding(dp(14), dp(10), dp(14), dp(10));
        homeWarn.setBackground(round(CARD, 14));
        homeWarn.setVisibility(View.GONE);
        homeWarn.setOnClickListener(v -> connectOnly());
        LinearLayout.LayoutParams hwp = new LinearLayout.LayoutParams(-1, -2);
        hwp.topMargin = dp(8);
        col.addView(homeWarn, hwp);

        Button today = pillButton("Today  \u00b7  sleep, recovery, effort, SpO2", CARD, TEXT);
        today.setOnClickListener(v -> startActivity(new android.content.Intent(this, TodayActivity.class)));
        LinearLayout.LayoutParams tdp = new LinearLayout.LayoutParams(-1, dp(56));
        tdp.topMargin = dp(24);
        col.addView(today, tdp);

        Button activity = pillButton("Activity  \u00b7  work, effort, day by day", CARD, TEXT);
        activity.setOnClickListener(v -> startActivity(new android.content.Intent(this, ActivityActivity.class)));
        LinearLayout.LayoutParams acp = new LinearLayout.LayoutParams(-1, dp(56));
        acp.topMargin = dp(12);
        col.addView(activity, acp);

        Button take = pillButton("Take an ECG", PRIMARY, INK);
        take.setTextSize(20);
        take.setOnClickListener(v -> takeEcg());
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-1, dp(68));
        tp.topMargin = dp(12);
        col.addView(take, tp);

        Button reports = pillButton("All readings", CARD, TEXT);      // 0.123.0 (READUX): was "All reports" (showReports)
        reports.setOnClickListener(v -> startActivity(new Intent(this, ReadingsActivity.class)));
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, dp(56));
        rp.topMargin = dp(12);
        col.addView(reports, rp);

        Button dayLog = pillButton("Day logger", CARD, TEXT);
        dayLog.setOnClickListener(v -> openDayLog());
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(-1, dp(56));
        dlp.topMargin = dp(12);
        col.addView(dayLog, dlp);
        Button pullNow = pillButton("Pull now", CARD, TEXT);      // 0.41.0: the same handler as the Strap data screen
        pullNow.setOnClickListener(v -> PullNow.request(this));
        LinearLayout.LayoutParams pnp = new LinearLayout.LayoutParams(-1, dp(56));
        pnp.topMargin = dp(12);
        col.addView(pullNow, pnp);
        Button remind = pillButton("Reminders", CARD, TEXT);      // 0.42.0: reading reminders with their own times for work days and days off
        remind.setOnClickListener(v -> EcgReminder.showDialog(this));
        LinearLayout.LayoutParams rmp = new LinearLayout.LayoutParams(-1, dp(56));
        rmp.topMargin = dp(12);
        col.addView(remind, rmp);

        Button exportBtn = pillButton("Export ECG data for analysis", CARD, TEXT);
        exportBtn.setOnClickListener(v -> askExport());
        LinearLayout.LayoutParams exp = new LinearLayout.LayoutParams(-1, dp(56));
        exp.topMargin = dp(12);
        col.addView(exportBtn, exp);
        dayLogStatus = tv("", 12, MUTED, false);
        dayLogStatus.setGravity(Gravity.CENTER);
        dayLogStatus.setOnClickListener(v -> openDayLog());
        LinearLayout.LayoutParams dsp = new LinearLayout.LayoutParams(-1, -2);
        dsp.topMargin = dp(6);
        col.addView(dayLogStatus, dsp);

        Button connect = pillButton("Connect to band", BG, MUTED);
        connect.setOnClickListener(v -> connectOnly());
        LinearLayout.LayoutParams kp = new LinearLayout.LayoutParams(-1, dp(48));
        kp.topMargin = dp(4);
        col.addView(connect, kp);

        TextView foot = tv("Research instrumentation. Not a medical device and not a diagnosis. "
                + "It cannot detect or rule out any heart condition.", 12, MUTED, false);
        foot.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(-1, -2);
        fp.topMargin = dp(20);
        col.addView(foot, fp);

        sv.addView(col, new FrameLayout.LayoutParams(-1, -2));
        layer.addView(sv, new FrameLayout.LayoutParams(-1, -1));
        return layer;
    }

    private void openDayLog() {
        startActivity(new android.content.Intent(this, DayLogActivity.class));
    }

    /** 0.135.0 (STABILITY): single flight for refreshDayLogLine (every 5 s on home): set before the thread starts, cleared in its finally (as refreshGlance's glanceLoading). */
    private volatile boolean dayLogLineBusy;

    private void refreshDayLogLine() {
        if (dayLogStatus == null) return;
        if (dayLogLineBusy) return;      // 0.135.0 (STABILITY): the last read is still running (waiting on the database): no second thread; the line keeps its last text
        dayLogLineBusy = true;
        final android.content.Context app = getApplicationContext();
        new Thread(() -> {      // 0.67.0: database reads off the main thread
            String t;
            try { t = (DayLog.enabled(app) ? "Logger ON  \u00b7  " : "Logger OFF  \u00b7  ") + DayLog.statusLine(app); } catch (Throwable e) { t = ""; } finally { dayLogLineBusy = false; }
            final String tt = t;
            ui.post(() -> { if (dayLogStatus != null) dayLogStatus.setText(tt); });
        }, "home-daylog").start();
    }

    private volatile boolean exporting;

    /** One tap: everything, the last 30 days or the last 7 days. Writes zips of about 240 MB to Download/MGexport and says when it is done. */
    private void askExport() {
        if (exporting) {
            android.widget.Toast.makeText(this, "An export is already running.", android.widget.Toast.LENGTH_SHORT).show();
            return;
        }
        final String[] items = {"Everything", "Last 30 days", "Last 7 days"};
        final int[] days = {0, 30, 7};
        new android.app.AlertDialog.Builder(this).setTitle("Export ECG data for analysis")
                .setItems(items, (d, w) -> runExport(days[w]))
                .setNegativeButton("Cancel", null).show();
    }

    private void runExport(final int days) {
        exporting = true;
        final android.content.Context app = getApplicationContext();
        android.widget.Toast.makeText(this, "Exporting in the background. You can keep using the app.", android.widget.Toast.LENGTH_LONG).show();
        new Thread(() -> {
            final EcgExport.Result r = EcgExport.run(app, days, null);
            ui.post(() -> {
                exporting = false;
                if (isFinishing()) return;
                new android.app.AlertDialog.Builder(this).setTitle(r.ok ? "Export finished" : "Export problem")
                        .setMessage(r.message + (r.ok ? "\n\nOpen your Files app, then Downloads, then " + EcgExport.FOLDER + ". These zips hold your heart recordings: share them only with people you trust." : ""))
                        .setPositiveButton("OK", null).show();
            });
        }, "ecg-export").start();
    }

    /** Today's active time from the day log, and a warning when the logger is on but no strap data has arrived for a while. Off the main thread. */
    private void refreshGlance() {
        if (glanceLoading || homeGlanceBody == null) return;
        glanceLoading = true;
        final android.content.Context app = getApplicationContext();
        new Thread(() -> {
            String body = null, warn = null;
            try {
                ActivityStore.DayData d = ActivityStore.glanceDay(app);
                if (d != null && d.hasData && d.r != null) {
                    body = "Active " + glanceHm(d.r.activeMin) + "  \u00b7  longest " + (d.r.longestBoutMin == 0 ? "\u2014" : glanceHm(d.r.longestBoutMin))
                            + "  \u00b7  load " + Math.round(d.r.load);
                } else body = "No logged data yet today";
                if (DayLog.enabled(app)) {
                    long m = ActivityStore.staleMinutes(app);
                    if (m >= KeepAlive.STALE_MIN) warn = "No strap data for " + (m >= 120 ? (m / 60) + " h" : m + " min") + ". The logger may have stopped. Tap to reconnect.";
                }
            } catch (Throwable ignored) {
                // the glance is optional
            }
            final String b = body, w = warn;
            ui.post(() -> {
                glanceLoading = false;
                if (homeGlanceBody != null && b != null) homeGlanceBody.setText(b);
                if (homeWarn != null) {
                    homeWarn.setText(w == null ? "" : w);
                    homeWarn.setVisibility(w == null ? View.GONE : View.VISIBLE);
                }
            });
        }, "home-glance").start();
    }

    private static String glanceHm(int min) {
        return min < 60 ? min + " m" : (min / 60) + ":" + String.format(Locale.UK, "%02d", min % 60);
    }

    private void publishShortcuts() {
        if (android.os.Build.VERSION.SDK_INT < 25) return;
        android.content.pm.ShortcutManager sm = (android.content.pm.ShortcutManager) getSystemService(android.content.pm.ShortcutManager.class);
        if (sm == null) return;
        Intent take = new Intent(this, MainActivity.class).setAction(Intent.ACTION_VIEW).putExtra("stay", true).putExtra("start_ecg", true);
        Intent pull = new Intent(this, MainActivity.class).setAction(Intent.ACTION_VIEW).putExtra("pull_now", true);
        List<android.content.pm.ShortcutInfo> l = new ArrayList<>();
        l.add(new android.content.pm.ShortcutInfo.Builder(this, "take_ecg").setShortLabel("Take an ECG").setLongLabel("Take an ECG reading").setIcon(android.graphics.drawable.Icon.createWithResource(this, android.R.drawable.ic_menu_edit)).setIntent(take).build());
        l.add(new android.content.pm.ShortcutInfo.Builder(this, "pull_now").setShortLabel("Pull now").setLongLabel("Pull the strap's stored data now").setIcon(android.graphics.drawable.Icon.createWithResource(this, android.R.drawable.ic_popup_sync)).setIntent(pull).build());
        sm.setDynamicShortcuts(l);
    }

    private volatile boolean homeLoading;

    /** 0.67.0: the report files are scanned on a thread; the screen is filled in when the scan is done (before: on the main thread, every 5 s, all day). */
    private void refreshHome() {
        refreshDayLogLine();
        refreshGlance();
        if (homeLoading) return;
        homeLoading = true;
        final File dir = getExternalFilesDir(null);
        new Thread(() -> {
            List<Rep> reps = null; EcgStreak.Out streak = null; int newCount = 0;
            try { reps = loadReports(); } catch (Throwable ignored) { }
            try { streak = EcgStreak.compute(EcgWidget.startsOf(dir), System.currentTimeMillis(), java.util.TimeZone.getDefault()); } catch (Throwable ignored) { }
            try { newCount = SendFlow.newCount(dir); } catch (Throwable ignored) { }
            final List<Rep> fr = reps; final EcgStreak.Out fs = streak; final int fn = newCount;
            ui.post(() -> { homeLoading = false; if (!isFinishing()) applyHome(fr, fs, fn); });
        }, "home-reports").start();
    }

    private void applyHome(List<Rep> reps, EcgStreak.Out s, int newCount) {
        try {
            if (s != null && homeStreakBody != null) {
                homeStreakBody.setText(EcgStreak.strip(s) + "\n" + EcgStreak.summary(s));
                homeStreakBody.setContentDescription(EcgStreak.summary(s) + (s.today ? ". You have a reading today." : ". No reading yet today."));
            }
        } catch (Throwable ignored) { }
        if (reps == null) return;
        if (reps.isEmpty()) {
            latestFile = null;
            homeLatestTitle.setText("NO READINGS YET");
            homeLatestBody.setText("Take your first ECG. Your report will appear here.");
            homeLatestBody.setTextSize(15);
            if (homeSendBtn != null) homeSendBtn.setVisibility(View.GONE);
            if (homeSendAll != null) homeSendAll.setVisibility(View.GONE);
            return;
        }
        Rep r = reps.get(0);
        latestFile = r.file;
        homeLatestTitle.setText("LATEST READING  \u00b7  TAP TO OPEN");
        homeLatestBody.setTextSize(17);
        // was: homeLatestBody.setText(r.dateText + "\n" + r.summary());      // 0.151.0 SAFELINE (was)
        homeLatestBody.setText(r.dateText + "\n" + r.summary() + (SafeWords151.open(r.rhythm) ? "\n" + SafeWords151.NOT_CLEAR : ""));      // 0.151.0 SAFELINE
        try {
            if (homeSendBtn != null) { homeSendBtn.setVisibility(View.VISIBLE); SendFlow.attach(this, homeSendBtn, ProReportMaker.unixOf(r.file), r.file); }
            if (homeSendAll != null) {
                homeSendAll.setVisibility(newCount > 0 ? View.VISIBLE : View.GONE);
                if (!homeSendAll.getText().toString().startsWith("Waiting")) homeSendAll.setText("Send all new  (" + newCount + ")");
            }
        } catch (Throwable ignored) { }
    }

    // ------------------------------------------------------------------ Reports list

    private FrameLayout buildReports() {
        FrameLayout layer = new FrameLayout(this);
        layer.setBackgroundColor(BG);
        layer.setClickable(true);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(topBar("Reports", null, v -> showHome(), null), new LinearLayout.LayoutParams(-1, -2));
        ScrollView sv = new ScrollView(this);
        reportsList = new LinearLayout(this);
        reportsList.setOrientation(LinearLayout.VERTICAL);
        reportsList.setPadding(dp(16), dp(4), dp(16), dp(120));
        sv.addView(reportsList, new FrameLayout.LayoutParams(-1, -2));
        col.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
        layer.addView(col, new FrameLayout.LayoutParams(-1, -1));
        return layer;
    }

    private void fillReports() {
        reportsList.removeAllViews();
        List<Rep> reps = loadReports();
        if (reps.isEmpty()) {
            TextView m = tv("No reports yet. Take an ECG and the report appears here a minute or two after you stop.", 15, MUTED, false);
            m.setPadding(dp(8), dp(16), dp(8), dp(8));
            reportsList.addView(m, new LinearLayout.LayoutParams(-1, -2));
            return;
        }
        for (final Rep r : reps) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(14), dp(14), dp(14), dp(14));
            row.setBackground(round(CARD, 18));
            TextView g = tv(r.grade, 20, INK, true);
            g.setGravity(Gravity.CENTER);
            g.setBackground(round(r.gradeColor(), 24));
            row.addView(g, new LinearLayout.LayoutParams(dp(48), dp(48)));
            LinearLayout mid = new LinearLayout(this);
            mid.setOrientation(LinearLayout.VERTICAL);
            mid.setPadding(dp(14), 0, dp(8), 0);
            mid.addView(tv(r.dateText, 16, TEXT, true), new LinearLayout.LayoutParams(-2, -2));
            // was: mid.addView(tv(r.summary(), 13, MUTED, false), new LinearLayout.LayoutParams(-2, -2));      // 0.151.0 SAFELINE (was)
            mid.addView(tv(r.summary() + (SafeWords151.open(r.rhythm) ? "\n" + SafeWords151.NOT_CLEAR : ""), 13, MUTED, false), new LinearLayout.LayoutParams(-2, -2));      // 0.151.0 SAFELINE
            try { LeadSheet.tagRow(this, mid, ProReportMaker.unixOf(r.file)); } catch (Throwable ignored) { }      // 0.104.0: a lead run's row opens its result card
            row.addView(mid, new LinearLayout.LayoutParams(0, -2, 1f));
            Button sb = pillButton("Send", 0x22FFFFFF, TEXT);      // 0.43.0: ONE Send per reading
            sb.setTextSize(13);
            sb.setMinWidth(0);
            sb.setMinimumWidth(0);
            sb.setMinHeight(dp(38));
            sb.setMinimumHeight(dp(38));
            sb.setPadding(dp(14), 0, dp(14), 0);
            row.addView(sb, new LinearLayout.LayoutParams(-2, dp(38)));
            try { SendFlow.attach(this, sb, ProReportMaker.unixOf(r.file), r.file); } catch (Throwable ignored) { }
            row.addView(tv("\u203a", 26, MUTED, false), new LinearLayout.LayoutParams(-2, -2));
            row.setOnClickListener(v -> openReport(r.file));
            row.setOnLongClickListener(v -> {
                new AlertDialog.Builder(this)
                        .setTitle("Take this report off the list?")
                        .setMessage(r.dateText + "\n\nIt is kept in the app's removed folder and in the backups; nothing is deleted.")
                        .setPositiveButton("Take off", (d, w) -> {
                            SafeKeep.setAside(this, r.file);      // 0.129.0 (SAFEKEEP): kept in files/removed, never deleted
                            fillReports();
                        })
                        .setNegativeButton("Cancel", null)
                        .show();
                return true;
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.topMargin = dp(10);
            reportsList.addView(row, lp);
        }
    }

    // ------------------------------------------------------------------ one report

    private FrameLayout buildReport() {
        // 0.19.2: no WebView here any more (see openReport); the layer stays hidden and only keeps the layout code that still refers to it
        FrameLayout layer = new FrameLayout(this);
        layer.setBackgroundColor(BG);
        layer.setClickable(true);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        LinearLayout bar = topBar("Report", null, v -> showReports(), null);
        reportTitle = (TextView) bar.getTag();
        col.addView(bar, new LinearLayout.LayoutParams(-1, -2));
        layer.addView(col, new FrameLayout.LayoutParams(-1, -1));
        return layer;
    }

    /** Back arrow, title, optional action button. The title view is stored in the bar's tag. */
    private LinearLayout topBar(String title, String action, View.OnClickListener back, View.OnClickListener act) {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(12), dp(36), dp(12), dp(8));
        TextView arrow = tv("\u2039", 30, TEXT, false);
        arrow.setGravity(Gravity.CENTER);
        arrow.setBackground(round(CARD, 22));
        arrow.setOnClickListener(back);
        bar.addView(arrow, new LinearLayout.LayoutParams(dp(44), dp(44)));
        TextView t = tv(title, 20, TEXT, true);
        t.setPadding(dp(14), 0, 0, 0);
        bar.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
        bar.setTag(t);
        if (action != null) {
            Button b = pillButton(action, CARD, TEXT);
            b.setTextSize(14);
            b.setOnClickListener(act);
            bar.addView(b, new LinearLayout.LayoutParams(-2, dp(44)));
        }
        return bar;
    }

    // ------------------------------------------------------------------ report files

    static final class Rep {
        File file;
        long timeMs;
        String dateText = "", grade = "?", hr = "-", hrv = "-", rhythm = "-";

        int gradeColor() {
            switch (grade.isEmpty() ? '?' : grade.charAt(0)) {
                case 'A':
                case 'B':
                    return GREEN;
                case 'C':
                    return AMBER;
                case 'D':
                    return RED;
                default:
                    return MUTED;
            }
        }

        String summary() {
            StringBuilder s = new StringBuilder();
            if (!"-".equals(hr)) s.append("HR ").append(hr).append(" bpm");
            if (!"-".equals(hrv)) s.append(s.length() > 0 ? "  \u00b7  " : "").append("HRV ").append(hrv).append(" ms");
            if (!"-".equals(rhythm)) s.append(s.length() > 0 ? "  \u00b7  " : "").append(rhythm);
            return s.length() == 0 ? "Open to see why" : s.toString();
        }
    }

    static List<File> listReportFiles(File dir) {
        List<File> out = new ArrayList<>();
        File[] all = dir.listFiles();
        if (all == null) return out;
        for (File f : all) {
            String n = f.getName();
            if (n.startsWith("ecg_report_") && n.endsWith(".html") && !isFragment(f)) out.add(f);
        }
        return out;
    }

    /** 0.15.3: the late tail of a reading ("0 of 3 seconds were clean enough") is not a reading; the Reports screen lists the files itself. */
    private static final java.util.HashMap<String, Boolean> FRAG_CACHE = new java.util.HashMap<String, Boolean>();      // 0.67.0: one read per report file, not one per call

    static boolean isFragment(File f) {
        final String key = f.getName() + "|" + f.lastModified() + "|" + f.length();
        synchronized (FRAG_CACHE) { Boolean h = FRAG_CACHE.get(key); if (h != null) return h; }
        boolean res = false;
        try {
            java.io.FileInputStream in = new java.io.FileInputStream(f);
            try {
                byte[] b = new byte[16000];
                int k = in.read(b);
                int tot = HealthModel.fragmentSeconds(k <= 0 ? "" : new String(b, 0, k, "UTF-8"));
                res = tot >= 0 && tot < 20;
            } finally { in.close(); }
        } catch (Throwable t) { return false; }
        synchronized (FRAG_CACHE) { if (FRAG_CACHE.size() > 4000) FRAG_CACHE.clear(); FRAG_CACHE.put(key, res); }
        return res;
    }

    private static final java.util.HashMap<String, Rep> REP_CACHE = new java.util.HashMap<String, Rep>();      // 0.67.0: the head of a report file is read once

    Rep describe(File f) {
        final String key = f.getName() + "|" + f.lastModified() + "|" + f.length();
        synchronized (REP_CACHE) { Rep h = REP_CACHE.get(key); if (h != null) return h; }
        Rep r = describeNow(f);
        synchronized (REP_CACHE) { if (REP_CACHE.size() > 4000) REP_CACHE.clear(); REP_CACHE.put(key, r); }
        return r;
    }

    private Rep describeNow(File f) {
        Rep r = new Rep();
        r.file = f;
        long t = f.lastModified();
        try {
            String n = f.getName();
            long unix = Long.parseLong(n.substring("ecg_report_".length(), n.length() - ".html".length()));
            if (unix >= 1672531200L && unix <= 1924992000L) t = unix * 1000L;
        } catch (Exception ignored) {
            // keep the file's own time
        }
        r.timeMs = t;
        r.dateText = new SimpleDateFormat("EEE d MMM, HH:mm", Locale.UK).format(new Date(t));
        String head = readHead(f, 2500);
        String g = meta(head, "ecg-grade");
        if (g != null) r.grade = g;
        String v = meta(head, "ecg-hr");
        if (v != null) r.hr = v;
        v = meta(head, "ecg-hrv");
        if (v != null) r.hrv = v;
        v = meta(head, "ecg-rhythm");
        if (v != null) r.rhythm = v;
        return r;
    }

    List<Rep> loadReports() {
        List<Rep> out = new ArrayList<>();
        File dir = getExternalFilesDir(null);
        if (dir == null) return out;
        for (File f : listReportFiles(dir)) out.add(describe(f));
        Collections.sort(out, new Comparator<Rep>() {
            @Override
            public int compare(Rep a, Rep b) {
                return Long.compare(b.timeMs, a.timeMs);
            }
        });
        return out;
    }

    static String meta(String head, String name) {
        Matcher m = Pattern.compile("name=\"" + name + "\" content=\"([^\"]*)\"").matcher(head);
        return m.find() ? m.group(1) : null;
    }

    static String readHead(File f, int n) {
        try (FileInputStream in = new FileInputStream(f)) {
            byte[] b = new byte[n];
            int k = in.read(b);
            return k <= 0 ? "" : new String(b, 0, k, StandardCharsets.UTF_8);
        } catch (Exception e) {
            return "";
        }
    }

    static String readAll(File f) {
        try (FileInputStream in = new FileInputStream(f)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int k;
            while ((k = in.read(buf)) > 0) out.write(buf, 0, k);
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        } catch (Exception e) {
            return null;
        }
    }

    // ------------------------------------------------------------------ small view helpers

    int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    GradientDrawable round(int color, int radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(radiusDp));
        if (color == CARD) g.setStroke(Math.max(1, dp(1)), 0x0FFFFFFF);      // the hairline edge the other screens give their cards
        return g;
    }

    TextView tv(String s, int sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setTypeface(HealthViews.font(this, bold ? 600 : 400));
        return t;
    }

    Button pillButton(String s, int bg, int fg) {
        Button b = new Button(this);
        b.setText(s);
        b.setAllCaps(false);
        b.setTextSize(16);
        b.setTextColor(fg);
        b.setTypeface(HealthViews.font(this, 600));
        b.setBackground(round(bg, 28));
        b.setMinHeight(dp(44));
        b.setMinimumHeight(dp(44));
        return b;
    }
}
