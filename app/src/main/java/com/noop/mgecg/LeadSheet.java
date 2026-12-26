package com.noop.mgecg;

// FILE VERSION 0.154.0 (24 Dec 2026): (PADS) the result card of the gel-pad runs, with the way back to the session.
import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.drawable.ColorDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;
import java.lang.ref.WeakReference;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

// FILE VERSION 0.153.0 (24 Dec 2026): (BELT) the text names the new place of the H10 START: the Chest belt row on Today.
// FILE VERSION 0.151.1 (23 Dec 2026): (ASK) the result card's NEXT RUN names the run that is missing (RunsAsk), not the old rule's pick.
// FILE VERSION 0.151.0 (23 Dec 2026): (RUNCHECK, TILTWORD) the result card says how the run compares with the one before it (RunCheckLog.ofKey) and offers a repeat when a strap moved or something was missing; a Bridge card's posture word no longer says failed (RunsToDo.postureShown; the notes keep passed / failed / not_checked).
// FILE VERSION 0.150.0 (22 Dec 2026): (X3) YOUR EARLIER <run> RUNS opens with his own spread band (LeadHistory.band / bandLine over his 20 newest earlier runs of the code; median +- 2 SD of the axis, T axis and QRS-T angle; at least 8 runs) and whether this run lies inside it; each row adds its T axis and angle (LeadHistory.rowHead). (X5) load() puts the sex set in the app (HrProfile.male) into SixWave.SEX for the QRS-T angle's reference words. Display only.
// FILE VERSION 0.144.0 (17 Dec 2026): (COMBINED) COMBINED ECG on a lead run's result card (copy A only; his words 17 Dec 17:52 'When I take an ECG reading with multiple devices, provide a combined amalgamated ECG waveform graph'): load() hands every strap with 10 or more clean beats (its beat times and windows, its lead from SixLead.leadOf, the Bridge's own lead names) and, when the H10 match worked, the H10 rows on the anchor's clock to LeadCombined (combinedInto, worker thread); drawCombined shows the stacked graph (every device on one clock, 5 s with the same two buttons as the H10 strip), the combined trace (and lead II derived when a lead-I and a lead-III strap ran), the averaged beats and the lines; log LEAD_COMBINED once per result. Section hidden with fewer than two such straps. Display only: nothing stored. Every other part of the card is unchanged.
// FILE VERSION 0.143.0 (16 Dec 2026): STRAPS WITH THE H10 on a lead run's result card (copy A only; six-lead joins and Bridge runs): load() cuts copy A's H10 rows of the run window (H10Slice) and lays the
//   straps on them (LeadH10: anchor = SixLead's anchor packet / the Bridge's strap A; lanes through each packet's clock offset against the anchor); drawH10 shows the overlay and the 5 s strip (LeadH10View),
//   the lines and the note; log LEAD_H10 once per result. Every other part of the card is unchanged.
//   Review 1 (16 Dec): the strip's lanes sign-corrected (a strap recorded as minus a lead is drawn as the lead its label names), the chest packet labelled 'V-LA raw'; the slice's own buffer passed to
//   LeadH10 (no copy); no lead layout = the default 200 / 576 for the H10's median beat and no strap curve; the overlay's zero names the anchor strap and lead; ScaleSetting.tag() on the lines and the strap
//   scale bars; the strip counts from the run start.
// FILE VERSION 0.136.0 (12 Dec 2026, part L): the Bridge runs LBV1 .. LBV6: their own result card (LeadBridge: the six limb leads from A + C only through SixLead.join, B's raw beat labelled "V<k> minus RA,
//   not Wilson", B's beats against A's, clean beats and posture per strap, the H10 line from H10Control.status, the lbscore.py line; log LEAD_BRIDGE), NEXT TONIGHT (LeadNext.lbHint) with a way back to the
//   4-device evening in place of NEXT RUN; titles name the chest site; the sheet gets the row "4-device evening (procedure)" (copy A opens it, B and C say it runs in copy A). Every older card is unchanged.
//   Review L: the waiting card of an LB run says it needs 0.136.0 in every copy (LB_NEW_RUN_NOTE); the card's H10 line is copy A's note lead_h10_status from the run's start when there is one, else the status
//   now (LeadBridge.h10Line); B / C posture from the home copy's note lead_posture_straps when their live message is gone; the LB card of the sheet says "How to lie".
// FILE VERSION 0.123.0 (7 Dec 2026, LEADUX): the pill opens the Lead runs page in copy A (LeadPage; B and C keep this sheet); the result card, once every packet of the run is in, ends with NEXT RUN
// (LeadNext: the most useful next run and why, or the set's next run) and a button to the page. Every result, line, log and panel is unchanged.
// FILE VERSION 0.119.0 (6 Dec 2026): hands-only runs L9 to L12 and what every run needs. The sheet groups its runs by RunNeeds (HANDS ONLY first, then NEEDS A WIRE + FOIL) and every run card carries its badge
// and what to have ready. Result cards: L9 (Goldberger aVF: w, the fit, C's gains, aVF against I / 2 + III, four aligned panels; log LEAD_GOLDBERGER), L10 (the floor: noise bands per strap, the ECG left on B and C
// averaged on A's beats, B + C, the hand's share; A's beat and the floor averages on their own scale; log LEAD_FLOOR), L11 (the L8 gain match card as it is, plus the noise against the newest L8 run and the long-reading
// tip; log LEAD_ARMS), L12 (Wilson chest leads from B, C, A's lead I and lead III of the newest L1 / L7 / L9 run of the day; log LEAD_CHEST). A floor packet's row says it has no lead; the contact-quality card leaves floor
// packets out. While a new run's card waits for a strap it says every copy needs 0.119.0. Every older run's card is unchanged.
// FILE VERSION 0.114.0 (5 Dec 2026): runs L7 (closure, no wires) and L8 (gain match, three straps on lead I). L7 uses the L5 closure card as it is (closure residual, gain ratios, strap gains kept); L8 shows the gain
// match (SixLead.sameLead, LeadText.sameLines: R per strap, B/A and C/A by least squares over the QRS and by the R peaks, beat-to-beat spread, the 2 % line, every microvolt line with ScaleSetting.tag(); log LEAD_GAINMATCH).
// L8 ratios are shown only, not stored (strap_gains.txt keeps closure gains only). The sheet lists L7 and L8 (LeadText.MENU).
// Review fix: while an L7 / L8 card waits for a strap it says that every copy needs 0.114.0 (an older copy does not know the run: it records a plain reading, sends no packet and refuses these packets).
// FILE VERSION 0.108.0 (2 Dec 2026): the result card shows the main ratio and the axis big (LeadText.headline); a closure result (L5) keeps its strap gains (LeadGains, LeadStore.putGains, log LEAD_GAINS_STORED) and
// says so; a later six-lead result shows BOTH the values as recorded and the values corrected for the newest stored gains (a second SixLead.join with each packet divided by its strap's gain against A; log
// LEAD_GAINS_APPLIED), a tap on that card swaps which is big (pref lead_gain_corr_big) and the panels and lines follow it; CONTACT QUALITY per strap (contact, noise, R spread against its usual, a flag when it is
// more than twice the usual); "YOUR EARLIER <run> RUNS" (LeadHistory.earlier: up to 10, newest first). The sheet's own-run rows add the run's headline. Every packet file is read once per card or sheet.
// FILE VERSION 0.107.0 (2 Dec 2026): the sheet says to start every run from this copy and that the other copies take the run's settings by themselves; each run card lists only its own straps (LeadText.straps); the result
// card names the run's straps under its title (the waiting line already names only them); Send again sends only to the run's straps and the copy that was tapped for the run (the reading's note lead_home), or to
// every other copy when that note is not found.
// FILE VERSION 0.104.0 (1 Dec 2026): NEW. The lead-run screens:
//  attach()      the pill "3-lead and 6-lead run" above START on the ECG page;
//  openMenu()    its sheet (the page's own sheet style): four runs with, per strap, where it goes and which fingertip touches its clasp, Start = the existing TRI-GO with the run tag (through the Lab's leadStart, so the
//                cuff question is the same), the chest runs through the 12-lead screen, and this copy's latest runs with Result and Send again;
//  openResult()  the result card: the packets present, "Waiting for strap B / C", and with two or more packets SixLead.join: the averaged beats on one scale, R of I / II / III, axis, matched beats, clock offsets,
//                closure and gain ratios, every sentence of Result.problems. It redraws when another copy's packet arrives.
//  tagRow()      a line under a reading in All reports (when this copy holds its own packet of that reading) that opens the result card of the run.
// 0.104.0 (review fixes): the result card reads its packets and runs SixLead.join on a worker thread (Loaded) and draws on the main thread, only while its dialog shows and its activity lives; LeadLink.onChange
// holds the card weakly (Redraw) and is cleared on dismiss; openResult() takes a Runnable for its dismiss ("Cuff reading now?" after a lead run) and says whether it opened; the lists of this copy's runs (the sheet,
// All reports) are read off the main thread too.
// Research display, no diagnosis. NOT RUN ON A DEVICE: the sheet, the card and the panels were compiled only.
final class LeadSheet {
    private LeadSheet() { }

    private static final int INK = HealthViews.INK, MUT = HealthViews.MUT, BLUE = HealthViews.BLUE, GOLD = HealthViews.GOLD, TEAL = HealthViews.TEAL, ROSE = HealthViews.ROSE, DARK = 0xFF05131E;

    private static int dp(Context c, float v) { return Math.round(HealthViews.dp(c, v)); }
    private static TextView t(Context c, String s, float sp, int color, int weight) { TextView x = HeartGraph.label(c, s, sp, color, weight); x.setIncludeFontPadding(false); x.setLineSpacing(0, 1.2f); return x; }
    private static LinearLayout.LayoutParams lp(Context c, int w, int h, float top) { return HeartGraph.lp(c, w, h, top); }
    private static LinearLayout card(Context c) { LinearLayout l = new LinearLayout(c); l.setOrientation(LinearLayout.VERTICAL); l.setBackground(HealthViews.glass(c, 16)); l.setPadding(dp(c, 16), dp(c, 12), dp(c, 14), dp(c, 12)); return l; }
    private static TextView button(Context c, String s, boolean strong) {
        TextView x = HeartGraph.pill(c, s, strong ? BLUE : 0x1AFFFFFF, strong ? DARK : INK); x.setTextSize(14); x.setTypeface(HealthViews.font(c, 600)); x.setPadding(dp(c, 18), 0, dp(c, 18), 0); x.setMinHeight(dp(c, 42)); return x;
    }

