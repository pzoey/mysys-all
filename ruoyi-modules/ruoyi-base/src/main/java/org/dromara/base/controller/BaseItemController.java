package org.dromara.base.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.dromara.base.domain.bo.BaseItemBo;
import org.dromara.base.domain.bo.BaseItemImageBo;
import org.dromara.base.domain.vo.BaseItemImageVo;
import org.dromara.base.domain.vo.BaseItemVo;
import org.dromara.base.service.IBaseItemService;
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
import java.util.List;

@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/base/item")
public class BaseItemController extends BaseController {

    private final IBaseItemService itemService;

    @SaCheckPermission("base:item:list")
    @GetMapping("/list")
    public R<PageResult<BaseItemVo>> list(BaseItemBo bo, PageQuery pageQuery) {
        return R.ok(itemService.queryPageList(bo, pageQuery));
    }

    @SaCheckPermission("base:item:list")
    @GetMapping("/optionselect")
    public R<List<BaseItemVo>> optionselect(BaseItemBo bo) {
        if (bo == null) {
            bo = new BaseItemBo();
        }
        bo.setStatus("0");
        return R.ok(itemService.queryList(bo));
    }

    @SaCheckPermission("base:item:query")
    @GetMapping("/{itemId}")
    public R<BaseItemVo> getInfo(@NotNull(message = "主键不能为空") @PathVariable Long itemId) {
        return R.ok(itemService.queryById(itemId));
    }

    @SaCheckPermission("base:item:add")
    @Log(title = "品号", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping
    public R<Void> add(@Validated(AddGroup.class) @RequestBody BaseItemBo bo) {
        return toAjax(itemService.insertByBo(bo));
    }

    @SaCheckPermission("base:item:edit")
    @Log(title = "品号", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody BaseItemBo bo) {
        return toAjax(itemService.updateByBo(bo));
    }

    @SaCheckPermission("base:item:remove")
    @Log(title = "品号", businessType = BusinessType.DELETE)
    @DeleteMapping("/{itemIds}")
    public R<Void> remove(@NotEmpty(message = "主键不能为空") @PathVariable Long[] itemIds) {
        return toAjax(itemService.deleteWithValidByIds(Arrays.asList(itemIds), true));
    }

    @SaCheckPermission("base:item:query")
    @GetMapping("/{itemId}/images")
    public R<List<BaseItemImageVo>> listImages(@PathVariable Long itemId) {
        return R.ok(itemService.listImages(itemId));
    }

    @SaCheckPermission("base:item:edit")
    @Log(title = "品号相册", businessType = BusinessType.INSERT)
    @PostMapping("/image")
    public R<Void> addImage(@Validated(AddGroup.class) @RequestBody BaseItemImageBo bo) {
        return toAjax(itemService.addImage(bo));
    }

    @SaCheckPermission("base:item:edit")
    @Log(title = "品号相册", businessType = BusinessType.DELETE)
    @DeleteMapping("/image/{imageIds}")
    public R<Void> removeImages(@NotEmpty(message = "主键不能为空") @PathVariable Long[] imageIds) {
        return toAjax(itemService.removeImages(Arrays.asList(imageIds)));
    }
}
