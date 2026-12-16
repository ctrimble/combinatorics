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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * The contract of {@link Domain}: its views, its validation, and equality.
 */
public class DomainTest {

  @Test
  public void viewsDescribeTheSameValues() {
    Domain<String> domain = Domain.of("b", "a", "b", "c", "b");
    assertEquals(3, domain.distinctSize());
    assertEquals(5, domain.totalSize());
    assertEquals(Arrays.asList("b", "a", "c"), domain.distinct());
    assertArrayEquals(new int[] {3, 1, 1}, domain.multiplicities());
    assertEquals(Arrays.asList("b", "b", "b", "a", "c"), domain.asList());
    assertEquals(3, domain.entries().size());
    assertEquals("b", domain.entries().get(0).value());
    assertEquals(3, domain.entries().get(0).multiplicity());
    assertEquals("[b, b, b, a, c]", domain.toString());
  }

  @Test
  public void isNotACollection() {
    assertFalse(Iterable.class.isAssignableFrom(Domain.class));
    assertFalse(Domain.of(1, 2).equals(Arrays.asList(1, 2)));
    assertFalse(Arrays.asList(1, 2).equals(Domain.of(1, 2)));
  }

  @Test
  public void viewsAreUnmodifiable() {
    Domain<Integer> domain = Domain.of(1, 1, 2);
    assertUnsupported(() -> domain.distinct().add(3));
    assertUnsupported(() -> domain.asList().add(3));
    assertUnsupported(() -> domain.entries().clear());
    domain.multiplicities()[0] = 9;
    assertArrayEquals(new int[] {2, 1}, domain.multiplicities());
  }

  @Test
  public void equalDomainsHaveEqualHashCodes() {
    Domain<Integer> a = Domain.of(1, 2, 1);
    Domain<Integer> b = Domain.copyOf(Arrays.asList(1, 1, 2));
    assertEquals(a, b);
    assertEquals(b, a);
    assertEquals(a.hashCode(), b.hashCode());
  }

  @Test
  public void componentTypeIsPartOfEquality() {
    Domain<Integer> integers = Domain.of(1, 2);
    Domain<Object> objects = Domain.copyOf(Object.class, Arrays.<Object>asList(1, 2));
    assertNotEquals(integers, objects);
    assertNotEquals(objects, integers);
    assertEquals(Object[].class, objects.choose(1).unrank(0).getClass());
    assertEquals(Integer[].class, integers.choose(1).unrank(0).getClass());
  }

  @Test
  public void orderOfValuesIsPartOfEquality() {
    assertNotEquals(Domain.of(1, 2), Domain.of(2, 1));
    assertEquals(Domain.of(1, 2), Domain.of(2, 1).sorted());
  }

  @Test
  public void ofRejectsASingleCollection() {
    try {
      Domain.of(Arrays.asList(1, 2, 3));
      fail("expected IllegalArgumentException");
    }
    catch(IllegalArgumentException expected) {
      assertTrue(expected.getMessage().contains("Domain.copyOf"), expected.getMessage());
    }
  }

  @Test
  public void copyOfInfersTheMostSpecificClass() {
    assertEquals(Integer.class, Domain.copyOf(Arrays.asList(1, 2, 3)).componentType());
    assertEquals(Number.class, Domain.copyOf(Arrays.<Number>asList(1, 2L)).componentType());
    assertEquals(Object.class, Domain.copyOf(Arrays.<Object>asList(1, "a")).componentType());
    assertEquals(Object.class, Domain.copyOf(Collections.emptyList()).componentType());
    List<List<Integer>> lists = new ArrayList<>();
    lists.add(Arrays.asList(1, 2));
    Domain<List<Integer>> oneList = Domain.copyOf(lists);
    assertEquals(1, oneList.distinctSize());
    assertEquals(Arrays.asList(1, 2), oneList.distinct().get(0));
  }

  @Test
  public void copyOfChecksTheComponentType() {
    try {
      Domain.copyOf(Integer.class, castList(Arrays.<Object>asList(1, "a")));
      fail("expected ClassCastException");
    }
    catch(ClassCastException expected) {
    }
  }

  @Test
  public void collectorsBuildDomains() {
    assertEquals(Domain.of(3, 1, 1), Arrays.asList(3, 1, 1).stream().collect(Domain.toDomain()));
    assertEquals(Domain.of(3, 1, 1), Arrays.asList(3, 1, 1).stream().collect(Domain.toDomain(Integer.class)));
  }

  @Test
  public void nullValuesAreRejected() {
    try {
      Domain.of(1, null);
      fail("expected NullPointerException");
    }
    catch(NullPointerException expected) {
    }
    try {
      Domain.copyOf(Arrays.asList(1, null));
      fail("expected NullPointerException");
    }
    catch(NullPointerException expected) {
    }
  }

