package org.dromara.odm.service;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.odm.domain.bo.OdmCustomerBo;
import org.dromara.odm.domain.vo.OdmCustomerVo;
import java.util.Collection;
import java.util.List;
public interface IOdmCustomerService {
    OdmCustomerVo queryById(Long id);
    PageResult<OdmCustomerVo> queryPageList(OdmCustomerBo bo, PageQuery pageQuery);
    List<OdmCustomerVo> queryList(OdmCustomerBo bo);
    Boolean insertByBo(OdmCustomerBo bo);
    Boolean updateByBo(OdmCustomerBo bo);
    Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid);
}
