package com.noop.mgecg;

// FILE VERSION 0.155.0 (25 Dec 2026): (LIGHT6) six more pages; a page with nothing to draw yet has a quiet tab; the pages made with kit.js follow the phone's text size.      // 0.155.0 LIGHT6
// FILE VERSION 0.151.0 (23 Dec 2026): (LIGHT) shows one light page (assets/light) in a WebView, in its OWN PROCESS (":light" in the manifest), for the reason written in ReportActivity: a WebView update ends
//   every app process that holds one, so the logger's process must never load it. The page is one self-contained text (LightPages.html): no file, no address, no link is ever opened by it, and the app has
//   no INTERNET permission. The data comes as files from LightBuild (cacheDir/light/<token>/<page>.json); the tabs wait for theirs.
//   When this phone cannot draw it (no WebGL 2, the picture was lost, the first picture took over 10 s, the renderer ended) the page closes, says so and the normal screen opens; LightGate remembers it.

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.JavascriptInterface;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;

public class LightActivity extends Activity {
    // was: static final int BG = 0xFF07090C, ON = 0xFFF2F6FA, OFF = 0xFF93A0AE, BLUE = 0xFF2FA8F0;      // 0.155.0 LIGHT6 (was)
    static final int BG = 0xFF07090C, ON = 0xFFF2F6FA, OFF = 0xFF93A0AE, BLUE = 0xFF2FA8F0, QUIET = 0xFF66727F;      // 0.155.0 LIGHT6
    static final long FRAME_MS = 10000L, LOAD_MS = 20000L, POLL_MS = 150L, LONG_MS = 45000L;

    private final Handler ui = new Handler(Looper.getMainLooper());
    private WebView web; private FrameLayout box; private TextView wait; private HorizontalScrollView tabsScroll; private TextView[] tabs; private View[] marks;
    private String token = ""; private int start, page, serial; private boolean gone, resumed, lostAway, drawn, again; private long askedAt, resumedAt;
    // was: private String xJs, glowJs, font;      // 0.155.0 LIGHT6 (was)
    private String xJs, glowJs, kitJs, font; private boolean[] known;      // 0.155.0 LIGHT6

