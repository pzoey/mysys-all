package org.dromara.metabiz.meta.service;

import org.dromara.common.json.utils.JsonUtils;
import org.dromara.metabiz.meta.domain.MetaFieldEntity;
import org.dromara.metabiz.meta.domain.MetaRelationEntity;
import org.dromara.metabiz.meta.domain.MetaViewEntity;
import org.dromara.metabiz.meta.model.MetaDraftBundle;
import org.dromara.metabiz.meta.model.MetaPublishResult;
import org.dromara.metabiz.runtime.sql.SqlIdentifiers;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

@Component
public class MetaPublishValidator {
  private static final Pattern CODE = Pattern.compile("^[A-Za-z_][A-Za-z0-9_]*$");

  public MetaPublishResult validate(MetaDraftBundle bundle) {
    MetaPublishResult r = new MetaPublishResult();
    if (bundle.getObject() == null) {
      r.getErrors().add("对象不存在");
      return r;
    }
    var o = bundle.getObject();
    if (blank(o.getApiCode())) r.getErrors().add("apiCode 不能为空");
    if (blank(o.getTableName())) r.getErrors().add("tableName 不能为空");
    else {
      try { SqlIdentifiers.requireIdent(o.getTableName(), "table"); }
      catch (Exception e) { r.getErrors().add("非法表名: " + o.getTableName()); }
    }
    if (blank(o.getPkColumn())) r.getErrors().add("pkColumn 不能为空");
    if (bundle.getFields() == null || bundle.getFields().isEmpty()) {
      r.getErrors().add("至少需要一个字段");
      return r;
    }
    Set<String> codes = new HashSet<>();
    int physical = 0;
    for (MetaFieldEntity f : bundle.getFields()) {
      if (blank(f.getFieldCode()) || !CODE.matcher(f.getFieldCode()).matches()) {
        r.getErrors().add("非法字段编码: " + f.getFieldCode());
        continue;
      }
      if (!codes.add(f.getFieldCode())) r.getErrors().add("字段编码重复: " + f.getFieldCode());
      if (!"1".equals(f.getVirtualFlag())) {
        physical++;
        if (blank(f.getColumnName())) r.getErrors().add("物理字段缺少列名: " + f.getFieldCode());
        else {
          try { SqlIdentifiers.requireIdent(f.getColumnName(), "column"); }
          catch (Exception e) { r.getErrors().add("非法列名: " + f.getColumnName()); }
        }
      }
      if ("metaPicker".equals(f.getWidget()) && blank(f.getRefApiCode())) {
        r.getWarnings().add("metaPicker 未配置 refApiCode: " + f.getFieldCode());
      }
    }
    if (physical == 0) r.getErrors().add("至少需要一个非虚拟物理字段");

    Set<String> relationCodes = new HashSet<>();
    if (bundle.getRelations() != null) {
      for (MetaRelationEntity rel : bundle.getRelations()) {
        if (!blank(rel.getRelationCode())) relationCodes.add(rel.getRelationCode());
      }
    }

    if (bundle.getViews() != null) {
      Map<String, Integer> defaultCount = new HashMap<>();
      Set<String> viewCodes = new HashSet<>();
      for (MetaViewEntity v : bundle.getViews()) {
        validateLayout(v, codes, relationCodes, r);
        if (v.getViewCode() != null) viewCodes.add(v.getViewCode());
        if (v.getViewType() != null && "1".equals(v.getIsDefault())) {
          defaultCount.merge(v.getViewType(), 1, Integer::sum);
        }
      }
      for (Map.Entry<String, Integer> e : defaultCount.entrySet()) {
        if (e.getValue() > 1) {
          r.getErrors().add("view_type=" + e.getKey() + " 存在多个默认布局(is_default)");
        }
      }
      // 建议 list/form/detail 各有默认；缺 detail 仅警告
      for (String t : List.of("list", "form")) {
        boolean has = bundle.getViews().stream().anyMatch(v -> t.equals(v.getViewType()) && "1".equals(v.getIsDefault()));
        if (!has && bundle.getViews().stream().anyMatch(v -> t.equals(v.getViewType()))) {
          r.getWarnings().add("view_type=" + t + " 未标记默认布局，运行时将回退旧别名");
        }
      }
      if (bundle.getViewAssigns() != null) {
        Set<String> uniq = new HashSet<>();
        for (var a : bundle.getViewAssigns()) {
          if (a.getRoleId() == null || a.getViewType() == null || a.getViewCode() == null) {
            r.getErrors().add("视图分配缺少 roleId/viewType/viewCode");
            continue;
          }
          String key = a.getRoleId() + "|" + a.getViewType();
          if (!uniq.add(key)) r.getErrors().add("同一角色同一 view_type 只能分配一个视图: " + key);
          if (!viewCodes.contains(a.getViewCode())) {
            r.getErrors().add("视图分配引用不存在的 viewCode: " + a.getViewCode());
          }
        }
      }
    }

    return r;
  }

  @SuppressWarnings("unchecked")
  private void validateLayout(MetaViewEntity v, Set<String> fieldCodes, Set<String> relationCodes, MetaPublishResult r) {
    if (v == null || blank(v.getLayoutJson())) return;
    Object root;
    try {
      root = JsonUtils.parseObject(v.getLayoutJson(), Object.class);
    } catch (Exception e) {
      r.getErrors().add("视图 " + v.getViewCode() + " layout_json 不是合法 JSON");
      return;
    }
    if (!(root instanceof Map<?, ?> map)) return;
    String tip = "视图[" + v.getViewCode() + "]";
    Object columns = map.get("columns");
    if (columns instanceof List<?> cols) {
      for (Object c : cols) {
        String code = String.valueOf(c);
        if (!fieldCodes.contains(code)) {
          r.getErrors().add(tip + " 列表列引用了不存在的字段: " + code);
        }
      }
    }
    Object blocks = map.get("blocks");
    if (!(blocks instanceof List<?> list)) return;
    for (Object b : list) {
      if (!(b instanceof Map<?, ?> block)) continue;
      Object type = block.get("type");
      if ("relatedList".equals(String.valueOf(type))) {
        Object api = block.get("apiCode");
        if (api == null || String.valueOf(api).isBlank()) {
          r.getErrors().add(tip + " relatedList 缺少 apiCode");
        }
        // relationCode 可选；若配置了 code 且本对象有 relations，则校验存在
        Object code = block.get("code");
        if (code != null && !relationCodes.isEmpty() && !relationCodes.contains(String.valueOf(code))) {
          r.getWarnings().add(tip + " relatedList code 未在关联中找到: " + code);
        }
        continue;
      }
      walkGroups(block.get("groups"), fieldCodes, tip, r);
      Object tabs = block.get("tabs");
      if (tabs instanceof List<?> tabList) {
        for (Object t : tabList) {
          if (t instanceof Map<?, ?> tab) walkGroups(tab.get("groups"), fieldCodes, tip, r);
        }
      }
    }
  }

  @SuppressWarnings("unchecked")
  private void walkGroups(Object groups, Set<String> fieldCodes, String tip, MetaPublishResult r) {
    if (!(groups instanceof List<?> list)) return;
    for (Object g : list) {
      if (!(g instanceof Map<?, ?> group)) continue;
      Object fields = group.get("fields");
      if (fields instanceof List<?> fl) {
        for (Object f : fl) {
          String code = String.valueOf(f);
          if (!fieldCodes.contains(code)) {
            r.getErrors().add(tip + " 布局引用了不存在的字段: " + code);
          }
        }
      }
    }
  }

  private boolean blank(String s) { return s == null || s.isBlank(); }
}
