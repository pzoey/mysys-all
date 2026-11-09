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
import org.dromara.odm.domain.bo.OdmProjectBo;
import org.dromara.odm.domain.vo.OdmProjectVo;
import org.dromara.odm.mapper.OdmProjectMapper;
import org.dromara.odm.service.IOdmProjectService;
import org.springframework.stereotype.Service;
import java.util.Collection; import java.util.List;

@RequiredArgsConstructor @Service
public class OdmProjectServiceImpl implements IOdmProjectService {
  private final OdmProjectMapper baseMapper;
  @Override public OdmProjectVo queryById(Long id) { return baseMapper.selectVoById(id); }
  @Override public PageResult<OdmProjectVo> queryPageList(OdmProjectBo bo, PageQuery pageQuery) {
    Page<OdmProjectVo> result = baseMapper.selectVoPage(pageQuery.build(), buildQueryWrapper(bo));
    return PageResult.build(result.getRecords(), result.getTotal());
  }
  @Override public List<OdmProjectVo> queryList(OdmProjectBo bo) { return baseMapper.selectVoList(buildQueryWrapper(bo)); }
  private LambdaQueryWrapper<OdmProject> buildQueryWrapper(OdmProjectBo bo) {
    return Wrappers.<OdmProject>lambdaQuery()
      .like(StringUtils.isNotBlank(bo.getProjectCode()), OdmProject::getProjectCode, bo.getProjectCode())
      .like(StringUtils.isNotBlank(bo.getProjectName()), OdmProject::getProjectName, bo.getProjectName())
      .like(StringUtils.isNotBlank(bo.getCustomerName()), OdmProject::getCustomerName, bo.getCustomerName())
      .eq(StringUtils.isNotBlank(bo.getProjectStage()), OdmProject::getProjectStage, bo.getProjectStage())
      .eq(StringUtils.isNotBlank(bo.getManageStatus()), OdmProject::getManageStatus, bo.getManageStatus())
      .eq(StringUtils.isNotBlank(bo.getStatus()), OdmProject::getStatus, bo.getStatus())
      .orderByDesc(OdmProject::getProjectId);
  }
  @Override public Boolean insertByBo(OdmProjectBo bo) {
    OdmProject add = MapstructUtils.convert(bo, OdmProject.class);
    validUnique(add, true);
    if (StringUtils.isBlank(add.getStatus())) add.setStatus("0");
    if (StringUtils.isBlank(add.getProjectStage())) add.setProjectStage("1");
    if (StringUtils.isBlank(add.getManageStatus())) add.setManageStatus("1");
    if (StringUtils.isBlank(add.getCurrency())) add.setCurrency("USD");
    boolean flag = baseMapper.insert(add) > 0;
    if (flag) bo.setProjectId(add.getProjectId());
    return flag;
  }
  @Override public Boolean updateByBo(OdmProjectBo bo) {
    OdmProject update = MapstructUtils.convert(bo, OdmProject.class);
    validUnique(update, false);
    return baseMapper.updateById(update) > 0;
  }
  private void validUnique(OdmProject e, boolean insert) {
    Long c = baseMapper.selectCount(Wrappers.<OdmProject>lambdaQuery()
      .eq(OdmProject::getProjectCode, e.getProjectCode())
      .ne(!insert && e.getProjectId()!=null, OdmProject::getProjectId, e.getProjectId()));
    if (c != null && c > 0) throw new ServiceException("项目编号已存在：" + e.getProjectCode());
  }
  @Override public Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid) {
    return baseMapper.deleteByIds(ids) > 0;
  }
}
