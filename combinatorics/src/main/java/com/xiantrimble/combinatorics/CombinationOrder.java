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

import java.util.EnumSet;
import java.util.Set;

/**
 * The orders in which combinations can be listed, chosen with
 * {@link Selection#order(CombinationOrder)}.  Every order lists each combination in domain
 * order, and every order except {@link #COOL_LEX}, {@link #CHASE} and {@link #EADES_MCKAY}
 * supports any like elements in the domain.  Those three need every value to appear once,
 * or every value to be able to repeat {@code k} times.  {@link #supports(int, Domain)} tells
 * whether an order fits, and {@link #create(int, Domain)} explains why one does not.
 *
 * @author Christian Trimble
 */
public enum CombinationOrder {
  /**
   * Combinations are ordered by their first element, then by their second element, and
   * so on.  This is the order of {@link Combinations}, and the order of a {@link Selection}
   * that has not been given one.
   */
  LEXICOGRAPHIC(Requirement.NONE),

  /**
   * Combinations are ordered by their last element, then by their next to last element,
   * and so on.  This is the order of {@link ColexicographicCombinations}.
   */
  COLEXICOGRAPHIC(Requirement.NONE),

  /**
   * A Gray code in which each combination differs from the one before it by exchanging
   * one element for another, including for domains with like elements.  This is the order
   * of {@link RevolvingDoorCombinations}.
   */
  REVOLVING_DOOR(Requirement.NONE),

  /**
   * The prefix shift order of Ruskey and Williams, in which each combination differs from
   * the one before it by one or two elements.  This is the order of
   * {@link CoolLexCombinations}: it is defined when the domain has no like elements or when
   * every value can repeat {@code k} times.  Other domains throw
   * {@link UnsupportedOperationException}.
   */
  COOL_LEX(Requirement.UNIFORM_REPETITION),

  /**
   * Chase's sequence, a Gray code in which each step moves one element to a neighbouring
   * value or two values away over a value that is not in the combination.  This is the
   * order of {@link ChaseCombinations}.  Domains with restricted repetition are not
   * supported.
   */
  CHASE(Requirement.UNIFORM_REPETITION),

  /**
   * The Eades–McKay order, a Gray code in which each step exchanges one element for another
   * and no element of the combination lies between the two.  This is the order of
   * {@link EadesMcKayCombinations}.  Domains with restricted repetition are not supported.
   */
  EADES_MCKAY(Requirement.UNIFORM_REPETITION);

  private final Requirement requirement;

  CombinationOrder(Requirement requirement) {
    this.requirement = requirement;
  }

  /**
   * Returns true if this order can list the combinations of length {@code k} over the
   * domain.
   *
   * @param k the length of the combinations.
   * @param domain the elements that make up the combinations.
   * @return true if this order supports the length and domain.
   */
  public boolean supports(int k, Domain<?> domain) {
    if(k < 0) {
      return false;
    }
    switch (this) {
      case COOL_LEX:
        return CoolLexCombinations.supports(k, domain);
      case CHASE:
        return ChaseCombinations.supports(k, domain);
      case EADES_MCKAY:
        return EadesMcKayCombinations.supports(k, domain);
      default:
        return true;
    }
  }

  /**
   * Returns the orders that can list the combinations of length {@code k} over the domain.
   *
   * @param k the length of the combinations.
   * @param domain the elements that make up the combinations.
   * @return the supported orders.
   */
  public static Set<CombinationOrder> supportedOrders(int k, Domain<?> domain) {
    Set<CombinationOrder> supported = EnumSet.noneOf(CombinationOrder.class);
    for(CombinationOrder order : values()) {
      if(order.supports(k, domain)) {
        supported.add(order);
      }
    }
    return supported;
  }

  /**
   * Creates the combinations of length {@code k} over the domain, in this order.
   * {@link Domain#choose(int)} is the usual way to call this.
   *
   * @param <T> the element type.
   * @param k the length of the combinations.
   * @param domain the elements that make up the combinations.
   * @return the combinations, in this order.
   * @throws IllegalArgumentException if {@code k} is negative, or this order does not
   *     support the length and domain; the message says why and names the orders that do.
   * @throws ArithmeticException if there are more than {@link Long#MAX_VALUE} combinations.
   */
  public <T> Combinatoric<T> create(int k, Domain<T> domain) {
    Requirement.checkLength(k);
    if(!supports(k, domain)) {
      throw new IllegalArgumentException(
          Requirement.unsupported(requirement.reason(name(), k, domain), supportedOrders(k, domain)));
    }
    Requirement.checkSize(ExactCounts.combinations(k, domain.restrictRank(k).toMultiplicity()), "combinations");
    switch (this) {
      case LEXICOGRAPHIC:
        return new Combinations<T>(k, domain);
      case COLEXICOGRAPHIC:
        return new ColexicographicCombinations<T>(k, domain);
      case REVOLVING_DOOR:
        return new RevolvingDoorCombinations<T>(k, domain);
      case COOL_LEX:
        return new CoolLexCombinations<T>(k, domain);
      case CHASE:
        return new ChaseCombinations<T>(k, domain);
      case EADES_MCKAY:
        return new EadesMcKayCombinations<T>(k, domain);
      default:
        throw new IllegalStateException("Unknown combination order " + this);
    }
  }
}
