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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.ListIterator;
import java.util.function.BiFunction;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedClass;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Checks every combinatoric implementation against a brute force enumeration of its
 * elements: the order, the bijection between ranks and elements, ranged and reverse
 * iteration, membership and streams.
 */
@ParameterizedClass(name = "{0}")
@MethodSource("parameters")
public class OrderingOracleTest {

  /** How a combinatoric orders its elements, relative to the brute force enumeration. */
  enum Expected {
    LEXICOGRAPHIC,
    COLEXICOGRAPHIC,
    /** The revolving door order, from {@link GrayCodeOracle#revolvingDoor}. */
    REVOLVING_DOOR,
    /** The reflected order, from {@link GrayCodeOracle#reflected}. */
    REFLECTED,
    /** The Myrvold and Ruskey order, from {@link MyrvoldRuskeyPermutationsTest#oracle}. */
    MYRVOLD_RUSKEY,
    /** The swap order, from {@link GrayCodeOracle#swap}. */
    MULTISET_SWAP,
    /** Steinhaus–Johnson–Trotter order, from {@link SteinhausJohnsonTrotterOracle#order}. */
    STEINHAUS_JOHNSON_TROTTER,
    /** Only the set of elements is checked. */
    ANY
  }

  static final Integer[][] DOMAINS = {
      {1},
      {1, 2, 3, 4, 5},
      {1, 1, 2, 2, 3},
      {1, 1, 1, 2, 3},
      {1, 2, 2, 3, 3, 3},
      {1, 1, 1, 1, 2, 2, 2, 3, 3, 4}
  };

  public static Collection<Object[]> parameters() {
    List<Object[]> parameters = new ArrayList<Object[]>();
    for(Integer[] values : DOMAINS) {
      Domain<Integer> domain = Domain.of(values);
      for(int k = 1; k <= values.length; k++) {
        addAll(parameters, domain, k);
      }
    }
    // unrestricted and restricted repetition.
    Domain<Integer> abc = Domain.of(1, 2, 3);
    for(int k = 1; k <= 4; k++) {
      addAll(parameters, abc.multiplicity(k), k);
      addAll(parameters, abc.multiplicity(2), k);
    }
    // the empty combination and permutation.
    add(parameters, "lex", new LexicographicCombinations<Integer>(0, abc), false, Expected.LEXICOGRAPHIC, true);
    add(parameters, "colex", new ColexicographicCombinations<Integer>(0, abc), false, Expected.COLEXICOGRAPHIC, true);
    add(parameters, "lexPerm", new LexicographicPermutations<Integer>(0, abc), true, Expected.LEXICOGRAPHIC, true);
    add(parameters, "revolvingDoor", new RevolvingDoorCombinations<Integer>(0, abc), false, Expected.REVOLVING_DOOR, true);
    add(parameters, "reflected", new ReflectedPermutations<Integer>(0, abc), true, Expected.REFLECTED, true);
    add(parameters, "myrvoldRuskey", new MyrvoldRuskeyPermutations<Integer>(0, abc), true, Expected.MYRVOLD_RUSKEY, true);
    add(parameters, "sjt", new SteinhausJohnsonTrotterPermutations<Integer>(0, abc), true, Expected.STEINHAUS_JOHNSON_TROTTER, true);
    add(parameters, "twoChange", new TwoChangePermutations<Integer>(0, abc), true, Expected.ANY, true);
    // more elements than the domain holds.
    add(parameters, "lex", new LexicographicCombinations<Integer>(4, abc), false, Expected.LEXICOGRAPHIC, true);
    add(parameters, "colex", new ColexicographicCombinations<Integer>(4, abc), false, Expected.COLEXICOGRAPHIC, true);
    add(parameters, "lexPerm", new LexicographicPermutations<Integer>(4, abc), true, Expected.LEXICOGRAPHIC, true);
    add(parameters, "revolvingDoor", new RevolvingDoorCombinations<Integer>(4, abc), false, Expected.REVOLVING_DOOR, true);
    add(parameters, "reflected", new ReflectedPermutations<Integer>(4, abc), true, Expected.REFLECTED, true);
    add(parameters, "myrvoldRuskey", new MyrvoldRuskeyPermutations<Integer>(4, abc), true, Expected.MYRVOLD_RUSKEY, true);
    add(parameters, "sjt", new SteinhausJohnsonTrotterPermutations<Integer>(4, abc), true, Expected.STEINHAUS_JOHNSON_TROTTER, true);
    add(parameters, "coolLex", new CoolLexCombinations<Integer>(0, abc), false, Expected.ANY, true);
    add(parameters, "coolLex", new CoolLexCombinations<Integer>(4, abc), false, Expected.ANY, true);
    add(parameters, "coolLexPerm", new CoolLexPermutations<Integer>(0, abc), true, Expected.ANY, true);
    add(parameters, "coolLexPerm", new CoolLexPermutations<Integer>(4, abc), true, Expected.ANY, true);
    add(parameters, "twoChange", new TwoChangePermutations<Integer>(4, abc), true, Expected.ANY, true);
    return parameters;
  }