  @Test
  public void maxMultiplicityZeroDropsEveryValue() {
    Domain<Integer> empty = Domain.of(1, 1, 2).maxMultiplicity(0);
    assertEquals(0, empty.distinctSize());
    assertEquals(0, empty.totalSize());
    assertEquals(Collections.emptyList(), empty.asList());
    assertEquals(Domain.<Integer>of(), empty);
    assertEquals(1, empty.choose(0).longSize());
    assertEquals(0, empty.choose(1).longSize());
  }

  @Test
  public void emptyDomainHasOnlyTheEmptyResult() {
    Domain<String> empty = Domain.of();
    assertEquals(0, empty.distinctSize());
    assertEquals(0, empty.totalSize());
    assertEquals(Collections.emptyList(), empty.distinct());
    assertArrayEquals(new int[0], empty.multiplicities());
    assertEquals(Collections.emptyList(), empty.entries());
    assertEquals(Collections.emptyList(), empty.asList());
    assertEquals("[]", empty.toString());
    assertEquals(Domain.<String>of(), empty);
    assertEquals(Domain.<String>of().hashCode(), empty.hashCode());
    assertEquals(empty, empty.multiplicity(3));
    assertEquals(empty, empty.maxMultiplicity(0));
    assertEquals(empty, empty.sorted());
    // one empty combination and one empty permutation, and nothing longer.
    assertEquals(1, empty.choose(0).longSize());
    assertEquals(0, empty.choose(0).iterator().next().length);
    assertEquals(0, empty.choose(1).longSize());
    assertFalse(empty.choose(1).iterator().hasNext());
    assertEquals(1, empty.arrangeAll().longSize());
    assertEquals(0, empty.arrangeAll().iterator().next().length);
    assertEquals(0, empty.arrange(1).longSize());
    assertEquals(BigInteger.ONE, empty.arrange(0).bigSize());
    assertEquals(BigInteger.ZERO, empty.choose(2).bigSize());
  }

  @Test
  public void maxMultiplicityKeepsLowerLimits() {
    assertArrayEquals(new int[] {2, 1, 2}, Domain.of(1, 1, 1, 2, 3, 3).maxMultiplicity(2).multiplicities());
  }

  @Test
  public void multiplicitiesAreValidated() {
    try {
      Domain.of(1).multiplicity(0);
      fail("expected IllegalArgumentException");
    }
    catch(IllegalArgumentException expected) {
    }
    try {
      Domain.of(1).maxMultiplicity(-1);
      fail("expected IllegalArgumentException");
    }
    catch(IllegalArgumentException expected) {
    }
  }

  @Test
  public void resultsKeepTheDomainAsGiven() {
    Domain<Integer> domain = Domain.of(1, 1, 1, 2);
    assertEquals(domain, domain.choose(1).domain());
    assertEquals(domain, domain.arrange(2).domain());
    assertEquals(domain, domain.choose(1).order(CombinationOrder.CHASE).domain());
    assertEquals(domain, domain.arrange(2).order(PermutationOrder.TWO_CHANGE).domain());
    assertEquals(domain.multiplicity(2), domain.choose(2).unlimited().domain());
    assertEquals(domain.multiplicity(2), domain.choose(2).unlimited().order(CombinationOrder.COLEXICOGRAPHIC).domain());
    assertEquals(2, domain.choose(1).longSize());
  }

  @Test
  public void bigSizeMatchesLongSize() {
    Domain<Integer> domain = Domain.of(1, 1, 2, 3, 3, 3);
    for(CombinationOrder order : domain.choose(3).supportedOrders()) {
      Combinatoric<Integer> combinations = domain.choose(3).order(order);
      assertEquals(BigInteger.valueOf(combinations.longSize()), combinations.bigSize(), order.name());
      assertEquals(BigInteger.valueOf(2), combinations.subList(1, 3).bigSize());
    }
    for(PermutationOrder order : domain.arrange(3).supportedOrders()) {
      Combinatoric<Integer> permutations = domain.arrange(3).order(order);
      assertEquals(BigInteger.valueOf(permutations.longSize()), permutations.bigSize(), order.name());
    }
    assertEquals(BigInteger.valueOf(domain.choose(3).longSize()), domain.choose(3).bigSize());
    assertEquals(BigInteger.valueOf(domain.arrange(3).longSize()), domain.arrange(3).bigSize());
  }

  @Test
  public void selectionsAndArrangementsChainTheirOwnType() {
    Selection<Integer> selection = Domain.of(1, 2, 3).choose(2).unlimited().maxMultiplicity(1).multiplicity(2).distinctOnly();
    Arrangement<Integer> arrangement = Domain.of(1, 2, 3).arrange(2).unlimited().maxMultiplicity(1).multiplicity(2).distinctOnly();
    assertEquals(3, selection.longSize());
    assertEquals(6, arrangement.longSize());
  }

  @SuppressWarnings("unchecked")
  private static List<Integer> castList(List<Object> list) {
    return (List<Integer>)(List<?>)list;
  }

  private static void assertUnsupported(Runnable action) {
    try {
      action.run();
      fail("expected UnsupportedOperationException");
    }
    catch(UnsupportedOperationException expected) {
    }
  }
}
