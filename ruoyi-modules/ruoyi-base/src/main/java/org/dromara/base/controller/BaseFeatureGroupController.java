package org.dromara.base.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.dromara.base.domain.bo.BaseFeatureGroupBo;
import org.dromara.base.domain.vo.BaseFeatureGroupVo;
import org.dromara.base.service.IBaseFeatureGroupService;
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
@RequestMapping("/base/featureGroup")
public class BaseFeatureGroupController extends BaseController {

    private final IBaseFeatureGroupService featureGroupService;

    @SaCheckPermission("base:featureGroup:list")
    @GetMapping("/list")
    public R<PageResult<BaseFeatureGroupVo>> list(BaseFeatureGroupBo bo, PageQuery pageQuery) {
        return R.ok(featureGroupService.queryPageList(bo, pageQuery));
    }

    /** 下拉选项（不分页） */
    @SaCheckPermission("base:featureGroup:list")
    @GetMapping("/optionselect")
    public R<List<BaseFeatureGroupVo>> optionselect() {
        BaseFeatureGroupBo bo = new BaseFeatureGroupBo();
        bo.setStatus("0");
        return R.ok(featureGroupService.queryList(bo));
    }

    @SaCheckPermission("base:featureGroup:query")
    @GetMapping("/{groupId}")
    public R<BaseFeatureGroupVo> getInfo(@NotNull(message = "主键不能为空") @PathVariable Long groupId) {
        return R.ok(featureGroupService.queryById(groupId));
    }

    @SaCheckPermission("base:featureGroup:add")
    @Log(title = "物料大类", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping
    public R<Void> add(@Validated(AddGroup.class) @RequestBody BaseFeatureGroupBo bo) {
        return toAjax(featureGroupService.insertByBo(bo));
    }

    @SaCheckPermission("base:featureGroup:edit")
    @Log(title = "物料大类", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody BaseFeatureGroupBo bo) {
        return toAjax(featureGroupService.updateByBo(bo));
    }

    @SaCheckPermission("base:featureGroup:remove")
    @Log(title = "物料大类", businessType = BusinessType.DELETE)
    @DeleteMapping("/{groupIds}")
    public R<Void> remove(@NotEmpty(message = "主键不能为空") @PathVariable Long[] groupIds) {
        return toAjax(featureGroupService.deleteWithValidByIds(Arrays.asList(groupIds), true));
    }
}
