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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

/**
 * Checks the documentation of the orders against {@link SupportModel}: the order tables in
 * the README and on the site, and the claims in {@code site/src/data/order-claims.json}, are
 * what {@link SupportModelDocs} writes from the model, and the examples that the site
 * generates from the library in {@code site/src/data/orders.json} are supported where the
 * model says, so a new or changed order cannot be left undocumented.
 */
public class ReadmeOrdersTest {

  private static final String SITE = "https://ctrimble.github.io";
  private static final String EXAMPLES = "site/src/data/orders.json";
  private static final String REGENERATE =
      "; after changing an order, run 'npm run examples' in site/ (see site/README.md)";
  private static final String REGENERATE_TABLES = "; " + SupportModelDocs.REGENERATE;

  private static final Pattern TABLE_ROW =
      Pattern.compile("(?m)^\\| \\[`([A-Z_]+)`\\]\\(([^)]*)\\)[^|]* \\| ([^|]*) \\| ([^|]*) \\|$");
  private static final Pattern ANY_REPETITION =
      Pattern.compile("((?:`[A-Z_]+`(?:, | and ))*`[A-Z_]+`) support any repeated elements");
  private static final Pattern NAME = Pattern.compile("`([A-Z_]+)`");
  private static final Pattern CODE = Pattern.compile(
      "Domain\\.of\\(([\\d, ]+)\\)\\.(choose|arrange)\\((\\d+)\\)(\\.unlimited\\(\\))?"
          + "\\.order\\((?:Combination|Permutation)Order\\.([A-Z_]+)\\)");

  @Test
  public void everyOrderHasARowInTheOrderTable() throws IOException {
    Map<String, List<String>> rows = rows(orders(readme()), "README.md");
    assertEquals(orderKeys(), new TreeSet<>(rows.keySet()));
    List<String> model = SupportModel.ENTRIES.stream().map(SupportModel.Entry::name).toList();
    assertEquals(model, new ArrayList<>(rows.keySet()), "the README lists the orders of the model" + REGENERATE_TABLES);
  }

  @Test
  public void theOrdersForAnyRepetitionAreTheOrdersWithoutRequirements() throws IOException {
    Matcher sentence = ANY_REPETITION.matcher(orders(readme()).replaceAll("\\s+", " "));
    assertTrue(sentence.find(), "the README names the orders that support any repetition");
    Set<String> named = new TreeSet<>();
    Matcher name = NAME.matcher(sentence.group(1));
    while(name.find()) {
      named.add(name.group(1));
    }

    // Repeated values, unevenly, and a length that is neither one nor the whole domain.
    Domain<Integer> domain = Domain.of(1, 1, 2, 3, 3, 3);
    Set<String> unrestricted = new TreeSet<>();
    for(SupportModel.Entry entry : SupportModel.ENTRIES) {
      if(entry.accepts(2, domain)) {
        unrestricted.add(entry.key().name());
      }
      assertEquals(entry.domains() == SupportModel.Domains.ANY, entry.accepts(2, domain), entry.name());
    }
    assertEquals(unrestricted, named);
  }

  @Test
  public void theReadmeOrderTablesAreTheSiteOrderTables() throws IOException {
    Map<String, String> expected = SupportModelDocs.expected(root());
    assertEquals(SupportModelDocs.README_TABLES.of(expected.get(SupportModelDocs.README)),
        SupportModelDocs.README_TABLES.of(readme()), "the README's order tables" + REGENERATE_TABLES);
    String index = read(SupportModelDocs.ORDER_INDEX);
    assertEquals(SupportModelDocs.INDEX_TABLES.of(expected.get(SupportModelDocs.ORDER_INDEX)),
        SupportModelDocs.INDEX_TABLES.of(index), "the site's order tables" + REGENERATE_TABLES);
    assertEquals(expected.get(SupportModelDocs.README), readme(), "README.md" + REGENERATE_TABLES);
    assertEquals(expected.get(SupportModelDocs.ORDER_INDEX), index, SupportModelDocs.ORDER_INDEX + REGENERATE_TABLES);
    Map<String, List<String>> readme = rows(orders(readme()), "README.md");
    Map<String, List<String>> site = rows(read("site/src/content/docs/orders/index.mdx"), "the site's order index");
    assertEquals(new ArrayList<>(site.keySet()), new ArrayList<>(readme.keySet()), "the same orders, in the same order");
    for(Map.Entry<String, List<String>> row : site.entrySet()) {
      List<String> cells = new ArrayList<>(row.getValue());
      cells.set(0, SITE + cells.get(0));
      assertEquals(cells, readme.get(row.getKey()), row.getKey());
    }
  }

