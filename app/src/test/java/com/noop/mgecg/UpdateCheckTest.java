package com.noop.mgecg;

// FILE VERSION 0.151.0 (23 Dec 2026): (VERSION) the version checks read 0.151.0 / 276, renewed on purpose; un151 takes the 0.151.0 edits out first.
// FILE VERSION 0.153.0 (24 Dec 2026): (VERSION) the version checks read 0.153.0 / 279, renewed on purpose; un1520 takes the 0.153.0 edits out first.
// FILE VERSION 0.150.0 (22 Dec 2026): (VERSION) un150 (the 0.150.0 edits out of ANY file, the same rules as un149 with the 0.150.0 tag), called first by un149, so every strip chain takes the 0.150.0 edits out first and every older SHA pin stands.
// FILE VERSION 0.149.0 (21 Dec 2026): (VERSION) un149 (the 0.149.0 edits out of ANY file, the same rules as un148 with the 0.149.0 tag), called first by un148, so every strip chain takes the 0.149.0 edits out first and every older SHA pin stands.
// FILE VERSION 0.148.0 (21 Dec 2026): (VERSION) un148 (the 0.148.0 edits out of ANY file, the same rules as un147 with the 0.148.0 tag), called first by un147, so every strip chain takes the 0.148.0 edits out first and every older SHA pin stands; the version check reads 0.148.0 / 273 (renewed on purpose).
// FILE VERSION 0.147.0 (19 Dec 2026): (VERSION) un147 (the 0.147.0 edits out of ANY file, the same rules as un1461 with the 0.147.0 tag), called first by un1461, so every strip chain takes the 0.147.0 edits out first and every older SHA pin stands; the version check reads 0.147.0 / 272 (renewed on purpose).
// FILE VERSION 0.146.1 (19 Dec 2026): (VERSION) un1461 (the 0.146.1 edits out of ANY file, the same rules as un146 with the 0.146.1 tag), called first by un146, so every strip chain takes the 0.146.1 edits out first; the version check reads 0.146.1 / 271.
// FILE VERSION 0.146.0 (18 Dec 2026): (VERSION) un146 (the 0.146.0 edits out of ANY file, the same rules as un145 with the 0.146.0 tag), called first by un145, so every strip chain (un145, un144, un142, bytes142) and every older SHA pin stands; renewed on purpose: version 0.146.0 / 270 (history line order).
// FILE VERSION 0.145.0 (17 Dec 2026): (VERSION) un145 (the 0.145.0 edits out of ANY file, the same rules as un144 with the 0.145.0 tag), called first by un144, so every strip chain (un144, un142, bytes142) and every older SHA pin stands; renewed on purpose: version 0.145.0 / 269 (history line order).
// FILE VERSION 0.144.0 (17 Dec 2026): (VERSION, RULE16) un144 (the 0.144.0 edits out of ANY file: headers, begin..end blocks, was-lines restored, tagged lines dropped), called first by un142 and by bytes142 for every file, so every older SHA pin stands; renewed on purpose: version 0.144.0 / 268 (history line order), the night rule 16 check (it said 'still 15' and passed by accident after a bump through the was-line).
// FILE VERSION 0.151.1 (23 Dec 2026): (VERSION) the version checks read 0.151.1 / 277, renewed on purpose; un1511 takes the 0.151.1 edits out first.
import java.nio.charset.StandardCharsets;
import java.util.List;

/** 0.142.0 (AUTOTEST, REBUILDLOG): the self-test runs by itself once per update, a warned or failed row reaches the key log lines, the night rebuild marks itself. Pure rules plus source guards. */
public final class UpdateCheckTest {
    private UpdateCheckTest() {}

    static final String SRC = "app/src/main/java/com/noop/mgecg/";

    /** The four files as 0.141.0 left them (git f6d6c3b): the 0.142.0 edits are taken out first by every older test that pins one of them. */
    static final String DAYLOG_0141 = "d0eaaa4cecaef1bbd4041fe33387cf2d751cd88973e1e14626a82fed6caf04e9", HEALTH_0141 = "e22184b0b654fda28ba71580a88180fe9654a695fc3d63296b49b2208e10d3ba",
            MAIN_0141 = "66ea9fb1d6b89a7ec8bb77a3e687a8906f1bffc95522d321b2c4afcf206aad43", EXPORT_0141 = "eacecf4f56c1fcf9da94fa41500409a228e989a9cb09dd0bc314b4f8aa001cf9";

