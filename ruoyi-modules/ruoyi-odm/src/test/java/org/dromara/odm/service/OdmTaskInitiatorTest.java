package org.dromara.odm.service;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.odm.domain.OdmProject;
import org.dromara.odm.domain.OdmTask;
import org.dromara.odm.domain.bo.OdmTaskBo;
import org.dromara.odm.mapper.OdmProjectMapper;
import org.dromara.odm.mapper.OdmTaskMapper;
import org.dromara.odm.service.impl.OdmTaskServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeAll;
import cn.hutool.extra.spring.SpringUtil;
import io.github.linpeilie.Converter;
import org.springframework.context.support.GenericApplicationContext;
import org.mockito.MockedStatic;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OdmTaskInitiatorTest {
    @BeforeAll
    static void initializeConverterBean() {
        GenericApplicationContext context = new GenericApplicationContext();
        context.registerBean(Converter.class, () -> mock(Converter.class));
        context.refresh();
        new SpringUtil().setApplicationContext(context);
    }

    @Test
    void arIsInitiatorAndNeverAutomaticallyBecomesOwner() {
        OdmTaskMapper tasks = mock(OdmTaskMapper.class);
        OdmProjectMapper projects = mock(OdmProjectMapper.class);
        OdmTaskServiceImpl service = new OdmTaskServiceImpl(tasks, projects);
        OdmProject project = new OdmProject();
        project.setArUserId(10L);
        when(projects.selectById(2L)).thenReturn(project);
        OdmTaskBo bo = new OdmTaskBo();
        bo.setProjectId(2L);
        bo.setInitiatorUserId(999L);
        bo.setOwnerUserId(999L);
        try (MockedStatic<LoginHelper> login = mockStatic(LoginHelper.class);
             MockedStatic<MapstructUtils> mappings = mockStatic(MapstructUtils.class)) {
            login.when(LoginHelper::getUserId).thenReturn(20L);
            assertThrows(ServiceException.class, () -> service.insertByBo(bo));
            verifyNoInteractions(tasks);
            login.when(LoginHelper::getUserId).thenReturn(10L);
            mappings.when(() -> MapstructUtils.convert(bo, OdmTask.class)).thenReturn(new OdmTask());
            service.insertByBo(bo);
        }
        assertEquals(10L, bo.getInitiatorUserId());
        assertEquals(10L, bo.getAcceptUserId());
        assertNull(bo.getOwnerUserId());
    }
}
