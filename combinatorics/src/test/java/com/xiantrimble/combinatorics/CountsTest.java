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
import static org.junit.jupiter.api.Assertions.fail;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * Checks the long and exact counts in {@link Counts}.
 */
public class CountsTest {

  @Test
  public void bigCountsMatchKnownValues() {
    assertEquals(BigInteger.valueOf(10), Counts.bigC(3, 1, 1, 1, 1, 1));
    assertEquals(BigInteger.valueOf(60), Counts.bigP(3, 1, 1, 1, 1, 1));
    assertEquals(BigInteger.valueOf(3), Counts.bigP(3, 2, 1));
    assertEquals(BigInteger.valueOf(2), Counts.bigC(2, 2, 1));
    assertEquals(BigInteger.ONE, Counts.bigC(0, 3));
    assertEquals(new BigInteger("51090942171709440000"), Counts.bigP(21, ones(21)));
    assertEquals(new BigInteger("14226520737620288370"), Counts.bigC(33, ones(67)));
  }

  @Test
  public void countsMatchTheListedResults() {
    int[][] repetitions = {{1}, {1, 1, 1, 1}, {2, 1}, {3, 2, 1}, {4, 3, 2, 1}, {2, 2, 2}, {5}, {1, 3, 1, 2}};
    for(int[] repetition : repetitions) {
      Integer[] values = values(repetition);
      for(int k = 0; k <= values.length + 1; k++) {
        long combinations = Domain.of(values).choose(k).stream().count();
        long permutations = Domain.of(values).arrange(k).stream().count();
        String label = Arrays.toString(repetition) + " k=" + k;
        assertEquals(combinations, Counts.c(k, repetition), "c " + label);
        assertEquals(permutations, Counts.p(k, repetition), "p " + label);
        assertEquals(BigInteger.valueOf(combinations), Counts.bigC(k, repetition), "bigC " + label);
        assertEquals(BigInteger.valueOf(permutations), Counts.bigP(k, repetition), "bigP " + label);
      }
    }
  }

  @Test
  public void longCountsMatchBigCountsOrThrow() {
    List<int[]> repetitions = new ArrayList<>();
    for(int n = 55; n <= 70; n++) {
      repetitions.add(ones(n));
    }
    repetitions.add(new int[]{20, 20});
    repetitions.add(new int[]{30, 30, 30});
    repetitions.add(new int[]{5, 5, 5, 5, 5, 5, 5, 5, 5, 5});
    repetitions.add(new int[]{1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12});
    repetitions.add(new int[]{40, 40, 40, 40, 40});
    for(int[] repetition : repetitions) {
      int total = Arrays.stream(repetition).sum();
      for(int k = 0; k <= total; k++) {
        String label = repetition.length + " values " + Arrays.toString(repetition) + " k=" + k;
        int length = k;
        check("c " + label, Counts.bigC(k, repetition), () -> Counts.c(length, repetition));
        check("p " + label, Counts.bigP(k, repetition), () -> Counts.p(length, repetition));
      }
    }
  }

  @Test
  public void permutationsNoLongerOverflowInTheMiddle() {
    // 40! does not fit in a long, but the count does
    assertEquals(137846528820L, Counts.p(40, 20, 20));
    assertEquals(2432902008176640000L, Counts.p(20, ones(20)));
  }

  @Test
  public void countsPastLongMaxValueThrow() {
    assertEquals(7219428434016265740L, Counts.c(33, ones(66)));
    assertThrows(ArithmeticException.class, () -> Counts.c(33, ones(67)));
    assertThrows(ArithmeticException.class, () -> Counts.p(21, ones(21)));
    assertThrows(ArithmeticException.class, () -> Counts.pAll(ones(21)));
  }

  @Test
  public void comparisonsHandleCountsPastLongMaxValue() {
    assertEquals(1, Integer.signum(Counts.compareC(33, ones(67), Long.MAX_VALUE)));
    assertEquals(1, Integer.signum(Counts.compareP(21, ones(21), Long.MAX_VALUE)));
    assertEquals(0, Counts.compareP(20, ones(20), 2432902008176640000L));
  }

