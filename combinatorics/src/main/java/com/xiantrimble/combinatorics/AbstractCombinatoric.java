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
import java.math.BigInteger;
import java.util.Arrays;
import java.util.Spliterator;
import java.util.Spliterators;

/**
 * An abstract base class for combinatoric implementations.
 * 
 * @author Christian Trimble
 *
 * @param <T> the type of the elements being combined or permuted.
 */
abstract class AbstractCombinatoric<T> implements Combinatoric<T> {

  /** The length of each result. */
  protected final int k;
  /** The domain as it was given. */
  private final Domain<T> given;
  /** The domain being operated on, with every multiplicity capped at {@code k}. */
  protected final Domain<T> domain;
  /** A view of the domain as a 2-dimensional array for fast lookups. */
  protected final T[][] domainValues;
  /** A view of the domain repetition. */
  protected final int[] domainRepetition;
  /**
   * The length of this collection, or {@link Long#MAX_VALUE} when it has more elements than
   * a {@code long} can count, so that iteration has no end in practice.
   */
  protected final long size;
  /** True when this collection has more than {@link Long#MAX_VALUE} elements. */
  protected final boolean oversized;
  /** The component type for the arrays that will be returned. */
  protected final Class<T> componentType;

  /**
   * @param k the length of the results.
   * @param domain the domain being operated on.
   */
  protected AbstractCombinatoric(int k, T[] domain) {
    this(k, Domain.<T>of(domain));
  }

