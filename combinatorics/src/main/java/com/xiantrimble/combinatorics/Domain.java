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

import java.util.AbstractList;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collector;
import java.util.stream.Collectors;

import net.karneim.pojobuilder.GeneratePojoBuilder;

/**
 * A representation of a set of elements where the like elements have been grouped.
 *
 * <p>
 * This domain is itself an immutable {@link List} of its grouped {@link Element}s, so it
 * implements the {@link List} contract against the grouping: {@link #size()} reports the
 * number of unique elements and {@link #get(int)} reports the unique element at the given
 * grouping index.  The flat, fully expanded view of the domain is available through
 * {@link #flatView()} and is constructed eagerly when this domain is built.
 *
 * <p>
 * Values keep the order in which they first appear, and that order is the order the
 * combinations and permutations use: {@code Domain.of(2, 2, 1)} makes {@code 2} the lowest
 * value.  Use {@link #sorted()} for natural order.
 *
 * <p>
 * A domain is also where combinations and permutations start: {@link #choose(int)},
 * {@link #arrange(int)} and {@link #arrangeAll()} configure them, for example
 * {@code Domain.of(1, 2, 3, 4).choose(2).order(CombinationOrder.CHASE)}.
 *
 * @author Christian Trimble
 *
 * @param <E> the element type of the collection or array that this domain represents.
 */
public final class Domain<E> extends AbstractList<Domain.Element<E>> {
  /** The grouping of like elements, backed by a random access and unmodifiable list. */
  private final List<Domain.Element<E>> elements;
  /** The class for the elements in this domain. */
  private final Class<E> componentType;
  /** An expanded view of the domain, one entry per element described by the grouping. */
  private final Domain.FlatView<E> view;

  /**
   * Canonical constructor that backs this domain with a random access list of groups and
   * eagerly builds the flat view.  This constructor is the basis for the generated builder.
   *
   * @param elements the grouping of like elements, one entry per unique value.
   * @param componentType the class of the elements in this domain.
   */
  @GeneratePojoBuilder
  protected Domain(final List<Domain.Element<E>> elements, final Class<E> componentType) {
    this.elements = List.copyOf(elements);
    this.componentType = componentType;
    this.view = new Domain.FlatView<E>(expand(this.elements));
  }

  private Domain(final E[] domain) {
    this(group(domain.clone()), Utils.getComponentType(domain));
  }

  private Domain(final Domain<E> restricted, final int max) {
    this(clamp(restricted.elements, max), restricted.componentType);
  }

  private static <E> List<Domain.Element<E>> clamp(
      final List<Domain.Element<E>> elements, final int max) {
    final List<Domain.Element<E>> clamped = new ArrayList<Domain.Element<E>>(elements.size());
    for(Domain.Element<E> group : elements) {
      clamped.add(Domain.Element.of(group.value(), Math.min(group.multiplicity(), max)));
    }
    return clamped;
  }

  private static <E> List<Domain.Element<E>> group(final E[] domain) {
    final Map<E, Integer> counts = new LinkedHashMap<E, Integer>(domain.length * 2);
    for(E value : domain) {
      counts.merge(Objects.requireNonNull(value, "domain elements must not be null"), 1, Integer::sum);
    }
    final List<Domain.Element<E>> groups = new ArrayList<Domain.Element<E>>(counts.size());
    for(Map.Entry<E, Integer> entry : counts.entrySet()) {
      groups.add(Domain.Element.of(entry.getKey(), entry.getValue()));
    }
    return groups;
  }

  private static <E> List<E> expand(final List<Domain.Element<E>> elements) {
    int total = 0;
    for(Domain.Element<E> element : elements) {
      total += element.multiplicity();
    }
    final List<E> view = new ArrayList<E>(total);
    for(Domain.Element<E> element : elements) {
      for(int i = 0; i < element.multiplicity(); i++) {
        view.add(element.value());
      }
    }
    return List.copyOf(view);
  }

  /**
   * Starts building a Domain for the specified domain.
   *
   * @param <E> the element type.
   * @return a builder for a Domain.
   */
  public static <E> DomainBuilder<E> builder() {
    return new DomainBuilder<E>();
  }

  /**
   * Creates a domain from the specified elements, treating each as a single occurrence.
   * Like elements are grouped, and values keep the order in which they first appear.
   *
   * @param domain the elements that make up this domain.
   * @return a new Domain.
   */
  @SafeVarargs
  public static <E> Domain<E> of(final E... domain) {
    return new Domain<E>(domain);
  }

  /**
   * Creates a domain from the elements of a collection, treating each as a single
   * occurrence.  Like elements are grouped, as in {@link #of(Object...)}.
   *
   * @param <E> the element type.
   * @param componentType the class of the elements, used for the arrays that
   *     combinatorics over this domain return.
   * @param elements the elements that make up this domain.
   * @return a new Domain.
   */
  public static <E> Domain<E> of(final Class<E> componentType, final Collection<? extends E> elements) {
    final E[] array = Utils.newArray(componentType, elements.size());
    int i = 0;
    for(E element : elements) {
      array[i++] = componentType.cast(element);
    }
    return new Domain<E>(array);
  }

