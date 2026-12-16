package com.noop.mgecg;

import java.util.List;
import java.util.TimeZone;

/** GapLine (0.142.0 GAPLINE): the gaps in the 24-hour heart-rate bins and the one line under the chart. Pure. */
public final class GapLineTest {
    private GapLineTest() {}

    static final long T0 = 86400L * 20000L;      // a UTC midnight
    static final long T1 = T0 + 86400L;
    static final TimeZone UTC = TimeZone.getTimeZone("UTC");

    static final String TAILX = " Usual causes: strap off, out of range, not yet fetched from the strap, or no earlier data.";
    static int[] full() { int[] c = new int[96]; java.util.Arrays.fill(c, 900); return c; }
    static void empty(int[] c, int from, int toExcl) { for (int b = from; b < toExcl; b++) c[b] = 0; }

    public static void main(String[] args) throws Exception {
        T.suite("GapLineTest");

        // ---- no gap
        int[] c = full();
        T.eq("no gap: no list", 0, GapLine.gaps(T0, T1, 96, c).size());
        T.eq("no gap: the line", "Heart rate stored for 24.0 h of the last 24 h. No two empty 15-minute steps in a row.", GapLine.text(T0, T1, 96, c, UTC));
        T.near("stored hours of a full day", 24.0, GapLine.storedHours(96, c), 1e-9);

        // ---- one gap of 4 bins = 1 h at 02:00
        c = full(); empty(c, 8, 12);
        List<long[]> g = GapLine.gaps(T0, T1, 96, c);
        T.eq("one gap found", 1, g.size());
        T.eq("gap from 02:00", T0 + 7200L, g.get(0)[0]);
        T.eq("gap to 03:00", T0 + 10800L, g.get(0)[1]);
        T.eq("the line names it (roughly, 'little or none', the usual causes)", "Heart rate stored for 23.0 h of the last 24 h. Little or none stored, roughly 02:00\u201303:00 (about 1 h). Usual causes: strap off, out of range, not yet fetched from the strap, or no earlier data.", GapLine.text(T0, T1, 96, c, UTC));

        // ---- one empty bin (15 min) is not a gap; two in a row (30 min) is
        c = full(); empty(c, 20, 21);
        T.eq("one empty bin is not a gap", 0, GapLine.gaps(T0, T1, 96, c).size());
        empty(c, 21, 22);
        g = GapLine.gaps(T0, T1, 96, c);
        T.eq("two empty bins in a row are a gap", 1, g.size());
        T.eq("that gap is 30 min", 1800L, g.get(0)[1] - g.get(0)[0]);
        T.ok("30 min reads 'about 30 min'", GapLine.text(T0, T1, 96, c, UTC).contains("05:00\u201305:30 (about 30 min)"));

        // ---- the empty edge: 44 s of 900 is empty, 45 s is not
        c = full(); c[30] = 44; c[31] = 44;
        T.eq("44 s of 900 counts as empty", 1, GapLine.gaps(T0, T1, 96, c).size());
        T.ok("and the line says 'little or none', not 'none' (the 88 s are counted in the hours)", GapLine.text(T0, T1, 96, c, UTC).contains("Little or none stored") && !GapLine.text(T0, T1, 96, c, UTC).contains("None stored"));
        c = full(); c[30] = 45; c[31] = 45;
        T.eq("45 s of 900 does not", 0, GapLine.gaps(T0, T1, 96, c).size());

        // ---- the limit of the bins: a silence of about 43 minutes can sit across three bins and be seen as none (the line says what it checked)
        c = full(); c[19] = 45; c[20] = 0; c[21] = 45;
        T.eq("45 s at the outer ends of 3 bins: no gap found", 0, GapLine.gaps(T0, T1, 96, c).size());
        T.ok("the all-clear sentence says exactly what was checked (two empty 15-minute steps in a row), not 'no gap' or 'half hour'", GapLine.text(T0, T1, 96, c, UTC).endsWith("No two empty 15-minute steps in a row.") && !GapLine.text(T0, T1, 96, c, UTC).contains("No gap") && !GapLine.text(T0, T1, 96, c, UTC).contains("half hour"));

        // ---- a gap at the end (since) and at the start (told apart)
        c = full(); empty(c, 90, 96);
        g = GapLine.gaps(T0, T1, 96, c);
        T.eq("trailing gap ends at t1", T1, g.get(0)[1]);
        T.eq("trailing gap starts at bin 90", T0 + 90L * 900L, g.get(0)[0]);
        T.ok("a trailing gap reads 'since 22:30', not as a closed span", GapLine.text(T0, T1, 96, c, UTC).contains("roughly since 22:30 (about 1 h 30 min)"));
        c = full(); empty(c, 0, 3);
        g = GapLine.gaps(T0, T1, 96, c);
        T.eq("leading gap starts at t0", T0, g.get(0)[0]);
        String lead = GapLine.text(T0, T1, 96, c, UTC);
        T.eq("a leading gap: 'little or none before', with every usual cause (no earlier data among them)", "Heart rate stored for 23.3 h of the last 24 h. Little or none stored before about 00:45. Usual causes: strap off, out of range, not yet fetched from the strap, or no earlier data.", lead);
        c = full(); empty(c, 0, 40); empty(c, 60, 63);
        String both = GapLine.text(T0, T1, 96, c, UTC);
        T.ok("a young database with a later gap: both parts", both.contains("Little or none stored before about 10:00. Little or none stored, roughly 15:00\u201315:45 (about 45 min). Usual causes:"));

        // ---- more than four gaps: the newest four written, the older ones counted
        c = full(); empty(c, 2, 4); empty(c, 10, 12); empty(c, 20, 22); empty(c, 30, 32); empty(c, 40, 42);
        T.eq("five gaps found", 5, GapLine.gaps(T0, T1, 96, c).size());
        String t = GapLine.text(T0, T1, 96, c, UTC);
        T.ok("the newest four are written, one earlier counted", t.contains("roughly 1 earlier gap, then 02:30\u201303:00 (about 30 min), 05:00\u201305:30 (about 30 min), 07:30\u201308:00 (about 30 min), 10:00\u201310:30 (about 30 min). Usual"));

        // ---- the corners the re-review probed
        c = full(); empty(c, 0, 3); empty(c, 90, 96);
        String lt = GapLine.text(T0, T1, 96, c, UTC);
        T.ok("a leading and a trailing gap together: 'before' and 'since'", lt.contains("Little or none stored before about 00:45. Little or none stored, roughly since 22:30 (about 1 h 30 min).") && lt.endsWith(TAILX));
        c = full(); empty(c, 0, 3); empty(c, 10, 12); empty(c, 20, 22); empty(c, 30, 32); empty(c, 40, 42); empty(c, 50, 52); empty(c, 60, 62);
        String l6 = GapLine.text(T0, T1, 96, c, UTC);
        T.ok("a leading gap and six more: the leading sentence stays, the newest four are written, two earlier counted", l6.contains("before about 00:45. Little or none stored, roughly 2 earlier gaps, then 07:30\u201308:00") && l6.contains("15:00\u201315:30 (about 30 min). Usual"));
        c = new int[96]; c[95] = 900;
        String last = GapLine.text(T0, T1, 96, c, UTC);
        T.ok("only the last bin holds data: one leading gap up to it, no 'app has no data' claim", last.startsWith("Heart rate stored for 0.3 h of the last 24 h. Little or none stored before about 23:45.") && !last.contains("may not have had"));
        c = full(); c[0] = 44; c[1] = 44;
        T.ok("a leading gap of 44 s bins reads 'little or none', not 'nothing'", GapLine.text(T0, T1, 96, c, UTC).contains("Little or none stored before about 00:30.") && !GapLine.text(T0, T1, 96, c, UTC).contains("Nothing"));
        c = new int[96]; c[0] = 900;
        T.ok("only the first bin holds data: a gap that runs to now", GapLine.text(T0, T1, 96, c, UTC).contains("roughly since 00:15 (about 23 h 45 min)"));
        c = full(); empty(c, 0, 1);
        T.eq("a single empty first bin is not a gap", 0, GapLine.gaps(T0, T1, 96, c).size());

        // ---- the whole window sparse: one gap from t0 to t1
        c = new int[96]; java.util.Arrays.fill(c, 10);
        T.eq("every bin at 10 s: one gap over the whole window", 1, GapLine.gaps(T0, T1, 96, c).size());
        T.eq("the line does not print a from-to that starts and ends at the same clock time", "Almost no heart rate stored in the last 24 h (0.3 h in all).", GapLine.text(T0, T1, 96, c, UTC));

        // ---- nothing counted: no line at all (HeartGraph.load answers an unreadable database with empty bins, so 'none stored' is not claimed)
        T.eq("all empty: no line", "", GapLine.text(T0, T1, 96, new int[96], UTC));
        // ---- bad input
        T.eq("null counts", "", GapLine.text(T0, T1, 96, null, UTC));
        T.eq("short counts", "", GapLine.text(T0, T1, 96, new int[10], UTC));
        T.eq("empty window", "", GapLine.text(T1, T0, 96, full(), UTC));
        T.eq("zero bins", "", GapLine.text(T0, T1, 0, full(), UTC));
        T.eq("null counts: no gaps", 0, GapLine.gaps(T0, T1, 96, null).size());
        T.near("stored hours ignore a negative count", 0.25, GapLine.storedHours(2, new int[] { 900, -5000 }), 1e-9);

        // ---- another window size: 12 h in 48 bins (900 s each)
        c = new int[48]; java.util.Arrays.fill(c, 900); empty(c, 10, 14);
        T.ok("a 12 h window: 'of the last 12 h' and the gap", GapLine.text(T0, T0 + 43200L, 48, c, UTC).startsWith("Heart rate stored for 11.0 h of the last 12 h. Little or none stored, roughly 02:30\u201303:30"));

        // ---- a gap across midnight (the window starts at 20:00)
        long w0 = T0 + 20L * 3600L; c = full(); empty(c, 14, 20);
        T.ok("across midnight: 23:30-01:00", GapLine.text(w0, w0 + 86400L, 96, c, UTC).contains("roughly 23:30\u201301:00 (about 1 h 30 min)"));

        // ---- lengths
        T.eq("45 min", "45 min", GapLine.lengthWords(2700L));
        T.eq("1 h", "1 h", GapLine.lengthWords(3600L));
        T.eq("1 h 15 min", "1 h 15 min", GapLine.lengthWords(4500L));
        T.eq("2 h", "2 h", GapLine.lengthWords(7200L));

        // ---- the phone's zone is used (BST is UTC+1 in summer: Europe/London in July)
        long j0 = 86400L * 20635L;      // 2026-07-xx UTC midnight
        c = full(); empty(c, 8, 12);
        String bst = GapLine.text(j0, j0 + 86400L, 96, c, TimeZone.getTimeZone("Europe/London"));
        T.ok("London summer time shifts the clock by an hour", bst.contains("03:00\u201304:00 (about 1 h)"));

        // ---- source: pure, display only
        String src = T.text("app/src/main/java/com/noop/mgecg/GapLine.java");
        T.ok("GapLine is pure (no android.)", !src.contains("android."));
        String ha = T.text("app/src/main/java/com/noop/mgecg/HealthActivity.java");
        int gt = ha.indexOf("GapLine.text(hd.t0, hd.t1, hd.nb, hd.cnt, java.util.TimeZone.getDefault())");
        T.ok("the HEART RATE, LAST 24 HOURS card shows the line from the loaded bins", gt > 0);
        int fin = ha.lastIndexOf("if (isFinishing()) return;", gt), set = ha.lastIndexOf("if (okF) hv.setData(hd, ecgS);", gt);
        T.ok("the line is set on the UI thread, after isFinishing(), right after the chart's data and only after a good load", fin > 0 && gt - fin < 900 && set > fin && gt - set < 120 && ha.substring(set, gt).contains("if (okF && hd != null)"));
        T.ok("an empty line hides the view (GONE)", ha.contains("gapTv.setVisibility(gt.isEmpty() ? View.GONE : View.VISIBLE)") && ha.contains("gapTv.setVisibility(View.GONE);"));
        System.exit(T.done());
    }
}
