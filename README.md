# Java Combinatorics

A Java library for generating and iterating over combinations and permutations
of a domain, with a focus on fast iteration.

Documentation, with a page for every order, is at
<https://ctrimble.github.io/combinatorics/>.

- **Combinations** and **permutations** are exposed as `Combinatoric`
  collections that can be iterated, streamed, indexed and sliced by `long`
  rank, so they can hold far more than `Integer.MAX_VALUE` results. `asList()`
  gives a `java.util.List` view where an API needs one.
- Handles **repeated elements** in a domain correctly (e.g. `{1,1,2,2,3}`).
- Supports **counting** the number of combinations/permutations without
  materializing them.
- Every collection is a **bijection with the natural numbers**: `unrank(long)`
  unranks and `rank(T[])` ranks, in the collection's order.
- Supports several **orders**: lexicographic, colexicographic and revolving
  door (Gray code) combinations, and lexicographic, reflected (Gray code) or
  transposition-ordered permutations.
- Works with **Java streams**: `stream()` is sized with the exact `long` size
  and `parallelStream()` splits by rank range.
- Walks a collection with a **visitor**: `forEachChange(Visitor)` reports each
  element as the interchange or replacements from the one before, using
  Knuth's names from TAOCP volume 4A.

## Requirements

- Java 17+
- Maven 3.9.12+

## Building from Source

```sh
git clone https://github.com/ctrimble/combinatorics.git
cd combinatorics
mvn clean install
```

## Maven Dependency

Add the following dependency to your `pom.xml`:

```xml
<dependency>
  <groupId>com.xiantrimble.combinatorics</groupId>
  <artifactId>combinatorics</artifactId>
  <version>0.3.0-SNAPSHOT</version>
</dependency>
```

## Usage

Everything starts from a `Domain`, the values to choose from. `choose(k)` lists
the combinations of length `k` and `arrange(k)` lists the permutations, and
`order(...)` picks the order they are listed in:

```java
Combinatoric<String> pairs = Domain.of("a", "b", "c", "d").choose(2).order(CombinationOrder.CHASE);
```

`order()` checks that the order works for this length and domain, and throws
`IllegalArgumentException` if it does not. The message says why and names the
orders that do work, and `supportedOrders()` lists them before you pick one.
Without an `order()` call, the results are in lexicographic order.

A domain keeps its values in the order they first appear, and that order is what
lexicographic order and the other orders go by, so `Domain.of(2, 2, 1)` treats 2
as the lowest value. `sorted()` puts the values in their natural order, and
`sorted(comparator)` in any other.

### Iterating Combinations

`Combinatoric<T>` is an `Iterable<T[]>`, so each combination is a `T[]` of length
`k` which can be iterated directly (including with `for`-each loops):

```java
import com.xiantrimble.combinatorics.Combinatoric;
import com.xiantrimble.combinatorics.Domain;
import java.util.Arrays;

int k = 6;
Integer[] domain = {1, 1, 1, 1, 2, 2, 2, 3, 3, 4};

Combinatoric<Integer> combinations = Domain.of(domain).choose(k);

System.out.println(combinations.longSize());

for (Integer[] combination : combinations) {
  System.out.println(Arrays.toString(combination));
}
```

### Iterating Permutations

Permutations work the same way as combinations. Each permutation is a `T[]` of
length `k`, and permutations are listed in lexicographic order:

```java
import com.xiantrimble.combinatorics.Combinatoric;
import com.xiantrimble.combinatorics.Domain;
import java.util.Arrays;

int k = 6;
Integer[] domain = {1, 1, 1, 1, 2, 2, 2, 3, 3, 4};

Combinatoric<Integer> permutations = Domain.of(domain).arrange(k);

for (Integer[] permutation : permutations) {
  System.out.println(Arrays.toString(permutation));
}
```

### Choosing an Order

Without an `order()` call, combinations and permutations are listed in
lexicographic order. Pass a
`CombinationOrder` or `PermutationOrder` to `order()` to choose another.
`LEXICOGRAPHIC`, `COLEXICOGRAPHIC`, `REVOLVING_DOOR` and `TWO_CHANGE` support any
repeated elements in the domain and any length, and the other orders limit one or
the other, as the table below says. Every order ranks and unranks with
`unrank(long)` and `rank(T[])` in its own order:

```java
import com.xiantrimble.combinatorics.CombinationOrder;
import com.xiantrimble.combinatorics.Combinatoric;
import com.xiantrimble.combinatorics.Domain;
import com.xiantrimble.combinatorics.PermutationOrder;

// [1, 2], [1, 3], [2, 3], [1, 4], [2, 4], [3, 4]
Combinatoric<Integer> colex =
    Domain.of(1, 2, 3, 4).choose(2).order(CombinationOrder.COLEXICOGRAPHIC);

// [1, 1, 2], [1, 2, 1], [2, 1, 1]
Combinatoric<Integer> lex =
    Domain.of(1, 1, 2).arrange(3).order(PermutationOrder.LEXICOGRAPHIC);
```

| Order | Combinations | Permutations |
|-------|--------------|--------------|
| `LEXICOGRAPHIC` | Default | Default |
| `COLEXICOGRAPHIC` | Yes | |
| `REVOLVING_DOOR` | Each combination differs from the one before it by exchanging one element for another | |
| `CHASE` | Chase's sequence, each step moves one element by one or two values, for domains without like elements or with unrestricted repetition, see below | |
| `EADES_MCKAY` | Each step exchanges one element for another with no element between them, for domains without like elements or with unrestricted repetition, see below | |
| `REFLECTED` | | A Gray code for domains without like elements or with unrestricted repetition, see below |
| `MULTISET_SWAP` | | A Gray code for permutations of every element of any domain, where each step swaps two positions, see below |
| `TWO_CHANGE` | | A near Gray code for any domain and any length, where each step makes one change and a few steps make two, see below |
| `MYRVOLD_RUSKEY` | | Linear-time ranking and unranking for domains without like elements, see below |
| `STEINHAUS_JOHNSON_TROTTER` | | Plain changes, where each permutation differs from the one before it by swapping two adjacent positions; domains without like elements only, see below |
| `HEAP` | | Heap's algorithm, where each permutation differs from the one before it by swapping two positions; domains without like elements only, see below |
| `COOL_LEX` | Each combination rotates a prefix of the one before it, see below | Each permutation moves one element of the one before it to the front, see below |

### Gray Codes

The Gray code orders list each element so that it differs from the one before it
by a minimal change, and they rank, unrank and stream like every other order.

`CombinationOrder.REVOLVING_DOOR` extends Knuth's revolving door order (TAOCP
7.2.1.3) to domains with like elements. Each combination differs from the one
before it by exchanging one element for another, however values repeat:

```java
// [1, 2], [2, 3], [1, 3], [3, 4], [2, 4], [1, 4]
Combinatoric<Integer> door =
    Domain.of(1, 2, 3, 4).choose(2).order(CombinationOrder.REVOLVING_DOOR);

// [1, 1], [1, 2], [2, 2], [2, 3], [1, 3], [3, 3]
Combinatoric<Integer> multiset =
    Domain.of(1, 2, 3).choose(2).unlimited().order(CombinationOrder.REVOLVING_DOOR);
```

`CombinationOrder.EADES_MCKAY` is the Eades–McKay order (Eades and McKay
1984; TAOCP 7.2.1.3), and `CombinationOrder.CHASE` is Chase's sequence (Chase
1989; TAOCP 7.2.1.3, Algorithm C). Both are strong minimal change orders for
combinations of a set. In Eades–McKay order each step exchanges one element for
another and no element of the combination lies between the two. In Chase's
sequence each step moves one element to a neighbouring value, or two values away
over a value that is not in the combination:

```java
// [1, 2], [1, 3], [2, 3], [2, 4], [1, 4], [3, 4]
Combinatoric<Integer> eadesMcKay =
    Domain.of(1, 2, 3, 4).choose(2).order(CombinationOrder.EADES_MCKAY);

// [3, 4], [1, 4], [2, 4], [2, 3], [1, 3], [1, 2]
Combinatoric<Integer> chase =
    Domain.of(1, 2, 3, 4).choose(2).order(CombinationOrder.CHASE);
```

With unrestricted repetition, both orders list the combinations through the
usual correspondence with combinations of a set (`x[i] = c[i] + i`), so each
step changes one element without passing another. Neither order is defined for
restricted repetition, where some value can repeat more than once but fewer
than `k` times, so `order()` rejects those domains.

