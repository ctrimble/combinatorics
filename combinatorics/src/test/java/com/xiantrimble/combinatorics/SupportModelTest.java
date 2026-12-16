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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

/**
 * The model itself: it has exactly one entry for every order the library has, its rules
 * agree with the library past the domains of {@link TestDomains}, and its counting and
 * step rules give the documented answers on the documented examples.
 */
public class SupportModelTest {

  private static Domain<Integer> distinct(int n) {
    return Domain.copyOf(Integer.class, IntStream.range(0, n).boxed().collect(Collectors.toList()));
  }

  @Test
  public void everyOrderHasExactlyOneModelEntry() {
    List<Enum<?>> library = new ArrayList<Enum<?>>();
    library.addAll(Arrays.asList(CombinationOrder.values()));
    library.addAll(Arrays.asList(PermutationOrder.values()));
    List<Enum<?>> model = SupportModel.ENTRIES.stream().<Enum<?>>map(SupportModel.Entry::key).toList();
    assertEquals(model.size(), model.stream().distinct().count(), "an order has two model entries: " + model);
    for(Enum<?> order : library) {
      assertTrue(model.contains(order), order + " has no entry in SupportModel");
    }
    assertEquals(library.size(), model.size(), "SupportModel has entries the library does not: " + model);
    for(SupportModel.Entry entry : SupportModel.ENTRIES) {
      assertEquals(entry.kind() == SupportModel.Kind.COMBINATION, entry.key() instanceof CombinationOrder,
          entry.name());
      assertTrue(entry.page().startsWith(entry.kind().folder + "/"), entry.name());
    }
    // one default order of each kind: the lexicographic one.
    for(SupportModel.Kind kind : SupportModel.Kind.values()) {
      assertEquals(List.of("LEXICOGRAPHIC"), SupportModel.entries(kind).stream().filter(SupportModel.Entry::isDefault)
          .map(entry -> entry.key().name()).toList(), kind.name());
    }
  }

  @Test
  public void negativeLengthsAreRejected() {
    for(SupportModel.Entry entry : SupportModel.ENTRIES) {
      assertFalse(entry.accepts(-1, distinct(3)), entry.name());
      assertFalse(entry.supports(-1, distinct(3)), entry.name());
      assertThrows(IllegalArgumentException.class, () -> entry.create(-1, distinct(3)), entry.name());
    }
  }

  /** The size limits, at sizes the test domains do not reach. */
  @Test
  public void largeDomainsFollowTheModel() {
    List<Domain<Integer>> domains = List.of(distinct(20), distinct(21), distinct(25), distinct(14).multiplicity(2));
    for(Domain<Integer> domain : domains) {
      for(int k : new int[]{0, 1, 2, 16, 20, 21, 25, 28}) {
        for(SupportModel.Entry entry : SupportModel.ENTRIES) {
          String label = entry.name() + " k=" + k + " over " + domain;
          boolean accepted = entry.accepts(k, domain);
          assertEquals(accepted, entry.supports(k, domain), label);
          if(accepted) {
            assertEquals(entry.implementation(), entry.create(k, domain).getClass(), label);
          }
          else {
            assertThrows(IllegalArgumentException.class, () -> entry.create(k, domain), label);
          }
        }
      }
    }
    // 20! fits in a long and 21! does not.
    SupportModel.Entry twoChange = SupportModel.entry(PermutationOrder.TWO_CHANGE);
    assertTrue(twoChange.accepts(20, distinct(20)));
    assertFalse(twoChange.accepts(21, distinct(21)));
    assertTrue(twoChange.accepts(0, distinct(25)));
  }

  @Test
  public void countsMatchKnownValues() {
    assertEquals(BigInteger.valueOf(10), SupportModel.count(SupportModel.Kind.COMBINATION, 3, new int[]{1, 1, 1, 1, 1}));
    assertEquals(BigInteger.valueOf(5), SupportModel.count(SupportModel.Kind.COMBINATION, 3, new int[]{2, 2, 1}));
    assertEquals(BigInteger.valueOf(27), SupportModel.count(SupportModel.Kind.PERMUTATION, 3, new int[]{3, 3, 3}));
    assertEquals(BigInteger.valueOf(30), SupportModel.count(SupportModel.Kind.PERMUTATION, 5, new int[]{2, 2, 1}));
    assertEquals(BigInteger.valueOf(12), SupportModel.count(SupportModel.Kind.PERMUTATION, 2, new int[]{1, 1, 1, 1}));
    assertEquals(BigInteger.ONE, SupportModel.count(SupportModel.Kind.PERMUTATION, 0, new int[0]));
    assertEquals(BigInteger.ZERO, SupportModel.count(SupportModel.Kind.PERMUTATION, 1, new int[0]));
    int[] twenty = new int[20];
    Arrays.fill(twenty, 1);
    assertEquals(BigInteger.valueOf(2432902008176640000L), SupportModel.count(SupportModel.Kind.PERMUTATION, 20, twenty));
  }

