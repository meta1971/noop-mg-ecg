package com.noop.mgecg;

// FILE VERSION 0.148.0 (21 Dec 2026): (VERSION) renewed on purpose: the version check reads 0.148.0 / 273.
// FILE VERSION 0.153.0 (24 Dec 2026): (VERSION) the version checks read 0.153.0 / 279, renewed on purpose; un1520 takes the 0.153.0 edits out first.
// FILE VERSION 0.147.0 (19 Dec 2026): (FINALNIT9) renewed on purpose (REVIEW-CODE-2 NIT-9; diff read): 'R1: the effort WATCH text' now checks 'moved towards' on the shown line (British spelling) and the 0.145.0 words 'moved toward' only under the 0.147.0 strip (UpdateCheckTest.un147).
// FILE VERSION 0.147.0 (19 Dec 2026): (VERSION) renewed on purpose: the version check reads 0.147.0 / 272.
// FILE VERSION 0.147.0 (19 Dec 2026): (FIXM2) renewed on purpose (AUDIT-BODY M2, the settled trust rule replaces D1; diff read): the one-argument trustLevel / trustTag now mean 'no motion known' (the wrist counts as moving), so a lock lost 1-10 s reads level 1 'estimate' (D1: level 0, no words). Every other D1 check stands; the new rule is tested in Fix147CTest.
// FILE VERSION 0.147.0 (19 Dec 2026): (FIXM2) MERGE renewed on purpose (diff read): 'D1 the shown label and the numbers use it' now checks HealthActivity's Data-form calls (trustTag(d), liveTrustTag(d, s.ms), greyHr(d, live, ...)) on code lines, the D1 calls only in was-lines; + (FIXS4) the left-out footnote calls.
// FILE VERSION 0.147.0 (19 Dec 2026): (FIXS5) renewed on purpose (AUDIT-BODY S5; diff read): 'D1 info text' now checks LOCK_INFO = this copy's strap text (A 95 / 76 / 61 %, B 72 / 47 / 17 %, C 78 / 54 / 48 %); the texts themselves are pinned in Fix147CTest.
// FILE VERSION 0.146.1 (19 Dec 2026): (VERSION) renewed on purpose: the version check reads 0.146.1 / 271.
// FILE VERSION 0.146.0 (18 Dec 2026): (VERSION) renewed on purpose: the version check reads 0.146.0 / 270 (the 0.145.0 history line stays under the 0.146.0 one). No other check changed.
// FILE VERSION 0.145.0 (17 Dec 2026): NEW. The guards and checks of build 0.145.0 (versionCode 269), which supersedes the never-uploaded 0.144.0 and contains all of it. Synthetic data only.
// FILE VERSION 0.149.0 (21 Dec 2026): (VERSION) renewed on purpose: the version checks read 0.149.0 / 274.      // (after the earlier headers: an older suite checks its own header starts the file)
// FILE VERSION 0.150.0 (22 Dec 2026): (VERSION) renewed on purpose: the version checks read 0.150.0 / 275.      // (after the earlier headers: an older suite checks its own header starts the file)
// FILE VERSION 0.151.0 (23 Dec 2026): (VERSION) the version checks read 0.151.0 / 276, renewed on purpose; un151 takes the 0.151.0 edits out first.
// FILE VERSION 0.151.1 (23 Dec 2026): (VERSION) the version checks read 0.151.1 / 277, renewed on purpose; un1511 takes the 0.151.1 edits out first.
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.TimeZone;

/** 0.145.0: (1) un145 unit cases; (2) every touched file with the 0.145.0 edits taken out = the 0.144.0 tree byte for byte (SHA-256) and a deny-list on the 0.145.0 lines; (3) the version;
 *  (4) STILLDAY: StillGate's rules at their edges, MinuteAgg keeps pairs / breathing only from still, awake, locked minutes, stress v3's coverage and its words; (5) BURSTS: DayPulse on synthetic
 *  R26 bursts (pulse rate, RMSSD against the generated intervals, 30 clean beats, breathing, quality, the day window, words); (6) EFFORT: minuteLoad2 (= minuteLoad without lock data; locked-only
 *  heart rate; motion-only minutes zoned by band, from the day's own heart-rate minutes or the fixed zones; the split adds up), DayLoad and the grey ring; (7) COPYH: every strap scan / connect /
 *  bond call and entry in MainActivity and StrapLock is guarded by BuildConfig.COPY_H, those files' 0.145.0 lines are guards only, the H10 recorder (DayLogActivity) is untouched, build.gradle /
 *  workflow / icon of copy H, and the copy's folder suffix. */
public final class Build145Test {
    private Build145Test() {}

    static final String SRC = "app/src/main/java/com/noop/mgecg/";
    /** {file, SHA-256 of the 0.144.0 tree (never uploaded; 49b2ed3 + the 0.144.0 changes)}: the file with UpdateCheckTest.un145 applied must equal it. */
    static final String[][] BASE_0144 = {
        { "CopyB.java", "631e8557a36e3086aa53e72da7da52d46560d7ca5ed7eadf1124abbbe9f09c5f" },
        { "DayLog.java", "070a6a487445e597057258f6b42d584b190fc21d1165f9c4f42cb10c3e86994b" },
        { "DayLogActivity.java", "dd0bfc67bcba8cb1199b070672fa8aaf1c02352cda04866c990bc92d280edee2" },
        { "LeadLink.java", "a7d57f5b6b0ac275657ebf091325e3916d444d2d0264b77eecd6d32780687664" },
        { "NewLookActivity.java", "f280deb46f46894eb03b10db450240fac5d79e7d41973236f7560cd5aae3dda3" },
        { "TriGo.java", "b155ccf7ef0ca7b8ec6cf7256304d1998d4a1bc5adcd75089cee74178efa20b2" },
        { "DayBreath.java", "d9296fed5e78432ca2e14824a7e11fd90c58b8dc5875423ae261f673ce561ab2" },
        { "DayLoad.java", "8abee9afdd6325fc881c25269c4c3fbf96f9817563c5f3b1072a535438b05509" },
        { "Explain.java", "f0cd5c3a72efd01187061b6d48ea96cfe41f40b27159976cec18577507b4bda2" },
        { "HealthActivity.java", "ac9a3c424eab7b9201288d6e09fb754f8ece4c6d96986272249f5d2f96a851e4" },
        { "LaneRingLayout.java", "07a877c3bd2124eb1c6ac6a4d7d9f8de3c4afd43189c8da8554b0cedfafaca61" },
        { "MainActivity.java", "8a2c06f334b016131f8eeab53c69f4f3919610f024b5c384414313f8590f8e4a" },
        { "StrapLock.java", "0917e3b1b14671f955d920155d98dc0738ac33da6368a5cdbb011628269b646c" },
        { "StressV3.java", "fa4cd096729097c3dde64ed44ba62b505e83d8afaf594fbf524cb85c8b9f9ed4" },
        { "SleepStagerV3.java", "5816f8e18bd0923ac0c1f8a19746c07c54d75752a6dcd262d3a3279fd4499d63" },
        { "RhythmRule.java", "bc4b66bada0bddf06e088e9a79a82adc0232895636f521d2767323ec6978e7cd" },
        { "EcgR16Analyzer.java", "85def352d8278cc16d435827473b09e4d838d84a622a5fc48e61957cce857315" },
        { "TrendsScreen.java", "b10dab969e5020a2e99ee2dc63df0b6f77369131a378ec8fbe59bbf6e4393919" },
        { "TodayActivity.java", "878deeec3cbf5a80924953acbe1ca15f93a78d410780f12437a20fa1452701af" },
        { "TodayModel.java", "ea3736c2863e447256269513fbfcc0b050482cc9bd7e6d97e5e636cebc720f4c" },
        { "HealthModel.java", "fcf87c9f7bb9d7b82002af06e11c288fe4beb0c82a8f98f70cb00491e9a01251" },      // OVERNIGHT 6 (review145c NIT 2): the REM / DAILY files pinned too
        { "StageRingLayout.java", "737622c1295154ae6853b0dab58906110ce80d7dd703066e0bc69e346f43e703" },
    };
    static final String[] NEW_FILES = { "StillGate.java", "DayPulse.java", "SleepCpc.java", "NightCpc.java", "HrvSteady.java", "MotionSanity.java" };
    /** BLE / strap link files that hold no 0.145.0 line at all (MainActivity and StrapLock hold the COPY_H guards only, checked below). */
    static final String[] UNTOUCHED = { "Protocol.java", "H10Rec.java", "H10Control.java", "LeadPull.java", "DayLogService.java", "FollowerLink.java", "LabLink.java" };
    static final String[] DENY = { "Gatt", "writeCharacteristic", "execSQL", "insertWith", "delete(", "sendCommand", "Protocol.", "putBlob", ".update(", "putString(", "putInt(", "putLong(", "ReadingNotes.put", "LeadStore.put", "BluetoothAdapter", "FileOutputStream", "openFileOutput" };
    static final TimeZone UTC = TimeZone.getTimeZone("UTC");

    static String sha(String s) throws Exception { return UpdateCheckTest.sha(s.getBytes(StandardCharsets.UTF_8)); }

    /** The code of the 0.145.0 lines of a file (tagged lines and block lines; not the was-lines, not the headers), comments dropped. */
    static String tagged(String t) {
        StringBuilder b = new StringBuilder(); boolean in = false;
        for (String l : t.split("\n", -1)) {
            if (l.startsWith("// FILE VERSION 0.145.0")) continue;
            if (l.matches("\\s*// 0\\.145\\.0 [A-Z0-9]+ begin\\s*")) { in = true; continue; }
            if (l.matches("\\s*// 0\\.145\\.0 [A-Z0-9]+ end\\s*")) { in = false; continue; }
            if (l.matches(".*      // 0\\.145\\.0 [A-Z0-9]+ \\(was\\)$")) continue;
            if (in || l.contains("// 0.145.0 ")) { String c = l; int k = c.indexOf("      // 0.145.0 "); if (k >= 0) c = c.substring(0, k); b.append(c).append('\n'); }
        }
        return b.toString().replaceAll("(?m)^\\s*//.*$", "").replaceAll("(?m)^\\s*\\*.*$", "").replaceAll("(?m)^\\s*/\\*\\*.*$", "");
    }

    // ------------------------------------------------------------------ synthetic R18 seconds
    static void put32(byte[] f, int o, long v) { for (int i = 0; i < 4; i++) f[o + i] = (byte) (v >> (8 * i)); }
    static void putF(byte[] f, int o, float v) { put32(f, o, Float.floatToIntBits(v) & 0xffffffffL); }
    /** Still, awake (state 0), dyn_g 0.005, gate-ok, lock held, gravity (0, 0, -1), HR 65, one interval rr ms (0 = none). */
    static byte[] r18(long ts, int rr) {
        byte[] f = new byte[124]; f[8] = 47; f[9] = 18; put32(f, 15, ts); f[22] = 65;
        if (rr > 0) { f[23] = 1; f[24] = (byte) rr; f[25] = (byte) (rr >> 8); }
        f[108] = 20; putF(f, 41, 0.005f); putF(f, 45, 0f); putF(f, 49, 0f); putF(f, 53, -1f);
        f[73] = (byte) (-5000 & 255); f[74] = (byte) ((-5000 >> 8) & 255); f[78] = 12; f[80] = 12;
        return f;
    }
    /** A minute of seconds from t0 (one interval a second, 980-1020 ms). */
    static List<byte[]> minute(long t0) { List<byte[]> l = new ArrayList<>(); for (int i = 0; i < 60; i++) l.add(r18(t0 + i, 1000 + (i % 5 - 2) * 10)); return l; }
    static StressV3.Minute agg(List<byte[]> recs) { StressV3.MinuteAgg a = new StressV3.MinuteAgg(); for (byte[] f : recs) a.feed(f); List<StressV3.Minute> m = a.finish(); return m.isEmpty() ? null : m.get(m.size() - 1); }

