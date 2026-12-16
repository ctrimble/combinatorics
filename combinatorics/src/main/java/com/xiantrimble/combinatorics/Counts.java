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
 * fit; {@link #bigC(int, int...)} and {@link #bigP(int, int...)} return the exact count
 * as a {@link BigInteger}.  A negative {@code k} or multiplicity is rejected with an
 * {@link IllegalArgumentException}.
 *
 * <p>
 * The counts take time and memory in proportion to {@code k}, except when all the values
 * but the one with the most copies hold fewer than {@code k} elements together: then they
 * work over those other values only, so {@code c(Integer.MAX_VALUE, Integer.MAX_VALUE)} is
 * 1 at once.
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
   *     {@link #bigC(int, int...)} for the exact count.
   * @throws IllegalArgumentException if {@code k} or a multiplicity is negative.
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
   *     {@link #bigC(int, int[], int, int)} for the exact count.
   * @throws IllegalArgumentException if {@code k} or a multiplicity is negative.
   */
  public static long c(int k, int[] multiplicity, int from, int to) {
    try {
      return cExact(k, multiplicity, from, to);
    }
    catch(ArithmeticException overflow) {
      throw tooMany("combinations of length " + k, multiplicity, from, to, "bigC", overflow);
    }
  }

  private static long cExact(int k, int[] multiplicity, int from, int to) {
    int[] r = clamp(k, multiplicity, from, to);
    if(r == null) {
      return 0;
    }
    int d = dominant(k, r);
    if(d >= 0) {
      return cAround(k, r, d);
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
   * @throws IllegalArgumentException if {@code k} or a multiplicity is negative.
   */
  public static BigInteger bigC(int k, int... multiplicity) {
    return bigC(k, multiplicity, 0, multiplicity.length);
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
   * @throws IllegalArgumentException if {@code k} or a multiplicity is negative.
   */
  public static BigInteger bigC(int k, int[] multiplicity, int from, int to) {
    int[] r = clamp(k, multiplicity, from, to);
    if(r == null) {
      return BigInteger.ZERO;
    }
    int d = dominant(k, r);
    if(d >= 0) {
      return bigCAround(k, r, d);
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
   * @throws IllegalArgumentException if {@code k} or a multiplicity is negative.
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
   * @throws IllegalArgumentException if {@code k} or a multiplicity is negative.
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
   *     {@link #bigP(int, int...)} for the exact count.
   * @throws IllegalArgumentException if {@code k} or a multiplicity is negative.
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
   *     {@link #bigP(int, int[], int, int)} for the exact count.
   * @throws IllegalArgumentException if {@code k} or a multiplicity is negative.
   */
  public static long p(int k, int[] multiplicity, int from, int to) {
    try {
      return pExact(k, multiplicity, from, to);
    }
    catch(ArithmeticException overflow) {
      throw tooMany("permutations of length " + k, multiplicity, from, to, "bigP", overflow);
    }
  }

  private static long pExact(int k, int[] multiplicity, int from, int to) {
    int[] r = clamp(k, multiplicity, from, to);
    if(r == null) {
      return 0;
    }
    int d = dominant(k, r);
    if(d >= 0) {
      return pAround(k, r, d);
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
   * @throws IllegalArgumentException if {@code k} or a multiplicity is negative.
   */
  public static BigInteger bigP(int k, int... multiplicity) {
    return bigP(k, multiplicity, 0, multiplicity.length);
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
   * @throws IllegalArgumentException if {@code k} or a multiplicity is negative.
   */
  public static BigInteger bigP(int k, int[] multiplicity, int from, int to) {
    int[] r = clamp(k, multiplicity, from, to);
    if(r == null) {
      return BigInteger.ZERO;
    }
    int d = dominant(k, r);
    if(d >= 0) {
      return bigPAround(k, r, d);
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
   * @throws IllegalArgumentException if {@code k} or a multiplicity is negative.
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
   * @throws IllegalArgumentException if {@code k} or a multiplicity is negative.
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
   * one: the whole domain is a single combination, however many elements it has.
   *
   * @param multiplicity how many times each distinct value can appear.
   * @return the number of combinations of every element.
   * @throws IllegalArgumentException if a multiplicity is negative.
   */
  public static long cAll(int... multiplicity) {
    checkMultiplicities(multiplicity, 0, multiplicity.length);
    return 1;
  }

  /**
   * Returns the number of permutations that use every element of a domain.
   *
   * @param multiplicity how many times each distinct value can appear.
   * @return the number of permutations of every element.
   * @throws ArithmeticException if the count is more than {@link Long#MAX_VALUE}; use
   *     {@link #bigP(int, int...)} for the exact count.
   * @throws IllegalArgumentException if a multiplicity is negative.
   */
  public static long pAll(int... multiplicity) {
    checkMultiplicities(multiplicity, 0, multiplicity.length);
    try {
      return pAllExact(multiplicity);
    }
    catch(ArithmeticException overflow) {
      throw tooMany("permutations of every element", multiplicity, 0, multiplicity.length, "bigP", overflow);
    }
  }

  private static long pAllExact(int[] multiplicity) {
    long total = total(multiplicity);
    if(total <= Integer.MAX_VALUE) {
      return pExact((int)total, multiplicity, 0, multiplicity.length);
    }
    // more elements than a length can be: the multinomial coefficient, as the binomial
    // coefficient that places the other values among all the positions, times the
    // permutations of the other values.  Every factor is at most the count.
    int d = 0;
    for(int i = 1; i < multiplicity.length; i++) {
      if(multiplicity[i] > multiplicity[d]) {
        d = i;
      }
    }
    long others = total - multiplicity[d];
    long places = binomial(total, others);
    if(others > Integer.MAX_VALUE) {
      throw new ArithmeticException("more than Long.MAX_VALUE");
    }
    int[] rest = multiplicity.clone();
    rest[d] = 0;
    return Math.multiplyExact(places, pExact((int)others, rest, 0, rest.length));
  }

  /**
   * The exception for a count that is more than {@link Long#MAX_VALUE}, which names the
   * count, the domain's size and the method that gives the exact count.
   */
  private static ArithmeticException tooMany(String what, int[] multiplicity, int from, int to, String exact,
      ArithmeticException cause) {
    long total = 0;
    for(int i = from; i < to; i++) {
      total += multiplicity[i];
    }
    ArithmeticException tooMany = new ArithmeticException("the number of " + what + " of " + (to - from)
        + " distinct values with " + total + " elements in all is more than " + Long.MAX_VALUE + "; use " + exact
        + " for the exact count");
    tooMany.initCause(cause);
    return tooMany;
  }

  /**
   * Copies a range of a multiplicity, with each value clamped to k.
   *
   * @return the clamped range, or null when no result of length k exists.
   */
  private static int[] clamp(int k, int[] multiplicity, int from, int to) {
    if(k < 0) {
      throw new IllegalArgumentException("k must not be negative, but was " + k);
    }
    checkMultiplicities(multiplicity, from, to);
    int[] r = Arrays.copyOfRange(multiplicity, from, to);
    for(int i = 0; i < r.length; i++) {
      r[i] = Math.min(r[i], k);
    }
    if(total(r) < k) {
      return null;
    }
    return r;
  }

  private static void checkMultiplicities(int[] multiplicity, int from, int to) {
    for(int i = from; i < to; i++) {
      if(multiplicity[i] < 0) {
        throw new IllegalArgumentException("multiplicity must not be negative, but was " + multiplicity[i]);
      }
    }
  }

  /**
   * Returns the index of the value with the largest clamped multiplicity when the other
   * values hold fewer than {@code k} elements together, or -1 otherwise.  Then every result
   * is {@code t} copies of the other values, for {@code k - r[d] <= t <= others}, with the
   * rest filled by that value, and the counts need tables only as long as the other values,
   * not as long as {@code k}: {@code c(Integer.MAX_VALUE, Integer.MAX_VALUE)} makes none.
   */
  private static int dominant(int k, int[] r) {
    if(k == 0 || r.length == 0) {
      return -1;
    }
    int d = 0;
    for(int i = 1; i < r.length; i++) {
      if(r[i] > r[d]) {
        d = i;
      }
    }
    return total(r) - r[d] < k ? d : -1;
  }

  /**
   * Counts the combinations of length k around value d, as {@link #dominant(int, int[])}
   * describes: the combinations of the other values of every length from {@code k - r[d]}
   * up.  Every intermediate value is at most the count, so an overflow means the count
   * overflows.
   */
  private static long cAround(int k, int[] r, int d) {
    int others = (int)(total(r) - r[d]);
    int low = k - r[d];
    if(low == 0) {
      // any choice of copies of the other values: every partial product counts some of the
      // combinations.
      long count = 1;
      for(int i = 0; i < r.length; i++) {
        if(i != d) {
          count = Math.multiplyExact(count, r[i] + 1L);
        }
      }
      return count;
    }
    // ways[t] is the number of combinations of length t from the other values seen so far.
    // As in c, only lengths that the remaining values can still fill to low are kept, so
    // every kept count is at most the count.
    long[] ways = new long[others + 1];
    ways[0] = 1;
    int seen = 0;
    int remaining = others;
    for(int i = 0; i < r.length; i++) {
      if(i == d) {
        continue;
      }
      remaining -= r[i];
      int reach = Math.max(0, low - remaining);
      long[] next = new long[others + 1];
      for(int t = 0; t <= seen; t++) {
        if(ways[t] == 0) {
          continue;
        }
        for(int j = Math.max(0, reach - t); j <= r[i]; j++) {
          next[t + j] = Math.addExact(next[t + j], ways[t]);
        }
      }
      seen += r[i];
      ways = next;
    }
    long count = 0;
    for(int t = low; t <= others; t++) {
      count = Math.addExact(count, ways[t]);
    }
    return count;
  }

  /** The exact count of {@link #cAround(int, int[], int)}. */
  private static BigInteger bigCAround(int k, int[] r, int d) {
    int others = (int)(total(r) - r[d]);
    int low = k - r[d];
    if(low == 0) {
      BigInteger count = BigInteger.ONE;
      for(int i = 0; i < r.length; i++) {
        if(i != d) {
          count = count.multiply(BigInteger.valueOf(r[i] + 1L));
        }
      }
      return count;
    }
    BigInteger[] ways = start(others);
    int seen = 0;
    for(int i = 0; i < r.length; i++) {
      if(i == d) {
        continue;
      }
      BigInteger[] next = zeros(others);
      for(int t = 0; t <= seen; t++) {
        if(ways[t].signum() == 0) {
          continue;
        }
        for(int j = 0; j <= r[i]; j++) {
          next[t + j] = next[t + j].add(ways[t]);
        }
      }
      seen += r[i];
      ways = next;
    }
    BigInteger count = BigInteger.ZERO;
    for(int t = low; t <= others; t++) {
      count = count.add(ways[t]);
    }
    return count;
  }

  /**
   * Counts the permutations of length k around value d, as {@link #dominant(int, int[])}
   * describes: the sum, over the number t of positions that the other values take, of the
   * permutations of length t of the other values times the C(k, t) ways to place them.
   * Every intermediate value is at most the count, so an overflow means the count
   * overflows, and the binomial coefficients are checked before the tables are made.
   */
  private static long pAround(int k, int[] r, int d) {
    int others = (int)(total(r) - r[d]);
    int low = k - r[d];
    // C(k, t) for every t that a permutation can have; each is at most the count.
    long[] places = new long[others + 1];
    places[low] = binomial(k, low);
    for(int t = low + 1; t <= others; t++) {
      places[t] = nextPlaces(places[t - 1], k, t);
    }
    // ways[t] is the number of permutations of length t from the other values seen so far.
    // As in p, only lengths that the remaining values can still fill to low are kept, so
    // every kept count, and every binomial coefficient that multiplies one, is at most the
    // count.
    long[] ways = new long[others + 1];
    ways[0] = 1;
    int seen = 0;
    int remaining = others;
    for(int i = 0; i < r.length; i++) {
      if(i == d) {
        continue;
      }
      remaining -= r[i];
      int reach = Math.max(0, low - remaining);
      long[] next = new long[others + 1];
      for(int t = 0; t <= seen; t++) {
        if(ways[t] == 0 || t + r[i] < reach) {
          continue;
        }
        long choose = 1; // C(t + j, j)
        for(int j = 0; j <= r[i]; j++) {
          if(j > 0) {
            choose = nextBinomial(choose, t + j, j);
          }
          if(t + j >= reach) {
            next[t + j] = Math.addExact(next[t + j], Math.multiplyExact(ways[t], choose));
          }
        }
      }
      seen += r[i];
      ways = next;
    }
    long count = 0;
    for(int t = low; t <= others; t++) {
      count = Math.addExact(count, Math.multiplyExact(ways[t], places[t]));
    }
    return count;
  }

  /** The exact count of {@link #pAround(int, int[], int)}. */
  private static BigInteger bigPAround(int k, int[] r, int d) {
    int others = (int)(total(r) - r[d]);
    int low = k - r[d];
    BigInteger[] ways = start(others);
    int seen = 0;
    for(int i = 0; i < r.length; i++) {
      if(i == d) {
        continue;
      }
      BigInteger[] next = zeros(others);
      for(int t = 0; t <= seen; t++) {
        if(ways[t].signum() == 0) {
          continue;
        }
        BigInteger choose = BigInteger.ONE;
        for(int j = 0; j <= r[i]; j++) {
          if(j > 0) {
            choose = choose.multiply(BigInteger.valueOf(t + j)).divide(BigInteger.valueOf(j));
          }
          next[t + j] = next[t + j].add(ways[t].multiply(choose));
        }
      }
      seen += r[i];
      ways = next;
    }
    BigInteger count = BigInteger.ZERO;
    BigInteger places = BigInteger.ONE; // C(k, t)
    for(int t = 1; t <= low; t++) {
      places = places.multiply(BigInteger.valueOf(k - t + 1L)).divide(BigInteger.valueOf(t));
    }
    for(int t = low; t <= others; t++) {
      if(t > low) {
        places = places.multiply(BigInteger.valueOf(k - t + 1L)).divide(BigInteger.valueOf(t));
      }
      count = count.add(ways[t].multiply(places));
    }
    return count;
  }

  /**
   * Returns C(n, j) given C(n, j - 1), without an intermediate value larger than the result,
   * as {@link #nextBinomial(long, int, int)} does: j divides previous * (n - j + 1).
   */
  private static long nextPlaces(long previous, long n, int j) {
    long g = gcd(previous, j);
    return Math.multiplyExact(previous / g, (n - j + 1) / (j / g));
  }

  /**
   * Returns C(n, j) for {@code j <= n}, starting from the smaller of j and n - j so that
   * every intermediate value is at most the result.
   *
   * @throws ArithmeticException if the result is more than {@link Long#MAX_VALUE}.
   */
  private static long binomial(long n, long j) {
    long m = Math.min(j, n - j);
    long result = 1;
    for(long i = 1; i <= m; i++) {
      long g = gcd(result, i);
      result = Math.multiplyExact(result / g, (n - i + 1) / (i / g));
    }
    return result;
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
