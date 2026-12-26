package com.noop.mgecg;

// FILE VERSION 0.154.0 (24 Dec 2026): (PADS) the gel-pad session row and its chips, the picture of the pads, the words before a run with no hands. The fingertip procedure's row is hidden here.
import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;

// FILE VERSION 0.151.1 (23 Dec 2026): (ASK) the card and the page ask for the run that is missing (RunsAsk) instead of the old 'most useful next'; its button opens that card in Runs to do. The old rule stays as the folded list 'Repeat a run'; 'Do a set' and every run by hand stay.
// FILE VERSION 0.151.0 (23 Dec 2026): (TESTLIST, COMPARE, RUNCHECK, TILTWORD) the row 'Runs to do' at the top of the card and of the page, 'Compare runs' on the page; one line under the contact line: before the start the run before it and the H10, in the run the breath-hold cue, then the comparison with the run before (RunCheckLog); a strap outside its tilt limit in a run that recorded well says 'Recorded fine. Ankle was tilted N degrees: compare with care.', and the set goes on; the word 'failed' is gone from the page and the voice. Verdicts, notes and stored values are unchanged.
// FILE VERSION 0.136.0 (12 Dec 2026, part L): the row "4-device evening (procedure)" above the chips (LeadEveningPage; its line says the next step), a chip group LYING DOWN · 3 STRAPS + H10 with the Bridge
//   runs LBV1 .. LBV6 (pictures, rows, checklist "LIE LIKE THIS", the evening's next-run hint LeadNext.lbHint under the run's why), startFromProcedure (the procedure's Start buttons: pick the run here and start
//   it with this page's own Start), eveningWanted (the Bridge result card's way back: the procedure opens over this page), flying(). The spoken run name says the chest site ("L B, chest V2"). Nothing else
//   changes: every older chip, row, start and voice line is as before. Review L: eveningWantedMs (honoured within 15 s, cleared at the next open); a flight started by the procedure carries its step id
//   (procStep) and stamps the procedure's R2 / R4 time with its shared start when it is ARMED (LeadEveningPage.armed); startFromProcedure says whether the start was taken.
// FILE VERSION 0.123.0 (REV123 review, 8 Dec 2026): one line under SIT LIKE THIS says the posture check is an estimate on inferred, uncalibrated strap axes, with no ground truth.
// FILE VERSION 0.123.0 (7 Dec 2026, LEADUX): NEW. The Lead runs card and page (the D2 layout of the MOCK_E mock-ups, with D1's live contact rows).
//  card()   the card at the top of the ECG tab (HealthActivity) and of the ECG page (EcgPage), REST only. Copy A: each copy's state (linked / ready, version, strap battery when known), the most useful next
//           run and why (LeadNext), one tap into the page. Copies B and C: runs are started from copy A, and this copy's own readiness; a tap opens copy A. Hidden in copy A when no other copy is installed
//           (unless Research mode). It asks B and C for their state (FollowerLink.ping, as the settings screen does) at most every 30 s while it shows.
//  open()   the page in copy A: run chips grouped HANDS ONLY / NEEDS A WIRE + FOIL (RunNeeds), the picked run's body map and clasp close-up (LeadDiagram / LeadDraw), its strap rows (strap, lead,
//           site, what touches the clasp; LeadPlace), the CONTACT CHECK rows (before the start: each copy's state; from the shared start: each strap's live contact from LEAD_LIVE, LeadLive), the
//           posture row per strap (PostureCheck on the strap's live gravity vector, hidden until its table is delivered), the spoken cues switch, one Start (EcgPage.leadStart: the cuff question once here, then TRI-GO as before), "Do a set" (the hands-only runs in LeadNext's order, one placement screen between
//           them: the moves, the diagram, a spoken cue), and a link to the earlier runs (LeadSheet's sheet: Result, Send again).
// Every run starts, records, stops, builds and sends its packet, pulls and shows its result exactly as before: the page only starts it through the same leadStart and watches. No strap command is sent
// from here. Files are read on worker threads only (the packets for the next run, the strap battery row); the page's ticker reads memory only. Research display, no diagnosis. NOT RUN ON A DEVICE.
final class LeadPage {
    private LeadPage() { }

    static final String RESULT_WHERE = "Lead run result is ready: Lead runs (on the ECG page), then Earlier runs and results, then Result.";
    private static final int INK = HealthViews.INK, MUT = HealthViews.MUT, BLUE = HealthViews.BLUE, GOLD = HealthViews.GOLD, TEAL = HealthViews.TEAL, ROSE = HealthViews.ROSE, DARK = 0xFF05131E;
    static final String PREFS = "lead_page", K_VOICE = "voice";
    static final String[] WIRE_CHIPS = { "L5", "L4", "L6", "12" };

