package org.dromara.base.service;

import org.dromara.base.domain.bo.BaseItemBo;
import org.dromara.base.domain.bo.BaseItemImageBo;
import org.dromara.base.domain.vo.BaseItemImageVo;
import org.dromara.base.domain.vo.BaseItemVo;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;

import java.util.Collection;
import java.util.List;

public interface IBaseItemService {

    BaseItemVo queryById(Long itemId);

    PageResult<BaseItemVo> queryPageList(BaseItemBo bo, PageQuery pageQuery);

    List<BaseItemVo> queryList(BaseItemBo bo);

    Boolean insertByBo(BaseItemBo bo);

    Boolean updateByBo(BaseItemBo bo);

    Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid);

    List<BaseItemImageVo> listImages(Long itemId);

    Boolean addImage(BaseItemImageBo bo);

    Boolean removeImages(Collection<Long> imageIds);
}
