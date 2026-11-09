package org.dromara.metabiz.schema;

import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.web.core.BaseController;
import org.dromara.metabiz.meta.domain.MetaSchemaPlanEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Schema Manager API：比对→计划→人工确认→执行。禁止静默 DDL。
 */
@RequiredArgsConstructor
@RestController
@RequestMapping("/metabiz/schema")
public class MetaSchemaController extends BaseController {

    private final MetaSchemaService schemaService;

    @SaCheckPermission("metabiz:schema:query")
    @GetMapping("/plans")
    public R<List<MetaSchemaPlanEntity>> plans(@RequestParam(required = false) String apiCode) {
        return R.ok(schemaService.listPlans(apiCode));
    }

    @SaCheckPermission("metabiz:schema:query")
    @GetMapping("/plans/{planId}")
    public R<MetaSchemaPlanEntity> plan(@PathVariable Long planId) {
        return R.ok(schemaService.getPlan(planId));
    }

    @SaCheckPermission("metabiz:schema:query")
    @Log(title = "MetaBiz生成Schema计划", businessType = BusinessType.INSERT)
    @PostMapping("/plans")
    public R<MetaSchemaService.SchemaPlanPreview> create(@RequestBody Map<String, String> body) {
        String apiCode = body == null ? null : body.get("apiCode");
        return R.ok(schemaService.createPlan(apiCode));
    }

    @SaCheckPermission("metabiz:schema:execute")
    @Log(title = "MetaBiz确认Schema计划", businessType = BusinessType.UPDATE)
    @PostMapping("/plans/{planId}/confirm")
    public R<MetaSchemaPlanEntity> confirm(@PathVariable Long planId) {
        return R.ok(schemaService.confirm(planId));
    }

    @SaCheckPermission("metabiz:schema:execute")
    @Log(title = "MetaBiz取消Schema计划", businessType = BusinessType.UPDATE)
    @PostMapping("/plans/{planId}/cancel")
    public R<MetaSchemaPlanEntity> cancel(@PathVariable Long planId) {
        return R.ok(schemaService.cancel(planId));
    }

    @SaCheckPermission("metabiz:schema:execute")
    @Log(title = "MetaBiz执行Schema计划", businessType = BusinessType.UPDATE)
    @PostMapping("/plans/{planId}/execute")
    public R<MetaSchemaPlanEntity> execute(@PathVariable Long planId) {
        return R.ok(schemaService.execute(planId));
    }
}
