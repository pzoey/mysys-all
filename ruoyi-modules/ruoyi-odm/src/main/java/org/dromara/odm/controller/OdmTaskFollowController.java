package org.dromara.odm.controller;
import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.constraints.NotEmpty; import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult; import org.dromara.common.core.domain.R;
import org.dromara.common.core.validate.AddGroup; import org.dromara.common.core.validate.EditGroup;
import org.dromara.common.log.annotation.Log; import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery; import org.dromara.common.redis.annotation.RepeatSubmit;
import org.dromara.common.web.core.BaseController;
import org.dromara.odm.domain.bo.OdmTaskFollowBo; import org.dromara.odm.domain.vo.OdmTaskFollowVo;
import org.dromara.odm.service.IOdmTaskFollowService;
import org.springframework.validation.annotation.Validated; import org.springframework.web.bind.annotation.*;
import java.util.Arrays;

@Validated @RequiredArgsConstructor @RestController @RequestMapping("/odm/follow")
public class OdmTaskFollowController extends BaseController {
  private final IOdmTaskFollowService followService;
  @SaCheckPermission("odm:follow:list") @GetMapping("/list")
  public R<PageResult<OdmTaskFollowVo>> list(OdmTaskFollowBo bo, PageQuery pageQuery) { return R.ok(followService.queryPageList(bo, pageQuery)); }
  @SaCheckPermission("odm:follow:query") @GetMapping("/{followId}")
  public R<OdmTaskFollowVo> getInfo(@NotNull @PathVariable Long followId) { return R.ok(followService.queryById(followId)); }
  @SaCheckPermission("odm:follow:add") @Log(title="ODM任务跟进", businessType=BusinessType.INSERT) @RepeatSubmit @PostMapping
  public R<Void> add(@Validated(AddGroup.class) @RequestBody OdmTaskFollowBo bo) { return toAjax(followService.insertByBo(bo)); }
  @SaCheckPermission("odm:follow:edit") @Log(title="ODM任务跟进", businessType=BusinessType.UPDATE) @RepeatSubmit @PutMapping
  public R<Void> edit(@Validated(EditGroup.class) @RequestBody OdmTaskFollowBo bo) { return toAjax(followService.updateByBo(bo)); }
  @SaCheckPermission("odm:follow:remove") @Log(title="ODM任务跟进", businessType=BusinessType.DELETE) @DeleteMapping("/{followIds}")
  public R<Void> remove(@NotEmpty @PathVariable Long[] followIds) { return toAjax(followService.deleteWithValidByIds(Arrays.asList(followIds), true)); }
}
