package com.noop.mgecg;

// FILE VERSION 0.147.0 (19 Dec 2026): (FIXD MANIFEST) NEW. audit_tests 5 item 10 / 6 G3: the manifest was checked only for 'no INTERNET'. This pins, read with an XML parser:
// FILE VERSION 0.151.0 (23 Dec 2026): (MGLAB) renewed on purpose: two components for the self-check (SelfCheckActivity, SelfCheckService in :check), both not exported, no permission; without the marked blocks the file is still 166f58f's.
// the uses-permission list (names, maxSdkVersion, usesPermissionFlags, in order) = 166f58f's; exactly one declared permission, LEAD_LINK at protectionLevel signature (and its
// two lines as written); every component with its exported / permission / authorities / grantUriPermissions / foregroundServiceType; the exported set; the queries; and the whole
// file's SHA-256 (0.147.0 changes nothing in the manifest). E1 (ExportAll) reuses LeadPull over LEAD_LINK, so the signature level and the guards on LeadLinkReceiver / LeadPull
// must not move. A change to any of these is a FREEZE question: renew on purpose with the diff read.
// FILE VERSION 0.151.0 (23 Dec 2026): (LIGHT) renewed on purpose: one component for the light pages (LightActivity in :light), not exported, no permission; without the marked blocks the file is still 166f58f's.
// FILE VERSION 0.153.0 (24 Dec 2026): (BODYFIX) renewed on purpose: <queries> names the text-to-speech service (no permission, no component).
// FILE VERSION 0.153.0 (24 Dec 2026): (BODYVIEW) renewed on purpose: one component for the live 3D body (BodyActivity in :body), not exported, no permission; without the marked blocks the file is still 166f58f's.

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

public final class ManifestPinTest {
    private ManifestPinTest() {}

    static final String FILE = "app/src/main/AndroidManifest.xml";
    static final String NS = "http://schemas.android.com/apk/res/android";
    /** SHA-256 of AndroidManifest.xml at git 166f58f (0.146.1); 0.147.0 leaves it byte-identical. */
    static final String SHA_166F58F = "d863268b5ac651bb86e25bbb96a3148452966c8fcef1d6c2562974f0f7c83295";

    /** 166f58f: every uses-permission in file order, with its maxSdkVersion / usesPermissionFlags. */
    static final String[] USES = {
        "android.permission.BLUETOOTH maxSdkVersion=30",
        "android.permission.BLUETOOTH_ADMIN maxSdkVersion=30",
        "android.permission.ACCESS_FINE_LOCATION maxSdkVersion=30",
        "android.permission.BLUETOOTH_SCAN usesPermissionFlags=neverForLocation",
        "android.permission.BLUETOOTH_CONNECT",
        "com.termux.permission.RUN_COMMAND",
        "com.noop.mgecg.permission.LEAD_LINK",
        "android.permission.FOREGROUND_SERVICE",
        "android.permission.FOREGROUND_SERVICE_CONNECTED_DEVICE",
        "android.permission.FOREGROUND_SERVICE_DATA_SYNC",
        "android.permission.SCHEDULE_EXACT_ALARM",
        "android.permission.POST_NOTIFICATIONS",
        "android.permission.WAKE_LOCK",
        "android.permission.VIBRATE",
        "android.permission.ACCESS_NOTIFICATION_POLICY",
        "android.permission.RECEIVE_BOOT_COMPLETED",
        "android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS",
        "android.permission.SYSTEM_ALERT_WINDOW",
    };

