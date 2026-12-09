package com.noop.mgecg;

import java.io.File;
import java.util.regex.Pattern;

/** WakeHold (pure) and the places where PolarH10 uses it: a lock is always taken with a timeout, always given back at STOP and at a failure. */
public final class WakeHoldTest {
    private WakeHoldTest() {}

    static final String H10 = "app/src/main/java/com/noop/mgecg/DayLogActivity.java";

    public static void main(String[] a) throws Exception {
        T.suite("WakeHoldTest");

        // 1. the decision table
        T.eq("not wanted, nothing held -> NONE", WakeHold.NONE, WakeHold.decide(false, -1L, 1000L, 0L));
        T.eq("not wanted, held -> RELEASE", WakeHold.RELEASE, WakeHold.decide(false, 500L, 1000L, 0L));
        T.eq("wanted, nothing held -> ACQUIRE", WakeHold.ACQUIRE, WakeHold.decide(true, -1L, 1000L, 0L));
        T.eq("wanted, just taken -> NONE", WakeHold.NONE, WakeHold.decide(true, 1000L, 1000L, 0L));
        T.eq("wanted, held 2 s -> NONE", WakeHold.NONE, WakeHold.decide(true, 1000L, 3000L, 0L));
        T.eq("wanted, one ms before the renew age -> NONE", WakeHold.NONE, WakeHold.decide(true, 1000L, 1000L + WakeHold.RENEW_MS - 1L, 0L));
        T.eq("wanted, at the renew age -> RENEW", WakeHold.RENEW, WakeHold.decide(true, 1000L, 1000L + WakeHold.RENEW_MS, 0L));
        T.eq("wanted, far past the renew age -> RENEW", WakeHold.RENEW, WakeHold.decide(true, 1000L, 1000L + 3 * WakeHold.LOCK_MS, 0L));
        T.eq("wanted, clock went backwards -> RENEW", WakeHold.RENEW, WakeHold.decide(true, 900000L, 1000L, 0L));
        T.eq("not wanted, clock went backwards, held -> RELEASE", WakeHold.RELEASE, WakeHold.decide(false, 900000L, 1000L, 0L));
        T.eq("time 0 is a valid taken-at (not 'none')", WakeHold.NONE, WakeHold.decide(true, 0L, 5000L, 0L));
        // no data for 3 h: the lock is given back and not renewed; data returns -> taken again
        T.eq("wanted, silent just under 3 h, held -> still held", WakeHold.NONE, WakeHold.decide(true, 1000L, 2000L, WakeHold.SILENT_MAX_MS - 1L));
        T.eq("wanted, silent 3 h, held -> RELEASE", WakeHold.RELEASE, WakeHold.decide(true, 1000L, 2000L, WakeHold.SILENT_MAX_MS));
        T.eq("wanted, silent 3 h, nothing held -> NONE (no repeat)", WakeHold.NONE, WakeHold.decide(true, -1L, 2000L, WakeHold.SILENT_MAX_MS + 600000L));
        T.eq("wanted, data is back (silent 2 s), nothing held -> ACQUIRE", WakeHold.ACQUIRE, WakeHold.decide(true, -1L, 2000L, 2000L));
        T.ok("the silent ceiling is between 1 and 6 hours", WakeHold.SILENT_MAX_MS >= 3600000L && WakeHold.SILENT_MAX_MS <= 6L * 3600000L);

        // 2. the constants cannot leak a lock or let it lapse in normal running
        T.ok("the lock has a finite timeout of 15 minutes or less", WakeHold.LOCK_MS > 0L && WakeHold.LOCK_MS <= 900000L);
        T.ok("renew age is under the timeout with a margin of 60 s or more (a late watchdog tick never lets it lapse)", WakeHold.LOCK_MS - WakeHold.RENEW_MS >= 60000L);
        T.ok("renew age is longer than a few watchdog ticks (not renewed every 2 s)", WakeHold.RENEW_MS >= 60000L);

        // 3. one hour of 2 s watchdog ticks: the lock is taken once, renewed on schedule, never older than its timeout; then STOP gives it back at once
        long taken = -1L, maxAge = 0L; int acq = 0, ren = 0, rel = 0;
        for (long t = 0L; t <= 3600000L; t += 2000L) {
            int act = WakeHold.decide(true, taken, t, 0L);
            if (act == WakeHold.ACQUIRE) { acq++; taken = t; }
            else if (act == WakeHold.RENEW) { ren++; taken = t; }
            else if (act == WakeHold.RELEASE) { rel++; taken = -1L; }
            if (taken >= 0L) maxAge = Math.max(maxAge, t - taken);
        }
        T.eq("one hour: taken once", 1, acq);
        T.eq("one hour: renewed every 240 s (3,600 / 240 = 15 renewals, the first at 240 s, the last at 3,600 s)", 15, ren);
        T.ok("one hour: the lock is never older than its renew age + one tick", maxAge <= WakeHold.RENEW_MS);
        T.eq("STOP (not wanted) gives it back on the next call", WakeHold.RELEASE, WakeHold.decide(false, taken, 3601000L, 0L));
        T.eq("and once given back nothing more happens", WakeHold.NONE, WakeHold.decide(false, -1L, 3603000L, 0L));
        // a stalled watchdog (no tick for 20 minutes, e.g. the process was frozen): the lock lapsed by its own timeout; the first tick takes it again
        T.eq("after a 20-minute stall the first tick renews", WakeHold.RENEW, WakeHold.decide(true, 0L, 1200000L, 0L));

        // 4. PolarH10 uses it as designed (text checks of the source)
        String src = T.text(H10);
        T.ok("the lock is taken with WakeHold.LOCK_MS as its timeout", src.contains("wakeLock.acquire(WakeHold.LOCK_MS)"));
        T.ok("the lock is not reference counted", src.contains("wakeLock.setReferenceCounted(false)"));
        T.ok("the lock is a PARTIAL wake lock named mgecg:h10", src.contains("PARTIAL_WAKE_LOCK, \"mgecg:h10\""));
        T.ok("START asks for the lock", Pattern.compile("wakeFailed = false; wakeTick\\(\\);").matcher(src).find());
        T.ok("STOP gives it back at once", Pattern.compile("log\\(\"STOP pressed\"\\);\\s*wanted = false;\\s*wakeTick\\(\\);").matcher(src).find());
        T.ok("finishStop (also reached by every failure) gives it back", Pattern.compile("private static void finishStop\\(\\) \\{\\s*synchronized \\(PolarH10.class\\) \\{\\s*wanted = false; recording = false;\\s*wakeTick\\(\\);").matcher(src).find());
        T.ok("the 2 s watchdog renews it", Pattern.compile("if \\(!wanted\\) return;\\s*wakeTick\\(\\);\\s*try \\{\\s*if \\(recording && gatt != null && cpChar != null\\)").matcher(src).find());
        T.ok("a preview turned into a recording takes it", Pattern.compile("log\\(\"preview -> recording\"\\);\\s*wakeTick\\(\\);").matcher(src).find());
        T.ok("the RELEASE branch really releases the lock", Pattern.compile("if \\(act == WakeHold.RELEASE\\) \\{\\s*if \\(wakeLock != null && wakeLock.isHeld\\(\\)\\) wakeLock.release\\(\\);").matcher(src).find());
        T.ok("the watchdog posts itself again after its work (the 2 s tick must not die)", Pattern.compile("log\\(\"watchdog error \" \\+ t\\); \\}\\s*H.postDelayed\\(this, 2000L\\);").matcher(src).find());
        T.ok("the time since the last data goes into the decision", src.contains("WakeHold.decide(want, wakeAtMs, android.os.SystemClock.elapsedRealtime(), silent)"));
        T.ok("a failure to take it is logged and does not stop the recording", src.contains("log(\"WAKELOCK error \" + t)") && src.contains("wakeFailed = true"));
        T.ok("the log has the taken, renewed and released lines", src.contains("\"WAKELOCK taken") && src.contains("\"WAKELOCK renewed\"") && src.contains("\"WAKELOCK released"));
        T.ok("WAKE_LOCK is declared in the manifest", T.text("app/src/main/AndroidManifest.xml").contains("android.permission.WAKE_LOCK"));

        // 5. nowhere in the app is a wake lock taken without a timeout
        int files = 0, bad = 0;
        File dir = T.repo("app/src/main/java/com/noop/mgecg");
        Pattern open = Pattern.compile("\\.acquire\\(\\s*\\)");
        for (File f : dir.listFiles()) {
            if (!f.getName().endsWith(".java")) continue;
            files++;
            if (open.matcher(T.text("app/src/main/java/com/noop/mgecg/" + f.getName())).find()) { bad++; System.out.println("  open-ended acquire() in " + f.getName()); }
        }
        T.ok("scanned " + files + " source files", files > 100);
        T.eq("no .acquire() without a timeout in the app", 0, bad);
        System.exit(T.done());
    }
}
