package org.dromara.metabiz.runtime.controller;
import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.web.core.BaseController;
import org.dromara.metabiz.meta.domain.MetaObjectVersionEntity;
import org.dromara.metabiz.meta.service.MetaLifecycleService;
import org.springframework.web.bind.annotation.*;
import java.util.List;
/** 元数据生命周期管理（一期无设计器 UI，保留 API 供验证发布/回滚）。 */
@RequiredArgsConstructor @RestController @RequestMapping("/metabiz/admin/{apiCode}")
public class MetaAdminController extends BaseController {
  private final MetaLifecycleService lifecycleService;

  @SaCheckPermission("metabiz:admin:query")
  @GetMapping("/versions")
  public R<List<MetaObjectVersionEntity>> versions(@PathVariable String apiCode) {
    return R.ok(lifecycleService.history(apiCode));
  }

  @SaCheckPermission("metabiz:admin:edit")
  @Log(title="MetaBiz建草稿", businessType=BusinessType.INSERT)
  @PostMapping("/draft")
  public R<Long> draft(@PathVariable String apiCode) {
    return R.ok(lifecycleService.ensureDraft(apiCode));
  }

  @SaCheckPermission("metabiz:admin:publish")
  @Log(title="MetaBiz发布", businessType=BusinessType.UPDATE)
  @PostMapping("/publish")
  public R<Long> publish(@PathVariable String apiCode) {
    return R.ok(lifecycleService.publish(apiCode));
  }

  @SaCheckPermission("metabiz:admin:publish")
  @Log(title="MetaBiz回滚", businessType=BusinessType.UPDATE)
  @PostMapping("/rollback/{versionId}")
  public R<Long> rollback(@PathVariable String apiCode, @PathVariable Long versionId) {
    return R.ok(lifecycleService.rollback(apiCode, versionId));
  }
}
