#!/usr/bin/env bash
# Dostępny Kampus
# Author: Vladyslav Yevkov
# Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
set -euo pipefail

# Zapis tylko dla commita osiągalnego z wybranej gałęzi sprintu albo main. Wejście: GALAZ, SHA i pełne zdalne refy.
if [[ ${GALAZ:-} =~ ^(main|sprint/[0-9]+)$ && ${SHA:-} =~ ^[0-9a-f]{40}$ ]] &&
  git merge-base --is-ancestor "$SHA" "refs/remotes/origin/$GALAZ" 2>/dev/null; then
  echo true
else
  echo false
fi
