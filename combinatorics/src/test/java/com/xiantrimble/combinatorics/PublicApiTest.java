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

import java.io.InputStream;
import java.lang.module.ModuleDescriptor;
import java.lang.reflect.Modifier;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

/**
 * Checks what the library exposes, and that every order refuses a configuration in the same
 * way whether it is built through the fluent API or directly.
 */
public class PublicApiTest {

  private static final Set<Class<?>> PUBLIC = Set.of(
      Arrangement.class, CombinationOrder.class, Combinatoric.class, CombinatoricIterator.class,
      Counts.class, Domain.class, PermutationOrder.class, Selection.class, Visitor.class);

  /** The directory that holds the library's classes, target/classes in a build. */
  private static Path classes() throws URISyntaxException {
    return Path.of(Domain.class.getProtectionDomain().getCodeSource().getLocation().toURI());
  }

  /** Every top-level class of the library's package, read from the class files. */
  private static List<Class<?>> libraryClasses() throws Exception {
    Path directory = classes().resolve(Domain.class.getPackageName().replace('.', '/'));
    List<Class<?>> types = new ArrayList<Class<?>>();
    try(Stream<Path> files = Files.list(directory)) {
      for(Path file : (Iterable<Path>)files.sorted()::iterator) {
        String name = file.getFileName().toString();
        if(name.endsWith(".class") && !name.contains("$")) {
          types.add(Class.forName(Domain.class.getPackageName() + "." + name.substring(0, name.length() - 6)));
        }
      }
    }
    return types;
  }

  @Test
  public void onlyTheFluentApiIsPublic() throws Exception {
    List<Class<?>> types = libraryClasses();
    Set<Class<?>> exposed = new HashSet<Class<?>>();
    for(Class<?> type : types) {
      if(Modifier.isPublic(type.getModifiers())) {
        exposed.add(type);
        continue;
      }
      for(java.lang.reflect.Constructor<?> constructor : type.getDeclaredConstructors()) {
        assertFalse(Modifier.isPublic(constructor.getModifiers()), constructor.toString());
      }
    }
    assertEquals(PUBLIC, exposed);
    // a test class compiled into the package would be listed from test-classes, not here.
    assertFalse(types.contains(MathUtils.class));
    assertTrue(types.contains(AbstractCombinatoric.class));
  }

  @Test
  public void theModuleExportsOnlyTheLibraryPackage() throws Exception {
    ModuleDescriptor descriptor;
    try(InputStream in = Files.newInputStream(classes().resolve("module-info.class"))) {
      descriptor = ModuleDescriptor.read(in);
    }
    assertEquals("com.xiantrimble.combinatorics", descriptor.name());
    assertEquals(Set.of(Domain.class.getPackageName()), descriptor.packages());
    assertEquals(1, descriptor.exports().size(), descriptor.exports().toString());
    ModuleDescriptor.Exports exports = descriptor.exports().iterator().next();
    assertEquals(Domain.class.getPackageName(), exports.source());
    assertFalse(exports.isQualified());
    assertTrue(descriptor.opens().isEmpty());
    for(ModuleDescriptor.Requires requires : descriptor.requires()) {
      assertEquals("java.base", requires.name());
    }
  }

  @Test
  public void createExplainsTheRefusalAndNamesTheOrdersThatFit() {
    Domain<Integer> like = Domain.of(1, 1, 2);
    Domain<Integer> restricted = Domain.of(1, 2, 3).multiplicity(2);
    checkRefusal(CombinationOrder.COOL_LEX.name(), () -> restricted.choose(3).order(CombinationOrder.COOL_LEX));
    checkRefusal(CombinationOrder.CHASE.name(), () -> restricted.choose(3).order(CombinationOrder.CHASE));
    checkRefusal(CombinationOrder.EADES_MCKAY.name(), () -> restricted.choose(3).order(CombinationOrder.EADES_MCKAY));
    checkRefusal(PermutationOrder.REFLECTED.name(), () -> restricted.arrange(3).order(PermutationOrder.REFLECTED));
    checkRefusal(PermutationOrder.MYRVOLD_RUSKEY.name(), () -> like.arrange(2).order(PermutationOrder.MYRVOLD_RUSKEY));
    checkRefusal(PermutationOrder.STEINHAUS_JOHNSON_TROTTER.name(),
        () -> like.arrange(2).order(PermutationOrder.STEINHAUS_JOHNSON_TROTTER));
    checkRefusal(PermutationOrder.HEAP.name(), () -> like.arrange(2).order(PermutationOrder.HEAP));
    checkRefusal(PermutationOrder.MULTISET_SWAP.name(), () -> like.arrange(2).order(PermutationOrder.MULTISET_SWAP));
    checkRefusal(PermutationOrder.COOL_LEX.name(), () -> like.arrange(2).order(PermutationOrder.COOL_LEX));
  }

  /** The message starts with the reason, from {@link Requirement}, and lists the orders that fit. */
  private static void checkRefusal(String order, Supplier<?> fluent) {
    String message = refusal(fluent);
    assertTrue(message.startsWith(order + " needs "), message);
    assertTrue(message.contains(" These orders support this setup: LEXICOGRAPHIC"), message);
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
  public void toStringNamesTheOrder() {
    Domain<String> abc = Domain.of("a", "b", "c");
    assertEquals("CombinationOrder.CHASE[k=2, domain=[a, b, c], size=3]",
        abc.choose(2).order(CombinationOrder.CHASE).toString());
    assertEquals("CombinationOrder.LEXICOGRAPHIC[k=1, domain=[a, b, c], size=3]", abc.choose(1).toString());
    assertEquals("PermutationOrder.TWO_CHANGE[k=2, domain=[a*2, b, c], size=7]",
        Domain.of("a", "a", "b", "c").arrange(2).order(PermutationOrder.TWO_CHANGE).toString());
    assertEquals("PermutationOrder.LEXICOGRAPHIC[k=3, domain=[a, b, c], size=6].subList(1, 3)",
        abc.arrange(3).subList(1L, 3L).toString());
    for(CombinationOrder order : CombinationOrder.values()) {
      assertTrue(abc.choose(2).order(order).toString().startsWith("CombinationOrder." + order.name() + "["), order.name());
    }
    for(PermutationOrder order : PermutationOrder.supportedOrders(3, abc)) {
      assertTrue(abc.arrange(3).order(order).toString().startsWith("PermutationOrder." + order.name() + "["), order.name());
    }
  }

  @Test
  public void creationNamesANullArgument() {
    for(CombinationOrder order : CombinationOrder.values()) {
      assertEquals("domain", nullMessage(() -> order.create(2, null)), order.name());
      assertEquals("domain", nullMessage(() -> order.supports(2, null)), order.name());
    }
    for(PermutationOrder order : PermutationOrder.values()) {
      assertEquals("domain", nullMessage(() -> order.create(2, null)), order.name());
      assertEquals("domain", nullMessage(() -> order.supports(2, null)), order.name());
    }
    assertEquals("domain", nullMessage(() -> CombinationOrder.supportedOrders(2, null)));
    assertEquals("domain", nullMessage(() -> PermutationOrder.supportedOrders(2, null)));
    assertEquals("order", nullMessage(() -> Domain.of(1, 2).choose(1).order(null)));
    assertEquals("order", nullMessage(() -> Domain.of(1, 2).arrange(1).order(null)));
  }

  private static String nullMessage(Supplier<?> action) {
    try {
      action.get();
      fail("expected a NullPointerException");
      return null;
    }
    catch(NullPointerException expected) {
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
