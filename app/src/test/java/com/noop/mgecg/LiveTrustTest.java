package com.noop.mgecg;

// FILE VERSION 0.140.0 (15 Dec 2026): NEW. LIVE HR TRUST TAG. HealthModel.lockTag / b108Of: 'pulse locked' when the newest per-second record's byte 108 (int8, pulse SNR) is not -128,
// 'estimate (moving)' when it is -128 (lock lost), nothing when unknown; the newest record is read with its heart rate (one query) and carried into a night's copy of the data; shownLabel
// (Today 'HEART RATE NOW' card and the Heart tab, live and logged) appends it after the age, text only. Review 140 (M5): beside a live number only when the newest pulled record is
// within 60 s of the live sample (liveLockTag), else no tag; the logged number keeps its own record's tag.

public final class LiveTrustTest {
    private LiveTrustTest() {}

    static final String SRC = "app/src/main/java/com/noop/mgecg/";

    static byte[] r18(int b108) { byte[] f = new byte[124]; f[8] = 47; f[9] = 18; f[108] = (byte) b108; return f; }

    public static void main(String[] a) throws Exception {
        T.suite("LiveTrustTest");
        T.eq("byte 108 = -128: estimate (moving)", "  ·  estimate (moving)", HealthModel.lockTag(-128));
        for (int v : new int[] { -127, -60, -1, 0, 1, 37, 127 }) T.eq("byte 108 = " + v + ": pulse locked", "  ·  pulse locked", HealthModel.lockTag(v));
        T.eq("unknown: no words", "", HealthModel.lockTag(HealthModel.NO_B108));
        T.eq("b108Of: int8 -128 (0x80)", -128, HealthModel.b108Of(r18(0x80)));
        T.eq("b108Of: int8 -1 (0xFF)", -1, HealthModel.b108Of(r18(0xFF)));
        T.eq("b108Of: 25", 25, HealthModel.b108Of(r18(25)));
        T.eq("b108Of: null record", HealthModel.NO_B108, HealthModel.b108Of(null));
        byte[] notR18 = r18(5); notR18[9] = 16;
        T.eq("b108Of: not a per-second record", HealthModel.NO_B108, HealthModel.b108Of(notR18));
        T.eq("b108Of: short record", HealthModel.NO_B108, HealthModel.b108Of(new byte[100]));
        T.eq("a new Data knows nothing yet", HealthModel.NO_B108, new HealthModel.Data().nowB108);
        long rec = 1797266053L;
        T.eq("live sample 60 s after the record: tag", "  \u00b7  pulse locked", HealthModel.liveLockTag(12, (rec + 60L) * 1000L + 999L, rec));
        T.eq("live sample 60 s before the record: tag", "  \u00b7  estimate (moving)", HealthModel.liveLockTag(-128, (rec - 60L) * 1000L, rec));
        T.eq("live sample 61 s after: no tag (M5)", "", HealthModel.liveLockTag(12, (rec + 61L) * 1000L, rec));
        T.eq("B on 14 Dec: live at 20:49, newest record 16:34: no tag", "", HealthModel.liveLockTag(-128, 1797281365069L, rec));
        T.eq("no record time: no tag", "", HealthModel.liveLockTag(12, rec * 1000L, 0L));
        T.eq("record known, byte 108 unknown: no tag", "", HealthModel.liveLockTag(HealthModel.NO_B108, rec * 1000L, rec));
        String hm = T.text(SRC + "HealthModel.java");
        T.ok("load: the newest record's heart rate and byte 108 in one query", hm.contains("q = db.rawQuery(\"SELECT hr, rec FROM r18 WHERE ts = ?\", new String[] {String.valueOf(newest)});")
                && hm.contains("if (q.moveToFirst()) { d.nowHr = q.getInt(0); d.nowB108 = b108Of(q.getBlob(1)); }"));
        T.ok("a night's copy keeps it", hm.contains("d.nowHr = base.nowHr; d.nowTs = base.nowTs; d.nowB108 = base.nowB108;"));
        String ha = T.text(SRC + "HealthActivity.java");
        String sl = RingMeaningTest.method(ha, "private String shownLabel(HealthModel.Data d) {");
        T.ok("shownLabel: the tag after the live age (only within 60 s of its record) and after the logged age, nothing without a heart rate",
                sl.contains("String lock = d == null ? \"\" : HealthModel.lockTag(d.nowB108);") && sl.contains("return \"bpm, \" + LiveHr.ageText(s) + (d == null ? \"\" : HealthModel.liveLockTag(d.nowB108, s.ms, d.nowTs));") && sl.contains("return \"bpm, logged \" + ago(d.nowTs) + lock;") && sl.contains("        return \"bpm\";\n"));
        T.ok("Today and the Heart tab use shownLabel (unchanged lines)", ha.contains("todayHrSub.setText(shownLabel(data).replace(\"bpm, \", \"\") + todayHrSubTail);") && ha.contains("liveUnit.setText(\"  \" + shownLabel(liveData));")
                && ha.contains("TextView unit = tv(\"  \" + shownLabel(d), 14, MUT, 400);"));
        System.exit(T.done());
    }
}
