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

import java.lang.reflect.Modifier;
import java.util.AbstractList;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.RandomAccess;
import java.util.stream.Collector;
import java.util.stream.Collectors;

/**
 * The values that combinations and permutations are made from, each with its
 * multiplicity: the number of times it can appear in a result.
 *
 * <p>
 * Like values are grouped: {@code Domain.of(1, 1, 2)} has two distinct values, {@code 1} with
 * multiplicity 2 and {@code 2} with multiplicity 1, and a total size of 3.  Values keep the
 * order in which they first appear, and that order is the order the combinations and
 * permutations use: {@code Domain.of(2, 2, 1)} makes {@code 2} the lowest value.  Use
 * {@link #sorted()} for natural order.
 *
 * <p>
 * A domain is not a collection.  It has three views: {@link #distinct()} lists each value
 * once, {@link #entries()} lists each value with its multiplicity, and {@link #asList()}
 * lists every value as many times as it appears.  {@link #multiplicities()} gives the
 * multiplicities alone, as {@link Counts} takes them.
 *
 * <p>
 * A domain is also where combinations and permutations start: {@link #choose(int)},
 * {@link #arrange(int)} and {@link #arrangeAll()} configure them, for example
 * {@code Domain.of(1, 2, 3, 4).choose(2).order(CombinationOrder.CHASE)}.
 *
 * <p>
 * A domain keeps only its entries, so a value can have any multiplicity up to
 * {@link Integer#MAX_VALUE} without the domain holding a copy for each time it appears.
 *
 * <p>
 * The component type is the class of the arrays that the combinations and permutations
 * return.  {@link #of(Object...)} takes it from the class of its array argument, so it is
 * only as specific as the compiler knows at the call: in generic code, where the values
 * are of a type variable, the array is an {@code Object[]}.  Name the class with
 * {@link #copyOf(Class, Collection)} or {@link #toDomain(Class)} whenever the results must
 * be arrays of a particular type.
 *
 * <p>
 * Domains are immutable.  Two domains are equal when they have the same entries in the same
 * order and the same component type.
 *
 * @author Christian Trimble
 *
 * @param <E> the type of the values.
 */
public final class Domain<E> {
  /** One entry per distinct value, in order; no entry has a multiplicity below one. */
  private final List<Domain.Entry<E>> entries;
  /** The class for the arrays that results over this domain use. */
  private final Class<E> componentType;
  /** The sum of the multiplicities. */
  private final long totalSize;

  private Domain(final List<Domain.Entry<E>> entries, final Class<E> componentType) {
    final List<Domain.Entry<E>> kept = new ArrayList<Domain.Entry<E>>(entries.size());
    for(Domain.Entry<E> entry : entries) {
      if(entry.multiplicity() > 0) {
        kept.add(entry);
      }
    }
    this.entries = List.copyOf(kept);
    this.componentType = Objects.requireNonNull(componentType, "componentType");
    long total = 0;
    for(Domain.Entry<E> entry : this.entries) {
      total = Math.addExact(total, entry.multiplicity());
    }
    this.totalSize = total;
  }

  private static <E> List<Domain.Entry<E>> group(final Iterable<? extends E> values) {
    final Map<E, Integer> counts = new LinkedHashMap<E, Integer>();
    for(E value : values) {
      counts.merge(Objects.requireNonNull(value, "domain values must not be null"), 1, Integer::sum);
    }
    final List<Domain.Entry<E>> groups = new ArrayList<Domain.Entry<E>>(counts.size());
    for(Map.Entry<E, Integer> count : counts.entrySet()) {
      groups.add(new Domain.Entry<E>(count.getKey(), count.getValue()));
    }
    return groups;
  }

