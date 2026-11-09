package org.dromara.base.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.base.domain.BaseFeatureGroup;
import org.dromara.base.domain.bo.BaseFeatureGroupBo;
import org.dromara.base.domain.vo.BaseFeatureGroupVo;
import org.dromara.base.mapper.BaseFeatureGroupMapper;
import org.dromara.base.service.IBaseFeatureGroupService;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;

@RequiredArgsConstructor
@Service
public class BaseFeatureGroupServiceImpl implements IBaseFeatureGroupService {

    private final BaseFeatureGroupMapper baseMapper;

    @Override
    public BaseFeatureGroupVo queryById(Long groupId) {
        return baseMapper.selectVoById(groupId);
    }

    @Override
    public PageResult<BaseFeatureGroupVo> queryPageList(BaseFeatureGroupBo bo, PageQuery pageQuery) {
        LambdaQueryWrapper<BaseFeatureGroup> lqw = buildQueryWrapper(bo);
        Page<BaseFeatureGroupVo> result = baseMapper.selectVoPage(pageQuery.build(), lqw);
        return PageResult.build(result.getRecords(), result.getTotal());
    }

    @Override
    public List<BaseFeatureGroupVo> queryList(BaseFeatureGroupBo bo) {
        return baseMapper.selectVoList(buildQueryWrapper(bo));
    }

    private LambdaQueryWrapper<BaseFeatureGroup> buildQueryWrapper(BaseFeatureGroupBo bo) {
        LambdaQueryWrapper<BaseFeatureGroup> lqw = Wrappers.lambdaQuery();
        lqw.like(StringUtils.isNotBlank(bo.getGroupCode()), BaseFeatureGroup::getGroupCode, bo.getGroupCode());
        lqw.like(StringUtils.isNotBlank(bo.getGroupName()), BaseFeatureGroup::getGroupName, bo.getGroupName());
        lqw.eq(StringUtils.isNotBlank(bo.getStatus()), BaseFeatureGroup::getStatus, bo.getStatus());
        lqw.orderByAsc(BaseFeatureGroup::getOrderNum).orderByAsc(BaseFeatureGroup::getGroupId);
        return lqw;
    }

    @Override
    public Boolean insertByBo(BaseFeatureGroupBo bo) {
        BaseFeatureGroup add = MapstructUtils.convert(bo, BaseFeatureGroup.class);
        validUnique(add, true);
        if (add.getOrderNum() == null) {
            add.setOrderNum(0);
        }
        if (StringUtils.isBlank(add.getStatus())) {
            add.setStatus("0");
        }
        boolean flag = baseMapper.insert(add) > 0;
        if (flag) {
            bo.setGroupId(add.getGroupId());
        }
        return flag;
    }

    @Override
    public Boolean updateByBo(BaseFeatureGroupBo bo) {
        BaseFeatureGroup update = MapstructUtils.convert(bo, BaseFeatureGroup.class);
        validUnique(update, false);
        return baseMapper.updateById(update) > 0;
    }

    private void validUnique(BaseFeatureGroup entity, boolean insert) {
        Long count = baseMapper.selectCount(Wrappers.<BaseFeatureGroup>lambdaQuery()
            .eq(BaseFeatureGroup::getGroupCode, entity.getGroupCode())
            .ne(!insert && entity.getGroupId() != null, BaseFeatureGroup::getGroupId, entity.getGroupId()));
        if (count != null && count > 0) {
            throw new ServiceException("物料大类编码已存在：" + entity.getGroupCode());
        }
    }

    @Override
    public Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid) {
        return baseMapper.deleteByIds(ids) > 0;
    }
}
