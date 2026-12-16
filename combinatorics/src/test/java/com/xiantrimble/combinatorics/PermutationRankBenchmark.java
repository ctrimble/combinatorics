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

import java.util.Iterator;
import java.util.Random;
import java.util.concurrent.TimeUnit;

import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Level;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Param;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.Warmup;

/**
 * Compares ranking, unranking and iteration of {@link MyrvoldRuskeyPermutations} with
 * {@link LexicographicPermutations} on domains without like elements, for each
 * {@code n:k} case and each order.  Ranking and unranking report the time of one call,
 * and iteration the time of one step.
 */
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@Warmup(iterations = 2, time = 1)
@Measurement(iterations = 5, time = 1)
@Fork(1)
@State(Scope.Thread)
public class PermutationRankBenchmark {

  private static final int SAMPLES = 1 << 14;

  /** The size of the domain and the length of the permutations, as {@code n:k}. */
  @Param({"8:8", "12:6", "12:12", "20:8", "20:20", "100:5"})
  public String nk;

  @Param({"lexicographic", "myrvoldRuskey"})
  public String order;

  private Combinatoric<Integer> permutations;
  private long[] ranks;
  private Integer[][] elements;
  private Iterator<Integer[]> iterator;
  private int next;

  @Setup(Level.Trial)
  public void setUp() {
    String[] parts = nk.split(":");
    Integer[] domain = new Integer[Integer.parseInt(parts[0])];
    for(int i = 0; i < domain.length; i++) {
      domain[i] = i;
    }
    int k = Integer.parseInt(parts[1]);
    permutations = order.equals("lexicographic")
        ? Domain.of(domain).arrange(k).order(PermutationOrder.LEXICOGRAPHIC)
        : Domain.of(domain).arrange(k).order(PermutationOrder.MYRVOLD_RUSKEY);
    long size = permutations.longSize();
    Random random = new Random(1);
    ranks = new long[SAMPLES];
    elements = new Integer[SAMPLES][];
    for(int i = 0; i < SAMPLES; i++) {
      ranks[i] = Math.floorMod(random.nextLong(), size);
      elements[i] = permutations.unrank(ranks[i]);
    }
    iterator = permutations.iterator();
  }

  @Benchmark
  public Integer[] unrank() {
    return permutations.unrank(ranks[next++ & (SAMPLES - 1)]);
  }

  @Benchmark
  public long rank() {
    return permutations.rank(elements[next++ & (SAMPLES - 1)]);
  }

  @Benchmark
  public Integer[] iterate() {
    if(!iterator.hasNext()) {
      iterator = permutations.iterator();
    }
    return iterator.next();
  }
}