  @Test
  public void theDomainsColumnSaysWhatTheSiteExamplesShow() throws IOException {
    Map<String, Object> examples = examples();
    for(Map.Entry<String, List<String>> row : rows(orders(readme()), "README.md").entrySet()) {
      String key = row.getKey();
      SupportModel.Entry entry = model(key);
      assertEquals(SupportModelDocs.domainsText(entry), row.getValue().get(1), key + REGENERATE_TABLES);
      // every example the site shows is supported exactly where the model's rule says.
      for(Map<String, Object> c : cases(examples, key)) {
        String code = (String)c.get("code");
        Matcher setup = CODE.matcher(code);
        assertTrue(setup.matches(), code);
        int k = Integer.parseInt(setup.group(3));
        Domain<Integer> domain = domain(key.startsWith("combination."), setup);
        assertEquals(entry.accepts(k, domain), c.containsKey("rows"), key + " " + c.get("id") + ": " + code
            + " against the model's rule: " + entry.domains().rule);
      }
    }
  }

  /** The model's entry for an order key, such as {@code combination.CHASE}. */
  private static SupportModel.Entry model(String key) {
    for(SupportModel.Entry entry : SupportModel.ENTRIES) {
      if(entry.name().equals(key)) {
        return entry;
      }
    }
    throw new AssertionError("SupportModel has no entry " + key);
  }

  @Test
  public void theClaimsFileIsWrittenFromTheModel() throws IOException {
    assertEquals(SupportModelDocs.claims(), read(SupportModelDocs.CLAIMS), SupportModelDocs.CLAIMS + REGENERATE_TABLES);
  }

  @Test
  public void theSiteExamplesAreWhatTheLibraryLists() throws IOException {
    Map<String, Object> examples = examples();
    assertEquals(orderKeys(), new TreeSet<>(examples.keySet()), EXAMPLES + " has a key for every order" + REGENERATE);
    for(String key : examples.keySet()) {
      for(Map<String, Object> c : cases(examples, key)) {
        String code = (String)c.get("code");
        String label = EXAMPLES + " " + key + " " + c.get("id") + ": " + code + REGENERATE;
        Matcher setup = CODE.matcher(code);
        assertTrue(setup.matches(), label);
        assertEquals(key.substring(key.indexOf('.') + 1), setup.group(5), label);
        Combinatoric<Integer> list;
        try {
          list = list(key.startsWith("combination."), setup);
        } catch (IllegalArgumentException e) {
          assertEquals(e.getMessage(), c.get("error"), label);
          continue;
        }
        assertNull(c.get("error"), label);
        assertEquals(list.longSize(), ((Number)c.get("size")).longValue(), label);
        List<List<Object>> rows = new ArrayList<>();
        for(Integer[] element : list) {
          rows.add(Arrays.asList((Object[])element));
        }
        assertEquals(rows, c.get("rows"), label);
      }
    }
  }

  /** The domain of the list that an example's code describes, with unlimited() applied. */
  private static Domain<Integer> domain(boolean combination, Matcher setup) {
    Integer[] values = Arrays.stream(setup.group(1).split(",\\s*")).map(Integer::valueOf).toArray(Integer[]::new);
    int k = Integer.parseInt(setup.group(3));
    Domain<Integer> domain = Domain.of(values);
    if(setup.group(4) == null) {
      return domain;
    }
    return combination ? domain.choose(k).unlimited().domain() : domain.arrange(k).unlimited().domain();
  }

  /** Builds the list that an example's code describes. */
  private static Combinatoric<Integer> list(boolean combination, Matcher setup) {
    Integer[] values = Arrays.stream(setup.group(1).split(",\\s*")).map(Integer::valueOf).toArray(Integer[]::new);
    int k = Integer.parseInt(setup.group(3));
    Domain<Integer> domain = Domain.of(values);
    if(combination) {
      Selection<Integer> selection = domain.choose(k);
      if(setup.group(4) != null) {
        selection = selection.unlimited();
      }
      return selection.order(CombinationOrder.valueOf(setup.group(5)));
    }
    Arrangement<Integer> arrangement = domain.arrange(k);
    if(setup.group(4) != null) {
      arrangement = arrangement.unlimited();
    }
    return arrangement.order(PermutationOrder.valueOf(setup.group(5)));
  }

