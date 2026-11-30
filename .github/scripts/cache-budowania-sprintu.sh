#!/usr/bin/env bash
# Dostępny Kampus
# Author: Vladyslav Yevkov
# Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
set -euo pipefail

# Użycie: cache-budowania-sprintu.sh <gałąź sprintu, np. sprint/4> <katalog build-cache Gradle>
# Grupa kolejki nie widzi cache zapisanego na gałęzi sprintu, więc udana grupa kolejki wysyła build cache jako artefakty
# `gradle-build-cache` i `gradle-build-cache-analiza` (dwie części zadania `testy`), a ten skrypt scala je w jeden
# katalog z najnowszego udanego przebiegu `android`: grupy kolejki tego sprintu (merge_group) albo pusha na gałąź
# sprintu, w którym zadanie `odswiez-cache` zbudowało scalony kod, bo grupa pominęła budowanie. Nigdy z przebiegu
# pull_request. Przebieg bez artefaktu (grupa pominęła budowanie, push tylko przełożył cache grupy) skrypt pomija
# i sprawdza kolejne. Brak artefaktu albo błąd nie psuje budowania: zostaje zimny cache.
# Środowisko: GH_TOKEN, GH_REPO; GITHUB_RUN_ID (pomijany, jeśli to ten sam przebieg); CACHE_WORKFLOW (domyślnie android.yml).
branch="${1:?Podaj gałąź sprintu}"
dest="${2:?Podaj katalog docelowy}"
names=(gradle-build-cache gradle-build-cache-analiza)

pobierz() { bash "$(dirname "$0")/pobierz-artefakty.sh" "$1" "$dest" "${names[@]}"; }

# Bez filtra zdarzenia lista obejmuje też przebiegi PR, stąd większy limit; wybór robi warunek jq.
grupa=".event == \"merge_group\" and (.headBranch | startswith(\"gh-readonly-queue/${branch}/\"))"
push=".event == \"push\" and .headBranch == \"${branch}\""
if ! runs="$(gh run list --workflow "${CACHE_WORKFLOW:-android.yml}" --status success --limit 100 \
  --json databaseId,headBranch,event --jq ".[] | select(${grupa} or ${push}) | .databaseId")"; then
  echo "::warning title=Cache budowania::Nie udało się odczytać przebiegów android na ${branch}; budowanie bez cache."
  exit 0
fi
for run in $runs; do
  [[ $run != "${GITHUB_RUN_ID:-}" ]] || continue
  if pobierz "$run"; then
    echo "Cache budowania z przebiegu ${run} (grupa kolejki albo push) ${branch}: $(find "$dest" -type f | wc -l) plików."
    exit 0
  fi
done
echo "::notice title=Cache budowania::Brak artefaktu cache na ${branch}; budowanie bez cache."
