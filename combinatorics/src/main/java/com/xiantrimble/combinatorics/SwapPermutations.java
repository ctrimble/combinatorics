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
 * The permutations of every element of a domain in swap order, a Gray code in which each
 * permutation differs from the one before it by swapping the elements of two positions.
 * The domain can have any like elements, so this order covers restricted repetition, where
 * {@link ReflectedPermutations} does not.  Only full length permutations are supported:
 * {@code k} must equal the total size of the domain.
 *
 * <p>
 * The order is a reflected product.  Let {@code v} be the first unique value of the
 * domain, with repetition {@code s}, and let {@code t} be the number of other elements.
 * A permutation is the permutation of the other elements, in swap order, together with a
 * bit string of length {@code s + t} that marks the positions of {@code v} with 0 and the
 * positions of the other elements with 1.  The bit strings are listed in the homogeneous
 * order of Eades and McKay (Knuth, <i>The Art of Computer Programming</i>, Volume 4A,
 * section 7.2.1.3), where each bit string differs from the one before it by moving one 1
 * across a run of 0s.  Permutations are grouped by the permutation of the other elements,
 * and the bit strings are listed in reverse in every second group.  Moving a 1 across a
 * run of 0s swaps an element with a copy of {@code v}, and the last bit string of one
 * group is the first bit string of the next group, so every step is one swap.  The first
 * permutation lists the values in domain order.
 *
 * <p>
 * The rank of a permutation is the rank of the permutation of the other elements, times
 * the number of bit strings, plus the rank of its bit string, reflected in odd groups.
 * Ranking and unranking take {@code O(n * d)} steps for {@code n} elements with
 * {@code d} unique values, and each step of an iterator takes {@code O(n)} steps without
 * allocating.  This construction does not appear in the literature we checked; Ko and
 * Ruskey (1992) give a swap Gray code for multiset permutations without ranking.
 *
 * <p>
 * When {@code k} is less than the size of the domain, no rankable swap order is known,
 * and the constructor throws {@link UnsupportedOperationException}.
 *
 * @author Christian Trimble
 *
 * @param <T> the type of the elements being permuted.
 */
public class SwapPermutations<T> extends AbstractIndexedCombinatoric<T> {
  /** The number of elements, which is also the length of the permutations. */
  private final int n;
  /**
   * The repetition of each level.  Level {@code l} holds unique value
   * {@code distinct - 1 - l}, so the last level holds the first unique value, which is
   * peeled first.
   */
  private final int[] levelCount;
  /** The number of elements with a level less than or equal to each level. */
  private final int[] levelLength;
  /** The number of bit strings of each level, {@code C(levelLength[l], levelCount[l])}. */
  private final long[] levelSize;
  /** The Eades-McKay order of the bit strings of every level. */
  private final EadesMcKay bitStrings;

  /**
   * Creates the swap order permutations of every element of the domain.
   *
   * @param k the length of the permutations, which must be the total size of the domain.
   * @param domain the elements that make up the permutations.
   * @throws UnsupportedOperationException if {@code k} is not the total size of the domain.
   * @throws ArithmeticException if there are more than {@link Long#MAX_VALUE} permutations.
   */
  public SwapPermutations(int k, Domain<T> domain) {
    super(k, checked(k, domain));
    int[] m = domainRepetition;
    this.n = k;
    this.levelCount = new int[distinct];
    this.levelLength = new int[distinct];
    this.levelSize = new long[distinct];
    int length = 0;
    int column = 0;
    for(int l = 0; l < distinct; l++) {
      levelCount[l] = m[distinct - 1 - l];
      length += levelCount[l];
      levelLength[l] = length;
      column = Math.max(column, Math.min(levelCount[l], length - levelCount[l]));
    }
    this.bitStrings = new EadesMcKay(n, column);
    for(int l = 0; l < distinct; l++) {
      levelSize[l] = bitStrings.choose(levelLength[l], levelCount[l]);
    }
  }

  /**
   * Creates the swap order permutations of every element of the domain.
   *
   * @param k the length of the permutations, which must be the number of elements.
   * @param domain the elements that make up the permutations.
   * @throws UnsupportedOperationException if {@code k} is not the number of elements.
   * @throws ArithmeticException if there are more than {@link Long#MAX_VALUE} permutations.
   */
  public SwapPermutations(int k, T[] domain) {
    this(k, Domain.of(domain));
  }

  /**
   * Returns true if swap order supports the permutations of length {@code k} over the
   * domain, so the constructor accepts it: {@code k} is the total size of the domain.
   *
   * @param k the length of the permutations.
   * @param domain the elements that make up the permutations.
   * @return true if {@link SwapPermutations} supports the domain.
   */
  public static boolean supports(int k, Domain<?> domain) {
    return k == domain.totalSize();
  }

  private static <T> Domain<T> checked(int k, Domain<T> domain) {
    if(!supports(k, domain)) {
      throw new UnsupportedOperationException(
          "Swap order only supports permutations of every element of the domain, k = " + domain.totalSize() + ", not " + k);
    }
    return domain;
  }

