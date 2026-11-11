package org.dromara.odm.workflow;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.enums.BusinessStatusEnum;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.odm.domain.OdmTaskFollow;
import org.dromara.odm.mapper.OdmTaskFollowMapper;
import org.dromara.workflow.api.event.ProcessDeleteEvent;
import org.dromara.workflow.api.event.ProcessEvent;
import org.dromara.workflow.api.event.ProcessTaskEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 只处理 odm_task_follow。按流程事件回写跟进执行状态和流程字段。
 * 不删除业务跟进记录。迁移变量 odmMigrate=true 时不改业务时间与 exec_status。
 */
@Slf4j
@RequiredArgsConstructor
@Component
public class OdmFollowWorkflowListener {

    private final OdmTaskFollowMapper followMapper;
    private final OdmFollowWorkflowHelper workflowHelper;

    @EventListener(condition = "#processEvent.flowCode eq 'odm_task_follow'")
    public void onProcessEvent(ProcessEvent processEvent) {
        OdmTaskFollow follow = loadFollow(processEvent.getBusinessId());
        if (follow == null) {
            return;
        }
        boolean migrate = OdmFollowWorkflowHelper.isMigrate(processEvent.getParams());
        fillInstance(follow, processEvent.getInstanceId(), processEvent.getStatus());
        if (migrate) {
            followMapper.updateById(follow);
            return;
        }
        String status = processEvent.getStatus();
        if (Boolean.TRUE.equals(processEvent.getSubmit())) {
            if (!"2".equals(follow.getExecStatus())) {
                follow.setExecStatus("1");
            }
            follow.setWfStatus(BusinessStatusEnum.WAITING.getStatus());
        } else if (BusinessStatusEnum.FINISH.getStatus().equals(status)) {
            if (!"5".equals(follow.getExecStatus())) {
                follow.setExecStatus("5");
            }
            follow.setAcceptResult("1");
            if (follow.getAcceptTime() == null) {
                follow.setAcceptTime(LocalDateTime.now());
            }
            follow.setOwnerUserId(null);
            follow.setWfStatus(BusinessStatusEnum.FINISH.getStatus());
        } else if (BusinessStatusEnum.CANCEL.getStatus().equals(status)
            || BusinessStatusEnum.TERMINATION.getStatus().equals(status)
            || BusinessStatusEnum.INVALID.getStatus().equals(status)) {
            if (!"5".equals(follow.getExecStatus())) {
                follow.setExecStatus("6");
            }
            follow.setOwnerUserId(null);
            follow.setWfStatus(BusinessStatusEnum.CANCEL.getStatus());
        } else if (BusinessStatusEnum.BACK.getStatus().equals(status)) {
            applyRejected(follow);
            follow.setWfStatus(BusinessStatusEnum.BACK.getStatus());
        }
        followMapper.updateById(follow);
    }

    @EventListener(condition = "#processTaskEvent.flowCode eq 'odm_task_follow'")
    public void onProcessTaskEvent(ProcessTaskEvent processTaskEvent) {
        OdmTaskFollow follow = loadFollow(processTaskEvent.getBusinessId());
        if (follow == null) {
            return;
        }
        boolean migrate = OdmFollowWorkflowHelper.isMigrate(processTaskEvent.getParams());
        fillInstance(follow, processTaskEvent.getInstanceId(), processTaskEvent.getStatus());
        String nodeCode = processTaskEvent.getNodeCode();
        if (OdmFollowWorkflowHelper.NODE_EXECUTE.equals(nodeCode)) {
            follow.setOwnerUserId(follow.getMainUserId());
            if (!migrate && ("3".equals(follow.getExecStatus()) || "4".equals(follow.getExecStatus()))) {
                applyRejected(follow);
            }
            followMapper.updateById(follow);
            workflowHelper.syncAssignee(processTaskEvent.getTaskId(), follow.getMainUserId());
            return;
        }
        if (OdmFollowWorkflowHelper.NODE_ACCEPT.equals(nodeCode)) {
            follow.setOwnerUserId(follow.getAcceptUserId());
            if (!migrate) {
                follow.setExecStatus("3");
                follow.setCompleteDate(LocalDate.now());
                follow.setAcceptResult(null);
                follow.setAcceptTime(null);
            }
            followMapper.updateById(follow);
            workflowHelper.syncAssignee(processTaskEvent.getTaskId(), follow.getAcceptUserId());
            return;
        }
        followMapper.updateById(follow);
    }

    @EventListener(condition = "#processDeleteEvent.flowCode eq 'odm_task_follow'")
    public void onProcessDeleteEvent(ProcessDeleteEvent processDeleteEvent) {
        OdmTaskFollow follow = loadFollow(processDeleteEvent.getBusinessId());
        if (follow == null) {
            return;
        }
        follow.setWfInstanceId(null);
        follow.setWfFlowCode(null);
        follow.setWfStatus(BusinessStatusEnum.DRAFT.getStatus());
        followMapper.updateById(follow);
        log.info("已清除跟进流程关联，不删除业务记录 followId={}", follow.getFollowId());
    }

    private void applyRejected(OdmTaskFollow follow) {
        follow.setOwnerUserId(follow.getMainUserId());
        follow.setExecStatus("2");
        follow.setAcceptResult("2");
        follow.setAcceptTime(null);
    }

    private void fillInstance(OdmTaskFollow follow, Long instanceId, String status) {
        if (instanceId != null) {
            follow.setWfInstanceId(instanceId);
        }
        follow.setWfFlowCode(OdmFollowWorkflowHelper.FLOW_CODE);
        if (StringUtils.isNotBlank(status)) {
            follow.setWfStatus(status);
        }
    }

    private OdmTaskFollow loadFollow(String businessId) {
        if (StringUtils.isBlank(businessId)) {
            return null;
        }
        try {
            return followMapper.selectById(Long.valueOf(businessId));
        } catch (NumberFormatException ex) {
            log.warn("无法识别的跟进业务ID: {}", businessId);
            return null;
        }
    }
}
