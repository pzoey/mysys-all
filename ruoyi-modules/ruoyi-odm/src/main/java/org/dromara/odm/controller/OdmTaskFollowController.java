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
import org.dromara.odm.domain.bo.OdmTaskFollowBo;
import org.dromara.odm.domain.vo.OdmFollowWorkflowMigrateVo;
import org.dromara.odm.domain.vo.OdmTaskFollowVo;
import org.dromara.odm.service.IOdmTaskFollowService;
import org.dromara.odm.util.OdmAudit;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/odm/follow")
public class OdmTaskFollowController extends BaseController {
    private final IOdmTaskFollowService followService;

    @SaCheckPermission("odm:follow:list")
    @GetMapping("/list")
    public R<PageResult<OdmTaskFollowVo>> list(OdmTaskFollowBo bo, PageQuery pageQuery) {
        return R.ok(followService.queryPageList(bo, pageQuery));
    }

    @SaCheckPermission("odm:follow:list")
    @GetMapping("/availableTypes")
    public R<List<Map<String, String>>> availableTypes(@NotNull Long taskId,
                                                       @RequestParam(defaultValue = "false") boolean advance) {
        return R.ok(followService.availableTypes(taskId, advance));
    }

    @SaCheckPermission("odm:follow:query")
    @GetMapping("/{followId}")
    public R<OdmTaskFollowVo> getInfo(@NotNull @PathVariable Long followId) {
        return R.ok(followService.queryById(followId));
    }

    @SaCheckPermission("odm:follow:add")
    @Log(title = "ODM-跟进-新增", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping
    public R<Void> add(@Validated(AddGroup.class) @RequestBody OdmTaskFollowBo bo) {
        return toAjax(followService.insertByBo(bo));
    }

    @SaCheckPermission("odm:follow:advance")
    @Log(title = "ODM-跟进-特权提前", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping("/advance")
    public R<Void> advance(@Validated(AddGroup.class) @RequestBody OdmTaskFollowBo bo) {
        return toAjax(followService.advanceCreate(bo));
    }

    @SaCheckPermission("odm:follow:edit")
    @Log(title = "ODM-跟进-修改", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody OdmTaskFollowBo bo) {
        return toAjax(followService.updateByBo(bo));
    }

    @SaCheckPermission("odm:follow:edit")
    @Log(title = "ODM-跟进-执行状态", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping("/{followId}/execStatus")
    public R<Void> execStatus(@NotNull @PathVariable Long followId, @RequestBody LinkedHashMap<String, Object> body) {
        OdmTaskFollowVo before = followService.queryById(followId);
        String target = body == null ? null : String.valueOf(body.get("targetStatus"));
        Boolean ok = followService.changeExecStatus(followId, target);
        OdmTaskFollowVo after = followService.queryById(followId);
        if (body != null) {
            OdmAudit.fill(body, "follow", followId, "EXEC_STATUS",
                kv("execStatus", before == null ? null : before.getExecStatus()),
                kv("execStatus", after == null ? null : after.getExecStatus()));
        }
        return toAjax(ok);
    }

    @SaCheckPermission("odm:follow:edit")
    @Log(title = "ODM-跟进-提交验收", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping("/{followId}/submitAccept")
    public R<Void> submitAccept(@NotNull @PathVariable Long followId,
                                @RequestBody LinkedHashMap<String, Object> body) {
        OdmTaskFollowVo before = followService.queryById(followId);
        Boolean ok = followService.submitAccept(followId);
        OdmTaskFollowVo after = followService.queryById(followId);
        OdmAudit.fill(body, "follow", followId, "FOLLOW_SUBMIT_ACCEPT",
            kv("execStatus", before == null ? null : before.getExecStatus(),
                "completeDate", before == null ? null : before.getCompleteDate()),
            kv("execStatus", after == null ? null : after.getExecStatus(),
                "completeDate", after == null ? null : after.getCompleteDate()));
        return toAjax(ok);
    }

    @SaCheckPermission("odm:follow:edit")
    @Log(title = "ODM-跟进-验收", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping("/{followId}/accept")
    public R<Void> accept(@NotNull @PathVariable Long followId, @RequestBody LinkedHashMap<String, Object> body) {
        OdmTaskFollowVo before = followService.queryById(followId);
        String action = body == null ? null : String.valueOf(body.get("action"));
        String note = body == null || body.get("note") == null ? null : String.valueOf(body.get("note"));
        boolean pass = "pass".equalsIgnoreCase(action) || "1".equals(action);
        Boolean ok = followService.accept(followId, pass, note);
        OdmTaskFollowVo after = followService.queryById(followId);
        if (body != null) {
            OdmAudit.fill(body, "follow", followId,
                pass ? "FOLLOW_ACCEPT_PASS" : "FOLLOW_ACCEPT_REJECT",
                kv("execStatus", before == null ? null : before.getExecStatus(),
                    "acceptResult", before == null ? null : before.getAcceptResult()),
                kv("execStatus", after == null ? null : after.getExecStatus(),
                    "acceptResult", after == null ? null : after.getAcceptResult(),
                    "acceptTime", after == null ? null : after.getAcceptTime()));
        }
        return toAjax(ok);
    }

    @SaCheckPermission("odm:follow:edit")
    @Log(title = "ODM-跟进-取消", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping("/{followId}/cancel")
    public R<Void> cancel(@NotNull @PathVariable Long followId,
                          @RequestBody LinkedHashMap<String, Object> body) {
        OdmTaskFollowVo before = followService.queryById(followId);
        Boolean ok = followService.cancel(followId);
        OdmAudit.fill(body, "follow", followId, "FOLLOW_CANCEL",
            kv("execStatus", before == null ? null : before.getExecStatus()),
            kv("execStatus", "6"));
        return toAjax(ok);
    }


    @SaCheckPermission("odm:follow:migrate")
    @Log(title = "ODM-跟进-历史流程迁移", businessType = BusinessType.UPDATE)
    @PostMapping("/migrateWorkflow")
    public R<OdmFollowWorkflowMigrateVo> migrateWorkflow() {
        return R.ok(followService.migrateWorkflow());
    }

    @SaCheckPermission("odm:follow:remove")
    @Log(title = "ODM-跟进-删除", businessType = BusinessType.DELETE)
    @DeleteMapping("/{followIds}")
    public R<Void> remove(@NotEmpty @PathVariable Long[] followIds) {
        return toAjax(followService.deleteWithValidByIds(Arrays.asList(followIds), true));
    }

    private static Map<String, Object> kv(Object... pairs) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            m.put(String.valueOf(pairs[i]), pairs[i + 1]);
        }
        return m;
    }
}
