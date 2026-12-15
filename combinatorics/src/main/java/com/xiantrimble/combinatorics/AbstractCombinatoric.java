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

import java.lang.reflect.Array;
import java.util.AbstractList;
import java.util.Arrays;
import java.util.ListIterator;
import java.util.Spliterator;

/**
 * An abstract base class for combinatoric implementations.
 * 
 * @author Christian Trimble
 *
 * @param <T> the type of the elements being combined or permuted.
 */
public abstract class AbstractCombinatoric<T> extends AbstractList<T[]>
    implements Combinatoric<T> {

  /** The length of each result. */
  protected int k;
  /** The domain being operated on. */
  protected Domain<T> domain;
  /** A view of the domain as a 2-dimensional array for fast lookups. */
  protected T[][] domainValues;
  /** A view of the domain repetition. */
  protected int[] domainRepetition;
  /** The length of this collection. */
  protected long size;
  /** The component type for the arrays that will be returned. */
  protected Class<T> componentType;

  /**
   * @param k the length of the results.
   * @param domain the domain being operated on.
   */
  protected AbstractCombinatoric(int k, T[] domain) {
    this(k, Domain.<T>of(domain));
  }

  protected AbstractCombinatoric(int k, Domain<T> domain) {
    this.k = k;
    this.domain = domain.maxRepetition(k);
    this.size = computeSize(this.k, this.domain);
    this.componentType = this.domain.getComponentType();
    this.domainValues = this.domain.toValueArray();
    this.domainRepetition = this.domain.toRepetition();
  }

  /**
   * Returns a new array of type T with the length provided.
   * 
   * @return a new array of type T with the length provided.
   */
  @SuppressWarnings("unchecked")
  protected final T[] newComponentArray(int length)
  {
    return (T[])Array.newInstance(componentType, length);
  }

  /**
   * {@inheritDoc}
   */
  @Override
  public int getK() {
    return k;
  }

  /**
   * {@inheritDoc}
   */
  @Override
  public Domain<T> getDomain() {
    return domain;
  }

  /**
   * {@inheritDoc}
   */
  @Override
  public long longSize() {
    return size;
  }

  /**
   * {@inheritDoc}
   */
  @Override
  public T[] get(int arg0) {
    return get((long)arg0);
  }

  /**
   * {@inheritDoc}
   */
  @Override
  public T[] get(long index) {
    checkElementIndex(index, size);
    return iterator(index, index + 1, 0).next();
  }

  /**
   * {@inheritDoc}
   */
  @Override
  public int size() {
    if(size >= Integer.MAX_VALUE) {
      return Integer.MAX_VALUE;
    }
    return (int)size;
  }

  /**
   * {@inheritDoc}
   */
  @Override
  public int indexOf(T[] element) {
    return clampIndex(locate(element));
  }

  /**
   * Returns the index of the object, or -1 if it is not an element of this collection.
   * Elements are found by rank, not by scanning the collection.
   */
  @Override
  public int indexOf(Object o) {
    return clampIndex(locate(o));
  }

  /**
   * Returns the index of the object, or -1 if it is not an element of this collection.
   * Each element occurs once, so this is the same as {@link #indexOf(Object)}.
   */
  @Override
  public int lastIndexOf(Object o) {
    return clampIndex(locate(o));
  }

  /**
   * Returns true if the object is an element of this collection.  Elements are compared
   * with {@link Arrays#equals(Object[], Object[])}, and found by rank, not by scanning the
   * collection.  Combinations are elements only when they are in domain order.
   */
  @Override
  public boolean contains(Object o) {
    return locate(o) >= 0;
  }

  @Override
  public Combinatoric<T> subList(int fromIndex, int toIndex) {
    return subList((long)fromIndex, (long)toIndex);
  }

  @Override
  public Combinatoric<T> subList(final long fromIndex, final long toIndex) {
    checkRange(fromIndex, toIndex, size);
    return new SubCombinatoric(fromIndex, toIndex);
  }

  /**
   * {@inheritDoc}
   */
  @Override
  public Spliterator<T[]> spliterator() {
    return Combinatoric.super.spliterator();
  }

  /**
   * {@inheritDoc}
   */
  public abstract CombinatoricIterator<T> iterator();

  protected abstract CombinatoricIterator<T> iterator(long fromIndex, long toIndex, long startIndex);

  /**
   * Computes the size of the result for the given length (k) and domain.
   * 
   * @param k the length of each result.
   * @param domain the domain to operate on.
   * @return
   */
  protected abstract long computeSize(int k, Domain<T> domain);

  protected abstract class AbstractCombinatoricIterator
      implements CombinatoricIterator<T>
  {
    protected long nextIndex = 0;
    protected long startIndex = 0;
    protected long endIndex = 0;

    protected AbstractCombinatoricIterator(long startIndex)
    {
      this(startIndex, size, 0);
    }

    protected AbstractCombinatoricIterator(long startIndex, long endIndex) {
      this(startIndex, endIndex, 0);
    }

    protected AbstractCombinatoricIterator(long startIndex, long endIndex, long nextIndex) {
      this.startIndex = startIndex;
      this.endIndex = endIndex;
      this.nextIndex = nextIndex;
    }

    /**
     * @throws UnsupportedOperationException
     */
    @Override
    public void add(T[] e) {
      throw new UnsupportedOperationException();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public long nextLongIndex() {
      return nextIndex;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public long previousLongIndex() {
      return nextIndex - 1;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int nextIndex() {
      long nextLongIndex = nextLongIndex();
      return nextLongIndex > Integer.MAX_VALUE
          ? Integer.MAX_VALUE
          : (int)nextLongIndex;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int previousIndex() {
      long previousLongIndex = previousLongIndex();
      return previousLongIndex > Integer.MAX_VALUE
          ? Integer.MAX_VALUE
          : (int)previousLongIndex;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean hasNext()
    {
      return startIndex + nextIndex < endIndex;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean hasPrevious()
    {
      return nextIndex > 0;
    }

    /**
     * @throws UnsupportedOperationException
     */
    @Override
    public void remove() {
      throw new UnsupportedOperationException();
    }

    /**
     * @throws UnsupportedOperationException
     */
    @Override
    public void set(T[] e) {
      throw new UnsupportedOperationException();
    }
  }

  /**
   * A view of a range of ranks in the enclosing combinatoric collection.
   */
  protected class SubCombinatoric extends AbstractList<T[]> implements Combinatoric<T> {
    private final long fromIndex;
    private final long toIndex;

    public SubCombinatoric(long fromIndex, long toIndex) {
      this.fromIndex = fromIndex;
      this.toIndex = toIndex;
    }

    @Override
    public boolean contains(Object o) {
      return indexOfObject(o) >= 0;
    }

    @Override
    public int indexOf(Object o) {
      return clampIndex(indexOfObject(o));
    }

    @Override
    public int lastIndexOf(Object o) {
      return clampIndex(indexOfObject(o));
    }

    private long indexOfObject(Object o) {
      long index = AbstractCombinatoric.this.locate(o);
      if(index < fromIndex || index >= toIndex) {
        return -1;
      }
      return index - fromIndex;
    }

    @Override
    public T[] get(int index) {
      return get((long)index);
    }

    @Override
    public boolean isEmpty() {
      return fromIndex == toIndex;
    }

    @Override
    public ListIterator<T[]> listIterator() {
      return listIterator(0);
    }

    @Override
    public ListIterator<T[]> listIterator(int startIndex) {
      checkPositionIndex(startIndex, longSize());
      if(startIndex == 0) {
        return AbstractCombinatoric.this.iterator(fromIndex, toIndex, 0);
      }
      // not every combinatoric iterator can move backwards from an arbitrary start.
      return super.listIterator(startIndex);
    }

    @Override
    public int size() {
      long result = longSize();
      return result < Integer.MAX_VALUE ? (int)result : Integer.MAX_VALUE;
    }

    @Override
    public Combinatoric<T> subList(int fromIndex, int toIndex) {
      return subList((long)fromIndex, (long)toIndex);
    }

    @Override
    public int getK() {
      return AbstractCombinatoric.this.getK();
    }

    @Override
    public Domain<T> getDomain() {
      return AbstractCombinatoric.this.getDomain();
    }

    @Override
    public long longSize() {
      return toIndex - fromIndex;
    }

    @Override
    public int indexOf(T[] element) {
      return clampIndex(indexOfObject(element));
    }

    @Override
    public long longIndexOf(T[] element) {
      return AbstractCombinatoric.this.longIndexOf(element) - fromIndex;
    }

    @Override
    public CombinatoricIterator<T> iterator() {
      return AbstractCombinatoric.this.iterator(fromIndex, toIndex, 0);
    }

    @Override
    public T[] get(long index) {
      checkElementIndex(index, longSize());
      return AbstractCombinatoric.this.get(index + fromIndex);
    }

    @Override
    public Combinatoric<T> subList(long fromIndex, long toIndex) {
      checkRange(fromIndex, toIndex, longSize());
      return new SubCombinatoric(this.fromIndex + fromIndex, this.fromIndex + toIndex);
    }

    @Override
    public Spliterator<T[]> spliterator() {
      return Combinatoric.super.spliterator();
    }

    @Override
    @SuppressWarnings("unchecked")
    public void forEachChange(Visitor<? super T> visitor) {
      if(AbstractCombinatoric.this instanceof AbstractIndexedCombinatoric) {
        ChangeWalker.walk((AbstractIndexedCombinatoric<T>)AbstractCombinatoric.this, fromIndex, toIndex, visitor);
      }
      else {
        Combinatoric.super.forEachChange(visitor);
      }
    }
  }

  /**
   * Returns the index of an object in this collection, or -1 if the object is not an
   * element of this collection.  This implementation computes the rank of the candidate
   * with {@link #longIndexOf(Object[])} and confirms it with {@link #get(long)};
   * subclasses that can validate candidates directly may override it.
   *
   * @param o the object to find.
   * @return the index of the object, or -1 if it is not in this collection.
   */
  @SuppressWarnings("unchecked")
  protected long locate(Object o) {
    if(!(o instanceof Object[])) {
      return -1;
    }
    Object[] candidate = (Object[])o;
    if(candidate.length != k || !componentType.isAssignableFrom(candidate.getClass().getComponentType())) {
      return -1;
    }
    long index;
    try {
      index = longIndexOf((T[])candidate);
    }
    catch (RuntimeException e) {
      return -1;
    }
    if(index < 0 || index >= size || !Arrays.equals(get(index), candidate)) {
      return -1;
    }
    return index;
  }

  static int clampIndex(long index) {
    return index > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int)index;
  }

  static void checkElementIndex(long index, long size) {
    if(index < 0 || index >= size) {
      throw new IndexOutOfBoundsException("Index: " + index + ", Size: " + size);
    }
  }

  static void checkPositionIndex(long index, long size) {
    if(index < 0 || index > size) {
      throw new IndexOutOfBoundsException("Index: " + index + ", Size: " + size);
    }
  }

  static void checkRange(long fromIndex, long toIndex, long size) {
    if(fromIndex < 0 || toIndex > size || fromIndex > toIndex) {
      throw new IndexOutOfBoundsException("fromIndex: " + fromIndex + ", toIndex: " + toIndex + ", Size: " + size);
    }
  }

}
