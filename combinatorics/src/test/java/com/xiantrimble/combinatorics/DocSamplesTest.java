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

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;

/**
 * Runs every Java sample in the README and on the site against the library, with
 * {@code site/scripts/DocSamples.java}, and checks the values their comments promise.
 *
 * <p>The script runs in a JVM of its own, from the single-file source launcher, because it uses
 * JShell, which the library's own module does not read.
 */
public class DocSamplesTest {

  @Test
  public void everyDocumentedSampleRunsAndShowsWhatItsCommentsSay() throws Exception {
    Path root = ReadmeOrdersTest.root();
    Path classes = Paths.get(Domain.class.getProtectionDomain().getCodeSource().getLocation().toURI());
    Path java = Paths.get(System.getProperty("java.home"), "bin", "java");
    Process process = new ProcessBuilder(java.toString(), "--class-path", classes.toString(),
        root.resolve("site/scripts/DocSamples.java").toString(), root.toString())
        .redirectErrorStream(true)
        .start();
    process.getOutputStream().close();
    String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
    assertTrue(process.waitFor(5, TimeUnit.MINUTES), "the samples finish");
    assertEquals(0, process.exitValue(), output);
    assertTrue(output.contains(" 0 failures"), output);
  }
}