    // 0.155.0 VERSION begin
    /** 0.155.0: takes the 0.155.0 edits out of ANY file, first in every strip chain (un1540 calls it): '// FILE VERSION 0.155.0' header lines, blocks '// 0.155.0 <TAG> begin' .. 'end' (inclusive),
     *  was-lines '<indent>// was: <old>      // 0.155.0 <TAG> (was)' turned back into '<indent><old>', and every other line holding '// 0.155.0 '. Any other text is returned as it is. */
    /** golden.txt as before 0.155.0: QTONEGATE renewed one value on purpose (an uneven reading's QT is withheld in the table as on the tile). */      // 0.155.0 PINS
    static String golden155(String g) throws Exception {      // SEGFIX / WEIGHTBEAT renewed the ecg.* average-beat values on purpose; golden_before155.txt holds their old lines (and names the new keys)
        java.util.Map<String, String> old = new java.util.HashMap<>(); for (String l : T.text("app/src/test/java/com/noop/mgecg/golden_before155.txt").split("\n")) if (l.indexOf(" = ") > 0) old.put(l.substring(0, l.indexOf(" = ")), l);
        StringBuilder o = new StringBuilder(); boolean first = true;
        for (String l : g.split("\n", -1)) { String w = l.indexOf(" = ") > 0 ? old.get(l.substring(0, l.indexOf(" = "))) : null; if (w != null && w.endsWith(" = new in 0.155.0")) continue; if (!first) o.append('\n'); o.append(w == null ? l : w); first = false; }
        return o.toString().replace("ecg.irregular.qt.seg.qtOk = 0.0", "ecg.irregular.qt.seg.qtOk = 1.0");
    }
    static String un1550(String t) {
        String[] ls = t.split("\n", -1); StringBuilder o = new StringBuilder(); boolean in = false, first = true;
        java.util.regex.Pattern was = java.util.regex.Pattern.compile("      // 0\\.155\\.0 [A-Z0-9]+ \\(was\\)$");
        for (String l : ls) {
            String keep = null; java.util.regex.Matcher m = was.matcher(l);
            if (l.startsWith("// FILE VERSION 0.155.0")) { }
            else if (l.matches("\\s*// 0\\.155\\.0 [A-Z0-9]+ begin\\s*")) in = true;
            else if (l.matches("\\s*// 0\\.155\\.0 [A-Z0-9]+ end\\s*")) in = false;
            else if (in) { }
            else if (m.find() && l.contains("// was: ")) { int w = l.indexOf("// was: "); keep = l.substring(0, w) + l.substring(w + 8, m.start()); }
            else if (!l.contains("// 0.155.0 ")) keep = l;
            if (keep != null) { if (!first) o.append('\n'); o.append(keep); first = false; }
        }
        return o.toString();
    }
    // 0.155.0 VERSION end
    // 0.154.0 VERSION begin
    /** 0.154.0: takes the 0.154.0 edits out of ANY file, first in every strip chain (un1520 calls it): '// FILE VERSION 0.154.0' header lines, blocks '// 0.154.0 <TAG> begin' .. 'end' (inclusive),
     *  was-lines '<indent>// was: <old>      // 0.154.0 <TAG> (was)' turned back into '<indent><old>', and every other line holding '// 0.154.0 '. Any other text is returned as it is. */
    static String un1540(String t) {
        t = un1550(t);      // 0.155.0 VERSION: the 0.155.0 edits out first
        String[] ls = t.split("\n", -1); StringBuilder o = new StringBuilder(); boolean in = false, first = true;
        java.util.regex.Pattern was = java.util.regex.Pattern.compile("      // 0\\.154\\.0 [A-Z0-9]+ \\(was\\)$");
        for (String l : ls) {
            String keep = null; java.util.regex.Matcher m = was.matcher(l);
            if (l.startsWith("// FILE VERSION 0.154.0")) { }
            else if (l.matches("\\s*// 0\\.154\\.0 [A-Z0-9]+ begin\\s*")) in = true;
            else if (l.matches("\\s*// 0\\.154\\.0 [A-Z0-9]+ end\\s*")) in = false;
            else if (in) { }
            else if (m.find() && l.contains("// was: ")) { int w = l.indexOf("// was: "); keep = l.substring(0, w) + l.substring(w + 8, m.start()); }
            else if (!l.contains("// 0.154.0 ")) keep = l;
            if (keep != null) { if (!first) o.append('\n'); o.append(keep); first = false; }
        }
        return o.toString();
    }
    // 0.154.0 VERSION end
    // 0.153.0 VERSION begin
    /** 0.153.0: takes the 0.153.0 edits out of ANY file, first in every strip chain (un1511 calls it): '// FILE VERSION 0.153.0' header lines, blocks '// 0.153.0 <TAG> begin' .. 'end' (inclusive),
     *  was-lines '<indent>// was: <old>      // 0.153.0 <TAG> (was)' turned back into '<indent><old>', and every other line holding '// 0.153.0 '. Any other text is returned as it is. */
    static String un1520(String t) {
        t = un1540(t);      // 0.154.0 VERSION: the 0.154.0 edits out first
        String[] ls = t.split("\n", -1); StringBuilder o = new StringBuilder(); boolean in = false, first = true;
        java.util.regex.Pattern was = java.util.regex.Pattern.compile("      // 0\\.153\\.0 [A-Z0-9]+ \\(was\\)$");
        for (String l : ls) {
            String keep = null; java.util.regex.Matcher m = was.matcher(l);
            if (l.startsWith("// FILE VERSION 0.153.0")) { }
            else if (l.matches("\\s*// 0\\.153\\.0 [A-Z0-9]+ begin\\s*")) in = true;
            else if (l.matches("\\s*// 0\\.153\\.0 [A-Z0-9]+ end\\s*")) in = false;
            else if (in) { }
            else if (m.find() && l.contains("// was: ")) { int w = l.indexOf("// was: "); keep = l.substring(0, w) + l.substring(w + 8, m.start()); }
            else if (!l.contains("// 0.153.0 ")) keep = l;
            if (keep != null) { if (!first) o.append('\n'); o.append(keep); first = false; }
        }
        return o.toString();
    }
    // 0.153.0 VERSION end
    // 0.151.1 VERSION begin
    /** 0.151.1: takes the 0.151.1 edits out of ANY file, first in every strip chain (un151 calls it): '// FILE VERSION 0.151.1' header lines, blocks '// 0.151.1 <TAG> begin' .. 'end' (inclusive),
     *  was-lines '<indent>// was: <old>      // 0.151.1 <TAG> (was)' turned back into '<indent><old>', and every other line holding '// 0.151.1 '. Any other text is returned as it is. */
    static String un1511(String t) {
        t = un1520(t);      // 0.153.0 VERSION: the 0.153.0 edits out first
        String[] ls = t.split("\n", -1); StringBuilder o = new StringBuilder(); boolean in = false, first = true;
        java.util.regex.Pattern was = java.util.regex.Pattern.compile("      // 0\\.151\\.1 [A-Z0-9]+ \\(was\\)$");
        for (String l : ls) {
            String keep = null; java.util.regex.Matcher m = was.matcher(l);
            if (l.startsWith("// FILE VERSION 0.151.1")) { }
            else if (l.matches("\\s*// 0\\.151\\.1 [A-Z0-9]+ begin\\s*")) in = true;
            else if (l.matches("\\s*// 0\\.151\\.1 [A-Z0-9]+ end\\s*")) in = false;
            else if (in) { }
            else if (m.find() && l.contains("// was: ")) { int w = l.indexOf("// was: "); keep = l.substring(0, w) + l.substring(w + 8, m.start()); }
            else if (!l.contains("// 0.151.1 ")) keep = l;
            if (keep != null) { if (!first) o.append('\n'); o.append(keep); first = false; }
        }
        return o.toString();
    }
    // 0.151.1 VERSION end
    // 0.151.0 VERSION begin
    /** 0.151.0: takes the 0.151.0 edits out of ANY file, first in every strip chain (un150 calls it): '// FILE VERSION 0.151.0' header lines, blocks '// 0.151.0 <TAG> begin' .. 'end' (inclusive),
     *  was-lines '<indent>// was: <old>      // 0.151.0 <TAG> (was)' turned back into '<indent><old>', and every other line holding '// 0.151.0 '. Any other text is returned as it is. */
    static String un151(String t) {
        t = un1511(t);      // 0.151.1 VERSION: the 0.151.1 edits out first
        String[] ls = t.split("\n", -1); StringBuilder o = new StringBuilder(); boolean in = false, first = true;
        java.util.regex.Pattern was = java.util.regex.Pattern.compile("      // 0\\.151\\.0 [A-Z0-9]+ \\(was\\)$");
        for (String l : ls) {
            String keep = null; java.util.regex.Matcher m = was.matcher(l);
            if (l.startsWith("// FILE VERSION 0.151.0")) { }
            else if (l.matches("\\s*// 0\\.151\\.0 [A-Z0-9]+ begin\\s*")) in = true;
            else if (l.matches("\\s*// 0\\.151\\.0 [A-Z0-9]+ end\\s*")) in = false;
            else if (in) { }
            else if (m.find() && l.contains("// was: ")) { int w = l.indexOf("// was: "); keep = l.substring(0, w) + l.substring(w + 8, m.start()); }
            else if (!l.contains("// 0.151.0 ")) keep = l;
            if (keep != null) { if (!first) o.append('\n'); o.append(keep); first = false; }
        }
        return o.toString();
    }
    // 0.151.0 VERSION end
    // 0.150.0 VERSION begin
    /** 0.150.0: takes the 0.150.0 edits out of ANY file, first in every strip chain (un149 calls it): '// FILE VERSION 0.150.0' header lines, blocks '// 0.150.0 <TAG> begin' .. 'end' (inclusive),
     *  was-lines '<indent>// was: <old>      // 0.150.0 <TAG> (was)' turned back into '<indent><old>', and every other line holding '// 0.150.0 '. Any other text is returned as it is. */
    static String un150(String t) {
        t = un151(t);      // 0.151.0 VERSION: the 0.151.0 edits out first
        String[] ls = t.split("\n", -1); StringBuilder o = new StringBuilder(); boolean in = false, first = true;
        java.util.regex.Pattern was = java.util.regex.Pattern.compile("      // 0\\.150\\.0 [A-Z0-9]+ \\(was\\)$");
        for (String l : ls) {
            String keep = null; java.util.regex.Matcher m = was.matcher(l);
            if (l.startsWith("// FILE VERSION 0.150.0")) { }
            else if (l.matches("\\s*// 0\\.150\\.0 [A-Z0-9]+ begin\\s*")) in = true;
            else if (l.matches("\\s*// 0\\.150\\.0 [A-Z0-9]+ end\\s*")) in = false;
            else if (in) { }
            else if (m.find() && l.contains("// was: ")) { int w = l.indexOf("// was: "); keep = l.substring(0, w) + l.substring(w + 8, m.start()); }
            else if (!l.contains("// 0.150.0 ")) keep = l;
            if (keep != null) { if (!first) o.append('\n'); o.append(keep); first = false; }
        }
        return o.toString();
    }
    // 0.150.0 VERSION end
    // 0.149.0 VERSION begin
    /** 0.149.0: takes the 0.149.0 edits out of ANY file, first in every strip chain (un148 calls it): '// FILE VERSION 0.149.0' header lines, blocks '// 0.149.0 <TAG> begin' .. 'end' (inclusive),
     *  was-lines '<indent>// was: <old>      // 0.149.0 <TAG> (was)' turned back into '<indent><old>', and every other line holding '// 0.149.0 '. Any other text is returned as it is. */
    static String un149(String t) {
        t = un150(t);      // 0.150.0 VERSION: the 0.150.0 edits out first
        String[] ls = t.split("\n", -1); StringBuilder o = new StringBuilder(); boolean in = false, first = true;
        java.util.regex.Pattern was = java.util.regex.Pattern.compile("      // 0\\.149\\.0 [A-Z0-9]+ \\(was\\)$");
        for (String l : ls) {
            String keep = null; java.util.regex.Matcher m = was.matcher(l);
            if (l.startsWith("// FILE VERSION 0.149.0")) { }
            else if (l.matches("\\s*// 0\\.149\\.0 [A-Z0-9]+ begin\\s*")) in = true;
            else if (l.matches("\\s*// 0\\.149\\.0 [A-Z0-9]+ end\\s*")) in = false;
            else if (in) { }
            else if (m.find() && l.contains("// was: ")) { int w = l.indexOf("// was: "); keep = l.substring(0, w) + l.substring(w + 8, m.start()); }
            else if (!l.contains("// 0.149.0 ")) keep = l;
            if (keep != null) { if (!first) o.append('\n'); o.append(keep); first = false; }
        }
        return o.toString();
    }
    // 0.149.0 VERSION end
    // 0.148.0 VERSION begin
    /** 0.148.0: takes the 0.148.0 edits out of ANY file, first in every strip chain (un147 calls it): '// FILE VERSION 0.148.0' header lines, blocks '// 0.148.0 <TAG> begin' .. 'end' (inclusive),
     *  was-lines '<indent>// was: <old>      // 0.148.0 <TAG> (was)' turned back into '<indent><old>', and every other line holding '// 0.148.0 '. Any other text is returned as it is. */
    static String un148(String t) {
        t = un149(t);      // 0.149.0 VERSION: the 0.149.0 edits out first
        String[] ls = t.split("\n", -1); StringBuilder o = new StringBuilder(); boolean in = false, first = true;
        java.util.regex.Pattern was = java.util.regex.Pattern.compile("      // 0\\.148\\.0 [A-Z0-9]+ \\(was\\)$");
        for (String l : ls) {
            String keep = null; java.util.regex.Matcher m = was.matcher(l);
            if (l.startsWith("// FILE VERSION 0.148.0")) { }
            else if (l.matches("\\s*// 0\\.148\\.0 [A-Z0-9]+ begin\\s*")) in = true;
            else if (l.matches("\\s*// 0\\.148\\.0 [A-Z0-9]+ end\\s*")) in = false;
            else if (in) { }
            else if (m.find() && l.contains("// was: ")) { int w = l.indexOf("// was: "); keep = l.substring(0, w) + l.substring(w + 8, m.start()); }
            else if (!l.contains("// 0.148.0 ")) keep = l;
            if (keep != null) { if (!first) o.append('\n'); o.append(keep); first = false; }
        }
        return o.toString();
    }
    // 0.148.0 VERSION end
    // 0.147.0 VERSION begin
    /** 0.147.0: takes the 0.147.0 edits out of ANY file, first in every strip chain (un1461 calls it): '// FILE VERSION 0.147.0' header lines, blocks '// 0.147.0 <TAG> begin' .. 'end' (inclusive),
     *  was-lines '<indent>// was: <old>      // 0.147.0 <TAG> (was)' turned back into '<indent><old>', and every other line holding '// 0.147.0 '. Any other text is returned as it is. */
    static String un147(String t) {
        t = un148(t);      // 0.148.0 VERSION: the 0.148.0 edits out first
        String[] ls = t.split("\n", -1); StringBuilder o = new StringBuilder(); boolean in = false, first = true;
        java.util.regex.Pattern was = java.util.regex.Pattern.compile("      // 0\\.147\\.0 [A-Z0-9]+ \\(was\\)$");
        for (String l : ls) {
            String keep = null; java.util.regex.Matcher m = was.matcher(l);
            if (l.startsWith("// FILE VERSION 0.147.0")) { }
            else if (l.matches("\\s*// 0\\.147\\.0 [A-Z0-9]+ begin\\s*")) in = true;
            else if (l.matches("\\s*// 0\\.147\\.0 [A-Z0-9]+ end\\s*")) in = false;
            else if (in) { }
            else if (m.find() && l.contains("// was: ")) { int w = l.indexOf("// was: "); keep = l.substring(0, w) + l.substring(w + 8, m.start()); }
            else if (!l.contains("// 0.147.0 ")) keep = l;
            if (keep != null) { if (!first) o.append('\n'); o.append(keep); first = false; }
        }
        return o.toString();
    }
    // 0.147.0 VERSION end
    // 0.146.1 VERSION begin
    /** 0.146.1: takes the 0.146.1 edits out of ANY file, first in every strip chain (un146 calls it): '// FILE VERSION 0.146.1' header lines, blocks '// 0.146.1 <TAG> begin' .. 'end' (inclusive),
     *  was-lines '<indent>// was: <old>      // 0.146.1 <TAG> (was)' turned back into '<indent><old>', and every other line holding '// 0.146.1 '. Any other text is returned as it is. */
    static String un1461(String t) {
        t = un147(t);      // 0.147.0 VERSION: the 0.147.0 edits out first
        String[] ls = t.split("\n", -1); StringBuilder o = new StringBuilder(); boolean in = false, first = true;
        java.util.regex.Pattern was = java.util.regex.Pattern.compile("      // 0\\.146\\.1 [A-Z0-9]+ \\(was\\)$");
        for (String l : ls) {
            String keep = null; java.util.regex.Matcher m = was.matcher(l);
            if (l.startsWith("// FILE VERSION 0.146.1")) { }
            else if (l.matches("\\s*// 0\\.146\\.1 [A-Z0-9]+ begin\\s*")) in = true;
            else if (l.matches("\\s*// 0\\.146\\.1 [A-Z0-9]+ end\\s*")) in = false;
            else if (in) { }
            else if (m.find() && l.contains("// was: ")) { int w = l.indexOf("// was: "); keep = l.substring(0, w) + l.substring(w + 8, m.start()); }
            else if (!l.contains("// 0.146.1 ")) keep = l;
            if (keep != null) { if (!first) o.append('\n'); o.append(keep); first = false; }
        }
        return o.toString();
    }
    // 0.146.1 VERSION end
    // 0.146.0 VERSION begin
    /** 0.146.0: takes the 0.146.0 edits out of ANY file, first in every strip chain (un145 calls it): '// FILE VERSION 0.146.0' header lines, blocks '// 0.146.0 <TAG> begin' .. 'end' (inclusive),
     *  was-lines '<indent>// was: <old>      // 0.146.0 <TAG> (was)' turned back into '<indent><old>', and every other line holding '// 0.146.0 '. Any other text is returned as it is. */
    static String un146(String t) {
        t = un1461(t);      // 0.146.1 VERSION: the 0.146.1 edits out first
        String[] ls = t.split("\n", -1); StringBuilder o = new StringBuilder(); boolean in = false, first = true;
        java.util.regex.Pattern was = java.util.regex.Pattern.compile("      // 0\\.146\\.0 [A-Z0-9]+ \\(was\\)$");
        for (String l : ls) {
            String keep = null; java.util.regex.Matcher m = was.matcher(l);
            if (l.startsWith("// FILE VERSION 0.146.0")) { }
            else if (l.matches("\\s*// 0\\.146\\.0 [A-Z0-9]+ begin\\s*")) in = true;
            else if (l.matches("\\s*// 0\\.146\\.0 [A-Z0-9]+ end\\s*")) in = false;
            else if (in) { }
            else if (m.find() && l.contains("// was: ")) { int w = l.indexOf("// was: "); keep = l.substring(0, w) + l.substring(w + 8, m.start()); }
            else if (!l.contains("// 0.146.0 ")) keep = l;
            if (keep != null) { if (!first) o.append('\n'); o.append(keep); first = false; }
        }
        return o.toString();
    }
    // 0.146.0 VERSION end
    // 0.145.0 VERSION begin
    /** 0.145.0: takes the 0.145.0 edits out of ANY file, first in every strip chain (un144 calls it): '// FILE VERSION 0.145.0' header lines, blocks '// 0.145.0 <TAG> begin' .. 'end' (inclusive),
     *  was-lines '<indent>// was: <old>      // 0.145.0 <TAG> (was)' turned back into '<indent><old>', and every other line holding '// 0.145.0 '. Any other text is returned as it is. */
    static String un145(String t) {
        t = un146(t);      // 0.146.0 VERSION: the 0.146.0 edits out first
        String[] ls = t.split("\n", -1); StringBuilder o = new StringBuilder(); boolean in = false, first = true;
        java.util.regex.Pattern was = java.util.regex.Pattern.compile("      // 0\\.145\\.0 [A-Z0-9]+ \\(was\\)$");
        for (String l : ls) {
            String keep = null; java.util.regex.Matcher m = was.matcher(l);
            if (l.startsWith("// FILE VERSION 0.145.0")) { }
            else if (l.matches("\\s*// 0\\.145\\.0 [A-Z0-9]+ begin\\s*")) in = true;
            else if (l.matches("\\s*// 0\\.145\\.0 [A-Z0-9]+ end\\s*")) in = false;
            else if (in) { }
            else if (m.find() && l.contains("// was: ")) { int w = l.indexOf("// was: "); keep = l.substring(0, w) + l.substring(w + 8, m.start()); }
            else if (!l.contains("// 0.145.0 ")) keep = l;
            if (keep != null) { if (!first) o.append('\n'); o.append(keep); first = false; }
        }
        return o.toString();
    }

