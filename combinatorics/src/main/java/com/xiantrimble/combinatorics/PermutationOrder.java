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
 * The orders in which {@link CombinatoricFactory} can list permutations.  Every order
 * except {@link #REFLECTED} and {@link #STEINHAUS_JOHNSON_TROTTER} supports any like
 * elements in the domain.
 *
 * @author Christian Trimble
 */
public enum PermutationOrder {
  /**
   * Permutations are ordered by their first element, then by their second element, and
   * so on, where values compare in domain order.  This is the order of
   * {@link LexicographicPermutations}, and the default order of
   * {@link CombinatoricFactory#createPermutations(int, Object...)}.
   */
  LEXICOGRAPHIC,

  /**
   * The Gray code order that reflects lexicographic order.  This is the order of
   * {@link ReflectedPermutations}: a minimal change order when the domain has no like
   * elements or when every value can repeat {@code k} times.  Other domains throw
   * {@link UnsupportedOperationException}.
   */
  REFLECTED,

  /**
   * Steinhaus–Johnson–Trotter order, or plain changes.  This is the order of
   * {@link SteinhausJohnsonTrotterPermutations}: each permutation differs from the one
   * before it by swapping two adjacent positions, or, when {@code k} is smaller than the
   * domain, by changing the value in one position.  Domains with like elements throw
   * {@link UnsupportedOperationException}.
   */
  STEINHAUS_JOHNSON_TROTTER
}
