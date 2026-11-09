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
import org.dromara.odm.domain.OdmProject; import org.dromara.odm.domain.OdmTask;
import org.dromara.odm.domain.bo.OdmTaskBo; import org.dromara.odm.domain.vo.OdmTaskVo;
import org.dromara.odm.mapper.OdmProjectMapper; import org.dromara.odm.mapper.OdmTaskMapper;
import org.dromara.odm.service.IOdmTaskService;
import org.springframework.stereotype.Service;
import java.util.*;

@RequiredArgsConstructor @Service
public class OdmTaskServiceImpl implements IOdmTaskService {
  private final OdmTaskMapper taskMapper; private final OdmProjectMapper projectMapper;
  @Override public OdmTaskVo queryById(Long id) { OdmTaskVo vo=taskMapper.selectVoById(id); fillProject(List.of(vo)); return vo; }
  @Override public PageResult<OdmTaskVo> queryPageList(OdmTaskBo bo, PageQuery pageQuery) {
    Page<OdmTaskVo> result = taskMapper.selectVoPage(pageQuery.build(), buildQueryWrapper(bo));
    fillProject(result.getRecords()); return PageResult.build(result.getRecords(), result.getTotal());
  }
  @Override public List<OdmTaskVo> queryList(OdmTaskBo bo) { List<OdmTaskVo> list=taskMapper.selectVoList(buildQueryWrapper(bo)); fillProject(list); return list; }
  private void fillProject(List<OdmTaskVo> list) {
    if (list==null||list.isEmpty()) return;
    Set<Long> ids=new HashSet<>(); for (OdmTaskVo v: list) if (v!=null && v.getProjectId()!=null) ids.add(v.getProjectId());
    if (ids.isEmpty()) return;
    Map<Long,OdmProject> map=new HashMap<>(); for (OdmProject p: projectMapper.selectByIds(ids)) map.put(p.getProjectId(), p);
    for (OdmTaskVo v: list) { if (v==null) continue; OdmProject p=map.get(v.getProjectId()); if (p!=null){ v.setProjectCode(p.getProjectCode()); v.setProjectName(p.getProjectName()); } }
  }
  private LambdaQueryWrapper<OdmTask> buildQueryWrapper(OdmTaskBo bo) {
    return Wrappers.<OdmTask>lambdaQuery()
      .eq(bo.getProjectId()!=null, OdmTask::getProjectId, bo.getProjectId())
      .like(StringUtils.isNotBlank(bo.getTaskCode()), OdmTask::getTaskCode, bo.getTaskCode())
      .like(StringUtils.isNotBlank(bo.getTaskName()), OdmTask::getTaskName, bo.getTaskName())
      .eq(StringUtils.isNotBlank(bo.getTaskType()), OdmTask::getTaskType, bo.getTaskType())
      .eq(StringUtils.isNotBlank(bo.getBusinessStage()), OdmTask::getBusinessStage, bo.getBusinessStage())
      .eq(StringUtils.isNotBlank(bo.getStatus()), OdmTask::getStatus, bo.getStatus())
      .orderByDesc(OdmTask::getTaskId);
  }
  @Override public Boolean insertByBo(OdmTaskBo bo) {
    if (projectMapper.selectById(bo.getProjectId())==null) throw new ServiceException("所属项目不存在");
    OdmTask add=MapstructUtils.convert(bo, OdmTask.class);
    if (StringUtils.isBlank(add.getStatus())) add.setStatus("0");
    if (StringUtils.isBlank(add.getTaskType())) add.setTaskType("1");
    if (StringUtils.isBlank(add.getBusinessStage())) add.setBusinessStage("1");
    if (StringUtils.isBlank(add.getCurrency())) add.setCurrency("USD");
    boolean flag=taskMapper.insert(add)>0; if(flag) bo.setTaskId(add.getTaskId()); return flag;
  }
  @Override public Boolean updateByBo(OdmTaskBo bo) {
    if (projectMapper.selectById(bo.getProjectId())==null) throw new ServiceException("所属项目不存在");
    return taskMapper.updateById(MapstructUtils.convert(bo, OdmTask.class))>0;
  }
  @Override public Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid) { return taskMapper.deleteByIds(ids)>0; }
}
