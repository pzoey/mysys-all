package org.dromara.odm.service;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.odm.domain.bo.OdmCountryBo;
import org.dromara.odm.domain.vo.OdmCountryVo;
import java.util.Collection;
import java.util.List;
public interface IOdmCountryService {
    OdmCountryVo queryById(Long id);
    PageResult<OdmCountryVo> queryPageList(OdmCountryBo bo, PageQuery pageQuery);
    List<OdmCountryVo> queryList(OdmCountryBo bo);
    Boolean insertByBo(OdmCountryBo bo);
    Boolean updateByBo(OdmCountryBo bo);
    Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid);
}
