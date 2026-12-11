#!/usr/bin/env bash
# Full runtime measurement (steps 00, 10 and 11); method: "Measuring method" in MIGRATION.md.
# Runs in Git Bash on Windows, from the project root, on the step's JDK:
#   JAVA_HOME=~/.jdks/<temurin-dir> bash migration/measure.sh migration/baseline/<step-id>
# Measures: time of `./gradlew clean test` (warm-up + median of 3), test count, boot jar size, startup time
# (warm-up + median of 3, fresh dev.db every start), memory after startup, image size (if the image exists)
# and known Critical/High vulnerabilities (if Trivy is installed).
# Results in <out-dir>: summary.md, startup-first.log, vm-flags.txt, trivy.txt. Raw logs go to a temporary directory,
# kept and printed only when the measurement fails.
set -euo pipefail

OUT="${1:?usage: bash migration/measure.sh <out-dir>}"
RUNS=3
START_TIMEOUT=120
IMAGE="spring-boot-realworld-example-app"

[ -f gradlew ] || { echo "Run from the project root." >&2; exit 1; }
[ -n "${JAVA_HOME:-}" ] || { echo "Set JAVA_HOME to the step's JDK." >&2; exit 1; }
# Checked before the output directory is created: inside the repository it would show up as an untracked change.
COMMIT="$(git rev-parse --short HEAD)"
[ -z "$(git status --porcelain)" ] || COMMIT="$COMMIT (working tree not clean)"
if [ -e "$OUT" ] && [ -n "$(ls -A "$OUT" 2>/dev/null)" ]; then
  echo "$OUT exists and is not empty; refusing to overwrite." >&2; exit 1
fi
mkdir -p "$OUT"
OUT="$(cd "$OUT" && pwd)"

JAVA="$JAVA_HOME/bin/java"
JCMD="$JAVA_HOME/bin/jcmd"
SUMMARY="$OUT/summary.md"
WORK="$(mktemp -d)"

# Stops the application on any exit; keeps the raw logs only when the measurement failed.
APP_BG=""
APP_PID=""
stop_app() {
  [ -n "$APP_PID" ] && taskkill //PID "$APP_PID" //F > /dev/null 2>&1 || true
  wait "$APP_BG" 2>/dev/null || true
  APP_BG=""
}
on_exit() {
  local status=$?
  stop_app
  if [ "$status" -ne 0 ]; then echo "Measurement failed; raw logs: $WORK" >&2; else rm -rf "$WORK"; fi
}
trap on_exit EXIT

now() { date +%s.%N; }
elapsed() { awk -v a="$1" -v b="$2" 'BEGIN { printf "%.1f", b - a }'; }
median() { printf '%s\n' "$@" | sort -n | awk '{ v[NR] = $1 } END { print v[int((NR + 1) / 2)] }'; }
log() { echo "== $*" >&2; } # stderr: some calls are inside blocks redirected to the summary

# --- Environment --------------------------------------------------------------------------------------------
{
  echo "# Full runtime measurement"
  echo
  echo "- Date: $(date '+%Y-%m-%d %H:%M')"
  echo "- Commit: $COMMIT"
  echo "- JDK: $("$JAVA" -version 2>&1 | sed -n 2p | tr -d '\r')"
  echo "- Gradle: $(./gradlew --version 2>/dev/null | sed -n 's/^Gradle //p' | tr -d '\r')"
  echo "- Method: \"Measuring method\" in MIGRATION.md"
  echo
} > "$SUMMARY"

# --- Tests: one warm-up run (also starts the Gradle daemon), then the median of RUNS ------------------------
test_times=()
for i in $(seq 0 "$RUNS"); do
  label=$([ "$i" -eq 0 ] && echo "warm-up" || echo "run $i")
  log "./gradlew clean test ($label)"
  t0=$(now)
  ./gradlew clean test --console=plain >> "$WORK/gradle-test.log" 2>&1
  t1=$(now)
  [ "$i" -gt 0 ] && test_times+=("$(elapsed "$t0" "$t1")")
