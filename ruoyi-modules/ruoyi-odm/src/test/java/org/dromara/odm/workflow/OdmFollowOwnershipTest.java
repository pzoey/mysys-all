package org.dromara.odm.workflow;

import org.dromara.common.core.enums.BusinessStatusEnum;
import org.dromara.odm.domain.OdmTaskFollow;
import org.dromara.odm.mapper.OdmTaskFollowMapper;
import org.dromara.workflow.api.event.ProcessEvent;
import org.dromara.workflow.api.event.ProcessTaskEvent;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OdmFollowOwnershipTest {
    @Test
    void followsExecutionAcceptanceRejectionAndCompletion() {
        OdmTaskFollowMapper mapper = mock(OdmTaskFollowMapper.class);
        OdmFollowWorkflowHelper helper = mock(OdmFollowWorkflowHelper.class);
        OdmTaskFollow follow = new OdmTaskFollow();
        follow.setFollowId(1L);
        follow.setMainUserId(20L);
        follow.setAcceptUserId(10L);
        follow.setOwnerUserId(20L);
        follow.setExecStatus("2");
        when(mapper.selectById(1L)).thenReturn(follow);
        OdmFollowWorkflowListener listener = new OdmFollowWorkflowListener(mapper, helper);
        ProcessTaskEvent task = new ProcessTaskEvent();
        task.setBusinessId("1");
        task.setTaskId(2L);
        task.setNodeCode(OdmFollowWorkflowHelper.NODE_ACCEPT);
        listener.onProcessTaskEvent(task);
        assertEquals(10L, follow.getOwnerUserId());
        assertEquals("3", follow.getExecStatus());
        verify(helper).syncAssignee(2L, 10L);
        task.setNodeCode(OdmFollowWorkflowHelper.NODE_EXECUTE);
        listener.onProcessTaskEvent(task);
        assertEquals(20L, follow.getOwnerUserId());
        assertEquals("2", follow.getExecStatus());
        verify(helper).syncAssignee(2L, 20L);
        ProcessEvent finish = new ProcessEvent();
        finish.setBusinessId("1");
        finish.setStatus(BusinessStatusEnum.FINISH.getStatus());
        listener.onProcessEvent(finish);
        assertNull(follow.getOwnerUserId());
        assertEquals("5", follow.getExecStatus());
        assertEquals(10L, follow.getAcceptUserId());
        assertEquals(20L, follow.getMainUserId());
    }

    @Test
    void cancellationClearsOwnership() {
        OdmTaskFollowMapper mapper = mock(OdmTaskFollowMapper.class);
        OdmTaskFollow follow = new OdmTaskFollow();
        follow.setOwnerUserId(20L);
        when(mapper.selectById(1L)).thenReturn(follow);
        ProcessEvent event = new ProcessEvent();
        event.setBusinessId("1");
        event.setStatus(BusinessStatusEnum.CANCEL.getStatus());
        new OdmFollowWorkflowListener(mapper, mock(OdmFollowWorkflowHelper.class)).onProcessEvent(event);
        assertNull(follow.getOwnerUserId());
        assertEquals("6", follow.getExecStatus());
    }
}
