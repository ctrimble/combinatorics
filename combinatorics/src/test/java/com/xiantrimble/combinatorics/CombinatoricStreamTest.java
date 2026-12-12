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

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.util.Arrays;
import java.util.List;
import java.util.Spliterator;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.junit.Test;

/**
 * Tests for the stream support and the {@link java.util.List} contract of combinatoric
 * collections.
 */
public class CombinatoricStreamTest {

  /** 40 choose 12 is larger than {@link Integer#MAX_VALUE}. */
  private static Combinatoric<Integer> large() {
    return CombinatoricFactory.createCombinations(12, IntStream.rangeClosed(1, 40).boxed().toArray(Integer[]::new));
  }

  @Test
  public void countIsExactForLargeCollections() {
    Combinatoric<Integer> combinations = large();
    assertEquals(5586853480L, combinations.longSize());
    assertEquals(Integer.MAX_VALUE, combinations.size());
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
    assertArrayEquals(combinations.get(5586853480L / 2), first[0]);
  }

  @Test
  public void parallelStreamsOverLargeRangesKeepRankOrder() {
    Combinatoric<Integer> range = large().subList(4_000_000_000L, 4_000_200_000L);
    List<List<Integer>> sequential = range.stream().map(Arrays::asList).collect(Collectors.toList());
    List<List<Integer>> parallel = range.parallelStream().map(Arrays::asList).collect(Collectors.toList());
    assertEquals(200_000, sequential.size());
    assertEquals(sequential, parallel);
    assertEquals(Arrays.asList(range.get(0L)), sequential.get(0));
  }

  @Test
  public void parallelStreamsVisitEveryElement() {
    for(PermutationOrder order : PermutationOrder.values()) {
      // reflected, Myrvold-Ruskey and Steinhaus-Johnson-Trotter orders need a domain without like elements.
      boolean set = order == PermutationOrder.REFLECTED || order == PermutationOrder.MYRVOLD_RUSKEY || order == PermutationOrder.STEINHAUS_JOHNSON_TROTTER;
      Integer[] domain = set ? new Integer[]{1, 2, 3, 4, 5, 6, 7, 8} : new Integer[]{1, 1, 2, 2, 3, 3, 4, 5};
      // swap order needs every element.
      Combinatoric<Integer> permutations = CombinatoricFactory.createPermutations(order, order == PermutationOrder.SWAP ? 8 : 6, domain);
      AtomicLong count = new AtomicLong();
      long distinct = permutations.parallelStream().peek(e -> count.incrementAndGet()).map(Arrays::asList).distinct().count();
      assertEquals(permutations.longSize(), distinct);
      assertEquals(permutations.longSize(), count.get());
    }
  }

  @Test
  public void subListStreams() {
    Combinatoric<Integer> combinations = CombinatoricFactory.createCombinations(3, 1, 2, 3, 4, 5, 6);
    Combinatoric<Integer> middle = combinations.subList(5L, 15L).subList(2L, 8L);
    assertEquals(6, middle.stream().count());
    assertEquals(
        combinations.subList(7, 13).stream().map(Arrays::asList).collect(Collectors.toList()),
        middle.parallelStream().map(Arrays::asList).collect(Collectors.toList()));
  }

  @Test
  public void legacyPermutationsStream() {
    Permutations<Integer> permutations = new Permutations<Integer>(3, new Integer[]{1, 1, 2, 3});
    assertEquals(permutations.longSize(), permutations.stream().count());
    assertEquals(permutations.longSize(), permutations.parallelStream().map(Arrays::asList).distinct().count());
  }

  @Test
  public void defaultPermutationOrderIsLexicographic() {
    Combinatoric<Integer> permutations = CombinatoricFactory.createPermutations(3, 1, 1, 2, 3);
    assertTrue(permutations instanceof LexicographicPermutations);
    assertEquals(
        Arrays.asList(Arrays.asList(1, 1, 2), Arrays.asList(1, 1, 3), Arrays.asList(1, 2, 1)),
        permutations.stream().limit(3).map(Arrays::asList).collect(Collectors.toList()));
    assertTrue(CombinatoricFactory.createPermutations(2, Domain.of(1, 2)) instanceof LexicographicPermutations);
  }

