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
   * a<sub>j</sub> by Knuth.
   *
   * @param newA the new value at position ai.  This value was at bi before this call.
   * @param ai the new index of newA.
   * @param newB the new value at position bi.  This value was at ai before this call.
   * @param bi the new index of newB.
   */
  void interchange(T newA, int ai, T newB, int bi);

  /**
   * Reports that the value in one position was replaced.
   *
   * @param newValue the new value at position i.
   * @param oldValue the old value at position i.
   * @param i the index that was replaced.
   */
  void replace(T newValue, T oldValue, int i);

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
}
