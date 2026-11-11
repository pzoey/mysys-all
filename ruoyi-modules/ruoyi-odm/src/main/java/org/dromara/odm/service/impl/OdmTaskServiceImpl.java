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
import org.dromara.odm.domain.OdmProject;
import org.dromara.odm.domain.OdmTask;
import org.dromara.odm.domain.bo.OdmTaskBo;
import org.dromara.odm.domain.vo.OdmTaskVo;
import org.dromara.odm.mapper.OdmProjectMapper;
import org.dromara.odm.mapper.OdmTaskMapper;
import org.dromara.odm.service.IOdmTaskService;
import org.dromara.odm.util.OdmOverdueUtils;
import org.dromara.common.satoken.utils.LoginHelper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@RequiredArgsConstructor
@Service
public class OdmTaskServiceImpl implements IOdmTaskService {
    private final OdmTaskMapper taskMapper;
    private final OdmProjectMapper projectMapper;

    private static final int[] STAGE_PCT = {0, 10, 25, 40, 55, 70, 85, 100};

    @Override
    public OdmTaskVo queryById(Long id) {
        OdmTaskVo vo = taskMapper.selectVoById(id);
        fillProjectAndOverdue(List.of(vo));
        return vo;
    }

    @Override
    public PageResult<OdmTaskVo> queryPageList(OdmTaskBo bo, PageQuery pageQuery) {
        Page<OdmTaskVo> result = taskMapper.selectVoPage(pageQuery.build(), buildQueryWrapper(bo));
        fillProjectAndOverdue(result.getRecords());
        return PageResult.build(result.getRecords(), result.getTotal());
    }

    @Override
    public List<OdmTaskVo> queryList(OdmTaskBo bo) {
        List<OdmTaskVo> list = taskMapper.selectVoList(buildQueryWrapper(bo));
        fillProjectAndOverdue(list);
        return list;
    }

    private void fillProjectAndOverdue(List<OdmTaskVo> list) {
        if (list == null || list.isEmpty()) return;
        Set<Long> ids = new HashSet<>();
        for (OdmTaskVo v : list) {
            if (v != null && v.getProjectId() != null) ids.add(v.getProjectId());
        }
        Map<Long, OdmProject> map = new HashMap<>();
        if (!ids.isEmpty()) {
            for (OdmProject p : projectMapper.selectByIds(ids)) {
                map.put(p.getProjectId(), p);
            }
        }
        for (OdmTaskVo v : list) {
            if (v == null) continue;
            OdmProject p = map.get(v.getProjectId());
            if (p != null) {
                if (StringUtils.isBlank(v.getProjectCode())) v.setProjectCode(p.getProjectCode());
                if (StringUtils.isBlank(v.getProjectName())) v.setProjectName(p.getProjectName());
            }
            boolean projectPaused = p != null && "3".equals(p.getManageStatus());
            OdmOverdueUtils.PauseView pv = OdmOverdueUtils.mergePause(
                projectPaused, p == null ? null : p.getPauseAt(), p == null ? null : p.getPauseDaysAccum(),
                "3".equals(v.getManageStatus()), v.getPauseAt(), v.getPauseDaysAccum());
            boolean terminal = "5".equals(v.getManageStatus());
            Integer od = OdmOverdueUtils.calcOverdueDays(
                v.getPlanEndDate(), v.getActualEndDate(),
                pv.paused(), pv.pauseAt(), pv.pauseDaysAccum(), terminal);
            v.setOverdueDays(od);
            v.setOverdueFrozen(pv.paused());
            int stage = 0;
            try { stage = Integer.parseInt(v.getBusinessStage()); } catch (Exception ignored) {}
            if (stage >= 1 && stage <= 7) {
                v.setStageProgressPct(BigDecimal.valueOf(STAGE_PCT[stage]));
            }
        }
    }

    private LambdaQueryWrapper<OdmTask> buildQueryWrapper(OdmTaskBo bo) {
        boolean pending = bo != null && Boolean.TRUE.equals(bo.getPendingPromote());
        LambdaQueryWrapper<OdmTask> lqw = Wrappers.<OdmTask>lambdaQuery()
            .eq(bo.getProjectId() != null, OdmTask::getProjectId, bo.getProjectId())
            .eq(bo.getCustomerId() != null, OdmTask::getCustomerId, bo.getCustomerId())
            .like(StringUtils.isNotBlank(bo.getTaskCode()), OdmTask::getTaskCode, bo.getTaskCode())
            .like(StringUtils.isNotBlank(bo.getTaskName()), OdmTask::getTaskName, bo.getTaskName())
            .eq(StringUtils.isNotBlank(bo.getTaskType()), OdmTask::getTaskType, bo.getTaskType())
            .eq(StringUtils.isNotBlank(bo.getBusinessStage()), OdmTask::getBusinessStage, bo.getBusinessStage())
            .eq(!pending && StringUtils.isNotBlank(bo.getManageStatus()), OdmTask::getManageStatus, bo.getManageStatus())
            .eq(StringUtils.isNotBlank(bo.getStatus()), OdmTask::getStatus, bo.getStatus());
        if (pending) {
            lqw.eq(OdmTask::getManageStatus, "2")
                .eq(OdmTask::getOwnerUserId, LoginHelper.getUserId())
                .apply("EXISTS (SELECT 1 FROM odm_project p WHERE p.del_flag = '0' AND p.project_id = odm_task.project_id AND p.manage_status NOT IN ('3', '5'))")
                .apply("NOT EXISTS (SELECT 1 FROM odm_task_follow f WHERE f.del_flag = '0' AND f.task_id = odm_task.task_id)");
        }
        return lqw.orderByDesc(OdmTask::getTaskId);
    }

