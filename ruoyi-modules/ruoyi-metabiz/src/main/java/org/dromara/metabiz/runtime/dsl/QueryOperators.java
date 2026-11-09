package org.dromara.metabiz.runtime.dsl;
import java.util.Locale; import java.util.Set;
public final class QueryOperators {
  private QueryOperators() {}
  public static final Set<String> ALLOWED = Set.of(
    "eq","ne","like","in","between","gt","gte","lt","lte","isnull","isnotnull"
  );
  public static String normalize(String op) {
    if (op == null) return null;
    return op.trim().toLowerCase(Locale.ROOT);
  }
  public static boolean isAllowed(String op) { return ALLOWED.contains(normalize(op)); }
}
