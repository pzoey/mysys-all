package org.dromara.metabiz.workflow.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.enums.BusinessStatusEnum;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.metabiz.meta.domain.MetaObjectEntity;
import org.dromara.metabiz.meta.domain.MetaRelationEntity;
import org.dromara.metabiz.meta.mapper.MetaObjectMapper;
import org.dromara.metabiz.meta.service.MetaDefinitionService;
import org.dromara.metabiz.runtime.model.PublishedMeta;
import org.dromara.metabiz.runtime.sql.SqlIdentifiers;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * 主行 + 子表锁写：waiting/finish 拒绝常规改删；invalid/termination 只读。
 * 审批可填回写走专用通道，不走本锁。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WorkflowLockService {

    private final IMetaWorkflowService workflowService;
    private final MetaDefinitionService definitionService;
    private final MetaObjectMapper objectMapper;
    private final NamedParameterJdbcTemplate jdbc;

    public boolean isLockedStatus(String status) {
        return BusinessStatusEnum.WAITING.getStatus().equals(status)
            || BusinessStatusEnum.FINISH.getStatus().equals(status)
            || BusinessStatusEnum.INVALID.getStatus().equals(status)
            || BusinessStatusEnum.TERMINATION.getStatus().equals(status);
    }

    public String readWfStatus(PublishedMeta meta, Object id) {
        if (meta == null || id == null) return null;
        if (!hasColumn(meta, "wf_status")) return null;
        String table = SqlIdentifiers.quote(meta.getObject().getTableName());
        String pk = SqlIdentifiers.quote(meta.getObject().getPkColumn());
        Map<String, Object> p = Map.of("id", id);
        try {
            List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT wf_status AS wfStatus FROM " + table + " WHERE " + pk + " = :id LIMIT 1", p);
            if (rows.isEmpty()) return null;
            Object s = rows.get(0).get("wfStatus");
            return s == null ? null : String.valueOf(s);
        } catch (Exception ex) {
            return null;
        }
    }

    public void assertMainWritable(String apiCode, Object id) {
        if (!workflowService.hasEnabledBinding(apiCode)) return;
        PublishedMeta meta = definitionService.requirePublished(apiCode);
        String status = readWfStatus(meta, id);
        if (isLockedStatus(status)) {
            throw new ServiceException("审批状态为 " + status + "，主记录不可修改或删除");
        }
    }

    /** 子表行写入前：按最新已发布 relation 找父行，父锁则子锁 */
    public void assertChildWritable(String childApiCode, Map<String, Object> childRow) {
        if (StringUtils.isBlank(childApiCode) || childRow == null) return;
        // 找所有已发布对象中 targetApiCode=child 的 relation
        List<MetaObjectEntity> objs = objectMapper.selectList(null);
        for (MetaObjectEntity obj : objs) {
            if (obj.getPublishedVersionId() == null) continue;
            if (!workflowService.hasEnabledBinding(obj.getApiCode())) continue;
            PublishedMeta parentMeta;
            try {
                parentMeta = definitionService.requirePublished(obj.getApiCode());
            } catch (Exception e) {
                continue;
            }
            for (MetaRelationEntity rel : parentMeta.getRelations()) {
                if (!childApiCode.equals(rel.getTargetApiCode())) continue;
                Object fk = childRow.get(rel.getTargetField());
                if (fk == null) continue;
                // targetField 是子表字段指向父；localField 是父表字段
                // 约定：子行上 targetField 存父主键值
                String status = readWfStatus(parentMeta, fk);
                if (isLockedStatus(status)) {
                    throw new ServiceException("父记录审批状态为 " + status + "，关联子表不可维护");
                }
            }
        }
    }

    private boolean hasColumn(PublishedMeta meta, String col) {
        return meta.physicalColumns().contains(col)
            || meta.fieldCodeToColumn().containsValue(col);
    }
}
