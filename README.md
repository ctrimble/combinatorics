# Java Combinatorics

A Java library for listing the combinations and permutations of a domain, with a focus on fast iteration.
The documentation, with a page for every order, is at <https://ctrimble.github.io/combinatorics/>.

- **Combinations** and **permutations** are `Combinatoric` collections that can be iterated, streamed, ranked and
  sliced by `long` rank, so they can hold far more than `Integer.MAX_VALUE` results.
- **Repeated values** in a domain, such as `{1, 1, 2, 2, 3}`, are handled as a multiset: no result is listed twice.
- **Counting** without listing, as a `long` or a `BigInteger`.
- **14 orders**, 6 for combinations and 8 for permutations, among them 7 Gray codes, where each result makes one
  change from the one before. Every order ranks with `rank(T[])` and unranks with `unrank(long)`.
- **Streams** are sized with the exact `long` size, and `parallelStream()` splits by rank range.
- **Visitors** hear each result as the changes from the one before, with Knuth's names from TAOCP volume 4A.
- **No runtime dependencies.**

## Requirements

- Java 17 or later

## Add the dependency

The library is on Maven Central:

```xml
<dependency>
  <groupId>com.xiantrimble.combinatorics</groupId>
  <artifactId>combinatorics</artifactId>
  <version>0.3.0</version>
</dependency>
```

With Gradle, add `implementation("com.xiantrimble.combinatorics:combinatorics:0.3.0")`. Versions 0.1.0 and 0.2.0, from
2013, predate this API.

The jar is a named module, `com.xiantrimble.combinatorics`. If your code is a module too, add
`requires com.xiantrimble.combinatorics;` to its `module-info.java`.

## Build from source

Building needs Maven 3.9.12 or later. The repository's Maven wrapper downloads that version for you:

```sh
git clone https://github.com/ctrimble/combinatorics.git
cd combinatorics
./mvnw clean install
```

This installs the current development version, the `<version>` in `pom.xml`, into your local Maven repository.

## Quick start

Everything starts from a `Domain`, the values to choose from. `choose(k)` lists the combinations of length `k`,
`arrange(k)` lists the permutations, and `order(...)` picks the order they are listed in. Without `order()`, results
are in lexicographic order.

```java
import com.xiantrimble.combinatorics.CombinationOrder;
import com.xiantrimble.combinatorics.Combinatoric;
import com.xiantrimble.combinatorics.Domain;
import java.util.Arrays;

// [c, d], [a, d], [b, d], [b, c], [a, c], [a, b]
Combinatoric<String> pairs = Domain.of("a", "b", "c", "d").choose(2).order(CombinationOrder.CHASE);

for (String[] pair : pairs) {
  System.out.println(Arrays.toString(pair));
}

pairs.longSize();                      // 6
pairs.unrank(3L);                      // [b, c]
pairs.rank(new String[] {"b", "c"});   // 3

// Repeated values are a multiset, so each result is listed once.
Domain.of(1, 1, 1, 1, 2, 2, 2, 3, 3, 4).choose(6).longSize();  // 20
Domain.of(1, 1, 1, 1, 2, 2, 2, 3, 3, 4).arrange(6).longSize(); // 1490
```

