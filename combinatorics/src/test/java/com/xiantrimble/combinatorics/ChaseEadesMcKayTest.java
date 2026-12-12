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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.ListIterator;
import java.util.Random;
import java.util.Spliterator;
import java.util.stream.Collectors;

import org.junit.Test;

/**
 * Checks Chase's sequence and the Eades–McKay order against brute force lists built
 * straight from Knuth's recursive definitions, against published listings, and against
 * their defining Gray code properties.
 */
public class ChaseEadesMcKayTest {

  // ---------------------------------------------------------------------------------------
  // Brute force lists of subsets of {0..n-1}, from the definitions in TAOCP 7.2.1.3.  A
  // subset is a sorted list of positions.
  // ---------------------------------------------------------------------------------------

  /** Chase's C(s, t) (hat = false) or Ĉ(s, t) (hat = true), with the largest position first. */
  static List<List<Integer>> chase(int n, int t, boolean hat) {
    List<List<Integer>> result = new ArrayList<List<Integer>>();
    if(t < 0 || t > n) {
      return result;
    }
    if(t == 0 || t == n) {
      result.add(range(0, t));
      return result;
    }
    boolean odd = n % 2 == 1;
    List<List<Integer>> with = withTop(chase(n - 1, t - 1, hat), n - 1);
    List<List<Integer>> without = chase(n - 1, t, odd);
    if(!hat) {
      // C = 1C(s, t-1), 0(Ĉ if s + t is odd, else C)(s-1, t)
      result.addAll(with);
      result.addAll(without);
    }
    else {
      // Ĉ = 0(C if s + t is even, else Ĉ)(s-1, t), 1Ĉ(s, t-1)
      result.addAll(without);
      result.addAll(with);
    }
    return result;
  }

  /** Eades–McKay E(s, t) = 0E(s-1, t), 10E^R(s-1, t-1), 11E(s, t-2). */
  static List<List<Integer>> eadesMcKay(int n, int t) {
    List<List<Integer>> result = new ArrayList<List<Integer>>();
    if(t < 0 || t > n) {
      return result;
    }
    if(t == 0 || t == n) {
      result.add(range(0, t));
      return result;
    }
    result.addAll(eadesMcKay(n - 1, t));
    List<List<Integer>> reversed = eadesMcKay(n - 2, t - 1);
    Collections.reverse(reversed);
    result.addAll(withTop(reversed, n - 1));
    result.addAll(withTop(withTop(eadesMcKay(n - 2, t - 2), n - 2), n - 1));
    return result;
  }

  private static List<Integer> range(int from, int to) {
    List<Integer> result = new ArrayList<Integer>();
    for(int i = from; i < to; i++) {
      result.add(i);
    }
    return result;
  }

  private static List<List<Integer>> withTop(List<List<Integer>> list, int top) {
    List<List<Integer>> result = new ArrayList<List<Integer>>();
    for(List<Integer> subset : list) {
      List<Integer> copy = new ArrayList<Integer>(subset);
      copy.add(top);
      result.add(copy);
    }
    return result;
  }

  /** Maps subsets of {0..n+k-2} to combinations with repetition of {0..n-1}, c[i] = x[i] - i. */
  private static List<List<Integer>> withRepetition(List<List<Integer>> subsets) {
    List<List<Integer>> result = new ArrayList<List<Integer>>();
    for(List<Integer> subset : subsets) {
      List<Integer> combination = new ArrayList<Integer>();
      for(int i = 0; i < subset.size(); i++) {
        combination.add(subset.get(i) - i);
      }
      result.add(combination);
    }
    return result;
  }

  private static Integer[] values(int n) {
    Integer[] values = new Integer[n];
    for(int i = 0; i < n; i++) {
      values[i] = i;
    }
    return values;
  }

  private static List<List<Integer>> list(Combinatoric<Integer> combinatoric) {
    List<List<Integer>> result = new ArrayList<List<Integer>>();
    for(Integer[] element : combinatoric) {
      result.add(Arrays.asList(element));
    }
    return result;
  }

