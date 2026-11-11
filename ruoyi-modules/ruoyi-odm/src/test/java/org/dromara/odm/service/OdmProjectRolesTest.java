package org.dromara.odm.service;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.odm.domain.bo.OdmProjectBo;
import org.dromara.odm.mapper.*;
import org.dromara.odm.service.impl.OdmProjectServiceImpl;
import org.dromara.system.api.UserService;
import org.dromara.system.api.domain.UserDTO;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class OdmProjectRolesTest {
    @Test
    void rejectsMissingSamePersonAndDisabledRolesBeforeWriting() {
        OdmProjectMapper mapper = mock(OdmProjectMapper.class);
        UserService users = mock(UserService.class);
        OdmProjectServiceImpl service = new OdmProjectServiceImpl(mapper, mock(OdmCustomerMapper.class),
            mock(OdmBrandMapper.class), mock(OdmCountryMapper.class), mock(OdmTaskMapper.class),
            mock(OdmTaskFollowMapper.class), users);
        OdmProjectBo bo = new OdmProjectBo();
        assertThrows(ServiceException.class, () -> service.insertByBo(bo));
        bo.setArUserId(10L);
        bo.setSrUserId(10L);
        bo.setFrUserId(30L);
        assertThrows(ServiceException.class, () -> service.insertByBo(bo));
        bo.setSrUserId(20L);
        UserDTO disabled = new UserDTO();
        disabled.setUserId(20L);
        disabled.setStatus("1");
        when(users.selectListByIds(any())).thenReturn(List.of(disabled));
        assertThrows(ServiceException.class, () -> service.insertByBo(bo));
        verifyNoInteractions(mapper);
    }
}