`PermutationOrder.REFLECTED` reflects lexicographic order: permutations are
grouped by their first element, and every second group is listed in reverse,
with the same rule applied to the rest of each permutation. With unrestricted
repetition this is the reflected Gray code (TAOCP 7.2.1.1), where each step
changes one position to a neighbouring value. For a domain without like
elements each step changes one position or swaps two. Reflected order is not
always a Gray code when some value can repeat more than once but fewer than `k`
times, for example the 3-permutations of `{1, 2, 2, 3, 3}`, so those
domains are rejected for now.

`PermutationOrder.MULTISET_SWAP` lists the permutations of every element of a domain, with
any like elements, so that each permutation differs from the one before it by
swapping two positions. It ranks and unranks in `O(n * d)` steps for `n`
elements and `d` unique values, and iterates in `O(n)` steps per permutation:

```java
// [1, 1, 2, 2], [1, 2, 1, 2], [1, 2, 2, 1], [2, 1, 2, 1], [2, 1, 1, 2], [2, 2, 1, 1]
Combinatoric<Integer> swaps =
    Domain.of(1, 1, 2, 2).arrange(4).order(PermutationOrder.MULTISET_SWAP);
```

The order peels off the first value. The positions of its copies are a bit
string, listed in the Eades-McKay order of TAOCP 7.2.1.3, where each step moves
one bit across a run of the other bit, and the bit strings are listed in reverse
for every second permutation of the other values. Each step then swaps a copy of
the first value with another element, and the rank is a mixed radix number of
the bit string ranks. We have not found this construction in the literature:
Ko and Ruskey (1992) give a swap Gray code for multiset permutations without
ranking. Multiset swap order needs `k` to equal the total size of the domain, and other
lengths are rejected.

`PermutationOrder.STEINHAUS_JOHNSON_TROTTER` is plain changes (Trotter 1962,
Johnson 1963; Algorithm P in TAOCP 7.2.1.2). Each permutation differs from the
one before it by swapping two adjacent positions:

```java
// [1, 2, 3], [1, 3, 2], [3, 1, 2], [3, 2, 1], [2, 3, 1], [2, 1, 3]
Combinatoric<Integer> plain =
    Domain.of(1, 2, 3).arrange(3).order(PermutationOrder.STEINHAUS_JOHNSON_TROTTER);
```

When `k` is smaller than the domain, permutations are grouped by the set of
values they use, with the sets in Eades–McKay order (TAOCP 7.2.1.3), and plain
changes order the values within each group, reversed in every second group.
Each step then swaps two adjacent positions or, between groups, changes one
position to a value that no other value of the permutation lies between.
Adjacent transpositions cannot list the permutations of most domains with like
elements: each swap changes the parity of the number of inversions, and four
of the six arrangements of `1, 1, 2, 2` are even, so no list can alternate. Those
domains are rejected, unless `k` is at most one, where no value can repeat.

`PermutationOrder.HEAP` is Heap's algorithm (Heap 1963), in the form of
Sedgewick's survey (1977). Each permutation differs from the one before it by
swapping two positions, which need not be adjacent:

```java
// [1, 2, 3], [2, 1, 3], [3, 1, 2], [1, 3, 2], [2, 3, 1], [3, 2, 1]
Combinatoric<Integer> heap =
    Domain.of(1, 2, 3).arrange(3).order(PermutationOrder.HEAP);
```

Shorter permutations differ by a swap or by replacing one value. Like plain
changes, Heap's order needs values that do not repeat, unless `k` is at most one,
and ranking and unranking take `O(n * k)` steps for `n` values.

`PermutationOrder.TWO_CHANGE` covers the domains and lengths that `REFLECTED`
and `MULTISET_SWAP` reject, including shorter permutations with restricted repetition.
A change replaces the element of one position or swaps two positions. Most
permutations differ from the one before them by one change, a few differ by two,
and none by more:

```java
// [1, 1], [2, 1], [3, 1], [1, 3], [1, 2], [2, 3], [3, 2]
// [1, 2] -> [2, 3] replaces both elements, the only two-change step.
Combinatoric<Integer> twoChange =
    Domain.of(1, 1, 2, 3).arrange(2).order(PermutationOrder.TWO_CHANGE);
```

