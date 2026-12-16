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

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

public abstract class AbstractPermutationsIteratorTest
{
  protected static Integer ONE = 1;
  protected static Integer TWO = 2;
  protected static Integer THREE = 3;
  protected static Integer FOUR = 4;
  protected static Integer FIVE = 5;
  protected static Integer SIX = 6;
  protected static Integer SEVEN = 7;
  protected static Integer EIGHT = 8;

  @SuppressWarnings("unchecked")
  @Test
  public void threePermThree() {
    List<List<Integer>> actual = createPermutations(List.of(ONE, TWO, THREE), 3);
    List<List<Integer>> expected = List.of(
        List.of(ONE, TWO, THREE),
        List.of(TWO, ONE, THREE),
        List.of(TWO, THREE, ONE),
        List.of(THREE, TWO, ONE),
        List.of(THREE, ONE, TWO),
        List.of(ONE, THREE, TWO));
    assertSameContent(expected, actual);
  }

  @SuppressWarnings("unchecked")
  @Test
  public void twoOnePermThree() {
    List<List<Integer>> actual = createPermutations(List.of(ONE, ONE, TWO), 3);
    List<List<Integer>> expected = List.of(
        List.of(ONE, ONE, TWO),
        List.of(ONE, TWO, ONE),
        List.of(TWO, ONE, ONE));
    assertSameContent(expected, actual);
  }

  @SuppressWarnings("unchecked")
  @Test
  public void threeOneOnePermFive() {
    List<List<Integer>> actual = createPermutations(List.of(ONE, ONE, ONE, TWO, THREE), 5);
    List<List<Integer>> expected = List.of(
        List.of(ONE, ONE, ONE, TWO, THREE),
        List.of(ONE, ONE, TWO, ONE, THREE),
        List.of(ONE, ONE, TWO, THREE, ONE),
        List.of(ONE, TWO, ONE, THREE, ONE),
        List.of(ONE, TWO, ONE, ONE, THREE),
        List.of(ONE, TWO, THREE, ONE, ONE),
        List.of(TWO, ONE, THREE, ONE, ONE),
        List.of(TWO, ONE, ONE, ONE, THREE),
        List.of(TWO, ONE, ONE, THREE, ONE),
        List.of(TWO, THREE, ONE, ONE, ONE),
        List.of(THREE, TWO, ONE, ONE, ONE),
        List.of(THREE, ONE, TWO, ONE, ONE),
        List.of(ONE, THREE, TWO, ONE, ONE),
        List.of(ONE, THREE, ONE, TWO, ONE),
        List.of(THREE, ONE, ONE, TWO, ONE),
        List.of(ONE, ONE, THREE, TWO, ONE),
        List.of(ONE, ONE, THREE, ONE, TWO),
        List.of(THREE, ONE, ONE, ONE, TWO),
        List.of(ONE, THREE, ONE, ONE, TWO),
        List.of(ONE, ONE, ONE, THREE, TWO));

    assertSameContent(expected, actual);
  }

