package com.noop.mgecg;

// FILE VERSION 0.151.0 (23 Dec 2026): (CHEST) NEW. ChestAcc, NightChest, NightChestArt and the hooks of NightChestCard, on made-up chest movement only.

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.TimeZone;

public final class NightChest151Test {
    static final String SRC = "app/src/main/java/com/noop/mgecg/";
    static final long BED = 1_700_000_000L;
    // the belt's axes: +x down when upright, +y to his right, +z out of the chest
    static final double[] UP = {-1000, 0, 0}, ON_BACK = {0, 0, 1000}, ON_FRONT = {0, 0, -1000}, ON_LEFT = {0, 1000, 0}, ON_RIGHT = {0, -1000, 0}, BETWEEN = {0, 707, 707};

    /** A made-up recording: 25 Hz, 36 samples a frame. */
    static final class Rec {
        final StringBuilder b = new StringBuilder(H10Acc.HEADER + "\n"); final long t0; long k; final Random rnd = new Random(7);
        Rec(long t0) { this.t0 = t0; }
        /** sec seconds in direction g, breathing at perMin a minute (0 = none) by 12 mg, shaking by sd mg. */
        Rec add(int sec, double[] g, double perMin, double sd) {
            for (long e = k + sec * 25L; k < e; k++) {
                long frameEnd = (k / 36 + 1) * 36; double t = k / 25.0, br = perMin == 0 ? 0 : 12 * Math.sin(2 * Math.PI * perMin / 60 * t);
                b.append(t0 * 1000 + frameEnd * 40).append(',').append(5_000_000_000L + k * 40_000_000L);
                for (int j = 0; j < 3; j++) b.append(',').append(Math.round(g[j] + (g[j] == 0 ? br : 0) + (3 + sd) * rnd.nextGaussian()));
                b.append('\n');
            }
            return this;
        }
        NightChest.Src src() { return srcOf("h10_acc_" + t0 + ".csv", b.toString()); }
    }
    static NightChest.Src srcOf(final String name, final String text) {
        final byte[] x = text.getBytes(StandardCharsets.UTF_8);
        return new NightChest.Src() { @Override public String name() { return name; } @Override public long bytes() { return x.length; } @Override public long mtimeS() { return 0; } @Override public InputStream open() { return new ByteArrayInputStream(x); } };
    }
    static List<NightChest.Src> l(NightChest.Src... s) { return Arrays.asList(s); }

