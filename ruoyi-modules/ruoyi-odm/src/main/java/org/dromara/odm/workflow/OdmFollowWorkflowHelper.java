package org.dromara.odm.workflow;

import lombok.RequiredArgsConstructor;
import org.dromara.common.core.enums.BusinessStatusEnum;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.odm.domain.OdmTaskFollow;
import org.dromara.odm.domain.vo.OdmFollowWorkflowMigrateVo;
import org.dromara.odm.mapper.OdmTaskFollowMapper;
import org.dromara.workflow.api.WorkflowService;
import org.dromara.workflow.api.domain.CompleteTaskDTO;
import org.dromara.workflow.api.domain.StartProcessDTO;
import org.dromara.workflow.api.domain.StartProcessReturnDTO;
import org.dromara.workflow.api.domain.WorkflowTaskDTO;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * ODM 跟进与 Warm-Flow 的薄封装：启动、办理、驳回、取消、校准办理人、历史迁移。
 */
@RequiredArgsConstructor
@Component
public class OdmFollowWorkflowHelper {

    public static final String FLOW_CODE = "odm_task_follow";
    public static final String NODE_EXECUTE = "odmFollowExecute";
    public static final String NODE_ACCEPT = "odmFollowAccept";
    public static final String VAR_MIGRATE = "odmMigrate";
    public static final String VAR_EXECUTOR = "executor";
    public static final String VAR_ACCEPTOR = "acceptor";
    public static final String VAR_PASS_ACCEPT = "pass:odmFollowAccept";

    private final WorkflowService workflowService;
    private final OdmTaskFollowMapper followMapper;
    private final OdmFollowFlowBootstrap flowBootstrap;

    public static boolean isMigrate(Map<String, Object> params) {
        if (params == null || params.isEmpty()) {
            return false;
        }
        Object value = params.get(VAR_MIGRATE);
        return Boolean.TRUE.equals(value) || "true".equalsIgnoreCase(String.valueOf(value));
    }

    public Long resolveInstanceId(OdmTaskFollow follow) {
        if (follow == null) {
            return null;
        }
        if (follow.getWfInstanceId() != null) {
            return follow.getWfInstanceId();
        }
        return workflowService.getInstanceIdByBusinessId(String.valueOf(follow.getFollowId()));
    }

    public Long requireInstanceId(OdmTaskFollow follow) {
        Long instanceId = resolveInstanceId(follow);
        if (instanceId == null) {
            throw new ServiceException("当前跟进尚未接入流程，请先由管理员执行历史跟进迁移");
        }
        return instanceId;
    }

    public void startForFollow(OdmTaskFollow follow, boolean migrate) {
        if (follow == null || follow.getFollowId() == null) {
            throw new ServiceException("跟进不存在，无法启动流程");
        }
        if (follow.getMainUserId() == null) {
            throw new ServiceException("跟进执行人不能为空，无法启动流程");
        }
        Long existed = resolveInstanceId(follow);
        if (existed != null) {
            if (follow.getWfInstanceId() == null) {
                follow.setWfInstanceId(existed);
                follow.setWfFlowCode(FLOW_CODE);
                if (StringUtils.isBlank(follow.getWfStatus())) {
                    follow.setWfStatus(BusinessStatusEnum.WAITING.getStatus());
                }
                followMapper.updateById(follow);
            }
            return;
        }
        if (follow.getAcceptUserId() == null) {
            throw new ServiceException("跟进验收人不能为空，无法启动流程");
        }
        flowBootstrap.requirePublishedFlow();
        StartProcessDTO dto = new StartProcessDTO();
        dto.setBusinessId(String.valueOf(follow.getFollowId()));
        dto.setFlowCode(FLOW_CODE);
        dto.setHandler(String.valueOf(follow.getMainUserId()));
        dto.setVariables(buildStartVariables(follow, migrate));
        dto.getBizExt().setBusinessId(dto.getBusinessId());
        dto.getBizExt().setBusinessCode(follow.getFollowCode());
        dto.getBizExt().setBusinessTitle(follow.getFollowTitle());
        StartProcessReturnDTO result = workflowService.startWorkFlow(dto);
        if (result == null || result.processInstanceId() == null || result.taskId() == null) {
            throw new ServiceException("跟进流程启动失败，请确认已发布流程定义 odm_task_follow");
        }
        syncAssignee(result.taskId(), follow.getMainUserId());
        // 通用启动保留草稿；ODM 创建即交付执行，激活首个任务而不自动提交验收。
        workflowService.activateBusinessTask(dto.getBusinessId());
        follow.setWfInstanceId(result.processInstanceId());
        follow.setWfFlowCode(FLOW_CODE);
        follow.setWfStatus(BusinessStatusEnum.WAITING.getStatus());
        if (followMapper.updateById(follow) != 1) {
            throw new ServiceException("跟进流程关联保存失败，请刷新后重试");
        }
    }

