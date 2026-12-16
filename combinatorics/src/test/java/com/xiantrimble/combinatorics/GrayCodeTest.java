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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.ListIterator;
import java.util.Random;

import org.junit.jupiter.api.Test;

/**
 * Checks the minimal change property of the Gray code orders, and their ranking on domains
 * too large to enumerate.
 */
public class GrayCodeTest {

  /** Every repetition vector over up to {@code n} values, with repetitions up to {@code max}. */
  private static List<int[]> repetitions(int n, int max) {
    List<int[]> result = new ArrayList<int[]>();
    for(int size = 1; size <= n; size++) {
      int[] m = new int[size];
      Arrays.fill(m, 1);
      while(true) {
        result.add(m.clone());
        int i = 0;
        while(i < size && m[i] == max) {
          m[i++] = 1;
        }
        if(i == size) {
          break;
        }
        m[i]++;
      }
    }
    return result;
  }

  private static Domain<Integer> domain(int[] m) {
    List<Integer> elements = new ArrayList<Integer>();
    for(int v = 0; v < m.length; v++) {
      for(int c = 0; c < m[v]; c++) {
        elements.add(v);
      }
    }
    return Domain.of(elements.toArray(new Integer[0]));
  }

  private static List<Integer[]> list(Combinatoric<Integer> combinatoric) {
    List<Integer[]> result = new ArrayList<Integer[]>();
    for(Integer[] element : combinatoric) {
      result.add(element);
    }
    return result;
  }

  /** True if b is a with one element exchanged for another. */
  private static boolean oneExchange(Integer[] a, Integer[] b, int distinct) {
    int[] difference = new int[distinct];
    for(Integer v : a) {
      difference[v]--;
    }
    for(Integer v : b) {
      difference[v]++;
    }
    int added = 0;
    int removed = 0;
    for(int d : difference) {
      if(d == 1) {
        added++;
      }
      else if(d == -1) {
        removed++;
      }
      else if(d != 0) {
        return false;
      }
    }
    return added == 1 && removed == 1;
  }

  @Test
  public void revolvingDoorExchangesOneElement() {
    for(int[] m : repetitions(5, 3)) {
      Domain<Integer> domain = domain(m);
      int total = Arrays.stream(m).sum();
      for(int k = 0; k <= total; k++) {
        Combinatoric<Integer> combinations = new RevolvingDoorCombinations<Integer>(k, domain);
        List<Integer[]> elements = list(combinations);
        assertEquals(combinations.longSize(), elements.size());
        for(int i = 1; i < elements.size(); i++) {
          assertTrue(oneExchange(elements.get(i - 1), elements.get(i), m.length), Arrays.toString(m) + " k=" + k + " at " + i);
        }
      }
    }
  }

  @Test
  public void revolvingDoorMatchesTheRecursiveDefinition() {
    for(int[] m : repetitions(4, 4)) {
      Domain<Integer> domain = domain(m);
      int total = Arrays.stream(m).sum();
      for(int k = 0; k <= total; k++) {
        List<List<Integer>> expected = GrayCodeOracle.revolvingDoor(domain, k);
        Combinatoric<Integer> combinations = new RevolvingDoorCombinations<Integer>(k, domain);
        List<List<Integer>> actual = new ArrayList<List<Integer>>();
        for(Integer[] element : combinations) {
          actual.add(Arrays.asList(element));
        }
        assertEquals(expected, actual, Arrays.toString(m) + " k=" + k);
      }
    }
  }

  @Test
  public void revolvingDoorOnASetIsKnuthsRevolvingDoor() {
    // TAOCP 7.2.1.3, the revolving door order of the 3-combinations of {0, 1, 2, 3, 4}.
    int[][] expected = {
        {0, 1, 2}, {0, 2, 3}, {1, 2, 3}, {0, 1, 3}, {0, 3, 4},
        {1, 3, 4}, {2, 3, 4}, {0, 2, 4}, {1, 2, 4}, {0, 1, 4}};
    Combinatoric<Integer> combinations = new RevolvingDoorCombinations<Integer>(3, Domain.of(0, 1, 2, 3, 4));
    List<Integer[]> actual = list(combinations);
    assertEquals(expected.length, actual.size());
    for(int i = 0; i < expected.length; i++) {
      assertEquals(Arrays.toString(expected[i]), Arrays.toString(actual.get(i)));
    }
  }

