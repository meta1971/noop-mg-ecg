package com.noop.mgecg;

// FILE VERSION 0.149.0 (21 Dec 2026): (W) NEW. The opening screen (HealthActivity.Opening, spec SPEC149W): the greeting by the hour; the pulse period from the heart rate with its clamps;
//   the cold-start rule (launcher intent, the note's age, taken once, no saved state, a plain hand-off; every launcher cold start, coordinator 22 Dec); off when the switch is off; the fallbacks when data are
//   missing or late (no line, no trace, 60 bpm gently); the reduced-motion plan; the report's average beat round the ring (synthetic tag) and the newest-reading scan (synthetic files in a
//   temporary folder); source guards (the hooks, reads only, no manifest change); strip-back (each file W touches without its 0.149.0 lines = git 5916910). Synthetic data only.

import java.io.File;
import java.nio.charset.StandardCharsets;

public final class OpeningTest {
    private OpeningTest() {}

    static final String SRC = "app/src/main/java/com/noop/mgecg/", TSRC = "app/src/test/java/com/noop/mgecg/";
    /** {file, SHA-256 at git 5916910 (0.148.0 final)}: with UpdateCheckTest.un149 applied the file must equal it. */
    static final String[][] BASE_148 = {
        { SRC + "HealthActivity.java", "d340eb8b71a8bf9370e383c6f2c1fc811cdbe504cf06525e733a512f2ab043e0" },
        { SRC + "MainActivity.java", "6c7e5e27639a1ea3699cb01a31af0d6ef117c3128d6dc730ef470bd2cae58822" },
        { TSRC + "UpdateCheckTest.java", "5b5d288ef69c89fe0b2780fd877a9f52bea30368fc9ab9ea736abadc2ee91f5b" },
    };
    static final java.util.TimeZone L = java.util.TimeZone.getTimeZone("Europe/London");

    static long at(int y, int mo, int d, int h, int mi) { java.util.Calendar c = java.util.Calendar.getInstance(L); c.clear(); c.set(y, mo - 1, d, h, mi, 0); return c.getTimeInMillis(); }
    static void mark(long v) throws Exception { java.lang.reflect.Field f = HealthActivity.Opening.class.getDeclaredField("markedAt"); f.setAccessible(true); f.setLong(null, v); }
    /** The 0.149.0 W code of a file: its W tagged lines and W blocks (not the was-lines), comment lines out. */
    static String wCode(String t) {
        StringBuilder b = new StringBuilder(); boolean in = false;
        for (String l : t.split("\n", -1)) {
            if (l.matches("\\s*// 0\\.149\\.0 W begin\\s*")) { in = true; continue; }
            if (l.matches("\\s*// 0\\.149\\.0 W end\\s*")) { in = false; continue; }
            if (l.endsWith("// 0.149.0 W (was)")) continue;
            String s = l.trim(); if (s.startsWith("//") || s.startsWith("*") || s.startsWith("/*")) continue;
            if (in || l.contains("// 0.149.0 W")) { int k = l.indexOf("      // 0.149.0 W"); b.append(k >= 0 ? l.substring(0, k) : l).append('\n'); }
        }
        return b.toString();
    }
    /** A synthetic averaged beat at 2 ms, R at index rIdx: small P, a sharp R with an S dip, a T wave (microvolts). */
    static double[] synthBeat(int n, int rIdx) {
        double[] v = new double[n];
        for (int i = 0; i < n; i++) {
            double t = (i - rIdx) * 2.0;      // ms from R
            v[i] = 80 * Math.exp(-Math.pow((t + 160) / 25, 2)) + 1000 * Math.exp(-Math.pow(t / 9, 2)) - 220 * Math.exp(-Math.pow((t - 22) / 10, 2)) + 260 * Math.exp(-Math.pow((t - 280) / 55, 2));
        }
        return v;
    }
    static String head(long unix, String hr, String beat, String extra) {
        return "<html><head><meta name=\"ecg-hr\" content=\"" + hr + "\"><meta name=\"ecg-beat\" content=\"" + beat + "\">" + extra + "</head><body>reading " + unix + "</body></html>";
    }

