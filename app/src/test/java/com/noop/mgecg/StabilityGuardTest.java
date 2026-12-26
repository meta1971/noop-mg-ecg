package com.noop.mgecg;

// FILE VERSION 0.135.0 (12 Dec 2026): (STABILITY) source guards for the stability build: WAL, the complete pre-3.27 database copy, the one-time sleep-seconds index on
//   the EXEC worker, the literal 'state = 2' queries that index serves, no database call on the main thread at the Activity banner and at an ECG reading start, the
//   async event inserts, one loader thread at a time at six sites, startForeground and the tab build inside try. Comments are left out of every code check.

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** 0.135.0 (STABILITY): each fix of 0.135.0 pinned by its code (comments and // tails left out, so a comment cannot pass a check). */
public final class StabilityGuardTest {
    private StabilityGuardTest() {}

    static final String SRC = "app/src/main/java/com/noop/mgecg/";

    public static void main(String[] a) throws Exception {
        T.suite("StabilityGuardTest");
        String dl = code(SRC + "DayLog.java"), bk = code(SRC + "Backup.java"), sk = code(SRC + "SafeKeep.java"), ha = code(SRC + "HealthActivity.java");

        // (1) WAL in the Helper constructor, before any open
        String helperCtor = member(dl, "Helper(Context c) {");
        T.ok("WAL: Helper's constructor calls setWriteAheadLoggingEnabled(true)", helperCtor.contains("setWriteAheadLoggingEnabled(true);"));
        T.ok("WAL: set after super(...) and before the constructor ends (no getWritableDatabase in it)", helperCtor.indexOf("super(") < helperCtor.indexOf("setWriteAheadLoggingEnabled(true);") && !helperCtor.contains("getWritableDatabase"));
        T.ok("WAL: never switched off anywhere", count(allCode(), "disableWriteAheadLogging(") == 0 && count(allCode(), "setWriteAheadLoggingEnabled(false)") == 0);

        // (1) the pre-3.27 copy carries daylog.db-wal; the VACUUM INTO paths are unchanged
        String cl = member(bk, "static void copyLiveDb(Context c, SQLiteDatabase d, File tmp) throws Exception {");
        T.ok("fallback: copyLiveDb exists", cl.length() > 100);
        T.ok("fallback: checkpoint first", cl.indexOf("PRAGMA wal_checkpoint(TRUNCATE)") >= 0 && cl.indexOf("PRAGMA wal_checkpoint(TRUNCATE)") < cl.indexOf("beginTransactionNonExclusive()"));
        T.ok("fallback: the live -wal and the copy's -wal named by the same rule", cl.contains("wal = new File(live.getPath() + \"-wal\")") && cl.contains("tmpWal = new File(tmp.getPath() + \"-wal\")"));
        T.ok("fallback: a stale copy -wal / -shm is removed before the copy", cl.indexOf("SafeKeep.dropTemp(tmpWal); SafeKeep.dropTemp(tmpShm);") >= 0 && cl.indexOf("SafeKeep.dropTemp(tmpWal); SafeKeep.dropTemp(tmpShm);") < cl.indexOf("copy(live, tmp);"));
        int bt = cl.indexOf("d.beginTransactionNonExclusive();"), cdb = cl.indexOf("copy(live, tmp);"), cw = cl.indexOf("if (wal.isFile() && wal.length() > 0) copy(wal, tmpWal);"), et = cl.indexOf("d.endTransaction();");
        T.ok("fallback: daylog.db and a non-empty daylog.db-wal are copied while the write connection is held", bt > 0 && cdb > bt && cw > cdb && et > cw);
        // was: int fold = cl.indexOf("SQLiteDatabase.openDatabase(tmp.getAbsolutePath(), null, SQLiteDatabase.OPEN_READWRITE)");      // 0.155.0 KEEPDB (was)
        int fold = cl.indexOf("SQLiteDatabase.openDatabase(tmp.getAbsolutePath(), null, SQLiteDatabase.OPEN_READWRITE, KeepDb.CHECK)");      // 0.155.0 KEEPDB: renewed on purpose: a damaged copy is not deleted by Android
        T.ok("fallback: the copy's journal is folded into the copy, and an unfolded one throws", fold > et && cl.indexOf("PRAGMA wal_checkpoint(TRUNCATE)", fold) > fold
                && cl.contains("if (tmpWal.isFile() && tmpWal.length() > 0) throw new Exception("));
        String snap = member(bk, "private static void snapshotDb(Context c, String stamp, Result r, boolean check) throws Exception {");
        T.ok("Backup.snapshotDb: VACUUM INTO first (unchanged), the fallback through copyLiveDb", snap.contains("d.execSQL(\"VACUUM INTO '\" + tmp.getAbsolutePath().replace(\"'\", \"''\") + \"'\");")
                && snap.contains("copyLiveDb(c, d, tmp);") && snap.indexOf("VACUUM INTO") < snap.indexOf("copyLiveDb(c, d, tmp);") && !snap.contains("copy(c.getDatabasePath(\"daylog.db\"), tmp)"));
        String mz = member(sk, "static ZipResult makeFullZip(Context c, final Backup.Listener l, String prefix) {");
        T.ok("SafeKeep.makeFullZip: VACUUM INTO first (unchanged), the fallback through Backup.copyLiveDb", mz.contains("try { d.execSQL(\"VACUUM INTO '\" + tmp.getAbsolutePath().replace(\"'\", \"''\") + \"'\"); }")
                && mz.contains("catch (Throwable t) { Backup.copyLiveDb(c, d, tmp); }") && !mz.contains("copy(c.getDatabasePath(\"daylog.db\"), tmp)"));
        String rd = member(code(SRC + "StorageScreen.java"), "private static void replaceDb(Context a, File dbIn) throws Exception {");
        int dw = rd.indexOf("new File(db.getPath() + \"-wal\").delete(); new File(db.getPath() + \"-shm\").delete();"), rn = rd.indexOf("if (!tmp.renameTo(db))");
        T.ok("restore: -wal and -shm deleted before the copy is renamed in (unchanged)", dw > 0 && rn > dw && rd.indexOf("DayLog.closeDb();") < dw);

        // (3) the sleep-seconds index: once, on EXEC, IF NOT EXISTS, never in onCreate / onOpen / onUpgrade
        T.ok("index: the one statement, partial on the literal state = 2", dl.contains("static final String SQL_SLEEP_INDEX = \"CREATE INDEX IF NOT EXISTS r18_sleep ON r18(ts) WHERE state = 2\";"));
        T.eq("index: no other code creates it", 1, count(allCode(), "r18_sleep ON r18"));
        String helper = member(dl, "private static final class Helper extends SQLiteOpenHelper {");
        T.ok("index: not in the Helper (onCreate / onOpen / onUpgrade)", helper.length() > 200 && !helper.contains("r18_sleep") && !helper.contains("SQL_SLEEP_INDEX") && !helper.contains("ensureSleepIndex") && !helper.contains("CREATE INDEX IF NOT EXISTS"));
        String ens = member(dl, "static void ensureSleepIndex(Context c) {");
        T.ok("index: ensureSleepIndex only queues on EXEC, once per process", ens.contains("if (sleepIndexAsked) return;") && ens.indexOf("sleepIndexAsked = true;") < ens.indexOf("EXEC.execute(")
                && ens.contains("EXEC.execute(new Runnable() { @Override public void run() { buildSleepIndex(app); } });") && !ens.contains("execSQL"));
        T.eq("index: buildSleepIndex is called only from that EXEC job (defined once, called once)", 2, count(dl, "buildSleepIndex("));
        String bsi = member(dl, "private static void buildSleepIndex(Context app) {");
        T.ok("index: built with SQL_SLEEP_INDEX, the prefs flag set only after it worked, a failure leaves it unset", bsi.indexOf("d.execSQL(SQL_SLEEP_INDEX);") > 0
                && bsi.indexOf("putInt(SLEEP_INDEX_PREF, 1)") > bsi.indexOf("d.execSQL(SQL_SLEEP_INDEX);") && bsi.indexOf("catch (Throwable t)") > bsi.indexOf("putInt(SLEEP_INDEX_PREF, 1)"));
        T.ok("index: skipped only when the flag is set AND the index is there", bsi.contains("if (pr.getInt(SLEEP_INDEX_PREF, 0) >= 1 && hasIndex(d, \"r18_sleep\")) return;"));
        T.ok("index: the first DayLog.db() asks for it (after the open, not inside the Helper)", member(dl, "static synchronized SQLiteDatabase db(Context c) {").contains("if (!sleepIndexAsked) ensureSleepIndex(c);"));
        T.eq("index: the prefs key", "r18_sleep_idx", DayLog.SLEEP_INDEX_PREF);

        // (3) the queries the partial index serves use the literal, never a bound state
        String ns = member(dl, "private static List<TodayModel.NightStat> nightStatsLocked(Context c) {");
        T.ok("nightStats: SELECT ts FROM r18 WHERE state = 2 ORDER BY ts (literal)", ns.contains("d.rawQuery(\"SELECT ts FROM r18 WHERE state = 2 ORDER BY ts\", null)"));
        T.ok("sleepReport / sleepSeries: the same literal query (3 in DayLog with nightStats)", count(dl, "\"SELECT ts FROM r18 WHERE state = 2 ORDER BY ts\"") >= 3);
        T.ok("Daily: SELECT MAX(ts) FROM r18 WHERE state = 2 (literal)", code(SRC + "Daily.java").contains("rawQuery(\"SELECT MAX(ts) FROM r18 WHERE state = 2\", null)"));
        T.ok("AlertWatch: SELECT MAX(ts) FROM r18 WHERE state = 2 (literal)", code(SRC + "AlertWatch.java").contains("rawQuery(\"SELECT MAX(ts) FROM r18 WHERE state = 2\", null)"));
        Matcher bound = Pattern.compile("state\\s*=\\s*\\?").matcher(allCode());
        T.ok("no query binds the state (a bound parameter cannot use the partial index)", !bound.find());

        // (3) ingest yields every 2000 frames; the premises of a safe partial commit
        String ing = member(dl, "static int[] ingest(Context c, File f) throws Exception {");
        T.eq("ingest: yield every 2000 frames", 2000, DayLog.YIELD_FRAMES);
        T.ok("ingest: yieldIfContendedSafely every YIELD_FRAMES frames, the new-rows range noted after a partial commit",
                ing.contains("if (++seen[0] % YIELD_FRAMES == 0 && db.yieldIfContendedSafely()) { part[0] = true; if (cnt[0] > 0) addNewRange(c, rng[0], rng[1]); }"));
        T.ok("ingest: rows that are there are ignored (r18, other_rec, r26)", ing.contains("db.insertWithOnConflict(\"r18\", null, v, SQLiteDatabase.CONFLICT_IGNORE)") && ing.contains("db.insertWithOnConflict(\"other_rec\", null, v, SQLiteDatabase.CONFLICT_IGNORE)")
                && member(dl, "static boolean insertR26(SQLiteDatabase db, byte[] fr) {").contains("CONFLICT_IGNORE"));
        T.ok("ingest: a failure after a partial commit counts the rows again", ing.contains("catch (Throwable e) { if (part[0]) recountSoon(); throw e; }"));
        String scan = member(dl, "static void scanNewFiles(final Context c) {");
        int ia = scan.indexOf("int[] r = ingest(app, f);"), im = scan.indexOf("pr.edit().putLong(key, f.length()).apply();");
        T.ok("scanNewFiles: the file's ing_ mark is written only after ingest returned (an unfinished file is ingested again)", ia > 0 && im > ia);

        // (2) no database on the main thread
        String hc = member(code(SRC + "ActivityActivity.java"), "private void addHealthCard() {");
        T.ok("Activity banner: addHealthCard no longer calls ActivityStore.staleMinutes(", hc.length() > 100 && !hc.contains("ActivityStore.staleMinutes("));
        T.ok("Activity banner: uses the newest second the worker read", hc.contains("ActivityStore.staleMinutesOf(day.newest)") && !hc.contains("rawQuery") && !hc.contains("DayLog.db("));
        T.ok("ActivityStore.loadDay still reads it on the worker", member(code(SRC + "ActivityStore.java"), "static DayData loadDay(Context c, long dayStart, ActivityDetector.Params p) {").contains("out.newest = newestTs(c);"));
        T.eq("staleMinutesOf: nothing logged", -1L, ActivityStore.staleMinutesOf(0L));
        long now = System.currentTimeMillis() / 1000L;
        T.ok("staleMinutesOf: 10 min", Math.abs(ActivityStore.staleMinutesOf(now - 600L) - 10L) <= 1L);
        T.eq("staleMinutesOf: a future second is 0, never negative", 0L, ActivityStore.staleMinutesOf(now + 3600L));
        String ep = code(SRC + "EcgPage.java");
        T.eq("EcgPage: one PackWatch.lastRecord call", 1, count(ep, "PackWatch.lastRecord("));
        int bgAt = ep.indexOf("DayLog.bg(new Runnable() { @Override public void run() {"), lrAt = ep.indexOf("PackWatch.lastRecord(pkApp);"), postAt = ep.indexOf("h.post(new Runnable() { @Override public void run() {", bgAt);
        T.ok("EcgPage: lastRecord sits inside a DayLog.bg Runnable, the note and toast are posted back", bgAt > 0 && lrAt > bgAt && lrAt - bgAt < 200 && postAt > lrAt
                && ep.indexOf("ReadingNotes.put(pkDir, pkStart / 1000L, \"pack_last_record\"", postAt) > postAt && ep.indexOf("a.toast(pw);", postAt) > postAt);

        // (4) async event inserts
        String ab = member(dl, "static void addBattery(Context c, int pct) {");
        T.ok("addBattery: addEventAsync, de-dup kept", ab.contains("addEventAsync(c, \"battery\", String.valueOf(pct));") && !ab.contains("addEvent(c,") && ab.contains("if (pct == lastBatteryPct && now - lastBatteryMs < 600000L) return;"));
        T.ok("Backup: 'schedule failed' via addEventAsync", bk.contains("DayLog.addEventAsync(c, \"backup\", \"schedule failed: \" + t);") && !bk.contains("DayLog.addEvent(c, \"backup\", \"schedule failed"));
        T.ok("Backup: 'could not start' via addEventAsync", bk.contains("DayLog.addEventAsync(c, \"backup\", \"could not start: \" + t);") && !bk.contains("DayLog.addEvent(c, \"backup\", \"could not start"));
        String br = code(SRC + "BtRecovery.java");
        T.ok("BtRecovery: addEventAsync", br.contains("DayLog.addEventAsync(ctx, \"bluetooth\", msg);") && !br.contains("DayLog.addEvent("));
        T.ok("addEventAsync still queues on the one daylog-bg thread (the order promise)", member(dl, "static void addEventAsync(Context c, final String kind, final String text) {").contains("bg(new Runnable()")
                && dl.contains("private static final ExecutorService BG = Executors.newSingleThreadExecutor("));

        // (5) one loader thread at a time: busy set before the start, cleared in the thread's finally, a busy render leaves only its request
        site("wellbeing card", ha, "final Runnable wbLoad = new Runnable()", "if (wbBusy) wbNext = wbLoad; else wbLoad.run();", "wbBusy", null);
        site("ecg-hr24", ha, "final Runnable hr24Load = new Runnable()", "if (hr24Busy) hr24Next = hr24Load; else hr24Load.run();", "hr24Busy", "\"ecg-hr24\"");
        site("night-rr", ha, "final Runnable rrLoad = new Runnable()", "if (rrBusy) rrNext = rrLoad; else rrLoad.run();", "rrBusy", "\"night-rr\"");
        site("sleep-reg", ha, "final Runnable sriLoad = new Runnable()", "if (sriBusy) sriNext = sriLoad; else sriLoad.run();", "sriBusy", "\"sleep-reg\"");
        site("night-pulse", code(SRC + "NightPerfusion.java"), "final Runnable go = new Runnable()", "if (pulseBusy) pulseNext = go; else go.run();", "pulseBusy", "\"night-pulse\"");
        String nl = code(SRC + "NewLookActivity.java"), rl = member(nl, "private void refreshDayLogLine() {");
        int g0 = rl.indexOf("if (dayLogLineBusy) return;"), g1 = rl.indexOf("dayLogLineBusy = true;"), g2 = rl.indexOf("new Thread("), g3 = rl.indexOf("finally { dayLogLineBusy = false; }");
        T.ok("refreshDayLogLine: skips while busy, busy set before the thread, cleared in its finally", g0 > 0 && g1 > g0 && g2 > g1 && g3 > g2 && count(rl, "new Thread(") == 1);
        T.ok("busy flags are volatile", ha.contains("private volatile boolean wbBusy, hr24Busy, rrBusy, sriBusy;") && code(SRC + "NightPerfusion.java").contains("private static volatile boolean pulseBusy;")
                && nl.contains("private volatile boolean dayLogLineBusy;"));
        T.ok("the running load hands over to the newest request (main thread)", ha.contains("if (wbNext != null && !wbBusy) { Runnable nx = wbNext; wbNext = null; nx.run(); }") && ha.contains("if (hr24Next != null && !hr24Busy) { Runnable nx = hr24Next; hr24Next = null; nx.run(); }")
                && ha.contains("if (rrNext != null && !rrBusy) { Runnable nx = rrNext; rrNext = null; nx.run(); }") && ha.contains("if (sriNext != null && !sriBusy) { Runnable nx = sriNext; sriNext = null; nx.run(); }")
                && code(SRC + "NightPerfusion.java").contains("if (pulseNext != null && !pulseBusy) { Runnable nx = pulseNext; pulseNext = null; nx.run(); }"));

        // (5) startForeground inside try; the tab build inside try
        String sc = member(code(SRC + "DayLogService.java"), "@Override public int onStartCommand(Intent i, int flags, int startId) {");
        int tr = sc.indexOf("try {"), sf1 = sc.indexOf("startForeground(ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE);"), sf2 = sc.indexOf("else startForeground(ID, n);"), ca = sc.indexOf("} catch (Throwable t) {");
        T.ok("DayLogService: both startForeground calls inside try", tr > 0 && sf1 > tr && sf2 > sf1 && ca > sf2 && count(sc, "startForeground(") == 2);
        String cb = ca > 0 ? sc.substring(ca, Math.min(sc.length(), ca + 300)) : "";
        T.ok("DayLogService: a refused start is logged, the service stops, not sticky", cb.contains("DayLog.addEventAsync(this, \"logger\", \"startForeground failed: \" + t);") && cb.indexOf("stopSelf();") > 0 && cb.indexOf("return START_NOT_STICKY;") > cb.indexOf("stopSelf();"));
        String rnd = member(ha, "private void render() {");
        int rt = rnd.indexOf("try {"), sw = rnd.indexOf("switch (tab) {"), rc = rnd.indexOf("} catch (Throwable t) {");
        T.ok("render: the tab switch inside try", rt > 0 && sw > rt && rc > sw && rnd.substring(rt, sw).trim().equals("try {"));
        T.ok("render: the fallback card and its log line", rc > 0 && rnd.indexOf("\"This page could not be drawn (\" + t.getClass().getSimpleName() + \"). Switch tab to retry; it is tried again within a minute.\"", rc) > rc
                && rnd.indexOf("DayLog.addEventAsync(this, \"ui\",", rc) > rc && rnd.indexOf("v = wrap(col);", rc) > rc);

        // project rules this build must keep
        T.eq("no INTERNET permission", -1, T.text("app/src/main/AndroidManifest.xml").indexOf("android.permission.INTERNET"));
        System.exit(T.done());
    }

    /** One loader site: busy set before the one new Thread, cleared in that thread's finally, the busy render leaves only its request. */
    static void site(String name, String src, String from, String to, String flag, String threadName) {
        int a = src.indexOf(from), b = a < 0 ? -1 : src.indexOf(to, a);
        String r = a >= 0 && b > a ? src.substring(a, b + to.length()) : "";
        int set = r.indexOf(flag + " = true;"), th = r.indexOf("new Thread("), fin = r.indexOf("finally { " + flag + " = false; }");
        T.ok(name + ": found", r.length() > 100);
        T.ok(name + ": busy set before the thread starts", set > 0 && th > set);
        T.ok(name + ": busy cleared in the thread's finally", fin > th);
        T.eq(name + ": one thread per load", 1, count(r, "new Thread("));
        T.ok(name + ": a busy render starts nothing (leaves its request)", r.endsWith(to));
        if (threadName != null) T.ok(name + ": the thread keeps its name", r.contains(threadName));
    }

    // ------------------------------------------------------------------ helpers
    /** The code of a file: comment lines and // tails dropped (string literals kept, so quoted SQL and texts can be checked). */
    static String code(String rel) throws Exception {
        StringBuilder o = new StringBuilder(); boolean block = false;
        for (String ln : T.text(rel).replace("\r\n", "\n").split("\n", -1)) {
            String t = ln.trim();
            if (block) { if (t.contains("*/")) block = false; o.append('\n'); continue; }
            if (t.startsWith("/*")) { if (!t.contains("*/")) block = true; o.append('\n'); continue; }
            if (t.startsWith("//") || t.startsWith("*")) { o.append('\n'); continue; }
            o.append(dropTail(ln)).append('\n');
        }
        return o.toString();
    }

    /** The line without a // comment outside string and char literals. */
    static String dropTail(String ln) {
        boolean str = false, chr = false;
        for (int i = 0; i < ln.length(); i++) {
            char c = ln.charAt(i);
            if (str) { if (c == '\\') { i++; continue; } if (c == '"') str = false; continue; }
            if (chr) { if (c == '\\') { i++; continue; } if (c == '\'') chr = false; continue; }
            if (c == '"') { str = true; continue; }
            if (c == '\'') { chr = true; continue; }
            if (c == '/' && i + 1 < ln.length() && ln.charAt(i + 1) == '/') return ln.substring(0, i);
        }
        return ln;
    }

    private static String all;
    /** The code of every main source file. */
    static String allCode() throws Exception {
        if (all != null) return all;
        StringBuilder b = new StringBuilder();
        java.io.File[] fs = T.repo(SRC).listFiles();
        if (fs != null) for (java.io.File f : fs) if (f.getName().endsWith(".java")) b.append(code(SRC + f.getName())).append('\n');
        return all = b.toString();
    }

    /** The member that starts with sig, from its line to its closing brace (braces in strings and chars skipped). Empty when not found. */
    static String member(String src, String sig) {
        int at = src.indexOf(sig); if (at < 0) return "";
        int ls = src.lastIndexOf('\n', at) + 1, i = src.indexOf('{', at), depth = 0;
        if (i < 0) return "";
        for (int k = i; k < src.length(); k++) {
            char ch = src.charAt(k);
            if (ch == '"' || ch == '\'') { char q = ch; for (k++; k < src.length() && src.charAt(k) != q; k++) if (src.charAt(k) == '\\') k++; continue; }
            if (ch == '{') depth++;
            else if (ch == '}' && --depth == 0) return src.substring(ls, k + 1);
        }
        return "";
    }

    static int count(String s, String sub) { int n = 0, i = 0; while ((i = s.indexOf(sub, i)) >= 0) { n++; i += sub.length(); } return n; }
}
