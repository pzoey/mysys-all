package org.dromara.metabiz.runtime.controller;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.redis.annotation.RepeatSubmit;
import org.dromara.common.web.core.BaseController;
import org.dromara.metabiz.runtime.model.MetaActionRequest;
import org.dromara.metabiz.runtime.model.MetaQueryRequest;
import org.dromara.metabiz.runtime.service.MetaRuntimeService;
import org.dromara.metabiz.ui.MetaUiAssembler;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import java.util.*;
@Validated @RequiredArgsConstructor @RestController @RequestMapping("/metabiz/{apiCode}")
public class MetaRuntimeController extends BaseController {
  private final MetaRuntimeService runtimeService;
  private final MetaUiAssembler uiAssembler;

  @GetMapping("/meta")
  public R<Map<String, Object>> meta(@PathVariable String apiCode) {
    return R.ok(uiAssembler.toUiMeta(runtimeService.meta(apiCode)));
  }

  @PostMapping("/query")
  public R<PageResult<Map<String, Object>>> query(@PathVariable String apiCode, @RequestBody(required = false) MetaQueryRequest request) {
    return R.ok(runtimeService.query(apiCode, request));
  }

  @GetMapping("/{id}")
  public R<Map<String, Object>> get(@PathVariable String apiCode, @PathVariable("id") String id) {
    return R.ok(runtimeService.get(apiCode, coerceId(id)));
  }

  @Log(title = "MetaBiz新增", businessType = BusinessType.INSERT)
  @RepeatSubmit @PostMapping
  public R<Object> create(@PathVariable String apiCode, @RequestBody Map<String, Object> body) {
    return R.ok(runtimeService.create(apiCode, body));
  }

  @Log(title = "MetaBiz修改", businessType = BusinessType.UPDATE)
  @RepeatSubmit @PutMapping
  public R<Void> update(@PathVariable String apiCode, @RequestBody Map<String, Object> body) {
    runtimeService.update(apiCode, body);
    return R.ok();
  }

  @Log(title = "MetaBiz删除", businessType = BusinessType.DELETE)
  @DeleteMapping("/{ids}")
  public R<Void> remove(@PathVariable String apiCode, @PathVariable String ids) {
    List<Object> list = new ArrayList<>();
    for (String p : ids.split(",")) if (!p.isBlank()) list.add(coerceId(p.trim()));
    runtimeService.remove(apiCode, list);
    return R.ok();
  }

  @PostMapping("/action/{actionCode}")
  public R<Object> action(@PathVariable String apiCode, @PathVariable String actionCode,
                          @RequestBody(required = false) MetaActionRequest request) {
    return R.ok(runtimeService.action(apiCode, actionCode, request));
  }

  private Object coerceId(String id) {
    try { return Long.valueOf(id); } catch (Exception e) { return id; }
  }
}
