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
 * The permutations of length {@code k} of a set in Steinhaus–Johnson–Trotter order, also
 * called plain changes.  Each permutation differs from the one before it by swapping two
 * adjacent positions.
 *
 * <p>
 * When {@code k} is the size of the domain this is the order of Algorithm P in Knuth,
 * <i>The Art of Computer Programming</i>, Volume 4A, section 7.2.1.2, after H. F. Trotter,
 * "Algorithm 115: Perm", <i>Communications of the ACM</i> 5 (1962), and S. M. Johnson,
 * "Generation of permutations by adjacent transposition", <i>Mathematics of Computation</i>
 * 17 (1963).  The largest value sweeps across the permutations of the smaller values,
 * alternately right to left and left to right, so the permutations of {@code 1, 2, 3} are
 * {@code 123, 132, 312, 321, 231, 213}.
 *
 * <p>
 * When {@code k} is smaller than the domain, the permutations are grouped by the set of
 * values they use.  The sets come in the order of Eades and McKay, "An algorithm for
 * generating subsets of fixed size with a strong minimal change property", <i>Information
 * Processing Letters</i> 19 (1984), also in Knuth section 7.2.1.3.  Within a group, the
 * relative order of the values follows plain changes, forward in the first group, backward
 * in the second, and so on.  Consecutive permutations either swap two adjacent positions
 * or, between groups, change the value in one position to a value that is not in the
 * permutation and that no other value of the permutation lies between.
 *
 * <p>
 * Only domains without like elements are supported.  Adjacent transpositions cannot list
 * the permutations of most multisets: each swap changes the parity of the number of
 * inversions, so a list must alternate between even and odd arrangements, but four of the
 * six arrangements of {@code 1, 1, 2, 2} are even.
 * The constructor throws {@link UnsupportedOperationException} for a domain with like
 * elements when {@code k > 1}; see {@link #supports(int, Domain)}.  With {@code k} at most
 * one no value can repeat, so like elements are accepted, as in {@link HeapPermutations}.
 *
 * <p>
 * Ranking and unranking take {@code O(k^2 + k log n)} time for {@code n} values, and iteration takes
 * {@code O(k)} amortized time per element, including the copy into the result array.
 *
 * @author Christian Trimble
 *
 * @param <T> the type of the elements being permuted.
 */
public class SteinhausJohnsonTrotterPermutations<T> extends AbstractIndexedCombinatoric<T> {
  /** Scratch layout: whether the cache is valid. */
  private static final int VALID = 0;
  /** Scratch layout: the parity of the cached pattern. */
  private static final int PARITY = 1;
  /** Scratch layout: the high and low words of the rank of the cached set. */
  private static final int SET_RANK = 2;
  /** Scratch layout: the start of the cached state. */
  private static final int STATE = 4;

  /** The number of permutations of each set, {@code k!}. */
  private final long groupSize;
  /** {@code binomial[a][t]} is the number of {@code t} element subsets of {@code a} values, saturated. */
  private final long[][] binomial;

  /**
   * Creates the Steinhaus–Johnson–Trotter permutations of length {@code k} over the domain.
   *
   * @param k the length of the permutations.
   * @param domain the elements that make up the permutations.
   * @throws UnsupportedOperationException if the domain has like elements and {@code k > 1}.
   */
  public SteinhausJohnsonTrotterPermutations(int k, Domain<T> domain) {
    super(k, domain);
    if(!isSupported(domainRepetition)) {
      throw new UnsupportedOperationException(
          "Steinhaus-Johnson-Trotter order lists permutations by adjacent transpositions, which only works for domains without like elements");
    }
    long factorial = 1;
    for(int i = 2; i <= k; i++) {
      factorial = saturatedMultiply(factorial, i);
    }
    this.groupSize = factorial;
    int width = Math.min(k, distinct) + 1;
    this.binomial = new long[distinct + 1][width];
    for(int a = 0; a <= distinct; a++) {
      binomial[a][0] = 1;
      for(int t = 1; t < width && t <= a; t++) {
        binomial[a][t] = saturatedAdd(binomial[a - 1][t - 1], t <= a - 1 ? binomial[a - 1][t] : 0);
      }
    }
  }

  /**
   * Creates the Steinhaus–Johnson–Trotter permutations of length {@code k} over the domain.
   *
   * @param k the length of the permutations.
   * @param domain the elements that make up the permutations.
   * @throws UnsupportedOperationException if the domain has like elements and {@code k > 1}.
   */
  public SteinhausJohnsonTrotterPermutations(int k, T[] domain) {
    this(k, Domain.of(domain));
  }

  /**
   * Returns true if no value can appear twice in a permutation of length {@code k}, so the
   * constructor accepts it.
   *
   * @param k the length of the permutations.
   * @param domain the elements that make up the permutations.
   * @return true if {@link SteinhausJohnsonTrotterPermutations} supports the domain.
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

  private static long saturatedAdd(long a, long b) {
    long sum = a + b;
    return sum < 0 ? Long.MAX_VALUE : sum;
  }

  private static long saturatedMultiply(long a, long b) {
    return a > Long.MAX_VALUE / b ? Long.MAX_VALUE : a * b;
  }

  @Override
  protected long computeSize(int k, Domain<T> domain) {
    return Counts.p(k, domain.toRepetition());
  }

  private long binomial(int a, int t) {
    return t > a ? 0 : binomial[a][t];
  }

  // ------------------------------------------------------------------------------------
  // Eades–McKay order of the sets.  A set is a string over the values from the largest
  // down, with 1 for a value in the set.  With s values left out and t values in the set,
  // E(s, t) = 0 E(s - 1, t), 10 E(s - 1, t - 1) reversed, 11 E(s, t - 2).
  // ------------------------------------------------------------------------------------

  /**
   * Ranks a set in Eades–McKay order.
   *
   * @param set the values of the set in increasing order, at {@code [offset, offset + k)}.
   * @return the rank of the set.
   */
  private long setRank(int[] set, int offset) {
    int s = distinct - k;
    int t = k;
    int index = offset + k - 1;
    int top = distinct - 1;
    long rank = 0;
    boolean negative = false;
    while(s > 0 && t > 0) {
      int value = set[index];
      if(value < top) {
        // skip the values that are left out.
        s -= top - value;
        top = value;
        continue;
      }
      long skipped = binomial(s - 1 + t, t);
      if(t == 1 || set[index - 1] != value - 1) {
        // 10 E(s - 1, t - 1) reversed.
        long sub = binomial(s + t - 2, t - 1);
        long add = skipped + sub - 1;
        rank = negative ? rank - add : rank + add;
        negative = !negative;
        s--;
        t--;
        index--;
      }
      else {
        // 11 E(s, t - 2).
        long add = skipped + binomial(s + t - 2, t - 1);
        rank = negative ? rank - add : rank + add;
        t -= 2;
        index -= 2;
      }
      top = value - 2;
    }
    return rank;
  }

  /**
   * Writes the set at a rank in Eades–McKay order, in increasing order, to
   * {@code [offset, offset + k)}.
   */
  private void setUnrank(long rank, int[] set, int offset) {
    int s = distinct - k;
    int t = k;
    int index = offset + k - 1;
    int top = distinct - 1;
    while(s > 0 && t > 0) {
      long skipped = binomial(s - 1 + t, t);
      if(rank < skipped) {
        // skip as many left out values as possible: the largest z with rank < C(s - z + t, t).
        int low = 1;
        int high = s;
        while(low < high) {
          int mid = (low + high + 1) >>> 1;
          if(rank < binomial(s - mid + t, t)) {
            low = mid;
          }
          else {
            high = mid - 1;
          }
        }
        s -= low;
        top -= low;
        continue;
      }
      rank -= skipped;
      long sub = binomial(s + t - 2, t - 1);
      set[index--] = top;
      if(rank < sub) {
        rank = sub - 1 - rank;
        s--;
        t--;
      }
      else {
        rank -= sub;
        set[index--] = top - 1;
        t -= 2;
      }
      top -= 2;
    }
    while(t-- > 0) {
      set[index--] = top--;
    }
  }

  // ------------------------------------------------------------------------------------
  // Plain changes over the relative order of the values, a permutation of 0 .. k - 1.
  // ------------------------------------------------------------------------------------

  /** Ranks a pattern in plain changes order. */
  private long patternRank(int[] pattern) {
    long rank = 0;
    for(int m = 1; m < k; m++) {
      // the position of m among the values 0 .. m.
      int position = 0;
      for(int i = 0; pattern[i] != m; i++) {
        if(pattern[i] < m) {
          position++;
        }
      }
      rank = rank * (m + 1) + ((rank & 1) == 0 ? m - position : position);
    }
    return rank;
  }

  /** Writes the pattern at a rank in plain changes order. */
  private void patternUnrank(long rank, int[] pattern) {
    if(k == 0) {
      return;
    }
    // record the position of each value among the smaller values in pattern, then insert.
    for(int m = k - 1; m >= 1; m--) {
      int digit = (int)(rank % (m + 1));
      rank /= m + 1;
      pattern[m] = (rank & 1) == 0 ? m - digit : digit;
    }
    pattern[0] = 0;
    for(int m = 1; m < k; m++) {
      int position = pattern[m];
      System.arraycopy(pattern, position, pattern, position + 1, m - position);
      pattern[position] = m;
    }
  }

  @Override
  protected long rank(int[] state) {
    int[] set = state.clone();
    Arrays.sort(set);
    for(int i = 1; i < k; i++) {
      if(set[i] == set[i - 1]) {
        return -1;
      }
    }
    int[] pattern = new int[k];
    for(int i = 0; i < k; i++) {
      pattern[i] = Arrays.binarySearch(set, state[i]);
    }
    long setRank = setRank(set, 0);
    long patternRank = patternRank(pattern);
    return setRank * groupSize + ((setRank & 1) == 0 ? patternRank : groupSize - 1 - patternRank);
  }

  @Override
  protected void unrank(long rank, int[] state) {
    long setRank = rank / groupSize;
    long within = rank % groupSize;
    int[] set = new int[k];
    int[] pattern = new int[k];
    setUnrank(setRank, set, 0);
    patternUnrank((setRank & 1) == 0 ? within : groupSize - 1 - within, pattern);
    for(int i = 0; i < k; i++) {
      state[i] = set[pattern[i]];
    }
  }

  /**
   * The scratch array caches the last state, the sorted set, the pattern and its inverse,
   * the parity of the pattern and the rank of the set, so that a step is {@code O(k)}.  The
   * cache is checked against the state on every step, because the iterator can unrank a new
   * state between steps.
   */
  @Override
  protected int[] newScratch() {
    return new int[STATE + 4 * k];
  }

  @Override
  protected boolean successor(int[] state, int[] scratch) {
    return step(state, scratch, true);
  }

  @Override
  protected boolean predecessor(int[] state, int[] scratch) {
    return step(state, scratch, false);
  }

  private void fillCache(int[] state, int[] scratch) {
    if(scratch[VALID] == 1 && Arrays.equals(state, 0, k, scratch, STATE, STATE + k)) {
      return;
    }
    int set = STATE + k;
    int pattern = set + k;
    int inverse = pattern + k;
    System.arraycopy(state, 0, scratch, STATE, k);
    System.arraycopy(state, 0, scratch, set, k);
    Arrays.sort(scratch, set, set + k);
    for(int i = 0; i < k; i++) {
      int relative = Arrays.binarySearch(scratch, set, set + k, state[i]) - set;
      scratch[pattern + i] = relative;
      scratch[inverse + relative] = i;
    }
    // the parity of a permutation is the parity of k minus its number of cycles.
    int cycles = 0;
    for(int i = 0; i < k; i++) {
      if(scratch[pattern + i] < k) {
        cycles++;
        for(int j = i; scratch[pattern + j] < k; ) {
          int next = scratch[pattern + j];
          scratch[pattern + j] += k;
          j = next;
        }
      }
    }
    for(int i = 0; i < k; i++) {
      scratch[pattern + i] -= k;
    }
    scratch[PARITY] = (k - cycles) & 1;
    putSetRank(scratch, setRank(scratch, set));
    scratch[VALID] = 1;
  }

  private static long getSetRank(int[] scratch) {
    return ((long)scratch[SET_RANK] << 32) | (scratch[SET_RANK + 1] & 0xFFFFFFFFL);
  }

  private static void putSetRank(int[] scratch, long rank) {
    scratch[SET_RANK] = (int)(rank >>> 32);
    scratch[SET_RANK + 1] = (int)rank;
  }

  private boolean step(int[] state, int[] scratch, boolean forward) {
    if(k == 0) {
      return false;
    }
    fillCache(state, scratch);
    int set = STATE + k;
    int pattern = set + k;
    int inverse = pattern + k;
    long setRank = getSetRank(scratch);
    // groups with an odd set rank list their patterns backward.
    boolean patternForward = forward ^ ((setRank & 1) == 1);
    int parity = scratch[PARITY];
    // find the largest value that can move, as in Knuth's Algorithm P.
    for(int m = k - 1; m >= 1; m--) {
      int at = scratch[inverse + m];
      // the position of m among the values 0 .. m; larger values are all outside it.
      int position = at;
      if(m < k - 1) {
        for(int i = 0; i < at; i++) {
          if(scratch[pattern + i] > m) {
            position--;
          }
        }
      }
      // m sweeps left when the values below it are an even permutation.
      int smaller = parity ^ ((m - position) & 1);
      boolean left = (smaller == 0) == patternForward;
      if(left ? position > 0 : position < m) {
        int other = left ? at - 1 : at + 1;
        int otherValue = scratch[pattern + other];
        scratch[pattern + other] = m;
        scratch[pattern + at] = otherValue;
        scratch[inverse + m] = other;
        scratch[inverse + otherValue] = at;
        int swap = state[at];
        state[at] = state[other];
        state[other] = swap;
        scratch[STATE + at] = state[at];
        scratch[STATE + other] = state[other];
        scratch[PARITY] ^= 1;
        return true;
      }
      parity = smaller;
    }
    // the pattern is at the end of its group: move to the next set and keep the pattern.
    long next = forward ? setRank + 1 : setRank - 1;
    if(next < 0 || next >= binomial(distinct, k)) {
      return false;
    }
    setUnrank(next, scratch, set);
    for(int i = 0; i < k; i++) {
      state[i] = scratch[set + scratch[pattern + i]];
    }
    System.arraycopy(state, 0, scratch, STATE, k);
    putSetRank(scratch, next);
    return true;
  }

  /**
   * {@inheritDoc}
   *
   * <p>
   * This walk is Knuth's Algorithm P with an offset, run over the pattern of each set.  It
   * keeps the position of each value among the values below it and the direction that the
   * value moves, finds the largest value that can move, and reports the adjacent interchange
   * it makes.  At the end of a group it moves to the next set and reports the replace.  It
   * compares no states and creates no element arrays.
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

    // the set of values, in increasing order, and the relative order of the values.
    int[] set = state.clone();
    Arrays.sort(set);
    int[] pattern = new int[k];
    for(int i = 0; i < k; i++) {
      pattern[i] = Arrays.binarySearch(set, state[i]);
    }
    long setRank = setRank(set, 0);

    // position[m] is the position of m among the values 0 .. m, and left[m] is true when m
    // moves left.  m moves left when the values below it are an even permutation, in a
    // group that lists its patterns forward.
    int[] position = new int[k];
    boolean[] left = new boolean[k];
    for(int i = 0; i < k; i++) {
      for(int j = 0; j < i; j++) {
        if(pattern[j] < pattern[i]) {
          position[pattern[i]]++;
        }
      }
    }
    boolean patternForward = (setRank & 1) == 0;
    int parity = 0;
    for(int m = 1; m < k; m++) {
      left[m] = (parity == 0) == patternForward;
      parity ^= (m - position[m]) & 1;
    }

    int[] previous = new int[k];
    int[] changed = new int[k];
    for(long index = fromIndex + 1; index < toIndex; index++) {
      // the number of larger values that are stuck at the left end.
      int offset = 0;
      int m = k - 1;
      for(; m >= 1; m--) {
        int p = position[m];
        if(left[m] ? p > 0 : p < m) {
          break;
        }
        // m is at the end it was moving to, so it turns around.
        left[m] = !left[m];
        if(p == 0) {
          offset++;
        }
      }
      if(m >= 1) {
        int at = position[m] + offset;
        int other;
        if(left[m]) {
          other = at - 1;
          position[m]--;
        }
        else {
          other = at + 1;
          position[m]++;
        }
        int swap = state[at];
        state[at] = state[other];
        state[other] = swap;
        swap = pattern[at];
        pattern[at] = pattern[other];
        pattern[other] = swap;
        T value = element[at];
        element[at] = element[other];
        element[other] = value;
        int a = Math.min(at, other);
        int b = Math.max(at, other);
        visitor.interchange(element[a], a, element[b], b);
      }
      else {
        // the end of a group: keep the pattern and move to the next set.  Every value has
        // turned around, which is the direction it moves in a group listed the other way.
        System.arraycopy(state, 0, previous, 0, k);
        setUnrank(++setRank, set, 0);
        for(int i = 0; i < k; i++) {
          state[i] = set[pattern[i]];
        }
        ChangeWalker.report(previous, state, 0, k, values, element, changed, visitor);
      }
      visitor.visit();
    }
  }
}
