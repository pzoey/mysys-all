package org.dromara.odm.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.redis.annotation.RepeatSubmit;
import org.dromara.common.web.core.BaseController;
import org.dromara.odm.domain.bo.OdmBizFileBo;
import org.dromara.odm.domain.vo.OdmBizFileVo;
import org.dromara.odm.service.IOdmBizFileService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.List;

@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/odm/file")
public class OdmBizFileController extends BaseController {
    private final IOdmBizFileService fileService;

    @SaCheckPermission("odm:file:list")
    @GetMapping("/list")
    public R<List<OdmBizFileVo>> list(@NotNull String bizType, @NotNull Long bizId) {
        return R.ok(fileService.listByBiz(bizType, bizId));
    }

    @SaCheckPermission("odm:file:add")
    @Log(title = "ODM-附件", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping
    public R<Void> add(@Validated(AddGroup.class) @RequestBody OdmBizFileBo bo) {
        return toAjax(fileService.insertByBo(bo));
    }

    @SaCheckPermission("odm:file:remove")
    @Log(title = "ODM-附件", businessType = BusinessType.DELETE)
    @DeleteMapping("/{fileIds}")
    public R<Void> remove(@NotEmpty @PathVariable Long[] fileIds) {
        return toAjax(fileService.deleteWithValidByIds(Arrays.asList(fileIds), true));
    }
}
