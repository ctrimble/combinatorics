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
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.Spliterator;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

/**
 * Collections with more than {@link Long#MAX_VALUE} elements iterate, stream and walk from
 * their first element, while the methods that need a rank or the size throw.
 */
public class OversizedTest {
  /** How many elements of each collection to check. */
  private static final int PREFIX = 400;

  private static Domain<Integer> distinct(int n) {
    return Domain.copyOf(IntStream.range(0, n).boxed().collect(Collectors.toList()));
  }

  /** 40 values, with multiplicities 1, 2, 3, 4, 1, 2, ... */
  private static Domain<Integer> mixed() {
    List<Integer> values = new ArrayList<Integer>();
    for(int v = 0; v < 40; v++) {
      for(int c = 0; c <= v % 4; c++) {
        values.add(v);
      }
    }
    return Domain.copyOf(values);
  }

  /** Two values that each appear 40 times, so one level has more than a long of words. */
  private static Domain<Integer> lopsided() {
    List<Integer> values = new ArrayList<Integer>();
    for(int c = 0; c < 40; c++) {
      values.add(0);
      values.add(1);
    }
    values.addAll(Arrays.asList(2, 2, 3));
    return Domain.copyOf(values);
  }

  private static List<Combinatoric<Integer>> oversized() {
    List<Combinatoric<Integer>> result = new ArrayList<Combinatoric<Integer>>();
    List<Selection<Integer>> selections = Arrays.asList(
        distinct(70).choose(35), distinct(300).choose(12), distinct(40).multiplicity(3).choose(40),
        distinct(70).multiplicity(100).choose(40), mixed().choose(45));
    for(Selection<Integer> selection : selections) {
      for(CombinationOrder order : selection.supportedOrders()) {
        result.add(selection.order(order));
      }
    }
    List<Arrangement<Integer>> arrangements = Arrays.asList(
        distinct(21).arrangeAll(), distinct(25).arrange(16), distinct(80).arrangeAll(), distinct(200).arrange(12),
        distinct(14).multiplicity(2).arrangeAll(), distinct(14).multiplicity(2).arrange(20),
        distinct(10).multiplicity(30).arrange(30), distinct(2).multiplicity(40).arrangeAll(),
        mixed().arrange(45), mixed().arrangeAll(), lopsided().arrangeAll());
    for(Arrangement<Integer> arrangement : arrangements) {
      for(PermutationOrder order : arrangement.supportedOrders()) {
        if(order != PermutationOrder.TWO_CHANGE) {
          result.add(arrangement.order(order));
        }
      }
    }
    return result;
  }

  /** Stops a walk. */
  private static final class Stop extends RuntimeException {
    private static final long serialVersionUID = 1L;
  }

  @Test
  public void everyOrderListsItsFirstElementsPastLongMaxValue() {
    List<Combinatoric<Integer>> collections = oversized();
    Set<Object> orders = new HashSet<Object>();
    for(Combinatoric<Integer> collection : collections) {
      orders.add(collection.getClass());
      checkPrefix(collection);
    }
    // every order but two-change, which ranks every step.
    assertEquals(CombinationOrder.values().length + PermutationOrder.values().length - 1, orders.size());
  }

