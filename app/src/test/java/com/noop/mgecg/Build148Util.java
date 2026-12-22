package com.noop.mgecg;

// FILE VERSION 0.148.0 (21 Dec 2026): (VERSION) NEW. Helpers shared by the 0.148.0 suites: the code of one item's lines (tagged lines and begin .. end blocks, not its was-lines).

final class Build148Util {
    private Build148Util() {}

    /** The lines of item ITEM in text t: lines holding '// 0.148.0 ITEM' (not '(was)' lines) and the lines of its begin .. end blocks. */
    static String tagged(String t, String item) {
        StringBuilder b = new StringBuilder(); boolean in = false;
        for (String l : t.split("\n", -1)) {
            if (l.matches("\\s*// 0\\.148\\.0 " + item + " begin\\s*")) { in = true; continue; }
            if (l.matches("\\s*// 0\\.148\\.0 " + item + " end\\s*")) { in = false; continue; }
            if (l.endsWith("// 0.148.0 " + item + " (was)")) continue;
            if (in || l.contains("// 0.148.0 " + item + " ") || l.endsWith("// 0.148.0 " + item)) b.append(l).append('\n');
        }
        return b.toString();
    }
}