  // ---------------------------------------------------------------------------------------
  // The order, the bijection, ranges, reverse iteration, membership and streams.
  // ---------------------------------------------------------------------------------------

  /** Checks a combinatoric against the list of its elements in order. */
  static void checkAgainst(String label, List<List<Integer>> expected, Combinatoric<Integer> combinatoric) {
    assertEquals(label, expected.size(), combinatoric.longSize());
    List<List<Integer>> actual = list(combinatoric);
    assertEquals(label, expected, actual);
    // rank and unrank are inverse.
    for(int i = 0; i < expected.size(); i++) {
      Integer[] element = combinatoric.get((long)i);
      assertEquals(label, expected.get(i), Arrays.asList(element));
      assertEquals(label, i, combinatoric.longIndexOf(element));
      assertTrue(label, combinatoric.contains(element));
    }
    // ranges.
    int size = expected.size();
    for(int from = 0; from <= size; from += 1 + from % 3) {
      int to = Math.min(size, from + 3 + from % 5);
      assertEquals(label, expected.subList(from, to), list(combinatoric.subList((long)from, (long)to)));
    }
    // backward, and turning around in the middle.
    List<List<Integer>> backward = new ArrayList<List<Integer>>();
    ListIterator<Integer[]> iterator = combinatoric.listIterator(size);
    while(iterator.hasPrevious()) {
      backward.add(0, Arrays.asList(iterator.previous()));
    }
    assertEquals(label, expected, backward);
    if(size > 2) {
      ListIterator<Integer[]> middle = combinatoric.listIterator(size / 2);
      assertEquals(label, expected.get(size / 2), Arrays.asList(middle.next()));
      assertEquals(label, expected.get(size / 2), Arrays.asList(middle.previous()));
      assertEquals(label, expected.get(size / 2 - 1), Arrays.asList(middle.previous()));
    }
    // streams and splits.
    assertEquals(label, expected, combinatoric.stream().map(Arrays::asList).collect(Collectors.toList()));
    assertEquals(label, expected, combinatoric.parallelStream().map(Arrays::asList).collect(Collectors.toList()));
    List<List<Integer>> leaves = new ArrayList<List<Integer>>();
    collectLeaves(combinatoric.spliterator(), leaves);
    assertEquals(label, expected, leaves);
    // every sequence over the values that is not an element, when there are few.
    int k = combinatoric.getK();
    if(Math.pow(combinatoric.getDomain().distinctSize(), k) <= 50000) {
      HashSet<List<Integer>> members = new HashSet<List<Integer>>(expected);
      for(List<Integer> candidate : OrderingOracleTest.enumerate(combinatoric.getDomain().withMultiplicity(Math.max(k, 1)), k, true)) {
        if(!members.contains(candidate)) {
          assertEquals(label + " " + candidate, -1, combinatoric.longIndexOf(candidate.toArray(new Integer[k])));
        }
      }
    }
    assertFalse(combinatoric.contains(new Integer[k + 1]));
  }

  private static void collectLeaves(Spliterator<Integer[]> spliterator, List<List<Integer>> leaves) {
    Spliterator<Integer[]> prefix = spliterator.trySplit();
    if(prefix == null) {
      spliterator.forEachRemaining(e -> leaves.add(Arrays.asList(e)));
      return;
    }
    collectLeaves(prefix, leaves);
    collectLeaves(spliterator, leaves);
  }

  @Test
  public void setsMatchTheRecursiveDefinitions() {
    for(int n = 0; n <= 8; n++) {
      Domain<Integer> domain = Domain.of(values(n));
      for(int k = 0; k <= n + 1; k++) {
        checkAgainst("chase n=" + n + " k=" + k, chase(n, k, false), new ChaseCombinations<Integer>(k, domain));
        checkAgainst("eadesMcKay n=" + n + " k=" + k, eadesMcKay(n, k), new EadesMcKayCombinations<Integer>(k, domain));
      }
    }
  }