  @SuppressWarnings("unchecked")
  @Test
  public void threeOneOneOnePermSix() {
    List<List<Integer>> actual = createPermutations(List.of(ONE, ONE, ONE, TWO, THREE, FOUR), 6);

    List<List<Integer>> expected = List.of(
        List.of(ONE, ONE, ONE, TWO, THREE, FOUR),
        List.of(ONE, ONE, TWO, ONE, THREE, FOUR),
        List.of(ONE, ONE, TWO, THREE, ONE, FOUR),
        List.of(ONE, ONE, TWO, THREE, FOUR, ONE),
        List.of(ONE, TWO, ONE, THREE, FOUR, ONE),
        List.of(ONE, TWO, ONE, THREE, ONE, FOUR),
        List.of(ONE, TWO, ONE, ONE, THREE, FOUR),
        List.of(ONE, TWO, THREE, ONE, ONE, FOUR),
        List.of(ONE, TWO, THREE, ONE, FOUR, ONE),
        List.of(ONE, TWO, THREE, FOUR, ONE, ONE),
        List.of(TWO, ONE, THREE, FOUR, ONE, ONE),
        List.of(TWO, ONE, THREE, ONE, ONE, FOUR),
        List.of(TWO, ONE, THREE, ONE, FOUR, ONE),
        List.of(TWO, ONE, ONE, THREE, FOUR, ONE),
        List.of(TWO, ONE, ONE, THREE, ONE, FOUR),
        List.of(TWO, ONE, ONE, ONE, THREE, FOUR),
        List.of(TWO, THREE, ONE, ONE, ONE, FOUR),
        List.of(TWO, THREE, ONE, ONE, FOUR, ONE),
        List.of(TWO, THREE, ONE, FOUR, ONE, ONE),
        List.of(TWO, THREE, FOUR, ONE, ONE, ONE),

        List.of(THREE, TWO, FOUR, ONE, ONE, ONE),
        List.of(THREE, TWO, ONE, FOUR, ONE, ONE),
        List.of(THREE, ONE, TWO, FOUR, ONE, ONE),
        List.of(ONE, THREE, TWO, FOUR, ONE, ONE),
        List.of(ONE, THREE, TWO, ONE, FOUR, ONE),
        List.of(THREE, ONE, TWO, ONE, FOUR, ONE),
        List.of(THREE, TWO, ONE, ONE, FOUR, ONE),
        List.of(THREE, ONE, ONE, TWO, FOUR, ONE),
        List.of(ONE, THREE, ONE, TWO, FOUR, ONE),
        List.of(ONE, ONE, THREE, TWO, FOUR, ONE),
        List.of(ONE, ONE, THREE, TWO, ONE, FOUR),
        List.of(THREE, ONE, ONE, TWO, ONE, FOUR),
        List.of(ONE, THREE, ONE, TWO, ONE, FOUR),
        List.of(ONE, THREE, TWO, ONE, ONE, FOUR),
        List.of(THREE, ONE, TWO, ONE, ONE, FOUR),
        List.of(THREE, TWO, ONE, ONE, ONE, FOUR),
        List.of(THREE, ONE, ONE, ONE, TWO, FOUR),
        List.of(ONE, THREE, ONE, ONE, TWO, FOUR),
        List.of(ONE, ONE, THREE, ONE, TWO, FOUR),
        List.of(ONE, ONE, ONE, THREE, TWO, FOUR),

        List.of(ONE, ONE, ONE, THREE, FOUR, TWO),
        List.of(ONE, ONE, THREE, ONE, FOUR, TWO),
        List.of(ONE, ONE, THREE, FOUR, ONE, TWO),
        List.of(ONE, ONE, THREE, FOUR, TWO, ONE),
        List.of(ONE, THREE, ONE, FOUR, TWO, ONE),
        List.of(ONE, THREE, ONE, FOUR, ONE, TWO),
        List.of(ONE, THREE, ONE, ONE, FOUR, TWO),
        List.of(ONE, THREE, FOUR, ONE, ONE, TWO),
        List.of(ONE, THREE, FOUR, ONE, TWO, ONE),
        List.of(ONE, THREE, FOUR, TWO, ONE, ONE),
        List.of(THREE, ONE, FOUR, TWO, ONE, ONE),
        List.of(THREE, ONE, FOUR, ONE, ONE, TWO),
        List.of(THREE, ONE, FOUR, ONE, TWO, ONE),
        List.of(THREE, ONE, ONE, FOUR, TWO, ONE),
        List.of(THREE, ONE, ONE, FOUR, ONE, TWO),
        List.of(THREE, ONE, ONE, ONE, FOUR, TWO),
        List.of(THREE, FOUR, ONE, ONE, ONE, TWO),
        List.of(THREE, FOUR, ONE, ONE, TWO, ONE),
        List.of(THREE, FOUR, ONE, TWO, ONE, ONE),
        List.of(THREE, FOUR, TWO, ONE, ONE, ONE),

        List.of(FOUR, THREE, TWO, ONE, ONE, ONE),
        List.of(FOUR, THREE, ONE, TWO, ONE, ONE),
        List.of(FOUR, ONE, THREE, TWO, ONE, ONE),
        List.of(ONE, FOUR, THREE, TWO, ONE, ONE),
        List.of(ONE, FOUR, THREE, ONE, TWO, ONE),
        List.of(FOUR, ONE, THREE, ONE, TWO, ONE),
        List.of(FOUR, THREE, ONE, ONE, TWO, ONE),
        List.of(FOUR, ONE, ONE, THREE, TWO, ONE),
        List.of(ONE, FOUR, ONE, THREE, TWO, ONE),
        List.of(ONE, ONE, FOUR, THREE, TWO, ONE),
        List.of(ONE, ONE, FOUR, THREE, ONE, TWO),
        List.of(FOUR, ONE, ONE, THREE, ONE, TWO),
        List.of(ONE, FOUR, ONE, THREE, ONE, TWO),
        List.of(ONE, FOUR, THREE, ONE, ONE, TWO),
        List.of(FOUR, ONE, THREE, ONE, ONE, TWO),
        List.of(FOUR, THREE, ONE, ONE, ONE, TWO),
        List.of(FOUR, ONE, ONE, ONE, THREE, TWO),
        List.of(ONE, FOUR, ONE, ONE, THREE, TWO),
        List.of(ONE, ONE, FOUR, ONE, THREE, TWO),
        List.of(ONE, ONE, ONE, FOUR, THREE, TWO),

        List.of(ONE, ONE, ONE, FOUR, TWO, THREE),
        List.of(ONE, ONE, FOUR, ONE, TWO, THREE),
        List.of(ONE, ONE, FOUR, TWO, ONE, THREE),
        List.of(ONE, ONE, FOUR, TWO, THREE, ONE),
        List.of(ONE, FOUR, ONE, TWO, THREE, ONE),
        List.of(ONE, FOUR, ONE, TWO, ONE, THREE),
        List.of(ONE, FOUR, ONE, ONE, TWO, THREE),
        List.of(ONE, FOUR, TWO, ONE, ONE, THREE),
        List.of(ONE, FOUR, TWO, ONE, THREE, ONE),
        List.of(ONE, FOUR, TWO, THREE, ONE, ONE),
        List.of(FOUR, ONE, TWO, THREE, ONE, ONE),
        List.of(FOUR, ONE, TWO, ONE, ONE, THREE),
        List.of(FOUR, ONE, TWO, ONE, THREE, ONE),
        List.of(FOUR, ONE, ONE, TWO, THREE, ONE),
        List.of(FOUR, ONE, ONE, TWO, ONE, THREE),
        List.of(FOUR, ONE, ONE, ONE, TWO, THREE),
        List.of(FOUR, TWO, ONE, ONE, ONE, THREE),
        List.of(FOUR, TWO, ONE, ONE, THREE, ONE),
        List.of(FOUR, TWO, ONE, THREE, ONE, ONE),
        List.of(FOUR, TWO, THREE, ONE, ONE, ONE),

        List.of(TWO, FOUR, THREE, ONE, ONE, ONE),
        List.of(TWO, FOUR, ONE, THREE, ONE, ONE),
        List.of(TWO, ONE, FOUR, THREE, ONE, ONE),
        List.of(ONE, TWO, FOUR, THREE, ONE, ONE),
        List.of(ONE, TWO, FOUR, ONE, THREE, ONE),
        List.of(TWO, ONE, FOUR, ONE, THREE, ONE),
        List.of(TWO, FOUR, ONE, ONE, THREE, ONE),
        List.of(TWO, ONE, ONE, FOUR, THREE, ONE),
        List.of(ONE, TWO, ONE, FOUR, THREE, ONE),
        List.of(ONE, ONE, TWO, FOUR, THREE, ONE),
        List.of(ONE, ONE, TWO, FOUR, ONE, THREE),
        List.of(TWO, ONE, ONE, FOUR, ONE, THREE),
        List.of(ONE, TWO, ONE, FOUR, ONE, THREE),
        List.of(ONE, TWO, FOUR, ONE, ONE, THREE),
        List.of(TWO, ONE, FOUR, ONE, ONE, THREE),
        List.of(TWO, FOUR, ONE, ONE, ONE, THREE),
        List.of(TWO, ONE, ONE, ONE, FOUR, THREE),
        List.of(ONE, TWO, ONE, ONE, FOUR, THREE),
        List.of(ONE, ONE, TWO, ONE, FOUR, THREE),
        List.of(ONE, ONE, ONE, TWO, FOUR, THREE)
    );
    assertSameContent(expected, actual);
  }

