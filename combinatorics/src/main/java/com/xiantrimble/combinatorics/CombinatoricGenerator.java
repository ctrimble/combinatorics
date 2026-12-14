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

/**
 * Combinatoric generators report the change from each combination or permutation to the next,
 * as events sent to a {@link CombinatoricHandler}, instead of returning every element as a new
 * array.  A generator lists its elements in the order of the {@link CombinationOrder} or
 * {@link PermutationOrder} it was created with, so a Gray code order reports a single small
 * change per element.  {@link Combinatoric#generator()} creates generators, and
 * {@link OrderedCombinatoricGenerator} describes the events.
 * 
 * @author Christian Trimble
 *
 * @param <T> the type of the elements being combined or permuted.
 */
public interface CombinatoricGenerator<T> {
  /**
   * Starts iterating over the values of this combinations or permutation.
   */
  public void execute();

  /**
   * Sets the hander to be used by this class.  This should be called before calling execute().
   * 
   * @param handler the target for the events.
   */
  public void setHandler(CombinatoricHandler<T> handler);

  /**
   * Returns the number of combinations or permutations that {@link #execute()} reports, or
   * {@link Integer#MAX_VALUE} if that number is too large for an int.
   * 
   * @return the number of combinations or permutations that {@link #execute()} reports.
   */
  int size();

  /**
   * Returns the number of combinations or permutations that {@link #execute()} reports, as a long.
   * 
   * @return the number of combinations or permutations that {@link #execute()} reports, as a long.
   */
  long longSize();

  /**
   * Restricts this generator to the elements ranked {@code fromIndex}, inclusive, to
   * {@code toIndex}, exclusive, and returns it.
   *
   * @param fromIndex the rank of the first element to generate.
   * @param toIndex one past the rank of the last element to generate.
   * @return this generator.
   * @throws IndexOutOfBoundsException if the range is out of bounds.
   */
  CombinatoricGenerator<T> range(long fromIndex, long toIndex);
}
