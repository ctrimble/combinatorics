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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * The permutations of length {@code k} of any domain in two-change order, a rankable
 * order for every length and every repetition, including shorter permutations with
 * restricted repetition, where {@link ReflectedPermutations} and {@link MultisetSwapPermutations}
 * do not apply.
 *
 * <p>
 * A change is replacing the element of one position with another element of the domain, or
 * swapping the elements of two positions.  Most permutations differ from the one before
 * them by one change; a few differ by two changes, and no step needs more than two.  This
 * guarantee comes from exhaustive checks, not from a proof: over every length of every
 * domain with up to 6 unique values, each repeated up to 4 times, and at most 11 elements,
 * every permutation appears once, no step makes more than two changes, 0.012% of steps
 * make two, and permutations of every element never make two.  Domains without like
 * elements can make two changes in a step too, so when
 * {@link PermutationOrder#REFLECTED} or {@link PermutationOrder#MULTISET_SWAP} supports a domain,
 * prefer it.
 *
 * <p>
 * The order peels the first unique value {@code t}, with repetition {@code m}.  Every
 * permutation is a permutation of the other elements, of some length {@code k - j},
 * together with a bit string of length {@code k} that marks the {@code j} positions of
 * {@code t} with 0.  Permutations are grouped by {@code j}, from {@code min(m, k)} copies
 * of {@code t} down.  A group is a grid: its rows are the permutations of the other
 * elements in this order, and its columns are the bit strings in the homogeneous order
 * of Eades and McKay (Knuth, <i>The Art of Computer Programming</i>, Volume 4A, section
 * 7.2.1.3).  Moving to a neighbouring row changes the permutation of the other elements by
 * at most two changes, and moving to a neighbouring column swaps a copy of {@code t} with
 * another element.  Each group is walked by a fixed path made of up to three
 * boustrophedon pieces, chosen so that one group ends next to where the next one starts:
 * the step between groups replaces one copy of {@code t} and makes at most one more
 * change.  The first permutation lists the values in domain order.
 *
 * <p>
 * Because every path is a fixed pattern of boustrophedon pieces, the rank of a cell is a
 * few multiplications, and the rank of a permutation is the rank of its bit string and
 * the rank of the permutation of the other elements, one unique value at a time.
 * Ranking and unranking take {@code O(k * d)} steps for {@code d} unique values, and an
 * iterator step takes {@code O(k)} steps.
 *
 * @author Christian Trimble
 *
 * @param <T> the type of the elements being permuted.
 */
final class TwoChangePermutations<T> extends AbstractIndexedCombinatoric<T> {
  /**
   * The repetition of each level.  Level {@code l} holds unique value
   * {@code distinct - 1 - l}, so the last level holds the first unique value, which is
   * peeled first.
   */
  private final int[] levelCount;
  /** The number of elements with a level less than each level. */
  private final int[] below;
  /** {@code words[l][length]} is the number of words of a length over levels 0 to l. */
  private final long[][] words;
  /**
   * {@code groups[l][length]} are the groups of the words of a length over levels 0 to l,
   * in order, for every length a permutation can give that level.  Null for level 0 and
   * for lengths no permutation gives.
   */
  private final Group[][][] groups;
  /** The Eades-McKay order of the bit strings of every level. */
  private final EadesMcKay bitStrings;

  /**
   * Creates the two-change order permutations of length {@code k} of a domain.
   *
   * @param k the length of the permutations.
   * @param domain the elements that make up the permutations.
   * @throws ArithmeticException if there are more than {@link Long#MAX_VALUE} permutations.
   */
  TwoChangePermutations(int k, Domain<T> domain) {
    super(k, domain);
    if(oversized) {
      throw new ArithmeticException("Two-change order ranks every step, so it cannot list the "
          + computeExactSize(k, this.domain) + " permutations, more than " + Long.MAX_VALUE
          + "; use another order, such as LEXICOGRAPHIC, to visit them.");
    }
    this.levelCount = levelCounts(domainRepetition);
    this.below = new int[distinct];
    for(int l = 1; l < distinct; l++) {
      below[l] = below[l - 1] + levelCount[l - 1];
    }
    this.bitStrings = new EadesMcKay(k, column(levelCount));
    this.words = wordCounts(k, levelCount, bitStrings);
    this.groups = new Group[distinct][][];
    int total = below.length == 0 ? 0 : below[distinct - 1] + levelCount[distinct - 1];
    for(int l = 1; l < distinct; l++) {
      groups[l] = new Group[k + 1][];
      int higher = total - below[l] - levelCount[l];
      int from = Math.max(0, k - higher);
      int to = Math.min(k, below[l] + levelCount[l]);
      for(int length = from; length <= to; length++) {
        groups[l][length] = groups(l, length);
      }
    }
  }

  /**
   * Creates the two-change order permutations of length {@code k} of a domain.
   *
   * @param k the length of the permutations.
   * @param domain the elements that make up the permutations.
   * @throws ArithmeticException if there are more than {@link Long#MAX_VALUE} permutations.
   */
  TwoChangePermutations(int k, T[] domain) {
    this(k, Domain.of(domain));
  }

  private static int[] levelCounts(int[] repetition) {
    int distinct = repetition.length;
    int[] counts = new int[distinct];
    for(int l = 0; l < distinct; l++) {
      counts[l] = repetition[distinct - 1 - l];
    }
    return counts;
  }

  /**
   * The largest binomial column used: the bit strings of level {@code l} have at most
   * {@code levelCount[l]} 0s and at most {@code below[l]} 1s.
   */
  private static int column(int[] levelCount) {
    int column = 0;
    int below = 0;
    for(int l = 0; l < levelCount.length; l++) {
      column = Math.max(column, Math.min(levelCount[l], below));
      below += levelCount[l];
    }
    return column;
  }

  /** The number of words of each length up to {@code k} over each prefix of the levels, saturating. */
  private static long[][] wordCounts(int k, int[] levelCount, EadesMcKay bitStrings) {
    long[][] words = new long[levelCount.length][k + 1];
    int below = 0;
    for(int l = 0; l < levelCount.length; l++) {
      int m = levelCount[l];
      for(int length = 0; length <= k; length++) {
        if(l == 0) {
          words[l][length] = length <= m ? 1 : 0;
          continue;
        }
        long sum = 0;
        for(int j = Math.max(0, length - below); j <= Math.min(m, length); j++) {
          long rest = words[l - 1][length - j];
          if(rest == 0) {
            continue;
          }
          sum = Utils.saturatedAdd(sum, Utils.saturatedMultiply(bitStrings.choose(length, j), rest));
        }
        words[l][length] = sum;
      }
      below += m;
    }
    return words;
  }

  @Override
  protected boolean isCombination() {
    return false;
  }

  @Override
  protected long computeSize(int k, Domain<T> domain) {
    int[] counts = levelCounts(domain.multiplicities());
    if(counts.length == 0) {
      return k == 0 ? 1 : 0;
    }
    long size = wordCounts(k, counts, new EadesMcKay(k, column(counts)))[counts.length - 1][k];
    if(size == Long.MAX_VALUE) {
      throw new ArithmeticException("More than Long.MAX_VALUE permutations");
    }
    return size;
  }

  /** The kinds of path through a group, by its place among the groups of a length. */
  private static final int SINGLE = 0;
  private static final int FIRST = 1;
  private static final int MIDDLE = 2;
  private static final int LAST = 3;

  /** The groups of the words of a length over levels 0 to {@code level}, in order. */
  private Group[] groups(int level, int length) {
    int most = Math.min(levelCount[level], length);
    int least = Math.max(0, length - below[level]);
    int count = most - least + 1;
    Group[] result = new Group[count];
    long offset = 0;
    for(int g = 0; g < count; g++) {
      int j = most - g;
      long columns = bitStrings.choose(length, j);
      long rows = words[level - 1][length - j];
      int kind = count == 1 ? SINGLE : g == 0 ? FIRST : g == count - 1 ? LAST : MIDDLE;
      Group group;
      if(level == 1) {
        // the other elements are copies of one value: one row, in alternating directions.
        group = new Group(j, offset, rows, columns, g % 2 == 1, null);
      }
      else {
        group = new Group(j, offset, rows, columns, kind == MIDDLE || kind == LAST, shape(rows, columns, j, kind));
      }
      result[g] = group;
      offset = Math.addExact(offset, group.size);
    }
    return result;
  }

  /**
   * The path through a grid of {@code rows} by {@code columns} cells, as boustrophedon
   * pieces.  Every path except the last starts in row 0, with the copies of the peeled
   * value at the back (in front for the first group), and every path except the first
   * ends in row 0 with the copies of the peeled value at or next to the back.  Column
   * {@code c} is bit string {@code c} in Eades-McKay order for the first group, and bit
   * string {@code columns - 1 - c} for the others.
   */
  private static Snake[] shape(long rows, long columns, int j, int kind) {
    List<Snake> s = new ArrayList<Snake>(3);
    long r = rows;
    long c = columns;
    switch (kind) {
      case SINGLE:
      case LAST:
        s.add(new Snake(0, r - 1, 0, c - 1, true));
        break;
      case FIRST:
        if(r % 2 == 1) {
          if(c >= 2) {
            s.add(new Snake(0, r - 1, 0, c - 2, true));
          }
          s.add(new Snake(c - 1, c - 1, r - 1, 0, false));
        }
        else if(c % 2 == 0) {
          s.add(new Snake(0, c - 2, 0, 1, false));
          if(r > 2) {
            s.add(new Snake(2, r - 1, c - 2, 0, true));
          }
          s.add(new Snake(c - 1, c - 1, r - 1, 0, false));
        }
        else {
          s.add(new Snake(0, c - 3, 0, 1, false));
          if(r > 2) {
            s.add(new Snake(2, r - 1, c - 3, 0, true));
          }
          s.add(new Snake(r - 1, 0, c - 2, c - 1, true));
        }
        break;
      default:
        if(r % 2 == 0) {
          s.add(new Snake(0, 0, 0, r - 1, false));
          s.add(new Snake(r - 1, 0, 1, c - 1, true));
        }
        else if(c % 2 == 0) {
          s.add(new Snake(0, 0, 0, r - 1, false));
          s.add(new Snake(r - 1, 2, 1, c - 1, true));
          s.add(new Snake(c - 1, 1, 1, 0, false));
        }
        else {
          s.add(new Snake(0, r - 1, 0, 1, true));
          s.add(new Snake(r - 1, 2, 2, c - 1, true));
          s.add(new Snake(c - 1, 2, 1, 0, false));
          if(j == 1) {
            // walk the same path backwards, from (0, 2) to (0, 0).
            List<Snake> reversed = new ArrayList<Snake>(3);
            for(int i = s.size() - 1; i >= 0; i--) {
              reversed.add(s.get(i).reverse());
            }
            s = reversed;
          }
        }
    }
    return s.toArray(new Snake[0]);
  }

  /**
   * A boustrophedon piece of a path through a grid: it walks the minor range forward on
   * even steps of the major range and backward on odd steps.  Ranges go from one end to
   * the other, up or down by one.
   */
  private static final class Snake {
    final long majorStart;
    final long majorStep;
    final long majorLength;
    final long minorStart;
    final long minorStep;
    final long minorLength;
    final boolean majorIsRow;
    final boolean reversed;
    final long size;

    Snake(long majorFrom, long majorTo, long minorFrom, long minorTo, boolean majorIsRow) {
      this(majorFrom, majorTo >= majorFrom ? 1 : -1, Math.abs(majorTo - majorFrom) + 1, minorFrom, minorTo >= minorFrom ? 1 : -1,
          Math.abs(minorTo - minorFrom) + 1, majorIsRow, false);
    }

    private Snake(long majorStart, long majorStep, long majorLength, long minorStart, long minorStep, long minorLength, boolean majorIsRow,
        boolean reversed) {
      this.majorStart = majorStart;
      this.majorStep = majorStep;
      this.majorLength = majorLength;
      this.minorStart = minorStart;
      this.minorStep = minorStep;
      this.minorLength = minorLength;
      this.majorIsRow = majorIsRow;
      this.reversed = reversed;
      this.size = Math.multiplyExact(majorLength, minorLength);
    }

    Snake reverse() {
      return new Snake(majorStart, majorStep, majorLength, minorStart, minorStep, minorLength, majorIsRow, !reversed);
    }

    /** The index of a cell in this piece, or -1 if the piece does not hold it. */
    long index(long row, long column) {
      long major = majorIsRow ? row : column;
      long minor = majorIsRow ? column : row;
      long i = (major - majorStart) * majorStep;
      if(i < 0 || i >= majorLength) {
        return -1;
      }
      long p = (minor - minorStart) * minorStep;
      if(p < 0 || p >= minorLength) {
        return -1;
      }
      if((i & 1) == 1) {
        p = minorLength - 1 - p;
      }
      long x = i * minorLength + p;
      return reversed ? size - 1 - x : x;
    }

    long row(long x) {
      return majorIsRow ? major(x) : minor(x);
    }

    long column(long x) {
      return majorIsRow ? minor(x) : major(x);
    }

    private long major(long x) {
      if(reversed) {
        x = size - 1 - x;
      }
      return majorStart + (x / minorLength) * majorStep;
    }

    private long minor(long x) {
      if(reversed) {
        x = size - 1 - x;
      }
      long i = x / minorLength;
      long p = x - i * minorLength;
      if((i & 1) == 1) {
        p = minorLength - 1 - p;
      }
      return minorStart + p * minorStep;
    }
  }

  /**
   * The words with {@code j} copies of the peeled value: a grid of the words of the other
   * levels by the bit strings, and the path through it.
   */
  private static final class Group {
    final int j;
    final long offset;
    final long rows;
    final long columns;
    final long size;
    /** True if column {@code c} holds bit string {@code columns - 1 - c}. */
    final boolean reflected;
    /** The pieces of the path, or null for one row walked straight. */
    final Snake[] snakes;
    final long[] starts;

    Group(int j, long offset, long rows, long columns, boolean reflected, Snake[] snakes) {
      this.j = j;
      this.offset = offset;
      this.rows = rows;
      this.columns = columns;
      this.size = Math.multiplyExact(rows, columns);
      this.reflected = reflected;
      this.snakes = snakes;
      if(snakes == null) {
        this.starts = null;
        return;
      }
      this.starts = new long[snakes.length + 1];
      for(int i = 0; i < snakes.length; i++) {
        starts[i + 1] = starts[i] + snakes[i].size;
      }
      if(starts[snakes.length] != size) {
        throw new IllegalStateException("The path through a " + rows + " by " + columns + " group does not cover it");
      }
    }

    /** The index along the path of the cell with a row and a bit string rank. */
    long index(long row, long bitString) {
      long column = reflected ? columns - 1 - bitString : bitString;
      if(snakes == null) {
        return column;
      }
      for(int i = 0; i < snakes.length; i++) {
        long x = snakes[i].index(row, column);
        if(x >= 0) {
          return starts[i] + x;
        }
      }
      throw new IllegalStateException("The path through the group misses a cell");
    }

    private int piece(long x) {
      int i = 0;
      while(starts[i + 1] <= x) {
        i++;
      }
      return i;
    }

    /** The row of the cell at an index along the path. */
    long row(long x) {
      if(snakes == null) {
        return 0;
      }
      int i = piece(x);
      return snakes[i].row(x - starts[i]);
    }

    /** The bit string rank of the cell at an index along the path. */
    long bitString(long x) {
      long column;
      if(snakes == null) {
        column = x;
      }
      else {
        int i = piece(x);
        column = snakes[i].column(x - starts[i]);
      }
      return reflected ? columns - 1 - column : column;
    }

    /** {@link #move(long, long)} when the step moves to the next row. */
    static final long ROW_UP = -1;
    /** {@link #move(long, long)} when the step moves to the previous row. */
    static final long ROW_DOWN = -2;
    /** {@link #move(long, long)} when the step is not to a neighbouring cell. */
    static final long OTHER = -3;

    /**
     * Classifies the step between two neighbouring indices along the path: the smaller
     * bit string rank when the step moves to a neighbouring column, {@link #ROW_UP} or
     * {@link #ROW_DOWN} when it moves to a neighbouring row, and {@link #OTHER} otherwise.
     * Steps inside one piece of the path take two divisions.
     */
    long move(long x, long y) {
      if(snakes == null) {
        return reflected ? columns - 1 - Math.max(x, y) : Math.min(x, y);
      }
      int i = piece(x);
      if(y < starts[i] || y >= starts[i + 1]) {
        return classify(row(x), row(y), bitString(x), bitString(y));
      }
      Snake s = snakes[i];
      long a = x - starts[i];
      long b = y - starts[i];
      if(s.reversed) {
        a = s.size - 1 - a;
        b = s.size - 1 - b;
      }
      long qa = a / s.minorLength;
      long qb = b / s.minorLength;
      if(qa == qb) {
        long pa = a - qa * s.minorLength;
        long pb = b - qb * s.minorLength;
        if((qa & 1) == 1) {
          pa = s.minorLength - 1 - pa;
          pb = s.minorLength - 1 - pb;
        }
        long from = s.minorStart + pa * s.minorStep;
        long to = s.minorStart + pb * s.minorStep;
        return s.majorIsRow ? columnMove(from, to) : rowMove(from, to);
      }
      long from = s.majorStart + qa * s.majorStep;
      long to = s.majorStart + qb * s.majorStep;
      return s.majorIsRow ? rowMove(from, to) : columnMove(from, to);
    }

    private long columnMove(long from, long to) {
      long low = Math.min(from, to);
      return reflected ? columns - 2 - low : low;
    }

    private static long rowMove(long from, long to) {
      return to > from ? ROW_UP : ROW_DOWN;
    }

    private static long classify(long fromRow, long toRow, long fromBitString, long toBitString) {
      if(fromRow == toRow && Math.abs(toBitString - fromBitString) == 1) {
        return Math.min(fromBitString, toBitString);
      }
      if(fromBitString == toBitString && Math.abs(toRow - fromRow) == 1) {
        return toRow > fromRow ? ROW_UP : ROW_DOWN;
      }
      return OTHER;
    }
  }

  /** The group of a level and length that holds a rank. */
  private static Group find(Group[] groups, long rank) {
    int low = 0;
    int high = groups.length - 1;
    while(low < high) {
      int middle = (low + high + 1) >>> 1;
      if(groups[middle].offset <= rank) {
        low = middle;
      }
      else {
        high = middle - 1;
      }
    }
    return groups[low];
  }

  /**
   * Writes the rank and the length of the word over levels 0 to each level of a state
   * into {@code ranks} and {@code lengths}, and returns the rank of the state, or -1 if
   * the state is not a permutation of the domain.
   */
  private long rank(int[] state, long[] ranks, int[] lengths) {
    if(distinct == 0) {
      return k == 0 ? 0 : -1;
    }
    int[] word = new int[k];
    int[] counts = new int[distinct];
    for(int p = 0; p < k; p++) {
      int level = distinct - 1 - state[p];
      if(++counts[level] > levelCount[level]) {
        return -1;
      }
      word[p] = level;
    }
    int[] bits = new int[k];
    int[] copies = new int[distinct];
    long[] bitStringRanks = new long[distinct];
    int length = k;
    for(int level = distinct - 1; level >= 1; level--) {
      lengths[level] = length;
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
      copies[level] = length - out;
      bitStringRanks[level] = bitStrings.rank(bits, 0, length - out, out);
      length = out;
    }
    lengths[0] = length;
    long rank = 0;
    ranks[0] = 0;
    for(int level = 1; level < distinct; level++) {
      Group[] levelGroups = groups[level][lengths[level]];
      Group group = levelGroups[levelGroups[0].j - copies[level]];
      rank = group.offset + group.index(rank, bitStringRanks[level]);
      ranks[level] = rank;
    }
    return rank;
  }

  @Override
  protected long rank(int[] state) {
    return rank(state, new long[Math.max(1, distinct)], new int[Math.max(1, distinct)]);
  }

  @Override
  protected void unrank(long rank, int[] state) {
    if(distinct == 0) {
      return;
    }
    int[] lengths = new int[distinct];
    int[] copies = new int[distinct];
    long[] bitStringRanks = new long[distinct];
    int length = k;
    for(int level = distinct - 1; level >= 1; level--) {
      lengths[level] = length;
      Group group = find(groups[level][length], rank);
      long x = rank - group.offset;
      copies[level] = group.j;
      bitStringRanks[level] = group.bitString(x);
      rank = group.row(x);
      length -= group.j;
    }
    // build the word over the levels up to each level, in place, from the back.
    Arrays.fill(state, 0, length, distinct - 1);
    int[] bits = new int[k];
    for(int level = 1; level < distinct; level++) {
      int next = lengths[level];
      bitStrings.unrank(bitStringRanks[level], bits, 0, copies[level], next - copies[level]);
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

  /** The start of the rank of the word over levels 0 to each level, two ints each. */
  private int ranksStart() {
    return STATE + k;
  }

  /** The start of the length of the word over levels 0 to each level. */
  private int lengthsStart() {
    return ranksStart() + 2 * distinct;
  }

  /**
   * The scratch array caches the last state that a step reached, so consecutive steps do
   * not rank the state again.  It holds a copy of that state, and the rank and length of
   * the word over levels 0 to each level of that state.
   */
  @Override
  protected int[] newScratch() {
    return new int[lengthsStart() + distinct];
  }

  @Override
  protected boolean successor(int[] state, int[] scratch) {
    return step(state, scratch, 1);
  }

  @Override
  protected boolean predecessor(int[] state, int[] scratch) {
    return step(state, scratch, -1);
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
    long[] ranks = new long[distinct];
    int[] lengths = new int[distinct];
    rank(state, ranks, lengths);
    for(int level = 0; level < distinct; level++) {
      putLong(scratch, ranksStart() + 2 * level, ranks[level]);
      scratch[lengthsStart() + level] = lengths[level];
    }
    System.arraycopy(state, 0, scratch, STATE, k);
    scratch[VALID] = 1;
  }

  /**
   * Moves a state one step forward or back.  A step inside a group moves to a
   * neighbouring cell: a neighbouring row moves the word over the lower levels one step,
   * and a neighbouring column swaps two positions of the word over this level.  A step
   * between groups writes the word over this level again.
   */
  private boolean step(int[] state, int[] scratch, int direction) {
    if(distinct < 2) {
      return false;
    }
    if(scratch[VALID] == 0 || !Arrays.equals(state, 0, k, scratch, STATE, STATE + k)) {
      cache(state, scratch);
    }
    int level = distinct - 1;
    long rank = getLong(scratch, ranksStart() + 2 * level);
    long next = rank + direction;
    if(next < 0 || next >= size) {
      return false;
    }
    while(true) {
      int length = scratch[lengthsStart() + level];
      Group[] levelGroups = groups[level][length];
      Group group = find(levelGroups, rank);
      if(next < group.offset || next >= group.offset + group.size) {
        rewrite(state, scratch, level, next);
        return true;
      }
      long move = group.move(rank - group.offset, next - group.offset);
      putLong(scratch, ranksStart() + 2 * level, next);
      if(move >= 0) {
        long positions = bitStrings.swap(move, group.j, length - group.j);
        swap(state, scratch, level, (int)(positions >>> 32), (int)positions);
        return true;
      }
      if(move == Group.ROW_UP || move == Group.ROW_DOWN) {
        level--;
        rank = getLong(scratch, ranksStart() + 2 * level);
        next = move == Group.ROW_UP ? rank + 1 : rank - 1;
        continue;
      }
      rewrite(state, scratch, level, next);
      return true;
    }
  }

  /**
   * Swaps the elements at two positions of the word over levels 0 to {@code level}, which
   * are the positions of the state that hold those levels.
   */
  private void swap(int[] state, int[] scratch, int level, int first, int second) {
    int minValue = distinct - 1 - level;
    int index = 0;
    int firstPosition = -1;
    for(int p = 0; p < k; p++) {
      if(state[p] >= minValue) {
        if(index == first) {
          firstPosition = p;
        }
        else if(index == second) {
          int value = state[firstPosition];
          state[firstPosition] = state[p];
          state[p] = value;
          scratch[STATE + firstPosition] = state[firstPosition];
          scratch[STATE + p] = state[p];
          return;
        }
        index++;
      }
    }
  }

  /**
   * Writes the word over levels 0 to {@code level} at a rank into the positions of the
   * state that hold those levels, and caches the ranks and lengths of the levels below.
   */
  private void rewrite(int[] state, int[] scratch, int level, long rank) {
    long[] ranks = new long[level + 1];
    int[] lengths = new int[level + 1];
    rewrite(state, level, rank, scratch[lengthsStart() + level], ranks, lengths);
    for(int l = 0; l <= level; l++) {
      putLong(scratch, ranksStart() + 2 * l, ranks[l]);
      scratch[lengthsStart() + l] = lengths[l];
    }
    System.arraycopy(state, 0, scratch, STATE, k);
  }

  /**
   * Writes the word of a length over levels 0 to {@code level} at a rank into the positions
   * of the state that hold those levels, and writes the rank and length of the word over
   * levels 0 to each level up to {@code level}.
   */
  private void rewrite(int[] state, int level, long rank, int length, long[] ranks, int[] lengths) {
    int[] copies = new int[level + 1];
    long[] bitStringRanks = new long[level + 1];
    for(int l = level; l >= 1; l--) {
      lengths[l] = length;
      ranks[l] = rank;
      Group group = find(groups[l][length], rank);
      long x = rank - group.offset;
      copies[l] = group.j;
      bitStringRanks[l] = group.bitString(x);
      rank = group.row(x);
      length -= group.j;
    }
    ranks[0] = 0;
    lengths[0] = length;
    int[] word = new int[lengths[level]];
    int[] bits = new int[lengths[level]];
    for(int l = 1; l <= level; l++) {
      int next = lengths[l];
      bitStrings.unrank(bitStringRanks[l], bits, 0, copies[l], next - copies[l]);
      int q = length;
      for(int p = next - 1; p >= 0; p--) {
        word[p] = bits[p] == 0 ? l : word[--q];
      }
      length = next;
    }
    int minValue = distinct - 1 - level;
    int index = 0;
    for(int p = 0; p < k; p++) {
      if(state[p] >= minValue) {
        state[p] = distinct - 1 - word[index++];
      }
    }
  }

  /**
   * {@inheritDoc}
   *
   * <p>
   * This walk keeps the rank and length of the word over each level in local arrays, so it
   * does not check a cache against the state.  It reports the interchange of a column move
   * directly, and the change over the state when a step writes a word again.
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
    long[] ranks = new long[distinct];
    int[] lengths = new int[distinct];
    rank(state, ranks, lengths);
    int[] previous = state.clone();
    int[] changed = new int[k];
    for(long index = fromIndex + 1; index < toIndex; index++) {
      int level = distinct - 1;
      long rank = ranks[level];
      long next = rank + 1;
      while(true) {
        int length = lengths[level];
        Group group = find(groups[level][length], rank);
        if(next < group.offset || next >= group.offset + group.size) {
          rewrite(state, level, next, length, ranks, lengths);
          ChangeWalker.report(previous, state, 0, k, values, element, changed, visitor);
          break;
        }
        long move = group.move(rank - group.offset, next - group.offset);
        ranks[level] = next;
        if(move >= 0) {
          // a column move swaps a copy of this level's value with a lower level element.
          long positions = bitStrings.swap(move, group.j, length - group.j);
          int first = (int)(positions >>> 32);
          int second = (int)positions;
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
          previous[a] = state[a];
          previous[b] = state[b];
          T value = element[a];
          element[a] = element[b];
          element[b] = value;
          visitor.interchange(element[a], a, element[b], b);
          break;
        }
        if(move == Group.ROW_UP || move == Group.ROW_DOWN) {
          level--;
          rank = ranks[level];
          next = move == Group.ROW_UP ? rank + 1 : rank - 1;
          continue;
        }
        rewrite(state, level, next, length, ranks, lengths);
        ChangeWalker.report(previous, state, 0, k, values, element, changed, visitor);
        break;
      }
      visitor.visit();
    }
  }
}
