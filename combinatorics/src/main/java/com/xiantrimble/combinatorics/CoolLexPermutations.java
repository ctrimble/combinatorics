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
 * The permutations of all of the elements of a domain in cool-lex order, the prefix shift
 * order of Williams.  Like elements are supported, so this lists the permutations of a
 * multiset.
 *
 * <p>
 * The first permutation lists the values in reverse domain order, and each permutation
 * after it moves one element to the front.  Let {@code i} be the length of the longest
 * prefix whose values do not increase, or {@code n - 1} if that is the whole permutation.
 * The element moved to the front is the one at position {@code i + 2} if that position
 * exists and its value is at most the value at position {@code i}, and otherwise the one
 * at position {@code i + 1} (positions are counted from 1).  The last permutation lists
 * every value except one copy of the largest in reverse domain order, followed by the
 * largest value.  For a domain with two unique values this is the cool-lex order of
 * {@link CoolLexCombinations}, written as bitstrings.
 *
 * <p>
 * Only permutations of the whole domain have a cool-lex order, so {@code k} must be the
 * size of the domain.  The constructor throws {@link UnsupportedOperationException} for
 * other lengths, except {@code 0} and lengths larger than the domain, which have one and
 * no permutations in every order.
 *
 * <p>
 * Moving to the next or previous permutation takes time proportional to the length of
 * the shifted prefix and does not allocate.  Williams does not give a ranking, so ranking
 * and unranking use a recursion derived for this class from the successor rule: the
 * permutations that end in the smallest value {@code m} are the order for the domain
 * without one {@code m}, and the permutations that end in each larger value {@code x}
 * appear as one block, which is the order for the domain without one {@code x} rotated by
 * one, inserted just after the permutation that lists the rest of the domain in reverse
 * order followed by {@code x}.  Finding where each block starts walks the smaller values,
 * so ranking and unranking take {@code O(n^2 d)} steps in the worst case for {@code n}
 * elements and {@code d} unique values, rather than the {@code O(n d)} steps of
 * {@link LexicographicPermutations}.
 *
 * <p>
 * Reference: A. Williams, <i>Loopless generation of multiset permutations using a
 * constant number of variables by prefix shifts</i>, Proceedings of the 20th ACM-SIAM
 * Symposium on Discrete Algorithms (SODA 2009) 987-996.
 *
 * @author Christian Trimble
 *
 * @param <T> the type of the elements being permuted.
 */
public class CoolLexPermutations<T> extends AbstractIndexedCombinatoric<T> {
  /** The repetition of each unique value. */
  private final int[] m;
  /** The number of elements in the domain. */
  private final int total;

  /**
   * Creates the cool-lex permutations of length {@code k} over the domain.
   *
   * @param k the length of the permutations: the size of the domain, {@code 0}, or a
   *     length larger than the domain.
   * @param domain the elements that make up the permutations.
   * @throws UnsupportedOperationException if {@code k} is positive and smaller than the
   *     size of the domain.
   */
  public CoolLexPermutations(int k, Domain<T> domain) {
    super(k, domain);
    this.m = domainRepetition;
    this.total = Arrays.stream(m).sum();
    if(!isSupported(k, total)) {
      throw new UnsupportedOperationException(
          "Cool-lex permutations are only defined for permutations of the whole domain, k = " + total);
    }
  }

  /**
   * Creates the cool-lex permutations of length {@code k} over the domain.
   *
   * @param k the length of the permutations: the size of the domain, {@code 0}, or a
   *     length larger than the domain.
   * @param domain the elements that make up the permutations.
   * @throws UnsupportedOperationException if {@code k} is positive and smaller than the
   *     size of the domain.
   */
  public CoolLexPermutations(int k, T[] domain) {
    this(k, Domain.of(domain));
  }

  /**
   * Returns true if the constructor accepts the permutations of length {@code k} over the
   * domain: {@code k} is the size of the domain, {@code 0}, or larger than the domain.
   *
   * @param k the length of the permutations.
   * @param domain the elements that make up the permutations.
   * @return true if {@link CoolLexPermutations} supports the length.
   */
  public static boolean supports(int k, Domain<?> domain) {
    return isSupported(k, Arrays.stream(domain.toRepetition()).sum());
  }

  private static boolean isSupported(int k, int total) {
    return k == 0 || k >= total;
  }

  /**
   * Counts the permutations with the multinomial coefficient, one element at a time, so
   * no intermediate value is larger than the result.
   *
   * @throws ArithmeticException if there are more than {@link Long#MAX_VALUE} permutations.
   */
  @Override
  protected long computeSize(int k, Domain<T> domain) {
    int[] repetition = domain.toRepetition();
    int all = Arrays.stream(repetition).sum();
    if(k == 0) {
      return 1;
    }
    if(k > all) {
      return 0;
    }
    long size = 1;
    int length = 0;
    for(int count : repetition) {
      for(int c = 1; c <= count; c++) {
        length++;
        // size * length / c, which is exact.
        size = Math.addExact(Math.multiplyExact(size / c, length), (size % c) * length / c);
      }
    }
    return size;
  }

  /** {@code size * count / length}, which is exact when the product is a multiple of the length. */
  private static long scale(long size, long count, int length) {
    return (size / length) * count + (size % length) * count / length;
  }

