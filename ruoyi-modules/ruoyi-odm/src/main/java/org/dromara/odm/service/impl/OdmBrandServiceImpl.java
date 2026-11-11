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
import org.dromara.odm.domain.OdmBrand;
import org.dromara.odm.domain.OdmCustomer;
import org.dromara.odm.domain.bo.OdmBrandBo;
import org.dromara.odm.domain.vo.OdmBrandVo;
import org.dromara.odm.mapper.OdmBrandMapper;
import org.dromara.odm.mapper.OdmCustomerMapper;
import org.dromara.odm.service.IOdmBrandService;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@RequiredArgsConstructor
@Service
public class OdmBrandServiceImpl implements IOdmBrandService {
    private final OdmBrandMapper baseMapper;
    private final OdmCustomerMapper customerMapper;

    @Override
    public OdmBrandVo queryById(Long id) {
        OdmBrandVo vo = baseMapper.selectVoById(id);
        fillCustomerName(List.of(vo));
        return vo;
    }

    @Override
    public PageResult<OdmBrandVo> queryPageList(OdmBrandBo bo, PageQuery pageQuery) {
        Page<OdmBrandVo> result = baseMapper.selectVoPage(pageQuery.build(), buildQueryWrapper(bo));
        fillCustomerName(result.getRecords());
        return PageResult.build(result.getRecords(), result.getTotal());
    }

    @Override
    public List<OdmBrandVo> queryList(OdmBrandBo bo) {
        List<OdmBrandVo> list = baseMapper.selectVoList(buildQueryWrapper(bo));
        fillCustomerName(list);
        return list;
    }

    private void fillCustomerName(List<OdmBrandVo> list) {
        if (list == null || list.isEmpty()) {
            return;
        }
        Set<Long> ids = new HashSet<>();
        for (OdmBrandVo v : list) {
            if (v != null && v.getCustomerId() != null) {
                ids.add(v.getCustomerId());
            }
        }
        if (ids.isEmpty()) {
            return;
        }
        Map<Long, String> map = new HashMap<>();
        for (OdmCustomer c : customerMapper.selectByIds(ids)) {
            map.put(c.getCustomerId(), c.getCustomerName());
        }
        for (OdmBrandVo v : list) {
            if (v != null && v.getCustomerId() != null) {
                v.setCustomerName(map.get(v.getCustomerId()));
            }
        }
    }

    private LambdaQueryWrapper<OdmBrand> buildQueryWrapper(OdmBrandBo bo) {
        return Wrappers.<OdmBrand>lambdaQuery()
            .eq(bo.getBrandId() != null, OdmBrand::getBrandId, bo.getBrandId())
            .eq(bo.getCustomerId() != null, OdmBrand::getCustomerId, bo.getCustomerId())
            .like(StringUtils.isNotBlank(bo.getBrandName()), OdmBrand::getBrandName, bo.getBrandName())
            .like(StringUtils.isNotBlank(bo.getBrandCode()), OdmBrand::getBrandCode, bo.getBrandCode())
            .eq(StringUtils.isNotBlank(bo.getStatus()), OdmBrand::getStatus, bo.getStatus())
            .orderByDesc(OdmBrand::getBrandId);
    }

    @Override
    public Boolean insertByBo(OdmBrandBo bo) {
        assertCustomer(bo.getCustomerId());
        validBrandCode(bo.getBrandCode(), null, true);
        OdmBrand add = MapstructUtils.convert(bo, OdmBrand.class);
        if (StringUtils.isBlank(add.getStatus())) {
            add.setStatus("0");
        }
        boolean flag = baseMapper.insert(add) > 0;
        if (flag) {
            bo.setBrandId(add.getBrandId());
        }
        return flag;
    }

    @Override
    public Boolean updateByBo(OdmBrandBo bo) {
        assertCustomer(bo.getCustomerId());
        validBrandCode(bo.getBrandCode(), bo.getBrandId(), false);
        OdmBrand update = MapstructUtils.convert(bo, OdmBrand.class);
        return baseMapper.updateById(update) > 0;
    }

    private void assertCustomer(Long customerId) {
        if (customerId == null || customerMapper.selectById(customerId) == null) {
            throw new ServiceException("所属客户不存在");
        }
    }

    private void validBrandCode(String code, Long brandId, boolean insert) {
        if (StringUtils.isBlank(code)) {
            return;
        }
        Long c = baseMapper.selectCount(Wrappers.<OdmBrand>lambdaQuery()
            .eq(OdmBrand::getBrandCode, code)
            .ne(!insert && brandId != null, OdmBrand::getBrandId, brandId));
        if (c != null && c > 0) {
            throw new ServiceException("品牌编码已存在：" + code);
        }
    }

    @Override
    public Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid) {
        return baseMapper.deleteByIds(ids) > 0;
    }
}