  /** True if b is a with one position changed, or with the elements of two positions swapped. */
  private static boolean oneChangeOrSwap(Integer[] a, Integer[] b) {
    int first = -1;
    int second = -1;
    for(int i = 0; i < a.length; i++) {
      if(!a[i].equals(b[i])) {
        if(first < 0) {
          first = i;
        }
        else if(second < 0) {
          second = i;
        }
        else {
          return false;
        }
      }
    }
    if(first < 0) {
      return false;
    }
    return second < 0 || (a[first].equals(b[second]) && a[second].equals(b[first]));
  }

  @Test
  public void reflectedPermutationsOfASetChangeOneElementOrSwap() {
    for(int n = 1; n <= 6; n++) {
      Integer[] values = new Integer[n];
      for(int i = 0; i < n; i++) {
        values[i] = i;
      }
      for(int k = 0; k <= n; k++) {
        List<Integer[]> elements = list(Domain.of(values).arrange(k).order(PermutationOrder.REFLECTED));
        for(int i = 1; i < elements.size(); i++) {
          assertTrue(oneChangeOrSwap(elements.get(i - 1), elements.get(i)), "n=" + n + " k=" + k + " at " + i);
        }
      }
    }
  }

  @Test
  public void reflectedSequencesChangeOnePositionByOne() {
    for(int n = 1; n <= 5; n++) {
      Integer[] values = new Integer[n];
      for(int i = 0; i < n; i++) {
        values[i] = i;
      }
      for(int k = 0; k <= 5; k++) {
        Domain<Integer> domain = Domain.of(values).multiplicity(Math.max(k, 1));
        List<Integer[]> elements = list(new ReflectedPermutations<Integer>(k, domain));
        assertEquals(Math.round(Math.pow(n, k)), elements.size());
        for(int i = 1; i < elements.size(); i++) {
          Integer[] a = elements.get(i - 1);
          Integer[] b = elements.get(i);
          int changed = 0;
          for(int p = 0; p < k; p++) {
            if(!a[p].equals(b[p])) {
              changed++;
              assertEquals(1, Math.abs(a[p] - b[p]));
            }
          }
          assertEquals(1, changed);
        }
      }
    }
  }

  @Test
  public void reflectedMatchesTheRecursiveDefinition() {
    for(int[] m : repetitions(4, 3)) {
      Domain<Integer> domain = domain(m);
      int total = Arrays.stream(m).sum();
      for(int k = 0; k <= Math.min(total, 6); k++) {
        if(!PermutationOrder.REFLECTED.supports(k, domain)) {
          continue;
        }
        List<List<Integer>> expected = GrayCodeOracle.reflected(domain, k);
        List<List<Integer>> actual = new ArrayList<List<Integer>>();
        for(Integer[] element : new ReflectedPermutations<Integer>(k, domain)) {
          actual.add(Arrays.asList(element));
        }
        assertEquals(expected, actual, Arrays.toString(m) + " k=" + k);
      }
    }
  }

  @Test
  public void reflectedRejectsRestrictedRepetition() {
    // 2 copies of each value, so a value can repeat more than once but fewer than 3 times.
    Domain<Integer> domain = Domain.of(1, 1, 2, 2, 3, 3);
    assertTrue(PermutationOrder.REFLECTED.supports(2, domain));
    assertFalse(PermutationOrder.REFLECTED.supports(3, domain));
    assertFalse(PermutationOrder.REFLECTED.supports(2, Domain.of(1, 2, 2)));
    assertTrue(PermutationOrder.REFLECTED.supports(3, Domain.of(1, 2, 3)));
    assertTrue(PermutationOrder.REFLECTED.supports(3, Domain.of(1, 2, 3).multiplicity(3)));
    try {
      domain.arrange(3).order(PermutationOrder.REFLECTED);
      fail("expected IllegalArgumentException");
    }
    catch (IllegalArgumentException expected) {
      // restricted repetition has no reflected Gray code yet.
    }
  }

