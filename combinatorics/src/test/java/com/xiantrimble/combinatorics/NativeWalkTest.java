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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import org.junit.jupiter.api.Test;

/**
 * Checks the walk of each order that reports its own changes against the reference walk of
 * {@link ChangeWalker}, which finds the changes by comparing states.  The two must make
 * exactly the same calls, in the same order, for every range of every order.
 */
public class NativeWalkTest {

  /** The orders that report their own changes. */
  private static final List<Class<?>> NATIVE_WALKS = Arrays.<Class<?>>asList(
      SteinhausJohnsonTrotterPermutations.class,
      HeapPermutations.class,
      MultisetSwapPermutations.class,
      ReflectedPermutations.class,
      RevolvingDoorCombinations.class,
      ChaseCombinations.class,
      EadesMcKayCombinations.class,
      CoolLexCombinations.class,
      LexicographicCombinations.class,
      ColexicographicCombinations.class,
      LexicographicPermutations.class,
      MyrvoldRuskeyPermutations.class,
      CoolLexPermutations.class,
      TwoChangePermutations.class);

  /** Orders with more elements than this are left out, to keep the test fast. */
  private static final long MAX_SIZE = 100_000;

  private static final Integer[][] DOMAINS = {
      {},
      {1},
      {1, 2},
      {1, 2, 3},
      {1, 2, 3, 4},
      {1, 2, 3, 4, 5},
      {1, 2, 3, 4, 5, 6},
      {1, 2, 3, 4, 5, 6, 7},
      {1, 1},
      {1, 1, 2},
      {1, 1, 2, 3},
      {1, 1, 2, 2, 3},
      {1, 1, 1, 2, 3, 3},
      {1, 2, 2, 3, 3, 3}
  };

  /**
   * Writes every call it gets, with the values and positions it was given, as a list of
   * ints, and checks at every visit that the live state holds the changes so far.
   */
  private static class Transcript implements Visitor<Integer> {
    private static final int INITIALIZE = -1;
    private static final int INTERCHANGE = -2;
    private static final int REPLACE = -3;
    private static final int VISIT = -4;
    private static final int END = -5;
    int[] calls = new int[64];
    int length;
    Integer[] live;
    Integer[] replayed;

    private void add(int value) {
      if(length == calls.length) {
        calls = Arrays.copyOf(calls, 2 * length);
      }
      calls[length++] = value;
    }

    @Override
    public void initialize(Integer[] state) {
      live = state;
      replayed = state.clone();
      add(INITIALIZE);
      for(Integer value : state) {
        add(value);
      }
    }

    @Override
    public void interchange(int i, int j) {
      Integer value = replayed[i];
      replayed[i] = replayed[j];
      replayed[j] = value;
      add(INTERCHANGE);
      add(live[i]);
      add(i);
      add(live[j]);
      add(j);
    }

    @Override
    public void replace(int i, Integer oldValue, Integer newValue) {
      replayed[i] = newValue;
      add(REPLACE);
      add(newValue);
      add(oldValue);
      add(i);
    }

    @Override
    public void visit() {
      if(!Arrays.equals(live, replayed)) {
        throw new AssertionError("the live state " + Arrays.toString(live) + " does not match the changes " + Arrays.toString(replayed));
      }
      add(VISIT);
    }

    @Override
    public void end() {
      add(END);
    }

    /** The calls from the first difference with another transcript, or null if they match. */
    String firstDifference(Transcript other) {
      int i = Arrays.mismatch(calls, 0, length, other.calls, 0, other.length);
      if(i < 0) {
        return null;
      }
      int from = Math.max(0, i - 12);
      return "at int " + i + ": " + Arrays.toString(Arrays.copyOfRange(calls, from, Math.min(length, i + 12))) + " but "
          + Arrays.toString(Arrays.copyOfRange(other.calls, from, Math.min(other.length, i + 12)));
    }
  }

  private static List<Domain<Integer>> domains() {
    List<Domain<Integer>> domains = new ArrayList<Domain<Integer>>();
    for(Integer[] values : DOMAINS) {
      domains.add(Domain.of(values));
    }
    domains.add(Domain.of(1, 2).multiplicity(2));
    domains.add(Domain.of(1, 2, 3).multiplicity(2));
    domains.add(Domain.of(1, 2, 3).multiplicity(3));
    domains.add(Domain.of(1, 2, 3, 4).multiplicity(4));
    domains.add(Domain.of(1, 2, 3, 4, 5).multiplicity(3));
    return domains;
  }

