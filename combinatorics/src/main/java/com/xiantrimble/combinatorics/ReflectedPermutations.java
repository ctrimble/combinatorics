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
 * The permutations of length {@code k} of a domain in reflected order, the Gray code order
 * that reflects lexicographic order.  Permutations are grouped by their first element, in
 * domain order, and the groups alternate direction: the permutations in the second,
 * fourth and later groups are listed in reverse, and the same rule applies to the rest of
 * each permutation within its group.
 *
 * <p>
 * Two kinds of domain are supported, and both give a minimal change order:
 * <ul>
 * <li>When every value can repeat {@code k} times, for example with
 * {@link Domain#repetition(int)}, this is the reflected {@code n}-ary Gray code of
 * Knuth, <i>The Art of Computer Programming</i>, Volume 4A, section 7.2.1.1: each
 * permutation differs from the one before it in one position, by a neighbouring value.</li>
 * <li>When the domain has no like elements, each permutation differs from the one before
 * it in one position or by swapping the elements of two positions.</li>
 * </ul>
 * For other domains, where some value can repeat more than once but fewer than
 * {@code k} times, reflected order is not a Gray code and the constructor throws
 * {@link UnsupportedOperationException}.
 *
 * <p>
 * Ranking and unranking cost the same as {@link LexicographicPermutations}.
 *
 * @author Christian Trimble
 *
 * @param <T> the type of the elements being permuted.
 */
public class ReflectedPermutations<T> extends AbstractIndexedCombinatoric<T> {
  /** The repetition of each unique value. */
  private final int[] m;
  /** Pascal's triangle up to {@code k}. */
  private final long[][] binomial;

  /**
   * Creates the reflected permutations of length {@code k} over the domain.
   *
   * @param k the length of the permutations.
   * @param domain the elements that make up the permutations.
   * @throws UnsupportedOperationException if the domain has like elements and some value
   *     can repeat fewer than {@code k} times.
   */
  public ReflectedPermutations(int k, Domain<T> domain) {
    super(k, domain);
    this.m = domainRepetition;
    if(!isSupported(k, m)) {
      throw new UnsupportedOperationException(
          "Reflected permutations are only a Gray code when the domain has no like elements or every value can repeat k times");
    }
    this.binomial = new long[k + 1][];
    for(int n = 0; n <= k; n++) {
      binomial[n] = new long[n + 1];
      binomial[n][0] = binomial[n][n] = 1;
      for(int r = 1; r < n; r++) {
        binomial[n][r] = binomial[n - 1][r - 1] + binomial[n - 1][r];
      }
    }
  }

  /**
   * Creates the reflected permutations of length {@code k} over the domain.
   *
   * @param k the length of the permutations.
   * @param domain the elements that make up the permutations.
   * @throws UnsupportedOperationException if the domain has like elements and some value
   *     can repeat fewer than {@code k} times.
   */
  public ReflectedPermutations(int k, T[] domain) {
    this(k, Domain.of(domain));
  }

  /**
   * Returns true if reflected order is a Gray code for the permutations of length
   * {@code k} over the domain, so the constructor accepts it: every value occurs once, or
   * every value can repeat {@code k} times.
   *
   * @param k the length of the permutations.
   * @param domain the elements that make up the permutations.
   * @return true if {@link ReflectedPermutations} supports the domain.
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
    return Counts.p(k, domain.toRepetition());
  }

  /**
   * Counts the arrangements of length {@code length} that can be made from the available
   * counts.
   */
  private long arrangements(int length, int[] available, long[] ways) {
    ways[0] = 1;
    for(int s = 1; s <= length; s++) {
      ways[s] = 0;
    }
    for(int v = 0; v < distinct; v++) {
      int a = available[v];
      if(a == 0) {
        continue;
      }
      for(int s = length; s > 0; s--) {
        long total = 0;
        for(int t = 0; t <= a && t <= s; t++) {
          total += binomial[s][t] * ways[s - t];
        }
        ways[s] = total;
      }
    }
    return ways[length];
  }

  @Override
  protected long rank(int[] state) {
    int[] available = m.clone();
    long[] ways = new long[k + 1];
    // rank = offset + sign * (the rank of the remaining suffix in its group).
    long offset = 0;
    boolean negative = false;
    for(int pos = 0; pos < k; pos++) {
      int value = state[pos];
      if(available[value] == 0) {
        return -1;
      }
      long position = 0;
      int group = 0;
      for(int v = 0; v < value; v++) {
        if(available[v] > 0) {
          available[v]--;
          position += arrangements(k - pos - 1, available, ways);
          available[v]++;
          group++;
        }
      }
      available[value]--;
      if((group & 1) == 1) {
        position += arrangements(k - pos - 1, available, ways) - 1;
      }
      offset = negative ? offset - position : offset + position;
      negative ^= (group & 1) == 1;
    }
    return offset;
  }

  @Override
  protected void unrank(long rank, int[] state) {
    int[] available = m.clone();
    long[] ways = new long[k + 1];
    for(int pos = 0; pos < k; pos++) {
      int group = 0;
      for(int v = 0; v < distinct; v++) {
        if(available[v] == 0) {
          continue;
        }
        available[v]--;
        long count = arrangements(k - pos - 1, available, ways);
        if(rank < count) {
          state[pos] = v;
          if((group & 1) == 1) {
            rank = count - 1 - rank;
          }
          break;
        }
        rank -= count;
        available[v]++;
        group++;
      }
    }
  }

  /**
   * The scratch array holds the available count of each value, then the direction of the
   * list of suffixes at each position.
   */
  @Override
  protected int[] newScratch() {
    return new int[distinct + k];
  }

  @Override
  protected boolean successor(int[] state, int[] scratch) {
    return step(state, scratch, false);
  }

  @Override
  protected boolean predecessor(int[] state, int[] scratch) {
    return step(state, scratch, true);
  }

  /**
   * Moves a state one step forward, or one step back if {@code backward} is true.  The
   * step changes the value of the last position that can move in the direction of its
   * list, then moves the positions after it to the start of their new lists.
   */
  private boolean step(int[] state, int[] scratch, boolean backward) {
    return distinct <= Long.SIZE ? stepWithMask(state, scratch, backward) : stepWithCounts(state, scratch, backward);
  }

  /**
   * {@link #step(int[], int[], boolean)} for up to 64 unique values, which tracks the
   * available values in a bit mask so that a group index is a bit count.
   */
  private boolean stepWithMask(int[] state, int[] scratch, boolean backward) {
    int[] available = scratch;
    int dir = distinct;
    System.arraycopy(m, 0, available, 0, distinct);
    long mask = distinct == Long.SIZE ? -1L : (1L << distinct) - 1;
    // the direction of the list of suffixes at each position.
    int reversed = backward ? 1 : 0;
    for(int pos = 0; pos < k; pos++) {
      scratch[dir + pos] = reversed;
      int value = state[pos];
      reversed ^= Long.bitCount(mask & ((1L << value) - 1)) & 1;
      if(--available[value] == 0) {
        mask &= ~(1L << value);
      }
    }
    for(int pos = k - 1; pos >= 0; pos--) {
      int value = state[pos];
      if(available[value]++ == 0) {
        mask |= 1L << value;
      }
      int down = scratch[dir + pos];
      long candidates;
      int w;
      if(down == 1) {
        candidates = mask & ((1L << value) - 1);
        if(candidates == 0) {
          continue;
        }
        w = Long.SIZE - 1 - Long.numberOfLeadingZeros(candidates);
      }
      else {
        candidates = value == Long.SIZE - 1 ? 0 : mask & (-1L << (value + 1));
        if(candidates == 0) {
          continue;
        }
        w = Long.numberOfTrailingZeros(candidates);
      }
      // the parity of the group of w decides the direction of the suffixes.
      int suffixReversed = down ^ (Long.bitCount(mask & ((1L << w) - 1)) & 1);
      state[pos] = w;
      if(--available[w] == 0) {
        mask &= ~(1L << w);
      }
      // the first suffix of the group, in its direction.
      for(int p = pos + 1; p < k; p++) {
        int chosen;
        if(suffixReversed == 1) {
          chosen = Long.SIZE - 1 - Long.numberOfLeadingZeros(mask);
          suffixReversed = 1 ^ ((Long.bitCount(mask) - 1) & 1);
        }
        else {
          chosen = Long.numberOfTrailingZeros(mask);
        }
        state[p] = chosen;
        if(--available[chosen] == 0) {
          mask &= ~(1L << chosen);
        }
      }
      return true;
    }
    return false;
  }

  /**
   * {@link #step(int[], int[], boolean)} for any number of unique values.
   */
  private boolean stepWithCounts(int[] state, int[] scratch, boolean backward) {
    int[] available = scratch;
    int dir = distinct;
    System.arraycopy(m, 0, available, 0, distinct);
    // the direction of the list of suffixes at each position.
    boolean reversed = backward;
    for(int pos = 0; pos < k; pos++) {
      scratch[dir + pos] = reversed ? 1 : 0;
      int value = state[pos];
      int group = 0;
      for(int v = 0; v < value; v++) {
        if(available[v] > 0) {
          group++;
        }
      }
      available[value]--;
      reversed ^= (group & 1) == 1;
    }
    for(int pos = k - 1; pos >= 0; pos--) {
      int value = state[pos];
      available[value]++;
      boolean down = scratch[dir + pos] == 1;
      int w = value;
      do {
        w += down ? -1 : 1;
      }
      while(w >= 0 && w < distinct && available[w] == 0);
      if(w < 0 || w >= distinct) {
        continue;
      }
      available[w]--;
      state[pos] = w;
      // the parity of the group of w decides the direction of the suffixes.
      int group = 0;
      for(int v = 0; v < w; v++) {
        if(available[v] > 0) {
          group++;
        }
      }
      boolean suffixReversed = down ^ ((group & 1) == 1);
      for(int p = pos + 1; p < k; p++) {
        int chosen = -1;
        int groups = 0;
        for(int v = 0; v < distinct; v++) {
          if(available[v] > 0) {
            if(chosen < 0 || suffixReversed) {
              chosen = v;
            }
            groups++;
          }
        }
        state[p] = chosen;
        available[chosen]--;
        if(suffixReversed && ((groups - 1) & 1) == 1) {
          suffixReversed = false;
        }
      }
      return true;
    }
    return false;
  }

  /**
   * {@inheritDoc}
   *
   * <p>
   * For up to 64 unique values, this walk keeps the free values in a bit mask and the
   * direction of the list of suffixes at each position between steps, so it only looks at
   * the positions that a step changes and the positions after them.  It changes the value of
   * the last position that can move in the direction of its list, moves the positions after
   * it to the start of their new lists, and reports the change over those positions: a
   * replace, or an interchange when the step swaps two values of a set.  With more unique
   * values it uses the walk of {@link AbstractIndexedCombinatoric}.
   */
  @Override
  protected void walk(long fromIndex, long toIndex, Visitor<? super T> visitor) {
    if(distinct > Long.SIZE) {
      super.walk(fromIndex, toIndex, visitor);
      return;
    }
    int[] state = new int[k];
    unrank(fromIndex, state);
    T[] element = toElement(state);
    visitor.initialize(element);
    visitor.visit();
    if(toIndex - fromIndex == 1) {
      return;
    }
    // when every value can repeat k times, a used value is still free; for a set, it is not.
    boolean exhaust = false;
    for(int count : m) {
      exhaust |= count < k;
    }
    long free = distinct == Long.SIZE ? -1L : (1L << distinct) - 1;
    // the direction of the list of suffixes at each position, 1 when it is reversed.
    int[] reversed = new int[k];
    for(int pos = 0, r = 0; pos < k; pos++) {
      reversed[pos] = r;
      int value = state[pos];
      r ^= Long.bitCount(free & ((1L << value) - 1)) & 1;
      if(exhaust) {
        free &= ~(1L << value);
      }
    }
    int[] previous = state.clone();
    int[] changed = new int[k];
    for(long index = fromIndex + 1; index < toIndex; index++) {
      int pos = k - 1;
      for(; pos >= 0; pos--) {
        int value = state[pos];
        if(exhaust) {
          free |= 1L << value;
        }
        int down = reversed[pos];
        long candidates;
        int w;
        if(down == 1) {
          candidates = free & ((1L << value) - 1);
          if(candidates == 0) {
            continue;
          }
          w = Long.SIZE - 1 - Long.numberOfLeadingZeros(candidates);
        }
        else {
          candidates = value == Long.SIZE - 1 ? 0 : free & (-1L << (value + 1));
          if(candidates == 0) {
            continue;
          }
          w = Long.numberOfTrailingZeros(candidates);
        }
        // the parity of the group of w decides the direction of the suffixes.
        int suffixReversed = down ^ (Long.bitCount(free & ((1L << w) - 1)) & 1);
        state[pos] = w;
        if(exhaust) {
          free &= ~(1L << w);
        }
        // the first suffix of the group, in its direction.
        for(int p = pos + 1; p < k; p++) {
          reversed[p] = suffixReversed;
          int chosen;
          if(suffixReversed == 1) {
            chosen = Long.SIZE - 1 - Long.numberOfLeadingZeros(free);
            suffixReversed = 1 ^ ((Long.bitCount(free) - 1) & 1);
          }
          else {
            chosen = Long.numberOfTrailingZeros(free);
          }
          state[p] = chosen;
          if(exhaust) {
            free &= ~(1L << chosen);
          }
        }
        break;
      }
      ChangeWalker.report(previous, state, pos, k, values, element, changed, visitor);
      visitor.visit();
    }
  }
}
