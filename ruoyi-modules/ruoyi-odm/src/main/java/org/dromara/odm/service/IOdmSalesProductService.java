package org.dromara.odm.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.odm.domain.bo.OdmSalesProductBo;
import org.dromara.odm.domain.vo.OdmSalesProductVo;

import java.util.Collection;
import java.util.List;

public interface IOdmSalesProductService {
    OdmSalesProductVo queryById(Long id);

    PageResult<OdmSalesProductVo> queryPageList(OdmSalesProductBo bo, PageQuery pageQuery);

    List<OdmSalesProductVo> queryList(OdmSalesProductBo bo);

    List<OdmSalesProductVo> listByTask(Long taskId);

    Boolean insertByBo(OdmSalesProductBo bo);

    Boolean updateByBo(OdmSalesProductBo bo);

    OdmSalesProductVo copy(Long productId);

    Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid);
}
