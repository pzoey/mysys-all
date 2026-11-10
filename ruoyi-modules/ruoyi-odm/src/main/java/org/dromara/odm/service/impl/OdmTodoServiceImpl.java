package org.dromara.odm.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.odm.domain.OdmBizParty;
import org.dromara.odm.domain.OdmProject;
import org.dromara.odm.domain.OdmTask;
import org.dromara.odm.domain.OdmTaskFollow;
import org.dromara.odm.domain.vo.OdmTodoItemVo;
import org.dromara.odm.mapper.OdmBizPartyMapper;
import org.dromara.odm.mapper.OdmProjectMapper;
import org.dromara.odm.mapper.OdmTaskFollowMapper;
import org.dromara.odm.mapper.OdmTaskMapper;
import org.dromara.odm.service.IOdmTodoService;
import org.dromara.odm.util.OdmOverdueUtils;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@RequiredArgsConstructor
@Service
public class OdmTodoServiceImpl implements IOdmTodoService {
    private final OdmTaskMapper taskMapper;
    private final OdmTaskFollowMapper followMapper;
    private final OdmProjectMapper projectMapper;
    private final OdmBizPartyMapper partyMapper;

    @Override
    public Map<String, Long> summary() {
        List<OdmTodoItemVo> all = collectAll();
        Map<String, Long> m = new HashMap<>();
        m.put("exec", all.stream().filter(i -> "task_pending".equals(i.getItemKind()) || "follow_exec".equals(i.getItemKind())).count());
        m.put("taskPendingCount", all.stream().filter(i -> "task_pending".equals(i.getItemKind())).count());
        m.put("followExecCount", all.stream().filter(i -> "follow_exec".equals(i.getItemKind())).count());
        m.put("accept", all.stream().filter(i -> "follow_accept".equals(i.getItemKind())).count());
        m.put("initiated", all.stream().filter(i -> "initiated".equals(i.getItemKind())).count());
        m.put("collaborated", all.stream().filter(i -> "collaborated".equals(i.getItemKind())).count());
        m.put("overdue", all.stream().filter(i -> "overdue".equals(i.getItemKind())).count());
        return m;
    }

    @Override
    public PageResult<OdmTodoItemVo> list(String tab, String itemKind, PageQuery pageQuery) {
        List<OdmTodoItemVo> all = collectAll();
        List<OdmTodoItemVo> filtered = all.stream().filter(i -> matchTab(i, tab, itemKind)).collect(Collectors.toList());
        int pageNum = pageQuery.getPageNum() == null ? 1 : pageQuery.getPageNum();
        int pageSize = pageQuery.getPageSize() == null ? 10 : pageQuery.getPageSize();
        int from = Math.max(0, (pageNum - 1) * pageSize);
        int to = Math.min(filtered.size(), from + pageSize);
        List<OdmTodoItemVo> page = from >= filtered.size() ? List.of() : filtered.subList(from, to);
        return PageResult.build(page, (long) filtered.size());
    }

    private boolean matchTab(OdmTodoItemVo i, String tab, String itemKind) {
        if (StringUtils.isNotBlank(itemKind) && !itemKind.equals(i.getItemKind())) return false;
        if (StringUtils.isBlank(tab) || "all".equals(tab)) return true;
        return switch (tab) {
            case "exec" -> "task_pending".equals(i.getItemKind()) || "follow_exec".equals(i.getItemKind());
            case "accept" -> "follow_accept".equals(i.getItemKind());
            case "initiated" -> "initiated".equals(i.getItemKind());
            case "collaborated" -> "collaborated".equals(i.getItemKind());
            case "overdue" -> "overdue".equals(i.getItemKind());
            default -> true;
        };
    }

