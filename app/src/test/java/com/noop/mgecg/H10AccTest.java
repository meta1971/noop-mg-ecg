package com.noop.mgecg;
// FILE VERSION 0.145.0 (17 Dec 2026): (COPYH) renewed on purpose: the two reads of DayLogActivity.java go through UpdateCheckTest.un145 first (copy H's two guard lines, checked by Build145Test), so the 0.135.0 / 0.137.0 pins stand.
// FILE VERSION 0.142.0 (16 Dec 2026): the pinned files are read with the 0.142.0 lines taken out first (UpdateCheckTest.bytes142: DayLog, MainActivity, SummaryExport, HealthActivity); no pin value changed.
// FILE VERSION 0.141.0 (16 Dec 2026): DayLog.java pin renewed on purpose for NIGHT_RULE 15 (0.141.0 BREATHV2: night breathing by NIGHTBR167 M1); NightBreathFuseTest.unv2 strips it back to the BREATHFUSE file (915464655d...); nothing else changed.
// FILE VERSION 0.141.0 (15 Dec 2026): DayLog.java pin renewed on purpose for NIGHT_RULE 14 (0.141.0 BREATHFUSE: night breathing with wrist-gravity windows); NightBreathFuseTest strips it back to the 0.140.0 file; nothing else changed.
// FILE VERSION 0.140.0 (15 Dec 2026): the recorder checks read DayLogActivity.java with the 0.140.0 H10RETRY insertions taken out first (H10RetryTest checks them); the MainActivity.java pin renewed on purpose for the RAWCAP insertions (RawCaptureTest strips them back to 5dfd16e8...); nothing else changed.
// FILE VERSION 0.139.0 (14 Dec 2026): the 0.135.0 comparison of DayLogActivity.java takes the 0.139.0 H10REC insertions out first (H10RecTest checks them); nothing else changed.
// FILE VERSION 0.138.0 (14 Dec 2026): DayLog.java pin renewed on purpose for NIGHT_RULE 13 (night split fix); nothing else changed.

