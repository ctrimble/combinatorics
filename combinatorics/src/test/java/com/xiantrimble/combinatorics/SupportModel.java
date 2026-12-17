/**
 * Copyright (C) 2026 Christian Trimble (xiantrimble@gmail.com)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *         http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.xiantrimble.combinatorics;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * What every order claims, written down once from the documentation: the enum Javadoc, the
 * class Javadoc and the order pages of the site.  The model does not ask the library what
 * it supports; the tests check the library against the model ({@link SupportModelTest},
 * {@link SupportModelAgreementTest} and {@link SupportModelClaimsTest}), take their lists of
 * orders from it ({@link OrderingOracleTest} and {@link CrossOrderTest}), and
 * {@link SupportModelDocs} writes the order tables of the README and the site, and the
 * claims in {@code site/src/data/order-claims.json}, from it.  A new order needs an entry
 * here, or {@link SupportModelTest} fails.
 *
 * <p>
 * The entries are in the order of the documentation's tables, not of the enums.
 */
final class SupportModel {
  private SupportModel() {
  }

  /** Combinations or permutations. */
  enum Kind {
    COMBINATION("combination", "combinations"),
    PERMUTATION("permutation", "permutations");

    /** The prefix of the order's key, as in {@code combination.CHASE}. */
    final String key;
    /** The folder of the order's page on the site. */
    final String folder;

    Kind(String key, String folder) {
      this.key = key;
      this.folder = folder;
    }
  }

  /**
   * The domains and lengths an order accepts, as the documentation states the rule.  Every
   * rule rejects a negative length.
   */
  enum Domains {
    /** Any domain and any length. */
    ANY("any", "any domain and any length"),
    /** Every value appears once, or every value can repeat {@code k} times. */
    SET_OR_UNRESTRICTED("no repeated values, or unrestricted repetition",
        "every value appears once, or every value can repeat k times"),
    /** No value can appear twice in a result, so like elements only when {@code k <= 1}. */
    NO_REPEATS("no repeated values", "no value can appear twice in a result: like elements only when k is at most 1"),
    /**
     * Results use every element of the domain: {@code k = n}, and the trivial lengths
     * {@code k = 0} (one empty result) and {@code k > n} (none).
     */
    FULL_LENGTH("any repeated values, permutations of the whole domain",
        "any repeated values, but k must be the size of the domain, or 0, or more than the size");

    /** The text of the Domains column of the order tables. */
    final String table;
    /** The rule, in words. */
    final String rule;

    Domains(String table, String rule) {
      this.table = table;
      this.rule = rule;
    }

    /** Whether the rule accepts a length over a domain with these multiplicities. */
    boolean accepts(int k, int[] multiplicities) {
      if(k < 0) {
        return false;
      }
      switch (this) {
        case ANY:
          return true;
        case SET_OR_UNRESTRICTED:
          return Arrays.stream(multiplicities).allMatch(m -> m == 1)
              || Arrays.stream(multiplicities).allMatch(m -> m >= k);
        case NO_REPEATS:
          return k <= 1 || Arrays.stream(multiplicities).allMatch(m -> m == 1);
        case FULL_LENGTH:
          return k == 0 || k >= Arrays.stream(multiplicities).asLongStream().sum();
        default:
          throw new IllegalStateException(name());
      }
    }
  }

  /** A limit on the number of results, past which an order is not supported. */
  enum SizeLimit {
    /** No limit. */
    NONE(null),
    /** At most {@link Long#MAX_VALUE} results, because the order ranks every step. */
    LONG_MAX_VALUE(BigInteger.valueOf(Long.MAX_VALUE));

    /** The most results, or null. */
    final BigInteger most;

    SizeLimit(BigInteger most) {
      this.most = most;
    }
  }

