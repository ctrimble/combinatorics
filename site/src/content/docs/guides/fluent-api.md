---
title: The fluent API
description: Build a list of combinations or permutations from a Domain, a length, repetition and an order.
---

Every list starts from a `Domain` and reads left to right:

```java
Domain.of(1, 2, 3, 4)                      // the values to choose from
    .choose(2)                             // or .arrange(2) for permutations
    .unlimited()                           // optional: let every value repeat up to k times
    .order(CombinationOrder.REVOLVING_DOOR); // optional: the order to list them in
```

The result is a `Combinatoric<T>`, an `Iterable<T[]>` that is indexed and sliced by `long` rank. Its `asList()` gives a
`java.util.List<T[]>` view where an API needs one.

## Domains

`Domain.of(...)` takes the values as they are. Like values are grouped, so `Domain.of(1, 1, 2)` is the multiset
`{1, 1, 2}`: the value 1 can appear twice in a result and 2 once.

A domain keeps its values in the order they first appear, and that is the order that lexicographic order and the other
orders go by. `Domain.of(2, 2, 1)` treats 2 as the lowest value. To use natural order instead, call `sorted()`, or
`sorted(comparator)` for any other order:

```java
Domain.of(2, 2, 1).choose(2);            // [2, 2], [2, 1]
Domain.of(2, 2, 1).sorted().choose(2);   // [1, 2], [2, 2]
```

A domain can also be copied from a collection or collected from a stream. `Domain.of(list)` is rejected, because it
would make a domain whose only value is the list:

```java
import java.util.stream.Stream;

Domain<String> fromList = Domain.copyOf(List.of("a", "b", "b", "c"));
Domain<String> fromStream = Stream.of("a", "b", "b", "c").collect(Domain.toDomain());
```

A domain is not a collection. It has a view for each way of looking at it:

```java
Domain<String> letters = Domain.of("b", "a", "b");

letters.distinct();        // [b, a]
letters.multiplicities();  // [2, 1]
letters.entries();         // [b*2, a*1]
letters.asList();          // [b, b, a]
```

## Combinations and permutations

| Call | Lists | Each result |
|------|-------|-------------|
| `choose(k)` | the combinations of `k` values, as a `Selection` | a `T[]` of length `k` in domain order |
| `arrange(k)` | the permutations of length `k`, as an `Arrangement` | a `T[]` of length `k` |
| `arrangeAll()` | the permutations of every element | a `T[]` with every element |

`Selection` and `Arrangement` are `Combinatoric`s in lexicographic order, so you can iterate, stream, rank and slice
them directly, without calling `order()`.

## Repetition

The number of copies of a value in the domain limits how often it can appear in a result. Four methods change that
limit before you pick an order: `unlimited()` lets every value repeat up to `k` times, `multiplicity(n)` up
to `n` times, `maxMultiplicity(n)` caps every value at `n` while keeping lower limits, and `distinctOnly()` lets every
value appear once. See [Repetition](/combinatorics/guides/repetition/).

## Orders

`order()` takes a `CombinationOrder` for a `Selection` or a `PermutationOrder` for an `Arrangement`:

```java
import com.xiantrimble.combinatorics.CombinationOrder;

Combinatoric<String> pairs = Domain.of("a", "b", "c", "d").choose(2).order(CombinationOrder.CHASE);
```

Not every order works for every domain and length. Some need values that do not repeat, and some only list
permutations of the whole domain. `order()` checks this, and throws `IllegalArgumentException` if the order does not
fit. The message says why, and names the orders that do:

```java
Domain.of(1, 1, 2, 2).arrange(3).order(PermutationOrder.MULTISET_SWAP);
// IllegalArgumentException: MULTISET_SWAP needs every element of the domain, so k must be 4 (or 0, or more than 4, for one empty permutation or none), but k is 3.
// These orders support this setup: LEXICOGRAPHIC, TWO_CHANGE.
```

Ask before you pick with `supportedOrders()`:

```java
Domain.of(1, 1, 2, 2).arrange(3).supportedOrders(); // [LEXICOGRAPHIC, TWO_CHANGE]
```

Past `Long.MAX_VALUE` results, ranks no longer fit in a `long`: `longSize()`, `unrank()`, `rank()`,
`listIterator(long)` and `subList()` throw `ArithmeticException`, while `iterator()`, `stream()` and `forEachChange()`
still list the results from the first one. `TWO_CHANGE` ranks every step, so `order()` rejects it for these lists.

## Counting

`bigSize()` on a `Selection` or `Arrangement` counts the results as a `BigInteger` without listing them, so it works
past `Long.MAX_VALUE`. `longSize()` gives the same count as a `long`.

```java
import java.math.BigInteger;

Domain<Integer> domain = Domain.of(1, 1, 1, 1, 2, 2, 2, 3, 3, 4);

BigInteger combinationCount = domain.choose(6).bigSize();  // 20
BigInteger permutationCount = domain.arrange(6).bigSize(); // 1490
```

The `Counts` class counts straight from a domain's `multiplicities()`. `c(k, multiplicities)` and `p(k, multiplicities)` return
a `long` and throw `ArithmeticException` past `Long.MAX_VALUE`; `bigC` and `bigP` return the exact count as a
`BigInteger`:

```java
import com.xiantrimble.combinatorics.Counts;

int[] multiplicities = domain.multiplicities();               // [4, 3, 2, 1]
long combinations = Counts.c(6, multiplicities);              // 20
BigInteger permutations = Counts.bigP(6, multiplicities);     // 1490
```