The order peels off the first value and groups permutations by how many copies
of it they use, most first. Each group is a grid: the rows are the permutations
of the other elements in the same order, one value at a time, and the columns
are the positions of the first value as Eades-McKay bit strings. Moving to a
neighbouring column swaps a copy of the first value with another element, and
each group is walked by a fixed path of up to three boustrophedon pieces, so
that one group ends next to where the next one starts. Because the path is a
fixed pattern, ranking and unranking take `O(k * d)` steps for `d` unique values,
and each iterator step takes `O(k)` steps.

What the order guarantees comes from exhaustive checks, not a proof. Over every
length of every domain with up to 6 unique values, each repeated up to 4 times,
and at most 11 elements (11,116 cases and 515 million steps), every permutation
appears once, no step makes more than two changes, and 0.012% of steps make two.
Over the smaller domains of the Gray Code Limits below, 0.2% of the steps of
shorter permutations make two changes, and the worst domains are the
2-permutations of `{1, 1, 2, 3}` or `{1, 1, 1, 2, 3}`, with one step in six.
Permutations of every element never needed two changes in our checks. Even
domains without like elements can get a two-change step, for example `[2, 1,
3]` to `[2, 3, 4]` in the 3-permutations of `{1, 2, 3, 4}`, so prefer
`REFLECTED` or `MULTISET_SWAP` where they apply. On the 10-permutations of `{1, 1, 2, 2,
..., 6, 6}` (4,082,400 permutations), iterating takes about 65 ns per
permutation against 45 ns for lexicographic order, and on the 12-permutations
of each of `{1, ..., 10}` twice (1.9 * 10^11 permutations), a rank and an unrank
take about 1.5 µs against 42 µs.

### Gray Code Limits

These are the smallest domains, by size and then by `k`, where a kind of Gray
code fails. They come from an exhaustive search of small domains: up to 9
elements and 4 unique values, each repeated at most 3 times.

- **Adjacent swaps:** the 4-permutations of `{1, 1, 2, 2}` have no Gray code
  where each step changes one position or swaps two neighbouring positions.
  Four of the six permutations (`1122`, `1221`, `2112`, `2211`) have an even
  number of inversions and two (`1212`, `2121`) have an odd number. An adjacent
  swap changes the parity, so a listing alternates between the two groups and
  can include at most five permutations. Stachowiak (1992) characterizes the
  multisets whose permutations have an adjacent swap Gray code; the same parity
  count rules out most multisets where fewer than two values repeat an odd
  number of times. `MULTISET_SWAP` swaps any two positions, which avoids the problem.
- **Changing one position:** the 3-permutations of `{1, 1, 1, 2}` (`111`,
  `112`, `121`, `211`) have no Gray code where each step only changes the value
  of one position, because `112`, `121` and `211` each differ from the others in
  two positions. Swaps are needed too.
- **Reflected order:** in the 3-permutations of `{1, 2, 2, 3, 3}`, `[1, 3, 2]`
  is followed by `[2, 3, 3]`, which changes two positions without swapping them.
  Every domain with 4 or fewer elements gives a Gray code in reflected order, and
  whether a larger domain does depends on the order of its values.
- **Shorter lengths with multiset swap order:** no rankable Gray code is known when `k`
  is less than the size of a domain with restricted repetition. No order built
  like `MULTISET_SWAP`, one value at a time, gives one for the 4-permutations of
  `{1, 1, 2, 2, 3, 3}` (54 permutations), even though a search finds a Gray
  code for them. A rankable order where a few steps make two changes does
  exist, and is `TWO_CHANGE`: in our tests, about 0.2% of its steps make two
  changes, and the smallest domain where it uses one is the 2-permutations of
  `{1, 1, 2, 3}`, where `[1, 2]` is followed by `[2, 3]`. No domain we tested,
  up to 11 elements, needed more than two changes.

### Linear-Time Ranking

