/**
 * Copyright (C) 2026 Christian Trimble (xiantrimble@gmail.com)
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

import java.math.BigInteger;
import java.util.Set;

/**
 * The permutations of length {@code k} over a domain, waiting for an order.  Start one with
 * {@link Domain#arrange(int)}, then choose an order with {@link #order(PermutationOrder)}:
 *
 * <pre>{@code
 * Combinatoric<String> results = Domain.of("a", "a", "b", "c").arrange(3).order(PermutationOrder.TWO_CHANGE);
 * }</pre>
 *
 * <p>
 * {@link #order(PermutationOrder)} checks the order against the length and the domain, and throws
 * {@link IllegalArgumentException} with a message that says why it does not fit and which
 * orders do.  {@link #supportedOrders()} lists the orders that fit.  Without an order, this
 * object is itself the permutations in lexicographic order.
 *
 * <p>
 * {@link #unrestrictedRepetition()}, {@link #repetition(int)}, {@link #maxRepetition(int)} and
 * {@link #noRepetition()} change how many times each value can repeat, and go before the order.
 *
 * @param <T> the element type.
 */
public final class Arrangement<T> extends DelegatingCombinatoric<T> {
  private final Domain<T> domain;
  private final int k;

  Arrangement(Domain<T> domain, int k) {
    Requirement.checkLength(k);
    this.domain = domain;
    this.k = k;
  }

  /**
   * Lets every value repeat up to {@code k} times, whatever its repetition in the domain:
   * the permutations with unrestricted repetition.
   *
   * @return the permutations of length {@code k} with unrestricted repetition.
   */
  public Arrangement<T> unrestrictedRepetition() {
    return new Arrangement<T>(domain.repetition(Math.max(k, 1)), k);
  }

  /**
   * Lets every value repeat up to the specified number of times, whatever its repetition
   * in the domain.
   *
   * @param repetition how many times every value can repeat.
   * @return the permutations of length {@code k} where every value can repeat that many times.
   * @throws IllegalArgumentException if the repetition is less than one.
   * @see Domain#repetition(int)
   */
  public Arrangement<T> repetition(int repetition) {
    return new Arrangement<T>(domain.repetition(repetition), k);
  }

  /**
   * Limits how many times any value can repeat.  A value that repeats fewer times in the
   * domain keeps its own limit.
   *
   * @param max the most times any value can repeat.
   * @return the permutations of length {@code k} where no value repeats more than {@code max} times.
   * @throws IllegalArgumentException if the maximum is negative.
   * @see Domain#maxRepetition(int)
   */
  public Arrangement<T> maxRepetition(int max) {
    return new Arrangement<T>(domain.maxRepetition(max), k);
  }

  /**
   * Lets every value appear at most once, whatever its repetition in the domain: the same as
   * {@code maxRepetition(1)}.
   *
   * @return the permutations of length {@code k} with no repeated values.
   */
  public Arrangement<T> noRepetition() {
    return maxRepetition(1);
  }

  /**
   * Puts the permutations in the specified order.
   *
   * @param order the order of the permutations.
   * @return the permutations, in the specified order.
   * @throws IllegalArgumentException if the order does not support this length and domain;
   *     the message says why and names the orders that do.
   * @throws ArithmeticException if there are more than {@link Long#MAX_VALUE} permutations.
   */
  public Combinatoric<T> order(PermutationOrder order) {
    return order.create(k, domain);
  }

  /**
   * Returns the orders that support this length and domain.
   *
   * @return the supported orders.
   */
  public Set<PermutationOrder> supportedOrders() {
    return PermutationOrder.supportedOrders(k, domain);
  }

  /**
   * Returns the exact number of permutations, even when there are more than
   * {@link Long#MAX_VALUE}.
   *
   * @return the exact number of permutations.
   */
  public BigInteger exactSize() {
    return CombMathUtils.exactP(k, domain.toRepetition());
  }

  @Override
  protected Combinatoric<T> createDelegate() {
    return order(PermutationOrder.LEXICOGRAPHIC);
  }
}
