package org.dromara.odm.controller;
import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.constraints.NotEmpty; import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult; import org.dromara.common.core.domain.R;
import org.dromara.common.core.validate.AddGroup; import org.dromara.common.core.validate.EditGroup;
import org.dromara.common.log.annotation.Log; import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery; import org.dromara.common.redis.annotation.RepeatSubmit;
import org.dromara.common.web.core.BaseController;
import org.dromara.odm.domain.bo.OdmProjectBo; import org.dromara.odm.domain.vo.OdmProjectVo;
import org.dromara.odm.service.IOdmProjectService;
import org.springframework.validation.annotation.Validated; import org.springframework.web.bind.annotation.*;
import java.util.Arrays; import java.util.List;

@Validated @RequiredArgsConstructor @RestController @RequestMapping("/odm/project")
public class OdmProjectController extends BaseController {
  private final IOdmProjectService projectService;
  @SaCheckPermission("odm:project:list") @GetMapping("/list")
  public R<PageResult<OdmProjectVo>> list(OdmProjectBo bo, PageQuery pageQuery) { return R.ok(projectService.queryPageList(bo, pageQuery)); }
  @SaCheckPermission("odm:project:list") @GetMapping("/optionselect")
  public R<List<OdmProjectVo>> optionselect() { OdmProjectBo bo=new OdmProjectBo(); bo.setStatus("0"); return R.ok(projectService.queryList(bo)); }
  @SaCheckPermission("odm:project:query") @GetMapping("/{projectId}")
  public R<OdmProjectVo> getInfo(@NotNull @PathVariable Long projectId) { return R.ok(projectService.queryById(projectId)); }
  @SaCheckPermission("odm:project:add") @Log(title="ODM项目", businessType=BusinessType.INSERT) @RepeatSubmit @PostMapping
  public R<Void> add(@Validated(AddGroup.class) @RequestBody OdmProjectBo bo) { return toAjax(projectService.insertByBo(bo)); }
  @SaCheckPermission("odm:project:edit") @Log(title="ODM项目", businessType=BusinessType.UPDATE) @RepeatSubmit @PutMapping
  public R<Void> edit(@Validated(EditGroup.class) @RequestBody OdmProjectBo bo) { return toAjax(projectService.updateByBo(bo)); }
  @SaCheckPermission("odm:project:remove") @Log(title="ODM项目", businessType=BusinessType.DELETE) @DeleteMapping("/{projectIds}")
  public R<Void> remove(@NotEmpty @PathVariable Long[] projectIds) { return toAjax(projectService.deleteWithValidByIds(Arrays.asList(projectIds), true)); }
}
