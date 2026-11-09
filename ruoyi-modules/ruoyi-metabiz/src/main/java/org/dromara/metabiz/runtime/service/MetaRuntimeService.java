package org.dromara.metabiz.runtime.service;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.mybatis.utils.IdGeneratorUtil;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.metabiz.ext.MetaActionHandler;
import org.dromara.metabiz.ext.MetaFieldHandler;
import org.dromara.metabiz.ext.MetaRecordHandler;
import org.dromara.metabiz.ext.registry.MetaHandlerRegistry;
import org.dromara.metabiz.meta.domain.MetaActionEntity;
import org.dromara.metabiz.meta.domain.MetaFieldEntity;
import org.dromara.metabiz.meta.service.MetaDefinitionService;
import org.dromara.metabiz.permission.MetaPermissionService;
import org.dromara.metabiz.runtime.model.MetaActionRequest;
import org.dromara.metabiz.runtime.model.MetaQueryRequest;
import org.dromara.metabiz.runtime.model.PublishedMeta;
import org.dromara.metabiz.runtime.sql.DynamicSqlBuilder;
import org.dromara.metabiz.runtime.sql.SqlIdentifiers;
import org.dromara.metabiz.workflow.service.WorkflowLockService;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
@Service @RequiredArgsConstructor
public class MetaRuntimeService {
  private final MetaDefinitionService definitionService;
  private final MetaPermissionService permissionService;
  private final MetaHandlerRegistry handlerRegistry;
  private final NamedParameterJdbcTemplate jdbc;
  private final MetaRefEnricher refEnricher;
  private final WorkflowLockService workflowLockService;
  private final DynamicSqlBuilder sqlBuilder = new DynamicSqlBuilder();

  public PublishedMeta meta(String apiCode) {
    permissionService.checkObject(apiCode, "list");
    return definitionService.requirePublished(apiCode);
  }

  public PageResult<Map<String, Object>> query(String apiCode, MetaQueryRequest req) {
    permissionService.checkObject(apiCode, "list");
    PublishedMeta meta = definitionService.requirePublished(apiCode);
    if (req == null) req = new MetaQueryRequest();
    var built = sqlBuilder.buildSelect(meta, req, (where, params) -> permissionService.appendRecordScope(meta, where, params));
    Long total = jdbc.queryForObject(built.countSql(), built.params(), Long.class);
    List<Map<String, Object>> rows = jdbc.queryForList(built.sql(), built.params());
    refEnricher.enrich(meta, rows);
    for (Map<String, Object> row : rows) {
      enrich(meta, row);
      stripHiddenFields(meta, row);
    }
    return PageResult.build(rows, total == null ? 0 : total);
  }

  public Map<String, Object> get(String apiCode, Object id) {
    permissionService.checkObject(apiCode, "query");
    PublishedMeta meta = definitionService.requirePublished(apiCode);
    Map<String, Object> row = loadById(meta, id);
    if (row == null) throw new ServiceException("记录不存在");
    // 记录范围：无权限则当不存在
    if (!permissionService.canAccessRecord(meta, row)) throw new ServiceException("记录不存在");
    enrich(meta, row);
    refEnricher.enrich(meta, List.of(row));
    stripHiddenFields(meta, row);
    return row;
  }

  @Transactional(rollbackFor = Exception.class)
  public Object create(String apiCode, Map<String, Object> body) {
    permissionService.checkObject(apiCode, "add");
    PublishedMeta meta = definitionService.requirePublished(apiCode);
    Map<String, Object> data = new LinkedHashMap<>(body == null ? Map.of() : body);
    filterEditable(meta, data);
    applyDefaults(meta, data, true);
    workflowLockService.assertChildWritable(apiCode, data);
    invokeRecordBefore(meta, data, true);
    invokeFieldBefore(meta, data, true);
    Long id = IdGeneratorUtil.nextLongId();
    data.put(pkFieldCode(meta), id);
    insertRow(meta, data, id);
    invokeFieldAfter(meta, data, true);
    invokeRecordAfter(meta, data, true);
    return id;
  }

