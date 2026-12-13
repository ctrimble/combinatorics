/*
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
package com.xiantrimble.combinatorics.cli;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CombTest {

  /** The result of one run of the command. */
  record Result(int exitCode, String out, String err) {
    List<String> lines() {
      return out.isEmpty() ? List.of() : Arrays.asList(out.split("\n"));
    }
  }

  static Result runWithInput(String stdin, String... args) {
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    ByteArrayOutputStream err = new ByteArrayOutputStream();
    int code = Comb.run(args,
        new ByteArrayInputStream(stdin.getBytes(StandardCharsets.UTF_8)),
        out,
        new PrintStream(err, true, StandardCharsets.UTF_8));
    return new Result(code, out.toString(StandardCharsets.UTF_8), err.toString(StandardCharsets.UTF_8));
  }

  static Result run(String... args) {
    return runWithInput("", args);
  }

  @Test
  void combinationsAreTabSeparatedOnePerLine() {
    Result result = run("combination", "-k", "2", "a", "b", "c");
    assertEquals(0, result.exitCode());
    assertEquals("a\tb\na\tc\nb\tc\n", result.out());
    assertEquals("", result.err());
  }

  @Test
  void permutationsDefaultToAllElements() {
    Result result = run("permutation", "a", "b", "c");
    assertEquals(0, result.exitCode());
    assertEquals(6, result.lines().size());
    assertEquals(6, new HashSet<>(result.lines()).size());
    for(String line : result.lines()) {
      String[] fields = line.split("\t");
      Arrays.sort(fields);
      assertEquals("[a, b, c]", Arrays.toString(fields));
    }
  }

  @ParameterizedTest
  @CsvSource({"c", "comb", "combinations", "COMBINATION", "C"})
  void combinationAliases(String type) {
    assertEquals("x\ty\n", run(type, "x", "y").out());
  }

  @ParameterizedTest
  @CsvSource({"p", "perm", "permutations", "Permutation"})
  void permutationAliases(String type) {
    assertEquals(2, run(type, "x", "y").lines().size());
  }

  @Test
  void resultsKeepTheOrderTheElementsWereGivenIn() {
    assertEquals("zebra\tapple\nzebra\tmango\napple\tmango\n",
        run("c", "-k", "2", "zebra", "apple", "mango").out());
  }

  @Test
  void repeatedElementsMayBeUsedMoreThanOnce() {
    assertEquals("a\ta\na\tb\n", run("c", "-k", "2", "a", "a", "b").out());
    Result permutations = run("p", "a", "a", "b");
    assertEquals(new HashSet<>(List.of("a\ta\tb", "a\tb\ta", "b\ta\ta")),
        new HashSet<>(permutations.lines()));
    assertEquals(3, permutations.lines().size());
  }

  @Test
  void jsonPrintsOneArrayPerLine() {
    Result result = run("c", "-k", "2", "--json", "a", "b", "c");
    assertEquals("[\"a\",\"b\"]\n[\"a\",\"c\"]\n[\"b\",\"c\"]\n", result.out());
  }

  @Test
  void jsonEscapesElements() {
    assertEquals("[\"say \\\"hi\\\"\",\"tab\\there\"]\n",
        run("c", "-j", "say \"hi\"", "tab\there").out());
  }

  @Test
  void unicodeElementsAreWrittenAsUtf8() {
    assertEquals("é\t☃\n", run("c", "é", "☃").out());
  }

  @Test
  void delimiterCanBeChanged() {
    assertEquals("a,b\na,c\nb,c\n", run("c", "-k", "2", "-d", ",", "a", "b", "c").out());
    assertEquals("a b\n", run("c", "--delimiter", " ", "a", "b").out());
  }

  @Test
  void delimiterAcceptsEscapes() {
    assertEquals("a\0b\n", run("c", "-d", "\\0", "a", "b").out());
    assertEquals("a\tb\n", run("c", "-d", "\\t", "a", "b").out());
    assertEquals("a\\b\n", run("c", "-d", "\\\\", "a", "b").out());
    assertEquals("a\\xb\n", run("c", "-d", "\\x", "a", "b").out());
  }

  @Test
  void elementsAreReadFromStandardInputWhenNoneAreGiven() {
    Result result = runWithInput("one\ntwo\r\n\nthree\n", "c", "-k", "2");
    assertEquals(0, result.exitCode());
    assertEquals("one\ttwo\none\tthree\ntwo\tthree\n", result.out());
  }

  @Test
  void countPrintsTheNumberOfResults() {
    assertEquals("10\n", run("c", "-k", "3", "--count", "1", "2", "3", "4", "5").out());
    assertEquals("60\n", run("p", "-k", "3", "-n", "1", "2", "3", "4", "5").out());
    assertEquals("3\n", run("p", "-n", "a", "a", "b").out());
  }

  @Test
  void countIsExactBeyondTheRangeOfALong() {
    String[] args = new String[23];
    args[0] = "p";
    args[1] = "-n";
    for(int i = 0; i < 21; i++) {
      args[i + 2] = Integer.toString(i);
    }
    assertEquals("51090942171709440000\n", run(args).out());
  }

  @Test
  void refusesToGenerateMoreResultsThanTheLibraryCanIndex() {
    String[] args = new String[22];
    args[0] = "p";
    for(int i = 0; i < 21; i++) {
      args[i + 1] = Integer.toString(i);
    }
    Result result = run(args);
    assertEquals(1, result.exitCode());
    assertEquals("", result.out());
    assertTrue(result.err().startsWith("comb: there are 51090942171709440000 results"), result.err());
  }

  @Test
  void sizeLargerThanTheElementsGivesNoResults() {
    Result result = run("p", "-k", "4", "a", "b", "c");
    assertEquals(0, result.exitCode());
    assertEquals("", result.out());
    assertEquals("0\n", run("c", "-k", "4", "-n", "a", "b", "c").out());
  }

  @Test
  void sizeZeroGivesOneEmptyResult() {
    assertEquals("\n", run("c", "-k", "0", "a", "b").out());
    assertEquals("[]\n", run("p", "-k", "0", "-j", "a", "b").out());
  }

  @Test
  void negativeSizeIsAUsageError() {
    Result result = run("c", "-k", "-1", "a");
    assertEquals(2, result.exitCode());
    assertTrue(result.err().contains("K must not be negative"), result.err());
  }

  @Test
  void unknownTypeIsAUsageError() {
    Result result = run("arrangement", "a", "b");
    assertEquals(2, result.exitCode());
    assertTrue(result.err().contains("unknown type 'arrangement'"), result.err());
    assertTrue(result.err().contains("Try 'comb --help'"), result.err());
  }

  @Test
  void missingTypeIsAUsageError() {
    assertEquals(2, run().exitCode());
  }

  @Test
  void noElementsIsAUsageError() {
    Result result = runWithInput("", "c");
    assertEquals(2, result.exitCode());
    assertTrue(result.err().contains("no elements given"), result.err());
  }

  @Test
  void helpAndVersion() {
    Result help = run("--help");
    assertEquals(0, help.exitCode());
    assertTrue(help.out().contains("Usage: comb"), help.out());
    Result version = run("--version");
    assertEquals(0, version.exitCode());
    assertTrue(version.out().startsWith("comb "), version.out());
  }
}