  /** Ranks and steps agree with unranking at random ranks of large collections. */
  private static void checkLargeRanks(Combinatoric<Integer> combinatoric, long seed) {
    Random random = new Random(seed);
    long size = combinatoric.longSize();
    for(int sample = 0; sample < 200; sample++) {
      long rank = Math.floorMod(random.nextLong(), size);
      Integer[] element = combinatoric.unrank(rank);
      assertEquals(rank, combinatoric.rank(element));
      ListIterator<Integer[]> iterator = combinatoric.subList(rank, Math.min(size, rank + 3)).listIterator();
      for(long r = rank; iterator.hasNext(); r++) {
        assertEquals(Arrays.toString(combinatoric.unrank(r)), Arrays.toString(iterator.next()));
      }
      while(iterator.hasPrevious()) {
        int index = iterator.previousIndex();
        assertEquals(Arrays.toString(combinatoric.unrank(rank + index)), Arrays.toString(iterator.previous()));
      }
    }
  }

  @Test
  public void largeRevolvingDoorRanks() {
    Integer[] values = new Integer[40];
    for(int i = 0; i < values.length; i++) {
      values[i] = i % 13;
    }
    checkLargeRanks(Domain.of(values).choose(17).order(CombinationOrder.REVOLVING_DOOR), 1);
    checkLargeRanks(new RevolvingDoorCombinations<Integer>(20, Domain.of(0, 1, 2, 3, 4, 5, 6, 7, 8, 9).multiplicity(20)), 2);
  }

  @Test
  public void largeReflectedRanks() {
    Integer[] values = new Integer[30];
    for(int i = 0; i < values.length; i++) {
      values[i] = i;
    }
    checkLargeRanks(Domain.of(values).arrange(9).order(PermutationOrder.REFLECTED), 3);
    checkLargeRanks(new ReflectedPermutations<Integer>(15, Domain.of(0, 1, 2, 3, 4, 5, 6, 7, 8, 9).multiplicity(15)), 4);
  }

  @Test
  public void reflectedWithMoreThan64ValuesMatchesTheRecursiveDefinition() {
    Integer[] values = new Integer[70];
    for(int i = 0; i < values.length; i++) {
      values[i] = i;
    }
    for(int k = 1; k <= 3; k++) {
      // a set, and unrestricted repetition.
      Domain<Integer> domain = k == 3 ? Domain.of(values).multiplicity(3) : Domain.of(values);
      Combinatoric<Integer> permutations = new ReflectedPermutations<Integer>(k, domain);
      List<List<Integer>> expected = GrayCodeOracle.reflected(domain, k);
      List<List<Integer>> forward = new ArrayList<List<Integer>>();
      for(Integer[] element : permutations) {
        forward.add(Arrays.asList(element));
      }
      assertEquals(expected, forward);
      List<List<Integer>> backward = new ArrayList<List<Integer>>();
      ListIterator<Integer[]> iterator = permutations.listIterator(expected.size());
      while(iterator.hasPrevious()) {
        backward.add(0, Arrays.asList(iterator.previous()));
      }
      assertEquals(expected, backward);
    }
  }

  /** True if b is a with the elements of two positions swapped. */
  private static boolean oneSwap(Integer[] a, Integer[] b) {
    int first = -1;
    int second = -1;
    for(int i = 0; i < a.length; i++) {
      if(!a[i].equals(b[i])) {
        if(first < 0) {
          first = i;
        }
        else if(second < 0) {
          second = i;
        }
        else {
          return false;
        }
      }
    }
    return second >= 0 && a[first].equals(b[second]) && a[second].equals(b[first]);
  }

  @Test
  public void swapPermutationsSwapTwoPositions() {
    for(int[] m : repetitions(4, 3)) {
      int total = Arrays.stream(m).sum();
      if(total > 9) {
        continue;
      }
      Domain<Integer> domain = domain(m);
      Combinatoric<Integer> permutations = new MultisetSwapPermutations<Integer>(total, domain);
      List<Integer[]> elements = list(permutations);
      assertEquals(Counts.p(total, m), permutations.longSize());
      assertEquals(permutations.longSize(), elements.size());
      List<List<Integer>> distinct = new ArrayList<List<Integer>>();
      for(Integer[] element : elements) {
        distinct.add(Arrays.asList(element));
      }
      assertEquals(elements.size(), new java.util.HashSet<List<Integer>>(distinct).size());
      for(int i = 0; i < elements.size(); i++) {
        assertEquals(i, permutations.rank(elements.get(i)));
        if(i > 0) {
          assertTrue(oneSwap(elements.get(i - 1), elements.get(i)), Arrays.toString(m) + " at " + i);
        }
      }
    }
  }