`PermutationOrder.MYRVOLD_RUSKEY` is the order of Myrvold and Ruskey, "Ranking
and unranking permutations in linear time" (Information Processing Letters 79,
2001). A rank is read as mixed-radix digits, and unranking swaps each digit into
place, so `unrank(long)` and `rank(T[])` take time linear in the number of
values, with no counting tables. On 20 distinct values that is about 130 ns per
call, where lexicographic order takes about 60 µs. The order is neither
lexicographic nor a Gray code. For `k` shorter than the domain, the same steps
stop after `k` swaps. Domains with like elements are rejected.

```java
// [b, c, a], [c, a, b], [b, a, c], [c, b, a], [a, c, b], [a, b, c]
Combinatoric<String> fast =
    Domain.of("a", "b", "c").arrange(3).order(PermutationOrder.MYRVOLD_RUSKEY);
```

### Cool-lex

`COOL_LEX` is the prefix shift order of Ruskey and Williams ("The coolest way
to generate combinations", Discrete Mathematics, 2009) and Williams ("Loopless
generation of multiset permutations using a constant number of variables by
prefix shifts", SODA 2009). Each step only changes a prefix of the previous
element, which makes iteration cheap.

```java
// [1, 2], [2, 3], [1, 3], [2, 4], [3, 4], [1, 4]
Combinatoric<Integer> cool =
    Domain.of(1, 2, 3, 4).choose(2).order(CombinationOrder.COOL_LEX);

// [2, 1, 1], [1, 2, 1], [1, 1, 2]
Combinatoric<Integer> shifts =
    Domain.of(1, 1, 2).arrange(3).order(PermutationOrder.COOL_LEX);
```

Cool-lex combinations are defined for domains without like elements and for
unrestricted repetition, and they rank in `O(k)` steps.
Cool-lex permutations support any like elements, but only as permutations of
the whole domain, so `k` must be the size of the domain. Other domains and
lengths are rejected. Ranking cool-lex
permutations takes up to `O(n^2 d)` steps for `n` elements with `d` unique
values, because no faster ranking is published.

### Repetition

How many times a value appears in the domain limits how many times it can
repeat in a result. After `choose(k)` or `arrange(k)`, four methods change that
limit before you pick an order:

| Method | Every value can repeat |
|--------|------------------------|
| `unlimited()` | up to `k` times |
| `multiplicity(n)` | up to `n` times, whatever the domain holds |
| `maxMultiplicity(n)` | up to `n` times, or fewer if the domain holds fewer |
| `distinctOnly()` | once, the same as `maxMultiplicity(1)` |

```java
// the 15 combinations of length 4 with repetition
Combinatoric<Integer> multisets = Domain.of(1, 2, 3).choose(4).unlimited();

// the 81 sequences of length 4 over {1, 2, 3}
Combinatoric<Integer> sequences = Domain.of(1, 2, 3).arrange(4).unlimited();

// each value at most twice
Combinatoric<Integer> pairs = Domain.of(1, 2, 3).choose(4).multiplicity(2);

// [1, 2], [1, 3], [2, 3]: the repeated 1 and 3 are used once
Combinatoric<Integer> distinct = Domain.of(1, 1, 2, 3, 3).choose(2).distinctOnly();
```

`Domain.multiplicity(n)` and `Domain.maxMultiplicity(n)` do the same to a domain
directly.

### Streams

`Combinatoric` collections return a spliterator that is `ORDERED`, `SIZED`,
`SUBSIZED`, `IMMUTABLE` and `NONNULL`, reports the exact `long` size, and
splits by rank range. Streams visit elements in rank order, `count()` does not
iterate, and parallel streams start each split at its rank without buffering:

```java
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

Combinatoric<Integer> combinations = Domain.of(domain).choose(6);

long total = combinations.stream().count();

List<List<Integer>> matches = combinations.parallelStream()
    .filter(c -> c[0] + c[1] > 4)
    .map(Arrays::asList)
    .collect(Collectors.toList());

// stream a range of ranks
combinations.subList(1_000L, 2_000L).stream().forEach(c -> System.out.println(Arrays.toString(c)));
```

A domain can also be copied from a collection or collected from a stream.
`Domain.of(list)` is rejected, because it would make a domain whose only value
is the list:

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

### Visitors

A `Visitor` walks a collection one element at a time and hears only what
changed since the element before, instead of getting a new array each time.
`forEachChange` drives it. It lists elements in the same order as the
collection: lexicographic by default, or any `CombinationOrder` or
`PermutationOrder`. Following Knuth's TAOCP volume 4A, the `Visitor` gets
`initialize` with the first element, then either one `interchange` or one
`replace` for each position that changed, `visit` once per element and `end`
at the finish. A permutation Gray code such as `STEINHAUS_JOHNSON_TROTTER`
(plain changes) reports a single interchange per element:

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

An `interchange` names the two positions, smaller first, and a `replace` names
the position with its old and new values. The state array already holds the new
values when either is called. To look at each element without tracking changes,
use `Visitor.of`:

```java
Domain.of("a", "b", "c").choose(2)
    .forEachChange(Visitor.of(state -> System.out.println(Arrays.toString(state))));
```

`forEachChange` works on any `Combinatoric`, and `subList(from, to)` limits it
to a rank range.
Every order has a walk of its own that reports each change as it makes it,
separate from the iterator, and tests check each walk against a reference walk
that compares successive states.

### Indexing and Sub-ranges

Collections are indexed and sliced by `long` rank (`longSize()`, `unrank(long)`,
`subList(long, long)`), so they can be far larger than `Integer.MAX_VALUE`.

A `Combinatoric` is not a `java.util.List`: its elements are arrays, which
compare by identity, so `List` equality and hashing would be meaningless. Where
an API needs a `List`, `asList()` returns an unmodifiable view of a collection
with at most `Integer.MAX_VALUE` elements:

```java
import com.xiantrimble.combinatorics.Combinatoric;
import com.xiantrimble.combinatorics.Domain;
import java.util.Arrays;
import java.util.List;

int k = 6;
Integer[] domain = new Integer[40];
for (int i = 0; i < domain.length; i++) {
  domain[i] = i + 1;
}

Combinatoric<Integer> combinations = Domain.of(domain).choose(k);

// the 1,000,000th combination
System.out.println(Arrays.toString(combinations.unrank(1_000_000L)));

// the sub-collection covering positions 100..500
for (Integer[] combination : combinations.subList(100L, 500L)) {
  System.out.println(Arrays.toString(combination));
}

// membership is found by rank, not by scanning
boolean present = combinations.contains(new Integer[] {1, 2, 3, 4, 5, 6});

// a List view of the first ten, for APIs that need one
List<Integer[]> firstTen = combinations.subList(0L, 10L).asList();
```

### Counting Combinations and Permutations

`exactSize()` counts the combinations or permutations as a `BigInteger`, without
iterating, so it works past `Long.MAX_VALUE`:

```java
import com.xiantrimble.combinatorics.Domain;
import java.math.BigInteger;

Domain<Integer> domain = Domain.of(1, 1, 1, 1, 2, 2, 2, 3, 3, 4);

BigInteger combinationCount = domain.choose(6).exactSize();
BigInteger permutationCount = domain.arrange(6).exactSize();
```

`longSize()` gives the same count as a `long`. Ranks are `long`s too, so past
`Long.MAX_VALUE` results `longSize()`, `unrank()`, `rank()`, `listIterator(long)`
and `subList()` throw `ArithmeticException`. The results can still be listed from
the first one with `iterator()`, `stream()` and `forEachChange()`, and
`contains()` still checks them. Two-change order ranks every step, so its
`order()` throws instead.

```java
import com.xiantrimble.combinatorics.Domain;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

// 21! is about 5.1e19, more than Long.MAX_VALUE.
Domain<Integer> twentyOne = Domain.copyOf(IntStream.rangeClosed(1, 21).boxed().collect(Collectors.toList()));
List<Integer[]> firstFive = twentyOne.arrangeAll().stream().limit(5).collect(Collectors.toList());
```

The `Counts` class counts straight from a domain's `multiplicities()`, without
building a list. `c(k, multiplicities)` and `p(k, multiplicities)` return a `long`
and throw `ArithmeticException` past `Long.MAX_VALUE`, while `exactC` and
`exactP` return the exact count as a `BigInteger`:

```java
import com.xiantrimble.combinatorics.Counts;

int[] multiplicities = domain.multiplicities();          // [4, 3, 2, 1]
long combinationCount = Counts.c(6, multiplicities);      // 20
BigInteger exactCount = Counts.exactP(6, multiplicities); // 1490
```
