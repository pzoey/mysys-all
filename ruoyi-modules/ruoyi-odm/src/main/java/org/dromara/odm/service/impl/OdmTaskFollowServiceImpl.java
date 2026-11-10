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
import org.dromara.odm.domain.OdmTaskFollow;
import org.dromara.odm.domain.bo.OdmTaskFollowBo;
import org.dromara.odm.domain.vo.OdmTaskFollowVo;
import org.dromara.odm.mapper.OdmProjectMapper;
import org.dromara.odm.domain.OdmBizParty;
import org.dromara.odm.mapper.OdmBizPartyMapper;
import org.dromara.odm.mapper.OdmTaskFollowMapper;
import org.dromara.odm.mapper.OdmTaskMapper;
import org.dromara.odm.service.IOdmTaskFollowService;
import org.dromara.odm.util.OdmAudit;
import org.dromara.odm.util.OdmOverdueUtils;
import java.time.LocalDateTime;
import java.time.LocalDate;
import org.dromara.odm.util.OdmFollowMatrix;
import org.dromara.common.satoken.utils.LoginHelper;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@RequiredArgsConstructor
@Service
public class OdmTaskFollowServiceImpl implements IOdmTaskFollowService {
    private final OdmTaskFollowMapper followMapper;
    private final OdmBizPartyMapper partyMapper;
    private final OdmTaskMapper taskMapper;
    private final OdmProjectMapper projectMapper;

    @Override
    public OdmTaskFollowVo queryById(Long id) {
        OdmTaskFollowVo vo = followMapper.selectVoById(id);
        fillRefs(List.of(vo));
        return vo;
    }

    @Override
    public PageResult<OdmTaskFollowVo> queryPageList(OdmTaskFollowBo bo, PageQuery pageQuery) {
        Page<OdmTaskFollowVo> result = followMapper.selectVoPage(pageQuery.build(), buildQueryWrapper(bo));
        fillRefs(result.getRecords());
        return PageResult.build(result.getRecords(), result.getTotal());
    }

    @Override
    public List<OdmTaskFollowVo> queryList(OdmTaskFollowBo bo) {
        List<OdmTaskFollowVo> list = followMapper.selectVoList(buildQueryWrapper(bo));
        fillRefs(list);
        return list;
    }

    private void fillRefs(List<OdmTaskFollowVo> list) {
        if (list == null || list.isEmpty()) return;
        Set<Long> taskIds = new HashSet<>();
        Set<Long> projectIds = new HashSet<>();
        for (OdmTaskFollowVo v : list) {
            if (v == null) continue;
            if (v.getTaskId() != null) taskIds.add(v.getTaskId());
            if (v.getProjectId() != null) projectIds.add(v.getProjectId());
        }
        Map<Long, OdmTask> taskMap = new HashMap<>();
        if (!taskIds.isEmpty()) {
            for (OdmTask t : taskMapper.selectByIds(taskIds)) {
                taskMap.put(t.getTaskId(), t);
                if (t.getProjectId() != null) projectIds.add(t.getProjectId());
            }
        }
        Map<Long, OdmProject> projectMap = new HashMap<>();
        if (!projectIds.isEmpty()) {
            for (OdmProject p : projectMapper.selectByIds(projectIds)) {
                projectMap.put(p.getProjectId(), p);
            }
        }
        for (OdmTaskFollowVo v : list) {
            if (v == null) continue;
            OdmTask t = taskMap.get(v.getTaskId());
            if (t != null) {
                if (StringUtils.isBlank(v.getTaskName())) v.setTaskName(t.getTaskName());
                if (StringUtils.isBlank(v.getTaskCode())) v.setTaskCode(t.getTaskCode());
                if (v.getProjectId() == null) v.setProjectId(t.getProjectId());
            }
            OdmProject p = projectMap.get(v.getProjectId());
            if (p != null) {
                if (StringUtils.isBlank(v.getProjectCode())) v.setProjectCode(p.getProjectCode());
                v.setProjectName(p.getProjectName());
            }
            boolean projectPaused = p != null && "3".equals(p.getManageStatus());
            boolean taskPaused = t != null && "3".equals(t.getManageStatus());
            OdmOverdueUtils.PauseView pv = OdmOverdueUtils.mergePause(
                projectPaused, p == null ? null : p.getPauseAt(), p == null ? null : p.getPauseDaysAccum(),
                taskPaused, t == null ? null : t.getPauseAt(), t == null ? null : t.getPauseDaysAccum());
            // 跟进自身 pause 字段预留；当前以项目/任务暂停为准，避免双重扣减
            boolean terminal = "5".equals(v.getExecStatus()) || "6".equals(v.getExecStatus());
            Integer od = OdmOverdueUtils.calcOverdueDays(
                v.getPlanCompleteDate(), v.getCompleteDate(),
                pv.paused(), pv.pauseAt(), pv.pauseDaysAccum(), terminal);
            v.setOverdueDays(od);
            v.setOverdueFrozen(pv.paused());
        }
    }

