package org.dromara.web.domain.vo;

import lombok.Data;

import java.util.List;

/**
 * 登录页租户下拉（本仓库已移除多租户，接口仅作前端兼容，固定返回未启用）。
 */
@Data
public class LoginTenantVo {

    /**
     * 是否启用租户
     */
    private Boolean tenantEnabled;

    /**
     * 租户列表
     */
    private List<TenantListVo> voList;

}
