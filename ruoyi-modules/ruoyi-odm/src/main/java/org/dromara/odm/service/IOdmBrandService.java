package org.dromara.odm.service;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.odm.domain.bo.OdmBrandBo;
import org.dromara.odm.domain.vo.OdmBrandVo;
import java.util.Collection;
import java.util.List;
public interface IOdmBrandService {
    OdmBrandVo queryById(Long id);
    PageResult<OdmBrandVo> queryPageList(OdmBrandBo bo, PageQuery pageQuery);
    List<OdmBrandVo> queryList(OdmBrandBo bo);
    Boolean insertByBo(OdmBrandBo bo);
    Boolean updateByBo(OdmBrandBo bo);
    Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid);
}
