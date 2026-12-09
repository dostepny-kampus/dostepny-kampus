#!/usr/bin/env bash
# Dostępny Kampus
# Author: Yevhenii Lukianenko
# Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
set -euo pipefail

# Test kontroli historii sprintu (historia-sprintu.sh <zakres>) na repozytorium tymczasowym: main i gałąź sprintu
# z commitami w kształcie, jaki zostawia kolejka („temat (#N)”).
script="$(cd "$(dirname "$0")" && pwd)/historia-sprintu.sh"
workdir="$(mktemp -d)"
trap 'rm -rf "$workdir"' EXIT
failures=0

# Commit ze zmianą pliku albo, gdy brak treści, pusty.
change() {
  local subject="$1" content="${2:-}"
  if [[ -n $content ]]; then
    echo "$content" >>plik.txt
    git add plik.txt
  fi
  git commit --quiet --allow-empty -m "$subject"
}

# Nowe repozytorium z main i gałęzią sprintu odbitą od main.
fresh() {
  rm -rf "$workdir/repo"
  git init --quiet -b main "$workdir/repo"
  cd "$workdir/repo"
  git config user.name Test
  git config user.email test@example.com
  change "start" "0"
  git checkout --quiet -b sprint/9
}

# expect <nazwa> <kod> <fragment wyniku>: uruchamia kontrolę na main..sprint/9.
expect() {
  local name="$1" code="$2" fragment="$3" result status=0
  result="$(bash "$script" main..sprint/9 2>&1)" || status=$?
  if [[ $status -ne $code || $result != *"$fragment"* ]]; then
    echo "BŁĄD: ${name}: kod ${status}, oczekiwano ${code} i „${fragment}”; wynik: ${result//$'\n'/ | }"
    failures=$((failures + 1))
  else
    echo "OK: ${name}"
  fi
}

fresh
change "feat: a (#11) (#12)" "a"
change "fix: b (#13)" "b"
expect "czysta historia" 0 "każdy PR jeden raz"

fresh
change "refactor: a (#1902)" "a"
change "fix: b (#1905)" "b"
change "refactor: a (#1902)"
change "fix: b (#1905)"
expect "grupa kolejki wypchnięta dwa razy" 1 "PR #1905 jest już w historii"
expect "pusty duplikat zgłoszony" 1 "pusty commit"

fresh
change "fix: c (#20)" "c"
change "fix: c jeszcze raz (#20)" "c2"
expect "ten sam PR ze zmianą" 1 "PR #20 jest już w historii"

fresh
change "docs: bez numeru" "d"
change "docs: znów bez numeru" "e"
change "build: scalenie (#5) ręcznie" "f"
expect "temat bez numeru na końcu" 0 "każdy PR jeden raz"

fresh
change "fix: d (#30)" "d"
git checkout --quiet main
change "main: obok (#31)"
git checkout --quiet sprint/9
git merge --quiet --no-edit main
expect "commit scalenia pominięty" 0 "każdy PR jeden raz"

fresh
result_status=0
bash "$script" main..nie-ma >/dev/null 2>&1 || result_status=$?
if ((result_status == 2)); then echo "OK: zły zakres"; else
  echo "BŁĄD: zły zakres: kod ${result_status}, oczekiwano 2"
  failures=$((failures + 1))
fi

if ((failures > 0)); then
  echo "Przypadki z błędem: ${failures}"
  exit 1
fi
