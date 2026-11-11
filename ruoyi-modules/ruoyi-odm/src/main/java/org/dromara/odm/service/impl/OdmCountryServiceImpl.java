package org.dromara.odm.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.core.toolkit.support.SFunction;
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

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Set;

@RequiredArgsConstructor
@Service
public class OdmCountryServiceImpl implements IOdmCountryService {
    private final OdmCountryMapper baseMapper;

    @Override
    public OdmCountryVo queryById(Long id) {
        return baseMapper.selectVoById(id);
    }

    private static final Set<String> STATUS_VALUES = Set.of("0", "1");

    @Override
    public PageResult<OdmCountryVo> queryPageList(OdmCountryBo bo, PageQuery pageQuery) {
        LambdaQueryWrapper<OdmCountry> lqw = buildQueryWrapper(bo);
        applySort(lqw, pageQuery);
        Page<OdmCountryVo> result = baseMapper.selectVoPage(pageQuery.build(), lqw);
        return PageResult.build(result.getRecords(), result.getTotal());
    }

    @Override
    public List<OdmCountryVo> queryList(OdmCountryBo bo) {
        LambdaQueryWrapper<OdmCountry> lqw = buildQueryWrapper(bo);
        lqw.orderByAsc(OdmCountry::getOrderNum).orderByAsc(OdmCountry::getCountryId);
        return baseMapper.selectVoList(lqw);
    }

    private LambdaQueryWrapper<OdmCountry> buildQueryWrapper(OdmCountryBo bo) {
        LambdaQueryWrapper<OdmCountry> lqw = Wrappers.lambdaQuery();
        lqw.eq(bo.getCountryId() != null, OdmCountry::getCountryId, bo.getCountryId());
        applyText(lqw, bo.getCountryCodeMatch(), bo.getCountryCode(), OdmCountry::getCountryCode);
        applyText(lqw, bo.getCountryNameMatch(), bo.getCountryName(), OdmCountry::getCountryName);
        applyStatuses(lqw, bo);
        if (StringUtils.isNotBlank(bo.getKeyword())) {
            String keyword = bo.getKeyword().trim();
            lqw.and(w -> w.like(OdmCountry::getCountryCode, keyword)
                .or().like(OdmCountry::getCountryName, keyword)
                .or().like(OdmCountry::getCountryNameEn, keyword));
        }
        return lqw;
    }

    private void applyStatuses(LambdaQueryWrapper<OdmCountry> lqw, OdmCountryBo bo) {
        if (StringUtils.isNotBlank(bo.getStatuses())) {
            List<String> values = splitCsv(bo.getStatuses());
            if (values.isEmpty()) {
                return;
            }
            if (!STATUS_VALUES.containsAll(values)) {
                throw new ServiceException("不支持的状态筛选");
            }
            lqw.in(OdmCountry::getStatus, values);
            return;
        }
        lqw.eq(StringUtils.isNotBlank(bo.getStatus()), OdmCountry::getStatus, bo.getStatus());
    }

    private void applySort(LambdaQueryWrapper<OdmCountry> lqw, PageQuery pageQuery) {
        String column = pageQuery == null ? null : pageQuery.getOrderByColumn();
        String direction = pageQuery == null ? null : pageQuery.getIsAsc();
        if (pageQuery != null) {
            pageQuery.setOrderByColumn(null);
            pageQuery.setIsAsc(null);
        }
        if (StringUtils.isBlank(column)) {
            lqw.orderByAsc(OdmCountry::getOrderNum).orderByAsc(OdmCountry::getCountryId);
            return;
        }
        boolean asc = resolveAsc(direction);
        switch (column) {
            case "countryCode" -> lqw.orderBy(true, asc, OdmCountry::getCountryCode);
            case "countryName" -> lqw.orderBy(true, asc, OdmCountry::getCountryName);
            case "countryNameEn" -> lqw.orderBy(true, asc, OdmCountry::getCountryNameEn);
            case "orderNum" -> lqw.orderBy(true, asc, OdmCountry::getOrderNum);
            case "status" -> lqw.orderBy(true, asc, OdmCountry::getStatus);
            case "countryId" -> lqw.orderBy(true, asc, OdmCountry::getCountryId);
            default -> throw new ServiceException("不支持的排序字段");
        }
        lqw.orderByAsc(OdmCountry::getCountryId);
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

    private void applyText(LambdaQueryWrapper<OdmCountry> lqw, String match, String value, SFunction<OdmCountry, ?> column) {
        if (StringUtils.isBlank(value)) {
            return;
        }
        String text = value.trim();
        if (StringUtils.isBlank(match) || "like".equals(match)) {
            lqw.like(column, text);
            return;
        }
        if ("eq".equals(match)) {
            lqw.eq(column, text);
            return;
        }
        throw new ServiceException("不支持的筛选操作符");
    }

    private List<String> splitCsv(String raw) {
        return Arrays.stream(raw.split(",")).map(String::trim).filter(StringUtils::isNotBlank).distinct().toList();
    }

    private boolean resolveAsc(String direction) {
        if (StringUtils.isBlank(direction)) {
            throw new ServiceException("排序参数有误");
        }
        String normalized = direction.trim().toLowerCase();
        if ("asc".equals(normalized) || "ascending".equals(normalized)) {
            return true;
        }
        if ("desc".equals(normalized) || "descending".equals(normalized)) {
            return false;
        }
        throw new ServiceException("排序参数有误");
    }
}
