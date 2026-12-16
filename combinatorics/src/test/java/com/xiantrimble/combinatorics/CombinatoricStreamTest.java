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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.util.Arrays;
import java.util.List;
import java.util.Spliterator;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

/**
 * Tests for the stream support and the {@link java.util.List} contract of combinatoric
 * collections.
 */
public class CombinatoricStreamTest {

  /** 40 choose 12 is larger than {@link Integer#MAX_VALUE}. */
  private static Combinatoric<Integer> large() {
    return Domain.of(IntStream.rangeClosed(1, 40).boxed().toArray(Integer[]::new)).choose(12);
  }

  @Test
  public void countIsExactForLargeCollections() {
    Combinatoric<Integer> combinations = large();
    assertEquals(5586853480L, combinations.longSize());
    try {
      combinations.asList();
      fail("expected an ArithmeticException");
    }
    catch(ArithmeticException expected) {
      // a List cannot hold more than Integer.MAX_VALUE elements.
    }
    // a sized stream reports the count without traversing.
    assertEquals(5586853480L, combinations.stream().count());
    assertEquals(5586853480L, combinations.spliterator().getExactSizeIfKnown());
  }

  @Test
  public void spliteratorCharacteristics() {
    Spliterator<Integer[]> spliterator = large().spliterator();
    int expected = Spliterator.ORDERED | Spliterator.SIZED | Spliterator.SUBSIZED | Spliterator.IMMUTABLE | Spliterator.NONNULL;
    assertEquals(expected, spliterator.characteristics());
    Spliterator<Integer[]> prefix = spliterator.trySplit();
    assertNotNull(prefix);
    assertEquals(5586853480L / 2, prefix.estimateSize());
    assertEquals(5586853480L - 5586853480L / 2, spliterator.estimateSize());
  }

  @Test
  public void splitsStartAtTheirRank() {
    Combinatoric<Integer> combinations = large();
    Spliterator<Integer[]> suffix = combinations.spliterator();
    suffix.trySplit();
    Integer[][] first = new Integer[1][];
    assertTrue(suffix.tryAdvance(e -> first[0] = e));
    assertArrayEquals(combinations.unrank(5586853480L / 2), first[0]);
  }

  @Test
  public void parallelStreamsOverLargeRangesKeepRankOrder() {
    Combinatoric<Integer> range = large().subList(4_000_000_000L, 4_000_200_000L);
    List<List<Integer>> sequential = range.stream().map(Arrays::asList).collect(Collectors.toList());
    List<List<Integer>> parallel = range.parallelStream().map(Arrays::asList).collect(Collectors.toList());
    assertEquals(200_000, sequential.size());
    assertEquals(sequential, parallel);
    assertEquals(Arrays.asList(range.unrank(0L)), sequential.get(0));
  }

  @Test
  public void parallelStreamsVisitEveryElement() {
    for(PermutationOrder order : PermutationOrder.values()) {
      // swap and cool-lex orders need every element.
      int k = order == PermutationOrder.MULTISET_SWAP || order == PermutationOrder.COOL_LEX ? 8 : 6;
      Combinatoric<Integer> permutations;
      try {
        permutations = Domain.of(1, 1, 2, 2, 3, 3, 4, 5).arrange(k).order(order);
      }
      catch (IllegalArgumentException e) {
        // some orders need a domain without like elements.
        permutations = Domain.of(1, 2, 3, 4, 5, 6, 7, 8).arrange(k).order(order);
      }
      AtomicLong count = new AtomicLong();
      long distinct = permutations.parallelStream().peek(e -> count.incrementAndGet()).map(Arrays::asList).distinct().count();
      assertEquals(permutations.longSize(), distinct);
      assertEquals(permutations.longSize(), count.get());
    }
  }

