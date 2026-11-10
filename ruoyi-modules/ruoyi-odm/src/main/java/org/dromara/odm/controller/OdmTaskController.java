package org.dromara.odm.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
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
import org.dromara.odm.domain.bo.OdmTaskBo;
import org.dromara.odm.domain.vo.OdmTaskVo;
import org.dromara.odm.service.IOdmTaskService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.List;

@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/odm/task")
public class OdmTaskController extends BaseController {
    private final IOdmTaskService taskService;

    @SaCheckPermission("odm:task:list")
    @GetMapping("/list")
    public R<PageResult<OdmTaskVo>> list(OdmTaskBo bo, PageQuery pageQuery) {
        return R.ok(taskService.queryPageList(bo, pageQuery));
    }

    @SaCheckPermission("odm:task:list")
    @GetMapping("/optionselect")
    public R<List<OdmTaskVo>> optionselect(OdmTaskBo bo) {
        if (bo == null) bo = new OdmTaskBo();
        bo.setStatus("0");
        return R.ok(taskService.queryList(bo));
    }

    @SaCheckPermission("odm:task:query")
    @GetMapping("/{taskId}")
    public R<OdmTaskVo> getInfo(@NotNull @PathVariable Long taskId) {
        return R.ok(taskService.queryById(taskId));
    }

    @SaCheckPermission("odm:task:add")
    @Log(title = "ODM任务", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping
    public R<Void> add(@Validated(AddGroup.class) @RequestBody OdmTaskBo bo) {
        return toAjax(taskService.insertByBo(bo));
    }

    @SaCheckPermission("odm:task:edit")
    @Log(title = "ODM任务", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody OdmTaskBo bo) {
        return toAjax(taskService.updateByBo(bo));
    }

    @SaCheckPermission("odm:task:confirm")
    @Log(title = "ODM-任务-客户确认", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping("/{taskId}/customerConfirm")
    public R<Void> customerConfirm(@NotNull @PathVariable Long taskId, @RequestBody CustomerConfirmBody body) {
        return toAjax(taskService.customerConfirm(taskId,
            body == null ? null : body.getDesign(),
            body == null ? null : body.getSample(),
            body == null ? null : body.getPrice(),
            body == null ? null : body.getDelivery()));
    }

    @SaCheckPermission("odm:task:edit")
    @Log(title = "ODM-任务-管理状态", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping("/{taskId}/manageStatus")
    public R<Void> manageStatus(@NotNull @PathVariable Long taskId, @RequestBody StatusBody body) {
        return toAjax(taskService.changeManageStatus(taskId, body.getManageStatus()));
    }

    @SaCheckPermission("odm:task:stage")
    @Log(title = "ODM-任务-阶段", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping("/{taskId}/stage")
    public R<Void> stage(@NotNull @PathVariable Long taskId, @RequestBody StageBody body) {
        return toAjax(taskService.changeStage(taskId, body.getBusinessStage()));
    }

    @SaCheckPermission("odm:task:remove")
    @Log(title = "ODM任务", businessType = BusinessType.DELETE)
    @DeleteMapping("/{taskIds}")
    public R<Void> remove(@NotEmpty @PathVariable Long[] taskIds) {
        return toAjax(taskService.deleteWithValidByIds(Arrays.asList(taskIds), true));
    }

    @Data
    public static class CustomerConfirmBody {
        private String design;
        private String sample;
        private String price;
        private String delivery;
    }

    @Data
    public static class StatusBody {
        private String manageStatus;
    }

    @Data
    public static class StageBody {
        private String businessStage;
    }
}
