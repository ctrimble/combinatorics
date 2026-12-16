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
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

/**
 * Checks {@link MyrvoldRuskeyPermutations} against the recursive rank1 and unrank1
 * functions as Myrvold and Ruskey give them, and checks that it is a bijection.
 */
public class MyrvoldRuskeyPermutationsTest {

  /**
   * The permutations of length k of the domain in Myrvold and Ruskey order, from the
   * paper's recursive unrank1: the last k positions of the full permutation of the rank.
   */
  static <T> List<List<T>> oracle(Domain<T> domain, int k) {
    List<T> values = domain.distinct();
    int n = values.size();
    List<List<T>> result = new ArrayList<List<T>>();
    if(k > n) {
      return result;
    }
    long size = 1;
    for(int i = n; i > n - k; i--) {
      size *= i;
    }
    for(long r = 0; r < size; r++) {
      int[] pi = identity(n);
      unrank1(n, r, pi);
      List<T> permutation = new ArrayList<T>();
      for(int p = n - k; p < n; p++) {
        permutation.add(values.get(pi[p]));
      }
      result.add(permutation);
    }
    return result;
  }

  /** unrank1(n, r, pi) from the paper. */
  static void unrank1(int n, long r, int[] pi) {
    if(n > 0) {
      swap(pi, n - 1, (int)(r % n));
      unrank1(n - 1, r / n, pi);
    }
  }

  /** rank1(n, pi, pi^-1) from the paper. */
  static long rank1(int n, int[] pi, int[] inverse) {
    if(n <= 1) {
      return 0;
    }
    int s = pi[n - 1];
    swap(pi, n - 1, inverse[n - 1]);
    swap(inverse, s, n - 1);
    return s + n * rank1(n - 1, pi, inverse);
  }

  private static void swap(int[] a, int i, int j) {
    int t = a[i];
    a[i] = a[j];
    a[j] = t;
  }

  private static int[] identity(int n) {
    int[] a = new int[n];
    for(int i = 0; i < n; i++) {
      a[i] = i;
    }
    return a;
  }

  private static Integer[] range(int n) {
    Integer[] values = new Integer[n];
    for(int i = 0; i < n; i++) {
      values[i] = i;
    }
    return values;
  }

  @Test
  public void matchesThePaperAndIsABijection() {
    for(int n = 1; n <= 7; n++) {
      Domain<Integer> domain = Domain.of(range(n));
      for(int k = 0; k <= n + 1; k++) {
        MyrvoldRuskeyPermutations<Integer> permutations = new MyrvoldRuskeyPermutations<Integer>(k, domain);
        List<List<Integer>> expected = oracle(domain, k);
        assertEquals(expected.size(), permutations.longSize());
        List<List<Integer>> actual = new ArrayList<List<Integer>>();
        for(Integer[] element : permutations) {
          actual.add(Arrays.asList(element));
        }
        assertEquals(expected, actual, "n=" + n + " k=" + k);
        // a bijection onto the k-permutations of a set.
        assertEquals(expected.size(), new HashSet<List<Integer>>(actual).size());
        assertEquals(new HashSet<List<Integer>>(CombinatoricContract.enumerate(domain, k, true)), new HashSet<List<Integer>>(actual));
        for(int r = 0; r < actual.size(); r++) {
          Integer[] element = actual.get(r).toArray(new Integer[k]);
          assertEquals(r, permutations.rank(element));
          assertArrayEquals(element, permutations.unrank((long)r));
        }
        // reverse iteration steps back through the carries.
        ListIterator<Integer[]> reverse = permutations.listIterator(permutations.longSize());
        for(int r = actual.size() - 1; r >= 0; r--) {
          assertEquals(actual.get(r), Arrays.asList(reverse.previous()));
        }
        assertFalse(reverse.hasPrevious());
      }
    }
  }

  @Test
  public void rankIsThePapersRank1() {
    for(int n = 1; n <= 7; n++) {
      Combinatoric<Integer> permutations = Domain.of(range(n)).arrange(n).order(PermutationOrder.MYRVOLD_RUSKEY);
      for(Integer[] element : permutations) {
        int[] pi = new int[n];
        int[] inverse = new int[n];
        for(int p = 0; p < n; p++) {
          pi[p] = element[p];
          inverse[element[p]] = p;
        }
        assertEquals(rank1(n, pi, inverse), permutations.rank(element));
      }
    }
  }

  @Test
  public void firstPermutations() {
    // unrank1 swaps position 2 with 0, then position 1 with 0.
    Combinatoric<String> permutations = Domain.of(new String[]{"a", "b", "c"}).arrange(3).order(PermutationOrder.MYRVOLD_RUSKEY);
    assertEquals(
        Arrays.asList("bca", "cab", "bac", "cba", "acb", "abc"),
        permutations.stream().map(p -> String.join("", p)).collect(Collectors.toList()));
  }

