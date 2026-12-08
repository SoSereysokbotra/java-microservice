#!/usr/bin/env bash
set -euo pipefail

base_sha="${1:?base commit is required}"
head_sha="${2:?head commit is required}"
openapi_specs=()
asyncapi_specs=()
while IFS= read -r -d '' spec; do openapi_specs+=("$spec"); done < <(find contracts/openapi -type f \( -name '*.yaml' -o -name '*.yml' -o -name '*.json' \) -print0 2>/dev/null || true)
while IFS= read -r -d '' spec; do asyncapi_specs+=("$spec"); done < <(find contracts/asyncapi -type f \( -name '*.yaml' -o -name '*.yml' -o -name '*.json' \) -print0 2>/dev/null || true)

if ((${#openapi_specs[@]} == 0 && ${#asyncapi_specs[@]} == 0)); then
  echo "No OpenAPI or AsyncAPI contracts are defined yet; P0 has no API contract to validate."
  exit 0
fi

for spec in "${openapi_specs[@]}"; do
  npx --yes @redocly/cli@2.87.0 lint "$spec"
  if git cat-file -e "$base_sha:$spec" 2>/dev/null; then
    npx --yes @redocly/cli@2.87.0 diff "$base_sha:$spec" "$head_sha:$spec" \
      --extends=diff-recommended --fail-on=major
  fi
done

for spec in "${asyncapi_specs[@]}"; do
  npx --yes @asyncapi/cli@6.2.2 validate "$spec"
done
