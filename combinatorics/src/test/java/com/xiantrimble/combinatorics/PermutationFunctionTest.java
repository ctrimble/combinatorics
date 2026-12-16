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

import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedClass;
import org.junit.jupiter.params.provider.MethodSource;

@ParameterizedClass
@MethodSource("parameters")
public class PermutationFunctionTest {
  public static List<Object[]> parameters() {
    return Arrays.asList(new Object[][]{
        {2, new int[]{0, 2}, 0, 1, 0},
        {2, new int[]{0, 2}, 1, 2, 1},
        {2, new int[]{0, 2}, 0, 2, 1},
        {2, new int[]{2, 0}, 0, 2, 1},
        {2, new int[]{1, 1}, 0, 2, 2},
        {1, new int[]{1, 1}, 0, 2, 2},
        {1, new int[]{1, 0}, 0, 2, 1},
        {0, new int[]{1, 0}, 0, 2, 1},
        {0, new int[]{0, 0}, 0, 2, 1}
    });
  }
  private int k;
  private int[] m;
  private int offset;
  private int length;
  private long expected;

  public PermutationFunctionTest(int k, int[] m, int offset, int length, long expected) {
    this.k = k;
    this.m = m;
    this.offset = offset;
    this.length = length;
    this.expected = expected;
  }

  @Test
  public void checkResult() {
    assertEquals(expected, Counts.p(k, m, offset, length), "the correct permutations were returned");

    if(offset == 0 && length == m.length) {
      assertEquals(expected, Counts.p(k, m), "the correct permutations were returned without offset and length");
    }
  }

  @Test
  public void checkCompareGreaterThan() {
    assertEquals(1, Counts.compareP(k, m, offset, length, expected - 1), "greater is bounded properly");

    if(offset == 0 && length == m.length) {
      assertEquals(1, Counts.compareP(k, m, offset, length, expected - 1), "greater is bounded properly without offset and length");
    }
  }

  @Test
  public void checkCompareLessThan() {
    assertEquals(-1, Counts.compareP(k, m, offset, length, expected + 1), "less than is bounded properly");

    if(offset == 0 && length == m.length) {
      assertEquals(-1, Counts.compareP(k, m, offset, length, expected + 1), "greater is bounded properly without offset and length");
    }
  }

  @Test
  public void checkCompareEqualTo() {
    assertEquals(0, Counts.compareP(k, m, offset, length, expected), "equality is correct");

    if(offset == 0 && length == m.length) {
      assertEquals(0, Counts.compareP(k, m, offset, length, expected), "greater is bounded properly without offset and length");
    }
  }
}
