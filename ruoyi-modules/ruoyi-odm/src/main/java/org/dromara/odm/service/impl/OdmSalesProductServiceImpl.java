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
import org.dromara.odm.domain.OdmOrderDemandLine;
import org.dromara.odm.domain.OdmProject;
import org.dromara.odm.domain.OdmSalesProduct;
import org.dromara.odm.domain.OdmSalesProductLine;
import org.dromara.odm.domain.OdmSalesProductTier;
import org.dromara.odm.domain.OdmTask;
import org.dromara.odm.domain.OdmTaskFollow;
import org.dromara.odm.domain.bo.OdmSalesProductBo;
import org.dromara.odm.domain.bo.OdmSalesProductLineBo;
import org.dromara.odm.domain.bo.OdmSalesProductTierBo;
import org.dromara.odm.domain.vo.OdmSalesProductLineVo;
import org.dromara.odm.domain.vo.OdmSalesProductTierVo;
import org.dromara.odm.domain.vo.OdmSalesProductVo;
import org.dromara.odm.mapper.OdmOrderDemandLineMapper;
import org.dromara.odm.mapper.OdmProjectMapper;
import org.dromara.odm.mapper.OdmSalesProductLineMapper;
import org.dromara.odm.mapper.OdmSalesProductMapper;
import org.dromara.odm.mapper.OdmSalesProductTierMapper;
import org.dromara.odm.mapper.OdmTaskFollowMapper;
import org.dromara.odm.mapper.OdmTaskMapper;
import org.dromara.odm.service.IOdmSalesProductService;
import org.dromara.odm.util.OdmSalesPriceRules;
import org.dromara.odm.util.OdmSalesPriceRules.Tier;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

@RequiredArgsConstructor
@Service
public class OdmSalesProductServiceImpl implements IOdmSalesProductService {
    private final OdmSalesProductMapper productMapper;
    private final OdmSalesProductLineMapper lineMapper;
    private final OdmSalesProductTierMapper tierMapper;
    private final OdmTaskMapper taskMapper;
    private final OdmProjectMapper projectMapper;
    private final OdmOrderDemandLineMapper orderLineMapper;
    private final OdmTaskFollowMapper followMapper;

    @Override
    public OdmSalesProductVo queryById(Long id) {
        OdmSalesProductVo vo = productMapper.selectVoById(id);
        if (vo == null) {
            return null;
        }
        fillRefs(List.of(vo), true);
        return vo;
    }

    @Override
    public PageResult<OdmSalesProductVo> queryPageList(OdmSalesProductBo bo, PageQuery pageQuery) {
        Page<OdmSalesProductVo> result = productMapper.selectVoPage(pageQuery.build(), buildQueryWrapper(bo));
        fillRefs(result.getRecords(), false);
        return PageResult.build(result.getRecords(), result.getTotal());
    }

    @Override
    public List<OdmSalesProductVo> queryList(OdmSalesProductBo bo) {
        List<OdmSalesProductVo> list = productMapper.selectVoList(buildQueryWrapper(bo));
        fillRefs(list, false);
        return list;
    }

    @Override
    public List<OdmSalesProductVo> listByTask(Long taskId) {
        if (taskId == null) {
            return List.of();
        }
        List<OdmSalesProductVo> list = productMapper.selectVoList(Wrappers.<OdmSalesProduct>lambdaQuery()
            .eq(OdmSalesProduct::getTaskId, taskId)
            .orderByDesc(OdmSalesProduct::getIsEffective)
            .orderByDesc(OdmSalesProduct::getVersionNo)
            .orderByDesc(OdmSalesProduct::getProductId));
        fillRefs(list, true);
        return list;
    }

    private LambdaQueryWrapper<OdmSalesProduct> buildQueryWrapper(OdmSalesProductBo bo) {
        return Wrappers.<OdmSalesProduct>lambdaQuery()
            .eq(bo.getTaskId() != null, OdmSalesProduct::getTaskId, bo.getTaskId())
            .eq(bo.getProjectId() != null, OdmSalesProduct::getProjectId, bo.getProjectId())
            .like(StringUtils.isNotBlank(bo.getProductCode()), OdmSalesProduct::getProductCode, bo.getProductCode())
            .like(StringUtils.isNotBlank(bo.getProductName()), OdmSalesProduct::getProductName, bo.getProductName())
            .eq(StringUtils.isNotBlank(bo.getIsEffective()), OdmSalesProduct::getIsEffective, bo.getIsEffective())
            .orderByDesc(OdmSalesProduct::getProductId);
    }

