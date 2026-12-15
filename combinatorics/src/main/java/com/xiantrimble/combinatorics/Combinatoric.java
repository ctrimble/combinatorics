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

import java.util.List;
import java.util.Spliterator;

/**
 * The root interface for combinations and permutations. The individual elements
 * of the combinations and permutations are returned as arrays.
 *
 * <p>
 * A combinatoric collection is a bijection between its elements and the natural
 * numbers {@code 0 .. longSize() - 1}: {@link #get(long)} maps a rank to its element
 * and {@link #longIndexOf(Object[])} maps an element back to its rank.  Iteration,
 * and {@link #stream()}, visit the elements in rank order.
 *
 * <p>
 * The {@link #spliterator()} of a combinatoric collection is sized with the full
 * {@code long} size, so {@code stream().count()} is exact even for collections with
 * more than {@link Integer#MAX_VALUE} elements, and it splits by rank range, so
 * {@code parallelStream()} divides the work without first buffering elements.
 * 
 * @author Christian Trimble
 * 
 * @param <T> the type of the elements being combined or permuted.
 */
public interface Combinatoric<T> extends List<T[]> {
  /**
   * The number of elements in each combination or permutation.
   * 
   * @return the number of elements in each combination or permutation.
   */
  public int getK();

  /**
   * The elements that are combined or permuted by this combinatoric collection.
   * 
   * @return the elements that are combined or permuted by this combinatoric collection.
   */
  public Domain<T> getDomain();

  /**
   * The size of this combinatoric collection, as a long.
   * 
   * @return the size of this combinatoric collection, as a long.
   */
  public long longSize();

  /**
   * Returns the index of an element in this combinatoric collection, or -1 if the
   * element is not in this collection.  Indices larger than {@link Integer#MAX_VALUE}
   * are reported as {@link Integer#MAX_VALUE}; use {@link #longIndexOf(Object[])} for
   * large collections.
   *
   * @param element the element to find.
   * @return the index of the element, or -1 if it is not in this collection.
   */
  public int indexOf(T[] element);

  /**
   * Returns the index (rank) of an element in this combinatoric collection, as a long.
   * This is the inverse of {@link #get(long)}.  The result is only defined for
   * elements of this collection; use {@link #contains(Object)} to test membership.
   *
   * @param element an element of this collection.
   * @return the index of the element.
   */
  public long longIndexOf(T[] element);

  /**
   * The iterator for this combinatoric collection.
   * 
   * @return the iterator for this combinatoric collection.
   */
  public CombinatoricIterator<T> iterator();

  /**
   * Returns the element at the specified index (rank).  This is the inverse of
   * {@link #longIndexOf(Object[])}.
   *
   * @param index the index of the element.
   * @return the element at the index.
   * @throws IndexOutOfBoundsException if the index is out of range.
   */
  public T[] get(long index);

  /**
   * Returns a view of the elements from {@code fromIndex}, inclusive, to {@code toIndex},
   * exclusive.
   *
   * @param fromIndex the low endpoint (inclusive) of the view.
   * @param toIndex the high endpoint (exclusive) of the view.
   * @return a view of the specified range of this collection.
   * @throws IndexOutOfBoundsException if the range is out of bounds.
   */
  public Combinatoric<T> subList(long fromIndex, long toIndex);

  /**
   * Returns a spliterator over the elements of this collection, in rank order.  The
   * spliterator reports {@link Spliterator#ORDERED}, {@link Spliterator#SIZED},
   * {@link Spliterator#SUBSIZED}, {@link Spliterator#IMMUTABLE} and
   * {@link Spliterator#NONNULL}, reports the exact {@code long} size of the collection
   * and splits by rank range.
   *
   * @return a spliterator over the elements of this collection.
   */
  @Override
  default Spliterator<T[]> spliterator() {
    return new CombinatoricSpliterator<T>(this, 0, longSize());
  }

  /**
   * Visits every element of this collection, in its order, telling the visitor only what
   * changed since the element before.  The visitor gets
   * {@link Visitor#initialize(Object[])} with the first element, then one
   * {@link Visitor#interchange(Object, int, Object, int)} or one
   * {@link Visitor#replace(Object, Object, int)} for each position that changed, and
   * {@link Visitor#visit()} once per element.  Use {@link #subList(long, long)} to visit a
   * range of ranks.
   *
   * @param visitor the visitor to report to.
   * @throws NullPointerException if the visitor is null.
   */
  default void forEachChange(Visitor<? super T> visitor) {
    ChangeWalker.walk(iterator(), visitor);
  }
}
