# Changelog

This file lists the changes that matter to users of the library and the `comb` command, by release.

## 0.3.0 (unreleased)

This release replaces the API of 0.2.0. Code written for 0.2.0 has to change; see the last two parts below.

### What's new

- `Domain` is the entry point. `Domain.of(...)`, `Domain.copyOf(...)` and `Domain.toDomain()` make a domain, and
  `choose(k)`, `arrange(k)` and `arrangeAll()` start the combinations and permutations of it.
- Repeated values are a multiset, and `unlimited()`, `multiplicity(n)`, `maxMultiplicity(n)` and `distinctOnly()`
  set how often each value can repeat.
- 14 orders: 6 in `CombinationOrder` and 8 in `PermutationOrder`, among them 7 Gray codes. `order(...)` picks one,
  and `supportedOrders()` lists the orders that support a domain and length.
- Every order ranks with `rank(T[])` and unranks with `unrank(long)`, without iterating.
- Sizes and indexes are `long`, and `subList(long, long)` slices by rank. `bigSize()` counts past `Long.MAX_VALUE`.
- `Counts` counts combinations and permutations of a multiset without listing them, as a `long` or a `BigInteger`.
- `stream()` is sized with the exact `long` size, and `parallelStream()` splits by rank range.
- `forEachChange(Visitor)` reports each result as the changes from the one before, with Knuth's names.
- `comb`, a command line tool for combinations and permutations, built as a jar and as a GraalVM native executable.
- The library is a named Java module, `com.xiantrimble.combinatorics`, and has no runtime dependencies.

### Removed or renamed from 0.2.0

- `CombinatoricFactory` and `CombinatoricFactoryImpl` are removed. Start from `Domain` instead:
  - `createCombinations(k, values...)` -> `Domain.of(values...).choose(k)`
  - `createPermutations(k, values...)` -> `Domain.of(values...).arrange(k)`
  - `createGroupedDomain(values...)` -> `Domain.of(values...)`
  - `createGroupedDomain(max, values...)` -> `Domain.of(values...).maxMultiplicity(max)`
- `GroupedDomain` and `FastGroupedDomain` -> `Domain`. `toMultiplicity()` -> `multiplicities()`, and `entries()`
  or `distinct()` replace the list of groups and `toValueArray()`. `totalSize()` now returns a `long`.
- `Combinations`, `Permutations`, `IndexBasedPermutations` and `AbstractCombinatoric` are no longer public. Use the
  `Combinatoric` that `choose`, `arrange` or `order` returns.
- `Combinatoric` no longer extends `java.util.List`; it is `Iterable`. Its methods are renamed:
  - `getK()` -> `k()`, and `getDomain()` -> `domain()`, which returns a `Domain`
  - `get(int)` and `get(long)` -> `unrank(long)`
  - `indexOf(T[])` and `longIndexOf(T[])` -> `rank(T[])`
  - `size()` -> `longSize()`, or `bigSize()`
  - for the other `List` methods, use `asList()`, a read-only `List` view
- `CombMathUtils` and `CombMathUtilsImpl` -> `Counts`, with static methods: `c(k, m...)` -> `Counts.c(k, m...)` and
  `p(k, m...)` -> `Counts.p(k, m...)`.
- `CombinatoricEngine`, `CombinationsEngine`, `PermutationsEngine` and `IndexBasedPermutationsEngine` are removed.
  Call `forEachChange(visitor)` on any `Combinatoric` instead of `setHandler(handler)` and `execute()`.
- `CombinatoricHandler` and `AbstractCombinatoricHandler` -> `Visitor`:
  - `init(state)` -> `initialize(state)`, and `evaluate()` -> `visit()`
  - `swap(newA, ai, newB, bi)` -> `interchange(i, j)`, which gives the two positions only
  - `replace(newValue, oldValue, i)` -> `replace(i, oldValue, newValue)`
  - `start()` is removed, and `end()` now does nothing unless overridden
- `Utils` is no longer public.
- The jar is no longer an OSGi bundle, and no longer depends on Commons Math or Javolution.

### Upgrading from 0.2.0

1. Use Java 17 or later. 0.2.0 ran on Java 6.
2. Change the dependency version to 0.3.0.
3. If your project is modular, add `requires com.xiantrimble.combinatorics;` to its `module-info.java`.
4. Replace the factory calls with `Domain`, and the `Combinatoric` method names, as listed above.
5. Check the order of your values. 0.2.0 sorted them into natural order. `Domain.of(...)` keeps them in the order
   they first appear, so call `sorted()` on the domain to get natural order back.
6. Results are in lexicographic order unless you call `order(...)`. Pick another order there if you need one.
7. Move change handlers to `Visitor`, or use `Visitor.of(consumer)` when you only need each result.
8. Replace `CombMathUtils` with the static methods of `Counts`.
