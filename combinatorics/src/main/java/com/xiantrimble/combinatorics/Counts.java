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

import java.math.BigInteger;
import java.util.Arrays;

/**
 * Counts the combinations and permutations of a domain whose values can repeat.
 *
 * <p>
 * A domain is described by its multiplicities: one entry per distinct value, giving how many
 * times that value can appear in a result, as returned by {@link Domain#multiplicities()}.
 * The {@code c} methods count combinations and the {@code p} methods count permutations.
 * They return a {@code long} and throw {@link ArithmeticException} when the count does not
 * fit; {@link #exactC(int, int...)} and {@link #exactP(int, int...)} return the exact count
 * as a {@link BigInteger}.
 *
 * @author Christian Trimble
 *
 */
public final class Counts {

  private Counts() {
  }

  /**
   * Returns the number of combinations of length {@code k} from a domain's multiplicity.
   *
   * @param k the length of the combinations.
   * @param multiplicity how many times each distinct value can appear.
   * @return the number of combinations of length {@code k}.
   * @throws ArithmeticException if the count is more than {@link Long#MAX_VALUE}; use
   *     {@link #exactC(int, int...)} for the exact count.
   * @throws IllegalArgumentException if a multiplicity is negative.
   */
  public static long c(int k, int... multiplicity) {
    return c(k, multiplicity, 0, multiplicity.length);
  }

  /**
   * Returns the number of combinations of length {@code k} from a range of a domain's
   * multiplicity.
   *
   * @param k the length of the combinations.
   * @param multiplicity how many times each distinct value can appear.
   * @param from the start index (inclusive) of the range to use.
   * @param to the end index (exclusive) of the range to use.
   * @return the number of combinations of length {@code k} from the range.
   * @throws ArithmeticException if the count is more than {@link Long#MAX_VALUE}; use
   *     {@link #exactC(int, int[], int, int)} for the exact count.
   * @throws IllegalArgumentException if a multiplicity is negative.
   */
  public static long c(int k, int[] multiplicity, int from, int to) {
    int[] r = clamp(k, multiplicity, from, to);
    if(r == null) {
      return 0;
    }
    // ways[t] is the number of combinations of length t from the values seen so far.  Only
    // lengths that the remaining values can still fill to k are kept, so every kept count
    // is at most the final count, and an overflow means the final count overflows.
    long remaining = total(r);
    long[] ways = new long[k + 1];
    ways[0] = 1;
    for(int value : r) {
      remaining -= value;
      int low = (int)Math.max(0, k - remaining);
      long[] next = new long[k + 1];
      for(int t = 0; t <= k; t++) {
        if(ways[t] == 0) {
          continue;
        }
        for(int j = Math.max(0, low - t); j <= value && t + j <= k; j++) {
          next[t + j] = Math.addExact(next[t + j], ways[t]);
        }
      }
      ways = next;
    }
    return ways[k];
  }

  /**
   * Returns the exact number of combinations of length {@code k} from a domain's
   * multiplicity.
   *
   * @param k the length of the combinations.
   * @param multiplicity how many times each distinct value can appear.
   * @return the number of combinations of length {@code k}.
   * @throws IllegalArgumentException if a multiplicity is negative.
   */
  public static BigInteger exactC(int k, int... multiplicity) {
    return exactC(k, multiplicity, 0, multiplicity.length);
  }

  /**
   * Returns the exact number of combinations of length {@code k} from a range of a domain's
   * multiplicity.
   *
   * @param k the length of the combinations.
   * @param multiplicity how many times each distinct value can appear.
   * @param from the start index (inclusive) of the range to use.
   * @param to the end index (exclusive) of the range to use.
   * @return the number of combinations of length {@code k} from the range.
   * @throws IllegalArgumentException if a multiplicity is negative.
   */
  public static BigInteger exactC(int k, int[] multiplicity, int from, int to) {
    int[] r = clamp(k, multiplicity, from, to);
    if(r == null) {
      return BigInteger.ZERO;
    }
    // the coefficient of x^k in the product of (1 + x + ... + x^r) over each multiplicity r
    BigInteger[] ways = start(k);
    for(int value : r) {
      BigInteger[] next = zeros(k);
      for(int t = 0; t <= k; t++) {
        if(ways[t].signum() == 0) {
          continue;
        }
        for(int j = 0; j <= value && t + j <= k; j++) {
          next[t + j] = next[t + j].add(ways[t]);
        }
      }
      ways = next;
    }
    return ways[k];
  }

