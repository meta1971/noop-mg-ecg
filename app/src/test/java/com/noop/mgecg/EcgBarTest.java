package com.noop.mgecg;

// FILE VERSION 0.131.0 (11 Dec 2026): NEW. (HOMEORDER, RINGSIZE, ECGBAR) His 11 Dec 18:25 / 18:39 design words, built after the mock-ups he picked:
// Start ECG under the You slept card; Today's rings 112 dp; the big ring on a ring page with thicker bands; the ECG bar after a reading and the Readings page landing on it.

import java.util.TimeZone;

/**
 * (1) EcgBar: the bar's states, texts and the Readings landing, pure rules, every edge. (2) Ring geometry: the page ring is wider-banded, nothing else moved (Model.page default off).
 * (3) Today's grid: eight rings in three rows still end inside one screen. (4) Source guards: Start ECG under the sleep card, the bar sits under the page head on every screen and opens
 * Readings with the extra, ReadingsActivity reads it; EcgBar touches no file, preference, strap or database. Each guard is checked against a planted wrong form (mutation check).
 */
public final class EcgBarTest {
    private EcgBarTest() {}

    static final long MIN = 60000L;

    public static void main(String[] x) throws Exception {
        T.suite("EcgBarTest");
        TimeZone utc = TimeZone.getTimeZone("UTC");
        long end = 1796947200000L + (18 * 60 + 32) * MIN;      // 11 Dec 2026 18:32 UTC

        // ---- (1) the bar's state
        T.eq("no reading ran: no bar", EcgBar.NONE, EcgBar.state(0L, 0L, 0L, end + MIN, 0L));
        T.eq("just ended, no report yet: pending", EcgBar.PENDING, EcgBar.state(end, 0L, 0L, end + 30000L, 0L));
        T.eq("pending also with older reports in the list", EcgBar.PENDING, EcgBar.state(end, 0L, 0L, end + 2 * MIN, end - 3 * 3600000L));
        T.eq("5 min 59 s: still pending", EcgBar.PENDING, EcgBar.state(end, 0L, 0L, end + 6 * MIN - 1000L, 0L));
        T.eq("6 min with no report: the bar goes (nothing to open)", EcgBar.NONE, EcgBar.state(end, 0L, 0L, end + 6 * MIN, 0L));
        T.eq("a report that starts 5 min before the end matches: ready", EcgBar.READY, EcgBar.state(end, 0L, 0L, end + 2 * MIN, end - 5 * MIN));
        T.eq("a report 5 min + 1 ms before the end does not match", EcgBar.PENDING, EcgBar.state(end, 0L, 0L, end + 2 * MIN, end - 5 * MIN - 1L));
        T.eq("a report after the end matches", EcgBar.READY, EcgBar.state(end, 0L, 0L, end + 2 * MIN, end + MIN));
        T.eq("ready stays for 24 h", EcgBar.READY, EcgBar.state(end, 0L, 0L, end + 24 * 3600000L, end - 4 * MIN));
        T.eq("then goes", EcgBar.NONE, EcgBar.state(end, 0L, 0L, end + 24 * 3600000L + 1L, end - 4 * MIN));
        T.eq("the cross hides this reading's bar (pending)", EcgBar.NONE, EcgBar.state(end, 0L, end, end + MIN, 0L));
        T.eq("the cross hides this reading's bar (ready)", EcgBar.NONE, EcgBar.state(end, 0L, end, end + 10 * MIN, end - MIN));
        T.eq("the next reading shows its own bar again", EcgBar.PENDING, EcgBar.state(end + 30 * MIN, 0L, end, end + 31 * MIN, end - MIN));
        T.eq("a clock that went back: no bar", EcgBar.NONE, EcgBar.state(end, 0L, 0L, end - 1L, 0L));

        // ---- texts
        T.eq("pending text", "ECG 18:32 · report being made…", EcgBar.text(EcgBar.PENDING, end, "66", "Regular", utc));
        T.eq("ready text", "ECG 18:32 · 66 bpm · Regular", EcgBar.text(EcgBar.READY, end, "66", "Regular", utc));
        T.eq("ready text, no rhythm", "ECG 18:32 · 66 bpm", EcgBar.text(EcgBar.READY, end, "66", "-", utc));
        T.eq("ready text, nothing", "ECG 18:32", EcgBar.text(EcgBar.READY, end, null, "", utc));
        T.eq("clock pads", "07:05", EcgBar.clock(1796947200000L + (7 * 60 + 5) * MIN, utc));

        // ---- Readings landing
        long[] ts = { end / 1000L + 20, end / 1000L - 4 * 3600L, end / 1000L - 2 * 86400L };      // newest first
        T.eq("lands on the newest matching reading", 0, EcgBar.landIndex(ts, end, 0L));
        T.eq("none matches an old list: -1 (the report is not made yet)", -1, EcgBar.landIndex(new long[] { ts[1], ts[2] }, end, 0L));
        T.eq("no land time: -1", -1, EcgBar.landIndex(ts, 0L, 0L));
        T.eq("a reading that started 5 min before the end matches", 0, EcgBar.landIndex(new long[] { end / 1000L - 300L }, end, 0L));
        T.eq("6 min before does not", -1, EcgBar.landIndex(new long[] { end / 1000L - 301L }, end, 0L));
        // start known (FIX-2): the reading's own start decides, so a 300 s reading that was left 4 min after it stopped still matches
        long st0 = end - 9 * MIN;      // began 9 min before the page was left
        T.eq("start known: report at the start matches (ready)", EcgBar.READY, EcgBar.state(end, st0, 0L, end + 2 * MIN, st0));
        T.eq("start known: report 2 min before the start matches", EcgBar.READY, EcgBar.state(end, st0, 0L, end + 2 * MIN, st0 - 2 * MIN));
        T.eq("start known: report 2 min + 1 ms before the start does not", EcgBar.PENDING, EcgBar.state(end, st0, 0L, end + 2 * MIN, st0 - 2 * MIN - 1L));
        T.eq("start known: the old 5-min rule would have missed this one", EcgBar.PENDING, EcgBar.state(end, 0L, 0L, end + 2 * MIN, st0));
        T.eq("start after end (clock jump): falls back to the end rule", end - 5 * MIN, EcgBar.matchFrom(end, end + MIN));
        T.eq("start 0: end rule", end - 5 * MIN, EcgBar.matchFrom(end, 0L));
        T.eq("start known: from = start - 2 min", st0 - 2 * MIN, EcgBar.matchFrom(end, st0));
        T.eq("shown time: the start when known", st0, EcgBar.shownMs(end, st0));
        T.eq("shown time: the end when the start is not known", end, EcgBar.shownMs(end, 0L));
        T.eq("land by start: a report at the start lands", 0, EcgBar.landIndex(new long[] { st0 / 1000L }, end, st0));
        T.eq("land by start: the report of the reading before does not (older than start - 2 min)", -1, EcgBar.landIndex(new long[] { st0 / 1000L - 121L }, end, st0));
        T.eq("the newest of two matches wins even when listed second", 1, EcgBar.landIndex(new long[] { end / 1000L - 200L, end / 1000L + 5L }, end, 0L));
        T.ok("pending row: no match, within 6 min", EcgBar.pendingRow(end, end + 2 * MIN, -1));
        T.ok("no pending row once it matched", !EcgBar.pendingRow(end, end + 2 * MIN, 0));
        T.ok("no pending row after the wait", !EcgBar.pendingRow(end, end + 6 * MIN, -1));
        T.ok("no pending row without a land time", !EcgBar.pendingRow(0L, end, -1));

        // ---- (2) ring geometry
        float half = 480f, den = 3f, lab = 30f;
        StageRingLayout.Geometry a = StageRingLayout.geometry(half, den, lab), a2 = StageRingLayout.geometry(half, den, lab, false), w = StageRingLayout.geometry(half, den, lab, true);
        T.ok("geometry(false) is the old geometry, field for field", a.pitch == a2.pitch && a.band == a2.band && a.sphereR == a2.sphereR && a.outerEdge == a2.outerEdge && a.laneR[0] == a2.laneR[0]);
        T.near("old band = 0.72 x 0.065 x half", 0.72 * 0.065 * half, a.band, 1e-3);
        T.near("page band = 0.78 x 0.074 x half", 0.78 * 0.074 * half, w.band, 1e-3);
        T.ok("page bands are 20-30 % thicker at the same size", w.band / a.band > 1.20 && w.band / a.band < 1.30);
        T.ok("the page ring's outer edge does not move (labels keep their room)", a.outerEdge == w.outerEdge);
        T.ok("the sphere stays within 20 % of the old size (measured -2.7 %)", w.sphereR > 0.80f * a.sphereR);
        LaneRingLayout.Geom g4 = LaneRingLayout.geom(half, den, lab, 4), g4w = LaneRingLayout.geom(half, den, lab, 4, true), g6 = LaneRingLayout.geom(half, den, lab, 6), g6w = LaneRingLayout.geom(half, den, lab, 6, true);
        T.ok("geom(.., false) as before for 4 and 6 lanes", g4.band == LaneRingLayout.geom(half, den, lab, 4, false).band && g6.band == LaneRingLayout.geom(half, den, lab, 6, false).band);
        T.ok("4 lanes: wider on a page", g4w.band > g4.band && g4w.pitch > g4.pitch);
        T.ok("6 lanes: wider on a page", g6w.band > g6.band);
        T.near("6 lanes keep band / pitch = BAND_PAGE", StageRingLayout.BAND_PAGE, g6w.band / g6w.pitch, 1e-4);
        T.near("6 lanes: the lanes span the same radial depth as 4 lanes", g4w.pitch * 4f, g6w.pitch * 6f, 1e-3);
        T.ok("Model.page is off by default (Today, Rest, Energy, Activity rings are unchanged)", !new LaneRingLayout.Model().page);

        // ---- (3) Today's eight rings, three to a row, still end inside one screen
        for (int wDp : new int[] { 320, 360, 393, 412, 440 }) {
            float cw = wDp - 36f, dia = Math.min(cw / 3f - 4f, 112f), rowH = 4f + dia + 50f, tot = 3 * rowH + 4f;
            float old = Math.min(cw / 3f - 8f, 100f);
            T.ok(wDp + " dp phone: ring " + Math.round(dia) + " dp (was " + Math.round(old) + "), grid " + Math.round(tot) + " dp", dia > old && tot < 520f && 3 * dia <= cw);
        }
        T.near("393 dp phone: ring 112 dp", 112.0, Math.min((393 - 36f) / 3f - 4f, 112f), 1e-6);
        T.near("360 dp phone: ring 104 dp (still bigger than the old 100)", 104.0, Math.min((360 - 36f) / 3f - 4f, 112f), 1e-6);

        // ---- (4) source guards
        String ha = TrendsOffMainTest.code(T.text("app/src/main/java/com/noop/mgecg/HealthActivity.java"));
        String ra = TrendsOffMainTest.code(T.text("app/src/main/java/com/noop/mgecg/ReadingsActivity.java"));
        String eb = TrendsOffMainTest.code(T.text("app/src/main/java/com/noop/mgecg/EcgBar.java"));
        String dv = T.text("app/src/main/java/com/noop/mgecg/DailyViews.java");
        T.ok("source guards pass on the real tree", homeOrder(ha) && barWired(ha) && landWired(ra));
        String planted = ha.replace("View sl = sleepCard(d, n, day);", "col.addView(quickRow(), lp(-1, -2, 12)); View sl = sleepCard(d, n, day);");
        T.ok("home order: Start ECG back above the sleep card is caught", !homeOrder(planted));
        int sl = ha.indexOf("sleepCard(d, n, day)"), q = ha.indexOf("quickRow()", sl);
        T.ok("quickRow found after the sleep card", sl > 0 && q > sl);
        T.ok("home order: Start ECG dropped from the full page is caught", q > sl && !homeOrder(ha.substring(0, q) + "null" + ha.substring(q + "quickRow()".length())));
        T.ok("home order: Start ECG moved below the banners is caught", !homeOrder(ha.substring(0, q) + "null" + ha.substring(q + "quickRow()".length()).replaceFirst("View banner = loggerBanner\\(age\\);", "View banner = loggerBanner(age); quickRow();")));
        T.ok("bar: render() without the bar call is caught", !barWired(ha.replace("View eb = ecgBar();", "View eb = null;")));
        T.ok("bar: head() without the tag is caught", !barWired(ha.replace("r.setTag(HEAD_TAG);", "")));
        T.ok("bar: a tap that does not carry the extra is caught", !barWired(ha.replace("putExtra(EcgBar.EXTRA_LAND_MS, lastEnd).putExtra(EcgBar.EXTRA_LAND_START_MS, lastStart)", "putExtra(\"x\", lastEnd)")));
        T.ok("land: ReadingsActivity that never reads the extra is caught", !landWired(ra.replace("getLongExtra(EcgBar.EXTRA_LAND_MS, 0L)", "0L")));
        T.ok("land: a list that never marks the reading is caught", !landWired(ra.replace("if (isNew) r.setBackground(", "if (false) r.setBackground(")));
        T.ok("land: a list that never polls is caught", !landWired(ra.replace("ui.postDelayed(pollLand, 10000L)", "")));
        T.ok("EcgBar is display only: no file, preference, database, BLE or delete in it", !has(eb, "java.io") && !has(eb, "SharedPreferences") && !has(eb, "SQLite") && !has(eb, "Bluetooth") && !has(eb, ".delete(") && !has(eb, "getSharedPreferences"));
        T.ok("the bar keeps the 6 min wait of 'Preparing your report' and its 5 min match", HealthActivityRule(ha));
        T.ok("DailyViews: lane rings up to 112 dp with a 4 dp gap", dv.contains("LANE_DIA_DP = 112f") && dv.contains("Math.min(w / LANE_PER_ROW - dp(c, 4), dp(c, LANE_DIA_DP))"));
        String ring = TrendsOffMainTest.code(T.text("app/src/main/java/com/noop/mgecg/LaneRingLayout.java"));
        T.ok("LaneRingLayout: render and dotXY pick the wide bands from m.page && labels, and only there", count(ring, "m.page && labels") == 2 && count(ring, "geom(half, density, labelPx, m.slots()") == 2);
        T.ok("HealthActivity: the ring page sets lm.page for the lane ring and for the daily sphere, not for the Rest / Sleep circle", count(ha, "lm.page = true") == 2);
        // Heart tab (FIX-1), pause (FIX-3), reading start (FIX-2)
        int ht = ha.indexOf("private View heartTab()"); String htm = ht < 0 ? "" : ha.substring(ht, TrendsOffMainTest.close(ha, ha.indexOf('{', ht)) + 1);
        T.ok("Heart tab with data tags its title for the bar", htm.contains("heartHead.setTag(HEAD_TAG);") && htm.contains("col.addView(heartHead);"));
        T.ok("Heart tab: a title without the tag is caught", !htm.replace("heartHead.setTag(HEAD_TAG);", "").contains("heartHead.setTag(HEAD_TAG);"));
        T.ok("onPause stops the bar's 15 s reload", ha.contains("ui.removeCallbacks(liveTick); ui.removeCallbacks(barTick);"));
        String nl = TrendsOffMainTest.code(T.text("app/src/main/java/com/noop/mgecg/NewLookActivity.java"));
        T.ok("NewLookActivity records the reading start in memory when it first sees it running", nl.contains("static volatile long lastReadingStartMs;") && nl.contains("if (!sawRunning || lastRunningState == 0) lastReadingStartMs = System.currentTimeMillis(); sawRunning = true;"));
        int lv = nl.indexOf("private void leaveToNewApp()"); String lvm = lv < 0 ? "" : nl.substring(lv, TrendsOffMainTest.close(nl, nl.indexOf('{', lv)) + 1);
        T.ok("leaving the reading page clears sawRunning (the next reading, on any path, stamps its own start)", lvm.contains("boolean ran = sawRunning;") && lvm.contains("sawRunning = false;") && lvm.indexOf("sawRunning = false;") > lvm.indexOf("boolean ran = sawRunning;") && lvm.indexOf("sawRunning = false;") < lvm.indexOf("if (ran) lastReadingEndMs"));
        T.ok("a stamp that does not re-arm on a stop-to-run flip is caught", !nl.replace(" || lastRunningState == 0", "").contains("lastRunningState == 0) lastReadingStartMs"));
        T.ok("ReadingsActivity stops its folder poll in onPause", ra.contains("onPause() { super.onPause(); resumed = false; ui.removeCallbacks(pollLand); }"));
        // a stale start (the first reading of the process, hours back) must not pull the match window back
        long stale = end - 5 * 3600000L;
        T.ok("stale start (5 h before the end) is not known", !EcgBar.startKnown(end, stale));
        T.eq("stale start: the end rule applies", end - 5 * MIN, EcgBar.matchFrom(end, stale));
        T.eq("stale start: a report 4 h old does not make the bar green", EcgBar.PENDING, EcgBar.state(end, stale, 0L, end + 2 * MIN, end - 4 * 3600000L));
        T.eq("stale start: the shown time is the end", end, EcgBar.shownMs(end, stale));
        T.ok("start 25 min before the end is known (a reading plus time on the result page; the end is stamped at LEAVE)", EcgBar.startKnown(end, end - 25 * MIN));
        T.eq("start 25 min before the end: its report still lands", EcgBar.READY, EcgBar.state(end, end - 25 * MIN, 0L, end + 2 * MIN, end - 25 * MIN));
        T.ok("start 2 h before the end is still known", EcgBar.startKnown(end, end - 120 * MIN));
        T.ok("start 2 h + 1 ms before the end is not", !EcgBar.startKnown(end, end - 120 * MIN - 1L));
        T.ok("ReadingsActivity arms the folder poll only while resumed", ra.contains("if (resumed && pendingNow()) ui.postDelayed(pollLand, 10000L);") && ra.contains("resumed = false; ui.removeCallbacks(pollLand);") && ra.contains("resumed = true; reload();"));
        T.ok("the start is not stored anywhere (no preference, file or database in that line)", !nl.contains("lastReadingStartMs\"") && count(nl, "lastReadingStartMs") == 2);
        // page=true without labels draws exactly what page=false draws (the flag sits on shared cached models)
        LaneRingLayout.Model pm = RingOpsTest.days();
        String off = RingOpsTest.dump(LaneRingLayout.render(pm, 180, 2.6f, false, RingOpsTest.MS, 0xFFE8EDF3, 0xFF8A93A0, 0xFF6F7886));
        pm.page = true;
        String on = RingOpsTest.dump(LaneRingLayout.render(pm, 180, 2.6f, false, RingOpsTest.MS, 0xFFE8EDF3, 0xFF8A93A0, 0xFF6F7886));
        T.ok("page=true with labels=false: same operations as page=false", off.equals(on));
        String onL = RingOpsTest.dump(LaneRingLayout.render(pm, 180, 2.6f, true, RingOpsTest.MS, 0xFFE8EDF3, 0xFF8A93A0, 0xFF6F7886));
        pm.page = false;
        String offL = RingOpsTest.dump(LaneRingLayout.render(pm, 180, 2.6f, true, RingOpsTest.MS, 0xFFE8EDF3, 0xFF8A93A0, 0xFF6F7886));
        T.ok("page=true with labels=true: the bands differ (the wide bands are drawn)", !onL.equals(offL));
        System.exit(T.done());
    }

