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
import org.dromara.odm.domain.OdmCustomer;
import org.dromara.odm.domain.bo.OdmCustomerBo;
import org.dromara.odm.domain.vo.OdmCustomerVo;
import org.dromara.odm.mapper.OdmCountryMapper;
import org.dromara.odm.mapper.OdmCustomerMapper;
import org.dromara.odm.service.IOdmCustomerService;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;

@RequiredArgsConstructor
@Service
public class OdmCustomerServiceImpl implements IOdmCustomerService {
    private final OdmCustomerMapper baseMapper;
    private final OdmCountryMapper countryMapper;

    @Override
    public OdmCustomerVo queryById(Long id) {
        return baseMapper.selectVoById(id);
    }

    @Override
    public PageResult<OdmCustomerVo> queryPageList(OdmCustomerBo bo, PageQuery pageQuery) {
        Page<OdmCustomerVo> result = baseMapper.selectVoPage(pageQuery.build(), buildQueryWrapper(bo));
        return PageResult.build(result.getRecords(), result.getTotal());
    }

    @Override
    public List<OdmCustomerVo> queryList(OdmCustomerBo bo) {
        return baseMapper.selectVoList(buildQueryWrapper(bo));
    }

    private LambdaQueryWrapper<OdmCustomer> buildQueryWrapper(OdmCustomerBo bo) {
        return Wrappers.<OdmCustomer>lambdaQuery()
            .eq(bo.getCustomerId() != null, OdmCustomer::getCustomerId, bo.getCustomerId())
            .like(StringUtils.isNotBlank(bo.getCustomerCode()), OdmCustomer::getCustomerCode, bo.getCustomerCode())
            .like(StringUtils.isNotBlank(bo.getCustomerName()), OdmCustomer::getCustomerName, bo.getCustomerName())
            .eq(bo.getCountryId() != null, OdmCustomer::getCountryId, bo.getCountryId())
            .eq(StringUtils.isNotBlank(bo.getStatus()), OdmCustomer::getStatus, bo.getStatus())
            .orderByDesc(OdmCustomer::getCustomerId);
    }

    @Override
    public Boolean insertByBo(OdmCustomerBo bo) {
        fillCountrySnapshot(bo);
        OdmCustomer add = MapstructUtils.convert(bo, OdmCustomer.class);
        validUnique(add, true);
        if (StringUtils.isBlank(add.getStatus())) {
            add.setStatus("0");
        }
        boolean flag = baseMapper.insert(add) > 0;
        if (flag) {
            bo.setCustomerId(add.getCustomerId());
        }
        return flag;
    }

    @Override
    public Boolean updateByBo(OdmCustomerBo bo) {
        fillCountrySnapshot(bo);
        OdmCustomer update = MapstructUtils.convert(bo, OdmCustomer.class);
        validUnique(update, false);
        return baseMapper.updateById(update) > 0;
    }

    private void fillCountrySnapshot(OdmCustomerBo bo) {
        if (bo.getCountryId() == null) {
            return;
        }
        OdmCountry c = countryMapper.selectById(bo.getCountryId());
        if (c == null) {
            throw new ServiceException("注册国家不存在");
        }
        bo.setCountryName(c.getCountryName());
    }

    private void validUnique(OdmCustomer e, boolean insert) {
        Long c = baseMapper.selectCount(Wrappers.<OdmCustomer>lambdaQuery()
            .eq(OdmCustomer::getCustomerCode, e.getCustomerCode())
            .ne(!insert && e.getCustomerId() != null, OdmCustomer::getCustomerId, e.getCustomerId()));
        if (c != null && c > 0) {
            throw new ServiceException("客户代码已存在：" + e.getCustomerCode());
        }
    }

    @Override
    public Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid) {
        return baseMapper.deleteByIds(ids) > 0;
    }
}
