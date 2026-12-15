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

import java.util.Arrays;
import java.util.Iterator;
import java.util.Objects;

/**
 * Walks the elements of a combinatoric collection in its order and reports the change
 * between each element and the one before it to a {@link Visitor}.  It lists exactly the
 * elements of the collection, in the same order, so any {@link CombinationOrder} or
 * {@link PermutationOrder} can drive it.
 *
 * <p>
 * The first element is reported with {@link Visitor#initialize(Object[])}.  Each later
 * element is reported with one {@link Visitor#interchange(Object, int, Object, int)} when it
 * differs from the element before it by exchanging the values in two positions, and
 * otherwise with one {@link Visitor#replace(Object, Object, int)} for each position whose
 * value changed.  Values compare with {@link Object#equals(Object)}, so moving one of several
 * like elements is not reported as a change.  A permutation Gray code therefore produces a
 * single change per element: for example, an adjacent interchange for each
 * {@link PermutationOrder#STEINHAUS_JOHNSON_TROTTER} permutation of the whole domain.
 * Combinations list their values in domain order, so exchanging one value for another in a
 * combination Gray code can shift the values between them, which is reported as one replace
 * for each position that changed.
 */
final class ChangeWalker {
  private ChangeWalker() {
  }

  /**
   * Walks the ranks {@code fromIndex}, inclusive, to {@code toIndex}, exclusive, of an indexed
   * combinatoric with its successor function, so no element arrays are created and changes
   * are found by comparing value indices.
   */
  static <T> void walk(AbstractIndexedCombinatoric<T> indexed, long fromIndex, long toIndex, Visitor<? super T> visitor) {
    Objects.requireNonNull(visitor, "visitor");
    try {
      if(fromIndex == toIndex) {
        return;
      }
      final T[] values = indexed.values;
      int[] current = new int[indexed.getK()];
      int[] scratch = indexed.newScratch();
      indexed.unrank(fromIndex, current);
      int[] previous = current.clone();
      int[] changed = new int[current.length];

      T[] state = indexed.toElement(current);
      visitor.initialize(state);
      visitor.visit();

      for(long index = fromIndex + 1; index < toIndex; index++) {
        indexed.successor(current, scratch);
        int count = 0;
        for(int i = 0; i < current.length; i++) {
          if(current[i] != previous[i]) {
            changed[count++] = i;
          }
        }
        if(count == 2 && previous[changed[0]] == current[changed[1]] && previous[changed[1]] == current[changed[0]]) {
          int a = changed[0];
          int b = changed[1];
          previous[a] = current[a];
          previous[b] = current[b];
          state[a] = values[current[a]];
          state[b] = values[current[b]];
          visitor.interchange(state[a], a, state[b], b);
        }
        else {
          for(int c = 0; c < count; c++) {
            int i = changed[c];
            previous[i] = current[i];
            T oldValue = state[i];
            state[i] = values[current[i]];
            visitor.replace(state[i], oldValue, i);
          }
        }
        visitor.visit();
      }
    }
    finally {
      visitor.end();
    }
  }

  /**
   * Walks the elements of any combinatoric with its iterator, finding changes by comparing
   * values with {@link Object#equals(Object)}.
   */
  static <T> void walk(Iterator<T[]> elements, Visitor<? super T> visitor) {
    Objects.requireNonNull(visitor, "visitor");
    try {
      if(!elements.hasNext()) {
        return;
      }
      T[] state = elements.next();
      state = Arrays.copyOf(state, state.length);
      int[] changed = new int[state.length];
      visitor.initialize(state);
      visitor.visit();

      while(elements.hasNext()) {
        T[] next = elements.next();
        int count = 0;
        for(int i = 0; i < state.length; i++) {
          if(!Objects.equals(state[i], next[i])) {
            changed[count++] = i;
          }
        }
        if(count == 2 && Objects.equals(state[changed[0]], next[changed[1]]) && Objects.equals(state[changed[1]], next[changed[0]])) {
          int a = changed[0];
          int b = changed[1];
          T value = state[a];
          state[a] = state[b];
          state[b] = value;
          visitor.interchange(state[a], a, state[b], b);
        }
        else {
          for(int c = 0; c < count; c++) {
            int i = changed[c];
            T oldValue = state[i];
            state[i] = next[i];
            visitor.replace(state[i], oldValue, i);
          }
        }
        visitor.visit();
      }
    }
    finally {
      visitor.end();
    }
  }
}