    private List<OdmTodoItemVo> collectAll() {
        Long me = LoginHelper.getUserId();
        List<OdmTodoItemVo> list = new ArrayList<>();
        Map<Long, OdmProject> projects = new HashMap<>();
        List<OdmTask> myTasks = taskMapper.selectList(Wrappers.<OdmTask>lambdaQuery()
            .eq(OdmTask::getOwnerUserId, me).eq(OdmTask::getStatus, "0"));
        for (OdmTask t : myTasks) {
            OdmProject p = loadProject(projects, t.getProjectId());
            if (p != null && ("3".equals(p.getManageStatus()) || "5".equals(p.getManageStatus()))) continue;
            if (!"2".equals(t.getManageStatus())) continue;
            Long followCnt = followMapper.selectCount(Wrappers.<OdmTaskFollow>lambdaQuery().eq(OdmTaskFollow::getTaskId, t.getTaskId()));
            if (followCnt != null && followCnt > 0) continue;
            OdmTodoItemVo vo = baseTask(t, p, "task_pending");
            list.add(vo);
        }
        List<OdmTaskFollow> follows = followMapper.selectList(Wrappers.<OdmTaskFollow>lambdaQuery().eq(OdmTaskFollow::getStatus, "0"));
        Set<Long> collabFollowIds = partyMapper.selectList(Wrappers.<OdmBizParty>lambdaQuery()
            .eq(OdmBizParty::getBizType, "follow").eq(OdmBizParty::getRoleType, "collaborator").eq(OdmBizParty::getUserId, me))
            .stream().map(OdmBizParty::getBizId).collect(Collectors.toSet());
        Set<Long> collabTaskIds = partyMapper.selectList(Wrappers.<OdmBizParty>lambdaQuery()
            .eq(OdmBizParty::getBizType, "task").eq(OdmBizParty::getRoleType, "collaborator").eq(OdmBizParty::getUserId, me))
            .stream().map(OdmBizParty::getBizId).collect(Collectors.toSet());

        for (OdmTaskFollow f : follows) {
            OdmTask t = taskMapper.selectById(f.getTaskId());
            OdmProject p = t == null ? null : loadProject(projects, t.getProjectId());
            boolean frozen = (p != null && ("3".equals(p.getManageStatus()) || "5".equals(p.getManageStatus())))
                || (t != null && ("3".equals(t.getManageStatus()) || "5".equals(t.getManageStatus())));
            // 待我执行-跟进
            boolean executor = me.equals(f.getMainUserId()) || collabFollowIds.contains(f.getFollowId());
            if (!frozen && executor && ("1".equals(f.getExecStatus()) || "2".equals(f.getExecStatus()))) {
                list.add(baseFollow(f, t, p, "follow_exec"));
            }
            // 待我验收
            if (!frozen && me.equals(f.getAcceptUserId()) && ("3".equals(f.getExecStatus()) || "4".equals(f.getExecStatus()))) {
                list.add(baseFollow(f, t, p, "follow_accept"));
            }
            // 我发起
            if (me.equals(f.getInitiatorUserId()) && !"5".equals(f.getExecStatus()) && !"6".equals(f.getExecStatus())) {
                list.add(baseFollow(f, t, p, "initiated"));
            }
            // 我协同
            if (collabFollowIds.contains(f.getFollowId()) && !"5".equals(f.getExecStatus()) && !"6".equals(f.getExecStatus())) {
                list.add(baseFollow(f, t, p, "collaborated"));
            }
            // 已逾期（暂停不进）
            if (!frozen) {
                boolean projectPaused = p != null && "3".equals(p.getManageStatus());
                boolean taskPaused = t != null && "3".equals(t.getManageStatus());
                var pv = OdmOverdueUtils.mergePause(projectPaused, p == null ? null : p.getPauseAt(), p == null ? null : p.getPauseDaysAccum(),
                    taskPaused, t == null ? null : t.getPauseAt(), t == null ? null : t.getPauseDaysAccum());
                if (!pv.paused()) {
                    Integer od = OdmOverdueUtils.calcOverdueDays(f.getPlanCompleteDate(), f.getCompleteDate(), false, null, pv.pauseDaysAccum(),
                        "5".equals(f.getExecStatus()) || "6".equals(f.getExecStatus()));
                    if (od != null && od > 0 && (me.equals(f.getMainUserId()) || me.equals(f.getAcceptUserId()) || me.equals(f.getOwnerUserId()) || collabFollowIds.contains(f.getFollowId()))) {
                        OdmTodoItemVo vo = baseFollow(f, t, p, "overdue");
                        vo.setOverdueDays(od);
                        list.add(vo);
                    }
                }
            }
        }
        for (OdmTask t : myTasks) {
            if (collabTaskIds.contains(t.getTaskId()) && !"4".equals(t.getManageStatus()) && !"5".equals(t.getManageStatus())) {
                OdmProject p = loadProject(projects, t.getProjectId());
                list.add(baseTask(t, p, "collaborated"));
            }
            if (me.equals(t.getInitiatorUserId()) && !"4".equals(t.getManageStatus()) && !"5".equals(t.getManageStatus())) {
                OdmProject p = loadProject(projects, t.getProjectId());
                list.add(baseTask(t, p, "initiated"));
            }
            OdmProject p = loadProject(projects, t.getProjectId());
            boolean frozen = (p != null && ("3".equals(p.getManageStatus()) || "5".equals(p.getManageStatus()))) || "3".equals(t.getManageStatus()) || "5".equals(t.getManageStatus()) || "4".equals(t.getManageStatus());
            if (!frozen) {
                boolean projectPaused = p != null && "3".equals(p.getManageStatus());
                boolean taskPaused = "3".equals(t.getManageStatus());
                var pv = OdmOverdueUtils.mergePause(projectPaused, p == null ? null : p.getPauseAt(), p == null ? null : p.getPauseDaysAccum(),
                    taskPaused, t.getPauseAt(), t.getPauseDaysAccum());
                if (!pv.paused()) {
                    Integer od = OdmOverdueUtils.calcOverdueDays(t.getPlanEndDate(), t.getActualEndDate(), false, null, pv.pauseDaysAccum(), false);
                    if (od != null && od > 0) {
                        OdmTodoItemVo vo = baseTask(t, p, "overdue");
                        vo.setOverdueDays(od);
                        list.add(vo);
                    }
                }
            }
        }
        return list;
    }

