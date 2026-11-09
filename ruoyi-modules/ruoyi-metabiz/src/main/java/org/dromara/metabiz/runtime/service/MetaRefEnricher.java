package org.dromara.metabiz.runtime.service;

import lombok.RequiredArgsConstructor;
import org.dromara.metabiz.meta.domain.MetaFieldEntity;
import org.dromara.metabiz.meta.service.MetaDefinitionService;
import org.dromara.metabiz.runtime.model.PublishedMeta;
import org.dromara.metabiz.runtime.sql.SqlIdentifiers;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * 关联字段显示名：按字段 widget=metaPicker 批量解析，不按 apiCode 分支。
 * 结果写入 row 的 {fieldCode}Label。
 */
@Component
@RequiredArgsConstructor
public class MetaRefEnricher {

    private final MetaDefinitionService definitionService;
    private final NamedParameterJdbcTemplate jdbc;

    public void enrich(PublishedMeta meta, List<Map<String, Object>> rows) {
        if (rows == null || rows.isEmpty()) return;
        for (MetaFieldEntity f : meta.getFields()) {
            if (!"metaPicker".equals(f.getWidget())) continue;
            if (f.getRefApiCode() == null || f.getRefApiCode().isBlank()) continue;
            String labelField = f.getRefLabelField();
            if (labelField == null || labelField.isBlank()) continue;
            Set<Object> ids = new LinkedHashSet<>();
            for (Map<String, Object> row : rows) {
                Object v = row.get(f.getFieldCode());
                if (v != null && !String.valueOf(v).isBlank()) ids.add(v);
            }
            if (ids.isEmpty()) continue;
            Map<Object, String> labels = loadLabels(f.getRefApiCode(), labelField, ids);
            String outKey = f.getFieldCode() + "Label";
            for (Map<String, Object> row : rows) {
                Object v = row.get(f.getFieldCode());
                if (v == null) continue;
                String lab = labels.get(coerceKey(v));
                if (lab == null) lab = labels.get(v);
                if (lab != null) row.put(outKey, lab);
            }
        }
    }

    private Map<Object, String> loadLabels(String refApiCode, String labelFieldCode, Set<Object> ids) {
        PublishedMeta ref = definitionService.requirePublished(refApiCode);
        MetaFieldEntity labelField = ref.fieldByCode(labelFieldCode);
        if (labelField == null || labelField.getColumnName() == null) return Map.of();
        String table = SqlIdentifiers.quote(ref.getObject().getTableName());
        String pk = SqlIdentifiers.quote(ref.getObject().getPkColumn());
        String labCol = SqlIdentifiers.quote(labelField.getColumnName());
        String del = ref.getObject().getLogicDeleteColumn();
        String sql = "SELECT " + pk + " AS id, " + labCol + " AS lab FROM " + table + " WHERE " + pk + " IN (:ids)";
        Map<String, Object> params = new HashMap<>();
        params.put("ids", ids);
        if (del != null && !del.isBlank()) {
            sql += " AND " + SqlIdentifiers.quote(del) + " = :del";
            params.put("del", ref.getObject().getLogicNotDeleteValue() == null ? "0" : ref.getObject().getLogicNotDeleteValue());
        }
        Map<Object, String> map = new HashMap<>();
        jdbc.query(sql, params, rs -> {
            Object id = rs.getObject("id");
            String lab = rs.getString("lab");
            map.put(coerceKey(id), lab);
            map.put(id, lab);
        });
        return map;
    }

    private Object coerceKey(Object id) {
        if (id == null) return null;
        if (id instanceof Number) return ((Number) id).longValue();
        try { return Long.valueOf(String.valueOf(id)); } catch (Exception e) { return String.valueOf(id); }
    }
}