  /**
   * How each result differs from the one before it.  Results are compared as lists of the
   * positions of their values in {@link Domain#distinct()}.  For combinations a change is a
   * value exchanged for another, counted as a multiset; for permutations it is a value
   * replaced in one position or the values of two positions swapped.
   */
  enum Step {
    /** No limit on the change. */
    ANY(null, "no limit"),
    /** One value is exchanged for another. */
    EXCHANGE(1, "one value out, one value in"),
    /**
     * The bit string of the combination has a prefix rotated one place to the right: one bit
     * for each value without like elements, so one or two values are exchanged, and the stars
     * and bars string {@code 1^c[0] 0 1^c[1] 0 ...} with unrestricted repetition, where one
     * step can exchange every value.
     */
    PREFIX_ROTATION(null, "a prefix of the bit string rotates one place, so one or two values out and as many in without"
        + " repeated values; with unrestricted repetition the stars and bars string rotates, which can exchange every"
        + " value"),
    /**
     * Near-perfect, as Knuth calls Chase's sequence: one value moves to a neighbouring value,
     * or two along over a value not in the combination.  With unrestricted repetition this
     * holds for {@code x[i] = c[i] + i}.
     */
    NEAR_PERFECT(1, "one value moves to a neighbour, or two along over a value not in the combination"),
    /**
     * Homogeneous: one value is exchanged and no value of the combination lies between the
     * two.  With unrestricted repetition this holds for {@code x[i] = c[i] + i}.
     */
    HOMOGENEOUS(1, "one value out, one in, with no value of the combination between them"),
    /** One change: a value replaced in one position, or two positions swapped. */
    ONE_CHANGE(1, "one value replaced, or two positions swapped"),
    /**
     * Reflected: without like elements, one change; with unrestricted repetition, one
     * position changes to a neighbouring value.
     */
    REFLECTED(1, "one value replaced or two positions swapped; with unrestricted repetition one position moves to a"
        + " neighbouring value"),
    /** Two positions are swapped. */
    SWAP(1, "two positions swapped"),
    /**
     * Plain changes: two neighbouring positions are swapped, or, for shorter permutations,
     * one position changes to a value that is not in the permutation and that no value of
     * the permutation lies between.
     */
    ADJACENT_SWAP(1, "two neighbouring positions swapped; shorter permutations may instead replace one value with"
        + " one not in the permutation and no value of the permutation between them"),
    /** One element moves to the front. */
    PREFIX_SHIFT(null, "one element moves to the front"),
    /** One change, or two. */
    AT_MOST_TWO_CHANGES(2, "one or two changes, each a value replaced or two positions swapped");

    /** The most changes in one step over every domain the order accepts, or null for no limit. */
    final Integer most;
    /** The rule, in words. */
    final String rule;

    Step(Integer most, String rule) {
      this.most = most;
      this.rule = rule;
    }

    /** True if each step is one change, a Gray code. */
    boolean grayCode() {
      return most != null && most == 1;
    }

    /**
     * Whether {@code b} may follow {@code a} under this rule.
     *
     * @param a the positions of the values of a result, in its order.
     * @param b the positions of the values of the next result.
     * @param multiplicities the multiplicities of the domain.
     */
    boolean allows(List<Integer> a, List<Integer> b, int[] multiplicities) {
      boolean set = Arrays.stream(multiplicities).allMatch(m -> m == 1);
      int n = Arrays.stream(multiplicities).sum();
      switch (this) {
        case ANY:
          return true;
        case EXCHANGE:
          return exchanged(a, b) == 1;
        case PREFIX_ROTATION: {
          List<Integer> x = bits(a, multiplicities, set);
          List<Integer> y = bits(b, multiplicities, set);
          boolean rotated = false;
          for(int length = 2; length <= x.size() && !rotated; length++) {
            List<Integer> shifted = new ArrayList<Integer>();
            shifted.add(x.get(length - 1));
            shifted.addAll(x.subList(0, length - 1));
            shifted.addAll(x.subList(length, x.size()));
            rotated = shifted.equals(y);
          }
          int exchanged = exchanged(a, b);
          return rotated && (!set || exchanged == 1 || exchanged == 2);
        }
        case NEAR_PERFECT: {
          List<Integer> x = spread(a, set);
          List<Integer> y = spread(b, set);
          int at = onlyDifference(x, y);
          if(at < 0) {
            return false;
          }
          int distance = Math.abs(x.get(at) - y.get(at));
          return distance == 1 || distance == 2 && !x.contains((x.get(at) + y.get(at)) / 2);
        }
        case HOMOGENEOUS:
          return onlyDifference(spread(a, set), spread(b, set)) >= 0;
        case ONE_CHANGE:
          return changes(a, b) == 1;
        case REFLECTED: {
          if(set) {
            return changes(a, b) == 1;
          }
          int at = onlyDifference(a, b);
          return at >= 0 && Math.abs(a.get(at) - b.get(at)) == 1;
        }
        case SWAP:
          return changes(a, b) == 1 && differences(a, b).size() == 2;
        case ADJACENT_SWAP: {
          List<Integer> differ = differences(a, b);
          if(differ.size() == 2 && differ.get(1) == differ.get(0) + 1 && changes(a, b) == 1) {
            return true;
          }
          if(differ.size() != 1 || a.size() == n || a.contains(b.get(differ.get(0)))) {
            return false;
          }
          int low = Math.min(a.get(differ.get(0)), b.get(differ.get(0)));
          int high = Math.max(a.get(differ.get(0)), b.get(differ.get(0)));
          return a.stream().noneMatch(value -> value > low && value < high);
        }
        case PREFIX_SHIFT:
          for(int i = 1; i < a.size(); i++) {
            List<Integer> shifted = new ArrayList<Integer>();
            shifted.add(a.get(i));
            shifted.addAll(a.subList(0, i));
            shifted.addAll(a.subList(i + 1, a.size()));
            if(shifted.equals(b) && !b.equals(a)) {
              return true;
            }
          }
          return false;
        case AT_MOST_TWO_CHANGES: {
          int changes = changes(a, b);
          return changes == 1 || changes == 2;
        }
        default:
          throw new IllegalStateException(name());
      }
    }
  }

