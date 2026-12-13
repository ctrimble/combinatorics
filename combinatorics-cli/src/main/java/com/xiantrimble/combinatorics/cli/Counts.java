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

import java.math.BigInteger;

/**
 * Exact result counts for a multiset, in arbitrary precision.
 *
 * <p>The library counts results in a {@code long}, which overflows without
 * warning once there are more than {@link Long#MAX_VALUE} results. These
 * counts let the CLI report large totals correctly and refuse to generate
 * sets the library cannot index.
 */
public final class Counts {
  private Counts() {
  }

  /**
   * Counts the k-combinations of a multiset: the coefficient of x^k in the
   * product of (1 + x + ... + x^m) over each multiplicity m.
   *
   * @param k the number of elements in each result.
   * @param multiplicities how many times each distinct element may be used.
   * @return the number of combinations.
   */
  public static BigInteger combinations(int k, int[] multiplicities) {
    BigInteger[] ways = start(k);
    for(int m : multiplicities) {
      BigInteger[] next = zeros(k);
      for(int t = 0; t <= k; t++) {
        if(ways[t].signum() == 0) {
          continue;
        }
        for(int j = 0; j <= m && t + j <= k; j++) {
          next[t + j] = next[t + j].add(ways[t]);
        }
      }
      ways = next;
    }
    return ways[k];
  }

  /**
   * Counts the k-permutations of a multiset. Placing j copies of an element
   * among t + j positions, where the other t positions already hold an
   * arrangement, can be done in C(t + j, j) ways.
   *
   * @param k the number of elements in each result.
   * @param multiplicities how many times each distinct element may be used.
   * @return the number of permutations.
   */
  public static BigInteger permutations(int k, int[] multiplicities) {
    BigInteger[] ways = start(k);
    for(int m : multiplicities) {
      BigInteger[] next = zeros(k);
      for(int t = 0; t <= k; t++) {
        if(ways[t].signum() == 0) {
          continue;
        }
        BigInteger choose = BigInteger.ONE; // C(t + j, j)
        for(int j = 0; j <= m && t + j <= k; j++) {
          if(j > 0) {
            choose = choose.multiply(BigInteger.valueOf(t + j)).divide(BigInteger.valueOf(j));
          }
          next[t + j] = next[t + j].add(ways[t].multiply(choose));
        }
      }
      ways = next;
    }
    return ways[k];
  }

  private static BigInteger[] start(int k) {
    BigInteger[] ways = zeros(k);
    ways[0] = BigInteger.ONE;
    return ways;
  }

  private static BigInteger[] zeros(int k) {
    BigInteger[] values = new BigInteger[k + 1];
    java.util.Arrays.fill(values, BigInteger.ZERO);
    return values;
  }
}
