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
 * The combinations of a domain in revolving door order, a Gray code in which each
 * combination differs from the one before it by exchanging one element for another.
 * Like elements in the domain are supported: each unique value is used at most as many
 * times as it occurs in the domain, so this is a minimal change order for the
 * combinations of a multiset.
 *
 * <p>
 * For a domain without like elements this is the revolving door order of Knuth, <i>The Art
 * of Computer Programming</i>, Volume 4A, section 7.2.1.3, defined by the reflected
 * recursion {@code R(n, k) = R(n - 1, k), reverse(R(n - 1, k - 1)) + a[n - 1]}.  For a
 * multiset the same recursion runs over the number of copies {@code t} of the last unique
 * value: the combinations with {@code t} copies come after those with {@code t - 1}
 * copies, and they are listed in reverse when {@code t} is odd.  Moving from one group to
 * the next adds one copy of the last value and removes one smaller element, and within a
 * group the order is the same recursion on the smaller values.
 *
 * <p>
 * Each combination is listed in domain order.  Ranking and unranking take
 * {@code O(n + k)} steps for {@code n} unique values, and moving to the next or previous
 * combination takes {@code O(n + k)} steps without allocating.
 *
 * @author Christian Trimble
 *
 * @param <T> the type of the elements being combined.
 */
final class RevolvingDoorCombinations<T> extends AbstractIndexedCombinatoric<T> {
  /** The repetition of each unique value. */
  private final int[] m;
  /**
   * {@code count[v][s]} is the number of combinations of length {@code s} that only use
   * the unique values with indices less than {@code v}.  Entries that are never used can
   * overflow, but they are computed with exact long arithmetic modulo 2<sup>64</sup>, so
   * every entry that is used is exact.
   */
  private final long[][] count;
  /**
   * {@code cumulative[v][s]} is the sum of {@code count[v][0..s]}, modulo 2<sup>64</sup>.
   * The number of combinations in the groups before {@code t} copies of value {@code v}
   * is a difference of two entries, which is exact.
   */
  private final long[][] cumulative;
  /** {@code capacity[v]} is the number of domain elements with indices less than {@code v}. */
  private final int[] capacity;

  /**
   * Creates the revolving door combinations of length {@code k} over the domain.
   *
   * @param k the length of the combinations.
   * @param domain the elements that make up the combinations.
   */
  RevolvingDoorCombinations(int k, Domain<T> domain) {
    super(k, domain);
    this.m = domainRepetition;
    this.count = new long[distinct + 1][k + 1];
    this.cumulative = new long[distinct + 1][k + 1];
    this.capacity = new int[distinct + 1];
    count[0][0] = 1;
    for(int v = 0; v < distinct; v++) {
      capacity[v + 1] = capacity[v] + m[v];
      for(int s = 0; s <= k; s++) {
        long total = 0;
        for(int t = 0; t <= m[v] && t <= s; t++) {
          total += count[v][s - t];
        }
        count[v + 1][s] = total;
      }
    }
    for(int v = 0; v <= distinct; v++) {
      long sum = 0;
      for(int s = 0; s <= k; s++) {
        sum += count[v][s];
        cumulative[v][s] = sum;
      }
    }
  }

  /**
   * Creates the revolving door combinations of length {@code k} over the domain.
   *
   * @param k the length of the combinations.
   * @param domain the elements that make up the combinations.
   */
  RevolvingDoorCombinations(int k, T[] domain) {
    this(k, Domain.of(domain));
  }

  @Override
  protected boolean isCombination() {
    return true;
  }

  @Override
  protected long computeSize(int k, Domain<T> domain) {
    return Counts.c(k, domain.multiplicities());
  }

  /**
   * The number of combinations of length {@code s} over the values below {@code v} that
   * come before the group with {@code t} copies of value {@code v}.
   */
  private long groupOffset(int v, int s, int t) {
    return cumulative[v][s] - cumulative[v][s - t];
  }

  @Override
  protected long rank(int[] state) {
    // the number of copies of each value, validating the state.
    int[] copies = new int[distinct];
    for(int j = 0; j < k; j++) {
      int v = state[j];
      if(j > 0 && v < state[j - 1]) {
        return -1;
      }
      if(++copies[v] > m[v]) {
        return -1;
      }
    }
    // rank = offset + sign * (the rank of the remaining prefix in its group).
    long offset = 0;
    boolean negative = false;
    int s = k;
    for(int v = distinct - 1; v >= 0; v--) {
      int t = copies[v];
      long position = groupOffset(v, s, t);
      if((t & 1) == 1) {
        position += count[v][s - t] - 1;
      }
      offset = negative ? offset - position : offset + position;
      negative ^= (t & 1) == 1;
      s -= t;
    }
    return offset;
  }

  @Override
  protected void unrank(long rank, int[] state) {
    int s = k;
    int p = k;
    for(int v = distinct - 1; v >= 0; v--) {
      int t = Math.max(0, s - capacity[v]);
      long size;
      while(rank >= (size = count[v][s - t])) {
        rank -= size;
        t++;
      }
      if((t & 1) == 1) {
        rank = size - 1 - rank;
      }
      s -= t;
      for(int c = 0; c < t; c++) {
        state[--p] = v;
      }
    }
  }

