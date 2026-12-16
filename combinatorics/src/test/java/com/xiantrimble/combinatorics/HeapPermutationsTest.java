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
import static org.junit.jupiter.api.Assertions.fail;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.ListIterator;
import java.util.Random;
import java.util.Spliterator;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

/**
 * Checks {@link HeapPermutations} against Heap's algorithm run recursively, and checks
 * the bijection between ranks and permutations, iteration in both directions and from
 * any rank, membership and streams.
 */
public class HeapPermutationsTest {

  /**
   * Heap's algorithm as Sedgewick gives it: lists the arrangements of the first m
   * positions.
   */
  private static void heap(int[] a, int m, List<int[]> out) {
    if(m <= 1) {
      out.add(a.clone());
      return;
    }
    for(int j = 0; j < m; j++) {
      heap(a, m - 1, out);
      if(j < m - 1) {
        int other = m % 2 == 0 ? j : 0;
        int t = a[other];
        a[other] = a[m - 1];
        a[m - 1] = t;
      }
    }
  }

  /**
   * The expected k-permutations of 0 to n - 1: the last k positions of every
   * (n - k)!-th arrangement of Heap's algorithm, starting with 0 to k - 1 in the last k
   * positions.
   */
  static List<List<Integer>> oracle(int n, int k) {
    int[] a = new int[n];
    for(int i = 0; i < n; i++) {
      a[i] = (i + k) % n;
    }
    List<int[]> all = new ArrayList<int[]>();
    heap(a, n, all);
    long stride = 1;
    for(int m = 2; m <= n - k; m++) {
      stride *= m;
    }
    List<List<Integer>> result = new ArrayList<List<Integer>>();
    for(int r = 0; r < all.size(); r += stride) {
      List<Integer> element = new ArrayList<Integer>();
      for(int i = n - k; i < n; i++) {
        element.add(all.get(r)[i]);
      }
      result.add(element);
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

  private static List<List<Integer>> list(Iterable<Integer[]> elements) {
    List<List<Integer>> list = new ArrayList<List<Integer>>();
    for(Integer[] element : elements) {
      list.add(Arrays.asList(element));
    }
    return list;
  }

  @Test
  public void matchesHeapsAlgorithm() {
    for(int n = 1; n <= 7; n++) {
      for(int k = 0; k <= n; k++) {
        assertEquals(oracle(n, k), list(new HeapPermutations<Integer>(k, values(n))), "n=" + n + " k=" + k);
      }
    }
    // the first permutations of 4 values.
    assertEquals(
        Arrays.asList(Arrays.asList(0, 1, 2, 3), Arrays.asList(1, 0, 2, 3), Arrays.asList(2, 0, 1, 3), Arrays.asList(0, 2, 1, 3)),
        list(new HeapPermutations<Integer>(4, values(4))).subList(0, 4));
  }

  @Test
  public void listsEveryPermutationOnce() {
    for(int n = 1; n <= 7; n++) {
      Domain<Integer> domain = Domain.of(values(n));
      for(int k = 0; k <= n; k++) {
        List<List<Integer>> actual = list(new HeapPermutations<Integer>(k, domain));
        List<List<Integer>> expected = OrderingOracleTest.enumerate(domain, k, true);
        assertEquals(expected.size(), actual.size());
        assertEquals(new HashSet<List<Integer>>(expected), new HashSet<List<Integer>>(actual));
      }
    }
  }

  @Test
  public void everyStepSwapsTwoPositions() {
    for(int n = 2; n <= 8; n++) {
      List<List<Integer>> elements = list(new HeapPermutations<Integer>(n, values(n)));
      for(int i = 1; i < elements.size(); i++) {
        assertTrue(swapped(elements.get(i - 1), elements.get(i)), "n=" + n + " at " + i);
      }
    }
  }

  @Test
  public void shorterPermutationsSwapOrReplaceOneValue() {
    for(int n = 2; n <= 8; n++) {
      for(int k = 1; k < n; k++) {
        List<List<Integer>> elements = list(new HeapPermutations<Integer>(k, values(n)));
        for(int i = 1; i < elements.size(); i++) {
          List<Integer> a = elements.get(i - 1);
          List<Integer> b = elements.get(i);
          int changed = 0;
          for(int p = 0; p < k; p++) {
            if(!a.get(p).equals(b.get(p))) {
              changed++;
            }
          }
          assertTrue(changed == 1 || swapped(a, b), "n=" + n + " k=" + k + " at " + i);
        }
      }
    }
  }

  private static boolean swapped(List<Integer> a, List<Integer> b) {
    List<Integer> changed = new ArrayList<Integer>();
    for(int p = 0; p < a.size(); p++) {
      if(!a.get(p).equals(b.get(p))) {
        changed.add(p);
      }
    }
    return changed.size() == 2 && a.get(changed.get(0)).equals(b.get(changed.get(1))) && a.get(changed.get(1)).equals(b.get(changed.get(0)));
  }

  @Test
  public void ranksAreTheInverseOfUnranking() {
    for(int n = 1; n <= 7; n++) {
      for(int k = 0; k <= n; k++) {
        HeapPermutations<Integer> permutations = new HeapPermutations<Integer>(k, values(n));
        List<List<Integer>> expected = oracle(n, k);
        assertEquals(expected.size(), permutations.longSize());
        for(int r = 0; r < expected.size(); r++) {
          Integer[] element = permutations.unrank((long)r);
          assertEquals(expected.get(r), Arrays.asList(element));
          assertEquals(r, permutations.rank(element));
          assertTrue(permutations.contains(element));
        }
      }
    }
  }

  @Test
  public void nonMembersAreNotFound() {
    for(int n = 1; n <= 5; n++) {
      Integer[] values = values(n);
      for(int k = 1; k <= n; k++) {
        HeapPermutations<Integer> permutations = new HeapPermutations<Integer>(k, values);
        HashSet<List<Integer>> members = new HashSet<List<Integer>>(list(permutations));
        // every sequence of the values, with repeats.
        for(List<Integer> candidate : OrderingOracleTest.enumerate(Domain.of(values).multiplicity(k), k, true)) {
          Integer[] element = candidate.toArray(new Integer[k]);
          assertEquals(members.contains(candidate), permutations.contains(element), candidate.toString());
          if(!members.contains(candidate)) {
            assertEquals(-1, permutations.rank(element));
          }
        }
        Integer[] unknown = new Integer[k];
        Arrays.fill(unknown, 99);
        assertFalse(permutations.contains(unknown));
        assertFalse(permutations.contains(new Integer[k + 1]));
      }
    }
  }

  @Test
  public void iteratesBothWaysFromAnyRank() {
    for(int n = 1; n <= 6; n++) {
      for(int k = 0; k <= n; k++) {
        HeapPermutations<Integer> permutations = new HeapPermutations<Integer>(k, values(n));
        List<List<Integer>> expected = oracle(n, k);
        int size = expected.size();
        // backwards from the end.
        List<List<Integer>> reverse = new ArrayList<List<Integer>>();
        ListIterator<Integer[]> iterator = permutations.listIterator(size);
        while(iterator.hasPrevious()) {
          reverse.add(0, Arrays.asList(iterator.previous()));
        }
        assertEquals(expected, reverse);
        // ranges, and a change of direction.
        for(int from = 0; from <= size; from++) {
          int to = Math.min(size, from + 3 + from % 5);
          assertEquals(expected.subList(from, to), list(permutations.subList((long)from, (long)to)));
          ListIterator<Integer[]> middle = permutations.listIterator(from);
          if(from < size) {
            assertEquals(expected.get(from), Arrays.asList(middle.next()));
            assertEquals(expected.get(from), Arrays.asList(middle.previous()));
          }
          if(from > 0) {
            assertEquals(expected.get(from - 1), Arrays.asList(middle.previous()));
            assertEquals(expected.get(from - 1), Arrays.asList(middle.next()));
          }
        }
      }
    }
  }

  @Test
  public void streamsMatchIteration() {
    for(int n = 1; n <= 7; n++) {
      for(int k = 0; k <= n; k++) {
        HeapPermutations<Integer> permutations = new HeapPermutations<Integer>(k, values(n));
        List<List<Integer>> expected = oracle(n, k);
        assertEquals(expected, permutations.stream().map(Arrays::asList).collect(Collectors.toList()));
        assertEquals(expected, permutations.parallelStream().map(Arrays::asList).collect(Collectors.toList()));
        List<List<Integer>> leaves = new ArrayList<List<Integer>>();
        collectLeaves(permutations.spliterator(), leaves);
        assertEquals(expected, leaves);
      }
    }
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

  /** Ranks and steps agree with unranking at random ranks of large collections. */
  private static void checkLargeRanks(Combinatoric<Integer> permutations, long seed) {
    Random random = new Random(seed);
    long size = permutations.longSize();
    for(int sample = 0; sample < 200; sample++) {
      long rank = Math.floorMod(random.nextLong(), size);
      Integer[] element = permutations.unrank(rank);
      assertEquals(rank, permutations.rank(element));
      ListIterator<Integer[]> iterator = permutations.subList(rank, Math.min(size, rank + 3)).listIterator();
      for(long r = rank; iterator.hasNext(); r++) {
        assertEquals(Arrays.toString(permutations.unrank(r)), Arrays.toString(iterator.next()));
      }
      while(iterator.hasPrevious()) {
        int index = iterator.previousIndex();
        assertEquals(Arrays.toString(permutations.unrank(rank + index)), Arrays.toString(iterator.previous()));
      }
    }
  }

  @Test
  public void largeRanks() {
    // 20! is the largest factorial that fits in a long.
    checkLargeRanks(new HeapPermutations<Integer>(20, values(20)), 1);
    checkLargeRanks(new HeapPermutations<Integer>(19, values(20)), 2);
    checkLargeRanks(new HeapPermutations<Integer>(12, values(30)), 3);
    checkLargeRanks(new HeapPermutations<Integer>(7, values(200)), 4);
    checkLargeRanks(new HeapPermutations<Integer>(3, values(1001)), 5);
  }

  @Test
  public void emptyAndOversizedPermutations() {
    HeapPermutations<Integer> empty = new HeapPermutations<Integer>(0, values(3));
    assertEquals(1, empty.longSize());
    assertEquals(Arrays.asList(Arrays.<Integer>asList()), list(empty));
    HeapPermutations<Integer> oversized = new HeapPermutations<Integer>(4, values(3));
    assertEquals(0, oversized.longSize());
    assertFalse(oversized.iterator().hasNext());
    assertFalse(oversized.contains(new Integer[]{0, 1, 2, 0}));
  }

  @Test
  public void factoryCreatesHeapsOrder() {
    Combinatoric<Integer> permutations = Domain.of(0, 1, 2, 3).arrange(3).order(PermutationOrder.HEAP);
    assertTrue(permutations instanceof HeapPermutations);
    assertEquals(oracle(4, 3), list(permutations));
  }

  @Test
  public void rejectsLikeElements() {
    assertTrue(PermutationOrder.HEAP.supports(3, Domain.of(1, 2, 3)));
    assertFalse(PermutationOrder.HEAP.supports(2, Domain.of(1, 2, 2)));
    assertFalse(PermutationOrder.HEAP.supports(2, Domain.of(1, 2, 3).multiplicity(2)));
    assertTrue(PermutationOrder.HEAP.supports(2, Domain.of(1, 2, 3).multiplicity(1)));
    // no value can repeat in a permutation of length 1.
    assertTrue(PermutationOrder.HEAP.supports(1, Domain.of(1, 1, 2)));
    assertEquals(Arrays.asList(Arrays.asList(1), Arrays.asList(2)), list(new HeapPermutations<Integer>(1, Domain.of(1, 1, 2))));
    for(Domain<Integer> domain : Arrays.asList(Domain.of(1, 1, 2, 3), Domain.of(1, 2, 3).multiplicity(3))) {
      try {
        domain.arrange(3).order(PermutationOrder.HEAP);
        fail("expected IllegalArgumentException for " + domain);
      }
      catch (IllegalArgumentException expected) {
        // Heap's algorithm lists permutations of like elements more than once.
      }
    }
  }
}
