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
import org.dromara.odm.domain.*;
import org.dromara.odm.domain.bo.OdmTaskFollowBo; import org.dromara.odm.domain.vo.OdmTaskFollowVo;
import org.dromara.odm.mapper.*;
import org.dromara.odm.service.IOdmTaskFollowService;
import org.springframework.stereotype.Service;
import java.util.*;

@RequiredArgsConstructor @Service
public class OdmTaskFollowServiceImpl implements IOdmTaskFollowService {
  private final OdmTaskFollowMapper followMapper;
  private final OdmTaskMapper taskMapper;
  private final OdmProjectMapper projectMapper;

  @Override public OdmTaskFollowVo queryById(Long id) { OdmTaskFollowVo vo=followMapper.selectVoById(id); fillRefs(List.of(vo)); return vo; }
  @Override public PageResult<OdmTaskFollowVo> queryPageList(OdmTaskFollowBo bo, PageQuery pageQuery) {
    Page<OdmTaskFollowVo> result=followMapper.selectVoPage(pageQuery.build(), buildQueryWrapper(bo));
    fillRefs(result.getRecords()); return PageResult.build(result.getRecords(), result.getTotal());
  }
  @Override public List<OdmTaskFollowVo> queryList(OdmTaskFollowBo bo) {
    List<OdmTaskFollowVo> list=followMapper.selectVoList(buildQueryWrapper(bo)); fillRefs(list); return list;
  }
  private void fillRefs(List<OdmTaskFollowVo> list) {
    if (list==null||list.isEmpty()) return;
    Set<Long> taskIds=new HashSet<>(); Set<Long> projectIds=new HashSet<>();
    for (OdmTaskFollowVo v: list) {
      if (v==null) continue;
      if (v.getTaskId()!=null) taskIds.add(v.getTaskId());
      if (v.getProjectId()!=null) projectIds.add(v.getProjectId());
    }
    Map<Long,OdmTask> taskMap=new HashMap<>();
    if (!taskIds.isEmpty()) for (OdmTask t: taskMapper.selectByIds(taskIds)) { taskMap.put(t.getTaskId(), t); if (t.getProjectId()!=null) projectIds.add(t.getProjectId()); }
    Map<Long,OdmProject> projectMap=new HashMap<>();
    if (!projectIds.isEmpty()) for (OdmProject p: projectMapper.selectByIds(projectIds)) projectMap.put(p.getProjectId(), p);
    for (OdmTaskFollowVo v: list) {
      if (v==null) continue;
      OdmTask t=taskMap.get(v.getTaskId());
      if (t!=null) { v.setTaskName(t.getTaskName()); v.setTaskCode(t.getTaskCode()); if (v.getProjectId()==null) v.setProjectId(t.getProjectId()); }
      OdmProject p=projectMap.get(v.getProjectId());
      if (p!=null) { v.setProjectCode(p.getProjectCode()); v.setProjectName(p.getProjectName()); }
    }
  }
  private LambdaQueryWrapper<OdmTaskFollow> buildQueryWrapper(OdmTaskFollowBo bo) {
    return Wrappers.<OdmTaskFollow>lambdaQuery()
      .eq(bo.getTaskId()!=null, OdmTaskFollow::getTaskId, bo.getTaskId())
      .eq(bo.getProjectId()!=null, OdmTaskFollow::getProjectId, bo.getProjectId())
      .like(StringUtils.isNotBlank(bo.getFollowTitle()), OdmTaskFollow::getFollowTitle, bo.getFollowTitle())
      .eq(StringUtils.isNotBlank(bo.getFollowType()), OdmTaskFollow::getFollowType, bo.getFollowType())
      .eq(StringUtils.isNotBlank(bo.getExecStatus()), OdmTaskFollow::getExecStatus, bo.getExecStatus())
      .eq(StringUtils.isNotBlank(bo.getStatus()), OdmTaskFollow::getStatus, bo.getStatus())
      .orderByDesc(OdmTaskFollow::getFollowId);
  }
  @Override public Boolean insertByBo(OdmTaskFollowBo bo) {
    OdmTask task=taskMapper.selectById(bo.getTaskId());
    if (task==null) throw new ServiceException("所属任务不存在");
    if (bo.getProjectId()==null) bo.setProjectId(task.getProjectId());
    OdmTaskFollow add=MapstructUtils.convert(bo, OdmTaskFollow.class);
    if (StringUtils.isBlank(add.getStatus())) add.setStatus("0");
    if (StringUtils.isBlank(add.getFollowType())) add.setFollowType("1");
    if (StringUtils.isBlank(add.getExecStatus())) add.setExecStatus("1");
    boolean flag=followMapper.insert(add)>0; if(flag) bo.setFollowId(add.getFollowId()); return flag;
  }
  @Override public Boolean updateByBo(OdmTaskFollowBo bo) {
    OdmTask task=taskMapper.selectById(bo.getTaskId());
    if (task==null) throw new ServiceException("所属任务不存在");
    if (bo.getProjectId()==null) bo.setProjectId(task.getProjectId());
    return followMapper.updateById(MapstructUtils.convert(bo, OdmTaskFollow.class))>0;
  }
  @Override public Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid) { return followMapper.deleteByIds(ids)>0; }
}
