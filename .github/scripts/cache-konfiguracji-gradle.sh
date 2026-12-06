#!/usr/bin/env bash
# Dostępny Kampus
# Author: Yevhenii Lukianenko
# Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
set -euo pipefail

tryb="${1:?zapisz albo odtworz}"
pakiet="${2:?katalog pakietu}"
gradle_home="${GRADLE_USER_HOME:-$HOME/.gradle}"

zapisz() {
  mkdir -p "$pakiet"
  tar --exclude='*.lock' --exclude='*.lck' --exclude='cc-keystore' --exclude='caches/build-cache-*' \
    -C "$gradle_home" -cf "$pakiet/gradle.tar" caches
  tar --exclude='*.lock' -cf "$pakiet/projekt.tar" .gradle/configuration-cache build-logic/convention/build
}

odtworz() {
  local staging backup cache
  staging="$(mktemp -d "${RUNNER_TEMP:?}/konfiguracja-gradle.XXXXXX")"
  backup="$staging/poprzedni"
  mkdir -p "$staging/gradle" "$staging/projekt" "$backup"
  tar -xf "$pakiet/gradle.tar" -C "$staging/gradle"
  tar -xf "$pakiet/projekt.tar" -C "$staging/projekt"
  test -d "$staging/gradle/caches/modules-2"
  test -d "$staging/projekt/.gradle/configuration-cache"
  test -d "$staging/projekt/build-logic/convention/build"

  mkdir -p "$gradle_home" .gradle build-logic/convention
  if [[ -d "$gradle_home/caches" ]]; then mv "$gradle_home/caches" "$backup/caches"; fi
  if [[ -d .gradle/configuration-cache ]]; then mv .gradle/configuration-cache "$backup/configuration-cache"; fi
  if [[ -d build-logic/convention/build ]]; then mv build-logic/convention/build "$backup/convention-build"; fi
  mv "$staging/gradle/caches" "$gradle_home/caches"
  mv "$staging/projekt/.gradle/configuration-cache" .gradle/
  mv "$staging/projekt/build-logic/convention/build" build-logic/convention/
  for cache in "$backup"/caches/build-cache-*; do
    [[ ! -d "$cache" ]] || mv "$cache" "$gradle_home/caches/"
  done
  rm -rf -- "$staging"
}

case "$tryb" in
  zapisz) zapisz ;;
  odtworz) odtworz ;;
  *) exit 2 ;;
esac