    /** 166f58f: every component of <application> in file order. */
    static final String[] COMPONENTS = {
        "activity .MainActivity exported=true",
        "activity .LinkHostActivity exported=false",
        "activity .DayLogActivity exported=true",
        "activity .HealthActivity exported=false",
        "activity .LiveFramesActivity exported=false",
        "activity .ReportActivity exported=false",
        "activity .LightActivity exported=false",      // 0.151.0 LIGHT: renewed on purpose, the light pages
        "activity .BodyActivity exported=false",      // 0.153.0 BODYVIEW: renewed on purpose, the live 3D body in :body, no permission
        "activity .BeltLiveActivity exported=false",      // 0.155.0 BELTLIVE: renewed on purpose, the page 'Belt live', not exported, no permission
        "activity .StripActivity exported=false",
        "activity .RhythmActivity exported=false",
        "activity .TwelveLeadActivity exported=false",
        "activity .StripLandActivity exported=false",
        "activity .LiveFullActivity exported=false",
        "activity .StressFullActivity exported=false",
        "activity .WellbeingActivity exported=false",
        "activity .ActivityDayFullActivity exported=false",
        "activity .ReadingsActivity exported=false",
        "activity .TodayActivity exported=false",
        "activity .ActivityActivity exported=false",
        "activity .AladinActivity exported=false",
        "activity .SelfCheckActivity exported=false",      // 0.151.0 MGLAB: renewed on purpose, the self-check page
        "service .SelfCheckService exported=false",      // 0.151.0 MGLAB: its run, process :check, not exported, no foreground type
        "receiver .AladinResultReceiver exported=true",
        "receiver .LeadLinkReceiver exported=true permission=com.noop.mgecg.permission.LEAD_LINK",
        "provider .LeadPull authorities=${applicationId}.leadpull exported=true grantUriPermissions=false permission=com.noop.mgecg.permission.LEAD_LINK",
        "service .DayLogService exported=false foregroundServiceType=connectedDevice",
        "receiver .DayLogReceiver exported=false",
        "receiver .LoggerAlarmReceiver exported=false",
        "receiver .BackupReceiver exported=false",
        "receiver .BackupShareReceiver exported=false",
        "service .BackupService exported=false foregroundServiceType=dataSync",
        "service .ExportService exported=false foregroundServiceType=dataSync",
        "receiver .DayLogBootReceiver exported=false",
    };

    // 0.151.0 MGLAB begin
    /** The manifest without its 0.151.0 blocks: '<!-- 0.151.0 TAG begin -->' .. '<!-- 0.151.0 TAG end -->', each alone on its line, both lines included. */
    static String un151(String t) {
        StringBuilder o = new StringBuilder(); boolean in = false; String[] ls = t.split("\n", -1);
        for (int i = 0; i < ls.length; i++) {
            // was: if (ls[i].matches("\\s*<!-- 0\\.151\\.0 [A-Z0-9]+ begin -->")) in = true;      // 0.153.0 BODYVIEW (was)
            // was: if (ls[i].matches("\\s*<!-- 0\\.15[13]\\.0 [A-Z0-9]+ begin -->")) in = true;      // 0.153.0 BODYVIEW      // 0.155.0 BELTLIVE (was)
            if (ls[i].matches("\\s*<!-- 0\\.15[135]\\.0 [A-Z0-9]+ begin -->")) in = true;      // 0.155.0 BELTLIVE
            if (!in) { o.append(ls[i]); if (i < ls.length - 1) o.append('\n'); }
            // was: if (ls[i].matches("\\s*<!-- 0\\.151\\.0 [A-Z0-9]+ end -->")) in = false;      // 0.153.0 BODYVIEW (was)
            // was: if (ls[i].matches("\\s*<!-- 0\\.15[13]\\.0 [A-Z0-9]+ end -->")) in = false;      // 0.153.0 BODYVIEW      // 0.155.0 BELTLIVE (was)
            if (ls[i].matches("\\s*<!-- 0\\.15[135]\\.0 [A-Z0-9]+ end -->")) in = false;      // 0.155.0 BELTLIVE
        }
        return o.toString();
    }
    // 0.151.0 MGLAB end
    static final String[] KEYS = { "authorities", "exported", "grantUriPermissions", "permission", "foregroundServiceType", "maxSdkVersion", "usesPermissionFlags", "protectionLevel" };

