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
 * The orders in which {@link CombinatoricFactory} can list combinations.  Every order
 * lists each combination in domain order, and every order except {@link #COOL_LEX},
 * {@link #CHASE} and {@link #EADES_MCKAY} supports any like elements in the domain.
 *
 * @author Christian Trimble
 */
public enum CombinationOrder {
  /**
   * Combinations are ordered by their first element, then by their second element, and
   * so on.  This is the order of {@link Combinations}.
   */
  LEXICOGRAPHIC,

  /**
   * Combinations are ordered by their last element, then by their next to last element,
   * and so on.  This is the order of {@link ColexicographicCombinations}.
   */
  COLEXICOGRAPHIC,

  /**
   * A Gray code in which each combination differs from the one before it by exchanging
   * one element for another, including for domains with like elements.  This is the order
   * of {@link RevolvingDoorCombinations}.
   */
  REVOLVING_DOOR,

  /**
   * The prefix shift order of Ruskey and Williams, in which each combination differs from
   * the one before it by one or two elements.  This is the order of
   * {@link CoolLexCombinations}: it is defined when the domain has no like elements or when
   * every value can repeat {@code k} times.  Other domains throw
   * {@link UnsupportedOperationException}.
   */
  COOL_LEX,

  /**
   * Chase's sequence, a Gray code in which each step moves one element to a neighbouring
   * value or two values away over a value that is not in the combination.  This is the
   * order of {@link ChaseCombinations}.  Domains with restricted repetition are not
   * supported.
   */
  CHASE,

  /**
   * The Eades–McKay order, a Gray code in which each step exchanges one element for another
   * and no element of the combination lies between the two.  This is the order of
   * {@link EadesMcKayCombinations}.  Domains with restricted repetition are not supported.
   */
  EADES_MCKAY
}