  /** The independent oracle for an order's own sequence, or none when only the set of results is known. */
  enum Sequence {
    LEXICOGRAPHIC,
    COLEXICOGRAPHIC,
    REVOLVING_DOOR,
    REFLECTED,
    MYRVOLD_RUSKEY,
    SWAP,
    PLAIN_CHANGES,
    /** No oracle here: the results are checked as a set, and the order's own test checks its sequence. */
    SET_ONLY
  }

  /** A claim about the first or last result of a list that is not empty. */
  enum Endpoint {
    /** No claim. */
    NONE,
    /** The first {@code k} elements of the domain, in domain order. */
    FIRST_ELEMENTS,
    /** The last {@code k} elements of the domain, in domain order. */
    LAST_ELEMENTS,
    /** Every element of the domain, in reverse domain order (the empty result when k is 0). */
    REVERSED;

    /** The expected result over the flat list of the domain's elements, or null for no claim. */
    <T> List<T> expected(List<T> elements, int k) {
      switch (this) {
        case FIRST_ELEMENTS:
          return elements.subList(0, k);
        case LAST_ELEMENTS:
          return elements.subList(elements.size() - k, elements.size());
        case REVERSED: {
          List<T> reversed = new ArrayList<T>(elements);
          Collections.reverse(reversed);
          return reversed.subList(0, k);
        }
        default:
          return null;
      }
    }
  }

  /**
   * One order and what it claims.
   *
   * @param kind combinations or permutations.
   * @param key the enum constant.
   * @param implementation the class that lists the results.
   * @param page the order's page on the site, under {@code orders/}.
   * @param isDefault whether this is the order of a selection or arrangement without one.
   * @param domains the domains and lengths it accepts.
   * @param sizeLimit the most results it accepts.
   * @param step how each result differs from the one before it.
   * @param stepText the Each step column of the order tables.
   * @param sequence the oracle for its sequence.
   * @param first what the first result is.
   * @param last what the last result is.
   * @param cost the cost of ranking, unranking and stepping, as the order's page states it.
   */
  record Entry(Kind kind, Enum<?> key, Class<?> implementation, String page, boolean isDefault, Domains domains,
  SizeLimit sizeLimit, Step step, String stepText, Sequence sequence, Endpoint first, Endpoint last,
  String cost) {

    /** The key, as in {@code combination.CHASE}. */
    String name() {
      return kind.key + "." + key.name();
    }

    /** Whether the order accepts a length and domain, from the model alone. */
    boolean accepts(int k, Domain<?> domain) {
      int[] multiplicities = domain.multiplicities();
      if(!domains.accepts(k, multiplicities)) {
        return false;
      }
      return sizeLimit.most == null || count(kind, k, multiplicities).compareTo(sizeLimit.most) <= 0;
    }

    /** The library's answer to whether this order supports a length and domain. */
    boolean supports(int k, Domain<?> domain) {
      return key instanceof CombinationOrder ? ((CombinationOrder)key).supports(k, domain)
          : ((PermutationOrder)key).supports(k, domain);
    }

    /** Creates the order's results through its enum. */
    <T> Combinatoric<T> create(int k, Domain<T> domain) {
      return key instanceof CombinationOrder ? ((CombinationOrder)key).create(k, domain)
          : ((PermutationOrder)key).create(k, domain);
    }

    @Override
    public String toString() {
      return name();
    }
  }

