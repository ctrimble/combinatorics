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
import static org.junit.jupiter.api.Assertions.assertFalse;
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
  void delimiterAndJsonCannotBeCombined() {
    for(Result result : List.of(
        run("c", "-k", "2", "-j", "-d", ",", "a", "b", "c"),
        run("c", "--delimiter", "\\t", "--json", "a", "b"))) {
      assertEquals(2, result.exitCode());
      assertEquals("", result.out());
      assertTrue(result.err().contains("use --delimiter or --json, not both"), result.err());
    }
  }

  @Test
  void elementsAreReadFromStandardInputWhenNoneAreGiven() {
    Result result = runWithInput("one\ntwo\r\n\nthree\n", "c", "-k", "2");
    assertEquals(0, result.exitCode());
    assertEquals("one\ttwo\none\tthree\ntwo\tthree\n", result.out());
  }

  @Test
  void aTerminalGetsAHintBeforeElementsAreRead() {
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    ByteArrayOutputStream err = new ByteArrayOutputStream();
    int code = Comb.run(new String[] {"c", "-k", "2"},
        new ByteArrayInputStream("x\ny\n".getBytes(StandardCharsets.UTF_8)), true, out,
        new PrintStream(err, true, StandardCharsets.UTF_8));
    assertEquals(0, code);
    assertEquals("x\ty\n", out.toString(StandardCharsets.UTF_8));
    String hint = err.toString(StandardCharsets.UTF_8);
    assertTrue(hint.startsWith("comb: reading elements from standard input"), hint);
    assertEquals(1, hint.lines().count(), hint);
  }

  @Test
  void pipedInputAndGivenElementsGetNoHint() {
    Result piped = runWithInput("x\ny\n", "c", "-k", "2");
    assertEquals("x\ty\n", piped.out());
    assertEquals("", piped.err());

    ByteArrayOutputStream out = new ByteArrayOutputStream();
    ByteArrayOutputStream err = new ByteArrayOutputStream();
    Comb.run(new String[] {"c", "x", "y"}, new ByteArrayInputStream(new byte[0]), true, out,
        new PrintStream(err, true, StandardCharsets.UTF_8));
    assertEquals("x\ty\n", out.toString(StandardCharsets.UTF_8));
    assertEquals("", err.toString(StandardCharsets.UTF_8));
  }

  @Test
  void testsDoNotRunAtATerminal() {
    // Maven and IDEs give the test JVM piped standard input and output.
    assertFalse(Comb.isTerminal());
  }

  @Test
  void countPrintsTheNumberOfResults() {
    assertEquals("10\n", run("c", "-k", "3", "--count", "1", "2", "3", "4", "5").out());
    assertEquals("60\n", run("p", "-k", "3", "-n", "1", "2", "3", "4", "5").out());
    assertEquals("3\n", run("p", "-n", "a", "a", "b").out());
  }

  @Test
  void countWithJsonPrintsAJsonObject() {
    Result result = run("c", "-k", "3", "--count", "--json", "1", "2", "3", "4", "5");
    assertEquals(0, result.exitCode());
    assertEquals("{\"count\":10}\n", result.out());
    assertEquals("{\"count\":0}\n", run("c", "-k", "4", "-n", "-j", "a", "b", "c").out());
    String[] args = new String[24];
    args[0] = "p";
    args[1] = "-n";
    args[2] = "-j";
    for(int i = 0; i < 21; i++) {
      args[i + 3] = Integer.toString(i);
    }
    assertEquals("{\"count\":51090942171709440000}\n", run(args).out());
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
  void streamsCollectionsLargerThanTheLibraryCanIndex() {
    // 21 distinct values have 51090942171709440000 arrangements, more than
    // Long.MAX_VALUE. The command still prints them, in order, until the
    // reader goes away, as with `comb p 0 1 ... 20 | head`.
    String[] args = new String[22];
    args[0] = "p";
    for(int i = 0; i < 21; i++) {
      args[i + 1] = Integer.toString(i);
    }
    ClosingOutput out = new ClosingOutput(64 * 1024);
    ByteArrayOutputStream err = new ByteArrayOutputStream();
    int code = Comb.run(args, new ByteArrayInputStream(new byte[0]), out,
        new PrintStream(err, true, StandardCharsets.UTF_8));
    assertEquals(0, code);
    assertEquals("", err.toString(StandardCharsets.UTF_8));
    List<String> lines = Arrays.asList(out.written().split("\n"));
    assertTrue(lines.size() > 1000, "only " + lines.size() + " lines");
    assertEquals("0\t1\t2\t3\t4\t5\t6\t7\t8\t9\t10\t11\t12\t13\t14\t15\t16\t17\t18\t19\t20", lines.get(0));
    assertEquals("0\t1\t2\t3\t4\t5\t6\t7\t8\t9\t10\t11\t12\t13\t14\t15\t16\t17\t18\t20\t19", lines.get(1));
  }

  @Test
  void repeatLetsEveryElementRepeatUpToK() {
    Result result = run("c", "-k", "3", "--repeat", "a", "b");
    assertEquals(0, result.exitCode());
    assertEquals("a\ta\ta\na\ta\tb\na\tb\tb\nb\tb\tb\n", result.out());
    assertEquals("27\n", run("p", "-k", "3", "-r", "-n", "a", "b", "c").out());
  }

  @Test
  void maxRepeatSetsHowOftenEveryElementMayAppear() {
    assertEquals("24\n", run("p", "-k", "3", "--max-repeat", "2", "-n", "a", "b", "c").out());
    assertEquals(24, run("p", "-k", "3", "-m", "2", "a", "b", "c").lines().size());
    assertEquals("a\tb\n", run("c", "-k", "2", "-m", "1", "a", "a", "b").out());
  }

  @Test
  void repeatAndMaxRepeatCannotBeCombined() {
    Result result = run("c", "-k", "2", "-r", "-m", "2", "a", "b");
    assertEquals(2, result.exitCode());
    assertTrue(result.err().contains("use --repeat or --max-repeat, not both"), result.err());
  }

  @Test
  void maxRepeatMustBePositive() {
    Result result = run("c", "-k", "2", "-m", "0", "a", "b");
    assertEquals(2, result.exitCode());
    assertTrue(result.err().contains("N must be at least 1, but was 0"), result.err());
  }

  @Test
  void orderChoosesTheOrderOfTheResults() {
    Result heap = run("p", "--order", "heap", "a", "b", "c");
    assertEquals(0, heap.exitCode());
    assertEquals("a\tb\tc\nb\ta\tc\nc\ta\tb\na\tc\tb\nb\tc\ta\nc\tb\ta\n", heap.out());
    assertEquals("c\td\na\td\nb\td\nb\tc\na\tc\na\tb\n",
        run("c", "-k", "2", "-o", "chase", "a", "b", "c", "d").out());
  }

  @Test
  void orderNamesIgnoreCaseAndAcceptHyphens() {
    assertEquals("a\tb\tc\na\tc\tb\nc\ta\tb\nc\tb\ta\nb\tc\ta\nb\ta\tc\n",
        run("p", "--order", "Steinhaus-Johnson-Trotter", "a", "b", "c").out());
  }

  @Test
  void orderNamesAreSpelledWithHyphensAndAcceptUnderscores() {
    assertEquals(run("p", "--order", "steinhaus-johnson-trotter", "a", "b", "c").out(),
        run("p", "--order", "steinhaus_johnson_trotter", "a", "b", "c").out());
    assertEquals(run("c", "-k", "2", "-o", "revolving-door", "a", "b", "c").out(),
        run("c", "-k", "2", "-o", "REVOLVING_DOOR", "a", "b", "c").out());

    Result unknown = run("c", "--order", "bogus", "a", "b");
    assertTrue(unknown.err().contains("revolving-door, cool-lex, chase, eades-mckay"), unknown.err());
    Result unfit = run("p", "--order", "steinhaus_johnson_trotter", "a", "a", "b");
    assertTrue(unfit.err().contains("steinhaus-johnson-trotter needs values that do not repeat"), unfit.err());
    Result help = run("--help");
    assertTrue(help.out().contains("steinhaus-johnson-trotter"), help.out());
    for(Result result : List.of(unknown, unfit, help)) {
      String text = result.out() + result.err();
      for(String underscored : List.of("revolving_door", "cool_lex", "eades_mckay", "myrvold_ruskey",
          "multiset_swap", "steinhaus_johnson_trotter", "two_change")) {
        assertFalse(text.contains(underscored), text);
      }
    }
  }

  @Test
  void unknownOrderIsAnArgumentError() {
    Result result = run("p", "--order", "bogus", "a", "b", "c");
    assertEquals(2, result.exitCode());
    assertEquals("", result.out());
    assertTrue(result.err().contains("unknown permutation order 'bogus'; choose one of: lexicographic"), result.err());
    assertTrue(result.err().contains("heap"), result.err());
  }

  @Test
  void orderIsCheckedWhenThereIsNothingToList() {
    Result listed = run("c", "-k", "5", "--order", "bogus", "a", "b");
    Result counted = run("c", "-k", "5", "--order", "bogus", "-n", "a", "b");
    assertEquals(2, listed.exitCode());
    assertEquals("", listed.out());
    assertTrue(listed.err().contains("unknown combination order 'bogus'"), listed.err());
    assertEquals(counted.exitCode(), listed.exitCode());
    assertEquals(counted.err(), listed.err());

    Result unfit = run("p", "-k", "4", "--order", "heap", "a", "a", "b");
    assertEquals(2, unfit.exitCode());
    assertEquals("", unfit.out());
    assertTrue(unfit.err().contains("heap needs values that do not repeat"), unfit.err());
  }

  @Test
  void orderThatDoesNotFitTheElementsIsAnArgumentError() {
    for(Result result : List.of(
        run("p", "--order", "heap", "a", "a", "b"),
        run("p", "--order", "heap", "-n", "a", "a", "b"))) {
      assertEquals(2, result.exitCode());
      assertEquals("", result.out());
      assertTrue(result.err().contains("heap needs values that do not repeat, but 'a' appears 2 times"), result.err());
      assertTrue(result.err().contains("multiset-swap"), result.err());
    }
  }

  @Test
  void orderThatCannotRankThatManyIsRejectedEvenWhenCounting() {
    String[] args = new String[25];
    args[0] = "p";
    args[1] = "--order";
    args[2] = "two_change";
    args[3] = "-n";
    for(int i = 0; i < 21; i++) {
      args[i + 4] = Integer.toString(i);
    }
    Result count = run(args);
    assertEquals(2, count.exitCode());
    assertTrue(count.err().contains("51090942171709440000"), count.err());
    assertTrue(count.err().contains("lexicographic"), count.err());

    String[] list = new String[24];
    list[0] = "p";
    list[1] = "--order";
    list[2] = "two_change";
    for(int i = 0; i < 21; i++) {
      list[i + 3] = Integer.toString(i);
    }
    Result result = run(list);
    assertEquals(2, result.exitCode());
    assertTrue(result.err().contains("lexicographic"), result.err());
  }

  /** Accepts a set number of bytes, then fails as a closed pipe does. */
  static final class ClosingOutput extends java.io.OutputStream {
    private final ByteArrayOutputStream accepted = new ByteArrayOutputStream();
    private final int limit;

    ClosingOutput(int limit) {
      this.limit = limit;
    }

    @Override
    public void write(int b) throws java.io.IOException {
      write(new byte[] {(byte) b}, 0, 1);
    }

    @Override
    public void write(byte[] b, int off, int len) throws java.io.IOException {
      if(accepted.size() + len > limit) {
        throw new java.io.IOException("Broken pipe");
      }
      accepted.write(b, off, len);
    }

    String written() {
      return accepted.toString(StandardCharsets.UTF_8);
    }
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
