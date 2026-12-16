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

import java.io.BufferedReader;
import java.io.Console;
import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.PrintStream;
import java.io.PrintWriter;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.Callable;

import com.xiantrimble.combinatorics.Arrangement;
import com.xiantrimble.combinatorics.CombinationOrder;
import com.xiantrimble.combinatorics.Combinatoric;
import com.xiantrimble.combinatorics.Counts;
import com.xiantrimble.combinatorics.Domain;
import com.xiantrimble.combinatorics.PermutationOrder;
import com.xiantrimble.combinatorics.Selection;

import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.IVersionProvider;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Option;
import picocli.CommandLine.ParameterException;
import picocli.CommandLine.Parameters;
import picocli.CommandLine.Spec;

/**
 * The {@code comb} command: prints the combinations or permutations of a set
 * of elements.
 */
@Command(
    name = "comb",
    mixinStandardHelpOptions = true,
    versionProvider = Comb.Version.class,
    sortOptions = false,
    usageHelpAutoWidth = true,
    headerHeading = "",
    header = "Print the combinations or permutations of a set of elements.",
    synopsisHeading = "%nUsage: ",
    descriptionHeading = "%n",
    description = {
        "Prints one result per line, with the elements of each result separated by a tab, "
            + "so the output works with cut, awk, sort, xargs and other line-oriented tools.",
        "",
        "Repeat an element to let it appear more than once in a result (a multiset), or use "
            + "--repeat to let every element repeat. Results keep the order the elements were "
            + "given in.",
        "",
        "With no ELEMENT arguments, elements are read from standard input, one per line. At a "
            + "terminal, comb says so; end the list with Ctrl-D."
    },
    parameterListHeading = "%nArguments:%n",
    optionListHeading = "%nOptions:%n",
    exitCodeListHeading = "%nExit codes:%n",
    exitCodeList = {
        "0:Success.",
        "1:An error while generating results.",
        "2:Invalid arguments."
    },
    footerHeading = "%nExamples:%n",
    footer = {
        "  comb permutation a b c",
        "  comb combination -k 2 a b c d",
        "  comb c -k 2 a a b              # 'a' may appear twice",
        "  comb c -k 3 --repeat a b       # any element, any number of times",
        "  comb p -k 3 -m 2 a b c         # each element at most twice",
        "  comb p --order heap a b c      # Heap's order, one swap per result",
        "  comb p -k 2 --json x y z       # JSON Lines, one array per line",
        "  comb c -k 3 --count 1 2 3 4 5  # how many, without printing them",
        "  comb c -k 3 -n -j 1 2 3 4 5    # the same, as {\"count\":10}",
        "  ls | comb c -k 2               # elements from standard input"
    })
public final class Comb implements Callable<Integer> {

  @Spec
  CommandSpec spec;

  @Parameters(
      index = "0",
      paramLabel = "TYPE",
      converter = Type.Converter.class,
      completionCandidates = Type.Candidates.class,
      description = "combination (or c) or permutation (or p).")
  Type type;

  @Parameters(
      index = "1..*",
      paramLabel = "ELEMENT",
      description = "The elements to combine or permute.")
  List<String> elements = new ArrayList<>();

  @Option(
      names = {"-k", "--size"},
      paramLabel = "K",
      description = "Number of elements in each result. Defaults to all of the elements.")
  Integer size;

  @Option(
      names = {"-r", "--repeat"},
      description = "Let every element appear any number of times in a result, up to K.")
  boolean repeat;

  @Option(
      names = {"-m", "--max-repeat"},
      paramLabel = "N",
      description = "Let every element appear up to N times in a result, however many times "
          + "it was given.")
  Integer maxRepeat;

  @Option(
      names = {"-o", "--order"},
      paramLabel = "ORDER",
      completionCandidates = Orders.Candidates.class,
      description = "The order of the results: ${COMPLETION-CANDIDATES}. Default: "
          + "lexicographic. Not every order fits every input; comb says which ones do.")
  String order;

