package com.noop.mgecg;

// FILE VERSION 0.151.0 (23 Dec 2026): (GUESS) NEW. The sealed guess: ranges from earlier nights only, sealed once between 18:00 and 03:00 and never rewritten, late or missing seals never count, openings after the final wake,
//   a longer night before noon, partial nights, a cut-off file line, the clock change, the words; the store only adds to its file; the screens and hooks. Synthetic data only.

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.TimeZone;

public final class GuessModel151Test {
    private GuessModel151Test() {}

    static final String SRC = "app/src/main/java/com/noop/mgecg/";
    static final TimeZone TZ = TimeZone.getTimeZone("Europe/London");

    static long at(int y, int mo, int d, int h, int mi) { java.util.Calendar c = java.util.Calendar.getInstance(TZ); c.clear(); c.set(y, mo - 1, d, h, mi, 0); return c.getTimeInMillis(); }
    /** The night whose evening is day d of January 2027, bed 23:00, 8 h in bed. */
    static GuessModel.Night n(int d, double hrv, double h) { long b = at(2027, 1, d, 23, 0) / 1000L; return new GuessModel.Night(b, b + 8 * 3600L, hrv, h, false); }
    static List<GuessModel.Night> nights(int from, int to) { List<GuessModel.Night> l = new ArrayList<>(); for (int d = from; d <= to; d++) l.add(n(d, 20 + d % 7, 7 + (d % 5) * 0.25)); return l; }
    static GuessModel.Book book(List<String> lines) { StringBuilder b = new StringBuilder(GuessModel.HEAD + "\n"); for (String l : lines) b.append(l).append('\n'); return GuessModel.parse(b.toString()); }
    static List<String> due(GuessModel.Book b, List<GuessModel.Night> ns, long nowMs, long lastSleep) { return GuessModel.due(b, ns, nowMs, nowMs / 1000L, lastSleep, TZ); }

