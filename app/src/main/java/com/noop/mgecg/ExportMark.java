package com.noop.mgecg;

// FILE VERSION 0.147.0 (19 Dec 2026): (E1) copy H says copy=H in both copyLetter() (its package is not one of the three, and before this its files said copy=A).
// FILE VERSION 0.108.0 (2 Dec 2026): NEW. The first line of every manifest / README / index the app writes into Download for the owner:
//   made_by=MG Heart <versionName> copy=<A|B|C> kind=<kind>
// so a census of the Download folder can tell app exports from test fixtures and source files (census 2 Dec counted Kotlin/Swift tests and
// frame_integrity_oracle.json as data). Kinds used: full_pull, full_pull_batch, export_24h, export_7d, export_all (and <kind>_raw_history). Pure apart from the Context overloads.

import android.content.Context;

final class ExportMark {
    private ExportMark() {}

    /** The key every marked file starts with. */
    static final String KEY = "made_by=MG Heart ";

    /** A, B or C from the build flags (CopyB). Pure. */
    // was: static String copyLetter() { return CopyB.C ? "C" : (CopyB.B ? "B" : "A"); }      // 0.147.0 E1 (was)
    static String copyLetter() { return CopyB.H ? "H" : CopyB.C ? "C" : (CopyB.B ? "B" : "A"); }      // 0.147.0 E1: copy H says H (audit S4)

    /** A, B or C from the package name (TriGo.suffix); falls back to the build flags when the package is not one of the three. */
    static String copyLetter(Context c) {
        try {
            if (CopyB.H) return "H";      // 0.147.0 E1: copy H's package is not one of TriGo's three; before, its exports said copy=A (audit S4)
            String s = TriGo.suffix(c.getPackageName());
            if ("A".equals(s) || "B".equals(s) || "C".equals(s)) return s;
        } catch (Throwable ignored) { }
        return copyLetter();
    }

    /** "made_by=MG Heart 0.108.0-pro copy=A kind=full_pull" (no line end). Spaces in the version or kind are replaced by '_' so the line stays three key=value fields after "MG Heart". Pure. */
    static String line(String versionName, String copy, String kind) {
        String v = versionName == null || versionName.trim().isEmpty() ? "?" : versionName.trim().replace(' ', '_');
        String c = copy == null || copy.isEmpty() ? copyLetter() : copy;
        String k = kind == null || kind.trim().isEmpty() ? "unknown" : kind.trim().replace(' ', '_');
        return KEY + v + " copy=" + c + " kind=" + k;
    }

    /** The same line with the version name and copy letter read from the running app. */
    static String line(Context c, String kind) {
        String ver = "?";
        try { ver = c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName; } catch (Throwable ignored) { }
        return line(ver, copyLetter(c), kind);
    }

    /** True when a text starts with the made_by line (for a reader that sorts the Download folder). Pure. */
    static boolean isMarked(String firstLine) { return firstLine != null && firstLine.startsWith(KEY); }
}
