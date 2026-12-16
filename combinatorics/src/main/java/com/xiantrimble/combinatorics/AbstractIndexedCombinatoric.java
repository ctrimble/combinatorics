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

import java.util.HashMap;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * A base class for combinatoric collections that are defined by a ranking, an
 * unranking and a successor and predecessor function over a state array.
 *
 * <p>
 * The state of an element is an {@code int[]} of length {@code k}, where each entry is
 * the index of a unique domain value (see {@link Domain#distinct()}).  Working on
 * indices keeps the hot paths free of boxing and equality checks: iteration only calls
 * {@link #successor(int[], int[])} or {@link #predecessor(int[], int[])} and then copies
 * the values for the state into a new result array.
 *
 * @author Christian Trimble
 *
 * @param <T> the type of the elements being combined or permuted.
 */
abstract class AbstractIndexedCombinatoric<T> extends AbstractCombinatoric<T> {
  /** The unique values of the domain, indexed by state entries. */
  protected final T[] values;
  /** The number of distinct values in the domain. */
  protected final int distinct;
  /** The index of each unique value. */
  private final Map<Object, Integer> valueIndex;

  /**
   * @param k the length of the results.
   * @param domain the domain being operated on.
   * @param order the order, a {@link CombinationOrder} or a {@link PermutationOrder}.
   */
  protected AbstractIndexedCombinatoric(int k, Domain<T> domain, Enum<?> order) {
    super(k, domain, order);
    this.distinct = this.domain.distinctSize();
    this.values = newComponentArray(distinct);
    this.valueIndex = new HashMap<Object, Integer>(distinct * 2);
    for(int i = 0; i < distinct; i++) {
      values[i] = this.domain.entries().get(i).value();
      valueIndex.put(values[i], i);
    }
  }

  /**
   * Returns the rank of a state, or -1 if the state does not describe an element of this
   * collection.  Every entry of the state is a valid unique value index.
   *
   * @param state the state to rank.
   * @return the rank of the state, or -1 if it is not an element of this collection.
   */
  protected abstract long rank(int[] state);

  /**
   * Writes the state of the element at a rank.
   *
   * @param rank a rank in {@code [0, longSize())}.
   * @param state the array to write the state into.
   */
  protected abstract void unrank(long rank, int[] state);

  /**
   * Writes the state of the first element.  This implementation unranks 0.  When the
   * collection has more than {@link Long#MAX_VALUE} elements its count tables saturate, and
   * an order whose unranking is not exact for small ranks then overrides this method, so
   * that iteration can start without a rank.
   *
   * @param state the array to write the state into.
   */
  protected void first(int[] state) {
    unrank(0, state);
  }

  /**
   * Writes the state of the element at a rank, with {@link #first(int[])} for rank 0.
   *
   * @param rank a rank in {@code [0, longSize())}.
   * @param state the array to write the state into.
   */
  final void seek(long rank, int[] state) {
    if(rank == 0) {
      first(state);
    }
    else {
      unrank(rank, state);
    }
  }

  /**
   * Returns a scratch array for {@link #successor(int[], int[])} and
   * {@link #predecessor(int[], int[])}.  Each iterator allocates one scratch array, so the
   * successor and predecessor functions do not need to allocate.
   *
   * @return a scratch array.
   */
  protected int[] newScratch() {
    return new int[0];
  }

  /**
   * Tells a scratch array that the state it steps was written by {@link #seek(long, int[])}
   * rather than moved by {@link #successor(int[], int[])} or
   * {@link #predecessor(int[], int[])}.  An order whose scratch array caches what it knows
   * of the state can then trust that cache between steps, without comparing the state
   * against it.  A new scratch array describes no state yet.  This implementation does
   * nothing.
   *
   * @param scratch a scratch array from {@link #newScratch()}.
   */
  protected void reset(int[] scratch) {
  }

  /**
   * Advances a state to the state of the next rank.
   *
   * @param state the state to advance.
   * @param scratch a scratch array from {@link #newScratch()}.
   * @return false if the state was the last state, in which case it is unchanged.
   */
  protected abstract boolean successor(int[] state, int[] scratch);

  /**
   * Moves a state back to the state of the previous rank.
   *
   * @param state the state to move back.
   * @param scratch a scratch array from {@link #newScratch()}.
   * @return false if the state was the first state, in which case it is unchanged.
   */
  protected abstract boolean predecessor(int[] state, int[] scratch);

  /**
   * Returns a new result array for a state.
   *
   * @param state the state of the element.
   * @return the element for the state.
   */
  protected final T[] toElement(int[] state) {
    T[] element = newComponentArray(k);
    for(int i = 0; i < k; i++) {
      element[i] = values[state[i]];
    }
    return element;
  }

  /**
   * {@inheritDoc}
   */
  @Override
  public T[] unrank(long index) {
    requireLongSize();
    checkElementIndex(index, size);
    int[] state = new int[k];
    unrank(index, state);
    return toElement(state);
  }

  /**
   * Returns the rank of the element, or -1 if it is not an element of this collection.
   */
  @Override
  public long rank(T[] element) {
    requireLongSize();
    if(element == null || element.length != k) {
      return -1;
    }
    int[] state = new int[k];
    for(int i = 0; i < k; i++) {
      Integer index = valueIndex.get(element[i]);
      if(index == null) {
        return -1;
      }
      state[i] = index;
    }
    return rank(state);
  }

  /**
   * Finds the element by rank, or, when this collection has more than
   * {@link Long#MAX_VALUE} elements, checks that each value is in the domain, appears no
   * more often than its multiplicity allows and, for combinations, is in domain order.  Both
   * ways compare only the values, so the class of the array does not matter: an
   * {@code Object[]} with the values of an element is found either way.
   */
  @Override
  public boolean contains(T[] element) {
    if(!oversized) {
      return super.contains(element);
    }
    if(element == null || element.length != k) {
      return false;
    }
    int[] used = new int[distinct];
    int previous = 0;
    for(int i = 0; i < k; i++) {
      Integer index = valueIndex.get(element[i]);
      if(index == null || ++used[index] > multiplicities[index]
          || (isCombination() && index < previous)) {
        return false;
      }
      previous = index;
    }
    return true;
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
    return rank((T[])o);
  }

  /**
   * {@inheritDoc}
   */
  @Override
  public CombinatoricIterator<T> iterator() {
    return new StateIterator(0, size, 0);
  }

  @Override
  protected CombinatoricIterator<T> iterator(long fromIndex, long toIndex, long nextIndex) {
    return new StateIterator(fromIndex, toIndex, nextIndex);
  }

  /**
   * {@inheritDoc}  The walk is {@link #walk(long, long, Visitor)}, which moves a single state,
   * so no element arrays are created.
   */
  @Override
  public void forEachChange(Visitor<? super T> visitor) {
    walkRange(0, size, visitor);
  }

  /**
   * Walks the ranks {@code fromIndex}, inclusive, to {@code toIndex}, exclusive, with
   * {@link #walk(long, long, Visitor)}, and ends the visitor even if the walk throws.
   */
  @Override
  final void walkRange(long fromIndex, long toIndex, Visitor<? super T> visitor) {
    Objects.requireNonNull(visitor, "visitor");
    try {
      if(fromIndex < toIndex) {
        walk(fromIndex, toIndex, visitor);
      }
    }
    finally {
      visitor.end();
    }
  }

  /**
   * Reports the elements at the ranks {@code fromIndex}, inclusive, to {@code toIndex},
   * exclusive, to a visitor: {@link Visitor#initialize(Object[])} with the first element,
   * then {@link Visitor#visit()}, then the change to each later element and
   * {@link Visitor#visit()}, as {@link Combinatoric#forEachChange(Visitor)} describes.  The
   * range is never empty, and the caller calls {@link Visitor#end()}.
   *
   * <p>
   * This implementation finds each change by moving a state with
   * {@link #successor(int[], int[])} and comparing it with the state before it.  An order
   * that knows which positions each of its steps changes can override this method to report
   * those changes as it makes them.  It must report exactly the calls of this
   * implementation: one interchange, with the smaller position first, when a step exchanges
   * the values of two positions, and otherwise one replace for each position whose value
   * changed, in increasing order of position.
   *
   * @param fromIndex the rank of the first element, less than {@code toIndex}.
   * @param toIndex the rank after the last element.
   * @param visitor the visitor to report the elements to.
   */
  protected void walk(long fromIndex, long toIndex, Visitor<? super T> visitor) {
    ChangeWalker.changes(this, fromIndex, toIndex, visitor);
  }

  /**
   * A bidirectional iterator that moves a single state array with the successor and
   * predecessor functions, and only unranks when it jumps.
   */
  protected class StateIterator extends AbstractCombinatoricIterator {
    /** The state of the element at {@code stateIndex}. */
    private final int[] state = new int[k];
    /** The scratch array for the successor and predecessor functions. */
    private final int[] scratch = newScratch();
    /** The absolute rank that {@code state} describes, or -1 before the first move. */
    private long stateIndex = -1;

    protected StateIterator(long startIndex, long endIndex, long nextIndex) {
      super(startIndex, endIndex, nextIndex);
    }

    private void moveTo(long target) {
      if(stateIndex == target) {
        return;
      }
      if(stateIndex >= 0 && target == stateIndex + 1) {
        successor(state, scratch);
      }
      else if(stateIndex >= 0 && target == stateIndex - 1) {
        predecessor(state, scratch);
      }
      else {
        seek(target, state);
        reset(scratch);
      }
      stateIndex = target;
    }

    @Override
    public T[] next() {
      long target = startIndex + nextIndex;
      if(target >= endIndex) {
        throw new NoSuchElementException();
      }
      moveTo(target);
      nextIndex++;
      return toElement(state);
    }

    @Override
    public T[] previous() {
      if(nextIndex <= 0) {
        throw new NoSuchElementException();
      }
      long target = startIndex + nextIndex - 1;
      moveTo(target);
      nextIndex--;
      return toElement(state);
    }

    /**
     * Visits the remaining elements, moving the state with the successor function.  Each
     * element counts as returned once the action has it, as with {@link #next()}, so when
     * the action throws, the iterator is positioned after the element it threw on.
     */
    @Override
    public void forEachRemaining(Consumer<? super T[]> action) {
      long current = startIndex + nextIndex;
      if(current >= endIndex) {
        return;
      }
      moveTo(current);
      try {
        action.accept(toElement(state));
        while(current + 1 < endIndex) {
          successor(state, scratch);
          current++;
          action.accept(toElement(state));
        }
      }
      finally {
        stateIndex = current;
        nextIndex = current + 1 - startIndex;
      }
    }
  }
}