  @Test
  public void swapMatchesTheRecursiveDefinition() {
    for(int[] m : repetitions(4, 3)) {
      int total = Arrays.stream(m).sum();
      if(total > 8) {
        continue;
      }
      Domain<Integer> domain = domain(m);
      List<List<Integer>> expected = GrayCodeOracle.swap(domain);
      Combinatoric<Integer> permutations = domain.arrange(total).order(PermutationOrder.MULTISET_SWAP);
      List<List<Integer>> forward = new ArrayList<List<Integer>>();
      for(Integer[] element : permutations) {
        forward.add(Arrays.asList(element));
      }
      assertEquals(expected, forward, Arrays.toString(m));
      List<List<Integer>> backward = new ArrayList<List<Integer>>();
      ListIterator<Integer[]> iterator = permutations.listIterator(expected.size());
      while(iterator.hasPrevious()) {
        backward.add(0, Arrays.asList(iterator.previous()));
      }
      assertEquals(expected, backward, Arrays.toString(m));
    }
  }

  @Test
  public void swapOrderStartsInDomainOrder() {
    // the Eades-McKay order of the positions of 1, then the positions of 2.
    Combinatoric<Integer> permutations = new MultisetSwapPermutations<Integer>(4, Domain.of(1, 1, 2, 3));
    assertEquals("[1, 1, 2, 3]", Arrays.toString(permutations.unrank(0L)));
    assertEquals(12, permutations.longSize());
  }

  @Test
  public void swapRejectsShorterLengths() {
    Domain<Integer> domain = Domain.of(1, 1, 2, 2, 3, 3);
    assertTrue(PermutationOrder.MULTISET_SWAP.supports(6, domain));
    assertFalse(PermutationOrder.MULTISET_SWAP.supports(5, domain));
    // a longer length is trivial: there are no permutations.
    assertTrue(PermutationOrder.MULTISET_SWAP.supports(7, domain));
    try {
      domain.arrange(5).order(PermutationOrder.MULTISET_SWAP);
      fail("expected IllegalArgumentException");
    }
    catch (IllegalArgumentException expected) {
      // no rankable swap order is known for shorter lengths.
    }
  }

  @Test
  public void largeSwapRanks() {
    checkLargeRanks(new MultisetSwapPermutations<Integer>(20, Domain.of(0, 1, 2, 3, 4, 5, 6, 7, 8, 9).multiplicity(2)), 5);
    checkLargeRanks(new MultisetSwapPermutations<Integer>(15, Domain.of(1, 2, 2, 3, 3, 3, 4, 4, 4, 4, 5, 5, 5, 5, 5)), 6);
    Integer[] values = new Integer[20];
    for(int i = 0; i < values.length; i++) {
      values[i] = i;
    }
    checkLargeRanks(Domain.of(values).arrange(20).order(PermutationOrder.MULTISET_SWAP), 7);
    // one value with many copies.
    Integer[] skewed = new Integer[5003];
    Arrays.fill(skewed, 0);
    skewed[5000] = 1;
    skewed[5001] = 2;
    skewed[5002] = 3;
    checkLargeRanks(Domain.of(skewed).arrange(skewed.length).order(PermutationOrder.MULTISET_SWAP), 8);
  }

  @Test
  public void swapRejectsLongSizePastLongMaxValue() {
    assertThrows(ArithmeticException.class, () -> new MultisetSwapPermutations<Integer>(28, Domain.of(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13).multiplicity(2)).longSize());
  }

  /**
   * The fewest changes, each replacing one element or swapping two positions, that turn
   * {@code a} into {@code b}, or 3 for more than two.
   */
  static int changes(Integer[] a, Integer[] b) {
    int[] differ = new int[4];
    int count = 0;
    for(int i = 0; i < a.length; i++) {
      if(!a[i].equals(b[i])) {
        if(count == 4) {
          return 3;
        }
        differ[count++] = i;
      }
    }
    switch (count) {
      case 0:
      case 1:
        return count;
      case 2:
        return swaps(a, b, differ[0], differ[1]) ? 1 : 2;
      case 3:
        int i = differ[0];
        int j = differ[1];
        int l = differ[2];
        // a swap and a replacement, or a cycle of three, which is two swaps.
        if(swaps(a, b, i, j) || swaps(a, b, i, l) || swaps(a, b, j, l)) {
          return 2;
        }
        if(a[i].equals(b[j]) && a[j].equals(b[l]) && a[l].equals(b[i]) || a[i].equals(b[l]) && a[l].equals(b[j]) && a[j].equals(b[i])) {
          return 2;
        }
        return 3;
      default:
        // two disjoint swaps.
        int[][] pairings = {{0, 1, 2, 3}, {0, 2, 1, 3}, {0, 3, 1, 2}};
        for(int[] p : pairings) {
          if(swaps(a, b, differ[p[0]], differ[p[1]]) && swaps(a, b, differ[p[2]], differ[p[3]])) {
            return 2;
          }
        }
        return 3;
    }
  }