    public static void main(String[] a) throws Exception {
        T.suite("OpeningTest");
        // ---- (1) greeting by the hour
        String[] want = new String[24];
        for (int h = 0; h < 24; h++) want[h] = h >= 4 && h <= 10 ? "Good morning" : h >= 11 && h <= 17 ? "Hello" : "Good evening";      // 0.149.0 W: Today's own bands (UxLogic.slot)
        boolean all = true; for (int h = 0; h < 24; h++) all &= want[h].equals(HealthActivity.Opening.greeting(h));
        T.ok("greeting: Today's bands, 04:00-10:59 morning, 11:00-17:59 hello, otherwise evening (every hour)", all);
        boolean agree = true; for (int h = 0; h < 24; h++) { int sl = UxLogic.slot(h); agree &= sl == 0 ? HealthActivity.Opening.greeting(h).equals("Good morning") : sl == 2 ? HealthActivity.Opening.greeting(h).equals("Good evening") : !HealthActivity.Opening.greeting(h).startsWith("Good"); }
        T.ok("greeting never disagrees with Today's heading (UxLogic.slot: Good morning / Today / Good evening), every hour", agree);
        T.eq("03:59 is evening", "Good evening", HealthActivity.Opening.greeting(3));
        T.eq("04:00 is morning", "Good morning", HealthActivity.Opening.greeting(4));
        T.eq("10:59 is morning", "Good morning", HealthActivity.Opening.greeting(10));
        T.eq("11:00 is hello", "Hello", HealthActivity.Opening.greeting(11));
        T.eq("17:59 is hello", "Hello", HealthActivity.Opening.greeting(17));
        T.eq("18:00 is evening", "Good evening", HealthActivity.Opening.greeting(18));
        T.eq("an hour outside 0-23 wraps (24 = 0, -1 = 23)", "Good evening|Good evening|Good morning", HealthActivity.Opening.greeting(24) + "|" + HealthActivity.Opening.greeting(-1) + "|" + HealthActivity.Opening.greeting(28));
        T.eq("with the name Today uses", "Good morning, Ame", HealthActivity.Opening.greetingLine(8, "Ame"));
        T.eq("no name stored: no comma", "Hello", HealthActivity.Opening.greetingLine(13, ""));
        T.eq("a blank or missing name: no comma", "Good evening|Good evening", HealthActivity.Opening.greetingLine(21, "   ") + "|" + HealthActivity.Opening.greetingLine(21, null));

        // ---- (2) the pulse period from the heart rate, with the clamps
        T.eq("60 bpm = 1,000 ms", 1000L, HealthActivity.Opening.periodMs(60));
        T.eq("50 bpm = 1,200 ms", 1200L, HealthActivity.Opening.periodMs(50));
        T.eq("55.4 bpm rounds to 55 = 1,091 ms", 1091L, HealthActivity.Opening.periodMs(55.4));
        T.eq("40 bpm (the floor) = 1,500 ms", 1500L, HealthActivity.Opening.periodMs(40));
        T.eq("30 bpm is clamped to 40 = 1,500 ms", 1500L, HealthActivity.Opening.periodMs(30));
        T.eq("120 bpm (the ceiling) = 500 ms", 500L, HealthActivity.Opening.periodMs(120));
        T.eq("180 bpm is clamped to 120 = 500 ms", 500L, HealthActivity.Opening.periodMs(180));
        T.eq("no heart rate (NaN, 0, negative, infinite) = 60 bpm = 1,000 ms", "1000 1000 1000 1000", HealthActivity.Opening.periodMs(Double.NaN) + " " + HealthActivity.Opening.periodMs(0) + " " + HealthActivity.Opening.periodMs(-5) + " " + HealthActivity.Opening.periodMs(Double.POSITIVE_INFINITY));
        T.ok("the clamps are 40-120, none = 60", HealthActivity.Opening.HR_MIN == 40 && HealthActivity.Opening.HR_MAX == 120 && HealthActivity.Opening.HR_NONE == 60 && HealthActivity.Opening.pulseHr(39.4) == 40 && HealthActivity.Opening.pulseHr(120.6) == 120);
        T.ok("a gentle pulse only without a heart rate", HealthActivity.Opening.amp(Double.NaN) == HealthActivity.Opening.AMP_GENTLE && HealthActivity.Opening.amp(0) == HealthActivity.Opening.AMP_GENTLE && HealthActivity.Opening.amp(58) == HealthActivity.Opening.AMP && HealthActivity.Opening.AMP_GENTLE < HealthActivity.Opening.AMP);
        float amp = HealthActivity.Opening.AMP;
        T.near("pulse: the beat starts at scale 1", 1.0, HealthActivity.Opening.pulseScale(0f, amp), 1e-6);
        T.near("pulse: the peak (1 + amp) a tenth of the way in", 1.0 + amp, HealthActivity.Opening.pulseScale(0.10f, amp), 1e-6);
        boolean up = true, down = true, never = true; float prev = 1f;
        for (int i = 1; i <= 10; i++) { float s = HealthActivity.Opening.pulseScale(i / 100f, amp); up &= s > prev; prev = s; }
        for (int i = 11; i < 100; i++) { float s = HealthActivity.Opening.pulseScale(i / 100f, amp); down &= s < prev; prev = s; never &= s >= 1f && s <= 1f + amp + 1e-6f; }
        T.ok("pulse: rises to the peak, then eases back for the rest of the beat, never under 1 or over 1 + amp", up && down && never);
        T.ok("pulse: back to within 1 % of the swing by the end of the beat (no jump at the next beat)", HealthActivity.Opening.pulseScale(0.999f, amp) - 1f < 0.01f * amp);
        T.near("pulse: the phase wraps (1.25 = 0.25)", HealthActivity.Opening.pulseScale(0.25f, amp), HealthActivity.Opening.pulseScale(1.25f, amp), 1e-6);

        // ---- (3) the cold-start rule (every launcher cold start; coordinator 22 Dec)
        String ha0 = T.text(SRC + "HealthActivity.java");
        String MAIN = "android.intent.action.MAIN"; int RECENTS = 0x00100000, LAUNCH_FLAGS = 0x10200000;      // ACTION_MAIN; FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY; NEW_TASK | RESET_TASK_IF_NEEDED (a launcher's flags)
        T.ok("launcher: ACTION_MAIN + CATEGORY_LAUNCHER, no saved state = a cold start", HealthActivity.Opening.launcher(MAIN, true, LAUNCH_FLAGS, true, false, false));
        T.ok("launcher: not with saved state (rotation, rebuild)", !HealthActivity.Opening.launcher(MAIN, true, LAUNCH_FLAGS, false, false, false));
        T.ok("launcher: not another action (a notification, widget or deep link) or none", !HealthActivity.Opening.launcher("android.intent.action.VIEW", true, 0, true, false, false) && !HealthActivity.Opening.launcher(null, true, 0, true, false, false));
        T.ok("launcher: not without the launcher category", !HealthActivity.Opening.launcher(MAIN, false, 0, true, false, false));
        T.ok("launcher: not reopened from Recents", !HealthActivity.Opening.launcher(MAIN, true, LAUNCH_FLAGS | RECENTS, true, false, false));
        T.ok("launcher: not the invisible link host, not a call for the old screens", !HealthActivity.Opening.launcher(MAIN, true, 0, true, true, false) && !HealthActivity.Opening.launcher(MAIN, true, 0, true, false, true));
        T.ok("the note: 0 to 15 s old belongs to this Today", HealthActivity.Opening.fresh(1000, 1000) && HealthActivity.Opening.fresh(1000, 16000) && !HealthActivity.Opening.fresh(1000, 16001));
        T.ok("the note: none (-1) or from the future is not this launch's", !HealthActivity.Opening.fresh(-1, 5000) && !HealthActivity.Opening.fresh(6000, 5000));
        mark(-1L);
        T.ok("takeLaunch: nothing noted = no", !HealthActivity.Opening.takeLaunch(5000));
        mark(1000L);
        T.ok("takeLaunch: a fresh note = yes, once", HealthActivity.Opening.takeLaunch(1800));
        T.ok("takeLaunch: the note is gone after it was taken (a second Today never inherits it)", !HealthActivity.Opening.takeLaunch(1900));
        mark(1000L);
        T.ok("takeLaunch: a stale note = no, and it is cleared too", !HealthActivity.Opening.takeLaunch(17001) && !HealthActivity.Opening.takeLaunch(1100));
        T.ok("shouldShow: no saved state, from the launcher, a plain hand-off, not yet shown, switch on = show", HealthActivity.Opening.shouldShow(true, true, true, true));
        T.ok("shouldShow: never with saved state (rotation, recreate, Recents restore)", !HealthActivity.Opening.shouldShow(false, true, true, true));
        T.ok("shouldShow: never without the launcher note (resume, notification tap, another screen)", !HealthActivity.Opening.shouldShow(true, false, true, true));
        T.ok("shouldShow: never with a tab or ring extra (a notification or another screen asked for a page)", !HealthActivity.Opening.shouldShow(true, true, false, true));
        T.ok("shouldShow: every launcher cold start, no once-a-process gate (the logger keeps the process alive)", HealthActivity.Opening.shouldShow(true, true, true, true) && !Build149Test.noComments(ha0).contains("Opening.ran") && ha0.contains("if (!Opening.shouldShow(fresh, marked, plain, Opening.on(this))) return;      // 0.149.0 W"));
        // ---- (4) the switch
        T.ok("switch off = no opening screen", !HealthActivity.Opening.shouldShow(true, true, true, false));
        T.ok("the switch: key 'opening' in prefs 'ux', default on; an error reading it = off (never shown by accident)", "opening".equals(HealthActivity.Opening.KEY) && !HealthActivity.Opening.on(null));
        String ha = T.text(SRC + "HealthActivity.java");
        T.ok("the switch row: You > Settings > Display, 'Opening screen', prefs ux, default true", ha.contains("        c.addView(toggleRow(\"Opening screen\", up, Opening.KEY, true), lp(-1, dpi(52), 0));      // 0.149.0 W")
                && ha.indexOf("toggleRow(\"Opening screen\"") > ha.indexOf("private View displayCard()") && ha.indexOf("toggleRow(\"Opening screen\"") < ha.indexOf("return dg.card;", ha.indexOf("private View displayCard()"))
                && ha.contains("    static boolean on(Context c) { try { return UxKit.sp(c).getBoolean(KEY, true); } catch (Throwable t) { return false; } }"));
        T.ok("the Display group names it and its note explains it", ha.contains("\"Text size, brighter text, bigger tap targets, opening screen\"") && ha.contains("keeps its own sizes. \" + Opening.NOTE")
                && HealthActivity.Opening.NOTE.equals("The opening screen shows for about two seconds when the app starts fresh from its icon; a tap skips it."));

        // ---- (5) fallbacks when data are missing or late
        long now = at(2026, 12, 21, 8, 40), nowS = now / 1000L, endS = at(2026, 12, 21, 6, 55) / 1000L;
        T.eq("no recovery, no reading: no line", null, HealthActivity.Opening.dataLine(Double.NaN, 0, nowS, 0, now, L));
        T.eq("recovery 72 (night ended 1 h 45 ago): the Today ring's words", "Last night: Recovered", HealthActivity.Opening.dataLine(72, endS, nowS, 0, now, L));
        T.eq("recovery 50: partly", "Last night: Partly recovered", HealthActivity.Opening.dataLine(50, endS, nowS, 0, now, L));
        T.eq("recovery 20: not recovered (the app's word, no colour)", "Last night: Not recovered", HealthActivity.Opening.dataLine(20, endS, nowS, 0, now, L));
        T.eq("recovery 66.5 prints 67: recovered (judged on the printed number, as the ring)", "Last night: Recovered", HealthActivity.Opening.dataLine(66.5, endS, nowS, 0, now, L));
        T.ok("the words are RecoveryV2's bands (the same as DailyViews.plan's)", RecoveryV2.bandName(3).equals("Recovered") && DailyViews.plan(72).startsWith("Recovered.") && DailyViews.plan(50).startsWith("Partly recovered.") && DailyViews.plan(20).startsWith("Not recovered."));
        long ecg = at(2026, 12, 21, 8, 28);
        T.eq("no recovery: the last ECG reading's day (today)", "Last ECG reading: today, 08:28", HealthActivity.Opening.dataLine(Double.NaN, endS, nowS, ecg, now, L));
        T.eq("a night that ended over 24 h ago is not 'last night': the ECG line", "Last ECG reading: today, 08:28", HealthActivity.Opening.dataLine(72, nowS - 86401L, nowS, ecg, now, L));
        T.eq("a night end in the future (clock) or none: the ECG line", "Last ECG reading: today, 08:28|Last ECG reading: today, 08:28", HealthActivity.Opening.dataLine(72, nowS + 60, nowS, ecg, now, L) + "|" + HealthActivity.Opening.dataLine(72, 0, nowS, ecg, now, L));
        T.eq("yesterday", "yesterday, 21:15", HealthActivity.Opening.ecgWhen(at(2026, 12, 20, 21, 15), now, L));
        T.eq("older: the day", "Sat 19 Dec", HealthActivity.Opening.ecgWhen(at(2026, 12, 19, 7, 0), now, L));
        T.eq("yesterday across the new year", "yesterday, 23:50", HealthActivity.Opening.ecgWhen(at(2026, 12, 31, 23, 50), at(2027, 1, 1, 7, 0), L));
        T.eq("Heart Watch's kept nights: the newest night's resting heart rate", 54.0, HealthActivity.Opening.nightsHr("1797300000,7.1,57.0,41.2,33.1,14.2,96\n1797390000,6.8,54.0,44.0,33.0,14.0,97\n1797200000,7.5,59.0,,,,0\n"));
        T.eq("a newest night without one: the one before", 57.0, HealthActivity.Opening.nightsHr("1797300000,7.1,57.0,41.2,33.1,14.2,96\n1797390000,6.8,,44.0,33.0,14.0,97\n"));
        T.ok("no kept nights, a broken or short line: NaN (60 bpm, gently)", Double.isNaN(HealthActivity.Opening.nightsHr("")) && Double.isNaN(HealthActivity.Opening.nightsHr(null)) && Double.isNaN(HealthActivity.Opening.nightsHr("x,y,z,1,2,3,4\n1797390000,6.8,54.0,44.0,33.0,14.0"))
                && HealthActivity.Opening.periodMs(HealthActivity.Opening.nightsHr("")) == 1000L && HealthActivity.Opening.amp(HealthActivity.Opening.nightsHr("")) == HealthActivity.Opening.AMP_GENTLE);
        T.ok("data within 300 ms are used, later or failed ones are not", HealthActivity.Opening.useData(0) && HealthActivity.Opening.useData(300) && !HealthActivity.Opening.useData(301) && !HealthActivity.Opening.useData(-1) && HealthActivity.Opening.DATA_MS == 300L);
        T.ok("no stored beat: no trace (no tag, a bad tag)", HealthActivity.Opening.beatFromTag(null) == null && HealthActivity.Opening.beatFromTag(OwnBeat.parse("-")) == null && EcgRing.shape(HealthActivity.Opening.beatFromTag(null), EcgBoard.AVG_PRE) == null);
        T.ok("the snapshot of an empty or missing load holds nothing", Double.isNaN(HealthActivity.Opening.snap(null).rec) && Double.isNaN(HealthActivity.Opening.snap(null).hr) && HealthActivity.Opening.snap(null).file == null);

        // ---- (6) the average beat round the ring (synthetic tag) and the newest whole reading (synthetic files)
        double[] avg = synthBeat(450, 200);      // 2 ms steps, R at 400 ms
        String tag = OwnBeat.tag(avg, 200, 2.0);
        OwnBeat.Beat bt = OwnBeat.parse(tag);
        T.ok("synthetic tag: 4 ms steps from 400 ms before R", bt != null && bt.step == 4.0 && bt.start == -400.0);
        float[] on500 = HealthActivity.Opening.beatFromTag(bt);
        T.ok("tag beat on EcgBoard's 500 Hz window (-250 .. +500 ms, R at sample 125)", on500 != null && on500.length == EcgBoard.AVG_PRE + EcgBoard.AVG_POST + 1 && EcgBoard.AVG_PRE == 125);
        T.near("R sits on sample 125 (the tag's own R value)", bt.v[100], on500[125], 1e-3);
        T.near("between stored points: linear (sample 126 = halfway from R to the next point)", 0.5 * (bt.v[100] + bt.v[101]), on500[126], 1e-3);
        T.near("after the tag's end: its PR level 0", 0.0, on500[on500.length - 1], 1e-9);
        File dir = java.nio.file.Files.createTempDirectory("opening_test").toFile();
        try {
            long u1 = 1797400000L, u2 = u1 + 3600, u3 = u2 + 600;
            java.nio.file.Files.write(new File(dir, "ecg_report_" + u1 + ".html").toPath(), head(u1, "64", tag, "").getBytes(StandardCharsets.UTF_8));
            java.nio.file.Files.write(new File(dir, "ecg_report_" + u2 + ".html").toPath(), head(u2, "75", tag, "<p>54 of 61 seconds</p>").getBytes(StandardCharsets.UTF_8));
            java.nio.file.Files.write(new File(dir, "ecg_report_" + u3 + ".html").toPath(), head(u3, "70", tag, "<p>0 of 3 seconds</p>").getBytes(StandardCharsets.UTF_8));      // the late tail of a reading
            java.nio.file.Files.write(new File(dir, "realtime_ecg_bin_" + u3 + ".bin").toPath(), new byte[] { 1, 2, 3 });
            Object[] nr = HealthActivity.Opening.newestReading(dir);
            T.ok("newest whole reading: the late tail skipped, other files ignored", nr != null && ((File) nr[0]).getName().equals("ecg_report_" + u2 + ".html") && (Long) nr[1] == u2 * 1000L && ((String) nr[2]).contains("ecg-beat"));
            HealthActivity.Opening.Data d = new HealthActivity.Opening.Data();
            HealthActivity.Opening.beatOf(d, (File) nr[0], (String) nr[2], 58);
            boolean grey = false; if (d.L != null) for (boolean g : d.L.grey) grey |= g;
            T.ok("the report's beat round the ring: 10 beats at equal gaps at its own 75 bpm (800 ms), none grey, R scaled to 1 on sample 125", d.L != null && d.L.n == EcgRing.MAX_PER_TURN && !grey && Math.abs(d.L.totalMs - 8000.0) < 1e-6 && d.pre == 125 && Math.abs(d.v[125] - 1f) < 1e-6);
            Object[] tr = EcgRing.traceXY(d.L, d.v, d.pre, 200f, 200f, 100f, EcgRing.AMP_OUT); float[] xy = (float[]) tr[0];
            boolean fin = xy.length > 100; double rmax = 0, rmin = 1e9; for (int i = 0; i + 1 < xy.length; i += 2) { fin &= !Float.isNaN(xy[i]) && !Float.isNaN(xy[i + 1]); double r = Math.hypot(xy[i] - 200, xy[i + 1] - 200); rmax = Math.max(rmax, r); rmin = Math.min(rmin, r); }
            T.ok("EcgRing.traceXY draws it: finite points between R (1 - amp) and R (1 + amp), the R spike out to R (1 + amp)", fin && rmax <= 100 * (1 + EcgRing.AMP_OUT) + 1e-3 && rmax > 100 * (1 + EcgRing.AMP_OUT) - 0.5 && rmin >= 100 * (1 - EcgRing.AMP_OUT) - 1e-3);
            HealthActivity.Opening.Data d2 = new HealthActivity.Opening.Data();
            HealthActivity.Opening.beatOf(d2, new File(dir, "ecg_report_" + u1 + ".html"), head(u1, "-", tag, ""), 58);
            T.ok("no heart rate in the report: the gaps at the pulse's rate (58 bpm)", d2.L != null && Math.abs(d2.L.totalMs - 10 * 60000.0 / 58) < 1e-6);
            HealthActivity.Opening.Data d3 = new HealthActivity.Opening.Data();
            HealthActivity.Opening.beatOf(d3, new File(dir, "ecg_report_" + u1 + ".html"), head(u1, "64", "-", ""), 58);
            T.ok("a report without its beat tag: no trace", d3.L == null && d3.v == null);
            File empty = new File(dir, "empty"); T.ok("a folder with no report, or none: no reading", empty.mkdir() && HealthActivity.Opening.newestReading(empty) == null && HealthActivity.Opening.newestReading(null) == null);
            for (File f : empty.listFiles()) f.delete();
            empty.delete();
        } finally { File[] fs = dir.listFiles(); if (fs != null) for (File f : fs) f.delete(); dir.delete(); }
        T.ok("equal gaps: 10 at the heart rate, 30-200 bpm, else 60", HealthActivity.Opening.regularGaps(75).length == 10 && HealthActivity.Opening.regularGaps(75)[9] == 800.0 && HealthActivity.Opening.regularGaps(250)[0] == 1000.0 && HealthActivity.Opening.regularGaps(Double.NaN)[0] == 1000.0);

        // ---- (7) the reduced-motion path and the timing
        long[] pn = HealthActivity.Opening.plan(false), pr = HealthActivity.Opening.plan(true);
        T.eq("normal timing: sphere and texts in 0.4 s, the line at 0.8 s over 0.3 s, the fade-out at 1.65 s over 0.35 s", "400 800 300 1650 350", pn[0] + " " + pn[1] + " " + pn[2] + " " + pn[3] + " " + pn[4]);
        T.eq("normal: about 2.0 s in all", 2000L, pn[3] + pn[4]);
        T.ok("normal: the line is in before the fade-out starts", pn[1] + pn[2] < pn[3]);
        T.eq("animations off: shown still for 0.8 s, no fades, gone at once", "0 0 0 800 0", pr[0] + " " + pr[1] + " " + pr[2] + " " + pr[3] + " " + pr[4]);
        T.ok("never longer than 4 s whatever happens (the cap)", HealthActivity.Opening.CAP_MS == 4000L && HealthActivity.Opening.CAP_MS > pn[3] + pn[4]);
        T.ok("reduced motion read from the system (animator scale 0) and honoured: no pulse, no fade-out", ha.contains("final boolean reduced = !android.animation.ValueAnimator.areAnimatorsEnabled();")
                && ha.contains("if (reduced) { sph.setAlpha(1f); return; }      // no pulse without animations") && ha.contains("ov.h.postDelayed(new Runnable() { @Override public void run() { ov.end(reduced); } }, plan[3]);"));
        T.ok("the sphere view's side: 62 % of the width, at most 36 % of the height, at least 120 px", HealthActivity.Opening.sphereSide(1080, 2400) == 670 && HealthActivity.Opening.sphereSide(720, 1000) == 360 && HealthActivity.Opening.sphereSide(100, 100) == 120);
        T.eq("the app label falls back to MG Heart on an error", "MG Heart", HealthActivity.Opening.appLabel(null));

        // ---- (8) source guards: the hooks, reads only, never blocks, no manifest change
        T.ok("Today's onCreate: the opening screen right after the first render, before the paint mark, with the cold-start facts", ha.contains("        render();\n        openingMaybe149(root, b == null, askRing < 0 && !getIntent().hasExtra(\"tab\"), hs);      // 0.149.0 W")
                && ha.indexOf("openingMaybe149(root, b == null") < ha.indexOf("StartupClock.healthPaint(); } });      // after the first layout pass"));
        T.ok("the note is always taken before the rule is asked", ha.contains("boolean marked = Opening.takeLaunch(android.os.SystemClock.uptimeMillis());") && ha.indexOf("Opening.takeLaunch(") < ha.indexOf("if (!Opening.shouldShow(fresh, marked, plain, Opening.ran, Opening.on(this))) return;"));
        String ma = T.text(SRC + "MainActivity.java");
        T.ok("MainActivity notes a launcher launch right after hostOnly, before any hand-off (one line)", ma.contains("final boolean hostOnly = getIntent() != null && getIntent().getBooleanExtra(\"host_only\", false);\n        HealthActivity.Opening.noteLaunch(getIntent(), b == null, hostOnly);      // 0.149.0 W")
                && ma.split("// 0\\.149\\.0 W", -1).length - 1 == 1);
        String w = wCode(ha) + wCode(ma);
        T.ok("W code found", w.contains("static final class Opening") && w.contains("noteLaunch("));
        for (String bad : new String[] { "rawQuery", "execSQL", "insert(", ".update(", "DayLog.db", ".edit()", "putString", "putBoolean", "Files.write", "FileOutputStream", ".delete(", "Thread.sleep", ".join(", "BluetoothGatt", "writeCharacteristic", "SendGate.", "Protocol.", "java.net", "HttpURLConnection", "android.permission", "startActivity(", "getWritableDatabase", "nightStats(", "DayLog.today(" })
            T.ok("W code holds no '" + bad + "' (reads only; no database, strap, network, wait or new screen)", !w.contains(bad));
        T.ok("the sphere is baked on the worker, never on the UI thread, and not kept in the shared cache", w.contains("try { l = SphereRing.layers(ri, GOLD, Opening.SEED, false); }") && !w.contains("new EcgRing.RingView(") && !w.contains("EcgRing.view("));
        T.ok("EcgRing's own sphere (gold, its seed), radius rule and trace", HealthActivity.Opening.SEED == 0x45C6L && w.contains("EcgRing.ringRadius(side / 2f * 0.82f)") && w.contains("EcgRing.traceXY(L, v, pre, cx, cy, ri, EcgRing.AMP_OUT)") && T.text(SRC + "EcgRing.java").contains("SphereRing.layers(Ri, color, 0x45C6L, true)"));
        T.ok("every step is guarded: attached = any error takes it off; a tap skips it at once; the cap removes it", w.contains("catch (Throwable t) { ov.end(true); }      // attached: any error takes it off") && w.contains("{ ov.end(true); } });      // a tap anywhere skips it at once") && w.contains("{ ov.end(true); } }, Opening.CAP_MS);"));
        T.ok("no alarm colour on the screen: the line in the muted grey, the greeting in ink", w.contains("final TextView line = tv(\"\", 14, MUT, 400);") && w.contains("final TextView gt = tv(greet, 28, INK, 400);") && !w.contains("RED") && !w.contains("AMBER") && !w.contains("ROSE"));
        String man = T.text("app/src/main/AndroidManifest.xml");
        T.ok("AndroidManifest unchanged: no 0.149.0 line, no new activity, no INTERNET, no splash library", !man.contains("0.149.0") && !man.contains("Opening") && !man.contains("android.permission.INTERNET") && !T.text("app/build.gradle").contains("core-splashscreen"));

        // ---- (9) strip-back: each file W touches without its 0.149.0 lines = git 5916910
        for (String[] f : BASE_148) T.eq(f[0].substring(f[0].lastIndexOf('/') + 1) + " without the 0.149.0 edits = git 5916910 (SHA-256)", f[1], UpdateCheckTest.sha(UpdateCheckTest.un149(T.text(f[0])).getBytes(StandardCharsets.UTF_8)));
        for (String[] f : BASE_148) T.ok(f[0].substring(f[0].lastIndexOf('/') + 1) + ": FILE VERSION 0.149.0 header", ("\n" + T.text(f[0])).contains("\n// FILE VERSION 0.149.0 (21 Dec 2026): ("));
        { java.util.regex.Matcher m = java.util.regex.Pattern.compile("// 0\\.149\\.0 ([A-Z0-9]+)").matcher(ma); StringBuilder bad = new StringBuilder(); while (m.find()) if (!m.group(1).equals("W") && !m.group(1).equals("X") && !m.group(1).equals("P")) bad.append(' ').append(m.group(1));      // merged into b149: X (BUILDER148) tags MainActivity too
          T.eq("MainActivity: every 0.149.0 tag is W, X or P (the sleep items leave it alone; HealthActivity's tags are Build149Test's to check)", "", bad.toString()); }
        T.ok("this file: new, FILE VERSION 0.149.0 header first", T.text(TSRC + "OpeningTest.java").startsWith("package com.noop.mgecg;\n\n// FILE VERSION 0.149.0 (21 Dec 2026): (W) NEW."));
        System.exit(T.done());
    }
}
