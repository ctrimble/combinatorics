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
 * Compares {@link LexicographicCombinations} with {@link DomainPointerCombinations} by
 * walking the 377,348,994 combinations of 8 of 48 values.  Each invocation walks the whole
 * collection, so the benchmarks run single shot.
 */
@BenchmarkMode(Mode.SingleShotTime)
@OutputTimeUnit(TimeUnit.MILLISECONDS)
@Warmup(iterations = 1)
@Measurement(iterations = 3)
@Fork(1)
public class CombinationIterationBenchmark {

  private static final Integer[] VALUES = values(48);

  @Benchmark
  public long iterateLexicographic() {
    return Samples.iterate(new LexicographicCombinations<Integer>(8, VALUES));
  }

  @Benchmark
  public long iterateDomainPointers() {
    return Samples.iterate(new DomainPointerCombinations<Integer>(8, VALUES));
  }

  private static Integer[] values(int n) {
    Integer[] values = new Integer[n];
    for(int i = 0; i < n; i++) {
      values[i] = i;
    }
    return values;
  }
}
