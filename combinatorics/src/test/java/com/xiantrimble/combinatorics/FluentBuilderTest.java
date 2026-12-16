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

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/**
 * Tests for the fluent entry point: {@link Domain#choose(int)}, {@link Domain#arrange(int)} and the order checks.
 */
public class FluentBuilderTest {

  @Test
  public void valuesKeepTheOrderTheyFirstAppear() {
    Domain<String> domain = Domain.of("b", "a", "b");
    assertEquals(Arrays.asList("b", "a"), values(domain));
    assertArrayEquals(new int[]{2, 1}, domain.multiplicities());
    assertArrayEquals(new String[]{"b", "b"}, domain.choose(2).unrank(0));
  }

  @Test
  public void sortedUsesNaturalOrder() {
    Domain<String> domain = Domain.of("b", "a", "b").sorted();
    assertEquals(Arrays.asList("a", "b"), values(domain));
    assertEquals(Domain.of("a", "b", "b"), domain);
  }

  @Test
  public void sortedTakesAComparator() {
    Domain<Integer> domain = Domain.of(1, 3, 2).sorted((a, b) -> b - a);
    assertEquals(Arrays.asList(3, 2, 1), values(domain));
  }

  @Test
  public void selectionWithoutAnOrderIsLexicographic() {
    Domain<Integer> domain = Domain.of(1, 2, 3, 4);
    assertEquals(lists(domain.choose(2).order(CombinationOrder.LEXICOGRAPHIC)), lists(domain.choose(2)));
    assertEquals(6, domain.choose(2).longSize());
    assertEquals(2, domain.choose(2).k());
  }

  @Test
  public void arrangementWithoutAnOrderIsLexicographic() {
    Domain<Integer> domain = Domain.of(1, 1, 2);
    assertEquals(lists(domain.arrange(2).order(PermutationOrder.LEXICOGRAPHIC)), lists(domain.arrange(2)));
    assertEquals(3, domain.arrange(2).longSize());
  }

  @Test
  public void arrangeAllUsesEveryElement() {
    assertEquals(3, Domain.of(1, 2, 3).arrangeAll().k());
    assertEquals(6, Domain.of(1, 2, 3).arrangeAll().longSize());
  }

  @Test
  public void unrestrictedRepetitionLetsEveryValueRepeatKTimes() {
    Selection<Integer> selection = Domain.of(1, 2).choose(2).unlimited();
    assertEquals(3, selection.longSize());
    assertEquals(Arrays.asList(Arrays.asList(1, 1), Arrays.asList(1, 2), Arrays.asList(2, 2)), lists(selection));
    assertEquals(4, Domain.of(1, 2).arrange(2).unlimited().longSize());
    assertEquals(1, Domain.of(1, 2).choose(0).unlimited().longSize());
  }

  @Test
  public void repetitionSetsTheSameLimitForEveryValue() {
    // the same as {1, 1, 2, 2, 3, 3} choose 4
    Selection<Integer> selection = Domain.of(1, 1, 1, 2, 3).choose(4).multiplicity(2);
    assertEquals(6, selection.longSize());
    assertEquals(Arrays.asList(Arrays.asList(1, 1, 2, 2), Arrays.asList(1, 1, 2, 3), Arrays.asList(1, 1, 3, 3),
        Arrays.asList(1, 2, 2, 3), Arrays.asList(1, 2, 3, 3), Arrays.asList(2, 2, 3, 3)), lists(selection));
    assertEquals(Domain.of(1, 1, 2, 2).arrange(3).longSize(), Domain.of(1, 2).arrange(3).multiplicity(2).longSize());
  }

  @Test
  public void maxRepetitionKeepsLowerLimits() {
    // {1, 1, 2} choose 2: [1, 1], [1, 2]; at most twice changes nothing, at most once leaves [1, 2]
    assertEquals(2, Domain.of(1, 1, 1, 2).choose(2).maxMultiplicity(2).longSize());
    assertEquals(Arrays.asList(Arrays.asList(1, 2)), lists(Domain.of(1, 1, 1, 2).choose(2).maxMultiplicity(1)));
    assertEquals(3, Domain.of(1, 1, 1, 2).arrange(2).maxMultiplicity(2).longSize());
  }

  @Test
  public void noRepetitionLetsEveryValueAppearOnce() {
    assertEquals(Arrays.asList(Arrays.asList(1, 2), Arrays.asList(1, 3), Arrays.asList(2, 3)),
        lists(Domain.of(1, 1, 2, 3, 3).choose(2).distinctOnly()));
    assertEquals(6, Domain.of(1, 1, 2, 3, 3).arrange(2).distinctOnly().longSize());
    assertEquals(EnumSet.allOf(PermutationOrder.class),
        Domain.of(1, 1, 2, 3).arrange(3).distinctOnly().supportedOrders());
  }

  @Test
  public void repetitionMustBePositive() {
    assertThrows(IllegalArgumentException.class, () -> Domain.of(1, 2).choose(2).multiplicity(0));
  }

  @Test
  public void maxRepetitionMustNotBeNegative() {
    assertThrows(IllegalArgumentException.class, () -> Domain.of(1, 2).arrange(2).maxMultiplicity(-1));
  }

  @Test
  public void supportedOrdersListOnlyTheOrdersThatFit() {
    assertEquals(EnumSet.of(PermutationOrder.LEXICOGRAPHIC, PermutationOrder.TWO_CHANGE),
        Domain.of(1, 1, 2).arrange(2).supportedOrders());
    assertEquals(EnumSet.allOf(CombinationOrder.class), Domain.of(1, 2, 3).choose(2).supportedOrders());
    assertEquals(EnumSet.of(CombinationOrder.LEXICOGRAPHIC, CombinationOrder.COLEXICOGRAPHIC,
        CombinationOrder.REVOLVING_DOOR), Domain.of(1, 1, 1, 2).choose(3).supportedOrders());
  }

