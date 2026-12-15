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
 * The permutations of a domain without like elements in the order of Heap's algorithm,
 * where each permutation differs from the one before it by swapping two positions.
 *
 * <p>
 * Heap's algorithm lists the arrangements of the first {@code m} positions of an array by
 * listing the arrangements of the first {@code m - 1} positions {@code m} times, and
 * swapping position {@code m - 1} with another position between those blocks: with
 * position {@code j} after block {@code j} when {@code m} is even, and with position 0
 * when {@code m} is odd.  This is the form of the algorithm in Sedgewick's survey.  The
 * array starts in domain order, so the first permutation lists the domain in order.
 * <ul>
 * <li>B. R. Heap, <i>Permutations by Interchanges</i>, The Computer Journal 6(3), 1963,
 * pages 293&ndash;294.</li>
 * <li>R. Sedgewick, <i>Permutation Generation Methods</i>, ACM Computing Surveys 9(2),
 * 1977, pages 137&ndash;164.</li>
 * </ul>
 *
 * <h2>Ranking</h2>
 * The rank of a permutation is the number of blocks completed at each level of the
 * recursion, read as a number in the factorial base.  Unranking replays those blocks from
 * the first arrangement, so it needs to know how a complete pass over {@code m} positions
 * moves the array.  For odd {@code m} a pass swaps the first and last positions.  For
 * even {@code m} it moves the elements around a single cycle of all {@code m} positions,
 * which is kept as a rotating buffer, so each block costs constant time.  Ranking and
 * unranking take {@code O(n k)} time for {@code n} values.
 *
 * <h2>Shorter permutations</h2>
 * For {@code k < n}, the permutations of length {@code k} are the last {@code k} positions
 * of the array at every {@code (n - k)!}-th arrangement of Heap's order, when the last
 * {@code k} positions are fixed and the first {@code n - k} positions start a new pass.
 * The array starts with the first {@code k} values in its last {@code k} positions, so
 * the first permutation is the first {@code k} values in domain order.  When {@code k = n}
 * this is Heap's order itself.  Each permutation differs from the one before it by
 * swapping two positions, or by replacing the value of one position with a value it did
 * not use.  This extension is not part of Heap's paper.
 *
 * <h2>Domains with like elements</h2>
 * Heap's algorithm swaps positions without looking at their values, so with like
 * elements it lists the same permutation more than once.  There is no standard way to
 * restrict it to distinct permutations that keeps its structure, so when {@code k > 1},
 * domains with like elements, including restricted and unrestricted repetition, throw
 * {@link UnsupportedOperationException}.  {@link #supports(int, Domain)} checks a domain
 * first.
 *
 * <p>
 * Steps take constant amortized time, besides checking and copying the {@code k} values
 * of the state.  An iterator keeps the counters of the algorithm and the arrangement of
 * the first {@code n - k} positions between steps, and rebuilds them by ranking after it
 * jumps.
 *
 * @author Christian Trimble
 *
 * @param <T> the type of the elements being permuted.
 */
public class HeapPermutations<T> extends AbstractIndexedCombinatoric<T> {
  /** The number of values. */
  private final int n;
  /** The number of positions before the permutation, {@code n - k}. */
  private final int p;
  /**
   * The number of permutations in each block at level {@code m}, {@code (m - 1)! / p!},
   * for {@code p < m <= n}.
   */
  private final long[] weight;

  // the layout of the scratch array.
  /** 1 when the scratch array describes the cached state. */
  private static final int VALID = 0;
  /** How many passes the buffer of the first p positions has rotated, modulo p. */
  private static final int ROTATION = 1;
  /** The start of the counters, indexed by the position that their level swaps. */
  private static final int COUNTERS = 2;
  /** The start of the buffer of the first p positions. */
  private final int buffer;
  /** The start of the copy of the state that the scratch array describes. */
  private final int cache;

  /**
   * Creates the permutations of length {@code k} over the domain, in Heap's order.
   *
   * @param k the length of the permutations.
   * @param domain the elements that make up the permutations.
   * @throws UnsupportedOperationException if the domain has like elements and
   *     {@code k > 1}.
   */
  public HeapPermutations(int k, Domain<T> domain) {
    super(k, domain);
    if(!isSupported(domainRepetition)) {
      throw new UnsupportedOperationException("Heap's order needs a domain without like elements");
    }
    this.n = distinct;
    this.p = Math.max(n - k, 0);
    this.weight = new long[n + 1];
    if(k <= n) {
      long w = 1;
      for(int m = p + 1; m <= n; m++) {
        weight[m] = w;
        w *= m;
      }
    }
    this.buffer = COUNTERS + n;
    this.cache = buffer + p;
  }

  /**
   * Creates the permutations of length {@code k} over the domain, in Heap's order.
   *
   * @param k the length of the permutations.
   * @param domain the elements that make up the permutations.
   * @throws UnsupportedOperationException if the domain has like elements and
   *     {@code k > 1}.
   */
  public HeapPermutations(int k, T[] domain) {
    this(k, Domain.of(domain));
  }

  /**
   * Returns true if {@link HeapPermutations} supports the permutations of length
   * {@code k} over the domain: no value can repeat in a permutation, because the domain
   * has no like elements or {@code k} is at most 1.
   *
   * @param k the length of the permutations.
   * @param domain the elements that make up the permutations.
   * @return true if the constructor accepts the domain.
   */
  public static boolean supports(int k, Domain<?> domain) {
    return isSupported(domain.maxRepetition(k).toRepetition());
  }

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

  /** The first arrangement: the first k values in the last k positions. */
  private int[] firstArrangement() {
    int[] a = new int[n];
    for(int i = 0; i < n; i++) {
      a[i] = i < p ? i + k : i - p;
    }
    return a;
  }

  @Override
  protected long rank(int[] state) {
    if(k > n) {
      return -1;
    }
    int[] a = firstArrangement();
    int[] cycle = new int[n];
    long rank = 0;
    for(int m = n; m > p; m--) {
      int blocks = level(a, cycle, m, -1, state[m - 1 - p]);
      if(blocks < 0) {
        return -1;
      }
      rank += blocks * weight[m];
    }
    return rank;
  }

  @Override
  protected void unrank(long rank, int[] state) {
    int[] a = firstArrangement();
    int[] cycle = new int[n];
    for(int m = n; m > p; m--) {
      level(a, cycle, m, (int)(rank / weight[m]), -1);
      rank %= weight[m];
    }
    System.arraycopy(a, p, state, 0, k);
  }

  /**
   * Replays the blocks of level {@code m} on the first {@code m} positions of the
   * arrangement, either {@code blocks} of them or, when {@code target} is not negative,
   * until position {@code m - 1} holds {@code target}.
   *
   * @return the number of blocks replayed, or -1 if no block puts {@code target} at
   *     position {@code m - 1}.
   */
  private static int level(int[] a, int[] cycle, int m, int blocks, int target) {
    int last = m - 1;
    if((m & 1) == 0) {
      // a pass over the odd m - 1 positions swaps positions 0 and m - 2.
      int pass = m - 2;
      for(int j = 0;; j++) {
        if(target >= 0 ? a[last] == target : j == blocks) {
          return j;
        }
        if(j == last) {
          return -1;
        }
        int t = a[0];
        a[0] = a[pass];
        a[pass] = t;
        t = a[j];
        a[j] = a[last];
        a[last] = t;
      }
    }
    // a pass over the even e = m - 1 positions moves each element one step along the
    // cycle of positions, so the elements are kept in cycle order and the pass rotates
    // which slot is at position 0.
    int e = last;
    if(e == 0) {
      return target < 0 || a[0] == target ? 0 : -1;
    }
    for(int t = 0; t < e; t++) {
      cycle[t] = a[cyclePosition(t, e)];
    }
    int j = 0;
    // the slot at position 0, which is -j modulo e.
    int slot = 0;
    while(target >= 0 ? a[last] != target : j != blocks) {
      if(j == e) {
        return -1;
      }
      j++;
      slot = slot == 0 ? e - 1 : slot - 1;
      int t = cycle[slot];
      cycle[slot] = a[last];
      a[last] = t;
    }
    for(int t = 0, s = slot; t < e; t++) {
      a[cyclePosition(t, e)] = cycle[s];
      if(++s == e) {
        s = 0;
      }
    }
    return j;
  }

  /**
   * The position of the {@code t}-th step of the cycle that a pass of Heap's algorithm over
   * an even number {@code e} of positions moves elements along: 0, then {@code e - 1},
   * {@code e - 2}, then 1, 2 and so on up to {@code e - 3}.
   */
  private static int cyclePosition(int t, int e) {
    switch (t) {
      case 0:
        return 0;
      case 1:
        return e - 1;
      case 2:
        return e - 2;
      default:
        return t - 2;
    }
  }

  /** The inverse of {@link #cyclePosition(int, int)}. */
  private static int cycleStep(int position, int e) {
    if(position == 0) {
      return 0;
    }
    if(position == e - 1) {
      return 1;
    }
    if(position == e - 2) {
      return 2;
    }
    return position + 2;
  }

  /**
   * The scratch array holds a valid flag, the rotation of the buffer, the counters of the
   * algorithm, a buffer of the first {@code n - k} positions and a copy of the state it
   * describes.
   */
  @Override
  protected int[] newScratch() {
    return new int[cache + k];
  }

  @Override
  protected boolean successor(int[] state, int[] scratch) {
    sync(state, scratch);
    int lo = Math.max(p, 1);
    int i = lo;
    while(i < n && scratch[COUNTERS + i] == i) {
      i++;
    }
    if(i >= n) {
      return false;
    }
    pass(scratch, false);
    swap(state, scratch, (i & 1) == 0 ? 0 : scratch[COUNTERS + i], i);
    scratch[COUNTERS + i]++;
    for(int j = lo; j < i; j++) {
      scratch[COUNTERS + j] = 0;
    }
    System.arraycopy(state, 0, scratch, cache, k);
    return true;
  }

  @Override
  protected boolean predecessor(int[] state, int[] scratch) {
    sync(state, scratch);
    int lo = Math.max(p, 1);
    int i = lo;
    while(i < n && scratch[COUNTERS + i] == 0) {
      i++;
    }
    if(i >= n) {
      return false;
    }
    int c = --scratch[COUNTERS + i];
    swap(state, scratch, (i & 1) == 0 ? 0 : c, i);
    for(int j = lo; j < i; j++) {
      scratch[COUNTERS + j] = j;
    }
    pass(scratch, true);
    System.arraycopy(state, 0, scratch, cache, k);
    return true;
  }

  /**
   * Makes the scratch array describe the state, by ranking the state if the scratch array
   * describes another state.
   */
  private void sync(int[] state, int[] scratch) {
    if(scratch[VALID] == 1 && Arrays.equals(state, 0, k, scratch, cache, cache + k)) {
      return;
    }
    int[] a = firstArrangement();
    int[] cycle = new int[n];
    for(int m = n; m > p; m--) {
      scratch[COUNTERS + m - 1] = level(a, cycle, m, -1, state[m - 1 - p]);
    }
    scratch[ROTATION] = 0;
    for(int x = 0; x < p; x++) {
      scratch[buffer + bufferIndex(scratch, x)] = a[x];
    }
    System.arraycopy(state, 0, scratch, cache, k);
    scratch[VALID] = 1;
  }

  /** Applies a complete pass of the first p positions, or undoes one. */
  private void pass(int[] scratch, boolean undo) {
    if(p < 2) {
      return;
    }
    if((p & 1) == 0) {
      int r = scratch[ROTATION] + (undo ? -1 : 1);
      scratch[ROTATION] = r == p ? 0 : r < 0 ? p - 1 : r;
    }
    else {
      int t = scratch[buffer];
      scratch[buffer] = scratch[buffer + p - 1];
      scratch[buffer + p - 1] = t;
    }
  }

  /** The index in the buffer of position {@code x < p}. */
  private int bufferIndex(int[] scratch, int x) {
    if((p & 1) == 1) {
      return x;
    }
    int t = cycleStep(x, p) - scratch[ROTATION];
    return t < 0 ? t + p : t;
  }

  /** Swaps position {@code x} with position {@code i >= p}. */
  private void swap(int[] state, int[] scratch, int x, int i) {
    int si = i - p;
    int t = state[si];
    if(x >= p) {
      state[si] = state[x - p];
      state[x - p] = t;
    }
    else {
      int bx = buffer + bufferIndex(scratch, x);
      state[si] = scratch[bx];
      scratch[bx] = t;
    }
  }

  /**
   * {@inheritDoc}
   *
   * <p>
   * This walk runs the counters of Heap's algorithm in a loop and reports each step as it
   * makes it: an interchange when it swaps two positions of the permutation, and a replace
   * when it swaps a position of the permutation with one of the first {@code n - k}
   * positions.  It compares no states and creates no element arrays.
   */
  @Override
  protected void walk(long fromIndex, long toIndex, Visitor<? super T> visitor) {
    int[] state = new int[k];
    int[] scratch = newScratch();
    unrank(fromIndex, state);
    sync(state, scratch);
    T[] element = toElement(state);
    visitor.initialize(element);
    visitor.visit();
    int lo = Math.max(p, 1);
    for(long index = fromIndex + 1; index < toIndex; index++) {
      int i = lo;
      while(i < n && scratch[COUNTERS + i] == i) {
        i++;
      }
      pass(scratch, false);
      int x = (i & 1) == 0 ? 0 : scratch[COUNTERS + i];
      int si = i - p;
      if(x >= p) {
        // x < i, so the other position comes first.
        int sx = x - p;
        int t = state[si];
        state[si] = state[sx];
        state[sx] = t;
        T value = element[si];
        element[si] = element[sx];
        element[sx] = value;
        visitor.interchange(element[sx], sx, element[si], si);
      }
      else {
        int bx = buffer + bufferIndex(scratch, x);
        int t = state[si];
        state[si] = scratch[bx];
        scratch[bx] = t;
        T oldValue = element[si];
        element[si] = values[state[si]];
        visitor.replace(element[si], oldValue, si);
      }
      scratch[COUNTERS + i]++;
      for(int j = lo; j < i; j++) {
        scratch[COUNTERS + j] = 0;
      }
      visitor.visit();
    }
  }
}
