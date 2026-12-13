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

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/**
 * Writes results, one per line. Each distinct element is encoded to UTF-8
 * once up front, so writing a result only copies bytes into a buffer.
 */
public final class ResultFormat {
  private static final int BUFFER_SIZE = 1 << 16;

  private final byte[] prefix;
  private final byte[] separator;
  private final byte[] suffix;
  private final byte[][] tokens;
  private final byte[] buffer = new byte[BUFFER_SIZE];
  private int position;

  private ResultFormat(String prefix, String separator, String suffix, String[] tokens) {
    this.prefix = utf8(prefix);
    this.separator = utf8(separator);
    this.suffix = utf8(suffix);
    this.tokens = new byte[tokens.length][];
    for(int i = 0; i < tokens.length; i++) {
      this.tokens[i] = utf8(tokens[i]);
    }
  }

  /**
   * Plain text: the elements of a result joined by a delimiter.
   *
   * @param elements the distinct elements, indexed by id.
   * @param delimiter the text written between elements.
   * @return the format.
   */
  public static ResultFormat plain(String[] elements, String delimiter) {
    return new ResultFormat("", delimiter, "\n", elements);
  }

  /**
   * JSON Lines: each result is a JSON array of strings on its own line.
   *
   * @param elements the distinct elements, indexed by id.
   * @return the format.
   */
  public static ResultFormat json(String[] elements) {
    String[] quoted = new String[elements.length];
    for(int i = 0; i < elements.length; i++) {
      quoted[i] = Json.quote(elements[i]);
    }
    return new ResultFormat("[", ",", "]\n", quoted);
  }

  /**
   * Writes one result to the buffer, sending full buffers to {@code out}.
   * Call {@link #flush(OutputStream)} after the last result.
   *
   * @param out where to write.
   * @param result the ids of the elements in the result.
   * @throws IOException if writing fails.
   */
  public void write(OutputStream out, Integer[] result) throws IOException {
    append(out, prefix);
    for(int i = 0; i < result.length; i++) {
      if(i > 0) {
        append(out, separator);
      }
      append(out, tokens[result[i]]);
    }
    append(out, suffix);
  }

  /**
   * Sends any buffered output to {@code out} and flushes it.
   *
   * @param out where to write.
   * @throws IOException if writing fails.
   */
  public void flush(OutputStream out) throws IOException {
    if(position > 0) {
      out.write(buffer, 0, position);
      position = 0;
    }
    out.flush();
  }

  private void append(OutputStream out, byte[] bytes) throws IOException {
    if(bytes.length > BUFFER_SIZE - position) {
      out.write(buffer, 0, position);
      position = 0;
      if(bytes.length > BUFFER_SIZE) {
        out.write(bytes);
        return;
      }
    }
    System.arraycopy(bytes, 0, buffer, position, bytes.length);
    position += bytes.length;
  }

  private static byte[] utf8(String text) {
    return text.getBytes(StandardCharsets.UTF_8);
  }
}