    private int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        try { if (Build.VERSION.SDK_INT >= 28) WebView.setDataDirectorySuffix("light"); } catch (Throwable ignored) { }      // set once per process; later calls throw and are ignored
        try { getWindow().setStatusBarColor(BG); getWindow().setNavigationBarColor(BG); } catch (Throwable ignored) { }
        Intent in = getIntent(); String t = in == null ? null : in.getStringExtra(LightBuild.X_TOKEN); token = t == null ? "" : t;
        start = page = LightPages.indexOf(saved != null ? saved.getString("page") : in == null ? null : in.getStringExtra(LightBuild.X_PAGE));
        LinearLayout root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setBackgroundColor(BG); root.setFitsSystemWindows(true);
        root.addView(bar(), new LinearLayout.LayoutParams(-1, dp(48)));
        box = new FrameLayout(this); root.addView(box, new LinearLayout.LayoutParams(-1, 0, 1f));
        wait = text("Lighting it up\u2026", 15, OFF); wait.setGravity(Gravity.CENTER); wait.setPadding(dp(28), 0, dp(28), dp(60)); wait.setBackgroundColor(BG); wait.setLineSpacing(0, 1.3f);
        box.addView(wait, new FrameLayout.LayoutParams(-1, -1));
        setContentView(root);
        // was: ui.post(new Runnable() { @Override public void run() { if (!gone) show(page); } });      // 0.155.0 LIGHT6 (was)
        ui.post(new Runnable() { @Override public void run() { if (!gone) show(page); } }); ui.postDelayed(look, 1000L);      // 0.155.0 LIGHT6
    }

    private TextView text(String s, float sp, int col) { TextView t = new TextView(this); t.setText(s); t.setTextSize(sp); t.setTextColor(col); try { t.setTypeface(HealthViews.font(this, 400)); } catch (Throwable e) { t.setTypeface(Typeface.DEFAULT); } return t; }

    private View bar() {
        LinearLayout b = new LinearLayout(this); b.setOrientation(LinearLayout.HORIZONTAL); b.setGravity(Gravity.CENTER_VERTICAL);
        TextView back = text("\u2039", 28, ON); back.setGravity(Gravity.CENTER); back.setPadding(0, 0, 0, dp(3)); back.setContentDescription("Back"); HealthActivity.asButton(back);
        // was: back.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { finish(); } });      // 0.155.0 LIGHTECG (was)
        back.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { onBackPressed(); } });      // 0.155.0 LIGHTECG
        b.addView(back, new LinearLayout.LayoutParams(dp(48), -1));
        tabsScroll = new HorizontalScrollView(this); tabsScroll.setHorizontalScrollBarEnabled(false); tabsScroll.setHorizontalFadingEdgeEnabled(true); tabsScroll.setFadingEdgeLength(dp(28)); LinearLayout row = new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL);
        // was: tabs = new TextView[LightPages.ALL.length]; marks = new View[tabs.length];      // 0.155.0 LIGHT6 (was)
        tabs = new TextView[LightPages.ALL.length]; marks = new View[tabs.length]; quiet = new boolean[tabs.length]; known = new boolean[tabs.length];      // 0.155.0 LIGHT6
        for (int i = 0; i < tabs.length; i++) {
            final int k = i; FrameLayout f = new FrameLayout(this); f.setMinimumWidth(dp(52));
            tabs[i] = text(LightPages.ALL[i].tab, 15, OFF); tabs[i].setSingleLine(true); tabs[i].setGravity(Gravity.CENTER); tabs[i].setPadding(dp(8), 0, dp(8), 0); f.addView(tabs[i], new FrameLayout.LayoutParams(-2, -1, Gravity.CENTER));
            marks[i] = new View(this); marks[i].setBackgroundColor(BLUE); FrameLayout.LayoutParams mp = new FrameLayout.LayoutParams(dp(22), dp(2), Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL); mp.bottomMargin = dp(6); f.addView(marks[i], mp);
            f.setContentDescription(LightPages.ALL[i].tab); HealthActivity.asButton(f); f.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { if (k != page) show(k); } });
            row.addView(f, new LinearLayout.LayoutParams(-2, -1));
        }
        tabsScroll.addView(row, new FrameLayout.LayoutParams(-2, -1)); b.addView(tabsScroll, new LinearLayout.LayoutParams(0, -1, 1f));
        return b;
    }

    private void show(int k) {
        page = k; final int s = ++serial; drawn = false; askedAt = System.currentTimeMillis(); wait.setText("Lighting it up\u2026"); wait.setVisibility(View.VISIBLE); wait.bringToFront();
        // was: for (int i = 0; i < tabs.length; i++) { tabs[i].setTextColor(i == k ? ON : OFF); marks[i].setVisibility(i == k ? View.VISIBLE : View.INVISIBLE); ((View) tabs[i].getParent()).setSelected(i == k); }      // 0.155.0 LIGHT6 (was)
        for (int i = 0; i < tabs.length; i++) { tabs[i].setTextColor(i == k ? ON : quiet[i] ? QUIET : OFF); marks[i].setVisibility(i == k ? View.VISIBLE : View.INVISIBLE); ((View) tabs[i].getParent()).setSelected(i == k); }      // 0.155.0 LIGHT6
        final View f = (View) tabs[k].getParent(); tabsScroll.post(new Runnable() { @Override public void run() { tabsScroll.smoothScrollTo(Math.max(0, f.getLeft() - (tabsScroll.getWidth() - f.getWidth()) / 2), 0); } });
        LightNightRead.want(LightBuild.dir(this, token), LightPages.ALL[k].id);      // 0.155.0 LIGHTNEXT
        poll(s);
    }

    // 0.155.0 LIGHTECG begin
    private String lead155 = ""; private int came155 = -1;
    /** A light of Twelve lights was tapped ("lead:V2"): its page opens on that lead; Back goes to the lights again. */
    private void openLead(String where) { if (where == null || !where.matches("lead:[A-Za-z0-9]{1,4}")) return; lead155 = where.substring(5); show(LightPages.indexOf("lead")); came155 = serial; }
    @Override public void onBackPressed() { if (!gone && came155 == serial) { came155 = -1; show(LightPages.indexOf("twelve")); } else super.onBackPressed(); }
    // 0.155.0 LIGHTECG end
    // 0.155.0 LIGHT6 begin
    private boolean[] quiet = new boolean[0]; private long looks;
    /** Once a second until every page's file is there (two minutes at most): a page with nothing to draw yet keeps its place in the row, written quietly. */
    private final Runnable look = new Runnable() { @Override public void run() {
        if (gone) return; boolean all = true; File d = LightBuild.dir(LightActivity.this, token); byte[] b = new byte[400];
        for (int i = 0; i < known.length; i++) {
            if (known[i]) continue; File f = new File(d, LightPages.ALL[i].id + ".json"); if (!f.isFile()) { all = false; continue; }
            try { FileInputStream in = new FileInputStream(f); int n; try { n = in.read(b); } finally { in.close(); } quiet[i] = n > 0 && LightPages.quiet(new String(b, 0, n, "UTF-8")); known[i] = true; if (quiet[i] && i != page) tabs[i].setTextColor(QUIET); } catch (Throwable e) { all = false; }
        }
        if (!all && ++looks < 120L) ui.postDelayed(this, 1000L);
    } };
    // 0.155.0 LIGHT6 end
    // 0.155.0 LIGHTNIGHT begin
    /** The line of a long reading (LightNightRead), or null. The wait counts from the last sign of life: that line, or the last page that was finished. */
    private String heard155() { File d = LightBuild.dir(this, token); String t = LightNightRead.progress(d, System.currentTimeMillis(), LONG_MS); askedAt = Math.max(askedAt, t != null ? new File(d, "progress.txt").lastModified() : d.lastModified()); return t; }
    // 0.155.0 LIGHTNIGHT end
    /** Waits for the page's file; the builder always writes one. */
    private void poll(final int s) {
        if (gone || s != serial) return;
        File f = new File(LightBuild.dir(this, token), LightPages.ALL[page].id + ".json");
        if (f.isFile()) { load(s, f); return; }
        // was: if (System.currentTimeMillis() - askedAt > LONG_MS) { wait.setText("Your numbers are not ready.\nGo back and open it again."); return; }      // 0.155.0 LIGHTNIGHT (was)
        String at155 = heard155(); if (System.currentTimeMillis() - askedAt > LONG_MS) { wait.setText("This one takes long.\nLeave it open, or look at another page."); ui.postDelayed(new Runnable() { @Override public void run() { poll(s); } }, 1000L); return; }      // 0.155.0 LIGHTNIGHT
        // was: if (System.currentTimeMillis() - askedAt > 1500L) wait.setText("Working out your numbers\u2026");      // 0.155.0 LIGHTNIGHT (was)
        if (at155 != null) wait.setText(at155); else if (System.currentTimeMillis() - askedAt > 1500L) wait.setText("Working out your numbers\u2026");      // 0.155.0 LIGHTNIGHT
        ui.postDelayed(new Runnable() { @Override public void run() { poll(s); } }, POLL_MS);
    }

    @SuppressLint({"SetJavaScriptEnabled", "AddJavascriptInterface"})
    private void load(final int s, File f) {
        try {
            // was: if (xJs == null) { xJs = new String(asset("x.js"), "UTF-8"); glowJs = new String(asset("glow.js"), "UTF-8"); font = Base64.encodeToString(asset("font.woff"), Base64.NO_WRAP); }      // 0.155.0 LIGHT6 (was)
            if (xJs == null) { xJs = new String(asset("x.js"), "UTF-8"); glowJs = new String(asset("glow.js"), "UTF-8"); kitJs = new String(asset("kit.js"), "UTF-8"); font = Base64.encodeToString(asset("font.woff"), Base64.NO_WRAP); }      // 0.155.0 LIGHT6
            FileInputStream in = new FileInputStream(f); String json; try { json = new String(all(in), "UTF-8"); } finally { in.close(); }
            // was: String html = LightPages.html(new String(asset(LightPages.ALL[page].id + ".html"), "UTF-8"), xJs, glowJs, font, json);      // 0.155.0 LIGHT6 (was)
            String html = LightPages.html(new String(asset(LightPages.ALL[page].id + ".html"), "UTF-8"), xJs, glowJs, kitJs, font, LightPages.pick(json, lead155), getResources().getConfiguration().fontScale);      // 0.155.0 LIGHT6
            drop();                                                          // a fresh WebView for every page: the old picture's memory goes with it
            web = new WebView(this); web.setBackgroundColor(BG); web.setLayerType(View.LAYER_TYPE_HARDWARE, null); web.setOverScrollMode(View.OVER_SCROLL_NEVER); web.setVerticalScrollBarEnabled(false);
            WebSettings w = web.getSettings(); w.setJavaScriptEnabled(true); w.setAllowFileAccess(false); w.setAllowContentAccess(false); w.setAllowFileAccessFromFileURLs(false); w.setAllowUniversalAccessFromFileURLs(false);
            w.setBlockNetworkLoads(true); w.setCacheMode(WebSettings.LOAD_NO_CACHE); w.setGeolocationEnabled(false); w.setTextZoom(100); w.setSupportZoom(false); w.setJavaScriptCanOpenWindowsAutomatically(false);
            web.addJavascriptInterface(new Bridge(s), "MGL"); web.setWebViewClient(new Client(s));
            box.addView(web, 0, new FrameLayout.LayoutParams(-1, -1));
            final WebView v = web; final String h = html;
            v.post(new Runnable() { @Override public void run() { if (gone || s != serial || v != web) return; v.loadDataWithBaseURL(null, h, "text/html", "UTF-8", null); } });      // after the first layout, so the page knows its size
            late(s, LOAD_MS);
        } catch (Throwable t) { fail(s, true, "start " + t.getClass().getSimpleName()); }
    }

    /** No first picture within ms while the page is on screen: too slow for this phone. */
    private void late(final int s, long ms) { ui.postDelayed(new Runnable() { @Override public void run() { if (!gone && s == serial && !drawn && resumed && sinceResume() >= Math.min(ms, FRAME_MS)) fail(s, false, "slow"); } }, ms); }      // back on screen for less than that: onResume's own look counts
    private long sinceResume() { return android.os.SystemClock.uptimeMillis() - resumedAt; }

    public final class Bridge {
        private final int s; Bridge(int s) { this.s = s; }
        @JavascriptInterface public void ready(String x) { ui.post(new Runnable() { @Override public void run() { if (gone || s != serial) return; drawn = true; wait.setVisibility(View.GONE); LightGate.drew(LightActivity.this); } }); }
        @JavascriptInterface public void fail(final String why) { ui.post(new Runnable() { @Override public void run() { LightActivity.this.fail(s, LightGate.hard(why), why); } }); }
        // was: @JavascriptInterface public void go(final String where) { ui.post(new Runnable() { @Override public void run() { if (!gone && s == serial && "ecg".equals(where)) startEcg(); } }); }      // 0.155.0 LIGHTECG (was)
        @JavascriptInterface public void go(final String where) { ui.post(new Runnable() { @Override public void run() { if (gone || s != serial) return; if ("ecg".equals(where)) startEcg(); else openLead(where); } }); }      // 0.155.0 LIGHTECG
    }

    private final class Client extends WebViewClient {
        private final int s; private boolean began; Client(int s) { this.s = s; }
        @Override public void onPageStarted(WebView v, String url, android.graphics.Bitmap icon) { if (!began) { began = true; late(s, FRAME_MS); } }
        @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) { return true; }
        @SuppressWarnings("deprecation") @Override public boolean shouldOverrideUrlLoading(WebView v, String url) { return true; }
        @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {      // nothing outside the page itself is ever answered
            String u = r == null || r.getUrl() == null ? "" : r.getUrl().toString();
            return u.startsWith("data:") || u.startsWith("about:") ? null : new WebResourceResponse("text/plain", "UTF-8", new ByteArrayInputStream(new byte[0]));
        }
        @Override public boolean onRenderProcessGone(WebView v, RenderProcessGoneDetail d) { drop(); fail(s, d != null && d.didCrash(), "renderer"); return true; }      // true: the app's process stays; a renderer the phone closed for memory counts as a slow one
    }

    private void startEcg() {      // the same call as the ECG reminder's and the widget's Start
        try { startActivity(new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT).putExtra("stay", true).putExtra("start_ecg", true)); } catch (Throwable ignored) { }
        finish();
    }

    private void fail(int s, boolean hard, String why) {
        if (gone || s != serial) return;
        if (!resumed) { lostAway = true; return; }                             // the picture was dropped while the screen was away: it is drawn again on the way back
        if (!again && LightGate.lostOnReturn(why, sinceResume())) { again = true; show(page); return; }      // the phone was off: the picture was dropped then, but the word of it comes only now; drawn once more
        if (page != start && (why == null || !why.startsWith("no WebGL"))) { drawn = true; drop(); wait.setText("This picture could not be drawn.\nThe other pages still work."); wait.setVisibility(View.VISIBLE); wait.bringToFront(); return; }      // 0.155.0 LIGHTONE: one bad page never hides the others
        gone = true; LightGate.failed(this, hard, why);
        Toast.makeText(getApplicationContext(), "This phone could not draw it", Toast.LENGTH_LONG).show();
        if (page != start) {                                                   // the normal screen of the page asked for (the one it was opened from is right underneath)
            Intent i = new Intent(this, HealthActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT); String id = LightPages.ALL[page].id;
            // was: i.putExtra("tab", id.equals("night") ? NavRules.REST : id.equals("ecg") ? NavRules.ECG : NavRules.TODAY); if (id.equals("recovery")) i.putExtra(NavRules.EXTRA_RING, 0);      // 0.155.0 LIGHT6 (was)
            i.putExtra("tab", id.equals("night") || id.equals("sea") ? NavRules.REST : id.equals("ecg") || id.equals("twelve") || id.equals("loop") || id.equals("pwave") || id.equals("breath") || " lead sdip parts clock faster arrow ".contains(" " + id + " ") ? NavRules.ECG : NavRules.TODAY); if (id.equals("recovery")) i.putExtra(NavRules.EXTRA_RING, 0);      // 0.155.0 LIGHT6
            try { startActivity(i); } catch (Throwable ignored) { }
        }
        finish();
    }

    private byte[] asset(String n) throws java.io.IOException { InputStream in = getAssets().open("light/" + n); try { return all(in); } finally { in.close(); } }
    private static byte[] all(InputStream in) throws java.io.IOException { ByteArrayOutputStream o = new ByteArrayOutputStream(); byte[] b = new byte[16384]; int k; while ((k = in.read(b)) > 0) o.write(b, 0, k); return o.toByteArray(); }

    private void drop() { WebView w = web; web = null; if (w == null) return; try { ((ViewGroup) w.getParent()).removeView(w); } catch (Throwable ignored) { } try { w.removeJavascriptInterface("MGL"); w.stopLoading(); w.destroy(); } catch (Throwable ignored) { } }

    @Override protected void onSaveInstanceState(Bundle b) { super.onSaveInstanceState(b); b.putString("page", LightPages.ALL[page].id); }
    @Override protected void onResume() {
        super.onResume(); resumed = true; again = false; resumedAt = android.os.SystemClock.uptimeMillis();
        try { if (web != null) web.onResume(); } catch (Throwable ignored) { }
        if (lostAway) { lostAway = false; show(page); } else if (web != null && !drawn) late(serial, FRAME_MS);
    }
    @Override protected void onPause() { resumed = false; try { if (web != null) web.onPause(); } catch (Throwable ignored) { } super.onPause(); }
    // was: @Override protected void onDestroy() { gone = true; serial++; ui.removeCallbacksAndMessages(null); drop(); super.onDestroy(); }      // 0.155.0 LIGHTNIGHT (was)
    @Override protected void onDestroy() { gone = true; serial++; ui.removeCallbacksAndMessages(null); if (isFinishing()) LightNightRead.close(LightBuild.dir(this, token)); drop(); super.onDestroy(); }      // 0.155.0 LIGHTNIGHT
}
