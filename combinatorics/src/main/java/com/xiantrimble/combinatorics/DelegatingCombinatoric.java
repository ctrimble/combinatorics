/**
 * Copyright (C) 2026 Christian Trimble (xiantrimble@gmail.com)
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

import java.util.Spliterator;

/**
 * A combinatoric collection that hands every call to another one, created on first use.
 * {@link Selection} and {@link Arrangement} use it so that, until an order is chosen, they
 * are themselves the lexicographic combinations or permutations.
 *
 * @param <T> the element type.
 */
abstract class DelegatingCombinatoric<T> implements Combinatoric<T> {
  private volatile Combinatoric<T> delegate;

  /**
   * Creates the collection that this one hands its calls to.
   *
   * @return the collection.
   */
  protected abstract Combinatoric<T> createDelegate();

  /**
   * Returns the collection that this one hands its calls to, creating it on first use.
   *
   * @return the collection.
   */
  protected final Combinatoric<T> delegate() {
    Combinatoric<T> result = delegate;
    if(result == null) {
      result = createDelegate();
      delegate = result;
    }
    return result;
  }

  @Override
  public int k() {
    return delegate().k();
  }

  @Override
  public Domain<T> domain() {
    return delegate().domain();
  }

  @Override
  public long longSize() {
    return delegate().longSize();
  }

  @Override
  public boolean isEmpty() {
    return delegate().isEmpty();
  }

  @Override
  public T[] unrank(long index) {
    return delegate().unrank(index);
  }

  @Override
  public long rank(T[] element) {
    return delegate().rank(element);
  }

  @Override
  public boolean contains(T[] element) {
    return delegate().contains(element);
  }

  @Override
  public CombinatoricIterator<T> iterator() {
    return delegate().iterator();
  }

  @Override
  public CombinatoricIterator<T> listIterator() {
    return delegate().listIterator();
  }

  @Override
  public CombinatoricIterator<T> listIterator(long index) {
    return delegate().listIterator(index);
  }

  @Override
  public Combinatoric<T> subList(long fromIndex, long toIndex) {
    return delegate().subList(fromIndex, toIndex);
  }

  @Override
  public Spliterator<T[]> spliterator() {
    return delegate().spliterator();
  }

  @Override
  public void forEachChange(Visitor<? super T> visitor) {
    delegate().forEachChange(visitor);
  }

  @Override
  public String toString() {
    return delegate().toString();
  }
}
