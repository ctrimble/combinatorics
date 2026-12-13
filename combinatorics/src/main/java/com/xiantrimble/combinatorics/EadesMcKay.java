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
 * Ranks, unranks and steps the bit strings of the homogeneous order of Eades and McKay
 * (Knuth, <i>The Art of Computer Programming</i>, Volume 4A, section 7.2.1.3), where each
 * bit string differs from the one before it by moving one 1 across a run of 0s.  The order
 * of the bit strings with {@code s} 0s and {@code t} 1s is {@code 0E(s-1,t)}, then
 * {@code 10E(s-1,t-1)} in reverse, then {@code 11E(s,t-2)}, so it starts with the 0s in
 * front.
 *
 * <p>
 * The binomial table only holds the columns a caller needs: a table built for column
 * {@code c} handles bit strings where the smaller of the counts of 0s and 1s is at most
 * {@code c}.  Bit strings are int arrays of 0s and 1s.
 */
final class EadesMcKay {
  /**
   * {@code binomial[a][j]} is {@code C(a, j)} for {@code j} up to the largest column.
   * Entries past the range of a long saturate at {@link Long#MAX_VALUE}.
   */
  private final long[][] binomial;

  /**
   * @param n the longest bit string.
   * @param column the largest value of the smaller of the counts of 0s and 1s.
   */
  EadesMcKay(int n, int column) {
    this.binomial = binomialTable(n, column);
  }

  /**
   * Pascal's triangle up to row {@code n} and column {@code column}, where entries past
   * the range of a long saturate at {@link Long#MAX_VALUE}.
   */
  static long[][] binomialTable(int n, int column) {
    long[][] table = new long[n + 1][column + 1];
    for(int a = 0; a <= n; a++) {
      table[a][0] = 1;
      for(int j = 1; j <= column && j <= a; j++) {
        long sum = table[a - 1][j - 1] + table[a - 1][j];
        table[a][j] = sum < 0 ? Long.MAX_VALUE : sum;
      }
    }
    return table;
  }

  /** {@code C(a, j)}, where {@code min(j, a - j)} is at most the largest column. */
  long choose(int a, int j) {
    return binomial[a][Math.min(j, a - j)];
  }

  /**
   * The rank of a bit string, where the bit string starts at {@code from} and has
   * {@code zeros} 0s and {@code ones} 1s.
   */
  long rank(int[] bits, int from, int zeros, int ones) {
    long offset = 0;
    boolean negative = false;
    int i = from;
    while(zeros > 0 && ones > 0) {
      if(bits[i] == 0) {
        i++;
        zeros--;
      }
      else {
        long skipped = choose(zeros - 1 + ones, ones);
        long reversed = choose(zeros - 2 + ones, ones - 1);
        if(bits[i + 1] == 0) {
          // 10 followed by the reverse of E(zeros-1, ones-1).
          offset = negative ? offset - (skipped + reversed - 1) : offset + skipped + reversed - 1;
          negative = !negative;
          zeros--;
          ones--;
        }
        else {
          offset = negative ? offset - (skipped + reversed) : offset + skipped + reversed;
          ones -= 2;
        }
        i += 2;
      }
    }
    return offset;
  }

  /** Writes the bit string of a rank, starting at {@code from}. */
  void unrank(long rank, int[] bits, int from, int zeros, int ones) {
    int i = from;
    while(zeros > 0 && ones > 0) {
      long skipped = choose(zeros - 1 + ones, ones);
      if(rank < skipped) {
        bits[i++] = 0;
        zeros--;
        continue;
      }
      rank -= skipped;
      long reversed = choose(zeros - 2 + ones, ones - 1);
      bits[i++] = 1;
      if(rank < reversed) {
        bits[i++] = 0;
        rank = reversed - 1 - rank;
        zeros--;
        ones--;
      }
      else {
        bits[i++] = 1;
        rank -= reversed;
        ones -= 2;
      }
    }
    while(zeros-- > 0) {
      bits[i++] = 0;
    }
    while(ones-- > 0) {
      bits[i++] = 1;
    }
  }

  /**
   * Returns the two positions where the bit strings of ranks {@code rank} and
   * {@code rank + 1} differ, packed into the high and low halves of a long, without
   * writing either bit string.  The bit strings follow the same path through the
   * recursive definition until {@code rank} is the last bit string of a block: the last
   * bit string of {@code 0E(s-1,t)} is {@code 01..10..0}, which becomes
   * {@code 101..10..0}, and the last bit string of the reversed {@code 10E(s-1,t-1)} is
   * {@code 10..01..1}, which becomes {@code 110..01..1}.
   */
  long swap(long rank, int zeros, int ones) {
    int i = 0;
    while(true) {
      long skipped = choose(zeros - 1 + ones, ones);
      if(rank + 1 < skipped) {
        i++;
        zeros--;
        continue;
      }
      if(rank + 1 == skipped) {
        return ((long)i << 32) | (i + 1);
      }
      rank -= skipped;
      long reversed = choose(zeros - 2 + ones, ones - 1);
      if(rank + 1 < reversed) {
        // both are in the reversed block, as ranks reversed - 2 - rank and reversed - 1 - rank.
        rank = reversed - 2 - rank;
        i += 2;
        zeros--;
        ones--;
        continue;
      }
      if(rank + 1 == reversed) {
        return ((long)(i + 1) << 32) | (i + 1 + zeros);
      }
      rank -= reversed;
      i += 2;
      ones -= 2;
    }
  }
}