  private static Entry combination(CombinationOrder key, Class<?> implementation, String page, boolean isDefault,
      Domains domains, Step step, String stepText, Sequence sequence, Endpoint first, Endpoint last, String cost) {
    return new Entry(Kind.COMBINATION, key, implementation, Kind.COMBINATION.folder + "/" + page, isDefault, domains,
        SizeLimit.NONE, step, stepText, sequence, first, last, cost);
  }

  private static Entry permutation(PermutationOrder key, Class<?> implementation, String page, boolean isDefault,
      Domains domains, SizeLimit sizeLimit, Step step, String stepText, Sequence sequence, Endpoint first,
      String cost) {
    return new Entry(Kind.PERMUTATION, key, implementation, Kind.PERMUTATION.folder + "/" + page, isDefault, domains,
        sizeLimit, step, stepText, sequence, first, Endpoint.NONE, cost);
  }

  /** Every order, in the order of the documentation's tables. */
  static final List<Entry> ENTRIES = List.of(
      combination(CombinationOrder.LEXICOGRAPHIC, LexicographicCombinations.class, "lexicographic", true,
          Domains.ANY, Step.ANY, "ordered by first value, then second, and so on", Sequence.LEXICOGRAPHIC,
          Endpoint.FIRST_ELEMENTS, Endpoint.NONE,
          "ranking and unranking take O((d + k) · m) for d unique values with up to m copies each, after a counting"
              + " table of O(k · d · m) is built when the list is created"),
      combination(CombinationOrder.COLEXICOGRAPHIC, ColexicographicCombinations.class, "colexicographic", false,
          Domains.ANY, Step.ANY, "ordered by last value, then the one before, and so on", Sequence.COLEXICOGRAPHIC,
          Endpoint.FIRST_ELEMENTS, Endpoint.NONE,
          "ranking takes O(k) and unranking O(k + d) for d unique values, after a counting table of O(k · d · m) is"
              + " built when the list is created, for up to m copies of a value"),
      combination(CombinationOrder.REVOLVING_DOOR, RevolvingDoorCombinations.class, "revolving-door", false,
          Domains.ANY, Step.EXCHANGE, "exchanges one value for another", Sequence.REVOLVING_DOOR, Endpoint.NONE,
          Endpoint.NONE, "ranking, unranking and each step take O(n + k) for n unique values"),
      combination(CombinationOrder.CHASE, ChaseCombinations.class, "chase", false, Domains.SET_OR_UNRESTRICTED,
          Step.NEAR_PERFECT, "moves one value to a neighbour, or two along over a value not in the combination",
          Sequence.SET_ONLY, Endpoint.LAST_ELEMENTS, Endpoint.NONE, "ranking and unranking take O(n + k)"),
      combination(CombinationOrder.EADES_MCKAY, EadesMcKayCombinations.class, "eades-mckay", false,
          Domains.SET_OR_UNRESTRICTED, Step.HOMOGENEOUS,
          "exchanges one value for another, with no value of the combination between them", Sequence.SET_ONLY,
          Endpoint.FIRST_ELEMENTS, Endpoint.LAST_ELEMENTS, "ranking and unranking take O(n + k)"),
      combination(CombinationOrder.COOL_LEX, CoolLexCombinations.class, "cool-lex", false,
          Domains.SET_OR_UNRESTRICTED, Step.PREFIX_ROTATION,
          "rotates a prefix of its bit string, exchanging one or two values when no value repeats",
          Sequence.SET_ONLY, Endpoint.FIRST_ELEMENTS, Endpoint.NONE,
          "ranking takes O(k); each step takes constant time on average"),
      permutation(PermutationOrder.LEXICOGRAPHIC, LexicographicPermutations.class, "lexicographic", true,
          Domains.ANY, SizeLimit.NONE, Step.ANY, "ordered by first value, then second, and so on",
          Sequence.LEXICOGRAPHIC, Endpoint.FIRST_ELEMENTS,
          "ranking and unranking take O(k² · d² · m) for d unique values with up to m copies each"),
      permutation(PermutationOrder.TWO_CHANGE, TwoChangePermutations.class, "two-change", false, Domains.ANY,
          SizeLimit.LONG_MAX_VALUE, Step.AT_MOST_TWO_CHANGES,
          "one change, and rarely two (a change replaces a value or swaps two positions)", Sequence.SET_ONLY,
          Endpoint.FIRST_ELEMENTS, "ranking and unranking take O(k · d) for d unique values; each step takes O(k)"),
      permutation(PermutationOrder.REFLECTED, ReflectedPermutations.class, "reflected", false,
          Domains.SET_OR_UNRESTRICTED, SizeLimit.NONE, Step.REFLECTED, "changes one position, or swaps two",
          Sequence.REFLECTED, Endpoint.NONE,
          "ranking and unranking take O(k² · d² · m) for d unique values with up to m copies each, the same as"
              + " lexicographic order"),
      permutation(PermutationOrder.MULTISET_SWAP, MultisetSwapPermutations.class, "multiset-swap", false,
          Domains.FULL_LENGTH, SizeLimit.NONE, Step.SWAP, "swaps two positions", Sequence.SWAP,
          Endpoint.FIRST_ELEMENTS,
          "ranking and unranking take O(n · d) for n elements and d unique values; each step takes O(n)"),
      permutation(PermutationOrder.COOL_LEX, CoolLexPermutations.class, "cool-lex", false, Domains.FULL_LENGTH,
          SizeLimit.NONE, Step.PREFIX_SHIFT, "moves one value to the front", Sequence.SET_ONLY, Endpoint.REVERSED,
          "each step takes time proportional to the shifted prefix; ranking takes up to O(n² · d)"),
      permutation(PermutationOrder.STEINHAUS_JOHNSON_TROTTER, SteinhausJohnsonTrotterPermutations.class,
          "steinhaus-johnson-trotter", false, Domains.NO_REPEATS, SizeLimit.NONE, Step.ADJACENT_SWAP,
          "swaps two neighbouring positions, or replaces one value when k < n", Sequence.PLAIN_CHANGES, Endpoint.NONE,
          "ranking and unranking take O(k² + k log n); each step takes O(k) amortised"),
      permutation(PermutationOrder.HEAP, HeapPermutations.class, "heap", false, Domains.NO_REPEATS, SizeLimit.NONE,
          Step.ONE_CHANGE, "swaps two positions, or replaces one value when k < n", Sequence.SET_ONLY, Endpoint.FIRST_ELEMENTS,
          "ranking and unranking take O(n · k) for n values"),
      permutation(PermutationOrder.MYRVOLD_RUSKEY, MyrvoldRuskeyPermutations.class, "myrvold-ruskey", false,
          Domains.NO_REPEATS, SizeLimit.NONE, Step.ANY, "not a minimal change order; ranks and unranks in linear time",
          Sequence.MYRVOLD_RUSKEY, Endpoint.NONE, "ranking and unranking take O(n), about 140 to 170 ns on 20 values"));

