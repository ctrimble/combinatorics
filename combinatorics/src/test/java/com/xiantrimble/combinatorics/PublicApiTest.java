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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;

import org.junit.jupiter.api.Test;

/**
 * Checks what the library exposes, and that every order refuses a configuration in the same
 * way whether it is built through the fluent API or directly.
 */
public class PublicApiTest {

  private static final List<Class<?>> PUBLIC = Arrays.asList(
      Arrangement.class, CombinationOrder.class, Combinatoric.class, CombinatoricIterator.class,
      Counts.class, Domain.class, PermutationOrder.class, Selection.class, Visitor.class);

  private static final List<Class<?>> INTERNAL = Arrays.asList(
      AbstractCombinatoric.class, AbstractIndexedCombinatoric.class, Utils.class, MathUtils.class,
      LexicographicCombinations.class, ColexicographicCombinations.class, RevolvingDoorCombinations.class,
      CoolLexCombinations.class, ChaseCombinations.class, EadesMcKayCombinations.class,
      LexicographicPermutations.class, ReflectedPermutations.class, MyrvoldRuskeyPermutations.class,
      MultisetSwapPermutations.class, SteinhausJohnsonTrotterPermutations.class, HeapPermutations.class,
      CoolLexPermutations.class, TwoChangePermutations.class);

  @Test
  public void onlyTheFluentApiIsPublic() {
    for(Class<?> type : PUBLIC) {
      assertTrue(Modifier.isPublic(type.getModifiers()), type.getName());
    }
    for(Class<?> type : INTERNAL) {
      assertFalse(Modifier.isPublic(type.getModifiers()), type.getName());
      for(java.lang.reflect.Constructor<?> constructor : type.getDeclaredConstructors()) {
        assertFalse(Modifier.isPublic(constructor.getModifiers()), constructor.toString());
      }
    }
  }

  @Test
  public void constructorsRefuseLikeTheFluentApi() {
    Domain<Integer> like = Domain.of(1, 1, 2);
    Domain<Integer> restricted = Domain.of(1, 2, 3).multiplicity(2);
    checkRefusal(CombinationOrder.COOL_LEX.name(), () -> new CoolLexCombinations<Integer>(3, restricted),
        () -> restricted.choose(3).order(CombinationOrder.COOL_LEX));
    checkRefusal(CombinationOrder.CHASE.name(), () -> new ChaseCombinations<Integer>(3, restricted),
        () -> restricted.choose(3).order(CombinationOrder.CHASE));
    checkRefusal(CombinationOrder.EADES_MCKAY.name(), () -> new EadesMcKayCombinations<Integer>(3, restricted),
        () -> restricted.choose(3).order(CombinationOrder.EADES_MCKAY));
    checkRefusal(PermutationOrder.REFLECTED.name(), () -> new ReflectedPermutations<Integer>(3, restricted),
        () -> restricted.arrange(3).order(PermutationOrder.REFLECTED));
    checkRefusal(PermutationOrder.MYRVOLD_RUSKEY.name(), () -> new MyrvoldRuskeyPermutations<Integer>(2, like),
        () -> like.arrange(2).order(PermutationOrder.MYRVOLD_RUSKEY));
    checkRefusal(PermutationOrder.STEINHAUS_JOHNSON_TROTTER.name(),
        () -> new SteinhausJohnsonTrotterPermutations<Integer>(2, like),
        () -> like.arrange(2).order(PermutationOrder.STEINHAUS_JOHNSON_TROTTER));
    checkRefusal(PermutationOrder.HEAP.name(), () -> new HeapPermutations<Integer>(2, like),
        () -> like.arrange(2).order(PermutationOrder.HEAP));
    checkRefusal(PermutationOrder.MULTISET_SWAP.name(), () -> new MultisetSwapPermutations<Integer>(2, like),
        () -> like.arrange(2).order(PermutationOrder.MULTISET_SWAP));
    checkRefusal(PermutationOrder.COOL_LEX.name(), () -> new CoolLexPermutations<Integer>(2, like),
        () -> like.arrange(2).order(PermutationOrder.COOL_LEX));
  }

  private static void checkRefusal(String order, Supplier<?> direct, Supplier<?> fluent) {
    String directMessage = refusal(direct);
    String fluentMessage = refusal(fluent);
    assertTrue(directMessage.startsWith(order + " needs "), directMessage);
    // the fluent API adds the orders that do fit.
    assertTrue(fluentMessage.startsWith(directMessage), fluentMessage);
  }

  private static String refusal(Supplier<?> action) {
    try {
      action.get();
      fail("expected an IllegalArgumentException");
      return null;
    }
    catch(IllegalArgumentException expected) {
      return expected.getMessage();
    }
  }

  @Test
  public void fullLengthOrdersAgreeOnTheTrivialCases() {
    Domain<Integer> abc = Domain.of(1, 2, 3);
    for(int k = 0; k <= 4; k++) {
      assertEquals(k != 1 && k != 2, PermutationOrder.MULTISET_SWAP.supports(k, abc), "MULTISET_SWAP k=" + k);
      assertEquals(k != 1 && k != 2, PermutationOrder.COOL_LEX.supports(k, abc), "COOL_LEX k=" + k);
    }
    assertFalse(PermutationOrder.MULTISET_SWAP.supports(-1, abc));
    assertFalse(CombinationOrder.LEXICOGRAPHIC.supports(-1, abc));
  }
}