    // 0.145.0 VERSION end
    /** 0.144.0: takes the 0.144.0 edits out of ANY file, first in every strip chain: '// FILE VERSION 0.144.0' header lines, blocks '// 0.144.0 <TAG> begin' .. 'end' (inclusive),
     *  was-lines '<indent>// was: <old>      // 0.144.0 <TAG> (was)' turned back into '<indent><old>', and every other line holding '// 0.144.0 '. Any other text is returned as it is. */
    static String un144(String t) {
        t = un145(t);      // 0.145.0 VERSION: the 0.145.0 edits out first
        String[] ls = t.split("\n", -1); StringBuilder o = new StringBuilder(); boolean in = false, first = true;
        java.util.regex.Pattern was = java.util.regex.Pattern.compile("      // 0\\.144\\.0 [A-Z0-9]+ \\(was\\)$");
        for (String l : ls) {
            String keep = null; java.util.regex.Matcher m = was.matcher(l);
            if (l.startsWith("// FILE VERSION 0.144.0")) { }
            else if (l.matches("\\s*// 0\\.144\\.0 [A-Z0-9]+ begin\\s*")) in = true;
            else if (l.matches("\\s*// 0\\.144\\.0 [A-Z0-9]+ end\\s*")) in = false;
            else if (in) { }
            else if (m.find() && l.contains("// was: ")) { int w = l.indexOf("// was: "); keep = l.substring(0, w) + l.substring(w + 8, m.start()); }
            else if (!l.contains("// 0.144.0 ")) keep = l;
            if (keep != null) { if (!first) o.append('\n'); o.append(keep); first = false; }
        }
        return o.toString();
    }

