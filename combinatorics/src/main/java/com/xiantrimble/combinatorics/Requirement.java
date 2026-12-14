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
 * What an order needs from the length and the domain, and the message that explains a
 * configuration that does not meet it.  Each order's own {@code supports} method decides;
 * the requirement only words the reason.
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
  FULL_LENGTH;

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
        return order + " needs every element of the domain, so k must be " + domain.totalSize() + ", but k is "
            + k + ".";
      default:
        return order + " does not support k = " + k + " over " + domain + ".";
    }
  }

  private static String uniformProblem(int k, Domain<?> domain) {
    Domain.Element<?> once = null;
    Domain.Element<?> repeats = null;
    for(Domain.Element<?> element : domain) {
      int count = Math.min(element.getMultiplicity(), k);
      if(count > 1 && count < k) {
        return "value " + element.getValue() + " can only repeat " + count + " times and k is " + k;
      }
      if(count == 1 && once == null) {
        once = element;
      }
      if(count > 1 && repeats == null) {
        repeats = element;
      }
    }
    if(once != null && repeats != null) {
      return "value " + once.getValue() + " appears once and value " + repeats.getValue() + " can repeat "
          + Math.min(repeats.getMultiplicity(), k) + " times";
    }
    return "the domain " + domain + " does not fit k = " + k;
  }

  private static String repeated(Domain<?> domain) {
    for(Domain.Element<?> element : domain) {
      if(element.getMultiplicity() > 1) {
        return "value " + element.getValue() + " appears " + element.getMultiplicity() + " times";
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
