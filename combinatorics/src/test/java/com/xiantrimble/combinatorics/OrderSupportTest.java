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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

/**
 * An order that {@code supports} a length and domain, or that {@code supportedOrders} lists,
 * can be created and used, and one that is not supported is refused with a message that
 * says why.
 */
public class OrderSupportTest {

  private static Domain<Integer> distinct(int n) {
    return Domain.copyOf(IntStream.range(0, n).boxed().collect(Collectors.toList()));
  }

  @Test
  public void twoChangeIsNotSupportedPastLongMaxValue() {
    Arrangement<Integer> twentyFive = distinct(25).arrangeAll();
    assertFalse(PermutationOrder.TWO_CHANGE.supports(25, distinct(25)));
    assertFalse(twentyFive.supportedOrders().contains(PermutationOrder.TWO_CHANGE));
    IllegalArgumentException refused = assertThrows(IllegalArgumentException.class,
        () -> twentyFive.order(PermutationOrder.TWO_CHANGE));
    String message = refused.getMessage();
    assertTrue(message.startsWith("TWO_CHANGE ranks every step, so it needs at most " + Long.MAX_VALUE
        + " permutations, but there are " + twentyFive.bigSize() + "."), message);
    assertTrue(message.contains("These orders support this setup: LEXICOGRAPHIC"), message);
    // the other permutation orders list the first permutations at that size.
    for(PermutationOrder order : twentyFive.supportedOrders()) {
      assertTrue(twentyFive.order(order).iterator().hasNext(), order.name());
    }
    // 20! fits in a long and 21! does not.
    assertTrue(PermutationOrder.TWO_CHANGE.supports(20, distinct(20)));
    assertEquals(2432902008176640000L, distinct(20).arrangeAll().order(PermutationOrder.TWO_CHANGE).longSize());
    assertFalse(PermutationOrder.TWO_CHANGE.supports(21, distinct(21)));
    assertFalse(PermutationOrder.TWO_CHANGE.supports(28, distinct(14).multiplicity(2)));
    assertTrue(PermutationOrder.TWO_CHANGE.supports(0, distinct(25)));
  }

  /** supports and supportedOrders agree with create, which throws nothing else. */
  @Test
  public void supportAgreesWithCreation() {
    List<Domain<Integer>> domains = Arrays.asList(Domain.<Integer>of(), distinct(1), distinct(4),
        Domain.of(1, 1, 2, 3), Domain.of(1, 2, 2, 3, 3, 3), distinct(3).multiplicity(2));
    for(Domain<Integer> domain : domains) {
      for(int k = 0; k <= domain.totalSize() + 2; k++) {
        checkAgreement(domain, k);
      }
    }
    checkAgreement(distinct(20), 20);
    checkAgreement(distinct(21), 21);
    checkAgreement(distinct(25), 25);
    checkAgreement(distinct(25), 16);
    checkAgreement(distinct(14).multiplicity(2), 20);
    checkAgreement(distinct(14).multiplicity(2), 28);
  }

  private static void checkAgreement(Domain<Integer> domain, int k) {
    Set<PermutationOrder> permutationOrders = domain.arrange(k).supportedOrders();
    for(PermutationOrder order : PermutationOrder.values()) {
      String label = order + " k=" + k + " over " + domain;
      boolean supported = order.supports(k, domain);
      assertEquals(supported, permutationOrders.contains(order), label);
      try {
        Combinatoric<Integer> created = domain.arrange(k).order(order);
        assertTrue(supported, label + " was created but is not supported");
        assertEquals(domain.arrange(k).bigSize(), created.bigSize(), label);
      }
      catch(IllegalArgumentException refused) {
        assertFalse(supported, label + " is supported but was refused: " + refused.getMessage());
        assertTrue(refused.getMessage().startsWith(order.name() + " "), refused.getMessage());
      }
    }
    Set<CombinationOrder> combinationOrders = domain.choose(k).supportedOrders();
    for(CombinationOrder order : CombinationOrder.values()) {
      String label = order + " k=" + k + " over " + domain;
      boolean supported = order.supports(k, domain);
      assertEquals(supported, combinationOrders.contains(order), label);
      try {
        domain.choose(k).order(order);
        assertTrue(supported, label + " was created but is not supported");
      }
      catch(IllegalArgumentException refused) {
        assertFalse(supported, label + " is supported but was refused: " + refused.getMessage());
      }
    }
  }