  @SuppressWarnings("unchecked")
  @Test
  public void threeOneOnePermFour() {
    List<List<Integer>> actual = createPermutations(List.of(ONE, ONE, ONE, TWO, THREE), 4);
    List<List<Integer>> expected = List.of(
        List.of(ONE, ONE, ONE, TWO),
        List.of(ONE, ONE, TWO, ONE),
        List.of(ONE, TWO, ONE, ONE),
        List.of(TWO, ONE, ONE, ONE),
        List.of(THREE, ONE, ONE, ONE),
        List.of(ONE, THREE, ONE, ONE),
        List.of(ONE, ONE, THREE, ONE),
        List.of(ONE, ONE, ONE, THREE),
        List.of(ONE, ONE, TWO, THREE),
        List.of(ONE, TWO, ONE, THREE),
        List.of(ONE, TWO, THREE, ONE),
        List.of(TWO, ONE, THREE, ONE),
        List.of(TWO, ONE, ONE, THREE),
        List.of(TWO, THREE, ONE, ONE),
        List.of(THREE, TWO, ONE, ONE),
        List.of(THREE, ONE, TWO, ONE),
        List.of(ONE, THREE, TWO, ONE),
        List.of(ONE, THREE, ONE, TWO),
        List.of(THREE, ONE, ONE, TWO),
        List.of(ONE, ONE, THREE, TWO));

    assertSameContent(expected, actual);
  }

