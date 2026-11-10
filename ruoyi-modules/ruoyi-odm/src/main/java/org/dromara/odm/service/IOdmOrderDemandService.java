package org.dromara.odm.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.odm.domain.bo.OdmOrderDemandBo;
import org.dromara.odm.domain.vo.OdmOrderDemandVo;

import java.util.Collection;
import java.util.List;

public interface IOdmOrderDemandService {
    OdmOrderDemandVo queryById(Long id);

    PageResult<OdmOrderDemandVo> queryPageList(OdmOrderDemandBo bo, PageQuery pageQuery);

    List<OdmOrderDemandVo> queryList(OdmOrderDemandBo bo);

    List<OdmOrderDemandVo> listByTask(Long taskId);

    Boolean insertByBo(OdmOrderDemandBo bo);

    Boolean updateByBo(OdmOrderDemandBo bo);

    Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid);
}
