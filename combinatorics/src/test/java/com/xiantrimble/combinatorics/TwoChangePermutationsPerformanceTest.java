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

import org.junit.Ignore;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.MethodRule;

import com.carrotsearch.junitbenchmarks.BenchmarkOptions;
import com.carrotsearch.junitbenchmarks.BenchmarkRule;

/**
 * Benchmarks two-change order against lexicographic order on shorter permutations of
 * multisets with restricted repetition, which no Gray code order in the library supports.
 * Remove the {@link Ignore} annotations to run.
 */
@SuppressWarnings("deprecation")
public class TwoChangePermutationsPerformanceTest {

  @Rule
  public MethodRule benchmarkRun = new BenchmarkRule();

  /** {1, 1, 2, 2, ..., 6, 6}: 4,082,400 permutations of length 10. */
  private static final Domain<Integer> PAIRS = Domain.of(1, 2, 3, 4, 5, 6).withMultiplicity(2);

  /** Each value of {1, ..., 10} twice: 189,280,476,000 permutations of length 12. */
  private static final Domain<Integer> LARGE = Domain.of(1, 2, 3, 4, 5, 6, 7, 8, 9, 10).withMultiplicity(2);

  private static final int SAMPLES = 1_000_000;

  private static long iterate(Combinatoric<Integer> permutations) {
    long sum = 0;
    for(Integer[] element : permutations) {
      sum += element[0];
    }
    return sum;
  }

  private static long rankAndUnrank(Combinatoric<Integer> permutations) {
    Random random = new Random(1);
    long size = permutations.longSize();
    long sum = 0;
    for(int i = 0; i < SAMPLES; i++) {
      long rank = Math.floorMod(random.nextLong(), size);
      sum += permutations.longIndexOf(permutations.get(rank));
    }
    return sum;
  }

  @BenchmarkOptions(callgc = false, benchmarkRounds = 3, warmupRounds = 1, concurrency = 1)
  @Test
  @Ignore
  public void iterateTwoChange() {
    iterate(new TwoChangePermutations<Integer>(10, PAIRS));
  }

  @BenchmarkOptions(callgc = false, benchmarkRounds = 3, warmupRounds = 1, concurrency = 1)
  @Test
  @Ignore
  public void iterateLexicographic() {
    iterate(new LexicographicPermutations<Integer>(10, PAIRS));
  }

  @BenchmarkOptions(callgc = false, benchmarkRounds = 3, warmupRounds = 1, concurrency = 1)
  @Test
  @Ignore
  public void parallelStreamTwoChange() {
    new TwoChangePermutations<Integer>(10, PAIRS).parallelStream().mapToLong(e -> e[0]).sum();
  }

  @BenchmarkOptions(callgc = false, benchmarkRounds = 3, warmupRounds = 1, concurrency = 1)
  @Test
  @Ignore
  public void rankAndUnrankTwoChange() {
    rankAndUnrank(new TwoChangePermutations<Integer>(12, LARGE));
  }

  @BenchmarkOptions(callgc = false, benchmarkRounds = 3, warmupRounds = 1, concurrency = 1)
  @Test
  @Ignore
  public void rankAndUnrankLexicographic() {
    rankAndUnrank(new LexicographicPermutations<Integer>(12, LARGE));
  }
}
