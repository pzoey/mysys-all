package org.dromara.odm.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.web.core.BaseController;
import org.dromara.odm.domain.vo.OdmFollowFlowBootstrapVo;
import org.dromara.odm.workflow.OdmFollowFlowBootstrap;
import org.dromara.workflow.common.ConditionalOnEnable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 手动补齐并发布跟进流程。与启动初始化共用同一个方法。
 */
@ConditionalOnEnable
@RequiredArgsConstructor
@RestController
@RequestMapping("/odm/follow")
public class OdmFollowFlowBootstrapController extends BaseController {

    private final OdmFollowFlowBootstrap bootstrap;

    @SaCheckPermission("odm:follow:migrate")
    @Log(title = "ODM-跟进-流程初始化", businessType = BusinessType.UPDATE)
    @PostMapping("/bootstrapFlow")
    public R<OdmFollowFlowBootstrapVo> bootstrapFlow(@RequestParam(defaultValue = "false") boolean upgrade) {
        return R.ok(bootstrap.bootstrap(upgrade));
    }
}
