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
 * A collection class that contains the combinations of a set of elements, in lexicographic
 * order.  This implementation accounts for duplicate elements in the domain.
 * 
 * @author Christian Trimble
 *
 * @param <T> The type of element being combined.
 */
final class LexicographicCombinations<T>
    extends AbstractIndexedCombinatoric<T>
{
  /** The repetition of each unique value. */
  private final int[] m;
  /**
   * {@code above[j][v]} is the number of combinations of length {@code j} that only use
   * the unique values with indices {@code v} and greater.
   */
  private final long[][] above;
  /** {@code suffixTotal[v]} is the number of domain elements with indices {@code v} and greater. */
  private final int[] suffixTotal;

  /**
   * Creates a new LexicographicCombinations object over the domain.
   * 
   * @param k the length of the combinations.
   * @param domain the elements that make up the combinations.
   */
  LexicographicCombinations(int k, T[] domain) {
    this(k, Domain.of(domain));
  }

  /**
   * Creates a new LexicographicCombinations object over the domain.
   *
   * @param k the length of the combinations.
   * @param domain the elements that make up the combinations.
   */
  LexicographicCombinations(int k, Domain<T> domain) {
    super(k, domain);
    this.m = domainRepetition;
    this.above = new long[k + 1][distinct + 1];
    for(int v = 0; v <= distinct; v++) {
      above[0][v] = 1;
    }
    for(int v = distinct - 1; v >= 0; v--) {
      for(int j = 1; j <= k; j++) {
        long count = 0;
        for(int t = 0; t <= m[v] && t <= j; t++) {
          count = Utils.saturatedAdd(count, above[j - t][v + 1]);
        }
        above[j][v] = count;
      }
    }
    this.suffixTotal = new int[distinct + 1];
    for(int v = distinct - 1; v >= 0; v--) {
      suffixTotal[v] = suffixTotal[v + 1] + m[v];
    }
  }

  @Override
  protected boolean isCombination() {
    return true;
  }

  /**
   * Computes the number of combinations for the specified length and domain.
   * 
   * @param k the length of the combinations.
   * @param domain the elements to be combined.
   */
  @Override
  protected long computeSize(int k, Domain<T> domain) {
    return Counts.c(k, domain.multiplicities());
  }

  /**
   * The number of combinations that put {@code value} at a position, given that the
   * previous position holds {@code v}, which is already used {@code used} times, and that
   * {@code remaining} positions follow.
   */
  private long block(int value, int v, int used, int remaining) {
    long count = 0;
    int cap = m[value] - (value == v ? used : 0) - 1;
    for(int t = 0; t <= cap && t <= remaining; t++) {
      count = Utils.saturatedAdd(count, above[remaining - t][value + 1]);
    }
    return count;
  }

  /**
   * Returns the lexicographic rank of the state, or -1 if it is not a combination of this
   * collection.  Combinations list their values in domain order.
   */
  @Override
  protected long rank(int[] state) {
    long rank = 0;
    int v = 0; // the value of the previous position.
    int used = 0; // the number of times value v has been used.
    for(int pos = 0; pos < k; pos++) {
      int value = state[pos];
      if(value < v) {
        return -1;
      }
      int remaining = k - pos - 1;
      // count the combinations that place a smaller value at this position.
      for(int smaller = v; smaller < value; smaller++) {
        rank += block(smaller, v, used, remaining);
      }
      if(value != v) {
        used = 0;
      }
      if(++used > m[value]) {
        return -1;
      }
      v = value;
    }
    return rank;
  }

  @Override
  protected void unrank(long rank, int[] state) {
    int v = 0;
    int used = 0;
    for(int pos = 0; pos < k; pos++) {
      int remaining = k - pos - 1;
      int value = v;
      if(used >= m[v]) {
        value++;
      }
      for(long count = block(value, v, used, remaining); rank >= count; count = block(++value, v, used, remaining)) {
        rank -= count;
      }
      if(value != v) {
        used = 0;
      }
      used++;
      v = value;
      state[pos] = value;
    }
  }

  /**
   * Fills the state from {@code pos} to the end with the smallest values starting at
   * {@code value}.
   */
  private void fillSmallest(int[] state, int pos, int value) {
    while(pos < k) {
      for(int c = 0; c < m[value] && pos < k; c++) {
        state[pos++] = value;
      }
      value++;
    }
  }

  @Override
  protected boolean successor(int[] state, int[] scratch) {
    // the rightmost position whose value can grow, with room for the positions after it.
    for(int pos = k - 1; pos >= 0; pos--) {
      int w = state[pos] + 1;
      if(w < distinct && suffixTotal[w] >= k - pos) {
        fillSmallest(state, pos, w);
        return true;
      }
    }
    return false;
  }

  @Override
  protected boolean predecessor(int[] state, int[] scratch) {
    // the rightmost position whose value can shrink by one.
    for(int pos = k - 1; pos >= 0; pos--) {
      int w = state[pos] - 1;
      if(w < 0 || (pos > 0 && state[pos - 1] > w)) {
        continue;
      }
      int run = 0;
      for(int p = pos - 1; p >= 0 && state[p] == w; p--) {
        run++;
      }
      if(run >= m[w]) {
        continue;
      }
      state[pos] = w;
      // the largest values after it: the top of the domain, in domain order.
      int p = k - 1;
      for(int value = distinct - 1; p > pos; value--) {
        int available = value == w ? m[w] - run - 1 : m[value];
        for(int c = 0; c < available && p > pos; c++) {
          state[p--] = value;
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
   * This walk finds the rightmost position that can grow, fills the positions after it with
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
      // the rightmost position whose value can grow, with room for the positions after it.
      int pos = k - 1;
      int w = state[pos] + 1;
      while(w >= distinct || suffixTotal[w] < k - pos) {
        pos--;
        w = state[pos] + 1;
      }
      for(int value = w; pos < k; value++) {
        for(int c = 0; c < m[value] && pos < k; c++) {
          ChangeWalker.set(state, values, element, pos++, value, visitor);
        }
      }
      visitor.visit();
    }
  }
}
