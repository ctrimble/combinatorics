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
import com.xiantrimble.combinatorics.Combinatoric;
import com.xiantrimble.combinatorics.Domain;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

Integer[] values = new Integer[40];
for (int i = 0; i < values.length; i++) {
  values[i] = i + 1;
}

Combinatoric<Integer> combinations = Domain.of(values).choose(6);

long total = combinations.stream().count(); // 3,838,380

// the runs of six consecutive values, from [1, 2, 3, 4, 5, 6] to [35, 36, 37, 38, 39, 40]
List<List<Integer>> runs = combinations.parallelStream()
    .filter(c -> c[5] - c[0] == 5)
    .map(Arrays::asList)
    .collect(Collectors.toList());

System.out.println(runs.size()); // 35
```

## Stream a range

Slice by rank first, and stream the slice:

```java
// the 1,000 combinations at ranks 1,000 to 1,999
combinations.subList(1_000L, 2_000L).stream().forEach(c -> System.out.println(Arrays.toString(c)));
```

This is also a simple way to split work across machines: give each one a rank range.

## Arrays are fresh

Each element a stream or iterator returns is a new array, so it is safe to keep, collect or hand to another thread.
To avoid the allocation, use a [visitor](/combinatorics/guides/visitors/) with `forEachChange`, which updates one array
in place.