  /**
   * Creates a domain from the specified values, each appearing once.  Like values are
   * grouped, and values keep the order in which they first appear.  The returned
   * combinations and permutations are arrays of the same class as {@code values}.
   *
   * <p>
   * The compiler makes that array from the static type of the arguments.  Where that type
   * is a type variable, as in {@code <T> Domain<T> make(T a, T b) { return Domain.of(a, b); }},
   * the array is an {@code Object[]}, the compiler warns of an unchecked generic array
   * creation, and the results are {@code Object[]} arrays that cannot be cast to
   * {@code T[]}.  Pass a class there instead: {@code Domain.copyOf(type, List.of(a, b))}.
   *
   * <p>
   * To make a domain from the values in a collection, use {@link #copyOf(Collection)}.
   * Passing a single collection here is rejected, because it would make a domain with one
   * value, the collection itself.  So is a single array of a primitive type, such as
   * {@code Domain.of(new int[] {1, 2, 3})}: Java does not spread an {@code int[]} into
   * {@code Integer} arguments, so it would be the domain's only value.  Pass the values
   * themselves, {@code Domain.of(1, 2, 3)}, or box them,
   * {@code IntStream.of(values).boxed().collect(Domain.toDomain(Integer.class))}.
   *
   * @param <E> the type of the values.
   * @param values the values that make up this domain.
   * @return a new domain.
   * @throws NullPointerException if the array or a value is null.
   * @throws IllegalArgumentException if the only value is a collection or an array of a
   *     primitive type.
   */
  @SuppressWarnings("unchecked")
  public static <E> Domain<E> of(final E... values) {
    // not @SafeVarargs, so that a call from generic code warns of the Object[] it makes; the
    // suppression above only silences the warning on this declaration.
    Objects.requireNonNull(values, "values");
    if(values.length == 1 && values[0] instanceof Collection) {
      throw new IllegalArgumentException("Domain.of was given one collection, which would make a domain"
          + " with the collection as its only value; use Domain.copyOf(collection) for its elements");
    }
    if(values.length == 1 && values[0] != null && values[0].getClass().isArray()
        && values[0].getClass().getComponentType().isPrimitive()) {
      throw new IllegalArgumentException("Domain.of was given one " + values[0].getClass().getComponentType()
          + "[], which would make a domain with the array as its only value; pass the values themselves, as in"
          + " Domain.of(1, 2, 3), or box them, as in IntStream.of(values).boxed().collect(Domain.toDomain(Integer.class))");
    }
    return new Domain<E>(group(Arrays.asList(values)), Utils.getComponentType(values));
  }

  /**
   * Creates a domain from the values in a collection, each appearing once, grouped as in
   * {@link #of(Object...)}.
   *
   * <p>
   * The collection does not say what type its elements are declared as, so the component
   * type, the class of the arrays that results over this domain use, is only taken from the
   * values when that is safe: when every value has the same class and that class is a public
   * class that code outside its module can name.  In every other case the component type is
   * {@code Object}: when the values have different classes (a {@code List<CharSequence>}
   * holding a {@code String} and a {@code StringBuilder}), when their class is private,
   * anonymous, synthetic or hidden (the lists that {@code List.of} returns, or an enum
   * constant with a body), and when the collection is empty.  Use
   * {@link #copyOf(Class, Collection)} to name the component type.
   *
   * @param <E> the type of the values.
   * @param values the values that make up this domain.
   * @return a new domain.
   * @throws NullPointerException if the collection or a value is null.
   */
  @SuppressWarnings("unchecked")
  public static <E> Domain<E> copyOf(final Collection<? extends E> values) {
    Objects.requireNonNull(values, "values");
    Class<?> common = null;
    boolean same = true;
    for(E value : values) {
      Class<?> type = Objects.requireNonNull(value, "domain values must not be null").getClass();
      if(common == null) {
        common = type;
      }
      else if(common != type) {
        same = false;
      }
    }
    return copyOf((Class<E>)(same && common != null && isNameable(common) ? common : Object.class), values);
  }

  /**
   * Returns true if code anywhere can name a class: it and every class that encloses it are
   * public, it is not synthetic or hidden, and its module exports its package.
   */
  private static boolean isNameable(final Class<?> type) {
    for(Class<?> c = type; c != null; c = c.getEnclosingClass()) {
      if(!Modifier.isPublic(c.getModifiers()) || c.isAnonymousClass() || c.isLocalClass() || c.isSynthetic()
          || c.isHidden()) {
        return false;
      }
    }
    Class<?> named = type;
    while(named.isArray()) {
      named = named.getComponentType();
    }
    return named.isPrimitive() || named.getModule().isExported(named.getPackageName());
  }