  @SuppressWarnings("unchecked")
  @Test
  public void oneTwoThreeFourFivePermThree() {
    List<List<Integer>> actual = createPermutations(List.of(ONE, TWO, THREE, FOUR, FIVE), 3);
    List<List<Integer>> expected = List.of(
        // permutations with ONE as smallest value.
        List.of(ONE, TWO, THREE),
        List.of(TWO, ONE, THREE),
        List.of(TWO, THREE, ONE),
        List.of(THREE, TWO, ONE),
        List.of(THREE, ONE, TWO),
        List.of(ONE, THREE, TWO),
        List.of(ONE, TWO, FOUR),
        List.of(TWO, ONE, FOUR),
        List.of(TWO, FOUR, ONE),
        List.of(FOUR, TWO, ONE),
        List.of(FOUR, ONE, TWO),
        List.of(ONE, FOUR, TWO),
        List.of(ONE, TWO, FIVE),
        List.of(TWO, ONE, FIVE),
        List.of(TWO, FIVE, ONE),
        List.of(FIVE, TWO, ONE),
        List.of(FIVE, ONE, TWO),
        List.of(ONE, FIVE, TWO),
        List.of(ONE, THREE, FOUR),
        List.of(THREE, ONE, FOUR),
        List.of(THREE, FOUR, ONE),
        List.of(FOUR, THREE, ONE),
        List.of(FOUR, ONE, THREE),
        List.of(ONE, FOUR, THREE),
        List.of(ONE, THREE, FIVE),
        List.of(THREE, ONE, FIVE),
        List.of(THREE, FIVE, ONE),
        List.of(FIVE, THREE, ONE),
        List.of(FIVE, ONE, THREE),
        List.of(ONE, FIVE, THREE),
        List.of(ONE, FOUR, FIVE),
        List.of(FOUR, ONE, FIVE),
        List.of(FOUR, FIVE, ONE),
        List.of(FIVE, FOUR, ONE),
        List.of(FIVE, ONE, FOUR),
        List.of(ONE, FIVE, FOUR),

        // permutations with TWO as smallest value
        List.of(TWO, THREE, FOUR),
        List.of(THREE, TWO, FOUR),
        List.of(THREE, FOUR, TWO),
        List.of(FOUR, THREE, TWO),
        List.of(FOUR, TWO, THREE),
        List.of(TWO, FOUR, THREE),
        List.of(TWO, THREE, FIVE),
        List.of(THREE, TWO, FIVE),
        List.of(THREE, FIVE, TWO),
        List.of(FIVE, THREE, TWO),
        List.of(FIVE, TWO, THREE),
        List.of(TWO, FIVE, THREE),
        List.of(TWO, FOUR, FIVE),
        List.of(FOUR, TWO, FIVE),
        List.of(FOUR, FIVE, TWO),
        List.of(FIVE, FOUR, TWO),
        List.of(FIVE, TWO, FOUR),
        List.of(TWO, FIVE, FOUR),

        // permutations with THREE as smallest value
        List.of(THREE, FOUR, FIVE),
        List.of(FOUR, THREE, FIVE),
        List.of(FOUR, FIVE, THREE),
        List.of(FIVE, FOUR, THREE),
        List.of(FIVE, THREE, FOUR),
        List.of(THREE, FIVE, FOUR)
    );

    assertSameContent(expected, actual);
  }

