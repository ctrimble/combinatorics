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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

/**
 * Contracts at the edges: an iterator after its action throws, the hash code of a list view,
 * and finding an element whose array has another class.
 */
public class ContractEdgeCaseTest {

  /** Stops an action. */
  private static final class Stop extends RuntimeException {
    private static final long serialVersionUID = 1L;
  }

  private static List<Combinatoric<Integer>> everyOrder() {
    Domain<Integer> domain = Domain.of(1, 2, 3, 4, 5);
    List<Combinatoric<Integer>> collections = new ArrayList<Combinatoric<Integer>>();
    for(CombinationOrder order : domain.choose(2).supportedOrders()) {
      collections.add(domain.choose(2).order(order));
    }
    for(PermutationOrder order : domain.arrange(3).supportedOrders()) {
      collections.add(domain.arrange(3).order(order));
    }
    for(PermutationOrder order : domain.arrangeAll().supportedOrders()) {
      collections.add(domain.arrangeAll().order(order));
    }
    return collections;
  }

  /** Like the default forEachRemaining, every element given to the action counts as returned. */
  @Test
  public void forEachRemainingKeepsItsPlaceWhenTheActionThrows() {
    for(Combinatoric<Integer> collection : everyOrder()) {
      String label = collection.toString();
      for(long start : new long[] {0, 1, 4}) {
        CombinatoricIterator<Integer> iterator = collection.listIterator(start);
        int[] seen = {0};
        try {
          iterator.forEachRemaining(element -> {
            if(++seen[0] == 3) {
              throw new Stop();
            }
          });
          fail("expected the action to stop the iteration");
        }
        catch(Stop expected) {
        }
        long next = start + 3;
        assertEquals(next, iterator.nextLongIndex(), label + " from " + start);
        assertEquals(next - 1, iterator.previousLongIndex(), label + " from " + start);
        assertArrayEquals(collection.unrank(next), iterator.next(), label + " from " + start);
        assertArrayEquals(collection.unrank(next), iterator.previous(), label + " from " + start);
        assertArrayEquals(collection.unrank(next - 1), iterator.previous(), label + " from " + start);
      }
      // on a sub-list, and to the end once the action no longer throws.
      Combinatoric<Integer> sub = collection.subList(2, 8);
      CombinatoricIterator<Integer> iterator = sub.iterator();
      try {
        iterator.forEachRemaining(element -> {
          throw new Stop();
        });
      }
      catch(Stop expected) {
      }
      assertEquals(1, iterator.nextLongIndex(), label);
      List<Integer[]> rest = new ArrayList<Integer[]>();
      iterator.forEachRemaining(rest::add);
      assertEquals(5, rest.size(), label);
      assertArrayEquals(collection.unrank(7), rest.get(4), label);
      assertEquals(6, iterator.nextLongIndex(), label);
      assertFalse(iterator.hasNext(), label);
      assertArrayEquals(collection.unrank(7), iterator.previous(), label);
    }
  }

  @Test
  public void listViewsHashAndCompareByValues() {
    for(Combinatoric<Integer> collection : everyOrder()) {
      String label = collection.toString();
      List<Integer[]> view = collection.asList();
      assertEquals(view.hashCode(), view.hashCode(), label);
      assertEquals(view, view, label);
      assertEquals(view, collection.asList(), label);
      assertEquals(view.hashCode(), collection.asList().hashCode(), label);
      Set<List<Integer[]>> set = new HashSet<List<Integer[]>>();
      set.add(view);
      assertTrue(set.contains(view), label);
      assertTrue(set.contains(collection.asList()), label);
      List<Integer[]> copies = new ArrayList<Integer[]>();
      for(Integer[] element : collection) {
        copies.add(element.clone());
      }
      assertEquals(view, copies, label);
      int expected = 1;
      for(Integer[] element : copies) {
        expected = 31 * expected + Arrays.hashCode(element);
      }
      assertEquals(expected, view.hashCode(), label);
      assertNotEquals(view, copies.subList(1, copies.size()), label);
      assertEquals(view.subList(1, 3), copies.subList(1, 3), label);
    }
    Domain<Integer> domain = Domain.of(1, 2, 3);
    assertNotEquals(domain.choose(2).asList(), domain.choose(2).order(CombinationOrder.REVOLVING_DOOR).asList()
        .subList(0, 2));
    assertNotEquals(domain.choose(2).asList(), Arrays.asList("a", "b", "c"));
    assertNotEquals(domain.choose(2).asList(), domain.arrange(2).asList());
  }

  @SuppressWarnings("unchecked")
  private static Combinatoric<Object> untyped(Combinatoric<?> collection) {
    return (Combinatoric<Object>)collection;
  }

  /** contains compares values, both by rank and past Long.MAX_VALUE elements. */
  @Test
  public void containsComparesValuesOnBothPaths() {
    Combinatoric<String> small = Domain.of("a", "b", "c").choose(2).order(CombinationOrder.LEXICOGRAPHIC);
    assertTrue(untyped(small).contains(new Object[] {"a", "b"}));
    assertFalse(untyped(small).contains(new Object[] {"b", "a"}));
    assertTrue(small.asList().contains(new Object[] {"a", "b"}));

    Domain<Integer> seventy = Domain.copyOf(IntStream.range(0, 70).boxed().collect(Collectors.toList()));
    for(CombinationOrder order : seventy.choose(35).supportedOrders()) {
      Combinatoric<Integer> oversized = seventy.choose(35).order(order);
      Integer[] element = oversized.iterator().next();
      Object[] copy = Arrays.copyOf(element, element.length, Object[].class);
      assertTrue(oversized.contains(element), order.name());
      assertTrue(untyped(oversized).contains(copy), order.name());
      copy[0] = "not a value";
      assertFalse(untyped(oversized).contains(copy), order.name());
    }
    for(PermutationOrder order : seventy.arrange(21).supportedOrders()) {
      if(order == PermutationOrder.TWO_CHANGE) {
        continue; // cannot rank this many permutations
      }
      Combinatoric<Integer> oversized = seventy.arrange(21).order(order);
      Integer[] element = oversized.iterator().next();
      Object[] copy = Arrays.copyOf(element, element.length, Object[].class);
      assertTrue(untyped(oversized).contains(copy), order.name());
    }
  }
}