  /**
   * Creates a domain from the values in a collection, each appearing once, grouped as in
   * {@link #of(Object...)}, whose results are arrays of the specified class.  This is the
   * way to get typed results in generic code, and from a collection whose values have
   * different classes: {@code Domain.copyOf(CharSequence.class, List.of("a", new StringBuilder("b")))}
   * returns {@code CharSequence[]} arrays.
   *
   * @param <E> the type of the values.
   * @param componentType the class of the arrays that results over this domain use.
   * @param values the values that make up this domain.
   * @return a new domain.
   * @throws NullPointerException if the class, the collection or a value is null.
   * @throws ClassCastException if a value is not an instance of the component type.
   */
  public static <E> Domain<E> copyOf(final Class<E> componentType, final Collection<? extends E> values) {
    Objects.requireNonNull(componentType, "componentType");
    Objects.requireNonNull(values, "values");
    for(E value : values) {
      componentType.cast(value);
    }
    return new Domain<E>(group(values), componentType);
  }

  /**
   * Returns a collector that builds a domain from the elements of a stream, each appearing
   * once, as {@link #copyOf(Collection)} does.  For example,
   * {@code Stream.of(1, 1, 2, 3).collect(Domain.toDomain())}.  The component type is
   * inferred from the elements as {@link #copyOf(Collection)} infers it, and is
   * {@code Object} unless they all have the same public class; use
   * {@link #toDomain(Class)} to name it.
   *
   * @param <E> the type of the values.
   * @return a collector that builds a domain.
   */
  public static <E> Collector<E, ?, Domain<E>> toDomain() {
    return Collectors.collectingAndThen(Collectors.<E>toList(), Domain::copyOf);
  }

  /**
   * Returns a collector that builds a domain from the elements of a stream, each appearing
   * once, as {@link #copyOf(Class, Collection)} does, so its results are arrays of the
   * specified class.  For example,
   * {@code Stream.of("a", "b").collect(Domain.toDomain(CharSequence.class))}.
   *
   * @param <E> the type of the values.
   * @param componentType the class of the arrays that results over the domain use.
   * @return a collector that builds a domain.
   * @throws NullPointerException if the class is null.
   */
  public static <E> Collector<E, ?, Domain<E>> toDomain(final Class<E> componentType) {
    Objects.requireNonNull(componentType, "componentType");
    return Collectors.collectingAndThen(Collectors.<E>toList(), list -> copyOf(componentType, list));
  }

  /**
   * Returns the number of distinct values in this domain.
   *
   * @return the number of distinct values.
   */
  public int distinctSize() {
    return entries.size();
  }

  /**
   * Returns the total size of this domain, the sum of the multiplicities.  It is a
   * {@code long}, because every value can have a multiplicity of up to
   * {@link Integer#MAX_VALUE}.
   *
   * @return the total size of this domain.
   */
  public long totalSize() {
    return totalSize;
  }

  /**
   * Returns the distinct values of this domain, in order.
   *
   * @return an unmodifiable list of the distinct values.
   */
  public List<E> distinct() {
    final List<E> values = new ArrayList<E>(entries.size());
    for(Domain.Entry<E> entry : entries) {
      values.add(entry.value());
    }
    return List.copyOf(values);
  }

  /**
   * Returns the multiplicity of each distinct value, in order.
   *
   * @return a new array with one multiplicity per distinct value.
   */
  public int[] multiplicities() {
    final int[] multiplicities = new int[entries.size()];
    for(int i = 0; i < multiplicities.length; i++) {
      multiplicities[i] = entries.get(i).multiplicity();
    }
    return multiplicities;
  }

  /**
   * Returns each distinct value with its multiplicity, in order.
   *
   * @return an unmodifiable list with one entry per distinct value.
   */
  public List<Domain.Entry<E>> entries() {
    return entries;
  }