  @Transactional(rollbackFor = Exception.class)
  public void update(String apiCode, Map<String, Object> body) {
    permissionService.checkObject(apiCode, "edit");
    PublishedMeta meta = definitionService.requirePublished(apiCode);
    Map<String, Object> data = new LinkedHashMap<>(body == null ? Map.of() : body);
    filterEditable(meta, data);
    Object id = data.get(pkFieldCode(meta));
    if (id == null) throw new ServiceException("缺少主键");
    if (loadById(meta, id) == null) throw new ServiceException("记录不存在");
    workflowLockService.assertMainWritable(apiCode, id);
    workflowLockService.assertChildWritable(apiCode, data);
    invokeRecordBefore(meta, data, false);
    invokeFieldBefore(meta, data, false);
    updateRow(meta, data, id);
    invokeFieldAfter(meta, data, false);
    invokeRecordAfter(meta, data, false);
  }

  @Transactional(rollbackFor = Exception.class)
  public void remove(String apiCode, List<Object> ids) {
    permissionService.checkObject(apiCode, "remove");
    PublishedMeta meta = definitionService.requirePublished(apiCode);
    if (ids == null || ids.isEmpty()) return;
    for (Object id : ids) {
      workflowLockService.assertMainWritable(apiCode, id);
    }
    String table = SqlIdentifiers.quote(meta.getObject().getTableName());
    String pk = SqlIdentifiers.quote(meta.getObject().getPkColumn());
    String logicCol = meta.getObject().getLogicDeleteColumn();
    Map<String, Object> p = new HashMap<>();
    p.put("ids", ids);
    p.put("u", Optional.ofNullable(LoginHelper.getUserId()).orElse(0L));
    if (logicCol != null && !logicCol.isBlank()) {
      p.put("del", meta.getObject().getLogicDeleteValue() == null ? "1" : meta.getObject().getLogicDeleteValue());
      jdbc.update("UPDATE " + table + " SET " + SqlIdentifiers.quote(logicCol) + " = :del, update_by=:u, update_time=NOW() WHERE " + pk + " IN (:ids)", p);
    } else {
      jdbc.update("DELETE FROM " + table + " WHERE " + pk + " IN (:ids)", p);
    }
  }

  public Object action(String apiCode, String actionCode, MetaActionRequest request) {
    PublishedMeta meta = definitionService.requirePublished(apiCode);
    MetaActionEntity action = meta.getActions().stream().filter(a -> actionCode.equals(a.getActionCode())).findFirst()
      .orElseThrow(() -> new ServiceException("动作不存在: " + actionCode));
    String suffix = action.getPermSuffix() == null || action.getPermSuffix().isBlank() ? "edit" : action.getPermSuffix();
    permissionService.checkObject(apiCode, suffix);
    MetaActionHandler handler = handlerRegistry.action(action.getHandlerKey());
    if (handler == null) throw new ServiceException("未注册 ActionHandler: " + action.getHandlerKey());
    MetaActionRequest req = request == null ? new MetaActionRequest() : request;
    if (req.getParams() == null) req.setParams(new HashMap<>());
    // 合并 Action.extJson（如 workflowSubmit.flowCode），请求参数优先
    if (action.getExtJson() != null && !action.getExtJson().isBlank()) {
      try {
        @SuppressWarnings("unchecked")
        Map<String, Object> ext = org.dromara.common.json.utils.JsonUtils.parseObject(action.getExtJson(), Map.class);
        if (ext != null) {
          for (Map.Entry<String, Object> e : ext.entrySet()) {
            req.getParams().putIfAbsent(e.getKey(), e.getValue());
          }
        }
      } catch (Exception ignore) {}
    }
    req.getParams().putIfAbsent("_actionCode", actionCode);
    return handler.handle(meta, req);
  }

  private void enrich(PublishedMeta meta, Map<String, Object> row) {
    invokeRecordAfterLoad(meta, row);
    for (MetaFieldEntity f : meta.getFields()) {
      if (f.getHandlerKey() == null || f.getHandlerKey().isBlank()) continue;
      MetaFieldHandler h = handlerRegistry.field(f.getHandlerKey());
      if (h != null) h.enrichLoad(meta, row);
    }
  }