  @Test
  public void edgeCases() {
    assertThrows(IllegalArgumentException.class, () -> Counts.c(-1, 1, 2));
    assertThrows(IllegalArgumentException.class, () -> Counts.bigP(-1, 1, 2));
    assertEquals(1, Counts.c(0));
    assertEquals(0, Counts.p(1));
    assertEquals(0, Counts.c(4, 1, 2));
    assertEquals(1, Counts.cAll(3, 2, 1));
    assertEquals(60, Counts.pAll(3, 2, 1));
    assertThrows(IllegalArgumentException.class, () -> Counts.c(1, 1, -1));
    assertThrows(IllegalArgumentException.class, () -> Counts.bigP(1, -1));
  }

  /** Every count rejects a negative length, as the rest of the API does. */
  @Test
  public void negativeLengthsAreRejected() {
    int[] m = {1, 2};
    assertThrows(IllegalArgumentException.class, () -> Counts.c(-1, m));
    assertThrows(IllegalArgumentException.class, () -> Counts.p(-1, m));
    assertThrows(IllegalArgumentException.class, () -> Counts.bigC(-1, m));
    assertThrows(IllegalArgumentException.class, () -> Counts.bigP(-1, m));
    assertThrows(IllegalArgumentException.class, () -> Counts.c(-1, m, 0, 1));
    assertThrows(IllegalArgumentException.class, () -> Counts.compareC(-1, m, 0));
    assertThrows(IllegalArgumentException.class, () -> Counts.compareP(-1, m, 0));
    assertThrows(IllegalArgumentException.class, () -> Counts.c(Integer.MIN_VALUE));
  }

  /** A length as large as an int does not allocate a table as long as the length. */
  @Test
  public void hugeLengthsWithOneValueThatFillsThem() {
    int max = Integer.MAX_VALUE;
    assertEquals(1, Counts.c(max, max));
    assertEquals(1, Counts.p(max, max));
    assertEquals(BigInteger.ONE, Counts.bigC(max, max));
    assertEquals(BigInteger.ONE, Counts.bigP(max, max));
    // the other values: 0 or 1 copy of the second value, 0 to 5 of the third.
    assertEquals(12, Counts.c(max, max, 1, 5));
    assertEquals(BigInteger.valueOf(12), Counts.bigC(max, max, 1, 5));
    // all copies of the first value, or one copy of the second in any of max positions.
    assertEquals(max + 1L, Counts.p(max, max, 1));
    assertEquals(BigInteger.valueOf(max + 1L), Counts.bigP(max, max, 1));
    // one value fills the length minus one, the other the last position.
    assertEquals(max, Counts.p(max, max - 1, 1));
    // 1 + max + C(max, 2) still fits in a long; one more copy does not.
    long two = 1L + max + (long)max * (max - 1) / 2;
    assertEquals(two, Counts.p(max, max, 2));
    assertThrows(ArithmeticException.class, () -> Counts.p(max, max, 3));
    BigInteger n = BigInteger.valueOf(max);
    BigInteger three = BigInteger.valueOf(two).add(n.multiply(n.subtract(BigInteger.ONE)).multiply(n.subtract(BigInteger.TWO))
        .divide(BigInteger.valueOf(6)));
    assertEquals(three, Counts.bigP(max, max, 3));
    assertEquals(1, Integer.signum(Counts.compareP(max, new int[]{max, 3}, Long.MAX_VALUE)));
  }

  /** Domains where one value can fill the length, counted against a brute-force count. */
  @Test
  public void countsWithAValueThatFillsTheLengthMatchABruteForceCount() {
    int[][] repetitions = {{3, 1}, {6, 1}, {1, 6}, {5, 1, 1}, {7, 2, 1}, {1, 2, 9}, {4, 1, 2}, {8}, {2, 0, 5}};
    for(int[] repetition : repetitions) {
      int total = Arrays.stream(repetition).sum();
      for(int k = 0; k <= total + 1; k++) {
        String label = Arrays.toString(repetition) + " k=" + k;
        long combinations = bruteForce(k, repetition.clone(), 0, false);
        long permutations = bruteForce(k, repetition.clone(), 0, true);
        assertEquals(combinations, Counts.c(k, repetition), "c " + label);
        assertEquals(permutations, Counts.p(k, repetition), "p " + label);
        assertEquals(BigInteger.valueOf(combinations), Counts.bigC(k, repetition), "bigC " + label);
        assertEquals(BigInteger.valueOf(permutations), Counts.bigP(k, repetition), "bigP " + label);
      }
      assertEquals(bruteForce(total, repetition.clone(), 0, true), Counts.pAll(repetition), "pAll " + Arrays.toString(repetition));
    }
  }

