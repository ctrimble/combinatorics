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
import java.util.Collection;
import java.util.stream.Collectors;

/**
 * What an order needs from the length and the domain.  This is the one place that decides
 * whether an order supports a configuration: {@link CombinationOrder#supports(int, Domain)},
 * {@link PermutationOrder#supports(int, Domain)} and the constructor of every order ask
 * {@link #supports(int, Domain)}, and every refusal is an {@link IllegalArgumentException}
 * whose message comes from {@link #reason(String, int, Domain)}.
 */
enum Requirement {
  /** Any domain and any length. */
  NONE,

  /**
   * Every value appears once, or every value can repeat {@code k} times.
   */
  UNIFORM_REPETITION,

  /**
   * No value can appear twice in a result.
   */
  NO_REPETITION,

  /**
   * The results use every element of the domain.
   */
  FULL_LENGTH,

  /**
   * The results use every element of the domain, or the list is trivial: {@code k} is 0, so
   * the list holds only the empty result, or {@code k} is more than the domain holds, so the
   * list is empty.
   */
  FULL_LENGTH_OR_TRIVIAL;

  /**
   * Returns true if a length and domain meet this requirement.
   *
   * @param k the length of the results.
   * @param domain the domain.
   * @return true if the length is not negative and the domain meets this requirement.
   */
  boolean supports(int k, Domain<?> domain) {
    if(k < 0) {
      return false;
    }
    switch (this) {
      case UNIFORM_REPETITION: {
        boolean set = true;
        boolean unrestricted = true;
        for(int count : domain.multiplicities()) {
          set &= count == 1;
          unrestricted &= count >= k;
        }
        return set || unrestricted;
      }
      case NO_REPETITION:
        for(int count : domain.maxMultiplicity(k).multiplicities()) {
          if(count > 1) {
            return false;
          }
        }
        return true;
      case FULL_LENGTH:
        return k == domain.totalSize();
      case FULL_LENGTH_OR_TRIVIAL:
        return k == 0 || k >= domain.totalSize();
      default:
        return true;
    }
  }

  /**
   * Checks that a length and domain meet this requirement, for the constructor of an order.
   *
   * @param order the name of the order.
   * @param k the length of the results.
   * @param domain the domain.
   * @param <T> the type of the domain's values.
   * @return the domain.
   * @throws IllegalArgumentException if the length is negative or the domain does not meet
   *     this requirement.
   */
  <T> Domain<T> check(String order, int k, Domain<T> domain) {
    checkLength(k);
    if(!supports(k, domain)) {
      throw new IllegalArgumentException(reason(order, k, domain));
    }
    return domain;
  }

  /**
   * Explains why an order does not support a length and domain.
   *
   * @param order the name of the order.
   * @param k the length of the results.
   * @param domain the domain.
   * @return the reason, as a sentence that starts with the order's name.
   */
  String reason(String order, int k, Domain<?> domain) {
    switch (this) {
      case UNIFORM_REPETITION:
        return order + " needs every value to appear once, or every value to be able to repeat k times, but "
            + uniformProblem(k, domain) + ".";
      case NO_REPETITION:
        return order + " needs values that do not repeat, but " + repeated(domain) + ".";
      case FULL_LENGTH:
      case FULL_LENGTH_OR_TRIVIAL:
        return order + " needs every element of the domain, so k must be " + domain.totalSize() + ", but k is "
            + k + ".";
      default:
        return order + " does not support k = " + k + " over " + domain + ".";
    }
  }

  private static String uniformProblem(int k, Domain<?> domain) {
    Domain.Entry<?> once = null;
    Domain.Entry<?> repeats = null;
    for(Domain.Entry<?> element : domain.entries()) {
      int count = Math.min(element.multiplicity(), k);
      if(count > 1 && count < k) {
        return "value " + element.value() + " can only repeat " + count + " times and k is " + k;
      }
      if(count == 1 && once == null) {
        once = element;
      }
      if(count > 1 && repeats == null) {
        repeats = element;
      }
    }
    if(once != null && repeats != null) {
      return "value " + once.value() + " appears once and value " + repeats.value() + " can repeat "
          + Math.min(repeats.multiplicity(), k) + " times";
    }
    return "the domain " + domain + " does not fit k = " + k;
  }

  private static String repeated(Domain<?> domain) {
    for(Domain.Entry<?> element : domain.entries()) {
      if(element.multiplicity() > 1) {
        return "value " + element.value() + " appears " + element.multiplicity() + " times";
      }
    }
    return "the domain " + domain + " has like elements";
  }

  /**
   * Builds the message for an order that does not support a configuration.
   *
   * @param reason the reason the order does not support it.
   * @param supported the orders that do.
   * @return the message.
   */
  static String unsupported(String reason, Collection<? extends Enum<?>> supported) {
    if(supported.isEmpty()) {
      return reason;
    }
    return reason + " These orders support this setup: "
        + supported.stream().map(Enum::name).collect(Collectors.joining(", ")) + ".";
  }

  /**
   * Checks that a length is not negative.
   *
   * @param k the length.
   * @throws IllegalArgumentException if the length is negative.
   */
  static void checkLength(int k) {
    if(k < 0) {
      throw new IllegalArgumentException("k must not be negative, but was " + k);
    }
  }

  /**
   * Checks that a count fits in a {@code long}, so the results can be indexed.
   *
   * @param count the exact count.
   * @param kind what is being counted, such as "combinations".
   * @throws ArithmeticException if the count is more than {@link Long#MAX_VALUE}.
   */
  static void checkSize(BigInteger count, String kind) {
    if(count.bitLength() > 63) {
      throw new ArithmeticException("There are " + count + " " + kind + ", more than the " + Long.MAX_VALUE
          + " that can be indexed.");
    }
  }
}
