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
import static org.junit.Assert.fail;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.Test;

/**
 * Checks the long and exact counts in {@link CombMathUtils}.
 */
public class CountingTest {

  @Test
  public void exactCountsMatchKnownValues() {
    assertEquals(BigInteger.valueOf(10), CombMathUtils.exactC(3, 1, 1, 1, 1, 1));
    assertEquals(BigInteger.valueOf(60), CombMathUtils.exactP(3, 1, 1, 1, 1, 1));
    assertEquals(BigInteger.valueOf(3), CombMathUtils.exactP(3, 2, 1));
    assertEquals(BigInteger.valueOf(2), CombMathUtils.exactC(2, 2, 1));
    assertEquals(BigInteger.ONE, CombMathUtils.exactC(0, 3));
    assertEquals(new BigInteger("51090942171709440000"), CombMathUtils.exactP(21, ones(21)));
    assertEquals(new BigInteger("14226520737620288370"), CombMathUtils.exactC(33, ones(67)));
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
        assertEquals("c " + label, combinations, CombMathUtils.c(k, repetition));
        assertEquals("p " + label, permutations, CombMathUtils.p(k, repetition));
        assertEquals("exactC " + label, BigInteger.valueOf(combinations), CombMathUtils.exactC(k, repetition));
        assertEquals("exactP " + label, BigInteger.valueOf(permutations), CombMathUtils.exactP(k, repetition));
      }
    }
  }

  @Test
  public void longCountsMatchExactCountsOrThrow() {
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
        check("c " + label, CombMathUtils.exactC(k, repetition), () -> CombMathUtils.c(length, repetition));
        check("p " + label, CombMathUtils.exactP(k, repetition), () -> CombMathUtils.p(length, repetition));
      }
    }
  }

  @Test
  public void permutationsNoLongerOverflowInTheMiddle() {
    // 40! does not fit in a long, but the count does
    assertEquals(137846528820L, CombMathUtils.p(40, 20, 20));
    assertEquals(2432902008176640000L, CombMathUtils.p(20, ones(20)));
  }

  @Test
  public void countsPastLongMaxValueThrow() {
    assertEquals(7219428434016265740L, CombMathUtils.c(33, ones(66)));
    assertThrows(ArithmeticException.class, () -> CombMathUtils.c(33, ones(67)));
    assertThrows(ArithmeticException.class, () -> CombMathUtils.p(21, ones(21)));
    assertThrows(ArithmeticException.class, () -> CombMathUtils.pAll(ones(21)));
  }

  @Test
  public void comparisonsHandleCountsPastLongMaxValue() {
    assertEquals(1, Integer.signum(CombMathUtils.compareC(33, ones(67), Long.MAX_VALUE)));
    assertEquals(1, Integer.signum(CombMathUtils.compareP(21, ones(21), Long.MAX_VALUE)));
    assertEquals(0, CombMathUtils.compareP(20, ones(20), 2432902008176640000L));
  }

  @Test
  public void edgeCases() {
    assertEquals(0, CombMathUtils.c(-1, 1, 2));
    assertEquals(BigInteger.ZERO, CombMathUtils.exactP(-1, 1, 2));
    assertEquals(1, CombMathUtils.c(0));
    assertEquals(0, CombMathUtils.p(1));
    assertEquals(0, CombMathUtils.c(4, 1, 2));
    assertEquals(1, CombMathUtils.cAll(3, 2, 1));
    assertEquals(60, CombMathUtils.pAll(3, 2, 1));
    assertThrows(IllegalArgumentException.class, () -> CombMathUtils.c(1, 1, -1));
    assertThrows(IllegalArgumentException.class, () -> CombMathUtils.exactP(1, -1));
  }

  private static void check(String label, BigInteger exact, java.util.function.LongSupplier count) {
    if(exact.bitLength() > 63) {
      assertThrows(label, ArithmeticException.class, () -> count.getAsLong());
    }
    else {
      assertEquals(label, exact.longValueExact(), count.getAsLong());
    }
  }

  private static void assertThrows(Class<? extends RuntimeException> type, Runnable action) {
    assertThrows("", type, action);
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
