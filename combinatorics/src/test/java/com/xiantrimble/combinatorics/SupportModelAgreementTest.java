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
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedClass;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * For every order in {@link SupportModel} and every domain and length in
 * {@link TestDomains#setups()}, the library supports exactly what the model accepts:
 * {@code supports}, {@code supportedOrders} and creation all agree with the rule the
 * documentation states.
 */
@ParameterizedClass(name = "{0} {1}")
@MethodSource("parameters")
public class SupportModelAgreementTest {

  public static Collection<Object[]> parameters() {
    List<Object[]> parameters = new ArrayList<Object[]>();
    for(SupportModel.Entry entry : SupportModel.ENTRIES) {
      for(TestDomains.Setup setup : TestDomains.setups()) {
        parameters.add(new Object[]{entry, setup});
      }
    }
    return parameters;
  }

  private final SupportModel.Entry entry;
  private final Domain<Object> domain;
  private final int k;
  private final String label;

  public SupportModelAgreementTest(SupportModel.Entry entry, TestDomains.Setup setup) {
    this.entry = entry;
    this.domain = setup.domain();
    this.k = setup.k();
    this.label = entry.name() + " " + setup;
  }

  private Set<? extends Enum<?>> supportedOrders() {
    return entry.kind() == SupportModel.Kind.COMBINATION ? domain.choose(k).supportedOrders()
        : domain.arrange(k).supportedOrders();
  }

  @Test
  public void supportIsWhatTheModelAccepts() {
    boolean accepted = entry.accepts(k, domain);
    assertEquals(accepted, entry.supports(k, domain), label + ": supports() disagrees with the model ("
        + entry.domains().rule + ")");
    assertEquals(accepted, supportedOrders().contains(entry.key()), label + ": supportedOrders() disagrees with the"
        + " model (" + entry.domains().rule + ")");
  }

  @Test
  public void creationFollowsTheModel() {
    if(entry.accepts(k, domain)) {
      Combinatoric<Object> created = entry.create(k, domain);
      assertSame(entry.implementation(), created.getClass(), label);
      assertEquals(k, created.k(), label);
      assertEquals(domain, created.domain(), label);
    }
    else {
      IllegalArgumentException refused = assertThrows(IllegalArgumentException.class, () -> entry.create(k, domain),
          label + " is created, but the model rejects it (" + entry.domains().rule + ")");
      assertTrue(refused.getMessage().startsWith(entry.key().name() + " "), refused.getMessage());
    }
  }
}
