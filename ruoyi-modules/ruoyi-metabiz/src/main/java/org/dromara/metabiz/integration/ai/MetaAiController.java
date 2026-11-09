package org.dromara.metabiz.integration.ai;

import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.web.core.BaseController;
import org.springframework.web.bind.annotation.*;

/**
 * AI 改 meta 接口骨架。只允许改草稿；发布仍走 /metabiz/admin/{apiCode}/publish。
 */
@RequiredArgsConstructor
@RestController
@RequestMapping("/metabiz/ai")
public class MetaAiController extends BaseController {

    private final MetaAiIntegrationService aiIntegrationService;

    @SaCheckPermission("metabiz:admin:edit")
    @Log(title = "MetaBiz AI草稿补丁", businessType = BusinessType.UPDATE)
    @PostMapping("/{apiCode}/draft-patch")
    public R<Long> draftPatch(@PathVariable String apiCode, @RequestBody MetaAiDraftRequest request) {
        return R.ok(aiIntegrationService.applyDraftPatch(apiCode, request));
    }
}
