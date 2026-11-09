package org.dromara.base.service;

import org.dromara.base.domain.bo.BaseBomBo;
import org.dromara.base.domain.vo.BaseBomVo;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;

import java.util.Collection;
import java.util.List;

public interface IBaseBomService {

    BaseBomVo queryById(Long bomId);

    PageResult<BaseBomVo> queryPageList(BaseBomBo bo, PageQuery pageQuery);

    List<BaseBomVo> queryList(BaseBomBo bo);

    Boolean insertByBo(BaseBomBo bo);

    Boolean updateByBo(BaseBomBo bo);

    Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid);
}