  protected AbstractCombinatoric(int k, Domain<T> domain) {
    this.k = k;
    this.given = domain;
    this.domain = domain.maxMultiplicity(k);
    long computed;
    boolean over;
    try {
      computed = computeSize(this.k, this.domain);
      over = false;
    }
    catch(ArithmeticException e) {
      computed = Long.MAX_VALUE;
      over = true;
    }
    this.size = computed;
    this.oversized = over;
    this.componentType = this.domain.componentType();
    this.domainValues = this.domain.toValueArray();
    this.domainRepetition = this.domain.multiplicities();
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
  public int k() {
    return k;
  }

  /**
   * {@inheritDoc}
   */
  @Override
  public Domain<T> domain() {
    return given;
  }

  /**
   * {@inheritDoc}
   */
  @Override
  public long longSize() {
    requireLongSize();
    return size;
  }

  /**
   * {@inheritDoc}
   */
  @Override
  public BigInteger exactSize() {
    return oversized ? computeExactSize(k, domain) : BigInteger.valueOf(size);
  }

  /**
   * {@inheritDoc}
   */
  @Override
  public boolean isEmpty() {
    return !oversized && size == 0;
  }

  /**
   * Returns an unsized spliterator over the iterator when this collection has more than
   * {@link Long#MAX_VALUE} elements, and a sized one that splits by rank otherwise.
   */
  @Override
  public Spliterator<T[]> spliterator() {
    if(oversized) {
      return Spliterators.spliteratorUnknownSize(iterator(),
          Spliterator.ORDERED | Spliterator.IMMUTABLE | Spliterator.NONNULL);
    }
    return Combinatoric.super.spliterator();
  }

  /**
   * Throws if this collection has more than {@link Long#MAX_VALUE} elements, for the
   * methods that need a rank or the size.
   *
   * @throws ArithmeticException if this collection has more than {@link Long#MAX_VALUE}
   *     elements.
   */
  protected final void requireLongSize() {
    if(oversized) {
      throw new ArithmeticException("There are " + computeExactSize(k, domain)
          + (isCombination() ? " combinations" : " permutations") + ", more than the " + Long.MAX_VALUE
          + " that can be indexed; visit them with iterator(), stream() or forEachChange(), and"
          + " count them with exactSize().");
    }
  }

  /**
   * {@inheritDoc}
   */
  @Override
  public T[] unrank(long index) {
    requireLongSize();
    checkElementIndex(index, size);
    return iterator(index, index + 1, 0).next();
  }

  /**
   * Returns true if the array is an element of this collection.  Elements are compared
   * with {@link Arrays#equals(Object[], Object[])}, and found by rank, not by scanning the
   * collection.  Combinations are elements only when they are in domain order.
   */
  @Override
  public boolean contains(T[] element) {
    return locate(element) >= 0;
  }

  /**
   * {@inheritDoc}
   */
  @Override
  public CombinatoricIterator<T> listIterator(long index) {
    requireLongSize();
    checkPositionIndex(index, size);
    return iterator(0, size, index);
  }

  @Override
  public Combinatoric<T> subList(final long fromIndex, final long toIndex) {
    requireLongSize();
    checkRange(fromIndex, toIndex, size);
    return new SubCombinatoric(fromIndex, toIndex);
  }

  /**
   * Describes this collection by its class, length, domain and size; it does not list the
   * elements.  Use {@code asList().toString()} to list them.
   */
  @Override
  public String toString() {
    return getClass().getSimpleName() + "[k=" + k + ", domain=" + given + ", size=" + exactSize() + "]";
  }

  /**
   * {@inheritDoc}
   */
  public abstract CombinatoricIterator<T> iterator();

  protected abstract CombinatoricIterator<T> iterator(long fromIndex, long toIndex, long startIndex);

  /**
   * Walks the ranks {@code fromIndex}, inclusive, to {@code toIndex}, exclusive, as
   * {@link Combinatoric#forEachChange(Visitor)} does for the whole collection, and ends the
   * visitor even if the walk throws.  Sub-lists walk their range with this method.  This
   * implementation compares the elements of {@link #iterator(long, long, long)}; collections
   * that can find their changes directly override it.
   *
   * @param fromIndex the rank of the first element.
   * @param toIndex the rank after the last element.
   * @param visitor the visitor to report the elements to.
   */
  void walkRange(long fromIndex, long toIndex, Visitor<? super T> visitor) {
    ChangeWalker.walk(iterator(fromIndex, toIndex, 0), visitor);
  }

  /**
   * Computes the size of the result for the given length (k) and domain.
   * 
   * @param k the length of each result.
   * @param domain the domain to operate on.
   * @return
   */
  protected abstract long computeSize(int k, Domain<T> domain);

  /**
   * Returns true if this collection holds combinations, whose values are in domain order,
   * and false if it holds permutations.
   *
   * @return true for combinations and false for permutations.
   */
  protected abstract boolean isCombination();

  /**
   * Computes the exact size of the result for the given length (k) and domain, for
   * collections with more than {@link Long#MAX_VALUE} elements.  This counts the
   * combinations or the permutations, as {@link #isCombination()} says.
   *
   * @param k the length of each result.
   * @param domain the domain to operate on.
   * @return the exact size of the result.
   */
  protected BigInteger computeExactSize(int k, Domain<T> domain) {
    int[] multiplicities = domain.multiplicities();
    return isCombination() ? Counts.exactC(k, multiplicities) : Counts.exactP(k, multiplicities);
  }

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
     *
     * @throws ArithmeticException if the index does not fit in an {@code int}; use
     *     {@link #nextLongIndex()} instead.
     */
    @Override
    public int nextIndex() {
      return Math.toIntExact(nextLongIndex());
    }

    /**
     * {@inheritDoc}
     *
     * @throws ArithmeticException if the index does not fit in an {@code int}; use
     *     {@link #previousLongIndex()} instead.
     */
    @Override
    public int previousIndex() {
      return Math.toIntExact(previousLongIndex());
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
  protected class SubCombinatoric implements Combinatoric<T> {
    private final long fromIndex;
    private final long toIndex;

    public SubCombinatoric(long fromIndex, long toIndex) {
      this.fromIndex = fromIndex;
      this.toIndex = toIndex;
    }

    @Override
    public boolean contains(T[] element) {
      return indexOfObject(element) >= 0;
    }

    private long indexOfObject(Object o) {
      long index = AbstractCombinatoric.this.locate(o);
      if(index < fromIndex || index >= toIndex) {
        return -1;
      }
      return index - fromIndex;
    }

    @Override
    public int k() {
      return AbstractCombinatoric.this.k();
    }

    @Override
    public Domain<T> domain() {
      return AbstractCombinatoric.this.domain();
    }

    @Override
    public long longSize() {
      return toIndex - fromIndex;
    }

    /**
     * Returns the index of the element in this range, or -1 if it is not an element of
     * this range.
     */
    @Override
    public long rank(T[] element) {
      return indexOfObject(element);
    }

    @Override
    public CombinatoricIterator<T> iterator() {
      return AbstractCombinatoric.this.iterator(fromIndex, toIndex, 0);
    }

    @Override
    public CombinatoricIterator<T> listIterator(long index) {
      checkPositionIndex(index, longSize());
      return AbstractCombinatoric.this.iterator(fromIndex, toIndex, index);
    }

    @Override
    public T[] unrank(long index) {
      checkElementIndex(index, longSize());
      return AbstractCombinatoric.this.unrank(index + fromIndex);
    }

    @Override
    public Combinatoric<T> subList(long fromIndex, long toIndex) {
      checkRange(fromIndex, toIndex, longSize());
      return new SubCombinatoric(this.fromIndex + fromIndex, this.fromIndex + toIndex);
    }

    @Override
    public void forEachChange(Visitor<? super T> visitor) {
      AbstractCombinatoric.this.walkRange(fromIndex, toIndex, visitor);
    }

    /**
     * Describes the enclosing collection and the range of ranks this view covers.
     */
    @Override
    public String toString() {
      return AbstractCombinatoric.this.toString() + ".subList(" + fromIndex + ", " + toIndex + ")";
    }
  }

  /**
   * Returns the index of an object in this collection, or -1 if the object is not an
   * element of this collection.  This implementation computes the rank of the candidate
   * with {@link #rank(Object[])} and confirms it with {@link #unrank(long)};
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
      index = rank((T[])candidate);
    }
    catch (RuntimeException e) {
      return -1;
    }
    if(index < 0 || index >= size || !Arrays.equals(unrank(index), candidate)) {
      return -1;
    }
    return index;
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
