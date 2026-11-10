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
import org.dromara.odm.domain.bo.OdmCountryBo;
import org.dromara.odm.domain.vo.OdmCountryVo;
import org.dromara.odm.service.IOdmCountryService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.List;

@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/odm/country")
public class OdmCountryController extends BaseController {
    private final IOdmCountryService countryService;

    @SaCheckPermission("odm:country:list")
    @GetMapping("/list")
    public R<PageResult<OdmCountryVo>> list(OdmCountryBo bo, PageQuery pageQuery) {
        return R.ok(countryService.queryPageList(bo, pageQuery));
    }

    @SaCheckPermission("odm:country:list")
    @GetMapping("/optionselect")
    public R<List<OdmCountryVo>> optionselect() {
        OdmCountryBo bo = new OdmCountryBo();
        bo.setStatus("0");
        return R.ok(countryService.queryList(bo));
    }

    @SaCheckPermission("odm:country:query")
    @GetMapping("/{countryId}")
    public R<OdmCountryVo> getInfo(@NotNull @PathVariable Long countryId) {
        return R.ok(countryService.queryById(countryId));
    }

    @SaCheckPermission("odm:country:add")
    @Log(title = "ODM-国家", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping
    public R<Void> add(@Validated(AddGroup.class) @RequestBody OdmCountryBo bo) {
        return toAjax(countryService.insertByBo(bo));
    }

    @SaCheckPermission("odm:country:edit")
    @Log(title = "ODM-国家", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody OdmCountryBo bo) {
        return toAjax(countryService.updateByBo(bo));
    }

    @SaCheckPermission("odm:country:remove")
    @Log(title = "ODM-国家", businessType = BusinessType.DELETE)
    @DeleteMapping("/{countryIds}")
    public R<Void> remove(@NotEmpty @PathVariable Long[] countryIds) {
        return toAjax(countryService.deleteWithValidByIds(Arrays.asList(countryIds), true));
    }
}
