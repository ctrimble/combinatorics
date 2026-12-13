# Java Combinatorics

A Java library for generating and iterating over combinations and permutations
of a domain, with a focus on fast iteration.

- **Combinations** and **permutations** are exposed as `Combinatoric`
  collections that extend `java.util.List`, so they can be iterated, indexed,
  and sub-listed (including sub-ranges that exceed `int` range via `long`
  APIs).
- Handles **repeated elements** in a domain correctly (e.g. `{1,1,2,2,3}`).
- Supports **counting** the number of combinations/permutations without
  materializing them.
- Every collection is a **bijection with the natural numbers**: `get(long)`
  unranks and `longIndexOf` ranks, in the collection's order.
- Supports several **orders**: lexicographic, colexicographic and revolving
  door (Gray code) combinations, and lexicographic, reflected (Gray code) or
  transposition-ordered permutations.
- Works with **Java streams**: `stream()` is sized with the exact `long` size
  and `parallelStream()` splits by rank range.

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

All entry points are static factory methods on the `CombinatoricFactory` class.

### Iterating Combinations

`Combinatoric<T>` extends `List<T[]>`, so each combination is a `T[]` of length
`k` which can be iterated directly (including with `for`-each loops):

```java
import com.xiantrimble.combinatorics.CombinatoricFactory;
import com.xiantrimble.combinatorics.Combinatoric;
import java.util.Arrays;

int k = 6;
Integer[] domain = {1, 1, 1, 1, 2, 2, 2, 3, 3, 4};

Combinatoric<Integer> combinations = CombinatoricFactory.createCombinations(k, domain);

System.out.println(combinations.longSize());

for (Integer[] combination : combinations) {
  System.out.println(Arrays.toString(combination));
}
```

### Iterating Permutations

Permutations work the same way as combinations. Each permutation is a `T[]` of
length `k`, and permutations are listed in lexicographic order:

```java
import com.xiantrimble.combinatorics.CombinatoricFactory;
import com.xiantrimble.combinatorics.Combinatoric;
import java.util.Arrays;

int k = 6;
Integer[] domain = {1, 1, 1, 1, 2, 2, 2, 3, 3, 4};

Combinatoric<Integer> permutations = CombinatoricFactory.createPermutations(k, domain);

for (Integer[] permutation : permutations) {
  System.out.println(Arrays.toString(permutation));
}
```

### Choosing an Order

The two-argument factory methods list combinations and permutations in
lexicographic order. Pass a
`CombinationOrder` or `PermutationOrder` to choose another order. Every order
except `REFLECTED`, `MYRVOLD_RUSKEY`, `SWAP`, `STEINHAUS_JOHNSON_TROTTER`, `COOL_LEX`, `CHASE`
and `EADES_MCKAY` supports any repeated elements in the domain and any length, and
`get(long)` and `longIndexOf` rank and unrank in that order:

```java
import com.xiantrimble.combinatorics.CombinationOrder;
import com.xiantrimble.combinatorics.CombinatoricFactory;
import com.xiantrimble.combinatorics.Combinatoric;
import com.xiantrimble.combinatorics.PermutationOrder;

// [1, 2], [1, 3], [2, 3], [1, 4], [2, 4], [3, 4]
Combinatoric<Integer> colex =
    CombinatoricFactory.createCombinations(CombinationOrder.COLEXICOGRAPHIC, 2, 1, 2, 3, 4);

// [1, 1, 2], [1, 2, 1], [2, 1, 1]
Combinatoric<Integer> lex =
    CombinatoricFactory.createPermutations(PermutationOrder.LEXICOGRAPHIC, 3, 1, 1, 2);
```

| Order | Combinations | Permutations |
|-------|--------------|--------------|
| `LEXICOGRAPHIC` | `Combinations` (default) | `LexicographicPermutations` (default) |
| `COLEXICOGRAPHIC` | `ColexicographicCombinations` | |
| `REVOLVING_DOOR` | `RevolvingDoorCombinations`: each combination differs from the one before it by exchanging one element for another | |
| `CHASE` | `ChaseCombinations`: Chase's sequence, each step moves one element by one or two values, for domains without like elements or with unrestricted repetition, see below | |
| `EADES_MCKAY` | `EadesMcKayCombinations`: each step exchanges one element for another with no element between them, for domains without like elements or with unrestricted repetition, see below | |
| `REFLECTED` | | `ReflectedPermutations`: a Gray code for domains without like elements or with unrestricted repetition, see below |
| `SWAP` | | `SwapPermutations`: a Gray code for permutations of every element of any domain, where each step swaps two positions, see below |
| `TWO_CHANGE` | | `TwoChangePermutations`: a near Gray code for any domain and any length, where each step makes one change and a few steps make two, see below |
| `MYRVOLD_RUSKEY` | | `MyrvoldRuskeyPermutations`: linear-time ranking and unranking for domains without like elements, see below |
| `STEINHAUS_JOHNSON_TROTTER` | | `SteinhausJohnsonTrotterPermutations`: plain changes, where each permutation differs from the one before it by swapping two adjacent positions; domains without like elements only, see below |
| `COOL_LEX` | `CoolLexCombinations`: each combination rotates a prefix of the one before it, see below | `CoolLexPermutations`: each permutation moves one element of the one before it to the front, see below |

