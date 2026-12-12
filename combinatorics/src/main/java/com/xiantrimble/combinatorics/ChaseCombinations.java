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

/**
 * The combinations of a domain in Chase's sequence, a Gray code in which each step moves one
 * element to a neighbouring value, or two values away over a value that is not in the
 * combination.  Knuth calls this property near-perfect.
 *
 * <p>
 * Chase's sequence is {@code C(s, t)} in Knuth, <i>The Art of Computer Programming</i>,
 * Volume 4A, section 7.2.1.3, generated looplessly there by Algorithm C, and introduced by
 * Phillip J. Chase, "Combination generation and graylex ordering", <i>Congressus
 * Numerantium</i> 69 (1989), 215–242.  For the {@code t} combinations of {@code n = s + t}
 * values, written as bit strings with the largest value first, it is defined with a
 * companion sequence {@code Ĉ(s, t)} by
 *
 * <pre>
 * C(s, t) = 1C(s, t-1), 0Ĉ(s-1, t)    if s + t is odd,
 * C(s, t) = 1C(s, t-1), 0C(s-1, t)    if s + t is even,
 * Ĉ(s, t) = 0C(s-1, t), 1Ĉ(s, t-1)    if s + t is even,
 * Ĉ(s, t) = 0Ĉ(s-1, t), 1Ĉ(s, t-1)    if s + t is odd,
 * </pre>
 *
 * where a sequence with {@code s = 0} or {@code t = 0} has one string.  The sequence starts
 * with the {@code t} largest values.
 *
 * <p>
 * Domains without like elements and domains where every value can repeat {@code k} times
 * are supported.  Combinations with repetition are mapped to combinations of
 * {@code n + k - 1} values by {@code x[i] = c[i] + i}, so each step changes one element of
 * the combination by one or two without passing another element.  Restricted repetition,
 * where a value can repeat more than once but fewer than {@code k} times, throws
 * {@link UnsupportedOperationException}; use {@link #supports(int, Domain)} to check a
 * domain first.
 *
 * <p>
 * Each combination is listed in domain order.  Ranking and unranking take {@code O(n + k)}
 * steps for {@code n} unique values, with a precomputed table of binomial coefficients.
 * Iterators move to the next or previous combination without allocating, and only revisit
 * the levels of the recursion below the one that changes, which is usually a few.
 *
 * @author Christian Trimble
 *
 * @param <T> the type of the elements being combined.
 */
public class ChaseCombinations<T> extends TopDownGrayCombinations<T> {
  /** The kinds of list: C and Ĉ. */
  private static final int C = 0;
  private static final int C_HAT = 1;

  /** Indexed by {@code 2 * kind + parity of s + t}. */
  private static final byte[] PRESENT_FIRST = {
      1, 1, // C
      0, 0 // Ĉ
  };

  /** Indexed by {@code 2 * (2 * kind + parity) + present}. */
  private static final byte[] CHILD = {
      C, C, // C, even
      C_HAT, C, // C, odd
      C, C_HAT, // Ĉ, even
      C_HAT, C_HAT // Ĉ, odd
  };

  /**
   * Creates the combinations of length {@code k} over the domain in Chase's sequence.
   *
   * @param k the length of the combinations.
   * @param domain the elements that make up the combinations.
   * @throws UnsupportedOperationException if the domain has like elements and some value
   *     can repeat fewer than {@code k} times.
   */
  public ChaseCombinations(int k, Domain<T> domain) {
    super(k, domain, "Chase's sequence", C, PRESENT_FIRST, CHILD);
  }

  /**
   * Creates the combinations of length {@code k} over the domain in Chase's sequence.
   *
   * @param k the length of the combinations.
   * @param domain the elements that make up the combinations.
   * @throws UnsupportedOperationException if the domain has like elements and some value
   *     can repeat fewer than {@code k} times.
   */
  public ChaseCombinations(int k, T[] domain) {
    this(k, Domain.of(domain));
  }

  /**
   * Returns true if Chase's sequence is defined for the combinations of length {@code k}
   * over the domain, so the constructor accepts it: every value occurs once, or every value
   * can repeat {@code k} times.
   *
   * @param k the length of the combinations.
   * @param domain the domain.
   * @return true if {@link ChaseCombinations} supports the domain.
   */
  public static boolean supports(int k, Domain<?> domain) {
    return isSupported(k, domain.toMultiplicity());
  }
}
