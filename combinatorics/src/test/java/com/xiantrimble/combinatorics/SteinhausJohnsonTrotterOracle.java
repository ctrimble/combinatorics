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
import java.util.Collections;
import java.util.List;

/**
 * A brute force enumeration of Steinhaus–Johnson–Trotter order, built directly from its
 * recursive definition.
 */
final class SteinhausJohnsonTrotterOracle {
  private SteinhausJohnsonTrotterOracle() {
  }

  /**
   * Plain changes over 0 .. k - 1: for each permutation of 0 .. k - 2, the value k - 1 is
   * inserted at every position, right to left for even permutations of the list and left
   * to right for odd ones.
   */
  static List<List<Integer>> plainChanges(int k) {
    List<List<Integer>> result = new ArrayList<List<Integer>>();
    if(k == 0) {
      result.add(new ArrayList<Integer>());
      return result;
    }
    List<List<Integer>> smaller = plainChanges(k - 1);
    for(int i = 0; i < smaller.size(); i++) {
      for(int j = 0; j < k; j++) {
        int position = i % 2 == 0 ? k - 1 - j : j;
        List<Integer> permutation = new ArrayList<Integer>(smaller.get(i));
        permutation.add(position, k - 1);
        result.add(permutation);
      }
    }
    return result;
  }

  /**
   * The t element subsets of 0 .. s + t - 1 in Eades–McKay order, as strings over the
   * values from the largest down: E(s, t) = 0 E(s - 1, t), 10 E(s - 1, t - 1) reversed,
   * 11 E(s, t - 2).
   */
  static List<String> eadesMcKay(int s, int t) {
    List<String> result = new ArrayList<String>();
    if(s == 0 || t == 0) {
      result.add("1".repeat(t) + "0".repeat(s));
      return result;
    }
    for(String rest : eadesMcKay(s - 1, t)) {
      result.add("0" + rest);
    }
    List<String> reversed = eadesMcKay(s - 1, t - 1);
    Collections.reverse(reversed);
    for(String rest : reversed) {
      result.add("10" + rest);
    }
    if(t >= 2) {
      for(String rest : eadesMcKay(s, t - 2)) {
        result.add("11" + rest);
      }
    }
    return result;
  }

  /**
   * The permutations of length k of a domain without like elements: grouped by their set
   * of values in Eades–McKay order, with the relative order of the values in plain changes
   * order, reversed in every second group.
   */
  static List<List<Integer>> order(Domain<Integer> domain, int k) {
    List<Integer> values = domain.uniqueElements();
    int n = values.size();
    List<List<Integer>> result = new ArrayList<List<Integer>>();
    if(k > n) {
      return result;
    }
    List<List<Integer>> patterns = plainChanges(k);
    List<List<Integer>> reversed = new ArrayList<List<Integer>>(patterns);
    Collections.reverse(reversed);
    List<String> sets = eadesMcKay(n - k, k);
    for(int r = 0; r < sets.size(); r++) {
      String bits = sets.get(r);
      List<Integer> set = new ArrayList<Integer>();
      for(int i = bits.length() - 1; i >= 0; i--) {
        if(bits.charAt(i) == '1') {
          set.add(values.get(n - 1 - i));
        }
      }
      for(List<Integer> pattern : r % 2 == 0 ? patterns : reversed) {
        List<Integer> permutation = new ArrayList<Integer>();
        for(int index : pattern) {
          permutation.add(set.get(index));
        }
        result.add(permutation);
      }
    }
    return result;
  }
}
