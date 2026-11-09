package org.dromara.odm.service;
import org.dromara.common.core.domain.PageResult; import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.odm.domain.bo.OdmTaskFollowBo; import org.dromara.odm.domain.vo.OdmTaskFollowVo;
import java.util.Collection; import java.util.List;
public interface IOdmTaskFollowService {
  OdmTaskFollowVo queryById(Long id);
  PageResult<OdmTaskFollowVo> queryPageList(OdmTaskFollowBo bo, PageQuery pageQuery);
  List<OdmTaskFollowVo> queryList(OdmTaskFollowBo bo);
  Boolean insertByBo(OdmTaskFollowBo bo);
  Boolean updateByBo(OdmTaskFollowBo bo);
  Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid);
}
