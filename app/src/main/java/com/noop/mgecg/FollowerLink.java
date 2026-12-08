package com.noop.mgecg;

// 0.108.0 merge (REVIEW_B): h10_with_reading is NOT synced (one H10 for all copies: only the copy that records it keeps the switch).

// FILE VERSION 0.113.0 (5 Dec 2026): a follower's pong (it reads the newest battery row of the day log) is built and sent on the daylog-bg thread, not in the receiver.
// FILE VERSION 0.108.0 (2 Dec 2026): NEW. Follower mode, stage 1: copy A (com.noop.mgecg) is the controller, copies B (.b) and C (.c) follow it.
// Over the private channel of 0.104.0 (explicit broadcasts to the other copy's LeadLinkReceiver, component set, FLAG_INCLUDE_STOPPED_PACKAGES, signature permission LeadLink.PERM, as LeadLink.send does)
// three new actions, each taken only here (receive() ignores every other action; LeadLink.receive and LabLink.receive ignore these):
//   FOLLOW_SYNC  A -> B, C: A's follow_sync state and, when on, its synced settings (KEYS: the labrador_ecg_control rows of Everyday, ECG readings, ECG graph, Research and tests) as text.
//   FOLLOW_PING  A -> B, C: "who is there", with A's follow_sync state.
//   FOLLOW_PONG  B, C -> A: version, strap link state, battery, the strap address' last two bytes, busy (reading / lead run), the hash of its synced settings and of any waiting sync.
// Nothing goes from a follower to A's settings: only A sends FOLLOW_SYNC, and A refuses one. A follower never applies a sync while a reading runs there, while a lead run holds its settings
// (lead_saved_ms) or is armed, or in the 15 s after one of those: the sync waits (follow_link: pend) and is applied when it is over (poll every 5 s, the next ping, the next start of the screen).
// Excluded on purpose: the strap lock (strap_lock file), position_tag, run_id, reading_tag, lead_saved_*, quiet_phone_state, the notification switches (today file), every per-strap or per-reading key.
// No BLE traffic, no reading and no data path is touched; the settings are written with the same keys and types the settings screen writes. NOT RUN ON A DEVICE.

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

final class FollowerLink {
    private FollowerLink() { }

    static final String ACTION_SYNC = "com.noop.mgecg.action.FOLLOW_SYNC";
    static final String ACTION_PING = "com.noop.mgecg.action.FOLLOW_PING";
    static final String ACTION_PONG = "com.noop.mgecg.action.FOLLOW_PONG";
    static final String CTL = "labrador_ecg_control";
    static final String K_FOLLOW = "follow_sync";                   // copy A only (labrador_ecg_control), default true
    static final String FL = "follow_link";                         // this class's own file: followers keep what A said and a waiting sync; A its "send when idle" flag
    static final int PROTO = 1, MAX_PAYLOAD = 4096;
    static final long POLL_MS = 5000L, SETTLE_MS = 15000L, PONG_WAIT_MS = 5000L, PING_EVERY_MS = 30000L, FIX_EVERY_MS = 60000L;

    static final String X_FROM = "from", X_PROTO = "proto", X_ON = "on", X_SET = "settings", X_HASH = "hash", X_WHY = "why", X_T_MS = "t_ms", X_PING = "ping",
            X_VER = "ver", X_LINK = "link", X_LEVEL = "level", X_BATT = "batt", X_BATT_AGE = "batt_age_s", X_TAIL = "tail", X_CHOSEN = "chosen", X_BUSY = "busy",
            X_PEND = "pend_hash", X_A_ON = "a_on", X_APPLIED_MS = "applied_ms";

