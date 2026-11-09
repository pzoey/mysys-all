package org.dromara.metabiz.ext.handler;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.mybatis.utils.IdGeneratorUtil;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.metabiz.ext.MetaFieldHandler;
import org.dromara.metabiz.runtime.model.PublishedMeta;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;
import java.util.*;
/**
 * 品号相册扩展：通过 handlerKey=itemAlbum 注册，不在通用运行时按 apiCode 分支。
 */
@Component @RequiredArgsConstructor
public class ItemAlbumFieldHandler implements MetaFieldHandler {
  private final NamedParameterJdbcTemplate jdbc;
  @Override public String handlerKey() { return "itemAlbum"; }

  @Override
  public void enrichLoad(PublishedMeta meta, Map<String, Object> row) {
    Object pk = row.get(toCamel(meta.getObject().getPkColumn()));
    if (pk == null) pk = row.get(meta.getObject().getPkColumn());
    if (pk == null) return;
    List<Long> ossIds = jdbc.query(
      "SELECT oss_id FROM base_item_image WHERE item_id = :id AND del_flag = '0' ORDER BY sort_num ASC, image_id ASC",
      Map.of("id", pk), (rs, i) -> rs.getLong(1));
    row.put("imageOssIds", ossIds);
    if (!ossIds.isEmpty() && row.get("coverOssId") == null) row.put("coverOssId", ossIds.get(0));
  }

  @Override
  @SuppressWarnings("unchecked")
  public void afterPersist(PublishedMeta meta, Map<String, Object> row, boolean insert) {
    Object pk = row.get(toCamel(meta.getObject().getPkColumn()));
    if (pk == null) pk = row.get(meta.getObject().getPkColumn());
    if (pk == null) throw new ServiceException("相册回写缺少主键");
    Object raw = row.get("imageOssIds");
    List<Long> ossIds = normalizeIds(raw);
    // soft-delete old
    jdbc.update("UPDATE base_item_image SET del_flag='1', update_by=:u, update_time=NOW() WHERE item_id=:id AND del_flag='0'",
      Map.of("id", pk, "u", Optional.ofNullable(LoginHelper.getUserId()).orElse(0L)));
    int sort = 0;
    Long cover = null;
    for (Long ossId : ossIds) {
      if (ossId == null) continue;
      if (cover == null) cover = ossId;
      Map<String, Object> p = new HashMap<>();
      p.put("imageId", IdGeneratorUtil.nextLongId());
      p.put("itemId", pk);
      p.put("ossId", ossId);
      p.put("sortNum", sort++);
      p.put("isCover", Objects.equals(ossId, cover) ? "1" : "0");
      p.put("u", Optional.ofNullable(LoginHelper.getUserId()).orElse(0L));
      p.put("dept", Optional.ofNullable(LoginHelper.getDeptId()).orElse(0L));
      jdbc.update("""
        INSERT INTO base_item_image(image_id,item_id,oss_id,sort_num,is_cover,del_flag,create_dept,create_by,create_time)
        VALUES(:imageId,:itemId,:ossId,:sortNum,:isCover,'0',:dept,:u,NOW())
        """, p);
    }
    jdbc.update("UPDATE base_item SET cover_oss_id=:c, update_by=:u, update_time=NOW() WHERE item_id=:id",
      Map.of("c", cover, "u", Optional.ofNullable(LoginHelper.getUserId()).orElse(0L), "id", pk));
    row.put("coverOssId", cover);
  }

  private List<Long> normalizeIds(Object raw) {
    if (raw == null) return List.of();
    if (raw instanceof String s) {
      if (s.isBlank()) return List.of();
      List<Long> list = new ArrayList<>();
      for (String part : s.split(",")) {
        if (!part.isBlank()) list.add(Long.valueOf(part.trim()));
      }
      return list;
    }
    if (raw instanceof Collection<?> c) {
      List<Long> list = new ArrayList<>();
      for (Object o : c) if (o != null && !String.valueOf(o).isBlank()) list.add(Long.valueOf(String.valueOf(o)));
      return list;
    }
    return List.of(Long.valueOf(String.valueOf(raw)));
  }
  private String toCamel(String col) {
    if (col == null || !col.contains("_")) return col;
    StringBuilder sb = new StringBuilder();
    boolean up = false;
    for (char ch : col.toCharArray()) {
      if (ch == '_') { up = true; continue; }
      sb.append(up ? Character.toUpperCase(ch) : ch); up = false;
    }
    return sb.toString();
  }
}
