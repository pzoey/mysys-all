package org.dromara.base.service;

import org.dromara.base.domain.bo.BaseFeatureGroupBo;
import org.dromara.base.domain.vo.BaseFeatureGroupVo;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;

import java.util.Collection;
import java.util.List;

public interface IBaseFeatureGroupService {

    BaseFeatureGroupVo queryById(Long groupId);

    PageResult<BaseFeatureGroupVo> queryPageList(BaseFeatureGroupBo bo, PageQuery pageQuery);

    List<BaseFeatureGroupVo> queryList(BaseFeatureGroupBo bo);

    Boolean insertByBo(BaseFeatureGroupBo bo);

    Boolean updateByBo(BaseFeatureGroupBo bo);

    Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid);
}
