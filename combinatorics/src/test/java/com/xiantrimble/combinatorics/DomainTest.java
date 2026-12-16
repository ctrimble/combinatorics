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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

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
    assertEquals("[b*3, a, c]", domain.toString());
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
  public void ofRejectsASinglePrimitiveArray() {
    for(Object array : new Object[] {new int[] {1, 2, 3}, new long[] {1}, new char[] {'a', 'b'}, new int[0]}) {
      IllegalArgumentException refusal = assertThrows(IllegalArgumentException.class, () -> Domain.of(array));
      String type = array.getClass().getComponentType().getName();
      assertTrue(refusal.getMessage().startsWith("Domain.of was given one " + type + "[]"), refusal.getMessage());
    }
    // arrays of objects spread into their values, and several arrays are several values.
    assertEquals(3, Domain.of(new Integer[] {1, 2, 3}).distinctSize());
    assertEquals(2, Domain.of(new int[] {1}, new int[] {2}).distinctSize());
  }

  @Test
  public void nullArgumentsAreNamed() {
    assertEquals("values", assertThrows(NullPointerException.class, () -> Domain.of((Object[])null)).getMessage());
    assertEquals("values", assertThrows(NullPointerException.class, () -> Domain.copyOf(null)).getMessage());
    assertEquals("componentType",
        assertThrows(NullPointerException.class, () -> Domain.copyOf(null, List.of(1))).getMessage());
    assertEquals("values",
        assertThrows(NullPointerException.class, () -> Domain.copyOf(Integer.class, null)).getMessage());
    assertEquals("componentType", assertThrows(NullPointerException.class, () -> Domain.toDomain(null)).getMessage());
    assertEquals("comparator", assertThrows(NullPointerException.class, () -> Domain.of(1, 2).sorted(null)).getMessage());
  }

  @Test
  public void copyOfInfersOnlyASharedPublicClass() {
    assertEquals(Integer.class, Domain.copyOf(Arrays.asList(1, 2, 3)).componentType());
    // values of different classes do not say what type they were declared as.
    assertEquals(Object.class, Domain.copyOf(Arrays.<Number>asList(1, 2L)).componentType());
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

  /** An enum with a constant whose class is anonymous. */
  public enum Shape {
    PLAIN,
    FANCY {
      @Override
      public String toString() {
        return "fancy";
      }
    }
  }

  /** A class that code outside this package cannot name. */
  static final class Hidden {
  }

  /**
   * Generic code that passes its values to {@link Domain#of(Object...)}: the compiler makes an
   * {@code Object[]}, and warns, because {@code of} is not {@code @SafeVarargs}.
   */
  @SuppressWarnings("unchecked")
  private static <T> Combinatoric<T> pairs(T x, T y, T z) {
    return Domain.of(x, y, z).choose(2);
  }

  /** The documented way to get typed results in generic code. */
  private static <T> Combinatoric<T> typedPairs(Class<T> type, T x, T y, T z) {
    return Domain.copyOf(type, Arrays.asList(x, y, z)).choose(2);
  }

  @Test
  public void ofIsNotSafeVarargs() throws NoSuchMethodException {
    assertFalse(Domain.class.getMethod("of", Object[].class).isAnnotationPresent(SafeVarargs.class));
  }

  @Test
  public void genericCodeNamesTheComponentType() {
    // the varargs array of a type variable is an Object[], and so are the results, which the
    // compiler's unchecked warning in pairs is about.
    Combinatoric<?> untyped = pairs("a", "b", "c");
    assertEquals(Object[].class, untyped.iterator().next().getClass());
    assertThrows(ClassCastException.class, () -> {
      String[] element = pairs("a", "b", "c").iterator().next();
      fail("not a String[]: " + Arrays.toString(element));
    });
    String[] first = typedPairs(String.class, "a", "b", "c").iterator().next();
    assertArrayEquals(new String[] {"a", "b"}, first);
    assertEquals(String.class, Stream.of("a", "b").collect(Domain.toDomain(String.class)).componentType());
  }

  @Test
  public void copyOfDoesNotGuessForValuesOfDifferentClasses() {
    List<CharSequence> mixed = Arrays.<CharSequence>asList("a", new StringBuilder("b"));
    Domain<?> inferred = Domain.copyOf(mixed);
    assertEquals(Object.class, inferred.componentType());
    assertEquals(Object[].class, inferred.choose(2).iterator().next().getClass());
    Domain<CharSequence> named = Domain.copyOf(CharSequence.class, mixed);
    CharSequence[] typed = named.choose(2).iterator().next();
    assertEquals(CharSequence[].class, typed.getClass());
    assertEquals(Object.class, mixed.stream().collect(Domain.toDomain()).componentType());
    assertEquals(CharSequence.class, mixed.stream().collect(Domain.toDomain(CharSequence.class)).componentType());
  }

  @Test
  public void copyOfDoesNotInferClassesThatCannotBeNamed() {
    // List.of returns instances of a private JDK class.
    Domain<?> lists = Domain.copyOf(Arrays.asList(List.of(1), List.of(2)));
    assertEquals(Object.class, lists.componentType());
    assertEquals(Object[].class, lists.choose(1).iterator().next().getClass());
    // an enum constant with a body has an anonymous class.
    assertEquals(Object.class, Domain.copyOf(List.of(Shape.FANCY)).componentType());
    assertEquals(Object.class, Domain.copyOf(List.of(Shape.FANCY, Shape.PLAIN)).componentType());
    assertEquals(Shape.class, Domain.copyOf(List.of(Shape.PLAIN)).componentType());
    assertEquals(Domain.of(Shape.FANCY), Domain.copyOf(Shape.class, List.of(Shape.FANCY)));
    assertEquals(Object.class, Domain.copyOf(List.of(new Hidden())).componentType());
    assertEquals(Object.class, Domain.copyOf(List.of(new Object() {})).componentType());
    Runnable lambda = () -> {};
    assertEquals(Object.class, Domain.copyOf(List.of(lambda)).componentType());
    // a public class is kept, as are arrays of one.
    assertEquals(String.class, Domain.copyOf(List.of("a", "b")).componentType());
    assertEquals(String[].class, Domain.copyOf(Collections.singletonList(new String[] {"a"})).componentType());
  }

  @Test
  public void hugeMultiplicitiesHoldNoCopies() {
    Domain<String> domain = Domain.of("a", "b").multiplicity(Integer.MAX_VALUE);
    assertEquals(2L * Integer.MAX_VALUE, domain.totalSize());
    assertEquals("[a*2147483647, b*2147483647]", domain.toString());
    assertThrows(ArithmeticException.class, () -> domain.asList());
    assertThrows(ArithmeticException.class, () -> domain.arrangeAll());
    Combinatoric<String> combinations = Domain.of("a", "b").choose(3).multiplicity(Integer.MAX_VALUE);
    assertEquals(4, combinations.longSize());
    assertEquals("[[a, a, a], [a, a, b], [a, b, b], [b, b, b]]", combinations.asList().toString());
    assertTrue(combinations.toString().contains("[a*2147483647, b*2147483647]"), combinations.toString());
    assertEquals(BigInteger.valueOf(8), domain.arrange(3).bigSize());

    Domain<String> one = Domain.of("a").multiplicity(Integer.MAX_VALUE);
    List<String> copies = one.asList();
    assertEquals(Integer.MAX_VALUE, copies.size());
    assertEquals("a", copies.get(Integer.MAX_VALUE - 1));
    assertEquals(0, copies.indexOf("a"));
    assertEquals(Integer.MAX_VALUE - 1, copies.lastIndexOf("a"));
    assertTrue(copies.contains("a"));
    assertEquals(1, one.arrange(5).longSize());

    Domain<Integer> large = Domain.of(1, 2, 3).multiplicity(10_000_000);
    assertEquals(30_000_000L, large.totalSize());
    assertEquals("[1*10000000, 2*10000000, 3*10000000]", large.toString());
    assertEquals(Domain.of(1, 2, 3).multiplicity(10_000_000), large);
  }

  @Test
  public void asListIsAViewOfTheExpandedValues() {
    List<Domain<String>> domains = Arrays.asList(Domain.of("b", "a", "b", "c", "b"), Domain.<String>of(), Domain.of("x"),
        Domain.of("a", "b", "c").multiplicity(3), Domain.of("p", "q", "q", "r", "r", "r").maxMultiplicity(2));
    for(Domain<String> domain : domains) {
      List<String> expected = new ArrayList<String>();
      for(Domain.Entry<String> entry : domain.entries()) {
        for(int i = 0; i < entry.multiplicity(); i++) {
          expected.add(entry.value());
        }
      }
      List<String> view = domain.asList();
      String label = domain.toString();
      assertEquals(expected, view, label);
      assertEquals(view, expected, label);
      assertEquals(expected.hashCode(), view.hashCode(), label);
      assertEquals(expected.size(), view.size(), label);
      assertEquals(expected.toString(), view.toString(), label);
      for(int i = 0; i < expected.size(); i++) {
        assertEquals(expected.get(i), view.get(i), label + " " + i);
      }
      List<String> iterated = new ArrayList<String>();
      for(Iterator<String> values = view.iterator(); values.hasNext();) {
        iterated.add(values.next());
      }
      assertEquals(expected, iterated, label);
      for(String value : Arrays.asList("a", "b", "c", "x", "p", "q", "r", "z")) {
        assertEquals(expected.indexOf(value), view.indexOf(value), label + " " + value);
        assertEquals(expected.lastIndexOf(value), view.lastIndexOf(value), label + " " + value);
        assertEquals(expected.contains(value), view.contains(value), label + " " + value);
      }
      assertEquals(-1, view.indexOf(1));
      assertThrows(IndexOutOfBoundsException.class, () -> view.get(-1));
      assertThrows(IndexOutOfBoundsException.class, () -> view.get(expected.size()));
      assertEquals(expected, view.stream().collect(Collectors.toList()), label);
      assertEquals(new HashSet<String>(expected), new HashSet<String>(view), label);
    }
    assertEquals(Arrays.asList("b", "b"), Domain.of("b", "a", "b", "c", "b").asList().subList(1, 3));
  }

  @Test
  public void totalSizeIsALong() throws NoSuchMethodException {
    assertEquals(long.class, Domain.class.getMethod("totalSize").getReturnType());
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
