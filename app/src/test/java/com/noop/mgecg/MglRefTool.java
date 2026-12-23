package com.noop.mgecg;

// FILE VERSION 0.151.0 (23 Dec 2026): (MGLAB) NEW. Not a test: writes app/src/main/assets/af200_ref.tsv, the self-check's answers of the analyser as built (id, word, rate). Run it after every
// change of the analyser, from the repository root (about 40 s), with run_tests.sh's classes:
//   java -cp "$MG_TEST_OUT/test:$MG_TEST_OUT/main:/path/to/android.jar" com.noop.mgecg.MglRefTool <version, for example 0.151.0>

import java.io.File;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Map;

public final class MglRefTool {
    private MglRefTool() {}
    static final String ASSETS = "app/src/main/assets/";
    static MglPack pack() throws Exception { return MglPack.openPinned(Files.readAllBytes(T.repo(ASSETS + SelfCheckModel.ASSET).toPath()), SelfCheckModel.ASSET_BYTES, SelfCheckModel.ASSET_SHA256); }

    public static void main(String[] a) throws Exception {
        if (a.length != 1 || !a[0].matches("[0-9]+\\.[0-9]+\\.[0-9]+")) { System.out.println("usage: MglRefTool <version>"); System.exit(2); }
        MglPack p = pack(); File out = T.repo(ASSETS + SelfCheckModel.REF_ASSET), t = File.createTempFile("mgref", ".tsv"); long t0 = System.nanoTime();
        MglRun.run(p, SelfCheckModel.headOf(a[0], 0, p.sha8, 1), t, null);
        Map<String, MglRun.Ans> m = MglRun.read(t), old = out.isFile() ? MglRun.read(out) : SelfCheckModel.packRef(p);
        print(p, m, SelfCheckModel.packRef(p), "the pack's own answers (" + p.field("ref_app") + ")"); print(p, m, old, "the file before");
        Files.move(t.toPath(), out.toPath(), StandardCopyOption.REPLACE_EXISTING);
        System.out.println("written " + out + String.format(java.util.Locale.US, " in %.0f s", (System.nanoTime() - t0) / 1e9));
    }
    private static void print(MglPack p, Map<String, MglRun.Ans> m, Map<String, MglRun.Ans> before, String what) {
        SelfCheckModel.Counts c = SelfCheckModel.count(p, m); List<SelfCheckModel.Change> l = SelfCheckModel.changes(p, before, m);
        System.out.println("AF " + c.af + ": AF-like " + c.found + ", open " + c.afOpen + ", missed " + c.missed + " | no AF " + c.notAf + ": false alarms " + c.falseAlarm + ", open " + c.notOpen + ", quiet " + c.quiet + " | failed " + c.failed + " | " + l.size() + " differ from " + what);
        for (SelfCheckModel.Change x : l) System.out.println("  " + SelfCheckModel.changeLine(p, x).replace("\n", " | "));
    }
}
