package org.dromara.base.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.dromara.base.domain.bo.BaseBomBo;
import org.dromara.base.domain.vo.BaseBomVo;
import org.dromara.base.service.IBaseBomService;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.domain.R;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.redis.annotation.RepeatSubmit;
import org.dromara.common.web.core.BaseController;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;

@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/base/bom")
public class BaseBomController extends BaseController {

    private final IBaseBomService bomService;

    @SaCheckPermission("base:bom:list")
    @GetMapping("/list")
    public R<PageResult<BaseBomVo>> list(BaseBomBo bo, PageQuery pageQuery) {
        return R.ok(bomService.queryPageList(bo, pageQuery));
    }

    @SaCheckPermission("base:bom:query")
    @GetMapping("/{bomId}")
    public R<BaseBomVo> getInfo(@NotNull(message = "主键不能为空") @PathVariable Long bomId) {
        return R.ok(bomService.queryById(bomId));
    }

    @SaCheckPermission("base:bom:add")
    @Log(title = "BOM", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping
    public R<Void> add(@Validated(AddGroup.class) @RequestBody BaseBomBo bo) {
        return toAjax(bomService.insertByBo(bo));
    }

    @SaCheckPermission("base:bom:edit")
    @Log(title = "BOM", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody BaseBomBo bo) {
        return toAjax(bomService.updateByBo(bo));
    }

    @SaCheckPermission("base:bom:remove")
    @Log(title = "BOM", businessType = BusinessType.DELETE)
    @DeleteMapping("/{bomIds}")
    public R<Void> remove(@NotEmpty(message = "主键不能为空") @PathVariable Long[] bomIds) {
        return toAjax(bomService.deleteWithValidByIds(Arrays.asList(bomIds), true));
    }
}
