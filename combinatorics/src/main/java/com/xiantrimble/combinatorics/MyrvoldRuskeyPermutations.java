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

import java.util.Arrays;

/**
 * The permutations of length {@code k} of a domain without like elements, in the order of
 * Myrvold and Ruskey, which is built for ranking and unranking in linear time.
 *
 * <p>
 * The order comes from W. Myrvold and F. Ruskey, "Ranking and unranking permutations in
 * linear time", <i>Information Processing Letters</i> 79(6), 2001, pages 281 to 284.  With
 * {@code n} unique values, a rank {@code r} is written in the mixed radix
 * {@code r = d[n] + n * (d[n-1] + (n - 1) * (d[n-2] + ...))}, where
 * {@code 0 <= d[i] < i}.  Unranking starts from the values in domain order and, for
 * {@code i = n, n - 1, ..., n - k + 1}, swaps position {@code i - 1} with position
 * {@code d[i]}.  The permutation is the last {@code k} positions.  When {@code k = n} this
 * is exactly the paper's {@code unrank1}, and ranking is its {@code rank1}.  For
 * {@code k < n} the same steps stop after {@code k} swaps, which gives a bijection with
 * the {@code n! / (n - k)!} permutations of length {@code k}.
 *
 * <p>
 * Ranking and unranking take {@code O(n)} time, with no counting tables, where
 * lexicographic order needs {@code O(n k)} or more.  The order is not lexicographic and not
 * a Gray code: its first permutation is not the domain in order, and consecutive
 * permutations can differ in up to three positions.  Iteration still does not unrank: when
 * {@code d[n]} changes without a carry, the next permutation exchanges at most three values,
 * which takes {@code O(k)} time.
 *
 * <p>
 * Domains with like elements, including restricted and unrestricted repetition, are not
 * supported when {@code k} is at least two, and the constructor throws
 * {@link UnsupportedOperationException}.  The method
 * relies on every value having its own position in a permutation of the whole domain, and
 * permutations that differ only by exchanging like elements do not fall on a set of mixed
 * radix digits that can be skipped, so there is no sound extension that keeps linear time
 * ranking.
 *
 * @author Christian Trimble
 *
 * @param <T> the type of the elements being permuted.
 */
public class MyrvoldRuskeyPermutations<T> extends AbstractIndexedCombinatoric<T> {

  /**
   * Creates the Myrvold and Ruskey permutations of length {@code k} over the domain.
   *
   * @param k the length of the permutations.
   * @param domain the elements that make up the permutations.
   * @throws UnsupportedOperationException if the domain has like elements and {@code k} is
   *     at least two.
   */
  public MyrvoldRuskeyPermutations(int k, Domain<T> domain) {
    super(k, domain);
    if(!isSupported(domainRepetition)) {
      throw new UnsupportedOperationException("Myrvold and Ruskey order only supports domains without like elements");
    }
  }

  /**
   * Creates the Myrvold and Ruskey permutations of length {@code k} over the domain.
   *
   * @param k the length of the permutations.
   * @param domain the elements that make up the permutations.
   * @throws UnsupportedOperationException if the domain has like elements and {@code k} is
   *     at least two.
   */
  public MyrvoldRuskeyPermutations(int k, T[] domain) {
    this(k, Domain.of(domain));
  }

  /**
   * Returns true if the constructor accepts the domain: every value occurs once, or
   * {@code k} is at most one, so no value can repeat.
   *
   * @param k the length of the permutations.
   * @param domain the elements that make up the permutations.
   * @return true if {@link MyrvoldRuskeyPermutations} supports the domain.
   */
  public static boolean supports(int k, Domain<?> domain) {
    return isSupported(domain.maxRepetition(k).toRepetition());
  }

  /**
   * Checks the repetitions of a domain that is already restricted to {@code k}.
   */
  private static boolean isSupported(int[] repetition) {
    for(int count : repetition) {
      if(count > 1) {
        return false;
      }
    }
    return true;
  }

  @Override
  protected long computeSize(int k, Domain<T> domain) {
    return Counts.p(k, domain.toRepetition());
  }

  @Override
  protected long rank(int[] state) {
    if(k > distinct) {
      return -1;
    }
    return rank(state, new int[2 * distinct]);
  }

  /**
   * The rank1 function of Myrvold and Ruskey, stopped after {@code k} steps, or -1 if the
   * state repeats a value.  The scratch array holds a permutation of the whole domain in
   * {@code [0, n)} and its inverse in {@code [n, 2n)}.
   */
  private long rank(int[] state, int[] scratch) {
    int n = distinct;
    int offset = n - k;
    for(int v = 0; v < n; v++) {
      scratch[n + v] = -1;
    }
    for(int p = 0; p < k; p++) {
      int value = state[p];
      if(scratch[n + value] >= 0) {
        return -1;
      }
      scratch[offset + p] = value;
      scratch[n + value] = offset + p;
    }
    // the unused values fill the other positions.  Their order does not change the rank:
    // no position below n - k is read, and no value there moves back above it.
    for(int v = 0, p = 0; p < offset; v++) {
      if(scratch[n + v] < 0) {
        scratch[p] = v;
        scratch[n + v] = p++;
      }
    }
    // the digits d[n], d[n-1], ... d[n-k+1] are read in that order, and d[n] is the least
    // significant, so the rank is accumulated with the running radix product.
    long rank = 0;
    long radix = 1;
    for(int i = n; i > offset; i--) {
      int s = scratch[i - 1];
      int j = scratch[n + i - 1];
      scratch[i - 1] = scratch[j];
      scratch[j] = s;
      scratch[n + s] = j;
      scratch[n + i - 1] = i - 1;
      rank += radix * s;
      radix *= i;
    }
    return rank;
  }

