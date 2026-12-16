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
import java.util.Objects;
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
 * {@link #domain()} returns the domain as configured, and {@link #bigSize()} counts the
 * results even when there are more than {@link Long#MAX_VALUE}.
 *
 * @param <T> the element type.
 */
public final class Selection<T> extends FluentCombinatoric<T, Selection<T>> {

  Selection(Domain<T> domain, int k) {
    super(domain, k);
  }

  @Override
  Selection<T> with(Domain<T> domain) {
    return new Selection<T>(domain, k);
  }

  /**
   * Puts the combinations in the specified order.
   *
   * @param order the order of the combinations.
   * @return the combinations, in the specified order.
   * @throws IllegalArgumentException if the order does not support this length and domain;
   *     the message says why and names the orders that do.
   * @throws NullPointerException if the order is null.
   */
  public Combinatoric<T> order(CombinationOrder order) {
    return Objects.requireNonNull(order, "order").create(k, domain);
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
   * {@link Long#MAX_VALUE}, without creating them.
   *
   * @return the exact number of combinations.
   */
  @Override
  public BigInteger bigSize() {
    return Counts.bigC(k, domain.multiplicities());
  }

  @Override
  protected Combinatoric<T> createDelegate() {
    return order(CombinationOrder.LEXICOGRAPHIC);
  }
}
