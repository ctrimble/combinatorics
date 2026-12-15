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
 * The permutations of length {@code k} of a domain in lexicographic order, where values
 * compare in domain order.  Like elements in the domain are supported: each unique value
 * is used at most as many times as it occurs in the domain, and permutations that only
 * differ by exchanging like elements are listed once.
 *
 * @author Christian Trimble
 *
 * @param <T> the type of the elements being permuted.
 */
final class LexicographicPermutations<T> extends AbstractIndexedCombinatoric<T> {
  /** The repetition of each unique value. */
  private final int[] m;
  /** Pascal's triangle up to {@code k}, saturated at {@link Long#MAX_VALUE}. */
  private final long[][] binomial;

  /**
   * Creates the lexicographic permutations of length {@code k} over the domain.
   *
   * @param k the length of the permutations.
   * @param domain the elements that make up the permutations.
   */
  LexicographicPermutations(int k, Domain<T> domain) {
    super(k, domain);
    this.m = domainRepetition;
    this.binomial = new long[k + 1][];
    for(int n = 0; n <= k; n++) {
      binomial[n] = new long[n + 1];
      binomial[n][0] = binomial[n][n] = 1;
      for(int r = 1; r < n; r++) {
        binomial[n][r] = Utils.saturatedAdd(binomial[n - 1][r - 1], binomial[n - 1][r]);
      }
    }
  }

  /**
   * Creates the lexicographic permutations of length {@code k} over the domain.
   *
   * @param k the length of the permutations.
   * @param domain the elements that make up the permutations.
   */
  LexicographicPermutations(int k, T[] domain) {
    this(k, Domain.of(domain));
  }

  @Override
  protected boolean isCombination() {
    return false;
  }

  @Override
  protected long computeSize(int k, Domain<T> domain) {
    return Counts.p(k, domain.multiplicities());
  }

  /**
   * Counts the arrangements of length {@code length} that can be made from the available
   * counts, or returns {@link Long#MAX_VALUE} if there are more.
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
          total = Utils.saturatedAdd(total, Utils.saturatedMultiply(binomial[s][t], ways[s - t]));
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
    long rank = 0;
    for(int pos = 0; pos < k; pos++) {
      int value = state[pos];
      if(available[value] == 0) {
        return -1;
      }
      for(int v = 0; v < value; v++) {
        if(available[v] > 0) {
          available[v]--;
          rank += arrangements(k - pos - 1, available, ways);
          available[v]++;
        }
      }
      available[value]--;
    }
    return rank;
  }

  @Override
  protected void unrank(long rank, int[] state) {
    int[] available = m.clone();
    long[] ways = new long[k + 1];
    for(int pos = 0; pos < k; pos++) {
      for(int v = 0; v < distinct; v++) {
        if(available[v] == 0) {
          continue;
        }
        available[v]--;
        long count = arrangements(k - pos - 1, available, ways);
        if(rank < count) {
          state[pos] = v;
          break;
        }
        rank -= count;
        available[v]++;
      }
    }
  }

  @Override
  protected int[] newScratch() {
    return new int[distinct];
  }

  @Override
  protected boolean successor(int[] state, int[] available) {
    System.arraycopy(m, 0, available, 0, distinct);
    for(int i = 0; i < k; i++) {
      available[state[i]]--;
    }
    for(int i = k - 1; i >= 0; i--) {
      available[state[i]]++;
      for(int w = state[i] + 1; w < distinct; w++) {
        if(available[w] > 0) {
          available[w]--;
          state[i] = w;
          // the smallest suffix.
          for(int p = i + 1, v = 0; p < k; v++) {
            for(int c = available[v]; c > 0 && p < k; c--) {
              state[p++] = v;
            }
          }
          return true;
        }
      }
    }
    return false;
  }

  @Override
  protected boolean predecessor(int[] state, int[] available) {
    System.arraycopy(m, 0, available, 0, distinct);
    for(int i = 0; i < k; i++) {
      available[state[i]]--;
    }
    for(int i = k - 1; i >= 0; i--) {
      available[state[i]]++;
      for(int w = state[i] - 1; w >= 0; w--) {
        if(available[w] > 0) {
          available[w]--;
          state[i] = w;
          // the largest suffix.
          for(int p = i + 1, v = distinct - 1; p < k; v--) {
            for(int c = available[v]; c > 0 && p < k; c--) {
              state[p++] = v;
            }
          }
          return true;
        }
      }
    }
    return false;
  }

  /**
   * {@inheritDoc}
   *
   * <p>
   * This walk keeps the available count of each value between steps, so it only looks at
   * the suffix that changes, and reports the change over that suffix.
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
    int[] available = m.clone();
    for(int i = 0; i < k; i++) {
      available[state[i]]--;
    }
    int[] previous = state.clone();
    int[] changed = new int[k];
    for(long index = fromIndex + 1; index < toIndex; index++) {
      // the rightmost position that a larger available value can take.
      int i = k - 1;
      search:
      for(;; i--) {
        available[state[i]]++;
        for(int w = state[i] + 1; w < distinct; w++) {
          if(available[w] > 0) {
            available[w]--;
            state[i] = w;
            break search;
          }
        }
      }
      // the smallest suffix.
      for(int p = i + 1, v = 0; p < k; v++) {
        while(available[v] > 0 && p < k) {
          available[v]--;
          state[p++] = v;
        }
      }
      ChangeWalker.report(previous, state, i, k, values, element, changed, visitor);
      visitor.visit();
    }
  }
}