    // ------------------------------------------------------------------ what is synced (built from the settings rows of HealthActivity.youTab, 0.107.0 groups)
    static final class Key {
        final String name; final char type; final String saved;      // type b boolean, i int, s String; saved = the lead_saved_* key that holds the user's own value while a lead run forces it
        Key(String n, char t, String s) { name = n; type = t; saved = s; }
    }
    static final Key[] KEYS = {
            // Everyday (n_morning and n_battery live in the "today" file: per copy, not synced)
            new Key("ecg_autostart", 'b', null), new Key("cuff_offer", 'b', null), new Key("ring_guard", 'b', null), new Key("quiet_phone", 'b', null),
            // ECG readings
            new Key("ecg_tail", 'b', "lead_saved_tail"), new Key("ecg_liveraw_mode", 'i', "lead_saved_liveraw"), new Key("ecg_autorestart", 'b', null), 
            // ECG graph
            new Key("graph_window", 'i', null), new Key("graph_sweep", 'b', null), new Key("graph_paper", 'b', null), new Key("pro_display", 's', null),
            new Key("ecg_quality_colours", 'b', null), new Key("ecg_clean_view", 'b', null), new Key("ecg_view500", 'b', "lead_saved_view500"), new Key("ecg_smooth500", 'i', null),
            // Research and tests (the RESEARCH fold's two read buttons are actions, not settings)
            new Key("ecg_packets_open", 'b', null), new Key("ecg_settle128", 'b', null), new Key("clock_subsec", 'b', null), new Key("write_reconstructed", 'b', null),
            new Key("imu_live_test", 'b', null), new Key("ecg_savefiltered", 'b', null), new Key("research_lab_s", 'b', null),
    };
    /** "Not set in A": the follower removes its own value, so both read the same default. */
    static final Object UNSET = new Object() { @Override public String toString() { return "-"; } };

    static Key key(String name) { if (name != null) for (Key k : KEYS) if (k.name.equals(name)) return k; return null; }
    /** True for a key copy A keeps the same in B and C. */
    static boolean synced(String name) { return key(name) != null; }

    // ------------------------------------------------------------------ the text form (pure: tested off the phone)
    /** The synced settings of a preferences map: "v1", then one line per key "name\tT\tvalue" (T b, i, s; "-" = not set; "x" = a stored type this build does not expect).
     *  forced = a lead run holds its own settings now: the user's values it kept (lead_saved_*) are sent instead. */
    static String encode(Map<String, ?> all, boolean forced) {
        StringBuilder sb = new StringBuilder("v1");
        for (Key k : KEYS) {
            Object v = all == null ? null : all.get(k.name);
            if (forced && all != null && k.saved != null && all.get(k.saved) != null) v = all.get(k.saved);
            sb.append('\n').append(k.name).append('\t');
            if (v == null) sb.append("-\t");
            else if (k.type == 'b' && v instanceof Boolean) sb.append("b\t").append(((Boolean) v) ? "1" : "0");
            else if (k.type == 'i' && v instanceof Integer) sb.append("i\t").append(((Integer) v).intValue());
            else if (k.type == 's' && v instanceof String && clean((String) v)) sb.append("s\t").append((String) v);
            else sb.append("x\t");
        }
        return sb.toString();
    }
    private static boolean clean(String s) { return s.length() <= 64 && s.indexOf('\t') < 0 && s.indexOf('\n') < 0 && s.indexOf('\r') < 0; }

    /** Reads the text form: name -> Boolean / Integer / String / UNSET, only known keys with their own type and a value in range. null = not this format. refused[0] counts the lines left out. Pure. */
    static Map<String, Object> decode(String s, int[] refused) {
        if (s == null || s.length() > MAX_PAYLOAD) return null;
        String[] lines = s.split("\n", -1);
        if (lines.length < 1 || !"v1".equals(lines[0])) return null;
        Map<String, Object> m = new LinkedHashMap<>();
        int bad = 0;
        for (int i = 1; i < lines.length; i++) {
            String[] f = lines[i].split("\t", -1);
            Key k = f.length == 3 ? key(f[0]) : null;
            Object v = k == null ? null : value(k, f[1], f[2]);
            if (v == null) { bad++; continue; }
            m.put(k.name, v);
        }
        if (refused != null && refused.length > 0) refused[0] = bad;
        return m;
    }
    private static Object value(Key k, String t, String v) {
        try {
            if ("-".equals(t)) return v.isEmpty() ? UNSET : null;
            if (t.length() != 1 || t.charAt(0) != k.type) return null;
            switch (k.type) {
                case 'b': return "1".equals(v) ? Boolean.TRUE : "0".equals(v) ? Boolean.FALSE : null;
                case 'i': {
                    int n = Integer.parseInt(v);
                    if ("ecg_liveraw_mode".equals(k.name) || "ecg_smooth500".equals(k.name)) return n >= 0 && n <= 2 ? n : null;
                    if ("graph_window".equals(k.name)) return n >= 1000 && n <= 60000 ? n : null;
                    return n;
                }
                case 's': {
                    if ("pro_display".equals(k.name)) return "0".equals(v) || "1".equals(v) ? v : null;
                    return clean(v) ? v : null;
                }
                default: return null;
            }
        } catch (RuntimeException e) { return null; }
    }
    /** Short, stable fingerprint of a text form (String.hashCode is fixed by the language). */
    static String hash(String payload) { return payload == null || payload.isEmpty() ? "" : Integer.toHexString(payload.hashCode()); }
    /** How many keys of a text form are set (not "-"). Pure. */
    static int setCount(Map<String, Object> m) { int n = 0; if (m != null) for (Object v : m.values()) if (v != UNSET) n++; return n; }

