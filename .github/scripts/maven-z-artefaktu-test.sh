#!/usr/bin/env bash
# Dostępny Kampus
# Author: Vladyslav Yevkov
# Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
set -euo pipefail

root="$(cd "$(dirname "$0")/../.." && pwd)"
scratch="$(mktemp -d)"
trap 'rm -rf -- "$scratch"' EXIT
cd "$scratch"
mkdir -p backend/.mvn/wrapper bin
cp "$root/backend/.mvn/wrapper/maven-wrapper.properties" backend/.mvn/wrapper/
dist="$(sed -n 's|^distributionUrl=.*/\(.*\)-bin.zip$|\1|p'   backend/.mvn/wrapper/maven-wrapper.properties)"
wrapper="wrapper/dists/$dist/hash/bin/mvn"
export RUNNER_TEMP="$scratch"
export RUNNER_OS=Linux RUNNER_ARCH=X64 GH_REPO=example/campus
export GITHUB_OUTPUT="$scratch/output"
export MAVEN_WRAPPER_HASH=wrapper-key MAVEN_REPOSITORY_HASH=dependency-key
export BASE_REF=refs/heads/sprint/8 GITHUB_REF=refs/heads/sprint/8 GITHUB_EVENT_NAME=push
export MAVEN_USER_HOME="$scratch/producer"
mkdir -p "$MAVEN_USER_HOME/${wrapper%/*}" "$MAVEN_USER_HOME/repository"
echo Maven >"$MAVEN_USER_HOME/$wrapper"
echo zależność >"$MAVEN_USER_HOME/repository/przyklad.jar"
echo błąd >"$MAVEN_USER_HOME/repository/przyklad.lastUpdated"
echo poufne >"$MAVEN_USER_HOME/settings.xml"

cat >bin/gh <<'SH'
#!/usr/bin/env bash
set -euo pipefail
case "$1 $2" in
  'api repos/example/campus/actions/artifacts')
    [[ ${ARTIFACT_API:-ok} == ok ]] || exit 6
    for argument; do
      if [[ -n ${WRAPPER_NAME:-} && $argument == "name=$WRAPPER_NAME" ]]; then
        printf '99\t2099-01-01T00:00:00Z\n98\t2099-01-01T00:00:00Z\n42\t2099-01-01T00:00:00Z\n'
      elif [[ -n ${REPOSITORY_NAME:-} && $argument == "name=$REPOSITORY_NAME" ]]; then
        printf '43\t2099-01-01T00:00:00Z\n'
      fi
    done
    ;;
  'api repos/example/campus/actions/runs/99')
    printf '.github/workflows/backend.yml\tpull_request\tsprint/8\tsuccess\texample/campus\n' ;;
  'api repos/example/campus/actions/runs/98')
    printf '.github/workflows/other.yml\tpush\tsprint/8\tsuccess\texample/campus\n' ;;
  'api repos/example/campus/actions/runs/42'|'api repos/example/campus/actions/runs/43')
    printf '.github/workflows/backend.yml\tpush\tsprint/8\tsuccess\texample/campus\n' ;;
  'run download')
    case "$3 $5" in
      "42 $WRAPPER_NAME") cp "$WRAPPER_ARCHIVE" "$7/maven.tar.gz" ;;
      "43 $REPOSITORY_NAME") cp "$REPOSITORY_ARCHIVE" "$7/maven.tar.gz" ;;
      *) exit 5 ;;
    esac
    ;;
  *) exit 4 ;;
esac
SH
chmod +x bin/gh
export PATH="$scratch/bin:$PATH"

script="$root/.github/scripts/maven-z-artefaktu.sh"
bash "$script" prepare
export WRAPPER_NAME WRAPPER_ARCHIVE REPOSITORY_NAME REPOSITORY_ARCHIVE
WRAPPER_NAME="$(sed -n 's/^wrapper_name=//p' "$GITHUB_OUTPUT")"
WRAPPER_ARCHIVE="$(sed -n 's/^wrapper_path=//p' "$GITHUB_OUTPUT")"
REPOSITORY_NAME="$(sed -n 's/^repository_name=//p' "$GITHUB_OUTPUT")"
REPOSITORY_ARCHIVE="$(sed -n 's/^repository_path=//p' "$GITHUB_OUTPUT")"
[[ -s $WRAPPER_ARCHIVE && $WRAPPER_NAME == *-wrapper-wrapper-key ]]
[[ -s $REPOSITORY_ARCHIVE && $REPOSITORY_NAME == *-repository-dependency-key ]]

: >"$GITHUB_OUTPUT"
bash "$script" prepare
[[ ! -s $GITHUB_OUTPUT ]]
MAVEN_REPOSITORY_HASH=updated bash "$script" prepare
grep -q '^repository_name=.*-repository-updated$' "$GITHUB_OUTPUT"
[[ $(wc -l <"$GITHUB_OUTPUT") == 2 ]]
: >"$GITHUB_OUTPUT"

ARTIFACT_API=failed bash "$script" prepare
[[ ! -s $GITHUB_OUTPUT ]]
GITHUB_EVENT_NAME=pull_request bash "$script" prepare
[[ ! -s $GITHUB_OUTPUT ]]

MAVEN_USER_HOME="$scratch/pr" BASE_REF=sprint/8 GITHUB_EVENT_NAME=pull_request bash "$script" restore
[[ -f $scratch/pr/$wrapper && -f $scratch/pr/repository/przyklad.jar ]]
[[ ! -e $scratch/pr/settings.xml && ! -e $scratch/pr/repository/przyklad.lastUpdated ]]
MAVEN_USER_HOME="$scratch/queue" GITHUB_EVENT_NAME=merge_group bash "$script" restore
[[ -f $scratch/queue/$wrapper && -f $scratch/queue/repository/przyklad.jar ]]

MAVEN_USER_HOME="$scratch/schedule" GITHUB_EVENT_NAME=schedule GITHUB_REF=refs/heads/main \
  bash "$script" restore
[[ -f $scratch/schedule/$wrapper && -f $scratch/schedule/repository/przyklad.jar ]]

MAVEN_USER_HOME="$scratch/foreign" BASE_REF=sprint/9 GITHUB_EVENT_NAME=merge_group bash "$script" restore
[[ ! -d $scratch/foreign ]]

printf 'uszkodzony' >"$scratch/bad.tar.gz"
MAVEN_USER_HOME="$scratch/damaged" GITHUB_EVENT_NAME=merge_group WRAPPER_ARCHIVE="$scratch/bad.tar.gz" bash "$script" restore
[[ ! -e $scratch/damaged/$wrapper && -f $scratch/damaged/repository/przyklad.jar ]]
echo 'OK: zgodne części Maven pochodzą z udanego pusha workflow backend gałęzi bazowej.'
