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

import java.math.BigInteger;
import java.util.List;
import java.util.Spliterator;
import java.util.Spliterators;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

/**
 * The root interface for combinations and permutations. The individual elements
 * of the combinations and permutations are returned as arrays.
 *
 * <p>
 * A combinatoric collection is a bijection between its elements and the natural
 * numbers {@code 0 .. longSize() - 1}: {@link #unrank(long)} maps a rank to its element
 * and {@link #rank(Object[])} maps an element back to its rank.  Iteration,
 * and {@link #stream()}, visit the elements in rank order.
 *
 * <p>
 * A combinatoric collection is {@link Iterable}, not a {@link List}: its elements are arrays,
 * which compare by identity, and it can hold far more than {@link Integer#MAX_VALUE}
 * elements, so the {@code int} methods and element-wise {@code equals} and
 * {@code hashCode} of {@code List} would be wrong.  Every index here is a {@code long}, and
 * {@link #contains(Object[])} and {@link #rank(Object[])} compare elements by their
 * values.  Use {@link #asList()} where an API needs a {@code List}.  {@code equals} and
 * {@code hashCode} are those of {@link Object}.
 *
 * <p>
 * The {@link #spliterator()} of a combinatoric collection is sized with the full
 * {@code long} size, so {@code stream().count()} is exact even for collections with
 * more than {@link Integer#MAX_VALUE} elements, and it splits by rank range, so
 * {@code parallelStream()} divides the work without first buffering elements.
 *
 * <p>
 * A collection can have more than {@link Long#MAX_VALUE} elements.  Then
 * {@link #iterator()}, {@link #stream()} and {@link #forEachChange(Visitor)} still list the
 * elements from the first one, {@link #bigSize()} counts them and
 * {@link #contains(Object[])} checks them, while the methods that need the size or a rank
 * throw {@link ArithmeticException}.
 * 
 * @author Christian Trimble
 * 
 * @param <T> the type of the elements being combined or permuted.
 */
public interface Combinatoric<T> extends Iterable<T[]> {
  /**
   * The number of elements in each combination or permutation.
   * 
   * @return the number of elements in each combination or permutation.
   */
  public int k();

  /**
   * The domain whose values are combined or permuted, as it was given.  A value can appear
   * at most {@code k} times in a result, whatever its multiplicity in the domain.
   * 
   * @return the domain of this combinatoric collection.
   */
  public Domain<T> domain();

  /**
   * The number of elements in this combinatoric collection.
   * 
   * @return the number of elements in this combinatoric collection.
   * @throws ArithmeticException if this collection has more than {@link Long#MAX_VALUE}
   *     elements; {@link #bigSize()} counts them.
   */
  public long longSize();

  /**
   * The exact number of elements in this combinatoric collection, even when there are
   * more than {@link Long#MAX_VALUE}.  The default returns {@link #longSize()}, so a
   * collection that can hold more than {@link Long#MAX_VALUE} elements overrides it; the
   * other default methods use it to tell when ranks do not fit in a {@code long}.
   *
   * @return the number of elements in this combinatoric collection.
   */
  default BigInteger bigSize() {
    return BigInteger.valueOf(longSize());
  }

  /**
   * Returns true if this combinatoric collection has no elements.
   *
   * @return true if this combinatoric collection has no elements.
   */
  default boolean isEmpty() {
    return bigSize().signum() == 0;
  }

  /**
   * Returns true if the array is an element of this combinatoric collection.  Elements
   * compare by their values, as with {@link java.util.Arrays#equals(Object[], Object[])}, and
   * are found by rank, not by scanning the collection, or, past {@link Long#MAX_VALUE}
   * elements, by checking their values.  Combinations are elements only when their values are
   * in domain order.
   *
   * @param element the array to look for.
   * @return true if the array is an element of this collection.
   */
  public boolean contains(T[] element);

  /**
   * Returns the index (rank) of an element in this combinatoric collection, or -1 if the
   * array is not an element of this collection.  This is the inverse of {@link #unrank(long)}.
   *
   * @param element the array to find.
   * @return the index of the element, or -1 if it is not an element of this collection.
   * @throws ArithmeticException if this collection has more than {@link Long#MAX_VALUE}
   *     elements, so ranks do not fit in a {@code long}.
   */
  public long rank(T[] element);

  /**
   * Returns the element at the specified index (rank).  This is the inverse of
   * {@link #rank(Object[])}.  Each call returns a new array.
   *
   * @param index the index of the element.
   * @return the element at the index.
   * @throws IndexOutOfBoundsException if the index is out of range.
   * @throws ArithmeticException if this collection has more than {@link Long#MAX_VALUE}
   *     elements, so ranks do not fit in a {@code long}.
   */
  public T[] unrank(long index);

