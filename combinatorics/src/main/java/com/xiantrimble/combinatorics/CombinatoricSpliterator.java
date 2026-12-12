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

import java.util.Iterator;
import java.util.Objects;
import java.util.Spliterator;
import java.util.function.Consumer;

/**
 * A spliterator over a range of ranks in a {@link Combinatoric}.  Splitting divides the
 * remaining rank range in half, and each half lazily creates an iterator positioned
 * at its first rank, so no elements are buffered when a parallel stream splits the work.
 *
 * @author Christian Trimble
 *
 * @param <T> the type of the elements being combined or permuted.
 */
final class CombinatoricSpliterator<T> implements Spliterator<T[]> {
  /** The characteristics reported by every combinatoric spliterator. */
  static final int CHARACTERISTICS =
      ORDERED | SIZED | SUBSIZED | IMMUTABLE | NONNULL;

  /** The collection being traversed. */
  private final Combinatoric<T> combinatoric;
  /** The rank of the next element to visit. */
  private long index;
  /** One past the last rank to visit. */
  private final long fence;
  /** The iterator positioned at {@code index}, created on first traversal. */
  private Iterator<T[]> iterator;

  /**
   * Creates a spliterator over the ranks {@code [fromIndex, toIndex)} of the
   * combinatoric.
   *
   * @param combinatoric the collection to traverse.
   * @param fromIndex the first rank, inclusive.
   * @param toIndex the last rank, exclusive.
   */
  CombinatoricSpliterator(Combinatoric<T> combinatoric, long fromIndex, long toIndex) {
    this.combinatoric = combinatoric;
    this.index = fromIndex;
    this.fence = toIndex;
  }

  private Iterator<T[]> iterator() {
    if(iterator == null) {
      iterator = combinatoric.subList(index, fence).iterator();
    }
    return iterator;
  }

  @Override
  public boolean tryAdvance(Consumer<? super T[]> action) {
    Objects.requireNonNull(action);
    if(index >= fence) {
      return false;
    }
    T[] next = iterator().next();
    index++;
    action.accept(next);
    return true;
  }

  @Override
  public void forEachRemaining(Consumer<? super T[]> action) {
    Objects.requireNonNull(action);
    if(index >= fence) {
      return;
    }
    // the iterator covers exactly [index, fence), so let it drive the traversal.
    Iterator<T[]> it = iterator();
    index = fence;
    it.forEachRemaining(action);
  }

  @Override
  public Spliterator<T[]> trySplit() {
    long lo = index;
    long mid = (lo + fence) >>> 1;
    if(mid <= lo) {
      return null;
    }
    // the prefix gets a fresh iterator, this spliterator restarts at mid.
    index = mid;
    iterator = null;
    return new CombinatoricSpliterator<T>(combinatoric, lo, mid);
  }

  @Override
  public long estimateSize() {
    return fence - index;
  }

  @Override
  public long getExactSizeIfKnown() {
    return fence - index;
  }

  @Override
  public int characteristics() {
    return CHARACTERISTICS;
  }
}
