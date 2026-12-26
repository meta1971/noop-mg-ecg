package com.noop.mgecg;

// FILE VERSION 0.153.0 (24 Dec 2026): (BODYFIX) what he wears is read fresh from the file that Today also writes.
// FILE VERSION 0.153.0 (24 Dec 2026): (BODYTEACH) what he wears is remembered and only that is asked; the belt starts and stops with the session; the learner gets every frame; a box to type a name.
// FILE VERSION 0.153.0 (24 Dec 2026): (BODYFIX) a tuning goes into the running solver (BodySolver.tune); no new set-up is forced.
// FILE VERSION 0.153.0 (24 Dec 2026): (BODYVIEW) 'My body, live': the 3D body from the three straps and the H10, with movement tests and the tuner. Its own process (':body'), as LightActivity: a web view never
//   loads in the logger's process. The page (assets/body/body3d.html) is one self-contained text; no file, address or link is opened by it and the app has no INTERNET permission.
//   The steps are BodyFlow's, the picture BodySolver's: both run on ONE thread of their own (work), which also gets the frames (BODY_LIVE, only under the signature permission of the lead link). It makes 25 pictures a
//   second and hands them over three at a time; while the page still has the last batch the next one is thrown away, so a slow phone shows fewer pictures, never late ones.
//   The page sends BODY_CTRL 'start' only from his tap, 'beat' every 10 s, 'stop' on STOP and when the screen is left; without a beat the copies stop by themselves. The straps' commands are not made here.
//   A phone that cannot draw 3D gets the plain figure (BodyStick) and the same panel as plain views. Copy A only.

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.util.Base64;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.ValueCallback;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;


import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.Locale;

public class BodyActivity extends Activity implements BodyFlow.Out {
    static final String ACTION_LIVE = "com.noop.mgecg.action.BODY_LIVE", ACTION_CTRL = "com.noop.mgecg.action.BODY_CTRL", PREFS = "body_tune", KEY = "line", WEAR = "wear", MOUNTS = "mounts";
    static final int BG = 0xFF0C1118, PANEL = 0xFF111922, INK = 0xFFF2F6FA, MUT = 0xFFA9B5C1, BLUE = 0xFF2FA8F0, RED = 0xFFE5484D, TILE = 0xFF1A2430;
    static final long STEP_MS = 120L, FRAME_MS = 40L, DRAW_MS = 12000L;

    private final Handler ui = new Handler(Looper.getMainLooper());
    private HandlerThread thread; private Handler work;
    private WebView web; private FrameLayout box; private LinearLayout plain, plainPanel; private BodyStick stick; private TextView wait, stop;
    private volatile boolean gone, shown, pageReady, sending; private volatile long sentAt; private volatile String lastPanel = "", picture = "stand"; private boolean resumed; private long resumedAt;
    private TextToSpeech tts; private volatile boolean ttsOk; private int said;
    // on the work thread only
    private BodyFlow flow; private BodySolver solver; private MoveDesk desk; private TeachDesk teach; private long frameT, chestHrAt; private boolean ran; private int taught;

    /** This page lives on copy A: the frames of all copies are sent to it. */
    static boolean home() { return !CopyB.B && !BuildConfig.COPY_H; }
    static void open(Context c) { try { c.startActivity(new Intent(c, BodyActivity.class)); } catch (Throwable ignored) { } }

