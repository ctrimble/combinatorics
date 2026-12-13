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

# Stops quietly when the reader goes away.
out="$("${COMB[@]}" p $(seq 1 10) 2>&1 | head -1)"
check "broken pipe" $'1\t2\t3\t4\t5\t6\t7\t8\t9\t10' "$out"

if [ "$failures" -ne 0 ]; then
  echo "$failures check(s) failed"
  exit 1
fi
echo "all checks passed"
