---
title: Ranking and sub-ranges
description: Jump to any result by rank, find the rank of a result, and slice a list by rank range.
---

Every `Combinatoric` is a bijection with the natural numbers, in the order you chose. `unrank(long)` unranks, giving
the result at a rank, and `rank(T[])` ranks, giving the rank of a result. Neither iterates.

```java
import com.xiantrimble.combinatorics.CombinationOrder;
import com.xiantrimble.combinatorics.Combinatoric;
import com.xiantrimble.combinatorics.Domain;

Combinatoric<Integer> chase = Domain.of(1, 2, 3, 4, 5).choose(3).order(CombinationOrder.CHASE);

Integer[] fifth = chase.unrank(4L);               // [1, 3, 5]
long rank = chase.rank(new Integer[] {1, 3, 5});  // 4
```

## Large lists

Lists can be far larger than `Integer.MAX_VALUE`, so every size and index is a `long`: `longSize()`, `unrank(long)`,
`rank(T[])` and `subList(long, long)`. A `Combinatoric` is not a `java.util.List`, because its results are arrays,
which compare by identity. Where an API needs a `List`, `asList()` returns an unmodifiable view of a list with at most
`Integer.MAX_VALUE` results.

```java
import java.util.Arrays;

Integer[] values = new Integer[40];
for (int i = 0; i < values.length; i++) {
  values[i] = i + 1;
}

Combinatoric<Integer> combinations = Domain.of(values).choose(6);

// the combination at rank 1,000,000
Integer[] combination = combinations.unrank(1_000_000L); // [2, 14, 16, 20, 23, 24]

// the results at ranks 100 to 499
for (Integer[] each : combinations.subList(100L, 500L)) {
  System.out.println(Arrays.toString(each));
}

// membership is found by rank, not by scanning
boolean present = combinations.contains(new Integer[] {1, 2, 3, 4, 5, 6}); // true
```

A sub-list is itself a `Combinatoric`, so it can be iterated, streamed, sliced again or walked by a
[visitor](/combinatorics/guides/visitors/) with `forEachChange`.

Past `Long.MAX_VALUE` results, ranks no longer fit in a `long`, so `longSize()`, `unrank(long)`, `rank(T[])`,
`listIterator(long)` and `subList(long, long)` throw `ArithmeticException`. `bigSize()` still counts the results, and
`iterator()`, `stream()` and `forEachChange()` still list them from the first one.

```java
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

// 21! is about 5.1e19, more than Long.MAX_VALUE.
Domain<Integer> twentyOne = Domain.copyOf(IntStream.rangeClosed(1, 21).boxed().collect(Collectors.toList()));
twentyOne.arrangeAll().bigSize(); // 51,090,942,171,709,440,000
List<Integer[]> firstFive = twentyOne.arrangeAll().stream().limit(5).collect(Collectors.toList());
```

## Cost

How long a rank or unrank takes depends on the order, and each order's page lists its cost.

- The combination orders take time close to linear in the number of unique values and the length, at most `O(n + k)`
  for `n` unique values, times the largest number of copies of a value for lexicographic order.
- [Myrvold–Ruskey](/combinatorics/orders/permutations/myrvold-ruskey/) order is built for ranking: it takes `O(n)` for
  `n` values, with no counting tables. [Heap's](/combinatorics/orders/permutations/heap/),
  [plain changes](/combinatorics/orders/permutations/steinhaus-johnson-trotter/),
  [multiset swap](/combinatorics/orders/permutations/multiset-swap/) and
  [two-change](/combinatorics/orders/permutations/two-change/) orders take at most `O(n · k)` for `n` elements.
- [Lexicographic](/combinatorics/orders/permutations/lexicographic/) and
  [reflected](/combinatorics/orders/permutations/reflected/) permutations count the arrangements left for every
  candidate value, which takes `O(k² · d² · m)` for `d` unique values with up to `m` copies each. On the permutations
  of 20 distinct values, an unrank takes about 800 times as long as in Myrvold–Ruskey order (110 µs against 140 ns
  in `PermutationRankBenchmark`). [Cool-lex](/combinatorics/orders/permutations/cool-lex/) permutations take up to
  `O(n² · d)`.

If your algorithm jumps around by rank a lot and the domain has no repeated values, use Myrvold–Ruskey order.
