#!/usr/bin/env bash
# Dostępny Kampus
# Author: Vladyslav Yevkov
# Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
set -euo pipefail

script="$(cd "$(dirname "$0")" && pwd)/mvn-z-ponowieniem.sh"
test_dir="$(mktemp -d)"
trap 'rm -rf "$test_dir"' EXIT
cd "$test_dir"
mkdir bin
printf '#!/usr/bin/env bash\nprintf "%%s\\n" "$1" >> delays\n' > bin/sleep
cat > mvnw <<'SH'
#!/usr/bin/env bash
printf '%s\n' "$*" >> attempts
printf '%s\n' "${MVNW_VERBOSE:-off}" >> verbose
attempt=$(wc -l < attempts | tr -d " ")
if [[ $CASE == transient && $attempt == 2 || $CASE == transient-wrapper && $attempt == 3 || $CASE == success ]] ||
  [[ $CASE == transient-rate-limit && $attempt == 2 ]]; then
  exit 0
fi
if [[ $CASE == wrapper-then-test && $attempt == 2 ]]; then
  echo '[ERROR] Tests run: 1, Failures: 1'
  exit 17
fi
case "$CASE" in
  compile) echo '[ERROR] Compilation failure' ;;
  persistent-wget-wrapper-rate-limit)
    if [[ ${MVNW_VERBOSE:-off} == true ]]; then
      echo 'HTTP request sent, awaiting response... 429 Too Many Requests'
    fi
    echo 'wget: Failed to fetch https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/3.10.2/apache-maven-3.10.2-bin.zip'
    ;;
  persistent-curl-wrapper-rate-limit)
    if [[ ${MVNW_VERBOSE:-off} == true ]]; then
      echo 'curl: (22) The requested URL returned error: 429'
    fi
    echo 'curl: Failed to fetch https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/3.10.2/apache-maven-3.10.2-bin.zip'
    ;;
  *wrapper*) echo 'wget: Failed to fetch https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/3.10.2/apache-maven-3.10.2-bin.zip' ;;
  # Linia z zadania serwer w PR #3969 (#4004): limit zapytań Maven Central przy zależności wtyczki surefire.
  *rate-limit) echo '[ERROR] Failed to execute goal org.apache.maven.plugins:maven-surefire-plugin:3.6.1:test (default-test) on project backend: Failed to collect dependencies at org.apache.maven.surefire:surefire-junit-platform:jar:3.6.1: Failed to read artifact descriptor for org.apache.maven.surefire:surefire-junit-platform:jar:3.6.1: The following artifacts could not be resolved: org.apache.maven.surefire:surefire-junit-platform:pom:3.6.1 (absent): Could not transfer artifact org.apache.maven.surefire:surefire-junit-platform:pom:3.6.1 from/to central (https://repo.maven.apache.org/maven2): HTTP Status: 429 -> [Help 1]' ;;
  *) echo '[FATAL] Could not find artifact org.example:parent:pom:1.0 in central (https://repo.maven.apache.org/maven2)' ;;
esac
exit 17
SH
chmod +x mvnw bin/sleep

run_case() {
  local name="$1" expected="$2" count="$3" delays="${4:-}" status=0
  rm -f attempts delays verbose
  MVNW_VERBOSE=off CASE="$name" PATH="$test_dir/bin:$PATH" bash "$script" -B verify > output 2>&1 || status=$?
  if [[ $status != "$expected" || $(wc -l < attempts | tr -d " ") != "$count" ]]; then
    cat output
    exit 1
  fi
  grep -qE '(^| )-B verify$' attempts
  if ((count > 1)); then
    tail -n 1 attempts | grep -qE '(^| )-U( |$)'
  fi
  if [[ -n $delays ]]; then
    diff -u <(tr ' ' '\n' <<< "$delays") delays
  fi
  if [[ $name == *wrapper* ]]; then
    [[ $(head -n 1 verbose) == off && $(grep -c '^true$' verbose) == "$((count - 1))" ]]
  else
    [[ $(grep -c '^off$' verbose) == "$count" ]]
  fi
  if [[ $name == persistent* ]]; then
    grep -q '::error title=Maven Central::' output
  fi
  echo "OK: $name"
}

run_case success 0 1
run_case transient 0 2 5
run_case transient-wrapper 0 3 '5 20'
run_case persistent-wrapper 17 3 '5 20'
run_case wrapper-then-test 17 2 5
run_case persistent 17 2 5
run_case transient-rate-limit 0 2 60
run_case persistent-rate-limit 17 3 '60 120'
run_case persistent-wget-wrapper-rate-limit 17 3 '5 120'
run_case persistent-curl-wrapper-rate-limit 17 3 '5 120'
run_case compile 17 1
