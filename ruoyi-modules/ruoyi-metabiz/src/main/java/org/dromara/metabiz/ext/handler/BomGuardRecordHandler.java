package org.dromara.metabiz.ext.handler;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.metabiz.ext.MetaRecordHandler;
import org.dromara.metabiz.runtime.model.PublishedMeta;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;
import java.util.HashMap; import java.util.Map; import java.util.Objects;
/** BOM 父子校验：注册为 recordHandlers=bomGuard，不按 apiCode 分支。 */
@Component @RequiredArgsConstructor
public class BomGuardRecordHandler implements MetaRecordHandler {
  private final NamedParameterJdbcTemplate jdbc;
  @Override public String handlerKey() { return "bomGuard"; }
  @Override
  public void beforePersist(PublishedMeta meta, Map<String, Object> row, boolean insert) {
    Object parent = row.get("parentItemId");
    Object child = row.get("childItemId");
    if (parent == null || child == null) throw new ServiceException("父品号/子品号不能为空");
    if (Objects.equals(String.valueOf(parent), String.valueOf(child))) {
      throw new ServiceException("父品号与子品号不能相同");
    }
    Map<String, Object> p = new HashMap<>();
    p.put("p", parent); p.put("c", child);
    String sql = "SELECT COUNT(1) FROM base_bom WHERE parent_item_id=:p AND child_item_id=:c AND del_flag='0'";
    if (!insert) {
      Object id = row.get("bomId");
      sql += " AND bom_id <> :id";
      p.put("id", id);
    }
    Integer cnt = jdbc.queryForObject(sql, p, Integer.class);
    if (cnt != null && cnt > 0) throw new ServiceException("同一父下子件已存在");
  }
}
