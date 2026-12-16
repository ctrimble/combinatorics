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
import java.util.Collection;
import java.util.Comparator;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedClass;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Checks every combinatoric implementation against a brute force enumeration of its
 * elements: the order, the bijection between ranks and elements, ranged and reverse
 * iteration, membership and streams.
 *
 * <p>
 * The cases come from the library itself: for every domain and length in
 * {@link TestDomains#setups()}, every order that {@link Selection#supportedOrders()} or
 * {@link Arrangement#supportedOrders()} lists is checked.  {@link CrossOrderTest} checks
 * that those lists agree with {@code supports} and that the other orders are rejected.
 * Orders with a sequence oracle are checked in that sequence; the others as a set.
 */
@ParameterizedClass(name = "{0}")
@MethodSource("parameters")
public class OrderingOracleTest {

  public static Collection<Object[]> parameters() {
    List<Object[]> parameters = new ArrayList<Object[]>();
    for(TestDomains.Setup setup : TestDomains.setups()) {
      Selection<Object> selection = setup.domain().choose(setup.k());
      for(CombinationOrder order : selection.supportedOrders()) {
        add(parameters, setup, order, selection.order(order));
      }
      Arrangement<Object> arrangement = setup.domain().arrange(setup.k());
      for(PermutationOrder order : arrangement.supportedOrders()) {
        add(parameters, setup, order, arrangement.order(order));
      }
    }
    return parameters;
  }

  private static void add(List<Object[]> parameters, TestDomains.Setup setup, Enum<?> order,
      Combinatoric<Object> combinatoric) {
    String kind = order instanceof CombinationOrder ? "choose" : "arrange";
    String label = String.format("%s %s %s", kind, order.name(), setup);
    parameters.add(new Object[]{label, combinatoric, order, setup.outsider()});
  }

  private final String label;
  private final Combinatoric<Object> combinatoric;
  private final Object outsider;
  /** Whether the expected elements are in the order's own sequence, or only a set. */
  private final boolean ordered;
  private final List<List<Object>> expected;
  private final List<List<Object>> actual;

  public OrderingOracleTest(String label, Combinatoric<Object> combinatoric, Enum<?> order, Object outsider) {
    this.label = label;
    this.combinatoric = combinatoric;
    this.outsider = outsider;
    Domain<Object> domain = combinatoric.domain();
    int k = combinatoric.k();
    List<List<Object>> sequence = sequenceOracle(order, domain, k);
    this.ordered = sequence != null;
    this.expected = ordered ? sequence : CombinatoricContract.enumerate(domain, k, order instanceof PermutationOrder);
    this.actual = CombinatoricContract.list(combinatoric);
  }

  /**
   * The elements of the order in its own sequence, from an oracle independent of the
   * implementation, or null when only the set of elements is checked.
   */
  static <T> List<List<T>> sequenceOracle(Enum<?> order, Domain<T> domain, int k) {
    if(order == CombinationOrder.LEXICOGRAPHIC) {
      return CombinatoricContract.enumerate(domain, k, false);
    }
    if(order == CombinationOrder.COLEXICOGRAPHIC) {
      List<List<T>> colex = CombinatoricContract.enumerate(domain, k, false);
      colex.sort(colex(domain));
      return colex;
    }
    if(order == CombinationOrder.REVOLVING_DOOR) {
      return GrayCodeOracle.revolvingDoor(domain, k);
    }
    if(order == PermutationOrder.LEXICOGRAPHIC) {
      return CombinatoricContract.enumerate(domain, k, true);
    }
    if(order == PermutationOrder.REFLECTED) {
      return GrayCodeOracle.reflected(domain, k);
    }
    if(order == PermutationOrder.MYRVOLD_RUSKEY) {
      return MyrvoldRuskeyPermutationsTest.oracle(domain, k);
    }
    if(order == PermutationOrder.MULTISET_SWAP) {
      // the swap order is defined for the full length; k = 0 and k > n have one and no results.
      return k == domain.totalSize() ? GrayCodeOracle.swap(domain) : CombinatoricContract.enumerate(domain, k, true);
    }
    if(order == PermutationOrder.STEINHAUS_JOHNSON_TROTTER) {
      return SteinhausJohnsonTrotterOracle.order(domain, k);
    }
    // CoolLexTest, ChaseEadesMcKayTest, HeapPermutationsTest and GrayCodeTest check the
    // sequences of the other orders.
    return null;
  }

  /**
   * Orders sequences by the domain position of their last element, then their next to
   * last, and so on.
   */
  static <T> Comparator<List<T>> colex(Domain<T> domain) {
    List<T> values = domain.distinct();
    return (a, b) -> {
      for(int i = a.size() - 1;i >= 0;i--) {
        int c = Integer.compare(values.indexOf(a.get(i)), values.indexOf(b.get(i)));
        if(c != 0) {
          return c;
        }
      }
      return 0;
    };
  }

  @Test
  public void sizeMatchesEnumeration() {
    CombinatoricContract.checkSize(label, expected, combinatoric);
  }

  @Test
  public void iterationMatchesEnumeration() {
    CombinatoricContract.checkElements(label, expected, actual, ordered);
  }

  @Test
  public void getIsTheInverseOfIndexOf() {
    CombinatoricContract.checkRanks(label, actual, combinatoric);
  }

  @Test
  public void rangesMatchIteration() {
    CombinatoricContract.checkRanges(label, actual, combinatoric);
  }

  @Test
  public void reverseIterationMatches() {
    CombinatoricContract.checkIterators(label, actual, combinatoric);
  }

  @Test
  public void nonMembersAreNotFound() {
    // every candidate when there are no more elements than the domain holds; past that
    // there are no elements, and the candidates are limited.
    long limit = combinatoric.k() <= combinatoric.domain().totalSize() ? Long.MAX_VALUE : CombinatoricContract.CANDIDATE_LIMIT;
    CombinatoricContract.checkNonMembers(label, actual, combinatoric, outsider, limit);
  }

  @Test
  public void streamsMatchIteration() {
    CombinatoricContract.checkStreams(label, actual, combinatoric);
  }

  @Test
  public void spliteratorSplitsCoverTheRange() {
    CombinatoricContract.checkSplits(label, actual, combinatoric);
  }
}
