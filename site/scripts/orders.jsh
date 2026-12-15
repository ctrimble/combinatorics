// Prints the example sequences and support checks shown on the order pages,
// as JSON. Every order is tried on the same set of domains, and each result is
// either the full list or the message order() rejects the domain with.
//
// Run from the repository root after building the library:
//   jshell --class-path combinatorics/target/classes site/scripts/orders.jsh > site/src/data/orders.json
import com.xiantrimble.combinatorics.*;
import java.util.function.Supplier;

StringBuilder out = new StringBuilder("{\n");
boolean firstOrder = true;

String str(String s) {
  return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
}

String row(Object[] row) {
  StringBuilder s = new StringBuilder("[");
  for (int i = 0; i < row.length; i++) {
    if (i > 0) s.append(", ");
    s.append(row[i] instanceof Number ? row[i].toString() : str(String.valueOf(row[i])));
  }
  return s.append("]").toString();
}

record Case(String id, String label, String setup, Supplier<Combinatoric<?>> make) {}

String caseJson(Case c) {
  StringBuilder s = new StringBuilder("      {\n");
  s.append("        \"id\": ").append(str(c.id())).append(",\n");
  s.append("        \"label\": ").append(str(c.label())).append(",\n");
  s.append("        \"code\": ").append(str(c.setup())).append(",\n");
  try {
    Combinatoric<?> list = c.make().get();
    s.append("        \"size\": ").append(list.longSize()).append(",\n");
    s.append("        \"rows\": [");
    int i = 0;
    for (Object[] r : list) {
      s.append(i++ == 0 ? "\n          " : ",\n          ").append(row(r));
    }
    s.append("\n        ]\n");
  } catch (IllegalArgumentException e) {
    s.append("        \"error\": ").append(str(e.getMessage())).append("\n");
  }
  return s.append("      }").toString();
}

void order(String key, List<Case> cases) {
  if (!firstOrder) out.append(",\n");
  firstOrder = false;
  out.append("  ").append(str(key)).append(": {\n    \"cases\": [\n");
  for (int i = 0; i < cases.size(); i++) {
    if (i > 0) out.append(",\n");
    out.append(caseJson(cases.get(i)));
  }
  out.append("\n    ]\n  }");
}

List<Case> combinationCases(CombinationOrder o) {
  String ord = ".order(CombinationOrder." + o.name() + ")";
  return List.of(
      new Case("set", "Distinct values", "Domain.of(1, 2, 3, 4, 5).choose(3)" + ord,
          () -> Domain.of(1, 2, 3, 4, 5).choose(3).order(o)),
      new Case("unrestricted", "Unrestricted repetition", "Domain.of(1, 2, 3).choose(3).unrestrictedRepetition()" + ord,
          () -> Domain.of(1, 2, 3).choose(3).unrestrictedRepetition().order(o)),
      new Case("restricted", "Restricted repetition", "Domain.of(1, 1, 2, 2, 3).choose(3)" + ord,
          () -> Domain.of(1, 1, 2, 2, 3).choose(3).order(o)));
}

List<Case> permutationCases(PermutationOrder o) {
  String ord = ".order(PermutationOrder." + o.name() + ")";
  List<Case> cases = new ArrayList<>(List.of(
      new Case("set", "Distinct values, every element", "Domain.of(1, 2, 3, 4).arrange(4)" + ord,
          () -> Domain.of(1, 2, 3, 4).arrange(4).order(o)),
      new Case("set-short", "Distinct values, shorter", "Domain.of(1, 2, 3, 4).arrange(2)" + ord,
          () -> Domain.of(1, 2, 3, 4).arrange(2).order(o)),
      new Case("unrestricted", "Unrestricted repetition", "Domain.of(1, 2, 3).arrange(3).unrestrictedRepetition()" + ord,
          () -> Domain.of(1, 2, 3).arrange(3).unrestrictedRepetition().order(o)),
      new Case("multiset", "Repeated values, every element", "Domain.of(1, 1, 2, 2, 3).arrange(5)" + ord,
          () -> Domain.of(1, 1, 2, 2, 3).arrange(5).order(o)),
      new Case("multiset-short", "Repeated values, shorter", "Domain.of(1, 1, 2, 2, 3).arrange(3)" + ord,
          () -> Domain.of(1, 1, 2, 2, 3).arrange(3).order(o))));
  if (o == PermutationOrder.TWO_CHANGE) {
    cases.add(new Case("two-change-step", "A two-change step", "Domain.of(1, 1, 2, 3).arrange(2)" + ord,
        () -> Domain.of(1, 1, 2, 3).arrange(2).order(o)));
  }
  return cases;
}

for (CombinationOrder o : CombinationOrder.values()) order("combination." + o.name(), combinationCases(o));
for (PermutationOrder o : PermutationOrder.values()) order("permutation." + o.name(), permutationCases(o));

out.append("\n}\n");
System.out.print(out);
/exit
