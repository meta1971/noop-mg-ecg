package com.noop.mgecg;

// FILE VERSION 0.151.0 (23 Dec 2026): (CHEST) NightChestCard's one cache writer named with its reason.
// FILE VERSION 0.151.0 (23 Dec 2026): (LIGHT) four entries for the light pages: their files in the app's cache folder and the note of a failed drawing. No file of his is touched.
// FILE VERSION 0.151.0 (23 Dec 2026): (MGLAB) MglRun listed: one rename and one temporary file, both of the self-check's own result file.
// FILE VERSION 0.147.0 (19 Dec 2026): (E1) ExportAll.java listed: one delete, its own failed export-everything zip.
// FILE VERSION 0.151.0 (23 Dec 2026): (BEATS) LightBeats.java listed: one writer, its own cache of derived numbers.
// FILE VERSION 0.153.0 (24 Dec 2026): (BODYTEACH) TeachDesk.java listed: what he taught is written whole to a new file and then put in its place; an unreadable file is only set aside.
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 0.129.0 (SAFEKEEP), the owner's rule: nothing in the app deletes his data. Fails when
 *  (1) a removed option comes back: compaction (code or UI), 'Trim H10 ECG files', 'Delete raw history older than 14 days', the 'Nightly H10 ECG trim' switch, the
 *      day log's autoTrim call, the 'Keep 3 database snapshots' button;
 *  (2) any '.delete(' call site appears or disappears that is not in the list below with its reason (the list IS the justification of every remaining one);
 *  (3) a delete in SafeKeep, ArchiveRead or StorageScreen sits outside its named drop / replace method, or such a method is called from anywhere but its one checked path;
 *  (4) the night's chain (alarm > Backup.run > SafeKeep.nightly) or a screen can reach a delete other than those.
 */
public final class NoDeleteGuardTest {
    private NoDeleteGuardTest() {}

    static final String SRC = "app/src/main/java/com/noop/mgecg/";

    /** Every file with '.delete(' in its code (comments and strings left out), how many, and why each is not a loss of his data. */
    static final String[][] ALLOWED = {
        { "LightBuild.java", "2", "sweep: the page files of earlier openings in the app's own cache folder (cacheDir/light), worked out again at every opening" },      // 0.151.0 LIGHT
        { "LightGate.java", "1", "drew: its own small note that this phone could not draw a light page" },      // 0.151.0 LIGHT
        { "SafeKeep.java", "8", "only in its six drop* methods: (a) an original after its zip AND the zip's copy in Download/MGbackup/archive read back with the same size and CRC32 and it did not change; (b) its loose copy in Download/MGbackup/files (same check); (c) an app archive zip after every file in it is back and checked (the outside copy stays); (d) own temporary or unfinished files; (e) own unfinished outside copy; (f) weekly zips (MG_weekly_full_ only) older than the newest, after the new one passed KeepRules.weeklyChecked (byte for byte): a newer full zip is a superset (the database keeps every row, files are only added or packed, archive zips are inside it and in Download/MGbackup/archive)" },
        { "XrefData.java", "2", "atomic write of its own cache file xref_cache.bin: the temporary file after a failed write or a failed rename (no data file)" },
        { "ArchiveRead.java", "1", "dropTemp: an export's unpacked copy, an unfinished .part, a new zip that failed its check while every original is still in place" },
        { "StorageScreen.java", "3", "replaceDb: the live database's journal files (-wal, -shm, -journal), only after Backup.snapshotBefore saved a checked copy of the database and the settings; the zip's database is then renamed over the database in one step" },
        { "Backup.java", "6", "copyLiveDb (0.135.0): the cache copy's own -wal / -shm via SafeKeep.dropTemp (pinned below); 4 x the temporary database copy of a snapshot (also when a before-restore snapshot did not read back the same); 2 x snapshot rotation (copies of a database that keeps every row; the newest N stay; a before-restore snapshot is never rotated)" },
        { "ActivityStore.java", "1", "exportDay replaces its own earlier export file of the same name in Download/MGactivity (a copy)" },
        { "AnrTrace.java", "2", "app diagnostics: a half-copied ANR trace, and rotation of the traces" },
        { "BaselineStore.java", "3", "atomic write: the old file replaced by its new version, or its temporary file" },
        { "BeatEdits.java", "2", "an in-memory beat edit; the edits file when no beat is edited any more (the reading is untouched)" },
        { "ConsoleCatalog.java", "1", "StringBuilder, not a file" },
        { "DayLog.java", "2", "database rows: once, r18 rows stamped more than 10 min after the phone's clock (0.122.0 clock guard); the r26 pulse-packet cache after 30 days (every packet stays in the raw history files)" },
        { "EcgExport.java", "2", "a failed export's half-written part (a copy)" },
        { "EcgReport.java", "1", "atomic write: a temporary report that did not come out whole" },
        { "ExportCatalog.java", "11", "exports are copies: a failed export's half-written files, and an export he deletes from the export list" },
        { "ExportScreen.java", "1", "ExportCatalog.delete: an export he deletes from the export list (a copy)" },
        { "ExportAll.java", "1", "dropPending: its own half-written export-everything zip after a failure, or one left pending by a killed run (a copy; nothing of his data is moved or deleted)" },      // 0.147.0 E1
        { "LabLink.java", "3", "atomic write of a lab link file" },
        { "LeadLink.java", "1", "lead_link_log.txt diagnostics over 200 KB" },
        { "LeadPull.java", "1", "a failed lead pull's half-written zip" },
        { "LeadStore.java", "7", "atomic writes of a lead packet; packets from the other copies beyond the newest 60 (each copy keeps its own reading files)" },
        { "LiveHr.java", "1", "database cache live_hr after 30 days (the strap's own records stay)" },
        { "MainActivity.java", "2", "2 x StringBuilder, not files (pruneLiveImu was removed in 0.130.0: live IMU files stay)" },
        { "NightHrvCard.java", "1", "atomic write: the old file replaced by its new version" },
        { "ReadingPull.java", "2", "a failed Full pull's half-written zip" },
        { "ReadingsTable.java", "1", "StringBuilder, not a file" },
        { "ReportRebuild.java", "1", "atomic write: a temporary report" },
        { "StripActivity.java", "1", "an in-memory beat edit" },
        { "SummaryExport.java", "1", "replaces its own earlier file of the same name in Download (a copy)" },
        { "TermuxBridge.java", "1", "replaces its own earlier hand-off file of the same name in Download (a copy)" },
    };

