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
 * The combinations of a domain in Eades–McKay order, a Gray code with the strong minimal
 * change property: each step exchanges one element for another, and no element of the
 * combination lies between the two.  Knuth calls these transitions homogeneous.
 *
 * <p>
 * The order is from Peter Eades and Brendan McKay, "An algorithm for generating subsets of
 * fixed size with a strong minimal change property", <i>Information Processing Letters</i>
 * 19 (1984), 131–133, and is {@code E(s, t)} in Knuth, <i>The Art of Computer
 * Programming</i>, Volume 4A, section 7.2.1.3.  For the {@code t} combinations of
 * {@code n = s + t} values, written as bit strings with the largest value first,
 *
 * <pre>
 * E(s, t) = 0E(s-1, t), 10E<sup>R</sup>(s-1, t-1), 11E(s, t-2),
 * </pre>
 *
 * where {@code R} reverses a sequence, a sequence with {@code s = 0} or {@code t = 0} has
 * one string, and a sequence with a negative argument is empty.  The order starts with the
 * {@code t} smallest values and ends with the {@code t} largest.
 *
 * <p>
 * Domains without like elements and domains where every value can repeat {@code k} times
 * are supported.  Combinations with repetition are mapped to combinations of
 * {@code n + k - 1} values by {@code x[i] = c[i] + i}, so each step changes one element of
 * the combination without passing another element.  Restricted repetition, where a value
 * can repeat more than once but fewer than {@code k} times, throws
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
public class EadesMcKayCombinations<T> extends TopDownGrayCombinations<T> {
  /**
   * The kinds of list.  The second and third parts of {@code E} are grouped as
   * {@code G(n - 1, t - 1)} followed by the largest value, where
   * {@code G = 0E^R, 1E}, so every list splits in two parts on its largest value.
   */
  private static final int E = 0;
  private static final int G = 1;
  private static final int E_REVERSED = 2;
  private static final int G_REVERSED = 3;

  /** Indexed by {@code 2 * kind + parity}; the order does not depend on the parity. */
  private static final byte[] PRESENT_FIRST = {
      0, 0, // E
      0, 0, // G
      1, 1, // E reversed
      1, 1 // G reversed
  };

  /** Indexed by {@code 2 * (2 * kind + parity) + present}. */
  private static final byte[] CHILD = {
      E, G, E, G, // E = E, G + top
      E_REVERSED, E, E_REVERSED, E, // G = E reversed, E + top
      E_REVERSED, G_REVERSED, E_REVERSED, G_REVERSED, // E reversed = G reversed + top, E reversed
      E, E_REVERSED, E, E_REVERSED // G reversed = E reversed + top, E
  };

  /**
   * Creates the combinations of length {@code k} over the domain in Eades–McKay order.
   *
   * @param k the length of the combinations.
   * @param domain the elements that make up the combinations.
   * @throws UnsupportedOperationException if the domain has like elements and some value
   *     can repeat fewer than {@code k} times.
   */
  public EadesMcKayCombinations(int k, Domain<T> domain) {
    super(k, domain, "Eades–McKay order", E, PRESENT_FIRST, CHILD);
  }

  /**
   * Creates the combinations of length {@code k} over the domain in Eades–McKay order.
   *
   * @param k the length of the combinations.
   * @param domain the elements that make up the combinations.
   * @throws UnsupportedOperationException if the domain has like elements and some value
   *     can repeat fewer than {@code k} times.
   */
  public EadesMcKayCombinations(int k, T[] domain) {
    this(k, Domain.of(domain));
  }

  /**
   * Returns true if Eades–McKay order is defined for the combinations of length {@code k}
   * over the domain, so the constructor accepts it: every value occurs once, or every value
   * can repeat {@code k} times.
   *
   * @param k the length of the combinations.
   * @param domain the domain.
   * @return true if {@link EadesMcKayCombinations} supports the domain.
   */
  public static boolean supports(int k, Domain<?> domain) {
    return isSupported(k, domain.toMultiplicity());
  }
}
