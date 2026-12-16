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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Array;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Spliterator;
import java.util.function.BiFunction;
import java.util.stream.Collectors;

/**
 * The contract every combinatoric keeps, checked against the list of its elements: the
 * size, the order, the bijection between ranks and elements, ranged and reverse
 * iteration with the iterator's indices, membership, streams and spliterators.  The
 * order tests share these checks, so each order is held to the same contract.
 */
final class CombinatoricContract {
  /** The most candidate sequences {@link #checkNonMembers} tries when it is given a limit. */
  static final long CANDIDATE_LIMIT = 50_000;

  private CombinatoricContract() {
  }

  /** Checks every part of the contract, with the elements expected in this order. */
  static <T> void checkAgainst(String label, List<List<T>> expected, Combinatoric<T> combinatoric, T outsider) {
    checkSize(label, expected, combinatoric);
    List<List<T>> actual = list(combinatoric);
    assertEquals(expected, actual, label);
    checkRanks(label, actual, combinatoric);
    checkRanges(label, actual, combinatoric);
    checkIterators(label, actual, combinatoric);
    checkNonMembers(label, actual, combinatoric, outsider, CANDIDATE_LIMIT);
    checkStreams(label, actual, combinatoric);
    checkSplits(label, actual, combinatoric);
  }

  /** The elements, in iteration order, as lists. */
  static <T> List<List<T>> list(Iterable<T[]> combinatoric) {
    List<List<T>> result = new ArrayList<List<T>>();
    for(T[] element : combinatoric) {
      result.add(Arrays.asList(element));
    }
    return result;
  }

  /** The size agrees with the number of elements, as a long, a BigInteger and by counting. */
  static <T> void checkSize(String label, List<List<T>> expected, Combinatoric<T> combinatoric) {
    assertEquals(expected.size(), combinatoric.longSize(), label);
    assertEquals(BigInteger.valueOf(expected.size()), combinatoric.bigSize(), label);
    assertEquals(expected.isEmpty(), combinatoric.isEmpty(), label);
    assertEquals(expected.size(), list(combinatoric).size(), label);
  }

  /** The elements in iteration order are the expected ones, in that order or as a set. */
  static <T> void checkElements(String label, List<List<T>> expected, List<List<T>> actual, boolean ordered) {
    if(ordered) {
      assertEquals(expected, actual, label);
    }
    else {
      assertEquals(new HashSet<List<T>>(expected), new HashSet<List<T>>(actual), label);
      assertEquals(actual.size(), new HashSet<List<T>>(actual).size(), label + " has duplicates");
      assertEquals(expected.size(), actual.size(), label);
    }
  }

  /** unrank, rank, indexOf and contains agree with the iteration order. */
  static <T> void checkRanks(String label, List<List<T>> actual, Combinatoric<T> combinatoric) {
    for(int i = 0; i < actual.size(); i++) {
      T[] element = combinatoric.unrank((long)i);
      assertEquals(actual.get(i), Arrays.asList(element), label);
      assertEquals(i, combinatoric.rank(element), label);
      assertEquals(i, combinatoric.asList().indexOf(element), label);
      assertEquals(i, combinatoric.asList().indexOf((Object)element), label);
      assertTrue(combinatoric.contains(element), label);
    }
  }

  /** Every short range from every start lists the same elements as iteration. */
  static <T> void checkRanges(String label, List<List<T>> actual, Combinatoric<T> combinatoric) {
    int size = actual.size();
    for(int from = 0; from <= size; from++) {
      int to = Math.min(size, from + 3 + from % 5);
      assertEquals(actual.subList(from, to), list(combinatoric.subList((long)from, (long)to)), label);
    }
  }

  /**
   * Forward and backward iteration list the same elements, the iterator's indices track
   * its position both ways, and it can turn around in the middle.
   */
  static <T> void checkIterators(String label, List<List<T>> actual, Combinatoric<T> combinatoric) {
    int size = actual.size();
    CombinatoricIterator<T> forward = combinatoric.iterator();
    for(int i = 0; i < size; i++) {
      assertEquals(i, forward.nextLongIndex(), label);
      assertEquals(i - 1, forward.previousLongIndex(), label);
      assertEquals(actual.get(i), Arrays.asList(forward.next()), label);
    }
    assertFalse(forward.hasNext(), label);
    assertEquals(size, forward.nextLongIndex(), label);
    assertEquals(size - 1, forward.previousLongIndex(), label);

    List<List<T>> backward = new ArrayList<List<T>>();
    CombinatoricIterator<T> iterator = combinatoric.listIterator((long)size);
    for(int i = size; iterator.hasPrevious(); i--) {
      assertEquals(i, iterator.nextLongIndex(), label);
      assertEquals(i - 1, iterator.previousLongIndex(), label);
      backward.add(0, Arrays.asList(iterator.previous()));
    }
    assertEquals(actual, backward, label);
    assertEquals(0, iterator.nextLongIndex(), label);
    assertEquals(-1, iterator.previousLongIndex(), label);

    // change direction in the middle.
    if(size > 2) {
      CombinatoricIterator<T> middle = combinatoric.listIterator((long)(size / 2));
      assertEquals(actual.get(size / 2), Arrays.asList(middle.next()), label);
      assertEquals(size / 2, middle.previousLongIndex(), label);
      assertEquals(actual.get(size / 2), Arrays.asList(middle.previous()), label);
      assertEquals(size / 2 - 1, middle.previousLongIndex(), label);
      assertEquals(actual.get(size / 2 - 1), Arrays.asList(middle.previous()), label);
      assertEquals(size / 2 - 1, middle.nextLongIndex(), label);
    }
  }

