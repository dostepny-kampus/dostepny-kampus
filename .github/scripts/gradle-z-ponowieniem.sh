#!/usr/bin/env bash
# Dostępny Kampus
# Author: Yevhenii Lukianenko
# Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
set -euo pipefail

# Użycie: gradle-z-ponowieniem.sh <argumenty gradlew…>, z katalogu z ./gradlew (android/). Gradle wyłącza
# repozytorium po nieudanym pobraniu do końca budowy, więc chwilowy błąd sieci (np. „Could not GET” z
# plugins.gradle.org) kończy całą budowę (#4785). Taki błąd ponawiamy raz po 10 sekundach, a limit zapytań
# (HTTP 429) po 60 sekundach. Błąd kompilacji albo analizy kończy przebieg bez ponowienia.
log="$(mktemp)"
trap 'rm -f "$log"' EXIT
network_error="Could not (GET|HEAD) 'https?://|Connection reset|(Read|Connect) timed out"
network_error+='|Remote host terminated the handshake|Received status code 5[0-9][0-9] from server'
rate_limit='Received status code 429 from server'

run() {
  ./gradlew "$@" 2>&1 | tee "$log"
}

status=0
run "$@" || status=$?
if ((status == 0)) || ! grep -qE "$network_error|$rate_limit" "$log"; then
  exit "$status"
fi

delay=10
grep -qE "$rate_limit" "$log" && delay=60
echo "::warning title=Gradle::Pobranie zależności nie powiodło się. Ponowienie za $delay sekund."
sleep "$delay"
status=0
run "$@" || status=$?
if ((status != 0)) && grep -qE "$network_error|$rate_limit" "$log"; then
  echo "::error title=Gradle::Po ponowieniu nie udało się pobrać zależności. Sprawdź dostępność repozytoriów."
fi
exit "$status"
