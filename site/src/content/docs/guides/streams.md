---
title: Streams
description: Sized, rank-splitting spliterators for sequential and parallel streams.
---

`Combinatoric` collections return a spliterator that is `ORDERED`, `SIZED`, `SUBSIZED`, `IMMUTABLE` and `NONNULL`,
reports the exact `long` size, and splits by rank range. So:

- streams visit results in rank order,
- `count()` returns the size without iterating, and
- parallel streams start each split at its rank by unranking, without buffering.

```java
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

Combinatoric<Integer> combinations = Domain.of(1, 1, 1, 1, 2, 2, 2, 3, 3, 4).choose(6);

long total = combinations.stream().count();

List<List<Integer>> matches = combinations.parallelStream()
    .filter(c -> c[0] + c[1] > 4)
    .map(Arrays::asList)
    .collect(Collectors.toList());
```

## Stream a range

Slice by rank first, and stream the slice:

```java
combinations.subList(1_000L, 2_000L).stream().forEach(c -> System.out.println(Arrays.toString(c)));
```

This is also a simple way to split work across machines: give each one a rank range.

## Arrays are fresh

Each element a stream or iterator returns is a new array, so it is safe to keep, collect or hand to another thread.
To avoid the allocation, use a [visitor](/combinatorics/guides/visitors/) with `forEachChange`, which updates one array
in place.