    // ------------------------------------------------------------------ synthetic R26 bursts
    /** A burst of n records from ts0 (counter cnt): a pulse wave at 25 Hz with beats at the given times (s from ts0), amplitude amp counts, noise sd (counts), acc step acc g. */
    static List<byte[]> burst(long ts0, int n, double[] beatT, double amp, double sd, float acc, int cnt, long seed) {
        java.util.Random rnd = new java.util.Random(seed);
        int N = 25 * n; double[] v = new double[N];
        for (int i = 0; i < N; i++) {
            double t = i / 25.0, p = 0;
            for (double b : beatT) { double d = t - b; if (d < 0 || d > 1.5) continue; p += d < 0.12 ? d / 0.12 : Math.exp(-(d - 0.12) / 0.25); }
            v[i] = 200000 - amp * p + sd * rnd.nextGaussian();
        }
        List<byte[]> out = new ArrayList<>();
        for (int r = 0; r < n; r++) {
            byte[] f = new byte[88]; f[0] = (byte) 0xaa; f[1] = 1; f[2] = 0x50; f[8] = 47; f[9] = 26; f[10] = (byte) 0x80;
            put32(f, 11, 1000 + r); put32(f, 15, ts0 + r); f[21] = (byte) cnt;
            int x0 = (int) Math.round(v[25 * r]); put32(f, 23, x0 & 0xffffffffL);
            int prev = x0;
            for (int k = 1; k < 25; k++) { int x = (int) Math.round(v[25 * r + k]); int d = Math.max(-32768, Math.min(32767, x - prev)); f[27 + 2 * (k - 1)] = (byte) d; f[28 + 2 * (k - 1)] = (byte) (d >> 8); prev += d; }
            putF(f, 75, acc); f[79] = 0; f[80] = 9; f[82] = 1;
            out.add(f);
        }
        return out;
    }
    /** Beat times over [0.4, n - 0.6) s with intervals mean + a sin(2 pi f t) ms; the generated intervals into ibi. */
    static double[] beatTimes(int n, double mean, double a, double hz, List<Double> ibi) {
        List<Double> t = new ArrayList<>(); double x = 0.4; t.add(x);
        while (true) { double rr = mean + a * Math.sin(2 * Math.PI * hz * x); x += rr / 1000.0; if (x >= n - 0.6) break; t.add(x); ibi.add(rr); }
        double[] o = new double[t.size()]; for (int i = 0; i < o.length; i++) o[i] = t.get(i); return o;
    }

