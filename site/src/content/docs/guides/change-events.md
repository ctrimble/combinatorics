---
title: Change events
description: Walk a list as a series of swaps and replacements with a CombinatoricGenerator, updating state in place.
---

A `CombinatoricGenerator` reports each result as the change from the result before it, instead of returning a new
array. This pairs well with the minimal change orders: with a Gray code, your handler does a small update per result.

The generator lists results in the same order as the list it came from: lexicographic by default, or any
`CombinationOrder` or `PermutationOrder`. The handler gets:

- `init` with the first result, as an array that the generator then updates in place,
- one `swap` or one `replace` for each position that changed, and
- `evaluate` once per result.

```java
import com.xiantrimble.combinatorics.AbstractCombinatoricHandler;
import com.xiantrimble.combinatorics.CombinatoricGenerator;
import com.xiantrimble.combinatorics.Domain;
import com.xiantrimble.combinatorics.PermutationOrder;
import java.util.Arrays;

CombinatoricGenerator<Integer> generator = Domain.of(1, 2, 3, 4).arrange(4)
    .order(PermutationOrder.STEINHAUS_JOHNSON_TROTTER).generator();

generator.setHandler(new AbstractCombinatoricHandler<Integer>() {
  private Integer[] state;

  public void init(Integer[] state) { this.state = state; } // updated in place
  public void swap(Integer newA, int ai, Integer newB, int bi) { }
  public void replace(Integer newValue, Integer oldValue, int i) { }
  public void evaluate() { System.out.println(Arrays.toString(state)); }
});

generator.range(0, 12).execute(); // the first 12 of the 24 permutations
```

Plain changes report a single `swap` per result, so the handler above could keep a running total, a hash or a cost
in constant time per permutation.

`generator()` works on any `Combinatoric`, including a `subList`, and `range(from, to)` limits it to a rank range.
