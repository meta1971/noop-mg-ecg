package com.noop.mgecg;

// FILE VERSION 0.151.0 (23 Dec 2026): (TAGAFTER) the tag chips After exercise / Sitting / Lying / Standing under Share PDF.
// FILE VERSION 0.128.0 (10 Dec 2026, STAGED, not delivered): report actions = one main button (Share PDF) + a full-width list (his pick B); helpers mainButton, listRow, Chevron; SendFlow keeps the label 'Send data (zip)'.
// FILE VERSION 0.117.0 (6 Dec 2026): report buttons in two rows (plan117 F5): Share PDF (ReadingPdf.make(a, report, true): the one-page PDF through Android's share sheet), Doctor page, Strip; Full PDF report (was Pro PDF), Print (was Save PDF), Send data (zip; Research mode only). 48 dp targets, role Button; plain print failure text in Simple mode.
// FILE VERSION 0.43.0 (6 Nov 2026): the "Full pull" pill is now ONE "Send" (SendFlow: Preparing... N s, then Send), Save PDF opens every fold first. 0.19.2 (27 Oct 2026): shows one saved ECG report in a WebView, in its OWN PROCESS (":report" in the manifest).
//
// Why: Android ends every app that has the WebView loaded when Google updates "Android System WebView" (exit history line "stop com.google.android.webview
// due to installPackageLI", reason USER_REQUESTED, no restart of the sticky service). The main screen used to build the report WebView at every start, so the
// logger process held WebView all the time and the Play Store's WebView update at 00:06:47 on 27 Oct ended it. Now only this activity touches WebView, and it
// lives in a separate process that the logger does not depend on.

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.print.PrintAttributes;
import android.print.PrintManager;
import android.view.Gravity;
import android.view.View;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileInputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class ReportActivity extends Activity {
    private static final int BG = 0xFF0D1015, TEXT = 0xFFE8EEF8, CARD = 0xFF1A2230;
    private static String fontCss;
    private WebView webView;

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density + 0.5f); }

    /** 0.128.0: the one main action: full width, blue, one line. */
    private TextView mainButton(String t) {
        TextView b = new TextView(this);
        b.setText(t); b.setTextColor(0xFF05131E); b.setTextSize(15); b.setGravity(Gravity.CENTER);
        b.setSingleLine(true); b.setMinHeight(dp(48)); b.setPadding(dp(16), dp(10), dp(16), dp(10));
        try { HealthActivity.asButton(b); } catch (Throwable ignored) { }
        GradientDrawable g = new GradientDrawable(); g.setColor(0xFF2FA8F0); g.setCornerRadius(dp(24)); b.setBackground(g);
        try { b.setTypeface(HealthViews.font(this, 600)); } catch (Throwable ignored) { b.setTypeface(Typeface.DEFAULT_BOLD); }
        return b;
    }

    /** 0.128.0: one list row: the whole label on the left, a chevron on the right, 48 dp at least; the text grows with the phone's font size. */
    private TextView listRow(String t) {
        TextView b = new TextView(this);
        b.setText(t); b.setTextColor(TEXT); b.setTextSize(14); b.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        b.setSingleLine(false); b.setMaxLines(3); b.setMinHeight(dp(48)); b.setPadding(dp(16), dp(10), dp(14), dp(10));
        try { HealthActivity.asButton(b); } catch (Throwable ignored) { }
        GradientDrawable g = new GradientDrawable(); g.setColor(CARD); g.setCornerRadius(dp(14)); b.setBackground(g);
        b.setCompoundDrawablesRelativeWithIntrinsicBounds(null, null, new Chevron(dp(8), dp(14), 0xFF8B95A5, dp(2)), null);
        b.setCompoundDrawablePadding(dp(12));
        try { b.setTypeface(HealthViews.font(this, 500)); } catch (Throwable ignored) { }
        return b;
    }

    private LinearLayout.LayoutParams listLp(boolean gapBefore) { LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2); if (gapBefore) p.topMargin = dp(6); return p; }

    /** 0.128.0: a small right-pointing chevron drawn in code (the app has no image resources for it). */
    static final class Chevron extends android.graphics.drawable.Drawable {
        private final int w, h; private final android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        Chevron(int w, int h, int color, int stroke) { this.w = w; this.h = h; p.setColor(color); p.setStyle(android.graphics.Paint.Style.STROKE); p.setStrokeWidth(stroke); p.setStrokeCap(android.graphics.Paint.Cap.ROUND); p.setStrokeJoin(android.graphics.Paint.Join.ROUND); }
        @Override public int getIntrinsicWidth() { return w; }
        @Override public int getIntrinsicHeight() { return h; }
        @Override public void draw(android.graphics.Canvas c) {
            android.graphics.Rect r = getBounds(); float s = p.getStrokeWidth() / 2f;
            android.graphics.Path path = new android.graphics.Path(); path.moveTo(r.left + s, r.top + s); path.lineTo(r.right - s, r.exactCenterY()); path.lineTo(r.left + s, r.bottom - s);
            c.drawPath(path, p);
        }
        @Override public void setAlpha(int a) { p.setAlpha(a); }
        @Override public void setColorFilter(android.graphics.ColorFilter cf) { p.setColorFilter(cf); }
        @Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
    }

    private String reportPath; private long loadedMtime;
    /** 0.42.3: the report file is rewritten when the strap's end events arrive; show the new copy when coming back to this screen. */
    @Override protected void onResume() {
        super.onResume();
        try { if (reportPath != null && loadedMtime > 0L && new File(reportPath).lastModified() > loadedMtime) recreate(); } catch (Throwable ignored) { }
    }

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        try { if (Build.VERSION.SDK_INT >= 28) WebView.setDataDirectorySuffix("report"); } catch (Throwable ignored) { }   // set once per process; later calls throw and are ignored
        final String path = getIntent() == null ? null : getIntent().getStringExtra("path");
        String html = path == null ? null : readAll(new File(path));
        reportPath = path; try { loadedMtime = path == null ? 0L : new File(path).lastModified(); } catch (Throwable ignored) { }
        ActivityBefore151.install(this);      // 0.151.0 ACTIVE: this process makes PDFs with its own analysis
        if (html == null) {
            Toast.makeText(this, "Could not read that report.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        try { getWindow().setStatusBarColor(BG); getWindow().setNavigationBarColor(BG); } catch (Throwable ignored) { }
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        root.setFitsSystemWindows(true);

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(12), dp(8), dp(12), dp(8));
        TextView arrow = new TextView(this);
        arrow.setText("\u2039");
        arrow.setTextColor(TEXT);
        arrow.setTextSize(30);
        arrow.setGravity(Gravity.CENTER);
        GradientDrawable ag = new GradientDrawable();
        ag.setColor(CARD);
        ag.setCornerRadius(dp(22));
        arrow.setBackground(ag);
        arrow.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { finish(); } });
        arrow.setContentDescription("Back");
        bar.addView(arrow, new LinearLayout.LayoutParams(dp(48), dp(48)));
        TextView title = new TextView(this);
        title.setText(titleFor(path));
        title.setTextColor(TEXT);
        title.setTextSize(18);
        title.setPadding(dp(14), 0, 0, 0);
        try { title.setTypeface(HealthViews.font(this, 600)); } catch (Throwable ignored) { }
        bar.addView(title, new LinearLayout.LayoutParams(0, -2, 1f));
        // 0.128.0 (his pick B, 10 Dec): one main button (Share PDF) and a full-width list with the whole words (Doctor page, Full PDF report, Strip,
        // Print, Send data (zip) in Research mode). The 0.117.0 pill rows (three equal cells, maxLines 2, baseline-aligned) cut the second line of a
        // label that wrapped ("Doctor page", "Full PDF report"); one label per full-width row never wraps at normal sizes and grows with large text.
        final File repFile = new File(path);
        final boolean res = UxKit.research(this);
        final LinearLayout acts = new LinearLayout(this); acts.setOrientation(LinearLayout.VERTICAL); acts.setPadding(dp(12), 0, dp(12), dp(8));
        TextView share = mainButton("Share PDF");                           // the one-page PDF (ReadingPdf) to any app: Android's share sheet
        share.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { ReadingPdf.make(ReportActivity.this, repFile, true); } });
        acts.addView(share, listLp(false));
        acts.addView(TagChips151.row(this, repFile.getParentFile(), ProReportMaker.unixOf(repFile), null), listLp(true));      // 0.151.0 TAGAFTER
        final TextView docBtn = listRow("Doctor page");                    // 0.91.0: the one-page printout (hidden section of the report); Print then prints it
        docBtn.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { toggleDoctor(docBtn); } });
        acts.addView(docBtn, listLp(true));
        TextView pro = listRow("Full PDF report");                         // 0.23.0: the professional report from the reading's own 500 Hz frames
        pro.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { ProReportMaker.make(ReportActivity.this, repFile); } });
        acts.addView(pro, listLp(true));
        TextView stripBtn = listRow("Strip");                              // 0.92.0: the interactive strip of this reading (StripActivity)
        stripBtn.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { startActivity(new android.content.Intent(ReportActivity.this, StripActivity.class).putExtra("path", path)); } });
        acts.addView(stripBtn, listLp(true));
        TextView save = listRow("Print");                                  // Android's print screen (Save as PDF there)
        save.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { printReport(); } });
        acts.addView(save, listLp(true));
        if (res) {                                                          // 0.43.0: the whole pull of this reading (SendFlow): for analysis, not for a doctor
            TextView pull = listRow("Send data (zip)");
            try { SendFlow.attach(this, pull, ProReportMaker.unixOf(repFile), repFile, "Send data (zip)", "Send data again"); } catch (Throwable ignored) { }
            acts.addView(pull, listLp(true));
        }
        root.addView(bar, new LinearLayout.LayoutParams(-1, -2));
        root.addView(acts, new LinearLayout.LayoutParams(-1, -2));

        webView = new WebView(this);
        webView.setBackgroundColor(BG);
        WebSettings ws = webView.getSettings();
        ws.setJavaScriptEnabled(false);
        ws.setAllowFileAccess(false);
        root.addView(webView, new LinearLayout.LayoutParams(-1, 0, 1f));
        setContentView(root);
        rawHtml = html;
        webView.loadDataWithBaseURL(null, withFont(html), "text/html", "UTF-8", null);
    }

    private String rawHtml;
    private boolean docMode;


    /** 0.91.0: shows the Doctor page alone (the report's hidden "dp" section) or goes back to the report. Reports written before 0.91.0 have no such section. */
    private void toggleDoctor(TextView btn) {
        if (rawHtml == null || webView == null) return;
        if (!rawHtml.contains("class=\"dp\"")) { Toast.makeText(this, "This report was made before the Doctor page existed.", Toast.LENGTH_LONG).show(); return; }
        docMode = !docMode;
        btn.setText(docMode ? "Back to report" : "Doctor page");
        webView.loadDataWithBaseURL(null, withFont(docMode ? rawHtml.replace("<body>", "<body class=\"doc\">") : rawHtml), "text/html", "UTF-8", null);
        webView.scrollTo(0, 0);
    }

    /** 0.43.0: the report has closed folds on screen; a PDF must hold everything, so the page is loaded again with every fold open before it is printed. */
    private void printReport() {
        try {
            final PrintManager pm = (PrintManager) getSystemService(Context.PRINT_SERVICE);
            if (pm == null || webView == null) return;
            if (docMode || rawHtml == null || !rawHtml.contains("<details class=\"fold\"")) { printNow(pm); return; }      // 0.91.0: the Doctor page is already on screen as it will print
            webView.setWebViewClient(new WebViewClient() { @Override public void onPageFinished(WebView v, String url) { v.setWebViewClient(new WebViewClient()); printNow(pm); } });
            webView.loadDataWithBaseURL(null, withFont(rawHtml.replace("<details class=\"fold\"", "<details class=\"fold\" open")), "text/html", "UTF-8", null);
        } catch (Throwable t) {
            Toast.makeText(this, UxKit.research(this) ? "Could not start printing: " + t.getMessage() : "Printing could not start; the report itself is safe.", Toast.LENGTH_LONG).show();
        }
    }

    private void printNow(PrintManager pm) {
        try {
            String name = docMode ? "ECG strips" : "ECG report";
            pm.print(name, webView.createPrintDocumentAdapter(name), new PrintAttributes.Builder().build());
        } catch (Throwable t) {
            Toast.makeText(this, UxKit.research(this) ? "Could not start printing: " + t.getMessage() : "Printing could not start; the report itself is safe.", Toast.LENGTH_LONG).show();
        }
    }

    /** "ecg_report_1793054905.html" becomes the date of the reading. */
    private static String titleFor(String path) {
        try {
            String n = new File(path).getName().replaceAll("[^0-9]", "");
            if (n.length() >= 9) return new SimpleDateFormat("EEE d MMM HH:mm", Locale.UK).format(new Date(Long.parseLong(n.substring(0, 10)) * 1000L));
        } catch (Throwable ignored) { }
        return "ECG report";
    }

    private static String readAll(File f) {
        try {
            byte[] b = new byte[(int) f.length()];
            FileInputStream in = new FileInputStream(f);
            try { int off = 0, k; while (off < b.length && (k = in.read(b, off, b.length - off)) > 0) off += k; } finally { in.close(); }
            return new String(b, "UTF-8");
        } catch (Throwable t) { return null; }
    }

    /** The report is plain HTML; give it the app's Outfit font (not stored in the saved file, which falls back to the system font). */
    private String withFont(String html) {
        try {
            if (fontCss == null) {
                File ff = OutfitData.file(this);
                byte[] b = new byte[(int) ff.length()];
                FileInputStream in = new FileInputStream(ff);
                try { int off = 0, k; while (off < b.length && (k = in.read(b, off, b.length - off)) > 0) off += k; } finally { in.close(); }
                fontCss = "<style>@font-face{font-family:'Outfit';font-weight:100 900;src:url(data:font/ttf;base64," + android.util.Base64.encodeToString(b, android.util.Base64.NO_WRAP) + ")}</style>";
            }
            int i = html.indexOf("</head>");
            return i < 0 ? html : html.substring(0, i) + fontCss + html.substring(i);
        } catch (Throwable t) { return html; }
    }

    @Override protected void onDestroy() {
        try { if (webView != null) webView.destroy(); } catch (Throwable ignored) { }
        super.onDestroy();
    }
}
