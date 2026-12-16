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

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.ListIterator;
import java.util.Random;
import java.util.Set;

import org.junit.jupiter.api.Test;

/**
 * Checks the Steinhaus–Johnson–Trotter order: Knuth's table, the minimal change property,
 * the recursive definition in both directions, and ranking on domains too large to
 * enumerate.
 */
public class SteinhausJohnsonTrotterTest {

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

  @Test
  public void fullLengthIsKnuthsPlainChanges() {
    // TAOCP 7.2.1.2, Algorithm P on {1, 2, 3, 4}.
    String[] expected = {
        "1234", "1243", "1423", "4123", "4132", "1432", "1342", "1324",
        "3124", "3142", "3412", "4312", "4321", "3421", "3241", "3214",
        "2314", "2341", "2431", "4231", "4213", "2413", "2143", "2134"};
    List<String> actual = new ArrayList<String>();
    for(Integer[] element : Domain.of(1, 2, 3, 4).arrange(4).order(PermutationOrder.STEINHAUS_JOHNSON_TROTTER)) {
      StringBuilder builder = new StringBuilder();
      for(Integer value : element) {
        builder.append(value);
      }
      actual.add(builder.toString());
    }
    assertEquals(Arrays.asList(expected), actual);
  }

  @Test
  public void fullLengthSwapsAdjacentPositions() {
    for(int n = 1; n <= 7; n++) {
      List<List<Integer>> elements = list(Domain.of(values(n)).arrange(n).order(PermutationOrder.STEINHAUS_JOHNSON_TROTTER));
      for(int i = 1; i < elements.size(); i++) {
        List<Integer> a = elements.get(i - 1);
        List<Integer> b = elements.get(i);
        int first = -1;
        int changed = 0;
        for(int p = 0; p < n; p++) {
          if(!a.get(p).equals(b.get(p))) {
            if(first < 0) {
              first = p;
            }
            changed++;
          }
        }
        assertEquals(2, changed, "n=" + n + " at " + i);
        assertEquals(a.get(first), b.get(first + 1));
        assertEquals(a.get(first + 1), b.get(first));
      }
    }
  }

  /**
   * True if b swaps two adjacent positions of a, or changes one position to a value that is
   * not in a and that no other value of a lies between.
   */
  private static boolean minimalChange(List<Integer> a, List<Integer> b) {
    List<Integer> changed = new ArrayList<Integer>();
    for(int p = 0; p < a.size(); p++) {
      if(!a.get(p).equals(b.get(p))) {
        changed.add(p);
      }
    }
    if(changed.size() == 2) {
      int p = changed.get(0);
      return changed.get(1) == p + 1 && a.get(p).equals(b.get(p + 1)) && a.get(p + 1).equals(b.get(p));
    }
    if(changed.size() != 1) {
      return false;
    }
    int p = changed.get(0);
    int from = a.get(p);
    int to = b.get(p);
    if(a.contains(to)) {
      return false;
    }
    for(int value : a) {
      if(value > Math.min(from, to) && value < Math.max(from, to)) {
        return false;
      }
    }
    return true;
  }

  @Test
  public void everyStepIsAMinimalChange() {
    for(int n = 1; n <= 7; n++) {
      for(int k = 0; k <= n; k++) {
        Combinatoric<Integer> permutations = Domain.of(values(n)).arrange(k).order(PermutationOrder.STEINHAUS_JOHNSON_TROTTER);
        List<List<Integer>> elements = list(permutations);
        assertEquals(permutations.longSize(), elements.size());
        assertEquals(elements.size(), new HashSet<List<Integer>>(elements).size());
        for(int i = 1; i < elements.size(); i++) {
          assertTrue(minimalChange(elements.get(i - 1), elements.get(i)), "n=" + n + " k=" + k + " at " + i + ": " + elements.get(i - 1) + " -> " + elements.get(i));
        }
      }
    }
  }

  @Test
  public void matchesTheRecursiveDefinitionInBothDirections() {
    for(int n = 0; n <= 7; n++) {
      Domain<Integer> domain = Domain.of(values(n));
      for(int k = 0; k <= n + 1; k++) {
        List<List<Integer>> expected = SteinhausJohnsonTrotterOracle.order(domain, k);
        Combinatoric<Integer> permutations = new SteinhausJohnsonTrotterPermutations<Integer>(k, domain);
        assertEquals(expected, list(permutations), "n=" + n + " k=" + k);
        List<List<Integer>> backward = new ArrayList<List<Integer>>();
        ListIterator<Integer[]> iterator = permutations.listIterator(expected.size());
        while(iterator.hasPrevious()) {
          backward.add(0, Arrays.asList(iterator.previous()));
        }
        assertEquals(expected, backward, "n=" + n + " k=" + k);
      }
    }
  }