  /**
   * Returns a collector that builds a domain from the elements of a stream, treating
   * each as a single occurrence.  For example,
   * {@code Stream.of(1, 1, 2, 3).collect(Domain.toDomain(Integer.class))}.
   *
   * @param <E> the element type.
   * @param componentType the class of the elements, used for the arrays that
   *     combinatorics over the domain return.
   * @return a collector that builds a domain.
   */
  public static <E> Collector<E, ?, Domain<E>> toDomain(final Class<E> componentType) {
    return Collectors.collectingAndThen(Collectors.<E>toList(), list -> of(componentType, list));
  }

  /**
   * Returns the number of unique elements in this domain.
   *
   * @return the number of unique elements in this domain.
   */
  @Override
  public int size() {
    return elements.size();
  }

  /**
   * Returns the total number of elements in this domain, the sum of all multiplicities.
   *
   * @return the total number of elements in this domain.
   */
  public int totalSize() {
    return view.size();
  }

  /**
   * Returns the number of unique elements in this domain.
   *
   * @return the number of unique elements in this domain.
   */
  public int distinctSize() {
    return elements.size();
  }

  /**
   * Returns a new domain where no unique element can repeat more than the specified
   * number of times.  Elements that repeat fewer times keep their multiplicity.
   *
   * @param max the most times any unique element can repeat.
   * @return a new domain with repetitions clamped to the specified maximum.
   * @throws IllegalArgumentException if the maximum is negative.
   */
  public Domain<E> maxMultiplicity(final int max) {
    if(max < 0) {
      throw new IllegalArgumentException("the maximum multiplicity must not be negative, but was " + max);
    }
    return new Domain<E>(this, max);
  }

  /**
   * Returns a new domain with the same unique elements as this domain, where every
   * unique element can repeat the specified number of times, whatever its multiplicity in
   * this domain.  For example, {@code Domain.of(a, b, c).multiplicity(2).choose(4)} lists the
   * combinations of length 4 where each value appears at most twice.
   *
   * @param multiplicity how many times every unique element can repeat.
   * @return a new domain where every unique element has the specified multiplicity.
   * @throws IllegalArgumentException if the multiplicity is less than one.
   */
  public Domain<E> multiplicity(final int multiplicity) {
    if(multiplicity < 1) {
      throw new IllegalArgumentException("multiplicity must be positive, but was " + multiplicity);
    }
    final List<Domain.Element<E>> repeated = new ArrayList<Domain.Element<E>>(elements.size());
    for(Domain.Element<E> group : elements) {
      repeated.add(Domain.Element.of(group.value(), multiplicity));
    }
    return new Domain<E>(repeated, componentType);
  }

  /**
   * Returns a new domain with the same elements, ordered by the natural ordering of their
   * values.
   *
   * @return a new domain in natural order.
   * @throws ClassCastException if the values are not {@link Comparable}.
   */
  @SuppressWarnings("unchecked")
  public Domain<E> sorted() {
    return sorted((Comparator<? super E>)Comparator.naturalOrder());
  }

  /**
   * Returns a new domain with the same elements, ordered by the specified comparator.
   *
   * @param comparator the order of the values.
   * @return a new domain in the order of the comparator.
   */
  public Domain<E> sorted(final Comparator<? super E> comparator) {
    final List<Domain.Element<E>> ordered = new ArrayList<Domain.Element<E>>(elements);
    ordered.sort(Comparator.comparing(Domain.Element::value, comparator));
    return new Domain<E>(ordered, componentType);
  }

  /**
   * Starts configuring the combinations of length {@code k} over this domain.  Choose an
   * order with {@link Selection#order(CombinationOrder)}; without one, the selection is
   * itself the combinations in lexicographic order.
   *
   * @param k the length of the combinations.
   * @return the combinations of length {@code k}, ready to be put in an order.
   * @throws IllegalArgumentException if {@code k} is negative.
   */
  public Selection<E> choose(final int k) {
    return new Selection<E>(this, k);
  }

  /**
   * Starts configuring the permutations of length {@code k} over this domain.  Choose an
   * order with {@link Arrangement#order(PermutationOrder)}; without one, the arrangement is
   * itself the permutations in lexicographic order.
   *
   * @param k the length of the permutations.
   * @return the permutations of length {@code k}, ready to be put in an order.
   * @throws IllegalArgumentException if {@code k} is negative.
   */
  public Arrangement<E> arrange(final int k) {
    return new Arrangement<E>(this, k);
  }

  /**
   * Starts configuring the permutations of every element of this domain, the same as
   * {@code arrange(totalSize())}.
   *
   * @return the permutations of the whole domain, ready to be put in an order.
   */
  public Arrangement<E> arrangeAll() {
    return arrange(totalSize());
  }

  /**
   * Returns the component type of the elements in this domain.
   *
   * @return the component type of the elements in this domain.
   */
  public Class<E> componentType() {
    return componentType;
  }