// FILE VERSION 0.137.0 (13 Dec 2026, H10 accelerometer): NEW. The Polar H10 accelerometer of 0.137.0 (the owner's request of 13 Dec 15:09): H10Acc's command bytes, the settings reply (an H10 offering
// 25 / 50 / 100 / 200 Hz and 2 / 4 / 8 G -> 25 Hz, 16 bit, 8 G; refused, missing, cut short, odd setting types), the data frames (16 / 8 / 24-bit, cut frames, compressed and unknown frame
// types; fixed-seed fuzz: nothing throws), per-sample times (the ECG writer's rule), the CSV lines and the file size per night; the recorder's ACC steps (a refusal, a failed write or a missing
// reply never touches the ECG); and source guards of the recorder (DayLogActivity.java): the change is insertions only (stripping them gives 0.135.0's file byte for byte, SHA-256), every
// inserted line in an old path is gated by the setting or does nothing without an ACC file (OFF = the old recorder), the ACC steps never stop / restart / reconnect the ECG, the setting
// (default ON, prefs h10 / acc) in the H10 section; the ACC file reaches the archive, the backup mirror and the export as the ECG file does; and the strap side is byte-identical (SHA-256).

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;
import java.util.TimeZone;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class H10AccTest {
    private H10AccTest() {}

    static final String SRC = "app/src/main/java/com/noop/mgecg/";
    /** SHA-256 of DayLogActivity.java in 0.135.0 (b135; = H10FreezeTest's pin before 0.137.0): the file with every 0.137.0 ACC insertion stripped must be exactly this. */
    static final String DAYLOG_0135_SHA = "a9c055a268759ed717d04b96e3fa7c736383009e3e4af37c9da08c2af7e84016";
    /** The strap side (WHOOP BLE, strap commands and probes, the strap's capture and events, the day log's stored formats, the ECG analysis), SHA-256 as in the staged 0.137.0 tree
     *  (0.136.0 main 5a66688 + StrapEvents of 0.137.0). The H10 accelerometer touches none of them. Renew a hash only on purpose, with a comment saying why. */
    static final String[][] STRAP_SIDE = {
        { "MainActivity.java", "66ea9fb1d6b89a7ec8bb77a3e687a8906f1bffc95522d321b2c4afcf206aad43" },      // 0.140.0: renewed on purpose: the timed raw motion capture, insertions tagged '0.140.0 RAWCAP' only (RawCaptureTest strips them back to 5dfd16e8...)
        { "Protocol.java", "f4852f0b62dd395af0dbe65259b7a6073612088407d30157451a7e578293ea5f" },
        { "StrapLock.java", "0917e3b1b14671f955d920155d98dc0738ac33da6368a5cdbb011628269b646c" },
        { "StrapEvents.java", "74104b96801f0a072411682faeaaa9f565abf89e11d492be2d0c643a2a9199ec" },
        { "StrapData.java", "8624c7259f8de5538ee2ad4cad81f3ceb3aa6fdf0b742b153d48cf1c8a2827ef" },
        { "StrapDecode.java", "6a4c14246ac5da87473150c141f2c79704b20b11cf2ef201efdd29e1f361a485" },
        { "StrapRestart.java", "f36d4fc2d17cba849fdfd3004ef9fc8359edd7bdafbd568326d05f8c5741178b" },
        { "StrapConfigScan.java", "df1740bcdd3a7a17fc793b68d8985a77942f845212eeaf9eb00aa96357aeaf6f" },
        { "AfeReadProbe.java", "d6373b9bf5f2f5426c521d399d66a6dbd1d5beab9bae1b1e5b89afb56ebcfcc8" },
        { "InReadingProbe.java", "1c1b617089d6073cc126568eb1593f253efbe886a91ec78ce74c7031bea3aa7e" },
        { "OpcodeReadProbe.java", "75ca4cc3d4c3a4291f58e46f195f23a6136d8c5a1aae5cb3c5d03449edab54ef" },
        { "BtRecovery.java", "558dfd3d211aa645e4e1d926f1121828c4f016238cc32b3b6e24d1e0e7fcef34" },
        { "DayLog.java", "d0eaaa4cecaef1bbd4041fe33387cf2d751cd88973e1e14626a82fed6caf04e9" },      // 0.141.0 BREATHV2: renewed on purpose: NIGHT_RULE 15 only (NightBreathFuseTest.unv2 strips it back to 915464655d..., then unfuse to ae78bffb...); before: 0.141.0 BREATHFUSE NIGHT_RULE 14 (915464655d...)
        { "EcgR16Analyzer.java", "85def352d8278cc16d435827473b09e4d838d84a622a5fc48e61957cce857315" },
    };

    static byte[] b(int... v) { byte[] o = new byte[v.length]; for (int i = 0; i < v.length; i++) o[i] = (byte) v[i]; return o; }
    static String hex(byte[] v) { StringBuilder s = new StringBuilder(); for (byte x : v) { if (s.length() > 0) s.append(' '); s.append(String.format("%02X", x & 255)); } return s.toString(); }
    static String sha(byte[] d) throws Exception { StringBuilder s = new StringBuilder(); for (byte x : MessageDigest.getInstance("SHA-256").digest(d)) s.append(String.format("%02x", x & 255)); return s.toString(); }

    /** An ACC data frame: 02, the 8-byte time, the frame type, then the payload. */
    static byte[] frame(long ts, int ft, byte[] payload) {
        byte[] o = new byte[10 + payload.length]; o[0] = 0x02;
        for (int k = 0; k < 8; k++) o[1 + k] = (byte) (ts >>> (8 * k));
        o[9] = (byte) ft; System.arraycopy(payload, 0, o, 10, payload.length); return o;
    }
    static byte[] le(int v, int bytes) { byte[] o = new byte[bytes]; for (int k = 0; k < bytes; k++) o[k] = (byte) (v >> (8 * k)); return o; }
    static byte[] cat(byte[]... p) { int n = 0; for (byte[] x : p) n += x.length; byte[] o = new byte[n]; int k = 0; for (byte[] x : p) { System.arraycopy(x, 0, o, k, x.length); k += x.length; } return o; }

    public static void main(String[] a) throws Exception {
        T.suite("H10AccTest");
        commands();
        settings();
        frames();
        timesAndCsv();
        steps();
        recorderSource();
        keeping();
        strapSide();
        System.exit(T.done());
    }

    // ------------------------------------------------------------------ 1. command bytes
    static void commands() {
        T.eq("settings request = 01 02", "01 02", hex(H10Acc.GET_SETTINGS));
        T.eq("stop ACC = 03 02", "03 02", hex(H10Acc.STOP));
        T.eq("start 25 Hz / 16 bit / 2 G", "02 02 00 01 19 00 01 01 10 00 02 01 02 00", hex(H10Acc.start(25, 16, 2)));
        T.eq("start 200 Hz / 16 bit / 8 G (Polar's own example)", "02 02 00 01 C8 00 01 01 10 00 02 01 08 00", hex(H10Acc.start(200, 16, 8)));
        T.eq("start: values above 255 little-endian", "02 02 00 01 A0 01 01 01 18 00 02 01 10 00", hex(H10Acc.start(416, 24, 16)));
        T.eq("the ECG start is unchanged (130 Hz, 14 bit)", "02 00 00 01 82 00 01 01 0E 00", hex(PolarPmd.START_ECG));
        T.eq("the ECG stop is unchanged", "03 00", hex(PolarPmd.STOP_ECG));
        T.eq("ACC is measurement type 2", 2, H10Acc.TYPE);
        T.ok("every ACC command names type 2 in byte 1 (never the ECG's 0)", H10Acc.GET_SETTINGS[1] == 2 && H10Acc.STOP[1] == 2 && H10Acc.start(25, 16, 2)[1] == 2);
    }

    // ------------------------------------------------------------------ 2. the settings reply
    static final byte[] H10_REPLY = b(0xF0, 0x01, 0x02, 0x00, 0x00, 0x00, 0x04, 0x19, 0x00, 0x32, 0x00, 0x64, 0x00, 0xC8, 0x00, 0x01, 0x01, 0x10, 0x00, 0x02, 0x03, 0x02, 0x00, 0x04, 0x00, 0x08, 0x00);

    static void settings() {
        H10Acc.Settings s = H10Acc.parseSettings(H10_REPLY);
        T.ok("H10 reply parsed", s != null && s.ok() && !s.truncated);
        T.eq("rates 25 50 100 200", Arrays.asList(25, 50, 100, 200), s.rates);
        T.eq("resolutions 16", Arrays.asList(16), s.resolutions);
        T.eq("ranges 2 4 8", Arrays.asList(2, 4, 8), s.ranges);
        T.eq("chosen: 25 Hz, 16 bit, 8 G", "[25, 16, 8]", Arrays.toString(H10Acc.choose(s)));
        T.eq("described for the log", "rates 25 50 100 200 Hz, resolutions 16 bit, ranges 2 4 8 G", H10Acc.describe(s));
        T.eq("cfgText", "25 Hz, 16 bit, 8 G", H10Acc.cfgText(H10Acc.choose(s)));
        // order does not matter; the lowest rate at or above 25 Hz, the smallest range
        H10Acc.Settings s2 = H10Acc.parseSettings(b(0xF0, 0x01, 0x02, 0x00, 0x00, 0x02, 0x03, 0x08, 0x00, 0x04, 0x00, 0x02, 0x00, 0x00, 0x04, 0xC8, 0x00, 0x64, 0x00, 0x32, 0x00, 0x19, 0x00, 0x01, 0x01, 0x10, 0x00));
        T.eq("shuffled reply: still 25 / 16 / 8", "[25, 16, 8]", Arrays.toString(H10Acc.choose(s2)));
        T.eq("no 25: 50 Hz", 50, H10Acc.choose(withRates(50, 100, 200))[0]);
        T.eq("26 and 52: 26 Hz (the lowest at or above 25)", 26, H10Acc.choose(withRates(52, 26))[0]);
        T.eq("only below 25: the highest offered", 20, H10Acc.choose(withRates(10, 20))[0]);
        H10Acc.Settings r8 = withRates(25); r8.resolutions.add(8); r8.resolutions.add(24);
        T.eq("16 bit not offered: the first offered", 8, H10Acc.choose(r8)[1]);
        H10Acc.Settings r16 = withRates(25); r16.resolutions.add(24); r16.resolutions.add(16);
        T.eq("16 bit offered among others: 16", 16, H10Acc.choose(r16)[1]);
        H10Acc.Settings g = withRates(25); g.ranges.add(8); g.ranges.add(4); g.ranges.add(16);
        T.eq("ranges 8 4 16: 8 G (largest up to 8)", 8, H10Acc.choose(g)[2]);
        H10Acc.Settings g2 = withRates(25); g2.ranges.add(16); g2.ranges.add(32);
        T.eq("ranges 16 32 only: 16 G (smallest when none <= 8)", 16, H10Acc.choose(g2)[2]);
        H10Acc.Settings g3 = withRates(25); g3.ranges.add(2); g3.ranges.add(4);
        T.eq("ranges 2 4: 4 G", 4, H10Acc.choose(g3)[2]);
        T.eq("a setting not listed takes its default (range 8 G, 16 bit)", "[25, 16, 8]", Arrays.toString(H10Acc.choose(withRates(25))));
        // refused / missing / not this reply
        H10Acc.Settings ref = H10Acc.parseSettings(b(0xF0, 0x01, 0x02, 0x03));
        T.ok("refused reply: status 3, not ok", ref != null && ref.status == 3 && !ref.ok());
        T.eq("refused: the defaults 25 / 16 / 8", "[25, 16, 8]", Arrays.toString(H10Acc.choose(ref)));
        T.eq("no reply: the defaults 25 / 16 / 8", "[25, 16, 8]", Arrays.toString(H10Acc.choose(null)));
        T.ok("the ECG's settings reply (type 0) is not this reply", H10Acc.parseSettings(b(0xF0, 0x01, 0x00, 0x00, 0x00, 0x00, 0x01, 0x82, 0x00)) == null);
        T.ok("a start reply (op 2) is not this reply", H10Acc.parseSettings(b(0xF0, 0x02, 0x02, 0x00, 0x00)) == null);
        T.ok("not a control-point reply", H10Acc.parseSettings(b(0x01, 0x01, 0x02, 0x00)) == null);
        T.ok("null and short", H10Acc.parseSettings(null) == null && H10Acc.parseSettings(b(0xF0, 0x01, 0x02)) == null);
        H10Acc.Settings bare = H10Acc.parseSettings(b(0xF0, 0x01, 0x02, 0x00));
        T.ok("ok reply without settings: empty lists, defaults", bare != null && bare.ok() && bare.rates.isEmpty() && Arrays.toString(H10Acc.choose(bare)).equals("[25, 16, 8]"));
        // cut short, odd types
        H10Acc.Settings cut = H10Acc.parseSettings(Arrays.copyOf(H10_REPLY, 24));
        T.ok("cut inside the ranges: rates and resolutions kept, ranges dropped, marked", cut != null && cut.truncated && cut.rates.size() == 4 && cut.resolutions.size() == 1 && cut.ranges.isEmpty());
        T.eq("cut: range takes its default", "[25, 16, 8]", Arrays.toString(H10Acc.choose(cut)));
        H10Acc.Settings odd = H10Acc.parseSettings(b(0xF0, 0x01, 0x02, 0x00, 0x00, 0x04, 0x01, 0x03, 0x05, 0x01, 0x00, 0x00, 0x80, 0x3F, 0x00, 0x02, 0x32, 0x00, 0x19, 0x00, 0x02, 0x01, 0x08, 0x00));
        T.ok("channels (1 byte) and factor (4 bytes) are stepped over", odd != null && !odd.truncated && odd.rates.equals(Arrays.asList(50, 25)) && odd.ranges.equals(Arrays.asList(8)));
        H10Acc.Settings unk = H10Acc.parseSettings(b(0xF0, 0x01, 0x02, 0x00, 0x00, 0x00, 0x01, 0x19, 0x00, 0x09, 0x01, 0x10, 0x00, 0x02, 0x01, 0x02, 0x00));
        T.ok("an unknown setting type ends the list (what came before is kept)", unk != null && unk.truncated && unk.rates.equals(Arrays.asList(25)) && unk.ranges.isEmpty());
        H10Acc.Settings zero = H10Acc.parseSettings(b(0xF0, 0x01, 0x02, 0x00, 0x00, 0x00, 0x02, 0x00, 0x00, 0x32, 0x00));
        T.ok("a rate of 0 is not taken", zero != null && zero.rates.equals(Arrays.asList(50)));
        T.eq("field sizes (Polar's table)", "2 2 2 4 1 4 16 -1", H10Acc.fieldSize(0) + " " + H10Acc.fieldSize(1) + " " + H10Acc.fieldSize(2) + " " + H10Acc.fieldSize(3) + " " + H10Acc.fieldSize(4) + " " + H10Acc.fieldSize(5) + " " + H10Acc.fieldSize(6) + " " + H10Acc.fieldSize(7));
        // fuzz: never throws, every choice is positive
        Random rnd = new Random(137L); int thrown = 0, badChoice = 0;
        for (int it = 0; it < 30000; it++) {
            byte[] v = new byte[rnd.nextInt(40)]; rnd.nextBytes(v);
            if (v.length >= 3 && rnd.nextBoolean()) { v[0] = (byte) 0xF0; v[1] = 1; v[2] = 2; if (v.length > 3 && rnd.nextBoolean()) v[3] = 0; }
            try { H10Acc.Settings x = H10Acc.parseSettings(v); int[] c = H10Acc.choose(x); if (c[0] <= 0 || c[1] <= 0 || c[2] <= 0) badChoice++; H10Acc.describe(x); }
            catch (Throwable t) { thrown++; }
        }
        T.eq("settings fuzz (30,000 fixed-seed replies): nothing throws", 0, thrown);
        T.eq("settings fuzz: every choice positive", 0, badChoice);
    }

    static H10Acc.Settings withRates(int... r) {
        H10Acc.Settings s = new H10Acc.Settings(); s.status = 0; for (int x : r) s.rates.add(x); return s;
    }

    // ------------------------------------------------------------------ 3. data frames
    static final long TS = 850123456789012345L;

    static void frames() {
        byte[] p16 = cat(le(-1000, 2), le(15, 2), le(987, 2), le(32767, 2), le(-32768, 2), le(0, 2));
        H10Acc.Frame f = H10Acc.parse(frame(TS, 0x01, p16));
        T.ok("16-bit frame: ok, 2 samples, 16 bit", f.why == H10Acc.OK && f.n == 2 && f.bits == 16 && f.extra == 0 && f.frameType == 1);
        T.eq("16-bit: time of the last sample", TS, f.tsNs);
        T.eq("16-bit: x y z", "-1000 15 987 | 32767 -32768 0", f.x[0] + " " + f.y[0] + " " + f.z[0] + " | " + f.x[1] + " " + f.y[1] + " " + f.z[1]);
        H10Acc.Frame f8 = H10Acc.parse(frame(TS, 0x00, b(0x80, 0x7F, 0xFF, 0x01, 0x00, 0xFE)));
        T.ok("8-bit frame: ok, 2 samples", f8.why == H10Acc.OK && f8.n == 2 && f8.bits == 8);
        T.eq("8-bit: x y z signed", "-128 127 -1 | 1 0 -2", f8.x[0] + " " + f8.y[0] + " " + f8.z[0] + " | " + f8.x[1] + " " + f8.y[1] + " " + f8.z[1]);
        H10Acc.Frame f24 = H10Acc.parse(frame(TS, 0x02, cat(le(-8388608, 3), le(8388607, 3), le(-2, 3))));
        T.ok("24-bit frame: ok, 1 sample", f24.why == H10Acc.OK && f24.n == 1 && f24.bits == 24);
        T.eq("24-bit: x y z signed", "-8388608 8388607 -2", f24.x[0] + " " + f24.y[0] + " " + f24.z[0]);
        H10Acc.Frame cut = H10Acc.parse(Arrays.copyOf(frame(TS, 0x01, p16), 10 + 6 + 4));
        T.ok("cut frame: the whole samples only, the rest counted", cut.why == H10Acc.OK && cut.n == 1 && cut.extra == 4 && cut.x[0] == -1000);
        T.eq("head only (10 bytes): too short", H10Acc.SHORT, H10Acc.parse(frame(TS, 0x01, new byte[0])).why);
        T.eq("5 bytes of a sample: too short", H10Acc.SHORT, H10Acc.parse(frame(TS, 0x01, new byte[5])).why);
        T.eq("under 10 bytes: too short", H10Acc.SHORT, H10Acc.parse(b(0x02, 1, 2, 3)).why);
        T.eq("empty: too short", H10Acc.SHORT, H10Acc.parse(new byte[0]).why);
        T.eq("null: too short", H10Acc.SHORT, H10Acc.parse(null).why);
        byte[] ecg = frame(TS, 0x00, new byte[9]); ecg[0] = 0x00;
        T.eq("an ECG frame (type 0) is not ACC", H10Acc.NOT_ACC, H10Acc.parse(ecg).why);
        T.eq("compressed 0x80: not decoded", H10Acc.COMPRESSED, H10Acc.parse(frame(TS, 0x80, new byte[30])).why);
        T.eq("compressed 0x81: not decoded", H10Acc.COMPRESSED, H10Acc.parse(frame(TS, 0x81, new byte[30])).why);
        T.eq("frame type 3: unknown", H10Acc.UNKNOWN, H10Acc.parse(frame(TS, 0x03, new byte[30])).why);
        T.ok("whyText for every reason", H10Acc.whyText(H10Acc.COMPRESSED).contains("compressed") && H10Acc.whyText(H10Acc.SHORT).equals("too short") && H10Acc.whyText(H10Acc.NOT_ACC).contains("not an ACC"));
        T.ok("an ACC frame never decodes as ECG (the ECG parser checks byte 0)", PolarPmd.parseEcg(frame(TS, 0x00, new byte[30])) == null);
        byte[] e3 = frame(TS, 0x00, cat(le(-5, 3), le(1200, 3))); e3[0] = 0x00;
        PolarPmd.Ecg pe = PolarPmd.parseEcg(e3);
        T.ok("the ECG parser itself is unchanged (2 samples, -5 / 1200 uV)", pe != null && pe.uv.length == 2 && pe.uv[0] == -5 && pe.uv[1] == 1200 && pe.tsNs == TS);
        // fuzz: never throws; an OK frame accounts for every byte
        Random rnd = new Random(2602L); int thrown = 0, badCount = 0, oks = 0;
        for (int it = 0; it < 50000; it++) {
            byte[] v = new byte[rnd.nextInt(300)]; rnd.nextBytes(v);
            if (v.length > 0 && rnd.nextInt(4) > 0) v[0] = 0x02;
            if (v.length > 9 && rnd.nextBoolean()) v[9] = (byte) rnd.nextInt(3);
            try {
                H10Acc.Frame x = H10Acc.parse(v);
                if (x.why == H10Acc.OK) { oks++; int per = 3 * (x.bits / 8); if (10 + x.n * per + x.extra != v.length || x.n < 1 || x.x.length != x.n) badCount++; H10Acc.rows(1L, x, 25); }
                else if (x.n != 0) badCount++;
            } catch (Throwable t) { thrown++; }
        }
        T.eq("frame fuzz (50,000 fixed-seed frames): nothing throws", 0, thrown);
        T.eq("frame fuzz: every OK frame = head + whole samples + rest; others have no samples", 0, badCount);
        T.ok("frame fuzz: OK frames were among them (" + oks + ")", oks > 10000);
    }

    // ------------------------------------------------------------------ 4. per-sample times, CSV lines, file names, size
    static void timesAndCsv() {
        T.eq("sample time: the last sample at the frame time", TS, H10Acc.sampleNs(TS, 36, 35, 25));
        T.eq("sample time: 40 ms apart at 25 Hz", TS - 40000000L, H10Acc.sampleNs(TS, 36, 34, 25));
        T.eq("sample time: the first of 36 at 25 Hz", TS - 35L * 40000000L, H10Acc.sampleNs(TS, 36, 0, 25));
        boolean same = true; for (int i = 0; i < 73; i++) if (H10Acc.sampleNs(TS, 73, i, 130) != PolarPmd.sampleNs(TS, 73, i)) same = false;
        T.ok("the ECG writer's rule: at 130 Hz identical to PolarPmd.sampleNs", same);
        T.eq("header", "phone_ms,sample_time_ns,x_mg,y_mg,z_mg", H10Acc.HEADER);
        H10Acc.Frame f = H10Acc.parse(frame(TS, 0x01, cat(le(-1000, 2), le(15, 2), le(987, 2), le(3, 2), le(-4, 2), le(1001, 2))));
        H10Acc.restart155(); String rows = H10Acc.rows(1790000000123L, f, 25);      // 0.155.0 H10STAMP: a first frame at 25.6 a second (was 40 ms)
        T.eq("CSV lines: phone_ms of the arrival on every line, per-sample H10 time, x y z", "1790000000123," + (TS - 39062500L) + ",-1000,15,987\n1790000000123," + TS + ",3,-4,1001\n", rows);
        T.eq("CSV lines of a frame that is not OK: none", "", H10Acc.rows(1L, H10Acc.parse(b(0x02, 0x00)), 25));
        T.eq("pair name: h10_ecg_<s>.csv -> h10_acc_<s>.csv", "h10_acc_1797111907.csv", H10Acc.pairName("h10_ecg_1797111907.csv"));
        T.ok("pair name: anything else -> null", H10Acc.pairName("h10_rr_1797111907.csv") == null && H10Acc.pairName("h10_ecg_.csv") == null && H10Acc.pairName("h10_ecg_12a.csv") == null
                && H10Acc.pairName("h10_ecg_1797111907.csv.part") == null && H10Acc.pairName(null) == null && H10Acc.pairName("") == null);
        T.eq("pair name has the same second as H10Slice reads from the ECG name", H10Slice.stamp("h10_ecg_1797111907.csv"), KeepRules.stamp(H10Acc.pairName("h10_ecg_1797111907.csv")));
        // size per night: a lying / sitting chest (one axis near 1 g, the others within +-250 mG), 25 Hz, real-length times (13-digit phone ms, 18-digit H10 ns)
        Random rnd = new Random(25L); long bytes = 0; int nRows = 25 * 600;
        for (int i = 0; i < nRows / 25; i++) {
            byte[] p = new byte[25 * 6];
            for (int k = 0; k < 25; k++) { System.arraycopy(cat(le(rnd.nextInt(501) - 250, 2), le(rnd.nextInt(301) - 150, 2), le(980 + rnd.nextInt(41), 2)), 0, p, k * 6, 6); }
            bytes += H10Acc.rows(1790000000123L + i * 1000L, H10Acc.parse(frame(TS + i * 1000000000L, 0x01, p)), 25).length();
        }
        double perRow = bytes / (double) nRows, mbNight = perRow * 25 * 8 * 3600 / 1e6, mbDay = perRow * 25 * 86400 / 1e6;
        System.out.println(String.format(Locale.UK, "h10_acc size: %.1f bytes a row -> %.1f MB per 8-hour night, %.0f MB a day at 25 Hz (ECG at 130 Hz: about 390 MB a day)", perRow, mbNight, mbDay));
        T.ok("size: 40 to 56 bytes a row at 25 Hz (" + String.format(Locale.UK, "%.1f", perRow) + ")", perRow >= 40 && perRow <= 56);
        T.ok("size: 29 to 41 MB per 8-hour night (" + String.format(Locale.UK, "%.1f", mbNight) + ")", mbNight >= 29 && mbNight <= 41);
    }

    // ------------------------------------------------------------------ 5. the recorder's ACC steps: no outcome touches the ECG
    static void steps() {
        T.eq("settings reply ok -> start", H10Acc.START, H10Acc.afterReply(H10Acc.ASKED, 1, 0, false));
        T.eq("settings refused -> start with the defaults", H10Acc.START, H10Acc.afterReply(H10Acc.ASKED, 1, 3, false));
        T.eq("start ok -> on", H10Acc.ON, H10Acc.afterReply(H10Acc.SENT, 2, 0, false));
        T.eq("start refused -> failed (the recorder logs one line; ECG goes on)", H10Acc.FAILED, H10Acc.afterReply(H10Acc.SENT, 2, 6, false));
        T.eq("a refused RESTART of a running ACC keeps it on", H10Acc.ON, H10Acc.afterReply(H10Acc.SENT, 2, 6, true));
        int[] all = { H10Acc.IDLE, H10Acc.ASK, H10Acc.ASKED, H10Acc.START, H10Acc.SENT, H10Acc.ON, H10Acc.UNSURE, H10Acc.FAILED, H10Acc.STOPPED };
        int odd = 0;
        for (int st : all) for (int op = 0; op < 5; op++) for (int code = 0; code < 9; code++) {
            int n = H10Acc.afterReply(st, op, code, false);
            boolean awaited = (op == 1 && st == H10Acc.ASKED) || (op == 2 && st == H10Acc.SENT);
            if (!awaited && n != st) odd++;
            if (n < H10Acc.IDLE || n > H10Acc.STOPPED) odd++;
        }
        T.eq("a reply that is not awaited changes nothing; every result is a known step", 0, odd);
        T.eq("no settings reply in 3 s -> start with the defaults", H10Acc.START, H10Acc.afterTimeout(H10Acc.ASKED));
        T.eq("no start reply in 3 s -> unsure (frames written if they come)", H10Acc.UNSURE, H10Acc.afterTimeout(H10Acc.SENT));
        int same = 0; for (int st : all) if (st != H10Acc.ASKED && st != H10Acc.SENT && H10Acc.afterTimeout(st) == st) same++;
        T.eq("a timeout in any other step changes nothing", 7, same);
        Set<Integer> stop = new HashSet<>(); for (int st : all) if (H10Acc.stopNeeded(st)) stop.add(st);
        T.eq("STOP ACC is sent only after a start that was not refused", new HashSet<>(Arrays.asList(H10Acc.SENT, H10Acc.ON, H10Acc.UNSURE)), stop);
        T.ok("after a watchdog restart: ACC silent 9 s -> start again", H10Acc.restartAfterKick(H10Acc.ON, 9000L) && H10Acc.restartAfterKick(H10Acc.UNSURE, 8000L));
        T.ok("after a watchdog restart: ACC still sending -> left alone", !H10Acc.restartAfterKick(H10Acc.ON, 3000L));
        T.ok("after a watchdog restart: no ACC frame yet on an ON link -> start again", H10Acc.restartAfterKick(H10Acc.ON, -1L));
        T.ok("after a watchdog restart: a failed or idle ACC is not started again", !H10Acc.restartAfterKick(H10Acc.FAILED, 99999L) && !H10Acc.restartAfterKick(H10Acc.IDLE, -1L) && !H10Acc.restartAfterKick(H10Acc.STOPPED, -1L));
        // the status line: one line, never read as the ECG file line
        String ecgStatus = "RECORDING ECG\nrecorded 120 s (15600 samples) in this file\nlast data 0.3 s ago\nsignal GOOD (900 uV)\n%s\nfile h10_ecg_1765549000.csv";
        int bad = 0;
        for (int st : all) {
            String l = H10Acc.statusLine(st, 25, 1234L, st == H10Acc.ON, "start refused, code 6: x");
            if (l.contains("\n") || l.startsWith("file ") || !l.startsWith("accelerometer")) bad++;
            if (!H10Control.fileOf(String.format(ecgStatus, l)).equals("h10_ecg_1765549000.csv")) bad++;
        }
        T.eq("status line: one line starting 'accelerometer'; H10Control.fileOf still finds the ECG file", 0, bad);
        T.eq("status: on with a file", "accelerometer 25 Hz: 1234 samples in this file", H10Acc.statusLine(H10Acc.ON, 25, 1234L, true, ""));
        T.ok("status: failed says the ECG is not affected", H10Acc.statusLine(H10Acc.FAILED, 25, 0L, false, "start refused, code 3: not supported").equals("accelerometer not running (start refused, code 3: not supported); the ECG is not affected"));
    }

    // ------------------------------------------------------------------ 6. the recorder (DayLogActivity.java): insertions only, OFF = old, ACC never touches the ECG
    static final String TAG = "// 0.137.0 ACC";

    static void recorderSource() throws Exception {
        // was: String src = H10RecTest.strip(new String(Files.readAllBytes(T.repo(SRC + "DayLogActivity.java").toPath()), StandardCharsets.UTF_8), H10RetryTest.TAG, null, null, null);      // 0.140.0: the H10RETRY insertions out first (H10RetryTest checks them)      // 0.145.0 COPYH (was)
        String src = H10RecTest.strip(UpdateCheckTest.un145(new String(Files.readAllBytes(T.repo(SRC + "DayLogActivity.java").toPath()), StandardCharsets.UTF_8)), H10RetryTest.TAG, null, null, null);      // 0.145.0 COPYH: the 0.145.0 COPYH guards out first (Build145Test checks them); the 0.140.0 H10RETRY insertions out as before
        String srcAcc = H10RecTest.strip(src, H10RecTest.TAG, null, null, null);      // 0.139.0: the H10 memory backup's insertions (tagged '0.139.0 H10REC'; H10RecTest checks them) out first
        List<String> kept = new ArrayList<>(), single = new ArrayList<>(); StringBuilder blocks = new StringBuilder(); boolean in = false; int nBlocks = 0;
        for (String ln : srcAcc.split("\n", -1)) {
            String t = ln.trim();
            if (in) { if (t.startsWith(TAG + " end")) in = false; else blocks.append(ln).append('\n'); continue; }
            if (t.startsWith(TAG + " begin")) { in = true; nBlocks++; continue; }
            if (ln.contains(TAG)) { single.add(ln); continue; }
            kept.add(ln);
        }
        T.ok("every ACC block is closed", !in);
        T.eq("ACC blocks: file header, recorder state, recorder steps", 3, nBlocks);
        T.eq("DayLogActivity.java with the 0.137.0 ACC insertions stripped = 0.135.0 byte for byte (SHA-256)", DAYLOG_0135_SHA, sha(String.join("\n", kept).getBytes(StandardCharsets.UTF_8)));

        // the single inserted lines: gated by accSession, or harmless without it
        int pkg = src.indexOf("final class PolarH10 {"), pkgEnd = src.indexOf("final class TraceMath {");
        int ungated = 0; List<String> loose = new ArrayList<>();
        for (String ln : single) {
            String c = NoDeleteGuardTest.code(ln).trim();
            if (c.isEmpty()) continue;                                                       // a comment / javadoc line
            boolean ok = c.contains("accSession") || c.equals("cpOpen = true;") || c.equals("closeAccFile();") || c.startsWith("accOn = accPref(app); accSession = accOn;")
                    || c.startsWith("private Button h10Acc;") || c.startsWith("h10Acc = btn(") || c.equals("col.addView(h10Acc);") || c.startsWith("h10Acc.setText(");
            if (!ok) { ungated++; loose.add(c); }
        }
        T.ok("every inserted line in an old path is gated by accSession, or only sets ACC state (cpOpen, the START line), closes an ACC file, or is the setting's button " + loose, ungated == 0);
        T.eq("inserted single lines (with comment lines)", 17, single.size());
        String ins = String.join("\n", single);
        T.ok("ACC frames are routed only while accSession is on, as onData's first statement (before the ECG parser, the ring and lastFrameMs)",
                src.contains("    private static void onData(byte[] v) {\n        if (accSession && v != null && v.length > 0 && (v[0] & 0xFF) == H10Acc.TYPE) { onAcc(v); return; }"));
        T.ok("ACC control-point replies only while accSession is on, before the ECG branch", Pattern.compile("if \\(r == null\\) return;\\s*if \\(accSession && r\\[1\\] == H10Acc.TYPE\\) \\{ onAccCp\\(v, r\\); return; \\}[^\\n]*\n\\s*if \\(r\\[0\\] == 2 && r\\[1\\] == 0\\) \\{").matcher(src).find());
        int okAt = src.indexOf("if (r[2] == 0) { recording = true; attempts = 0; everConnected = true; cpOkMs = System.currentTimeMillis();"), begAt = src.indexOf("if (r[2] == 0 && accSession) accBegin();");
        T.ok("ACC is asked for only after the ECG start was accepted (recording = true first)", okAt > 0 && begAt > okAt && begAt - okAt < 400);
        T.ok("the ECG start's refusal still stops (unchanged); an ACC write failure cannot (it comes after recording = true, and the condition keeps !recording)",
                src.contains("if (status != BluetoothGatt.GATT_SUCCESS && wanted && g == gatt && !recording) failStop(\"ECG start was refused by the strap (write status \" + status + \")\");"));
        T.ok("STOP ACC follows the ECG stop's write, only while accSession is on", Pattern.compile("writeCp\\(PolarPmd.STOP_ECG\\); log\\(\"TX stop ECG\"\\); \\} catch \\(Throwable t\\) \\{ log\\(\"stop write failed \" \\+ t\\); \\}\\s*if \\(accSession\\) accStopAfterEcg\\(\\);").matcher(src).find());
        int ce = src.indexOf("private static void closeEcgFile() {"), ceEnd = src.indexOf("\n    }\n", ce);
        T.ok("the ACC file closes whenever the ECG file closes (closeEcgFile ends with closeAccFile)", ce > 0 && ceEnd > ce && src.substring(ce, ceEnd).endsWith("        ecgW = null;\n        closeAccFile();      // 0.137.0 ACC: the ACC file closes with its ECG file (nothing to do when none is open)"));
        T.ok("closeEcgFile is still called at the roll, the readings-only gate, a lost link and finishStop", count(src, "closeEcgFile();") == 4 && src.contains("log(\"rolling to a new ECG file (30 min)\"); closeEcgFile(); }") && src.contains("if (readingsOnly && now > ecgUntilMs) { if (ecgW != null) closeEcgFile(); return; }"));
        T.ok("the watchdog restart re-starts ACC only on an ok reply and while accSession is on", src.contains("if (r[2] == 0 && accSession) accAfterKick();"));
        T.ok("the setting is read at START (prefs h10 / acc, default ON)", src.contains("getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(\"acc\", true)") && src.contains("accOn = accPref(app); accSession = accOn;") && src.contains("private static final String PREFS = \"h10\";"));
        T.ok("accSession starts false (nothing ACC before a START)", src.contains("private static boolean accSession = false;"));
        int modeAt = src.indexOf("col.addView(h10Mode);"), accBtn = src.indexOf("col.addView(h10Acc);");
        T.ok("the setting's button sits with the other H10 option (after 'H10 ECG FILES')", modeAt > 0 && accBtn > modeAt && accBtn - modeAt < 400);
        T.ok("the button flips the setting and shows ON / OFF", src.contains("PolarH10.setAcc(DayLogActivity.this, !PolarH10.accPref(DayLogActivity.this));") && src.contains("\"H10 ACCELEROMETER: ON") && src.contains("\"H10 ACCELEROMETER: OFF"));

        // the ACC steps (blocks): never the ECG's state or its stop / reconnect paths
        String bc = NoDeleteGuardTest.codeOf(blocks.toString());
        for (String bad : new String[] { "failStop(", "onLost(", "closeGatt(", "closeEcgFile(", "finishStop(", "set(", "connect(", "connectAuto(", "scan(", "PolarPmd.START_ECG", "PolarPmd.STOP_ECG", "wakeTick(", "requestMtu", "discoverServices", "MainActivity", "Protocol.", "DayLog." })
            T.ok("the ACC steps never call / use '" + bad + "'", !bc.contains(bad));
        Matcher asg = Pattern.compile("(^|[^A-Za-z0-9_.])(recording|lastFrameMs|cpOkMs|kickPending|lastKickMs|wanted|ecgW|ecgPath|samples|frames|attempts|everConnected|segStartMs|ringCount|state|gatt|cpChar)\\s*(=[^=]|\\+\\+|--|\\+=)").matcher(bc);
        List<String> wrote = new ArrayList<>(); while (asg.find()) wrote.add(asg.group(2));
        T.ok("the ACC steps write no ECG / link field " + wrote, wrote.isEmpty());
        T.eq("the ACC steps write the control point once (writeCp(cmd))", 1, count(bc, "writeCp("));
        T.ok("and cmd is one of H10Acc's three commands", bc.contains("byte[] cmd = stop ? H10Acc.STOP : accStep == H10Acc.ASK ? H10Acc.GET_SETTINGS : H10Acc.start(accCfg[0], accCfg[1], accCfg[2]);"));
        T.ok("the ACC file is opened for appending only", bc.contains("new FileWriter(af, true)") && count(bc, "new FileWriter(") == 1);
        T.ok("an ACC file write error stops ACC writing only (accDead), never the recording", bc.contains("accDead = true; closeAccFile();"));
        T.ok("ACC frames are written only beside an open ECG file", bc.contains("if (accDead || !recordToFile || ecgW == null) { accUnwritten += f.n; return; }"));
        T.ok("the ACC file is named after the open ECG file", bc.contains("String nm = H10Acc.pairName(ecgPath);"));
        T.ok("the ACC steps wait for the previous control-point write (cpOpen)", bc.contains("if (cpOpen && accTries < 4) { accTries++; H.postDelayed(accRetry, 500L); return; }"));
        T.ok("the ACC Handler runnables take the class lock", bc.contains("synchronized (PolarH10.class) { accOverdue(); }") && bc.contains("synchronized (PolarH10.class) { accPump(); }"));
        T.ok("a write callback for the control point frees it (only while accSession is on)", ins.contains("if (accSession && g == gatt && PMD_CP.equals(c.getUuid())) accWritten(status);"));
        // the watchdog and the wake lock look at the ECG only
        String wd = src.substring(src.indexOf("private static final Runnable watchdog"), src.indexOf("public static synchronized long lastDataAgeMs()"));
        String wk = src.substring(src.indexOf("private static void wakeTick() {"), src.indexOf("private static boolean doze(Context c)"));
        T.ok("the watchdog and the wake lock have no ACC in them", !wd.contains("acc") && !wk.contains("acc"));
        T.ok("PMD UUIDs unchanged", src.contains("PMD_SERVICE = UUID.fromString(\"FB005C80-02E7-F387-1CAD-8ACD2D8DF0C8\")") && src.contains("PMD_CP = UUID.fromString(\"FB005C81-02E7-F387-1CAD-8ACD2D8DF0C8\")") && src.contains("PMD_DATA = UUID.fromString(\"FB005C82-02E7-F387-1CAD-8ACD2D8DF0C8\")"));
        T.ok("ACC code lives in PolarH10 (the blocks and lines after the header are inside it)", pkg > 0 && pkgEnd > pkg && src.indexOf(TAG + " begin: the accelerometer's state") > pkg && src.lastIndexOf(TAG + " end") < pkgEnd);
    }

    // ------------------------------------------------------------------ 7. the ACC file is kept as the ECG file
    static void keeping() throws Exception {
        long now = 1797200000L, D = 86400L;
        T.ok("the nightly archive packs h10_acc_ (as h10_ecg_)", KeepRules.autoKind("h10_acc_1797111907.csv") && KeepRules.autoKind("h10_ecg_1797111907.csv"));
        T.ok("an archive zip may hold h10_acc_", KeepRules.archivable("h10_acc_1797111907.csv"));
        T.eq("its own kind (never mixed with h10_ecg_ for 'the newest of a kind')", "h10_acc_", KeepRules.kindOf("h10_acc_1797111907.csv"));
        long r = now - 5 * D;
        T.ok("an ACC file that can overlap a reading stays unpacked (keepH10, as its ECG file)", KeepRules.readingKeep("h10_acc_" + (r - 600) + ".csv", r - 600, now, new long[] { r }, TimeZone.getTimeZone("UTC"))
                && KeepRules.readingKeep("h10_ecg_" + (r - 600) + ".csv", r - 600, now, new long[] { r }, TimeZone.getTimeZone("UTC")));
        List<KeepRules.FileInfo> fs = new ArrayList<>();
        for (String k : new String[] { "h10_ecg_", "h10_acc_" }) {
            fs.add(new KeepRules.FileInfo(k + (now - 6 * D) + ".csv", 100, (now - 6 * D + 1700) * 1000L));      // old, closed: packed
            fs.add(new KeepRules.FileInfo(k + (now - 2 * D) + ".csv", 100, (now - 2 * D + 1700) * 1000L));      // young: stays
            fs.add(new KeepRules.FileInfo(k + (r - 600) + ".csv", 100, (r + 1200) * 1000L));                    // overlaps the reading: stays
        }
        List<String> picked = new ArrayList<>(); for (KeepRules.FileInfo f : KeepRules.select(fs, now * 1000L, 3, new long[] { r }, null, null, TimeZone.getTimeZone("UTC"))) picked.add(f.name);
        T.eq("the night packs the old ECG and ACC files alike; the young ones and the reading's stay", Arrays.asList("h10_acc_" + (now - 6 * D) + ".csv", "h10_ecg_" + (now - 6 * D) + ".csv"), picked);
        T.ok("h10_rr_ / h10_log_ still not packed by the night", !KeepRules.autoKind("h10_rr_1.csv") && !KeepRules.autoKind("h10_log_1.txt"));
        T.ok("the Storage text names the accelerometer files", KeepRules.autoText("03:30", "MGbackup").contains("H10 ECG and accelerometer"));
        T.ok("the ECG export takes every h10_*.csv (so h10_acc_ too)", T.text(SRC + "EcgExport.java").contains("|| (n.startsWith(\"h10_\") && (n.endsWith(\".csv\") || n.endsWith(\".txt\")));"));
        try { T.ok("the export takes h10_acc_", EcgExport.wanted("h10_acc_1797111907.csv") && EcgExport.wanted("h10_ecg_1797111907.csv")); } catch (Throwable t) { T.ok("EcgExport.wanted callable: " + t, false); }
        try { T.ok("the daily backup mirrors h10_acc_ as h10_ecg_ (not skipped once a minute old)", !Backup.skip("h10_acc_1797111907.csv", 0L, 120000L) && !Backup.skip("h10_ecg_1797111907.csv", 0L, 120000L)); } catch (Throwable t) { T.ok("Backup.skip callable: " + t, false); }
    }

    // ------------------------------------------------------------------ 8. the strap side is untouched
    static void strapSide() throws Exception {
        File dir = T.repo(SRC);
        for (String[] p : STRAP_SIDE) { File f = new File(dir, p[0]); T.eq(p[0] + " byte-identical to the staged 0.137.0 (SHA-256)", p[1], f.isFile() ? sha(UpdateCheckTest.bytes142(f)) : "missing"); }      // 0.142.0: the 0.142.0 lines out first (UpdateCheckTest.un142)
        String acc = T.text(SRC + "H10Acc.java");
        T.ok("H10Acc has no android. reference", !Pattern.compile("(^|[^A-Za-z0-9_.\"/])android\\.[a-z]+\\.[A-Z*]", Pattern.MULTILINE).matcher(acc).find());
        for (String bad : new String[] { "BluetoothGatt", "writeCharacteristic", "PolarPmd", "Protocol.", "MainActivity", "StrapLock", "puffin", "send(", "DayLog.", "FileWriter", "FileOutputStream", ".delete(" })
            T.ok("H10Acc: no '" + bad + "'", !acc.contains(bad));
        List<String> users = new ArrayList<>();
        File[] fs = dir.listFiles(); Arrays.sort(fs);
        for (File f : fs) if (f.getName().endsWith(".java") && !f.getName().equals("H10Acc.java") && NoDeleteGuardTest.codeOf(new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8)).contains("H10Acc.")) users.add(f.getName());
        // was: T.eq("only the H10 recorder uses H10Acc", Arrays.asList("DayLogActivity.java"), users);      // 0.153.0 BODYCORE (was)
        T.eq("only the H10 recorder and the live body (parse only) use H10Acc", Arrays.asList("ActionLearner.java", "BodyChest.java", "DayLogActivity.java"), users);      // 0.153.0 BODYCORE: renewed on purpose: the live body reads the frames, it sends nothing; 0.153.0 BODYLEARN: the action learner too (H10Acc.parse only)
        // was: String dl = T.text(SRC + "DayLogActivity.java"), insText = inserted(dl);      // 0.145.0 COPYH (was)
        String dl = UpdateCheckTest.un145(T.text(SRC + "DayLogActivity.java")), insText = inserted(dl);      // 0.145.0 COPYH
        for (String bad : new String[] { "MainActivity", "Protocol.", "StrapLock", "puffin", "DayLog.", "StrapEvents", "0xAA" })
            T.ok("the recorder's ACC insertions name no strap code: '" + bad + "'", !NoDeleteGuardTest.codeOf(insText).contains(bad));
    }

    /** The 0.137.0 ACC insertions of a file (tagged lines and blocks). */
    static String inserted(String src) {
        StringBuilder o = new StringBuilder(); boolean in = false;
        for (String ln : src.split("\n", -1)) {
            String t = ln.trim();
            if (in) { if (t.startsWith(TAG + " end")) in = false; else o.append(ln).append('\n'); continue; }
            if (t.startsWith(TAG + " begin")) { in = true; continue; }
            if (ln.contains(TAG)) o.append(ln).append('\n');
        }
        return o.toString();
    }

    static int count(String s, String sub) { int n = 0, i = 0; while ((i = s.indexOf(sub, i)) >= 0) { n++; i += sub.length(); } return n; }
}
