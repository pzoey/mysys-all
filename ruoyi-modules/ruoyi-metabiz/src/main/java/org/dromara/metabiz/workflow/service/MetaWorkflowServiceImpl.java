package org.dromara.metabiz.workflow.service;

import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import tools.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.json.utils.JsonUtils;
import org.dromara.metabiz.meta.domain.MetaFieldEntity;
import org.dromara.metabiz.meta.domain.MetaObjectEntity;
import org.dromara.metabiz.meta.mapper.MetaFieldMapper;
import org.dromara.metabiz.meta.mapper.MetaObjectMapper;
import org.dromara.metabiz.workflow.domain.MetaWorkflowEntity;
import org.dromara.metabiz.workflow.mapper.MetaWorkflowMapper;
import org.dromara.metabiz.workflow.model.MetaWorkflowBindRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class MetaWorkflowServiceImpl implements IMetaWorkflowService {

    private static final String FORM_PATH = "/metabiz/approve/index";

    private final MetaWorkflowMapper workflowMapper;
    private final MetaObjectMapper objectMapper;
    private final MetaFieldMapper fieldMapper;
    private final JdbcTemplate jdbcTemplate;

    @Override
    public MetaWorkflowEntity getByFlowCode(String flowCode) {
        if (StringUtils.isBlank(flowCode)) {
            return null;
        }
        return workflowMapper.selectOne(Wrappers.<MetaWorkflowEntity>lambdaQuery()
            .eq(MetaWorkflowEntity::getFlowCode, flowCode)
            .last("LIMIT 1"));
    }

    @Override
    public Optional<MetaWorkflowEntity> findEnabledByFlowCode(String flowCode) {
        MetaWorkflowEntity e = getByFlowCode(flowCode);
        if (e != null && "1".equals(e.getEnabled())) {
            return Optional.of(e);
        }
        return Optional.empty();
    }

    @Override
    public List<MetaWorkflowEntity> listByApiCode(String apiCode) {
        if (StringUtils.isBlank(apiCode)) {
            return List.of();
        }
        return workflowMapper.selectList(Wrappers.<MetaWorkflowEntity>lambdaQuery()
            .eq(MetaWorkflowEntity::getApiCode, apiCode)
            .orderByDesc(MetaWorkflowEntity::getUpdateTime));
    }

    @Override
    public boolean hasEnabledBinding(String apiCode) {
        if (StringUtils.isBlank(apiCode)) {
            return false;
        }
        Long c = workflowMapper.selectCount(Wrappers.<MetaWorkflowEntity>lambdaQuery()
            .eq(MetaWorkflowEntity::getApiCode, apiCode)
            .eq(MetaWorkflowEntity::getEnabled, "1"));
        return c != null && c > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MetaWorkflowEntity saveBind(MetaWorkflowBindRequest req) {
        if (req == null || StringUtils.isBlank(req.getFlowCode())) {
            throw new ServiceException("flowCode 不能为空");
        }
        if (StringUtils.isBlank(req.getApiCode())) {
            throw new ServiceException("apiCode 不能为空");
        }
        MetaObjectEntity obj = objectMapper.selectOne(Wrappers.<MetaObjectEntity>lambdaQuery()
            .eq(MetaObjectEntity::getApiCode, req.getApiCode())
            .last("LIMIT 1"));
        if (obj == null) {
            throw new ServiceException("业务对象不存在: " + req.getApiCode());
        }
        // 忽略对象草稿/发布态：只要对象存在即可绑定

        List<String> stale = validateApproveFormFields(req.getApiCode(), req.getApproveForm());
        if (!stale.isEmpty()) {
            log.warn("[MetaWorkflow] 审批表单含失效字段 flowCode={} stale={}", req.getFlowCode(), stale);
        }

        MetaWorkflowEntity existing = getByFlowCode(req.getFlowCode());
        if (existing != null) {
            // 创建后 flowCode 与 apiCode 均不可改
            if (!Objects.equals(existing.getApiCode(), req.getApiCode())) {
                throw new ServiceException("绑定业务对象创建后不可修改（当前=" + existing.getApiCode() + "）");
            }
            existing.setDefinitionId(req.getDefinitionId() != null ? req.getDefinitionId() : existing.getDefinitionId());
            existing.setTitleField(req.getTitleField());
            existing.setCodeField(req.getCodeField());
            existing.setVariableFields(req.getVariableFields());
            existing.setApproveForm(req.getApproveForm());
            existing.setRemark(req.getRemark());
            // 启用逻辑：缺 wf_* 列时保持 0，除非 forceEnable
            if (Boolean.TRUE.equals(req.getForceEnable())) {
                existing.setEnabled("1");
            } else if (!hasWfColumns(obj.getTableName())) {
                existing.setEnabled("0");
                log.info("[MetaWorkflow] 业务表缺 wf_* 列，绑定保存为未启用 table={}", obj.getTableName());
            }
            workflowMapper.updateById(existing);
            syncFormPath(existing.getFlowCode(), existing.getDefinitionId());
            return existing;
        }

        MetaWorkflowEntity neu = new MetaWorkflowEntity();
        neu.setWorkflowId(IdUtil.getSnowflakeNextId());
        neu.setFlowCode(req.getFlowCode());
        neu.setApiCode(req.getApiCode());
        neu.setDefinitionId(req.getDefinitionId());
        neu.setTitleField(req.getTitleField());
        neu.setCodeField(req.getCodeField());
        neu.setVariableFields(req.getVariableFields());
        neu.setApproveForm(req.getApproveForm());
        neu.setRemark(req.getRemark());
        boolean canEnable = Boolean.TRUE.equals(req.getForceEnable()) || hasWfColumns(obj.getTableName());
        neu.setEnabled(canEnable ? "1" : "0");
        if (!canEnable) {
            log.info("[MetaWorkflow] 新建绑定未启用（缺 wf_* 列） apiCode={} table={}", req.getApiCode(), obj.getTableName());
        }
        workflowMapper.insert(neu);
        syncFormPath(neu.getFlowCode(), neu.getDefinitionId());
        return neu;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MetaWorkflowEntity enable(String flowCode, boolean enabled) {
        MetaWorkflowEntity e = getByFlowCode(flowCode);
        if (e == null) {
            throw new ServiceException("绑定不存在: " + flowCode);
        }
        if (enabled) {
            MetaObjectEntity obj = objectMapper.selectOne(Wrappers.<MetaObjectEntity>lambdaQuery()
                .eq(MetaObjectEntity::getApiCode, e.getApiCode()).last("LIMIT 1"));
            if (obj != null && !hasWfColumns(obj.getTableName())) {
                throw new ServiceException("业务表尚未补齐 wf_status/wf_flow_code/wf_instance_id，请先按 Schema Manager DDL 计划执行后再启用");
            }
            e.setEnabled("1");
        } else {
            e.setEnabled("0");
        }
        workflowMapper.updateById(e);
        return e;
    }

    @Override
    public void syncFormPath(String flowCode, Long definitionId) {
        if (StringUtils.isBlank(flowCode) && definitionId == null) {
            return;
        }
        try {
            if (definitionId != null) {
                jdbcTemplate.update("UPDATE flow_definition SET form_path = ? WHERE id = ?", FORM_PATH, definitionId);
            }
            if (StringUtils.isNotBlank(flowCode)) {
                // 同 flowCode 全部版本回写，保证发布新版本后仍指向审批壳
                jdbcTemplate.update("UPDATE flow_definition SET form_path = ? WHERE flow_code = ?", FORM_PATH, flowCode);
            }
            log.info("[MetaWorkflow] form_path 已回写 {} flowCode={} defId={}", FORM_PATH, flowCode, definitionId);
        } catch (Exception ex) {
            log.warn("[MetaWorkflow] form_path 回写失败: {}", ex.getMessage());
        }
    }

    @Override
    public List<String> validateApproveFormFields(String apiCode, String approveFormJson) {
        if (StringUtils.isBlank(approveFormJson) || StringUtils.isBlank(apiCode)) {
            return List.of();
        }
        MetaObjectEntity obj = objectMapper.selectOne(Wrappers.<MetaObjectEntity>lambdaQuery()
            .eq(MetaObjectEntity::getApiCode, apiCode).last("LIMIT 1"));
        if (obj == null) {
            return List.of();
        }
        Long versionId = obj.getPublishedVersionId() != null ? obj.getPublishedVersionId() : obj.getDraftVersionId();
        if (versionId == null) {
            return List.of();
        }
        Set<String> live = fieldMapper.selectList(Wrappers.<MetaFieldEntity>lambdaQuery()
                .eq(MetaFieldEntity::getVersionId, versionId))
            .stream().map(MetaFieldEntity::getFieldCode).collect(Collectors.toSet());
        Set<String> stale = new LinkedHashSet<>();
        try {
            JsonNode root = JsonUtils.getJsonMapper().readTree(approveFormJson);
            collectFieldCodes(root, live, stale);
        } catch (Exception ex) {
            log.warn("[MetaWorkflow] 解析 approveForm 失败: {}", ex.getMessage());
        }
        return new ArrayList<>(stale);
    }

    private void collectFieldCodes(JsonNode node, Set<String> live, Set<String> stale) {
        if (node == null || node.isNull()) {
            return;
        }
        if (node.isObject()) {
            JsonNode code = node.get("fieldCode");
            if (code != null && code.isTextual()) {
                String c = code.asText();
                if (StringUtils.isNotBlank(c) && !live.contains(c)) {
                    stale.add(c);
                }
            }
            JsonNode modes = node.get("fieldModes");
            if (modes != null && modes.isObject()) {
                for (String k : modes.propertyNames()) {
                    if (!live.contains(k)) {
                        stale.add(k);
                    }
                }
            }
            for (String k : node.propertyNames()) {
                collectFieldCodes(node.get(k), live, stale);
            }
        } else if (node.isArray()) {
            node.forEach(c -> collectFieldCodes(c, live, stale));
        }
    }

    /** 检测业务表是否已有三列（人工确认 DDL 后才会有） */
    public boolean hasWfColumns(String tableName) {
        if (StringUtils.isBlank(tableName)) {
            return false;
        }
        try {
            Integer n = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? AND COLUMN_NAME IN ('wf_status','wf_flow_code','wf_instance_id')",
                Integer.class, tableName);
            return n != null && n >= 3;
        } catch (Exception ex) {
            return false;
        }
    }
}