    public static void main(String[] args) throws Exception {
        T.suite("GuessModel151Test");
        // ---- ranges
        double[] v = new double[30]; for (int i = 0; i < 30; i++) v[i] = i < 9 ? 90 : 20 + (i - 9) * 0.5;      // the first 9 are older than the window
        T.eq("HRV: 10th to 90th of the last 21, whole ms", "[21, 29]", Arrays.toString(GuessModel.range(GuessModel.HRV, v)));
        double[] h = new double[14]; for (int i = 0; i < 14; i++) h[i] = 6 + i * 0.2;
        T.eq("asleep: quarter hours", "[375, 495]", Arrays.toString(GuessModel.range(GuessModel.SLEEP, h)));
        T.eq("13 earlier nights: no guess", null, GuessModel.range(GuessModel.SLEEP, Arrays.copyOf(h, 13)));
        T.near("quantile is linear", 1.4, GuessModel.quantile(new double[] { 1, 2, 3, 4, 5 }, 0.1), 1e-9);
        T.ok("the bounds are hits, one outside is a miss", GuessModel.hit(14, 21, 14) && GuessModel.hit(14, 21, 21) && !GuessModel.hit(14, 21, 13) && !GuessModel.hit(14, 21, 22));
        // the share of hits on a long synthetic series (independent nights): near 4 in 5
        java.util.Random r = new java.util.Random(7); double[] s = new double[3000]; for (int i = 0; i < s.length; i++) s[i] = Math.exp(2.9 + 0.2 * r.nextGaussian());
        int hits = 0, tot = 0; for (int i = 21; i < s.length; i++) { int[] g = GuessModel.range(GuessModel.HRV, Arrays.copyOfRange(s, i - 21, i)); tot++; if (GuessModel.hit(g[0], g[1], (int) Math.round(s[i]))) hits++; }
        T.near("hits on a steady series", 80, 100.0 * hits / tot, 6);
        // ---- evenings and when to seal
        T.eq("18:00 is this evening", "2027-01-20", GuessModel.evening(at(2027, 1, 20, 18, 0), TZ)); T.eq("01:00 is the evening before", "2027-01-20", GuessModel.evening(at(2027, 1, 21, 1, 0), TZ));
        GuessModel.Book none = GuessModel.parse("");
        T.ok("not before 18:00", GuessModel.sealDue(none, at(2027, 1, 20, 17, 59), TZ) == null && GuessModel.sealDue(none, at(2027, 1, 21, 3, 0), TZ) == null);
        T.eq("from 18:00", "2027-01-20", GuessModel.sealDue(none, at(2027, 1, 20, 18, 0), TZ)); T.eq("to 03:00", "2027-01-20", GuessModel.sealDue(none, at(2027, 1, 21, 2, 59), TZ));
        // ---- one evening, start to end
        List<GuessModel.Night> past = nights(1, 19); long t18 = at(2027, 1, 20, 18, 4), wake19 = past.get(18).end;
        List<String> file = new ArrayList<>(due(none, past, t18, wake19));
        T.eq("one line: the seal", 1, file.size()); T.ok("it is a whole S line", file.get(0).startsWith("S\t2027-01-20\t" + t18 + "\t") && file.get(0).endsWith("\tend"));
        T.eq("sealed once an evening", 0, due(book(file), past, at(2027, 1, 20, 22, 0), wake19).size());
        T.eq("13 whole nights: nothing is written", 0, due(none, nights(7, 19), t18, wake19).size());
        List<GuessModel.Night> withLater = new ArrayList<>(past); withLater.add(n(20, 900, 11)); withLater.add(n(21, 900, 11));
        T.eq("a night of this evening or later never enters the guess", file, due(none, withLater.subList(0, 19), t18, wake19)); T.eq("... even when handed in", GuessModel.line(GuessModel.guess(past, "2027-01-20", t18, TZ)), GuessModel.line(GuessModel.guess(withLater, "2027-01-20", t18, TZ)));
        List<GuessModel.Night> cut = new ArrayList<>(past); for (int i = 0; i < 6; i++) { GuessModel.Night q = cut.get(i); cut.set(i, new GuessModel.Night(q.bed, q.end, q.hrv, q.tstH, true)); }
        T.eq("partial nights do not count towards 14", 0, due(none, cut, t18, wake19).size());
        GuessModel.Book sealed = book(file); GuessModel.Night last = n(20, 23, 7.5); List<GuessModel.Night> all = new ArrayList<>(past); all.add(last);
        T.eq("still asleep: not opened", 0, due(sealed, all, last.end * 1000L + 600000L, last.end).size());
        T.ok("needNights: no", !GuessModel.needNights(sealed, last.end * 1000L + 600000L, last.end + 600L, last.end, TZ)); T.ok("needNights after 20 min: yes", GuessModel.needNights(sealed, last.end * 1000L + 1300000L, last.end + 1300L, last.end, TZ));
        long morning = last.end * 1000L + 1300000L; List<String> op = due(sealed, all, morning, last.end); T.eq("opened after the final wake", 1, op.size()); file.addAll(op);
        GuessModel.Book b = book(file); T.ok("a valid night", b.valid("2027-01-20") != null); T.eq("value as shown", 23, b.opens.get("2027-01-20").v[GuessModel.HRV]); T.eq("asleep in minutes", 450, b.opens.get("2027-01-20").v[GuessModel.SLEEP]);
        T.eq("opened once", 0, due(b, all, morning + 600000L, last.end).size());
        List<GuessModel.Night> rebuilt = new ArrayList<>(past); rebuilt.add(new GuessModel.Night(last.bed, last.end, 60, 3.5, false)); T.eq("a rebuilt row changes nothing", 0, due(b, rebuilt, morning + 600000L, last.end).size());
        T.eq("card in the morning", "2027-01-20", GuessModel.cardFor(b, morning, "", TZ)); T.eq("no card once opened", null, GuessModel.cardFor(b, morning, "2027-01-20", TZ)); T.eq("no card after noon", null, GuessModel.cardFor(b, at(2027, 1, 21, 12, 0), "", TZ));
        // back to sleep: the longer night counts when that sleep ended before noon, also when its records came in later; a sleep that ran past noon does not
        List<GuessModel.Night> longer = new ArrayList<>(past); GuessModel.Night ln = new GuessModel.Night(last.bed, last.end + 7200L, 25, 9.25, false); longer.add(ln);
        List<String> more = due(b, longer, ln.end * 1000L + 1300000L, ln.end); T.eq("went back to sleep: opened again", 1, more.size());
        T.eq("the same night synced after noon: still opened again", 1, due(b, longer, at(2027, 1, 21, 14, 30), ln.end).size()); T.ok("... and looked for", GuessModel.needNights(b, at(2027, 1, 21, 14, 30), at(2027, 1, 21, 14, 0) / 1000L, ln.end, TZ));
        List<GuessModel.Night> noon = new ArrayList<>(past); noon.add(new GuessModel.Night(last.bed, at(2027, 1, 21, 12, 40) / 1000L, 25, 11, false)); T.eq("sleep that ran past noon: the morning's value stands", 0, due(b, noon, at(2027, 1, 21, 14, 30), at(2027, 1, 21, 12, 40) / 1000L).size());
        List<GuessModel.Night> early = new ArrayList<>(past); early.add(new GuessModel.Night(t18 / 1000L - 60L, ln.end, 25, 11, false)); T.eq("a rebuilt bed time before the seal adds no line, look after look", 0, due(b, early, ln.end * 1000L + 1300000L, ln.end).size());
        List<GuessModel.Night> brief = new ArrayList<>(past); brief.add(new GuessModel.Night(last.bed, last.end, 23, 2.9, false)); T.ok("under 3 hours asleep: no mark, and the page says so", due(sealed, brief, morning, last.end).isEmpty() && String.join(" ", GuessModel.HOW).contains("under 3 hours asleep gets no mark"));
        List<String> f2 = new ArrayList<>(file); f2.addAll(more); T.eq("the later opening counts", 555, book(f2).opens.get("2027-01-20").v[GuessModel.SLEEP]); T.eq("and is one night in the score", GuessModel.score(b)[1], GuessModel.score(book(f2))[1]);
        // ---- never polished
        List<String> twice = new ArrayList<>(file); twice.add("S\t2027-01-20\t" + (t18 + 1) + "\thrv:1:99,sleep:0:1200\tend"); T.eq("a second seal of an evening is not read", b.seals.get("2027-01-20").hi[0], book(twice).seals.get("2027-01-20").hi[0]);
        GuessModel.Book late = book(Arrays.asList("S\t2027-01-20\t" + (last.bed * 1000L + 60000L) + "\thrv:1:99\tend"));
        List<String> lm = due(late, all, morning, last.end); T.ok("sealed after bed: no mark", lm.size() == 1 && lm.get(0).startsWith("M\t") && lm.get(0).contains("\tlate\t"));
        T.ok("a late seal with an O line is still not valid", book(Arrays.asList("S\t2027-01-20\t" + (last.bed * 1000L + 60000L) + "\thrv:1:99\tend", GuessModel.line(b.opens.get("2027-01-20")))).valid("2027-01-20") == null);
        List<GuessModel.Night> next = new ArrayList<>(all); GuessModel.Night n21 = n(21, 22, 8); next.add(n21); List<String> no = due(b, next, n21.end * 1000L + 1300000L, n21.end);
        T.ok("a night without a seal: 'none'", no.size() == 1 && no.get(0).contains("\tnone\t")); GuessModel.Book bn = book(join(file, no)); T.eq("the words", GuessModel.NO_GUESS, GuessModel.head(bn, "2027-01-21")[0]); T.eq("not in the score", GuessModel.score(b)[1], GuessModel.score(bn)[1]);
        List<GuessModel.Night> part = new ArrayList<>(past); part.add(new GuessModel.Night(last.bed, last.end, 23, 7.5, true));
        T.eq("partial: waits 3 h for the rest", 0, due(sealed, part, morning, last.end).size()); T.ok("then stays unmarked", due(sealed, part, last.end * 1000L + 4 * 3600000L, last.end).get(0).contains("\tpartial\t"));
        long nap = at(2027, 1, 21, 14, 0) / 1000L; List<GuessModel.Night> naps = new ArrayList<>(all); naps.add(new GuessModel.Night(nap, nap + 4 * 3600L, 23, 3.5, false)); T.eq("a long afternoon nap is not a night", 0, due(b, naps, (nap + 4 * 3600L) * 1000L - 60000L + 1500000L - 1500000L, nap + 4 * 3600L).size());
        // ---- the file
        GuessModel.Book torn = GuessModel.parse(GuessModel.HEAD + "\n" + file.get(0) + "\n" + file.get(1).substring(0, file.get(1).length() - 5)); T.ok("a cut-off line is not read", torn.opens.isEmpty() && torn.seals.size() == 1);
        T.ok("junk never throws", GuessModel.parse("S\tx\ny\n\tend\nO\t2027-01-01\ta\tb\tc\td\tend\nS\t2027-01-01\t5\thrv:x:y\tend\n").seals.isEmpty()); T.ok("null text", GuessModel.parse(null).seals.isEmpty());
        File dir = Files.createTempDirectory("guess151").toFile(), f = GuessStore.file(dir);
        GuessStore.update(f, past, t18, t18 / 1000L, wake19, TZ); String one = GuessStore.read(f); T.ok("the store writes the head and the seal", one.startsWith(GuessModel.HEAD + "\nS\t2027-01-20\t") && GuessStore.book.seals.size() == 1);
        GuessStore.update(f, past, t18 + 60000L, t18 / 1000L, wake19, TZ); T.eq("nothing new, nothing written", one, GuessStore.read(f));
        Files.write(f.toPath(), (one + "O\t2027-01-20\t12").getBytes(StandardCharsets.UTF_8)); GuessStore.update(f, all, morning, morning / 1000L, last.end, TZ); String two = GuessStore.read(f);
        T.ok("a torn line is closed, the opening follows, the old bytes stand", two.startsWith(one + "O\t2027-01-20\t12\n") && GuessStore.book.valid("2027-01-20") != null);
        GuessStore.update(f, null, morning, 0L, 0L, TZ); T.eq("a look only reads", two, GuessStore.read(f)); f.delete(); dir.delete(); GuessStore.book = null;
        // ---- clock change night (28 Mar 2027 01:00 UTC): evening and date hold
        long ms = at(2027, 3, 27, 23, 30); T.eq("bed before the change", "2027-03-27", GuessModel.evening(ms, TZ)); T.eq("after it", "2027-03-27", GuessModel.evening(at(2027, 3, 28, 2, 30), TZ));
        // ---- words
        T.eq("said, HRV", "I said 14 to 21 ms. It was 18 ms.", GuessModel.said(GuessModel.HRV, 14, 21, 18)); T.eq("said, asleep", "I said 6h 15m to 8h 30m. It was 7h 39m.", GuessModel.said(GuessModel.SLEEP, 375, 510, 459));
        T.eq("asleep reads as the app's own", HealthModel.hm(7.65), GuessModel.val(GuessModel.SLEEP, new GuessModel.Night(1, 2, 1, 7.65, false).shown(GuessModel.SLEEP)));
        T.eq("hit", "Hit", GuessModel.mark(GuessModel.HRV, 14, 21, 21)); T.eq("miss over", "Miss, by 2 ms over", GuessModel.mark(GuessModel.HRV, 14, 21, 23)); T.eq("miss under", "Miss, by 25 min under", GuessModel.mark(GuessModel.SLEEP, 375, 510, 350)); T.eq("no value", "Not marked", GuessModel.mark(GuessModel.HRV, 14, 21, -1));
        int[] sc = GuessModel.score(b); T.eq("score line", "Right " + sc[0] + " of " + sc[1] + " since 20 January", GuessModel.scoreLine(b)); T.eq("one night so far: the sphere says the same", sc[0] + " of " + sc[1], GuessModel.count(b, "2027-01-20")); T.eq("nothing in a closed sphere", "", GuessModel.count(sealed, "2027-01-20")); T.eq("no score yet", "", GuessModel.scoreLine(sealed));
        // ---- source guards
        String m = T.text(SRC + "GuessModel.java"), st = T.text(SRC + "GuessStore.java"), pg = T.text(SRC + "GuessPage.java"), code = (m + st + pg).replaceAll("(?m)^\\s*//.*$", "");
        T.ok("the model has no Android", !m.contains("import android")); T.ok("the page reads no disk and no database", !pg.contains("DayLog") && !pg.contains("java.io") && !pg.contains("rawQuery"));
        T.ok("the only writer adds to the end", code.split("new FileOutputStream\\(", -1).length == 2 && st.contains("new FileOutputStream(f, true)") && !code.contains(".delete(") && !code.contains("renameTo"));
        for (String d : new String[] { "execSQL", "insert", "ContentValues", "AlarmManager", "startService", "startForeground", "java.net", "writeCharacteristic", "SendGate", "Protocol." }) T.ok("no " + d, !code.contains(d));
        StringBuilder words = new StringBuilder(); java.util.regex.Matcher q = java.util.regex.Pattern.compile("\"((?:[^\"\\\\]|\\\\.)*)\"").matcher(m.substring(m.indexOf("MISS_LINE")) + pg.replaceAll("(?m)^\\s*//.*$", "")); while (q.find()) words.append(q.group(1)).append('\n');
        for (String w : new String[] { "good", "bad", "normal", "risk", "abnormal", "healthy", "worry" }) T.ok("never says " + w, !words.toString().toLowerCase(java.util.Locale.UK).matches("(?s).*\\b" + w + "\\b.*"));
        T.ok("no long dashes", !words.toString().contains("\u2014") && !words.toString().contains("\u2013") && !words.toString().contains("\\u2014"));
        T.eq("Daily calls it once", 2, T.text(SRC + "Daily.java").split("GuessStore\\.tick\\(app\\)", -1).length); T.eq("Today's load calls it once", 2, T.text(SRC + "HealthActivity.java").split("GuessStore\\.onLoad\\(app, d\\)", -1).length);
        T.ok("the sphere stops after 3 s", pg.contains("RUN_MS = 3000L") && pg.contains("if (opens && t < 1f) postInvalidateDelayed(FRAME_MS)"));
        System.exit(T.done());
    }
    static List<String> join(List<String> a, List<String> b) { List<String> o = new ArrayList<>(a); o.addAll(b); return o; }
}