  /**
   * Arrays that are not elements are not found: a longer array, null, an array holding a
   * value from outside the domain, and every sequence over the domain's values that is not
   * an element, when there are at most {@code limit} of them.
   */
  static <T> void checkNonMembers(String label, List<List<T>> actual, Combinatoric<T> combinatoric, T outsider,
      long limit) {
    Domain<T> domain = combinatoric.domain();
    int k = combinatoric.k();
    assertFalse(combinatoric.contains(newArray(domain, k + 1)), label);
    assertFalse(combinatoric.asList().contains("not an element"), label);
    assertFalse(combinatoric.contains(null), label);
    if(k > 0) {
      T[] unknown = newArray(domain, k);
      Arrays.fill(unknown, outsider);
      assertFalse(combinatoric.contains(unknown), label);
      assertEquals(-1, combinatoric.rank(unknown), label);
      assertEquals(-1, combinatoric.asList().indexOf((Object)unknown), label);
    }
    if(Math.pow(domain.distinctSize(), k) <= limit) {
      HashSet<List<T>> members = new HashSet<List<T>>(actual);
      for(List<T> candidate : enumerate(domain.multiplicity(Math.max(k, 1)), k, true)) {
        if(!members.contains(candidate)) {
          T[] array = candidate.toArray(newArray(domain, k));
          assertFalse(combinatoric.contains(array), () -> label + " " + candidate);
          assertEquals(-1, combinatoric.rank(array), () -> label + " " + candidate);
        }
      }
    }
  }

  /** Sequential and parallel streams list the elements in rank order. */
  static <T> void checkStreams(String label, List<List<T>> actual, Combinatoric<T> combinatoric) {
    assertEquals(actual, combinatoric.stream().map(Arrays::asList).collect(Collectors.toList()), label);
    assertEquals(actual, combinatoric.parallelStream().map(Arrays::asList).collect(Collectors.toList()), label);
    assertEquals(actual.size(), combinatoric.stream().count(), label);
  }

  /** Splitting the spliterator as far as it goes leaves pieces that cover the elements in order. */
  static <T> void checkSplits(String label, List<List<T>> actual, Combinatoric<T> combinatoric) {
    List<List<T>> leaves = new ArrayList<List<T>>();
    collectLeaves(combinatoric.spliterator(), leaves);
    assertEquals(actual, leaves, label);
  }

  /**
   * Splits a spliterator as far as possible, checking that the two halves of every split
   * account for its whole size, and adds the elements of the pieces in order.
   */
  static <T> void collectLeaves(Spliterator<T[]> spliterator, List<List<T>> leaves) {
    long size = spliterator.estimateSize();
    Spliterator<T[]> prefix = spliterator.trySplit();
    if(prefix == null) {
      spliterator.forEachRemaining(e -> leaves.add(Arrays.asList(e)));
      return;
    }
    assertEquals(size, prefix.estimateSize() + spliterator.estimateSize());
    collectLeaves(prefix, leaves);
    collectLeaves(spliterator, leaves);
  }

  /** A new array of the domain's component type. */
  static <T> T[] newArray(Domain<T> domain, int length) {
    @SuppressWarnings("unchecked")
    T[] array = (T[])Array.newInstance(domain.componentType(), length);
    return array;
  }

  /**
   * Enumerates the combinations (sequences that are non decreasing by domain position) or
   * permutations of length k, in lexicographic order of domain positions.
   */
  static <T> List<List<T>> enumerate(Domain<T> domain, int k, boolean permutation) {
    List<List<T>> result = new ArrayList<List<T>>();
    int[] available = domain.multiplicities();
    List<T> values = domain.distinct();
    @SuppressWarnings("unchecked")
    BiFunction<Integer, Integer, Void>[] recurse = new BiFunction[1];
    List<T> current = new ArrayList<T>(Collections.nCopies(k, (T)null));
    recurse[0] = (position, minimum) -> {
      if(position == k) {
        result.add(new ArrayList<T>(current));
        return null;
      }
      for(int v = permutation ? 0 : minimum; v < values.size(); v++) {
        if(available[v] == 0) {
          continue;
        }
        available[v]--;
        current.set(position, values.get(v));
        recurse[0].apply(position + 1, v);
        available[v]++;
      }
      return null;
    };
    recurse[0].apply(0, 0);
    return result;
  }
}