    /** Review S (7): renameTo call sites, and why none renames onto a file of his data that is there. */
    static final String[][] RENAMES = {
        { "KeepDb.java", "2", "a damaged day log and its journal files are put aside under another name in the same folder, or back when that failed" },      // 0.155.0 KEEPDB
        { "BeltLiveRead.java", "1", "h10_events_moment_<s>.csv.tmp becomes the kept moment; only his own mark is written again, with his word in it" },      // 0.155.0 BELTLIVE: renewed on purpose
        { "LightBuild.java", "1", "a page file just written in the app's own cache folder, onto its name in a folder made for this opening" },      // 0.151.0 LIGHT
        { "ArchiveRead.java", "3", "onto a name that is not there only (checked first): an unpacked file, a new zip, a report set aside (asideTarget)" },
        { "StorageScreen.java", "4", "restore: a zip file onto a name that is not there (else beside in restored/); an added archive zip onto a name that is not there; the database and each setting renamed over the live one only after the checked snapshot of both" },
        { "BaselineStore.java", "2", "atomic write: its own new version replaces the old one whole" }, { "BpCapture.java", "1", "atomic write: its own new version replaces the old one whole" },
        { "ConsoleCatalog.java", "1", "atomic write of the console catalogue (derived from the logs)" }, { "EcgReport.java", "1", "atomic write: the whole report replaces the old one" },
        { "LabLink.java", "1", "atomic write of a lab link file" }, { "LeadStore.java", "2", "atomic writes of a lead packet and its index" },
        { "NightHrvCard.java", "2", "atomic write of its own night table" }, { "ReportRebuild.java", "1", "atomic write: the rebuilt report replaces the old one whole" },
        { "XrefData.java", "1", "atomic write of its own cache file" },
        { "MglRun.java", "1", "the self-check's own result file in files/selfcheck, rewritten whole with the answers it already holds (public recordings, none of his data)" },      // 0.151.0 MGLAB
        { "HealthActivity.java", "1", "import of a pull: the whole file, written beside, takes its name; what was there was missing or empty" },      // 0.155.0 IMPORTWHOLE
        { "SafeKeep.java", "1", "the copy of a private file (taught actions, marks, lead packets) in files/private replaces its older copy; on a restore only a missing file is written" },      // 0.155.0 PRIVATEKEEP
        { "TeachDesk.java", "2", "atomic write: the learner's whole new text (every action it holds) replaces the old one; an unreadable file is set aside onto a name that is not there (checked first)" },      // 0.153.0 BODYTEACH
    };
    /** Review S (7): writers that start a file from empty (FileOutputStream / FileWriter without append, Files.write), and why none empties a file of his data. */
    static final String[][] WRITERS = {
        { "BeltLiveRead.java", "1", "h10_events_moment_<s>.csv.tmp: a cut copy of the recorder's ECG; the recording itself stays" },      // 0.155.0 BELTLIVE: renewed on purpose
        { "LightBuild.java", "1", "a page file in the app's own cache folder (derived, worked out again at every opening)" },      // 0.151.0 LIGHT
        { "TeachDesk.java", "1", "atomic write: its temporary file" },      // 0.153.0 BODYTEACH
        { "ActivityStore.java", "1", "exportDay's own CSV in Download/MGactivity before Android 10 (a copy)" },
        { "AfeReadProbe.java", "1", "its probe result file, written whole from the probe (derived)" },
        { "AnrTrace.java", "2", "diagnostics: a copied ANR trace and its text" },
        { "ArchiveRead.java", "2", "its own .part files (unpack, pack), renamed only onto a name that is not there" },
        { "Backup.java", "2", "a new backup item's file before Android 10; the temporary database copy" },
        { "BaselineStore.java", "1", "atomic write: its temporary file" },
        { "BeatBank.java", "1", "beatbank_<start>.bin: the reading's beats, worked out again from the reading (derived)" },
        { "BeatEdits.java", "1", "the edits file, written whole with his full current list of edits" },
        { "BpCapture.java", "1", "atomic write: its temporary file" },
        { "ConsoleCatalog.java", "3", "the console catalogue (derived from the logs): temporary file and fallback; console_new_<start> per reading (derived)" },
        { "DayLog.java", "2", "daylog_r18_<stamp>.csv / daylog_events_<stamp>.csv: a new dated export of the database (a copy)" },
        { "EcgExport.java", "1", "the export's zip part before Android 10 (a copy)" },
        { "EcgPage.java", "1", "ecg_psd_<start>.csv: the reading's spectrum, worked out again from the reading (derived)" },
        { "EcgReport.java", "2", "the report: a temporary file renamed whole, and the report written whole from the reading (derived; the reading's frames stay)" },
        { "ExportCatalog.java", "4", "export outputs (copies)" },
        { "H10Validation.java", "1", "h10_validation.csv: worked out again from the readings (derived)" },
        { "HealthActivity.java", "1", "import of a pull: writes a file only when it is missing or empty" },
        { "InReadingProbe.java", "1", "its probe result file, written whole from the probe (derived)" },
        { "LabLink.java", "1", "atomic write: its temporary file" },
        { "LeadStore.java", "2", "atomic writes: temporary files" },
        { "LightBeats.java", "1", "its own small cache of worked-out pulse times in the cache folder (derived)" },      // 0.151.0 BEATS
        { "MainActivity.java", "4", "capture code (FROZEN): new dated files (reconstructed waveforms, labrador_snapshot_<stamp>) and the reading's strip picture, drawn again from the reading" },
        { "NightChestCard.java", "1", "night_chest_<bed>.txt: one night's chest-belt numbers, worked out again from the recording (derived; the recording stays)" },      // 0.151.0 CHEST: renewed on purpose
        { "NightHrvCard.java", "1", "atomic write: its temporary file" },
        { "OpcodeReadProbe.java", "1", "its probe result file, written whole from the probe (derived)" },
        { "OutfitData.java", "1", "the font file in the cache" },
        { "PooledSegments.java", "1", "seeds its own file once, when it is missing" },
        { "ReportRebuild.java", "1", "atomic write: its temporary report" },
        { "Rockport.java", "1", "rockport_<start>.csv: a walk test's own record, written once at its end" },
        // 0.135.0 (STABILITY): entry removed on purpose: SafeKeep's own copy(File, File) is gone; its one caller (the database copy where VACUUM INTO fails) now uses
        //   Backup.copyLiveDb, whose writes go through Backup's copy (the 'temporary database copy' of the Backup.java entry: the copy and, new, its -wal beside it)
        { "StorageScreen.java", "5", "restore: the zip's database and settings into the cache, a .part beside a file that is never overwritten, the database / settings .restore.tmp (after the checked snapshot), an added archive zip's .part" },
        { "StoredReading.java", "1", "realtime_ecg_bin_<start>.bin rebuilt from the strap's stored frames, only for a session whose live file is missing or under 60 KB (FLAGGED: such a small live file is replaced)" },
        { "StrapConfigScan.java", "1", "its scan result file, written whole from the scan (derived)" },
        { "SummaryExport.java", "1", "its own export file in Download before Android 10 (a copy)" },
        { "TermuxBridge.java", "2", "hand-off copies in Download, and a new dated aladin_<stamp>.txt result" },
        { "XrefData.java", "1", "atomic write: its cache's temporary file" },
        { "MglRun.java", "1", "the .part of the self-check's own result file (public recordings, none of his data)" },      // 0.151.0 MGLAB
    };
    /** Review S (7): SQL 'DELETE FROM' in the code's strings, and why none removes his data. */
    static final String[][] SQL_DELETES = {
        { "DayLog.java", "2", "night_stats rows, worked out again from the seconds (on upgrade and a new night rule)" },
        { "ExportCatalog.java", "2", "catalogue rows of exports that are gone or that he deleted (bookkeeping)" },
        { "RingDetail.java", "4", "hrv_bin / hrv_state cache, worked out again" },
        { "SafeKeep.java", "1", "backup_files rows of files packed and checked (bookkeeping)" },
        { "StrapEvents.java", "1", "strap_events older than 30 days (worked out from the app logs, which are kept)" },
        { "StressModel.java", "3", "stress cache, worked out again" }, { "StressV3.java", "3", "stress cache, worked out again" },
    };

