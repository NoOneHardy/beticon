#!/bin/sh
# Runs graphify-search-guard.sh against sample Bash commands and checks which ones reach graphify.
dir=$(dirname "$0")
stub=$(mktemp)
trap 'rm -f "$stub"' EXIT
printf '#!/bin/sh\necho fired\n' >"$stub"
chmod +x "$stub"
failures=0

check() {
  expected=$1 command=$2
  payload=$(jq -n --arg c "$command" '{tool_name: "Bash", tool_input: {command: $c}}')
  out=$(printf '%s' "$payload" | GRAPHIFY_BIN=$stub sh "$dir/graphify-search-guard.sh")
  [ "$out" = fired ] && actual=fires || actual=silent
  if [ "$actual" != "$expected" ]; then
    echo "FAIL: expected $expected, got $actual: $command"
    failures=$((failures + 1))
  fi
}

check fires 'grep -rn "Scoreline" service/src'
check fires 'grep -Rl foo .'
check fires 'cd service && grep --recursive foo src'
check fires 'rg Scoreline'
check fires 'find service/src -name "*.java"'
check fires 'git grep -n Scoreline'
check fires 'for f in $(find . -name "*.sql"); do cat "$f"; done'
check silent 'gh pr checks 541 | grep -v pass'
check silent './gradlew :service:test -q 2>&1 | grep -E "FAIL|BUILD"'
check silent 'git log --oneline | grep 519'
check silent 'grep -n CHECK service/src/main/resources/db/migration/V1__baseline.sql'
check silent 'git status --short'
check silent 'echo "find the graphify guard" >> notes.md'

payload='{"tool_name": "Grep", "tool_input": {"pattern": "foo"}}'
[ "$(printf '%s' "$payload" | GRAPHIFY_BIN=$stub sh "$dir/graphify-search-guard.sh")" = fired ] ||
  { echo "FAIL: expected the Grep tool to fire"; failures=$((failures + 1)); }

[ "$failures" = 0 ] && echo "all passed"
exit "$failures"