    private LambdaQueryWrapper<OdmTaskFollow> buildQueryWrapper(OdmTaskFollowBo bo) {
        LambdaQueryWrapper<OdmTaskFollow> lqw = Wrappers.<OdmTaskFollow>lambdaQuery()
            .eq(bo.getTaskId() != null, OdmTaskFollow::getTaskId, bo.getTaskId())
            .eq(bo.getProjectId() != null, OdmTaskFollow::getProjectId, bo.getProjectId())
            .like(StringUtils.isNotBlank(bo.getFollowTitle()), OdmTaskFollow::getFollowTitle, bo.getFollowTitle())
            .eq(StringUtils.isNotBlank(bo.getFollowType()), OdmTaskFollow::getFollowType, bo.getFollowType())
            .eq(StringUtils.isNotBlank(bo.getExecStatus()), OdmTaskFollow::getExecStatus, bo.getExecStatus())
            .eq(StringUtils.isNotBlank(bo.getStatus()), OdmTaskFollow::getStatus, bo.getStatus());
        applyMineScope(lqw, bo);
        applyBusinessStage(lqw, bo);
        return lqw.orderByDesc(OdmTaskFollow::getFollowId);
    }

    private void applyMineScope(LambdaQueryWrapper<OdmTaskFollow> lqw, OdmTaskFollowBo bo) {
        if (bo == null || StringUtils.isBlank(bo.getMineScope())) {
            return;
        }
        Long userId = LoginHelper.getUserId();
        String scope = bo.getMineScope();
        if ("initiated".equals(scope)) {
            lqw.eq(OdmTaskFollow::getInitiatorUserId, userId)
                .notIn(OdmTaskFollow::getExecStatus, "5", "6");
        } else if ("received".equals(scope)) {
            lqw.eq(OdmTaskFollow::getMainUserId, userId)
                .notIn(OdmTaskFollow::getExecStatus, "5", "6");
        } else if ("collaborated".equals(scope)) {
            lqw.apply("EXISTS (SELECT 1 FROM odm_biz_party p WHERE p.del_flag = '0' AND p.biz_type = 'follow' AND p.role_type = 'collaborator' AND p.user_id = {0} AND p.biz_id = odm_task_follow.follow_id)", userId);
        }
    }

    private void applyBusinessStage(LambdaQueryWrapper<OdmTaskFollow> lqw, OdmTaskFollowBo bo) {
        if (bo == null || StringUtils.isBlank(bo.getBusinessStage())) {
            return;
        }
        lqw.apply("EXISTS (SELECT 1 FROM odm_task t WHERE t.del_flag = '0' AND t.task_id = odm_task_follow.task_id AND t.business_stage = {0})", bo.getBusinessStage());
    }

    @Override
    public Boolean insertByBo(OdmTaskFollowBo bo) {
        return createInternal(bo, false);
    }

