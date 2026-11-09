package org.dromara.metabiz.workflow.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.web.core.BaseController;
import org.dromara.metabiz.meta.domain.MetaFieldEntity;
import org.dromara.metabiz.meta.mapper.MetaFieldMapper;
import org.dromara.metabiz.meta.mapper.MetaViewMapper;
import org.dromara.metabiz.meta.domain.MetaViewEntity;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.dromara.metabiz.meta.domain.MetaObjectEntity;
import org.dromara.metabiz.meta.domain.MetaRelationEntity;
import org.dromara.metabiz.meta.service.MetaDefinitionService;
import org.dromara.metabiz.permission.MetaPermissionService;
import org.dromara.metabiz.runtime.model.PublishedMeta;
import org.dromara.metabiz.runtime.sql.SqlIdentifiers;
import org.dromara.metabiz.schema.MetaSchemaService;
import org.dromara.metabiz.workflow.WorkflowBusinessIds;
import org.dromara.metabiz.workflow.domain.MetaWorkflowEntity;
import org.dromara.metabiz.workflow.model.MetaWorkflowBindRequest;
import org.dromara.metabiz.workflow.service.IMetaWorkflowService;
import org.dromara.metabiz.workflow.service.MetaWorkflowServiceImpl;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/metabiz/workflow")
public class MetaWorkflowController extends BaseController {

    private final IMetaWorkflowService workflowService;
    private final MetaDefinitionService definitionService;
    private final MetaSchemaService schemaService;
    private final MetaPermissionService permissionService;
    private final NamedParameterJdbcTemplate jdbc;
    private final MetaFieldMapper fieldMapper;
    private final MetaViewMapper viewMapper;

    @SaCheckPermission("workflow:definition:query")
    @GetMapping("/bind/{flowCode}")
    public R<MetaWorkflowEntity> getBind(@PathVariable String flowCode) {
        return R.ok(workflowService.getByFlowCode(flowCode));
    }

    @SaCheckPermission("workflow:definition:query")
    @GetMapping("/bindsByApi/{apiCode}")
    public R<List<MetaWorkflowEntity>> listByApi(@PathVariable String apiCode) {
        return R.ok(workflowService.listByApiCode(apiCode));
    }

