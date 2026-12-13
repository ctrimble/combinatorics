/*
 * Copyright (C) 2026 Christian Trimble (xiantrimble@gmail.com)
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
package com.xiantrimble.combinatorics.cli;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.xiantrimble.combinatorics.Combinatoric;
import com.xiantrimble.combinatorics.CombinatoricFactory;

class CountsTest {

  @Test
  void matchesKnownValues() {
    assertEquals(BigInteger.valueOf(10), Counts.combinations(3, new int[]{1, 1, 1, 1, 1}));
    assertEquals(BigInteger.valueOf(60), Counts.permutations(3, new int[]{1, 1, 1, 1, 1}));
    assertEquals(BigInteger.valueOf(3), Counts.permutations(3, new int[]{2, 1}));
    assertEquals(BigInteger.valueOf(2), Counts.combinations(2, new int[]{2, 1}));
    assertEquals(BigInteger.ONE, Counts.combinations(0, new int[]{3}));
    assertEquals(new BigInteger("51090942171709440000"),
        Counts.permutations(21, ones(21)));
  }

  @Test
  void matchesTheLibraryForSmallMultisets() {
    int[][] multisets = {{1}, {1, 1, 1, 1}, {2, 1}, {3, 2, 1}, {4, 3, 2, 1}, {2, 2, 2}, {5}, {1, 3, 1, 2}};
    for(int[] multiplicities : multisets) {
      Integer[] domain = domain(multiplicities);
      for(int k = 0; k <= domain.length; k++) {
        Combinatoric<Integer> combinations = CombinatoricFactory.createCombinations(k, domain);
        Combinatoric<Integer> permutations = CombinatoricFactory.createPermutations(k, domain);
        assertEquals(BigInteger.valueOf(count(combinations)), Counts.combinations(k, multiplicities),
            "combinations k=" + k);
        assertEquals(BigInteger.valueOf(count(permutations)), Counts.permutations(k, multiplicities),
            "permutations k=" + k);
      }
    }
  }

  private static long count(Combinatoric<Integer> combinatoric) {
    long count = 0;
    for(Integer[] ignored : combinatoric) {
      count++;
    }
    return count;
  }

  private static Integer[] domain(int[] multiplicities) {
    List<Integer> domain = new ArrayList<>();
    for(int i = 0; i < multiplicities.length; i++) {
      for(int j = 0; j < multiplicities[i]; j++) {
        domain.add(i);
      }
    }
    return domain.toArray(new Integer[0]);
  }

  private static int[] ones(int n) {
    int[] ones = new int[n];
    java.util.Arrays.fill(ones, 1);
    return ones;
  }
}
