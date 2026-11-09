package org.dromara.odm.service;
import org.dromara.common.core.domain.PageResult; import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.odm.domain.bo.OdmProjectBo; import org.dromara.odm.domain.vo.OdmProjectVo;
import java.util.Collection; import java.util.List;
public interface IOdmProjectService {
  OdmProjectVo queryById(Long id);
  PageResult<OdmProjectVo> queryPageList(OdmProjectBo bo, PageQuery pageQuery);
  List<OdmProjectVo> queryList(OdmProjectBo bo);
  Boolean insertByBo(OdmProjectBo bo);
  Boolean updateByBo(OdmProjectBo bo);
  Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid);
}
