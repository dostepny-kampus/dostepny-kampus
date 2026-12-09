#!/usr/bin/env bash
# Dostępny Kampus
# Author: Yevhenii Lukianenko
# Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
set -euo pipefail

script="$(cd "$(dirname "$0")" && pwd)/cache-konfiguracji-gradle.sh"
temp="$(mktemp -d)"
trap 'rm -rf "$temp"' EXIT
export GRADLE_USER_HOME="$temp/gradle" RUNNER_TEMP="$temp"
project="$temp/android"
pakiet="$temp/pakiet"
mkdir -p "$project/.gradle/configuration-cache" "$project/build-logic/convention/build" \
  "$GRADLE_USER_HOME/caches/modules-2" "$GRADLE_USER_HOME/caches/build-cache-1" "$GRADLE_USER_HOME/caches/jars-9"
printf 'konfiguracja' >"$project/.gradle/configuration-cache/entry"
printf 'wtyczka' >"$project/build-logic/convention/build/plugin"
printf 'aar' >"$GRADLE_USER_HOME/caches/modules-2/activity.aar"
printf 'jar' >"$GRADLE_USER_HOME/caches/jars-9/script.jar"
printf 'wynik' >"$GRADLE_USER_HOME/caches/build-cache-1/wynik"

cd "$project"
bash "$script" zapisz "$pakiet"
rm -rf .gradle/configuration-cache build-logic/convention/build "$GRADLE_USER_HOME/caches/jars-9"
rm "$GRADLE_USER_HOME/caches/modules-2/activity.aar"
printf 'niespójne metadane' >"$GRADLE_USER_HOME/caches/modules-2/stare"
bash "$script" odtworz "$pakiet"
test "$(cat .gradle/configuration-cache/entry)" = konfiguracja
test "$(cat build-logic/convention/build/plugin)" = wtyczka
test "$(cat "$GRADLE_USER_HOME/caches/modules-2/activity.aar")" = aar
test "$(cat "$GRADLE_USER_HOME/caches/jars-9/script.jar")" = jar
test "$(cat "$GRADLE_USER_HOME/caches/build-cache-1/wynik")" = wynik
test ! -e "$GRADLE_USER_HOME/caches/modules-2/stare"
echo 'OK: odtwarza spójny pakiet i zachowuje cache wyników'

printf 'przerwany zapis' >"$pakiet/gradle.tar"
if bash "$script" odtworz "$pakiet"; then
  echo 'Odtworzono niekompletny pakiet' >&2
  exit 1
fi
test "$(cat "$GRADLE_USER_HOME/caches/modules-2/activity.aar")" = aar
echo 'OK: odrzuca uszkodzony pakiet i zachowuje działający cache'
