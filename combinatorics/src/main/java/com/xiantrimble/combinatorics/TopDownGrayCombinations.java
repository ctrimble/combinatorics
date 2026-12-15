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
 * A base class for combination orders defined by a recursion on the largest position, like
 * Chase's sequence and the Eades–McKay order.  The combinations of {@code j} of the
 * positions {@code 0..m-1} are listed in two parts, those without position {@code m - 1}
 * and those with it, and each part is a list of the same kind over {@code 0..m-2}.  Which
 * part comes first, and which kind of list each part is, depends only on the kind of the
 * list and the parity of {@code m}.  A list with {@code j = 0} or {@code j = m} has one
 * combination.
 *
 * <p>
 * Combinations of a set are subsets of the positions.  Combinations with unrestricted
 * repetition, where every value can be used {@code k} times, are mapped to subsets of
 * {@code n + k - 1} positions by the usual correspondence {@code x[i] = c[i] + i} (TAOCP
 * 7.2.1.3), so a step that moves one position past no other position changes one element of
 * the combination without passing another element.  Restricted repetition is not supported.
 *
 * <p>
 * Ranking and unranking walk the positions from the top once, so they take
 * {@code O(n + k)} steps for {@code n} positions.  Iterators cache the walk, so a step
 * only visits the levels below the one that changes, and steps do not allocate.
 *
 * @author Christian Trimble
 *
 * @param <T> the type of the elements being combined.
 */
abstract class TopDownGrayCombinations<T> extends AbstractIndexedCombinatoric<T> {
  /** The kind of the whole list. */
  private final int top;
  /** {@code presentFirst[2 * kind + parity]} is 1 if the part with the largest position comes first. */
  private final byte[] presentFirst;
  /** {@code child[2 * (2 * kind + parity) + present]} is the kind of a part. */
  private final byte[] child;
  /** True if the combinations have unrestricted repetition, so {@code x[i] = c[i] + i}. */
  private final boolean repetition;
  /** The number of positions. */
  private final int positions;
  /**
   * {@code binomial[m][j]} is m choose j.  Entries that are never used can overflow, but
   * they are computed modulo 2<sup>64</sup>, so every entry that is used is exact.
   */
  private final long[][] binomial;

  /**
   * @param k the length of the combinations.
   * @param domain the elements that make up the combinations.
   * @param name the name of the order, for the exception message.
   * @param top the kind of the whole list.
   * @param presentFirst which part comes first, by kind and parity.
   * @param child the kind of each part, by kind, parity and part.
   * @throws UnsupportedOperationException if the domain has restricted repetition.
   */
  protected TopDownGrayCombinations(int k, Domain<T> domain, String name, int top, byte[] presentFirst, byte[] child) {
    super(k, domain);
    if(!isSupported(k, domainRepetition)) {
      throw new UnsupportedOperationException(
          name + " is only defined when the domain has no like elements or every value can repeat k times");
    }
    this.top = top;
    this.presentFirst = presentFirst;
    this.child = child;
    boolean set = true;
    for(int count : domainRepetition) {
      set &= count == 1;
    }
    this.repetition = !set;
    this.positions = repetition && k > 0 ? distinct + k - 1 : distinct;
    this.binomial = new long[positions + 1][k + 1];
    for(int m = 0; m <= positions; m++) {
      binomial[m][0] = 1;
      for(int j = 1; j <= k; j++) {
        binomial[m][j] = m == 0 ? 0 : binomial[m - 1][j - 1] + binomial[m - 1][j];
      }
    }
  }

