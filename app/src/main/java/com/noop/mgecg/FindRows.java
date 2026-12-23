package com.noop.mgecg;

// FILE VERSION 0.151.0 (23 Dec 2026): (FINDALL) the FIND box on You finds every settings row: the rows are read from the page itself (each group's body: switches, value rows, buttons, with the note under
//   them), so a new row is found without a list here. MORE names the rows that are only built when the RESEARCH card is opened, and the ones that live on the ECG page. The matching (hit) is pure and tested
//   off the phone (Runs151Test); the rest is Android glue without any setting of its own.

import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

final class FindRows {
    private FindRows() { }

    static final class Hit { String label = "", words = ""; View row; int group = -1; }

    /** Rows built only when You > Research and tests > RESEARCH is opened. */
    static final String[] MORE = { "Read strap settings (read-only)", "Read opcodes during the next reading (read-only)", "Scale lab (S) in the ECG Lab", "Strap high-pass corner (this copy)", "Guided tests", "SpO2 window catch", "Catch start", "Capture around each 2-hour report (event 120)", "Read battery pack (read-only)" };
    /** Rows of the reading itself: ECG page > READING SETUP > Posture, position, place. */
    static final String[] ON_ECG = { "Auto-stop", "Ends when (Auto-stop on)", "Live screen while reading", "Strap position", "Posture", "Where" };
    static final String ON_ECG_HOW = "This one is on the ECG page: ECG tab > Start ECG reading. Tap the countdown to cancel it. Then READING SETUP > Posture, position, place.";

    /** Other words he may type, by a word of the row's label. */
    private static final String[][] ALSO = { { "h10", "polar chest strap belt" }, { "countdown", "auto start automatic" }, { "auto-stop", "autostop stop end finish" }, { "ends when", "autostop auto-stop stop" }, { "cuff", "blood pressure bp" }, { "silence", "quiet do not disturb dnd mute" }, { "buzz", "vibration ring" }, { "strap battery", "charge low" }, { "morning", "notification summary" }, { "text", "font size letters" }, { "scale", "microvolt gain calibration" }, { "restart strap", "reboot reset" }, { "maximum heart", "max hr" }, { "smoothing", "clean filter" }, { "sleep goal", "hours target" }, { "research mode", "simple everyday" }, { "medicine", "beta blocker tablets" }, { "live raw", "500 hz 126" } };

    static String norm(String s) { return s == null ? "" : s.toLowerCase(Locale.UK).replace('-', ' ').replaceAll("\\s+", " ").trim(); }
    /** True when every word of the query is in the label, its note or its other words. An empty query finds nothing. Hyphens do not matter ("auto stop", "auto-stop", "autostop"). */
    static boolean hit(String query, String label, String words) {
        String q = norm(query); if (q.isEmpty()) return false;
        StringBuilder sb = new StringBuilder(norm(label)).append(' ').append(norm(words)); String l = label.toLowerCase(Locale.UK);
        for (String[] a : ALSO) if (l.contains(a[0])) sb.append(' ').append(norm(a[1]));
        String hay = sb.toString();
        for (String w : q.split(" ")) if (!hay.contains(w)) return false;
        return true;
    }
    /** 0 = in the label, 1 = only in the note or the other words: labels are listed first. */
    static int rank(String query, String label) { return hit(query, label, "") && norm(label).contains(norm(query).split(" ")[0]) ? 0 : 1; }

    // ------------------------------------------------------------------ the page
    static String firstText(View v) {
        if (v instanceof TextView) return ((TextView) v).getText().toString().trim();
        if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) { String s = firstText(((ViewGroup) v).getChildAt(i)); if (!s.isEmpty()) return s; }
        return "";
    }
    private static boolean hasSwitch(ViewGroup g) { for (int i = 0; i < g.getChildCount(); i++) if (g.getChildAt(i) instanceof HealthActivity.Toggle) return true; return false; }

    /** The rows under v in page order. */
    static void collect(View v, int group, List<Hit> out) {
        boolean row = v.hasOnClickListeners() || v instanceof ViewGroup && hasSwitch((ViewGroup) v);
        String s = row || v instanceof TextView ? firstText(v) : "";
        if (row) { if (!s.isEmpty() && s.charAt(0) != '\u25BE' && s.charAt(0) != '\u25B4') { Hit h = new Hit(); h.label = s; h.row = v; h.group = group; out.add(h); } return; }
        if (v instanceof TextView) { if (!out.isEmpty() && out.get(out.size() - 1).group == group) { Hit h = out.get(out.size() - 1); if (h.words.length() < 1500) h.words = h.words + " " + s; } return; }
        if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) collect(((ViewGroup) v).getChildAt(i), group, out);
    }

    /** The bar that opens the RESEARCH card inside a group's body, null when it is open already. */
    static View bar(View v, String heading) {
        if (!(v instanceof ViewGroup)) return null; ViewGroup g = (ViewGroup) v;
        if (heading.equals(firstText(g)) ) for (int i = 0; i < g.getChildCount(); i++) { View c = g.getChildAt(i); if (c instanceof TextView && ((TextView) c).getText().toString().startsWith("\u25BE")) return c; }
        for (int i = 0; i < g.getChildCount(); i++) { View b = bar(g.getChildAt(i), heading); if (b != null) return b; }
        return null;
    }

    static View byLabel(View body, String label) { List<Hit> l = new ArrayList<>(); collect(body, 0, l); for (Hit h : l) if (h.label.equals(label)) return h.row; return null; }

    /** Scrolls the page to the row and frames it for 2 s. */
    static void show(final ScrollView sv, final View row) {
        if (sv == null || row == null) return;
        sv.post(new Runnable() { @Override public void run() {
            try {
                if (!row.isAttachedToWindow()) return;
                android.graphics.Rect r = new android.graphics.Rect(0, 0, row.getWidth(), row.getHeight()); sv.offsetDescendantRectToMyCoords(row, r);
                sv.smoothScrollTo(0, Math.max(0, r.top - sv.getHeight() / 3));
                final android.graphics.drawable.Drawable was = row.getForeground(); GradientDrawable g = new GradientDrawable(); g.setColor(HealthViews.alpha(HealthViews.GOLD, 0.16f)); g.setCornerRadius(HealthViews.dp(row.getContext(), 12)); g.setStroke(Math.round(HealthViews.dp(row.getContext(), 2)), HealthViews.GOLD);
                row.setForeground(g); row.postDelayed(new Runnable() { @Override public void run() { row.setForeground(was); } }, 2000L);
            } catch (Throwable ignored) { }
        } });
    }
}
