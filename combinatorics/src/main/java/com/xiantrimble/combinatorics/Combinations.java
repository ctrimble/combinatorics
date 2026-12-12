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
import java.util.NoSuchElementException;

/**
 * A collection class that contains the combinations of a set of elements.  This implementation accounts for duplicate elements in the domain.
 * 
 * @author Christian Trimble
 *
 * @param <T> The type of element being combined.
 */
public class Combinations<T>
    extends AbstractCombinatoric<T>
{
  /** The ranking table, built on first use.  See {@link #above()}. */
  private volatile long[][] above;

  /**
   * Creates a new Combinations object over the domain.
   * 
   * @param k the length of the combinations.
   * @param domain the elements that make up the combinations.
   */
  public Combinations(int k, T[] domain) {
    super(k, domain);
  }

  /**
   * Creates a new Combinations object over the domain.
   *
   * @param k the length of the combinations.
   * @param domain the elements that make up the combinations.
   */
  public Combinations(int k, Domain<T> domain) {
    super(k, domain);
  }


  /**
   * Returns an iterator over this collection.
   */
  @Override
  public CombinatoricIterator<T> iterator() {
    return new CombinationIterator(0, size, 0);
  }


  @Override
  protected CombinatoricIterator<T> iterator(long fromIndex, long toIndex, long nextIndex) {
    return new CombinationIterator(fromIndex, toIndex, nextIndex);
  }

  /**
   * Computes the number of combinations for the specified length and domain.
   * 
   * @param k the length of the combinations.
   * @param domain the elements to be combined.
   */
  @Override
  protected long computeSize(int k, Domain<T> domain) {
    return CombMathUtils.c(k, domain.toMultiplicity());
  }

  /**
   * Returns the lexicographic rank of the combination, or -1 if it is not a combination
   * of this collection.  Combinations must list their elements in domain order.
   */
  @Override
  public long longIndexOf(T[] element) {
    if(element == null || element.length != k) {
      return -1;
    }
    long[][] above = above();
    int distinct = domainValues.length;
    long index = 0;
    int v = 0; // the value index of the previous position.
    int used = 0; // the number of times value v has been used.
    for(int pos = 0; pos < k; pos++) {
      // find the value of this position, which is at or after the previous value.
      int value = v;
      while(value < distinct && !domainValues[value][0].equals(element[pos])) {
        value++;
      }
      if(value == distinct) {
        return -1;
      }
      int remaining = k - pos - 1;
      // count the combinations that place a smaller value at this position.
      for(int smaller = v; smaller < value; smaller++) {
        int cap = domainMultiplicity[smaller] - (smaller == v ? used : 0) - 1;
        for(int t = 0; t <= cap && t <= remaining; t++) {
          index += above[remaining - t][smaller + 1];
        }
      }
      if(value != v) {
        used = 0;
      }
      if(++used > domainMultiplicity[value]) {
        return -1;
      }
      v = value;
    }
    return index;
  }

  /**
   * Returns the table where {@code above[j][v]} is the number of combinations of length
   * {@code j} that only use the unique values with indices {@code v} and greater.
   */
  private long[][] above() {
    long[][] table = above;
    if(table == null) {
      int distinct = domainMultiplicity.length;
      table = new long[k + 1][distinct + 1];
      for(int v = 0; v <= distinct; v++) {
        table[0][v] = 1;
      }
      for(int v = distinct - 1; v >= 0; v--) {
        for(int j = 1; j <= k; j++) {
          long count = 0;
          for(int t = 0; t <= domainMultiplicity[v] && t <= j; t++) {
            count += table[j - t][v + 1];
          }
          table[j][v] = count;
        }
      }
      above = table;
    }
    return table;
  }

  /**
   * Validates candidates by ranking them, without unranking.
   */
  @SuppressWarnings("unchecked")
  @Override
  protected long locate(Object o) {
    if(!(o instanceof Object[])) {
      return -1;
    }
    return longIndexOf((T[])o);
  }

  /**
   * The iterator that produces the individual elements for this Combinations object.
   * 
   * @author Christian Trimble
   *
   */
  protected class CombinationIterator
      extends AbstractCombinatoric<T>.AbstractCombinatoricIterator
  {
    protected T[] next;
    protected T[] previous;
    protected int[] domainMultiplicity;
    protected DomainPointer[] indices;

    protected CombinationIterator(long startIndex, long endIndex, long nextIndex) {
      super(startIndex, endIndex, nextIndex);
      next = newComponentArray(k);
      previous = newComponentArray(k);
      domainMultiplicity = domain.toMultiplicity();
      indices = new DomainPointer[domainMultiplicity.length];
      indices[indices.length - 1] = new DomainPointer();
      int toRight = domain.totalSize();
      int ni = 0;
      long currentCombs = 0;
      for(int i = 0; i < domainMultiplicity.length; i++) {
        indices[i] = new DomainPointer();
        indices[i].toRight = toRight -= domainMultiplicity[i];
        indices[i].index = ni;
        for(int count = Math.min(domainMultiplicity[i], k - ni); count >= 0; count--) {
          indices[i].count = count;
          long combsToRight = CombMathUtils.c(k - ni - count, domainMultiplicity, i + 1, domainMultiplicity.length);
          if(currentCombs + combsToRight <= startIndex + nextIndex) {
            currentCombs += combsToRight;
            continue;
          }
          for(int j = 0; j < indices[i].count; j++) {
            next[ni++] = domainValues[i][j];
          }
          break;
        }
      }
    }

    /**
     * Returns the next combination of the elements.
     * 
     * @throws NoSuchElementException if the end of the elements has been reached.
     */
    @Override
    public T[] next() {
      if(startIndex + nextIndex >= endIndex) throw new NoSuchElementException(); // we may just want to do this in the next method.
      
      // reset the next array if needed.
      if(startIndex + nextIndex == 0) {
        for(int i = 0, used = 0; i < indices.length && used < k; used += domainMultiplicity[i++]) {
          indices[i].index = used;
          indices[i].count = Math.min(k - used, domainMultiplicity[i]);
          for(int j = 0; j < indices[i].count; j++) {
            next[indices[i].index + j] = domainValues[i][j];
          }
        }
      }

      // set both values to the the next value.
      for(int i = 0; i < next.length; i++) previous[i] = next[i];
      nextIndex++;

      if(startIndex + nextIndex != endIndex) {

        // DIAGRAM OF INDICIES ARRAY: DOMAIN MULTIPLICITY: (3,3,1,3,2), CURRENT COMBINATION MULTIPLICITY: (3,2,0,1,1)
        // Position  | 0 | 1 | 2 | 3 | 4
        // Index     | 0 | 3 | 5 | 5 | 6
        // Count     | 3 | 2 | 0 | 1 | 1
        // ToRight   | 9 | 6 | 5 | 2 | 0

        // advance the indices.
        int cur = domainMultiplicity.length - 1;
        int remaining = 0;

        // move cur backwards to find the next item to update.
        for(; cur > 0 && (indices[cur].count == 0 || indices[cur].toRight < remaining + 1); remaining += indices[cur--].count);

        // decrement the items at cur.
        indices[cur].count--;
        remaining++;

        // move forward and update indices and next.
        for(cur++; cur < indices.length; cur++) {
          indices[cur].count = Math.min(remaining, domainMultiplicity[cur]);
          indices[cur].index = indices[cur - 1].index + indices[cur - 1].count;
          remaining -= indices[cur].count;
          for(int i = 0; i < indices[cur].count; i++) {
            next[indices[cur].index + i] = domainValues[cur][i];
          }
        }
      }
      // return previous, since we advanced past the next position.
      return Arrays.copyOf(previous, previous.length);
    }

    /**
     * Returns the previous result.
     * 
     * @throws NoSuchElementException if there is no previous result to return.
     */
    @Override
    public T[] previous() {
      if(startIndex + nextIndex <= 0) throw new NoSuchElementException(); // we may just want to do this in the next method.
      
      // set both values to the the previous value.
      for(int i = 0; i < previous.length; i++) next[i] = previous[i];
      nextIndex--;

      if(startIndex + nextIndex > 0) {

        // DIAGRAM OF INDICIES ARRAY: DOMAIN MULTIPLICITY: (3,3,1,3,2), CURRENT COMBINATION MULTIPLICITY: (3,2,0,1,1)
        // Position  | 0 | 1 | 2 | 3 | 4
        // Index     | 0 | 3 | 5 | 5 | 6
        // Count     | 3 | 2 | 0 | 1 | 1
        // ToRight   | 9 | 6 | 5 | 2 | 0

        // advance the indices.
        int cur = domainMultiplicity.length - 1;
        int remaining = 0;

        // move cur backwards to find an item to increment.
        for(; cur > 0 && (remaining == 0 || indices[cur].count == domainMultiplicity[cur]); remaining += indices[cur--].count);

        // increment the items at cur.
        indices[cur].count++;
        previous[indices[cur].index + indices[cur].count - 1] = domainValues[cur][indices[cur].count - 1];
        remaining--;

        for(cur++; cur < indices.length; cur++) {
          indices[cur].count = Math.max(remaining - indices[cur].toRight, 0);
          indices[cur].index = indices[cur - 1].index + indices[cur - 1].count;
          remaining -= indices[cur].count;
          for(int i = 0; i < indices[cur].count; i++) {
            previous[indices[cur].index + i] = domainValues[cur][i];
          }
        }
      }

      // return next, since we advanced past the previous position.
      return Arrays.copyOf(next, next.length);
    }
  }

  /**
   * State information for each unique type in the domain.
   * 
   * @author Christian Trimble
   */
  private static class DomainPointer
  {
    /** The start index for this type in the current result. */
    public int index = 0;
    /** The number of elements of this type in the current result. */
    public int count = 0;
    /** The number of elements in the domain that are greater than this type. */
    public int toRight = 0; // the number of items that can occur to the right.  Would be better with the rank array.

    /**
     * Returns a string representation of this object.
     * @return a string representation of this object.
     */
    public String toString()
    {
      return "{Index:" + index + ",Count:" + count + ",ToRight:" + toRight + "}";
    }
  }


}
