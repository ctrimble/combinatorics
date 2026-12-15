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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class LexicographicCombinationsForEachChangeTest extends AbstractCombinationIteratorTest {

  @Override
  public List<List<Integer>> createCombinations(List<Integer> elements, int k) {
    Combinatoric<Integer> combinations = Domain.of((Integer[])elements.toArray(new Integer[elements.size()])).choose(k);
    final List<List<Integer>> result = new ArrayList<List<Integer>>();
    final Integer[] state = new Integer[k];
    combinations.forEachChange(new Visitor<Integer>() {
      @Override
      public void visit() {
        result.add(Arrays.asList(Arrays.copyOf(state, state.length)));
      }

      @Override
      public void initialize(Integer[] newState) {
        for(int i = 0; i < newState.length; i++) {
          state[i] = newState[i];
        }
      }

      @Override
      public void interchange(int i, int j) {
        Integer value = state[i];
        state[i] = state[j];
        state[j] = value;
      }

      @Override
      public void replace(int i, Integer oldValue, Integer newValue) {
        state[i] = newValue;
      }
    });

    return result;
  }

  @Override
  public List<List<Integer>> createCombinations(List<Integer> elements, int k,
      long fromIndex, long toIndex) {
    Combinatoric<Integer> combinations = Domain.of((Integer[])elements.toArray(new Integer[elements.size()])).choose(k).subList(fromIndex, toIndex);
    final List<List<Integer>> result = new ArrayList<List<Integer>>();
    final Integer[] state = new Integer[k];
    combinations.forEachChange(new Visitor<Integer>() {
      @Override
      public void visit() {
        result.add(Arrays.asList(Arrays.copyOf(state, state.length)));
      }

      @Override
      public void initialize(Integer[] newState) {
        for(int i = 0; i < newState.length; i++) {
          state[i] = newState[i];
        }
      }

      @Override
      public void interchange(int i, int j) {
        Integer value = state[i];
        state[i] = state[j];
        state[j] = value;
      }

      @Override
      public void replace(int i, Integer oldValue, Integer newValue) {
        state[i] = newValue;
      }
    });

    return result;
  }

}
