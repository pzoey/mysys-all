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
import org.dromara.odm.domain.OdmOrderDemand;
import org.dromara.odm.domain.OdmOrderDemandLine;
import org.dromara.odm.domain.OdmProject;
import org.dromara.odm.domain.OdmSalesProduct;
import org.dromara.odm.domain.OdmSalesProductTier;
import org.dromara.odm.domain.OdmTask;
import org.dromara.odm.domain.OdmTaskFollow;
import org.dromara.odm.domain.bo.OdmOrderDemandBo;
import org.dromara.odm.domain.bo.OdmOrderDemandLineBo;
import org.dromara.odm.domain.vo.OdmOrderDemandLineVo;
import org.dromara.odm.domain.vo.OdmOrderDemandVo;
import org.dromara.odm.mapper.OdmOrderDemandLineMapper;
import org.dromara.odm.mapper.OdmOrderDemandMapper;
import org.dromara.odm.mapper.OdmProjectMapper;
import org.dromara.odm.mapper.OdmSalesProductMapper;
import org.dromara.odm.mapper.OdmSalesProductTierMapper;
import org.dromara.odm.mapper.OdmTaskFollowMapper;
import org.dromara.odm.mapper.OdmTaskMapper;
import org.dromara.odm.service.IOdmOrderDemandService;
import org.dromara.odm.util.OdmSalesPriceRules;
import org.dromara.odm.util.OdmSalesPriceRules.Tier;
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

@RequiredArgsConstructor
@Service
public class OdmOrderDemandServiceImpl implements IOdmOrderDemandService {
    private final OdmOrderDemandMapper demandMapper;
    private final OdmOrderDemandLineMapper lineMapper;
    private final OdmTaskMapper taskMapper;
    private final OdmProjectMapper projectMapper;
    private final OdmSalesProductMapper productMapper;
    private final OdmSalesProductTierMapper tierMapper;
    private final OdmTaskFollowMapper followMapper;

    @Override
    public OdmOrderDemandVo queryById(Long id) {
        OdmOrderDemandVo vo = demandMapper.selectVoById(id);
        if (vo == null) {
            return null;
        }
        fillRefs(List.of(vo), true);
        return vo;
    }

    @Override
    public PageResult<OdmOrderDemandVo> queryPageList(OdmOrderDemandBo bo, PageQuery pageQuery) {
        Page<OdmOrderDemandVo> result = demandMapper.selectVoPage(pageQuery.build(), buildQueryWrapper(bo));
        fillRefs(result.getRecords(), false);
        return PageResult.build(result.getRecords(), result.getTotal());
    }

    @Override
    public List<OdmOrderDemandVo> queryList(OdmOrderDemandBo bo) {
        List<OdmOrderDemandVo> list = demandMapper.selectVoList(buildQueryWrapper(bo));
        fillRefs(list, false);
        return list;
    }

    @Override
    public List<OdmOrderDemandVo> listByTask(Long taskId) {
        if (taskId == null) {
            return List.of();
        }
        List<OdmOrderDemandVo> list = demandMapper.selectVoList(Wrappers.<OdmOrderDemand>lambdaQuery()
            .eq(OdmOrderDemand::getTaskId, taskId)
            .orderByDesc(OdmOrderDemand::getDemandId));
        fillRefs(list, true);
        return list;
    }

    private LambdaQueryWrapper<OdmOrderDemand> buildQueryWrapper(OdmOrderDemandBo bo) {
        return Wrappers.<OdmOrderDemand>lambdaQuery()
            .eq(bo.getTaskId() != null, OdmOrderDemand::getTaskId, bo.getTaskId())
            .eq(bo.getProjectId() != null, OdmOrderDemand::getProjectId, bo.getProjectId())
            .like(StringUtils.isNotBlank(bo.getDemandCode()), OdmOrderDemand::getDemandCode, bo.getDemandCode())
            .like(StringUtils.isNotBlank(bo.getPoNum()), OdmOrderDemand::getPoNum, bo.getPoNum())
            .orderByDesc(OdmOrderDemand::getDemandId);
    }

