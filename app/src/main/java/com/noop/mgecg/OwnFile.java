package com.noop.mgecg;

// FILE VERSION 0.151.0 (23 Dec 2026): (RECVFIX) is this file inside one of the app's own folders? Pure.

import java.io.File;

final class OwnFile {
    private OwnFile() {}
    /** True when f, with every .. and link followed, lies inside one of the folders (null folders are skipped). */
    static boolean inside(File f, File... dirs) {
        if (f == null || dirs == null) return false;
        try {
            String p = f.getCanonicalPath();
            for (File d : dirs) if (d != null && p.startsWith(d.getCanonicalPath() + File.separator)) return true;
        } catch (Throwable ignored) { }
        return false;
    }
}
