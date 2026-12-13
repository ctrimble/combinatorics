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
import java.util.Iterator;
import java.util.Objects;

/**
 * A {@link CombinatoricGenerator} that walks the elements of a {@link Combinatoric} in its
 * order and reports the change between each element and the one before it.  The generator
 * lists exactly the elements of the combinatoric, in the same order, so any
 * {@link CombinationOrder} or {@link PermutationOrder} can drive it.
 *
 * <p>
 * The first element is reported with {@link CombinatoricHandler#init(Object[])}.  Each
 * later element is reported with one {@link CombinatoricHandler#swap(Object, int, Object, int)}
 * when it differs from the element before it by exchanging the values in two positions,
 * and otherwise with one {@link CombinatoricHandler#replace(Object, Object, int)} for each
 * position whose value changed.  Values compare with {@link Object#equals(Object)}, so
 * moving one of several like elements is not reported as a change.  A permutation Gray
 * code therefore produces a single event per element: for example, an adjacent swap for
 * each {@link PermutationOrder#STEINHAUS_JOHNSON_TROTTER} permutation of the whole domain.
 * Combinations list their values in domain order, so exchanging one value for another in
 * a combination Gray code can shift the values between them, which is reported as one
 * replace for each position that changed.
 *
 * <p>
 * The array passed to {@code init} is the generator's working state.  The generator
 * updates it in place before each later event, so a handler may keep it and read the
 * current element in {@link CombinatoricHandler#evaluate()}.  Handlers must not modify it.
 *
 * @author Christian Trimble
 *
 * @param <T> the type of the elements being combined or permuted.
 */
public final class OrderedCombinatoricGenerator<T> implements CombinatoricGenerator<T> {
  private final Combinatoric<T> combinatoric;
  private CombinatoricHandler<T> handler;
  private long fromIndex;
  private long toIndex;

  /**
   * Creates a generator over every element of the combinatoric, in its order.
   *
   * @param combinatoric the combinations or permutations to generate.
   */
  public OrderedCombinatoricGenerator(Combinatoric<T> combinatoric) {
    this.combinatoric = Objects.requireNonNull(combinatoric, "combinatoric");
    this.fromIndex = 0;
    this.toIndex = combinatoric.longSize();
  }

  /**
   * The combinations or permutations this generator walks.
   *
   * @return the combinations or permutations this generator walks.
   */
  public Combinatoric<T> getCombinatoric() {
    return combinatoric;
  }

  @Override
  public void setHandler(CombinatoricHandler<T> handler) {
    this.handler = handler;
  }

  /**
   * Restricts this generator to the elements ranked {@code fromIndex}, inclusive, to
   * {@code toIndex}, exclusive.  Ranks are those of the whole combinatoric, so calling
   * this again replaces the earlier range.  The first element in the range is reported
   * with {@code init}.
   *
   * @param fromIndex the rank of the first element to generate.
   * @param toIndex one past the rank of the last element to generate.
   * @return this generator.
   * @throws IndexOutOfBoundsException if the range is out of bounds.
   */
  @Override
  public OrderedCombinatoricGenerator<T> range(long fromIndex, long toIndex) {
    if(fromIndex < 0 || toIndex > combinatoric.longSize() || fromIndex > toIndex) {
      throw new IndexOutOfBoundsException("Range [" + fromIndex + ", " + toIndex + ") is out of bounds for size " + combinatoric.longSize());
    }
    this.fromIndex = fromIndex;
    this.toIndex = toIndex;
    return this;
  }

  /**
   * The number of elements {@link #execute()} reports, or {@link Integer#MAX_VALUE} if
   * that number is too large for an int.
   */
  @Override
  public int size() {
    long size = longSize();
    return size >= Integer.MAX_VALUE ? Integer.MAX_VALUE : (int)size;
  }

  /**
   * The number of elements {@link #execute()} reports.
   */
  @Override
  public long longSize() {
    return toIndex - fromIndex;
  }

  /**
   * Walks the elements in range, reporting them to the handler.
   *
   * @throws IllegalStateException if no handler has been set.
   */
  @Override
  public void execute() {
    final CombinatoricHandler<T> handler = this.handler;
    if(handler == null) {
      throw new IllegalStateException("Set a handler before calling execute().");
    }
    handler.start();
    try {
      if(fromIndex == toIndex) {
        return;
      }
      if(combinatoric instanceof AbstractIndexedCombinatoric) {
        walkStates((AbstractIndexedCombinatoric<T>)combinatoric, handler);
      }
      else {
        walkElements(handler);
      }
    }
    finally {
      handler.end();
    }
  }

  /**
   * Walks the state arrays of an indexed combinatoric with its successor function, so no
   * element arrays are created and changes are found by comparing value indices.
   */
  private void walkStates(AbstractIndexedCombinatoric<T> indexed, CombinatoricHandler<T> handler) {
    final T[] values = indexed.values;
    int[] current = new int[indexed.getK()];
    int[] scratch = indexed.newScratch();
    indexed.unrank(fromIndex, current);
    int[] previous = current.clone();
    int[] changed = new int[current.length];

    T[] state = indexed.toElement(current);
    handler.init(state);
    handler.evaluate();

    for(long index = fromIndex + 1; index < toIndex; index++) {
      indexed.successor(current, scratch);
      int count = 0;
      for(int i = 0; i < current.length; i++) {
        if(current[i] != previous[i]) {
          changed[count++] = i;
        }
      }
      if(count == 2 && previous[changed[0]] == current[changed[1]] && previous[changed[1]] == current[changed[0]]) {
        int a = changed[0];
        int b = changed[1];
        previous[a] = current[a];
        previous[b] = current[b];
        state[a] = values[current[a]];
        state[b] = values[current[b]];
        handler.swap(state[a], a, state[b], b);
      }
      else {
        for(int c = 0; c < count; c++) {
          int i = changed[c];
          previous[i] = current[i];
          T oldValue = state[i];
          state[i] = values[current[i]];
          handler.replace(state[i], oldValue, i);
        }
      }
      handler.evaluate();
    }
  }

  /**
   * Walks the elements of any combinatoric with its iterator, finding changes by comparing
   * values with {@link Object#equals(Object)}.
   */
  private void walkElements(CombinatoricHandler<T> handler) {
    Iterator<T[]> elements = fromIndex == 0 && toIndex == combinatoric.longSize()
        ? combinatoric.iterator()
        : combinatoric.subList(fromIndex, toIndex).iterator();

    T[] state = elements.next();
    state = Arrays.copyOf(state, state.length);
    int[] changed = new int[state.length];
    handler.init(state);
    handler.evaluate();

    while(elements.hasNext()) {
      T[] next = elements.next();
      int count = 0;
      for(int i = 0; i < state.length; i++) {
        if(!Objects.equals(state[i], next[i])) {
          changed[count++] = i;
        }
      }
      if(count == 2 && Objects.equals(state[changed[0]], next[changed[1]]) && Objects.equals(state[changed[1]], next[changed[0]])) {
        int a = changed[0];
        int b = changed[1];
        T value = state[a];
        state[a] = state[b];
        state[b] = value;
        handler.swap(state[a], a, state[b], b);
      }
      else {
        for(int c = 0; c < count; c++) {
          int i = changed[c];
          T oldValue = state[i];
          state[i] = next[i];
          handler.replace(state[i], oldValue, i);
        }
      }
      handler.evaluate();
    }
  }
}
