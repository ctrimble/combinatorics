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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.Test;

/**
 * Checks that generators list the elements of every order, and report each change with
 * the events that {@link OrderedCombinatoricGenerator} describes.
 */
public class CombinatoricGeneratorTest {

  private static final Integer[][] DOMAINS = {
      {},
      {1},
      {1, 2, 3},
      {1, 2, 3, 4, 5},
      {1, 1, 2, 3},
      {1, 1, 2, 2, 3},
      {1, 1, 1, 2, 3, 3}
  };

  /** Rebuilds each element from the events and records how many events each step took. */
  private static class Recorder extends AbstractCombinatoricHandler<Integer> {
    final List<List<Integer>> elements = new ArrayList<List<Integer>>();
    final List<String> steps = new ArrayList<String>();
    Integer[] replayed;
    Integer[] live;
    int starts;
    int ends;
    int inits;
    int swaps;
    int replaces;
    StringBuilder step = new StringBuilder();

    @Override
    public void start() {
      starts++;
    }

    @Override
    public void end() {
      ends++;
    }

    @Override
    public void init(Integer[] state) {
      inits++;
      live = state;
      replayed = Arrays.copyOf(state, state.length);
      step.append('i');
    }

    @Override
    public void swap(Integer newA, int ai, Integer newB, int bi) {
      swaps++;
      assertTrue("a swap moves two different positions", ai != bi);
      assertEquals("newA was at bi before the swap", replayed[bi], newA);
      assertEquals("newB was at ai before the swap", replayed[ai], newB);
      replayed[ai] = newA;
      replayed[bi] = newB;
      step.append('s');
    }

    @Override
    public void replace(Integer newValue, Integer oldValue, int i) {
      replaces++;
      assertEquals("oldValue is the value that was replaced", replayed[i], oldValue);
      assertFalse("a replace changes the value", newValue.equals(oldValue));
      replayed[i] = newValue;
      step.append('r');
    }

    @Override
    public void evaluate() {
      assertEquals("the live state matches the events", Arrays.asList(replayed), Arrays.asList(live));
      elements.add(Arrays.asList(Arrays.copyOf(replayed, replayed.length)));
      steps.add(step.toString());
      step.setLength(0);
    }
  }

  private static Recorder run(CombinatoricGenerator<Integer> generator) {
    Recorder recorder = new Recorder();
    generator.setHandler(recorder);
    generator.execute();
    assertEquals(1, recorder.starts);
    assertEquals(1, recorder.ends);
    return recorder;
  }

  private static List<List<Integer>> list(Iterable<Integer[]> elements) {
    List<List<Integer>> list = new ArrayList<List<Integer>>();
    for(Integer[] element : elements) {
      list.add(Arrays.asList(element));
    }
    return list;
  }

  /** Every combinatoric that the factory can make for the domain and k, by order name. */
  private static List<Combinatoric<Integer>> allOrders(Domain<Integer> domain, int k) {
    List<Combinatoric<Integer>> combinatorics = new ArrayList<Combinatoric<Integer>>();
    for(CombinationOrder order : CombinationOrder.values()) {
      try {
        combinatorics.add(CombinatoricFactory.createCombinations(order, k, domain));
      }
      catch (UnsupportedOperationException e) {
        // this order does not support the domain.
      }
    }
    for(PermutationOrder order : PermutationOrder.values()) {
      try {
        combinatorics.add(CombinatoricFactory.createPermutations(order, k, domain));
      }
      catch (UnsupportedOperationException e) {
        // this order does not support the domain.
      }
    }
    return combinatorics;
  }

  private static List<Domain<Integer>> domains() {
    List<Domain<Integer>> domains = new ArrayList<Domain<Integer>>();
    for(Integer[] values : DOMAINS) {
      domains.add(Domain.of(values));
    }
    domains.add(Domain.of(1, 2, 3).withMultiplicity(3));
    domains.add(Domain.of(1, 2, 3).withMultiplicity(2));
    return domains;
  }