  @Override
  protected void unrank(long rank, int[] state) {
    unrank(rank, state, new int[distinct]);
  }

  /**
   * The unrank1 function of Myrvold and Ruskey, stopped after {@code k} steps.
   */
  private void unrank(long rank, int[] state, int[] pi) {
    int n = distinct;
    for(int i = 0; i < n; i++) {
      pi[i] = i;
    }
    for(int i = n; i > n - k; i--) {
      int j = (int)(rank % i);
      rank /= i;
      int s = pi[i - 1];
      pi[i - 1] = pi[j];
      pi[j] = s;
    }
    System.arraycopy(pi, n - k, state, 0, k);
  }

  /**
   * The scratch array holds a permutation of the domain and its inverse.
   */
  @Override
  protected int[] newScratch() {
    return new int[2 * distinct];
  }

  /**
   * Adds one to the rank.  The least significant digit {@code d[n]} is the last value of
   * the state.  Changing it from {@code d} to {@code d + 1} composes the permutation with
   * the value exchanges {@code (n-1 d)} and then {@code (n-1 d+1)}, so only when it carries
   * does the step rank and unrank.
   */
  @Override
  protected boolean successor(int[] state, int[] scratch) {
    if(k == 0) {
      return false;
    }
    int top = distinct - 1;
    int d = state[k - 1];
    if(d < top) {
      exchange(state, top, d);
      exchange(state, top, d + 1);
      return true;
    }
    long next = rank(state, scratch) + 1;
    if(next >= size) {
      return false;
    }
    unrank(next, state, scratch);
    return true;
  }

  /**
   * Subtracts one from the rank, the reverse of {@link #successor(int[], int[])}.
   */
  @Override
  protected boolean predecessor(int[] state, int[] scratch) {
    if(k == 0) {
      return false;
    }
    int top = distinct - 1;
    int d = state[k - 1];
    if(d > 0) {
      exchange(state, top, d);
      exchange(state, top, d - 1);
      return true;
    }
    long previous = rank(state, scratch) - 1;
    if(previous < 0) {
      return false;
    }
    unrank(previous, state, scratch);
    return true;
  }

  /**
   * Exchanges the values {@code a} and {@code b} where they occur in the state.
   */
  private void exchange(int[] state, int a, int b) {
    if(a == b) {
      return;
    }
    for(int p = 0; p < k; p++) {
      int value = state[p];
      if(value == a) {
        state[p] = b;
      }
      else if(value == b) {
        state[p] = a;
      }
    }
  }

  /**
   * {@inheritDoc}
   *
   * <p>
   * This walk keeps the position of each value in the permutation, so a step without a
   * carry moves the at most three values it exchanges in constant time, and reports the
   * change at their positions.  A step with a carry unranks, which happens once every
   * {@code n} steps.
   */
  @Override
  protected void walk(long fromIndex, long toIndex, Visitor<? super T> visitor) {
    int[] state = new int[k];
    unrank(fromIndex, state);
    T[] element = toElement(state);
    visitor.initialize(element);
    visitor.visit();
    if(toIndex - fromIndex == 1) {
      return;
    }
    int top = distinct - 1;
    // the position of each value, or -1 if it is not in the permutation.
    int[] where = new int[distinct];
    Arrays.fill(where, -1);
    for(int p = 0; p < k; p++) {
      where[state[p]] = p;
    }
    int[] previous = state.clone();
    int[] changed = new int[Math.max(k, 3)];
    int[] pi = new int[distinct];
    for(long index = fromIndex + 1; index < toIndex; index++) {
      int d = state[k - 1];
      if(d < top) {
        // exchanging the values top and d, then top and d + 1, moves top to d, d to
        // d + 1 and d + 1 to top, or exchanges top and d when d + 1 is top.
        int atTop = where[top];
        int atD = where[d];
        int count = 0;
        if(d + 1 == top) {
          if(atTop >= 0) {
            state[atTop] = d;
            changed[count++] = atTop;
          }
          state[atD] = top;
          changed[count++] = atD;
          where[top] = atD;
          where[d] = atTop;
        }
        else {
          int atNext = where[d + 1];
          if(atTop >= 0) {
            state[atTop] = d;
            changed[count++] = atTop;
          }
          state[atD] = d + 1;
          changed[count++] = atD;
          if(atNext >= 0) {
            state[atNext] = top;
            changed[count++] = atNext;
          }
          where[d] = atTop;
          where[d + 1] = atD;
          where[top] = atNext;
        }
        // sort the at most three positions.
        for(int a = 1; a < count; a++) {
          for(int b = a; b > 0 && changed[b - 1] > changed[b]; b--) {
            int t = changed[b];
            changed[b] = changed[b - 1];
            changed[b - 1] = t;
          }
        }
        ChangeWalker.reportChanged(previous, state, changed, count, values, element, visitor);
      }
      else {
        // d carries into the higher digits.
        unrank(index, state, pi);
        Arrays.fill(where, -1);
        for(int p = 0; p < k; p++) {
          where[state[p]] = p;
        }
        ChangeWalker.report(previous, state, 0, k, values, element, changed, visitor);
      }
      visitor.visit();
    }
  }
}