  /** The keys of every order, such as {@code combination.CHASE}. */
  private static Set<String> orderKeys() {
    Set<String> keys = new TreeSet<>();
    for(CombinationOrder order : CombinationOrder.values()) {
      keys.add("combination." + order.name());
    }
    for(PermutationOrder order : PermutationOrder.values()) {
      keys.add("permutation." + order.name());
    }
    return keys;
  }

  /**
   * The rows of the combination and permutation order tables in a page, by order key, each with
   * its link, Domains and Each step cells.
   */
  private static Map<String, List<String>> rows(String page, String name) {
    Map<String, List<String>> rows = new LinkedHashMap<>();
    rows.putAll(tableRows(section(page, "Combination orders", name), "combination."));
    rows.putAll(tableRows(section(page, "Permutation orders", name), "permutation."));
    return rows;
  }

  private static Map<String, List<String>> tableRows(String table, String prefix) {
    Map<String, List<String>> rows = new LinkedHashMap<>();
    Matcher row = TABLE_ROW.matcher(table);
    while(row.find()) {
      rows.put(prefix + row.group(1), List.of(row.group(2), row.group(3), row.group(4)));
    }
    return rows;
  }

  /** The text from a heading with this title to the next heading. */
  private static String section(String page, String title, String name) {
    Matcher heading = Pattern.compile("(?m)^#+ " + Pattern.quote(title) + "$").matcher(page);
    assertTrue(heading.find(), name + " has a " + title + " heading");
    Matcher next = Pattern.compile("(?m)^#").matcher(page);
    return next.find(heading.end()) ? page.substring(heading.end(), next.start()) : page.substring(heading.end());
  }

  /** The README's Orders section. */
  private static String orders(String readme) {
    int start = readme.indexOf("\n## Orders\n");
    assertTrue(start >= 0, "the README has an Orders section");
    int end = readme.indexOf("\n## ", start + 1);
    return end < 0 ? readme.substring(start) : readme.substring(start, end);
  }

  private static String readme() throws IOException {
    return read("README.md");
  }

  private static String read(String path) throws IOException {
    return Files.readString(root().resolve(path));
  }

  @SuppressWarnings("unchecked")
  private static Map<String, Object> examples() throws IOException {
    return (Map<String, Object>)new Json(read(EXAMPLES)).value();
  }

  @SuppressWarnings("unchecked")
  private static List<Map<String, Object>> cases(Map<String, Object> examples, String key) {
    Map<String, Object> order = (Map<String, Object>)examples.get(key);
    assertNotNull(order, EXAMPLES + " has " + key + REGENERATE);
    return (List<Map<String, Object>>)order.get("cases");
  }

  /** The root of the repository, the directory with README.md and the library's POM. */
  static Path root() {
    return SupportModelDocs.root();
  }

  /** Just enough JSON to read the site's examples: objects, arrays, strings and integers. */
  private static final class Json {
    private final String text;
    private int at;

    Json(String text) {
      this.text = text;
    }

    Object value() {
      skip();
      char c = text.charAt(at);
      if(c == '{') {
        Map<String, Object> object = new TreeMap<>();
        at++;
        skip();
        if(text.charAt(at) == '}') {
          at++;
          return object;
        }
        do {
          skip();
          String key = (String)value();
          skip();
          check(text.charAt(at++) == ':');
          object.put(key, value());
          skip();
        } while (text.charAt(at++) == ',');
        check(text.charAt(at - 1) == '}');
        return object;
      }
      if(c == '[') {
        List<Object> array = new ArrayList<>();
        at++;
        skip();
        if(text.charAt(at) == ']') {
          at++;
          return array;
        }
        do {
          array.add(value());
          skip();
        } while (text.charAt(at++) == ',');
        check(text.charAt(at - 1) == ']');
        return array;
      }
      if(c == '"') {
        StringBuilder s = new StringBuilder();
        for(at++; text.charAt(at) != '"'; at++) {
          if(text.charAt(at) == '\\') {
            at++;
          }
          s.append(text.charAt(at));
        }
        at++;
        return s.toString();
      }
      int start = at;
      while(at < text.length() && (Character.isDigit(text.charAt(at)) || text.charAt(at) == '-')) {
        at++;
      }
      check(at > start);
      return Integer.valueOf(text.substring(start, at));
    }

    private void skip() {
      while(at < text.length() && Character.isWhitespace(text.charAt(at))) {
        at++;
      }
    }

    private void check(boolean ok) {
      if(!ok) {
        fail(EXAMPLES + " is not JSON this test reads, at character " + at);
      }
    }
  }
}
