package com.noop.mgecg;

// FILE VERSION 0.149.0 (21 Dec 2026): (Q) GOLDEN_TXT_SHA renewed on purpose: golden.txt changes in 18 ecg.*.qt.seg lines (the new P onset by SixWave's slope walk: P onset, PR and its range, the TP segment before the P); H10RecTest reads the same constant.
// FILE VERSION 0.148.0 (21 Dec 2026): (D) GOLDEN_TXT_SHA renewed on purpose: golden.txt changes in 22 recovery.* values only (the recovery rule's HRV part = 0.6 last night + 0.4 the 7-night balance, RecoveryV2 v2.1); GoldenTest.java's pin stands (its 0.148.0 header strips back).
// FILE VERSION 0.146.0 (18 Dec 2026): (PROBE62) WindowProbe.java added ON PURPOSE to STRAP_CMD and CMD_SENDERS: the new read-only window probe (A3 / B6 / B8) declares its own Io send(int cmd, ...) like the other probes (GETs 34 / 62 / 84 / 151 / 152 only, WindowProbeTest). Its SHA-256 is the file as the strip chain reads it once un146 is in place (the '// FILE VERSION 0.146.0' header out). No other pin changed.
// FILE VERSION 0.145.0 (17 Dec 2026): (STILLDAY) GOLDEN_TXT_SHA renewed on purpose: golden.txt gains three NEW keys (stress.stillMin 391, stress.hrvMeasMin 161, stress.brTodayN 0) and three stress values move with the dayval tweak (stress.hrvMin 21 -> 20, stress.days.14.mean / stress.dayMean14 22.5217 -> 22.5064), and ECG P1b moves the synthetic irregular ECG's ecg.irregular.timing.unevenOf 167 -> 165 / unevenShare .7066 -> .7152; the other 1,570 values are unchanged.
// FILE VERSION 0.143.0 (16 Dec 2026, H10ZIP): section 6: LeadPull no longer switches to the default deflate level before the H10/ entries; the check that anchored on that line now asserts it is gone
// and anchors 'before the zip writes' on the slice entry; new source check: the H10/ entries are written at NO_COMPRESSION (no setLevel between the pull loop and them but the finally reset). No pin value changed.
// FILE VERSION 0.142.0 (16 Dec 2026): sha(File) reads DayLog, MainActivity, SummaryExport and HealthActivity with the 0.142.0 lines taken out first (UpdateCheckTest.bytes142); no pin value changed.
// FILE VERSION 0.141.0 (15 Dec 2026): GOLDEN_TXT_SHA renewed on purpose (0.141.0 SLEEPPOLISH, item C: Recovery v2's HR settling weight 0, the other five / 0.95): golden.txt changes in 81 recovery.* values only (11 scores, 70 part weights; no band, no part score); nothing else changed.
// FILE VERSION 0.140.0 (15 Dec 2026): DAYLOG_SHA and the MainActivity.java pin renewed on purpose (see their comments; H10RetryTest / RawCaptureTest prove each change is its tagged insertions only). Nothing else changed.
// FILE VERSION 0.139.0 (14 Dec 2026, H10 memory backup): DAYLOG_SHA renewed on purpose (see its comment; H10RecTest proves the change is the tagged H10REC insertions only). Nothing else changed.
// FILE VERSION 0.137.0 (13 Dec 2026, H10 accelerometer): DAYLOG_SHA renewed on purpose (see its comment; H10AccTest proves the change is the tagged insertions only). Nothing else changed.
// FILE VERSION 0.136.0 (12 Dec 2026, H10): NEW. FREEZE guard of the H10 build: the Bluetooth / H10 recorder file DayLogActivity.java and every other file that talks Bluetooth GATT
// or Polar's PMD are byte-identical to 0.135.0 (b135); every file that builds or sends a strap command (Protocol, its users, the read probes, the restart) is byte-identical to 0.135.0
// and no other file starts doing so; the new H10 classes call only existing PolarH10 statics and write none of its fields; no INTERNET permission; the golden test is unchanged.
// A hash below may be renewed only on purpose, with a comment saying why (as RingMeaningTest does).

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class H10FreezeTest {
    private H10FreezeTest() {}

    static final String SRC = "app/src/main/java/com/noop/mgecg/";
    /** SHA-256 of DayLogActivity.java: PolarPmd, PolarH10, TraceMath and the Day logger screen.
     *  0.137.0 (13 Dec 2026): RENEWED ON PURPOSE for the H10 accelerometer (the owner's request of 13 Dec 15:09). Was a9c055a268759ed717d04b96e3fa7c736383009e3e4af37c9da08c2af7e84016
     *  (0.135.0). The 0.137.0 change is insertions only, every one tagged '// 0.137.0 ACC' (lines) or between '// 0.137.0 ACC begin' / 'end' (blocks): H10AccTest strips them and checks that what
     *  is left is the 0.135.0 file byte for byte (that hash), that each inserted line in an old path is gated by the setting, and that the ACC steps never touch the ECG's state.
     *  0.139.0 (14 Dec 2026): RENEWED ON PURPOSE for the H10 memory backup (the owner's go-ahead of 14 Dec 10:56). Was 03a1e86fdf4a9f783ac26d0a174f5e0d7786413b23838ce2e719f52a028af532
     *  (0.137.0 = 0.138.0). The 0.139.0 change is insertions only, every one tagged '// 0.139.0 H10REC' (lines) or between '// 0.139.0 H10REC begin' / 'end' (blocks): H10RecTest strips them
     *  and checks that what is left is the 03a1e86f... file byte for byte, that each inserted line in an old path is gated by recSession, and that the glue never touches the ECG's state.
     *  0.140.0 (15 Dec 2026): RENEWED ON PURPOSE for the H10 logger resilience (the owner's request of 14 Dec 10:56). Was d63b61aa59a64faff5e1a3dc274df12e49dbb34811a629ef7f7567ef51c7ded8 (0.139.0).
     *  The 0.140.0 change is insertions only, tagged '// 0.140.0 H10RETRY' (1 line: failStop's first statement; 2 blocks: file header, retrySetup): H10RetryTest strips them and checks that what
     *  is left is the d63b61aa... file byte for byte and that retrySetup keeps the session (no finishStop / failStop, wanted untouched) and only drops the link and posts the reconnect. */
    static final String DAYLOG_SHA = "dd0bfc67bcba8cb1199b070672fa8aaf1c02352cda04866c990bc92d280edee2";
    /** Every main-source file of 0.135.0 whose text contains BluetoothGatt, writeCharacteristic or PolarPmd, with its SHA-256 there. */
    static final String[][] BLE = {
        { "DayLogActivity.java", DAYLOG_SHA },
        { "MainActivity.java", "66ea9fb1d6b89a7ec8bb77a3e687a8906f1bffc95522d321b2c4afcf206aad43" },      // 0.140.0: RENEWED ON PURPOSE for the timed raw motion capture (the owner's word 14 Dec 22:32). Was 5dfd16e8... (0.135.0 = 0.139.0); insertions only, tagged '// 0.140.0 RAWCAP': RawCaptureTest strips them back to 5dfd16e8... byte for byte and checks the commands are the 0.46.0 test's bodies only
    };
    /** The files that build or send strap commands in 0.135.0 (Protocol, its users, the read probes, the restart), with their SHA-256 there. MainActivity is pinned above. */
    static final String[][] STRAP_CMD = {
        { "Protocol.java", "f4852f0b62dd395af0dbe65259b7a6073612088407d30157451a7e578293ea5f" },
        { "StrapLock.java", "0917e3b1b14671f955d920155d98dc0738ac33da6368a5cdbb011628269b646c" },
        { "AfeReadProbe.java", "d6373b9bf5f2f5426c521d399d66a6dbd1d5beab9bae1b1e5b89afb56ebcfcc8" },
        { "InReadingProbe.java", "1c1b617089d6073cc126568eb1593f253efbe886a91ec78ce74c7031bea3aa7e" },
        { "OpcodeReadProbe.java", "75ca4cc3d4c3a4291f58e46f195f23a6136d8c5a1aae5cb3c5d03449edab54ef" },
        { "StrapConfigScan.java", "df1740bcdd3a7a17fc793b68d8985a77942f845212eeaf9eb00aa96357aeaf6f" },
        { "StrapRestart.java", "f36d4fc2d17cba849fdfd3004ef9fc8359edd7bdafbd568326d05f8c5741178b" },
        { "WindowProbe.java", "91c9bf3e7cc0256fa4f3727eca9a6d0e7a7be44b4cbd2ebb843aca8cae83cf0f" },      // 0.146.0 PROBE62: added on purpose (the 0.146.0 read-only window probe; SHA of the file with its 0.146.0 header line out, as UpdateCheckTest.bytes142 reads it with un146)
    };
    /** Review 136H (F4): the other files that use the Android Bluetooth API (BluetoothAdapter.enable / isEnabled), with their SHA-256 in 0.135.0 (b135; the same in 0.136.0). */
    static final String[][] BT_API = {
        { "BtRecovery.java", "558dfd3d211aa645e4e1d926f1121828c4f016238cc32b3b6e24d1e0e7fcef34" },
        { "StrapData.java", "8624c7259f8de5538ee2ad4cad81f3ceb3aa6fdf0b742b153d48cf1c8a2827ef" },
    };
    /** Review 136H (F4): in 0.135.0 exactly these main files name android.bluetooth / BluetoothAdapter / BluetoothDevice / BluetoothManager in their code (strings left out); every one is pinned here. */
    static final String[] BT_USERS = { "BtRecovery.java", "DayLogActivity.java", "MainActivity.java", "StrapData.java", "StrapLock.java" };
    /** In 0.135.0 exactly these files use Protocol's builders / UUIDs, and exactly these declare a strap send(int cmd, ...). */
    static final String[] PROTOCOL_USERS = { "MainActivity.java", "StrapLock.java" };
    // was: static final String[] CMD_SENDERS = { "AfeReadProbe.java", "InReadingProbe.java", "MainActivity.java", "OpcodeReadProbe.java", "StrapConfigScan.java" };      // 0.146.0 PROBE62 (was)
    static final String[] CMD_SENDERS = { "AfeReadProbe.java", "InReadingProbe.java", "MainActivity.java", "OpcodeReadProbe.java", "StrapConfigScan.java", "WindowProbe.java" };      // 0.146.0 PROBE62: WindowProbe added on purpose
    /** The 0.136.0 (H10) files: none may hold strap-command or Bluetooth material. */
    static final String[] H10_FILES = { "H10Control.java", "H10Panel.java", "H10Slice.java", "H10Clock.java", "LeadRun.java", "LeadPull.java" };
    /** The PolarH10 members the new H10 classes may use (all existed in 0.135.0; the fields are only read). */
    static final String[] POLAR_OK = { "wanted", "recordToFile", "readingsOnly", "ecgUntilMs", "start", "stop", "beginRecording", "status", "lastDataAgeMs", "missingPermissions" };
    // was: static final String GOLDEN_TEST_SHA = "1196d4bbc80c08354968c7cc5717d5f2e92527fc79da11480d25a119480c5a8d", GOLDEN_TXT_SHA = "31db8139effdd34c9f885c000992357ea331a300803a44451e7faacb34cef47b";      // 0.141.0 SLEEPPOLISH: renewed on purpose (was b06b4704...: the recovery.* golden values of the new weights)      // 0.145.0 STILLDAY (was)
    // was: static final String GOLDEN_TEST_SHA = "1196d4bbc80c08354968c7cc5717d5f2e92527fc79da11480d25a119480c5a8d", GOLDEN_TXT_SHA = "2abecfbd12e95d0d66142ca668e17a7eb433193df415717a7e81e9907090e2a9";      // 0.145.0 STILLDAY: GOLDEN_TXT_SHA renewed on purpose (was 31db8139...: golden.txt gains the three new stress keys stillMin / hrvMeasMin / brTodayN, the dayval tweak moves stress.hrvMin 21 -> 20 and the day-14 stress mean 22.5217 -> 22.5064, ECG P1b moves ecg.irregular.timing.unevenOf 167 -> 165 and its share; every other value unchanged)      // 0.148.0 D (was)
    // was: static final String GOLDEN_TEST_SHA = "1196d4bbc80c08354968c7cc5717d5f2e92527fc79da11480d25a119480c5a8d", GOLDEN_TXT_SHA = "084d874a98f17de51b2dc2c701858e879c6bbb4cecbf9211cbf5cb4ad5c2c27d";      // 0.148.0 D: GOLDEN_TXT_SHA renewed on purpose: 22 recovery.* values move with the HRV part's new number (RecoveryV2 v2.1); Build148Test checks golden.txt against 1ab4e28 key by key (only recovery.* keys differ)      // 0.148.0 D      // 0.149.0 Q (was)
    static final String GOLDEN_TEST_SHA = "1196d4bbc80c08354968c7cc5717d5f2e92527fc79da11480d25a119480c5a8d", GOLDEN_TXT_SHA = "dbf2dc0d6f8d521506a71d267c9601d7418310b85fa76c9564133d90ab566395";      // 0.149.0 Q: GOLDEN_TXT_SHA renewed on purpose: the new P onset moves 18 ecg.*.qt.seg values (P onset, PR, TP segment) of the synthetic ECG cases; Build148Test checks every other golden.txt line against 1ab4e28 (was 084d874a...)

    static String sha(File f) throws Exception {
        byte[] d = MessageDigest.getInstance("SHA-256").digest(UpdateCheckTest.bytes142(f)); StringBuilder b = new StringBuilder();      // 0.142.0: the 0.142.0 lines out first for the four files they touch (UpdateCheckTest.un142)
        for (byte x : d) b.append(String.format("%02x", x & 255)); return b.toString();
    }

    public static void main(String[] a) throws Exception {
        T.suite("H10FreezeTest");
        File dir = T.repo(SRC);
        File[] fs = dir.listFiles(); java.util.Arrays.sort(fs);
        Map<String, String> text = new TreeMap<>();
        for (File f : fs) if (f.getName().endsWith(".java")) text.put(f.getName(), new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8));

        // 1. the H10 recorder and the Day logger: byte-identical to 0.135.0 plus the 0.137.0 ACC insertions (H10AccTest strips them back to 0.135.0)
        T.eq("DayLogActivity.java = 0.135.0 + the 0.137.0 ACC insertions (SHA-256)", DAYLOG_SHA, sha(new File(dir, "DayLogActivity.java")));

        // 2. every file that talks Bluetooth GATT or Polar PMD: the same set as 0.135.0, each byte-identical
        Set<String> ble = new TreeSet<>();
        for (Map.Entry<String, String> e : text.entrySet()) { String s = e.getValue(); if (s.contains("BluetoothGatt") || s.contains("writeCharacteristic") || s.contains("PolarPmd")) ble.add(e.getKey()); }
        Set<String> bleWant = new TreeSet<>(); for (String[] r : BLE) bleWant.add(r[0]);
        T.eq("the files with BluetoothGatt / writeCharacteristic / PolarPmd are 0.135.0's", bleWant, ble);
        for (String[] r : BLE) T.eq(r[0] + " byte-identical to 0.135.0 (SHA-256)", r[1], new File(dir, r[0]).isFile() ? sha(new File(dir, r[0])) : "missing");
        // review 136H (F4): the Android Bluetooth API users: the same set as 0.135.0, each pinned
        for (String[] r : BT_API) T.eq(r[0] + " byte-identical to 0.135.0 (SHA-256)", r[1], new File(dir, r[0]).isFile() ? sha(new File(dir, r[0])) : "missing");
        Set<String> btu = new TreeSet<>(); Pattern btp = Pattern.compile("android\\.bluetooth\\.|Bluetooth(Adapter|Device|Manager)");
        for (Map.Entry<String, String> e : text.entrySet()) if (btp.matcher(codeOf(e.getValue())).find()) btu.add(e.getKey());
        T.eq("the files that use the Android Bluetooth API are 0.135.0's", new TreeSet<>(java.util.Arrays.asList(BT_USERS)), btu);
        Set<String> pinned = new TreeSet<>(); for (String[][] g : new String[][][] { BLE, STRAP_CMD, BT_API }) for (String[] r : g) pinned.add(r[0]);
        T.ok("every Android Bluetooth API file is pinned by SHA-256", pinned.containsAll(btu));

        // 3. no new opcode bytes: every strap-command file byte-identical, and no other file builds or sends a strap command
        for (String[] r : STRAP_CMD) T.eq(r[0] + " byte-identical to 0.135.0 (SHA-256)", r[1], new File(dir, r[0]).isFile() ? sha(new File(dir, r[0])) : "missing");
        Set<String> pu = new TreeSet<>(), cs = new TreeSet<>();
        Pattern send = Pattern.compile("void\\s+send\\s*\\(\\s*int\\s+cmd");
        for (Map.Entry<String, String> e : text.entrySet()) {
            String code = codeOf(e.getValue());
            if (!e.getKey().equals("Protocol.java") && Pattern.compile("(^|[^A-Za-z0-9_])Protocol\\.").matcher(code).find()) pu.add(e.getKey());
            if (send.matcher(code).find()) cs.add(e.getKey());
        }
        T.eq("the files that use Protocol are 0.135.0's", new TreeSet<>(java.util.Arrays.asList(PROTOCOL_USERS)), pu);
        T.eq("the files that declare a strap send(int cmd, ...) are 0.135.0's", new TreeSet<>(java.util.Arrays.asList(CMD_SENDERS)), cs);
        for (String n : H10_FILES) {
            String s = text.get(n);
            T.ok(n + " exists", s != null);
            if (s == null) continue;
            for (String bad : new String[] { "Protocol.", "PolarPmd", "START_ECG", "STOP_ECG", "writeCp", "BluetoothGatt", "writeCharacteristic", "BluetoothAdapter", "connectGatt", "puffinFrame", "(byte)" })
                T.ok(n + ": no '" + bad + "'", !s.contains(bad));
        }

        // 4. the new classes: only existing PolarH10 statics, its fields only read, PolarH10.start only through H10Control (copy A)
        Set<String> ok = new TreeSet<>(java.util.Arrays.asList(POLAR_OK));
        Pattern use = Pattern.compile("PolarH10\\.([A-Za-z_]+)");
        for (String n : new String[] { "H10Control.java", "H10Panel.java", "LeadRun.java", "LeadPull.java" }) {
            String code = codeOf(text.get(n));
            Matcher m = use.matcher(code); Set<String> got = new TreeSet<>();
            while (m.find()) got.add(m.group(1));
            got.removeAll(ok);
            T.ok(n + ": only existing PolarH10 members " + got, got.isEmpty());
        }
        Pattern assign = Pattern.compile("PolarH10\\.[A-Za-z_]+\\s*(=[^=]|\\+=|-=|\\+\\+|--)");
        for (Map.Entry<String, String> e : text.entrySet()) {
            if (e.getKey().equals("DayLogActivity.java")) continue;
            T.ok(e.getKey() + ": writes no PolarH10 field", !assign.matcher(codeOf(e.getValue())).find());
        }
        T.eq("H10Panel starts the H10 only through H10Control", 0, count(codeOf(text.get("H10Panel.java")), "PolarH10.start"));
        String ctl = codeOf(text.get("H10Control.java"));
        T.eq("H10Control: one PolarH10.start call", 1, count(ctl, "PolarH10.start("));
        int gate = ctl.indexOf("if (CopyB.B) {"), onm = ctl.indexOf("onMain(new Runnable()"), st = ctl.indexOf("PolarH10.start(app);");
        T.ok("H10Control.start: copy B / C return before anything is started (log line only)", gate > 0 && onm > gate && st > onm && ctl.substring(gate, onm).contains("return;"));
        T.ok("H10Control.start: no start while the Bluetooth permission is missing", ctl.indexOf("essentialMissing(app)", onm) > 0 && ctl.indexOf("essentialMissing(app)", onm) < st);
        T.ok("H10Panel: the Day logger's permissions and request code (PolarH10.missingPermissions, 51)", text.get("H10Panel.java").contains("a.requestPermissions(PolarH10.missingPermissions(a), PERM_REQ);") && text.get("H10Panel.java").contains("static final int PERM_REQ = 51;"));
        T.ok("H10Panel: the tick is removed when the card leaves the screen", text.get("H10Panel.java").contains("@Override public void onViewDetachedFromWindow(View v) { h.removeCallbacks(tick[0]); }"));

        // 5. the pure classes stay pure and write no file
        for (String n : new String[] { "H10Slice.java", "H10Clock.java" }) {
            String s = text.get(n);
            T.ok(n + " has no android. reference", !Pattern.compile("(^|[^A-Za-z0-9_.\"/])android\\.[a-z]+\\.[A-Z*]", Pattern.MULTILINE).matcher(s).find());
            T.ok(n + " writes no file (no FileOutputStream / FileWriter / Files.write / delete / renameTo)", !s.contains("FileOutputStream") && !s.contains("FileWriter") && !s.contains("Files.write") && !s.contains(".delete(") && !s.contains(".renameTo("));
        }

        // 6. LeadRun and LeadPull keep what they did
        String lr = text.get("LeadRun.java"), lp = text.get("LeadPull.java");
        T.ok("LeadRun: a run still turns 'H10 with each reading' off (forceSettings)", lr.contains("e.putInt(\"ecg_liveraw_mode\", 1).putBoolean(\"ecg_tail\", true).putBoolean(\"ecg_view500\", true).putBoolean(\"h10_with_reading\", false).putLong(SAVED_MS, now);"));
        int g = lr.indexOf("if (!CopyB.B) {      // 0.136.0 (H10)"), n1 = lr.indexOf("\"lead_h10_recording\""), n2 = lr.indexOf("\"lead_h10_status\""), n3 = lr.indexOf("\"lead_h10_file\"");
        T.ok("LeadRun: the three H10 notes, in copy A only, on their own thread", g > 0 && n1 > g && n2 > g && n3 > g && lr.indexOf("\"lead-h10\"", g) > n3);
        T.ok("LeadPull: the copies' zips are still copied unchanged", lp.contains("z.putNextEntry(new ZipEntry(l + \"/\" + zn));") && lp.contains("int r; while ((r = in.read(buf)) > 0) { z.write(buf, 0, r); n += r; }"));
        int hp = lp.indexOf("if (!CopyB.B) { String hl = h10Part(z, k);"), rb = lp.indexOf("z.putNextEntry(new ZipEntry(\"run_bundle.txt\"));"), loop = lp.indexOf("z.putNextEntry(new ZipEntry(l + \"/\" + zn));");
        T.ok("LeadPull: H10/ only in copy A, after the copies' zips, before run_bundle.txt", hp > loop && rb > hp && loop > 0);
        T.ok("LeadPull: the stored (no compression) level is put back after H10/", lp.contains("} finally { z.setLevel(Deflater.NO_COMPRESSION); }"));
        // review 136H: the H10 glue of LeadPull and the permission gate (mutations that survived the first version)
        int hpd = lp.indexOf("private static String h10Part(");
        T.ok("LeadPull.h10Part: the slice window runs from the shared start to the run end (t0 = k.triAt, t1)", hpd > 0 && lp.indexOf("H10Slice.sliceDir(k.app.getExternalFilesDir(null), k.triAt, t1, bo, true);", hpd) > hpd);
        // 0.143.0 H10ZIP: the switch to the default deflate level before the H10/ entries is gone (on the phone it left the slice entry unreadable in every bundle of 16 Dec);
        // the 'before the zip writes' anchor is now the slice entry itself (was the removed setLevel line)
        T.ok("LeadPull: no switch to the default deflate level any more (0.143.0 H10ZIP)", !lp.contains("setLevel(Deflater.DEFAULT_COMPRESSION)"));
        int tr = lp.indexOf("        try {\n            java.io.ByteArrayOutputStream bo", hpd), ca = tr < 0 ? -1 : lp.indexOf("} catch (Throwable t) {", tr), sl = lp.indexOf("if (slice != null) { z.putNextEntry(new ZipEntry(\"H10/\" + name));", hpd);
        T.ok("LeadPull.h10Part: slice and fit inside try / catch (Throwable), before the zip writes", tr > hpd && ca > tr && sl > ca);
        // 0.143.0 H10ZIP: the H10/ entries are written while the stream is at NO_COMPRESSION: the only setLevel calls are the stored level before the pull loop and h10Part's finally reset after the H10/ entries
        String lpc = codeOf(lp);
        T.eq("LeadPull: exactly two setLevel calls in the code (0.143.0 H10ZIP)", 2, count(lpc, "setLevel("));
        T.eq("LeadPull: both setLevel calls set the stored level (0.143.0 H10ZIP)", 2, count(lpc, "z.setLevel(Deflater.NO_COMPRESSION);"));
        int lv0 = lp.indexOf("z.setLevel(Deflater.NO_COMPRESSION);      // the pulls are zips already"), h10e = lp.indexOf("z.putNextEntry(new ZipEntry(\"H10/h10_run.txt\"));", hpd), fin = lp.indexOf("} finally { z.setLevel(Deflater.NO_COMPRESSION); }", hpd);
        T.ok("LeadPull: stored level set before the pull loop; no setLevel between it and the H10/ entries except the finally reset after them (0.143.0 H10ZIP)",
                lv0 > 0 && lv0 < loop && sl > hpd && h10e > sl && fin > h10e && lp.indexOf("setLevel(", lv0 + "z.setLevel(".length()) == fin + "} finally { z.".length() && lp.indexOf("setLevel(", fin + "} finally { z.".length() + 1) < 0);
        T.ok("LeadPull.after: the home copy keeps its stop time for the H10 slice", lp.contains("o.state = LeadCue.WAIT; o.endMs = System.currentTimeMillis(); }"));
        String ctlRaw = text.get("H10Control.java"); int onr = ctlRaw.indexOf("onMain(new Runnable()"), str = ctlRaw.indexOf("PolarH10.start(app);"), gr = ctlRaw.indexOf("if (!miss.isEmpty()) {", onr);
        T.ok("H10Control.start: returns while the Bluetooth permission is missing", onr > 0 && gr > onr && gr < str && ctlRaw.substring(gr, str).contains("return; }"));
        // review 136H (F5): stop is copy A only (B / C: a log line and return before anything is stopped)
        int sd = ctlRaw.indexOf("static void stop(Context c) {"), sg = sd < 0 ? -1 : ctlRaw.indexOf("if (CopyB.B) {", sd), som = sd < 0 ? -1 : ctlRaw.indexOf("onMain(new Runnable()", sd), sps = sd < 0 ? -1 : ctlRaw.indexOf("PolarH10.stop();", sd);
        T.ok("H10Control.stop: copy B / C return before anything is stopped (log line only)", sd > 0 && sg > sd && som > sg && sps > som && ctlRaw.substring(sg, som).contains("H10_CONTROL stop ignored") && ctlRaw.substring(sg, som).contains("return; }"));
        // review 136H (F6, F1): the slice buffer sized up front and written without a copy; the fit over the wide window with the lateness over the slice window
        T.ok("LeadPull.h10Part: the slice buffer is sized for the window and written out without a copy", lp.contains("new java.io.ByteArrayOutputStream(H10Slice.bytesHint(k.triAt, t1));") && lp.contains("slice.writeTo(z);") && !lp.contains("bo.toByteArray()"));
        T.ok("LeadPull.h10Part: the clock fit's lateness over the slice window", lp.contains("H10Clock.fit(r.phone, r.ns, r.n, r.lo, r.hi)"));

        // 7. project rules
        T.ok("no INTERNET permission", !T.text("app/src/main/AndroidManifest.xml").contains("android.permission.INTERNET"));
        T.eq("GoldenTest.java unchanged", GOLDEN_TEST_SHA, sha(T.repo("app/src/test/java/com/noop/mgecg/GoldenTest.java")));
        // was: T.eq("golden.txt unchanged", GOLDEN_TXT_SHA, sha(T.repo("app/src/test/java/com/noop/mgecg/golden.txt")));      // 0.155.0 PINS (was)
        T.eq("golden.txt unchanged", GOLDEN_TXT_SHA, UpdateCheckTest.sha(UpdateCheckTest.golden155(T.text("app/src/test/java/com/noop/mgecg/golden.txt")).getBytes(java.nio.charset.StandardCharsets.UTF_8)));      // 0.155.0 PINS
        System.exit(T.done());
    }

    /** The code of a file: comment lines and // tails dropped, string literals emptied (as NoDeleteGuardTest.code, line by line). */
    static String codeOf(String s) {
        if (s == null) return "";
        StringBuilder o = new StringBuilder(); for (String ln : s.split("\n", -1)) o.append(NoDeleteGuardTest.code(ln)).append('\n'); return o.toString();
    }
    static int count(String s, String sub) { int n = 0, i = 0; while ((i = s.indexOf(sub, i)) >= 0) { n++; i += sub.length(); } return n; }
}
