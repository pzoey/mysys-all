package org.dromara.odm.workflow;

import org.dromara.common.core.enums.BusinessStatusEnum;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.odm.domain.OdmTaskFollow;
import org.dromara.odm.mapper.OdmTaskFollowMapper;
import org.dromara.workflow.api.WorkflowService;
import org.dromara.workflow.api.domain.CompleteTaskDTO;
import org.dromara.workflow.api.domain.StartProcessDTO;
import org.dromara.workflow.api.domain.StartProcessReturnDTO;
import org.dromara.workflow.api.domain.WorkflowTaskDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class OdmFollowWorkflowHelperTest {
    private final WorkflowService workflow = mock(WorkflowService.class);
    private final OdmTaskFollowMapper mapper = mock(OdmTaskFollowMapper.class);
    private final OdmFollowFlowBootstrap bootstrap = mock(OdmFollowFlowBootstrap.class);
    private final OdmFollowWorkflowHelper helper = new OdmFollowWorkflowHelper(workflow, mapper, bootstrap);
    private OdmTaskFollow follow;

    @BeforeEach
    void setup() {
        when(workflow.getInstanceIdByBusinessId("1")).thenReturn(null);
        follow = new OdmTaskFollow();
        follow.setFollowId(1L);
        follow.setMainUserId(20L);
        follow.setAcceptUserId(10L);
        follow.setExecStatus("1");
    }

    @Test
    void creationActivatesExecutorTaskWithoutCompletingIt() {
        when(workflow.startWorkFlow(any())).thenReturn(new StartProcessReturnDTO(100L, 200L));
        when(workflow.updateAssignee(List.of(200L), "20")).thenReturn(true);
        when(mapper.updateById(any(OdmTaskFollow.class))).thenReturn(1);
        helper.startForFollow(follow, false);
        verify(bootstrap).requirePublishedFlow();
        verify(workflow).activateBusinessTask("1");
        verify(workflow, never()).completeTask(any(CompleteTaskDTO.class));
        assertEquals(100L, follow.getWfInstanceId());
        assertEquals(BusinessStatusEnum.WAITING.getStatus(), follow.getWfStatus());
        assertEquals("1", follow.getExecStatus());
        ArgumentCaptor<StartProcessDTO> request = ArgumentCaptor.forClass(StartProcessDTO.class);
        verify(workflow).startWorkFlow(request.capture());
        assertEquals("20", request.getValue().getHandler());
        assertEquals("10", request.getValue().getVariables().get("pass:odmFollowAccept"));
    }

    @Test
    void unavailableDefinitionStopsBeforeStartingEngine() {
        doThrow(new ServiceException("跟进流程尚未就绪")).when(bootstrap).requirePublishedFlow();
        assertThrows(ServiceException.class, () -> helper.startForFollow(follow, false));
        verify(workflow, never()).startWorkFlow(any());
        verify(mapper, never()).updateById(any(OdmTaskFollow.class));
    }

    @Test
    void missingFirstTaskAndFailedAssignmentNeverSaveAssociation() {
        when(workflow.startWorkFlow(any())).thenReturn(new StartProcessReturnDTO(100L, null));
        assertThrows(ServiceException.class, () -> helper.startForFollow(follow, false));
        when(workflow.startWorkFlow(any())).thenReturn(new StartProcessReturnDTO(100L, 200L));
        when(workflow.updateAssignee(List.of(200L), "20")).thenReturn(false);
        assertThrows(ServiceException.class, () -> helper.startForFollow(follow, false));
        verify(workflow, never()).activateBusinessTask(any());
        verify(mapper, never()).updateById(any(OdmTaskFollow.class));
    }

    @Test
    void failedAssociationWritePropagatesFailureToCreationTransaction() {
        when(workflow.startWorkFlow(any())).thenReturn(new StartProcessReturnDTO(100L, 200L));
        when(workflow.updateAssignee(List.of(200L), "20")).thenReturn(true);
        when(mapper.updateById(any(OdmTaskFollow.class))).thenReturn(0);
        assertThrows(ServiceException.class, () -> helper.startForFollow(follow, false));
    }

    @Test
    void existingInstanceIsNotStartedAgainOrForcedOntoNewDefinition() {
        follow.setWfInstanceId(100L);
        helper.startForFollow(follow, false);
        verifyNoInteractions(bootstrap, workflow);
    }

    @Test
    void submissionRejectionResubmissionAndPassKeepNodeTargetsAndPersonnel() {
        follow.setWfInstanceId(100L);
        follow.setExecStatus("2");
        WorkflowTaskDTO execute = task(200L, OdmFollowWorkflowHelper.NODE_EXECUTE);
        WorkflowTaskDTO accept = task(201L, OdmFollowWorkflowHelper.NODE_ACCEPT);
        when(workflow.listCurrentTasks(100L)).thenReturn(List.of(execute), List.of(accept),
            List.of(execute), List.of(accept));
        when(workflow.completeTask(any(CompleteTaskDTO.class))).thenReturn(true);
        when(workflow.backProcess(201L, OdmFollowWorkflowHelper.NODE_EXECUTE, "重做", null)).thenReturn(true);
        OdmTaskFollow rejected = new OdmTaskFollow();
        rejected.setFollowId(1L);
        rejected.setExecStatus("2");
        rejected.setOwnerUserId(20L);
        when(mapper.selectById(1L)).thenReturn(rejected);
        when(mapper.updateById(rejected)).thenReturn(1);

        helper.completeCurrentNode(follow, OdmFollowWorkflowHelper.NODE_EXECUTE, "提交验收", null);
        helper.rejectToExecute(follow, "重做");
        helper.completeCurrentNode(follow, OdmFollowWorkflowHelper.NODE_EXECUTE, "再次提交", null);
        helper.completeCurrentNode(follow, OdmFollowWorkflowHelper.NODE_ACCEPT, "通过", null);

        verify(workflow).activateBusinessTask("1");
        assertEquals("2", rejected.getExecStatus());
        assertEquals(20L, rejected.getOwnerUserId());
        assertEquals(BusinessStatusEnum.WAITING.getStatus(), rejected.getWfStatus());
        ArgumentCaptor<CompleteTaskDTO> requests = ArgumentCaptor.forClass(CompleteTaskDTO.class);
        verify(workflow, times(3)).completeTask(requests.capture());
        assertEquals(List.of(200L, 200L, 201L), requests.getAllValues().stream().map(CompleteTaskDTO::getTaskId).toList());
        assertTrue(requests.getAllValues().stream().allMatch(r -> "10".equals(r.getVariables().get("pass:odmFollowAccept"))));
    }

    @Test
    void failedCompletionRejectionAndCancellationCannotReportSuccess() {
        follow.setWfInstanceId(100L);
        when(workflow.listCurrentTasks(100L)).thenReturn(List.of(task(201L, OdmFollowWorkflowHelper.NODE_ACCEPT)));
        assertThrows(ServiceException.class,
            () -> helper.completeCurrentNode(follow, OdmFollowWorkflowHelper.NODE_ACCEPT, "通过", null));
        assertThrows(ServiceException.class, () -> helper.rejectToExecute(follow, "重做"));
        assertThrows(ServiceException.class, () -> helper.cancelProcess(follow, null));
        verify(workflow, never()).activateBusinessTask(any());
        when(workflow.cancelProcessApply("1", "取消跟进")).thenReturn(true);
        assertDoesNotThrow(() -> helper.cancelProcess(follow, null));
    }

    private WorkflowTaskDTO task(Long id, String node) {
        WorkflowTaskDTO task = new WorkflowTaskDTO();
        task.setTaskId(id);
        task.setNodeCode(node);
        return task;
    }
}
