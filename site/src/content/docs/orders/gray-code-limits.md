---
title: Gray code limits
description: The smallest domains where a kind of Gray code cannot exist, and which order to use instead.
---

Some kinds of Gray code cannot exist for some domains, whatever the order. These are the smallest domains, by size and
then by `k`, where each kind fails. They come from an exhaustive search of small domains: up to 9 elements and 4
unique values, each repeated at most 3 times.

## Neighbouring swaps

The 4-permutations of `{1, 1, 2, 2}` have no Gray code where each step changes one position or swaps two neighbouring
positions. Four of the six permutations (`1122`, `1221`, `2112`, `2211`) have an even number of inversions and two
(`1212`, `2121`) have an odd number. A neighbouring swap changes the parity, so a listing alternates between the two
groups and can include at most five permutations.

Stachowiak (1992) characterizes the multisets whose permutations have a neighbouring swap Gray code; the same parity
count rules out most multisets where fewer than two values repeat an odd number of times.
[Multiset swap order](/combinatorics/orders/permutations/multiset-swap/) swaps any two positions, which avoids the problem.

## Changing one position

Permutations of a whole domain never have a Gray code where each step only changes the value of one position,
because two different arrangements of the same values always differ in at least two positions. Among shorter
permutations, the smallest domain without one is the 3-permutations of `{1, 1, 1, 2}` (`111`, `112`, `121`, `211`),
because `112`, `121` and `211` each differ from the others in two positions. Swaps are needed too.

## Reflected order

In the 3-permutations of `{1, 2, 2, 3, 3}`, `[1, 3, 2]` is followed by `[2, 3, 3]`, which changes two positions
without swapping them. Every domain with 4 or fewer elements gives a Gray code in reflected order, and whether a larger
domain does depends on the order of its values. That is why
[reflected order](/combinatorics/orders/permutations/reflected/) rejects restricted repetition.

## Shorter lengths with multiset swap order

No rankable Gray code is known when `k` is less than the size of a domain with restricted repetition. No order built
like multiset swap order, one value at a time, gives one for the 4-permutations of `{1, 1, 2, 2, 3, 3}` (54 permutations), even
though a search finds a Gray code for them.

A rankable order where a few steps make two changes does exist, and is
[two-change order](/combinatorics/orders/permutations/two-change/). Over the same small domains as above, which
`GrayCodeTest` checks in full (801 cases and 403,794 steps), 543 of its steps make two changes, about 0.2% of the
steps of shorter permutations, and the smallest domain where it uses one is the 2-permutations of `{1, 1, 2, 3}`, where
`[1, 2]` is followed by `[2, 3]`. No domain tested, up to 9 elements, needed more than two changes.
