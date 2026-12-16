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

import java.util.Random;

/**
 * The work shared by the benchmarks.  Each method returns a sum of what it saw, so the JIT
 * cannot drop the work.
 */
final class Samples {

  /** The number of random ranks that {@link #rankAndUnrank(Combinatoric)} round trips. */
  static final int SAMPLES = 1_000_000;

  private Samples() {
  }

  /** Walks every element and sums their first values. */
  static long iterate(Combinatoric<Integer> combinatoric) {
    long sum = 0;
    for(Integer[] element : combinatoric) {
      sum += element[0];
    }
    return sum;
  }

  /** Unranks and ranks again {@link #SAMPLES} ranks drawn from a fixed seed. */
  static long rankAndUnrank(Combinatoric<Integer> combinatoric) {
    Random random = new Random(1);
    long size = combinatoric.longSize();
    long sum = 0;
    for(int i = 0; i < SAMPLES; i++) {
      long rank = Math.floorMod(random.nextLong(), size);
      sum += combinatoric.rank(combinatoric.unrank(rank));
    }
    return sum;
  }
}
