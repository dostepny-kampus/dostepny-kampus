#!/usr/bin/env bash
# Dostępny Kampus
# Author: Yevhenii Lukianenko
# Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
set -euo pipefail

# Kontrola historii gałęzi sprintu (#1923): każdy PR z kolejki jest w historii jeden raz. Kolejka GitHub potrafi
# wypchnąć tę samą grupę dwa razy: 14.11.2026 przebudowała grupy #1902 i #1905 na bazie, która już je zawierała,
# i scaliła je ponownie jako puste commity. Sprawdza commity bez scaleń w zakresie (domyślnie origin/main..HEAD):
#   1. pusty commit: drzewo takie samo jak u rodzica;
#   2. powtórzony numer PR: ostatnie „(#N)” tematu w dwóch commitach (kolejka dopisuje numer PR na końcu).
# Przepisanie historii sprintu tylko na polecenie właściciela; kontrola tylko je zgłasza.
# Użycie: historia-sprintu.sh [zakres]. Kod wyjścia: 0 = czysto, 1 = naruszenie, 2 = zły zakres.
range="${1:-origin/main..HEAD}"

if ! commits="$(git rev-list --reverse --no-merges "$range" 2>/dev/null)"; then
  echo "##[error]Nie da się odczytać zakresu ${range}."
  exit 2
fi

violations=0
declare -A first_commit=()
for commit in $commits; do
  subject="$(git log -1 --format=%s "$commit")"
  short="$(git rev-parse --short "$commit")"
  if [[ "$(git rev-parse "${commit}^{tree}")" == "$(git rev-parse "${commit}^^{tree}" 2>/dev/null)" ]]; then
    echo "##[error]${short} „${subject}”: pusty commit, bez zmian w drzewie."
    violations=$((violations + 1))
  fi
  if [[ $subject =~ \(#([0-9]+)\)$ ]]; then
    number="${BASH_REMATCH[1]}"
    if [[ -n "${first_commit[$number]:-}" ]]; then
      echo "##[error]${short} „${subject}”: PR #${number} jest już w historii jako ${first_commit[$number]}."
      violations=$((violations + 1))
    else
      first_commit[$number]="$short"
    fi
  fi
done

if ((violations > 0)); then
  echo "Historia ${range}: ${violations} naruszeń. Puste albo powtórzone commity trafią do main razem ze sprintem."
  exit 1
fi
echo "Historia ${range}: każdy PR jeden raz, bez pustych commitów."
