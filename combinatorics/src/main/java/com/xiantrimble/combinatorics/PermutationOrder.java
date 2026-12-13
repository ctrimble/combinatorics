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
 * except {@link #REFLECTED}, {@link #MYRVOLD_RUSKEY}, {@link #SWAP},
 * {@link #STEINHAUS_JOHNSON_TROTTER}, {@link #HEAP} and {@link #COOL_LEX} supports any like
 * elements in the domain and any length.  {@link #TWO_CHANGE} is the near Gray code for the
 * domains and lengths that {@link #REFLECTED} and {@link #SWAP} reject.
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
   * The order of Myrvold and Ruskey, built for ranking and unranking in linear time.  This
   * is the order of {@link MyrvoldRuskeyPermutations}.  Only domains without like elements
   * are supported; others throw {@link UnsupportedOperationException}.
   */
  MYRVOLD_RUSKEY,

  /**
   * A Gray code order where each permutation differs from the one before it by swapping
   * two positions.  This is the order of {@link SwapPermutations}: it supports any like
   * elements, including restricted repetition, but only permutations of every element of
   * the domain.  Shorter lengths throw {@link UnsupportedOperationException}.
   */
  SWAP,

  /**
   * Steinhaus–Johnson–Trotter order, or plain changes.  This is the order of
   * {@link SteinhausJohnsonTrotterPermutations}: each permutation differs from the one
   * before it by swapping two adjacent positions, or, when {@code k} is smaller than the
   * domain, by changing the value in one position.  Domains with like elements throw
   * {@link UnsupportedOperationException}.
   */
  STEINHAUS_JOHNSON_TROTTER,

  /**
   * The order of Heap's algorithm, where each permutation differs from the one before it
   * by swapping two positions.  This is the order of {@link HeapPermutations}.  Shorter
   * permutations differ by a swap or by replacing one value.  Domains with like elements
   * throw {@link UnsupportedOperationException}.
   */
  HEAP,

  /**
   * The prefix shift order of Williams, in which each permutation moves one element to the
   * front of the one before it.  This is the order of {@link CoolLexPermutations}: it
   * supports any like elements, but only permutations of the whole domain, so {@code k}
   * must be the size of the domain.  Other lengths throw
   * {@link UnsupportedOperationException}.
   */
  COOL_LEX,

  /**
   * A near Gray code order for any domain and any length, including shorter permutations
   * with restricted repetition.  This is the order of {@link TwoChangePermutations}: most
   * permutations differ from the one before them by one change, replacing one element or
   * swapping two, and no step makes more than two changes in any domain we checked.  Prefer
   * {@link #REFLECTED} or {@link #SWAP} where they apply, since every one of their steps is
   * one change.
   */
  TWO_CHANGE
}