  private static void addAll(List<Object[]> parameters, Domain<Integer> domain, int k) {
    add(parameters, "lex", domain.choose(k).order(CombinationOrder.LEXICOGRAPHIC), false, Expected.LEXICOGRAPHIC, true);
    add(parameters, "colex", domain.choose(k).order(CombinationOrder.COLEXICOGRAPHIC), false, Expected.COLEXICOGRAPHIC, true);
    add(parameters, "lexPerm", domain.arrange(k).order(PermutationOrder.LEXICOGRAPHIC), true, Expected.LEXICOGRAPHIC, true);
    add(parameters, "revolvingDoor", domain.choose(k).order(CombinationOrder.REVOLVING_DOOR), false, Expected.REVOLVING_DOOR, true);
    if(PermutationOrder.REFLECTED.supports(k, domain)) {
      add(parameters, "reflected", domain.arrange(k).order(PermutationOrder.REFLECTED), true, Expected.REFLECTED, true);
    }
    if(PermutationOrder.MYRVOLD_RUSKEY.supports(k, domain)) {
      add(parameters, "myrvoldRuskey", domain.arrange(k).order(PermutationOrder.MYRVOLD_RUSKEY), true, Expected.MYRVOLD_RUSKEY, true);
    }
    if(PermutationOrder.MULTISET_SWAP.supports(k, domain)) {
      add(parameters, "swap", domain.arrange(k).order(PermutationOrder.MULTISET_SWAP), true, Expected.MULTISET_SWAP, true);
    }
    if(PermutationOrder.STEINHAUS_JOHNSON_TROTTER.supports(k, domain)) {
      add(parameters, "sjt", domain.arrange(k).order(PermutationOrder.STEINHAUS_JOHNSON_TROTTER), true, Expected.STEINHAUS_JOHNSON_TROTTER, true);
    }
    // CoolLexTest checks the cool-lex orders themselves.
    if(CombinationOrder.COOL_LEX.supports(k, domain)) {
      add(parameters, "coolLex", domain.choose(k).order(CombinationOrder.COOL_LEX), false, Expected.ANY, true);
    }
    if(PermutationOrder.COOL_LEX.supports(k, domain)) {
      add(parameters, "coolLexPerm", domain.arrange(k).order(PermutationOrder.COOL_LEX), true, Expected.ANY, true);
    }
    add(parameters, "twoChange", domain.arrange(k).order(PermutationOrder.TWO_CHANGE), true, Expected.ANY, true);
  }

  private static void add(List<Object[]> parameters, String name, Combinatoric<Integer> combinatoric, boolean permutation, Expected expected, boolean reversible) {
    String label = String.format("%s k=%d %s", name, combinatoric.k(), combinatoric.domain());
    parameters.add(new Object[]{label, combinatoric, permutation, expected, reversible});
  }

  private final Combinatoric<Integer> combinatoric;
  private final List<List<Integer>> expected;
  private final Expected order;
  private final boolean reversible;
  private final List<List<Integer>> actual;

  public OrderingOracleTest(String label, Combinatoric<Integer> combinatoric, boolean permutation, Expected order, boolean reversible) {
    this.combinatoric = combinatoric;
    this.order = order;
    this.reversible = reversible;
    if(order == Expected.REVOLVING_DOOR) {
      this.expected = GrayCodeOracle.revolvingDoor(combinatoric.domain(), combinatoric.k());
    }
    else if(order == Expected.REFLECTED) {
      this.expected = GrayCodeOracle.reflected(combinatoric.domain(), combinatoric.k());
    }
    else if(order == Expected.MYRVOLD_RUSKEY) {
      this.expected = MyrvoldRuskeyPermutationsTest.oracle(combinatoric.domain(), combinatoric.k());
    }
    else if(order == Expected.MULTISET_SWAP) {
      this.expected = GrayCodeOracle.swap(combinatoric.domain());
    }
    else if(order == Expected.STEINHAUS_JOHNSON_TROTTER) {
      this.expected = SteinhausJohnsonTrotterOracle.order(combinatoric.domain(), combinatoric.k());
    }
    else {
      this.expected = enumerate(combinatoric.domain(), combinatoric.k(), permutation);
    }
    if(order == Expected.COLEXICOGRAPHIC) {
      expected.sort(COLEX);
    }
    this.actual = new ArrayList<List<Integer>>();
    for(Integer[] element : combinatoric) {
      actual.add(Arrays.asList(element));
    }
  }

  @Test
  public void sizeMatchesEnumeration() {
    assertEquals(expected.size(), combinatoric.longSize());
    assertEquals(expected.size(), actual.size());
  }

  @Test
  public void iterationMatchesEnumeration() {
    if(order == Expected.ANY) {
      assertEquals(new HashSet<List<Integer>>(expected), new HashSet<List<Integer>>(actual));
      assertEquals(actual.size(), new HashSet<List<Integer>>(actual).size());
    }
    else {
      assertEquals(expected, actual);
    }
  }

