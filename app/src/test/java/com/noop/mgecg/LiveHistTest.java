package com.noop.mgecg;

/**
 * 0.134.0: the seven files of the removed live heart-rate page stay EMPTY (the phone's upload page cannot delete a file): after the comments only the package
 * line is left, so no class, field or method can come back by accident under these names.
 */
public final class LiveHistTest {
    private LiveHistTest() {}

    public static void main(String[] a) throws Exception {
        T.suite("LiveHistTest");
        for (String g : LiveCalcTest.GONE) {
            String rel = "app/src/main/java/com/noop/mgecg/" + g + ".java";
            T.ok(g + ".java is there", T.repo(rel).isFile());
            String code = LiveCalcTest.stripComments(T.text(rel)).replaceAll("\\s+", " ").trim();
            T.eq(g + ".java holds only the package line", "package com.noop.mgecg;", code);
        }
        System.exit(T.done());
    }
}
