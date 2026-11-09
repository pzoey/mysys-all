package org.dromara.base.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.base.domain.BaseBom;
import org.dromara.base.domain.BaseItem;
import org.dromara.base.domain.bo.BaseBomBo;
import org.dromara.base.domain.vo.BaseBomVo;
import org.dromara.base.mapper.BaseBomMapper;
import org.dromara.base.mapper.BaseItemMapper;
import org.dromara.base.service.IBaseBomService;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@RequiredArgsConstructor
@Service
public class BaseBomServiceImpl implements IBaseBomService {

    private final BaseBomMapper bomMapper;
    private final BaseItemMapper itemMapper;

    @Override
    public BaseBomVo queryById(Long bomId) {
        BaseBomVo vo = bomMapper.selectVoById(bomId);
        fillItemNames(List.of(vo));
        return vo;
    }

    @Override
    public PageResult<BaseBomVo> queryPageList(BaseBomBo bo, PageQuery pageQuery) {
        LambdaQueryWrapper<BaseBom> lqw = buildQueryWrapper(bo);
        Page<BaseBomVo> result = bomMapper.selectVoPage(pageQuery.build(), lqw);
        fillItemNames(result.getRecords());
        return PageResult.build(result.getRecords(), result.getTotal());
    }

    @Override
    public List<BaseBomVo> queryList(BaseBomBo bo) {
        List<BaseBomVo> list = bomMapper.selectVoList(buildQueryWrapper(bo));
        fillItemNames(list);
        return list;
    }

    private void fillItemNames(List<BaseBomVo> list) {
        if (list == null || list.isEmpty()) {
            return;
        }
        Set<Long> ids = new HashSet<>();
        for (BaseBomVo vo : list) {
            if (vo == null) {
                continue;
            }
            if (vo.getParentItemId() != null) {
                ids.add(vo.getParentItemId());
            }
            if (vo.getChildItemId() != null) {
                ids.add(vo.getChildItemId());
            }
        }
        if (ids.isEmpty()) {
            return;
        }
        List<BaseItem> items = itemMapper.selectByIds(ids);
        Map<Long, BaseItem> map = new HashMap<>();
        for (BaseItem item : items) {
            map.put(item.getItemId(), item);
        }
        for (BaseBomVo vo : list) {
            if (vo == null) {
                continue;
            }
            BaseItem parent = map.get(vo.getParentItemId());
            if (parent != null) {
                vo.setParentItemCode(parent.getItemCode());
                vo.setParentItemName(parent.getItemName());
            }
            BaseItem child = map.get(vo.getChildItemId());
            if (child != null) {
                vo.setChildItemCode(child.getItemCode());
                vo.setChildItemName(child.getItemName());
            }
        }
    }

    private LambdaQueryWrapper<BaseBom> buildQueryWrapper(BaseBomBo bo) {
        LambdaQueryWrapper<BaseBom> lqw = Wrappers.lambdaQuery();
        lqw.eq(bo.getParentItemId() != null, BaseBom::getParentItemId, bo.getParentItemId());
        lqw.eq(bo.getChildItemId() != null, BaseBom::getChildItemId, bo.getChildItemId());
        lqw.eq(StringUtils.isNotBlank(bo.getStatus()), BaseBom::getStatus, bo.getStatus());
        lqw.orderByAsc(BaseBom::getOrderNum).orderByAsc(BaseBom::getBomId);
        return lqw;
    }

    @Override
    public Boolean insertByBo(BaseBomBo bo) {
        validateRelation(bo);
        BaseBom add = MapstructUtils.convert(bo, BaseBom.class);
        if (add.getOrderNum() == null) {
            add.setOrderNum(0);
        }
        if (StringUtils.isBlank(add.getStatus())) {
            add.setStatus("0");
        }
        boolean flag = bomMapper.insert(add) > 0;
        if (flag) {
            bo.setBomId(add.getBomId());
        }
        return flag;
    }

    @Override
    public Boolean updateByBo(BaseBomBo bo) {
        validateRelation(bo);
        BaseBom update = MapstructUtils.convert(bo, BaseBom.class);
        return bomMapper.updateById(update) > 0;
    }

    private void validateRelation(BaseBomBo bo) {
        if (Objects.equals(bo.getParentItemId(), bo.getChildItemId())) {
            throw new ServiceException("父品号与子件不能相同");
        }
        if (itemMapper.selectById(bo.getParentItemId()) == null) {
            throw new ServiceException("父品号不存在");
        }
        if (itemMapper.selectById(bo.getChildItemId()) == null) {
            throw new ServiceException("子件品号不存在");
        }
        Long count = bomMapper.selectCount(Wrappers.<BaseBom>lambdaQuery()
            .eq(BaseBom::getParentItemId, bo.getParentItemId())
            .eq(BaseBom::getChildItemId, bo.getChildItemId())
            .ne(bo.getBomId() != null, BaseBom::getBomId, bo.getBomId()));
        if (count != null && count > 0) {
            throw new ServiceException("该父品号下已存在相同子件");
        }
    }

    @Override
    public Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid) {
        return bomMapper.deleteByIds(ids) > 0;
    }
}