  @Override
  protected long computeSize(int k, Domain<T> domain) {
    int[] m = domain.toRepetition();
    int column = 0;
    for(int count : m) {
      column = Math.max(column, count);
    }
    long[][] table = EadesMcKay.binomialTable(k, Math.min(column, k / 2));
    long size = 1;
    int length = 0;
    for(int v = m.length - 1; v >= 0; v--) {
      length += m[v];
      long strings = table[length][Math.min(m[v], length - m[v])];
      if(strings == Long.MAX_VALUE) {
        throw new ArithmeticException("More than Long.MAX_VALUE permutations");
      }
      size = Math.multiplyExact(size, strings);
    }
    return size;
  }

  /**
   * Writes the Eades-McKay rank of the bit string of each level of a state into
   * {@code bitStringRanks}, starting at level 1.  Returns false if the state is not a
   * permutation of the domain.
   */
  private boolean bitStringRanks(int[] state, long[] bitStringRanks, int[] word, int[] bits) {
    int[] counts = new int[distinct];
    for(int p = 0; p < n; p++) {
      int level = distinct - 1 - state[p];
      if(++counts[level] > levelCount[level]) {
        return false;
      }
      word[p] = level;
    }
    int length = n;
    for(int level = distinct - 1; level >= 1; level--) {
      int out = 0;
      for(int p = 0; p < length; p++) {
        int w = word[p];
        if(w == level) {
          bits[p] = 0;
        }
        else {
          bits[p] = 1;
          word[out++] = w;
        }
      }
      bitStringRanks[level] = bitStrings.rank(bits, 0, levelCount[level], out);
      length = out;
    }
    return true;
  }

  @Override
  protected long rank(int[] state) {
    long[] ranks = new long[distinct];
    if(!bitStringRanks(state, ranks, new int[n], new int[n])) {
      return -1;
    }
    long rank = 0;
    for(int level = 1; level < distinct; level++) {
      long size = levelSize[level];
      rank = rank * size + ((rank & 1) == 0 ? ranks[level] : size - 1 - ranks[level]);
    }
    return rank;
  }

  @Override
  protected void unrank(long rank, int[] state) {
    if(distinct == 0) {
      // the empty domain has one permutation, the empty one.
      return;
    }
    long[] ranks = new long[distinct];
    for(int level = distinct - 1; level >= 1; level--) {
      long size = levelSize[level];
      long outer = rank / size;
      long inner = rank - outer * size;
      ranks[level] = (outer & 1) == 0 ? inner : size - 1 - inner;
      rank = outer;
    }
    // build the word over the levels up to each level, in place, from the back.
    int[] bits = new int[n];
    int length = levelCount[0];
    Arrays.fill(state, 0, length, distinct - 1);
    for(int level = 1; level < distinct; level++) {
      int next = levelLength[level];
      bitStrings.unrank(ranks[level], bits, 0, levelCount[level], next - levelCount[level]);
      int q = length;
      int value = distinct - 1 - level;
      for(int p = next - 1; p >= 0; p--) {
        state[p] = bits[p] == 0 ? value : state[--q];
      }
      length = next;
    }
  }

  /** Index of the flag that is 1 when the cache describes the cached state. */
  private static final int VALID = 0;

  /** The start of the cached state. */
  private static final int STATE = 1;

  private int ranksStart() {
    return STATE + n;
  }

  private int parityStart() {
    return ranksStart() + 2 * distinct;
  }

  /**
   * The scratch array caches the last state that a step reached, so consecutive steps do
   * not rank the state again.  It holds a copy of that state, the bit string rank of each
   * level of that state as two ints, and the parity of the rank of the word over the
   * levels up to each level.
   */
  @Override
  protected int[] newScratch() {
    return new int[parityStart() + distinct];
  }

  @Override
  protected boolean successor(int[] state, int[] scratch) {
    return step(state, scratch, true);
  }

  @Override
  protected boolean predecessor(int[] state, int[] scratch) {
    return step(state, scratch, false);
  }

  private static long getLong(int[] scratch, int index) {
    return ((long)scratch[index] << 32) | (scratch[index + 1] & 0xFFFFFFFFL);
  }

  private static void putLong(int[] scratch, int index, long value) {
    scratch[index] = (int)(value >>> 32);
    scratch[index + 1] = (int)value;
  }

  /** Ranks the levels of a state into the scratch array. */
  private void cache(int[] state, int[] scratch) {
    int ranks = ranksStart();
    int parity = parityStart();
    long[] levelRanks = new long[distinct];
    bitStringRanks(state, levelRanks, new int[n], new int[n]);
    // the parity of the rank of the word over levels 0..l; level 0 has one word.
    int p = 0;
    scratch[parity] = 0;
    for(int level = 1; level < distinct; level++) {
      long size = levelSize[level];
      long digit = p == 0 ? levelRanks[level] : size - 1 - levelRanks[level];
      p = (int)((p & size & 1) ^ (digit & 1));
      putLong(scratch, ranks + 2 * level, levelRanks[level]);
      scratch[parity + level] = p;
    }
    System.arraycopy(state, 0, scratch, STATE, n);
    scratch[VALID] = 1;
  }

