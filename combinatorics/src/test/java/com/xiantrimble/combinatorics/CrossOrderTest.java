/**
 * Copyright (C) 2012 Christian Trimble (xiantrimble@gmail.com)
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedClass;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Ties the orders together: over every domain and length in {@link TestDomains#setups()},
 * every supported combination order lists the same results, ignoring order, and so does
 * every supported permutation order; both agree with a brute force over the domain's
 * values and with {@link Counts}; and the permutations of length k, each sorted by domain
 * position, are exactly the combinations of length k.  Every order a selection or
 * arrangement does not list must be rejected.  The orders, and which of them fit a domain
 * and length, come from {@link SupportModel}; {@link SupportModelAgreementTest} checks that
 * the library agrees.
 */
@ParameterizedClass(name = "{0} {1}")
@MethodSource("parameters")
public class CrossOrderTest {

  /** Combinations or permutations. */
  enum Kind {
    CHOOSE(SupportModel.Kind.COMBINATION),
    ARRANGE(SupportModel.Kind.PERMUTATION);

    final SupportModel.Kind model;

    Kind(SupportModel.Kind model) {
      this.model = model;
    }
  }

  public static Collection<Object[]> parameters() {
    List<Object[]> parameters = new ArrayList<Object[]>();
    for(TestDomains.Setup setup : TestDomains.setups()) {
      for(Kind kind : Kind.values()) {
        parameters.add(new Object[]{kind, setup});
      }
    }
    return parameters;
  }

  private final Kind kind;
  private final Domain<Object> domain;
  private final int k;
  /** Each value's position in the domain, from {@link Domain#asList()} alone. */
  private final Map<Object, Integer> positions = new LinkedHashMap<Object, Integer>();

  public CrossOrderTest(Kind kind, TestDomains.Setup setup) {
    this.kind = kind;
    this.domain = setup.domain();
    this.k = setup.k();
    for(Object value : domain.asList()) {
      positions.putIfAbsent(value, positions.size());
    }
  }

  // ---------------------------------------------------------------------------------------
  // The orders, from the model, and as the library offers them.
  // ---------------------------------------------------------------------------------------

  private static List<Enum<?>> allOrders(Kind kind) {
    return SupportModel.entries(kind.model).stream().<Enum<?>>map(SupportModel.Entry::key).toList();
  }

  /** The orders the model accepts for this length and domain. */
  private static List<Enum<?>> acceptedOrders(Kind kind, int k, Domain<Object> domain) {
    return SupportModel.accepting(kind.model, k, domain).stream().<Enum<?>>map(SupportModel.Entry::key).toList();
  }

  private static boolean supports(Enum<?> order, int k, Domain<Object> domain) {
    return order instanceof CombinationOrder ? ((CombinationOrder)order).supports(k, domain)
        : ((PermutationOrder)order).supports(k, domain);
  }

  private static Combinatoric<Object> order(Enum<?> order, int k, Domain<Object> domain) {
    return order instanceof CombinationOrder ? domain.choose(k).order((CombinationOrder)order)
        : domain.arrange(k).order((PermutationOrder)order);
  }

  /** The orders the library lists for this length and domain. */
  private static Set<? extends Enum<?>> supportedOrders(Kind kind, int k, Domain<Object> domain) {
    return kind == Kind.CHOOSE ? domain.choose(k).supportedOrders() : domain.arrange(k).supportedOrders();
  }

  /** Each supported order's results, as lists of domain positions in iteration order. */
  private Map<Enum<?>, List<List<Integer>>> resultsByOrder(Kind kind) {
    Map<Enum<?>, List<List<Integer>>> results = new LinkedHashMap<Enum<?>, List<List<Integer>>>();
    for(Enum<?> order : acceptedOrders(kind, k, domain)) {
      results.put(order, resultsOf(order));
    }
    return results;
  }

  /** An order's results, as lists of domain positions in iteration order. */
  private List<List<Integer>> resultsOf(Enum<?> order) {
    List<List<Integer>> result = new ArrayList<List<Integer>>();
    for(Object[] element : order(order, k, domain)) {
      result.add(positionsOf(element));
    }
    return result;
  }