  /**
   * An iterator over the elements of this collection, in rank order, starting at the first
   * element.  It can also move backwards.  Each element is a new array.  It works for any
   * size: past {@link Long#MAX_VALUE} elements it lists the first {@link Long#MAX_VALUE}.
   * 
   * @return the iterator for this combinatoric collection.
   */
  @Override
  public CombinatoricIterator<T> iterator();

  /**
   * An iterator over the elements of this collection, in rank order, starting at the first
   * element.  This is the same as {@link #iterator()}.
   *
   * @return the iterator for this combinatoric collection.
   */
  default CombinatoricIterator<T> listIterator() {
    return iterator();
  }

  /**
   * An iterator over the elements of this collection, in rank order, whose first call to
   * {@code next()} returns the element at the index and whose first call to
   * {@code previous()} returns the element before it.
   *
   * @param index the index of the element that {@code next()} returns first.
   * @return an iterator positioned at the index.
   * @throws IndexOutOfBoundsException if the index is less than 0 or more than
   *     {@link #longSize()}.
   * @throws ArithmeticException if this collection has more than {@link Long#MAX_VALUE}
   *     elements, so ranks do not fit in a {@code long}.
   */
  public CombinatoricIterator<T> listIterator(long index);

  /**
   * Returns a view of the elements from {@code fromIndex}, inclusive, to {@code toIndex},
   * exclusive.
   *
   * @param fromIndex the low endpoint (inclusive) of the view.
   * @param toIndex the high endpoint (exclusive) of the view.
   * @return a view of the specified range of this collection.
   * @throws IndexOutOfBoundsException if the range is out of bounds.
   * @throws ArithmeticException if this collection has more than {@link Long#MAX_VALUE}
   *     elements, so ranks do not fit in a {@code long}.
   */
  public Combinatoric<T> subList(long fromIndex, long toIndex);

  /**
   * Returns an unmodifiable {@link List} view of this collection, for APIs that need one.
   * The view finds elements by rank, as {@link #contains(Object[])} does.  Its
   * {@code equals} and {@code hashCode} visit every element and compare the arrays by their
   * values, with {@link java.util.Arrays#equals(Object[], Object[])} and
   * {@link java.util.Arrays#hashCode(Object[])}, so the hash code is the same at every call
   * and two views of the same elements are equal.  Lists that compare their arrays by
   * identity, such as an {@code ArrayList}, do not return the favour: the view equals an
   * {@code ArrayList} of arrays with the same values, but that list does not equal the view.
   *
   * @return a {@code List} view of this collection.
   * @throws ArithmeticException if this collection has more than
   *     {@link Integer#MAX_VALUE} elements.
   */
  default List<T[]> asList() {
    return new CombinatoricList<T>(this);
  }

  /**
   * Returns a spliterator over the elements of this collection, in rank order.  The
   * spliterator reports {@link Spliterator#ORDERED}, {@link Spliterator#SIZED},
   * {@link Spliterator#SUBSIZED}, {@link Spliterator#IMMUTABLE} and
   * {@link Spliterator#NONNULL}, reports the exact {@code long} size of the collection
   * and splits by rank range.  Past {@link Long#MAX_VALUE} elements it reports neither size
   * and walks the iterator.
   *
   * @return a spliterator over the elements of this collection.
   */
  @Override
  default Spliterator<T[]> spliterator() {
    if(bigSize().bitLength() >= Long.SIZE) {
      return Spliterators.spliteratorUnknownSize(iterator(),
          Spliterator.ORDERED | Spliterator.IMMUTABLE | Spliterator.NONNULL);
    }
    return new CombinatoricSpliterator<T>(this, 0, longSize());
  }

  /**
   * Returns a sequential stream of the elements of this collection, in rank order.
   *
   * @return a sequential stream of the elements.
   */
  default Stream<T[]> stream() {
    return StreamSupport.stream(spliterator(), false);
  }

  /**
   * Returns a parallel stream of the elements of this collection, which splits by rank
   * range.
   *
   * @return a parallel stream of the elements.
   */
  default Stream<T[]> parallelStream() {
    return StreamSupport.stream(spliterator(), true);
  }

  /**
   * Visits every element of this collection, in its order, telling the visitor only what
   * changed since the element before.  The visitor gets
   * {@link Visitor#initialize(Object[])} with the first element, then one
   * {@link Visitor#interchange(int, int)} or one
   * {@link Visitor#replace(int, Object, Object)} for each position that changed, and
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
