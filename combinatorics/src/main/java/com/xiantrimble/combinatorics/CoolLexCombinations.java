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
 * The combinations of a domain in cool-lex order, the prefix shift order of Ruskey and
 * Williams.
 *
 * <p>
 * Write a combination as a bitstring with one bit for each position of a sequence, where
 * a one marks a chosen position.  Cool-lex order lists the bitstrings with {@code s} zeros
 * and {@code t} ones by the recursion
 * {@code M(s, t) = M(s - 1, t) 0, rot(M(s, t - 1)) 1}, where {@code rot} moves the first
 * string of a list to its end.  The first string is {@code 1^t 0^s}, so the first
 * combination is the first {@code k} values, and each string after it is the string
 * before it with its shortest prefix that ends in {@code 010} or {@code 011} (or the whole
 * string, if there is no such prefix) rotated one position to the right.  Each step
 * therefore changes one or two elements, and like colexicographic order, the combinations
 * that only use the first values of a domain come first.
 *
 * <p>
 * Two kinds of domain are supported:
 * <ul>
 * <li>When the domain has no like elements, the bitstring has one position for each value
 * and {@code t = k} ones.</li>
 * <li>When every value can repeat {@code k} times, for example with
 * {@link Domain#repetition(int)}, a combination with {@code c[v]} copies of each
 * value {@code v} is written as {@code 1^c[0] 0 1^c[1] 0 ... 0 1^c[n - 1]} (stars and
 * bars), so the bitstring has {@code k} ones and {@code n - 1} zeros for {@code n} unique
 * values.</li>
 * </ul>
 * For other domains, where some value can repeat more than once but fewer than
 * {@code k} times, the constructor throws {@link UnsupportedOperationException}: cool-lex
 * order is not known to extend to them.
 *
 * <p>
 * Ranking uses the closed form of Ruskey and Williams and takes {@code O(k)} steps.
 * Unranking follows the recursion and takes {@code O(s + t)} steps.  Moving to the next or
 * previous combination takes time proportional to the length of the rotated prefix,
 * which is constant on average, and does not allocate.
 *
 * <p>
 * Reference: F. Ruskey and A. Williams, <i>The coolest way to generate combinations</i>,
 * Discrete Mathematics 309 (2009) 5305-5320.
 *
 * @author Christian Trimble
 *
 * @param <T> the type of the elements being combined.
 */
public class CoolLexCombinations<T> extends AbstractIndexedCombinatoric<T> {
  /** True if the domain has like elements, so combinations are written as stars and bars. */
  private final boolean repetition;
  /** The number of zeros in each bitstring, or -1 if there are no combinations. */
  private final int zeros;
  /** {@code binomial[a][j]} is {@code c(a + j, j)}, for up to {@code zeros} and {@code k}. */
  private final long[][] binomial;

  /**
   * Creates the cool-lex combinations of length {@code k} over the domain.
   *
   * @param k the length of the combinations.
   * @param domain the elements that make up the combinations.
   * @throws UnsupportedOperationException if the domain has like elements and some value
   *     can repeat fewer than {@code k} times.
   */
  public CoolLexCombinations(int k, Domain<T> domain) {
    super(k, domain);
    if(!isSupported(k, domainRepetition)) {
      throw new UnsupportedOperationException(
          "Cool-lex combinations are only defined when the domain has no like elements or every value can repeat k times");
    }
    boolean set = true;
    for(int count : domainRepetition) {
      set &= count == 1;
    }
    this.repetition = !set;
    this.zeros = repetition ? distinct - 1 : distinct - k;
    if(zeros < 0) {
      this.binomial = new long[0][];
      return;
    }
    this.binomial = new long[zeros + 1][k + 1];
    for(int a = 0; a <= zeros; a++) {
      for(int j = 0; j <= k; j++) {
        binomial[a][j] = a == 0 || j == 0 ? 1 : binomial[a - 1][j] + binomial[a][j - 1];
      }
    }
  }

  /**
   * Creates the cool-lex combinations of length {@code k} over the domain.
   *
   * @param k the length of the combinations.
   * @param domain the elements that make up the combinations.
   * @throws UnsupportedOperationException if the domain has like elements and some value
   *     can repeat fewer than {@code k} times.
   */
  public CoolLexCombinations(int k, T[] domain) {
    this(k, Domain.of(domain));
  }

  /**
   * Returns true if cool-lex order is defined for the combinations of length {@code k}
   * over the domain, so the constructor accepts it: every value occurs once, or every
   * value can repeat {@code k} times.
   *
   * @param k the length of the combinations.
   * @param domain the elements that make up the combinations.
   * @return true if {@link CoolLexCombinations} supports the domain.
   */
  public static boolean supports(int k, Domain<?> domain) {
    return isSupported(k, domain.toRepetition());
  }

  private static boolean isSupported(int k, int[] repetition) {
    boolean set = true;
    boolean unrestricted = true;
    for(int count : repetition) {
      set &= count == 1;
      unrestricted &= count >= k;
    }
    return set || unrestricted;
  }

  @Override
  protected long computeSize(int k, Domain<T> domain) {
    return Counts.c(k, domain.toRepetition());
  }

  /**
   * The value at position {@code i} of the first combination, where the ones of the
   * bitstring are packed at its start: position {@code i} is a one at bit {@code i + 1}.
   */
  private int packed(int i) {
    return repetition ? 0 : i;
  }

  /** The 1-based bit of the bitstring that holds the one for position {@code i}. */
  private int bit(int[] state, int i) {
    return repetition ? state[i] + i + 1 : state[i] + 1;
  }

  @Override
  protected long rank(int[] state) {
    if(zeros < 0) {
      return -1;
    }
    // the state must be non decreasing, and strictly increasing for a set.
    int step = repetition ? 0 : 1;
    for(int i = 1; i < k; i++) {
      if(state[i] < state[i - 1] + step) {
        return -1;
      }
    }
    // the first one that is not in the leading run of ones.
    int r = 0;
    while(r < k && state[r] == packed(r)) {
      r++;
    }
    if(r == k) {
      return 0;
    }
    // rank = c(c_r, r) - 1 + sum over j > r of (c(c_j - 1, j) - 1), with 1-based j and bits c_j.
    int first = bit(state, r);
    long rank = binomial[first - r - 1][r + 1] - 1;
    for(int i = r + 1; i < k; i++) {
      rank += binomial[bit(state, i) - i - 2][i + 1] - 1;
    }
    return rank;
  }

  @Override
  protected void unrank(long rank, int[] state) {
    // walk the bitstring from its last bit, following M(s, t) = M(s - 1, t) 0, rot(M(s, t - 1)) 1.
    int a = zeros;
    int j = k;
    int bit = zeros + k;
    while(j > 0 && a > 0) {
      long withZero = binomial[a - 1][j];
      if(rank < withZero) {
        a--;
      }
      else {
        rank -= withZero;
        long size = binomial[a][j - 1];
        rank = rank + 1 == size ? 0 : rank + 1;
        j--;
        state[j] = repetition ? bit - j - 1 : bit - 1;
      }
      bit--;
    }
    // the remaining ones fill the first bits.
    for(int i = 0; i < j; i++) {
      state[i] = packed(i);
    }
  }

  @Override
  protected boolean successor(int[] state, int[] scratch) {
    if(zeros <= 0 || k == 0) {
      return false;
    }
    int r = 0;
    while(r < k && state[r] == packed(r)) {
      r++;
    }
    if(r == k) {
      // 1^t 0^s: rotate the whole string, moving every one right.
      for(int i = 0; i < k; i++) {
        state[i]++;
      }
      return true;
    }
    if(r == k - 1 && state[r] == distinct - 1) {
      // 1^(t - 1) 0^s 1 is the last string.
      return false;
    }
    // rotate the prefix that ends one bit after the first 01.
    if(r + 1 < k && bit(state, r + 1) == bit(state, r) + 1) {
      // ...011 becomes 1...01: the leading run grows by the one from bit c_r.
      state[r] = packed(r);
    }
    else {
      // ...010 becomes 0...01: the leading run and the one at c_r move right.
      for(int i = 0; i < r; i++) {
        state[i] = packed(i) + 1;
      }
      state[r]++;
    }
    return true;
  }

  @Override
  protected boolean predecessor(int[] state, int[] scratch) {
    if(zeros <= 0 || k == 0) {
      return false;
    }
    // the shortest prefix of length at least 3 that ends in 01.
    int target = -1;
    for(int i = 0; i < k; i++) {
      int c = bit(state, i);
      boolean afterZero = i == 0 ? c >= 2 : bit(state, i - 1) < c - 1;
      if(c >= 3 && afterZero) {
        target = i;
        break;
      }
    }
    boolean leadingOne = bit(state, 0) == 1;
    if(target < 0) {
      if(leadingOne) {
        // 1^t 0^s is the first string.
        return false;
      }
      target = k;
    }
    // rotate the prefix left, moving its first bit to its end.
    if(leadingOne) {
      // the leading one moves to the end of the prefix, where the prefix ends in a one.
      for(int i = 0; i < target; i++) {
        state[i] = state[i + 1] - (repetition ? 0 : 1);
      }
    }
    else {
      for(int i = 0; i < Math.min(target + 1, k); i++) {
        state[i]--;
      }
    }
    return true;
  }

  /**
   * {@inheritDoc}
   *
   * <p>
   * This walk keeps the length of the leading run of ones between steps, so it finds the
   * prefix to rotate without scanning, and reports a replace for each position that the
   * rotation moves.
   */
  @Override
  protected void walk(long fromIndex, long toIndex, Visitor<? super T> visitor) {
    int[] state = new int[k];
    unrank(fromIndex, state);
    T[] element = toElement(state);
    visitor.initialize(element);
    visitor.visit();
    // the number of positions in the leading run of ones.
    int r = 0;
    while(r < k && state[r] == packed(r)) {
      r++;
    }
    for(long index = fromIndex + 1; index < toIndex; index++) {
      if(r == k) {
        // 1^t 0^s: rotate the whole string, moving every one right.
        for(int i = 0; i < k; i++) {
          state[i]++;
          replace(state, element, i, visitor);
        }
        r = 0;
      }
      else if(r + 1 < k && bit(state, r + 1) == bit(state, r) + 1) {
        // ...011 becomes 1...01: the leading run grows by the one from bit c_r.
        state[r] = packed(r);
        replace(state, element, r, visitor);
        r++;
      }
      else {
        // ...010 becomes 0...01: the leading run and the one at c_r move right.
        for(int i = 0; i < r; i++) {
          state[i] = packed(i) + 1;
          replace(state, element, i, visitor);
        }
        state[r]++;
        replace(state, element, r, visitor);
        r = 0;
      }
      visitor.visit();
    }
  }

  /** Copies the value of a changed position into the element and reports the replace. */
  private void replace(int[] state, T[] element, int i, Visitor<? super T> visitor) {
    T oldValue = element[i];
    element[i] = values[state[i]];
    visitor.replace(element[i], oldValue, i);
  }
}
