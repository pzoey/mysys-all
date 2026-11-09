package org.dromara.metabiz.workflow.handler;

import tools.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.enums.BusinessStatusEnum;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.json.utils.JsonUtils;
import org.dromara.metabiz.ext.MetaActionHandler;
import org.dromara.metabiz.meta.domain.MetaActionEntity;
import org.dromara.metabiz.meta.domain.MetaFieldEntity;
import org.dromara.metabiz.runtime.model.MetaActionRequest;
import org.dromara.metabiz.runtime.model.PublishedMeta;
import org.dromara.metabiz.runtime.sql.SqlIdentifiers;
import org.dromara.metabiz.workflow.WorkflowBusinessIds;
import org.dromara.metabiz.workflow.domain.MetaWorkflowEntity;
import org.dromara.metabiz.workflow.service.IMetaWorkflowService;
import org.dromara.workflow.api.WorkflowService;
import org.dromara.workflow.api.domain.FlowInstanceBizExtDTO;
import org.dromara.workflow.api.domain.StartProcessDTO;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * handlerKey=workflowSubmit；flowCode 来自 Action.extJson 或 params.flowCode。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WorkflowSubmitActionHandler implements MetaActionHandler {

    private final IMetaWorkflowService workflowService;
    private final WorkflowService engineWorkflowService;
    private final NamedParameterJdbcTemplate jdbc;

    @Override
    public String handlerKey() {
        return "workflowSubmit";
    }

    @Override
    public Object handle(PublishedMeta meta, MetaActionRequest request) {
        if (request == null || request.getId() == null) {
            throw new ServiceException("缺少业务主键 id");
        }
        String flowCode = resolveFlowCode(meta, request);
        if (StringUtils.isBlank(flowCode)) {
            throw new ServiceException("未配置 flowCode（Action.extJson 或 params.flowCode）");
        }
        MetaWorkflowEntity bind = workflowService.findEnabledByFlowCode(flowCode)
            .orElseThrow(() -> new ServiceException("流程绑定不存在或未启用: " + flowCode));
        if (!Objects.equals(bind.getApiCode(), meta.getObject().getApiCode())) {
            throw new ServiceException("流程绑定对象与当前对象不一致");
        }

        Map<String, Object> row = loadRow(meta, request.getId());
        if (row == null) {
            throw new ServiceException("业务记录不存在");
        }
        String status = str(row.get("wfStatus"));
        if (StringUtils.isBlank(status)) {
            status = BusinessStatusEnum.DRAFT.getStatus();
        }
        if (!BusinessStatusEnum.isDraftOrCancelOrBack(status)) {
            throw new ServiceException("当前状态不允许提交审批: " + status);
        }

        String businessId = WorkflowBusinessIds.encode(meta.getObject().getApiCode(), request.getId());
        // 进行中实例：waiting 视为进行中；draft/back/cancel 可重提
        Long existing = null;
        try {
            existing = engineWorkflowService.getInstanceIdByBusinessId(businessId);
        } catch (Exception ignore) {
            // ignore
        }
        if (existing != null && BusinessStatusEnum.WAITING.getStatus().equals(status)) {
            throw new ServiceException("已有进行中的审批实例，不可重复提交");
        }

        Map<String, Object> variables = new HashMap<>();
        variables.put("apiCode", meta.getObject().getApiCode());
        variables.putAll(snapshotVariables(bind, row, meta));

        StartProcessDTO dto = new StartProcessDTO();
        dto.setBusinessId(businessId);
        dto.setFlowCode(flowCode);
        dto.setVariables(variables);
        FlowInstanceBizExtDTO ext = dto.getBizExt();
        if (StringUtils.isNotBlank(bind.getTitleField())) {
            ext.setBusinessTitle(str(row.get(bind.getTitleField())));
        }
        if (StringUtils.isNotBlank(bind.getCodeField())) {
            ext.setBusinessCode(str(row.get(bind.getCodeField())));
        }

        boolean ok = engineWorkflowService.startCompleteTask(dto);
        if (!ok) {
            throw new ServiceException("启动流程失败");
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("businessId", businessId);
        result.put("flowCode", flowCode);
        result.put("ok", true);
        return result;
    }

    private String resolveFlowCode(PublishedMeta meta, MetaActionRequest request) {
        if (request.getParams() != null && request.getParams().get("flowCode") != null) {
            return String.valueOf(request.getParams().get("flowCode"));
        }
        // 从匹配的 action.extJson 取（按 handlerKey）
        for (MetaActionEntity a : meta.getActions()) {
            if (!"workflowSubmit".equals(a.getHandlerKey())) continue;
            String code = parseFlowCode(a.getExtJson());
            if (StringUtils.isNotBlank(code)) return code;
        }
        return null;
    }

    private String parseFlowCode(String extJson) {
        if (StringUtils.isBlank(extJson)) return null;
        try {
            JsonNode n = JsonUtils.getJsonMapper().readTree(extJson);
            if (n.has("flowCode") && n.get("flowCode").isTextual()) {
                return n.get("flowCode").asText();
            }
        } catch (Exception ignore) {
        }
        return null;
    }

    private Map<String, Object> snapshotVariables(MetaWorkflowEntity bind, Map<String, Object> row, PublishedMeta meta) {
        Map<String, Object> vars = new LinkedHashMap<>();
        List<String> fields = parseStringList(bind.getVariableFields());
        Set<String> live = new HashSet<>();
        for (MetaFieldEntity f : meta.getFields()) {
            live.add(f.getFieldCode());
        }
        for (String fc : fields) {
            if (!live.contains(fc)) {
                log.warn("[workflowSubmit] 变量字段已失效，跳过: {}", fc);
                continue;
            }
            vars.put(fc, row.get(fc));
        }
        return vars;
    }

    private List<String> parseStringList(String json) {
        if (StringUtils.isBlank(json)) return List.of();
        try {
            return JsonUtils.parseArray(json, String.class);
        } catch (Exception e) {
            return List.of();
        }
    }

    private Map<String, Object> loadRow(PublishedMeta meta, Object id) {
        String table = SqlIdentifiers.quote(meta.getObject().getTableName());
        String pk = SqlIdentifiers.quote(meta.getObject().getPkColumn());
        // 选全部物理列，Jdbc 用别名驼峰较难；直接用 * 后靠 Map 键（驱动可能返回列名）
        List<Map<String, Object>> rows = jdbc.queryForList(
            "SELECT * FROM " + table + " WHERE " + pk + " = :id LIMIT 1", Map.of("id", id));
        if (rows.isEmpty()) return null;
        return toCamelMap(rows.get(0), meta);
    }

    private Map<String, Object> toCamelMap(Map<String, Object> raw, PublishedMeta meta) {
        Map<String, Object> out = new LinkedHashMap<>();
        Map<String, String> colToField = new HashMap<>();
        for (var e : meta.fieldCodeToColumn().entrySet()) {
            colToField.put(e.getValue().toLowerCase(Locale.ROOT), e.getKey());
        }
        // 也映射 wf_*
        colToField.put("wf_status", "wfStatus");
        colToField.put("wf_flow_code", "wfFlowCode");
        colToField.put("wf_instance_id", "wfInstanceId");
        for (Map.Entry<String, Object> e : raw.entrySet()) {
            String k = e.getKey();
            String fk = colToField.get(k.toLowerCase(Locale.ROOT));
            if (fk == null) {
                fk = toCamel(k);
            }
            out.put(fk, e.getValue());
        }
        return out;
    }

    private static String toCamel(String col) {
        if (col == null || !col.contains("_")) return col;
        StringBuilder sb = new StringBuilder();
        boolean up = false;
        for (char ch : col.toCharArray()) {
            if (ch == '_') { up = true; continue; }
            sb.append(up ? Character.toUpperCase(ch) : ch);
            up = false;
        }
        return sb.toString();
    }

    private static String str(Object o) {
        return o == null ? null : String.valueOf(o);
    }
}
