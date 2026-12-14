---
title: Repetition
description: How repeated values in a domain limit results, and how to allow unrestricted or limited repetition.
---

A domain is a multiset. The number of copies of a value in the domain is how many times it can appear in one result,
and results that only differ by exchanging like values are listed once:

```java
// [1, 1], [1, 2]: 1 can appear twice, 2 once
Domain.of(1, 1, 2).choose(2);
```

## Unrestricted repetition

`withRepetition()` lets every value repeat up to `k` times, whatever the domain holds:

```java
// the 15 combinations of length 4 with repetition
Combinatoric<Integer> multisets = Domain.of(1, 2, 3).choose(4).withRepetition();

// the 81 sequences of length 4 over {1, 2, 3}
Combinatoric<Integer> sequences = Domain.of(1, 2, 3).arrange(4).withRepetition();
```

## A limit for every value

`Domain.withMultiplicity(m)` lets every value repeat up to `m` times:

```java
// the 6 combinations of length 4 where each value appears at most twice
Combinatoric<Integer> pairs = Domain.of(1, 2, 3).withMultiplicity(2).choose(4);
```

## Restricted repetition and orders

The orders use three words for the kinds of domain:

- **No repeated values:** every value appears once, as in `{1, 2, 3, 4}`.
- **Unrestricted repetition:** every value can repeat `k` times, as with `withRepetition()`.
- **Restricted repetition:** anything in between, such as `{1, 1, 2, 2, 3}` choose 3, where 1 can appear twice but
  not three times.

Lexicographic, colexicographic, revolving door and two-change orders handle all three. Several Gray code orders do
not handle restricted repetition, and `order()` rejects it. Each order's page shows which kinds it accepts; see
[Choosing an order](/combinatorics/orders/).
