package com.noop.mgecg;

// FILE VERSION 0.151.0 (23 Dec 2026): (BEATS) LightBeats: which readings count, the noise figure, the clock headline, the lead-run zip read back to a known delay, the steady gate, the cache, the JSON and the two pages' words.

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.TimeZone;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public final class LightBeats151Test {
    private LightBeats151Test() {}
    static final TimeZone UTC = TimeZone.getTimeZone("UTC");
    static final long DAY0 = 1790000000L / 86400L * 86400L;

    /** A made-up beat (uV) t ms from its spike. */
    static double shape(double t, double r) { return 60 * g(t, -120, 22) + r * g(t, 0, 11) - 0.08 * r * g(t, 28, 9) + 160 * g(t, 270, 45); }
    static double g(double t, double c, double w) { return Math.exp(-(t - c) * (t - c) / (2 * w * w)); }
    static String head(double r, double noise, long seed, String extra) {
        Random q = new Random(seed); double[] a = new double[290]; for (int i = 0; i < a.length; i++) a[i] = shape(-400 + 4 * i, r) + noise * q.nextGaussian();
        return "<meta name=\"ecg-grade\" content=\"A\"><meta name=\"ecg-rhythm\" content=\"Regular\"><meta name=\"ecg-hr\" content=\"60\"><meta name=\"ecg-uv\" content=\"0.05\"><meta name=\"ecg-beat\" content=\"" + OwnBeat.tag(a, 100, 4) + "\">" + extra;
    }
    static LightBeats.Rec rec(long ts, double r) { return LightBeats.rec(ts, head(r, 1, ts, ""), 0.05); }

    /** 120 s: spikes 0.9 s apart, green light whose foot follows by delay ms (jit = beat-to-beat spread). */
    static byte[] pull(long ts, double delay, double jit, String tag, boolean light) throws Exception {
        Random q = new Random(ts); int n = 120; List<Double> R = new ArrayList<>(), D = new ArrayList<>(); for (double t = 0.7; t < n - 1; t += 0.9 + 0.03 * q.nextGaussian()) { R.add(t); D.add(delay / 1000 + jit / 1000 * q.nextGaussian()); }
        double[] x = new double[n * 500]; for (double t : R) for (int i = (int) ((t - 0.4) * 500); i < (t + 0.6) * 500 && i < x.length; i++) if (i >= 0) x[i] += shape((i / 500.0 - t) * 1000, 900) / 0.05;
        StringBuilder e = new StringBuilder("unix_time_s,sample,microvolts,lead_on,fast_recovery,rail,quality,counts\n");
        for (int i = 0; i < x.length; i++) e.append(ts + i / 500).append('.').append(String.format(Locale.US, "%04d", i % 500 * 20)).append(",0,0,1,0,0,0,").append(Math.round(x[i] + 40 * q.nextGaussian())).append('\n');
        StringBuilder o = new StringBuilder("unix_time_s,block,slot,sample,value,led_driver_byte,led_current_mA,r20_b10,r20_rate_hz\n");
        for (int i = 0; i < n * 50; i++) { double t = i / 50.0, v = 0; for (int k = 0; k < R.size(); k++) { double u = t - R.get(k) - D.get(k); if (u > 0 && u < 0.9) v += u < 0.12 ? u / 0.12 : Math.exp(-(u - 0.12) / 0.2); }
            o.append(String.format(Locale.US, "%.4f,0,A,%d,%d,0,1.00,1,50\n%.4f,0,B,%d,7,0,1.00,1,50\n", ts + t, i % 50, Math.round(300000 - 8000 * v), ts + t, i % 50)); }
        ByteArrayOutputStream bo = new ByteArrayOutputStream(); ZipOutputStream z = new ZipOutputStream(bo); z.setLevel(1);
        String[][] f = { { "manifest.txt", "made up\nposition or activity tag: " + tag + "\n" }, { "ecg_500hz_live.csv", e.toString() }, { "per_second_r18.csv", "unix_time_s\n" }, { "optical_50hz_r20.csv", light ? o.toString() : "unix_time_s\n" }, { "ecg_report_" + ts + ".html", head(900, 1, 1, "<meta name=\"ecg-pr\" content=\"110\">") } };
        for (String[] a : f) { z.putNextEntry(new ZipEntry(a[0])); z.write(a[1].getBytes("UTF-8")); z.closeEntry(); } z.close(); return bo.toByteArray();
    }
    static LightBeats.Shot run(long ts, byte[] a, byte[] c) throws Exception {
        ByteArrayOutputStream bo = new ByteArrayOutputStream(); ZipOutputStream z = new ZipOutputStream(bo); z.putNextEntry(new ZipEntry("A/MG_full_pull_" + ts + ".zip")); z.write(a); z.closeEntry();
        if (c != null) { z.putNextEntry(new ZipEntry("C/MG_full_pull_" + (ts + 1) + ".zip")); z.write(c); z.closeEntry(); }
        z.putNextEntry(new ZipEntry("H10/h10_run.txt")); z.write(1); z.closeEntry(); z.close(); return LightBeats.runOf("k" + ts, new ByteArrayInputStream(bo.toByteArray()));
    }

    static LightBeats.Shot pair(LightBeats.Shot b, double w, double k) { LightBeats.Shot s = new LightBeats.Shot(); s.ts = b.ts; s.beat = b.beat; s.uv = 0.05; s.wrist = at(b.wrist, w); s.ankle = at(b.ankle, k); return s; }
    static LightBeats.Place at(LightBeats.Place p, double ms) { LightBeats.Place o = new LightBeats.Place(); o.ms = ms; o.q25 = ms - 5; o.q75 = ms + 5; o.n = p.n; o.w = p.w; return o; }

    /** Brackets and quotes balance, no NaN: enough for a writer this small. */
    static boolean json(String s) {
        if (s == null || s.contains("NaN") || s.contains("Infinity") || s.contains(",,") || s.contains("[,") || s.contains("{,")) return false;
        StringBuilder st = new StringBuilder(); boolean q = false;
        for (int i = 0; i < s.length(); i++) { char c = s.charAt(i); if (q) { if (c == '\\') i++; else if (c == '"') q = false; continue; } if (c == '"') q = true; else if (c == '{' || c == '[') st.append(c); else if (c == '}' || c == ']') { if (st.length() == 0 || st.charAt(st.length() - 1) != (c == '}' ? '{' : '[')) return false; st.setLength(st.length() - 1); } }
        return !q && st.length() == 0;
    }

    public static void main(String[] a) throws Exception {
        T.suite("LightBeats151Test");
        // ---- one averaged beat
        LightBeats.Rec r = rec(DAY0, 800); T.near("spike height", 800, r.r, 25); T.ok("quiet beat, little noise", r.noise < 2);
        T.ok("a noisier beat has a larger noise figure", LightBeats.rec(DAY0, head(800, 9, 4, ""), 0.05).noise > 5);
        T.near("uV follow the scale in use now", 1600, LightBeats.rec(DAY0, head(800, 0, 4, ""), 0.1).r, 50);
        T.ok("upside down is left out", LightBeats.rec(DAY0, head(-800, 1, 4, ""), 0.05) == null); T.ok("no beat tag", LightBeats.rec(DAY0, "<meta name=\"ecg-grade\" content=\"A\">", 0.05) == null);
        T.eq("place", "Ankle L", LightBeats.place("Table @ Ankle L")); T.eq("no place", "", LightBeats.place("Table"));
        ReadingsIndex.Item it = new ReadingsIndex.Item(); it.grade = "B"; it.rhythm = "Regular"; T.ok("ordinary B counts", LightBeats.takes(it)); it.tag = "After exercise"; T.ok("after exercise is out", !LightBeats.takes(it));
        it.tag = "Table"; it.kind = ReadingsIndex.LEAD; T.ok("lead run is out", !LightBeats.takes(it)); it.kind = ReadingsIndex.ORDINARY; it.labWhy = "rig"; T.ok("LabMark is out", !LightBeats.takes(it)); it.labWhy = ""; it.grade = "C"; T.ok("grade C is out", !LightBeats.takes(it));
        // ---- every beat
        List<LightBeats.Rec> rs = new ArrayList<>();
        for (int d = 0; d < 12; d++) { rs.add(rec(DAY0 + d * 86400L + 20 * 3600, 1000)); rs.add(rec(DAY0 + d * 86400L + 7 * 3600, 500)); }
        LightBeats.Rec odd = rec(DAY0 + 5, 700); odd.place = "Ankle L"; rs.add(odd);
        List<LightBeats.Rec> one = LightBeats.onePlace(rs, false); T.eq("one place, one lead", 24, one.size()); T.ok("oldest first", one.get(0).ts < one.get(1).ts);
        String j = LightBeats.everyJson(one, UTC, false); T.ok("everybeat JSON", json(j));
        T.ok("same shape", j.contains("\"head\":\"It looks like itself\"")); T.ok("half as tall", j.contains("\"headH\":\"Mornings, about half as tall\"")); T.ok("morning count", j.contains("\"am\":{\"n\":12,"));
        T.ok("under 20 readings: nothing, and says so", LightBeats.everyJson(one.subList(0, 19), UTC, false) == null && LightBeats.fewWords(19).contains("You have 19"));
        T.eq("few mornings: no claim", "The same beats by the clock", LightBeats.headHour(4, 500, 50, 1000)); T.eq("level", "About the same height all day", LightBeats.headHour(9, 960, 50, 1000));
        T.eq("a bit smaller", "The spike is smaller in the morning", LightBeats.headHour(9, 750, 50, 1000)); T.eq("taller", "The spike is taller in the morning", LightBeats.headHour(9, 1300, 50, 1000));
        List<LightBeats.Rec> mix = new ArrayList<>(one); for (int i = 0; i < mix.size(); i++) if (i % 2 == 0) { LightBeats.Rec m = rec(mix.get(i).ts, 900); Random q = new Random(i); for (int k = 0; k < m.g.length; k++) m.g[k] = 900 * g(-300 + 4 * k, 0, 11 + 40 * q.nextDouble()) - 400 * g(-300 + 4 * k, 200 + 20 * i, 60); mix.set(i, m); }
        T.ok("unlike shapes: no 'like itself'", !LightBeats.everyJson(mix, UTC, false).contains("It looks like itself"));
        // ---- one beat: a lead run read back to its delay
        long t0 = DAY0 + 50000; LightBeats.Shot base = run(t0, pull(t0, 200, 4, "@ Wrist", true), pull(t0 + 1, 260, 4, "@ Ankle L", true));
        T.ok("both places steady", base.wrist.steady() && base.ankle.steady()); T.near("ankle minus wrist comes back", 60, base.ankle.ms - base.wrist.ms, 6); T.near("wrist delay", 200, base.wrist.ms, 25);
        double up = 0, at = 0; for (int i = 10; i < 60; i++) if (base.wrist.w[i + 1] - base.wrist.w[i] > up) { up = base.wrist.w[i + 1] - base.wrist.w[i]; at = -95 + 10 * i; } T.ok("the averaged pulse is steepest just after the foot", at >= base.wrist.ms && at <= base.wrist.ms + 100);
        LightBeats.Shot wild = run(t0 + 100, pull(t0 + 100, 200, 4, "@ Wrist", true), pull(t0 + 101, 260, 60, "@ Ankle L", true)); T.ok("a spread over 30 ms is not steady", wild.ankle != null && !wild.ankle.steady());
        LightBeats.Shot dark = run(t0 + 200, pull(t0 + 200, 200, 4, "@ Wrist", false), null); T.ok("no pulse record: only the beat", dark.wrist == null && dark.beat.length() > 100);
        T.ok("the wrist strap must be at the wrist", run(t0 + 300, pull(t0 + 300, 200, 4, "@ Chest V1", true), null) == null);
        String b3 = LightBeats.oneJson(Arrays.asList(wild, base, dark), UTC, 0.05); T.ok("onebeat JSON", json(b3)); T.ok("the newest with both places is shown", b3.contains("\"head\":\"One beat, three places\"") && b3.contains("later at the ankle") && b3.contains("\"p\":1"));
        T.ok("range counts steady readings only", b3.substring(b3.indexOf("\"ankle\"")).contains("\"rn\":1")); T.ok("two steady wrists", b3.substring(b3.indexOf("\"wrist\"")).contains("\"rn\":2"));
        String b1 = LightBeats.oneJson(Arrays.asList(wild, dark), UTC, 0.05); T.ok("wrist only", b1.contains("One beat, chest to wrist") && b1.contains("\"ankle\":null"));
        String b0 = LightBeats.oneJson(Arrays.asList(dark), UTC, 0.05); T.ok("ECG only drops the pulse", json(b0) && b0.contains("\"wrist\":null") && b0.contains("\"unit\":\"bpm\"") && !b0.contains("green-light"));
        T.ok("nothing: null", LightBeats.oneJson(new ArrayList<LightBeats.Shot>(), UTC, 0.05) == null);
        // a pulse that seems to reach the ankle more than 10 ms before the wrist is a timing fault: its ankle is not drawn, not in the range, and counted in the sheet
        LightBeats.Shot sw = pair(base, 210, 199), tie = pair(base, 210, 200), good = pair(base, 210, 262); sw.ts = base.ts + 900;
        T.ok("11 ms early is a fault, 10 is not", LightBeats.tooEarly(sw) && !LightBeats.tooEarly(tie) && !LightBeats.tooEarly(good) && !LightBeats.tooEarly(wild) && !LightBeats.tooEarly(dark));
        String bs = LightBeats.oneJson(Arrays.asList(sw), UTC, 0.05); T.ok("alone: wrist only, and the sheet says why", json(bs) && bs.contains("One beat, chest to wrist") && bs.contains("\"ankle\":null") && !bs.contains("\"dn\"") && bs.contains("In 1 run the pulse seemed to reach the ankle more than 10 ms before the wrist. That points to a timing fault, so its ankle is not drawn"));
        String bg = LightBeats.oneJson(Arrays.asList(sw, sw, good, tie), UTC, 0.05); T.ok("an older sound run is shown before a newer faulty one", bg.contains("One beat, three places") && bg.contains("\"dl\":-10,\"dh\":52,\"dn\":2"));
        T.ok("the faulty ankles are out of the ankle's range, the wrists stay", bg.substring(bg.indexOf("\"ankle\"")).contains("\"rl\":200,\"rh\":262,\"rn\":2") && bg.substring(bg.indexOf("\"wrist\"")).contains("\"rn\":4") && bg.contains("In 2 runs the pulse"));
        T.ok("no fault, no such line", !b3.contains("timing fault"));
        // ---- cache
        File f = File.createTempFile("lb151", ".bin"); LightBeats.write(f, Arrays.asList(base, dark)); Map<String, LightBeats.Shot> m = LightBeats.read(f);
        T.ok("cache round trip", m.size() == 2 && LightBeats.oneJson(new ArrayList<>(m.values()), UTC, 0.05).equals(LightBeats.oneJson(Arrays.asList(base, dark), UTC, 0.05)));
        java.nio.file.Files.write(f.toPath(), new byte[] { 0, 0, 0, 1, 0, 0, 0, 9, 1 }); T.ok("a broken cache is an empty one", LightBeats.read(f).isEmpty()); f.delete();
        // ---- the pages and the words
        String all = "";
        for (String p : new String[] { "everybeat", "onebeat" }) {
            String h = T.text("app/src/main/assets/light/" + p + ".html"); all += h;
            T.ok(p + ": local only", !h.contains("http") && !h.contains("fetch(") && !h.contains("XMLHttp") && !h.contains("src=\"/")); T.ok(p + ": fed by window.MG, shared engine", h.contains("window.MG") && h.contains("src=\"x.js\"") && h.contains("src=\"glow.js\""));
            T.ok(p + ": no stored numbers (no long number list)", !java.util.regex.Pattern.compile("(-?[0-9.]+,){25}").matcher(h).find()); T.ok(p + ": under 30 KB", h.length() < 30000); T.ok(p + ": no long dash", h.indexOf('\u2014') < 0 && h.indexOf('\u2013') < 0);
        }
        String w = (all + j + b3 + b1 + b0).toLowerCase(Locale.UK);
        for (String no : new String[] { "artery", "stiff", "pressure", "stronger", "healthy", "normal range", "\u2014", "\u2013" }) T.ok("never says " + no, !w.contains(no));
        T.ok("the drawn way is named as drawn", b3.contains("Drawn, not measured")); T.ok("the cause is not known", j.contains("the cause is not known"));
        System.exit(T.done());
    }
}
