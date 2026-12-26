package com.noop.mgecg;
// FILE VERSION 0.147.0 (19 Dec 2026): (H1) case C renewed on purpose (a reconnect under 60 s now asks the status: switches + QUERY 16, then STOP as before); new h1(): a recording the H10 ended at an 11-s reconnect is fetched and a new one started, one still running is left alone, a 60-s gap fetches as before, a GET longer than its listed size fails with bytes / frames, the frame-timeout line says what was received.
// FILE VERSION 0.145.0 (17 Dec 2026): (COPYH) renewed on purpose: the read of DayLogActivity.java goes through UpdateCheckTest.un145 first (copy H's two guard lines, checked by Build145Test).
// FILE VERSION 0.142.0 (16 Dec 2026): the UNCHANGED pins are read with the 0.142.0 lines taken out first (UpdateCheckTest.bytes142); no pin value changed.
// FILE VERSION 0.141.0 (16 Dec 2026): DayLog.java pin renewed on purpose for NIGHT_RULE 15 (0.141.0 BREATHV2: night breathing by NIGHTBR167 M1); NightBreathFuseTest.unv2 strips it back to the BREATHFUSE file (915464655d...); nothing else changed.
// FILE VERSION 0.141.0 (15 Dec 2026): (SLEEPPOLISH) NightHrvCheck.java pin renewed on purpose for the candidate night-HRV line (item G; tagged 0.141.0 SLEEPPOLISH; SleepPolishTest strips it back to 0f6a6635..., the 0.138.0 file); its H10 file selection (h10FileIn, stamp) is unchanged. golden.txt follows H10FreezeTest.GOLDEN_TXT_SHA.
// FILE VERSION 0.141.0 (15 Dec 2026): DayLog.java pin renewed on purpose for NIGHT_RULE 14 (0.141.0 BREATHFUSE: night breathing with wrist-gravity windows); NightBreathFuseTest strips it back to the 0.140.0 file; nothing else changed.
// FILE VERSION 0.140.0 (15 Dec 2026): the source guards read DayLogActivity.java with the 0.140.0 H10RETRY insertions taken out first (H10RetryTest checks them); the MainActivity.java pin renewed on purpose for the RAWCAP insertions (RawCaptureTest strips them back to 5dfd16e8...); nothing else changed.

