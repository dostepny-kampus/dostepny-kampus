#!/usr/bin/env bash
# Dostępny Kampus
# Author: Vladyslav Yevkov
# Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
set -euo pipefail

# Test listy zadań Gradle części zadania `testy` (zadania-androida.sh) na sztucznym katalogu `android`: moduł
# aplikacji, biblioteka Androida ze źródłami release, biblioteka JVM, moduł funkcji i build-logic z nazwą wtyczki.
script="$(cd "$(dirname "$0")" && pwd)/zadania-androida.sh"
workdir="$(mktemp -d)"
trap 'rm -rf "$workdir"' EXIT
failures=0

modul() {
  mkdir -p "$workdir/android/$1"
  printf 'plugins {\n    id("%s")\n}\n' "$2" >"$workdir/android/$1/build.gradle.kts"
}
modul app dostepnykampus.android.application
modul core/location dostepnykampus.android.library
mkdir -p "$workdir/android/core/location/src/release/kotlin"
modul core/model dostepnykampus.jvm.library
modul feature/map dostepnykampus.android.feature
mkdir -p "$workdir/android/build-logic/convention/src/main/kotlin"
printf 'plugins {\n    id("dostepnykampus.android.library")\n}\n' \
  >"$workdir/android/build-logic/convention/build.gradle.kts"

detekt=(detekt detektMain detektTest detektDebug detektDebugUnitTest detektDebugAndroidTest detektRelease
  detektBenchmark detektScripts)

# sprawdz <nazwa> <część> <oczekiwane argumenty...>
sprawdz() {
  local name="$1" czesc="$2" got
  shift 2
  got="$(cd "$workdir/android" && bash "$script" "$czesc" 2>/dev/null | tr '\n' ' ')"
  if [[ $got == "$* " ]]; then
    echo "OK: ${name}"
  else
    echo "BŁĄD: ${name}: otrzymano „${got}”, oczekiwano „$* ”"
    failures=$((failures + 1))
  fi
}

wykluczenia=()
for zadanie in lint "${detekt[@]}"; do wykluczenia+=(-x "$zadanie"); done
sprawdz "testy: check i Roborazzi bez lint i detekt" testy check verifyRoborazziDebug "${wykluczenia[@]}"
sprawdz "analiza: detektRelease tylko w module Androida ze źródłami release" analiza-statyczna \
  lint "${detekt[@]}" -x :app:detektRelease -x :feature:map:detektRelease

komunikat="$(cd "$workdir/android" && bash "$script" analiza-statyczna 2>&1 >/dev/null)"
[[ $komunikat == *':core:location'* ]] && echo "OK: komunikat o module ze źródłami release na stderr" ||
  { echo "BŁĄD: komunikat: ${komunikat}"; failures=$((failures + 1)); }

status=0
(cd "$workdir/android" && bash "$script" inna >/dev/null 2>&1) || status=$?
((status == 2)) && echo "OK: nieznana część: kod 2" || { echo "BŁĄD: nieznana część: kod ${status}"; failures=$((failures + 1)); }

exit $((failures > 0))