  /**
   * Compares the number of combinations of length {@code k} from a domain's multiplicity
   * against a value.
   *
   * @param k the length of the combinations.
   * @param multiplicity how many times each distinct value can appear.
   * @param value the value to compare the count against.
   * @return a negative integer, zero, or a positive integer if the count is less than,
   *     equal to, or greater than {@code value}.
   */
  public static int compareC(int k, int[] multiplicity, long value) {
    return compareC(k, multiplicity, 0, multiplicity.length, value);
  }

  /**
   * Compares the number of combinations of length {@code k} from a range of a domain's
   * multiplicity against a value.
   *
   * @param k the length of the combinations.
   * @param multiplicity how many times each distinct value can appear.
   * @param from the start index (inclusive) of the range to use.
   * @param to the end index (exclusive) of the range to use.
   * @param value the value to compare the count against.
   * @return a negative integer, zero, or a positive integer if the count is less than,
   *     equal to, or greater than {@code value}.
   */
  public static int compareC(int k, int[] multiplicity, int from, int to, long value) {
    try {
      return Long.compare(c(k, multiplicity, from, to), value);
    }
    catch(ArithmeticException tooMany) {
      return 1;
    }
  }

  /**
   * Returns the number of permutations of length {@code k} from a domain's multiplicity.
   *
   * @param k the length of the permutations.
   * @param multiplicity how many times each distinct value can appear.
   * @return the number of permutations of length {@code k}.
   * @throws ArithmeticException if the count is more than {@link Long#MAX_VALUE}; use
   *     {@link #exactP(int, int...)} for the exact count.
   * @throws IllegalArgumentException if a multiplicity is negative.
   */
  public static long p(int k, int... multiplicity) {
    return p(k, multiplicity, 0, multiplicity.length);
  }

  /**
   * Returns the number of permutations of length {@code k} from a range of a domain's
   * multiplicity.
   *
   * @param k the length of the permutations.
   * @param multiplicity how many times each distinct value can appear.
   * @param from the start index (inclusive) of the range to use.
   * @param to the end index (exclusive) of the range to use.
   * @return the number of permutations of length {@code k} from the range.
   * @throws ArithmeticException if the count is more than {@link Long#MAX_VALUE}; use
   *     {@link #exactP(int, int[], int, int)} for the exact count.
   * @throws IllegalArgumentException if a multiplicity is negative.
   */
  public static long p(int k, int[] multiplicity, int from, int to) {
    int[] r = clamp(k, multiplicity, from, to);
    if(r == null) {
      return 0;
    }
    // ways[t] is the number of permutations of length t from the values seen so far.  As in
    // c, only lengths that can still reach k are kept, so every kept count, and every
    // binomial coefficient that multiplies one, is at most the final count.
    long remaining = total(r);
    long[] ways = new long[k + 1];
    ways[0] = 1;
    for(int value : r) {
      remaining -= value;
      int low = (int)Math.max(0, k - remaining);
      long[] next = new long[k + 1];
      for(int t = 0; t <= k; t++) {
        if(ways[t] == 0 || t + Math.min(value, k - t) < low) {
          continue;
        }
        long choose = 1; // C(t + j, j)
        for(int j = 0; j <= value && t + j <= k; j++) {
          if(j > 0) {
            choose = nextBinomial(choose, t + j, j);
          }
          if(t + j >= low) {
            next[t + j] = Math.addExact(next[t + j], Math.multiplyExact(ways[t], choose));
          }
        }
      }
      ways = next;
    }
    return ways[k];
  }

  /**
   * Returns the exact number of permutations of length {@code k} from a domain's
   * multiplicity.
   *
   * @param k the length of the permutations.
   * @param multiplicity how many times each distinct value can appear.
   * @return the number of permutations of length {@code k}.
   * @throws IllegalArgumentException if a multiplicity is negative.
   */
  public static BigInteger exactP(int k, int... multiplicity) {
    return exactP(k, multiplicity, 0, multiplicity.length);
  }