    @Override protected void attachBaseContext(Context base) { super.attachBaseContext(UxKit.scaled(base)); }

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        try { if (Build.VERSION.SDK_INT >= 28) WebView.setDataDirectorySuffix("body"); } catch (Throwable ignored) { }      // once per process
        try { getWindow().setStatusBarColor(BG); getWindow().setNavigationBarColor(PANEL); } catch (Throwable ignored) { }
        setVolumeControlStream(android.media.AudioManager.STREAM_ALARM);                                              // the voice speaks there, as in the guided readings
        LinearLayout root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setBackgroundColor(BG); root.setFitsSystemWindows(true);
        LinearLayout bar = new LinearLayout(this); bar.setGravity(Gravity.CENTER_VERTICAL); bar.setPadding(dp(4), 0, dp(12), 0);
        TextView back = text("\u2039", 28, INK, 400); back.setGravity(Gravity.CENTER); back.setPadding(0, 0, 0, dp(3)); back.setContentDescription("Back"); HealthActivity.asButton(back);
        back.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { finish(); } });
        bar.addView(back, new LinearLayout.LayoutParams(dp(48), dp(48)));
        TextView title = text("My body, live", 18, INK, 500); title.setSingleLine(true); title.setPadding(dp(4), 0, dp(8), 0); bar.addView(title, new LinearLayout.LayoutParams(0, -2, 1f));
        stop = text("STOP", 15, 0xFFFFFFFF, 600); stop.setGravity(Gravity.CENTER); stop.setPadding(dp(22), 0, dp(22), 0); stop.setMinHeight(dp(48)); stop.setContentDescription("Stop"); HealthActivity.asButton(stop);
        stop.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { tap("stop"); } }); stopLook(false);
        bar.addView(stop, new LinearLayout.LayoutParams(-2, dp(48)));
        root.addView(bar, new LinearLayout.LayoutParams(-1, dp(56)));
        box = new FrameLayout(this); root.addView(box, new LinearLayout.LayoutParams(-1, 0, 1f));
        wait = text("Drawing the figure\u2026", 15, MUT, 400); wait.setGravity(Gravity.CENTER); wait.setBackgroundColor(BG); box.addView(wait, new FrameLayout.LayoutParams(-1, -1));
        setContentView(root);
        try { tts = new TextToSpeech(getApplicationContext(), new TextToSpeech.OnInitListener() { @Override public void onInit(int s) { voiceReady(s); } }); } catch (Throwable t) { tts = null; }
        thread = new HandlerThread("body"); thread.start(); work = new Handler(thread.getLooper());
        final float scale = Math.max(1f, Math.min(1.6f, getResources().getConfiguration().fontScale));
        work.post(new Runnable() { @Override public void run() { begin(scale); } });
        ui.post(new Runnable() { @Override public void run() { if (!gone) load(); } });
    }

    // ------------------------------------------------------------------ the work thread
    private void begin(float scale) {
        String line = prefs().getString(KEY, ""); solver = solver(line); desk = new MoveDesk(getFilesDir(), line); teach = new TeachDesk(getFilesDir()); final Context app = getApplicationContext(); TeachDesk.note = new TeachDesk.Note() { @Override public void line(String s) { app.sendBroadcast(new Intent(ACTION_CTRL).setComponent(new ComponentName(app.getPackageName(), LeadLink.RECEIVER)).putExtra("op", "note").putExtra("text", s), LeadLink.PERM); } }; flow = new BodyFlow(this, desk, teach); flow.wears(prefs().getString(WEAR, there())); flow.scale = scale; flow.voice = tts != null;
        IntentFilter f = new IntentFilter(ACTION_LIVE);
        try { if (Build.VERSION.SDK_INT >= 33) registerReceiver(ear, f, LeadLink.PERM, work, Context.RECEIVER_EXPORTED); else registerReceiver(ear, f, LeadLink.PERM, work); } catch (Throwable t) { log("BODY_VIEW no receiver " + t); }
        work.post(step);
    }
    /** Every new solver knows how the straps sat after the last walk. */
    private BodySolver solver(String line) { BodySolver s = new BodySolver(BodyTune.parse(line)); s.remember(prefs().getString(MOUNTS, "")); s.wear(flow == null ? BodyFlow.FIRST : flow.wear); taught = 0; return s; }
    /** Read fresh: 'Record my movements' on Today, another process, writes what he wears into the same file. With MODE_PRIVATE this process went on with what it had read, and its next write put the old set back. */
    @SuppressWarnings("deprecation") private android.content.SharedPreferences prefs() { return getSharedPreferences(PREFS, MODE_MULTI_PROCESS); }

    /** The frames and answers of the copies; delivered on the work thread, only from an app that holds the lead link's signature permission. */
    private final BroadcastReceiver ear = new BroadcastReceiver() { @Override public void onReceive(Context c, Intent in) {
        try {
            if (flow == null || !flow.on() || in == null) return; long now = System.currentTimeMillis(), rx = in.getLongExtra("rx_ms", now); String l = in.getStringExtra("letter"), k = in.getStringExtra("kind"); if (BodyFlow.index(l) < 0 || k == null || !flow.worn(BodyFlow.index(l))) return;      // a strap he did not choose may send for another reason
            if (k.equals("STATE")) { flow.state(l, in.getStringExtra("state"), in.getStringExtra("why"), now); return; }
            if (k.equals("HR")) { int hr = in.getIntExtra("hr", 0); if (hr < 25 || hr > 230) return; if (l.equals("H")) chestHrAt = now; if (l.equals("H") || now - chestHrAt > 10000L && l.equals("A")) solver.hr(hr); return; }      // the belt's rate first
            byte[] f = in.getByteArrayExtra("f"); if (f == null || f.length < 16) return;
            if (k.equals("R21") && !l.equals("H")) { flow.frame(l, now); solver.strap(l, f, rx); teach.learner.strap(l, f, rx); } else if (k.equals("ACC") && l.equals("H")) { flow.frame(l, now); solver.chest(f, rx); teach.learner.chest(f, in.getLongExtra("tns", 0L), rx); }
        } catch (Throwable t) { log("BODY_VIEW frame " + t); }
    } };

    private final Runnable step = new Runnable() { @Override public void run() {
        if (gone) return; long t0 = System.currentTimeMillis();
        try { round(t0); } catch (Throwable t) { log("BODY_VIEW step " + t); }
        // was: work.postDelayed(this, Math.max(10L, STEP_MS - (System.currentTimeMillis() - t0)));      // 0.155.0 AWAYSLOW (was)
        work.postDelayed(this, away155 && (flow == null || !flow.on()) ? 1000L : Math.max(10L, STEP_MS - (System.currentTimeMillis() - t0)));      // 0.155.0 AWAYSLOW
    } };

    private void round(long now) {
        flow.delayS = solver.delayS(); flow.memory = solver.fromMemory(); flow.tick(now, flow.on() ? solver.calib() : "");
        if (solver.learned() != taught) { taught = solver.learned(); prefs().edit().putString(MOUNTS, solver.mounts()).commit(); }
        if (flow.on()) {      // the solver works from the start (its set-up runs inside); the pictures are shown once he has stood and walked
            boolean show = flow.shows(); if (frameT < now - 400L || frameT > now) frameT = now - STEP_MS; StringBuilder b = null; String last = null; boolean test = flow.at == BodyFlow.RUN;
            while (frameT + FRAME_MS <= now) {
                frameT += FRAME_MS; String j = solver.frameJson(frameT); if (j != null && show) { if (b == null) b = new StringBuilder("P.frames(["); else b.append(','); b.append(j); last = j; }
                if (test) { BodySolver.Snap s = solver.snap(frameT); if (s != null) desk.snap(s.tMs, s.angles, s.move, s.have, j); }
            }
            if (b != null && flow.liveCount(now) > 0) { String gap = flow.gap(last, now); picture(b.append("],\"").append(gap).append("\")").toString(), last, gap); }
        }
        if (flow.on() != ran) { ran = flow.on(); final boolean r = ran; ui.post(new Runnable() { @Override public void run() { if (gone) return; stopLook(r); if (r) getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); } }); }
        String p = flow.panel(now); if (!p.equals(lastPanel)) { lastPanel = p; ui.post(new Runnable() { @Override public void run() { showPanel(); } }); }
    }

    /** One batch to the page; dropped while the page is still busy with the last one. */
    private void picture(final String js, final String last, final String gap) {
        long now = System.currentTimeMillis(); if (sending && now - sentAt < 3000L) return; sending = true; sentAt = now;
        ui.post(new Runnable() { @Override public void run() {
            if (gone || !resumed) { sending = false; return; }
            if (stick != null) { stick.frame(last, gap); sending = false; return; }
            if (web == null || !pageReady) { sending = false; return; }
            try { web.evaluateJavascript(js, new ValueCallback<String>() { @Override public void onReceiveValue(String v) { sending = false; } }); } catch (Throwable t) { sending = false; }
        } });
    }

    private void tap(final String id) { final Handler w = work; if (w == null || gone) return; w.post(new Runnable() { @Override public void run() { if (flow == null) return; try { flow.tap(id, System.currentTimeMillis()); round(System.currentTimeMillis()); } catch (Throwable t) { log("BODY_VIEW tap " + id + " " + t); } } }); }

    private void send(String pkg, String l, String op, long session) {
        try { sendBroadcast(new Intent(ACTION_CTRL).setComponent(new ComponentName(pkg, LeadLink.RECEIVER)).addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES | Intent.FLAG_RECEIVER_FOREGROUND).putExtra("op", op).putExtra("session", session).putExtra("min", BodyFlow.MIN).putExtra("wear", flow.wear), LeadLink.PERM); }
        catch (Throwable t) { log("BODY_VIEW " + op + " to " + l + " " + t); }
    }
    // BodyFlow.Out, on the work thread
    @Override public void worn(String letters) { solver.wear(letters); }
    /** The first time: the straps whose copy of the app is on this phone. */
    private String there() { StringBuilder b = new StringBuilder(); for (String p : TriGo.PKGS) try { getPackageManager().getPackageInfo(p, 0); b.append(TriGo.suffix(p)); } catch (Throwable ignored) { } return b.toString(); }
    private String told = "";      // the letters this session has asked; one that is no longer worn hears the new set once and ends
    @Override public void wear(String letters) { prefs().edit().putString(WEAR, letters).commit(); }
    @Override public void ask(final String title, final String old) {
        ui.post(new Runnable() { @Override public void run() {
            if (gone || isFinishing()) return; final android.widget.EditText e = new android.widget.EditText(BodyActivity.this); e.setText(old); e.setSelection(old.length()); e.setSingleLine(true); e.setHint("For example: Post box"); e.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES); e.setFilters(new android.text.InputFilter[] { new android.text.InputFilter.LengthFilter(24) });
            FrameLayout f = new FrameLayout(BodyActivity.this); f.setPadding(dp(20), dp(8), dp(20), 0); f.addView(e);
            final android.app.AlertDialog d = new android.app.AlertDialog.Builder(BodyActivity.this, android.R.style.Theme_DeviceDefault_Dialog_Alert).setTitle(title).setView(f)
                    .setPositiveButton("OK", new android.content.DialogInterface.OnClickListener() { @Override public void onClick(android.content.DialogInterface x, int w) { typed(e.getText().toString()); } }).setNegativeButton("Cancel", null).create();
            if (d.getWindow() != null) d.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
            e.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE); e.setOnEditorActionListener(new TextView.OnEditorActionListener() { @Override public boolean onEditorAction(TextView v, int a, android.view.KeyEvent k) { if (a != android.view.inputmethod.EditorInfo.IME_ACTION_DONE) return false; d.dismiss(); typed(e.getText().toString()); return true; } });
            box2 = d; d.show(); e.requestFocus();
        } });
    }
    private android.app.AlertDialog box2;
    private void typed(final String s) { final Handler w = work; if (w == null || gone) return; w.post(new Runnable() { @Override public void run() { if (flow == null) return; try { flow.typed(s, System.currentTimeMillis()); round(System.currentTimeMillis()); } catch (Throwable t) { log("BODY_VIEW typed " + t); } } }); }
    @Override public void ctrl(String op, long session) {
        boolean belt = flow.worn(3), start = op.equals("start"); String all = start ? flow.wear + told : flow.wear; belt |= start && told.contains("H"); told = op.equals("stop") ? "" : flow.wear;
        for (String pkg : TriGo.PKGS) {
            String l = TriGo.suffix(pkg); if (!all.contains(l) && !(belt && l.equals("A"))) continue;      // the belt's frames come through copy A
            boolean there; try { getPackageManager().getPackageInfo(pkg, 0); there = true; } catch (Throwable t) { there = false; }
            if (!there) { if (op.equals("start")) flow.state(l, "refused", "MG Heart " + l + " is not on this phone", System.currentTimeMillis()); continue; }
            send(pkg, l, op, session);      // copy A starts the belt with the session when H is worn and stops it only when this session started it (BodyLink)
        }
        if (!op.equals("beat")) log("BODY_VIEW " + op + " session=" + session);
        if (op.equals("start") && !ran) solver = solver(prefs().getString(KEY, ""));      // a new session, a new solver
        if (op.equals("stop")) { frameT = 0L; chestHrAt = 0L; }
    }
    @Override public void calib(long nowMs, boolean fresh) { solver.startCalib(nowMs, fresh); }
    @Override public void tuned(String line) { prefs().edit().putString(KEY, line).commit(); solver.tune(BodyTune.parse(line)); }
    @Override public void picture(final String which) { picture = which; ui.post(new Runnable() { @Override public void run() { js("P." + which + "()"); if (stick != null) stick.frame(which.equals("live") ? null : STAND, unworn); } }); }
    static final String STAND = "{\"joints\":{\"chest\":[1,0,0,0],\"forearm_L\":[1,0,0,0],\"forearm_R\":[1,0,0,0]}}";
    @Override public boolean say(final String words) {
        try { if (tts == null || !ttsOk || words == null) return false; Bundle b = new Bundle(); b.putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, android.media.AudioManager.STREAM_ALARM); return tts.speak(words, TextToSpeech.QUEUE_FLUSH, b, "body" + (++said)) == TextToSpeech.SUCCESS; } catch (Throwable t) { return false; }
    }
    @Override public void beep(boolean end) {
        try { final android.media.ToneGenerator g = new android.media.ToneGenerator(android.media.AudioManager.STREAM_ALARM, 90); g.startTone(end ? android.media.ToneGenerator.TONE_PROP_BEEP2 : android.media.ToneGenerator.TONE_PROP_BEEP, 300); ui.postDelayed(new Runnable() { @Override public void run() { try { g.release(); } catch (Throwable ignored) { } } }, 900L); } catch (Throwable ignored) { }
    }
    /** An English voice of the phone itself, slow; a voice that needs the network is never picked. */
    private void voiceReady(int s) {
        boolean ok = s == TextToSpeech.SUCCESS && tts != null;
        if (ok) try {
            int r = tts.setLanguage(Locale.UK); if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) r = tts.setLanguage(Locale.ENGLISH); ok = r >= 0;
            android.speech.tts.Voice v = tts.getVoice(); if (ok && v != null && v.isNetworkConnectionRequired()) { ok = false; for (android.speech.tts.Voice x : tts.getVoices()) if (!x.isNetworkConnectionRequired() && "en".equals(x.getLocale().getLanguage()) && !x.getFeatures().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED)) { tts.setVoice(x); ok = true; if ("GB".equals(x.getLocale().getCountry())) break; } }
            tts.setSpeechRate(0.85f);
            tts.setOnUtteranceProgressListener(new android.speech.tts.UtteranceProgressListener() {
                private void end(final String id) { work.post(new Runnable() { @Override public void run() { if (flow != null && id != null && id.equals("body" + said)) flow.spoke(System.currentTimeMillis()); } }); }
                @Override public void onStart(String id) { } @Override public void onDone(String id) { end(id); } @SuppressWarnings("deprecation") @Override public void onError(String id) { end(id); }
            });
        } catch (Throwable t) { ok = false; }
        ttsOk = ok; final boolean o = ok; if (work != null) work.post(new Runnable() { @Override public void run() { if (flow != null) flow.voice = o; } });
    }

    // ------------------------------------------------------------------ the page
    @SuppressLint({"SetJavaScriptEnabled", "AddJavascriptInterface"})
    private void load() {
        try {
            String html = new String(asset("body/body3d.html"), "UTF-8").replace("url(font.woff)", "url(data:font/woff;base64," + Base64.encodeToString(asset("light/font.woff"), Base64.NO_WRAP) + ")");
            web = new WebView(this); web.setBackgroundColor(BG); web.setLayerType(View.LAYER_TYPE_HARDWARE, null); web.setOverScrollMode(View.OVER_SCROLL_NEVER); web.setVerticalScrollBarEnabled(false);
            WebSettings w = web.getSettings(); w.setJavaScriptEnabled(true); w.setAllowFileAccess(false); w.setAllowContentAccess(false); w.setAllowFileAccessFromFileURLs(false); w.setAllowUniversalAccessFromFileURLs(false);
            w.setBlockNetworkLoads(true); w.setCacheMode(WebSettings.LOAD_NO_CACHE); w.setGeolocationEnabled(false); w.setTextZoom(100); w.setSupportZoom(false); w.setJavaScriptCanOpenWindowsAutomatically(false);      // the text size comes with the panel (scale)
            web.addJavascriptInterface(new Bridge(), "MGB"); web.setWebViewClient(new Client()); box.addView(web, 0, new FrameLayout.LayoutParams(-1, -1));
            final String h = html; final WebView v = web; v.post(new Runnable() { @Override public void run() { if (!gone && v == web) v.loadDataWithBaseURL(null, h, "text/html", "UTF-8", null); } });
            late();
        } catch (Throwable t) { plain("start " + t.getClass().getSimpleName()); }
    }
    /** No first picture after 12 s on screen: the plain figure. */
    private void late() { ui.postDelayed(new Runnable() { @Override public void run() { if (gone || pageReady || stick != null) return; if (resumed && android.os.SystemClock.uptimeMillis() - resumedAt >= DRAW_MS - 200L) plain("slow"); else if (resumed) late(); } }, DRAW_MS); }

    public final class Bridge {
        @JavascriptInterface public void ready(String x) { ui.post(new Runnable() { @Override public void run() { if (gone || stick != null) return; pageReady = true; wait.setVisibility(View.GONE); js("P." + picture + "()"); showPanel(); } }); }
        @JavascriptInterface public void fail(final String why) { ui.post(new Runnable() { @Override public void run() { plain(why); } }); }
        @JavascriptInterface public void tap(String id) { BodyActivity.this.tap(id); }
    }
    private final class Client extends WebViewClient {
        @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) { return true; }
        @SuppressWarnings("deprecation") @Override public boolean shouldOverrideUrlLoading(WebView v, String url) { return true; }
        @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {      // nothing outside the page itself is ever answered
            String u = r == null || r.getUrl() == null ? "" : r.getUrl().toString(); return u.startsWith("data:") || u.startsWith("about:") ? null : new WebResourceResponse("text/plain", "UTF-8", new ByteArrayInputStream(new byte[0]));
        }
        @Override public boolean onRenderProcessGone(WebView v, RenderProcessGoneDetail d) { drop(); plain("renderer"); return true; }
    }
    private void js(String s) { if (web != null && pageReady && !gone) try { web.evaluateJavascript(s, null); } catch (Throwable ignored) { } }
    private void showPanel() { if (gone) return; String p = lastPanel; if (p.isEmpty()) return; if (stick != null) plainPanel(p); else js("P.panel(" + p + ")"); }
    private void drop() { WebView w = web; web = null; pageReady = false; if (w == null) return; try { ((ViewGroup) w.getParent()).removeView(w); } catch (Throwable ignored) { } try { w.removeJavascriptInterface("MGB"); w.stopLoading(); w.destroy(); } catch (Throwable ignored) { } }

    // ------------------------------------------------------------------ the plain figure and panel
    private void plain(String why) {
        if (gone || stick != null) return; log("BODY_VIEW plain figure: " + why); drop(); wait.setVisibility(View.GONE); sending = false;
        plain = new LinearLayout(this); plain.setOrientation(LinearLayout.VERTICAL); stick = new BodyStick(this); plain.addView(stick, new LinearLayout.LayoutParams(-1, 0, 58f));
        ScrollView s = new ScrollView(this); s.setBackgroundColor(PANEL); plainPanel = new LinearLayout(this); plainPanel.setOrientation(LinearLayout.VERTICAL); plainPanel.setPadding(dp(16), dp(12), dp(16), dp(14)); s.addView(plainPanel, new FrameLayout.LayoutParams(-1, -2));
        plain.addView(s, new LinearLayout.LayoutParams(-1, 0, 42f)); box.addView(plain, new FrameLayout.LayoutParams(-1, -1)); if (!picture.equals("live")) stick.frame(STAND, unworn); showPanel();
    }
    private String plainKind = "", plainMade = "", unworn = "";
    private void plainPanel(String json) {
        if (json.equals(plainMade)) return; plainMade = json; LinearLayout p = plainPanel; p.removeAllViews();
        try {
            JSONObject o = new JSONObject(json); String kind = o.optString("kind"); if (!kind.equals(plainKind)) { plainKind = kind; ((ScrollView) p.getParent()).scrollTo(0, 0); }
            String w = o.optString("wear", BodyFlow.LETTERS), u = BodyFlow.unworn(w); if (!u.equals(unworn)) { unworn = u; if (!picture.equals("live")) stick.frame(STAND, u); }
            if (kind.equals("demo")) row(p, "This phone cannot draw the 3D figure, so there is no demo. Your own movement is shown as a plain figure.", 15, MUT, 400);
            if (o.has("cue")) row(p, o.getString("cue") + (o.has("count") ? "   " + o.getString("count") : ""), 27, o.optBoolean("go") ? 0xFF5BD68A : INK, 600);
            if (o.has("head")) row(p, o.getString("head"), 20, INK, 600); if (o.has("text") && !kind.equals("demo")) row(p, o.getString("text"), 15, MUT, 400);
            JSONArray a = o.optJSONArray("chips"); if (a != null) for (int i = 0; i < a.length(); i++) { JSONObject d = a.getJSONObject(i); boolean on = d.optBoolean("on"); button(p, (on ? "\u2713  " : "") + d.getString("l") + "  " + d.getString("name"), d.getString("id"), on ? 0xFF2B5F9E : TILE, on ? INK : MUT, true); }
            if (o.has("guess")) { row(p, o.getJSONObject("guess").getString("text"), 18, INK, 600); button(p, "Right", "right", TILE, 0xFF5BD68A, true); button(p, "No", "no", TILE, 0xFFFF8490, true); }
            a = o.optJSONArray("dots"); if (a != null) for (int i = 0; i < a.length(); i++) { JSONObject d = a.getJSONObject(i); String st = d.getString("state"); row(p, (st.equals("on") ? "\u25CF " : "\u25CB ") + d.getString("name") + ": " + d.getString("say"), 15, st.equals("on") ? 0xFF5BD68A : st.equals("off") ? 0xFFFF8490 : INK, 400); }
            a = o.optJSONArray("nums"); if (a != null) for (int i = 0; i < a.length(); i++) { JSONObject d = a.getJSONObject(i); row(p, d.getString("v") + "  " + d.getString("k"), 16, INK, 400); }
            a = o.optJSONArray("rows"); if (a != null) for (int i = 0; i < a.length(); i++) { JSONArray r = a.getJSONArray(i); StringBuilder b = new StringBuilder(); for (int k = 0; k < r.length(); k++) b.append(k > 0 ? "  |  " : "").append(r.getString(k)); row(p, b.toString(), 14, i == 0 ? MUT : INK, 400); }
            a = o.optJSONArray("list"); if (a != null) for (int i = 0; i < a.length(); i++) { JSONObject d = a.getJSONObject(i); if (d.has("cap")) row(p, d.getString("cap"), 13, MUT, 400); else button(p, d.getString("name") + (d.optString("say").isEmpty() ? "" : "\n" + d.getString("say")), d.getString("id"), TILE, INK, true); }
            a = o.optJSONArray("mains"); if (a != null) for (int i = 0; i < a.length(); i++) button(p, a.getJSONObject(i).getString("text"), a.getJSONObject(i).getString("id"), i == 0 ? BLUE : 0xFF2B5F9E, i == 0 ? 0xFF05131E : INK, true);
            JSONObject m = o.optJSONObject("main"); if (m != null) button(p, m.getString("text"), m.getString("id"), BLUE, 0xFF05131E, !m.optBoolean("off"));
            a = o.optJSONArray("more"); if (a != null) for (int i = 0; i < a.length(); i++) button(p, a.getJSONObject(i).getString("text"), a.getJSONObject(i).getString("id"), TILE, 0xFFCFE4FF, true);
            String n = o.optString("note"); if (!n.isEmpty()) row(p, n, 13, MUT, 400);
        } catch (Throwable t) { log("BODY_VIEW plain panel " + t); }
    }
    private void row(LinearLayout p, String s, float sp, int col, int weight) { TextView t = text(s, sp, col, weight); t.setPadding(0, dp(4), 0, dp(4)); p.addView(t, new LinearLayout.LayoutParams(-1, -2)); }
    private void button(LinearLayout p, String s, final String id, int bg, int fg, boolean on) {
        TextView t = text(s, 16, fg, 600); t.setGravity(Gravity.CENTER); t.setMinHeight(dp(50)); t.setPadding(dp(12), dp(6), dp(12), dp(6)); t.setBackground(round(bg)); HealthActivity.asButton(t); t.setEnabled(on); t.setAlpha(on ? 1f : 0.45f);
        t.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { tap(id); } }); LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(-1, -2); l.topMargin = dp(8); p.addView(t, l);
    }

    // ------------------------------------------------------------------ small things
    private int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }
    private GradientDrawable round(int col) { GradientDrawable g = new GradientDrawable(); g.setColor(col); g.setCornerRadius(dp(25)); return g; }
    private TextView text(String s, float sp, int col, int weight) { TextView t = new TextView(this); t.setText(s); t.setTextSize(sp); t.setTextColor(col); try { t.setTypeface(HealthViews.font(this, weight)); } catch (Throwable e) { t.setTypeface(weight >= 600 ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT); } return t; }
    private void stopLook(boolean on) { stop.setBackground(round(on ? RED : TILE)); stop.setTextColor(on ? 0xFFFFFFFF : 0xFF6E7B8C); }
    private void log(String s) { try { android.util.Log.i("BODY_VIEW", s); } catch (Throwable ignored) { } }
    private byte[] asset(String n) throws java.io.IOException { InputStream in = getAssets().open(n); try { ByteArrayOutputStream o = new ByteArrayOutputStream(); byte[] b = new byte[16384]; int k; while ((k = in.read(b)) > 0) o.write(b, 0, k); return o.toByteArray(); } finally { in.close(); } }

    @Override protected void onResume() { super.onResume(); resumed = true; resumedAt = android.os.SystemClock.uptimeMillis(); try { if (web != null) web.onResume(); } catch (Throwable ignored) { } if (!pageReady && stick == null) late(); }
    @Override protected void onPause() { resumed = false; try { if (web != null) web.onPause(); } catch (Throwable ignored) { } super.onPause(); }
    /** Left, or the screen went off: the straps go back to normal. */
    // was: @Override protected void onStop() { super.onStop(); if (work != null) work.post(new Runnable() { @Override public void run() { try { if (flow != null && flow.on()) flow.stop(System.currentTimeMillis(), "Stopped, because you left this page."); } catch (Throwable t) { log("BODY_VIEW stop " + t); } } }); try { if (tts != null) tts.stop(); } catch (Throwable ignored) { } }      // 0.155.0 AWAYSLOW (was)
    // 0.155.0 AWAYSLOW begin
    private volatile boolean away155;
    @Override protected void onStart() { super.onStart(); away155 = false; }
    // 0.155.0 AWAYSLOW end
    @Override protected void onStop() { super.onStop(); away155 = true; if (work != null) work.post(new Runnable() { @Override public void run() { try { if (flow != null && flow.on()) flow.stop(System.currentTimeMillis(), "Stopped, because you left this page."); } catch (Throwable t) { log("BODY_VIEW stop " + t); } } }); try { if (tts != null) tts.stop(); } catch (Throwable ignored) { } }      // 0.155.0 AWAYSLOW
    @Override protected void onDestroy() {
        gone = true; final Handler w = work; if (w != null) w.post(new Runnable() { @Override public void run() { try { if (flow != null && flow.on()) flow.stop(System.currentTimeMillis(), ""); } catch (Throwable ignored) { } try { unregisterReceiver(ear); } catch (Throwable ignored) { } thread.quit(); } });
        ui.removeCallbacksAndMessages(null); try { if (box2 != null) box2.dismiss(); } catch (Throwable ignored) { } drop(); try { if (tts != null) tts.shutdown(); } catch (Throwable ignored) { } super.onDestroy();
    }
    @Override public void onBackPressed() { finish(); }

    /** The rows under You > Settings > Research and tests, copy A only. */
    static void addRow(final Context c, ViewGroup to) {
        if (!home()) return; float d = c.getResources().getDisplayMetrics().density;
        TextView h = label(c, "MY BODY, LIVE 3D", 11, HealthViews.MUT, 700), t = label(c, "Your straps and the H10 draw your movement in 3D; one strap is enough. Teach it your own actions (door, cupboard, kettle) and it names them. Movement tests check and fine-tune it.", 12.5f, HealthViews.MUT, 400); t.setLineSpacing(0, 1.2f);
        TextView b = label(c, "Open my body, live", 14, HealthViews.BLUE, 600); b.setGravity(Gravity.CENTER); b.setMinHeight(Math.round(48 * d)); GradientDrawable g = new GradientDrawable(); g.setColor(0x1A2FA8F0); g.setCornerRadius(24 * d); b.setBackground(g); HealthActivity.asButton(b);
        b.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { open(c); } });
        TextView[] all = { h, t, b }; float[] top = { 16, 6, 8 }; for (int i = 0; i < 3; i++) { LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(-1, -2); l.topMargin = Math.round(top[i] * d); to.addView(all[i], l); }
    }
    private static TextView label(Context c, String s, float sp, int col, int w) { TextView t = new TextView(c); t.setText(s); t.setTextSize(sp); t.setTextColor(UxKit.muted(c, col)); try { t.setTypeface(HealthViews.font(c, w)); } catch (Throwable ignored) { } return t; }
}
