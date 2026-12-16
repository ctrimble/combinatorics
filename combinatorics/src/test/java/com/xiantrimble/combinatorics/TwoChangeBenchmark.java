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

import java.util.concurrent.TimeUnit;

import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Warmup;

/**
 * Compares two-change order with lexicographic order on shorter permutations of multisets
 * with restricted repetition, which no Gray code order in the library supports.  Each
 * invocation walks a whole collection or ranks and unranks a fixed sample, so the
 * benchmarks run single shot.
 */
@BenchmarkMode(Mode.SingleShotTime)
@OutputTimeUnit(TimeUnit.MILLISECONDS)
@Warmup(iterations = 1)
@Measurement(iterations = 3)
@Fork(1)
public class TwoChangeBenchmark {

  /** {1, 1, 2, 2, ..., 6, 6}: 4,082,400 permutations of length 10. */
  private static final Domain<Integer> PAIRS = Domain.of(1, 2, 3, 4, 5, 6).multiplicity(2);

  /** Each value of {1, ..., 10} twice: 189,280,476,000 permutations of length 12. */
  private static final Domain<Integer> LARGE = Domain.of(1, 2, 3, 4, 5, 6, 7, 8, 9, 10).multiplicity(2);

  @Benchmark
  public long iterateTwoChange() {
    return Samples.iterate(new TwoChangePermutations<Integer>(10, PAIRS));
  }

  @Benchmark
  public long iterateLexicographic() {
    return Samples.iterate(new LexicographicPermutations<Integer>(10, PAIRS));
  }

  @Benchmark
  public long parallelStreamTwoChange() {
    return new TwoChangePermutations<Integer>(10, PAIRS).parallelStream().mapToLong(e -> e[0]).sum();
  }

  @Benchmark
  public long rankAndUnrankTwoChange() {
    return Samples.rankAndUnrank(new TwoChangePermutations<Integer>(12, LARGE));
  }

  @Benchmark
  public long rankAndUnrankLexicographic() {
    return Samples.rankAndUnrank(new LexicographicPermutations<Integer>(12, LARGE));
  }
}
