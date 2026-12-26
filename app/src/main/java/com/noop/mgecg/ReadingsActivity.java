package com.noop.mgecg;

// FILE VERSION 0.151.0 (23 Dec 2026): (TAGAFTER) the press-and-hold sheet has the tag chips After exercise / Sitting / Lying / Standing.
// FILE VERSION 0.148.0 (21 Dec 2026): (L) the Readings library (his word, 21 Dec 19:44): the compact row (time, duration, type and TEST badges, tag; rhythm, the strap's verdict, early beats; QTcF, R, cuff, position; the app's test suggestion in gold), status chips Real readings / Tests & lab / Suggested tests and, when they differ, position / strap verdict / strap chips (ReadingsLib.More, the grid and the list follow them); the lead-run readings of one sitting on ONE session card with every strap's packet and the H10 under each run; press and hold: Mark as test or lab run / Take the mark off (note user_test: out of every usual and the Trends series, LabMark.whyNotes) and, in Research mode, Share this reading (page + data zip); 'Send day' and 'Send these' (Research) = one zip of the readings with a manifest (RunsZip). The ECG bar's NEW badge and gold outline (0.131.0) work on session rows too. Nothing measured or judged here.
// FILE VERSION 0.129.0 (10 Dec 2026): (SAFEKEEP) Delete on a reading is now "Take off the list": the report moves into files/removed (SafeKeep.setAside), kept and backed up; nothing is deleted.
// FILE VERSION 0.123.0 (7 Dec 2026, READUX): NEW. The Readings page (his pick of mock-ups B1 + B2, 7 Dec 20:38), opened from the ECG tab's 'All readings' card (and the older
//   screens' 'All readings' button). TOP: three shelves Ordinary / Lead runs / Lab, each with its count and a grade bar (share A-B); the grid of time of day (Morning 04-11, Day 11-17,
//   Evening 17-22, Night 22-04, phone's clock) x the reading tag (Table, Couch, Lying, Standing, After exercise, No tag), counts show the gaps, a tap on a cell filters.
//   BELOW: search (run code, tag, date, time, where, strap position, rhythm, the report's first heart sentence), type tabs with counts, chips (Grade A-B, Has cuff, the four times,
//   the tags), 'n of N shown · Clear filters', the readings by day: summary dot (hollow before 0.117.0), time, type badge (ECG / L7 / LS / LAB A), tag, bpm, grade,
//   QTcF · R · cuff before -> after, and for a lead run this copy holds a packet of, the line that opens the run's result card. ONE filter state (ReadingsIndex.Filter).
//   Every action the earlier lists had: tap = open the report; press and hold = Open report, Share PDF, Full PDF report (the Pro PDF), Send (Research mode, as on the ECG tab),
//   the lead run's result, Delete (the report file, as All reports did). Rows are read on a worker thread and kept (ReadingsData); nothing here measures or judges.

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.text.style.AbsoluteSizeSpan;
import android.text.style.ForegroundColorSpan;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

import static com.noop.mgecg.HealthViews.*;

public class ReadingsActivity extends Activity {

    /** Shelf / badge colours: Ordinary gold, Lead runs violet, Lab blue; the grid of every type teal. */
    static final int[] KIND_COL = { GOLD, VIOLET, BLUE };
    static final int ALL_COL = TEAL, DARK = 0xFF07090C, B_GREEN = 0xFF3BAE7C;
    static final int PAGE = 150;      // rows drawn at once; 'Show more' adds the next
    static final float[] TAB_W = { 0.8f, 1.15f, 1.25f, 0.8f };      // All, Ordinary, Lead runs, Lab: by the length of the word
    static final int GRID_LABEL = 104;      // dp of the tag column ('After exercise' at 13.5 sp)

    /** The numbers line breaks only between its parts ("QTcF 360 · R 1.25 mV" / "cuff 127/80 → 125/79"), never inside one. */
    static String keepParts(String nums) { return nums.replace(" \u00b7 ", "\u0001").replace(' ', '\u00a0').replace("\u0001", "\u00a0\u00b7 "); }

    private final Handler ui = new Handler(Looper.getMainLooper());
    private final ReadingsIndex.Filter f = new ReadingsIndex.Filter();
    private final ReadingsLib.More more = new ReadingsLib.More();      // 0.148.0 L: the library's filters (real / tests / suggested, position, strap verdict, strap), applied before the page's own
    private TextView sendShown148; private List<ReadingsIndex.Item> shown148 = new ArrayList<ReadingsIndex.Item>();      // 0.148.0 L: 'Send these' and what the filters show
    private List<ReadingsIndex.Item> items = new ArrayList<ReadingsIndex.Item>();
    private List<String> rows = new ArrayList<String>();
    private int limit = PAGE;
    private boolean loading, again;      // again: a reload was asked for while one ran (a delete): run it once more after

    private ScrollView scroll; private LinearLayout col, shelfRow, gridBox, tabsRow, chipsRow, listBox, searchBox;
    private TextView savedView, gridTitleView, countView, clearView, statusView;
    private EditText search;
    private final View[] shelfV = new View[3]; private final TextView[] shelfN = new TextView[3], shelfAb = new TextView[3]; private final GradeBar[] shelfBar = new GradeBar[3];
    private final TextView[] tabV = new TextView[4];
    private TextView[][] cells = new TextView[0][4];
    private final List<TextView> chipV = new ArrayList<TextView>(); private final List<Runnable> chipOn = new ArrayList<Runnable>(); private final List<Object> chipKey = new ArrayList<Object>();
    private NavBar nav; private View scrim;
    // >>> ECGBAR 0.131.0: the ECG bar on the main app opens this page at the reading that just ended (extra EcgBar.EXTRA_LAND_MS = its end time)
    private boolean resumed;      // 0.131.1 (ECGBAR): a reload that was already running when the page paused must not arm the folder poll again
    private long landMs, landStartMs; private long landTs; private boolean landScrolled, pendingShown; private int landTries;
    private final Runnable pollLand = new Runnable() { @Override public void run() { if (!isFinishing() && !isDestroyed()) reload(); } };
    // <<< ECGBAR

    @Override protected void attachBaseContext(Context base) { super.attachBaseContext(UxKit.scaled(base)); }