  /**
   * Returns true if the order is defined for the combinations of length {@code k} over the
   * domain: every value occurs once, or every value can repeat {@code k} times.
   */
  static boolean isSupported(int k, int[] repetition) {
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

  /** The position of the element in slot {@code i}. */
  private int position(int[] state, int i) {
    return repetition ? state[i] + i : state[i];
  }

  /** Writes a position into slot {@code i}. */
  private void setPosition(int[] state, int i, int position) {
    state[i] = repetition ? position - i : position;
  }

  @Override
  protected long rank(int[] state) {
    for(int i = 1; i < k; i++) {
      if(repetition ? state[i] < state[i - 1] : state[i] <= state[i - 1]) {
        return -1;
      }
    }
    long rank = 0;
    int kind = top;
    int j = k;
    for(int m = positions; j > 0 && j < m; m--) {
      int index = 2 * kind + (m & 1);
      int present = position(state, j - 1) == m - 1 ? 1 : 0;
      if(present != presentFirst[index]) {
        // skip the first part.
        rank += present == 1 ? binomial[m - 1][j] : binomial[m - 1][j - 1];
      }
      kind = child[2 * index + present];
      j -= present;
    }
    return rank;
  }

  @Override
  protected void unrank(long rank, int[] state) {
    int kind = top;
    int j = k;
    int m = positions;
    for(; j > 0 && j < m; m--) {
      int index = 2 * kind + (m & 1);
      int first = presentFirst[index];
      long size = first == 1 ? binomial[m - 1][j - 1] : binomial[m - 1][j];
      int part = first;
      if(rank >= size) {
        rank -= size;
        part = 1 - first;
      }
      if(part == 1) {
        setPosition(state, --j, m - 1);
      }
      kind = child[2 * index + part];
    }
    fill(state, j);
  }

  /** Fills the remaining {@code j} slots with positions {@code j - 1} down to 0. */
  private void fill(int[] state, int j) {
    for(int i = j - 1; i >= 0; i--) {
      setPosition(state, i, i);
    }
  }

  /**
   * The scratch array caches the walk of the last state: a flag that the cache is valid, the
   * level where the walk stopped, a copy of the state, and for each level the index into the
   * tables, the part taken and the number of positions still to choose.
   */
  @Override
  protected int[] newScratch() {
    return new int[2 + k + 3 * (positions + 1)];
  }

  @Override
  protected boolean successor(int[] state, int[] scratch) {
    return step(state, scratch, 0);
  }

  @Override
  protected boolean predecessor(int[] state, int[] scratch) {
    return step(state, scratch, 1);
  }

  /** Walks a state from the top, caching each level in the scratch array. */
  private void trace(int[] state, int[] scratch) {
    int indexes = 2 + k;
    int parts = indexes + positions + 1;
    int remaining = parts + positions + 1;
    int kind = top;
    int j = k;
    int m = positions;
    for(; j > 0 && j < m; m--) {
      int index = 2 * kind + (m & 1);
      int present = position(state, j - 1) == m - 1 ? 1 : 0;
      scratch[indexes + m] = index;
      scratch[parts + m] = present;
      scratch[remaining + m] = j;
      kind = child[2 * index + present];
      j -= present;
    }
    scratch[0] = 1;
    scratch[1] = m;
    System.arraycopy(state, 0, scratch, 2, k);
  }

  /**
   * Moves a state one step forward ({@code second = 0}) or back ({@code second = 1}).  The
   * step happens at the deepest level of the recursion where the state is in the first part
   * (or the second part, moving back): the state moves to the other part, and the positions
   * below that level become the first (or last) combination of that part.  The levels above
   * the step do not change, so the walk is cached and only the levels below the step are
   * visited, which is usually a few.
   */
  private boolean step(int[] state, int[] scratch, int second) {
    int indexes = 2 + k;
    int parts = indexes + positions + 1;
    int remaining = parts + positions + 1;
    if(scratch[0] == 0 || !cached(state, scratch)) {
      trace(state, scratch);
    }
    int level = -1;
    for(int m = scratch[1] + 1; m <= positions; m++) {
      if((scratch[parts + m] ^ presentFirst[scratch[indexes + m]]) == second) {
        level = m;
        break;
      }
    }
    if(level < 0) {
      return false;
    }
    // move to the other part at the level.
    int index = scratch[indexes + level];
    int changed = scratch[remaining + level];
    int j = changed;
    int part = presentFirst[index] ^ 1 ^ second;
    scratch[parts + level] = part;
    if(part == 1) {
      setPosition(state, --j, level - 1);
    }
    int kind = child[2 * index + part];
    // the first (or last) combination of the part.
    int m = level - 1;
    for(; j > 0 && j < m; m--) {
      index = 2 * kind + (m & 1);
      part = presentFirst[index] ^ second;
      scratch[indexes + m] = index;
      scratch[parts + m] = part;
      scratch[remaining + m] = j;
      if(part == 1) {
        setPosition(state, --j, m - 1);
      }
      kind = child[2 * index + part];
    }
    scratch[1] = m;
    fill(state, j);
    System.arraycopy(state, 0, scratch, 2, changed);
    return true;
  }

  /** True if the scratch array caches the walk of the state. */
  private boolean cached(int[] state, int[] scratch) {
    for(int i = 0; i < k; i++) {
      if(scratch[2 + i] != state[i]) {
        return false;
      }
    }
    return true;
  }

  /**
   * {@inheritDoc}
   *
   * <p>
   * This walk keeps the levels of the recursion in local arrays between steps, so a step
   * only visits the levels below the one that changes, as the iterator does, without
   * checking a cache against the state.  It reports a replace for each position that the
   * step changes.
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
    // for each level, the index into the tables, the part taken and the positions to choose.
    int[] indexes = new int[positions + 1];
    int[] parts = new int[positions + 1];
    int[] remaining = new int[positions + 1];
    int kind = top;
    int j = k;
    int m = positions;
    for(; j > 0 && j < m; m--) {
      int index = 2 * kind + (m & 1);
      int present = position(state, j - 1) == m - 1 ? 1 : 0;
      indexes[m] = index;
      parts[m] = present;
      remaining[m] = j;
      kind = child[2 * index + present];
      j -= present;
    }
    int bottom = m;
    int[] previous = state.clone();
    int[] changed = new int[k];
    for(long rank = fromIndex + 1; rank < toIndex; rank++) {
      // the deepest level where the state is in the first part.
      int level = bottom + 1;
      while(parts[level] != presentFirst[indexes[level]]) {
        level++;
      }
      // move to the second part at the level.
      int index = indexes[level];
      int count = remaining[level];
      j = count;
      int part = presentFirst[index] ^ 1;
      parts[level] = part;
      if(part == 1) {
        setPosition(state, --j, level - 1);
      }
      kind = child[2 * index + part];
      // the first combination of the part.
      for(m = level - 1; j > 0 && j < m; m--) {
        index = 2 * kind + (m & 1);
        part = presentFirst[index];
        indexes[m] = index;
        parts[m] = part;
        remaining[m] = j;
        if(part == 1) {
          setPosition(state, --j, m - 1);
        }
        kind = child[2 * index + part];
      }
      bottom = m;
      fill(state, j);
      ChangeWalker.report(previous, state, 0, count, values, element, changed, visitor);
      visitor.visit();
    }
  }
}