  @Test
  public void everySupportedOrderCanBeCreated() {
    List<Domain<Integer>> domains = Arrays.asList(Domain.of(1, 2, 3, 4), Domain.of(1, 1, 2, 2),
        Domain.of(1, 1, 1, 2), Domain.of(1, 1, 2));
    for(Domain<Integer> domain : domains) {
      for(int k = 0; k <= domain.totalSize() + 1; k++) {
        for(CombinationOrder order : CombinationOrder.values()) {
          checkCreate(domain, k, order, domain.choose(k).supportedOrders().contains(order));
        }
        for(PermutationOrder order : PermutationOrder.values()) {
          checkCreate(domain, k, order, domain.arrange(k).supportedOrders().contains(order));
        }
      }
    }
  }

  @Test
  public void uniformRepetitionMessageNamesTheValues() {
    try {
      Domain.of(1, 1, 1, 2).choose(3).order(CombinationOrder.CHASE);
      fail("CHASE should reject a value that appears once beside a value that repeats.");
    } catch(IllegalArgumentException e) {
      assertEquals("CHASE needs every value to appear once, or every value to be able to repeat k times, but "
          + "value 2 appears once and value 1 can repeat 3 times. These orders support this setup: "
          + "LEXICOGRAPHIC, COLEXICOGRAPHIC, REVOLVING_DOOR.", e.getMessage());
    }
  }

  @Test
  public void partialRepetitionMessageNamesTheValue() {
    try {
      Domain.of(1, 1, 2, 2, 2).choose(3).order(CombinationOrder.COOL_LEX);
      fail("COOL_LEX should reject a value that can repeat fewer than k times.");
    } catch(IllegalArgumentException e) {
      assertTrue(e.getMessage().startsWith("COOL_LEX needs every value to appear once, or every value to be able to "
              + "repeat k times, but value 1 can only repeat 2 times and k is 3."), e.getMessage());
    }
  }

  @Test
  public void noRepetitionMessageNamesTheValue() {
    try {
      Domain.of(1, 1, 2).arrange(2).order(PermutationOrder.HEAP);
      fail("HEAP should reject like elements.");
    } catch(IllegalArgumentException e) {
      assertEquals("HEAP needs values that do not repeat, but value 1 appears 2 times. These orders support "
          + "this setup: LEXICOGRAPHIC, TWO_CHANGE.", e.getMessage());
    }
  }

  @Test
  public void fullLengthMessageNamesTheLength() {
    try {
      Domain.of(1, 2, 3).arrange(2).order(PermutationOrder.MULTISET_SWAP);
      fail("MULTISET_SWAP should reject a shorter length.");
    } catch(IllegalArgumentException e) {
      assertTrue(e.getMessage().startsWith("MULTISET_SWAP needs every element of the domain, so k must be 3 (or 0, or"
          + " more than 3, for one empty permutation or none), but k is 2."), e.getMessage());
    }
  }

  @Test
  public void negativeLengthIsRejectedByChoose() {
    assertThrows(IllegalArgumentException.class, () -> Domain.of(1, 2).choose(-1));
  }

  @Test
  public void negativeLengthIsRejectedByArrange() {
    assertThrows(IllegalArgumentException.class, () -> Domain.of(1, 2).arrange(-1));
  }

  @Test
  public void bigSizeCountsPastLongMaxValue() {
    Domain<Integer> domain = distinct(30);
    BigInteger factorial = BigInteger.ONE;
    for(int i = 2; i <= 30; i++) {
      factorial = factorial.multiply(BigInteger.valueOf(i));
    }
    assertEquals(factorial, domain.arrangeAll().bigSize());
    assertEquals(BigInteger.valueOf(6), Domain.of(1, 2, 3, 4).choose(2).bigSize());
  }

  @Test
  public void ordersRejectLongSizePastLongMaxValue() {
    assertThrows(ArithmeticException.class, () -> distinct(30).arrangeAll().order(PermutationOrder.HEAP).longSize());
  }

  @Test
  public void defaultOrderRejectsCountsPastLongMaxValue() {
    assertThrows(ArithmeticException.class, () -> distinct(30).arrangeAll().longSize());
  }

  private static void checkCreate(Domain<Integer> domain, int k, Enum<?> order, boolean supported) {
    try {
      Combinatoric<Integer> combinatoric = order instanceof CombinationOrder
          ? domain.choose(k).order((CombinationOrder) order)
          : domain.arrange(k).order((PermutationOrder) order);
      assertTrue(supported, order + " was created for k = " + k + " over " + domain + " but is not listed as supported.");
      assertEquals(order instanceof CombinationOrder ? domain.choose(k).bigSize() : domain.arrange(k).bigSize(),
          BigInteger.valueOf(combinatoric.longSize()), order + " for k = " + k + " over " + domain);
    } catch(IllegalArgumentException e) {
      assertTrue(!supported, order + " is listed as supported for k = " + k + " over " + domain + ": " + e.getMessage());
    }
  }

  private static Domain<Integer> distinct(int size) {
    Integer[] values = new Integer[size];
    for(int i = 0; i < size; i++) {
      values[i] = i;
    }
    return Domain.of(values);
  }

  private static <T> List<T> values(Domain<T> domain) {
    List<T> values = new ArrayList<>();
    for(Domain.Entry<T> element : domain.entries()) {
      values.add(element.value());
    }
    return values;
  }

  private static <T> List<List<T>> lists(Combinatoric<T> combinatoric) {
    return combinatoric.stream().map(Arrays::asList).collect(Collectors.toList());
  }
}