    public static void main(String[] args) throws Exception {
        T.suite("NightChest151Test");
        // ---- a whole night: walk, back, up, left, back, right
        Rec walk = new Rec(BED - 600).add(120, UP, 0, 150).add(480, ON_BACK, 12, 0);
        Rec night = new Rec(BED).add(2400, ON_BACK, 12, 0).add(60, UP, 0, 150).add(1200, ON_LEFT, 12, 0).add(10, BETWEEN, 0, 150).add(1200, ON_BACK, 10, 0).add(8, BETWEEN, 0, 150).add(1200, ON_RIGHT, 10, 0).add(600, ON_FRONT, 10, 0);
        long end = BED + 6600;
        NightChest.Night r = NightChest.work(l(walk.src(), night.src()), BED, end, null, 0, null);
        T.ok("the night is read, with its own fit", r != null && r.frame == NightChest.FRAME_OWN && r.whole && r.shown());
        T.near("breaths a minute", 11, r.median(), 1.1);
        T.ok("clear in most minutes", r.clearMin() >= 100 && r.clearMin() <= r.beltMin() && r.beltMin() <= 110);
        T.near("minutes on the back", 60, r.minutes(ChestAcc.BACK), 2);
        T.near("minutes on the LEFT side (+y up: the labelled roll of 23 Dec)", 20, r.minutes(ChestAcc.LEFT), 2);
        T.near("minutes on the RIGHT side (-y up)", 20, r.minutes(ChestAcc.RIGHT), 2);
        T.near("minutes on the front", 10, r.minutes(ChestAcc.FRONT), 2);
        T.eq("mostly", "Mostly on your back", NightChest.mostLine(r));
        T.eq("turns: left to back, back to right, right to front; back to up to left is not one", 3, r.turns.size());
        T.near("time of the first turn", BED + 3665, r.turns.get(0), 15);
        // ---- the belt's fit
        Rec noWalk = new Rec(BED).add(4000, ON_LEFT, 12, 0);
        NightChest.Night q = NightChest.work(l(noWalk.src()), BED, BED + 4000, null, 0, null);
        T.ok("no walking, no earlier night: not sure, no turns, breathing still there", q.frame == NightChest.FRAME_NONE && q.most() == ChestAcc.UNSURE && q.minutes(ChestAcc.UNSURE) == q.beltMin() && q.turns.isEmpty() && Math.abs(q.median() - 12) < 0.3);
        NightChest.Night kq = NightChest.work(l(noWalk.src()), BED, BED + 4000, r.up, 5, null);
        T.ok("with an earlier night's fit: left, and it says so", kq.frame == NightChest.FRAME_KEPT && kq.frameBed == 5 && kq.most() == ChestAcc.LEFT);
        T.ok("cached: fresh for the same files; read again once a fit turns up; kept when the files are gone; not for another end",
                NightChest.fresh(q, BED, BED + 4000, l(noWalk.src()), false) && !NightChest.fresh(q, BED, BED + 4000, l(noWalk.src()), true) && NightChest.fresh(q, BED, BED + 4000, new ArrayList<NightChest.Src>(), true)
                && !NightChest.fresh(q, BED, BED + 4001, l(noWalk.src()), false) && !NightChest.fresh(r, BED, end, l(night.src()), false) && !NightChest.fresh(null, BED, end, l(night.src()), false));
        T.ok("an earlier night's fit: own fit only, 3 days back at most, never a later night", NightChest.keptFor(Arrays.asList(r, q, kq), end + 60) == r && NightChest.keptFor(Arrays.asList(r), end + 4 * 86400L) == null && NightChest.keptFor(Arrays.asList(r), BED - 1) == null && NightChest.keptFor(Arrays.asList(q, kq), end + 60) == null);
        // ---- a belt on a table
        NightChest.Night tab = NightChest.work(l(new Rec(BED).add(4000, ON_BACK, 0, -2.5).src()), BED, BED + 4000, r.up, 5, null);
        T.ok("a belt that lies still without breathing has no position and no rate", tab.most() == ChestAcc.UNSURE && Double.isNaN(tab.median()) && tab.clearMin() < NightChest.MIN_CLEAR);
        T.ok("and says why there is no number", NightChest.clearLine(tab).startsWith("too few clear minutes: ") && "\u2014".equals(NightChest.one(tab.median())));
        // ---- the reader
        ChestAcc a = new ChestAcc(); String s0 = new Rec(BED).add(120, ON_BACK, 12, 0).b.toString();
        String bad = s0.replace("\n" + s0.split("\n")[500] + "\n", "\nxx,1,2,3,4\n1,2\n1,2,3,4,5,6\n--5,1,1,1,1\n,,,,\n99999999999999999999,1,1,1,1\n") + "1700000099999,1,2,3,4";
        T.ok("bad rows and a last row without its line end are left out, nothing thrown", NightChest.feed(new ByteArrayInputStream(bad.replace("\n", "\r\n").getBytes("UTF-8")), a, 0, Long.MAX_VALUE, null)); a.finish();
        T.near("seconds read", 121, a.seconds(), 2); T.near("starts at the recording's start", BED, a.start(), 2);
        T.ok("stopped: false from feed, null from work", !NightChest.feed(new ByteArrayInputStream(s0.getBytes("UTF-8")), new ChestAcc(), 0, Long.MAX_VALUE, new NightChest.Stop() { @Override public boolean stop() { return true; } })
                && NightChest.work(l(night.src()), BED, end, null, 0, new NightChest.Stop() { @Override public boolean stop() { return true; } }) == null);
        T.ok("no files, an empty file: null", NightChest.work(new ArrayList<NightChest.Src>(), BED, end, null, 0, null) == null && NightChest.work(l(srcOf("h10_acc_1.csv", "")), BED, end, null, 0, null) == null);
        final NightChest.Src ok = night.src();
        NightChest.Night half = NightChest.work(l(ok, new NightChest.Src() { @Override public String name() { return "h10_acc_2.csv"; } @Override public long bytes() { return 1; } @Override public long mtimeS() { return 0; } @Override public InputStream open() throws IOException { throw new IOException("x"); } }), BED, end, null, 0, null);
        T.ok("a file that cannot be read: the rest is shown, marked not whole (not kept)", half != null && !half.whole && half.shown());
        T.eq("the recorder's file names", H10Acc.PREFIX + H10Acc.SUFFIX, NightChest.PREFIX + NightChest.SUFFIX);
        T.eq("stamps", "1797111907/-1/-1", NightChest.stamp("h10_acc_1797111907.csv") + "/" + NightChest.stamp("h10_ecg_1797111907.csv") + "/" + NightChest.stamp("h10_acc_x.csv"));
        T.ok("files wanted: 3 h before bed to the end, so a night always fits ChestAcc's 16 h", NightChest.wanted("h10_acc_" + (BED - 10800) + ".csv", BED, end) && !NightChest.wanted("h10_acc_" + (BED - 10801) + ".csv", BED, end) && !NightChest.wanted("h10_acc_" + (end + 1) + ".csv", BED, end)
                && NightChest.BEFORE_S + NightChest.MAX_NIGHT_S + NightChest.AFTER_S < ChestAcc.MAX_H * 3600L);
        // ---- the cache text
        String t = NightChest.save(r); NightChest.Night b = NightChest.load(t);
        T.ok("the cache text comes back the same", b != null && NightChest.save(b).equals(t) && b.turns.equals(r.turns) && b.minutes(ChestAcc.LEFT) == r.minutes(ChestAcc.LEFT));
        T.ok("a cut text, another version, rubbish: null", NightChest.load(t.substring(0, t.length() - 3)) == null && NightChest.load(t.replaceFirst("CHEST,1", "CHEST,0")) == null && NightChest.load("") == null && NightChest.load("MG_NIGHT_CHEST,1\n1,2\n") == null);
        // ---- strap beside belt
        List<double[]> st = new ArrayList<>(); for (int i = 0; i < 20; i++) st.add(new double[] {BED + 300 * i, (i < 12 ? 12 : 10) - 0.4 + (i == 3 ? 3 : 0)});
        double[] p = NightChest.pair(r, st); T.ok("the same 5 minutes compared", p != null && p[0] >= 16); T.near("strap - belt", -0.4, p[1], 0.15); T.near("share within 1", 1 - 1 / p[0], p[2], 0.06);
        T.ok("too few stretches: nothing said", NightChest.pair(r, st.subList(0, 4)) == null && NightChest.pairLine(null).isEmpty());
        T.eq("strap line: the difference of the two shown numbers", "Strap: 9.5 a minute, 0.7 lower", NightChest.strapLine(10.2258, 9.528));
        T.eq("strap line, same / none", "Strap: 10.2 a minute, the same|Strap: no breathing value for this night", NightChest.strapLine(10.21, 10.19) + "|" + NightChest.strapLine(10.2, Double.NaN));
        T.eq("pair line", "Where both read it (48 stretches of 5 minutes): strap 0.1 lower, 92 % within 1 a minute.", NightChest.pairLine(new double[] {48, -0.1, 0.92}));
        // ---- export
        String csv = NightChest.csv(Arrays.asList(r, q), 0, TimeZone.getTimeZone("UTC"));
        T.ok("export: overlapping nights once (the longest), columns match", csv.split("\n").length == 2 && csv.split("\n")[1].split(",", -1).length == NightChest.CSV_HEADER.split(",").length && csv.contains("," + BED + "," + end + ",") && csv.contains(",3,this_night"));
        String cq = NightChest.csv(Arrays.asList(q), 0, TimeZone.getTimeZone("UTC")); T.ok("export: position and turns empty without a fit", cq.contains(",,,,,," + q.beltMin() + ",,not_known"));
        T.ok("export: nothing in the period: no file", NightChest.csv(Arrays.asList(r), end + 1, TimeZone.getTimeZone("UTC")) == null);
        T.ok("export: catalogue line and time columns", ExportCatalog.what("night_chest.csv").startsWith("Chest belt") && Arrays.equals(new int[] {1, 2, 1}, ExportCatalog.timeCols("night_chest.csv")));
        // ---- drawings
        final int[] n = new int[2]; final float W = 292;
        NightChestArt.Pen pen = new NightChestArt.Pen() {
            void in(float x, float y) { n[0]++; if (!(x >= 0 && x <= W && y >= 0 && y <= NightChestArt.CHART_H)) n[1]++; }
            @Override public void path(float[] xy, float w, int c) { for (int i = 0; i < xy.length; i += 2) in(xy[i], xy[i + 1]); }
            @Override public void circle(float x, float y, float q0, int c) { in(x, y); }
            @Override public void rect(float x0, float y0, float x1, float y1, float q0, int c) { in(x0, y0); in(x1, y1); if (x1 < x0 || y1 < y0) n[1]++; }
            @Override public void text(String s, float x, float y, float z, int c, int al) { in(x, y); } };
        NightChestArt.chart(pen, W, r, TimeZone.getTimeZone("UTC"), 0); NightChestArt.chart(pen, W, tab, TimeZone.getTimeZone("UTC"), 0); NightChestArt.chart(pen, W, new NightChest.Night(), TimeZone.getTimeZone("UTC"), 0);
        for (int i = -1; i < 7; i++) NightChestArt.figure(pen, i);
        T.ok("drawings stay inside, also without data", n[0] > 100 && n[1] == 0);
        int[] g = NightChest.range(new double[] {9.2, 10.1, Double.NaN}); T.ok("scale holds the line, even step", g[0] <= 9 && g[1] >= 11 && (g[1] - g[0]) % 2 == 0 && g[1] - g[0] >= 6);
        T.ok("a gap stays a gap", Double.isNaN(NightChest.line(new double[] {10, 10, 10, 10, 10, Double.NaN, Double.NaN, Double.NaN, Double.NaN, Double.NaN, Double.NaN, 10})[8]));
        // ---- words and hooks
        String nc = T.text(SRC + "NightChest.java"), card = T.text(SRC + "NightChestCard.java"), all = (nc + card + T.text(SRC + "NightChestArt.java") + T.text(SRC + "ChestAcc.java")).toLowerCase();
        for (String w : new String[] {"apn", "pause", "stopped breathing", "risk", "normal"}) T.ok("never the word: " + w, !all.contains(w));
        T.ok("no long dash in the sentences", !(NightChest.WHY + NightChest.NO_FIT + NightChest.KEPT + NightChest.GAPS + NightChest.WORKING + NightChest.TITLE).matches("(?s).*[\u2013\u2014].*"));
        T.ok("no database, no preferences, no delete, no Bluetooth in the card", !card.contains("SQLite") && !card.contains("getSharedPreferences") && !card.contains(".delete()") && !card.contains("Bluetooth") && !card.contains("DayLog"));
        T.ok("own thread at the lowest priority; it stops when the card goes", card.contains("t.setPriority(Thread.MIN_PRIORITY)") && card.contains("onDetachedFromWindow") && card.contains("j.stop = true"));
        T.ok("the Rest page and the export call it", T.text(SRC + "HealthActivity.java").contains("NightChestCard.add(this, col, n);") && T.text(SRC + "SummaryExport.java").contains("sink.put(\"mg_night_chest.csv\", nc151)"));
        System.exit(T.done());
    }
}
