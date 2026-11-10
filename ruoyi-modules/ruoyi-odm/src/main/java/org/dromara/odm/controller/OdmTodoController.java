package org.dromara.odm.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.domain.R;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.web.core.BaseController;
import org.dromara.odm.domain.vo.OdmTodoItemVo;
import org.dromara.odm.service.IOdmTodoService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/odm/todo")
public class OdmTodoController extends BaseController {
    private final IOdmTodoService todoService;

    @SaCheckPermission("odm:todo:list")
    @GetMapping("/summary")
    public R<Map<String, Long>> summary() {
        return R.ok(todoService.summary());
    }

    @SaCheckPermission("odm:todo:list")
    @GetMapping("/list")
    public R<PageResult<OdmTodoItemVo>> list(String tab, String itemKind, PageQuery pageQuery) {
        return R.ok(todoService.list(tab, itemKind, pageQuery));
    }
}