    // ------------------------------------------------------------------ state
    /** What a follower said in its last answer (copy A keeps one per letter; process memory only). Plain fields. */
    static final class Peer {
        String letter = "", ver = "", link = "", tail = "", busy = "", hash = "", pendHash = "";
        int level = -1, batt = -1, aOn = -1; long battAgeS = -1L, ping, tMs, rxMs, appliedMs; boolean chosen;
    }
    private static final Map<String, Peer> PEERS = new HashMap<>();
    private static final Map<String, Long> FIXED = new HashMap<>();
    private static volatile long lastPingMs, lastOpenMs, lastBusyMs;
    private static volatile String lastSentPay; private static volatile Boolean lastSentOn;
    private static volatile String lastDeferWhy = "";
    private static volatile boolean polling;
    private static volatile Context app;
    private static Handler handler;
    private static SharedPreferences.OnSharedPreferenceChangeListener lsn;      // strong reference: SharedPreferences keeps its listeners weakly
    /** Main thread: copy A's settings screen (the copies lines) or a follower's screen (settings applied) listens. */
    static volatile Runnable onChange;

    static Peer peer(String letter) { synchronized (PEERS) { return PEERS.get(letter); } }
    static long lastPing() { return lastPingMs; }

    private static Handler h() { if (handler == null) handler = new Handler(Looper.getMainLooper()); return handler; }
    private static SharedPreferences ctl(Context c) { return c.getSharedPreferences(CTL, Context.MODE_PRIVATE); }
    private static SharedPreferences fl(Context c) { return c.getSharedPreferences(FL, Context.MODE_PRIVATE); }
    private static String letter(Context c) { return LeadLink.letter(c); }
    static boolean isA(Context c) { return c != null && "A".equals(letter(c)); }
    private static boolean installed(Context c, String pkg) { try { c.getPackageManager().getPackageInfo(pkg, 0); return true; } catch (Throwable e) { return false; } }
    /** The versionName of an installed copy, null when it is not installed. */
    static String installedVersion(Context c, String pkg) {
        try { String v = c.getPackageManager().getPackageInfo(pkg, 0).versionName; return v == null ? "" : v; } catch (Throwable e) { return null; }
    }
    private static Intent to(String action, String pkg) { return new Intent(action).setComponent(new ComponentName(pkg, LeadLink.RECEIVER)).addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES); }
    private static void tell() { final Runnable r = onChange; if (r != null) try { h().post(r); } catch (Throwable ignored) { } }

    /** Copy A: the switch "Keep copies B and C on the same settings as this copy". */
    static boolean followOn(Context c) { try { return ctl(c).getBoolean(K_FOLLOW, true); } catch (Throwable e) { return true; } }
    /** This copy's synced settings as text (the user's own values while a lead run forces some). */
    static String current(Context c) { SharedPreferences p = ctl(c); return encode(p.getAll(), p.getLong(LeadRun.SAVED_MS, 0L) > 0L); }

    // ------------------------------------------------------------------ is a reading running here?
    private static java.lang.reflect.Field runF; private static boolean runFBad;
    /** The strap engine's own flag (MainActivity.ecgSessionRunning, read only; MainActivity has no getter for it). FALSE when no MainActivity lives in this process (no link, so no reading); null when it cannot be read. */
    static Boolean engineReading() {
        try {
            MainActivity m = MainActivity.instance != null ? MainActivity.instance : MainActivity.headless;
            if (m == null) return Boolean.FALSE;
            return MainActivity.readingRunning();      // 0.108.0 merge: the getter replaces the reflection
        } catch (Throwable e) { runFBad = true; return null; }
    }
    /** "" = settings may be written now; otherwise why not: lead_run (a lead run holds or is about to hold its settings), reading, just_ended (less than 15 s after one of those). */
    static String busyWhy(Context c) {
        long now = System.currentTimeMillis();
        String why = "";
        try {
            SharedPreferences p = ctl(c);
            if (p.getLong(LeadRun.SAVED_MS, 0L) > 0L || LeadRun.active() || LeadRun.armPending(now)) why = "lead_run";
            else {
                Boolean r = engineReading();
                if (r == null) r = p.getBoolean("ecg_session_guard", false) && MainActivity.linkRunning();      // fallback: the raw-save guard MainActivity sets at the start of a reading and clears at its stop
                if (r) why = "reading";
            }
        } catch (Throwable e) { why = "unknown"; }
        if (!why.isEmpty()) { lastBusyMs = now; return why; }
        long end = NewLookActivity.lastReadingEndMs;
        if ((lastBusyMs > 0L && now - lastBusyMs < SETTLE_MS) || (end > 0L && end <= now && now - end < SETTLE_MS)) return "just_ended";
        return "";
    }

    // ------------------------------------------------------------------ start (HealthActivity.onCreate / onResume)
    /** Copy A: listens for changes of its synced settings (for this process). A follower: applies a sync that waited. Never throws. */
    static void start(Context c) {
        try {
            if (c == null) return;
            app = c.getApplicationContext() != null ? c.getApplicationContext() : c;
            if (isA(app)) {
                if (lsn == null) {
                    lsn = new SharedPreferences.OnSharedPreferenceChangeListener() {
                        @Override public void onSharedPreferenceChanged(SharedPreferences p, String k) { try { if (k == null || K_FOLLOW.equals(k) || synced(k)) changed(); } catch (Throwable ignored) { } }
                    };
                    ctl(app).registerOnSharedPreferenceChangeListener(lsn);
                }
                if (fl(app).getBoolean("a_dirty", false)) poll();
            } else tryPending(app, "start");
        } catch (Throwable ignored) { }
    }

    // ------------------------------------------------------------------ copy A: sending
    private static final Runnable SEND_CHANGED = new Runnable() { @Override public void run() { trySend("change"); } };
    private static final Runnable POLL = new Runnable() {
        @Override public void run() {
            polling = false;
            final Context c = app;
            if (c == null) return;
            try { if (isA(c)) { if (fl(c).getBoolean("a_dirty", false)) trySend("after_busy"); } else tryPending(c, "after_busy"); } catch (Throwable ignored) { }
        }
    };
    private static void poll() { try { if (polling) return; polling = true; h().postDelayed(POLL, POLL_MS); } catch (Throwable ignored) { polling = false; } }

    /** A synced setting (or the switch) changed in copy A: send once the taps have settled. */
    static void changed() { try { h().removeCallbacks(SEND_CHANGED); h().postDelayed(SEND_CHANGED, 700L); } catch (Throwable ignored) { } }

    /** Copy A's settings screen opened: ask who is there and send the settings (once in 3 s at most). */
    static void settingsOpened(Context c) {
        try {
            if (c == null || !isA(c)) return;
            if (app == null) start(c);
            ping(c);
            long now = System.currentTimeMillis();
            if (now - lastOpenMs < 3000L) return;
            lastOpenMs = now;
            trySend("open");
        } catch (Throwable ignored) { }
    }
    /** While copy A's settings screen shows: ask again every 30 s so the copies lines stay current. */
    static void pingIfDue(Context c) { try { if (isA(c) && System.currentTimeMillis() - lastPingMs >= PING_EVERY_MS) ping(c); } catch (Throwable ignored) { } }

    /** Sends now when copy A is idle; while a reading or a lead run is on in A, marks it and sends when that is over. The off state always goes at once (it writes nothing). */
    private static void trySend(String why) {
        final Context c = app;
        if (c == null || !isA(c)) return;
        try {
            if (!followOn(c)) {
                if (!Boolean.FALSE.equals(lastSentOn) || "open".equals(why)) sendSync(c, null, why);
                fl(c).edit().remove("a_dirty").apply();
                return;
            }
            String b = busyWhy(c);
            if (!b.isEmpty()) {
                fl(c).edit().putBoolean("a_dirty", true).apply();
                if (!b.equals(lastDeferWhy)) LeadLink.log(c, "FOLLOW_SYNC_DEFERRED in=A why=" + b + " trigger=" + why);
                lastDeferWhy = b;
                poll();
                return;
            }
            lastDeferWhy = "";
            fl(c).edit().remove("a_dirty").apply();
            if (("change".equals(why) || "after_busy".equals(why)) && Boolean.TRUE.equals(lastSentOn) && current(c).equals(lastSentPay)) return;      // nothing the followers take has changed (e.g. a lead run put its settings back)
            sendSync(c, null, why);
            h().removeCallbacks(PING_SOON); h().postDelayed(PING_SOON, 1500L);      // the copies lines show "settings as A" without waiting 30 s
        } catch (Throwable e) { LeadLink.log(c, "FOLLOW_SYNC_SEND_FAILED " + e); }
    }
    private static final Runnable PING_SOON = new Runnable() { @Override public void run() { try { final Context c = app; if (c != null) ping(c); } catch (Throwable ignored) { } } };

    /** Copy A only: its follow_sync state and, when on, its synced settings, to every other installed copy (onlyPkg = one copy). Returns the letters ("B,C"). */
    static String sendSync(Context c, String onlyPkg, String why) {
        if (c == null || !isA(c)) return "";      // never from a follower
        StringBuilder to = new StringBuilder();
        try {
            boolean on = followOn(c);
            String pay = on ? current(c) : "", hs = hash(pay);
            long now = System.currentTimeMillis();
            String self = c.getPackageName();
            for (String pkg : TriGo.PKGS) {
                if (pkg.equals(self) || (onlyPkg != null && !onlyPkg.equals(pkg)) || !installed(c, pkg)) continue;
                try {
                    Intent it = to(ACTION_SYNC, pkg).putExtra(X_FROM, "A").putExtra(X_PROTO, PROTO).putExtra(X_ON, on).putExtra(X_T_MS, now).putExtra(X_WHY, why == null ? "" : why);
                    if (on) it.putExtra(X_SET, pay).putExtra(X_HASH, hs);
                    c.sendBroadcast(it, LeadLink.PERM);
                    if (to.length() > 0) to.append(',');
                    to.append(TriGo.suffix(pkg));
                } catch (Throwable e) { LeadLink.log(c, "FOLLOW_SYNC_SEND_FAILED to=" + TriGo.suffix(pkg) + " " + e); }
            }
            if (onlyPkg == null) { lastSentPay = pay; lastSentOn = on; }
            LeadLink.log(c, "FOLLOW_SYNC_SENT to=" + (to.length() == 0 ? "none" : to) + " on=" + (on ? 1 : 0) + (on ? " keys=" + KEYS.length + " hash=" + hs : "") + " why=" + why);
        } catch (Throwable e) { LeadLink.log(c, "FOLLOW_SYNC_SEND_FAILED " + e); }
        return to.toString();
    }

    /** Copy A only: asks every other installed copy for a FOLLOW_PONG. */
    static void ping(Context c) {
        if (c == null || !isA(c)) return;
        long now = System.currentTimeMillis();
        lastPingMs = now;
        boolean on = followOn(c);
        String self = c.getPackageName();
        for (String pkg : TriGo.PKGS) {
            if (pkg.equals(self) || !installed(c, pkg)) continue;
            try { c.sendBroadcast(to(ACTION_PING, pkg).putExtra(X_FROM, "A").putExtra(X_PROTO, PROTO).putExtra(X_PING, now).putExtra(X_ON, on), LeadLink.PERM); }
            catch (Throwable e) { LeadLink.log(c, "FOLLOW_PING_SEND_FAILED to=" + TriGo.suffix(pkg) + " " + e); }
        }
    }

    // ------------------------------------------------------------------ receiving (LeadLinkReceiver.onReceive -> here; every other action is not this class's)
    static void receive(Context c, Intent in) {
        if (c == null || in == null) return;
        String a = in.getAction();
        if (!ACTION_SYNC.equals(a) && !ACTION_PING.equals(a) && !ACTION_PONG.equals(a)) return;
        if (app == null) app = c.getApplicationContext() != null ? c.getApplicationContext() : c;
        try {
            if (ACTION_SYNC.equals(a)) receiveSync(c, in);
            else if (ACTION_PING.equals(a)) receivePing(c, in);
            else receivePong(c, in);
        } catch (Throwable e) { LeadLink.log(c, "FOLLOW_RX_FAILED action=" + a + " " + e); }
    }

    /** Follower: takes copy A's state and settings; applies them now or after the reading / lead run here. */
    private static void receiveSync(Context c, Intent in) {
        String from = in.getStringExtra(X_FROM);
        if (isA(c)) { LeadLink.log(c, "FOLLOW_SYNC_RX_REFUSED in=A from=" + from + " (copy A takes no settings)"); return; }
        if (!"A".equals(from)) { LeadLink.log(c, "FOLLOW_SYNC_RX_REFUSED from=" + from); return; }
        long now = System.currentTimeMillis();
        SharedPreferences f = fl(c);
        if (!in.getBooleanExtra(X_ON, false)) {
            boolean had = f.getString("pend", null) != null, was = f.getInt("a_on", -1) == 0;
            f.edit().putInt("a_on", 0).putLong("a_seen_ms", now).remove("pend").remove("pend_ms").remove("pend_hash").apply();
            LeadLink.log(c, "FOLLOW_SYNC_RX keys=0 from=A on=0" + (had ? " dropped_waiting=1" : "") + " (this copy keeps the settings it has)");
            if (!was || had) tell();
            return;
        }
        String pay = in.getStringExtra(X_SET);
        int[] bad = { 0 };
        Map<String, Object> m = decode(pay, bad);
        if (m == null) { LeadLink.log(c, "FOLLOW_SYNC_RX_REFUSED from=A malformed chars=" + (pay == null ? -1 : pay.length())); return; }
        boolean newState = f.getInt("a_on", -1) != 1;
        f.edit().putInt("a_on", 1).putLong("a_seen_ms", now).apply();
        String b = busyWhy(c);
        if (!b.isEmpty()) {
            f.edit().putString("pend", pay).putLong("pend_ms", now).putString("pend_hash", hash(pay)).apply();
            LeadLink.log(c, "FOLLOW_SYNC_RX keys=" + m.size() + " from=A on=1 applied=later why=" + b + " refused=" + bad[0] + " hash=" + hash(pay));
            poll();
            tell();
            return;
        }
        int ch = apply(c, m);
        f.edit().remove("pend").remove("pend_ms").remove("pend_hash").putLong("applied_ms", now).putInt("applied_n", m.size()).apply();
        LeadLink.log(c, "FOLLOW_SYNC_RX keys=" + m.size() + " from=A on=1 changed=" + ch + " refused=" + bad[0] + " applied=now hash=" + hash(pay) + " trigger=" + in.getStringExtra(X_WHY));
        if (ch > 0 || newState) tell();
    }

    /** Follower: applies a sync that waited, when nothing runs here any more. */
    static void tryPending(Context c, String why) {
        try {
            if (c == null || isA(c)) return;
            SharedPreferences f = fl(c);
            String pay = f.getString("pend", null);
            if (pay == null) return;
            if (f.getInt("a_on", -1) != 1) { f.edit().remove("pend").remove("pend_ms").remove("pend_hash").apply(); return; }
            if (!busyWhy(c).isEmpty()) { poll(); return; }
            int[] bad = { 0 };
            Map<String, Object> m = decode(pay, bad);
            long now = System.currentTimeMillis(), at = f.getLong("pend_ms", now);
            f.edit().remove("pend").remove("pend_ms").remove("pend_hash").apply();
            if (m == null) return;
            int ch = apply(c, m);
            f.edit().putLong("applied_ms", now).putInt("applied_n", m.size()).apply();
            LeadLink.log(c, "FOLLOW_SYNC_APPLIED keys=" + m.size() + " from=A changed=" + ch + " waited_s=" + Math.max(0L, (now - at) / 1000L) + " why=" + why);
            tell();
        } catch (Throwable e) { LeadLink.log(c, "FOLLOW_SYNC_APPLY_FAILED " + e); }
    }

    /** Writes the values with the keys and types the settings screen uses; UNSET removes this copy's own value. Returns how many changed. */
    private static int apply(Context c, Map<String, Object> m) {
        SharedPreferences p = ctl(c);
        Map<String, ?> all = p.getAll();
        SharedPreferences.Editor e = p.edit();
        int ch = 0;
        for (Map.Entry<String, Object> en : m.entrySet()) {
            String k = en.getKey(); Object v = en.getValue(), old = all.get(k);
            if (!synced(k)) continue;
            if (v == UNSET) { if (old != null) { e.remove(k); ch++; } continue; }
            if (v.equals(old)) continue;
            if (v instanceof Boolean) e.putBoolean(k, (Boolean) v);
            else if (v instanceof Integer) e.putInt(k, (Integer) v);
            else if (v instanceof String) e.putString(k, (String) v);
            else continue;
            ch++;
        }
        if (ch > 0) { e.apply(); statics(p); }
        return ch;
    }
    /** The in-memory copies the settings rows also set (the ECG page and MainActivity read them again from the preferences before every reading). */
    private static void statics(SharedPreferences p) {
        try {
            Live500View.windowMs = p.getInt("graph_window", 6000);
            Live500View.sweep = p.getBoolean("graph_sweep", false);
            Live500View.paper = p.getBoolean("graph_paper", false);
            Live500View.qualityColours = p.getBoolean("ecg_quality_colours", true);
            Live500.pro = "1".equals(p.getString("pro_display", "1"));
            Live500.setClean(p.getBoolean("ecg_clean_view", false));
        } catch (Throwable ignored) { }
    }

    /** Follower: answers copy A with its state; also takes A's follow_sync state and applies a waiting sync if it can. */
    private static void receivePing(Context c, Intent in) {
        if (isA(c)) return;                                   // only the followers answer
        String from = in.getStringExtra(X_FROM);
        if (!"A".equals(from)) { LeadLink.log(c, "FOLLOW_PING_RX_REFUSED from=" + from); return; }
        SharedPreferences f = fl(c);
        boolean on = in.getBooleanExtra(X_ON, false);
        if (!on && f.getInt("a_on", -1) == 1) LeadLink.log(c, "FOLLOW_STATE from=A on=0 (ping)");
        int was = f.getInt("a_on", -1);
        SharedPreferences.Editor e = f.edit().putLong("a_seen_ms", System.currentTimeMillis());
        if (!on) e.putInt("a_on", 0).remove("pend").remove("pend_ms").remove("pend_hash");
        else if (was != 1) e.putInt("a_on", 1);
        e.apply();
        tryPending(c, "ping");
        final Context app = c.getApplicationContext() != null ? c.getApplicationContext() : c;      // 0.113.0: the pong reads the day log (battery): built and sent on the
        final long ping = in.getLongExtra(X_PING, 0L);                                                  //   daylog-bg thread, not in the receiver on the main thread
        DayLog.bg(new Runnable() { @Override public void run() { sendPong(app, ping); } });
        if (was != (on ? 1 : 0)) tell();                     // the screens redraw only when A's state changed here
    }

    private static void sendPong(Context c, long ping) {
        try {
            String pkg = TriGo.PKGS[0];
            if (!installed(c, pkg)) return;
            SharedPreferences f = fl(c);
            String ver = installedVersion(c, c.getPackageName());
            String code = "", tail = "";
            int level = -1;
            try { LinkState.Info li = MainActivity.linkState(c); code = li.code; level = li.level; } catch (Throwable ignored) { }
            try { tail = HealthActivity.strapTail(StrapLock.addr(c, MainActivity.KNOWN_STRAP_ADDR)); } catch (Throwable ignored) { }
            boolean chosen = false;
            try { chosen = StrapLock.has(c); } catch (Throwable ignored) { }
            int[] bt = battery(c);
            Intent it = to(ACTION_PONG, pkg).putExtra(X_FROM, letter(c)).putExtra(X_PROTO, PROTO).putExtra(X_PING, ping).putExtra(X_T_MS, System.currentTimeMillis())
                    .putExtra(X_VER, ver == null ? "" : ver).putExtra(X_LINK, code == null ? "" : code).putExtra(X_LEVEL, level).putExtra(X_TAIL, tail).putExtra(X_CHOSEN, chosen)
                    .putExtra(X_BATT, bt[0]).putExtra(X_BATT_AGE, (long) bt[1]).putExtra(X_BUSY, busyWhy(c)).putExtra(X_HASH, hash(current(c)))
                    .putExtra(X_PEND, f.getString("pend_hash", "")).putExtra(X_A_ON, f.getInt("a_on", -1)).putExtra(X_APPLIED_MS, f.getLong("applied_ms", 0L));
            c.sendBroadcast(it, LeadLink.PERM);
        } catch (Throwable e) { LeadLink.log(c, "FOLLOW_PONG_SEND_FAILED " + e); }
    }

    /** The newest strap battery level the day log holds and its age in seconds ({-1, -1} when none). The same row the battery alert reads. */
    static int[] battery(Context c) {      // 0.123.0 (LEADUX): also read by the Lead runs card of copy A for its own strap (worker thread)
        int[] out = { -1, -1 };
        android.database.Cursor q = null;
        try {
            q = DayLog.db(c).rawQuery("SELECT text, ms FROM events WHERE kind = 'battery' ORDER BY id DESC LIMIT 1", null);
            if (q.moveToFirst()) { out[0] = Integer.parseInt(q.getString(0).trim()); out[1] = (int) Math.max(0L, Math.min(Integer.MAX_VALUE, (System.currentTimeMillis() - q.getLong(1)) / 1000L)); }
        } catch (Throwable ignored) { out[0] = -1; out[1] = -1; }
        finally { try { if (q != null) q.close(); } catch (Throwable ignored) { } }
        return out;
    }

    /** Copy A: keeps a follower's answer; sends the settings again to a follower whose settings differ from A's (once a minute at most). */
    private static void receivePong(Context c, Intent in) {
        if (!isA(c)) return;
        String l = in.getStringExtra(X_FROM);
        if (l == null || l.length() != 1 || "BC".indexOf(l) < 0) { LeadLink.log(c, "FOLLOW_PONG_RX_REFUSED from=" + l); return; }
        long now = System.currentTimeMillis();
        Peer p = new Peer();
        p.letter = l; p.rxMs = now; p.ping = in.getLongExtra(X_PING, 0L); p.tMs = in.getLongExtra(X_T_MS, 0L);
        p.ver = nz(in.getStringExtra(X_VER)); p.link = nz(in.getStringExtra(X_LINK)); p.level = in.getIntExtra(X_LEVEL, -1);
        p.tail = nz(in.getStringExtra(X_TAIL)); p.chosen = in.getBooleanExtra(X_CHOSEN, false);
        p.batt = in.getIntExtra(X_BATT, -1); p.battAgeS = in.getLongExtra(X_BATT_AGE, -1L);
        p.busy = nz(in.getStringExtra(X_BUSY)); p.hash = nz(in.getStringExtra(X_HASH)); p.pendHash = nz(in.getStringExtra(X_PEND));
        p.aOn = in.getIntExtra(X_A_ON, -1); p.appliedMs = in.getLongExtra(X_APPLIED_MS, 0L);
        Peer old;
        synchronized (PEERS) { old = PEERS.put(l, p); }
        if (old == null || !old.ver.equals(p.ver) || !old.link.equals(p.link) || !old.busy.equals(p.busy) || !old.hash.equals(p.hash))
            LeadLink.log(c, "FOLLOW_PONG_RX from=" + l + " ver=" + p.ver + " link=" + p.link + " tail=" + (p.tail.isEmpty() ? "-" : p.tail) + " busy=" + (p.busy.isEmpty() ? "-" : p.busy) + " hash=" + p.hash + " a_on=" + p.aOn);
        boolean on = followOn(c);
        String why = null;
        if (on) { String hs = hash(current(c)); if (p.aOn != 1 || (!hs.equals(p.hash) && !hs.equals(p.pendHash))) why = "pong_differs"; }
        else if (p.aOn == 1) why = "pong_off_differs";
        if (why != null) {
            Long last; synchronized (FIXED) { last = FIXED.get(l); }
            if ((last == null || now - last >= FIX_EVERY_MS) && (!on || busyWhy(c).isEmpty())) {
                synchronized (FIXED) { FIXED.put(l, now); }
                sendSync(c, TriGo.pkgOf(l), why);
            }
        }
        tell();
    }
    private static String nz(String s) { return s == null ? "" : s; }

    // ------------------------------------------------------------------ for the screens (a follower's own view of A)
    /** Follower: -2 copy A not installed, -1 nothing heard from A yet, 0 A keeps its settings to itself, 1 A keeps this copy on its settings. */
    static int aState(Context c) {
        try { if (!installed(c, TriGo.PKGS[0])) return -2; return fl(c).getInt("a_on", -1); } catch (Throwable e) { return -1; }
    }
    /** Follower whose synced rows copy A sets (read-only here). */
    static boolean locked(Context c) { return c != null && !isA(c) && aState(c) == 1; }
    static long appliedMs(Context c) { try { return fl(c).getLong("applied_ms", 0L); } catch (Throwable e) { return 0L; } }
    static int appliedN(Context c) { try { return fl(c).getInt("applied_n", 0); } catch (Throwable e) { return 0; } }
    static long pendingMs(Context c) { try { return fl(c).getString("pend", null) == null ? 0L : fl(c).getLong("pend_ms", 1L); } catch (Throwable e) { return 0L; } }
}