    /** Takes the 0.142.0 edits out of DayLog.java, HealthActivity.java, MainActivity.java or SummaryExport.java: the '// FILE VERSION 0.142.0' header lines and every line with '// 0.142.0 ' go;
     *  a '// was142: <line>' comment comes back as that line (same indent) and the line after it (its tagged replacement) goes. Any other text is returned as it is. */
    static String un142(String t) {
        t = un144(t);      // 0.144.0: the 0.144.0 edits out first (every caller of un142 / bytes142)
        String[] ls = t.split("\n", -1); StringBuilder o = new StringBuilder(); boolean first = true;
        for (int i = 0; i < ls.length; i++) {
            String l = ls[i], tr = l.trim();
            String out;
            if (l.startsWith("// FILE VERSION 0.142.0")) continue;
            else if (tr.startsWith("// was142: ")) { out = l.substring(0, l.indexOf("// was142: ")) + tr.substring("// was142: ".length()); if (i + 1 < ls.length && ls[i + 1].contains("// 0.142.0 ")) i++; }      // the tagged replacement goes; a was142 line without one is only restored (the SHA pins then show it)
            else if (l.contains("// 0.142.0 ")) continue;
            else out = l;
            if (!first) o.append('\n'); o.append(out); first = false;
        }
        return o.toString();
    }