  /**
   * The rank of the first permutation that ends in {@code x}, among the permutations of the
   * multiset with {@code counts}, where {@code x} is larger than the smallest value of the
   * multiset.
   *
   * @param counts the copies of each value in the multiset.
   * @param length the number of elements in the multiset.
   * @param size the number of permutations of the multiset.
   * @param x the last value.
   */
  private long blockStart(int[] counts, int length, long size, int x) {
    // the elements smaller than x.
    int smaller = 0;
    for(int v = 0; v < x; v++) {
      smaller += counts[v];
    }
    // remove the smallest element of the multiset until only one element is smaller than x.
    long start = 1;
    int a = 0;
    while(counts[a] == 0) {
      a++;
    }
    int left = counts[a];
    long current = size;
    for(int j = 0; j + 2 <= smaller; j++) {
      long next = scale(current, left, length - j);
      // the block for x in the multiset without its smallest element, then the blocks for
      // the values between the smallest value and x.
      start += scale(next, counts[x], length - j - 1) + scale(current, smaller - j - left, length - j);
      current = next;
      if(--left == 0) {
        do {
          a++;
        }
        while(counts[a] == 0);
        left = counts[a];
      }
    }
    return start;
  }

  @Override
  protected long rank(int[] state) {
    if(k == 0) {
      return 0;
    }
    int[] counts = new int[distinct];
    for(int j = 0; j < k; j++) {
      if(++counts[state[j]] > m[state[j]]) {
        return -1;
      }
    }
    // build the permutation up from its first element, ranking each prefix among the
    // permutations of its own elements.
    Arrays.fill(counts, 0);
    counts[state[0]] = 1;
    int smallest = state[0];
    long size = 1;
    long rank = 0;
    for(int length = 2; length <= k; length++) {
      int x = state[length - 1];
      counts[x]++;
      size = scale(size, length, counts[x]);
      smallest = Math.min(smallest, x);
      if(x > smallest) {
        long block = scale(size, counts[x], length);
        rank = blockStart(counts, length, size, x) + (rank == 0 ? block - 1 : rank - 1);
      }
      else {
        // the prefix is in the part for the smallest value: add the blocks inserted before it.
        // a block is inserted before the prefix if it follows a permutation of rank below it.
        long before = 0;
        for(int y = x + 1; y < distinct; y++) {
          if(counts[y] == 0) {
            continue;
          }
          long start = blockStart(counts, length, size, y);
          if(start - 1 - before >= rank) {
            break;
          }
          before += scale(size, counts[y], length);
        }
        rank += before;
      }
    }
    return rank;
  }

  @Override
  protected void unrank(long rank, int[] state) {
    if(k == 0) {
      return;
    }
    int[] counts = m.clone();
    long size = this.size;
    for(int length = k; length > 1; length--) {
      int smallest = 0;
      while(counts[smallest] == 0) {
        smallest++;
      }
      int x = smallest;
      long before = 0;
      for(int y = smallest + 1; y < distinct; y++) {
        if(counts[y] == 0) {
          continue;
        }
        long start = blockStart(counts, length, size, y);
        if(start > rank) {
          break;
        }
        long block = scale(size, counts[y], length);
        if(rank < start + block) {
          x = y;
          rank = rank - start + 1 == block ? 0 : rank - start + 1;
          break;
        }
        before += block;
      }
      if(x == smallest) {
        rank -= before;
      }
      state[length - 1] = x;
      size = scale(size, counts[x], length);
      counts[x]--;
    }
    for(int v = 0; v < distinct; v++) {
      if(counts[v] > 0) {
        state[0] = v;
      }
    }
  }

  @Override
  protected boolean successor(int[] a, int[] scratch) {
    int n = k;
    if(n < 2) {
      return false;
    }
    // i is the length of the longest non increasing prefix, at most n - 1.
    int i = 1;
    while(i < n - 1 && a[i - 1] >= a[i]) {
      i++;
    }
    if(i == n - 1 && a[n - 1] >= a[0]) {
      // the last permutation.
      return false;
    }
    int t = i + 2 <= n && a[i - 1] >= a[i + 1] ? i + 2 : i + 1;
    int moved = a[t - 1];
    System.arraycopy(a, 0, a, 1, t - 1);
    a[0] = moved;
    return true;
  }

  @Override
  protected boolean predecessor(int[] a, int[] scratch) {
    int n = k;
    if(n < 2) {
      return false;
    }
    // j is the end of the non increasing run that starts at the second position.
    int j = 2;
    while(j < n && a[j - 1] >= a[j]) {
      j++;
    }
    int t;
    if(j == n) {
      if(a[0] >= a[1]) {
        // the first permutation does not increase.
        return false;
      }
      t = n;
    }
    else {
      t = a[0] <= a[j - 1] ? j + 1 : j;
    }
    int moved = a[0];
    System.arraycopy(a, 1, a, 0, t - 1);
    a[t - 1] = moved;
    return true;
  }

  /**
   * {@inheritDoc}
   *
   * <p>
   * This walk keeps the length of the longest non increasing prefix between steps, as
   * Williams' loopless algorithm does, so it finds the element to move without scanning,
   * and reports the change over the shifted prefix.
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
    int n = k;
    // the length of the longest non increasing prefix, at most n - 1.
    int i = 1;
    while(i < n - 1 && state[i - 1] >= state[i]) {
      i++;
    }
    int[] previous = state.clone();
    int[] changed = new int[n];
    for(long index = fromIndex + 1; index < toIndex; index++) {
      int t = i + 2 <= n && state[i - 1] >= state[i + 1] ? i + 2 : i + 1;
      int moved = state[t - 1];
      int front = state[0];
      System.arraycopy(state, 0, state, 1, t - 1);
      state[0] = moved;
      // a smaller element at the front ends the prefix; otherwise it grows by one.
      i = moved < front ? 1 : Math.min(i + 1, n - 1);
      ChangeWalker.report(previous, state, 0, t, values, element, changed, visitor);
      visitor.visit();
    }
  }
}
