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
import org.dromara.odm.domain.OdmBrand;
import org.dromara.odm.domain.OdmCountry;
import org.dromara.odm.domain.OdmCustomer;
import org.dromara.odm.domain.OdmProject;
import org.dromara.odm.domain.OdmTask;
import org.dromara.odm.domain.OdmTaskFollow;
import org.dromara.odm.domain.bo.OdmProjectBo;
import org.dromara.odm.domain.vo.OdmProjectVo;
import org.dromara.odm.mapper.OdmBrandMapper;
import org.dromara.odm.mapper.OdmCountryMapper;
import org.dromara.odm.mapper.OdmCustomerMapper;
import org.dromara.odm.mapper.OdmProjectMapper;
import org.dromara.odm.mapper.OdmTaskFollowMapper;
import org.dromara.odm.mapper.OdmTaskMapper;
import org.dromara.odm.service.IOdmProjectService;
import org.dromara.odm.util.OdmOverdueUtils;
import org.springframework.stereotype.Service;
import org.dromara.system.api.UserService;
import org.dromara.system.api.domain.UserDTO;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Set;

@RequiredArgsConstructor
@Service
public class OdmProjectServiceImpl implements IOdmProjectService {
    private final OdmProjectMapper baseMapper;
    private final OdmCustomerMapper customerMapper;
    private final OdmBrandMapper brandMapper;
    private final OdmCountryMapper countryMapper;
    private final OdmTaskMapper taskMapper;
    private final OdmTaskFollowMapper followMapper;
    private final UserService userService;

    private static final BigDecimal[] STAGE_PCT = {
        null,
        bd(10), bd(25), bd(40), bd(55), bd(70), bd(85), bd(100)
    };

    private static BigDecimal bd(int v) {
        return BigDecimal.valueOf(v);
    }

    @Override
    public OdmProjectVo queryById(Long id) {
        OdmProjectVo vo = baseMapper.selectVoById(id);
        if (vo != null) {
            fillSummary(vo);
        }
        return vo;
    }

    private static final Set<String> MANAGE_STATUS_VALUES = Set.of("1", "2", "3", "4", "5");

    @Override
    public PageResult<OdmProjectVo> queryPageList(OdmProjectBo bo, PageQuery pageQuery) {
        LambdaQueryWrapper<OdmProject> lqw = buildQueryWrapper(bo);
        applySort(lqw, pageQuery);
        Page<OdmProjectVo> result = baseMapper.selectVoPage(pageQuery.build(), lqw);
        return PageResult.build(result.getRecords(), result.getTotal());
    }

    @Override
    public List<OdmProjectVo> queryList(OdmProjectBo bo) {
        LambdaQueryWrapper<OdmProject> lqw = buildQueryWrapper(bo);
        lqw.orderByDesc(OdmProject::getProjectId);
        return baseMapper.selectVoList(lqw);
    }

    private LambdaQueryWrapper<OdmProject> buildQueryWrapper(OdmProjectBo bo) {
        LambdaQueryWrapper<OdmProject> lqw = Wrappers.lambdaQuery();
        applyText(lqw, bo.getProjectCodeMatch(), bo.getProjectCode(), OdmProject::getProjectCode);
        applyText(lqw, bo.getProjectNameMatch(), bo.getProjectName(), OdmProject::getProjectName);
        lqw.like(StringUtils.isNotBlank(bo.getCustomerName()), OdmProject::getCustomerName, bo.getCustomerName());
        lqw.eq(bo.getCustomerId() != null, OdmProject::getCustomerId, bo.getCustomerId());
        lqw.eq(bo.getBrandId() != null, OdmProject::getBrandId, bo.getBrandId());
        lqw.eq(bo.getSalesCountryId() != null, OdmProject::getSalesCountryId, bo.getSalesCountryId());
        lqw.eq(StringUtils.isNotBlank(bo.getProjectStage()), OdmProject::getProjectStage, bo.getProjectStage());
        applyManageStatus(lqw, bo);
        lqw.eq(StringUtils.isNotBlank(bo.getStatus()), OdmProject::getStatus, bo.getStatus());
        if (StringUtils.isNotBlank(bo.getKeyword())) {
            String keyword = bo.getKeyword().trim();
            lqw.and(w -> w.like(OdmProject::getProjectCode, keyword)
                .or().like(OdmProject::getProjectName, keyword)
                .or().like(OdmProject::getCustomerName, keyword));
        }
        return lqw;
    }

