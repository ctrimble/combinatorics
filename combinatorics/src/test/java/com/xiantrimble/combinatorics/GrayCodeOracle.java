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
 * Brute force enumerations of the Gray code orders, built directly from their recursive
 * definitions.
 */
final class GrayCodeOracle {
  private GrayCodeOracle() {
  }

  /**
   * The combinations of length k in revolving door order: the combinations over the first
   * v unique values with sum s are grouped by the number of copies t of value v - 1, in
   * increasing order, and a group is reversed when t is odd.
   */
  static List<List<Integer>> revolvingDoor(Domain<Integer> domain, int k) {
    List<Integer> values = domain.uniqueElements();
    int[] m = domain.toMultiplicity();
    List<List<Integer>> result = new ArrayList<List<Integer>>();
    for(int[] copies : revolvingDoor(m, m.length, k)) {
      List<Integer> combination = new ArrayList<Integer>();
      for(int v = 0; v < m.length; v++) {
        for(int c = 0; c < copies[v]; c++) {
          combination.add(values.get(v));
        }
      }
      result.add(combination);
    }
    return result;
  }

  private static List<int[]> revolvingDoor(int[] m, int v, int s) {
    List<int[]> result = new ArrayList<int[]>();
    if(v == 0) {
      if(s == 0) {
        result.add(new int[m.length]);
      }
      return result;
    }
    for(int t = 0; t <= m[v - 1] && t <= s; t++) {
      List<int[]> group = revolvingDoor(m, v - 1, s - t);
      if(t % 2 == 1) {
        Collections.reverse(group);
      }
      for(int[] copies : group) {
        copies[v - 1] = t;
        result.add(copies);
      }
    }
    return result;
  }

  /**
   * The permutations of length k in reflected order: permutations are grouped by their
   * first element in domain order, and the rest of the permutations in every odd group
   * are listed in reverse.
   */
  static List<List<Integer>> reflected(Domain<Integer> domain, int k) {
    List<Integer> values = domain.uniqueElements();
    List<List<Integer>> result = new ArrayList<List<Integer>>();
    for(List<Integer> indices : reflected(domain.toMultiplicity(), k)) {
      List<Integer> permutation = new ArrayList<Integer>();
      for(int index : indices) {
        permutation.add(values.get(index));
      }
      result.add(permutation);
    }
    return result;
  }

  private static List<List<Integer>> reflected(int[] available, int length) {
    List<List<Integer>> result = new ArrayList<List<Integer>>();
    if(length == 0) {
      result.add(new ArrayList<Integer>());
      return result;
    }
    int group = 0;
    for(int v = 0; v < available.length; v++) {
      if(available[v] == 0) {
        continue;
      }
      available[v]--;
      List<List<Integer>> suffixes = reflected(available, length - 1);
      available[v]++;
      if(group++ % 2 == 1) {
        Collections.reverse(suffixes);
      }
      for(List<Integer> suffix : suffixes) {
        suffix.add(0, v);
        result.add(suffix);
      }
    }
    return result;
  }
}