    private static int dp(Context c, float v) { return Math.round(HealthViews.dp(c, v)); }
    private static TextView t(Context c, String s, float sp, int color, int weight) { TextView x = HeartGraph.label(c, s, sp, color, weight); x.setIncludeFontPadding(false); x.setLineSpacing(0, 1.2f); return x; }
    /** REV123: under SIT LIKE THIS: the posture check (PostureCheck) reads axes that are inferred, not calibrated (POSTURE: CALIBRATE is OPEN). */
    static final String POSTURE_NOTE = "The posture check reads each strap's own motion sensor at seconds 16 to 26. Which way a strap's axes point is inferred, not calibrated: an estimate with no ground truth, not a gate.";
    private static TextView caps(Context c, String s, int color) { TextView x = t(c, s, 11, color, 600); x.setLetterSpacing(0.12f); return x; }
    private static LinearLayout.LayoutParams lp(Context c, int w, int h, float top) { return HeartGraph.lp(c, w, h, top); }
    private static LinearLayout glass(Context c, float r, int pad) { LinearLayout l = new LinearLayout(c); l.setOrientation(LinearLayout.VERTICAL); l.setBackground(HealthViews.glass(c, r)); l.setPadding(dp(c, pad), dp(c, pad), dp(c, pad), dp(c, pad)); return l; }
    private static LinearLayout hrow(Context c) { LinearLayout r = new LinearLayout(c); r.setOrientation(LinearLayout.HORIZONTAL); r.setGravity(Gravity.CENTER_VERTICAL); return r; }
    private static GradientDrawable round(Context c, int fill, float r, int stroke) { GradientDrawable g = new GradientDrawable(); g.setColor(fill); g.setCornerRadius(HealthViews.dp(c, r)); if (stroke != 0) g.setStroke(Math.max(1, dp(c, 1)), stroke); return g; }
    private static TextView badge(Context c, String letter, float size) {
        TextView b = t(c, letter, size * 0.45f, DARK, 600); b.setGravity(Gravity.CENTER);
        GradientDrawable g = new GradientDrawable(); g.setShape(GradientDrawable.OVAL); g.setColor(LeadDraw.colour(letter)); b.setBackground(g); return b;
    }
    /** The runs LeadText.menuWhy has no line for (they were only in the Lab): their line from their own wearing text (TriGo.runHow). */
    static String whyOf(String b) {
        if ("L2".equals(b)) return "B records lead II, C lead III, both on the left ankle; lead I = II minus III, to set against run L1.";
        if ("L4".equals(b)) return "A records minus lead III (a wire to the toe), C lead I; II, aVR, aVL and aVF follow from the two.";
        if ("L6".equals(b)) return "L4 plus strap B's pod on the chest at the site you pick: the chest lead V follows from all three.";
        return "";
    }
    /** One copy's box of the copy band: the letter and the state word on the first line, the version and battery under them across the whole box (they no longer get cut). */
    private static LinearLayout copyBox(Context a, String l, float radius, float badgeDp, float wordSp, TextView[] out) {
        LinearLayout ch = new LinearLayout(a); ch.setOrientation(LinearLayout.VERTICAL);
        ch.setBackground(round(a, HealthViews.alpha(LeadDraw.colour(l), 0.08f), radius, HealthViews.alpha(LeadDraw.colour(l), 0.40f))); ch.setPadding(dp(a, 8), dp(a, 8), dp(a, 6), dp(a, 9));
        LinearLayout r1 = hrow(a);
        r1.addView(badge(a, l, badgeDp + 2), new LinearLayout.LayoutParams(dp(a, badgeDp), dp(a, badgeDp)));
        // was: TextView w = t(a, "…", wordSp, INK, 600); w.setSingleLine(true); w.setEllipsize(android.text.TextUtils.TruncateAt.END);      // 0.155.0 SCREENS (was)
        TextView w = t(a, "…", wordSp, INK, 600); w.setMaxLines(2); w.setEllipsize(android.text.TextUtils.TruncateAt.END); w.addOnLayoutChangeListener(new View.OnLayoutChangeListener() { @Override public void onLayoutChange(View v, int l, int t, int r, int b, int ol, int ot, int or, int ob) { if (r - l != or - ol) v.post(new Runnable() { @Override public void run() { fitWord((TextView) v, ((TextView) v).getText().toString()); } }); } });      // 0.155.0 SCREENS
        LinearLayout.LayoutParams wl = new LinearLayout.LayoutParams(0, -2, 1f); wl.leftMargin = dp(a, 6); r1.addView(w, wl);
        ch.addView(r1, new LinearLayout.LayoutParams(-1, -2));
        // was: TextView d = t(a, "", 10.5f, MUT, 400); d.setSingleLine(true); d.setEllipsize(android.text.TextUtils.TruncateAt.END);      // 0.155.0 SCREENS (was)
        TextView d = t(a, "", 10.5f, MUT, 400); d.setMaxLines(4); d.setEllipsize(android.text.TextUtils.TruncateAt.END);      // 0.155.0 SCREENS
        ch.addView(d, lp(a, -1, -2, 5));
        out[0] = w; out[1] = d;
        return ch;
    }
    static boolean voiceOn(Context c) { try { return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(K_VOICE, true); } catch (Throwable e) { return true; } }
    // 0.155.0 SCREENS begin
    /** A state word in a copy's box: two lines when needed, and small enough that its longest word is not broken. */
    static void fitWord(TextView w, String s) {
        float base = w.getTag() instanceof Float ? (Float) w.getTag() : w.getTextSize(), most = 0; w.setTag(base); android.graphics.Paint p = new android.graphics.Paint(w.getPaint()); p.setTextSize(base); for (String x : s.split(" ")) most = Math.max(most, p.measureText(x));
        int room = w.getWidth(); float z = room <= 0 || most <= room ? base : Math.max(base * 0.62f, base * (room - 1) / most); if (Math.abs(z - w.getTextSize()) > 0.5f) w.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, z); w.setText(s);
    }
    // 0.155.0 SCREENS end
    private static String me(Context c) { return LeadLink.letter(c); }

    // ------------------------------------------------------------------ what the card and the page show, gathered on a worker thread
    static final class Snap {
        long ms, sumsMs, dirSig = -1L; boolean[] inst = new boolean[3]; String[] ver = { "", "", "" }; int ownBatt = -1; long ownBattAge = -1L;
        Map<String, LeadNext.Summary> sums; LeadNext.Pick pick; List<String> set = new ArrayList<>();
        List<String> lbTonight = new ArrayList<>();      // 0.136.0: the Bridge runs of the last 6 hours, time order (LeadNext.lbTonight)
    }
    private static volatile Snap snap;
    private static volatile boolean gathering;

    private static long dirSig(File d) {
        File[] fs = d == null ? null : d.listFiles(); if (fs == null) return 0L;
        long n = 0L, m = 0L; for (File f : fs) if (f.getName().endsWith(".bin")) { n++; m = Math.max(m, f.lastModified()); }
        return n * 1000003L + m;
    }

    /** Versions, the own strap battery row, a ping of B and C (copy A, every 30 s at most), the packets' next run (only when the packet folder changed, or forced, or 5 minutes old). Worker thread. */
    static void gather(final Context app, final boolean force, final Runnable done) {
        if (app == null || gathering) return;
        gathering = true;
        new Thread(new Runnable() { @Override public void run() {
            try {
                Snap s = new Snap(), old = snap; long now = System.currentTimeMillis(); TimeZone tz = TimeZone.getDefault();
                for (int i = 0; i < 3; i++) { String v = FollowerLink.installedVersion(app, TriGo.PKGS[i]); s.inst[i] = v != null; s.ver[i] = v == null ? "" : v; }
                try { int[] b = FollowerLink.battery(app); s.ownBatt = b[0]; s.ownBattAge = b[1]; } catch (Throwable ignored) { }
                try { if (FollowerLink.isA(app)) FollowerLink.pingIfDue(app); } catch (Throwable ignored) { }
                if (!CopyB.B) {
                    File dir = LeadLink.dir(app); long sig = dirSig(dir);
                    if (!force && old != null && old.sums != null && old.dirSig == sig && now - old.sumsMs < 300000L) { s.sums = old.sums; s.sumsMs = old.sumsMs; s.lbTonight = old.lbTonight; }
                    else { List<LeadPacket> all = LeadStore.all(dir); s.sums = LeadNext.summarise(all); s.sumsMs = now; s.lbTonight = LeadNext.lbTonight(all, now); }      // 0.136.0: the same read gives tonight's Bridge runs
                    s.dirSig = sig;
                    s.pick = LeadNext.pick(s.sums, now, tz); s.set = LeadNext.set(s.sums, now, tz);
                    RunsAskStore.load(app);      // 0.151.1 ASK
                    if (s.sumsMs == now) try { LeadPadsPage.read(app); } catch (Throwable ignored) { }      // 0.154.0 PADS
                }
                s.ms = now; snap = s;
            } catch (Throwable ignored) { } finally { gathering = false; }
            if (done != null) try { new Handler(Looper.getMainLooper()).post(done); } catch (Throwable ignored) { }
        } }, "lead-page").start();
    }

    /** { word, detail, ok } of one copy now (main thread: memory and the link state only). */
    static String[] readyOf(Context c, String l) {
        Snap s = snap; int i = "ABC".indexOf(l); boolean self = l.equals(me(c));
        if (self) {
            String code = ""; try { code = MainActivity.linkState(c).code; } catch (Throwable ignored) { }
            return LeadLive.ready(l, true, true, BuildConfig.VERSION_NAME, code, s == null ? -1 : s.ownBatt, s == null ? -1L : s.ownBattAge, -1, "");
        }
        if (s == null) return new String[] { "…", "", "0" };
        FollowerLink.Peer pp = FollowerLink.peer(l); long now = System.currentTimeMillis();
        int st = CopyB.B ? 0 : FollowerCard.lineState(pp, FollowerLink.lastPing(), now);
        return LeadLive.ready(l, false, s.inst[i], pp != null && !pp.ver.isEmpty() ? pp.ver : s.ver[i], pp == null ? "" : pp.link, pp == null ? -1 : pp.batt, pp == null ? -1L : pp.battAgeS, pp == null && st == 0 ? 2 : st, pp == null ? "" : pp.busy);
    }

    // ------------------------------------------------------------------ the card (ECG tab and ECG page)
    /** The card; p = the ECG page it sits on (null = HealthActivity's ECG tab). Never throws (null on an error). */
    static View card(final Activity a, final EcgPage p) {
        try {
            final boolean isA = !CopyB.B;
            final Context app = a.getApplicationContext();
            final FrameLayout wrap = new FrameLayout(a);
            final LinearLayout c = glass(a, 22, 16);
            c.setVisibility(View.GONE);
            LinearLayout head = hrow(a);
            head.addView(caps(a, "LEAD RUNS", HealthViews.TEAL), new LinearLayout.LayoutParams(0, -2, 1f));
            head.addView(t(a, isA ? "Open  ›" : "Copy " + me(a), 13, isA ? BLUE : LeadDraw.colour(me(a)), 600));
            c.addView(head, new LinearLayout.LayoutParams(-1, -2));
            final TextView[] w = new TextView[3], dt = new TextView[3];
            final TextView next, why;
            final RunsAskUi.Box ask = isA ? new RunsAskUi.Box(a, p, MUT) : null;      // 0.151.1 ASK
            if (isA) {
                c.addView(RunsToDoPage.row(a, p), lp(a, -1, -2, 10));      // 0.151.0 TESTLIST
                c.addView(t(a, "3-lead and 6-lead runs, one screen", 18, INK, 400), lp(a, -1, -2, 8));
                LinearLayout band = hrow(a);
                for (int i = 0; i < 3; i++) {
                    String l = TriGo.LETTERS[i];
                    TextView[] o = new TextView[2]; LinearLayout ch = copyBox(a, l, 14, 22, 12.5f, o); w[i] = o[0]; dt[i] = o[1];
                    // was: LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(0, -2, 1f); if (i > 0) cl.leftMargin = dp(a, 6); band.addView(ch, cl);      // 0.155.0 SCREENS (was)
                    LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(0, -1, 1f); if (i > 0) cl.leftMargin = dp(a, 6); band.addView(ch, cl);      // 0.155.0 SCREENS
                }
                c.addView(band, lp(a, -1, -2, 12));
                // was: c.addView(caps(a, "MOST USEFUL NEXT", MUT), lp(a, -2, -2, 14));      // 0.151.1 ASK (was)
                c.addView(ask.cap, lp(a, -2, -2, 14));      // 0.151.1 ASK
                next = t(a, "Working it out…", 14.5f, INK, 600); c.addView(next, lp(a, -1, -2, 6));
                why = t(a, "", 12, MUT, 400); c.addView(why, lp(a, -1, -2, 3));
                c.addView(ask.go, lp(a, -1, -2, 10));      // 0.151.1 ASK
                c.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) {
                    try {
                        if (p != null) { p.openLeadPage(); return; }
                        NewLookActivity.pendingLeadPage = true;
                        a.startActivity(new Intent(a, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT).putExtra("stay", true));
                    } catch (Throwable e) { try { android.widget.Toast.makeText(a, "The lead runs page could not open.", android.widget.Toast.LENGTH_SHORT).show(); } catch (Throwable ignored) { } }
                } });
            } else {
                c.addView(t(a, "Runs are started from copy A (MG Heart): its ECG tab, Lead runs. This copy opens, starts and stops by itself and takes the run's settings until it ends.", 13, INK, 400), lp(a, -1, -2, 8));
                LinearLayout ch = hrow(a); ch.setBackground(round(a, HealthViews.alpha(LeadDraw.colour(me(a)), 0.08f), 14, HealthViews.alpha(LeadDraw.colour(me(a)), 0.35f))); ch.setPadding(dp(a, 10), dp(a, 8), dp(a, 10), dp(a, 8));
                ch.addView(badge(a, me(a), 26), new LinearLayout.LayoutParams(dp(a, 24), dp(a, 24)));
                LinearLayout tx = new LinearLayout(a); tx.setOrientation(LinearLayout.VERTICAL);
                w[0] = t(a, "…", 13, INK, 600); dt[0] = t(a, "", 11.5f, MUT, 400);
                tx.addView(w[0]); tx.addView(dt[0], lp(a, -2, -2, 2));
                LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, -2, 1f); tl.leftMargin = dp(a, 8); ch.addView(tx, tl);
                c.addView(ch, lp(a, -1, -2, 10));
                next = null; why = null;
                if (p != null && a instanceof NewLookActivity) {
                    TextView own = t(a, "This copy's runs and Send again  ›", 13, BLUE, 500); own.setPadding(0, dp(a, 12), 0, dp(a, 4));
                    own.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { try { if (!p.isRunning()) LeadSheet.openMenu(p, (NewLookActivity) a); } catch (Throwable ignored) { } } });
                    c.addView(own);
                }
                c.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) {
                    try { Intent it = a.getPackageManager().getLaunchIntentForPackage(TriGo.PKGS[0]); if (it != null) a.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); } catch (Throwable ignored) { }
                } });
            }
            wrap.addView(c, new FrameLayout.LayoutParams(-1, -2));
            final Handler h = new Handler(Looper.getMainLooper());
            final Runnable[] tick = new Runnable[1];
            final Runnable fill = new Runnable() { @Override public void run() {
                try {
                    Snap s = snap;
                    boolean show = s != null && (isA ? (s.inst[1] || s.inst[2] || UxKit.research(a)) : s.inst[0]);
                    c.setVisibility(show ? View.VISIBLE : View.GONE);
                    if (!show) return;
                    if (isA) {
                        // was: for (int i = 0; i < 3; i++) { String[] r = readyOf(a, TriGo.LETTERS[i]); w[i].setText(r[0]); w[i].setTextColor("1".equals(r[2]) ? INK : GOLD); dt[i].setText(r[1]); }      // 0.155.0 SCREENS (was)
                        for (int i = 0; i < 3; i++) { String[] r = readyOf(a, TriGo.LETTERS[i]); fitWord(w[i], r[0]); w[i].setTextColor("1".equals(r[2]) ? INK : GOLD); dt[i].setText(r[1]); }      // 0.155.0 SCREENS
                        String ln = s.pick == null || s.pick.code.isEmpty() ? "" : LeadNext.shortCode(s.pick.code) + "  ·  " + LeadNext.title(s.pick.code);
                        String sn = setNext();
                        if (!sn.isEmpty()) { next.setText("Your set: " + LeadNext.shortCode(sn) + "  ·  " + LeadNext.title(sn)); why.setText(setLeftText() + ". Tap to see where the straps go."); }
                        // was: else { next.setText(ln.isEmpty() ? "Pick a run" : ln); why.setText(s.pick == null ? "" : s.pick.why); }      // 0.151.1 ASK (was)
                        ask.paint(!sn.isEmpty(), next, why);      // 0.151.1 ASK
                        c.setContentDescription("Lead runs. " + next.getText() + ". " + why.getText() + ". Double-tap to open.");
                    } else {
                        String[] r = readyOf(a, me(a)); w[0].setText("This copy: " + r[0]); w[0].setTextColor("1".equals(r[2]) ? INK : GOLD); dt[0].setText(r[1]);
                    }
                } catch (Throwable ignored) { }
            } };
            tick[0] = new Runnable() { @Override public void run() {
                if (!wrap.isAttachedToWindow()) return;
                Snap s = snap;
                if (s == null || System.currentTimeMillis() - s.ms > 4000L) gather(app, false, fill);
                fill.run();
                h.postDelayed(this, 2000L);
            } };
            wrap.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
                @Override public void onViewAttachedToWindow(View v) { h.removeCallbacks(tick[0]); h.post(tick[0]); }
                @Override public void onViewDetachedFromWindow(View v) { h.removeCallbacks(tick[0]); }
            });
            return wrap;
        } catch (Throwable e) { return null; }
    }

    // ------------------------------------------------------------------ a run started from the page, and the set
    static final int TAPPED = 0, ARMED = 1, RUN = 2, DONE = 3;
    /** The run started from the page: what the ticker watches and speaks for. Main thread. */
    static final class Flight {
        String code = "", run = "", letters = "", procStep = ""; long tapMs, triAt, doneMs; int phase = TAPPED; boolean sawOwn, observe, introSaid, placeSaid;      // review L: procStep = the procedure step that started it ("" = none)
        final LeadLive.Voice voice = new LeadLive.Voice();
        final Map<String, LeadLive.Row> rows = new HashMap<>();
        final Map<String, double[]> post = new HashMap<>();      // each strap's posture { state, tilt, ref } (PostureCheck, seconds 16 to 26)
        PostureCheck.Verdict ownP; String postFail = "";      // this copy's own verdict (kept after its reading ends); the first failed strap's words
        WeakReference<NewLookActivity> a; WeakReference<EcgPage> p;
        String tilt151 = "";      // 0.151.0 TILTWORD: the sentence of a run that recorded well with a tilted strap
    }
    static Flight fl;
    // 0.151.0 TESTLIST begin
    /** The step id of the run with this shared start when it was started from a list or a procedure ("" = none). */
    static String procStepAt(long triAt) { Flight f = fl; return f == null || triAt <= 0L || f.triAt != triAt || f.procStep == null ? "" : f.procStep; }
    /** A Start whose cuff question was closed never became a shared start: it is let go, so it does not block every Start for 10 minutes. */
    static void letGo151(NewLookActivity a) { Flight f = fl; if (f != null && f.phase == TAPPED && a != null && a.leadTriAt() <= 0L) fl = null; }
    /** Closes the page (its flight, if any, goes on). */
    static void close() { Page pg = cur; if (pg != null && pg.d.isShowing()) pg.d.dismiss(); }
    /** A result card's Repeat: the page opens with this run picked. */
    static String wantCode = "";
    private static void wanted151(EcgPage p, NewLookActivity a) { String k = wantCode; wantCode = ""; Page pg = cur; if (!k.isEmpty() && fl == null && pg != null) pg.pick(k); RunsToDoPage.openIfWanted(p, a); }
    // 0.151.0 TESTLIST end
    // 0.151.0 TILTWORD begin
    /** The finished run's tilt sentence when every strap recorded well and tilt is all that was outside its limit; "" = none. Pure words in RunsToDo. */
    private static String tiltOf(Flight f) {
        int n = f.letters.length(); int[] st = new int[n], cs = new int[n]; String w = "";
        for (int i = 0; i < n; i++) {
            String l = String.valueOf(f.letters.charAt(i)); LeadLive.Row r = f.rows.get(l); double[] pp = f.post.get(l); if (r == null) return "";
            st[i] = r.state; cs[i] = r.contactS; int s = pp == null ? PostureCheck.PENDING : (int) pp[0];
            if (s == PostureCheck.MOVING) return "";
            if (s == PostureCheck.TILT && w.isEmpty()) w = RunsToDo.tiltDone(PostureCheck.siteOf(f.run, l), pp[1]);
        }
        // was: return RunsToDo.recordedWell(st, cs, TriGo.STOP_S) ? w : "";      // 0.155.0 CHEST3 (was)
        return RunsToDo.recordedWell(st, cs, LeadClip.is(f.run) ? LeadRun.armedStopS() : TriGo.STOP_S) ? w : "";      // 0.155.0 CHEST3
    }
    // 0.151.0 TILTWORD end
    static String lastFailRun = "", lastFail = "";      // the newest run whose posture check failed, and why (the page offers it again)
    static List<String> setRuns; static int setIdx; static String setPrev = ""; static int placeSpokenIdx = -1;

    /** The set's next run ("" = no set, or it is over). */
    static String setNext() { List<String> s = setRuns; return s != null && setIdx >= 0 && setIdx < s.size() ? s.get(setIdx) : ""; }
    /** "run 2 of 6 of your set". */
    static String setLeftText() { List<String> s = setRuns; return s == null ? "" : "run " + Math.min(s.size(), setIdx + 1) + " of " + s.size() + " of your set"; }

    private static Handler H;      // made at first use (main thread)
    private static Handler h() { if (H == null) H = new Handler(Looper.getMainLooper()); return H; }
    private static boolean ticking;
    private static final Runnable TICK = new Runnable() { @Override public void run() { ticking = false; try { tick(); } catch (Throwable ignored) { } } };
    private static void schedule(long ms) { h().removeCallbacks(TICK); ticking = true; h().postDelayed(TICK, ms); }

    private static boolean matches(String code, String run) { return run != null && (run.equals(code) || ("L6".equals(code) && "L6".equals(TriGo.base(run)))); }
    // was: private static String spoken(String code) { return !TriGo.pair(code).isEmpty() ? "L12, " + TriGo.pairText(code).replace(" + ", " and ") : !TriGo.lbSite(code).isEmpty() ? "L B, chest " + TriGo.lbSite(code) : TriGo.base(code); }      // 0.136.0: LB      // 0.154.0 PADS (was)
    private static String spoken(String code) { return LeadPads.is(code) ? LeadPads.title(code) : !TriGo.pair(code).isEmpty() ? "L12, " + TriGo.pairText(code).replace(" + ", " and ") : !TriGo.lbSite(code).isEmpty() ? "L B, chest " + TriGo.lbSite(code) : TriGo.base(code); }      // 0.136.0: LB      // 0.154.0 PADS

    private static void say(Flight f, String s, boolean flush) {
        try { EcgPage p = f.p.get(); NewLookActivity a = f.a.get(); if (p == null || a == null || s == null || s.isEmpty() || !voiceOn(a)) return; p.speak(s, flush); } catch (Throwable ignored) { }
    }

    /** Once a second (four times a second in the last 4 s before the start): the flight and the page. Memory only. */
    private static void tick() {
        long now = System.currentTimeMillis();
        Flight f = fl; long next = 1000L;
        if (f != null) {
            NewLookActivity a = f.a.get();
            if (a == null || a.isFinishing() || a.isDestroyed()) { fl = null; f = null; }
            else {
                if (f.phase == TAPPED) {
                    long at = a.leadTriAt(); String r = a.leadTriRun();
                    if (at > 0L && at >= f.tapMs && matches(f.code, r)) {
                        f.triAt = at; f.run = r; f.phase = ARMED; f.letters = TriGo.straps(r); f.observe = !TriGo.uses(r, me(a));
                        if (!f.procStep.isEmpty()) LeadEveningPage.armed(a, f.procStep, at);      // review L (low L1): the procedure's R2 / R4 time = this armed shared start
                        // was: say(f, "Run " + spoken(r) + ". Hands on the clasps. Starting in " + Math.max(1L, (at - now + 999L) / 1000L) + " seconds.", true);      // 0.154.0 PADS (was)
                        // was: say(f, "Run " + spoken(r) + (LeadPads.chest(r) ? ". Hands relaxed, lie still. Starting in " : ". Hands on the clasps. Starting in ") + Math.max(1L, (at - now + 999L) / 1000L) + " seconds.", true);      // 0.154.0 PADS      // 0.155.0 CHEST3 (was)
                        say(f, "Run " + spoken(r) + (LeadPads.handsOff(r) ? ". Hands relaxed, lie still. Starting in " : ". Hands on the clasps. Starting in ") + Math.max(1L, (at - now + 999L) / 1000L) + " seconds.", true);      // 0.154.0 PADS      // 0.155.0 CHEST3
                    } else if (now - f.tapMs > 600000L) { fl = null; f = null; }
                }
                if (f != null && f.phase == ARMED) {
                    boolean armed = a.leadTriAt() == f.triAt;
                    for (String s : f.voice.countdown(now, f.triAt, armed || now >= f.triAt - 150L)) say(f, s, true);
                    if (f.voice.cancelled) { fl = null; f = null; }
                    else if (now >= f.triAt) f.phase = RUN;
                    else if (f.triAt - now < 4500L) next = 250L;
                }
                if (f != null && f.phase >= RUN) {
                    if (f.phase == RUN) for (String s : f.voice.countdown(now, f.triAt, true)) say(f, s, true);
                    int n = f.letters.length(); int[] st = new int[n], cs = new int[n], ps = new int[n]; String[] ph = new String[n]; boolean allEnd = n > 0;
                    for (int i = 0; i < n; i++) {
                        String l = String.valueOf(f.letters.charAt(i));
                        LeadLive.In in = inOf(a, f, l, now);
                        // was: LeadLive.Row r = LeadLive.step(f.rows.get(l), in, l, TriGo.role(f.run, l), now, f.triAt, TriGo.STOP_S);      // 0.155.0 CHEST3 (was)
                        LeadLive.Row r = LeadLive.step(f.rows.get(l), in, l, TriGo.role(f.run, l), now, f.triAt, LeadClip.stopS(f.run));      // 0.155.0 CHEST3
                        if (l.equals(me(a)) && !f.observe && !f.sawOwn && !LeadRun.active() && a.leadTriAt() != f.triAt && now > f.triAt + 8000L) { r.state = LeadLive.DROPPED; r.text = "did not start: strap " + l + " was not linked"; }      // 0.155.0 OWNDROP
                        f.rows.put(l, r); st[i] = r.state; cs[i] = r.contactS;
                        double[] pp = LeadLive.postureOf(in); f.post.put(l, pp);
                        String site = PostureCheck.siteOf(f.run, l); ps[i] = site.isEmpty() ? -2 : (int) pp[0]; ph[i] = PostureCheck.msgFor(l, site, ps[i], pp[1], pp[2]);
                        // was: if (PostureCheck.hard(ps[i]) && ps[i] != PostureCheck.NO_DATA && f.postFail.isEmpty()) f.postFail = ph[i];      // 0.151.0 TILTWORD (was)
                        if (f.phase == RUN && PostureCheck.hard(ps[i]) && ps[i] != PostureCheck.NO_DATA && f.postFail.isEmpty()) f.postFail = ph[i];      // 0.151.0 TILTWORD
                        if (r.state != LeadLive.DONE && r.state != LeadLive.DROPPED && r.state != LeadLive.OFF) allEnd = false;
                    }
                    if (f.phase == RUN) {
                        // was: for (String s : f.voice.run(f.letters, st, cs)) say(f, s, false);      // 0.155.0 CHEST3 (was)
                        if (!LeadClip.is(f.run)) for (String s : f.voice.run(f.letters, st, cs)) say(f, s, false);      // 0.155.0 CHEST3
                        for (String s : f.voice.posture(f.letters, ps, ph)) say(f, s, false);
                        // was: boolean late = now > f.triAt + LeadRun.capS(TriGo.STOP_S) * 1000L + 90000L;      // 0.155.0 CHEST3 (was)
                        boolean late = now > f.triAt + LeadRun.capS(LeadClip.stopS(f.run)) * 1000L + 90000L;      // 0.155.0 CHEST3
                        if (allEnd || late) { f.phase = DONE; f.doneMs = now; runEnded(f); }
                    } else if (!f.placeSaid && now - f.doneMs > 3500L) {
                        f.placeSaid = true;
                        String sn = setNext();
                        if (!sn.isEmpty() && placeSpokenIdx != setIdx) { placeSpokenIdx = setIdx; say(f, LeadPlace.movesSpoken(setPrev, sn), false); }
                    }
                    if (f.phase == DONE && now - f.doneMs > 20000L) { fl = null; f = null; Context c = a.getApplicationContext(); gather(c, true, PAGE_FILL); }
                }
            }
        }
        Page pg = cur;
        if (pg != null && (pg.a.isFinishing() || pg.a.isDestroyed())) { cur = null; pg = null; }      // its activity went without a dismiss: let it go
        if (pg != null && pg.d.isShowing()) pg.update();
        if (fl != null || (pg != null && pg.d.isShowing())) schedule(next);
    }
    private static final Runnable PAGE_FILL = new Runnable() { @Override public void run() { Page pg = cur; if (pg != null && pg.d.isShowing()) pg.refreshAll(); } };

    /** The run is over in every strap: the set moves on, unless a strap failed its posture check (then the same run is offered again). */
    private static void runEnded(Flight f) {
        List<String> s = setRuns;
        String tw = f.postFail.isEmpty() ? "" : tiltOf(f); if (!tw.isEmpty()) { f.postFail = ""; f.tilt151 = tw; say(f, tw, false); }      // 0.151.0 TILTWORD
        // was: if (!f.postFail.isEmpty()) { lastFailRun = f.code; lastFail = f.postFail; say(f, "The posture check failed. Run " + spoken(f.run) + " again, or skip it.", false); }      // 0.151.0 TILTWORD (was)
        if (!f.postFail.isEmpty()) { lastFailRun = f.code; lastFail = f.postFail; say(f, "A strap moved or was tilted. Run " + spoken(f.run) + " again, or skip it.", false); }      // 0.151.0 TILTWORD
        else { lastFailRun = ""; lastFail = ""; }
        if (f.postFail.isEmpty() && s != null && setIdx < s.size() && matches(s.get(setIdx), f.run)) { setPrev = s.get(setIdx); setIdx++; if (setIdx >= s.size()) { say(f, "That was the last run of your set.", false); setRuns = null; } }
        Page pg = cur; if (pg != null && pg.d.isShowing()) { String sn = setNext(); if (!sn.isEmpty()) pg.pick(sn); }
    }

    private static LeadLive.In inOf(NewLookActivity a, Flight f, String l, long now) {
        LeadLive.In in = new LeadLive.In();
        Snap s = snap; int i = "ABC".indexOf(l);
        if (l.equals(me(a)) && !f.observe) {
            in.self = true;
            in.ownRec = LeadRun.active() && LeadRun.triAtNow() == f.triAt;
            if (in.ownRec) f.sawOwn = true;
            in.ownDone = f.sawOwn && !in.ownRec;
            try { in.ownLive = Live500.isLive(now); in.ownLeadOn = Live500.everOn && Live500.openRun == 0; in.ownOpenS = Live500.openRun; in.ownBeats = Live500.cleanBeats(); } catch (Throwable ignored) { }
            PostureCheck.Verdict v = in.ownRec ? LeadRun.postureVerdict() : null; if (v != null) f.ownP = v;
            in.ownP = f.ownP;
            in.ownContactS = LeadRun.contactSecs();
            return in;
        }
        in.installed = s == null || s.inst[i];
        in.ver = s == null ? "" : s.ver[i];
        in.live = LeadLink.live(l, f.triAt);
        in.status = LeadLink.peer(l, f.triAt);
        in.statusContactS = LeadLink.contactS(l, f.triAt);
        return in;
    }

    // ------------------------------------------------------------------ the page
    private static Page cur;

    /** Opens the page (copy A), or refreshes the one that shows. */
    static void open(EcgPage p, NewLookActivity a) {
        try {
            Page old = cur;
            // was: if (old != null && old.d.isShowing() && old.a == a) { old.refreshAll(); eveningIfWanted(p, a); return; }      // 0.151.0 TESTLIST (was)
            if (old != null && old.d.isShowing() && old.a == a) { old.refreshAll(); eveningIfWanted(p, a); wanted151(p, a); return; }      // 0.151.0 TESTLIST
            final Page pg = new Page(a, p);
            cur = pg;
            pg.d.show();
            gather(a.getApplicationContext(), true, PAGE_FILL);
            schedule(50L);
            eveningIfWanted(p, a);
            wanted151(p, a);      // 0.151.0 TESTLIST
        } catch (Throwable e) { a.toast(UxKit.research(a) ? "Could not open the lead runs: " + e : "The lead runs page could not open; the rest works."); }
    }

    // ------------------------------------------------------------------ 0.136.0: the 4-device evening (LeadEveningPage)
    /** Set by a Bridge result card's "Back to the 4-device evening": the procedure opens over the page once the page is up. Review L (low L5): a time, honoured only within 15 s and cleared at the
     *  page's next open whatever it was, so a page that could not open then (a reading ran) does not pop the procedure up later. */
    static volatile long eveningWantedMs;
    static final long EVENING_WANTED_MS = 15000L;
    static void wantEvening() { eveningWantedMs = System.currentTimeMillis(); }
    private static void eveningIfWanted(EcgPage p, NewLookActivity a) {
        long w = eveningWantedMs, now = System.currentTimeMillis(); eveningWantedMs = 0L;
        long pw154 = LeadPadsPage.wantedMs; LeadPadsPage.wantedMs = 0L; if (pw154 > 0L && now >= pw154 && now - pw154 <= EVENING_WANTED_MS) { LeadPadsPage.open(p, a); return; }      // 0.154.0 PADS
        if (w <= 0L || now < w || now - w > EVENING_WANTED_MS) return;
        try { LeadEveningPage.open(p, a); } catch (Throwable ignored) { }
    }
    /** True while a run started from this page is tapped, armed or recording (or its last 20 s after the end). */
    // was: static boolean flying() { return fl != null; }      // 0.151.0 TESTLIST (was)
    static boolean flying() { Flight f = fl; if (f != null) letGo151(f.a.get()); return fl != null; }      // 0.151.0 TESTLIST
    /** The procedure's Start: the page (opened if needed) picks the run and starts it with its own Start (startTap: the same checks, EcgPage.leadStart, the flight, the voice). Review L: the new flight
     *  carries the procedure's step id, so the step's time is stamped only when the start is armed (tick); true = startTap took the start (a flight for this run exists now). */
    static boolean startFromProcedure(EcgPage p, NewLookActivity a, String code, String stepId) {
        try {
            letGo151(a);      // 0.151.0 TESTLIST
            if (fl != null) { a.toast("A run is on: start the next one when it has ended."); return false; }
            open(p, a);
            Page pg = cur;
            if (pg == null || pg.a != a || !pg.d.isShowing()) return false;
            pg.pick(code);
            pg.startTap();
            Flight f = fl;
            if (f == null || f.phase != TAPPED || !code.equals(f.code)) return false;
            f.procStep = stepId == null ? "" : stepId;
            pg.refreshAll();      // 0.151.1 ASK: no "you have enough" over a run a procedure asked for
            return true;
        } catch (Throwable e) { try { a.toast(UxKit.research(a) ? "Could not start " + code + ": " + e : "The run could not start; the rest works."); } catch (Throwable ignored) { } return false; }
    }

    /** The result card's button: the page (on top), then the card closes (its "Cuff reading now?" comes as before). */
    static void fromResult(Activity a) {
        try {
            if (a instanceof NewLookActivity) ((NewLookActivity) a).openLeadPageNow();
            else { NewLookActivity.pendingLeadPage = true; a.startActivity(new Intent(a, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT).putExtra("stay", true)); }
            Dialog d = LeadSheet.openCard.get(); if (d != null && d.isShowing()) d.dismiss();
            Page pg = cur; String sn = setNext();
            if (pg != null && !sn.isEmpty() && placeSpokenIdx != setIdx && a instanceof NewLookActivity && voiceOn(a)) { placeSpokenIdx = setIdx; pg.p.speak(LeadPlace.movesSpoken(setPrev, sn), false); }
        } catch (Throwable ignored) { }
    }

    static final class Page {
        final NewLookActivity a; final EcgPage p; final Dialog d;
        String code = "L7";
        final TextView[] cw = new TextView[3], cd = new TextView[3];
        TextView nextLine, nextWhy, setLine, runCode, runTitle, runBadge, runWhy, runNeed, posture, howText, howBtn, moveHead, moveText, contactHead, voicePill, startBtn, startSub, setBtn, pickBtn;
        TextView eveLine;      // 0.136.0: the procedure row's line
        TextView padLine; LeadPadsView padView;      // 0.154.0 PADS
        RunsAskUi.Box ask1511;      // 0.151.1 ASK
        TextView line151;      // 0.151.0 RUNCHECK: the run before, the H10, the breath-hold cue
        LinearLayout setBox, moveBox, rowsBox, diagRow, setEnd, sitBox;
        LeadDiagram body, clasp;
        final Map<String, TextView> chips = new HashMap<>();
        final Map<String, TextView[]> rowView = new HashMap<>();
        final Map<String, View[]> rowPost = new HashMap<>();
        String rowsFor = "";

        Page(NewLookActivity act, EcgPage pg) {
            a = act; p = pg;
            d = new Dialog(a);
            d.requestWindowFeature(Window.FEATURE_NO_TITLE);
            FrameLayout root = new FrameLayout(a); root.setBackgroundColor(HealthViews.BG);
            try { root.addView(new HealthActivity.GlowBg(a), new FrameLayout.LayoutParams(-1, -1)); } catch (Throwable ignored) { }
            ScrollView sv = new ScrollView(a); sv.setVerticalScrollBarEnabled(false);
            LinearLayout col = new LinearLayout(a); col.setOrientation(LinearLayout.VERTICAL); col.setPadding(dp(a, 18), dp(a, 28), dp(a, 18), dp(a, 150));
            sv.addView(col, new FrameLayout.LayoutParams(-1, -2));
            root.addView(sv, new FrameLayout.LayoutParams(-1, -1));
            Snap s = snap; String sn = setNext();
            code = !sn.isEmpty() ? sn : s != null && s.pick != null && !s.pick.code.isEmpty() ? s.pick.code : "L7";
            if (fl != null && !fl.code.isEmpty()) code = fl.code;
            build(col);
            root.addView(bar(), new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
            d.setContentView(root);
            Window w = d.getWindow();
            if (w != null) { w.setBackgroundDrawable(new ColorDrawable(HealthViews.BG)); w.setLayout(-1, -1); }
            d.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() { @Override public void onDismiss(android.content.DialogInterface x) { if (cur == Page.this) cur = null; } });
            refreshAll();
        }

        private void build(LinearLayout col) {
            // header
            LinearLayout head = hrow(a); head.setGravity(Gravity.TOP);
            TextView back = t(a, "‹", 28, INK, 300); back.setGravity(Gravity.CENTER); back.setBackground(HealthViews.glass(a, 20)); back.setContentDescription("Back to the ECG page");
            back.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { d.dismiss(); } });
            LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(dp(a, 48), dp(a, 48)); bp.rightMargin = dp(a, 12); head.addView(back, bp);
            LinearLayout tl = new LinearLayout(a); tl.setOrientation(LinearLayout.VERTICAL);
            tl.addView(t(a, "One screen drives all three straps", 13, MUT, 400));
            TextView title = t(a, "Lead runs", 28, INK, 400); title.setPadding(0, dp(a, 6), 0, 0); tl.addView(title);
            head.addView(tl, new LinearLayout.LayoutParams(0, -2, 1f));
            col.addView(head, new LinearLayout.LayoutParams(-1, -2));
            // copy band
            LinearLayout band = hrow(a);
            for (int i = 0; i < 3; i++) {
                String l = TriGo.LETTERS[i];
                TextView[] o = new TextView[2]; LinearLayout ch = copyBox(a, l, 16, 26, 13, o); cw[i] = o[0]; cd[i] = o[1];
                // was: LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(0, -2, 1f); if (i > 0) cl.leftMargin = dp(a, 6); band.addView(ch, cl);      // 0.155.0 SCREENS (was)
                LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(0, -1, 1f); if (i > 0) cl.leftMargin = dp(a, 6); band.addView(ch, cl);      // 0.155.0 SCREENS
            }
            col.addView(band, lp(a, -1, -2, 16));
            // next run / the set
            LinearLayout nc = glass(a, 18, 14);
            // was: nc.addView(caps(a, "MOST USEFUL NEXT", TEAL));      // 0.151.1 ASK (was)
            ask1511 = new RunsAskUi.Box(a, p, TEAL); nc.addView(ask1511.cap);      // 0.151.1 ASK
            nextLine = t(a, "Working it out…", 14.5f, INK, 600); nc.addView(nextLine, lp(a, -1, -2, 6));
            nextWhy = t(a, "", 12, MUT, 400); nc.addView(nextWhy, lp(a, -1, -2, 3));
            nc.addView(ask1511.go, lp(a, -1, -2, 10));      // 0.151.1 ASK
            LinearLayout nb = hrow(a);
            // was: pickBtn = small("Pick it", false); pickBtn.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { Snap s = snap; if (s != null && s.pick != null && !s.pick.code.isEmpty() && fl == null) pick(s.pick.code); } });      // 0.151.1 ASK (was)
            final LinearLayout old1511 = new LinearLayout(a); old1511.setOrientation(LinearLayout.VERTICAL); old1511.setVisibility(View.GONE); pickBtn = small("Repeat a run", false); pickBtn.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { repeat1511(old1511); } });      // 0.151.1 ASK
            nb.addView(pickBtn, new LinearLayout.LayoutParams(-2, dp(a, 40)));
            setBtn = small("Do a set  ›", true); setBtn.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { startSet(); } });
            LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(-2, dp(a, 40)); sl.leftMargin = dp(a, 8); nb.addView(setBtn, sl);
            nc.addView(nb, lp(a, -1, -2, 10));
            nc.addView(old1511, new LinearLayout.LayoutParams(-1, -2));      // 0.151.1 ASK
            setBox = new LinearLayout(a); setBox.setOrientation(LinearLayout.VERTICAL); setBox.setVisibility(View.GONE);
            setLine = t(a, "", 12.5f, INK, 400); setBox.addView(setLine, lp(a, -1, -2, 10));
            setEnd = hrow(a);
            TextView skip = small("Skip this run", false); skip.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { if (fl != null || setRuns == null) return; setIdx++; if (setIdx >= setRuns.size()) setRuns = null; else pick(setNext()); refreshAll(); } });
            setEnd.addView(skip, new LinearLayout.LayoutParams(-2, dp(a, 40)));
            TextView end = small("End the set", false); end.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { setRuns = null; refreshAll(); } });
            LinearLayout.LayoutParams el = new LinearLayout.LayoutParams(-2, dp(a, 40)); el.leftMargin = dp(a, 8); setEnd.addView(end, el);
            setBox.addView(setEnd, lp(a, -1, -2, 8));
            nc.addView(setBox);
            col.addView(nc, lp(a, -1, -2, 12));
            // 0.151.0 COMPARE begin
            col.addView(RunsToDoPage.row(a, p), lp(a, -1, -2, 12));
            col.addView(RunUi.button(a, "Compare runs  ›", false, new Runnable() { @Override public void run() { LeadComparePage.open(a); } }), lp(a, -1, -2, 8));
            // 0.151.0 COMPARE end
            // 0.154.0 PADS begin
            LinearLayout gp = glass(a, 18, 14); gp.addView(t(a, LeadPads.TITLE, 15, INK, 600)); padLine = t(a, "", 12, TEAL, 500); gp.addView(padLine, lp(a, -1, -2, 4)); gp.addView(t(a, LeadPads.WHY, 11.5f, MUT, 400), lp(a, -1, -2, 3));
            gp.setContentDescription(LeadPads.TITLE + ". Double-tap to open."); gp.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { LeadPadsPage.open(p, a); } });
            gp.setBackground(round(a, HealthViews.alpha(TEAL, 0.07f), 18, HealthViews.alpha(TEAL, 0.5f))); col.addView(gp, lp(a, -1, -2, 12));
            // 0.154.0 PADS end
            // 0.136.0: the 4-device evening (the procedure)
            LinearLayout ev = glass(a, 18, 14); LinearLayout er = hrow(a);
            LinearLayout et = new LinearLayout(a); et.setOrientation(LinearLayout.VERTICAL);
            et.addView(t(a, LeadEvening.TITLE, 15, INK, 600));
            eveLine = t(a, "", 12, TEAL, 500); et.addView(eveLine, lp(a, -1, -2, 4));
            et.addView(t(a, "A, B, C and the H10: L1 seated, then the Bridge lying down (LBV3, LBV2, LBV3), step by step.", 11.5f, MUT, 400), lp(a, -1, -2, 3));
            er.addView(et, new LinearLayout.LayoutParams(0, -2, 1f));
            er.addView(t(a, "›", 24, BLUE, 400));
            ev.addView(er, new LinearLayout.LayoutParams(-1, -2));
            ev.setContentDescription(LeadEvening.TITLE + ". Double-tap to open.");
            ev.setVisibility(View.GONE);      // the fingertip procedure gave way to the gel-pad session; it stays in Earlier runs, results and Send again      // 0.154.0 PADS
            ev.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { LeadEveningPage.open(p, a); } });
            col.addView(ev, lp(a, -1, -2, 12));
            // the chips
            // 0.154.0 PADS begin
            col.addView(caps(a, "GEL PADS", TEAL), lp(a, -2, -2, 18));
            col.addView(chipRow(LeadPads.CODES), lp(a, -1, -2, 8));
            // 0.154.0 PADS end
            col.addView(caps(a, RunNeeds.groupHead(RunNeeds.HANDS), TEAL), lp(a, -2, -2, 18));
            col.addView(chipRow(LeadNext.HANDS), lp(a, -1, -2, 8));
            col.addView(caps(a, RunNeeds.groupHead(RunNeeds.WIRE), GOLD), lp(a, -2, -2, 14));
            col.addView(chipRow(WIRE_CHIPS), lp(a, -1, -2, 8));
            col.addView(caps(a, "LYING DOWN  ·  3 STRAPS + H10", HealthViews.ROSE), lp(a, -2, -2, 14));      // 0.136.0: the Bridge runs
            col.addView(chipRow(LeadNext.LB), lp(a, -1, -2, 8));
            // the run
            LinearLayout rc = glass(a, 22, 16);
            moveBox = new LinearLayout(a); moveBox.setOrientation(LinearLayout.VERTICAL); moveBox.setVisibility(View.GONE); moveBox.setBackground(round(a, HealthViews.alpha(GOLD, 0.10f), 14, HealthViews.alpha(GOLD, 0.45f))); moveBox.setPadding(dp(a, 12), dp(a, 10), dp(a, 12), dp(a, 10));
            moveHead = caps(a, "MOVE THE STRAPS", GOLD); moveBox.addView(moveHead);
            moveText = t(a, "", 13.5f, INK, 500); moveBox.addView(moveText, lp(a, -1, -2, 6));
            rc.addView(moveBox, new LinearLayout.LayoutParams(-1, -2));
            LinearLayout tr = hrow(a);
            runCode = t(a, "", 17, INK, 600); tr.addView(runCode);
            runTitle = t(a, "", 15.5f, INK, 400); LinearLayout.LayoutParams rt = new LinearLayout.LayoutParams(0, -2, 1f); rt.leftMargin = dp(a, 10); tr.addView(runTitle, rt);
            runBadge = t(a, "", 12, TEAL, 600); runBadge.setPadding(dp(a, 10), dp(a, 5), dp(a, 10), dp(a, 5)); tr.addView(runBadge);
            LinearLayout.LayoutParams trl = lp(a, -1, -2, 10); rc.addView(tr, trl);
            runWhy = t(a, "", 12.5f, MUT, 400); rc.addView(runWhy, lp(a, -1, -2, 6));
            runNeed = t(a, "", 12, TEAL, 600); rc.addView(runNeed, lp(a, -1, -2, 6));
            diagRow = hrow(a); diagRow.setGravity(Gravity.TOP);
            body = new LeadDiagram(a, true); clasp = new LeadDiagram(a, false);
            diagRow.addView(body, new LinearLayout.LayoutParams(0, dp(a, 196), 0.345f));
            LinearLayout.LayoutParams cpl = new LinearLayout.LayoutParams(0, dp(a, 196), 0.655f); cpl.leftMargin = dp(a, 8); diagRow.addView(clasp, cpl);
            rc.addView(diagRow, lp(a, -1, -2, 12));
            padView = new LeadPadsView(a); padView.setVisibility(View.GONE); rc.addView(padView, lp(a, -1, LeadPadsView.heightFor(a.getResources().getDisplayMetrics().widthPixels - dp(a, 68)), 12));      // 0.154.0 PADS
            posture = t(a, "", 11.5f, MUT, 400); rc.addView(posture, lp(a, -1, -2, 8));
            sitBox = new LinearLayout(a); sitBox.setOrientation(LinearLayout.VERTICAL); rc.addView(sitBox, lp(a, -1, -2, 12));
            rc.addView(caps(a, "STRAPS  ·  LIVE CONTACT FROM EACH COPY", MUT), lp(a, -2, -2, 14));
            contactHead = t(a, "", 12.5f, INK, 500); rc.addView(contactHead, lp(a, -1, -2, 6));
            line151 = t(a, "", 13.5f, GOLD, 600); line151.setVisibility(View.GONE); rc.addView(line151, lp(a, -1, -2, 6));      // 0.151.0 RUNCHECK
            rowsBox = new LinearLayout(a); rowsBox.setOrientation(LinearLayout.VERTICAL); rc.addView(rowsBox, lp(a, -1, -2, 4));
            howBtn = t(a, "How to sit, in full  ▾", 12.5f, BLUE, 500); howBtn.setPadding(0, dp(a, 12), 0, dp(a, 4));
            howText = t(a, "", 12, MUT, 400); howText.setVisibility(View.GONE);
            howBtn.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { boolean o = howText.getVisibility() == View.VISIBLE; howText.setVisibility(o ? View.GONE : View.VISIBLE); howBtn.setText(o ? "How to sit, in full  ▾" : "How to sit, in full  ▴"); } });
            rc.addView(howBtn); rc.addView(howText, lp(a, -1, -2, 4));
            col.addView(rc, lp(a, -1, -2, 14));
            // the spoken cues
            LinearLayout cc = glass(a, 22, 16);
            LinearLayout vr = hrow(a);
            LinearLayout vt = new LinearLayout(a); vt.setOrientation(LinearLayout.VERTICAL);
            vt.addView(t(a, "Spoken cues", 14, INK, 500));
            vt.addView(t(a, "The countdown, “contact on B”, “one minute”, “done, keep still”, “run complete”, a posture that fails its check at seconds 16 to 26 and, in a set, where the straps go next.", 11.5f, MUT, 400), lp(a, -1, -2, 3));
            vr.addView(vt, new LinearLayout.LayoutParams(0, -2, 1f));
            voicePill = t(a, "", 13, DARK, 600); voicePill.setGravity(Gravity.CENTER); voicePill.setPadding(dp(a, 16), dp(a, 8), dp(a, 16), dp(a, 8));
            voicePill.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { boolean on = !voiceOn(a); a.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(K_VOICE, on).apply(); paintVoice(); if (on) p.speak("Spoken cues on.", true); } });
            LinearLayout.LayoutParams vpl = new LinearLayout.LayoutParams(-2, dp(a, 40)); vpl.leftMargin = dp(a, 10); vr.addView(voicePill, vpl);
            cc.addView(vr);
            col.addView(cc, lp(a, -1, -2, 14));
            // earlier runs
            TextView older = t(a, "Earlier runs, results and Send again  ›", 13.5f, BLUE, 500); older.setPadding(dp(a, 4), dp(a, 16), dp(a, 4), dp(a, 8));
            older.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { try { if (!p.isRunning()) LeadSheet.openMenu(p, a); } catch (Throwable ignored) { } } });
            col.addView(older);
            col.addView(t(a, "Research display from wrist straps, not a 12-lead ECG and not a diagnosis.", 11, MUT, 400), lp(a, -1, -2, 6));
        }

        private TextView small(String s, boolean strong) {
            TextView x = t(a, s, 13, strong ? DARK : INK, 600); x.setGravity(Gravity.CENTER); x.setPadding(dp(a, 16), 0, dp(a, 16), 0);
            x.setBackground(round(a, strong ? TEAL : 0x14FFFFFF, 20, 0)); return x;
        }

        private View chipRow(String[] codes) {
            HorizontalScrollView hs = new HorizontalScrollView(a); hs.setHorizontalScrollBarEnabled(false);
            LinearLayout r = hrow(a);
            for (final String k : codes) {
                TextView c = t(a, "12".equals(k) ? "12-lead" : !TriGo.pair(k).isEmpty() ? "L12 " + TriGo.pair(k).replace("+", "·") : k, 14.5f, INK, 500);
                c.setGravity(Gravity.CENTER); c.setPadding(dp(a, 16), 0, dp(a, 16), 0); c.setMinWidth(dp(a, 48));
                c.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { if (fl == null) pick(k); else a.toast("A run is on: its page stays on it until it ends."); } });
                LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(-2, dp(a, 44)); l.rightMargin = dp(a, 8);
                r.addView(c, l); chips.put(k, c);
            }
            hs.addView(r);
            return hs;
        }

        private View bar() {
            LinearLayout b = new LinearLayout(a); b.setOrientation(LinearLayout.VERTICAL);
            b.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[] { 0x0007090C, 0xF007090C, 0xFF07090C })); b.setPadding(dp(a, 18), dp(a, 26), dp(a, 18), dp(a, 16));
            startBtn = t(a, "Start", 17, DARK, 600); startBtn.setGravity(Gravity.CENTER); startBtn.setBackground(round(a, GOLD, 29, 0));
            startBtn.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { startTap(); } });
            b.addView(startBtn, new LinearLayout.LayoutParams(-1, dp(a, 58)));
            startSub = t(a, "", 11.5f, MUT, 400); startSub.setGravity(Gravity.CENTER); b.addView(startSub, lp(a, -1, -2, 8));
            return b;
        }

        void pick(String k) { code = k; rowsFor = ""; refreshAll(); }
        // 0.151.1 ASK begin
        /** 'Repeat a run': the old rule's order (never done, a problem last time, done longest ago), the first five; a tap picks the run on this page. */
        private void repeat1511(final LinearLayout box) {
            if (box.getVisibility() == View.VISIBLE) { box.setVisibility(View.GONE); return; }
            Snap s = snap; box.removeAllViews(); long now = System.currentTimeMillis(); TimeZone tz = TimeZone.getDefault(); if (s == null || s.sums == null) { a.toast("The runs are still being read."); return; }
            List<LeadNext.Pick> l = LeadNext.order(s.sums, now, tz, LeadNext.limbToday(s.sums, now, tz), null);
            for (int i = 0; i < l.size() && i < 5; i++) {
                final LeadNext.Pick k = l.get(i); LinearLayout r = new LinearLayout(a); r.setOrientation(LinearLayout.VERTICAL); r.setGravity(Gravity.CENTER_VERTICAL); r.setMinimumHeight(dp(a, 52));
                r.addView(t(a, LeadNext.shortCode(k.code) + "  ·  " + LeadNext.title(k.code), 13.5f, INK, 500)); r.addView(t(a, k.why, 12, MUT, 400), lp(a, -1, -2, 3));
                r.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { if (fl != null) { a.toast("A run is on: its page stays on it until it ends."); return; } box.setVisibility(View.GONE); pick(k.code); a.toast(LeadNext.shortCode(k.code) + " is picked below."); } });
                box.addView(r, lp(a, -1, -2, 6));
            }
            box.setVisibility(View.VISIBLE);
        }
        // 0.151.1 ASK end

        private void startSet() {
            Snap s = snap;
            if (fl != null) { a.toast("A run is on: start the set when it has ended."); return; }
            if (s == null || s.set.isEmpty()) { a.toast("No hands-only run to put in a set."); return; }
            setRuns = new ArrayList<>(s.set); setIdx = 0; setPrev = ""; placeSpokenIdx = 0;
            pick(setRuns.get(0));
            if (voiceOn(a)) p.speak("A set of " + setRuns.size() + " runs. First, " + spoken(setRuns.get(0)) + ". " + LeadPlace.movesSpoken("", setRuns.get(0)).replace("Next, " + TriGo.base(setRuns.get(0)) + ". ", ""), true);
        }

        private void startTap() {
            Flight f = fl;
            if (f != null && f.phase == ARMED) { a.cancelAutoCountdown(); return; }      // the same cancel as a tap on the countdown pill
            if (f != null && f.phase >= RUN) { a.toast("The run records: it stops by itself."); return; }
            if (p.isRunning()) { a.toast("A reading is running. It must end before a run starts."); return; }
            if ("12".equals(code)) { try { a.startActivity(new Intent(a, TwelveLeadActivity.class)); } catch (Throwable e) { a.toast("Could not open the 12-lead session."); } return; }
            if (TriGo.uses(code, me(a)) && !a.isConnected()) { a.toast("Strap " + me(a) + " is not linked yet: wait until it says Linked, then Start."); return; }
            Flight n = new Flight(); n.code = code; n.tapMs = System.currentTimeMillis(); n.a = new WeakReference<>(a); n.p = new WeakReference<>(p);
            fl = n;
            p.leadStart(code);      // the cuff question once here (when due), then TRI-GO with the run, as from the Lab or the old sheet; L6 asks its chest site first
            schedule(300L);
        }

        void paintVoice() { boolean on = voiceOn(a); voicePill.setText(on ? "On" : "Off"); voicePill.setBackground(round(a, on ? TEAL : 0x24FFFFFF, 20, 0)); voicePill.setTextColor(on ? DARK : INK); voicePill.setContentDescription("Spoken cues " + (on ? "on" : "off") + ". Double-tap to switch."); }

        /** Everything that depends on the picked run or the snapshot. */
        void refreshAll() {
            try {
                Snap s = snap;
                String sn = setNext();
                // was: if (s != null && s.pick != null && !s.pick.code.isEmpty()) { nextLine.setText(LeadNext.shortCode(s.pick.code) + "  ·  " + LeadNext.title(s.pick.code)); nextWhy.setText(s.pick.why); }      // 0.151.1 ASK (was)
                ask1511.paint(false, nextLine, nextWhy);      // 0.151.1 ASK
                // was: else if (s != null) { nextLine.setText("Pick a run below"); nextWhy.setText(""); }      // 0.151.1 ASK (was)
                pickBtn.setContentDescription("Repeat a run. Double-tap to open or close the list.");      // 0.151.1 ASK
                setBtn.setText(s == null || s.set.isEmpty() ? "Do a set  ›" : "Do a set (" + s.set.size() + ")  ›");
                if (setRuns != null) {
                    StringBuilder sb = new StringBuilder("YOUR SET  ·  ");
                    for (int i = 0; i < setRuns.size(); i++) sb.append(i == 0 ? "" : "  ").append(LeadNext.shortCode(setRuns.get(i))).append(i < setIdx ? " ✓" : i == setIdx ? " ←" : "");
                    setLine.setText(sb.toString()); setBox.setVisibility(View.VISIBLE);
                } else setBox.setVisibility(View.GONE);
                for (Map.Entry<String, TextView> e : chips.entrySet()) {
                    boolean on = e.getKey().equals(code);
                    boolean done = s != null && s.sums != null && s.sums.containsKey(LeadNext.keyOf(e.getKey()));
                    e.getValue().setBackground(round(a, on ? INK : 0x0DFFFFFF, 22, on ? 0 : 0x1AFFFFFF));
                    e.getValue().setTextColor(on ? DARK : done ? INK : MUT);
                    e.getValue().setContentDescription("Run " + e.getKey() + (done ? ", done before" : ", never done") + (on ? ", picked" : ""));
                }
                boolean twelve = "12".equals(code);
                String b = TriGo.base(code);
                runCode.setText(twelve ? "12" : LeadNext.shortCode(code));
                runTitle.setText(twelve ? LeadText.menuTitle("12") : LeadNext.title(code));
                RunNeeds.Need need = RunNeeds.of(code);
                runBadge.setText(need.label.replace("Needs a ", "").replace("wire + foil", "Wire + foil")); int bc = need.kind == RunNeeds.HANDS ? TEAL : GOLD;
                runBadge.setTextColor(bc); runBadge.setBackground(round(a, HealthViews.alpha(bc, 0.10f), 14, HealthViews.alpha(bc, 0.5f)));
                String why = LeadText.menuWhy(twelve ? "12" : b); if (why.isEmpty()) why = whyOf(b);
                // was: if (TriGo.isBridgeRun(code) && s != null) why = why + "\n" + LeadNext.lbHint(s.lbTonight);      // 0.136.0: the evening's next run      // 0.154.0 PADS (was)
                if (TriGo.isBridgeRun(code) && !LeadPads.is(code) && s != null) why = why + "\n" + LeadNext.lbHint(s.lbTonight);      // 0.136.0: the evening's next run      // 0.154.0 PADS
                runWhy.setText(why);
                if (fl == null && !twelve && RunsAsk.enough(code)) runWhy.setText(RunsAsk.enoughLine(code) + "\n" + why);      // 0.151.1 ASK
                if (eveLine != null) eveLine.setText(LeadEveningPage.progress(a));
                if (padLine != null) padLine.setText(LeadPadsPage.progress(a));      // 0.154.0 PADS
                runNeed.setText(need.need.isEmpty() ? "" : "you need: " + need.need); runNeed.setTextColor(bc);
                // was: diagRow.setVisibility(twelve ? View.GONE : View.VISIBLE);      // 0.154.0 PADS (was)
                diagRow.setVisibility(twelve || LeadPads.is(code) ? View.GONE : View.VISIBLE);      // 0.154.0 PADS
                body.setRun(twelve ? "" : code); clasp.setRun(twelve ? "" : code);
                if (padView != null) { padView.setVisibility(LeadPads.chest(code) ? View.VISIBLE : View.GONE); if (LeadPads.chest(code)) padView.setRun(code); }      // 0.154.0 PADS
                LeadPlace.Plan plan = LeadPlace.of(code);
                posture.setText(twelve ? "Seven runs with a chest strap at V1 to V6, in their own screen, with cuff readings before and after." : "R right fingertip  ·  L left fingertip  ·  hatched: " + (plan.towel ? "towel" : "cloth"));
                // was: if (LeadPads.is(code)) posture.setText(LeadPads.chest(code) ? "White boxes are gel pads. " + LeadPads.HANDS_OFF + "." : "One pad, on the back of the left forearm.");      // 0.154.0 PADS      // 0.155.0 CHEST3 (was)
                if (LeadPads.is(code)) posture.setText(LeadPads.handsOff(code) ? "White boxes are gel pads. " + LeadPads.HANDS_OFF + "." : "One pad, on the back of the left forearm.");      // 0.154.0 PADS      // 0.155.0 CHEST3
                howText.setText(twelve ? "" : TriGo.runHow(code)); howBtn.setVisibility(twelve ? View.GONE : View.VISIBLE);
                if (!code.equals(rowsFor)) {
                    buildRows(); rowsFor = code;
                    sitBox.removeAllViews();      // the protocol posture as a checklist (POSTURE's report): before the Start, not a gate
                    List<String> items = LeadPlace.checklist(twelve ? "" : code);      // 0.136.0: a Bridge run's checklist is headed LIE LIKE THIS
                    if (!items.isEmpty()) { sitBox.addView(caps(a, plan.posture == LeadPlace.SUPINE ? "LIE LIKE THIS" : "SIT LIKE THIS", TEAL)); for (String it : items) sitBox.addView(t(a, "•  " + it, 12.5f, INK, 400), lp(a, -1, -2, 6)); sitBox.addView(t(a, POSTURE_NOTE, 11.5f, MUT, 400), lp(a, -1, -2, 8)); }      // REV123: the posture check is an estimate
                }
                boolean setHere = !sn.isEmpty() && sn.equals(code);
                if (setHere) {
                    List<String> mv = LeadPlace.moves(setPrev, code);
                    String pos = "RUN " + Math.min(setRuns.size(), setIdx + 1) + " OF " + setRuns.size();
                    moveHead.setText(setPrev.isEmpty() ? "PUT THE STRAPS ON  ·  " + pos : "MOVE THE STRAPS  ·  " + pos);
                    String fg = LeadText.fingersLine(code, TriGo.straps(code));
                    moveText.setText(String.join("\n", mv) + (fg.isEmpty() ? "" : "\n" + fg));
                    moveBox.setVisibility(View.VISIBLE);
                } else moveBox.setVisibility(View.GONE);
                paintVoice();
                update();
            } catch (Throwable e) { try { p.fail("lead runs page", e); } catch (Throwable ignored) { } }
        }

        /** One row per strap of the picked run: strap, lead, site, what touches its clasp (LeadPlace), and under it its state: before the start the copy's state, from the start its live contact. */
        private void buildRows() {
            rowsBox.removeAllViews(); rowView.clear(); rowPost.clear();
            if ("12".equals(code)) return;
            boolean first = true;
            for (String[] r : LeadPlace.rows(code)) {
                if (!first) { View line = new View(a); line.setBackgroundColor(0x0FFFFFFF); rowsBox.addView(line, new LinearLayout.LayoutParams(-1, Math.max(1, dp(a, 1)))); }
                first = false;
                LinearLayout row = hrow(a); row.setGravity(Gravity.TOP); row.setPadding(0, dp(a, 10), 0, dp(a, 10));
                row.addView(badge(a, r[0], 26), new LinearLayout.LayoutParams(dp(a, 26), dp(a, 26)));
                LinearLayout mid = new LinearLayout(a); mid.setOrientation(LinearLayout.VERTICAL);
                LinearLayout l1 = hrow(a);
                l1.addView(t(a, r[1], 13, MUT, 400), new LinearLayout.LayoutParams(dp(a, 64), -2));
                l1.addView(t(a, r[2], 13, INK, 400), new LinearLayout.LayoutParams(0, -2, 1f));
                TextView tc = t(a, r[3], 13, r[3].startsWith("LEFT") ? ROSE : INK, 600); tc.setGravity(Gravity.END);
                LinearLayout.LayoutParams tcl = new LinearLayout.LayoutParams(0, -2, 1f); tcl.leftMargin = dp(a, 6); l1.addView(tc, tcl);
                mid.addView(l1, new LinearLayout.LayoutParams(-1, -2));
                LinearLayout l2 = hrow(a); l2.setGravity(Gravity.TOP);
                TextView word = t(a, "", 13, GOLD, 600); l2.addView(word, new LinearLayout.LayoutParams(-2, -2));
                TextView md = t(a, "", 11.5f, MUT, 400); LinearLayout.LayoutParams ml = new LinearLayout.LayoutParams(0, -2, 1f); ml.leftMargin = dp(a, 8); l2.addView(md, ml);
                mid.addView(l2, lp(a, -1, -2, 5));
                LinearLayout l3 = hrow(a); l3.setGravity(Gravity.TOP); l3.setVisibility(View.GONE);      // the posture row: hidden while PostureCheck has no expectation for this run and strap
                TextView pw = t(a, "", 12.5f, GOLD, 600); l3.addView(pw, new LinearLayout.LayoutParams(-2, -2));
                TextView pd = t(a, "", 11.5f, MUT, 400); LinearLayout.LayoutParams pdl = new LinearLayout.LayoutParams(0, -2, 1f); pdl.leftMargin = dp(a, 8); l3.addView(pd, pdl);
                mid.addView(l3, lp(a, -1, -2, 4));
                rowPost.put(r[0], new View[] { l3, pw, pd });
                LinearLayout.LayoutParams mpl = new LinearLayout.LayoutParams(0, -2, 1f); mpl.leftMargin = dp(a, 10); row.addView(mid, mpl);
                rowsBox.addView(row);
                rowView.put(r[0], new TextView[] { word, md });
            }
        }

        /** Once a second: the copy band, the contact rows, the Start bar. Memory only. */
        void update() {
            try {
                long now = System.currentTimeMillis();
                // was: for (int i = 0; i < 3; i++) { String[] r = readyOf(a, TriGo.LETTERS[i]); cw[i].setText(r[0]); cw[i].setTextColor("1".equals(r[2]) ? INK : GOLD); cd[i].setText(r[1]); }      // 0.155.0 SCREENS (was)
                for (int i = 0; i < 3; i++) { String[] r = readyOf(a, TriGo.LETTERS[i]); fitWord(cw[i], r[0]); cw[i].setTextColor("1".equals(r[2]) ? INK : GOLD); cd[i].setText(r[1]); }      // 0.155.0 SCREENS
                Flight f = fl; boolean mine = f != null && (f.phase >= ARMED ? matches(code, f.run) : f.code.equals(code));
                // 0.151.0 RUNCHECK begin
                String l151 = f == null || !mine || f.phase < ARMED ? "" : RunCheckLog.pageLine(a, f.phase == ARMED, f.triAt);
                line151.setText(l151); line151.setVisibility(l151.isEmpty() ? View.GONE : View.VISIBLE);
                // 0.151.0 RUNCHECK end
                boolean flying = f != null && mine && f.phase >= ARMED;      // while its run is armed or records, the page keeps to the pictures and the rows
                runWhy.setVisibility(flying ? View.GONE : View.VISIBLE); sitBox.setVisibility(flying || sitBox.getChildCount() == 0 ? View.GONE : View.VISIBLE); runNeed.setVisibility(flying || runNeed.getText().length() == 0 ? View.GONE : View.VISIBLE);
                if (flying) moveBox.setVisibility(View.GONE);      // the moves were shown (and spoken) before the Start
                String straps = TriGo.straps("12".equals(code) ? "" : code);
                if (f != null && mine && f.phase == ARMED) {
                    long left = Math.max(0L, f.triAt - now);
                    // was: contactHead.setText(TriGo.names(f.letters) + " start by themselves at " + TriGo.clock(f.triAt, TimeZone.getDefault()) + "  ·  in " + (left + 999L) / 1000L + " s\nHands on the clasps now. Live contact shows from the start: no strap sends ECG before it.");      // 0.154.0 PADS (was)
                    // was: contactHead.setText(TriGo.names(f.letters) + " start by themselves at " + TriGo.clock(f.triAt, TimeZone.getDefault()) + "  ·  in " + (left + 999L) / 1000L + " s\n" + (LeadPads.chest(f.run) ? LeadPads.HANDS_OFF + "." : "Hands on the clasps now.") + " Live contact shows from the start: no strap sends ECG before it.");      // 0.154.0 PADS      // 0.155.0 CHEST3 (was)
                    contactHead.setText(TriGo.names(f.letters) + " start by themselves at " + TriGo.clock(f.triAt, TimeZone.getDefault()) + "  ·  in " + (left + 999L) / 1000L + " s\n" + (LeadPads.handsOff(f.run) ? LeadPads.HANDS_OFF + "." : "Hands on the clasps now.") + " Live contact shows from the start: no strap sends ECG before it.");      // 0.154.0 PADS      // 0.155.0 CHEST3
                    contactHead.setTextColor(GOLD);
                    startBtn.setText("Cancel the start (" + (left + 999L) / 1000L + " s)"); startBtn.setBackground(round(a, 0x24FFFFFF, 29, 0)); startBtn.setTextColor(INK);
                    startSub.setText("A tap on the countdown pill also cancels. B and C hear it and put their settings back.");
                    for (String l : rowView.keySet()) { paintRow(l, LeadLive.WAITING, "waiting for the start", ready(l)); paintPosture(l, f.run, now - f.triAt, null, false); }
                } else if (f != null && mine && f.phase >= RUN) {
                    boolean done = f.phase == DONE;
                    // was: contactHead.setText(done ? "Run complete: the result opens by itself when every packet is in (and the Full pulls are made)." : "Recording: each strap stops by itself at " + TriGo.lenText(TriGo.STOP_S) + " of contact (4 minutes at most).");      // 0.155.0 CHEST3 (was)
                    contactHead.setText(done ? "Run complete: the result opens by itself when every packet is in (and the Full pulls are made)." : LeadClip.is(f.run) ? (LeadClip.TEST.equals(f.run) ? "Recording the test, one minute. The voice says when to lift the clip and when to put it back." : "Recording. The voice says where the clip goes. It stops by itself after about 10 minutes.") : "Recording: each strap stops by itself at " + TriGo.lenText(TriGo.STOP_S) + " of contact (4 minutes at most).");      // 0.155.0 CHEST3
                    contactHead.setTextColor(done ? TEAL : INK);
                    for (String l : rowView.keySet()) { LeadLive.Row r = f.rows.get(l); if (r != null) paintRow(l, r.state, LeadLive.word(r.state), LeadLive.detail(r)); paintPosture(l, f.run, now - f.triAt, f.post.get(l), r != null && r.state == LeadLive.OLD); }
                    // was: if (done && !f.postFail.isEmpty()) { contactHead.setText("Posture check failed: " + f.postFail + ". The run's notes say so; run it again when the posture is right."); contactHead.setTextColor(ROSE); }      // 0.151.0 TILTWORD (was)
                    if (done && !f.postFail.isEmpty()) { contactHead.setText("Look at the posture: " + f.postFail + ". Run it again when it is right, or go on and compare with care."); contactHead.setTextColor(ROSE); }      // 0.151.0 TILTWORD
                    if (done && !f.tilt151.isEmpty()) { contactHead.setText(f.tilt151); contactHead.setTextColor(GOLD); }      // 0.151.0 TILTWORD
                    // was: startBtn.setText(done ? (f.postFail.isEmpty() ? "Run complete" : "Run complete: posture failed") : "Recording…"); startBtn.setBackground(round(a, 0x24FFFFFF, 29, 0)); startBtn.setTextColor(INK);      // 0.151.0 TILTWORD (was)
                    startBtn.setText(done ? (f.postFail.isEmpty() ? "Run complete" : "Run complete: look at the posture") : "Recording…"); startBtn.setBackground(round(a, 0x24FFFFFF, 29, 0)); startBtn.setTextColor(INK);      // 0.151.0 TILTWORD
                    // was: startSub.setText(done ? "Next: see MOST USEFUL NEXT above." : "Hands still. The page speaks when contact comes or goes.");      // 0.151.1 ASK (was)
                    startSub.setText(done ? "What is next stands at the top of this page." : "Hands still. The page speaks when contact comes or goes.");      // 0.151.1 ASK
                } else {
                    boolean twelve = "12".equals(code);
                    boolean again = !twelve && code.equals(lastFailRun) && !lastFail.isEmpty();
                    // was: contactHead.setText(twelve ? "The 12-lead session has its own screen." : again ? "Last time the posture check failed: " + lastFail + ". Start runs it again." : "Before the start: each copy's strap. Live contact (lead-on and beats) shows from the shared start.");      // 0.151.0 TILTWORD (was)
                    contactHead.setText(twelve ? "The 12-lead session has its own screen." : again ? "Last time: " + lastFail + ". Start runs it again." : "Before the start: each copy's strap. Live contact (lead-on and beats) shows from the shared start.");      // 0.151.0 TILTWORD
                    // was: contactHead.setTextColor(again ? ROSE : INK);      // 0.151.0 TILTWORD (was)
                    contactHead.setTextColor(again ? GOLD : INK);      // 0.151.0 TILTWORD
                    for (String l : rowView.keySet()) { String[] r = readyOf(a, l); paintRow(l, "1".equals(r[2]) ? LeadLive.CONTACT : LeadLive.WAITING, r[0], r[1]); paintPosture(l, code, 0L, null, false); }
                    String sn = setNext();
                    startBtn.setText(twelve ? "Open the 12-lead session" : "Start " + LeadNext.shortCode(code) + " on " + TriGo.names(straps) + (sn.equals(code) ? "  (" + (setIdx + 1) + " of " + setRuns.size() + ")" : ""));
                    startBtn.setBackground(round(a, GOLD, 29, 0)); startBtn.setTextColor(DARK);
                    // was: startSub.setText(twelve ? "Chest runs V1 to V6 with cuff readings before and after." : "The cuff question comes once, here in A. Then 30 s to sit: " + TriGo.lenText(TriGo.STOP_S) + " of contact each; " + TriGo.names(TriGo.without(straps, me(a))) + (TriGo.without(straps, me(a)).length() == 1 ? " starts" : " start") + " and stop by themselves.");      // 0.155.0 CHEST3 (was)
                    startSub.setText(twelve ? "Chest runs V1 to V6 with cuff readings before and after." : LeadClip.is(code) ? "Start it from the gel-pad session: the steps are there." : "The cuff question comes once, here in A. Then 30 s to sit: " + TriGo.lenText(TriGo.STOP_S) + " of contact each; " + TriGo.names(TriGo.without(straps, me(a))) + (TriGo.without(straps, me(a)).length() == 1 ? " starts" : " start") + " and stop by themselves.");      // 0.155.0 CHEST3
                }
            } catch (Throwable ignored) { }
        }
        private void paintPosture(String l, String run, long el, double[] pp, boolean old) {
            View[] v = rowPost.get(l); if (v == null) return;
            String[] p = LeadLive.postureRow(run, l, el, pp == null ? PostureCheck.PENDING : (int) pp[0], pp == null ? Double.NaN : pp[1], pp == null ? Double.NaN : pp[2], old);
            v[0].setVisibility(p == null ? View.GONE : View.VISIBLE);
            if (p == null) return;
            ((TextView) v[1]).setText(p[0]); ((TextView) v[1]).setTextColor("0".equals(p[2]) ? HealthViews.GREEN : "3".equals(p[2]) ? ROSE : GOLD);
            if (pp != null && (int) pp[0] == PostureCheck.TILT) ((TextView) v[1]).setTextColor(GOLD);      // 0.151.0 TILTWORD: a tilt is a note, not a fault
            ((TextView) v[2]).setText(p[1]);
        }
        private String ready(String l) { String[] r = readyOf(a, l); return r[0] + (r[1].isEmpty() ? "" : " · " + r[1]); }
        private void paintRow(String l, int state, String word, String detail) {
            TextView[] v = rowView.get(l); if (v == null) return;
            v[0].setText(word);
            v[0].setTextColor(state == LeadLive.CONTACT || state == LeadLive.DONE ? HealthViews.GREEN : state == LeadLive.POOR || state == LeadLive.DROPPED || state == LeadLive.OFF ? ROSE : GOLD);
            v[1].setText(detail == null ? "" : detail);
        }
    }
}
