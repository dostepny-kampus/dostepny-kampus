#!/usr/bin/env bash
# Dostępny Kampus
# Author: Vladyslav Yevkov
# Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
set -euo pipefail

script="$(cd "$(dirname "$0")" && pwd)/wydajnosc-cel.sh"
repo="$(mktemp -d)"
trap 'rm -rf "$repo"' EXIT
cd "$repo"
git init -q
git config user.name 'Test'
git config user.email 'test@example.invalid'
git commit -q --allow-empty -m 'wspólny commit'
wspolny="$(git rev-parse HEAD)"
git update-ref refs/remotes/origin/main "$wspolny"
git commit -q --allow-empty -m 'commit sprintu'
sprint="$(git rev-parse HEAD)"
git update-ref refs/remotes/origin/sprint/5 "$sprint"
git checkout -q --detach "$wspolny"
git commit -q --allow-empty -m 'commit roboczy'
roboczy="$(git rev-parse HEAD)"
git update-ref refs/remotes/origin/3122-poprawka "$roboczy"

sprawdz() {
  local galaz="$1" sha="$2" oczekiwany="$3" wynik
  wynik="$(GALAZ="$galaz" SHA="$sha" bash "$script")"
  if [[ $wynik != "$oczekiwany" ]]; then
    echo "NIEUDANY: $galaz ($sha) dała $wynik zamiast $oczekiwany"
    return 1
  fi
}

sprawdz sprint/5 "$sprint" true
sprawdz sprint/5 "$wspolny" true
sprawdz main "$wspolny" true
sprawdz main "$sprint" false
sprawdz sprint/5 "$roboczy" false
sprawdz 3122-poprawka "$roboczy" false
sprawdz 3122-poprawka "$wspolny" false
sprawdz sprint/555 "$sprint" false
sprawdz sprint/5 bledny-commit false
echo 'OK: historia dotyczy tylko commitów wybranej gałęzi sprintu lub main'