    private void applyManageStatus(LambdaQueryWrapper<OdmProject> lqw, OdmProjectBo bo) {
        if (StringUtils.isNotBlank(bo.getManageStatuses())) {
            List<String> values = splitCsv(bo.getManageStatuses());
            if (values.isEmpty()) {
                return;
            }
            if (!MANAGE_STATUS_VALUES.containsAll(values)) {
                throw new ServiceException("不支持的管理状态筛选");
            }
            lqw.in(OdmProject::getManageStatus, values);
            return;
        }
        lqw.eq(StringUtils.isNotBlank(bo.getManageStatus()), OdmProject::getManageStatus, bo.getManageStatus());
    }

    private void applySort(LambdaQueryWrapper<OdmProject> lqw, PageQuery pageQuery) {
        String column = pageQuery == null ? null : pageQuery.getOrderByColumn();
        String direction = pageQuery == null ? null : pageQuery.getIsAsc();
        if (pageQuery != null) {
            pageQuery.setOrderByColumn(null);
            pageQuery.setIsAsc(null);
        }
        if (StringUtils.isBlank(column)) {
            lqw.orderByDesc(OdmProject::getProjectId);
            return;
        }
        boolean asc = resolveAsc(direction);
        switch (column) {
            case "projectCode" -> lqw.orderBy(true, asc, OdmProject::getProjectCode);
            case "projectName" -> lqw.orderBy(true, asc, OdmProject::getProjectName);
            case "customerName" -> lqw.orderBy(true, asc, OdmProject::getCustomerName);
            case "manageStatus" -> lqw.orderBy(true, asc, OdmProject::getManageStatus);
            case "projectStage" -> lqw.orderBy(true, asc, OdmProject::getProjectStage);
            case "projectId" -> lqw.orderBy(true, asc, OdmProject::getProjectId);
            case "createTime" -> lqw.orderBy(true, asc, OdmProject::getCreateTime);
            default -> throw new ServiceException("不支持的排序字段");
        }
        if (!"projectId".equals(column)) {
            lqw.orderByDesc(OdmProject::getProjectId);
        }
    }

    @Override
    public Boolean insertByBo(OdmProjectBo bo) {
        validateRoles(bo);
        fillSnapshots(bo, true);
        // 禁止新写 sales_to_country
        bo.setSalesToCountry(null);
        OdmProject add = MapstructUtils.convert(bo, OdmProject.class);
        add.setSalesToCountry(null);
        validUnique(add, true);
        if (StringUtils.isBlank(add.getStatus())) add.setStatus("0");
        if (StringUtils.isBlank(add.getProjectStage())) add.setProjectStage("1");
        if (StringUtils.isBlank(add.getManageStatus())) add.setManageStatus("1");
        if (StringUtils.isBlank(add.getCurrency())) add.setCurrency("USD");
        if (add.getPauseDaysAccum() == null) add.setPauseDaysAccum(0);
        boolean flag = baseMapper.insert(add) > 0;
        if (flag) bo.setProjectId(add.getProjectId());
        return flag;
    }