  /**
   * Returns the flat view of this domain, listing every element expanded to its
   * multiplicity.  The view is constructed eagerly when this domain is built.
   *
   * @return the flat view of this domain.
   */
  public Domain.FlatView<E> flatView() {
    return view;
  }

  /**
   * Returns a multiplicity array for this domain object.
   *
   * @return a multiplicity array for this domain object.
   */
  public int[] multiplicities() {
    int[] rankArray = new int[elements.size()];
    int i = 0;
    for(Domain.Element<E> element : elements) {
      rankArray[i++] = element.multiplicity();
    }
    return rankArray;
  }

  /**
   * Returns a two dimensional array representation of this domain, where each
   * row contains the element value repeated its multiplicity times.
   *
   * @return a two dimensional array representation of this domain.
   */
  public E[][] toValueArray() {
    E[][] valueArray = Utils.newArray(componentType, elements.size(), 0);
    for(int i = 0; i < elements.size(); i++) {
      Domain.Element<E> element = elements.get(i);
      int multiplicity = element.multiplicity();
      E[] row = Utils.newArray(componentType, multiplicity);
      for(int j = 0; j < multiplicity; j++) {
        row[j] = element.value();
      }
      valueArray[i] = row;
    }
    return valueArray;
  }

  /**
   * Returns a list of the unique elements of this domain, in order, one entry
   * per unique value.
   *
   * @return a list of the unique elements of this domain.
   */
  public List<E> uniqueElements() {
    List<E> unique = new ArrayList<E>(elements.size());
    for(Domain.Element<E> element : elements) {
      unique.add(element.value());
    }
    return unique;
  }

  /**
   * Returns a grouping view of this domain, one entry per unique value, where
   * each entry carries its value and multiplicity.  The returned list is
   * unmodifiable.
   *
   * @return the grouping view of this domain.
   */
  public List<Domain.Element<E>> rankView() {
    return List.copyOf(elements);
  }

  @Override
  public Domain.Element<E> get(int index) {
    return elements.get(index);
  }

  @Override
  public boolean equals(Object o) {
    if(this == o) return true;
    if(!(o instanceof Domain)) return false;
    Domain<?> other = (Domain<?>)o;
    return elements.equals(other.elements);
  }

  @Override
  public int hashCode() {
    return Objects.hash(componentType, elements);
  }

  @Override
  public String toString() {
    return view.toString();
  }

  /**
   * A single value in a {@link Domain} together with the number of times that
   * value occurs.
   *
   * @param <E> the element type of the domain.
   */
  public static final class Element<E> {
    /** The unique value of this element. */
    private final E value;
    /** The number of times this value occurs in the domain. */
    private final int multiplicity;

    /**
     * Constructs an element with the specified value and multiplicity.  This
     * constructor is the basis for the generated builder.
     *
     * @param value the unique value.
     * @param multiplicity the number of occurrences of the value.
     */
    @GeneratePojoBuilder
    protected Element(final E value, final int multiplicity) {
      this.value = value;
      this.multiplicity = multiplicity;
    }

    /**
     * Creates a new element with the specified value and multiplicity.
     *
     * @param value the unique value.
     * @param multiplicity the number of occurrences of the value.
     * @return a new element.
     */
    public static <E> Domain.Element<E> of(final E value, final int multiplicity) {
      return new Domain.Element<E>(value, multiplicity);
    }

    /**
     * Returns the unique value of this element.
     *
     * @return the unique value of this element.
     */
    public E value() {
      return value;
    }

    /**
     * Returns the multiplicity of this element in the domain.
     *
     * @return the multiplicity of this element in the domain.
     */
    public int multiplicity() {
      return multiplicity;
    }

    @Override
    public boolean equals(Object o) {
      if(this == o) return true;
      if(!(o instanceof Domain.Element)) return false;
      Domain.Element<?> other = (Domain.Element<?>)o;
      return multiplicity == other.multiplicity && Objects.equals(value, other.value());
    }

    @Override
    public int hashCode() {
      return Objects.hash(value, multiplicity);
    }

    @Override
    public String toString() {
      return "Element{value=" + value + ", multiplicity=" + multiplicity + "}";
    }
  }

  /**
   * A flat, fully expanded view of a {@link Domain}, listing every element one
   * entry per occurrence.  This view is a random access, unmodifiable list.
   *
   * @param <E> the element type of the domain.
   */
  public static final class FlatView<E> extends AbstractList<E> {
    /** The expanded entries of the view, one entry per occurrence. */
    private final List<E> elements;

    /**
     * Constructs a flat view over the expanded elements.  This constructor is
     * the basis for the generated builder.
     *
     * @param elements the expanded entries, one per occurrence.
     */
    @GeneratePojoBuilder
    protected FlatView(final List<E> elements) {
      this.elements = List.copyOf(elements);
    }

    @Override
    public int size() {
      return elements.size();
    }

    @Override
    public E get(int index) {
      return elements.get(index);
    }

    @Override
    public String toString() {
      return elements.toString();
    }
  }
}
