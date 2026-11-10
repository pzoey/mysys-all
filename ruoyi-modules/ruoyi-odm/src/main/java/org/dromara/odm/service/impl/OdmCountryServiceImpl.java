package org.dromara.odm.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.odm.domain.OdmCountry;
import org.dromara.odm.domain.bo.OdmCountryBo;
import org.dromara.odm.domain.vo.OdmCountryVo;
import org.dromara.odm.mapper.OdmCountryMapper;
import org.dromara.odm.service.IOdmCountryService;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;

@RequiredArgsConstructor
@Service
public class OdmCountryServiceImpl implements IOdmCountryService {
    private final OdmCountryMapper baseMapper;

    @Override
    public OdmCountryVo queryById(Long id) {
        return baseMapper.selectVoById(id);
    }

    @Override
    public PageResult<OdmCountryVo> queryPageList(OdmCountryBo bo, PageQuery pageQuery) {
        Page<OdmCountryVo> result = baseMapper.selectVoPage(pageQuery.build(), buildQueryWrapper(bo));
        return PageResult.build(result.getRecords(), result.getTotal());
    }

    @Override
    public List<OdmCountryVo> queryList(OdmCountryBo bo) {
        return baseMapper.selectVoList(buildQueryWrapper(bo));
    }

    private LambdaQueryWrapper<OdmCountry> buildQueryWrapper(OdmCountryBo bo) {
        return Wrappers.<OdmCountry>lambdaQuery()
            .like(StringUtils.isNotBlank(bo.getCountryCode()), OdmCountry::getCountryCode, bo.getCountryCode())
            .like(StringUtils.isNotBlank(bo.getCountryName()), OdmCountry::getCountryName, bo.getCountryName())
            .eq(StringUtils.isNotBlank(bo.getStatus()), OdmCountry::getStatus, bo.getStatus())
            .orderByAsc(OdmCountry::getOrderNum)
            .orderByAsc(OdmCountry::getCountryId);
    }

    @Override
    public Boolean insertByBo(OdmCountryBo bo) {
        OdmCountry add = MapstructUtils.convert(bo, OdmCountry.class);
        validUnique(add, true);
        if (StringUtils.isBlank(add.getStatus())) {
            add.setStatus("0");
        }
        if (add.getOrderNum() == null) {
            add.setOrderNum(0);
        }
        boolean flag = baseMapper.insert(add) > 0;
        if (flag) {
            bo.setCountryId(add.getCountryId());
        }
        return flag;
    }

    @Override
    public Boolean updateByBo(OdmCountryBo bo) {
        OdmCountry update = MapstructUtils.convert(bo, OdmCountry.class);
        validUnique(update, false);
        return baseMapper.updateById(update) > 0;
    }

    private void validUnique(OdmCountry e, boolean insert) {
        Long c = baseMapper.selectCount(Wrappers.<OdmCountry>lambdaQuery()
            .eq(OdmCountry::getCountryCode, e.getCountryCode())
            .ne(!insert && e.getCountryId() != null, OdmCountry::getCountryId, e.getCountryId()));
        if (c != null && c > 0) {
            throw new ServiceException("国家编码已存在：" + e.getCountryCode());
        }
    }

    @Override
    public Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid) {
        return baseMapper.deleteByIds(ids) > 0;
    }
}