  /**
   * Builds the first combination group by group, as {@link #step(int[], int[], boolean)}
   * does, without the counts, which saturate when there are more than
   * {@link Long#MAX_VALUE} combinations.
   */
  @Override
  protected void first(int[] state) {
    int remaining = k;
    boolean reversed = false;
    int p = k;
    for(int v = distinct - 1; v >= 0; v--) {
      int c = reversed ? Math.min(m[v], remaining) : Math.max(0, remaining - capacity[v]);
      reversed ^= (c & 1) == 1;
      remaining -= c;
      for(; c > 0; c--) {
        state[--p] = v;
      }
    }
  }

  /**
   * The scratch array holds the copies of each value, then the remaining length below each
   * value and finally the direction of the list below each value.
   */
  @Override
  protected int[] newScratch() {
    return new int[3 * distinct];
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
   * list of combinations over the values up to {@code v} is the concatenation of its
   * groups, one for each number of copies of {@code v}.  The step changes the number of
   * copies of the smallest value whose group can change, then moves the values below it
   * to the start of their new group.
   */
  private boolean step(int[] state, int[] scratch, boolean backward) {
    if(distinct == 0) {
      return false;
    }
    int[] copies = scratch;
    int base = distinct;
    int dir = 2 * distinct;
    // the copies of each value.
    Arrays.fill(copies, 0, distinct, 0);
    for(int j = 0; j < k; j++) {
      copies[state[j]]++;
    }
    // the length and direction of the list over the values up to v.
    int s = k;
    int reversed = backward ? 1 : 0;
    for(int v = distinct - 1; v > 0; v--) {
      scratch[base + v] = s;
      scratch[dir + v] = reversed;
      int t = copies[v];
      reversed ^= t & 1;
      s -= t;
    }
    for(int v = 1; v < distinct; v++) {
      int length = scratch[base + v];
      int down = scratch[dir + v];
      int t = copies[v] + (down == 1 ? -1 : 1);
      if(t < 0 || t > m[v] || t > length || length - t > capacity[v]) {
        continue;
      }
      copies[v] = t;
      // the first combination of the group, in the group's direction.
      boolean groupReversed = (down ^ (t & 1)) == 1;
      int remaining = length - t;
      for(int u = v - 1; u >= 0; u--) {
        int c = groupReversed ? Math.min(m[u], remaining) : Math.max(0, remaining - capacity[u]);
        copies[u] = c;
        groupReversed ^= (c & 1) == 1;
        remaining -= c;
      }
      // only the values up to v move, and they fill the first length positions.
      for(int u = 0, p = 0; u <= v; u++) {
        for(int c = copies[u]; c > 0; c--) {
          state[p++] = u;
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
   * This walk keeps the copies of each value, and the length and direction of the list
   * below each value, between steps, so it only recomputes them for the values below the
   * one that changes.  It rewrites the positions of those values and reports the replace
   * for each position that changed.
   */
  @Override
  protected void walk(long fromIndex, long toIndex, Visitor<? super T> visitor) {
    int[] state = new int[k];
    seek(fromIndex, state);
    T[] element = toElement(state);
    visitor.initialize(element);
    visitor.visit();
    if(toIndex - fromIndex == 1) {
      return;
    }
    int[] copies = new int[distinct];
    for(int j = 0; j < k; j++) {
      copies[state[j]]++;
    }
    // the length and direction of the list over the values up to each value.
    int[] length = new int[distinct];
    int[] reversed = new int[distinct];
    for(int v = distinct - 1, s = k, r = 0; v > 0; v--) {
      length[v] = s;
      reversed[v] = r;
      r ^= copies[v] & 1;
      s -= copies[v];
    }
    int[] previous = state.clone();
    int[] changed = new int[k];
    for(long index = fromIndex + 1; index < toIndex; index++) {
      // the smallest value whose group can change.
      int v = 1;
      int t;
      int filled;
      while(true) {
        t = copies[v] + (reversed[v] == 1 ? -1 : 1);
        filled = length[v];
        if(t >= 0 && t <= m[v] && t <= filled && filled - t <= capacity[v]) {
          break;
        }
        v++;
      }
      copies[v] = t;
      // the first combination of the group, in the group's direction.
      int groupReversed = reversed[v] ^ (t & 1);
      int remaining = filled - t;
      for(int u = v - 1; u >= 0; u--) {
        length[u] = remaining;
        reversed[u] = groupReversed;
        int c = groupReversed == 1 ? Math.min(m[u], remaining) : Math.max(0, remaining - capacity[u]);
        copies[u] = c;
        groupReversed ^= c & 1;
        remaining -= c;
      }
      // only the values up to v move, and they fill the first positions.
      for(int u = 0, p = 0; u <= v; u++) {
        for(int c = copies[u]; c > 0; c--) {
          state[p++] = u;
        }
      }
      ChangeWalker.report(previous, state, 0, filled, values, element, changed, visitor);
      visitor.visit();
    }
  }
}