    // ------------------------------------------------------------------ the pill above START
    /** Adds the pill to the pinned bar, just above the START button, and gives the page room for it. Returns the pill (the page hides it while a reading runs). */
    static View attach(final EcgPage p, final NewLookActivity a, LinearLayout bar, Button start, LinearLayout col) {
        if (bar == null) return null;
        LeadLink.attach(a);
        TextView pill = HeartGraph.pill(a, "3-lead and 6-lead run  ›", 0x1A2FA8F0, BLUE);
        pill.setTextSize(14); pill.setContentDescription("3-lead and 6-lead run: choose a run with two or three straps");
        pill.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { if (!p.isRunning()) p.openLeadPage(); } });      // 0.123.0 (LEADUX): copy A opens the Lead runs page, B and C this sheet
        LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(-1, dp(a, 40)); l.bottomMargin = dp(a, 10);
        int at = start == null ? -1 : bar.indexOfChild(start);
        if (at >= 0) bar.addView(pill, at, l); else bar.addView(pill, l);
        if (col != null) col.setPadding(col.getPaddingLeft(), col.getPaddingTop(), col.getPaddingRight(), col.getPaddingBottom() + dp(a, 50));
        return pill;
    }

    // ------------------------------------------------------------------ the run sheet
    static void openMenu(final EcgPage p, final NewLookActivity a) {
        try {
            LinearLayout box = new LinearLayout(a); box.setOrientation(LinearLayout.VERTICAL);
            String others = TriGo.without("ABC", LeadLink.letter(a)); others = others.length() == 2 ? others.charAt(0) + " or " + others.charAt(1) : TriGo.names(others);      // 0.107.0
            box.addView(t(a, (CopyB.B ? "Start runs from copy A: it shows every strap's state. Starting here also works. " : "Start every run here. ") + "The other copies open, start and stop by themselves and take this run's settings until it ends (2 minutes of contact): nothing to switch in " + others + ". Research, not a diagnosis.", 12, MUT, 400), new LinearLayout.LayoutParams(-1, -2));
            final Dialog[] dd = new Dialog[1];
            {      // 0.136.0: the 4-device evening (copy A runs it; B and C say so)
                LinearLayout ev = card(a);
                ev.addView(t(a, LeadEvening.TITLE, 15, INK, 500));
                ev.addView(t(a, CopyB.B ? LeadEvening.ONLY_A : LeadEvening.WHY, 12, MUT, 400), lp(a, -1, -2, 4));
                if (!CopyB.B) {
                    TextView go = button(a, "Open", true); go.setContentDescription("Open the " + LeadEvening.TITLE);
                    go.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { if (dd[0] != null) dd[0].dismiss(); LeadEveningPage.open(p, a); } });
                    LinearLayout.LayoutParams gl = new LinearLayout.LayoutParams(-2, dp(a, 42)); gl.topMargin = dp(a, 8); gl.gravity = Gravity.END; ev.addView(go, gl);
                }
                box.addView(ev, lp(a, -1, -2, 12));
            }
            int group = Integer.MIN_VALUE;
            for (final String code : RunNeeds.grouped(LeadText.MENU)) {
                RunNeeds.Need need = RunNeeds.of(code);      // 0.119.0: the group heading, the badge and what to have ready
                if (need.kind != group) { group = need.kind; String gh = RunNeeds.groupHead(group); if (!gh.isEmpty()) { TextView cap = t(a, gh, 11, need.kind == RunNeeds.HANDS ? TEAL : GOLD, 600); cap.setLetterSpacing(0.12f); box.addView(cap, lp(a, -1, -2, 14)); } }
                LinearLayout c = card(a);
                c.addView(t(a, LeadText.menuTitle(code), 15, INK, 500));
                if (need.shown()) c.addView(t(a, need.line(), 12, need.kind == RunNeeds.HANDS ? TEAL : GOLD, 600), lp(a, -1, -2, 3));
                c.addView(t(a, LeadText.menuWhy(code), 12, MUT, 400), lp(a, -1, -2, 4));
                if ("LB".equals(code) && CopyB.B) { c.addView(t(a, "Started from copy A (MG Heart): its Lead runs page or the 4-device evening, with the H10 it records.", 12.5f, INK, 400), lp(a, -1, -2, 6)); box.addView(c, lp(a, -1, -2, 8)); continue; }      // 0.136.0: the Bridge runs are launched from A
                final boolean chest = "12".equals(code);
                if (!chest) {
                    for (String s : LeadText.straps(code)) c.addView(t(a, s, 12.5f, INK, 400), lp(a, -1, -2, 6));      // 0.107.0: only the run's own straps
                    final TextView more = t(a, TriGo.runHow(code), 12, MUT, 400); more.setVisibility(View.GONE); c.addView(more, lp(a, -1, -2, 8));
                    LinearLayout row = new LinearLayout(a); row.setOrientation(LinearLayout.HORIZONTAL); row.setGravity(Gravity.CENTER_VERTICAL);
                    final String howWord = "LB".equals(code) ? "How to lie" : "How to sit";      // review L: the Bridge is run lying down
                    final TextView how = t(a, howWord + "  ▾", 12.5f, BLUE, 500); how.setPadding(0, dp(a, 10), dp(a, 10), dp(a, 10));
                    how.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { boolean open = more.getVisibility() == View.VISIBLE; more.setVisibility(open ? View.GONE : View.VISIBLE); how.setText(howWord + (open ? "  ▾" : "  ▴")); } });
                    row.addView(how, new LinearLayout.LayoutParams(0, -2, 1f));
                    TextView go = button(a, "Start", true); go.setContentDescription("Start " + LeadText.menuTitle(code));
                    go.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { if (dd[0] != null) dd[0].dismiss(); p.leadStart(code); } });
                    row.addView(go, new LinearLayout.LayoutParams(-2, dp(a, 42)));
                    c.addView(row, lp(a, -1, -2, 8));
                } else {
                    TextView go = button(a, "Open", false);
                    go.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { if (dd[0] != null) dd[0].dismiss(); try { a.startActivity(new Intent(a, TwelveLeadActivity.class)); } catch (Throwable e) { a.toast("Could not open the 12-lead session: " + e); } } });
                    LinearLayout.LayoutParams gl = new LinearLayout.LayoutParams(-2, dp(a, 42)); gl.topMargin = dp(a, 8); gl.gravity = Gravity.END; c.addView(go, gl);
                }
                box.addView(c, lp(a, -1, -2, 8));
            }
            // this copy's own runs: the result card and Send again
            dd[0] = p.sheet("3-lead and 6-lead run", box); dd[0].show();
            final String me = LeadLink.letter(a); final File dir = LeadLink.dir(a); final WeakReference<LinearLayout> boxRef = new WeakReference<>(box); final WeakReference<NewLookActivity> actRef = new WeakReference<>(a); final WeakReference<Dialog> dlgRef = new WeakReference<>(dd[0]);
            new Thread(new Runnable() { @Override public void run() {      // review fix: the packet files are read off the main thread; the rows are added when they are in
                try {
                    final List<LeadPacket> all = LeadStore.all(dir), own = new ArrayList<>(); final List<String> waits = new ArrayList<>(), heads = new ArrayList<>();      // 0.108.0: the files are read once
                    // was: for (LeadPacket q : all) if (q.letter.equals(me) && own.size() < 6) own.add(q);      // 0.155.0 CHEST3 (was)
                    for (LeadPacket q : all) if (!LeadClip.part(q.run) && q.letter.equals(me) && own.size() < 6) own.add(q);      // 0.155.0 CHEST3
                    LeadGains.Set g = LeadStore.latestGains(dir);
                    for (LeadPacket q : own) { List<LeadPacket> ks = LeadStore.keyOf(all, q.key()); waits.add(LeadStore.waiting(q.run, ks)); heads.add(headOf(ks, g)); }
                    if (own.isEmpty()) return;
                    new android.os.Handler(android.os.Looper.getMainLooper()).post(new Runnable() { @Override public void run() {
                        try { NewLookActivity act = actRef.get(); LinearLayout bx = boxRef.get(); Dialog dl = dlgRef.get(); if (act == null || bx == null || dl == null || !dl.isShowing() || act.isFinishing() || act.isDestroyed()) return; ownRows(act, bx, dl, me, own, waits, heads); } catch (Throwable ignored) { }
                    } });
                } catch (Throwable ignored) { }
            } }, "lead-runs").start();
        } catch (Throwable e) { a.toast("Could not open the lead runs: " + e); }
    }

    /** 0.108.0: a run's headline for the sheet's row ("|III|/|I| 0.66  ·  axis about -10°", with the gain-corrected ratio when stored gains apply); "" with fewer than two packets. Worker thread. */
    private static String headOf(List<LeadPacket> ks, LeadGains.Set g) {
        try {
            if (ks.size() < 2) return "";
            if (TriGo.sameLead(ks.get(0).run)) return LeadText.sameHeadline(SixLead.sameLead(ks.toArray(new LeadPacket[0])));      // 0.114.0: run L8
            if (TriGo.isHandRun(ks.get(0).run)) return handHead(ks, g);      // 0.119.0
            SixLead.Result r = LeadHistory.joined(ks);
            String h = LeadText.headline(r);
            if (g != null && LeadGains.applies(r)) { double c = LeadHistory.ratioCorrected(r, LeadGains.divisors(g, ks.toArray(new LeadPacket[0]), r)); if (!Double.isNaN(c)) h += String.format(Locale.UK, "  ·  gain-corrected %.2f", c); }
            return h;
        } catch (Throwable e) { return ""; }
    }

    /** 0.119.0: the big line of a hands-only run (L9, L10, L12; L11 goes through sameLead above). */
    private static String handHead(List<LeadPacket> ks, LeadGains.Set g) {
        LeadPacket[] arr = ks.toArray(new LeadPacket[0]); String b = TriGo.base(ks.get(0).run);
        if ("L9".equals(b)) return HandText.goldHeadline(HandLeads.goldberger(arr, g));
        if ("L10".equals(b)) return HandText.floorHeadline(HandLeads.floor(arr));
        return "";      // L12 needs every packet this copy holds (lead III of the day): its card only
    }

    /** This copy's own runs in the sheet: the result card and Send again (main thread; the packets were read by the caller's worker thread). */
    private static void ownRows(final NewLookActivity a, LinearLayout box, final Dialog dlg, String me, List<LeadPacket> own, List<String> waits, List<String> heads) {
            { TextView cap = t(a, "YOUR LAST RUNS IN THIS COPY (STRAP " + me + ")", 11, MUT, 400); cap.setLetterSpacing(0.12f); box.addView(cap, lp(a, -1, -2, 16)); }
            for (int i = 0; i < own.size(); i++) {
                final LeadPacket q = own.get(i);
                LinearLayout c = card(a);
                c.addView(t(a, TriGo.base(q.run) + (TriGo.site(q.run).isEmpty() ? "" : " " + TriGo.site(q.run)) + (TriGo.lbSite(q.run).isEmpty() ? "" : " " + TriGo.lbSite(q.run)) + "  ·  " + new SimpleDateFormat("d MMM HH:mm", Locale.UK).format(new Date(q.startMs)) + "  ·  " + LeadText.leadName(q.role), 14, INK, 500));
                String wait = waits.get(i);
                c.addView(t(a, q.cleanBeats + " clean beats here  ·  " + (wait.isEmpty() ? "all straps are in" : wait), 12, wait.isEmpty() ? TEAL : GOLD, 400), lp(a, -1, -2, 4));
                String head = i < heads.size() ? heads.get(i) : ""; if (!head.isEmpty()) c.addView(t(a, head, 12.5f, INK, 500), lp(a, -1, -2, 4));      // 0.108.0
                LinearLayout row = new LinearLayout(a); row.setOrientation(LinearLayout.HORIZONTAL); row.setGravity(Gravity.CENTER_VERTICAL | Gravity.END);
                TextView again = button(a, "Send again", false);
                again.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { sendAgain(a, q.key()); } });
                row.addView(again, new LinearLayout.LayoutParams(-2, dp(a, 42)));
                TextView res = button(a, "Result", true);
                res.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { try { dlg.dismiss(); } catch (Throwable ignored) { } openResult(a, q.key()); } });
                LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(-2, dp(a, 42)); rl.leftMargin = dp(a, 8); row.addView(res, rl);
                c.addView(row, lp(a, -1, -2, 8));
                box.addView(c, lp(a, -1, -2, 8));
            }
    }

    /** Sends this copy's stored packet of a run to the other copies again. */
    static void sendAgain(Activity a, final String key) {
        try {
            final Context app = a.getApplicationContext(); final File dir = LeadLink.dir(a); final String me = LeadLink.letter(a); final File ext = a.getExternalFilesDir(null);
            new Thread(new Runnable() { @Override public void run() {      // review fix: the packet file is read off the main thread
                String msg;
                try {
                    LeadPacket p = LeadStore.one(dir, key, me);
                    if (p == null) msg = "This copy holds no packet of its own for that run.";
                    else {
                        String home = null;      // 0.107.0: the copy that was tapped for this run (the reading's note lead_home); not found = every other copy, as before
                        try { String hl = ReadingNotes.forReading(ext, p.startMs / 1000L).get("lead_home"); String hp = TriGo.pkgOf(hl); if (!hp.isEmpty()) home = hp; } catch (Throwable ignored) { }
                        String to = LeadLink.send(app, p, home); msg = to.isEmpty() ? "No other copy of this run is installed." : "Sent again to strap " + to.replace(",", " and ") + ".";
                    }
                } catch (Throwable e) { msg = "Could not send: " + e; }
                final String m = msg;
                new android.os.Handler(android.os.Looper.getMainLooper()).post(new Runnable() { @Override public void run() { say(app, m); } });
            } }, "lead-send").start();
        } catch (Throwable e) { say(a, "Could not send: " + e); }
    }

    private static void say(Context a, String s) { try { android.widget.Toast.makeText(a, s, android.widget.Toast.LENGTH_LONG).show(); } catch (Throwable ignored) { } }

    // ------------------------------------------------------------------ the result card
    /** The result card of one run (key = LeadPacket.key()). Works from any screen of the app; it redraws when a packet arrives while it is open. */
    static void openResult(final Activity a, final String key) { openResult(a, key, null); }

    /** What the card shows, read and worked out on a worker thread (the packet files, SixLead.join, the lines). */
    private static final class Loaded {
        List<LeadPacket> have = new ArrayList<>(); boolean own; LeadPacket[] ps; SixLead.Result r; List<String> lines; String error;
        // 0.108.0
        List<LeadPacket> all = new ArrayList<>();               // every packet this copy holds (history, the usual R spread)
        SixLead.Result rc; double[] div; List<String> linesC;   // the gain-corrected join, its divisors and lines (null = none)
        LeadGains.Set gains; boolean gainsNew; String gainsNote = "";      // the gains this card uses or (closure run) kept; gainsNew = stored just now
        List<LeadHistory.Row> rows = new ArrayList<>(); LeadHistory.Contact contact;
        SixLead.Same same;                                      // 0.114.0: the gain match of run L8 (null for every other run)
        // 0.119.0: the hands-only runs (null for every other run)
        HandLeads.Gold gold; HandLeads.Floor floor; HandLeads.Chest chest; HandLeads.Arms arms; List<String> armLines; String handLog;
        LeadNext.Pick next;      // 0.123.0 (LEADUX): the most useful next run once this run's packets are all in (null = none worked out)
        LeadBridge.Result bridge; String lbHint = "";      // 0.136.0: a Bridge run's card and the next run of the evening (null / "" for every other run)
        List<String> waves154 = new ArrayList<>();      // 0.154.0 PADS
        boolean padBack;      // 0.154.0 PADS
        // 0.143.0: the straps with copy A's Polar H10 (LeadH10; null = not worked out: copies B / C, fewer than two packets, no anchor or too few anchor beats)
        LeadH10.Result h10; List<LeadH10.Lane> h10Lanes; List<String> h10Lines; String h10Log; String[] h10Names; String[] h10Letters; List<float[]> h10Beats; int h10Pre;
        String h10Anchor = ""; double h10RunS = Double.NaN;      // review 1: the overlay's zero ("strap A, lead I"); the run start on the H10 clock (s, the phone's at the slice's first row)
        LeadCombined.Result comb; List<String> combLines; String combLog;      // 0.144.0 COMBINED: the combined ECG (null = section hidden: copies B / C, fewer than two straps with beats)
        String band150 = "";      // 0.150.0 X3: his own spread band line (LeadHistory.bandLine; "" = none)
    }

    private static Loaded load(File dir, String key, String me, File ext, Context app) {
        Loaded l = new Loaded();
        try { if (app != null) SixWave.SEX = HrProfile.male(app) ? 1 : 2; } catch (Throwable ignored) { }      // 0.150.0 X5: the sex set in the app, for the QRS-T angle's reference words (before any card line is made)
        l.all = LeadStore.all(dir);      // 0.108.0: read once
        final List<LeadPacket> hist = RunCheckLog.history(app, l.all);      // 0.151.0 RUNCHECK: right-ankle and breath-hold runs are no ordinary repeats; also sets strap C's true lead in run 3 of the ankle pair
        l.have = LeadStore.keyOf(l.all, key);
        for (LeadPacket p : l.have) if (p.letter.equals(me)) l.own = true;
        if (l.have.isEmpty()) return l;
        LeadPacket[] arr = l.have.toArray(new LeadPacket[0]);
        // was: l.contact = LeadHistory.contact(HandLeads.nonFloor(arr), l.all);      // 0.119.0: a floor packet (no beats) has no R spread; the same array for every other run      // 0.151.0 RUNCHECK (was)
        l.contact = LeadHistory.contact(HandLeads.nonFloor(arr), hist);      // 0.119.0: a floor packet (no beats) has no R spread; the same array for every other run      // 0.151.0 RUNCHECK
        String run0 = l.have.get(0).run;
        if (l.have.size() >= 2 && TriGo.sameLead(run0)) {      // 0.114.0: run L8, every strap on lead I: the gain match, not the six-lead join
            l.ps = arr;
            l.same = SixLead.sameLead(l.ps);
            l.lines = LeadText.sameLines(l.ps, l.same, ScaleSetting.tag());
            if ("L11".equals(TriGo.base(run0))) { l.arms = HandLeads.arms(l.ps, l.all); l.armLines = HandText.armLines(l.arms, ScaleSetting.tag()); l.handLog = HandText.armLog(key, l.arms); }      // 0.119.0
        } else if (l.have.size() >= 2 && TriGo.isHandRun(run0)) {      // 0.119.0: L9, L10, L12
            l.ps = arr; String b = TriGo.base(run0);
            if ("L9".equals(b)) { l.gold = HandLeads.goldberger(arr, LeadStore.latestGains(dir)); l.lines = HandText.goldLines(l.gold, ScaleSetting.tag()); l.handLog = HandText.goldLog(key, l.gold); }
            else if ("L10".equals(b)) { l.floor = HandLeads.floor(arr); l.lines = HandText.floorLines(l.floor, ScaleSetting.tag()); l.handLog = HandText.floorLog(key, l.floor); }
            else { l.chest = HandLeads.chest(arr, l.all, java.util.TimeZone.getDefault()); l.lines = HandText.chestLines(l.chest, ScaleSetting.tag()); l.handLog = HandText.chestLog(key, l.chest); }
        } else if (l.have.size() >= 2 && TriGo.isBridgeRun(run0)) {      // 0.136.0: the Bridge, lying down: limb leads from A + C only, B raw (LeadBridge)
            l.ps = arr;
            l.bridge = LeadBridge.of(arr);
            String[] post = new String[3];
            Map<String, String> mine = null;      // review L: this copy's own notes of the run's reading (copy A: posture_*, lead_posture_straps, lead_h10_status)
            if (ext != null) for (LeadPacket x : arr) if (x.letter.equals(me)) { try { mine = ReadingNotes.forReading(ext, x.startMs / 1000L); } catch (Throwable ignored) { } }
            for (int i = 0; i < 3; i++) {
                String lt = TriGo.LETTERS[i]; LeadPacket q = null; for (LeadPacket x : arr) if (lt.equals(x.letter)) q = x;
                if (q == null) continue;
                String site = PostureCheck.siteOf(q.run, lt);
                try {
                    if (lt.equals(me) && ext != null) post[i] = LeadBridge.postureFromNotes(mine);
                    else {
                        LeadLive.Msg m = LeadLink.live(lt, q.triAt); if (m != null) post[i] = LeadBridge.postureWord(m.pState, site);
                        if ((m == null || m.pState == PostureCheck.PENDING) && mine != null) { String w = LeadBridge.postureFromStraps(mine.get("lead_posture_straps"), lt, site); if (!w.isEmpty()) post[i] = w; }      // review L (low L4): after a restart, the home copy's note
                    }
                } catch (Throwable ignored) { }
            }
            for (int i = 0; i < 3; i++) post[i] = RunsToDo.postureShown(post[i]);      // 0.151.0 TILTWORD
            String live = ""; try { live = app == null ? "" : H10Control.status(app); } catch (Throwable e) { live = ""; }
            String h10 = LeadBridge.h10Line(CopyB.B || mine == null ? "" : mine.get("lead_h10_status"), live);      // review L (low L3): copy A's note at the run's start before the status now
            l.lines = LeadBridge.lines(l.bridge, post, h10, ScaleSetting.tag());
            l.handLog = LeadBridge.log(key, l.bridge, h10);
        } else if (l.have.size() >= 2) {
            l.ps = arr;
            l.r = SixLead.join(l.ps);
            if (l.r != null && l.r.leads != null && !l.r.leads.isEmpty()) try { for (String n : new String[] { "I", "II", "III" }) { LeadPads.Waves w = LeadPads.waves(l.r.leads.get(n), l.r.pre, l.ps[0].hr); String x = LeadPads.waveLine("Lead " + n, w, ScaleSetting.tag()); if (!x.isEmpty()) l.waves154.add(x); } if (!l.waves154.isEmpty()) l.waves154.add(LeadPads.WAVE_LIMB); } catch (Throwable ignored) { }      // 0.154.0 PADS
            l.lines = LeadText.resultLines(l.ps, l.r);
            if (LeadClip.TEST.equals(run0)) l.waves154.add(0, LeadClip.verdict(l.have, LeadClip.usual(l.all)).text);      // 0.155.0 CHEST3
            if (l.r.closure) {      // I7: a closure run keeps its strap gains
                String why = LeadGains.why(l.ps, l.r);
                if (why.isEmpty()) {
                    LeadGains.Set g = LeadGains.from(l.ps, l.r, System.currentTimeMillis());
                    l.gainsNew = LeadStore.putGains(dir, g);
                    boolean kept = l.gainsNew; if (!kept) for (LeadGains.Set o : LeadStore.gains(dir)) if (o.key.equals(g.key)) kept = true;
                    l.gains = g; l.gainsNote = kept ? "kept for later six-lead results" : "could not be kept (storage)";
                } else l.gainsNote = "Strap gains of this run are not kept: " + why + ".";
            }
        }
        LeadGains.Set stored = LeadStore.latestGains(dir);
        if (l.r != null && !l.r.closure && stored != null && LeadGains.applies(l.r)) {
            double[] d = LeadGains.divisors(stored, l.ps, l.r);
            if (d != null) { l.div = d; l.rc = SixLead.join(l.ps, d); l.linesC = LeadText.resultLines(l.ps, l.rc, true); l.gains = stored; }
            else l.gainsNote = "Stored strap gains (" + LeadGains.line(stored) + ") do not cover every strap of this run.";
        }
        // was: l.rows = LeadHistory.earlier(l.all, l.have.get(0).run, key, LeadGains.runMs(arr), LeadHistory.MAX_ROWS, stored);      // 0.151.0 RUNCHECK (was)
        l.rows = LeadHistory.earlier(hist, l.have.get(0).run, key, LeadGains.runMs(arr), LeadHistory.MAX_ROWS, stored);      // 0.151.0 RUNCHECK
        // was: try { if (l.r != null && l.r.leads != null && l.r.leads.containsKey("II")) l.band150 = LeadHistory.bandLine(LeadHistory.band(LeadHistory.earlier(l.all, l.have.get(0).run, key, LeadGains.runMs(arr), LeadHistory.BAND_RUNS, null), l.have.get(0).run), l.r); } catch (Throwable ignored) { }      // 0.150.0 X3: six-lead runs only      // 0.151.0 RUNCHECK (was)
        try { if (l.r != null && l.r.leads != null && l.r.leads.containsKey("II")) l.band150 = LeadHistory.bandLine(LeadHistory.band(LeadHistory.earlier(hist, l.have.get(0).run, key, LeadGains.runMs(arr), LeadHistory.BAND_RUNS, null), l.have.get(0).run), l.r); } catch (Throwable ignored) { }      // 0.150.0 X3: six-lead runs only      // 0.151.0 RUNCHECK
        if (TriGo.isBridgeRun(run0)) { try { l.lbHint = LeadNext.lbHint(LeadNext.lbTonight(l.all, System.currentTimeMillis())); } catch (Throwable ignored) { } }      // 0.136.0: the evening's next run, not the seated pick
        else try { if (LeadStore.waiting(run0, l.have).isEmpty()) l.next = LeadNext.pick(LeadNext.summarise(l.all), System.currentTimeMillis(), java.util.TimeZone.getDefault()); } catch (Throwable ignored) { }      // 0.123.0 (LEADUX)
        { boolean own154 = false; try { String[] c154 = CopyB.B || app == null ? null : RunCheckLog.ofKey(app, key); own154 = c154 != null && LeadPads.runStep(c154[2]); } catch (Throwable ignored) { } if (LeadPads.is(run0) || own154) { l.padBack = true; l.lbHint = ""; l.next = null; } }      // 0.154.0 PADS
        RunsAskStore.load(app);      // 0.151.1 ASK
        if (!CopyB.B && ext != null && l.ps != null && l.ps.length >= 2 && (l.r != null || l.bridge != null)) { try { h10Into(l, key, ext); } catch (Throwable ignored) { } }      // 0.143.0: the straps with copy A's H10
        if (!CopyB.B && l.ps != null && l.ps.length >= 2) { try { combinedInto(l, key); } catch (Throwable ignored) { } }      // 0.144.0 COMBINED: every run with two or more straps' ECG, after the H10 match (it reuses its rows)
        return l;
    }

    /** 0.143.0 (worker thread): the run's straps on copy A's own Polar H10 recording of the same minutes (LeadH10). Leaves l.h10 null when there is no anchor strap with 10 beats; never throws. */
    private static void h10Into(Loaded l, String key, File ext) {
        LeadPacket an = null;
        if (l.r != null) { if (l.r.anchor >= 0 && l.r.anchor < l.ps.length) an = l.ps[l.r.anchor]; }
        else if (l.bridge != null) an = l.bridge.a;      // lead I (strap A)
        if (an == null || an.beatS == null || an.beatS.length < 10) return;
        String anchorLetter = an.letter == null ? "" : an.letter;
        // review 1 (6): the strap and lead the H10 is matched on, for the overlay's zero ("strap A, lead I")
        String anchorLead = "I";
        if (l.r != null) { int ai = l.r.anchor; anchorLead = l.r.packetLead != null && ai < l.r.packetLead.length && !l.r.packetLead[ai].isEmpty() ? l.r.packetLead[ai] : SixLead.leadOf(an.role).replace("-", ""); }
        l.h10Anchor = (anchorLetter.isEmpty() ? "" : "strap " + anchorLetter + ", ") + "lead " + anchorLead;
        try {
            double[] at = new double[an.beatS.length]; double last = Double.NEGATIVE_INFINITY;
            for (int i = 0; i < at.length; i++) { at[i] = an.strapStart + an.beatS[i]; if (an.beatS[i] > last) last = an.beatS[i]; }
            // the shown leads' layout and the MEASURED strap leads (Bridge: also B's raw beat), with their strap letters
            int pre; Map<String, float[]> leads; Map<String, String> kind;
            if (l.r != null) { pre = l.r.pre; leads = l.r.leads; kind = l.r.kind; } else { pre = l.bridge.pre; leads = l.bridge.leads; kind = l.bridge.kind; }
            int len = 0; if (leads != null) { float[] li = leads.get("I"); if (li == null && !leads.isEmpty()) li = leads.values().iterator().next(); if (li != null) len = li.length; }
            List<String> names = new ArrayList<>(), letters = new ArrayList<>(); List<float[]> beats = new ArrayList<>(); List<Double> rv = new ArrayList<>();
            // review 1 (5): no lead layout (the join failed after its anchor was set): the default layout for the H10's median beat, no strap curve on the overlay (the strip still shows the straps)
            boolean noLayout = leads == null || leads.isEmpty() || pre <= 0 || len <= pre;
            if (noLayout) { pre = 200; len = 576; }
            else for (Map.Entry<String, float[]> e : leads.entrySet()) {
                String k = kind == null ? null : kind.get(e.getKey());
                if (e.getValue() == null || !("measured".equals(k) || (l.bridge != null && "raw".equals(k)))) continue;
                names.add(e.getKey()); beats.add(e.getValue()); rv.add(rOf(e.getValue(), pre));
                letters.add(l.r != null ? sixLetter(l.r, l.ps, e.getKey()) : "I".equals(e.getKey()) ? "A" : "III".equals(e.getKey()) ? "C" : "B");
            }
            // the H10 rows of the run window: the anchor's shared start (its own start without one) .. its last beat + 15 s (H10Slice adds 30 s before and 15 s after)
            long t0 = an.triAt > 0L ? an.triAt : an.startMs;
            long t1 = (long) ((an.strapStart + last) * 1000.0) + 15000L;
            if (t1 <= t0 || t1 - t0 > H10Slice.MAX_WINDOW_MS) t1 = an.startMs + (long) (last * 1000.0) + 15000L;      // a strap clock far from the phone's: the beats from this copy's own start
            l.h10RunS = t0 / 1000.0;      // review 1 (11): the H10's times are the phone's at the slice's first row plus the H10's own clock, so the run start sits at t0 (+-1 s: frame arrival)
            // review 1 (2): the slice's own buffer, not a copy of it (bo.toByteArray() doubled the peak memory)
            class Bao extends java.io.ByteArrayOutputStream { Bao(int n) { super(n); } byte[] buf() { return buf; } }
            Bao bo = new Bao(Math.max(1024, H10Slice.bytesHint(t0, t1)));
            H10Slice.Result sr = H10Slice.sliceDir(ext, t0, t1, bo, false);      // keepTimes false: the slice's rows only (no fit-window files read)
            LeadH10.Result h;
            // was: if (sr.rows <= 0L) { h = new LeadH10.Result(); h.ok = false; h.why = "no H10 recording covers this run (start the H10 in copy A before the run)"; h.pre = pre; h.len = len; }      // 0.153.0 BELT (was)
            if (sr.rows <= 0L) { h = new LeadH10.Result(); h.ok = false; h.why = "no H10 recording covers this run (tap START beside Chest belt (H10) on Today in copy A before the run)"; h.pre = pre; h.len = len; }      // 0.153.0 BELT
            else h = LeadH10.of(bo.buf(), bo.size(), at, pre, len);
            bo = null;
            List<LeadH10.Lane> lanes = new ArrayList<>();
            if (h.ok) for (int k = 0; k < l.ps.length; k++) {
                LeadPacket q = l.ps[k]; if (q == null) continue;
                String lt = q.letter == null ? "" : q.letter; if (!"A".equals(lt) && !"B".equals(lt) && !"C".equals(lt)) continue;
                String role = SixLead.leadOf(q.role);
                boolean flip = role.startsWith("-");      // review 1 (1): a strap recorded as minus a lead is drawn sign-corrected, so the strip shows the lead its label names (as the overlay does)
                double off; String lead;
                if (l.r != null) {
                    off = l.r.offsetMs != null && k < l.r.offsetMs.length ? l.r.offsetMs[k] : Double.NaN;      // other minus anchor (SixLead.matchClocks); 0 for the anchor
                    if ("V-LA".equals(role)) lead = "V-LA raw";      // the chest packet as recorded (SixLead's V is worked out from it)
                    else lead = l.r.packetLead != null && k < l.r.packetLead.length && !l.r.packetLead[k].isEmpty() ? l.r.packetLead[k] : lt;
                } else {
                    LeadBridge.Result b = l.bridge;
                    if (q == b.a) { off = 0.0; lead = "I"; }
                    else if (q == b.c) { off = Double.NaN; SixLead.Result j = b.limb; if (j != null && j.offsetMs != null && j.offsetMs.length >= 2) off = j.offsetMs[1] - j.offsetMs[0]; lead = "III"; }      // join(new LeadPacket[] { a, c }): C is index 1; both against the join's anchor, so C minus A
                    else if (q == b.b) { off = b.bOffsetMs; lead = b.bName; }      // matchClocks(A, B): B minus A
                    else continue;
                }
                LeadH10.Lane ln = LeadH10.lane(lt, lead, q, off, h.fit, flip);
                if (ln != null && ln.at != null && ln.at.length > 0) lanes.add(ln);
            }
            double[] rr = new double[rv.size()]; for (int i = 0; i < rr.length; i++) rr[i] = rv.get(i);
            l.h10 = h; l.h10Lanes = lanes; l.h10Names = names.toArray(new String[0]); l.h10Letters = letters.toArray(new String[0]); l.h10Beats = beats; l.h10Pre = pre;
            l.h10Lines = LeadH10.lines(h, anchorLetter, l.h10Names, rr, ScaleSetting.tag());
            l.h10Log = LeadH10.log(key, h);
        } catch (Throwable e) {
            LeadH10.Result h = new LeadH10.Result(); h.ok = false; h.why = "could not work it out (" + e.getClass().getSimpleName() + ")";
            l.h10 = h; l.h10Lanes = new ArrayList<>(); l.h10Names = new String[0]; l.h10Letters = new String[0]; l.h10Beats = new ArrayList<>();
            l.h10Lines = LeadH10.lines(h, anchorLetter, l.h10Names, new double[0], ScaleSetting.tag()); l.h10Log = LeadH10.log(key, h);
        }
    }

    // 0.144.0 COMBINED begin
    /** 0.144.0 (worker thread): the straps' beats and windows (and the H10 rows on the anchor's clock when the H10 match worked) for LeadCombined. l.comb stays null (section hidden) with fewer
     *  than two straps of 10 or more clean beats; never throws. */
    private static void combinedInto(Loaded l, String key) {
        LeadPacket an = null;
        if (l.r != null) { if (l.r.anchor >= 0 && l.r.anchor < l.ps.length) an = l.ps[l.r.anchor]; }
        else if (l.bridge != null) an = l.bridge.a;
        List<LeadCombined.Strap> ss = new ArrayList<>(); int ref = -1;
        for (int k = 0; k < l.ps.length; k++) {
            LeadPacket q = l.ps[k]; if (q == null || q.beatS == null) continue;
            String lt = q.letter == null ? "" : q.letter; if (!"A".equals(lt) && !"B".equals(lt) && !"C".equals(lt)) continue;
            float[][] w; try { w = q.windows(); } catch (Throwable e) { w = null; }
            if (w == null || w.length < LeadCombined.MIN_PAIRS) continue;
            int nb = Math.min(w.length, q.beatS.length);
            double[] at = new double[nb]; for (int i = 0; i < nb; i++) at[i] = q.strapStart + q.beatS[i];
            String lead = SixLead.leadOf(q.role);
            if (l.bridge != null) { if (q == l.bridge.a) lead = "I"; else if (q == l.bridge.c) lead = "III"; }      // the Bridge's own names (as its H10 lanes)
            double centre = 0.0;
            if (l.r != null && an != null && l.r.offsetMs != null && k < l.r.offsetMs.length && !Double.isNaN(l.r.offsetMs[k])) centre = l.r.offsetMs[k] / 1000.0;      // SixLead.matchClocks: other minus anchor
            if (l.bridge != null) { double o155 = q == l.bridge.b ? l.bridge.bOffsetMs : q == l.bridge.c && l.bridge.limb != null && l.bridge.limb.offsetMs != null && l.bridge.limb.offsetMs.length > 1 ? l.bridge.limb.offsetMs[1] - l.bridge.limb.offsetMs[0] : 0.0; if (!Double.isNaN(o155)) centre = o155 / 1000.0; }      // 0.155.0 LAGCENTRE
            ss.add(new LeadCombined.Strap(lt, lead, at, nb == w.length ? w : java.util.Arrays.copyOf(w, nb), q.winPre, centre));
            if (q == an) ref = ss.size() - 1;
        }
        if (!LeadCombined.section(ss)) return;
        double[] ht = null; float[] hv = null;
        if (ref >= 0 && l.h10 != null && l.h10.ok && l.h10.t != null && l.h10.bp != null && l.h10.fit.k != 0) {      // the H10 rows on the anchor's clock, through the H10 match's line (tH10 = k tStrap + b)
            ht = new double[l.h10.t.length]; for (int i = 0; i < ht.length; i++) ht[i] = (l.h10.t[i] - l.h10.fit.b) / l.h10.fit.k; hv = l.h10.bp;
        }
        l.comb = LeadCombined.of(ss, ref, ht, hv);
        l.combLines = LeadCombined.lines(l.comb, ScaleSetting.tag());
        l.combLog = LeadCombined.log(key, l.comb);
    }

    /** 0.144.0 (main thread, copy A): COMBINED ECG: the stacked graph with its two buttons (they move the combined graph too), the combined trace (+ lead II derived), the averaged beats, the lines. */
    private static void drawCombined(Activity a, LinearLayout col, Loaded l) {
        TextView cap = t(a, "COMBINED ECG", 11, MUT, 400); cap.setLetterSpacing(0.12f); col.addView(cap, lp(a, -1, -2, 16));
        List<String> lines = l.combLines == null ? new ArrayList<String>() : l.combLines;
        if (!l.comb.ok) { col.addView(t(a, lines.isEmpty() ? "Combined ECG: not worked out." : lines.get(0), 12.5f, MUT, 400), lp(a, -1, -2, 6)); return; }
        String tag = ScaleSetting.tag();
        col.addView(t(a, "Every device on one clock, lined up on the R waves", 12, INK, 500), lp(a, -1, -2, 6));
        final LeadCombinedView st = LeadCombinedView.stack(a, l.comb, tag);
        final LeadCombinedView cb = LeadCombinedView.combined(a, l.comb);
        st.setStart(st.middle()); cb.setStart(st.start());
        col.addView(st, lp(a, -1, dp(a, 64 * st.rows() + 24), 6));
        LinearLayout row = new LinearLayout(a); row.setOrientation(LinearLayout.HORIZONTAL); row.setGravity(Gravity.CENTER_VERTICAL);
        TextView back = t(a, "‹ 5 s", 14, BLUE, 600), fwd = t(a, "5 s ›", 14, BLUE, 600);
        back.setPadding(dp(a, 4), dp(a, 10), dp(a, 16), dp(a, 10)); fwd.setPadding(dp(a, 16), dp(a, 10), dp(a, 4), dp(a, 10));
        back.setContentDescription("Combined graphs 5 seconds earlier"); fwd.setContentDescription("Combined graphs 5 seconds later");
        back.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { st.setStart(st.start() - LeadCombinedView.WIN_S); cb.setStart(st.start()); } });
        fwd.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { st.setStart(st.start() + LeadCombinedView.WIN_S); cb.setStart(st.start()); } });
        row.addView(back, new LinearLayout.LayoutParams(-2, -2)); row.addView(new View(a), new LinearLayout.LayoutParams(0, 1, 1f)); row.addView(fwd, new LinearLayout.LayoutParams(-2, -2));
        col.addView(row, lp(a, -1, -2, 2));
        col.addView(t(a, "Combined: one trace from all the straps", 12, INK, 500), lp(a, -1, -2, 8));
        col.addView(cb, lp(a, -1, dp(a, 80 * cb.rows() + 24), 6));
        col.addView(LeadCombinedView.beats(a, l.comb, tag), lp(a, -1, dp(a, 200), 8));
        for (String s : lines) col.addView(t(a, s, 12.5f, INK, 400), lp(a, -1, -2, 6));
        col.addView(t(a, "Research display, not a diagnosis. Relative scale: each strap is resized to the same R height; nothing is stored.", 11, MUT, 400), lp(a, -1, -2, 6));
    }

    // 0.144.0 COMBINED end
    /** 0.143.0: the signed largest deflection of an averaged beat within +-60 ms of its apex mark pre (NaN when there is none). */
    private static double rOf(float[] b, int pre) {
        if (b == null) return Double.NaN;
        double best = Double.NaN; int w = 30;      // 60 ms at 500 Hz
        for (int j = Math.max(0, pre - w); j <= Math.min(b.length - 1, pre + w); j++) { float v = b[j]; if (Float.isNaN(v) || Float.isInfinite(v)) continue; if (Double.isNaN(best) || Math.abs(v) > Math.abs(best)) best = v; }
        return best;
    }

    /** 0.143.0: the strap letter of a measured six-lead panel: the packet whose true lead it is ("I twin" = the second packet on lead I); "" when none. */
    private static String sixLetter(SixLead.Result r, LeadPacket[] ps, String name) {
        if (r.packetLead == null || ps == null) return "";
        boolean twin = "I twin".equals(name); String want = twin ? "I" : name; int seen = 0;
        for (int k = 0; k < ps.length && k < r.packetLead.length; k++) {
            if (ps[k] == null || !want.equals(r.packetLead[k])) continue;
            if (twin && seen++ == 0) continue;
            return ps[k].letter == null ? "" : ps[k].letter;
        }
        return "";
    }

    /** 0.108.0: LEAD_GAINS_STORED / LEAD_GAINS_APPLIED log lines ("" when there is nothing to log). */
    private static String gainsLog(String key, Loaded l) {
        if (l.gains == null || l.r == null) return "";
        if (l.r.closure) return !l.gainsNew ? "" : String.format(Locale.US, "LEAD_GAINS_STORED key=%s run=%s gB_A=%.4f gC_A=%.4f gain_II_I=%.4f gain_III_I=%.4f cond=%.4f closure_rel_pct=%.1f straps_I_II_III=%s%s%s",
                key, l.gains.run, l.gains.gB, l.gains.gC, l.gains.gainII_I, l.gains.gainIII_I, l.gains.cond, l.gains.relPct, l.gains.lI, l.gains.lII, l.gains.lIII);
        if (l.rc == null) return "";
        return String.format(Locale.US, "LEAD_GAINS_APPLIED key=%s gains_key=%s div=%s ratio=%.3f ratio_corr=%.3f axis=%.1f axis_corr=%.1f rI_corr=%.0f rII_corr=%.0f rIII_corr=%.0f",
                key, l.gains.key, LeadGains.usedLine(l.ps, l.div).replace(" x", "").replace(", ", ","), LeadHistory.ratio(l.r), LeadHistory.ratio(l.rc), LeadText.axisShown(l.r), LeadText.axisShown(l.rc), l.rc.rI, l.rc.rII, l.rc.rIII);
    }

    /** LeadLink.onChange while a card is open: it holds the dialog and its fill weakly, so a card whose activity died without a dismiss keeps nothing alive; it takes itself out when they are gone. */
    private static final class Redraw implements Runnable {
        private final WeakReference<Dialog> d; private final WeakReference<Runnable> fill;
        Redraw(Dialog d, Runnable fill) { this.d = new WeakReference<>(d); this.fill = new WeakReference<>(fill); }
        @Override public void run() {
            Dialog x = d.get(); Runnable f = fill.get();
            if (x == null || f == null) { if (LeadLink.onChange == this) LeadLink.onChange = null; return; }
            if (x.isShowing()) f.run();
        }
    }

    /** 0.123.0 (LEADUX): the result card that shows now (main thread), for its "Continue the set" / "Open Lead runs" button. */
    static WeakReference<Dialog> openCard = new WeakReference<>(null);

    /** The same card; onDismiss (null = none) runs once when it closes. True when the card is showing (false: it could not open, onDismiss will not run). */
    static boolean openResult(final Activity a, final String key, final Runnable onDismiss) {
        if (key != null && key.indexOf('|') > 0 && LeadClip.guided(key.substring(0, key.indexOf('|')))) return Lead12Page.open(a, onDismiss);      // 0.155.0 CHEST3
        try {
            final Dialog d = new Dialog(a);
            d.requestWindowFeature(Window.FEATURE_NO_TITLE);
            LinearLayout box = new LinearLayout(a); box.setOrientation(LinearLayout.VERTICAL); box.setBackground(HealthViews.glass(a, 26)); box.setPadding(dp(a, 18), dp(a, 18), dp(a, 18), dp(a, 18));
            LinearLayout head = new LinearLayout(a); head.setOrientation(LinearLayout.HORIZONTAL); head.setGravity(Gravity.CENTER_VERTICAL);
            head.addView(t(a, "Lead run result", 22, INK, 400), new LinearLayout.LayoutParams(0, -2, 1f));
            TextView done = t(a, "Done", 15, BLUE, 600); done.setPadding(dp(a, 12), dp(a, 8), dp(a, 4), dp(a, 8)); done.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { d.dismiss(); } }); head.addView(done);
            box.addView(head, new LinearLayout.LayoutParams(-1, -2));
            LinearLayout col = new LinearLayout(a); col.setOrientation(LinearLayout.VERTICAL);
            ScrollView sv = new ScrollView(a); sv.setVerticalScrollBarEnabled(false); sv.addView(col, new FrameLayout.LayoutParams(-1, -2));
            box.addView(sv, lp(a, -1, -2, 10));
            d.setContentView(box);
            col.addView(t(a, "Working out the result…", 13, MUT, 400));
            final boolean[] logged = { false }; final int[] seen = { -1 }; final int[] gen = { 0 }; final String[] h10Logged = { null };
            final String[] combLogged = { null };      // 0.144.0 COMBINED: LEAD_COMBINED once per result
            final WeakReference<Activity> actRef = new WeakReference<>(a); final WeakReference<Dialog> dlgRef = new WeakReference<>(d); final WeakReference<LinearLayout> colRef = new WeakReference<>(col);
            final Context app = a.getApplicationContext(); final File dir = LeadLink.dir(a); final String me = LeadLink.letter(a); final File ext = a.getExternalFilesDir(null);      // 0.136.0: ext for a Bridge run's posture notes
            final android.os.Handler ui = new android.os.Handler(android.os.Looper.getMainLooper());
            // review fix: the files and the join off the main thread; the drawing back on it, only for the newest request, a showing dialog and a living activity. Nothing here holds the activity strongly.
            final Runnable fill = new Runnable() { @Override public void run() {
                final int g = ++gen[0];
                new Thread(new Runnable() { @Override public void run() {
                    Loaded got;
                    try {
                        got = load(dir, key, me, ext, app);
                        if (got.same != null) synchronized (logged) { if (!logged[0] || seen[0] != got.ps.length) { logged[0] = true; seen[0] = got.ps.length; LeadLink.log(app, LeadText.sameLog(key, got.same)); if (got.handLog != null) LeadLink.log(app, got.handLog); } }      // 0.114.0; 0.119.0: L11's LEAD_ARMS
                        else if (got.handLog != null && got.ps != null) synchronized (logged) { if (!logged[0] || seen[0] != got.ps.length) { logged[0] = true; seen[0] = got.ps.length; LeadLink.log(app, got.handLog); } }      // 0.119.0: L9, L10, L12
                        if (got.r != null) synchronized (logged) {
                            if (!logged[0] || seen[0] != got.ps.length) { logged[0] = true; seen[0] = got.ps.length; LeadLink.log(app, LeadText.joinLog(key, got.ps, got.r)); if (got.rc != null) LeadLink.log(app, gainsLog(key, got)); }
                            if (got.gainsNew) LeadLink.log(app, gainsLog(key, got));      // 0.108.0: once per change of the stored gains
                        }
                        if (got.h10Log != null) synchronized (h10Logged) { if (!got.h10Log.equals(h10Logged[0])) { h10Logged[0] = got.h10Log; LeadLink.log(app, got.h10Log); } }      // 0.143.0: LEAD_H10 once per result
                        if (got.combLog != null) synchronized (combLogged) { if (!got.combLog.equals(combLogged[0])) { combLogged[0] = got.combLog; LeadLink.log(app, got.combLog); } }      // 0.144.0 COMBINED: LEAD_COMBINED once per result
                    } catch (Throwable e) { got = new Loaded(); got.error = String.valueOf(e); }
                    final Loaded l = got;
                    ui.post(new Runnable() { @Override public void run() {
                        Activity act = actRef.get(); Dialog dl = dlgRef.get(); LinearLayout c = colRef.get();
                        if (act == null || dl == null || c == null || g != gen[0] || !dl.isShowing() || act.isFinishing() || act.isDestroyed()) return;
                        try { if (l.error != null) throw new IllegalStateException(l.error); drawResult(act, c, key, me, l); } catch (Throwable e) { try { c.removeAllViews(); c.addView(t(act, "Could not draw the result: " + e, 13, MUT, 400)); } catch (Throwable ignored) { } }
                    } });
                } }, "lead-result").start();
            } };
            col.setTag(fill);      // the card itself keeps its fill alive; LeadLink holds it only weakly
            openCard = new WeakReference<>(d);      // 0.123.0 (LEADUX): LeadPage.fromResult closes it
            final Redraw listener = new Redraw(d, fill);
            LeadLink.onChange = listener;
            d.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() { @Override public void onDismiss(android.content.DialogInterface x) {
                if (LeadLink.onChange == listener) LeadLink.onChange = null;
                gen[0]++;      // a result still being worked out is dropped
                if (onDismiss != null) { try { onDismiss.run(); } catch (Throwable ignored) { } }
            } });
            Window w = d.getWindow();
            if (w != null) { w.setBackgroundDrawable(new ColorDrawable(0)); w.setLayout(-1, -2); w.setGravity(Gravity.BOTTOM); }
            d.show();
            fill.run();
            return true;
        } catch (Throwable e) { say(a, "Could not open the result: " + e); return false; }
    }

    /** Review fix (0.114.0): runs L7 and L8 are new in 0.114.0. A copy on an older version does not know them: launched for one, it records a plain reading and sends no packet (and passes the chain on without the run), and it refuses their packets. */
    static final String NEW_RUN_NOTE = "Runs L7 and L8 need MG Heart 0.114.0 in every copy (A, B and C). A copy on an older version records a plain reading, sends no packet for this run and refuses the packets of these runs; Send again cannot fix that. Update every copy to 0.114.0 and run it again.";
    /** Review L: runs LBV1 .. LBV6 are new in 0.136.0 (same behaviour of an older copy as for L7 / L8). */
    static final String LB_NEW_RUN_NOTE = "Runs LBV1 to LBV6 need MG Heart 0.136.0 in every copy (A, B and C). A copy on an older version records a plain reading, sends no packet for this run, passes the chain on without the run and refuses the packets of these runs; Send again cannot fix that. Update every copy to 0.136.0 and run it again.";
    private static boolean newRun(String run) { String b = TriGo.base(run); return "L7".equals(b) || "L8".equals(b); }

    /** Draws what load() found (main thread). */
    private static void drawResult(final Activity a, final LinearLayout col, final String key, final String me, final Loaded l) {
        col.removeAllViews();
        List<LeadPacket> have = l.have;
        if (have.isEmpty()) {
            String kr = key == null || key.indexOf('|') < 0 ? "" : key.substring(0, key.indexOf('|'));      // 0.107.0: the copy that only watched a run has no packet of its own: it waits for the run's straps
            if (!TriGo.isRun(kr)) { col.addView(t(a, "No packet of this run is stored in this copy.", 13, MUT, 400)); return; }
            String tt = LeadText.menuTitle(TriGo.isBridgeRun(kr) ? kr : TriGo.base(kr)); if (tt.isEmpty()) tt = TriGo.runTitle(kr);      // 0.136.0: a Bridge run's title names its site
            col.addView(t(a, tt + (TriGo.site(kr).isEmpty() ? "" : ", chest at " + TriGo.site(kr)) + (TriGo.pair(kr).isEmpty() ? "" : ", chest at " + TriGo.pairText(kr)) + "  ·  straps " + TriGo.names(TriGo.straps(kr)), 15, INK, 500));
            LinearLayout c = card(a);
            c.addView(t(a, LeadStore.waiting(kr, have), 14, GOLD, 600));
            c.addView(t(a, "Each strap's packet arrives a few seconds after its copy has stopped. This card fills in by itself.", 12, MUT, 400), lp(a, -1, -2, 4));
            if (newRun(kr)) c.addView(t(a, NEW_RUN_NOTE, 12, INK, 400), lp(a, -1, -2, 6));      // review fix
            else if (TriGo.isHandRun(kr)) c.addView(t(a, HandText.NEW_RUN_NOTE, 12, INK, 400), lp(a, -1, -2, 6));      // 0.119.0
            // was: else if (TriGo.isBridgeRun(kr)) c.addView(t(a, LB_NEW_RUN_NOTE, 12, INK, 400), lp(a, -1, -2, 6));      // review L      // 0.154.0 PADS (was)
            else if (LeadPads.is(kr)) c.addView(t(a, LeadPads.NEW_RUN_NOTE, 12, INK, 400), lp(a, -1, -2, 6)); else if (TriGo.isBridgeRun(kr)) c.addView(t(a, LB_NEW_RUN_NOTE, 12, INK, 400), lp(a, -1, -2, 6));      // review L      // 0.154.0 PADS
            col.addView(c, lp(a, -1, -2, 10));
            return;
        }
        LeadPacket first = have.get(0); String run = first.run;
        String title = LeadText.menuTitle(TriGo.isBridgeRun(run) ? run : TriGo.base(run)); if (title.isEmpty()) title = TriGo.runTitle(run);      // 0.136.0
        col.addView(t(a, title + (TriGo.site(run).isEmpty() ? "" : ", chest at " + TriGo.site(run)) + (TriGo.pair(run).isEmpty() ? "" : ", chest at " + TriGo.pairText(run)), 15, INK, 500));
        String straps = TriGo.straps(run);      // 0.107.0: the straps of this run only
        col.addView(t(a, new SimpleDateFormat("EEE d MMM, HH:mm:ss", Locale.UK).format(new Date(first.triAt > 0L ? first.triAt : first.startMs)) + "  ·  run " + run + (straps.isEmpty() ? "" : "  ·  strap" + (straps.length() > 1 ? "s " : " ") + TriGo.names(straps)), 12, MUT, 400), lp(a, -1, -2, 3));
        String wait = LeadStore.waiting(run, have);
        if (!wait.isEmpty()) {
            LinearLayout c = card(a);
            c.addView(t(a, wait, 14, GOLD, 600));
            c.addView(t(a, "A strap's packet arrives when its copy has stopped and worked out its beats, a few seconds after the stop. If it stays away, open that copy, tap the Lead runs card on its ECG page, then Send again in the row of this run.", 12, MUT, 400), lp(a, -1, -2, 4));
            if (newRun(run)) c.addView(t(a, NEW_RUN_NOTE, 12, INK, 400), lp(a, -1, -2, 6));      // review fix
            else if (TriGo.isHandRun(run)) c.addView(t(a, HandText.NEW_RUN_NOTE, 12, INK, 400), lp(a, -1, -2, 6));      // 0.119.0
            // was: else if (TriGo.isBridgeRun(run)) c.addView(t(a, LB_NEW_RUN_NOTE, 12, INK, 400), lp(a, -1, -2, 6));      // review L      // 0.154.0 PADS (was)
            else if (LeadPads.is(run)) c.addView(t(a, LeadPads.NEW_RUN_NOTE, 12, INK, 400), lp(a, -1, -2, 6)); else if (TriGo.isBridgeRun(run)) c.addView(t(a, LB_NEW_RUN_NOTE, 12, INK, 400), lp(a, -1, -2, 6));      // review L      // 0.154.0 PADS
            col.addView(c, lp(a, -1, -2, 10));
        }
        for (LeadPacket p : have) col.addView(t(a, HandLeads.isFloor(p.role) ? HandText.floorPacketLine(p) : LeadText.packetLine(p), 12.5f, INK, 400), lp(a, -1, -2, 8));      // 0.119.0: a floor packet has no lead
        if (l.own) {
            TextView again = button(a, "Send strap " + me + " again", false);
            again.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { sendAgain(a, key); } });
            LinearLayout.LayoutParams al = new LinearLayout.LayoutParams(-2, dp(a, 42)); al.topMargin = dp(a, 10); col.addView(again, al);
        }
        if (l.same != null) drawSame(a, col, l);      // 0.114.0: run L8
        if (l.gold != null || l.floor != null || l.chest != null) drawHand(a, col, l);      // 0.119.0: L9, L10, L12
        if (l.bridge != null) drawBridge(a, col, l);      // 0.136.0: LBV1 .. LBV6
        if (l.r != null) {
            SixLead.Result r = l.r;
            // 0.108.0 (I7): with stored strap gains the card holds two results, as recorded (r) and gain-corrected (rc); a tap on the gain card swaps which one is big, the panels and lines follow it
            final android.content.SharedPreferences sp = a.getSharedPreferences(LeadRun.PREFS, Context.MODE_PRIVATE);
            final boolean big = l.rc != null && sp.getBoolean(BIG_KEY, false);
            SixLead.Result shown = big ? l.rc : r;
            String head = LeadText.headline(shown);
            if (!head.isEmpty() || l.gains != null || !l.gainsNote.isEmpty()) {
                LinearLayout hc = card(a);
                TextView cap = t(a, l.rc == null ? "THIS RUN" : big ? "GAIN-CORRECTED: EACH STRAP DIVIDED BY ITS GAIN AGAINST A" : "AS RECORDED", 11, l.rc != null && big ? TEAL : MUT, 400); cap.setLetterSpacing(0.12f); hc.addView(cap);
                if (!head.isEmpty()) hc.addView(t(a, head, 22, INK, 500), lp(a, -1, -2, 4));
                if (l.rc != null) {
                    String oh = LeadText.headline(big ? r : l.rc);
                    hc.addView(t(a, (big ? "As recorded:  " : "Gain-corrected:  ") + (oh.isEmpty() ? "-" : oh), 14, MUT, 400), lp(a, -1, -2, 6));
                    hc.addView(t(a, LeadGains.line(l.gains) + ". Divided here: " + LeadGains.usedLine(l.ps, l.div) + ". The stored packets are not changed.", 12, MUT, 400), lp(a, -1, -2, 6));
                    hc.addView(t(a, "Tap to show the " + (big ? "values as recorded" : "gain-corrected values") + " big", 12.5f, BLUE, 500), lp(a, -1, -2, 8));
                    hc.setContentDescription((big ? "Gain-corrected values shown big. " : "Values as recorded shown big. ") + head + ". Double-tap to swap.");
                    hc.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) {
                        try { sp.edit().putBoolean(BIG_KEY, !big).apply(); drawResult(a, col, key, me, l); } catch (Throwable ignored) { }
                    } });
                } else if (l.gains != null && r.closure) {
                    hc.addView(t(a, LeadGains.line(l.gains) + "  ·  " + l.gainsNote, 12.5f, TEAL, 500), lp(a, -1, -2, 6));
                } else if (!l.gainsNote.isEmpty()) hc.addView(t(a, l.gainsNote, 12, MUT, 400), lp(a, -1, -2, 6));
                col.addView(hc, lp(a, -1, -2, 12));
            }
            if (shown.leads != null && !shown.leads.isEmpty()) {
                List<String> names = new ArrayList<>(); List<float[]> beats = new ArrayList<>(); List<Boolean> measured = new ArrayList<>();
                for (Map.Entry<String, float[]> e : shown.leads.entrySet()) { names.add(e.getKey()); beats.add(e.getValue()); measured.add("measured".equals(shown.kind == null ? null : shown.kind.get(e.getKey()))); }
                Panels pv = new Panels(a, names, beats, measured, shown.pre);
                int rows = (names.size() + 2) / 3;
                col.addView(pv, lp(a, -1, dp(a, 26 + 118 * rows), 12));
                col.addView(t(a, "Averaged beats" + (big ? ", gain-corrected" : "") + ", one scale for all panels. Solid line: measured by a strap. Dotted line: worked out from the measured ones. " + ScaleSetting.status(), 11, MUT, 400), lp(a, -1, -2, 4));
            }
            for (String s : (big ? l.linesC : l.lines)) col.addView(t(a, s, 13, INK, 400), lp(a, -1, -2, 8));
            if (r.problems != null && !r.problems.isEmpty()) {
                LinearLayout c = card(a);
                TextView cap = t(a, "CHECK", 11, GOLD, 600); cap.setLetterSpacing(0.12f); c.addView(cap);
                for (String s : r.problems) c.addView(t(a, s, 12.5f, INK, 400), lp(a, -1, -2, 6));
                col.addView(c, lp(a, -1, -2, 12));
            }
        }
        if (l.h10 != null && !CopyB.B) { try { drawH10(a, col, l); } catch (Throwable ignored) { } }      // 0.143.0: the straps with copy A's Polar H10
        if (l.comb != null && !CopyB.B) { try { drawCombined(a, col, l); } catch (Throwable ignored) { } }      // 0.144.0 COMBINED: one combined ECG from the straps
        // 0.108.0 (I4): contact quality of this run, then the earlier runs of the same code
        if (l.contact != null && !l.contact.lines.isEmpty()) {
            LinearLayout c = card(a);
            TextView cap = t(a, "CONTACT QUALITY", 11, MUT, 400); cap.setLetterSpacing(0.12f); c.addView(cap);
            for (String s : l.contact.flags) c.addView(t(a, s, 13.5f, GOLD, 600), lp(a, -1, -2, 6));
            for (String s : l.contact.lines) c.addView(t(a, s, 12.5f, INK, 400), lp(a, -1, -2, 6));
            c.addView(t(a, "Contact = share of samples with electrode contact. R spread = the IQR of the single-beat R divided by its median; usual = the median of this strap's R spread on the same lead in its earlier runs.", 11, MUT, 400), lp(a, -1, -2, 6));
            col.addView(c, lp(a, -1, -2, 12));
        }
        {
            TextView cap = t(a, "YOUR EARLIER " + first.run + " RUNS", 11, MUT, 400); cap.setLetterSpacing(0.12f); col.addView(cap, lp(a, -1, -2, 16));
            if (!l.band150.isEmpty()) col.addView(t(a, l.band150, 12.5f, INK, 400), lp(a, -1, -2, 4));      // 0.150.0 X3: his own spread band before the rows
            if (l.rows == null || l.rows.isEmpty()) col.addView(t(a, "None in this copy yet.", 12, MUT, 400), lp(a, -1, -2, 4));
            else {
                LinearLayout c = card(a);
                for (int i = 0; i < l.rows.size(); i++) {
                    LeadHistory.Row w = l.rows.get(i);
                    c.addView(t(a, LeadHistory.rowHead(w), 12.5f, INK, 500), lp(a, -1, -2, i == 0 ? 0 : 10));
                    c.addView(t(a, LeadHistory.rowStraps(w), 11.5f, MUT, 400), lp(a, -1, -2, 2));
                }
                col.addView(c, lp(a, -1, -2, 6));
            }
        }
        // 0.151.0 RUNCHECK begin
        if (!CopyB.B && !CopyB.H) {
            String[] ck = null; try { ck = RunCheckLog.ofKey(a, key); } catch (Throwable ignored) { }
            if (ck != null) {
                LinearLayout c = card(a);
                TextView cap = t(a, "AGAINST THE RUN BEFORE", 11, MUT, 400); cap.setLetterSpacing(0.12f); c.addView(cap);
                c.addView(t(a, ck[0], 13.5f, INK, 500), lp(a, -1, -2, 6));
                final String code = first.run;
                // was: if ("1".equals(ck[1]) && RunsToDo.stepIds().contains(ck[2])) c.addView(t(a, "To repeat it, start it again from Runs to do.", 12.5f, GOLD, 500), lp(a, -1, -2, 6));      // 0.154.0 PADS (was)
                if ("1".equals(ck[1]) && (LeadPads.is(code) || LeadPads.runStep(ck[2]))) c.addView(t(a, "To repeat it, start it again from the gel-pad session.", 12.5f, GOLD, 500), lp(a, -1, -2, 6)); else if ("1".equals(ck[1]) && RunsToDo.stepIds().contains(ck[2])) c.addView(t(a, "To repeat it, start it again from Runs to do.", 12.5f, GOLD, 500), lp(a, -1, -2, 6));      // 0.154.0 PADS
                else if ("1".equals(ck[1])) {
                    TextView go = button(a, "Repeat " + LeadNext.shortCode(code) + "  ›", false);
                    go.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { LeadPage.wantCode = code; LeadPage.fromResult(a); } });
                    LinearLayout.LayoutParams gl = new LinearLayout.LayoutParams(-2, dp(a, 42)); gl.topMargin = dp(a, 10); c.addView(go, gl);
                }
                col.addView(c, lp(a, -1, -2, 12));
            }
        }
        // 0.151.0 RUNCHECK end
        if (l.next != null && !l.next.code.isEmpty() && !CopyB.B) {      // 0.123.0 (LEADUX): every packet is in: the most useful next run, and the set's next run
            LinearLayout c = card(a);
            TextView cap = t(a, "NEXT RUN", 11, TEAL, 600); cap.setLetterSpacing(0.12f); c.addView(cap);
            final String setNext = LeadPage.setNext();
            // was: c.addView(t(a, setNext.isEmpty() ? LeadNext.line(l.next) : "Your set: " + LeadNext.shortCode(setNext) + "  ·  " + LeadNext.title(setNext) + "  ·  " + LeadPage.setLeftText(), 13.5f, INK, 500), lp(a, -1, -2, 6));      // 0.151.1 ASK (was)
            c.addView(t(a, setNext.isEmpty() ? RunsAskStore.line(a) : "Your set: " + LeadNext.shortCode(setNext) + "  ·  " + LeadNext.title(setNext) + "  ·  " + LeadPage.setLeftText(), 13.5f, INK, 500), lp(a, -1, -2, 6));      // 0.151.1 ASK
            TextView go = button(a, setNext.isEmpty() ? "Open Lead runs  ›" : "Continue the set  ›", true);
            go.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { LeadPage.fromResult(a); } });
            LinearLayout.LayoutParams gl = new LinearLayout.LayoutParams(-2, dp(a, 42)); gl.topMargin = dp(a, 10); c.addView(go, gl);
            col.addView(c, lp(a, -1, -2, 12));
        }
        // 0.154.0 PADS begin
        for (String x : l.waves154) col.addView(t(a, x, 13, INK, 400), lp(a, -1, -2, 8));
        if (l.padBack && !CopyB.B) {
            LinearLayout c = card(a);
            TextView cap = t(a, "NEXT", 11, TEAL, 600); cap.setLetterSpacing(0.12f); c.addView(cap);
            c.addView(t(a, "The next run is on the session's own screen.", 13.5f, INK, 500), lp(a, -1, -2, 6));
            TextView go = button(a, "Back to the gel-pad session  ›", true);
            go.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { LeadPadsPage.wantBack(); LeadPage.fromResult(a); } });
            LinearLayout.LayoutParams gl = new LinearLayout.LayoutParams(-2, dp(a, 42)); gl.topMargin = dp(a, 10); c.addView(go, gl);
            col.addView(c, lp(a, -1, -2, 12));
        }
        // 0.154.0 PADS end
        if (!l.lbHint.isEmpty() && !CopyB.B) {      // 0.136.0: a Bridge run: the evening's next run and the way back to the procedure
            LinearLayout c = card(a);
            TextView cap = t(a, "NEXT TONIGHT", 11, TEAL, 600); cap.setLetterSpacing(0.12f); c.addView(cap);
            c.addView(t(a, l.lbHint, 13.5f, INK, 500), lp(a, -1, -2, 6));
            TextView go = button(a, "Back to the 4-device evening  ›", true);
            go.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { LeadPage.wantEvening(); LeadPage.fromResult(a); } });
            LinearLayout.LayoutParams gl = new LinearLayout.LayoutParams(-2, dp(a, 42)); gl.topMargin = dp(a, 10); c.addView(go, gl);
            col.addView(c, lp(a, -1, -2, 12));
        }
        col.addView(t(a, "Research display from wrist straps, not a 12-lead ECG and not a diagnosis.", 11, MUT, 400), lp(a, -1, -2, 12));
    }

    /** 0.136.0: the card of a Bridge run (main thread): the limb ratio and axis big, the panels (A + C limb leads, B raw), the lines, the CHECK card. */
    private static void drawBridge(Activity a, LinearLayout col, Loaded l) {
        LeadBridge.Result r = l.bridge; String k = r.site.isEmpty() ? "V" : r.site;
        LinearLayout hc = card(a);
        // was: TextView cap = t(a, "BRIDGE, LYING DOWN: LIMB LEADS FROM A + C, CHEST " + k + " FROM B (RAW)", 11, MUT, 400); cap.setLetterSpacing(0.12f); hc.addView(cap);      // 0.154.0 PADS (was)
        TextView cap = t(a, LeadPads.is(r.run) ? "GEL PADS, LYING DOWN: LEADS I AND III FROM A + C, " + LeadPads.lead(r.run).toUpperCase(Locale.UK) + " FROM B" : "BRIDGE, LYING DOWN: LIMB LEADS FROM A + C, CHEST " + k + " FROM B (RAW)", 11, MUT, 400); cap.setLetterSpacing(0.12f); hc.addView(cap);      // 0.154.0 PADS
        String head = LeadBridge.headline(r);
        hc.addView(t(a, head.isEmpty() ? "No limb result: see CHECK" : head, 22, INK, 500), lp(a, -1, -2, 4));
        // was: hc.addView(t(a, "B is shown raw: " + k + " minus RA (" + LeadBridge.NOT_WILSON + ").", 12.5f, GOLD, 500), lp(a, -1, -2, 6));      // 0.154.0 PADS (was)
        // was: hc.addView(t(a, LeadPads.is(r.run) ? "Strap B shows " + LeadPads.lead(r.run) + ", as recorded." : "B is shown raw: " + k + " minus RA (" + LeadBridge.NOT_WILSON + ").", 12.5f, GOLD, 500), lp(a, -1, -2, 6));      // 0.154.0 PADS      // 0.155.0 WORDS (was)
        hc.addView(t(a, LeadPads.is(r.run) ? "Strap B shows " + LeadPads.lead(r.run).replace("minus RA", "against the right arm") + ", as recorded." : "B is shown raw: " + k + " minus RA (" + LeadBridge.NOT_WILSON + ").", 12.5f, GOLD, 500), lp(a, -1, -2, 6));      // 0.154.0 PADS      // 0.155.0 WORDS
        col.addView(hc, lp(a, -1, -2, 12));
        if (!r.leads.isEmpty()) {
            List<String> names = new ArrayList<>(); List<float[]> beats = new ArrayList<>(); List<Boolean> measured = new ArrayList<>();
            for (Map.Entry<String, float[]> e : r.leads.entrySet()) { names.add(e.getKey()); beats.add(e.getValue()); measured.add(!"derived".equals(r.kind.get(e.getKey()))); }
            Panels pv = new Panels(a, names, beats, measured, r.pre);
            col.addView(pv, lp(a, -1, dp(a, 26 + 118 * ((names.size() + 2) / 3)), 12));
            // was: col.addView(t(a, "Averaged beats, one scale for all panels" + ScaleSetting.tag() + ". Solid: measured (I by A, III by C, " + r.bName + " by B). Dotted: worked out (II, aVR, aVL, aVF). B's beat is laid at its own beat mark, not time-aligned: the straps' clocks differ; lbscore.py aligns them from the shared-contact noise and the 2 s press.", 11, MUT, 400), lp(a, -1, -2, 4));      // 0.154.0 PADS (was)
            col.addView(t(a, "Averaged beats, one scale for all panels" + ScaleSetting.tag() + ". Solid: measured (I by A, III by C, " + r.bName + " by B). Dotted: worked out (II, aVR, aVL, aVF). B's beat is laid at its own beat mark, not time-aligned: the straps' clocks differ; " + (LeadPads.is(r.run) ? "they are lined up from what you send." : "lbscore.py aligns them from the shared-contact noise and the 2 s press."), 11, MUT, 400), lp(a, -1, -2, 4));      // 0.154.0 PADS
        }
        if (l.lines != null) for (String x : l.lines) { TextView tv = t(a, x, 13, INK, 400); if (x.startsWith(LeadBridge.LBSCORE_LINE.substring(0, 20))) tv.setTextIsSelectable(true); col.addView(tv, lp(a, -1, -2, 8)); }
        if (!r.problems.isEmpty()) {
            LinearLayout c = card(a);
            TextView ck = t(a, "CHECK", 11, GOLD, 600); ck.setLetterSpacing(0.12f); c.addView(ck);
            for (String x : r.problems) c.addView(t(a, x, 12.5f, INK, 400), lp(a, -1, -2, 6));
            col.addView(c, lp(a, -1, -2, 12));
        }
    }

    /** 0.143.0: STRAPS WITH THE H10 (main thread, copy A): the overlay of the averaged beats on the H10's median beat, the 5 s strip with its two buttons, the lines and the note; one line when not worked out. */
    private static void drawH10(Activity a, LinearLayout col, Loaded l) {
        TextView cap = t(a, "STRAPS WITH THE H10", 11, MUT, 400); cap.setLetterSpacing(0.12f); col.addView(cap, lp(a, -1, -2, 16));
        List<String> lines = l.h10Lines == null ? new ArrayList<String>() : l.h10Lines;
        if (!l.h10.ok) { col.addView(t(a, lines.isEmpty() ? "H10: not worked out." : lines.get(0), 12.5f, MUT, 400), lp(a, -1, -2, 6)); return; }
        List<String> names = new ArrayList<>(), letters = new ArrayList<>();
        if (l.h10Names != null) for (int i = 0; i < l.h10Names.length; i++) { names.add(l.h10Names[i]); letters.add(l.h10Letters != null && i < l.h10Letters.length ? l.h10Letters[i] : ""); }
        String tag = ScaleSetting.tag();
        LeadH10View ov = LeadH10View.overlay(a, l.h10, names, letters, l.h10Beats == null ? new ArrayList<float[]>() : l.h10Beats, l.h10Pre, l.h10Anchor, tag);
        col.addView(ov, lp(a, -1, dp(a, 220), 8));
        final LeadH10View st = LeadH10View.strip(a, l.h10, l.h10Lanes, l.h10RunS, tag);
        double mid = LeadH10.median(l.h10.rH);
        st.setStart(Double.isNaN(mid) ? st.minStart() : mid - 2.0);      // the middle of the run
        col.addView(st, lp(a, -1, dp(a, 70 * st.rows() + 24), 8));
        LinearLayout row = new LinearLayout(a); row.setOrientation(LinearLayout.HORIZONTAL); row.setGravity(Gravity.CENTER_VERTICAL);
        TextView back = t(a, "‹ 5 s", 14, BLUE, 600), fwd = t(a, "5 s ›", 14, BLUE, 600);
        back.setPadding(dp(a, 4), dp(a, 10), dp(a, 16), dp(a, 10)); fwd.setPadding(dp(a, 16), dp(a, 10), dp(a, 4), dp(a, 10));
        back.setContentDescription("Strip 5 seconds earlier"); fwd.setContentDescription("Strip 5 seconds later");
        back.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { st.setStart(st.start() - LeadH10View.WIN_S); } });
        fwd.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { st.setStart(st.start() + LeadH10View.WIN_S); } });
        row.addView(back, new LinearLayout.LayoutParams(-2, -2));
        row.addView(new View(a), new LinearLayout.LayoutParams(0, 1, 1f));
        row.addView(fwd, new LinearLayout.LayoutParams(-2, -2));
        col.addView(row, lp(a, -1, -2, 2));
        for (String s : lines) col.addView(t(a, s, 12.5f, INK, 400), lp(a, -1, -2, 6));
        col.addView(t(a, "Research display, not a diagnosis. H10 = copy A's own recording of the same minutes.", 11, MUT, 400), lp(a, -1, -2, 6));
    }

    /** 0.114.0: the gain match card of run L8 (main thread): the ratios big, the 2 % line, the aligned averaged beats, the lines, the CHECK card. Ratios only: no microvolt figure without ScaleSetting.tag(). */
    private static void drawSame(Activity a, LinearLayout col, Loaded l) {
        SixLead.Same s = l.same;
        LinearLayout hc = card(a);
        TextView cap = t(a, "GAIN MATCH: EACH STRAP AGAINST STRAP " + (s.anchor >= 0 ? s.letters[s.anchor] : "A") + ", SAME LEAD", 11, MUT, 400); cap.setLetterSpacing(0.12f); hc.addView(cap);
        String head = LeadText.sameHeadline(s);
        hc.addView(t(a, head.isEmpty() ? "No ratio: see CHECK" : head, 22, INK, 500), lp(a, -1, -2, 4));
        if (!Double.isNaN(s.maxDiffPct)) hc.addView(t(a, s.maxDiffPct <= SixLead.AGREE_PCT ? String.format(Locale.UK, "Agree within 2 %% (largest difference %.1f %%)", s.maxDiffPct) : String.format(Locale.UK, "Do NOT agree within 2 %% (largest difference %.1f %%)", s.maxDiffPct), 14, s.maxDiffPct <= SixLead.AGREE_PCT ? TEAL : GOLD, 600), lp(a, -1, -2, 6));
        hc.addView(t(a, "Least squares over the QRS of the aligned averaged beats. Shown only: later six-lead results keep using the closure gains (L5 / L7).", 12, MUT, 400), lp(a, -1, -2, 6));
        col.addView(hc, lp(a, -1, -2, 12));
        if (s.leads != null && !s.leads.isEmpty()) {
            List<String> names = new ArrayList<>(); List<float[]> beats = new ArrayList<>(); List<Boolean> measured = new ArrayList<>();
            for (Map.Entry<String, float[]> e : s.leads.entrySet()) { names.add(e.getKey()); beats.add(e.getValue()); measured.add(true); }
            Panels pv = new Panels(a, names, beats, measured, s.pre);
            col.addView(pv, lp(a, -1, dp(a, 26 + 118 * ((names.size() + 2) / 3)), 12));
            col.addView(t(a, "Averaged beats of each strap, turned upright and laid over strap A's, one scale for all panels" + ScaleSetting.tag() + ".", 11, MUT, 400), lp(a, -1, -2, 4));
        }
        if (l.lines != null) for (String x : l.lines) col.addView(t(a, x, 13, INK, 400), lp(a, -1, -2, 8));
        if (l.armLines != null && !l.armLines.isEmpty()) {      // 0.119.0: run L11, the noise against the newest L8 (fingertip) run and the long-reading tip
            LinearLayout nc = card(a);
            TextView nk = t(a, "NOISE: FOREARMS AGAINST FINGERTIPS", 11, MUT, 400); nk.setLetterSpacing(0.12f); nc.addView(nk);
            for (String x : l.armLines) nc.addView(t(a, x, HandText.TIP.equals(x) ? 13.5f : 12.5f, HandText.TIP.equals(x) ? TEAL : INK, HandText.TIP.equals(x) ? 600 : 400), lp(a, -1, -2, 6));
            col.addView(nc, lp(a, -1, -2, 12));
        }
        if (s.problems != null && !s.problems.isEmpty()) {
            LinearLayout c = card(a);
            TextView ck = t(a, "CHECK", 11, GOLD, 600); ck.setLetterSpacing(0.12f); c.addView(ck);
            for (String x : s.problems) c.addView(t(a, x, 12.5f, INK, 400), lp(a, -1, -2, 6));
            col.addView(c, lp(a, -1, -2, 12));
        }
    }

    /** 0.119.0: the card of L9, L10 or L12 (main thread): the big line, the panels, the lines, the CHECK card. */
    private static void drawHand(Activity a, LinearLayout col, Loaded l) {
        String cap, head, note; List<String> problems; Map<String, float[]> leads; int pre; Map<String, float[]> second = null;
        if (l.gold != null) { cap = "GOLDBERGER aVF: STRAP " + (l.gold.lc.isEmpty() ? "C" : l.gold.lc) + "'S CLASP BETWEEN THE ARMS"; head = HandText.goldHeadline(l.gold); note = "C = III + w x I: w is the RIGHT fingertip's share of the clasp (0.50 = Goldberger's aVF). Least squares over the QRS of the aligned averaged beats."; problems = l.gold.problems; leads = l.gold.leads; pre = l.gold.pre; }
        else if (l.floor != null) { cap = "THE FLOOR: LEG AGAINST LEG, NO FINGER"; head = HandText.floorHeadline(l.floor); note = "Noise = the trace minus the averaged beat at every beat, median over 10 s blocks with contact. The floor straps' traces are averaged on strap " + (l.floor.la.isEmpty() ? "A" : l.floor.la) + "'s beats."; problems = l.floor.problems; leads = l.floor.leads; pre = l.floor.pre; second = l.floor.floorLeads; }
        else { cap = "CHEST LEADS, NO WIRE (WILSON)"; head = HandText.chestHeadline(l.chest); note = "Wilson V = B - (2 I + III) / 3 (pod against the right arm) and C - (III - I) / 3 (against the left arm); lead I from this run, lead III from your limb run of the day."; problems = l.chest.problems; leads = l.chest.leads; pre = l.chest.pre; }
        LinearLayout hc = card(a);
        TextView ck = t(a, cap, 11, MUT, 400); ck.setLetterSpacing(0.12f); hc.addView(ck);
        hc.addView(t(a, head.isEmpty() ? "No result: see CHECK" : head, 20, INK, 500), lp(a, -1, -2, 4));
        hc.addView(t(a, note, 12, MUT, 400), lp(a, -1, -2, 6));
        col.addView(hc, lp(a, -1, -2, 12));
        if (leads != null && !leads.isEmpty()) addPanels(a, col, leads, pre, l.chest != null, l.chest != null ? "Averaged beats, one scale for all panels" + ScaleSetting.tag() + ". Solid: measured in this run (lead I). Dotted: lead III from the limb run, the chest leads worked out (Wilson)." : "Averaged beats, one scale for all panels" + ScaleSetting.tag() + ". Dotted: worked out from the measured ones.");
        if (second != null && !second.isEmpty()) addPanels(a, col, second, 200, false, "The floor straps' traces averaged on strap " + l.floor.la + "'s beats, on their own scale" + ScaleSetting.tag() + ".");
        if (l.lines != null) for (String x : l.lines) col.addView(t(a, x, 13, INK, 400), lp(a, -1, -2, 8));
        if (problems != null && !problems.isEmpty()) {
            LinearLayout c = card(a);
            TextView k = t(a, "CHECK", 11, GOLD, 600); k.setLetterSpacing(0.12f); c.addView(k);
            for (String x : problems) c.addView(t(a, x, 12.5f, INK, 400), lp(a, -1, -2, 6));
            col.addView(c, lp(a, -1, -2, 12));
        }
    }

    /** onlyI = only lead I is measured in this run (L12); otherwise a name with "+" is worked out (dotted), the rest measured. */
    private static void addPanels(Activity a, LinearLayout col, Map<String, float[]> leads, int pre, boolean onlyI, String caption) {
        List<String> names = new ArrayList<>(); List<float[]> beats = new ArrayList<>(); List<Boolean> measured = new ArrayList<>();
        for (Map.Entry<String, float[]> e : leads.entrySet()) { names.add(e.getKey()); beats.add(e.getValue()); measured.add(onlyI ? "I".equals(e.getKey()) : !e.getKey().contains("+")); }
        Panels pv = new Panels(a, names, beats, measured, pre);
        col.addView(pv, lp(a, -1, dp(a, 26 + 118 * ((names.size() + 2) / 3)), 12));
        col.addView(t(a, caption, 11, MUT, 400), lp(a, -1, -2, 4));
    }

    /** 0.108.0: the pref that says which result is big when stored strap gains apply (true = gain-corrected). */
    static final String BIG_KEY = "lead_gain_corr_big";

    // ------------------------------------------------------------------ All reports: the line under a lead run's reading
    private static List<LeadPacket> ownCache; private static long ownCacheMs; private static boolean ownLoading;      // the list is filled row by row: this copy's packets are read once for it, not once a row
    private static final List<Object[]> ownWait = new ArrayList<>();      // main thread only: the rows that wait for that read { weak activity, weak row, reading start }
    static void tagRow(final NewLookActivity a, LinearLayout mid, long unix) {
        long now = System.currentTimeMillis();
        if (ownCache != null && now - ownCacheMs <= 3000L && now >= ownCacheMs) { addTag(a, mid, unix, ownCache); return; }
        ownWait.add(new Object[] { new WeakReference<>(a), new WeakReference<>(mid), unix });
        if (ownLoading) return;
        ownLoading = true;
        final File dir = LeadLink.dir(a); final String me = LeadLink.letter(a);
        new Thread(new Runnable() { @Override public void run() {      // review fix: the packet files are read off the main thread; the rows get their line when the list is in
            List<LeadPacket> l; try { l = LeadStore.ofLetter(dir, me, LeadStore.KEEP); } catch (Throwable e) { l = new ArrayList<>(); }
            final List<LeadPacket> got = l;
            new android.os.Handler(android.os.Looper.getMainLooper()).post(new Runnable() { @Override @SuppressWarnings("unchecked") public void run() {
                ownCache = got; ownCacheMs = System.currentTimeMillis(); ownLoading = false;
                List<Object[]> w = new ArrayList<>(ownWait); ownWait.clear();
                for (Object[] o : w) {
                    try { NewLookActivity act = ((WeakReference<NewLookActivity>) o[0]).get(); LinearLayout row = ((WeakReference<LinearLayout>) o[1]).get(); if (act != null && row != null && !act.isFinishing() && !act.isDestroyed()) addTag(act, row, (Long) o[2], got); } catch (Throwable ignored) { }
                }
            } });
        } }, "lead-rows").start();
    }

    private static void addTag(final NewLookActivity a, LinearLayout mid, long unix, List<LeadPacket> own) {
        LeadPacket hit = null;
        for (LeadPacket p : own) if (Math.abs(p.startMs - unix * 1000L) <= 30000L) { hit = p; break; }
        if (hit == null) return;
        final String key = hit.key();
        TextView x = t(a, "Lead run " + hit.run + "  ·  " + LeadText.leadName(hit.role) + "  ·  result  ›", 13, BLUE, 500);
        x.setPadding(0, dp(a, 6), dp(a, 8), dp(a, 2));
        x.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { openResult(a, key); } });
        mid.addView(x, new LinearLayout.LayoutParams(-2, -2));
    }

    // ------------------------------------------------------------------ the panels
    /** Small averaged-beat panels, three in a row, all on ONE microvolt scale (the scale bar in the first panel), 300 ms before to 500 ms after the lead-I apex. */
    static final class Panels extends View {
        private final List<String> names; private final List<float[]> beats; private final List<Boolean> measured; private final int pre;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); private final Path path = new Path();
        private static final int BEFORE = 150, AFTER = 250;      // samples at 500 Hz
        Panels(Context c, List<String> names, List<float[]> beats, List<Boolean> measured, int pre) {
            super(c); this.names = names; this.beats = beats; this.measured = measured; this.pre = pre;
            StringBuilder sb = new StringBuilder("Averaged beats of the leads "); for (String s : names) sb.append(s).append(", "); setContentDescription(sb.append("on one scale.").toString());
        }
        private float d(float v) { return HealthViews.dp(getContext(), v); }
        @Override protected void onDraw(Canvas cv) {
            int n = names.size(); if (n == 0) return;
            float lo = 0, hi = 0;
            for (float[] b : beats) for (int i = Math.max(0, pre - BEFORE); i < Math.min(b.length, pre + AFTER); i++) { if (b[i] < lo) lo = b[i]; if (b[i] > hi) hi = b[i]; }
            if (hi - lo < 50f) { hi += 25f; lo -= 25f; }
            float padV = (hi - lo) * 0.08f; lo -= padV; hi += padV;
            int rows = (n + 2) / 3; float w = getWidth(), top0 = d(4), gap = d(8), cw = (w - 2 * gap) / 3f, ch = (getHeight() - top0 - d(22) - (rows - 1) * gap) / rows;
            p.setTypeface(HealthViews.font(getContext(), 400));
            for (int k = 0; k < n; k++) {
                float x0 = (k % 3) * (cw + gap), y0 = top0 + (k / 3) * (ch + gap); float[] b = beats.get(k);
                p.setPathEffect(null); p.setStyle(Paint.Style.FILL); p.setColor(0xFF0D1015); cv.drawRoundRect(x0, y0, x0 + cw, y0 + ch, d(10), d(10), p);
                float padX = d(6), pt = y0 + d(18), pb = y0 + ch - d(6), pw = cw - 2 * padX, ph = pb - pt;
                float yz = pb - (0 - lo) / (hi - lo) * ph, xr = x0 + padX + BEFORE * pw / (BEFORE + AFTER);
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1f, d(0.6f))); p.setColor(0x33FFFFFF); cv.drawLine(x0 + padX, yz, x0 + cw - padX, yz, p);
                p.setColor(0x14FFFFFF); cv.drawLine(xr, pt, xr, pb, p);
                path.reset(); boolean pen = false;
                for (int i = -BEFORE; i < AFTER; i++) { int ix = pre + i; if (ix < 0 || ix >= b.length) { pen = false; continue; } float x = x0 + padX + (i + BEFORE) * pw / (BEFORE + AFTER), y = pb - (b[ix] - lo) / (hi - lo) * ph; if (pen) path.lineTo(x, y); else { path.moveTo(x, y); pen = true; } }
                boolean meas = measured.get(k);
                p.setStrokeWidth(d(1.6f)); p.setStrokeJoin(Paint.Join.ROUND); p.setColor(meas ? GOLD : TEAL); p.setPathEffect(meas ? null : new android.graphics.DashPathEffect(new float[] { d(1.5f), d(2.5f) }, 0)); cv.drawPath(path, p); p.setPathEffect(null);
                p.setStyle(Paint.Style.FILL); p.setTextAlign(Paint.Align.LEFT); p.setTextSize(d(12)); p.setColor(INK); cv.drawText(names.get(k), x0 + padX, y0 + d(14), p);
                if (k == 0) {      // the one scale bar
                    float bar = LeadText.barUv(hi - lo), bh = bar / (hi - lo) * ph, bx = x0 + cw - padX - d(2);
                    p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(d(1.4f)); p.setColor(MUT); cv.drawLine(bx, pt, bx, pt + bh, p);
                    p.setStyle(Paint.Style.FILL); p.setTextAlign(Paint.Align.RIGHT); p.setTextSize(d(9.5f)); cv.drawText(bar >= 1000 ? String.format(Locale.UK, "%.0f mV", bar / 1000f) : String.format(Locale.UK, "%.0f uV", bar), bx - d(4), pt + d(9), p);
                }
            }
            p.setStyle(Paint.Style.FILL); p.setColor(MUT); p.setTextAlign(Paint.Align.LEFT); p.setTextSize(d(10));
            cv.drawText("Each panel: 300 ms before to 500 ms after the peak of lead I (the upright line).", 0, getHeight() - d(6), p);
        }
    }
}
