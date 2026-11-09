package org.dromara.metabiz.permission;
import cn.dev33.satoken.stp.StpUtil;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.metabiz.runtime.model.PublishedMeta;
import org.springframework.stereotype.Service;
import java.util.Map;
/**
 * 对象+操作权限对接 RuoYi（Sa-Token）；字段/记录权限一期占位（全放行）。
 */
@Service
public class MetaPermissionService {
  public void checkObject(String apiCode, String action) {
    if (LoginHelper.isSuperAdmin()) return;
    StpUtil.checkPermission("metabiz:" + apiCode + ":" + action);
  }
  /** 字段权限占位：返回可见字段集合；一期不过滤 */
  public boolean canViewField(PublishedMeta meta, String fieldCode) { return true; }
  public boolean canEditField(PublishedMeta meta, String fieldCode) { return true; }
  /** 记录权限占位：一期不过滤行 */
  public boolean canAccessRecord(PublishedMeta meta, Map<String, Object> row) { return true; }
}