  @Test
  public void subListStreams() {
    Combinatoric<Integer> combinations = Domain.of(1, 2, 3, 4, 5, 6).choose(3);
    Combinatoric<Integer> middle = combinations.subList(5L, 15L).subList(2L, 8L);
    assertEquals(6, middle.stream().count());
    assertEquals(
        combinations.subList(7, 13).stream().map(Arrays::asList).collect(Collectors.toList()),
        middle.parallelStream().map(Arrays::asList).collect(Collectors.toList()));
  }

  @Test
  public void defaultPermutationOrderIsLexicographic() {
    Combinatoric<Integer> permutations = Domain.of(1, 1, 2, 3).arrange(3);
    assertEquals(
        Domain.of(1, 1, 2, 3).arrange(3).order(PermutationOrder.LEXICOGRAPHIC).stream().map(Arrays::asList).collect(Collectors.toList()),
        permutations.stream().map(Arrays::asList).collect(Collectors.toList()));
    assertEquals(
        Arrays.asList(Arrays.asList(1, 1, 2), Arrays.asList(1, 1, 3), Arrays.asList(1, 2, 1)),
        permutations.stream().limit(3).map(Arrays::asList).collect(Collectors.toList()));
    assertTrue(Domain.of(1, 2).arrange(2).order(PermutationOrder.LEXICOGRAPHIC) instanceof LexicographicPermutations);
  }

  @Test
  public void domainCollector() {
    Domain<Integer> domain = Stream.of(3, 1, 2, 1).collect(Domain.toDomain(Integer.class));
    assertEquals(Domain.of(3, 1, 1, 2), domain);
    assertEquals(Domain.of(1, 1, 2, 3), domain.sorted());
    assertEquals(Integer.class, domain.componentType());
    assertArrayEquals(new int[]{1, 2, 1}, domain.multiplicities());
    assertEquals(Domain.of(1, 1, 2, 3), Domain.copyOf(Integer.class, Arrays.asList(1, 2, 1, 3)));
  }

  @Test
  public void multiplicity() {
    Domain<Integer> domain = Domain.of(1, 2, 2, 3).multiplicity(3);
    assertArrayEquals(new int[]{3, 3, 3}, domain.multiplicities());
    assertEquals(Arrays.asList(1, 1, 1, 2, 2, 2, 3, 3, 3), domain.asList());
    // combinations with unrestricted repetition: c(n + k - 1, k).
    assertEquals(MathUtils.binomialCoefficient(3 + 4 - 1, 4), Domain.of(1, 2, 3).multiplicity(4).choose(4).longSize());
    // permutations with unrestricted repetition: n^k.
    for(PermutationOrder order : PermutationOrder.values()) {
      Combinatoric<Integer> permutations;
      try {
        permutations = Domain.of(1, 2, 3).multiplicity(4).arrange(4).order(order);
      }
      catch (IllegalArgumentException e) {
        // some orders need a domain without like elements, or every element.
        continue;
      }
      assertEquals(81, permutations.longSize());
    }
    try {
      Domain.of(1).multiplicity(0);
      fail();
    }
    catch (IllegalArgumentException expected) {
    }
  }

  @Test
  public void indexBounds() {
    Combinatoric<Integer> combinations = Domain.of(1, 2, 3).choose(2);
    assertOutOfBounds(() -> combinations.unrank(3L));
    assertOutOfBounds(() -> combinations.unrank(-1L));
    assertOutOfBounds(() -> combinations.subList(1L, 4L));
    assertOutOfBounds(() -> combinations.subList(2L, 1L));
    Combinatoric<Integer> sub = combinations.subList(1L, 3L);
    assertOutOfBounds(() -> sub.unrank(2L));
    assertOutOfBounds(() -> sub.subList(0L, 3L));
    Combinatoric<Integer> colex = Domain.of(1, 2, 3).choose(2).order(CombinationOrder.COLEXICOGRAPHIC);
    assertOutOfBounds(() -> colex.unrank(3L));
  }

