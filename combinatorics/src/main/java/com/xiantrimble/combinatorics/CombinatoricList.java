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

import java.util.AbstractList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.ListIterator;
import java.util.RandomAccess;
import java.util.Spliterator;

/**
 * The unmodifiable {@link java.util.List} view that {@link Combinatoric#asList()} returns.
 * Lookups are by rank, so {@code contains} and {@code indexOf} do not scan the collection.
 * {@code equals} and {@code hashCode} are those of {@link AbstractList}, so they compare
 * the arrays by identity.
 *
 * @param <T> the type of the elements being combined or permuted.
 */
final class CombinatoricList<T> extends AbstractList<T[]> implements RandomAccess {
  private final Combinatoric<T> combinatoric;
  private final int size;

  /**
   * @param combinatoric the collection to view.
   * @throws ArithmeticException if the collection has more than {@link Integer#MAX_VALUE}
   *     elements.
   */
  CombinatoricList(Combinatoric<T> combinatoric) {
    this.combinatoric = combinatoric;
    this.size = Math.toIntExact(combinatoric.longSize());
  }

  @Override
  public T[] get(int index) {
    return combinatoric.get(index);
  }

  @Override
  public int size() {
    return size;
  }

  @Override
  public boolean contains(Object o) {
    return indexOf(o) >= 0;
  }

  @SuppressWarnings("unchecked")
  @Override
  public int indexOf(Object o) {
    if(!(o instanceof Object[])) {
      return -1;
    }
    return (int)combinatoric.longIndexOf((T[])o);
  }

  @Override
  public int lastIndexOf(Object o) {
    return indexOf(o);
  }

  @Override
  public Iterator<T[]> iterator() {
    return combinatoric.iterator();
  }

  @Override
  public ListIterator<T[]> listIterator() {
    return combinatoric.listIterator();
  }

  @Override
  public ListIterator<T[]> listIterator(int index) {
    return combinatoric.listIterator(index);
  }

  @Override
  public java.util.List<T[]> subList(int fromIndex, int toIndex) {
    return new CombinatoricList<T>(combinatoric.subList(fromIndex, toIndex));
  }

  @Override
  public Spliterator<T[]> spliterator() {
    return combinatoric.spliterator();
  }

  /**
   * Returns the elements, each written with {@link Arrays#toString(Object[])}.
   */
  @Override
  public String toString() {
    StringBuilder result = new StringBuilder("[");
    Iterator<T[]> elements = iterator();
    while(elements.hasNext()) {
      result.append(Arrays.toString(elements.next()));
      if(elements.hasNext()) {
        result.append(", ");
      }
    }
    return result.append(']').toString();
  }
}