  /**
   * Returns the exact number of permutations of length {@code k} from a range of a domain's
   * multiplicity.
   *
   * @param k the length of the permutations.
   * @param multiplicity how many times each distinct value can appear.
   * @param from the start index (inclusive) of the range to use.
   * @param to the end index (exclusive) of the range to use.
   * @return the number of permutations of length {@code k} from the range.
   * @throws IllegalArgumentException if a multiplicity is negative.
   */
  public static BigInteger exactP(int k, int[] multiplicity, int from, int to) {
    int[] r = clamp(k, multiplicity, from, to);
    if(r == null) {
      return BigInteger.ZERO;
    }
    // placing j copies of a value among t + j positions, where the other t positions
    // already hold an arrangement, can be done in C(t + j, j) ways
    BigInteger[] ways = start(k);
    for(int value : r) {
      BigInteger[] next = zeros(k);
      for(int t = 0; t <= k; t++) {
        if(ways[t].signum() == 0) {
          continue;
        }
        BigInteger choose = BigInteger.ONE;
        for(int j = 0; j <= value && t + j <= k; j++) {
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

  /**
   * Compares the number of permutations of length {@code k} from a domain's multiplicity
   * against a value.
   *
   * @param k the length of the permutations.
   * @param multiplicity how many times each distinct value can appear.
   * @param value the value to compare the count against.
   * @return a negative integer, zero, or a positive integer if the count is less than,
   *     equal to, or greater than {@code value}.
   */
  public static int compareP(int k, int[] multiplicity, long value) {
    return compareP(k, multiplicity, 0, multiplicity.length, value);
  }

  /**
   * Compares the number of permutations of length {@code k} from a range of a domain's
   * multiplicity against a value.
   *
   * @param k the length of the permutations.
   * @param multiplicity how many times each distinct value can appear.
   * @param from the start index (inclusive) of the range to use.
   * @param to the end index (exclusive) of the range to use.
   * @param value the value to compare the count against.
   * @return a negative integer, zero, or a positive integer if the count is less than,
   *     equal to, or greater than {@code value}.
   */
  public static int compareP(int k, int[] multiplicity, int from, int to, long value) {
    try {
      return Long.compare(p(k, multiplicity, from, to), value);
    }
    catch(ArithmeticException tooMany) {
      return 1;
    }
  }

  /**
   * Returns the number of combinations that use every element of a domain, which is always
   * one: the whole domain is a single combination.
   *
   * @param multiplicity how many times each distinct value can appear.
   * @return the number of combinations of every element.
   * @throws IllegalArgumentException if a multiplicity is negative.
   */
  public static long cAll(int... multiplicity) {
    return c(fullLength(multiplicity), multiplicity);
  }

  /**
   * Returns the number of permutations that use every element of a domain.
   *
   * @param multiplicity how many times each distinct value can appear.
   * @return the number of permutations of every element.
   * @throws ArithmeticException if the count is more than {@link Long#MAX_VALUE}; use
   *     {@link #exactP(int, int...)} for the exact count.
   * @throws IllegalArgumentException if a multiplicity is negative.
   */
  public static long pAll(int... multiplicity) {
    return p(fullLength(multiplicity), multiplicity);
  }

  private static int fullLength(int[] multiplicity) {
    long total = 0;
    for(int value : multiplicity) {
      total += value;
    }
    return Math.toIntExact(total);
  }

  /**
   * Copies a range of a multiplicity, with each value clamped to k.
   *
   * @return the clamped range, or null when no result of length k exists.
   */
  private static int[] clamp(int k, int[] multiplicity, int from, int to) {
    int[] r = Arrays.copyOfRange(multiplicity, from, to);
    for(int i = 0; i < r.length; i++) {
      if(r[i] < 0) {
        throw new IllegalArgumentException("multiplicity must not be negative, but was " + r[i]);
      }
      r[i] = Math.min(r[i], Math.max(k, 0));
    }
    if(k < 0 || total(r) < k) {
      return null;
    }
    return r;
  }

  private static long total(int[] r) {
    long total = 0;
    for(int value : r) {
      total += value;
    }
    return total;
  }

  /**
   * Returns C(n, j) given C(n - 1, j - 1), without an intermediate value larger than the
   * result: j divides previous * n, so dividing out their common factor first leaves j / g
   * dividing n.
   */
  private static long nextBinomial(long previous, int n, int j) {
    long g = gcd(previous, j);
    return Math.multiplyExact(previous / g, n / (j / g));
  }

  private static long gcd(long a, long b) {
    while(b != 0) {
      long t = a % b;
      a = b;
      b = t;
    }
    return a;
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