  @Test
  public void subListFindsOnlyItsRange() {
    Combinatoric<Integer> combinations = Domain.of(1, 2, 3, 4).choose(2);
    Combinatoric<Integer> sub = combinations.subList(1L, 4L);
    assertEquals(3, sub.longSize());
    assertTrue(sub.contains(new Integer[]{1, 4}));
    assertFalse(sub.contains(new Integer[]{1, 2}));
    assertEquals(1, sub.rank(new Integer[]{1, 4}));
    // members of the parent before and after the range are not in the range.
    assertEquals(-1, sub.rank(new Integer[]{1, 2}));
    assertEquals(-1, sub.rank(new Integer[]{3, 4}));
    // not members at all.
    assertEquals(-1, sub.rank(new Integer[]{2, 1}));
    assertEquals(-1, sub.rank(new Integer[]{1, 9}));
    assertEquals(Arrays.asList(1, 4), Arrays.asList(sub.listIterator(1).next()));
    assertEquals(Arrays.asList(1, 3), Arrays.asList(sub.listIterator(1).previous()));
    assertFalse(combinations.contains(new Integer[]{2, 1}));
  }

  @Test
  public void asListIsAListView() {
    Combinatoric<Integer> combinations = Domain.of(1, 2, 3, 4).choose(2);
    List<Integer[]> sub = combinations.subList(1L, 4L).asList();
    assertEquals(3, sub.size());
    Object[] array = sub.toArray();
    assertEquals(3, array.length);
    Integer[][] typed = sub.toArray(new Integer[0][]);
    assertArrayEquals(new Integer[]{1, 3}, typed[0]);
    assertArrayEquals(new Integer[]{2, 3}, typed[2]);
    assertArrayEquals(new Integer[]{1, 4}, sub.get(1));
    assertTrue(sub.contains(new Integer[]{1, 4}));
    assertFalse(sub.contains(new Integer[]{1, 2}));
    assertFalse(sub.contains("not an element"));
    assertEquals(1, sub.indexOf(new Integer[]{1, 4}));
    assertEquals(1, sub.lastIndexOf(new Integer[]{1, 4}));
    assertEquals(-1, sub.indexOf(new Integer[]{3, 4}));
    assertEquals(2, sub.subList(1, 3).size());
    assertArrayEquals(new Integer[]{2, 3}, sub.subList(1, 3).get(1));
    assertEquals("[[1, 3], [1, 4], [2, 3]]", sub.toString());
    assertEquals(3, sub.stream().count());
    try {
      sub.add(new Integer[]{3, 4});
      fail("expected an UnsupportedOperationException");
    }
    catch(UnsupportedOperationException expected) {
      // the view is unmodifiable.
    }
  }

  @Test
  public void isNotAList() {
    Combinatoric<Integer> combinations = Domain.of(1, 2, 3).choose(2);
    assertFalse(combinations instanceof java.util.Collection);
    assertFalse(combinations.subList(0L, 2L) instanceof java.util.Collection);
    assertFalse(Domain.of(1, 2, 3).choose(2).order(CombinationOrder.COOL_LEX) instanceof java.util.Collection);
  }

  @Test
  public void toStringDescribesTheCollection() {
    Combinatoric<Integer> combinations = Domain.of(1, 2, 3).choose(2).order(CombinationOrder.COLEXICOGRAPHIC);
    String description = combinations.toString();
    assertTrue(description.contains("k=2"), description);
    assertTrue(description.contains("size=3"), description);
    assertTrue(combinations.subList(1L, 3L).toString().endsWith(".subList(1, 3)"), description);
    // a selection with no order chosen describes its lexicographic combinations.
    assertTrue(Domain.of(1, 2, 3).choose(2).toString().contains("size=3"));
  }

  private static void assertOutOfBounds(Runnable action) {
    try {
      action.run();
      fail("expected an IndexOutOfBoundsException");
    }
    catch (IndexOutOfBoundsException expected) {
    }
  }
}