  /**
   * Returns every value of this domain, repeated as many times as it appears, in order:
   * {@code Domain.of(1, 2, 1).asList()} is {@code [1, 1, 2]}.  The list is a view over the
   * entries, so it holds no copies: {@code get} finds the entry of an index by binary
   * search, and {@code contains} and {@code indexOf} look at each distinct value once.
   *
   * @return an unmodifiable list of {@link #totalSize()} values.
   * @throws ArithmeticException if this domain has more than {@link Integer#MAX_VALUE}
   *     values, more than a list can count.
   */
  public List<E> asList() {
    return new Flat<E>(entries, Math.toIntExact(totalSize));
  }

  /**
   * Returns the class of the arrays that results over this domain use.
   *
   * @return the component type of this domain.
   */
  public Class<E> componentType() {
    return componentType;
  }

  /**
   * Returns a domain where no value appears more than the specified number of times.
   * Values that appear fewer times keep their multiplicity, and a maximum of zero gives an
   * empty domain.
   *
   * @param max the most times any value can appear.
   * @return a new domain with the multiplicities capped at {@code max}.
   * @throws IllegalArgumentException if the maximum is negative.
   */
  public Domain<E> maxMultiplicity(final int max) {
    if(max < 0) {
      throw new IllegalArgumentException("the maximum multiplicity must not be negative, but was " + max);
    }
    final List<Domain.Entry<E>> capped = new ArrayList<Domain.Entry<E>>(entries.size());
    for(Domain.Entry<E> entry : entries) {
      capped.add(new Domain.Entry<E>(entry.value(), Math.min(entry.multiplicity(), max)));
    }
    return new Domain<E>(capped, componentType);
  }

  /**
   * Returns a domain with the same distinct values, where every value has the specified
   * multiplicity, whatever its multiplicity in this domain.  For example,
   * {@code Domain.of(a, b, c).multiplicity(2).choose(4)} lists the combinations of length 4
   * where each value appears at most twice.
   *
   * @param multiplicity how many times every value can appear.
   * @return a new domain where every value has the specified multiplicity.
   * @throws IllegalArgumentException if the multiplicity is less than one.
   */
  public Domain<E> multiplicity(final int multiplicity) {
    if(multiplicity < 1) {
      throw new IllegalArgumentException("multiplicity must be positive, but was " + multiplicity);
    }
    final List<Domain.Entry<E>> repeated = new ArrayList<Domain.Entry<E>>(entries.size());
    for(Domain.Entry<E> entry : entries) {
      repeated.add(new Domain.Entry<E>(entry.value(), multiplicity));
    }
    return new Domain<E>(repeated, componentType);
  }

  /**
   * Returns a domain with the same entries, ordered by the natural ordering of their values.
   *
   * @return a new domain in natural order.
   * @throws ClassCastException if the values are not {@link Comparable}.
   */
  @SuppressWarnings("unchecked")
  public Domain<E> sorted() {
    return sorted((Comparator<? super E>)Comparator.naturalOrder());
  }

