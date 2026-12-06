#!/usr/bin/env bash
# Dostępny Kampus
# Author: Vladyslav Yevkov
# Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
set -euo pipefail

# Użycie: mvn-z-ponowieniem.sh <argumenty mvnw…>, z katalogu z ./mvnw (backend/). Błąd pobrania z Maven Central
# ponawia z -U po 5 sekundach, a błąd pobrania dystrybucji wrappera dodatkowo po 20 sekundach. Limit zapytań
# (HTTP 429) wydłuża przerwę do 60 sekund i daje trzecią próbę po 120 sekundach. Błąd kompilacji,
# testu albo qulice kończy przebieg. Wyczerpanie prób pobrania zgłasza błąd Maven Central.
log="$(mktemp)"
trap 'rm -f "$log"' EXIT
central_error='^\[(ERROR|FATAL)\].*(Could not (find|transfer) artifact|cached in the local repository).*(central \(|repo\.maven\.apache\.org)'
central_error+='|^(wget|curl):.*repo\.maven\.apache\.org'
wrapper_error='^(wget|curl):.*repo\.maven\.apache\.org/maven2/org/apache/maven/apache-maven/'
rate_limit='^\[(ERROR|FATAL)\].*HTTP Status: 429'
rate_limit+='|^HTTP request sent, awaiting response\.\.\. 429([[:space:]]|$)'
rate_limit+='|^curl: \(22\) The requested URL returned error: 429[[:space:]]*$'

run() {
  ./mvnw "$@" 2>&1 | tee "$log"
}

status=0
run "$@" || status=$?
if ((status == 0)) || ! grep -qE "$central_error" "$log"; then
  exit "$status"
fi

if grep -qE "$wrapper_error" "$log"; then
  export MVNW_VERBOSE=true
fi

delay=5
grep -qE "$rate_limit" "$log" && delay=60
echo "::warning title=Maven Central::Pobranie zależności nie powiodło się. Ponowienie za $delay sekund."
sleep "$delay"
status=0
run -U "$@" || status=$?
if ((status != 0)) && grep -qE "$wrapper_error|$rate_limit" "$log"; then
  delay=20
  grep -qE "$rate_limit" "$log" && delay=120
  echo "::warning title=Maven Central::Pobranie z Maven Central nadal się nie powiodło. Ponowienie za $delay sekund."
  sleep "$delay"
  status=0
  run -U "$@" || status=$?
fi
if ((status != 0)) && grep -qE "$central_error" "$log"; then
  echo "::error title=Maven Central::Po ponowieniu nie udało się pobrać zależności serwera. Sprawdź dostępność repozytorium i artefaktu."
fi
exit "$status"
