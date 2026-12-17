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
import java.lang.annotation.Annotation;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;

import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Warmup;
import org.openjdk.jmh.util.Version;

/**
 * Writes the JMH settings of the benchmarks that the site cites to
 * {@code site/src/data/benchmarks.json}, from the annotations of the benchmark classes, so
 * the pages describe the settings the benchmarks run with.  {@link BenchmarkDocsTest} fails
 * while the committed file differs from what this writes.  To regenerate it, from the
 * repository root:
 *
 * <pre>
 * ./mvnw -q -pl combinatorics test-compile dependency:build-classpath -Dmdep.includeScope=test -Dmdep.outputFile=target/test-classpath.txt
 * java -cp "combinatorics/target/test-classes:combinatorics/target/classes:$(cat combinatorics/target/test-classpath.txt)" com.xiantrimble.combinatorics.BenchmarkDocs
 * </pre>
 */
final class BenchmarkDocs {
  private BenchmarkDocs() {
  }

  /** How to regenerate, for the message of the test that compares. */
  static final String REGENERATE = "run BenchmarkDocs to regenerate (see site/README.md)";

  static final String BENCHMARKS = "site/src/data/benchmarks.json";

  /** The benchmark classes that the site cites. */
  static final List<Class<?>> CITED = List.of(PermutationRankBenchmark.class, TwoChangeBenchmark.class);

  /** The JMH version and the settings of every cited benchmark class, as JSON for the site. */
  static String json() {
    StringBuilder out = new StringBuilder("{\n");
    out.append("  \"jmh\": ").append(string(Version.getPlainVersion())).append(",\n");
    out.append("  \"benchmarks\": {\n");
    for(int i = 0; i < CITED.size(); i++) {
      Class<?> type = CITED.get(i);
      BenchmarkMode mode = required(type, BenchmarkMode.class);
      if(mode.value().length != 1) {
        throw new IllegalStateException(type.getSimpleName() + " should have exactly one benchmark mode");
      }
      Fork fork = required(type, Fork.class);
      Warmup warmup = required(type, Warmup.class);
      Measurement measurement = required(type, Measurement.class);
      OutputTimeUnit unit = required(type, OutputTimeUnit.class);
      out.append("    ").append(string(type.getSimpleName())).append(": {\n");
      out.append("      \"mode\": ").append(string(mode.value()[0].name())).append(",\n");
      out.append("      \"forks\": ").append(orNull(fork.value(), Fork.BLANK_FORKS)).append(",\n");
      out.append("      \"warmup\": ")
          .append(iteration(warmup.iterations(), Warmup.BLANK_ITERATIONS, warmup.time(), Warmup.BLANK_TIME,
              warmup.timeUnit()))
          .append(",\n");
      out.append("      \"measurement\": ")
          .append(iteration(measurement.iterations(), Measurement.BLANK_ITERATIONS, measurement.time(),
              Measurement.BLANK_TIME, measurement.timeUnit()))
          .append(",\n");
      out.append("      \"outputTimeUnit\": ").append(string(unit.value().name())).append("\n");
      out.append(i + 1 < CITED.size() ? "    },\n" : "    }\n");
    }
    return out.append("  }\n}\n").toString();
  }

  private static <A extends Annotation> A required(Class<?> type, Class<A> annotation) {
    A found = type.getAnnotation(annotation);
    if(found == null) {
      throw new IllegalStateException(type.getSimpleName() + " has no @" + annotation.getSimpleName());
    }
    return found;
  }

  /** The iterations and their time, with null for what the annotation leaves to JMH. */
  private static String iteration(int iterations, int blankIterations, int time, int blankTime, TimeUnit unit) {
    return "{ \"iterations\": " + orNull(iterations, blankIterations) + ", \"time\": " + orNull(time, blankTime)
        + ", \"timeUnit\": " + (time == blankTime ? "null" : string(unit.name())) + " }";
  }

  private static String orNull(int value, int blank) {
    return value == blank ? "null" : String.valueOf(value);
  }

  private static String string(String s) {
    return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
  }

  /** Writes the file if it differs. */
  public static void main(String[] args) throws IOException {
    Path root = SupportModelDocs.root();
    String json = json();
    if(!json.equals(SupportModelDocs.read(root, BENCHMARKS))) {
      Files.writeString(root.resolve(BENCHMARKS), json, StandardCharsets.UTF_8);
      System.out.println("wrote " + BENCHMARKS);
    }
  }
}