  /** The entries of one kind, in the order of the documentation's tables. */
  static List<Entry> entries(Kind kind) {
    return ENTRIES.stream().filter(entry -> entry.kind() == kind).toList();
  }

  /** The entry for an enum constant. */
  static Entry entry(Enum<?> key) {
    for(Entry entry : ENTRIES) {
      if(entry.key() == key) {
        return entry;
      }
    }
    throw new IllegalArgumentException("no model entry for " + key);
  }

  /** The entries of one kind that accept a length and domain, from the model alone. */
  static List<Entry> accepting(Kind kind, int k, Domain<?> domain) {
    return entries(kind).stream().filter(entry -> entry.accepts(k, domain)).toList();
  }

  // ---------------------------------------------------------------------------------------
  // Counting and comparing results, independently of the library.
  // ---------------------------------------------------------------------------------------

  /**
   * The number of combinations or permutations of length k over a domain with these
   * multiplicities, by multiplying out generating functions.
   */
  static BigInteger count(Kind kind, int k, int[] multiplicities) {
    if(k < 0) {
      return BigInteger.ZERO;
    }
    // ways[j]: the results of length j over the values so far.
    BigInteger[] ways = new BigInteger[k + 1];
    Arrays.fill(ways, BigInteger.ZERO);
    ways[0] = BigInteger.ONE;
    for(int m : multiplicities) {
      BigInteger[] next = new BigInteger[k + 1];
      Arrays.fill(next, BigInteger.ZERO);
      for(int j = 0; j <= k; j++) {
        if(ways[j].signum() == 0) {
          continue;
        }
        for(int copies = 0; copies <= m && j + copies <= k; copies++) {
          BigInteger placed = kind == Kind.COMBINATION ? BigInteger.ONE : binomial(j + copies, copies);
          next[j + copies] = next[j + copies].add(ways[j].multiply(placed));
        }
      }
      ways = next;
    }
    return ways[k];
  }