  @Option(
      names = {"-d", "--delimiter"},
      paramLabel = "DELIM",
      description = "Text between elements in plain output. Accepts the escapes \\t, \\n, "
          + "\\0 and \\\\. Default: \\t (tab). Not used with --json.")
  String delimiter;

  @Option(
      names = {"-j", "--json"},
      description = "Print each result as a JSON array of strings, one per line (JSON Lines). "
          + "With --count, print {\"count\":N}.")
  boolean json;

  @Option(
      names = {"-n", "--count"},
      description = "Print only the number of results.")
  boolean count;

  private final InputStream in;
  private final boolean interactive;
  private final OutputStream out;

  /**
   * Creates the command.
   *
   * @param in standard input, read when no elements are given.
   * @param out where results are written.
   */
  public Comb(InputStream in, OutputStream out) {
    this(in, false, out);
  }

  /**
   * Creates the command.
   *
   * @param in standard input, read when no elements are given.
   * @param interactive whether {@code in} is a terminal, where a person types
   *     the elements, so the command says it is waiting for them.
   * @param out where results are written.
   */
  Comb(InputStream in, boolean interactive, OutputStream out) {
    this.in = in;
    this.interactive = interactive;
    this.out = out;
  }

  /**
   * Runs the command.
   *
   * @param args the command line arguments.
   */
  public static void main(String[] args) {
    int exitCode = run(args, System.in, isTerminal(), new FileOutputStream(FileDescriptor.out), System.err);
    System.exit(exitCode);
  }

  /**
   * Whether the command runs at a terminal, so a person would type elements
   * read from standard input. Java 22 to 24 return a console even when input
   * or output is redirected, so ask that console where it can say.
   *
   * @return true if standard input and output are a terminal.
   */
  static boolean isTerminal() {
    Console console = System.console();
    if(console == null) {
      return false;
    }
    try {
      return (Boolean) Console.class.getMethod("isTerminal").invoke(console);
    } catch (ReflectiveOperationException | LinkageError e) {
      // Before Java 22 there is a console only at a terminal.
      return true;
    }
  }

  /**
   * Runs the command with the given streams and returns its exit code.
   *
   * @param args the command line arguments.
   * @param in standard input.
   * @param out standard output.
   * @param err standard error.
   * @return the exit code.
   */
  public static int run(String[] args, InputStream in, OutputStream out, PrintStream err) {
    return run(args, in, false, out, err);
  }

  /**
   * Runs the command with the given streams and returns its exit code.
   *
   * @param args the command line arguments.
   * @param in standard input.
   * @param interactive whether standard input is a terminal.
   * @param out standard output.
   * @param err standard error.
   * @return the exit code.
   */
  static int run(String[] args, InputStream in, boolean interactive, OutputStream out, PrintStream err) {
    CommandLine commandLine = new CommandLine(new Comb(in, interactive, out));
    PrintWriter errWriter = new PrintWriter(new OutputStreamWriter(err, StandardCharsets.UTF_8), true);
    commandLine.setOut(new PrintWriter(new OutputStreamWriter(out, StandardCharsets.UTF_8), true));
    commandLine.setErr(errWriter);
    commandLine.setParameterExceptionHandler((e, a) -> {
      errWriter.println("comb: " + e.getMessage());
      errWriter.println("Try 'comb --help' for more information.");
      return CommandLine.ExitCode.USAGE;
    });
    commandLine.setExecutionExceptionHandler((e, cl, parsed) -> {
      errWriter.println("comb: " + (e.getMessage() != null ? e.getMessage() : e.toString()));
      return CommandLine.ExitCode.SOFTWARE;
    });
    return commandLine.execute(args);
  }

