#!/usr/bin/env bash
#
# Runs a built comb executable end to end and checks its output.
#
#   combinatorics-cli/smoke-test.sh combinatorics-cli/target/comb
#   combinatorics-cli/smoke-test.sh java -jar combinatorics-cli/target/comb.jar
#
set -uo pipefail

if [ "$#" -eq 0 ]; then
  echo "usage: $0 COMMAND [ARG...]" >&2
  exit 2
fi
COMB=("$@")

# Arguments reach the JVM decoded with the locale's character set, so the
# unicode check needs a UTF-8 locale.
if [ "$(locale charmap 2>/dev/null)" != "UTF-8" ]; then
  export LC_ALL=C.UTF-8
fi
failures=0

# Runs a command, killing it after the given number of seconds. timeout(1)
# is GNU coreutils, which macOS lacks, so fall back to perl there.
with_timeout() {
  local seconds="$1"
  shift
  if command -v timeout >/dev/null 2>&1; then
    timeout "$seconds" "$@"
  else
    perl -e 'alarm shift; exec @ARGV or die "exec: $!\n"' "$seconds" "$@"
  fi
}

check() {
  local name="$1" expected="$2" actual="$3"
  if [ "$expected" == "$actual" ]; then
    echo "ok   $name"
  else
    echo "FAIL $name"
    echo "  expected: $(printf '%q' "$expected")"
    echo "  actual:   $(printf '%q' "$actual")"
    failures=$((failures + 1))
  fi
}

check "combinations" $'a\tb\na\tc\nb\tc' "$("${COMB[@]}" combination -k 2 a b c)"
check "permutation count" "6" "$("${COMB[@]}" permutation a b c | sort -u | wc -l | tr -d ' ')"
check "repeated elements" $'a\ta\na\tb' "$("${COMB[@]}" c -k 2 a a b)"
check "json" '["x","y \"z\""]' "$("${COMB[@]}" c --json x 'y "z"')"
check "unicode" $'é\t☃' "$("${COMB[@]}" c é ☃)"
check "delimiter" "a,b" "$("${COMB[@]}" c -d , a b)"
check "stdin" $'one\ttwo' "$(printf 'one\ntwo\n' | "${COMB[@]}" c)"
check "count" "51090942171709440000" "$("${COMB[@]}" p -n $(seq 1 21))"
check "version" "comb " "$("${COMB[@]}" --version | cut -c1-5)"

"${COMB[@]}" bogus a >/dev/null 2>&1
check "usage error exit code" "2" "$?"

# Stops quietly when the reader goes away. The 20! permutations of 1..20
# would take years to print, so comb only finishes if it notices that head
# closed the pipe; the timeout turns a hang into a failing exit status (124
# from timeout, 142 from perl's alarm). stderr goes to
# a file, so the first line of stdout is all that head sees, and lines the
# JVM itself prints for JAVA_TOOL_OPTIONS and the like are left out.
err_file="$(mktemp)"
trap 'rm -f "$err_file"' EXIT
out="$(with_timeout 60 "${COMB[@]}" p $(seq 1 20) 2>"$err_file" | head -1; exit "${PIPESTATUS[0]}")"
status=$?
# BSD seq -s (macOS) ends with the separator and GNU seq does not, so
# join the numbers with paste, which is the same on both.
check "broken pipe output" "$(seq 1 20 | paste -s -d '\t' -)" "$out"
check "broken pipe exit code" "0" "$status"
check "broken pipe stderr" "" "$(grep -v '^Picked up ' "$err_file")"

if [ "$failures" -ne 0 ]; then
  echo "$failures check(s) failed"
  exit 1
fi
echo "all checks passed"