    static String desc(Element e, boolean tag) {
        StringBuilder b = new StringBuilder(); if (tag) b.append(e.getTagName()).append(' ');
        b.append(e.getAttributeNS(NS, "name"));
        for (String k : KEYS) { String v = e.getAttributeNS(NS, k); if (!v.isEmpty()) b.append(' ').append(k).append('=').append(v); }
        return b.toString();
    }

    static List<Element> kids(Element p, String... tags) {
        List<Element> out = new ArrayList<>(); NodeList nl = p.getChildNodes();
        for (int i = 0; i < nl.getLength(); i++) { Node n = nl.item(i); if (n instanceof Element) for (String t : tags) if (((Element) n).getTagName().equals(t)) out.add((Element) n); }
        return out;
    }

    public static void main(String[] args) throws Exception {
        T.suite("ManifestPinTest");
        String text = T.text(FILE);
        // was: T.eq("AndroidManifest.xml byte-identical to 166f58f (renew on purpose only)", SHA_166F58F, UpdateCheckTest.sha(text.getBytes(StandardCharsets.UTF_8)));      // 0.151.0 MGLAB (was)
        T.eq("AndroidManifest.xml without its marked 0.151.0 blocks: byte-identical to 166f58f (renew on purpose only)", SHA_166F58F, UpdateCheckTest.sha(un151(text).getBytes(StandardCharsets.UTF_8)));      // 0.151.0 MGLAB: the marked blocks (LIGHT: the light pages)
        DocumentBuilderFactory f = DocumentBuilderFactory.newInstance(); f.setNamespaceAware(true);
        Document d = f.newDocumentBuilder().parse(new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8)));
        Element man = d.getDocumentElement();
        // permissions used
        List<String> uses = new ArrayList<>(); for (Element e : kids(man, "uses-permission", "uses-permission-sdk-23")) uses.add(desc(e, false));
        T.eq("uses-permission count", USES.length, uses.size());
        for (int i = 0; i < Math.max(USES.length, uses.size()); i++) T.eq("uses-permission " + i, i < USES.length ? USES[i] : "(none)", i < uses.size() ? uses.get(i) : "(none)");
        T.ok("no INTERNET, no ACCESS_NETWORK_STATE, no storage permission", !text.contains("android.permission.INTERNET") && !text.contains("ACCESS_NETWORK_STATE") && !text.contains("WRITE_EXTERNAL_STORAGE") && !text.contains("READ_EXTERNAL_STORAGE") && !text.contains("MANAGE_EXTERNAL_STORAGE"));
        // the one declared permission: LEAD_LINK, signature
        List<Element> decl = kids(man, "permission", "permission-group", "permission-tree");
        T.eq("exactly one declared permission", 1, decl.size());
        if (!decl.isEmpty()) T.eq("declared: LEAD_LINK at signature level", "permission com.noop.mgecg.permission.LEAD_LINK protectionLevel=signature", desc(decl.get(0), true));
        T.ok("LEAD_LINK signature lines as written (the name in full in every copy, not the applicationId)", text.contains("    <permission\n        android:name=\"com.noop.mgecg.permission.LEAD_LINK\"\n        android:protectionLevel=\"signature\" />\n"));
        T.eq("signature appears once (no second protectionLevel)", 1, text.split("android:protectionLevel=", -1).length - 1);
        // components
        Element app = kids(man, "application").get(0);
        T.eq("application: allowBackup false", "false", app.getAttributeNS(NS, "allowBackup"));
        T.ok("application: no usesCleartextTraffic / networkSecurityConfig", app.getAttributeNS(NS, "usesCleartextTraffic").isEmpty() && app.getAttributeNS(NS, "networkSecurityConfig").isEmpty());
        List<String> comp = new ArrayList<>(); for (Element e : kids(app, "activity", "activity-alias", "service", "receiver", "provider")) comp.add(desc(e, true));
        T.eq("component count", COMPONENTS.length, comp.size());
        for (int i = 0; i < Math.max(COMPONENTS.length, comp.size()); i++) T.eq("component " + i, i < COMPONENTS.length ? COMPONENTS[i] : "(none)", i < comp.size() ? comp.get(i) : "(none)");
        List<String> exported = new ArrayList<>(); for (String c : comp) if (c.contains(" exported=true")) exported.add(c.split(" ")[1]);
        T.eq("exported components: the launcher, DayLogActivity, the Aladin result, the lead link receiver and the LeadPull provider", "[.MainActivity, .DayLogActivity, .AladinResultReceiver, .LeadLinkReceiver, .LeadPull]", exported.toString());
        int guarded = 0; for (String c : comp) if (c.contains("permission=com.noop.mgecg.permission.LEAD_LINK")) guarded++;
        T.eq("LEAD_LINK guards exactly LeadLinkReceiver and LeadPull", 2, guarded);
        T.ok("no <grant-uri-permission> and no provider grants URIs", !text.contains("<grant-uri-permission") && !text.contains("grantUriPermissions=\"true\""));
        // queries
        List<String> q = new ArrayList<>(); for (Element qe : kids(man, "queries")) for (Element p : kids(qe, "package", "intent", "provider")) q.add(p.getTagName() + " " + p.getAttributeNS(NS, "name"));
        // was: T.eq("queries: Termux and the three copies", "[package com.termux, package com.noop.mgecg, package com.noop.mgecg.b, package com.noop.mgecg.c]", q.toString());      // 0.153.0 BODYFIX (was)
        T.eq("queries: Termux, the three copies and the phone's voices", "[package com.termux, package com.noop.mgecg, package com.noop.mgecg.b, package com.noop.mgecg.c, intent ]", q.toString());      // 0.153.0 BODYFIX: renewed on purpose
        { List<String> ac = new ArrayList<>(); for (Element qe : kids(man, "queries")) for (Element in : kids(qe, "intent")) for (Element e : kids(in, "action")) ac.add(e.getAttributeNS(NS, "name")); T.eq("the one queried intent: text to speech", "[android.intent.action.TTS_SERVICE]", ac.toString()); }      // 0.153.0 BODYFIX: without it Android 11 shows this app no voice
        // features
        List<String> feat = new ArrayList<>(); for (Element e : kids(man, "uses-feature")) feat.add(e.getAttributeNS(NS, "name") + " required=" + e.getAttributeNS(NS, "required"));
        T.eq("uses-feature: BLE, required", "[android.hardware.bluetooth_le required=true]", feat.toString());
        // the code side of the guard: LeadPull and LeadLinkReceiver name the same permission string nowhere else than the manifest (no runtime grant)
        for (String src : new String[] { "LeadPull.java" }) {      // LeadLink* / Export* belong to FIX-A this round: their source checks are owed after the merge
            String s = NoDeleteGuardTest.codeOf(T.text("app/src/main/java/com/noop/mgecg/" + src));
            T.ok(src + ": no grantUriPermission / checkCallingPermission bypass", !s.contains("grantUriPermission(") && !s.contains("addFlags(Intent.FLAG_GRANT"));
        }
        // probe: the parser sees a changed protection level and an added permission (so the checks above can fail)
        String p1 = text.replace("android:protectionLevel=\"signature\"", "android:protectionLevel=\"normal\"");
        Document d1 = f.newDocumentBuilder().parse(new ByteArrayInputStream(p1.getBytes(StandardCharsets.UTF_8)));
        T.eq("probe: a normal-level LEAD_LINK reads as normal", "permission com.noop.mgecg.permission.LEAD_LINK protectionLevel=normal", desc(kids(d1.getDocumentElement(), "permission").get(0), true));
        String p2 = text.replace("<uses-permission android:name=\"android.permission.WAKE_LOCK\" />", "<uses-permission android:name=\"android.permission.WAKE_LOCK\" />\n    <uses-permission android:name=\"android.permission.INTERNET\" />");
        Document d2 = f.newDocumentBuilder().parse(new ByteArrayInputStream(p2.getBytes(StandardCharsets.UTF_8)));
        T.eq("probe: an added permission makes 19", USES.length + 1, kids(d2.getDocumentElement(), "uses-permission").size());
        System.exit(T.done());
    }
}