    /** The bytes of a main-source file, with the 0.142.0 edits out when it is one of the four files they touch (older tests pin those files' SHA-256 as 0.141.0 left them). */
    static byte[] bytes142(java.io.File f) throws Exception {
        byte[] b = java.nio.file.Files.readAllBytes(f.toPath()); String n = f.getName();
        if (!n.equals("DayLog.java") && !n.equals("HealthActivity.java") && !n.equals("MainActivity.java") && !n.equals("SummaryExport.java")) return un144(new String(b, StandardCharsets.UTF_8)).getBytes(StandardCharsets.UTF_8);      // 0.144.0: any file
        return un142(new String(b, StandardCharsets.UTF_8)).getBytes(StandardCharsets.UTF_8);
    }

    /** The was142 lines and the lines tagged '// 0.142.0 ' (not the FILE VERSION header lines), in file order, joined by newlines. */
    static String taggedLines(String t) {
        StringBuilder o = new StringBuilder(); boolean first = true;
        for (String l : t.split("\n", -1)) {
            if (l.startsWith("// FILE VERSION 0.142.0")) continue;
            if (l.trim().startsWith("// was142: ") || l.contains("// 0.142.0 ")) { if (!first) o.append('\n'); o.append(l); first = false; }
        }
        return o.toString();
    }

    static String sha(byte[] b) throws Exception {
        java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256"); StringBuilder x = new StringBuilder();
        for (byte v : md.digest(b)) x.append(String.format("%02x", v));
        return x.toString();
    }