  /** True if swapping positions i and j of a gives b at those positions. */
  private static boolean swaps(Integer[] a, Integer[] b, int i, int j) {
    return a[i].equals(b[j]) && a[j].equals(b[i]);
  }

  @Test
  public void changesCountsReplacementsAndSwaps() {
    assertEquals(0, changes(new Integer[]{1, 2, 3}, new Integer[]{1, 2, 3}));
    assertEquals(1, changes(new Integer[]{1, 2, 3}, new Integer[]{1, 2, 4}));
    assertEquals(1, changes(new Integer[]{1, 2, 3}, new Integer[]{3, 2, 1}));
    assertEquals(2, changes(new Integer[]{1, 2, 3}, new Integer[]{1, 4, 4}));
    assertEquals(2, changes(new Integer[]{1, 2, 3}, new Integer[]{2, 3, 1}));
    assertEquals(2, changes(new Integer[]{1, 2, 3}, new Integer[]{2, 1, 4}));
    assertEquals(3, changes(new Integer[]{1, 2, 3}, new Integer[]{4, 4, 4}));
    assertEquals(2, changes(new Integer[]{1, 2, 3, 4}, new Integer[]{2, 1, 4, 3}));
    assertEquals(3, changes(new Integer[]{1, 2, 3, 4}, new Integer[]{2, 3, 4, 1}));
  }

  /**
   * Every permutation once, ranks that round trip, and at most two changes per step, for
   * every length of every domain with up to 4 unique values, each repeated up to 3 times,
   * and at most 9 elements.  The counts of two-change steps pin the order.
   */
  @Test
  public void twoChangeListsEveryPermutationWithAtMostTwoChanges() {
    int cases = 0;
    long steps = 0;
    long twoChangeSteps = 0;
    for(int[] m : repetitions(4, 3)) {
      int total = Arrays.stream(m).sum();
      if(total > 9) {
        continue;
      }
      Domain<Integer> domain = domain(m);
      for(int k = 0; k <= total; k++) {
        String label = Arrays.toString(m) + " k=" + k;
        Combinatoric<Integer> permutations = new TwoChangePermutations<Integer>(k, domain);
        List<Integer[]> elements = list(permutations);
        assertEquals(Counts.p(k, m), permutations.longSize(), label);
        assertEquals(permutations.longSize(), elements.size(), label);
        java.util.Set<List<Integer>> actual = new java.util.HashSet<List<Integer>>();
        for(Integer[] element : elements) {
          actual.add(Arrays.asList(element));
        }
        assertEquals(new java.util.HashSet<List<Integer>>(CombinatoricContract.enumerate(domain, k, true)), actual, label);
        assertEquals(elements.size(), actual.size(), label);
        for(int i = 0; i < elements.size(); i++) {
          assertEquals(i, permutations.rank(elements.get(i)), label);
          if(i > 0) {
            int changes = changes(elements.get(i - 1), elements.get(i));
            assertTrue(changes >= 1 && changes <= 2, label + " at " + i);
            if(changes == 2) {
              assertTrue(k < total, label + ": two changes at full length");
              twoChangeSteps++;
            }
            steps++;
          }
        }
        cases++;
      }
    }
    assertEquals(801, cases);
    assertEquals(403794, steps);
    assertEquals(543, twoChangeSteps);
  }

