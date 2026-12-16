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

import static com.xiantrimble.combinatorics.LeadingElementProportionTest.Element.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;
import java.util.Collection;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedClass;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * This test verifies that for permutations of length k, containing two unique elements and k
 * total elements, the percentage of the time that any element is at any position is equal
 * to the percentage of the domain it represents.
 * 
 * This fact has implications for computing the size of a permutation, when you know
 * the size of some permutation near it.
 * 
 * Let kP be a permutation with a known k (kK), known repetition (kM[]), and known size (kS).
 * Let p be a permutation that varies from kP by type removal of some element from kM[i], with a known k (k=kK-1),
 * a known repetition (m[]), and an undetermined size (s).
 *
 * Then, this will be true:
 * s = ( kM[i] / total(kM) ) * kS
 * 
 * 
 * @author Christian Trimble
 *
 */
@ParameterizedClass
@MethodSource("parameters")
public class LeadingElementProportionTest {
  public static enum Element {
    ONE,
    TWO,
    THREE
  }
  private Combinatoric<Element> permutations;

  public LeadingElementProportionTest(Combinatoric<Element> permutations) {
    this.permutations = permutations;
  }

  @Test
  public void twoElementsProportional() {
    int[] leadingOnes = new int[permutations.k()];
    int[] leadingTwos = new int[permutations.k()];
    for(Element[] element : permutations) {
      for(int i = 0; i < element.length; i++) {
        leadingOnes[i] += element[i] == ONE ? 1 : 0;
        leadingTwos[i] += element[i] == TWO ? 1 : 0;
      }
    }

    // Turn the leading arrays into proper fractions.
    int[] leadingGcd = new int[permutations.k()];
    for(int i = 0; i < permutations.k(); i++) {
      leadingGcd[i] = MathUtils.gcd(leadingOnes[i], leadingTwos[i]);
      leadingOnes[i] /= leadingGcd[i];
      leadingTwos[i] /= leadingGcd[i];
    }

    int totalOnes = permutations.domain().entries().get(0).multiplicity();
    int totalTwos = permutations.domain().entries().get(1).multiplicity();

    // Turn the total into a proper fraction.
    int totalGcd = MathUtils.gcd(totalOnes, totalTwos);
    totalOnes /= totalGcd;
    totalTwos /= totalGcd;

    for(int i = 0; i < permutations.k(); i++) {
      assertEquals(totalOnes, leadingOnes[i], "The wrong proportion of ones were found at index " + i);
      assertEquals(totalTwos, leadingTwos[i], "The wrong proportion of twos were found at index " + i);
    }
  }


  /**
   * if we make kM[i]/kS a proper fraction, can we always apply the denominator first to kS?
   * This test demonstrates that this is safe.  Applying this first will allow us to
   * approach Long.MAX_LONG sizes safely.
   */
  @Test
  public void alwaysDivisible() {
    long size = permutations.longSize();
    long kTotalM = permutations.domain().totalSize();
    for(int m : permutations.domain().multiplicities()) {
      long gcd = MathUtils.gcd(kTotalM, m);
      long den = kTotalM / gcd;
      assertEquals(den, MathUtils.gcd(size, den), "Greatest common divisor is not denominator");
    }
  }

  @Test
  public void relativeComputation() {
    long kS = permutations.longSize();
    long kTotalM = permutations.domain().totalSize();
    int[] kM = permutations.domain().multiplicities();
    for(int i = 0; i < kM.length; i++) {
      long gcd = MathUtils.gcd(kTotalM, kM[i]);
      long num = kM[i] / gcd;
      long den = kTotalM / gcd;
      long s = (kS / den) * num;

      // compute the expected result.
      int[] m = Arrays.copyOf(kM, kM.length);
      m[i]--;
      long expected = Counts.p(permutations.k() - 1, m);

      // verify that the computed size is the same as the expected size.
      assertEquals(expected, s);
    }
  }

  public static Collection<Object[]> parameters() {
    return Arrays.asList(new Object[][]{
        {permutations(3, ONE, TWO, TWO)},
        {permutations(4, ONE, ONE, TWO, TWO)},
        {permutations(4, ONE, TWO, TWO, TWO)},
        {permutations(4, ONE, ONE, ONE, TWO)},
        {permutations(5, ONE, ONE, TWO, TWO, TWO)},
        {permutations(5, ONE, TWO, TWO, TWO, TWO)},
        {permutations(5, ONE, ONE, ONE, TWO, TWO)},
        {permutations(7, ONE, ONE, ONE, ONE, TWO, TWO, TWO)},
        {permutations(7, ONE, ONE, ONE, TWO, TWO, TWO, TWO)},
        {permutations(7, ONE, ONE, ONE, ONE, ONE, TWO, TWO)},
        {permutations(7, ONE, ONE, ONE, TWO, TWO, THREE, THREE)},
        {permutations(20,
            ONE, ONE, ONE, ONE, ONE,
            ONE, ONE, ONE, ONE, ONE,
            ONE, ONE, ONE, ONE, ONE,
            ONE, ONE, TWO, TWO, TWO)},
        {permutations(20, ONE, ONE, ONE, ONE, ONE, ONE, ONE, ONE, ONE, ONE, ONE, ONE, ONE, TWO, TWO, TWO, TWO, TWO, TWO, TWO)},
        {permutations(20, ONE, ONE, ONE, ONE, ONE, ONE, ONE, ONE, ONE, ONE, ONE, TWO, TWO, TWO, TWO, TWO, TWO, TWO, TWO, TWO)}
    // TODO: This does not work.
    //   Investigation turned up nothing.
    //   Is this an overflow type condition?
    //{ permutations( 20, ONE, ONE, ONE, ONE, ONE, ONE, ONE, ONE, ONE, ONE, ONE, TWO, TWO, TWO, TWO, TWO, TWO, TWO, THREE, THREE ) }
    });
  }

  @SafeVarargs
  public static <E> Combinatoric<E> permutations(int k, E... domain) {
    return Domain.of(domain).arrange(k);
  }
}