  @Test
  public void kPermutationsAreTheTailOfAnyFullRankWithTheSameLowDigits() {
    int n = 9;
    Random random = new Random(7);
    for(int k = 1; k <= n; k++) {
      Combinatoric<Integer> permutations = Domain.of(range(n)).arrange(k).order(PermutationOrder.MYRVOLD_RUSKEY);
      long size = permutations.longSize();
      for(int trial = 0; trial < 200; trial++) {
        long full = (long)(random.nextDouble() * 362_880L);
        int[] pi = identity(n);
        unrank1(n, full, pi);
        Integer[] tail = new Integer[k];
        for(int p = 0; p < k; p++) {
          tail[p] = pi[n - k + p];
        }
        assertEquals(full % size, permutations.rank(tail));
      }
    }
  }

  @Test
  public void largeDomainsRoundTripAndStep() {
    Random random = new Random(11);
    int[][] cases = {{20, 20}, {20, 7}, {64, 10}, {1000, 4}, {100_000, 3}};
    for(int[] c : cases) {
      Combinatoric<Integer> permutations = Domain.of(range(c[0])).arrange(c[1]).order(PermutationOrder.MYRVOLD_RUSKEY);
      long size = permutations.longSize();
      List<Long> ranks = new ArrayList<Long>(Arrays.asList(0L, 1L, size - 2, size - 1));
      for(int trial = 0; trial < 200; trial++) {
        ranks.add(Math.floorMod(random.nextLong(), size));
      }
      // ranks whose next step carries, and ranks whose previous step borrows.
      for(int trial = 0; trial < 20; trial++) {
        long r = Math.floorMod(random.nextLong(), size);
        ranks.add(r - r % c[0] + c[0] - 1 < size ? r - r % c[0] + c[0] - 1 : r);
        ranks.add(r - r % c[0]);
      }
      for(long r : ranks) {
        Integer[] element = permutations.unrank(r);
        assertEquals(r, permutations.rank(element));
        assertEquals(c[1], new HashSet<Integer>(Arrays.asList(element)).size());
        // a forward step from r, and a backward step from r, without unranking.
        CombinatoricIterator<Integer> forward = permutations.subList(r, size).iterator();
        assertArrayEquals(element, forward.next());
        if(r + 1 < size) {
          assertArrayEquals(permutations.unrank(r + 1), forward.next());
        }
        if(r > 0) {
          ListIterator<Integer[]> backward = permutations.subList(r - 1, r + 1).listIterator(2);
          assertArrayEquals(element, backward.previous());
          assertArrayEquals(permutations.unrank(r - 1), backward.previous());
        }
      }
    }
  }

  @Test
  public void nonMembers() {
    Combinatoric<Integer> permutations = Domain.of(range(5)).arrange(3).order(PermutationOrder.MYRVOLD_RUSKEY);
    assertEquals(-1, permutations.rank(new Integer[]{1, 1, 2}));
    assertEquals(-1, permutations.rank(new Integer[]{1, 2}));
    assertEquals(-1, permutations.rank(new Integer[]{1, 2, 7}));
    assertFalse(permutations.contains(new Integer[]{4, 4, 4}));
    assertTrue(permutations.contains(new Integer[]{4, 0, 2}));
    assertEquals(-1, Domain.of(range(5)).arrange(6).order(PermutationOrder.MYRVOLD_RUSKEY).rank(range(6)));
  }

  @Test
  public void parallelStreams() {
    Combinatoric<Integer> permutations = Domain.of(range(9)).arrange(6).order(PermutationOrder.MYRVOLD_RUSKEY);
    assertTrue(permutations instanceof MyrvoldRuskeyPermutations);
    assertEquals(60_480, permutations.longSize());
    Set<List<Integer>> distinct = permutations.parallelStream().map(Arrays::asList).collect(Collectors.toSet());
    assertEquals(60_480, distinct.size());
    assertEquals(
        permutations.stream().map(Arrays::asList).collect(Collectors.toList()),
        permutations.parallelStream().map(Arrays::asList).collect(Collectors.toList()));
  }

  @Test
  public void likeElementsAreUnsupported() {
    List<Domain<Integer>> unsupported = Arrays.asList(
        Domain.of(1, 1, 2),
        Domain.of(1, 2, 3).multiplicity(2),
        Domain.of(1, 2, 3).multiplicity(3));
    for(Domain<Integer> domain : unsupported) {
      assertFalse(PermutationOrder.MYRVOLD_RUSKEY.supports(2, domain));
      try {
        PermutationOrder.MYRVOLD_RUSKEY.create(2, domain);
        fail();
      }
      catch (IllegalArgumentException expected) {
      }
      try {
        domain.arrange(2).order(PermutationOrder.MYRVOLD_RUSKEY);
        fail();
      }
      catch (IllegalArgumentException expected) {
      }
    }
    assertTrue(PermutationOrder.MYRVOLD_RUSKEY.supports(2, Domain.of(1, 2, 3)));
    assertTrue(PermutationOrder.MYRVOLD_RUSKEY.supports(1, Domain.of(1, 2, 3).multiplicity(1)));
    // with k = 1 no value can repeat, so like elements do not matter.
    assertTrue(PermutationOrder.MYRVOLD_RUSKEY.supports(1, Domain.of(1, 1, 2)));
    assertEquals(2, new MyrvoldRuskeyPermutations<Integer>(1, Domain.of(1, 1, 2)).longSize());
  }
}