  /**
   * Moves a state one step forward or back.  The ranks of the words over the levels form
   * a mixed radix counter of reflected digits, so the step changes the bit string of the
   * last level whose digit can move, and that changes the state by one swap.
   */
  private boolean step(int[] state, int[] scratch, boolean forward) {
    if(scratch[VALID] == 0 || !Arrays.equals(state, 0, n, scratch, STATE, STATE + n)) {
      cache(state, scratch);
    }
    int ranks = ranksStart();
    int parity = parityStart();
    int level = distinct - 1;
    long rank = 0;
    long size = 0;
    boolean increase = false;
    for(; level >= 1; level--) {
      size = levelSize[level];
      rank = getLong(scratch, ranks + 2 * level);
      // the bit string rank increases with the digit when the outer rank is even.
      boolean even = scratch[parity + level - 1] == 0;
      increase = even == forward;
      if(increase ? rank < size - 1 : rank > 0) {
        break;
      }
    }
    if(level < 1) {
      return false;
    }
    long next = increase ? rank + 1 : rank - 1;
    int zeros = levelCount[level];
    long positions = bitStrings.swap(Math.min(rank, next), zeros, levelLength[level] - zeros);
    // the two bit positions that differ, as indices into the word over levels 0..level.
    int first = (int)(positions >>> 32);
    int second = (int)positions;
    // map them to positions of the state, which hold values of level at most level.
    int minValue = distinct - 1 - level;
    int index = 0;
    int firstPosition = -1;
    for(int p = 0; p < n; p++) {
      if(state[p] >= minValue) {
        if(index == first) {
          firstPosition = p;
        }
        else if(index == second) {
          int swap = state[firstPosition];
          state[firstPosition] = state[p];
          state[p] = swap;
          scratch[STATE + firstPosition] = state[firstPosition];
          scratch[STATE + p] = state[p];
          break;
        }
        index++;
      }
    }
    putLong(scratch, ranks + 2 * level, next);
    // the rank of the word over each level from this one up changes by one.
    for(int l = level; l < distinct; l++) {
      scratch[parity + l] ^= 1;
    }
    return true;
  }

  /**
   * {@inheritDoc}
   *
   * <p>
   * This walk keeps the bit string rank of each level and the parity of the word over the
   * levels up to each level in local arrays, steps the last level whose digit can move, and
   * reports the interchange that the step makes.  It compares no states and creates no
   * element arrays.
   */
  @Override
  protected void walk(long fromIndex, long toIndex, Visitor<? super T> visitor) {
    int[] state = new int[n];
    unrank(fromIndex, state);
    T[] element = toElement(state);
    visitor.initialize(element);
    visitor.visit();
    if(toIndex - fromIndex == 1) {
      return;
    }
    long[] ranks = new long[distinct];
    int[] parity = new int[distinct];
    bitStringRanks(state, ranks, new int[n], new int[n]);
    for(int level = 1, p = 0; level < distinct; level++) {
      long size = levelSize[level];
      long digit = p == 0 ? ranks[level] : size - 1 - ranks[level];
      p = (int)((p & size & 1) ^ (digit & 1));
      parity[level] = p;
    }
    for(long index = fromIndex + 1; index < toIndex; index++) {
      int level = distinct - 1;
      long rank = 0;
      boolean increase = false;
      for(; level >= 1; level--) {
        rank = ranks[level];
        // the bit string rank increases with the digit when the outer rank is even.
        increase = parity[level - 1] == 0;
        if(increase ? rank < levelSize[level] - 1 : rank > 0) {
          break;
        }
      }
      long next = increase ? rank + 1 : rank - 1;
      int zeros = levelCount[level];
      long positions = bitStrings.swap(Math.min(rank, next), zeros, levelLength[level] - zeros);
      int first = (int)(positions >>> 32);
      int second = (int)positions;
      // the state positions of the two bits, among the positions that hold values of level
      // at most level.
      int minValue = distinct - 1 - level;
      int a = -1;
      int b = -1;
      for(int p = 0, bit = 0; b < 0; p++) {
        if(state[p] >= minValue) {
          if(bit == first) {
            a = p;
          }
          else if(bit == second) {
            b = p;
          }
          bit++;
        }
      }
      int t = state[a];
      state[a] = state[b];
      state[b] = t;
      T value = element[a];
      element[a] = element[b];
      element[b] = value;
      ranks[level] = next;
      for(int l = level; l < distinct; l++) {
        parity[l] ^= 1;
      }
      visitor.interchange(element[a], a, element[b], b);
      visitor.visit();
    }
  }
}
