---
title: Repetition
description: How repeated values in a domain limit results, and how to allow unrestricted, limited or no repetition.
---

A domain is a multiset. The number of copies of a value in the domain is how many times it can appear in one result,
and results that only differ by exchanging like values are listed once:

```java
// [1, 1], [1, 2]: 1 can appear twice, 2 once
Domain.of(1, 1, 2).choose(2);
```

## Unrestricted repetition

`unrestrictedRepetition()` lets every value repeat up to `k` times, whatever the domain holds:

```java
// the 15 combinations of length 4 with repetition
Combinatoric<Integer> multisets = Domain.of(1, 2, 3).choose(4).unrestrictedRepetition();

// the 81 sequences of length 4 over {1, 2, 3}
Combinatoric<Integer> sequences = Domain.of(1, 2, 3).arrange(4).unrestrictedRepetition();
```

## The same limit for every value

`repetition(n)` lets every value repeat up to `n` times, whatever the domain holds:

```java
// the 6 combinations of length 4 where each value appears at most twice
Combinatoric<Integer> pairs = Domain.of(1, 2, 3).choose(4).repetition(2);
```

## A cap on every value

`maxRepetition(n)` lowers any limit above `n` and keeps the ones below it, and `noRepetition()` is the same as
`maxRepetition(1)`:

```java
// [1, 1, 2], [1, 1, 3], [1, 2, 2], [1, 2, 3], [2, 2, 3]: 1 and 2 at most twice, 3 once
Combinatoric<Integer> capped = Domain.of(1, 1, 1, 2, 2, 3).choose(3).maxRepetition(2);

// [1, 2], [1, 3], [2, 3]: every value once
Combinatoric<Integer> distinct = Domain.of(1, 1, 2, 3, 3).choose(2).noRepetition();
```

`Domain.repetition(n)` and `Domain.maxRepetition(n)` do the same to a domain before you call `choose` or `arrange`.

## Restricted repetition and orders

The orders use three words for the kinds of domain:

- **No repeated values:** every value appears once, as in `{1, 2, 3, 4}`.
- **Unrestricted repetition:** every value can repeat `k` times, as with `unrestrictedRepetition()`.
- **Restricted repetition:** anything in between, such as `{1, 1, 2, 2, 3}` choose 3, where 1 can appear twice but
  not three times.

Lexicographic, colexicographic, revolving door and two-change orders handle all three. Several Gray code orders do
not handle restricted repetition, and `order()` rejects it. Each order's page shows which kinds it accepts; see
[Choosing an order](/combinatorics/orders/).