  private static void checkPrefix(Combinatoric<Integer> collection) {
    String label = collection.toString();
    AbstractIndexedCombinatoric<Integer> indexed = (AbstractIndexedCombinatoric<Integer>)collection;
    assertTrue(collection.bigSize().bitLength() > 63, label);
    List<Integer[]> prefix = new ArrayList<Integer[]>();
    CombinatoricIterator<Integer> iterator = collection.iterator();
    for(int i = 0; i < PREFIX; i++) {
      assertTrue(iterator.hasNext(), label);
      assertEquals(i, iterator.nextLongIndex(), label);
      prefix.add(iterator.next());
    }
    // distinct elements of the collection.
    Set<List<Integer>> seen = new HashSet<List<Integer>>();
    int[] multiplicities = indexed.domain.multiplicities();
    for(Integer[] element : prefix) {
      assertTrue(seen.add(Arrays.asList(element)), label);
      assertTrue(collection.contains(element), label + " " + Arrays.toString(element));
      int[] used = new int[multiplicities.length];
      for(int i = 0; i < element.length; i++) {
        assertTrue(++used[element[i]] <= multiplicities[element[i]], label);
        if(indexed.isCombination() && i > 0) {
          assertTrue(element[i - 1] <= element[i], label);
        }
      }
    }
    // the first element has no predecessor.
    int[] state = new int[indexed.k];
    indexed.first(state);
    assertArrayEquals(prefix.get(0), indexed.toElement(state), label);
    assertFalse(indexed.predecessor(state, indexed.newScratch()), label);
    // the iterator moves back over the same elements.
    for(int i = PREFIX - 1; i >= 0; i--) {
      assertArrayEquals(prefix.get(i), iterator.previous(), label);
    }
    assertFalse(iterator.hasPrevious(), label);
    // streams and walks list the same elements.
    List<Integer[]> streamed = collection.stream().limit(PREFIX).collect(Collectors.toList());
    for(int i = 0; i < PREFIX; i++) {
      assertArrayEquals(prefix.get(i), streamed.get(i), label);
    }
    int[] visits = {0};
    try {
      collection.forEachChange(new Visitor<Integer>() {
        private Integer[] current;

        @Override
        public void initialize(Integer[] first) {
          current = first.clone();
        }

        @Override
        public void interchange(int i, int j) {
          Integer value = current[i];
          current[i] = current[j];
          current[j] = value;
        }

        @Override
        public void replace(int i, Integer oldValue, Integer newValue) {
          assertEquals(oldValue, current[i]);
          current[i] = newValue;
        }

        @Override
        public void visit() {
          assertArrayEquals(prefix.get(visits[0]), current);
          if(++visits[0] == PREFIX) {
            throw new Stop();
          }
        }
      });
      fail(label + " walk ended");
    }
    catch(Stop expected) {
      // the walk has no end in practice.
    }
    assertFalse(collection.isEmpty(), label);
    assertEquals(0, collection.spliterator().characteristics() & Spliterator.SIZED, label);
    assertTrue(label.contains(collection.bigSize().toString()), label);
  }

  @Test
  public void sizedMethodsThrow() {
    Combinatoric<Integer> permutations = distinct(21).arrangeAll();
    Integer[] first = permutations.iterator().next();
    assertFalse(permutations.isEmpty());
    List<Runnable> calls = Arrays.<Runnable>asList(
        permutations::longSize, () -> permutations.unrank(0), () -> permutations.rank(first),
        () -> permutations.listIterator(0), () -> permutations.subList(0, 1), permutations::asList);
    for(Runnable call : calls) {
      try {
        call.run();
        fail("expected ArithmeticException");
      }
      catch(ArithmeticException expected) {
        // there are 21! permutations.
      }
    }
    try {
      permutations.longSize();
    }
    catch(ArithmeticException expected) {
      assertTrue(expected.getMessage().contains("51090942171709440000 permutations"), expected.getMessage());
      assertTrue(expected.getMessage().contains("bigSize()"), expected.getMessage());
    }
  }

  @Test
  public void bigSizeCountsWithoutCreating() {
    assertEquals(new BigInteger("51090942171709440000"), distinct(21).arrangeAll().bigSize());
    assertEquals(new BigInteger("51090942171709440000"), distinct(21).arrangeAll().order(PermutationOrder.HEAP).bigSize());
    assertEquals(Counts.bigC(35, distinct(70).multiplicities()), distinct(70).choose(35).order(CombinationOrder.CHASE).bigSize());
  }

