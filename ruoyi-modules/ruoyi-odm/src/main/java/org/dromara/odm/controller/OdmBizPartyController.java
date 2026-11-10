package org.dromara.odm.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.redis.annotation.RepeatSubmit;
import org.dromara.common.web.core.BaseController;
import org.dromara.odm.domain.bo.OdmBizPartyBo;
import org.dromara.odm.domain.vo.OdmBizPartyVo;
import org.dromara.odm.service.IOdmBizPartyService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.List;

@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/odm/party")
public class OdmBizPartyController extends BaseController {
    private final IOdmBizPartyService partyService;

    @SaCheckPermission("odm:party:list")
    @GetMapping("/list")
    public R<List<OdmBizPartyVo>> list(@NotNull String bizType, @NotNull Long bizId) {
        return R.ok(partyService.listByBiz(bizType, bizId));
    }

    @SaCheckPermission("odm:party:add")
    @Log(title = "ODM-干系人", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping
    public R<Void> add(@Validated(AddGroup.class) @RequestBody OdmBizPartyBo bo) {
        return toAjax(partyService.insertByBo(bo));
    }

    @SaCheckPermission("odm:party:edit")
    @Log(title = "ODM-干系人协同", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping("/collaborators")
    public R<Void> replaceCollaborators(@RequestBody ReplaceBody body) {
        return toAjax(partyService.replaceCollaborators(body.getBizType(), body.getBizId(), body.getUserIds()));
    }

    @SaCheckPermission("odm:party:remove")
    @Log(title = "ODM-干系人", businessType = BusinessType.DELETE)
    @DeleteMapping("/{partyIds}")
    public R<Void> remove(@NotEmpty @PathVariable Long[] partyIds) {
        return toAjax(partyService.deleteWithValidByIds(Arrays.asList(partyIds), true));
    }

    @Data
    public static class ReplaceBody {
        private String bizType;
        private Long bizId;
        private List<Long> userIds;
    }
}
