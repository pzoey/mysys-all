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
import org.dromara.odm.domain.bo.OdmBrandBo;
import org.dromara.odm.domain.vo.OdmBrandVo;
import org.dromara.odm.service.IOdmBrandService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.List;

@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/odm/brand")
public class OdmBrandController extends BaseController {
    private final IOdmBrandService brandService;

    @SaCheckPermission("odm:brand:list")
    @GetMapping("/list")
    public R<PageResult<OdmBrandVo>> list(OdmBrandBo bo, PageQuery pageQuery) {
        return R.ok(brandService.queryPageList(bo, pageQuery));
    }

    /** 下拉：可按客户过滤 */
    @SaCheckPermission("odm:brand:list")
    @GetMapping("/optionselect")
    public R<List<OdmBrandVo>> optionselect(Long customerId) {
        OdmBrandBo bo = new OdmBrandBo();
        bo.setStatus("0");
        bo.setCustomerId(customerId);
        return R.ok(brandService.queryList(bo));
    }

    @SaCheckPermission("odm:brand:query")
    @GetMapping("/{brandId}")
    public R<OdmBrandVo> getInfo(@NotNull @PathVariable Long brandId) {
        return R.ok(brandService.queryById(brandId));
    }

    @SaCheckPermission("odm:brand:add")
    @Log(title = "ODM-品牌", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping
    public R<Void> add(@Validated(AddGroup.class) @RequestBody OdmBrandBo bo) {
        return toAjax(brandService.insertByBo(bo));
    }

    @SaCheckPermission("odm:brand:edit")
    @Log(title = "ODM-品牌", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody OdmBrandBo bo) {
        return toAjax(brandService.updateByBo(bo));
    }

    @SaCheckPermission("odm:brand:remove")
    @Log(title = "ODM-品牌", businessType = BusinessType.DELETE)
    @DeleteMapping("/{brandIds}")
    public R<Void> remove(@NotEmpty @PathVariable Long[] brandIds) {
        return toAjax(brandService.deleteWithValidByIds(Arrays.asList(brandIds), true));
    }
}
