#!/usr/bin/env bash
# Dostępny Kampus
# Author: Vladyslav Yevkov
# Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
set -euo pipefail

# Użycie (z katalogu android): zadania-androida.sh testy|analiza-statyczna
# Wypisuje po jednym w wierszu argumenty Gradle części zadania `testy` w android.yml. Ta sama lista służy do
# zapisu cache konfiguracji po scaleniu, bo wpis cache konfiguracji pasuje tylko do tych samych zadań.
# testy: check (testy jednostkowe wszystkich modułów, Kover, zrzuty Roborazzi) bez lint i detekt.
# analiza-statyczna: lint wszystkich wariantów (w tym lintJvm modułów JVM) i detekt wszystkich zbiorów źródeł.
# detektRelease modułu bez src/release sprawdza te same pliki co detektDebug, a wymaga kompilacji release modułu
# i jego zależności, więc idzie tylko w modułach Androida z katalogiem src/release (komunikat na stderr). Moduł spoza
# wzorca wtyczek zostaje z detektRelease; moduł bez tego zadania zatrzymuje Gradle („Task not found”).
# Kod 2: nieznana część.
czesc="${1:?Podaj część: testy albo analiza-statyczna}"
detekt=(detekt detektMain detektTest detektDebug detektDebugUnitTest detektDebugAndroidTest detektRelease
  detektBenchmark detektScripts)

case "$czesc" in
  testy)
    zadania=(check verifyRoborazziDebug)
    for zadanie in lint "${detekt[@]}"; do zadania+=(-x "$zadanie"); done
    ;;
  analiza-statyczna)
    zadania=(lint "${detekt[@]}")
    while read -r plik; do
      modul="$(dirname "${plik#./}")"
      if [[ -d $modul/src/release ]]; then
        echo "detektRelease w :${modul//\//:} (źródła release)." >&2
      else
        zadania+=(-x ":${modul//\//:}:detektRelease")
      fi
    done < <(grep -rlE --include=build.gradle.kts 'dostepnykampus\.android\.(library|application|feature)"' . |
      grep -v '^\./build-logic/' | sort)
    ;;
  *)
    echo "Nieznana część ${czesc}; dozwolone: testy, analiza-statyczna." >&2
    exit 2
    ;;
esac
printf '%s\n' "${zadania[@]}"
