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

/**
 * A factory for combination and permutation collections.
 *
 * @author Christian Trimble
 */
public final class CombinatoricFactory {

  private CombinatoricFactory() {
  }

  @SuppressWarnings("unchecked")
  public static <T> Combinations<T> createCombinations(int k, T... domain) {
    return new Combinations<T>(k, domain);
  }

  public static <T> Combinations<T> createCombinations(int k, Domain<T> domain) {
    return new Combinations<T>(k, domain);
  }

  /**
   * Creates the permutations of length {@code k} over the domain, in lexicographic
   * order.  Use {@link #createPermutations(PermutationOrder, int, Object...)} for other
   * orders.
   *
   * @param <T> the element type.
   * @param k the length of the permutations.
   * @param domain the elements that make up the permutations.
   * @return the permutations, in lexicographic order.
   */
  @SuppressWarnings("unchecked")
  public static <T> LexicographicPermutations<T> createPermutations(int k, T... domain) {
    return new LexicographicPermutations<T>(k, domain);
  }

  /**
   * Creates the permutations of length {@code k} over the domain, in lexicographic
   * order.  Use {@link #createPermutations(PermutationOrder, int, Domain)} for other
   * orders.
   *
   * @param <T> the element type.
   * @param k the length of the permutations.
   * @param domain the elements that make up the permutations.
   * @return the permutations, in lexicographic order.
   */
  public static <T> LexicographicPermutations<T> createPermutations(int k, Domain<T> domain) {
    return new LexicographicPermutations<T>(k, domain);
  }

  public static <T> DomainBuilder<T> domainBuilder() {
    return Domain.<T>builder();
  }

  public static <T> Domain<T> createDomain(T... domain) {
    return Domain.<T>of(domain);
  }

  public static <T> Domain<T> createDomain(int maxElementK, T... domain) {
    return Domain.of(domain).restrictRank(maxElementK);
  }

  /**
   * Creates the combinations of length {@code k} over the domain, in the specified order.
   *
   * @param <T> the element type.
   * @param order the order of the combinations.
   * @param k the length of the combinations.
   * @param domain the elements that make up the combinations.
   * @return the combinations, in the specified order.
   */
  public static <T> Combinatoric<T> createCombinations(CombinationOrder order, int k, Domain<T> domain) {
    switch (order) {
      case LEXICOGRAPHIC:
        return new Combinations<T>(k, domain);
      case COLEXICOGRAPHIC:
        return new ColexicographicCombinations<T>(k, domain);
      case REVOLVING_DOOR:
        return new RevolvingDoorCombinations<T>(k, domain);
      case COOL_LEX:
        return new CoolLexCombinations<T>(k, domain);
      case CHASE:
        return new ChaseCombinations<T>(k, domain);
      case EADES_MCKAY:
        return new EadesMcKayCombinations<T>(k, domain);
      default:
        throw new IllegalArgumentException("Unsupported combination order " + order);
    }
  }

  /**
   * Creates the combinations of length {@code k} over the domain, in the specified order.
   *
   * @param <T> the element type.
   * @param order the order of the combinations.
   * @param k the length of the combinations.
   * @param domain the elements that make up the combinations.
   * @return the combinations, in the specified order.
   */
  @SafeVarargs
  public static <T> Combinatoric<T> createCombinations(CombinationOrder order, int k, T... domain) {
    return createCombinations(order, k, Domain.of(domain));
  }

  /**
   * Creates the permutations of length {@code k} over the domain, in the specified order.
   *
   * @param <T> the element type.
   * @param order the order of the permutations.
   * @param k the length of the permutations.
   * @param domain the elements that make up the permutations.
   * @return the permutations, in the specified order.
   */
  public static <T> Combinatoric<T> createPermutations(PermutationOrder order, int k, Domain<T> domain) {
    switch (order) {
      case LEXICOGRAPHIC:
        return new LexicographicPermutations<T>(k, domain);
      case REFLECTED:
        return new ReflectedPermutations<T>(k, domain);
      case MYRVOLD_RUSKEY:
        return new MyrvoldRuskeyPermutations<T>(k, domain);
      case SWAP:
        return new SwapPermutations<T>(k, domain);
      case STEINHAUS_JOHNSON_TROTTER:
        return new SteinhausJohnsonTrotterPermutations<T>(k, domain);
      case HEAP:
        return new HeapPermutations<T>(k, domain);
      case COOL_LEX:
        return new CoolLexPermutations<T>(k, domain);
      case TWO_CHANGE:
        return new TwoChangePermutations<T>(k, domain);
      default:
        throw new IllegalArgumentException("Unsupported permutation order " + order);
    }
  }