    private Boolean createInternal(OdmTaskFollowBo bo, boolean advance) {
        OdmTask task = taskMapper.selectById(bo.getTaskId());
        if (task == null) throw new ServiceException("所属线索任务不存在");
        OdmProject project = projectMapper.selectById(task.getProjectId());
        boolean pausedOrTerm = (project != null && ("3".equals(project.getManageStatus()) || "5".equals(project.getManageStatus())))
            || "3".equals(task.getManageStatus()) || "5".equals(task.getManageStatus());
        if (pausedOrTerm) {
            throw new ServiceException("项目或线索任务已暂停/终止，不能新增跟进");
        }
        String followType = StringUtils.blankToDefault(bo.getFollowType(), "1");
        OdmFollowMatrix.assertCreatable(task.getBusinessStage(), task.getTaskType(), followType,
            false, advance, task.getAdjustConfig());
        if (advance) {
            bo.setAdvanceFlag("Y");
            bo.setAdvanceBy(LoginHelper.getUserId());
            if (StringUtils.isBlank(bo.getAdvanceReason())) {
                throw new ServiceException("特权提前开单须填写原因");
            }
        }
        bo.setProjectId(task.getProjectId());
        bo.setCustomerId(task.getCustomerId());
        bo.setCustomerName(task.getCustomerName());
        bo.setTaskCode(task.getTaskCode());
        bo.setTaskName(task.getTaskName());
        bo.setProjectCode(task.getProjectCode());
        OdmTaskFollow add = MapstructUtils.convert(bo, OdmTaskFollow.class);
        if (StringUtils.isBlank(add.getStatus())) add.setStatus("0");
        if (StringUtils.isBlank(add.getFollowType())) add.setFollowType("1");
        if (StringUtils.isBlank(add.getExecStatus())) add.setExecStatus("1");
        if (StringUtils.isBlank(add.getAdvanceFlag())) add.setAdvanceFlag("N");
        if (StringUtils.isBlank(add.getCustomerConfirm())) add.setCustomerConfirm("2");
        if (add.getPauseDaysAccum() == null) add.setPauseDaysAccum(0);
        if (add.getInitiatorUserId() == null) add.setInitiatorUserId(LoginHelper.getUserId());
        if (add.getOwnerUserId() == null) add.setOwnerUserId(task.getOwnerUserId());
        if (add.getAcceptUserId() == null) add.setAcceptUserId(task.getAcceptUserId() != null ? task.getAcceptUserId() : LoginHelper.getUserId());
        if (add.getMainUserId() == null) add.setMainUserId(task.getOwnerUserId());
        boolean flag = followMapper.insert(add) > 0;
        if (flag) {
            bo.setFollowId(add.getFollowId());
            upsertParty("follow", add.getFollowId(), "initiator", add.getInitiatorUserId());
            upsertParty("follow", add.getFollowId(), "owner", add.getOwnerUserId());
            upsertParty("follow", add.getFollowId(), "executor", add.getMainUserId());
            upsertParty("follow", add.getFollowId(), "acceptor", add.getAcceptUserId());
        }
        return flag;
    }

    @Override
    public Boolean updateByBo(OdmTaskFollowBo bo) {
        OdmTask task = taskMapper.selectById(bo.getTaskId());
        if (task == null) throw new ServiceException("所属线索任务不存在");
        if (bo.getProjectId() == null) bo.setProjectId(task.getProjectId());
        if (bo.getCustomerId() == null) bo.setCustomerId(task.getCustomerId());
        if (StringUtils.isBlank(bo.getCustomerName())) bo.setCustomerName(task.getCustomerName());
        if (StringUtils.isBlank(bo.getTaskCode())) bo.setTaskCode(task.getTaskCode());
        if (StringUtils.isBlank(bo.getTaskName())) bo.setTaskName(task.getTaskName());
        if (StringUtils.isBlank(bo.getProjectCode())) bo.setProjectCode(task.getProjectCode());
        return followMapper.updateById(MapstructUtils.convert(bo, OdmTaskFollow.class)) > 0;
    }