  /**
   * Counts the sequences (or, for combinations, the non-decreasing sequences) of length k
   * by trying every value at every position.
   */
  private static long bruteForce(int k, int[] left, int lowest, boolean permutations) {
    if(k == 0) {
      return 1;
    }
    long count = 0;
    for(int v = permutations ? 0 : lowest; v < left.length; v++) {
      if(left[v] > 0) {
        left[v]--;
        count += bruteForce(k - 1, left, v, permutations);
        left[v]++;
      }
    }
    return count;
  }

  /** The counts of every element do not overflow on the way to the total. */
  @Test
  public void fullLengthCountsPastAnIntOfElements() {
    int max = Integer.MAX_VALUE;
    assertEquals(1, Counts.cAll(max, max));
    assertEquals(1, Counts.cAll());
    assertThrows(IllegalArgumentException.class, () -> Counts.cAll(1, -1));
    assertThrows(IllegalArgumentException.class, () -> Counts.pAll(1, -1));
    // max + 1 elements: one copy of the second value in any of max + 1 positions.
    assertEquals(max + 1L, Counts.pAll(max, 1));
    assertEquals(max + 1L, Counts.pAll(1, max));
    assertEquals((max + 2L) * (max + 1L) / 2, Counts.pAll(max, 2));
    assertThrows(ArithmeticException.class, () -> Counts.pAll(max, max));
  }

  private static void check(String label, BigInteger exact, java.util.function.LongSupplier count) {
    if(exact.bitLength() > 63) {
      assertThrows(label, ArithmeticException.class, () -> count.getAsLong());
    }
    else {
      assertEquals(exact.longValueExact(), count.getAsLong(), label);
    }
  }

  private static void assertThrows(Class<? extends RuntimeException> type, Runnable action) {
    assertThrows("", type, action);
  }

  @Test
  public void overflowsNameTheCount() {
    checkOverflow("the number of combinations of length 50 of 100 distinct values with 100 elements in all", "bigC",
        () -> Counts.c(50, ones(100)));
    checkOverflow("the number of permutations of length 21 of 21 distinct values with 21 elements in all", "bigP",
        () -> Counts.p(21, ones(21)));
    checkOverflow("the number of permutations of every element of 3 distinct values with 90 elements in all", "bigP",
        () -> Counts.pAll(30, 30, 30));
    checkOverflow("the number of permutations of every element of 2 distinct values with 4294967294 elements in all",
        "bigP", () -> Counts.pAll(Integer.MAX_VALUE, Integer.MAX_VALUE));
  }

  private static void checkOverflow(String count, String exact, Runnable action) {
    try {
      action.run();
      fail(count + " should overflow");
    }
    catch(ArithmeticException expected) {
      assertEquals(count + " is more than " + Long.MAX_VALUE + "; use " + exact + " for the exact count",
          expected.getMessage());
    }
  }

  private static void assertThrows(String label, Class<? extends RuntimeException> type, Runnable action) {
    try {
      action.run();
    }
    catch(RuntimeException e) {
      if(type.isInstance(e)) {
        return;
      }
      throw e;
    }
    fail(label + " should throw " + type.getSimpleName());
  }

  private static Integer[] values(int[] repetition) {
    List<Integer> values = new ArrayList<>();
    for(int i = 0; i < repetition.length; i++) {
      for(int j = 0; j < repetition[i]; j++) {
        values.add(i);
      }
    }
    return values.toArray(new Integer[0]);
  }

  private static int[] ones(int n) {
    int[] ones = new int[n];
    Arrays.fill(ones, 1);
    return ones;
  }
}
