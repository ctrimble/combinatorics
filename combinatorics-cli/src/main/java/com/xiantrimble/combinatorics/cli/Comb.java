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

import com.xiantrimble.combinatorics.Combinatoric;
import com.xiantrimble.combinatorics.CombinatoricFactory;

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
        "Repeat an element to let it appear more than once in a result (a multiset). "
            + "Results keep the order the elements were given in.",
        "",
        "With no ELEMENT arguments, elements are read from standard input, one per line."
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
        "  comb p -k 2 --json x y z       # JSON Lines, one array per line",
        "  comb c -k 3 --count 1 2 3 4 5  # how many, without printing them",
        "  ls | comb c -k 2               # elements from standard input"
    })
public final class Comb implements Callable<Integer> {

  /** The library indexes results with a long, so it can generate at most this many. */
  static final BigInteger MAX_RESULTS = BigInteger.valueOf(Long.MAX_VALUE);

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
      names = {"-d", "--delimiter"},
      paramLabel = "DELIM",
      defaultValue = "\\t",
      description = "Text between elements in plain output. Accepts the escapes \\t, \\n, "
          + "\\0 and \\\\. Default: \\t (tab).")
  String delimiter;

  @Option(
      names = {"-j", "--json"},
      description = "Print each result as a JSON array of strings, one per line (JSON Lines).")
  boolean json;

  @Option(
      names = {"-n", "--count"},
      description = "Print only the number of results.")
  boolean count;

  private final InputStream in;
  private final OutputStream out;

  /**
   * Creates the command.
   *
   * @param in standard input, read when no elements are given.
   * @param out where results are written.
   */
  public Comb(InputStream in, OutputStream out) {
    this.in = in;
    this.out = out;
  }

  /**
   * Runs the command.
   *
   * @param args the command line arguments.
   */
  public static void main(String[] args) {
    int exitCode = run(args, System.in, new FileOutputStream(FileDescriptor.out), System.err);
    System.exit(exitCode);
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
    CommandLine commandLine = new CommandLine(new Comb(in, out));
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
    List<String> values = elements.isEmpty() ? readLines(in) : elements;
    if(values.isEmpty()) {
      throw new ParameterException(spec.commandLine(),
          "no elements given on the command line or standard input");
    }

    // Number each distinct element in the order it first appears. The library
    // orders a domain by its natural ordering, so generating over these ids
    // keeps the results in the order the user gave the elements.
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

    int[] multiplicities = new int[distinct.size()];
    for(Integer id : domain) {
      multiplicities[id]++;
    }
    BigInteger total = k > domain.length
        ? BigInteger.ZERO
        : type == Type.COMBINATION
        ? Counts.combinations(k, multiplicities)
        : Counts.permutations(k, multiplicities);

    try {
      if(count) {
        out.write((total + "\n").getBytes(StandardCharsets.UTF_8));
        out.flush();
      }
      else if(total.signum() > 0) {
        if(total.compareTo(MAX_RESULTS) > 0) {
          throw new IllegalStateException("there are " + total + " results, more than the "
              + MAX_RESULTS + " that can be generated");
        }
        Combinatoric<Integer> results = type == Type.COMBINATION
            ? CombinatoricFactory.createCombinations(k, domain)
            : CombinatoricFactory.createPermutations(k, domain);
        String[] tokens = distinct.toArray(new String[0]);
        ResultFormat format = json
            ? ResultFormat.json(tokens)
            : ResultFormat.plain(tokens, unescape(delimiter));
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
