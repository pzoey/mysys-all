package org.dromara.odm.service;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.odm.domain.*;
import org.dromara.odm.domain.bo.OdmTaskFollowBo;
import org.dromara.odm.mapper.*;
import org.dromara.odm.service.impl.OdmTaskFollowServiceImpl;
import org.dromara.odm.workflow.OdmFollowWorkflowHelper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeAll;
import cn.hutool.extra.spring.SpringUtil;
import io.github.linpeilie.Converter;
import org.springframework.context.support.GenericApplicationContext;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.MockedStatic;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class OdmFollowAssignmentTest {
    @BeforeAll
    static void initializeConverterBean() {
        GenericApplicationContext context = new GenericApplicationContext();
        context.registerBean(Converter.class, () -> mock(Converter.class));
        context.refresh();
        new SpringUtil().setApplicationContext(context);
    }

    private final OdmTaskFollowMapper follows = mock(OdmTaskFollowMapper.class);
    private final OdmTaskMapper tasks = mock(OdmTaskMapper.class);
    private final OdmProjectMapper projects = mock(OdmProjectMapper.class);
    private final OdmFollowWorkflowHelper helper = mock(OdmFollowWorkflowHelper.class);
    private final OdmTaskFollowServiceImpl service = new OdmTaskFollowServiceImpl(follows,
        mock(OdmBizPartyMapper.class), tasks, projects, mock(OdmSalesProductMapper.class),
        mock(OdmSalesProductTierMapper.class), mock(OdmOrderDemandMapper.class), helper);
    private OdmTask task;
    private OdmProject project;

    @BeforeEach
    void setup() {
        task = new OdmTask();
        task.setTaskId(1L);
        task.setProjectId(2L);
        task.setTaskType("1");
        project = new OdmProject();
        project.setArUserId(10L);
        project.setSrUserId(20L);
        project.setFrUserId(30L);
        when(tasks.selectById(1L)).thenReturn(task);
        when(projects.selectById(2L)).thenReturn(project);
    }

    @ParameterizedTest
    @CsvSource({"1,2,20", "3,3,20", "2,4,20", "4,5,30"})
    void derivesAssignmentAndIgnoresForgedPersonnel(String type, String stage, Long executor) {
        task.setBusinessStage(stage);
        OdmTaskFollowBo bo = bo(type);
        OdmTaskFollow entity = new OdmTaskFollow();
        entity.setFollowType(type);
        entity.setMainUserId(999L);
        entity.setAcceptUserId(999L);
        entity.setOwnerUserId(999L);
        entity.setInitiatorUserId(999L);
        entity.setExecStatus("5");
        when(follows.insert(any(OdmTaskFollow.class))).thenAnswer(call -> {
            ((OdmTaskFollow) call.getArgument(0)).setFollowId(3L);
            return 1;
        });
        try (MockedStatic<LoginHelper> login = mockStatic(LoginHelper.class);
             MockedStatic<MapstructUtils> mappings = mockStatic(MapstructUtils.class)) {
            login.when(LoginHelper::getUserId).thenReturn(10L);
            mappings.when(() -> MapstructUtils.convert(bo, OdmTaskFollow.class)).thenReturn(entity);
            service.insertByBo(bo);
        }
        assertEquals(executor, entity.getMainUserId());
        assertEquals(executor, entity.getOwnerUserId());
        assertEquals(10L, entity.getInitiatorUserId());
        assertEquals(10L, entity.getAcceptUserId());
        assertEquals("1", entity.getExecStatus());
        verify(helper).startForFollow(entity, false);
    }

    @Test
    void refusesNonArAndMissingOrSelfExecutingRolesBeforeInsert() {
        task.setBusinessStage("2");
        OdmTaskFollowBo bo = bo("1");
        OdmTaskFollow entity = new OdmTaskFollow();
        entity.setFollowType("1");
        try (MockedStatic<LoginHelper> login = mockStatic(LoginHelper.class);
             MockedStatic<MapstructUtils> mappings = mockStatic(MapstructUtils.class)) {
            mappings.when(() -> MapstructUtils.convert(bo, OdmTaskFollow.class)).thenReturn(entity);
            login.when(LoginHelper::getUserId).thenReturn(20L);
            assertThrows(ServiceException.class, () -> service.insertByBo(bo));
            login.when(LoginHelper::getUserId).thenReturn(10L);
            project.setSrUserId(null);
            assertThrows(ServiceException.class, () -> service.insertByBo(bo));
            project.setSrUserId(10L);
            assertThrows(ServiceException.class, () -> service.insertByBo(bo));
        }
        verify(follows, never()).insert(any(OdmTaskFollow.class));
        verifyNoInteractions(helper);
    }

    @Test
    void ordinaryEditPreservesSnapshotAndTerminalOwnerAfterProjectReplacement() {
        OdmTaskFollow db = new OdmTaskFollow();
        db.setFollowId(3L);
        db.setTaskId(1L);
        db.setFollowType("1");
        db.setMainUserId(20L);
        db.setAcceptUserId(10L);
        db.setInitiatorUserId(10L);
        db.setExecStatus("5");
        project.setSrUserId(40L);
        when(follows.selectById(3L)).thenReturn(db);
        OdmTaskFollowBo bo = bo("1");
        bo.setFollowId(3L);
        OdmTaskFollow forged = new OdmTaskFollow();
        forged.setFollowType("1");
        forged.setMainUserId(40L);
        forged.setOwnerUserId(999L);
        forged.setExecStatus("1");
        try (MockedStatic<MapstructUtils> mappings = mockStatic(MapstructUtils.class)) {
            mappings.when(() -> MapstructUtils.convert(bo, OdmTaskFollow.class)).thenReturn(forged);
            service.updateByBo(bo);
        }
        assertEquals(20L, forged.getMainUserId());
        assertEquals(10L, forged.getAcceptUserId());
        assertNull(forged.getOwnerUserId());
        assertEquals("5", forged.getExecStatus());
        verifyNoInteractions(helper);
    }

    private OdmTaskFollowBo bo(String type) {
        OdmTaskFollowBo bo = new OdmTaskFollowBo();
        bo.setTaskId(1L);
        bo.setFollowType(type);
        return bo;
    }
}