  /** Every order that supports the length and domain, made by its order's factory. */
  private static List<AbstractIndexedCombinatoric<Integer>> orders(int k, Domain<Integer> domain) {
    List<AbstractIndexedCombinatoric<Integer>> orders = new ArrayList<AbstractIndexedCombinatoric<Integer>>();
    for(PermutationOrder order : PermutationOrder.supportedOrders(k, domain)) {
      orders.add((AbstractIndexedCombinatoric<Integer>)order.create(k, domain));
    }
    for(CombinationOrder order : CombinationOrder.supportedOrders(k, domain)) {
      orders.add((AbstractIndexedCombinatoric<Integer>)order.create(k, domain));
    }
    return orders;
  }

  /** Every range of a short list, and a sample of the ranges of a long one. */
  private static Set<long[]> ranges(long size, Random random) {
    Set<long[]> ranges = new LinkedHashSet<long[]>();
    if(size <= 24) {
      for(long from = 0; from <= size; from++) {
        for(long to = from; to <= size; to++) {
          ranges.add(new long[] {from, to});
        }
      }
      return ranges;
    }
    ranges.add(new long[] {0, size});
    ranges.add(new long[] {1, size});
    ranges.add(new long[] {0, 1});
    ranges.add(new long[] {size - 1, size});
    ranges.add(new long[] {size / 3, 2 * size / 3});
    for(int i = 0; i < 8; i++) {
      long a = (long)(random.nextDouble() * size);
      long b = (long)(random.nextDouble() * (size + 1));
      ranges.add(new long[] {Math.min(a, b), Math.max(a, b)});
    }
    return ranges;
  }

  private static Transcript reference(AbstractIndexedCombinatoric<Integer> combinatoric, long from, long to) {
    Transcript transcript = new Transcript();
    ChangeWalker.walk(combinatoric, from, to, transcript);
    return transcript;
  }

  private static Transcript forEachChange(Combinatoric<Integer> combinatoric) {
    Transcript transcript = new Transcript();
    combinatoric.forEachChange(transcript);
    return transcript;
  }

  private static void assertSameCalls(String label, Transcript expected, Transcript actual) {
    String difference = expected.firstDifference(actual);
    if(difference != null) {
      throw new AssertionError(label + " differs from the reference walk " + difference);
    }
  }

  private static void check(int k, Domain<Integer> domain, Random random) {
    for(AbstractIndexedCombinatoric<Integer> combinatoric : orders(k, domain)) {
      long size = combinatoric.longSize();
      if(size > MAX_SIZE) {
        continue;
      }
      String label = combinatoric.getClass().getSimpleName() + " k=" + k + " " + domain;
      assertSameCalls(label, reference(combinatoric, 0, size), forEachChange(combinatoric));
      for(long[] range : ranges(size, random)) {
        assertSameCalls(label + " " + range[0] + ".." + range[1], reference(combinatoric, range[0], range[1]),
            forEachChange(combinatoric.subList(range[0], range[1])));
      }
    }
  }

  @Test
  public void everyOrderMatchesTheReferenceWalk() {
    Random random = new Random(20261215L);
    for(Domain<Integer> domain : domains()) {
      for(int k = 0; k <= domain.totalSize() + 1; k++) {
        check(k, domain, random);
      }
    }
  }

  @Test
  public void largerDomainsMatchTheReferenceWalk() {
    Random random = new Random(7L);
    Integer[] values = new Integer[70];
    for(int i = 0; i < values.length; i++) {
      values[i] = i;
    }
    // more than 64 unique values takes the other path of the reflected walk.
    Domain<Integer> wide = Domain.of(values);
    for(int k = 0; k <= 2; k++) {
      check(k, wide, random);
    }
    check(2, Domain.of(values).multiplicity(2), random);
    check(8, Domain.of(1, 2, 3, 4, 5, 6, 7, 8), random);
    check(4, Domain.of(1, 2, 3, 4, 5, 6, 7, 8, 9, 10), random);
  }

  @Test
  public void theNativeOrdersHaveTheirOwnWalk() throws NoSuchMethodException {
    for(Class<?> type : NATIVE_WALKS) {
      // Chase and Eades-McKay share the walk of their base class.
      Class<?> declaring = TopDownGrayCombinations.class.isAssignableFrom(type) ? TopDownGrayCombinations.class : type;
      // throws NoSuchMethodException if the class does not declare its own walk.
      declaring.getDeclaredMethod("walk", long.class, long.class, Visitor.class);
    }
  }

  @Test
  public void theNativeWalksAreCovered() {
    Set<Class<?>> seen = new LinkedHashSet<Class<?>>();
    for(Domain<Integer> domain : domains()) {
      for(int k = 0; k <= domain.totalSize(); k++) {
        for(AbstractIndexedCombinatoric<Integer> combinatoric : orders(k, domain)) {
          seen.add(combinatoric.getClass());
        }
      }
    }
    assertTrue(seen.containsAll(NATIVE_WALKS));
  }
}
