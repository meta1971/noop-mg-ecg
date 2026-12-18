#!/bin/sh
# Compiles the whole app with javac (no Gradle; once against the JDK library, once the Gradle way against android.jar alone), then runs every *Test.java in this folder.
# Run from the repository root:  sh app/src/test/java/com/noop/mgecg/run_tests.sh /path/to/android-34/android.jar
# CI (.github/workflows/tests.yml) runs exactly this. Exit 0 = every suite passed; 1 = a suite failed or did not compile.
AJ="$1"
[ -f "$AJ" ] || { echo "usage: sh app/src/test/java/com/noop/mgecg/run_tests.sh /path/to/android.jar"; exit 2; }
HERE=app/src/test/java/com/noop/mgecg
OUT="${MG_TEST_OUT:-/tmp/mg_tests_out}"
rm -rf "$OUT"; mkdir -p "$OUT/main" "$OUT/test" "$OUT/stub/com/noop/mgecg" || exit 2
# stand-in for the BuildConfig class Gradle generates (copy A values; the code only reads these five; 0.145.0 COPYH: COPY_H)
cat > "$OUT/stub/com/noop/mgecg/BuildConfig.java" <<'JAVA'
package com.noop.mgecg;
public final class BuildConfig {
    private BuildConfig() {}
    public static final boolean COPY_B = false;
    public static final boolean COPY_C = false;
    public static final boolean COPY_H = false;
    public static final int VERSION_CODE = 0;
    public static final String VERSION_NAME = "ci";
}
JAVA
find app/src/main/java -name '*.java' > "$OUT/main.txt"
echo "$OUT/stub/com/noop/mgecg/BuildConfig.java" >> "$OUT/main.txt"
echo "== compile: whole app ($(wc -l < "$OUT/main.txt") files)"
javac -nowarn -encoding UTF-8 -source 8 -target 8 -cp "$AJ" -d "$OUT/main" @"$OUT/main.txt" 2> "$OUT/main.err"
if [ $? -ne 0 ]; then grep -v '^Note:\|^warning\|^[0-9]* warning' "$OUT/main.err" | head -40; echo "FAIL compile: the app does not compile"; exit 1; fi
# THE GRADLE WAY (0.130.0, A738): Gradle compiles the app against android.jar ALONE as the boot class path (plus the java.lang.invoke classes that lambdas need). The compile above sees the JDK
# library too, so a bare name that both define (java.util.Map.Entry vs a class 'Entry' of ours) passed it and broke all three APK builds of 0.129.0. This second compile fails on that.
JH=$(dirname "$(dirname "$(readlink -f "$(command -v javac)")")")
GW="$OUT/gw"; mkdir -p "$GW/inv" "$GW/classes"
if [ -x "$JH/bin/jimage" ] && [ -f "$JH/lib/modules" ] && "$JH/bin/jimage" extract --dir "$GW/inv" --include 'regex:/java.base/java/lang/invoke/.*' "$JH/lib/modules" 2> "$GW/jimage.err" && [ -d "$GW/inv/java.base" ]; then
  echo "== compile: whole app the Gradle way (android.jar boot class path)"
  javac -nowarn -encoding UTF-8 -source 8 -target 8 -bootclasspath "$AJ:$GW/inv/java.base" -d "$GW/classes" @"$OUT/main.txt" 2> "$GW/gw.err"
  if [ $? -ne 0 ]; then grep -v '^Note:\|^warning\|^[0-9]* warning' "$GW/gw.err" | head -40; echo "FAIL compile: the app does not compile the Gradle way (against android.jar only)"; exit 1; fi
else
  echo "== compile: the Gradle-way step was SKIPPED (jimage / lib/modules of $JH missing, or jimage extract failed: $(head -c 300 "$GW/jimage.err" 2>/dev/null | tr '\n' ' '))"
fi
find "$HERE" -name '*.java' > "$OUT/test.txt"
echo "== compile: tests ($(wc -l < "$OUT/test.txt") files)"
javac -nowarn -encoding UTF-8 -source 8 -target 8 -cp "$OUT/main:$AJ" -d "$OUT/test" @"$OUT/test.txt" 2> "$OUT/test.err"
if [ $? -ne 0 ]; then grep -v '^Note:\|^warning\|^[0-9]* warning' "$OUT/test.err" | head -40; echo "FAIL compile: the tests do not compile"; exit 1; fi
FAILED=0; RAN=0
for f in "$HERE"/*Test.java; do
  n=$(basename "$f" .java)
  timeout 300 java -Drepo=. -cp "$OUT/test:$OUT/main:$AJ" "com.noop.mgecg.$n" > "$OUT/$n.log" 2>&1
  rc=$?
  RAN=$((RAN+1))
  grep -v '^Picked up' "$OUT/$n.log"
  if [ $rc -ne 0 ]; then FAILED=$((FAILED+1)); echo "FAIL $n (exit $rc)"; fi
done
echo "== $RAN suites run, $FAILED failed"
[ "$RAN" -gt 0 ] && [ "$FAILED" -eq 0 ]
