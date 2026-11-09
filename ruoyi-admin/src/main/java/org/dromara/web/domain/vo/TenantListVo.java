package org.dromara.web.domain.vo;

import lombok.Data;

/**
 * 登录页租户选项（兼容前端结构）。
 */
@Data
public class TenantListVo {

    private String tenantId;

    private String companyName;

    private String domain;

}
