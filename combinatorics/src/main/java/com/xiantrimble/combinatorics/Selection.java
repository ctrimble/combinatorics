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
 * The combinations of length {@code k} over a domain, waiting for an order.  Start one with
 * {@link Domain#choose(int)}, then choose an order with {@link #order(CombinationOrder)}:
 *
 * <pre>{@code
 * Combinatoric<String> results = Domain.of("a", "b", "c", "d").choose(2).order(CombinationOrder.CHASE);
 * }</pre>
 *
 * <p>
 * {@link #order(CombinationOrder)} checks the order against the length and the domain, and throws
 * {@link IllegalArgumentException} with a message that says why it does not fit and which
 * orders do.  {@link #supportedOrders()} lists the orders that fit.  Without an order, this
 * object is itself the combinations in lexicographic order.
 *
 * <p>
 * {@link #unlimited()}, {@link #multiplicity(int)}, {@link #maxMultiplicity(int)} and
 * {@link #distinctOnly()} change how many times each value can repeat, and go before the order.
 *
 * @param <T> the element type.
 */
public final class Selection<T> extends DelegatingCombinatoric<T> {
  private final Domain<T> domain;
  private final int k;

  Selection(Domain<T> domain, int k) {
    Requirement.checkLength(k);
    this.domain = domain;
    this.k = k;
  }

  /**
   * Lets every value repeat up to {@code k} times, whatever its multiplicity in the domain:
   * the combinations with unrestricted repetition.
   *
   * @return the combinations of length {@code k} with unrestricted repetition.
   */
  public Selection<T> unlimited() {
    return new Selection<T>(domain.multiplicity(Math.max(k, 1)), k);
  }

  /**
   * Lets every value repeat up to the specified number of times, whatever its multiplicity
   * in the domain.
   *
   * @param multiplicity how many times every value can repeat.
   * @return the combinations of length {@code k} where every value can repeat that many times.
   * @throws IllegalArgumentException if the multiplicity is less than one.
   * @see Domain#multiplicity(int)
   */
  public Selection<T> multiplicity(int multiplicity) {
    return new Selection<T>(domain.multiplicity(multiplicity), k);
  }

  /**
   * Limits how many times any value can repeat.  A value that repeats fewer times in the
   * domain keeps its own limit.
   *
   * @param max the most times any value can repeat.
   * @return the combinations of length {@code k} where no value repeats more than {@code max} times.
   * @throws IllegalArgumentException if the maximum is negative.
   * @see Domain#maxMultiplicity(int)
   */
  public Selection<T> maxMultiplicity(int max) {
    return new Selection<T>(domain.maxMultiplicity(max), k);
  }

  /**
   * Lets every value appear at most once, whatever its multiplicity in the domain: the same as
   * {@code maxMultiplicity(1)}.
   *
   * @return the combinations of length {@code k} with no repeated values.
   */
  public Selection<T> distinctOnly() {
    return maxMultiplicity(1);
  }

  /**
   * Puts the combinations in the specified order.
   *
   * @param order the order of the combinations.
   * @return the combinations, in the specified order.
   * @throws IllegalArgumentException if the order does not support this length and domain;
   *     the message says why and names the orders that do.
   * @throws ArithmeticException if there are more than {@link Long#MAX_VALUE} combinations.
   */
  public Combinatoric<T> order(CombinationOrder order) {
    return order.create(k, domain);
  }

  /**
   * Returns the orders that support this length and domain.
   *
   * @return the supported orders.
   */
  public Set<CombinationOrder> supportedOrders() {
    return CombinationOrder.supportedOrders(k, domain);
  }

  /**
   * Returns the exact number of combinations, even when there are more than
   * {@link Long#MAX_VALUE}.
   *
   * @return the exact number of combinations.
   */
  public BigInteger exactSize() {
    return Counts.exactC(k, domain.multiplicities());
  }

  @Override
  protected Combinatoric<T> createDelegate() {
    return order(CombinationOrder.LEXICOGRAPHIC);
  }
}