  @Override
  public Integer call() throws IOException {
    // JSON output has its own separators, so a delimiter would be ignored.
    if(json && delimiter != null) {
      throw new ParameterException(spec.commandLine(), "use --delimiter or --json, not both");
    }
    if(elements.isEmpty() && interactive) {
      spec.commandLine().getErr().println("comb: reading elements from standard input, one per line; "
          + "end with Ctrl-D (Ctrl-Z then Enter on Windows)");
    }
    List<String> values = elements.isEmpty() ? readLines(in) : elements;
    if(values.isEmpty()) {
      throw new ParameterException(spec.commandLine(),
          "no elements given on the command line or standard input");
    }

    // Number each distinct element in the order it first appears and combine
    // the numbers. A domain keeps its values in the order they are given, so
    // results keep the order the user gave the elements, and the output text of
    // each element is encoded only once.
    Map<String, Integer> ids = new HashMap<>();
    List<String> distinct = new ArrayList<>();
    Integer[] domain = new Integer[values.size()];
    for(int i = 0; i < domain.length; i++) {
      String value = values.get(i);
      Integer id = ids.get(value);
      if(id == null) {
        id = distinct.size();
        ids.put(value, id);
        distinct.add(value);
      }
      domain[i] = id;
    }

    int k = size != null ? size : domain.length;
    if(k < 0) {
      throw new ParameterException(spec.commandLine(), "K must not be negative, but was " + k);
    }

    Domain<Integer> given = Domain.of(domain);
    if(repeat && maxRepeat != null) {
      throw new ParameterException(spec.commandLine(), "use --repeat or --max-repeat, not both");
    }
    if(maxRepeat != null) {
      if(maxRepeat < 1) {
        throw new ParameterException(spec.commandLine(), "N must be at least 1, but was " + maxRepeat);
      }
      given = given.multiplicity(maxRepeat);
    }
    else if(repeat) {
      given = given.multiplicity(Math.max(k, 1));
    }
    int[] repetitions = given.multiplicities();
    BigInteger total = type == Type.COMBINATION
        ? Counts.bigC(k, repetitions)
        : Counts.bigP(k, repetitions);

    // Check the order before deciding what to print, so a bad name or an order
    // that does not fit is an argument error whether or not there is anything
    // to list.
    checkOrder(given, k, distinct);
    try {
      if(count) {
        String text = json ? "{\"count\":" + total + "}\n" : total + "\n";
        out.write(text.getBytes(StandardCharsets.UTF_8));
        out.flush();
      }
      else if(total.signum() > 0) {
        Combinatoric<Integer> results = ordered(given, k, distinct);
        String[] tokens = distinct.toArray(new String[0]);
        ResultFormat format = json
            ? ResultFormat.json(tokens)
            : ResultFormat.plain(tokens, delimiter != null ? unescape(delimiter) : "\t");
        for(Integer[] result : results) {
          format.write(out, result);
        }
        format.flush(out);
      }
    } catch (IOException e) {
      // The reader went away, as in `comb ... | head`. Stop quietly, like other
      // Unix tools.
      if(isBrokenPipe(e)) {
        return CommandLine.ExitCode.OK;
      }
      throw e;
    }
    return CommandLine.ExitCode.OK;
  }

  /**
   * Chooses or arranges {@code k} of the elements in the order given with
   * {@code --order}, or in lexicographic order. The order is checked against
   * the input here, so a bad name or an order that does not fit is an argument
   * error, with the library's message saying which orders fit.
   */
  private Combinatoric<Integer> ordered(Domain<Integer> given, int k, List<String> elements) {
    if(type == Type.COMBINATION) {
      Selection<Integer> selection = given.choose(k);
      if(order == null) {
        return selection;
      }
      CombinationOrder chosen = parse(CombinationOrder.class);
      try {
        return selection.order(chosen);
      } catch (IllegalArgumentException | ArithmeticException e) {
        throw new ParameterException(spec.commandLine(), explain(e.getMessage(), elements));
      }
    }
    Arrangement<Integer> arrangement = given.arrange(k);
    if(order == null) {
      return arrangement;
    }
    PermutationOrder chosen = parse(PermutationOrder.class);
    try {
      return arrangement.order(chosen);
    } catch (IllegalArgumentException | ArithmeticException e) {
      throw new ParameterException(spec.commandLine(), explain(e.getMessage(), elements));
    }
  }

