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
 * The cases come from {@link SupportModel}: for every domain and length in
 * {@link TestDomains#setups()}, every order that the model accepts is checked.
 * {@link SupportModelAgreementTest} checks that the library supports exactly those orders.
 * Orders whose model entry names a sequence oracle are checked in that sequence; the others
 * as a set.
 */
@ParameterizedClass(name = "{0}")
@MethodSource("parameters")
public class OrderingOracleTest {

  public static Collection<Object[]> parameters() {
    List<Object[]> parameters = new ArrayList<Object[]>();
    for(TestDomains.Setup setup : TestDomains.setups()) {
      for(SupportModel.Entry entry : SupportModel.ENTRIES) {
        if(entry.accepts(setup.k(), setup.domain())) {
          String kind = entry.kind() == SupportModel.Kind.COMBINATION ? "choose" : "arrange";
          String label = String.format("%s %s %s", kind, entry.key().name(), setup);
          parameters.add(new Object[]{label, entry.create(setup.k(), setup.domain()), entry, setup.outsider()});
        }
      }
    }
    return parameters;
  }

  private final String label;
  private final Combinatoric<Object> combinatoric;
  private final Object outsider;
  /** Whether the expected elements are in the order's own sequence, or only a set. */
  private final boolean ordered;
  private final List<List<Object>> expected;
  private final List<List<Object>> actual;

  public OrderingOracleTest(String label, Combinatoric<Object> combinatoric, SupportModel.Entry entry,
      Object outsider) {
    this.label = label;
    this.combinatoric = combinatoric;
    this.outsider = outsider;
    Domain<Object> domain = combinatoric.domain();
    int k = combinatoric.k();
    boolean permutation = entry.kind() == SupportModel.Kind.PERMUTATION;
    List<List<Object>> sequence = sequenceOracle(entry.sequence(), permutation, domain, k);
    this.ordered = sequence != null;
    this.expected = ordered ? sequence : CombinatoricContract.enumerate(domain, k, permutation);
    this.actual = CombinatoricContract.list(combinatoric);
  }

  /**
   * The elements in the sequence the model names, from an oracle independent of the
   * implementation, or null when only the set of elements is checked.
   */
  static <T> List<List<T>> sequenceOracle(SupportModel.Sequence sequence, boolean permutation, Domain<T> domain,
      int k) {
    switch (sequence) {
      case LEXICOGRAPHIC:
        return CombinatoricContract.enumerate(domain, k, permutation);
      case COLEXICOGRAPHIC: {
        List<List<T>> colex = CombinatoricContract.enumerate(domain, k, false);
        colex.sort(colex(domain));
        return colex;
      }
      case REVOLVING_DOOR:
        return GrayCodeOracle.revolvingDoor(domain, k);
      case REFLECTED:
        return GrayCodeOracle.reflected(domain, k);
      case MYRVOLD_RUSKEY:
        return MyrvoldRuskeyPermutationsTest.oracle(domain, k);
      case SWAP:
        // the swap order is defined for the full length; k = 0 and k > n have one and no results.
        return k == domain.totalSize() ? GrayCodeOracle.swap(domain) : CombinatoricContract.enumerate(domain, k, true);
      case PLAIN_CHANGES:
        return SteinhausJohnsonTrotterOracle.order(domain, k);
      default:
        // CoolLexTest, ChaseEadesMcKayTest, HeapPermutationsTest and GrayCodeTest check the
        // sequences of the other orders.
        return null;
    }
  }

  /**
   * Orders sequences by the domain position of their last element, then their next to
   * last, and so on.
   */
  static <T> Comparator<List<T>> colex(Domain<T> domain) {
    List<T> values = domain.distinct();
    return (a, b) -> {
      for(int i = a.size() - 1; i >= 0; i--) {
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
