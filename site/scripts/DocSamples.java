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
import java.io.ByteArrayOutputStream;
import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import jdk.jshell.DeclarationSnippet;
import jdk.jshell.EvalException;
import jdk.jshell.JShell;
import jdk.jshell.Snippet;
import jdk.jshell.SnippetEvent;
import jdk.jshell.SourceCodeAnalysis;
import jdk.jshell.UnresolvedReferenceException;

/**
 * Runs every Java sample in the README and on the site, and checks the values their comments
 * promise.
 *
 * <p>Run it from the repository root after building the library:
 *
 * <pre>
 * java --class-path combinatorics/target/classes site/scripts/DocSamples.java
 * </pre>
 *
 * <p>Each page's {@code java} code blocks run in order in one JShell, so a block can use what an
 * earlier block on the same page declared. The library and {@code java.util}, {@code
 * java.util.stream} and {@code java.math} are imported first. A sample fails if it does not
 * compile, refers to something that does not exist, or throws. Three kinds of comment are
 * checked as well:
 *
 * <ul>
 *   <li>a number, {@code true}, {@code false} or a list of arrays after a statement, {@code pairs.longSize(); // 6}, is the
 *       value of the statement, or of the variable it declares, or of what it prints;
 *   <li>a list of arrays on the line above a statement, {@code // [1, 2], [1, 3]}, is every
 *       element of the combinations or permutations that the statement gives, in order;
 *   <li>an exception on the line below a statement, {@code // IllegalArgumentException: ...},
 *       with its message continued on the comment lines after it, is what the statement throws.
 * </ul>
 *
 * <p>Pass {@code -v} to print what the samples print. The exit status is 1 if a sample fails.
 */
public class DocSamples {

  private static final Pattern FENCE = Pattern.compile("^(\\s*)```(\\S*)");
  private static final Pattern NUMBER = Pattern.compile("-?\\d[\\d,]*");
  private static final Pattern ARRAYS =
      Pattern.compile("(\\[[^\\[\\]]*\\](?:, \\[[^\\[\\]]*\\])*)(?::\\s.*)?");
  private static final Pattern THROWS = Pattern.compile("([A-Z]\\w*(?:Exception|Error)): (.*)");
  private static final Pattern DECLARATION =
      Pattern.compile("[A-Za-z_][\\w.]*(?:<.*>)?(?:\\[\\])*\\s+([a-z]\\w*)\\s*=.*");
  private static final Pattern PRINTLN = Pattern.compile("System\\.out\\.println\\((.*)\\);");

  private static final String PRELUDE = """
      import com.xiantrimble.combinatorics.*;
      import java.math.*;
      import java.util.*;
      import java.util.stream.*;
      String sample$show(Object value) {
        if (value instanceof Combinatoric<?> list) {
          StringJoiner joiner = new StringJoiner(", ");
          for (Object[] element : list) {
            joiner.add(Arrays.deepToString(element));
          }
          return joiner.toString();
        }
        String shown = Arrays.deepToString(new Object[] {value});
        return shown.substring(1, shown.length() - 1);
      }
      void sample$expect(String where, String expected, Object actual) {
        String shown = sample$show(actual);
        if (!shown.equals(expected)) {
          throw new AssertionError(where + ": the comment says " + expected + " but it is " + shown);
        }
      }
      void sample$expectThrows(String where, String type, String message, Runnable statement) {
        try {
          statement.run();
        } catch (RuntimeException e) {
          String thrown = e.getClass().getSimpleName() + ": " + e.getMessage();
          if (!thrown.equals(type + ": " + message)) {
            throw new AssertionError(where + ": the comment says " + type + ": " + message + " but it threw " + thrown);
          }
          return;
        }
        throw new AssertionError(where + ": the comment says " + type + " but nothing was thrown");
      }
      """;

  /** A fenced Java code block: its file, the line of its first code line, and its lines. */
  record Block(Path file, int firstLine, List<String> lines) {
  }

  public static void main(String[] args) {
    try {
      System.exit(check(args) ? 0 : 1);
    } catch (IOException | RuntimeException e) {
      // JShell may have moved System.err, so print to the file descriptor.
      e.printStackTrace(new PrintStream(new FileOutputStream(FileDescriptor.err), true));
      System.exit(2);
    }
  }