    public static void main(String[] args) throws Exception {
        T.suite("UpdateCheckTest");
        int WARN = SelfTestLogic.WARN, FAIL = SelfTestLogic.FAIL, OK = SelfTestLogic.OK, INFO = SelfTestLogic.INFO;

        // ---- when it runs
        T.ok("never run, a real build: due", SelfTestLogic.autoDue(0, 266));
        T.ok("ran for this versionCode: not due", !SelfTestLogic.autoDue(266, 266));
        T.ok("ran for the one before: due", SelfTestLogic.autoDue(265, 266));
        T.ok("a build whose code is unknown (0) never runs it", !SelfTestLogic.autoDue(0, 0) && !SelfTestLogic.autoDue(265, 0));
        T.ok("a downgrade runs it too (the code differs)", SelfTestLogic.autoDue(266, 265));

        // ---- the line that says why
        String l = SelfTestLogic.autoLine(265, 266, 15, 15, "NIGHT_REBUILD done rule=14->15 nights=55 ms=34000");
        T.eq("why line", "SELFTEST_AUTO code=266 prev=265 night_rule=15/15 rebuild_last=NIGHT_REBUILD done rule=14->15 nights=55 ms=34000", l);
        T.eq("no rebuild line yet", "SELFTEST_AUTO code=266 prev=0 night_rule=14/15 rebuild_last=none", SelfTestLogic.autoLine(0, 266, 14, 15, ""));
        T.eq("null rebuild line", "SELFTEST_AUTO code=266 prev=0 night_rule=14/15 rebuild_last=none", SelfTestLogic.autoLine(0, 266, 14, 15, null));
        T.ok("one line, 300 characters at most", SelfTestLogic.autoLine(1, 2, 3, 4, "x\ny" + new String(new char[500]).replace('\0', 'z')).length() <= 300 && !SelfTestLogic.autoLine(1, 2, 3, 4, "a\nb").contains("\n"));

        // ---- the rows that reach the log
        List<SelfTestLogic.Row> rows = SelfTestLogic.newList();
        rows.add(new SelfTestLogic.Row("db", "Database", OK, "fine"));
        rows.add(new SelfTestLogic.Row("link", "Strap link", WARN, "Strap not in reach (named strap here)"));
        rows.add(new SelfTestLogic.Row("logger", "Logger survival", WARN, "5 gaps\nof 30 min or more"));
        rows.add(new SelfTestLogic.Row("crash", "Last crash", FAIL, "3 min ago: NullPointerException"));
        rows.add(new SelfTestLogic.Row("batt", "Battery optimisation", INFO, "info only"));
        List<String> d = SelfTestLogic.detailLines(rows);
        T.eq("two rows reach the log (not OK, not INFO, not the link)", 2, d.size());
        T.eq("a warned row", "SELFTEST_ROW logger=WARN 5 gaps of 30 min or more", d.get(0));
        T.eq("a failed row", "SELFTEST_ROW crash=FAIL 3 min ago: NullPointerException", d.get(1));
        T.ok("the strap-link row's text is never logged", !d.toString().contains("named strap"));
        rows.clear(); rows.add(new SelfTestLogic.Row("logger", "x", WARN, new String(new char[400]).replace('\0', 'q')));
        T.ok("a long detail is cut", SelfTestLogic.detailLines(rows).get(0).length() <= "SELFTEST_ROW logger=WARN ".length() + 220);
        rows.clear(); rows.add(new SelfTestLogic.Row("link", "Strap link", FAIL, "named strap"));
        T.eq("a failed strap-link row is left out too", 0, SelfTestLogic.detailLines(rows).size());
        T.eq("a clean run logs no row", 0, SelfTestLogic.detailLines(SelfTestLogic.newList()).size());

        // ---- the rebuild line
        T.eq("start", "NIGHT_REBUILD start rule=14->15", SelfTestLogic.nightRebuildLine("start", 14, 15, 0, 0L));
        T.eq("done", "NIGHT_REBUILD done rule=14->15 nights=55 ms=34123", SelfTestLogic.nightRebuildLine("done", 14, 15, 55, 34123L));
        T.eq("error", "NIGHT_REBUILD error SQLiteException rule=14->15 nights=3 ms=900", SelfTestLogic.nightRebuildLine("error SQLiteException", 14, 15, 3, 900L));

        // ---- the export's key lines take them
        for (String tok : new String[] { "SELFTEST", "NIGHT_REBUILD" }) T.ok("key lines take " + tok, java.util.Arrays.asList(SummaryExport.LOG_TOKENS).contains(tok));
        T.ok("key line: SELFTEST", SummaryExport.isLinkLine("2026-12-16 08:30:00.000\t1797400000000\tSELFTEST PASS v0.142.0-pro copy=A ok=7 warn=0 fail=0 info=2 | db=PASS"));
        T.ok("key line: SELFTEST_AUTO", SummaryExport.isLinkLine("2026-12-16 08:30:00.000\t1797400000000\tSELFTEST_AUTO code=266 prev=265 night_rule=15/15 rebuild_last=none"));
        T.ok("key line: SELFTEST_ROW", SummaryExport.isLinkLine("2026-12-16 08:30:00.000\t1797400000000\tSELFTEST_ROW logger=WARN 5 gaps"));
        T.ok("key line: NIGHT_REBUILD", SummaryExport.isLinkLine("2026-12-16 08:30:00.000\t1797400000000\tNIGHT_REBUILD done rule=14->15 nights=55 ms=34123"));
        T.ok("old tokens kept", java.util.Arrays.asList(SummaryExport.LOG_TOKENS).containsAll(java.util.Arrays.asList("PROCESS_EXIT", "LOGGER_HEALTH", "LAST_CRASH", "LOG_FILE_OPENED", "LOGGER_ALARM", "CAPTURE_", "DAYLOG_", "EVENT id=124")));
        T.ok("still not a key line: an R18 decode line", !SummaryExport.isLinkLine("2026-12-16 08:30:00.000\t1797400000000\tR18_DECODE ts=1797281300 hr=61"));

        // ---- the 0.142.0 edits of DayLog, HealthActivity, MainActivity and SummaryExport are tagged lines only: take them out and the 0.141.0 file comes back byte for byte
        String[][] was = { { "DayLog.java", DAYLOG_0141 }, { "HealthActivity.java", HEALTH_0141 }, { "MainActivity.java", MAIN_0141 }, { "SummaryExport.java", EXPORT_0141 } };
        for (String[] w : was) {
            String cur = T.text(SRC + w[0]);
            T.ok(w[0] + ": carries its 0.142.0 edit", cur.contains("0.142.0"));
            T.eq(w[0] + " with the 0.142.0 lines out = the 0.141.0 file (git f6d6c3b, SHA-256)", w[1], sha(un142(cur).getBytes(StandardCharsets.UTF_8)));
        }
        // the pins of older tests read these four files through un142, so a line tagged 0.142.0 is invisible to them: the tagged lines are counted here, per file, and none may touch the strap, a stored format or a query
        int[][] want = { { 1, 11, 1 }, { 1, 3, 0 }, { 1, 1, 0 }, { 1, 1, 1 } };      // header lines, tagged lines, was142 lines: DayLog, HealthActivity, MainActivity, SummaryExport
        for (int k = 0; k < was.length; k++) {
            int hdr = 0, tag = 0, wz = 0; StringBuilder code = new StringBuilder();
            for (String ln : T.text(SRC + was[k][0]).split("\n", -1)) {
                if (ln.startsWith("// FILE VERSION 0.142.0")) hdr++;
                else if (ln.trim().startsWith("// was142: ")) wz++;
                else if (ln.contains("// 0.142.0 ")) { tag++; code.append(ln).append('\n'); }
            }
            T.eq(was[k][0] + ": header / tagged / was142 line counts", java.util.Arrays.toString(want[k]), java.util.Arrays.toString(new int[] { hdr, tag, wz }));
            for (String bad : new String[] { "Gatt", "writeCharacteristic", "execSQL", "insertWith", "delete(", "sendCommand", "Protocol.", "put(\"", "putBlob", "update(" })
                T.ok(was[k][0] + ": no tagged line holds '" + bad + "'", !code.toString().contains(bad));
        }
        // the counts and the deny-list above are not enough alone (a tagged line can hold more than it shows), so the TEXT of the tagged lines is pinned per file (SHA-256 of the was142 and tagged lines, in file order, joined by newlines): any change to them fails here and is renewed on purpose, with the diff read
        String[] taggedSha = { "b8aa5c5606d238e265307493da0f2205f2d4195946e9afdd2e4a848235908918", "6758d6872790e8f89454cfd15176499bf435af42cf515cc1983f75bbd28a7766", "0f9a7ed360c91cfd80ac4083eb92771acc41a57ababdeb759210ee8f7f032e2e", "814b164f2859341dffcee29d02eaa098905b75d6210c66ccf5411ec7fe548d12" };
        for (int k = 0; k < was.length; k++) T.eq(was[k][0] + ": the 0.142.0 tagged and was142 lines are exactly the reviewed ones (SHA-256)", taggedSha[k], sha(taggedLines(T.text(SRC + was[k][0])).getBytes(StandardCharsets.UTF_8)));
        T.eq("un142 changes nothing in a file without its tags", "a\nb\n", un142("a\nb\n"));
        T.eq("un142 drops a tagged line and a header", "a\nc\n", un142("a\nb  // 0.142.0 X\n// FILE VERSION 0.142.0 (x)\nc\n"));
        T.eq("un142 keeps the line after a was142 line when it is not tagged", "x\n    orig();\nkeep();\ny\n", un142("x\n    // was142: orig();\nkeep();\ny\n"));
        T.eq("un142 restores a was142 line with its indent and drops the line after it", "x\n    orig();\ny\n", un142("x\n    // was142: orig();\n    new();  // 0.142.0 X\ny\n"));

        // ---- source guards: where it is called, and that the night rule did not move
        String ma = T.text(SRC + "MainActivity.java");
        T.ok("the auto run is the last step of the startup-diag worker thread (right after the LAST_CRASH try / catch)", ma.contains("            } catch (Throwable ignored) { }\n            SelfTest.autoRunIfDue(MainActivity.this);      // 0.142.0 AUTOTEST: once per update, 60 s after the start, on its own daemon thread\n        } }, \"startup-diag\").start();") && ma.indexOf("SelfTest.autoRunIfDue(MainActivity.this);") > ma.indexOf("private void initRawLogFile()"));
        String st = T.text(SRC + "SelfTest.java");
        T.ok("auto run: once per process (AtomicBoolean) and the version is marked only after a finished run", st.contains("AUTO_STARTED.compareAndSet(false, true)") && st.indexOf("runAndRecord(c);") > 0 && st.indexOf("runAndRecord(c);") < st.indexOf("if (rows.isEmpty()) return;") && st.indexOf("if (rows.isEmpty()) return;") < st.indexOf("putInt(\"auto_code\", code)"));
        T.ok("auto run: its own daemon thread, application context only, interrupt flag kept", st.contains("t.setDaemon(true);") && st.contains("new Thread(new Runnable()") && st.contains("Thread.currentThread().interrupt(); return;") && st.indexOf("new Thread(new Runnable()") < st.indexOf("Thread.sleep(AUTO_DELAY_MS)") && !st.contains("MainActivity.this") && st.contains("final Context c = ctx.getApplicationContext();") && !st.substring(st.indexOf("new Thread(new Runnable()")).contains("ctx."));
        T.ok("auto run waits before it reads (the first screen and the rebuild come first)", st.contains("Thread.sleep(AUTO_DELAY_MS)") && SelfTest.AUTO_DELAY_MS >= 30_000L);
        T.ok("auto run never throws (whole body in try / catch)", st.indexOf("static void autoRunIfDue(Context ctx) {\n        try {") > 0);
        T.ok("the self-test stays read-only: no strap, BLE or write call in SelfTest", !st.contains("Gatt") && !st.contains("writeCharacteristic") && !st.contains("execSQL") && !st.contains("insert"));
        String dl = T.text(SRC + "DayLog.java");
        // was: T.ok("DayLog: the night rule is 16 (0.144.0 RULE16: renewed on purpose; was 'still 15', which passed by accident after a bump through the was-line)", DayLog.NIGHT_RULE == 16 && dl.contains("    static final int NIGHT_RULE = 16;      // 0.144.0 RULE16"));      // 0.149.0 R (was)
        T.ok("DayLog: the night rule is 18 (0.150.0 M1: renewed on purpose; the rule-17 line kept as its was-line, the rule-16 one under it)", DayLog.NIGHT_RULE == 18 && dl.contains("    static final int NIGHT_RULE = 18;      // 0.150.0 M1") && dl.contains("    // was: static final int NIGHT_RULE = 17;      // 0.149.0 R") && dl.contains("    // was: static final int NIGHT_RULE = 16;      // 0.144.0 RULE16"));      // 0.150.0 M1: renewed on purpose: night rule 18 / rest rule 8 (0.150.0: M1 the sleep-start credit shown as light, N the placement in the stager cache key)
        // was: T.ok("DayLog: the night rule is 17 (0.149.0 R: renewed on purpose; the rule-16 line kept as its was-line)", DayLog.NIGHT_RULE == 17 && dl.contains("    static final int NIGHT_RULE = 17;      // 0.149.0 R") && dl.contains("    // was: static final int NIGHT_RULE = 16;      // 0.144.0 RULE16"));      // 0.149.0 R: renewed on purpose: night rule 17 (STAGER2 on strap-only nights + the onset frame)      // 0.150.0 M1 (was)
        int del = dl.indexOf("d.execSQL(\"DELETE FROM night_stats\")"), note = dl.indexOf("rebuildFrom = r0; rebuildT0 = System.nanoTime();"), start = dl.indexOf("SelfTestLogic.nightRebuildLine(\"start\""), done = dl.indexOf("SelfTestLogic.nightRebuildLine(\"done\""), err = dl.indexOf("SelfTestLogic.nightRebuildLine(\"error \"");
        T.ok("DayLog: the rule behind is noted before the delete, the start line only after it (and only when the bump went through), done after clearNewRange, error in the catch", note > 0 && note < del && start > del && dl.indexOf("else rebuildFrom = -1;") > start && done > dl.indexOf("clearNewRange(c, fresh);") && err > done && dl.indexOf("} catch (Throwable t) { if (rebuildFrom >= 0)") < err);
        int nh = dl.indexOf("if (!have) {"), rb = dl.indexOf("rebuilt++;"), oa = dl.indexOf("out.add(s);", rb);
        T.ok("DayLog: rebuilt++ counts a night worked out (inside the if (!have) branch, after its insert)", nh > 0 && rb > nh && rb > dl.indexOf("d.insertWithOnConflict(\"night_stats\"") && oa > rb && dl.substring(nh, rb).indexOf("\n                }\n                out.add(s);") < 0);
        T.ok("DayLog: the rebuild log never throws", dl.contains("private static void rebuildLog(Context c, String line) {      // 0.142.0 REBUILDLOG\n        try { MainActivity.appLog(line); } catch (Throwable ignored) { }"));
        T.ok("SelfTestLogic is pure (no android.)", !T.text(SRC + "SelfTestLogic.java").contains("android."));
        String bg = T.text("app/build.gradle");
        // was: T.ok("version 0.144.0, code 268", bg.contains("versionCode 268") && bg.contains("'0.144.0-pro'") && bg.contains("'0.144.0-pro-B'") && bg.contains("'0.144.0-pro-C'"));      // 0.144.0 VERSION: renewed on purpose (was 0.143.0 / 267: the version bump of 0.144.0)      // 0.145.0 VERSION (was)
        // was: T.ok("version 0.145.0, code 269", bg.contains("versionCode 269") && bg.contains("'0.145.0-pro'") && bg.contains("'0.145.0-pro-B'") && bg.contains("'0.145.0-pro-C'") && bg.contains("'0.145.0-pro-H'"));      // 0.145.0 VERSION: renewed on purpose (was 0.144.0 / 268: the version bump of 0.145.0)      // 0.146.0 VERSION (was)
        // was: T.ok("version 0.146.0, code 270", bg.contains("versionCode 270") && bg.contains("'0.146.0-pro'") && bg.contains("'0.146.0-pro-B'") && bg.contains("'0.146.0-pro-C'") && bg.contains("'0.146.0-pro-H'"));      // 0.146.0 VERSION: renewed on purpose (was 0.145.0 / 269: the version bump of 0.146.0)      // 0.146.1 VERSION (was)
        // was: T.ok("version 0.146.1, code 271", bg.contains("versionCode 271") && bg.contains("'0.146.1-pro'") && bg.contains("'0.146.1-pro-B'") && bg.contains("'0.146.1-pro-C'") && bg.contains("'0.146.1-pro-H'"));      // 0.146.1 VERSION: renewed on purpose (0.146.1 / 271)      // 0.147.0 VERSION (was)
        // was: T.ok("version 0.147.0, code 272", bg.contains("versionCode 272") && bg.contains("'0.147.0-pro'") && bg.contains("'0.147.0-pro-B'") && bg.contains("'0.147.0-pro-C'") && bg.contains("'0.147.0-pro-H'"));      // 0.147.0 VERSION: renewed on purpose (0.147.0 / 272)      // 0.148.0 VERSION (was)
        // was: T.ok("version 0.148.0, code 273", bg.contains("versionCode 273") && bg.contains("'0.148.0-pro'") && bg.contains("'0.148.0-pro-B'") && bg.contains("'0.148.0-pro-C'") && bg.contains("'0.148.0-pro-H'"));      // 0.148.0 VERSION: renewed on purpose (0.148.0 / 273)      // 0.149.0 VERSION (was)
        // was: T.ok("version 0.149.0, code 274", bg.contains("versionCode 274") && bg.contains("'0.149.0-pro'") && bg.contains("'0.149.0-pro-B'") && bg.contains("'0.149.0-pro-C'") && bg.contains("'0.149.0-pro-H'"));      // 0.149.0 VERSION: renewed on purpose (0.149.0 / 274)      // 0.150.0 VERSION (was)
        // was: T.ok("version 0.150.0, code 275", bg.contains("versionCode 275") && bg.contains("'0.150.0-pro'") && bg.contains("'0.150.0-pro-B'") && bg.contains("'0.150.0-pro-C'") && bg.contains("'0.150.0-pro-H'"));      // 0.150.0 VERSION: renewed on purpose (0.150.0 / 275)      // 0.151.0 VERSION (was)
        // was: T.ok("version 0.151.0, code 276", bg.contains("versionCode 276") && bg.contains("'0.151.0-pro'") && bg.contains("'0.151.0-pro-B'") && bg.contains("'0.151.0-pro-C'") && bg.contains("'0.151.0-pro-H'"));      // 0.150.0 VERSION: renewed on purpose (0.150.0 / 275)      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION (was)
        // was: T.ok("version 0.151.1, code 277", bg.contains("versionCode 277") && bg.contains("'0.151.1-pro'") && bg.contains("'0.151.1-pro-B'") && bg.contains("'0.151.1-pro-C'") && bg.contains("'0.151.1-pro-H'"));      // 0.150.0 VERSION: renewed on purpose (0.150.0 / 275)      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION: renewed on purpose      // 0.153.0 VERSION (was)
        T.ok("version 0.155.0, code 282", bg.contains("versionCode 282") && bg.contains("'0.155.0-pro'") && bg.contains("'0.155.0-pro-B'") && bg.contains("'0.155.0-pro-C'") && bg.contains("'0.155.0-pro-H'"));      // 0.150.0 VERSION: renewed on purpose (0.150.0 / 275)      // 0.151.0 VERSION: renewed on purpose      // 0.151.1 VERSION: renewed on purpose      // 0.153.0 VERSION: renewed on purpose      // 0.154.0 VERSION: renewed on purpose
        T.ok("the 0.143.0 history line is kept under the 0.144.0 one, the 0.142.0 line under that", bg.contains("\n// 0.144.0 (versionCode 268): ") && bg.indexOf("// 0.144.0 (versionCode 268): ") < bg.indexOf("// 0.143.0 (versionCode 267): ") && bg.indexOf("// 0.143.0 (versionCode 267): ") < bg.indexOf("// 0.142.0 (versionCode 266): "));      // 0.144.0 VERSION: renewed on purpose
        T.ok("the 0.144.0 history line is kept under the 0.145.0 one", bg.contains("\n// 0.145.0 (versionCode 269): ") && bg.indexOf("// 0.145.0 (versionCode 269): ") < bg.indexOf("// 0.144.0 (versionCode 268): "));      // 0.145.0 VERSION
        T.ok("the 0.145.0 history line is kept under the 0.146.0 one", bg.contains("\n// 0.146.0 (versionCode 270): ") && bg.indexOf("// 0.146.0 (versionCode 270): ") < bg.indexOf("// 0.145.0 (versionCode 269): "));      // 0.146.0 VERSION
        T.ok("the 0.146.1 history line is kept under the 0.147.0 one", bg.contains("\n// 0.147.0 (versionCode 272): ") && bg.indexOf("// 0.147.0 (versionCode 272): ") < bg.indexOf("// 0.146.1 (versionCode 271): "));      // 0.147.0 VERSION
        T.ok("the 0.147.0 history line is kept under the 0.148.0 one", bg.contains("\n// 0.148.0 (versionCode 273): ") && bg.indexOf("// 0.148.0 (versionCode 273): ") < bg.indexOf("// 0.147.0 (versionCode 272): "));      // 0.148.0 VERSION
        T.ok("no INTERNET permission", !T.text("app/src/main/AndroidManifest.xml").contains("android.permission.INTERNET"));
        System.exit(T.done());
    }
}
