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
import org.dromara.odm.domain.bo.OdmSalesProductBo;
import org.dromara.odm.domain.vo.OdmSalesProductVo;
import org.dromara.odm.service.IOdmSalesProductService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.List;

@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/odm/salesProduct")
public class OdmSalesProductController extends BaseController {
    private final IOdmSalesProductService salesProductService;

    @SaCheckPermission("odm:salesProduct:list")
    @GetMapping("/list")
    public R<PageResult<OdmSalesProductVo>> list(OdmSalesProductBo bo, PageQuery pageQuery) {
        return R.ok(salesProductService.queryPageList(bo, pageQuery));
    }

    @SaCheckPermission("odm:salesProduct:list")
    @GetMapping("/byTask/{taskId}")
    public R<List<OdmSalesProductVo>> byTask(@NotNull @PathVariable Long taskId) {
        return R.ok(salesProductService.listByTask(taskId));
    }

    @SaCheckPermission("odm:salesProduct:query")
    @GetMapping("/{productId}")
    public R<OdmSalesProductVo> getInfo(@NotNull @PathVariable Long productId) {
        return R.ok(salesProductService.queryById(productId));
    }

    @SaCheckPermission("odm:salesProduct:add")
    @Log(title = "ODM-销售商品", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping
    public R<Void> add(@Validated(AddGroup.class) @RequestBody OdmSalesProductBo bo) {
        return toAjax(salesProductService.insertByBo(bo));
    }

    @SaCheckPermission("odm:salesProduct:edit")
    @Log(title = "ODM-销售商品", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody OdmSalesProductBo bo) {
        return toAjax(salesProductService.updateByBo(bo));
    }

    @SaCheckPermission("odm:salesProduct:copy")
    @Log(title = "ODM-销售商品-复制版本", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping("/{productId}/copy")
    public R<OdmSalesProductVo> copy(@NotNull @PathVariable Long productId) {
        return R.ok(salesProductService.copy(productId));
    }

    @SaCheckPermission("odm:salesProduct:remove")
    @Log(title = "ODM-销售商品", businessType = BusinessType.DELETE)
    @DeleteMapping("/{productIds}")
    public R<Void> remove(@NotEmpty @PathVariable Long[] productIds) {
        return toAjax(salesProductService.deleteWithValidByIds(Arrays.asList(productIds), true));
    }
}