    @Override
    public Boolean updateByBo(OdmProjectBo bo) {
        OdmProject db = baseMapper.selectById(bo.getProjectId());
        if (db == null) {
            throw new ServiceException("项目不存在");
        }
        long taskCnt = taskMapper.selectCount(Wrappers.<OdmTask>lambdaQuery()
            .eq(OdmTask::getProjectId, bo.getProjectId()));
        if (taskCnt > 0 && bo.getCustomerId() != null
            && db.getCustomerId() != null
            && !bo.getCustomerId().equals(db.getCustomerId())) {
            throw new ServiceException("项目已有下属线索任务，不允许修改客户");
        }
        if (taskCnt > 0 && bo.getCustomerId() == null && db.getCustomerId() != null
            && StringUtils.isNotBlank(bo.getCustomerName())
            && !bo.getCustomerName().equals(db.getCustomerName())) {
            // 无 ID 仅改名称且有下属任务：禁止改客户名（视为改客户）
            throw new ServiceException("项目已有下属线索任务，不允许修改客户");
        }
        if (bo.getArUserId() == null) bo.setArUserId(db.getArUserId());
        if (bo.getSrUserId() == null) bo.setSrUserId(db.getSrUserId());
        if (bo.getFrUserId() == null) bo.setFrUserId(db.getFrUserId());
        validateRoles(bo);
        fillSnapshots(bo, false);
        bo.setSalesToCountry(null);
        OdmProject update = MapstructUtils.convert(bo, OdmProject.class);
        // 保留库内历史 sales_to_country，不被 null 覆盖：用 UpdateWrapper 或先读后写
        update.setSalesToCountry(db.getSalesToCountry());
        validUnique(update, false);
        applyPauseSideEffect(db, update);
        return baseMapper.updateById(update) > 0;
    }

    /** 管理状态切入/退出暂停时维护 pause_at / pause_days_accum */
    private void applyPauseSideEffect(OdmProject db, OdmProject update) {
        String oldMs = db.getManageStatus();
        String newMs = update.getManageStatus();
        if (StringUtils.isBlank(newMs) || newMs.equals(oldMs)) {
            update.setPauseAt(db.getPauseAt());
            update.setPauseDaysAccum(db.getPauseDaysAccum() == null ? 0 : db.getPauseDaysAccum());
            return;
        }
        boolean wasPaused = "3".equals(oldMs);
        boolean nowPaused = "3".equals(newMs);
        int accum = db.getPauseDaysAccum() == null ? 0 : db.getPauseDaysAccum();
        if (!wasPaused && nowPaused) {
            update.setPauseAt(java.time.LocalDateTime.now());
            update.setPauseDaysAccum(accum);
        } else if (wasPaused && !nowPaused) {
            accum += OdmOverdueUtils.accumulatePauseDays(db.getPauseAt(), java.time.LocalDateTime.now());
            update.setPauseAt(null);
            update.setPauseDaysAccum(accum);
        } else {
            update.setPauseAt(db.getPauseAt());
            update.setPauseDaysAccum(accum);
        }
    }

    private void validateRoles(OdmProjectBo bo) {
        if (bo.getArUserId() == null || bo.getSrUserId() == null || bo.getFrUserId() == null) {
            throw new ServiceException("请选择项目AR、SR、FR");
        }
        if (bo.getArUserId().equals(bo.getSrUserId()) || bo.getArUserId().equals(bo.getFrUserId())) {
            throw new ServiceException("项目AR不能与SR或FR为同一人，发起人不能验收自己的执行结果");
        }
        List<Long> ids = java.util.stream.Stream.of(bo.getArUserId(), bo.getSrUserId(), bo.getFrUserId()).distinct().toList();
        List<UserDTO> users = userService.selectListByIds(ids);
        if (users == null || ids.stream().anyMatch(id -> users.stream().noneMatch(u -> id.equals(u.getUserId()) && "0".equals(u.getStatus())))) {
            throw new ServiceException("项目AR、SR、FR必须为有效且启用的用户");
        }
    }

