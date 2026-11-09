package org.dromara.metabiz.runtime.sql;
import org.dromara.common.core.exception.ServiceException;
import java.util.regex.Pattern;
public final class SqlIdentifiers {
  private static final Pattern IDENT = Pattern.compile("^[A-Za-z_][A-Za-z0-9_]*$");
  private SqlIdentifiers() {}
  public static String requireIdent(String name, String tip) {
    if (name == null || !IDENT.matcher(name).matches()) {
      throw new ServiceException("非法标识符(" + tip + "): " + name);
    }
    return name;
  }
  public static String quote(String ident) {
    return "`" + requireIdent(ident, "ident") + "`";
  }
}
