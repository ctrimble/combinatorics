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
 * The combinations of a domain in colexicographic order.  Each combination is listed in
 * domain order, and combinations are ordered by their last element, then by their next to
 * last element, and so on.  Like elements in the domain are supported: each unique value
 * is used at most as many times as it occurs in the domain.
 *
 * <p>
 * Colexicographic order has the property that the combinations of a domain prefix come
 * first: the combinations that only use the first {@code n} unique values of a domain are
 * exactly the first {@code c(k, m[0..n))} combinations, in the same order.  This makes the
 * rank of a combination independent of any larger values that are added to the domain.
 *
 * @author Christian Trimble
 *
 * @param <T> the type of the elements being combined.
 */
final class ColexicographicCombinations<T> extends AbstractIndexedCombinatoric<T> {
  /** The repetition of each unique value. */
  private final int[] m;
  /**
   * {@code below[j][v]} is the number of combinations of length {@code j} that only use
   * the unique values with indices less than {@code v}.
   */
  private final long[][] below;
  /** {@code prefixTotal[v]} is the number of domain elements with indices less than {@code v}. */
  private final int[] prefixTotal;

  /**
   * Creates the colexicographic combinations of length {@code k} over the domain.
   *
   * @param k the length of the combinations.
   * @param domain the elements that make up the combinations.
   */
  ColexicographicCombinations(int k, Domain<T> domain) {
    super(k, domain);
    this.m = domainRepetition;
    this.below = new long[k + 1][distinct + 1];
    for(int v = 0; v <= distinct; v++) {
      below[0][v] = 1;
    }
    for(int v = 0; v < distinct; v++) {
      for(int j = 1; j <= k; j++) {
        long count = 0;
        for(int t = 0; t <= m[v] && t <= j; t++) {
          count = Utils.saturatedAdd(count, below[j - t][v]);
        }
        below[j][v + 1] = count;
      }
    }
    this.prefixTotal = new int[distinct + 1];
    for(int v = 0; v < distinct; v++) {
      prefixTotal[v + 1] = prefixTotal[v] + m[v];
    }
  }

  /**
   * Creates the colexicographic combinations of length {@code k} over the domain.
   *
   * @param k the length of the combinations.
   * @param domain the elements that make up the combinations.
   */
  ColexicographicCombinations(int k, T[] domain) {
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

  @Override
  protected long rank(int[] state) {
    long rank = 0;
    int run = 0;
    for(int j = 0; j < k; j++) {
      int v = state[j];
      if(j > 0 && v < state[j - 1]) {
        return -1;
      }
      run = j > 0 && v == state[j - 1] ? run + 1 : 1;
      if(run > m[v]) {
        return -1;
      }
      rank += below[j + 1][v];
    }
    return rank;
  }

  @Override
  protected void unrank(long rank, int[] state) {
    int prev = distinct - 1;
    int usedOfPrev = 0;
    for(int j = k - 1; j >= 0; j--) {
      int v = prev;
      if(usedOfPrev >= m[v]) {
        v--;
      }
      while(below[j + 1][v] > rank) {
        v--;
      }
      rank -= below[j + 1][v];
      state[j] = v;
      usedOfPrev = v == prev ? usedOfPrev + 1 : 1;
      prev = v;
    }
  }

  @Override
  protected boolean successor(int[] state, int[] scratch) {
    for(int j = 0; j < k; j++) {
      int w = state[j] + 1;
      if(j == k - 1) {
        if(w >= distinct) {
          return false;
        }
      }
      else {
        int upper = state[j + 1];
        if(w > upper) {
          continue;
        }
        if(w == upper) {
          int run = 1;
          for(int p = j + 2; p < k && state[p] == upper; p++) {
            run++;
          }
          if(run >= m[upper]) {
            continue;
          }
        }
      }
      state[j] = w;
      // the smallest prefix, which only uses values below w.
      for(int p = 0, v = 0; p < j; v++) {
        for(int c = 0; c < m[v] && p < j; c++) {
          state[p++] = v;
        }
      }
      return true;
    }
    return false;
  }

  @Override
  protected boolean predecessor(int[] state, int[] scratch) {
    for(int j = 0; j < k; j++) {
      int w = state[j] - 1;
      if(w < 0 || prefixTotal[w + 1] < j + 1) {
        continue;
      }
      state[j] = w;
      // the largest prefix, which only uses values up to w.
      int p = j - 1;
      int v = w;
      int available = m[w] - 1;
      while(p >= 0) {
        for(; available > 0 && p >= 0; available--) {
          state[p--] = v;
        }
        if(p >= 0) {
          available = m[--v];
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
   * This walk finds the leftmost position that can grow, fills the positions before it with
   * the smallest values, and reports a replace for each position whose value changes.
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
    for(long index = fromIndex + 1; index < toIndex; index++) {
      // the leftmost position that can grow without passing the position after it.
      int j = 0;
      int w;
      while(true) {
        w = state[j] + 1;
        if(j == k - 1) {
          break;
        }
        int upper = state[j + 1];
        if(w < upper) {
          break;
        }
        if(w == upper) {
          int run = 1;
          for(int p = j + 2; p < k && state[p] == upper; p++) {
            run++;
          }
          if(run < m[upper]) {
            break;
          }
        }
        j++;
      }
      // the smallest prefix, which only uses values below w.
      for(int p = 0, v = 0; p < j; v++) {
        for(int c = 0; c < m[v] && p < j; c++) {
          ChangeWalker.set(state, values, element, p++, v, visitor);
        }
      }
      ChangeWalker.set(state, values, element, j, w, visitor);
      visitor.visit();
    }
  }
}
