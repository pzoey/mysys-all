package org.dromara.metabiz.runtime.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.web.core.BaseController;
import org.dromara.metabiz.meta.domain.MetaObjectEntity;
import org.dromara.metabiz.meta.domain.MetaObjectVersionEntity;
import org.dromara.metabiz.meta.model.MetaDraftBundle;
import org.dromara.metabiz.meta.service.MetaDesignerService;
import org.dromara.metabiz.meta.service.MetaLifecycleService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 元数据生命周期 + 设计器 API。已发布不可直接改；须草稿+发布。
 */
@RequiredArgsConstructor
@RestController
@RequestMapping("/metabiz/admin")
public class MetaAdminController extends BaseController {

    private final MetaLifecycleService lifecycleService;
    private final MetaDesignerService designerService;

    @SaCheckPermission("metabiz:admin:query")
    @GetMapping("/objects")
    public R<List<MetaObjectEntity>> objects() {
        return R.ok(designerService.listObjects());
    }

    @SaCheckPermission("metabiz:admin:query")
    @GetMapping("/{apiCode}/versions")
    public R<List<MetaObjectVersionEntity>> versions(@PathVariable String apiCode) {
        return R.ok(lifecycleService.history(apiCode));
    }

    @SaCheckPermission("metabiz:admin:query")
    @GetMapping("/{apiCode}/draft")
    public R<MetaDraftBundle> loadDraft(@PathVariable String apiCode) {
        return R.ok(designerService.loadDraft(apiCode));
    }

    @SaCheckPermission("metabiz:admin:query")
    @GetMapping("/{apiCode}/version/{versionId}")
    public R<MetaDraftBundle> loadVersion(@PathVariable String apiCode, @PathVariable Long versionId) {
        return R.ok(designerService.loadVersion(apiCode, versionId));
    }

    @SaCheckPermission("metabiz:admin:edit")
    @Log(title = "MetaBiz建草稿", businessType = BusinessType.INSERT)
    @PostMapping("/{apiCode}/draft")
    public R<Long> ensureDraft(@PathVariable String apiCode) {
        return R.ok(lifecycleService.ensureDraft(apiCode));
    }

    @SaCheckPermission("metabiz:admin:edit")
    @Log(title = "MetaBiz保存草稿", businessType = BusinessType.UPDATE)
    @PutMapping("/{apiCode}/draft")
    public R<Void> saveDraft(@PathVariable String apiCode, @RequestBody MetaDraftBundle bundle) {
        designerService.saveDraftBundle(apiCode, bundle);
        return R.ok();
    }

    @SaCheckPermission("metabiz:admin:edit")
    @Log(title = "MetaBiz更新对象", businessType = BusinessType.UPDATE)
    @PutMapping("/{apiCode}/object")
    public R<Void> updateObject(@PathVariable String apiCode, @RequestBody MetaObjectEntity patch) {
        designerService.updateObject(apiCode, patch);
        return R.ok();
    }

    @SaCheckPermission("metabiz:admin:publish")
    @Log(title = "MetaBiz发布", businessType = BusinessType.UPDATE)
    @PostMapping("/{apiCode}/publish")
    public R<Long> publish(@PathVariable String apiCode) {
        return R.ok(lifecycleService.publish(apiCode));
    }

    @SaCheckPermission("metabiz:admin:publish")
    @Log(title = "MetaBiz回滚", businessType = BusinessType.UPDATE)
    @PostMapping("/{apiCode}/rollback/{versionId}")
    public R<Long> rollback(@PathVariable String apiCode, @PathVariable Long versionId) {
        return R.ok(lifecycleService.rollback(apiCode, versionId));
    }
}