    private void fillRefs(List<OdmSalesProductVo> list, boolean withChildren) {
        if (list == null || list.isEmpty()) {
            return;
        }
        Set<Long> taskIds = new HashSet<>();
        Set<Long> projectIds = new HashSet<>();
        Set<Long> productIds = new HashSet<>();
        for (OdmSalesProductVo v : list) {
            if (v == null) {
                continue;
            }
            if (v.getTaskId() != null) {
                taskIds.add(v.getTaskId());
            }
            if (v.getProjectId() != null) {
                projectIds.add(v.getProjectId());
            }
            if (v.getProductId() != null) {
                productIds.add(v.getProductId());
            }
        }
        Map<Long, OdmTask> taskMap = new HashMap<>();
        if (!taskIds.isEmpty()) {
            for (OdmTask t : taskMapper.selectByIds(taskIds)) {
                taskMap.put(t.getTaskId(), t);
                if (t.getProjectId() != null) {
                    projectIds.add(t.getProjectId());
                }
            }
        }
        Map<Long, OdmProject> projectMap = new HashMap<>();
        if (!projectIds.isEmpty()) {
            for (OdmProject p : projectMapper.selectByIds(projectIds)) {
                projectMap.put(p.getProjectId(), p);
            }
        }
        Set<Long> referenced = findReferencedProductIds(productIds);
        Map<Long, List<OdmSalesProductLineVo>> lineMap = new HashMap<>();
        Map<Long, List<OdmSalesProductTierVo>> tierMap = new HashMap<>();
        if (withChildren && !productIds.isEmpty()) {
            List<OdmSalesProductLineVo> lines = lineMapper.selectVoList(Wrappers.<OdmSalesProductLine>lambdaQuery()
                .in(OdmSalesProductLine::getProductId, productIds)
                .orderByAsc(OdmSalesProductLine::getLineNo)
                .orderByAsc(OdmSalesProductLine::getLineId));
            for (OdmSalesProductLineVo line : lines) {
                lineMap.computeIfAbsent(line.getProductId(), k -> new ArrayList<>()).add(line);
            }
            List<OdmSalesProductTierVo> tiers = tierMapper.selectVoList(Wrappers.<OdmSalesProductTier>lambdaQuery()
                .in(OdmSalesProductTier::getProductId, productIds)
                .orderByAsc(OdmSalesProductTier::getQtyFrom)
                .orderByAsc(OdmSalesProductTier::getTierId));
            for (OdmSalesProductTierVo tier : tiers) {
                tierMap.computeIfAbsent(tier.getProductId(), k -> new ArrayList<>()).add(tier);
            }
        }
        for (OdmSalesProductVo v : list) {
            if (v == null) {
                continue;
            }
            OdmTask task = taskMap.get(v.getTaskId());
            if (task != null) {
                if (StringUtils.isBlank(v.getTaskCode())) {
                    v.setTaskCode(task.getTaskCode());
                }
                if (StringUtils.isBlank(v.getTaskName())) {
                    v.setTaskName(task.getTaskName());
                }
                if (v.getProjectId() == null) {
                    v.setProjectId(task.getProjectId());
                }
            }
            OdmProject project = v.getProjectId() == null ? null : projectMap.get(v.getProjectId());
            if (project != null) {
                v.setProjectCode(project.getProjectCode());
                v.setProjectName(project.getProjectName());
            }
            v.setReferenced(referenced.contains(v.getProductId()));
            if (withChildren) {
                v.setLines(lineMap.getOrDefault(v.getProductId(), List.of()));
                v.setTiers(tierMap.getOrDefault(v.getProductId(), List.of()));
            }
        }
    }

