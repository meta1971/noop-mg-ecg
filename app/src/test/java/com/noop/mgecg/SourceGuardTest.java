package com.noop.mgecg;
// FILE VERSION 0.145.0 (17 Dec 2026): (COPYH) renewed on purpose: the versionName line has four forms (copy H, 'MG Heart H10', '-pro-H', first); copy H carries the same version.

import java.io.File;
import java.io.FileInputStream;
import java.security.KeyStore;
import java.security.MessageDigest;
import java.security.cert.Certificate;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Rules of the project that a wrong upload can break silently: the app has no INTERNET permission; the signing key is the fixed one (a different key
 * makes Android refuse the update and the app's data is lost); build.gradle is consistent with itself; the pure classes stay free of Android;
 * the three build workflows are there.
 */
public final class SourceGuardTest {
    private SourceGuardTest() {}

    // SHA-256 of the signing certificate in app/debug.keystore = the one of every installed build (rev21 section 50.1: 99b98882d86f9f6f ...)
    static final String CERT_SHA256 = "99b98882d86f9f6f87ddfb90ad56cc839340957820a0cb83026a3479e0ea0c40";

    static String hex(byte[] b) { StringBuilder s = new StringBuilder(); for (byte x : b) s.append(String.format("%02x", x & 255)); return s.toString(); }

    public static void main(String[] a) throws Exception {
        T.suite("SourceGuardTest");

        // 1. no INTERNET permission, and the permissions the logger needs are there
        String man = T.text("app/src/main/AndroidManifest.xml");
        T.ok("no INTERNET permission", !man.contains("android.permission.INTERNET"));
        T.ok("BLUETOOTH_CONNECT declared", man.contains("android.permission.BLUETOOTH_CONNECT"));
        T.ok("foreground service permission declared", man.contains("android.permission.FOREGROUND_SERVICE"));
        T.ok("report viewer runs in its own process (a WebView update once killed the logger)", man.contains("android:process=\":report\""));

        // 2. the signing key
        KeyStore ks = KeyStore.getInstance("PKCS12");
        FileInputStream in = new FileInputStream(T.repo("app/debug.keystore"));
        try { ks.load(in, "android".toCharArray()); } finally { in.close(); }
        Certificate c = ks.getCertificate("androiddebugkey");
        T.ok("keystore holds the key androiddebugkey", c != null);
        T.eq("signing certificate SHA-256", CERT_SHA256, c == null ? "" : hex(MessageDigest.getInstance("SHA-256").digest(c.getEncoded())));

        // 3. build.gradle against itself
        String g = T.text("app/build.gradle");
        Matcher vc = Pattern.compile("targetSdk \\d+; versionCode (\\d+)").matcher(g);          // the defaultConfig line, not a history comment
        boolean haveCode = vc.find();
        T.ok("versionCode found in defaultConfig", haveCode);
        int code = haveCode ? Integer.parseInt(vc.group(1)) : -1;
        // was: Matcher vn = Pattern.compile("versionName copyC \\? '([0-9.]+)-pro-C' : \\(copyB \\? '([0-9.]+)-pro-B' : '([0-9.]+)-pro'\\)").matcher(g);      // 0.145.0 COPYH (was)
        Matcher vn = Pattern.compile("versionName copyH \\? '([0-9.]+)-pro-H' : \\(copyC \\? '([0-9.]+)-pro-C' : \\(copyB \\? '([0-9.]+)-pro-B' : '([0-9.]+)-pro'\\)\\)").matcher(g);      // 0.145.0 COPYH: renewed on purpose: four forms, H first
        // was: T.ok("versionName line has the A, B and C forms", vn.find());      // 0.145.0 COPYH (was)
        T.ok("versionName line has the A, B, C and H forms", vn.find());      // 0.145.0 COPYH
        // was: String ver = vn.find(0) ? vn.group(3) : "?";      // 0.145.0 COPYH (was)
        String ver = vn.find(0) ? vn.group(4) : "?";      // 0.145.0 COPYH
        // was: T.eq("copy B and copy A carry the same version", ver, vn.find(0) ? vn.group(2) : "");      // 0.145.0 COPYH (was)
        T.eq("copy B and copy A carry the same version", ver, vn.find(0) ? vn.group(3) : "");      // 0.145.0 COPYH
        // was: T.eq("copy C and copy A carry the same version", ver, vn.find(0) ? vn.group(1) : "");      // 0.145.0 COPYH (was)
        T.eq("copy C and copy A carry the same version", ver, vn.find(0) ? vn.group(2) : "");      // 0.145.0 COPYH
        T.eq("copy H and copy A carry the same version", ver, vn.find(0) ? vn.group(1) : "");      // 0.145.0 COPYH
        List<String> head = new ArrayList<>(); List<Integer> codes = new ArrayList<>();
        Pattern hp = Pattern.compile("^// ([0-9]+\\.[0-9]+\\.[0-9]+) \\(versionCode (\\d+)");
        for (String line : g.split("\r?\n")) { Matcher m = hp.matcher(line); if (m.find()) { head.add(m.group(1)); codes.add(Integer.parseInt(m.group(2))); } }
        T.ok("history comments found: " + head.size(), head.size() > 20);
        T.eq("newest comment is the version in versionName", ver, head.isEmpty() ? "" : head.get(0));
        T.eq("newest comment's versionCode is the versionCode", code, codes.isEmpty() ? -1 : codes.get(0));
        boolean dec = true;
        for (int k = 1; k < codes.size(); k++) if (codes.get(k) >= codes.get(k - 1)) dec = false;
        T.ok("versionCode falls with every older comment (never repeated)", dec);
        T.ok("minSdk 26, targetSdk 34 unchanged", g.contains("minSdk 26") && g.contains("targetSdk 34"));
        T.ok("the fixed signing config is used by debug builds", g.contains("debug { signingConfig signingConfigs.stable }"));

        // 4. the pure classes (named in their headers as pure Java) stay free of Android
        String[] pure = { "AfScreen", "RecoveryV2", "FatigueV2", "SleepStager", "UsualRule", "LinkState", "BtStuckTracker", "Protocol", "BeatBank",
                "RrHygiene", "SleepNight", "SleepStagerV3", "TrendStats", "Baseline", "SleepDebt", "SelfTestLogic", "DailySphere", "WakeHold",
                "HoldRun", "LadderFit", "RailRung", "StrapCorners", "OffSkinGate",      // 0.127.0: the Scale lab's new pure classes
                // was: "NavRules" };      // 0.128.0: Back and notification targets      // 0.145.0 FLATGUARD (was)
                "NavRules",      // 0.128.0: Back and notification targets      // 0.145.0 FLATGUARD: OVERNIGHT 3: the 0.145.0 pure classes (the flat-gravity guard, the HRV steadiness line, the still test, the coupling maths)
                "MotionSanity", "HrvSteady", "StillGate", "SleepCpc" };      // 0.145.0 FLATGUARD
        for (String cls : pure) {
            File f = T.repo("app/src/main/java/com/noop/mgecg/" + cls + ".java");
            if (!f.exists()) { T.ok(cls + " exists", false); continue; }
            String src = T.text("app/src/main/java/com/noop/mgecg/" + cls + ".java");
            T.ok(cls + " has no android. reference", !Pattern.compile("(^|[^A-Za-z0-9_.\"/])android\\.[a-z]+\\.[A-Z*]", Pattern.MULTILINE).matcher(src).find());
        }

        // 5. the workflows
        for (String w : new String[]{"build-mgecg-apk.yml", "build-mgecg-apk-b.yml", "build-mgecg-apk-c.yml", "tests.yml"})
            T.ok("workflow " + w + " exists", T.repo(".github/workflows/" + w).exists());
        System.exit(T.done());
    }
}