    public static void main(String[] args) throws Exception {
        T.suite("Build145Test");
        // ---- (1) un145
        T.eq("un145: a file without its edits is returned as it is", "a\nb\n", UpdateCheckTest.un145("a\nb\n"));
        T.eq("un145: drops a tagged line and a FILE VERSION 0.145.0 header", "a\nc\n", UpdateCheckTest.un145("a\nb  // 0.145.0 X\n// FILE VERSION 0.145.0 (x)\nc\n"));
        T.eq("un145: restores a was-line with its indent, drops its tagged replacement", "x\n    orig();      // 0.121.0: note\ny", UpdateCheckTest.un145("x\n    // was: orig();      // 0.121.0: note      // 0.145.0 EFFORT (was)\n    neu();      // 0.145.0 EFFORT\ny"));
        T.eq("un145: drops a begin .. end block", "a\nz", UpdateCheckTest.un145("a\n    // 0.145.0 BURSTS begin\n    int k;\n    // 0.145.0 BURSTS end\nz"));
        T.eq("un145: a 0.144.0 tag is left alone (un144 takes it after)", "a // 0.144.0 X", UpdateCheckTest.un145("a // 0.144.0 X"));
        T.eq("un144 takes the 0.145.0 edits out first", "a\nc", UpdateCheckTest.un144("a\nb      // 0.145.0 COPYH\nc"));

        // ---- (2) strip-back, new files, deny-list, untouched files
        for (String[] f : BASE_0144) T.eq(f[0] + " without the 0.145.0 edits = the 0.144.0 tree (SHA-256)", f[1], sha(UpdateCheckTest.un145(T.text(SRC + f[0]))));
        for (String[] f : BASE_0144) { String code = tagged(T.text(SRC + f[0])); T.ok(f[0] + ": carries 0.145.0 lines", !code.trim().isEmpty()); for (String bad : DENY) T.ok(f[0] + ": no 0.145.0 line holds '" + bad + "'", !code.contains(bad)); }
        for (String f : NEW_FILES) { String t = T.text(SRC + f); T.ok(f + ": new, with its FILE VERSION 0.145.0 header", t.contains("// FILE VERSION 0.145.0 (17 Dec 2026): (")); String code = t.replaceAll("(?m)^\\s*//.*$", ""); for (String bad : DENY) T.ok(f + ": holds no '" + bad + "'", !code.contains(bad)); }
        for (String f : UNTOUCHED) T.ok(f + ": no 0.145.0 line", !T.text(SRC + f).contains("0.145.0"));
        String man = T.text("app/src/main/AndroidManifest.xml");
        T.ok("AndroidManifest: no INTERNET permission, no 0.145.0 line (no new permission)", !man.contains("android.permission.INTERNET") && !man.contains("0.145.0"));
        T.ok("DayLoad reads the lock and dyn_g bytes of the stored record, read only (no table or column change)", T.text(SRC + "DayLoad.java").contains("SELECT ts, hr, steps, act, substr(rec, 109, 2), substr(rec, 42, 4) FROM r18") && !tagged(T.text(SRC + "DayLoad.java")).contains("CREATE") && !tagged(T.text(SRC + "DayLoad.java")).contains("ALTER"));
        T.ok("DayPulse reads r26 through DayLog.r26Rows (no new table, no write)", T.text(SRC + "DayPulse.java").contains("DayLog.r26Rows(c, from, to)") && !T.text(SRC + "DayPulse.java").contains("CREATE") && !T.text(SRC + "DayPulse.java").contains("INSERT"));

        // ---- (3) version
        String bg = T.text("app/build.gradle");
        // was: T.ok("version 0.145.0, code 269, four names", bg.contains("versionCode 269") && bg.contains("'0.145.0-pro'") && bg.contains("'0.145.0-pro-B'") && bg.contains("'0.145.0-pro-C'") && bg.contains("'0.145.0-pro-H'"));      // 0.146.0 VERSION (was)
        // was: T.ok("version 0.146.0, code 270, four names (0.146.0 VERSION: renewed on purpose; 0.146.0 contains all of 0.145.0)", bg.contains("versionCode 270") && bg.contains("'0.146.0-pro'") && bg.contains("'0.146.0-pro-B'") && bg.contains("'0.146.0-pro-C'") && bg.contains("'0.146.0-pro-H'"));      // 0.146.0 VERSION      // 0.146.1 VERSION (was)
        // was: T.ok("version 0.146.1, code 271, four names (0.146.0 VERSION: renewed on purpose; 0.146.0 contains all of 0.145.0)", bg.contains("versionCode 271") && bg.contains("'0.146.1-pro'") && bg.contains("'0.146.1-pro-B'") && bg.contains("'0.146.1-pro-C'") && bg.contains("'0.146.1-pro-H'"));      // 0.146.1 VERSION: renewed on purpose (0.146.1 / 271)      // 0.147.0 VERSION (was)
        // was: T.ok("version 0.147.0, code 272, four names (0.146.0 VERSION: renewed on purpose; 0.146.0 contains all of 0.145.0)", bg.contains("versionCode 272") && bg.contains("'0.147.0-pro'") && bg.contains("'0.147.0-pro-B'") && bg.contains("'0.147.0-pro-C'") && bg.contains("'0.147.0-pro-H'"));      // 0.147.0 VERSION: renewed on purpose (0.147.0 / 272)      // 0.148.0 VERSION (was)
        // was: T.ok("version 0.148.0, code 273, four names (0.146.0 VERSION: renewed on purpose; 0.146.0 contains all of 0.145.0)", bg.contains("versionCode 273") && bg.contains("'0.148.0-pro'") && bg.contains("'0.148.0-pro-B'") && bg.contains("'0.148.0-pro-C'") && bg.contains("'0.148.0-pro-H'"));      // 0.148.0 VERSION: renewed on purpose (0.148.0 / 273)      // 0.149.0 VERSION (was)
        // was: T.ok("version 0.149.0, code 274, four names (0.146.0 VERSION: renewed on purpose; 0.146.0 contains all of 0.145.0)", bg.contains("versionCode 274") && bg.contains("'0.149.0-pro'") && bg.contains("'0.149.0-pro-B'") && bg.contains("'0.149.0-pro-C'") && bg.contains("'0.149.0-pro-H'"));      // 0.149.0 VERSION: renewed on purpose (0.149.0 / 274)      // 0.150.0 VERSION (was)
        // was: T.ok("version 0.150.0, code 275, four names (0.146.0 VERSION: renewed on purpose; 0.146.0 contains all of 0.145.0)", bg.contains("versionCode 275") && bg.contains("'0.150.0-pro'") && bg.contains("'0.150.0-pro-B'") && bg.contains("'0.150.0-pro-C'") && bg.contains("'0.150.0-pro-H'"));      // 0.150.0 VERSION: renewed on purpose (0.150.0 / 275)      // 0.151.0 VERSION (was)
        // was: T.ok("version 0.151.0, code 276, four names (0.146.0 VERSION: renewed on purpose; 0.146.0 contains all of 0.145.0)", bg.contains("versionCode 276") && bg.contains("'0.151.0-pro'") && bg.contains("'0.151.0-pro-B'") && bg.contains("'0.151.0-pro-C'") && bg.contains("'0.151.0-pro-H'"));      // 0.150.0 VERSION: renewed on purpose (0.150.0 / 275)      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION (was)
        // was: T.ok("version 0.151.1, code 277, four names (0.146.0 VERSION: renewed on purpose; 0.146.0 contains all of 0.145.0)", bg.contains("versionCode 277") && bg.contains("'0.151.1-pro'") && bg.contains("'0.151.1-pro-B'") && bg.contains("'0.151.1-pro-C'") && bg.contains("'0.151.1-pro-H'"));      // 0.150.0 VERSION: renewed on purpose (0.150.0 / 275)      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION: renewed on purpose      // 0.153.0 VERSION (was)
        T.ok("version 0.153.1, code 280, four names (0.146.0 VERSION: renewed on purpose; 0.146.0 contains all of 0.145.0)", bg.contains("versionCode 280") && bg.contains("'0.153.1-pro'") && bg.contains("'0.153.1-pro-B'") && bg.contains("'0.153.1-pro-C'") && bg.contains("'0.153.1-pro-H'"));      // 0.150.0 VERSION: renewed on purpose (0.150.0 / 275)      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION: renewed on purpose      // 0.153.0 VERSION: renewed on purpose      // 0.153.1 VERSION: renewed on purpose
        T.ok("history: the 0.145.0 line first, the 0.144.0 line under it", bg.indexOf("\n// 0.145.0 (versionCode 269): ") > 0 && bg.indexOf("// 0.145.0 (versionCode 269): ") < bg.indexOf("// 0.144.0 (versionCode 268): "));
        String hl = bg.substring(bg.indexOf("// 0.145.0 (versionCode 269): "), bg.indexOf('\n', bg.indexOf("// 0.145.0 (versionCode 269): ")));
        for (String w : new String[] { "Do items 1-3 in the build", "Maybe an idea to make an Apk just for the H10", "Look deeper on all fronts", "supersedes", "never-uploaded 0.144.0", "STILLDAY", "BURSTS", "EFFORT", "COPYH", "FREEZE", "KNOWN RISKS" })
            T.ok("history line names '" + w + "'", hl.contains(w));

        // ---- (4) STILLDAY
        T.eq("StillGate: R5 needs 48 of 60 seconds locked, R1 54, R3 48", "48/54/48", StillGate.need(StillGate.LOCK_SHARE, 60) + "/" + StillGate.need(StillGate.STILL_SHARE, 60) + "/" + StillGate.need(StillGate.AWAKE_SHARE, 60));
        T.ok("StillGate shares DayBreath's limits", StillGate.DYN_MAX_G == DayBreath.DYN_MAX_G && StillGate.STILL_SHARE == DayBreath.STILL_SHARE && StillGate.AWAKE_SHARE == DayBreath.AWAKE_SHARE && StillGate.ANGLE_MAX_DEG == DayBreath.ANGLE_MAX_DEG);
        long T0 = 1_797_400_020L / 60L * 60L;
        { StillGate.Win w = new StillGate.Win(60); w.reset(T0); for (byte[] f : minute(T0)) w.add(f); T.ok("StillGate: a still, awake, locked minute passes", w.still()); }
        { List<byte[]> l = minute(T0); for (int i = 0; i < 12; i++) { l.get(i)[108] = (byte) 0x80; l.get(i)[109] = (byte) 0x80; } StillGate.Win w = new StillGate.Win(60); w.reset(T0); for (byte[] f : l) w.add(f); T.ok("StillGate: 12 seconds lock lost (48 held) passes", w.still()); }
        { List<byte[]> l = minute(T0); for (int i = 0; i < 13; i++) l.get(i)[109] = (byte) 0x80; StillGate.Win w = new StillGate.Win(60); w.reset(T0); for (byte[] f : l) w.add(f); T.ok("StillGate: 13 seconds byte 109 = 0x80 (47 held) fails R5", !w.still() && !w.r5() && w.r1() && w.r2() && w.r3()); }
        { List<byte[]> l = minute(T0); for (int i = 0; i < 7; i++) l.get(i)[63] = 1; StillGate.Win w = new StillGate.Win(60); w.reset(T0); for (byte[] f : l) w.add(f); T.ok("StillGate: 7 walking seconds (53 of 60) fail R1", !w.still() && !w.r1()); }
        { List<byte[]> l = minute(T0); for (int i = 0; i < 13; i++) l.get(i)[81] = 0x20; StillGate.Win w = new StillGate.Win(60); w.reset(T0); for (byte[] f : l) w.add(f); T.ok("StillGate: 13 asleep seconds (47 awake) fail R3", !w.still() && !w.r3()); }
        { List<byte[]> l = minute(T0); for (int i = 0; i < 31; i++) putF(l.get(i), 41, 0.0151f); StillGate.Win w = new StillGate.Win(60); w.reset(T0); for (byte[] f : l) w.add(f); T.ok("StillGate: median dyn_g 0.0151 g fails R2", !w.still() && !w.r2()); }
        { List<byte[]> l = minute(T0); for (int i = 0; i < 31; i++) putF(l.get(i), 41, 0.015f); StillGate.Win w = new StillGate.Win(60); w.reset(T0); for (byte[] f : l) w.add(f); T.ok("StillGate: median dyn_g 0.015 g passes R2", w.r2()); }
        { List<byte[]> l = minute(T0); double a = Math.toRadians(11); for (int i = 30; i < 60; i++) { putF(l.get(i), 45, (float) Math.sin(a)); putF(l.get(i), 53, (float) -Math.cos(a)); } StillGate.Win w = new StillGate.Win(60); w.reset(T0); for (byte[] f : l) w.add(f); T.ok("StillGate: the wrist turned 11 degrees fails R4", !w.still() && !w.r4()); }
        { List<byte[]> l = minute(T0).subList(0, 50); StillGate.Win w = new StillGate.Win(60); w.reset(T0); for (byte[] f : l) w.add(f); T.ok("StillGate: 50 of 60 records: missing seconds count against (R1 fails)", !w.still()); }
        T.ok("lockLost: byte 109 or byte 108 = 0x80", StillGate.lockLost(lost(r18(T0, 0), 109)) && StillGate.lockLost(lost(r18(T0, 0), 108)) && !StillGate.lockLost(r18(T0, 0)));
        T.eq("StressV3.MIN_RULE = 2 (stress_min rebuilt once with the still-minute rule)", 2, StressV3.MIN_RULE);
        T.eq("dayval tweaks: STILL_PAIRS 40, DAY_HRV_MIN_PAIRS 180; HRV_MIN_PAIRS (120) and the night's NightHrvCheck.HRV_MIN_PAIRS (150) untouched", "40/180/120/150", StressV3.STILL_PAIRS + "/" + StressV3.DAY_HRV_MIN_PAIRS + "/" + StressV3.HRV_MIN_PAIRS + "/" + NightHrvCheck.HRV_MIN_PAIRS);
        T.ok("day HRV window: only minutes with STILL_PAIRS or more pairs, DAY_HRV_MIN_PAIRS in all", T.text(SRC + "StressV3.java").contains("p.pairs < STILL_PAIRS || Float.isNaN(p.dMed)) continue;") && T.text(SRC + "StressV3.java").contains("if (pairs < DAY_HRV_MIN_PAIRS) continue;"));
        StressV3.Minute ms0 = agg(minute(T0));
        T.ok("MinuteAgg: a still, locked minute keeps its pairs (" + ms0.pairs + ")", ms0.pairs >= 50 && !Float.isNaN(ms0.dMed));
        { List<byte[]> l = minute(T0); for (byte[] f : l) putF(f, 41, 0.03f); StressV3.Minute m = agg(l); T.ok("MinuteAgg: wrist moving (0.03 g) -> no pairs, no breathing; heart rate kept", m.pairs == 0 && Float.isNaN(m.dMed) && Float.isNaN(m.br) && !Float.isNaN(m.hr)); }
        { List<byte[]> l = minute(T0); for (int i = 0; i < 20; i++) l.get(i)[109] = (byte) 0x80; StressV3.Minute m = agg(l); T.ok("MinuteAgg: pulse lock lost in 20 s (byte 109) -> no pairs", m.pairs == 0); }
        { List<byte[]> l = minute(T0); for (int i = 0; i < 10; i++) l.get(i)[63] = 1; StressV3.Minute m = agg(l); T.ok("MinuteAgg: 10 walking seconds -> no pairs; steps / hr / mot as before", m.pairs == 0 && m.sec == 60); }
        // stress coverage on scored minutes
        long day0 = 1_797_379_200L, ds = day0 + 4 * 3600L;      // a UTC midnight, local 04:00
        List<StressV3.Minute> mins = new ArrayList<>();
        for (int i = 0; i < 180; i++) { StressV3.Minute m = new StressV3.Minute(); m.t = ds + 60L * i; m.sec = 60; m.hrN = 55; m.steps = 0; m.hr = 70f; m.mot = 0f; m.awake = true; if (i >= 70 && i < 82) { m.pairs = 40; m.dMed = 20f; } if (i >= 90 && i < 96) m.br = 14f; if (i >= 100 && i < 105) m.pairs = 10; mins.add(m); }
        StressV3.Result sr = StressV3.score(mins, ds, ds + 180 * 60L, 55.0, UTC, null);
        T.eq("stress: still minutes today = minutes with 40 or more kept pairs (12; 10-pair minutes and the waking hour left out)", 12, sr.stillMin);
        T.eq("stress: breathing minutes today", 6, sr.brTodayN);
        T.ok("stress: HRV line, 12 still minutes: based on them (" + StressV3.hrvLine(sr) + ")", StressV3.hrvLine(sr).startsWith("based on 12 still minutes today: HRV worked out in "));
        T.eq("stress: breathing line with 6 still minutes (review 145 F5: 'not checked')", "14.0 a minute (not checked), based on 6 still minutes today (usual not known)", StressV3.brLine(sr));
        sr.stillMin = 8; sr.hrvMin = 0;
        T.eq("stress: HRV line, 8 still minutes: no day reading (review 145 NIT 6 words)", "HRV points in 0 min, from 8 still minutes today (10 needed for a day reading)", StressV3.hrvLine(sr));
        sr.brTodayN = 4; sr.brToday = Double.NaN;
        T.eq("stress: breathing line, 4 minutes: too few", "too few still minutes today (4; needs 5) (usual not known)", StressV3.brLine(sr));
        T.eq("basedOn: one minute", "based on 1 still minute today", StillGate.basedOn(1, 1));
        T.ok("stress page rows read the coverage lines", T.text(SRC + "HealthActivity.java").contains("kv(c, \"HRV part (still minutes only)\", StressV3.hrvLine(v));") && T.text(SRC + "HealthActivity.java").contains("StressV3.brLine(v)"));

        // ---- (5) BURSTS
        List<Double> ibi = new ArrayList<>();
        double[] bt = beatTimes(40, 1000, 40, 0.25, ibi);
        double ss = 0; int nd = 0; for (int i = 1; i < ibi.size(); i++) { double d = ibi.get(i) - ibi.get(i - 1); ss += d * d; nd++; }
        double trueRmssd = Math.sqrt(ss / nd);
        DayPulse.Snap sp = DayPulse.of(burst(T0, 40, bt, 3000, 20, 0.002f, 7, 1), true);      // asleep: RMSSD shown (dayval tweak)
        DayPulse.Snap spAwake = DayPulse.of(burst(T0, 40, bt, 3000, 20, 0.002f, 7, 1));
        T.ok("burst awake (dayval tweak): no RMSSD shown, the same value kept apart, pulse rate shown", Double.isNaN(spAwake.rmssd) && spAwake.rmssdAll == sp.rmssd && !spAwake.asleep && spAwake.hr == sp.hr);
        T.ok("burst: decoded (" + sp.beats + " beats, " + sp.clean + " clean, quality " + sp.quality + ")", sp != null && sp.records == 40 && sp.clean >= 30 && sp.quality >= DayPulse.QUALITY_MIN && sp.usable());
        T.near("burst: pulse rate 60 bpm", 60.0, sp.hr, 1.5);
        T.near("burst: RMSSD against the generated intervals (" + String.format(java.util.Locale.UK, "%.1f", trueRmssd) + " ms; found " + String.format(java.util.Locale.UK, "%.1f", sp.rmssd) + ")", trueRmssd, sp.rmssd, 8.0);
        T.ok("burst: breathing 15 a minute (or none: the fusion needs all three within 2) (" + sp.br + ")", Double.isNaN(sp.br) || Math.abs(sp.br - 15.0) <= 1.5);
        DayPulse.Snap s20 = DayPulse.of(burst(T0, 20, beatTimes(20, 1000, 40, 0.25, new ArrayList<Double>()), 3000, 20, 0.002f, 7, 2));
        T.ok("burst of 20 s: under 30 clean beats -> no RMSSD, pulse rate kept (" + s20.clean + ")", s20.clean < DayPulse.CLEAN_MIN_BEATS && Double.isNaN(s20.rmssdAll) && !Double.isNaN(s20.hr));
        DayPulse.Snap smv = DayPulse.of(burst(T0, 40, bt, 3000, 20, 0.2f, 7, 3));
        T.ok("burst while moving (acc step 0.2 g every second): quality under 50, not usable (" + smv.quality + ")", smv.quality < DayPulse.QUALITY_MIN && !smv.usable());
        DayPulse.Snap snz = DayPulse.of(burst(T0, 40, bt, 300, 2500, 0.002f, 7, 4));
        T.ok("burst of noise (sd 8 x the pulse): no RMSSD (" + snz.clean + " clean, quality " + snz.quality + ")", Double.isNaN(snz.rmssdAll) || snz.quality < DayPulse.QUALITY_MIN);
        // clean intervals: a missed beat falls out
        List<PulseWave.Beat> ok = new ArrayList<>(); double tt = 0; for (int i = 0; i < 40; i++) { PulseWave.Beat b = new PulseWave.Beat(); b.t = tt; b.ok = true; ok.add(b); tt += i == 20 ? 2.0 : 1.0; }
        double[][] cl = DayPulse.clean(ok);
        T.eq("clean: a 2-s gap (missed beat) drops out of 39 intervals", 38, cl[0].length);
        T.eq("clean: beats touching a clean interval", 40, DayPulse.cleanBeats(cl));
        T.near("rmssd: the pairs sharing a beat (36, none across the gap)", 36.0, DayPulse.rmssd(cl)[1], 0.0);
        List<byte[]> rows = new ArrayList<>(); rows.addAll(burst(T0, 40, bt, 3000, 20, 0.002f, 7, 5)); rows.addAll(burst(T0 + 1200, 40, bt, 3000, 20, 0.002f, 8, 6)); rows.addAll(burst(T0 + 2400, 40, bt, 3000, 20, 0.2f, 9, 7));
        List<DayPulse.Snap> dl = DayPulse.day(rows, T0, T0 + 2400);
        T.eq("day: bursts starting in [from, to)", 2, dl.size());
        List<DayPulse.Snap> d3 = DayPulse.day(rows, T0, T0 + 3600);
        T.ok("line awake: counts and middle values, no RMSSD (" + DayPulse.line(d3) + ")", DayPulse.line(d3).matches("3 snapshots today, 2 usable: pulse (59|60|61).*\\(middle values\\)") && !DayPulse.line(d3).contains("RMSSD"));
        T.ok("row: a usable awake burst: pulse, breathing, quality, no RMSSD (" + DayPulse.row(d3.get(0), UTC) + ")", DayPulse.row(d3.get(0), UTC).matches("\\d\\d:\\d\\d  pulse (59|60|61)( \u00b7 breathing \\d+)? \u00b7 quality \\d+"));
        T.eq("row: a burst that is not usable is not listed (dayval tweak)", null, DayPulse.row(d3.get(2), UTC));
        List<DayPulse.Snap> dsl = DayPulse.day(rows, T0, T0 + 3600, new DayPulse.States() { @Override public int[] of(long a, long b) { int[] o = new int[(int) (b - a)]; java.util.Arrays.fill(o, 2); return o; } });
        T.ok("asleep bursts (state 2): RMSSD shown in the row and the line (" + DayPulse.line(dsl) + ")", dsl.get(0).asleep && DayPulse.row(dsl.get(0), UTC).contains(" ms (asleep)") && DayPulse.line(dsl).contains(" ms asleep"));
        T.ok("asleep(): half or more of the seconds in state 2 / 3", DayPulse.asleep(new int[] { 2, 0 }) && DayPulse.asleep(new int[] { 3, 3, 0 }) && !DayPulse.asleep(new int[] { 2, 0, 0 }) && !DayPulse.asleep(new int[0]) && !DayPulse.asleep(null));
        T.eq("line: none", null, DayPulse.line(new ArrayList<DayPulse.Snap>()));
        T.ok("Today page: the card under HEART RATE NOW, today's window", T.text(SRC + "HealthActivity.java").contains("DayPulse.add(this, col, day.dayStart, day.newestTs + 1);"));

        // ---- (6) EFFORT
        int MX = 167; long e0 = 1_797_400_000L / 60L * 60L; int N = 120 * 60;
        long[] ts = new long[N]; int[] hr = new int[N], st = new int[N], ac = new int[N]; boolean[] lo = new boolean[N]; float[] dy = new float[N];
        java.util.Random rr = new java.util.Random(9); int ctr = 500;
        for (int i = 0; i < N; i++) { ts[i] = e0 + i; hr[i] = 60 + rr.nextInt(100); if (rr.nextInt(3) == 0) ctr++; st[i] = ctr; ac[i] = rr.nextInt(10) == 0 ? 1 : 0; dy[i] = 0.01f * rr.nextInt(10); }
        TodayModel.MinuteLoad a1 = TodayModel.minuteLoad(ts, hr, st, ac, N, e0, e0 + N - 1, MX), a2 = TodayModel.minuteLoad2(ts, hr, st, ac, null, dy, N, e0, e0 + N - 1, MX);
        T.ok("minuteLoad2 without lock data = minuteLoad (zones, load, load by hour, minutes, steps)", java.util.Arrays.equals(a1.zoneMin, a2.zoneMin) && a1.trimp == a2.trimp && java.util.Arrays.equals(a1.trimpHour, a2.trimpHour) && java.util.Arrays.equals(a1.zoneByMin, a2.zoneByMin)
                && java.util.Arrays.equals(a1.walkByMin, a2.walkByMin) && a1.steps == a2.steps && a1.stepsRaw == a2.stepsRaw && a1.walkMin == a2.walkMin && a1.walkCorrectedMin == a2.walkCorrectedMin && a2.motionMin == 0);
        // 30 still minutes locked at 110 bpm (zone 2), then 10 still minutes with the lock lost and the byte held at 150
        int n2 = 40 * 60; long[] t2 = new long[n2]; int[] h2 = new int[n2], s2 = new int[n2], c2 = new int[n2]; boolean[] l2 = new boolean[n2]; float[] d2 = new float[n2];
        for (int i = 0; i < n2; i++) { t2[i] = e0 + i; s2[i] = 100; d2[i] = 0.005f; boolean lost = i >= 30 * 60; h2[i] = lost ? 150 : 110; l2[i] = lost; }
        TodayModel.MinuteLoad b2 = TodayModel.minuteLoad2(t2, h2, s2, c2, l2, d2, n2, e0, e0 + n2 - 1, MX);
        T.eq("effort: 30 heart-rate minutes, 10 motion only", "30/10", b2.hrMin + "/" + b2.motionMin);
        T.eq("effort: the held 150 bpm is not used: motion-only still minutes take the still load shrunk toward MB_LOAD (30 minutes at zone 2 + 30 x 0 -> 1.0), none in zone 5 (OVERNIGHT 1)", "1.0/0/10.0", b2.calLoad[TodayModel.MB_STILL] + "/" + b2.zoneMin[5] + "/" + b2.trimpMotion);
        T.ok("effort: the split adds up (load = heart rate + motion; load by hour sums to it)", b2.trimp == b2.trimpHr + b2.trimpMotion && Math.abs(sum(b2.trimpHour) - b2.trimp) < 1e-9 && b2.trimp == 70.0);
        T.ok("effort: motion-only minutes marked", b2.motionByMin[35] && !b2.motionByMin[5] && b2.zoneByMin[35] == 1);
        // fixed zones when the day has no heart-rate minutes of the band: walking 1, running 3, arm work 1, still 0
        int n3 = 4 * 60; long[] t3 = new long[n3]; int[] h3 = new int[n3], s3 = new int[n3], c3 = new int[n3]; boolean[] l3 = new boolean[n3]; float[] d3a = new float[n3];
        for (int i = 0; i < n3; i++) { int m = i / 60; t3[i] = e0 + i; h3[i] = 140; l3[i] = true; s3[i] = 1000 + (m == 0 ? 2 * i : 120); c3[i] = m == 1 ? 2 : 0; d3a[i] = m == 2 ? 0.08f : 0.005f; }
        TodayModel.MinuteLoad b3 = TodayModel.minuteLoad2(t3, h3, s3, c3, l3, d3a, n3, e0, e0 + n3 - 1, MX);
        T.eq("effort: lock lost all along: walking / running / arm work / still minutes at the chest-strap loads 0.12 / 3 / 0.01 / 0 (zones rounded 0 / 3 / 0 / 0)", "0/3/0/0", b3.zoneByMin[0] + "/" + b3.zoneByMin[1] + "/" + b3.zoneByMin[2] + "/" + b3.zoneByMin[3]);
        T.near("effort: their load 0.12 + 3 + 0.01 + 0", 3.13, b3.trimpMotion, 1e-9);
        T.ok("effort: MB_LOAD = the H10 work-day means (still 0, light 0, arm work 0.01, walking 0.12; running 3)", java.util.Arrays.equals(TodayModel.MB_LOAD, new double[] { 0.0, 0.0, 0.01, 0.12, 3.0 }));
        T.eq("effort: their bands", "1/1/1/1", b3.motionBandMin[TodayModel.MB_WALK] + "/" + b3.motionBandMin[TodayModel.MB_RUN] + "/" + b3.motionBandMin[TodayModel.MB_WORK] + "/" + b3.motionBandMin[TodayModel.MB_STILL]);
        // a minute with 25 locked seconds at 90 bpm and 35 lost at 160: zoned from the locked ones (zone 1)
        int n4 = 60; long[] t4 = new long[n4]; int[] h4 = new int[n4], s4 = new int[n4], c4 = new int[n4]; boolean[] l4 = new boolean[n4]; float[] d4 = new float[n4];
        for (int i = 0; i < n4; i++) { t4[i] = e0 + i; boolean lost = i >= 25; h4[i] = lost ? 160 : 90; l4[i] = lost; d4[i] = 0.005f; }
        TodayModel.MinuteLoad b4 = TodayModel.minuteLoad2(t4, h4, s4, c4, l4, d4, n4, e0, e0 + 59, MX);
        T.eq("effort: a minute zoned from its 25 locked seconds only (90 bpm, zone 1; minuteLoad read 160, zone 5)", "1/1/5", b4.hrMin + "/" + b4.zoneByMin[0] + "/" + TodayModel.minuteLoad(t4, h4, s4, c4, n4, e0, e0 + 59, MX).zoneByMin[0]);
        // dayval tweak: lock-lost seconds never feed the heart-rate zones (held byte 22 at 160 bpm)
        { int n6 = 120; long[] t6 = new long[n6]; int[] h6 = new int[n6], s6 = new int[n6], c6 = new int[n6]; boolean[] l6 = new boolean[n6]; float[] d6 = new float[n6];
          for (int i = 0; i < n6; i++) { t6[i] = e0 + i; int q = i % 60; boolean lost = i < 60 ? q >= 20 : q >= 19; l6[i] = lost; h6[i] = lost ? 160 : 70; d6[i] = 0.005f; }
          TodayModel.MinuteLoad b6 = TodayModel.minuteLoad2(t6, h6, s6, c6, l6, d6, n6, e0, e0 + 119, MX);
          T.ok("effort: 20 locked s at 70 + 40 lost at a held 160 -> a heart-rate minute in zone 0; 19 locked -> motion only at the still load 0; no zone 5 anywhere (dayval tweak)",
                b6.hrMin == 1 && b6.motionMin == 1 && b6.zoneByMin[0] == 0 && b6.zoneByMin[1] == 0 && b6.zoneMin[5] == 0 && b6.trimp == 0.0 && b6.motionByMin[1] && !b6.motionByMin[0]); }
        // OVERNIGHT 1 (smoke145): the band load is shrunk toward MB_LOAD with 30 minutes of weight
        for (int nh : new int[] { 10, 300 }) {
            int nsec = (nh + 5) * 60; long[] t7 = new long[nsec]; int[] h7 = new int[nsec], s7 = new int[nsec], c7 = new int[nsec]; boolean[] l7 = new boolean[nsec]; float[] d7 = new float[nsec];
            for (int i = 0; i < nsec; i++) { int mm = i / 60; t7[i] = e0 + i; d7[i] = 0.08f; boolean lost = mm >= nh; l7[i] = lost; h7[i] = lost ? 150 : (mm % 5 == 0 ? 90 : 70); }
            TodayModel.MinuteLoad b7 = TodayModel.minuteLoad2(t7, h7, s7, c7, l7, d7, nsec, e0, e0 + nsec - 1, MX);
            double mean = 0.2, want = (mean * nh + 30 * TodayModel.MB_LOAD[TodayModel.MB_WORK]) / (nh + 30);
            T.near("effort: " + nh + " locked arm-work minutes at a mean zone 0.2 -> band load " + String.format(java.util.Locale.UK, "%.4f", want) + (nh == 10 ? " (near MB_LOAD 0.01)" : " (near the band mean 0.2)"), want, b7.calLoad[TodayModel.MB_WORK], 1e-9);
            T.ok("effort: the 5 motion-only minutes use it, never the held 150 bpm", b7.motionMin == 5 && Math.abs(b7.trimpMotion - 5 * want) < 1e-9 && b7.zoneMin[5] == 0);
        }
        T.ok("effort: no band with no heart-rate minute moves from MB_LOAD; CAL_PRIOR_MIN 30", b3.calLoad[TodayModel.MB_RUN] == TodayModel.MB_LOAD[TodayModel.MB_RUN] && TodayModel.CAL_PRIOR_MIN == 30.0);
        // 19 records: not counted
        TodayModel.MinuteLoad b5 = TodayModel.minuteLoad2(java.util.Arrays.copyOf(t4, 19), java.util.Arrays.copyOf(h4, 19), java.util.Arrays.copyOf(s4, 19), java.util.Arrays.copyOf(c4, 19), java.util.Arrays.copyOf(l4, 19), java.util.Arrays.copyOf(d4, 19), 19, e0, e0 + 59, MX);
        T.eq("effort: a minute of 19 records counts neither way", "0/0", b5.hrMin + "/" + b5.motionMin);
        T.eq("motionBand: 100 steps = walking, 30 s class 2 = running, half moving = arm work, 15 % = light, else still", "3/4/2/1/0", TodayModel.motionBand(100, 0, 0, 0, 60) + "/" + TodayModel.motionBand(0, 0, 30, 0, 60) + "/" + TodayModel.motionBand(0, 0, 0, 30, 60) + "/" + TodayModel.motionBand(0, 0, 0, 9, 60) + "/" + TodayModel.motionBand(0, 29, 0, 8, 60));
        T.eq("DayLoad.EFFORT_RULE = 2 (stored days worked out again once)", 2, DayLoad.EFFORT_RULE);
        DayLoad.Row dr = DayLoad.compute(e0, e0 + n2, 0L, t2, h2, s2, c2, l2, d2, n2, MX);
        T.ok("DayLoad.compute with the lock = minuteLoad2 (load " + dr.trimp + ")", dr.trimp == b2.trimp && java.util.Arrays.equals(dr.zoneMin, b2.zoneMin) && dr.effortRule == 2);
        T.ok("DayLoad.compute without the lock = minuteLoad (the old signature)", DayLoad.compute(e0, e0 + n2, 0L, t2, h2, s2, c2, n2, MX).trimp == TodayModel.minuteLoad(t2, h2, s2, c2, n2, e0, e0 + n2 - 1, MX).trimp);
        T.ok("DayLoad.lockBytesLost: 108 or 109 = 0x80", DayLoad.lockBytesLost((byte) 0x80, (byte) 0) && DayLoad.lockBytesLost((byte) 20, (byte) 0x80) && !DayLoad.lockBytesLost((byte) 20, (byte) 0));
        byte[] x6 = new byte[6]; int fb = Float.floatToIntBits(0.0123f); x6[2] = (byte) fb; x6[3] = (byte) (fb >> 8); x6[4] = (byte) (fb >> 16); x6[5] = (byte) (fb >> 24);
        byte[] xn = new byte[6]; xn[4] = (byte) 0xC0; xn[5] = (byte) 0x7F;
        T.ok("DayLoad.dynOf: the f32, NaN for the missing mark", DayLoad.dynOf(x6) == 0.0123f && Float.isNaN(DayLoad.dynOf(xn)));
        TodayModel.Day day = new TodayModel.Day(); day.dayStart = e0; day.newestTs = e0 + n2; day.maxHr = MX; day.zoneByMin = b2.zoneByMin; day.walkByMin = b2.walkByMin; day.motionByMin = b2.motionByMin; day.trimp = b2.trimp; day.effort = TodayModel.effortOf(b2.trimp); day.motionMin = b2.motionMin;
        LaneRingLayout.Model em = LaneRingLayout.effort(day, UTC);
        int grey = 0, col = 0; for (LaneRingLayout.Blk k : em.blocks) { if (k.col == LaneRingLayout.MOTION_GREY) grey++; else col++; }
        T.ok("Effort ring: the motion-only block is grey, the heart-rate block keeps its lane colour (" + grey + " / " + col + ")", grey == 1 && col == 1);
        T.ok("Effort ring: the legend counts the motion-only minutes and those drawn grey (review 145 F3)", em.legend.contains("Grey: 10 min counted from movement only (pulse lock lost), 10 of them at zone 1 or more (grey). ") && em.desc.endsWith("10 minutes from movement only."));
        { TodayModel.Day d0 = new TodayModel.Day(); d0.dayStart = e0; d0.newestTs = e0 + n3; d0.maxHr = MX; d0.zoneByMin = b3.zoneByMin; d0.walkByMin = b3.walkByMin; d0.motionByMin = b3.motionByMin; d0.trimp = b3.trimp; d0.effort = TodayModel.effortOf(b3.trimp); d0.motionMin = b3.motionMin;
          T.ok("Effort ring: 4 motion-only minutes, 1 of them drawn (running, zone 3)", LaneRingLayout.effort(d0, UTC).legend.contains("Grey: 4 min counted from movement only (pulse lock lost), 1 of them at zone 1 or more (grey). ")); }
        // ---- review 145 fixes
        String sv3 = T.text(SRC + "StressV3.java");
        int iLock = sv3.indexOf("        synchronized (MIN_LOCK) {"), iSql = sv3.indexOf("        db.execSQL(SQL_MIN);\n"), iEnd = sv3.indexOf("        } finally { db.endTransaction(); }\n"), iClose = sv3.indexOf("        }      // 0.145.0 REVIEWFIX: end of the MIN_LOCK block");
        T.ok("F1: MIN_LOCK exists and the stress_min extend (SQL_MIN .. endTransaction) runs inside synchronized (MIN_LOCK)", sv3.contains("    private static final Object MIN_LOCK = new Object();") && iLock > 0 && iLock < iSql && sv3.indexOf('\n', iLock) + 1 == iSql && iSql < iEnd && sv3.indexOf('\n', iEnd) + 1 == iClose);
        T.eq("F2: the pulse cache key is from | r26 count", "1797400000|37", DayPulse.key(1797400000L, 37));
        T.eq("F2: no cached list for a day never loaded", null, DayPulse.cached(123L));
        String dp = T.text(SRC + "DayPulse.java");
        T.ok("F2: load keys on from and the count; add() fills from the cached list at once, before the worker", dp.contains("String key = key(from, r26Count(DayLog.db(c), from, to));") && dp.indexOf("List<Snap> was = cached(from);") > 0 && dp.indexOf("List<Snap> was = cached(from);") < dp.indexOf("final Runnable go = new Runnable()") && dp.contains("if (was != null) fill(card, ln, rows, ch, was, line(was), rowsText(was, TimeZone.getDefault()));"));
        T.ok("NIT 10: the worker body is in try / catch; drop() clears the queued fill and the page calls it", dp.contains("try {                                                                    // review 145 NIT 10") && dp.contains("static void drop() { next = null; }") && T.text(SRC + "HealthActivity.java").contains("try { DayPulse.drop(); NightCpc.drop(); } catch (Throwable ignored) { } super.onDestroy();"));
        T.ok("F4: the note says 43 of 43 awake checks (99 % asleep)", DayPulse.NOTE.contains("within 2 bpm in 43 of 43 awake checks (99 % asleep)") && !DayPulse.NOTE.contains("every time"));
        T.ok("F3: the effort note gives the chest-strap loads in full", T.text(SRC + "HealthActivity.java").contains("(14 Dec: still and light 0, arm work 0.01, walking 0.12 of a zone point a minute; running 3 is a choice, no running minute was measured)"));
        T.ok("F3: TodayActivity's sentence", T.text(SRC + "TodayActivity.java").contains("\" min were counted from movement only (pulse lock lost); those at zone 1 or more are in the counts above.\""));
        T.ok("NIT 7: copy H shows no NO RECORDS YET card", T.text(SRC + "HealthActivity.java").contains("            if (!CopyB.H) col.addView(c, lp(-1, -2, 18));"));
        T.ok("NIT 8: Today maps an infinite dyn_g to NaN (as DayLoad.dynOf)", T.text(SRC + "TodayModel.java").contains("float x = R18Codec.f32(f, 41); mdyn[i] = Float.isInfinite(x) ? Float.NaN : x;"));
        { List<byte[]> inf = new ArrayList<>(); long tq = 1_797_415_200L;      // 10:00 UTC
          for (int i = 0; i < 3600; i++) { byte[] f = r18(tq + i, 0); f[108] = (byte) 0x80; f[109] = (byte) 0x80; putF(f, 41, Float.POSITIVE_INFINITY); inf.add(f); }
          TodayModel.Day di = TodayModel.compute(inf, new ArrayList<TodayModel.NightStat>(), tq + 3600, MX, 8.0);
          T.ok("NIT 8: an hour of lock-lost seconds with dyn_g +Inf: motion only, still band (load 0), not arm work (" + di.motionMin + " min, load " + di.trimpMotion + ")", di.motionMin >= 50 && di.trimpMotion == 0.0); }
        T.eq("splitText", "from heart rate 30 min (load 60)  \u00b7  motion only 10 min (load 20, pulse lock lost)", TodayModel.splitText(30, 60, 10, 20));

        // ---- REM: which beats staged the night
        T.eq("REM: beat source line, H10 night", "Stages worked out with H10 chest beats. Stage estimates move with the beat source: on 2 checked nights REM read 9 to 10 points lower with strap beats only.", StageRingLayout.beatSourceLine("logistic + trees, heart rate 900, beat intervals (H10) 880, movement 900 of 900 epochs"));
        T.eq("REM: beat source line, strap night", "Stages worked out with strap beats.", StageRingLayout.beatSourceLine("logistic only (no trees), heart rate 900, beat intervals (optical) 700, movement 900 of 900 epochs"));
        T.ok("REM: no line without a beat source", StageRingLayout.beatSourceLine("heart rate 900, beat intervals 0, movement 900") == null && StageRingLayout.beatSourceLine(null) == null);
        T.ok("REM: the Rest page shows it under the stages when V3 drives the night", T.text(SRC + "HealthActivity.java").contains("if (!nightB.isEmpty() && d.stagesFromV3 && d.stagesV3 != null) { String bsl = StageRingLayout.beatSourceLine(d.stagesV3.sources);"));
        // ---- REM: the heart-breathing coupling card (NightCpc over SleepCpc)
        { StringBuilder csv = new StringBuilder("phone_ms,sample_time_ns,uV\n"); java.util.Random g = new java.util.Random(7); double fs = 130; int ns = (int) (300 * fs);
          List<Double> btr = new ArrayList<>(); double tb = 1.0; while (tb < 299) { btr.add(tb); tb += 0.85 + 0.15 * Math.sin(2 * Math.PI * 0.1 * tb) + 0.02 * g.nextGaussian(); }
          double[] uu = new double[ns]; for (int i = 0; i < ns; i++) uu[i] = 200 * Math.sin(2 * Math.PI * 0.3 * i / fs) + 15 * g.nextGaussian();
          for (double tk : btr) { int c = (int) (tk * fs); double A = 900; for (int i = Math.max(0, c - 40); i < Math.min(ns, c + 80); i++) { double q = i / fs - tk; uu[i] += A * Math.exp(-0.5 * q * q / (0.012 * 0.012)) + 0.25 * A * Math.exp(-0.5 * (q - 0.28) * (q - 0.28) / (0.04 * 0.04)); } }
          long[] pm = new long[ns], sn = new long[ns];
          for (int i = 0; i < ns; i++) { sn[i] = Math.round(i * 1e9 / fs); pm[i] = 1_797_000_000_000L + Math.round(i * 1000 / fs) + 5 + g.nextInt(30); csv.append(pm[i]).append(',').append(sn[i]).append(',').append(String.format(java.util.Locale.US, "%.3f", uu[i])).append('\n'); }
          double off = NightCpc.offsetOf(new java.io.StringReader(csv.toString()));
          double[] tw = SleepCpc.h10TimeAxis(pm, sn);
          T.near("NightCpc.offsetOf = SleepCpc.h10TimeAxis's offset", tw[0], 0 / 1e9 + off, 1e-6);
          double[] uw = new double[ns]; for (int i = 0; i < ns; i++) uw[i] = Math.round(1000.0 * Double.parseDouble(String.format(java.util.Locale.US, "%.3f", uu[i]))) / 1000.0;
          SleepCpc.Peaks whole = SleepCpc.detectR(tw, uw);
          double[][] ch = NightCpc.peaksOf(new java.io.StringReader(csv.toString()), off, 0, Double.MAX_VALUE, 60.0, 15.0);
          int match = 0; double worst = 0; for (double x : ch[0]) { int j = Arrays.binarySearch(whole.t, x); if (j < 0) j = -j - 1; double b = 1e9; for (int jj = Math.max(0, j - 1); jj <= Math.min(whole.t.length - 1, j); jj++) b = Math.min(b, Math.abs(whole.t[jj] - x)); if (b <= 0.002) { match++; worst = Math.max(worst, b); } }
          T.ok("REM: the file read in 60-s pieces gives the whole-file beats (" + ch[0].length + " vs " + whole.t.length + ", " + match + " within 2 ms)", Math.abs(ch[0].length - whole.t.length) <= 1 && match >= whole.t.length - 1 && whole.t.length > 300);
          double[][] cut = NightCpc.peaksOf(new java.io.StringReader(csv.toString()), off, tw[0] + 100, tw[0] + 200, 60.0, 15.0);
          T.ok("REM: only beats inside [bed, end] are kept", cut[0].length > 100 && cut[0][0] >= tw[0] + 100 && cut[0][cut[0].length - 1] < tw[0] + 200); }
        T.eq("REM: row(): the header is not a row; a row parses (uV x 1000)", "null/1797000000123,5000000,-1234", String.valueOf(NightCpc.row("phone_ms,sample_time_ns,uV")) + "/" + java.util.Arrays.toString(NightCpc.row("1797000000123,5000000,-1.2345")).replace("[", "").replace("]", "").replace(" ", ""));
        { List<double[]> jt = new ArrayList<>(), ja = new ArrayList<>(); jt.add(new double[] { 10.0, 11.0, 12.0 }); ja.add(new double[] { 1, 2, 3 }); jt.add(new double[] { 12.05, 13.0 }); ja.add(new double[] { 4, 5 });
          double[][] jj = NightCpc.join(jt, ja); T.eq("REM: join drops a beat under 0.1 s after the one kept", "4", String.valueOf(jj[0].length)); }
        T.near("REM: covered seconds count gaps of 3 s or less only", 4.0, NightCpc.coveredS(new double[] { 0, 1, 2, 10, 11, 12 }), 1e-9);
        { double[] st2 = new double[3000]; double[] sa2 = new double[3000]; for (int i = 0; i < 3000; i++) { st2[i] = i; sa2[i] = 900; }
          T.eq("REM: under 2 h of H10 ECG: no card", null, NightCpc.of(st2, sa2, 0L, 30000L)); }
        T.eq("REM: stamp of h10_ecg_<s>.csv", "1797111907/-1", NightCpc.stamp("h10_ecg_1797111907.csv") + "/" + NightCpc.stamp("h10_rr_1797111907.csv"));
        { SleepCpc.Night nn = new SleepCpc.Night(); nn.minStable = 258; nn.shareStable = 0.49; nn.minUnstable = 183; nn.shareUnstable = 0.35; nn.minWakeRem = 81; nn.shareWakeRem = 0.16; nn.nWindows = 245;
          T.eq("REM: card line 1", "Stable 4 h 18 m (49 %) \u00b7 Unstable 3 h 3 m (35 %) \u00b7 Very slow swings 1 h 21 m (16 %)", NightCpc.line1(nn));
          NightCpc.Result rr2 = new NightCpc.Result(); rr2.night = nn; rr2.bed = 0; rr2.end = 30000; rr2.ecgS = 27300;
          T.eq("REM: card line 2", "245 windows of 8.5 min \u00b7 91 % of the night measured from the chest ECG", NightCpc.line2(rr2)); }
        T.ok("REM: card words (OVERNIGHT 1, agent cpcpsg's lines exactly): no REM promise", NightCpc.NOTE.contains("Stable: your heartbeat rose and fell with each breath. Mostly settled sleep: in sleep-lab tests 2 in 3 stable stretches were steady or deep sleep, and most deep sleep shows as stable.\n")
                && NightCpc.NOTE.contains("Unstable: heart rate and breathing swung together slowly (every 10-100 s). Seen in light sleep, dreaming sleep, brief waking, and when breathing is disturbed.\n")
                && NightCpc.NOTE.contains("Very slow swings: swings slower than every 100 s were the strongest. Often awake or in light sleep; sometimes dreaming sleep.\n")
                && NightCpc.NOTE.endsWith("Not a sleep stage. Checked against 185 sleep-lab nights (PhysioNet): a rough guide only.") && !NightCpc.NOTE.contains("REM") && !NightCpc.NOTE.contains("Not checked against a sleep lab"));
        T.eq("REM: SleepCpc's third class name", "very slow swings", SleepCpc.CLASS_NAME[SleepCpc.WAKE_REM]);
        T.eq("REM (OVERNIGHT 1, O3): the working line", "Working out heart-breathing coupling from the H10 ECG (can take a minute or two)\u2026", NightCpc.WORKING);
        T.eq("REM (O3): a night never seen starts hidden; keys bed|end", "0/100|200", NightCpc.startState(100, 200) + "/" + NightCpc.nightKey(100, 200));
        String nc = T.text(SRC + "NightCpc.java");
        T.ok("REM (O3): the card shows 'working' at once when the night has H10 files and no result yet, fills at once from memory, and hides when there is none", nc.contains("if (s0 == 1) {") && nc.contains("else if (s0 == 2) workingState(card, l1, l2, st, nt);") && nc.contains("if (card.getVisibility() != View.VISIBLE) workingState(card, l1, l2, st, nt);") && nc.contains("if (fr == null) card.setVisibility(View.GONE); else fill(card, l1, l2, st, nt, fr);"));
        T.ok("REM: thresholds: 2 h of ECG, 4 windows, 20-min pieces", NightCpc.MIN_ECG_S == 7200.0 && NightCpc.MIN_WINDOWS == 4 && NightCpc.CHUNK_S == 1200.0);
        T.ok("REM: the Rest page adds the card", T.text(SRC + "HealthActivity.java").contains("try { NightCpc.add(this, col, n.bedTs, n.endTs); } catch (Throwable ignored) { }"));

        // ---- DAILY D1: heart-rate trust by the time since the pulse lock was last held
        T.eq("D1 sinceLock: newest locked 0; locked 10 s back 10; none -1; no rows -2", "0/10/-1/-2",
                HealthModel.sinceLock(new long[] { 100, 99 }, new boolean[] { false, true }, 2) + "/" + HealthModel.sinceLock(new long[] { 100, 99, 98, 90 }, new boolean[] { true, true, true, false }, 4) + "/"
                + HealthModel.sinceLock(new long[] { 100, 99 }, new boolean[] { true, true }, 2) + "/" + HealthModel.sinceLock(new long[0], new boolean[0], 0));
        // was: T.eq("D1 trust levels at the edges: 0, 10 normal; 11, 30 estimate; 31 grey; -1 (none in 2 h) grey; -2 (unknown) normal", "0/0/1/1/2/2/0",      // 0.147.0 FIXM2 (was)
        T.eq("D1 trust levels at the edges (0.147.0 FIXM2: no motion known): 0 normal; 10, 11, 30 estimate; 31 grey; -1 (none in 2 h) grey; -2 (unknown) normal", "0/1/1/1/2/2/0",      // 0.147.0 FIXM2
                HealthModel.trustLevel(0) + "/" + HealthModel.trustLevel(10) + "/" + HealthModel.trustLevel(11) + "/" + HealthModel.trustLevel(30) + "/" + HealthModel.trustLevel(31) + "/" + HealthModel.trustLevel(-1) + "/" + HealthModel.trustLevel(-2));
        T.eq("D1 tag: lock held", "  \u00b7  pulse locked", HealthModel.trustTag(0));
        // was: T.eq("D1 tag: lost 10 s: nothing", "", HealthModel.trustTag(10));      // 0.147.0 FIXM2 (was)
        T.eq("D1 tag (0.147.0 FIXM2: no motion known): lost 10 s: estimate", "  \u00b7  estimate", HealthModel.trustTag(10));      // 0.147.0 FIXM2
        T.eq("D1 tag: lost 11 s / 30 s: estimate", "  \u00b7  estimate|  \u00b7  estimate", HealthModel.trustTag(11) + "|" + HealthModel.trustTag(30));
        T.eq("D1 tag: lost 31 s / 59 s in seconds", "  \u00b7  estimate, pulse lock lost 31 s|  \u00b7  estimate, pulse lock lost 59 s", HealthModel.trustTag(31) + "|" + HealthModel.trustTag(59));
        T.eq("D1 tag: lost 60 s / 3,599 s in minutes; none in 2 h", "  \u00b7  estimate, pulse lock lost 1 min|  \u00b7  estimate, pulse lock lost 59 min|  \u00b7  estimate, pulse lock lost 120+ min", HealthModel.trustTag(60) + "|" + HealthModel.trustTag(3599) + "|" + HealthModel.trustTag(-1));
        T.eq("D1 tag: unknown", "", HealthModel.trustTag(-2));
        T.ok("D1 grey: over 30 s logged; not at 30 s; live only when the record is within 60 s", HealthModel.greyHr(31, false, 0L, 1000L) && !HealthModel.greyHr(30, false, 0L, 1000L) && HealthModel.greyHr(31, true, 1_060_000L, 1000L) && !HealthModel.greyHr(31, true, 1_061_000L, 1000L));
        T.eq("D1 live tag: record 61 s from the live sample: none", "", HealthModel.liveTrustTag(45, 1_061_000L, 1000L));
        T.eq("D1 live tag: within 60 s", "  \u00b7  estimate, pulse lock lost 45 s", HealthModel.liveTrustTag(45, 1_060_000L, 1000L));
        // was: T.eq("D1 info text", "When the strap loses the pulse lock (movement), the number is the strap's held estimate. Against a chest strap it was within 5 bpm 88 % of the time in the first 10 s after losing lock, 71 % at 10-30 s and 55-62 % after that (33 h awake with a Polar H10, both halves).", HealthModel.LOCK_INFO);      // 0.147.0 FIXS5 (was)
        T.eq("D1 info text (0.147.0 FIXS5: per strap, this copy's)", HealthModel.lockInfo(BuildConfig.COPY_C ? 'C' : BuildConfig.COPY_B ? 'B' : 'A'), HealthModel.LOCK_INFO);      // 0.147.0 FIXS5
        // was: T.ok("D1 the shown label and the numbers use it", T.text(SRC + "HealthActivity.java").contains("String lock = d == null ? \"\" : HealthModel.trustTag(d.nowSinceLock);") && T.text(SRC + "HealthActivity.java").contains("HealthModel.liveTrustTag(d.nowSinceLock, s.ms, d.nowTs)") && T.text(SRC + "HealthActivity.java").contains("todayHrNum.setTextColor(UxKit.muted(this, shownGrey(d) ? MUT : INK));"));      // 0.147.0 FIXM2 (was)
        { String code147 = T.text(SRC + "HealthActivity.java").replaceAll("(?m)^\\s*// was: .*$", "");      // 0.147.0 FIXM2
          T.ok("D1 the shown label and the numbers use it (0.147.0 FIXM2, renewed on purpose: the settled rule with motion, Data forms; the D1 calls only in was-lines)", code147.contains("String lock = d == null ? \"\" : HealthModel.trustTag(d);") && code147.contains("HealthModel.liveTrustTag(d, s.ms)")      // 0.147.0 FIXM2
                  && code147.contains("return HealthModel.greyHr(d, live, live ? s.ms : 0L);") && code147.contains("todayHrNum.setTextColor(UxKit.muted(this, shownGrey(d) ? MUT : INK));") && !code147.contains("trustTag(d.nowSinceLock)") && !code147.contains("greyHr(d.nowSinceLock"));      // 0.147.0 FIXM2
          T.ok("S4 footnote (0.147.0 FIXS4): the Heart page, the 24-h card and Today say how much was left out", code147.contains("\" high\" + (d.hr24LeftOutS > 0 ? \" (\" + HealthModel.leftOutNote(d.hr24LeftOutS) + \")\" : \"\"));")      // 0.147.0 FIXS4
                  && code147.contains("if (d.hr24LeftOutS > 0) kv(p, \"Left out\", HealthModel.leftOutNote(d.hr24LeftOutS));") && code147.contains("(d.hr24LeftOutS > 0 ? \" \\u00b7 \" + HealthModel.leftOutNote(d.hr24LeftOutS) : \"\")")); }      // 0.147.0 FIXS4
        // ---- DAILY D2: coverage line
        { List<byte[]> cv = new ArrayList<>(); long tq = 1_797_415_200L;      // 10:00 UTC
          for (int i = 0; i < 1200; i++) { byte[] f = r18(tq + i, 1000); if (i % 4 == 0) { f[108] = (byte) 0x80; f[109] = (byte) 0x80; } cv.add(f); }
          for (int i = 1200; i < 1320; i++) { byte[] f = r18(tq + i, 1000); f[81] = 0x30; cv.add(f); }      // state 3 (up) counts as awake
          TodayModel.Day dc = TodayModel.compute(cv, new ArrayList<TodayModel.NightStat>(), tq + 1320, MX, 8.0);
          T.eq("D2 awake / locked seconds today (state 3 counts as awake)", "1320/1020", dc.awakeSec + "/" + dc.lockedSec);
          T.eq("D2 coverage line", "Pulse locked 77 % of awake time today  \u00b7  12 still minutes", TodayModel.coverLine(dc.awakeSec, dc.lockedSec, 12)); }
        T.eq("D2 coverage line without still minutes", "Pulse locked 50 % of awake time today", TodayModel.coverLine(1200, 600, -1));
        T.eq("D2 coverage line: one still minute", "Pulse locked 50 % of awake time today  \u00b7  1 still minute", TodayModel.coverLine(1200, 600, 1));
        T.eq("D2 none under 10 awake minutes", null, TodayModel.coverLine(599, 599, 5));
        T.ok("D2 on the Today heart card", T.text(SRC + "HealthActivity.java").contains("String cov = TodayModel.coverLine(day.awakeSec, day.lockedSec, d.stress3 != null ? d.stress3.stillMin : -1);"));

        // ---- OVERNIGHT 2 (NIGHTZ): HRV steadiness, Unwell marker
        { List<TodayModel.NightStat> hn = new ArrayList<>(); long tn = 1_797_400_000L; double[] rv = { 20, 22, 18, 21, 19, 20, 23 };
          for (int i = 0; i < 7; i++) { TodayModel.NightStat o = new TodayModel.NightStat(); o.bed = tn - (6 - i) * 86400L - 3600L; o.rmssd = rv[i]; hn.add(o); }
          double q1 = 0, q2 = 0; for (double x : rv) { q1 += Math.log(x); q2 += Math.log(x) * Math.log(x); } double mm = q1 / 7, want = 100 * Math.sqrt((q2 - 7 * mm * mm) / 6) / mm;
          T.near("NIGHTZ: HRV steadiness = 100 x sample SD / mean of ln RMSSD over the 7 nights", want, HrvSteady.cv(hn, tn), 1e-9);
          T.ok("NIGHTZ: same formula as FatigueV2.weekOf (whose part is unchanged)", T.text(SRC + "FatigueV2.java").contains("100.0 * Math.sqrt(Math.max(0, (s2 - n * m * m) / (n - 1))) / Math.abs(m)") && !T.text(SRC + "FatigueV2.java").contains("0.145.0"));
          T.ok("NIGHTZ: 4 nights -> no value, the line says it needs 5", Double.isNaN(HrvSteady.cv(hn.subList(3, 7), tn)) && HrvSteady.line(hn.subList(3, 7), tn).equals("HRV steadiness (7 nights): needs 5 nights in the last 7 days (4 so far)"));
          T.ok("NIGHTZ: no earlier weeks -> 'usual not known yet' (" + HrvSteady.line(hn, tn) + ")", HrvSteady.line(hn, tn).equals(String.format(java.util.Locale.UK, "HRV steadiness (7 nights): %.1f %% \u00b7 usual not known yet", want)));
          List<TodayModel.NightStat> hq = new ArrayList<>(); for (int i = 0; i < 37; i++) { TodayModel.NightStat o = new TodayModel.NightStat(); o.bed = tn - (36 - i) * 86400L - 3600L; o.rmssd = i < 30 ? (i % 2 == 0 ? 20 : 21) : rv[i - 30]; hq.add(o); }
          String ln = HrvSteady.line(hq, tn);
          T.ok("NIGHTZ: against his own usual band (steadier weeks before -> 'less steady than usual') (" + ln + ")", ln.contains(" \u00b7 your usual ") && ln.endsWith("less steady than usual"));
          T.ok("NIGHTZ: research text", HrvSteady.NOTE.contains("Lower = steadier") && HrvSteady.NOTE.endsWith("Research, not a diagnosis.") && T.text(SRC + "TrendsScreen.java").contains("HrvSteady.line(Trends.allNights(d), hnow)")); }
        T.ok("OVERNIGHT 4 (R5): no 'Unwell' journal button (Symptom does the job); the journal list is 0.144.0's", !T.text(SRC + "HealthActivity.java").contains("\"Unwell\"") && T.text(SRC + "HealthActivity.java").contains("{\"Symptom\", \"symptom\"}, {\"Going to bed\", \"bed\"}};"));
        // ---- OVERNIGHT 4
        String nc4 = T.text(SRC + "NightCpc.java");
        T.ok("R2: a file last written before bed is not parsed; a file written after the night keys as 'closed'", nc4.contains("if (s >= bed - BEFORE_BED_S && s <= end && f.lastModified() / 1000L >= bed) out.add(f);") && nc4.contains(".append(f.lastModified() / 1000L > end + 60L ? \"closed\" : String.valueOf(f.length()));"));
        // ---- OVERNIGHT 6 (review145c NIT 4)
        T.ok("NIT 4: unpacked copies of an older night last written before bed are not parsed either; ArchiveRead.extract gives each copy its original write time", nc4.contains("try { for (File f : H10Validation.packedH10All(dir, bed, bed - BEFORE_BED_S, end)) if (f.lastModified() / 1000L >= bed) out.add(f); } catch (Throwable ignored) { }") && !nc4.contains("out.addAll(H10Validation.packedH10All(") && T.text(SRC + "ArchiveRead.java").contains("            if (e.mtimeMs > 0) out.setLastModified(e.mtimeMs);\n            return true;"));
        T.ok("R3: the night-cpc and day-pulse workers run at MIN_PRIORITY", nc4.contains("}, \"night-cpc\") { { setPriority(Thread.MIN_PRIORITY); } }.start();") && T.text(SRC + "DayPulse.java").contains("}, \"day-pulse\") { { setPriority(Thread.MIN_PRIORITY); } }.start();"));
        // was: T.ok("R1: the effort WATCH text says the chest-strap value moves toward his own minutes", T.text(SRC + "Explain.java").contains("at what your chest strap measured on a work day, moved toward the average zone of your own heart-rate minutes of that kind today the more of them there are"));      // 0.147.0 FINALNIT9 (was)
        T.ok("R1: the effort WATCH text says the chest-strap value moves towards his own minutes (0.147.0 FINALNIT9: British spelling, renewed on purpose)", UpdateCheckTest.un147(T.text(SRC + "Explain.java")).contains("at what your chest strap measured on a work day, moved toward the average zone of your own heart-rate minutes of that kind today the more of them there are") && T.text(SRC + "Explain.java").replaceAll("(?m)^.*// was: .*$", "").contains("at what your chest strap measured on a work day, moved towards the average zone of your own heart-rate minutes of that kind today the more of them there are") && !T.text(SRC + "Explain.java").replaceAll("(?m)^.*// was: .*$", "").contains("moved toward the average"));      // 0.147.0 FINALNIT9: the 0.145.0 words stand under the 0.147.0 strip; the shown line says towards
        { double[] ft = new double[EcgRhythm.FEATURE_NAMES.length];
          EcgRhythm.Result p49 = new EcgRhythm.Result(EcgRhythm.Verdict.IRREGULAR, "", 120, 80, ft, 0.3, 0.49), p50 = new EcgRhythm.Result(EcgRhythm.Verdict.IRREGULAR, "", 120, 80, ft, 0.3, 0.50),
                  pst = new EcgRhythm.Result(EcgRhythm.Verdict.IRREGULAR, "", 120, 80, ft, 0.3, 0.20), pnan = new EcgRhythm.Result(EcgRhythm.Verdict.IRREGULAR, "", 120, 80, ft, 0.3, Double.NaN),
                  preg = new EcgRhythm.Result(EcgRhythm.Verdict.REGULAR, "", 120, 80, ft, 0.3, 0.90);
          pst.strong = true;
          T.ok("R7 ECG: AF-like confirmed: p .49 -> no (Inconclusive), .50 -> yes, strong at .20 -> yes, NaN (not calibrated) -> yes, REGULAR at .90 -> no, no timing model -> no",
                !EcgR16Analyzer.afConfirmed(p49) && EcgR16Analyzer.afConfirmed(p50) && EcgR16Analyzer.afConfirmed(pst) && EcgR16Analyzer.afConfirmed(pnan) && !EcgR16Analyzer.afConfirmed(preg) && !EcgR16Analyzer.afConfirmed(null));
          T.ok("R7 ECG: AF_CONFIRM_P 0.50, used where AfScreen's AF-like is checked", EcgR16Analyzer.AF_CONFIRM_P == 0.50 && T.text(SRC + "EcgR16Analyzer.java").contains("if (r.afState == AfScreen.AF_LIKE && !afConfirmed(r.rhythm)) {      // 0.145.0 ECG")); }

        // ---- OVERNIGHT 5 (ECG P1b): E1 early flags at 0.80 with chains; E2 still drops the 0.82 flags (union)
        T.ok("P1b: EARLY_SHORT 0.80, EARLY_SHORT_UNEVEN 0.82, EARLY_CHAIN on", RhythmRule.EARLY_SHORT == 0.80 && RhythmRule.EARLY_SHORT_UNEVEN == 0.82 && RhythmRule.EARLY_CHAIN);
        { String fl = ""; String drp = "";
          for (double pm : new double[] { 0.79, 0.805, 0.81, 0.83 }) {
              double[] rq = { 1000, 1000, 1000, 1000, 1000, 1000 * pm, 1200, 1000, 1000, 1000, 1000, 1000 };
              fl += (RhythmRule.earlyFlags(rq, null)[5] ? "flag" : "no") + " ";
              RhythmRule.Timing tq = RhythmRule.timing(rq, null, null); drp += (tq.unevenOf == rq.length - 2 ? "dropped" : "kept") + " ";
          }
          T.eq("P1b E1 at prematurity .79 / .805 / .81 / .83 (interval / centred median): flagged only below 0.80 (.805 and .81 were early beats at 0.82)", "flag no no no ", fl);
          T.eq("P1b E2: the uneven check drops the .79, .805 and .81 short / pause pairs (union with 0.82), not .83", "dropped dropped dropped kept ", drp); }
        { double[] big = { 1000, 1000, 1000, 1000, 700, 1300, 700, 1300, 700, 1300, 1000, 1000, 1000, 1000 };
          boolean[] fbg = RhythmRule.earlyFlags(big, null); int nb2 = 0; for (boolean x : fbg) if (x) nb2++;
          T.ok("P1b chain: bigeminy, every alternate short beat flagged (3; without the chain only the first)", fbg[4] && fbg[6] && fbg[8] && nb2 == 3); }
        { double[] a293 = new double[23]; for (int i = 0; i < 23; i++) a293[i] = 1130 + (i % 3 == 0 ? 20 : i % 3 == 1 ? -15 : 5); double Lq = 1130; a293[11] = 0.81 * Lq; a293[12] = 1.15 * Lq;
          RhythmRule.Timing tz = RhythmRule.timing(a293, null, null);
          T.ok("P1b A_293-like (HR 53, one short interval between 0.80 and 0.82 of its neighbours (A_293: .802) with a 1.15 pause): no early flag, the pair left out of the uneven check, not uneven (" + tz.unevenCount + " / " + tz.unevenOf + ")", tz.earlyCount == 0 && tz.unevenOf == 21 && !tz.uneven); }

        // ---- OVERNIGHT 3 (FLATGUARD)
        T.ok("FLATGUARD: fromR18 masks flat gravity right after it copies ts / gx / gy / gz", T.text(SRC + "SleepStagerV3.java").contains("in.gz = Arrays.copyOf(gz, n);\n        MotionSanity.maskFlat(in.ts, in.gx, in.gy, in.gz);      // 0.145.0 FLATGUARD"));
        T.ok("FLATGUARD: MotionSanity is a listed pure class", T.text("app/src/test/java/com/noop/mgecg/SourceGuardTest.java").contains("\"MotionSanity\""));

        // ---- (7) COPYH
        T.eq("CopyB.SFX: '' in A, 'B', 'C', 'H' by the copy", BuildConfig.COPY_H ? "H" : BuildConfig.COPY_C ? "C" : BuildConfig.COPY_B ? "B" : "", CopyB.SFX);
        T.eq("CopyB.B stays B or C (copy H chooses no strap)", BuildConfig.COPY_B || BuildConfig.COPY_C, CopyB.B);
        T.eq("CopyB.H = BuildConfig.COPY_H", BuildConfig.COPY_H, CopyB.H);
        // copyhaudit fix: every main source; the primitives may stand unguarded only in DayLogActivity.java (PolarH10, the H10 recorder)
        java.io.File[] all = T.repo(SRC).listFiles(); int allSites = 0, allGuarded = 0, h10Sites = 0;
        for (java.io.File jf : all) {
            if (!jf.getName().endsWith(".java")) continue;
            String[] ls = new String(java.nio.file.Files.readAllBytes(jf.toPath()), StandardCharsets.UTF_8).split("\n", -1);
            for (int i = 0; i < ls.length; i++) {
                String l = ls[i].trim(); if (l.startsWith("//") || l.startsWith("*") || l.startsWith("/*")) continue;
                String code = codeOf(l);
                if (!(code.contains("connectGatt(") || code.contains(".startScan(") || code.contains("startLeScan(") || code.contains("createBond()"))) continue;
                if (jf.getName().equals("DayLogActivity.java")) { h10Sites++; continue; }
                allSites++;
                for (int k = Math.max(0, i - 3); k < i; k++) if (ls[k].contains("if (BuildConfig.COPY_H) return") || ls[k].contains("if (BuildConfig.COPY_H) {")) { allGuarded++; break; }
            }
        }
        T.ok("all main sources: every strap connectGatt / startScan / startLeScan / createBond outside DayLogActivity has a COPY_H guard in the 3 lines before it (" + allGuarded + " of " + allSites + "; H10 recorder sites " + h10Sites + ")", allSites == 7 && allGuarded == allSites && h10Sites == 3);
        // every 0.145.0 COPYH line in the main sources depends on copy H (BuildConfig.COPY_H / CopyB.H), CopyB.java aside (it defines them)
        for (java.io.File jf : all) {
            if (!jf.getName().endsWith(".java") || jf.getName().equals("CopyB.java")) continue;
            for (String l : new String(java.nio.file.Files.readAllBytes(jf.toPath()), StandardCharsets.UTF_8).split("\n", -1)) {
                if (!l.contains("// 0.145.0 COPYH") || l.startsWith("// FILE VERSION") || l.matches(".*      // 0\\.145\\.0 COPYH \\(was\\)$")) continue;
                String code = l.substring(0, l.indexOf("      // 0.145.0 COPYH"));
                T.ok(jf.getName() + ": the COPYH line depends on copy H only: " + code.trim(), code.contains("BuildConfig.COPY_H") || code.contains("CopyB.H"));
            }
        }
        for (String f : new String[] { "MainActivity.java", "StrapLock.java" }) {
            String t = T.text(SRC + f); String[] ls = t.split("\n", -1); int sites = 0, guarded = 0;
            for (int i = 0; i < ls.length; i++) {
                String l = ls[i].trim();
                if (l.startsWith("//") || l.startsWith("*") || l.startsWith("/*")) continue;
                String code = codeOf(l);
                if (!(code.contains("connectGatt(") || code.contains(".startScan(") || code.contains("createBond()"))) continue;
                sites++;
                for (int k = Math.max(0, i - 3); k < i; k++) if (ls[k].contains("if (BuildConfig.COPY_H) return") || ls[k].contains("if (BuildConfig.COPY_H) {")) { guarded++; break; }
            }
            T.ok(f + ": every strap connect / scan / bond call has a COPY_H guard in the 3 lines before it (" + guarded + " of " + sites + ")", sites > 0 && guarded == sites);
            for (String l : ls) if (l.contains("// 0.145.0 ") && !l.startsWith("// FILE VERSION") && !l.matches(".*      // 0\\.145\\.0 COPYH \\(was\\)$")) T.ok(f + ": the 0.145.0 line is a COPY_H guard only: " + l.trim(), l.trim().matches("if \\(BuildConfig\\.COPY_H\\) (return( false)?;|\\{ toast\\(a, CopyB\\.H10_ONLY\\); return; \\})      // 0\\.145\\.0 COPYH(: .*)?")
                    || l.trim().matches("static String (addr|serial)\\(Context c, String dflt\\) \\{ return pick\\(prefs\\(c\\)\\.getString\\(\"(addr|serial)\", \"\"\\), dflt, CopyB\\.B \\|\\| BuildConfig\\.COPY_H\\); \\}      // 0\\.145\\.0 COPYH(: .*)?"));
        }
        String ma = T.text(SRC + "MainActivity.java");
        for (String sig : new String[] { "private boolean connectBondedResearchStrap(String why, boolean passive) {\n        if (BuildConfig.COPY_H) return false;", "private void scan() {\n        if (BuildConfig.COPY_H) return;", "private void runPassiveAdvertScan() {\n        if (BuildConfig.COPY_H) return;",
                "static void startLinkHost(Context c) {\n        if (BuildConfig.COPY_H) return;", "static void requestPull() {\n        if (BuildConfig.COPY_H) return;", "static void requestPullUser() {\n        if (BuildConfig.COPY_H) return;" })
            T.ok("MainActivity entry guarded first thing: " + sig.substring(0, sig.indexOf('(')), ma.contains(sig));
        T.ok("StrapLock.choose: copy H says it records the H10 only", T.text(SRC + "StrapLock.java").contains("static void choose(final Activity a, final Runnable done) {\n        if (BuildConfig.COPY_H) { toast(a, CopyB.H10_ONLY); return; }"));
        String dla = T.text(SRC + "DayLogActivity.java");
        T.ok("the H10 recorder (DayLogActivity) keeps its own scan and connect; its COPY_H lines only hide the strap logger button and stop toggleLogger", dla.contains("connectGatt(") && dla.contains(".startScan(")
                && dla.contains("        col.addView(toggle);\n        if (BuildConfig.COPY_H) toggle.setVisibility(View.GONE);") && dla.contains("    private void toggleLogger() {\n        if (BuildConfig.COPY_H) { toast(CopyB.H10_ONLY); return; }"));
        T.ok("copyhaudit: StrapLock addr / serial treat copy H like B / C (no built-in strap A address)", T.text(SRC + "StrapLock.java").contains("dflt, CopyB.B || BuildConfig.COPY_H); }"));
        T.eq("copyhaudit: StrapLock.pick with no saved strap: copy A gets its default, B / C / H none", "X/", StrapLock.pick("", "X", false) + "/" + StrapLock.pick("", "X", true));
        T.ok("copyhaudit: DayLog.enabled false and setEnabled a no-op in copy H", T.text(SRC + "DayLog.java").contains("return !BuildConfig.COPY_H && p(c).getBoolean(\"enabled\", false);") && T.text(SRC + "DayLog.java").contains("{ if (BuildConfig.COPY_H) return; p(c).edit().putBoolean(\"enabled\", on).apply(); }"));
        T.ok("copyhaudit: no logger banner, no turnOnLogger in copy H", T.text(SRC + "HealthActivity.java").contains("    private View loggerBanner(long ageSec) {\n        if (BuildConfig.COPY_H) return null;") && T.text(SRC + "HealthActivity.java").contains("    private void turnOnLogger() {\n        if (BuildConfig.COPY_H) {"));
        T.ok("copyhaudit: no TRI-GO launch and no lead-run broadcast from copy H", T.text(SRC + "NewLookActivity.java").contains("private void triForward(String chain, String home, long at, String run) {\n        if (BuildConfig.COPY_H) return;")
                && T.text(SRC + "LeadLink.java").split("if \\(BuildConfig\\.COPY_H\\) return", -1).length == 5);
        String ch = TriGo.chain("com.noop.mgecg", new boolean[] { true, true, true }, "");
        T.ok("TriGo.chain: copy H gives no other copy; A / B / C as before (" + ch + ")", BuildConfig.COPY_H ? ch.isEmpty() : ch.contains("com.noop.mgecg.b") && ch.contains("com.noop.mgecg.c"));
        T.eq("CopyB.H10_ONLY", "This copy records the Polar H10 only.", CopyB.H10_ONLY);
        T.ok("build.gradle: copy H = com.noop.mgecg.h, 'MG Heart H10', its icon, BuildConfig.COPY_H", bg.contains("def copyH = project.hasProperty('copyH')") && bg.contains("copyH ? 'com.noop.mgecg.h'") && bg.contains("copyH ? 'MG Heart H10'") && bg.contains("copyH ? '@mipmap/ic_launcher_h'") && bg.contains("buildConfigField 'boolean', 'COPY_H', copyH ? 'true' : 'false'"));
        String wf = T.text(".github/workflows/build-mgecg-apk-h.yml");
        T.ok("workflow: copy H built like B / C (-PcopyH=1, artifact mg-heart-h-debug)", wf.contains("gradle assembleDebug -PcopyH=1 --stacktrace") && wf.contains("name: mg-heart-h-debug") && wf.replace("H10 APK (Polar H10 only)", "").length() > 500);
        T.ok("icon: ic_launcher_h (adaptive) with its own background and foreground", T.text("app/src/main/res/mipmap-anydpi-v26/ic_launcher_h.xml").contains("@drawable/ic_launcher_h_foreground") && T.text("app/src/main/res/drawable/ic_launcher_h_foreground.xml").contains("M46,58L46,82M62,58L62,82M46,70L62,70"));
        T.ok("test stub: BuildConfig.COPY_H", T.text("app/src/test/java/com/noop/mgecg/run_tests.sh").contains("public static final boolean COPY_H = false;"));
        System.exit(T.done());
    }

    static byte[] lost(byte[] f, int at) { f[at] = (byte) 0x80; return f; }
    /** The code of one source line: string and char literals emptied, a trailing // comment dropped (a plain scan: no regex, so long literals cannot overflow the stack). */
    static String codeOf(String l) {
        StringBuilder b = new StringBuilder(); char q = 0;
        for (int i = 0; i < l.length(); i++) {
            char ch = l.charAt(i);
            if (q != 0) { if (ch == '\\') i++; else if (ch == q) { b.append(q); q = 0; } continue; }
            if (ch == '"' || ch == '\'') { q = ch; b.append(ch); continue; }
            if (ch == '/' && i + 1 < l.length() && l.charAt(i + 1) == '/') break;
            b.append(ch);
        }
        return b.toString();
    }
    static double sum(double[] v) { double s = 0; for (double x : v) s += x; return s; }
}