    @SaCheckPermission("workflow:definition:edit")
    @Log(title = "MetaBiz流程绑定", businessType = BusinessType.UPDATE)
    @PostMapping("/bind")
    public R<Map<String, Object>> saveBind(@RequestBody MetaWorkflowBindRequest req) {
        MetaWorkflowEntity e = workflowService.saveBind(req);
        List<String> stale = workflowService.validateApproveFormFields(e.getApiCode(), e.getApproveForm());
        // 首次绑定生成 wf_* DDL 计划（不执行）
        Map<String, Object> plan = null;
        try {
            plan = schemaService.ensureWorkflowColumnsPlan(e.getApiCode());
        } catch (Exception ignore) {
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("bind", e);
        body.put("staleFields", stale);
        body.put("wfColumnPlan", plan);
        return R.ok(body);
    }

    @SaCheckPermission("workflow:definition:edit")
    @Log(title = "MetaBiz流程绑定启用", businessType = BusinessType.UPDATE)
    @PostMapping("/bind/{flowCode}/enable")
    public R<MetaWorkflowEntity> enable(@PathVariable String flowCode, @RequestParam boolean enabled) {
        return R.ok(workflowService.enable(flowCode, enabled));
    }

    @SaCheckPermission("workflow:definition:edit")
    @PostMapping("/syncFormPath")
    public R<Void> syncFormPath(@RequestParam String flowCode, @RequestParam(required = false) Long definitionId) {
        workflowService.syncFormPath(flowCode, definitionId);
        return R.ok();
    }

    /** 审批页：加载绑定 + 最新已发布 meta + 业务行（含失效字段跳过所需字段全集） */
    @SaCheckPermission("workflow:task:list")
    @GetMapping("/approve/context")
    public R<Map<String, Object>> approveContext(@RequestParam String businessId,
                                                 @RequestParam(required = false) String flowCode) {
        String[] parts = WorkflowBusinessIds.decode(businessId);
        if (parts == null) {
            throw new ServiceException("businessId 格式应为 apiCode:主键");
        }
        String apiCode = parts[0];
        String id = parts[1];
        MetaWorkflowEntity bind = null;
        if (StringUtils.isNotBlank(flowCode)) {
            bind = workflowService.getByFlowCode(flowCode);
        }
        if (bind == null) {
            // 兜底：按 api 找任一启用绑定
            bind = workflowService.listByApiCode(apiCode).stream()
                .filter(b -> "1".equals(b.getEnabled()))
                .findFirst().orElse(null);
        }
        if (bind == null) {
            throw new ServiceException("未找到流程绑定");
        }
        PublishedMeta meta = definitionService.requirePublished(apiCode);
        Map<String, Object> row = loadRow(meta, id);
        if (row == null) {
            throw new ServiceException("业务记录不存在");
        }
        List<String> stale = workflowService.validateApproveFormFields(apiCode, bind.getApproveForm());

        Map<String, Object> fields = new LinkedHashMap<>();
        for (MetaFieldEntity f : meta.getFields()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("fieldCode", f.getFieldCode());
            m.put("fieldLabel", f.getFieldLabel());
            m.put("widget", f.getWidget());
            m.put("dataType", f.getDataType());
            m.put("refApiCode", f.getRefApiCode());
            m.put("refLabelField", f.getRefLabelField());
            m.put("extJson", f.getExtJson());
            m.put("canView", permissionService.canViewField(meta, f.getFieldCode()));
            m.put("canEdit", permissionService.canEditField(meta, f.getFieldCode()));
            fields.put(f.getFieldCode(), m);
        }
        List<Map<String, Object>> relations = new ArrayList<>();
        for (MetaRelationEntity r : meta.getRelations()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("relationCode", r.getRelationCode());
            m.put("targetApiCode", r.getTargetApiCode());
            m.put("localField", r.getLocalField());
            m.put("targetField", r.getTargetField());
            relations.add(m);
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("bind", bind);
        body.put("apiCode", apiCode);
        body.put("id", id);
        body.put("row", row);
        body.put("fields", fields);
        body.put("relations", relations);
        body.put("staleFields", stale);
        body.put("pkField", pkField(meta));
        return R.ok(body);
    }

    /** 审批可填字段白名单回写（与字段权限取更严） */
    @SaCheckPermission("workflow:task:edit")
    @Log(title = "MetaBiz审批回写", businessType = BusinessType.UPDATE)
    @PostMapping("/approve/patch")
    public R<Void> approvePatch(@RequestBody Map<String, Object> body) {
        String businessId = Objects.toString(body.get("businessId"), null);
        String flowCode = Objects.toString(body.get("flowCode"), null);
        @SuppressWarnings("unchecked")
        Map<String, Object> values = (Map<String, Object>) body.get("values");
        if (StringUtils.isBlank(businessId) || values == null || values.isEmpty()) {
            throw new ServiceException("参数不完整");
        }
        String[] parts = WorkflowBusinessIds.decode(businessId);
        if (parts == null) throw new ServiceException("businessId 非法");
        MetaWorkflowEntity bind = workflowService.getByFlowCode(flowCode);
        if (bind == null) throw new ServiceException("绑定不存在");
        PublishedMeta meta = definitionService.requirePublished(parts[0]);
        Set<String> editable = editableFromApproveForm(bind.getApproveForm());
        Set<String> live = new HashSet<>();
        for (MetaFieldEntity f : meta.getFields()) live.add(f.getFieldCode());

        Map<String, Object> patch = new LinkedHashMap<>();
        for (Map.Entry<String, Object> e : values.entrySet()) {
            String code = e.getKey();
            if (!editable.contains(code)) continue;
            if (!live.contains(code)) continue; // 失效跳过
            if (!permissionService.canEditField(meta, code)) continue; // 更严
            patch.put(code, e.getValue());
        }
        if (patch.isEmpty()) {
            throw new ServiceException("无可回写字段");
        }
        String table = SqlIdentifiers.quote(meta.getObject().getTableName());
        String pk = SqlIdentifiers.quote(meta.getObject().getPkColumn());
        Map<String, String> map = meta.fieldCodeToColumn();
        List<String> sets = new ArrayList<>();
        Map<String, Object> params = new HashMap<>();
        params.put("id", parts[1]);
        for (Map.Entry<String, Object> e : patch.entrySet()) {
            String col = map.get(e.getKey());
            if (col == null) continue;
            String p = "c_" + e.getKey();
            sets.add(SqlIdentifiers.quote(col) + "=:" + p);
            params.put(p, e.getValue());
        }
        sets.add("update_time=NOW()");
        jdbc.update("UPDATE " + table + " SET " + String.join(",", sets) + " WHERE " + pk + "=:id", params);
        return R.ok();
    }

    /** 对象列表（绑定下拉，忽略草稿/发布态） */
    @SaCheckPermission("workflow:definition:query")
    @GetMapping("/apiCodes")
    public R<List<Map<String, Object>>> apiCodes() {
        // 直接走 definition list objects - 用 schema 侧已有 admin 亦可；此处精简
        List<MetaObjectEntity> objs = definitionService.listObjects();
        List<Map<String, Object>> list = new ArrayList<>();
        for (MetaObjectEntity o : objs) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("apiCode", o.getApiCode());
            m.put("objectName", o.getObjectName());
            m.put("tableName", o.getTableName());
            m.put("publishedVersionId", o.getPublishedVersionId());
            m.put("draftVersionId", o.getDraftVersionId());
            boolean hasCols = false;
            if (workflowService instanceof MetaWorkflowServiceImpl impl) {
                hasCols = impl.hasWfColumns(o.getTableName());
            }
            m.put("hasWfColumns", hasCols);
            list.add(m);
        }
        return R.ok(list);
    }

    private Set<String> editableFromApproveForm(String json) {
        Set<String> set = new LinkedHashSet<>();
        if (StringUtils.isBlank(json)) return set;
        try {
            var root = org.dromara.common.json.utils.JsonUtils.getJsonMapper().readTree(json);
            collectEditable(root, set);
        } catch (Exception ignore) {
        }
        return set;
    }

    private void collectEditable(tools.jackson.databind.JsonNode node, Set<String> set) {
        if (node == null || node.isNull()) return;
        if (node.isObject()) {
            var modes = node.get("fieldModes");
            if (modes != null && modes.isObject()) {
                for (String k : modes.propertyNames()) {
                    if ("editable".equals(modes.get(k).asText())) {
                        set.add(k);
                    }
                }
            }
            if (node.has("fieldCode") && node.has("mode") && "editable".equals(node.get("mode").asText())) {
                set.add(node.get("fieldCode").asText());
            }
            for (String k : node.propertyNames()) {
                collectEditable(node.get(k), set);
            }
        } else if (node.isArray()) {
            node.forEach(c -> collectEditable(c, set));
        }
    }

    private Map<String, Object> loadRow(PublishedMeta meta, String id) {
        String table = SqlIdentifiers.quote(meta.getObject().getTableName());
        String pk = SqlIdentifiers.quote(meta.getObject().getPkColumn());
        List<Map<String, Object>> rows = jdbc.queryForList(
            "SELECT * FROM " + table + " WHERE " + pk + " = :id LIMIT 1", Map.of("id", id));
        if (rows.isEmpty()) return null;
        Map<String, Object> raw = rows.get(0);
        Map<String, Object> out = new LinkedHashMap<>();
        Map<String, String> colToField = new HashMap<>();
        for (var e : meta.fieldCodeToColumn().entrySet()) {
            colToField.put(e.getValue().toLowerCase(Locale.ROOT), e.getKey());
        }
        colToField.put("wf_status", "wfStatus");
        colToField.put("wf_flow_code", "wfFlowCode");
        colToField.put("wf_instance_id", "wfInstanceId");
        for (var e : raw.entrySet()) {
            String fk = colToField.get(e.getKey().toLowerCase(Locale.ROOT));
            out.put(fk != null ? fk : e.getKey(), e.getValue());
        }
        return out;
    }

    private String pkField(PublishedMeta meta) {
        String pkCol = meta.getObject().getPkColumn();
        for (MetaFieldEntity f : meta.getFields()) {
            if (pkCol.equals(f.getColumnName())) return f.getFieldCode();
        }
        return pkCol;
    }

    /** 绑定设计器用：优先已发布，否则草稿/最新版本字段（不 ensureDraft） */
    @SaCheckPermission("workflow:definition:query")
    @GetMapping("/bindMeta/{apiCode}")
    public R<Map<String, Object>> bindMeta(@PathVariable String apiCode) {
        MetaObjectEntity obj = definitionService.requireObject(apiCode);
        Long versionId = obj.getPublishedVersionId() != null ? obj.getPublishedVersionId() : obj.getDraftVersionId();
        if (versionId == null) {
            throw new ServiceException("对象尚无版本字段，无法设计审批表单");
        }
        List<MetaFieldEntity> fields = fieldMapper.selectList(Wrappers.<MetaFieldEntity>lambdaQuery()
            .eq(MetaFieldEntity::getVersionId, versionId).orderByAsc(MetaFieldEntity::getOrderNum));
        List<MetaViewEntity> views = viewMapper.selectList(Wrappers.<MetaViewEntity>lambdaQuery()
            .eq(MetaViewEntity::getVersionId, versionId));
        String formLayout = null;
        String detailLayout = null;
        for (MetaViewEntity v : views) {
            if ("form".equals(v.getViewType()) && "1".equals(v.getIsDefault())) {
                formLayout = v.getLayoutJson();
            }
            if ("detail".equals(v.getViewType()) && "1".equals(v.getIsDefault())) {
                detailLayout = v.getLayoutJson();
            }
        }
        for (MetaViewEntity v : views) {
            if (formLayout == null && ("form".equals(v.getViewCode()) || "defaultForm".equals(v.getViewCode()))) {
                formLayout = v.getLayoutJson();
            }
            if (detailLayout == null && ("detail".equals(v.getViewCode()) || "defaultDetail".equals(v.getViewCode()))) {
                detailLayout = v.getLayoutJson();
            }
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("apiCode", apiCode);
        body.put("objectName", obj.getObjectName());
        body.put("versionId", versionId);
        body.put("published", obj.getPublishedVersionId() != null);
        body.put("fields", fields);
        body.put("formLayoutJson", formLayout);
        body.put("detailLayoutJson", detailLayout);
        return R.ok(body);
    }

}
