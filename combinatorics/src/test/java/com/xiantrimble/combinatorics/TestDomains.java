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

import java.util.ArrayList;
import java.util.List;

/**
 * The domains and lengths that the order tests run over: ascending, unsorted and repeated
 * values of Integers, Strings, a record that is not {@link Comparable} and plain objects,
 * the empty domain, a single value, uniform multiplicities and a domain copied from a
 * list.  Every domain is tried with every length from 0 to one more than its size.
 */
final class TestDomains {
  private TestDomains() {
  }

  /** A value that is not {@link Comparable}, and is equal to another with the same name. */
  record Token(String name) {
  }

  /** A plain object, equal only to itself, with a readable name. */
  static Object object(String name) {
    return new Object() {
      @Override
      public String toString() {
        return name;
      }
    };
  }

  /**
   * One domain and one length.
   *
   * @param name a short description of the domain.
   * @param domain the domain.
   * @param outsider a value of the domain's component type that is not in the domain.
   * @param k the length of the results.
   */
  record Setup(String name, Domain<Object> domain, Object outsider, int k) {
    @Override
    public String toString() {
      return name + " " + domain + " k=" + k;
    }
  }

  /** Every domain with every length from 0 to one more than its size. */
  static List<Setup> setups() {
    List<Setup> setups = new ArrayList<Setup>();
    Integer[][] integers = {
        {1},
        {1, 2, 3},
        {1, 2, 3, 4, 5},
        {1, 1, 2, 2, 3},
        {1, 1, 1, 2, 3},
        {1, 2, 2, 3, 3, 3},
        {1, 1, 1, 1, 2, 2, 2, 3, 3, 4}
    };
    for(Integer[] values : integers) {
      addLengths(setups, "integers", Domain.of(values), 99);
    }
    Domain<Integer> abc = Domain.of(1, 2, 3);
    // restricted repetition, and unrestricted repetition at exactly k copies.
    addLengths(setups, "multiplicity(2)", abc.multiplicity(2), 99);
    for(int k = 1; k <= 4; k++) {
      add(setups, "multiplicity(k)", abc.multiplicity(k), 99, k);
    }
    addLengths(setups, "unsorted strings", Domain.of("c", "a", "b"), "zz");
    addLengths(setups, "repeated strings", Domain.of("b", "a", "c", "a", "b", "a"), "zz");
    addLengths(setups, "single repeated string", Domain.of("x", "x", "x"), "zz");
    addLengths(setups, "tokens", Domain.of(new Token("y"), new Token("x"), new Token("y"), new Token("z")),
        new Token("none"));
    Object first = object("o1");
    Object second = object("o2");
    Object third = object("o3");
    addLengths(setups, "objects", Domain.of(first, second, first, third), object("outsider"));
    addLengths(setups, "empty", Domain.<String>of(), "zz");
    addLengths(setups, "copyOf", Domain.copyOf(List.of("d", "b", "d", "a")), "zz");
    return setups;
  }

  private static void addLengths(List<Setup> setups, String name, Domain<?> domain, Object outsider) {
    for(int k = 0; k <= domain.totalSize() + 1; k++) {
      add(setups, name, domain, outsider, k);
    }
  }

  @SuppressWarnings("unchecked")
  private static void add(List<Setup> setups, String name, Domain<?> domain, Object outsider, int k) {
    setups.add(new Setup(name, (Domain<Object>)domain, outsider, k));
  }
}
