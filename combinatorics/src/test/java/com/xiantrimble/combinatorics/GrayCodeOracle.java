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
  static <T> List<List<T>> revolvingDoor(Domain<T> domain, int k) {
    List<T> values = domain.distinct();
    int[] m = domain.multiplicities();
    List<List<T>> result = new ArrayList<List<T>>();
    for(int[] copies : revolvingDoor(m, m.length, k)) {
      List<T> combination = new ArrayList<T>();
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
  static <T> List<List<T>> reflected(Domain<T> domain, int k) {
    List<T> values = domain.distinct();
    List<List<T>> result = new ArrayList<List<T>>();
    for(List<Integer> indices : reflected(domain.multiplicities(), k)) {
      List<T> permutation = new ArrayList<T>();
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

  /**
   * The permutations of every element of the domain in swap order: peel the first unique
   * value, list the permutations of the other elements in swap order, and for each of them
   * list the Eades-McKay bit strings that place the peeled value, in reverse for every
   * second permutation of the other elements.
   */
  static <T> List<List<T>> swap(Domain<T> domain) {
    List<T> values = domain.distinct();
    int[] m = domain.multiplicities();
    List<List<T>> result = new ArrayList<List<T>>();
    if(m.length == 0) {
      // the empty domain has one permutation, the empty one.
      result.add(new ArrayList<T>());
      return result;
    }
    for(List<Integer> indices : swap(m, 0)) {
      List<T> permutation = new ArrayList<T>();
      for(int index : indices) {
        permutation.add(values.get(index));
      }
      result.add(permutation);
    }
    return result;
  }

  private static List<List<Integer>> swap(int[] m, int first) {
    List<List<Integer>> result = new ArrayList<List<Integer>>();
    if(first == m.length - 1) {
      result.add(new ArrayList<Integer>(Collections.nCopies(m[first], first)));
      return result;
    }
    int others = 0;
    for(int v = first + 1; v < m.length; v++) {
      others += m[v];
    }
    List<String> bitStrings = eadesMcKay(m[first], others);
    int group = 0;
    for(List<Integer> rest : swap(m, first + 1)) {
      List<String> inner = new ArrayList<String>(bitStrings);
      if(group++ % 2 == 1) {
        Collections.reverse(inner);
      }
      for(String bits : inner) {
        List<Integer> permutation = new ArrayList<Integer>();
        int next = 0;
        for(char bit : bits.toCharArray()) {
          permutation.add(bit == '0' ? first : rest.get(next++));
        }
        result.add(permutation);
      }
    }
    return result;
  }

  /**
   * The bit strings with s 0s and t 1s in the homogeneous order of Eades and McKay:
   * 0E(s-1, t), then 10E(s-1, t-1) in reverse, then 11E(s, t-2).
   */
  static List<String> eadesMcKay(int s, int t) {
    List<String> result = new ArrayList<String>();
    if(s == 0 || t == 0) {
      result.add(String.join("", Collections.nCopies(s, "0")) + String.join("", Collections.nCopies(t, "1")));
      return result;
    }
    for(String bits : eadesMcKay(s - 1, t)) {
      result.add("0" + bits);
    }
    List<String> middle = eadesMcKay(s - 1, t - 1);
    Collections.reverse(middle);
    for(String bits : middle) {
      result.add("10" + bits);
    }
    if(t >= 2) {
      for(String bits : eadesMcKay(s, t - 2)) {
        result.add("11" + bits);
      }
    }
    return result;
  }
}
