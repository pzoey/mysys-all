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
import org.dromara.odm.domain.bo.OdmCustomerBo;
import org.dromara.odm.domain.vo.OdmCustomerVo;
import org.dromara.odm.service.IOdmCustomerService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.List;

@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/odm/customer")
public class OdmCustomerController extends BaseController {
    private final IOdmCustomerService customerService;

    @SaCheckPermission("odm:customer:list")
    @GetMapping("/list")
    public R<PageResult<OdmCustomerVo>> list(OdmCustomerBo bo, PageQuery pageQuery) {
        return R.ok(customerService.queryPageList(bo, pageQuery));
    }

    @SaCheckPermission("odm:customer:list")
    @GetMapping("/optionselect")
    public R<List<OdmCustomerVo>> optionselect() {
        OdmCustomerBo bo = new OdmCustomerBo();
        bo.setStatus("0");
        return R.ok(customerService.queryList(bo));
    }

    @SaCheckPermission("odm:customer:query")
    @GetMapping("/{customerId}")
    public R<OdmCustomerVo> getInfo(@NotNull @PathVariable Long customerId) {
        return R.ok(customerService.queryById(customerId));
    }

    @SaCheckPermission("odm:customer:add")
    @Log(title = "ODM-客户", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping
    public R<Void> add(@Validated(AddGroup.class) @RequestBody OdmCustomerBo bo) {
        return toAjax(customerService.insertByBo(bo));
    }

    @SaCheckPermission("odm:customer:edit")
    @Log(title = "ODM-客户", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody OdmCustomerBo bo) {
        return toAjax(customerService.updateByBo(bo));
    }

    @SaCheckPermission("odm:customer:remove")
    @Log(title = "ODM-客户", businessType = BusinessType.DELETE)
    @DeleteMapping("/{customerIds}")
    public R<Void> remove(@NotEmpty @PathVariable Long[] customerIds) {
        return toAjax(customerService.deleteWithValidByIds(Arrays.asList(customerIds), true));
    }
}
