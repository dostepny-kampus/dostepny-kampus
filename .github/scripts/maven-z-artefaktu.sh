#!/usr/bin/env bash
# Dostępny Kampus
# Author: Vladyslav Yevkov
# Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
set -euo pipefail

mode="${1:?Podaj plan, prepare lub restore}"
base="${BASE_REF#refs/heads/}"
git check-ref-format "refs/heads/$base" >/dev/null || exit 0
home="${MAVEN_USER_HOME:-$HOME/.m2}"
wrapper="backend/.mvn/wrapper/maven-wrapper.properties"
dist="$(sed -n 's|^distributionUrl=.*/\(.*\)-bin\.[^.]*$|\1|p' "$wrapper")"
prefix="maven-backend-v1-$RUNNER_OS-$RUNNER_ARCH"

# Po kluczu znajdujemy kandydatów, a po przebiegu sprawdzamy pochodzenie artefaktu.
source_run() {
  local name="$1" min_expiry="$2" candidates id expiry run unresolved=1
  local trusted=$'.github/workflows/backend.yml\tpush\t'"$base"$'\tsuccess\t'"$GH_REPO"
  candidates="$(gh api "repos/$GH_REPO/actions/artifacts" --paginate --method GET \
    -f name="$name" -F per_page=100 --jq '.artifacts[] | select(.expired == false)
      | [.workflow_run.id, .expires_at] | @tsv')" || return 2
  while IFS=$'\t' read -r id expiry; do
    [[ $id =~ ^[0-9]+$ && $expiry > $min_expiry ]] || continue
    run="$(gh api "repos/$GH_REPO/actions/runs/$id" \
      --jq '[.path, .event, .head_branch, .conclusion, .head_repository.full_name] | @tsv')" \
      || { unresolved=2; continue; }
    if [[ $run == "$trusted" ]]; then
      printf '%s\n' "$id"
      return 0
    fi
  done <<<"$candidates"
  return "$unresolved"
}

has_files() {
  case "$1" in
    wrapper) compgen -G "$2/wrapper/dists/$dist/*/bin/mvn" >/dev/null ;;
    repository) [[ -d $2/repository && -n $(ls -A "$2/repository") ]] ;;
  esac
}

plan() {
  local part="$1" name="$2" status=0
  source_run "$name" "$(date -u -d '+7 days' +%FT%TZ)" >/dev/null || status=$?
  if ((status == 0)); then
    echo "Maven $part: aktualny artefakt z gałęzi $base ($name)."
    return
  fi
  if ((status == 2)); then
    echo "::warning title=Maven::Nie można ustalić dostępności artefaktu $part. Publikacja pominięta."
    return
  fi
  echo "Maven $part: wymagana publikacja dla gałęzi $base ($name)."
  printf '%s_name=%s\n' "$part" "$name" >>"$GITHUB_OUTPUT"
}

prepare() {
  local part="$1" tree="$2" folder
  if ! has_files "$part" "$home"; then
    echo "::error title=Maven::Brak plików do publikacji: $part."
    return 1
  fi
  folder="$(mktemp -d "$RUNNER_TEMP/maven-$part.XXXXXX")"
  tar -czf "$folder/maven.tar.gz" --exclude='*.lastUpdated' -C "$home" "$tree"
  printf '%s_path=%s/maven.tar.gz\n' "$part" "$folder" >>"$GITHUB_OUTPUT"
}

restore() (
  local part="$1" name="$2" run folder
  if ! run="$(source_run "$name" "$(date -u +%FT%TZ)")"; then
    echo "::notice title=Maven::Brak zgodnego artefaktu $part z gałęzi $base ($name)."
    return 0
  fi
  folder="$(mktemp -d "$RUNNER_TEMP/maven-$part.XXXXXX")"
  trap 'rm -rf -- "$folder"' EXIT
  mkdir "$folder/files"
  if ! gh run download "$run" --name "$name" --dir "$folder" \
    || ! tar --extract --gzip --no-same-owner --file "$folder/maven.tar.gz" -C "$folder/files" \
    || ! has_files "$part" "$folder/files"; then
    echo "::warning title=Maven::Nie udało się odtworzyć $part z przebiegu $run."
    return 0
  fi
  mkdir -p "$home"
  cp -a "$folder/files/." "$home/"
  echo "Maven $part: odtworzono z gałęzi $base, przebieg $run ($name)."
)

case "$mode" in
  plan|prepare) [[ $GITHUB_EVENT_NAME == push && $GITHUB_REF == "refs/heads/$base" ]] || exit 0 ;;
  restore) ;;
  *) exit 2 ;;
esac

if [[ $mode == prepare ]]; then
  [[ -z ${PUBLISH_WRAPPER:-} ]] || prepare wrapper "wrapper/dists/$dist"
  [[ -z ${PUBLISH_REPOSITORY:-} ]] || prepare repository repository
  exit 0
fi

if [[ -n $dist && -n $MAVEN_WRAPPER_HASH ]]; then
  "$mode" wrapper "$prefix-wrapper-$MAVEN_WRAPPER_HASH"
fi
if [[ -n $MAVEN_REPOSITORY_HASH ]]; then
  "$mode" repository "$prefix-repository-$MAVEN_REPOSITORY_HASH"
fi
