package org.dromara.metabiz.integration.ai;

import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.metabiz.meta.model.MetaDraftBundle;
import org.dromara.metabiz.meta.service.MetaDesignerService;
import org.dromara.metabiz.meta.service.MetaLifecycleService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * AI 改 meta 入口预留。约束：只改草稿，禁止直写已发布；发布须走 MetaLifecycleService。
 */
@Service
@RequiredArgsConstructor
public class MetaAiIntegrationService {

    private final MetaLifecycleService lifecycleService;
    private final MetaDesignerService designerService;

    /**
     * 应用 AI 草稿补丁。当前仅接受显式 draftPatch；LLM provider 后续接入。
     * @return 草稿 versionId
     */
    @Transactional(rollbackFor = Exception.class)
    public Long applyDraftPatch(String apiCode, MetaAiDraftRequest request) {
        if (request == null) throw new ServiceException("请求为空");
        MetaDraftBundle patch = request.getDraftPatch();
        if (patch == null) {
            throw new ServiceException("AI provider 未接入：请提供 draftPatch，或等待后续 instruction 解析实现");
        }
        Long draftId = lifecycleService.ensureDraft(apiCode);
        designerService.saveDraftBundle(apiCode, patch);
        return draftId;
    }
}