    @Override
    public Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid) {
        return followMapper.deleteByIds(ids) > 0;
    }

    @Override
    public List<Map<String, String>> availableTypes(Long taskId, boolean advance) {
        OdmTask task = taskMapper.selectById(taskId);
        if (task == null) throw new ServiceException("线索任务不存在");
        OdmProject project = projectMapper.selectById(task.getProjectId());
        boolean pausedOrTerm = (project != null && ("3".equals(project.getManageStatus()) || "5".equals(project.getManageStatus())))
            || "3".equals(task.getManageStatus()) || "5".equals(task.getManageStatus());
        return OdmFollowMatrix.availableTypes(task.getBusinessStage(), task.getTaskType(), pausedOrTerm, advance, task.getAdjustConfig());
    }

    @Override
    public Boolean advanceCreate(OdmTaskFollowBo bo) {
        return createInternal(bo, true);
    }

    @Override
    public Boolean changeExecStatus(Long followId, String targetStatus) {
        OdmTaskFollow db = requireFollow(followId);
        assertNotFrozen(db);
        String cur = db.getExecStatus();
        if ("1".equals(cur) && "2".equals(targetStatus)) {
            db.setExecStatus("2");
            if (db.getActualStartDate() == null) db.setActualStartDate(LocalDate.now());
        } else if ("3".equals(cur) && "4".equals(targetStatus)) {
            db.setExecStatus("4");
        } else {
            throw new ServiceException("不支持的执行状态流转: " + cur + " -> " + targetStatus);
        }
        return followMapper.updateById(db) > 0;
    }

    @Override
    public Boolean submitAccept(Long followId) {
        OdmTaskFollow db = requireFollow(followId);
        assertNotFrozen(db);
        if (!"2".equals(db.getExecStatus())) {
            throw new ServiceException("仅执行中可提交验收");
        }
        db.setExecStatus("3");
        db.setCompleteDate(LocalDate.now());
        db.setAcceptResult(null);
        db.setAcceptTime(null);
        return followMapper.updateById(db) > 0;
    }

    @Override
    public Boolean accept(Long followId, boolean pass, String note) {
        OdmTaskFollow db = requireFollow(followId);
        assertNotFrozen(db);
        if (!"3".equals(db.getExecStatus()) && !"4".equals(db.getExecStatus())) {
            throw new ServiceException("仅待验收/验收中可验收");
        }
        if (pass) {
            db.setExecStatus("5");
            db.setAcceptResult("1");
            db.setAcceptTime(LocalDateTime.now());
            if (StringUtils.isNotBlank(note)) db.setConfirmNote(note);
        } else {
            db.setExecStatus("2");
            db.setAcceptResult("2");
            db.setAcceptTime(null);
            db.setRejectNote(note);
        }
        return followMapper.updateById(db) > 0;
    }

    @Override
    public Boolean cancel(Long followId) {
        OdmTaskFollow db = requireFollow(followId);
        if ("5".equals(db.getExecStatus()) || "6".equals(db.getExecStatus())) {
            throw new ServiceException("终态不可取消");
        }
        db.setExecStatus("6");
        return followMapper.updateById(db) > 0;
    }

    private OdmTaskFollow requireFollow(Long followId) {
        OdmTaskFollow db = followMapper.selectById(followId);
        if (db == null) throw new ServiceException("跟进不存在");
        return db;
    }

    private void assertNotFrozen(OdmTaskFollow db) {
        OdmTask task = taskMapper.selectById(db.getTaskId());
        OdmProject project = task == null ? null : projectMapper.selectById(task.getProjectId());
        if (project != null && ("3".equals(project.getManageStatus()) || "5".equals(project.getManageStatus()))) {
            throw new ServiceException("所属项目已暂停或终止，跟进只读");
        }
        if (task != null && ("3".equals(task.getManageStatus()) || "5".equals(task.getManageStatus()))) {
            throw new ServiceException("所属线索任务已暂停或终止，跟进只读");
        }
    }


    private void upsertParty(String bizType, Long bizId, String role, Long userId) {
        if (userId == null || bizId == null) return;
        Long cnt = partyMapper.selectCount(com.baomidou.mybatisplus.core.toolkit.Wrappers.<OdmBizParty>lambdaQuery()
            .eq(OdmBizParty::getBizType, bizType).eq(OdmBizParty::getBizId, bizId)
            .eq(OdmBizParty::getRoleType, role).eq(OdmBizParty::getUserId, userId));
        if (cnt != null && cnt > 0) return;
        OdmBizParty p = new OdmBizParty();
        p.setBizType(bizType);
        p.setBizId(bizId);
        p.setRoleType(role);
        p.setUserId(userId);
        partyMapper.insert(p);
    }
}
