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

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;

import org.junit.jupiter.api.Test;

/**
 * Checks that the JMH settings in {@code site/src/data/benchmarks.json}, which the order
 * pages cite, are what {@link BenchmarkDocs} reads from the benchmark classes.
 */
public class BenchmarkDocsTest {

  @Test
  public void theBenchmarkSettingsFileIsWrittenFromTheAnnotations() throws IOException {
    assertEquals(BenchmarkDocs.json(), SupportModelDocs.read(SupportModelDocs.root(), BenchmarkDocs.BENCHMARKS),
        BenchmarkDocs.BENCHMARKS + "; " + BenchmarkDocs.REGENERATE);
  }
}
