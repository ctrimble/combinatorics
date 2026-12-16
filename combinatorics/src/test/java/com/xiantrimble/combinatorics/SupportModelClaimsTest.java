/**
 * Copyright (C) 2026 Christian Trimble (xiantrimble@gmail.com)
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedClass;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * For every order in {@link SupportModel} and every domain and length in
 * {@link TestDomains#setups()} that the model accepts, the results keep what the
 * documentation claims: each step changes what the order's step rule allows, the size is
 * the model's own count, and the first and last results are the documented ones.  The
 * sequence oracles are checked in {@link OrderingOracleTest}, and the rest of the contract
 * in {@link CombinatoricContract}.
 */
@ParameterizedClass(name = "{0} {1}")
@MethodSource("parameters")
public class SupportModelClaimsTest {

  public static Collection<Object[]> parameters() {
    List<Object[]> parameters = new ArrayList<Object[]>();
    for(SupportModel.Entry entry : SupportModel.ENTRIES) {
      for(TestDomains.Setup setup : TestDomains.setups()) {
        if(entry.accepts(setup.k(), setup.domain())) {
          parameters.add(new Object[]{entry, setup});
        }
      }
    }
    return parameters;
  }

  private final SupportModel.Entry entry;
  private final Domain<Object> domain;
  private final int k;
  private final String label;
  private final Combinatoric<Object> combinatoric;
  /** The results, as positions of their values in the domain's distinct values. */
  private final List<List<Integer>> results = new ArrayList<List<Integer>>();

  public SupportModelClaimsTest(SupportModel.Entry entry, TestDomains.Setup setup) {
    this.entry = entry;
    this.domain = setup.domain();
    this.k = setup.k();
    this.label = entry.name() + " " + setup;
    this.combinatoric = entry.create(k, domain);
    for(Object[] element : combinatoric) {
      results.add(positions(List.of(element)));
    }
  }

  private List<Integer> positions(List<Object> values) {
    List<Object> distinct = domain.distinct();
    List<Integer> positions = new ArrayList<Integer>();
    for(Object value : values) {
      positions.add(distinct.indexOf(value));
    }
    return positions;
  }

  @Test
  public void everyStepChangesWhatTheModelAllows() {
    int[] multiplicities = domain.multiplicities();
    for(int i = 1; i < results.size(); i++) {
      List<Integer> before = results.get(i - 1);
      List<Integer> after = results.get(i);
      int at = i;
      assertTrue(entry.step().allows(before, after, multiplicities),
          () -> label + ": step " + at + " from " + before + " to " + after + " is not " + entry.step().rule);
    }
  }

  @Test
  public void sizeIsTheModelsCount() {
    BigInteger count = SupportModel.count(entry.kind(), k, domain.multiplicities());
    assertEquals(count, combinatoric.bigSize(), label);
    assertEquals(count.longValueExact(), combinatoric.longSize(), label);
    assertEquals(count.intValueExact(), results.size(), label);
  }

  @Test
  public void firstAndLastAreTheDocumentedResults() {
    if(results.isEmpty()) {
      return;
    }
    List<Object> elements = domain.asList();
    List<Object> first = entry.first().expected(elements, k);
    if(first != null) {
      assertEquals(positions(first), results.get(0), label + ": the first result is not " + entry.first());
    }
    List<Object> last = entry.last().expected(elements, k);
    if(last != null) {
      assertEquals(positions(last), results.get(results.size() - 1), label + ": the last result is not "
          + entry.last());
    }
  }
}