  /**
   * Checks the {@code --order} name and that the order fits the input, without
   * listing anything, so it runs for {@code --count} and for inputs with no
   * results too.
   */
  private void checkOrder(Domain<Integer> given, int k, List<String> elements) {
    if(order == null) {
      return;
    }
    if(type == Type.COMBINATION) {
      if(!given.choose(k).supportedOrders().contains(parse(CombinationOrder.class))) {
        ordered(given, k, elements);
      }
    }
    else if(!given.arrange(k).supportedOrders().contains(parse(PermutationOrder.class))) {
      ordered(given, k, elements);
    }
  }

  private <O extends Enum<O>> O parse(Class<O> orders) {
    try {
      return Enum.valueOf(orders, Orders.constantName(order));
    } catch (IllegalArgumentException e) {
      throw new ParameterException(spec.commandLine(), "unknown " + type.name().toLowerCase(java.util.Locale.ROOT)
          + " order '" + order + "'; choose one of: " + String.join(", ", Orders.names(type)));
    }
  }

  /**
   * Rewrites a library message about an order for the command line: order
   * constants as they are typed, and each value, which the library sees as an
   * element's number, as the element itself.
   */
  static String explain(String message, List<String> elements) {
    String result = message;
    for(Enum<?> constant : Orders.constants()) {
      result = result.replaceAll("\\b" + constant.name() + "\\b", Orders.typedName(constant));
    }
    java.util.regex.Matcher values = java.util.regex.Pattern.compile("\\bvalue (\\d+)").matcher(result);
    StringBuilder named = new StringBuilder();
    while(values.find()) {
      int id = Integer.parseInt(values.group(1));
      String element = id < elements.size() ? "'" + elements.get(id) + "'" : values.group();
      values.appendReplacement(named, java.util.regex.Matcher.quoteReplacement(element));
    }
    values.appendTail(named);
    return named.toString();
  }

  private static boolean isBrokenPipe(IOException e) {
    String message = e.getMessage();
    return message != null && (message.contains("Broken pipe") || message.contains("EPIPE"));
  }

  private static List<String> readLines(InputStream in) throws IOException {
    List<String> lines = new ArrayList<>();
    BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
    String line;
    while((line = reader.readLine()) != null) {
      if(!line.isEmpty()) {
        lines.add(line);
      }
    }
    return lines;
  }

  /**
   * Replaces the escapes {@code \t}, {@code \n}, {@code \0} and {@code \\}
   * with the characters they stand for. Any other backslash is kept as is.
   *
   * @param text the text to unescape.
   * @return the unescaped text.
   */
  static String unescape(String text) {
    StringBuilder result = new StringBuilder(text.length());
    for(int i = 0; i < text.length(); i++) {
      char c = text.charAt(i);
      if(c == '\\' && i + 1 < text.length()) {
        char next = text.charAt(i + 1);
        switch (next) {
          case 't':
            result.append('\t');
            i++;
            continue;
          case 'n':
            result.append('\n');
            i++;
            continue;
          case '0':
            result.append('\0');
            i++;
            continue;
          case '\\':
            result.append('\\');
            i++;
            continue;
          default:
            break;
        }
      }
      result.append(c);
    }
    return result.toString();
  }

  /** Reads the version from a resource written by the build. */
  static final class Version implements IVersionProvider {
    @Override
    public String[] getVersion() throws IOException {
      Properties properties = new Properties();
      try (InputStream stream = Comb.class.getResourceAsStream("/comb-version.properties")) {
        if(stream != null) {
          properties.load(stream);
        }
      }
      return new String[]{"comb " + properties.getProperty("version", "unknown")};
    }
  }
}