    /** Starts of writers that do not append, in a file's code (comments and strings out; a call may run over several lines). */
    static int writers(String code) {
        int n = 0; Matcher m = Pattern.compile("new\\s+(?:java\\.io\\.)?(?:FileOutputStream|FileWriter)\\s*\\(").matcher(code);
        while (m.find()) {
            int depth = 1, k = m.end(); while (k < code.length() && depth > 0) { char ch = code.charAt(k); if (ch == '(') depth++; else if (ch == ')') depth--; k++; }
            String args = code.substring(m.end(), Math.max(m.end(), k - 1));
            if (!Pattern.compile(",\\s*true\\s*$").matcher(args).find()) n++;
        }
        return n + count(code, "Files.write(");
    }
    static void inventory(String what, String[][] allowed, Map<String, Integer> got) {
        Map<String, Integer> want = new TreeMap<>(); for (String[] r : allowed) { want.put(r[0], Integer.parseInt(r[1])); T.ok(what + ": " + r[0] + " has a reason", r[2].length() > 20); }
        for (Map.Entry<String, Integer> e : got.entrySet()) T.eq(what + " in " + e.getKey() + " (a new one needs its reason)", want.get(e.getKey()), e.getValue());
        for (String k : want.keySet()) T.ok(what + ": listed file still has them: " + k, got.containsKey(k));
    }

