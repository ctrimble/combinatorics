/*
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
package com.xiantrimble.combinatorics.cli;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import com.xiantrimble.combinatorics.CombinationOrder;
import com.xiantrimble.combinatorics.PermutationOrder;

/**
 * The names of the orders that {@code --order} accepts: the library's
 * {@link CombinationOrder} and {@link PermutationOrder} constants, in lower
 * case with hyphens between words, as in {@code multiset-swap}. Names are
 * matched without regard to case, and an underscore may stand for a hyphen.
 */
final class Orders {
  private Orders() {
  }

  /**
   * Turns an order name as typed into the name of a constant.
   *
   * @param name the name as typed.
   * @return the constant's name.
   */
  static String constantName(String name) {
    return name.trim().replace('-', '_').toUpperCase(Locale.ROOT);
  }

  /**
   * Turns an order constant into its name as typed: lower case, with hyphens
   * between words.
   *
   * @param order the constant.
   * @return the name as typed.
   */
  static String typedName(Enum<?> order) {
    return order.name().toLowerCase(Locale.ROOT).replace('_', '-');
  }

  /**
   * Every order constant, combination orders first.
   *
   * @return the constants.
   */
  static List<Enum<?>> constants() {
    List<Enum<?>> constants = new ArrayList<>(List.of(CombinationOrder.values()));
    constants.addAll(List.of(PermutationOrder.values()));
    return constants;
  }

  /**
   * The names of the orders of one type, as typed.
   *
   * @param type combinations or permutations.
   * @return the names, in the order the library declares them.
   */
  static Set<String> names(Type type) {
    Set<String> names = new LinkedHashSet<>();
    Enum<?>[] orders = type == Type.COMBINATION ? CombinationOrder.values() : PermutationOrder.values();
    for(Enum<?> order : orders) {
      names.add(typedName(order));
    }
    return names;
  }

  /** Every order name, for completion and the help text. */
  public static final class Candidates extends ArrayList<String> {
    private static final long serialVersionUID = 1L;

    /** Creates the list of candidates. */
    public Candidates() {
      Set<String> all = new LinkedHashSet<>(names(Type.COMBINATION));
      all.addAll(names(Type.PERMUTATION));
      addAll(all);
    }
  }
}