    private void fillRefs(List<OdmOrderDemandVo> list, boolean withLines) {
        if (list == null || list.isEmpty()) {
            return;
        }
        Set<Long> taskIds = new HashSet<>();
        Set<Long> projectIds = new HashSet<>();
        Set<Long> demandIds = new HashSet<>();
        for (OdmOrderDemandVo v : list) {
            if (v == null) {
                continue;
            }
            if (v.getTaskId() != null) {
                taskIds.add(v.getTaskId());
            }
            if (v.getProjectId() != null) {
                projectIds.add(v.getProjectId());
            }
            if (v.getDemandId() != null) {
                demandIds.add(v.getDemandId());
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
        Set<Long> referenced = findReferencedDemandIds(demandIds);
        Map<Long, List<OdmOrderDemandLineVo>> lineMap = new HashMap<>();
        if (withLines && !demandIds.isEmpty()) {
            List<OdmOrderDemandLineVo> lines = lineMapper.selectVoList(Wrappers.<OdmOrderDemandLine>lambdaQuery()
                .in(OdmOrderDemandLine::getDemandId, demandIds)
                .orderByAsc(OdmOrderDemandLine::getLineNo)
                .orderByAsc(OdmOrderDemandLine::getLineId));
            Set<Long> productIds = new HashSet<>();
            for (OdmOrderDemandLineVo line : lines) {
                lineMap.computeIfAbsent(line.getDemandId(), k -> new ArrayList<>()).add(line);
                if (line.getProductId() != null) {
                    productIds.add(line.getProductId());
                }
            }
            if (!productIds.isEmpty()) {
                Map<Long, OdmSalesProduct> productMap = new HashMap<>();
                for (OdmSalesProduct p : productMapper.selectByIds(productIds)) {
                    productMap.put(p.getProductId(), p);
                }
                for (OdmOrderDemandLineVo line : lines) {
                    OdmSalesProduct p = productMap.get(line.getProductId());
                    if (p != null) {
                        line.setProductCode(p.getProductCode());
                        line.setProductName(p.getProductName());
                    }
                }
            }
        }
        for (OdmOrderDemandVo v : list) {
            if (v == null) {
                continue;
            }
            OdmTask task = taskMap.get(v.getTaskId());
            if (task != null) {
                v.setTaskCode(task.getTaskCode());
                v.setTaskName(task.getTaskName());
                if (v.getProjectId() == null) {
                    v.setProjectId(task.getProjectId());
                }
            }
            OdmProject project = v.getProjectId() == null ? null : projectMap.get(v.getProjectId());
            if (project != null) {
                v.setProjectCode(project.getProjectCode());
                v.setProjectName(project.getProjectName());
            }
            v.setReferenced(referenced.contains(v.getDemandId()));
            if (withLines) {
                v.setLines(lineMap.getOrDefault(v.getDemandId(), List.of()));
            }
        }
    }

    private Set<Long> findReferencedDemandIds(Collection<Long> demandIds) {
        Set<Long> referenced = new HashSet<>();
        if (demandIds == null || demandIds.isEmpty()) {
            return referenced;
        }
        for (OdmTaskFollow follow : followMapper.selectList(Wrappers.<OdmTaskFollow>lambdaQuery()
            .in(OdmTaskFollow::getOrderDemandId, demandIds)
            .select(OdmTaskFollow::getOrderDemandId))) {
            if (follow.getOrderDemandId() != null) {
                referenced.add(follow.getOrderDemandId());
            }
        }
        return referenced;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean insertByBo(OdmOrderDemandBo bo) {
        OdmTask task = requireTask(bo.getTaskId());
        OdmOrderDemand add = MapstructUtils.convert(bo, OdmOrderDemand.class);
        add.setProjectId(task.getProjectId());
        add.setDemandCode(nextDemandCode());
        PriceResult result = priceLines(task, null, bo.getLines());
        add.setCurrency(result.currency);
        add.setTotalQty(result.totalQty);
        add.setTotalAmount(result.totalAmount);
        boolean flag = demandMapper.insert(add) > 0;
        if (!flag) {
            return false;
        }
        persistLines(add.getDemandId(), result.lines);
        bo.setDemandId(add.getDemandId());
        bo.setDemandCode(add.getDemandCode());
        bo.setTotalQty(add.getTotalQty());
        bo.setTotalAmount(add.getTotalAmount());
        bo.setCurrency(add.getCurrency());
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean updateByBo(OdmOrderDemandBo bo) {
        OdmOrderDemand db = demandMapper.selectById(bo.getDemandId());
        if (db == null) {
            throw new ServiceException("订单需求不存在");
        }
        OdmTask task = requireTask(db.getTaskId());
        Map<Long, OdmOrderDemandLine> existing = new HashMap<>();
        for (OdmOrderDemandLine line : lineMapper.selectList(Wrappers.<OdmOrderDemandLine>lambdaQuery()
            .eq(OdmOrderDemandLine::getDemandId, db.getDemandId()))) {
            existing.put(line.getLineId(), line);
        }
        PriceResult result = priceLines(task, existing, bo.getLines());
        db.setPoNum(bo.getPoNum());
        db.setOrderDate(bo.getOrderDate());
        db.setRequestDeliveryDate(bo.getRequestDeliveryDate());
        db.setRemark(bo.getRemark());
        db.setProjectId(task.getProjectId());
        db.setCurrency(result.currency);
        db.setTotalQty(result.totalQty);
        db.setTotalAmount(result.totalAmount);
        boolean flag = demandMapper.updateById(db) > 0;
        if (flag) {
            lineMapper.delete(Wrappers.<OdmOrderDemandLine>lambdaQuery().eq(OdmOrderDemandLine::getDemandId, db.getDemandId()));
            persistLines(db.getDemandId(), result.lines);
        }
        return flag;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid) {
        if (ids == null || ids.isEmpty()) {
            return false;
        }
        if (Boolean.TRUE.equals(isValid)) {
            Set<Long> referenced = findReferencedDemandIds(ids);
            if (!referenced.isEmpty()) {
                throw new ServiceException("订单需求已被跟进引用，不能删除");
            }
        }
        lineMapper.delete(Wrappers.<OdmOrderDemandLine>lambdaQuery().in(OdmOrderDemandLine::getDemandId, ids));
        return demandMapper.deleteByIds(ids) > 0;
    }

    private PriceResult priceLines(OdmTask task, Map<Long, OdmOrderDemandLine> existing,
                                   List<OdmOrderDemandLineBo> input) {
        if (input == null || input.isEmpty()) {
            throw new ServiceException("至少需要一行订单明细");
        }
        OdmSalesProduct effective = findEffective(task.getTaskId());
        PriceResult result = new PriceResult();
        int lineNo = 1;
        List<OdmOrderDemandLineBo> incoming = input.stream().filter(l -> l != null).toList();
        // 单行编辑若未回传 lineId，仍按原行钉住的版本重算，避免误切到新有效版本。
        if (existing != null && existing.size() == 1 && incoming.size() == 1 && incoming.get(0).getLineId() == null) {
            incoming.get(0).setLineId(existing.keySet().iterator().next());
        }
        for (OdmOrderDemandLineBo bo : incoming) {
            OdmSalesProduct product;
            OdmOrderDemandLine old = bo.getLineId() != null && existing != null ? existing.get(bo.getLineId()) : null;
            if (old != null) {
                // 已存在行钉住原商品版本，不允许改产品或版本号，只按原版本重算数量。
                product = productMapper.selectById(old.getProductId());
                if (product == null) {
                    throw new ServiceException("订单行所引销售商品版本不存在");
                }
                bo.setProductId(old.getProductId());
                bo.setProductVersionNo(old.getProductVersionNo());
            } else {
                if (effective == null) {
                    throw new ServiceException("该任务没有有效的销售商品，无法下单");
                }
                if (bo.getProductId() != null && !bo.getProductId().equals(effective.getProductId())) {
                    throw new ServiceException("新建订单行只能引用任务当前有效的销售商品版本");
                }
                product = effective;
                bo.setProductId(product.getProductId());
                bo.setProductVersionNo(product.getVersionNo());
            }
            if (!task.getTaskId().equals(product.getTaskId())) {
                throw new ServiceException("销售商品不属于当前线索任务");
            }
            if (StringUtils.isBlank(result.currency)) {
                result.currency = product.getCurrency();
            } else if (StringUtils.isNotBlank(product.getCurrency())
                && !result.currency.equals(product.getCurrency())) {
                throw new ServiceException("订单币种必须与所引商品版本币种相同");
            }
            List<OdmSalesProductTier> dbTiers = tierMapper.selectList(Wrappers.<OdmSalesProductTier>lambdaQuery()
                .eq(OdmSalesProductTier::getProductId, product.getProductId())
                .orderByAsc(OdmSalesProductTier::getQtyFrom));
            List<Tier> tiers = new ArrayList<>();
            for (OdmSalesProductTier t : dbTiers) {
                tiers.add(new Tier(t.getQtyFrom(), t.getQtyTo(), t.getUnitPrice()));
            }
            Tier hit = OdmSalesPriceRules.match(bo.getOrderQty(), product.getMoq(), tiers);
            bo.setUnit(product.getSalesUnit());
            bo.setProductVersionNo(product.getVersionNo());
            bo.setTierQtyFrom(hit.qtyFrom);
            bo.setTierQtyTo(hit.qtyTo);
            bo.setTierUnitPrice(hit.unitPrice);
            bo.setLineAmount(OdmSalesPriceRules.orderLineAmount(bo.getOrderQty(), hit.unitPrice));
            bo.setLineNo(lineNo++);
            result.totalQty = result.totalQty.add(bo.getOrderQty());
            result.totalAmount = result.totalAmount.add(bo.getLineAmount());
            result.lines.add(bo);
        }
        if (result.lines.isEmpty()) {
            throw new ServiceException("至少需要一行订单明细");
        }
        result.totalQty = result.totalQty.setScale(OdmSalesPriceRules.AMOUNT_SCALE, OdmSalesPriceRules.ROUNDING);
        result.totalAmount = result.totalAmount.setScale(OdmSalesPriceRules.AMOUNT_SCALE, OdmSalesPriceRules.ROUNDING);
        if (StringUtils.isBlank(result.currency)) {
            result.currency = StringUtils.blankToDefault(task.getCurrency(), "USD");
        }
        return result;
    }

    private void persistLines(Long demandId, List<OdmOrderDemandLineBo> lines) {
        for (OdmOrderDemandLineBo bo : lines) {
            OdmOrderDemandLine line = MapstructUtils.convert(bo, OdmOrderDemandLine.class);
            line.setLineId(null);
            line.setDemandId(demandId);
            lineMapper.insert(line);
        }
    }

    private OdmSalesProduct findEffective(Long taskId) {
        return productMapper.selectOne(Wrappers.<OdmSalesProduct>lambdaQuery()
            .eq(OdmSalesProduct::getTaskId, taskId)
            .eq(OdmSalesProduct::getIsEffective, "1")
            .last("LIMIT 1"));
    }

    private OdmTask requireTask(Long taskId) {
        if (taskId == null) {
            throw new ServiceException("所属线索任务不能为空");
        }
        OdmTask task = taskMapper.selectById(taskId);
        if (task == null) {
            throw new ServiceException("所属线索任务不存在");
        }
        return task;
    }

    private String nextDemandCode() {
        return "OD" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS"))
            + String.format("%02d", ThreadLocalRandom.current().nextInt(100));
    }

    private static final class PriceResult {
        private String currency;
        private BigDecimal totalQty = BigDecimal.ZERO;
        private BigDecimal totalAmount = BigDecimal.ZERO;
        private final List<OdmOrderDemandLineBo> lines = new ArrayList<>();
    }
}