  @Test
  public void generatorsListEveryOrder() {
    int checked = 0;
    for(Domain<Integer> domain : domains()) {
      for(int k = 0; k <= domain.totalSize() + 1; k++) {
        for(Combinatoric<Integer> combinatoric : allOrders(domain, k)) {
          String label = combinatoric.getClass().getSimpleName() + " k=" + k + " " + domain;
          Recorder recorder = run(CombinatoricFactory.createGenerator(combinatoric));
          assertEquals(label, list(combinatoric), recorder.elements);
          assertEquals(label, combinatoric.isEmpty() ? 0 : 1, recorder.inits);
          for(int i = 1; i < recorder.steps.size(); i++) {
            String step = recorder.steps.get(i);
            assertTrue(label + " step " + i + " is one swap or only replaces: " + step, step.equals("s") || step.matches("r+"));
          }
          checked++;
        }
      }
    }
    assertTrue(checked > 100);
  }

  @Test
  public void walkingAnyCombinatoricMatchesTheIndexedWalk() {
    // a sub list is not an indexed combinatoric, so the generator walks its iterator.
    for(Domain<Integer> domain : domains()) {
      for(int k = 0; k <= domain.totalSize(); k++) {
        for(Combinatoric<Integer> combinatoric : allOrders(domain, k)) {
          long size = combinatoric.longSize();
          Combinatoric<Integer> middle = combinatoric.subList(size / 3, size - size / 3);
          Recorder viaIterator = run(new OrderedCombinatoricGenerator<Integer>(middle));
          Recorder viaStates = run(new OrderedCombinatoricGenerator<Integer>(combinatoric).range(size / 3, size - size / 3));
          assertEquals(list(middle), viaIterator.elements);
          assertEquals(viaStates.elements, viaIterator.elements);
          assertEquals(viaStates.steps, viaIterator.steps);
        }
      }
    }
  }

  @Test
  public void defaultGeneratorOrdersAreLexicographic() {
    Recorder permutations = run(CombinatoricFactory.createPermutationsGenerator(3, 1, 2, 3));
    assertEquals(
        Arrays.asList(
            Arrays.asList(1, 2, 3), Arrays.asList(1, 3, 2), Arrays.asList(2, 1, 3),
            Arrays.asList(2, 3, 1), Arrays.asList(3, 1, 2), Arrays.asList(3, 2, 1)),
        permutations.elements);
    assertEquals(list(new LexicographicPermutations<Integer>(3, Domain.of(1, 1, 2, 3))),
        run(CombinatoricFactory.createPermutationsGenerator(3, Domain.of(1, 1, 2, 3))).elements);
    assertEquals(list(new Combinations<Integer>(3, Domain.of(1, 1, 2, 3, 4))),
        run(CombinatoricFactory.createCombinationsGenerator(3, 1, 1, 2, 3, 4)).elements);
    assertEquals(list(new Combinations<Integer>(2, Domain.of(1, 2, 3))),
        run(CombinatoricFactory.createCombinationsGenerator(2, Domain.of(1, 2, 3))).elements);
  }

  @Test
  public void steinhausJohnsonTrotterSwapsAdjacentPositions() {
    final List<Integer> distances = new ArrayList<Integer>();
    CombinatoricGenerator<Integer> generator = CombinatoricFactory.createPermutationsGenerator(PermutationOrder.STEINHAUS_JOHNSON_TROTTER, 5, 1, 2, 3, 4, 5);
    generator.setHandler(new AbstractCombinatoricHandler<Integer>() {
      @Override
      public void init(Integer[] state) {
      }

      @Override
      public void swap(Integer newA, int ai, Integer newB, int bi) {
        distances.add(Math.abs(ai - bi));
      }

      @Override
      public void replace(Integer newValue, Integer oldValue, int i) {
        fail("plain changes only swap");
      }

      @Override
      public void evaluate() {
      }
    });
    generator.execute();
    assertEquals(119, distances.size());
    for(int distance : distances) {
      assertEquals(1, distance);
    }
  }

  @Test
  public void permutationGrayCodesReportOneEventPerElement() {
    Domain<Integer> set = Domain.of(1, 2, 3, 4, 5);
    assertOneEventPerStep(CombinatoricFactory.createPermutationsGenerator(PermutationOrder.STEINHAUS_JOHNSON_TROTTER, 3, set));
    assertOneEventPerStep(CombinatoricFactory.createPermutationsGenerator(PermutationOrder.REFLECTED, 4, set));
    assertOneEventPerStep(CombinatoricFactory.createPermutationsGenerator(PermutationOrder.REFLECTED, 3, Domain.of(1, 2).withMultiplicity(3)));
  }