  /** MULTISET_SWAP and COOL_LEX share one requirement, including the trivial lengths. */
  @Test
  public void fullLengthOrdersAcceptTheSameLengths() {
    List<Domain<Integer>> domains = Arrays.asList(Domain.<Integer>of(), distinct(1), distinct(4), Domain.of(1, 1, 2, 3),
        Domain.of(1, 2, 2, 3, 3, 3));
    for(Domain<Integer> domain : domains) {
      long total = domain.totalSize();
      for(int k = 0; k <= total + 2; k++) {
        String label = "k=" + k + " over " + domain;
        boolean expected = k == 0 || k >= total;
        assertEquals(expected, PermutationOrder.MULTISET_SWAP.supports(k, domain), "MULTISET_SWAP " + label);
        assertEquals(expected, PermutationOrder.COOL_LEX.supports(k, domain), "COOL_LEX " + label);
        if(!expected) {
          continue;
        }
        Combinatoric<Integer> swap = domain.arrange(k).order(PermutationOrder.MULTISET_SWAP);
        Combinatoric<Integer> coolLex = domain.arrange(k).order(PermutationOrder.COOL_LEX);
        long size = k == 0 ? 1 : k > total ? 0 : swap.longSize();
        assertEquals(size, swap.longSize(), "MULTISET_SWAP " + label);
        assertEquals(size, coolLex.longSize(), "COOL_LEX " + label);
        assertEquals(strings(coolLex), strings(swap), label);
        assertEquals(size, list(swap).size(), label);
        for(long rank = 0; rank < size; rank++) {
          Integer[] element = swap.unrank(rank);
          assertEquals(rank, swap.rank(element), label);
          assertTrue(swap.contains(element), label);
        }
        List<Integer[]> walked = new ArrayList<Integer[]>();
        swap.forEachChange(Visitor.of(state -> walked.add(state.clone())));
        assertEquals(strings(list(swap)), strings(walked), label);
      }
    }
  }

  @Test
  public void fullLengthOrdersListTheTrivialLengths() {
    Domain<Integer> four = distinct(4);
    for(PermutationOrder order : Arrays.asList(PermutationOrder.MULTISET_SWAP, PermutationOrder.COOL_LEX)) {
      Combinatoric<Integer> empty = four.arrange(0).order(order);
      assertEquals(1, empty.longSize(), order.name());
      assertArrayEquals(new Integer[0], empty.iterator().next(), order.name());
      Combinatoric<Integer> none = four.arrange(5).order(order);
      assertEquals(0, none.longSize(), order.name());
      assertTrue(none.isEmpty(), order.name());
      assertFalse(none.iterator().hasNext(), order.name());
      assertEquals(0, none.stream().count(), order.name());
      assertEquals(-1, none.rank(new Integer[] {0, 1, 2, 3, 0}), order.name());
      assertFalse(none.contains(new Integer[] {0, 1, 2, 3, 0}), order.name());
      assertEquals(-1, none.rank(new Integer[] {0, 1, 2, 3}), order.name());
      assertEquals(0, four.arrange(Integer.MAX_VALUE).order(order).longSize(), order.name());
    }
  }

  @Test
  public void fullLengthMessageNamesEveryAcceptedLength() {
    for(PermutationOrder order : Arrays.asList(PermutationOrder.MULTISET_SWAP, PermutationOrder.COOL_LEX)) {
      try {
        distinct(4).arrange(2).order(order);
        fail(order + " should reject k = 2 over 4 values");
      }
      catch(IllegalArgumentException expected) {
        assertTrue(expected.getMessage().startsWith(order + " needs every element of the domain, so k must be 4 (or 0,"
            + " or more than 4, for one empty permutation or none), but k is 2."), expected.getMessage());
      }
    }
  }

  @Test
  public void bigSizesAgreeForTheTrivialLengths() {
    assertEquals(BigInteger.ONE, distinct(4).arrange(0).order(PermutationOrder.MULTISET_SWAP).bigSize());
    assertEquals(BigInteger.ZERO, distinct(4).arrange(5).order(PermutationOrder.MULTISET_SWAP).bigSize());
  }

  private static List<Integer[]> list(Combinatoric<Integer> combinatoric) {
    List<Integer[]> elements = new ArrayList<Integer[]>();
    for(Integer[] element : combinatoric) {
      elements.add(element);
    }
    return elements;
  }

  private static Set<String> strings(Combinatoric<Integer> combinatoric) {
    return strings(list(combinatoric));
  }

  private static Set<String> strings(List<Integer[]> elements) {
    Set<String> strings = new TreeSet<String>();
    for(Integer[] element : elements) {
      assertTrue(strings.add(Arrays.toString(element)), "repeated " + Arrays.toString(element));
    }
    return strings;
  }
}