  @Test
  public void unrestrictedRepetitionMatchesTheRecursiveDefinitions() {
    for(int n = 1; n <= 5; n++) {
      for(int k = 0; k <= 5; k++) {
        // exactly k copies, and more than k copies, of every value.
        for(int copies : new int[]{Math.max(k, 1), k + 2}) {
          Domain<Integer> domain = Domain.of(values(n)).withMultiplicity(copies);
          int positions = k == 0 ? n : n + k - 1;
          String label = " n=" + n + " k=" + k + " copies=" + copies;
          checkAgainst("chase" + label, withRepetition(chase(positions, k, false)), new ChaseCombinations<Integer>(k, domain));
          checkAgainst("eadesMcKay" + label, withRepetition(eadesMcKay(positions, k)), new EadesMcKayCombinations<Integer>(k, domain));
        }
      }
    }
  }

  @Test
  public void factoryCreatesTheOrders() {
    Domain<Integer> domain = Domain.of(values(6));
    assertEquals(chase(6, 3, false), list(CombinatoricFactory.createCombinations(CombinationOrder.CHASE, 3, domain)));
    assertEquals(eadesMcKay(6, 3), list(CombinatoricFactory.createCombinations(CombinationOrder.EADES_MCKAY, 3, values(6))));
    // the examples in the README.
    assertEquals("[[1, 2], [1, 3], [2, 3], [2, 4], [1, 4], [3, 4]]",
        list(CombinatoricFactory.createCombinations(CombinationOrder.EADES_MCKAY, 2, 1, 2, 3, 4)).toString());
    assertEquals("[[3, 4], [1, 4], [2, 4], [2, 3], [1, 3], [1, 2]]",
        list(CombinatoricFactory.createCombinations(CombinationOrder.CHASE, 2, 1, 2, 3, 4)).toString());
  }

  // ---------------------------------------------------------------------------------------
  // Published listings.
  // ---------------------------------------------------------------------------------------

  /**
   * The 3-combinations of {0..6} in Chase's sequence, as listed by Jörg Arndt's FXT library
   * (demo/comb/combination-chase-out.txt), which implements Algorithm C of TAOCP 7.2.1.3.
   */
  private static final int[][] CHASE_7_3 = {
      {4, 5, 6}, {2, 5, 6}, {0, 5, 6}, {1, 5, 6}, {3, 5, 6}, {3, 4, 6}, {2, 4, 6},
      {0, 4, 6}, {1, 4, 6}, {1, 2, 6}, {0, 2, 6}, {0, 1, 6}, {0, 3, 6}, {1, 3, 6},
      {2, 3, 6}, {2, 3, 4}, {0, 3, 4}, {1, 3, 4}, {1, 2, 4}, {0, 2, 4}, {0, 1, 4},
      {0, 1, 2}, {0, 1, 3}, {0, 2, 3}, {1, 2, 3}, {1, 2, 5}, {0, 2, 5}, {0, 1, 5},
      {0, 3, 5}, {1, 3, 5}, {2, 3, 5}, {2, 4, 5}, {0, 4, 5}, {1, 4, 5}, {3, 4, 5}};

  /**
   * The 3-combinations of {0..6} in Eades–McKay order, as listed by the FXT library
   * (demo/comb/combination-emk-rec-out.txt).  The FXT listing runs from the largest values
   * to the smallest, so it is the reverse of {@link EadesMcKayCombinations}.
   */
  private static final int[][] EADES_MCKAY_7_3_REVERSED = {
      {4, 5, 6}, {3, 5, 6}, {2, 5, 6}, {1, 5, 6}, {0, 5, 6}, {0, 1, 6}, {0, 2, 6},
      {1, 2, 6}, {1, 3, 6}, {0, 3, 6}, {2, 3, 6}, {2, 4, 6}, {1, 4, 6}, {0, 4, 6},
      {3, 4, 6}, {3, 4, 5}, {2, 4, 5}, {1, 4, 5}, {0, 4, 5}, {0, 1, 5}, {0, 2, 5},
      {1, 2, 5}, {1, 3, 5}, {0, 3, 5}, {2, 3, 5}, {2, 3, 4}, {1, 3, 4}, {0, 3, 4},
      {0, 1, 4}, {0, 2, 4}, {1, 2, 4}, {1, 2, 3}, {0, 2, 3}, {0, 1, 3}, {0, 1, 2}};