  /** Runs the samples under the root named in {@code args}, and returns true if all work. */
  static boolean check(String[] args) throws IOException {
    boolean verbose = false;
    Path root = Paths.get("");
    for (String arg : args) {
      if (arg.equals("-v")) {
        verbose = true;
      } else {
        root = Paths.get(arg);
      }
    }
    List<Path> pages = new ArrayList<>();
    pages.add(root.resolve("README.md"));
    try (Stream<Path> docs = Files.walk(root.resolve("site/src/content/docs"))) {
      pages.addAll(docs.filter(p -> p.toString().endsWith(".md") || p.toString().endsWith(".mdx"))
          .sorted()
          .collect(Collectors.toList()));
    }

    // JShell's local engine redirects System.out and System.err, so report to the file descriptor.
    PrintStream report = new PrintStream(new FileOutputStream(FileDescriptor.out), true);
    PrintStream err = System.err;
    ByteArrayOutputStream printed = new ByteArrayOutputStream();
    List<String> failures = new ArrayList<>();
    int blocks = 0;
    int checks = 0;
    for (Path page : pages) {
      List<Block> pageBlocks = blocks(root.relativize(page), Files.readAllLines(page));
      if (pageBlocks.isEmpty()) {
        continue;
      }
      printed.reset();
      PrintStream capture = new PrintStream(printed, true);
      System.setOut(capture);
      try (JShell shell = JShell.builder()
          .executionEngine("local")
          .out(capture)
          .err(capture)
          .build()) {
        shell.addToClasspath(System.getProperty("java.class.path"));
        run(shell, PRELUDE, root.relativize(page) + " (prelude)", 1, failures);
        for (Block block : pageBlocks) {
          List<String> lines = new ArrayList<>(block.lines());
          checks += addChecks(block, lines);
          run(shell, String.join("\n", lines) + "\n", block.file().toString(), block.firstLine(), failures);
          blocks++;
        }
      } finally {
        System.setOut(report);
        System.setErr(err);
      }
      if (verbose) {
        report.println("== " + root.relativize(page));
        report.print(printed);
      }
    }
    for (String failure : failures) {
      report.println("FAIL " + failure);
    }
    report.println(blocks + " samples, " + checks + " checked comments, " + failures.size() + " failures");
    return failures.isEmpty();
  }

  /** The {@code java} code blocks of a page, with their common indentation removed. */
  static List<Block> blocks(Path file, List<String> lines) {
    List<Block> result = new ArrayList<>();
    for (int i = 0; i < lines.size(); i++) {
      Matcher open = FENCE.matcher(lines.get(i));
      if (!open.matches() && !open.lookingAt()) {
        continue;
      }
      int indent = open.group(1).length();
      int end = i + 1;
      while (end < lines.size() && !lines.get(end).trim().startsWith("```")) {
        end++;
      }
      if (open.group(2).equals("java")) {
        List<String> code = new ArrayList<>();
        for (String line : lines.subList(i + 1, end)) {
          code.add(line.length() >= indent && line.substring(0, indent).isBlank() ? line.substring(indent) : line.strip());
        }
        result.add(new Block(file, i + 2, code));
      }
      i = end;
    }
    return result;
  }

  /**
   * Rewrites the lines of a block in place, keeping their number, so that the values its comments
   * promise are checked. Returns the number of checks added.
   */
  static int addChecks(Block block, List<String> lines) {
    int checks = 0;
    for (int i = 0; i < lines.size(); i++) {
      String where = block.file() + ":" + (block.firstLine() + i);
      String code = code(lines.get(i));
      String comment = comment(lines.get(i));
      if (code.isEmpty() || !startsStatement(lines, i)) {
        continue;
      }
      // A value after the statement, on the same line.
      if (comment != null && code.endsWith(";")) {
        String expected = expected(comment);
        if (expected != null) {
          lines.set(i, check(code, where, expected));
          checks++;
          continue;
        }
      }
      // An exception on the comment lines below.
      if (code.endsWith(";") && i + 1 < lines.size() && code(lines.get(i + 1)).isEmpty()) {
        String below = comment(lines.get(i + 1));
        Matcher thrown = below == null ? null : THROWS.matcher(below);
        if (thrown != null && thrown.matches()) {
          StringBuilder message = new StringBuilder(thrown.group(2));
          for (int j = i + 2; j < lines.size() && code(lines.get(j)).isEmpty() && comment(lines.get(j)) != null; j++) {
            message.append(' ').append(comment(lines.get(j)));
          }
          lines.set(i, "sample$expectThrows(" + quote(where) + ", " + quote(thrown.group(1)) + ", "
              + quote(message.toString()) + ", () -> { " + code + " });");
          checks++;
          continue;
        }
      }
      // Every element, on the comment lines above.
      String elements = null;
      int commentLine = -1;
      for (int j = i - 1; j >= 0 && code(lines.get(j)).isEmpty() && comment(lines.get(j)) != null; j--) {
        Matcher arrays = ARRAYS.matcher(comment(lines.get(j)));
        if (arrays.matches()) {
          elements = arrays.group(1);
          commentLine = j;
        }
      }
      if (elements != null) {
        int last = i;
        while (last < lines.size() && !code(lines.get(last)).endsWith(";")) {
          last++;
        }
        String at = block.file() + ":" + (block.firstLine() + commentLine);
        Matcher declaration = DECLARATION.matcher(code);
        if (declaration.matches()) {
          lines.set(last, lines.get(last) + " sample$expect(" + quote(at) + ", " + quote(elements) + ", "
              + declaration.group(1) + ");");
        } else if (last == i) {
          lines.set(i, check(code, at, elements));
        } else {
          throw new IllegalStateException(at + ": a list of elements above a statement that is not a declaration");
        }
        checks++;
      }
    }
    return checks;
  }

