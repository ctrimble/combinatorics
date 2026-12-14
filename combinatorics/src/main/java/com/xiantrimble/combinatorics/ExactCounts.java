/**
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
package com.xiantrimble.combinatorics;

import java.math.BigInteger;
import java.util.Arrays;

/**
 * Exact counts of combinations and permutations, in arbitrary precision.  The collections
 * report their size as a {@code long}; these counts let the builder refuse, with a clear
 * message, a configuration with more than {@link Long#MAX_VALUE} elements.
 */
final class ExactCounts {
  private ExactCounts() {
  }

  /**
   * Counts the combinations of length {@code k}: the coefficient of x^k in the product of
   * (1 + x + ... + x^m) over each multiplicity m.
   *
   * @param k the length of the combinations.
   * @param multiplicities how many times each distinct value may be used.
   * @return the number of combinations.
   */
  static BigInteger combinations(int k, int[] multiplicities) {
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
   * Counts the permutations of length {@code k}.  Placing j copies of a value among t + j
   * positions, where the other t positions already hold an arrangement, can be done in
   * C(t + j, j) ways.
   *
   * @param k the length of the permutations.
   * @param multiplicities how many times each distinct value may be used.
   * @return the number of permutations.
   */
  static BigInteger permutations(int k, int[] multiplicities) {
    BigInteger[] ways = start(k);
    for(int m : multiplicities) {
      BigInteger[] next = zeros(k);
      for(int t = 0; t <= k; t++) {
        if(ways[t].signum() == 0) {
          continue;
        }
        BigInteger choose = BigInteger.ONE;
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
    Arrays.fill(values, BigInteger.ZERO);
    return values;
  }
}
