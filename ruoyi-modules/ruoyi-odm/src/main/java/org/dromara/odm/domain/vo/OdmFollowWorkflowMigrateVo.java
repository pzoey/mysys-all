package org.dromara.odm.domain.vo;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 历史跟进接入 Warm-Flow 的迁移结果。
 */
@Data
public class OdmFollowWorkflowMigrateVo {
    /** 已完成或已取消跟进仅回填流程状态，不建实例 */
    private int statusOnly;
    /** 新启动流程实例 */
    private int started;
    /** 启动后推进到验收节点 */
    private int advancedToAccept;
    /** 已有实例且节点已对齐，跳过 */
    private int skipped;
    /** 已有实例但停留在错误节点，已补推 */
    private int repaired;
    /** 失败条数 */
    private int failed;
    private List<String> errors = new ArrayList<>();
}