    @Override
    public Boolean insertByBo(OdmTaskBo bo) {
        OdmProject project = projectMapper.selectById(bo.getProjectId());
        if (project == null) throw new ServiceException("所属项目不存在");
        if ("3".equals(project.getManageStatus()) || "5".equals(project.getManageStatus())) {
            throw new ServiceException("项目已暂停或已终止，不能新增线索任务");
        }
        if (project.getArUserId() == null || !project.getArUserId().equals(LoginHelper.getUserId())) {
            throw new ServiceException("请由项目AR发起线索任务，并先维护项目人员");
        }
        bo.setInitiatorUserId(LoginHelper.getUserId());
        bo.setAcceptUserId(LoginHelper.getUserId());
        bo.setOwnerUserId(null);
        // 继承项目客户/品牌快照
        bo.setCustomerId(project.getCustomerId());
        bo.setBrandId(project.getBrandId());
        bo.setCustomerName(project.getCustomerName());
        bo.setBrandName(project.getBrandName());
        bo.setProjectCode(project.getProjectCode());
        bo.setProjectName(project.getProjectName());
        OdmTask add = MapstructUtils.convert(bo, OdmTask.class);
        if (StringUtils.isBlank(add.getStatus())) add.setStatus("0");
        if (StringUtils.isBlank(add.getTaskType())) add.setTaskType("1");
        if (StringUtils.isBlank(add.getBusinessStage())) add.setBusinessStage("1");
        if (StringUtils.isBlank(add.getManageStatus())) add.setManageStatus("1");
        if (StringUtils.isBlank(add.getCurrency())) add.setCurrency("USD");
        if (StringUtils.isBlank(add.getCustDesignConfirm())) add.setCustDesignConfirm("2");
        if (StringUtils.isBlank(add.getCustSampleConfirm())) add.setCustSampleConfirm("2");
        if (StringUtils.isBlank(add.getCustPriceConfirm())) add.setCustPriceConfirm("2");
        if (StringUtils.isBlank(add.getCustDeliveryConfirm())) add.setCustDeliveryConfirm("2");
        if (add.getPauseDaysAccum() == null) add.setPauseDaysAccum(0);
        boolean flag = taskMapper.insert(add) > 0;
        if (flag) bo.setTaskId(add.getTaskId());
        return flag;
    }

    @Override
    public Boolean updateByBo(OdmTaskBo bo) {
        OdmTask db = taskMapper.selectById(bo.getTaskId());
        if (db == null) throw new ServiceException("线索任务不存在");
        OdmProject project = projectMapper.selectById(bo.getProjectId());
        if (project == null) throw new ServiceException("所属项目不存在");
        // 编辑时保留冗余快照不被空覆盖：若未传则沿用库值
        if (bo.getCustomerId() == null) bo.setCustomerId(db.getCustomerId());
        if (bo.getBrandId() == null) bo.setBrandId(db.getBrandId());
        if (StringUtils.isBlank(bo.getCustomerName())) bo.setCustomerName(db.getCustomerName());
        if (StringUtils.isBlank(bo.getBrandName())) bo.setBrandName(db.getBrandName());
        bo.setProjectCode(project.getProjectCode());
        bo.setProjectName(project.getProjectName());
        bo.setInitiatorUserId(db.getInitiatorUserId());
        bo.setAcceptUserId(db.getAcceptUserId());
        bo.setOwnerUserId(db.getOwnerUserId());
        OdmTask update = MapstructUtils.convert(bo, OdmTask.class);
        applyPauseSideEffect(db, update);
        return taskMapper.updateById(update) > 0;
    }

    private void applyPauseSideEffect(OdmTask db, OdmTask update) {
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

    @Override
    public Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid) {
        return taskMapper.deleteByIds(ids) > 0;
    }

    @Override
    public Boolean customerConfirm(Long taskId, String design, String sample, String price, String delivery) {
        OdmTask db = taskMapper.selectById(taskId);
        if (db == null) throw new ServiceException("线索任务不存在");
        OdmTask upd = new OdmTask();
        upd.setTaskId(taskId);
        if (design != null) upd.setCustDesignConfirm(design);
        if (sample != null) upd.setCustSampleConfirm(sample);
        if (price != null) upd.setCustPriceConfirm(price);
        if (delivery != null) upd.setCustDeliveryConfirm(delivery);
        return taskMapper.updateById(upd) > 0;
    }

    @Override
    public Boolean changeManageStatus(Long taskId, String manageStatus) {
        OdmTask db = taskMapper.selectById(taskId);
        if (db == null) throw new ServiceException("线索任务不存在");
        OdmTask upd = new OdmTask();
        upd.setTaskId(taskId);
        upd.setManageStatus(manageStatus);
        applyPauseSideEffect(db, upd);
        if ("4".equals(manageStatus) && db.getActualEndDate() == null) {
            upd.setActualEndDate(java.time.LocalDate.now());
        }
        // 暂停/终止禁止改阶段：仅改 manage
        return taskMapper.updateById(upd) > 0;
    }

    @Override
    public Boolean changeStage(Long taskId, String businessStage) {
        OdmTask db = taskMapper.selectById(taskId);
        if (db == null) throw new ServiceException("线索任务不存在");
        if ("3".equals(db.getManageStatus()) || "5".equals(db.getManageStatus())) {
            throw new ServiceException("已暂停或已终止不可改阶段");
        }
        OdmProject project = projectMapper.selectById(db.getProjectId());
        if (project != null && ("3".equals(project.getManageStatus()) || "5".equals(project.getManageStatus()))) {
            throw new ServiceException("所属项目已暂停或终止，不可改阶段");
        }
        OdmTask upd = new OdmTask();
        upd.setTaskId(taskId);
        upd.setBusinessStage(businessStage);
        return taskMapper.updateById(upd) > 0;
    }
}
