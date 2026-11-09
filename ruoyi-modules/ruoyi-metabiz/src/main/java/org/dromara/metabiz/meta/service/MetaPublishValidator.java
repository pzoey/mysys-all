package org.dromara.metabiz.meta.service;
import org.dromara.metabiz.meta.domain.MetaFieldEntity;
import org.dromara.metabiz.meta.model.MetaDraftBundle;
import org.dromara.metabiz.meta.model.MetaPublishResult;
import org.dromara.metabiz.runtime.sql.SqlIdentifiers;
import org.springframework.stereotype.Component;
import java.util.HashSet;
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
    return r;
  }

  private boolean blank(String s) { return s == null || s.isBlank(); }
}
