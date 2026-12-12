package com.noop.mgecg;

import java.io.File;
import java.util.regex.Pattern;

/**
 * 0.134.0: the live heart-rate page (0.132.0 / 0.133.0) is GONE (his word 12 Dec 17:44). FrameMonitor, HealthActivity, LiveHr and MainActivity are the 0.131.1
 * text again: no Live chip, no Heart tab row, no live page, no near-live tail pull, no in-memory copies for the page, and the strap double-tap ends the ECG
 * alarm only when no pull runs. No app file refers to the seven emptied classes. LiveScreenLogic (ECG page, coach, ring view) is kept.
 */
public final class LiveCalcTest {
    private LiveCalcTest() {}

    static final String[] GONE = { "LiveCalc", "LiveCharts", "LiveHist", "LiveHrRing", "LiveScreen", "LiveSecs", "LiveUi" };

    public static void main(String[] a) throws Exception {
        T.suite("LiveCalcTest");
        String ha = T.text("app/src/main/java/com/noop/mgecg/HealthActivity.java");
        String ma = T.text("app/src/main/java/com/noop/mgecg/MainActivity.java");
        String fm = T.text("app/src/main/java/com/noop/mgecg/FrameMonitor.java");
        String lh = T.text("app/src/main/java/com/noop/mgecg/LiveHr.java");

        // 1. no way in
        for (String s : new String[] { "LIVE_PAGE", "showLive", "liveView", "liveAndLink", "Live HR", "Live heart rate ›", "LIVEPAGE" })
            T.ok("HealthActivity has no " + s, !ha.contains(s));
        T.ok("Today's head is head(..., null) again", ha.contains("\"Today\", null));"));
        T.ok("render's default case is the 0.131.1 one", ha.contains("default: v = ringPage >= 0 ? ringPageView(ringPage) : todayTab();"));
        T.ok("the 60 s refresh redraws every page again", ha.contains("data = dd; renderKeepScroll(); } } });"));

        // 2. no faster sync, no in-memory copies
        for (String s : new String[] { "liveTail", "LIVE_TAIL", "LIVETAIL", "endLiveTailPull" }) T.ok("MainActivity has no " + s, !ma.contains(s));
        T.ok("the strap double-tap ends the ECG alarm only when no pull runs (0.131.1)", ma.contains("if (id == 14 && !pullAckActive) mainH.post(() -> EcgReminder.onStrapTap(MainActivity.this));"));
        T.ok("FrameMonitor feeds nothing to the page", !fm.contains("LiveSecs"));
        T.ok("LiveHr keeps no recent list", !lh.contains("RECENT") && !lh.contains("since("));

        // 3. no app file refers to an emptied class (LiveScreenLogic is a different word)
        File dir = T.repo("app/src/main/java/com/noop/mgecg");
        File[] fs = dir.listFiles();
        T.ok("the app folder is listed", fs != null && fs.length > 300);
        int refs = 0;
        StringBuilder where = new StringBuilder();
        for (File f : fs == null ? new File[0] : fs) {
            if (!f.getName().endsWith(".java")) continue;
            String own = f.getName().substring(0, f.getName().length() - 5);
            String code = stripComments(T.text("app/src/main/java/com/noop/mgecg/" + f.getName()));
            for (String g : GONE) {
                if (g.equals(own)) continue;
                if (Pattern.compile("\\b" + g + "\\b").matcher(code).find()) { refs++; where.append(f.getName()).append("->").append(g).append(' '); }
            }
        }
        T.ok("no app file refers to an emptied class " + where, refs == 0);

        // 4. kept
        T.ok("LiveScreenLogic is kept", T.repo("app/src/main/java/com/noop/mgecg/LiveScreenLogic.java").isFile());
        for (String u : new String[] { "EcgPage", "CoachRules", "LiveRingView" })
            T.ok(u + " still uses LiveScreenLogic (in code)", Pattern.compile("\\bLiveScreenLogic\\b").matcher(stripComments(T.text("app/src/main/java/com/noop/mgecg/" + u + ".java"))).find());
        System.exit(T.done());
    }

    /** The code without // and block comments and without string texts (so a word in a comment or a label does not count). */
    static String stripComments(String s) {
        StringBuilder o = new StringBuilder(s.length());
        int i = 0, n = s.length();
        while (i < n) {
            char c = s.charAt(i);
            if (c == '/' && i + 1 < n && s.charAt(i + 1) == '/') { while (i < n && s.charAt(i) != '\n') i++; continue; }
            if (c == '/' && i + 1 < n && s.charAt(i + 1) == '*') { int e = s.indexOf("*/", i + 2); i = e < 0 ? n : e + 2; o.append(' '); continue; }
            if (c == '"') { i++; while (i < n && s.charAt(i) != '"') { if (s.charAt(i) == '\\') i++; i++; } i++; o.append("\"\""); continue; }
            if (c == '\'') { i++; while (i < n && s.charAt(i) != '\'') { if (s.charAt(i) == '\\') i++; i++; } i++; o.append("' '"); continue; }
            o.append(c); i++;
        }
        return o.toString();
    }
}