### Gray Codes

The Gray code orders list each element so that it differs from the one before it
by a minimal change, and they rank, unrank and stream like every other order.

`CombinationOrder.REVOLVING_DOOR` extends Knuth's revolving door order (TAOCP
7.2.1.3) to domains with like elements. Each combination differs from the one
before it by exchanging one element for another, whatever the multiplicities:

```java
// [1, 2], [2, 3], [1, 3], [3, 4], [2, 4], [1, 4]
Combinatoric<Integer> door =
    CombinatoricFactory.createCombinations(CombinationOrder.REVOLVING_DOOR, 2, 1, 2, 3, 4);

// [1, 1], [1, 2], [2, 2], [2, 3], [1, 3], [3, 3]
Combinatoric<Integer> multiset = CombinatoricFactory.createCombinations(
    CombinationOrder.REVOLVING_DOOR, 2, Domain.of(1, 2, 3).withMultiplicity(2));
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
    CombinatoricFactory.createCombinations(CombinationOrder.EADES_MCKAY, 2, 1, 2, 3, 4);

// [3, 4], [1, 4], [2, 4], [2, 3], [1, 3], [1, 2]
Combinatoric<Integer> chase =
    CombinatoricFactory.createCombinations(CombinationOrder.CHASE, 2, 1, 2, 3, 4);
```

With unrestricted repetition, both orders list the combinations through the
usual correspondence with combinations of a set (`x[i] = c[i] + i`), so each
step changes one element without passing another. Neither order is defined for
restricted repetition, where some value can repeat more than once but fewer
than `k` times, so those domains throw `UnsupportedOperationException`.
`ChaseCombinations.supports(k, domain)` and
`EadesMcKayCombinations.supports(k, domain)` check a domain first.

`PermutationOrder.REFLECTED` reflects lexicographic order: permutations are
grouped by their first element, and every second group is listed in reverse,
with the same rule applied to the rest of each permutation. With unrestricted
repetition this is the reflected Gray code (TAOCP 7.2.1.1), where each step
changes one position to a neighbouring value. For a domain without like
elements each step changes one position or swaps two. Reflected order is not
always a Gray code when some value can repeat more than once but fewer than `k`
times, for example the 3-permutations of `{1, 2, 2, 3, 3}`, so those
domains throw `UnsupportedOperationException` for now.
`ReflectedPermutations.supports(k, domain)` checks a domain first.

`PermutationOrder.SWAP` lists the permutations of every element of a domain, with
any like elements, so that each permutation differs from the one before it by
swapping two positions. It ranks and unranks in `O(n * d)` steps for `n`
elements and `d` unique values, and iterates in `O(n)` steps per permutation:

```java
// [1, 1, 2, 2], [1, 2, 1, 2], [1, 2, 2, 1], [2, 1, 2, 1], [2, 1, 1, 2], [2, 2, 1, 1]
Combinatoric<Integer> swaps =
    CombinatoricFactory.createPermutations(PermutationOrder.SWAP, 4, 1, 1, 2, 2);
```

The order peels off the first value. The positions of its copies are a bit
string, listed in the Eades-McKay order of TAOCP 7.2.1.3, where each step moves
one bit across a run of the other bit, and the bit strings are listed in reverse
for every second permutation of the other values. Each step then swaps a copy of
the first value with another element, and the rank is a mixed radix number of
the bit string ranks. We have not found this construction in the literature:
Ko and Ruskey (1992) give a swap Gray code for multiset permutations without
ranking. Swap order needs `k` to equal the total size of the domain, and other
lengths throw `UnsupportedOperationException`. `SwapPermutations.supports(k,
domain)` checks a domain first.

`PermutationOrder.STEINHAUS_JOHNSON_TROTTER` is plain changes (Trotter 1962,
Johnson 1963; Algorithm P in TAOCP 7.2.1.2). Each permutation differs from the
one before it by swapping two adjacent positions:

```java
// [1, 2, 3], [1, 3, 2], [3, 1, 2], [3, 2, 1], [2, 3, 1], [2, 1, 3]
Combinatoric<Integer> plain = CombinatoricFactory.createPermutations(
    PermutationOrder.STEINHAUS_JOHNSON_TROTTER, 3, 1, 2, 3);
```

When `k` is smaller than the domain, permutations are grouped by the set of
values they use, with the sets in Eades–McKay order (TAOCP 7.2.1.3), and plain
changes order the values within each group, reversed in every second group.
Each step then swaps two adjacent positions or, between groups, changes one
position to a value that no other value of the permutation lies between.
Adjacent transpositions cannot list the permutations of most domains with like
elements: each swap changes the parity of the number of inversions, and four
of the six arrangements of `1, 1, 2, 2` are even, so no list can alternate. Those
domains
throw `UnsupportedOperationException`. Use
`SteinhausJohnsonTrotterPermutations.supports(k, domain)` to check a domain.

`PermutationOrder.TWO_CHANGE` covers the domains and lengths that `REFLECTED`
and `SWAP` reject, including shorter permutations with restricted repetition.
A change replaces the element of one position or swaps two positions. Most
permutations differ from the one before them by one change, a few differ by two,
and none by more:

```java
// [1, 1], [2, 1], [3, 1], [1, 3], [1, 2], [2, 3], [3, 2]
// [1, 2] -> [2, 3] replaces both elements, the only two-change step.
Combinatoric<Integer> twoChange =
    CombinatoricFactory.createPermutations(PermutationOrder.TWO_CHANGE, 2, 1, 1, 2, 3);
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
`REFLECTED` or `SWAP` where they apply. On the 10-permutations of `{1, 1, 2, 2,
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
  count rules out most multisets where fewer than two values have an odd
  multiplicity. `SWAP` swaps any two positions, which avoids the problem.
- **Changing one position:** the 3-permutations of `{1, 1, 1, 2}` (`111`,
  `112`, `121`, `211`) have no Gray code where each step only changes the value
  of one position, because `112`, `121` and `211` each differ from the others in
  two positions. Swaps are needed too.
- **Reflected order:** in the 3-permutations of `{1, 2, 2, 3, 3}`, `[1, 3, 2]`
  is followed by `[2, 3, 3]`, which changes two positions without swapping them.
  Every domain with 4 or fewer elements gives a Gray code in reflected order, and
  whether a larger domain does depends on the order of its values.
- **Shorter lengths with swap order:** no rankable Gray code is known when `k`
  is less than the size of a domain with restricted repetition. No order built
  like `SWAP`, one value at a time, gives one for the 4-permutations of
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
place, so `get(long)` and `longIndexOf` take time linear in the number of
values, with no counting tables. On 20 distinct values that is about 130 ns per
call, where lexicographic order takes about 60 µs. The order is neither
lexicographic nor a Gray code. For `k` shorter than the domain, the same steps
stop after `k` swaps. Domains with like elements throw
`UnsupportedOperationException`; `MyrvoldRuskeyPermutations.supports(k, domain)`
checks a domain first.

```java
// [b, c, a], [c, a, b], [b, a, c], [c, b, a], [a, c, b], [a, b, c]
Combinatoric<String> fast =
    CombinatoricFactory.createPermutations(PermutationOrder.MYRVOLD_RUSKEY, 3, "a", "b", "c");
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
    CombinatoricFactory.createCombinations(CombinationOrder.COOL_LEX, 2, 1, 2, 3, 4);

// [2, 1, 1], [1, 2, 1], [1, 1, 2]
Combinatoric<Integer> shifts =
    CombinatoricFactory.createPermutations(PermutationOrder.COOL_LEX, 3, 1, 1, 2);
```

Cool-lex combinations are defined for domains without like elements and for
unrestricted repetition, and they rank in `O(k)` steps.
Cool-lex permutations support any like elements, but only as permutations of
the whole domain, so `k` must be the size of the domain. Other domains and
lengths throw `UnsupportedOperationException`; `CoolLexCombinations.supports`
and `CoolLexPermutations.supports` check them first. Ranking cool-lex
permutations takes up to `O(n^2 d)` steps for `n` elements with `d` unique
values, because no faster ranking is published.

### Repetition

The multiplicity of each value in the domain limits how many times it can
repeat. `Domain.withMultiplicity` sets the same limit for every value, so
combinations or permutations with unrestricted repetition use a multiplicity
of `k`:

```java
Domain<Integer> domain = Domain.of(1, 2, 3).withMultiplicity(4);

// the 15 combinations of length 4 with repetition
Combinatoric<Integer> multisets = CombinatoricFactory.createCombinations(4, domain);

// the 81 sequences of length 4 over {1, 2, 3}
Combinatoric<Integer> sequences =
    CombinatoricFactory.createPermutations(PermutationOrder.LEXICOGRAPHIC, 4, domain);
```

### Streams

`Combinatoric` collections return a spliterator that is `ORDERED`, `SIZED`,
`SUBSIZED`, `IMMUTABLE` and `NONNULL`, reports the exact `long` size, and
splits by rank range. Streams visit elements in rank order, `count()` does not
iterate, and parallel streams start each split at its rank without buffering:

```java
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

Combinatoric<Integer> combinations = CombinatoricFactory.createCombinations(6, domain);

long total = combinations.stream().count();

List<List<Integer>> matches = combinations.parallelStream()
    .filter(c -> c[0] + c[1] > 4)
    .map(Arrays::asList)
    .collect(Collectors.toList());

// stream a range of ranks
combinations.subList(1_000L, 2_000L).stream().forEach(c -> System.out.println(Arrays.toString(c)));
```

A domain can also be collected from a stream:

```java
import java.util.stream.Stream;

Domain<String> letters = Stream.of("a", "b", "b", "c").collect(Domain.toDomain(String.class));
```

### Change Events

A `CombinatoricGenerator` reports each element as the change from the element
before it, instead of returning a new array. It lists elements in the same
order as the matching collection: lexicographic by default, or any
`CombinationOrder` or `PermutationOrder`. The handler gets `init` for the first
element, then either one `swap` or one `replace` for each position that
changed, and `evaluate` once per element. A permutation Gray code such as
`STEINHAUS_JOHNSON_TROTTER` reports a single swap per element:

```java
import com.xiantrimble.combinatorics.AbstractCombinatoricHandler;
import com.xiantrimble.combinatorics.CombinatoricFactory;
import com.xiantrimble.combinatorics.CombinatoricGenerator;
import com.xiantrimble.combinatorics.PermutationOrder;
import java.util.Arrays;

CombinatoricGenerator<Integer> generator = CombinatoricFactory.createPermutationsGenerator(
    PermutationOrder.STEINHAUS_JOHNSON_TROTTER, 4, 1, 2, 3, 4);
generator.setHandler(new AbstractCombinatoricHandler<Integer>() {
  private Integer[] state;
  public void init(Integer[] state) { this.state = state; } // updated in place
  public void swap(Integer newA, int ai, Integer newB, int bi) { }
  public void replace(Integer newValue, Integer oldValue, int i) { }
  public void evaluate() { System.out.println(Arrays.toString(state)); }
});
generator.range(0, 12).execute(); // the first 12 of the 24 permutations
```

`CombinatoricFactory.createGenerator(combinatoric)` makes a generator for any
`Combinatoric`, including a `subList`.

### Indexing and Sub-ranges

Because `Combinatoric` extends `List`, collections can be indexed and sliced by
position. Large collections use the `long`-based APIs (`longSize`, `get(long)`,
`subList(long, long)`):

```java
import com.xiantrimble.combinatorics.CombinatoricFactory;
import com.xiantrimble.combinatorics.Combinatoric;
import java.util.Arrays;

int k = 6;
Integer[] domain = new Integer[40];
for (int i = 0; i < domain.length; i++) {
  domain[i] = i + 1;
}

Combinatoric<Integer> combinations = CombinatoricFactory.createCombinations(k, domain);

// the 1,000,000th combination
System.out.println(Arrays.toString(combinations.get(1_000_000L)));

// the sub-collection covering positions 100..500
for (Integer[] combination : combinations.subList(100L, 500L)) {
  System.out.println(Arrays.toString(combination));
}

// membership is found by rank, not by scanning
boolean present = combinations.contains(new Integer[] {1, 2, 3, 4, 5, 6});
```

### Counting Combinations and Permutations

The `CombMathUtils` class computes the number of combinations (`c`) and
permutations (`p`) of a given length `k` for a domain, without iterating. The
counts are derived from the domain's multiplicity (the rank of each distinct
element), which is obtained from a `Domain` via
`CombinatoricFactory.createDomain` and `Domain.toMultiplicity`:

```java
import com.xiantrimble.combinatorics.CombMathUtils;
import com.xiantrimble.combinatorics.CombinatoricFactory;
import com.xiantrimble.combinatorics.Domain;

int k = 6;
Integer[] domain = {1, 1, 1, 1, 2, 2, 2, 3, 3, 4};

// c(k, m) — number of combinations
Domain<Integer> domainObj = CombinatoricFactory.createDomain(domain);
int[] multiplicity = domainObj.toMultiplicity();

long combinationCount = CombMathUtils.c(k, multiplicity);

// p(k, m) — number of permutations
long permutationCount = CombMathUtils.p(k, multiplicity);
```