  /**
   * Creates the permutations of length {@code k} over the domain, in the specified order.
   *
   * @param <T> the element type.
   * @param order the order of the permutations.
   * @param k the length of the permutations.
   * @param domain the elements that make up the permutations.
   * @return the permutations, in the specified order.
   */
  @SafeVarargs
  public static <T> Combinatoric<T> createPermutations(PermutationOrder order, int k, T... domain) {
    return createPermutations(order, k, Domain.of(domain));
  }

  /**
   * Creates a generator that reports the combinations of length {@code k} over the domain,
   * in lexicographic order, as change events.
   *
   * @param <T> the element type.
   * @param k the length of the combinations.
   * @param domain the elements that make up the combinations.
   * @return the generator.
   */
  @SafeVarargs
  public static <T> CombinatoricGenerator<T> createCombinationsGenerator(int k, T... domain) {
    return createGenerator(createCombinations(k, domain));
  }

  /**
   * Creates a generator that reports the combinations of length {@code k} over the domain,
   * in lexicographic order, as change events.
   *
   * @param <T> the element type.
   * @param k the length of the combinations.
   * @param domain the elements that make up the combinations.
   * @return the generator.
   */
  public static <T> CombinatoricGenerator<T> createCombinationsGenerator(int k, Domain<T> domain) {
    return createGenerator(createCombinations(k, domain));
  }

  /**
   * Creates a generator that reports the combinations of length {@code k} over the domain,
   * in the specified order, as change events.
   *
   * @param <T> the element type.
   * @param order the order of the combinations.
   * @param k the length of the combinations.
   * @param domain the elements that make up the combinations.
   * @return the generator.
   */
  public static <T> CombinatoricGenerator<T> createCombinationsGenerator(CombinationOrder order, int k, Domain<T> domain) {
    return createGenerator(createCombinations(order, k, domain));
  }

  /**
   * Creates a generator that reports the combinations of length {@code k} over the domain,
   * in the specified order, as change events.
   *
   * @param <T> the element type.
   * @param order the order of the combinations.
   * @param k the length of the combinations.
   * @param domain the elements that make up the combinations.
   * @return the generator.
   */
  @SafeVarargs
  public static <T> CombinatoricGenerator<T> createCombinationsGenerator(CombinationOrder order, int k, T... domain) {
    return createGenerator(createCombinations(order, k, domain));
  }

  /**
   * Creates a generator that reports the permutations of length {@code k} over the domain,
   * in lexicographic order, as change events.
   *
   * @param <T> the element type.
   * @param k the length of the permutations.
   * @param domain the elements that make up the permutations.
   * @return the generator.
   */
  @SafeVarargs
  public static <T> CombinatoricGenerator<T> createPermutationsGenerator(int k, T... domain) {
    return createGenerator(createPermutations(k, domain));
  }

  /**
   * Creates a generator that reports the permutations of length {@code k} over the domain,
   * in lexicographic order, as change events.
   *
   * @param <T> the element type.
   * @param k the length of the permutations.
   * @param domain the elements that make up the permutations.
   * @return the generator.
   */
  public static <T> CombinatoricGenerator<T> createPermutationsGenerator(int k, Domain<T> domain) {
    return createGenerator(createPermutations(k, domain));
  }

  /**
   * Creates a generator that reports the permutations of length {@code k} over the domain,
   * in the specified order, as change events.
   *
   * @param <T> the element type.
   * @param order the order of the permutations.
   * @param k the length of the permutations.
   * @param domain the elements that make up the permutations.
   * @return the generator.
   */
  public static <T> CombinatoricGenerator<T> createPermutationsGenerator(PermutationOrder order, int k, Domain<T> domain) {
    return createGenerator(createPermutations(order, k, domain));
  }

  /**
   * Creates a generator that reports the permutations of length {@code k} over the domain,
   * in the specified order, as change events.
   *
   * @param <T> the element type.
   * @param order the order of the permutations.
   * @param k the length of the permutations.
   * @param domain the elements that make up the permutations.
   * @return the generator.
   */
  @SafeVarargs
  public static <T> CombinatoricGenerator<T> createPermutationsGenerator(PermutationOrder order, int k, T... domain) {
    return createGenerator(createPermutations(order, k, domain));
  }

  /**
   * Creates a generator that reports the elements of a combinatoric collection, in its
   * order, as change events.
   *
   * @param <T> the element type.
   * @param combinatoric the combinations or permutations to generate.
   * @return the generator.
   */
  public static <T> CombinatoricGenerator<T> createGenerator(Combinatoric<T> combinatoric) {
    return new OrderedCombinatoricGenerator<T>(combinatoric);
  }
}