done
read -r tests skipped failures errors < <(
  cat build/test-results/test/*.xml | grep -o '<testsuite [^>]*>' |
    awk '{ for (k = 1; k <= NF; k++) { split($k, p, "=\""); sub(/".*/, "", p[2]); s[p[1]] += p[2] } }
         END { print s["tests"] + 0, s["skipped"] + 0, s["failures"] + 0, s["errors"] + 0 }')
{
  echo "## Tests"
  echo
  echo "- \`./gradlew clean test\`: median $(median "${test_times[@]}") s (runs: ${test_times[*]} s, after one warm-up)"
  echo "- Tests: $tests, skipped $skipped, failures $failures, errors $errors"
  echo
} >> "$SUMMARY"

# --- Boot jar -----------------------------------------------------------------------------------------------
log "./gradlew clean bootJar"
./gradlew clean bootJar --console=plain >> "$WORK/gradle-bootJar.log" 2>&1
JAR="$(ls build/libs/*.jar | grep -v -- '-plain\.jar$' | head -n 1)"
jar_bytes=$(stat -c %s "$JAR")
{
  echo "## Boot jar"
  echo
  echo "- \`$JAR\`: $(awk -v b="$jar_bytes" 'BEGIN { printf "%.1f", b / 1048576 }') MiB ($jar_bytes bytes)"
  echo
} >> "$SUMMARY"

# --- Startup: one warm-up start, then the median of RUNS; dev.db deleted before every start ------------------
start_app() { # $1 = log file; sets APP_PID (Windows PID from the log line "... with PID <n>")
  rm -f dev.db
  "$JAVA" -jar "$JAR" > "$1" 2>&1 &
  APP_BG=$!
  APP_PID=""
  for _ in $(seq 1 "$START_TIMEOUT"); do
    if grep -q 'Started [A-Za-z]* in ' "$1"; then
      APP_PID=$(grep -o 'with PID [0-9]*' "$1" | head -n 1 | grep -o '[0-9]*$')
      return 0
    fi
    kill -0 "$APP_BG" 2>/dev/null || { echo "The application stopped; see $1" >&2; exit 1; }
    sleep 1
  done
  echo "No 'Started' line after $START_TIMEOUT s; see $1" >&2; exit 1
}

started=()
running=()
for i in $(seq 0 "$RUNS"); do
  label=$([ "$i" -eq 0 ] && echo "warm-up" || echo "run $i")
  file=$([ "$i" -eq 0 ] && echo "$OUT/startup-first.log" || echo "$WORK/startup-$i.log")
  log "start ($label)"
  start_app "$file"
  line=$(grep -o 'Started [A-Za-z]* in [0-9.]* seconds ([A-Za-z]* running for [0-9.]*)' "$file" | head -n 1)
  if [ "$i" -gt 0 ]; then
    started+=("$(echo "$line" | awk '{ print $4 }')")
    running+=("$(echo "$line" | grep -o 'running for [0-9.]*' | awk '{ print $3 }')")
  fi
  if [ "$i" -eq "$RUNS" ]; then
    # Memory after startup, on the last start
    sleep 5
    log "memory (PID $APP_PID)"
    "$JCMD" "$APP_PID" GC.run > /dev/null
    sleep 2
    "$JCMD" "$APP_PID" GC.heap_info > "$WORK/gc-heap-info.txt"
    "$JCMD" "$APP_PID" VM.flags > "$OUT/vm-flags.txt"
    ws_bytes=$(powershell.exe -NoProfile -Command "(Get-Process -Id $APP_PID).WorkingSet64" | tr -d '\r')
  fi
  stop_app