  private static BigInteger binomial(int n, int r) {
    BigInteger result = BigInteger.ONE;
    for(int i = 0; i < r; i++) {
      result = result.multiply(BigInteger.valueOf(n - i)).divide(BigInteger.valueOf(i + 1));
    }
    return result;
  }

  /** The number of values of b that are not in a, counting like values as a multiset. */
  static int exchanged(List<Integer> a, List<Integer> b) {
    List<Integer> pool = new ArrayList<Integer>(a);
    int exchanged = 0;
    for(Integer value : b) {
      if(!pool.remove(value)) {
        exchanged++;
      }
    }
    return exchanged;
  }

  /** The positions where a and b differ. */
  static List<Integer> differences(List<Integer> a, List<Integer> b) {
    List<Integer> differ = new ArrayList<Integer>();
    for(int i = 0; i < a.size(); i++) {
      if(!a.get(i).equals(b.get(i))) {
        differ.add(i);
      }
    }
    return differ;
  }

  /** The one position where a and b differ, or -1. */
  private static int onlyDifference(List<Integer> a, List<Integer> b) {
    List<Integer> differ = differences(a, b);
    return differ.size() == 1 ? differ.get(0) : -1;
  }

  /**
   * A sorted combination as a set: itself for a domain without like elements, and
   * {@code x[i] = c[i] + i} with repetition.
   */
  private static List<Integer> spread(List<Integer> combination, boolean set) {
    List<Integer> sorted = new ArrayList<Integer>(combination);
    Collections.sort(sorted);
    if(!set) {
      for(int i = 0; i < sorted.size(); i++) {
        sorted.set(i, sorted.get(i) + i);
      }
    }
    return sorted;
  }

  /**
   * A sorted combination as a bit string: one bit for each value of a domain without like
   * elements, set for the chosen values, or with repetition {@code 1^c[0] 0 1^c[1] 0 ... 0
   * 1^c[d-1]} for {@code c[v]} copies of value {@code v}.
   */
  private static List<Integer> bits(List<Integer> combination, int[] multiplicities, boolean set) {
    int[] copies = new int[multiplicities.length];
    for(int value : combination) {
      copies[value]++;
    }
    List<Integer> bits = new ArrayList<Integer>();
    for(int v = 0; v < copies.length; v++) {
      if(set) {
        bits.add(copies[v]);
        continue;
      }
      if(v > 0) {
        bits.add(0);
      }
      bits.addAll(Collections.nCopies(copies[v], 1));
    }
    return bits;
  }

  /**
   * The fewest changes, each replacing one value or swapping two positions, that turn a into
   * b, or 3 for more than two.
   */
  static int changes(List<Integer> a, List<Integer> b) {
    List<Integer> d = differences(a, b);
    switch (d.size()) {
      case 0:
      case 1:
        return d.size();
      case 2:
        return swapped(a, b, d.get(0), d.get(1)) ? 1 : 2;
      case 3: {
        // a swap and a replacement, or a cycle of three, which is two swaps.
        int i = d.get(0);
        int j = d.get(1);
        int l = d.get(2);
        if(swapped(a, b, i, j) || swapped(a, b, i, l) || swapped(a, b, j, l)) {
          return 2;
        }
        boolean cycle = a.get(i).equals(b.get(j)) && a.get(j).equals(b.get(l)) && a.get(l).equals(b.get(i))
            || a.get(i).equals(b.get(l)) && a.get(l).equals(b.get(j)) && a.get(j).equals(b.get(i));
        return cycle ? 2 : 3;
      }
      case 4: {
        // two disjoint swaps.
        int[][] pairings = {{0, 1, 2, 3}, {0, 2, 1, 3}, {0, 3, 1, 2}};
        for(int[] p : pairings) {
          if(swapped(a, b, d.get(p[0]), d.get(p[1])) && swapped(a, b, d.get(p[2]), d.get(p[3]))) {
            return 2;
          }
        }
        return 3;
      }
      default:
        return 3;
    }
  }

  private static boolean swapped(List<Integer> a, List<Integer> b, int i, int j) {
    return a.get(i).equals(b.get(j)) && a.get(j).equals(b.get(i));
  }
}