    private OdmProject loadProject(Map<Long, OdmProject> cache, Long id) {
        if (id == null) return null;
        return cache.computeIfAbsent(id, projectMapper::selectById);
    }

    private OdmTodoItemVo baseTask(OdmTask t, OdmProject p, String kind) {
        OdmTodoItemVo vo = new OdmTodoItemVo();
        vo.setItemKind(kind);
        vo.setBizType("task");
        vo.setBizId(t.getTaskId());
        vo.setTitle(t.getTaskName());
        vo.setCode(t.getTaskCode());
        vo.setStatus(t.getManageStatus());
        vo.setProjectId(t.getProjectId());
        vo.setProjectName(p == null ? t.getProjectName() : p.getProjectName());
        vo.setJumpPath("/odm/task-detail/" + t.getTaskId());
        return vo;
    }

    private OdmTodoItemVo baseFollow(OdmTaskFollow f, OdmTask t, OdmProject p, String kind) {
        OdmTodoItemVo vo = new OdmTodoItemVo();
        vo.setItemKind(kind);
        vo.setBizType("follow");
        vo.setBizId(f.getFollowId());
        vo.setTitle(f.getFollowTitle());
        vo.setCode(f.getFollowCode());
        vo.setStatus(f.getExecStatus());
        vo.setTaskId(f.getTaskId());
        vo.setTaskName(t == null ? f.getTaskName() : t.getTaskName());
        vo.setProjectId(f.getProjectId());
        vo.setProjectName(p == null ? null : p.getProjectName());
        vo.setJumpPath("/odm/follow-detail/" + f.getFollowId());
        return vo;
    }

}
