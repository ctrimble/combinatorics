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

import java.util.Objects;

/**
 * The shared part of {@link Selection} and {@link Arrangement}: a length and a domain,
 * methods that change how many times each value can repeat, and the lexicographic results
 * until an order is chosen.
 *
 * @param <T> the element type.
 * @param <S> the type of the selection or arrangement that the repetition methods return.
 */
abstract class FluentCombinatoric<T, S extends FluentCombinatoric<T, S>> extends DelegatingCombinatoric<T> {
  /** The domain, as configured; orders cap each multiplicity at {@code k} themselves. */
  final Domain<T> domain;
  /** The length of the results. */
  final int k;

  FluentCombinatoric(Domain<T> domain, int k) {
    Requirement.checkLength(k);
    this.domain = Objects.requireNonNull(domain, "domain");
    this.k = k;
  }

  /**
   * Returns a selection or arrangement of the same length over another domain.
   *
   * @param domain the new domain.
   * @return the new selection or arrangement.
   */
  abstract S with(Domain<T> domain);

  /**
   * Lets every value repeat up to {@code k} times, whatever its multiplicity in the domain:
   * the results with unrestricted repetition.
   *
   * @return the results of length {@code k} with unrestricted repetition.
   */
  public S unlimited() {
    return with(domain.multiplicity(Math.max(k, 1)));
  }

  /**
   * Lets every value repeat up to the specified number of times, whatever its multiplicity
   * in the domain.
   *
   * @param multiplicity how many times every value can repeat.
   * @return the results of length {@code k} where every value can repeat that many times.
   * @throws IllegalArgumentException if the multiplicity is less than one.
   * @see Domain#multiplicity(int)
   */
  public S multiplicity(int multiplicity) {
    return with(domain.multiplicity(multiplicity));
  }

  /**
   * Limits how many times any value can repeat.  A value that repeats fewer times in the
   * domain keeps its own limit.
   *
   * @param max the most times any value can repeat.
   * @return the results of length {@code k} where no value repeats more than {@code max} times.
   * @throws IllegalArgumentException if the maximum is negative.
   * @see Domain#maxMultiplicity(int)
   */
  public S maxMultiplicity(int max) {
    return with(domain.maxMultiplicity(max));
  }

  /**
   * Lets every value appear at most once, whatever its multiplicity in the domain: the same
   * as {@code maxMultiplicity(1)}.
   *
   * @return the results of length {@code k} with no repeated values.
   */
  public S distinctOnly() {
    return maxMultiplicity(1);
  }

  /**
   * {@inheritDoc}
   */
  @Override
  public int k() {
    return k;
  }

  /**
   * Returns the domain as configured, including any change made by the repetition methods.
   * Values can still repeat at most {@code k} times in a result, whatever their multiplicity.
   */
  @Override
  public Domain<T> domain() {
    return domain;
  }
}