  private static Set<List<Integer>> sortedSet(Collection<List<Integer>> results) {
    Set<List<Integer>> set = new TreeSet<List<Integer>>(LEXICOGRAPHIC);
    set.addAll(results);
    return set;
  }

  private List<Integer> positionsOf(Object[] element) {
    List<Integer> result = new ArrayList<Integer>();
    for(Object value : element) {
      Integer position = positions.get(value);
      assertNotNull(position, () -> value + " is not in " + domain);
      result.add(position);
    }
    return result;
  }

  /** The results as a multiset: sorted, with duplicates kept. */
  private static List<List<Integer>> multiset(List<List<Integer>> results) {
    List<List<Integer>> sorted = new ArrayList<List<Integer>>(results);
    sorted.sort(LEXICOGRAPHIC);
    return sorted;
  }

  private static final Comparator<List<Integer>> LEXICOGRAPHIC = (a, b) -> {
    for(int i = 0; i < Math.min(a.size(), b.size()); i++) {
      int c = Integer.compare(a.get(i), b.get(i));
      if(c != 0) {
        return c;
      }
    }
    return Integer.compare(a.size(), b.size());
  };

  // ---------------------------------------------------------------------------------------
  // The brute force, from the flat list of the domain's values only.
  // ---------------------------------------------------------------------------------------

  /**
   * The combinations of length k: every k-subset of the flat list of values, as sorted
   * domain positions, without duplicates.
   */
  private List<List<Integer>> bruteForceChoose() {
    List<Object> flat = domain.asList();
    int n = flat.size();
    Set<List<Integer>> result = new TreeSet<List<Integer>>(LEXICOGRAPHIC);
    if(k > n) {
      return new ArrayList<List<Integer>>(result);
    }
    for(long mask = 0; mask < 1L << n; mask++) {
      if(Long.bitCount(mask) != k) {
        continue;
      }
      List<Integer> combination = new ArrayList<Integer>();
      for(int i = 0; i < n; i++) {
        if((mask & 1L << i) != 0) {
          combination.add(positions.get(flat.get(i)));
        }
      }
      combination.sort(null);
      result.add(combination);
    }
    return new ArrayList<List<Integer>>(result);
  }

  /** The permutations of length k: every distinct ordering of every combination of length k. */
  private List<List<Integer>> bruteForceArrange() {
    Set<List<Integer>> result = new TreeSet<List<Integer>>(LEXICOGRAPHIC);
    for(List<Integer> combination : bruteForceChoose()) {
      int[] p = combination.stream().mapToInt(Integer::intValue).toArray();
      do {
        List<Integer> permutation = new ArrayList<Integer>();
        for(int position : p) {
          permutation.add(position);
        }
        result.add(permutation);
      }
      while(nextPermutation(p));
    }
    return new ArrayList<List<Integer>>(result);
  }

  /** Steps a sequence to the next of its distinct orderings, in lexicographic order. */
  private static boolean nextPermutation(int[] p) {
    int i = p.length - 2;
    while(i >= 0 && p[i] >= p[i + 1]) {
      i--;
    }
    if(i < 0) {
      return false;
    }
    int j = p.length - 1;
    while(p[j] <= p[i]) {
      j--;
    }
    swap(p, i, j);
    for(int a = i + 1, b = p.length - 1; a < b; a++, b--) {
      swap(p, a, b);
    }
    return true;
  }

  private static void swap(int[] p, int i, int j) {
    int t = p[i];
    p[i] = p[j];
    p[j] = t;
  }

  private List<List<Integer>> bruteForce(Kind kind) {
    return kind == Kind.CHOOSE ? bruteForceChoose() : bruteForceArrange();
  }

  // ---------------------------------------------------------------------------------------
  // The checks.
  // ---------------------------------------------------------------------------------------