  private static List<List<Integer>> table(int[][] rows) {
    List<List<Integer>> result = new ArrayList<List<Integer>>();
    for(int[] row : rows) {
      result.add(Arrays.stream(row).boxed().collect(Collectors.toList()));
    }
    return result;
  }

  @Test
  public void chaseMatchesThePublishedListing() {
    assertEquals(table(CHASE_7_3), list(new ChaseCombinations<Integer>(3, values(7))));
  }

  @Test
  public void eadesMcKayMatchesThePublishedListing() {
    List<List<Integer>> expected = table(EADES_MCKAY_7_3_REVERSED);
    Collections.reverse(expected);
    assertEquals(expected, list(new EadesMcKayCombinations<Integer>(3, values(7))));
  }

  // ---------------------------------------------------------------------------------------
  // The defining Gray code properties.
  // ---------------------------------------------------------------------------------------

  /** The slots of two sorted combinations of the same length that differ. */
  private static List<Integer> changedSlots(List<Integer> a, List<Integer> b) {
    List<Integer> changed = new ArrayList<Integer>();
    for(int i = 0; i < a.size(); i++) {
      if(!a.get(i).equals(b.get(i))) {
        changed.add(i);
      }
    }
    return changed;
  }

  @Test
  public void eadesMcKayTransitionsAreHomogeneous() {
    for(int n = 1; n <= 11; n++) {
      for(int k = 1; k < n; k++) {
        List<List<Integer>> elements = list(new EadesMcKayCombinations<Integer>(k, values(n)));
        for(int i = 1; i < elements.size(); i++) {
          // one element is exchanged for another, and no element lies between them.
          HashSet<Integer> removed = new HashSet<Integer>(elements.get(i - 1));
          removed.removeAll(elements.get(i));
          HashSet<Integer> added = new HashSet<Integer>(elements.get(i));
          added.removeAll(elements.get(i - 1));
          String label = "n=" + n + " k=" + k + " at " + i;
          assertEquals(label, 1, removed.size());
          assertEquals(label, 1, added.size());
          int low = Math.min(removed.iterator().next(), added.iterator().next());
          int high = Math.max(removed.iterator().next(), added.iterator().next());
          for(int v : elements.get(i)) {
            assertFalse(label, low < v && v < high);
          }
        }
      }
    }
  }

  @Test
  public void chaseTransitionsAreNearPerfect() {
    for(int n = 1; n <= 11; n++) {
      for(int k = 1; k < n; k++) {
        List<List<Integer>> elements = list(new ChaseCombinations<Integer>(k, values(n)));
        for(int i = 1; i < elements.size(); i++) {
          // one element moves by one, or by two over a value that is not in the combination.
          String label = "n=" + n + " k=" + k + " at " + i;
          List<Integer> a = elements.get(i - 1);
          List<Integer> b = elements.get(i);
          List<Integer> changed = changedSlots(a, b);
          assertEquals(label, 1, changed.size());
          int from = a.get(changed.get(0));
          int to = b.get(changed.get(0));
          int distance = Math.abs(from - to);
          assertTrue(label, distance == 1 || distance == 2);
          if(distance == 2) {
            assertFalse(label, a.contains((from + to) / 2));
          }
        }
      }
    }
  }

