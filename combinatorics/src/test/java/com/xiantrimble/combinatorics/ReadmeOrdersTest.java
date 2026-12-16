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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/**
 * Checks that the README's description of the orders matches the order enums, so a new
 * order cannot be added without documenting it.
 */
public class ReadmeOrdersTest {

  private static final Pattern TABLE_ROW = Pattern.compile("(?m)^\\| `([A-Z_]+)` \\|");
  private static final Pattern ANY_REPETITION =
      Pattern.compile("((?:`[A-Z_]+`(?:, | and ))*`[A-Z_]+`) support any repeated elements");
  private static final Pattern NAME = Pattern.compile("`([A-Z_]+)`");

  @Test
  public void everyOrderHasARowInTheOrderTable() throws IOException {
    Set<String> rows = new TreeSet<>();
    Matcher row = TABLE_ROW.matcher(choosingAnOrder());
    while (row.find()) {
      rows.add(row.group(1));
    }
    Set<String> orders = new TreeSet<>();
    for (CombinationOrder order : CombinationOrder.values()) {
      orders.add(order.name());
    }
    for (PermutationOrder order : PermutationOrder.values()) {
      orders.add(order.name());
    }
    assertEquals(orders, rows);
  }

  @Test
  public void theOrdersForAnyRepetitionAreTheOrdersWithoutRequirements() throws IOException {
    Matcher sentence = ANY_REPETITION.matcher(choosingAnOrder().replaceAll("\\s+", " "));
    assertTrue(sentence.find(), "the README names the orders that support any repetition");
    Set<String> named = new TreeSet<>();
    Matcher name = NAME.matcher(sentence.group(1));
    while (name.find()) {
      named.add(name.group(1));
    }

    // Repeated values, unevenly, and a length that is neither one nor the whole domain.
    Domain<Integer> domain = Domain.of(1, 1, 2, 3, 3, 3);
    Set<String> unrestricted = new TreeSet<>();
    for (CombinationOrder order : domain.choose(2).supportedOrders()) {
      unrestricted.add(order.name());
    }
    for (PermutationOrder order : domain.arrange(2).supportedOrders()) {
      unrestricted.add(order.name());
    }
    assertEquals(unrestricted, named);
  }

  private static String choosingAnOrder() throws IOException {
    String readme = Files.readString(readme());
    int start = readme.indexOf("### Choosing an Order");
    assertTrue(start >= 0, "the README has a Choosing an Order section");
    int end = readme.indexOf("\n### ", start + 1);
    return end < 0 ? readme.substring(start) : readme.substring(start, end);
  }

  private static Path readme() {
    for (Path dir = Paths.get("").toAbsolutePath(); dir != null; dir = dir.getParent()) {
      Path readme = dir.resolve("README.md");
      if (Files.isRegularFile(readme) && Files.isRegularFile(dir.resolve("combinatorics/pom.xml"))) {
        return readme;
      }
    }
    throw new AssertionError("README.md not found above " + Paths.get("").toAbsolutePath());
  }
}
