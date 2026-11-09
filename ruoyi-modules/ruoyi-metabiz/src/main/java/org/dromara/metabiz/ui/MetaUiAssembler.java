package org.dromara.metabiz.ui;

import lombok.RequiredArgsConstructor;
import org.dromara.common.json.utils.JsonUtils;
import org.dromara.metabiz.meta.domain.*;
import org.dromara.metabiz.permission.MetaPermissionService;
import org.dromara.metabiz.runtime.model.PublishedMeta;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * 组装前端壳元数据：含布局、字段只读/隐藏、关联配置。
 * 多布局解析：角色分配 → is_default → 旧别名/default*；detail 缺省时用 form 只读兜底。
 */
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

        Map<String, MetaViewEntity> byCode = new LinkedHashMap<>();
        for (MetaViewEntity v : meta.getViews()) {
            if (v.getViewCode() != null) byCode.put(v.getViewCode(), v);
        }

        Map<String, Object> views = new LinkedHashMap<>();
        for (MetaViewEntity v : meta.getViews()) {
            views.put(v.getViewCode(), toViewMap(v));
        }

        String listCode = resolveViewCode(meta, "list", byCode);
        String formCode = resolveViewCode(meta, "form", byCode);
        String detailCode = resolveViewCode(meta, "detail", byCode);
        boolean detailFallback = false;
        if (detailCode == null && formCode != null) {
            detailCode = formCode;
            detailFallback = true;
        }

        putAlias(views, byCode, "list", listCode, false);
        putAlias(views, byCode, "form", formCode, false);
        putAlias(views, byCode, "detail", detailCode, detailFallback);

        Map<String, Object> resolved = new LinkedHashMap<>();
        resolved.put("list", listCode);
        resolved.put("form", formCode);
        resolved.put("detail", detailCode);
        resolved.put("detailFallbackFromForm", detailFallback);
        root.put("resolvedViews", resolved);
        root.put("views", views);
        return root;
    }

    /**
     * 解析规则（写死）：
     * 1) meta_view_assign：当前用户角色命中该 view_type → 按 role_id 升序取第一个命中的 view_code
     * 2) 否则该 view_type 的 is_default=true
     * 3) 否则旧别名：list/form/detail 视图码，或 defaultList/defaultForm/defaultDetail
     */
    private String resolveViewCode(PublishedMeta meta, String viewType, Map<String, MetaViewEntity> byCode) {
        List<Long> roleIds = permissionService.currentRoleIdsSorted();
        List<MetaViewAssignEntity> assigns = meta.getViewAssigns() == null ? List.of() : meta.getViewAssigns();
        if (!roleIds.isEmpty() && !assigns.isEmpty()) {
            Set<Long> roleSet = new HashSet<>(roleIds);
            List<MetaViewAssignEntity> hits = new ArrayList<>();
            for (MetaViewAssignEntity a : assigns) {
                if (a.getRoleId() != null && roleSet.contains(a.getRoleId())
                    && viewType.equals(a.getViewType()) && a.getViewCode() != null
                    && byCode.containsKey(a.getViewCode())) {
                    hits.add(a);
                }
            }
            hits.sort(Comparator.comparing(MetaViewAssignEntity::getRoleId));
            if (!hits.isEmpty()) return hits.get(0).getViewCode();
        }

        for (MetaViewEntity v : meta.getViews()) {
            if (viewType.equals(v.getViewType()) && "1".equals(v.getIsDefault())) {
                return v.getViewCode();
            }
        }

        // 旧别名 / 种子码
        String[] aliases = switch (viewType) {
            case "list" -> new String[]{"list", "defaultList"};
            case "form" -> new String[]{"form", "defaultForm"};
            case "detail" -> new String[]{"detail", "defaultDetail"};
            default -> new String[]{viewType};
        };
        for (String code : aliases) {
            MetaViewEntity v = byCode.get(code);
            if (v != null && (viewType.equals(v.getViewType()) || code.equals(viewType))) {
                return code;
            }
        }
        // 任意同类型第一套
        for (MetaViewEntity v : meta.getViews()) {
            if (viewType.equals(v.getViewType())) return v.getViewCode();
        }
        return null;
    }

    private void putAlias(Map<String, Object> views, Map<String, MetaViewEntity> byCode,
                          String alias, String viewCode, boolean detailFallback) {
        if (viewCode == null) return;
        MetaViewEntity v = byCode.get(viewCode);
        if (v == null) return;
        Map<String, Object> vm = toViewMap(v);
        if (detailFallback && "detail".equals(alias)) {
            vm.put("viewType", "detail");
            vm.put("fallbackFromForm", true);
        }
        views.put(alias, vm);
    }

    private Map<String, Object> toViewMap(MetaViewEntity v) {
        Map<String, Object> vm = new LinkedHashMap<>();
        vm.put("viewCode", v.getViewCode());
        vm.put("viewType", v.getViewType());
        vm.put("isDefault", "1".equals(v.getIsDefault()));
        vm.put("layout", parseLayout(v.getLayoutJson()));
        vm.put("remark", v.getRemark());
        return vm;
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