  /**
   * Returns a domain with the same entries, ordered by the specified comparator.
   *
   * @param comparator the order of the values.
   * @return a new domain in the order of the comparator.
   * @throws NullPointerException if the comparator is null.
   */
  public Domain<E> sorted(final Comparator<? super E> comparator) {
    Objects.requireNonNull(comparator, "comparator");
    final List<Domain.Entry<E>> ordered = new ArrayList<Domain.Entry<E>>(entries);
    ordered.sort(Comparator.comparing(Domain.Entry::value, comparator));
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
   * Starts configuring the permutations of every value of this domain, the same as
   * {@code arrange(totalSize())}.
   *
   * @return the permutations of the whole domain, ready to be put in an order.
   * @throws ArithmeticException if this domain has more than {@link Integer#MAX_VALUE}
   *     values, so the permutations would be longer than an array can be.
   */
  public Arrangement<E> arrangeAll() {
    if(totalSize > Integer.MAX_VALUE) {
      throw new ArithmeticException("the domain has " + totalSize + " values, so its permutations would be longer"
          + " than the " + Integer.MAX_VALUE + " elements an array can hold");
    }
    return arrange((int)totalSize);
  }

  @Override
  public boolean equals(final Object o) {
    if(this == o) {
      return true;
    }
    if(!(o instanceof Domain)) {
      return false;
    }
    final Domain<?> other = (Domain<?>)o;
    return componentType.equals(other.componentType) && entries.equals(other.entries);
  }

  @Override
  public int hashCode() {
    return 31 * componentType.hashCode() + entries.hashCode();
  }

  /**
   * Returns the entries in order, each value followed by {@code *} and its multiplicity when
   * that is more than one, as {@link Domain.Entry#toString()} writes it:
   * {@code Domain.of("b", "b", "b", "a", "c")} is {@code [b*3, a, c]}.  It is as long as the
   * number of distinct values, whatever their multiplicities.
   */
  @Override
  public String toString() {
    final StringBuilder result = new StringBuilder("[");
    for(int i = 0; i < entries.size(); i++) {
      if(i > 0) {
        result.append(", ");
      }
      final Domain.Entry<E> entry = entries.get(i);
      result.append(entry.multiplicity() == 1 ? String.valueOf(entry.value()) : entry.toString());
    }
    return result.append(']').toString();
  }

  /**
   * The view that {@link Domain#asList()} returns: every value, repeated as many times as it
   * appears, read from the entries.
   *
   * @param <E> the type of the values.
   */
  private static final class Flat<E> extends AbstractList<E> implements RandomAccess {
    private final List<Domain.Entry<E>> entries;
    /** The index after the last copy of each entry. */
    private final int[] ends;
    private final int size;

    Flat(final List<Domain.Entry<E>> entries, final int size) {
      this.entries = entries;
      this.size = size;
      this.ends = new int[entries.size()];
      int end = 0;
      for(int i = 0; i < ends.length; i++) {
        end += entries.get(i).multiplicity();
        ends[i] = end;
      }
    }

    @Override
    public E get(final int index) {
      Objects.checkIndex(index, size);
      // the first entry whose end is past the index.
      int found = Arrays.binarySearch(ends, index + 1);
      return entries.get(found >= 0 ? found : -found - 1).value();
    }

    @Override
    public int size() {
      return size;
    }

    @Override
    public int indexOf(final Object o) {
      for(int i = 0; i < ends.length; i++) {
        if(entries.get(i).value().equals(o)) {
          return i == 0 ? 0 : ends[i - 1];
        }
      }
      return -1;
    }

    @Override
    public int lastIndexOf(final Object o) {
      for(int i = 0; i < ends.length; i++) {
        if(entries.get(i).value().equals(o)) {
          return ends[i] - 1;
        }
      }
      return -1;
    }

    @Override
    public boolean contains(final Object o) {
      return indexOf(o) >= 0;
    }

    @Override
    public Iterator<E> iterator() {
      return new Iterator<E>() {
        private int entry = 0;
        private int copies = 0;

        @Override
        public boolean hasNext() {
          return entry < ends.length;
        }

        @Override
        public E next() {
          if(entry >= ends.length) {
            throw new NoSuchElementException();
          }
          final Domain.Entry<E> current = entries.get(entry);
          if(++copies == current.multiplicity()) {
            entry++;
            copies = 0;
          }
          return current.value();
        }
      };
    }
  }

  /**
   * A distinct value of a {@link Domain} with its multiplicity.
   *
   * @param <E> the type of the value.
   */
  public static final class Entry<E> {
    private final E value;
    private final int multiplicity;

    private Entry(final E value, final int multiplicity) {
      this.value = value;
      this.multiplicity = multiplicity;
    }

    /**
     * Returns the value.
     *
     * @return the value.
     */
    public E value() {
      return value;
    }

    /**
     * Returns the number of times the value appears in the domain.
     *
     * @return the multiplicity, at least one.
     */
    public int multiplicity() {
      return multiplicity;
    }

    @Override
    public boolean equals(final Object o) {
      if(this == o) {
        return true;
      }
      if(!(o instanceof Domain.Entry)) {
        return false;
      }
      final Domain.Entry<?> other = (Domain.Entry<?>)o;
      return multiplicity == other.multiplicity && value.equals(other.value);
    }

    @Override
    public int hashCode() {
      return 31 * value.hashCode() + multiplicity;
    }

    @Override
    public String toString() {
      return value + "*" + multiplicity;
    }
  }
}