  /** The step rules, on the examples the documentation gives. */
  @Test
  public void stepRulesTellTheDocumentedExamples() {
    int[] five = {1, 1, 1, 1, 1};
    int[] four = {1, 1, 1, 1};
    // two-change: [2, 1, 3] to [2, 3, 4] over {1, 2, 3, 4} is two changes, and allowed.
    assertEquals(2, SupportModel.changes(List.of(1, 0, 2), List.of(1, 2, 3)));
    assertTrue(SupportModel.Step.AT_MOST_TWO_CHANGES.allows(List.of(1, 0, 2), List.of(1, 2, 3), four));
    assertFalse(SupportModel.Step.ONE_CHANGE.allows(List.of(1, 0, 2), List.of(1, 2, 3), four));
    assertFalse(SupportModel.Step.AT_MOST_TWO_CHANGES.allows(List.of(0, 1, 2), List.of(3, 3, 3), four));
    // Chase: a value moves to a neighbour, or two along over a value not in the combination.
    assertTrue(SupportModel.Step.NEAR_PERFECT.allows(List.of(0, 1, 2), List.of(0, 1, 3), five));
    assertTrue(SupportModel.Step.NEAR_PERFECT.allows(List.of(0, 1, 2), List.of(0, 1, 4), five));
    assertTrue(SupportModel.Step.NEAR_PERFECT.allows(List.of(0, 3, 4), List.of(2, 3, 4), five));
    // over 3, which is in the combination, and three along.
    assertFalse(SupportModel.Step.NEAR_PERFECT.allows(List.of(0, 2, 3), List.of(0, 3, 4), five));
    assertFalse(SupportModel.Step.NEAR_PERFECT.allows(List.of(0, 1), List.of(0, 4), five));
    // Eades-McKay: one value out, one in, nothing of the combination between them.
    assertTrue(SupportModel.Step.HOMOGENEOUS.allows(List.of(0, 1, 2), List.of(0, 1, 4), five));
    assertFalse(SupportModel.Step.HOMOGENEOUS.allows(List.of(0, 1, 2), List.of(1, 2, 4), five));
    assertTrue(SupportModel.Step.EXCHANGE.allows(List.of(0, 1, 2), List.of(1, 2, 4), five));
    // plain changes: neighbours swap, or a shorter permutation replaces a value homogeneously.
    assertTrue(SupportModel.Step.ADJACENT_SWAP.allows(List.of(0, 1, 2, 3), List.of(0, 2, 1, 3), four));
    assertFalse(SupportModel.Step.ADJACENT_SWAP.allows(List.of(0, 1, 2, 3), List.of(2, 1, 0, 3), four));
    assertTrue(SupportModel.Step.ADJACENT_SWAP.allows(List.of(0, 1), List.of(0, 2), four));
    assertFalse(SupportModel.Step.ADJACENT_SWAP.allows(List.of(1, 0), List.of(1, 2), four));
    // cool-lex: one element moves to the front.
    assertTrue(SupportModel.Step.PREFIX_SHIFT.allows(List.of(2, 1, 0), List.of(0, 2, 1), new int[]{1, 1, 1}));
    assertFalse(SupportModel.Step.PREFIX_SHIFT.allows(List.of(2, 1, 0), List.of(1, 0, 2), new int[]{1, 1, 1}));
    // reflected, with unrestricted repetition: one position, to a neighbouring value.
    assertTrue(SupportModel.Step.REFLECTED.allows(List.of(0, 0), List.of(0, 1), new int[]{2, 2, 2}));
    assertFalse(SupportModel.Step.REFLECTED.allows(List.of(0, 0), List.of(0, 2), new int[]{2, 2, 2}));
    assertTrue(SupportModel.Step.REFLECTED.allows(List.of(0, 1), List.of(1, 0), new int[]{1, 1, 1}));
  }
}