    public void completeCurrentNode(OdmTaskFollow follow, String nodeCode, String message, Map<String, Object> variables) {
        Long instanceId = requireInstanceId(follow);
        WorkflowTaskDTO task = findCurrentTask(instanceId, nodeCode);
        if (task == null) {
            throw new ServiceException("当前没有可办理的流程任务，请刷新后重试");
        }
        CompleteTaskDTO dto = new CompleteTaskDTO();
        dto.setTaskId(task.getTaskId());
        dto.setMessage(message);
        if (variables != null) {
            dto.getVariables().putAll(variables);
        }
        appendPassVariables(follow, dto.getVariables());
        if (!workflowService.completeTask(dto)) {
            throw new ServiceException("流程办理失败");
        }
    }

    public void rejectToExecute(OdmTaskFollow follow, String message) {
        Long instanceId = requireInstanceId(follow);
        WorkflowTaskDTO task = findCurrentTask(instanceId, NODE_ACCEPT);
        if (task == null) {
            throw new ServiceException("当前不在验收节点，不能驳回");
        }
        if (!workflowService.backProcess(task.getTaskId(), NODE_EXECUTE, message, null)) {
            throw new ServiceException("流程驳回失败");
        }
        // 引擎退回首节点会标记 BACK；ODM 要求退回后执行人仍从“我的待办”继续。
        workflowService.activateBusinessTask(String.valueOf(follow.getFollowId()));
        OdmTaskFollow latest = followMapper.selectById(follow.getFollowId());
        if (latest == null) {
            throw new ServiceException("跟进不存在");
        }
        latest.setWfStatus(BusinessStatusEnum.WAITING.getStatus());
        if (followMapper.updateById(latest) != 1) {
            throw new ServiceException("跟进退回后的流程状态保存失败");
        }
    }

    public void cancelProcess(OdmTaskFollow follow, String message) {
        Long instanceId = resolveInstanceId(follow);
        if (instanceId == null) {
            return;
        }
        if (!workflowService.cancelProcessApply(String.valueOf(follow.getFollowId()),
            StringUtils.blankToDefault(message, "取消跟进"))) {
            throw new ServiceException("跟进流程取消失败，请刷新后重试");
        }
    }

    public void syncAssignees(OdmTaskFollow follow) {
        Long instanceId = resolveInstanceId(follow);
        if (instanceId == null) {
            return;
        }
        List<WorkflowTaskDTO> tasks = workflowService.listCurrentTasks(instanceId);
        if (tasks == null || tasks.isEmpty()) {
            return;
        }
        for (WorkflowTaskDTO task : tasks) {
            if (task.getTaskId() == null) {
                continue;
            }
            if (NODE_EXECUTE.equals(task.getNodeCode()) && follow.getMainUserId() != null) {
                workflowService.updateAssignee(List.of(task.getTaskId()), String.valueOf(follow.getMainUserId()));
            } else if (NODE_ACCEPT.equals(task.getNodeCode()) && follow.getAcceptUserId() != null) {
                workflowService.updateAssignee(List.of(task.getTaskId()), String.valueOf(follow.getAcceptUserId()));
            }
        }
    }

    public void syncAssignee(Long taskId, Long userId) {
        if (taskId == null || userId == null) {
            return;
        }
        if (!workflowService.updateAssignee(List.of(taskId), String.valueOf(userId))) {
            throw new ServiceException("跟进流程办理人分配失败，请刷新后重试");
        }
    }

    public OdmFollowWorkflowMigrateVo migrateAll() {
        OdmFollowWorkflowMigrateVo result = new OdmFollowWorkflowMigrateVo();
        List<OdmTaskFollow> follows = followMapper.selectList(null);
        if (follows == null || follows.isEmpty()) {
            return result;
        }
        for (OdmTaskFollow follow : follows) {
            try {
                migrateOne(follow, result);
            } catch (Exception ex) {
                result.setFailed(result.getFailed() + 1);
                String msg = follow.getFollowId() + "：" + (ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage());
                if (result.getErrors().size() < 50) {
                    result.getErrors().add(msg);
                }
            }
        }
        return result;
    }

