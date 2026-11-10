package org.dromara.odm.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.domain.R;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.redis.annotation.RepeatSubmit;
import org.dromara.common.web.core.BaseController;
import org.dromara.odm.domain.bo.OdmOrderDemandBo;
import org.dromara.odm.domain.vo.OdmOrderDemandVo;
import org.dromara.odm.service.IOdmOrderDemandService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.List;

@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/odm/orderDemand")
public class OdmOrderDemandController extends BaseController {
    private final IOdmOrderDemandService orderDemandService;

    @SaCheckPermission("odm:orderDemand:list")
    @GetMapping("/list")
    public R<PageResult<OdmOrderDemandVo>> list(OdmOrderDemandBo bo, PageQuery pageQuery) {
        return R.ok(orderDemandService.queryPageList(bo, pageQuery));
    }

    @SaCheckPermission("odm:orderDemand:list")
    @GetMapping("/byTask/{taskId}")
    public R<List<OdmOrderDemandVo>> byTask(@NotNull @PathVariable Long taskId) {
        return R.ok(orderDemandService.listByTask(taskId));
    }

    @SaCheckPermission("odm:orderDemand:query")
    @GetMapping("/{demandId}")
    public R<OdmOrderDemandVo> getInfo(@NotNull @PathVariable Long demandId) {
        return R.ok(orderDemandService.queryById(demandId));
    }

    @SaCheckPermission("odm:orderDemand:add")
    @Log(title = "ODM-订单需求", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping
    public R<Void> add(@Validated(AddGroup.class) @RequestBody OdmOrderDemandBo bo) {
        return toAjax(orderDemandService.insertByBo(bo));
    }

    @SaCheckPermission("odm:orderDemand:edit")
    @Log(title = "ODM-订单需求", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody OdmOrderDemandBo bo) {
        return toAjax(orderDemandService.updateByBo(bo));
    }

    @SaCheckPermission("odm:orderDemand:remove")
    @Log(title = "ODM-订单需求", businessType = BusinessType.DELETE)
    @DeleteMapping("/{demandIds}")
    public R<Void> remove(@NotEmpty @PathVariable Long[] demandIds) {
        return toAjax(orderDemandService.deleteWithValidByIds(Arrays.asList(demandIds), true));
    }
}