done
rm -f dev.db
# The startup log is committed: host name, user name and local paths replaced with placeholders
sed -i -E \
  -e 's/ on [^ ]+ with PID ([0-9]+)/ on <host> with PID \1/' \
  -e 's/with PID ([0-9]+) \(.* started by .* in [^)]*\)/with PID \1 (<jar> started by <user> in <dir>)/' \
  -e 's/[A-Za-z]:\\Users\\[^\\ ]+/<home>/g' \
  "$OUT/startup-first.log"
{
  echo "## Startup (fresh dev.db, default JVM settings)"
  echo
  echo "- \"Started … in\": median $(median "${started[@]}") s (runs: ${started[*]} s, after one warm-up)"
  echo "- \"… running for\": median $(median "${running[@]}") s (runs: ${running[*]} s)"
  echo "- Log of the first start: \`startup-first.log\`"
  echo
  echo "## Memory after startup (last start, after \`GC.run\`)"
  echo
  echo "- Heap (\`GC.heap_info\`):"
  echo
  echo '```'
  tr -d '\r' < "$WORK/gc-heap-info.txt" | sed '1d'
  echo '```'
  echo
  echo "- Working set: $(awk -v b="$ws_bytes" 'BEGIN { printf "%.0f", b / 1048576 }') MiB"
  echo "- JVM flags: \`vm-flags.txt\`"
  echo
} >> "$SUMMARY"

# --- Container image (built separately with bootBuildImage; not built here) ----------------------------------
{
  echo "## Container image"
  echo
  if command -v docker > /dev/null && size=$(docker image inspect -f '{{.Size}}' "$IMAGE" 2> /dev/null); then
    created=$(docker image inspect -f '{{.Created}}' "$IMAGE")
    echo "- \`$IMAGE\`: $(awk -v b="$size" 'BEGIN { printf "%.0f", b / 1048576 }') MiB, created $created"
    echo "- Check that the image was built from this commit; note the builder used by \`bootBuildImage\`"
  else
    echo "- N/A (no image \`$IMAGE\`)"
  fi
  echo
} >> "$SUMMARY"

# --- Known vulnerabilities (Trivy scans JAR files in rootfs mode, not in fs mode) -----------------------------
{
  echo "## Known vulnerabilities (Critical, High)"
  echo
  if command -v trivy > /dev/null; then
    log "trivy"
    scan_dir="$WORK/trivy-input"
    mkdir -p "$scan_dir"
    cp "$JAR" "$scan_dir/"
    trivy rootfs --no-progress --scanners vuln --severity CRITICAL,HIGH --format json --output "$WORK/trivy.json" \
      "$scan_dir" > "$WORK/trivy.log" 2>&1
    # One line per finding, sorted by severity, library and CVE (the table format is too wide to read on GitHub)
    trivy convert --format template --output "$WORK/trivy-list.txt" --template \
      '{{ range . }}{{ range .Vulnerabilities }}{{ .Severity }}	{{ .VulnerabilityID }}	{{ .PkgName }}	{{ .InstalledVersion }}	{{ .FixedVersion }}{{ "\n" }}{{ end }}{{ end }}' \
      "$WORK/trivy.json" >> "$WORK/trivy.log" 2>&1
    {
      printf 'Severity\tCVE\tLibrary\tInstalled\tFixed in\n'
      sort -t "$(printf '\t')" -k1,1 -k3,3 -k2,2 "$WORK/trivy-list.txt"
    } > "$OUT/trivy.txt"
    echo "- Critical: $(grep -o '"Severity": *"CRITICAL"' "$WORK/trivy.json" | wc -l | tr -d ' ')"
    echo "- High: $(grep -o '"Severity": *"HIGH"' "$WORK/trivy.json" | wc -l | tr -d ' ')"
    echo "- List: \`trivy.txt\`"
    echo "- Trivy and its database:"
    echo
    echo '```'
    trivy --version | tr -d '\r'
    echo '```'
  else
    echo "- Not measured: Trivy is not installed"
  fi
  echo
} >> "$SUMMARY"

log "done: $SUMMARY"
cat "$SUMMARY"
