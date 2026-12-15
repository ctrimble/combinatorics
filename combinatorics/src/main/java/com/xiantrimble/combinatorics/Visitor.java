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

import java.util.Objects;
import java.util.function.Consumer;

/**
 * Visits the elements of a {@link Combinatoric} one at a time, told only what changed since
 * the element before.  {@link Combinatoric#forEachChange(Visitor)} drives a visitor.  The
 * names follow Knuth, <i>The Art of Computer Programming</i>, volume 4A: every algorithm
 * there starts by initializing a state, then visits it, changes it and visits it again until
 * no elements are left.
 *
 * <p>
 * Calls come in this order:
 * <pre>
 * ( initialize() visit() ( ( interchange() | replace()+ ) visit() )* )?
 * end()
 * </pre>
 * {@code initialize} and its {@code visit} are skipped when there are no elements.  Between
 * two {@code visit} calls comes either one {@code interchange} or one {@code replace} for
 * each position whose value changed.  {@code end} is called last, even when a visitor
 * method throws.
 *
 * <p>
 * The array passed to {@link #initialize(Object[])} is the working state.  It is updated in
 * place before each later call, so a visitor may keep it and read the current element in
 * {@link #visit()}.  Visitors must not modify it.
 *
 * @author Christian Trimble
 *
 * @param <T> the type of the elements being combined or permuted.
 */
public interface Visitor<T> {
  /**
   * Starts the walk with the first element.
   *
   * @param state the first element, as the array that is then updated in place.
   */
  void initialize(T[] state);

  /**
   * Reports that the values in two positions were exchanged, written a<sub>i</sub> &harr;
   * a<sub>j</sub> by Knuth.  The state array already holds the exchanged values.
   *
   * @param i the smaller of the two positions.
   * @param j the larger of the two positions.
   */
  void interchange(int i, int j);

  /**
   * Reports that the value in one position was replaced.  The state array already holds the
   * new value.
   *
   * @param i the position whose value was replaced.
   * @param oldValue the value that was at position i before this call.
   * @param newValue the value now at position i.
   */
  void replace(int i, T oldValue, T newValue);

  /**
   * Visits the current element, which the state array now holds.
   */
  void visit();

  /**
   * Called after the last element, or when the walk stops because a visitor method threw.
   * Does nothing unless overridden.
   */
  default void end() {
  }

  /**
   * Returns a visitor that passes each element to an action and ignores how it changed.
   * The action receives the state array, so it sees each element as it is visited.  It must
   * not modify the array, and it must copy the array to keep an element past its call.
   *
   * <pre>
   * domain.arrange(3).forEachChange(Visitor.of(state -&gt; System.out.println(Arrays.toString(state))));
   * </pre>
   *
   * @param <T> the type of the elements being combined or permuted.
   * @param action the action to perform on each element.
   * @return a visitor that performs the action on each element.
   */
  static <T> Visitor<T> of(Consumer<? super T[]> action) {
    Objects.requireNonNull(action, "action");
    return new Visitor<T>() {
      private T[] state;

      @Override
      public void initialize(T[] state) {
        this.state = state;
      }

      @Override
      public void interchange(int i, int j) {
      }

      @Override
      public void replace(int i, T oldValue, T newValue) {
      }

      @Override
      public void visit() {
        action.accept(state);
      }
    };
  }
}