  @Test
  public void supportedOrdersAgreeWithSupports() {
    Set<? extends Enum<?>> supported = supportedOrders(kind, k, domain);
    assertEquals(kind == Kind.CHOOSE ? CombinationOrder.supportedOrders(k, domain)
        : PermutationOrder.supportedOrders(k, domain), supported);
    assertEquals(new LinkedHashSet<Enum<?>>(acceptedOrders(kind, k, domain)), new LinkedHashSet<Enum<?>>(supported),
        "the library supports what the model accepts");
    if(kind == Kind.ARRANGE && k == domain.totalSize()) {
      assertEquals(supported, domain.arrangeAll().supportedOrders());
    }
    for(Enum<?> order : allOrders(kind)) {
      if(supports(order, k, domain)) {
        assertTrue(supported.contains(order), order.name());
        Combinatoric<Object> combinatoric = order(order, k, domain);
        assertEquals(k, combinatoric.k(), order.name());
        assertEquals(domain, combinatoric.domain(), order.name());
      }
      else {
        assertFalse(supported.contains(order), order.name());
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> order(order, k, domain),
            order.name());
        assertTrue(e.getMessage().contains(order.name()), e.getMessage());
      }
    }
  }

  @Test
  public void everyOrderListsTheSameResults() {
    List<List<Integer>> expected = bruteForce(kind);
    Map<Enum<?>, List<List<Integer>>> results = resultsByOrder(kind);
    assertFalse(results.isEmpty(), "no order supports this setup");
    Enum<?> first = null;
    for(Map.Entry<Enum<?>, List<List<Integer>>> entry : results.entrySet()) {
      List<List<Integer>> actual = multiset(entry.getValue());
      assertEquals(expected, actual, entry.getKey().name());
      if(first != null) {
        assertEquals(multiset(results.get(first)), actual, first.name() + " and " + entry.getKey().name());
      }
      first = entry.getKey();
    }
  }

  @Test
  public void sizesMatchCounts() {
    int[] multiplicities = domain.multiplicities();
    long count = kind == Kind.CHOOSE ? Counts.c(k, multiplicities) : Counts.p(k, multiplicities);
    BigInteger bigCount = kind == Kind.CHOOSE ? Counts.bigC(k, multiplicities) : Counts.bigP(k, multiplicities);
    assertEquals(bruteForce(kind).size(), count);
    assertEquals(BigInteger.valueOf(count), bigCount);
    Combinatoric<Object> fluent = kind == Kind.CHOOSE ? domain.choose(k) : domain.arrange(k);
    assertEquals(count, fluent.longSize());
    assertEquals(bigCount, fluent.bigSize());
    for(Map.Entry<Enum<?>, List<List<Integer>>> entry : resultsByOrder(kind).entrySet()) {
      Combinatoric<Object> combinatoric = order(entry.getKey(), k, domain);
      assertEquals(count, combinatoric.longSize(), entry.getKey().name());
      assertEquals(bigCount, combinatoric.bigSize(), entry.getKey().name());
      assertEquals(count, entry.getValue().size(), entry.getKey().name());
    }
  }

  @Test
  public void permutationsCollapseOntoCombinations() {
    // both kinds, from the lexicographic orders, which support every domain and length.
    List<List<Integer>> combinations = resultsOf(CombinationOrder.LEXICOGRAPHIC);
    List<List<Integer>> permutations = resultsOf(PermutationOrder.LEXICOGRAPHIC);
    // every result of every order of this kind, against the other kind's lexicographic order.
    for(Map.Entry<Enum<?>, List<List<Integer>>> entry : resultsByOrder(kind).entrySet()) {
      List<List<Integer>> chosen = kind == Kind.CHOOSE ? entry.getValue() : combinations;
      List<List<Integer>> arranged = kind == Kind.ARRANGE ? entry.getValue() : permutations;
      Set<List<Integer>> collapsed = new LinkedHashSet<List<Integer>>();
      for(List<Integer> permutation : arranged) {
        List<Integer> sorted = new ArrayList<Integer>(permutation);
        sorted.sort(null);
        collapsed.add(sorted);
      }
      String label = entry.getKey().name();
      // each combination is listed sorted by domain position, once.
      for(List<Integer> combination : chosen) {
        List<Integer> sorted = new ArrayList<Integer>(combination);
        sorted.sort(null);
        assertEquals(sorted, combination, label);
      }
      assertEquals(sortedSet(collapsed), sortedSet(chosen), label);
      assertEquals(collapsed.size(), chosen.size(), label);
    }
  }
}
