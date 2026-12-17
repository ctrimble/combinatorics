---
title: Visitors
description: Walk a list with a Visitor that hears each interchange or replacement, updating one state in place.
---

A `Visitor` walks a list one result at a time and hears only what changed since the result before, instead of
getting a new array each time. `forEachChange` drives it. This pairs well with the minimal change orders: with a Gray
code, your visitor does a small update per result.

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
      public void interchange(int i, int j) { }
      public void replace(int i, Integer oldValue, Integer newValue) { }
      public void visit() { System.out.println(Arrays.toString(state)); }
    });
```

Plain changes of a whole domain report a single `interchange` per result, so the visitor above could keep a running total, a hash or a
cost in constant time per permutation.

An `interchange` names the two positions, smaller first, and a `replace` names the position with its old and new
values. The state array already holds the new values when either is called. To look at each result without tracking
changes, use `Visitor.of`:

```java
Domain.of("a", "b", "c").choose(2)
    .forEachChange(Visitor.of(state -> System.out.println(Arrays.toString(state))));
```

`forEachChange` works on any `Combinatoric`, and `subList(from, to)` limits it to a rank range.

## How the walk runs

`forEachChange` and the iterator are separate code paths, so neither pays for the other. Every `CombinationOrder` and
`PermutationOrder` has a walk of its own that keeps its working state between steps and reports each change as it
makes it, without building or comparing result arrays. Tests check that each of these walks makes exactly the same calls
as a reference walk that moves a state with the order's successor function and compares it with the state before it. Reflected
order uses that reference walk when the domain has more than 64 unique values.