    /** The code of a line: comment lines and // comments dropped, string and char literals emptied. */
    static String code(String line) {
        String t = line.trim();
        if (t.startsWith("//") || t.startsWith("*") || t.startsWith("/*")) return "";
        StringBuilder o = new StringBuilder(); boolean str = false, chr = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (str) { if (c == '\\') { i++; continue; } if (c == '"') str = false; continue; }
            if (chr) { if (c == '\\') { i++; continue; } if (c == '\'') chr = false; continue; }
            if (c == '"') { str = true; o.append("\"\""); continue; }
            if (c == '\'') { chr = true; continue; }
            if (c == '/' && i + 1 < line.length() && line.charAt(i + 1) == '/') break;
            o.append(c);
        }
        return o.toString();
    }
    /** The string literals of a line's code (comment lines and // comments left out), each followed by a newline. */
    static String literals(String line) {
        String t = line.trim(); if (t.startsWith("//") || t.startsWith("*") || t.startsWith("/*")) return "";
        StringBuilder o = new StringBuilder(); boolean str = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (str) { if (c == '\\' && i + 1 < line.length()) { o.append(line.charAt(++i)); continue; } if (c == '"') { str = false; o.append('\n'); continue; } o.append(c); continue; }
            if (c == '\'') { i += line.charAt(i + 1) == '\\' ? 3 : 2; continue; }
            if (c == '"') { str = true; continue; }
            if (c == '/' && i + 1 < line.length() && line.charAt(i + 1) == '/') break;
        }
        return o.toString();
    }
    static int count(String s, String sub) { int n = 0, i = 0; while ((i = s.indexOf(sub, i)) >= 0) { n++; i += sub.length(); } return n; }

    static final Pattern METHOD = Pattern.compile("^\\s+(?:@\\w+\\s+)*(?:(?:private|public|protected|static|final|synchronized)\\s+)*[\\w<>\\[\\],.]+\\s+(\\w+)\\s*\\(.*\\)\\s*(?:throws\\s+[\\w.,\\s]+)?\\{");
    static final java.util.Set<String> NOT_A_NAME = new java.util.HashSet<>(java.util.Arrays.asList("if", "for", "while", "switch", "catch", "synchronized", "return", "new", "throw", "else", "case", "try"));

    /** For each '.delete(' in a file's code: the name of the method it sits in (the last method header above it). */
    static List<String> deleteHomes(List<String> lines) {
        List<String> out = new ArrayList<>(); String cur = "?";
        for (String ln : lines) {
            String c = code(ln);
            String t = c.trim(); String first = t.split("[\\s(]", 2)[0];
            Matcher m = METHOD.matcher(c); if (m.find() && !NOT_A_NAME.contains(m.group(1)) && !NOT_A_NAME.contains(first) && !t.contains(" = ")) cur = m.group(1);
            for (int k = count(c, ".delete("); k > 0; k--) out.add(cur);
        }
        return out;
    }

    public static void main(String[] a) throws Exception {
        T.suite("NoDeleteGuardTest");

        // (2) the full list of delete call sites
        Map<String, Integer> got = new TreeMap<>();
        File[] fs = T.repo(SRC).listFiles();
        for (File f : fs) { if (!f.getName().endsWith(".java")) continue; int n = 0; for (String ln : T.lines(SRC + f.getName())) n += count(code(ln), ".delete("); if (n > 0) got.put(f.getName(), n); }
        Map<String, Integer> want = new TreeMap<>(); for (String[] r : ALLOWED) want.put(r[0], Integer.parseInt(r[1]));
        for (Map.Entry<String, Integer> e : got.entrySet()) T.eq("delete sites in " + e.getKey() + " (a new one needs its reason in ALLOWED)", want.get(e.getKey()), e.getValue());
        for (Map.Entry<String, Integer> e : want.entrySet()) T.ok("listed delete sites still exist: " + e.getKey(), got.containsKey(e.getKey()));
        for (String[] r : ALLOWED) T.ok("every listed site has a reason: " + r[0], r[2].length() > 20);
        Map<String, Integer> ren = new TreeMap<>(), wr = new TreeMap<>(), sql = new TreeMap<>();
        for (File f : fs) { if (!f.getName().endsWith(".java")) continue; List<String> ls = T.lines(SRC + f.getName()); StringBuilder cb = new StringBuilder(), lb = new StringBuilder();
            for (String ln : ls) { cb.append(code(ln)).append('\n'); lb.append(literals(ln)); }
            int r = count(cb.toString(), ".renameTo("), w = writers(cb.toString()), q = count(lb.toString(), "DELETE FROM");
            if (r > 0) ren.put(f.getName(), r); if (w > 0) wr.put(f.getName(), w); if (q > 0) sql.put(f.getName(), q); }
        inventory("renameTo", RENAMES, ren); inventory("writers from empty", WRITERS, wr); inventory("SQL DELETE", SQL_DELETES, sql);

        // (3) where the deletes sit
        for (String h : deleteHomes(T.lines(SRC + "SafeKeep.java"))) T.ok("SafeKeep deletes only inside drop* methods (found in " + h + ")", h.startsWith("drop"));
        for (String h : deleteHomes(T.lines(SRC + "ArchiveRead.java"))) T.eq("ArchiveRead deletes only in dropTemp", "dropTemp", h);
        for (String h : deleteHomes(T.lines(SRC + "StorageScreen.java"))) T.eq("StorageScreen deletes only in replaceDb", "replaceDb", h);
        for (String h : deleteHomes(T.lines(SRC + "Backup.java"))) T.ok("Backup deletes only in the snapshot and its rotation (found in " + h + ")", h.equals("snapshotDb") || h.equals("pruneSub"));
        String sk = T.text(SRC + "SafeKeep.java"), ss = T.text(SRC + "StorageScreen.java"), bk = T.text(SRC + "Backup.java"), ar = T.text(SRC + "ArchiveRead.java");
        // 0.135.0 (review FIX 1): Backup.copyLiveDb may drop only the cache copy's own -wal / -shm (SafeKeep.dropTemp is invisible to the .delete( inventory)
        // was: T.eq("Backup: SafeKeep.dropTemp only on the copy's own -wal/-shm", 4, count(codeOf(bk), "SafeKeep.dropTemp("));      // 0.155.0 SPACECHECK (was)
        T.eq("Backup: SafeKeep.dropTemp only on the copy's own -wal/-shm, and the database copy cut off by a full phone", 5, count(codeOf(bk), "SafeKeep.dropTemp("));      // 0.155.0 SPACECHECK
        T.eq("Backup: those calls are only the tmpWal/tmpShm pair", 2, count(codeOf(bk), "SafeKeep.dropTemp(tmpWal); SafeKeep.dropTemp(tmpShm);"));
        T.eq("dropVerified: defined once, called once", 2, count(sk, "dropVerified("));
        T.ok("dropVerified is called only on a name the two checks passed", sk.contains("for (String n : pk.removable) { File f = byName.get(n); if (f != null && dropVerified(f))"));
        T.ok("removable comes only from KeepRules.verifiedBoth", ar.contains("r.removable.addAll(KeepRules.verifiedBoth(want, r.inApp, r.outside, now));") && count(ar, "removable.add") == 1);
        T.eq("dropMirrorCopies: defined once, called once", 2, count(sk, "dropMirrorCopies("));
        T.ok("dropMirrorCopies gets only the names dropVerified removed", sk.contains("dropVerified(f)) { res.moved++; gone.add(n);") && count(sk, "gone.add(") == 1);
        T.eq("dropRestoredZip: defined once, called once", 2, count(sk, "dropRestoredZip("));
        T.ok("dropRestoredZip only after every file of the zip is back and checked", sk.contains("if (all && dropRestoredZip(z))") && sk.contains("ArchiveRead.extract(e, t) && t.length() == e.bytes && crcOf(t) == e.crc"));
        T.ok("put back never overwrites a file that is there", sk.contains("if (t.exists()) { if (t.length() == e.bytes && crcOf(t) == e.crc) already++; else { problems++; all = false; } continue; }"));
        // was: T.eq("dropOlderWeekly: defined once, called once", 2, count(sk, "dropOlderWeekly("));      // 0.155.0 KEEPDB (was)
        T.eq("dropOlderWeekly: defined once, called once", 2, count(codeOf(sk), "dropOlderWeekly("));      // 0.155.0 KEEPDB: renewed on purpose: the old line stays as a comment
        // was: int wFail = sk.indexOf("if (r.error != null || !r.checked) {                                            // nothing older is removed"), wDrop = sk.indexOf("int dropped = dropOlderWeekly(c, r.name, r.checked);");      // 0.155.0 KEEPDB (was)
        int wFail = sk.indexOf("if (r.error != null || !r.checked) {                                            // nothing older is removed"), wDrop = sk.indexOf("int dropped = KeepDb.open(c) ? 0 : dropOlderWeekly(c, r.name, r.checked);");      // 0.155.0 KEEPDB: renewed on purpose: no weekly zip goes while a damaged day log is not dealt with
        T.ok("older weekly zips go only after the new weekly zip read back whole (a failed check returns first)", wFail > 0 && wDrop > wFail && sk.indexOf("return note;", wFail) < wDrop);
        T.ok("only the weekly job rotates: the hand-made zip path never calls it", sk.indexOf("dropOlderWeekly", sk.indexOf("static String manualNow(")) > sk.indexOf("private static String weeklyLocked("));
        T.ok("the names to drop come only from KeepRules.weeklyToDrop", count(sk, "KeepRules.weeklyToDrop(") == 2 && sk.contains("makeFullZip(c, l, KeepRules.WEEKLY_PREFIX)") && sk.contains("makeFullZip(c, l, KeepRules.MANUAL_PREFIX)"));
        // was: T.eq("replaceDb: defined once, called once", 2, count(ss, "replaceDb("));      // 0.155.0 KEEPDB (was)
        T.eq("replaceDb: defined once, called once", 2, count(codeOf(ss), "replaceDb("));      // 0.155.0 KEEPDB: renewed on purpose: the old line stays as a comment
        int snap = ss.indexOf("String kept = Backup.snapshotBefore(a);"), guard = ss.indexOf("if (kept == null)"), call = ss.indexOf("replaceDb(a, dbIn);");
        T.ok("restore replaces the database only after a checked copy of it was saved", snap > 0 && guard > snap && call > guard);
        T.ok("a before-restore snapshot is never rotated away", count(bk, "if (!nm.contains(\"before_restore\")) rotating.add(nm);") == 2);
        T.ok("restore writes a differing file beside, never over the one here", ss.contains("dest = new File(new File(filesDir, RESTORED_DIR), rel);") && !ss.contains("t.delete();"));

        // (1) the removed options and their code paths
        StringBuilder all = new StringBuilder(); for (File f : fs) if (f.getName().endsWith(".java")) all.append(T.text(SRC + f.getName())).append('\n');
        String everything = all.toString();
        StringBuilder codeOnly = new StringBuilder(); for (File f : fs) if (f.getName().endsWith(".java")) for (String ln : T.lines(SRC + f.getName())) codeOnly.append(code(ln)).append('\n');
        String codeAll = codeOnly.toString();
        StringBuilder lit = new StringBuilder(); for (File f : fs) if (f.getName().endsWith(".java")) for (String ln : T.lines(SRC + f.getName())) lit.append(literals(ln));
        String texts = lit.toString();
        T.ok("the literal reader works", texts.contains("Archive now") && texts.contains("Put archived files back"));
        for (String gone : new String[] { "autoTrim(", "maybeCompact(", "ActivityStore.compact(", "CompactResult", "SQL_DELETE_DAY", "SQL_INSERT_MIN", "archApply(", "removeMirror(", "confirmTrim(", "pruneNow(", ".autoCompact", ".keepDays", "pruneLiveImu(" })
            T.ok("gone from the code: " + gone, !codeAll.contains(gone) || (gone.equals("pruneNow(") && count(codeAll, gone) == 1));
        T.ok("live IMU files (0.130.0): the roll to a new file stays, no code lists and deletes them", T.text(SRC + "MainActivity.java").contains("\"live_imu_\" + (System.currentTimeMillis() / 1000L)") && !everything.contains("startsWith(\"live_imu_\")"));
        T.ok("Backup.pruneNow has no caller left", count(codeAll, "pruneNow(") <= 1);
        for (String gone : new String[] { "Trim H10 ECG", "Delete raw history", "Nightly H10 ECG trim", "Compact old days", "set up compaction", "database snapshots (tap for 3)", "Make a compact backup zip", "Archive files older than \" + dd" })
            T.ok("gone from the screens: " + gone, !texts.contains(gone));
        T.ok("no code deletes r18 rows by day (compaction)", !everything.contains("DELETE FROM r18"));
        T.ok("the old compaction and trim settings are only reset, never read", !everything.contains("getBoolean(\"auto_compact\"") && !everything.contains("getInt(\"keep_days\"") && !everything.contains("getBoolean(\"auto\", false)")
                && sk.contains("remove(\"auto_compact\").remove(\"keep_days\")") && sk.contains("remove(\"auto\").remove(\"auto_last\").remove(\"auto_note\")"));

        // (4) the night's chain and the screens reach only the checked paths
        String rcv = T.text(SRC + "BackupReceiver.java"), dl = T.text(SRC + "DayLog.java"), act = T.text(SRC + "ActivityActivity.java"), hs = T.text(SRC + "HealthActivity.java");
        T.ok("the alarm starts the run every night", rcv.contains("Backup.startNow(c, \"alarm\");") && !rcv.contains("if (Backup.enabled(c)) Backup.startNow"));
        T.ok("the run ends with the safe keeping", bk.contains("r.keep = SafeKeep.nightly(c, l);"));
        T.ok("the alarm is not cancelled when the daily backup is off", !bk.contains("if (!enabled(c)) { am.cancel(pi);"));
        T.ok("the day log calls nothing of Storage", !codeOf(dl).contains("StorageScreen.") && !dl.contains("StorageScreen.autoTrim(app)"));
        T.ok("the Activity page calls no compaction", !act.contains("ActivityStore.compact") && !act.contains("maybeCompact"));
        T.ok("the Storage button no longer says trim", hs.contains("Storage: space, archive, weekly backup, restore") && !hs.contains("Storage: sizes, trim"));
        T.ok("Storage calls only the checked SafeKeep paths", ss.contains("SafeKeep.archiveNow(") && ss.contains("SafeKeep.putBack(") && ss.contains("SafeKeep.manualNow(") && count(codeOf(ss), ".delete(") == 3);
        T.ok("a report taken off a list is moved, not deleted", T.text(SRC + "ReadingsActivity.java").contains("SafeKeep.setAside(this, it.file)") && T.text(SRC + "NewLookActivity.java").contains("SafeKeep.setAside(this, r.file)"));
        T.ok("setAside moves through ArchiveRead.moveAside (never onto a file that is there)", sk.contains("ArchiveRead.moveAside(new File(root, \"removed\"), f, System.currentTimeMillis())") && ar.contains("return !t.exists() && f.renameTo(t);"));
        // review S fixes, by their code
        T.ok("(2) the before-restore snapshot holds the settings too", bk.contains("Uri pu = snapshotPrefs(c, st, n);") && bk.contains("snapshotDb(c, st, new Result(), true);"));
        T.ok("(3) the outside copy must equal the zip byte for byte", ar.contains("if (sameBytes(zf, w))") && sk.contains("if (!Backup.finish(c, u)) throw"));
        T.ok("(3) the weekly zip passes the pure weekly check", sk.contains("r.checked = KeepRules.weeklyChecked(finished, entries[0], (int) w[0], written[0], w[1], reported);"));
        T.ok("(3) finish says whether MediaStore finished it", bk.contains("return c.getContentResolver().update(u, done, null, null) == 1;"));
        T.ok("(4) an export unpacks within the budget", sk.contains("KeepRules.exportBudget(free(c))"));
        T.ok("(5) raw the day log has not read is never packed (no expiry)", !sk.contains("nowMs - f.mtimeMs < KeepRules.HOLD_MS") && ss.contains("SafeKeep.putBackUnread(a, KeepRules.ingMarks("));
        int lk = ss.indexOf("if (!SafeKeep.lockForRestore())"), rz = ss.indexOf("r = readZip(in, root, dbIn, prefsIn);");
        T.ok("(8) the restore holds the lock, renames the database over, and closes the app at once", lk > 0 && rz > lk && ss.contains("if (!tmp.renameTo(db))") && !ss.contains("if (good) android.os.Process.killProcess"));
        T.ok("(10) the night's run holds a wake lock, released in finally", T.text(SRC + "BackupService.java").contains("PARTIAL_WAKE_LOCK") && T.text(SRC + "BackupService.java").contains("if (wl != null && wl.isHeld()) wl.release();"));
        T.ok("(11) one export at a time", T.text(SRC + "SummaryExport.java").contains("if (!IN_RUN.compareAndSet(false, true))"));
        T.ok("(12) an outside copy remembered is looked for again", sk.contains("if (ok.contains(key) && there) continue;"));
        // review S2
        String tb = T.text(SRC + "TermuxBridge.java");
        T.ok("(R1) Termux pending lists packed files only; export streams them, checked, within the budget", !codeOf(tb).contains("unpackOne(") && tb.contains("bins.add(new Packed(dir, e));")
                && tb.contains("ArchiveRead.openChecked(((Packed) f).e)") && tb.contains("KeepRules.exportBudget("));
        T.ok("(R2) unpackOne lets copies go by last use, pins the running call, checks space", ar.contains("now - at.get(old[i].getPath()) >= PIN_MS") && ar.contains("if (!KeepRules.roomFor(dir.getUsableSpace(), e.bytes)) return null;"));
        int sy = ss.indexOf("synchronized (DayLog.class) {"), cl = ss.indexOf("DayLog.closeDb();", sy), wl = ss.indexOf("new File(db.getPath() + \"-wal\").delete();", sy), rn = ss.indexOf("if (!tmp.renameTo(db))", sy), ed = ss.indexOf("SafeKeep.dropTemp(dbIn);", rn);
        T.ok("(R3) the database stays closed from closeDb to the rename (DayLog.class held)", sy > 0 && cl > sy && wl > cl && rn > wl && ed > rn && ss.lastIndexOf("}", ed) > rn);
        T.ok("(N11) replaceDb writes the zip's database to .restore.tmp, never straight over the database", ss.contains("File tmp = new File(db.getPath() + \".restore.tmp\");") && ss.contains("copy(dbIn, tmp);") && !ss.contains("copy(dbIn, db);"));
        T.ok("(R4) the restore notification says when it failed", ss.contains("failed ? \"MG restore FAILED part way\" : \"MG restore done\""));
        T.ok("(R5) the weekly size is the file's own", sk.contains("long reported = statSize(c, u);") && sk.contains("pfd.getStatSize()"));
        T.ok("(N12) the before-restore settings snapshot is read back and checked", bk.contains("if (pu != null && !(n[0] > 0 && SafeKeep.countWhole(SafeKeep.openIn(c, pu)) == n[0])) return null;"));

        // the nightly kinds: the nights' H10 files are never packed
        T.ok("h10_rr_ and h10_log_ are not in the night's kinds", !String.join(",", KeepRules.AUTO_PREFIX).contains("h10_rr_") && !String.join(",", KeepRules.AUTO_PREFIX).contains("h10_log_"));
        T.eq("files older than 3 days", 3, KeepRules.AUTO_DAYS);

        // no network: still no INTERNET permission; the new receiver is not exported
        String man = T.text("app/src/main/AndroidManifest.xml");
        T.ok("no INTERNET permission", !man.contains("android.permission.INTERNET"));
        T.ok("BackupShareReceiver declared, not exported", Pattern.compile("android:name=\"\\.BackupShareReceiver\"\\s+android:exported=\"false\"").matcher(man).find());

        // the new pure classes stay free of Android
        for (String cls : new String[] { "KeepRules", "ArchiveRead", "ReadingFrames" }) {
            String src = T.text(SRC + cls + ".java");
            T.ok(cls + " has no android. reference", !Pattern.compile("(^|[^A-Za-z0-9_.\"/])android\\.[a-z]+\\.[A-Z*]", Pattern.MULTILINE).matcher(src).find());
        }
        System.exit(T.done());
    }

    static String codeOf(String text) { StringBuilder b = new StringBuilder(); for (String ln : text.split("\n")) b.append(code(ln)).append('\n'); return b.toString(); }
}