  private void invokeFieldBefore(PublishedMeta meta, Map<String, Object> row, boolean insert) {
    Set<String> seen = new HashSet<>();
    for (MetaFieldEntity f : meta.getFields()) {
      if (f.getHandlerKey() == null || f.getHandlerKey().isBlank() || !seen.add(f.getHandlerKey())) continue;
      MetaFieldHandler h = handlerRegistry.field(f.getHandlerKey());
      if (h != null) h.beforePersist(meta, row, insert);
    }
  }
  private void invokeFieldAfter(PublishedMeta meta, Map<String, Object> row, boolean insert) {
    Set<String> seen = new HashSet<>();
    for (MetaFieldEntity f : meta.getFields()) {
      if (f.getHandlerKey() == null || f.getHandlerKey().isBlank() || !seen.add(f.getHandlerKey())) continue;
      MetaFieldHandler h = handlerRegistry.field(f.getHandlerKey());
      if (h != null) h.afterPersist(meta, row, insert);
    }
  }
  private void invokeRecordBefore(PublishedMeta meta, Map<String, Object> row, boolean insert) {
    for (String key : splitHandlers(meta.getObject().getRecordHandlers())) {
      MetaRecordHandler h = handlerRegistry.record(key);
      if (h != null) h.beforePersist(meta, row, insert);
    }
  }
  private void invokeRecordAfter(PublishedMeta meta, Map<String, Object> row, boolean insert) {
    for (String key : splitHandlers(meta.getObject().getRecordHandlers())) {
      MetaRecordHandler h = handlerRegistry.record(key);
      if (h != null) h.afterPersist(meta, row, insert);
    }
  }
  private void invokeRecordAfterLoad(PublishedMeta meta, Map<String, Object> row) {
    for (String key : splitHandlers(meta.getObject().getRecordHandlers())) {
      MetaRecordHandler h = handlerRegistry.record(key);
      if (h != null) h.afterLoad(meta, row);
    }
  }
  private List<String> splitHandlers(String raw) {
    if (raw == null || raw.isBlank()) return List.of();
    return Arrays.stream(raw.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
  }

  private String pkFieldCode(PublishedMeta meta) {
    String pkCol = meta.getObject().getPkColumn();
    for (MetaFieldEntity f : meta.getFields()) {
      if (pkCol.equals(f.getColumnName())) return f.getFieldCode();
    }
    return toCamel(pkCol);
  }

  private void applyDefaults(PublishedMeta meta, Map<String, Object> data, boolean insert) {
    for (MetaFieldEntity f : meta.getFields()) {
      if (!insert) continue;
      if (data.get(f.getFieldCode()) == null && f.getDefaultValue() != null) {
        data.put(f.getFieldCode(), f.getDefaultValue());
      }
    }
  }

  private Map<String, Object> loadById(PublishedMeta meta, Object id) {
    MetaQueryRequest req = new MetaQueryRequest();
    req.setPageNum(1); req.setPageSize(1);
    MetaQueryRequest.Filter f = new MetaQueryRequest.Filter();
    f.setField(pkFieldCode(meta)); f.setOp("eq"); f.setValue(id);
    req.setFilters(List.of(f));
    var built = sqlBuilder.buildSelect(meta, req);
    List<Map<String, Object>> rows = jdbc.queryForList(built.sql(), built.params());
    return rows.isEmpty() ? null : rows.get(0);
  }

  private void insertRow(PublishedMeta meta, Map<String, Object> data, Long id) {
    String table = SqlIdentifiers.quote(meta.getObject().getTableName());
    List<String> cols = new ArrayList<>();
    List<String> vals = new ArrayList<>();
    Map<String, Object> params = new HashMap<>();
    cols.add(SqlIdentifiers.quote(meta.getObject().getPkColumn()));
    vals.add(":pk");
    params.put("pk", id);
    Map<String, String> map = meta.fieldCodeToColumn();
    for (Map.Entry<String, String> e : map.entrySet()) {
      if (e.getValue().equals(meta.getObject().getPkColumn())) continue;
      if (!data.containsKey(e.getKey())) continue;
      String p = "c_" + e.getKey();
      cols.add(SqlIdentifiers.quote(e.getValue()));
      vals.add(":" + p);
      params.put(p, data.get(e.getKey()));
    }
    // audit + logic delete defaults
    addIfMissingColumn(meta, cols, vals, params, "del_flag", "0");
    addAuditInsert(cols, vals, params);
    jdbc.update("INSERT INTO " + table + "(" + String.join(",", cols) + ") VALUES(" + String.join(",", vals) + ")", params);
  }

  private void updateRow(PublishedMeta meta, Map<String, Object> data, Object id) {
    String table = SqlIdentifiers.quote(meta.getObject().getTableName());
    String pk = SqlIdentifiers.quote(meta.getObject().getPkColumn());
    List<String> sets = new ArrayList<>();
    Map<String, Object> params = new HashMap<>();
    params.put("pk", id);
    Map<String, String> map = meta.fieldCodeToColumn();
    for (Map.Entry<String, String> e : map.entrySet()) {
      if (e.getValue().equals(meta.getObject().getPkColumn())) continue;
      if (!data.containsKey(e.getKey())) continue;
      MetaFieldEntity field = meta.fieldByCode(e.getKey());
      if (field != null && !permissionService.canEditField(meta, e.getKey())) continue;
      String p = "c_" + e.getKey();
      sets.add(SqlIdentifiers.quote(e.getValue()) + "=:" + p);
      params.put(p, data.get(e.getKey()));
    }
    sets.add(SqlIdentifiers.quote("update_by") + "=:u");
    sets.add(SqlIdentifiers.quote("update_time") + "=NOW()");
    params.put("u", Optional.ofNullable(LoginHelper.getUserId()).orElse(0L));
    if (sets.size() <= 2) throw new ServiceException("无更新字段");
    jdbc.update("UPDATE " + table + " SET " + String.join(",", sets) + " WHERE " + pk + "=:pk", params);
  }

  private void addIfMissingColumn(PublishedMeta meta, List<String> cols, List<String> vals, Map<String, Object> params, String col, Object val) {
    String logic = meta.getObject().getLogicDeleteColumn();
    if (logic == null || !logic.equals(col)) {
      // still allow common audit cols
    }
    String q = SqlIdentifiers.quote(col);
    if (cols.contains(q)) return;
    // only add known audit/logic columns if table likely has them (base_* / meta style)
    cols.add(q); vals.add(":" + col); params.put(col, val);
  }

  private void addAuditInsert(List<String> cols, List<String> vals, Map<String, Object> params) {
    Long uid = Optional.ofNullable(LoginHelper.getUserId()).orElse(0L);
    Long dept = Optional.ofNullable(LoginHelper.getDeptId()).orElse(0L);
    if (!cols.contains(SqlIdentifiers.quote("create_by"))) { cols.add(SqlIdentifiers.quote("create_by")); vals.add(":create_by"); params.put("create_by", uid); }
    if (!cols.contains(SqlIdentifiers.quote("create_dept"))) { cols.add(SqlIdentifiers.quote("create_dept")); vals.add(":create_dept"); params.put("create_dept", dept); }
    if (!cols.contains(SqlIdentifiers.quote("create_time"))) { cols.add(SqlIdentifiers.quote("create_time")); vals.add("NOW()"); }
  }


  private void filterEditable(PublishedMeta meta, Map<String, Object> data) {
    List<String> drop = new ArrayList<>();
    String pk = pkFieldCode(meta);
    for (String k : data.keySet()) {
      if (k.equals(pk)) continue;
      if (meta.fieldByCode(k) != null && !permissionService.canEditField(meta, k)) drop.add(k);
    }
    drop.forEach(data::remove);
  }

  private void stripHiddenFields(PublishedMeta meta, Map<String, Object> row) {
    if (row == null) return;
    List<String> hide = new ArrayList<>();
    for (String key : new ArrayList<>(row.keySet())) {
      if (key.endsWith("Label")) continue;
      if ("createBy".equals(key) || "createDept".equals(key)) continue;
      if (!permissionService.canViewField(meta, key) && meta.fieldByCode(key) != null) hide.add(key);
    }
    for (String h : hide) {
      row.remove(h);
      row.remove(h + "Label");
    }
  }

  private String toCamel(String col) {
    if (col == null || !col.contains("_")) return col;
    StringBuilder sb = new StringBuilder(); boolean up = false;
    for (char ch : col.toCharArray()) {
      if (ch == '_') { up = true; continue; }
      sb.append(up ? Character.toUpperCase(ch) : ch); up = false;
    }
    return sb.toString();
  }
}
