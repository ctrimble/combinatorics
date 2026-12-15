---
title: Ranking and sub-ranges
description: Jump to any result by rank, find the rank of a result, and slice a list by rank range.
---

Every `Combinatoric` is a bijection with the natural numbers, in the order you chose. `get(long)` unranks, giving
the result at a rank, and `longIndexOf` ranks, giving the rank of a result. Neither iterates.

```java
import com.xiantrimble.combinatorics.CombinationOrder;
import com.xiantrimble.combinatorics.Combinatoric;
import com.xiantrimble.combinatorics.Domain;

Combinatoric<Integer> chase = Domain.of(1, 2, 3, 4, 5).choose(3).order(CombinationOrder.CHASE);

Integer[] fifth = chase.get(4L);                           // [1, 3, 5]
long rank = chase.longIndexOf(new Integer[] {1, 3, 5});    // 4
```

## Large lists

Lists can be far larger than `Integer.MAX_VALUE`, so every size and index is a `long`: `longSize()`, `get(long)`,
`longIndexOf` and `subList(long, long)`. A `Combinatoric` is not a `java.util.List`, because its results are arrays,
which compare by identity. Where an API needs a `List`, `asList()` returns an unmodifiable view of a list with at most
`Integer.MAX_VALUE` results.

```java
import java.util.Arrays;

Integer[] values = new Integer[40];
for (int i = 0; i < values.length; i++) {
  values[i] = i + 1;
}

Combinatoric<Integer> combinations = Domain.of(values).choose(6);

// the 1,000,000th combination
System.out.println(Arrays.toString(combinations.get(1_000_000L)));

// the results at ranks 100 to 499
for (Integer[] combination : combinations.subList(100L, 500L)) {
  System.out.println(Arrays.toString(combination));
}

// membership is found by rank, not by scanning
boolean present = combinations.contains(new Integer[] {1, 2, 3, 4, 5, 6});
```

A sub-list is itself a `Combinatoric`, so it can be iterated, streamed, sliced again or walked by a
[visitor](/combinatorics/guides/visitors/) with `forEachChange`.

## Cost

How long a rank or unrank takes depends on the order. Most orders take time linear or close to linear in the number of
values; [Myrvold–Ruskey](/combinatorics/orders/permutations/myrvold-ruskey/) order is built for it and takes `O(n)`
with no counting tables. Each order's page lists its cost.
