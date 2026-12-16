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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * Checks that {@link Combinatoric#forEachChange(Visitor)} visits the elements of every order,
 * and reports each change with the calls that {@link ChangeWalker} describes.
 */
public class ForEachChangeTest {

  private static final Integer[][] DOMAINS = {
      {},
      {1},
      {1, 2, 3},
      {1, 2, 3, 4, 5},
      {1, 1, 2, 3},
      {1, 1, 2, 2, 3},
      {1, 1, 1, 2, 3, 3}
  };

  /** Rebuilds each element from the changes and records how many changes each step took. */
  private static class Recorder implements Visitor<Integer> {
    final List<List<Integer>> elements = new ArrayList<List<Integer>>();
    final List<String> steps = new ArrayList<String>();
    Integer[] replayed;
    Integer[] live;
    int ends;
    int initializes;
    int interchanges;
    int replaces;
    StringBuilder step = new StringBuilder();

    @Override
    public void end() {
      ends++;
    }

    @Override
    public void initialize(Integer[] state) {
      initializes++;
      live = state;
      replayed = Arrays.copyOf(state, state.length);
      step.append('i');
    }

    @Override
    public void interchange(int i, int j) {
      interchanges++;
      assertTrue(i < j, "an interchange names the smaller position first");
      assertEquals(replayed[j], live[i], "the value now at i was at j before the interchange");
      assertEquals(replayed[i], live[j], "the value now at j was at i before the interchange");
      Integer value = replayed[i];
      replayed[i] = replayed[j];
      replayed[j] = value;
      step.append('x');
    }

    @Override
    public void replace(int i, Integer oldValue, Integer newValue) {
      replaces++;
      assertEquals(replayed[i], oldValue, "oldValue is the value that was replaced");
      assertFalse(newValue.equals(oldValue), "a replace changes the value");
      assertEquals(newValue, live[i], "the state holds the new value");
      replayed[i] = newValue;
      step.append('r');
    }

    @Override
    public void visit() {
      assertEquals(Arrays.asList(replayed), Arrays.asList(live), "the live state matches the changes");
      elements.add(Arrays.asList(Arrays.copyOf(replayed, replayed.length)));
      steps.add(step.toString());
      step.setLength(0);
    }
  }

  private static Recorder run(Combinatoric<Integer> combinatoric) {
    Recorder recorder = new Recorder();
    combinatoric.forEachChange(recorder);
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
        combinatorics.add(domain.choose(k).order(order));
      }
      catch (IllegalArgumentException e) {
        // this order does not support the domain.
      }
    }
    for(PermutationOrder order : PermutationOrder.values()) {
      try {
        combinatorics.add(domain.arrange(k).order(order));
      }
      catch (IllegalArgumentException e) {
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
    domains.add(Domain.of(1, 2, 3).multiplicity(3));
    domains.add(Domain.of(1, 2, 3).multiplicity(2));
    return domains;
  }

  @Test
  public void visitsEveryOrder() {
    int checked = 0;
    for(Domain<Integer> domain : domains()) {
      for(int k = 0; k <= domain.totalSize() + 1; k++) {
        for(Combinatoric<Integer> combinatoric : allOrders(domain, k)) {
          String label = combinatoric.getClass().getSimpleName() + " k=" + k + " " + domain;
          Recorder recorder = run(combinatoric);
          assertEquals(list(combinatoric), recorder.elements, label);
          assertEquals(combinatoric.isEmpty() ? 0 : 1, recorder.initializes, label);
          for(int i = 1; i < recorder.steps.size(); i++) {
            String step = recorder.steps.get(i);
            assertTrue(step.equals("x") || step.matches("r+"), label + " step " + i + " is one interchange or only replaces: " + step);
          }
          checked++;
        }
      }
    }
    assertTrue(checked > 100);
  }

  @Test
  public void walkingAnyCombinatoricMatchesTheIndexedWalk() {
    // combinatorics that are not indexed are walked with their iterator.
    for(Domain<Integer> domain : domains()) {
      for(int k = 0; k <= domain.totalSize(); k++) {
        for(Combinatoric<Integer> combinatoric : allOrders(domain, k)) {
          long size = combinatoric.longSize();
          Combinatoric<Integer> middle = combinatoric.subList(size / 3, size - size / 3);
          Recorder viaIterator = new Recorder();
          ChangeWalker.walk(middle.iterator(), viaIterator);
          assertEquals(1, viaIterator.ends);
          Recorder viaStates = run(middle);
          assertEquals(list(middle), viaIterator.elements);
          assertEquals(viaStates.elements, viaIterator.elements);
          assertEquals(viaStates.steps, viaIterator.steps);
        }
      }
    }
  }

  @Test
  public void defaultOrdersAreLexicographic() {
    Recorder permutations = run(Domain.of(1, 2, 3).arrange(3));
    assertEquals(
        Arrays.asList(
            Arrays.asList(1, 2, 3), Arrays.asList(1, 3, 2), Arrays.asList(2, 1, 3),
            Arrays.asList(2, 3, 1), Arrays.asList(3, 1, 2), Arrays.asList(3, 2, 1)),
        permutations.elements);
    assertEquals(list(new LexicographicPermutations<Integer>(3, Domain.of(1, 1, 2, 3))),
        run(Domain.of(1, 1, 2, 3).arrange(3)).elements);
    assertEquals(list(new LexicographicCombinations<Integer>(3, Domain.of(1, 1, 2, 3, 4))),
        run(Domain.of(1, 1, 2, 3, 4).choose(3)).elements);
    assertEquals(list(new LexicographicCombinations<Integer>(2, Domain.of(1, 2, 3))),
        run(Domain.of(1, 2, 3).choose(2)).elements);
  }

  @Test
  public void steinhausJohnsonTrotterInterchangesAdjacentPositions() {
    final List<Integer> distances = new ArrayList<Integer>();
    Domain.of(1, 2, 3, 4, 5).arrange(5).order(PermutationOrder.STEINHAUS_JOHNSON_TROTTER).forEachChange(new Visitor<Integer>() {
      @Override
      public void initialize(Integer[] state) {
      }

      @Override
      public void interchange(int i, int j) {
        distances.add(Math.abs(i - j));
      }

      @Override
      public void replace(int i, Integer oldValue, Integer newValue) {
        fail("plain changes only interchange");
      }

      @Override
      public void visit() {
      }
    });
    assertEquals(119, distances.size());
    for(int distance : distances) {
      assertEquals(1, distance);
    }
  }

  @Test
  public void permutationGrayCodesReportOneChangePerElement() {
    Domain<Integer> set = Domain.of(1, 2, 3, 4, 5);
    assertOneChangePerStep(set.arrange(3).order(PermutationOrder.STEINHAUS_JOHNSON_TROTTER));
    assertOneChangePerStep(set.arrange(4).order(PermutationOrder.REFLECTED));
    assertOneChangePerStep(Domain.of(1, 2).multiplicity(3).arrange(3).order(PermutationOrder.REFLECTED));
  }

  private static void assertOneChangePerStep(Combinatoric<Integer> combinatoric) {
    Recorder recorder = run(combinatoric);
    assertEquals(combinatoric.longSize(), recorder.elements.size());
    for(int i = 1; i < recorder.steps.size(); i++) {
      assertEquals(1, recorder.steps.get(i).length());
    }
  }

  @Test
  public void subListsVisitTheRanksInRange() {
    Combinatoric<Integer> permutations = Domain.of(1, 2, 3, 4, 5).arrange(4).order(PermutationOrder.STEINHAUS_JOHNSON_TROTTER);
    assertEquals(list(permutations.subList(17L, 61L)), run(permutations.subList(17L, 61L)).elements);
    assertEquals(list(permutations.subList(100L, 120L)), run(permutations.subList(100L, 120L)).elements);

    // a sub list of a sub list keeps the ranks of the whole collection.
    assertEquals(list(permutations.subList(30L, 40L)), run(permutations.subList(20L, 60L).subList(10L, 20L)).elements);

    Recorder empty = run(permutations.subList(5L, 5L));
    assertEquals(0, empty.initializes);
    assertTrue(empty.elements.isEmpty());

    Recorder combinations = run(Domain.of(1, 2, 3, 4).choose(2).subList(2L, 5L));
    assertEquals(list(new LexicographicCombinations<Integer>(2, Domain.of(1, 2, 3, 4)).subList(2L, 5L)), combinations.elements);
  }

  @Test
  public void emptyCollectionsOnlyEnd() {
    Recorder recorder = run(Domain.of(1, 2, 3).arrange(4));
    assertEquals(0, recorder.initializes);
    assertTrue(recorder.elements.isEmpty());
  }

  @Test
  public void theEmptyElementIsVisitedOnce() {
    Recorder recorder = run(Domain.of(1, 2, 3).choose(0));
    assertEquals(1, recorder.initializes);
    assertEquals(Arrays.asList(Arrays.<Integer>asList()), recorder.elements);
  }

  @Test
  public void forEachChangeNeedsAVisitor() {
    assertThrows(NullPointerException.class, () -> Domain.of(1, 2).arrange(2).forEachChange(null));
  }

  @Test
  public void endDefaultsToDoingNothing() {
    final List<String> calls = new ArrayList<String>();
    Domain.of(1, 2).choose(1).forEachChange(new Visitor<Integer>() {
      @Override
      public void initialize(Integer[] state) {
        calls.add("initialize");
      }

      @Override
      public void interchange(int i, int j) {
        calls.add("interchange");
      }

      @Override
      public void replace(int i, Integer oldValue, Integer newValue) {
        calls.add("replace");
      }

      @Override
      public void visit() {
        calls.add("visit");
      }
    });
    assertEquals(Arrays.asList("initialize", "visit", "replace", "visit"), calls);
  }

  @Test
  public void endIsCalledWhenTheVisitorThrows() {
    final int[] ends = {0};
    Visitor<Integer> visitor = new Visitor<Integer>() {
      @Override
      public void initialize(Integer[] state) {
      }

      @Override
      public void interchange(int i, int j) {
        throw new IllegalArgumentException("stop");
      }

      @Override
      public void replace(int i, Integer oldValue, Integer newValue) {
        throw new IllegalArgumentException("stop");
      }

      @Override
      public void visit() {
      }

      @Override
      public void end() {
        ends[0]++;
      }
    };
    try {
      Domain.of(1, 2, 3).arrange(2).forEachChange(visitor);
      fail("expected the visitor's exception");
    }
    catch (IllegalArgumentException e) {
      assertEquals(1, ends[0]);
    }
    try {
      ChangeWalker.walk(Domain.of(1, 2, 3).arrange(2).iterator(), visitor);
      fail("expected the visitor's exception");
    }
    catch (IllegalArgumentException e) {
      assertEquals(2, ends[0]);
    }
  }

  @Test
  public void aVisitorOfASuperTypeCanVisit() {
    final List<Object> visited = new ArrayList<Object>();
    Visitor<Object> visitor = new Visitor<Object>() {
      private Object[] state;

      @Override
      public void initialize(Object[] state) {
        this.state = state;
      }

      @Override
      public void interchange(int i, int j) {
      }

      @Override
      public void replace(int i, Object oldValue, Object newValue) {
      }

      @Override
      public void visit() {
        visited.add(Arrays.asList(state.clone()));
      }
    };
    Domain.of(1, 2, 3).choose(2).forEachChange(visitor);
    assertEquals(list(Domain.of(1, 2, 3).choose(2)), visited);
  }

  @Test
  public void visitorOfPassesEachElementInOrder() {
    for(Combinatoric<Integer> combinatoric : Arrays.<Combinatoric<Integer>>asList(
        Domain.of(1, 2, 3, 4).choose(2),
        Domain.of(1, 2, 3).arrange(3).order(PermutationOrder.HEAP),
        Domain.of(1, 1, 2, 3).arrange(4).order(PermutationOrder.MULTISET_SWAP),
        Domain.of(1, 2, 3, 4, 5).choose(3).order(CombinationOrder.REVOLVING_DOOR).subList(2, 7))) {
      final List<List<Integer>> visited = new ArrayList<List<Integer>>();
      combinatoric.forEachChange(Visitor.of(state -> visited.add(Arrays.asList(state.clone()))));
      assertEquals(list(combinatoric), visited, combinatoric.toString());
    }
  }

  @Test
  public void visitorOfAcceptsAnActionOnASuperType() {
    final List<Object> visited = new ArrayList<Object>();
    Visitor<Integer> visitor = Visitor.of((Object[] state) -> visited.add(Arrays.asList(state.clone())));
    Domain.of(1, 2, 3).choose(2).forEachChange(visitor);
    assertEquals(list(Domain.of(1, 2, 3).choose(2)), visited);
  }

  @Test
  public void visitorOfRejectsANullAction() {
    assertThrows(NullPointerException.class, () -> Visitor.of(null));
  }
}