    private Set<Long> findReferencedProductIds(Collection<Long> productIds) {
        Set<Long> referenced = new HashSet<>();
        if (productIds == null || productIds.isEmpty()) {
            return referenced;
        }
        for (OdmOrderDemandLine line : orderLineMapper.selectList(Wrappers.<OdmOrderDemandLine>lambdaQuery()
            .in(OdmOrderDemandLine::getProductId, productIds)
            .select(OdmOrderDemandLine::getProductId))) {
            if (line.getProductId() != null) {
                referenced.add(line.getProductId());
            }
        }
        for (OdmTaskFollow follow : followMapper.selectList(Wrappers.<OdmTaskFollow>lambdaQuery()
            .in(OdmTaskFollow::getSalesProductId, productIds)
            .select(OdmTaskFollow::getSalesProductId))) {
            if (follow.getSalesProductId() != null) {
                referenced.add(follow.getSalesProductId());
            }
        }
        return referenced;
    }

    private boolean isReferenced(Long productId) {
        return productId != null && findReferencedProductIds(List.of(productId)).contains(productId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean insertByBo(OdmSalesProductBo bo) {
        OdmTask task = lockTask(bo.getTaskId());
        if (findEffective(task.getTaskId()) != null) {
            throw new ServiceException("该任务已有有效版本，请复制或先刷新");
        }
        OdmSalesProduct add = MapstructUtils.convert(bo, OdmSalesProduct.class);
        add.setProjectId(task.getProjectId());
        add.setVersionNo(1);
        add.setIsEffective("1");
        add.setSourceProductId(null);
        add.setProductCode(nextProductCode());
        if (StringUtils.isBlank(add.getCurrency())) {
            add.setCurrency(defaultCurrency(task));
        }
        add.setComposePrice(validateAndApplyChildren(add, bo.getLines(), bo.getTiers(), false));
        try {
            boolean flag = productMapper.insert(add) > 0;
            if (!flag) {
                return false;
            }
            persistChildren(add.getProductId(), bo.getLines(), bo.getTiers());
            bo.setProductId(add.getProductId());
            bo.setProductCode(add.getProductCode());
            bo.setComposePrice(add.getComposePrice());
            return true;
        } catch (DuplicateKeyException ex) {
            throw new ServiceException("该任务已有有效版本，请刷新");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean updateByBo(OdmSalesProductBo bo) {
        OdmSalesProduct db = requireProduct(bo.getProductId());
        if (isReferenced(db.getProductId())) {
            throw new ServiceException("该商品版本已被报价跟进或订单需求引用，只能复制为新版本");
        }
        OdmTask task = lockTask(db.getTaskId());
        db.setProductName(bo.getProductName());
        db.setMoq(bo.getMoq());
        db.setSalesUnit(bo.getSalesUnit());
        db.setRemark(bo.getRemark());
        if (StringUtils.isNotBlank(bo.getCurrency())) {
            db.setCurrency(bo.getCurrency());
        } else if (StringUtils.isBlank(db.getCurrency())) {
            db.setCurrency(defaultCurrency(task));
        }
        db.setProjectId(task.getProjectId());
        db.setComposePrice(validateAndApplyChildren(db, bo.getLines(), bo.getTiers(), false));
        boolean flag = productMapper.updateById(db) > 0;
        if (flag) {
            replaceChildren(db.getProductId(), bo.getLines(), bo.getTiers());
        }
        return flag;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OdmSalesProductVo copy(Long productId) {
        OdmSalesProduct source = requireProduct(productId);
        OdmTask task = lockTask(source.getTaskId());
        // 生成列唯一索引不允许同时存在两个有效版本：必须先把当前有效版本设为无效，再插入新有效版本。失败则整单回滚。
        OdmSalesProduct currentEffective = findEffective(task.getTaskId());
        if (currentEffective != null) {
            currentEffective.setIsEffective("0");
            productMapper.updateById(currentEffective);
        }
        OdmSalesProduct target = new OdmSalesProduct();
        target.setProductCode(source.getProductCode());
        target.setProductName(source.getProductName());
        target.setTaskId(source.getTaskId());
        target.setProjectId(task.getProjectId());
        target.setVersionNo((source.getVersionNo() == null ? 1 : source.getVersionNo()) + 1);
        if (currentEffective != null && !currentEffective.getProductId().equals(source.getProductId())) {
            Integer curVer = currentEffective.getVersionNo() == null ? 1 : currentEffective.getVersionNo();
            if (target.getVersionNo() <= curVer) {
                target.setVersionNo(curVer + 1);
            }
        }
        target.setIsEffective("1");
        target.setMoq(source.getMoq());
        target.setSalesUnit(source.getSalesUnit());
        target.setCurrency(source.getCurrency());
        target.setSourceProductId(source.getProductId());
        target.setRemark(source.getRemark());
        List<OdmSalesProductLineBo> lines = lineMapper.selectList(Wrappers.<OdmSalesProductLine>lambdaQuery()
                .eq(OdmSalesProductLine::getProductId, source.getProductId())
                .orderByAsc(OdmSalesProductLine::getLineNo))
            .stream().map(this::toLineBo).collect(Collectors.toList());
        List<OdmSalesProductTierBo> tiers = tierMapper.selectList(Wrappers.<OdmSalesProductTier>lambdaQuery()
                .eq(OdmSalesProductTier::getProductId, source.getProductId())
                .orderByAsc(OdmSalesProductTier::getQtyFrom))
            .stream().map(this::toTierBo).collect(Collectors.toList());
        target.setComposePrice(validateAndApplyChildren(target, lines, tiers, false));
        try {
            if (productMapper.insert(target) <= 0) {
                throw new ServiceException("复制销售商品失败");
            }
            persistChildren(target.getProductId(), lines, tiers);
        } catch (DuplicateKeyException ex) {
            throw new ServiceException("该任务已有有效版本，请刷新");
        }
        return queryById(target.getProductId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid) {
        if (ids == null || ids.isEmpty()) {
            return false;
        }
        for (Long id : ids) {
            OdmSalesProduct db = requireProduct(id);
            if ("1".equals(db.getIsEffective())) {
                throw new ServiceException("不能删除任务当前有效的销售商品版本");
            }
            if (Boolean.TRUE.equals(isValid) && isReferenced(id)) {
                throw new ServiceException("该商品版本已被引用，不能删除");
            }
        }
        return productMapper.deleteByIds(ids) > 0;
    }

    private BigDecimal validateAndApplyChildren(OdmSalesProduct header, List<OdmSalesProductLineBo> lines,
                                                List<OdmSalesProductTierBo> tiers, boolean persist) {
        if (StringUtils.isBlank(header.getSalesUnit())) {
            throw new ServiceException("销售单位不能为空");
        }
        if (StringUtils.isBlank(header.getProductName())) {
            throw new ServiceException("商品名称不能为空");
        }
        OdmSalesPriceRules.validateMoq(header.getMoq());
        if (lines == null || lines.isEmpty()) {
            throw new ServiceException("至少需要一行商品构成");
        }
        if (tiers == null || tiers.isEmpty()) {
            throw new ServiceException("至少需要一档阶梯价格");
        }
        List<BigDecimal> amounts = new ArrayList<>();
        int lineNo = 1;
        for (OdmSalesProductLineBo line : lines) {
            if (line == null) {
                continue;
            }
            if (StringUtils.isBlank(line.getItemName())) {
                throw new ServiceException("构成项名称不能为空");
            }
            if (StringUtils.isBlank(line.getUnit())) {
                throw new ServiceException("构成计量单位不能为空");
            }
            line.setLineNo(lineNo++);
            line.setLineAmount(OdmSalesPriceRules.lineAmount(line.getQuantity(), line.getUnitPrice()));
            amounts.add(line.getLineAmount());
        }
        if (amounts.isEmpty()) {
            throw new ServiceException("至少需要一行商品构成");
        }
        List<Tier> ruleTiers = new ArrayList<>();
        for (OdmSalesProductTierBo tier : tiers) {
            if (tier == null) {
                continue;
            }
            ruleTiers.add(new Tier(tier.getQtyFrom(), tier.getQtyTo(), tier.getUnitPrice()));
        }
        OdmSalesPriceRules.validateTiers(header.getMoq(), ruleTiers);
        BigDecimal compose = OdmSalesPriceRules.composePrice(amounts);
        if (persist && header.getProductId() != null) {
            persistChildren(header.getProductId(), lines, tiers);
        }
        return compose;
    }

    private void replaceChildren(Long productId, List<OdmSalesProductLineBo> lines, List<OdmSalesProductTierBo> tiers) {
        lineMapper.delete(Wrappers.<OdmSalesProductLine>lambdaQuery().eq(OdmSalesProductLine::getProductId, productId));
        tierMapper.delete(Wrappers.<OdmSalesProductTier>lambdaQuery().eq(OdmSalesProductTier::getProductId, productId));
        persistChildren(productId, lines, tiers);
    }

    private void persistChildren(Long productId, List<OdmSalesProductLineBo> lines, List<OdmSalesProductTierBo> tiers) {
        if (lines != null) {
            for (OdmSalesProductLineBo lineBo : lines) {
                if (lineBo == null) {
                    continue;
                }
                OdmSalesProductLine line = MapstructUtils.convert(lineBo, OdmSalesProductLine.class);
                line.setLineId(null);
                line.setProductId(productId);
                lineMapper.insert(line);
            }
        }
        if (tiers != null) {
            for (OdmSalesProductTierBo tierBo : tiers) {
                if (tierBo == null) {
                    continue;
                }
                OdmSalesProductTier tier = MapstructUtils.convert(tierBo, OdmSalesProductTier.class);
                tier.setTierId(null);
                tier.setProductId(productId);
                tierMapper.insert(tier);
            }
        }
    }

    private OdmSalesProductLineBo toLineBo(OdmSalesProductLine line) {
        OdmSalesProductLineBo bo = new OdmSalesProductLineBo();
        bo.setItemName(line.getItemName());
        bo.setBaseItemId(line.getBaseItemId());
        bo.setQuantity(line.getQuantity());
        bo.setUnit(line.getUnit());
        bo.setUnitPrice(line.getUnitPrice());
        bo.setLineAmount(line.getLineAmount());
        bo.setLineNo(line.getLineNo());
        bo.setRemark(line.getRemark());
        return bo;
    }

    private OdmSalesProductTierBo toTierBo(OdmSalesProductTier tier) {
        OdmSalesProductTierBo bo = new OdmSalesProductTierBo();
        bo.setQtyFrom(tier.getQtyFrom());
        bo.setQtyTo(tier.getQtyTo());
        bo.setUnitPrice(tier.getUnitPrice());
        bo.setRemark(tier.getRemark());
        return bo;
    }

    private OdmTask lockTask(Long taskId) {
        if (taskId == null) {
            throw new ServiceException("所属线索任务不能为空");
        }
        OdmTask task = taskMapper.selectOne(Wrappers.<OdmTask>lambdaQuery()
            .eq(OdmTask::getTaskId, taskId)
            .last("FOR UPDATE"));
        if (task == null) {
            throw new ServiceException("所属线索任务不存在");
        }
        return task;
    }

    private OdmSalesProduct findEffective(Long taskId) {
        return productMapper.selectOne(Wrappers.<OdmSalesProduct>lambdaQuery()
            .eq(OdmSalesProduct::getTaskId, taskId)
            .eq(OdmSalesProduct::getIsEffective, "1")
            .last("LIMIT 1"));
    }

    private OdmSalesProduct requireProduct(Long productId) {
        OdmSalesProduct db = productMapper.selectById(productId);
        if (db == null) {
            throw new ServiceException("销售商品不存在");
        }
        return db;
    }

    private String defaultCurrency(OdmTask task) {
        if (task != null && StringUtils.isNotBlank(task.getCurrency())) {
            return task.getCurrency();
        }
        if (task != null && task.getProjectId() != null) {
            OdmProject project = projectMapper.selectById(task.getProjectId());
            if (project != null && StringUtils.isNotBlank(project.getCurrency())) {
                return project.getCurrency();
            }
        }
        return "USD";
    }

    private String nextProductCode() {
        return "SP" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS"))
            + String.format("%02d", ThreadLocalRandom.current().nextInt(100));
    }
}