  /** The statement {@code code}, with a check that its value is {@code expected}. */
  private static String check(String code, String where, String expected) {
    String statement = code.substring(0, code.length() - 1).strip();
    Matcher declaration = DECLARATION.matcher(code);
    Matcher println = PRINTLN.matcher(code);
    if (println.matches()) {
      return "sample$expect(" + quote(where) + ", " + quote(expected) + ", " + println.group(1) + ");";
    }
    if (declaration.matches()) {
      return code + " sample$expect(" + quote(where) + ", " + quote(expected) + ", " + declaration.group(1) + ");";
    }
    return "sample$expect(" + quote(where) + ", " + quote(expected) + ", " + statement + ");";
  }

  /** The value a comment promises, or null if it promises none. */
  private static String expected(String comment) {
    if (NUMBER.matcher(comment).matches() || comment.equals("true") || comment.equals("false")) {
      return comment.replace(",", "");
    }
    Matcher arrays = ARRAYS.matcher(comment);
    return arrays.matches() ? arrays.group(1) : null;
  }

  /** True if line {@code i} starts a statement rather than continuing one. */
  private static boolean startsStatement(List<String> lines, int i) {
    String code = code(lines.get(i));
    if (code.startsWith(".") || code.startsWith("}") || code.startsWith(")")) {
      return false;
    }
    for (int j = i - 1; j >= 0; j--) {
      String before = code(lines.get(j));
      if (!before.isEmpty()) {
        return before.endsWith(";") || before.endsWith("{") || before.endsWith("}");
      }
    }
    return true;
  }

  /** The code of a line, without its comment, stripped. */
  static String code(String line) {
    int at = commentStart(line);
    return (at < 0 ? line : line.substring(0, at)).strip();
  }

  /** The text of a line's {@code //} comment, stripped, or null if it has none. */
  static String comment(String line) {
    int at = commentStart(line);
    return at < 0 ? null : line.substring(at + 2).strip();
  }

  private static int commentStart(String line) {
    boolean inString = false;
    for (int i = 0; i + 1 < line.length(); i++) {
      char c = line.charAt(i);
      if (inString && c == '\\') {
        i++;
      } else if (c == '"') {
        inString = !inString;
      } else if (!inString && c == '/' && line.charAt(i + 1) == '/') {
        return i;
      }
    }
    return -1;
  }

  private static String quote(String text) {
    return "\"" + text.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
  }

  /** Evaluates source snippet by snippet, adding a failure for each that does not work. */
  static void run(JShell shell, String source, String file, int firstLine, List<String> failures) {
    SourceCodeAnalysis analysis = shell.sourceCodeAnalysis();
    String remaining = source;
    while (!remaining.isBlank()) {
      int line = firstLine + newlines(source, source.length() - remaining.length() + leading(remaining));
      SourceCodeAnalysis.CompletionInfo info = analysis.analyzeCompletion(remaining);
      if (!info.completeness().isComplete()) {
        failures.add(file + ":" + line + ": incomplete code: " + remaining.strip());
        return;
      }
      remaining = info.remaining();
      for (SnippetEvent event : shell.eval(info.source())) {
        String where = file + ":" + line;
        if (event.exception() instanceof EvalException e) {
          String message = e.getMessage();
          failures.add(e.getExceptionClassName().equals("java.lang.AssertionError")
              ? message
              : where + ": throws " + e.getExceptionClassName() + ": " + message);
        } else if (event.exception() instanceof UnresolvedReferenceException e) {
          failures.add(where + ": uses something undefined: " + e.getSnippet().source().strip());
        } else if (event.exception() != null) {
          failures.add(where + ": " + event.exception());
        }
        Snippet.Status status = event.status();
        if (event.causeSnippet() == null && status != Snippet.Status.VALID && status != Snippet.Status.OVERWRITTEN) {
          StringBuilder problem = new StringBuilder(where + ": " + status + " " + event.snippet().source().strip());
          shell.diagnostics(event.snippet()).forEach(d -> problem.append("\n    ").append(d.getMessage(null)));
          if (event.snippet() instanceof DeclarationSnippet declaration) {
            shell.unresolvedDependencies(declaration).forEach(d -> problem.append("\n    cannot find ").append(d));
          }
          failures.add(problem.toString());
        }
      }
    }
  }

  private static int leading(String text) {
    int i = 0;
    while (i < text.length() && Character.isWhitespace(text.charAt(i))) {
      i++;
    }
    return i;
  }

  private static int newlines(String text, int end) {
    int count = 0;
    for (int i = 0; i < end && i < text.length(); i++) {
      if (text.charAt(i) == '\n') {
        count++;
      }
    }
    return count;
  }
}
