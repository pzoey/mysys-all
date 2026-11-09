package org.dromara.metabiz.runtime.sql;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.metabiz.meta.domain.MetaFieldEntity;
import org.dromara.metabiz.runtime.dsl.QueryOperators;
import org.dromara.metabiz.runtime.model.MetaQueryRequest;
import org.dromara.metabiz.runtime.model.PublishedMeta;
import java.util.*;
public class DynamicSqlBuilder {
  public record BuiltQuery(String sql, String countSql, Map<String, Object> params) {}
  @FunctionalInterface
  public interface ScopeAppender { void accept(StringBuilder where, Map<String, Object> params); }

  public BuiltQuery buildSelect(PublishedMeta meta, MetaQueryRequest req) {
    return buildSelect(meta, req, null);
  }

  public BuiltQuery buildSelect(PublishedMeta meta, MetaQueryRequest req, ScopeAppender scopeAppender) {
    Map<String, String> codeToCol = meta.fieldCodeToColumn();
    String table = SqlIdentifiers.quote(meta.getObject().getTableName());
    String pk = SqlIdentifiers.quote(meta.getObject().getPkColumn());
    List<String> selectCols = new ArrayList<>();
    for (MetaFieldEntity f : meta.getFields()) {
      if ("1".equals(f.getVirtualFlag()) || f.getColumnName() == null || f.getColumnName().isBlank()) continue;
      selectCols.add(SqlIdentifiers.quote(f.getColumnName()) + " AS " + SqlIdentifiers.quote(f.getFieldCode()));
    }
    if (selectCols.isEmpty()) throw new ServiceException("对象无物理字段可查询");
    // 审计列供记录范围校验（不在字段元数据中也要可读）
    Set<String> selected = new HashSet<>();
    for (MetaFieldEntity f : meta.getFields()) {
      if (f.getFieldCode() != null) selected.add(f.getFieldCode());
    }
    if (!selected.contains("createBy")) {
      selectCols.add(SqlIdentifiers.quote("create_by") + " AS " + SqlIdentifiers.quote("createBy"));
    }
    if (!selected.contains("createDept")) {
      selectCols.add(SqlIdentifiers.quote("create_dept") + " AS " + SqlIdentifiers.quote("createDept"));
    }
    StringBuilder where = new StringBuilder(" WHERE 1=1 ");
    Map<String, Object> params = new HashMap<>();
    appendLogicDelete(meta, where, params);
    if (scopeAppender != null) scopeAppender.accept(where, params);
    int idx = 0;
    if (req.getFilters() != null) {
      for (MetaQueryRequest.Filter filter : req.getFilters()) {
        if (filter == null || filter.getField() == null) continue;
        String col = codeToCol.get(filter.getField());
        if (col == null) throw new ServiceException("过滤字段不在白名单: " + filter.getField());
        String op = QueryOperators.normalize(filter.getOp());
        if (!QueryOperators.isAllowed(op)) throw new ServiceException("非法操作符: " + filter.getOp());
        String p = "p" + (idx++);
        String qcol = SqlIdentifiers.quote(col);
        switch (op) {
          case "eq" -> { where.append(" AND ").append(qcol).append(" = :").append(p); params.put(p, filter.getValue()); }
          case "ne" -> { where.append(" AND ").append(qcol).append(" <> :").append(p); params.put(p, filter.getValue()); }
          case "like" -> { where.append(" AND ").append(qcol).append(" LIKE :").append(p); params.put(p, "%" + String.valueOf(filter.getValue()) + "%"); }
          case "gt" -> { where.append(" AND ").append(qcol).append(" > :").append(p); params.put(p, filter.getValue()); }
          case "gte" -> { where.append(" AND ").append(qcol).append(" >= :").append(p); params.put(p, filter.getValue()); }
          case "lt" -> { where.append(" AND ").append(qcol).append(" < :").append(p); params.put(p, filter.getValue()); }
          case "lte" -> { where.append(" AND ").append(qcol).append(" <= :").append(p); params.put(p, filter.getValue()); }
          case "isnull" -> where.append(" AND ").append(qcol).append(" IS NULL ");
          case "isnotnull" -> where.append(" AND ").append(qcol).append(" IS NOT NULL ");
          case "in" -> {
            Collection<?> coll = toCollection(filter.getValue());
            if (coll.isEmpty()) { where.append(" AND 1=0 "); break; }
            where.append(" AND ").append(qcol).append(" IN (:").append(p).append(")");
            params.put(p, coll);
          }
          case "between" -> {
            String p2 = "p" + (idx++);
            where.append(" AND ").append(qcol).append(" BETWEEN :").append(p).append(" AND :").append(p2);
            params.put(p, filter.getValue()); params.put(p2, filter.getValueTo());
          }
          default -> throw new ServiceException("未支持操作符: " + op);
        }
      }
    }
    StringBuilder order = new StringBuilder();
    if (req.getSorts() != null && !req.getSorts().isEmpty()) {
      List<String> parts = new ArrayList<>();
      for (MetaQueryRequest.Sort s : req.getSorts()) {
        String col = codeToCol.get(s.getField());
        if (col == null) throw new ServiceException("排序字段不在白名单: " + s.getField());
        MetaFieldEntity f = meta.fieldByCode(s.getField());
        if (f != null && !"1".equals(f.getSortable())) throw new ServiceException("字段不可排序: " + s.getField());
        String dir = "desc".equalsIgnoreCase(s.getOrder()) ? "DESC" : "ASC";
        parts.add(SqlIdentifiers.quote(col) + " " + dir);
      }
      if (!parts.isEmpty()) order.append(" ORDER BY ").append(String.join(", ", parts));
    } else {
      order.append(" ORDER BY ").append(pk).append(" DESC");
    }
    int pageNum = req.getPageNum() == null || req.getPageNum() < 1 ? 1 : req.getPageNum();
    int pageSize = req.getPageSize() == null || req.getPageSize() < 1 ? 10 : Math.min(req.getPageSize(), 200);
    int offset = (pageNum - 1) * pageSize;
    params.put("_limit", pageSize);
    params.put("_offset", offset);
    String base = "SELECT " + String.join(", ", selectCols) + " FROM " + table + where + order;
    String sql = base + " LIMIT :_limit OFFSET :_offset";
    String countSql = "SELECT COUNT(1) FROM " + table + where;
    return new BuiltQuery(sql, countSql, params);
  }

  public void appendLogicDelete(PublishedMeta meta, StringBuilder where, Map<String, Object> params) {
    String col = meta.getObject().getLogicDeleteColumn();
    if (col == null || col.isBlank()) return;
    where.append(" AND ").append(SqlIdentifiers.quote(col)).append(" = :_del");
    params.put("_del", meta.getObject().getLogicNotDeleteValue() == null ? "0" : meta.getObject().getLogicNotDeleteValue());
  }

  private Collection<?> toCollection(Object value) {
    if (value == null) return List.of();
    if (value instanceof Collection<?> c) return c;
    if (value.getClass().isArray()) return Arrays.asList((Object[]) value);
    return List.of(value);
  }
}