  @Test
  public void repetitionChangesOneElementWithoutPassingAnother() {
    for(int n = 1; n <= 5; n++) {
      for(int k = 1; k <= 6; k++) {
        Domain<Integer> domain = Domain.of(values(n)).withMultiplicity(k);
        List<List<Integer>> chase = list(new ChaseCombinations<Integer>(k, domain));
        List<List<Integer>> eadesMcKay = list(new EadesMcKayCombinations<Integer>(k, domain));
        for(int i = 1; i < chase.size(); i++) {
          String label = "n=" + n + " k=" + k + " at " + i;
          List<Integer> changed = changedSlots(chase.get(i - 1), chase.get(i));
          assertEquals(label, 1, changed.size());
          int distance = Math.abs(chase.get(i - 1).get(changed.get(0)) - chase.get(i).get(changed.get(0)));
          assertTrue(label, distance == 1 || distance == 2);
          assertEquals(label, 1, changedSlots(eadesMcKay.get(i - 1), eadesMcKay.get(i)).size());
        }
      }
    }
  }

  // ---------------------------------------------------------------------------------------
  // Unsupported domains, and ranks of collections too large to enumerate.
  // ---------------------------------------------------------------------------------------

  @Test
  public void restrictedRepetitionIsRejected() {
    Domain<Integer> restricted = Domain.of(1, 1, 2, 2, 3, 3);
    assertTrue(ChaseCombinations.supports(1, restricted));
    assertTrue(EadesMcKayCombinations.supports(2, restricted));
    assertFalse(ChaseCombinations.supports(3, restricted));
    assertFalse(EadesMcKayCombinations.supports(3, restricted));
    assertFalse(ChaseCombinations.supports(2, Domain.of(1, 2, 2)));
    assertTrue(EadesMcKayCombinations.supports(3, Domain.of(1, 2, 3)));
    assertTrue(EadesMcKayCombinations.supports(3, Domain.of(1, 2, 3).withMultiplicity(4)));
    for(CombinationOrder order : new CombinationOrder[]{CombinationOrder.CHASE, CombinationOrder.EADES_MCKAY}) {
      try {
        CombinatoricFactory.createCombinations(order, 3, restricted);
        fail("expected UnsupportedOperationException for " + order);
      }
      catch (UnsupportedOperationException expected) {
        // restricted repetition has no Chase or Eades–McKay order here.
      }
    }
  }

  /** Ranks and steps agree with unranking at random ranks of large collections. */
  private static void checkLargeRanks(Combinatoric<Integer> combinatoric, long seed) {
    Random random = new Random(seed);
    long size = combinatoric.longSize();
    for(int sample = 0; sample < 200; sample++) {
      long rank = Math.floorMod(random.nextLong(), size);
      Integer[] element = combinatoric.get(rank);
      assertEquals(rank, combinatoric.longIndexOf(element));
      ListIterator<Integer[]> iterator = combinatoric.subList(rank, Math.min(size, rank + 3)).listIterator();
      for(long r = rank; iterator.hasNext(); r++) {
        assertEquals(Arrays.toString(combinatoric.get(r)), Arrays.toString(iterator.next()));
      }
      while(iterator.hasPrevious()) {
        int index = iterator.previousIndex();
        assertEquals(Arrays.toString(combinatoric.get(rank + index)), Arrays.toString(iterator.previous()));
      }
    }
  }

  @Test
  public void largeRanks() {
    Domain<Integer> repetition = Domain.of(values(10)).withMultiplicity(20);
    checkLargeRanks(new ChaseCombinations<Integer>(17, values(40)), 1);
    checkLargeRanks(new EadesMcKayCombinations<Integer>(17, values(40)), 2);
    checkLargeRanks(new ChaseCombinations<Integer>(20, repetition), 3);
    checkLargeRanks(new EadesMcKayCombinations<Integer>(20, repetition), 4);
    checkLargeRanks(new ChaseCombinations<Integer>(25, values(50)), 5);
    checkLargeRanks(new EadesMcKayCombinations<Integer>(25, values(50)), 6);
  }
}
