package org.dromara.metabiz.workflow.listener;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.enums.BusinessStatusEnum;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.metabiz.meta.service.MetaDefinitionService;
import org.dromara.metabiz.runtime.model.PublishedMeta;
import org.dromara.metabiz.runtime.sql.SqlIdentifiers;
import org.dromara.metabiz.workflow.WorkflowBusinessIds;
import org.dromara.metabiz.workflow.service.IMetaWorkflowService;
import org.dromara.workflow.api.event.ProcessDeleteEvent;
import org.dromara.workflow.api.event.ProcessEvent;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * 单一监听：能解析 apiCode:id 且该 apiCode 存在任一启用绑定才回写。
 * 删实例只回 draft，不删业务行。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MetaWorkflowProcessListener {

    private final IMetaWorkflowService workflowService;
    private final MetaDefinitionService definitionService;
    private final NamedParameterJdbcTemplate jdbc;

    @EventListener
    public void onProcess(ProcessEvent event) {
        if (event == null || StringUtils.isBlank(event.getBusinessId())) {
            return;
        }
        String[] parts = WorkflowBusinessIds.decode(event.getBusinessId());
        if (parts == null) {
            return;
        }
        String apiCode = parts[0];
        String id = parts[1];
        if (!workflowService.hasEnabledBinding(apiCode)) {
            return;
        }
        PublishedMeta meta;
        try {
            meta = definitionService.requirePublished(apiCode);
        } catch (Exception ex) {
            log.warn("[MetaWorkflow] 回写跳过，对象未发布: {}", apiCode);
            return;
        }
        if (!hasWfColumns(meta)) {
            log.warn("[MetaWorkflow] 回写跳过，缺 wf_* 列: {}", meta.getObject().getTableName());
            return;
        }
        String status = event.getStatus();
        if (Boolean.TRUE.equals(event.getSubmit())) {
            status = BusinessStatusEnum.WAITING.getStatus();
        }
        Map<String, Object> p = new HashMap<>();
        p.put("id", id);
        p.put("status", status);
        p.put("flow", event.getFlowCode());
        p.put("inst", event.getInstanceId());
        String table = SqlIdentifiers.quote(meta.getObject().getTableName());
        String pk = SqlIdentifiers.quote(meta.getObject().getPkColumn());
        int n = jdbc.update(
            "UPDATE " + table + " SET wf_status=:status, wf_flow_code=:flow, wf_instance_id=:inst, update_time=NOW() WHERE " + pk + "=:id",
            p);
        log.info("[MetaWorkflow] ProcessEvent 回写 api={} id={} status={} rows={}", apiCode, id, status, n);
    }

    @EventListener
    public void onDelete(ProcessDeleteEvent event) {
        if (event == null || StringUtils.isBlank(event.getBusinessId())) {
            return;
        }
        String[] parts = WorkflowBusinessIds.decode(event.getBusinessId());
        if (parts == null) {
            return;
        }
        String apiCode = parts[0];
        String id = parts[1];
        if (!workflowService.hasEnabledBinding(apiCode)) {
            return;
        }
        PublishedMeta meta;
        try {
            meta = definitionService.requirePublished(apiCode);
        } catch (Exception ex) {
            return;
        }
        if (!hasWfColumns(meta)) {
            return;
        }
        Map<String, Object> p = new HashMap<>();
        p.put("id", id);
        p.put("status", BusinessStatusEnum.DRAFT.getStatus());
        String table = SqlIdentifiers.quote(meta.getObject().getTableName());
        String pk = SqlIdentifiers.quote(meta.getObject().getPkColumn());
        int n = jdbc.update(
            "UPDATE " + table + " SET wf_status=:status, wf_flow_code=NULL, wf_instance_id=NULL, update_time=NOW() WHERE " + pk + "=:id",
            p);
        log.info("[MetaWorkflow] ProcessDeleteEvent 回写 draft api={} id={} rows={}（不删业务行）", apiCode, id, n);
    }

    private boolean hasWfColumns(PublishedMeta meta) {
        // 运行时以物理表为准：若字段元数据未登记也允许列存在
        try {
            Integer n = jdbc.getJdbcTemplate().queryForObject(
                "SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? AND COLUMN_NAME IN ('wf_status','wf_flow_code','wf_instance_id')",
                Integer.class, meta.getObject().getTableName());
            return n != null && n >= 3;
        } catch (Exception e) {
            return false;
        }
    }
}
