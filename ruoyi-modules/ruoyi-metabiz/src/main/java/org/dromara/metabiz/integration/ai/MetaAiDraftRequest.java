package org.dromara.metabiz.integration.ai;

import lombok.Data;
import org.dromara.metabiz.meta.model.MetaDraftBundle;

/**
 * AI 改 meta 请求骨架：只允许写入草稿，必须再经发布流水线。
 */
@Data
public class MetaAiDraftRequest {
    /** 自然语言或结构化指令说明（预留） */
    private String instruction;
    /** 可选：AI 直接给出的草稿补丁；为空时由后续 provider 解析 instruction */
    private MetaDraftBundle draftPatch;
}