  private static void assertOneEventPerStep(CombinatoricGenerator<Integer> generator) {
    Recorder recorder = run(generator);
    assertEquals(generator.longSize(), recorder.elements.size());
    for(int i = 1; i < recorder.steps.size(); i++) {
      assertEquals(1, recorder.steps.get(i).length());
    }
  }

  @Test
  public void rangeListsTheRanksInRange() {
    Combinatoric<Integer> permutations = CombinatoricFactory.createPermutations(PermutationOrder.STEINHAUS_JOHNSON_TROTTER, 4, 1, 2, 3, 4, 5);
    CombinatoricGenerator<Integer> generator = CombinatoricFactory.createGenerator(permutations);
    assertEquals(120, generator.longSize());
    assertSame(generator, generator.range(17, 61));
    assertEquals(44, generator.longSize());
    assertEquals(44, generator.size());
    assertEquals(list(permutations.subList(17L, 61L)), run(generator).elements);

    // ranks are those of the whole collection, so a later range replaces the earlier one.
    generator.range(100, 120);
    assertEquals(list(permutations.subList(100L, 120L)), run(generator).elements);

    Recorder empty = run(generator.range(5, 5));
    assertEquals(0, empty.inits);
    assertTrue(empty.elements.isEmpty());

    Recorder combinations = run(CombinatoricFactory.createCombinationsGenerator(2, 1, 2, 3, 4).range(2, 5));
    assertEquals(list(new Combinations<Integer>(2, Domain.of(1, 2, 3, 4)).subList(2L, 5L)), combinations.elements);
  }

  @Test
  public void rangeRejectsOutOfBounds() {
    CombinatoricGenerator<Integer> generator = CombinatoricFactory.createCombinationsGenerator(2, 1, 2, 3);
    long[][] bad = {{-1, 2}, {0, 4}, {2, 1}};
    for(long[] range : bad) {
      try {
        generator.range(range[0], range[1]);
        fail("expected IndexOutOfBoundsException for " + Arrays.toString(range));
      }
      catch (IndexOutOfBoundsException e) {
        // expected.
      }
    }
    assertEquals(3, generator.longSize());
  }

  @Test
  public void emptyCollectionsOnlyStartAndEnd() {
    Recorder recorder = run(CombinatoricFactory.createPermutationsGenerator(4, 1, 2, 3));
    assertEquals(0, recorder.inits);
    assertTrue(recorder.elements.isEmpty());
  }

  @Test
  public void theEmptyElementIsReportedOnce() {
    Recorder recorder = run(CombinatoricFactory.createCombinationsGenerator(0, 1, 2, 3));
    assertEquals(1, recorder.inits);
    assertEquals(Arrays.asList(Arrays.<Integer>asList()), recorder.elements);
  }

  @Test(expected = IllegalStateException.class)
  public void executeNeedsAHandler() {
    CombinatoricFactory.createPermutationsGenerator(2, 1, 2).execute();
  }

  @Test
  public void endIsCalledWhenTheHandlerThrows() {
    final int[] ends = {0};
    CombinatoricGenerator<Integer> generator = CombinatoricFactory.createPermutationsGenerator(2, 1, 2, 3);
    generator.setHandler(new AbstractCombinatoricHandler<Integer>() {
      @Override
      public void init(Integer[] state) {
      }

      @Override
      public void swap(Integer newA, int ai, Integer newB, int bi) {
        throw new IllegalArgumentException("stop");
      }

      @Override
      public void replace(Integer newValue, Integer oldValue, int i) {
        throw new IllegalArgumentException("stop");
      }

      @Override
      public void evaluate() {
      }

      @Override
      public void end() {
        ends[0]++;
      }
    });
    try {
      generator.execute();
      fail("expected the handler's exception");
    }
    catch (IllegalArgumentException e) {
      assertEquals(1, ends[0]);
    }
  }
}
