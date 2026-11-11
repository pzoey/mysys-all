package org.dromara.odm.domain.vo;

import lombok.Data;

/**
 * 跟进流程自动初始化结果。只描述定义是否已发布，不表示业务单据已走通。
 */
@Data
public class OdmFollowFlowBootstrapVo {
    /** SKIPPED 已有当前图；PUBLISHED 本次导入并发布 */
    private String action;
    private Long definitionId;
    private String flowCode;
    private String ext;
    private String message;
}