  @Test
  public void containsChecksTheValues() {
    Combinatoric<Integer> combinations = distinct(40).multiplicity(3).choose(40);
    Integer[] element = combinations.iterator().next();
    assertTrue(combinations.contains(element));
    Integer[] reordered = element.clone();
    reordered[0] = element[element.length - 1];
    reordered[element.length - 1] = element[0];
    assertFalse(combinations.contains(reordered));
    Integer[] tooMany = element.clone();
    tooMany[3] = element[0];
    assertFalse(combinations.contains(tooMany));
    Integer[] unknown = element.clone();
    unknown[0] = 99;
    assertFalse(combinations.contains(unknown));
    assertFalse(combinations.contains(Arrays.copyOf(element, 39)));
    assertFalse(combinations.contains(null));

    Combinatoric<Integer> permutations = mixed().arrangeAll();
    Integer[] permutation = permutations.iterator().next();
    Integer[] swapped = permutation.clone();
    swapped[0] = permutation[permutation.length - 1];
    swapped[permutation.length - 1] = permutation[0];
    assertTrue(permutations.contains(permutation));
    assertTrue(permutations.contains(swapped));
    Integer[] extra = permutation.clone();
    extra[0] = 0;
    extra[1] = 0;
    assertFalse(permutations.contains(extra));
  }

  @Test
  public void twoChangeOrderRejectsCollectionsPastLongMaxValue() {
    try {
      distinct(21).arrangeAll().order(PermutationOrder.TWO_CHANGE);
      fail("expected IllegalArgumentException");
    }
    catch(IllegalArgumentException expected) {
      assertTrue(expected.getMessage().contains("LEXICOGRAPHIC"), expected.getMessage());
    }
  }

  /** Orders that write the first state without unranking agree with unranking 0. */
  @Test
  public void firstAgreesWithUnrankingZero() {
    List<Domain<Integer>> domains = Arrays.asList(
        distinct(1), distinct(2), distinct(5), distinct(7), distinct(4).multiplicity(2), distinct(3).multiplicity(3),
        Domain.of(1, 1, 2, 3, 3, 3), Domain.of(1, 2, 2, 3, 4, 4, 4, 5));
    int checked = 0;
    for(Domain<Integer> domain : domains) {
      for(int k = 0; k <= domain.totalSize() + 1; k++) {
        List<Combinatoric<Integer>> collections = new ArrayList<Combinatoric<Integer>>();
        for(CombinationOrder order : domain.choose(k).supportedOrders()) {
          collections.add(domain.choose(k).order(order));
        }
        for(PermutationOrder order : domain.arrange(k).supportedOrders()) {
          collections.add(domain.arrange(k).order(order));
        }
        for(Combinatoric<Integer> collection : collections) {
          if(collection.isEmpty()) {
            continue;
          }
          AbstractIndexedCombinatoric<Integer> indexed = (AbstractIndexedCombinatoric<Integer>)collection;
          int[] first = new int[k];
          indexed.first(first);
          assertArrayEquals(collection.unrank(0), indexed.toElement(first), collection.toString());
          checked++;
        }
      }
    }
    assertTrue(checked > 300);
  }

  /**
   * A collection written outside the library that only overrides {@code bigSize()} still
   * gets an {@code isEmpty()}, spliterator and stream that work past {@link Long#MAX_VALUE}.
   */
  @Test
  public void defaultMethodsWorkPastLongMaxValue() {
    Combinatoric<Integer> oversized = distinct(21).arrange(21);
    Combinatoric<Integer> custom = new Combinatoric<Integer>() {
      public int k() {
        return oversized.k();
      }

      public Domain<Integer> domain() {
        return oversized.domain();
      }

      public long longSize() {
        return oversized.longSize();
      }

      public BigInteger bigSize() {
        return oversized.bigSize();
      }

      public boolean contains(Integer[] element) {
        return oversized.contains(element);
      }

      public long rank(Integer[] element) {
        return oversized.rank(element);
      }

      public Integer[] unrank(long index) {
        return oversized.unrank(index);
      }

      public CombinatoricIterator<Integer> iterator() {
        return oversized.iterator();
      }

      public CombinatoricIterator<Integer> listIterator(long index) {
        return oversized.listIterator(index);
      }

      public Combinatoric<Integer> subList(long fromIndex, long toIndex) {
        return oversized.subList(fromIndex, toIndex);
      }
    };

    assertFalse(custom.isEmpty());
    assertFalse(custom.spliterator().hasCharacteristics(Spliterator.SIZED));
    List<Integer[]> first = custom.stream().limit(3).collect(Collectors.toList());
    assertEquals(3, first.size());
    assertArrayEquals(oversized.iterator().next(), first.get(0));
  }
}