    // ------------------------------------------------------------------ lifecycle
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        ScaleSetting.load(this);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE | WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(BG);
        root.addView(new HealthActivity.GlowBg(this), new FrameLayout.LayoutParams(-1, -1));
        scroll = new ScrollView(this); scroll.setVerticalScrollBarEnabled(false); scroll.setFillViewport(true);
        col = new LinearLayout(this); col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dpi(18), dpi(40), dpi(18), dpi(120));
        col.setFocusableInTouchMode(true);      // the search field does not take the focus (and the keyboard) when the page opens
        scroll.addView(col, new FrameLayout.LayoutParams(-1, -2));
        root.addView(scroll, new FrameLayout.LayoutParams(-1, -1));
        scrim = new View(this) {
            @Override protected void onDraw(Canvas cv) {
                Paint p = new Paint(); p.setShader(new android.graphics.LinearGradient(0, 0, 0, getHeight(), 0x0007090C, 0xFF07090C, android.graphics.Shader.TileMode.CLAMP));
                cv.drawRect(0, 0, getWidth(), getHeight(), p);
            }
        };
        root.addView(scrim, new FrameLayout.LayoutParams(-1, dpi(130), Gravity.BOTTOM));
        nav = new NavBar(this, NavBar.ECG, new NavBar.Listener() { @Override public void onTab(int t) {
            if (t != NavBar.ECG) startActivity(new Intent(ReadingsActivity.this, HealthActivity.class).putExtra("tab", t).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP));
            finish();
        } });
        FrameLayout.LayoutParams np = new FrameLayout.LayoutParams(-1, dpi(68), Gravity.BOTTOM); np.setMargins(dpi(14), 0, dpi(14), dpi(18));
        root.addView(nav, np);
        setContentView(root);
        landMs = getIntent().getLongExtra(EcgBar.EXTRA_LAND_MS, 0L); landStartMs = getIntent().getLongExtra(EcgBar.EXTRA_LAND_START_MS, 0L);      // 0.131.0 (ECGBAR)
        buildFrame();
        col.requestFocus();      // not the search field (its focus hides the bottom bar)
        ReadingsData.Snap s = ReadingsData.held();
        if (s != null) setData(s);
    }

    @Override protected void onResume() { super.onResume(); resumed = true; reload(); }
    @Override protected void onPause() { super.onPause(); resumed = false; ui.removeCallbacks(pollLand); }      // 0.131.0 (ECGBAR): no folder poll while another screen is on top; onResume's reload() arms it again

    @Override protected void onDestroy() { ui.removeCallbacksAndMessages(null); super.onDestroy(); }

    /** The rows on a worker thread (ReadingsData keeps them: a second look reads only the folder listing). */
    private void reload() {
        if (loading) { again = true; return; }
        loading = true; again = false;
        new Thread(new Runnable() { @Override public void run() {
            ReadingsData.Snap s = null;
            try { s = ReadingsData.load(ReadingsActivity.this); } catch (Throwable ignored) { }
            final ReadingsData.Snap got = s;
            ui.post(new Runnable() { @Override public void run() {
                loading = false;
                if (isFinishing() || isDestroyed()) return;
                if (again) { reload(); return; }
                if (got != null) setData(got);
                else if (items.isEmpty()) statusView.setText("Could not read your saved readings.");
                pollIfPending();      // 0.131.0 (ECGBAR)
            } });
        } }, "readings-load").start();
    }

    // ------------------------------------------------------------------ the frame (built once)
    private void buildFrame() {
        savedView = tv("", 13, MUT, 400);
        col.addView(savedView);
        TextView title = tv("Readings", 28, INK, 400); title.setPadding(0, dpi(6), 0, 0);
        col.addView(title);
        statusView = tv("Reading your saved readings…", 14, MUT, 400);
        col.addView(statusView, lp(-1, -2, 16));

        // TOP: shelves
        col.addView(caps("By type and quality"), lp(-2, -2, 22));
        shelfRow = new LinearLayout(this); shelfRow.setOrientation(LinearLayout.HORIZONTAL);
        for (int k = 0; k < 3; k++) {
            final int kk = k;
            LinearLayout c = new LinearLayout(this); c.setOrientation(LinearLayout.VERTICAL); c.setPadding(dpi(14), dpi(10), dpi(12), dpi(10));
            c.addView(tv(ReadingsIndex.KIND[k], 13.5f, KIND_COL[k], 600));
            shelfN[k] = tv("0", 28, INK, 300); c.addView(shelfN[k], lp(-2, -2, 6));
            shelfBar[k] = new GradeBar(this); c.addView(shelfBar[k], lp(-1, dpi(6), 10));
            shelfAb[k] = tv("", 11.5f, MUT, 400); c.addView(shelfAb[k], lp(-2, -2, 8));
            c.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { f.shelf(kk); limit = PAGE; apply(); } });
            c.setMinimumHeight(tapMin());
            LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(0, -2, 1f); if (k > 0) sp.leftMargin = dpi(8);
            shelfRow.addView(c, sp); shelfV[k] = c;
        }
        col.addView(shelfRow, lp(-1, -2, 10));

        // TOP: the grid
        LinearLayout gh = hrow();
        gridTitleView = caps(""); gh.addView(gridTitleView, new LinearLayout.LayoutParams(0, -2, 1f));
        gh.addView(tv("tap a cell", 12, MUT, 400));
        col.addView(gh, lp(-1, -2, 20));
        gridBox = new LinearLayout(this); gridBox.setOrientation(LinearLayout.VERTICAL);
        col.addView(gridBox, lp(-1, -2, 8));
        TextView rule = tv(ReadingsIndex.SLOT_RULE + " Counts follow the other filters; a dot is none.", 11.5f, MUT, 400);
        rule.setLineSpacing(0, 1.2f);
        col.addView(rule, lp(-1, -2, 8));

        // BELOW: search
        searchBox = hrow(); searchBox.setBackground(round(CARD, 27, 0x14FFFFFF)); searchBox.setPadding(dpi(16), 0, dpi(10), 0);
        searchBox.addView(new SearchIcon(this), new LinearLayout.LayoutParams(dpi(22), dpi(22)));
        search = new EditText(this);
        search.setBackground(null); search.setSingleLine(true); search.setTextSize(15); search.setTextColor(INK); search.setHintTextColor(UxKit.muted(this, MUT)); search.setTypeface(font(this, 400));
        search.setHint("Search: L7, lying, cuff, 6 Dec, work…"); search.setImeOptions(EditorInfo.IME_ACTION_SEARCH); search.setPadding(dpi(12), 0, dpi(4), 0);
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable e) { ui.removeCallbacks(typed); ui.postDelayed(typed, 180L); }
        });
        search.setOnEditorActionListener(new TextView.OnEditorActionListener() { @Override public boolean onEditorAction(TextView v, int id, KeyEvent e) { hideKeys(); return true; } });
        search.setOnFocusChangeListener(new View.OnFocusChangeListener() { @Override public void onFocusChange(View v, boolean has) {
            nav.setVisibility(has ? View.GONE : View.VISIBLE); scrim.setVisibility(has ? View.GONE : View.VISIBLE);      // the bar would ride on the keyboard over the rows
            if (has) ui.postDelayed(new Runnable() { @Override public void run() { try { scroll.smoothScrollTo(0, Math.max(0, searchBox.getTop() - dpi(12))); } catch (Throwable ignored) { } } }, 250L);
        } });
        searchBox.addView(search, new LinearLayout.LayoutParams(0, dpi(54), 1f));
        col.addView(searchBox, lp(-1, dpi(54), 20));

        // BELOW: type tabs
        tabsRow = hrow(); tabsRow.setBackground(round(0x0DFFFFFF, 28, 0x0FFFFFFF)); tabsRow.setPadding(dpi(4), dpi(4), dpi(4), dpi(4));
        for (int i = 0; i < 4; i++) {
            final int k = i - 1;
            TextView t = tv("", 13, INK, 600); t.setGravity(Gravity.CENTER); t.setSingleLine(true); t.setEllipsize(TextUtils.TruncateAt.END); t.setPadding(dpi(4), 0, dpi(4), 0);
            t.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { f.kind = k; limit = PAGE; apply(); } });
            tabsRow.addView(t, new LinearLayout.LayoutParams(0, Math.max(dpi(42), tapMin()), TAB_W[i])); tabV[i] = t;
        }
        col.addView(tabsRow, lp(-1, -2, 12));

        // BELOW: chips
        HorizontalScrollView hs = new HorizontalScrollView(this); hs.setHorizontalScrollBarEnabled(false);
        chipsRow = hrow(); hs.addView(chipsRow, new FrameLayout.LayoutParams(-2, -2));
        col.addView(hs, lp(-1, -2, 12));

        // BELOW: n of N shown · Clear filters
        LinearLayout cl = hrow();
        countView = tv("", 13.5f, MUT, 400); cl.addView(countView);
        clearView = tv("  ·  Clear filters", 13.5f, BLUE, 600); clearView.setPadding(0, dpi(6), dpi(12), dpi(6));
        // was: clearView.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { f.clear(); search.setText(""); limit = PAGE; apply(); } });      // 0.148.0 L (was)
        clearView.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { f.clear(); more.clear(); search.setText(""); limit = PAGE; apply(); } });      // 0.148.0 L: the library's filters too
        cl.addView(clearView);
        sendShown148 = sendShownView148(); cl.addView(sendShown148);      // 0.148.0 L: 'Send these' (Research): what the filters show, as one zip
        col.addView(cl, lp(-1, -2, 8));

        listBox = new LinearLayout(this); listBox.setOrientation(LinearLayout.VERTICAL);
        col.addView(listBox, lp(-1, -2, 4));
        TextView foot = tv("", 11.5f, MUT, 400); foot.setLineSpacing(0, 1.2f);
        // was: foot.setText("Tap a reading to open its report. Press and hold it for Share PDF, the full PDF report" + (UxKit.research(this) ? ", Send" : "") + " and Delete. Research only: not a diagnosis.");      // 0.148.0 L (was)
        foot.setText("Tap a reading to open its report. Press and hold it for Share PDF, the full PDF report" + (UxKit.research(this) ? ", Share this reading (page and data), Send" : "") + ", Mark as test or lab run and Delete." + (UxKit.research(this) ? " Send day / Send these put a day's readings (or what the filters show) in one zip with a list of them." : "") + " Tests and lab runs never count toward your usual ranges or Trends. Lead-run readings of one sitting share one card. Research only: not a diagnosis.");      // 0.148.0 L
        col.addView(foot, lp(-1, -2, 18));
    }

    private final Runnable typed = new Runnable() { @Override public void run() { String q = search.getText().toString(); if (!q.equals(f.query)) { f.query = q; limit = PAGE; apply(); } } };

    // ------------------------------------------------------------------ data in
    private long drawnDay155 = -1L;      // 0.155.0 NEWDAY
    private void setData(ReadingsData.Snap s) {
        // was: if (s.items == items) return;      // 0.155.0 NEWDAY (was)
        long now155 = System.currentTimeMillis(), day155 = Math.floorDiv(now155 + TimeZone.getDefault().getOffset(now155), 86400000L); if (s.items == items && day155 == drawnDay155) return; drawnDay155 = day155;      // "Today" moves on at midnight      // 0.155.0 NEWDAY
        items = s.items;
        landTs = landTsOf(items);      // 0.131.0 (ECGBAR)
        statusView.setVisibility(View.GONE);
        savedView.setText(ReadingsIndex.savedLine(items, TimeZone.getDefault()));
        rows = ReadingsIndex.gridRows(items);
        for (String t : new ArrayList<String>(f.tags)) if (!rows.contains(t)) f.tags.remove(t);
        retain148();      // 0.148.0 L: a library filter value no reading holds any more is dropped
        buildGrid(); buildChips();
        apply();
    }

    // >>> ECGBAR 0.131.0
    /** The start (unix seconds) of the saved reading the ECG bar pointed at, 0 when there is none yet. */
    private long landTsOf(List<ReadingsIndex.Item> its) {
        if (landMs <= 0L) return 0L;
        long[] ts = new long[its.size()]; for (int i = 0; i < ts.length; i++) ts[i] = its.get(i).ts;
        int k = EcgBar.landIndex(ts, landMs, landStartMs);
        return k < 0 ? 0L : its.get(k).ts;
    }
    private boolean pendingNow() { return EcgBar.pendingRow(landMs, System.currentTimeMillis(), landTs > 0L ? 0 : -1); }
    /** While the report is being made: read the folder again every 10 s (ReadingsData looks at the listing only), until the row appears or the wait (6 min) is over. */
    private void pollIfPending() {
        ui.removeCallbacks(pollLand);
        if (resumed && pendingNow()) ui.postDelayed(pollLand, 10000L);
        else if (pendingShown) apply();      // the wait is over and no report came: take the 'being made' row off
    }
    /** The 'report being made' row at the top of the list: a gold outline, NEW badge, no numbers yet. */
    private void addPendingRow() {
        LinearLayout dh = hrow();
        dh.addView(caps("JUST NOW"), new LinearLayout.LayoutParams(0, -2, 1f));
        dh.addView(tv("1", 13, MUT, 400));
        listBox.addView(dh, lp(-1, -2, 4));
        LinearLayout card = new LinearLayout(this); card.setOrientation(LinearLayout.VERTICAL); card.setBackground(glass(this, 22)); card.setPadding(dpi(14), dpi(2), dpi(14), dpi(2));
        LinearLayout r = hrow(); r.setPadding(dpi(10), dpi(14), dpi(10), dpi(14)); r.setMinimumHeight(tapMin());
        r.setBackground(round(alpha(GOLD, 0.09f), 16, GOLD, 1.5f));
        r.addView(new Dot(this, 0), new LinearLayout.LayoutParams(dpi(10), dpi(10)));
        LinearLayout mid = new LinearLayout(this); mid.setOrientation(LinearLayout.VERTICAL); mid.setPadding(dpi(12), 0, dpi(8), 0);
        LinearLayout l1 = hrow();
        l1.addView(tv(EcgBar.clock(EcgBar.shownMs(landMs, landStartMs), TimeZone.getDefault()), 16.5f, INK, 600));
        TextView badge = tv("ECG", 11.5f, GOLD, 600); badge.setPadding(dpi(8), dpi(3), dpi(8), dpi(3)); badge.setBackground(round(alpha(GOLD, 0.10f), 9, alpha(GOLD, 0.55f), 1f));
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-2, -2); bp.leftMargin = dpi(9); l1.addView(badge, bp);
        l1.addView(newBadge(), newBadgeLp());
        mid.addView(l1);
        mid.addView(tv("Report being made \u00b7 about a minute", 12.5f, GOLD, 400), lp(-1, -2, 5));
        r.addView(mid, new LinearLayout.LayoutParams(0, -2, 1f));
        r.setContentDescription("Reading at " + EcgBar.clock(EcgBar.shownMs(landMs, landStartMs), TimeZone.getDefault()) + ", new. The report is being made; this list fills in by itself.");
        card.addView(r, new LinearLayout.LayoutParams(-1, -2));
        listBox.addView(card, lp(-1, -2, 8));
    }
    private TextView newBadge() {
        TextView nb = tv("NEW", 10, 0xFF05131E, 600); nb.setPadding(dpi(6), dpi(2), dpi(6), dpi(2)); nb.setBackground(round(GOLD, 8, 0)); return nb;
    }
    private LinearLayout.LayoutParams newBadgeLp() { LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2); p.leftMargin = dpi(9); return p; }
    /** Once, when the list holds the new reading (or its 'being made' row): scroll so the list starts near the top of the screen. */
    private void landScroll() {
        if (landMs <= 0L || landScrolled || (landTs == 0L && !pendingNow())) return;
        landScrolled = true; landTries = 0;
        ui.post(new Runnable() { @Override public void run() {
            if (isFinishing() || isDestroyed()) return;
            if (listBox.getHeight() <= 0 && ++landTries < 20) { ui.postDelayed(this, 80L); return; }
            scroll.scrollTo(0, Math.max(0, listBox.getTop() - dpi(44)));
        } });
    }
    // <<< ECGBAR

    private void buildGrid() {
        gridBox.removeAllViews();
        LinearLayout hd = hrow();
        hd.addView(new View(this), new LinearLayout.LayoutParams(dpi(GRID_LABEL), 1));
        for (int s = 0; s < 4; s++) { TextView t = tv(ReadingsIndex.SLOT[s], 12.5f, MUT, 400); t.setGravity(Gravity.CENTER); hd.addView(t, new LinearLayout.LayoutParams(0, -2, 1f)); }
        gridBox.addView(hd);
        cells = new TextView[rows.size()][4];
        for (int r = 0; r < rows.size(); r++) {
            final String tag = rows.get(r);
            LinearLayout row = hrow();
            TextView lab = tv(tag, 13.5f, INK, 400); lab.setSingleLine(true); lab.setEllipsize(TextUtils.TruncateAt.END);
            row.addView(lab, new LinearLayout.LayoutParams(dpi(GRID_LABEL), -2));
            for (int s = 0; s < 4; s++) {
                final int sl = s;
                TextView c = tv("", 15, INK, 600); c.setGravity(Gravity.CENTER);
                c.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { f.cell(sl, tag); limit = PAGE; apply(); } });
                LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, Math.max(dpi(34), tapMin()), 1f); cp.leftMargin = dpi(3); cp.rightMargin = dpi(3);
                row.addView(c, cp); cells[r][s] = c;
            }
            gridBox.addView(row, lp(-1, -2, 5));
        }
    }

    private void buildChips() {
        chipsRow.removeAllViews(); chipV.clear(); chipOn.clear(); chipKey.clear();
        chipsStatus148();      // 0.148.0 L: Real readings / Tests & lab / Suggested tests first
        chip("Grade A–B", "ab", new Runnable() { @Override public void run() { f.ab = !f.ab; } });
        chip("Has cuff", "cuff", new Runnable() { @Override public void run() { f.cuff = !f.cuff; } });
        for (int s = 0; s < 4; s++) { final int sl = s; chip(ReadingsIndex.SLOT[s], sl, new Runnable() { @Override public void run() { f.toggleSlot(sl); } }); }
        for (final String t : rows) chip(t, "t:" + t, new Runnable() { @Override public void run() { f.toggleTag(t); } });
        chipsGroups148();      // 0.148.0 L: position, strap verdict and strap chips (a group only when its readings differ)
    }

    private void chip(String label, Object key, final Runnable act) {
        TextView c = tv(label, 14, INK, 600); c.setGravity(Gravity.CENTER); c.setPadding(dpi(15), 0, dpi(15), 0);
        c.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { act.run(); limit = PAGE; apply(); } });
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, Math.max(dpi(40), tapMin())); if (!chipV.isEmpty()) p.leftMargin = dpi(8);
        chipsRow.addView(c, p); chipV.add(c); chipOn.add(act); chipKey.add(key);
    }

    private boolean chipSet(Object key) {
        if (key instanceof String && ((String) key).startsWith("L:")) return chipSet148((String) key);      // 0.148.0 L
        if ("ab".equals(key)) return f.ab;
        if ("cuff".equals(key)) return f.cuff;
        if (key instanceof Integer) return f.slots.contains(key);
        return key instanceof String && ((String) key).startsWith("t:") && f.tags.contains(((String) key).substring(2));
    }

    // ------------------------------------------------------------------ the one filter state, drawn
    private void apply() {
        int[] kc = ReadingsIndex.kindCounts(items);
        ReadingsIndex.Shelf[] sh = ReadingsIndex.shelves(items);
        for (int k = 0; k < 3; k++) {
            shelfN[k].setText(String.valueOf(sh[k].n)); shelfAb[k].setText(sh[k].abText()); shelfBar[k].set(sh[k]);
            boolean on = f.kind == k;
            shelfV[k].setBackground(on ? round(alpha(KIND_COL[k], 0.10f), 22, KIND_COL[k], 1.5f) : glass(this, 22));
            shelfV[k].setContentDescription(ReadingsIndex.KIND[k] + ": " + sh[k].n + " readings, " + sh[k].abText() + (on ? ", filter on" : ""));
        }
        String[] tn = { "All", "Ordinary", "Lead runs", "Lab" };
        for (int i = 0; i < 4; i++) {
            boolean on = f.kind == i - 1;
            SpannableStringBuilder b = new SpannableStringBuilder(tn[i]); int st = b.length(); b.append("  ").append(String.valueOf(kc[i]));
            b.setSpan(new ForegroundColorSpan(on ? 0xFF4A5563 : UxKit.muted(this, MUT)), st, b.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            b.setSpan(new AbsoluteSizeSpan(11, true), st, b.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            tabV[i].setText(b); tabV[i].setTextColor(on ? DARK : INK);
            tabV[i].setBackground(on ? round(INK, 24, 0) : null);
        }
        gridTitleView.setText(ReadingsIndex.gridTitle(f.kind).toUpperCase(Locale.UK));
        // was: int[][] g = ReadingsIndex.grid(items, f, rows); int mx = ReadingsIndex.max(g);      // 0.148.0 L (was)
        int[][] g = ReadingsIndex.grid(ReadingsLib.keep(items, more), f, rows); int mx = ReadingsIndex.max(g);      // 0.148.0 L: the grid counts what the library's filters leave too
        int gc = f.kind == ReadingsIndex.ALL ? ALL_COL : KIND_COL[f.kind];
        for (int r = 0; r < cells.length; r++) for (int s = 0; s < 4; s++) {
            TextView c = cells[r][s]; int n = g[r][s]; boolean sel = f.isCell(s, rows.get(r));
            float a = n == 0 ? 0f : 0.16f + 0.64f * n / Math.max(1, mx);
            c.setText(n == 0 ? "·" : String.valueOf(n));
            c.setTextColor(n == 0 ? UxKit.muted(this, MUT) : a > 0.55f ? DARK : INK);
            c.setBackground(round(n == 0 ? 0x08FFFFFF : alpha(gc, a), 10, sel ? INK : 0, sel ? 2f : 0f));
            c.setContentDescription(ReadingsIndex.SLOT[s] + ", " + rows.get(r) + ": " + (n == 1 ? "1 reading" : n + " readings") + (sel ? ", filter on" : ""));
        }
        for (int i = 0; i < chipV.size(); i++) {
            TextView c = chipV.get(i); boolean on = chipSet(chipKey.get(i)); String base = c.getText().toString().replace("✓ ", "");
            c.setText(on ? "✓ " + base : base); c.setTextColor(on ? TEAL : INK);
            c.setBackground(on ? round(0x144EE3CB, 20, TEAL, 1.5f) : round(0x0DFFFFFF, 20, 0x14FFFFFF, 1f));
        }
        // was: List<ReadingsIndex.Item> shown = ReadingsIndex.apply(items, f);      // 0.148.0 L (was)
        List<ReadingsIndex.Item> shown = ReadingsIndex.apply(ReadingsLib.keep(items, more), f); shown148 = shown;      // 0.148.0 L
        countView.setText(ReadingsIndex.shownLine(shown.size(), items.size()));
        // was: clearView.setVisibility(f.any() ? View.VISIBLE : View.GONE);      // 0.148.0 L (was)
        clearView.setVisibility(f.any() || more.any() ? View.VISIBLE : View.GONE);      // 0.148.0 L
        sendShown148.setVisibility(UxKit.research(this) && (f.any() || more.any()) && !shown.isEmpty() ? View.VISIBLE : View.GONE); sendShown148.setText("  \u00b7  Send these " + Math.min(shown.size(), ReadingsLib.SEND_MAX) + " \u203a");      // 0.148.0 L
        fillList(shown);
    }

    private void fillList(List<ReadingsIndex.Item> shown) {
        listBox.removeAllViews();
        pendingShown = pendingNow();      // 0.131.0 (ECGBAR)
        if (pendingShown) addPendingRow();
        landScroll();
        if (items.isEmpty()) {
            if (pendingShown) return;      // the 'being made' row is the news; 'No readings yet' under it would contradict it
            listBox.addView(tv("No readings yet. Take an ECG and it appears here a minute or two after you stop.", 14, MUT, 400), lp(-1, -2, 14)); return; }
        if (shown.isEmpty()) { listBox.addView(tv("No reading matches these filters.", 14, MUT, 400), lp(-1, -2, 14)); return; }
        List<ReadingsIndex.Item> part = shown.size() > limit ? shown.subList(0, limit) : shown;
        for (ReadingsIndex.Day d : ReadingsIndex.byDay(part, System.currentTimeMillis(), TimeZone.getDefault())) {
            LinearLayout dh = hrow();
            dh.addView(caps(d.label.toUpperCase(Locale.UK)), new LinearLayout.LayoutParams(0, -2, 1f));
            dh.addView(tv(String.valueOf(d.items.size()), 13, MUT, 400));
            sendDay148(dh, d);      // 0.148.0 L: 'Send day' (Research)
            listBox.addView(dh, lp(-1, -2, 20));
            // was: LinearLayout card = new LinearLayout(this); card.setOrientation(LinearLayout.VERTICAL); card.setBackground(glass(this, 22)); card.setPadding(dpi(14), dpi(2), dpi(14), dpi(2));      // 0.148.0 L (was)
            // was: for (int i = 0; i < d.items.size(); i++) {      // 0.148.0 L (was)
                // was: if (i > 0) { View dv = new View(this); dv.setBackgroundColor(0x0FFFFFFF); card.addView(dv, new LinearLayout.LayoutParams(-1, Math.max(1, dpi(1)))); }      // 0.148.0 L (was)
                // was: card.addView(row(d.items.get(i)), new LinearLayout.LayoutParams(-1, -2));      // 0.148.0 L (was)
            // was: }      // 0.148.0 L (was)
            // was: listBox.addView(card, lp(-1, -2, 8));      // 0.148.0 L (was)
            dayRows148(d.items);      // 0.148.0 L: the day's readings, the lead-run readings of one sitting on one session card
        }
        if (shown.size() > limit) {
            TextView more = tv("Show " + Math.min(PAGE, shown.size() - limit) + " more (" + (shown.size() - limit) + " not shown)", 14, BLUE, 600);
            more.setGravity(Gravity.CENTER); more.setBackground(round(0x0DFFFFFF, 24, 0x14FFFFFF, 1f));
            more.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { limit += PAGE; apply(); } });
            listBox.addView(more, lp(-1, Math.max(dpi(48), tapMin()), 14));
        }
    }

    /** One reading: summary dot, time, type badge, tag, bpm and grade; the numbers under it; the lead run's result line. */
    private View row(final ReadingsIndex.Item it) {
        final boolean isNew = landTs != 0L && it.ts == landTs;      // 0.131.0 (ECGBAR): the reading the ECG bar pointed at: gold outline and a NEW badge
        LinearLayout r = hrow(); r.setPadding(isNew ? dpi(10) : 0, dpi(14), isNew ? dpi(10) : 0, dpi(14)); r.setMinimumHeight(tapMin());
        if (isNew) r.setBackground(round(alpha(GOLD, 0.09f), 16, GOLD, 1.5f));
        r.addView(new Dot(this, it.hollow() ? 0 : ReadingsTable.sumColour(it.sum)), new LinearLayout.LayoutParams(dpi(10), dpi(10)));
        LinearLayout mid = new LinearLayout(this); mid.setOrientation(LinearLayout.VERTICAL); mid.setPadding(dpi(12), 0, dpi(8), 0);
        LinearLayout l1 = hrow();
        l1.addView(tv(it.hhmm, 16.5f, INK, 600));
        if (!ReadingsLib.dur(it.lx.durS).isEmpty()) { TextView du = tv(ReadingsLib.dur(it.lx.durS), 12.5f, MUT, 400); LinearLayout.LayoutParams dp = new LinearLayout.LayoutParams(-2, -2); dp.leftMargin = dpi(7); l1.addView(du, dp); }      // 0.148.0 L: how long it ran (m:ss)
        int bc = KIND_COL[it.kind];
        TextView badge = tv(it.code, 11.5f, bc, 600); badge.setPadding(dpi(8), dpi(3), dpi(8), dpi(3)); badge.setBackground(round(alpha(bc, 0.10f), 9, alpha(bc, 0.55f), 1f));
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-2, -2); bp.leftMargin = dpi(9); l1.addView(badge, bp);
        badges148(l1, it);      // 0.148.0 L: TEST (his mark or LabMark on a lead run) / test? (the suggestion)
        TextView tg = tv(ReadingsIndex.NO_TAG.equals(it.tag) ? "" : it.tag, 15, INK, 400); tg.setSingleLine(true); tg.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, -2, 1f); tp.leftMargin = dpi(9); l1.addView(tg, tp);
        if (isNew) l1.addView(newBadge(), newBadgeLp());
        mid.addView(l1);
        String nums = ReadingsIndex.numbersLine(it);
        // was: TextView l2 = tv(nums.isEmpty() ? (it.hollow() ? "Older report: open it for its numbers" : "No QTc, R or cuff stored") : keepParts(nums), 12.5f, MUT, 400); l2.setLineSpacing(0, 1.15f);      // 0.148.0 L (was)
        TextView l15 = tv(ReadingsLib.line2(it), 12.5f, INK, 400); l15.setLineSpacing(0, 1.15f); mid.addView(l15, lp(-1, -2, 5));      // 0.148.0 L: rhythm \u00b7 the strap's verdict \u00b7 early beats
        String n148 = ReadingsLib.line3(it); TextView l2 = tv(n148.isEmpty() ? (it.hollow() ? "Older report: open it for its numbers" : "No QTc, R or cuff stored") : keepParts(n148), 12.5f, MUT, 400); l2.setLineSpacing(0, 1.15f);      // 0.148.0 L: + the position
        mid.addView(l2, lp(-1, -2, 5));
        if (ReadingsLib.status(it) == ReadingsLib.SUGGESTED) { TextView sg = tv("Looks like a test run: " + it.lx.suggest + ". Press and hold to mark it.", 12, GOLD, 400); sg.setLineSpacing(0, 1.15f); mid.addView(sg, lp(-1, -2, 5)); }      // 0.148.0 L
        if (!it.leadKey.isEmpty()) {
            TextView lr = tv("Lead run " + it.code + "  ·  " + LeadText.leadName(it.leadRole) + "  ·  result  ›", 13, BLUE, 500); lr.setPadding(0, dpi(7), dpi(8), dpi(2));
            lr.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { LeadSheet.openResult(ReadingsActivity.this, it.leadKey); } });
            mid.addView(lr);
        }
        r.addView(mid, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView bpm = tv("", 22, INK, 300);
        if (!Double.isNaN(it.bpm)) { SpannableStringBuilder b = new SpannableStringBuilder(String.valueOf(Math.round(it.bpm))); int st = b.length(); b.append(" bpm");
            b.setSpan(new AbsoluteSizeSpan(11, true), st, b.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE); b.setSpan(new ForegroundColorSpan(UxKit.muted(this, MUT)), st, b.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE); bpm.setText(b); }
        r.addView(bpm);
        char g = it.gradeLetter(); int gcol = g == 'A' || g == 'B' ? GREEN : g == 'C' ? GOLD : g == 'D' ? ROSE : MUT;
        TextView gr = tv(g == '-' ? "–" : String.valueOf(g), 15, gcol, 600); gr.setGravity(Gravity.CENTER); gr.setBackground(round(alpha(gcol, 0.14f), 9, 0));
        LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(dpi(32), dpi(32)); gp.leftMargin = dpi(10); r.addView(gr, gp);
        r.setContentDescription(ReadingsIndex.fmt("EEE d MMM", it.ts * 1000L, TimeZone.getDefault()) + " " + it.hhmm + ", " + it.code + ", " + it.tag
                + (Double.isNaN(it.bpm) ? "" : ", " + Math.round(it.bpm) + " beats a minute") + (g == '-' ? "" : ", grade " + g) + (nums.isEmpty() ? "" : ", " + nums.replace("→", "to"))
                + ". Tap to open the report, press and hold for more.");
        r.setContentDescription(r.getContentDescription() + " " + ReadingsLib.line2(it) + (ReadingsLib.isTest(it) ? ". A test or lab run: not in your usual." : ""));      // 0.148.0 L
        r.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { open(it.file); } });
        r.setOnLongClickListener(new View.OnLongClickListener() { @Override public boolean onLongClick(View v) { actions(it); return true; } });
        return r;
    }

    // ------------------------------------------------------------------ actions on a reading (every one the earlier lists had)
    private void open(File f) {
        if (f == null || !f.exists()) { Toast.makeText(this, "Could not read that report.", Toast.LENGTH_SHORT).show(); return; }
        startActivity(new Intent(this, ReportActivity.class).putExtra("path", f.getAbsolutePath()));      // its own process: this screen never makes a WebView
    }

    private void actions(final ReadingsIndex.Item it) {
        try {
            final Dialog d = new Dialog(this);
            d.requestWindowFeature(Window.FEATURE_NO_TITLE);
            LinearLayout box = new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL); box.setBackground(glass(this, 26)); box.setPadding(dpi(18), dpi(18), dpi(18), dpi(18));
            box.addView(tv(ReadingsIndex.fmt("EEE d MMM", it.ts * 1000L, TimeZone.getDefault()) + ", " + it.hhmm + "  ·  " + it.code, 19, INK, 400));
            String sub = (ReadingsIndex.NO_TAG.equals(it.tag) ? "" : it.tag) + (it.gradeLetter() == '-' ? "" : (ReadingsIndex.NO_TAG.equals(it.tag) ? "" : "  ·  ") + "grade " + it.gradeLetter());
            if (!sub.isEmpty()) box.addView(tv(sub, 13, MUT, 400), lp(-2, -2, 4));
            box.addView(sheetBtn("Open report", INK, new Runnable() { @Override public void run() { d.dismiss(); open(it.file); } }), lp(-1, Math.max(dpi(48), tapMin()), 14));
            box.addView(sheetBtn("Share PDF", BLUE, new Runnable() { @Override public void run() { d.dismiss(); ReadingPdf.make(ReadingsActivity.this, it.file, true); } }), lp(-1, Math.max(dpi(48), tapMin()), 8));
            box.addView(sheetBtn("Full PDF report", GREEN, new Runnable() { @Override public void run() { d.dismiss(); ProReportMaker.make(ReadingsActivity.this, it.file); } }), lp(-1, Math.max(dpi(48), tapMin()), 8));
            if (UxKit.research(this)) {      // Send (the whole pull, a zip) is a Research item, as on the ECG tab; its label shows Preparing / Send / Send again
                TextView send = sheetBtn("Send", TEAL, null);
                SendFlow.attach(this, send, it.ts, it.file);
                box.addView(send, lp(-1, Math.max(dpi(48), tapMin()), 8));
            }
            if (!it.leadKey.isEmpty()) box.addView(sheetBtn("Lead run " + it.code + ": result", VIOLET, new Runnable() { @Override public void run() { d.dismiss(); LeadSheet.openResult(ReadingsActivity.this, it.leadKey); } }), lp(-1, Math.max(dpi(48), tapMin()), 8));
            box.addView(TagChips151.row(this, getExternalFilesDir(null), it.ts, new Runnable() { @Override public void run() { if (!isFinishing() && !isDestroyed()) reload(); } }), lp(-1, -2, 12));      // 0.151.0 TAGAFTER
            actions148(box, it, d);      // 0.148.0 L: Share this reading (Research), the test mark and why
            box.addView(sheetBtn("Delete this report", ROSE, new Runnable() { @Override public void run() { d.dismiss(); askDelete(it); } }), lp(-1, Math.max(dpi(48), tapMin()), 8));
            TextView done = tv("Close", 15, MUT, 600); done.setGravity(Gravity.CENTER); done.setPadding(0, dpi(12), 0, dpi(4));
            done.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { d.dismiss(); } });
            box.addView(done, lp(-1, -2, 6));
            // was: d.setContentView(box);      // 0.151.0 TAGAFTER (was)
            ScrollView all = new ScrollView(this); all.addView(box); d.setContentView(all);      // 0.151.0 TAGAFTER
            if (d.getWindow() != null) { d.getWindow().setBackgroundDrawable(new ColorDrawable(0)); d.getWindow().setLayout((int) (getResources().getDisplayMetrics().widthPixels * 0.9f), ViewGroup.LayoutParams.WRAP_CONTENT); }
            d.show();
        } catch (Throwable t) { open(it.file); }
    }

    /** 0.129.0 (SAFEKEEP): the report leaves the list but is kept (moved into the app's removed folder, backed up like every file); before, the file was deleted. The raw files beside it stay. */
    private void askDelete(final ReadingsIndex.Item it) {
        new AlertDialog.Builder(this).setTitle("Take this report off the list?")
                .setMessage(ReadingsIndex.fmt("EEE d MMM, HH:mm", it.ts * 1000L, TimeZone.getDefault()) + "  ·  " + it.code + "\n\nIt is kept in the app's removed folder and in the backups; nothing is deleted.")
                .setPositiveButton("Take off", (dd, w) -> { boolean ok = SafeKeep.setAside(this, it.file); Toast.makeText(this, ok ? "Report taken off the list (kept in the removed folder)." : "Could not move it.", Toast.LENGTH_SHORT).show(); reload(); })
                .setNegativeButton("Cancel", null).show();
    }

    private TextView sheetBtn(String s, int col, final Runnable act) {
        TextView b = tv(s, 15, col, 600); b.setGravity(Gravity.CENTER); b.setBackground(round(alpha(col, 0.10f), 24, alpha(col, 0.30f), 1f));
        if (act != null) b.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { act.run(); } });
        return b;
    }

    private void hideKeys() {
        try { InputMethodManager im = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE); if (im != null) im.hideSoftInputFromWindow(search.getWindowToken(), 0); } catch (Throwable ignored) { }
        search.clearFocus(); col.requestFocus();
    }

    @Override public void onBackPressed() { if (search != null && search.hasFocus()) { hideKeys(); return; } super.onBackPressed(); }

    // ------------------------------------------------------------------ the ECG tab's card (HealthActivity)
    /** "71 saved · 27 Nov to 7 Dec" from the readings the ECG tab already holds (no file read). */
    static String entryLine(List<HealthModel.Reading> rs) {
        int n = rs == null ? 0 : rs.size(); long[] t = new long[n];
        for (int i = 0; i < n; i++) t[i] = rs.get(i).timeMs / 1000L;
        // was: return ReadingsIndex.savedLine(t, TimeZone.getDefault()) + ". Shelves by type, a time-of-day and tag grid, search; open, share or delete any reading.";      // 0.148.0 L (was)
        return ReadingsIndex.savedLine(t, TimeZone.getDefault()) + ". Shelves by type, a time-of-day and tag grid, search, real or test; lead runs by session; open, share or delete any reading.";      // 0.148.0 L
    }

    // ------------------------------------------------------------------ small views
    /** The A, B, C, D and ungraded parts of a shelf, in that order (A and B the two greens). */
    static final class GradeBar extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); private int[] n = new int[5];
        GradeBar(Context c) { super(c); }
        void set(ReadingsIndex.Shelf s) { n = new int[] { s.a, s.b, s.c, s.d, s.none }; invalidate(); }
        @Override protected void onDraw(Canvas cv) {
            float w = getWidth(), h = getHeight(), gap = dp(getContext(), 2); int tot = 0; for (int v : n) tot += v;
            int[] colr = { GREEN, B_GREEN, GOLD, ROSE, 0x33FFFFFF };
            if (tot == 0) { p.setColor(0x14FFFFFF); cv.drawRoundRect(new RectF(0, 0, w, h), h / 2f, h / 2f, p); return; }
            int parts = 0; for (int v : n) if (v > 0) parts++;
            float avail = w - gap * (parts - 1), x = 0;
            for (int i = 0; i < 5; i++) { if (n[i] == 0) continue; float sw = avail * n[i] / tot; p.setColor(colr[i]); cv.drawRoundRect(new RectF(x, 0, x + sw, h), h / 2f, h / 2f, p); x += sw + gap; }
        }
    }

    /** The summary dot: the colour of the report's 'What your numbers mean' card; 0 = hollow (a report from before 0.117.0). */
    static final class Dot extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); private final int col;
        Dot(Context c, int col) { super(c); this.col = col; }
        @Override protected void onDraw(Canvas cv) {
            float r = Math.min(getWidth(), getHeight()) / 2f;
            if (col == 0) { p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(dp(getContext(), 1.5f)); p.setColor(MUT); cv.drawCircle(getWidth() / 2f, getHeight() / 2f, r - dp(getContext(), 1f), p); }
            else { p.setStyle(Paint.Style.FILL); p.setColor(col); cv.drawCircle(getWidth() / 2f, getHeight() / 2f, r, p); }
        }
    }

    static final class SearchIcon extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        SearchIcon(Context c) { super(c); }
        @Override protected void onDraw(Canvas cv) {
            float s = Math.min(getWidth(), getHeight()), sw = dp(getContext(), 2f), r = s * 0.32f, cx = r + sw, cy = r + sw;
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(sw); p.setStrokeCap(Paint.Cap.ROUND); p.setColor(MUT);
            cv.drawCircle(cx, cy, r, p); float o = r * 0.7071f; cv.drawLine(cx + o, cy + o, s - sw, s - sw, p);
        }
    }

    // 0.148.0 L begin
    // ------------------------------------------------------------------ the Readings library (0.148.0 L)
    /** Real readings / Tests & lab / Suggested tests, with their counts (a status chip again shows every reading). Suggested only when the app suggests one. */
    private void chipsStatus148() {
        int[] sc = ReadingsLib.statusCounts(items);
        for (int r = 0; r < 3; r++) {
            final int rr = r; if (r == ReadingsLib.SUGGESTED && sc[r] == 0) continue;
            chip(ReadingsLib.STATUS[r] + " " + sc[r], "L:st:" + r, new Runnable() { @Override public void run() { more.real(rr); } });
        }
    }

    private void chipsGroups148() {
        group148(ReadingsLib.values(items, ReadingsLib.POS), "L:pos:", more.pos);
        group148(ReadingsLib.values(items, ReadingsLib.VERDICT), "L:ver:", more.verdict);
        group148(ReadingsLib.values(items, ReadingsLib.STRAP), "L:strap:", more.strap);
    }

    private void group148(List<String> vals, String pre, final java.util.Set<String> set) {
        if (vals.size() < 2) return;
        for (final String v : vals) chip(pre.equals("L:strap:") ? "Strap " + v : pre.equals("L:ver:") ? "Strap: " + v : v, pre + v, new Runnable() { @Override public void run() { if (!set.remove(v)) set.add(v); } });
    }

    private boolean chipSet148(String k) {
        if (k.startsWith("L:st:")) return more.real == Integer.parseInt(k.substring(5));
        if (k.startsWith("L:pos:")) return more.pos.contains(k.substring(6));
        if (k.startsWith("L:ver:")) return more.verdict.contains(k.substring(6));
        if (k.startsWith("L:strap:")) return more.strap.contains(k.substring(8));
        return false;
    }

    private void retain148() {
        more.pos.retainAll(ReadingsLib.values(items, ReadingsLib.POS)); more.verdict.retainAll(ReadingsLib.values(items, ReadingsLib.VERDICT)); more.strap.retainAll(ReadingsLib.values(items, ReadingsLib.STRAP));
    }

    /** 'Send these' beside 'n of N shown': the readings the filters show, as one zip (Research). */
    private TextView sendShownView148() {
        TextView v = tv("", 13.5f, TEAL, 600); v.setPadding(0, dpi(6), dpi(12), dpi(6)); v.setVisibility(View.GONE);
        v.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View x) { askSend148(new ArrayList<ReadingsIndex.Item>(shown148), "the " + shown148.size() + " reading" + (shown148.size() == 1 ? "" : "s") + " these filters show"); } });
        return v;
    }

    /** 'Send day' at the end of a day's header (Research): that day's readings as the filters show them. */
    private void sendDay148(LinearLayout dh, final ReadingsIndex.Day d) {
        if (!UxKit.research(this)) return;
        TextView s = tv("Send day \u203a", 12.5f, TEAL, 600); s.setPadding(dpi(12), dpi(6), 0, dpi(6)); s.setMinHeight(tapMin());
        s.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { askSend148(new ArrayList<ReadingsIndex.Item>(d.items), d.label.replace("Today \u00b7 ", "today, ").replace("Yesterday \u00b7 ", "yesterday, ")); } });
        dh.addView(s);
    }

    private void askSend148(final List<ReadingsIndex.Item> chosen, String what) {
        if (chosen.isEmpty()) return;
        List<ReadingsIndex.Item> c = ReadingsLib.capped(chosen); int cut = chosen.size() - c.size();
        new AlertDialog.Builder(this).setTitle("Send " + c.size() + " reading" + (c.size() == 1 ? "" : "s") + " as one zip?")
                .setMessage("From " + what + ". One folder per reading (each the reading's Full pull, a lead session's readings together with every strap's packets), a list of them all (00_MANIFEST.csv) and a README. "
                        + "The raw device-info frames that can hold the strap serial are left out. About 5 MB and 20 seconds a reading." + (cut > 0 ? "\n\nThe " + cut + " oldest wait for another zip (" + ReadingsLib.SEND_MAX + " at most)." : ""))
                .setPositiveButton("Send", (dd, w) -> RunsZip.send(this, chosen)).setNegativeButton("Cancel", null).show();
    }

    /** A day's rows: ordinary and lab readings in one glass card (runs of them), each lead session on its own card. */
    private void dayRows148(List<ReadingsIndex.Item> day) {
        LinearLayout card = null; int inCard = 0;
        for (Object o : ReadingsLib.rows(day)) {
            if (o instanceof ReadingsLib.Session) { card = null; listBox.addView(sessionCard148((ReadingsLib.Session) o), lp(-1, -2, 8)); continue; }
            if (card == null) { card = new LinearLayout(this); card.setOrientation(LinearLayout.VERTICAL); card.setBackground(glass(this, 22)); card.setPadding(dpi(14), dpi(2), dpi(14), dpi(2)); listBox.addView(card, lp(-1, -2, 8)); inCard = 0; }
            if (inCard++ > 0) { View dv = new View(this); dv.setBackgroundColor(0x0FFFFFFF); card.addView(dv, new LinearLayout.LayoutParams(-1, Math.max(1, dpi(1)))); }
            card.addView(row((ReadingsIndex.Item) o), new LinearLayout.LayoutParams(-1, -2));
        }
    }

    /** ONE card for the lead-run readings of one sitting: the header (runs, time span, devices), then per run (in the order of the sitting) its row and every strap's numbers and the H10. */
    private View sessionCard148(ReadingsLib.Session s) {
        LinearLayout card = new LinearLayout(this); card.setOrientation(LinearLayout.VERTICAL); card.setBackground(round(alpha(VIOLET, 0.06f), 22, alpha(VIOLET, 0.45f), 1f)); card.setPadding(dpi(14), dpi(12), dpi(14), dpi(4));
        LinearLayout hd = hrow();
        String span = ReadingsIndex.fmt("HH:mm", s.from() * 1000L, TimeZone.getDefault()) + (s.runs.size() > 1 ? "\u2013" + ReadingsIndex.fmt("HH:mm", s.to() * 1000L, TimeZone.getDefault()) : "");
        hd.addView(caps("Lead session \u00b7 " + s.runs.size() + (s.runs.size() == 1 ? " run" : " runs") + " \u00b7 " + span), new LinearLayout.LayoutParams(0, -2, 1f));
        hd.addView(tv(s.devices(), 12.5f, VIOLET, 600));
        card.addView(hd);
        card.addView(tv(s.codes(), 12.5f, MUT, 400), lp(-1, -2, 4));
        for (ReadingsIndex.Item it : s.runs) {
            View dv = new View(this); dv.setBackgroundColor(0x14FFFFFF); card.addView(dv, lp(-1, Math.max(1, dpi(1)), 8));
            card.addView(row(it), new LinearLayout.LayoutParams(-1, -2));
            LinearLayout box = new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL); box.setPadding(dpi(22), 0, 0, dpi(10));
            if (it.lx.pkts.isEmpty()) box.addView(tv("No strap packets of this run on this phone (they are kept for the newest " + LeadStore.KEEP + ").", 12, MUT, 400));
            for (ReadingsLib.Pkt p : it.lx.pkts) { TextView pl = tv(ReadingsLib.pktLine(p), 12, INK, 400); pl.setLineSpacing(0, 1.15f); box.addView(pl, lp(-1, -2, 3)); }
            if (it.lx.h10) box.addView(tv("H10: recorded beside this run (its file goes with the run's pull)", 12, INK, 400), lp(-1, -2, 3));
            card.addView(box);
        }
        card.setContentDescription("Lead session, " + s.runs.size() + " runs, " + s.codes() + ", devices " + s.devices());
        return card;
    }

    /** TEST: a lead or ordinary reading that is a test (his mark, or LabMark on a reading the Lab shelf does not hold); test?: the app's suggestion. */
    private void badges148(LinearLayout l1, ReadingsIndex.Item it) {
        int st = ReadingsLib.status(it);
        boolean shelfSays = it.kind == ReadingsIndex.LAB && !ReadingsLib.TEST_ON.equals(it.lx.userTest);      // the LAB badge already says it
        if (st == ReadingsLib.REAL || shelfSays) return;
        boolean sug = st == ReadingsLib.SUGGESTED; int c = sug ? GOLD : BLUE;
        TextView b = tv(sug ? "test?" : "TEST", 11, c, 600); b.setPadding(dpi(7), dpi(3), dpi(7), dpi(3)); b.setBackground(round(sug ? 0 : alpha(c, 0.10f), 9, alpha(c, 0.6f), 1f));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2); p.leftMargin = dpi(6); l1.addView(b, p);
    }

    /** The press-and-hold sheet's library part: Share this reading (Research), why it is (not) a test, and the mark. */
    private void actions148(LinearLayout box, final ReadingsIndex.Item it, final Dialog d) {
        int h = Math.max(dpi(48), tapMin());
        if (UxKit.research(this)) box.addView(sheetBtn("Share this reading (page + data zip)", TEAL, new Runnable() { @Override public void run() { d.dismiss(); RunsZip.shareOne(ReadingsActivity.this, it); } }), lp(-1, h, 8));
        boolean mine = ReadingsLib.TEST_ON.equals(it.lx.userTest);
        String why = ReadingsLib.testWhy(it);
        if (!why.isEmpty() && !mine) { TextView w = tv(why + ". It never counts toward your usual ranges or Trends.", 12.5f, MUT, 400); w.setLineSpacing(0, 1.15f); box.addView(w, lp(-1, -2, 10)); return; }
        if (!mine && !it.lx.suggest.isEmpty()) { TextView w = tv("The app suggests a test run: " + it.lx.suggest + ".", 12.5f, GOLD, 400); w.setLineSpacing(0, 1.15f); box.addView(w, lp(-1, -2, 10)); }
        box.addView(sheetBtn(mine ? "Take the test mark off (a real reading)" : "Mark as test or lab run", mine ? GREEN : GOLD, new Runnable() { @Override public void run() { d.dismiss(); mark148(it, !ReadingsLib.TEST_ON.equals(it.lx.userTest)); } }), lp(-1, h, 8));
    }

    /** Writes the mark on a worker thread (one appended reading note), then reads the list again. */
    private void mark148(final ReadingsIndex.Item it, final boolean on) {
        final File dir = getExternalFilesDir(null); if (dir == null) return;
        new Thread(new Runnable() { @Override public void run() {
            try { ReadingsLib.markTest(dir, it.ts, on); } catch (Throwable ignored) { }
            ui.post(new Runnable() { @Override public void run() {
                if (isFinishing() || isDestroyed()) return;
                Toast.makeText(ReadingsActivity.this, on ? "Marked as a test or lab run: it no longer counts toward your usual ranges or Trends." : "Test mark taken off: it counts as a real reading again.", Toast.LENGTH_LONG).show();
                reload();
            } });
        } }, "readings-mark").start();
    }
    // 0.148.0 L end
    private int dpi(float v) { return Math.round(dp(this, v)); }
    private int tapMin() { return UxKit.bigTaps(this) ? dpi(54) : 0; }
    private TextView tv(String s, float sp, int color, int weight) {
        TextView t = new TextView(this); t.setText(s); t.setTextSize(sp); t.setTextColor(UxKit.muted(this, color)); t.setTypeface(font(this, weight)); t.setIncludeFontPadding(false); return t;
    }
    private TextView caps(String s) { TextView t = tv(s.toUpperCase(Locale.UK), 11, MUT, 400); t.setLetterSpacing(0.16f); return t; }
    private LinearLayout hrow() { LinearLayout r = new LinearLayout(this); r.setOrientation(LinearLayout.HORIZONTAL); r.setGravity(Gravity.CENTER_VERTICAL); return r; }
    private LinearLayout.LayoutParams lp(int w, int h, float top) { LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h); p.topMargin = dpi(top); return p; }
    private GradientDrawable round(int fill, float radiusDp, int stroke) { return round(fill, radiusDp, stroke, stroke == 0 ? 0f : 1f); }
    private GradientDrawable round(int fill, float radiusDp, int stroke, float strokeDp) {
        GradientDrawable g = new GradientDrawable(); g.setColor(fill); g.setCornerRadius(dp(this, radiusDp)); if (strokeDp > 0f && stroke != 0) g.setStroke(Math.max(1, Math.round(dp(this, strokeDp))), stroke); return g;
    }
}