  @Test
  public void getIsTheInverseOfIndexOf() {
    for(int i = 0; i < actual.size(); i++) {
      Integer[] element = combinatoric.unrank((long)i);
      assertEquals(actual.get(i), Arrays.asList(element));
      assertEquals(i, combinatoric.rank(element));
      assertEquals(i, combinatoric.asList().indexOf(element));
      assertEquals(i, combinatoric.asList().indexOf((Object)element));
      assertTrue(combinatoric.contains(element));
    }
  }

  @Test
  public void rangesMatchIteration() {
    int size = actual.size();
    for(int from = 0; from <= size; from++) {
      int to = Math.min(size, from + 3 + from % 5);
      List<List<Integer>> range = new ArrayList<List<Integer>>();
      for(Integer[] element : combinatoric.subList((long)from, (long)to)) {
        range.add(Arrays.asList(element));
      }
      assertEquals(actual.subList(from, to), range);
    }
  }

  @Test
  public void reverseIterationMatches() {
    if(!reversible) {
      return;
    }
    List<List<Integer>> reverse = new ArrayList<List<Integer>>();
    ListIterator<Integer[]> iterator = combinatoric.listIterator(actual.size());
    while(iterator.hasPrevious()) {
      reverse.add(0, Arrays.asList(iterator.previous()));
    }
    assertEquals(actual, reverse);

    // change direction in the middle.
    if(actual.size() > 2) {
      ListIterator<Integer[]> middle = combinatoric.listIterator(actual.size() / 2);
      assertEquals(actual.get(actual.size() / 2), Arrays.asList(middle.next()));
      assertEquals(actual.get(actual.size() / 2), Arrays.asList(middle.previous()));
      assertEquals(actual.get(actual.size() / 2 - 1), Arrays.asList(middle.previous()));
    }
  }

  @Test
  public void nonMembersAreNotFound() {
    int k = combinatoric.k();
    assertFalse(combinatoric.contains(new Integer[k + 1]));
    assertFalse(combinatoric.asList().contains("not an element"));
    assertFalse(combinatoric.contains(null));
    if(k > 0) {
      Integer[] unknown = new Integer[k];
      Arrays.fill(unknown, 99);
      assertFalse(combinatoric.contains(unknown));
      assertEquals(-1, combinatoric.rank(unknown));
      assertEquals(-1, combinatoric.asList().indexOf((Object)unknown));
    }
    // every sequence over the values that is not an element.
    HashSet<List<Integer>> members = new HashSet<List<Integer>>(actual);
    for(List<Integer> candidate : enumerate(combinatoric.domain().multiplicity(Math.max(k, 1)), k, true)) {
      if(!members.contains(candidate)) {
        assertFalse(combinatoric.contains(candidate.toArray(new Integer[k])), candidate.toString());
      }
    }
  }

  @Test
  public void streamsMatchIteration() {
    assertEquals(actual, combinatoric.stream().map(Arrays::asList).collect(Collectors.toList()));
    assertEquals(actual, combinatoric.parallelStream().map(Arrays::asList).collect(Collectors.toList()));
    assertEquals(actual.size(), combinatoric.stream().count());
  }

  @Test
  public void spliteratorSplitsCoverTheRange() {
    // split as far as possible and check that the leaves cover the elements in order.
    List<List<Integer>> leaves = new ArrayList<List<Integer>>();
    collectLeaves(combinatoric.spliterator(), leaves);
    assertEquals(actual, leaves);
  }

  private static void collectLeaves(java.util.Spliterator<Integer[]> spliterator, List<List<Integer>> leaves) {
    long size = spliterator.estimateSize();
    java.util.Spliterator<Integer[]> prefix = spliterator.trySplit();
    if(prefix == null) {
      spliterator.forEachRemaining(e -> leaves.add(Arrays.asList(e)));
      return;
    }
    assertEquals(size, prefix.estimateSize() + spliterator.estimateSize());
    collectLeaves(prefix, leaves);
    collectLeaves(spliterator, leaves);
  }

  /** Orders sequences by their last element, then their next to last, and so on. */
  static final Comparator<List<Integer>> COLEX = (a, b) -> {
    for(int i = a.size() - 1; i >= 0; i--) {
      int c = a.get(i).compareTo(b.get(i));
      if(c != 0) {
        return c;
      }
    }
    return 0;
  };

  /**
   * Enumerates the combinations (non decreasing sequences) or permutations of length k,
   * in lexicographic order.
   */
  static List<List<Integer>> enumerate(Domain<Integer> domain, int k, boolean permutation) {
    List<List<Integer>> result = new ArrayList<List<Integer>>();
    int[] available = domain.multiplicities();
    List<Integer> values = domain.distinct();
    BiFunction<Integer, Integer, Void>[] recurse = new BiFunction[1];
    Integer[] current = new Integer[k];
    recurse[0] = (position, minimum) -> {
      if(position == k) {
        result.add(new ArrayList<Integer>(Arrays.asList(current)));
        return null;
      }
      for(int v = permutation ? 0 : minimum; v < values.size(); v++) {
        if(available[v] == 0) {
          continue;
        }
        available[v]--;
        current[position] = values.get(v);
        recurse[0].apply(position + 1, v);
        available[v]++;
      }
      return null;
    };
    recurse[0].apply(0, 0);
    return result;
  }
}
