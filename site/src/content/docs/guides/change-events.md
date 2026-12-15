---
title: Change events
description: Walk a list as a series of interchanges and replacements with forEachChange, updating state in place.
---

`forEachChange` visits each result as the change from the result before it, instead of returning a new array. This
pairs well with the minimal change orders: with a Gray code, your visitor does a small update per result.

It lists results in the same order as the list: lexicographic by default, or any `CombinationOrder` or
`PermutationOrder`. The names follow Knuth's *The Art of Computer Programming*, volume 4A, where every algorithm
initializes a state, visits it, changes it and visits again. The `Visitor` gets:

- `initialize` with the first result, as an array that is then updated in place,
- one `interchange` or one `replace` for each position that changed,
- `visit` once per result, and
- `end` when the walk is over, even if the visitor throws. It does nothing unless you override it.

```java
import com.xiantrimble.combinatorics.Domain;
import com.xiantrimble.combinatorics.PermutationOrder;
import com.xiantrimble.combinatorics.Visitor;
import java.util.Arrays;

Domain.of(1, 2, 3, 4).arrange(4)
    .order(PermutationOrder.STEINHAUS_JOHNSON_TROTTER)
    .subList(0L, 12L) // the first 12 of the 24 permutations
    .forEachChange(new Visitor<Integer>() {
      private Integer[] state;

      public void initialize(Integer[] state) { this.state = state; } // updated in place
      public void interchange(Integer newA, int ai, Integer newB, int bi) { }
      public void replace(Integer newValue, Integer oldValue, int i) { }
      public void visit() { System.out.println(Arrays.toString(state)); }
    });
```

Plain changes report a single `interchange` per result, so the visitor above could keep a running total, a hash or a
cost in constant time per permutation.

`forEachChange` works on any `Combinatoric`, and `subList(from, to)` limits it to a rank range.

## How the walk runs

`forEachChange` and the iterator are separate code paths, so neither pays for the other. The Steinhaus–Johnson–Trotter,
Heap, swap and reflected permutation orders, and the revolving door, Chase, Eades–McKay and cool-lex combination
orders, have walks of their own that report each change as they make it, without building or comparing result
arrays. The other orders find each change by moving a single state with their successor
function and comparing it with the state before it. Tests check that every order's own walk makes exactly the same calls
as that comparison.
