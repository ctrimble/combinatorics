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

import static org.junit.Assume.assumeTrue;

import java.util.Random;

import org.junit.Test;

/**
 * Compares ranking, unranking and iteration of {@link MyrvoldRuskeyPermutations} with
 * {@link LexicographicPermutations} on domains without like elements.  This is a rough
 * harness, not JMH: the best of several rounds after warm-up.  It only runs when the
 * {@code benchmark} system property is true:
 *
 * <pre>
 * mvn -pl combinatorics test -Dtest=PermutationRankBenchmark -Dbenchmark=true
 * </pre>
 */
public class PermutationRankBenchmark {
  private static final int[][] CASES = {{8, 8}, {12, 6}, {12, 12}, {20, 8}, {20, 20}, {100, 5}};
  private static final int ROUNDS = 5;

  @Test
  public void compareRankAndUnrank() {
    assumeTrue(Boolean.getBoolean("benchmark"));
    System.out.printf("%-10s %-14s %12s %12s %12s%n", "n,k", "order", "unrank ns", "rank ns", "iterate ns");
    for(int[] c : CASES) {
      Integer[] domain = new Integer[c[0]];
      for(int i = 0; i < domain.length; i++) {
        domain[i] = i;
      }
      report(c, "lexicographic", new LexicographicPermutations<Integer>(c[1], domain));
      report(c, "myrvoldRuskey", new MyrvoldRuskeyPermutations<Integer>(c[1], domain));
    }
  }

  private static void report(int[] c, String name, Combinatoric<Integer> permutations) {
    long size = permutations.longSize();
    int samples = c[0] >= 100 ? 2_000 : 20_000;
    Random random = new Random(1);
    long[] ranks = new long[samples];
    for(int i = 0; i < samples; i++) {
      ranks[i] = Math.floorMod(random.nextLong(), size);
    }
    Integer[][] elements = new Integer[samples][];
    for(int i = 0; i < samples; i++) {
      elements[i] = permutations.get(ranks[i]);
    }
    long iterated = Math.min(size, 2_000_000L);
    double unrank = Double.MAX_VALUE;
    double rank = Double.MAX_VALUE;
    double iterate = Double.MAX_VALUE;
    long sink = 0;
    // one warm-up round, then the best of the rest.
    for(int round = 0; round <= ROUNDS; round++) {
      long start = System.nanoTime();
      for(int i = 0; i < samples; i++) {
        sink += permutations.get(ranks[i])[0];
      }
      double u = (System.nanoTime() - start) / (double)samples;
      start = System.nanoTime();
      for(int i = 0; i < samples; i++) {
        sink += permutations.longIndexOf(elements[i]);
      }
      double r = (System.nanoTime() - start) / (double)samples;
      start = System.nanoTime();
      for(Integer[] element : permutations.subList(0, iterated)) {
        sink += element[0];
      }
      double it = (System.nanoTime() - start) / (double)iterated;
      if(round > 0) {
        unrank = Math.min(unrank, u);
        rank = Math.min(rank, r);
        iterate = Math.min(iterate, it);
      }
    }
    System.out.printf("%-10s %-14s %12.1f %12.1f %12.1f%n", c[0] + "," + c[1], name, unrank, rank, iterate);
    if(sink == 42) {
      System.out.println();
    }
  }
}