    private void fillSnapshots(OdmProjectBo bo, boolean insert) {
        if (bo.getCustomerId() != null) {
            OdmCustomer c = customerMapper.selectById(bo.getCustomerId());
            if (c == null) throw new ServiceException("客户不存在");
            bo.setCustomerName(c.getCustomerName());
        }
        if (bo.getBrandId() != null) {
            OdmBrand b = brandMapper.selectById(bo.getBrandId());
            if (b == null) throw new ServiceException("品牌不存在");
            if (bo.getCustomerId() != null && !bo.getCustomerId().equals(b.getCustomerId())) {
                throw new ServiceException("品牌必须属于所选客户");
            }
            bo.setBrandName(b.getBrandName());
            if (bo.getCustomerId() == null) {
                bo.setCustomerId(b.getCustomerId());
                OdmCustomer c = customerMapper.selectById(b.getCustomerId());
                if (c != null) bo.setCustomerName(c.getCustomerName());
            }
        }
        if (bo.getSalesCountryId() != null) {
            OdmCountry country = countryMapper.selectById(bo.getSalesCountryId());
            if (country == null) throw new ServiceException("销售目的地国家不存在");
            bo.setSalesCountryName(country.getCountryName());
        }
    }

    private void fillSummary(OdmProjectVo vo) {
        Long pid = vo.getProjectId();
        List<OdmTask> tasks = taskMapper.selectList(Wrappers.<OdmTask>lambdaQuery().eq(OdmTask::getProjectId, pid));
        vo.setHasTasks(!tasks.isEmpty());
        vo.setTaskCount((long) tasks.size());
        long completed = tasks.stream().filter(t -> "4".equals(t.getManageStatus())).count();
        long inProgress = tasks.stream().filter(t -> "2".equals(t.getManageStatus())).count();
        vo.setCompletedTaskCount(completed);
        vo.setInProgressTaskCount(inProgress);

        long pendingAccept = followMapper.selectCount(Wrappers.<OdmTaskFollow>lambdaQuery()
            .eq(OdmTaskFollow::getProjectId, pid)
            .in(OdmTaskFollow::getExecStatus, "3", "4"));
        vo.setPendingAcceptFollowCount(pendingAccept);

        boolean projectPaused = "3".equals(vo.getManageStatus());
        long overdue = 0;
        BigDecimal sumPct = BigDecimal.ZERO;
        int pctDenom = 0;
        for (OdmTask t : tasks) {
            if ("5".equals(t.getManageStatus())) {
                continue;
            }
            OdmOverdueUtils.PauseView pv = OdmOverdueUtils.mergePause(
                projectPaused, vo.getPauseAt(), vo.getPauseDaysAccum(),
                "3".equals(t.getManageStatus()), t.getPauseAt(), t.getPauseDaysAccum());
            boolean skipOverdue = "4".equals(t.getManageStatus()) || "5".equals(t.getManageStatus()) || pv.paused();
            Integer od = OdmOverdueUtils.calcOverdueDays(
                t.getPlanEndDate(), t.getActualEndDate(),
                pv.paused(), pv.pauseAt(), pv.pauseDaysAccum(), skipOverdue);
            if (od != null && od > 0) {
                overdue++;
            }
            int stage = parseStage(t.getBusinessStage());
            if (stage >= 1 && stage <= 7) {
                sumPct = sumPct.add(STAGE_PCT[stage]);
                pctDenom++;
            }
        }
        vo.setOverdueTaskCount(overdue);
        if (pctDenom > 0) {
            vo.setStageProgressPct(sumPct.divide(BigDecimal.valueOf(pctDenom), 1, RoundingMode.HALF_UP));
        }
    }

    private int parseStage(String s) {
        try {
            return Integer.parseInt(s);
        } catch (Exception e) {
            return 0;
        }
    }

    private void validUnique(OdmProject e, boolean insert) {
        Long c = baseMapper.selectCount(Wrappers.<OdmProject>lambdaQuery()
            .eq(OdmProject::getProjectCode, e.getProjectCode())
            .ne(!insert && e.getProjectId() != null, OdmProject::getProjectId, e.getProjectId()));
        if (c != null && c > 0) {
            throw new ServiceException("项目编号已存在：" + e.getProjectCode());
        }
    }

    @Override
    public Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid) {
        return baseMapper.deleteByIds(ids) > 0;
    }

    private void applyText(LambdaQueryWrapper<OdmProject> lqw, String match, String value, SFunction<OdmProject, ?> column) {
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
