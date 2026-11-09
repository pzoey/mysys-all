package org.dromara.metabiz.ui;

import lombok.RequiredArgsConstructor;
import org.dromara.common.json.utils.JsonUtils;
import org.dromara.metabiz.meta.domain.*;
import org.dromara.metabiz.permission.MetaPermissionService;
import org.dromara.metabiz.runtime.model.PublishedMeta;
import org.springframework.stereotype.Component;

import java.util.*;

/** 组装前端壳元数据：含布局、字段只读/隐藏、关联配置。 */
@Component
@RequiredArgsConstructor
public class MetaUiAssembler {

    private final MetaPermissionService permissionService;

    public Map<String, Object> toUiMeta(PublishedMeta meta) {
        Map<String, Object> root = new LinkedHashMap<>();
        MetaObjectEntity o = meta.getObject();
        root.put("apiCode", o.getApiCode());
        root.put("objectName", o.getObjectName());
        root.put("pkField", resolvePkField(meta));
        root.put("versionNo", meta.getVersion().getVersionNo());
        root.put("versionId", String.valueOf(meta.getVersion().getVersionId()));
        root.put("recordScope", o.getRecordScope() == null ? "none" : o.getRecordScope());

        List<Map<String, Object>> fields = new ArrayList<>();
        for (MetaFieldEntity f : meta.getFields()) {
            if (!permissionService.canViewField(meta, f.getFieldCode())) {
                continue;
            }
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("fieldCode", f.getFieldCode());
            m.put("fieldLabel", f.getFieldLabel());
            m.put("dataType", f.getDataType());
            m.put("widget", f.getWidget());
            m.put("handlerKey", f.getHandlerKey());
            m.put("dictType", f.getDictType());
            m.put("refApiCode", f.getRefApiCode());
            m.put("refLabelField", f.getRefLabelField());
            m.put("required", "1".equals(f.getRequiredFlag()));
            m.put("searchable", "1".equals(f.getSearchable()));
            m.put("sortable", "1".equals(f.getSortable()));
            m.put("listShow", "1".equals(f.getListShow()));
            m.put("formShow", "1".equals(f.getFormShow()));
            m.put("virtual", "1".equals(f.getVirtualFlag()));
            m.put("defaultValue", f.getDefaultValue());
            m.put("orderNum", f.getOrderNum());
            m.put("extJson", f.getExtJson());
            m.put("readonly", !permissionService.canEditField(meta, f.getFieldCode()));
            fields.add(m);
        }
        root.put("fields", fields);

        List<Map<String, Object>> actions = new ArrayList<>();
        for (MetaActionEntity a : meta.getActions()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("actionCode", a.getActionCode());
            m.put("actionName", a.getActionName());
            m.put("actionType", a.getActionType());
            m.put("handlerKey", a.getHandlerKey());
            m.put("permSuffix", a.getPermSuffix());
            m.put("extJson", a.getExtJson());
            actions.add(m);
        }
        root.put("actions", actions);

        List<Map<String, Object>> relations = new ArrayList<>();
        for (MetaRelationEntity r : meta.getRelations()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("relationCode", r.getRelationCode());
            m.put("targetApiCode", r.getTargetApiCode());
            m.put("relationType", r.getRelationType());
            m.put("localField", r.getLocalField());
            m.put("targetField", r.getTargetField());
            relations.add(m);
        }
        root.put("relations", relations);

        Map<String, Object> views = new LinkedHashMap<>();
        for (MetaViewEntity v : meta.getViews()) {
            Map<String, Object> vm = new LinkedHashMap<>();
            vm.put("viewCode", v.getViewCode());
            vm.put("viewType", v.getViewType());
            vm.put("layout", parseLayout(v.getLayoutJson()));
            views.put(v.getViewCode(), vm);
            if ("list".equals(v.getViewType()) && !views.containsKey("list")) views.put("list", vm);
            if ("form".equals(v.getViewType()) && !views.containsKey("form")) views.put("form", vm);
        }
        root.put("views", views);
        return root;
    }

    private Object parseLayout(String json) {
        if (json == null || json.isBlank()) return null;
        try {
            return JsonUtils.parseObject(json, Object.class);
        } catch (Exception e) {
            return null;
        }
    }

    private String resolvePkField(PublishedMeta meta) {
        String pkCol = meta.getObject().getPkColumn();
        for (MetaFieldEntity f : meta.getFields()) {
            if (pkCol.equals(f.getColumnName())) return f.getFieldCode();
        }
        return pkCol;
    }
}
