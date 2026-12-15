#!/usr/bin/env bash
set -euo pipefail

# Each segment has its own range so that a newer version always has a higher code.
version_code() {
  local pattern='^v(0|[1-9][0-9]{0,3})\.(0|[1-9][0-9]{0,2})\.(0|[1-9][0-9]{0,2})$'
  if ! [[ $1 =~ $pattern ]] || (( BASH_REMATCH[1] > 2099 )); then
    echo "Expected vMAJOR.MINOR.PATCH (max v2099.999.999), got $1" >&2
    return 1
  fi
  echo "$(( BASH_REMATCH[1] * 1000000 + BASH_REMATCH[2] * 1000 + BASH_REMATCH[3] + 1 ))"
}

tag=${1:?Expected release tag}
if [[ -n ${2:-} ]]; then
  previous=$(version_code "$2")
  if [[ $tag == auto ]]; then
    # The code packs three decimal places per minor/patch segment, plus one.
    printf -v tag 'v%d.%d.%d' "$((previous / 1000000))" "$((previous / 1000 % 1000))" "$((previous % 1000))"
  fi
fi
code=$(version_code "$tag")
if [[ -n ${2:-} ]]; then
  if (( code <= previous )); then
    echo "$tag must be newer than the latest release ($2)" >&2
    exit 1
  fi
fi
echo "tag=$tag"
echo "version=${tag#v}"
echo "code=$code"
