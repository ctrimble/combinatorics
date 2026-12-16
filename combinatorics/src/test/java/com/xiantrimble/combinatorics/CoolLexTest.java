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
import java.util.List;
import java.util.ListIterator;
import java.util.Random;

import org.junit.jupiter.api.Test;

/**
 * Checks the cool-lex orders against their definitions: combinations against the
 * recursion of Ruskey and Williams, and permutations against Williams' loopless algorithm,
 * which is written out here independently of the library.  {@link OrderingOracleTest}
 * checks the bijection, ranges, reverse iteration and streams.
 */
public class CoolLexTest {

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

  private static Integer[] values(int[] m) {
    List<Integer> elements = new ArrayList<Integer>();
    for(int v = 0; v < m.length; v++) {
      for(int c = 0; c < m[v]; c++) {
        elements.add(v);
      }
    }
    return elements.toArray(new Integer[0]);
  }

  private static Integer[] range(int n) {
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

  /**
   * The cool-lex bitstrings with s zeros and t ones, by the recursion
   * M(s, t) = M(s - 1, t) 0, rot(M(s, t - 1)) 1.
   */
  static List<String> coolLexBitstrings(int s, int t) {
    List<String> result = new ArrayList<String>();
    if(s == 0 || t == 0) {
      result.add(repeat('1', t) + repeat('0', s));
      return result;
    }
    for(String b : coolLexBitstrings(s - 1, t)) {
      result.add(b + "0");
    }
    List<String> ones = coolLexBitstrings(s, t - 1);
    ones.add(ones.remove(0));
    for(String b : ones) {
      result.add(b + "1");
    }
    return result;
  }

  private static String repeat(char c, int count) {
    char[] chars = new char[count];
    Arrays.fill(chars, c);
    return new String(chars);
  }

  /** The bitstring of a combination of a set: one bit for each value. */
  private static String setBits(List<Integer> combination, int n) {
    char[] bits = new char[n];
    Arrays.fill(bits, '0');
    for(int v : combination) {
      bits[v] = '1';
    }
    return new String(bits);
  }

  /** The stars and bars bitstring of a combination with repetition over n values. */
  private static String starsAndBars(List<Integer> combination, int n) {
    StringBuilder bits = new StringBuilder();
    for(int v = 0; v < n; v++) {
      if(v > 0) {
        bits.append('0');
      }
      for(int value : combination) {
        if(value == v) {
          bits.append('1');
        }
      }
    }
    return bits.toString();
  }

  /** True if b is a with a prefix rotated one position to the right. */
  private static boolean prefixRotation(String a, String b) {
    for(int p = 2; p <= a.length(); p++) {
      String rotated = a.charAt(p - 1) + a.substring(0, p - 1) + a.substring(p);
      if(rotated.equals(b)) {
        return true;
      }
    }
    return false;
  }

  @Test
  public void combinationsOfASetMatchTheRecursion() {
    for(int n = 1; n <= 9; n++) {
      for(int k = 0; k <= n; k++) {
        List<String> expected = coolLexBitstrings(n - k, k);
        List<String> actual = new ArrayList<String>();
        for(List<Integer> combination : list(Domain.of(range(n)).choose(k).order(CombinationOrder.COOL_LEX))) {
          actual.add(setBits(combination, n));
        }
        assertEquals(expected, actual, "n=" + n + " k=" + k);
      }
    }
  }

  @Test
  public void combinationsWithRepetitionMatchTheRecursion() {
    for(int n = 1; n <= 6; n++) {
      for(int k = 0; k <= 6; k++) {
        List<String> expected = coolLexBitstrings(n - 1, k);
        List<String> actual = new ArrayList<String>();
        Domain<Integer> domain = Domain.of(range(n)).multiplicity(Math.max(k, 1));
        for(List<Integer> combination : list(new CoolLexCombinations<Integer>(k, domain))) {
          actual.add(starsAndBars(combination, n));
        }
        assertEquals(expected, actual, "n=" + n + " k=" + k);
      }
    }
  }

  @Test
  public void combinationsFollowThePaperExample() {
    // the (2, 2)-combinations in cool-lex order: 1100, 0110, 1010, 0101, 0011, 1001.
    assertEquals(
        Arrays.asList(Arrays.asList(0, 1), Arrays.asList(1, 2), Arrays.asList(0, 2), Arrays.asList(1, 3), Arrays.asList(2, 3), Arrays.asList(0, 3)),
        list(Domain.of(range(4)).choose(2).order(CombinationOrder.COOL_LEX)));
  }

  @Test
  public void readmeExamples() {
    assertEquals(
        Arrays.asList(Arrays.asList(1, 2), Arrays.asList(2, 3), Arrays.asList(1, 3), Arrays.asList(2, 4), Arrays.asList(3, 4), Arrays.asList(1, 4)),
        list(Domain.of(1, 2, 3, 4).choose(2).order(CombinationOrder.COOL_LEX)));
    assertEquals(
        Arrays.asList(Arrays.asList(2, 1, 1), Arrays.asList(1, 2, 1), Arrays.asList(1, 1, 2)),
        list(Domain.of(1, 1, 2).arrange(3).order(PermutationOrder.COOL_LEX)));
  }

  @Test
  public void eachCombinationRotatesAPrefix() {
    for(int n = 1; n <= 8; n++) {
      for(int k = 0; k <= n; k++) {
        List<List<Integer>> combinations = list(Domain.of(range(n)).choose(k).order(CombinationOrder.COOL_LEX));
        for(int i = 1; i < combinations.size(); i++) {
          assertTrue(prefixRotation(setBits(combinations.get(i - 1), n), setBits(combinations.get(i), n)), "n=" + n + " k=" + k + " at " + i);
        }
      }
    }
  }

  /**
   * The permutations of a multiset in cool-lex order, by Williams' loopless algorithm over
   * a linked list (Algorithm 3 of the paper).
   */
  static List<List<Integer>> williams(int[] m) {
    Integer[] values = values(m);
    int n = values.length;
    List<List<Integer>> result = new ArrayList<List<Integer>>();
    // a linked list of the values in non increasing order.
    int[] value = new int[n];
    int[] next = new int[n];
    for(int p = 0; p < n; p++) {
      value[p] = values[n - 1 - p];
      next[p] = p + 1 < n ? p + 1 : -1;
    }
    int head = 0;
    result.add(visit(value, next, head));
    if(n < 2) {
      return result;
    }
    int i = n - 2;
    int j = n - 1;
    while(next[j] >= 0 || value[j] < value[head]) {
      int s = next[j] >= 0 && value[i] >= value[next[j]] ? j : i;
      int t = next[s];
      next[s] = next[t];
      next[t] = head;
      if(value[t] < value[head]) {
        i = t;
      }
      j = next[i];
      head = t;
      result.add(visit(value, next, head));
    }
    return result;
  }

  private static List<Integer> visit(int[] value, int[] next, int head) {
    List<Integer> permutation = new ArrayList<Integer>();
    for(int p = head; p >= 0; p = next[p]) {
      permutation.add(value[p]);
    }
    return permutation;
  }

  @Test
  public void permutationsMatchWilliamsAlgorithm() {
    for(int[] m : repetitions(5, 3)) {
      Integer[] values = values(m);
      if(values.length > 9) {
        continue;
      }
      List<List<Integer>> expected = williams(m);
      List<List<Integer>> actual = list(Domain.of(values).arrange(values.length).order(PermutationOrder.COOL_LEX));
      assertEquals(expected, actual, Arrays.toString(m));
    }
  }

  @Test
  public void eachPermutationMovesOneElementToTheFront() {
    for(int[] m : repetitions(4, 3)) {
      Integer[] values = values(m);
      List<List<Integer>> permutations = list(Domain.of(values).arrange(values.length).order(PermutationOrder.COOL_LEX));
      for(int i = 1; i < permutations.size(); i++) {
        List<Integer> a = permutations.get(i - 1);
        List<Integer> b = permutations.get(i);
        boolean shifted = false;
        for(int t = 1; t < a.size() && !shifted; t++) {
          List<Integer> moved = new ArrayList<Integer>();
          moved.add(a.get(t));
          moved.addAll(a.subList(0, t));
          moved.addAll(a.subList(t + 1, a.size()));
          shifted = moved.equals(b);
        }
        assertTrue(shifted, Arrays.toString(m) + " at " + i);
      }
    }
  }

  @Test
  public void binaryPermutationsAreCoolLexCombinations() {
    // the permutations of {0^s, 1^t}, read as bitstrings, are the cool-lex combinations.
    for(int s = 1; s <= 5; s++) {
      for(int t = 1; t <= 5; t++) {
        int[] m = {s, t};
        List<String> actual = new ArrayList<String>();
        for(List<Integer> permutation : list(Domain.of(values(m)).arrange(s + t).order(PermutationOrder.COOL_LEX))) {
          StringBuilder bits = new StringBuilder();
          for(int v : permutation) {
            bits.append(v);
          }
          actual.add(bits.toString());
        }
        assertEquals(coolLexBitstrings(s, t), actual, "s=" + s + " t=" + t);
      }
    }
  }

  @Test
  public void unsupportedDomainsThrow() {
    // 2 copies of each value: a value can repeat more than once but fewer than 3 times.
    Domain<Integer> restricted = Domain.of(1, 1, 2, 2, 3, 3);
    assertTrue(CombinationOrder.COOL_LEX.supports(2, restricted));
    assertFalse(CombinationOrder.COOL_LEX.supports(3, restricted));
    assertTrue(CombinationOrder.COOL_LEX.supports(3, Domain.of(1, 2, 3, 4)));
    assertTrue(CombinationOrder.COOL_LEX.supports(3, Domain.of(1, 2).multiplicity(3)));
    assertTrue(PermutationOrder.COOL_LEX.supports(6, restricted));
    assertTrue(PermutationOrder.COOL_LEX.supports(0, restricted));
    assertTrue(PermutationOrder.COOL_LEX.supports(7, restricted));
    assertFalse(PermutationOrder.COOL_LEX.supports(5, restricted));
    try {
      restricted.choose(3).order(CombinationOrder.COOL_LEX);
      fail("expected IllegalArgumentException");
    }
    catch (IllegalArgumentException expected) {
      // cool-lex order is not known for restricted repetition.
    }
    try {
      restricted.arrange(5).order(PermutationOrder.COOL_LEX);
      fail("expected IllegalArgumentException");
    }
    catch (IllegalArgumentException expected) {
      // cool-lex order only lists permutations of the whole domain.
    }
    assertEquals(0, new CoolLexPermutations<Integer>(7, Domain.of(1, 1, 2, 2, 3, 3)).longSize());
    assertEquals(0, new CoolLexCombinations<Integer>(5, Domain.of(1, 2, 3, 4)).longSize());
    try {
      Domain.of(range(21)).arrange(21).order(PermutationOrder.COOL_LEX).longSize();
      fail("expected ArithmeticException");
    }
    catch (ArithmeticException expected) {
      // 21! is larger than a long.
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
    // the ends.
    assertEquals(0, combinatoric.rank(combinatoric.unrank(0L)));
    assertEquals(size - 1, combinatoric.rank(combinatoric.unrank(size - 1)));
  }

  @Test
  public void largeCombinationRanks() {
    checkLargeRanks(Domain.of(range(40)).choose(17).order(CombinationOrder.COOL_LEX), 1);
    checkLargeRanks(new CoolLexCombinations<Integer>(20, Domain.of(range(10)).multiplicity(20)), 2);
    checkLargeRanks(Domain.of(range(60)).choose(30).order(CombinationOrder.COOL_LEX), 3);
  }

  @Test
  public void largePermutationRanks() {
    checkLargeRanks(Domain.of(values(new int[]{5, 5, 5, 5})).arrange(20).order(PermutationOrder.COOL_LEX), 4);
    checkLargeRanks(Domain.of(range(15)).arrange(15).order(PermutationOrder.COOL_LEX), 5);
    // c(62, 31) is close to the largest size a long can hold.
    checkLargeRanks(Domain.of(values(new int[]{31, 31})).arrange(62).order(PermutationOrder.COOL_LEX), 6);
    assertEquals(465428353255261088L, Domain.of(values(new int[]{31, 31})).arrange(62).order(PermutationOrder.COOL_LEX).longSize());
    checkLargeRanks(Domain.of(values(new int[]{1, 2, 3, 4, 5, 3, 1})).arrange(19).order(PermutationOrder.COOL_LEX), 7);
  }
}