  @Test
  public void domainCollector() {
    Domain<Integer> domain = Stream.of(3, 1, 2, 1).collect(Domain.toDomain(Integer.class));
    assertEquals(Domain.of(1, 1, 2, 3), domain);
    assertEquals(Integer.class, domain.getComponentType());
    assertArrayEquals(new int[]{2, 1, 1}, domain.toMultiplicity());
    assertEquals(Domain.of(1, 1, 2, 3), Domain.of(Integer.class, Arrays.asList(1, 2, 1, 3)));
  }

  @Test
  public void withMultiplicity() {
    Domain<Integer> domain = Domain.of(1, 2, 2, 3).withMultiplicity(3);
    assertArrayEquals(new int[]{3, 3, 3}, domain.toMultiplicity());
    assertEquals(Arrays.asList(1, 1, 1, 2, 2, 2, 3, 3, 3), domain.flatView());
    // combinations with unrestricted repetition: c(n + k - 1, k).
    assertEquals(MathUtils.binomialCoefficient(3 + 4 - 1, 4), CombinatoricFactory.createCombinations(4, Domain.of(1, 2, 3).withMultiplicity(4)).longSize());
    // permutations with unrestricted repetition: n^k.
    for(PermutationOrder order : PermutationOrder.values()) {
      if(order == PermutationOrder.MYRVOLD_RUSKEY || order == PermutationOrder.STEINHAUS_JOHNSON_TROTTER || order == PermutationOrder.SWAP) {
        // these orders need a domain without like elements, or every element.
        continue;
      }
      assertEquals(81, CombinatoricFactory.createPermutations(order, 4, Domain.of(1, 2, 3).withMultiplicity(4)).longSize());
    }
    try {
      Domain.of(1).withMultiplicity(0);
      fail();
    }
    catch (IllegalArgumentException expected) {
    }
  }

  @Test
  public void indexBounds() {
    Combinatoric<Integer> combinations = CombinatoricFactory.createCombinations(2, 1, 2, 3);
    assertOutOfBounds(() -> combinations.get(3L));
    assertOutOfBounds(() -> combinations.get(-1L));
    assertOutOfBounds(() -> combinations.subList(1L, 4L));
    assertOutOfBounds(() -> combinations.subList(2L, 1L));
    Combinatoric<Integer> sub = combinations.subList(1L, 3L);
    assertOutOfBounds(() -> sub.get(2L));
    assertOutOfBounds(() -> sub.subList(0L, 3L));
    Combinatoric<Integer> colex = CombinatoricFactory.createCombinations(CombinationOrder.COLEXICOGRAPHIC, 2, 1, 2, 3);
    assertOutOfBounds(() -> colex.get(3L));
  }

  @Test
  public void subListIsAList() {
    Combinatoric<Integer> combinations = CombinatoricFactory.createCombinations(2, 1, 2, 3, 4);
    Combinatoric<Integer> sub = combinations.subList(1L, 4L);
    Object[] array = sub.toArray();
    assertEquals(3, array.length);
    Integer[][] typed = sub.toArray(new Integer[0][]);
    assertArrayEquals(new Integer[]{1, 3}, typed[0]);
    assertArrayEquals(new Integer[]{2, 3}, typed[2]);
    assertTrue(sub.contains(new Integer[]{1, 4}));
    assertFalse(sub.contains(new Integer[]{1, 2}));
    assertEquals(1, sub.indexOf(new Integer[]{1, 4}));
    assertEquals(-1, sub.indexOf(new Integer[]{3, 4}));
    assertEquals(Arrays.asList(1, 4), Arrays.asList(sub.listIterator(1).next()));
    assertFalse(combinations.contains(new Integer[]{2, 1}));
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
