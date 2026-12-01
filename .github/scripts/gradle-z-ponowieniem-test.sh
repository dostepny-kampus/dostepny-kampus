#!/usr/bin/env bash
# Dostępny Kampus
# Author: Yevhenii Lukianenko
# Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
set -euo pipefail

script="$(cd "$(dirname "$0")" && pwd)/gradle-z-ponowieniem.sh"
test_dir="$(mktemp -d)"
trap 'rm -rf "$test_dir"' EXIT
cd "$test_dir"
mkdir bin
printf '#!/usr/bin/env bash\nprintf "%%s\\n" "$1" >> delays\n' > bin/sleep
cat > gradlew <<'SH'
#!/usr/bin/env bash
printf '%s\n' "$*" >> attempts
attempt=$(wc -l < attempts | tr -d " ")
if [[ $CASE == success || $CASE == transient* && $attempt == 2 ]]; then
  exit 0
fi
case "$CASE" in
  compile) echo "e: file:///android/app/src/main/kotlin/Main.kt:3:1 Unresolved reference 'foo'." ;;
  # Linia z zadania analiza-zaleznosci w przebiegu 46551400762 (#4785).
  *network) echo "> Could not GET 'https://plugins.gradle.org/m2/org/jetbrains/kotlin/kotlin-gradle-plugins-bom/2.4.21/kotlin-gradle-plugins-bom-2.4.21.pom'." ;;
  *rate-limit) echo "> Could not resolve com.example:lib:1.0. Received status code 429 from server: Too Many Requests" ;;
esac
exit 1
SH
chmod +x gradlew bin/sleep

run_case() {
  local name="$1" expected="$2" count="$3" delays="${4:-}" status=0
  rm -f attempts delays
  CASE="$name" PATH="$test_dir/bin:$PATH" bash "$script" buildHealth --console=plain > output 2>&1 || status=$?
  if [[ $status != "$expected" || $(wc -l < attempts | tr -d " ") != "$count" ]]; then
    echo "BŁĄD: $name: kod $status, prób $(wc -l < attempts | tr -d " ")"
    cat output
    exit 1
  fi
  if [[ $(sort -u attempts) != "buildHealth --console=plain" ]]; then
    echo "BŁĄD: $name: ponowienie zmieniło argumenty"
    exit 1
  fi
  if [[ -n $delays ]]; then
    diff -u <(tr ' ' '\n' <<< "$delays") delays
  fi
  if [[ $name == persistent* ]] && ! grep -q '::error title=Gradle::' output; then
    echo "BŁĄD: $name: brak komunikatu o nieudanym pobraniu"
    exit 1
  fi
  echo "OK: $name"
}

run_case success 0 1
run_case transient-network 0 2 10
run_case persistent-network 1 2 10
run_case transient-rate-limit 0 2 60
run_case persistent-rate-limit 1 2 60
run_case compile 1 1
