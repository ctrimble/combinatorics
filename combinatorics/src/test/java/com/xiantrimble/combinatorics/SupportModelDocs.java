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

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Writes the documentation that comes from {@link SupportModel}: the order tables in the
 * README and on the site's order index, and the claims of every order in
 * {@code site/src/data/order-claims.json}.  {@link ReadmeOrdersTest} fails while the
 * committed files differ from what this writes.  To regenerate them, from the repository
 * root:
 *
 * <pre>
 * ./mvnw -q -pl combinatorics -am test-compile
 * java -cp combinatorics/target/test-classes:combinatorics/target/classes com.xiantrimble.combinatorics.SupportModelDocs
 * </pre>
 */
final class SupportModelDocs {
  private SupportModelDocs() {
  }

  /** How to regenerate, for the messages of the tests that compare. */
  static final String REGENERATE = "run SupportModelDocs to regenerate (see site/README.md)";

  static final String README = "README.md";
  static final String ORDER_INDEX = "site/src/content/docs/orders/index.mdx";
  static final String CLAIMS = "site/src/data/order-claims.json";

  private static final String SITE = "https://ctrimble.github.io";
  private static final String BASE = "/combinatorics/orders/";
  private static final String NOTICE = "Generated from SupportModel by SupportModelDocs; see site/README.md to regenerate.";
  private static final String END = "End of the generated order tables.";

  /** The generated part of a file, between a start and an end marker. */
  record Region(String start, String end) {
    /** The file's text with the part between the markers replaced. */
    String splice(String text, String content, String file) {
      int from = text.indexOf(start);
      int to = text.indexOf(end);
      if(from < 0 || to < from) {
        throw new IllegalStateException(file + " has no generated order tables between '" + start + "' and '" + end
            + "'");
      }
      return text.substring(0, from + start.length()) + "\n\n" + content + "\n" + text.substring(to);
    }

    /** The part between the markers. */
    String of(String text) {
      int from = text.indexOf(start);
      int to = text.indexOf(end);
      return from < 0 || to < from ? "" : text.substring(from + start.length(), to);
    }
  }

  static final Region README_TABLES = new Region("<!-- " + NOTICE + " -->", "<!-- " + END + " -->");
  static final Region INDEX_TABLES = new Region("{/* " + NOTICE + " */}", "{/* " + END + " */}");

  /** The order tables, under headings of this level, with links under this prefix. */
  static String tables(String heading, String linkPrefix) {
    StringBuilder out = new StringBuilder();
    out.append(heading).append(" Combination orders\n\n");
    out.append("| Order | Domains | Each step |\n|-------|---------|-----------|\n");
    rows(out, SupportModel.Kind.COMBINATION, linkPrefix);
    out.append("\n").append(heading).append(" Permutation orders\n\n");
    out.append("| Order | Domains and lengths | Each step |\n|-------|---------------------|-----------|\n");
    rows(out, SupportModel.Kind.PERMUTATION, linkPrefix);
    return out.toString();
  }

  private static void rows(StringBuilder out, SupportModel.Kind kind, String linkPrefix) {
    for(SupportModel.Entry entry : SupportModel.entries(kind)) {
      out.append("| [`").append(entry.key().name()).append("`](").append(linkPrefix).append(entry.page())
          .append("/)").append(entry.isDefault() ? " (default)" : "").append(" | ").append(domainsText(entry))
          .append(" | ").append(entry.stepText()).append(" |\n");
    }
  }

  /** The Domains column for an order. */
  static String domainsText(SupportModel.Entry entry) {
    String text = entry.domains().table;
    if(entry.sizeLimit() == SupportModel.SizeLimit.LONG_MAX_VALUE) {
      text += ", up to `Long.MAX_VALUE` results";
    }
    return text;
  }

  /** The claims of every order, as JSON for the site. */
  static String claims() {
    StringBuilder out = new StringBuilder("{\n");
    List<SupportModel.Entry> entries = SupportModel.ENTRIES;
    for(int i = 0; i < entries.size(); i++) {
      SupportModel.Entry entry = entries.get(i);
      out.append("  ").append(string(entry.name())).append(": {\n");
      field(out, "kind", string(entry.kind().key));
      field(out, "order", string(entry.key().name()));
      field(out, "class", string(entry.implementation().getSimpleName()));
      field(out, "page", string(BASE + entry.page() + "/"));
      field(out, "default", String.valueOf(entry.isDefault()));
      field(out, "domains", string(entry.domains().name()));
      field(out, "domainsRule", string(entry.domains().rule));
      field(out, "domainsText", string(domainsText(entry).replace("`", "")));
      field(out, "mostResults",
          entry.sizeLimit().most == null ? "null" : string(entry.sizeLimit().most.toString()));
      field(out, "step", string(entry.step().name()));
      field(out, "stepRule", string(entry.step().rule));
      field(out, "stepText", string(entry.stepText()));
      field(out, "mostChangesPerStep", entry.step().most == null ? "null" : entry.step().most.toString());
      field(out, "grayCode", String.valueOf(entry.step().grayCode()));
      field(out, "sequenceOracle", string(entry.sequence().name()));
      field(out, "first", entry.first() == SupportModel.Endpoint.NONE ? "null" : string(entry.first().name()));
      field(out, "last", entry.last() == SupportModel.Endpoint.NONE ? "null" : string(entry.last().name()));
      out.append("    \"cost\": ").append(string(entry.cost())).append("\n");
      out.append(i + 1 < entries.size() ? "  },\n" : "  }\n");
    }
    return out.append("}\n").toString();
  }

  private static void field(StringBuilder out, String name, String value) {
    out.append("    ").append(string(name)).append(": ").append(value).append(",\n");
  }

  private static String string(String s) {
    return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
  }

  /**
   * Every generated file, by its path from the repository root, as it should be: the
   * current file with its generated part replaced, or the whole file.
   */
  static Map<String, String> expected(Path root) throws IOException {
    Map<String, String> files = new LinkedHashMap<String, String>();
    files.put(README, README_TABLES.splice(read(root, README), tables("###", SITE + BASE), README));
    files.put(ORDER_INDEX, INDEX_TABLES.splice(read(root, ORDER_INDEX), tables("##", BASE), ORDER_INDEX));
    files.put(CLAIMS, claims());
    return files;
  }

  static String read(Path root, String file) throws IOException {
    Path path = root.resolve(file);
    return Files.isRegularFile(path) ? Files.readString(path, StandardCharsets.UTF_8) : "";
  }

  /** The root of the repository, the directory with README.md and the library's POM. */
  static Path root() {
    for(Path dir = Paths.get("").toAbsolutePath(); dir != null; dir = dir.getParent()) {
      if(Files.isRegularFile(dir.resolve("README.md")) && Files.isRegularFile(dir.resolve("combinatorics/pom.xml"))) {
        return dir;
      }
    }
    throw new IllegalStateException("README.md not found above " + Paths.get("").toAbsolutePath());
  }

  /** Writes the generated files that differ, and names them. */
  public static void main(String[] args) throws IOException {
    Path root = root();
    for(Map.Entry<String, String> file : expected(root).entrySet()) {
      if(!file.getValue().equals(read(root, file.getKey()))) {
        Files.writeString(root.resolve(file.getKey()), file.getValue(), StandardCharsets.UTF_8);
        System.out.println("wrote " + file.getKey());
      }
    }
  }
}