// FILE VERSION 0.139.0 (14 Dec 2026, H10 memory backup): NEW. The H10 memory backup of 0.139.0 (the owner's go-ahead of 14 Dec 10:56): (1) H10Psftp's frames against the Polar SDK's own
// byte examples (Android BlePsFtpUtilsTest / BlePsFtpClientTest, iOS BlePsFtpUtilityTest) and against a line-by-line transcription of the SDK's frame builder and header reader, fixed-seed
// round trips (frame size 20 .. 244, sequence wrap, exact fits), the response rules (lost frame -> interrupt, out of sync, error codes, header-only frames); (2) the protobuf messages
// (operation, start parameters, status, directory, SAMPLES.BPB incl. the SDK tests' own exercises; fixed-seed fuzz: only PbError); (3) the state machine against a simulated H10
// (START -> out of range -> reconnect -> deferred fetch -> STOP -> fetch -> write -> read back -> remove; incremental fetch; refusal paths: not supported, no service, R-R refused ->
// heart rate, memory full, another recording, an old app recording, an old stopped exercise with / without the app's record, fetch fails, file write fails (exercise NOT removed),
// pairing refused, busy link, lost frame, no answer, link lost during STOP, STOP time limit, STOP before / during a step, give-up after 4 tries); (4) the file (times, header, append
// only, read back) and the readers of h10_rr_ files (they skip it), keeping / backup / export of the prefix; (5) source guards of the recorder (DayLogActivity.java): the change is
// insertions only (stripped: 0.138.0's file byte for byte; with the 0.137.0 ACC insertions stripped too: 0.135.0's), every inserted line in an old path is gated by recSession, the glue
// never touches the ECG / ACC / watchdog / wake-lock state or their stop / reconnect paths (finishStop once, at the end of its STOP sequence, while !wanted), and the strap side is
// byte-identical.

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TimeZone;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class H10RecTest {
    private H10RecTest() {}

    static final String SRC = "app/src/main/java/com/noop/mgecg/";
    /** DayLogActivity.java in 0.138.0 (= 0.137.0, H10FreezeTest.DAYLOG_SHA): the file with every 0.139.0 H10REC insertion stripped must be exactly this. */
    static final String DAYLOG_0138_SHA = "03a1e86fdf4a9f783ac26d0a174f5e0d7786413b23838ce2e719f52a028af532";
    /** DayLogActivity.java in 0.135.0 (H10AccTest.DAYLOG_0135_SHA): with the 0.137.0 ACC insertions stripped as well. */
    static final String DAYLOG_0135_SHA = "a9c055a268759ed717d04b96e3fa7c736383009e3e4af37c9da08c2af7e84016";
    /** Files the H10 memory backup must not change, SHA-256 as in 0.138.0 (b138 tree): the strap side of H10AccTest, plus the keeping / backup / export / H10 reader files. */
    static final String[][] UNCHANGED = {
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
        { "H10Acc.java", "90ab5668d0f4b8a1817cb590e6623b5a653acde8d16dd380381a57f39114bc60" },
        { "KeepRules.java", "3a5f0f4096132f70d1008f30a373a633623c8f285301ce5b3a562968e0546d4f" },
        { "Backup.java", "298b40ed5e1fcd1c9ea3d957469b142936bb039cfed419bbd5dee7350f0db632" },
        { "SafeKeep.java", "74e83e402137868e5ab78f3748448f498520fdd58919ec0303d6505edcc368e1" },
        { "EcgExport.java", "3ff353f59c8354ed75bc0b6d9466c522056cece99eb227c5feff90a2bd83ae59" },
        { "H10Hrv.java", "28416d5488f369137355c0fce405083b8a1d641b9f5b5461c4f0864ed49ae31c" },
        { "NightHrvCheck.java", "940a73505f3afc06bf90264131922f238289187b923e847ca419ab7688332e58" },      // 0.141.0: renewed on purpose: the SLEEPPOLISH candidate line only (SleepPolishTest strips it back to 0f6a6635...)
        { "WakeHold.java", "6cc0810aca2dddb12ba5a0cf05db67fb9a023515315e7ec103ec67a047d80654" },
        { "H10Clock.java", "6e90b59fae82d99aae1df91e1f5adb18f5edb3c54bbbacd0891e04a2900e68f9" },
        { "H10Slice.java", "ad0937e690716051c409a771131d00d5aa4d9eeb4f8ace763763992bc74f01a3" },
        { "H10Control.java", "0a4d72f501a8ad948df3c37ff72ef90724b6fdfcfebf6a0e4d8e938b8f59725b" },
    };

    static byte[] b(int... v) { byte[] o = new byte[v.length]; for (int i = 0; i < v.length; i++) o[i] = (byte) v[i]; return o; }
    static String hex(byte[] v) { StringBuilder s = new StringBuilder(); for (byte x : v) { if (s.length() > 0) s.append(' '); s.append(String.format("%02X", x & 255)); } return s.toString(); }
    static String sha(byte[] d) throws Exception { StringBuilder s = new StringBuilder(); for (byte x : MessageDigest.getInstance("SHA-256").digest(d)) s.append(String.format("%02x", x & 255)); return s.toString(); }
    static byte[] cat(byte[]... p) { int n = 0; for (byte[] x : p) n += x.length; byte[] o = new byte[n]; int k = 0; for (byte[] x : p) { System.arraycopy(x, 0, o, k, x.length); k += x.length; } return o; }
    static byte[] tail(byte[] f) { return Arrays.copyOfRange(f, 1, f.length); }

    public static void main(String[] a) throws Exception {
        T.suite("H10RecTest");
        constants();
        sdkFrameVectors();
        hostFrames();
        responses();
        protobuf();
        File tmp = Files.createTempDirectory("h10rec").toFile();
        try {
            fileRules(tmp);
            machine(tmp);
            h1(tmp);      // 0.147.0 H1
            readers(tmp);
        } finally { wipe(tmp); }
        source();
        System.exit(T.done());
    }

    static void wipe(File f) { File[] k = f.listFiles(); if (k != null) for (File x : k) wipe(x); if (!f.delete()) f.deleteOnExit(); }

    // ------------------------------------------------------------------ 1. constants
    static void constants() {
        T.eq("service 0xFEEE", "0000feee-0000-1000-8000-00805f9b34fb", H10Psftp.SERVICE.toString());
        T.eq("request characteristic FB005C51", "fb005c51-02e7-f387-1cad-8acd2d8df0c8", H10Psftp.MTU.toString());
        T.eq("device-to-host FB005C52", "fb005c52-02e7-f387-1cad-8acd2d8df0c8", H10Psftp.D2H.toString());
        T.eq("host-to-device FB005C53", "fb005c53-02e7-f387-1cad-8acd2d8df0c8", H10Psftp.H2D.toString());
        boolean pmd = false; for (UUID u : new UUID[] { H10Psftp.SERVICE, H10Psftp.MTU, H10Psftp.D2H, H10Psftp.H2D }) for (String m : new String[] { "FB005C80", "FB005C81", "FB005C82" }) if (u.toString().equalsIgnoreCase(m + "-02E7-F387-1CAD-8ACD2D8DF0C8")) pmd = true;
        T.ok("none of them is the ECG's measurement service FB005C80 / 81 / 82 (the recorder's PMD UUIDs)", !pmd);
        T.eq("query ids 14 / 15 / 16", "14 15 16", H10Psftp.Q_START_RECORDING + " " + H10Psftp.Q_STOP_RECORDING + " " + H10Psftp.Q_RECORDING_STATUS);
        T.eq("commands GET 0 / REMOVE 3", "0 3", H10Psftp.OP_GET + " " + H10Psftp.OP_REMOVE);
        T.eq("sample types HR 1 / RR 16", "1 16", H10Psftp.SAMPLE_HR + " " + H10Psftp.SAMPLE_RR);
        T.eq("frame size: ATT MTU - 3 (23 -> 20, 232 -> 229; below 23 -> 20)", "20 229 20", H10Psftp.frameSize(23) + " " + H10Psftp.frameSize(232) + " " + H10Psftp.frameSize(0));
        String names = ""; for (int c : new int[] { 0, 1, 2, 100, 101, 102, 103, 104, 105, 106, 107, 108, 200, 201, 202, 203, 204, 205, 206, 207, 208, 209, 210 }) names += H10Psftp.errName(c) + " ";
        T.eq("PbPFtpError names (pftp_error.proto, the SDK test's list)", "OPERATION_SUCCEEDED REBOOTING TRY_AGAIN UNIDENTIFIED_HOST_ERROR INVALID_COMMAND INVALID_PARAMETER NO_SUCH_FILE_OR_DIRECTORY DIRECTORY_EXISTS FILE_EXISTS OPERATION_NOT_PERMITTED NO_SUCH_USER TIMEOUT UNIDENTIFIED_DEVICE_ERROR NOT_IMPLEMENTED SYSTEM_BUSY INVALID_CONTENT CHECKSUM_FAILURE DISK_FULL PREREQUISITE_NOT_MET INSUFFICIENT_BUFFER WAIT_FOR_IDLING BATTERY_TOO_LOW WAIT_FOR_PAIRING ", names);
        T.eq("an unknown code", "code 999", H10Psftp.errName(999));
        T.eq("interrupt frame 00 00 00", "00 00 00", hex(H10Psftp.INTERRUPT));
    }

    // ------------------------------------------------------------------ 2. the SDK's own frame examples
    /** The 13-frame response of the Android SDK's BlePsFtpClientTest 'test psftp client read response' (:122-134). */
    static final byte[][] SDK_RESPONSE = {
        b(0x06,0x0A,0x06,0x08,0x02,0x10,0x04,0x18,0x03,0x12,0x06,0x08,0x00,0x10,0x09,0x18,0x05,0x1A,0x06,0x08),
        b(0x17,0x02,0x10,0x00,0x18,0x07,0x32,0x08,0x41,0x31,0x34,0x37,0x38,0x43,0x32,0x43,0x3A,0x0E,0x50,0x6F),
        b(0x27,0x50,0x6F,0x6C,0x61,0x72,0x20,0x49,0x4E,0x57,0x33,0x4E,0x5F,0x42,0x0B,0x30,0x30,0x37,0x38,0x35),
        b(0x37,0x30,0x30,0x37,0x38,0x35,0x36,0x4A,0x06,0x43,0x6F,0x70,0x70,0x65,0x72,0x52,0x06,0x55,0x6E,0x69),
        b(0x47,0x55,0x6E,0x69,0x5A,0x10,0x41,0x30,0x39,0x45,0x31,0x41,0x46,0x46,0x46,0x45,0x41,0x31,0x34,0x37),
        b(0x57,0x41,0x30,0x62,0x14,0xC1,0xA8,0x78,0xD5,0x02,0x4B,0x46,0x1D,0xC6,0x6D,0x38,0xED,0x0E,0x53,0xB5),
        b(0x67,0xC1,0xA8,0x78,0xD5,0x02,0x6A,0x06,0x08,0x03,0x10,0x0B,0x18,0x00,0x72,0x10,0x0A,0x06,0x42,0x6C),
        b(0x77,0x42,0x6C,0x65,0x41,0x1A,0x06,0x08,0x09,0x10,0x00,0x18,0x00,0x72,0x17,0x0A,0x0D,0x42,0x6C,0x65),
        b(0x87,0x42,0x6C,0x65,0x42,0x6F,0x6F,0x74,0x6C,0x6F,0x61,0x1A,0x06,0x08,0x04,0x10,0x01,0x18,0x00,0x72),
        b(0x97,0x22,0x0A,0x03,0x47,0x50,0x53,0x1A,0x1B,0x08,0x01,0x10,0x00,0x18,0x00,0x22,0x13,0x61,0x32,0x30),
        b(0xA7,0x61,0x32,0x30,0x30,0x32,0x30,0x5F,0x66,0x34,0x64,0x33,0x38,0x36,0x38,0x5F,0x31,0x78,0x01,0x82),
        b(0xB7,0x82,0x08,0x0A,0x06,0x08,0x03,0x10,0x00,0x18,0x02,0x8A,0x01,0x0D,0x0A,0x09,0x5A,0x48,0x5F,0x4A),
        b(0xC3,0x5A,0x48,0x5F,0x4A,0x41,0x10,0x09),
    };

    static void sdkFrameVectors() {
        // Android BlePsFtpUtilsTest (:20, :35, :50)
        H10Psftp.Frame f1 = H10Psftp.parseFrame(SDK_RESPONSE[0]);
        T.ok("SDK 'first frame, more to come': next 0, MORE, seq 0, 19-byte payload", f1.next == 0 && f1.status == H10Psftp.ST_MORE && f1.seq == 0 && Arrays.equals(f1.payload, tail(SDK_RESPONSE[0])));
        H10Psftp.Frame f2 = H10Psftp.parseFrame(SDK_RESPONSE[9]);
        T.ok("SDK 'middle frame': next 1, MORE, seq 9", f2.next == 1 && f2.status == H10Psftp.ST_MORE && f2.seq == 9 && Arrays.equals(f2.payload, tail(SDK_RESPONSE[9])));
        H10Psftp.Frame f3 = H10Psftp.parseFrame(SDK_RESPONSE[12]);
        T.ok("SDK 'last frame': next 1, LAST, seq 12, 7-byte payload", f3.next == 1 && f3.status == H10Psftp.ST_LAST && f3.seq == 12 && f3.payload.length == 7);
        // iOS BlePsFtpUtilityTest (:64, :93, :122, :151, :180, :208, :238, :266)
        String[][] ios = { { "02 FF 00", "0 1 0 FF 00 -1" }, { "06 FF 00", "0 3 0 FF 00 -1" }, { "17 FF 00", "1 3 1 FF 00 -1" }, { "23 FF 00", "1 1 2 FF 00 -1" },
                { "00 FE FF", "0 0 0  65534" }, { "16", "0 3 1  -1" }, { "02", "0 1 0  -1" }, { "00", "0 0 0  -1" } };
        int bad = 0;
        for (String[] v : ios) {
            H10Psftp.Frame f = H10Psftp.parseFrame(unhex(v[0]));
            String got = f.next + " " + f.status + " " + f.seq + " " + hex(f.payload) + " " + f.error;
            if (!got.equals(v[1])) { bad++; System.out.println("  iOS vector " + v[0] + ": " + got); }
        }
        T.eq("iOS frame vectors (single, first / second / last of a sequence, error 00 FE FF = 0xFFFE, header-only MORE / LAST, interrupt 00)", 0, bad);
        T.ok("an empty frame is no frame", H10Psftp.parseFrame(new byte[0]) == null && H10Psftp.parseFrame(null) == null);
        // the 13-frame response, whole
        H10Psftp.Rx rx = new H10Psftp.Rx(); int st = -1;
        for (byte[] f : SDK_RESPONSE) st = rx.feed(f);
        ByteArrayOutputStream want = new ByteArrayOutputStream(); for (byte[] f : SDK_RESPONSE) want.write(f, 1, f.length - 1);
        T.ok("SDK 13-frame response: DONE, the payloads joined (SDK test :155-169)", st == H10Psftp.Rx.DONE && Arrays.equals(want.toByteArray(), rx.bytes()) && rx.frames == 13);
        // error response of BlePsFtpClientTest :101 (00, code low, code high)
        for (int code : new int[] { 103, 201, 205, 0x1FF }) {
            H10Psftp.Rx e = new H10Psftp.Rx();
            T.ok("SDK error response 00 " + (code & 255) + " " + (code >> 8) + " -> FAIL with code " + code, e.feed(b(0x00, code & 255, code >> 8)) == H10Psftp.Rx.FAIL && e.error == code);
        }
        H10Psftp.Rx ok = new H10Psftp.Rx();
        T.ok("00 00 00 = success with no data (A BlePsFtpClient.kt:759-760)", ok.feed(b(0x00, 0x00, 0x00)) == H10Psftp.Rx.DONE && ok.bytes().length == 0);
        H10Psftp.Rx one = new H10Psftp.Rx();
        T.ok("the SDK request test's reply 02 22 -> 22 (BlePsFtpClientTest :65-85)", one.feed(b(0x02, 0x22)) == H10Psftp.Rx.DONE && hex(one.bytes()).equals("22"));
    }

    static byte[] unhex(String s) { String[] p = s.trim().split(" +"); byte[] o = new byte[p.length]; for (int i = 0; i < p.length; i++) o[i] = (byte) Integer.parseInt(p[i], 16); return o; }

    // ------------------------------------------------------------------ 3. host frames: the SDK's rules, transcribed, and round trips
    /** BlePsFtpUtils.buildRfc76MessageFrameAll (A :99-148), transcribed line by line (mtuSize = the SDK's mtuSize = ATT MTU - 3). */
    static List<byte[]> sdkFrames(byte[] data, int mtuSize) {
        java.io.ByteArrayInputStream in = new java.io.ByteArrayInputStream(data); List<byte[]> out = new ArrayList<>(); int next = 0; long seq = 0;
        do {
            byte[] packet;
            if (in.available() > (mtuSize - 1)) { packet = new byte[mtuSize]; packet[0] = (byte) ((packet[0] | next | 0x06) | (seq << 4)); in.read(packet, 1, mtuSize - 1); }
            else if (in.available() > 0) { packet = new byte[in.available() + 1]; packet[0] = (byte) ((packet[0] | next | 0x02) | (seq << 4)); in.read(packet, 1, in.available()); }
            else { packet = new byte[1]; packet[0] = (byte) ((packet[0] | next | 0x02) | (seq << 4)); }
            if (seq < 0x0F) seq++; else seq = 0;
            out.add(packet); next = 1;
        } while (in.available() > 0);
        return out;
    }

    static void hostFrames() {
        T.eq("status query = 10 80 (QUERY: id low, id high | 0x80)", "10 80", hex(H10Psftp.queryMsg(16, null)));
        T.eq("stop query = 0F 80", "0F 80", hex(H10Psftp.queryMsg(15, null)));
        T.eq("its one frame: 02 10 80 (LAST, first, seq 0)", "02 10 80", hex(H10Psftp.frames(H10Psftp.queryMsg(16, null), 20).get(0)));
        T.eq("a query id above 255 keeps its high byte under 0x80", "2C 81", hex(H10Psftp.queryMsg(300, null)));
        T.eq("GET / request = 05 00 + 08 00 12 01 2F (length 5 little-endian, then the operation)", "05 00 08 00 12 01 2F", hex(H10Psftp.requestMsg(H10Psftp.op(H10Psftp.OP_GET, "/"))));
        byte[] big = new byte[300]; T.eq("request length 300 = 2C 01", "2C 01", hex(Arrays.copyOf(H10Psftp.requestMsg(big), 2)));
        // the start query at the default ATT MTU (20-byte frames): 23 bytes -> 2 frames, built as the SDK does
        byte[] start = H10Psftp.queryMsg(14, H10Psftp.startParams(H10Psftp.SAMPLE_RR, 1, "MGH1797111907"));
        T.eq("start R-R query: 0E 80 + params", "0E 80 08 10 12 02 18 01 1A 0D 4D 47 48 31 37 39 37 31 31 31 39 30 37", hex(start));
        List<byte[]> fs = H10Psftp.frames(start, 20);
        T.eq("start query at 20-byte frames: 2 frames", 2, fs.size());
        T.eq("frame 1 header 06 (MORE, first, seq 0), 19 bytes after it", "06 20", String.format("%02X %d", fs.get(0)[0] & 255, fs.get(0).length));
        T.eq("frame 2 header 13 (LAST, next, seq 1), the last 4 bytes", "13 33 31 39 30 37".substring(0, 2) + " " + 5, String.format("%02X %d", fs.get(1)[0] & 255, fs.get(1).length));
        T.ok("frames = the SDK builder's output (start query)", same(fs, sdkFrames(start, 20)));
        T.eq("an empty message: one header-only LAST frame 02", "02", hex(H10Psftp.frames(new byte[0], 20).get(0)));
        // fixed-seed random messages, frame sizes 20 .. 244: equal to the SDK builder; reassembled by Rx to the same bytes
        Random rnd = new Random(139263L); int diff = 0, rt = 0, wrap = 0;
        for (int it = 0; it < 3000; it++) {
            int fsz = 20 + rnd.nextInt(225), n;
            switch (it % 5) { case 0: n = fsz - 1; break; case 1: n = fsz; break; case 2: n = 2 * (fsz - 1); break; default: n = rnd.nextInt(it % 7 == 0 ? 6000 : 400); }
            byte[] m = new byte[n]; rnd.nextBytes(m);
            List<byte[]> mine = H10Psftp.frames(m, fsz);
            if (!same(mine, sdkFrames(m, fsz))) diff++;
            if (mine.size() > 16) wrap++;
            H10Psftp.Rx rx = new H10Psftp.Rx(); int st = -1; for (byte[] f : mine) st = rx.feed(f);
            if (st != H10Psftp.Rx.DONE || !Arrays.equals(m, rx.bytes())) rt++;
            for (byte[] f : mine) if (f.length > fsz) rt++;
        }
        T.eq("3,000 fixed-seed messages: frames identical to the SDK builder", 0, diff);
        T.eq("3,000 fixed-seed messages: Rx puts every one back together, no frame over the frame size", 0, rt);
        T.ok("sequence numbers wrapped 15 -> 0 in some of them (" + wrap + ")", wrap > 50);
        T.eq("exact fit (frame size - 1 bytes): one LAST frame", 1, H10Psftp.frames(new byte[19], 20).size());
        T.eq("one byte more: MORE + LAST", "06 13", String.format("%02X %02X", H10Psftp.frames(new byte[20], 20).get(0)[0] & 255, H10Psftp.frames(new byte[20], 20).get(1)[0] & 255));
    }

    static boolean same(List<byte[]> x, List<byte[]> y) { if (x.size() != y.size()) return false; for (int i = 0; i < x.size(); i++) if (!Arrays.equals(x.get(i), y.get(i))) return false; return true; }

    // ------------------------------------------------------------------ 4. response rules
    static void responses() {
        H10Psftp.Rx lost = new H10Psftp.Rx(); lost.feed(SDK_RESPONSE[0]);
        T.ok("a lost frame while the device says MORE: FAIL 303, interrupt wanted", lost.feed(SDK_RESPONSE[2]) == H10Psftp.Rx.FAIL && lost.error == 303 && lost.interrupt);
        H10Psftp.Rx lostLast = new H10Psftp.Rx(); lostLast.feed(b(0x06, 1)); lostLast.feed(b(0x17, 2));
        T.ok("a lost frame when the next one says LAST: FAIL, no interrupt", lostLast.feed(b(0x33, 3)) == H10Psftp.Rx.FAIL && !lostLast.interrupt);
        H10Psftp.Rx sync = new H10Psftp.Rx();
        T.ok("first frame with next = 1: out of sync", sync.feed(b(0x03, 1)) == H10Psftp.Rx.FAIL && sync.why.contains("out of sync"));
        H10Psftp.Rx sync2 = new H10Psftp.Rx(); sync2.feed(b(0x06, 1));
        T.ok("a later frame with next = 0: out of sync", sync2.feed(b(0x12, 2)) == H10Psftp.Rx.FAIL);
        H10Psftp.Rx hdr = new H10Psftp.Rx();
        T.ok("header-only MORE then LAST: DONE with the LAST payload", hdr.feed(b(0x06)) == H10Psftp.Rx.MORE && hdr.feed(b(0x13, 0x42)) == H10Psftp.Rx.DONE && hex(hdr.bytes()).equals("42"));
        H10Psftp.Rx mid = new H10Psftp.Rx(); mid.feed(b(0x06, 1, 2));
        T.ok("an error frame after MORE frames ends with that error", mid.feed(b(0x11, 0xCA, 0x00)) == H10Psftp.Rx.FAIL && mid.error == 202);
        H10Psftp.Rx after = new H10Psftp.Rx(); after.feed(b(0x02, 7));
        T.ok("a frame after DONE changes nothing", after.feed(b(0x12, 8)) == H10Psftp.Rx.DONE && hex(after.bytes()).equals("07"));
        // fuzz: nothing throws
        Random rnd = new Random(1403L); int thrown = 0;
        for (int it = 0; it < 20000; it++) { H10Psftp.Rx r = new H10Psftp.Rx(); for (int k = 0; k < 1 + rnd.nextInt(6); k++) { byte[] v = new byte[rnd.nextInt(30)]; rnd.nextBytes(v); try { r.feed(v); } catch (Throwable t) { thrown++; } } }
        T.eq("response fuzz (20,000 fixed-seed frame runs): nothing throws", 0, thrown);
    }

    // ------------------------------------------------------------------ 5. protobuf
    static void protobuf() {
        T.eq("PbPFtpOperation GET / (command 0 written)", "08 00 12 01 2F", hex(H10Psftp.op(H10Psftp.OP_GET, "/")));
        T.eq("PbPFtpOperation REMOVE /00/SAMPLES.BPB (the SDK test's H10 path, BDBleApiImplTest :4186)", "08 03 12 0F 2F 30 30 2F 53 41 4D 50 4C 45 53 2E 42 50 42", hex(H10Psftp.op(H10Psftp.OP_REMOVE, "/00/SAMPLES.BPB")));
        T.eq("start params R-R, 1 s, MGH1797111907", "08 10 12 02 18 01 1A 0D 4D 47 48 31 37 39 37 31 31 31 39 30 37", hex(H10Psftp.startParams(16, 1, "MGH1797111907")));
        T.eq("start params HR, 1 s", "08 01 12 02 18 01 1A 0D 4D 47 48 31 37 39 37 31 31 31 39 30 37", hex(H10Psftp.startParams(1, 1, "MGH1797111907")));
        T.eq("start params HR, 5 s, no id", "08 01 12 02 18 05", hex(H10Psftp.startParams(1, 5, null)));
        T.eq("varint 300 = AC 02", "AC 02", hex(new H10Psftp.PbOut().varint(300).done()));
        // status
        H10Psftp.Status s0 = H10Psftp.parseStatus(new byte[0]);
        T.ok("status: empty reply = not recording (SDK :972-975)", !s0.on && s0.id.isEmpty());
        H10Psftp.Status s1 = H10Psftp.parseStatus(cat(b(0x08, 0x01, 0x12, 0x0D), "MGH1797111907".getBytes(StandardCharsets.UTF_8)));
        T.ok("status: on, id MGH1797111907", s1.on && s1.id.equals("MGH1797111907"));
        H10Psftp.Status s2 = H10Psftp.parseStatus(b(0x38, 0x05, 0x08, 0x00, 0x4D, 1, 2, 3, 4, 0x41, 1, 2, 3, 4, 5, 6, 7, 8));
        T.ok("status: off, unknown varint / fixed32 / fixed64 fields stepped over", !s2.on && s2.id.isEmpty());
        boolean pbErr = false; try { H10Psftp.parseStatus(b(0x12, 0x09, 0x41)); } catch (H10Psftp.PbError e) { pbErr = true; }
        T.ok("status: a length past the end is a PbError", pbErr);
        // directory
        byte[] created = new H10Psftp.PbOut().bytes(1, new H10Psftp.PbOut().u(1, 2026).u(2, 12).u(3, 14).done()).bytes(2, new H10Psftp.PbOut().u(1, 8).u(2, 30).u(3, 5).done()).u(3, 1).done();
        byte[] dir = new H10Psftp.PbOut().bytes(1, new H10Psftp.PbOut().str(1, "00/").u(2, 0).done())
                .bytes(1, new H10Psftp.PbOut().str(1, "SAMPLES.BPB").u(2, 1234).bytes(3, created).done()).done();
        List<H10Psftp.Entry> es = H10Psftp.parseDir(dir);
        T.ok("directory: 00/ (a directory) and SAMPLES.BPB 1234 B created 2026-12-14 08:30:05", es.size() == 2 && es.get(0).dir() && es.get(0).name.equals("00/") && !es.get(1).dir()
                && es.get(1).size == 1234 && es.get(1).created.equals("2026-12-14 08:30:05"));
        T.ok("directory: empty = none", H10Psftp.parseDir(new byte[0]).isEmpty());
        // SAMPLES.BPB: the SDK tests' own exercises, as protobuf-java writes them
        H10Psftp.Samples hr1 = H10Psftp.parseSamples(unhex("0A 02 18 05 12 01 3D"));
        T.ok("SDK BDBleApiImplTest :2588-2597: interval 5 s, heart rate [61]", !hr1.hasRr && hr1.intervalMs == 5000 && Arrays.equals(hr1.values(), new int[] { 61 }) && hr1.kind().equals("HR"));
        H10Psftp.Samples hr4 = H10Psftp.parseSamples(unhex("0A 02 18 01 12 04 3C 3E 41 46"));
        T.ok("SDK PolarOfflineExerciseV2ApiImplTest :319-339: interval 1 s, heart rate [60, 62, 65, 70]", hr4.intervalMs == 1000 && Arrays.equals(hr4.hr, new int[] { 60, 62, 65, 70 }));
        H10Psftp.Samples rr = H10Psftp.parseSamples(unhex("0A 02 18 01 E2 01 06 0A 04 AC 06 96 06"));
        T.ok("R-R exercise: rr_samples (field 28) {rr_intervals packed} = [812, 790]", rr.hasRr && Arrays.equals(rr.values(), new int[] { 812, 790 }) && rr.kind().equals("R-R"));
        H10Psftp.Samples rru = H10Psftp.parseSamples(unhex("E2 01 06 08 AC 06 08 96 06 0A 02 18 01"));
        T.ok("R-R unpacked, fields out of order: the same", rru.hasRr && Arrays.equals(rru.rr, new int[] { 812, 790 }) && rru.intervalMs == 1000);
        H10Psftp.Samples both = H10Psftp.parseSamples(unhex("0A 02 18 01 12 02 3C 3D E2 01 03 0A 01 64 1A 04 08 01 10 02 F2 01 02 08 01 EA 01 00 32 04 00 00 80 3F"));
        T.ok("R-R and HR both: R-R taken (as the SDK); offline range, pause, extra list and float samples counted / stepped over", both.hasRr && Arrays.equals(both.values(), new int[] { 100 }) && both.hrOffline == 1 && both.pauses == 1 && both.lists == 1);
        H10Psftp.Samples dur = H10Psftp.parseSamples(unhex("0A 08 08 01 10 02 18 03 20 04"));
        T.eq("PbDuration 1 h 2 min 3 s 4 ms", 3723004L, dur.intervalMs);
        H10Psftp.Samples empty = H10Psftp.parseSamples(new byte[0]);
        T.ok("an empty file: no samples, 1 s default", empty.values().length == 0 && empty.intervalMs == 1000);
        // a long R-R exercise round trip (8 h of beats)
        Random rnd = new Random(8L); int[] beats = new int[30000]; for (int i = 0; i < beats.length; i++) beats[i] = 600 + rnd.nextInt(700);
        H10Psftp.Samples big = H10Psftp.parseSamples(exercise(beats, true, 1));
        T.ok("30,000 beats written as the H10 would (packed) read back the same", big.hasRr && Arrays.equals(big.rr, beats));
        // fuzz: only PbError
        int other = 0; Random fz = new Random(1404L);
        for (int it = 0; it < 20000; it++) {
            byte[] v = new byte[fz.nextInt(60)]; fz.nextBytes(v);
            if (it % 3 == 0 && v.length > 2) { v[0] = (byte) 0xE2; v[1] = 0x01; }
            try { H10Psftp.parseSamples(v); } catch (H10Psftp.PbError e) { } catch (Throwable t) { other++; }
            try { H10Psftp.parseDir(v); } catch (H10Psftp.PbError e) { } catch (Throwable t) { other++; }
            try { H10Psftp.parseStatus(v); } catch (H10Psftp.PbError e) { } catch (Throwable t) { other++; }
        }
        T.eq("protobuf fuzz (20,000 fixed-seed inputs x 3 messages): nothing but PbError", 0, other);
    }

    /** A SAMPLES.BPB as the H10 would write it: recording_interval {seconds}, then rr_samples {rr_intervals packed} or heart_rate_samples packed. */
    static byte[] exercise(int[] v, boolean rr, int intervalS) {
        H10Psftp.PbOut packed = new H10Psftp.PbOut(); for (int x : v) packed.varint(x);
        H10Psftp.PbOut o = new H10Psftp.PbOut().bytes(1, new H10Psftp.PbOut().u(3, intervalS).done());
        if (rr) o.bytes(28, new H10Psftp.PbOut().bytes(1, packed.done()).done()); else o.bytes(2, packed.done());
        return o.done();
    }

    // ------------------------------------------------------------------ 6. the file
    static void fileRules(File dir) throws Exception {
        T.eq("R-R times: start + running sum, this beat included", "[1812, 2602, 3702]", Arrays.toString(H10Rec.times(new int[] { 812, 790, 1100 }, true, 1000, 1000)));
        T.eq("HR times: start + i x interval", "[1000, 2000, 3000]", Arrays.toString(H10Rec.times(new int[] { 60, 61, 62 }, false, 1000, 1000)));
        T.eq("headers", "phone_ms,rr_ms,source | phone_ms,bpm,source | ms_from_start,rr_ms,source", H10Rec.header(true, true) + " | " + H10Rec.header(false, true) + " | " + H10Rec.header(true, false));
        T.eq("file name", "h10_rr_rec_1797111907.csv", H10Rec.name(1797111907L, 1));
        T.eq("second name", "h10_rr_rec_1797111907_2.csv", H10Rec.name(1797111907L, 2));
        File d = new File(dir, "files1"); d.mkdirs();
        H10Psftp.Samples s = H10Psftp.parseSamples(exercise(new int[] { 812, 790, 1100 }, true, 1));
        H10Rec.Saved sv = H10Rec.save(d, s, 1797111907000L, true, 1797112000000L);
        T.ok("new file: written whole, read back 3 = 3", sv.ok && sv.rows == 3 && sv.appended == 3 && sv.file.equals("h10_rr_rec_1797111907.csv"));
        T.eq("its text", "phone_ms,rr_ms,source\n1797111907812,812,rec\n1797111908602,790,rec\n1797111909702,1100,rec\n", new String(Files.readAllBytes(new File(d, sv.file).toPath()), StandardCharsets.UTF_8));
        H10Psftp.Samples s5 = H10Psftp.parseSamples(exercise(new int[] { 812, 790, 1100, 900, 905 }, true, 1));
        H10Rec.Saved sv2 = H10Rec.save(d, s5, 1797111907000L, true, 1797113000000L);
        T.ok("a later fetch of the same exercise: only the 2 new lines appended, read back 5", sv2.ok && sv2.appended == 2 && sv2.rows == 5 && sv2.file.equals(sv.file));
        H10Rec.Saved sv3 = H10Rec.save(d, s5, 1797111907000L, true, 1797113000000L);
        T.ok("the same fetch again: nothing appended, still 5", sv3.ok && sv3.appended == 0 && sv3.rows == 5);
        H10Psftp.Samples other = H10Psftp.parseSamples(exercise(new int[] { 700, 701 }, true, 1));
        H10Rec.Saved sv4 = H10Rec.save(d, other, 1797111907000L, true, 1797113000000L);
        T.ok("other beats under the same second: the next name _2, the first file untouched", sv4.ok && sv4.file.equals("h10_rr_rec_1797111907_2.csv") && H10Rec.read(new File(d, sv.file)).n == 5);
        Files.write(new File(d, "h10_rr_rec_1797200000.csv").toPath(), "phone_ms,rr_ms,source\nbroken line\n".getBytes(StandardCharsets.UTF_8));
        H10Rec.Saved sv5 = H10Rec.save(d, other, 1797200000000L, true, 1797200100000L);
        T.ok("a malformed file of that name is left alone: _2", sv5.ok && sv5.file.equals("h10_rr_rec_1797200000_2.csv") && new String(Files.readAllBytes(new File(d, "h10_rr_rec_1797200000.csv").toPath()), StandardCharsets.UTF_8).contains("broken line"));
        H10Psftp.Samples hr = H10Psftp.parseSamples(exercise(new int[] { 60, 61 }, false, 1));
        H10Rec.Saved sv6 = H10Rec.save(d, hr, 1797300000000L, true, 1797300100000L);
        T.eq("HR file", "phone_ms,bpm,source\n1797300000000,60,rec\n1797300001000,61,rec\n", new String(Files.readAllBytes(new File(d, sv6.file).toPath()), StandardCharsets.UTF_8));
        H10Rec.Saved sv7 = H10Rec.save(d, other, 0L, false, 1797400000000L);
        T.ok("start unknown: ms_from_start, named after the fetch second", sv7.ok && sv7.file.equals("h10_rr_rec_1797400000.csv") && new String(Files.readAllBytes(new File(d, sv7.file).toPath()), StandardCharsets.UTF_8).startsWith("ms_from_start,rr_ms,source\n700,700,rec\n1401,701,rec\n"));
        H10Rec.Saved sv8 = H10Rec.save(new File(d, "no/such/dir"), s, 1797500000000L, true, 1797500000000L);
        T.ok("a folder that cannot be written: not ok (the caller does not remove the exercise)", !sv8.ok && sv8.why.contains("could not write"));
        H10Rec.Saved sv9 = H10Rec.save(d, empty(), 1797600000000L, true, 1797600000000L);
        T.ok("no samples: ok, no file", sv9.ok && sv9.file.isEmpty() && !new File(d, "h10_rr_rec_1797600.csv").exists());
        H10Rec.Read rb = H10Rec.read(new File(d, sv.file)); long[] tt = H10Rec.times(s5.values(), true, 1000, 1797111907000L);
        T.ok("read-back check: the written file holds exactly the samples", H10Rec.holds(rb, "phone_ms,rr_ms,source", tt, s5.values()));
        int[] v2 = s5.values().clone(); v2[3]++; long[] t2 = tt.clone(); t2[4]++;
        T.ok("read-back check: one value, one time, the header or the count different -> not held", !H10Rec.holds(rb, "phone_ms,rr_ms,source", tt, v2) && !H10Rec.holds(rb, "phone_ms,rr_ms,source", t2, s5.values())
                && !H10Rec.holds(rb, "phone_ms,bpm,source", tt, s5.values()) && !H10Rec.holds(rb, "phone_ms,rr_ms,source", Arrays.copyOf(tt, 4), Arrays.copyOf(s5.values(), 4)) && !H10Rec.holds(null, "x", tt, v2));
        T.ok("save() decides by that check (source)", T.text(SRC + "H10Rec.java").contains("boolean match = holds(back, head, t, v);"));
        T.eq("ids: MGH + unix second; its second read back; anything else -1", "MGH1797111907 1797111907 -1 -1 -1", H10Rec.newId(1797111907123L) + " " + H10Rec.idSecond("MGH1797111907") + " " + H10Rec.idSecond("XYZ1797111907") + " " + H10Rec.idSecond("MGH12") + " " + H10Rec.idSecond(null));
        T.ok("gap rule: 60 s or more fetches; under 60 s and the first link (-1) do not", H10Rec.fetchAfterGap(60000L) && !H10Rec.fetchAfterGap(59999L) && !H10Rec.fetchAfterGap(-1L));
        T.ok("ready rule: 4 s after the ECG came up with ACC settled; ACC mid-setup waits up to 20 s", !H10Rec.ready(1000L, 4999L, false) && H10Rec.ready(1000L, 5000L, false) && !H10Rec.ready(1000L, 20999L, true) && H10Rec.ready(1000L, 21000L, true) && !H10Rec.ready(0L, 99999L, false));
        T.ok("authentication statuses 5 / 8 / 15 / 137", H10Rec.authStatus(5) && H10Rec.authStatus(8) && H10Rec.authStatus(15) && H10Rec.authStatus(137) && !H10Rec.authStatus(133) && !H10Rec.authStatus(0));
    }

    static H10Psftp.Samples empty() { return H10Psftp.parseSamples(new byte[0]); }

    // ------------------------------------------------------------------ 7. the state machine against a simulated H10
    /** A simulated H10 file service and the recorder's side of the link. Events (write callbacks, notification-switch callbacks, response frames) queue up and run in order. */
    static final class Fake implements H10Rec.Port {
        // the H10
        boolean recOn = false; String recId = ""; boolean recRr = true; final List<Integer> vals = new ArrayList<>(); boolean exercise = false;
        boolean rrOk = true, statusNotImpl = false, refuseGetWhileRec = false, silent = false; int startErr = 0, getErr = 0, removeErr = 0, stopErr = 0, cccdStatus = 0, d2hStatus = 0, writeStatus = 0;
        int busy = 0, dropFrame = -1, frameSize = 20; String dirName = "00/";
        byte[] raw = null;      // review 139: when set, the SAMPLES.BPB bytes the H10 returns
        // the phone side
        final List<Runnable> q = new ArrayList<>(); H10Rec rec; long now = 1797111900000L; File dir; final Map<String, String> prefs = new HashMap<>();
        final List<String> log = new ArrayList<>(); final List<String> ops = new ArrayList<>(); int stopDones = 0, frames = 0, interrupts = 0, badHeaders = 0, sentFrames = 0;
        private final ByteArrayOutputStream msg = new ByteArrayOutputStream(); private int seq = 0; private boolean first = true;
        boolean linkUp = true;

        Fake(File dir) { this.dir = dir; }
        @Override public boolean notifyOn(final UUID ch) {
            if (!linkUp) return false;
            if (busy > 0) { busy--; return false; }
            final int st = H10Psftp.MTU.equals(ch) ? cccdStatus : d2hStatus;
            q.add(new Runnable() { public void run() { rec.onNotifySwitch(ch, st, now); } });
            ops.add("SWITCH " + (H10Psftp.MTU.equals(ch) ? "MTU" : "D2H"));
            return true;
        }
        @Override public boolean write(byte[] f, boolean withResponse) {
            if (!linkUp) return false;
            if (busy > 0) { busy--; return false; }
            frames++;
            q.add(new Runnable() { public void run() { rec.onWritten(writeStatus, now); } });
            if (withResponse && Arrays.equals(f, H10Psftp.INTERRUPT)) { interrupts++; return true; }
            int h = f[0] & 255, next = h & 1, st = (h >> 1) & 3, sq = h >> 4;
            if (next != (first ? 0 : 1) || sq != seq || (st != 1 && st != 3) || f.length > 229) badHeaders++;
            msg.write(f, 1, f.length - 1); first = false; seq = (seq + 1) & 15;
            if (st == 1) { byte[] m = msg.toByteArray(); msg.reset(); first = true; seq = 0; handle(m); }
            return true;
        }
        @Override public void log(String s) { log.add(s); }
        @Override public File dir() { return dir; }
        @Override public String get(String k) { String v = prefs.get(k); return v == null ? "" : v; }
        @Override public void put(String k, String v) { prefs.put(k, v); }
        @Override public void stopDone() { stopDones++; }

        /** One host message, decoded independently of H10Psftp (bytes by hand), answered as the H10 would. */
        void handle(byte[] m) {
            try { handle2(m); } catch (RuntimeException e) { ops.add("MALFORMED"); err(101); }
        }
        void handle2(byte[] m) {
            if (silent) { ops.add("SILENT"); return; }
            if ((m[1] & 0x80) != 0) {
                int id = (m[0] & 255) | ((m[1] & 0x7F) << 8); byte[] p = Arrays.copyOfRange(m, 2, m.length);
                ops.add("QUERY " + id);
                if (id == 16) { if (statusNotImpl) { err(201); return; } ok(recOn || !recId.isEmpty() ? status() : new byte[0]); return; }
                if (id == 15) { if (stopErr != 0) { err(stopErr); return; } recOn = false; ok(new byte[0]); return; }
                if (id == 14) {
                    if (startErr != 0) { err(startErr); return; }
                    if (recOn) { err(106); return; }
                    int type = p[1] & 255; String idStr = new String(Arrays.copyOfRange(p, 8, p.length), StandardCharsets.UTF_8);
                    if (p[0] != 0x08 || p[2] != 0x12 || p[3] != 0x02 || p[4] != 0x18 || p[5] != 0x01 || p[6] != 0x1A || (p[7] & 255) != p.length - 8) { err(102); return; }
                    if (type == 16 && !rrOk) { err(102); return; }
                    recOn = true; recId = idStr; recRr = type == 16; vals.clear(); exercise = true; ok(new byte[0]); return;
                }
                err(101); return;
            }
            int len = (m[0] & 255) | ((m[1] & 0x7F) << 8);
            byte[] op = Arrays.copyOfRange(m, 2, 2 + len);
            int cmd = op[1]; String path = new String(Arrays.copyOfRange(op, 4, 4 + (op[3] & 255)), StandardCharsets.UTF_8);
            ops.add((cmd == 0 ? "GET " : cmd == 3 ? "REMOVE " : "OP" + cmd + " ") + path);
            String file = "/" + dirName + "SAMPLES.BPB";
            if (cmd == 0 && path.equals("/")) { ok(exercise ? new H10Psftp.PbOut().bytes(1, new H10Psftp.PbOut().str(1, dirName).u(2, 0).done()).done() : new byte[0]); return; }
            if (cmd == 0 && path.equals("/" + dirName)) { ok(exercise ? new H10Psftp.PbOut().bytes(1, new H10Psftp.PbOut().str(1, "SAMPLES.BPB").u(2, vals.size() * 2).done()).done() : new byte[0]); return; }
            if (cmd == 0 && path.equals(file)) {
                if (!exercise) { err(103); return; }
                if (getErr != 0) { err(getErr); return; }
                if (recOn && refuseGetWhileRec) { err(106); return; }
                if (raw != null) { ok(raw); return; }
                int[] v = new int[vals.size()]; for (int i = 0; i < v.length; i++) v[i] = vals.get(i);
                ok(exercise(v, recRr, 1)); return;
            }
            if (cmd == 3 && path.equals(file)) { if (removeErr != 0) { err(removeErr); return; } exercise = false; vals.clear(); recId = ""; ok(new byte[0]); return; }
            err(103);
        }
        byte[] status() { H10Psftp.PbOut o = new H10Psftp.PbOut().u(1, recOn ? 1 : 0); if (!recId.isEmpty()) o.str(2, recId); return o.done(); }
        void ok(byte[] payload) {
            List<byte[]> fs = payload.length == 0 ? java.util.Collections.singletonList(b(0x00, 0x00, 0x00)) : H10Psftp.frames(payload, frameSize);
            int k = 0;
            for (final byte[] f : fs) { final int idx = k++; if (idx == dropFrame) { dropFrame = -1; continue; } sentFrames++; q.add(new Runnable() { public void run() { rec.onNotify(H10Psftp.MTU, f, now); } }); }
        }
        void err(int code) { final byte[] f = b(0x00, code & 255, code >> 8); sentFrames++; q.add(new Runnable() { public void run() { rec.onNotify(H10Psftp.MTU, f, now); } }); }
        void run() { int guard = 0; while (!q.isEmpty() && guard++ < 100000) { Runnable r = q.remove(0); r.run(); } }
        void ticks(int seconds) { for (int i = 0; i < seconds; i++) { now += 1000L; rec.tick(now); run(); } }
        void beats(int n, int rr) { if (recOn) for (int i = 0; i < n; i++) vals.add(rr + (i % 7)); now += (long) n * rr; }
        void begin(long gap) { rec.begin(now, true, 232, gap, true); run(); }
        boolean logHas(String s) { for (String l : log) if (l.contains(s)) return true; return false; }
        int count(String op) { int n = 0; for (String o : ops) if (o.equals(op)) n++; return n; }
    }

    static Fake fresh(File root, String name) {
        File d = new File(root, name); d.mkdirs();
        Fake f = new Fake(d); f.frameSize = 229; f.rec = new H10Rec(f, TimeZone.getTimeZone("Europe/London")); f.rec.start(f.now); return f;
    }

    // 0.147.0 H1 begin
    /** 0.147.0 H1 (19 Dec H10MEM failure, audit_stable M5 + M6): every reconnect of a recording asks the status; a recording the H10 ended by itself is fetched and a new one started;
     *  one still running with this session's id is left alone (nothing fetched under 60 s); a GET running past its listed size fails and the lines say frames / bytes. */
    static void h1(File root) throws Exception {
        Fake s = fresh(root, "H1STOPPED"); s.begin(-1L); String id = s.rec.sessionId; long t0 = s.now;
        T.eq("H1: the first link after a START (also a process start) asks the status first", "QUERY 16", s.ops.get(2));
        s.beats(30, 1000);                                     // 30 s of R-R (60 B listed), then the H10 ends its recording at the link loss (19 Dec 13:04:17)
        s.rec.linkGone(s.now); s.recOn = false; long lost = s.now; s.now += 3000L;
        int k = s.ops.size(); s.begin(s.now - lost + 8000L);   // back after 11 s of no live data
        T.eq("H1: reconnect after 11 s with the recording ended: status, list, fetch, remove, new recording", "[SWITCH MTU, SWITCH D2H, QUERY 16, GET /, GET /00/, GET /00/SAMPLES.BPB, REMOVE /00/SAMPLES.BPB, QUERY 14]", s.ops.subList(k, s.ops.size()).toString());
        H10Rec.Read r = H10Rec.read(new File(s.dir, "h10_rr_rec_" + (t0 / 1000) + ".csv"));
        T.ok("H1: the ended recording's 30 beats are on the phone, from its start", r.ok && r.n == 30 && r.t[0] == t0 + r.v[0]);
        T.ok("H1: a new recording runs under a new id; the log says the H10 stopped it by itself", s.rec.state == H10Rec.REC && s.recOn && !id.equals(s.rec.sessionId) && s.logHas("the H10 stopped this session's recording " + id + " by itself"));
        Fake o = fresh(root, "H1RUNNING"); o.begin(-1L); String oid = o.rec.sessionId; o.beats(30, 1000); o.rec.linkGone(o.now); long ol = o.now; o.now += 3000L;
        int ko = o.ops.size(); o.begin(o.now - ol + 8000L);
        T.eq("H1: reconnect after 11 s, still recording with this session's id: status only", "[SWITCH MTU, SWITCH D2H, QUERY 16]", o.ops.subList(ko, o.ops.size()).toString());
        T.ok("H1: nothing fetched, no new recording, same id, still recording", o.rec.state == H10Rec.REC && oid.equals(o.rec.sessionId) && o.count("QUERY 14") == 1 && o.count("GET /") == 1 && o.count("GET /00/SAMPLES.BPB") == 0 && o.recOn);
        Fake g = fresh(root, "H1GAP"); g.refuseGetWhileRec = true; g.begin(-1L); g.beats(100, 800); g.rec.linkGone(g.now); long gl = g.now; g.beats(100, 800);
        int kg = g.ops.size(); g.begin(g.now - gl);
        T.ok("H1: a reconnect of 60 s or more fetches as before", g.ops.subList(kg, g.ops.size()).toString().equals("[SWITCH MTU, SWITCH D2H, QUERY 16, GET /, GET /00/, GET /00/SAMPLES.BPB]") && g.logHas("fetching what the H10 recorded meanwhile"));
        // M6: a 60-B listing answered with a reply that runs on in MORE frames
        Fake m = fresh(root, "H1LONG"); m.begin(-1L); m.beats(30, 1000); m.raw = new byte[5000]; m.rec.atStop(m.now); m.ticks(1);
        T.ok("H1 M6: a GET longer than its listed size + one frame fails: 'reply longer than the file' with bytes and frames", m.logHas("reply longer than the file (456 bytes in 2 frames for a file listed at 60 bytes)"));
        T.ok("H1 M6: the first MORE frames of the GET are logged with bytes so far", m.logHas("RX fetch /00/SAMPLES.BPB: frame 1 MORE (") && m.logHas("228 bytes so far of 60 listed"));
        T.ok("H1 M6: the exercise stays on the H10 and STOP ends", m.exercise && m.count("REMOVE /00/SAMPLES.BPB") == 0 && m.stopDones == 1 && m.logHas("it stays on the H10"));
        Fake q = fresh(root, "H1SILENT"); q.begin(-1L); q.beats(30, 1000); q.silent = true; q.rec.atStop(q.now); q.ticks(200);
        T.ok("H1 M6: the frame-timeout line says what was received", q.logHas("stop recording: no response in 30 s (stop recording: 0 frames, 0 bytes received)"));
        Fake lim = fresh(root, "H1LIMIT"); lim.begin(-1L); lim.beats(30, 1000); lim.silent = true; lim.rec.atStop(lim.now); lim.ticks(1);      // the stop query goes out, unanswered
        List<byte[]> more = H10Psftp.frames(new byte[3000], 229); int fed = 0;
        while (lim.stopDones == 0 && fed < 12) { lim.now += 20000L; lim.rec.onNotify(H10Psftp.MTU, more.get(fed++), lim.now); lim.rec.tick(lim.now); lim.run(); }      // a MORE frame every 20 s keeps the step alive
        T.ok("H1 M6: the STOP-limit line says what the running step had received", lim.stopDones == 1 && lim.logHas("not finished in 120 s (stop recording: " + fed + " frames, " + (fed * 228) + " bytes received): what is on the H10 stays there"));
    }
    // 0.147.0 H1 end
    static String text(File f) throws Exception { return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8); }

    static void machine(File root) throws Exception {
        // ---- A: the whole path: START -> out of range -> reconnect (fetch refused while recording: deferred) -> STOP -> fetch -> write -> read back -> remove
        Fake f = fresh(root, "A"); f.refuseGetWhileRec = true;
        T.eq("A: before begin nothing is sent", 0, f.ops.size());
        T.eq("A: panel while waiting", "H10 memory: waiting for the ECG link", f.rec.statusLine(f.now));
        f.begin(-1L);
        T.eq("A: START: switches (request characteristic, device-to-host), status, list /, start R-R", "[SWITCH MTU, SWITCH D2H, QUERY 16, GET /, QUERY 14]", f.ops.toString());
        T.ok("A: recording, this session's id saved with its start", f.rec.state == H10Rec.REC && f.rec.sessionId.equals("MGH" + (f.now / 1000)) && f.prefs.get(H10Rec.K_ID).equals(f.rec.sessionId) && f.prefs.get(H10Rec.K_START).equals(Long.toString(f.now)) && f.prefs.get(H10Rec.K_KIND).equals("RR"));
        long t0 = f.now; String id = f.rec.sessionId;
        T.ok("A: panel 'H10 memory: recording since HH:MM'", f.rec.statusLine(f.now).equals("H10 memory: recording since " + f.rec.hhmm(t0)));
        T.ok("A: log lines: status, started", f.logHas("H10MEM status: recording off") && f.logHas("H10MEM started: R-R recording " + id));
        T.eq("A: every frame well formed (header bits, sequence, size)", 0, f.badHeaders);
        f.beats(3000, 800);                                                        // 40 min with the phone near
        f.rec.linkGone(f.now); long lastLive = f.now;
        f.beats(4000, 800);                                                        // 53 min out of range
        int sent = f.ops.size(); f.begin(f.now - lastLive);
        T.ok("A: reconnect after 53 min: status, then the fetch is tried", f.ops.subList(sent, f.ops.size()).toString().equals("[SWITCH MTU, SWITCH D2H, QUERY 16, GET /, GET /00/, GET /00/SAMPLES.BPB]"));
        T.ok("A: the H10 refused the fetch while recording: deferred to STOP, still recording, nothing removed", f.rec.state == H10Rec.REC && f.logHas("deferred to STOP") && f.exercise && f.count("REMOVE /00/SAMPLES.BPB") == 0);
        f.beats(1000, 800);
        T.ok("A: STOP with the link up: the H10 memory takes the STOP", f.rec.atStop(f.now));
        f.run(); f.now += 599L; f.rec.tick(f.now); f.run();
        T.eq("A: nothing is sent in the first 600 ms after STOP (the ECG / ACC stop writes go first)", sent + 6, f.ops.size());
        f.now += 1L; f.rec.tick(f.now); f.run();
        T.ok("A: at 600 ms the STOP sequence starts", f.ops.size() > sent + 6);
        File out = new File(f.dir, "h10_rr_rec_" + (t0 / 1000) + ".csv");
        T.ok("A: STOP sequence: stop, list, fetch, remove", f.ops.subList(sent + 6, f.ops.size()).toString().equals("[QUERY 15, GET /, GET /00/, GET /00/SAMPLES.BPB, REMOVE /00/SAMPLES.BPB]"));
        T.ok("A: stopDone called once, state done, nothing left on the H10", f.stopDones == 1 && f.rec.state == H10Rec.DONE && !f.exercise && !f.recOn);
        H10Rec.Read rd = H10Rec.read(out);
        T.ok("A: the file holds all 8,000 beats, first at start + first R-R, times = start + running sum", rd.ok && rd.n == 8000 && rd.t[0] == t0 + rd.v[0] && rd.t[7999] == t0 + sum(rd.v));
        T.ok("A: header phone_ms,rr_ms,source", rd.head.equals("phone_ms,rr_ms,source"));
        T.ok("A: the saved id is cleared after the checked removal", f.prefs.get(H10Rec.K_ID).isEmpty());
        T.ok("A: panel after STOP: fetched 8000 beats to the file, removed", f.rec.statusLine(f.now).startsWith("H10 memory: fetched 8000 beats at ") && f.rec.statusLine(f.now).contains("to " + out.getName() + ", removed from the H10"));
        T.ok("A: log: fetched, written, removed, STOP sequence over", f.logHas("H10MEM fetched /00/SAMPLES.BPB") && f.logHas("H10MEM written " + out.getName()) && f.logHas("H10MEM removed /00/SAMPLES.BPB") && f.logHas("H10MEM STOP sequence over"));
        T.eq("A: every frame well formed", 0, f.badHeaders);

        // ---- B: the fetch is allowed while recording: the reconnect writes what is there, STOP appends only the rest
        Fake g = fresh(root, "B"); g.begin(-1L); long tb = g.now;
        g.beats(2000, 900); g.rec.linkGone(g.now); long lb = g.now; g.beats(3000, 900);
        g.begin(g.now - lb);
        File ob = new File(g.dir, "h10_rr_rec_" + (tb / 1000) + ".csv");
        T.ok("B: reconnect: 5,000 beats written, the H10 records on, not removed", H10Rec.read(ob).n == 5000 && g.recOn && g.exercise && g.count("REMOVE /00/SAMPLES.BPB") == 0 && g.rec.state == H10Rec.REC);
        T.ok("B: panel: recording since, fetched 5000 beats at", g.rec.statusLine(g.now).startsWith("H10 memory: recording since " + g.rec.hhmm(tb) + "; fetched 5000 beats at "));
        long mod = ob.length(); g.beats(1500, 900);
        T.ok("B: STOP", g.rec.atStop(g.now)); g.ticks(1);
        H10Rec.Read rb = H10Rec.read(ob);
        T.ok("B: STOP appended only the 1,500 new lines (the first 5,000 unchanged), 6,500 in all, removed", rb.n == 6500 && g.logHas("1500 new lines, 6500 lines read back = 6500 samples") && !g.exercise && text(ob).length() > mod);
        // was: // a reconnect under 60 s sends nothing      // 0.147.0 H1 (was)
        // a reconnect under 60 s asks the status only (0.147.0 H1: before, it sent nothing)      // 0.147.0 H1
        Fake c = fresh(root, "C"); c.begin(-1L); c.rec.linkGone(c.now); int before = c.ops.size(); c.now += 30000L; c.begin(30000L);
        // was: T.ok("C: reconnect after 30 s: nothing sent, a log line", c.ops.size() == before && c.logHas("back after 30 s without live data: nothing to fetch"));      // 0.147.0 H1 (was)
        T.ok("C: reconnect after 30 s: switches and the status query only (no fetch, no new recording), a log line", c.ops.subList(before, c.ops.size()).toString().equals("[SWITCH MTU, SWITCH D2H, QUERY 16]") && c.logHas("back after 30 s without live data: asking the recording status") && c.rec.state == H10Rec.REC);      // 0.147.0 H1: renewed on purpose: audit_stable M5
        // was: // STOP after a short reconnect: the switches are set first on that link      // 0.147.0 H1 (was)
        // STOP after a short reconnect: the switches were set by the status query on that link      // 0.147.0 H1
        // was: T.ok("C: STOP on a link where nothing was switched on yet", c.rec.atStop(c.now)); c.ticks(1);      // 0.147.0 H1 (was)
        T.ok("C: STOP after the short reconnect", c.rec.atStop(c.now)); c.ticks(1);      // 0.147.0 H1
        // was: T.ok("C: switches, then stop / list / fetch / remove", c.ops.subList(before, c.ops.size()).toString().equals("[SWITCH MTU, SWITCH D2H, QUERY 15, GET /, GET /00/, GET /00/SAMPLES.BPB, REMOVE /00/SAMPLES.BPB]") && c.stopDones == 1);      // 0.147.0 H1 (was)
        T.ok("C: switches and status (reconnect), then stop / list / fetch / remove", c.ops.subList(before, c.ops.size()).toString().equals("[SWITCH MTU, SWITCH D2H, QUERY 16, QUERY 15, GET /, GET /00/, GET /00/SAMPLES.BPB, REMOVE /00/SAMPLES.BPB]") && c.stopDones == 1);      // 0.147.0 H1: renewed on purpose: the reconnect's status query comes first

        // ---- refusal paths
        Fake n = fresh(root, "N1"); n.statusNotImpl = true; n.begin(-1L);
        T.ok("not supported (status NOT_IMPLEMENTED): no start; 'not supported'", n.rec.state == H10Rec.NOSUP && n.count("QUERY 14") == 0 && n.rec.statusLine(n.now).startsWith("H10 memory: not supported") && n.logHas("not supported"));
        T.ok("not supported: STOP closes as before", !n.rec.atStop(n.now) && n.stopDones == 0);
        int nOps = n.ops.size(); n.rec.linkGone(n.now); n.begin(120000L);
        T.eq("not supported: nothing more on later links", nOps, n.ops.size());
        Fake ns = fresh(root, "N2"); ns.rec.begin(ns.now, false, 232, -1L, true); ns.run();
        T.ok("no file service: not supported, nothing sent", ns.rec.state == H10Rec.NOSUP && ns.ops.isEmpty() && ns.rec.statusLine(ns.now).contains("no file service"));
        Fake hr = fresh(root, "HR"); hr.rrOk = false; hr.begin(-1L); long th = hr.now;
        T.ok("R-R refused: heart rate every 1 s started instead", hr.rec.state == H10Rec.REC && !hr.rec.sessionRr && hr.count("QUERY 14") == 2 && !hr.recRr && hr.logHas("trying heart rate every 1 s") && hr.prefs.get(H10Rec.K_KIND).equals("HR"));
        T.ok("HR: panel says so", hr.rec.statusLine(hr.now).endsWith("(HR every 1 s)"));
        hr.beats(120, 1000); hr.rec.atStop(hr.now); hr.ticks(1);
        H10Rec.Read rh = H10Rec.read(new File(hr.dir, "h10_rr_rec_" + (th / 1000) + ".csv"));
        T.ok("HR: file phone_ms,bpm,source, 120 samples 1 s apart from the start, removed", rh.ok && rh.head.equals("phone_ms,bpm,source") && rh.n == 120 && rh.t[0] == th && rh.t[119] == th + 119000L && !hr.exercise);
        Fake full = fresh(root, "FULL"); full.startErr = 205; full.begin(-1L);
        T.ok("memory full: refused, log says the memory is full, the ECG goes on", full.rec.state == H10Rec.REFUSED && full.logHas("DISK_FULL: the H10's memory is full") && full.rec.statusLine(full.now).contains("memory is full"));
        T.ok("memory full: STOP closes as before", !full.rec.atStop(full.now));
        Fake bat = fresh(root, "BAT"); bat.startErr = 209; bat.begin(-1L);
        T.ok("battery low: refused (no HR retry)", bat.rec.state == H10Rec.REFUSED && bat.count("QUERY 14") == 1 && bat.logHas("battery is low"));
        Fake fo = fresh(root, "FOREIGN"); fo.recOn = true; fo.recId = "POLARBEAT1"; fo.exercise = true; fo.vals.add(800); fo.begin(-1L);
        T.ok("another app's recording running: left alone (no stop, no fetch, no start)", fo.rec.state == H10Rec.FOREIGN && fo.count("QUERY 15") == 0 && fo.count("QUERY 14") == 0 && fo.recOn && fo.rec.statusLine(fo.now).contains("left alone"));
        T.ok("another recording: STOP closes as before, the H10 keeps it", !fo.rec.atStop(fo.now) && fo.exercise);
        // an older app recording still running at START
        Fake old = fresh(root, "OLD"); long oldS = old.now / 1000L - 7200L; old.recOn = true; old.recId = "MGH" + oldS; old.exercise = true; for (int i = 0; i < 500; i++) old.vals.add(1000);
        old.begin(-1L);
        File oo = new File(old.dir, "h10_rr_rec_" + oldS + ".csv");
        T.ok("old app recording: stopped, fetched, saved (start from its id), removed, then a new one", old.ops.toString().equals("[SWITCH MTU, SWITCH D2H, QUERY 16, QUERY 15, GET /, GET /00/, GET /00/SAMPLES.BPB, REMOVE /00/SAMPLES.BPB, QUERY 14]")
                && H10Rec.read(oo).n == 500 && H10Rec.read(oo).t[0] == oldS * 1000L + 1000L && old.rec.state == H10Rec.REC && old.recOn && !old.rec.sessionId.equals("MGH" + oldS));
        // an old stopped exercise with the app's record (prefs)
        Fake st = fresh(root, "STOPPED"); long savedStart = st.now - 3600000L; st.prefs.put(H10Rec.K_ID, "MGH" + (savedStart / 1000)); st.prefs.put(H10Rec.K_START, Long.toString(savedStart + 400));
        st.exercise = true; st.recRr = true; for (int i = 0; i < 300; i++) st.vals.add(750); st.begin(-1L);
        File os = new File(st.dir, "h10_rr_rec_" + ((savedStart + 400) / 1000) + ".csv");
        T.ok("old stopped exercise with the app's record: fetched, saved from the saved start, removed, new recording", H10Rec.read(os).n == 300 && H10Rec.read(os).t[0] == savedStart + 400 + 750 && st.count("REMOVE /00/SAMPLES.BPB") == 1 && st.rec.state == H10Rec.REC);
        // an old exercise that is not the app's: saved with ms_from_start, NOT removed
        Fake un = fresh(root, "UNKNOWN"); un.exercise = true; un.recRr = true; for (int i = 0; i < 50; i++) un.vals.add(900); un.begin(-1L);
        H10Rec.Read ru = H10Rec.read(new File(un.dir, "h10_rr_rec_" + (un.now / 1000) + ".csv"));
        T.ok("old exercise not the app's: saved (ms_from_start), NOT removed; a start is then tried", ru.ok && ru.n == 50 && ru.head.startsWith("ms_from_start") && un.count("REMOVE /00/SAMPLES.BPB") == 0 && un.logHas("kept on the H10: not this app's exercise") && un.count("QUERY 14") == 1);
        // fetch fails at STOP: NOT removed
        Fake ff = fresh(root, "FETCHFAIL"); ff.begin(-1L); ff.beats(100, 800); ff.getErr = 202; ff.rec.atStop(ff.now); ff.ticks(1);
        T.ok("fetch fails at STOP: NOT removed, stopDone, the panel says it stays", ff.exercise && ff.count("REMOVE /00/SAMPLES.BPB") == 0 && ff.stopDones == 1 && ff.logHas("it stays on the H10"));
        T.ok("fetch fails at STOP: the saved id is kept for the next START", !ff.prefs.get(H10Rec.K_ID).isEmpty());
        // file write fails at STOP: NOT removed
        Fake wf = fresh(root, "WRITEFAIL"); wf.begin(-1L); wf.beats(100, 800); wf.dir = new File(wf.dir, "missing/folder"); wf.rec.atStop(wf.now); wf.ticks(1);
        T.ok("file write fails: NOT removed, stopDone, logged", wf.exercise && wf.count("REMOVE /00/SAMPLES.BPB") == 0 && wf.stopDones == 1 && wf.logHas("the exercise is NOT removed from the H10") && wf.rec.statusLine(wf.now).contains("not removed"));
        // remove refused: the file is complete, logged
        Fake rf = fresh(root, "REMOVEFAIL"); rf.begin(-1L); rf.beats(10, 800); rf.removeErr = 106; rf.rec.atStop(rf.now); rf.ticks(1);
        T.ok("remove refused: logged, the file complete, stopDone", rf.exercise && rf.logHas("not removed: OPERATION_NOT_PERMITTED") && rf.stopDones == 1 && rf.prefs.get(H10Rec.K_ID).length() > 0);
        // stop refused (already stopped): the list / fetch go on
        Fake sr = fresh(root, "STOPREFUSED"); sr.begin(-1L); sr.beats(10, 800); sr.stopErr = 106; sr.recOn = false; sr.rec.atStop(sr.now); sr.ticks(1);
        T.ok("stop answered with an error: fetched and removed anyway", !sr.exercise && sr.logHas("listing the files anyway") && sr.stopDones == 1);
        // pairing refused
        Fake pr = fresh(root, "PAIR"); pr.cccdStatus = 5; pr.begin(-1L);
        T.ok("notification switch refused with status 5: needs pairing, nothing else sent", pr.rec.state == H10Rec.PAIR && pr.ops.toString().equals("[SWITCH MTU]") && pr.rec.statusLine(pr.now).contains("paired") && pr.logHas("wants to be paired"));
        pr.rec.linkGone(pr.now); pr.rec.begin(pr.now, true, 232, 70000L, false); pr.run();
        T.ok("still not paired on the next link: not tried again (no pairing prompt loop)", pr.ops.size() == 1 && pr.logHas("still not paired"));
        pr.cccdStatus = 0; pr.rec.linkGone(pr.now); pr.rec.begin(pr.now, true, 232, 70000L, true); pr.run();
        T.ok("paired now: tried again and recording", pr.rec.state == H10Rec.REC && pr.count("QUERY 14") == 1);
        Fake pw = fresh(root, "PAIRW"); pw.writeStatus = 15; pw.begin(-1L);
        T.ok("a write refused with status 15: needs pairing", pw.rec.state == H10Rec.PAIR);
        // busy link
        Fake bz = fresh(root, "BUSY"); bz.busy = 3; bz.begin(-1L);
        T.ok("busy link: the switch waits (nothing sent yet)", bz.ops.isEmpty() && bz.rec.state == H10Rec.SETUP);
        bz.ticks(5);
        T.ok("busy link: taken on later ticks, recording", bz.rec.state == H10Rec.REC);
        Fake bz2 = fresh(root, "BUSY2"); bz2.begin(-1L); bz2.rec.linkGone(bz2.now); bz2.busy = 1000; bz2.begin(70000L); bz2.ticks(12);
        T.ok("a link busy for 11 tries: the step fails, recording goes on (REC), logged", bz2.rec.state == H10Rec.REC && bz2.logHas("not taken (10 tries)"));
        // lost response frame -> interrupt, step fails, tried again on the next link
        // the samples file's 2nd response frame is lost (20-byte frames both ways: ATT MTU 23)
        Fake lf2 = fresh(root, "LOST2"); lf2.frameSize = 20; lf2.exercise = true; for (int i = 0; i < 200; i++) lf2.vals.add(800); lf2.prefs.put(H10Rec.K_ID, "MGH1797000000"); lf2.prefs.put(H10Rec.K_START, "1797000000000");
        lf2.dropFrame = -1; lf2.rec.begin(lf2.now, true, 23, -1L, true);
        // let the status / list answers through, then drop a frame of the samples file
        while (!lf2.q.isEmpty()) { Runnable r = lf2.q.remove(0); r.run(); if (lf2.ops.contains("GET /00/") && lf2.dropFrame == -1 && !lf2.ops.contains("GET /00/SAMPLES.BPB")) lf2.dropFrame = 1; }
        T.ok("a lost response frame (device said MORE): interrupt 00 00 00 sent, the step fails, nothing removed, tried again on the next link", lf2.interrupts == 1 && lf2.rec.state == H10Rec.IDLE && lf2.exercise && lf2.logHas("frame lost") && lf2.logHas("interrupt frame sent"));
        T.ok("lost frame: no new recording over the old exercise", lf2.count("QUERY 14") == 0);
        lf2.rec.linkGone(lf2.now); lf2.begin(-1L);
        T.ok("lost frame: the next link fetches, saves, removes and starts", !lf2.exercise || lf2.recOn);
        T.ok("lost frame: the old exercise is in its file", H10Rec.read(new File(lf2.dir, "h10_rr_rec_1797000000.csv")).n == 200);
        T.eq("lost frame: every host frame at ATT MTU 23 well formed", 0, lf2.badHeaders);
        // no answer
        Fake si = fresh(root, "SILENT"); si.silent = true; si.begin(-1L); si.ticks(29);
        T.ok("no answer for 29 s: still waiting", si.rec.state == H10Rec.BUSY); si.ticks(2);
        T.ok("no answer in 30 s: the step fails, tried again on the next link", si.rec.state == H10Rec.IDLE && si.logHas("no response in 30 s"));
        // link lost during the STOP sequence
        Fake ll = fresh(root, "LINKSTOP"); ll.begin(-1L); ll.beats(50, 800); ll.rec.atStop(ll.now); ll.silent = true; ll.ticks(1);
        T.ok("link lost during the STOP sequence: linkGone says so (the recorder closes as before), nothing removed", ll.rec.linkGone(ll.now) && ll.exercise && ll.rec.state == H10Rec.DONE && ll.rec.statusLine(ll.now).contains("stays there"));
        // STOP time limit: the stop query's answer trickles MORE frames every 10 s and never ends
        Fake tl = fresh(root, "LIMIT"); tl.begin(-1L); tl.beats(50, 800); T.ok("LIMIT: STOP taken", tl.rec.atStop(tl.now)); tl.silent = true; tl.ticks(1);
        for (int k = 0; k < 13 && tl.stopDones == 0; k++) { tl.rec.onNotify(H10Psftp.MTU, b(0x06 | (k == 0 ? 0 : 1) | ((k & 15) << 4), 0x55), tl.now); tl.ticks(10); }
        T.ok("STOP sequence out of time (120 s, a never-ending answer): stopDone once, nothing removed, logged", tl.stopDones == 1 && tl.exercise && tl.logHas("not finished in 120 s") && tl.rec.state == H10Rec.DONE);
        T.ok("LIMIT: it ended between 120 and 131 s after STOP", tl.count("REMOVE /00/SAMPLES.BPB") == 0 && tl.rec.statusLine(tl.now).contains("the next START fetches it"));
        // STOP before begin / during a step
        Fake sb = fresh(root, "STOPWAIT");
        T.ok("STOP before the link was ready: nothing to do, close as before", !sb.rec.atStop(sb.now) && sb.ops.isEmpty());
        Fake sd = fresh(root, "STOPDURING"); sd.rec.begin(sd.now, true, 232, -1L, true);
        // run up to the status query, then STOP with its answer still queued
        while (!sd.q.isEmpty() && !sd.ops.contains("QUERY 16")) { Runnable r = sd.q.remove(0); r.run(); }
        T.ok("STOP during the START sequence: taken", sd.rec.atStop(sd.now)); sd.run(); sd.ticks(2);
        T.ok("STOP during the START sequence: no recording is started, stopDone", sd.count("QUERY 14") == 0 && sd.stopDones == 1 && !sd.recOn);
        Fake sd2 = fresh(root, "STOPSTART"); sd2.rec.begin(sd2.now, true, 232, -1L, true);
        while (!sd2.q.isEmpty() && !sd2.ops.contains("QUERY 14")) { Runnable r = sd2.q.remove(0); r.run(); }
        T.ok("STOP while the start query is out: taken", sd2.rec.atStop(sd2.now)); sd2.run(); sd2.ticks(2);
        T.ok("STOP while the start query is out: the new recording is stopped, fetched (empty) and removed", sd2.count("QUERY 15") == 1 && !sd2.recOn && sd2.stopDones == 1);
        // gives up after 4 tries
        Fake gu = fresh(root, "GIVEUP"); gu.silent = true;
        for (int i = 0; i < 5; i++) { gu.begin(i == 0 ? -1L : 70000L); gu.ticks(31); gu.rec.linkGone(gu.now); }
        T.ok("4 failed START sequences: given up for the session (refused), the 5th link sends nothing", gu.rec.state == H10Rec.REFUSED && gu.logHas("gave up after 4 tries"));
        // unreachable at STOP
        Fake ur = fresh(root, "UNREACH"); ur.begin(-1L); ur.rec.linkGone(ur.now); ur.rec.unreachableAtStop();
        T.ok("STOP with no link: the recording runs on, one log line", ur.recOn && ur.logHas("runs on; the next START fetches it") && ur.rec.state == H10Rec.DONE);
        // the next START picks it up (old app recording, prefs present)
        Fake nx = new Fake(ur.dir); nx.frameSize = 229; nx.now = ur.now + 3600000L; nx.recOn = true; nx.recId = ur.recId; nx.exercise = true; nx.vals.addAll(Arrays.asList(800, 810, 820)); nx.prefs.putAll(ur.prefs);
        nx.rec = new H10Rec(nx, TimeZone.getTimeZone("UTC")); nx.rec.start(nx.now); nx.begin(-1L);
        T.ok("the next START: the left recording is stopped, fetched (start saved at its start), removed, a new one started", nx.count("QUERY 15") == 1 && nx.count("REMOVE /00/SAMPLES.BPB") == 1 && nx.recOn && !nx.recId.equals(ur.recId)
                && H10Rec.read(new File(nx.dir, "h10_rr_rec_" + (Long.parseLong(ur.prefs.get(H10Rec.K_START)) / 1000) + ".csv")).n == 3);
        // isolation of results: every path above logged only H10MEM lines
        int foreign = 0; for (Fake x : new Fake[] { f, g, c, n, hr, full, fo, old, st, un, ff, wf, pr, bz, lf2, si, ll, tl, sd, gu, nx }) for (String l : x.log) if (!l.startsWith("H10MEM ")) foreign++;
        T.eq("every log line of the H10 memory starts 'H10MEM '", 0, foreign);
        // a failure stops the recorder while this session's recording runs: one line, then nothing more
        Fake rs = fresh(root, "RECSTOPPED"); rs.begin(-1L); rs.rec.recorderStopped();
        T.ok("the recorder stopped by a failure: one log line ('the next START fetches it'), done, the H10 records on", rs.logHas("still recording on the H10: the next START fetches it") && rs.rec.state == H10Rec.DONE && rs.recOn && !rs.rec.atStop(rs.now));
        Fake rs2 = fresh(root, "RECSTOPPED2"); rs2.begin(-1L); rs2.rec.atStop(rs2.now); int rl = rs2.log.size(); rs2.rec.recorderStopped();
        T.ok("... during a STOP sequence it leaves the end to linkGone (no line, still active)", rs2.log.size() == rl && rs2.rec.stopActive);
        // review 139 (M1): START finds an old app exercise, the file cannot be written: not removed and NO new recording started over it (the H10 holds one exercise)
        Fake ew = fresh(root, "ENSUREWRITEFAIL"); long ewStart = ew.now - 3600000L; ew.prefs.put(H10Rec.K_ID, "MGH" + (ewStart / 1000)); ew.prefs.put(H10Rec.K_START, Long.toString(ewStart));
        ew.exercise = true; for (int i = 0; i < 40; i++) ew.vals.add(800); ew.dir = new File(ew.dir, "missing/folder"); ew.begin(-1L);
        T.ok("review 139 M1: START, old app exercise, file write fails: not removed, no start over it, tried again on the next link", ew.exercise && ew.vals.size() == 40
                && ew.count("REMOVE /00/SAMPLES.BPB") == 0 && ew.count("QUERY 14") == 0 && ew.rec.state == H10Rec.IDLE && ew.logHas("no new recording is started over it"));
        // review 139 (M2): 0 samples read from an exercise that holds sample lists this class does not read: kept at STOP; at START nothing is started over it
        byte[] unread = new H10Psftp.PbOut().bytes(1, new H10Psftp.PbOut().u(3, 1).done()).bytes(29, new byte[] { 0x0A, 0x01, 0x05 }).done();
        Fake zs = fresh(root, "ZEROUNREAD"); zs.begin(-1L); zs.raw = unread; zs.rec.atStop(zs.now); zs.ticks(1);
        T.ok("review 139 M2: STOP, 0 samples read but sample lists present: NOT removed, stopDone, logged", zs.exercise && zs.count("REMOVE /00/SAMPLES.BPB") == 0 && zs.stopDones == 1
                && zs.logHas("a format this app does not read") && zs.rec.statusLine(zs.now).contains("not removed"));
        Fake zs2 = fresh(root, "ZEROUNREAD2"); zs2.prefs.put(H10Rec.K_ID, "MGH1797000000"); zs2.prefs.put(H10Rec.K_START, "1797000000000"); zs2.exercise = true; zs2.raw = unread; zs2.begin(-1L);
        T.ok("review 139 M2: START, old exercise read as 0 samples with sample lists: not removed, no start over it", zs2.exercise && zs2.count("REMOVE /00/SAMPLES.BPB") == 0 && zs2.count("QUERY 14") == 0);
        Fake ze = fresh(root, "ZEROEMPTY"); ze.begin(-1L); ze.rec.atStop(ze.now); ze.ticks(1);
        T.ok("review 139 M2: a really empty exercise (no beat yet, " + exercise(new int[0], true, 1).length + " bytes) is still removed at STOP", !ze.exercise && ze.count("REMOVE /00/SAMPLES.BPB") == 1 && ze.stopDones == 1);
        // review 139 (L1): STOP on a fresh link before begin(): requests go in 20-byte frames (the previous link's ATT MTU is not reused)
        Fake mt = fresh(root, "MTUSTALE"); mt.begin(-1L); mt.beats(10, 800); mt.rec.linkGone(mt.now); mt.rec.atStop(mt.now); mt.ticks(1);
        String txf = ""; for (String l : mt.log) if (l.contains("TX fetch /00/SAMPLES.BPB")) txf = l;
        T.ok("review 139 L1: STOP on a fresh link before begin: the fetch request in 2 frames of <= 20 bytes, fetched and removed", txf.endsWith("(2 frames)") && !mt.exercise && mt.stopDones == 1 && mt.badHeaders == 0);
        // a reset session sends nothing
        Fake off = fresh(root, "OFF"); off.rec.reset(); off.begin(-1L); off.ticks(3);
        T.ok("OFF (setting off / preview): begin and tick send nothing, the panel line is hidden", off.ops.isEmpty() && !off.rec.show() && !off.rec.atStop(off.now));
    }

    static long sum(int[] v) { long s = 0; for (int x : v) s += x; return s; }

    // ------------------------------------------------------------------ 8. the readers of h10_rr_ files, keeping, backup, export
    static void readers(File root) throws Exception {
        File d = new File(root, "readers"); d.mkdirs();
        H10Rec.Saved sv = H10Rec.save(d, H10Psftp.parseSamples(exercise(new int[] { 800, 810, 820, 830 }, true, 1)), 1797111907000L, true, 1797112000000L);
        File rec = new File(d, sv.file);
        Files.write(new File(d, "h10_rr_1797111907.csv").toPath(), "phone_ms,bpm,rr_ms\n1797111908000,72,800.0\n1797111908800,72,810.0\n".getBytes(StandardCharsets.UTF_8));
        Method parse = H10Hrv.class.getDeclaredMethod("parse", File.class, long.class, List.class); parse.setAccessible(true);
        List<double[]> fromRec = new ArrayList<>(), fromLive = new ArrayList<>();
        parse.invoke(null, rec, 0L, fromRec); parse.invoke(null, new File(d, "h10_rr_1797111907.csv"), 0L, fromLive);
        T.eq("H10Hrv's reader (sleep stager V3, night HRV, HRV screen) skips every line of h10_rr_rec_ (last column is text)", 0, fromRec.size());
        T.eq("... and still reads the live h10_rr_ file", 2, fromLive.size());
        T.ok("NightHrvCheck / SummaryExport select it by prefix (cache keys follow it), the stamp is the exercise start", NightHrvCheck.h10FileIn(rec.getName(), 1797112000L, 1797111000L, 1797113000L) && H10Hrv.stamp(rec.getName()) == 1797111907L && NightHrvCheck.stamp(rec.getName()) == 1797111907L);
        T.ok("keeping: never packed by the night (as h10_rr_), archivable, kind h10_rr_, stamp = start", !KeepRules.autoKind(rec.getName()) && KeepRules.archivable(rec.getName()) && KeepRules.kindOf(rec.getName()).equals("h10_rr_") && KeepRules.stamp(rec.getName()) == 1797111907L);
        T.ok("keeping: the _2 name keeps the start second", KeepRules.stamp("h10_rr_rec_1797111907_2.csv") == 1797111907L);
        T.ok("the daily backup mirrors it once a minute old (as h10_rr_)", !Backup.skip(rec.getName(), 0L, 120000L) && !Backup.skip("h10_rr_1797111907.csv", 0L, 120000L) && Backup.skip(rec.getName(), 100000L, 120000L));
        try { T.ok("the ECG export takes it (every h10_*.csv)", EcgExport.wanted(rec.getName())); } catch (Throwable t) { T.ok("EcgExport.wanted callable: " + t, false); }
    }

    // ------------------------------------------------------------------ 9. source guards of the recorder
    static final String TAG = "// 0.139.0 H10REC", ACC = "// 0.137.0 ACC";

    static String strip(String src, String tag, List<String> single, StringBuilder blocks, int[] nBlocks) {
        List<String> kept = new ArrayList<>(); boolean in = false;
        for (String ln : src.split("\n", -1)) {
            String t = ln.trim();
            if (in) { if (t.startsWith(tag + " end")) in = false; else if (blocks != null) blocks.append(ln).append('\n'); continue; }
            if (t.startsWith(tag + " begin")) { in = true; if (nBlocks != null) nBlocks[0]++; continue; }
            if (ln.contains(tag)) { if (single != null) single.add(ln); continue; }
            kept.add(ln);
        }
        return String.join("\n", kept);
    }

    static void source() throws Exception {
        // was: String src = strip(T.text(SRC + "DayLogActivity.java"), H10RetryTest.TAG, null, null, null);      // 0.140.0: the H10RETRY insertions out first (H10RetryTest checks them)      // 0.145.0 COPYH (was)
        String src = strip(UpdateCheckTest.un145(T.text(SRC + "DayLogActivity.java")), H10RetryTest.TAG, null, null, null);      // 0.145.0 COPYH: the 0.145.0 COPYH guards out first, then the H10RETRY insertions
        List<String> single = new ArrayList<>(); StringBuilder blocks = new StringBuilder(); int[] nb = { 0 };
        String kept = strip(src, TAG, single, blocks, nb);
        T.eq("H10REC blocks: file header, the glue", 2, nb[0]);
        T.eq("DayLogActivity.java with the 0.139.0 H10REC insertions stripped = 0.138.0 byte for byte (SHA-256)", DAYLOG_0138_SHA, sha(kept.getBytes(StandardCharsets.UTF_8)));
        T.eq("... and with the 0.137.0 ACC insertions stripped too = 0.135.0 (H10AccTest's reference)", DAYLOG_0135_SHA, sha(strip(kept, ACC, null, null, null).getBytes(StandardCharsets.UTF_8)));
        T.eq("inserted single lines", 17, single.size());
        int loose = 0; List<String> bad = new ArrayList<>();
        for (String ln : single) {
            String c = NoDeleteGuardTest.code(ln).trim();
            if (c.isEmpty()) continue;
            boolean ok = c.startsWith("if (recSession") || c.startsWith("recOn = recPref(app); recSession = recOn && record; recSessionStart();") || c.startsWith("if (recOn && !recSession) { recSession = true; recSessionStart(); }")
                    || c.startsWith("private Button h10Rec;") || c.startsWith("h10Rec = btn(") || c.equals("col.addView(h10Rec);") || c.startsWith("h10Rec.setText(");
            if (!ok) { loose++; bad.add(c); }
        }
        T.ok("every inserted line in an old path is gated by recSession, or is the START line / the preview line / the setting's button " + bad, loose == 0);
        String bc = NoDeleteGuardTest.codeOf(blocks.toString());
        for (String no : new String[] { "failStop(", "onLost(", "closeGatt(", "closeEcgFile(", "closeAccFile(", " set(", "connect(", "connectAuto(", "scan(", "PolarPmd", "writeCp(", "wakeTick(", "requestMtu", "discoverServices",
                "accPump(", "accGiveUp(", "accBegin(", "accLinkGone(", "accStopAfterEcg(", "nextStep(", "MainActivity", "Protocol.", "DayLog.", "H.removeCallbacks(watchdog", "H.removeCallbacks(reconnect", "wakeLock", ".delete(", "renameTo(" })
            T.ok("the H10REC glue never calls / uses '" + no.trim() + "'", !bc.contains(no));
        T.eq("the H10REC glue calls finishStop exactly once", 1, count(bc, "finishStop("));
        String ins = NoDeleteGuardTest.codeOf(String.join("\n", single));
        T.eq("the inserted lines call finishStop once: a START during the STOP sequence closes the old session first", 1, count(ins, "finishStop("));
        T.ok("... as the first thing after start()'s 'if (wanted) return;', only while the STOP duty is the H10 memory's", src.contains("    public static synchronized void start(Context c, boolean record) {\n        if (wanted) return;\n        if (recSession && recNeedFinish) { recNeedFinish = false; finishStop(); }"));
        T.ok("... in recFinish, only while no new START came and the duty is its own", Pattern.compile("if \\(wanted \\|\\| !recNeedFinish\\) return;\\s*recNeedFinish = false;\\s*log\\(\"\"\\);\\s*finishStop\\(\\);").matcher(bc).find());
        Matcher asg = Pattern.compile("(^|[^A-Za-z0-9_.])(recording|lastFrameMs|cpOkMs|kickPending|lastKickMs|wanted|ecgW|ecgPath|samples|frames|attempts|everConnected|segStartMs|ringCount|state|gatt|cpChar|linkUp|addr|sessionStamp|recordToFile|readingsOnly"
                + "|accOn|accSession|accStep|accTries|accCfg|cpOpen|accWriteOpen|accStopPending|accRestart|accDead|accSamples|accFrames|accW|wakeAtMs|wakeFailed|rrW|evW|logW)\\s*(=[^=]|\\+\\+|--|\\+=)").matcher(bc);
        List<String> wrote = new ArrayList<>(); while (asg.find()) wrote.add(asg.group(2));
        T.ok("the H10REC glue writes no ECG / ACC / link / watchdog / wake-lock field " + wrote, wrote.isEmpty());
        T.ok("its GATT writes go only to the file service (recChar: service 0xFEEE), its switches with ENABLE_NOTIFICATION", bc.contains("BluetoothGattService s = gatt.getService(H10Psftp.SERVICE);") && count(bc, "gatt.writeCharacteristic(") == 1 && count(bc, "gatt.writeDescriptor(") == 1
                && bc.contains("BluetoothGattCharacteristic c = recChar(H10Psftp.MTU);") && bc.contains("BluetoothGattCharacteristic c = recChar(ch);")
                && bc.contains("d.setValue(ind ? BluetoothGattDescriptor.ENABLE_INDICATION_VALUE : BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE);") && bc.contains("boolean ind = (c.getProperties() & BluetoothGattCharacteristic.PROPERTY_NOTIFY) == 0 && (c.getProperties() & BluetoothGattCharacteristic.PROPERTY_INDICATE) != 0;"));
        T.ok("... and only while the link is free (recLinkFree in both)", count(bc, "if (c == null || !recLinkFree()) return false;") == 2);
        T.ok("recLinkFree: an open ACC control-point write or ACC mid-setup waits; a silent ECG (over 5 s) waits for the watchdog", bc.contains("if (accSession && (cpOpen || accStopPending)) return false;") && bc.contains("accStep == H10Acc.ASK || accStep == H10Acc.ASKED || accStep == H10Acc.START || accStep == H10Acc.SENT")
                && bc.contains("return ref <= 0L || System.currentTimeMillis() - ref <= 5000L;"));
        String lf = member(bc, "private static boolean recLinkFree() {");
        T.eq("recLinkFree, the whole method (link up; an open ACC control-point write / ACC stop waits; during STOP that is all; else: recording, ACC not mid-setup, ECG not silent over 5 s)",
                "private static boolean recLinkFree() {\n        if (gatt == null || !linkUp) return false;\n        if (accSession && (cpOpen || accStopPending)) return false;\n        if (!wanted) return true;\n        if (!recording) return false;\n"
                + "        if (accSession && (accStep == H10Acc.ASK || accStep == H10Acc.ASKED || accStep == H10Acc.START || accStep == H10Acc.SENT)) return false;\n        long ref = Math.max(lastFrameMs, cpOkMs);\n        return ref <= 0L || System.currentTimeMillis() - ref <= 5000L;\n    }", lf);
        T.ok("the Handler runnables take the class lock", bc.contains("synchronized (PolarH10.class) { recTickNow(); }") && bc.contains("public void run() { synchronized (PolarH10.class) {"));
        T.eq("every call into H10Rec (start, tick, switch, write, notify, STOP, no link, link gone, recorder stopped) is inside try / catch (Throwable), logged", 9, count(bc, "catch (Throwable t) { log(\"\" + t); }"));
        // the old paths
        T.ok("route: the file service's notifications go to H10Rec first (also with !wanted: the STOP sequence), the ECG paths unchanged after it",
                src.contains("        synchronized (PolarH10.class) {\n            if (recSession && (H10Psftp.MTU.equals(u) || H10Psftp.D2H.equals(u))) { recNotify(u, v); return; }") && src.contains("            if (!wanted) return;\n            if (PMD_DATA.equals(u)) onData(v);"));
        int dw = src.indexOf("@Override public void onDescriptorWrite("), dwG = src.indexOf("if (g != gatt) return;", dw), dwR = src.indexOf("if (recSession && recOwns(", dw), dwF = src.indexOf("failStop(\"could not switch on notifications", dw);
        T.ok("onDescriptorWrite: its own switches leave before failStop / nextStep", dw > 0 && dwG > dw && dwR > dwG && dwF > dwR);
        int cw = src.indexOf("@Override public void onCharacteristicWrite("), cwR = src.indexOf("if (recSession && g == gatt && H10Psftp.MTU.equals(c.getUuid())) { recWritten(status); return; }", cw), cwF = src.indexOf("failStop(\"ECG start was refused", cw);
        T.ok("onCharacteristicWrite: its frames leave before the ECG start's failStop", cw > 0 && cwR > cw && cwF > cwR);
        int sp = src.indexOf("public static synchronized void stop() {"), ss = src.indexOf("set(\"stopping\");", sp), sr = src.indexOf("if (recSession && recAtStop()) return;", sp), s6 = src.indexOf("finishStop(); } }, 600L);", sp);
        T.ok("stop(): the H10 memory's STOP sequence is asked right before the 600 ms close (after the ECG / ACC stop writes)", sp > 0 && ss > sp && sr > ss && s6 > sr && s6 - sr < 300);
        T.ok("finishStop ends the STOP duty", src.contains("            wakeTick();\n            if (recSession) recFinishing();"));
        T.ok("closeGatt tells H10Rec the link is gone", src.contains("        if (recSession) recLinkGone();"));
        String wd = src.substring(src.indexOf("private static final Runnable watchdog"), src.indexOf("public static synchronized long lastDataAgeMs()"));
        String wk = src.substring(src.indexOf("private static void wakeTick() {"), src.indexOf("private static boolean doze(Context c)"));
        String od = src.substring(src.indexOf("    private static void onData(byte[] v) {"), src.indexOf("    // 0.137.0 ACC begin: the accelerometer's steps."));
        String oc = src.substring(src.indexOf("    private static void onCp(byte[] v) {"), src.indexOf("    private static void onHr(byte[] v) {"));
        for (String[] part : new String[][] { { "the watchdog", wd }, { "the wake lock", wk }, { "the ECG frames (onData)", od }, { "the control-point replies (onCp)", oc } })
            T.ok(part[0] + " has no H10 memory in it", !part[1].contains("recSession") && !part[1].contains("H10Rec") && !part[1].contains("rec.") && !part[1].contains("H10Psftp"));
        T.ok("the setting: prefs h10 / rec, default ON, read at START", src.contains("getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(\"rec\", true)") && src.contains("recOn = recPref(app); recSession = recOn && record; recSessionStart();"));
        T.ok("recSession starts false (nothing before a START; a preview never uses it)", src.contains("private static boolean recSession = false;"));
        int accBtn = src.indexOf("col.addView(h10Acc);"), recBtn = src.indexOf("col.addView(h10Rec);");
        T.ok("the setting's button sits after 'H10 accelerometer', with the brief's words", accBtn > 0 && recBtn > accBtn && recBtn - accBtn < 400 && src.contains("H10 MEMORY BACKUP: ON (fills gaps when the phone is away)") && src.contains("H10 MEMORY BACKUP: OFF (fills gaps when the phone is away"));
        T.ok("the panel shows the H10 memory line (status())", src.contains("if (recSession && rec.show()) sb.append('\\n').append(rec.statusLine(now));"));
        T.ok("during its STOP sequence the panel shows 'stopping' and the H10 memory line only (right after the state)", src.contains("        sb.append(state);\n        if (recSession && rec.stopActive) return sb.append('\\n').append(rec.statusLine(now)).toString();"));
        // the new classes
        for (String cls : new String[] { "H10Psftp.java", "H10Rec.java" }) {
            String s = T.text(SRC + cls);
            T.ok(cls + " has no android. reference (pure Java)", !Pattern.compile("(^|[^A-Za-z0-9_.\"/])android\\.[a-z]+\\.[A-Z*]", Pattern.MULTILINE).matcher(s).find());
            for (String no : new String[] { "BluetoothGatt", "writeCharacteristic", "PolarPmd", "BluetoothAdapter", "BluetoothDevice", "MainActivity", "Protocol.", "DayLog.", ".delete(", "renameTo(", "Files.write", "FileOutputStream", "INTERNET", "H10Acc" })
                T.ok(cls + ": no '" + no + "' (H10FreezeTest's Bluetooth file list stays DayLogActivity / MainActivity)", !s.contains(no));
            String code = NoDeleteGuardTest.codeOf(s);
            T.ok(cls + ": its code names no PolarH10 member (reads or writes none of the recorder's fields)", !code.contains("PolarH10"));
            T.eq(cls + ": every file writer appends (NoDeleteGuardTest.writers = 0)", 0, NoDeleteGuardTest.writers(code));
        }
        T.eq("H10Rec opens its file with FileWriter(f, true) only", 1, count(NoDeleteGuardTest.codeOf(T.text(SRC + "H10Rec.java")), "new FileWriter(f, true)"));
        List<String> users = new ArrayList<>(); File[] fs = T.repo(SRC).listFiles(); Arrays.sort(fs);
        for (File x : fs) { String nm = x.getName(); if (!nm.endsWith(".java") || nm.equals("H10Rec.java") || nm.equals("H10Psftp.java")) continue; String c = NoDeleteGuardTest.codeOf(new String(Files.readAllBytes(x.toPath()), StandardCharsets.UTF_8)); if (c.contains("H10Rec") || c.contains("H10Psftp")) users.add(nm); }
        T.eq("only the H10 recorder uses H10Rec / H10Psftp", Arrays.asList("DayLogActivity.java"), users);
        for (String[] p : UNCHANGED) { File x = T.repo(SRC + p[0]); T.eq(p[0] + " byte-identical to 0.138.0 (SHA-256)", p[1], x.isFile() ? sha(UpdateCheckTest.bytes142(x)) : "missing"); }      // 0.142.0: the 0.142.0 lines out first (UpdateCheckTest.un142)
        T.ok("no INTERNET permission", !T.text("app/src/main/AndroidManifest.xml").contains("android.permission.INTERNET"));
        // was: T.eq("golden.txt unchanged", H10FreezeTest.GOLDEN_TXT_SHA, sha(Files.readAllBytes(T.repo("app/src/test/java/com/noop/mgecg/golden.txt").toPath())));      // 0.155.0 PINS (was)
        T.eq("golden.txt unchanged", H10FreezeTest.GOLDEN_TXT_SHA, UpdateCheckTest.sha(UpdateCheckTest.golden155(T.text("app/src/test/java/com/noop/mgecg/golden.txt")).getBytes(java.nio.charset.StandardCharsets.UTF_8)));      // 0.155.0 PINS
    }

    static int count(String s, String sub) { int n = 0, i = 0; while ((i = s.indexOf(sub, i)) >= 0) { n++; i += sub.length(); } return n; }

    /** A method of code from its header line to its closing brace (brace matching; the code has no strings or comments). */
    static String member(String code, String header) {
        int a = code.indexOf(header); if (a < 0) return "";
        int depth = 0, k = code.indexOf('{', a);
        for (int i = k; i < code.length(); i++) { char ch = code.charAt(i); if (ch == '{') depth++; else if (ch == '}' && --depth == 0) return code.substring(a, i + 1); }
        return "";
    }
}
