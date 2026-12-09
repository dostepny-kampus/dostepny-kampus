#!/usr/bin/env bash
# Dostępny Kampus
# Author: Yevhenii Lukianenko
# Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
set -euo pipefail

# Test startu emulatora (uruchom-emulator.sh) na podstawionym SDK w katalogu tymczasowym: sdkmanager, avdmanager,
# emulator i adb to skrypty, których zachowanie ustawiają pliki stanu (ile pobrań się nie uda, który start wstaje).
# Żaden prawdziwy emulator ani adb nie jest uruchamiany.
script="$(cd "$(dirname "$0")" && pwd)/uruchom-emulator.sh"
workdir="$(mktemp -d)"
trap 'rm -rf "$workdir"' EXIT
failures=0
sdk="$workdir/sdk"
state="$workdir/stan"

stub() {
  cat >"$1"
  chmod +x "$1"
}

# fake_sdk <nieudane pobrania> <numer startu, który kończy uruchomienie; 0 = żaden>
fake_sdk() {
  rm -rf "$sdk" "$state"
  mkdir -p "$sdk/cmdline-tools/latest/bin" "$sdk/emulator" "$sdk/platform-tools" "$sdk/system-images/android-36" "$state"
  echo "$1" >"$state/bledy-pobrania"
  echo "$2" >"$state/dobry-start"
  echo 0 >"$state/starty"
  : >"$state/wywolania"
  stub "$sdk/cmdline-tools/latest/bin/sdkmanager" <<'STUB'
#!/usr/bin/env bash
# Licencje czytają `yes` bez końca: zaślepka nie czyta wejścia.
[[ ${1:-} == --licenses ]] && exit 0
left="$(cat "$STAN/bledy-pobrania")"
if ((left > 0)); then
  echo $((left - 1)) >"$STAN/bledy-pobrania"
  echo "digest-mismatch: error" >&2
  exit 1
fi
STUB
  stub "$sdk/cmdline-tools/latest/bin/avdmanager" <<'STUB'
#!/usr/bin/env bash
cat >/dev/null
STUB
  stub "$sdk/emulator/emulator" <<'STUB'
#!/usr/bin/env bash
[[ ${1:-} == -accel-check ]] && exit 0
echo $(($(cat "$STAN/starty") + 1)) >"$STAN/starty"
echo "start $*" >>"$STAN/wywolania"
STUB
  stub "$sdk/platform-tools/adb" <<'STUB'
#!/usr/bin/env bash
case "$1" in
  shell) if [[ "$(cat "$STAN/starty")" == "$(cat "$STAN/dobry-start")" ]]; then echo 1; else echo 0; fi ;;
  *) exit 0 ;;
esac
STUB
}

# expect <nazwa> <kod> <fragment wyniku>
expect() {
  local name="$1" code="$2" fragment="$3" result status=0
  result="$(ANDROID_HOME="$sdk" ANDROID_AVD_HOME="$workdir/avd" STAN="$state" CZEKAJ_S=2 PRZERWA_S=0 \
    bash "$script" 36 "system-images;android-36;default;x86_64" swiftshader_indirect "$workdir/emulator.log" 2>&1)" ||
    status=$?
  if [[ $status -ne $code || $result != *"$fragment"* ]]; then
    echo "BŁĄD: ${name}: kod ${status}, oczekiwano ${code} i „${fragment}”; wynik: ${result//$'\n'/ | }"
    failures=$((failures + 1))
  else
    echo "OK: ${name}"
  fi
}

# fact <nazwa> <warunek jako polecenie>
fact() {
  local name="$1"
  shift
  if "$@"; then
    echo "OK: ${name}"
  else
    echo "BŁĄD: ${name}"
    failures=$((failures + 1))
  fi
}

fake_sdk 0 1
expect "start za pierwszym razem" 0 ""
fact "jeden start" grep -qx 1 "$state/starty"

fake_sdk 1 1
expect "ponowione pobranie" 0 "ponawiam po usunięciu obrazu"
fact "niepełny obraz usunięty" test ! -d "$sdk/system-images/android-36"

fake_sdk 2 1
expect "dwa nieudane pobrania" 1 "dwie próby"

fake_sdk 0 2
expect "drugi start z czystymi danymi" 0 "drugi start z czystymi danymi"
fact "drugi start z -wipe-data" grep -q -- "-wipe-data" "$state/wywolania"

fake_sdk 0 0
expect "dwa nieudane starty" 1 "nie uruchomił się w dwóch próbach"

if ((failures > 0)); then
  echo "Przypadki z błędem: ${failures}"
  exit 1
fi
