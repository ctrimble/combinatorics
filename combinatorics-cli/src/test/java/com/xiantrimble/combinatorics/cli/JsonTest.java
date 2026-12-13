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

import org.junit.jupiter.api.Test;

class JsonTest {
  @Test
  void quotesPlainText() {
    assertEquals("\"abc\"", Json.quote("abc"));
    assertEquals("\"\"", Json.quote(""));
  }

  @Test
  void escapesSpecialCharacters() {
    assertEquals("\"\\\"\\\\\\b\\f\\n\\r\\t\"", Json.quote("\"\\\b\f\n\r\t"));
    assertEquals("\"\\u0000\\u001f\\u2028\"", Json.quote("\u0000\u001f "));
  }

  @Test
  void keepsOtherUnicode() {
    assertEquals("\"é☃😀\"", Json.quote("é☃😀"));
  }
}
