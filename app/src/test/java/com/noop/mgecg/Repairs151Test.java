package com.noop.mgecg;

// FILE VERSION 0.151.0 (23 Dec 2026): (RECVFIX, REBUILDFLAG, LOGTOKEN, HRVBAND, WALKHR) the small repairs of 0.151.0: pure rules and source guards.

import java.io.File;
import java.nio.file.Files;
import java.util.Arrays;

public final class Repairs151Test {
    private Repairs151Test() {}
    static final String SRC = "app/src/main/java/com/noop/mgecg/";

    public static void main(String[] a) throws Exception {
        T.suite("Repairs151Test");
        // B2
        String own = "0123456789abcdef0123456789abcdef";
        T.ok("token: only the app's own", AladinResultReceiver.tokenOk(own, own) && !AladinResultReceiver.tokenOk(null, own) && !AladinResultReceiver.tokenOk("", own) && !AladinResultReceiver.tokenOk(own + "0", own) && !AladinResultReceiver.tokenOk("", "") && !AladinResultReceiver.tokenOk(null, null));
        String r = T.text(SRC + "AladinResultReceiver.java"); int chk = r.indexOf("tokenOk(in.getStringExtra(\"token\")"), txt = r.indexOf("in.getStringExtra(\"text\")"), res = r.indexOf("in.getBundleExtra(\"result\")");
        T.ok("the token is checked before the text and the result are read", chk > 0 && chk < txt && chk < res);
        String b = T.text(SRC + "TermuxBridge.java"); int run = b.indexOf("Intent res = new Intent(c, AladinResultReceiver.class);"), tok = b.indexOf("res.putExtra(\"token\", token(c));"), pi = b.indexOf("PendingIntent.getBroadcast(c", run);
        T.ok("the Termux pending intent carries it", run > 0 && tok > run && pi > tok);
        String nl = T.text(SRC + "NewLookActivity.java"); int in = nl.indexOf("OwnFile.inside(new File(rp)"), op = nl.indexOf("openReport(new File(rp))");
        T.ok("a report path from outside is checked before it is opened", in > 0 && in < op);
        File d = Files.createTempDirectory("own151").toFile(), sub = new File(d, "files"); sub.mkdirs(); File in1 = new File(sub, "r.html"), out1 = new File(d, "r.html"); in1.createNewFile(); out1.createNewFile();
        T.ok("own folder: yes; beside it, .., another folder with the same start, null: no", OwnFile.inside(in1, null, sub) && !OwnFile.inside(out1, sub) && !OwnFile.inside(new File(sub, "../r.html"), sub) && !OwnFile.inside(new File(d, "files2/r.html"), sub) && !OwnFile.inside(null, sub) && !OwnFile.inside(in1, (File) null) && !OwnFile.inside(sub, sub));
        H10RecTest.wipe(d);
        // B3
        T.eq("cut rebuild: the rule it came from", 17, SelfTestLogic.cutRebuild("NIGHT_REBUILD start rule=17->18"));
        T.eq("cut rebuild: unreadable rule", 0, SelfTestLogic.cutRebuild("NIGHT_REBUILD start"));
        T.ok("not cut: done, error, none", SelfTestLogic.cutRebuild("NIGHT_REBUILD done rule=17->18 nights=3 ms=9") < 0 && SelfTestLogic.cutRebuild("NIGHT_REBUILD error X rule=17->18 nights=3 ms=9") < 0 && SelfTestLogic.cutRebuild("") < 0 && SelfTestLogic.cutRebuild(null) < 0);
        T.ok("after its done line nothing is busy and the rebuild's own test is due", !SelfTestLogic.rebuildBusy(18, 18, SelfTestLogic.nightRebuildLine("done", 17, 18, 12, 5L)) && SelfTestLogic.rebuildTestDue(SelfTestLogic.nightRebuildLine("done", 17, 18, 12, 5L), null));
        String dl = T.text(SRC + "DayLog.java"); int st = dl.indexOf("SelfTestLogic.nightRebuildLine(\"start\""), cu = dl.indexOf("SelfTestLogic.cutRebuild("), q = dl.indexOf("SELECT ts FROM r18 WHERE state = 2 ORDER BY ts", st), dn = dl.indexOf("SelfTestLogic.nightRebuildLine(\"done\"");
        T.ok("DayLog: looked at inside the night lock, before the nights are worked out, closed by the done line; the rule stays 18", st > 0 && cu > st && q > cu && dn > q && dl.contains("NIGHT_RULE = 18;"));
        String cut = dl.substring(dl.indexOf("// 0.151.0 REBUILDFLAG begin"), dl.indexOf("// 0.151.0 REBUILDFLAG end"));
        T.ok("DayLog: the repair writes and deletes no night", !cut.contains("execSQL") && !cut.contains("insert") && !cut.contains("putInt"));
        String se = T.text(SRC + "SelfTest.java"); T.ok("the self-test finishes it before it waits", se.indexOf("DayLog.nightStats(c);") > 0 && se.indexOf("DayLog.nightStats(c);") < se.indexOf("SelfTestLogic.waitRebuild("));
        // the exits of the two new processes
        T.ok("Android closing :light or :check is no end of the app; a crash there and any exit of the app itself count", SelfTestLogic.sideExit("com.noop.mgecg:light", SelfTestLogic.R_LOW_MEMORY) && SelfTestLogic.sideExit("com.noop.mgecg.b:check", SelfTestLogic.R_OTHER)
                && !SelfTestLogic.sideExit("com.noop.mgecg:light", SelfTestLogic.R_CRASH_NATIVE) && !SelfTestLogic.sideExit("com.noop.mgecg:light", SelfTestLogic.R_ANR) && !SelfTestLogic.sideExit("com.noop.mgecg", SelfTestLogic.R_LOW_MEMORY) && !SelfTestLogic.sideExit("com.noop.mgecg:report", SelfTestLogic.R_LOW_MEMORY) && !SelfTestLogic.sideExit(null, SelfTestLogic.R_OTHER));
        // B4
        T.ok("key-line tokens", Arrays.asList(SummaryExport.LOG_TOKENS).containsAll(Arrays.asList("STAGER2_FALLBACK", "LEAD_H10", "SELFTEST", "NIGHT_REBUILD", "TODAY_LOAD_STUCK"))
                && SummaryExport.isLinkLine("2026-12-23 08:00:00.000\t1798000000000\tSTAGER2_FALLBACK bed=1 reason=x") && SummaryExport.isLinkLine("2026-12-23 08:00:00.000\t1798000000000\tLEAD_H10 key=k none"));
        // B5: already so since 0.145.0; pinned here
        long t0 = 1797998400L; int n = 3600; long[] ts = new long[n]; int[] hr = new int[n], steps = new int[n], act = new int[n]; boolean[] lost = new boolean[n]; float[] dyn = new float[n];
        for (int i = 0; i < n; i++) { ts[i] = t0 + i; hr[i] = 160; steps[i] = 2 * i; act[i] = 1; lost[i] = true; dyn[i] = 0.2f; }
        TodayModel.MinuteLoad hi = TodayModel.minuteLoad2(ts, hr, steps, act, lost, dyn, n, t0, t0 + n - 1, 171); for (int i = 0; i < n; i++) hr[i] = 60; TodayModel.MinuteLoad lo = TodayModel.minuteLoad2(ts, hr, steps, act, lost, dyn, n, t0, t0 + n - 1, 171);
        T.ok("walking with the pulse lock lost: the heart rate does not enter the load (160 or 60: the same)", hi.trimp == lo.trimp && hi.hrMin == 0 && hi.motionMin > 50);
        // B7
        T.eq("men 45 to 59", "Men 45 to 59, healthy, lying down: half of them read 12 to 27 ms. It describes them, it is not a target.", HrvBand.text(53.4, true));
        T.eq("women 45 to 59", "Women 45 to 59, healthy, lying down: half of them read 12 to 34 ms. It describes them, it is not a target.", HrvBand.text(45, false));
        T.ok("the age edges; other ages and no age say nothing new", HrvBand.text(59.99, true) != null && HrvBand.text(60, true) == null && HrvBand.text(44.99, true) == null && HrvBand.text(Double.NaN, true) == null);
        T.ok("the source is named", HrvBand.source(true).contains("60 men") && HrvBand.source(false).contains("54 women") && HrvBand.source(true).contains("Autonomic Aging") && HrvBand.source(true).contains("ODbL") && (HrvBand.source(true) + HrvBand.text(50, true)).indexOf('\u2014') < 0);
        System.exit(T.done());
    }
}