  @SuppressWarnings("unchecked")
  @Test
  public void oneTwoThreeFourFourPermThree() {
    List<List<Integer>> actual = createPermutations(List.of(ONE, TWO, THREE, FOUR, FOUR), 3);
    List<List<Integer>> expected = List.of(
        // permutations with ONE as smallest value.
        List.of(ONE, TWO, THREE),
        List.of(TWO, ONE, THREE),
        List.of(TWO, THREE, ONE),
        List.of(THREE, TWO, ONE),
        List.of(THREE, ONE, TWO),
        List.of(ONE, THREE, TWO),
        List.of(ONE, TWO, FOUR),
        List.of(TWO, ONE, FOUR),
        List.of(TWO, FOUR, ONE),
        List.of(FOUR, TWO, ONE),
        List.of(FOUR, ONE, TWO),
        List.of(ONE, FOUR, TWO),
        List.of(ONE, THREE, FOUR),
        List.of(THREE, ONE, FOUR),
        List.of(THREE, FOUR, ONE),
        List.of(FOUR, THREE, ONE),
        List.of(FOUR, ONE, THREE),
        List.of(ONE, FOUR, THREE),
        List.of(ONE, FOUR, FOUR),
        List.of(FOUR, ONE, FOUR),
        List.of(FOUR, FOUR, ONE),

        // permutations with TWO as smallest value
        List.of(TWO, THREE, FOUR),
        List.of(THREE, TWO, FOUR),
        List.of(THREE, FOUR, TWO),
        List.of(FOUR, THREE, TWO),
        List.of(FOUR, TWO, THREE),
        List.of(TWO, FOUR, THREE),
        List.of(TWO, FOUR, FOUR),
        List.of(FOUR, TWO, FOUR),
        List.of(FOUR, FOUR, TWO),

        // permutations with THREE as smallest value
        List.of(THREE, FOUR, FOUR),
        List.of(FOUR, THREE, FOUR),
        List.of(FOUR, FOUR, THREE)
    );

    assertSameContent(expected, actual);
  }

  private <T> void assertSameContent(List<T> expected, List<T> actual) {
    assertEquals(expected.size(), actual.size());
    List<T> testList = new ArrayList<T>();
    testList.addAll(expected);
    testList.removeAll(actual);

    assertEquals(new ArrayList<List<Integer>>(), testList, "Elements are missing.");

    testList.clear();
    testList.addAll(actual);
    testList.removeAll(expected);

    assertEquals(new ArrayList<List<Integer>>(), testList, "Extra elements found.");
  }

  public abstract List<List<Integer>> createPermutations(
      List<Integer> elements, int k);

}
