#!/bin/sh
# Forward the hook payload to `graphify hook-guard search` only for searches over files: the Grep tool, or a Bash
# command that starts rg/ag/ack/find/git grep or a recursive grep. A grep reading a pipe filters command output, so
# segments after a single `|` are skipped; tests live in graphify-search-guard.test.sh.
is_file_search() {
  printf '%s\n' "$1" | awk '{ gsub(/\|\||&&|;|\$\(|`|\(/, "\nS "); gsub(/\|/, "\nP "); print "S " $0 }' | awk '
    /^S / {
      sub(/^S[[:space:]]*/, "")
      while ($0 ~ /^[A-Za-z_][A-Za-z0-9_]*=[^[:space:]]*[[:space:]]+/)
        sub(/^[A-Za-z_][A-Za-z0-9_]*=[^[:space:]]*[[:space:]]+/, "")
      n = split($0, w, /[[:space:]]+/)
      if (w[1] ~ /^(rg|ag|ack|find)$/ || (w[1] == "git" && w[2] == "grep")) found = 1
      if (w[1] ~ /^[ef]?grep$/)
        for (i = 2; i <= n; i++)
          if (w[i] ~ /^(-[A-Za-z]*[rR][A-Za-z]*|--recursive|--dereference-recursive)$/) found = 1
    }
    END { exit !found }'
}

input=$(cat)
if command -v jq >/dev/null 2>&1; then
  tool=$(printf '%s' "$input" | jq -r '.tool_name // empty' 2>/dev/null)
  cmd=$(printf '%s' "$input" | jq -r '.tool_input.command // empty' 2>/dev/null)
else
  tool=$(printf '%s' "$input" | sed -n 's/.*"tool_name"[[:space:]]*:[[:space:]]*"\([^"]*\)".*/\1/p' | head -n1)
  cmd=$(printf '%s' "$input" | sed -n 's/.*"command"[[:space:]]*:[[:space:]]*"\(.*\)".*/\1/p' | sed 's/\\n/\n/g')
fi
run=0
[ "$tool" = "Grep" ] && run=1
[ "$tool" = "Bash" ] && is_file_search "$cmd" && run=1
[ "$run" = 1 ] || exit 0
printf '%s' "$input" | "${GRAPHIFY_BIN:-/home/no1hardy/.local/bin/graphify}" hook-guard search