  @Test
  public void eadesMcKayOrderIsHomogeneous() {
    // the oracle's set order is a Gray code where the moved value passes no other value.
    for(int s = 0; s <= 7; s++) {
      for(int t = 0; t <= 7; t++) {
        List<String> sets = SteinhausJohnsonTrotterOracle.eadesMcKay(s, t);
        assertEquals(new HashSet<String>(sets).size(), sets.size());
        for(int i = 1; i < sets.size(); i++) {
          String a = sets.get(i - 1);
          String b = sets.get(i);
          List<Integer> changed = new ArrayList<Integer>();
          for(int p = 0; p < a.length(); p++) {
            if(a.charAt(p) != b.charAt(p)) {
              changed.add(p);
            }
          }
          assertEquals(2, changed.size());
          assertEquals(-1, a.substring(changed.get(0) + 1, changed.get(1)).indexOf('1'));
        }
      }
    }
  }

  @Test
  public void rejectsLikeElements() {
    assertTrue(PermutationOrder.STEINHAUS_JOHNSON_TROTTER.supports(3, Domain.of(1, 2, 3)));
    assertFalse(PermutationOrder.STEINHAUS_JOHNSON_TROTTER.supports(2, Domain.of(1, 1, 2)));
    assertFalse(PermutationOrder.STEINHAUS_JOHNSON_TROTTER.supports(2, Domain.of(1, 2, 3).multiplicity(2)));
    try {
      Domain.of(1, 1, 2, 2).arrange(4).order(PermutationOrder.STEINHAUS_JOHNSON_TROTTER);
      fail("expected IllegalArgumentException");
    }
    catch (IllegalArgumentException expected) {
      // four of the six arrangements of 1122 are even, so adjacent swaps cannot alternate.
    }
  }

  @Test
  public void acceptsLikeElementsWhenNoValueCanRepeat() {
    assertTrue(PermutationOrder.STEINHAUS_JOHNSON_TROTTER.supports(1, Domain.of(1, 1, 2)));
    assertTrue(PermutationOrder.STEINHAUS_JOHNSON_TROTTER.supports(0, Domain.of(1, 1, 2)));
    Combinatoric<Integer> permutations = Domain.of(1, 1, 2).arrange(1).order(PermutationOrder.STEINHAUS_JOHNSON_TROTTER);
    assertEquals(2, permutations.longSize());
    assertArrayEquals(new Integer[]{1}, permutations.unrank(0));
    assertArrayEquals(new Integer[]{2}, permutations.unrank(1));
  }

  /** Ranks and steps agree with unranking at random ranks of large collections. */
  private static void checkLargeRanks(Combinatoric<Integer> combinatoric, long seed) {
    Random random = new Random(seed);
    long size = combinatoric.longSize();
    Set<Integer> distinct = new HashSet<Integer>();
    for(int sample = 0; sample < 200; sample++) {
      long rank = Math.floorMod(random.nextLong(), size);
      Integer[] element = combinatoric.unrank(rank);
      distinct.clear();
      distinct.addAll(Arrays.asList(element));
      assertEquals(combinatoric.k(), distinct.size());
      assertEquals(rank, combinatoric.rank(element));
      ListIterator<Integer[]> iterator = combinatoric.subList(rank, Math.min(size, rank + 3)).listIterator();
      List<Integer> previous = null;
      for(long r = rank; iterator.hasNext(); r++) {
        Integer[] next = iterator.next();
        assertEquals(Arrays.toString(combinatoric.unrank(r)), Arrays.toString(next));
        if(previous != null) {
          assertTrue(minimalChange(previous, Arrays.asList(next)));
        }
        previous = Arrays.asList(next);
      }
      while(iterator.hasPrevious()) {
        int index = iterator.previousIndex();
        assertEquals(Arrays.toString(combinatoric.unrank(rank + index)), Arrays.toString(iterator.previous()));
      }
    }
  }

  @Test
  public void largeRanks() {
    checkLargeRanks(Domain.of(values(30)).arrange(9).order(PermutationOrder.STEINHAUS_JOHNSON_TROTTER), 1);
    checkLargeRanks(Domain.of(values(20)).arrange(20).order(PermutationOrder.STEINHAUS_JOHNSON_TROTTER), 2);
    checkLargeRanks(Domain.of(values(2000)).arrange(3).order(PermutationOrder.STEINHAUS_JOHNSON_TROTTER), 3);
    checkLargeRanks(Domain.of(values(100)).arrange(1).order(PermutationOrder.STEINHAUS_JOHNSON_TROTTER), 4);
  }

  @Test
  public void groupBoundariesStepBothWays() {
    // k = 2 changes group every second step, so walk the whole list across many sets.
    Combinatoric<Integer> permutations = Domain.of(values(40)).arrange(2).order(PermutationOrder.STEINHAUS_JOHNSON_TROTTER);
    List<List<Integer>> forward = list(permutations);
    for(int i = 0; i < forward.size(); i++) {
      assertEquals(i, permutations.rank(forward.get(i).toArray(new Integer[2])));
    }
    ListIterator<Integer[]> iterator = permutations.listIterator(forward.size());
    for(int i = forward.size() - 1; i >= 0; i--) {
      assertEquals(forward.get(i), Arrays.asList(iterator.previous()));
    }
  }
}