The [getting started guide](https://ctrimble.github.io/combinatorics/getting-started/) goes on from here.

## Orders

Pass a `CombinationOrder` or a `PermutationOrder` to `order()`. `LEXICOGRAPHIC`, `COLEXICOGRAPHIC`, `REVOLVING_DOOR`
and `TWO_CHANGE` support any repeated elements and any length, and the other orders limit one or the other. `order()`
throws `IllegalArgumentException` for a domain or length that the order does not support, with a message that says
why and names the orders that do, and `supportedOrders()` lists them before you pick one. Past `Long.MAX_VALUE`
results `TWO_CHANGE` is rejected too, because it ranks every step.

<!-- Generated from SupportModel by SupportModelDocs; see site/README.md to regenerate. -->

### Combination orders

| Order | Domains | Each step |
|-------|---------|-----------|
| [`LEXICOGRAPHIC`](https://ctrimble.github.io/combinatorics/orders/combinations/lexicographic/) (default) | any | ordered by first value, then second, and so on |
| [`COLEXICOGRAPHIC`](https://ctrimble.github.io/combinatorics/orders/combinations/colexicographic/) | any | ordered by last value, then the one before, and so on |
| [`REVOLVING_DOOR`](https://ctrimble.github.io/combinatorics/orders/combinations/revolving-door/) | any | exchanges one value for another |
| [`CHASE`](https://ctrimble.github.io/combinatorics/orders/combinations/chase/) | no repeated values, or unrestricted repetition | moves one value to a neighbour, or two along over a value not in the combination |
| [`EADES_MCKAY`](https://ctrimble.github.io/combinatorics/orders/combinations/eades-mckay/) | no repeated values, or unrestricted repetition | exchanges one value for another, with no value of the combination between them |
| [`COOL_LEX`](https://ctrimble.github.io/combinatorics/orders/combinations/cool-lex/) | no repeated values, or unrestricted repetition | rotates a prefix of its bit string, exchanging one or two values when no value repeats |

### Permutation orders

| Order | Domains and lengths | Each step |
|-------|---------------------|-----------|
| [`LEXICOGRAPHIC`](https://ctrimble.github.io/combinatorics/orders/permutations/lexicographic/) (default) | any | ordered by first value, then second, and so on |
| [`TWO_CHANGE`](https://ctrimble.github.io/combinatorics/orders/permutations/two-change/) | any, up to `Long.MAX_VALUE` results | one change, and rarely two (a change replaces a value or swaps two positions) |
| [`REFLECTED`](https://ctrimble.github.io/combinatorics/orders/permutations/reflected/) | no repeated values, or unrestricted repetition | changes one position, or swaps two |
| [`MULTISET_SWAP`](https://ctrimble.github.io/combinatorics/orders/permutations/multiset-swap/) | any repeated values, permutations of the whole domain | swaps two positions |
| [`COOL_LEX`](https://ctrimble.github.io/combinatorics/orders/permutations/cool-lex/) | any repeated values, permutations of the whole domain | moves one value to the front |
| [`STEINHAUS_JOHNSON_TROTTER`](https://ctrimble.github.io/combinatorics/orders/permutations/steinhaus-johnson-trotter/) | no repeated values | swaps two neighbouring positions, or replaces one value when k < n |
| [`HEAP`](https://ctrimble.github.io/combinatorics/orders/permutations/heap/) | no repeated values | swaps two positions, or replaces one value when k < n |
| [`MYRVOLD_RUSKEY`](https://ctrimble.github.io/combinatorics/orders/permutations/myrvold-ruskey/) | no repeated values | not a minimal change order; ranks and unranks in linear time |

<!-- End of the generated order tables. -->

"Unrestricted repetition" means every value can repeat up to `k` times, as with `unlimited()`, and "restricted
repetition" is anything between that and no repeated values. Each order's page shows its steps, what it supports and
what it costs, and [Gray code limits](https://ctrimble.github.io/combinatorics/orders/gray-code-limits/) shows the smallest domains
where a kind of Gray code cannot exist.

## Documentation

- [Getting started](https://ctrimble.github.io/combinatorics/getting-started/): build it, and list your first combinations and permutations.
- [The fluent API](https://ctrimble.github.io/combinatorics/guides/fluent-api/): domains, lengths, order checks and counting.
- [Repetition](https://ctrimble.github.io/combinatorics/guides/repetition/): unrestricted, limited or no repetition.
- [Ranking and sub-ranges](https://ctrimble.github.io/combinatorics/guides/ranking/): `rank`, `unrank`, `subList`, and lists past `Long.MAX_VALUE`.
- [Streams](https://ctrimble.github.io/combinatorics/guides/streams/) and [visitors](https://ctrimble.github.io/combinatorics/guides/visitors/).
- [Choosing an order](https://ctrimble.github.io/combinatorics/orders/), with a page for every order.
- [The `comb` command](https://ctrimble.github.io/combinatorics/cli/): combinations and permutations from the shell.
- [Javadoc](https://ctrimble.github.io/combinatorics/apidocs/).
- [Changelog](CHANGELOG.md): what changed in each release, and how to upgrade from 0.2.0.

The site's sources are in [`site/`](site/). Every Java sample in this README and on the site runs in the build, in
`DocSamplesTest`, and `ReadmeOrdersTest` checks the tables above against the order enums, the site's order tables and
the examples the site generates from the library.