  @Test
  public void twoChangeIteratesBothWays() {
    for(int[] m : repetitions(3, 3)) {
      int total = Arrays.stream(m).sum();
      Domain<Integer> domain = domain(m);
      for(int k = 0; k <= total; k++) {
        Combinatoric<Integer> permutations = domain.arrange(k).order(PermutationOrder.TWO_CHANGE);
        List<String> forward = new ArrayList<String>();
        for(long i = 0; i < permutations.longSize(); i++) {
          forward.add(Arrays.toString(permutations.unrank(i)));
        }
        List<String> iterated = new ArrayList<String>();
        for(Integer[] element : permutations) {
          iterated.add(Arrays.toString(element));
        }
        assertEquals(forward, iterated);
        List<String> backward = new ArrayList<String>();
        ListIterator<Integer[]> iterator = permutations.listIterator(forward.size());
        while(iterator.hasPrevious()) {
          backward.add(0, Arrays.toString(iterator.previous()));
        }
        assertEquals(forward, backward);
      }
    }
  }

  private static String digits(Combinatoric<Integer> combinatoric) {
    StringBuilder result = new StringBuilder();
    for(Integer[] element : combinatoric) {
      if(result.length() > 0) {
        result.append(' ');
      }
      for(Integer value : element) {
        result.append(value);
      }
    }
    return result.toString();
  }

  @Test
  public void twoChangeOrderOfSmallDomains() {
    // 02 -> 20 and 12 -> 21 swap two positions, and the other steps replace one element.
    assertEquals("01 02 20 10 12 21 22", digits(new TwoChangePermutations<Integer>(2, domain(new int[]{1, 1, 2}))));
    // the smallest domain with a two-change step: 01 -> 12 replaces both elements.
    assertEquals("00 10 20 02 01 12 21", digits(new TwoChangePermutations<Integer>(2, domain(new int[]{2, 1, 1}))));
    assertEquals(
        "0011 0021 0201 0101 0110 0210 2010 1010 1001 2001 1002 1020 0120 0102 0012 0022 0202 0220 2020 2002 2200 1200 2100 1100 1120 1210 2110 "
            + "2210 2120 1220 1202 1022 0122 0212 2012 2102 2201 2021 0221 0211 2011 2101 1201 1021 0121 0112 1012 1102 1122 1212 1221 2121 2112 2211",
        digits(new TwoChangePermutations<Integer>(4, domain(new int[]{2, 2, 2}))));
  }

  @Test
  public void twoChangeOrderStartsInDomainOrder() {
    Combinatoric<Integer> permutations = Domain.of(1, 1, 2, 2, 3, 3).arrange(5).order(PermutationOrder.TWO_CHANGE);
    assertTrue(permutations instanceof TwoChangePermutations);
    assertEquals("[1, 1, 2, 2, 3]", Arrays.toString(permutations.unrank(0L)));
    assertEquals(Counts.p(5, 2, 2, 2), permutations.longSize());
  }

  @Test
  public void largeTwoChangeRanks() {
    checkLargeRanks(new TwoChangePermutations<Integer>(20, Domain.of(0, 1, 2, 3, 4).multiplicity(5)), 9);
    checkLargeRanks(new TwoChangePermutations<Integer>(12, Domain.of(0, 1, 2, 3, 4, 5, 6, 7, 8, 9).multiplicity(2)), 10);
    checkLargeRanks(new TwoChangePermutations<Integer>(15, Domain.of(1, 2, 2, 3, 3, 3, 4, 4, 4, 4, 5, 5, 5, 5, 5)), 11);
    checkLargeRanks(new TwoChangePermutations<Integer>(15, Domain.of(0, 1, 2, 3, 4, 5, 6, 7, 8, 9).multiplicity(15)), 12);
    Integer[] values = new Integer[20];
    for(int i = 0; i < values.length; i++) {
      values[i] = i;
    }
    checkLargeRanks(Domain.of(values).arrange(9).order(PermutationOrder.TWO_CHANGE), 13);
    // one value with many copies.
    Integer[] skewed = new Integer[5003];
    Arrays.fill(skewed, 0);
    skewed[5000] = 1;
    skewed[5001] = 2;
    skewed[5002] = 3;
    checkLargeRanks(Domain.of(skewed).arrange(5000).order(PermutationOrder.TWO_CHANGE), 14);
  }

  @Test
  public void twoChangeRejectsMoreThanLongMaxValuePermutations() {
    Domain<Integer> domain = Domain.of(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13).multiplicity(2);
    IllegalArgumentException refusal = assertThrows(IllegalArgumentException.class,
        () -> domain.arrange(28).order(PermutationOrder.TWO_CHANGE));
    assertTrue(refusal.getMessage().startsWith("TWO_CHANGE ranks every step"), refusal.getMessage());
  }
}
