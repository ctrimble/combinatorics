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

import java.util.Locale;

import picocli.CommandLine.ITypeConverter;
import picocli.CommandLine.TypeConversionException;

/**
 * The kind of result to generate.
 */
public enum Type {
  /** Selections of k elements where order does not matter. */
  COMBINATION,
  /** Arrangements of k elements where order matters. */
  PERMUTATION;

  /**
   * Parses a type name. Accepts the full name, its plural, and the short forms
   * {@code c}/{@code comb} and {@code p}/{@code perm}, ignoring case.
   *
   * @param name the name to parse.
   * @return the matching type.
   * @throws IllegalArgumentException if the name is not recognized.
   */
  public static Type parse(String name) {
    switch (name.toLowerCase(Locale.ROOT)) {
      case "c":
      case "comb":
      case "combination":
      case "combinations":
        return COMBINATION;
      case "p":
      case "perm":
      case "permutation":
      case "permutations":
        return PERMUTATION;
      default:
        throw new IllegalArgumentException(
            "unknown type '" + name + "' (expected combination or permutation)");
    }
  }

  /** Converts the TYPE argument for picocli. */
  public static final class Converter implements ITypeConverter<Type> {
    @Override
    public Type convert(String value) {
      try {
        return parse(value);
      } catch (IllegalArgumentException e) {
        throw new TypeConversionException(e.getMessage());
      }
    }
  }

  /** Completion candidates for the TYPE argument. */
  public static final class Candidates extends java.util.ArrayList<String> {
    private static final long serialVersionUID = 1L;

    /** Creates the list of candidates. */
    public Candidates() {
      super(java.util.List.of("combination", "permutation"));
    }
  }
}