    private void migrateOne(OdmTaskFollow follow, OdmFollowWorkflowMigrateVo result) {
        String exec = follow.getExecStatus();
        Long instanceId = resolveInstanceId(follow);
        if ("5".equals(exec) || "6".equals(exec)) {
            if (instanceId == null && StringUtils.isBlank(follow.getWfStatus())) {
                follow.setWfStatus("5".equals(exec) ? BusinessStatusEnum.FINISH.getStatus() : BusinessStatusEnum.CANCEL.getStatus());
                followMapper.updateById(follow);
                result.setStatusOnly(result.getStatusOnly() + 1);
            } else {
                result.setSkipped(result.getSkipped() + 1);
            }
            return;
        }
        if (instanceId != null) {
            alignExistingInstance(follow, instanceId, result);
            return;
        }
        if (!"1".equals(exec) && !"2".equals(exec) && !"3".equals(exec) && !"4".equals(exec)) {
            result.setSkipped(result.getSkipped() + 1);
            return;
        }
        startForFollow(follow, true);
        result.setStarted(result.getStarted() + 1);
        if ("3".equals(exec) || "4".equals(exec)) {
            completeCurrentNode(follow, NODE_EXECUTE, "历史跟进迁移：推进到验收节点", migrateVars());
            OdmTaskFollow latest = followMapper.selectById(follow.getFollowId());
            syncAssignees(latest != null ? latest : follow);
            result.setAdvancedToAccept(result.getAdvancedToAccept() + 1);
        } else {
            OdmTaskFollow latest = followMapper.selectById(follow.getFollowId());
            syncAssignees(latest != null ? latest : follow);
        }
    }

    private void alignExistingInstance(OdmTaskFollow follow, Long instanceId, OdmFollowWorkflowMigrateVo result) {
        if (follow.getWfInstanceId() == null) {
            follow.setWfInstanceId(instanceId);
            follow.setWfFlowCode(FLOW_CODE);
            followMapper.updateById(follow);
        }
        String exec = follow.getExecStatus();
        List<WorkflowTaskDTO> tasks = workflowService.listCurrentTasks(instanceId);
        boolean onExecute = hasNode(tasks, NODE_EXECUTE);
        boolean onAccept = hasNode(tasks, NODE_ACCEPT);
        if (("3".equals(exec) || "4".equals(exec)) && onExecute) {
            completeCurrentNode(follow, NODE_EXECUTE, "历史跟进迁移：补推到验收节点", migrateVars());
            OdmTaskFollow latest = followMapper.selectById(follow.getFollowId());
            syncAssignees(latest != null ? latest : follow);
            result.setRepaired(result.getRepaired() + 1);
            return;
        }
        syncAssignees(follow);
        result.setSkipped(result.getSkipped() + 1);
        // onAccept or onExecute already aligned
        if (!onExecute && !onAccept && ("1".equals(exec) || "2".equals(exec) || "3".equals(exec) || "4".equals(exec))) {
            // instance exists but no current task — leave as skipped, recorded for manual check
        }
    }

    private Map<String, Object> buildStartVariables(OdmTaskFollow follow, boolean migrate) {
        Map<String, Object> vars = new HashMap<>();
        vars.put(VAR_EXECUTOR, String.valueOf(follow.getMainUserId()));
        appendPassVariables(follow, vars);
        if (migrate) {
            vars.put(VAR_MIGRATE, true);
        }
        return vars;
    }

    private void appendPassVariables(OdmTaskFollow follow, Map<String, Object> vars) {
        if (follow.getAcceptUserId() != null) {
            vars.put(VAR_ACCEPTOR, String.valueOf(follow.getAcceptUserId()));
            vars.put(VAR_PASS_ACCEPT, String.valueOf(follow.getAcceptUserId()));
        }
    }

    private Map<String, Object> migrateVars() {
        Map<String, Object> vars = new HashMap<>();
        vars.put(VAR_MIGRATE, true);
        vars.put("ignore", true);
        return vars;
    }

    private WorkflowTaskDTO findCurrentTask(Long instanceId, String nodeCode) {
        List<WorkflowTaskDTO> tasks = workflowService.listCurrentTasks(instanceId);
        if (tasks == null) {
            return null;
        }
        for (WorkflowTaskDTO task : tasks) {
            if (nodeCode.equals(task.getNodeCode())) {
                return task;
            }
        }
        return null;
    }

    private boolean hasNode(Collection<WorkflowTaskDTO> tasks, String nodeCode) {
        if (tasks == null) {
            return false;
        }
        for (WorkflowTaskDTO task : tasks) {
            if (nodeCode.equals(task.getNodeCode())) {
                return true;
            }
        }
        return false;
    }
}

