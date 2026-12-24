package com.noop.mgecg;

// FILE VERSION 0.153.0 (24 Dec 2026): (BODYREC) 'Record my movements' (the real BodyRec, BodyRecRule, BodyMarks): three copies with their own straps and clocks beside each other, their messages carried between them; a copy that is
//   missing, silent or killed in the middle, a set changed while it runs, the end at 23:00, a reading and a live session during it, the belt's owner, the marks.
// FILE VERSION 0.153.0 (24 Dec 2026): (BELT) what he wears, and the chest belt: the REAL H10Control, LeadH10Auto and the reading's maybeStartH10 / maybeStopH10 run beside BodyLink; who started a recording is the only one
//   that stops it. The words of the Chest belt row (H10RowRule).
// FILE VERSION 0.153.0 (24 Dec 2026): (BODYLINK) NEW. With no live body session nothing changes: the REAL method bodies of the raw motion capture, its pause for a reading, the live frame path and the H10's onAcc / onHr
// are taken out of the source, once with the 0.153.0 lines out (= 0.151.1) and once as they are, compiled into a stand-in app with a fake clock, a fake strap that answers 81 / 82 and a stand-in Android, and run
// with the same scripts: every byte written to the strap, its time, every log line and every stored file must be the same. Then BodyLink itself (the real file): start / stop send exactly what the timed capture's
// START / STOP send, the frames arrive untouched, no beat holds and then ends it, a reading wins, never at night, late or in copy H, his own capture is never stopped. All frames here are made up.

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class BodyLink1520Test {
    private BodyLink1520Test() {}

    static final String SRC = "app/src/main/java/com/noop/mgecg/", TAG = "      // 0.153.0 BODYLINK";
    static final String[] MAIN = { "static int rawCaptureStart(Context c, int minutes)", "static int rawCaptureStop(Context c)", "private void rawCapCheck(String why)", "private void rawCapEnd(String kind, String why)",
            "private void rawCapRepeat(String why)", "private void rawCapStopPair()", "private void rawCapLog(", "private void on81Reply146(long[] r)", "void rawCap81(String why)", "private void rawCapResendAfterReply146(int result, long ms)",
            "private void rawStopVerify146()", "private void rawPauseForReading146()", "private void rawResumeStep146()", "private void handleRealtimeEcgFrame(", "private void saveLiveImuFragment(byte[] data)",
            "private void saveRealtimeEcgFragment(byte[] data)", "private void sendPuffinPayload(int cmd, byte[] payload, String name)", "static String busy151(long now)" };
    static final String[] LINES = { "private final Runnable rawCapTimer =", "private final Runnable rawCapAfterReading =", "private final Runnable rawCapResend =", "private volatile long rawResendAtMs146;", "private final Runnable rawCapResend81 =",
            "private volatile boolean rawStopWait;", "private final Runnable rawStopCheck =", "private void rawResendStop146()", "private void rawStop82Sent146()", "private void on82Reply146(int r)", "private volatile boolean rawPaused146;",
            "private final Runnable rawPauseCheck146 =", "private java.io.File liveImuFile;" };

    // ------------------------------------------------------------------ the stand-in Android and app
    static final String CTX = "package android.content; import java.util.*;\npublic class Context { public static final int MODE_PRIVATE = 0, MODE_MULTI_PROCESS = 4; public static java.util.Set<String> GONE = new HashSet<>(); public static java.io.File FILES;\n"
            + "  public static class PM { public Object getPackageInfo(String p, int f) { if (GONE.contains(p)) throw new RuntimeException(\"none\"); return p; } } public PM getPackageManager() { return new PM(); } public java.io.File getFilesDir() { return FILES; }\n"
            + "  public static Map<String, SharedPreferences> P = new HashMap<>(); public static List<Object[]> CAST = new ArrayList<>(); public static java.io.File DIR;\n"
            + "  public Context getApplicationContext() { return this; } public String getPackageName() { return com.noop.mgecg.Rig.PKG; } public java.io.File getExternalFilesDir(String s) { return DIR; }\n"
            + "  public SharedPreferences getSharedPreferences(String n, int m) { SharedPreferences p = P.get(n); if (p == null) P.put(n, p = new SharedPreferences()); return p; }\n"
            + "  public void sendBroadcast(Intent i, String perm) { if (com.noop.mgecg.Rig.THROW) throw new RuntimeException(\"dead\"); CAST.add(new Object[] { android.os.Handler.clock, i, perm }); } }\n";
    static final String PREF = "package android.content; import java.util.*;\npublic class SharedPreferences { public Map<String, Object> m = new TreeMap<>(); public class Editor { public Editor putLong(String k, long v) { m.put(k, v); return this; } public Editor putInt(String k, int v) { m.put(k, v); return this; }\n"
            + "    public Editor putBoolean(String k, boolean v) { m.put(k, v); return this; } public Editor putString(String k, String v) { m.put(k, v); return this; } public void apply() { } public boolean commit() { return true; } }\n"
            + "  public Editor edit() { return new Editor(); } public long getLong(String k, long d) { Object o = m.get(k); return o == null ? d : (Long) o; } public int getInt(String k, int d) { Object o = m.get(k); return o == null ? d : (Integer) o; }\n"
            + "  public boolean getBoolean(String k, boolean d) { Object o = m.get(k); return o == null ? d : (Boolean) o; } public String getString(String k, String d) { Object o = m.get(k); return o == null ? d : (String) o; } }\n";
    static final String INTENT = "package android.content; import java.util.*;\npublic class Intent { public static final int FLAG_RECEIVER_REGISTERED_ONLY = 0x40000000, FLAG_RECEIVER_FOREGROUND = 0x10000000, FLAG_INCLUDE_STOPPED_PACKAGES = 32; public ComponentName comp; public Intent setComponent(ComponentName c) { comp = c; return this; } public int getIntExtra(String k, int d) { Object o = x.get(k); return o == null ? d : (Integer) o; } public String action, pkg; public int flags; public Map<String, Object> x = new TreeMap<>();\n"
            + "  public Intent(String a) { action = a; } public String getAction() { return action; } public Intent setPackage(String p) { pkg = p; return this; } public Intent addFlags(int f) { flags |= f; return this; }\n"
            + "  public Intent putExtra(String k, String v) { x.put(k, v); return this; } public Intent putExtra(String k, long v) { x.put(k, v); return this; } public Intent putExtra(String k, int v) { x.put(k, v); return this; } public Intent putExtra(String k, byte[] v) { x.put(k, v); return this; }\n"
            + "  public String getStringExtra(String k) { return (String) x.get(k); } public long getLongExtra(String k, long d) { Object o = x.get(k); return o == null ? d : (Long) o; } }\n";
    /** One queue for every thread, in the order of time and posting; the clock is ours. slow = the sending thread is stuck (nothing it was given runs). */
    static final String HANDLER = "package android.os; import java.util.*;\npublic class Handler { public static long clock, n; public static boolean slow; public static List<Object[]> q = new ArrayList<>(); final Looper l; public Handler(Looper l) { this.l = l; }\n"
            + "  public boolean post(Runnable r) { return postDelayed(r, 0); } public boolean postDelayed(Runnable r, long ms) { if (l.quit) return false; q.add(new Object[] { clock + ms, n++, r, l }); return true; } public void removeCallbacks(Runnable r) { q.removeIf(e -> e[2] == r); }\n"
            + "  public static void until(long t) { while (true) { Object[] b = null; for (Object[] e : q) if ((Long) e[0] <= t && !(slow && e[3] != Looper.MAIN) && (b == null || (Long) e[0] < (Long) b[0] || ((Long) e[0]).equals(b[0]) && (Long) e[1] < (Long) b[1])) b = e; if (b == null) break; q.remove(b); clock = Math.max(clock, (Long) b[0]); ((Runnable) b[2]).run(); } clock = Math.max(clock, t); } }\n";
    static final String LOOPER = "package android.os;\npublic class Looper { static final Looper MAIN = new Looper(); boolean quit; public static Looper getMainLooper() { return MAIN; } public static Looper myLooper() { return MAIN; } }\n";
    static final String THREAD = "package android.os;\npublic class HandlerThread { public static int alive; Looper l = new Looper(); public HandlerThread(String n) { } public void start() { alive++; } public Looper getLooper() { return l; } public boolean quitSafely() { if (!l.quit) alive--; l.quit = true; return true; } }\n";

    static final String APP = "package com.noop.mgecg; import java.util.*; import android.content.*;\nclass System { static long currentTimeMillis() { return android.os.Handler.clock; } static long nanoTime() { return 0L; } }\n"
            + "class LeadLink { static final String RECEIVER = \"r\", PERM = \"com.noop.mgecg.permission.LEAD_LINK\"; static void log(Context c, String s) { Rig.log.add(Rig.at() + s); } static String letter(Context c) { return TriGo.suffix(c.getPackageName()); } }\n"
            + "class TriGo { static final int STOP_S = 60; static final String[] PKGS = { \"com.noop.mgecg\", \"com.noop.mgecg.b\", \"com.noop.mgecg.c\" }; static String suffix(String p) { return p.endsWith(\".b\") ? \"B\" : p.endsWith(\".c\") ? \"C\" : p.endsWith(\".h\") ? \"H\" : \"A\"; } }\n"
            + "class DayLog { static boolean on = true; static boolean enabled(Context c) { return on; } static void bg(Runnable r) { r.run(); } }\nclass StrapEvents { static String lastDec(Context c, int i) { return null; } }\n"
            + "class LiveHr { static class Sample { long ms; int hr; } static Sample s; static Sample latest() { return s; } }\nclass RingGuard { static void feed(byte[] v, long t) { } }\nclass LiveMotion { static int n; static long at; static boolean feed(byte[] v, long t) { n++; at = t; return true; } static boolean fresh(long t) { return at > 0 && t - at <= 3000; } }\nclass LinkState { static final int GOOD = 2; int level; static class Info { int level; } }\nclass ExportSink { void abort() { } }\nclass BodyTests { static void put(ExportSink s, java.io.File f) { } }\n"
            + "class ReadingNotes { static Map<String, String> forReading(java.io.File d, long s) { return null; } }\nclass LeadRun { static final String PREFS = \"labrador_ecg_control\", SAVED_MS = \"saved\"; static int capS(int s) { return s; } static String stillRecording(String r, String me, long t, String l) { return Rig.still; } static boolean a, p; static boolean active() { return a; } static boolean armPending(long n) { return p; } }\nclass AfeReadProbe { static boolean active() { return false; } }\nclass OpcodeReadProbe extends AfeReadProbe { }\nclass InReadingProbe extends AfeReadProbe { }\n"
            + "class StrapConfigScan extends AfeReadProbe { }\nclass WindowProbe extends AfeReadProbe { }\n";

    /** MainActivity: the taken methods and the few fields they use; the strap answers 81 with its 600-s timer and 82 with result 1, as in the log of the timed captures. */
    static final String MA = "package com.noop.mgecg; import java.util.*; import android.content.*;\npublic class MainActivity extends Context { static MainActivity instance, headless; android.os.Handler mainH = new android.os.Handler(android.os.Looper.getMainLooper());\n"
            + "  static final int OWN_RAWCAP = 9, CAP_A4 = 4; static class BluetoothGattCharacteristic { static final int WRITE_TYPE_DEFAULT = 2; byte[] v; void setWriteType(int t) { } void setValue(byte[] b) { v = b; } }\n"
            + "  class Gatt { boolean writeCharacteristic(BluetoothGattCharacteristic c) { byte[] f = c.v; Rig.sent.add(Rig.at() + Rig.hex(f)); int op = SendGate.opOf(f); if (op == 81) { long left = timer - System.currentTimeMillis(); int ms = (f[12] & 255) | (f[13] & 255) << 8 | (f[14] & 255) << 16; Rig.raw = true;\n"
            + "      final long[] r = left > 0 ? new long[] { 0, 2, left } : new long[] { 1, 2, ms }; if (left <= 0) timer = System.currentTimeMillis() + ms; mainH.postDelayed(() -> on81Reply146(r), 40); } if (op == 82) { timer = 0; Rig.raw = false; mainH.postDelayed(() -> on82Reply146(1), 40); } if (op == 106) Rig.imu = f[12] == 1; return true; } }\n"
            + "  static LinkState.Info linkState(Context c) { LinkState.Info i = new LinkState.Info(); i.level = instance != null && instance.gatt != null ? 2 : 0; return i; }\n"
            + "  long timer; Gatt gatt = new Gatt(); BluetoothGattCharacteristic cmdWrite = new BluetoothGattCharacteristic(); boolean ecgSessionRunning, pullAckActive, pendingEcgStoredAnalysis, imuCmdSent, imuBeforeCmd; long readingWaitUntilMs; int seq = 7, last81Owner, realtimeEcgTotalBytes; long last81Ms; String last81Why146 = \"\"; java.io.File realtimeEcgBinaryFile; List<byte[]> realtimeEcgFragments = new ArrayList<>();\n"
            + "  boolean capRunning(long n) { return false; } boolean capHolds146(int c, String n) { return false; } static boolean guardedPath(int c) { return false; } static boolean isForbiddenOpcode(int c) { return false; } void logRefused(int c, String s) { } boolean gateRefuses(byte[] f, String n, boolean g) { if (SendGate.allowsFrame(f, g)) return false; Rig.sent.add(\"GATE REFUSED\"); return true; }\n"
            + "  void enqueue(Runnable r) { r.run(); } void opDone() { } void line(String s) { } void logRaw(String s) { Rig.log.add(Rig.at() + s); } static void appLog(String s) { Rig.log.add(Rig.at() + s); } boolean linked146() { return gatt != null && cmdWrite != null; } static long strapNowFloor(Object o) { return 0L; } void markBusy147(long a, long b) { } static boolean triArmedNow() { return false; } static SharedPreferences cp146(Context c) { return c.getSharedPreferences(\"spo2_catch\", 0); }\n"
            + "  void handleLiveRawR16(byte[] v) { } void decodeRealtimeEcg240(byte[] v) { } void prepareRealtimeEcgCaptureFile() { realtimeEcgBinaryFile = new java.io.File(DIR, \"realtime_ecg_bin_\" + System.currentTimeMillis() / 1000L + \".bin\"); }\n"
            + "  void frame(byte[] f) { handleRealtimeEcgFrame(\"0007\", f); }\n"
            // a reading as onEcgStartStopTapped starts it: the pause first; its own motion request 15 s in, its own stop
            + "  void tap() { if (ecgSessionRunning) { ecgSessionRunning = false; sendPuffinPayload(106, new byte[] { 1, 0 }, \"TOGGLE_IMU_MODE_OFF [TEST IMU]\"); sendPuffinPayload(82, new byte[] { 1 }, \"STOP_RAW_DATA [TEST IMU]\"); return; } rawPauseForReading146(); ecgSessionRunning = true; imuCmdSent = false; realtimeEcgBinaryFile = null; prepareRealtimeEcgCaptureFile();\n"
            + "    mainH.postDelayed(() -> { imuCmdSent = true; sendPuffinPayload(81, new byte[] { 2, 16, 9, 5, 0 }, \"START_RAW_DATA [TEST IMU rev2 330000 ms]\"); sendPuffinPayload(106, new byte[] { 1, 1 }, \"TOGGLE_IMU_MODE_ON [TEST IMU]\"); }, 15000); }\n";

    /** The recorder: the taken onAcc / onHr; its START and STOP as the real ones look from outside (STOP closes the link 0.6 s later, whatever has been started since). */
    static final String H10 = "package com.noop.mgecg; import java.util.*; import java.io.*; import android.content.*;\nclass PolarH10 { static boolean wanted, recordToFile = true, readingsOnly, accDead, acc = true, perm = true; static int starts; static long ecgUntilMs, startMs, last; static String state = \"idle\"; static boolean accPref(Context c) { return acc; } static Context app; static int lastHr, accBadLogged, accGaps; static long accFrames, accLastMs, accUnwritten, accSamples, accPrevNs, accLostNs, sessionStamp = 5; static int[] accCfg = { 25, 16, 8 }; static BufferedWriter rrW, accW; static Object ecgW = new Object(); static String ecgPath = \"h10_ecg_5.csv\", accPath;\n"
            + "  static void log(String s) { Rig.log.add(Rig.at() + s); } static void feed(byte[] v) { last = System.currentTimeMillis(); onAcc(v); } static void beat(byte[] v) { onHr(v); }\n"
            + "  static String[] missingPermissions(Context c) { return perm ? new String[0] : new String[] { \"android.permission.ACCESS_FINE_LOCATION\" }; } static long lastDataAgeMs() { return wanted && last > 0 ? System.currentTimeMillis() - last : -1L; } static String status() { return state; } static void keepEcgFor(long ms) { ecgUntilMs = System.currentTimeMillis() + ms; } static void beginRecording() { recordToFile = true; } static int hrNow() { return lastHr; }\n"
            + "  static void start(Context c) { if (wanted) return; wanted = true; starts++; startMs = System.currentTimeMillis(); last = 0; state = \"starting\"; Rig.belt.add(Rig.at() + \"on\"); }\n"
            + "  static void stop() { if (!wanted) return; wanted = false; state = \"stopping\"; Rig.belt.add(Rig.at() + \"off\"); new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> { if (wanted) Rig.belt.add(Rig.at() + \"KILLED\"); wanted = false; state = \"stopped\"; }, 600); }\n"
            + "  static void notFound() { wanted = false; state = \"STOPPED: H10 not found. Wet the pads.\"; Rig.belt.add(Rig.at() + \"not found\"); }\n";
    static final String LOOK = "package com.noop.mgecg; import android.content.*;\npublic class NewLookActivity extends MainActivity { static final int MODE_PRIVATE = 0; long tri; boolean isFinishing() { return false; } boolean isDestroyed() { return false; } long leadTriAt() { return tri; } void toast(String s) { } boolean h10StartedHere; void begin() { maybeStartH10(); } void done() { maybeStopH10(); }\n";

    /** The script runner: 'ms:action' in order. */
    static final String RIG = "package com.noop.mgecg; import java.util.*; import android.content.*; import android.os.Handler;\npublic class Rig { public static String PKG; public static boolean THROW; public static List<String> sent = new ArrayList<>(), log = new ArrayList<>(); static boolean raw, imu; static long t0; static String still = \"\"; public static List<String> belt = new ArrayList<>(); static NewLookActivity look; static MainActivity m; static int k;\n"
            + "  static String at() { return (Handler.clock - t0) + \" \"; } static String hex(byte[] f) { StringBuilder b = new StringBuilder(); for (byte x : f) b.append(String.format(\"%02x\", x & 255)); return b.toString(); }\n"
            + "  static String wear = \"ABCH\"; static boolean wearAll;\n  static byte[] r21(int i) { byte[] f = new byte[1244]; for (int j = 0; j < f.length; j++) f[j] = (byte) (i * 31 + j * 7); f[8] = 43; f[9] = 21; return f; }\n"
            + "  static byte[] acc(int i) { byte[] f = new byte[10 + 36 * 6]; for (int j = 10; j < f.length; j++) f[j] = (byte) (i + j); f[0] = 2; for (int j = 0; j < 8; j++) f[1 + j] = (byte) ((1000000000L * i + 7) >>> (8 * j)); f[9] = 1; return f; }\n"
            + "  static void ctrl(String op, long s) { try { Intent i = new Intent(\"com.noop.mgecg.action.BODY_CTRL\").putExtra(\"op\", op).putExtra(\"session\", s).putExtra(\"min\", 30); if (wear != null && (op.equals(\"start\") || wearAll)) i.putExtra(\"wear\", wear); BodyLink.receive(m, i); } catch (Throwable t) { throw new RuntimeException(t); } }\n"
            + "  public static void init(String pkg, java.io.File dir, long start) { PKG = pkg; Context.DIR = dir; Context.FILES = dir; Handler.clock = start; t0 = start; m = new MainActivity(); MainActivity.instance = m; PolarH10.app = m; look = new NewLookActivity(); }\n"
            + "  public static void run(String script) { for (String s : script.trim().split(\"\\\\s+\")) { int c = s.indexOf(':'); Handler.until(t0 + Long.parseLong(s.substring(0, c))); act(s.substring(c + 1)); } }\n"
            + "  static void act(String a) { String[] p = a.split(\"=\"); long arg = 0; if (!p[0].startsWith(\"wear\") && p.length > 1) arg = Long.parseLong(p[1]); switch (p[0]) {\n"
            + "    case \"cap\": log.add(at() + \"cap r=\" + MainActivity.rawCaptureStart(m, (int) arg)); break; case \"capstop\": log.add(at() + \"capstop r=\" + MainActivity.rawCaptureStop(m)); break; case \"f\": m.frame(r21((int) arg)); break; case \"other\": m.frame(Arrays.copyOf(r21(3), 240)); break;\n"
            + "    case \"frames\": for (int i = 0; i < arg; i++) { Handler.until(Handler.clock + 1000); LiveHr.Sample s = new LiveHr.Sample(); s.ms = Handler.clock - 300; s.hr = 60 + k % 5; LiveHr.s = s; m.frame(r21(k++)); } break;\n"
            // with a page that beats every 10 s for the session begun at t0 + sess
            + "    case \"live\": for (int i = 0; i < arg; i++) { Handler.until(Handler.clock + 1000); if (raw && imu && m.gatt != null) m.frame(r21(k++)); if (i % 10 == 9) ctrl(\"beat\", sess); } break;\n"
            + "    case \"tap\": m.tap(); break; case \"pull\": m.pullAckActive = arg == 1; break; case \"drop\": m.gatt = null; break; case \"back\": m.gatt = m.new Gatt(); m.check(); break; case \"logger\": DayLog.on = arg == 1; break; case \"lead\": LeadRun.p = arg == 1; break;\n"
            + "    case \"h10\": if (arg == 1) PolarH10.start(m); else PolarH10.stop(); break; case \"perm\": PolarH10.perm = arg == 1; break; case \"nf\": PolarH10.notFound(); break; case \"belton\": ctrl(\"belt_on\", sess); break; case \"beltoff\": ctrl(\"belt_off\", sess); break; case \"tapnow\": sess = Handler.clock; break; case \"keep\": BodyLink.beltKeep(); break; case \"hand\": BodyLink.beltByHand(); PolarH10.stop(); break;\n"
            + "    case \"wear\": wear = p[1]; break; case \"wearall\": wear = p[1]; wearAll = true; break; case \"withreading\": m.getSharedPreferences(\"labrador_ecg_control\", 0).edit().putBoolean(\"h10_with_reading\", true); break; case \"rbegin\": look.begin(); PolarH10.ecgUntilMs = Handler.clock + 45000; break; case \"rend\": look.done(); break; case \"keepecg\": PolarH10.ecgUntilMs = Handler.clock + 45000; break;\n"
            + "    case \"arm\": look.tri = Handler.clock + arg; LeadH10Auto.armed(look, \"L1\", look.tri); break; case \"still\": still = arg == 1 ? \"B\" : \"\"; break; case \"ecg\": for (int i = 0; i < arg; i++) { Handler.until(Handler.clock + 1000); if (PolarH10.wanted) PolarH10.last = Handler.clock; } break; case \"accs\": for (int i = 0; i < arg; i++) { Handler.until(Handler.clock + 1000); if (PolarH10.wanted) PolarH10.feed(acc(k++)); if (i % 10 == 9 && BodyLink.on) ctrl(\"beat\", sess); } break; case \"accpref\": PolarH10.acc = arg == 1; break; case \"acc\": PolarH10.feed(acc((int) arg)); break; case \"hr\": PolarH10.beat(new byte[] { 0x10, (byte) arg, 0, 4 }); break; case \"slow\": Handler.slow = arg == 1; break; case \"throw\": THROW = arg == 1; break;\n"
            + "    case \"start\": sess = Handler.clock; ctrl(\"start\", sess); break; case \"again\": ctrl(\"start\", sess); break; case \"old\": ctrl(\"start\", Handler.clock - arg); break; case \"beat\": ctrl(\"beat\", sess); break; case \"stop\": ctrl(\"stop\", sess); break; case \"stopold\": ctrl(\"stop\", sess - 5); break; case \"foreign\": BodyLink.receive(m, new Intent(\"x\")); break;\n"
            + "    case \"end\": break; default: throw new IllegalArgumentException(a); } }\n  static long sess;\n"
            + "  public static String strap() { return (raw ? \"raw \" : \"\") + (imu ? \"imu\" : \"\"); } public static boolean on() { return BodyLink.on; } public static int threads() { return android.os.HandlerThread.alive; } public static Object prefs(String n) { return m.getSharedPreferences(n, 0).m.toString(); }\n"
            + "  public static List<String> cast() { List<String> o = new ArrayList<>(); for (Object[] c : Context.CAST) { Intent i = (Intent) c[1]; if (i.comp != null) continue; Object f = i.x.get(\"f\"); o.add(((Long) c[0] - t0) + \" \" + i.action.substring(i.action.lastIndexOf('.') + 1) + \" \" + i.pkg + \" \" + c[2] + \" \" + i.x.get(\"letter\") + \" \" + i.x.get(\"kind\") + (f == null ? \"\" : \" \" + hex((byte[]) f)) + (i.x.containsKey(\"tns\") ? \" tns=\" + i.x.get(\"tns\") : \"\")\n"
            + "      + (i.x.containsKey(\"hr\") ? \" hr=\" + i.x.get(\"hr\") : \"\") + (i.x.containsKey(\"state\") ? \" \" + i.x.get(\"state\") + \"|\" + i.x.get(\"why\") : \"\") + \" rx=\" + ((Long) i.x.get(\"rx_ms\") - t0)); } return o; }\n"
            + "  static int read; public static List<Object[]> post() { List<Object[]> o = new ArrayList<>(); for (; read < Context.CAST.size(); read++) { Intent i = (Intent) Context.CAST.get(read)[1]; if (i.comp != null) o.add(new Object[] { i.comp.pkg, i.action, new TreeMap<String, Object>(i.x), Context.CAST.get(read)[2] }); } return o; }\n"
            + "  public static void take(String a, Map<String, Object> x) { Intent i = new Intent(a); i.x.putAll(x); BodyLink.receive(m, i); }\n"
            // time passes: the strap sends a frame a second while its motion stream is on; a heart rate while worn
            + "  public static boolean worn = true; public static void live(long t) { while (Handler.clock - t0 < t) { Handler.until(Math.min(t0 + t, Handler.clock + 1000)); if (m.gatt == null) continue; if (worn) { LiveHr.Sample s = new LiveHr.Sample(); s.ms = Handler.clock; s.hr = 61; LiveHr.s = s; } if (raw && imu) m.frame(r21(k++)); if (PolarH10.wanted) PolarH10.feed(acc(k)); } }\n"
            + "  public static Map<String, Object> keep() { Map<String, Object> o = new TreeMap<>(); for (Map.Entry<String, SharedPreferences> e : Context.P.entrySet()) o.put(e.getKey(), new TreeMap<String, Object>(e.getValue().m)); o.put(\"!strap\", new Object[] { raw, imu, m.timer, k }); return o; }\n"
            + "  @SuppressWarnings(\"unchecked\") public static void again(Map<String, Object> o) { for (Map.Entry<String, Object> e : o.entrySet()) if (!e.getKey().startsWith(\"!\")) m.getSharedPreferences(e.getKey(), 0).m.putAll((Map<String, Object>) e.getValue()); Object[] s = (Object[]) o.get(\"!strap\"); raw = (Boolean) s[0]; imu = (Boolean) s[1]; m.timer = (Long) s[2]; k = (Integer) s[3]; m.check(); }\n"
            + "  public static void recStart(String w, int min) { BodyRec.init(m); BodyRec.start(w, min); } public static void recStop() { BodyRec.init(m); BodyRec.stopAll(); } public static void recRetry(String l) { BodyRec.retry(l); } public static void recAsk() { BodyRec.check(m); BodyRec.ask(); } public static void alarm() { BodyRec.alarm(m); }\n"
            + "  public static String recText() { BodyRec.init(m); long n = Handler.clock; return BodyRec.active(n) ? BodyRecRule.text(BodyRec.wear(), BodyRec.devs(), n, BodyRec.until()) + \"|\" + BodyRecRule.retry(BodyRec.wear(), BodyRec.devs(), n) : \"off\"; } public static String wrists() { return BodyRec.wrist.toString(); }\n"
            + "  public static void gone(String p) { Context.GONE.add(p); } public static String mark(String n, String k, long ref, int ago) { BodyRec.init(m); BodyMarks.Mark x = BodyRec.mark(n, k, ref, ago); return x == null ? \"\" : String.valueOf(x.id); }\n"
            + "  public static String frameHex(int i) { return hex(r21(i)); } public static String accHex(int i) { return hex(acc(i)); }\n"
            + "  public static double[] cost(int n) { byte[] f = r21(1); double[] o = new double[2]; for (int w = 0; w < 2; w++) { long t = java.lang.System.nanoTime(); for (int i = 0; i < n; i++) { if (BodyLink.on) BodyLink.r21(f); if ((i & 15) == 15) Handler.until(Handler.clock); if ((i & 1023) == 0) Context.CAST.clear(); } o[w] = (java.lang.System.nanoTime() - t) / (double) n; } return o; } }\n";

    static String take(String t, String sig) {
        int a = t.indexOf("\n    " + sig); if (a < 0) throw new IllegalStateException("not found: " + sig);
        int b = t.indexOf("\n    }", a), e = t.indexOf('\n', a + 1); String l = t.substring(a, e);
        return l.contains("{") && l.replaceAll("      //.*$", "").endsWith("}") ? l + "\n" : t.substring(a, b + 6) + "\n";
    }
    static String line(String t, String sig) { int a = t.indexOf("\n    " + sig); if (a < 0) throw new IllegalStateException("not found: " + sig); return t.substring(a, t.indexOf('\n', a + 1)) + "\n"; }

    /** Every 0.153.0 edit out. */
    static String un(String t) { return UpdateCheckTest.un1520(t); }

    static final class App { ClassLoader cl; Class<?> rig; File dir, files; String pkg; }
    static final List<File> dirs = new ArrayList<>(); static final Map<String, File> built = new TreeMap<>();

    static File build(boolean old, String copy) throws Exception {
        String key = old + copy; File d = built.get(key); if (d != null) return d;
        d = Files.createTempDirectory("bodylink").toFile(); dirs.add(d); built.put(key, d); File s = new File(d, "src"); List<String> args = new ArrayList<>(Arrays.asList("-nowarn", "-encoding", "UTF-8", "-cp", System.getProperty("java.class.path"), "-d", d.getPath()));
        String ma = T.text(SRC + "MainActivity.java"), dl = T.text(SRC + "DayLogActivity.java"); if (old) { ma = un(ma); dl = un(dl); }
        StringBuilder m = new StringBuilder(MA), h = new StringBuilder(H10); for (String x : LINES) m.append(line(ma, x)); for (String x : MAIN) m.append(take(ma, x));
        m.append("  void check() { rawCapCheck(\"reconnect\"); }\n}\n"); h.append(take(dl, "private static void onAcc(byte[] v)")).append(take(dl, "private static void onHr(byte[] v)")).append("  static void closeAccFile() { }\n}\n");
        String nl = T.text(SRC + "NewLookActivity.java"), look = LOOK + line(nl, "static volatile int h10ReadingNo;") + take(nl, "private void maybeStartH10()") + take(nl, "private void maybeStopH10()") + "}\n";
        String cfg = "package com.noop.mgecg;\npublic final class BuildConfig { public static final boolean COPY_B = " + copy.equals("b") + ", COPY_C = " + copy.equals("c") + ", COPY_H = " + copy.equals("h") + "; public static final int VERSION_CODE = 0; public static final String VERSION_NAME = \"t\"; }\n";
        String[][] fs = { { "android/content/Context", CTX }, { "android/content/SharedPreferences", PREF }, { "android/content/Intent", INTENT }, { "android/content/ComponentName", "package android.content;\npublic class ComponentName { public String pkg, cls; public ComponentName(String p, String c) { pkg = p; cls = c; } }\n" }, { "android/os/Handler", HANDLER }, { "android/os/Looper", LOOPER }, { "android/os/HandlerThread", THREAD }, { "com/noop/mgecg/BuildConfig", cfg },
                { "com/noop/mgecg/Stand", APP }, { "com/noop/mgecg/MainActivity", m.toString() }, { "com/noop/mgecg/PolarH10", h.toString() }, { "com/noop/mgecg/Rig", RIG }, { "com/noop/mgecg/NewLookActivity", look }, { "com/noop/mgecg/H10Control", T.text(SRC + "H10Control.java") }, { "com/noop/mgecg/LeadH10Auto", T.text(SRC + "LeadH10Auto.java") }, { "com/noop/mgecg/H10AutoRule", T.text(SRC + "H10AutoRule.java") }, { "com/noop/mgecg/BodyLink", T.text(SRC + "BodyLink.java") }, { "com/noop/mgecg/BodyLinkRule", T.text(SRC + "BodyLinkRule.java") },
                { "com/noop/mgecg/BodyRec", T.text(SRC + "BodyRec.java") }, { "com/noop/mgecg/BodyRecRule", T.text(SRC + "BodyRecRule.java") }, { "com/noop/mgecg/BodyMarks", T.text(SRC + "BodyMarks.java") }, { "com/noop/mgecg/RawCapture", T.text(SRC + "RawCapture.java") }, { "com/noop/mgecg/CopyB", T.text(SRC + "CopyB.java") } };
        for (String[] f : fs) { File o = new File(s, f[0] + ".java"); o.getParentFile().mkdirs(); Files.write(o.toPath(), f[1].getBytes(StandardCharsets.UTF_8)); args.add(o.getPath()); }
        ByteArrayOutputStream err = new ByteArrayOutputStream(); int rc = javax.tools.ToolProvider.getSystemJavaCompiler().run(null, err, err, args.toArray(new String[0]));
        T.ok("the taken methods and the real BodyLink compile (" + (old ? "0.151.1" : "now") + ", copy " + (copy.isEmpty() ? "a" : copy) + "): " + (rc == 0 ? "" : err.toString("UTF-8")), rc == 0);
        if (rc != 0) { clean(); System.exit(T.done()); }
        return d;
    }

    /** A fresh app: its own classes, clock, preferences and files. Everything of the app is loaded here (the stand-ins first), so it all runs on the stand-in Android. */
    static App app(boolean old, String copy, long start) throws Exception {
        final File d = build(old, copy); App a = new App(); a.dir = d; a.files = Files.createTempDirectory("bodylinkf").toFile(); dirs.add(a.files); a.pkg = "com.noop.mgecg" + (copy.isEmpty() ? "" : "." + copy);
        a.cl = new ClassLoader(BodyLink1520Test.class.getClassLoader()) {
            @Override protected Class<?> loadClass(String n, boolean r) throws ClassNotFoundException {
                synchronized (getClassLoadingLock(n)) {
                    Class<?> c = findLoadedClass(n); if (c != null) return c; File f = new File(d, n.replace('.', '/') + ".class");
                    try {
                        if (f.exists()) { byte[] b = Files.readAllBytes(f.toPath()); return defineClass(n, b, 0, b.length); }
                        if (n.startsWith("com.noop.mgecg.")) try (InputStream in = getParent().getResourceAsStream(n.replace('.', '/') + ".class")) { if (in == null) throw new ClassNotFoundException(n); ByteArrayOutputStream o = new ByteArrayOutputStream(); byte[] k = new byte[8192]; int m; while ((m = in.read(k)) > 0) o.write(k, 0, m); return defineClass(n, o.toByteArray(), 0, o.size()); }
                    } catch (java.io.IOException e) { throw new ClassNotFoundException(n, e); }
                    return super.loadClass(n, r);
                }
            } };
        a.rig = a.cl.loadClass("com.noop.mgecg.Rig"); a.rig.getMethod("init", String.class, File.class, long.class).invoke(null, a.pkg, a.files, start); return a;
    }
    static void run(App a, String script) throws Exception { a.rig.getMethod("run", String.class).invoke(null, script); }
    @SuppressWarnings("unchecked") static List<String> list(App a, String f) throws Exception { return new ArrayList<>((List<String>) a.rig.getField(f).get(null)); }
    @SuppressWarnings("unchecked") static List<String> cast(App a) throws Exception { return (List<String>) a.rig.getMethod("cast").invoke(null); }
    static Object call(App a, String m) throws Exception { return a.rig.getMethod(m).invoke(null); }
    static String prefs(App a, String n) throws Exception { return (String) a.rig.getMethod("prefs", String.class).invoke(null, n); }
    static String files(App a) throws Exception { Map<String, String> m = new TreeMap<>(); for (File f : a.files.listFiles()) m.put(f.getName(), f.length() + ":" + RawCaptureTest.sha(Files.readAllBytes(f.toPath()))); return m.toString(); }
    static List<String> grep(List<String> l, String re) { List<String> o = new ArrayList<>(); Pattern p = Pattern.compile(re); for (String s : l) if (p.matcher(s).find()) o.add(s); return o; }
    /** STATE lines as 'time letter state'. */
    static List<String> states(App a) throws Exception { List<String> o = new ArrayList<>(); for (String s : cast(a)) { Matcher m = Pattern.compile("^(\\d+) BODY_LIVE \\S+ \\S+ (\\S) STATE (\\w+)\\|").matcher(s); if (m.find()) o.add(m.group(1) + " " + m.group(2) + " " + m.group(3)); } return o; }
    static String why(App a, String state) throws Exception { String w = null; for (String s : cast(a)) { int i = s.indexOf(" " + state + "|"); if (i > 0) w = s.substring(i + state.length() + 2, s.lastIndexOf(" rx=")); } return w; }

    static void delete(File f) { File[] l = f.listFiles(); if (l != null) for (File x : l) delete(x); f.delete(); }
    static void clean() { for (File f : dirs) delete(f); }

    /** 24 Dec 2026, 10:00 and 22:58 on this machine's clock. */
    static long at(int h, int min) { java.util.Calendar c = java.util.Calendar.getInstance(); c.clear(); c.set(2026, 11, 24, h, min, 0); return c.getTimeInMillis(); }

    public static void main(String[] x) throws Exception {
        T.suite("BodyLink1520Test");
        try { rules(); source(); quiet(); same(); frames(); ends(); refusals(); reading(); h10(); wear(); belt(); row(); recRules(); marks(); rec(); recBelt(); recNight(); hard(); cost(); } finally { clean(); }
        System.exit(T.done());
    }

    static void rules() {
        for (int h = 0; h < 24; h++) T.eq("night at " + h, h == 23 || h < 5, BodyLinkRule.night(h));
        long n = 1800000000000L;
        T.ok("a tap just now starts", !BodyLinkRule.late(n - 300, 0L, n)); T.ok("no number", BodyLinkRule.late(0L, 0L, n)); T.ok("61 s old", BodyLinkRule.late(n - 61000, 0L, n)); T.ok("from the future", BodyLinkRule.late(n + 6000, 0L, n)); T.ok("a session that ended", BodyLinkRule.late(n - 300, n - 300, n)); T.ok("the next tap", !BodyLinkRule.late(n, n - 300, n));
        T.ok("beat 29.9 s ago: sends", BodyLinkRule.sends(n - 29900, n)); T.ok("30 s: held", !BodyLinkRule.sends(n - 30000, n));
        T.eq("goes on", "", BodyLinkRule.end(n - 60000, n - 119000, n, false, false, true, true)); T.eq("2 min without a beat", BodyLinkRule.W_BEAT, BodyLinkRule.end(n - 200000, n - 120000, n, false, false, true, true));
        T.eq("reading first", BodyLinkRule.W_READING, BodyLinkRule.end(n, n, n, true, true, true, false)); T.eq("night", BodyLinkRule.W_NIGHT, BodyLinkRule.end(n, n, n, false, true, true, true)); T.eq("capture over", BodyLinkRule.W_OVER, BodyLinkRule.end(n, n, n, false, false, true, false));
        T.eq("chest belt alone: no capture to end it", "", BodyLinkRule.end(n - 1800000, n, n, false, false, false, false)); T.eq("chest belt alone: 31 min", BodyLinkRule.W_OVER, BodyLinkRule.end(n - 1860000, n, n, false, false, false, false));
        T.eq("a stop 0.3 s after the start waits 1.7 s", 1700L, BodyLinkRule.waitStop(n - 300, n)); T.eq("later: at once", 0L, BodyLinkRule.waitStop(n - 2000, n)); T.eq("clock set back: at most 2 s", 2000L, BodyLinkRule.waitStop(n + 900000, n));
        T.eq("a start 1 s after a stop waits 6 s", 6000L, BodyLinkRule.waitStart(true, n - 1000, n)); T.eq("no stop sent: at once", 0L, BodyLinkRule.waitStart(false, n, n)); T.eq("clock set back: at most 7 s", 7000L, BodyLinkRule.waitStart(true, n + 900000, n));
        T.ok("a pull is no reading", !BodyLinkRule.reading("the strap's data is coming in") && !BodyLinkRule.reading("") && !BodyLinkRule.reading(null)); T.eq("minutes left", "30 min left", BodyLinkRule.left(1800000L));
        for (String w : new String[] { BodyLinkRule.W_READING, BodyLinkRule.W_NIGHT, BodyLinkRule.W_BEAT, BodyLinkRule.W_OVER, BodyLinkRule.W_LATE, BodyLinkRule.W_NONE, BodyLinkRule.W_SILENT, BodyLinkRule.W_H10_OFF, BodyLinkRule.W_H10_ACC, BodyLinkRule.W_H10_SILENT }) T.ok("plain words, no long dash: " + w, w.endsWith(".") && w.indexOf('\u2014') < 0 && w.indexOf('\u2013') < 0);
    }

    static final String[][] PINS = { { "MainActivity.java", "6d6a2009fc8307fbc9987353e95a3cffef8a443bbe1dc711f8f60ebc06032099", "1" }, { "DayLogActivity.java", "f499ca2828006ac2e225aa6ea1c869941b8ac4cc2169ad988c6bad0dccf9a52a", "5" }, { "LeadLinkReceiver.java", "a4e7f0aca6f3a9bc5c092ceaba3ab7b5e695764bb2a465eaf2156c69c4faf358", "1" } };
    static void source() throws Exception {
        for (String[] p : PINS) {
            String t = T.text(SRC + p[0]); T.eq(p[0] + " without the BODYLINK lines = 0.151.1 (dc840f8) byte for byte", p[1], RawCaptureTest.sha(un(t).getBytes(StandardCharsets.UTF_8)));
            List<String> in = new ArrayList<>(); for (String l : t.split("\n")) if (l.contains("// 0.153.0 ") && !l.startsWith("//")) in.add(l.trim()); T.eq(p[0] + ": lines added", p[2], "" + in.size());
            for (String l : in) T.ok(p[0] + ": the added line does nothing when no session is on: " + l, l.startsWith("if (BodyLink.on && ") || l.startsWith("if (BodyLink.on) BodyLink.") || l.startsWith("starts++; startMs = ") || l.startsWith("static ") || l.startsWith("try { BodyLink.receive(c, in); } catch (Throwable t)"));
            for (String l : in) T.ok(p[0] + ": no return and no else in it", (l.startsWith("static boolean known(") || !l.contains("return")) && !l.contains("else"));
        }
        String b = NoDeleteGuardTest.codeOf(T.text(SRC + "BodyLink.java")) + NoDeleteGuardTest.codeOf(T.text(SRC + "BodyLinkRule.java"));
        for (String no : new String[] { "sendPuffin", "Protocol.", "writeCharacteristic", "gatt", "SendGate", "PolarH10.start(", "PolarH10.stop(", "FileOutputStream", "FileWriter", "openOrCreate", "execSQL", "setComponent" }) T.ok("BodyLink never uses " + no, !b.contains(no));
        Matcher m = Pattern.compile("MainActivity\\.(\\w+)").matcher(b); java.util.Set<String> s = new java.util.TreeSet<>(); while (m.find()) s.add(m.group(1)); T.eq("what it calls in MainActivity", "[appLog, busy151, rawCaptureStart, rawCaptureStop]", s.toString());
        T.ok("on is volatile", b.contains("static volatile boolean on;"));
        String bz = take(T.text(SRC + "MainActivity.java"), "static String busy151(long now)"); for (String w : new String[] { "a lead run is running", "an ECG reading is running" }) T.ok("busy151 still says: " + w, bz.contains("return \"" + w + "\";") && BodyLinkRule.reading(w));
        T.ok("the wire names", BodyLink.LIVE.equals("com.noop.mgecg.action.BODY_LIVE") && BodyLink.CTRL.equals("com.noop.mgecg.action.BODY_CTRL"));
    }

    /** No session: 0.151.1 and now give the same bytes to the strap, the same log and the same files. */
    static void quiet() throws Exception {
        String[] sc = { "0:frames=20 21000:other 22000:end", "0:cap=30 1000:frames=1900 1910000:frames=5 2000000:back 2010000:frames=3 2020000:end", "0:cap=60 1000:frames=700 705000:capstop 706000:frames=10 730000:back 760000:end",
                "0:tap 1000:frames=100 105000:tap 106000:frames=5 120000:end", "0:cap=30 1000:frames=100 105000:tap 106000:frames=60 170000:tap 171000:frames=60 240000:capstop 250000:end", "0:cap=60 5000:drop 9000:capstop 20000:back 30000:frames=3 40000:end",
                "0:pull=1 100:cap=30 200:pull=0 300:logger=0 400:cap=30 500:logger=1 600:cap=30 700:cap=30 9000:capstop 9100:capstop 20000:end", "0:foreign 10:h10=1 20:acc=1 60:hr=61 1000:acc=2 2000:acc=5 3000:hr=70 4000:end" };
        for (String copy : new String[] { "", "b" }) for (String s : sc) {
            App o = app(true, copy, at(10, 0)), n = app(false, copy, at(10, 0)); run(o, s); run(n, s); String w = "no session, copy " + (copy.isEmpty() ? "a" : copy) + " [" + s + "]";
            T.eq(w + ": every byte to the strap and its time", list(o, "sent"), list(n, "sent")); T.eq(w + ": the log", list(o, "log").toString().replace(o.files.getPath(), "D"), list(n, "log").toString().replace(n.files.getPath(), "D")); T.eq(w + ": every stored file", files(o), files(n)); T.eq(w + ": the capture's state", prefs(o, "raw_capture"), prefs(n, "raw_capture"));
            T.ok(w + ": something happened", !list(n, "sent").isEmpty() || !files(n).equals("{}")); T.ok(w + ": nothing is sent on, no thread, nothing kept", cast(n).isEmpty() && (Integer) call(n, "threads") == 0 && prefs(n, "body_link").equals("{}") && !(Boolean) call(n, "on"));
        }
    }

    /** A session's start and stop against the timed capture's own START and STOP, and its files. */
    static void same() throws Exception {
        for (String copy : new String[] { "", "b", "c" }) {
            App o = app(true, copy, at(10, 0)), n = app(false, copy, at(10, 0)); run(o, "0:cap=30 1000:frames=700 705000:capstop 720000:back 760000:end"); run(n, "0:start 1000:end"); for (int i = 0; i < 70; i++) run(n, (1000 + 10000 * i) + ":frames=9 " + (10500 + 10000 * i) + ":beat"); run(n, "705000:stop 720000:back 760000:end");
            T.eq("copy " + copy + ": start and stop send exactly what the timed capture sends, at the same times", list(o, "sent"), list(n, "sent"));
            T.eq("copy " + copy + ": the commands", "[51, 6a, 51, 51, 6a, 6a, 52, 6a, 52]", ops(n)); T.eq("copy " + copy + ": the strap is off", "", call(n, "strap"));
        }
        App n = app(false, "b", at(10, 0)), o = app(true, "b", at(10, 0)); run(n, "0:start 500:live=1850 1870000:end"); run(o, "0:cap=30 1870000:end");
        T.eq("the full 30 minutes: the capture's own timer stops it, nothing more is sent", list(o, "sent"), list(n, "sent")); T.ok("the page is told", grep(states(n), "B stopped").size() >= 1 && !(Boolean) call(n, "on")); T.eq("off", "", call(n, "strap"));
        n = app(false, "b", at(10, 0)); run(n, "0:start 300:stop 20000:end"); T.eq("STOP 0.3 s after START: it waits, or the start's late 106 would come after the stop's", "", call(n, "strap")); T.eq("81, 106 on, 106 off, 82", "[51, 6a, 6a, 52]", ops(n)); T.ok("the page has its answer at once", states(n).contains("300 B stopped"));
        n = app(false, "b", at(10, 0)); run(n, "0:start 10000:stop 10100:start 11000:beat 30000:live=20 60000:end"); T.eq("START 0.1 s after STOP: it waits, or the stop's late 82 would end it", "raw imu", call(n, "strap")); T.ok("streaming", states(n).get(states(n).size() - 1).endsWith("B streaming"));
        n = app(false, "b", at(10, 0)); run(n, "0:start 10000:stop 10100:start 10200:stop 40000:end"); T.eq("... and a STOP while it waits: it never starts", "", call(n, "strap")); T.eq("one capture only", 1, grep(list(n, "sent"), "^\\d+ aa.{18}51").size());
    }
    static String ops(App a) throws Exception { List<String> o = new ArrayList<>(); for (String s : list(a, "sent")) o.add(s.substring(s.indexOf(' ') + 1).substring(20, 22)); return o.toString(); }

    static void frames() throws Exception {
        App n = app(false, "b", at(10, 0)), o = app(true, "b", at(10, 0)); run(n, "0:start 1000:frames=20 21500:end"); run(o, "0:cap=30 1000:frames=20 21500:end"); List<String> r = grep(cast(n), " R21 ");
        T.eq("20 frames sent on", 20, r.size()); for (int i = 0; i < 20; i++) T.eq("frame " + i + " untouched, to copy A, with the permission, letter, time", (2000 + 1000 * i) + " BODY_LIVE com.noop.mgecg com.noop.mgecg.permission.LEAD_LINK B R21 " + n.rig.getMethod("frameHex", int.class).invoke(null, i) + " rx=" + (2000 + 1000 * i), r.get(i));
        T.eq("the strap's heart rate goes with them", 20, grep(cast(n), " B HR hr=6").size()); T.eq("the files are the capture's", files(o), files(n)); T.eq("states: ready, then streaming with the first frame", "[0 B ready, 2000 B streaming]", states(n).toString()); T.eq("ready says how long", "30 min left", why(n, "ready"));
        run(n, "21600:beat"); T.eq("a beat is answered", "21600 B streaming", states(n).get(2)); run(n, "35000:end"); T.eq("10 s without a frame: said", "B no_strap", states(n).get(3).substring(6)); run(n, "36000:f=1 37000:end"); T.eq("and streaming again", "36000 B streaming", states(n).get(4));
        n = app(false, "", at(10, 0)); run(n, "0:start 1000:frames=2 4000:end"); T.eq("copy A sends to its own page", 2, grep(cast(n), "BODY_LIVE com.noop.mgecg com.* A R21").size());
    }

    static void ends() throws Exception {
        App n = app(false, "b", at(10, 0)); run(n, "0:start 500:frames=200 205000:end"); List<String> r = grep(cast(n), " R21 ");
        T.eq("no beat: the last frame goes out just before 30 s", "29500", r.get(r.size() - 1).split(" ")[0]); T.eq("no beat for 2 min: stopped", "120000 B stopped", states(n).get(states(n).size() - 1)); T.eq("why", BodyLinkRule.W_BEAT, why(n, "stopped")); T.eq("and the capture too", "", call(n, "strap")); T.eq("thread gone", 0, call(n, "threads"));
        run(n, "210000:beat"); T.eq("a beat afterwards starts nothing", "stopped", states(n).get(states(n).size() - 1).split(" ")[2]); T.eq("off", "", call(n, "strap")); run(n, "211000:again"); T.eq("the old START again: refused", BodyLinkRule.W_LATE, why(n, "refused")); T.eq("off", "", call(n, "strap"));
        n = app(false, "b", at(10, 0)); run(n, "0:start 500:frames=60 61000:beat 61500:frames=3 65000:end"); T.eq("a beat after 61 s: the frames go on", 3, grep(cast(n), "^6[2-4]\\d+ .* R21 ").size());
        n = app(false, "b", at(10, 0)); run(n, "0:start 5000:stopold 6000:end"); T.ok("an older page's STOP does nothing", (Boolean) call(n, "on"));
        // his own capture
        n = app(false, "b", at(10, 0)); run(n, "0:cap=60 5000:start 6000:frames=5 12000:stop 20000:end"); T.eq("a capture he started himself: used", 5, grep(cast(n), " R21 ").size()); T.eq("... and never stopped from here", "raw imu", call(n, "strap")); T.eq("no command of ours", 2, list(n, "sent").size());
        // started again in the middle: the statics are gone, the preferences stay
        n = app(false, "b", at(10, 0)); run(n, "0:cap=30 60000:beat"); T.ok("a beat without a session number", states(n).get(0).endsWith("B stopped"));
        n = app(false, "b", at(10, 0)); run(n, "0:cap=30 60000:end"); n.rig.getDeclaredField("sess").setAccessible(true); java.lang.reflect.Field f = n.rig.getDeclaredField("sess"); f.setAccessible(true); f.setLong(null, at(10, 0)); run(n, "60000:beat 61000:frames=4 66000:end"); T.eq("the app started again while its capture runs: the next beat takes it up", 4, grep(cast(n), " R21 ").size()); T.eq("without a command", 2, list(n, "sent").size());
        // night
        n = app(false, "b", at(22, 58)); run(n, "0:start 500:live=200 210000:end"); T.eq("23:00 ends it", BodyLinkRule.W_NIGHT, why(n, "stopped")); T.eq("off", "", call(n, "strap"));
        // the link goes: no throw, the STOP waits for the link as the timed capture's own
        n = app(false, "b", at(10, 0)); run(n, "0:start 5000:drop 20000:stop 30000:back 40000:end"); T.eq("link lost, STOP, link back: off", "", call(n, "strap"));
    }

    static void refusals() throws Exception {
        String[][] c = { { "0:logger=0 10:start", "refused", RawCapture.refusalText(RawCapture.LOGGER_OFF) }, { "0:drop 10:start", "no_strap", RawCapture.refusalText(RawCapture.NOT_CONNECTED) }, { "0:pull=1 10:start", "refused", RawCapture.refusalText(RawCapture.PULLING) },
                { "0:tap 5000:start", "refused", RawCapture.refusalText(RawCapture.READING) }, { "0:lead=1 10:start", "refused", RawCapture.refusalText(RawCapture.READING) }, { "0:old=61000", "refused", BodyLinkRule.W_LATE } };
        for (String[] s : c) { App n = app(false, "b", at(10, 0)); run(n, s[0]); String w = "[" + s[0] + "]"; T.eq(w + " " + s[1], s[2], why(n, s[1])); T.ok(w + ": no session, nothing sent", !(Boolean) call(n, "on") && list(n, "sent").isEmpty() && (Integer) call(n, "threads") == 0);
            run(n, "5100:beat 5200:frames=2"); T.ok(w + ": no beat starts it", !(Boolean) call(n, "on") && grep(cast(n), " R21 ").isEmpty()); }
        for (int h : new int[] { 23, 0, 4 }) { App n = app(false, "b", at(h, 30)); run(n, "0:start 1000:end"); T.eq("at " + h + ":30: refused", BodyLinkRule.W_NIGHT, why(n, "refused")); T.ok("nothing sent", list(n, "sent").isEmpty()); }
        App n = app(false, "h", at(10, 0)); run(n, "0:start 100:beat 200:stop 1000:end"); T.ok("copy H: no answer, no command, no session", cast(n).isEmpty() && list(n, "sent").isEmpty() && !(Boolean) call(n, "on"));
        n = app(false, "", at(10, 0)); run(n, "0:drop 5:h10=1 10:start 100:acc=1 1000:end"); T.ok("copy A without its strap: the chest belt still goes on", states(n).contains("10 A no_strap") && states(n).contains("100 H streaming") && grep(cast(n), " H ACC ").size() == 1); run(n, "1100:stop 2000:end"); T.ok("no command", list(n, "sent").isEmpty());
        n = app(false, "b", at(10, 0)); run(n, "0:pull=1 10:start 100:pull=0 5000:start 6000:frames=2 9000:end"); T.eq("a new tap after a refusal works", 2, grep(cast(n), " R21 ").size());
    }

    /** START ECG in a session: the strap gets exactly what it gets when a timed capture runs, until the body session's own stop after the reading; a lead run finds the capture already off. */
    static void reading() throws Exception {
        App o = app(true, "b", at(10, 0)), n = app(false, "b", at(10, 0)); run(o, "0:cap=30 1000:frames=20 25000:tap 26000:frames=60 90000:tap 100000:end"); run(n, "0:start 1000:frames=20 25000:tap 26000:frames=60 90000:tap 100000:end");
        List<String> a = list(o, "sent"), b = grep(list(n, "sent"), "."); int k = 0; for (String s : b) if (Long.parseLong(s.split(" ")[0]) <= 90000) k++;
        T.eq("up to the reading's end the same bytes at the same times", a.subList(0, k), b.subList(0, k)); T.ok("the reading was in there", k >= 7); T.eq("the reading's own files are the same", files(o), files(n)); T.eq("no frame of a reading is sent on", 0, grep(cast(n), "^(2[6-9]|[3-8]\\d)\\d{3} .* R21 ").size());
        T.eq("the page is told", BodyLinkRule.W_READING, why(n, "stopped")); run(n, "240000:end"); T.eq("after the reading the capture is stopped, not resumed", "", call(n, "strap"));
        n = app(false, "b", at(10, 0)); run(n, "0:start 1000:frames=20 25000:lead=1 31000:end"); T.eq("a lead run armed: the capture is off within 6 s, before the shared start", "", call(n, "strap")); T.ok("told", states(n).get(states(n).size() - 1).endsWith("B stopped"));
        n = app(false, "b", at(10, 0)); run(n, "0:start 1000:frames=3 5000:pull=1 6000:frames=20 27000:end"); T.eq("a pull in a session: the frames go on", 23, grep(cast(n), " R21 ").size());
    }

    static void h10() throws Exception {
        App n = app(false, "", at(10, 0)); run(n, "0:start 1000:acc=3 2000:hand 7000:end"); T.eq("the belt is off: its state and how to start it", BodyLinkRule.W_H10_OFF, why(n, "no_strap"));
        n = app(false, "", at(10, 0)); run(n, "0:h10=1 10:start 500:acc=3 700:hr=64 2000:end"); T.ok("ready, then streaming", states(n).contains("10 H ready") && states(n).contains("500 H streaming"));
        T.eq("the ACC frame untouched with its sensor time", "500 BODY_LIVE com.noop.mgecg com.noop.mgecg.permission.LEAD_LINK H ACC " + n.rig.getMethod("accHex", int.class).invoke(null, 3) + " tns=3000000007 rx=500", grep(cast(n), " ACC ").get(0)); T.eq("its heart rate", 1, grep(cast(n), " H HR hr=64 rx=700").size());
        run(n, "16000:end"); T.eq("then silent", BodyLinkRule.W_H10_SILENT, why(n, "no_strap")); 
        n = app(false, "", at(10, 0)); run(n, "0:h10=1 1:accpref=0 9:wear=H 10:start 1000:ecg=20 22000:end"); T.eq("the accelerometer switched off: said", BodyLinkRule.W_H10_ACC, why(n, "no_strap"));
    }

    static String belts(App a) throws Exception { return list(a, "belt").toString(); }

    static void wear() throws Exception {
        for (String w : new String[] { "B", "BH", "ABCH", "BC" }) { App n = app(false, "b", at(10, 0)); run(n, "0:wear=" + w + " 1:start 1000:frames=3 5000:end"); T.eq("copy B, worn " + w + ": on", 3, grep(cast(n), " B R21 ").size()); T.ok("H is none of its business", grep(cast(n), " H ").isEmpty()); }
        for (String w : new String[] { "A", "AH", "H", "AC" }) { App n = app(false, "b", at(10, 0)); run(n, "0:wearall=" + w + " 1:start 100:beat 200:stop 5000:end"); T.ok("copy B not worn (" + w + "): no answer, no command, nothing", cast(n).isEmpty() && list(n, "sent").isEmpty() && !(Boolean) call(n, "on")); }
        App n = app(false, "", at(10, 0)); run(n, "0:wear=A 1:start 1000:frames=5 7000:acc=1 8000:stop 20000:end"); T.eq("A alone: its frames", 5, grep(cast(n), " A R21 ").size()); T.ok("the belt is never named, passed on or switched on", grep(cast(n), " H ").isEmpty() && belts(n).equals("[]"));
        n = app(false, "", at(10, 0)); run(n, "0:wear=A 1:h10=1 2:start 1000:accs=5 8000:hr=60 9000:stop 20000:end"); T.ok("A alone with his own belt on: left alone, not passed on", grep(cast(n), " H ").isEmpty() && belts(n).equals("[1 on]"));
        n = app(false, "", at(10, 0)); run(n, "0:wear=A 1:drop 2:start 1000:end"); T.ok("A alone, not connected: no session", states(n).toString().equals("[2 A no_strap]") && !(Boolean) call(n, "on"));
        n = app(false, "", at(10, 0)); run(n, "0:wear=H 1:start 1000:accs=5 8000:stop 20000:end"); T.ok("the belt alone: no strap command, A not named", list(n, "sent").isEmpty() && grep(cast(n), " A ").isEmpty() && grep(cast(n), " H ACC ").size() == 5); T.eq("belt on and off with it", "[1 on, 8000 off]", belts(n));
        n = app(false, "", at(10, 0)); run(n, "0:wear=BC 1:start 1000:end"); T.ok("copy A not worn, no belt: nothing", cast(n).isEmpty() && list(n, "sent").isEmpty());
        n = app(false, "", at(10, 0)); run(n, "0:wear=H 1:cap=30 2:start 1000:frames=4 8000:end"); T.eq("the belt alone: a strap capture of his own is not passed on", 0, grep(cast(n), " R21 ").size());
    }

    static void belt() throws Exception {
        App n = app(false, "", at(10, 0)); run(n, "0:start 60000:beat"); T.ok("START with H: looking for it, however long", states(n).contains("0 H ready") && grep(states(n), " H no_strap").isEmpty()); T.eq("looking: the words", BodyLinkRule.W_H10_LOOK, why(n, "ready")); run(n, "60000:accs=30 95000:stop 99000:end"); T.ok("streaming", grep(states(n), " H streaming").size() >= 1); T.eq("on by START, off by STOP", "[0 on, 95000 off]", belts(n));
        n = app(false, "", at(10, 0)); run(n, "0:h10=1 10:start 1000:accs=30 40000:stop 60000:end"); T.eq("a belt he had started: never stopped", "[0 on]", belts(n)); T.ok("used", grep(cast(n), " H ACC ").size() == 30);
        n = app(false, "", at(10, 0)); run(n, "0:start 1000:accs=5 10000:hand 20000:end"); T.eq("he stops it himself: not switched on again", "[0 on, 10000 off]", belts(n)); run(n, "21000:h10=1 30000:stop 200000:end"); T.eq("and starts it again: his, not stopped", "[0 on, 10000 off, 21000 on]", belts(n));
        n = app(false, "", at(10, 0)); run(n, "0:start 1000:accs=5 10000:keep 20000:stop 200000:end"); T.eq("KEEP ON: his from then on", "[0 on]", belts(n));
        n = app(false, "", at(10, 0)); run(n, "0:start 500:accs=1 1000:end 200000:end"); T.eq("the page dies: off with the session's end at 2 min", "[0 on, 120000 off]", belts(n));
        n = app(false, "", at(22, 58)); run(n, "0:start 500:accs=200 210000:end"); T.ok("23:00: ours goes off", belts(n).matches("\\[0 on, 12\\d{4} off\\]")); n = app(false, "", at(22, 58)); run(n, "0:h10=1 1:start 500:accs=200 210000:end"); T.eq("23:00: his night recording stays", "[0 on]", belts(n));
        n = app(false, "", at(10, 0)); run(n, "0:start 1000:accs=3 5000:start 6000:accs=3 10000:stop 20000:end"); T.eq("asked again in a session: one recording, still ours", "[0 on, 10000 off]", belts(n));
        n = app(false, "", at(10, 0)); run(n, "0:start 5000:stop 5100:start 20000:accs=3 24000:stop 40000:end"); T.ok("STOP and START at once: the closing one does not take the new one with it: " + belts(n), !belts(n).contains("KILLED") && list(n, "belt").size() == 4);
        n = app(false, "", at(10, 0)); run(n, "0:start 20000:nf 26000:end"); T.eq("not found: said why", "H10 not found. Wet the pads.", why(n, "no_strap")); run(n, "27000:start 28000:accs=2 31000:stop 33000:end"); T.eq("the next START looks again", "[0 on, 20000 not found, 27000 on, 31000 off]", belts(n));
        n = app(false, "", at(10, 0)); run(n, "0:perm=0 1:start 1000:end"); T.eq("no permission: refused and where to give it", BodyLinkRule.W_H10_PERM, why(n, "refused")); T.eq("not started", "[]", belts(n));
        // belt_on / belt_off
        n = app(false, "", at(10, 0)); run(n, "0:tapnow 1:belton 1000:accs=3 60000:start 61000:accs=2 70000:stop 80000:end"); T.eq("belt_on before START: ours", "[1 on, 70000 off]", belts(n));
        n = app(false, "", at(10, 0)); run(n, "0:tapnow 1:belton 2:end 300000:end"); T.ok("belt_on and the page dies: off after 2 min: " + belts(n), belts(n).matches("\\[1 on, 12\\d{4} off\\]"));
        n = app(false, "", at(10, 0)); run(n, "0:tapnow 1:belton 5000:beltoff 9000:end"); T.eq("belt_off", "[1 on, 5000 off]", belts(n)); n = app(false, "", at(10, 0)); run(n, "0:h10=1 1:tapnow 2:belton 5000:beltoff 9000:end"); T.eq("belt_off never stops his", "[0 on]", belts(n));
        n = app(false, "", at(10, 0)); run(n, "0:start 5000:stop 9000:belton 12000:end"); T.eq("a belt_on that comes after the end starts nothing", "[0 on, 5000 off]", belts(n));
        n = app(false, "", at(10, 0)); run(n, "0:wear=A 1:start 1000:belton 2000:accs=3 9000:stop 12000:end"); T.eq("belt_on inside a session without it", "[1000 on, 9000 off]", belts(n)); T.eq("passed on", 3, grep(cast(n), " H ACC ").size());
        n = app(false, "b", at(10, 0)); run(n, "0:tapnow 1:belton 2:beltoff 3:start 5000:stop 9000:end"); T.eq("copy B never touches the belt", "[]", belts(n));
        n = app(false, "h", at(10, 0)); run(n, "0:h10=1 1:tapnow 2:belton 3:beltoff 4:start 9000:end"); T.ok("copy H: no answer, its belt untouched", belts(n).equals("[0 on]") && cast(n).isEmpty());
        // a reading that switches the belt on and off by itself, against 0.151.1 where nothing changes, then beside a session
        for (String s : new String[] { "0:withreading 1:rbegin 5000:tap 70000:tap 76000:rend 90000:end", "0:withreading 1:h10=1 2:rbegin 5000:tap 70000:tap 76000:rend 90000:end", "0:rbegin 9000:rend 10000:end" }) T.eq("a reading alone [" + s + "]", s.contains("h10=1") ? "[1 on]" : s.contains("with") ? "[1 on, 76000 off]" : "[]", belts(go(s)));
        n = go("0:withreading 1:start 1000:accs=10 20000:rbegin 25000:tap 89000:keepecg 90000:tap 96000:rend 100000:end"); T.eq("a reading in a session: our belt stays on through it", "[1 on]", belts(n)); run(n, "160000:end"); T.eq("and goes off after it", 2, list(n, "belt").size());
        n = go("0:start 1000:accs=10 20000:keepecg 21000:stop 40000:end"); T.eq("STOP while the reading page counts down: the belt stays", "[0 on]", belts(n)); run(n, "80000:end"); T.eq("then off", 2, list(n, "belt").size());
        n = go("0:withreading 1:rbegin 5000:tap 70000:tap 71000:start 72000:accs=3 76000:rend 77000:accs=10 90000:accs=5 100000:stop 110000:end"); T.ok("a session on a reading's belt: the reading switches its own off, the session its own on: " + belts(n), belts(n).matches("\\[1 on, 76000 off, [78]\\d{4} on, 100000 off\\]"));
        n = go("0:withreading 1:rbegin 5000:tap 70000:tap 71000:hand 73000:h10=1 76000:rend 90000:end"); T.eq("a recording he starts before the reading's own stop: not stopped by it", "[1 on, 71000 off, 73000 on]", belts(n));
        // a lead run (H10AUTO)
        n = go("0:withreading 1:arm=30000 100:ecg=30 31000:still=1 31001:ecg=58 90000:still=0 130000:end"); T.ok("a lead run alone: on when armed, off 20 s after the last strap: " + belts(n), belts(n).matches("\\[1 on, 1[01]\\d{4} off\\]"));
        n = go("0:withreading 1:start 1000:accs=10 20000:arm=30000 20001:lead=1 50000:lead=0 51000:still=1 110000:still=0 111000:end"); T.eq("a lead run in a session: our belt stays for it", "[1 on]", belts(n)); run(n, "150000:end"); T.eq("off after it", 2, list(n, "belt").size());
        n = go("0:withreading 1:arm=30000 100:ecg=30 31000:still=1 31001:ecg=58 90000:still=0 95000:start 96000:accs=40 140000:stop 170000:end"); T.ok("a session on a lead run's belt: each its own: " + belts(n), belts(n).matches("\\[1 on, 1[01]\\d{4} off, 11\\d{4} on, 1[45]\\d{4} off\\]"));
        String dl = T.text(SRC + "DayLogActivity.java"); int st = dl.indexOf("public static synchronized void start(Context c, boolean record) {"), gu = dl.indexOf("if (wanted) return;", st), no = dl.indexOf("starts++; startMs = System.currentTimeMillis();", st); T.ok("the START is counted once, after the 'already on' check", gu > st && no > gu && no < dl.indexOf("openLog();", st) && dl.indexOf("starts++") == dl.lastIndexOf("starts++"));
    }
    static App go(String s) throws Exception { App n = app(false, "", at(10, 0)); run(n, s); return n; }

    static String l(boolean w, boolean rec, long age, boolean paused, long ran, int hr, String st, boolean known, boolean miss, boolean asked, String body) { H10RowRule.Line x = H10RowRule.line(w, rec, age, paused, ran, hr, st, known, miss, asked, body); return x.text + "|" + x.button + "|" + x.look; }
    static void row() throws Exception {
        T.eq("never used", "Not used yet|START|0", l(false, true, -1, false, 0, 0, "idle", false, false, false, "")); T.eq("off", "Off|START|1", l(false, true, -1, false, 0, 0, "stopped", true, false, false, "")); T.eq("no permission", "Off. Needs Android's permission|START|1", l(false, true, -1, false, 0, 0, "", true, true, false, ""));
        T.eq("asked", "Allow it when Android asks. It then starts by itself.|START|3", l(false, true, -1, false, 0, 0, "", true, true, true, "")); T.eq("not found", "H10 not found. Wet it.|START|3", l(false, true, -1, false, 0, 0, "STOPPED: H10 not found. Wet it.\nH10 memory: x", true, false, false, "")); T.eq("closing", "Stopping, saving the files|START|1", l(false, true, -1, false, 0, 0, "stopping", true, false, false, ""));
        T.eq("looking, an old rate is not shown", "Looking for it. Put it on, wet the pads.|STOP|3", l(true, true, -1, false, 5000, 64, "", true, false, false, "")); T.eq("recording", "Recording, on for 12 min, heart rate 64|STOP|2", l(true, true, 300, false, 720000, 64, "", true, false, false, "")); T.eq("silent: no heart rate", "No data for 9 s. Trying again|STOP|3", l(true, true, 9000, false, 720000, 64, "", true, false, false, ""));
        T.eq("preview", "Preview only, nothing is saved, heart rate 64|RECORD|1", l(true, false, 300, false, 1000, 64, "", true, false, false, "")); T.eq("only during readings", "On, beats only, heart rate 64. ECG is kept only during readings|STOP|2", l(true, true, 300, true, 1000, 64, "", true, false, false, "")); T.eq("ours", "On for the live body, stops with it, heart rate 64|KEEP ON|2", l(true, true, 300, false, 1000, 64, "", true, false, false, "live body"));
        T.ok("a long recording asks before STOP", H10RowRule.asks(600000L) && !H10RowRule.asks(599999L)); T.eq("its words", "It has been on for 3 h 20 min. What it recorded is kept.", H10RowRule.ask(12000000L));
        String h = T.text(SRC + "HealthActivity.java"); int c = 0; for (int i = h.indexOf("H10Row.build(this)"); i >= 0; i = h.indexOf("H10Row.build(this)", i + 1)) c++; T.eq("the row: Today without records, Today, ECG tab", 3, c); { int rg = h.indexOf("col.addView(rings, "), be = h.indexOf("H10Row.build(this)", h.indexOf("private View todayTab()")), up = h.indexOf("if (!loadedOnce) {", h.indexOf("private View todayTab()")), em = h.indexOf("d.day.newestTs == 0) {", up), be2 = h.indexOf("H10Row.build(this)", be + 1), br = h.indexOf("BodyRecRow.build(this)", be2); T.ok("0.153.1: the rings first, the belt and the recording under them, neither while the records are read", up > 0 && em > up && be > em && rg > be && be2 > rg && br > be2 && h.lastIndexOf("BodyRecRow.build(this)") == br && br < h.indexOf("col.addView(syncStrip(day)")); } String t = NoDeleteGuardTest.codeOf(T.text(SRC + "H10Row.java")); T.ok("no Bluetooth call of its own", !t.contains("BluetoothGatt") && !t.contains("PolarH10.start(") && !t.contains("PolarH10.stop(") && !t.contains("writeCp"));      // 0.153.1 ORDER
        for (String f : new String[] { "HrvScreen", "NightHrvCheck", "Rockport", "BodyLinkRule", "LeadSheet", "NewLookActivity" }) { String y = T.text(SRC + f + ".java"); T.ok(f + ": the new place is named", y.contains("beside Chest belt (H10) on Today") || y.contains("Today > Chest belt (H10) > START")); }
    }

    // ================================================================== Record my movements
    /** The three copies on one phone: what one sends to another arrives within the same second; every app has its own straps, clock and preferences. */
    static final class Phone {
        final App[] a = new App[3]; final long t0; long t; final boolean[] dead = new boolean[3]; static final String[] C = { "", "b", "c" };
        Phone(long start) throws Exception { t0 = start; for (int i = 0; i < 3; i++) a[i] = app(false, C[i], start); }
        Object do_(int i, String m, Object... x) throws Exception { for (java.lang.reflect.Method f : a[i].rig.getMethods()) if (f.getName().equals(m) && f.getParameterCount() == x.length) { Object o = f.invoke(null, x); carry(); return o; } throw new IllegalStateException(m); }
        @SuppressWarnings("unchecked") void carry() throws Exception {
            for (boolean more = true; more; ) { more = false; for (int i = 0; i < 3; i++) if (!dead[i]) for (Object[] o : (List<Object[]>) a[i].rig.getMethod("post").invoke(null)) { more = true; T.ok("only with the permission", "com.noop.mgecg.permission.LEAD_LINK".equals(o[3])); for (int j = 0; j < 3; j++) if (a[j].pkg.equals(o[0]) && !dead[j]) a[j].rig.getMethod("take", String.class, Map.class).invoke(null, o[1], o[2]); } } }
        void to(long ms) throws Exception { while (t < ms) { t = Math.min(ms, t + 1000); for (int i = 0; i < 3; i++) if (!dead[i]) a[i].rig.getMethod("live", long.class).invoke(null, t); carry(); } }
        void at(int i, String act) throws Exception { a[i].rig.getMethod("run", String.class).invoke(null, t + ":" + act); carry(); }
        /** Killed and started again: memory gone, preferences and the strap as they were. */
        @SuppressWarnings("unchecked") void kill(int i) throws Exception { Map<String, Object> k = (Map<String, Object>) a[i].rig.getMethod("keep").invoke(null); a[i] = app(false, C[i], t0); a[i].rig.getMethod("live", long.class).invoke(null, 0L); java.lang.reflect.Field c = a[i].cl.loadClass("android.os.Handler").getField("clock"); c.setLong(null, t0 + t); a[i].rig.getMethod("again", Map.class).invoke(null, k); carry(); }
        String text() throws Exception { return (String) do_(0, "recText"); } String straps() throws Exception { return call(a[0], "strap") + "/" + call(a[1], "strap") + "/" + call(a[2], "strap"); }
    }
    static final String ON = "raw imu", M3 = ON + "/" + ON + "/" + ON;

    static BodyRecRule.Dev d(String s, String w) { return new BodyRecRule.Dev(s, w, 0L); }
    static void recRules() {
        java.util.TimeZone z = java.util.TimeZone.getDefault(); long n = at(10, 0);
        T.eq("2 h at 10:00", n + 7200000L, BodyRecRule.until(n, 120, z)); T.eq("2 h at 22:10: 23:00", at(23, 0), BodyRecRule.until(at(22, 10), 120, z)); T.eq("50 min left: a 60 min capture", 60, BodyRecRule.length(3000000L)); T.eq("30 min", 30, BodyRecRule.length(1800000L)); T.eq("2 h", 120, BodyRecRule.length(7200000L));
        Map<String, String> w = new TreeMap<>(); T.eq("first time: the three straps, no belt", "ABC", BodyRecRule.preselect("", w, false)); T.eq("remembered with the belt, but it is off now", "AB", BodyRecRule.preselect("ABH", w, false)); T.eq("the belt is on now", "AH", BodyRecRule.preselect("A", w, true));
        w.put("A", "worn"); w.put("B", "off"); w.put("C", "on"); T.eq("worn now: ticked; not connected: not; connected only: as last time", "AC", BodyRecRule.preselect("ABC", w, false)); T.eq("... not worn last time", "A", BodyRecRule.preselect("AB", w, false)); T.eq("junk", "ACH", BodyRecRule.clean("xHCAA"));
        Map<String, BodyRecRule.Dev> m = new TreeMap<>(); for (String l : new String[] { "A", "B", "C", "H" }) m.put(l, d("recording", "")); long u = n + 72 * 60000L;
        T.eq("all four", "Recording: A, B, C and the belt, 1 h 12 min left", BodyRecRule.text("ABCH", m, n, u)); T.eq("one", "Recording: A, 30 min left", BodyRecRule.text("A", m, n, n + 1800000L)); T.eq("nothing to try again", "", BodyRecRule.retry("ABCH", m, n));
        m.put("B", new BodyRecRule.Dev("", "", n - 8000L)); T.eq("no answer: named once, the rest records", "Recording: A and C, 2 h left\nB does not answer.", BodyRecRule.text("ABC", m, n, n + 7200000L)); T.eq("its button", "B", BodyRecRule.retry("ABC", m, n)); m.put("B", new BodyRecRule.Dev("", "", n - 7000L)); T.eq("still time to answer", "Recording: A and C, 2 h left", BodyRecRule.text("ABC", m, n, n + 7200000L));
        m.put("H", d("ready", "")); T.eq("looking for the belt", "Recording: A, 5 min left\nLooking for the belt. Put it on, wet the pads.", BodyRecRule.text("AH", m, n, n + 300000L)); m.put("A", d("paused", "")); T.eq("a reading", "Recording: A, 5 min left\nA waits for the ECG reading, then goes on.", BodyRecRule.text("A", m, n, n + 300000L));
        m.put("A", d("no_strap", "The strap is not connected.")); T.eq("none", "Nothing records\nA: The strap is not connected.", BodyRecRule.text("A", m, n, n + 300000L));
        for (String t : new String[] { BodyRecRule.IDLE, BodyRecRule.W_NEAR, BodyRecRule.W_REC, BodyRecRule.COST, BodyRecRule.RULES }) T.ok("no long dash: " + t, t.indexOf('\u2014') < 0 && t.indexOf('\u2013') < 0);
    }

    static void marks() throws Exception {
        long n = at(14, 0); File d = Files.createTempDirectory("marks").toFile(); dirs.add(d);
        String l = BodyMarks.line(n, n - 300000L, "Door", BodyMarks.ONCE, 0L, 5, "AC"); T.ok("the line " + l, l.startsWith("{\"id\":" + n + ",\"t\":" + (n - 300000L) + ",\"time\":\"2026-12-24 13:55:00\",\"name\":\"Door\",\"kind\":\"once\",\"ago_min\":5,\"rec\":\"AC\"}"));
        T.eq("typed text cannot break the line", "a b c", BodyMarks.clean(" a\"b\\c\n")); T.eq("60 letters at most", 60, BodyMarks.clean(new String(new char[90]).replace('\0', 'x')).length());
        T.ok("saved", BodyMarks.add(d, n, l)); try (java.io.FileOutputStream o = new java.io.FileOutputStream(BodyMarks.file(d, n), true)) { o.write("{\"id\":1,\"t".getBytes("UTF-8")); }
        BodyMarks.add(d, n, BodyMarks.line(n + 1, n, "Walk outside", BodyMarks.START, 0L, 0, "ABC")); List<BodyMarks.Mark> m = BodyMarks.standing(BodyMarks.read(d, n)); T.eq("a cut line takes no other with it", 2, m.size()); T.eq("open", "Walk outside", BodyMarks.open(m).name);
        BodyMarks.add(d, n, BodyMarks.line(n + 2, n, "Walk outside", BodyMarks.END, n + 1, 0, "")); m = BodyMarks.standing(BodyMarks.read(d, n)); T.ok("ended", BodyMarks.open(m) == null); BodyMarks.add(d, n, BodyMarks.line(n + 3, n, "Walk outside", BodyMarks.UNDO, n + 2, 0, "")); m = BodyMarks.standing(BodyMarks.read(d, n)); T.ok("the end taken back: open again", m.size() == 2 && BodyMarks.open(m).id == n + 1);
        T.eq("yesterday's walk can still be ended", "Walk outside", BodyMarks.open(BodyMarks.standing(BodyMarks.read(d, n + 40000000L))).name); T.eq("the export's files", 1, BodyMarks.files(d, n / 1000L - 86400L).size()); T.eq("not older days", 0, BodyMarks.files(d, n / 1000L + 86400L).size());
        java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream(); ExportSink s = new ExportSink("MG_x", bo, null, 6); BodyTests.put(s, BodyMarks.file(d, n)); s.finish("i.txt", "index"); boolean in = false; java.util.zip.ZipInputStream zi = new java.util.zip.ZipInputStream(new java.io.ByteArrayInputStream(bo.toByteArray())); for (java.util.zip.ZipEntry e; (e = zi.getNextEntry()) != null; ) in |= e.getName().endsWith("body_marks_20261224.jsonl"); T.ok("in the export", in); T.ok("described", !ExportCatalog.what("body_marks_20261224.jsonl").isEmpty());
        T.ok("the export calls it, and the key lines take CAPTURE_", T.text(SRC + "SummaryExport.java").contains("BodyMarks.export(app, sink, since);") && T.text(SRC + "BodyRec.java").contains("MainActivity.appLog(\"CAPTURE_MARK \" + l)") && T.text(SRC + "SummaryExport.java").contains("\"CAPTURE_\","));
        T.eq("Export everything: the long capture's live files and the pulled history", "live raw", ExportAll.familyOf("live_imu_1798030584.bin") + " " + ExportAll.familyOf("historical_bin_1798030584.bin"));
    }

    static void rec() throws Exception {
        for (String w : new String[] { "A", "AB", "ABC", "BC", "C" }) {
            Phone p = new Phone(at(10, 0)); p.do_(0, "recStart", w, 30); p.to(5000); String want = (w.contains("A") ? ON : "") + "/" + (w.contains("B") ? ON : "") + "/" + (w.contains("C") ? ON : ""); T.eq(w + ": they record, the others are left alone", want, p.straps()); T.eq(w + ": the row", "Recording: " + BodyRecRule.names(w) + ", 30 min left|", p.text());
            for (int i = 0; i < 3; i++) if (!w.contains("ABC".substring(i, i + 1))) T.ok(w + ": not a command to the others", list(p.a[i], "sent").isEmpty()); for (int i = 0; i < 3; i++) T.ok("no frames are sent on", cast(p.a[i]).isEmpty());
            p.to(600000); p.do_(0, "recStop"); p.to(610000); T.eq(w + ": STOP", "//", p.straps()); T.eq("off", "off", p.text());
        }
        // the same bytes as the timed capture of Settings
        Phone p = new Phone(at(10, 0)); App o = app(true, "", at(10, 0)); p.do_(0, "recStart", "A", 60); p.to(3700000); run(o, "0:cap=60 3700000:end"); T.eq("a whole hour: byte for byte the timed capture", ops(o), ops(p.a[0])); T.eq("ended by itself", "//", p.straps()); T.eq("off", "off", p.text());
        // one that does not answer, one not connected, one not installed
        p = new Phone(at(10, 0)); p.dead[1] = true; p.do_(0, "recStart", "ABC", 60); p.to(9000); T.eq("B does not answer: named once, the rest record", "Recording: A and C, 1 h left\nB does not answer.|B", p.text()); p.dead[1] = false; p.a[1].rig.getMethod("live", long.class).invoke(null, p.t); p.do_(0, "recRetry", "B"); p.to(20000); T.eq("Try B again", "Recording: A, B and C, 1 h left|", p.text()); T.eq("all on", M3, p.straps());
        p.do_(0, "recStop"); p.to(30000); T.eq("all off", "//", p.straps());
        p = new Phone(at(10, 0)); p.at(1, "drop"); p.do_(0, "gone", "com.noop.mgecg.c"); p.do_(0, "recStart", "ABC", 30); p.to(5000); T.eq("not connected, not installed", "Recording: A, 30 min left\nB: The strap is not connected.\nC: " + BodyRecRule.W_NOT_HERE + "|B", p.text());
        // another set while it runs
        p = new Phone(at(10, 0)); p.do_(0, "recStart", "AB", 120); p.to(600000); p.do_(0, "recStart", "BC", 30); p.to(620000); T.eq("A off, C on, B goes on", "/" + ON + "/" + ON, p.straps()); T.ok("the end stays: " + p.text(), p.text().startsWith("Recording: B and C, 1 h 50 min left")); T.eq("B: only its own 590 s chain, never a stop", "[51, 6a, 51, 51, 6a]", ops(p.a[1])); p.to(7215000); T.eq("both end together at the agreed time", "//", p.straps());
        // two in a row
        p = new Phone(at(10, 0)); p.do_(0, "recStart", "ABC", 30); p.to(60000); p.do_(0, "recStop"); p.to(61000); p.do_(0, "recStart", "ABC", 30); p.to(75000); T.eq("STOP and START at once: the second one runs", M3, p.straps()); T.eq("the row", "Recording: A, B and C, 30 min left|", p.text());
        // killed in the middle
        p = new Phone(at(10, 0)); p.do_(0, "recStart", "ABC", 60); p.to(600000); p.kill(1); p.to(640000); p.do_(0, "recAsk"); T.eq("B's app killed: its capture goes on", M3, p.straps()); T.ok("and the row knows: " + p.text(), p.text().startsWith("Recording: A, B and C, 50 min left|")); p.kill(0); p.to(700000); T.ok("A's app killed: the plan is still there: " + p.text(), p.text().startsWith("Recording: A, B and C, 49 min left|")); p.to(3620000); T.eq("the end came all the same", "//", p.straps()); T.eq("off", "off", p.text());
        p = new Phone(at(10, 0)); p.do_(0, "recStart", "AB", 120); p.to(60000); p.do_(0, "recStart", "ABC", 120); p.to(100000); p.kill(2); p.to(7190000); p.kill(2); p.dead[0] = true; p.to(7300000); p.do_(2, "alarm"); p.to(7310000); T.eq("killed just before the end: the logger alarm ends it", "", call(p.a[2], "strap"));
        // by hand in Settings; his own capture
        p = new Phone(at(10, 0)); p.at(1, "cap=60"); p.to(5000); p.do_(0, "recStart", "B", 30); p.to(20000); T.ok("a capture he started himself is used", p.text().startsWith("Recording: B, 30 min left")); p.do_(0, "recStop"); p.to(40000); T.eq("and not stopped", "/" + ON + "/", p.straps());
        p = new Phone(at(10, 0)); p.do_(0, "recStart", "B", 30); p.to(60000); p.at(1, "capstop"); p.to(80000); p.do_(0, "recAsk"); T.eq("stopped in Settings: said", "Nothing records\nB: " + BodyRecRule.W_ELSE + "|B", p.text());
        // refusals: a pull, a reading, the logger off
        p = new Phone(at(10, 0)); p.at(1, "pull=1"); p.at(2, "tap"); p.at(0, "logger=0"); p.do_(0, "recStart", "ABC", 30); p.to(3000); T.eq("each says its own reason", "Nothing records\nA: " + RawCapture.refusalText(RawCapture.LOGGER_OFF) + "\nB: " + RawCapture.refusalText(RawCapture.PULLING) + "\nC: " + RawCapture.refusalText(RawCapture.READING) + "|A", p.text());
        // an ECG reading in the middle: exactly as with the timed capture
        p = new Phone(at(10, 0)); o = app(true, "b", at(10, 0)); p.do_(0, "recStart", "B", 60); p.to(100000); p.at(1, "tap"); p.to(200000); p.do_(0, "recAsk"); T.ok("the row: " + p.text(), p.text().contains("B waits for the ECG reading")); p.at(1, "tap"); p.to(300000); run(o, "0:cap=60 100000:tap 200000:tap 300000:end"); T.eq("a reading in the middle: the same commands at the same times", list(o, "sent"), list(p.a[1], "sent")); p.do_(0, "recAsk"); T.ok("it goes on after it: " + p.text(), p.text().startsWith("Recording: B, 55 min left|"));
        // a live session in the middle
        p = new Phone(at(10, 0)); p.do_(0, "recStart", "AB", 60); p.to(60000); int c = list(p.a[1], "sent").size(); p.at(1, "start"); p.to(65000); T.ok("the live body uses the running capture", grep(cast(p.a[1]), " B R21 ").size() >= 4 && list(p.a[1], "sent").size() == c); p.at(1, "stop"); p.to(80000); T.eq("and does not stop it", ON + "/" + ON + "/", p.straps());
        p.to(3590000); p.at(1, "start"); p.to(3610000); T.eq("the recording ends while the live body is on", ON.isEmpty(), !((String) call(p.a[1], "strap")).isEmpty() && !(Boolean) call(p.a[1], "on"));
        p = new Phone(at(10, 0)); p.at(1, "start"); p.to(20000); p.do_(0, "recStart", "B", 60); p.to(45000); T.ok("a recording while a live page was left open: its 30 minutes end, the hour starts: " + p.text(), p.text().startsWith("Recording: B, 1 h left|") && p.straps().equals("/" + ON + "/") && !(Boolean) call(p.a[1], "on"));
        // old messages
        p = new Phone(at(10, 0)); p.do_(0, "recStart", "B", 30); p.to(5000); Map<String, Object> m = new TreeMap<>(); m.put("op", "rec"); m.put("session", at(10, 0) - 90000L); m.put("min", 30); m.put("wear", "C"); p.a[2].rig.getMethod("take", String.class, Map.class).invoke(null, "com.noop.mgecg.action.BODY_CTRL", m); p.carry(); p.to(9000); T.eq("a start that comes 90 s late starts nothing", "/" + ON + "/", p.straps());
        App h = app(false, "h", at(10, 0)); m.put("session", at(10, 0)); h.rig.getMethod("take", String.class, Map.class).invoke(null, "com.noop.mgecg.action.BODY_CTRL", m); run(h, "5000:end"); T.ok("copy H: nothing", list(h, "sent").isEmpty());
        p = new Phone(at(10, 0)); p.a[1].rig.getField("worn").set(null, false); p.at(2, "drop"); p.to(3000); p.do_(0, "recAsk"); T.eq("worn, connected, not connected", "{A=worn, B=on, C=off}", p.do_(0, "wrists"));
        T.eq("first time without wear in START: no belt", "ABC", BodyRecRule.FIRST);
    }

    static void recBelt() throws Exception {
        Phone p = new Phone(at(10, 0)); p.do_(0, "recStart", "ABH", 30); p.to(20000); T.eq("with the belt", "Recording: A, B and the belt, 30 min left|", p.text()); p.do_(0, "recStop"); p.to(30000); T.eq("switched on by it, off with it", "[0 on, 20000 off]", belts(p.a[0]));
        p = new Phone(at(10, 0)); p.at(0, "h10=1"); p.do_(0, "recStart", "AH", 30); p.to(1900000); T.eq("his own belt stays on", "[0 on]", belts(p.a[0])); p = new Phone(at(10, 0)); p.do_(0, "recStart", "A", 30); p.to(5000); T.eq("not chosen: not touched", "[]", belts(p.a[0]));
        p.do_(0, "recStart", "AH", 30); p.to(20000); p.do_(0, "recStart", "A", 30); p.to(30000); T.eq("put on and taken off in the middle", "[5000 on, 20000 off]", belts(p.a[0])); T.eq("A goes on", ON + "//", p.straps());
        p = new Phone(at(10, 0)); p.do_(0, "recStart", "AH", 30); p.to(20000); p.at(0, "hand"); p.to(90000); T.eq("he stops the belt himself: it stays off", "[0 on, 20000 off]", belts(p.a[0])); T.ok("said, with a way back: " + p.text(), p.text().endsWith("|H")); p.do_(0, "recRetry", "H"); p.to(100000); T.eq("again", 3, list(p.a[0], "belt").size());
        p = new Phone(at(10, 0)); p.do_(0, "recStart", "AH", 60); p.to(60000); p.at(0, "start"); p.to(65000); p.at(0, "stop"); p.to(80000); T.eq("a live session in between does not stop the recording's belt", "[0 on]", belts(p.a[0]));
        p = new Phone(at(10, 0)); p.at(0, "start"); p.to(20000); p.do_(0, "recStart", "AH", 60); p.to(60000); T.eq("the live body's belt is taken over, not switched off and on", "[0 on]", belts(p.a[0])); p.do_(0, "recStop"); p.to(70000); T.eq("then off with the recording", 2, list(p.a[0], "belt").size());
        p = new Phone(at(10, 0)); p.do_(0, "recStart", "AH", 60); p.to(60000); p.kill(0); p.to(100000); p.do_(0, "alarm"); p.to(110000); T.eq("the app was killed: the belt it had switched on is on again", "[100000 on]", belts(p.a[0]).replaceAll("\\[1\\d{5} on\\]", "[100000 on]"));
        p = new Phone(at(10, 0)); p.at(0, "h10=1"); p.do_(0, "recStart", "AH", 60); p.to(60000); p.kill(0); p.to(100000); p.do_(0, "alarm"); p.to(110000); T.eq("his own belt is not", "[]", belts(p.a[0]));
        p = new Phone(at(10, 0)); p.do_(0, "recStart", "AH", 30); p.to(1790000); p.at(0, "keepecg"); p.to(1810000); T.eq("a reading page is open at the end: the belt stays for it", "[0 on]", belts(p.a[0])); p.to(1900000); T.eq("and goes off after", 2, list(p.a[0], "belt").size());
        p = new Phone(at(10, 0)); p.at(0, "perm=0"); p.do_(0, "recStart", "AH", 30); p.to(5000); T.eq("no permission: the strap records anyway", "Recording: A, 30 min left\nThe belt: " + BodyLinkRule.W_H10_PERM + "|H", p.text());
    }

    static void recNight() throws Exception {
        Phone p = new Phone(at(22, 10)); p.do_(0, "recStart", "ABC", 120); p.to(5000); T.eq("2 h at 22:10: until 23:00", "Recording: A, B and C, 50 min left|", p.text()); p.to(2999000); T.eq("on until then", M3, p.straps()); p.to(3010000); T.eq("off at 23:00 although the capture asked for 60 min", "//", p.straps()); T.eq("off", "off", p.text());
        p = new Phone(at(22, 57)); p.do_(0, "recStart", "A", 30); p.to(5000); T.eq("3 minutes before 23:00: not started", "Nothing records\nA: " + BodyRecRule.W_NEAR + "|A", p.text()); T.ok("no command", list(p.a[0], "sent").isEmpty());
        p = new Phone(at(3, 0)); Map<String, Object> m = new TreeMap<>(); m.put("op", "rec"); m.put("session", at(3, 0)); m.put("min", 30); m.put("wear", "B"); p.a[1].rig.getMethod("take", String.class, Map.class).invoke(null, "com.noop.mgecg.action.BODY_CTRL", m); T.ok("at 03:00 a copy refuses by itself", list(p.a[1], "sent").isEmpty());
    }

    /** The frame path when things go wrong: it never throws, never queues without end, and the capture's own file is whole. */
    static void hard() throws Exception {
        App n = app(false, "b", at(10, 0)), o = app(true, "b", at(10, 0)); run(n, "0:start 500:throw=1 1000:frames=10 12000:throw=0 12100:frames=3 16000:end"); run(o, "0:cap=30 1000:frames=10 12100:frames=3 16000:end"); T.eq("the broadcast throws: the files are whole", files(o), files(n)); T.eq("and the next frames arrive", 3, grep(cast(n), " R21 ").size());
        n = app(false, "b", at(10, 0)); run(n, "0:start 500:slow=1 1000:frames=25 26100:beat 26200:frames=3 30000:slow=0 30001:end"); T.eq("the sending thread is stuck: at most 20 wait, the rest is dropped", 20, grep(cast(n), " R21 ").size()); run(n, "31000:frames=2 34000:stop"); T.eq("then it goes on", 22, grep(cast(n), " R21 ").size()); T.ok("counted in the end line", grep(list(n, "log"), "BODY_LINK end .* sent=22 dropped=8 ").size() == 1);
    }

    static void cost() throws Exception {
        App n = app(false, "b", at(10, 0)); double off = ((double[]) n.rig.getMethod("cost", int.class).invoke(null, 5000000))[1]; run(n, "0:start"); double on = ((double[]) n.rig.getMethod("cost", int.class).invoke(null, 200000))[1];
        System.out.println(String.format(java.util.Locale.UK, "  cost a frame here: no session %.1f ns, session %.2f us (copy, queue and stand-in broadcast)", off, on / 1000.0)); T.ok("no session: under 0.2 us a frame", off < 200.0); T.ok("session: under 1 ms a frame", on < 1e6);
    }
}
