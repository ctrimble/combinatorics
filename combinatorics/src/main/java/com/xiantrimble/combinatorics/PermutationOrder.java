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
 * The orders in which permutations can be listed, chosen with
 * {@link Arrangement#order(PermutationOrder)}.  {@link #LEXICOGRAPHIC} and
 * {@link #TWO_CHANGE} support any like elements in the domain and any length.  The other
 * orders need one of these:
 * <ul>
 * <li>every value appears once, or every value can repeat {@code k} times:
 * {@link #REFLECTED};</li>
 * <li>no value can appear twice in a permutation, so like elements only when {@code k} is
 * at most one: {@link #MYRVOLD_RUSKEY}, {@link #STEINHAUS_JOHNSON_TROTTER} and
 * {@link #HEAP};</li>
 * <li>permutations of every element of the domain: {@link #SWAP} and {@link #COOL_LEX}.</li>
 * </ul>
 * {@link #supports(int, Domain)} tells whether an order fits, and {@link #create(int, Domain)}
 * explains why one does not.  {@link #TWO_CHANGE} is the near Gray code for the domains and
 * lengths that {@link #REFLECTED} and {@link #SWAP} reject.
 *
 * @author Christian Trimble
 */
public enum PermutationOrder {
  /**
   * Permutations are ordered by their first element, then by their second element, and
   * so on, where values compare in domain order.  This is the order of
   * {@link LexicographicPermutations}, and the order of an {@link Arrangement} that has
   * not been given one.
   */
  LEXICOGRAPHIC(Requirement.NONE),

  /**
   * The Gray code order that reflects lexicographic order.  This is the order of
   * {@link ReflectedPermutations}: a minimal change order when the domain has no like
   * elements or when every value can repeat {@code k} times.  Other domains throw
   * {@link UnsupportedOperationException}.
   */
  REFLECTED(Requirement.UNIFORM_REPETITION),

  /**
   * The order of Myrvold and Ruskey, built for ranking and unranking in linear time.  This
   * is the order of {@link MyrvoldRuskeyPermutations}.  Only domains without like elements
   * are supported; others throw {@link UnsupportedOperationException}.
   */
  MYRVOLD_RUSKEY(Requirement.NO_REPETITION),

  /**
   * A Gray code order where each permutation differs from the one before it by swapping
   * two positions.  This is the order of {@link SwapPermutations}: it supports any like
   * elements, including restricted repetition, but only permutations of every element of
   * the domain.  Shorter lengths throw {@link UnsupportedOperationException}.
   */
  SWAP(Requirement.FULL_LENGTH),

  /**
   * Steinhaus–Johnson–Trotter order, or plain changes.  This is the order of
   * {@link SteinhausJohnsonTrotterPermutations}: each permutation differs from the one
   * before it by swapping two adjacent positions, or, when {@code k} is smaller than the
   * domain, by changing the value in one position.  Domains with like elements throw
   * {@link UnsupportedOperationException}.
   */
  STEINHAUS_JOHNSON_TROTTER(Requirement.NO_REPETITION),

  /**
   * The order of Heap's algorithm, where each permutation differs from the one before it
   * by swapping two positions.  This is the order of {@link HeapPermutations}.  Shorter
   * permutations differ by a swap or by replacing one value.  Domains with like elements
   * throw {@link UnsupportedOperationException}.
   */
  HEAP(Requirement.NO_REPETITION),

  /**
   * The prefix shift order of Williams, in which each permutation moves one element to the
   * front of the one before it.  This is the order of {@link CoolLexPermutations}: it
   * supports any like elements, but only permutations of the whole domain, so {@code k}
   * must be the size of the domain.  Other lengths throw
   * {@link UnsupportedOperationException}.
   */
  COOL_LEX(Requirement.FULL_LENGTH),

  /**
   * A near Gray code order for any domain and any length, including shorter permutations
   * with restricted repetition.  This is the order of {@link TwoChangePermutations}: most
   * permutations differ from the one before them by one change, replacing one element or
   * swapping two, and no step makes more than two changes in any domain we checked.  Prefer
   * {@link #REFLECTED} or {@link #SWAP} where they apply, since every one of their steps is
   * one change.
   */
  TWO_CHANGE(Requirement.NONE);

  private final Requirement requirement;

  PermutationOrder(Requirement requirement) {
    this.requirement = requirement;
  }

  /**
   * Returns true if this order can list the permutations of length {@code k} over the
   * domain.
   *
   * @param k the length of the permutations.
   * @param domain the elements that make up the permutations.
   * @return true if this order supports the length and domain.
   */
  public boolean supports(int k, Domain<?> domain) {
    if(k < 0) {
      return false;
    }
    switch (this) {
      case REFLECTED:
        return ReflectedPermutations.supports(k, domain);
      case MYRVOLD_RUSKEY:
        return MyrvoldRuskeyPermutations.supports(k, domain);
      case SWAP:
        return SwapPermutations.supports(k, domain);
      case STEINHAUS_JOHNSON_TROTTER:
        return SteinhausJohnsonTrotterPermutations.supports(k, domain);
      case HEAP:
        return HeapPermutations.supports(k, domain);
      case COOL_LEX:
        return CoolLexPermutations.supports(k, domain);
      default:
        return true;
    }
  }

  /**
   * Returns the orders that can list the permutations of length {@code k} over the domain.
   *
   * @param k the length of the permutations.
   * @param domain the elements that make up the permutations.
   * @return the supported orders.
   */
  public static Set<PermutationOrder> supportedOrders(int k, Domain<?> domain) {
    Set<PermutationOrder> supported = EnumSet.noneOf(PermutationOrder.class);
    for(PermutationOrder order : values()) {
      if(order.supports(k, domain)) {
        supported.add(order);
      }
    }
    return supported;
  }

  /**
   * Creates the permutations of length {@code k} over the domain, in this order.
   * {@link Domain#arrange(int)} is the usual way to call this.
   *
   * @param <T> the element type.
   * @param k the length of the permutations.
   * @param domain the elements that make up the permutations.
   * @return the permutations, in this order.
   * @throws IllegalArgumentException if {@code k} is negative, or this order does not
   *     support the length and domain; the message says why and names the orders that do.
   * @throws ArithmeticException if there are more than {@link Long#MAX_VALUE} permutations.
   */
  public <T> Combinatoric<T> create(int k, Domain<T> domain) {
    Requirement.checkLength(k);
    if(!supports(k, domain)) {
      throw new IllegalArgumentException(
          Requirement.unsupported(requirement.reason(name(), k, domain), supportedOrders(k, domain)));
    }
    Requirement.checkSize(ExactCounts.permutations(k, domain.restrictRank(k).toMultiplicity()), "permutations");
    switch (this) {
      case LEXICOGRAPHIC:
        return new LexicographicPermutations<T>(k, domain);
      case REFLECTED:
        return new ReflectedPermutations<T>(k, domain);
      case MYRVOLD_RUSKEY:
        return new MyrvoldRuskeyPermutations<T>(k, domain);
      case SWAP:
        return new SwapPermutations<T>(k, domain);
      case STEINHAUS_JOHNSON_TROTTER:
        return new SteinhausJohnsonTrotterPermutations<T>(k, domain);
      case HEAP:
        return new HeapPermutations<T>(k, domain);
      case COOL_LEX:
        return new CoolLexPermutations<T>(k, domain);
      case TWO_CHANGE:
        return new TwoChangePermutations<T>(k, domain);
      default:
        throw new IllegalStateException("Unknown permutation order " + this);
    }
  }
}