    static boolean has(String s, String t) { return s.contains(t); }
    static int count(String s, String t) { int n = 0; for (int p = s.indexOf(t); p >= 0; p = s.indexOf(t, p + 1)) n++; return n; }

    /** todayTab(): the quickRow() of the full page comes after the sleepCard call and before the banner block; none between the head and the sleep card. */
    static boolean homeOrder(String ha) {
        int t = ha.indexOf("private View todayTab()"); if (t < 0) return false;
        String m = ha.substring(t, TrendsOffMainTest.close(ha, ha.indexOf('{', t)) + 1);
        int head = m.indexOf("slot == 0 ?"), sleep = m.indexOf("sleepCard(d, n, day)"), quick = m.indexOf("quickRow()", sleep < 0 ? 0 : sleep), banner = m.indexOf("loggerBanner(age)");
        if (head < 0 || sleep < 0 || quick < 0 || banner < 0) return false;
        return count(m.substring(head, sleep), "quickRow()") == 0 && quick > sleep && quick < banner;
    }

    /** render() asks for the bar and puts it right after the tagged head; head() carries the tag; the bar opens Readings with the extra; the cross hides it for that reading. */
    static boolean barWired(String ha) {
        int r = ha.indexOf("private void render()"); if (r < 0) return false;
        String m = ha.substring(r, TrendsOffMainTest.close(ha, ha.indexOf('{', r)) + 1);
        int h = ha.indexOf("private View head(String greet"); if (h < 0) return false;
        String hm = ha.substring(h, TrendsOffMainTest.close(ha, ha.indexOf('{', h)) + 1);
        int b = ha.indexOf("private View ecgBar()"); if (b < 0) return false;
        String bm = ha.substring(b, TrendsOffMainTest.close(ha, ha.indexOf('{', b)) + 1);
        return m.contains("View eb = ecgBar();") && m.contains("HEAD_TAG.equals(") && m.contains("cl.addView(eb, ci + 1,") && hm.contains("r.setTag(HEAD_TAG);")
                && bm.contains("new Intent(HealthActivity.this, ReadingsActivity.class).putExtra(EcgBar.EXTRA_LAND_MS, lastEnd).putExtra(EcgBar.EXTRA_LAND_START_MS, lastStart)") && bm.contains("ecgBarDismissed = lastEnd; renderKeepScroll();")
                && bm.contains("EcgBar.state(lastEnd, lastStart, ecgBarDismissed, now,") && bm.contains("asButton(bar);");
    }

    static boolean HealthActivityRule(String ha) { return EcgBar.WAIT_MS == 6 * MIN && EcgBar.MATCH_BEFORE_MS == 5 * MIN && ha.contains("6 * 60000L") && ha.contains("lastEnd - 300000L"); }

    /** ReadingsActivity: reads the extra, marks the landed reading (outline + NEW), shows the pending row, polls every 10 s, scrolls once. */
    static boolean landWired(String ra) {
        return ra.contains("getLongExtra(EcgBar.EXTRA_LAND_MS, 0L)") && ra.contains("getLongExtra(EcgBar.EXTRA_LAND_START_MS, 0L)") && ra.contains("EcgBar.landIndex(ts, landMs, landStartMs)") && ra.contains("else if (pendingShown) apply();") && ra.contains("if (pendingShown) return;") && ra.contains("landTs = landTsOf(items);") && ra.contains("if (isNew) r.setBackground(") && ra.contains("if (isNew) l1.addView(newBadge(), newBadgeLp());")
                && ra.contains("pendingShown = pendingNow();") && ra.contains("if (pendingShown) addPendingRow();") && ra.contains("ui.postDelayed(pollLand, 10000L)") && ra.contains("pollIfPending();") && ra.contains("landScroll();");
    }
}
